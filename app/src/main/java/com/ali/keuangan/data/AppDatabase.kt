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
    entities = [Category::class, Transaction::class, RecurringExpense::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao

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
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Isi kategori default sekali saat database pertama kali dibuat.
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = getInstance(context).categoryDao()
                            defaultCategories().forEach { dao.insert(it) }
                        }
                    }
                }).build().also { INSTANCE = it }
            }
        }

        private fun defaultCategories(): List<Category> = listOf(
            Category(name = "Gaji", type = TransactionType.PEMASUKAN),
            Category(name = "Bonus", type = TransactionType.PEMASUKAN),
            Category(name = "Lainnya", type = TransactionType.PEMASUKAN),
            Category(name = "Makanan", type = TransactionType.PENGELUARAN),
            Category(name = "Transportasi", type = TransactionType.PENGELUARAN),
            Category(name = "Belanja", type = TransactionType.PENGELUARAN),
            Category(name = "Tagihan", type = TransactionType.PENGELUARAN),
            Category(name = "Hiburan", type = TransactionType.PENGELUARAN),
            Category(name = "Lainnya", type = TransactionType.PENGELUARAN)
        )
    }
}
