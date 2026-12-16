package com.cachobursatil.android.domain.engine

import android.content.Context
import com.cachobursatil.android.data.remote.CloudAiClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LegendProfile(
    val id: String,
    val nombre: String,
    val estilo: String, // Valor, Núcleo, Riesgo, Renta Fija, Crecimiento
    val premisas: List<String>
)

@Serializable
data class LegendsPack(
    val version: Int = 1,
    val premisas_globales_5: List<String> = emptyList(),
    val leyendas: List<LegendProfile> = emptyList()
)

class LegendsKnowledgeBase(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val pack: LegendsPack by lazy {
        runCatching {
            val text = context.assets.open("leyendas_reglas.json").bufferedReader().use { it.readText() }
            json.decodeFromString<LegendsPack>(text)
        }.getOrElse { defaultPack() }
    }

    fun globalFivePremises(): List<String> =
        pack.premisas_globales_5.ifEmpty { defaultPack().premisas_globales_5 }

    fun allLegends(): List<LegendProfile> =
        pack.leyendas.ifEmpty { defaultPack().leyendas }

    private fun defaultPack() = LegendsPack(
        premisas_globales_5 = listOf(
            "Calidad y margen de seguridad (Buffett/Graham): comprar valor sólido cerca de soporte.",
            "Núcleo diversificado y bajo costo (Fink/Bogle): sostener índices amplios sin rotar de más.",
            "Equilibrio por horizonte y moneda (Dalio/Marks): adaptar a Corto, Mediano o Largo plazo.",
            "Disciplina en renta fija argentina (Dumrauf/IAMC): TIR real vs. inflación, paridad y vencimiento.",
            "Crecimiento con control de riesgo (Lynch/Soros/Livermore): tendencia confirmada y tope por activo."
        ),
        leyendas = listOf(
            LegendProfile("buffett", "Warren Buffett", "Valor", listOf("Calidad duradera a precio razonable.")),
            LegendProfile("munger", "Charlie Munger", "Valor", listOf("Evitar errores graves y esperar entrada.")),
            LegendProfile("graham", "Benjamin Graham", "Valor", listOf("Exigir margen de seguridad.")),
            LegendProfile("fink", "Larry Fink", "Núcleo", listOf("Núcleo diversificado en ETFs líquidos.")),
            LegendProfile("bogle", "John Bogle", "Núcleo", listOf("Bajos costos y disciplina.")),
            LegendProfile("dalio", "Ray Dalio", "Riesgo", listOf("Diversificación por clase y moneda.")),
            LegendProfile("marks", "Howard Marks", "Riesgo", listOf("Controlar riesgo y comprar bajo par.")),
            LegendProfile("dumrauf", "Guillermo Dumrauf (IAMC)", "Renta Fija", listOf("Evaluar TIR real, paridad y vencimiento.")),
            LegendProfile("lynch", "Peter Lynch", "Crecimiento", listOf("Crecimiento visible a precio justo.")),
            LegendProfile("damodaran", "Aswath Damodaran", "Valor", listOf("Flujo de caja y valuación acorde a tasas de la Fed.")),
            LegendProfile("smith", "Terry Smith", "Crecimiento", listOf("Calidad compuesta, alto retorno sobre capital y resiliencia.")),
            LegendProfile("soros", "George Soros", "Riesgo", listOf("Seguir flujos macro y cortar pérdidas rápido.")),
            LegendProfile("livermore", "Jesse Livermore", "Crecimiento", listOf("Operar a favor de la tendencia principal."))
        )
    )
}

enum class CommitteeFilter(val label: String) {
    TODAS("Todas"),
    VALOR("Valor"),
    CRECIMIENTO("Crecimiento"),
    RIESGO("Riesgo"),
    RENTA_FIJA("Renta Fija")
}

data class LegendVote(
    val id: String,
    val nombre: String,
    val estilo: String,
    val voto: String, // COMPRAR, MANTENER, VENDER
    val motivo: String,
    val premisaAplicada: String
)

data class CommitteeConsensus(
    val comprarCount: Int,
    val mantenerCount: Int,
    val venderCount: Int,
    val votes: List<LegendVote>
)

class CommitteeEngine(
    private val cloudAiClient: CloudAiClient,
    private val kb: LegendsKnowledgeBase
) {
    fun evaluateAllDeterministic(
        ticker: String,
        assetType: String,
        technical: TechnicalSnapshot,
        horizonCode: String,
        fixedIncome: FixedIncomeAssessment?,
        situationBrief: SituationBrief? = null
    ): CommitteeConsensus {
        val isCore = ticker.uppercase() in setOf("SPY", "QQQ", "VOO", "DIA", "IVV")
        val isFi = assetType.uppercase() in setOf("BONO", "LETRA", "ON")

        val votes = kb.allLegends().map { legend ->
            val (voto, motivo) = when (legend.id) {
                "dumrauf" -> if (fixedIncome != null) {
                    when (fixedIncome.signal) {
                        FixedIncomeSignal.OPORTUNIDAD -> "COMPRAR" to "${fixedIncome.veredictoCorto}: ${fixedIncome.tirLabel}."
                        FixedIncomeSignal.ALERTA -> "VENDER" to "${fixedIncome.veredictoCorto}: conviene rotar."
                        FixedIncomeSignal.NEUTRO -> "MANTENER" to "${fixedIncome.veredictoCorto}."
                    }
                } else {
                    "MANTENER" to "Instrumento de renta variable: aplicar control de liquidez en pesos."
                }
                "fink", "bogle" -> when {
                    isCore && technical.rsi14 < 68.0 -> "COMPRAR" to "Activo núcleo diversificado ideal para acumular."
                    horizonCode == "CORTO_PLAZO" && !isFi -> "MANTENER" to "En corto plazo priorizar liquidez y renta fija corta."
                    else -> "MANTENER" to "Complemento táctico: mantener peso moderado junto al núcleo."
                }
                "marks" -> if (fixedIncome != null && (fixedIncome.paridadPct ?: 0.0) >= 104.0) {
                    "VENDER" to "Paridad sobre 104%: riesgo asimétrico en contra."
                } else if (technical.rsi14 <= 38.0) {
                    "COMPRAR" to "Zona castigada cerca del piso técnico."
                } else {
                    "MANTENER" to "Sin margen extremo; cuidar riesgo de caída."
                }
                "damodaran" -> when {
                    isFi && fixedIncome?.signal == FixedIncomeSignal.OPORTUNIDAD -> "COMPRAR" to "Valuación y TIR real compensan el riesgo de tasa."
                    technical.high52w > 0.0 && technical.lastClose <= technical.high52w * 0.78 && situationBrief?.newsBias != "NEGATIVO" ->
                        "COMPRAR" to "Corrección fuerte desde máximo de 52 semanas mejora el margen frente a tasas Fed."
                    technical.rsi14 >= 70.0 || (situationBrief?.geopoliticalRiskHigh == true && technical.trendLabel == "Bajista") ->
                        "VENDER" to "Múltiplo vulnerable ante tasas altas y ruido corporativo/geopolítico."
                    else -> "MANTENER" to "Exigir que los balances justifiquen la valuación con tasas de la Fed restrictivas."
                }
                "smith" -> when {
                    isFi -> "MANTENER" to "Prioriza acciones de calidad compuesta antes que instrumentos de renta fija."
                    technical.trendLabel == "Alcista" && situationBrief?.newsBias != "NEGATIVO" && technical.rsi14 < 65.0 ->
                        "COMPRAR" to "Calidad con tendencia sana y sin deterioro en noticias recientes."
                    situationBrief?.newsBias == "NEGATIVO" && technical.trendLabel == "Bajista" ->
                        "VENDER" to "Presión en noticias corporativas y tendencia débil: cuidar el capital."
                    else -> "MANTENER" to "Sostener solo empresas con márgenes sólidos y no sobrepagar calidad."
                }
                "buffett", "munger", "graham" -> when {
                    isFi && fixedIncome?.signal == FixedIncomeSignal.OPORTUNIDAD -> "COMPRAR" to "Buen margen en tasa real o bajo par."
                    technical.rsi14 <= 40.0 && technical.lastClose >= technical.sma200 * 0.90 -> "COMPRAR" to "Margen de seguridad cerca de soporte con tendencia sana."
                    technical.rsi14 >= 72.0 -> "VENDER" to "Precio exigido en zona de sobrecompra."
                    else -> "MANTENER" to "Esperar mejor margen de seguridad para sumar."
                }
                "lynch", "livermore" -> when {
                    technical.trendLabel == "Alcista" && technical.rsi14 in 42.0..66.0 -> "COMPRAR" to "Tendencia alcista confirmada sin sobrecompra."
                    technical.trendLabel == "Bajista" -> "VENDER" to "Tendencia bajista: esperar reversión confirmada."
                    else -> "MANTENER" to "Tendencia lateral: aguardar quiebre de techo."
                }
                else -> when { // dalio, soros
                    technical.speedometerScore >= 0.25f -> "COMPRAR" to "Señal técnica y flujo favorables respetando tope de 15%."
                    technical.speedometerScore <= -0.25f -> "VENDER" to "Flujo técnico débil: reducir exposición."
                    else -> "MANTENER" to "Mantener diversificación por moneda y plazo."
                }
            }
            LegendVote(
                id = legend.id,
                nombre = legend.nombre,
                estilo = legend.estilo,
                voto = voto,
                motivo = motivo,
                premisaAplicada = legend.premisas.firstOrNull().orEmpty()
            )
        }

        return CommitteeConsensus(
            comprarCount = votes.count { it.voto == "COMPRAR" },
            mantenerCount = votes.count { it.voto == "MANTENER" },
            venderCount = votes.count { it.voto == "VENDER" },
            votes = votes
        )
    }
}
