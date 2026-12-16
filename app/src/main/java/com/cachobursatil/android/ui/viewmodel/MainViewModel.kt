package com.cachobursatil.android.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cachobursatil.android.data.local.BalanceEntity
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.CustomAssetEntity
import com.cachobursatil.android.data.local.NewsItemEntity
import com.cachobursatil.android.data.local.OperationEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PortfolioReviewEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.local.PriceAlertEntity
import com.cachobursatil.android.data.remote.CaucionCurve
import com.cachobursatil.android.data.remote.ChartRange
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.ConnectionCheckResult
import com.cachobursatil.android.data.remote.ConnectionTester
import com.cachobursatil.android.data.remote.LocalLlmManager
import com.cachobursatil.android.data.remote.LocalModelDownloadState
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.MarketCategory
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.data.remote.MepQuote
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.PcSyncClient
import com.cachobursatil.android.data.remote.ProviderTestResult
import com.cachobursatil.android.data.remote.FixedIncomeOpportunity
import com.cachobursatil.android.data.remote.RadarOpportunity
import com.cachobursatil.android.data.remote.YahooFinanceClient
import com.cachobursatil.android.data.security.AiProviderOption
import com.cachobursatil.android.data.security.SecurePrefsStore
import com.cachobursatil.android.data.security.SettingsSnapshot
import com.cachobursatil.android.domain.engine.AnalysisOrchestrator
import com.cachobursatil.android.domain.engine.AnalysisStageProgress
import com.cachobursatil.android.domain.engine.AuditRecommendation
import com.cachobursatil.android.domain.engine.BackupManager
import com.cachobursatil.android.domain.engine.BackupPreview
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.domain.engine.CsvExporter
import com.cachobursatil.android.domain.engine.FullAnalysisResult
import com.cachobursatil.android.domain.engine.FixedIncomeCatalog
import com.cachobursatil.android.domain.engine.FixedIncomeEvaluator
import com.cachobursatil.android.domain.engine.FixedIncomeSignal
import com.cachobursatil.android.domain.engine.LegendsKnowledgeBase
import com.cachobursatil.android.domain.engine.MacroContextEngine
import com.cachobursatil.android.domain.engine.MacroSnapshot
import com.cachobursatil.android.domain.engine.PdfReportGenerator
import com.cachobursatil.android.domain.engine.PortfolioAuditEngine
import com.cachobursatil.android.domain.engine.PortfolioHealthReport
import com.cachobursatil.android.domain.engine.PortfolioValuationEngine
import com.cachobursatil.android.domain.engine.PortfolioValuationSummary
import com.cachobursatil.android.domain.engine.TechnicalEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant

enum class BottomTab(val label: String) {
    MERCADO("Mercado"),
    CARTERAS("Carteras"),
    AUDITORIA("Auditoría"),
    ANALISIS("Análisis"),
    AJUSTES("Ajustes")
}

data class TradePrefill(
    val ticker: String,
    val assetType: String = "CEDEAR",
    val currency: String = "ARS",
    val side: String = "COMPRA",
    val suggestedPrice: Double = 0.0,
    val escalaVn: Int = 1,
    val suggestedQty: Double = 0.0
)

data class MainUiState(
    val activeTab: BottomTab = BottomTab.MERCADO,
    val tabHistory: List<BottomTab> = emptyList(),
    // Portfolios & active data
    val portfolios: List<PortfolioEntity> = emptyList(),
    val selectedPortfolioId: Long = 1L,
    val balances: List<BalanceEntity> = emptyList(),
    val positions: List<PositionEntity> = emptyList(),
    val cauciones: List<CaucionEntity> = emptyList(),
    val operations: List<OperationEntity> = emptyList(),
    val reviews: List<PortfolioReviewEntity> = emptyList(),
    val valuation: PortfolioValuationSummary = PortfolioValuationSummary(
        cashArs = 0.0, cashUsd = 0.0, caucionesArs = 0.0, caucionesUsd = 0.0,
        totalArs = 0.0, totalArsOnly = 0.0, totalUsdOnly = 0.0, totalUsdEquivalent = null,
        mepLive = 0.0, hasLiveMep = false, totalPnlArs = 0.0, totalPnlPct = 0.0, positions = emptyList()
    ),
    val tradePrefill: TradePrefill? = null,
    val tradeQuoteLookup: MarketQuote? = null,
    val isLookingUpTradeQuote: Boolean = false,
    // Quick decision directly inside Carteras
    val quickDecisionLoading: Boolean = false,
    val quickDecisionResult: FullAnalysisResult? = null,
    // Market
    val selectedCategory: MarketCategory = MarketCategory.CEDEARS,
    val marketSearch: String = "",
    val quotesByCategory: Map<MarketCategory, List<MarketQuote>> = emptyMap(),
    val isLoadingMarket: Boolean = false,
    val marketError: String? = null,
    val mepQuote: MepQuote = MepQuote(),
    val caucionCurve: CaucionCurve = CaucionCurve(),
    val isBymaOpen: Boolean = false,
    val radarOpportunities: List<RadarOpportunity> = emptyList(),
    val fixedIncomeOpportunities: List<FixedIncomeOpportunity> = emptyList(),
    val macroSnapshot: MacroSnapshot = MacroSnapshot(),
    val isLoadingRadar: Boolean = false,
    val alerts: List<PriceAlertEntity> = emptyList(),
    val customAssets: List<CustomAssetEntity> = emptyList(),
    // Audit
    val auditReport: PortfolioHealthReport? = null,
    val isExecutingAuditAction: Boolean = false,
    // Analysis
    val analysisTicker: String = "",
    val analysisRange: ChartRange = ChartRange.A1,
    val isAnalyzing: Boolean = false,
    val analysisProgress: AnalysisStageProgress? = null,
    val analysisResult: FullAnalysisResult? = null,
    val analysisError: String? = null,
    val globalFivePremises: List<String> = emptyList(),
    // Settings & AI
    val settings: SettingsSnapshot = SettingsSnapshot(),
    val localDownloadState: LocalModelDownloadState = LocalModelDownloadState.Idle,
    val isTestingProvider: Boolean = false,
    val providerTestResult: ProviderTestResult? = null,
    val discoveredFreeModels: Map<AiProviderOption, List<String>> = emptyMap(),
    val connectionChecks: List<ConnectionCheckResult> = emptyList(),
    val isTestingConnections: Boolean = false,
    val pcSyncStatus: String = "",
    val pendingRestorePreview: BackupPreview? = null,
    // Global feedback
    val snackbarMessage: String? = null
) {
    val activePortfolio: PortfolioEntity?
        get() = portfolios.firstOrNull { it.id == selectedPortfolioId } ?: portfolios.firstOrNull()

    val currentCategoryQuotes: List<MarketQuote>
        get() {
            val base = quotesByCategory[selectedCategory].orEmpty()
            val q = marketSearch.trim().uppercase()
            return if (q.isBlank()) base else base.filter { it.ticker.contains(q) }
        }

    val allKnownQuotes: List<MarketQuote>
        get() = quotesByCategory.values.flatten()
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val appContext: Context,
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val yahooFinanceClient: YahooFinanceClient,
    private val newsApiClient: NewsApiClient,
    private val localLlmManager: LocalLlmManager,
    private val cloudAiClient: CloudAiClient,
    private val analysisOrchestrator: AnalysisOrchestrator,
    private val legendsKnowledgeBase: LegendsKnowledgeBase,
    private val macroContextEngine: MacroContextEngine,
    private val pcSyncClient: PcSyncClient,
    private val connectionTester: ConnectionTester,
    private val backupManager: BackupManager
) : ViewModel() {

    private val pDao = database.portfolioDao()
    private val mDao = database.marketExtrasDao()

    private val _selectedPortfolioId = MutableStateFlow(1L)
    private val _uiState = MutableStateFlow(
        MainUiState(
            settings = securePrefs.getSnapshot(),
            isBymaOpen = marketApiClient.isBymaMarketOpenNow(),
            globalFivePremises = legendsKnowledgeBase.globalFivePremises(),
            macroSnapshot = macroContextEngine.getCachedOrDefault(securePrefs.getSnapshot().cerMonthlyPct)
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null
    private var quickDecisionJob: Job? = null
    private var tradeLookupJob: Job? = null
    private var localDownloadObserveJob: Job? = null

    init {
        initializeDatabaseAndObservers()
        observeLocalModelDownload()
        refreshMarket(MarketCategory.CEDEARS)
    }

    private fun initializeDatabaseAndObservers() {
        viewModelScope.launch(Dispatchers.IO) {
            database.ensureDefaultPortfolios()
            val settled = runCatching {
                pDao.settleExpiredCaucionesAtomic(
                    todayArIso = CaucionCalculator.todayAr().toString(),
                    nowIso = Instant.now().toString()
                )
            }.getOrDefault(0)
            if (settled > 0) {
                postSnackbar("Se acreditaron $settled cauciones vencidas en tu saldo disponible.")
            }
        }

        viewModelScope.launch {
            pDao.observePortfolios().collectLatest { list ->
                _uiState.update { st ->
                    val validId = if (list.any { it.id == st.selectedPortfolioId }) {
                        st.selectedPortfolioId
                    } else {
                        list.firstOrNull()?.id ?: 1L
                    }
                    if (_selectedPortfolioId.value != validId) {
                        _selectedPortfolioId.value = validId
                    }
                    st.copy(portfolios = list, selectedPortfolioId = validId)
                }
                recomputeValuationAndAudit()
            }
        }

        viewModelScope.launch {
            _selectedPortfolioId.flatMapLatest { pid ->
                if (pid <= 0L) flowOf(PortfolioBundle())
                else combine(
                    pDao.observeBalances(pid),
                    pDao.observePositions(pid),
                    pDao.observeCauciones(pid),
                    pDao.observeOperations(pid),
                    pDao.observeReviews(pid)
                ) { bal, pos, cau, ops, rev ->
                    PortfolioBundle(bal, pos, cau, ops, rev)
                }
            }.collectLatest { bundle ->
                _uiState.update { st ->
                    st.copy(
                        balances = bundle.balances,
                        positions = bundle.positions,
                        cauciones = bundle.cauciones,
                        operations = bundle.operations,
                        reviews = bundle.reviews
                    )
                }
                recomputeValuationAndAudit()
            }
        }

        viewModelScope.launch {
            combine(mDao.observeAlerts(), mDao.observeCustomAssets()) { alerts, custom ->
                alerts to custom
            }.collectLatest { (alerts, custom) ->
                _uiState.update { it.copy(alerts = alerts, customAssets = custom) }
            }
        }
    }

    private fun observeLocalModelDownload() {
        localDownloadObserveJob?.cancel()
        val snap = securePrefs.getSnapshot()
        localDownloadObserveJob = viewModelScope.launch {
            localLlmManager.observeDownloadState(snap.selectedLocalModelId, snap.customLocalModelPath)
                .collectLatest { state ->
                    _uiState.update { it.copy(localDownloadState = state) }
                }
        }
    }

    private fun recomputeValuationAndAudit() {
        val st = _uiState.value
        val mep = st.mepQuote.precio
        val valuation = PortfolioValuationEngine.compute(
            balances = st.balances,
            positions = st.positions,
            cauciones = st.cauciones,
            mepPrice = mep
        )
        val horizonCode = st.activePortfolio?.objetivo ?: "LARGO_PLAZO"
        val audit = PortfolioAuditEngine.evaluatePortfolio(
            horizonCode = horizonCode,
            balances = st.balances,
            positions = st.positions,
            cauciones = st.cauciones,
            mepPrice = mep,
            inflationMonthlyPct = st.macroSnapshot.inflationMonthlyPct,
            hasLiveCaucionRate = st.caucionCurve.isFreshWithinLastHour()
        )
        _uiState.update { it.copy(valuation = valuation, auditReport = audit) }
    }

    // ─── NAVIGATION ───

    fun selectTab(tab: BottomTab) {
        _uiState.update { st ->
            if (st.activeTab == tab) st
            else st.copy(
                activeTab = tab,
                tabHistory = (st.tabHistory + st.activeTab).takeLast(5)
            )
        }
    }

    fun navigateBackTab(): Boolean {
        val st = _uiState.value
        val prev = st.tabHistory.lastOrNull() ?: return false
        _uiState.update {
            it.copy(
                activeTab = prev,
                tabHistory = it.tabHistory.dropLast(1)
            )
        }
        return true
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun postSnackbar(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // ─── MARKET ───

    fun selectCategory(category: MarketCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        if (_uiState.value.quotesByCategory[category].isNullOrEmpty()) {
            refreshMarket(category)
        }
    }

    fun updateMarketSearch(query: String) {
        _uiState.update { it.copy(marketSearch = query) }
    }

    fun refreshMarket(category: MarketCategory = _uiState.value.selectedCategory) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMarket = true,
                    marketError = null,
                    isBymaOpen = marketApiClient.isBymaMarketOpenNow()
                )
            }
            try {
                val (quotes, mep, caucion) = coroutineScope {
                    val qDef = async { marketApiClient.fetchQuotes(category) }
                    val mDef = async { runCatching { marketApiClient.fetchMep() }.getOrDefault(_uiState.value.mepQuote) }
                    val cDef = async { runCatching { marketApiClient.fetchCaucionCurve() }.getOrDefault(CaucionCurve()) }
                    Triple(qDef.await(), mDef.await(), cDef.await())
                }
                _uiState.update { st ->
                    val updatedMap = st.quotesByCategory.toMutableMap()
                    updatedMap[category] = quotes
                    st.copy(
                        quotesByCategory = updatedMap,
                        mepQuote = mep,
                        caucionCurve = caucion,
                        isLoadingMarket = false,
                        isBymaOpen = marketApiClient.isBymaMarketOpenNow()
                    )
                }
                // Sync live market prices into portfolio positions matching exact (ticker, moneda)
                withContext(Dispatchers.IO) {
                    val now = Instant.now().toString()
                    quotes.forEach { q ->
                        if (q.price > 0.0) {
                            pDao.updateMarketPriceForTickerAndCurrency(
                                ticker = q.ticker,
                                moneda = q.currency,
                                ultimoPrecio = q.price,
                                actualizadoEn = now
                            )
                        }
                    }
                }
                recomputeValuationAndAudit()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingMarket = false,
                        marketError = "No pudimos actualizar las cotizaciones ahora. Revisá tu conexión e intentá de nuevo."
                    )
                }
            }
        }
    }

    fun refreshRadarOpportunities() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRadar = true) }

            val macro = withContext(Dispatchers.IO) {
                runCatching { macroContextEngine.refreshIfNeeded(_uiState.value.settings.cerMonthlyPct) }
                    .getOrElse { _uiState.value.macroSnapshot }
            }

            // 1. Buscar oportunidades en Renta Fija (Bonos, Letras, Duales, ONs) usando cotizaciones en vivo
            val fiResults = withContext(Dispatchers.IO) {
                val categories = listOf(MarketCategory.BONOS, MarketCategory.LETRAS, MarketCategory.ONS)
                val allFiQuotes = coroutineScope {
                    categories.map { cat ->
                        async {
                            cat to runCatching { marketApiClient.fetchQuotes(cat) }
                                .getOrDefault(_uiState.value.quotesByCategory[cat].orEmpty())
                        }
                    }.awaitAll()
                }
                val updatedMap = _uiState.value.quotesByCategory.toMutableMap()
                allFiQuotes.forEach { (cat, list) ->
                    if (list.isNotEmpty()) updatedMap[cat] = list
                }
                _uiState.update { it.copy(quotesByCategory = updatedMap) }

                val flatQuotes = allFiQuotes.flatMap { it.second }.filter { it.price > 0.0 }
                val seenTickers = mutableSetOf<String>()
                flatQuotes.mapNotNull { q ->
                    val spec = FixedIncomeCatalog.lookup(q.ticker) ?: return@mapNotNull null
                    if (!seenTickers.add(q.ticker)) return@mapNotNull null
                    val eval = FixedIncomeEvaluator.evaluate(
                        ticker = q.ticker,
                        assetType = q.assetType,
                        currency = q.currency,
                        tirPct = 0.0,
                        paridadPct = 0.0,
                        fechaVencimientoIso = spec.fechaVencimientoIso,
                        tipoAjusteExplicit = spec.tipoAjuste,
                        esquemaPago = spec.esquemaPago,
                        legislacion = spec.legislacion,
                        cuponAnual = spec.cuponAnual,
                        inflationMonthlyPct = macro.inflationMonthlyPct,
                        horizon = _uiState.value.activePortfolio?.objetivo ?: "MEDIANO_PLAZO",
                        precioCompra100Vn = q.price,
                        macroSourceLabel = macro.inflationSourceLabel
                    )
                    val score = when (eval.signal) {
                        FixedIncomeSignal.OPORTUNIDAD -> 100.0 + (eval.margenRealInflacionPct ?: 5.0)
                        FixedIncomeSignal.NEUTRO -> 50.0 + (eval.margenRealInflacionPct ?: 0.0)
                        FixedIncomeSignal.ALERTA -> 0.0
                    }
                    FixedIncomeOpportunity(
                        ticker = q.ticker,
                        assetType = q.assetType,
                        currency = q.currency,
                        price100Vn = eval.precioCompra100Vn.takeIf { it > 0.0 } ?: q.price,
                        tipoAjusteLabel = eval.tipoAjusteLabel,
                        tirLabel = eval.tirLabel,
                        vencimientoLabel = eval.vencimientoLabel,
                        veredictoCorto = eval.veredictoCorto,
                        cobro100k = eval.cobroEstimado100k,
                        isOpportunity = eval.signal == FixedIncomeSignal.OPORTUNIDAD,
                        sortScore = score
                    )
                }.sortedByDescending { it.sortScore }.take(10)
            }

            // 2. Radar de CEDEARs por sobreventa / cercanía a soporte (30 días)
            val candidates = _uiState.value.quotesByCategory[MarketCategory.CEDEARS]
                .orEmpty()
                .filter { it.volume > 0.0 && it.price > 0.0 }
                .sortedByDescending { it.volume }
                .take(8)

            val opps = withContext(Dispatchers.IO) {
                candidates.mapNotNull { q ->
                    val series = runCatching {
                        yahooFinanceClient.fetchHistory(q.ticker, ChartRange.M1)
                    }.getOrNull()
                    if (series != null && series.closes.size >= 15) {
                        val snap = TechnicalEngine.analyze(series)
                        val distPct = if (snap.soporte20d > 0.0) {
                            ((snap.lastClose - snap.soporte20d) / snap.soporte20d) * 100.0
                        } else 0.0
                        RadarOpportunity(
                            ticker = q.ticker,
                            assetType = q.assetType,
                            currency = q.currency,
                            price = q.price,
                            changePct = snap.changePeriodPct,
                            periodLabel = "30 días",
                            rsi14 = snap.rsi14,
                            distanceToSupportPct = distPct,
                            isInZone = snap.rsi14 <= 42.0 || distPct <= 3.5
                        )
                    } else {
                        null
                    }
                }.sortedBy { it.rsi14 }
            }

            _uiState.update {
                it.copy(
                    macroSnapshot = macro,
                    fixedIncomeOpportunities = fiResults,
                    radarOpportunities = opps,
                    isLoadingRadar = false
                )
            }
        }
    }

    fun createPriceAlert(
        ticker: String,
        assetType: String,
        currency: String,
        targetPrice: Double,
        condicion: String,
        nota: String = ""
    ) {
        val clean = ticker.trim().uppercase()
        if (clean.isBlank() || targetPrice <= 0.0) {
            postSnackbar("Ingresá una especie y un precio objetivo válido.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            mDao.insertAlert(
                PriceAlertEntity(
                    ticker = clean,
                    tipo = assetType,
                    moneda = currency,
                    precioObjetivo = targetPrice,
                    condicion = condicion,
                    nota = nota.trim(),
                    activa = true,
                    creadaEn = Instant.now().toString()
                )
            )
            postSnackbar("Alerta guardada para $clean.")
        }
    }

    fun deletePriceAlert(alertId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            mDao.deleteAlert(alertId)
            postSnackbar("Alerta eliminada.")
        }
    }

    fun addCustomAsset(ticker: String, nombre: String, tipo: String, moneda: String) {
        val clean = ticker.trim().uppercase()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            mDao.upsertCustomAsset(
                CustomAssetEntity(
                    ticker = clean,
                    nombre = nombre.trim().ifBlank { clean },
                    tipo = tipo.uppercase(),
                    moneda = moneda.uppercase(),
                    agregadoEn = Instant.now().toString()
                )
            )
            postSnackbar("$clean agregado a tu lista seguida.")
        }
    }

    // ─── PORTFOLIOS & OPERATIONS ───

    fun selectPortfolio(portfolioId: Long) {
        _selectedPortfolioId.value = portfolioId
        _uiState.update { it.copy(selectedPortfolioId = portfolioId, quickDecisionResult = null) }
    }

    fun selectHorizon(horizonCode: String) {
        val list = _uiState.value.portfolios
        val match = list.firstOrNull { it.objetivo.equals(horizonCode, ignoreCase = true) }
        if (match != null) {
            selectPortfolio(match.id)
        } else {
            val active = _uiState.value.activePortfolio ?: return
            viewModelScope.launch(Dispatchers.IO) {
                pDao.updatePortfolio(active.id, active.nombre, horizonCode)
                postSnackbar("Horizonte actualizado.")
            }
        }
    }

    fun createPortfolio(nombre: String, objetivo: String, initialArs: Double, initialUsd: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val newId = pDao.createPortfolioAtomic(
                nombre = nombre,
                objetivo = objetivo,
                initialArs = initialArs,
                initialUsd = initialUsd,
                nowIso = Instant.now().toString()
            )
            _selectedPortfolioId.value = newId
            _uiState.update { it.copy(selectedPortfolioId = newId) }
            postSnackbar("Cartera \"$nombre\" creada.")
        }
    }

    fun renamePortfolio(portfolioId: Long, nombre: String, objetivo: String) {
        viewModelScope.launch(Dispatchers.IO) {
            pDao.updatePortfolio(portfolioId, nombre.trim().ifBlank { "Mi Cartera" }, objetivo)
            postSnackbar("Cartera actualizada.")
        }
    }

    fun deletePortfolio(portfolioId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = pDao.deletePortfolioSafeAtomic(portfolioId)
            if (ok) postSnackbar("Cartera eliminada.")
            else postSnackbar("Necesitás mantener al menos una cartera activa.")
        }
    }

    fun adjustBalance(moneda: String, amount: Double, mode: String) {
        val pid = _uiState.value.selectedPortfolioId
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                pDao.adjustBalanceAtomic(
                    portfolioId = pid,
                    moneda = moneda,
                    newAmount = amount,
                    mode = mode,
                    nowIso = Instant.now().toString()
                )
            }.onSuccess {
                postSnackbar("Saldo en $moneda actualizado.")
            }.onFailure { err ->
                postSnackbar(err.message ?: "No se pudo actualizar el saldo.")
            }
        }
    }

    fun prefillTrade(prefill: TradePrefill, navigateToCarteras: Boolean = true) {
        _uiState.update {
            it.copy(
                tradePrefill = prefill,
                activeTab = if (navigateToCarteras) BottomTab.CARTERAS else it.activeTab
            )
        }
    }

    fun clearTradePrefill() {
        _uiState.update { it.copy(tradePrefill = null, tradeQuoteLookup = null, isLookingUpTradeQuote = false) }
    }

    fun lookupQuoteForTrade(ticker: String, currency: String, assetType: String) {
        val clean = ticker.trim().uppercase()
        val targetCur = currency.trim().uppercase().ifBlank { "ARS" }
        if (clean.length < 2) {
            _uiState.update { it.copy(tradeQuoteLookup = null, isLookingUpTradeQuote = false) }
            return
        }
        tradeLookupJob?.cancel()
        tradeLookupJob = viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpTradeQuote = true) }

            fun findInQuotes(quotes: List<MarketQuote>): MarketQuote? {
                val exact = quotes.firstOrNull {
                    it.ticker.equals(clean, true) && it.currency.equals(targetCur, true) && it.price > 0.0
                }
                if (exact != null) return exact
                if (targetCur == "USD") {
                    val dTicker = if (clean.endsWith("D")) clean else "${clean}D"
                    val dMatch = quotes.firstOrNull { it.ticker.equals(dTicker, true) && it.price > 0.0 }
                    if (dMatch != null) return dMatch
                } else if (targetCur == "ARS" && clean.endsWith("D") && clean.length > 3) {
                    val baseTicker = clean.dropLast(1)
                    val baseMatch = quotes.firstOrNull {
                        it.ticker.equals(baseTicker, true) && it.currency.equals("ARS", true) && it.price > 0.0
                    }
                    if (baseMatch != null) return baseMatch
                }
                val anyCur = quotes.firstOrNull { it.ticker.equals(clean, true) && it.price > 0.0 }
                if (anyCur != null) {
                    val mep = _uiState.value.mepQuote.precio
                    if (mep > 0.0 && anyCur.currency != targetCur) {
                        val factor = if (anyCur.currency == "ARS" && targetCur == "USD") 1.0 / mep else mep
                        return anyCur.copy(
                            price = anyCur.price * factor,
                            bid = if (anyCur.bid > 0.0) anyCur.bid * factor else 0.0,
                            ask = if (anyCur.ask > 0.0) anyCur.ask * factor else 0.0,
                            currency = targetCur
                        )
                    }
                    return anyCur
                }
                return null
            }

            var found = findInQuotes(_uiState.value.allKnownQuotes)
            if (found == null) {
                val categoryOrder = when (assetType.uppercase()) {
                    "ACCION" -> listOf(MarketCategory.ACCIONES, MarketCategory.CEDEARS)
                    "BONO" -> listOf(MarketCategory.BONOS, MarketCategory.LETRAS, MarketCategory.ONS)
                    "LETRA" -> listOf(MarketCategory.LETRAS, MarketCategory.BONOS)
                    "ON" -> listOf(MarketCategory.ONS, MarketCategory.BONOS)
                    else -> listOf(MarketCategory.CEDEARS, MarketCategory.ACCIONES, MarketCategory.BONOS, MarketCategory.ONS, MarketCategory.LETRAS)
                }
                for (cat in categoryOrder) {
                    if (_uiState.value.quotesByCategory[cat].isNullOrEmpty()) {
                        val fetched = runCatching { marketApiClient.fetchQuotes(cat) }.getOrDefault(emptyList())
                        if (fetched.isNotEmpty()) {
                            _uiState.update { st ->
                                val updated = st.quotesByCategory.toMutableMap()
                                updated[cat] = fetched
                                st.copy(quotesByCategory = updated)
                            }
                            found = findInQuotes(fetched)
                            if (found != null) break
                        }
                    }
                }
            }

            _uiState.update { it.copy(tradeQuoteLookup = found, isLookingUpTradeQuote = false) }
        }
    }

    fun executeTrade(
        ticker: String,
        tipo: String,
        lado: String,
        moneda: String,
        cantidad: Double,
        precioUnitario: Double,
        escalaVn: Int = 1,
        tir: Double = 0.0,
        paridad: Double = 0.0,
        fechaVencimiento: String = "",
        tipoAjuste: String = "",
        esquemaPago: String = "",
        legislacion: String = "",
        cuponAnual: Double = 0.0
    ) {
        val pid = _uiState.value.activePortfolio?.id ?: _uiState.value.selectedPortfolioId
        val fee = _uiState.value.settings.brokerFeePct
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                pDao.executeTradeAtomic(
                    portfolioId = pid,
                    ticker = ticker,
                    tipo = tipo,
                    lado = lado,
                    moneda = moneda,
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    escalaVn = escalaVn,
                    arancelPct = fee,
                    tir = tir,
                    paridad = paridad,
                    fechaVencimiento = fechaVencimiento,
                    tipoAjuste = tipoAjuste,
                    esquemaPago = esquemaPago,
                    legislacion = legislacion,
                    cuponAnual = cuponAnual,
                    nowIso = Instant.now().toString()
                )
            }.onSuccess {
                _uiState.update { it.copy(tradePrefill = null) }
                val verb = if (lado.equals("COMPRA", true)) "Compra" else "Venta"
                postSnackbar("$verb de ${ticker.uppercase()} registrada correctamente.")
            }.onFailure { err ->
                postSnackbar(err.message ?: "No se pudo registrar la operación.")
            }
        }
    }

    fun createCaucion(capital: Double, requestedDays: Int) {
        val st = _uiState.value
        val curve = st.caucionCurve
        if (!curve.isFreshWithinLastHour()) {
            postSnackbar("Sin tasa de caución en vivo (última hora). No se puede colocar con tasa estimada.")
            return
        }
        val tna = curve.effectiveTnaForDays(requestedDays)
        if (tna <= 0.0) {
            postSnackbar("No hay operaciones reales de caución para ese plazo en la última hora.")
            return
        }
        val est = CaucionCalculator.estimate(
            capital = capital,
            tnaPct = tna,
            requestedDays = requestedDays,
            inflationMonthlyPct = st.settings.cerMonthlyPct
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                pDao.createCaucionAtomic(
                    portfolioId = st.selectedPortfolioId,
                    moneda = "ARS",
                    capital = est.capital,
                    tna = est.tnaPct,
                    plazoDias = est.plazoDias,
                    interesEstimado = est.interesNeto,
                    arancelEstimado = est.arancelEstimado,
                    montoFinal = est.montoFinal,
                    fechaInicio = est.fechaInicioIso,
                    fechaVencimiento = est.fechaVencimientoIso,
                    nowIso = Instant.now().toString()
                )
            }.onSuccess {
                postSnackbar("Caución colocada al ${String.format("%.1f", est.tnaPct)}% TNA hasta ${est.fechaVencimientoDisplay}.")
            }.onFailure { err ->
                postSnackbar(err.message ?: "No se pudo registrar la caución.")
            }
        }
    }

    fun liquidateCaucion(caucionId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                pDao.liquidarCaucionAtomic(caucionId, Instant.now().toString())
            }.onSuccess {
                postSnackbar("Caución liquidada y acreditada en saldo disponible.")
            }.onFailure { err ->
                postSnackbar(err.message ?: "La caución ya fue liquidada.")
            }
        }
    }

    /** Integrated quick decision inside Carteras screen (sin cambiar de pestaña). */
    fun runQuickDecisionInPortfolio(ticker: String) {
        val clean = ticker.trim().uppercase()
        if (clean.isBlank()) return
        quickDecisionJob?.cancel()
        quickDecisionJob = viewModelScope.launch {
            _uiState.update { it.copy(quickDecisionLoading = true, quickDecisionResult = null) }
            val st = _uiState.value
            val pos = st.positions.firstOrNull { it.ticker.equals(clean, true) }
            val quote = st.allKnownQuotes.firstOrNull { it.ticker.equals(clean, true) }
            val totalArs = st.valuation.totalArs ?: st.valuation.totalArsOnly
            val weight = if (pos != null && totalArs > 0.0) {
                val pv = st.valuation.positions.firstOrNull { it.position.ticker == pos.ticker && it.position.moneda == pos.moneda }
                val v = pv?.marketValueArs ?: pv?.marketValueNative ?: 0.0
                (v / totalArs) * 100.0
            } else 0.0

            runCatching {
                analysisOrchestrator.runFullAnalysis(
                    ticker = clean,
                    range = ChartRange.M1,
                    knownQuote = quote,
                    position = pos,
                    horizonCode = st.activePortfolio?.objetivo ?: "LARGO_PLAZO",
                    portfolioWeightPct = weight,
                    inflationMonthlyPct = st.macroSnapshot.inflationMonthlyPct,
                    onProgress = {}
                )
            }.onSuccess { res ->
                _uiState.update { it.copy(quickDecisionLoading = false, quickDecisionResult = res) }
            }.onFailure {
                _uiState.update { it.copy(quickDecisionLoading = false) }
                postSnackbar("No pudimos evaluar $clean ahora.")
            }
        }
    }

    // ─── AUDIT ───

    fun executeAuditRecommendation(rec: AuditRecommendation, customPercent: Int = rec.suggestedPercent) {
        val st = _uiState.value
        val pos = st.positions.firstOrNull {
            it.ticker.equals(rec.ticker, true) && it.moneda.equals(rec.currency, true)
        }
        if (pos == null) {
            if (rec.ticker == "CAUCION") {
                selectTab(BottomTab.CARTERAS)
                postSnackbar("Revisá la tasa de caución en vivo en tu cartera.")
            } else {
                prefillTrade(
                    TradePrefill(
                        ticker = rec.ticker,
                        assetType = rec.assetType,
                        currency = rec.currency,
                        side = "COMPRA"
                    )
                )
            }
            return
        }
        val pct = customPercent.coerceIn(10, 100)
        val qtyToSell = if (pct == 100) pos.cantidad else kotlin.math.floor(pos.cantidad * (pct / 100.0)).coerceAtLeast(1.0).coerceAtMost(pos.cantidad)
        val price = if (pos.ultimoPrecio > 0.0) pos.ultimoPrecio else pos.precioPromedio
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isExecutingAuditAction = true) }
            runCatching {
                pDao.executeTradeAtomic(
                    portfolioId = st.selectedPortfolioId,
                    ticker = pos.ticker,
                    tipo = pos.tipo,
                    lado = "VENTA",
                    moneda = pos.moneda,
                    cantidad = qtyToSell,
                    precioUnitario = price,
                    escalaVn = pos.escalaVn,
                    arancelPct = st.settings.brokerFeePct,
                    tir = pos.tir,
                    paridad = pos.paridad,
                    fechaVencimiento = pos.fechaVencimiento,
                    tipoAjuste = pos.tipoAjuste,
                    esquemaPago = pos.esquemaPago,
                    legislacion = pos.legislacion,
                    cuponAnual = pos.cuponAnual,
                    nowIso = Instant.now().toString()
                )
                pDao.insertReview(
                    PortfolioReviewEntity(
                        portfolioId = st.activePortfolio?.id ?: st.selectedPortfolioId,
                        fecha = Instant.now().toString(),
                        puntajeSalud = st.auditReport?.score ?: 0,
                        resumenTexto = "Ajuste aplicado: venta de ${pos.ticker} ($pct%)",
                        decisionesJson = "[]",
                        ejecutada = true
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(isExecutingAuditAction = false) }
                postSnackbar("Ajuste aplicado sobre ${pos.ticker}.")
            }.onFailure { err ->
                _uiState.update { it.copy(isExecutingAuditAction = false) }
                postSnackbar(err.message ?: "No se pudo aplicar el ajuste.")
            }
        }
    }

    // ─── ANALYSIS ───

    fun openAnalysisFor(ticker: String, range: ChartRange = _uiState.value.analysisRange) {
        val clean = ticker.trim().uppercase()
        _uiState.update {
            it.copy(
                activeTab = BottomTab.ANALISIS,
                tabHistory = (it.tabHistory + it.activeTab).takeLast(5),
                analysisTicker = clean,
                analysisRange = range
            )
        }
        if (clean.isNotBlank()) {
            runAnalysis(clean, range)
        }
    }

    fun changeAnalysisRange(range: ChartRange) {
        val ticker = _uiState.value.analysisTicker
        _uiState.update { it.copy(analysisRange = range) }
        if (ticker.isNotBlank()) {
            runAnalysis(ticker, range)
        }
    }

    fun runAnalysis(ticker: String, range: ChartRange = _uiState.value.analysisRange) {
        val clean = ticker.trim().uppercase()
        if (clean.isBlank()) {
            postSnackbar("Ingresá una especie para analizar (ej. AAPL, GGAL, AL30).")
            return
        }
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisTicker = clean,
                    analysisRange = range,
                    isAnalyzing = true,
                    analysisResult = null,
                    analysisError = null,
                    analysisProgress = AnalysisStageProgress(1, 0.2f, "1. Buscando precios, inflación prevista y noticias...")
                )
            }
            val st = _uiState.value
            val pos = st.positions.firstOrNull { it.ticker.equals(clean, true) }
            val quote = st.allKnownQuotes.firstOrNull { it.ticker.equals(clean, true) }
            val totalArs = st.valuation.totalArs ?: st.valuation.totalArsOnly
            val weight = if (pos != null && totalArs > 0.0) {
                val pv = st.valuation.positions.firstOrNull { it.position.ticker == pos.ticker && it.position.moneda == pos.moneda }
                val v = pv?.marketValueArs ?: pv?.marketValueNative ?: 0.0
                (v / totalArs) * 100.0
            } else 0.0

            runCatching {
                analysisOrchestrator.runFullAnalysis(
                    ticker = clean,
                    range = range,
                    knownQuote = quote,
                    position = pos,
                    horizonCode = st.activePortfolio?.objetivo ?: "LARGO_PLAZO",
                    portfolioWeightPct = weight,
                    inflationMonthlyPct = st.macroSnapshot.inflationMonthlyPct,
                    onProgress = { progress ->
                        _uiState.update { it.copy(analysisProgress = progress) }
                    },
                    onPartialResult = { partial ->
                        _uiState.update {
                            it.copy(
                                isAnalyzing = false,
                                analysisResult = partial,
                                macroSnapshot = partial.macroSnapshot ?: it.macroSnapshot,
                                analysisProgress = null
                            )
                        }
                    }
                )
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisResult = result,
                        macroSnapshot = result.macroSnapshot ?: it.macroSnapshot,
                        analysisProgress = null
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisProgress = null,
                        analysisError = "No pudimos completar el análisis de $clean. Verificá la especie o tu conexión."
                    )
                }
            }
        }
    }

    fun generateAnalysisPdfFile(): File? {
        val res = _uiState.value.analysisResult ?: return null
        return runCatching { PdfReportGenerator.generateAnalysisPdf(appContext, res) }.getOrNull()
    }

    // ─── SETTINGS, AI PROVIDERS & BACKUP ───

    private fun refreshSettingsState() {
        _uiState.update { it.copy(settings = securePrefs.getSnapshot()) }
        recomputeValuationAndAudit()
    }

    fun setActiveProvider(provider: AiProviderOption) {
        securePrefs.setActiveProvider(provider)
        _uiState.update { it.copy(providerTestResult = null) }
        refreshSettingsState()
        if (provider == AiProviderOption.LOCAL) {
            observeLocalModelDownload()
        }
    }

    fun setLocalOnlyMode(enabled: Boolean) {
        securePrefs.setLocalOnlyMode(enabled)
        refreshSettingsState()
    }

    fun saveApiKey(provider: AiProviderOption, key: String) {
        val ok = securePrefs.saveApiKey(provider, key)
        refreshSettingsState()
        if (ok) postSnackbar("Clave guardada de forma segura para ${provider.label}.")
        else postSnackbar("No se pudo acceder al almacenamiento seguro del dispositivo.")
    }

    fun clearApiKey(provider: AiProviderOption) {
        securePrefs.clearApiKey(provider)
        _uiState.update { it.copy(providerTestResult = null) }
        refreshSettingsState()
        postSnackbar("Clave eliminada de ${provider.label}.")
    }

    fun selectModelForProvider(provider: AiProviderOption, modelId: String) {
        securePrefs.saveModelFor(provider, modelId)
        refreshSettingsState()
        if (provider == AiProviderOption.LOCAL) {
            observeLocalModelDownload()
        }
        postSnackbar("Modelo seleccionado: $modelId")
    }

    fun testProviderAndFetchFreeModels(provider: AiProviderOption, unsavedKey: String = "") {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingProvider = true, providerTestResult = null) }
            val res = cloudAiClient.testProviderAndFetchFreeModels(provider, unsavedKey)
            _uiState.update { st ->
                val updatedDiscovered = st.discoveredFreeModels.toMutableMap()
                if (res.freeModels.isNotEmpty()) {
                    updatedDiscovered[provider] = res.freeModels
                }
                st.copy(
                    isTestingProvider = false,
                    providerTestResult = res,
                    discoveredFreeModels = updatedDiscovered
                )
            }
            if (res.ok && res.freeModels.isNotEmpty()) {
                val current = securePrefs.getModelFor(provider)
                if (current !in res.freeModels) {
                    securePrefs.saveModelFor(provider, res.freeModels.first())
                    refreshSettingsState()
                }
            }
        }
    }

    fun startLocalModelDownload(modelId: String) {
        securePrefs.saveModelFor(AiProviderOption.LOCAL, modelId)
        refreshSettingsState()
        val res = localLlmManager.startDownload(modelId)
        res.onSuccess {
            observeLocalModelDownload()
            postSnackbar("Descarga iniciada en segundo plano.")
        }.onFailure { err ->
            postSnackbar(err.message ?: "No se pudo iniciar la descarga.")
        }
    }

    fun cancelLocalModelDownload() {
        localLlmManager.cancelDownload()
        postSnackbar("Descarga cancelada.")
    }

    fun deleteInstalledLocalModel() {
        val snap = securePrefs.getSnapshot()
        val ok = localLlmManager.deleteInstalledModel(snap.selectedLocalModelId, snap.customLocalModelPath)
        if (ok) {
            securePrefs.saveCustomLocalModelPath("")
            refreshSettingsState()
            observeLocalModelDownload()
            postSnackbar("Modelo local eliminado del teléfono.")
        }
    }

    fun importLocalModelFromUri(uri: Uri) {
        viewModelScope.launch {
            val res = localLlmManager.importModelFromUri(uri)
            res.onSuccess { path ->
                securePrefs.saveCustomLocalModelPath(path)
                refreshSettingsState()
                observeLocalModelDownload()
                postSnackbar("Modelo local importado correctamente.")
            }.onFailure { err ->
                postSnackbar(err.message ?: "No se pudo importar el archivo.")
            }
        }
    }

    fun saveMarketParams(cerMonthlyPct: Double, brokerFeePct: Double) {
        securePrefs.saveMarketParams(cerMonthlyPct, brokerFeePct)
        refreshSettingsState()
        postSnackbar("Parámetros de mercado guardados.")
    }

    fun savePcSyncUrl(url: String) {
        securePrefs.savePcSyncUrl(url)
        refreshSettingsState()
    }

    fun testPcSync(url: String) {
        securePrefs.savePcSyncUrl(url)
        refreshSettingsState()
        viewModelScope.launch {
            val (_, msg) = pcSyncClient.ping(url)
            _uiState.update { it.copy(pcSyncStatus = msg) }
        }
    }

    fun runConnectionDiagnostics() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnections = true) }
            val checks = connectionTester.runAll(cloudAiClient)
            _uiState.update { it.copy(isTestingConnections = false, connectionChecks = checks) }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val jsonText = backupManager.exportBackupJson()
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                } ?: error("No se pudo abrir el destino.")
            }.onSuccess {
                postSnackbar("Respaldo guardado sin incluir claves privadas.")
            }.onFailure {
                postSnackbar("No se pudo guardar el respaldo.")
            }
        }
    }

    fun previewRestoreFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("No se pudo leer el archivo.")
                backupManager.validateAndPreview(raw).getOrThrow()
            }.onSuccess { preview ->
                _uiState.update { it.copy(pendingRestorePreview = preview) }
            }.onFailure { err ->
                postSnackbar(err.message ?: "El archivo de respaldo no es válido.")
            }
        }
    }

    fun cancelRestorePreview() {
        _uiState.update { it.copy(pendingRestorePreview = null) }
    }

    fun confirmRestoreBackup() {
        val preview = _uiState.value.pendingRestorePreview ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                backupManager.restoreAtomic(preview.payload)
            }.onSuccess {
                _uiState.update { it.copy(pendingRestorePreview = null) }
                postSnackbar("Respaldo restaurado correctamente.")
            }.onFailure {
                postSnackbar("No se pudo restaurar el respaldo.")
            }
        }
    }

    fun exportPortfolioCsvToUri(uri: Uri) {
        val st = _uiState.value
        val name = st.activePortfolio?.nombre ?: "Cartera"
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val csv = CsvExporter.buildPortfolioCsv(name, st.valuation, st.cauciones)
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("No se pudo escribir el archivo.")
            }.onSuccess {
                postSnackbar("Cartera exportada en formato planilla.")
            }.onFailure {
                postSnackbar("No se pudo exportar la planilla.")
            }
        }
    }
}

private data class PortfolioBundle(
    val balances: List<BalanceEntity> = emptyList(),
    val positions: List<PositionEntity> = emptyList(),
    val cauciones: List<CaucionEntity> = emptyList(),
    val operations: List<OperationEntity> = emptyList(),
    val reviews: List<PortfolioReviewEntity> = emptyList()
)

class MainViewModelFactory(
    private val appContext: Context,
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val yahooFinanceClient: YahooFinanceClient,
    private val newsApiClient: NewsApiClient,
    private val localLlmManager: LocalLlmManager,
    private val cloudAiClient: CloudAiClient,
    private val analysisOrchestrator: AnalysisOrchestrator,
    private val legendsKnowledgeBase: LegendsKnowledgeBase,
    private val macroContextEngine: MacroContextEngine,
    private val pcSyncClient: PcSyncClient,
    private val connectionTester: ConnectionTester,
    private val backupManager: BackupManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(
            appContext = appContext,
            database = database,
            securePrefs = securePrefs,
            marketApiClient = marketApiClient,
            yahooFinanceClient = yahooFinanceClient,
            newsApiClient = newsApiClient,
            localLlmManager = localLlmManager,
            cloudAiClient = cloudAiClient,
            analysisOrchestrator = analysisOrchestrator,
            legendsKnowledgeBase = legendsKnowledgeBase,
            macroContextEngine = macroContextEngine,
            pcSyncClient = pcSyncClient,
            connectionTester = connectionTester,
            backupManager = backupManager
        ) as T
    }
}
