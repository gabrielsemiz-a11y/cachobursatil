package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun OkHttpClient.executeCancellable(request: Request): Response =
    suspendCancellableCoroutine { cont ->
        val call = newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isActive) {
                    cont.resume(response)
                } else {
                    response.close()
                }
            }
        })
    }

class MarketApiClient(private val client: OkHttpClient) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    companion object {
        /** BYMA Open Data suele informar la tasa como fracción decimal (0,24 = 24,0%). */
        fun normalizeCaucionTnaPct(rawRate: Double): Double {
            if (rawRate <= 0.0) return 0.0
            return if (rawRate < 3.0) rawRate * 100.0 else rawRate
        }
    }

    private val arZone = ZoneId.of("America/Argentina/Buenos_Aires")

    companion object {
        private const val DATA912_BASE = "https://data912.com/live"
        private const val DOLAR_API_MEP = "https://dolarapi.com/v1/dolares/bolsa"
        private const val BYMA_CAUCIONES_URL =
            "https://open.bymadata.com.ar/vanoms-be-core/rest/api/bymadata/free/cauciones"
    }

    fun isBymaMarketOpenNow(now: ZonedDateTime = ZonedDateTime.now(arZone)): Boolean {
        if (now.dayOfWeek.value >= 6) return false
        val t = now.toLocalTime()
        return !t.isBefore(LocalTime.of(10, 30)) && !t.isAfter(LocalTime.of(17, 15))
    }

    suspend fun fetchMep(): MepQuote = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(DOLAR_API_MEP)
            .header("User-Agent", "CachoBursatilAndroid/4.0")
            .build()
        client.executeCancellable(req).use { res ->
            if (!res.isSuccessful) throw IOException("No se pudo consultar el dólar MEP.")
            val body = res.body?.string().orEmpty()
            val obj = json.parseToJsonElement(body).jsonObject
            val compra = obj["compra"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val venta = obj["venta"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val promedio = when {
                compra > 0.0 && venta > 0.0 -> (compra + venta) / 2.0
                venta > 0.0 -> venta
                else -> compra
            }
            MepQuote(
                compra = compra,
                venta = venta,
                precio = promedio,
                fechaActualizacion = obj["fechaActualizacion"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }
    }

    suspend fun fetchCaucionCurve(): CaucionCurve = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val bodyJson = """{"excludeZeroPxAndQty":true}"""
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val req = Request.Builder()
            .url(BYMA_CAUCIONES_URL)
            .post(bodyJson)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("User-Agent", "CachoBursatilAndroid/4.0")
            .build()

        runCatching {
            client.executeCancellable(req).use { res ->
                if (!res.isSuccessful) {
                    return@withContext CaucionCurve(fetchedAtEpochMillis = nowMs)
                }
                val raw = res.body?.string().orEmpty()
                parseBymaCaucionesJson(raw, nowMs)
            }
        }.getOrElse {
            CaucionCurve(fetchedAtEpochMillis = nowMs)
        }
    }

    fun parseBymaCaucionesJson(raw: String, nowMs: Long = System.currentTimeMillis()): CaucionCurve {
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull()
            ?: return CaucionCurve(fetchedAtEpochMillis = nowMs)
        val arr: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> root["data"]?.jsonArray ?: return CaucionCurve(fetchedAtEpochMillis = nowMs)
            else -> return CaucionCurve(fetchedAtEpochMillis = nowMs)
        }

        val todayAr = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMs), arZone).toLocalDate()
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss")

        // Acumular tasas ponderadas por volumen para cauciones en ARS dentro de los últimos 60 minutos
        val weightedSumByDay = mutableMapOf<Int, Double>()
        val weightTotalByDay = mutableMapOf<Int, Double>()
        var latestTradeMs = 0L
        var latestTradeHourStr = ""

        arr.forEach { el ->
            val obj = el.jsonObject
            val ccy = obj["denominationCcy"]?.jsonPrimitive?.contentOrNull?.uppercase().orEmpty()
            if (ccy != "ARS") return@forEach

            val days = obj["daysToMaturity"]?.jsonPrimitive?.intOrNull ?: return@forEach
            if (days <= 0) return@forEach

            val rawRate = obj["trade"]?.jsonPrimitive?.doubleOrNull
                ?: obj["vwap"]?.jsonPrimitive?.doubleOrNull
                ?: obj["settlementPrice"]?.jsonPrimitive?.doubleOrNull
                ?: obj["closingPrice"]?.jsonPrimitive?.doubleOrNull
                ?: 0.0
            if (rawRate <= 0.0) return@forEach
            val rate = normalizeCaucionTnaPct(rawRate)

            val tradeHourRaw = obj["tradeHour"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (tradeHourRaw.isBlank()) return@forEach

            val parsedTime = runCatching { LocalTime.parse(tradeHourRaw, timeFmt) }.getOrNull()
                ?: runCatching { LocalTime.parse(tradeHourRaw) }.getOrNull()
                ?: return@forEach

            val tradeZdt = ZonedDateTime.of(todayAr, parsedTime, arZone)
            val tradeMs = tradeZdt.toInstant().toEpochMilli()
            val ageMs = nowMs - tradeMs
            // Solo aceptar operaciones reales de la última hora (con 5 min de tolerancia de reloj)
            if (ageMs < -5 * 60_000L || ageMs > 60L * 60L * 1000L) return@forEach

            val vol = (obj["volumeAmount"]?.jsonPrimitive?.doubleOrNull ?: 1.0).coerceAtLeast(1.0)
            weightedSumByDay[days] = (weightedSumByDay[days] ?: 0.0) + (rate * vol)
            weightTotalByDay[days] = (weightTotalByDay[days] ?: 0.0) + vol

            if (tradeMs > latestTradeMs) {
                latestTradeMs = tradeMs
                latestTradeHourStr = tradeHourRaw.take(5)
            }
        }

        if (weightedSumByDay.isEmpty() || latestTradeMs <= 0L) {
            return CaucionCurve(fetchedAtEpochMillis = nowMs)
        }

        val ratesByDay = weightedSumByDay.mapValues { (d, sum) ->
            sum / (weightTotalByDay[d] ?: 1.0)
        }

        val tna1 = ratesByDay[1] ?: ratesByDay.entries.firstOrNull { it.key in 1..3 }?.value ?: 0.0
        val tna7 = ratesByDay[7] ?: ratesByDay.entries.firstOrNull { it.key in 5..9 }?.value ?: tna1
        val tna30 = ratesByDay[30] ?: ratesByDay.entries.firstOrNull { it.key in 25..35 }?.value ?: tna7

        return CaucionCurve(
            tna1Dia = tna1,
            tna7Dias = tna7,
            tna30Dias = tna30,
            ratesByDay = ratesByDay,
            lastTradeEpochMillis = latestTradeMs,
            lastTradeHourAr = latestTradeHourStr,
            sourceLabel = "BYMA",
            fetchedAtEpochMillis = nowMs
        )
    }

    suspend fun fetchQuotes(category: MarketCategory): List<MarketQuote> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$DATA912_BASE/${category.endpoint}")
            .header("User-Agent", "CachoBursatilAndroid/4.0")
            .build()

        client.executeCancellable(req).use { res ->
            if (!res.isSuccessful) {
                throw IOException("No se pudieron actualizar las cotizaciones de ${category.label}.")
            }
            val body = res.body?.string().orEmpty()
            val arr = json.parseToJsonElement(body).jsonArray
            arr.mapNotNull { el ->
                val obj = el.jsonObject
                val ticker = obj["symbol"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
                    ?: return@mapNotNull null
                val price = obj["c"]?.jsonPrimitive?.doubleOrNull
                    ?: obj["px_bid"]?.jsonPrimitive?.doubleOrNull
                    ?: return@mapNotNull null
                if (price <= 0.0) return@mapNotNull null

                val changePct = obj["pct_change"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val volume = obj["v"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val bid = obj["px_bid"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val ask = obj["px_ask"]?.jsonPrimitive?.doubleOrNull ?: 0.0

                val currency = detectCurrency(ticker, category)
                val escalaVn = detectScaleVn(category, currency, price)

                MarketQuote(
                    ticker = ticker,
                    price = price,
                    changePct = changePct,
                    volume = volume,
                    bid = bid,
                    ask = ask,
                    currency = currency,
                    assetType = category.assetType,
                    escalaVn = escalaVn
                )
            }
                .distinctBy { "${it.ticker}_${it.currency}" }
                .sortedByDescending { it.volume }
        }
    }

    fun detectCurrency(ticker: String, category: MarketCategory): String {
        val clean = ticker.trim().uppercase()
        if (clean.length >= 4) {
            if (clean.endsWith("C") && category in setOf(MarketCategory.BONOS, MarketCategory.ONS, MarketCategory.CEDEARS, MarketCategory.LETRAS)) {
                return "CCL"
            }
            if (clean.endsWith("D") && category in setOf(MarketCategory.BONOS, MarketCategory.ONS, MarketCategory.CEDEARS, MarketCategory.LETRAS)) {
                return "USD"
            }
            if (category == MarketCategory.ONS && clean.endsWith("O")) {
                return "USD"
            }
        }
        return "ARS"
    }

    private fun detectScaleVn(category: MarketCategory, currency: String, price: Double): Int {
        if (category !in setOf(MarketCategory.BONOS, MarketCategory.LETRAS, MarketCategory.ONS)) return 1
        // En BYMA/Data912 los bonos, letras y ONs en ARS y USD cotizan por cada 100 VN
        return if (currency == "ARS" || price >= 10.0) 100 else 100
    }
}
