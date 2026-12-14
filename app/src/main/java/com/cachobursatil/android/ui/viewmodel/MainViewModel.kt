package com.cachobursatil.android.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.NewsRagEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PortfolioReviewEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.local.PriceAlertEntity
import com.cachobursatil.android.data.remote.AssetAnalysisVerdict
import com.cachobursatil.android.data.remote.AssetCategory
import com.cachobursatil.android.data.remote.CaucionCurveSnapshot
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.ConnectionCheckResult
import com.cachobursatil.android.data.remote.ConnectionTester
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.data.remote.MepSnapshot
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.PcSyncClient
import com.cachobursatil.android.data.remote.RankingOpportunityItem
import com.cachobursatil.android.data.remote.YahooChartSeries
import com.cachobursatil.android.data.remote.YahooFinanceClient
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.AppSettingsSnapshot
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.data.security.SecurePrefsStore
import com.cachobursatil.android.domain.engine.AnalysisOrchestrator
import com.cachobursatil.android.domain.engine.AuditPositionDecision
import com.cachobursatil.android.domain.engine.BackupManager
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.domain.engine.CommitteeEngine
import com.cachobursatil.android.domain.engine.CommitteeFilter
import com.cachobursatil.android.domain.engine.CommitteeReport
import com.cachobursatil.android.domain.engine.OrchestratedConclusion
import com.cachobursatil.android.domain.engine.PdfReportGenerator
import com.cachobursatil.android.domain.engine.PortfolioAuditEngine
import com.cachobursatil.android.domain.engine.PortfolioHealthReport
import com.cachobursatil.android.domain.engine.Step1SuggestedAllocation
import com.cachobursatil.android.domain.engine.TechnicalEngine
import com.cachobursatil.android.domain.engine.TechnicalSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class MainUiState(
    // Mercado
    val isLoadingMarket: Boolean = false,
    val mep: MepSnapshot = MepSnapshot(0.0, "Pendiente", "--:--"),
    val caucionCurve: CaucionCurveSnapshot = CaucionCurveSnapshot(
        tna1Dia = 0.0,
        curva = emptyList(),
        fuente = "Sin dato en vivo (última hora)",
        actualizadoHora = "--:--",
        fetchedAtEpochMs = 0L
    ),
    val selectedCategory: AssetCategory = AssetCategory.CEDEAR,
    val quotes: List<MarketQuote> = emptyList(),
    val rankingItems: List<RankingOpportunityItem> = emptyList(),
    val isLoadingRanking: Boolean = false,
    val alerts: List<PriceAlertEntity> = emptyList(),

    // Carteras
    val portfolios: List<PortfolioEntity> = emptyList(),
    val activePortfolioId: Long = 1L,
    val balances: List<PortfolioBalanceEntity> = emptyList(),
    val positions: List<PositionEntity> = emptyList(),
    val cauciones: List<CaucionEntity> = emptyList(),
    val totalPatrimonyArs: Double = 0.0,
    val totalPatrimonyUsd: Double = 0.0,
    val step1Proposal: List<Step1SuggestedAllocation> = PortfolioAuditEngine.buildStep1Proposal(),
    val exportedCsvPreview: String? = null,

    // Auditoria Paso 2 & Paso 3
    val isAuditing: Boolean = false,
    val auditProgressText: String = "",
    val auditDecisions: List<AuditPositionDecision> = emptyList(),
    val healthReport: PortfolioHealthReport = PortfolioAuditEngine.computeHealth(
        emptyList(), emptyList(), emptyList(), 1200.0, true
    ),
    val reviews: List<PortfolioReviewEntity> = emptyList(),

    // Analisis & Orquestador & Comite 13 Leyendas & Noticias 3d & PDF
    val analysisTickerInput: String = "NVDA",
    val isAnalyzing: Boolean = false,
    val analysisStageText: String = "",
    val chartSeries: YahooChartSeries? = null,
    val technicalSnapshot: TechnicalSnapshot? = null,
    val analysisVerdict: AssetAnalysisVerdict? = null,
    val orchestratedConclusion: OrchestratedConclusion? = null,
    val committeeFilter: CommitteeFilter = CommitteeFilter.TODAS,
    val isRunningCommittee: Boolean = false,
    val committeeReport: CommitteeReport? = null,
    val recentNews: List<NewsRagEntity> = emptyList(),
    val isRefreshingNews: Boolean = false,

    // Ajustes & Backup & Sync
    val settings: AppSettingsSnapshot = AppSettingsSnapshot(),
    val connectionChecks: List<ConnectionCheckResult> = emptyList(),
    val isTestingConnections: Boolean = false,
    val pcSyncStatus: String = "",
    val backupJsonExport: String = "",

    // Mensajes
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val yahooFinanceClient: YahooFinanceClient,
    private val newsApiClient: NewsApiClient,
    private val cloudAiClient: CloudAiClient,
    private val pcSyncClient: PcSyncClient,
    private val connectionTester: ConnectionTester
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(settings = securePrefs.getSnapshot())
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val activePortfolioIdFlow = MutableStateFlow(1L)
    private var analysisJob: Job? = null
    private var committeeJob: Job? = null
    private var auditJob: Job? = null

    init {
        observeDatabase()
        refreshMarket()
        refreshNews(null)
    }

    private fun observeDatabase() {
        val pDao = database.portfolioDao()
        viewModelScope.launch {
            pDao.observePortfolios().collect { list ->
                val currentId = activePortfolioIdFlow.value
                val validId = if (list.any { it.id == currentId }) currentId else list.firstOrNull()?.id ?: 1L
                if (validId != currentId) activePortfolioIdFlow.value = validId
                _uiState.update { it.copy(portfolios = list, activePortfolioId = validId) }
            }
        }
        viewModelScope.launch {
            activePortfolioIdFlow.flatMapLatest { pDao.observeBalances(it) }.collect { bal ->
                _uiState.update { st -> recalcPortfolioMetrics(st.copy(balances = bal)) }
            }
        }
        viewModelScope.launch {
            activePortfolioIdFlow.flatMapLatest { pDao.observePositions(it) }.collect { pos ->
                _uiState.update { st -> recalcPortfolioMetrics(st.copy(positions = pos)) }
            }
        }
        viewModelScope.launch {
            activePortfolioIdFlow.flatMapLatest { pDao.observeCauciones(it) }.collect { cauc ->
                _uiState.update { st -> recalcPortfolioMetrics(st.copy(cauciones = cauc)) }
            }
        }
        viewModelScope.launch {
            activePortfolioIdFlow.flatMapLatest { pDao.observeReviews(it) }.collect { rev ->
                _uiState.update { it.copy(reviews = rev) }
            }
        }
        viewModelScope.launch {
            database.alertsDao().observeAlerts().collect { alerts ->
                _uiState.update { it.copy(alerts = alerts) }
            }
        }
        viewModelScope.launch {
            database.newsDao().observeRecentNews().collect { news ->
                val onlyFresh = news.filter { NewsApiClient.isWithinDays(it.publicadaEn, 3L) }
                _uiState.update { it.copy(recentNews = onlyFresh) }
            }
        }
    }

    private fun recalcPortfolioMetrics(st: MainUiState): MainUiState {
        val totalArs = computeTotalPortfolioArs(st)
        val safeMep = if (st.mep.precio > 0.0) st.mep.precio else 1200.0
        val health = PortfolioAuditEngine.computeHealth(
            st.positions, st.balances, st.cauciones, st.mep.precio, st.settings.criteria.dumraufIamc
        )
        return st.copy(
            totalPatrimonyArs = totalArs,
            totalPatrimonyUsd = if (safeMep > 0.0) totalArs / safeMep else 0.0,
            healthReport = health
        )
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun postMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun selectPortfolio(portfolioId: Long) {
        activePortfolioIdFlow.value = portfolioId
        _uiState.update { it.copy(activePortfolioId = portfolioId, auditDecisions = emptyList()) }
    }

    fun createPortfolio(nombre: String, objetivo: String, nota: String) {
        val clean = nombre.trim()
        if (clean.isEmpty()) {
            postMessage("Ingresá un nombre para la cartera")
            return
        }
        viewModelScope.launch {
            val now = Instant.now().toString()
            val dao = database.portfolioDao()
            val id = dao.insertPortfolio(
                PortfolioEntity(
                    nombre = clean,
                    objetivo = objetivo.ifBlank { "LARGO_PLAZO" },
                    nota = nota.trim(),
                    creadoEn = now,
                    actualizadoEn = now
                )
            )
            dao.upsertBalance(PortfolioBalanceEntity(id, "ARS", 0.0, now))
            dao.upsertBalance(PortfolioBalanceEntity(id, "USD", 0.0, now))
            selectPortfolio(id)
            postMessage("Cartera '$clean' creada")
        }
    }

    fun updateBalance(moneda: String, nuevoMonto: Double) {
        if (nuevoMonto < 0.0) {
            postMessage("El saldo no puede ser negativo")
            return
        }
        viewModelScope.launch {
            val pid = activePortfolioIdFlow.value
            database.portfolioDao().upsertBalance(
                PortfolioBalanceEntity(pid, moneda.uppercase(), nuevoMonto, Instant.now().toString())
            )
            postMessage("Saldo $moneda actualizado")
        }
    }

    fun executeTrade(
        ticker: String,
        tipoActivo: String,
        lado: String,
        cantidad: Double,
        precioUnitario: Double,
        moneda: String,
        tir: Double? = null,
        paridad: Double? = null
    ) {
        viewModelScope.launch {
            try {
                val fee = _uiState.value.settings.simFeePct
                val neto = database.portfolioDao().executeTradeAtomic(
                    portfolioId = activePortfolioIdFlow.value,
                    ticker = ticker,
                    tipoActivo = tipoActivo,
                    lado = lado,
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    moneda = moneda,
                    feePct = fee,
                    tir = tir,
                    paridad = paridad,
                    nowIso = Instant.now().toString()
                )
                postMessage("$lado de ${ticker.uppercase()} registrada (${String.format("%,.0f", neto)} $moneda)")
            } catch (e: Exception) {
                postMessage(e.message ?: "No se pudo registrar la operación")
            }
        }
    }

    fun createCaucion(capital: Double, tna: Double, dias: Int, moneda: String = "ARS") {
        viewModelScope.launch {
            try {
                val est = CaucionCalculator.estimate(capital, tna, dias)
                database.portfolioDao().createCaucionAtomic(
                    portfolioId = activePortfolioIdFlow.value,
                    moneda = moneda,
                    capital = capital,
                    tna = tna,
                    plazoDias = dias,
                    fechaInicio = LocalDate.now().toString(),
                    fechaVencimiento = est.fechaVencimiento.toString(),
                    montoFinal = est.montoFinal,
                    nowIso = Instant.now().toString()
                )
                postMessage("Caución a $dias días colocada (TNA ${String.format("%.1f", tna)}%)")
            } catch (e: Exception) {
                postMessage(e.message ?: "No se pudo colocar la caución")
            }
        }
    }

    fun liquidarCaucion(caucionId: Long) {
        viewModelScope.launch {
            try {
                val finalAmt = database.portfolioDao().liquidarCaucionAtomic(
                    caucionId = caucionId,
                    nowIso = Instant.now().toString()
                )
                postMessage("Caución liquidada (+${String.format("%,.0f", finalAmt)})")
            } catch (e: Exception) {
                postMessage(e.message ?: "No se pudo liquidar la caución")
            }
        }
    }

    fun exportPositionsCsv() {
        val st = _uiState.value
        val sb = StringBuilder()
        sb.appendLine("ticker,tipo_activo,moneda,cantidad,precio_promedio,ultimo_precio,tir,paridad")
        st.positions.forEach { p ->
            sb.appendLine("${p.ticker},${p.tipoActivo},${p.moneda},${p.cantidad},${p.precioPromedio},${p.ultimoPrecio},${p.tir ?: ""},${p.paridad ?: ""}")
        }
        _uiState.update { it.copy(exportedCsvPreview = sb.toString()) }
        postMessage("CSV de cartera listo para copiar")
    }

    fun dismissCsvPreview() {
        _uiState.update { it.copy(exportedCsvPreview = null) }
    }

    fun refreshMarket(category: AssetCategory = _uiState.value.selectedCategory) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMarket = true, selectedCategory = category) }
            val (mep, curve, quotes) = coroutineScope {
                val mepDef = async { marketApiClient.fetchMep(_uiState.value.settings.defaultTcMep) }
                val caucDef = async { marketApiClient.fetchCaucionCurve() }
                val quotesDef = async { marketApiClient.fetchQuotes(category) }
                Triple(mepDef.await(), caucDef.await(), quotesDef.await())
            }
            val nowIso = Instant.now().toString()
            quotes.forEach { q ->
                database.portfolioDao().updateMarketPriceForTicker(q.ticker, q.price, nowIso)
            }
            _uiState.update { st ->
                recalcPortfolioMetrics(
                    st.copy(
                        isLoadingMarket = false,
                        mep = mep,
                        caucionCurve = curve,
                        quotes = quotes
                    )
                )
            }
        }
    }

    fun loadRankingAndRadar() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRanking = true) }
            val cedears = marketApiClient.fetchQuotes(AssetCategory.CEDEAR).take(10)
            val evaluated = coroutineScope {
                cedears.map { q ->
                    async {
                        val series = yahooFinanceClient.fetchDailySeries(q.ticker)
                        if (series != null) {
                            val tech = TechnicalEngine.analyzeSeries(q.ticker, series.currency, series.closes, series.lows, series.highs)
                            val supportArs = if (tech.lastClose > 0.0) q.price * (tech.soporte20d / tech.lastClose) else q.price
                            val nearSupport = q.price <= supportArs * 1.03 || tech.rsi14 <= 42.0
                            RankingOpportunityItem(
                                ticker = q.ticker,
                                priceArs = q.price,
                                monthlyReturnPct = tech.monthlyReturnPct,
                                rsi14 = tech.rsi14,
                                soporte20dArs = supportArs,
                                enZonaSoporte = nearSupport,
                                megatendencia = tech.megatendencia
                            )
                        } else {
                            RankingOpportunityItem(
                                ticker = q.ticker,
                                priceArs = q.price,
                                monthlyReturnPct = q.changePct ?: 0.0,
                                rsi14 = null,
                                soporte20dArs = null,
                                enZonaSoporte = false,
                                megatendencia = TechnicalEngine.getMegatrend(q.ticker)
                            )
                        }
                    }
                }.awaitAll()
            }.sortedByDescending { it.monthlyReturnPct }

            _uiState.update { it.copy(isLoadingRanking = false, rankingItems = evaluated) }
        }
    }

    fun addPriceAlert(ticker: String, tipoActivo: String, moneda: String, precioObjetivo: Double, nota: String = "") {
        val clean = ticker.trim().uppercase()
        if (clean.isEmpty() || precioObjetivo <= 0.0) {
            postMessage("Ingresá ticker y precio objetivo válido")
            return
        }
        viewModelScope.launch {
            database.alertsDao().insertAlert(
                PriceAlertEntity(
                    creadoEn = Instant.now().toString(),
                    ticker = clean,
                    tipoActivo = tipoActivo,
                    moneda = moneda,
                    precioObjetivo = precioObjetivo,
                    nota = nota.trim()
                )
            )
            postMessage("Alerta creada para $clean")
        }
    }

    fun deletePriceAlert(alertId: Long) {
        viewModelScope.launch {
            database.alertsDao().deleteAlert(alertId)
            postMessage("Alerta eliminada")
        }
    }

    // --- ORQUESTADOR PARALELO + COMITE 13 LEYENDAS + NOTICIAS 3D + PDF ---

    fun updateAnalysisTicker(ticker: String) {
        _uiState.update { it.copy(analysisTickerInput = ticker.uppercase()) }
    }

    fun selectCommitteeFilter(filter: CommitteeFilter) {
        _uiState.update { it.copy(committeeFilter = filter) }
    }

    fun stopAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
        committeeJob?.cancel()
        committeeJob = null
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                isRunningCommittee = false,
                analysisStageText = "Análisis detenido por el usuario"
            )
        }
    }

    fun runOrchestratedAnalysis(tickerOverride: String? = null) {
        val ticker = (tickerOverride ?: _uiState.value.analysisTickerInput).trim().uppercase()
        if (ticker.isEmpty()) {
            postMessage("Ingresá un ticker para analizar")
            return
        }
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisTickerInput = ticker,
                    isAnalyzing = true,
                    analysisStageText = "Iniciando análisis integral...",
                    analysisVerdict = null,
                    committeeReport = null,
                    orchestratedConclusion = null
                )
            }
            try {
                val st = _uiState.value
                val totalArs = computeTotalPortfolioArs(st)
                val posWeight = st.positions.firstOrNull { it.ticker.equals(ticker, true) }?.let { pos ->
                    if (totalArs > 0.0) {
                        val safeMep = if (st.mep.precio > 0.0) st.mep.precio else 1200.0
                        val raw = pos.cantidad * pos.ultimoPrecio * if (pos.tipoActivo in listOf("BONO", "LETRA", "ON") && pos.ultimoPrecio > 5.0) 0.01 else 1.0
                        val inArs = if (pos.moneda == "USD") raw * safeMep else raw
                        (inArs / totalArs) * 100.0
                    } else null
                }

                val result = AnalysisOrchestrator.runFullAnalysis(
                    ticker = ticker,
                    portfolioWeightPct = posWeight,
                    committeeFilter = st.committeeFilter,
                    criteria = st.settings.criteria,
                    depth = st.settings.analysisDepth,
                    yahooFinanceClient = yahooFinanceClient,
                    newsApiClient = newsApiClient,
                    cloudAiClient = cloudAiClient,
                    groqKey = securePrefs.getGroqApiKey(),
                    groqModel = st.settings.groqModel,
                    openRouterKey = securePrefs.getOpenRouterApiKey(),
                    nemotronModel = st.settings.openRouterNemotronModel,
                    denyDataCollection = st.settings.openRouterDenyDataCollection,
                    localOnlyMode = st.settings.localOnlyMode,
                    onStage = { stage ->
                        _uiState.update { it.copy(analysisStageText = stage) }
                    }
                )

                if (result == null) {
                    _uiState.update { it.copy(isAnalyzing = false, analysisStageText = "") }
                    postMessage("No se encontró serie histórica para $ticker")
                    return@launch
                }

                if (result.recentNews.isNotEmpty()) {
                    database.newsDao().insertNewsBatch(result.recentNews)
                }

                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisStageText = "Análisis integral completado",
                        chartSeries = result.series,
                        technicalSnapshot = result.technical,
                        analysisVerdict = result.verdict,
                        committeeReport = result.committee,
                        orchestratedConclusion = result.conclusion
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isAnalyzing = false, analysisStageText = "Análisis detenido") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isAnalyzing = false, analysisStageText = "") }
                postMessage(e.message ?: "Error durante el análisis")
            }
        }
    }

    fun runCommittee13Legends() {
        val tech = _uiState.value.technicalSnapshot
        if (tech == null) {
            postMessage("Primero analizá un activo para consultar al Comité")
            return
        }
        committeeJob?.cancel()
        committeeJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningCommittee = true, analysisStageText = "Consultando Comité (${it.committeeFilter.label})...") }
            try {
                val st = _uiState.value
                val report = CommitteeEngine.runCommittee(
                    technical = tech,
                    filter = st.committeeFilter,
                    cloudAiClient = cloudAiClient,
                    groqKey = securePrefs.getGroqApiKey(),
                    groqModel = st.settings.groqModel,
                    openRouterKey = securePrefs.getOpenRouterApiKey(),
                    nemotronModel = st.settings.openRouterNemotronModel,
                    denyDataCollection = st.settings.openRouterDenyDataCollection,
                    localOnlyMode = st.settings.localOnlyMode
                )
                val verdict = st.analysisVerdict
                val conclusion = if (verdict != null) {
                    AnalysisOrchestrator.synthesizeFinalConclusion(
                        technical = tech,
                        verdict = verdict,
                        committee = report,
                        headlines = st.recentNews.map { it.titulo },
                        cloudAiClient = cloudAiClient,
                        groqKey = securePrefs.getGroqApiKey(),
                        groqModel = st.settings.groqModel,
                        openRouterKey = securePrefs.getOpenRouterApiKey(),
                        nemotronModel = st.settings.openRouterNemotronModel,
                        denyDataCollection = st.settings.openRouterDenyDataCollection,
                        localOnlyMode = st.settings.localOnlyMode
                    )
                } else null
                _uiState.update {
                    it.copy(
                        isRunningCommittee = false,
                        analysisStageText = "Comité actualizado",
                        committeeReport = report,
                        orchestratedConclusion = conclusion ?: it.orchestratedConclusion
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isRunningCommittee = false, analysisStageText = "Comité detenido") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isRunningCommittee = false) }
                postMessage(e.message ?: "Error al consultar el Comité")
            }
        }
    }

    fun refreshNews(ticker: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingNews = true) }
            val items = newsApiClient.fetchRecentNews(ticker, 3L)
            val cutoff = Instant.now().minus(3L, ChronoUnit.DAYS).toString()
            database.newsDao().deleteOlderThan(cutoff)
            if (items.isNotEmpty()) {
                database.newsDao().insertNewsBatch(items)
            }
            _uiState.update { it.copy(isRefreshingNews = false) }
        }
    }

    suspend fun generateAnalysisPdfFile(context: Context): File? = withContext(Dispatchers.IO) {
        val st = _uiState.value
        val tech = st.technicalSnapshot ?: return@withContext null
        PdfReportGenerator.generateAnalysisPdf(
            context = context,
            technical = tech,
            verdict = st.analysisVerdict,
            committee = st.committeeReport
        )
    }

    // --- AUDITORIA PASO 2 (PARALELO EN LOTES + 3 TABLAS + 3 FASES) Y PASO 3 ---

    fun stopAudit() {
        auditJob?.cancel()
        auditJob = null
        _uiState.update { it.copy(isAuditing = false, auditProgressText = "Auditoría detenida") }
    }

    fun runPortfolioAudit() {
        auditJob?.cancel()
        auditJob = viewModelScope.launch {
            val st = _uiState.value
            val positions = st.positions
            if (positions.isEmpty()) {
                postMessage("Agregá al menos una posición en Carteras para auditar")
                return@launch
            }
            _uiState.update {
                it.copy(
                    isAuditing = true,
                    auditDecisions = emptyList(),
                    auditProgressText = "Evaluando ${positions.size} activos en paralelo..."
                )
            }
            try {
                val totalArs = computeTotalPortfolioArs(st).coerceAtLeast(1.0)
                val safeMep = if (st.mep.precio > 0.0) st.mep.precio else 1200.0
                val accumulated = mutableListOf<AuditPositionDecision>()

                positions.chunked(4).forEachIndexed { batchIdx, batch ->
                    val batchResults = coroutineScope {
                        batch.map { pos ->
                            async(Dispatchers.Default) {
                                val isRf = pos.tipoActivo in listOf("BONO", "LETRA", "ON")
                                val factor = if (isRf && pos.ultimoPrecio > 5.0) 0.01 else 1.0
                                val rawVal = pos.cantidad * pos.ultimoPrecio * factor
                                val inArs = if (pos.moneda == "USD") rawVal * safeMep else rawVal
                                val weightPct = (inArs / totalArs) * 100.0
                                PortfolioAuditEngine.evaluatePosition(
                                    position = pos,
                                    weightPct = weightPct,
                                    dumraufEnabled = st.settings.criteria.dumraufIamc,
                                    inflacionMensualCer = st.settings.inflacionMensualCer
                                )
                            }
                        }.awaitAll()
                    }
                    accumulated.addAll(batchResults)
                    _uiState.update {
                        it.copy(
                            auditDecisions = accumulated.toList(),
                            auditProgressText = "Lote ${batchIdx + 1}: ${accumulated.size}/${positions.size} activos auditados"
                        )
                    }
                }

                val health = PortfolioAuditEngine.computeHealth(
                    positions, st.balances, st.cauciones, st.mep.precio, st.settings.criteria.dumraufIamc
                )
                database.portfolioDao().insertReview(
                    PortfolioReviewEntity(
                        portfolioId = activePortfolioIdFlow.value,
                        creadoEn = Instant.now().toString(),
                        patrimonioArs = totalArs,
                        resumen = "Salubridad ${health.scoreTotal}/100 · ${health.diagnostico}",
                        decisionesJson = accumulated.joinToString("; ") { "${it.ticker}:${it.accion}" },
                        ejecutada = 0
                    )
                )
                _uiState.update {
                    it.copy(
                        isAuditing = false,
                        auditProgressText = "Auditoría completada (${accumulated.size} activos)",
                        healthReport = health
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isAuditing = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isAuditing = false) }
                postMessage(e.message ?: "Error en auditoría")
            }
        }
    }

    fun toggleDecisionSelected(ticker: String) {
        _uiState.update { st ->
            st.copy(
                auditDecisions = st.auditDecisions.map { d ->
                    if (d.ticker == ticker) d.copy(selectedForExecution = !d.selectedForExecution) else d
                }
            )
        }
    }

    fun toggleDecisionPercent(ticker: String) {
        _uiState.update { st ->
            st.copy(
                auditDecisions = st.auditDecisions.map { d ->
                    if (d.ticker == ticker) d.copy(porcentajeEjecucion = if (d.porcentajeEjecucion == 50) 100 else 50) else d
                }
            )
        }
    }

    fun executeThreePhasePlan(caucionarRemanente: Boolean) {
        viewModelScope.launch {
            val st = _uiState.value
            val selected = st.auditDecisions.filter { it.selectedForExecution }
            if (selected.isEmpty()) {
                postMessage("Seleccioná al menos una decisión para ejecutar")
                return@launch
            }
            val dao = database.portfolioDao()
            val pid = activePortfolioIdFlow.value
            val nowIso = Instant.now().toString()
            val fee = st.settings.simFeePct
            var ventasCount = 0
            var comprasCount = 0
            var caucionOk = false

            selected.filter { it.accion == "ROTAR" }.forEach { d ->
                val pos = dao.getPosition(pid, d.ticker) ?: return@forEach
                val qty = pos.cantidad * (d.porcentajeEjecucion / 100.0)
                if (qty > 0.0 && pos.ultimoPrecio > 0.0) {
                    runCatching {
                        dao.executeTradeAtomic(
                            portfolioId = pid,
                            ticker = pos.ticker,
                            tipoActivo = pos.tipoActivo,
                            lado = "VENTA",
                            cantidad = qty,
                            precioUnitario = pos.ultimoPrecio,
                            moneda = pos.moneda,
                            feePct = fee,
                            tir = pos.tir,
                            paridad = pos.paridad,
                            nowIso = nowIso
                        )
                        ventasCount++
                    }
                }
            }

            selected.filter { it.accion == "REFORZAR" }.forEach { d ->
                val pos = dao.getPosition(pid, d.ticker) ?: return@forEach
                val avail = dao.getBalance(pid, pos.moneda)?.disponible ?: 0.0
                val budget = avail * 0.25
                if (budget > 0.0 && pos.ultimoPrecio > 0.0) {
                    val qty = kotlin.math.floor(budget / (pos.ultimoPrecio * (1.0 + fee / 100.0)))
                    if (qty >= 1.0) {
                        runCatching {
                            dao.executeTradeAtomic(
                                portfolioId = pid,
                                ticker = pos.ticker,
                                tipoActivo = pos.tipoActivo,
                                lado = "COMPRA",
                                cantidad = qty,
                                precioUnitario = pos.ultimoPrecio,
                                moneda = pos.moneda,
                                feePct = fee,
                                tir = pos.tir,
                                paridad = pos.paridad,
                                nowIso = nowIso
                            )
                            comprasCount++
                        }
                    }
                }
            }

            if (caucionarRemanente) {
                val liveTna = st.caucionCurve.effectiveTna1Dia()
                val remainingArs = dao.getBalance(pid, "ARS")?.disponible ?: 0.0
                if (liveTna > 0.0 && remainingArs >= 1000.0) {
                    val (days, _) = CaucionCalculator.nextBusinessDaySpan(LocalDate.now())
                    val est = CaucionCalculator.estimate(remainingArs, liveTna, days)
                    runCatching {
                        dao.createCaucionAtomic(
                            portfolioId = pid,
                            moneda = "ARS",
                            capital = remainingArs,
                            tna = liveTna,
                            plazoDias = days,
                            fechaInicio = LocalDate.now().toString(),
                            fechaVencimiento = est.fechaVencimiento.toString(),
                            montoFinal = est.montoFinal,
                            nowIso = nowIso
                        )
                        caucionOk = true
                    }
                }
            }

            val summary = buildString {
                append("Plan ejecutado: $ventasCount venta(s), $comprasCount compra(s)")
                if (caucionOk) append(", remanente caucionado")
                else if (caucionarRemanente) append(" (caución omitida: sin TNA en vivo última hora o saldo < $1.000)")
            }
            postMessage(summary)
        }
    }

    // --- AJUSTES, CRITERIOS, CONEXIONES Y BACKUP ---

    fun setAnalysisDepth(depth: AnalysisDepth) {
        securePrefs.saveAnalysisDepth(depth)
        _uiState.update { it.copy(settings = securePrefs.getSnapshot()) }
    }

    fun updateCriteria(criteria: EvaluationCriteriaConfig) {
        securePrefs.saveCriteria(criteria)
        _uiState.update { st ->
            recalcPortfolioMetrics(st.copy(settings = securePrefs.getSnapshot()))
        }
    }

    fun saveMarketParams(cerPct: Double, feePct: Double) {
        securePrefs.saveMarketParams(cerPct, feePct)
        _uiState.update { it.copy(settings = securePrefs.getSnapshot()) }
        postMessage("Parámetros de mercado guardados")
    }

    fun savePrivacySettings(pctOnly: Boolean, denyCollection: Boolean, localOnly: Boolean) {
        securePrefs.savePrivacySettings(pctOnly, denyCollection, localOnly)
        _uiState.update { it.copy(settings = securePrefs.getSnapshot()) }
        postMessage("Preferencias de privacidad guardadas")
    }

    fun saveApiKeysAndModels(
        groqKey: String,
        openRouterKey: String,
        geminiKey: String,
        groqModel: String,
        nemotronModel: String,
        localModelPath: String,
        pcSyncUrl: String
    ) {
        securePrefs.saveApiKeys(
            groqKey = groqKey.takeIf { it.isNotBlank() },
            openRouterKey = openRouterKey.takeIf { it.isNotBlank() },
            geminiKey = geminiKey.takeIf { it.isNotBlank() }
        )
        securePrefs.saveModelsAndSync(groqModel, nemotronModel, localModelPath, pcSyncUrl)
        _uiState.update { it.copy(settings = securePrefs.getSnapshot()) }
        postMessage("Configuración avanzada guardada de forma segura")
    }

    fun runConnectionTests() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnections = true) }
            val snap = securePrefs.getSnapshot()
            val results = coroutineScope {
                listOf(
                    async { connectionTester.testData912() },
                    async { connectionTester.testDolarApi() },
                    async { connectionTester.testGroq(securePrefs.getGroqApiKey(), snap.groqModel) },
                    async {
                        connectionTester.testOpenRouter(
                            securePrefs.getOpenRouterApiKey(),
                            snap.openRouterNemotronModel,
                            snap.openRouterDenyDataCollection
                        )
                    }
                ).awaitAll()
            }
            _uiState.update { it.copy(isTestingConnections = false, connectionChecks = results) }
        }
    }

    fun pingPcSync() {
        viewModelScope.launch {
            val url = securePrefs.getSnapshot().pcSyncUrl
            val (_, msg) = pcSyncClient.pingPcServer(url)
            _uiState.update { it.copy(pcSyncStatus = msg) }
        }
    }

    fun generateBackupJson() {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) { BackupManager.exportJson(database) }
            _uiState.update { it.copy(backupJsonExport = raw) }
            postMessage("Respaldo JSON generado (sin claves API)")
        }
    }

    fun restoreBackupJson(rawJson: String) {
        if (rawJson.isBlank()) {
            postMessage("Pegá el contenido JSON del respaldo")
            return
        }
        viewModelScope.launch {
            try {
                val count = withContext(Dispatchers.IO) { BackupManager.importJson(database, rawJson) }
                postMessage("Respaldo restaurado ($count registros)")
            } catch (e: Exception) {
                postMessage("JSON inválido: ${e.message?.take(60)}")
            }
        }
    }

    private fun computeTotalPortfolioArs(st: MainUiState): Double {
        val safeMep = if (st.mep.precio > 0.0) st.mep.precio else 1200.0
        val arsCash = st.balances.firstOrNull { it.moneda == "ARS" }?.disponible ?: 0.0
        val usdCash = st.balances.firstOrNull { it.moneda == "USD" }?.disponible ?: 0.0
        val activeCauc = st.cauciones.filter { it.estado == "ACTIVA" && it.moneda == "ARS" }.sumOf { it.montoFinal }
        val posArs = st.positions.sumOf { pos ->
            val isRf = pos.tipoActivo in listOf("BONO", "LETRA", "ON")
            val factor = if (isRf && pos.ultimoPrecio > 5.0) 0.01 else 1.0
            val raw = pos.cantidad * pos.ultimoPrecio * factor
            if (pos.moneda == "USD") raw * safeMep else raw
        }
        return arsCash + activeCauc + posArs + (usdCash * safeMep)
    }
}

class MainViewModelFactory(
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val yahooFinanceClient: YahooFinanceClient,
    private val newsApiClient: NewsApiClient,
    private val cloudAiClient: CloudAiClient,
    private val pcSyncClient: PcSyncClient,
    private val connectionTester: ConnectionTester
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(
            database = database,
            securePrefs = securePrefs,
            marketApiClient = marketApiClient,
            yahooFinanceClient = yahooFinanceClient,
            newsApiClient = newsApiClient,
            cloudAiClient = cloudAiClient,
            pcSyncClient = pcSyncClient,
            connectionTester = connectionTester
        ) as T
    }
}
