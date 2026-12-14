package com.cachobursatil.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.CoralNegative
import com.cachobursatil.android.ui.theme.EmeraldPositive
import com.cachobursatil.android.ui.theme.HairlineBorder
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.SlateSurface
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MetricPill(
    label: String,
    value: String,
    accent: Color = EmeraldPositive,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = SlateSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                style = TabularNumberStyle
            )
        }
    }
}

enum class TechnicalGaugeSignal(
    val label: String,
    val angleDeg: Float,
    val color: Color
) {
    VENTA_FUERTE("Venta fuerte", 198f, CoralNegative),
    VENDER("Vender", 234f, Color(0xFFF97316)),
    MANTENER("Mantener", 270f, TextSecondary),
    COMPRA("Compra", 306f, Color(0xFF34D399)),
    COMPRA_FUERTE("Compra fuerte", 342f, EmeraldPositive);

    companion object {
        fun fromCode(code: String): TechnicalGaugeSignal {
            return entries.firstOrNull { it.name == code } ?: MANTENER
        }
    }
}

@Composable
fun TradingViewGauge(
    signal: TechnicalGaugeSignal,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Venta fuerte", color = CoralNegative, fontSize = 11.sp)
                Text("Mantener", color = TextSecondary, fontSize = 11.sp)
                Text("Compra fuerte", color = EmeraldPositive, fontSize = 11.sp)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.size(width = 220.dp, height = 115.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, (size.width - strokeWidth))
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val segments = listOf(
                        CoralNegative,
                        Color(0xFFF97316),
                        Color(0xFF6E7681),
                        Color(0xFF34D399),
                        EmeraldPositive
                    )
                    val sweep = 32f
                    segments.forEachIndexed { idx, color ->
                        val start = 180f + idx * 36f + 2f
                        drawArc(
                            color = color,
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    val center = Offset(size.width / 2f, size.height - 6.dp.toPx())
                    val radius = (size.width / 2f) - strokeWidth - 10.dp.toPx()
                    val rad = (signal.angleDeg * PI / 180.0)
                    val tip = Offset(
                        x = center.x + (radius * cos(rad)).toFloat(),
                        y = center.y + (radius * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = signal.color,
                        start = center,
                        end = tip,
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = TextPrimary, radius = 6.dp.toPx(), center = center)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = signal.label,
                color = signal.color,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Indicador técnico TradingView",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun SalubridadCard(
    score: Int,
    fink: Float,
    buffett: Float,
    dumrauf: Float,
    liquidez: Float,
    modifier: Modifier = Modifier
) {
    val ringColor = when {
        score >= 75 -> EmeraldPositive
        score >= 50 -> AmberAlert
        else -> CoralNegative
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val stroke = 10.dp.toPx()
                    drawArc(
                        color = SlateSurface,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (score.coerceIn(0, 100) / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$score",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumberStyle
                    )
                    Text("/100", color = TextSecondary, fontSize = 11.sp)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AxisBar("Núcleo (Fink)", fink, EmeraldPositive)
                AxisBar("Calidad (Buffett)", buffett, AmberAlert)
                AxisBar("Renta fija (Dumrauf)", dumrauf, EmeraldPositive)
                AxisBar("Liquidez / Caución", liquidez, Color(0xFF38BDF8))
            }
        }
    }
}

@Composable
private fun AxisBar(label: String, progress: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(SlateSurface, RoundedCornerShape(3.dp)),
            color = color,
            trackColor = SlateSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepthSelectorRow(
    selected: AnalysisDepth,
    onSelect: (AnalysisDepth) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        AnalysisDepth.entries.forEachIndexed { idx, depth ->
            SegmentedButton(
                selected = selected == depth,
                onClick = { onSelect(depth) },
                shape = SegmentedButtonDefaults.itemShape(idx, AnalysisDepth.entries.size),
                label = { Text(depth.label, fontSize = 12.sp) }
            )
        }
    }
}

@Composable
fun EvaluationCriteriaCard(
    criteria: EvaluationCriteriaConfig,
    onUpdate: (EvaluationCriteriaConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Criterios de evaluación",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(6.dp))
            CriteriaRow("Calidad y valor (Warren Buffett)", criteria.buffett) {
                onUpdate(criteria.copy(buffett = it))
            }
            CriteriaRow("Megatendencias y cartera núcleo (Larry Fink)", criteria.fink) {
                onUpdate(criteria.copy(fink = it))
            }
            CriteriaRow("Renta fija, TIR y paridad (Dumrauf / IAMC)", criteria.dumraufIamc) {
                onUpdate(criteria.copy(dumraufIamc = it))
            }
            CriteriaRow("Margen de seguridad y diversificación (Graham / Bogle / Dalio)", criteria.grahamBogleDalio) {
                onUpdate(criteria.copy(grahamBogleDalio = it))
            }
            CriteriaRow("Análisis técnico y soportes (TradingView / RSI / Medias)", criteria.tecnicoTradingView) {
                onUpdate(criteria.copy(tecnicoTradingView = it))
            }
            CriteriaRow("Noticias recientes (últimos 3 días)", criteria.noticiasRecientes3d) {
                onUpdate(criteria.copy(noticiasRecientes3d = it))
            }
        }
    }
}

@Composable
private fun CriteriaRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = EmeraldPositive)
        )
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 13.sp
        )
    }
}
