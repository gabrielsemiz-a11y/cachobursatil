package com.cachobursatil.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.AssetCategory
import com.cachobursatil.android.data.remote.CaucionCurveSnapshot
import com.cachobursatil.android.data.remote.ConnectionCheckResult
import com.cachobursatil.android.data.remote.ConnectionTester
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.data.remote.MepSnapshot
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.AppSettingsSnapshot
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.data.security.SecurePrefsStore
import com.cachobursatil.android.domain.engine.CaucionCalculator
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

data class MarketUiState(
    val selectedCategory: AssetCategory = AssetCategory.CEDEAR,
    val searchQuery: String = "",
    val quotes: List<MarketQuote> = emptyList(),
    val mep: MepSnapshot = MepSnapshot(1200.0, "Inicial", "--:--"),
    val caucionCurve: CaucionCurveSnapshot = CaucionCurveSnapshot(24.0, emptyList(), "Inicial", "--:--"),
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val database: CachoDatabase,
    private val securePrefs: SecurePrefsStore,
    private val marketApiClient: MarketApiClient,
    private val connectionTester: ConnectionTester
) : ViewModel() {

    private val portfolioDao = database.portfolioDao()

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

    private val _settings = MutableStateFlow(securePrefs.getSnapshot())
    val settings: StateFlow<AppSettingsSnapshot> = _settings.asStateFlow()

    private val _marketState = MutableStateFlow(MarketUiState())
    val marketState: StateFlow<MarketUiState> = _marketState.asStateFlow()

    private val _connectionResults = MutableStateFlow<List<ConnectionCheckResult>>(emptyList())
    val connectionResults: StateFlow<List<ConnectionCheckResult>> = _connectionResults.asStateFlow()

    private val _isTestingConnections = MutableStateFlow(false)
    val isTestingConnections: StateFlow<Boolean> = _isTestingConnections.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var marketJob: Job? = null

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

    fun createCaucion(capital: Double, tna: Double, dias: Int, moneda: String = "ARS") {
        viewModelScope.launch {
            val start = LocalDate.now()
            val est = CaucionCalculator.estimate(capital = capital, tna = tna, dias = dias, startDate = start)
            _toastMessage.value = try {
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
                "Caución cargada a ${est.dias}d (${String.format("%.1f", est.tna)}% TNA)"
            } catch (error: Exception) {
                error.message ?: "No se pudo cargar la caución"
            }
        }
    }

    fun liquidarCaucion(caucionId: Long) {
        viewModelScope.launch {
            _toastMessage.value = try {
                val amount = portfolioDao.liquidarCaucionAtomic(caucionId, Instant.now().toString())
                "Caución liquidada: +$${String.format("%,.0f", amount)}"
            } catch (error: Exception) {
                error.message ?: "Error al liquidar caución"
            }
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
            } catch (e: Exception) {
                _marketState.update {
                    it.copy(isLoading = false, statusMessage = "Error actualizando mercado")
                }
            }
        }
    }

    fun updateCriteria(criteria: EvaluationCriteriaConfig) {
        securePrefs.saveCriteria(criteria)
        _settings.value = securePrefs.getSnapshot()
    }

    fun updateDepth(depth: AnalysisDepth) {
        securePrefs.saveAnalysisDepth(depth)
        _settings.value = securePrefs.getSnapshot()
    }

    fun saveMarketParams(caucionTna: Double, inflacionCer: Double) {
        securePrefs.saveMarketParams(caucionTna, inflacionCer)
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
    private val connectionTester: ConnectionTester
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(database, securePrefs, marketApiClient, connectionTester) as T
    }
}
