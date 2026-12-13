package com.cachobursatil.android

import com.cachobursatil.android.domain.engine.FinancialRulesEngine
import com.cachobursatil.android.domain.engine.LegendVote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialRulesEngineTest {

    @Test
    fun normalizeFixedIncomeDetects1Vs100Scale() {
        val result = FinancialRulesEngine.normalizeFixedIncomePair(0.65, 68.5)
        assertTrue(result.escalaNormalizada)
        assertEquals(65.0, result.precioPromedio100, 0.001)
        assertEquals(68.5, result.ultimoPrecio100, 0.001)
    }

    @Test
    fun onParityAlertTriggersAbove104() {
        assertTrue(FinancialRulesEngine.isOnParityOverheated(104.5))
        assertFalse(FinancialRulesEngine.isOnParityOverheated(101.2))
        assertFalse(FinancialRulesEngine.isOnParityOverheated(null))
    }

    @Test
    fun committeeConsensusComputesWeightedFormula() {
        val votes = listOf(
            LegendVote("Buffett", "Value", 1, 0.9),
            LegendVote("Munger", "Value", 1, 0.8),
            LegendVote("Burry", "Riesgo", -1, 0.5),
            LegendVote("Lynch", "Growth", 0, 0.4)
        )
        val consensus = FinancialRulesEngine.computeCommitteeConsensus(votes)
        val expected = (0.9 + 0.8 - 0.5) / (0.9 + 0.8 + 0.5 + 0.4)
        assertEquals(expected, consensus.scorePonderado, 0.0001)
        assertEquals("COMPRAR", consensus.veredicto)
        assertEquals(2, consensus.aFavor)
        assertEquals(1, consensus.aLaEspera)
        assertEquals(1, consensus.enContra)
    }

    @Test
    fun riskManagerCapsHighVolatilityPosition() {
        val capHighVol = FinancialRulesEngine.computeRiskManagerMaxPositionPct(62.0, 2)
        val capLowVolQuality = FinancialRulesEngine.computeRiskManagerMaxPositionPct(16.0, 5)
        assertEquals(2.0, capHighVol, 0.01)
        assertEquals(23.0, capLowVolQuality, 0.01)
    }

    @Test
    fun privacySanitizerOutputsOnlyRelativePercentages() {
        val sanitized = FinancialRulesEngine.sanitizePortfolioForCloud(
            rawPositions = listOf(
                Triple("NVDA", "CEDEAR", 2_500_000.0),
                Triple("AL30", "BONO", 7_500_000.0)
            ),
            totalPortfolioArs = 10_000_000.0
        )
        assertEquals(25.0, sanitized[0].pesoCarteraPct, 0.01)
        assertEquals(75.0, sanitized[1].pesoCarteraPct, 0.01)
    }
}
