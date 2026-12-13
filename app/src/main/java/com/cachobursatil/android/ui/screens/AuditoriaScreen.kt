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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.ui.components.DepthSelectorRow
import com.cachobursatil.android.ui.components.EvaluationCriteriaCard
import com.cachobursatil.android.ui.components.SalubridadCard
import com.cachobursatil.android.ui.theme.CoralNegative
import com.cachobursatil.android.ui.theme.EmeraldPositive
import com.cachobursatil.android.ui.theme.HairlineBorder
import com.cachobursatil.android.ui.theme.SlateCard
import com.cachobursatil.android.ui.theme.TextPrimary
import com.cachobursatil.android.ui.theme.TextSecondary

@Composable
fun AuditoriaScreen(
    criteria: EvaluationCriteriaConfig,
    depth: AnalysisDepth,
    onUpdateCriteria: (EvaluationCriteriaConfig) -> Unit,
    onUpdateDepth: (AnalysisDepth) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Salubridad de la Cartera",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }

        item {
            SalubridadCard(
                score = 82,
                fink = 0.85f,
                buffett = 0.78f,
                dumrauf = 0.84f,
                liquidez = 0.80f
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Profundidad del análisis",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                DepthSelectorRow(selected = depth, onSelect = onUpdateDepth)
            }
        }

        item {
            EvaluationCriteriaCard(
                criteria = criteria,
                onUpdate = onUpdateCriteria
            )
        }

        item {
            AuditSectionPreview(
                title = "1. Renta Variable (CEDEARs y Acciones)",
                subtitle = "Evalúa peso en cartera, rendimiento, calidad y megatendencias."
            )
        }

        item {
            AuditSectionPreview(
                title = "2. Bonos Soberanos y Letras",
                subtitle = "Evalúa vencimiento, TIR/TEM y pago estimado al vencimiento (sin P&L % engañoso)."
            )
        }

        item {
            AuditSectionPreview(
                title = "3. Obligaciones Negociables (ONs)",
                subtitle = "Evalúa TIR, vencimiento y alerta automática de paridad superior al 104%."
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPositive)
                ) {
                    Text("Ejecutar en 3 Fases (Fase 4)")
                }
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    border = BorderStroke(1.dp, CoralNegative.copy(alpha = 0.6f))
                ) {
                    Text("Detener", color = CoralNegative)
                }
            }
        }
    }
}

@Composable
private fun AuditSectionPreview(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
    }
}
