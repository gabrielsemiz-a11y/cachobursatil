package com.cachobursatil.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cachobursatil.android.data.remote.OhlcSeries
import com.cachobursatil.android.domain.engine.ArNumberParser
import com.cachobursatil.android.domain.engine.CaucionOpportunityLevel
import com.cachobursatil.android.domain.engine.FixedIncomeAssessment
import com.cachobursatil.android.domain.engine.FixedIncomeSignal
import com.cachobursatil.android.domain.engine.Formatters
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CardDark
import com.cachobursatil.android.ui.theme.CardElevated
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CachoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardDark,
    borderColor: Color = BorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ActionPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CyanAccent,
    contentColor: Color = Color(0xFF061018),
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = CardElevated,
            disabledContentColor = TextSecondary
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ArDecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    supportingHint: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(ArNumberParser.sanitizeDecimalInput(it)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingText = supportingHint?.let { { Text(it, color = TextSecondary) } },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanAccent,
            unfocusedBorderColor = BorderSubtle,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )
}

@Composable
fun CaucionOpportunityBadge(level: CaucionOpportunityLevel, label: String) {
    val color = when (level) {
        CaucionOpportunityLevel.CONVIENE -> EmeraldGain
        CaucionOpportunityLevel.SOLO_LIQUIDEZ -> AmberAlert
        CaucionOpportunityLevel.NO_CONVIENE -> CrimsonLoss
    }
    StatusPill(text = label, color = color)
}

@Composable
fun FixedIncomeAssessmentCard(
    assessment: FixedIncomeAssessment,
    modifier: Modifier = Modifier
) {
    val color = when (assessment.signal) {
        FixedIncomeSignal.OPORTUNIDAD -> EmeraldGain
        FixedIncomeSignal.NEUTRO -> AmberAlert
        FixedIncomeSignal.ALERTA -> CrimsonLoss
    }
    CachoCard(modifier = modifier, borderColor = color.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = assessment.tipoAjusteLabel,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            StatusPill(text = assessment.veredictoCorto, color = color)
        }
        Text(
            text = "TIR: ${assessment.tirLabel} · Venc.: ${assessment.vencimientoLabel}",
            style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.SemiBold)
        )
        assessment.paridadPct?.let { par ->
            Text(
                text = "Paridad: ${Formatters.pct(par, signed = false)}",
                style = TabularNumberStyle.copy(color = TextPrimary)
            )
        }
        if (assessment.onDetailsLine.isNotBlank()) {
            Text(
                text = assessment.onDetailsLine,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Text(
            text = assessment.explicacion,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
        if (assessment.simulacionResumen.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Simulación cada 100 VN reales",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    if (assessment.precioCompra100Vn > 0.0 && assessment.valorFinal100Vn > 0.0) {
                        Text(
                            text = "Compra c/100 VN: ${Formatters.money(assessment.precioCompra100Vn, if (assessment.tipoAjusteLabel.contains("USD")) "USD" else "ARS")} → Cobro final c/100 VN: ${Formatters.money(assessment.valorFinal100Vn, if (assessment.tipoAjusteLabel.contains("USD")) "USD" else "ARS")}",
                            style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Text(
                        text = assessment.simulacionResumen,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

/**
 * Large-font-safe semicircular technical speedometer (no overlapping side labels).
 */
@Composable
fun TradingViewSpeedometer(
    score: Float, // -1f..+1f
    summaryLabel: String,
    rsi14: Double,
    trendLabel: String,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(-1f, 1f)
    val gaugeColor = when {
        clamped >= 0.2f -> EmeraldGain
        clamped <= -0.2f -> CrimsonLoss
        else -> AmberAlert
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Foto técnica del instante",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Indicadores del momento · Puede cambiar en la rueda",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(110.dp)
        ) {
            val strokeW = 16.dp.toPx()
            val diameter = minOf(size.width, size.height * 1.85f) - strokeW
            val left = (size.width - diameter) / 2f
            val top = size.height - diameter / 2f - 8.dp.toPx()
            val arcSize = Size(diameter, diameter)

            val segments = listOf(
                180f to CrimsonLoss,
                216f to CrimsonLoss.copy(alpha = 0.65f),
                252f to AmberAlert,
                288f to EmeraldGain.copy(alpha = 0.7f),
                324f to EmeraldGain
            )
            segments.forEach { (startAngle, col) ->
                drawArc(
                    color = col,
                    startAngle = startAngle,
                    sweepAngle = 33f,
                    useCenter = false,
                    topLeft = Offset(left, top),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Needle
            val angleDeg = 180.0 + ((clamped + 1f) / 2f) * 180.0
            val rad = angleDeg * PI / 180.0
            val cx = size.width / 2f
            val cy = top + diameter / 2f
            val needleLen = (diameter / 2f) - strokeW
            val ex = cx + (needleLen * cos(rad)).toFloat()
            val ey = cy + (needleLen * sin(rad)).toFloat()
            drawLine(
                color = TextPrimary,
                start = Offset(cx, cy),
                end = Offset(ex, ey),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = gaugeColor, radius = 7.dp.toPx(), center = Offset(cx, cy))
        }

        StatusPill(text = summaryLabel, color = gaugeColor)
        Text(
            text = "Tendencia $trendLabel · RSI(14): ${String.format("%.1f", rsi14)}",
            style = TabularNumberStyle.copy(color = TextSecondary)
        )
    }
}

/**
 * Interactive price chart with REAL SMA50 & SMA200 curves and touch scrub.
 */
@Composable
fun PriceHistoryChart(
    series: OhlcSeries?,
    sma50Series: List<Double?>,
    sma200Series: List<Double?>,
    modifier: Modifier = Modifier
) {
    if (series == null || series.closes.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(CardElevated, RoundedCornerShape(12.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin serie histórica suficiente para graficar. Para renta fija, revisá la TIR, la paridad y el vencimiento.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        return
    }

    val closes = series.closes
    var selectedIndex by remember(series) { mutableStateOf<Int?>(null) }

    val activeIdx = selectedIndex?.coerceIn(0, closes.lastIndex) ?: closes.lastIndex
    val activePrice = closes[activeIdx]
    val firstPrice = closes.first()
    val isUp = closes.last() >= firstPrice
    val lineColor = if (isUp) EmeraldGain else CrimsonLoss

    val allValues = buildList {
        addAll(closes)
        sma50Series.forEach { if (it != null) add(it) }
        sma200Series.forEach { if (it != null) add(it) }
    }
    val minVal = allValues.minOrNull() ?: 0.0
    val maxVal = allValues.maxOrNull() ?: 1.0
    val span = (maxVal - minVal).takeIf { it > 1e-6 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = Formatters.money(activePrice, series.currency),
                style = TabularNumberStyle.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (selectedIndex != null) "Punto ${activeIdx + 1}/${closes.size}" else "Tocá el gráfico para ver valores",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .background(CardElevated, RoundedCornerShape(12.dp))
                .padding(12.dp)
                .pointerInput(series) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        selectedIndex = (frac * closes.lastIndex).roundToInt()
                    }
                }
                .pointerInput(series) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIndex = null },
                        onHorizontalDrag = { change, _ ->
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIndex = (frac * closes.lastIndex).roundToInt()
                        }
                    )
                }
        ) {
            fun xAt(i: Int): Float =
                if (closes.size <= 1) 0f else (i.toFloat() / closes.lastIndex) * size.width

            fun yAt(v: Double): Float =
                size.height - (((v - minVal) / span).toFloat() * size.height)

            // Price path
            val pricePath = Path()
            closes.forEachIndexed { idx, v ->
                val x = xAt(idx)
                val y = yAt(v)
                if (idx == 0) pricePath.moveTo(x, y) else pricePath.lineTo(x, y)
            }
            drawPath(pricePath, color = lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

            // Real SMA50 path
            fun drawOptionalSeries(values: List<Double?>, color: Color) {
                val p = Path()
                var started = false
                values.forEachIndexed { idx, v ->
                    if (v != null && idx < closes.size) {
                        val x = xAt(idx)
                        val y = yAt(v)
                        if (!started) {
                            p.moveTo(x, y)
                            started = true
                        } else {
                            p.lineTo(x, y)
                        }
                    }
                }
                if (started) {
                    drawPath(p, color = color, style = Stroke(width = 1.6.dp.toPx()))
                }
            }

            drawOptionalSeries(sma50Series, CyanAccent.copy(alpha = 0.85f))
            drawOptionalSeries(sma200Series, AmberAlert.copy(alpha = 0.85f))

            // Scrub indicator
            selectedIndex?.let { idx ->
                val sx = xAt(idx)
                val sy = yAt(closes[idx])
                drawLine(
                    color = TextSecondary.copy(alpha = 0.6f),
                    start = Offset(sx, 0f),
                    end = Offset(sx, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(color = TextPrimary, radius = 5.dp.toPx(), center = Offset(sx, sy))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("— Precio", style = MaterialTheme.typography.labelSmall, color = lineColor)
            Text("— Media 50", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
            Text("— Media 200", style = MaterialTheme.typography.labelSmall, color = AmberAlert)
        }
    }
}
