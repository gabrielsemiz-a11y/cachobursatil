package com.cachobursatil.android.domain.engine

import com.cachobursatil.android.data.remote.CloudAiClient
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class CommitteeFilter(val label: String) {
    TODAS("Todas (13)"),
    VALUE("Value"),
    GROWTH("Growth"),
    RIESGO("Riesgo")
}

data class LegendProfile(val nombre: String, val estilo: CommitteeFilter, val foco: String)

data class CommitteeReport(
    val ticker: String,
    val filter: CommitteeFilter,
    val votes: List<LegendVote>,
    val consensus: CommitteeConsensus,
    val maxPositionPct: Double,
    val technical: TechnicalSnapshot
)

object CommitteeEngine {
    val allLegends: List<LegendProfile> = listOf(
        LegendProfile("Warren Buffett", CommitteeFilter.VALUE, "Ventaja competitiva y calidad duradera"),
        LegendProfile("Charlie Munger", CommitteeFilter.VALUE, "Negocios excelentes a precio justo"),
        LegendProfile("Benjamin Graham", CommitteeFilter.VALUE, "Margen de seguridad y valuación"),
        LegendProfile("Michael Burry", CommitteeFilter.VALUE, "Valor profundo y visión contrarian"),
        LegendProfile("Mohnish Pabrai", CommitteeFilter.VALUE, "Asimetría bajo riesgo / alto potencial"),
        LegendProfile("Aswath Damodaran", CommitteeFilter.VALUE, "Valuación intrínseca y flujo de caja"),
        LegendProfile("Peter Lynch", CommitteeFilter.GROWTH, "Crecimiento a precio razonable (GARP)"),
        LegendProfile("Cathie Wood", CommitteeFilter.GROWTH, "Innovación disruptiva y largo plazo"),
        LegendProfile("Philip Fisher", CommitteeFilter.GROWTH, "Crecimiento sostenido e investigación"),
        LegendProfile("Rakesh Jhunjhunwala", CommitteeFilter.GROWTH, "Tendencias seculares y convicción"),
        LegendProfile("Nassim Taleb", CommitteeFilter.RIESGO, "Riesgo de cola y antifragilidad"),
        LegendProfile("Stanley Druckenmiller", CommitteeFilter.RIESGO, "Tendencia macro y liquidez"),
        LegendProfile("Bill Ackman", CommitteeFilter.RIESGO, "Calidad concentrada y catalizadores")
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun legendsFor(filter: CommitteeFilter): List<LegendProfile> {
        return if (filter == CommitteeFilter.TODAS) allLegends else allLegends.filter { it.estilo == filter }
    }

    suspend fun runCommittee(
        technical: TechnicalSnapshot,
        filter: CommitteeFilter,
        cloudAiClient: CloudAiClient,
        groqKey: String,
        groqModel: String,
        openRouterKey: String,
        nemotronModel: String,
        denyDataCollection: Boolean,
        localOnlyMode: Boolean
    ): CommitteeReport = coroutineScope {
        val selected = legendsFor(filter)
        val batches = selected.chunked(4)

        val votes = batches.map { batch ->
            async {
                evaluateBatch(
                    batch = batch,
                    technical = technical,
                    cloudAiClient = cloudAiClient,
                    groqKey = groqKey,
                    groqModel = groqModel,
                    openRouterKey = openRouterKey,
                    nemotronModel = nemotronModel,
                    denyDataCollection = denyDataCollection,
                    localOnlyMode = localOnlyMode
                )
            }
        }.awaitAll().flatten()

        val consensus = FinancialRulesEngine.computeCommitteeConsensus(votes)
        val maxCap = FinancialRulesEngine.computeRiskManagerMaxPositionPct(
            annualizedVolatilityPct = technical.annualizedVolatilityPct,
            buffettScoreOrNull = technical.buffettScore
        )

        CommitteeReport(
            ticker = technical.ticker,
            filter = filter,
            votes = votes,
            consensus = consensus,
            maxPositionPct = maxCap,
            technical = technical
        )
    }

    private suspend fun evaluateBatch(
        batch: List<LegendProfile>,
        technical: TechnicalSnapshot,
        cloudAiClient: CloudAiClient,
        groqKey: String,
        groqModel: String,
        openRouterKey: String,
        nemotronModel: String,
        denyDataCollection: Boolean,
        localOnlyMode: Boolean
    ): List<LegendVote> {
        val namesList = batch.joinToString("; ") { "${it.nombre} (${it.foco})" }
        val prompt = buildString {
            appendLine("Evaluá el activo ${technical.ticker} según cada inversor: $namesList.")
            appendLine("Datos reales: precio ${String.format("%.2f", technical.lastClose)}, var 30d ${String.format("%.1f", technical.monthlyReturnPct)}%, volatilidad anual ${String.format("%.1f", technical.annualizedVolatilityPct)}%, RSI ${String.format("%.1f", technical.rsi14)}, Buffett ${technical.buffettLabel}, temática ${technical.megatendencia}, señal técnica ${technical.gaugeLabel}.")
            appendLine("Respondé SOLO JSON con formato {\"votos\":[{\"nombre\":\"...\",\"senal\":1|0|-1,\"confianza\":0.75,\"motivo\":\"1 frase corta en castellano\"}]}.")
        }

        val raw = cloudAiClient.completeJsonPrompt(
            prompt = prompt,
            maxTokens = 700,
            groqKey = groqKey,
            groqModel = groqModel,
            openRouterKey = openRouterKey,
            nemotronModel = nemotronModel,
            denyDataCollection = denyDataCollection,
            localOnlyMode = localOnlyMode
        )

        val parsed = raw?.let { parseBatchVotes(it, batch) }
        if (!parsed.isNullOrEmpty()) return parsed

        return batch.map { deterministicLegendVote(it, technical) }
    }

    private fun parseBatchVotes(rawText: String, batch: List<LegendProfile>): List<LegendVote>? {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val root = json.parseToJsonElement(rawText.substring(start, end + 1)).jsonObject
            val arr = root["votos"]?.jsonArray ?: return null
            val byName = arr.mapNotNull { el ->
                val o = el.jsonObject
                val name = o["nombre"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val senal = (o["senal"]?.jsonPrimitive?.intOrNull ?: 0).coerceIn(-1, 1)
                val conf = (o["confianza"]?.jsonPrimitive?.doubleOrNull ?: 0.65).coerceIn(0.1, 1.0)
                val motivo = o["motivo"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (name.isEmpty()) null else name.lowercase() to Triple(senal, conf, motivo)
            }.toMap()

            batch.map { profile ->
                val hit = byName.entries.firstOrNull { profile.nombre.lowercase().contains(it.key) || it.key.contains(profile.nombre.lowercase()) }?.value
                if (hit != null) {
                    LegendVote(profile.nombre, profile.estilo.label, hit.first, hit.second, hit.third)
                } else {
                    deterministicLegendVote(profile, TechnicalSnapshot("", "USD", 0.0, 0.0, 25.0, 50.0, null, null, 0.0, "", 0.0, 0.0, 0.0, 0.0, 3, "3/5", "", "MANTENER", "Mantener"))
                }
            }
        }.getOrNull()
    }

    private fun deterministicLegendVote(profile: LegendProfile, t: TechnicalSnapshot): LegendVote {
        val (senal, conf, motivo) = when (profile.estilo) {
            CommitteeFilter.VALUE -> when {
                (t.buffettScore == null || t.buffettScore >= 4) && t.rsi14 < 58.0 ->
                    Triple(1, 0.80, "Calidad ${t.buffettLabel} con valuación técnica razonable.")
                t.rsi14 > 72.0 -> Triple(-1, 0.70, "Precio extendido respecto a margen de seguridad.")
                else -> Triple(0, 0.60, "Esperar mejor punto de entrada cerca de soporte.")
            }
            CommitteeFilter.GROWTH -> when {
                t.monthlyReturnPct > 2.0 && t.rsi14 < 70.0 ->
                    Triple(1, 0.78, "Impulso positivo (${String.format("%.1f", t.monthlyReturnPct)}% 30d) en ${t.megatendencia}.")
                t.monthlyReturnPct < -8.0 -> Triple(-1, 0.68, "Debilidad reciente de tendencia.")
                else -> Triple(0, 0.62, "Consolidando tendencia.")
            }
            else -> when {
                t.annualizedVolatilityPct >= 50.0 ->
                    Triple(-1, 0.82, "Volatilidad elevada (${String.format("%.0f", t.annualizedVolatilityPct)}% anual).")
                t.rsi14 in 35.0..60.0 ->
                    Triple(1, 0.72, "Relación riesgo/retorno equilibrada.")
                else -> Triple(0, 0.65, "Mantener tamaño acotado por riesgo.")
            }
        }
        return LegendVote(profile.nombre, profile.estilo.label, senal, conf, motivo)
    }
}
