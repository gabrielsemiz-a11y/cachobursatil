package com.cachobursatil.android.domain.engine

import androidx.room.withTransaction
import com.cachobursatil.android.data.local.BalanceEntity
import com.cachobursatil.android.data.local.CachoDatabase
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.CustomAssetEntity
import com.cachobursatil.android.data.local.OperationEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PortfolioReviewEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.local.PriceAlertEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable
data class CachoBackupPayload(
    val version: Int = 4,
    val exportedAt: String = Instant.now().toString(),
    val portfolios: List<PortfolioEntity> = emptyList(),
    val balances: List<BalanceEntity> = emptyList(),
    val positions: List<PositionEntity> = emptyList(),
    val cauciones: List<CaucionEntity> = emptyList(),
    val operations: List<OperationEntity> = emptyList(),
    val alerts: List<PriceAlertEntity> = emptyList(),
    val customAssets: List<CustomAssetEntity> = emptyList(),
    val reviews: List<PortfolioReviewEntity> = emptyList()
)

data class BackupPreview(
    val portfolioCount: Int,
    val positionCount: Int,
    val caucionCount: Int,
    val alertCount: Int,
    val payload: CachoBackupPayload
)

class BackupManager(private val database: CachoDatabase) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun exportBackupJson(): String {
        val pDao = database.portfolioDao()
        val mDao = database.marketExtrasDao()
        // NUNCA incluye claves API ni credenciales de SecurePrefsStore
        val payload = CachoBackupPayload(
            version = 4,
            exportedAt = Instant.now().toString(),
            portfolios = pDao.getPortfoliosOnce(),
            balances = pDao.getAllBalancesOnce(),
            positions = pDao.getAllPositionsOnce(),
            cauciones = pDao.getAllCaucionesOnce(),
            operations = pDao.getAllOperationsOnce(),
            alerts = mDao.getAllAlertsOnce(),
            customAssets = mDao.getAllCustomAssetsOnce(),
            reviews = pDao.getAllReviewsOnce()
        )
        return json.encodeToString(payload)
    }

    fun validateAndPreview(rawJson: String): Result<BackupPreview> = runCatching {
        if (rawJson.length > 10 * 1024 * 1024) {
            throw IllegalArgumentException("El archivo de respaldo es demasiado grande.")
        }
        val payload = json.decodeFromString<CachoBackupPayload>(rawJson)
        if (payload.version !in 1..4) {
            throw IllegalArgumentException("Versión de respaldo no compatible.")
        }
        if (payload.portfolios.isEmpty()) {
            throw IllegalArgumentException("El archivo no contiene carteras válidas.")
        }
        val validIds = payload.portfolios.map { it.id }.toSet()
        if (payload.balances.any { it.portfolioId !in validIds || !it.disponible.isFinite() || it.disponible < 0.0 }) {
            throw IllegalArgumentException("Saldos inconsistentes en el archivo de respaldo.")
        }
        if (payload.positions.any { it.portfolioId !in validIds || !it.cantidad.isFinite() || it.cantidad < 0.0 }) {
            throw IllegalArgumentException("Posiciones inconsistentes en el archivo de respaldo.")
        }
        BackupPreview(
            portfolioCount = payload.portfolios.size,
            positionCount = payload.positions.size,
            caucionCount = payload.cauciones.size,
            alertCount = payload.alerts.size,
            payload = payload
        )
    }

    suspend fun restoreAtomic(payload: CachoBackupPayload) {
        val pDao = database.portfolioDao()
        val mDao = database.marketExtrasDao()
        database.withTransaction {
            pDao.clearAllPortfolios()
            mDao.clearAllAlerts()
            mDao.clearAllCustomAssets()

            payload.portfolios.forEach { pDao.insertPortfolio(it) }
            payload.balances.forEach { pDao.upsertBalance(it) }
            payload.positions.forEach { pDao.upsertPosition(it) }
            payload.cauciones.forEach { pDao.insertCaucion(it) }
            payload.operations.forEach { pDao.insertOperation(it) }
            payload.reviews.forEach { pDao.insertReview(it) }
            payload.alerts.forEach { mDao.insertAlert(it) }
            payload.customAssets.forEach { mDao.upsertCustomAsset(it) }
        }
    }
}

object CsvExporter {
    fun buildPortfolioCsv(
        portfolioName: String,
        valuation: PortfolioValuationSummary,
        cauciones: List<CaucionEntity>
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM UTF-8 para Excel es-AR
        sb.appendLine("Cartera;${safeCell(portfolioName)}")
        sb.appendLine("Efectivo ARS;${Formatters.ars(valuation.cashArs)};Efectivo USD;${Formatters.usd(valuation.cashUsd)}")
        sb.appendLine()
        sb.appendLine("Instrumento;Tipo;Moneda;Cantidad;Precio Promedio;Último Precio;Valuación;Rendimiento")
        valuation.positions.forEach { pv ->
            val p = pv.position
            val pnlStr = pv.pnlPct?.let { Formatters.pct(it, true) } ?: "Renta Fija"
            sb.appendLine(
                listOf(
                    safeCell(p.ticker),
                    safeCell(p.tipo),
                    safeCell(p.moneda),
                    Formatters.quantity(p.cantidad),
                    Formatters.money(p.precioPromedio, p.moneda),
                    Formatters.money(p.ultimoPrecio, p.moneda),
                    Formatters.money(pv.marketValueNative, p.moneda),
                    pnlStr
                ).joinToString(";")
            )
        }
        if (cauciones.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Cauciones;Moneda;Capital;TNA %;Plazo Días;Vencimiento;Monto Final;Estado")
            cauciones.forEach { c ->
                sb.appendLine(
                    listOf(
                        "Caución",
                        safeCell(c.moneda),
                        Formatters.money(c.capital, c.moneda),
                        Formatters.pct(c.tna, false),
                        c.plazoDias.toString(),
                        safeCell(c.fechaVencimiento),
                        Formatters.money(c.montoFinal, c.moneda),
                        safeCell(c.estado)
                    ).joinToString(";")
                )
            }
        }
        return sb.toString()
    }

    private fun safeCell(raw: String): String {
        val trimmed = raw.replace("\n", " ").replace("\r", " ").replace(";", ",")
        return if (trimmed.startsWith("=") || trimmed.startsWith("+") || trimmed.startsWith("-") || trimmed.startsWith("@")) {
            "'$trimmed"
        } else trimmed
    }
}
