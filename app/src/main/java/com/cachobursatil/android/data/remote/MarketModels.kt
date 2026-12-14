package com.cachobursatil.android.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class AssetCategory(val label: String) {
    CEDEAR("CEDEARs"),
    ACCION("Acciones"),
    BONO("Bonos"),
    LETRA("Letras"),
    ON("ONs")
}

data class MarketQuote(
    val ticker: String,
    val category: AssetCategory,
    val price: Double,
    val changePct: Double?,
    val volume: Double,
    val moneda: String = "ARS",
    val paridadPct: Double? = null,
    val source: String = "Data912"
)

data class MepSnapshot(
    val precio: Double,
    val fuente: String,
    val actualizadoHora: String
)

data class CaucionTermPoint(
    val dias: Int,
    val tna: Double
)

data class CaucionCurveSnapshot(
    val tna1Dia: Double,
    val curva: List<CaucionTermPoint>,
    val fuente: String,
    val actualizadoHora: String,
    val fetchedAtEpochMs: Long = 0L
) {
    fun isFreshWithinLastHour(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        if (fetchedAtEpochMs <= 0L || tna1Dia <= 0.0) return false
        return (nowEpochMs - fetchedAtEpochMs) <= 3_600_000L
    }

    fun effectiveTna1Dia(nowEpochMs: Long = System.currentTimeMillis()): Double {
        return if (isFreshWithinLastHour(nowEpochMs)) tna1Dia else 0.0
    }

    fun rateForDays(days: Int, nowEpochMs: Long = System.currentTimeMillis()): Double {
        if (!isFreshWithinLastHour(nowEpochMs)) return 0.0
        if (curva.isEmpty()) return tna1Dia
        val exact = curva.firstOrNull { it.dias == days }
        if (exact != null) return exact.tna
        return curva.minByOrNull { kotlin.math.abs(it.dias - days) }?.tna ?: tna1Dia
    }
}

data class RankingOpportunityItem(
    val ticker: String,
    val priceArs: Double,
    val monthlyReturnPct: Double,
    val rsi14: Double?,
    val soporte20dArs: Double?,
    val enZonaSoporte: Boolean,
    val megatendencia: String
)

@Serializable
data class Data912RawItem(
    val symbol: String? = null,
    val c: Double? = null,
    @SerialName("px_bid") val pxBid: Double? = null,
    @SerialName("px_ask") val pxAsk: Double? = null,
    @SerialName("pct_change") val pctChange: Double? = null,
    val v: Double? = null
)

@Serializable
data class Data912CaucionItem(
    val days: Int? = null,
    val plazo: Int? = null,
    val c: Double? = null,
    val tna: Double? = null,
    val currency: String? = null,
    val moneda: String? = null
)

@Serializable
data class DolarApiBolsaResponse(
    val compra: Double? = null,
    val venta: Double? = null
)
