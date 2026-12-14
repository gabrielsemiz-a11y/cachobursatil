package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class ConnectionCheckResult(
    val service: String,
    val ok: Boolean,
    val latencyMs: Long,
    val detail: String
)

class ConnectionTester(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val cloudSemaphore = Semaphore(3)

    suspend fun testData912(): ConnectionCheckResult = withContext(Dispatchers.IO) {
        timedCheck("Mercado (Data912)") {
            val req = Request.Builder().url("https://data912.com/live/arg_cedears").build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) true to "Cotizaciones en línea" else false to "HTTP ${res.code}"
            }
        }
    }

    suspend fun testDolarApi(): ConnectionCheckResult = withContext(Dispatchers.IO) {
        timedCheck("Dólar MEP (DolarApi)") {
            val req = Request.Builder().url("https://dolarapi.com/v1/dolares/bolsa").build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) true to "MEP disponible" else false to "HTTP ${res.code}"
            }
        }
    }

    suspend fun testGroq(apiKey: String, model: String): ConnectionCheckResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext ConnectionCheckResult("Groq Cloud", false, 0, "Sin clave configurada")
        }
        timedCheck("Groq Cloud") {
            val payload = """
                {
                  "model": "$model",
                  "messages": [{"role": "user", "content": "OK"}],
                  "max_completion_tokens": 16,
                  "temperature": 0.0
                }
            """.trimIndent()
            val req = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .post(payload.toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) true to "Modelo $model activo" else false to "HTTP ${res.code}"
            }
        }
    }

    suspend fun testOpenRouter(
        apiKey: String,
        model: String,
        denyDataCollection: Boolean
    ): ConnectionCheckResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext ConnectionCheckResult("OpenRouter", false, 0, "Sin clave configurada")
        }
        timedCheck("OpenRouter") {
            val providerClause = if (denyDataCollection) {
                """, "provider": {"data_collection": "deny"}"""
            } else {
                ""
            }
            val payload = """
                {
                  "model": "$model",
                  "messages": [{"role": "user", "content": "OK"}],
                  "max_tokens": 16,
                  "temperature": 0.0$providerClause
                }
            """.trimIndent()
            val req = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("HTTP-Referer", "https://cachobursatil.local")
                .header("X-Title", "Cacho Bursatil Android")
                .post(payload.toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) true to "Respaldo $model activo" else false to "HTTP ${res.code}"
            }
        }
    }

    private fun timedCheck(
        name: String,
        block: () -> Pair<Boolean, String>
    ): ConnectionCheckResult {
        val start = System.currentTimeMillis()
        return try {
            val (ok, detail) = block()
            ConnectionCheckResult(name, ok, System.currentTimeMillis() - start, detail)
        } catch (e: Exception) {
            ConnectionCheckResult(
                name,
                false,
                System.currentTimeMillis() - start,
                e.message?.take(80) ?: "Error de red"
            )
        }
    }
}
