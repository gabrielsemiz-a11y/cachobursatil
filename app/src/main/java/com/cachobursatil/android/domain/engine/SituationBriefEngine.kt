package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.NewsItemEntity

data class SituationBrief(
    val technicalLine: String,
    val companyLine: String,
    val geopoliticalLine: String,
    val newsBias: String, // POSITIVO, NEGATIVO, MIXTO, NEUTRAL
    val geopoliticalRiskHigh: Boolean,
    val sourceNames: List<String>,
    val promptBlock: String
)

object SituationBriefEngine {

    private val geoKeywords = listOf(
        "war" to "conflicto geopolítico",
        "guerra" to "conflicto geopolítico",
        "iran" to "tensión en Medio Oriente / petróleo",
        "oil" to "volatilidad del petróleo y energía",
        "petróleo" to "volatilidad del petróleo y energía",
        "petroleo" to "volatilidad del petróleo y energía",
        "china" to "tensiones comerciales con China",
        "chip" to "restricciones o demanda de semiconductores",
        "semiconductor" to "cadena global de semiconductores",
        "tariff" to "aranceles comerciales EE.UU.",
        "arancel" to "aranceles comerciales",
        "sanction" to "sanciones y controles de exportación",
        "fed" to "ciclo de tasas de la Reserva Federal",
        "rate" to "sensibilidad a tasas de interés",
        "tasa" to "sensibilidad a tasas de interés",
        "downgrade" to "rebaja de calificación crediticia"
    )

    fun build(
        ticker: String,
        assetType: String,
        currency: String,
        technical: TechnicalSnapshot,
        fixedIncome: FixedIncomeAssessment?,
        macro: MacroSnapshot,
        news: List<NewsItemEntity>
    ): SituationBrief {
        val isUsdOrCedear = assetType.equals("CEDEAR", ignoreCase = true) || currency.equals("USD", ignoreCase = true)
        val desc = TickerCatalog.describe(ticker, assetType)

        // 1. Foto técnica / renta fija
        val technicalLine = if (fixedIncome != null) {
            buildString {
                append("$ticker ($desc): ${fixedIncome.tipoAjusteLabel}, ${fixedIncome.tirLabel}, vencimiento ${fixedIncome.vencimientoLabel}.")
                if (fixedIncome.simulacionResumen.isNotBlank()) {
                    append(" ${fixedIncome.simulacionResumen}")
                }
            }
        } else {
            val range52 = if (technical.low52w > 0.0 && technical.high52w > technical.low52w) {
                val pctFromHigh = ((technical.lastClose - technical.high52w) / technical.high52w) * 100.0
                " Rango 52 sem.: ${Formatters.money(technical.low52w, currency)} – ${Formatters.money(technical.high52w, currency)} (${Formatters.pct(pctFromHigh)} desde máximo)."
            } else ""
            "$ticker ($desc) en ${Formatters.money(technical.lastClose, currency)} (${Formatters.pct(technical.changePeriodPct)}), tendencia ${technical.trendLabel}, RSI ${"%.1f".format(technical.rsi14)}, soporte ${Formatters.money(technical.soporte20d, currency)} / techo ${Formatters.money(technical.resistencia20d, currency)}.$range52"
        }

        // 2. Qué atraviesa la empresa (noticias corporativas recientes)
        val corpNews = news.filterNot { it.activosCsv == "GEOPOLITICA" }.take(3)
        val sources = news.map { it.fuente }.filter { it.isNotBlank() }.distinct().take(5)
        val posCount = news.count { it.sesgo == "POSITIVO" }
        val negCount = news.count { it.sesgo == "NEGATIVO" }
        val bias = when {
            posCount > 0 && negCount > 0 && negCount >= posCount -> "MIXTO"
            negCount > posCount -> "NEGATIVO"
            posCount > negCount -> "POSITIVO"
            else -> "NEUTRAL"
        }

        val companyLine = if (corpNews.isNotEmpty()) {
            val headlines = corpNews.joinToString(" · ") { "${it.titulo} (${it.fuente})" }
            "Frente corporativo (sesgo ${bias.lowercase()}): $headlines."
        } else {
            "Sin noticias corporativas críticas de los últimos 3 días para $ticker; el seguimiento se apoya en precios y volumen."
        }

        // 3. Ruido político, guerras, petróleo, China/chips y ciclo de tasas
        val fullNewsText = news.joinToString(" ") { "${it.titulo} ${it.resumen}" }.lowercase()
        val detectedThemes = geoKeywords
            .filter { (kw, _) -> fullNewsText.contains(kw) }
            .map { it.second }
            .distinct()
            .take(4)

        val geoRiskHigh = detectedThemes.isNotEmpty() || negCount >= 2 || (isUsdOrCedear && macro.fedCycleSummary.contains("alcista", ignoreCase = true))

        val geopoliticalLine = buildString {
            if (detectedThemes.isNotEmpty()) {
                append("Ruido geopolítico y sectorial detectado: ${detectedThemes.joinToString(", ")}. ")
            } else {
                append("Sin alertas geopolíticas puntuales en los titulares de las últimas 72 h. ")
            }
            if (isUsdOrCedear) {
                append("Contexto EE.UU.: inflación ${Formatters.pct(macro.usInflationAnnualPct, false)} anual y Fed en ${macro.fedFundsRange} (${macro.fedCycleSummary}).")
            } else {
                append("Contexto local: inflación proyectada ${Formatters.pct(macro.inflationMonthlyPct, false)}/mes (~${Formatters.pct(macro.inflationAnnualPct, false)} anual) · ${macro.auctionSummary}.")
            }
        }

        val promptBlock = buildString {
            appendLine("Resumen de situación de posición ($ticker):")
            appendLine("1. Técnicos y precio: $technicalLine")
            appendLine("2. Actualidad de la empresa: $companyLine")
            appendLine("3. Ruido político, guerras y macro: $geopoliticalLine")
        }

        return SituationBrief(
            technicalLine = technicalLine,
            companyLine = companyLine,
            geopoliticalLine = geopoliticalLine,
            newsBias = bias,
            geopoliticalRiskHigh = geoRiskHigh,
            sourceNames = sources,
            promptBlock = promptBlock
        )
    }
}
