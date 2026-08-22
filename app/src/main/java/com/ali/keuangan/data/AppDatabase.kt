package com.ali.keuangan.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Category::class, Transaction::class, RecurringExpense::class, Investment::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao
    abstract fun investmentDao(): InvestmentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "keuangan.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            // Dicek setiap kali database dibuka (bukan cuma sekali saat dibuat):
                            // kategori default yang belum ada (misal baru ditambahkan di update
                            // aplikasi) otomatis dilengkapi, tanpa mengganggu data yang sudah ada.
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).categoryDao()
                                val existingKeys = dao.getAllOnce()
                                    .map { it.name.trim().lowercase() to it.type }
                                    .toSet()
                                defaultCategories()
                                    .filter { (it.name.trim().lowercase() to it.type) !in existingKeys }
                                    .forEach { dao.insert(it) }
                            }
                        }
                    }).build().also { INSTANCE = it }
            }
        }

        private fun defaultCategories(): List<Category> = listOf(
            Category(name = "Gaji Bulanan", type = TransactionType.PEMASUKAN),
            Category(name = "Bonus", type = TransactionType.PEMASUKAN),
            Category(name = "Kerja Harian", type = TransactionType.PEMASUKAN),
            Category(name = "Hasil Investasi", type = TransactionType.PEMASUKAN),
            Category(name = "Hadiah", type = TransactionType.PEMASUKAN),
            Category(name = "Lainnya", type = TransactionType.PEMASUKAN),
            Category(name = "Makanan", type = TransactionType.PENGELUARAN),
            Category(name = "Transportasi", type = TransactionType.PENGELUARAN),
            Category(name = "Belanja", type = TransactionType.PENGELUARAN),
            Category(name = "Tagihan", type = TransactionType.PENGELUARAN),
            Category(name = "Kesehatan", type = TransactionType.PENGELUARAN),
            Category(name = "Pendidikan", type = TransactionType.PENGELUARAN),
            Category(name = "Hiburan", type = TransactionType.PENGELUARAN),
            Category(name = "Asuransi", type = TransactionType.PENGELUARAN),
            Category(name = "Donasi", type = TransactionType.PENGELUARAN),
            Category(name = "Cicilan / Utang", type = TransactionType.PENGELUARAN),
            Category(name = "Lainnya", type = TransactionType.PENGELUARAN)
        )
    }
}
