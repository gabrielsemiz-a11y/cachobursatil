package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.cachobursatil.android.data.local.CaucionEntity
import com.cachobursatil.android.data.local.OperationEntity
import com.cachobursatil.android.data.local.PortfolioEntity
import com.cachobursatil.android.data.local.PositionEntity
import com.cachobursatil.android.data.remote.MarketQuote
import com.cachobursatil.android.domain.engine.ArNumberParser
import com.cachobursatil.android.domain.engine.CaucionCalculator
import com.cachobursatil.android.domain.engine.FixedIncomeEvaluator
import com.cachobursatil.android.domain.engine.FixedIncomeSignal
import com.cachobursatil.android.domain.engine.Formatters
import com.cachobursatil.android.domain.engine.FullAnalysisResult
import com.cachobursatil.android.domain.engine.HorizonIdeaItem
import com.cachobursatil.android.domain.engine.PortfolioHorizonPolicy
import com.cachobursatil.android.domain.engine.PositionValuation
import com.cachobursatil.android.ui.components.ActionPillButton
import com.cachobursatil.android.ui.components.ArDecimalField
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.CaucionOpportunityBadge
import com.cachobursatil.android.ui.components.FixedIncomeAssessmentCard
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
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class TradeDraft(
    val ticker: String = "",
    val tipo: String = "CEDEAR",
    val lado: String = "COMPRA",
    val moneda: String = "ARS",
    val cantidadText: String = "",
    val precioText: String = "",
    val escalaVn: Int = 1,
    val tirText: String = "",
    val paridadText: String = "",
    val fechaVencimiento: String = "",
    val tipoAjuste: String = "",
    val esquemaPago: String = "BULLET",
    val legislacion: String = "LEY_ARG",
    val cuponText: String = ""
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CarterasScreen(
    state: MainUiState,
    onSelectHorizon: (String) -> Unit,
    onSelectPortfolio: (Long) -> Unit,
    onCreatePortfolio: (nombre: String, objetivo: String, initialArs: Double, initialUsd: Double) -> Unit,
    onDeletePortfolio: (Long) -> Unit,
    onAdjustBalance: (moneda: String, amount: Double, mode: String) -> Unit,
    onExecuteTrade: (
        ticker: String, tipo: String, lado: String, moneda: String,
        cantidad: Double, precioUnitario: Double, escalaVn: Int,
        tir: Double, paridad: Double, fechaVencimiento: String,
        tipoAjuste: String, esquemaPago: String, legislacion: String, cuponAnual: Double
    ) -> Unit,
    onClearTradePrefill: () -> Unit,
    onLookupTradeQuote: (ticker: String, currency: String, assetType: String) -> Unit,
    onCreateCaucion: (capital: Double, requestedDays: Int) -> Unit,
    onLiquidateCaucion: (Long) -> Unit,
    onQuickDecision: (String) -> Unit,
    onOpenAnalysis: (String) -> Unit,
    onExportCsv: () -> Unit
) {
    val activePortfolio = state.activePortfolio
    val activeHorizonCode = activePortfolio?.objetivo ?: "LARGO_PLAZO"
    val horizonPolicy = remember(activeHorizonCode) { PortfolioHorizonPolicy.forCode(activeHorizonCode) }

    var showCreatePortfolioDialog by remember { mutableStateOf(false) }
    var showAdjustBalanceDialog by remember { mutableStateOf(false) }
    var portfolioPendingDelete by remember { mutableStateOf<PortfolioEntity?>(null) }
    var tradeDraft by remember { mutableStateOf<TradeDraft?>(null) }

    // Quick decision & Caucion inputs
    var quickTickerInput by remember { mutableStateOf("") }
    var caucionCapitalText by remember { mutableStateOf("") }
    var caucionDays by remember { mutableIntStateOf(1) }

    // Collapsible sections
    var showHorizonIdeas by remember { mutableStateOf(false) }
    var showOperationsHistory by remember { mutableStateOf(false) }

    // Open trade dialog automatically when tradePrefill arrives from another tab
    LaunchedEffect(state.tradePrefill) {
        val prefill = state.tradePrefill ?: return@LaunchedEffect
        val existing = state.positions.firstOrNull {
            it.ticker.equals(prefill.ticker, ignoreCase = true) &&
                it.moneda.equals(prefill.currency, ignoreCase = true)
        }
        tradeDraft = TradeDraft(
            ticker = prefill.ticker.uppercase(),
            tipo = prefill.assetType.uppercase(),
            lado = prefill.side.uppercase(),
            moneda = prefill.currency.uppercase(),
            cantidadText = if (prefill.suggestedQty > 0.0) formatEditableNumber(prefill.suggestedQty) else "",
            precioText = if (prefill.suggestedPrice > 0.0) formatEditableNumber(prefill.suggestedPrice) else "",
            escalaVn = prefill.escalaVn,
            tirText = existing?.tir?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
            paridadText = existing?.paridad?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
            fechaVencimiento = existing?.fechaVencimiento.orEmpty(),
            tipoAjuste = existing?.tipoAjuste.orEmpty(),
            esquemaPago = existing?.esquemaPago?.ifBlank { "BULLET" } ?: "BULLET",
            legislacion = existing?.legislacion?.ifBlank { "LEY_ARG" } ?: "LEY_ARG",
            cuponText = existing?.cuponAnual?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: ""
        )
    }

    val activeCauciones = remember(state.cauciones) {
        state.cauciones.filter { it.estado.equals("ACTIVA", ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark)
            .imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Selector de Horizonte + Cartera Activa + Nueva + Planilla
        item(key = "header_horizon_portfolio") {
            HorizonAndPortfolioHeaderCard(
                activeHorizonCode = activeHorizonCode,
                portfolios = state.portfolios,
                activePortfolio = activePortfolio,
                onSelectHorizon = onSelectHorizon,
                onSelectPortfolio = onSelectPortfolio,
                onClickNewPortfolio = { showCreatePortfolioDialog = true },
                onClickDeletePortfolio = { portfolioPendingDelete = it },
                onExportCsv = onExportCsv
            )
        }

        // 2. Tarjeta de Patrimonio y Liquidez
        item(key = "valuation_hero") {
            PatrimonioYLiquidezCard(
                state = state,
                onAdjustBalanceClick = { showAdjustBalanceDialog = true }
            )
        }

        // 3. Bloque Integrado: Decidir y Operar en esta misma pantalla
        item(key = "decide_and_trade") {
            DecidirYOperarCard(
                tickerInput = quickTickerInput,
                onTickerChange = { quickTickerInput = it.uppercase() },
                isLoading = state.quickDecisionLoading,
                result = state.quickDecisionResult,
                onEvaluate = { onQuickDecision(quickTickerInput) },
                onOpenFullAnalysis = onOpenAnalysis,
                onOpenTradeModal = { tickerOpt, typeOpt, currencyOpt ->
                    val clean = tickerOpt.trim().uppercase()
                    val existing = state.positions.firstOrNull { it.ticker.equals(clean, true) }
                    val quote = state.allKnownQuotes.firstOrNull { it.ticker.equals(clean, true) }
                    val resolvedType = typeOpt ?: existing?.tipo ?: quote?.assetType ?: "CEDEAR"
                    val resolvedCurrency = currencyOpt ?: existing?.moneda ?: quote?.currency ?: "ARS"
                    val resolvedPrice = quote?.price?.takeIf { it > 0.0 } ?: existing?.ultimoPrecio ?: 0.0
                    val isFi = resolvedType in setOf("BONO", "LETRA", "ON")
                    tradeDraft = TradeDraft(
                        ticker = clean,
                        tipo = resolvedType,
                        lado = "COMPRA",
                        moneda = resolvedCurrency,
                        precioText = if (resolvedPrice > 0.0) formatEditableNumber(resolvedPrice) else "",
                        escalaVn = existing?.escalaVn ?: quote?.escalaVn ?: if (isFi) 100 else 1,
                        tirText = existing?.tir?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
                        paridadText = existing?.paridad?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
                        fechaVencimiento = existing?.fechaVencimiento.orEmpty(),
                        tipoAjuste = existing?.tipoAjuste.orEmpty(),
                        esquemaPago = existing?.esquemaPago?.ifBlank { "BULLET" } ?: "BULLET",
                        legislacion = existing?.legislacion?.ifBlank { "LEY_ARG" } ?: "LEY_ARG",
                        cuponText = existing?.cuponAnual?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: ""
                    )
                }
            )
        }

        // 4. Tenencias Actuales
        item(key = "positions_header") {
            SectionTitle(
                title = "Tenencias actuales (${state.valuation.positions.size})",
                subtitle = "Tocá Analizar para ver el detalle completo o Vender para cargar la orden"
            )
        }

        if (state.valuation.positions.isEmpty()) {
            item(key = "positions_empty") {
                CachoCard {
                    Text(
                        text = "Todavía no tenés activos cargados en esta cartera. Usá el bloque superior para evaluar y cargar tu primera operación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(
                items = state.valuation.positions,
                key = { "${it.position.ticker}_${it.position.moneda}" }
            ) { pv ->
                PositionCard(
                    pv = pv,
                    inflationMonthlyPct = state.settings.cerMonthlyPct,
                    horizonCode = activeHorizonCode,
                    onAnalyze = { onOpenAnalysis(pv.position.ticker) },
                    onSell = {
                        val p = pv.position
                        val suggestedPrice = p.ultimoPrecio.takeIf { it > 0.0 } ?: p.precioPromedio
                        tradeDraft = TradeDraft(
                            ticker = p.ticker,
                            tipo = p.tipo,
                            lado = "VENTA",
                            moneda = p.moneda,
                            cantidadText = formatEditableNumber(p.cantidad),
                            precioText = if (suggestedPrice > 0.0) formatEditableNumber(suggestedPrice) else "",
                            escalaVn = p.escalaVn,
                            tirText = p.tir.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
                            paridadText = p.paridad.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
                            fechaVencimiento = p.fechaVencimiento,
                            tipoAjuste = p.tipoAjuste,
                            esquemaPago = p.esquemaPago.ifBlank { "BULLET" },
                            legislacion = p.legislacion.ifBlank { "LEY_ARG" },
                            cuponText = p.cuponAnual.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: ""
                        )
                    }
                )
            }
        }

        // 5. Cauciones Bursátiles en Vivo (BYMA)
        item(key = "cauciones_live") {
            CaucionesEnVivoCard(
                state = state,
                capitalText = caucionCapitalText,
                onCapitalChange = { caucionCapitalText = it },
                selectedDays = caucionDays,
                onSelectDays = { caucionDays = it },
                activeCauciones = activeCauciones,
                onCreateCaucion = { cap, days ->
                    onCreateCaucion(cap, days)
                    caucionCapitalText = ""
                },
                onLiquidateCaucion = onLiquidateCaucion
            )
        }

        // 6. Ideas según horizonte (desplegable)
        item(key = "horizon_ideas_section") {
            CollapsibleSectionCard(
                title = "Ideas según horizonte · ${horizonPolicy.label}",
                subtitle = horizonPolicy.subtitle,
                expanded = showHorizonIdeas,
                onToggle = { showHorizonIdeas = !showHorizonIdeas }
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "Renta Variable ${horizonPolicy.rvTargetRange.first}–${horizonPolicy.rvTargetRange.last}%",
                        color = CyanAccent
                    )
                    StatusPill(
                        text = "Renta Fija ${horizonPolicy.rfTargetRange.first}–${horizonPolicy.rfTargetRange.last}%",
                        color = EmeraldGain
                    )
                    StatusPill(
                        text = "Efectivo máx. ${horizonPolicy.cashMaxPct.toInt()}%",
                        color = AmberAlert
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                horizonPolicy.ideas.forEach { idea ->
                    HorizonIdeaRow(
                        idea = idea,
                        onEvaluate = {
                            quickTickerInput = idea.ticker
                            onQuickDecision(idea.ticker)
                        },
                        onBuy = {
                            if (idea.isCaucion) {
                                val available = state.valuation.cashArs
                                if (available > 0.0) {
                                    caucionCapitalText = formatEditableNumber(available * (idea.targetWeightPct / 100.0))
                                }
                            } else {
                                val quote = state.allKnownQuotes.firstOrNull { it.ticker.equals(idea.ticker, true) }
                                val isFi = idea.assetType in setOf("BONO", "LETRA", "ON")
                                tradeDraft = TradeDraft(
                                    ticker = idea.ticker,
                                    tipo = idea.assetType,
                                    lado = "COMPRA",
                                    moneda = idea.currency,
                                    precioText = quote?.price?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: "",
                                    escalaVn = quote?.escalaVn ?: if (isFi) 100 else 1
                                )
                            }
                        }
                    )
                }
            }
        }

        // 7. Últimas operaciones (desplegable)
        item(key = "operations_history_section") {
            CollapsibleSectionCard(
                title = "Últimas operaciones (${state.operations.size})",
                subtitle = "Historial de compras, ventas, cauciones y ajustes",
                expanded = showOperationsHistory,
                onToggle = { showOperationsHistory = !showOperationsHistory }
            ) {
                if (state.operations.isEmpty()) {
                    Text(
                        text = "Todavía no hay movimientos registrados en esta cartera.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    state.operations.take(20).forEachIndexed { idx, op ->
                        OperationHistoryRow(op = op)
                        if (idx < state.operations.take(20).lastIndex) {
                            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // ─── DIALOGS ───

    if (showCreatePortfolioDialog) {
        CreatePortfolioDialog(
            initialHorizon = activeHorizonCode,
            onDismiss = { showCreatePortfolioDialog = false },
            onConfirm = { nombre, objetivo, ars, usd ->
                onCreatePortfolio(nombre, objetivo, ars, usd)
                showCreatePortfolioDialog = false
            }
        )
    }

    if (showAdjustBalanceDialog) {
        AdjustBalanceDialog(
            cashArs = state.valuation.cashArs,
            cashUsd = state.valuation.cashUsd,
            onDismiss = { showAdjustBalanceDialog = false },
            onConfirm = { moneda, amount, mode ->
                onAdjustBalance(moneda, amount, mode)
                showAdjustBalanceDialog = false
            }
        )
    }

    portfolioPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { portfolioPendingDelete = null },
            containerColor = CardDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Eliminar cartera", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Querés eliminar \"${target.nombre}\"? Se borrarán sus saldos, tenencias y movimientos.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePortfolio(target.id)
                        portfolioPendingDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss, contentColor = Color.White)
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { portfolioPendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    tradeDraft?.let { draft ->
        TradeOperationDialog(
            initialDraft = draft,
            portfolioName = state.activePortfolio?.nombre ?: "Cartera activa",
            brokerFeePct = state.settings.brokerFeePct,
            cashArs = state.valuation.cashArs,
            cashUsd = state.valuation.cashUsd,
            liveQuote = state.tradeQuoteLookup,
            isLookingUpQuote = state.isLookingUpTradeQuote,
            onLookupQuote = onLookupTradeQuote,
            onDismiss = {
                tradeDraft = null
                onClearTradePrefill()
            },
            onConfirm = { finalDraft ->
                val qty = ArNumberParser.parse(finalDraft.cantidadText) ?: 0.0
                val price = ArNumberParser.parse(finalDraft.precioText) ?: 0.0
                val tir = ArNumberParser.parse(finalDraft.tirText) ?: 0.0
                val paridad = ArNumberParser.parse(finalDraft.paridadText) ?: 0.0
                val cupon = ArNumberParser.parse(finalDraft.cuponText) ?: 0.0
                val isFi = finalDraft.tipo in setOf("BONO", "LETRA", "ON")
                onExecuteTrade(
                    finalDraft.ticker.trim().uppercase(),
                    finalDraft.tipo,
                    finalDraft.lado,
                    finalDraft.moneda,
                    qty,
                    price,
                    if (isFi) finalDraft.escalaVn else 1,
                    if (isFi) tir else 0.0,
                    if (isFi) paridad else 0.0,
                    if (isFi) finalDraft.fechaVencimiento.trim() else "",
                    if (isFi) finalDraft.tipoAjuste else "",
                    if (isFi) finalDraft.esquemaPago else "",
                    if (isFi) finalDraft.legislacion else "",
                    if (isFi) cupon else 0.0
                )
                tradeDraft = null
                onClearTradePrefill()
            }
        )
    }
}

// ─── SECTION 1: HORIZON & PORTFOLIO HEADER ───

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun HorizonAndPortfolioHeaderCard(
    activeHorizonCode: String,
    portfolios: List<PortfolioEntity>,
    activePortfolio: PortfolioEntity?,
    onSelectHorizon: (String) -> Unit,
    onSelectPortfolio: (Long) -> Unit,
    onClickNewPortfolio: () -> Unit,
    onClickDeletePortfolio: (PortfolioEntity) -> Unit,
    onExportCsv: () -> Unit
) {
    var portfolioMenuExpanded by remember { mutableStateOf(false) }

    CachoCard {
        Text(
            text = "Horizonte de inversión",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val horizons = listOf(
                "CORTO_PLAZO" to "Corto plazo",
                "MEDIANO_PLAZO" to "Mediano plazo",
                "LARGO_PLAZO" to "Largo plazo"
            )
            horizons.forEach { (code, label) ->
                val selected = activeHorizonCode.equals(code, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectHorizon(code) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = {
                        Text(
                            text = label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardElevated,
                        labelColor = TextPrimary,
                        selectedContainerColor = EmeraldGain.copy(alpha = 0.22f),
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

        HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

        // Active portfolio selector
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { portfolioMenuExpanded = true },
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cartera activa",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = activePortfolio?.let {
                                "${it.nombre} · ${PortfolioHorizonPolicy.forCode(it.objetivo).label}"
                            } ?: "Sin cartera",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (portfolioMenuExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Elegir cartera",
                        tint = CyanAccent
                    )
                }
            }

            DropdownMenu(
                expanded = portfolioMenuExpanded,
                onDismissRequest = { portfolioMenuExpanded = false },
                modifier = Modifier.background(CardElevated)
            ) {
                portfolios.forEach { p ->
                    val isCurrent = p.id == activePortfolio?.id
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.nombre,
                                        color = if (isCurrent) EmeraldGain else TextPrimary,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = PortfolioHorizonPolicy.forCode(p.objetivo).label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (portfolios.size > 1) {
                                    IconButton(
                                        onClick = {
                                            portfolioMenuExpanded = false
                                            onClickDeletePortfolio(p)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar cartera",
                                            tint = CrimsonLoss
                                        )
                                    }
                                }
                            }
                        },
                        onClick = {
                            portfolioMenuExpanded = false
                            onSelectPortfolio(p.id)
                        }
                    )
                }
            }
        }

        // Actions row: + Nueva & Planilla
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onClickNewPortfolio,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+ Nueva",
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Planilla",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─── SECTION 2: PATRIMONIO Y LIQUIDEZ ───

@Composable
private fun PatrimonioYLiquidezCard(
    state: MainUiState,
    onAdjustBalanceClick: () -> Unit
) {
    val v = state.valuation
    val pnlColor = when {
        v.totalPnlArs > 0.01 -> EmeraldGain
        v.totalPnlArs < -0.01 -> CrimsonLoss
        else -> TextSecondary
    }

    CachoCard(borderColor = CyanAccent.copy(alpha = 0.35f)) {
        Text(
            text = "Patrimonio total",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )

        if (v.totalArs != null) {
            Text(
                text = Formatters.ars(v.totalArs),
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            v.totalUsdEquivalent?.let { usdEq ->
                Text(
                    text = "Equivalente: ${Formatters.usd(usdEq)} · MEP ${Formatters.ars(v.mepLive)}",
                    style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.SemiBold)
                )
            }
        } else {
            // Sin MEP en vivo y con activos en USD: mostrar separado sin inventar MEP
            Text(
                text = Formatters.ars(v.totalArsOnly),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "+ ${Formatters.usd(v.totalUsdOnly)}",
                style = MaterialTheme.typography.headlineMedium,
                color = CyanAccent
            )
            StatusPill(
                text = "Sin MEP en vivo · Totales separados",
                color = AmberAlert
            )
        }

        // Resultado total en ARS y %
        val pnlPrefix = if (v.totalPnlArs > 0.0) "+" else ""
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CardElevated
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Resultado tenencias",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "$pnlPrefix${Formatters.ars(v.totalPnlArs)} (${Formatters.pct(v.totalPnlPct, signed = true)})",
                    style = TabularNumberStyle.copy(color = pnlColor, fontWeight = FontWeight.Bold)
                )
            }
        }

        // Liquidez disponible ARS y USD (2 columnas seguras)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Efectivo ARS", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text(
                        text = Formatters.ars(v.cashArs),
                        style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Efectivo USD", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text(
                        text = Formatters.usd(v.cashUsd),
                        style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        if (v.caucionesArs > 0.0 || v.caucionesUsd > 0.0) {
            val cauText = buildList {
                if (v.caucionesArs > 0.0) add(Formatters.ars(v.caucionesArs))
                if (v.caucionesUsd > 0.0) add(Formatters.usd(v.caucionesUsd))
            }.joinToString(" · ")
            Text(
                text = "En cauciones activas: $cauText",
                style = TabularNumberStyle.copy(color = EmeraldGain, fontWeight = FontWeight.Medium)
            )
        }

        ActionPillButton(
            text = "Ajustar saldo",
            onClick = onAdjustBalanceClick,
            containerColor = CardElevated,
            contentColor = TextPrimary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ─── SECTION 3: BLOQUE INTEGRADO DECIDIR Y OPERAR ───

@Composable
private fun DecidirYOperarCard(
    tickerInput: String,
    onTickerChange: (String) -> Unit,
    isLoading: Boolean,
    result: FullAnalysisResult?,
    onEvaluate: () -> Unit,
    onOpenFullAnalysis: (String) -> Unit,
    onOpenTradeModal: (ticker: String, tipo: String?, moneda: String?) -> Unit
) {
    CachoCard(borderColor = EmeraldGain.copy(alpha = 0.35f)) {
        SectionTitle(
            title = "Decidir y operar",
            subtitle = "Evaluá una especie antes de comprar o vender sin salir de tu cartera"
        )

        OutlinedTextField(
            value = tickerInput,
            onValueChange = { onTickerChange(it.filter { ch -> ch.isLetterOrDigit() || ch == '.' || ch == '-' }) },
            label = { Text("Especie (ej. SPY, NVDA, AL30)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false
            ),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanAccent,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        ActionPillButton(
            text = if (isLoading) "Evaluando especie..." else "Evaluar antes de operar",
            onClick = onEvaluate,
            enabled = tickerInput.isNotBlank() && !isLoading,
            containerColor = CyanAccent,
            contentColor = Color(0xFF061018),
            modifier = Modifier.fillMaxWidth()
        )

        if (isLoading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CyanAccent)
                Text(
                    text = "Consultando cotización, indicadores y veredicto...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        result?.let { res ->
            QuickDecisionResultBox(
                res = res,
                onOpenFullAnalysis = { onOpenFullAnalysis(res.ticker) },
                onOperateTicker = { onOpenTradeModal(res.ticker, res.assetType, res.currency) }
            )
        }

        ActionPillButton(
            text = "Registrar compra o venta",
            onClick = { onOpenTradeModal(tickerInput, null, null) },
            containerColor = EmeraldGain,
            contentColor = Color(0xFF041C14),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun QuickDecisionResultBox(
    res: FullAnalysisResult,
    onOpenFullAnalysis: () -> Unit,
    onOperateTicker: () -> Unit
) {
    val actionColor = when (res.verdict.accion.uppercase()) {
        "COMPRAR" -> EmeraldGain
        "VENDER" -> CrimsonLoss
        else -> AmberAlert
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, actionColor.copy(alpha = 0.45f))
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
                Text(
                    text = "${res.ticker} · ${res.assetType}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = "${res.verdict.accion} (${res.verdict.confianza}%)",
                    color = actionColor
                )
            }

            if (res.verdict.resumen.isNotBlank()) {
                Text(
                    text = res.verdict.resumen,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }

            if (res.verdict.riesgo.isNotBlank()) {
                Text(
                    text = "Riesgo principal: ${res.verdict.riesgo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberAlert
                )
            }

            res.fixedIncome?.let { fi ->
                FixedIncomeAssessmentCard(assessment = fi)
            }

            OutlinedButton(
                onClick = onOpenFullAnalysis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Ver análisis completo de ${res.ticker}",
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─── SECTION 4: POSITION CARD ───

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionCard(
    pv: PositionValuation,
    inflationMonthlyPct: Double,
    horizonCode: String,
    onAnalyze: () -> Unit,
    onSell: () -> Unit
) {
    val p = pv.position
    val fiAssessment = remember(p, inflationMonthlyPct, horizonCode) {
        if (pv.isFixedIncome) {
            FixedIncomeEvaluator.evaluate(
                ticker = p.ticker,
                assetType = p.tipo,
                currency = p.moneda,
                tirPct = p.tir,
                paridadPct = p.paridad,
                fechaVencimientoIso = p.fechaVencimiento,
                tipoAjusteExplicit = p.tipoAjuste,
                esquemaPago = p.esquemaPago,
                legislacion = p.legislacion,
                cuponAnual = p.cuponAnual,
                inflationMonthlyPct = inflationMonthlyPct,
                horizon = horizonCode
            )
        } else null
    }

    val pnlColor = when {
        pv.pnlNative > 0.01 -> EmeraldGain
        pv.pnlNative < -0.01 -> CrimsonLoss
        else -> TextSecondary
    }

    CachoCard {
        // Fila 1: Ticker + tipo/moneda a la izquierda; valor actual a la derecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = p.ticker,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(text = p.tipo, color = CyanAccent)
                    StatusPill(text = p.moneda, color = TextSecondary)
                    if (pv.isFixedIncome && p.escalaVn == 100) {
                        StatusPill(text = "c/100 VN", color = AmberAlert)
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.money(pv.marketValueNative, p.moneda),
                    style = TabularNumberStyle.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize
                    )
                )
                if (!pv.isFixedIncome && pv.pnlPct != null) {
                    val sign = if (pv.pnlNative > 0.0) "+" else ""
                    Text(
                        text = "$sign${Formatters.money(pv.pnlNative, p.moneda)} (${Formatters.pct(pv.pnlPct)})",
                        style = TabularNumberStyle.copy(color = pnlColor, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        // Fila 2: Cantidad y precios
        Text(
            text = "Cant.: ${Formatters.quantity(p.cantidad)} · Último: ${Formatters.money(p.ultimoPrecio, p.moneda)} · Prom.: ${Formatters.money(p.precioPromedio, p.moneda)}",
            style = TabularNumberStyle.copy(color = TextSecondary, fontSize = MaterialTheme.typography.bodySmall.fontSize)
        )

        // Bloque Renta Fija en vivo (Bonos, Letras, ONs)
        fiAssessment?.let { fi ->
            val fiColor = when (fi.signal) {
                FixedIncomeSignal.OPORTUNIDAD -> EmeraldGain
                FixedIncomeSignal.NEUTRO -> AmberAlert
                FixedIncomeSignal.ALERTA -> CrimsonLoss
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, fiColor.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = fi.tipoAjusteLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(text = fi.veredictoCorto, color = fiColor)
                    }
                    Text(
                        text = "${fi.tirLabel} · Venc.: ${fi.vencimientoLabel}",
                        style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.SemiBold)
                    )
                    fi.paridadPct?.let { par ->
                        val parColor = if (par >= 104.0) CrimsonLoss else TextPrimary
                        Text(
                            text = "Paridad: ${Formatters.pct(par, signed = false)}",
                            style = TabularNumberStyle.copy(color = parColor, fontWeight = FontWeight.Medium)
                        )
                    }
                    if (fi.onDetailsLine.isNotBlank()) {
                        Text(
                            text = fi.onDetailsLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Botones de acción: Analizar y Vender
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onAnalyze,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Analizar",
                    color = CyanAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onSell,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonLoss.copy(alpha = 0.18f),
                    contentColor = CrimsonLoss
                ),
                border = BorderStroke(1.dp, CrimsonLoss.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Vender",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─── SECTION 5: CAUCIONES BURSÁTILES EN VIVO (BYMA) ───

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CaucionesEnVivoCard(
    state: MainUiState,
    capitalText: String,
    onCapitalChange: (String) -> Unit,
    selectedDays: Int,
    onSelectDays: (Int) -> Unit,
    activeCauciones: List<CaucionEntity>,
    onCreateCaucion: (capital: Double, requestedDays: Int) -> Unit,
    onLiquidateCaucion: (Long) -> Unit
) {
    val curve = state.caucionCurve
    val isFresh = curve.isFreshWithinLastHour()
    val statusCaption = curve.statusCaption()

    CachoCard(borderColor = if (isFresh) EmeraldGain.copy(alpha = 0.4f) else BorderSubtle) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cauciones en vivo (BYMA)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                text = if (isFresh) "En vivo" else "Sin dato",
                color = if (isFresh) EmeraldGain else AmberAlert
            )
        }

        Text(
            text = statusCaption,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        if (isFresh) {
            // Tasas reales 1d / 7d / 30d
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RateMiniBox(label = "1 día", tna = curve.tna1Dia, modifier = Modifier.weight(1f))
                RateMiniBox(label = "7 días", tna = curve.tna7Dias, modifier = Modifier.weight(1f))
                RateMiniBox(label = "30 días", tna = curve.tna30Dias, modifier = Modifier.weight(1f))
            }

            // Simulador de capital + plazo
            ArDecimalField(
                value = capitalText,
                onValueChange = onCapitalChange,
                label = "Capital a caucionar (ARS)",
                supportingHint = "Disponible: ${Formatters.ars(state.valuation.cashArs)}"
            )

            Text(
                text = "Plazo de colocación",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "1d", 7 to "7d", 14 to "14d", 30 to "30d").forEach { (days, label) ->
                    val selected = selectedDays == days
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDays(days) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CardElevated,
                            labelColor = TextPrimary,
                            selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                            selectedLabelColor = CyanAccent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderSubtle,
                            selectedBorderColor = CyanAccent
                        )
                    )
                }
            }

            val parsedCapital = ArNumberParser.parse(capitalText) ?: 0.0
            val effectiveTna = curve.effectiveTnaForDays(selectedDays)
            val estimate = remember(parsedCapital, effectiveTna, selectedDays, state.settings.cerMonthlyPct) {
                CaucionCalculator.estimate(
                    capital = parsedCapital,
                    tnaPct = effectiveTna,
                    requestedDays = selectedDays,
                    inflationMonthlyPct = state.settings.cerMonthlyPct
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TNA aplicada: ${Formatters.pct(estimate.tnaPct, signed = false)}",
                            style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.Bold)
                        )
                        CaucionOpportunityBadge(
                            level = estimate.opportunityLevel,
                            label = estimate.opportunityLabel
                        )
                    }
                    Text(
                        text = estimate.opportunityReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Interés neto estimado: ${Formatters.ars(estimate.interesNeto, forceDecimals = true)}",
                        style = TabularNumberStyle.copy(color = EmeraldGain, fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Monto neto al vencimiento (${estimate.fechaVencimientoDisplay} · ${estimate.plazoDias}d): ${Formatters.ars(estimate.montoFinal, forceDecimals = true)}",
                        style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
                    )
                }
            }

            ActionPillButton(
                text = "Colocar caución",
                onClick = { onCreateCaucion(parsedCapital, selectedDays) },
                enabled = parsedCapital > 0.0 && effectiveTna > 0.0,
                containerColor = EmeraldGain,
                contentColor = Color(0xFF041C14),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardElevated,
                border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "0,0% · Sin dato en vivo (última hora)",
                        style = TabularNumberStyle.copy(color = AmberAlert, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Solo permitimos colocar cauciones con operaciones reales de BYMA registradas en la última hora.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            ActionPillButton(
                text = "Colocar caución",
                onClick = {},
                enabled = false,
                containerColor = EmeraldGain,
                contentColor = Color(0xFF041C14),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Lista de cauciones activas
        if (activeCauciones.isNotEmpty()) {
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            Text(
                text = "Cauciones activas (${activeCauciones.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            activeCauciones.forEach { cau ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CardElevated,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.money(cau.capital, cau.moneda),
                                style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
                            )
                            StatusPill(
                                text = "${Formatters.pct(cau.tna, signed = false)} TNA · ${cau.plazoDias}d",
                                color = EmeraldGain
                            )
                        }
                        Text(
                            text = "Vence: ${formatIsoDateShort(cau.fechaVencimiento)} · Cobra neto: ${Formatters.money(cau.montoFinal, cau.moneda)}",
                            style = TabularNumberStyle.copy(color = TextSecondary, fontSize = MaterialTheme.typography.bodySmall.fontSize)
                        )
                        OutlinedButton(
                            onClick = { onLiquidateCaucion(cau.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "Liquidar",
                                color = AmberAlert,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RateMiniBox(label: String, tna: Double, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                text = if (tna > 0.0) Formatters.pct(tna, signed = false) else "—",
                style = TabularNumberStyle.copy(
                    color = if (tna > 0.0) EmeraldGain else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

// ─── SECTION 6 & 7: COLLAPSIBLE SECTIONS (IDEAS & OPERATIONS) ───

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    CachoCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggle() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Contraer" else "Desplegar",
                tint = CyanAccent
            )
        }
        if (expanded) {
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            content()
        }
    }
}

@Composable
private fun HorizonIdeaRow(
    idea: HorizonIdeaItem,
    onEvaluate: () -> Unit,
    onBuy: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, BorderSubtle)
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
                    text = "${idea.ticker} · ${idea.assetType} (${idea.currency})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(text = "Sugerido ${idea.targetWeightPct}%", color = CyanAccent)
            }
            Text(
                text = idea.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!idea.isCaucion) {
                    OutlinedButton(
                        onClick = onEvaluate,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
                    ) {
                        Text("Evaluar", color = CyanAccent, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onBuy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGain,
                        contentColor = Color(0xFF041C14)
                    )
                ) {
                    Text(
                        text = if (idea.isCaucion) "Simular caución" else "Comprar",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OperationHistoryRow(op: OperationEntity) {
    val (sideLabel, sideColor) = when (op.lado.uppercase()) {
        "COMPRA" -> "Compra" to EmeraldGain
        "VENTA" -> "Venta" to CrimsonLoss
        "CAUCION_ALTA" -> "Caución" to CyanAccent
        "CAUCION_LIQ" -> "Liquidación" to EmeraldGain
        else -> "Ajuste" to AmberAlert
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                StatusPill(text = sideLabel, color = sideColor)
                Text(
                    text = op.ticker,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = Formatters.money(op.totalNeto, op.moneda),
                style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
            )
        }
        Text(
            text = "${formatIsoTimestampShort(op.fecha)} · Cant.: ${Formatters.quantity(op.cantidad)} · Precio: ${Formatters.money(op.precioUnitario, op.moneda)}",
            style = TabularNumberStyle.copy(color = TextSecondary, fontSize = MaterialTheme.typography.bodySmall.fontSize)
        )
        if (op.nota.isNotBlank()) {
            Text(
                text = op.nota,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

// ─── DIALOGS ───

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CreatePortfolioDialog(
    initialHorizon: String,
    onDismiss: () -> Unit,
    onConfirm: (nombre: String, objetivo: String, initialArs: Double, initialUsd: Double) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var objetivo by remember { mutableStateOf(initialHorizon) }
    var arsText by remember { mutableStateOf("0") }
    var usdText by remember { mutableStateOf("0") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nueva cartera",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre de la cartera") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Text("Horizonte", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "CORTO_PLAZO" to "Corto plazo",
                        "MEDIANO_PLAZO" to "Mediano plazo",
                        "LARGO_PLAZO" to "Largo plazo"
                    ).forEach { (code, label) ->
                        val selected = objetivo == code
                        FilterChip(
                            selected = selected,
                            onClick = { objetivo = code },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = EmeraldGain.copy(alpha = 0.22f),
                                selectedLabelColor = EmeraldGain
                            )
                        )
                    }
                }

                ArDecimalField(
                    value = arsText,
                    onValueChange = { arsText = it },
                    label = "Efectivo inicial (ARS)"
                )

                ArDecimalField(
                    value = usdText,
                    onValueChange = { usdText = it },
                    label = "Efectivo inicial (USD)"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            val ars = ArNumberParser.parse(arsText) ?: 0.0
                            val usd = ArNumberParser.parse(usdText) ?: 0.0
                            onConfirm(nombre.trim().ifBlank { "Mi Cartera" }, objetivo, ars, usd)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGain,
                            contentColor = Color(0xFF041C14)
                        )
                    ) {
                        Text("Crear", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdjustBalanceDialog(
    cashArs: Double,
    cashUsd: Double,
    onDismiss: () -> Unit,
    onConfirm: (moneda: String, amount: Double, mode: String) -> Unit
) {
    var moneda by remember { mutableStateOf("ARS") }
    var mode by remember { mutableStateOf("APORTAR") }
    var amountText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ajustar saldo disponible",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Actual: ${if (moneda == "ARS") Formatters.ars(cashArs) else Formatters.usd(cashUsd)}",
                    style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.SemiBold)
                )

                Text("Moneda", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ARS", "USD").forEach { cur ->
                        val selected = moneda == cur
                        FilterChip(
                            selected = selected,
                            onClick = { moneda = cur },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(cur, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccent
                            )
                        )
                    }
                }

                Text("Tipo de movimiento", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FIJAR" to "Fijar", "APORTAR" to "Aportar", "RETIRAR" to "Retirar").forEach { (code, label) ->
                        val selected = mode == code
                        FilterChip(
                            selected = selected,
                            onClick = { mode = code },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(label, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = EmeraldGain.copy(alpha = 0.22f),
                                selectedLabelColor = EmeraldGain
                            )
                        )
                    }
                }

                ArDecimalField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Importe ($moneda)"
                )

                val parsed = ArNumberParser.parse(amountText)
                val valid = parsed != null && (if (mode == "FIJAR") parsed >= 0.0 else parsed > 0.0)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", color = TextSecondary)
                    }
                    Button(
                        onClick = { if (parsed != null) onConfirm(moneda, parsed, mode) },
                        enabled = valid,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGain,
                            contentColor = Color(0xFF041C14)
                        )
                    ) {
                        Text("Confirmar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TradeOperationDialog(
    initialDraft: TradeDraft,
    portfolioName: String,
    brokerFeePct: Double,
    cashArs: Double,
    cashUsd: Double,
    liveQuote: MarketQuote?,
    isLookingUpQuote: Boolean,
    onLookupQuote: (ticker: String, currency: String, assetType: String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (TradeDraft) -> Unit
) {
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var userEditedPrice by remember(initialDraft) { mutableStateOf(false) }
    val isFixedIncome = draft.tipo in setOf("BONO", "LETRA", "ON")
    var showFixedIncomeFields by remember(initialDraft) { mutableStateOf(isFixedIncome) }

    // Búsqueda automática de cotización y caja de puntas al cambiar especie, moneda o instrumento
    LaunchedEffect(draft.ticker, draft.moneda, draft.tipo) {
        val clean = draft.ticker.trim().uppercase()
        if (clean.length >= 2) {
            delay(300)
            onLookupQuote(clean, draft.moneda, draft.tipo)
        }
    }

    // Autocompleta el precio unitario cuando llega la cotización en vivo
    LaunchedEffect(liveQuote) {
        if (liveQuote != null && liveQuote.price > 0.0 && !userEditedPrice) {
            draft = draft.copy(
                precioText = formatEditableNumber(liveQuote.price),
                escalaVn = if (isFixedIncome) liveQuote.escalaVn else 1
            )
        }
    }

    val parsedQty = ArNumberParser.parse(draft.cantidadText) ?: 0.0
    val parsedPrice = ArNumberParser.parse(draft.precioText) ?: 0.0
    val unitFactor = if (isFixedIncome && draft.escalaVn == 100) 0.01 else 1.0
    val gross = parsedQty * parsedPrice * unitFactor
    val fee = gross * (brokerFeePct.coerceAtLeast(0.0) / 100.0)
    val totalNet = if (draft.lado == "COMPRA") gross + fee else (gross - fee).coerceAtLeast(0.0)
    val availableCash = if (draft.moneda == "ARS") cashArs else cashUsd
    val exceedsCash = draft.lado == "COMPRA" && totalNet > availableCash + 0.01
    val canSubmit = draft.ticker.trim().isNotBlank() && parsedQty > 0.0 && parsedPrice > 0.0 && !exceedsCash
    val qtyStep = if (isFixedIncome && draft.escalaVn == 100) 100.0 else 1.0

    fun adjustQty(delta: Double) {
        val next = (parsedQty + delta).coerceAtLeast(0.0)
        draft = draft.copy(cantidadText = if (next <= 0.0) "" else formatEditableNumber(next))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (draft.lado == "COMPRA") "Registrar compra" else "Registrar venta",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Cartera: $portfolioName",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanAccent
                    )
                }

                // Lado: Compra / Venta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("COMPRA" to "Compra", "VENTA" to "Venta").forEach { (code, label) ->
                        val selected = draft.lado == code
                        val col = if (code == "COMPRA") EmeraldGain else CrimsonLoss
                        FilterChip(
                            selected = selected,
                            onClick = { draft = draft.copy(lado = code) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            label = { Text(label, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = col.copy(alpha = 0.22f),
                                selectedLabelColor = col
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = col
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = draft.ticker,
                    onValueChange = { raw ->
                        userEditedPrice = false
                        val clean = raw.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '.' || ch == '-' }
                        draft = draft.copy(ticker = clean)
                    },
                    label = { Text("Especie (ej. SPY, NVDA, AL30)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Tipo de instrumento
                Text("Instrumento", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "CEDEAR" to "CEDEAR",
                        "ACCION" to "Acción",
                        "BONO" to "Bono",
                        "LETRA" to "Letra",
                        "ON" to "ON"
                    ).forEach { (code, label) ->
                        val selected = draft.tipo == code
                        FilterChip(
                            selected = selected,
                            onClick = {
                                userEditedPrice = false
                                val nextFi = code in setOf("BONO", "LETRA", "ON")
                                draft = draft.copy(
                                    tipo = code,
                                    escalaVn = if (nextFi) 100 else 1,
                                    tipoAjuste = if (code == "ON") "ON_USD" else draft.tipoAjuste
                                )
                                if (nextFi) showFixedIncomeFields = true
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccent
                            )
                        )
                    }
                }

                // Moneda
                Text("Moneda", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ARS", "USD").forEach { cur ->
                        val selected = draft.moneda == cur
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (draft.moneda != cur) {
                                    userEditedPrice = false
                                    draft = draft.copy(moneda = cur, precioText = "")
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text(cur, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardElevated,
                                labelColor = TextPrimary,
                                selectedContainerColor = EmeraldGain.copy(alpha = 0.22f),
                                selectedLabelColor = EmeraldGain
                            )
                        )
                    }
                }

                // Caja de puntas en vivo (tocar una punta carga el precio unitario)
                if (isLookingUpQuote) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanAccent)
                        Text(
                            text = "Buscando cotización y caja de puntas...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else if (liveQuote != null && liveQuote.price > 0.0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CardElevated,
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Caja de puntas (${liveQuote.ticker} · ${liveQuote.currency}) — tocá para cargar",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (liveQuote.bid > 0.0) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            userEditedPrice = true
                                            draft = draft.copy(precioText = formatEditableNumber(liveQuote.bid))
                                        },
                                        label = {
                                            Text(
                                                text = "Compra: ${Formatters.money(liveQuote.bid, liveQuote.currency)}",
                                                style = TabularNumberStyle.copy(color = EmeraldGain, fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(containerColor = CardDark)
                                    )
                                }
                                if (liveQuote.ask > 0.0) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            userEditedPrice = true
                                            draft = draft.copy(precioText = formatEditableNumber(liveQuote.ask))
                                        },
                                        label = {
                                            Text(
                                                text = "Venta: ${Formatters.money(liveQuote.ask, liveQuote.currency)}",
                                                style = TabularNumberStyle.copy(color = CrimsonLoss, fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(containerColor = CardDark)
                                    )
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        userEditedPrice = true
                                        draft = draft.copy(precioText = formatEditableNumber(liveQuote.price))
                                    },
                                    label = {
                                        Text(
                                            text = "Último: ${Formatters.money(liveQuote.price, liveQuote.currency)}",
                                            style = TabularNumberStyle.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(containerColor = CardDark)
                                )
                            }
                        }
                    }
                }

                // Selector de Cantidad con botones − y + + atajos rápidos
                Text(
                    text = if (isFixedIncome) "Cantidad (VN)" else "Cantidad",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { adjustQty(-qtyStep) },
                        enabled = parsedQty > 0.0,
                        modifier = Modifier.heightIn(min = 54.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text("−", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }

                    ArDecimalField(
                        value = draft.cantidadText,
                        onValueChange = { draft = draft.copy(cantidadText = it) },
                        label = "Cant.",
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = { adjustQty(qtyStep) },
                        modifier = Modifier.heightIn(min = 54.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldGain.copy(alpha = 0.6f))
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge, color = EmeraldGain, fontWeight = FontWeight.Bold)
                    }
                }

                val quickSteps = if (isFixedIncome && draft.escalaVn == 100) {
                    listOf(100.0 to "+100", 500.0 to "+500", 1000.0 to "+1.000")
                } else {
                    listOf(5.0 to "+5", 10.0 to "+10", 50.0 to "+50")
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSteps.forEach { (stepVal, stepLabel) ->
                        FilterChip(
                            selected = false,
                            onClick = { adjustQty(stepVal) },
                            label = { Text(stepLabel, style = TabularNumberStyle.copy(color = CyanAccent, fontWeight = FontWeight.SemiBold)) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = CardElevated)
                        )
                    }
                }

                ArDecimalField(
                    value = draft.precioText,
                    onValueChange = {
                        userEditedPrice = true
                        draft = draft.copy(precioText = it)
                    },
                    label = if (isFixedIncome && draft.escalaVn == 100) "Precio c/100 VN (${draft.moneda})" else "Precio unitario (${draft.moneda})",
                    supportingHint = "Disponible: ${if (draft.moneda == "ARS") Formatters.ars(cashArs) else Formatters.usd(cashUsd)}"
                )

                // Bloque desplegable de Renta Fija / ON
                if (isFixedIncome) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CardElevated,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showFixedIncomeFields = !showFixedIncomeFields },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Datos de Renta Fija / ON",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CyanAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (showFixedIncomeFields) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = CyanAccent
                                )
                            }

                            if (showFixedIncomeFields) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Cotiza c/100 VN",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = draft.escalaVn == 100,
                                        onCheckedChange = { checked ->
                                            draft = draft.copy(escalaVn = if (checked) 100 else 1)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF041C14),
                                            checkedTrackColor = EmeraldGain
                                        )
                                    )
                                }

                                ArDecimalField(
                                    value = draft.tirText,
                                    onValueChange = { draft = draft.copy(tirText = it) },
                                    label = "TIR (%)"
                                )

                                ArDecimalField(
                                    value = draft.paridadText,
                                    onValueChange = { draft = draft.copy(paridadText = it) },
                                    label = "Paridad (%)"
                                )

                                OutlinedTextField(
                                    value = draft.fechaVencimiento,
                                    onValueChange = { draft = draft.copy(fechaVencimiento = it) },
                                    label = { Text("Vencimiento (AAAA-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyanAccent,
                                        unfocusedBorderColor = BorderSubtle,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )

                                Text("Ajuste", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "CER" to "CER",
                                        "TASA_FIJA" to "Tasa fija",
                                        "USD_SOBERANO" to "USD Soberano",
                                        "ON_USD" to "ON USD"
                                    ).forEach { (code, label) ->
                                        val selected = draft.tipoAjuste == code
                                        FilterChip(
                                            selected = selected,
                                            onClick = { draft = draft.copy(tipoAjuste = code) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = CardDark,
                                                labelColor = TextPrimary,
                                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                                selectedLabelColor = CyanAccent
                                            )
                                        )
                                    }
                                }

                                Text("Esquema de pago", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("BULLET" to "Bullet", "AMORTIZABLE" to "Amortizable").forEach { (code, label) ->
                                        val selected = draft.esquemaPago == code
                                        FilterChip(
                                            selected = selected,
                                            onClick = { draft = draft.copy(esquemaPago = code) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = CardDark,
                                                labelColor = TextPrimary,
                                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                                selectedLabelColor = CyanAccent
                                            )
                                        )
                                    }
                                }

                                Text("Legislación", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("LEY_NY" to "Ley NY", "LEY_ARG" to "Ley Arg.").forEach { (code, label) ->
                                        val selected = draft.legislacion == code
                                        FilterChip(
                                            selected = selected,
                                            onClick = { draft = draft.copy(legislacion = code) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = CardDark,
                                                labelColor = TextPrimary,
                                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                                selectedLabelColor = CyanAccent
                                            )
                                        )
                                    }
                                }

                                ArDecimalField(
                                    value = draft.cuponText,
                                    onValueChange = { draft = draft.copy(cuponText = it) },
                                    label = "Cupón anual (%)"
                                )
                            }
                        }
                    }
                }

                // Resumen en vivo del dinero total (actualiza al tocar − o +)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CardElevated,
                    border = BorderStroke(
                        1.dp,
                        if (exceedsCash) CrimsonLoss.copy(alpha = 0.7f) else BorderSubtle
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Subtotal: ${Formatters.money(gross, draft.moneda)} · Arancel (${Formatters.pct(brokerFeePct, false)}): ${Formatters.money(fee, draft.moneda)}",
                            style = TabularNumberStyle.copy(color = TextSecondary, fontSize = MaterialTheme.typography.bodySmall.fontSize)
                        )
                        Text(
                            text = "${if (draft.lado == "COMPRA") "Total a pagar" else "Total a recibir"}: ${Formatters.money(totalNet, draft.moneda)}",
                            style = TabularNumberStyle.copy(
                                color = if (exceedsCash) CrimsonLoss else EmeraldGain,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (exceedsCash) {
                            Text(
                                text = "Supera tu saldo disponible en ${draft.moneda}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonLoss
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", color = TextSecondary, maxLines = 1)
                    }
                    Button(
                        onClick = { onConfirm(draft) },
                        enabled = canSubmit,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (draft.lado == "COMPRA") EmeraldGain else CrimsonLoss,
                            contentColor = if (draft.lado == "COMPRA") Color(0xFF041C14) else Color.White
                        )
                    ) {
                        Text(
                            text = "Confirmar",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ─── HELPERS ───

private fun formatEditableNumber(value: Double): String {
    val isWhole = kotlin.math.abs(value - value.toLong().toDouble()) < 1e-4
    return if (isWhole) {
        value.toLong().toString()
    } else {
        String.format(java.util.Locale("es", "AR"), "%.2f", value).replace(".", "")
    }
}

private fun formatIsoDateShort(isoDate: String): String =
    runCatching {
        LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.getOrElse { isoDate }

private fun formatIsoTimestampShort(isoTimestamp: String): String =
    runCatching {
        Instant.parse(isoTimestamp)
            .atZone(ZoneId.of("America/Argentina/Buenos_Aires"))
            .format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
    }.getOrElse { isoTimestamp.take(10) }
