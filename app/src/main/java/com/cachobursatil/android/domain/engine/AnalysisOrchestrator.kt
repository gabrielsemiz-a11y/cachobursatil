package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.NewsRagEntity
import com.cachobursatil.android.data.remote.AssetAnalysisVerdict
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.YahooChartSeries
import com.cachobursatil.android.data.remote.YahooFinanceClient
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class OrchestratedConclusion(
    val accionFinal: String,
    val confianzaPct: Int,
    val resumenEjecutivo: String,
    val zonaEntrada: String,
    val topePosicionPct: Double,
    val modoSintesis: String
)

data class OrchestratedAnalysisResult(
    val series: YahooChartSeries,
    val technical: TechnicalSnapshot,
    val recentNews: List<NewsRagEntity>,
    val verdict: AssetAnalysisVerdict,
    val committee: CommitteeReport,
    val conclusion: OrchestratedConclusion
)

object AnalysisOrchestrator {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Orquestador en 4 etapas cancelables:
     * 1. Datos en paralelo (Yahoo Finance + Noticias <= 3 dias)
     * 2. Especialistas en paralelo (Veredicto + Comite de Leyendas con freno por profundidad)
     * 3. Control de riesgo deterministico en Kotlin (Consenso ponderado + Tope Risk Manager)
     * 4. Sintesis final ejecutiva (Portfolio Manager)
     */
    suspend fun runFullAnalysis(
        ticker: String,
        portfolioWeightPct: Double?,
        committeeFilter: CommitteeFilter,
        criteria: EvaluationCriteriaConfig,
        depth: AnalysisDepth,
        yahooFinanceClient: YahooFinanceClient,
        newsApiClient: NewsApiClient,
        cloudAiClient: CloudAiClient,
        groqKey: String,
        groqModel: String,
        openRouterKey: String,
        nemotronModel: String,
        denyDataCollection: Boolean,
        localOnlyMode: Boolean,
        onStage: (String) -> Unit
    ): OrchestratedAnalysisResult? = coroutineScope {
        val clean = ticker.trim().uppercase()
        if (clean.isEmpty()) return@coroutineScope null

        onStage("Etapa 1/4 · Descargando precios y noticias recientes en paralelo...")
        val seriesDef = async { yahooFinanceClient.fetchDailySeries(clean) }
        val newsDef = async {
            if (criteria.noticiasRecientes3d) newsApiClient.fetchRecentNews(clean, 3L) else emptyList()
        }

        val series = seriesDef.await() ?: return@coroutineScope null
        val freshNews = newsDef.await()
        val tech = TechnicalEngine.analyzeSeries(
            ticker = clean,
            currency = series.currency,
            closes = series.closes,
            lows = series.lows,
            highs = series.highs
        )

        val effectiveFilter = if (depth == AnalysisDepth.RAPIDO && committeeFilter == CommitteeFilter.TODAS) {
            CommitteeFilter.VALUE
        } else {
            committeeFilter
        }

        onStage("Etapa 2/4 · Evaluando activo y consultando Comité en paralelo...")
        val verdictDef = async {
            cloudAiClient.analyzeAsset(
                ticker = clean,
                technical = tech,
                recentHeadlines = freshNews.map { it.titulo },
                portfolioWeightPct = portfolioWeightPct,
                criteria = criteria,
                depth = depth,
                groqKey = groqKey,
                groqModel = groqModel,
                openRouterKey = openRouterKey,
                nemotronModel = nemotronModel,
                denyDataCollection = denyDataCollection,
                localOnlyMode = localOnlyMode
            )
        }
        val committeeDef = async {
            CommitteeEngine.runCommittee(
                technical = tech,
                filter = effectiveFilter,
                cloudAiClient = cloudAiClient,
                groqKey = groqKey,
                groqModel = groqModel,
                openRouterKey = openRouterKey,
                nemotronModel = nemotronModel,
                denyDataCollection = denyDataCollection,
                localOnlyMode = localOnlyMode
            )
        }

        val verdict = verdictDef.await()
        val committee = committeeDef.await()

        onStage("Etapa 3/4 · Aplicando consenso ponderado y límite de riesgo...")
        val conclusion = synthesizeFinalConclusion(
            technical = tech,
            verdict = verdict,
            committee = committee,
            headlines = freshNews.map { it.titulo },
            cloudAiClient = cloudAiClient,
            groqKey = groqKey,
            groqModel = groqModel,
            openRouterKey = openRouterKey,
            nemotronModel = nemotronModel,
            denyDataCollection = denyDataCollection,
            localOnlyMode = localOnlyMode,
            onStage = onStage
        )

        OrchestratedAnalysisResult(
            series = series,
            technical = tech,
            recentNews = freshNews,
            verdict = verdict,
            committee = committee,
            conclusion = conclusion
        )
    }

    suspend fun synthesizeFinalConclusion(
        technical: TechnicalSnapshot,
        verdict: AssetAnalysisVerdict,
        committee: CommitteeReport,
        headlines: List<String>,
        cloudAiClient: CloudAiClient,
        groqKey: String,
        groqModel: String,
        openRouterKey: String,
        nemotronModel: String,
        denyDataCollection: Boolean,
        localOnlyMode: Boolean,
        onStage: (String) -> Unit = {}
    ): OrchestratedConclusion {
        onStage("Etapa 4/4 · Redactando conclusión final unificada...")
        val c = committee.consensus
        val prompt = buildString {
            appendLine("Sos el Director de Inversiones (Portfolio Manager). Sintetizá en un solo dictamen claro para el inversor.")
            appendLine("Activo: ${technical.ticker} | Señal TradingView: ${technical.gaugeLabel} | RSI: ${String.format("%.1f", technical.rsi14)} | Soporte 20d: ${String.format("%.2f", technical.soporte20d)}")
            appendLine("Veredicto preliminar: ${verdict.accion} (${verdict.confianzaPct}%) | Comité (${committee.filter.label}): ${c.veredicto} (${c.aFavor} a favor, ${c.aLaEspera} espera, ${c.enContra} en contra, score ${String.format("%.2f", c.scorePonderado)})")
            appendLine("Tope máximo de posición (Risk Manager): ${String.format("%.1f", committee.maxPositionPct)}%")
            if (headlines.isNotEmpty()) appendLine("Noticias recientes: ${headlines.take(2).joinToString(" | ")}")
            appendLine("Respondé SOLO JSON: {\"accion_final\":\"COMPRAR|MANTENER|VENDER\",\"confianza_pct\":75,\"resumen_ejecutivo\":\"2 oraciones claras en castellano\",\"zona_entrada\":\"texto corto\"}")
        }

        val raw = cloudAiClient.completeJsonPrompt(
            prompt = prompt,
            maxTokens = 400,
            groqKey = groqKey,
            groqModel = groqModel,
            openRouterKey = openRouterKey,
            nemotronModel = nemotronModel,
            denyDataCollection = denyDataCollection,
            localOnlyMode = localOnlyMode
        )

        val parsed = raw?.let { parseConclusion(it, committee.maxPositionPct) }
        if (parsed != null) return parsed

        return buildDeterministicConclusion(technical, verdict, committee)
    }

    fun buildDeterministicConclusion(
        technical: TechnicalSnapshot,
        verdict: AssetAnalysisVerdict,
        committee: CommitteeReport
    ): OrchestratedConclusion {
        val c = committee.consensus
        val finalAction = when {
            c.scorePonderado >= 0.25 && verdict.accion != "VENDER" -> "COMPRAR"
            c.scorePonderado <= -0.25 -> "VENDER"
            else -> "MANTENER"
        }
        val conf = ((verdict.confianzaPct + (kotlin.math.abs(c.scorePonderado) * 100.0).toInt()) / 2).coerceIn(45, 92)
        val resumen = "El Comité (${c.aFavor} a favor, ${c.aLaEspera} espera, ${c.enContra} en contra) y la señal técnica ${technical.gaugeLabel} convergen en $finalAction. Respetar un tope máximo de ${String.format("%.1f", committee.maxPositionPct)}% de cartera por volatilidad (${String.format("%.0f", technical.annualizedVolatilityPct)}% anual)."
        return OrchestratedConclusion(
            accionFinal = finalAction,
            confianzaPct = conf,
            resumenEjecutivo = resumen,
            zonaEntrada = "Zona de soporte cercana a ${String.format("%.2f", technical.soporte20d)}",
            topePosicionPct = committee.maxPositionPct,
            modoSintesis = "Síntesis cuantitativa integrada"
        )
    }

    private fun parseConclusion(rawText: String, maxCap: Double): OrchestratedConclusion? {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val o = json.parseToJsonElement(rawText.substring(start, end + 1)).jsonObject
            val acc = o["accion_final"]?.jsonPrimitive?.contentOrNull?.uppercase()?.let {
                when {
                    it.contains("COMPR") -> "COMPRAR"
                    it.contains("VEND") -> "VENDER"
                    else -> "MANTENER"
                }
            } ?: "MANTENER"
            val conf = (o["confianza_pct"]?.jsonPrimitive?.intOrNull ?: 72).coerceIn(10, 99)
            val res = o["resumen_ejecutivo"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Conclusión unificada basada en consenso del Comité e indicadores técnicos."
            val zona = o["zona_entrada"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Esperar confirmación en soporte"
            OrchestratedConclusion(acc, conf, res, zona, maxCap, "Síntesis del Director de Inversiones")
        }.getOrNull()
    }
}
