package com.cachobursatil.android.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CaucionEstimate(
    val capital: Double,
    val tna: Double,
    val dias: Int,
    val interesBruto: Double,
    val montoFinal: Double,
    val fechaVencimiento: LocalDate
)

object CaucionCalculator {
    // Feriados nacionales inamovibles/estandar de Argentina (mes, dia)
    private val fixedArHolidays = setOf(
        1 to 1,    // Ano Nuevo
        3 to 24,   // Memoria por la Verdad y la Justicia
        4 to 2,    // Malvinas
        5 to 1,    // Dia del Trabajador
        5 to 25,   // Revolucion de Mayo
        6 to 20,   // Belgrano
        7 to 9,    // Independencia
        12 to 8,   // Inmaculada Concepcion
        12 to 25   // Navidad
    )

    fun isBusinessDayAr(date: LocalDate, extraHolidays: Set<LocalDate> = emptySet()): Boolean {
        if (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) {
            return false
        }
        if ((date.monthValue to date.dayOfMonth) in fixedArHolidays) {
            return false
        }
        return date !in extraHolidays
    }

    /**
     * Calcula dias corridos hasta el proximo dia habil bursatil en Argentina.
     * Util para caución de 1 dia habil, fin de semana (3 dias) o finde largo (4-5 dias).
     */
    fun nextBusinessDaySpan(
        from: LocalDate,
        extraHolidays: Set<LocalDate> = emptySet()
    ): Pair<Int, LocalDate> {
        var cursor = from.plusDays(1)
        while (!isBusinessDayAr(cursor, extraHolidays)) {
            cursor = cursor.plusDays(1)
        }
        val days = ChronoUnit.DAYS.between(from, cursor).toInt().coerceAtLeast(1)
        return days to cursor
    }

    /**
     * Calcula los dias corridos del proximo fin de semana o finde largo a partir de la fecha dada.
     */
    fun upcomingWeekendSpan(
        from: LocalDate,
        extraHolidays: Set<LocalDate> = emptySet()
    ): Pair<Int, LocalDate> {
        var friday = from
        while (friday.dayOfWeek != DayOfWeek.FRIDAY) {
            friday = friday.plusDays(1)
        }
        return nextBusinessDaySpan(friday, extraHolidays)
    }

    fun estimate(
        capital: Double,
        tna: Double,
        dias: Int,
        startDate: LocalDate = LocalDate.now()
    ): CaucionEstimate {
        val safeCapital = capital.coerceAtLeast(0.0)
        val safeTna = tna.coerceAtLeast(0.0)
        val safeDays = dias.coerceAtLeast(1)
        val interest = safeCapital * (safeTna / 100.0) * (safeDays.toDouble() / 365.0)
        return CaucionEstimate(
            capital = safeCapital,
            tna = safeTna,
            dias = safeDays,
            interesBruto = interest,
            montoFinal = safeCapital + interest,
            fechaVencimiento = startDate.plusDays(safeDays.toLong())
        )
    }
}
