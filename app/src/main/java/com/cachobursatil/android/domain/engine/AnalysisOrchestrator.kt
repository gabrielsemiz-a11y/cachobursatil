package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.NewsItemEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.AiVerdict
import com.cachobursatil.android.data.remote.ChartRange
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.MarketCategory
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.OhlcSeries
import com.cachobursatil.android.data.remote.YahooFinanceClient
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
    val macroSnapshot: MacroSnapshot? = null,
    val committee: CommitteeConsensus,
    val verdict: AiVerdict,
    val relevantNews: List<NewsItemEntity>,
    val verdictPending: Boolean = false,
    val situationBrief: SituationBrief? = null
)

class AnalysisOrchestrator(
    private val yahooFinanceClient: YahooFinanceClient,
    private val marketApiClient: MarketApiClient,
    private val newsApiClient: NewsApiClient,
    private val cloudAiClient: CloudAiClient,
    private val committeeEngine: CommitteeEngine,
    private val legendsKnowledgeBase: LegendsKnowledgeBase,
    private val macroContextEngine: MacroContextEngine
) {
    suspend fun runFullAnalysis(
        ticker: String,
        range: ChartRange,
        knownQuote: MarketQuote?,
        position: PositionEntity?,
        horizonCode: String,
        portfolioWeightPct: Double,
        inflationMonthlyPct: Double,
        onProgress: (AnalysisStageProgress) -> Unit,
        onPartialResult: (FullAnalysisResult) -> Unit = {}
    ): FullAnalysisResult = coroutineScope {
        val cleanTicker = ticker.trim().uppercase()
        val catalogSpec = FixedIncomeCatalog.lookup(cleanTicker)

        onProgress(AnalysisStageProgress(1, 0.25f, "1. Buscando precios, inflación prevista y noticias..."))

        val macroDef = async {
            runCatching { macroContextEngine.refreshIfNeeded(inflationMonthlyPct) }
                .getOrElse { macroContextEngine.getCachedOrDefault(inflationMonthlyPct) }
        }

        // Si no tenemos la cotización precargada y el ticker es de renta fija conocida (o si hace falta buscarlo), la buscamos en vivo
        val liveQuoteDef = async {
            if (knownQuote != null && knownQuote.price > 0.0) {
                knownQuote
            } else {
                val cats = when (catalogSpec?.assetType) {
                    "LETRA" -> listOf(MarketCategory.LETRAS, MarketCategory.BONOS)
                    "ON" -> listOf(MarketCategory.ONS, MarketCategory.BONOS)
                    "BONO" -> listOf(MarketCategory.BONOS, MarketCategory.LETRAS)
                    else -> listOf(MarketCategory.CEDEARS, MarketCategory.ACCIONES, MarketCategory.BONOS, MarketCategory.LETRAS, MarketCategory.ONS)
                }
                cats.map { cat ->
                    async {
                        val list = runCatching { marketApiClient.fetchQuotes(cat) }.getOrDefault(emptyList())
                        list.firstOrNull { it.ticker.equals(cleanTicker, true) && it.price > 0.0 }
                    }
                }.awaitAll().firstOrNull()
            }
        }

        val resolvedQuote = liveQuoteDef.await() ?: knownQuote
        val assetType = position?.tipo
            ?: resolvedQuote?.assetType
            ?: catalogSpec?.assetType
            ?: "CEDEAR"
        val currency = position?.moneda
            ?: resolvedQuote?.currency
            ?: catalogSpec?.currency
            ?: "USD"
        val isFixedIncome = assetType.uppercase() in setOf("BONO", "LETRA", "ON") || catalogSpec != null

        val seriesDef = async {
            if (isFixedIncome) null else yahooFinanceClient.fetchHistory(cleanTicker, range)
        }
        val newsDef = async {
            runCatching { newsApiClient.fetchRecentNews(cleanTicker, assetType) }.getOrElse { emptyList() }
        }

        val macro = macroDef.await()
        val series = seriesDef.await()
        val allNews = newsDef.await()
        val topNews = newsApiClient.selectTopRelevantForRag(cleanTicker, allNews, limit = 5)

        onProgress(AnalysisStageProgress(2, 0.55f, "2. Calculando indicadores y comité..."))
        val livePrice = resolvedQuote?.price?.takeIf { it > 0.0 } ?: position?.ultimoPrecio ?: 0.0
        val technical = when {
            series != null -> TechnicalEngine.analyze(series)
            else -> TechnicalEngine.createSyntheticSnapshot(
                ticker = cleanTicker,
                price = livePrice,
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
                inflationMonthlyPct = macro.inflationMonthlyPct,
                horizon = horizonCode,
                precioCompra100Vn = livePrice,
                macroSourceLabel = macro.inflationSourceLabel
            )
        } else null

        val situationBrief = SituationBriefEngine.build(
            ticker = cleanTicker,
            assetType = assetType,
            currency = technical.currency.ifBlank { currency },
            technical = technical,
            fixedIncome = fixedIncome,
            macro = macro,
            news = topNews.ifEmpty { allNews }
        )

        val committee = committeeEngine.evaluateAllDeterministic(
            ticker = cleanTicker,
            assetType = assetType,
            technical = technical,
            horizonCode = horizonCode,
            fixedIncome = fixedIncome,
            situationBrief = situationBrief
        )

        val fiSummary = fixedIncome?.let {
            buildString {
                append("${it.tipoAjusteLabel} · ${it.veredictoCorto} · ${it.tirLabel} · Venc.: ${it.vencimientoLabel}")
                if (it.simulacionResumen.isNotBlank()) append(" · ${it.simulacionResumen}")
            }
        }.orEmpty()

        val initialVerdict = cloudAiClient.buildDeterministicFallback(cleanTicker, technical, fiSummary)
        onPartialResult(
            FullAnalysisResult(
                ticker = cleanTicker,
                assetType = assetType,
                currency = technical.currency.ifBlank { currency },
                series = series,
                technical = technical,
                fixedIncome = fixedIncome,
                macroSnapshot = macro,
                committee = committee,
                verdict = initialVerdict,
                relevantNews = allNews,
                verdictPending = true,
                situationBrief = situationBrief
            )
        )

        onProgress(AnalysisStageProgress(3, 0.85f, "3. Elaborando consejo personalizado (hasta 60 s)..."))
        val horizonLabel = PortfolioHorizonPolicy.forCode(horizonCode).label

        val verdict = cloudAiClient.analyzeAsset(
            ticker = cleanTicker,
            technical = technical,
            horizonLabel = horizonLabel,
            portfolioWeightPct = portfolioWeightPct,
            fivePremises = legendsKnowledgeBase.globalFivePremises(),
            topNewsHeadlines = topNews.map { "${it.titulo} (${it.sesgo})" },
            fixedIncomeSummary = fiSummary,
            macroContextSummary = macro.formatForAiPrompt(),
            situationBriefSummary = situationBrief.promptBlock
        )

        onProgress(AnalysisStageProgress(4, 1.0f, "4. Listo"))
        FullAnalysisResult(
            ticker = cleanTicker,
            assetType = assetType,
            currency = technical.currency.ifBlank { currency },
            series = series,
            technical = technical,
            fixedIncome = fixedIncome,
            macroSnapshot = macro,
            committee = committee,
            verdict = verdict,
            relevantNews = allNews,
            situationBrief = situationBrief
        )
    }
}
