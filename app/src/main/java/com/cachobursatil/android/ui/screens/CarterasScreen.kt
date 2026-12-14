package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.domain.engine.AuditGroup
import com.cachobursatil.android.domain.engine.FinancialRulesEngine
import com.cachobursatil.android.domain.engine.PortfolioAuditEngine
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.Formatters
import com.cachobursatil.android.ui.components.SectionHeader
import com.cachobursatil.android.ui.components.SelectablePill
import com.cachobursatil.android.ui.components.StatusBadge
import com.cachobursatil.android.ui.theme.AmberWarn
import com.cachobursatil.android.ui.theme.BorderSubtle
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarterasScreen(
    state: MainUiState,
    onSelectPortfolio: (Long) -> Unit,
    onCreatePortfolio: (String, String, String) -> Unit,
    onUpdateBalance: (String, Double) -> Unit,
    onExecuteTrade: (String, String, String, Double, Double, String, Double?, Double?) -> Unit,
    onLiquidarCaucion: (Long) -> Unit,
    onExportCsv: () -> Unit,
    onDismissCsv: () -> Unit
) {
    var showNewPortfolio by remember { mutableStateOf(false) }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var showTradeDialog by remember { mutableStateOf(false) }
    var showStep1 by remember { mutableStateOf(false) }

    var newPortName by remember { mutableStateOf("") }
    var newPortGoal by remember { mutableStateOf("LARGO_PLAZO") }

    var balMoneda by remember { mutableStateOf("ARS") }
    var balMonto by remember { mutableStateOf("") }

    var trTicker by remember { mutableStateOf("") }
    var trTipo by remember { mutableStateOf("CEDEAR") }
    var trLado by remember { mutableStateOf("COMPRA") }
    var trMoneda by remember { mutableStateOf("ARS") }
    var trCant by remember { mutableStateOf("") }
    var trPrecio by remember { mutableStateOf("") }
    var trTir by remember { mutableStateOf("") }
    var trParidad by remember { mutableStateOf("") }

    val arsCash = state.balances.firstOrNull { it.moneda == "ARS" }?.disponible ?: 0.0
    val usdCash = state.balances.firstOrNull { it.moneda == "USD" }?.disponible ?: 0.0

    val rvPositions = state.positions.filter { PortfolioAuditEngine.classifyGroup(it.tipoActivo) == AuditGroup.RENTA_VARIABLE }
    val bonosPositions = state.positions.filter { PortfolioAuditEngine.classifyGroup(it.tipoActivo) == AuditGroup.BONOS_LETRAS }
    val onsPositions = state.positions.filter { PortfolioAuditEngine.classifyGroup(it.tipoActivo) == AuditGroup.ONS }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Selector multi-cartera
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.portfolios.forEach { p ->
                        SelectablePill(
                            label = p.nombre,
                            selected = p.id == state.activePortfolioId,
                            onClick = { onSelectPortfolio(p.id) }
                        )
                    }
                }
                TextButton(onClick = { showNewPortfolio = true }) {
                    Text("+ Nueva", color = EmeraldGain)
                }
            }
        }

        // 2. Tarjeta Hero de Patrimonio Total (ARS + USD) + chips de efectivo disponible (Prototipo)
        item {
            CachoCard(borderColor = EmeraldGain.copy(alpha = 0.4f)) {
                Text("Patrimonio Total", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(
                    text = "${Formatters.ars(state.totalPatrimonyArs)} ARS",
                    style = TabularNumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = Formatters.usd(state.totalPatrimonyUsd),
                    style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = TextSecondary
                )
                Text("Efectivo disponible", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge("● ARS ${Formatters.ars(arsCash)}", EmeraldGain)
                    StatusBadge("● ${Formatters.usd(usdCash)}", CyanAccent)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showTradeDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                    ) { Text("Registrar Operación") }
                    OutlinedButton(onClick = { showBalanceDialog = true }) { Text("Editar Saldo") }
                    OutlinedButton(onClick = onExportCsv) { Text("Exportar CSV") }
                }
            }
        }

        // 3. Bloques separados por clase de activo (Prototipo + Skill)
        if (rvPositions.isNotEmpty()) {
            item { SectionHeader("Renta Variable (${rvPositions.size})", "CEDEARs y Acciones") }
            items(rvPositions, key = { "rv_${it.portfolioId}_${it.ticker}" }) { pos -> PositionRowCard(pos) }
        }
        if (bonosPositions.isNotEmpty()) {
            item { SectionHeader("Bonos Soberanos y Letras (${bonosPositions.size})", "Valuación normalizada 1/100 VN") }
            items(bonosPositions, key = { "bono_${it.portfolioId}_${it.ticker}" }) { pos -> PositionRowCard(pos) }
        }
        if (onsPositions.isNotEmpty()) {
            item { SectionHeader("Obligaciones Negociables (${onsPositions.size})", "Control de paridad y TIR") }
            items(onsPositions, key = { "on_${it.portfolioId}_${it.ticker}" }) { pos -> PositionRowCard(pos) }
        }
        if (state.positions.isEmpty()) {
            item {
                CachoCard {
                    Text("Todavía no registraste posiciones en esta cartera.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // 4. Tarjeta destacada de Cauciones con boton directo Liquidar
        item { SectionHeader("Caución", "Colocaciones activas y liquidadas") }
        if (state.cauciones.isEmpty()) {
            item {
                CachoCard {
                    Text("No hay cauciones registradas.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            items(state.cauciones, key = { it.id }) { c ->
                CachoCard(borderColor = if (c.estado == "ACTIVA") EmeraldGain.copy(alpha = 0.6f) else BorderSubtle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${Formatters.ars(c.capital)} · ${c.plazoDias}d", style = MaterialTheme.typography.titleSmall)
                                StatusBadge(c.estado, if (c.estado == "ACTIVA") EmeraldGain else TextSecondary)
                            }
                            Text(
                                text = "TNA ${Formatters.pct(c.tna)} · Vence ${c.fechaVencimiento} · Final ${Formatters.ars(c.montoFinal)}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (c.estado == "ACTIVA") {
                            OutlinedButton(onClick = { onLiquidarCaucion(c.id) }) {
                                Text("Liquidar", color = EmeraldGain)
                            }
                        }
                    }
                }
            }
        }

        // 5. Paso 1: Propuesta de Cartera Inicial
        item {
            CachoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Paso 1 · Cartera Inicial Sugerida", style = MaterialTheme.typography.titleMedium)
                        Text("Distribución núcleo + renta fija + caución", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { showStep1 = !showStep1 }) {
                        Text(if (showStep1) "Ocultar" else "Ver", color = CyanAccent)
                    }
                }
                if (showStep1) {
                    state.step1Proposal.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.ticker} (${item.tipoActivo})", style = MaterialTheme.typography.titleSmall)
                                Text(item.motivo, style = MaterialTheme.typography.bodySmall)
                            }
                            StatusBadge("${item.pesoPct}%", EmeraldGain)
                        }
                    }
                }
            }
        }
    }

    if (showNewPortfolio) {
        AlertDialog(
            onDismissRequest = { showNewPortfolio = false },
            title = { Text("Nueva cartera") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPortName,
                        onValueChange = { newPortName = it },
                        label = { Text("Nombre (ej. Renta Fija USD)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPortGoal,
                        onValueChange = { newPortGoal = it },
                        label = { Text("Objetivo") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreatePortfolio(newPortName, newPortGoal, "")
                    newPortName = ""
                    showNewPortfolio = false
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPortfolio = false }) { Text("Cancelar") }
            }
        )
    }

    if (showBalanceDialog) {
        AlertDialog(
            onDismissRequest = { showBalanceDialog = false },
            title = { Text("Actualizar saldo disponible") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill("ARS", balMoneda == "ARS", { balMoneda = "ARS" })
                        SelectablePill("USD", balMoneda == "USD", { balMoneda = "USD" }, CyanAccent)
                    }
                    OutlinedTextField(
                        value = balMonto,
                        onValueChange = { balMonto = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Nuevo saldo en $balMoneda") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBalance(balMoneda, balMonto.toDoubleOrNull() ?: 0.0)
                    balMonto = ""
                    showBalanceDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showBalanceDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showTradeDialog) {
        AlertDialog(
            onDismissRequest = { showTradeDialog = false },
            title = { Text("Registrar operación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectablePill("COMPRA", trLado == "COMPRA", { trLado = "COMPRA" }, EmeraldGain)
                        SelectablePill("VENTA", trLado == "VENTA", { trLado = "VENTA" }, CrimsonLoss)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CEDEAR", "ACCION", "BONO", "LETRA", "ON").forEach { t ->
                            SelectablePill(t, trTipo == t, { trTipo = t }, CyanAccent)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectablePill("ARS", trMoneda == "ARS", { trMoneda = "ARS" })
                        SelectablePill("USD", trMoneda == "USD", { trMoneda = "USD" }, CyanAccent)
                    }
                    OutlinedTextField(
                        value = trTicker,
                        onValueChange = { trTicker = it.uppercase() },
                        label = { Text("Ticker (ej. SPY, AL30, YMCQO)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = trCant,
                        onValueChange = { trCant = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Cantidad / Nominales") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = trPrecio,
                        onValueChange = { trPrecio = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Precio unitario") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    if (trTipo in listOf("BONO", "LETRA", "ON")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = trTir,
                                onValueChange = { trTir = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("TIR %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = trParidad,
                                onValueChange = { trParidad = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Paridad %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onExecuteTrade(
                        trTicker,
                        trTipo,
                        trLado,
                        trCant.toDoubleOrNull() ?: 0.0,
                        trPrecio.toDoubleOrNull() ?: 0.0,
                        trMoneda,
                        trTir.toDoubleOrNull(),
                        trParidad.toDoubleOrNull()
                    )
                    showTradeDialog = false
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showTradeDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (state.exportedCsvPreview != null) {
        AlertDialog(
            onDismissRequest = onDismissCsv,
            title = { Text("Exportación CSV") },
            text = {
                OutlinedTextField(
                    value = state.exportedCsvPreview,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = onDismissCsv) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun PositionRowCard(pos: PositionEntity) {
    val isRf = pos.tipoActivo in listOf("BONO", "LETRA", "ON")
    val norm = if (isRf) FinancialRulesEngine.normalizeFixedIncomePair(pos.precioPromedio, pos.ultimoPrecio) else null
    val overheatedOn = pos.tipoActivo == "ON" && FinancialRulesEngine.isOnParityOverheated(pos.paridad)

    CachoCard(borderColor = if (overheatedOn) CrimsonLoss else BorderSubtle) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(pos.ticker, style = MaterialTheme.typography.titleSmall)
                StatusBadge(pos.tipoActivo, CyanAccent)
                if (overheatedOn) StatusBadge("PAR >104%", CrimsonLoss)
            }
            Text(
                text = "${Formatters.num(pos.cantidad, 0)} u.",
                style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
        }
        val detailLine = if (isRf && norm != null) {
            val par = pos.paridad?.let { " · Paridad ${Formatters.pct(it)}" } ?: ""
            val tir = pos.tir?.let { " · TIR ${Formatters.pct(it)}" } ?: ""
            "VN 100: ${Formatters.num(norm.ultimoPrecio100, 2)}$par$tir"
        } else {
            val pnl = if (pos.precioPromedio > 0.0) ((pos.ultimoPrecio - pos.precioPromedio) / pos.precioPromedio) * 100.0 else 0.0
            "Prom: ${Formatters.num(pos.precioPromedio, 2)} · Últ: ${Formatters.num(pos.ultimoPrecio, 2)} (${Formatters.pct(pnl, true)})"
        }
        Text(detailLine, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
