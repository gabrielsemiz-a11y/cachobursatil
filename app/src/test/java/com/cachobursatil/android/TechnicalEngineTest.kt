package com.cachobursatil.android

import com.cachobursatil.android.domain.engine.TechnicalEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TechnicalEngineTest {

    @Test
    fun coreEtfsAreClassifiedAsEtfCoreNa() {
        val (score, label) = TechnicalEngine.computeBuffettLabel("SPY", List(60) { 500.0 + it })
        assertNull(score)
        assertEquals("ETF Core (N/A)", label)
    }

    @Test
    fun rsiRisingSeriesIsHigh() {
        val closes = List(30) { 100.0 + it * 2.0 }
        assertTrue(TechnicalEngine.computeRsi14(closes) > 80.0)
    }

    @Test
    fun analyzeSeriesProducesValidGaugeSupportAndVolatility() {
        val closes = List(60) { 100.0 + it * 0.5 }
        val snap = TechnicalEngine.analyzeSeries("MELI", "USD", closes)
        assertEquals("MELI", snap.ticker)
        assertTrue(snap.soporte20d > 0.0)
        assertTrue(snap.annualizedVolatilityPct >= 5.0)
        assertEquals("Fintech y LatAm", snap.megatendencia)
    }
}
