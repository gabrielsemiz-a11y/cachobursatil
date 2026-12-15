package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.BalanceEntity
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.PositionEntity

data class PositionValuation(
    val position: PositionEntity,
    val marketValueNative: Double,
    val costValueNative: Double,
    val marketValueArs: Double?, // null si es USD y no hay MEP en vivo
    val pnlNative: Double,
    val pnlPct: Double?, // null para Renta Fija (Bonos, Letras, ONs)
    val isFixedIncome: Boolean
)

data class PortfolioValuationSummary(
    val cashArs: Double,
    val cashUsd: Double,
    val caucionesArs: Double,
    val caucionesUsd: Double,
    val totalArs: Double?, // null solo si hay activos USD y falta MEP; si no, total exacto
    val totalArsOnly: Double,
    val totalUsdOnly: Double,
    val totalUsdEquivalent: Double?, // null si mep <= 0
    val mepLive: Double,
    val hasLiveMep: Boolean,
    val totalPnlArs: Double,
    val totalPnlPct: Double,
    val positions: List<PositionValuation>
)

object PortfolioValuationEngine {

    fun unitFactor(position: PositionEntity): Double =
        if (position.tipo.uppercase() in setOf("BONO", "LETRA", "ON") && position.escalaVn == 100) 0.01 else 1.0

    fun compute(
        balances: List<BalanceEntity>,
        positions: List<PositionEntity>,
        cauciones: List<CaucionEntity>,
        mepPrice: Double
    ): PortfolioValuationSummary {
        val hasLiveMep = mepPrice > 0.0
        val cashArs = balances.firstOrNull { it.moneda.equals("ARS", true) }?.disponible ?: 0.0
        val cashUsd = balances.firstOrNull { it.moneda.equals("USD", true) }?.disponible ?: 0.0

        val activeCauciones = cauciones.filter { it.estado == "ACTIVA" }
        val caucionesArs = activeCauciones.filter { it.moneda.equals("ARS", true) }.sumOf { it.capital }
        val caucionesUsd = activeCauciones.filter { !it.moneda.equals("ARS", true) }.sumOf { it.capital }

        var posArsTotal = 0.0
        var posUsdTotal = 0.0
        var costArsTotal = 0.0
        var costUsdTotal = 0.0

        val valuedPositions = positions.map { p ->
            val isFi = p.tipo.uppercase() in setOf("BONO", "LETRA", "ON")
            val factor = unitFactor(p)
            val mktNative = p.cantidad * p.ultimoPrecio * factor
            val costNative = p.cantidad * p.precioPromedio * factor
            val pnlNative = mktNative - costNative
            val pnlPct = if (!isFi && costNative > 0.0) ((mktNative - costNative) / costNative) * 100.0 else null

            val isUsd = p.moneda.equals("USD", true) || p.moneda.equals("CCL", true)
            if (isUsd) {
                posUsdTotal += mktNative
                costUsdTotal += costNative
            } else {
                posArsTotal += mktNative
                costArsTotal += costNative
            }

            val mktArs = when {
                !isUsd -> mktNative
                hasLiveMep -> mktNative * mepPrice
                else -> null
            }

            PositionValuation(
                position = p,
                marketValueNative = mktNative,
                costValueNative = costNative,
                marketValueArs = mktArs,
                pnlNative = pnlNative,
                pnlPct = pnlPct,
                isFixedIncome = isFi
            )
        }

        val totalArsOnly = cashArs + caucionesArs + posArsTotal
        val totalUsdOnly = cashUsd + caucionesUsd + posUsdTotal

        val totalArs: Double? = when {
            totalUsdOnly <= 0.0 -> totalArsOnly
            hasLiveMep -> totalArsOnly + (totalUsdOnly * mepPrice)
            else -> null
        }

        val totalUsdEq: Double? = if (hasLiveMep && totalArs != null) totalArs / mepPrice else null

        val investedArs = posArsTotal + if (hasLiveMep) posUsdTotal * mepPrice else 0.0
        val investedCostArs = costArsTotal + if (hasLiveMep) costUsdTotal * mepPrice else 0.0
        val totalPnlArs = investedArs - investedCostArs
        val totalPnlPct = if (investedCostArs > 0.0) (totalPnlArs / investedCostArs) * 100.0 else 0.0

        return PortfolioValuationSummary(
            cashArs = cashArs,
            cashUsd = cashUsd,
            caucionesArs = caucionesArs,
            caucionesUsd = caucionesUsd,
            totalArs = totalArs,
            totalArsOnly = totalArsOnly,
            totalUsdOnly = totalUsdOnly,
            totalUsdEquivalent = totalUsdEq,
            mepLive = mepPrice,
            hasLiveMep = hasLiveMep,
            totalPnlArs = totalPnlArs,
            totalPnlPct = totalPnlPct,
            positions = valuedPositions
        )
    }
}
