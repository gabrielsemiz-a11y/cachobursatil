package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.remote.OhlcSeries
import kotlin.math.abs
import kotlin.math.sqrt

data class TechnicalSnapshot(
    val ticker: String,
    val currency: String,
    val lastClose: Double,
    val changePeriodPct: Double,
    val rsi14: Double,
    val sma50: Double,
    val sma200: Double,
    val sma50Series: List<Double?>,
    val sma200Series: List<Double?>,
    val soporte20d: Double,
    val resistencia20d: Double,
    val low52w: Double,
    val high52w: Double,
    val trendLabel: String, // Alcista, Lateral, Bajista
    val speedometerScore: Float, // -1f (Venta fuerte) a +1f (Compra fuerte)
    val tradingViewSummary: String // Venta fuerte, Venta, Neutral, Compra, Compra fuerte
)

object TechnicalEngine {

    fun analyze(series: OhlcSeries): TechnicalSnapshot {
        val closes = series.closes
        val lows = series.lows
        val highs = series.highs
        val last = closes.lastOrNull() ?: 0.0
        val first = closes.firstOrNull() ?: last
        val changePct = if (first > 0.0) ((last - first) / first) * 100.0 else 0.0

        val rsi = computeWilderRsi14(closes)
        val sma50Series = computeSmaSeries(closes, 50)
        val sma200Series = computeSmaSeries(closes, 200)
        val sma50 = sma50Series.lastOrNull() ?: closes.average()
        val sma200 = sma200Series.lastOrNull() ?: closes.average()

        val recentLows = lows.takeLast(20)
        val recentHighs = highs.takeLast(20)
        val soporte = recentLows.minOrNull() ?: last
        val resistencia = recentHighs.maxOrNull() ?: last
        val low52 = lows.minOrNull() ?: last
        val high52 = highs.maxOrNull() ?: last

        val trend = when {
            last > sma50 && sma50 >= sma200 * 0.99 -> "Alcista"
            last < sma50 && sma50 <= sma200 * 1.01 -> "Bajista"
            else -> "Lateral"
        }

        // Puntuación técnica transparente (-1.0 a +1.0)
        var score = 0.0f
        score += when {
            rsi < 30.0 -> 0.45f
            rsi < 42.0 -> 0.20f
            rsi > 72.0 -> -0.45f
            rsi > 62.0 -> -0.20f
            else -> 0.0f
        }
        score += if (last >= sma50) 0.25f else -0.25f
        score += if (last >= sma200) 0.20f else -0.20f
        if (soporte > 0.0 && abs(last - soporte) / soporte <= 0.04) score += 0.15f
        val clamped = score.coerceIn(-1.0f, 1.0f)

        val summary = when {
            clamped >= 0.55f -> "Compra fuerte"
            clamped >= 0.18f -> "Compra"
            clamped <= -0.55f -> "Venta fuerte"
            clamped <= -0.18f -> "Venta"
            else -> "Neutral"
        }

        return TechnicalSnapshot(
            ticker = series.ticker,
            currency = series.currency,
            lastClose = last,
            changePeriodPct = changePct,
            rsi14 = rsi,
            sma50 = sma50,
            sma200 = sma200,
            sma50Series = sma50Series,
            sma200Series = sma200Series,
            soporte20d = soporte,
            resistencia20d = resistencia,
            low52w = low52,
            high52w = high52,
            trendLabel = trend,
            speedometerScore = clamped,
            tradingViewSummary = summary
        )
    }

    /**
     * RSI(14) con suavizado exponencial de Wilder (RMA), coincidente con TradingView.
     */
    fun computeWilderRsi14(closes: List<Double>, period: Int = 14): Double {
        if (closes.size <= period) return 50.0
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1..period) {
            val diff = closes[i] - closes[i - 1]
            if (diff > 0) avgGain += diff else avgLoss += abs(diff)
        }
        avgGain /= period
        avgLoss /= period
        for (i in (period + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) abs(diff) else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
        }
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
    }

    fun computeSmaSeries(closes: List<Double>, window: Int): List<Double?> {
        if (closes.isEmpty()) return emptyList()
        val out = ArrayList<Double?>(closes.size)
        var runningSum = 0.0
        for (i in closes.indices) {
            runningSum += closes[i]
            if (i >= window) runningSum -= closes[i - window]
            if (i >= window - 1) out.add(runningSum / window) else out.add(null)
        }
        return out
    }

    fun createSyntheticSnapshot(ticker: String, price: Double, currency: String): TechnicalSnapshot {
        return TechnicalSnapshot(
            ticker = ticker,
            currency = currency,
            lastClose = price,
            changePeriodPct = 0.0,
            rsi14 = 50.0,
            sma50 = price,
            sma200 = price,
            sma50Series = emptyList(),
            sma200Series = emptyList(),
            soporte20d = price,
            resistencia20d = price,
            low52w = price,
            high52w = price,
            trendLabel = "Lateral",
            speedometerScore = 0.0f,
            tradingViewSummary = "Neutral"
        )
    }
}
