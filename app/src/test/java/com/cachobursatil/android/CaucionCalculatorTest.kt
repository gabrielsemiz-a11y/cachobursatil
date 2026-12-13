package com.cachobursatil.android

import com.cachobursatil.android.domain.engine.CaucionCalculator
import org.junit.Assert.assertEquals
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
    fun nextBusinessDaySpanHandlesRegularWeekend() {
        // Viernes 11 de diciembre de 2026 -> proximo habil lunes 14 (3 dias)
        val friday = LocalDate.of(2026, 12, 11)
        val (days, nextDay) = CaucionCalculator.nextBusinessDaySpan(friday)
        assertEquals(3, days)
        assertEquals(LocalDate.of(2026, 12, 14), nextDay)
    }

    @Test
    fun nextBusinessDaySpanHandlesLongWeekendWithHoliday() {
        // Viernes 11 de diciembre con lunes 14 feriado puente -> martes 15 (4 dias)
        val friday = LocalDate.of(2026, 12, 11)
        val extra = setOf(LocalDate.of(2026, 12, 14))
        val (days, nextDay) = CaucionCalculator.nextBusinessDaySpan(friday, extra)
        assertEquals(4, days)
        assertEquals(LocalDate.of(2026, 12, 15), nextDay)
    }
}
