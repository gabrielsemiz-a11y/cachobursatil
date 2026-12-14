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
    private val fixedArHolidays = setOf(
        1 to 1,
        3 to 24,
        4 to 2,
        5 to 1,
        5 to 25,
        6 to 20,
        7 to 9,
        12 to 8,
        12 to 25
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
