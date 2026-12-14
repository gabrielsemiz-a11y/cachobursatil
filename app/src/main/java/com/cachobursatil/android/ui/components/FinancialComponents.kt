package com.cachobursatil.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.remote.YahooChartSeries
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.domain.engine.PortfolioHealthReport
import com.cachobursatil.android.ui.theme.AmberWarn
import com.cachobursatil.android.ui.theme.BgSurface
import com.cachobursatil.android.ui.theme.BgSurfaceElevated
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object Formatters {
    private val arLocale = Locale("es", "AR")

    fun ars(value: Double): String {
        val nf = NumberFormat.getNumberInstance(arLocale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        return "$ ${nf.format(value)}"
    }

    fun usd(value: Double): String {
        val nf = NumberFormat.getNumberInstance(arLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "US$ ${nf.format(value)}"
    }

    fun num(value: Double, decimals: Int = 2): String {
        val nf = NumberFormat.getNumberInstance(arLocale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return nf.format(value)
    }

    fun pct(value: Double, withSign: Boolean = false): String {
        val sign = if (withSign && value > 0.0) "+" else ""
        return "$sign${num(value, 1)}%"
    }
}

@Composable
fun CachoCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BgSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = EmeraldGain
) {
    val bg = if (selected) accent.copy(alpha = 0.22f) else BgSurfaceElevated
    val border = if (selected) accent else BorderSubtle
    val txt = if (selected) accent else TextSecondary
    Box(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = txt,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PriceChartCard(
    ticker: String,
    series: YahooChartSeries,
    soporte20d: Double,
    sma50: Double?,
    sma200: Double?
) {
    var expanded by remember { mutableStateOf(false) }

    CachoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Gráfico de Precio · $ticker", style = MaterialTheme.typography.titleMedium)
                Text("Últimas 90 ruedas · Soporte y medias", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { expanded = true }) {
                Text("Ampliar", color = CyanAccent)
            }
        }
        PriceLineCanvas(
            closes = series.closes.takeLast(90),
            soporte20d = soporte20d,
            sma50 = sma50,
            sma200 = sma200,
            height = 200.dp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("— Precio", fontSize = 11.sp, color = EmeraldGain)
            if (sma50 != null) Text("— SMA50", fontSize = 11.sp, color = CyanAccent)
            if (sma200 != null) Text("— SMA200", fontSize = 11.sp, color = AmberWarn)
            Text("-- Soporte 20d", fontSize = 11.sp, color = TextSecondary)
        }
    }

    if (expanded) {
        AlertDialog(
            onDismissRequest = { expanded = false },
            title = { Text("$ticker (${series.currency}) · Vista ampliada") },
            text = {
                PriceLineCanvas(
                    closes = series.closes.takeLast(180),
                    soporte20d = soporte20d,
                    sma50 = sma50,
                    sma200 = sma200,
                    height = 280.dp
                )
            },
            confirmButton = {
                Button(onClick = { expanded = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun PriceLineCanvas(
    closes: List<Double>,
    soporte20d: Double,
    sma50: Double?,
    sma200: Double?,
    height: Dp
) {
    if (closes.size < 2) return
    val minV = listOfNotNull(closes.minOrNull(), soporte20d, sma50, sma200).minOrNull() ?: 0.0
    val maxV = listOfNotNull(closes.maxOrNull(), soporte20d, sma50, sma200).maxOrNull() ?: 1.0
    val range = (maxV - minV).coerceAtLeast(0.0001)
    val isUp = closes.last() >= closes.first()
    val lineColor = if (isUp) EmeraldGain else CrimsonLoss

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(BgSurfaceElevated)
            .padding(10.dp)
    ) {
        val w = size.width
        val h = size.height
        val stepX = w / (closes.size - 1).coerceAtLeast(1)

        fun yFor(v: Double): Float = (h - ((v - minV) / range * h)).toFloat().coerceIn(0f, h)

        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val ySup = yFor(soporte20d)
        drawLine(
            color = TextSecondary.copy(alpha = 0.7f),
            start = Offset(0f, ySup),
            end = Offset(w, ySup),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = dash
        )
        sma50?.let { s50 ->
            val y50 = yFor(s50)
            drawLine(color = CyanAccent.copy(alpha = 0.7f), start = Offset(0f, y50), end = Offset(w, y50), strokeWidth = 1.5.dp.toPx())
        }
        sma200?.let { s200 ->
            val y200 = yFor(s200)
            drawLine(color = AmberWarn.copy(alpha = 0.7f), start = Offset(0f, y200), end = Offset(w, y200), strokeWidth = 1.5.dp.toPx())
        }

        val path = Path()
        closes.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = yFor(value)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun TradingViewGauge(
    gaugeCode: String,
    gaugeLabel: String,
    modifier: Modifier = Modifier
) {
    val angleDeg = when (gaugeCode) {
        "VENTA_FUERTE" -> 162f
        "VENDER" -> 126f
        "MANTENER" -> 90f
        "COMPRA" -> 54f
        "COMPRA_FUERTE" -> 18f
        else -> 90f
    }
    val labelColor = when (gaugeCode) {
        "VENTA_FUERTE", "VENDER" -> CrimsonLoss
        "COMPRA", "COMPRA_FUERTE" -> EmeraldGain
        else -> AmberWarn
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Mantener", color = AmberWarn, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.width(56.dp)) {
                Text("Vender", color = Color(0xFFF97316), fontSize = 10.sp)
                Text("Venta\nfuerte", color = CrimsonLoss, fontSize = 10.sp, lineHeight = 12.sp)
            }
            Canvas(
                modifier = Modifier
                    .width(190.dp)
                    .height(106.dp)
            ) {
                val stroke = 14.dp.toPx()
                val arcSize = Size(size.width - stroke * 2, (size.width - stroke * 2))
                val topLeft = Offset(stroke, stroke)
                val segments = listOf(
                    Triple(180f, 34f, CrimsonLoss),
                    Triple(216f, 34f, Color(0xFFF97316)),
                    Triple(252f, 36f, AmberWarn),
                    Triple(290f, 34f, Color(0xFF34D399)),
                    Triple(326f, 34f, EmeraldGain)
                )
                segments.forEach { (start, sweep, color) ->
                    drawArc(
                        color = color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                }
                val cx = size.width / 2f
                val cy = topLeft.y + arcSize.height / 2f
                val rad = (180f + (180f - angleDeg)) * (PI / 180.0)
                val needleLen = arcSize.width * 0.38f
                val ex = cx + (needleLen * cos(rad)).toFloat()
                val ey = cy + (needleLen * sin(rad)).toFloat()

                drawLine(
                    color = TextPrimary,
                    start = Offset(cx, cy),
                    end = Offset(ex, ey),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = labelColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(56.dp)) {
                Text("Compra", color = Color(0xFF34D399), fontSize = 10.sp)
                Text("Compra\nfuerte", color = EmeraldGain, fontSize = 10.sp, lineHeight = 12.sp)
            }
        }
        Text(
            text = gaugeLabel,
            color = labelColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text("TradingView Técnico", color = TextSecondary, fontSize = 11.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepthSelectorRow(
    selected: AnalysisDepth,
    onSelect: (AnalysisDepth) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Profundidad del análisis",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalysisDepth.entries.forEach { depth ->
                SelectablePill(
                    label = depth.label,
                    selected = depth == selected,
                    onClick = { onSelect(depth) },
                    accent = CyanAccent
                )
            }
        }
    }
}

@Composable
fun EvaluationCriteriaCard(
    criteria: EvaluationCriteriaConfig,
    onChange: (EvaluationCriteriaConfig) -> Unit
) {
    CachoCard {
        SectionHeader(
            title = "Criterios de evaluación",
            subtitle = "Elegí qué enfoques incluir en tus análisis y auditorías"
        )
        CriteriaCheckRow("Calidad y valor (Warren Buffett)", criteria.buffett) {
            onChange(criteria.copy(buffett = it))
        }
        CriteriaCheckRow("Megatendencias y núcleo (Larry Fink)", criteria.fink) {
            onChange(criteria.copy(fink = it))
        }
        CriteriaCheckRow("Renta fija, TIR y paridad (Dumrauf / IAMC)", criteria.dumraufIamc) {
            onChange(criteria.copy(dumraufIamc = it))
        }
        CriteriaCheckRow("Margen de seguridad y diversificación (Graham / Bogle / Dalio)", criteria.grahamBogleDalio) {
            onChange(criteria.copy(grahamBogleDalio = it))
        }
        CriteriaCheckRow("Análisis técnico y soportes (TradingView)", criteria.tecnicoTradingView) {
            onChange(criteria.copy(tecnicoTradingView = it))
        }
        CriteriaCheckRow("Noticias recientes (últimos 3 días)", criteria.noticiasRecientes3d) {
            onChange(criteria.copy(noticiasRecientes3d = it))
        }
    }
}

@Composable
private fun CriteriaCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = EmeraldGain,
                uncheckedColor = TextSecondary
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SalubridadCard(health: PortfolioHealthReport) {
    val scoreColor = when {
        health.scoreTotal >= 80 -> EmeraldGain
        health.scoreTotal >= 60 -> AmberWarn
        else -> CrimsonLoss
    }
    CachoCard(borderColor = scoreColor.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Anillo circular (estilo prototipo)
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(104.dp)) {
                    val stroke = 10.dp.toPx()
                    drawArc(
                        color = BgSurfaceElevated,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = (health.scoreTotal.coerceIn(0, 100) / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Salubridad", fontSize = 10.sp, color = TextSecondary)
                    Text(
                        text = "${health.scoreTotal}/100",
                        style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = scoreColor
                    )
                }
            }

            // 4 barras horizontales a la derecha
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HealthAxisRow("Fink", health.finkScore, EmeraldGain)
                HealthAxisRow("Buffett", health.buffettScore, AmberWarn)
                HealthAxisRow("Dumrauf", health.dumraufScore, CyanAccent)
                HealthAxisRow("Liquidez", health.liquidezScore, EmeraldGain)
            }
        }

        Text(
            text = health.diagnostico,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Prioridades sugeridas:", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
            health.prioridades.forEach { p ->
                Text("• $p", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun HealthAxisRow(label: String, score: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "${(score * 100).toInt()}%",
                style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
        }
        LinearProgressIndicator(
            progress = { score.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = BgSurfaceElevated
        )
    }
}
