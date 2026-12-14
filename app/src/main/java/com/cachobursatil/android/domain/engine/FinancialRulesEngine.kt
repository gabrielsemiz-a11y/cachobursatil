package com.cachobursatil.android.domain.engine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class NormalizedBondPair(
    val precioPromedio100: Double,
    val ultimoPrecio100: Double,
    val escalaNormalizada: Boolean
)

data class LegendVote(
    val nombre: String,
    val estilo: String,
    val senal: Int,       // +1 a favor, 0 a la espera, -1 en contra
    val confianza: Double, // 0.0 a 1.0
    val motivo: String = ""
)

data class CommitteeConsensus(
    val scorePonderado: Double,
    val veredicto: String,
    val aFavor: Int,
    val aLaEspera: Int,
    val enContra: Int
)

data class PrivatePositionForCloud(
    val ticker: String,
    val tipoActivo: String,
    val pesoCarteraPct: Double,
    val variacionPct: Double?,
    val tirPct: Double?,
    val paridadPct: Double?
)

object FinancialRulesEngine {

    fun normalizeFixedIncomePair(precioPromedio: Double, ultimoPrecio: Double): NormalizedBondPair {
        if (precioPromedio <= 0.0 || ultimoPrecio <= 0.0) {
            return NormalizedBondPair(precioPromedio, ultimoPrecio, false)
        }
        val ratio = max(precioPromedio, ultimoPrecio) / min(precioPromedio, ultimoPrecio)
        if (ratio >= 20.0) {
            val avgNorm = if (precioPromedio < ultimoPrecio) precioPromedio * 100.0 else precioPromedio
            val lastNorm = if (ultimoPrecio < precioPromedio) ultimoPrecio * 100.0 else ultimoPrecio
            return NormalizedBondPair(avgNorm, lastNorm, true)
        }
        return NormalizedBondPair(precioPromedio, ultimoPrecio, false)
    }

    fun isOnParityOverheated(paridadPct: Double?): Boolean = paridadPct != null && paridadPct > 104.0

    fun computeCommitteeConsensus(votes: List<LegendVote>): CommitteeConsensus {
        if (votes.isEmpty()) {
            return CommitteeConsensus(0.0, "A LA ESPERA", 0, 0, 0)
        }
        val num = votes.sumOf { it.senal.coerceIn(-1, 1) * it.confianza.coerceIn(0.0, 1.0) }
        val den = votes.sumOf { it.confianza.coerceIn(0.0, 1.0) }
        val score = if (den > 0.0) num / den else 0.0
        val verdict = when {
            score >= 0.25 -> "COMPRAR"
            score <= -0.25 -> "EVITAR / VENDER"
            else -> "A LA ESPERA"
        }
        return CommitteeConsensus(
            scorePonderado = score,
            veredicto = verdict,
            aFavor = votes.count { it.senal > 0 },
            aLaEspera = votes.count { it.senal == 0 },
            enContra = votes.count { it.senal < 0 }
        )
    }

    fun computeRiskManagerMaxPositionPct(
        annualizedVolatilityPct: Double,
        buffettScoreOrNull: Int?
    ): Double {
        val baseCap = when {
            annualizedVolatilityPct >= 55.0 -> 5.0
            annualizedVolatilityPct >= 35.0 -> 10.0
            annualizedVolatilityPct >= 20.0 -> 15.0
            else -> 20.0
        }
        val qualityBonus = when {
            buffettScoreOrNull == null -> 0.0
            buffettScoreOrNull >= 4 -> 3.0
            buffettScoreOrNull <= 2 -> -3.0
            else -> 0.0
        }
        return (baseCap + qualityBonus).coerceIn(2.0, 25.0)
    }

    fun sanitizePortfolioForCloud(
        rawPositions: List<Triple<String, String, Double>>,
        totalPortfolioArs: Double
    ): List<PrivatePositionForCloud> {
        if (totalPortfolioArs <= 0.0) return emptyList()
        return rawPositions.map { (ticker, tipo, valorArs) ->
            val pct = ((abs(valorArs) / totalPortfolioArs) * 100.0).coerceIn(0.0, 100.0)
            PrivatePositionForCloud(
                ticker = ticker.uppercase(),
                tipoActivo = tipo.uppercase(),
                pesoCarteraPct = kotlin.math.round(pct * 100.0) / 100.0,
                variacionPct = null,
                tirPct = null,
                paridadPct = null
            )
        }
    }
}
