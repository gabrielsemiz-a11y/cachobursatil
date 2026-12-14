package com.cachobursatil.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.remote.ConnectionCheckResult
import com.cachobursatil.android.data.security.AppSettingsSnapshot
import com.cachobursatil.android.ui.theme.CoralNegative
import com.cachobursatil.android.ui.theme.EmeraldPositive
import com.cachobursatil.android.ui.theme.HairlineBorder
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary

@Composable
fun AjustesScreen(
    settings: AppSettingsSnapshot,
    connectionResults: List<ConnectionCheckResult>,
    isTesting: Boolean,
    onSaveMarketParams: (caucionTna: Double, inflacionCer: Double, feePct: Double) -> Unit,
    onSavePrivacy: (percentagesOnly: Boolean, denyCollection: Boolean, localOnly: Boolean) -> Unit,
    onSaveAdvanced: (
        groqKey: String?,
        openRouterKey: String?,
        geminiKey: String?,
        iolUser: String?,
        iolPass: String?,
        groqModel: String,
        nemotronModel: String,
        localModelPath: String
    ) -> Unit,
    onTestConnections: () -> Unit
) {
    var tnaText by remember(settings.caucionTnaManual) { mutableStateOf(settings.caucionTnaManual.toString()) }
    var cerText by remember(settings.inflacionMensualCer) { mutableStateOf(settings.inflacionMensualCer.toString()) }
    var feeText by remember(settings.simFeePct) { mutableStateOf(settings.simFeePct.toString()) }

    var showAdvanced by remember { mutableStateOf(false) }
    var groqKeyInput by remember { mutableStateOf("") }
    var openRouterKeyInput by remember { mutableStateOf("") }
    var geminiKeyInput by remember { mutableStateOf("") }
    var iolUserInput by remember(settings.iolUsername) { mutableStateOf(settings.iolUsername) }
    var iolPassInput by remember { mutableStateOf("") }
    var groqModelInput by remember(settings.groqModel) { mutableStateOf(settings.groqModel) }
    var nemotronModelInput by remember(settings.openRouterNemotronModel) {
        mutableStateOf(settings.openRouterNemotronModel)
    }
    var localModelPathInput by remember(settings.localModelPath) { mutableStateOf(settings.localModelPath) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    Text("Parámetros de mercado", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = tnaText,
                        onValueChange = { tnaText = it },
                        label = { Text("TNA Caución de respaldo (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cerText,
                        onValueChange = { cerText = it },
                        label = { Text("Inflación mensual CER estimada (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it },
                        label = { Text("Arancel de operación (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveMarketParams(
                                tnaText.toDoubleOrNull() ?: settings.caucionTnaManual,
                                cerText.toDoubleOrNull() ?: settings.inflacionMensualCer,
                                feeText.toDoubleOrNull() ?: settings.simFeePct
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar parámetros")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                border = BorderStroke(1.dp, EmeraldPositive.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Privacidad y protección de datos", color = EmeraldPositive, fontWeight = FontWeight.SemiBold)
                    SwitchRow(
                        title = "Solo porcentajes (sin montos reales)",
                        subtitle = "Nunca envía saldos en ARS/USD ni nominales a servidores externos.",
                        checked = settings.privacyPercentagesOnly,
                        onCheckedChange = {
                            onSavePrivacy(it, settings.openRouterDenyDataCollection, settings.localOnlyMode)
                        }
                    )
                    SwitchRow(
                        title = "Bloquear recolección en OpenRouter",
                        subtitle = "Exige política de no entrenamiento en cada consulta.",
                        checked = settings.openRouterDenyDataCollection,
                        onCheckedChange = {
                            onSavePrivacy(settings.privacyPercentagesOnly, it, settings.localOnlyMode)
                        }
                    )
                    SwitchRow(
                        title = "Modo Privacidad Máxima (Solo Local)",
                        subtitle = "Desactiva consultas en la nube y usa únicamente cálculo local.",
                        checked = settings.localOnlyMode,
                        onCheckedChange = {
                            onSavePrivacy(settings.privacyPercentagesOnly, settings.openRouterDenyDataCollection, it)
                        }
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showAdvanced) "Ocultar configuración avanzada" else "Configuración avanzada (claves y motores)")
            }
        }

        if (showAdvanced) {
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
                        Text(
                            text = "Credenciales cifradas en Android Keystore",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = groqKeyInput,
                            onValueChange = { groqKeyInput = it },
                            label = {
                                Text(
                                    if (settings.groqConfigured) "Groq API Key (${settings.groqMasked})"
                                    else "Groq API Key"
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = groqModelInput,
                            onValueChange = { groqModelInput = it },
                            label = { Text("Modelo Groq") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = openRouterKeyInput,
                            onValueChange = { openRouterKeyInput = it },
                            label = {
                                Text(
                                    if (settings.openRouterConfigured) "OpenRouter API Key (${settings.openRouterMasked})"
                                    else "OpenRouter API Key"
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nemotronModelInput,
                            onValueChange = { nemotronModelInput = it },
                            label = { Text("Modelo respaldo OpenRouter (Nemotron)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = geminiKeyInput,
                            onValueChange = { geminiKeyInput = it },
                            label = {
                                Text(
                                    if (settings.geminiConfigured) "Gemini API Key (${settings.geminiMasked})"
                                    else "Gemini API Key (opcional)"
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = localModelPathInput,
                            onValueChange = { localModelPathInput = it },
                            label = { Text("Ruta modelo local .gguf (ej. Qwen 3.5 4B)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = iolUserInput,
                            onValueChange = { iolUserInput = it },
                            label = { Text("Usuario IOL (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = iolPassInput,
                            onValueChange = { iolPassInput = it },
                            label = { Text("Contraseña IOL (opcional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onSaveAdvanced(
                                    groqKeyInput.ifBlank { null },
                                    openRouterKeyInput.ifBlank { null },
                                    geminiKeyInput.ifBlank { null },
                                    iolUserInput,
                                    iolPassInput.ifBlank { null },
                                    groqModelInput,
                                    nemotronModelInput,
                                    localModelPathInput
                                )
                                groqKeyInput = ""
                                openRouterKeyInput = ""
                                geminiKeyInput = ""
                                iolPassInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar credenciales cifradas")
                        }
                    }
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
                        Text("Diagnóstico de conexiones", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        if (isTesting) {
                            CircularProgressIndicator(color = EmeraldPositive, strokeWidth = 2.dp)
                        }
                    }
                    OutlinedButton(
                        onClick = onTestConnections,
                        enabled = !isTesting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Probar conexiones ahora")
                    }
                    connectionResults.forEach { res ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.service, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(res.detail, color = TextSecondary, fontSize = 11.sp)
                            }
                            Text(
                                text = if (res.ok) "OK (${res.latencyMs}ms)" else "ERROR",
                                color = if (res.ok) EmeraldPositive else CoralNegative,
                                fontSize = 12.sp,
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
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
