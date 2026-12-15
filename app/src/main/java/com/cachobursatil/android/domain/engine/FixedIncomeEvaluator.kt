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
    val explicacion: String,
    // Simulación exacta sobre 100 VN reales con $100.000 invertidos hoy
    val precioCompra100Vn: Double = 0.0,
    val valorFinal100Vn: Double = 0.0,
    val nominales100k: Double = 0.0,
    val cobroEstimado100k: Double = 0.0,
    val poderCompraReal100k: Double = 0.0,
    val simulacionResumen: String = ""
)

object FixedIncomeEvaluator {

    fun inferAdjustmentType(ticker: String, assetType: String, currency: String, explicit: String = ""): String {
        if (explicit.isNotBlank()) return explicit.uppercase()
        FixedIncomeCatalog.lookup(ticker)?.let { return it.tipoAjuste }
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
        today: LocalDate = CaucionCalculator.todayAr(),
        precioCompra100Vn: Double = 0.0,
        macroSourceLabel: String = ""
    ): FixedIncomeAssessment {
        val spec = FixedIncomeCatalog.lookup(ticker)
        val effectiveMatIso = fechaVencimientoIso.ifBlank { spec?.fechaVencimientoIso.orEmpty() }
        val ajuste = inferAdjustmentType(ticker, assetType, currency, tipoAjusteExplicit.ifBlank { spec?.tipoAjuste.orEmpty() })
        val effectiveCupon = if (cuponAnual > 0.0) cuponAnual else (spec?.cuponAnual ?: 0.0)
        val effectiveEsquema = esquemaPago.ifBlank { spec?.esquemaPago.orEmpty() }
        val effectiveLey = legislacion.ifBlank { spec?.legislacion.orEmpty() }

        val maturityDate = runCatching { if (effectiveMatIso.isNotBlank()) LocalDate.parse(effectiveMatIso) else null }.getOrNull()
        val daysToMat = maturityDate?.let { ChronoUnit.DAYS.between(today, it).coerceAtLeast(1L) }
        val vencLabel = when {
            maturityDate != null && daysToMat != null -> "${maturityDate.dayOfMonth}/${maturityDate.monthValue}/${maturityDate.year} ($daysToMat días)"
            effectiveMatIso.isNotBlank() -> effectiveMatIso
            else -> "Sin vencimiento cargado"
        }

        val horizonNote = when {
            daysToMat == null -> ""
            horizon == "CORTO_PLAZO" && daysToMat > 540 -> " Vencimiento largo para una cartera de corto plazo."
            horizon == "LARGO_PLAZO" && daysToMat < 90 -> " Vencimiento muy próximo; evaluá reinvertir al cobro."
            else -> ""
        }

        val extraParts = buildList {
            if (effectiveEsquema.isNotBlank()) add(if (effectiveEsquema.equals("AMORTIZABLE", true)) "Amortizable" else "Bullet")
            if (effectiveLey.isNotBlank()) add(if (effectiveLey.equals("LEY_NY", true)) "Ley NY" else "Ley Arg.")
            if (effectiveCupon > 0.0) add("Cupón ${Formatters.pct(effectiveCupon, false)}")
        }
        val onDetails = extraParts.joinToString(" · ")

        // Normalizar precio de compra por 100 VN (si Data912 trajo precio por 1 VN < 15 en ARS CER/Tasa fija, escalar a c/100 VN)
        val normalizedPrice100Vn = when {
            precioCompra100Vn <= 0.0 -> 0.0
            currency.equals("ARS", true) && precioCompra100Vn < 15.0 -> precioCompra100Vn * 100.0
            else -> precioCompra100Vn
        }

        val effectiveParidad = when {
            paridadPct > 0.0 -> paridadPct
            normalizedPrice100Vn > 0.0 && spec != null && spec.valorTecnicoHoy100Vn > 0.0 && ajuste in setOf("CER", "DUAL_CER_TAMAR", "USD_SOBERANO", "ON_USD") ->
                (normalizedPrice100Vn / spec.valorTecnicoHoy100Vn) * 100.0
            else -> 0.0
        }

        val inflationAnnualPct = (((1.0 + inflationMonthlyPct / 100.0).pow(12.0)) - 1.0) * 100.0
        val effectiveDays = (daysToMat ?: 365L).coerceAtLeast(1L)
        val simDays = effectiveDays.coerceAtMost(730L) // Para simulación legible en pesos, tope 2 años si es bono muy largo

        // Cálculo exacto sobre 100 Nominales Reales (c/100 VN)
        var valorFinal100Vn = 0.0
        var computedTirPct = tirPct

        when (ajuste) {
            "CER", "DUAL_CER_TAMAR" -> {
                val baseTecnico = spec?.valorTecnicoHoy100Vn ?: 100.0
                val inflFactor = (1.0 + inflationMonthlyPct / 100.0).pow(effectiveDays / 30.4375)
                val realSpread = if (tirPct > 0.0) tirPct else (spec?.tirReferenciaPct ?: 7.5)
                val spreadFactor = (1.0 + realSpread / 100.0).pow(effectiveDays / 365.0)
                valorFinal100Vn = baseTecnico * inflFactor * if (effectiveParidad > 0.0) 1.0 else spreadFactor
                if (normalizedPrice100Vn > 0.0 && valorFinal100Vn > 0.0) {
                    val nominalTir = ((valorFinal100Vn / normalizedPrice100Vn).pow(365.0 / effectiveDays) - 1.0) * 100.0
                    val realTirOverInf = (((1.0 + nominalTir / 100.0) / (1.0 + inflationAnnualPct / 100.0)) - 1.0) * 100.0
                    if (tirPct <= 0.0) computedTirPct = realTirOverInf
                } else if (computedTirPct <= 0.0) {
                    computedTirPct = spec?.tirReferenciaPct ?: 0.0
                }
            }
            "TASA_FIJA" -> {
                valorFinal100Vn = when {
                    spec != null && spec.valorFinal100Vn > 0.0 -> spec.valorFinal100Vn
                    tirPct > 0.0 && normalizedPrice100Vn > 0.0 ->
                        normalizedPrice100Vn * (1.0 + tirPct / 100.0).pow(effectiveDays / 365.0)
                    spec != null && spec.tirReferenciaPct > 0.0 && normalizedPrice100Vn > 0.0 ->
                        normalizedPrice100Vn * (1.0 + spec.tirReferenciaPct / 100.0).pow(effectiveDays / 365.0)
                    else -> 0.0
                }
                if (computedTirPct <= 0.0) {
                    computedTirPct = if (normalizedPrice100Vn > 0.0 && valorFinal100Vn > normalizedPrice100Vn) {
                        ((valorFinal100Vn / normalizedPrice100Vn).pow(365.0 / effectiveDays) - 1.0) * 100.0
                    } else {
                        spec?.tirReferenciaPct ?: 0.0
                    }
                }
            }
            else -> { // USD_SOBERANO / ON_USD
                val remainingYears = effectiveDays / 365.0
                valorFinal100Vn = 100.0 + (effectiveCupon * remainingYears.coerceAtMost(5.0))
                if (computedTirPct <= 0.0) {
                    computedTirPct = if (normalizedPrice100Vn > 0.0 && valorFinal100Vn > normalizedPrice100Vn) {
                        ((valorFinal100Vn / normalizedPrice100Vn).pow(365.0 / effectiveDays) - 1.0) * 100.0
                    } else {
                        spec?.tirReferenciaPct ?: 0.0
                    }
                }
            }
        }

        // Simulación sobre $100.000 (o US$ 100.000 / proporcional en USD)
        val simCapital = 100_000.0
        var nominales100k = 0.0
        var cobro100k = 0.0
        var poderReal100k = 0.0
        var simResumen = ""

        if (normalizedPrice100Vn > 0.0 && valorFinal100Vn > 0.0) {
            nominales100k = (simCapital / normalizedPrice100Vn) * 100.0
            val finalAtHorizon = if (effectiveDays > simDays && ajuste in setOf("CER", "DUAL_CER_TAMAR")) {
                val baseTecnico = spec?.valorTecnicoHoy100Vn ?: 100.0
                baseTecnico * (1.0 + inflationMonthlyPct / 100.0).pow(simDays / 30.4375)
            } else if (effectiveDays > simDays && ajuste == "TASA_FIJA") {
                normalizedPrice100Vn * (1.0 + computedTirPct.coerceAtLeast(0.0) / 100.0).pow(simDays / 365.0)
            } else {
                valorFinal100Vn
            }
            cobro100k = simCapital * (finalAtHorizon / normalizedPrice100Vn)
            val infPeriod = (1.0 + inflationMonthlyPct / 100.0).pow(simDays / 30.4375)
            poderReal100k = if (currency.equals("ARS", true)) cobro100k / infPeriod else cobro100k
            val plazoTexto = if (effectiveDays > simDays) "a 24 meses" else "al vencimiento ($effectiveDays días)"
            simResumen = if (currency.equals("ARS", true)) {
                "Si invertís $ 100.000 hoy a ${Formatters.ars(normalizedPrice100Vn, true)} c/100 VN, comprás ${Formatters.quantity(nominales100k)} VN. Con una inflación prevista de ${Formatters.pct(inflationMonthlyPct, false)} mensual${if (macroSourceLabel.isNotBlank()) " ($macroSourceLabel)" else ""}, $plazoTexto cobrarías aprox. ${Formatters.ars(cobro100k)} (equivalente a ${Formatters.ars(poderReal100k)} de poder de compra hoy)."
            } else {
                "Comprando a ${Formatters.usd(normalizedPrice100Vn)} c/100 VN, cada 100 VN pagan aprox. ${Formatters.usd(valorFinal100Vn)} entre capital y cupones hasta el vencimiento."
            }
        }

        if (ajuste == "ON_USD" || ajuste == "USD_SOBERANO") {
            val tipoLabel = if (ajuste == "ON_USD") "Obligación Negociable en USD" else "Bono Soberano en USD"
            val (sig, verdict, exp) = when {
                effectiveParidad >= 104.0 -> Triple(
                    FixedIncomeSignal.ALERTA,
                    "Paridad > 104% (caro)",
                    "Cotiza sobre la par (${Formatters.pct(effectiveParidad, false)}). Si rescata o se amortiza a 100 VN perdés capital en dólares."
                )
                effectiveParidad in 100.0..103.99 -> Triple(
                    FixedIncomeSignal.NEUTRO,
                    "Sobre la par",
                    "Paridad levemente sobre 100% (${Formatters.pct(effectiveParidad, false)}). Verificá que la TIR en USD compense el sobreprecio."
                )
                effectiveParidad in 1.0..99.99 && computedTirPct >= 7.0 -> Triple(
                    FixedIncomeSignal.OPORTUNIDAD,
                    "Bajo par + TIR atractiva",
                    "Cotiza bajo la par (${Formatters.pct(effectiveParidad, false)}) con TIR de ${Formatters.pct(computedTirPct, false)} en USD."
                )
                computedTirPct >= 8.0 -> Triple(
                    FixedIncomeSignal.OPORTUNIDAD,
                    "Renta atractiva en USD",
                    "Rinde ${Formatters.pct(computedTirPct, false)} anual en dólares sobre los 100 VN.$horizonNote"
                )
                computedTirPct > 0.0 -> Triple(
                    FixedIncomeSignal.NEUTRO,
                    "Renta moderada USD",
                    "Rinde ${Formatters.pct(computedTirPct, false)} anual en dólares.$horizonNote"
                )
                else -> Triple(
                    FixedIncomeSignal.NEUTRO,
                    "Revisar TIR y paridad",
                    "Ingresá el precio y la paridad para calcular el cobro exacto sobre 100 VN."
                )
            }
            return FixedIncomeAssessment(
                ticker = ticker.uppercase(),
                tipoAjusteLabel = tipoLabel,
                tirLabel = if (computedTirPct > 0.0) "${Formatters.pct(computedTirPct, false)} USD" else "A calcular",
                margenRealInflacionPct = null,
                paridadPct = effectiveParidad.takeIf { it > 0.0 },
                diasAlVencimiento = daysToMat,
                vencimientoLabel = vencLabel,
                onDetailsLine = onDetails,
                signal = sig,
                veredictoCorto = verdict,
                explicacion = exp + horizonNote,
                precioCompra100Vn = normalizedPrice100Vn,
                valorFinal100Vn = valorFinal100Vn,
                nominales100k = nominales100k,
                cobroEstimado100k = cobro100k,
                poderCompraReal100k = poderReal100k,
                simulacionResumen = simResumen
            )
        }

        if (ajuste == "CER" || ajuste == "DUAL_CER_TAMAR") {
            val tipoLbl = if (ajuste == "DUAL_CER_TAMAR") "Bono Dual (CER o TAMAR + 3%)" else "Bono ajustado por CER"
            val (sig, verdict, exp) = when {
                computedTirPct >= 6.0 -> Triple(
                    FixedIncomeSignal.OPORTUNIDAD,
                    "CER + ${Formatters.pct(computedTirPct, false)}",
                    "Ajusta por inflación y suma un premio real de ${Formatters.pct(computedTirPct, false)} anual sobre los 100 VN.${spec?.notaLicitacion?.takeIf { it.isNotBlank() }?.let { " ($it)." } ?: ""}"
                )
                computedTirPct > 0.0 -> Triple(
                    FixedIncomeSignal.OPORTUNIDAD,
                    "Le gana a la inflación",
                    "Ajusta el capital por CER y paga ${Formatters.pct(computedTirPct, false)} anual real por encima de la inflación."
                )
                computedTirPct == 0.0 -> Triple(
                    FixedIncomeSignal.NEUTRO,
                    "Cubre inflación",
                    "Acompaña la evolución del CER (${Formatters.pct(inflationMonthlyPct, false)} mensual esperado)."
                )
                else -> Triple(
                    FixedIncomeSignal.ALERTA,
                    "CER negativo (${Formatters.pct(computedTirPct)})",
                    "Por pagar sobre la par, su tasa real queda por debajo de la inflación."
                )
            }
            return FixedIncomeAssessment(
                ticker = ticker.uppercase(),
                tipoAjusteLabel = tipoLbl,
                tirLabel = if (computedTirPct != 0.0) "CER ${Formatters.pct(computedTirPct, true)}" else "CER + 0,0%",
                margenRealInflacionPct = computedTirPct,
                paridadPct = effectiveParidad.takeIf { it > 0.0 },
                diasAlVencimiento = daysToMat,
                vencimientoLabel = vencLabel,
                onDetailsLine = onDetails,
                signal = sig,
                veredictoCorto = verdict,
                explicacion = exp + horizonNote,
                precioCompra100Vn = normalizedPrice100Vn,
                valorFinal100Vn = valorFinal100Vn,
                nominales100k = nominales100k,
                cobroEstimado100k = cobro100k,
                poderCompraReal100k = poderReal100k,
                simulacionResumen = simResumen
            )
        }

        // TASA_FIJA (LECAP / BONCAP / BONTE)
        val temPct = if (computedTirPct > 0.0) {
            (((1.0 + computedTirPct / 100.0).pow(1.0 / 12.0)) - 1.0) * 100.0
        } else 0.0
        val realMonthlyPct = if (temPct > 0.0) temPct - inflationMonthlyPct else 0.0

        val (sig, verdict, exp) = when {
            temPct <= 0.0 -> Triple(
                FixedIncomeSignal.NEUTRO,
                "Completar tasa",
                "Falta confirmar el valor final de emisión c/100 VN para comparar la TEM contra la inflación (${Formatters.pct(inflationMonthlyPct, false)})."
            )
            realMonthlyPct >= 0.25 -> Triple(
                FixedIncomeSignal.OPORTUNIDAD,
                "Le gana a la inflación",
                "Rinde ${Formatters.pct(temPct, false)} mensual efectiva (~${Formatters.pct(computedTirPct, false)} TEA) frente a una inflación prevista de ${Formatters.pct(inflationMonthlyPct, false)} mensual."
            )
            realMonthlyPct >= -0.15 -> Triple(
                FixedIncomeSignal.NEUTRO,
                "Empata inflación",
                "Su rendimiento mensual (${Formatters.pct(temPct, false)}) queda prácticamente empatado con la inflación esperada (${Formatters.pct(inflationMonthlyPct, false)})."
            )
            else -> Triple(
                FixedIncomeSignal.ALERTA,
                "Pierde contra inflación",
                "Rinde ${Formatters.pct(temPct, false)} mensual y queda ${Formatters.pct(-realMonthlyPct, false)} por debajo de la inflación prevista."
            )
        }

        return FixedIncomeAssessment(
            ticker = ticker.uppercase(),
            tipoAjusteLabel = "Tasa fija en pesos",
            tirLabel = if (temPct > 0.0) "${Formatters.pct(temPct, false)} mensual (${Formatters.pct(computedTirPct, false)} anual)" else "Sin tasa cargada",
            margenRealInflacionPct = if (temPct > 0.0) realMonthlyPct else null,
            paridadPct = effectiveParidad.takeIf { it > 0.0 },
            diasAlVencimiento = daysToMat,
            vencimientoLabel = vencLabel,
            onDetailsLine = onDetails,
            signal = sig,
            veredictoCorto = verdict,
            explicacion = exp + horizonNote,
            precioCompra100Vn = normalizedPrice100Vn,
            valorFinal100Vn = valorFinal100Vn,
            nominales100k = nominales100k,
            cobroEstimado100k = cobro100k,
            poderCompraReal100k = poderReal100k,
            simulacionResumen = simResumen
        )
    }
}
