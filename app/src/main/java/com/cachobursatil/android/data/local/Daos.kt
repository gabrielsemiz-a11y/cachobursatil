package com.cachobursatil.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

@Dao
interface PortfolioDao {

    @Query("SELECT * FROM portafolios ORDER BY id ASC")
    fun observePortfolios(): Flow<List<PortfolioEntity>>

    @Query("SELECT * FROM portafolios ORDER BY id ASC")
    suspend fun getPortfoliosOnce(): List<PortfolioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolio(portfolio: PortfolioEntity): Long

    @Query("UPDATE portafolios SET nombre = :nombre, objetivo = :objetivo WHERE id = :portfolioId")
    suspend fun updatePortfolio(portfolioId: Long, nombre: String, objetivo: String)

    @Query("DELETE FROM portafolios WHERE id = :portfolioId")
    suspend fun deletePortfolioById(portfolioId: Long)

    @Query("SELECT * FROM cartera_saldos WHERE portfolio_id = :portfolioId")
    fun observeBalances(portfolioId: Long): Flow<List<BalanceEntity>>

    @Query("SELECT * FROM cartera_saldos WHERE portfolio_id = :portfolioId AND moneda = :moneda LIMIT 1")
    suspend fun getBalance(portfolioId: Long, moneda: String): BalanceEntity?

    @Query("SELECT * FROM cartera_saldos")
    suspend fun getAllBalancesOnce(): List<BalanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalance(balance: BalanceEntity)

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId ORDER BY tipo ASC, ticker ASC")
    fun observePositions(portfolioId: Long): Flow<List<PositionEntity>>

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId")
    suspend fun getPositionsOnce(portfolioId: Long): List<PositionEntity>

    @Query("SELECT * FROM posiciones")
    suspend fun getAllPositionsOnce(): List<PositionEntity>

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId AND ticker = :ticker AND moneda = :moneda LIMIT 1")
    suspend fun getPosition(portfolioId: Long, ticker: String, moneda: String): PositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosition(position: PositionEntity)

    @Query("DELETE FROM posiciones WHERE portfolio_id = :portfolioId AND ticker = :ticker AND moneda = :moneda")
    suspend fun deletePosition(portfolioId: Long, ticker: String, moneda: String)

    @Query("UPDATE posiciones SET ultimo_precio = :ultimoPrecio, actualizado_en = :actualizadoEn WHERE ticker = :ticker AND moneda = :moneda")
    suspend fun updateMarketPriceForTickerAndCurrency(
        ticker: String,
        moneda: String,
        ultimoPrecio: Double,
        actualizadoEn: String
    )

    @Query("SELECT * FROM operaciones WHERE portfolio_id = :portfolioId ORDER BY id DESC LIMIT 100")
    fun observeOperations(portfolioId: Long): Flow<List<OperationEntity>>

    @Query("SELECT * FROM operaciones ORDER BY id DESC")
    suspend fun getAllOperationsOnce(): List<OperationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOperation(operation: OperationEntity): Long

    @Query("SELECT * FROM cauciones WHERE portfolio_id = :portfolioId ORDER BY id DESC")
    fun observeCauciones(portfolioId: Long): Flow<List<CaucionEntity>>

    @Query("SELECT * FROM cauciones")
    suspend fun getAllCaucionesOnce(): List<CaucionEntity>

    @Query("SELECT * FROM cauciones WHERE estado = 'ACTIVA' AND fecha_vencimiento <= :todayArIso")
    suspend fun getExpiredActiveCauciones(todayArIso: String): List<CaucionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCaucion(caucion: CaucionEntity): Long

    @Query("SELECT * FROM cauciones WHERE id = :caucionId LIMIT 1")
    suspend fun getCaucionById(caucionId: Long): CaucionEntity?

    @Query("UPDATE cauciones SET estado = :estado WHERE id = :caucionId AND estado = 'ACTIVA'")
    suspend fun markCaucionStatusIfActive(caucionId: Long, estado: String): Int

    @Query("SELECT * FROM revisiones_cartera WHERE portfolio_id = :portfolioId ORDER BY id DESC LIMIT 10")
    fun observeReviews(portfolioId: Long): Flow<List<PortfolioReviewEntity>>

    @Query("SELECT * FROM revisiones_cartera ORDER BY id DESC")
    suspend fun getAllReviewsOnce(): List<PortfolioReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: PortfolioReviewEntity): Long

    @Query("UPDATE revisiones_cartera SET ejecutada = 1 WHERE id = :reviewId")
    suspend fun markReviewExecuted(reviewId: Long)

    @Query("DELETE FROM portafolios")
    suspend fun clearAllPortfolios()

    @Transaction
    suspend fun createPortfolioAtomic(
        nombre: String,
        objetivo: String,
        initialArs: Double,
        initialUsd: Double,
        nowIso: String
    ): Long {
        val cleanName = nombre.trim().ifBlank { "Cartera Nueva" }
        val pid = insertPortfolio(PortfolioEntity(nombre = cleanName, objetivo = objetivo, creadoEn = nowIso))
        upsertBalance(BalanceEntity(portfolioId = pid, moneda = "ARS", disponible = initialArs.coerceAtLeast(0.0), actualizadoEn = nowIso))
        upsertBalance(BalanceEntity(portfolioId = pid, moneda = "USD", disponible = initialUsd.coerceAtLeast(0.0), actualizadoEn = nowIso))
        return pid
    }

    @Transaction
    suspend fun deletePortfolioSafeAtomic(portfolioId: Long): Boolean {
        val all = getPortfoliosOnce()
        if (all.size <= 1) return false
        deletePortfolioById(portfolioId)
        return true
    }

    @Transaction
    suspend fun adjustBalanceAtomic(
        portfolioId: Long,
        moneda: String,
        newAmount: Double,
        mode: String, // FIJAR, APORTAR, RETIRAR
        nowIso: String
    ): Double {
        val cleanMoneda = moneda.trim().uppercase().ifBlank { "ARS" }
        val current = getBalance(portfolioId, cleanMoneda)?.disponible ?: 0.0
        val updated = when (mode.uppercase()) {
            "APORTAR" -> current + newAmount.coerceAtLeast(0.0)
            "RETIRAR" -> {
                if (newAmount > current + 1e-6) {
                    throw IllegalStateException("No podés retirar más que tu efectivo disponible.")
                }
                (current - newAmount).coerceAtLeast(0.0)
            }
            else -> newAmount.coerceAtLeast(0.0)
        }
        upsertBalance(BalanceEntity(portfolioId, cleanMoneda, updated, nowIso))
        insertOperation(
            OperationEntity(
                portfolioId = portfolioId,
                fecha = nowIso,
                ticker = cleanMoneda,
                tipo = "EFECTIVO",
                lado = "AJUSTE_SALDO",
                moneda = cleanMoneda,
                cantidad = 1.0,
                precioUnitario = newAmount,
                arancel = 0.0,
                totalNeto = updated,
                nota = "Ajuste de efectivo ($mode)"
            )
        )
        return updated
    }

    @Transaction
    suspend fun executeTradeAtomic(
        portfolioId: Long,
        ticker: String,
        tipo: String,
        lado: String,
        moneda: String,
        cantidad: Double,
        precioUnitario: Double,
        escalaVn: Int,
        arancelPct: Double,
        tir: Double,
        paridad: Double,
        fechaVencimiento: String,
        tipoAjuste: String,
        esquemaPago: String,
        legislacion: String,
        cuponAnual: Double,
        nowIso: String
    ): Double {
        val cleanTicker = ticker.trim().uppercase()
        val cleanTipo = tipo.trim().uppercase()
        val cleanLado = lado.trim().uppercase()
        val cleanMoneda = moneda.trim().uppercase()

        if (cleanTicker.isBlank()) throw IllegalArgumentException("Indicá un instrumento válido.")
        if (cantidad <= 0.0 || precioUnitario <= 0.0) throw IllegalArgumentException("Cantidad y precio deben ser mayores a cero.")

        val isFixedIncome = cleanTipo in setOf("BONO", "LETRA", "ON")
        val effectiveScale = if (isFixedIncome && escalaVn == 100) 100 else 1
        val unitFactor = if (effectiveScale == 100) 0.01 else 1.0
        val bruto = cantidad * precioUnitario * unitFactor
        val arancel = bruto * (arancelPct.coerceAtLeast(0.0) / 100.0)

        val currentBalance = getBalance(portfolioId, cleanMoneda)?.disponible ?: 0.0
        val existing = getPosition(portfolioId, cleanTicker, cleanMoneda)

        return if (cleanLado == "COMPRA") {
            val totalNeto = bruto + arancel
            if (currentBalance + 1e-6 < totalNeto) {
                throw IllegalStateException("Saldo insuficiente en $cleanMoneda para completar la compra.")
            }
            val newBalance = (currentBalance - totalNeto).coerceAtLeast(0.0)
            upsertBalance(BalanceEntity(portfolioId, cleanMoneda, newBalance, nowIso))

            // PPC incluye arancel prorrateado en la misma escala de precio unitario
            val effectivePriceWithFee = precioUnitario * (1.0 + arancelPct.coerceAtLeast(0.0) / 100.0)
            val newQty = (existing?.cantidad ?: 0.0) + cantidad
            val prevAvgNormalized = if (existing != null) {
                if (existing.escalaVn == effectiveScale) existing.precioPromedio
                else if (existing.escalaVn == 100 && effectiveScale == 1) existing.precioPromedio * 0.01
                else existing.precioPromedio * 100.0
            } else 0.0

            val newAvg = if (existing != null && existing.cantidad > 0.0) {
                ((existing.cantidad * prevAvgNormalized) + (cantidad * effectivePriceWithFee)) / newQty
            } else {
                effectivePriceWithFee
            }

            upsertPosition(
                PositionEntity(
                    portfolioId = portfolioId,
                    ticker = cleanTicker,
                    moneda = cleanMoneda,
                    tipo = cleanTipo,
                    cantidad = newQty,
                    precioPromedio = newAvg,
                    ultimoPrecio = precioUnitario,
                    escalaVn = effectiveScale,
                    tir = if (tir > 0.0) tir else (existing?.tir ?: 0.0),
                    paridad = if (paridad > 0.0) paridad else (existing?.paridad ?: 0.0),
                    fechaVencimiento = fechaVencimiento.ifBlank { existing?.fechaVencimiento ?: "" },
                    tipoAjuste = tipoAjuste.ifBlank { existing?.tipoAjuste ?: "" },
                    esquemaPago = esquemaPago.ifBlank { existing?.esquemaPago ?: "" },
                    legislacion = legislacion.ifBlank { existing?.legislacion ?: "" },
                    cuponAnual = if (cuponAnual > 0.0) cuponAnual else (existing?.cuponAnual ?: 0.0),
                    actualizadoEn = nowIso
                )
            )
            insertOperation(
                OperationEntity(
                    portfolioId = portfolioId,
                    fecha = nowIso,
                    ticker = cleanTicker,
                    tipo = cleanTipo,
                    lado = "COMPRA",
                    moneda = cleanMoneda,
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    arancel = arancel,
                    totalNeto = totalNeto,
                    nota = if (effectiveScale == 100) "Compra (precio c/100 VN)" else "Compra"
                )
            )
            totalNeto
        } else {
            if (existing == null || existing.cantidad + 1e-6 < cantidad) {
                throw IllegalStateException("No tenés cantidad suficiente de $cleanTicker en $cleanMoneda para vender.")
            }
            val totalNeto = (bruto - arancel).coerceAtLeast(0.0)
            val newBalance = currentBalance + totalNeto
            upsertBalance(BalanceEntity(portfolioId, cleanMoneda, newBalance, nowIso))

            val remaining = existing.cantidad - cantidad
            if (abs(remaining) <= 1e-6 || remaining <= 0.0) {
                deletePosition(portfolioId, cleanTicker, cleanMoneda)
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
                    tipo = cleanTipo,
                    lado = "VENTA",
                    moneda = cleanMoneda,
                    cantidad = cantidad,
                    precioUnitario = precioUnitario,
                    arancel = arancel,
                    totalNeto = totalNeto,
                    nota = "Venta"
                )
            )
            totalNeto
        }
    }

    @Transaction
    suspend fun createCaucionAtomic(
        portfolioId: Long,
        moneda: String,
        capital: Double,
        tna: Double,
        plazoDias: Int,
        interesEstimado: Double,
        arancelEstimado: Double,
        montoFinal: Double,
        fechaInicio: String,
        fechaVencimiento: String,
        nowIso: String
    ): Long {
        if (capital <= 0.0 || plazoDias <= 0 || tna <= 0.0) {
            throw IllegalArgumentException("Se requiere capital, plazo y tasa en vivo válidos.")
        }
        val cleanMoneda = moneda.trim().uppercase().ifBlank { "ARS" }
        val currentBalance = getBalance(portfolioId, cleanMoneda)?.disponible ?: 0.0
        if (currentBalance + 1e-6 < capital) {
            throw IllegalStateException("Saldo insuficiente en $cleanMoneda para colocar la caución.")
        }
        upsertBalance(BalanceEntity(portfolioId, cleanMoneda, (currentBalance - capital).coerceAtLeast(0.0), nowIso))
        val id = insertCaucion(
            CaucionEntity(
                portfolioId = portfolioId,
                moneda = cleanMoneda,
                capital = capital,
                tna = tna,
                plazoDias = plazoDias,
                interesEstimado = interesEstimado,
                arancelEstimado = arancelEstimado,
                montoFinal = montoFinal,
                fechaInicio = fechaInicio,
                fechaVencimiento = fechaVencimiento,
                estado = "ACTIVA"
            )
        )
        insertOperation(
            OperationEntity(
                portfolioId = portfolioId,
                fecha = nowIso,
                ticker = "CAUCION_${plazoDias}D",
                tipo = "CAUCION",
                lado = "CAUCION_ALTA",
                moneda = cleanMoneda,
                cantidad = 1.0,
                precioUnitario = capital,
                arancel = arancelEstimado,
                totalNeto = capital,
                nota = "Caución $plazoDias días · TNA $tna%"
            )
        )
        return id
    }

    @Transaction
    suspend fun liquidarCaucionAtomic(caucionId: Long, nowIso: String): Double {
        val caucion = getCaucionById(caucionId)
            ?: throw IllegalStateException("No se encontró la caución.")
        val updatedRows = markCaucionStatusIfActive(caucionId, "LIQUIDADA")
        if (updatedRows == 0) {
            throw IllegalStateException("La caución ya fue liquidada.")
        }
        val currentBalance = getBalance(caucion.portfolioId, caucion.moneda)?.disponible ?: 0.0
        upsertBalance(BalanceEntity(caucion.portfolioId, caucion.moneda, currentBalance + caucion.montoFinal, nowIso))
        insertOperation(
            OperationEntity(
                portfolioId = caucion.portfolioId,
                fecha = nowIso,
                ticker = "CAUCION_${caucion.plazoDias}D",
                tipo = "CAUCION",
                lado = "CAUCION_LIQ",
                moneda = caucion.moneda,
                cantidad = 1.0,
                precioUnitario = caucion.montoFinal,
                arancel = caucion.arancelEstimado,
                totalNeto = caucion.montoFinal,
                nota = "Liquidación de caución"
            )
        )
        return caucion.montoFinal
    }

    @Transaction
    suspend fun settleExpiredCaucionesAtomic(todayArIso: String, nowIso: String): Int {
        val expired = getExpiredActiveCauciones(todayArIso)
        var settledCount = 0
        expired.forEach { caucion ->
            val rows = markCaucionStatusIfActive(caucion.id, "LIQUIDADA")
            if (rows > 0) {
                val currentBalance = getBalance(caucion.portfolioId, caucion.moneda)?.disponible ?: 0.0
                upsertBalance(BalanceEntity(caucion.portfolioId, caucion.moneda, currentBalance + caucion.montoFinal, nowIso))
                insertOperation(
                    OperationEntity(
                        portfolioId = caucion.portfolioId,
                        fecha = nowIso,
                        ticker = "CAUCION_${caucion.plazoDias}D",
                        tipo = "CAUCION",
                        lado = "CAUCION_LIQ",
                        moneda = caucion.moneda,
                        cantidad = 1.0,
                        precioUnitario = caucion.montoFinal,
                        arancel = caucion.arancelEstimado,
                        totalNeto = caucion.montoFinal,
                        nota = "Acreditación automática al vencimiento"
                    )
                )
                settledCount++
            }
        }
        return settledCount
    }
}

@Dao
interface MarketExtrasDao {

    @Query("SELECT * FROM alertas_precio ORDER BY activa DESC, id DESC")
    fun observeAlerts(): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM alertas_precio")
    suspend fun getAllAlertsOnce(): List<PriceAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: PriceAlertEntity): Long

    @Query("DELETE FROM alertas_precio WHERE id = :alertId")
    suspend fun deleteAlert(alertId: Long)

    @Query("DELETE FROM alertas_precio")
    suspend fun clearAllAlerts()

    @Query("SELECT * FROM activos_personalizados ORDER BY ticker ASC")
    fun observeCustomAssets(): Flow<List<CustomAssetEntity>>

    @Query("SELECT * FROM activos_personalizados")
    suspend fun getAllCustomAssetsOnce(): List<CustomAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomAsset(asset: CustomAssetEntity)

    @Query("DELETE FROM activos_personalizados")
    suspend fun clearAllCustomAssets()

    @Query("SELECT * FROM noticias_mercado ORDER BY publicada_en DESC LIMIT 60")
    fun observeRecentNews(): Flow<List<NewsItemEntity>>

    @Query("SELECT * FROM noticias_mercado WHERE activos_csv LIKE '%' || :ticker || '%' ORDER BY publicada_en DESC LIMIT 20")
    suspend fun getNewsForTicker(ticker: String): List<NewsItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNews(items: List<NewsItemEntity>)

    @Query("DELETE FROM noticias_mercado WHERE publicada_en < :minIsoDate")
    suspend fun pruneOldNews(minIsoDate: String)
}
