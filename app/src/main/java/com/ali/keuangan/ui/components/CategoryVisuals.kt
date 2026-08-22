package com.ali.keuangan.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.ui.graphics.vector.ImageVector

/** Pilih ikon yang cocok berdasarkan nama kategori, dengan fallback ikon umum. */
fun categoryIconFor(name: String?): ImageVector {
    val n = name?.lowercase().orEmpty()
    return when {
        n.contains("makan") || n.contains("food") -> Icons.Filled.Restaurant
        n.contains("transport") || n.contains("bensin") || n.contains("bbm") -> Icons.Filled.DirectionsCar
        n.contains("belanja") || n.contains("shop") -> Icons.Filled.ShoppingBag
        n.contains("tagihan") || n.contains("bill") -> Icons.Filled.ReceiptLong
        n.contains("hiburan") || n.contains("film") || n.contains("movie") -> Icons.Filled.Movie
        n.contains("gaji") || n.contains("bonus") || n.contains("salary") -> Icons.Filled.Payments
        n.contains("listrik") || n.contains("token") -> Icons.Filled.Bolt
        n.contains("wifi") || n.contains("internet") -> Icons.Filled.Wifi
        n.contains("sewa") || n.contains("kos") || n.contains("kontrak") || n.contains("rumah") -> Icons.Filled.Home
        n.contains("sekolah") || n.contains("kuliah") || n.contains("pendidikan") -> Icons.Filled.School
        n.contains("kesehatan") || n.contains("obat") || n.contains("dokter") -> Icons.Filled.LocalHospital
        n.contains("hadiah") || n.contains("gift") -> Icons.Filled.CardGiftcard
        else -> Icons.Filled.Category
    }
}
