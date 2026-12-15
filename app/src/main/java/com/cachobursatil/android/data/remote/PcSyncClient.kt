package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

class PcSyncClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun isPrivateLanUrl(url: String): Boolean {
        val parsed = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = parsed.host?.lowercase() ?: return false
        if (host == "localhost" || host == "127.0.0.1") return true
        if (host.startsWith("192.168.") || host.startsWith("10.")) return true
        if (host.startsWith("172.")) {
            val second = host.split('.').getOrNull(1)?.toIntOrNull() ?: return false
            return second in 16..31
        }
        return false
    }

    suspend fun ping(rawUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isBlank()) return@withContext false to "Ingresá la dirección de tu PC en el mismo Wi-Fi."
        if (!isPrivateLanUrl(clean)) {
            return@withContext false to "Por seguridad solo se permiten direcciones privadas de tu red Wi-Fi (ej. 192.168.1.50:8000)."
        }
        runCatching {
            val req = Request.Builder().url("$clean/api/health").build()
            client.executeCancellable(req).use { res ->
                if (res.isSuccessful) true to "PC conectada en tu red Wi-Fi"
                else false to "La PC no respondió correctamente"
            }
        }.getOrElse {
            false to "No se encontró la PC. Verificá que el programa esté abierto en el mismo Wi-Fi."
        }
    }
}
