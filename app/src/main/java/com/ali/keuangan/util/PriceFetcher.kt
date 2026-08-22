package com.ali.keuangan.util

import com.ali.keuangan.data.AssetType
import com.ali.keuangan.data.Investment
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Ambil harga terkini untuk satu [Investment] dari API publik gratis (tanpa API key).
 * Murni untuk menampilkan informasi harga — tidak menghasilkan rekomendasi beli/jual apa pun.
 */
object PriceFetcher {

    data class PriceResult(val priceIdr: Double, val changePercent: Double?)

    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
    private const val GRAMS_PER_TROY_OUNCE = 31.1034768

    suspend fun fetch(investment: Investment): Result<PriceResult> = withContext(Dispatchers.IO) {
        try {
            val result = when (investment.type) {
                AssetType.KRIPTO -> fetchCrypto(investment.symbol)
                AssetType.KURS -> fetchKurs(investment.symbol)
                AssetType.EMAS -> fetchEmas()
                AssetType.SAHAM -> fetchSaham(investment.symbol)
            }
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchCrypto(coingeckoId: String): PriceResult {
        val json = getJson(
            "https://api.coingecko.com/api/v3/simple/price?ids=$coingeckoId&vs_currencies=idr&include_24hr_change=true"
        )
        if (!json.has(coingeckoId)) {
            throw IOException("Kode kripto \"$coingeckoId\" tidak ditemukan")
        }
        val coin = json.getJSONObject(coingeckoId)
        val price = coin.getDouble("idr")
        val change = if (coin.has("idr_24h_change")) coin.getDouble("idr_24h_change") else null
        return PriceResult(price, change)
    }

    private fun fetchKurs(currencyCode: String): PriceResult {
        val json = getJson("https://open.er-api.com/v6/latest/${currencyCode.uppercase()}")
        if (json.optString("result") != "success") {
            throw IOException("Kode mata uang \"$currencyCode\" tidak dikenali")
        }
        val price = json.getJSONObject("rates").getDouble("IDR")
        return PriceResult(price, null)
    }

    private fun fetchEmas(): PriceResult {
        val goldJson = getJson("https://api.gold-api.com/price/XAU")
        val usdPerOz = goldJson.getDouble("price")
        val fxJson = getJson("https://open.er-api.com/v6/latest/USD")
        val usdToIdr = fxJson.getJSONObject("rates").getDouble("IDR")
        val pricePerGramIdr = (usdPerOz / GRAMS_PER_TROY_OUNCE) * usdToIdr
        return PriceResult(pricePerGramIdr, null)
    }

    private fun fetchSaham(ticker: String): PriceResult {
        val cleanTicker = ticker.uppercase().removeSuffix(".JK")
        val json = getJson(
            "https://query1.finance.yahoo.com/v8/finance/chart/$cleanTicker.JK",
            withUserAgent = true
        )
        val results = json.getJSONObject("chart").optJSONArray("result")
        if (results == null || results.length() == 0) {
            throw IOException("Kode saham \"$cleanTicker\" tidak ditemukan")
        }
        val meta = results.getJSONObject(0).getJSONObject("meta")
        val price = meta.getDouble("regularMarketPrice")
        val prevClose = when {
            meta.has("chartPreviousClose") -> meta.getDouble("chartPreviousClose")
            meta.has("previousClose") -> meta.getDouble("previousClose")
            else -> null
        }
        val change = if (prevClose != null && prevClose != 0.0) {
            ((price - prevClose) / prevClose) * 100
        } else null
        return PriceResult(price, change)
    }

    private fun getJson(urlString: String, withUserAgent: Boolean = false): JSONObject {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.requestMethod = "GET"
        if (withUserAgent) connection.setRequestProperty("User-Agent", USER_AGENT)
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Server balas HTTP $code")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
