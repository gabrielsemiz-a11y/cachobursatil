package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.BalanceEntity
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.PositionEntity
import kotlin.math.floor
import kotlin.math.roundToInt

enum class AuditActionType(val label: String) {
    MANTENER("En orden"),
    REDUCIR("Recortar"),
    REFORZAR("Reforzar"),
    INCORPORAR("Incorporar"),
    CAUCIONAR("Caucionar")
}

data class AuditRecommendation(
    val id: String,
    val ticker: String,
    val assetType: String,
    val currency: String,
    val action: AuditActionType,
    val severity: String, // ALTA, MEDIA, OK
    val weightPct: Double,
    val metricBadge: String,
    val reason: String,
    val suggestedPercent: Int = 50,
    val suggestedQuantity: Double = 0.0,
    val estimatedAmountNative: Double = 0.0,
    val isExecutable: Boolean = false
)

data class PortfolioHealthReport(
    val score: Int,
    val statusLabel: String, // Saludable, Mejorable, Riesgo alto
    val horizonLabel: String,
    val distribucionScore: Int,
    val concentracionScore: Int,
    val rentaFijaScore: Int,
    val liquidezScore: Int,
    val headline: String,
    val actionableItems: List<AuditRecommendation>,
    val healthyItems: List<AuditRecommendation>
)

object PortfolioAuditEngine {

    private val coreEtfs = setOf("SPY", "QQQ", "VOO", "DIA", "IVV")

    fun evaluatePortfolio(
        horizonCode: String,
        balances: List<BalanceEntity>,
        positions: List<PositionEntity>,
        cauciones: List<CaucionEntity>,
        mepPrice: Double,
        inflationMonthlyPct: Double,
        hasLiveCaucionRate: Boolean
    ): PortfolioHealthReport {
        val policy = PortfolioHorizonPolicy.forCode(horizonCode)
        val valuation = PortfolioValuationEngine.compute(balances, positions, cauciones, mepPrice)
        val totalBaseArs = valuation.totalArs ?: valuation.totalArsOnly

        if (positions.isEmpty()) {
            val cashActions = mutableListOf<AuditRecommendation>()
            if (valuation.cashArs >= 5_000.0 && hasLiveCaucionRate) {
                cashActions.add(
                    AuditRecommendation(
                        id = "CASH_ARS",
                        ticker = "CAUCION",
                        assetType = "CAUCION",
                        currency = "ARS",
                        action = AuditActionType.CAUCIONAR,
                        severity = "MEDIA",
                        weightPct = 100.0,
                        metricBadge = Formatters.ars(valuation.cashArs),
                        reason = "Tenés pesos sin rendir. Podés caucionar al plazo hábil en vivo mientras elegís activos.",
                        estimatedAmountNative = valuation.cashArs,
                        isExecutable = true
                    )
                )
            }
            val firstIdea = policy.ideas.firstOrNull { !it.isCaucion }
            if (firstIdea != null) {
                cashActions.add(
                    AuditRecommendation(
                        id = "IDEA_${firstIdea.ticker}",
                        ticker = firstIdea.ticker,
                        assetType = firstIdea.assetType,
                        currency = firstIdea.currency,
                        action = AuditActionType.INCORPORAR,
                        severity = "MEDIA",
                        weightPct = 0.0,
                        metricBadge = "Sugerido ${firstIdea.targetWeightPct}%",
                        reason = "${firstIdea.rationale} para tu horizonte de ${policy.label.lowercase()}.",
                        isExecutable = true
                    )
                )
            }
            return PortfolioHealthReport(
                score = 0,
                statusLabel = "Sin posiciones",
                horizonLabel = policy.label,
                distribucionScore = 0,
                concentracionScore = 100,
                rentaFijaScore = 100,
                liquidezScore = if (valuation.cashArs > 0 || valuation.cashUsd > 0) 60 else 0,
                headline = "Todavía no cargaste inversiones en esta cartera de ${policy.label.lowercase()}.",
                actionableItems = cashActions,
                healthyItems = emptyList()
            )
        }

        val actionable = mutableListOf<AuditRecommendation>()
        val healthy = mutableListOf<AuditRecommendation>()

        var rvArs = 0.0
        var rfArs = 0.0
        var maxWeight = 0.0
        var hasOnOverPar = false
        var hasFiLosingInflation = false
        var hasCoreEtf = false

        valuation.positions.forEach { pv ->
            val p = pv.position
            val valArs = pv.marketValueArs ?: pv.marketValueNative
            val weightPct = if (totalBaseArs > 0.0) (valArs / totalBaseArs) * 100.0 else 0.0
            if (weightPct > maxWeight) maxWeight = weightPct
            if (p.ticker.uppercase() in coreEtfs) hasCoreEtf = true

            if (pv.isFixedIncome) {
                rfArs += valArs
                val fi = FixedIncomeEvaluator.evaluate(
                    ticker = p.ticker,
                    assetType = p.tipo,
                    currency = p.moneda,
                    tirPct = p.tir,
                    paridadPct = p.paridad,
                    fechaVencimientoIso = p.fechaVencimiento,
                    tipoAjusteExplicit = p.tipoAjuste,
                    esquemaPago = p.esquemaPago,
                    legislacion = p.legislacion,
                    cuponAnual = p.cuponAnual,
                    inflationMonthlyPct = inflationMonthlyPct,
                    horizon = policy.code
                )
                if (p.tipo.equals("ON", true) && p.paridad >= 104.0) {
                    hasOnOverPar = true
                    val sellQty = floor(p.cantidad).coerceAtLeast(1.0)
                    actionable.add(
                        AuditRecommendation(
                            id = "ON_PAR_${p.ticker}_${p.moneda}",
                            ticker = p.ticker,
                            assetType = p.tipo,
                            currency = p.moneda,
                            action = AuditActionType.REDUCIR,
                            severity = "ALTA",
                            weightPct = weightPct,
                            metricBadge = "Paridad ${Formatters.pct(p.paridad, false)}",
                            reason = "Cotiza cara sobre par (>104%). Conviene tomar ganancia y rotar a una ON bajo par.",
                            suggestedPercent = 100,
                            suggestedQuantity = sellQty,
                            estimatedAmountNative = sellQty * p.ultimoPrecio * PortfolioValuationEngine.unitFactor(p),
                            isExecutable = true
                        )
                    )
                } else if (fi.signal == FixedIncomeSignal.ALERTA) {
                    hasFiLosingInflation = true
                    val sellQty = floor(p.cantidad * 0.5).coerceAtLeast(1.0)
                    actionable.add(
                        AuditRecommendation(
                            id = "FI_INF_${p.ticker}_${p.moneda}",
                            ticker = p.ticker,
                            assetType = p.tipo,
                            currency = p.moneda,
                            action = AuditActionType.REDUCIR,
                            severity = "MEDIA",
                            weightPct = weightPct,
                            metricBadge = fi.veredictoCorto,
                            reason = fi.explicacion,
                            suggestedPercent = 50,
                            suggestedQuantity = sellQty,
                            estimatedAmountNative = sellQty * p.ultimoPrecio * PortfolioValuationEngine.unitFactor(p),
                            isExecutable = true
                        )
                    )
                } else if (weightPct > policy.maxSingleAssetPct + 5.0) {
                    val sellQty = floor(p.cantidad * 0.25).coerceAtLeast(1.0)
                    actionable.add(
                        AuditRecommendation(
                            id = "CONC_${p.ticker}_${p.moneda}",
                            ticker = p.ticker,
                            assetType = p.tipo,
                            currency = p.moneda,
                            action = AuditActionType.REDUCIR,
                            severity = "MEDIA",
                            weightPct = weightPct,
                            metricBadge = "Peso ${Formatters.pct(weightPct, false)}",
                            reason = "Supera el tope recomendado (${policy.maxSingleAssetPct.toInt()}%) para ${policy.label.lowercase()}.",
                            suggestedPercent = 25,
                            suggestedQuantity = sellQty,
                            estimatedAmountNative = sellQty * p.ultimoPrecio * PortfolioValuationEngine.unitFactor(p),
                            isExecutable = true
                        )
                    )
                } else {
                    healthy.add(
                        AuditRecommendation(
                            id = "OK_${p.ticker}_${p.moneda}",
                            ticker = p.ticker,
                            assetType = p.tipo,
                            currency = p.moneda,
                            action = AuditActionType.MANTENER,
                            severity = "OK",
                            weightPct = weightPct,
                            metricBadge = fi.tirLabel,
                            reason = fi.veredictoCorto
                        )
                    )
                }
            } else {
                rvArs += valArs
                val limitPct = if (p.ticker.uppercase() in coreEtfs && policy.requireCoreEtf) 30.0 else policy.maxSingleAssetPct
                if (weightPct > limitPct) {
                    val sellQty = floor(p.cantidad * 0.5).coerceAtLeast(1.0)
                    actionable.add(
                        AuditRecommendation(
                            id = "CONC_${p.ticker}_${p.moneda}",
                            ticker = p.ticker,
                            assetType = p.tipo,
                            currency = p.moneda,
                            action = AuditActionType.REDUCIR,
                            severity = "ALTA",
                            weightPct = weightPct,
                            metricBadge = "Peso ${Formatters.pct(weightPct, false)}",
                            reason = "Supera el límite sugerido del ${limitPct.toInt()}% para ${policy.label.lowercase()}. Conviene recortar parte de la posición.",
                            suggestedPercent = 50,
                            suggestedQuantity = sellQty,
                            estimatedAmountNative = sellQty * p.ultimoPrecio,
                            isExecutable = true
                        )
                    )
                } else {
                    val pnlStr = pv.pnlPct?.let { Formatters.pct(it, true) } ?: "En orden"
                    healthy.add(
                        AuditRecommendation(
                            id = "OK_${p.ticker}_${p.moneda}",
                            ticker = p.ticker,
                            assetType = p.tipo,
                            currency = p.moneda,
                            action = AuditActionType.MANTENER,
                            severity = "OK",
                            weightPct = weightPct,
                            metricBadge = pnlStr,
                            reason = "Peso equilibrado (${Formatters.pct(weightPct, false)})."
                        )
                    )
                }
            }
        }

        // Pesos ociosos
        val cashArsPct = if (totalBaseArs > 0.0) (valuation.cashArs / totalBaseArs) * 100.0 else 0.0
        if (cashArsPct > policy.cashMaxPct && valuation.cashArs >= 5_000.0) {
            actionable.add(
                AuditRecommendation(
                    id = "IDLE_ARS",
                    ticker = "CAUCION",
                    assetType = "CAUCION",
                    currency = "ARS",
                    action = AuditActionType.CAUCIONAR,
                    severity = "MEDIA",
                    weightPct = cashArsPct,
                    metricBadge = "${Formatters.ars(valuation.cashArs)} libres",
                    reason = if (hasLiveCaucionRate) {
                        "Tenés ${Formatters.pct(cashArsPct, false)} en pesos sin rendir. Conviene caucionar al próximo día hábil."
                    } else {
                        "Tenés ${Formatters.pct(cashArsPct, false)} en pesos sin rendir. Cuando abra la rueda podés caucionar en vivo."
                    },
                    estimatedAmountNative = valuation.cashArs * 0.8,
                    isExecutable = hasLiveCaucionRate
                )
            )
        }

        // Falta ETF núcleo solo si el horizonte lo pide (Mediano o Largo, NUNCA en Corto plazo)
        if (policy.requireCoreEtf && !hasCoreEtf) {
            actionable.add(
                AuditRecommendation(
                    id = "ADD_CORE_SPY",
                    ticker = "SPY",
                    assetType = "CEDEAR",
                    currency = "ARS",
                    action = AuditActionType.INCORPORAR,
                    severity = "MEDIA",
                    weightPct = 0.0,
                    metricBadge = "Base diversificada",
                    reason = "Tu cartera de ${policy.label.lowercase()} todavía no tiene un índice global diversificado (ej. SPY o QQQ).",
                    isExecutable = true
                )
            )
        }

        // 4 ejes reales (0..100)
        val rvPct = if (totalBaseArs > 0.0) (rvArs / totalBaseArs) * 100.0 else 0.0
        val distribScore = when {
            rvPct.roundToInt() in policy.rvTargetRange -> 92
            rvPct < policy.rvTargetRange.first -> (85 - (policy.rvTargetRange.first - rvPct).toInt()).coerceIn(35, 85)
            else -> (85 - (rvPct - policy.rvTargetRange.last).toInt()).coerceIn(30, 85)
        }
        val concScore = when {
            maxWeight <= policy.maxSingleAssetPct -> 95
            maxWeight <= policy.maxSingleAssetPct + 8 -> 65
            else -> 40
        }
        val rfScore = when {
            hasOnOverPar -> 45
            hasFiLosingInflation -> 60
            else -> 92
        }
        val liqScore = when {
            cashArsPct <= policy.cashMaxPct -> 94
            cashArsPct <= policy.cashMaxPct + 15.0 -> 65
            else -> 42
        }

        val overall = ((distribScore * 0.30) + (concScore * 0.30) + (rfScore * 0.20) + (liqScore * 0.20)).roundToInt().coerceIn(0, 100)
        val status = when {
            overall >= 75 -> "Saludable"
            overall >= 50 -> "Mejorable"
            else -> "Riesgo alto"
        }
        val headline = if (actionable.isEmpty()) {
            "Tu cartera de ${policy.label.lowercase()} está equilibrada y sin alertas urgentes."
        } else {
            "Tenés ${actionable.size} ajuste(s) sugerido(s) para alinear tu cartera de ${policy.label.lowercase()}."
        }

        return PortfolioHealthReport(
            score = overall,
            statusLabel = status,
            horizonLabel = policy.label,
            distribucionScore = distribScore,
            concentracionScore = concScore,
            rentaFijaScore = rfScore,
            liquidezScore = liqScore,
            headline = headline,
            actionableItems = actionable,
            healthyItems = healthy
        )
    }
}
