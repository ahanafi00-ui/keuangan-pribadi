package com.ali.keuangan.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Kategori transaksi, misalnya "Makanan" atau "Gaji". */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: TransactionType
)
