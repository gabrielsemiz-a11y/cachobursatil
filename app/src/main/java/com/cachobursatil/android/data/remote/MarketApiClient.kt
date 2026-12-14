package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class MarketApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private fun nowHour(): String = LocalTime.now().format(hourFormatter)

    private fun getString(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CachoBursatilAndroid/3.0")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                throw IllegalStateException("HTTP ${res.code} en $url")
            }
            return res.body?.string().orEmpty()
        }
    }

    suspend fun fetchMep(fallbackMep: Double = 0.0): MepSnapshot = withContext(Dispatchers.IO) {
        try {
            val body = getString("https://dolarapi.com/v1/dolares/bolsa")
            val parsed = json.decodeFromString<DolarApiBolsaResponse>(body)
            val price = parsed.venta ?: parsed.compra ?: fallbackMep
            MepSnapshot(precio = price, fuente = "DolarApi", actualizadoHora = nowHour())
        } catch (_: Exception) {
            MepSnapshot(precio = fallbackMep, fuente = "Sin dato en vivo", actualizadoHora = nowHour())
        }
    }

    /**
     * Regla estricta: NUNCA inventa una tasa por defecto (como 24%).
     * Si no hay dato en vivo de mercado en la ultima hora, devuelve 0.0%.
     */
    suspend fun fetchCaucionCurve(): CaucionCurveSnapshot = withContext(Dispatchers.IO) {
        try {
            val body = getString("https://data912.com/live/arg_cauciones")
            val raw = json.decodeFromString<List<Data912CaucionItem>>(body)
            val arsRates = raw
                .filter { item ->
                    val curr = (item.currency ?: item.moneda ?: "ARS").uppercase()
                    curr == "ARS" || curr == "PESOS"
                }
                .mapNotNull { item ->
                    val d = item.days ?: item.plazo ?: return@mapNotNull null
                    val rate = item.tna ?: item.c ?: return@mapNotNull null
                    if (d in 1..60 && rate in 0.1..300.0) CaucionTermPoint(d, rate) else null
                }
                .groupBy { it.dias }
                .map { (days, list) -> CaucionTermPoint(days, list.map { it.tna }.average()) }
                .sortedBy { it.dias }

            if (arsRates.isNotEmpty()) {
                val tna1d = arsRates.firstOrNull { it.dias == 1 }?.tna ?: arsRates.first().tna
                return@withContext CaucionCurveSnapshot(
                    tna1Dia = tna1d,
                    curva = arsRates,
                    fuente = "Data912",
                    actualizadoHora = nowHour(),
                    fetchedAtEpochMs = System.currentTimeMillis()
                )
            }
        } catch (_: Exception) {
            // Sin tasa inventada: cae a 0.0%
        }

        CaucionCurveSnapshot(
            tna1Dia = 0.0,
            curva = emptyList(),
            fuente = "Sin dato en vivo (última hora)",
            actualizadoHora = nowHour(),
            fetchedAtEpochMs = 0L
        )
    }

    suspend fun fetchQuotes(category: AssetCategory): List<MarketQuote> = withContext(Dispatchers.IO) {
        val endpoint = when (category) {
            AssetCategory.CEDEAR -> "https://data912.com/live/arg_cedears"
            AssetCategory.ACCION -> "https://data912.com/live/arg_stocks"
            AssetCategory.BONO -> "https://data912.com/live/arg_bonds"
            AssetCategory.LETRA -> "https://data912.com/live/arg_notes"
            AssetCategory.ON -> "https://data912.com/live/arg_corp"
        }

        try {
            val body = getString(endpoint)
            val items = json.decodeFromString<List<Data912RawItem>>(body)
            items.mapNotNull { row ->
                val sym = row.symbol?.trim()?.uppercase().orEmpty()
                val px = row.c ?: row.pxBid ?: row.pxAsk ?: 0.0
                if (sym.isEmpty() || px <= 0.0) return@mapNotNull null
                val isUsdTicker = sym.endsWith("D") && sym.length >= 4 &&
                    (category == AssetCategory.BONO || category == AssetCategory.ON)
                val parityEstimate = if (category == AssetCategory.ON && isUsdTicker && px in 40.0..140.0) {
                    px
                } else {
                    null
                }
                MarketQuote(
                    ticker = sym,
                    category = category,
                    price = px,
                    changePct = row.pctChange,
                    volume = row.v ?: 0.0,
                    moneda = if (isUsdTicker) "USD" else "ARS",
                    paridadPct = parityEstimate,
                    source = "Data912"
                )
            }.sortedByDescending { it.volume }.take(60)
        } catch (_: Exception) {
            emptyList()
        }
    }
}
