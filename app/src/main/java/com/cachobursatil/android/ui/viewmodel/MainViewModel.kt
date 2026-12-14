package com.cachobursatil.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.CustomAssetEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PortfolioEntity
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
import com.cachobursatil.android.data.remote.RankingOpportunityItem
import com.cachobursatil.android.data.remote.YahooFinanceClient
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.AppSettingsSnapshot
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.data.security.SecurePrefsStore
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.domain.engine.TechnicalEngine
import com.cachobursatil.android.domain.engine.TechnicalSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

enum class MarketSubTab(val label: String) {
    COTIZACIONES("Cotizaciones"),
    RANKING("Ranking 30d"),
    RADAR("Radar Top 5"),
    ALERTAS("Alertas")
}

data class MarketUiState(
    val subTab: MarketSubTab = MarketSubTab.COTIZACIONES,
    val selectedCategory: AssetCategory = AssetCategory.CEDEAR,
    val searchQuery: String = "",
    val quotes: List<MarketQuote> = emptyList(),
    val rankingItems: List<RankingOpportunityItem> = emptyList(),
    val isLoadingRanking: Boolean = false,
    val mep: MepSnapshot = MepSnapshot(1200.0, "Inicial", "--:--"),
    val caucionCurve: CaucionCurveSnapshot = CaucionCurveSnapshot(24.0, emptyList(), "Inicial", "--:--"),
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

data class AnalysisUiState(
    val tickerInput: String = "MELI",
    val isAnalyzing: Boolean = false,
    val progressLabel: String = "",
    val technical: TechnicalSnapshot? = null,
    val verdict: AssetAnalysisVerdict? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val yahooFinanceClient: YahooFinanceClient,
    private val cloudAiClient: CloudAiClient,
    private val connectionTester: ConnectionTester
) : ViewModel() {

    private val portfolioDao = database.portfolioDao()
    private val alertsDao = database.alertsDao()
    private val customCatalogDao = database.customCatalogDao()

    private val _selectedPortfolioId = MutableStateFlow(1L)
    val selectedPortfolioId: StateFlow<Long> = _selectedPortfolioId.asStateFlow()

    val portfolios: StateFlow<List<PortfolioEntity>> = portfolioDao.observePortfolios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val balances: StateFlow<List<PortfolioBalanceEntity>> = _selectedPortfolioId
        .flatMapLatest { pid -> portfolioDao.observeBalances(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val positions: StateFlow<List<PositionEntity>> = _selectedPortfolioId
        .flatMapLatest { pid -> portfolioDao.observePositions(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cauciones: StateFlow<List<CaucionEntity>> = _selectedPortfolioId
        .flatMapLatest { pid -> portfolioDao.observeCauciones(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val alerts: StateFlow<List<PriceAlertEntity>> = alertsDao.observeAlerts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customAssets: StateFlow<List<CustomAssetEntity>> = customCatalogDao.observeCustomAssets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _settings = MutableStateFlow(securePrefs.getSnapshot())
    val settings: StateFlow<AppSettingsSnapshot> = _settings.asStateFlow()

    private val _marketState = MutableStateFlow(MarketUiState())
    val marketState: StateFlow<MarketUiState> = _marketState.asStateFlow()

    private val _analysisState = MutableStateFlow(AnalysisUiState())
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _connectionResults = MutableStateFlow<List<ConnectionCheckResult>>(emptyList())
    val connectionResults: StateFlow<List<ConnectionCheckResult>> = _connectionResults.asStateFlow()

    private val _isTestingConnections = MutableStateFlow(false)
    val isTestingConnections: StateFlow<Boolean> = _isTestingConnections.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var marketJob: Job? = null
    private var rankingJob: Job? = null
    private var analysisJob: Job? = null

    init {
        refreshMarket()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectPortfolio(portfolioId: Long) {
        _selectedPortfolioId.value = portfolioId
    }

    fun createPortfolio(nombre: String, objetivo: String, nota: String) {
        val cleanName = nombre.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val now = Instant.now().toString()
            val newId = portfolioDao.insertPortfolio(
                PortfolioEntity(
                    nombre = cleanName,
                    objetivo = objetivo,
                    nota = nota.trim(),
                    creadoEn = now,
                    actualizadoEn = now
                )
            )
            portfolioDao.upsertBalance(PortfolioBalanceEntity(newId, "ARS", 0.0, now))
            portfolioDao.upsertBalance(PortfolioBalanceEntity(newId, "USD", 0.0, now))
            _selectedPortfolioId.value = newId
            _toastMessage.value = "Cartera '$cleanName' creada"
        }
    }

    fun updateBalances(ars: Double, usd: Double) {
        viewModelScope.launch {
            val pid = _selectedPortfolioId.value
            val now = Instant.now().toString()
            portfolioDao.upsertBalance(PortfolioBalanceEntity(pid, "ARS", ars.coerceAtLeast(0.0), now))
            portfolioDao.upsertBalance(PortfolioBalanceEntity(pid, "USD", usd.coerceAtLeast(0.0), now))
            _toastMessage.value = "Saldos actualizados"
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
                val neto = portfolioDao.executeTradeAtomic(
                    portfolioId = _selectedPortfolioId.value,
                    ticker = ticker,
                    tipoActivo = tipoActivo,
                    lado = lado,
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    moneda = moneda,
                    feePct = _settings.value.simFeePct,
                    tir = tir,
                    paridad = paridad,
                    nowIso = Instant.now().toString()
                )
                _toastMessage.value = "${lado.uppercase()} ${ticker.uppercase()} registrada ($moneda ${String.format("%,.0f", neto)})"
            } catch (error: Exception) {
                _toastMessage.value = error.message ?: "No se pudo registrar la operación"
            }
        }
    }

    fun buildPortfolioCsv(): String {
        val pName = portfolios.value.firstOrNull { it.id == _selectedPortfolioId.value }?.nombre ?: "Cartera"
        val sb = StringBuilder()
        sb.appendLine("Cartera,Seccion,Ticker,Tipo,Moneda,Cantidad,PrecioPromedio,UltimoPrecio,Estado")
        balances.value.forEach { b ->
            sb.appendLine("$pName,SALDO,EFECTIVO,EFECTIVO,${b.moneda},1,${b.disponible},${b.disponible},DISPONIBLE")
        }
        positions.value.forEach { pos ->
            sb.appendLine("$pName,POSICION,${pos.ticker},${pos.tipoActivo},${pos.moneda},${pos.cantidad},${pos.precioPromedio},${pos.ultimoPrecio},ACTIVA")
        }
        cauciones.value.filter { it.estado == "ACTIVA" }.forEach { c ->
            sb.appendLine("$pName,CAUCION,CAUCION_${c.plazoDias}D,CAUCION,${c.moneda},${c.capital},${c.tna},${c.montoFinal},${c.fechaVencimiento}")
        }
        return sb.toString()
    }

    fun createCaucion(capital: Double, tna: Double, dias: Int, moneda: String = "ARS") {
        viewModelScope.launch {
            val start = LocalDate.now()
            val est = CaucionCalculator.estimate(capital = capital, tna = tna, dias = dias, startDate = start)
            try {
                portfolioDao.createCaucionAtomic(
                    portfolioId = _selectedPortfolioId.value,
                    moneda = moneda,
                    capital = est.capital,
                    tna = est.tna,
                    plazoDias = est.dias,
                    fechaInicio = start.toString(),
                    fechaVencimiento = est.fechaVencimiento.toString(),
                    montoFinal = est.montoFinal,
                    nowIso = Instant.now().toString()
                )
                _toastMessage.value = "Caución cargada a ${est.dias}d (${String.format("%.1f", est.tna)}% TNA)"
            } catch (error: Exception) {
                _toastMessage.value = error.message ?: "No se pudo cargar la caución"
            }
        }
    }

    fun liquidarCaucion(caucionId: Long) {
        viewModelScope.launch {
            try {
                val amount = portfolioDao.liquidarCaucionAtomic(caucionId, Instant.now().toString())
                _toastMessage.value = "Caución liquidada: +$${String.format("%,.0f", amount)}"
            } catch (error: Exception) {
                _toastMessage.value = error.message ?: "Error al liquidar caución"
            }
        }
    }

    fun savePriceAlert(ticker: String, objetivo: Double, tipoActivo: String = "CEDEAR", moneda: String = "ARS", nota: String = "") {
        val tk = ticker.trim().uppercase()
        if (tk.isEmpty() || objetivo <= 0.0) return
        viewModelScope.launch {
            val existing = alertsDao.getAlertByTicker(tk)
            alertsDao.insertAlert(
                PriceAlertEntity(
                    id = existing?.id ?: 0,
                    creadoEn = Instant.now().toString(),
                    ticker = tk,
                    tipoActivo = tipoActivo,
                    moneda = moneda,
                    precioObjetivo = objetivo,
                    nota = nota
                )
            )
            _toastMessage.value = "Alerta guardada para $tk en $${String.format("%,.2f", objetivo)}"
        }
    }

    fun deletePriceAlert(alertId: Long) {
        viewModelScope.launch {
            alertsDao.deleteAlert(alertId)
            _toastMessage.value = "Alerta eliminada"
        }
    }

    fun addCustomAsset(ticker: String, nombre: String, tipoActivo: String, moneda: String) {
        val tk = ticker.trim().uppercase()
        if (tk.isEmpty()) return
        viewModelScope.launch {
            customCatalogDao.upsertCustomAsset(
                CustomAssetEntity(
                    ticker = tk,
                    nombre = nombre.trim().ifBlank { tk },
                    tipoActivo = tipoActivo,
                    moneda = moneda,
                    creadoEn = Instant.now().toString()
                )
            )
            _toastMessage.value = "Activo $tk agregado al catálogo"
        }
    }

    fun selectMarketSubTab(subTab: MarketSubTab) {
        _marketState.update { it.copy(subTab = subTab) }
        if ((subTab == MarketSubTab.RANKING || subTab == MarketSubTab.RADAR) &&
            _marketState.value.rankingItems.isEmpty() && !_marketState.value.isLoadingRanking
        ) {
            refreshRankingAndRadar()
        }
    }

    fun selectCategory(category: AssetCategory) {
        _marketState.update { it.copy(selectedCategory = category) }
        refreshMarket(onlyQuotes = true)
    }

    fun updateSearchQuery(query: String) {
        _marketState.update { it.copy(searchQuery = query) }
    }

    fun refreshMarket(onlyQuotes: Boolean = false) {
        marketJob?.cancel()
        marketJob = viewModelScope.launch {
            val currentSettings = _settings.value
            val category = _marketState.value.selectedCategory
            _marketState.update { it.copy(isLoading = true, statusMessage = null) }
            try {
                val quotes = marketApiClient.fetchQuotes(category)
                val now = Instant.now().toString()
                quotes.forEach { q ->
                    portfolioDao.updateMarketPriceForTicker(q.ticker, q.price, now)
                }
                if (onlyQuotes) {
                    _marketState.update {
                        it.copy(
                            quotes = quotes,
                            isLoading = false,
                            statusMessage = if (quotes.isEmpty()) "Sin datos en vivo para ${category.label}" else null
                        )
                    }
                } else {
                    val mep = marketApiClient.fetchMep(currentSettings.defaultTcMep)
                    val curve = marketApiClient.fetchCaucionCurve(currentSettings.caucionTnaManual)
                    _marketState.update {
                        it.copy(
                            quotes = quotes,
                            mep = mep,
                            caucionCurve = curve,
                            isLoading = false,
                            statusMessage = if (quotes.isEmpty()) "Revisá tu conexión a internet" else null
                        )
                    }
                }
            } catch (_: Exception) {
                _marketState.update {
                    it.copy(isLoading = false, statusMessage = "Error actualizando mercado")
                }
            }
        }
    }

    fun refreshRankingAndRadar() {
        rankingJob?.cancel()
        rankingJob = viewModelScope.launch {
            _marketState.update { it.copy(isLoadingRanking = true) }
            val coreTickers = listOf("NVDA", "MELI", "MSFT", "GOOGL", "AAPL", "AMZN", "META", "SPY", "QQQ", "VIST")
            val liveMap = marketApiClient.fetchQuotes(AssetCategory.CEDEAR).associateBy { it.ticker }
            val items = mutableListOf<RankingOpportunityItem>()
            for (tk in coreTickers) {
                val series = yahooFinanceClient.fetchDailySeries(tk) ?: continue
                val snap = TechnicalEngine.analyzeSeries(tk, series.currency, series.closes, series.lows, series.highs)
                val liveArs = liveMap[tk]?.price ?: snap.lastClose
                val ratioArs = if (snap.lastClose > 0.0 && liveMap[tk] != null) liveArs / snap.lastClose else 1.0
                val soporteArs = snap.soporte20d * ratioArs
                val enZona = liveArs <= soporteArs * 1.04
                items.add(
                    RankingOpportunityItem(
                        ticker = tk,
                        priceArs = liveArs,
                        monthlyReturnPct = snap.monthlyReturnPct,
                        rsi14 = snap.rsi14,
                        soporte20dArs = soporteArs,
                        enZonaSoporte = enZona,
                        megatendencia = snap.megatendencia
                    )
                )
            }
            _marketState.update {
                it.copy(
                    rankingItems = items.sortedByDescending { item -> item.monthlyReturnPct },
                    isLoadingRanking = false
                )
            }
        }
    }

    fun updateAnalysisTicker(ticker: String) {
        _analysisState.update { it.copy(tickerInput = ticker.uppercase().take(12)) }
    }

    fun analyzeTicker(tickerOverride: String? = null) {
        val target = (tickerOverride ?: _analysisState.value.tickerInput).trim().uppercase()
        if (target.isEmpty()) return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _analysisState.update {
                it.copy(
                    tickerInput = target,
                    isAnalyzing = true,
                    progressLabel = "Descargando historial técnico de $target...",
                    errorMessage = null
                )
            }
            try {
                val series = yahooFinanceClient.fetchDailySeries(target)
                if (series == null || series.closes.isEmpty()) {
                    _analysisState.update {
                        it.copy(
                            isAnalyzing = false,
                            progressLabel = "",
                            errorMessage = "No se encontró historial para $target. Probá con otro ticker (ej. MELI, NVDA, SPY)."
                        )
                    }
                    return@launch
                }

                val technical = TechnicalEngine.analyzeSeries(
                    ticker = target,
                    currency = series.currency,
                    closes = series.closes,
                    lows = series.lows,
                    highs = series.highs
                )
                _analysisState.update {
                    it.copy(
                        technical = technical,
                        progressLabel = "Generando diagnóstico de inversión..."
                    )
                }

                val snap = _settings.value
                val weightPct = computeRelativeWeightPct(target)
                val verdict = cloudAiClient.analyzeAsset(
                    ticker = target,
                    technical = technical,
                    portfolioWeightPct = if (snap.privacyPercentagesOnly) weightPct else weightPct,
                    criteria = snap.criteria,
                    depth = snap.analysisDepth,
                    groqKey = securePrefs.getGroqApiKey(),
                    groqModel = snap.groqModel,
                    openRouterKey = securePrefs.getOpenRouterApiKey(),
                    nemotronModel = snap.openRouterNemotronModel,
                    denyDataCollection = snap.openRouterDenyDataCollection,
                    localOnlyMode = snap.localOnlyMode
                )

                _analysisState.update {
                    it.copy(
                        isAnalyzing = false,
                        progressLabel = "",
                        verdict = verdict
                    )
                }
            } catch (_: CancellationException) {
                _analysisState.update {
                    it.copy(isAnalyzing = false, progressLabel = "", errorMessage = "Análisis detenido por el usuario.")
                }
            } catch (e: Exception) {
                _analysisState.update {
                    it.copy(
                        isAnalyzing = false,
                        progressLabel = "",
                        errorMessage = e.message ?: "No se pudo completar el análisis"
                    )
                }
            }
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        _analysisState.update {
            it.copy(isAnalyzing = false, progressLabel = "", errorMessage = "Análisis detenido.")
        }
    }

    private fun computeRelativeWeightPct(ticker: String): Double? {
        val posList = positions.value
        if (posList.isEmpty()) return null
        val mep = _marketState.value.mep.precio.coerceAtLeast(1.0)
        fun toArs(p: PositionEntity): Double {
            val isRf = p.tipoActivo in listOf("BONO", "LETRA", "ON")
            val factor = if (isRf && p.ultimoPrecio > 5.0) 0.01 else 1.0
            val raw = p.cantidad * p.ultimoPrecio * factor
            return if (p.moneda == "USD") raw * mep else raw
        }
        val total = posList.sumOf { toArs(it) }
        val targetPos = posList.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) } ?: return null
        if (total <= 0.0) return null
        return ((toArs(targetPos) / total) * 100.0).coerceIn(0.0, 100.0)
    }

    fun updateCriteria(criteria: EvaluationCriteriaConfig) {
        securePrefs.saveCriteria(criteria)
        _settings.value = securePrefs.getSnapshot()
    }

    fun updateDepth(depth: AnalysisDepth) {
        securePrefs.saveAnalysisDepth(depth)
        _settings.value = securePrefs.getSnapshot()
    }

    fun saveMarketParams(caucionTna: Double, inflacionCer: Double, feePct: Double) {
        securePrefs.saveMarketParams(caucionTna, inflacionCer, feePct)
        _settings.value = securePrefs.getSnapshot()
        _toastMessage.value = "Parámetros guardados"
        refreshMarket()
    }

    fun savePrivacySettings(percentagesOnly: Boolean, denyCollection: Boolean, localOnly: Boolean) {
        securePrefs.savePrivacySettings(percentagesOnly, denyCollection, localOnly)
        _settings.value = securePrefs.getSnapshot()
    }

    fun saveAdvancedConfig(
        groqKey: String?,
        openRouterKey: String?,
        geminiKey: String?,
        iolUser: String?,
        iolPass: String?,
        groqModel: String,
        nemotronModel: String,
        localModelPath: String
    ) {
        securePrefs.saveApiKeys(groqKey, openRouterKey, geminiKey, iolUser, iolPass)
        securePrefs.saveModels(groqModel, nemotronModel, localModelPath)
        _settings.value = securePrefs.getSnapshot()
        _toastMessage.value = "Configuración cifrada guardada"
    }

    fun runConnectionTests() {
        viewModelScope.launch {
            _isTestingConnections.value = true
            val snap = _settings.value
            val results = listOf(
                connectionTester.testData912(),
                connectionTester.testDolarApi(),
                connectionTester.testGroq(securePrefs.getGroqApiKey(), snap.groqModel),
                connectionTester.testOpenRouter(
                    securePrefs.getOpenRouterApiKey(),
                    snap.openRouterNemotronModel,
                    snap.openRouterDenyDataCollection
                )
            )
            _connectionResults.value = results
            _isTestingConnections.value = false
        }
    }
}

class MainViewModelFactory(
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val yahooFinanceClient: YahooFinanceClient,
    private val cloudAiClient: CloudAiClient,
    private val connectionTester: ConnectionTester
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(
            database,
            securePrefs,
            marketApiClient,
            yahooFinanceClient,
            cloudAiClient,
            connectionTester
        ) as T
    }
}
