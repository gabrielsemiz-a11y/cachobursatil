package com.cachobursatil.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.cachobursatil.android.data.local.PortfolioReviewEntity
import com.cachobursatil.android.domain.engine.AuditActionType
import com.cachobursatil.android.domain.engine.AuditRecommendation
import com.cachobursatil.android.domain.engine.Formatters
import com.cachobursatil.android.domain.engine.PortfolioHealthReport
import com.cachobursatil.android.ui.components.ActionPillButton
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.SectionTitle
import com.cachobursatil.android.ui.components.StatusPill
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CanvasDark
import com.cachobursatil.android.ui.theme.CardDark
import com.cachobursatil.android.ui.theme.CardElevated
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ArgentinaZone: ZoneId = ZoneId.of("America/Argentina/Buenos_Aires")
private val ReviewDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@Composable
fun AuditoriaScreen(
    state: MainUiState,
    onExecuteRecommendation: (AuditRecommendation, Int) -> Unit,
    onOpenAnalysis: (String) -> Unit,
    onGoToCarteras: () -> Unit
) {
    val report = state.auditReport
    var pendingAdjustment by remember { mutableStateOf<AuditRecommendation?>(null) }
    var reviewsExpanded by rememberSaveable { mutableStateOf(false) }

    if (report == null) {
        EmptyAuditState(
            portfolioName = state.activePortfolio?.nombre,
            onGoToCarteras = onGoToCarteras
        )
        return
    }

    val sortedActionables = remember(report.actionableItems) {
        report.actionableItems.sortedWith(
            compareBy<AuditRecommendation> { severityRank(it.severity) }
                .thenByDescending { it.weightPct }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            SectionTitle(
                title = "Auditoría de Cartera",
                subtitle = state.activePortfolio?.nombre?.let { nombre ->
                    "Cartera activa: $nombre · Horizonte ${report.horizonLabel}"
                } ?: "Horizonte ${report.horizonLabel}"
            )
        }

        item(key = "health_card") {
            PortfolioHealthCard(report = report)
        }

        item(key = "actions_title") {
            SectionTitle(
                title = "Acciones recomendadas",
                subtitle = if (sortedActionables.isEmpty()) {
                    "No tenés ajustes urgentes en este momento"
                } else {
                    "Ordenadas por prioridad según tu horizonte de inversión"
                }
            )
        }

        if (sortedActionables.isEmpty()) {
            item(key = "no_actions") {
                CachoCard(borderColor = EmeraldGain.copy(alpha = 0.40f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGain,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Cartera equilibrada",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tus tenencias actuales respetan los límites de concentración, renta fija y liquidez para este horizonte.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            items(
                items = sortedActionables,
                key = { rec -> "action_${rec.id}" }
            ) { rec ->
                ActionableRecommendationCard(
                    recommendation = rec,
                    isExecuting = state.isExecutingAuditAction,
                    onAnalyze = { onOpenAnalysis(rec.ticker) },
                    onRequestDirectAdjustment = { pendingAdjustment = rec },
                    onGoToOperate = { onExecuteRecommendation(rec, rec.suggestedPercent) }
                )
            }
        }

        if (report.healthyItems.isNotEmpty()) {
            item(key = "healthy_title") {
                SectionTitle(
                    title = "Posiciones en orden",
                    subtitle = "${report.healthyItems.size} tenencia(s) dentro de los parámetros esperados"
                )
            }

            items(
                items = report.healthyItems,
                key = { rec -> "healthy_${rec.id}" }
            ) { rec ->
                HealthyPositionCard(
                    recommendation = rec,
                    onOpenAnalysis = { onOpenAnalysis(rec.ticker) }
                )
            }
        }

        item(key = "reviews_history") {
            ReviewsHistoryCard(
                reviews = state.reviews,
                expanded = reviewsExpanded,
                onToggle = { reviewsExpanded = !reviewsExpanded }
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    pendingAdjustment?.let { rec ->
        AdjustmentConfirmationDialog(
            recommendation = rec,
            isExecuting = state.isExecutingAuditAction,
            onDismiss = { pendingAdjustment = null },
            onConfirm = { selectedPct ->
                pendingAdjustment = null
                onExecuteRecommendation(rec, selectedPct)
            }
        )
    }
}

@Composable
private fun EmptyAuditState(
    portfolioName: String?,
    onGoToCarteras: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        CachoCard(borderColor = BorderSubtle) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Sin diagnóstico disponible",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = portfolioName?.let {
                        "Cargá o actualizá las tenencias en \"$it\" para evaluar la salud de tu cartera y recibir sugerencias de ajuste."
                    } ?: "Cargá tus tenencias en Carteras para evaluar la salud de tu cartera y recibir sugerencias de ajuste.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                ActionPillButton(
                    text = "Ir a Carteras",
                    onClick = onGoToCarteras,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = EmeraldGain,
                    contentColor = Color(0xFF041C14)
                )
            }
        }
    }
}

@Composable
private fun PortfolioHealthCard(report: PortfolioHealthReport) {
    val statusColor = healthStatusColor(report.statusLabel, report.score)

    CachoCard(borderColor = statusColor.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HealthScoreRing(
                score = report.score,
                color = statusColor
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = report.statusLabel, color = statusColor)
                Text(
                    text = "Horizonte: ${report.horizonLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Text(
            text = report.headline,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )

        HorizontalDivider(color = BorderSubtle)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SubScoreBar(label = "Distribución", score = report.distribucionScore)
            SubScoreBar(label = "Concentración", score = report.concentracionScore)
            SubScoreBar(label = "Renta Fija y Tasas", score = report.rentaFijaScore)
            SubScoreBar(label = "Liquidez", score = report.liquidezScore)
        }
    }
}

@Composable
private fun HealthScoreRing(
    score: Int,
    color: Color
) {
    val clamped = score.coerceIn(0, 100)
    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 9.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = CardElevated,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped",
                style = TabularNumberStyle.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = MaterialTheme.typography.headlineMedium.fontSize
                ),
                maxLines = 1
            )
            Text(
                text = "de 100",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SubScoreBar(
    label: String,
    score: Int
) {
    val clamped = score.coerceIn(0, 100)
    val barColor = scoreSemanticColor(clamped)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$clamped / 100",
                style = TabularNumberStyle.copy(
                    color = barColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = MaterialTheme.typography.labelLarge.fontSize
                ),
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(CardElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (clamped / 100f).coerceIn(0.02f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun ActionableRecommendationCard(
    recommendation: AuditRecommendation,
    isExecuting: Boolean,
    onAnalyze: () -> Unit,
    onRequestDirectAdjustment: () -> Unit,
    onGoToOperate: () -> Unit
) {
    val accentColor = recommendationAccentColor(recommendation)
    val isCaucion = recommendation.ticker.equals("CAUCION", ignoreCase = true)
    val displayTitle = if (isCaucion) "Caución en pesos" else recommendation.ticker
    val subtitleMeta = buildString {
        if (!isCaucion) {
            append(formatAssetTypeLabel(recommendation.assetType))
            if (recommendation.currency.isNotBlank()) {
                append(" · ")
                append(recommendation.currency)
            }
        } else {
            append("Liquidez disponible en pesos")
        }
    }
    val canDirectAdjust = recommendation.isExecutable &&
        recommendation.action == AuditActionType.REDUCIR

    CachoCard(borderColor = accentColor.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            StatusPill(
                text = recommendation.action.label,
                color = accentColor
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (recommendation.weightPct > 0.0) {
                Text(
                    text = "Peso en cartera: ${Formatters.pct(recommendation.weightPct, signed = false)}",
                    style = TabularNumberStyle.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize
                    )
                )
            }
            if (recommendation.metricBadge.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardElevated,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text(
                        text = recommendation.metricBadge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = TabularNumberStyle.copy(
                            color = CyanAccent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = MaterialTheme.typography.labelLarge.fontSize
                        )
                    )
                }
            }
        }

        Text(
            text = recommendation.reason,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )

        if (recommendation.estimatedAmountNative > 0.0) {
            Text(
                text = "Monto estimado: ${Formatters.money(recommendation.estimatedAmountNative, recommendation.currency)}",
                style = TabularNumberStyle.copy(
                    color = TextSecondary,
                    fontSize = MaterialTheme.typography.bodySmall.fontSize
                )
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canDirectAdjust) {
                ActionPillButton(
                    text = if (isExecuting) "Aplicando ajuste..." else "Aplicar ajuste",
                    onClick = onRequestDirectAdjustment,
                    enabled = !isExecuting,
                    containerColor = accentColor,
                    contentColor = if (accentColor == CrimsonLoss) Color.White else Color(0xFF061018),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                ActionPillButton(
                    text = "Ir a operar",
                    onClick = onGoToOperate,
                    enabled = !isExecuting,
                    containerColor = CyanAccent,
                    contentColor = Color(0xFF061018),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isCaucion) {
                OutlinedButton(
                    onClick = onAnalyze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Analizar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthyPositionCard(
    recommendation: AuditRecommendation,
    onOpenAnalysis: () -> Unit
) {
    CachoCard(
        borderColor = EmeraldGain.copy(alpha = 0.35f),
        containerColor = CardDark
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = recommendation.ticker,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatAssetTypeLabel(recommendation.assetType)} · ${recommendation.currency} · Peso ${Formatters.pct(recommendation.weightPct, signed = false)}",
                    style = TabularNumberStyle.copy(
                        color = TextSecondary,
                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                    )
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = recommendation.metricBadge.ifBlank { recommendation.action.label },
                color = EmeraldGain
            )
        }

        if (recommendation.reason.isNotBlank()) {
            Text(
                text = recommendation.reason,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        OutlinedButton(
            onClick = onOpenAnalysis,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, EmeraldGain.copy(alpha = 0.35f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
        ) {
            Text(
                text = "Ver análisis de ${recommendation.ticker}",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldGain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReviewsHistoryCard(
    reviews: List<PortfolioReviewEntity>,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    CachoCard(borderColor = BorderSubtle) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Historial de revisiones",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (reviews.isEmpty()) {
                            "Sin revisiones registradas todavía"
                        } else {
                            "${reviews.size} revisión(es) guardada(s)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Ocultar historial" else "Mostrar historial",
                tint = TextSecondary,
                modifier = Modifier.size(26.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = BorderSubtle)

                if (reviews.isEmpty()) {
                    Text(
                        text = "Cuando apliques un ajuste sugerido, va a quedar registrado acá con su fecha y puntaje de salud.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    reviews.forEachIndexed { index, review ->
                        ReviewHistoryRow(review = review)
                        if (index < reviews.lastIndex) {
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewHistoryRow(review: PortfolioReviewEntity) {
    val scoreColor = scoreSemanticColor(review.puntajeSalud)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatReviewDate(review.fecha),
                style = TabularNumberStyle.copy(
                    color = TextSecondary,
                    fontSize = MaterialTheme.typography.labelMedium.fontSize
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = "Puntaje ${review.puntajeSalud}/100",
                color = scoreColor
            )
        }
        Text(
            text = review.resumenTexto.ifBlank { "Revisión de cartera registrada." },
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
        if (review.ejecutada) {
            Text(
                text = "Ajuste aplicado en cartera",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldGain,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AdjustmentConfirmationDialog(
    recommendation: AuditRecommendation,
    isExecuting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val percentOptions = listOf(25, 50, 100)
    val initialPct = when {
        recommendation.suggestedPercent in percentOptions -> recommendation.suggestedPercent
        recommendation.suggestedPercent >= 75 -> 100
        recommendation.suggestedPercent >= 38 -> 50
        else -> 25
    }
    var selectedPct by remember(recommendation.id) { mutableIntStateOf(initialPct) }

    AlertDialog(
        onDismissRequest = { if (!isExecuting) onDismiss() },
        containerColor = CardDark,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = AmberAlert
            )
        },
        title = {
            Text(
                text = "Confirmar ajuste en ${recommendation.ticker}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = recommendation.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = "Elegí qué porcentaje de la posición querés recortar:",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    percentOptions.forEach { pct ->
                        val isSelected = selectedPct == pct
                        val borderColor = if (isSelected) EmeraldGain else BorderSubtle
                        val bgColor = if (isSelected) EmeraldGain.copy(alpha = 0.16f) else CardElevated
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isExecuting) { selectedPct = pct },
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recortar $pct%",
                                    style = TabularNumberStyle.copy(
                                        color = if (isSelected) EmeraldGain else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize
                                    )
                                )
                                if (pct == initialPct) {
                                    Text(
                                        text = "Sugerido",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyanAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "La venta se registra al último precio de mercado y el dinero se acredita en tu saldo disponible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            ActionPillButton(
                text = "Confirmar ($selectedPct%)",
                onClick = { onConfirm(selectedPct) },
                enabled = !isExecuting,
                containerColor = EmeraldGain,
                contentColor = Color(0xFF041C14)
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isExecuting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }
    )
}

private fun severityRank(severity: String): Int = when (severity.uppercase()) {
    "ALTA" -> 0
    "MEDIA" -> 1
    else -> 2
}

private fun healthStatusColor(statusLabel: String, score: Int): Color = when {
    statusLabel.equals("Saludable", ignoreCase = true) -> EmeraldGain
    statusLabel.equals("Mejorable", ignoreCase = true) -> AmberAlert
    statusLabel.equals("Riesgo alto", ignoreCase = true) -> CrimsonLoss
    statusLabel.equals("Sin posiciones", ignoreCase = true) -> TextSecondary
    else -> scoreSemanticColor(score)
}

private fun scoreSemanticColor(score: Int): Color = when {
    score >= 75 -> EmeraldGain
    score >= 50 -> AmberAlert
    else -> CrimsonLoss
}

private fun recommendationAccentColor(recommendation: AuditRecommendation): Color = when {
    recommendation.severity.equals("ALTA", ignoreCase = true) -> CrimsonLoss
    recommendation.action == AuditActionType.REDUCIR -> AmberAlert
    recommendation.action == AuditActionType.CAUCIONAR -> CyanAccent
    recommendation.action == AuditActionType.INCORPORAR -> EmeraldGain
    recommendation.action == AuditActionType.REFORZAR -> EmeraldGain
    else -> AmberAlert
}

private fun formatAssetTypeLabel(assetType: String): String = when (assetType.uppercase()) {
    "CEDEAR" -> "CEDEAR"
    "ACCION" -> "Acción"
    "BONO" -> "Bono"
    "LETRA" -> "Letra"
    "ON" -> "Obligación Negociable"
    "CAUCION" -> "Caución"
    else -> assetType
}

private fun formatReviewDate(rawIso: String): String {
    if (rawIso.isBlank()) return "Sin fecha"
    return runCatching {
        Instant.parse(rawIso).atZone(ArgentinaZone).format(ReviewDateFormatter)
    }.getOrElse {
        rawIso.take(16).replace('T', ' ')
    }
}
