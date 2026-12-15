package com.cachobursatil.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cachobursatil.android.ui.navigation.CachoApp
import com.cachobursatil.android.ui.theme.CachoBursatilTheme
import com.cachobursatil.android.ui.viewmodel.MainViewModel
import com.cachobursatil.android.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CachoBursatilApp
        setContent {
            CachoBursatilTheme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModelFactory(
                        appContext = app,
                        database = app.database,
                        securePrefs = app.securePrefs,
                        marketApiClient = app.marketApiClient,
                        yahooFinanceClient = app.yahooFinanceClient,
                        newsApiClient = app.newsApiClient,
                        localLlmManager = app.localLlmManager,
                        cloudAiClient = app.cloudAiClient,
                        analysisOrchestrator = app.analysisOrchestrator,
                        legendsKnowledgeBase = app.legendsKnowledgeBase,
                        macroContextEngine = app.macroContextEngine,
                        pcSyncClient = app.pcSyncClient,
                        connectionTester = app.connectionTester,
                        backupManager = app.backupManager
                    )
                )
                CachoApp(viewModel = vm)
            }
        }
    }
}
