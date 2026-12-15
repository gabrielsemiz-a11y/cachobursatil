package com.cachobursatil.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.time.Instant

@Database(
    entities = [
        PortfolioEntity::class,
        BalanceEntity::class,
        PositionEntity::class,
        CaucionEntity::class,
        OperationEntity::class,
        PriceAlertEntity::class,
        CustomAssetEntity::class,
        NewsItemEntity::class,
        PortfolioReviewEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CachoDatabase : RoomDatabase() {
    abstract fun portfolioDao(): PortfolioDao
    abstract fun marketExtrasDao(): MarketExtrasDao

    suspend fun ensureDefaultPortfolios() {
        val dao = portfolioDao()
        if (dao.getPortfoliosOnce().isEmpty()) {
            val now = Instant.now().toString()
            dao.createPortfolioAtomic("Cartera Largo Plazo", "LARGO_PLAZO", 1_000_000.0, 500.0, now)
            dao.createPortfolioAtomic("Cartera Mediano Plazo", "MEDIANO_PLAZO", 500_000.0, 0.0, now)
            dao.createPortfolioAtomic("Cartera Corto Plazo", "CORTO_PLAZO", 300_000.0, 0.0, now)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: CachoDatabase? = null

        fun getInstance(context: Context): CachoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CachoDatabase::class.java,
                    "cacho_bursatil_v4.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
