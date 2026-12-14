package com.cachobursatil.android.domain.engine

import kotlin.math.ln
import kotlin.math.sqrt

data class TechnicalSnapshot(
    val ticker: String,
    val currencyResolved: String,
    val lastClose: Double,
    val monthlyReturnPct: Double,
    val annualizedVolatilityPct: Double,
    val rsi14: Double,
    val sma50: Double?,
    val sma200: Double?,
    val macdHistogram: Double,
    val bollingerStatus: String,
    val soporte20d: Double,
    val resistencia20d: Double,
    val low52w: Double,
    val high52w: Double,
    val buffettScore: Int?,
    val buffettLabel: String,
    val megatendencia: String,
    val gaugeCode: String,
    val gaugeLabel: String
)

object TechnicalEngine {
    private val coreEtfs = setOf(
        "SPY", "QQQ", "VOO", "SMH", "EWZ", "DIA", "IWM", "EEM",
        "XLE", "XLF", "XLK", "GLD", "SLV", "TLT", "ARKK", "VEA"
    )

    private val finkMegatrends = mapOf(
        "NVDA" to "IA y Semiconductores",
        "MSFT" to "IA y Nube",
        "GOOGL" to "IA y Nube",
        "AMZN" to "IA y Comercio Global",
        "META" to "IA y Plataformas",
        "AMD" to "IA y Semiconductores",
        "AVGO" to "IA y Semiconductores",
        "TSM" to "IA y Semiconductores",
        "SMH" to "IA y Semiconductores",
        "MELI" to "Fintech y LatAm",
        "NU" to "Fintech y LatAm",
        "SPY" to "Núcleo Global (Fink)",
        "QQQ" to "Núcleo Tech (Fink)",
        "VOO" to "Núcleo Global (Fink)",
        "VIST" to "Energía y Transición",
        "YPF" to "Energía y Transición",
        "YPFD" to "Energía y Transición",
        "PAMP" to "Energía y Transición",
        "XLE" to "Energía y Transición",
        "AAPL" to "Calidad Global",
        "BRK.B" to "Valor Defensivo",
        "KO" to "Consumo Defensivo",
        "WMT" to "Consumo Defensivo"
    )

    fun isCoreEtf(ticker: String): Boolean = ticker.trim().uppercase().removeSuffix(".BA") in coreEtfs

    fun getMegatrend(ticker: String): String {
        val base = ticker.trim().uppercase().removeSuffix(".BA")
        return finkMegatrends[base] ?: "Satélite / Diversificación"
    }

    fun computeBuffettLabel(ticker: String, closes: List<Double>): Pair<Int?, String> {
        if (isCoreEtf(ticker)) return null to "ETF Core (N/A)"
        if (closes.size < 40) return 3 to "3/5"
        val annualChange = ((closes.last() - closes.first()) / closes.first()) * 100.0
        val sma200 = computeSma(closes, 200)
        var score = 3
        if (annualChange >= 15.0) score += 1
        if (sma200 != null && closes.last() > sma200) score += 1
        if (annualChange <= -20.0) score -= 1
        val clamped = score.coerceIn(1, 5)
        return clamped to "$clamped/5"
    }

    fun computeSma(values: List<Double>, period: Int): Double? {
        if (values.size < period || period <= 0) return null
        return values.takeLast(period).average()
    }

    fun computeEmaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty() || period <= 0) return emptyList()
        val k = 2.0 / (period + 1.0)
        val out = ArrayList<Double>(values.size)
        var ema = values.first()
        out.add(ema)
        for (i in 1 until values.size) {
            ema = (values[i] * k) + (ema * (1.0 - k))
            out.add(ema)
        }
        return out
    }

    fun computeRsi14(closes: List<Double>): Double {
        if (closes.size < 15) return 50.0
        var gains = 0.0
        var losses = 0.0
        val start = closes.size - 14
        for (i in start until closes.size) {
            val diff = closes[i] - closes[i - 1]
            if (diff > 0) gains += diff else losses -= diff
        }
        val avgGain = gains / 14.0
        val avgLoss = losses / 14.0
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
    }

    fun computeMacdHistogram(closes: List<Double>): Double {
        if (closes.size < 35) return 0.0
        val ema12 = computeEmaSeries(closes, 12)
        val ema26 = computeEmaSeries(closes, 26)
        val macdLine = ema12.indices.map { ema12[it] - ema26[it] }
        val signalLine = computeEmaSeries(macdLine, 9)
        return macdLine.last() - signalLine.last()
    }

    fun computeAnnualizedVolatilityPct(closes: List<Double>): Double {
        if (closes.size < 10) return 28.0
        val logRets = (1 until closes.size).mapNotNull { i ->
            if (closes[i] > 0.0 && closes[i - 1] > 0.0) ln(closes[i] / closes[i - 1]) else null
        }
        if (logRets.size < 5) return 28.0
        val mean = logRets.average()
        val variance = logRets.map { (it - mean) * (it - mean) }.average()
        return (sqrt(variance) * sqrt(252.0) * 100.0).coerceIn(5.0, 150.0)
    }

    fun analyzeSeries(
        ticker: String,
        currency: String,
        closes: List<Double>,
        lows: List<Double> = closes,
        highs: List<Double> = closes
    ): TechnicalSnapshot {
        val cleanTicker = ticker.trim().uppercase()
        val last = closes.lastOrNull() ?: 0.0
        val ref21 = if (closes.size > 21) closes[closes.size - 22] else closes.firstOrNull() ?: last
        val monthlyRet = if (ref21 > 0.0) ((last - ref21) / ref21) * 100.0 else 0.0
        val volPct = computeAnnualizedVolatilityPct(closes)
        val rsi = computeRsi14(closes)
        val sma50 = computeSma(closes, 50)
        val sma200 = computeSma(closes, 200)
        val macdHist = computeMacdHistogram(closes)

        val recent20 = closes.takeLast(20)
        val mean20 = recent20.average()
        val std20 = sqrt(recent20.map { (it - mean20) * (it - mean20) }.average())
        val bollinger = when {
            last <= mean20 - 2.0 * std20 -> "Sobreventa"
            last >= mean20 + 2.0 * std20 -> "Sobrecompra"
            else -> "Banda media"
        }

        val soporte20d = lows.takeLast(20).minOrNull() ?: last
        val resistencia20d = highs.takeLast(20).maxOrNull() ?: last
        val low52w = lows.minOrNull() ?: last
        val high52w = highs.maxOrNull() ?: last

        var techPoints = 0
        if (rsi < 35.0) techPoints += 2
        else if (rsi < 48.0) techPoints += 1
        else if (rsi > 72.0) techPoints -= 2
        else if (rsi > 62.0) techPoints -= 1
        if (sma50 != null) techPoints += if (last > sma50) 1 else -1
        if (sma200 != null) techPoints += if (last > sma200) 1 else -1
        if (macdHist > 0.0) techPoints += 1 else if (macdHist < 0.0) techPoints -= 1

        val (gaugeCode, gaugeLabel) = when {
            techPoints >= 3 -> "COMPRA_FUERTE" to "Compra fuerte"
            techPoints >= 1 -> "COMPRA" to "Compra"
            techPoints <= -3 -> "VENTA_FUERTE" to "Venta fuerte"
            techPoints <= -1 -> "VENDER" to "Vender"
            else -> "MANTENER" to "Mantener"
        }

        val (buffettScore, buffettLabel) = computeBuffettLabel(cleanTicker, closes)

        return TechnicalSnapshot(
            ticker = cleanTicker,
            currencyResolved = currency,
            lastClose = last,
            monthlyReturnPct = monthlyRet,
            annualizedVolatilityPct = volPct,
            rsi14 = rsi,
            sma50 = sma50,
            sma200 = sma200,
            macdHistogram = macdHist,
            bollingerStatus = bollinger,
            soporte20d = soporte20d,
            resistencia20d = resistencia20d,
            low52w = low52w,
            high52w = high52w,
            buffettScore = buffettScore,
            buffettLabel = buffettLabel,
            megatendencia = getMegatrend(cleanTicker),
            gaugeCode = gaugeCode,
            gaugeLabel = gaugeLabel
        )
    }
}
