package com.ali.keuangan.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.ali.keuangan.data.AssetType
import com.ali.keuangan.data.Category
import com.ali.keuangan.data.Investment
import com.ali.keuangan.data.RecurringExpense
import com.ali.keuangan.data.Transaction
import com.ali.keuangan.data.TransactionType
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup & pemulihan LENGKAP (kategori, transaksi, tagihan wajib, investasi) dalam satu file
 * JSON — beda dari export CSV yang cuma transaksi. ID asli tiap baris ikut disimpan supaya saat
 * dipulihkan (ke database kosong, misal HP baru), relasi antar tabel tetap utuh.
 */
object BackupManager {

    private const val SCHEMA_VERSION = 1

    data class BackupContent(
        val categories: List<Category>,
        val transactions: List<Transaction>,
        val recurringExpenses: List<RecurringExpense>,
        val investments: List<Investment>
    )

    fun export(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        recurringExpenses: List<RecurringExpense>,
        investments: List<Investment>
    ): File {
        val json = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("categories", JSONArray(categories.map(::categoryToJson)))
            put("transactions", JSONArray(transactions.map(::transactionToJson)))
            put("recurringExpenses", JSONArray(recurringExpenses.map(::recurringToJson)))
            put("investments", JSONArray(investments.map(::investmentToJson)))
        }

        val dir = File(context.filesDir, "backup").apply { mkdirs() }
        val nameFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        val file = File(dir, "keuangan_backup_${nameFormat.format(System.currentTimeMillis())}.json")
        file.writeText(json.toString(2))
        return file
    }

    fun shareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Backup Lengkap Keuangan Pribadi")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun readText(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IOException("Tidak bisa membaca file yang dipilih")
    }

    fun parse(jsonText: String): BackupContent {
        val json = JSONObject(jsonText)
        val categories = json.optJSONArray("categories").toObjectList(::categoryFromJson)
        val transactions = json.optJSONArray("transactions").toObjectList(::transactionFromJson)
        val recurringExpenses = json.optJSONArray("recurringExpenses").toObjectList(::recurringFromJson)
        val investments = json.optJSONArray("investments").toObjectList(::investmentFromJson)
        return BackupContent(categories, transactions, recurringExpenses, investments)
    }

    private fun <T> JSONArray?.toObjectList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return (0 until length()).map { mapper(getJSONObject(it)) }
    }

    private fun categoryToJson(c: Category) = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("type", c.type.name)
    }

    private fun categoryFromJson(o: JSONObject) = Category(
        id = o.getLong("id"),
        name = o.getString("name"),
        type = TransactionType.valueOf(o.getString("type"))
    )

    private fun transactionToJson(t: Transaction) = JSONObject().apply {
        put("id", t.id)
        put("type", t.type.name)
        put("amount", t.amount)
        put("date", t.date)
        put("note", t.note)
        put("categoryId", t.categoryId ?: JSONObject.NULL)
        put("recurringExpenseId", t.recurringExpenseId ?: JSONObject.NULL)
    }

    private fun transactionFromJson(o: JSONObject) = Transaction(
        id = o.getLong("id"),
        type = TransactionType.valueOf(o.getString("type")),
        amount = o.getLong("amount"),
        date = o.getLong("date"),
        note = o.optString("note", ""),
        categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
        recurringExpenseId = if (o.isNull("recurringExpenseId")) null else o.getLong("recurringExpenseId")
    )

    private fun recurringToJson(r: RecurringExpense) = JSONObject().apply {
        put("id", r.id)
        put("name", r.name)
        put("amount", r.amount)
        put("dueDay", r.dueDay)
        put("categoryId", r.categoryId ?: JSONObject.NULL)
    }

    private fun recurringFromJson(o: JSONObject) = RecurringExpense(
        id = o.getLong("id"),
        name = o.getString("name"),
        amount = o.getLong("amount"),
        dueDay = o.getInt("dueDay"),
        categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId")
    )

    private fun investmentToJson(i: Investment) = JSONObject().apply {
        put("id", i.id)
        put("name", i.name)
        put("type", i.type.name)
        put("symbol", i.symbol)
        put("quantity", i.quantity)
        put("lastPriceIdr", i.lastPriceIdr ?: JSONObject.NULL)
        put("lastChangePercent", i.lastChangePercent ?: JSONObject.NULL)
        put("lastUpdated", i.lastUpdated ?: JSONObject.NULL)
    }

    private fun investmentFromJson(o: JSONObject) = Investment(
        id = o.getLong("id"),
        name = o.getString("name"),
        type = AssetType.valueOf(o.getString("type")),
        symbol = o.optString("symbol", ""),
        quantity = if (o.has("quantity")) o.optDouble("quantity", 0.0) else 0.0,
        lastPriceIdr = if (o.isNull("lastPriceIdr")) null else o.getDouble("lastPriceIdr"),
        lastChangePercent = if (o.isNull("lastChangePercent")) null else o.getDouble("lastChangePercent"),
        lastUpdated = if (o.isNull("lastUpdated")) null else o.getLong("lastUpdated")
    )
}
