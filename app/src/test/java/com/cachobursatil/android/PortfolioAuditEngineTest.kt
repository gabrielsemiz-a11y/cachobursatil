package com.cachobursatil.android

import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.NewsApiClient
import com.cachobursatil.android.domain.engine.AuditGroup
import com.cachobursatil.android.domain.engine.PortfolioAuditEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class PortfolioAuditEngineTest {

    @Test
    fun fixedIncomeNeverShowsMisleadingPnlAndFlagsOverheatedOn() {
        val on = PositionEntity(
            portfolioId = 1, ticker = "YMCQO", tipoActivo = "ON", moneda = "USD",
            cantidad = 100.0, precioPromedio = 100.0, ultimoPrecio = 106.0,
            tir = 7.2, paridad = 106.0, actualizadoEn = "2026-12-14"
        )
        val decision = PortfolioAuditEngine.evaluatePosition(on, 12.0, dumraufEnabled = true, inflacionMensualCer = 2.5)
        assertEquals(AuditGroup.ONS, decision.group)
        assertNull(decision.pnlPct)
        assertEquals("ROTAR", decision.accion)
        assertEquals("PARIDAD >104%", decision.alertaEspecial)
    }

    @Test
    fun healthReportComputesDynamicScore() {
        val positions = listOf(
            PositionEntity(1, "SPY", "CEDEAR", "ARS", 10.0, 20000.0, 22000.0, null, null, "2026-12-14"),
            PositionEntity(1, "AL30", "BONO", "ARS", 1000.0, 70000.0, 72000.0, 14.0, 72.0, "2026-12-14")
        )
        val balances = listOf(PortfolioBalanceEntity(1, "ARS", 50000.0, "2026-12-14"))
        val health = PortfolioAuditEngine.computeHealth(positions, balances, emptyList(), 1200.0, true)
        assertTrue(health.scoreTotal in 50..100)
        assertTrue(health.prioridades.isNotEmpty())
    }

    @Test
    fun newsDateFilterEnforcesStrictThreeDayLimit() {
        val now = Instant.parse("2026-12-14T12:00:00Z")
        val fresh = now.minus(2, ChronoUnit.DAYS).toString()
        val stale = now.minus(5, ChronoUnit.DAYS).toString()
        assertTrue(NewsApiClient.isWithinDays(fresh, 3L, now))
        assertFalse(NewsApiClient.isWithinDays(stale, 3L, now))
    }
}
