package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class YahooChartSeries(
    val symbolResolved: String,
    val currency: String,
    val closes: List<Double>,
    val lows: List<Double>,
    val highs: List<Double>
)

class YahooFinanceClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchDailySeries(ticker: String): YahooChartSeries? = withContext(Dispatchers.IO) {
        val clean = ticker.trim().uppercase()
        if (clean.isEmpty()) return@withContext null

        val candidates = if (clean.endsWith(".BA")) {
            listOf(clean)
        } else {
            listOf(clean, "$clean.BA")
        }

        for (sym in candidates) {
            val parsed = fetchSingleSymbol(sym)
            if (parsed != null && parsed.closes.size >= 15) {
                return@withContext parsed
            }
        }
        null
    }

    private fun fetchSingleSymbol(symbol: String): YahooChartSeries? {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?range=1y&interval=1d"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) CachoBursatil/2.0")
            .build()
        return try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val body = res.body?.string().orEmpty()
                val root = json.parseToJsonElement(body).jsonObject
                val result = root["chart"]?.jsonObject
                    ?.get("result")?.jsonArray
                    ?.firstOrNull()?.jsonObject ?: return null

                val meta = result["meta"]?.jsonObject
                val currency = meta?.get("currency")?.jsonPrimitive?.content ?: "USD"
                val quote = result["indicators"]?.jsonObject
                    ?.get("quote")?.jsonArray
                    ?.firstOrNull()?.jsonObject ?: return null

                val closes = extractDoubles(quote, "close")
                val lows = extractDoubles(quote, "low")
                val highs = extractDoubles(quote, "high")
                YahooChartSeries(
                    symbolResolved = symbol,
                    currency = currency,
                    closes = closes,
                    lows = if (lows.size == closes.size) lows else closes,
                    highs = if (highs.size == closes.size) highs else closes
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractDoubles(quote: JsonObject, key: String): List<Double> {
        val arr = quote[key]?.jsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            el.jsonPrimitive.doubleOrNull?.takeIf { it > 0.0 && !it.isNaN() }
        }
    }
}
