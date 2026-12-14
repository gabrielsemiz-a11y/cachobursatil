package com.cachobursatil.android.data.remote

import com.cachobursatil.android.data.security.AnalysisDepth
import com.cachobursatil.android.data.security.EvaluationCriteriaConfig
import com.cachobursatil.android.domain.engine.TechnicalSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AssetAnalysisVerdict(
    val ticker: String,
    val accion: String,
    val riesgo: String,
    val confianzaPct: Int,
    val resumenEjecutivo: String,
    val puntosClave: List<String>,
    val entradaSugerida: String,
    val modoAnalisis: String
)

class CloudAiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun analyzeAsset(
        ticker: String,
        technical: TechnicalSnapshot,
        portfolioWeightPct: Double?,
        criteria: EvaluationCriteriaConfig,
        depth: AnalysisDepth,
        groqKey: String,
        groqModel: String,
        openRouterKey: String,
        nemotronModel: String,
        denyDataCollection: Boolean,
        localOnlyMode: Boolean
    ): AssetAnalysisVerdict = withContext(Dispatchers.IO) {
        if (localOnlyMode) {
            return@withContext buildDeterministicFallback(
                ticker = ticker,
                technical = technical,
                modo = "Modo Privacidad Local (reglas cuantitativas)"
            )
        }

        val prompt = buildPrivacySafePrompt(
            ticker = ticker,
            technical = technical,
            portfolioWeightPct = portfolioWeightPct,
            criteria = criteria,
            depth = depth
        )

        var lastError: String? = null

        if (groqKey.isNotBlank()) {
            val groqRaw = runCatching {
                callGroq(
                    apiKey = groqKey,
                    model = groqModel,
                    prompt = prompt,
                    maxCompletionTokens = depth.maxTokens
                )
            }.onFailure { lastError = it.message }.getOrNull()

            if (!groqRaw.isNullOrBlank()) {
                parseVerdict(ticker, groqRaw, "Análisis en la nube")?.let { return@withContext it }
            }
        }

        if (openRouterKey.isNotBlank()) {
            val orRaw = runCatching {
                callOpenRouter(
                    apiKey = openRouterKey,
                    model = nemotronModel,
                    prompt = prompt,
                    maxTokens = depth.maxTokens,
                    denyDataCollection = denyDataCollection
                )
            }.onFailure { lastError = it.message }.getOrNull()

            if (!orRaw.isNullOrBlank()) {
                parseVerdict(ticker, orRaw, "Análisis de respaldo en la nube")?.let { return@withContext it }
            }
        }

        buildDeterministicFallback(
            ticker = ticker,
            technical = technical,
            modo = if (lastError != null) "Cálculo local (sin conexión externa)" else "Cálculo cuantitativo local"
        )
    }

    private fun buildPrivacySafePrompt(
        ticker: String,
        technical: TechnicalSnapshot,
        portfolioWeightPct: Double?,
        criteria: EvaluationCriteriaConfig,
        depth: AnalysisDepth
    ): String {
        val activeCriteria = buildList {
            if (criteria.buffett) add("Calidad y valor (Warren Buffett)")
            if (criteria.fink) add("Megatendencias y núcleo (Larry Fink)")
            if (criteria.dumraufIamc) add("Renta fija, TIR y paridad (Dumrauf/IAMC)")
            if (criteria.grahamBogleDalio) add("Margen de seguridad y diversificación (Graham/Bogle/Dalio)")
            if (criteria.tecnicoTradingView) add("Análisis técnico y soportes (RSI/SMA/MACD)")
            if (criteria.noticiasRecientes3d) add("Contexto de mercado reciente")
        }.joinToString(", ")

        val weightNote = if (portfolioWeightPct != null && portfolioWeightPct > 0.0) {
            "Peso relativo actual en cartera: ${String.format("%.1f", portfolioWeightPct)}% (sin montos)."
        } else {
            "Activo actualmente fuera de cartera."
        }

        return buildString {
            appendLine("Sos un asesor financiero profesional argentino. Respondé SOLO con un objeto JSON válido.")
            appendLine("Activo: $ticker (${technical.currencyResolved})")
            appendLine("Último precio: ${String.format("%.2f", technical.lastClose)}")
            appendLine("Variación 30 días: ${String.format("%.2f", technical.monthlyReturnPct)}%")
            appendLine("RSI(14): ${String.format("%.1f", technical.rsi14)}")
            appendLine("SMA50: ${technical.sma50?.let { String.format("%.2f", it) } ?: "N/D"} | SMA200: ${technical.sma200?.let { String.format("%.2f", it) } ?: "N/D"}")
            appendLine("Soporte 20d: ${String.format("%.2f", technical.soporte20d)} | Resistencia 20d: ${String.format("%.2f", technical.resistencia20d)}")
            appendLine("Rango 52s: ${String.format("%.2f", technical.low52w)} - ${String.format("%.2f", technical.high52w)}")
            appendLine("Puntaje Buffett: ${technical.buffettLabel} | Megatendencia Fink: ${technical.megatendencia}")
            appendLine("Señal técnica compuesta: ${technical.gaugeLabel}")
            appendLine(weightNote)
            appendLine("Criterios activos: $activeCriteria")
            appendLine("Profundidad solicitada: ${depth.label}")
            appendLine("Devolvé JSON exacto con claves: accion (COMPRAR|MANTENER|VENDER), riesgo (BAJO|MEDIO|ALTO), confianza_pct (0-100), resumen_ejecutivo (2-3 oraciones claras en castellano), puntos_clave (lista de 3 strings cortos), entrada_sugerida (texto corto).")
        }
    }

    private suspend fun callGroq(
        apiKey: String,
        model: String,
        prompt: String,
        maxCompletionTokens: Int
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("max_completion_tokens", maxCompletionTokens)
            put("temperature", 0.15)
        }.toString()

        val req = Request.Builder()
            .url("https://api.groq.com/openai/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .post(payload.toRequestBody(jsonMedia))
            .build()

        val body = executeCancellable(req)
        return extractChatContent(body)
    }

    private suspend fun callOpenRouter(
        apiKey: String,
        model: String,
        prompt: String,
        maxTokens: Int,
        denyDataCollection: Boolean
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("max_tokens", maxTokens)
            put("temperature", 0.15)
            if (denyDataCollection) {
                put("provider", buildJsonObject {
                    put("data_collection", "deny")
                })
            }
        }.toString()

        val req = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("HTTP-Referer", "https://cachobursatil.local")
            .header("X-Title", "Cacho Bursatil Android")
            .post(payload.toRequestBody(jsonMedia))
            .build()

        val body = executeCancellable(req)
        return extractChatContent(body)
    }

    private suspend fun executeCancellable(request: Request): String =
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        if (!res.isSuccessful) {
                            if (cont.isActive) {
                                cont.resumeWithException(IllegalStateException("HTTP ${res.code}"))
                            }
                            return
                        }
                        val txt = res.body?.string().orEmpty()
                        if (cont.isActive) cont.resume(txt)
                    }
                }
            })
        }

    private fun extractChatContent(rawBody: String): String {
        val root = json.parseToJsonElement(rawBody).jsonObject
        val msg = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject
        val content = msg?.get("content")?.jsonPrimitive?.contentOrNull.orEmpty()
        return content.replace(Regex("""<think>[\s\S]*?</think>"""), "").trim()
    }

    private fun parseVerdict(ticker: String, rawText: String, modo: String): AssetAnalysisVerdict? {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val obj: JsonObject = json.parseToJsonElement(rawText.substring(start, end + 1)).jsonObject
            val accion = obj["accion"]?.jsonPrimitive?.contentOrNull?.uppercase()?.let {
                when {
                    it.contains("COMPR") -> "COMPRAR"
                    it.contains("VEND") -> "VENDER"
                    else -> "MANTENER"
                }
            } ?: "MANTENER"
            val riesgo = obj["riesgo"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "MEDIO"
            val conf = (obj["confianza_pct"]?.jsonPrimitive?.intOrNull ?: 70).coerceIn(10, 99)
            val resumen = obj["resumen_ejecutivo"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() } ?: "Evaluación completada sobre indicadores técnicos vigentes."
            val puntos = obj["puntos_clave"]?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                ?.filter { it.isNotBlank() }
                ?.take(4)
                ?: emptyList()
            val entrada = obj["entrada_sugerida"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() } ?: "Esperar confirmación cerca de soporte"

            AssetAnalysisVerdict(
                ticker = ticker,
                accion = accion,
                riesgo = riesgo,
                confianzaPct = conf,
                resumenEjecutivo = resumen,
                puntosClave = puntos,
                entradaSugerida = entrada,
                modoAnalisis = modo
            )
        }.getOrNull()
    }

    private fun buildDeterministicFallback(
        ticker: String,
        technical: TechnicalSnapshot,
        modo: String
    ): AssetAnalysisVerdict {
        val accion = when {
            technical.rsi14 <= 38.0 -> "COMPRAR"
            technical.rsi14 >= 72.0 -> "VENDER"
            technical.sma50 != null && technical.lastClose > technical.sma50 -> "COMPRAR"
            else -> "MANTENER"
        }
        val riesgo = when {
            technical.rsi14 >= 72.0 -> "ALTO"
            technical.rsi14 <= 35.0 -> "MEDIO"
            else -> "MEDIO"
        }
        return AssetAnalysisVerdict(
            ticker = ticker,
            accion = accion,
            riesgo = riesgo,
            confianzaPct = 68,
            resumenEjecutivo = "Señal técnica ${technical.gaugeLabel} con RSI en ${String.format("%.1f", technical.rsi14)} y rendimiento de 30 días de ${String.format("%.1f", technical.monthlyReturnPct)}%. Soporte cercano en ${String.format("%.2f", technical.soporte20d)}.",
            puntosClave = listOf(
                "Calidad fundamental: ${technical.buffettLabel}",
                "Temática: ${technical.megatendencia}",
                "Zona de soporte 20d: ${String.format("%.2f", technical.soporte20d)}"
            ),
            entradaSugerida = "Zona cercana a ${String.format("%.2f", technical.soporte20d)}",
            modoAnalisis = modo
        )
    }
}
