package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.MarketQuote

data class TickerCatalogEntry(
    val ticker: String,
    val description: String,
    val assetType: String,
    val currency: String,
    val keywords: String = ""
)

data class TickerSuggestion(
    val ticker: String,
    val description: String,
    val assetType: String,
    val currency: String,
    val livePrice: Double? = null
)

object TickerCatalog {

    private val entries: List<TickerCatalogEntry> = listOf(
        // ETFs sectoriales y de índices (CEDEAR)
        TickerCatalogEntry("XLP", "ETF de consumo básico EE.UU. (Consumer Staples)", "CEDEAR", "ARS", "etf consumo basico defensivo supermercados"),
        TickerCatalogEntry("XLE", "ETF de energía y petróleo EE.UU. (Energy)", "CEDEAR", "ARS", "etf energia petroleo gas"),
        TickerCatalogEntry("XLF", "ETF financiero y bancos EE.UU. (Financials)", "CEDEAR", "ARS", "etf bancos finanzas"),
        TickerCatalogEntry("XLK", "ETF tecnología EE.UU. (Technology)", "CEDEAR", "ARS", "etf tecnologia tech"),
        TickerCatalogEntry("XLV", "ETF salud y farmacéuticas EE.UU. (Health Care)", "CEDEAR", "ARS", "etf salud medicina farmacia"),
        TickerCatalogEntry("XLI", "ETF industria EE.UU. (Industrials)", "CEDEAR", "ARS", "etf industria"),
        TickerCatalogEntry("XLY", "ETF consumo discrecional EE.UU.", "CEDEAR", "ARS", "etf consumo retail"),
        TickerCatalogEntry("XLU", "ETF servicios públicos EE.UU. (Utilities)", "CEDEAR", "ARS", "etf utilities servicios"),
        TickerCatalogEntry("XLB", "ETF materiales básicos EE.UU.", "CEDEAR", "ARS", "etf materiales mineria"),
        TickerCatalogEntry("XLRE", "ETF bienes raíces EE.UU. (Real Estate)", "CEDEAR", "ARS", "etf real estate propiedades"),
        TickerCatalogEntry("SPY", "ETF índice S&P 500 (500 mayores empresas EE.UU.)", "CEDEAR", "ARS", "etf indice sp500 bolsa usa"),
        TickerCatalogEntry("QQQ", "ETF índice Nasdaq 100 (tecnología EE.UU.)", "CEDEAR", "ARS", "etf indice nasdaq tech"),
        TickerCatalogEntry("DIA", "ETF índice Dow Jones Industrial", "CEDEAR", "ARS", "etf dow jones"),
        TickerCatalogEntry("IWM", "ETF Russell 2000 (empresas medianas/chicas EE.UU.)", "CEDEAR", "ARS", "etf russell small cap"),
        TickerCatalogEntry("EEM", "ETF mercados emergentes", "CEDEAR", "ARS", "etf emergentes"),
        TickerCatalogEntry("EWZ", "ETF bolsa de Brasil (MSCI Brazil)", "CEDEAR", "ARS", "etf brasil"),
        TickerCatalogEntry("GLD", "ETF oro físico (SPDR Gold)", "CEDEAR", "ARS", "etf oro gold refugio"),
        TickerCatalogEntry("SLV", "ETF plata física (iShares Silver)", "CEDEAR", "ARS", "etf plata silver"),
        TickerCatalogEntry("IBIT", "ETF Bitcoin al contado (BlackRock)", "CEDEAR", "ARS", "etf bitcoin cripto btc"),
        TickerCatalogEntry("ETHA", "ETF Ethereum al contado (BlackRock)", "CEDEAR", "ARS", "etf ethereum cripto eth"),
        TickerCatalogEntry("ARKK", "ETF innovación disruptiva (ARK)", "CEDEAR", "ARS", "etf innovacion"),
        // CEDEARs individuales populares
        TickerCatalogEntry("AAPL", "Apple Inc. (tecnología y consumo)", "CEDEAR", "ARS", "apple iphone tech"),
        TickerCatalogEntry("MSFT", "Microsoft Corp. (software, nube e IA)", "CEDEAR", "ARS", "microsoft windows ia cloud"),
        TickerCatalogEntry("NVDA", "NVIDIA Corp. (semiconductores e IA)", "CEDEAR", "ARS", "nvidia chips gpu ia"),
        TickerCatalogEntry("GOOGL", "Alphabet / Google (buscador, nube e IA)", "CEDEAR", "ARS", "google alphabet ia"),
        TickerCatalogEntry("AMZN", "Amazon.com Inc. (comercio y nube AWS)", "CEDEAR", "ARS", "amazon aws retail"),
        TickerCatalogEntry("META", "Meta Platforms (redes sociales e IA)", "CEDEAR", "ARS", "meta facebook instagram"),
        TickerCatalogEntry("TSLA", "Tesla Inc. (vehículos eléctricos y energía)", "CEDEAR", "ARS", "tesla autos electricos"),
        TickerCatalogEntry("MELI", "MercadoLibre Inc. (e-commerce y fintech Latam)", "CEDEAR", "ARS", "mercadolibre fintech"),
        TickerCatalogEntry("GLOB", "Globant S.A. (servicios tecnológicos)", "CEDEAR", "ARS", "globant software"),
        TickerCatalogEntry("KO", "The Coca-Cola Company (consumo defensivo)", "CEDEAR", "ARS", "coca cola dividendos consumo"),
        TickerCatalogEntry("PEP", "PepsiCo Inc. (bebidas y alimentos)", "CEDEAR", "ARS", "pepsi consumo dividendos"),
        TickerCatalogEntry("PG", "Procter & Gamble (consumo básico)", "CEDEAR", "ARS", "procter gamble consumo"),
        TickerCatalogEntry("WMT", "Walmart Inc. (supermercados y consumo)", "CEDEAR", "ARS", "walmart consumo"),
        TickerCatalogEntry("COST", "Costco Wholesale (consumo mayorista)", "CEDEAR", "ARS", "costco consumo"),
        TickerCatalogEntry("JNJ", "Johnson & Johnson (salud y consumo)", "CEDEAR", "ARS", "salud farmacia dividendos"),
        TickerCatalogEntry("UNH", "UnitedHealth Group (salud EE.UU.)", "CEDEAR", "ARS", "salud"),
        TickerCatalogEntry("PFE", "Pfizer Inc. (farmacéutica)", "CEDEAR", "ARS", "pfizer farmacia"),
        TickerCatalogEntry("V", "Visa Inc. (pagos globales)", "CEDEAR", "ARS", "visa pagos fintech"),
        TickerCatalogEntry("MA", "Mastercard Inc. (pagos globales)", "CEDEAR", "ARS", "mastercard pagos"),
        TickerCatalogEntry("JPM", "JPMorgan Chase (banco EE.UU.)", "CEDEAR", "ARS", "banco jpmorgan"),
        TickerCatalogEntry("BAC", "Bank of America (banco EE.UU.)", "CEDEAR", "ARS", "banco bank of america"),
        TickerCatalogEntry("BRKB", "Berkshire Hathaway (Warren Buffett)", "CEDEAR", "ARS", "buffett berkshire"),
        TickerCatalogEntry("XOM", "Exxon Mobil (petróleo y gas EE.UU.)", "CEDEAR", "ARS", "exxon petroleo energia"),
        TickerCatalogEntry("CVX", "Chevron Corp. (petróleo y gas)", "CEDEAR", "ARS", "chevron petroleo energia"),
        TickerCatalogEntry("PBR", "Petrobras (petróleo Brasil)", "CEDEAR", "ARS", "petrobras brasil petroleo"),
        TickerCatalogEntry("VALE", "Vale S.A. (minería y hierro Brasil)", "CEDEAR", "ARS", "vale mineria brasil"),
        TickerCatalogEntry("TSM", "Taiwan Semiconductor (fundición de chips)", "CEDEAR", "ARS", "tsmc semiconductores chips"),
        TickerCatalogEntry("AMD", "Advanced Micro Devices (procesadores e IA)", "CEDEAR", "ARS", "amd semiconductores"),
        TickerCatalogEntry("INTC", "Intel Corp. (semiconductores)", "CEDEAR", "ARS", "intel chips"),
        TickerCatalogEntry("AVGO", "Broadcom Inc. (semiconductores y software)", "CEDEAR", "ARS", "broadcom chips"),
        TickerCatalogEntry("NFLX", "Netflix Inc. (streaming)", "CEDEAR", "ARS", "netflix entretenimiento"),
        TickerCatalogEntry("DIS", "Walt Disney Co. (entretenimiento)", "CEDEAR", "ARS", "disney entretenimiento"),
        TickerCatalogEntry("BABA", "Alibaba Group (e-commerce China)", "CEDEAR", "ARS", "alibaba china"),
        TickerCatalogEntry("NU", "Nu Holdings / Nubank (banca digital Latam)", "CEDEAR", "ARS", "nubank banco fintech"),
        TickerCatalogEntry("UBER", "Uber Technologies (movilidad y envíos)", "CEDEAR", "ARS", "uber"),
        TickerCatalogEntry("COIN", "Coinbase Global (exchange cripto)", "CEDEAR", "ARS", "coinbase cripto"),
        TickerCatalogEntry("PLTR", "Palantir Technologies (software e IA)", "CEDEAR", "ARS", "palantir ia"),
        // Acciones argentinas líderes (Panel Líder)
        TickerCatalogEntry("GGAL", "Grupo Financiero Galicia (banco argentino)", "ACCION", "ARS", "galicia banco merval"),
        TickerCatalogEntry("YPFD", "YPF S.A. (energía, Vaca Muerta y combustibles)", "ACCION", "ARS", "ypf petroleo vaca muerta"),
        TickerCatalogEntry("PAMP", "Pampa Energía (generación eléctrica y gas)", "ACCION", "ARS", "pampa energia gas"),
        TickerCatalogEntry("BMA", "Banco Macro S.A. (banco argentino)", "ACCION", "ARS", "macro banco"),
        TickerCatalogEntry("BBAR", "BBVA Argentina (banco argentino)", "ACCION", "ARS", "bbva banco"),
        TickerCatalogEntry("SUPV", "Grupo Supervielle (banco argentino)", "ACCION", "ARS", "supervielle banco"),
        TickerCatalogEntry("CEPU", "Central Puerto (generación eléctrica)", "ACCION", "ARS", "energia electrica"),
        TickerCatalogEntry("EDN", "Edenor (distribución eléctrica)", "ACCION", "ARS", "edenor luz"),
        TickerCatalogEntry("TGSU2", "Transportadora de Gas del Sur", "ACCION", "ARS", "tgs gas"),
        TickerCatalogEntry("TGNO4", "Transportadora de Gas del Norte", "ACCION", "ARS", "tgn gas"),
        TickerCatalogEntry("TRAN", "Transener (transporte eléctrico)", "ACCION", "ARS", "energia transener"),
        TickerCatalogEntry("ALUA", "Aluar Aluminio Argentino", "ACCION", "ARS", "aluar aluminio"),
        TickerCatalogEntry("TXAR", "Ternium Argentina (acero)", "ACCION", "ARS", "ternium acero siderar"),
        TickerCatalogEntry("LOMA", "Loma Negra (cemento y construcción)", "ACCION", "ARS", "loma negra cemento"),
        TickerCatalogEntry("CRES", "Cresud (agro y tierras)", "ACCION", "ARS", "cresud agro"),
        TickerCatalogEntry("IRSA", "IRSA (inmuebles y shoppings)", "ACCION", "ARS", "irsa propiedades"),
        TickerCatalogEntry("BYMA", "Bolsas y Mercados Argentinos", "ACCION", "ARS", "byma bolsa"),
        TickerCatalogEntry("COME", "Sociedad Comercial del Plata", "ACCION", "ARS", "come holding"),
        TickerCatalogEntry("METR", "MetroGAS (distribución de gas)", "ACCION", "ARS", "metrogas gas"),
        TickerCatalogEntry("VALO", "Grupo Financiero Valores", "ACCION", "ARS", "valo banco")
    )

    private val byTicker: Map<String, TickerCatalogEntry> = entries.associateBy { it.ticker }

    fun describe(ticker: String, fallbackAssetType: String = ""): String {
        val clean = ticker.trim().uppercase()
        byTicker[clean]?.let { return it.description }
        FixedIncomeCatalog.findSpec(clean)?.let { spec ->
            return "${spec.tipoAjuste} · Vto. ${spec.fechaVencimientoIso}"
        }
        return when (fallbackAssetType.uppercase()) {
            "CEDEAR" -> "CEDEAR · Cotización en vivo"
            "ACCION" -> "Acción argentina · Merval"
            "BONO" -> "Bono soberano / Tesoro"
            "LETRA" -> "Letra del Tesoro"
            "ON" -> "Obligación Negociable"
            else -> "Especie bursátil"
        }
    }

    fun search(
        query: String,
        liveQuotes: List<MarketQuote> = emptyList(),
        positions: List<PositionEntity> = emptyList(),
        limit: Int = 7
    ): List<TickerSuggestion> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        val qUpper = q.uppercase()
        val qLower = q.lowercase()

        val priceByTicker = mutableMapOf<String, MarketQuote>()
        liveQuotes.forEach { quote ->
            val t = quote.ticker.trim().uppercase()
            if (t.isNotBlank() && t !in priceByTicker && quote.price > 0.0) {
                priceByTicker[t] = quote
            }
        }

        val scored = linkedMapOf<String, Pair<Int, TickerSuggestion>>()

        fun addCandidate(ticker: String, desc: String, assetType: String, currency: String, keywords: String) {
            val clean = ticker.trim().uppercase()
            if (clean.isBlank()) return
            val score = when {
                clean == qUpper -> 100
                clean.startsWith(qUpper) -> 85
                clean.contains(qUpper) -> 65
                desc.lowercase().contains(qLower) -> 55
                keywords.lowercase().contains(qLower) -> 45
                else -> return
            }
            val quote = priceByTicker[clean]
            val suggestion = TickerSuggestion(
                ticker = clean,
                description = desc,
                assetType = quote?.assetType ?: assetType,
                currency = quote?.currency ?: currency,
                livePrice = quote?.price
            )
            val prev = scored[clean]
            if (prev == null || score > prev.first) {
                scored[clean] = score to suggestion
            }
        }

        entries.forEach { e ->
            addCandidate(e.ticker, e.description, e.assetType, e.currency, e.keywords)
        }
        FixedIncomeCatalog.allSpecs().forEach { spec ->
            addCandidate(
                spec.ticker,
                "${spec.tipoAjuste} · Vto. ${spec.fechaVencimientoIso} (${spec.esquemaPago})",
                spec.assetType,
                spec.currency,
                "${spec.tipoAjuste} bono letra tesoro"
            )
        }
        positions.forEach { p ->
            addCandidate(
                p.ticker,
                describe(p.ticker, p.tipo),
                p.tipo,
                p.moneda,
                p.tipo
            )
        }
        liveQuotes.forEach { qt ->
            if (qt.ticker.uppercase().contains(qUpper)) {
                addCandidate(
                    qt.ticker,
                    describe(qt.ticker, qt.assetType),
                    qt.assetType,
                    qt.currency,
                    qt.assetType
                )
            }
        }

        return scored.values
            .sortedWith(compareByDescending<Pair<Int, TickerSuggestion>> { it.first }.thenBy { it.second.ticker })
            .map { it.second }
            .take(limit)
    }
}
