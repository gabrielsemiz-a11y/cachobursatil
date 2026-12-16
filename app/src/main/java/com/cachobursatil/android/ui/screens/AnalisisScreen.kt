package com.cachobursatil.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cachobursatil.android.data.local.NewsItemEntity
import com.cachobursatil.android.data.remote.ChartRange
import com.cachobursatil.android.domain.engine.ArNumberParser
import com.cachobursatil.android.domain.engine.CommitteeFilter
import com.cachobursatil.android.domain.engine.Formatters
import com.cachobursatil.android.domain.engine.FullAnalysisResult
import com.cachobursatil.android.domain.engine.TickerCatalog
import com.cachobursatil.android.domain.engine.LegendVote
import com.cachobursatil.android.ui.components.ActionPillButton
import com.cachobursatil.android.ui.components.ArDecimalField
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.FixedIncomeAssessmentCard
import com.cachobursatil.android.ui.components.PriceHistoryChart
import com.cachobursatil.android.ui.components.SectionTitle
import com.cachobursatil.android.ui.components.StatusPill
import com.cachobursatil.android.ui.components.TradingViewSpeedometer
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CanvasDark
import com.cachobursatil.android.ui.theme.CardElevated
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState
import com.cachobursatil.android.ui.viewmodel.TradePrefill
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalisisScreen(
    state: MainUiState,
    onRunAnalysis: (String) -> Unit,
    onChangeRange: (ChartRange) -> Unit,
    onQuickBuy: (TradePrefill) -> Unit,
    onCreateAlert: (ticker: String, assetType: String, currency: String, targetPrice: Double, condicion: String, nota: String) -> Unit,
    onSharePdf: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current

    var tickerInput by remember { mutableStateOf(state.analysisTicker) }
    var selectedFilter by remember { mutableStateOf(CommitteeFilter.TODAS) }
    var expandedLegends by remember { mutableStateOf(emptySet<String>()) }
    var showAlertDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.analysisTicker) {
        if (state.analysisTicker.isNotBlank() && state.analysisTicker != tickerInput) {
            tickerInput = state.analysisTicker
        }
    }

    LaunchedEffect(state.analysisResult?.ticker) {
        selectedFilter = CommitteeFilter.TODAS
        expandedLegends = emptySet()
    }

    val quickTickers = remember(state.positions) {
        val fromPortfolio = state.positions
            .map { it.ticker.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
        fromPortfolio.ifEmpty { listOf("SPY", "AAPL", "GGAL", "AL30") }
    }

    val result = state.analysisResult

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ─── Buscador de Especie ───
        item(key = "buscador") {
            CachoCard {
                SectionTitle(
                    title = "Análisis integral",
                    subtitle = "Evaluá una especie con gráfico, comité y noticias recientes"
                )

                OutlinedTextField(
                    value = tickerInput,
                    onValueChange = { raw ->
                        tickerInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '.' || it == '-' }.take(12)
                    },
                    label = { Text("Especie", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingText = { Text("Ej: AAPL, GGAL, AL30, YMCQO", color = TextSecondary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val clean = tickerInput.trim().uppercase()
                            if (clean.isNotBlank() && !state.isAnalyzing) {
                                focusManager.clearFocus()
                                onRunAnalysis(clean)
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                val analysisSuggestions = remember(tickerInput, state.allKnownQuotes, state.positions) {
                    if (tickerInput.isBlank() || tickerInput.equals(result?.ticker, ignoreCase = true)) {
                        emptyList()
                    } else {
                        TickerCatalog.search(
                            query = tickerInput,
                            liveQuotes = state.allKnownQuotes,
                            positions = state.positions,
                            limit = 6
                        )
                    }
                }
                if (analysisSuggestions.isNotEmpty() && !state.isAnalyzing) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardElevated, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        analysisSuggestions.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        tickerInput = item.ticker
                                        focusManager.clearFocus()
                                        onRunAnalysis(item.ticker)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.ticker} · ${item.assetType}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Analizar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                ActionPillButton(
                    text = if (state.isAnalyzing) "Analizando..." else "Analizar",
                    onClick = {
                        val clean = tickerInput.trim().uppercase()
                        if (clean.isNotBlank()) {
                            focusManager.clearFocus()
                            onRunAnalysis(clean)
                        }
                    },
                    enabled = !state.isAnalyzing && tickerInput.isNotBlank(),
                    containerColor = EmeraldGain,
                    contentColor = Color(0xFF041C14),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (state.positions.isNotEmpty()) "Tus tenencias" else "Especies de referencia",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickTickers, key = { it }) { quickTicker ->
                        val isSelected = state.analysisTicker.equals(quickTicker, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                tickerInput = quickTicker
                                focusManager.clearFocus()
                                onRunAnalysis(quickTicker)
                            },
                            enabled = !state.isAnalyzing,
                            label = {
                                Text(
                                    text = quickTicker,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = CyanAccent.copy(alpha = 0.20f),
                                selectedLabelColor = CyanAccent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = !state.isAnalyzing,
                                selected = isSelected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = CyanAccent
                            )
                        )
                    }
                }
            }
        }

        // ─── Progreso en 4 etapas ───
        if (state.isAnalyzing) {
            item(key = "progreso") {
                val progress = state.analysisProgress
                val fraction = (progress?.progressFraction ?: 0.2f).coerceIn(0f, 1f)
                val stepIndex = (progress?.stepIndex ?: 1).coerceIn(1, 4)
                val stageLabel = progress?.label?.takeIf { it.isNotBlank() } ?: "1. Buscando precios y noticias..."

                CachoCard(borderColor = CyanAccent.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Evaluando ${state.analysisTicker.ifBlank { tickerInput }}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(text = "Etapa $stepIndex de 4", color = CyanAccent)
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = CyanAccent,
                        trackColor = CardElevated
                    )
                    Text(
                        text = stageLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // ─── Error ───
        if (!state.analysisError.isNullOrBlank() && !state.isAnalyzing) {
            item(key = "error") {
                CachoCard(borderColor = CrimsonLoss.copy(alpha = 0.55f)) {
                    Text(
                        text = state.analysisError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    ActionPillButton(
                        text = "Reintentar",
                        onClick = {
                            val target = state.analysisTicker.ifBlank { tickerInput.trim().uppercase() }
                            if (target.isNotBlank()) onRunAnalysis(target)
                        },
                        containerColor = CrimsonLoss,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ─── Estado inicial sin resultado ───
        if (result == null && !state.isAnalyzing && state.analysisError.isNullOrBlank()) {
            item(key = "vacio") {
                CachoCard {
                    Text(
                        text = "Elegí una especie para empezar",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tocá cualquiera de los accesos rápidos o escribí el código de una acción, CEDEAR, bono u obligación negociable para ver el veredicto, el gráfico técnico, el voto de las 13 leyendas y las noticias recientes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // ─── Resultados del análisis ───
        if (result != null) {
            // 1. Veredicto Principal
            item(key = "veredicto") {
                VerdictMainCard(result = result)
            }

            // 2. Acciones Rápidas
            item(key = "acciones_rapidas") {
                val matchedPosition = state.positions.firstOrNull {
                    it.ticker.equals(result.ticker, ignoreCase = true)
                }
                val matchedQuote = state.allKnownQuotes.firstOrNull {
                    it.ticker.equals(result.ticker, ignoreCase = true)
                }
                val escalaVn = matchedPosition?.escalaVn ?: matchedQuote?.escalaVn ?: 1

                QuickActionsCard(
                    onBuy = {
                        onQuickBuy(
                            TradePrefill(
                                ticker = result.ticker,
                                assetType = result.assetType,
                                currency = result.currency,
                                side = "COMPRA",
                                suggestedPrice = result.technical.lastClose.takeIf { it > 0.0 }
                                    ?: matchedQuote?.price
                                    ?: matchedPosition?.ultimoPrecio
                                    ?: 0.0,
                                escalaVn = escalaVn
                            )
                        )
                    },
                    onOpenAlert = { showAlertDialog = true },
                    onSharePdf = onSharePdf
                )
            }

            // 2b. Resumen de situación visible para el inversor (mismo insumo que evalúan los 13 expertos)
            result.situationBrief?.let { brief ->
                item(key = "resumen_situacion") {
                    val biasColor = when (brief.newsBias) {
                        "POSITIVO" -> EmeraldGain
                        "NEGATIVO" -> CrimsonLoss
                        else -> AmberAlert
                    }
                    CachoCard(borderColor = CyanAccent.copy(alpha = 0.5f)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Resumen de situación",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(text = "Noticias: ${brief.newsBias}", color = biasColor)
                            if (brief.geopoliticalRiskHigh) {
                                StatusPill(text = "Ruido macro/geopolítico", color = AmberAlert)
                            }
                        }
                        Text(
                            text = brief.technicalLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        HorizontalDivider(color = BorderSubtle)
                        Text(
                            text = brief.companyLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        HorizontalDivider(color = BorderSubtle)
                        Text(
                            text = brief.geopoliticalLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (brief.sourceNames.isNotEmpty()) {
                            Text(
                                text = "Fuentes consultadas: ${brief.sourceNames.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                    }
                }
            }

            // 3. Contexto Macro (Inflación local / EE.UU. + tasas Fed) y Renta Fija
            result.macroSnapshot?.let { macro ->
                item(key = "macro_context") {
                    val isUsdOrCedear = result.assetType.equals("CEDEAR", ignoreCase = true) ||
                        result.currency.equals("USD", ignoreCase = true)
                    CachoCard(borderColor = CyanAccent.copy(alpha = 0.4f)) {
                        Text(
                            text = if (isUsdOrCedear) "Contexto EE.UU., tasas Fed e inflación" else "Contexto de inflación y licitaciones",
                            style = MaterialTheme.typography.titleSmall,
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold
                        )
                        if (isUsdOrCedear) {
                            Text(
                                text = macro.formatForUsUi(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = macro.formatForUi(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isUsdOrCedear) TextSecondary else TextPrimary
                        )
                        if (!isUsdOrCedear && macro.auctionSummary.isNotBlank()) {
                            Text(
                                text = macro.auctionSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
            result.fixedIncome?.let { assessment ->
                item(key = "renta_fija") {
                    FixedIncomeAssessmentCard(assessment = assessment)
                }
            }

            // 4. Gráfico Técnico y Termómetro (solo para Renta Variable: CEDEARs y Acciones)
            if (result.fixedIncome == null) {
                item(key = "tecnico") {
                    TechnicalAndChartCard(
                        result = result,
                        selectedRange = state.analysisRange,
                        isAnalyzing = state.isAnalyzing,
                        onChangeRange = onChangeRange
                    )
                }
            }

            // 5. Las 5 Premisas de Inversión
            if (state.globalFivePremises.isNotEmpty()) {
                item(key = "premisas") {
                    FivePremisesCard(premises = state.globalFivePremises)
                }
            }

            // 6. Comité de 13 Leyendas (cabecera y filtros)
            item(key = "comite_header") {
                CommitteeSummaryAndFilterCard(
                    result = result,
                    selectedFilter = selectedFilter,
                    onSelectFilter = { selectedFilter = it }
                )
            }

            val filteredVotes = result.committee.votes.filter { vote ->
                when (selectedFilter) {
                    CommitteeFilter.TODAS -> true
                    else -> vote.estilo.equals(selectedFilter.label, ignoreCase = true)
                }
            }

            if (filteredVotes.isEmpty()) {
                item(key = "comite_vacio") {
                    CachoCard {
                        Text(
                            text = "No hay referentes bajo el filtro ${selectedFilter.label}. Probá con Todas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(filteredVotes, key = { "legend_${it.id}" }) { vote ->
                    val isExpanded = vote.id in expandedLegends
                    LegendVoteCard(
                        vote = vote,
                        expanded = isExpanded,
                        onToggle = {
                            expandedLegends = if (isExpanded) {
                                expandedLegends - vote.id
                            } else {
                                expandedLegends + vote.id
                            }
                        }
                    )
                }
            }

            // 7. Noticias Relevantes
            item(key = "noticias_header") {
                SectionTitle(
                    title = "Noticias recientes",
                    subtitle = "Titulares vinculados a ${result.ticker}"
                )
            }

            if (result.relevantNews.isEmpty()) {
                item(key = "noticias_vacio") {
                    CachoCard {
                        Text(
                            text = "No encontramos noticias recientes para ${result.ticker} en los últimos días.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(result.relevantNews, key = { "news_${it.id}" }) { news ->
                    NewsItemCard(
                        news = news,
                        onOpenUrl = { url ->
                            if (url.startsWith("http")) {
                                runCatching { uriHandler.openUri(url) }
                            }
                        }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAlertDialog && result != null) {
        CreatePriceAlertDialog(
            result = result,
            onDismiss = { showAlertDialog = false },
            onConfirm = { targetPrice, condicion, nota ->
                onCreateAlert(
                    result.ticker,
                    result.assetType,
                    result.currency,
                    targetPrice,
                    condicion,
                    nota
                )
                showAlertDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerdictMainCard(result: FullAnalysisResult) {
    val actionColor = voteColor(result.verdict.accion)
    val changeColor = if (result.technical.changePeriodPct >= 0.0) EmeraldGain else CrimsonLoss

    CachoCard(borderColor = actionColor.copy(alpha = 0.55f)) {
        if (result.verdictPending) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Elaborando consejo personalizado (hasta 60 s)...",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = CyanAccent,
                    trackColor = CardElevated
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = result.ticker,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            StatusPill(text = result.assetType, color = CyanAccent)
            StatusPill(text = result.verdict.accion.uppercase(), color = actionColor)
        }

        if (result.technical.lastClose > 0.0) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = Formatters.money(result.technical.lastClose, result.currency),
                    style = TabularNumberStyle.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = MaterialTheme.typography.titleLarge.fontSize
                    )
                )
                Text(
                    text = Formatters.pct(result.technical.changePeriodPct),
                    style = TabularNumberStyle.copy(
                        color = changeColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize
                    )
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                text = "Confianza ${result.verdict.confianza.coerceIn(0, 100)}%",
                color = actionColor
            )
            if (result.verdict.modoAnalisis.isNotBlank()) {
                StatusPill(
                    text = result.verdict.modoAnalisis,
                    color = TextSecondary
                )
            }
        }

        if (result.verdict.resumen.isNotBlank()) {
            Text(
                text = result.verdict.resumen,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
        }

        if (result.verdict.puntosClave.isNotEmpty()) {
            HorizontalDivider(color = BorderSubtle)
            Text(
                text = "Puntos clave",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result.verdict.puntosClave.forEach { punto ->
                    if (punto.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyanAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = punto,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (result.verdict.riesgo.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AmberAlert.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.40f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Riesgo principal",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberAlert,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.verdict.riesgo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        if (result.verdict.entradaSugerida.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Zona de entrada sugerida",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.verdict.entradaSugerida,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    onBuy: () -> Unit,
    onOpenAlert: () -> Unit,
    onSharePdf: () -> Unit
) {
    CachoCard {
        Text(
            text = "Acciones rápidas",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionPillButton(
                text = "Comprar",
                onClick = onBuy,
                containerColor = EmeraldGain,
                contentColor = Color(0xFF041C14),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onOpenAlert,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = AmberAlert,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Crear alerta",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberAlert,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onSharePdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Compartir informe",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TechnicalAndChartCard(
    result: FullAnalysisResult,
    selectedRange: ChartRange,
    isAnalyzing: Boolean,
    onChangeRange: (ChartRange) -> Unit
) {
    CachoCard {
        SectionTitle(
            title = "Gráfico técnico y termómetro",
            subtitle = "Evolución del precio, medias móviles y niveles de referencia"
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ChartRange.entries, key = { it.name }) { range ->
                val isSelected = range == selectedRange
                FilterChip(
                    selected = isSelected,
                    onClick = { onChangeRange(range) },
                    enabled = !isAnalyzing,
                    label = {
                        Text(
                            text = range.label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardElevated,
                        labelColor = TextPrimary,
                        selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                        selectedLabelColor = CyanAccent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = !isAnalyzing,
                        selected = isSelected,
                        borderColor = BorderSubtle,
                        selectedBorderColor = CyanAccent
                    )
                )
            }
        }

        PriceHistoryChart(
            series = result.series,
            sma50Series = result.technical.sma50Series,
            sma200Series = result.technical.sma200Series
        )

        HorizontalDivider(color = BorderSubtle)

        TradingViewSpeedometer(
            score = result.technical.speedometerScore,
            summaryLabel = result.technical.tradingViewSummary,
            rsi14 = result.technical.rsi14,
            trendLabel = result.technical.trendLabel
        )

        HorizontalDivider(color = BorderSubtle)

        Text(
            text = "Niveles clave",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyLevelTile(
                    label = "Soporte 20d",
                    value = Formatters.money(result.technical.soporte20d, result.currency),
                    accent = EmeraldGain,
                    modifier = Modifier.weight(1f)
                )
                KeyLevelTile(
                    label = "Resistencia 20d",
                    value = Formatters.money(result.technical.resistencia20d, result.currency),
                    accent = CrimsonLoss,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyLevelTile(
                    label = "Mín. 52 semanas",
                    value = Formatters.money(result.technical.low52w, result.currency),
                    accent = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                KeyLevelTile(
                    label = "Máx. 52 semanas",
                    value = Formatters.money(result.technical.high52w, result.currency),
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KeyLevelTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = TabularNumberStyle.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = MaterialTheme.typography.titleSmall.fontSize
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FivePremisesCard(premises: List<String>) {
    CachoCard {
        SectionTitle(
            title = "Las 5 premisas de inversión",
            subtitle = "Principios rectores aplicados a cada especie"
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            premises.forEachIndexed { index, premise ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    StatusPill(text = "${index + 1}", color = CyanAccent)
                    Text(
                        text = premise,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommitteeSummaryAndFilterCard(
    result: FullAnalysisResult,
    selectedFilter: CommitteeFilter,
    onSelectFilter: (CommitteeFilter) -> Unit
) {
    CachoCard {
        SectionTitle(
            title = "Comité de 13 leyendas",
            subtitle = "Tocá cada referente para ver su argumento y premisa"
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(text = "Comprar: ${result.committee.comprarCount}", color = EmeraldGain)
            StatusPill(text = "Mantener: ${result.committee.mantenerCount}", color = AmberAlert)
            StatusPill(text = "Vender: ${result.committee.venderCount}", color = CrimsonLoss)
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(CommitteeFilter.entries, key = { it.name }) { filter ->
                val isSelected = filter == selectedFilter
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = filter.label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardElevated,
                        labelColor = TextPrimary,
                        selectedContainerColor = EmeraldGain.copy(alpha = 0.20f),
                        selectedLabelColor = EmeraldGain
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = BorderSubtle,
                        selectedBorderColor = EmeraldGain
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendVoteCard(
    vote: LegendVote,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val color = voteColor(vote.voto)
    CachoCard(
        modifier = Modifier.clickable(onClick = onToggle),
        borderColor = if (expanded) color.copy(alpha = 0.55f) else BorderSubtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = vote.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = vote.estilo,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    StatusPill(text = vote.voto, color = color)
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Contraer" else "Ver detalle",
                tint = TextSecondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = BorderSubtle)
                Text(
                    text = vote.motivo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                if (vote.premisaAplicada.isNotBlank()) {
                    Text(
                        text = "Premisa aplicada: ${vote.premisaAplicada}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewsItemCard(
    news: NewsItemEntity,
    onOpenUrl: (String) -> Unit
) {
    val hasValidLink = news.url.startsWith("http")
    val sentimentColor = when (news.sesgo.trim().lowercase()) {
        "positiva" -> EmeraldGain
        "negativa" -> CrimsonLoss
        else -> AmberAlert
    }

    CachoCard(
        modifier = if (hasValidLink) Modifier.clickable { onOpenUrl(news.url) } else Modifier
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(text = news.sesgo.ifBlank { "Neutral" }, color = sentimentColor)
            if (news.fuente.isNotBlank()) {
                Text(
                    text = news.fuente,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            if (news.publicadaEn.isNotBlank()) {
                Text(
                    text = news.publicadaEn.take(10),
                    style = TabularNumberStyle.copy(
                        color = TextSecondary,
                        fontSize = MaterialTheme.typography.labelMedium.fontSize
                    )
                )
            }
        }

        Text(
            text = news.titulo,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )

        if (news.resumen.isNotBlank()) {
            Text(
                text = news.resumen,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (hasValidLink) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Leer nota completa",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatePriceAlertDialog(
    result: FullAnalysisResult,
    onDismiss: () -> Unit,
    onConfirm: (targetPrice: Double, condicion: String, nota: String) -> Unit
) {
    val suggested = result.technical.soporte20d.takeIf { it > 0.0 }
        ?: result.technical.lastClose.takeIf { it > 0.0 }
        ?: 0.0
    var priceText by remember(result.ticker) {
        mutableStateOf(if (suggested > 0.0) String.format(Locale.US, "%.2f", suggested).replace('.', ',') else "")
    }
    var condicion by remember { mutableStateOf("MENOR_IGUAL") }
    var nota by remember { mutableStateOf("") }
    val parsedPrice = ArNumberParser.parse(priceText)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardElevated,
        title = {
            Text(
                text = "Crear alerta para ${result.ticker}",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Avisame cuando el precio en ${result.currency} cumpla esta condición:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = condicion == "MENOR_IGUAL",
                        onClick = { condicion = "MENOR_IGUAL" },
                        label = { Text("Baje a o menos") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = condicion == "MAYOR_IGUAL",
                        onClick = { condicion = "MAYOR_IGUAL" },
                        label = { Text("Suba a o más") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                ArDecimalField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = "Precio objetivo (${result.currency})",
                    supportingHint = "Usá coma o punto para decimales"
                )

                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it.take(80) },
                    label = { Text("Nota (opcional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            ActionPillButton(
                text = "Guardar alerta",
                onClick = {
                    if (parsedPrice != null && parsedPrice > 0.0) {
                        onConfirm(parsedPrice, condicion, nota.trim())
                    }
                },
                enabled = parsedPrice != null && parsedPrice > 0.0,
                containerColor = EmeraldGain,
                contentColor = Color(0xFF041C14)
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

private fun voteColor(voto: String): Color = when (voto.trim().uppercase()) {
    "COMPRAR" -> EmeraldGain
    "VENDER" -> CrimsonLoss
    else -> AmberAlert
}
