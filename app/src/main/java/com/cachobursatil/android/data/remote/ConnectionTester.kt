package com.cachobursatil.android.data.remote

import com.cachobursatil.android.data.security.AiProviderOption
import com.cachobursatil.android.data.security.SecurePrefsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ConnectionTester(
    private val client: OkHttpClient,
    private val securePrefs: SecurePrefsStore,
    private val localLlmManager: LocalLlmManager
) {
    suspend fun runAll(cloudAiClient: CloudAiClient): List<ConnectionCheckResult> = withContext(Dispatchers.IO) {
        coroutineScope {
            val d1 = async { checkGet("Cotizaciones (Data912)", "https://data912.com/live/arg_cedears") }
            val d2 = async { checkBymaCauciones() }
            val d3 = async { checkGet("Dólar MEP (DolarApi)", "https://dolarapi.com/v1/dolares/bolsa") }
            val d4 = async { checkActiveCloud(cloudAiClient) }
            val d5 = async { checkLocalModel() }
            listOf(d1.await(), d2.await(), d3.await(), d4.await(), d5.await())
        }
    }

    private suspend fun checkGet(name: String, url: String): ConnectionCheckResult {
        val start = System.currentTimeMillis()
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "CachoBursatilAndroid/4.0").build()
            client.executeCancellable(req).use { res ->
                val ms = System.currentTimeMillis() - start
                if (res.isSuccessful) {
                    ConnectionCheckResult(name, true, ms, "Conectado en línea")
                } else {
                    ConnectionCheckResult(name, false, ms, "Sin respuesta del mercado", "Reintentar en unos segundos", "RETRY")
                }
            }
        }.getOrElse {
            ConnectionCheckResult(name, false, System.currentTimeMillis() - start, "Sin conexión a internet", "Revisá tu Wi-Fi o datos móviles", "RETRY")
        }
    }

    private suspend fun checkBymaCauciones(): ConnectionCheckResult {
        val start = System.currentTimeMillis()
        return runCatching {
            val body = """{"excludeZeroPxAndQty":true}""".toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("https://open.bymadata.com.ar/vanoms-be-core/rest/api/bymadata/free/cauciones")
                .post(body)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .build()
            client.executeCancellable(req).use { res ->
                val ms = System.currentTimeMillis() - start
                if (res.isSuccessful) {
                    ConnectionCheckResult("Cauciones en vivo (BYMA)", true, ms, "Conectado con BYMA")
                } else {
                    ConnectionCheckResult("Cauciones en vivo (BYMA)", false, ms, "BYMA no respondió", "Reintentar en horario de rueda", "RETRY")
                }
            }
        }.getOrElse {
            ConnectionCheckResult("Cauciones en vivo (BYMA)", false, System.currentTimeMillis() - start, "Sin respuesta de BYMA", "Revisá tu conexión", "RETRY")
        }
    }

    private suspend fun checkActiveCloud(cloudAiClient: CloudAiClient): ConnectionCheckResult {
        val snap = securePrefs.getSnapshot()
        val provider = if (snap.activeProvider == AiProviderOption.LOCAL) AiProviderOption.GROQ else snap.activeProvider
        val key = securePrefs.getApiKeyFor(provider)
        if (key.isBlank()) {
            return ConnectionCheckResult(
                service = "Asistente en la nube (${provider.name})",
                ok = false,
                latencyMs = 0L,
                detail = "Sin clave cargada",
                actionHint = "Pegá tu clave gratuita arriba para activarlo",
                actionType = "KEY"
            )
        }
        val test = cloudAiClient.testProviderAndFetchFreeModels(provider, key)
        return ConnectionCheckResult(
            service = "Asistente en la nube (${provider.name})",
            ok = test.ok,
            latencyMs = test.latencyMs,
            detail = test.message,
            actionHint = if (test.ok) "" else "Revisá tu clave o elegí otro modelo gratuito",
            actionType = if (test.ok) "NONE" else "KEY"
        )
    }

    private fun checkLocalModel(): ConnectionCheckResult {
        val snap = securePrefs.getSnapshot()
        val file = localLlmManager.getInstalledModelFile(snap.selectedLocalModelId, snap.customLocalModelPath)
        return if (file != null) {
            val mb = (file.length() / (1024L * 1024L)).toInt()
            ConnectionCheckResult("Asistente en el teléfono", true, 0L, "Listo sin conexión ($mb MB)")
        } else {
            ConnectionCheckResult(
                service = "Asistente en el teléfono",
                ok = false,
                latencyMs = 0L,
                detail = "No descargado todavía",
                actionHint = "Podés descargar un modelo liviano arriba",
                actionType = "DOWNLOAD"
            )
        }
    }
}
