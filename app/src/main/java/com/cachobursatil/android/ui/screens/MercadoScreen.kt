package com.cachobursatil.android.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.cachobursatil.android.data.remote.AssetCategory
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.Formatters
import com.cachobursatil.android.ui.components.SectionHeader
import com.cachobursatil.android.ui.components.SelectablePill
import com.cachobursatil.android.ui.components.StatusBadge
import com.cachobursatil.android.ui.theme.AmberWarn
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState
import java.time.LocalDate

private enum class MarketSubView { QUOTES, RADAR, ALERTS }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MercadoScreen(
    state: MainUiState,
    onRefreshMarket: (AssetCategory) -> Unit,
    onCreateCaucion: (Double, Double, Int) -> Unit,
    onLoadRanking: () -> Unit,
    onAddAlert: (String, String, String, Double, String) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onAnalyzeTicker: (String) -> Unit
) {
    var subView by remember { mutableStateOf(MarketSubView.QUOTES) }
    var showCaucionPanel by remember { mutableStateOf(false) }
    var showAlertDialog by remember { mutableStateOf(false) }
    var alertTicker by remember { mutableStateOf("") }
    var alertPrice by remember { mutableStateOf("") }
    var alertNote by remember { mutableStateOf("") }

    var caucionDays by remember { mutableIntStateOf(1) }
    var caucionCapitalInput by remember { mutableStateOf("100000") }

    val freshTna1d = state.caucionCurve.effectiveTna1Dia()
    val effectiveTnaForDays = state.caucionCurve.rateForDays(caucionDays)
    val isLiveCaucion = state.caucionCurve.isFreshWithinLastHour()
    val (weekendDays, weekendDate) = remember { CaucionCalculator.upcomingWeekendSpan(LocalDate.now()) }
    val est = CaucionCalculator.estimate(
        capital = caucionCapitalInput.toDoubleOrNull() ?: 0.0,
        tna = effectiveTnaForDays,
        dias = caucionDays
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Pildoras compactas superiores: MEP + Caucion TNA (0,0% si sin dato ultima hora)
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
                    SelectablePill(
                        label = "MEP ${if (state.mep.precio > 0.0) Formatters.ars(state.mep.precio) else "$ 0"}",
                        selected = true,
                        onClick = { onRefreshMarket(state.selectedCategory) },
                        accent = CyanAccent
                    )
                    SelectablePill(
                        label = "Caución TNA ${Formatters.pct(freshTna1d)}",
                        selected = showCaucionPanel,
                        onClick = { showCaucionPanel = !showCaucionPanel },
                        accent = if (isLiveCaucion) EmeraldGain else AmberWarn
                    )
                }
                IconButton(onClick = { onRefreshMarket(state.selectedCategory) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = EmeraldGain)
                }
            }
        }

        // 2. Monitor de Caucion desplegable al tocar la pildora
        if (showCaucionPanel) {
            item {
                CachoCard(borderColor = if (isLiveCaucion) EmeraldGain.copy(alpha = 0.5f) else AmberWarn.copy(alpha = 0.5f)) {
                    SectionHeader(
                        title = "Monitor de Caución en Vivo (ARS)",
                        subtitle = if (isLiveCaucion) "Tasa en vivo (${state.caucionCurve.actualizadoHora}) · Finde: $weekendDays d ($weekendDate)"
                        else "Sin dato en vivo en la última hora (TNA = 0,0%)"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectablePill("1 día", caucionDays == 1, { caucionDays = 1 })
                        SelectablePill("Finde ($weekendDays d)", caucionDays == weekendDays, { caucionDays = weekendDays })
                        SelectablePill("7 días", caucionDays == 7, { caucionDays = 7 })
                        SelectablePill("30 días", caucionDays == 30, { caucionDays = 30 })
                    }
                    OutlinedTextField(
                        value = caucionCapitalInput,
                        onValueChange = { caucionCapitalInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Capital a caucionar (ARS)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TNA aplicada: ${Formatters.pct(effectiveTnaForDays)}",
                                style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = if (effectiveTnaForDays > 0.0) EmeraldGain else AmberWarn
                            )
                            Text(
                                text = "Interés: ${Formatters.ars(est.interesBruto)} · Final: ${Formatters.ars(est.montoFinal)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = {
                                val cap = caucionCapitalInput.toDoubleOrNull() ?: 0.0
                                onCreateCaucion(cap, effectiveTnaForDays, caucionDays)
                            },
                            enabled = effectiveTnaForDays > 0.0 && (caucionCapitalInput.toDoubleOrNull() ?: 0.0) > 0.0,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                        ) {
                            Text("Caucionar")
                        }
                    }
                }
            }
        }

        // 3. Chips horizontales unificados (Prototipo: CEDEARs, Acciones, Bonos, Letras, ONs, Radar Top 5, Alertas)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AssetCategory.entries) { cat ->
                    SelectablePill(
                        label = cat.label,
                        selected = subView == MarketSubView.QUOTES && cat == state.selectedCategory,
                        onClick = {
                            subView = MarketSubView.QUOTES
                            onRefreshMarket(cat)
                        },
                        accent = EmeraldGain
                    )
                }
                item {
                    SelectablePill(
                        label = "Radar Top 5",
                        selected = subView == MarketSubView.RADAR,
                        onClick = {
                            subView = MarketSubView.RADAR
                            if (state.rankingItems.isEmpty()) onLoadRanking()
                        },
                        accent = CyanAccent
                    )
                }
                item {
                    SelectablePill(
                        label = "Alertas (${state.alerts.size})",
                        selected = subView == MarketSubView.ALERTS,
                        onClick = { subView = MarketSubView.ALERTS },
                        accent = AmberWarn
                    )
                }
            }
        }

        when (subView) {
            MarketSubView.QUOTES -> {
                if (state.isLoadingMarket) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) { CircularProgressIndicator(color = EmeraldGain) }
                    }
                } else {
                    items(state.quotes.take(25), key = { it.ticker }) { q ->
                        val chg = q.changePct ?: 0.0
                        val chgColor = if (chg >= 0.0) EmeraldGain else CrimsonLoss
                        val alertMatch = state.alerts.firstOrNull { it.ticker.equals(q.ticker, true) }
                        val inZone = alertMatch != null && q.price <= alertMatch.precioObjetivo

                        CachoCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(q.ticker, style = MaterialTheme.typography.titleMedium)
                                        if (inZone) StatusBadge("EN ZONA", AmberWarn)
                                        if (q.paridadPct != null && q.paridadPct > 104.0) StatusBadge("PAR >104%", CrimsonLoss)
                                    }
                                    Text(
                                        text = "${q.category.label} · ${q.moneda}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (q.moneda == "USD") Formatters.usd(q.price) else Formatters.ars(q.price),
                                        style = TabularNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    val subMetric = if (q.paridadPct != null) {
                                        "Paridad ${Formatters.pct(q.paridadPct)}"
                                    } else {
                                        Formatters.pct(chg, true)
                                    }
                                    Text(
                                        text = subMetric,
                                        style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                        color = if (q.paridadPct != null) TextSecondary else chgColor
                                    )
                                }
                                TextButton(onClick = { onAnalyzeTicker(q.ticker) }) {
                                    Text("Ver", color = EmeraldGain)
                                }
                            }
                        }
                    }
                }
            }

            MarketSubView.RADAR -> {
                item {
                    CachoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader("Radar de Oportunidades Top 5", "Rendimiento 30d y cercanía a soporte")
                            OutlinedButton(onClick = onLoadRanking, enabled = !state.isLoadingRanking) {
                                Text(if (state.isLoadingRanking) "..." else "Actualizar")
                            }
                        }
                        if (state.rankingItems.isEmpty()) {
                            Text("Tocá Actualizar para escanear los CEDEARs líderes.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            state.rankingItems.take(5).forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(item.ticker, style = MaterialTheme.typography.titleSmall)
                                            if (item.enZonaSoporte) StatusBadge("EN ZONA", AmberWarn)
                                        }
                                        Text(
                                            text = "30d: ${Formatters.pct(item.monthlyReturnPct, true)} · ${item.megatendencia}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    item.soporte20dArs?.let { sup ->
                                        TextButton(onClick = { onAddAlert(item.ticker, "CEDEAR", "ARS", sup, "Soporte 20d") }) {
                                            Text("+ Alerta", color = CyanAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MarketSubView.ALERTS -> {
                item {
                    CachoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader("Alertas de Precio", "Avisos al tocar precio objetivo")
                            IconButton(onClick = { showAlertDialog = true }) {
                                Icon(Icons.Default.AddAlert, contentDescription = "Nueva alerta", tint = CyanAccent)
                            }
                        }
                        if (state.alerts.isEmpty()) {
                            Text("Sin alertas activas.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            state.alerts.forEach { al ->
                                val livePx = state.quotes.firstOrNull { it.ticker.equals(al.ticker, true) }?.price
                                val inZone = livePx != null && livePx <= al.precioObjetivo
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(al.ticker, style = MaterialTheme.typography.titleSmall)
                                            if (inZone) StatusBadge("EN ZONA", AmberWarn)
                                        }
                                        Text(
                                            text = "Objetivo: ${Formatters.num(al.precioObjetivo, 2)} ${al.moneda}" +
                                                if (al.nota.isNotBlank()) " · ${al.nota}" else "",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = { onDeleteAlert(al.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = CrimsonLoss)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAlertDialog) {
        AlertDialog(
            onDismissRequest = { showAlertDialog = false },
            title = { Text("Nueva alerta de precio") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = alertTicker,
                        onValueChange = { alertTicker = it.uppercase() },
                        label = { Text("Ticker (ej. NVDA)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = alertPrice,
                        onValueChange = { alertPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Precio objetivo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = alertNote,
                        onValueChange = { alertNote = it },
                        label = { Text("Nota opcional") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val px = alertPrice.toDoubleOrNull() ?: 0.0
                    onAddAlert(alertTicker, "CEDEAR", "ARS", px, alertNote)
                    alertTicker = ""
                    alertPrice = ""
                    alertNote = ""
                    showAlertDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showAlertDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
