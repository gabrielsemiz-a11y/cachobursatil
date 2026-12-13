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

    @Query("SELECT COUNT(*) FROM portafolios")
    suspend fun countPortfolios(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolio(portfolio: PortfolioEntity): Long

    @Query("SELECT * FROM cartera_saldos WHERE portfolio_id = :portfolioId")
    fun observeBalances(portfolioId: Long): Flow<List<PortfolioBalanceEntity>>

    @Query("SELECT * FROM cartera_saldos WHERE portfolio_id = :portfolioId AND moneda = :moneda LIMIT 1")
    suspend fun getBalance(portfolioId: Long, moneda: String): PortfolioBalanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBalance(balance: PortfolioBalanceEntity)

    @Query("SELECT * FROM posiciones WHERE portfolio_id = :portfolioId ORDER BY tipo_activo, ticker")
    fun observePositions(portfolioId: Long): Flow<List<PositionEntity>>

    @Query("SELECT * FROM cauciones WHERE portfolio_id = :portfolioId ORDER BY id DESC")
    fun observeCauciones(portfolioId: Long): Flow<List<CaucionEntity>>

    @Query("SELECT * FROM cauciones WHERE id = :caucionId LIMIT 1")
    suspend fun getCaucionById(caucionId: Long): CaucionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCaucion(caucion: CaucionEntity): Long

    @Query("UPDATE cauciones SET estado = 'LIQUIDADA' WHERE id = :caucionId AND estado = 'ACTIVA'")
    suspend fun markCaucionLiquidada(caucionId: Long): Int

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
    ): Result<Long> {
        if (capital <= 0.0) return Result.failure(IllegalArgumentException("El capital debe ser mayor a cero"))
        val current = getBalance(portfolioId, moneda)?.disponible ?: 0.0
        if (current < capital) {
            return Result.failure(IllegalStateException("Saldo insuficiente en $moneda"))
        }
        upsertBalance(
            PortfolioBalanceEntity(
                portfolioId = portfolioId,
                moneda = moneda,
                disponible = (current - capital).coerceAtLeast(0.0),
                actualizadoEn = nowIso
            )
        )
        val id = insertCaucion(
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
        return Result.success(id)
    }

    @Transaction
    suspend fun liquidarCaucionAtomic(caucionId: Long, nowIso: String): Result<Double> {
        val caucion = getCaucionById(caucionId)
            ?: return Result.failure(IllegalArgumentException("Caución no encontrada"))
        if (caucion.estado != "ACTIVA") {
            return Result.failure(IllegalStateException("La caución ya fue liquidada"))
        }
        val updated = markCaucionLiquidada(caucionId)
        if (updated == 0) {
            return Result.failure(IllegalStateException("No se pudo liquidar la caución"))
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
        return Result.success(caucion.montoFinal)
    }
}

@Dao
interface AlertsDao {
    @Query("SELECT * FROM alertas_precio ORDER BY id DESC")
    fun observeAlerts(): Flow<List<PriceAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: PriceAlertEntity): Long

    @Query("DELETE FROM alertas_precio WHERE id = :alertId")
    suspend fun deleteAlert(alertId: Long)
}
