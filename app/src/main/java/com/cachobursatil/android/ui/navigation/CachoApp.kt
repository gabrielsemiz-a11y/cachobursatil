package com.cachobursatil.android.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cachobursatil.android.ui.screens.AjustesScreen
import com.cachobursatil.android.ui.screens.AnalisisScreen
import com.cachobursatil.android.ui.screens.AuditoriaScreen
import com.cachobursatil.android.ui.screens.CarterasScreen
import com.cachobursatil.android.ui.screens.MercadoScreen
import com.cachobursatil.android.ui.theme.BgCanvas
import com.cachobursatil.android.ui.theme.BgSurface
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainViewModel

private enum class MainTab(val label: String, val icon: ImageVector) {
    MERCADO("Mercado", Icons.Default.ShowChart),
    CARTERAS("Carteras", Icons.Default.AccountBalanceWallet),
    AUDITORIA("Auditoría", Icons.Default.FactCheck),
    ANALISIS("Análisis", Icons.Default.Analytics)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CachoApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(MainTab.MERCADO) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val activePortfolioName = state.portfolios
        .firstOrNull { it.id == state.activePortfolioId }
        ?.let { "${it.nombre} · ${it.objetivo.replace("_", " ")}" }
        ?: "Cartera Principal"

    Scaffold(
        containerColor = BgCanvas,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BgSurface,
                    titleContentColor = TextPrimary
                ),
                navigationIcon = {
                    if (showSettings) {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (showSettings) "Ajustes" else "Cacho Bursátil",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (!showSettings) {
                            Text(
                                text = activePortfolioName,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGain
                            )
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = TextSecondary)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showSettings) {
                NavigationBar(containerColor = BgSurface) {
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
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (showSettings) {
                AjustesScreen(
                    state = state,
                    onSaveMarketParams = viewModel::saveMarketParams,
                    onSavePrivacy = viewModel::savePrivacySettings,
                    onSaveAdvanced = viewModel::saveApiKeysAndModels,
                    onRunConnectionTests = viewModel::runConnectionTests,
                    onPingPc = viewModel::pingPcSync,
                    onGenerateBackup = viewModel::generateBackupJson,
                    onRestoreBackup = viewModel::restoreBackupJson
                )
            } else {
                when (currentTab) {
                    MainTab.MERCADO -> MercadoScreen(
                        state = state,
                        onRefreshMarket = viewModel::refreshMarket,
                        onCreateCaucion = { cap, tna, days -> viewModel.createCaucion(cap, tna, days) },
                        onLoadRanking = viewModel::loadRankingAndRadar,
                        onAddAlert = viewModel::addPriceAlert,
                        onDeleteAlert = viewModel::deletePriceAlert,
                        onAnalyzeTicker = { ticker ->
                            currentTab = MainTab.ANALISIS
                            viewModel.runOrchestratedAnalysis(ticker)
                        }
                    )

                    MainTab.CARTERAS -> CarterasScreen(
                        state = state,
                        onSelectPortfolio = viewModel::selectPortfolio,
                        onCreatePortfolio = viewModel::createPortfolio,
                        onUpdateBalance = viewModel::updateBalance,
                        onExecuteTrade = viewModel::executeTrade,
                        onLiquidarCaucion = viewModel::liquidarCaucion,
                        onExportCsv = viewModel::exportPositionsCsv,
                        onDismissCsv = viewModel::dismissCsvPreview
                    )

                    MainTab.AUDITORIA -> AuditoriaScreen(
                        state = state,
                        onRunAudit = viewModel::runPortfolioAudit,
                        onStopAudit = viewModel::stopAudit,
                        onToggleDecision = viewModel::toggleDecisionSelected,
                        onTogglePercent = viewModel::toggleDecisionPercent,
                        onExecuteThreePhase = viewModel::executeThreePhasePlan,
                        onChangeDepth = viewModel::setAnalysisDepth,
                        onChangeCriteria = viewModel::updateCriteria
                    )

                    MainTab.ANALISIS -> AnalisisScreen(
                        state = state,
                        onTickerChange = viewModel::updateAnalysisTicker,
                        onAnalyze = viewModel::runOrchestratedAnalysis,
                        onStopAnalysis = viewModel::stopAnalysis,
                        onSelectFilter = viewModel::selectCommitteeFilter,
                        onRunCommittee = viewModel::runCommittee13Legends,
                        onRefreshNews = viewModel::refreshNews,
                        onChangeDepth = viewModel::setAnalysisDepth,
                        onChangeCriteria = viewModel::updateCriteria,
                        onGeneratePdf = { viewModel.generateAnalysisPdfFile(context) },
                        onPostMessage = viewModel::postMessage
                    )
                }
            }
        }
    }
}
