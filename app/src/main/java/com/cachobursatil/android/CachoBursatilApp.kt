package com.cachobursatil.android

import android.app.Application
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.ConnectionTester
import com.cachobursatil.android.data.remote.LocalLlmManager
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.data.remote.PcSyncClient
import com.cachobursatil.android.data.remote.YahooFinanceClient
import com.cachobursatil.android.data.security.SecurePrefsStore
import com.cachobursatil.android.domain.engine.AnalysisOrchestrator
import com.cachobursatil.android.domain.engine.BackupManager
import com.cachobursatil.android.domain.engine.CommitteeEngine
import com.cachobursatil.android.domain.engine.LegendsKnowledgeBase
import com.cachobursatil.android.domain.engine.MacroContextEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class CachoBursatilApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val sharedHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val database: CachoDatabase by lazy { CachoDatabase.getInstance(this) }
    val securePrefs: SecurePrefsStore by lazy { SecurePrefsStore(this) }
    val legendsKnowledgeBase: LegendsKnowledgeBase by lazy { LegendsKnowledgeBase(this) }
    val macroContextEngine: MacroContextEngine by lazy { MacroContextEngine(this, sharedHttpClient) }

    val marketApiClient: MarketApiClient by lazy { MarketApiClient(sharedHttpClient) }
    val yahooFinanceClient: YahooFinanceClient by lazy { YahooFinanceClient(sharedHttpClient) }
    val newsApiClient: NewsApiClient by lazy { NewsApiClient(sharedHttpClient) }
    val localLlmManager: LocalLlmManager by lazy { LocalLlmManager(this, sharedHttpClient) }
    val cloudAiClient: CloudAiClient by lazy { CloudAiClient(sharedHttpClient, securePrefs, localLlmManager) }
    val committeeEngine: CommitteeEngine by lazy { CommitteeEngine(cloudAiClient, legendsKnowledgeBase) }
    val analysisOrchestrator: AnalysisOrchestrator by lazy {
        AnalysisOrchestrator(
            yahooFinanceClient = yahooFinanceClient,
            marketApiClient = marketApiClient,
            newsApiClient = newsApiClient,
            cloudAiClient = cloudAiClient,
            committeeEngine = committeeEngine,
            legendsKnowledgeBase = legendsKnowledgeBase,
            macroContextEngine = macroContextEngine
        )
    }
    val connectionTester: ConnectionTester by lazy { ConnectionTester(sharedHttpClient, securePrefs, localLlmManager) }
    val pcSyncClient: PcSyncClient by lazy { PcSyncClient() }
    val backupManager: BackupManager by lazy { BackupManager(database) }
}
