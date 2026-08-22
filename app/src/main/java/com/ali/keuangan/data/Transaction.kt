package com.ali.keuangan.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Satu catatan transaksi (pemasukan atau pengeluaran).
 * [date] disimpan sebagai epoch millis (UTC) supaya mudah diurutkan & difilter per bulan.
 * [amount] disimpan dalam Rupiah penuh (tanpa desimal).
 * [recurringExpenseId] terisi kalau transaksi ini berasal dari "Tandai Lunas" pengeluaran
 * wajib (misal listrik/WiFi), supaya status lunas bulan berjalan bisa dilacak.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RecurringExpense::class,
            parentColumns = ["id"],
            childColumns = ["recurringExpenseId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("recurringExpenseId")]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: TransactionType,
    val amount: Long,
    val date: Long,
    val note: String = "",
    val categoryId: Long?,
    val recurringExpenseId: Long? = null
)
