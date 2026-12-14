package com.cachobursatil.android.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cachobursatil.android.ui.screens.AjustesScreen
import com.cachobursatil.android.ui.screens.AnalisisScreen
import com.cachobursatil.android.ui.screens.AuditoriaScreen
import com.cachobursatil.android.ui.screens.CarterasScreen
import com.cachobursatil.android.ui.screens.MercadoScreen
import com.cachobursatil.android.ui.theme.ObsidianBg
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.viewmodel.MainViewModel

private enum class MainTab(val label: String, val icon: ImageVector) {
    MERCADO("Mercado", Icons.Rounded.ShowChart),
    CARTERAS("Carteras", Icons.Rounded.AccountBalanceWallet),
    AUDITORIA("Auditoría", Icons.Rounded.FactCheck),
    ANALISIS("Análisis", Icons.Rounded.Insights)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CachoApp(viewModel: MainViewModel) {
    var currentTab by remember { mutableStateOf(MainTab.MERCADO) }
    var showSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val portfolios by viewModel.portfolios.collectAsStateWithLifecycle()
    val selectedPortfolioId by viewModel.selectedPortfolioId.collectAsStateWithLifecycle()
    val balances by viewModel.balances.collectAsStateWithLifecycle()
    val positions by viewModel.positions.collectAsStateWithLifecycle()
    val cauciones by viewModel.cauciones.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val marketState by viewModel.marketState.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val connectionResults by viewModel.connectionResults.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTestingConnections.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toast) {
        if (!toast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toast!!)
            viewModel.clearToast()
        }
    }

    val availableArs = balances.firstOrNull { it.moneda == "ARS" }?.disponible ?: 0.0

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBg,
                    titleContentColor = TextPrimary
                ),
                title = {
                    Text(
                        text = if (showSettings) "Ajustes" else "Cacho Bursátil",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (showSettings) {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Ajustes", tint = TextPrimary)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showSettings) {
                NavigationBar(containerColor = SlateCard) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            if (showSettings) {
                AjustesScreen(
                    settings = settings,
                    connectionResults = connectionResults,
                    isTesting = isTesting,
                    onSaveMarketParams = viewModel::saveMarketParams,
                    onSavePrivacy = viewModel::savePrivacySettings,
                    onSaveAdvanced = viewModel::saveAdvancedConfig,
                    onTestConnections = viewModel::runConnectionTests
                )
            } else {
                when (currentTab) {
                    MainTab.MERCADO -> MercadoScreen(
                        state = marketState,
                        alerts = alerts,
                        availableArs = availableArs,
                        onSelectSubTab = viewModel::selectMarketSubTab,
                        onSelectCategory = viewModel::selectCategory,
                        onSearchChange = viewModel::updateSearchQuery,
                        onRefresh = { viewModel.refreshMarket(onlyQuotes = false) },
                        onRefreshRanking = viewModel::refreshRankingAndRadar,
                        onQuickCaucion = { cap, tna, dias ->
                            viewModel.createCaucion(cap, tna, dias, "ARS")
                        },
                        onSaveAlert = { tk, obj, nota ->
                            viewModel.savePriceAlert(tk, obj, "CEDEAR", "ARS", nota)
                        },
                        onDeleteAlert = viewModel::deletePriceAlert,
                        onOpenAnalysis = { tk ->
                            currentTab = MainTab.ANALISIS
                            viewModel.analyzeTicker(tk)
                        }
                    )

                    MainTab.CARTERAS -> CarterasScreen(
                        portfolios = portfolios,
                        selectedPortfolioId = selectedPortfolioId,
                        balances = balances,
                        positions = positions,
                        cauciones = cauciones,
                        mepPrice = marketState.mep.precio,
                        onSelectPortfolio = viewModel::selectPortfolio,
                        onCreatePortfolio = viewModel::createPortfolio,
                        onUpdateBalances = viewModel::updateBalances,
                        onExecuteTrade = viewModel::executeTrade,
                        onExportCsv = viewModel::buildPortfolioCsv,
                        onLiquidarCaucion = viewModel::liquidarCaucion
                    )

                    MainTab.AUDITORIA -> AuditoriaScreen(
                        criteria = settings.criteria,
                        depth = settings.analysisDepth,
                        onUpdateCriteria = viewModel::updateCriteria,
                        onUpdateDepth = viewModel::updateDepth
                    )

                    MainTab.ANALISIS -> AnalisisScreen(
                        state = analysisState,
                        depth = settings.analysisDepth,
                        onTickerChange = viewModel::updateAnalysisTicker,
                        onUpdateDepth = viewModel::updateDepth,
                        onRunAnalysis = { viewModel.analyzeTicker() },
                        onCancelAnalysis = viewModel::cancelAnalysis,
                        onSaveSupportAlert = { tk, sop ->
                            viewModel.savePriceAlert(tk, sop, "CEDEAR", "USD", "Soporte 20d")
                        }
                    )
                }
            }
        }
    }
}
