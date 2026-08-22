package com.ali.keuangan.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ali.keuangan.data.AppDatabase
import com.ali.keuangan.data.AssetType
import com.ali.keuangan.data.Category
import com.ali.keuangan.data.CategoryTotal
import com.ali.keuangan.data.Investment
import com.ali.keuangan.data.RecurringExpense
import com.ali.keuangan.data.Transaction
import com.ali.keuangan.data.TransactionType
import com.ali.keuangan.data.TransactionWithCategory
import com.ali.keuangan.util.BackupManager
import com.ali.keuangan.util.CsvExporter
import com.ali.keuangan.util.Formatters
import com.ali.keuangan.util.PriceFetcher
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RingkasanUiState(
    val monthLabel: String = "",
    val totalIncome: Long = 0,
    val totalExpense: Long = 0,
    val balance: Long = 0,
    val expenseBreakdown: List<CategoryTotal> = emptyList()
)

/** Status satu pengeluaran wajib untuk bulan berjalan (kalender saat ini, bukan bulan yang sedang dilihat di Ringkasan). */
data class RecurringExpenseUiState(
    val expense: RecurringExpense,
    val categoryName: String?,
    val isPaidThisMonth: Boolean,
    val isOverdue: Boolean
)

/**
 * Proyeksi kesehatan keuangan yang tidak terpaku pada satu bulan saja — dipakai supaya
 * pengguna dengan pemasukan tidak tentu (misal freelance) tetap punya patokan yang stabil,
 * dengan tagihan wajib bulanan (listrik, WiFi, dst) dihitung sebagai pengeluaran pasti
 * yang akan datang.
 */
data class KesehatanKeuanganUiState(
    val averageIncome: Long = 0,
    val monthsUsedForAverage: Int = 0,
    val hasIncomeData: Boolean = false,
    val totalTagihanWajib: Long = 0,
    val tagihanBelumLunasBulanIni: Long = 0,
    val kebutuhanSehat: Long = 0,
    val keinginanSehat: Long = 0,
    val tabunganSehat: Long = 0,
    val sisaKebutuhanSetelahTagihan: Long = 0,
    val tagihanMelebihiKebutuhan: Boolean = false
)

class KeuanganViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val transactionDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val recurringExpenseDao = db.recurringExpenseDao()
    private val investmentDao = db.investmentDao()

    val categories: StateFlow<List<Category>> = categoryDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionWithCategory>> = transactionDao.getAllWithCategory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringExpenses: StateFlow<List<RecurringExpense>> = recurringExpenseDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val investments: StateFlow<List<Investment>> = investmentDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _investmentError = MutableStateFlow<String?>(null)
    val investmentError: StateFlow<String?> = _investmentError

    private val _refreshingInvestmentIds = MutableStateFlow<Set<Long>>(emptySet())
    val refreshingInvestmentIds: StateFlow<Set<Long>> = _refreshingInvestmentIds

    val pengeluaranWajib: StateFlow<List<RecurringExpenseUiState>> = combine(
        recurringExpenses,
        transactions,
        categories
    ) { items, txs, cats ->
        val (start, end) = Formatters.monthRange(System.currentTimeMillis())
        val paidIds = txs
            .filter { it.transaction.recurringExpenseId != null && it.transaction.date in start..end }
            .mapNotNull { it.transaction.recurringExpenseId }
            .toSet()
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        items.map { exp ->
            val paid = paidIds.contains(exp.id)
            RecurringExpenseUiState(
                expense = exp,
                categoryName = cats.firstOrNull { it.id == exp.categoryId }?.name,
                isPaidThisMonth = paid,
                isOverdue = !paid && today > exp.dueDay
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kesehatanKeuangan: StateFlow<KesehatanKeuanganUiState> = combine(
        transactions,
        recurringExpenses
    ) { txs, recurring ->
        hitungKesehatanKeuangan(txs, recurring)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KesehatanKeuanganUiState())

    private fun hitungKesehatanKeuangan(
        txs: List<TransactionWithCategory>,
        recurring: List<RecurringExpense>
    ): KesehatanKeuanganUiState {
        val now = System.currentTimeMillis()
        val incomeByMonthKey = txs
            .asSequence()
            .filter { it.transaction.type == TransactionType.PEMASUKAN }
            .groupBy { monthKey(it.transaction.date) }
            .mapValues { (_, list) -> list.sumOf { it.transaction.amount } }

        // Rata-rata dihitung dari jendela 3 bulan terakhir (termasuk bulan berjalan), supaya
        // pemasukan yang tidak tentu tetap dapat patokan yang stabil — bulan tanpa pemasukan
        // dihitung sebagai Rp 0 (bukan diabaikan), jadi rata-ratanya otomatis lebih hati-hati.
        // Untuk pengguna baru (belum genap 3 bulan pakai aplikasi), pembagi disesuaikan supaya
        // tidak dirugikan oleh bulan-bulan sebelum mereka mulai mencatat.
        val maxMonths = 3
        val nowKey = monthKey(now)
        val earliestTransactionDate = txs.minOfOrNull { it.transaction.date }
        val monthsSinceStart = earliestTransactionDate
            ?.let { (monthsBetween(monthKey(it), nowKey) + 1).coerceAtLeast(1) }
            ?: 0
        val divisor = when {
            monthsSinceStart <= 0 -> 0
            monthsSinceStart < maxMonths -> monthsSinceStart
            else -> maxMonths
        }

        var sum = 0L
        for (i in 0 until maxMonths) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.MONTH, -i)
            }
            sum += incomeByMonthKey[monthKey(cal.timeInMillis)] ?: 0L
        }
        val averageIncome = if (divisor > 0) sum / divisor else 0L

        val totalTagihanWajib = recurring.sumOf { it.amount }
        val (start, end) = Formatters.monthRange(now)
        val paidIds = txs
            .filter { it.transaction.recurringExpenseId != null && it.transaction.date in start..end }
            .mapNotNull { it.transaction.recurringExpenseId }
            .toSet()
        val tagihanBelumLunas = recurring.filter { it.id !in paidIds }.sumOf { it.amount }

        val kebutuhan = (averageIncome * 0.5).toLong()
        val keinginan = (averageIncome * 0.3).toLong()
        val tabungan = averageIncome - kebutuhan - keinginan

        return KesehatanKeuanganUiState(
            averageIncome = averageIncome,
            monthsUsedForAverage = divisor,
            hasIncomeData = incomeByMonthKey.isNotEmpty(),
            totalTagihanWajib = totalTagihanWajib,
            tagihanBelumLunasBulanIni = tagihanBelumLunas,
            kebutuhanSehat = kebutuhan,
            keinginanSehat = keinginan,
            tabunganSehat = tabungan,
            sisaKebutuhanSetelahTagihan = kebutuhan - totalTagihanWajib,
            tagihanMelebihiKebutuhan = averageIncome > 0 && totalTagihanWajib > kebutuhan
        )
    }

    /** Kunci unik bulan (tahun*100 + bulan) supaya gampang dibandingkan/dikelompokkan. */
    private fun monthKey(millis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.MONTH)
    }

    private fun monthsBetween(fromKey: Int, toKey: Int): Int {
        val fromYear = fromKey / 100
        val fromMonth = fromKey % 100
        val toYear = toKey / 100
        val toMonth = toKey % 100
        return (toYear - fromYear) * 12 + (toMonth - fromMonth)
    }

    private val _selectedMonth = MutableStateFlow(System.currentTimeMillis())
    val selectedMonth: StateFlow<Long> = _selectedMonth

    val ringkasan: StateFlow<RingkasanUiState> = _selectedMonth.flatMapLatest { anchor ->
        val (start, end) = Formatters.monthRange(anchor)
        combine(
            transactionDao.getTotalByType(TransactionType.PEMASUKAN, start, end),
            transactionDao.getTotalByType(TransactionType.PENGELUARAN, start, end),
            transactionDao.getTotalsByCategory(TransactionType.PENGELUARAN, start, end)
        ) { income, expense, breakdown ->
            RingkasanUiState(
                monthLabel = Formatters.monthLabel(anchor),
                totalIncome = income,
                totalExpense = expense,
                balance = income - expense,
                expenseBreakdown = breakdown
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RingkasanUiState())

    fun prevMonth() = shiftMonth(-1)
    fun nextMonth() = shiftMonth(1)

    private fun shiftMonth(delta: Int) {
        _selectedMonth.update { anchor ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = anchor
            cal.add(Calendar.MONTH, delta)
            cal.timeInMillis
        }
    }

    fun addTransaction(type: TransactionType, amount: Long, date: Long, note: String, categoryId: Long?) {
        viewModelScope.launch {
            transactionDao.insert(Transaction(type = type, amount = amount, date = date, note = note, categoryId = categoryId))
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch { transactionDao.update(transaction) }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { transactionDao.delete(transaction) }
    }

    fun addCategory(name: String, type: TransactionType) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { categoryDao.insert(Category(name = trimmed, type = type)) }
    }

    fun updateCategory(category: Category, name: String, type: TransactionType) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { categoryDao.update(category.copy(name = trimmed, type = type)) }
    }

    fun deleteCategory(category: Category, onInUse: () -> Unit) {
        viewModelScope.launch {
            val used = categoryDao.countTransactionsUsing(category.id)
            if (used > 0) {
                onInUse()
            } else {
                categoryDao.delete(category)
            }
        }
    }

    fun addRecurringExpense(name: String, amount: Long, dueDay: Int, categoryId: Long?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || amount <= 0) return
        viewModelScope.launch {
            recurringExpenseDao.insert(
                RecurringExpense(name = trimmed, amount = amount, dueDay = dueDay.coerceIn(1, 31), categoryId = categoryId)
            )
        }
    }

    fun updateRecurringExpense(item: RecurringExpense, name: String, amount: Long, dueDay: Int, categoryId: Long?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || amount <= 0) return
        viewModelScope.launch {
            recurringExpenseDao.update(
                item.copy(name = trimmed, amount = amount, dueDay = dueDay.coerceIn(1, 31), categoryId = categoryId)
            )
        }
    }

    fun deleteRecurringExpense(item: RecurringExpense) {
        viewModelScope.launch { recurringExpenseDao.delete(item) }
    }

    /** Tandai pengeluaran wajib sebagai lunas bulan ini: otomatis dicatat sebagai transaksi. */
    fun markRecurringAsPaid(item: RecurringExpense) {
        viewModelScope.launch {
            transactionDao.insert(
                Transaction(
                    type = TransactionType.PENGELUARAN,
                    amount = item.amount,
                    date = System.currentTimeMillis(),
                    note = "Pembayaran: ${item.name}",
                    categoryId = item.categoryId,
                    recurringExpenseId = item.id
                )
            )
        }
    }

    /** Batalkan status lunas: hapus transaksi pembayaran bulan ini yang terkait. */
    fun unmarkRecurringAsPaid(item: RecurringExpense) {
        viewModelScope.launch {
            val (start, end) = Formatters.monthRange(System.currentTimeMillis())
            transactions.value
                .firstOrNull { it.transaction.recurringExpenseId == item.id && it.transaction.date in start..end }
                ?.let { transactionDao.delete(it.transaction) }
        }
    }

    fun addInvestment(name: String, type: AssetType, symbol: String, quantity: Double) {
        val trimmedName = name.trim()
        val trimmedSymbol = symbol.trim()
        if (trimmedName.isEmpty()) return
        viewModelScope.launch {
            val id = investmentDao.insert(
                Investment(name = trimmedName, type = type, symbol = trimmedSymbol, quantity = quantity)
            )
            if (id > 0) {
                refreshInvestmentPrice(
                    Investment(id = id, name = trimmedName, type = type, symbol = trimmedSymbol, quantity = quantity)
                )
            }
        }
    }

    fun updateInvestment(item: Investment, name: String, type: AssetType, symbol: String, quantity: Double) {
        val trimmedName = name.trim()
        val trimmedSymbol = symbol.trim()
        if (trimmedName.isEmpty()) return
        viewModelScope.launch {
            val updated = item.copy(name = trimmedName, type = type, symbol = trimmedSymbol, quantity = quantity)
            investmentDao.update(updated)
            if (type != item.type || symbol != item.symbol) {
                // Kode/jenisnya berubah, harga lama sudah tidak relevan — ambil ulang.
                refreshInvestmentPrice(updated)
            }
        }
    }

    fun deleteInvestment(item: Investment) {
        viewModelScope.launch { investmentDao.delete(item) }
    }

    /** Ambil ulang harga satu investasi dari API publik. Gagal = tampilkan pesan, harga lama tetap disimpan. */
    fun refreshInvestmentPrice(item: Investment) {
        viewModelScope.launch {
            _refreshingInvestmentIds.update { it + item.id }
            val result = PriceFetcher.fetch(item)
            result.onSuccess { price ->
                investmentDao.update(
                    item.copy(
                        lastPriceIdr = price.priceIdr,
                        lastChangePercent = price.changePercent,
                        lastUpdated = System.currentTimeMillis()
                    )
                )
            }.onFailure { e ->
                _investmentError.value = "Gagal ambil harga \"${item.name}\": ${e.message ?: "cek koneksi internet"}"
            }
            _refreshingInvestmentIds.update { it - item.id }
        }
    }

    fun refreshAllInvestments() {
        investments.value.forEach { refreshInvestmentPrice(it) }
    }

    fun clearInvestmentError() {
        _investmentError.value = null
    }

    /** Export semua transaksi ke CSV di penyimpanan internal, kembalikan file-nya. */
    suspend fun exportCsv(): File = withContext(Dispatchers.IO) {
        val allTransactions = transactionDao.getAllForExport()
        val allCategories = categoryDao.getAllOnce()
        CsvExporter.export(getApplication(), allTransactions, allCategories)
    }

    /**
     * Backup LENGKAP (kategori, transaksi, tagihan wajib, investasi) ke satu file JSON —
     * dipakai untuk pindah HP tanpa kehilangan data, beda dari export CSV yang cuma transaksi.
     */
    suspend fun exportFullBackup(): File = withContext(Dispatchers.IO) {
        BackupManager.export(
            context = getApplication(),
            categories = categories.value,
            transactions = transactions.value.map { it.transaction },
            recurringExpenses = recurringExpenses.value,
            investments = investments.value
        )
    }

    /**
     * Pulihkan dari file backup JSON. MENGGANTI semua data yang ada saat ini — pastikan
     * pemanggil sudah minta konfirmasi ke pengguna sebelum memanggil ini.
     */
    suspend fun restoreFullBackup(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val jsonText = BackupManager.readText(getApplication(), uri)
            val content = BackupManager.parse(jsonText)
            db.clearAllTables()
            content.categories.forEach { categoryDao.insert(it) }
            content.recurringExpenses.forEach { recurringExpenseDao.insert(it) }
            content.transactions.forEach { transactionDao.insert(it) }
            content.investments.forEach { investmentDao.insert(it) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
