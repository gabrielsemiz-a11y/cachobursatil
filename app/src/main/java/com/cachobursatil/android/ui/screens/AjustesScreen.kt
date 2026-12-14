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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cachobursatil.android.ui.components.CachoCard
import com.cachobursatil.android.ui.components.SectionHeader
import com.cachobursatil.android.ui.components.StatusBadge
import com.cachobursatil.android.ui.theme.CrimsonLoss
import com.cachobursatil.android.ui.theme.CyanAccent
import com.cachobursatil.android.ui.theme.EmeraldGain
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary
import com.cachobursatil.android.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AjustesScreen(
    state: MainUiState,
    onSaveMarketParams: (Double, Double) -> Unit,
    onSavePrivacy: (Boolean, Boolean, Boolean) -> Unit,
    onSaveAdvanced: (String, String, String, String, String, String, String) -> Unit,
    onRunConnectionTests: () -> Unit,
    onPingPc: () -> Unit,
    onGenerateBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    val s = state.settings
    var cerInput by remember(s.inflacionMensualCer) { mutableStateOf(s.inflacionMensualCer.toString()) }
    var feeInput by remember(s.simFeePct) { mutableStateOf(s.simFeePct.toString()) }

    var pctOnly by remember(s.privacyPercentagesOnly) { mutableStateOf(s.privacyPercentagesOnly) }
    var denyCollection by remember(s.openRouterDenyDataCollection) { mutableStateOf(s.openRouterDenyDataCollection) }
    var localOnly by remember(s.localOnlyMode) { mutableStateOf(s.localOnlyMode) }

    var groqKey by remember { mutableStateOf("") }
    var openRouterKey by remember { mutableStateOf("") }
    var geminiKey by remember { mutableStateOf("") }
    var groqModel by remember(s.groqModel) { mutableStateOf(s.groqModel) }
    var nemotronModel by remember(s.openRouterNemotronModel) { mutableStateOf(s.openRouterNemotronModel) }
    var localModelPath by remember(s.localModelPath) { mutableStateOf(s.localModelPath) }
    var pcSyncUrl by remember(s.pcSyncUrl) { mutableStateOf(s.pcSyncUrl) }

    var restoreJsonInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Parametros de Mercado
        item {
            CachoCard {
                SectionHeader("Parámetros de Mercado", "Ajustes locales del simulador y renta fija")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cerInput,
                        onValueChange = { cerInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Inflación CER %/mes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeInput,
                        onValueChange = { feeInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Arancel %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        onSaveMarketParams(
                            cerInput.toDoubleOrNull() ?: 2.5,
                            feeInput.toDoubleOrNull() ?: 0.6
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                ) {
                    Text("Guardar Parámetros")
                }
            }
        }

        // 2. Privacidad y Seguridad
        item {
            CachoCard {
                SectionHeader("Privacidad y Seguridad", "Tus claves se cifran en Android Keystore")
                SwitchRow("Enviar solo porcentajes relativos (sin montos reales)", pctOnly) { pctOnly = it }
                SwitchRow("Bloquear entrenamiento/recolección en OpenRouter", denyCollection) { denyCollection = it }
                SwitchRow("Modo Privacidad Máxima (Solo Local, sin nube)", localOnly) { localOnly = it }
                Button(
                    onClick = { onSavePrivacy(pctOnly, denyCollection, localOnly) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                ) {
                    Text("Guardar Privacidad")
                }
            }
        }

        // 3. Configuracion Avanzada (Proveedores, Modelos, GGUF y PC Sync)
        item {
            CachoCard {
                SectionHeader(
                    title = "Configuración Avanzada",
                    subtitle = "Proveedores de IA en nube, modelo local GGUF y sincronización PC opcional"
                )
                OutlinedTextField(
                    value = groqKey,
                    onValueChange = { groqKey = it },
                    label = { Text(if (s.groqConfigured) "Groq API Key (${s.groqMasked})" else "Groq API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = groqModel,
                    onValueChange = { groqModel = it },
                    label = { Text("Modelo Groq") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openRouterKey,
                    onValueChange = { openRouterKey = it },
                    label = { Text(if (s.openRouterConfigured) "OpenRouter API Key (${s.openRouterMasked})" else "OpenRouter API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nemotronModel,
                    onValueChange = { nemotronModel = it },
                    label = { Text("Modelo Respaldo OpenRouter (Nemotron)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text(if (s.geminiConfigured) "Gemini API Key (${s.geminiMasked})" else "Gemini API Key (opcional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = localModelPath,
                    onValueChange = { localModelPath = it },
                    label = { Text("Ruta modelo local GGUF (ej. Qwen 3.5 4B Q4_K_M)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pcSyncUrl,
                    onValueChange = { pcSyncUrl = it },
                    label = { Text("URL PC Sync opcional (ej. http://192.168.1.50:8000)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveAdvanced(groqKey, openRouterKey, geminiKey, groqModel, nemotronModel, localModelPath, pcSyncUrl)
                            groqKey = ""
                            openRouterKey = ""
                            geminiKey = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGain)
                    ) {
                        Text("Guardar Configuración")
                    }
                    OutlinedButton(onClick = onPingPc) {
                        Text("Probar PC")
                    }
                }
                if (state.pcSyncStatus.isNotBlank()) {
                    Text(state.pcSyncStatus, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                }
            }
        }

        // 4. Prueba de Conexiones
        item {
            CachoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("Estado de Conexiones", "Mercado y motores de análisis")
                    OutlinedButton(onClick = onRunConnectionTests, enabled = !state.isTestingConnections) {
                        Text(if (state.isTestingConnections) "Probando..." else "Probar")
                    }
                }
                state.connectionChecks.forEach { chk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(chk.service, style = MaterialTheme.typography.titleSmall)
                            Text("${chk.detail} (${chk.latencyMs} ms)", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(if (chk.ok) "OK" else "ERROR", if (chk.ok) EmeraldGain else CrimsonLoss)
                    }
                }
            }
        }

        // 5. Respaldo y Restauracion JSON
        item {
            CachoCard {
                SectionHeader("Respaldo / Restauración JSON", "Exporta tu cartera sin incluir claves API")
                OutlinedButton(onClick = onGenerateBackup) {
                    Text("Generar Respaldo JSON")
                }
                if (state.backupJsonExport.isNotBlank()) {
                    OutlinedTextField(
                        value = state.backupJsonExport,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Respaldo generado (copiar)") },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = restoreJsonInput,
                    onValueChange = { restoreJsonInput = it },
                    label = { Text("Pegar JSON para restaurar") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onRestoreBackup(restoreJsonInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                ) {
                    Text("Restaurar Cartera")
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
