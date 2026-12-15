package com.cachobursatil.android.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import com.cachobursatil.android.ui.screens.AjustesScreen
import com.cachobursatil.android.ui.screens.AnalisisScreen
import com.cachobursatil.android.ui.screens.AuditoriaScreen
import com.cachobursatil.android.ui.screens.CarterasScreen
import com.cachobursatil.android.ui.screens.MercadoScreen
import com.cachobursatil.android.ui.theme.CanvasDark
import com.cachobursatil.android.ui.theme.CardDark
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.BottomTab
import com.cachobursatil.android.ui.viewmodel.MainViewModel
import java.io.File

@Composable
fun CachoApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = state.tabHistory.isNotEmpty()) {
        viewModel.navigateBackTab()
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.previewRestoreFromUri(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportPortfolioCsvToUri(uri)
    }

    val importLocalModelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLocalModelFromUri(uri)
    }

    Scaffold(
        containerColor = CanvasDark,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                BottomTab.entries.forEach { tab ->
                    val selected = state.activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = tabIcon(tab),
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldGain,
                            selectedTextColor = EmeraldGain,
                            indicatorColor = EmeraldGain.copy(alpha = 0.16f),
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.activeTab) {
                BottomTab.MERCADO -> MercadoScreen(
                    state = state,
                    onSelectCategory = viewModel::selectCategory,
                    onSearchChange = viewModel::updateMarketSearch,
                    onRefreshMarket = { viewModel.refreshMarket() },
                    onRefreshRadar = viewModel::refreshRadarOpportunities,
                    onOpenAnalysis = { ticker -> viewModel.openAnalysisFor(ticker) },
                    onQuickBuy = { prefill -> viewModel.prefillTrade(prefill, navigateToCarteras = true) },
                    onCreateAlert = viewModel::createPriceAlert,
                    onDeleteAlert = viewModel::deletePriceAlert,
                    onAddCustomAsset = viewModel::addCustomAsset
                )

                BottomTab.CARTERAS -> CarterasScreen(
                    state = state,
                    onSelectHorizon = viewModel::selectHorizon,
                    onSelectPortfolio = viewModel::selectPortfolio,
                    onCreatePortfolio = viewModel::createPortfolio,
                    onDeletePortfolio = viewModel::deletePortfolio,
                    onAdjustBalance = viewModel::adjustBalance,
                    onExecuteTrade = viewModel::executeTrade,
                    onClearTradePrefill = viewModel::clearTradePrefill,
                    onLookupTradeQuote = viewModel::lookupQuoteForTrade,
                    onCreateCaucion = viewModel::createCaucion,
                    onLiquidateCaucion = viewModel::liquidateCaucion,
                    onQuickDecision = viewModel::runQuickDecisionInPortfolio,
                    onOpenAnalysis = { ticker -> viewModel.openAnalysisFor(ticker) },
                    onExportCsv = { exportCsvLauncher.launch("cacho_cartera.csv") }
                )

                BottomTab.AUDITORIA -> AuditoriaScreen(
                    state = state,
                    onExecuteRecommendation = viewModel::executeAuditRecommendation,
                    onOpenAnalysis = { ticker -> viewModel.openAnalysisFor(ticker) },
                    onGoToCarteras = { viewModel.selectTab(BottomTab.CARTERAS) }
                )

                BottomTab.ANALISIS -> AnalisisScreen(
                    state = state,
                    onRunAnalysis = { ticker -> viewModel.runAnalysis(ticker) },
                    onChangeRange = viewModel::changeAnalysisRange,
                    onQuickBuy = { prefill -> viewModel.prefillTrade(prefill, navigateToCarteras = true) },
                    onCreateAlert = viewModel::createPriceAlert,
                    onSharePdf = {
                        val file = viewModel.generateAnalysisPdfFile()
                        if (file != null) {
                            sharePdfFile(context, file)
                        }
                    }
                )

                BottomTab.AJUSTES -> AjustesScreen(
                    state = state,
                    onSelectProvider = viewModel::setActiveProvider,
                    onToggleLocalOnly = viewModel::setLocalOnlyMode,
                    onSaveApiKey = viewModel::saveApiKey,
                    onClearApiKey = viewModel::clearApiKey,
                    onTestProvider = viewModel::testProviderAndFetchFreeModels,
                    onSelectModel = viewModel::selectModelForProvider,
                    onStartLocalDownload = viewModel::startLocalModelDownload,
                    onCancelLocalDownload = viewModel::cancelLocalModelDownload,
                    onDeleteLocalModel = viewModel::deleteInstalledLocalModel,
                    onImportLocalModel = { importLocalModelLauncher.launch(arrayOf("*/*")) },
                    onSaveMarketParams = viewModel::saveMarketParams,
                    onRunDiagnostics = viewModel::runConnectionDiagnostics,
                    onTestPcSync = viewModel::testPcSync,
                    onExportBackup = { exportBackupLauncher.launch("cacho_respaldo.json") },
                    onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    onConfirmRestore = viewModel::confirmRestoreBackup,
                    onCancelRestore = viewModel::cancelRestorePreview,
                    onExportCsv = { exportCsvLauncher.launch("cacho_cartera.csv") }
                )
            }
        }
    }
}

private fun tabIcon(tab: BottomTab): ImageVector = when (tab) {
    BottomTab.MERCADO -> Icons.Rounded.ShowChart
    BottomTab.CARTERAS -> Icons.Rounded.AccountBalanceWallet
    BottomTab.AUDITORIA -> Icons.Rounded.FactCheck
    BottomTab.ANALISIS -> Icons.Rounded.Analytics
    BottomTab.AJUSTES -> Icons.Rounded.Settings
}

private fun sharePdfFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Informe Cacho Bursátil")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartir informe PDF"))
    }
}
