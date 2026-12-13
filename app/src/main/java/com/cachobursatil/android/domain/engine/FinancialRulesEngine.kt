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
    val confianza: Double // 0.0 a 1.0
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
    val variacionPct: Double?, // null para renta fija (sin P&L % engañoso)
    val tirPct: Double?,
    val paridadPct: Double?
)

object FinancialRulesEngine {

    /**
     * Normaliza pares de precios en renta fija (1 VN vs 100 VN) para evitar distorsiones 100x.
     */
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

    /**
     * Regla Dumrauf / IAMC: alerta cuando una Obligacion Negociable supera 104% de paridad.
     */
    fun isOnParityOverheated(paridadPct: Double?): Boolean {
        return paridadPct != null && paridadPct > 104.0
    }

    /**
     * Formula exacta del Portfolio Manager para el Comite de 13 Leyendas:
     * sum(senal * confianza) / sum(confianza)
     */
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

    /**
     * Risk Manager deterministico: impone tope maximo de % de cartera segun volatilidad anualizada y calidad.
     */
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
            buffettScoreOrNull == null -> 0.0 // ETF Core N/A mantiene su base
            buffettScoreOrNull >= 4 -> 3.0
            buffettScoreOrNull <= 2 -> -3.0
            else -> 0.0
        }
        return (baseCap + qualityBonus).coerceIn(2.0, 25.0)
    }

    /**
     * Privacidad por diseno: convierte posiciones reales a porcentajes relativos
     * sin incluir nunca montos en ARS/USD ni cantidad de nominales.
     */
    fun sanitizePortfolioForCloud(
        rawPositions: List<Triple<String, String, Double>>, // ticker, tipoActivo, valorArs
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
