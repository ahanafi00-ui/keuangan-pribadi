package com.ali.keuangan.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Pengeluaran wajib/rutin bulanan, misalnya listrik, WiFi, sewa, atau cicilan.
 * [dueDay] adalah tanggal jatuh tempo (1-31) di setiap bulan.
 */
@Entity(
    tableName = "recurring_expenses",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId")]
)
data class RecurringExpense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val amount: Long,
    val dueDay: Int,
    val categoryId: Long?
)
