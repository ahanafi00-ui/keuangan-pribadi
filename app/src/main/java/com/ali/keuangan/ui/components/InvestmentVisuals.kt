package com.ali.keuangan.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.ui.graphics.vector.ImageVector
import com.ali.keuangan.data.AssetType

fun investmentIconFor(type: AssetType): ImageVector = when (type) {
    AssetType.EMAS -> Icons.Filled.MonetizationOn
    AssetType.KRIPTO -> Icons.Filled.CurrencyBitcoin
    AssetType.SAHAM -> Icons.Filled.ShowChart
    AssetType.KURS -> Icons.Filled.CurrencyExchange
}

fun assetTypeLabel(type: AssetType): String = when (type) {
    AssetType.EMAS -> "Emas"
    AssetType.KRIPTO -> "Kripto"
    AssetType.SAHAM -> "Saham"
    AssetType.KURS -> "Kurs"
}

/** Contoh placeholder kode/simbol yang sesuai jenis aset, ditampilkan di form tambah. */
fun symbolHintFor(type: AssetType): String = when (type) {
    AssetType.EMAS -> "Tidak perlu diisi (harga emas dunia per gram)"
    AssetType.KRIPTO -> "id CoinGecko, misal: bitcoin, ethereum, solana"
    AssetType.SAHAM -> "Kode saham IDX, misal: BBCA, TLKM, BBRI"
    AssetType.KURS -> "Kode mata uang, misal: USD, EUR, SGD, JPY"
}

/** Satuan jumlah kepemilikan sesuai jenis aset, misal "gram" untuk emas. */
fun quantityUnitFor(type: AssetType): String = when (type) {
    AssetType.EMAS -> "gram"
    AssetType.KRIPTO -> "unit koin"
    AssetType.SAHAM -> "lembar"
    AssetType.KURS -> "unit"
}
