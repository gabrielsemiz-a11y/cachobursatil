package com.cachobursatil.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PortfolioDao {
    @Query("SELECT * FROM portafolios ORDER BY id ASC")
    fun observePortfolios(): Flow<List<PortfolioEntity>>

    @Query("SELECT * FROM portafolios ORDER BY id ASC")
    suspend fun getAllPortfoliosOnce(): List<PortfolioEntity>

    @Query("SELECT COUNT(*) FROM portafolios")
    suspend fun countPortfolios(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolio(portfolio: PortfolioEntity): Long

    @Query("SELECT * FROM cartera_saldos WHERE portfolio_id = :portfolioId")
    fun observeBalances(portfolioId: Long): Flow<List<PortfolioBalanceEntity>>

    @Query("SELECT * FROM cartera_saldos")
    suspend fun getAllBalancesOnce(): List<PortfolioBalanceEntity>

    @Query("SELECT * FROM cartera_saldos WHERE portfolio_id = :portfolioId AND moneda = :moneda LIMIT 1")
    suspend fun getBalance(portfolioId: Long, moneda: String): PortfolioBalanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalance(balance: PortfolioBalanceEntity)

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId ORDER BY tipo_activo, ticker")
    fun observePositions(portfolioId: Long): Flow<List<PositionEntity>>

    @Query("SELECT * FROM posiciones")
    suspend fun getAllPositionsOnce(): List<PositionEntity>

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId ORDER BY tipo_activo, ticker")
    suspend fun getPositionsOnce(portfolioId: Long): List<PositionEntity>

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId AND ticker = :ticker LIMIT 1")
    suspend fun getPosition(portfolioId: Long, ticker: String): PositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosition(position: PositionEntity)

    @Query("DELETE FROM posiciones WHERE portfolio_id = :portfolioId AND ticker = :ticker")
    suspend fun deletePosition(portfolioId: Long, ticker: String)

    @Query("UPDATE posiciones SET ultimo_precio = :ultimoPrecio, actualizado_en = :nowIso WHERE ticker = :ticker")
    suspend fun updateMarketPriceForTicker(ticker: String, ultimoPrecio: Double, nowIso: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOperation(operation: OperationEntity): Long

    @Query("SELECT * FROM cauciones WHERE portfolio_id = :portfolioId ORDER BY id DESC")
    fun observeCauciones(portfolioId: Long): Flow<List<CaucionEntity>>

    @Query("SELECT * FROM cauciones")
    suspend fun getAllCaucionesOnce(): List<CaucionEntity>

    @Query("SELECT * FROM cauciones WHERE id = :caucionId LIMIT 1")
    suspend fun getCaucionById(caucionId: Long): CaucionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCaucion(caucion: CaucionEntity): Long

    @Query("UPDATE cauciones SET estado = 'LIQUIDADA' WHERE id = :caucionId AND estado = 'ACTIVA'")
    suspend fun markCaucionLiquidada(caucionId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: PortfolioReviewEntity): Long

    @Query("SELECT * FROM revisiones_cartera WHERE portfolio_id = :portfolioId ORDER BY id DESC LIMIT 10")
    fun observeReviews(portfolioId: Long): Flow<List<PortfolioReviewEntity>>

    @Transaction
    suspend fun executeTradeAtomic(
        portfolioId: Long,
        ticker: String,
        tipoActivo: String,
        lado: String,
        cantidad: Double,
        precioUnitario: Double,
        moneda: String,
        feePct: Double,
        tir: Double?,
        paridad: Double?,
        nowIso: String
    ): Double {
        val cleanTicker = ticker.trim().uppercase()
        val cleanLado = lado.trim().uppercase()
        val cleanMoneda = moneda.trim().uppercase()
        val cleanTipo = tipoActivo.trim().uppercase()
        if (cleanTicker.isEmpty()) throw IllegalArgumentException("Ingresá un ticker válido")
        if (cantidad <= 0.0 || precioUnitario <= 0.0) {
            throw IllegalArgumentException("Cantidad y precio deben ser mayores a cero")
        }

        val isFixedIncome = cleanTipo == "BONO" || cleanTipo == "LETRA" || cleanTipo == "ON"
        val unitFactor = if (isFixedIncome && precioUnitario > 5.0) 0.01 else 1.0
        val bruto = cantidad * precioUnitario * unitFactor
        val arancel = bruto * (feePct.coerceAtLeast(0.0) / 100.0)
        val currentBalance = getBalance(portfolioId, cleanMoneda)?.disponible ?: 0.0
        val existing = getPosition(portfolioId, cleanTicker)

        if (cleanLado == "COMPRA") {
            val totalNeto = bruto + arancel
            if (currentBalance < totalNeto) {
                throw IllegalStateException("Saldo insuficiente en $cleanMoneda (necesitás ${String.format("%,.0f", totalNeto)})")
            }
            upsertBalance(
                PortfolioBalanceEntity(
                    portfolioId = portfolioId,
                    moneda = cleanMoneda,
                    disponible = (currentBalance - totalNeto).coerceAtLeast(0.0),
                    actualizadoEn = nowIso
                )
            )
            val prevQty = existing?.cantidad ?: 0.0
            val prevAvg = existing?.precioPromedio ?: 0.0
            val newQty = prevQty + cantidad
            val newAvg = if (newQty > 0.0) ((prevQty * prevAvg) + (cantidad * precioUnitario)) / newQty else precioUnitario
            upsertPosition(
                PositionEntity(
                    portfolioId = portfolioId,
                    ticker = cleanTicker,
                    tipoActivo = cleanTipo,
                    moneda = cleanMoneda,
                    cantidad = newQty,
                    precioPromedio = newAvg,
                    ultimoPrecio = precioUnitario,
                    tir = tir ?: existing?.tir,
                    paridad = paridad ?: existing?.paridad,
                    actualizadoEn = nowIso
                )
            )
            insertOperation(
                OperationEntity(
                    portfolioId = portfolioId,
                    fecha = nowIso,
                    ticker = cleanTicker,
                    tipoActivo = cleanTipo,
                    lado = "COMPRA",
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    arancel = arancel,
                    totalNeto = totalNeto,
                    moneda = cleanMoneda
                )
            )
            return totalNeto
        } else if (cleanLado == "VENTA") {
            if (existing == null || existing.cantidad < cantidad) {
                throw IllegalStateException("No tenés suficientes nominales de $cleanTicker para vender")
            }
            val totalNeto = (bruto - arancel).coerceAtLeast(0.0)
            upsertBalance(
                PortfolioBalanceEntity(
                    portfolioId = portfolioId,
                    moneda = cleanMoneda,
                    disponible = currentBalance + totalNeto,
                    actualizadoEn = nowIso
                )
            )
            val remaining = existing.cantidad - cantidad
            if (remaining <= 0.0001) {
                deletePosition(portfolioId, cleanTicker)
            } else {
                upsertPosition(
                    existing.copy(
                        cantidad = remaining,
                        ultimoPrecio = precioUnitario,
                        actualizadoEn = nowIso
                    )
                )
            }
            insertOperation(
                OperationEntity(
                    portfolioId = portfolioId,
                    fecha = nowIso,
                    ticker = cleanTicker,
                    tipoActivo = existing.tipoActivo,
                    lado = "VENTA",
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    arancel = arancel,
                    totalNeto = totalNeto,
                    moneda = cleanMoneda
                )
            )
            return totalNeto
        } else {
            throw IllegalArgumentException("Operación inválida: $cleanLado")
        }
    }

    @Transaction
    suspend fun createCaucionAtomic(
        portfolioId: Long,
        moneda: String,
        capital: Double,
        tna: Double,
        plazoDias: Int,
        fechaInicio: String,
        fechaVencimiento: String,
        montoFinal: Double,
        nowIso: String
    ): Long {
        if (capital <= 0.0) throw IllegalArgumentException("El capital debe ser mayor a cero")
        if (tna <= 0.0) throw IllegalArgumentException("Ingresá una TNA mayor a 0%")
        val current = getBalance(portfolioId, moneda)?.disponible ?: 0.0
        if (current < capital) {
            throw IllegalStateException("Saldo insuficiente en $moneda")
        }
        upsertBalance(
            PortfolioBalanceEntity(
                portfolioId = portfolioId,
                moneda = moneda,
                disponible = (current - capital).coerceAtLeast(0.0),
                actualizadoEn = nowIso
            )
        )
        return insertCaucion(
            CaucionEntity(
                portfolioId = portfolioId,
                moneda = moneda,
                capital = capital,
                tna = tna,
                plazoDias = plazoDias,
                fechaInicio = fechaInicio,
                fechaVencimiento = fechaVencimiento,
                montoFinal = montoFinal,
                estado = "ACTIVA"
            )
        )
    }

    @Transaction
    suspend fun liquidarCaucionAtomic(caucionId: Long, nowIso: String): Double {
        val caucion = getCaucionById(caucionId)
            ?: throw IllegalArgumentException("Caución no encontrada")
        if (caucion.estado != "ACTIVA") {
            throw IllegalStateException("La caución ya fue liquidada")
        }
        val updated = markCaucionLiquidada(caucionId)
        if (updated == 0) {
            throw IllegalStateException("No se pudo liquidar la caución")
        }
        val current = getBalance(caucion.portfolioId, caucion.moneda)?.disponible ?: 0.0
        upsertBalance(
            PortfolioBalanceEntity(
                portfolioId = caucion.portfolioId,
                moneda = caucion.moneda,
                disponible = current + caucion.montoFinal,
                actualizadoEn = nowIso
            )
        )
        return caucion.montoFinal
    }
}

@Dao
interface AlertsDao {
    @Query("SELECT * FROM alertas_precio ORDER BY id DESC")
    fun observeAlerts(): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM alertas_precio ORDER BY id DESC")
    suspend fun getAllAlertsOnce(): List<PriceAlertEntity>

    @Query("SELECT * FROM alertas_precio WHERE ticker = :ticker LIMIT 1")
    suspend fun getAlertByTicker(ticker: String): PriceAlertEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: PriceAlertEntity): Long

    @Query("DELETE FROM alertas_precio WHERE id = :alertId")
    suspend fun deleteAlert(alertId: Long)
}

@Dao
interface CustomCatalogDao {
    @Query("SELECT * FROM catalogo_custom ORDER BY creado_en DESC")
    fun observeCustomAssets(): Flow<List<CustomAssetEntity>>

    @Query("SELECT * FROM catalogo_custom")
    suspend fun getAllCustomAssetsOnce(): List<CustomAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomAsset(asset: CustomAssetEntity)

    @Query("DELETE FROM catalogo_custom WHERE ticker = :ticker")
    suspend fun deleteCustomAsset(ticker: String)
}

@Dao
interface NewsDao {
    @Query("SELECT * FROM noticias_rag ORDER BY publicada_en DESC LIMIT 40")
    fun observeRecentNews(): Flow<List<NewsRagEntity>>

    @Query("SELECT * FROM noticias_rag WHERE titulo LIKE '%' || :query || '%' OR hecho_clave LIKE '%' || :query || '%' ORDER BY publicada_en DESC LIMIT 12")
    suspend fun searchNews(query: String): List<NewsRagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewsBatch(items: List<NewsRagEntity>)

    @Query("DELETE FROM noticias_rag WHERE publicada_en < :cutoffIso")
    suspend fun deleteOlderThan(cutoffIso: String)
}
