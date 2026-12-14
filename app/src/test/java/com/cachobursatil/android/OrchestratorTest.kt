package com.cachobursatil.android

import com.cachobursatil.android.data.remote.AssetAnalysisVerdict
import com.cachobursatil.android.domain.engine.AnalysisOrchestrator
import com.cachobursatil.android.domain.engine.CommitteeFilter
import com.cachobursatil.android.domain.engine.CommitteeReport
import com.cachobursatil.android.domain.engine.FinancialRulesEngine
import com.cachobursatil.android.domain.engine.LegendVote
import com.cachobursatil.android.domain.engine.TechnicalEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrchestratorTest {

    @Test
    fun deterministicConclusionRespectsCommitteeAndRiskCap() {
        val closes = List(60) { 100.0 + it * 0.4 }
        val tech = TechnicalEngine.analyzeSeries("MSFT", "USD", closes)
        val verdict = AssetAnalysisVerdict(
            ticker = "MSFT",
            accion = "COMPRAR",
            riesgo = "MEDIO",
            confianzaPct = 78,
            resumenEjecutivo = "Tendencia alcista sana.",
            puntosClave = listOf("Calidad alta"),
            entradaSugerida = "Soporte 20d",
            modoAnalisis = "Local"
        )
        val votes = listOf(
            LegendVote("Warren Buffett", "Value", 1, 0.85, "Alta calidad"),
            LegendVote("Peter Lynch", "Growth", 1, 0.80, "Crecimiento sólido"),
            LegendVote("Nassim Taleb", "Riesgo", 0, 0.60, "Controlar tamaño")
        )
        val consensus = FinancialRulesEngine.computeCommitteeConsensus(votes)
        val cap = FinancialRulesEngine.computeRiskManagerMaxPositionPct(tech.annualizedVolatilityPct, tech.buffettScore)
        val report = CommitteeReport("MSFT", CommitteeFilter.TODAS, votes, consensus, cap, tech)

        val conclusion = AnalysisOrchestrator.buildDeterministicConclusion(tech, verdict, report)
        assertEquals("COMPRAR", conclusion.accionFinal)
        assertEquals(cap, conclusion.topePosicionPct, 0.01)
        assertTrue(conclusion.confianzaPct in 45..95)
    }
}
