package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

class YahooFinanceClient(private val client: OkHttpClient) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val localBymaSet = setOf(
        "YPFD", "GGAL", "PAMP", "BMA", "TXAR", "ALUA", "COME", "CEPU",
        "TGSU2", "TGNO4", "EDN", "TRAN", "CRES", "LOMA", "MIRG", "SUPV",
        "BBAR", "BYMA", "VALO", "METR", "CVH", "TECO2", "IRSA"
    )

    fun mapCandidateSymbols(ticker: String): List<String> {
        val clean = ticker.trim().uppercase()
        val normalizedDot = clean.replace('.', '-') // BRK.B -> BRK-B
        return when {
            clean in localBymaSet -> listOf("$clean.BA", clean)
            clean.endsWith(".BA") -> listOf(clean)
            normalizedDot != clean -> listOf(normalizedDot, clean, "$clean.BA")
            else -> listOf(clean, "$clean.BA")
        }.distinct()
    }

    suspend fun fetchHistory(
        ticker: String,
        range: ChartRange = ChartRange.A1
    ): OhlcSeries? = withContext(Dispatchers.IO) {
        val candidates = mapCandidateSymbols(ticker)
        for (sym in candidates) {
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/$sym?range=${range.yahooRange}&interval=${range.yahooInterval}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
                .build()

            val parsed = runCatching {
                client.executeCancellable(req).use { res ->
                    if (!res.isSuccessful) return@use null
                    val raw = res.body?.string().orEmpty()
                    parseChartResponse(raw, ticker.trim().uppercase(), range)
                }
            }.getOrNull()

            if (parsed != null && parsed.closes.size >= 5) {
                return@withContext parsed
            }
        }
        null
    }

    private fun parseChartResponse(raw: String, originalTicker: String, range: ChartRange): OhlcSeries? {
        val root = json.parseToJsonElement(raw).jsonObject
        val resultArr = root["chart"]?.jsonObject?.get("result")?.jsonArray ?: return null
        if (resultArr.isEmpty()) return null
        val first = resultArr[0].jsonObject
        val meta = first["meta"]?.jsonObject
        val currency = meta?.get("currency")?.jsonPrimitive?.contentOrNull?.uppercase() ?: "USD"
        val tsArr = first["timestamp"]?.jsonArray ?: return null
        val quote = first["indicators"]?.jsonObject?.get("quote")?.jsonArray
            ?.firstOrNull()?.jsonObject ?: return null

        val closeArr = quote["close"]?.jsonArray ?: return null
        val lowArr = quote["low"]?.jsonArray
        val highArr = quote["high"]?.jsonArray

        val timestamps = mutableListOf<Long>()
        val closes = mutableListOf<Double>()
        val lows = mutableListOf<Double>()
        val highs = mutableListOf<Double>()

        val count = minOf(tsArr.size, closeArr.size)
        for (i in 0 until count) {
            val c = closeArr[i].jsonPrimitive.doubleOrNull ?: continue
            if (c <= 0.0) continue
            val ts = tsArr[i].jsonPrimitive.longOrNull ?: continue
            val l = lowArr?.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 } ?: c
            val h = highArr?.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 } ?: c
            timestamps.add(ts)
            closes.add(c)
            lows.add(minOf(l, c))
            highs.add(maxOf(h, c))
        }

        return OhlcSeries(
            ticker = originalTicker,
            currency = currency,
            range = range,
            timestamps = timestamps,
            closes = closes,
            lows = lows,
            highs = highs
        )
    }
}
