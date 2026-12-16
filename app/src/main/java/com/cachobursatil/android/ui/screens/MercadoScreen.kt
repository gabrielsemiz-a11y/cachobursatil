package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cachobursatil.android.data.local.CustomAssetEntity
import com.cachobursatil.android.data.local.PriceAlertEntity
import com.cachobursatil.android.data.remote.CaucionCurve
import com.cachobursatil.android.data.remote.FixedIncomeOpportunity
import com.cachobursatil.android.data.remote.MarketCategory
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.data.remote.MepQuote
import com.cachobursatil.android.data.remote.RadarOpportunity
import com.cachobursatil.android.domain.engine.ArNumberParser
import com.cachobursatil.android.domain.engine.Formatters
import com.cachobursatil.android.domain.engine.TickerCatalog
import com.cachobursatil.android.ui.components.ActionPillButton
import com.cachobursatil.android.ui.components.ArDecimalField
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
import com.cachobursatil.android.ui.viewmodel.TradePrefill
import java.util.Locale

private data class AlertDraft(
    val ticker: String = "",
    val assetType: String = "CEDEAR",
    val currency: String = "ARS",
    val suggestedPrice: Double = 0.0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MercadoScreen(
    state: MainUiState,
    onSelectCategory: (MarketCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefreshMarket: () -> Unit,
    onRefreshRadar: () -> Unit,
    onOpenAnalysis: (String) -> Unit,
    onQuickBuy: (TradePrefill) -> Unit,
    onCreateAlert: (ticker: String, assetType: String, currency: String, targetPrice: Double, condicion: String, nota: String) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onAddCustomAsset: (ticker: String, nombre: String, tipo: String, moneda: String) -> Unit
) {
    var radarExpanded by remember { mutableStateOf(false) }
    var alertsExpanded by remember { mutableStateOf(false) }
    var showAddAssetDialog by remember { mutableStateOf(false) }
    var alertDraft by remember { mutableStateOf<AlertDraft?>(null) }

    val quotes = state.currentCategoryQuotes

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Encabezado de mercado en vivo
        item(key = "live_market_header") {
            LiveMarketHeaderCard(
                mepQuote = state.mepQuote,
                caucionCurve = state.caucionCurve,
                isBymaOpen = state.isBymaOpen
            )
        }

        // 2. Selector horizontal de categorías
        item(key = "category_selector") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MarketCategory.entries, key = { it.name }) { category ->
                    val selected = category == state.selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        label = {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CardDark,
                            labelColor = TextSecondary,
                            selectedContainerColor = EmeraldGain.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldGain
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderSubtle,
                            selectedBorderColor = EmeraldGain
                        )
                    )
                }
            }
        }

        // 3. Buscador + botones Actualizar y + Especie
        item(key = "search_and_actions") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.marketSearch,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                    placeholder = {
                        Text(
                            text = "Buscar especie (ej. AAPL, YPFD, AL30)",
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar especie",
                            tint = TextSecondary
                        )
                    },
                    trailingIcon = {
                        if (state.marketSearch.isNotBlank()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardElevated,
                        unfocusedContainerColor = CardElevated,
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                val suggestions = remember(state.marketSearch, state.allKnownQuotes, state.positions) {
                    TickerCatalog.search(
                        query = state.marketSearch,
                        liveQuotes = state.allKnownQuotes,
                        positions = state.positions,
                        limit = 7
                    )
                }
                if (state.marketSearch.isNotBlank() && suggestions.isNotEmpty()) {
                    CachoCard(borderColor = CyanAccent.copy(alpha = 0.45f)) {
                        Text(
                            text = "Coincidencias rápidas (${suggestions.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold
                        )
                        suggestions.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAnalysis(item.ticker) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.ticker,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.assetType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanAccent
                                        )
                                    }
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    item.livePrice?.let { pr ->
                                        Text(
                                            text = Formatters.money(pr, item.currency),
                                            style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    Text(
                                        text = "Analizar →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldGain,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRefreshMarket,
                        enabled = !state.isLoadingMarket,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGain,
                            contentColor = Color(0xFF041C14),
                            disabledContainerColor = CardElevated,
                            disabledContentColor = TextSecondary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (state.isLoadingMarket) "Actualizando..." else "Actualizar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { showAddAssetDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = CyanAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "Especie",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (state.isLoadingMarket) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = EmeraldGain,
                        trackColor = CardElevated
                    )
                }

                state.marketError?.let { err ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CrimsonLoss.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CrimsonLoss.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = err,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonLoss
                        )
                    }
                }
            }
        }

        // 4. Sección desplegable: Radar de Oportunidades
        item(key = "radar_section") {
            RadarOpportunitiesSection(
                expanded = radarExpanded,
                onToggleExpanded = { radarExpanded = !radarExpanded },
                opportunities = state.radarOpportunities,
                fixedIncomeOpportunities = state.fixedIncomeOpportunities,
                macroCaption = state.macroSnapshot.formatForUi(),
                isLoading = state.isLoadingRadar,
                onRefreshRadar = onRefreshRadar,
                onOpenAnalysis = onOpenAnalysis,
                onQuickBuy = onQuickBuy
            )
        }

        // 5. Sección desplegable: Alertas de Precio
        item(key = "alerts_section") {
            PriceAlertsSection(
                expanded = alertsExpanded,
                onToggleExpanded = { alertsExpanded = !alertsExpanded },
                alerts = state.alerts,
                onOpenNewAlert = {
                    alertDraft = AlertDraft(
                        assetType = state.selectedCategory.assetType,
                        currency = "ARS"
                    )
                },
                onDeleteAlert = onDeleteAlert
            )
        }

        // 6. Especies seguidas personalizadas (si existen)
        if (state.customAssets.isNotEmpty()) {
            item(key = "custom_assets_section") {
                CustomAssetsStrip(
                    assets = state.customAssets,
                    onOpenAnalysis = onOpenAnalysis
                )
            }
        }

        // 7. Título del panel de cotizaciones
        item(key = "quotes_section_title") {
            SectionTitle(
                title = "Panel de ${state.selectedCategory.label}",
                subtitle = if (quotes.isEmpty()) {
                    "Sin especies para mostrar"
                } else {
                    "${quotes.size} especies disponibles"
                }
            )
        }

        // 8. Lista de cotizaciones
        if (quotes.isEmpty() && !state.isLoadingMarket) {
            item(key = "empty_quotes") {
                CachoCard {
                    Text(
                        text = if (state.marketSearch.isNotBlank()) {
                            "No encontramos especies que coincidan con \"${state.marketSearch.trim()}\"."
                        } else {
                            "Todavía no hay cotizaciones cargadas para ${state.selectedCategory.label}. Tocá Actualizar para consultar el panel."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(
                items = quotes,
                key = { "${it.ticker}_${it.currency}_${it.assetType}" }
            ) { quote ->
                MarketQuoteCard(
                    quote = quote,
                    onAnalyze = { onOpenAnalysis(quote.ticker) },
                    onBuy = {
                        onQuickBuy(
                            TradePrefill(
                                ticker = quote.ticker,
                                assetType = quote.assetType,
                                currency = quote.currency,
                                side = "COMPRA",
                                suggestedPrice = quote.price,
                                escalaVn = quote.escalaVn
                            )
                        )
                    },
                    onAlert = {
                        alertDraft = AlertDraft(
                            ticker = quote.ticker,
                            assetType = quote.assetType,
                            currency = quote.currency,
                            suggestedPrice = quote.price
                        )
                    }
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Diálogo para agregar especie seguida
    if (showAddAssetDialog) {
        AddCustomAssetDialog(
            initialType = state.selectedCategory.assetType,
            onDismiss = { showAddAssetDialog = false },
            onConfirm = { ticker, nombre, tipo, moneda ->
                onAddCustomAsset(ticker, nombre, tipo, moneda)
                showAddAssetDialog = false
            }
        )
    }

    // Diálogo para crear alerta de precio
    alertDraft?.let { draft ->
        CreatePriceAlertDialog(
            draft = draft,
            onDismiss = { alertDraft = null },
            onConfirm = { ticker, assetType, currency, targetPrice, condicion, nota ->
                onCreateAlert(ticker, assetType, currency, targetPrice, condicion, nota)
                alertDraft = null
            }
        )
    }
}

@Composable
private fun LiveMarketHeaderCard(
    mepQuote: MepQuote,
    caucionCurve: CaucionCurve,
    isBymaOpen: Boolean
) {
    val tna1Dia = caucionCurve.effectiveTna1Dia()
    val caucionCaption = caucionCurve.statusCaption()
    val hasLiveCaucion = tna1Dia > 0.0

    val mepRefText = if (mepQuote.precio > 0.0) {
        Formatters.ars(mepQuote.precio, forceDecimals = true)
    } else {
        "Sin dato"
    }
    val hasCompraVenta = mepQuote.compra > 0.0 || mepQuote.venta > 0.0
    val mepSpreadText = if (hasCompraVenta) {
        val compraStr = if (mepQuote.compra > 0.0) Formatters.ars(mepQuote.compra, forceDecimals = true) else "Sin dato"
        val ventaStr = if (mepQuote.venta > 0.0) Formatters.ars(mepQuote.venta, forceDecimals = true) else "Sin dato"
        "Compra: $compraStr · Venta: $ventaStr"
    } else {
        "Sin dato"
    }

    CachoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mercado en vivo",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                text = if (isBymaOpen) "Mercado abierto" else "Mercado cerrado",
                color = if (isBymaOpen) EmeraldGain else TextSecondary
            )
        }

        // Sub-tarjeta Dólar MEP (apilada para legibilidad con fuente 1.5x)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dólar MEP",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Text(
                        text = mepRefText,
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                        color = if (mepQuote.precio > 0.0) CyanAccent else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = mepSpreadText,
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                    color = TextSecondary
                )
            }
        }

        // Sub-tarjeta Caución 1 día estrictamente en vivo
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CardElevated,
            border = BorderStroke(
                1.dp,
                if (hasLiveCaucion) EmeraldGain.copy(alpha = 0.45f) else BorderSubtle
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Caución 1 día (TNA)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Formatters.pct(tna1Dia, signed = false),
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                        color = if (hasLiveCaucion) EmeraldGain else AmberAlert,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = caucionCaption,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasLiveCaucion) EmeraldGain else AmberAlert
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketQuoteCard(
    quote: MarketQuote,
    onAnalyze: () -> Unit,
    onBuy: () -> Unit,
    onAlert: () -> Unit
) {
    val isPositive = quote.changePct >= 0.0
    val changeColor = if (isPositive) EmeraldGain else CrimsonLoss

    CachoCard {
        // Fila 1: Identificación + Precio y variación diaria
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = quote.ticker,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = quote.currency,
                        color = if (quote.currency.equals("USD", ignoreCase = true) ||
                            quote.currency.equals("CCL", ignoreCase = true)
                        ) CyanAccent else TextSecondary
                    )
                }
                if (quote.escalaVn == 100) {
                    Text(
                        text = "c/100 VN",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberAlert,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (quote.price > 0.0) Formatters.money(quote.price, quote.currency) else "Sin dato",
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.pct(quote.changePct, signed = true),
                    style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                    color = changeColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

        // Fila 2: Acciones táctiles amplias (se adaptan limpiamente a fuente 1.5x)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onAnalyze,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent)
            ) {
                Text(
                    text = "Analizar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onBuy,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGain,
                    contentColor = Color(0xFF041C14)
                )
            ) {
                Text(
                    text = "Comprar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onAlert,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberAlert)
            ) {
                Text(
                    text = "Alerta",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RadarOpportunitiesSection(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    opportunities: List<RadarOpportunity>,
    fixedIncomeOpportunities: List<FixedIncomeOpportunity>,
    macroCaption: String,
    isLoading: Boolean,
    onRefreshRadar: () -> Unit,
    onOpenAnalysis: (String) -> Unit,
    onQuickBuy: (TradePrefill) -> Unit
) {
    val arLocale = remember { Locale("es", "AR") }

    CachoCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggleExpanded() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TrendingUp,
                    contentDescription = null,
                    tint = AmberAlert
                )
                Column {
                    Text(
                        text = "Radar de Oportunidades",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (opportunities.isEmpty() && fixedIncomeOpportunities.isEmpty()) {
                            "Bonos/tasas en vivo + CEDEARs en zona"
                        } else {
                            "${fixedIncomeOpportunities.size} renta fija · ${opportunities.size} acciones/CEDEARs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Contraer radar" else "Desplegar radar",
                tint = TextSecondary
            )
        }

        if (expanded) {
            ActionPillButton(
                text = if (isLoading) "Buscando oportunidades..." else "Buscar oportunidades",
                onClick = onRefreshRadar,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
                containerColor = AmberAlert,
                contentColor = Color(0xFF1F1300)
            )

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AmberAlert,
                    trackColor = CardElevated
                )
            } else if (opportunities.isEmpty() && fixedIncomeOpportunities.isEmpty()) {
                Text(
                    text = "Tocá \"Buscar oportunidades\" para detectar bonos/letras con tasa real positiva y CEDEARs cerca de soporte.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (fixedIncomeOpportunities.isNotEmpty()) {
                        Text(
                            text = "Renta Fija y Tasas (Bonos, Letras y ONs)",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldGain,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = macroCaption,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        fixedIncomeOpportunities.forEach { fi ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = CardElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (fi.isOpportunity) EmeraldGain.copy(alpha = 0.6f) else BorderSubtle
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${fi.ticker} · ${fi.assetType} (${fi.currency})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(
                                            text = fi.veredictoCorto,
                                            color = if (fi.isOpportunity) EmeraldGain else AmberAlert
                                        )
                                    }
                                    Text(
                                        text = "${fi.tipoAjusteLabel} · TIR: ${fi.tirLabel}",
                                        style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Precio c/100 VN: ${Formatters.money(fi.price100Vn, fi.currency)} · Venc.: ${fi.vencimientoLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (fi.cobro100k > 0.0 && fi.currency == "ARS") {
                                        Text(
                                            text = "Con $ 100.000 cobrás aprox. ${Formatters.ars(fi.cobro100k)}",
                                            style = TabularNumberStyle.copy(color = EmeraldGain, fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onOpenAnalysis(fi.ticker) },
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
                                        ) {
                                            Text("Analizar", color = CyanAccent, fontWeight = FontWeight.SemiBold)
                                        }
                                        Button(
                                            onClick = {
                                                onQuickBuy(
                                                    TradePrefill(
                                                        ticker = fi.ticker,
                                                        assetType = fi.assetType,
                                                        currency = fi.currency,
                                                        side = "COMPRA",
                                                        suggestedPrice = fi.price100Vn,
                                                        escalaVn = 100
                                                    )
                                                )
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldGain,
                                                contentColor = Color(0xFF041C14)
                                            )
                                        ) {
                                            Text("Comprar", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (opportunities.isNotEmpty()) {
                        Text(
                            text = "Acciones y CEDEARs (30 días)",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberAlert,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    opportunities.forEach { opp ->
                        val changeColor = if (opp.changePct >= 0.0) EmeraldGain else CrimsonLoss
                        val periodDisplay = opp.periodLabel.ifBlank { "30 días" }
                        val rsiText = String.format(arLocale, "%.1f", opp.rsi14)

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (opp.isInZone) AmberAlert.copy(alpha = 0.6f) else BorderSubtle
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Fila 1: Ticker, badge EN ZONA, precio y variación 30 días
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    FlowRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = opp.ticker,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (opp.isInZone) {
                                            StatusPill(text = "EN ZONA", color = AmberAlert)
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.money(opp.price, opp.currency),
                                            style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$periodDisplay: ${Formatters.pct(opp.changePct, signed = true)}",
                                            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                                            color = changeColor
                                        )
                                    }
                                }

                                // Fila 2: RSI(14), distancia a soporte y botón Analizar
                                Text(
                                    text = "RSI(14): $rsiText · Distancia a soporte: ${Formatters.pct(opp.distanceToSupportPct, signed = true)}",
                                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                                    color = TextSecondary
                                )

                                OutlinedButton(
                                    onClick = { onOpenAnalysis(opp.ticker) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CyanAccent),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent)
                                ) {
                                    Text(
                                        text = "Analizar ${opp.ticker}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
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
private fun PriceAlertsSection(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    alerts: List<PriceAlertEntity>,
    onOpenNewAlert: () -> Unit,
    onDeleteAlert: (Long) -> Unit
) {
    CachoCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggleExpanded() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = CyanAccent
                )
                Column {
                    Text(
                        text = "Alertas de Precio",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (alerts.isEmpty()) {
                            "Sin alertas configuradas"
                        } else {
                            "${alerts.size} alertas activas"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Contraer alertas" else "Desplegar alertas",
                tint = TextSecondary
            )
        }

        if (expanded) {
            ActionPillButton(
                text = "Nueva alerta",
                onClick = onOpenNewAlert,
                modifier = Modifier.fillMaxWidth(),
                containerColor = CyanAccent,
                contentColor = Color(0xFF061018)
            )

            if (alerts.isEmpty()) {
                Text(
                    text = "Todavía no tenés alertas activas. Podés crear una acá o desde el botón Alerta en cada especie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alerts.forEach { alert ->
                        val condSymbol = if (
                            alert.condicion.equals("MAYOR_IGUAL", ignoreCase = true) ||
                            alert.condicion == ">="
                        ) ">=" else "<="

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CardElevated,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${alert.ticker} $condSymbol ${Formatters.money(alert.precioObjetivo, alert.moneda)}",
                                        style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${alert.tipo} · ${alert.moneda}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (alert.nota.isNotBlank()) {
                                        Text(
                                            text = alert.nota,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AmberAlert
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onDeleteAlert(alert.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Eliminar alerta de ${alert.ticker}",
                                        tint = CrimsonLoss
                                    )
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
private fun CustomAssetsStrip(
    assets: List<CustomAssetEntity>,
    onOpenAnalysis: (String) -> Unit
) {
    CachoCard {
        SectionTitle(
            title = "Tus especies seguidas",
            subtitle = "Tocá una especie para abrir su análisis"
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(assets, key = { it.ticker }) { asset ->
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onOpenAnalysis(asset.ticker) },
                    shape = RoundedCornerShape(12.dp),
                    color = CardElevated,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = asset.ticker,
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${asset.tipo} · ${asset.moneda}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatePriceAlertDialog(
    draft: AlertDraft,
    onDismiss: () -> Unit,
    onConfirm: (ticker: String, assetType: String, currency: String, targetPrice: Double, condicion: String, nota: String) -> Unit
) {
    val arLocale = remember { Locale("es", "AR") }
    var ticker by remember(draft) { mutableStateOf(draft.ticker) }
    var currency by remember(draft) { mutableStateOf(draft.currency.ifBlank { "ARS" }) }
    var condicion by remember { mutableStateOf("MENOR_IGUAL") }
    var targetPriceText by remember(draft) {
        mutableStateOf(
            if (draft.suggestedPrice > 0.0) {
                String.format(arLocale, "%.2f", draft.suggestedPrice)
            } else {
                ""
            }
        )
    }
    var nota by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nueva alerta de precio",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = ticker,
                    onValueChange = {
                        ticker = it.uppercase()
                        errorMessage = null
                    },
                    label = { Text("Especie (ej. AAPL, AL30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Condición",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = condicion == "MENOR_IGUAL",
                            onClick = { condicion = "MENOR_IGUAL" },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text("Menor o igual (<=)") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldGain.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldGain
                            )
                        )
                        FilterChip(
                            selected = condicion == "MAYOR_IGUAL",
                            onClick = { condicion = "MAYOR_IGUAL" },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text("Mayor o igual (>=)") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = AmberAlert.copy(alpha = 0.2f),
                                selectedLabelColor = AmberAlert
                            )
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Moneda",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ARS", "USD").forEach { curr ->
                            FilterChip(
                                selected = currency.equals(curr, ignoreCase = true),
                                onClick = { currency = curr },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(curr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CardElevated,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanAccent
                                )
                            )
                        }
                    }
                }

                ArDecimalField(
                    value = targetPriceText,
                    onValueChange = {
                        targetPriceText = it
                        errorMessage = null
                    },
                    label = "Precio objetivo ($currency)",
                    supportingHint = "Podés usar coma o punto decimal"
                )

                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    label = { Text("Nota opcional (ej. Zona de compra)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonLoss
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancelar", color = TextSecondary)
                    }
                    ActionPillButton(
                        text = "Guardar alerta",
                        containerColor = EmeraldGain,
                        contentColor = Color(0xFF041C14),
                        onClick = {
                            val cleanTicker = ticker.trim().uppercase()
                            val parsed = ArNumberParser.parse(targetPriceText)
                            when {
                                cleanTicker.isBlank() -> errorMessage = "Ingresá el símbolo de la especie."
                                parsed == null || parsed <= 0.0 -> errorMessage = "Ingresá un precio objetivo mayor a cero."
                                else -> onConfirm(
                                    cleanTicker,
                                    draft.assetType,
                                    currency,
                                    parsed,
                                    condicion,
                                    nota.trim()
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomAssetDialog(
    initialType: String,
    onDismiss: () -> Unit,
    onConfirm: (ticker: String, nombre: String, tipo: String, moneda: String) -> Unit
) {
    val assetTypes = listOf("CEDEAR", "ACCION", "BONO", "LETRA", "ON")
    var ticker by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(if (initialType in assetTypes) initialType else "CEDEAR") }
    var moneda by remember { mutableStateOf("ARS") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Agregar especie seguida",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = ticker,
                    onValueChange = {
                        ticker = it.uppercase()
                        errorMessage = null
                    },
                    label = { Text("Símbolo (ej. NVDA, GGAL, AL30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tipo de instrumento",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        assetTypes.forEach { option ->
                            FilterChip(
                                selected = tipo == option,
                                onClick = { tipo = option },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(option) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CardElevated,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = EmeraldGain.copy(alpha = 0.2f),
                                    selectedLabelColor = EmeraldGain
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Moneda de referencia",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ARS", "USD").forEach { curr ->
                            FilterChip(
                                selected = moneda == curr,
                                onClick = { moneda = curr },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(curr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CardElevated,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanAccent
                                )
                            )
                        }
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonLoss
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancelar", color = TextSecondary)
                    }
                    ActionPillButton(
                        text = "Agregar especie",
                        containerColor = EmeraldGain,
                        contentColor = Color(0xFF041C14),
                        onClick = {
                            val clean = ticker.trim().uppercase()
                            if (clean.isBlank()) {
                                errorMessage = "Ingresá el símbolo de la especie."
                            } else {
                                onConfirm(clean, nombre.trim().ifBlank { clean }, tipo, moneda)
                            }
                        }
                    )
                }
            }
        }
    }
}
