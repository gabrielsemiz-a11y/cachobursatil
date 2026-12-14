package com.cachobursatil.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.time.Instant

@Database(
    entities = [
        PortfolioEntity::class,
        PortfolioBalanceEntity::class,
        PositionEntity::class,
        CaucionEntity::class,
        OperationEntity::class,
        PriceAlertEntity::class,
        CustomAssetEntity::class,
        PortfolioReviewEntity::class,
        NewsRagEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CachoDatabase : RoomDatabase() {
    abstract fun portfolioDao(): PortfolioDao
    abstract fun alertsDao(): AlertsDao
    abstract fun customCatalogDao(): CustomCatalogDao
    abstract fun newsDao(): NewsDao

    suspend fun ensureDefaultPortfolio() {
        val dao = portfolioDao()
        if (dao.countPortfolios() == 0) {
            val now = Instant.now().toString()
            val id = dao.insertPortfolio(
                PortfolioEntity(
                    id = 1,
                    nombre = "Cartera Principal",
                    objetivo = "LARGO_PLAZO",
                    nota = "Acumulación de patrimonio y largo plazo",
                    creadoEn = now,
                    actualizadoEn = now
                )
            )
            dao.upsertBalance(PortfolioBalanceEntity(id, "ARS", 1_000_000.0, now))
            dao.upsertBalance(PortfolioBalanceEntity(id, "USD", 500.0, now))
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: CachoDatabase? = null

        fun getInstance(context: Context): CachoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CachoDatabase::class.java,
                    "cacho_bursatil.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
