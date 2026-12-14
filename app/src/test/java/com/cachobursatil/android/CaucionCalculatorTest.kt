package com.cachobursatil.android

import com.cachobursatil.android.data.remote.CaucionCurveSnapshot
import com.cachobursatil.android.domain.engine.CaucionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CaucionCalculatorTest {

    @Test
    fun estimateComputesExpectedInterestAndFinalAmount() {
        val start = LocalDate.of(2026, 12, 9)
        val est = CaucionCalculator.estimate(capital = 1_000_000.0, tna = 24.0, dias = 7, startDate = start)
        val expectedInterest = 1_000_000.0 * 0.24 * (7.0 / 365.0)
        assertEquals(expectedInterest, est.interesBruto, 0.01)
        assertEquals(1_000_000.0 + expectedInterest, est.montoFinal, 0.01)
        assertEquals(LocalDate.of(2026, 12, 16), est.fechaVencimiento)
    }

    @Test
    fun staleCaucionRateOlderThanOneHourReturnsZero() {
        val now = 10_000_000L
        val stale = CaucionCurveSnapshot(
            tna1Dia = 28.5,
            curva = emptyList(),
            fuente = "Data912",
            actualizadoHora = "11:00",
            fetchedAtEpochMs = now - 3_700_000L // > 1 hora
        )
        assertFalse(stale.isFreshWithinLastHour(now))
        assertEquals(0.0, stale.effectiveTna1Dia(now), 0.001)
        assertEquals(0.0, stale.rateForDays(7, now), 0.001)

        val fresh = stale.copy(fetchedAtEpochMs = now - 600_000L) // 10 min
        assertTrue(fresh.isFreshWithinLastHour(now))
        assertEquals(28.5, fresh.effectiveTna1Dia(now), 0.001)
    }

    @Test
    fun nextBusinessDaySpanHandlesRegularAndLongWeekend() {
        val friday = LocalDate.of(2026, 12, 11)
        val (days, nextDay) = CaucionCalculator.nextBusinessDaySpan(friday)
        assertEquals(3, days)
        assertEquals(LocalDate.of(2026, 12, 14), nextDay)

        val extra = setOf(LocalDate.of(2026, 12, 14))
        val (longDays, longNext) = CaucionCalculator.nextBusinessDaySpan(friday, extra)
        assertEquals(4, longDays)
        assertEquals(LocalDate.of(2026, 12, 15), longNext)
    }
}
