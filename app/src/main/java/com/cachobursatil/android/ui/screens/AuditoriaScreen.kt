package com.cachobursatil.android.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.domain.engine.AuditGroup
import com.cachobursatil.android.domain.engine.AuditPositionDecision
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.DepthSelectorRow
import com.cachobursatil.android.ui.components.EvaluationCriteriaCard
import com.cachobursatil.android.ui.components.Formatters
import com.cachobursatil.android.ui.components.SalubridadCard
import com.cachobursatil.android.ui.components.SectionHeader
import com.cachobursatil.android.ui.components.SelectablePill
import com.cachobursatil.android.ui.components.StatusBadge
import com.cachobursatil.android.ui.theme.AmberWarn
import com.cachobursatil.android.ui.theme.BgSurface
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuditoriaScreen(
    state: MainUiState,
    onRunAudit: () -> Unit,
    onStopAudit: () -> Unit,
    onToggleDecision: (String) -> Unit,
    onTogglePercent: (String) -> Unit,
    onExecuteThreePhase: (Boolean) -> Unit,
    onChangeDepth: (AnalysisDepth) -> Unit,
    onChangeCriteria: (EvaluationCriteriaConfig) -> Unit
) {
    var showCriteria by remember { mutableStateOf(false) }
    var caucionarRemanente by remember { mutableStateOf(true) }

    val rvList = state.auditDecisions.filter { it.group == AuditGroup.RENTA_VARIABLE }
    val bonosList = state.auditDecisions.filter { it.group == AuditGroup.BONOS_LETRAS }
    val onsList = state.auditDecisions.filter { it.group == AuditGroup.ONS }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Paso 3 Salubridad (Anillo circular + 4 barras)
            item { SalubridadCard(health = state.healthReport) }

            // 2. Controles de Auditoria Paso 2
            item {
                CachoCard {
                    SectionHeader(
                        title = "Paso 2 · Auditoría en 3 Tablas",
                        subtitle = "Evaluación paralela por clase de activo"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunAudit,
                            enabled = !state.isAuditing,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                        ) {
                            Text(if (state.isAuditing) "Auditando..." else "Auditar Cartera")
                        }
                        OutlinedButton(onClick = { showCriteria = !showCriteria }) {
                            Text(if (showCriteria) "Ocultar Criterios" else "Criterios y Profundidad")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Caucionar remanente ARS al finalizar", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = caucionarRemanente, onCheckedChange = { caucionarRemanente = it })
                    }
                    if (state.auditProgressText.isNotBlank()) {
                        Text(state.auditProgressText, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    }
                }
            }

            if (showCriteria) {
                item {
                    CachoCard {
                        DepthSelectorRow(selected = state.settings.analysisDepth, onSelect = onChangeDepth)
                    }
                }
                item {
                    EvaluationCriteriaCard(criteria = state.settings.criteria, onChange = onChangeCriteria)
                }
            }

            if (rvList.isNotEmpty()) {
                item { SectionHeader("1. Renta Variable (CEDEARs y Acciones)", "Peso, rendimiento y calidad") }
                items(rvList, key = { "rv_${it.ticker}" }) { d -> AuditDecisionCard(d, onToggleDecision, onTogglePercent) }
            }
            if (bonosList.isNotEmpty()) {
                item { SectionHeader("2. Bonos Soberanos y Letras", "Normalizado 1/100 VN · TIR y CER") }
                items(bonosList, key = { "bono_${it.ticker}" }) { d -> AuditDecisionCard(d, onToggleDecision, onTogglePercent) }
            }
            if (onsList.isNotEmpty()) {
                item { SectionHeader("3. Obligaciones Negociables (ONs)", "Control de paridad (>104%) y TIR") }
                items(onsList, key = { "on_${it.ticker}" }) { d -> AuditDecisionCard(d, onToggleDecision, onTogglePercent) }
            }

            if (state.reviews.isNotEmpty()) {
                item {
                    CachoCard {
                        SectionHeader("Historial de Auditorías", "Últimas revisiones guardadas")
                        state.reviews.take(5).forEach { r ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(r.creadoEn.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                                Text(r.resumen, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Barra inferior fija siempre visible (Prototipo + Skill: Ejecutar 3 Fases + Detener)
        HorizontalDivider(color = BorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onExecuteThreePhase(caucionarRemanente) },
                enabled = state.auditDecisions.any { it.selectedForExecution } && !state.isAuditing,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain),
                modifier = Modifier.weight(1f)
            ) {
                Text("Ejecutar 3 Fases")
            }
            Button(
                onClick = onStopAudit,
                enabled = state.isAuditing,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss),
                modifier = Modifier.weight(0.65f)
            ) {
                Text("Detener")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditDecisionCard(
    d: AuditPositionDecision,
    onToggleDecision: (String) -> Unit,
    onTogglePercent: (String) -> Unit
) {
    val actionColor = when (d.accion) {
        "ROTAR" -> CrimsonLoss
        "REFORZAR" -> EmeraldGain
        else -> CyanAccent
    }
    CachoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Checkbox(
                    checked = d.selectedForExecution,
                    onCheckedChange = { onToggleDecision(d.ticker) },
                    colors = CheckboxDefaults.colors(checkedColor = EmeraldGain)
                )
                Column {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(d.ticker, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(d.accion, actionColor)
                        d.alertaEspecial?.let { StatusBadge(it, AmberWarn) }
                    }
                    val pnlTxt = d.pnlPct?.let { " · P&L ${Formatters.pct(it, true)}" } ?: ""
                    Text("${d.metricLine}$pnlTxt", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            if (d.accion == "ROTAR") {
                SelectablePill(
                    label = "${d.porcentajeEjecucion}%",
                    selected = true,
                    onClick = { onTogglePercent(d.ticker) },
                    accent = AmberWarn
                )
            }
        }
        Text(d.motivo, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}
