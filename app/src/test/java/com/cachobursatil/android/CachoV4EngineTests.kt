package com.cachobursatil.android

import com.cachobursatil.android.data.local.BalanceEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.ChartRange
import com.cachobursatil.android.data.remote.CloudAiClient
import com.cachobursatil.android.data.remote.MarketApiClient
import com.cachobursatil.android.data.remote.OhlcSeries
import com.cachobursatil.android.data.remote.PcSyncClient
import com.cachobursatil.android.domain.engine.ArNumberParser
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.domain.engine.CaucionOpportunityLevel
import com.cachobursatil.android.domain.engine.FixedIncomeCatalog
import com.cachobursatil.android.domain.engine.FixedIncomeEvaluator
import com.cachobursatil.android.domain.engine.FixedIncomeSignal
import com.cachobursatil.android.domain.engine.PortfolioValuationEngine
import com.cachobursatil.android.domain.engine.TechnicalEngine
import com.cachobursatil.android.domain.engine.MacroSnapshot
import com.cachobursatil.android.domain.engine.SituationBriefEngine
import com.cachobursatil.android.domain.engine.TickerCatalog
import com.cachobursatil.android.data.local.NewsItemEntity
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class CachoV4EngineTests {

    @Test
    fun arNumberParserHandlesCommaAndDot() {
        assertEquals(1250.50, ArNumberParser.parse("1.250,50")!!, 0.001)
        assertEquals(1250.50, ArNumberParser.parse("1250.50")!!, 0.001)
        assertEquals(35.5, ArNumberParser.parse("35,5")!!, 0.001)
        assertEquals(0.6, ArNumberParser.parse("0,6")!!, 0.001)
        assertNull(ArNumberParser.parse(""))
    }

    @Test
    fun bymaCaucionParserEnforcesLastHourFreshness() {
        val api = MarketApiClient(OkHttpClient())
        val arZone = ZoneId.of("America/Argentina/Buenos_Aires")
        val nowZdt = ZonedDateTime.of(2026, 6, 15, 14, 30, 0, 0, arZone)
        val freshHour = nowZdt.minusMinutes(15).format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        val staleHour = nowZdt.minusMinutes(95).format(DateTimeFormatter.ofPattern("HH:mm:ss"))

        val freshJson = """
            [
              {"denominationCcy":"ARS","daysToMaturity":1,"trade":34.0,"volumeAmount":100000,"tradeHour":"$freshHour"},
              {"denominationCcy":"ARS","daysToMaturity":1,"trade":36.0,"volumeAmount":300000,"tradeHour":"$freshHour"}
            ]
        """.trimIndent()
        val freshCurve = api.parseBymaCaucionesJson(freshJson, nowZdt.toInstant().toEpochMilli())
        assertTrue(freshCurve.isFreshWithinLastHour(nowZdt.toInstant().toEpochMilli()))
        assertEquals(35.5, freshCurve.effectiveTna1Dia(nowZdt.toInstant().toEpochMilli()), 0.05)

        val staleJson = """
            [
              {"denominationCcy":"ARS","daysToMaturity":1,"trade":40.0,"volumeAmount":100000,"tradeHour":"$staleHour"}
            ]
        """.trimIndent()
        val staleCurve = api.parseBymaCaucionesJson(staleJson, nowZdt.toInstant().toEpochMilli())
        assertFalse(staleCurve.isFreshWithinLastHour(nowZdt.toInstant().toEpochMilli()))
        assertEquals(0.0, staleCurve.effectiveTna1Dia(nowZdt.toInstant().toEpochMilli()), 0.001)
    }

    @Test
    fun caucionOpportunityTrafficLightWorks() {
        val good = CaucionCalculator.estimate(
            capital = 1_000_000.0,
            tnaPct = 42.0,
            requestedDays = 7,
            inflationMonthlyPct = 2.5,
            startDate = LocalDate.of(2026, 6, 15)
        )
        assertEquals(CaucionOpportunityLevel.CONVIENE, good.opportunityLevel)
        assertTrue(good.interesNeto > 0.0)

        val empty = CaucionCalculator.estimate(
            capital = 1_000_000.0,
            tnaPct = 0.0,
            requestedDays = 1,
            inflationMonthlyPct = 2.5,
            startDate = LocalDate.of(2026, 6, 15)
        )
        assertEquals(CaucionOpportunityLevel.NO_CONVIENE, empty.opportunityLevel)
    }

    @Test
    fun fixedIncomeEvaluatorDistinguishesInflationAndOnParity() {
        val today = LocalDate.of(2026, 6, 15)
        val lecapWin = FixedIncomeEvaluator.evaluate(
            ticker = "S31O6",
            assetType = "LETRA",
            currency = "ARS",
            tirPct = 46.0,
            paridadPct = 0.0,
            fechaVencimientoIso = "2026-10-31",
            tipoAjusteExplicit = "TASA_FIJA",
            esquemaPago = "",
            legislacion = "LEY_ARG",
            cuponAnual = 0.0,
            inflationMonthlyPct = 2.2,
            horizon = "CORTO_PLAZO",
            today = today
        )
        assertEquals(FixedIncomeSignal.OPORTUNIDAD, lecapWin.signal)

        val onExpensive = FixedIncomeEvaluator.evaluate(
            ticker = "YMCQO",
            assetType = "ON",
            currency = "USD",
            tirPct = 5.5,
            paridadPct = 105.5,
            fechaVencimientoIso = "2029-06-30",
            tipoAjusteExplicit = "USD_HARD",
            esquemaPago = "BULLET",
            legislacion = "LEY_NY",
            cuponAnual = 8.5,
            inflationMonthlyPct = 2.5,
            horizon = "MEDIANO_PLAZO",
            today = today
        )
        assertEquals(FixedIncomeSignal.ALERTA, onExpensive.signal)
    }

    @Test
    fun valuationEngineRespectsVn100ScaleAndNeverInventsMep() {
        val balances = listOf(BalanceEntity(1L, "ARS", 100_000.0, "2026-06-15T00:00:00Z"))
        val positions = listOf(
            PositionEntity(
                portfolioId = 1L, ticker = "AL30", moneda = "ARS", tipo = "BONO",
                cantidad = 1000.0, precioPromedio = 70_000.0, ultimoPrecio = 75_000.0,
                escalaVn = 100, actualizadoEn = ""
            ),
            PositionEntity(
                portfolioId = 1L, ticker = "YMCQO", moneda = "USD", tipo = "ON",
                cantidad = 100.0, precioPromedio = 98.0, ultimoPrecio = 100.0,
                escalaVn = 100, actualizadoEn = ""
            )
        )
        val noMep = PortfolioValuationEngine.compute(balances, positions, emptyList(), mepPrice = 0.0)
        assertNull(noMep.totalArs)
        assertEquals(850_000.0, noMep.totalArsOnly, 0.01) // 100k cash + 1000 * 75000 / 100
        assertEquals(100.0, noMep.totalUsdOnly, 0.01)     // 100 * 100 / 100

        val withMep = PortfolioValuationEngine.compute(balances, positions, emptyList(), mepPrice = 1200.0)
        assertNotNull(withMep.totalArs)
        assertEquals(970_000.0, withMep.totalArs!!, 0.01)
    }

    @Test
    fun technicalEngineComputesRealSmaSeriesAndRsi() {
        val closes = (1..220).map { 100.0 + it * 0.5 }
        val series = OhlcSeries(
            ticker = "SPY",
            currency = "USD",
            range = ChartRange.A1,
            timestamps = (1..220).map { it.toLong() * 86400L },
            closes = closes,
            lows = closes.map { it - 1.0 },
            highs = closes.map { it + 1.0 }
        )
        val snap = TechnicalEngine.analyze(series)
        assertEquals(closes.size, snap.sma50Series.size)
        assertEquals(closes.size, snap.sma200Series.size)
        assertNull(snap.sma50Series[10])
        assertNotNull(snap.sma50Series.last())
        assertTrue(snap.rsi14 in 50.0..100.0)
        assertEquals("Alcista", snap.trendLabel)
    }

    @Test
    fun pcSyncClientOnlyAllowsPrivateLanUrls() {
        val sync = PcSyncClient()
        assertTrue(sync.isPrivateLanUrl("http://192.168.1.40:8000"))
        assertTrue(sync.isPrivateLanUrl("http://10.0.0.15:8080"))
        assertFalse(sync.isPrivateLanUrl("https://evil.example.com/api"))
        assertFalse(sync.isPrivateLanUrl("http://8.8.8.8:8000"))
    }

    @Test
    fun fixedIncomeCatalogAnd100VnPayoffFormulaAreAccurate() {
        val tzxy7 = FixedIncomeCatalog.lookup("TZXY7")
        assertNotNull(tzxy7)
        assertEquals("2027-05-31", tzxy7!!.fechaVencimientoIso)

        val lecap = FixedIncomeCatalog.lookup("S16A7")
        assertNotNull(lecap)
        assertEquals("LETRA", lecap!!.assetType)
        assertEquals("2027-04-16", lecap.fechaVencimientoIso)

        // Si S16A7 paga 110,20 c/100 VN al vencimiento y hoy cotiza a 100,00 c/100 VN,
        // invertir $100.000 debe devolver aprox. $110.200
        val eval = FixedIncomeEvaluator.evaluate(
            ticker = "S16A7",
            assetType = "LETRA",
            currency = "ARS",
            tirPct = 0.0,
            paridadPct = 0.0,
            fechaVencimientoIso = "",
            tipoAjusteExplicit = "",
            esquemaPago = "",
            legislacion = "",
            cuponAnual = 0.0,
            inflationMonthlyPct = 1.75,
            horizon = "CORTO_PLAZO",
            today = LocalDate.of(2026, 12, 15),
            precioCompra100Vn = 100.0
        )
        assertEquals(110_200.0, eval.cobroEstimado100k, 50.0)
        assertTrue(eval.tirLabel.contains("mensual"))
    }

    @Test
    fun bymaCaucionDecimalNormalizationAndTickerCatalogWork() {
        assertEquals(24.0, MarketApiClient.normalizeCaucionTnaPct(0.24), 0.001)
        assertEquals(26.5, MarketApiClient.normalizeCaucionTnaPct(0.265), 0.001)
        assertEquals(24.0, MarketApiClient.normalizeCaucionTnaPct(24.0), 0.001)

        val byTicker = TickerCatalog.search("XLP")
        assertTrue(byTicker.any { it.ticker == "XLP" && it.description.contains("consumo", ignoreCase = true) })

        val byKeyword = TickerCatalog.search("consumo")
        assertTrue(byKeyword.any { it.ticker == "XLP" })
    }

    @Test
    fun cer2027CurveAndSituationBriefWork() {
        assertNotNull(FixedIncomeCatalog.findSpec("TZXM7"))
        assertNotNull(FixedIncomeCatalog.findSpec("TZXA7"))
        assertNotNull(FixedIncomeCatalog.findSpec("TZX27"))
        assertNotNull(FixedIncomeCatalog.findSpec("TZXS7"))
        assertEquals("2027-06-30", FixedIncomeCatalog.findSpec("TZX27")?.fechaVencimientoIso)

        val tech = TechnicalEngine.createSyntheticSnapshot("NVDA", 119.22, "USD")
        val sampleNews = listOf(
            NewsItemEntity(
                id = "n1",
                titulo = "Nvidia falls amid China chip restrictions and oil surge",
                fuente = "CNBC",
                url = "https://cnbc.com",
                publicadaEn = "2026-12-15T18:00:00Z",
                resumen = "Tariff pressure and Fed rate hikes weigh on tech valuations.",
                sesgo = "NEGATIVO",
                activosCsv = "NVDA,GEOPOLITICA",
                guardadaEn = "2026-12-15T18:00:00Z"
            )
        )
        val brief = SituationBriefEngine.build(
            ticker = "NVDA",
            assetType = "CEDEAR",
            currency = "USD",
            technical = tech,
            fixedIncome = null,
            macro = MacroSnapshot(),
            news = sampleNews
        )
        assertTrue(brief.geopoliticalRiskHigh)
        assertTrue(brief.sourceNames.contains("CNBC"))
        assertTrue(brief.geopoliticalLine.contains("China", ignoreCase = true) || brief.geopoliticalLine.contains("semiconductores", ignoreCase = true))
    }
}
