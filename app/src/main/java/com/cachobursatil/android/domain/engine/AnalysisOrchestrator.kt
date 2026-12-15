package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.NewsItemEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.AiVerdict
import com.cachobursatil.android.data.remote.ChartRange
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.OhlcSeries
import com.cachobursatil.android.data.remote.YahooFinanceClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class AnalysisStageProgress(
    val stepIndex: Int, // 1..4
    val progressFraction: Float,
    val label: String
)

data class FullAnalysisResult(
    val ticker: String,
    val assetType: String,
    val currency: String,
    val series: OhlcSeries?,
    val technical: TechnicalSnapshot,
    val fixedIncome: FixedIncomeAssessment?,
    val committee: CommitteeConsensus,
    val verdict: AiVerdict,
    val relevantNews: List<NewsItemEntity>
)

class AnalysisOrchestrator(
    private val yahooFinanceClient: YahooFinanceClient,
    private val marketApiClient: MarketApiClient,
    private val newsApiClient: NewsApiClient,
    private val cloudAiClient: CloudAiClient,
    private val committeeEngine: CommitteeEngine,
    private val legendsKnowledgeBase: LegendsKnowledgeBase
) {
    suspend fun runFullAnalysis(
        ticker: String,
        range: ChartRange,
        knownQuote: MarketQuote?,
        position: PositionEntity?,
        horizonCode: String,
        portfolioWeightPct: Double,
        inflationMonthlyPct: Double,
        onProgress: (AnalysisStageProgress) -> Unit
    ): FullAnalysisResult = coroutineScope {
        val cleanTicker = ticker.trim().uppercase()
        val assetType = position?.tipo ?: knownQuote?.assetType ?: "CEDEAR"
        val currency = position?.moneda ?: knownQuote?.currency ?: "USD"
        val isFixedIncome = assetType.uppercase() in setOf("BONO", "LETRA", "ON")

        onProgress(AnalysisStageProgress(1, 0.25f, "1. Buscando precios y noticias..."))
        val seriesDef = async {
            if (isFixedIncome) null else yahooFinanceClient.fetchHistory(cleanTicker, range)
        }
        val newsDef = async {
            runCatching { newsApiClient.fetchRecentNews(cleanTicker) }.getOrElse { emptyList() }
        }

        val series = seriesDef.await()
        val allNews = newsDef.await()
        val topNews = newsApiClient.selectTopRelevantForRag(cleanTicker, allNews, limit = 3)

        onProgress(AnalysisStageProgress(2, 0.55f, "2. Calculando indicadores y comité..."))
        val technical = when {
            series != null -> TechnicalEngine.analyze(series)
            else -> TechnicalEngine.createSyntheticSnapshot(
                ticker = cleanTicker,
                price = knownQuote?.price ?: position?.ultimoPrecio ?: 0.0,
                currency = currency
            )
        }

        val fixedIncome = if (isFixedIncome) {
            FixedIncomeEvaluator.evaluate(
                ticker = cleanTicker,
                assetType = assetType,
                currency = currency,
                tirPct = position?.tir ?: 0.0,
                paridadPct = position?.paridad ?: 0.0,
                fechaVencimientoIso = position?.fechaVencimiento.orEmpty(),
                tipoAjusteExplicit = position?.tipoAjuste.orEmpty(),
                esquemaPago = position?.esquemaPago.orEmpty(),
                legislacion = position?.legislacion.orEmpty(),
                cuponAnual = position?.cuponAnual ?: 0.0,
                inflationMonthlyPct = inflationMonthlyPct,
                horizon = horizonCode
            )
        } else null

        val committee = committeeEngine.evaluateAllDeterministic(
            ticker = cleanTicker,
            assetType = assetType,
            technical = technical,
            horizonCode = horizonCode,
            fixedIncome = fixedIncome
        )

        onProgress(AnalysisStageProgress(3, 0.80f, "3. Sintetizando veredicto del asistente..."))
        val horizonLabel = PortfolioHorizonPolicy.forCode(horizonCode).label
        val fiSummary = fixedIncome?.let { "${it.tipoAjusteLabel} · ${it.veredictoCorto} · ${it.tirLabel} · ${it.vencimientoLabel}" }.orEmpty()

        val verdict = cloudAiClient.analyzeAsset(
            ticker = cleanTicker,
            technical = technical,
            horizonLabel = horizonLabel,
            portfolioWeightPct = portfolioWeightPct,
            fivePremises = legendsKnowledgeBase.globalFivePremises(),
            topNewsHeadlines = topNews.map { "${it.titulo} (${it.sesgo})" },
            fixedIncomeSummary = fiSummary
        )

        onProgress(AnalysisStageProgress(4, 1.0f, "4. Listo"))
        FullAnalysisResult(
            ticker = cleanTicker,
            assetType = assetType,
            currency = technical.currency.ifBlank { currency },
            series = series,
            technical = technical,
            fixedIncome = fixedIncome,
            committee = committee,
            verdict = verdict,
            relevantNews = allNews
        )
    }
}
