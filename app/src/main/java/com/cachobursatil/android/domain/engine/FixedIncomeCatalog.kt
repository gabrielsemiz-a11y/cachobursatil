package com.cachobursatil.android.domain.engine

import java.time.LocalDate
import java.time.YearMonth

data class FixedIncomeSpec(
    val ticker: String,
    val assetType: String,       // BONO, LETRA, ON
    val currency: String,        // ARS, USD
    val tipoAjuste: String,      // CER, TASA_FIJA, DUAL_CER_TAMAR, USD_SOBERANO, ON_USD
    val fechaVencimientoIso: String,
    val valorTecnicoHoy100Vn: Double = 100.0, // Valor técnico actual c/100 VN (para CER/Soberanos/ON)
    val valorFinal100Vn: Double = 0.0,        // Valor final fijo c/100 VN si es Tasa Fija (LECAP/BONCAP/BONTE)
    val tirReferenciaPct: Double = 0.0,       // TIR real (CER/USD) o TNA/TEA referencia
    val cuponAnual: Double = 0.0,
    val esquemaPago: String = "BULLET",
    val legislacion: String = "LEY_ARG",
    val notaLicitacion: String = ""
)

object FixedIncomeCatalog {

    private val monthCodeMap = mapOf(
        'E' to 1, 'F' to 2, 'M' to 3, 'A' to 4,
        'Y' to 5, 'J' to 6, 'L' to 7, 'G' to 8,
        'S' to 9, 'O' to 10, 'N' to 11, 'D' to 12
    )

    private val knownSpecs: Map<String, FixedIncomeSpec> = listOf(
        // BONCER / CER y Duales (incluyendo última licitación dic-2026)
        FixedIncomeSpec(
            ticker = "TZXY7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-05-31", valorTecnicoHoy100Vn = 132.5,
            tirReferenciaPct = 8.20, cuponAnual = 0.0, esquemaPago = "BULLET",
            notaLicitacion = "Reapertura dic-2026 · CER + 8,20%"
        ),
        FixedIncomeSpec(
            ticker = "TZXO7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-10-29", valorTecnicoHoy100Vn = 128.0,
            tirReferenciaPct = 8.57, cuponAnual = 0.0, esquemaPago = "BULLET",
            notaLicitacion = "Reapertura dic-2026 · CER + 8,57%"
        ),
        FixedIncomeSpec(
            ticker = "T31Y7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-05-31", valorTecnicoHoy100Vn = 132.5,
            tirReferenciaPct = 8.20, cuponAnual = 0.0, esquemaPago = "BULLET",
            notaLicitacion = "Alta liquidez curva CER"
        ),
        FixedIncomeSpec(
            ticker = "TXMD8", assetType = "BONO", currency = "ARS", tipoAjuste = "DUAL_CER_TAMAR",
            fechaVencimientoIso = "2028-12-15", valorTecnicoHoy100Vn = 112.0,
            tirReferenciaPct = 7.50, cuponAnual = 3.0, esquemaPago = "BULLET",
            notaLicitacion = "Dual CER o TAMAR + 3,0% (paga el mayor)"
        ),
        FixedIncomeSpec(
            ticker = "TXMJ9", assetType = "BONO", currency = "ARS", tipoAjuste = "DUAL_CER_TAMAR",
            fechaVencimientoIso = "2029-06-29", valorTecnicoHoy100Vn = 110.0,
            tirReferenciaPct = 7.80, cuponAnual = 3.0, esquemaPago = "BULLET",
            notaLicitacion = "Dual CER o TAMAR + 3,0% (paga el mayor)"
        ),
        FixedIncomeSpec(
            ticker = "TZX26", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2026-06-30", valorTecnicoHoy100Vn = 185.0,
            tirReferenciaPct = 6.50, esquemaPago = "BULLET"
        ),
        FixedIncomeSpec(
            ticker = "TZXM7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-03-31", valorTecnicoHoy100Vn = 140.0,
            tirReferenciaPct = 5.40, esquemaPago = "BULLET",
            notaLicitacion = "Curva CER 2027 · Cupón cero"
        ),
        FixedIncomeSpec(
            ticker = "TZXA7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-04-30", valorTecnicoHoy100Vn = 138.0,
            tirReferenciaPct = 5.50, esquemaPago = "BULLET",
            notaLicitacion = "Curva CER 2027 · Cupón cero"
        ),
        FixedIncomeSpec(
            ticker = "TZX27", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-06-30", valorTecnicoHoy100Vn = 439.5,
            tirReferenciaPct = 5.25, esquemaPago = "BULLET",
            notaLicitacion = "Bono cupón cero CER · Paridad ~97,2%"
        ),
        FixedIncomeSpec(
            ticker = "TZXS7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-09-30", valorTecnicoHoy100Vn = 134.0,
            tirReferenciaPct = 7.80, esquemaPago = "BULLET",
            notaLicitacion = "Curva CER 2027 · Cupón cero"
        ),
        FixedIncomeSpec(
            ticker = "TZXD6", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2026-12-15", valorTecnicoHoy100Vn = 165.0,
            tirReferenciaPct = 6.00, esquemaPago = "BULLET"
        ),
        FixedIncomeSpec(
            ticker = "TZXD7", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2027-12-15", valorTecnicoHoy100Vn = 136.0,
            tirReferenciaPct = 8.40, esquemaPago = "BULLET"
        ),
        FixedIncomeSpec(
            ticker = "TZX28", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2028-06-30", valorTecnicoHoy100Vn = 126.0,
            tirReferenciaPct = 8.50, esquemaPago = "BULLET"
        ),
        FixedIncomeSpec(
            ticker = "TX26", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2026-11-09", valorTecnicoHoy100Vn = 100.0,
            tirReferenciaPct = 6.80, cuponAnual = 2.0, esquemaPago = "AMORTIZABLE"
        ),
        FixedIncomeSpec(
            ticker = "TX28", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2028-11-09", valorTecnicoHoy100Vn = 100.0,
            tirReferenciaPct = 8.20, cuponAnual = 2.25, esquemaPago = "AMORTIZABLE"
        ),
        FixedIncomeSpec(
            ticker = "DICP", assetType = "BONO", currency = "ARS", tipoAjuste = "CER",
            fechaVencimientoIso = "2033-12-31", valorTecnicoHoy100Vn = 100.0,
            tirReferenciaPct = 9.00, cuponAnual = 5.83, esquemaPago = "AMORTIZABLE"
        ),
        // Tasa fija larga (BONTE 2030) y LECAPs recientes
        FixedIncomeSpec(
            ticker = "TY30P", assetType = "BONO", currency = "ARS", tipoAjuste = "TASA_FIJA",
            fechaVencimientoIso = "2030-05-30", valorTecnicoHoy100Vn = 100.0,
            valorFinal100Vn = 203.0, tirReferenciaPct = 29.50, cuponAnual = 29.50,
            esquemaPago = "BULLET", notaLicitacion = "Bonte 2030 tasa fija en pesos"
        ),
        FixedIncomeSpec(
            ticker = "S16A7", assetType = "LETRA", currency = "ARS", tipoAjuste = "TASA_FIJA",
            fechaVencimientoIso = "2027-04-16", valorTecnicoHoy100Vn = 100.0,
            valorFinal100Vn = 110.2, tirReferenciaPct = 28.5, esquemaPago = "BULLET",
            notaLicitacion = "LECAP nueva dic-2026"
        ),
        FixedIncomeSpec(
            ticker = "S31G7", assetType = "LETRA", currency = "ARS", tipoAjuste = "TASA_FIJA",
            fechaVencimientoIso = "2027-08-31", valorTecnicoHoy100Vn = 100.0,
            valorFinal100Vn = 120.5, tirReferenciaPct = 29.2, esquemaPago = "BULLET",
            notaLicitacion = "LECAP nueva dic-2026"
        ),
        // Soberanos USD
        FixedIncomeSpec("AL29", "BONO", "USD", "USD_SOBERANO", "2029-07-09", 100.0, 100.0, 11.5, 1.0, "AMORTIZABLE", "LEY_ARG"),
        FixedIncomeSpec("AL30", "BONO", "USD", "USD_SOBERANO", "2030-07-09", 100.0, 100.0, 11.2, 0.75, "AMORTIZABLE", "LEY_ARG"),
        FixedIncomeSpec("AL35", "BONO", "USD", "USD_SOBERANO", "2035-07-09", 100.0, 100.0, 10.8, 4.125, "AMORTIZABLE", "LEY_ARG"),
        FixedIncomeSpec("AE38", "BONO", "USD", "USD_SOBERANO", "2038-01-09", 100.0, 100.0, 11.0, 5.0, "AMORTIZABLE", "LEY_ARG"),
        FixedIncomeSpec("AL41", "BONO", "USD", "USD_SOBERANO", "2041-07-09", 100.0, 100.0, 10.5, 3.5, "AMORTIZABLE", "LEY_ARG"),
        FixedIncomeSpec("GD29", "BONO", "USD", "USD_SOBERANO", "2029-07-09", 100.0, 100.0, 10.8, 1.0, "AMORTIZABLE", "LEY_NY"),
        FixedIncomeSpec("GD30", "BONO", "USD", "USD_SOBERANO", "2030-07-09", 100.0, 100.0, 10.5, 0.75, "AMORTIZABLE", "LEY_NY"),
        FixedIncomeSpec("GD35", "BONO", "USD", "USD_SOBERANO", "2035-07-09", 100.0, 100.0, 10.2, 4.125, "AMORTIZABLE", "LEY_NY"),
        FixedIncomeSpec("GD38", "BONO", "USD", "USD_SOBERANO", "2038-01-09", 100.0, 100.0, 10.4, 5.0, "AMORTIZABLE", "LEY_NY"),
        FixedIncomeSpec("GD41", "BONO", "USD", "USD_SOBERANO", "2041-07-09", 100.0, 100.0, 10.1, 3.5, "AMORTIZABLE", "LEY_NY"),
        FixedIncomeSpec("AO29", "BONO", "USD", "USD_SOBERANO", "2029-11-30", 100.0, 100.0, 19.8, 6.5, "BULLET", "LEY_ARG"),
        FixedIncomeSpec("BPY26", "BONO", "USD", "USD_SOBERANO", "2026-05-31", 100.0, 100.0, 8.0, 0.0, "AMORTIZABLE", "LEY_ARG"),
        // ONs corporativas principales
        FixedIncomeSpec("YMCQO", "ON", "USD", "ON_USD", "2031-09-11", 100.0, 100.0, 8.3, 8.75, "AMORTIZABLE", "LEY_NY", "YPF 2031"),
        FixedIncomeSpec("YMCXO", "ON", "USD", "ON_USD", "2034-01-17", 100.0, 100.0, 8.5, 8.25, "AMORTIZABLE", "LEY_NY", "YPF 2034"),
        FixedIncomeSpec("PNDCO", "ON", "USD", "ON_USD", "2032-07-23", 100.0, 100.0, 8.1, 8.50, "BULLET", "LEY_NY", "Pan American Energy"),
        FixedIncomeSpec("IRCFO", "ON", "USD", "ON_USD", "2028-06-22", 100.0, 100.0, 7.9, 8.75, "AMORTIZABLE", "LEY_NY", "IRSA"),
        FixedIncomeSpec("TLCMO", "ON", "USD", "ON_USD", "2031-07-18", 100.0, 100.0, 8.4, 9.50, "AMORTIZABLE", "LEY_NY", "Telecom"),
        FixedIncomeSpec("MGC9O", "ON", "USD", "ON_USD", "2028-10-25", 100.0, 100.0, 7.6, 8.25, "BULLET", "LEY_NY", "Pampa Energía"),
        FixedIncomeSpec("CS38O", "ON", "USD", "ON_USD", "2027-08-14", 100.0, 100.0, 7.8, 7.75, "BULLET", "LEY_NY", "Cresud"),
        FixedIncomeSpec("LMS7O", "ON", "USD", "ON_USD", "2028-04-20", 100.0, 100.0, 8.2, 8.00, "BULLET", "LEY_ARG", "Loma Negra")
    ).associateBy { it.ticker }

    fun lookup(ticker: String): FixedIncomeSpec? {
        val clean = normalizeBaseTicker(ticker)
        knownSpecs[clean]?.let { return it }
        return decodeBymaLetterOrBondTicker(clean)
    }

    fun findSpec(ticker: String): FixedIncomeSpec? = lookup(ticker)

    fun allSpecs(): List<FixedIncomeSpec> = knownSpecs.values.toList()

    /**
     * Si el usuario busca la especie en USD (ej. AL30D, TZXY7D), normaliza para encontrar la ficha técnica.
     */
    fun normalizeBaseTicker(ticker: String): String {
        val t = ticker.trim().uppercase()
        if (knownSpecs.containsKey(t)) return t
        if ((t.endsWith("D") || t.endsWith("C")) && t.length >= 5) {
            val base = t.dropLast(1)
            if (knownSpecs.containsKey(base)) return base
        }
        return t
    }

    /**
     * Decodifica tickers estándar de LECAP/BONCAP/BONCER BYMA:
     * S16A7 -> Letra vto 16/04/2027, T31Y7 -> Bono vto 31/05/2027, S30J6 -> 30/06/2026.
     */
    private fun decodeBymaLetterOrBondTicker(clean: String): FixedIncomeSpec? {
        val match = Regex("^([ST])(\\d{2})([EFMAYJLGSOND])(\\d)$").matchEntire(clean) ?: return null
        val prefix = match.groupValues[1]
        val day = match.groupValues[2].toIntOrNull() ?: return null
        val month = monthCodeMap[match.groupValues[3][0]] ?: return null
        val yearDigit = match.groupValues[4].toIntOrNull() ?: return null
        val year = 2020 + yearDigit
        val ym = runCatching { YearMonth.of(year, month) }.getOrNull() ?: return null
        val safeDay = day.coerceIn(1, ym.lengthOfMonth())
        val matIso = LocalDate.of(year, month, safeDay).toString()
        val isLetra = prefix == "S"
        return FixedIncomeSpec(
            ticker = clean,
            assetType = if (isLetra) "LETRA" else "BONO",
            currency = "ARS",
            tipoAjuste = "TASA_FIJA",
            fechaVencimientoIso = matIso,
            valorTecnicoHoy100Vn = 100.0,
            valorFinal100Vn = 0.0,
            tirReferenciaPct = 0.0,
            esquemaPago = "BULLET",
            legislacion = "LEY_ARG"
        )
    }

    fun isKnownFixedIncomeTicker(ticker: String): Boolean = lookup(ticker) != null
}
