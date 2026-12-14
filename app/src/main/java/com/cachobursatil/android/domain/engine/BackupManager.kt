package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.CustomAssetEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.local.PriceAlertEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable
data class CachoBackupPayload(
    val version: Int = 3,
    val exportedAt: String,
    val portfolios: List<PortfolioEntity>,
    val balances: List<PortfolioBalanceEntity>,
    val positions: List<PositionEntity>,
    val cauciones: List<CaucionEntity>,
    val alerts: List<PriceAlertEntity>,
    val customAssets: List<CustomAssetEntity>
)

object BackupManager {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    /** Exporta solo datos de cartera (NUNCA exporta claves API ni credenciales). */
    suspend fun exportJson(db: CachoDatabase): String {
        val pDao = db.portfolioDao()
        val payload = CachoBackupPayload(
            exportedAt = Instant.now().toString(),
            portfolios = pDao.getAllPortfoliosOnce(),
            balances = pDao.getAllBalancesOnce(),
            positions = pDao.getAllPositionsOnce(),
            cauciones = pDao.getAllCaucionesOnce(),
            alerts = db.alertsDao().getAllAlertsOnce(),
            customAssets = db.customCatalogDao().getAllCustomAssetsOnce()
        )
        return json.encodeToString(payload)
    }

    suspend fun importJson(db: CachoDatabase, rawJson: String): Int {
        val payload = json.decodeFromString<CachoBackupPayload>(rawJson)
        val pDao = db.portfolioDao()
        payload.portfolios.forEach { pDao.insertPortfolio(it) }
        payload.balances.forEach { pDao.upsertBalance(it) }
        payload.positions.forEach { pDao.upsertPosition(it) }
        payload.cauciones.forEach { pDao.insertCaucion(it) }
        payload.alerts.forEach { db.alertsDao().insertAlert(it) }
        payload.customAssets.forEach { db.customCatalogDao().upsertCustomAsset(it) }
        return payload.portfolios.size + payload.positions.size + payload.cauciones.size
    }
}
