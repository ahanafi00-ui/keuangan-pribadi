package com.ali.keuangan.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Satu aset yang dipantau harganya — bisa dipakai sekadar watchlist (biarkan [quantity] = 0),
 * atau dicatat sebagai kepemilikan supaya nilai totalnya (quantity x harga) ikut terhitung.
 * [symbol] artinya beda-beda tergantung [type]:
 *  - KRIPTO: id CoinGecko, misal "bitcoin"
 *  - SAHAM: kode ticker IDX tanpa akhiran, misal "BBCA"
 *  - KURS: kode mata uang ISO, misal "USD"
 *  - EMAS: tidak dipakai (harga emas spot dunia per gram, dikonversi ke Rupiah)
 * [quantity] satuannya mengikuti [type]: gram (EMAS), lembar saham (SAHAM), unit koin (KRIPTO),
 * jumlah mata uang (KURS).
 */
@Entity(tableName = "investments")
data class Investment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: AssetType,
    val symbol: String = "",
    val quantity: Double = 0.0,
    val lastPriceIdr: Double? = null,
    val lastChangePercent: Double? = null,
    val lastUpdated: Long? = null
)
