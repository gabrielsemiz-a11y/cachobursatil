package com.cachobursatil.android

import android.app.Application
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.ConnectionTester
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.PcSyncClient
import com.cachobursatil.android.data.remote.YahooFinanceClient
import com.cachobursatil.android.data.security.SecurePrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CachoBursatilApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var securePrefs: SecurePrefsStore
        private set

    lateinit var database: CachoDatabase
        private set

    lateinit var marketApiClient: MarketApiClient
        private set

    lateinit var yahooFinanceClient: YahooFinanceClient
        private set

    lateinit var newsApiClient: NewsApiClient
        private set

    lateinit var cloudAiClient: CloudAiClient
        private set

    lateinit var pcSyncClient: PcSyncClient
        private set

    lateinit var connectionTester: ConnectionTester
        private set

    override fun onCreate() {
        super.onCreate()
        securePrefs = SecurePrefsStore(this)
        database = CachoDatabase.getInstance(this)
        marketApiClient = MarketApiClient()
        yahooFinanceClient = YahooFinanceClient()
        newsApiClient = NewsApiClient()
        cloudAiClient = CloudAiClient()
        pcSyncClient = PcSyncClient()
        connectionTester = ConnectionTester()

        applicationScope.launch {
            database.ensureDefaultPortfolio()
        }
    }
}
