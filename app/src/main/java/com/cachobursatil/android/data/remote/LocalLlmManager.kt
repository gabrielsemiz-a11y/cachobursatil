package com.cachobursatil.android.data.remote

import android.content.Context
import android.net.Uri
import android.os.StatFs
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class LocalModelSpec(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val fileName: String,
    val sizeMb: Int,
    val downloadUrl: String
)

sealed class LocalModelDownloadState {
    data object Idle : LocalModelDownloadState()
    data class Downloading(val modelId: String, val progressPct: Int, val downloadedMb: Int, val totalMb: Int) : LocalModelDownloadState()
    data class Ready(val modelId: String, val fileName: String, val sizeMb: Int) : LocalModelDownloadState()
    data class Error(val message: String) : LocalModelDownloadState()
}

class LocalLlmManager(
    private val context: Context,
    private val client: OkHttpClient
) {
    companion object {
        const val WORK_NAME = "cacho_local_model_download"
        const val KEY_URL = "url"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_MODEL_ID = "model_id"
        const val KEY_PROGRESS = "progress_pct"
        const val KEY_MB_DONE = "mb_done"
        const val KEY_MB_TOTAL = "mb_total"
        const val KEY_ERROR = "error_msg"

        val CATALOG = listOf(
            LocalModelSpec(
                id = "qwen3_0_6b",
                displayName = "Qwen 3 · 0.6B (Rápido)",
                subtitle = "328 MB · Razonamiento liviano",
                fileName = "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
                sizeMb = 328,
                downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm"
            ),
            LocalModelSpec(
                id = "qwen3_1_7b",
                displayName = "Qwen 3 · 1.7B (Recomendado)",
                subtitle = "1,1 GB · Equilibrio velocidad y razonamiento",
                fileName = "Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
                sizeMb = 1120,
                downloadUrl = "https://huggingface.co/litert-community/Qwen3-1.7B/resolve/main/Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm"
            ),
            LocalModelSpec(
                id = "qwen3_5_4b",
                displayName = "Qwen 3.5 · 4B (Máxima calidad)",
                subtitle = "2,57 GB · Razonamiento avanzado (ideal 12 GB RAM)",
                fileName = "Qwen3.5-4B_mixed_int4.litertlm",
                sizeMb = 2630,
                downloadUrl = "https://huggingface.co/litert-community/Qwen3.5-4B/resolve/main/Qwen3.5-4B_mixed_int4.litertlm"
            )
        )
    }

    private val inferenceMutex = Mutex()
    private var loadedEngine: Engine? = null
    private var loadedPath: String = ""

    fun modelsDir(): File = File(context.filesDir, "models").apply { mkdirs() }

    fun specForId(id: String): LocalModelSpec =
        CATALOG.firstOrNull { it.id == id } ?: CATALOG[1]

    fun getInstalledModelFile(selectedModelId: String, customPath: String = ""): File? {
        if (customPath.isNotBlank()) {
            val f = File(customPath)
            if (f.exists() && f.length() > 10 * 1024 * 1024L) return f
        }
        val spec = specForId(selectedModelId)
        val exact = File(modelsDir(), spec.fileName)
        if (exact.exists() && exact.length() > 50 * 1024 * 1024L) return exact
        return modelsDir().listFiles()
            ?.firstOrNull { it.name.endsWith(".litertlm") && it.length() > 50 * 1024 * 1024L }
    }

    fun isModelInstalled(selectedModelId: String, customPath: String = ""): Boolean =
        getInstalledModelFile(selectedModelId, customPath) != null

    fun availableSpaceMb(): Long {
        val stat = StatFs(modelsDir().path)
        return stat.availableBytes / (1024L * 1024L)
    }

    fun startDownload(modelId: String): Result<Unit> {
        val spec = specForId(modelId)
        val neededMb = spec.sizeMb + 400L
        val freeMb = availableSpaceMb()
        if (freeMb < neededMb) {
            return Result.failure(
                IllegalStateException("Espacio insuficiente: necesitás al menos $neededMb MB libres (tenés $freeMb MB).")
            )
        }
        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(
                workDataOf(
                    KEY_MODEL_ID to spec.id,
                    KEY_URL to spec.downloadUrl,
                    KEY_FILE_NAME to spec.fileName,
                    KEY_MB_TOTAL to spec.sizeMb
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
        return Result.success(Unit)
    }

    fun cancelDownload() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun deleteInstalledModel(selectedModelId: String, customPath: String = ""): Boolean {
        closeEngine()
        val f = getInstalledModelFile(selectedModelId, customPath) ?: return false
        val part = File(f.parentFile, "${f.name}.part")
        if (part.exists()) part.delete()
        return f.delete()
    }

    suspend fun importModelFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(modelsDir(), "modelo_importado.litertlm")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
            if (target.length() < 50 * 1024 * 1024L) {
                target.delete()
                throw IllegalStateException("El archivo es demasiado pequeño para ser un modelo válido.")
            }
            target.absolutePath
        }
    }

    fun observeDownloadState(selectedModelId: String, customPath: String = ""): Flow<LocalModelDownloadState> {
        return WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(WORK_NAME)
            .map { infos ->
                val info = infos.firstOrNull()
                when (info?.state) {
                    WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING -> {
                        val pct = info.progress.getInt(KEY_PROGRESS, 0)
                        val done = info.progress.getInt(KEY_MB_DONE, 0)
                        val total = info.progress.getInt(KEY_MB_TOTAL, specForId(selectedModelId).sizeMb)
                        val mid = info.progress.getString(KEY_MODEL_ID) ?: selectedModelId
                        LocalModelDownloadState.Downloading(mid, pct, done, total)
                    }
                    WorkInfo.State.FAILED -> {
                        val msg = info.outputData.getString(KEY_ERROR)
                            ?: "No se pudo completar la descarga. Revisá tu conexión."
                        LocalModelDownloadState.Error(msg)
                    }
                    else -> {
                        val file = getInstalledModelFile(selectedModelId, customPath)
                        if (file != null) {
                            LocalModelDownloadState.Ready(
                                modelId = selectedModelId,
                                fileName = file.name,
                                sizeMb = (file.length() / (1024L * 1024L)).toInt()
                            )
                        } else {
                            LocalModelDownloadState.Idle
                        }
                    }
                }
            }
    }

    suspend fun generateResponse(
        prompt: String,
        selectedModelId: String,
        customPath: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val file = getInstalledModelFile(selectedModelId, customPath)
            ?: return@withContext Result.failure(IllegalStateException("Todavía no descargaste un asistente en el teléfono."))

        inferenceMutex.withLock {
            runCatching {
                val engine = ensureEngine(file.absolutePath)
                engine.createConversation().use { conversation ->
                    val reply = conversation.sendMessage(prompt)
                    reply.toString()
                        .replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
                        .trim()
                }
            }
        }
    }

    private fun ensureEngine(modelPath: String): Engine {
        val existing = loadedEngine
        if (existing != null && loadedPath == modelPath) return existing
        closeEngine()
        val config = EngineConfig(
            modelPath = modelPath,
            backend = Backend.CPU(),
            cacheDir = context.cacheDir.absolutePath
        )
        val engine = Engine(config)
        engine.initialize()
        loadedEngine = engine
        loadedPath = modelPath
        return engine
    }

    fun closeEngine() {
        runCatching { loadedEngine?.close() }
        loadedEngine = null
        loadedPath = ""
    }
}

class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = inputData.getString(LocalLlmManager.KEY_URL)
            ?: return@withContext Result.failure(workDataOf(LocalLlmManager.KEY_ERROR to "Falta dirección de descarga."))
        val fileName = inputData.getString(LocalLlmManager.KEY_FILE_NAME) ?: "model.litertlm"
        val modelId = inputData.getString(LocalLlmManager.KEY_MODEL_ID) ?: "qwen3_1_7b"
        val expectedMb = inputData.getInt(LocalLlmManager.KEY_MB_TOTAL, 1120)

        val dir = File(applicationContext.filesDir, "models").apply { mkdirs() }
        val finalFile = File(dir, fileName)
        val partFile = File(dir, "$fileName.part")

        try {
            val existingBytes = if (partFile.exists()) partFile.length() else 0L
            val client = OkHttpClient.Builder().build()
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "CachoBursatilAndroid/4.0")
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }

            client.newCall(reqBuilder.build()).execute().use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    return@withContext Result.failure(
                        workDataOf(LocalLlmManager.KEY_ERROR to "El servidor rechazó la descarga (código ${res.code}).")
                    )
                }
                val isResume = res.code == 206
                val contentLength = res.body?.contentLength() ?: -1L
                val totalBytes = if (contentLength > 0L) {
                    if (isResume) existingBytes + contentLength else contentLength
                } else {
                    expectedMb.toLong() * 1024L * 1024L
                }

                val bodyStream = res.body?.byteStream()
                    ?: return@withContext Result.failure(workDataOf(LocalLlmManager.KEY_ERROR to "Descarga vacía."))

                FileOutputStream(partFile, isResume).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = if (isResume) existingBytes else 0L
                    var lastReportedPct = -1

                    while (true) {
                        if (isStopped) return@withContext Result.retry()
                        val read = bodyStream.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        downloaded += read

                        val pct = ((downloaded * 100L) / totalBytes.coerceAtLeast(1L)).toInt().coerceIn(0, 99)
                        if (pct != lastReportedPct) {
                            lastReportedPct = pct
                            setProgress(
                                workDataOf(
                                    LocalLlmManager.KEY_MODEL_ID to modelId,
                                    LocalLlmManager.KEY_PROGRESS to pct,
                                    LocalLlmManager.KEY_MB_DONE to (downloaded / (1024L * 1024L)).toInt(),
                                    LocalLlmManager.KEY_MB_TOTAL to (totalBytes / (1024L * 1024L)).toInt()
                                )
                            )
                        }
                    }
                    out.flush()
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                return@withContext Result.failure(workDataOf(LocalLlmManager.KEY_ERROR to "No se pudo guardar el archivo descargado."))
            }

            setProgress(
                workDataOf(
                    LocalLlmManager.KEY_MODEL_ID to modelId,
                    LocalLlmManager.KEY_PROGRESS to 100,
                    LocalLlmManager.KEY_MB_DONE to (finalFile.length() / (1024L * 1024L)).toInt(),
                    LocalLlmManager.KEY_MB_TOTAL to (finalFile.length() / (1024L * 1024L)).toInt()
                )
            )
            Result.success()
        } catch (_: Exception) {
            Result.failure(workDataOf(LocalLlmManager.KEY_ERROR to "Se interrumpió la descarga. Podés reanudar con Wi-Fi."))
        }
    }
}
