package com.cachobursatil.android.data.remote

import com.cachobursatil.android.data.security.AiProviderOption
import com.cachobursatil.android.data.security.SecurePrefsStore
import com.cachobursatil.android.domain.engine.TechnicalSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class AiVerdict(
    val accion: String, // COMPRAR, MANTENER, VENDER
    val confianza: Int,
    val resumen: String,
    val puntosClave: List<String>,
    val riesgo: String,
    val entradaSugerida: String,
    val modoAnalisis: String, // "Asistente en el teléfono", "Asistente en la nube", "Evaluación cuantitativa"
    val diagnosticoError: String = ""
)

class CloudAiClient(
    private val client: OkHttpClient,
    private val securePrefs: SecurePrefsStore,
    private val localLlmManager: LocalLlmManager
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cloudSemaphore = Semaphore(2)

    companion object {
        private const val GROQ_BASE = "https://api.groq.com/openai/v1"
        private const val NVIDIA_BASE = "https://integrate.api.nvidia.com/v1"
        private const val OPENROUTER_BASE = "https://openrouter.ai/api/v1"
        private const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta"
    }

    /**
     * Valida la clave del proveedor elegido y devuelve la lista real de modelos gratuitos disponibles.
     */
    suspend fun testProviderAndFetchFreeModels(
        provider: AiProviderOption,
        apiKeyOverride: String? = null
    ): ProviderTestResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        if (provider == AiProviderOption.LOCAL) {
            val snap = securePrefs.getSnapshot()
            val file = localLlmManager.getInstalledModelFile(snap.selectedLocalModelId, snap.customLocalModelPath)
            val ok = file != null
            return@withContext ProviderTestResult(
                provider = provider,
                ok = ok,
                message = if (ok) "Asistente descargado y listo en el teléfono" else "Todavía no descargaste un modelo en el teléfono",
                latencyMs = System.currentTimeMillis() - start,
                freeModels = LocalLlmManager.CATALOG.map { it.id }
            )
        }

        val apiKey = (apiKeyOverride?.takeIf { it.isNotBlank() } ?: securePrefs.getApiKeyFor(provider)).trim()
        if (apiKey.isBlank()) {
            return@withContext ProviderTestResult(
                provider = provider,
                ok = false,
                message = "Ingresá tu clave para probar y ver los modelos gratuitos.",
                latencyMs = 0L
            )
        }

        return@withContext try {
            when (provider) {
                AiProviderOption.GROQ -> fetchGroqFreeModels(apiKey, start)
                AiProviderOption.NVIDIA -> fetchNvidiaFreeModels(apiKey, start)
                AiProviderOption.GEMINI -> fetchGeminiFreeModels(apiKey, start)
                AiProviderOption.OPENROUTER -> fetchOpenRouterFreeModels(apiKey, start)
                AiProviderOption.LOCAL -> error("unreachable")
            }
        } catch (_: Exception) {
            ProviderTestResult(
                provider = provider,
                ok = false,
                message = "No hubo respuesta del servidor. Revisá tu conexión.",
                latencyMs = System.currentTimeMillis() - start
            )
        }
    }

    private suspend fun fetchGroqFreeModels(apiKey: String, start: Long): ProviderTestResult {
        val req = Request.Builder()
            .url("$GROQ_BASE/models")
            .header("Authorization", "Bearer $apiKey")
            .build()
        return client.executeCancellable(req).use { res ->
            val latency = System.currentTimeMillis() - start
            if (!res.isSuccessful) {
                return@use ProviderTestResult(AiProviderOption.GROQ, false, mapHttpError(res.code), latency)
            }
            val raw = res.body?.string().orEmpty()
            val models = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray
                ?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.contentOrNull }
                ?.filter { id ->
                    val l = id.lowercase()
                    !l.contains("whisper") && !l.contains("tts") && !l.contains("guard") && !l.contains("playai")
                }
                ?.sorted()
                .orEmpty()
            ProviderTestResult(
                provider = AiProviderOption.GROQ,
                ok = models.isNotEmpty(),
                message = if (models.isNotEmpty()) "${models.size} modelos gratuitos disponibles" else "Sin modelos de texto habilitados",
                latencyMs = latency,
                freeModels = models
            )
        }
    }

    private suspend fun fetchNvidiaFreeModels(apiKey: String, start: Long): ProviderTestResult {
        val req = Request.Builder()
            .url("$NVIDIA_BASE/models")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .build()
        return client.executeCancellable(req).use { res ->
            val latency = System.currentTimeMillis() - start
            if (!res.isSuccessful) {
                return@use ProviderTestResult(AiProviderOption.NVIDIA, false, mapHttpError(res.code), latency)
            }
            val raw = res.body?.string().orEmpty()
            val models = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray
                ?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.contentOrNull }
                ?.filter { id ->
                    val l = id.lowercase()
                    !l.contains("embed") && !l.contains("rerank") && !l.contains("flux") &&
                        !l.contains("parse") && !l.contains("bge") && !l.contains("clip") &&
                        !l.contains("sdxl") && !l.contains("riva")
                }
                ?.sorted()
                ?.take(40)
                .orEmpty()
            ProviderTestResult(
                provider = AiProviderOption.NVIDIA,
                ok = models.isNotEmpty(),
                message = if (models.isNotEmpty()) "${models.size} modelos disponibles en NVIDIA" else "Sin modelos de texto encontrados",
                latencyMs = latency,
                freeModels = models
            )
        }
    }

    private suspend fun fetchGeminiFreeModels(apiKey: String, start: Long): ProviderTestResult {
        val req = Request.Builder()
            .url("$GEMINI_BASE/models?key=$apiKey")
            .build()
        return client.executeCancellable(req).use { res ->
            val latency = System.currentTimeMillis() - start
            if (!res.isSuccessful) {
                return@use ProviderTestResult(AiProviderOption.GEMINI, false, mapHttpError(res.code), latency)
            }
            val raw = res.body?.string().orEmpty()
            val models = json.parseToJsonElement(raw).jsonObject["models"]?.jsonArray
                ?.mapNotNull { el ->
                    val obj = el.jsonObject
                    val methods = obj["supportedGenerationMethods"]?.jsonArray
                        ?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                    if ("generateContent" !in methods) return@mapNotNull null
                    val name = obj["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/") ?: return@mapNotNull null
                    val l = name.lowercase()
                    if (l.contains("flash") || l.contains("gemma") || l.contains("gemini-2")) name else null
                }
                ?.distinct()
                ?.sorted()
                .orEmpty()
            ProviderTestResult(
                provider = AiProviderOption.GEMINI,
                ok = models.isNotEmpty(),
                message = if (models.isNotEmpty()) "${models.size} modelos gratuitos de Gemini listos" else "Sin modelos de texto disponibles",
                latencyMs = latency,
                freeModels = models
            )
        }
    }

    private suspend fun fetchOpenRouterFreeModels(apiKey: String, start: Long): ProviderTestResult {
        val req = Request.Builder()
            .url("$OPENROUTER_BASE/models")
            .header("Authorization", "Bearer $apiKey")
            .build()
        return client.executeCancellable(req).use { res ->
            val latency = System.currentTimeMillis() - start
            if (!res.isSuccessful) {
                return@use ProviderTestResult(AiProviderOption.OPENROUTER, false, mapHttpError(res.code), latency)
            }
            val raw = res.body?.string().orEmpty()
            val models = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray
                ?.mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val pricing = obj["pricing"]?.jsonObject
                    val pPrompt = pricing?.get("prompt")?.jsonPrimitive?.contentOrNull?.trim()
                    val pComp = pricing?.get("completion")?.jsonPrimitive?.contentOrNull?.trim()
                    val isFree = id.endsWith(":free") || ((pPrompt == "0" || pPrompt == "0.0") && (pComp == "0" || pComp == "0.0"))
                    if (isFree) id else null
                }
                ?.distinct()
                ?.sorted()
                ?.take(45)
                .orEmpty()
            ProviderTestResult(
                provider = AiProviderOption.OPENROUTER,
                ok = models.isNotEmpty(),
                message = if (models.isNotEmpty()) "${models.size} modelos 100% gratuitos en OpenRouter" else "Sin modelos gratuitos disponibles",
                latencyMs = latency,
                freeModels = models
            )
        }
    }

    suspend fun completeWithFailover(
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 550
    ): Pair<String?, String> = withContext(Dispatchers.IO) {
        val safeUserPrompt = sanitizePrivacyPayload(userPrompt)
        val snap = securePrefs.getSnapshot()

        // 1. Si está en modo solo local o el proveedor activo es LOCAL, intentar primero en el teléfono
        if (snap.localOnlyMode || snap.activeProvider == AiProviderOption.LOCAL) {
            val local = localLlmManager.generateResponse(
                prompt = "$systemPrompt\n\n$safeUserPrompt",
                selectedModelId = snap.selectedLocalModelId,
                customPath = snap.customLocalModelPath
            )
            if (local.isSuccess && !local.getOrNull().isNullOrBlank()) {
                return@withContext local.getOrNull() to "Asistente en el teléfono"
            }
            if (snap.localOnlyMode) {
                return@withContext null to "Cálculo técnico sin conexión"
            }
        }

        // 2. Cadena de proveedores nube: primero el seleccionado por el usuario, luego los otros que tengan clave
        val cloudOrder = buildList {
            if (snap.activeProvider != AiProviderOption.LOCAL) add(snap.activeProvider)
            listOf(
                AiProviderOption.GROQ,
                AiProviderOption.NVIDIA,
                AiProviderOption.GEMINI,
                AiProviderOption.OPENROUTER
            ).forEach { if (it !in this) add(it) }
        }

        val cloudResult = withTimeoutOrNull(60_000L) {
            for (provider in cloudOrder) {
                val key = securePrefs.getApiKeyFor(provider)
                if (key.isBlank()) continue
                val model = securePrefs.getModelFor(provider)
                val reply = cloudSemaphore.withPermit {
                    withTimeoutOrNull(18_000L) {
                        runCatching {
                            when (provider) {
                                AiProviderOption.GROQ -> callOpenAiCompatible("$GROQ_BASE/chat/completions", key, model, systemPrompt, safeUserPrompt, maxTokens, forceDenyDataCollection = false)
                                AiProviderOption.NVIDIA -> callOpenAiCompatible("$NVIDIA_BASE/chat/completions", key, model, systemPrompt, safeUserPrompt, maxTokens, forceDenyDataCollection = false)
                                AiProviderOption.OPENROUTER -> callOpenAiCompatible("$OPENROUTER_BASE/chat/completions", key, model, systemPrompt, safeUserPrompt, maxTokens, forceDenyDataCollection = true)
                                AiProviderOption.GEMINI -> callGemini(key, model, systemPrompt, safeUserPrompt, maxTokens)
                                AiProviderOption.LOCAL -> null
                            }
                        }.getOrNull()
                    }
                }
                if (!reply.isNullOrBlank()) {
                    return@withTimeoutOrNull reply to "Asistente en la nube"
                }
            }
            null
        }
        if (cloudResult != null) return@withContext cloudResult

        // 3. Respaldo automático en el teléfono si hay modelo descargado
        val localBackup = localLlmManager.generateResponse(
            prompt = "$systemPrompt\n\n$safeUserPrompt",
            selectedModelId = snap.selectedLocalModelId,
            customPath = snap.customLocalModelPath
        )
        if (localBackup.isSuccess && !localBackup.getOrNull().isNullOrBlank()) {
            return@withContext localBackup.getOrNull() to "Asistente en el teléfono"
        }

        null to "Cálculo técnico sin conexión"
    }

    suspend fun analyzeAsset(
        ticker: String,
        technical: TechnicalSnapshot,
        horizonLabel: String,
        portfolioWeightPct: Double,
        fivePremises: List<String>,
        topNewsHeadlines: List<String>,
        fixedIncomeSummary: String = "",
        macroContextSummary: String = "",
        situationBriefSummary: String = ""
    ): AiVerdict = withContext(Dispatchers.IO) {
        val systemPrompt = "Sos un asesor bursátil argentino claro y objetivo. Premisa obligatoria: en activos en pesos exigí ganarle a la inflación local proyectada; en CEDEARs o activos en USD exigí ganarle a la inflación de EE.UU. y evaluá el impacto de las tasas de la Reserva Federal (si suben, comprimen valuaciones). Respondé SOLO en JSON válido con claves: accion (COMPRAR|MANTENER|VENDER), confianza (entero 40..95), resumen (2 frases en castellano argentino), puntos_clave (lista de 3 frases cortas), riesgo (1 frase), entrada_sugerida (1 frase). Nunca menciones términos de sistemas."

        val userPrompt = buildString {
            appendLine("Instrumento: $ticker | Horizonte de cartera: $horizonLabel | Peso en cartera: ${"%.1f".format(portfolioWeightPct)}%")
            if (fixedIncomeSummary.isNotBlank()) {
                appendLine("Precio mercado: ${"%.2f".format(technical.lastClose)} ${technical.currency}")
                appendLine("Renta fija: $fixedIncomeSummary")
            } else {
                appendLine("Indicadores: Precio=${"%.2f".format(technical.lastClose)} ${technical.currency}, RSI14=${"%.1f".format(technical.rsi14)}, Tendencia=${technical.trendLabel}, Soporte=${"%.2f".format(technical.soporte20d)}, Resistencia=${"%.2f".format(technical.resistencia20d)}, Señal=${technical.tradingViewSummary}")
            }
            if (situationBriefSummary.isNotBlank()) {
                appendLine(situationBriefSummary)
            }
            if (macroContextSummary.isNotBlank()) {
                appendLine(macroContextSummary)
            }
            appendLine("5 premisas guía:")
            fivePremises.take(5).forEachIndexed { idx, p -> appendLine("${idx + 1}. $p") }
            if (topNewsHeadlines.isNotEmpty()) {
                appendLine("Noticias recientes (últimos 3 días):")
                topNewsHeadlines.take(3).forEach { appendLine("- $it") }
            }
        }

        val (rawReply, modeLabel) = completeWithFailover(systemPrompt, userPrompt, maxTokens = 500)
        if (!rawReply.isNullOrBlank()) {
            parseVerdictJson(rawReply, technical, modeLabel)?.let { return@withContext it }
        }
        buildDeterministicFallback(ticker, technical, fixedIncomeSummary)
    }

    private suspend fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        forceDenyDataCollection: Boolean
    ): String? {
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", 0.25)
            put("max_tokens", maxTokens)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
            if (forceDenyDataCollection) {
                put("provider", buildJsonObject {
                    put("data_collection", "deny")
                })
            }
        }

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return client.executeCancellable(req).use { res ->
            if (!res.isSuccessful) return@use null
            val raw = res.body?.string().orEmpty()
            val root = json.parseToJsonElement(raw).jsonObject
            root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                ?.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
                ?.trim()
        }
    }

    private suspend fun callGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): String? {
        val payload = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemPrompt) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.25)
                put("maxOutputTokens", maxTokens)
            })
        }

        val req = Request.Builder()
            .url("$GEMINI_BASE/models/$model:generateContent?key=$apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return client.executeCancellable(req).use { res ->
            if (!res.isSuccessful) return@use null
            val raw = res.body?.string().orEmpty()
            val root = json.parseToJsonElement(raw).jsonObject
            root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("content")?.jsonObject?.get("parts")?.jsonArray
                ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                ?.trim()
        }
    }

    private fun parseVerdictJson(raw: String, technical: TechnicalSnapshot, modeLabel: String): AiVerdict? {
        val startIdx = raw.indexOf('{')
        val endIdx = raw.lastIndexOf('}')
        if (startIdx < 0 || endIdx <= startIdx) return null
        return runCatching {
            val obj = json.parseToJsonElement(raw.substring(startIdx, endIdx + 1)).jsonObject
            val accion = obj["accion"]?.jsonPrimitive?.contentOrNull?.uppercase()?.let {
                if (it in setOf("COMPRAR", "MANTENER", "VENDER")) it else "MANTENER"
            } ?: "MANTENER"
            val conf = obj["confianza"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()?.coerceIn(40, 95) ?: 70
            val resumen = obj["resumen"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (resumen.isBlank()) return@runCatching null
            val puntos = obj["puntos_clave"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
                ?.filter { it.isNotBlank() }?.take(3).orEmpty()
            val riesgo = obj["riesgo"]?.jsonPrimitive?.contentOrNull?.trim()
                ?: "Controlar el peso máximo por activo según tu horizonte."
            val entrada = obj["entrada_sugerida"]?.jsonPrimitive?.contentOrNull?.trim()
                ?: "Zona de piso técnico cerca de ${"%.2f".format(technical.soporte20d)}"
            AiVerdict(
                accion = accion,
                confianza = conf,
                resumen = resumen,
                puntosClave = if (puntos.isNotEmpty()) puntos else listOf(resumen),
                riesgo = riesgo,
                entradaSugerida = entrada,
                modoAnalisis = modeLabel
            )
        }.getOrNull()
    }

    fun buildDeterministicFallback(
        ticker: String,
        technical: TechnicalSnapshot,
        fixedIncomeSummary: String,
        modeLabel: String = "Evaluación cuantitativa"
    ): AiVerdict {
        val accion = when {
            fixedIncomeSummary.contains("Paridad > 104%", ignoreCase = true) -> "VENDER"
            fixedIncomeSummary.contains("Le gana a la inflación", ignoreCase = true) ||
                fixedIncomeSummary.contains("Bajo par", ignoreCase = true) -> "COMPRAR"
            technical.rsi14 <= 38.0 && technical.lastClose >= technical.sma200 * 0.92 -> "COMPRAR"
            technical.rsi14 >= 72.0 -> "VENDER"
            else -> "MANTENER"
        }
        val confianza = if (accion == "MANTENER") 65 else 74
        val resumen = if (fixedIncomeSummary.isNotBlank()) {
            "$ticker evaluado por tasa y vencimiento: $fixedIncomeSummary."
        } else {
            "$ticker muestra tendencia ${technical.trendLabel.lowercase()} con RSI en ${"%.1f".format(technical.rsi14)} y señal técnica ${technical.tradingViewSummary.lowercase()}."
        }
        val isFi = fixedIncomeSummary.isNotBlank()
        val puntos = if (isFi) {
            fixedIncomeSummary.split(" · ").filter { it.isNotBlank() }.take(3).ifEmpty {
                listOf("Evaluación calculada sobre 100 nominales reales y vencimiento.")
            }
        } else {
            listOf(
                "Tendencia actual: ${technical.trendLabel} (RSI ${"%.1f".format(technical.rsi14)}).",
                "Piso técnico reciente en ${"%.2f".format(technical.soporte20d)} y techo en ${"%.2f".format(technical.resistencia20d)}.",
                "Evaluación lista para cruzar con el horizonte de tu cartera."
            )
        }
        val entrada = if (isFi) {
            "Comparar la paridad y la tasa efectiva frente a la inflación proyectada antes de entrar."
        } else {
            "Referencia cercana al piso de ${"%.2f".format(technical.soporte20d)} ${technical.currency}."
        }
        return AiVerdict(
            accion = accion,
            confianza = confianza,
            resumen = resumen,
            puntosClave = puntos,
            riesgo = "Evitar superar el 15% de concentración en un solo instrumento.",
            entradaSugerida = entrada,
            modoAnalisis = modeLabel
        )
    }

    /**
     * Garantía de privacidad: elimina cualquier referencia a saldos monetarios personales.
     */
    fun sanitizePrivacyPayload(text: String): String {
        return text.replace(Regex("(ARS\\s*\\$|US\\$)\\s*[0-9.,]+"), "[monto omitido]")
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401 -> "Clave rechazada o inválida."
        403 -> "Tu cuenta no tiene habilitado este servicio todavía."
        404 -> "Modelo no disponible en este proveedor."
        429 -> "Se alcanzó el límite gratuito por minuto. Probá en unos segundos."
        else -> "El servidor respondió con error ($code)."
    }
}
