package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.ui.components.MetricPill
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.EmeraldPositive
import com.cachobursatil.android.ui.theme.HairlineBorder
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarterasScreen(
    portfolios: List<PortfolioEntity>,
    selectedPortfolioId: Long,
    balances: List<PortfolioBalanceEntity>,
    positions: List<PositionEntity>,
    cauciones: List<CaucionEntity>,
    mepPrice: Double,
    onSelectPortfolio: (Long) -> Unit,
    onCreatePortfolio: (nombre: String, objetivo: String, nota: String) -> Unit,
    onUpdateBalances: (ars: Double, usd: Double) -> Unit,
    onLiquidarCaucion: (Long) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showBalanceDialog by remember { mutableStateOf(false) }

    val selectedPortfolio = portfolios.firstOrNull { it.id == selectedPortfolioId }
    val arsBalance = balances.firstOrNull { it.moneda == "ARS" }?.disponible ?: 0.0
    val usdBalance = balances.firstOrNull { it.moneda == "USD" }?.disponible ?: 0.0
    val activeCauciones = cauciones.filter { it.estado == "ACTIVA" }
    val caucionesArs = activeCauciones.filter { it.moneda == "ARS" }.sumOf { it.montoFinal }
    val totalArs = arsBalance + caucionesArs + (usdBalance * mepPrice)
    val totalUsd = if (mepPrice > 0.0) totalArs / mepPrice else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = !menuExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedPortfolio?.let { "${it.nombre} · ${it.objetivo.replace("_", " ")}" }
                            ?: "Cartera Principal",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        portfolios.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.nombre} (${p.objetivo.replace("_", " ")})") },
                                onClick = {
                                    onSelectPortfolio(p.id)
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nueva cartera")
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
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Patrimonio estimado", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "$${String.format("%,.0f", totalArs)} ARS",
                        color = TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumberStyle
                    )
                    Text(
                        text = "USD ${String.format("%,.0f", totalUsd)} (MEP $${String.format("%,.0f", mepPrice)})",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        style = TabularNumberStyle
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill("ARS disp.", "$${String.format("%,.0f", arsBalance)}", EmeraldPositive)
                        MetricPill("USD disp.", "USD ${String.format("%,.0f", usdBalance)}", AmberAlert)
                    }
                    OutlinedButton(
                        onClick = { showBalanceDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Editar saldos disponibles")
                    }
                }
            }
        }

        item {
            Text(
                text = "Cauciones activas (${activeCauciones.size})",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }

        if (activeCauciones.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateCard),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Text(
                        text = "No tenés cauciones activas en esta cartera. Podés cargar una en 1 toque desde el Monitor de Caución en Mercado.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(activeCauciones, key = { it.id }) { caucion ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SlateCard),
                    border = BorderStroke(1.dp, EmeraldPositive.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Caución ${caucion.plazoDias}d · TNA ${String.format("%.1f", caucion.tna)}%",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "A cobrar: $${String.format("%,.0f", caucion.montoFinal)} · Vence ${caucion.fechaVencimiento}",
                                color = EmeraldPositive,
                                fontSize = 12.sp,
                                style = TabularNumberStyle
                            )
                        }
                        Button(
                            onClick = { onLiquidarCaucion(caucion.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive)
                        ) {
                            Text("Liquidar", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tenencias (${positions.size})",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            if (positions.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "La carga de compras/ventas de CEDEARs, Bonos y ONs se activa en la Fase 2.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var objetivo by remember { mutableStateOf("LARGO_PLAZO") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nueva cartera") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre (ej. Vacaciones, Jubilación)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CORTO_PLAZO", "MEDIANO_PLAZO", "LARGO_PLAZO").forEach { obj ->
                            OutlinedButton(
                                onClick = { objetivo = obj },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(obj.substringBefore("_"), fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreatePortfolio(name, objetivo, "")
                    showCreateDialog = false
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showBalanceDialog) {
        var arsTxt by remember { mutableStateOf(arsBalance.toLong().toString()) }
        var usdTxt by remember { mutableStateOf(usdBalance.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { showBalanceDialog = false },
            title = { Text("Editar saldos disponibles") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = arsTxt,
                        onValueChange = { arsTxt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Saldo ARS") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = usdTxt,
                        onValueChange = { usdTxt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Saldo USD") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateBalances(arsTxt.toDoubleOrNull() ?: 0.0, usdTxt.toDoubleOrNull() ?: 0.0)
                    showBalanceDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showBalanceDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
