package com.cachobursatil.android.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.PortfolioBalanceEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.domain.engine.FinancialRulesEngine
import com.cachobursatil.android.ui.components.MetricPill
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.CoralNegative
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
    onExecuteTrade: (
        ticker: String,
        tipoActivo: String,
        lado: String,
        cantidad: Double,
        precio: Double,
        moneda: String,
        tir: Double?,
        paridad: Double?
    ) -> Unit,
    onExportCsv: () -> String,
    onLiquidarCaucion: (Long) -> Unit
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var showTradeDialog by remember { mutableStateOf(false) }

    val selectedPortfolio = portfolios.firstOrNull { it.id == selectedPortfolioId }
    val arsBalance = balances.firstOrNull { it.moneda == "ARS" }?.disponible ?: 0.0
    val usdBalance = balances.firstOrNull { it.moneda == "USD" }?.disponible ?: 0.0
    val activeCauciones = cauciones.filter { it.estado == "ACTIVA" }
    val caucionesArs = activeCauciones.filter { it.moneda == "ARS" }.sumOf { it.montoFinal }

    val positionsArs = positions.sumOf { pos ->
        val isRf = pos.tipoActivo in listOf("BONO", "LETRA", "ON")
        val factor = if (isRf && pos.ultimoPrecio > 5.0) 0.01 else 1.0
        val raw = pos.cantidad * pos.ultimoPrecio * factor
        if (pos.moneda == "USD") raw * mepPrice else raw
    }

    val totalArs = arsBalance + caucionesArs + positionsArs + (usdBalance * mepPrice)
    val totalUsd = if (mepPrice > 0.0) totalArs / mepPrice else 0.0

    val rentaVariable = positions.filter { it.tipoActivo == "CEDEAR" || it.tipoActivo == "ACCION" }
    val soberanosLetras = positions.filter { it.tipoActivo == "BONO" || it.tipoActivo == "LETRA" }
    val ons = positions.filter { it.tipoActivo == "ON" }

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
                    Text("Patrimonio total estimado", color = TextSecondary, fontSize = 12.sp)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showTradeDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+ Operar", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showBalanceDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Saldos")
                        }
                        OutlinedButton(
                            onClick = {
                                val csv = onExportCsv()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Cacho Bursátil - Cartera CSV")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(intent, "Exportar cartera CSV"))
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Exportar CSV")
                        }
                    }
                }
            }
        }

        if (rentaVariable.isNotEmpty()) {
            item {
                Text("Renta Variable (${rentaVariable.size})", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            items(rentaVariable, key = { "rv_${it.ticker}" }) { pos ->
                val pnlPct = if (pos.precioPromedio > 0.0) {
                    ((pos.ultimoPrecio - pos.precioPromedio) / pos.precioPromedio) * 100.0
                } else 0.0
                PositionRowCard(
                    ticker = pos.ticker,
                    subtitle = "${pos.tipoActivo} · Cant: ${String.format("%.2f", pos.cantidad)}",
                    rightTop = "${if (pos.moneda == "USD") "USD " else "$"}${String.format("%,.2f", pos.ultimoPrecio)}",
                    rightBottom = "${if (pnlPct >= 0) "+" else ""}${String.format("%.1f", pnlPct)}%",
                    rightBottomColor = if (pnlPct >= 0) EmeraldPositive else CoralNegative,
                    badge = null
                )
            }
        }

        if (soberanosLetras.isNotEmpty()) {
            item {
                Text("Bonos Soberanos y Letras (${soberanosLetras.size})", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            items(soberanosLetras, key = { "rf_${it.ticker}" }) { pos ->
                val norm = FinancialRulesEngine.normalizeFixedIncomePair(pos.precioPromedio, pos.ultimoPrecio)
                PositionRowCard(
                    ticker = pos.ticker,
                    subtitle = "${pos.tipoActivo} · VN: ${String.format("%,.0f", pos.cantidad)}",
                    rightTop = "${if (pos.moneda == "USD") "USD " else "$"}${String.format("%,.2f", norm.ultimoPrecio100)}",
                    rightBottom = pos.tir?.let { "TIR ${String.format("%.1f", it)}%" } ?: "Evaluar al vencimiento",
                    rightBottomColor = TextSecondary,
                    badge = null
                )
            }
        }

        if (ons.isNotEmpty()) {
            item {
                Text("Obligaciones Negociables (${ons.size})", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            items(ons, key = { "on_${it.ticker}" }) { pos ->
                val overheated = FinancialRulesEngine.isOnParityOverheated(pos.paridad)
                PositionRowCard(
                    ticker = pos.ticker,
                    subtitle = "ON · VN: ${String.format("%,.0f", pos.cantidad)}",
                    rightTop = pos.paridad?.let { "Paridad ${String.format("%.1f", it)}%" }
                        ?: "${if (pos.moneda == "USD") "USD " else "$"}${String.format("%,.2f", pos.ultimoPrecio)}",
                    rightBottom = pos.tir?.let { "TIR ${String.format("%.1f", it)}%" } ?: "Renta fija corporativa",
                    rightBottomColor = if (overheated) AmberAlert else TextSecondary,
                    badge = if (overheated) "PARIDAD >104%" else null
                )
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Cauciones activas (${activeCauciones.size})", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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
                        text = "No tenés cauciones activas. Podés cargar una en 1 toque desde el Monitor de Caución en Mercado.",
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
    }

    if (showTradeDialog) {
        var ticker by remember { mutableStateOf("") }
        var tipo by remember { mutableStateOf("CEDEAR") }
        var lado by remember { mutableStateOf("COMPRA") }
        var moneda by remember { mutableStateOf("ARS") }
        var qtyTxt by remember { mutableStateOf("") }
        var pxTxt by remember { mutableStateOf("") }
        var paridadTxt by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showTradeDialog = false },
            title = { Text("Registrar operación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = lado == "COMPRA", onClick = { lado = "COMPRA" }, label = { Text("Compra") })
                        FilterChip(selected = lado == "VENTA", onClick = { lado = "VENTA" }, label = { Text("Venta") })
                        FilterChip(selected = moneda == "ARS", onClick = { moneda = if (moneda == "ARS") "USD" else "ARS" }, label = { Text(moneda) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CEDEAR", "ACCION", "BONO", "ON").forEach { t ->
                            FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(
                        value = ticker,
                        onValueChange = { ticker = it.uppercase().take(10) },
                        label = { Text("Ticker (ej. NVDA, AL30, YMCQO)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyTxt,
                            onValueChange = { qtyTxt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Cantidad") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pxTxt,
                            onValueChange = { pxTxt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Precio") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (tipo == "ON" || tipo == "BONO") {
                        OutlinedTextField(
                            value = paridadTxt,
                            onValueChange = { paridadTxt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Paridad % (opcional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onExecuteTrade(
                        ticker,
                        tipo,
                        lado,
                        qtyTxt.toDoubleOrNull() ?: 0.0,
                        pxTxt.toDoubleOrNull() ?: 0.0,
                        moneda,
                        null,
                        paridadTxt.toDoubleOrNull()
                    )
                    showTradeDialog = false
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showTradeDialog = false }) { Text("Cancelar") }
            }
        )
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
                            FilterChip(
                                selected = objetivo == obj,
                                onClick = { objetivo = obj },
                                label = { Text(obj.substringBefore("_"), fontSize = 11.sp) }
                            )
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

@Composable
private fun PositionRowCard(
    ticker: String,
    subtitle: String,
    rightTop: String,
    rightBottom: String,
    rightBottomColor: androidx.compose.ui.graphics.Color,
    badge: String?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, if (badge != null) AmberAlert else HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(ticker, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (badge != null) {
                        Surface(shape = RoundedCornerShape(6.dp), color = AmberAlert.copy(alpha = 0.2f)) {
                            Text(
                                text = badge,
                                color = AmberAlert,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(rightTop, color = TextPrimary, fontWeight = FontWeight.SemiBold, style = TabularNumberStyle)
                Text(rightBottom, color = rightBottomColor, fontSize = 12.sp, style = TabularNumberStyle)
            }
        }
    }
}
