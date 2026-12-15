package com.cachobursatil.android.domain.engine

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow

enum class FixedIncomeSignal {
    OPORTUNIDAD,  // Verde: le gana a la inflación / bajo par atractivo
    NEUTRO,       // Ámbar: empata inflación o en rango
    ALERTA        // Rojo: pierde contra inflación o paridad >= 104%
}

data class FixedIncomeAssessment(
    val ticker: String,
    val tipoAjusteLabel: String,
    val tirLabel: String,
    val margenRealInflacionPct: Double?, // null si es instrumento USD
    val paridadPct: Double?,
    val diasAlVencimiento: Long?,
    val vencimientoLabel: String,
    val onDetailsLine: String, // Bullet/Amortizable · Ley · Cupón
    val signal: FixedIncomeSignal,
    val veredictoCorto: String,
    val explicacion: String
)

object FixedIncomeEvaluator {

    fun inferAdjustmentType(ticker: String, assetType: String, currency: String, explicit: String = ""): String {
        if (explicit.isNotBlank()) return explicit.uppercase()
        val t = ticker.trim().uppercase()
        if (assetType.equals("ON", ignoreCase = true)) return "ON_USD"
        if (currency.equals("USD", ignoreCase = true) || currency.equals("CCL", ignoreCase = true)) return "USD_SOBERANO"
        return when {
            t.startsWith("TX") || t.startsWith("TZX") || t.startsWith("DICP") || t.startsWith("CUAP") || t.startsWith("PARP") -> "CER"
            t.startsWith("S") || t.startsWith("T1") || t.startsWith("T2") || t.startsWith("T3") || assetType.equals("LETRA", ignoreCase = true) -> "TASA_FIJA"
            t.startsWith("AL") || t.startsWith("GD") || t.startsWith("AE") || t.startsWith("BPY") -> "USD_SOBERANO"
            else -> "TASA_FIJA"
        }
    }

    fun evaluate(
        ticker: String,
        assetType: String,
        currency: String,
        tirPct: Double,
        paridadPct: Double,
        fechaVencimientoIso: String,
        tipoAjusteExplicit: String,
        esquemaPago: String,
        legislacion: String,
        cuponAnual: Double,
        inflationMonthlyPct: Double,
        horizon: String,
        today: LocalDate = CaucionCalculator.todayAr()
    ): FixedIncomeAssessment {
        val ajuste = inferAdjustmentType(ticker, assetType, currency, tipoAjusteExplicit)
        val maturityDate = runCatching { if (fechaVencimientoIso.isNotBlank()) LocalDate.parse(fechaVencimientoIso) else null }.getOrNull()
        val daysToMat = maturityDate?.let { ChronoUnit.DAYS.between(today, it).coerceAtLeast(0L) }
        val vencLabel = when {
            maturityDate != null && daysToMat != null -> "${maturityDate.dayOfMonth}/${maturityDate.monthValue}/${maturityDate.year} ($daysToMat días)"
            else -> "Sin vencimiento cargado"
        }

        val horizonNote = when {
            daysToMat == null -> ""
            horizon == "CORTO_PLAZO" && daysToMat > 365 -> " · Vencimiento largo para corto plazo (más volatilidad si salís antes)."
            horizon == "CORTO_PLAZO" && daysToMat <= 180 -> " · Vence dentro de tu horizonte: ideal para cobrar al vencimiento."
            daysToMat <= 365 -> " · Vencimiento corto/medio."
            else -> " · Plazo largo: sensible a cambios de tasa o paridad."
        }

        return when (ajuste) {
            "ON_USD" -> {
                val extraParts = buildList {
                    if (esquemaPago.isNotBlank()) add(if (esquemaPago == "AMORTIZABLE") "Amortizable" else "Bullet")
                    if (legislacion.isNotBlank()) add(if (legislacion == "LEY_NY") "Ley NY" else "Ley Arg.")
                    if (cuponAnual > 0.0) add("Cupón ${Formatters.pct(cuponAnual, false)}")
                }.joinToString(" · ")

                val (sig, verdict, exp) = when {
                    paridadPct >= 104.0 -> Triple(
                        FixedIncomeSignal.ALERTA,
                        "Cara · Paridad ${Formatters.pct(paridadPct, false)}",
                        "Supera el 104% sobre par: conviene rotar a una ON bajo par$horizonNote"
                    )
                    paridadPct in 1.0..99.9 -> Triple(
                        FixedIncomeSignal.OPORTUNIDAD,
                        "Oportunidad bajo par",
                        "Cotiza con descuento (${Formatters.pct(paridadPct, false)}) y TIR ${Formatters.pct(tirPct, false)} en USD$horizonNote"
                    )
                    tirPct >= 7.0 -> Triple(
                        FixedIncomeSignal.OPORTUNIDAD,
                        "Renta atractiva en USD",
                        "Paridad en rango y TIR de ${Formatters.pct(tirPct, false)} en dólares$horizonNote"
                    )
                    else -> Triple(
                        FixedIncomeSignal.NEUTRO,
                        "En rango",
                        "Cargá TIR, paridad y vencimiento para evaluar entrada o rotación$horizonNote"
                    )
                }

                FixedIncomeAssessment(
                    ticker = ticker,
                    tipoAjusteLabel = "Obligación Negociable USD",
                    tirLabel = if (tirPct > 0.0) "TIR ${Formatters.pct(tirPct, false)} USD" else "TIR sin cargar",
                    margenRealInflacionPct = null,
                    paridadPct = paridadPct.takeIf { it > 0.0 },
                    diasAlVencimiento = daysToMat,
                    vencimientoLabel = vencLabel,
                    onDetailsLine = extraParts,
                    signal = sig,
                    veredictoCorto = verdict,
                    explicacion = exp
                )
            }

            "CER" -> {
                val (sig, verdict, exp) = when {
                    tirPct >= 4.0 -> Triple(
                        FixedIncomeSignal.OPORTUNIDAD,
                        "Le gana a la inflación",
                        "Rinde CER + ${Formatters.pct(tirPct, false)} real anual$horizonNote"
                    )
                    tirPct >= 0.0 -> Triple(
                        FixedIncomeSignal.NEUTRO,
                        "Cubre inflación",
                        "Tasa real positiva leve (CER + ${Formatters.pct(tirPct, false)})$horizonNote"
                    )
                    else -> Triple(
                        FixedIncomeSignal.ALERTA,
                        "Pierde contra inflación",
                        "TIR real negativa (${Formatters.pct(tirPct, true)} sobre CER)$horizonNote"
                    )
                }
                FixedIncomeAssessment(
                    ticker = ticker,
                    tipoAjusteLabel = "Bono ajustado por CER",
                    tirLabel = "CER ${Formatters.pct(tirPct, true)}",
                    margenRealInflacionPct = tirPct / 12.0,
                    paridadPct = paridadPct.takeIf { it > 0.0 },
                    diasAlVencimiento = daysToMat,
                    vencimientoLabel = vencLabel,
                    onDetailsLine = "",
                    signal = sig,
                    veredictoCorto = verdict,
                    explicacion = exp
                )
            }

            "USD_SOBERANO" -> {
                val (sig, verdict, exp) = when {
                    paridadPct in 1.0..85.0 && tirPct >= 9.0 -> Triple(
                        FixedIncomeSignal.OPORTUNIDAD,
                        "Bajo par · Oportunidad USD",
                        "Paridad ${Formatters.pct(paridadPct, false)} con TIR ${Formatters.pct(tirPct, false)} en USD$horizonNote"
                    )
                    paridadPct >= 104.0 -> Triple(
                        FixedIncomeSignal.ALERTA,
                        "Sobre par (${Formatters.pct(paridadPct, false)})",
                        "Precio exigido por encima del valor técnico$horizonNote"
                    )
                    else -> Triple(
                        FixedIncomeSignal.NEUTRO,
                        "Soberano USD en rango",
                        "Seguimiento por TIR USD, paridad y fecha de vencimiento$horizonNote"
                    )
                }
                FixedIncomeAssessment(
                    ticker = ticker,
                    tipoAjusteLabel = "Bono Soberano USD",
                    tirLabel = if (tirPct > 0.0) "TIR ${Formatters.pct(tirPct, false)} USD" else "TIR sin cargar",
                    margenRealInflacionPct = null,
                    paridadPct = paridadPct.takeIf { it > 0.0 },
                    diasAlVencimiento = daysToMat,
                    vencimientoLabel = vencLabel,
                    onDetailsLine = "",
                    signal = sig,
                    veredictoCorto = verdict,
                    explicacion = exp
                )
            }

            else -> { // TASA_FIJA (LECAP / BONCAP)
                val temPct = if (tirPct > 0.0) {
                    ((1.0 + tirPct / 100.0).pow(1.0 / 12.0) - 1.0) * 100.0
                } else 0.0
                val realMonthlyPct = if (temPct > 0.0) {
                    (((1.0 + temPct / 100.0) / (1.0 + inflationMonthlyPct / 100.0)) - 1.0) * 100.0
                } else null

                val (sig, verdict, exp) = when {
                    realMonthlyPct == null -> Triple(
                        FixedIncomeSignal.NEUTRO,
                        "Cargá TIR para comparar",
                        "Ingresá la TIR para cruzarla contra tu inflación estimada (${Formatters.pct(inflationMonthlyPct, false)}/mes)$horizonNote"
                    )
                    realMonthlyPct > 0.2 -> Triple(
                        FixedIncomeSignal.OPORTUNIDAD,
                        "Le gana a la inflación",
                        "TEM ${Formatters.pct(temPct, false)} vs. inflación ${Formatters.pct(inflationMonthlyPct, false)} (${Formatters.pct(realMonthlyPct, true)} real/mes)$horizonNote"
                    )
                    realMonthlyPct >= -0.2 -> Triple(
                        FixedIncomeSignal.NEUTRO,
                        "Empata inflación",
                        "TEM ${Formatters.pct(temPct, false)} casi igual a la inflación esperada$horizonNote"
                    )
                    else -> Triple(
                        FixedIncomeSignal.ALERTA,
                        "Pierde contra inflación",
                        "TEM ${Formatters.pct(temPct, false)} por debajo de ${Formatters.pct(inflationMonthlyPct, false)}/mes (${Formatters.pct(realMonthlyPct, true)} real)$horizonNote"
                    )
                }

                FixedIncomeAssessment(
                    ticker = ticker,
                    tipoAjusteLabel = "Tasa fija ARS (Letra / Bono)",
                    tirLabel = if (temPct > 0.0) "TEM ${Formatters.pct(temPct, false)} · TIR ${Formatters.pct(tirPct, false)}" else "TIR sin cargar",
                    margenRealInflacionPct = realMonthlyPct,
                    paridadPct = paridadPct.takeIf { it > 0.0 },
                    diasAlVencimiento = daysToMat,
                    vencimientoLabel = vencLabel,
                    onDetailsLine = "",
                    signal = sig,
                    veredictoCorto = verdict,
                    explicacion = exp
                )
            }
        }
    }
}
