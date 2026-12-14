package com.cachobursatil.android.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.domain.engine.CommitteeFilter
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.DepthSelectorRow
import com.cachobursatil.android.ui.components.EvaluationCriteriaCard
import com.cachobursatil.android.ui.components.Formatters
import com.cachobursatil.android.ui.components.PriceChartCard
import com.cachobursatil.android.ui.components.SectionHeader
import com.cachobursatil.android.ui.components.SelectablePill
import com.cachobursatil.android.ui.components.StatusBadge
import com.cachobursatil.android.ui.components.TradingViewGauge
import com.cachobursatil.android.ui.theme.AmberWarn
import com.cachobursatil.android.ui.theme.BgSurface
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalisisScreen(
    state: MainUiState,
    onTickerChange: (String) -> Unit,
    onAnalyze: (String?) -> Unit,
    onStopAnalysis: () -> Unit,
    onSelectFilter: (CommitteeFilter) -> Unit,
    onRunCommittee: () -> Unit,
    onRefreshNews: (String?) -> Unit,
    onChangeDepth: (AnalysisDepth) -> Unit,
    onChangeCriteria: (EvaluationCriteriaConfig) -> Unit,
    onGeneratePdf: suspend () -> File?,
    onPostMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCriteria by remember { mutableStateOf(false) }
    val isBusy = state.isAnalyzing || state.isRunningCommittee

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra superior persistente de progreso + Detener siempre visible mientras corre
        if (isBusy) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgSurface)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.analysisStageText.ifBlank { "Procesando análisis..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanAccent,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = onStopAnalysis,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss)
                ) {
                    Text("Detener")
                }
            }
            HorizontalDivider(color = BorderSubtle)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Buscador de activo + profunidad + criterios
            item {
                CachoCard {
                    SectionHeader("Análisis Integral", "Gráfico, velocímetro técnico, Comité de 13 Leyendas y resumen final")
                    OutlinedTextField(
                        value = state.analysisTickerInput,
                        onValueChange = onTickerChange,
                        label = { Text("Ticker (ej. NVDA, SPY, MELI, YPF)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("SPY", "NVDA", "MELI", "MSFT", "YPF", "AAPL").forEach { sym ->
                            SelectablePill(
                                label = sym,
                                selected = state.analysisTickerInput.equals(sym, true),
                                onClick = { onAnalyze(sym) },
                                accent = CyanAccent
                            )
                        }
                    }

                    DepthSelectorRow(selected = state.settings.analysisDepth, onSelect = onChangeDepth)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onAnalyze(null) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                        ) {
                            Text(if (isBusy) "Analizando..." else "Análisis Completo")
                        }
                        OutlinedButton(onClick = { showCriteria = !showCriteria }) {
                            Text(if (showCriteria) "Ocultar Criterios" else "Criterios")
                        }
                    }
                }
            }

            if (showCriteria) {
                item {
                    EvaluationCriteriaCard(criteria = state.settings.criteria, onChange = onChangeCriteria)
                }
            }

            // 2. Grafico de precio con SMA50/SMA200 (Prototipo + Skill)
            val chart = state.chartSeries
            val techSnap = state.technicalSnapshot
            if (chart != null && techSnap != null) {
                item {
                    PriceChartCard(
                        ticker = techSnap.ticker,
                        series = chart,
                        soporte20d = techSnap.soporte20d,
                        sma50 = techSnap.sma50,
                        sma200 = techSnap.sma200
                    )
                }
            }

            // 3. Chips compactos (Buffett, RSI, Fink) + Velocimetro TradingView + PDF
            techSnap?.let { tech ->
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge("Buffett ${tech.buffettLabel}", EmeraldGain)
                        StatusBadge("RSI ${Formatters.num(tech.rsi14, 0)}", AmberWarn)
                        StatusBadge(tech.megatendencia, CyanAccent)
                    }
                }

                item {
                    CachoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tech.ticker} (${tech.currencyResolved})", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${Formatters.num(tech.lastClose, 2)} · 30d ${Formatters.pct(tech.monthlyReturnPct, true)}",
                                    style = TabularNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (tech.monthlyReturnPct >= 0.0) EmeraldGain else CrimsonLoss
                                )
                            }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val file = onGeneratePdf()
                                    if (file != null) {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Compartir informe PDF"))
                                    } else {
                                        onPostMessage("No se pudo generar el PDF")
                                    }
                                }
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Text(" PDF")
                            }
                        }

                        TradingViewGauge(gaugeCode = tech.gaugeCode, gaugeLabel = tech.gaugeLabel)

                        Text(
                            text = "Soporte 20d: ${Formatters.num(tech.soporte20d, 2)} · Resistencia 20d: ${Formatters.num(tech.resistencia20d, 2)} · Volatilidad: ${Formatters.pct(tech.annualizedVolatilityPct)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // 4. Conclusion Final Unificada (Director de Inversiones / Orquestador)
            state.orchestratedConclusion?.let { conc ->
                val cColor = when (conc.accionFinal) {
                    "COMPRAR" -> EmeraldGain
                    "VENDER" -> CrimsonLoss
                    else -> AmberWarn
                }
                item {
                    CachoCard(borderColor = cColor.copy(alpha = 0.65f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Conclusión Final", style = MaterialTheme.typography.titleMedium)
                            StatusBadge("${conc.accionFinal} · ${conc.confianzaPct}%", cColor)
                        }
                        Text(conc.resumenEjecutivo, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge("Tope máx: ${Formatters.pct(conc.topePosicionPct)}", AmberWarn)
                            StatusBadge(conc.zonaEntrada, CyanAccent)
                        }
                    }
                }
            }

            // 5. Comite de 13 Leyendas (detalle filtrable)
            item {
                CachoCard {
                    SectionHeader("Comité de 13 Leyendas", "Consenso ponderado y detalle por inversor")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CommitteeFilter.entries.forEach { f ->
                            SelectablePill(
                                label = f.label,
                                selected = f == state.committeeFilter,
                                onClick = { onSelectFilter(f) },
                                accent = CyanAccent
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onRunCommittee,
                        enabled = !isBusy && state.technicalSnapshot != null
                    ) {
                        Text("Recalcular Comité (${state.committeeFilter.label})")
                    }

                    state.committeeReport?.let { rep ->
                        val c = rep.consensus
                        val cColor = when {
                            c.scorePonderado >= 0.25 -> EmeraldGain
                            c.scorePonderado <= -0.25 -> CrimsonLoss
                            else -> AmberWarn
                        }
                        Text(
                            text = "Consenso: ${c.veredicto} (${c.aFavor} a favor · ${c.aLaEspera} espera · ${c.enContra} en contra)",
                            style = MaterialTheme.typography.labelMedium,
                            color = cColor
                        )
                        rep.votes.forEach { vote ->
                            val vc = when {
                                vote.senal > 0 -> EmeraldGain
                                vote.senal < 0 -> CrimsonLoss
                                else -> AmberWarn
                            }
                            val vTag = when {
                                vote.senal > 0 -> "A FAVOR"
                                vote.senal < 0 -> "EN CONTRA"
                                else -> "ESPERA"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${vote.nombre} (${vote.estilo})", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    Text(vote.motivo, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                StatusBadge("$vTag ${(vote.confianza * 100).toInt()}%", vc)
                            }
                        }
                    }
                }
            }

            // 6. Noticias recientes (<= 3 dias)
            item {
                CachoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Noticias Recientes (≤ 3 días)", "Hechos frescos de mercado y política")
                        IconButton(onClick = { onRefreshNews(state.analysisTickerInput.takeIf { it.isNotBlank() }) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar noticias", tint = CyanAccent)
                        }
                    }
                    if (state.recentNews.isEmpty()) {
                        Text(
                            text = if (state.isRefreshingNews) "Actualizando noticias..." else "Sin titulares recientes en caché.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        state.recentNews.take(8).forEach { n ->
                            val badgeColor = when (n.sesgo) {
                                "positivo" -> EmeraldGain
                                "negativo" -> CrimsonLoss
                                else -> TextSecondary
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = n.titulo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${n.fuente} · ${n.publicadaEn.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusBadge(n.sesgo, badgeColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
