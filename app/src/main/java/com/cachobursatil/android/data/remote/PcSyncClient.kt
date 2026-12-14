package com.cachobursatil.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class PcSyncClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    suspend fun pingPcServer(baseUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return@withContext false to "Sin dirección configurada"
        try {
            val req = Request.Builder().url("$clean/api/status").build()
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) true to "PC conectada ($clean)" else false to "HTTP ${res.code}"
            }
        } catch (e: Exception) {
            false to (e.message?.take(60) ?: "PC no accesible en red local")
        }
    }
}
