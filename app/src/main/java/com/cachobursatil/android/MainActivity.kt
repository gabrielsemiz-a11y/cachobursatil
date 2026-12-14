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
                        database = app.database,
                        securePrefs = app.securePrefs,
                        marketApiClient = app.marketApiClient,
                        yahooFinanceClient = app.yahooFinanceClient,
                        newsApiClient = app.newsApiClient,
                        cloudAiClient = app.cloudAiClient,
                        pcSyncClient = app.pcSyncClient,
                        connectionTester = app.connectionTester
                    )
                )
                CachoApp(viewModel = vm)
            }
        }
    }
}
