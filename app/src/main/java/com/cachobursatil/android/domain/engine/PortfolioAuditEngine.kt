package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PositionEntity
import kotlin.math.roundToInt

enum class AuditGroup { RENTA_VARIABLE, BONOS_LETRAS, ONS }

data class AuditPositionDecision(
    val ticker: String,
    val tipoActivo: String,
    val group: AuditGroup,
    val moneda: String,
    val pesoPct: Double,
    val pnlPct: Double?, // null en Renta Fija (sin P&L % engañoso)
    val metricLine: String,
    val alertaEspecial: String?,
    val accion: String, // VALIDAR | ROTAR | REFORZAR
    val porcentajeEjecucion: Int, // 50 o 100
    val motivo: String,
    val selectedForExecution: Boolean = false
)

data class PortfolioHealthReport(
    val scoreTotal: Int,
    val finkScore: Float,
    val buffettScore: Float,
    val dumraufScore: Float,
    val liquidezScore: Float,
    val diagnostico: String,
    val prioridades: List<String>
)

data class Step1SuggestedAllocation(
    val ticker: String,
    val tipoActivo: String,
    val pesoPct: Int,
    val motivo: String
)

object PortfolioAuditEngine {

    fun classifyGroup(tipoActivo: String): AuditGroup = when (tipoActivo.trim().uppercase()) {
        "BONO", "LETRA" -> AuditGroup.BONOS_LETRAS
        "ON" -> AuditGroup.ONS
        else -> AuditGroup.RENTA_VARIABLE
    }

    fun evaluatePosition(
        position: PositionEntity,
        weightPct: Double,
        dumraufEnabled: Boolean,
        inflacionMensualCer: Double
    ): AuditPositionDecision {
        val group = classifyGroup(position.tipoActivo)
        return when (group) {
            AuditGroup.RENTA_VARIABLE -> {
                val pnl = if (position.precioPromedio > 0.0) {
                    ((position.ultimoPrecio - position.precioPromedio) / position.precioPromedio) * 100.0
                } else 0.0
                val isCore = TechnicalEngine.isCoreEtf(position.ticker)
                val megatrend = TechnicalEngine.getMegatrend(position.ticker)
                val (accion, motivo, pctExec) = when {
                    weightPct > 18.0 -> Triple("ROTAR", "Concentración alta (${String.format("%.1f", weightPct)}% > 15%). Tomar ganancia parcial.", 50)
                    pnl < -18.0 && !isCore -> Triple("ROTAR", "Caída pronunciada (${String.format("%.1f", pnl)}%). Revisar tesis o rotar.", 50)
                    weightPct < 6.0 && isCore -> Triple("REFORZAR", "Núcleo diversificado (Fink) con peso bajo.", 100)
                    else -> Triple("VALIDAR", "Posición equilibrada en $megatrend.", 100)
                }
                AuditPositionDecision(
                    ticker = position.ticker,
                    tipoActivo = position.tipoActivo,
                    group = group,
                    moneda = position.moneda,
                    pesoPct = weightPct,
                    pnlPct = pnl,
                    metricLine = "Peso ${String.format("%.1f", weightPct)}% · ${if (isCore) "ETF Core (N/A)" else megatrend}",
                    alertaEspecial = if (weightPct > 15.0) "Concentración >15%" else null,
                    accion = accion,
                    porcentajeEjecucion = pctExec,
                    motivo = motivo,
                    selectedForExecution = accion != "VALIDAR"
                )
            }

            AuditGroup.BONOS_LETRAS -> {
                val norm = FinancialRulesEngine.normalizeFixedIncomePair(position.precioPromedio, position.ultimoPrecio)
                val tirTxt = position.tir?.let { "TIR ${String.format("%.1f", it)}%" } ?: "TIR s/d"
                val cerNote = "CER est. ${String.format("%.1f", inflacionMensualCer)}%/mes"
                val (accion, motivo) = when {
                    dumraufEnabled && (position.tir != null && position.tir < 4.0) ->
                        "ROTAR" to "Rendimiento real acotado según criterio Dumrauf/IAMC."
                    else -> "VALIDAR" to "Mantener a vencimiento evaluando flujo y TIR ($cerNote)."
                }
                AuditPositionDecision(
                    ticker = position.ticker,
                    tipoActivo = position.tipoActivo,
                    group = group,
                    moneda = position.moneda,
                    pesoPct = weightPct,
                    pnlPct = null,
                    metricLine = "VN 100: ${String.format("%.2f", norm.ultimoPrecio100)} · $tirTxt · $cerNote",
                    alertaEspecial = if (norm.escalaNormalizada) "Escala 1/100 VN normalizada" else null,
                    accion = accion,
                    porcentajeEjecucion = 50,
                    motivo = motivo,
                    selectedForExecution = accion != "VALIDAR"
                )
            }

            AuditGroup.ONS -> {
                val overheated = dumraufEnabled && FinancialRulesEngine.isOnParityOverheated(position.paridad)
                val parTxt = position.paridad?.let { "Paridad ${String.format("%.1f", it)}%" } ?: "Paridad s/d"
                val tirTxt = position.tir?.let { "TIR ${String.format("%.1f", it)}%" } ?: "TIR s/d"
                val (accion, motivo) = if (overheated) {
                    "ROTAR" to "Paridad superior al 104% (regla Dumrauf/IAMC): conviene rotar a ON bajo par."
                } else {
                    "VALIDAR" to "Renta fija corporativa dentro de paridad saludable."
                }
                AuditPositionDecision(
                    ticker = position.ticker,
                    tipoActivo = position.tipoActivo,
                    group = group,
                    moneda = position.moneda,
                    pesoPct = weightPct,
                    pnlPct = null,
                    metricLine = "$parTxt · $tirTxt",
                    alertaEspecial = if (overheated) "PARIDAD >104%" else null,
                    accion = accion,
                    porcentajeEjecucion = 50,
                    motivo = motivo,
                    selectedForExecution = overheated
                )
            }
        }
    }

    fun computeHealth(
        positions: List<PositionEntity>,
        balances: List<PortfolioBalanceEntity>,
        cauciones: List<CaucionEntity>,
        mepPrice: Double,
        dumraufEnabled: Boolean
    ): PortfolioHealthReport {
        val safeMep = if (mepPrice > 0.0) mepPrice else 1200.0
        val arsCash = balances.firstOrNull { it.moneda == "ARS" }?.disponible ?: 0.0
        val usdCash = balances.firstOrNull { it.moneda == "USD" }?.disponible ?: 0.0
        val activeCaucionArs = cauciones.filter { it.estado == "ACTIVA" && it.moneda == "ARS" }.sumOf { it.montoFinal }
        val posArs = positions.sumOf { pos ->
            val isRf = pos.tipoActivo in listOf("BONO", "LETRA", "ON")
            val factor = if (isRf && pos.ultimoPrecio > 5.0) 0.01 else 1.0
            val raw = pos.cantidad * pos.ultimoPrecio * factor
            if (pos.moneda == "USD") raw * safeMep else raw
        }
        val totalArs = arsCash + activeCaucionArs + posArs + (usdCash * safeMep)

        if (totalArs <= 0.0) {
            return PortfolioHealthReport(
                scoreTotal = 0,
                finkScore = 0f,
                buffettScore = 0f,
                dumraufScore = 0f,
                liquidezScore = 0f,
                diagnostico = "Cargá saldos o posiciones en tu cartera para calcular la salubridad.",
                prioridades = listOf("Cargar efectivo disponible en Carteras", "Definir tu primera inversión o caución")
            )
        }

        val hasCoreEtf = positions.any { TechnicalEngine.isCoreEtf(it.ticker) }
        val rvCount = positions.count { classifyGroup(it.tipoActivo) == AuditGroup.RENTA_VARIABLE }
        val rfCount = positions.count { classifyGroup(it.tipoActivo) != AuditGroup.RENTA_VARIABLE }
        val overheatedOns = positions.count { it.tipoActivo == "ON" && FinancialRulesEngine.isOnParityOverheated(it.paridad) }

        val idleCashRatio = (arsCash / totalArs).coerceIn(0.0, 1.0)

        val fink = ((if (hasCoreEtf) 0.55f else 0.30f) + (if (rvCount >= 3) 0.30f else 0.15f) + (if (rfCount >= 1) 0.15f else 0f)).coerceIn(0f, 1f)
        val buffett = (if (positions.isEmpty()) 0.40f else (0.72f + if (hasCoreEtf) 0.15f else 0f)).coerceIn(0f, 1f)
        val dumrauf = when {
            !dumraufEnabled -> 0.80f
            overheatedOns > 0 -> (0.85f - overheatedOns * 0.20f).coerceIn(0.25f, 1f)
            rfCount > 0 -> 0.90f
            else -> 0.70f
        }
        val liquidez = when {
            idleCashRatio > 0.35 -> 0.45f
            idleCashRatio > 0.15 -> 0.72f
            else -> 0.92f
        }

        val totalScore = (((fink + buffett + dumrauf + liquidez) / 4f) * 100f).roundToInt().coerceIn(0, 100)
        val prioridades = buildList {
            if (idleCashRatio > 0.15) add("Evitar efectivo ocioso: caucionar el remanente en pesos.")
            if (overheatedOns > 0 && dumraufEnabled) add("Rotar ONs con paridad >104% hacia emisiones bajo par.")
            if (!hasCoreEtf) add("Sumar un ETF núcleo diversificado (SPY / QQQ) para estabilizar la cartera.")
            if (rfCount == 0) add("Incorporar renta fija soberana o corporativa para balancear volatilidad.")
        }.take(2).ifEmpty {
            listOf("Mantener disciplina de aportes periódicos.", "Revisar alertas de soporte técnico semanalmente.")
        }

        val diag = when {
            totalScore >= 80 -> "Cartera saludable y bien equilibrada entre crecimiento, calidad y liquidez."
            totalScore >= 60 -> "Cartera sólida con oportunidades puntuales de optimización en liquidez o diversificación."
            else -> "Cartera desbalanceada: conviene reducir efectivo ocioso y diversificar entre núcleo y renta fija."
        }

        return PortfolioHealthReport(totalScore, fink, buffett, dumrauf, liquidez, diag, prioridades)
    }

    fun buildStep1Proposal(): List<Step1SuggestedAllocation> = listOf(
        Step1SuggestedAllocation("SPY", "CEDEAR", 25, "Núcleo diversificado global (Fink · ETF Core)"),
        Step1SuggestedAllocation("QQQ", "CEDEAR", 15, "Exposición tecnológica núcleo (ETF Core)"),
        Step1SuggestedAllocation("MSFT", "CEDEAR", 12, "Calidad duradera y nube/IA (Buffett ≥ 4/5)"),
        Step1SuggestedAllocation("MELI", "CEDEAR", 10, "Líder fintech y comercio LatAm"),
        Step1SuggestedAllocation("BRK.B", "CEDEAR", 8, "Valor defensivo diversificado"),
        Step1SuggestedAllocation("AL30", "BONO", 15, "Renta fija soberana en USD"),
        Step1SuggestedAllocation("YMCQO", "ON", 10, "Renta fija corporativa energética"),
        Step1SuggestedAllocation("CAUCION", "CAUCION", 5, "Liquidez remunerada para oportunidades")
    )
}
