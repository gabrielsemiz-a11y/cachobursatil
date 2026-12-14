package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.local.PriceAlertEntity
import com.cachobursatil.android.data.remote.AssetCategory
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.domain.engine.FinancialRulesEngine
import com.cachobursatil.android.ui.components.MetricPill
import com.cachobursatil.android.ui.theme.AmberAlert
import com.cachobursatil.android.ui.theme.CoralNegative
import com.cachobursatil.android.ui.theme.EmeraldPositive
import com.cachobursatil.android.ui.theme.HairlineBorder
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.SlateSurface
import com.cachobursatil.android.ui.theme.TabularNumberStyle
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MarketSubTab
import com.cachobursatil.android.ui.viewmodel.MarketUiState
import java.time.LocalDate

@Composable
fun MercadoScreen(
    state: MarketUiState,
    alerts: List<PriceAlertEntity>,
    availableArs: Double,
    onSelectSubTab: (MarketSubTab) -> Unit,
    onSelectCategory: (AssetCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onRefreshRanking: () -> Unit,
    onQuickCaucion: (capital: Double, tna: Double, dias: Int) -> Unit,
    onSaveAlert: (ticker: String, objetivo: Double, nota: String) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onOpenAnalysis: (String) -> Unit
) {
    var showCaucionMonitor by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    val (weekendDays, _) = remember(today) { CaucionCalculator.upcomingWeekendSpan(today) }
    var selectedDays by remember { mutableIntStateOf(1) }
    var capitalInput by remember(availableArs) {
        mutableStateOf(if (availableArs > 0.0) availableArs.toLong().toString() else "100000")
    }

    val livePriceByTicker = remember(state.quotes) { state.quotes.associate { it.ticker to it.price } }
    val filteredQuotes = remember(state.quotes, state.searchQuery) {
        val q = state.searchQuery.trim().uppercase()
        if (q.isEmpty()) state.quotes else state.quotes.filter { it.ticker.contains(q) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.isLoading || state.isLoadingRanking) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill(
                            label = "MEP",
                            value = "$${String.format("%,.0f", state.mep.precio)}",
                            accent = EmeraldPositive
                        )
                        MetricPill(
                            label = "Caución 1d",
                            value = "${String.format("%.1f", state.caucionCurve.tna1Dia)}%",
                            accent = AmberAlert
                        )
                    }
                    IconButton(onClick = {
                        if (state.subTab == MarketSubTab.RANKING || state.subTab == MarketSubTab.RADAR) {
                            onRefreshRanking()
                        } else {
                            onRefresh()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Actualizar mercado",
                            tint = TextPrimary
                        )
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Monitor de Caución en Vivo",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "${state.caucionCurve.fuente} · ${state.caucionCurve.actualizadoHora}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { showCaucionMonitor = !showCaucionMonitor },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(if (showCaucionMonitor) "Ocultar" else "Calcular", fontSize = 12.sp)
                            }
                        }

                        if (showCaucionMonitor) {
                            val tnaForDays = state.caucionCurve.rateForDays(selectedDays)
                            val cap = capitalInput.toDoubleOrNull() ?: 0.0
                            val estimate = CaucionCalculator.estimate(cap, tnaForDays, selectedDays, today)

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(selected = selectedDays == 1, onClick = { selectedDays = 1 }, label = { Text("1 día") })
                                FilterChip(selected = selectedDays == weekendDays, onClick = { selectedDays = weekendDays }, label = { Text("Finde (${weekendDays}d)") })
                                FilterChip(selected = selectedDays == 7, onClick = { selectedDays = 7 }, label = { Text("7 días") })
                                FilterChip(selected = selectedDays == 14, onClick = { selectedDays = 14 }, label = { Text("14 días") })
                                FilterChip(selected = selectedDays == 30, onClick = { selectedDays = 30 }, label = { Text("30 días") })
                            }

                            OutlinedTextField(
                                value = capitalInput,
                                onValueChange = { capitalInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Capital ARS (Disp: $${String.format("%,.0f", availableArs)})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("TNA ${String.format("%.1f", tnaForDays)}% · ${selectedDays}d", color = TextSecondary, fontSize = 12.sp)
                                    Text(
                                        text = "+$${String.format("%,.0f", estimate.interesBruto)} interés est.",
                                        color = EmeraldPositive,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        style = TabularNumberStyle
                                    )
                                }
                                Button(
                                    onClick = { onQuickCaucion(cap, tnaForDays, selectedDays) },
                                    enabled = cap > 0.0,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive)
                                ) {
                                    Text("Caucionar", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MarketSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.subTab == tab,
                            onClick = { onSelectSubTab(tab) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            when (state.subTab) {
                MarketSubTab.COTIZACIONES -> {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssetCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategory == cat,
                                    onClick = { onSelectCategory(cat) },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Buscar ticker (ej. NVDA, AL30, YMCQO)") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filteredQuotes, key = { "${it.category.name}_${it.ticker}" }) { quote ->
                        val alert = alerts.firstOrNull { it.ticker == quote.ticker }
                        val inZone = alert != null && quote.price <= alert.precioObjetivo
                        QuoteRowCard(quote = quote, inAlertZone = inZone, onClick = { onOpenAnalysis(quote.ticker) })
                    }
                }

                MarketSubTab.RANKING, MarketSubTab.RADAR -> {
                    val listToShow = if (state.subTab == MarketSubTab.RADAR) {
                        state.rankingItems.sortedByDescending { it.enZonaSoporte }.take(5)
                    } else {
                        state.rankingItems
                    }
                    if (listToShow.isEmpty() && !state.isLoadingRanking) {
                        item {
                            OutlinedButton(onClick = onRefreshRanking, modifier = Modifier.fillMaxWidth()) {
                                Text("Cargar Ranking y Radar Top 5")
                            }
                        }
                    }
                    items(listToShow, key = { it.ticker }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SlateCard),
                            border = BorderStroke(1.dp, if (item.enZonaSoporte) AmberAlert else HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(item.ticker, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                            if (item.enZonaSoporte) {
                                                Surface(shape = RoundedCornerShape(6.dp), color = AmberAlert.copy(alpha = 0.2f)) {
                                                    Text(
                                                        "EN ZONA",
                                                        color = AmberAlert,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(item.megatendencia, color = TextSecondary, fontSize = 12.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val sign = if (item.monthlyReturnPct >= 0.0) "+" else ""
                                        Text(
                                            text = "$sign${String.format("%.1f", item.monthlyReturnPct)}% (30d)",
                                            color = if (item.monthlyReturnPct >= 0.0) EmeraldPositive else CoralNegative,
                                            fontWeight = FontWeight.Bold,
                                            style = TabularNumberStyle
                                        )
                                        Text(
                                            text = "RSI ${String.format("%.0f", item.rsi14 ?: 50.0)}",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            style = TabularNumberStyle
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenAnalysis(item.ticker) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Analizar", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            val sop = item.soporte20dArs ?: item.priceArs
                                            onSaveAlert(item.ticker, sop, "Soporte técnico 20d")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+ Alerta soporte", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                MarketSubTab.ALERTAS -> {
                    item {
                        var tkAlert by remember { mutableStateOf("") }
                        var pxAlert by remember { mutableStateOf("") }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SlateCard),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Nueva alerta de precio", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = tkAlert,
                                        onValueChange = { tkAlert = it.uppercase().take(10) },
                                        label = { Text("Ticker") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = pxAlert,
                                        onValueChange = { pxAlert = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                        label = { Text("Objetivo") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        val p = pxAlert.toDoubleOrNull() ?: 0.0
                                        if (tkAlert.isNotBlank() && p > 0.0) {
                                            onSaveAlert(tkAlert, p, "Alerta manual")
                                            tkAlert = ""
                                            pxAlert = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Guardar alerta")
                                }
                            }
                        }
                    }
                    items(alerts, key = { it.id }) { alert ->
                        val live = livePriceByTicker[alert.ticker]
                        val inZone = live != null && live <= alert.precioObjetivo
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SlateCard),
                            border = BorderStroke(1.dp, if (inZone) AmberAlert else HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(alert.ticker, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        if (inZone) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = AmberAlert.copy(alpha = 0.2f)) {
                                                Text(
                                                    "EN ZONA",
                                                    color = AmberAlert,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Objetivo: $${String.format("%,.2f", alert.precioObjetivo)} · ${alert.nota}",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        style = TabularNumberStyle
                                    )
                                }
                                IconButton(onClick = { onDeleteAlert(alert.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Borrar alerta", tint = CoralNegative)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteRowCard(
    quote: MarketQuote,
    inAlertZone: Boolean,
    onClick: () -> Unit
) {
    val isOverheatedOn = quote.category == AssetCategory.ON &&
        FinancialRulesEngine.isOnParityOverheated(quote.paridadPct)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, if (isOverheatedOn || inAlertZone) AmberAlert else HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(quote.ticker, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (inAlertZone) {
                        Surface(shape = RoundedCornerShape(6.dp), color = AmberAlert.copy(alpha = 0.2f)) {
                            Text(
                                text = "EN ZONA",
                                color = AmberAlert,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isOverheatedOn) {
                        Surface(shape = RoundedCornerShape(6.dp), color = AmberAlert.copy(alpha = 0.2f)) {
                            Text(
                                text = "PARIDAD >104%",
                                color = AmberAlert,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text("${quote.category.label} · ${quote.moneda}", color = TextSecondary, fontSize = 12.sp)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (quote.moneda == "USD") "USD " else "$"}${String.format("%,.2f", quote.price)}",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    style = TabularNumberStyle
                )
                val pct = quote.changePct
                if (pct != null && (quote.category == AssetCategory.CEDEAR || quote.category == AssetCategory.ACCION)) {
                    val color = if (pct >= 0.0) EmeraldPositive else CoralNegative
                    val sign = if (pct >= 0.0) "+" else ""
                    Text(
                        text = "$sign${String.format("%.2f", pct)}%",
                        color = color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        style = TabularNumberStyle
                    )
                } else if (quote.paridadPct != null) {
                    Text(
                        text = "Paridad ${String.format("%.1f", quote.paridadPct)}%",
                        color = if (isOverheatedOn) AmberAlert else TextSecondary,
                        fontSize = 12.sp,
                        style = TabularNumberStyle
                    )
                }
            }
        }
    }
}
