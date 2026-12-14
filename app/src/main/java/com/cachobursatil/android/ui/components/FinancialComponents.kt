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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        shape = RoundedCornerShape(14.dp),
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
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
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
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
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
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .width(220.dp)
                .height(124.dp)
        ) {
            val stroke = 16.dp.toPx()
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
        Text(
            text = gaugeLabel.uppercase(),
            color = labelColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Venta fuerte · Vender · Mantener · Compra · Compra fuerte",
            color = TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Paso 3 · Salubridad de Cartera", style = MaterialTheme.typography.titleMedium)
                Text("Evaluación en 4 ejes clave", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = "${health.scoreTotal}/100",
                style = TabularNumberStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = scoreColor
            )
        }

        HealthAxisRow("Núcleo y Megatendencias (Fink)", health.finkScore, CyanAccent)
        HealthAxisRow("Calidad Empresarial (Buffett)", health.buffettScore, EmeraldGain)
        HealthAxisRow("Renta Fija y Paridad (Dumrauf/IAMC)", health.dumraufScore, AmberWarn)
        HealthAxisRow("Eficiencia de Liquidez", health.liquidezScore, EmeraldGain)

        Text(
            text = health.diagnostico,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Prioridades sugeridas:", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
            health.prioridades.forEach { p ->
                Text("• $p", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun HealthAxisRow(label: String, score: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${(score * 100).toInt()}%",
                style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
        }
        LinearProgressIndicator(
            progress = { score.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = BgSurfaceElevated
        )
    }
}
