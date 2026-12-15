package com.cachobursatil.android.data.remote

import com.cachobursatil.android.data.security.AiProviderOption
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

enum class MarketCategory(val label: String, val endpoint: String, val assetType: String) {
    CEDEARS("CEDEARs", "arg_cedears", "CEDEAR"),
    ACCIONES("Acciones", "arg_stocks", "ACCION"),
    BONOS("Bonos", "arg_bonds", "BONO"),
    LETRAS("Letras", "arg_notes", "LETRA"),
    ONS("ONs", "arg_corp", "ON")
}

enum class ChartRange(val label: String, val yahooRange: String, val yahooInterval: String) {
    D1("1D", "1d", "5m"),
    S1("1S", "5d", "30m"),
    M1("1M", "1mo", "1d"),
    M6("6M", "6mo", "1d"),
    A1("1A", "1y", "1d")
}

data class MarketQuote(
    val ticker: String,
    val price: Double,
    val changePct: Double,
    val volume: Double,
    val bid: Double,
    val ask: Double,
    val currency: String, // ARS, USD, CCL
    val assetType: String,
    val escalaVn: Int = 1 // 1 o 100 para renta fija
)

data class MepQuote(
    val compra: Double = 0.0,
    val venta: Double = 0.0,
    val precio: Double = 0.0,
    val fechaActualizacion: String = ""
)

data class CaucionCurve(
    val tna1Dia: Double = 0.0,
    val tna7Dias: Double = 0.0,
    val tna30Dias: Double = 0.0,
    val ratesByDay: Map<Int, Double> = emptyMap(),
    val lastTradeEpochMillis: Long = 0L,
    val lastTradeHourAr: String = "",
    val sourceLabel: String = "BYMA",
    val fetchedAtEpochMillis: Long = 0L
) {
    fun isFreshWithinLastHour(nowEpochMillis: Long = System.currentTimeMillis()): Boolean {
        if (lastTradeEpochMillis <= 0L) return false
        val ageMs = nowEpochMillis - lastTradeEpochMillis
        if (ageMs < -5 * 60_000L || ageMs > 60L * 60L * 1000L) return false
        // Verificar día hábil en horario de mercado argentino (10:30 a 18:15 con margen de 60 min)
        val nowAr = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMillis), ZoneId.of("America/Argentina/Buenos_Aires"))
        if (nowAr.dayOfWeek.value >= 6) return false
        return tna1Dia > 0.0 || tna7Dias > 0.0 || tna30Dias > 0.0 || ratesByDay.values.any { it > 0.0 }
    }

    fun effectiveTnaForDays(days: Int, nowEpochMillis: Long = System.currentTimeMillis()): Double {
        if (!isFreshWithinLastHour(nowEpochMillis)) return 0.0
        ratesByDay[days]?.takeIf { it > 0.0 }?.let { return it }
        return when {
            days <= 3 && tna1Dia > 0.0 -> tna1Dia
            days <= 10 && tna7Dias > 0.0 -> tna7Dias
            tna30Dias > 0.0 -> tna30Dias
            tna7Dias > 0.0 -> tna7Dias
            tna1Dia > 0.0 -> tna1Dia
            else -> ratesByDay.values.firstOrNull { it > 0.0 } ?: 0.0
        }
    }

    fun effectiveTna1Dia(nowEpochMillis: Long = System.currentTimeMillis()): Double =
        effectiveTnaForDays(1, nowEpochMillis)

    fun statusCaption(nowEpochMillis: Long = System.currentTimeMillis()): String {
        return if (isFreshWithinLastHour(nowEpochMillis)) {
            val hora = lastTradeHourAr.ifBlank { "última hora" }
            "En vivo BYMA ($hora)"
        } else {
            "Sin dato en vivo (última hora)"
        }
    }
}

data class OhlcSeries(
    val ticker: String,
    val currency: String,
    val range: ChartRange = ChartRange.A1,
    val timestamps: List<Long>,
    val closes: List<Double>,
    val lows: List<Double>,
    val highs: List<Double>
)

data class RadarOpportunity(
    val ticker: String,
    val assetType: String,
    val currency: String,
    val price: Double,
    val changePct: Double,
    val periodLabel: String, // "30 días" o "Hoy"
    val rsi14: Double,
    val distanceToSupportPct: Double,
    val isInZone: Boolean
)

data class FixedIncomeOpportunity(
    val ticker: String,
    val assetType: String,
    val currency: String,
    val price100Vn: Double,
    val tipoAjusteLabel: String,
    val tirLabel: String,
    val vencimientoLabel: String,
    val veredictoCorto: String,
    val cobro100k: Double,
    val isOpportunity: Boolean,
    val sortScore: Double
)

data class ConnectionCheckResult(
    val service: String,
    val ok: Boolean,
    val latencyMs: Long,
    val detail: String,
    val actionHint: String = "",
    val actionType: String = "" // MODEL, KEY, DOWNLOAD, RETRY, NONE
)

data class ProviderTestResult(
    val provider: AiProviderOption,
    val ok: Boolean,
    val message: String,
    val latencyMs: Long,
    val freeModels: List<String> = emptyList()
)
