package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.ui.components.DepthSelectorRow
import com.cachobursatil.android.ui.components.MetricPill
import com.cachobursatil.android.ui.components.TechnicalGaugeSignal
import com.cachobursatil.android.ui.components.TradingViewGauge
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.CoralNegative
import com.cachobursatil.android.ui.theme.EmeraldPositive
import com.cachobursatil.android.ui.theme.HairlineBorder
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.SlateSurface
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.AnalysisUiState

@Composable
fun AnalisisScreen(
    state: AnalysisUiState,
    depth: AnalysisDepth,
    onTickerChange: (String) -> Unit,
    onUpdateDepth: (AnalysisDepth) -> Unit,
    onRunAnalysis: () -> Unit,
    onCancelAnalysis: () -> Unit,
    onSaveSupportAlert: (ticker: String, supportPrice: Double) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (state.isAnalyzing) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = EmeraldPositive,
                trackColor = SlateSurface
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.tickerInput,
                    onValueChange = onTickerChange,
                    label = { Text("Activo a analizar (ej. MELI, NVDA, SPY, YPFD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                DepthSelectorRow(selected = depth, onSelect = onUpdateDepth)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRunAnalysis,
                        enabled = !state.isAnalyzing && state.tickerInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.isAnalyzing) "Analizando..." else "Analizar ahora", fontWeight = FontWeight.SemiBold)
                    }
                    if (state.isAnalyzing) {
                        OutlinedButton(
                            onClick = onCancelAnalysis,
                            border = BorderStroke(1.dp, CoralNegative)
                        ) {
                            Text("Detener", color = CoralNegative, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (state.progressLabel.isNotBlank()) {
                item {
                    Text(state.progressLabel, color = TextSecondary, fontSize = 12.sp)
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SlateCard),
                        border = BorderStroke(1.dp, CoralNegative.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = CoralNegative,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            val tech = state.technical
            if (tech != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill("Buffett", tech.buffettLabel, EmeraldPositive)
                        MetricPill("RSI 14", String.format("%.1f", tech.rsi14), AmberAlert)
                        MetricPill("30d", "${if (tech.monthlyReturnPct >= 0) "+" else ""}${String.format("%.1f", tech.monthlyReturnPct)}%",
                            if (tech.monthlyReturnPct >= 0) EmeraldPositive else CoralNegative)
                    }
                }

                item {
                    TradingViewGauge(signal = TechnicalGaugeSignal.fromCode(tech.gaugeCode))
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SlateCard),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Niveles técnicos (${tech.currencyResolved})", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                OutlinedButton(
                                    onClick = { onSaveSupportAlert(tech.ticker, tech.soporte20d) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("+ Alerta soporte", fontSize = 11.sp)
                                }
                            }
                            Text(
                                text = "Último: ${String.format("%.2f", tech.lastClose)} · Soporte 20d: ${String.format("%.2f", tech.soporte20d)} · Resistencia: ${String.format("%.2f", tech.resistencia20d)}",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                style = TabularNumberStyle
                            )
                            Text(
                                text = "Bollinger: ${tech.bollingerStatus} · Rango 52s: ${String.format("%.2f", tech.low52w)} - ${String.format("%.2f", tech.high52w)}",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                style = TabularNumberStyle
                            )
                            Text("Temática: ${tech.megatendencia}", color = EmeraldPositive, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                item {
                    TradingViewGauge(signal = TechnicalGaugeSignal.MANTENER)
                }
            }

            val verdict = state.verdict
            if (verdict != null) {
                item {
                    val accent = when (verdict.accion) {
                        "COMPRAR" -> EmeraldPositive
                        "VENDER" -> CoralNegative
                        else -> AmberAlert
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SlateCard),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Veredicto rápido", color = TextSecondary, fontSize = 12.sp)
                                Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.2f)) {
                                    Text(
                                        text = "${verdict.accion} · ${verdict.confianzaPct}%",
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(verdict.resumenEjecutivo, color = TextPrimary, fontSize = 14.sp)
                            verdict.puntosClave.forEach { punto ->
                                Text("• $punto", color = TextSecondary, fontSize = 13.sp)
                            }
                            Text(
                                text = "Entrada sugerida: ${verdict.entradaSugerida} · Riesgo: ${verdict.riesgo}",
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(verdict.modoAnalisis, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateCard),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Comité de 13 Leyendas, PDF y Noticias recientes (3 días)",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Próximo paso en Fase 3: tablero de consenso ponderado de las 13 leyendas, tope de riesgo, informe PDF descargable y feed de noticias de los últimos 3 días.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
