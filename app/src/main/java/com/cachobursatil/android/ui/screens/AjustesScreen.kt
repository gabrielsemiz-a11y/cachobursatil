package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cachobursatil.android.data.remote.ConnectionCheckResult
import com.cachobursatil.android.data.remote.LocalLlmManager
import com.cachobursatil.android.data.remote.LocalModelDownloadState
import com.cachobursatil.android.data.security.AiProviderOption
import com.cachobursatil.android.domain.engine.ArNumberParser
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
    state: MainUiState,
    onSelectProvider: (AiProviderOption) -> Unit,
    onToggleLocalOnly: (Boolean) -> Unit,
    onSaveApiKey: (AiProviderOption, String) -> Unit,
    onClearApiKey: (AiProviderOption) -> Unit,
    onTestProvider: (AiProviderOption, String) -> Unit,
    onSelectModel: (AiProviderOption, String) -> Unit,
    onStartLocalDownload: (String) -> Unit,
    onCancelLocalDownload: () -> Unit,
    onDeleteLocalModel: () -> Unit,
    onImportLocalModel: () -> Unit,
    onSaveMarketParams: (cerMonthlyPct: Double, brokerFeePct: Double) -> Unit,
    onRunDiagnostics: () -> Unit,
    onTestPcSync: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelRestore: () -> Unit,
    onExportCsv: () -> Unit
) {
    val settings = state.settings
    val selectedProvider = settings.activeProvider
    val clipboard = LocalClipboardManager.current

    var providerMenuExpanded by remember { mutableStateOf(false) }
    var localModelMenuExpanded by remember { mutableStateOf(false) }
    var cloudModelMenuExpanded by remember { mutableStateOf(false) }

    var draftKey by remember(selectedProvider) { mutableStateOf("") }
    var showKey by remember(selectedProvider) { mutableStateOf(false) }

    var cerText by remember(settings.cerMonthlyPct) {
        mutableStateOf(String.format(Locale.US, "%.2f", settings.cerMonthlyPct).replace('.', ','))
    }
    var feeText by remember(settings.brokerFeePct) {
        mutableStateOf(String.format(Locale.US, "%.2f", settings.brokerFeePct).replace('.', ','))
    }
    var pcUrlText by remember(settings.pcSyncUrl) {
        mutableStateOf(settings.pcSyncUrl)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionTitle(
                title = "Ajustes",
                subtitle = "Configurá tu asistente de análisis, parámetros de mercado y respaldos."
            )
        }

        // Avisos de almacenamiento protegido
        if (settings.keystoreUnavailable) {
            item {
                CachoCard(
                    containerColor = CrimsonLoss.copy(alpha = 0.12f),
                    borderColor = CrimsonLoss.copy(alpha = 0.5f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonLoss
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Almacenamiento protegido no disponible",
                                style = MaterialTheme.typography.titleSmall,
                                color = CrimsonLoss,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "No pudimos acceder a la bóveda de seguridad del teléfono. Tus claves no se guardan sin cifrado; reiniciá la app o revisá el bloqueo de pantalla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        } else if (settings.keystoreResetNotice) {
            item {
                CachoCard(
                    containerColor = AmberAlert.copy(alpha = 0.12f),
                    borderColor = AmberAlert.copy(alpha = 0.5f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberAlert
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Se reinició el almacén seguro",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberAlert,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Por protección de tus datos, limpiamos las claves guardadas tras un cambio de seguridad del sistema. Si usás un proveedor en la nube, volvé a cargar tu clave.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // ─── 1. MOTOR DE INTELIGENCIA ARTIFICIAL ───
        item {
            CachoCard {
                SectionTitle(
                    title = "Motor de Inteligencia Artificial",
                    subtitle = "Elegí un proveedor gratuito en la nube o descargá un asistente para usar sin conexión."
                )

                // Menú desplegable único de los 5 proveedores
                ExposedDropdownMenuBox(
                    expanded = providerMenuExpanded,
                    onExpandedChange = { providerMenuExpanded = !providerMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = providerDisplayName(selectedProvider),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Proveedor activo") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        colors = darkFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = providerMenuExpanded,
                        onDismissRequest = { providerMenuExpanded = false },
                        modifier = Modifier.background(CardElevated)
                    ) {
                        AiProviderOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = providerDisplayName(option),
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                onClick = {
                                    providerMenuExpanded = false
                                    onSelectProvider(option)
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                if (selectedProvider == AiProviderOption.LOCAL) {
                    val selectedSpec = LocalLlmManager.CATALOG.firstOrNull {
                        it.id == settings.selectedLocalModelId
                    } ?: LocalLlmManager.CATALOG[1]

                    // Selector de modelo local
                    ExposedDropdownMenuBox(
                        expanded = localModelMenuExpanded,
                        onExpandedChange = { localModelMenuExpanded = !localModelMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedSpec.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Modelo en el teléfono") },
                            supportingText = {
                                Text(selectedSpec.subtitle, color = TextSecondary)
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = localModelMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = darkFieldColors()
                        )
                        ExposedDropdownMenu(
                            expanded = localModelMenuExpanded,
                            onDismissRequest = { localModelMenuExpanded = false },
                            modifier = Modifier.background(CardElevated)
                        ) {
                            LocalLlmManager.CATALOG.forEach { spec ->
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = spec.displayName,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = spec.subtitle,
                                                color = TextSecondary,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    },
                                    onClick = {
                                        localModelMenuExpanded = false
                                        onSelectModel(AiProviderOption.LOCAL, spec.id)
                                    }
                                )
                            }
                        }
                    }

                    // Estado de descarga del modelo local
                    when (val dl = state.localDownloadState) {
                        is LocalModelDownloadState.Downloading -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CardElevated,
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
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
                                            text = "Descargando en el teléfono...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyanAccent
                                        )
                                        Text(
                                            text = "${dl.progressPct}%",
                                            style = TabularNumberStyle.copy(
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (dl.progressPct / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp),
                                        color = CyanAccent,
                                        trackColor = BorderSubtle
                                    )
                                    Text(
                                        text = "${dl.downloadedMb} MB de ${dl.totalMb} MB",
                                        style = TabularNumberStyle.copy(color = TextSecondary)
                                    )
                                    OutlinedButton(
                                        onClick = onCancelLocalDownload,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        border = BorderStroke(1.dp, CrimsonLoss),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonLoss)
                                    ) {
                                        Text("Cancelar descarga", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        is LocalModelDownloadState.Ready -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldGain.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, EmeraldGain.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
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
                                        StatusPill(text = "Listo sin conexión", color = EmeraldGain)
                                        Text(
                                            text = "${dl.sizeMb} MB",
                                            style = TabularNumberStyle.copy(color = TextSecondary)
                                        )
                                    }
                                    Text(
                                        text = "Archivo instalado: ${dl.fileName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    OutlinedButton(
                                        onClick = onDeleteLocalModel,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        border = BorderStroke(1.dp, CrimsonLoss.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonLoss)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Eliminar modelo descargado", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        is LocalModelDownloadState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonLoss.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CrimsonLoss.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = dl.message,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonLoss
                                )
                            }
                        }

                        LocalModelDownloadState.Idle -> {
                            Text(
                                text = "Todavía no descargaste un asistente en el teléfono. Recomendamos hacerlo con Wi-Fi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (state.localDownloadState !is LocalModelDownloadState.Downloading) {
                        Button(
                            onClick = { onStartLocalDownload(selectedSpec.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldGain,
                                contentColor = Color(0xFF041C14)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Descargar en el teléfono", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onImportLocalModel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Importar archivo local", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    // Proveedor en la nube: GROQ, NVIDIA, GEMINI u OPENROUTER
                    val hasSavedKey = when (selectedProvider) {
                        AiProviderOption.GROQ -> settings.hasGroqKey
                        AiProviderOption.NVIDIA -> settings.hasNvidiaKey
                        AiProviderOption.GEMINI -> settings.hasGeminiKey
                        AiProviderOption.OPENROUTER -> settings.hasOpenRouterKey
                        AiProviderOption.LOCAL -> false
                    }
                    val maskedKey = when (selectedProvider) {
                        AiProviderOption.GROQ -> settings.groqMasked
                        AiProviderOption.NVIDIA -> settings.nvidiaMasked
                        AiProviderOption.GEMINI -> settings.geminiMasked
                        AiProviderOption.OPENROUTER -> settings.openRouterMasked
                        AiProviderOption.LOCAL -> ""
                    }
                    val currentSavedModel = when (selectedProvider) {
                        AiProviderOption.GROQ -> settings.groqModel
                        AiProviderOption.NVIDIA -> settings.nvidiaModel
                        AiProviderOption.GEMINI -> settings.geminiModel
                        AiProviderOption.OPENROUTER -> settings.openRouterModel
                        AiProviderOption.LOCAL -> settings.selectedLocalModelId
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Clave de acceso",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        if (hasSavedKey) {
                            StatusPill(text = "Guardada: $maskedKey", color = EmeraldGain)
                        } else {
                            StatusPill(text = "Sin clave cargada", color = AmberAlert)
                        }
                    }

                    OutlinedTextField(
                        value = draftKey,
                        onValueChange = { draftKey = it },
                        label = { Text("Pegá tu clave de ${shortProviderName(selectedProvider)}") },
                        placeholder = {
                            Text(
                                text = if (hasSavedKey) "Ingresá una nueva clave para reemplazar" else "Pegá tu clave acá",
                                color = TextSecondary
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                    if (pasted.isNotEmpty()) draftKey = pasted
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = "Pegar clave",
                                        tint = CyanAccent
                                    )
                                }
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showKey) "Ocultar clave" else "Mostrar clave",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionPillButton(
                            text = "Guardar",
                            onClick = {
                                if (draftKey.isNotBlank()) {
                                    onSaveApiKey(selectedProvider, draftKey.trim())
                                    draftKey = ""
                                }
                            },
                            enabled = draftKey.isNotBlank() && !settings.keystoreUnavailable,
                            containerColor = EmeraldGain,
                            contentColor = Color(0xFF041C14),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                draftKey = ""
                                onClearApiKey(selectedProvider)
                            },
                            enabled = hasSavedKey || draftKey.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (hasSavedKey || draftKey.isNotBlank()) CrimsonLoss.copy(alpha = 0.7f) else BorderSubtle
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonLoss)
                        ) {
                            Text("Borrar", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = { onTestProvider(selectedProvider, draftKey.trim()) },
                        enabled = !state.isTestingProvider && (hasSavedKey || draftKey.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = Color(0xFF061018),
                            disabledContainerColor = CardElevated,
                            disabledContentColor = TextSecondary
                        )
                    ) {
                        if (state.isTestingProvider) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF061018)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Probando y buscando modelos...", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Probar y cargar modelos gratis", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Banner de resultado de prueba
                    val testRes = state.providerTestResult
                    if (testRes != null && testRes.provider == selectedProvider) {
                        val tint = if (testRes.ok) EmeraldGain else CrimsonLoss
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tint.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (testRes.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = tint
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = testRes.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (testRes.latencyMs > 0L) {
                                        Text(
                                            text = "Tiempo de respuesta: ${testRes.latencyMs} ms",
                                            style = TabularNumberStyle.copy(color = TextSecondary)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selector de modelo gratuito activo
                    val modelOptions = remember(state.discoveredFreeModels, selectedProvider, currentSavedModel) {
                        buildList {
                            val discovered = state.discoveredFreeModels[selectedProvider].orEmpty()
                            addAll(discovered)
                            if (currentSavedModel.isNotBlank() && currentSavedModel !in this) {
                                add(0, currentSavedModel)
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = cloudModelMenuExpanded,
                        onExpandedChange = { cloudModelMenuExpanded = !cloudModelMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = currentSavedModel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Modelo gratuito activo") },
                            supportingText = {
                                Text(
                                    text = if (state.discoveredFreeModels[selectedProvider].isNullOrEmpty()) {
                                        "Tocá \"Probar y cargar modelos gratis\" para actualizar la lista disponible."
                                    } else {
                                        "${modelOptions.size} modelos gratuitos disponibles para elegir."
                                    },
                                    color = TextSecondary
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = cloudModelMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = darkFieldColors()
                        )
                        ExposedDropdownMenu(
                            expanded = cloudModelMenuExpanded,
                            onDismissRequest = { cloudModelMenuExpanded = false },
                            modifier = Modifier.background(CardElevated)
                        ) {
                            modelOptions.forEach { modelId ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = modelId,
                                            color = TextPrimary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    onClick = {
                                        cloudModelMenuExpanded = false
                                        onSelectModel(selectedProvider, modelId)
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                // Switch de privacidad máxima
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Usar solo IA en el teléfono (privacidad máxima)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tus montos exactos, tenencias y saldos nunca salen del teléfono.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = settings.localOnlyMode,
                        onCheckedChange = onToggleLocalOnly,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF041C14),
                            checkedTrackColor = EmeraldGain,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = CardElevated
                        )
                    )
                }
            }
        }

        // ─── 2. PARÁMETROS DE MERCADO ───
        item {
            CachoCard {
                SectionTitle(
                    title = "Parámetros de Mercado",
                    subtitle = "Se usan para estimar rendimiento real de cauciones, bonos y costos de operación."
                )

                ArDecimalField(
                    value = cerText,
                    onValueChange = { cerText = it },
                    label = "Inflación mensual esperada (%)",
                    supportingHint = "Referencia para comparar tasa real contra inflación (ej. 2,5)"
                )

                ArDecimalField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = "Arancel promedio del bróker (%)",
                    supportingHint = "Comisión estimada por compra o venta (ej. 0,6)"
                )

                ActionPillButton(
                    text = "Guardar parámetros",
                    onClick = {
                        val cer = ArNumberParser.parse(cerText) ?: settings.cerMonthlyPct
                        val fee = ArNumberParser.parse(feeText) ?: settings.brokerFeePct
                        onSaveMarketParams(cer, fee)
                    },
                    containerColor = EmeraldGain,
                    contentColor = Color(0xFF041C14),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ─── 3. ESTADO DE SERVICIOS ───
        item {
            CachoCard {
                SectionTitle(
                    title = "Estado de Servicios",
                    subtitle = "Comprobá en un toque si las cotizaciones, cauciones y tu asistente responden bien."
                )

                ActionPillButton(
                    text = if (state.isTestingConnections) "Verificando conexiones..." else "Verificar conexiones",
                    onClick = onRunDiagnostics,
                    enabled = !state.isTestingConnections,
                    containerColor = CyanAccent,
                    contentColor = Color(0xFF061018),
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.connectionChecks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.connectionChecks.forEach { check ->
                            ConnectionCheckRow(check = check)
                        }
                    }
                }
            }
        }

        // ─── 4. RESPALDO Y EXPORTACIÓN ───
        item {
            CachoCard {
                SectionTitle(
                    title = "Respaldo y Exportación",
                    subtitle = "Guardá una copia de tus carteras, operaciones y alertas sin incluir claves privadas."
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionPillButton(
                        text = "Guardar respaldo",
                        onClick = onExportBackup,
                        containerColor = EmeraldGain,
                        contentColor = Color(0xFF041C14),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent)
                    ) {
                        Text(
                            text = "Restaurar respaldo",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text("Exportar cartera en planilla", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // ─── 5. SINCRONIZACIÓN CON PC (RED LOCAL) ───
        item {
            CachoCard {
                SectionTitle(
                    title = "Sincronización con PC (red local)",
                    subtitle = "Conectá con Cacho Bursátil en tu computadora dentro del mismo Wi-Fi."
                )

                OutlinedTextField(
                    value = pcUrlText,
                    onValueChange = { pcUrlText = it },
                    label = { Text("Dirección en tu red Wi-Fi") },
                    placeholder = { Text("Ej. http://192.168.1.50:8000", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )

                ActionPillButton(
                    text = "Probar conexión",
                    onClick = { onTestPcSync(pcUrlText.trim()) },
                    enabled = pcUrlText.isNotBlank(),
                    containerColor = CyanAccent,
                    contentColor = Color(0xFF061018),
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.pcSyncStatus.isNotBlank()) {
                    Text(
                        text = state.pcSyncStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Diálogo de confirmación previa antes de restaurar respaldo
    val preview = state.pendingRestorePreview
    if (preview != null) {
        AlertDialog(
            onDismissRequest = onCancelRestore,
            containerColor = CardDark,
            titleContentColor = TextPrimary,
            textContentColor = TextPrimary,
            title = {
                Text(
                    text = "¿Restaurar este respaldo?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Se reemplazarán tus datos actuales por el contenido de este respaldo:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("• Carteras: ${preview.portfolioCount}", style = TabularNumberStyle.copy(color = TextPrimary))
                            Text("• Posiciones: ${preview.positionCount}", style = TabularNumberStyle.copy(color = TextPrimary))
                            Text("• Cauciones: ${preview.caucionCount}", style = TabularNumberStyle.copy(color = TextPrimary))
                            Text("• Alertas: ${preview.alertCount}", style = TabularNumberStyle.copy(color = TextPrimary))
                        }
                    }
                    Text(
                        text = "Tus claves privadas no se modifican.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmRestore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGain,
                        contentColor = Color(0xFF041C14)
                    )
                ) {
                    Text("Confirmar y restaurar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ConnectionCheckRow(check: ConnectionCheckResult) {
    val color = if (check.ok) EmeraldGain else CrimsonLoss
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardElevated,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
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
                    text = check.service,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusPill(
                    text = if (check.ok) "En línea" else "Revisar",
                    color = color
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (check.latencyMs > 0L) {
                    Text(
                        text = "${check.latencyMs} ms",
                        style = TabularNumberStyle.copy(color = TextSecondary)
                    )
                }
            }
            if (check.actionHint.isNotBlank()) {
                Text(
                    text = check.actionHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberAlert
                )
            }
        }
    }
}

private fun providerDisplayName(option: AiProviderOption): String = when (option) {
    AiProviderOption.LOCAL -> "IA Local (En el teléfono, sin conexión)"
    AiProviderOption.GROQ -> "Groq (Gratis)"
    AiProviderOption.NVIDIA -> "NVIDIA (Gratis)"
    AiProviderOption.GEMINI -> "Gemini (Gratis)"
    AiProviderOption.OPENROUTER -> "OpenRouter (Modelos gratis)"
}

private fun shortProviderName(option: AiProviderOption): String = when (option) {
    AiProviderOption.LOCAL -> "IA Local"
    AiProviderOption.GROQ -> "Groq"
    AiProviderOption.NVIDIA -> "NVIDIA"
    AiProviderOption.GEMINI -> "Gemini"
    AiProviderOption.OPENROUTER -> "OpenRouter"
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyanAccent,
    unfocusedBorderColor = BorderSubtle,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = CyanAccent,
    unfocusedLabelColor = TextSecondary,
    cursorColor = CyanAccent
)
