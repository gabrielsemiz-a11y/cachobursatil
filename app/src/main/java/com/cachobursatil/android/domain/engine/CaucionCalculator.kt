package com.cachobursatil.android.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class CaucionOpportunityLevel {
    CONVIENE,        // Verde: tasa real positiva / atractiva neta
    SOLO_LIQUIDEZ,   // Ámbar: debajo de inflación pero rinde neto positivo
    NO_CONVIENE      // Rojo/Gris: sin tasa en vivo o arancel come el rendimiento
}

data class CaucionEstimate(
    val capital: Double,
    val tnaPct: Double,
    val plazoDias: Int,
    val interesBruto: Double,
    val arancelEstimado: Double,
    val interesNeto: Double,
    val montoFinal: Double,
    val temEquivalentePct: Double,
    val fechaInicioIso: String,
    val fechaVencimientoIso: String,
    val fechaVencimientoDisplay: String,
    val opportunityLevel: CaucionOpportunityLevel,
    val opportunityLabel: String,
    val opportunityReason: String
)

object CaucionCalculator {
    private val arZone = ZoneId.of("America/Argentina/Buenos_Aires")
    private val displayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private val fixedHolidays = setOf(
        1 to 1, 3 to 24, 4 to 2, 5 to 1, 5 to 25, 6 to 20, 7 to 9, 12 to 8, 12 to 25
    )

    fun todayAr(): LocalDate = LocalDate.now(arZone)

    fun isBusinessDay(date: LocalDate): Boolean {
        if (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) return false
        return (date.monthValue to date.dayOfMonth) !in fixedHolidays
    }

    fun nextBusinessDay(from: LocalDate = todayAr()): LocalDate {
        var d = from.plusDays(1)
        while (!isBusinessDay(d)) {
            d = d.plusDays(1)
        }
        return d
    }

    fun shiftToBusinessDay(target: LocalDate): LocalDate {
        var d = target
        while (!isBusinessDay(d)) {
            d = d.plusDays(1)
        }
        return d
    }

    fun nextBusinessDaySpan(from: LocalDate = todayAr()): Int {
        val next = nextBusinessDay(from)
        return (next.toEpochDay() - from.toEpochDay()).toInt().coerceAtLeast(1)
    }

    fun estimate(
        capital: Double,
        tnaPct: Double,
        requestedDays: Int,
        inflationMonthlyPct: Double,
        caucionFeeAnnualizedPct: Double = 0.25,
        startDate: LocalDate = todayAr()
    ): CaucionEstimate {
        val safeCap = capital.coerceAtLeast(0.0)
        val rawTarget = startDate.plusDays(requestedDays.coerceAtLeast(1).toLong())
        val maturity = shiftToBusinessDay(rawTarget)
        val actualDays = (maturity.toEpochDay() - startDate.toEpochDay()).toInt().coerceAtLeast(1)

        if (tnaPct <= 0.0) {
            return CaucionEstimate(
                capital = safeCap,
                tnaPct = 0.0,
                plazoDias = actualDays,
                interesBruto = 0.0,
                arancelEstimado = 0.0,
                interesNeto = 0.0,
                montoFinal = safeCap,
                temEquivalentePct = 0.0,
                fechaInicioIso = startDate.toString(),
                fechaVencimientoIso = maturity.toString(),
                fechaVencimientoDisplay = maturity.format(displayFmt),
                opportunityLevel = CaucionOpportunityLevel.NO_CONVIENE,
                opportunityLabel = "Sin tasa en vivo",
                opportunityReason = "Esperá a que haya operaciones reales en BYMA dentro de la última hora."
            )
        }

        val interesBruto = safeCap * (tnaPct / 100.0) * (actualDays / 365.0)
        // Arancel típico de caución + derechos de mercado (proporcional al plazo, con piso mínimo simbólico)
        val arancelEstimado = safeCap * (caucionFeeAnnualizedPct / 100.0) * (actualDays / 365.0)
        val interesNeto = interesBruto - arancelEstimado
        val montoFinal = safeCap + interesNeto.coerceAtLeast(0.0)
        val temEq = (tnaPct * (30.0 / 365.0))

        val (level, label, reason) = when {
            safeCap > 0.0 && interesNeto <= 1.0 -> Triple(
                CaucionOpportunityLevel.NO_CONVIENE,
                "No conviene a este plazo",
                "El arancel consume casi todo el rendimiento con este monto y plazo."
            )
            temEq >= inflationMonthlyPct * 0.98 -> Triple(
                CaucionOpportunityLevel.CONVIENE,
                "Conviene caucionar",
                "Tasa real competitiva (${Formatters.pct(temEq, false)} mensual frente a ${Formatters.pct(inflationMonthlyPct, false)} de inflación estimada)."
            )
            else -> Triple(
                CaucionOpportunityLevel.SOLO_LIQUIDEZ,
                "Solo para estacionar liquidez",
                "Rinde ${Formatters.pct(temEq, false)}/mes (bajo inflación), útil solo para no dejar pesos parados al 0%."
            )
        }

        return CaucionEstimate(
            capital = safeCap,
            tnaPct = tnaPct,
            plazoDias = actualDays,
            interesBruto = interesBruto,
            arancelEstimado = arancelEstimado,
            interesNeto = interesNeto,
            montoFinal = montoFinal,
            temEquivalentePct = temEq,
            fechaInicioIso = startDate.toString(),
            fechaVencimientoIso = maturity.toString(),
            fechaVencimientoDisplay = maturity.format(displayFmt),
            opportunityLevel = level,
            opportunityLabel = label,
            opportunityReason = reason
        )
    }
}
