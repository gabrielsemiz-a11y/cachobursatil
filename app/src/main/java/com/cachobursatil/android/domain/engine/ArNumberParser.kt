package com.cachobursatil.android.domain.engine

import java.text.NumberFormat
import java.util.Locale

object ArNumberParser {
    /**
     * Filtra texto decimal argentino permitiendo dígitos, una sola coma o un solo punto.
     */
    fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var hasSeparator = false
        for (ch in raw) {
            when {
                ch.isDigit() -> sb.append(ch)
                (ch == ',' || ch == '.') && !hasSeparator -> {
                    sb.append(ch)
                    hasSeparator = true
                }
            }
        }
        return sb.toString()
    }

    /**
     * Parsea números en formato argentino (ej. "1.250,50", "1250,5", "1250.50").
     */
    fun parse(raw: String): Double? {
        val clean = raw.trim().replace(" ", "")
        if (clean.isBlank()) return null
        val normalized = when {
            clean.contains(',') && clean.contains('.') -> clean.replace(".", "").replace(',', '.')
            clean.contains(',') -> clean.replace(',', '.')
            else -> clean
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}

object Formatters {
    private val arLocale = Locale("es", "AR")

    fun ars(value: Double, forceDecimals: Boolean = false): String {
        val nf = NumberFormat.getNumberInstance(arLocale)
        val useDecimals = forceDecimals || (kotlin.math.abs(value) < 1000.0 && value != 0.0)
        nf.minimumFractionDigits = if (useDecimals) 2 else 0
        nf.maximumFractionDigits = if (useDecimals) 2 else 0
        return "$ ${nf.format(value)}"
    }

    fun usd(value: Double): String {
        val nf = NumberFormat.getNumberInstance(arLocale)
        nf.minimumFractionDigits = 2
        nf.maximumFractionDigits = 2
        return "US$ ${nf.format(value)}"
    }

    fun money(value: Double, currency: String): String =
        if (currency.equals("USD", ignoreCase = true) || currency.equals("CCL", ignoreCase = true)) {
            usd(value)
        } else {
            ars(value)
        }

    fun pct(value: Double, signed: Boolean = true): String {
        val nf = NumberFormat.getNumberInstance(arLocale)
        nf.minimumFractionDigits = 1
        nf.maximumFractionDigits = 1
        val prefix = if (signed && value > 0.0) "+" else ""
        return "$prefix${nf.format(value)}%"
    }

    fun quantity(value: Double): String {
        val nf = NumberFormat.getNumberInstance(arLocale)
        val isWhole = kotlin.math.abs(value - value.toLong().toDouble()) < 1e-4
        nf.minimumFractionDigits = if (isWhole) 0 else 2
        nf.maximumFractionDigits = if (isWhole) 0 else 2
        return nf.format(value)
    }
}
