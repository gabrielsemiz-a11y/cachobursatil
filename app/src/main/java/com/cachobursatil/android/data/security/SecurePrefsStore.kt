package com.cachobursatil.android.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

enum class AiProviderOption(val id: String, val label: String) {
    LOCAL("LOCAL", "Asistente en el teléfono (Sin conexión)"),
    GROQ("GROQ", "Groq (Gratis)"),
    NVIDIA("NVIDIA", "NVIDIA (Gratis)"),
    GEMINI("GEMINI", "Gemini (Gratis)"),
    OPENROUTER("OPENROUTER", "OpenRouter (Modelos gratis)");

    companion object {
        fun fromId(id: String?): AiProviderOption =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GROQ
    }
}

data class SettingsSnapshot(
    val activeProvider: AiProviderOption = AiProviderOption.GROQ,
    val localOnlyMode: Boolean = false,
    val cerMonthlyPct: Double = 2.5,
    val brokerFeePct: Double = 0.6,
    val groqModel: String = "openai/gpt-oss-20b",
    val nvidiaModel: String = "meta/llama-3.3-70b-instruct",
    val geminiModel: String = "gemini-2.5-flash",
    val openRouterModel: String = "nvidia/nemotron-3-nano-30b-a3b:free",
    val selectedLocalModelId: String = "qwen3_1_7b",
    val customLocalModelPath: String = "",
    val pcSyncUrl: String = "",
    val hasGroqKey: Boolean = false,
    val hasNvidiaKey: Boolean = false,
    val hasGeminiKey: Boolean = false,
    val hasOpenRouterKey: Boolean = false,
    val groqMasked: String = "",
    val nvidiaMasked: String = "",
    val geminiMasked: String = "",
    val openRouterMasked: String = "",
    val keystoreUnavailable: Boolean = false,
    val keystoreResetNotice: Boolean = false
)

class SecurePrefsStore(private val context: Context) {

    companion object {
        private const val FILE_NAME = "cacho_bursatil_secure_v4"

        private const val KEY_ACTIVE_PROVIDER = "active_provider"
        private const val KEY_LOCAL_ONLY = "local_only_mode"
        private const val KEY_CER_MONTHLY = "cer_monthly_pct"
        private const val KEY_BROKER_FEE = "broker_fee_pct"

        private const val KEY_GROQ_MODEL = "groq_model"
        private const val KEY_NVIDIA_MODEL = "nvidia_model"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_OPENROUTER_MODEL = "openrouter_model"

        private const val KEY_LOCAL_MODEL_ID = "local_model_id"
        private const val KEY_CUSTOM_LOCAL_PATH = "custom_local_model_path"
        private const val KEY_PC_SYNC_URL = "pc_sync_url"

        private const val KEY_GROQ_API = "groq_api_key"
        private const val KEY_NVIDIA_API = "nvidia_api_key"
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_OPENROUTER_API = "openrouter_api_key"
    }

    @Volatile
    var keystoreUnavailable: Boolean = false
        private set

    @Volatile
    var keystoreResetNotice: Boolean = false
        private set

    private val prefs: SharedPreferences? by lazy { createEncryptedPrefsOrNull() }

    private fun createEncryptedPrefsOrNull(): SharedPreferences? {
        return try {
            buildEncryptedPrefs()
        } catch (_: Exception) {
            // Recuperación segura ante corrupción de Keystore: borrar solo el archivo cifrado roto y regenerar.
            // NUNCA caer a SharedPreferences en texto plano.
            try {
                context.deleteSharedPreferences(FILE_NAME)
                keystoreResetNotice = true
                buildEncryptedPrefs()
            } catch (_: Exception) {
                keystoreUnavailable = true
                null
            }
        }
    }

    private fun buildEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getGroqApiKey(): String = prefs?.getString(KEY_GROQ_API, "")?.trim().orEmpty()
    fun getNvidiaApiKey(): String = prefs?.getString(KEY_NVIDIA_API, "")?.trim().orEmpty()
    fun getGeminiApiKey(): String = prefs?.getString(KEY_GEMINI_API, "")?.trim().orEmpty()
    fun getOpenRouterApiKey(): String = prefs?.getString(KEY_OPENROUTER_API, "")?.trim().orEmpty()

    fun getApiKeyFor(provider: AiProviderOption): String = when (provider) {
        AiProviderOption.GROQ -> getGroqApiKey()
        AiProviderOption.NVIDIA -> getNvidiaApiKey()
        AiProviderOption.GEMINI -> getGeminiApiKey()
        AiProviderOption.OPENROUTER -> getOpenRouterApiKey()
        AiProviderOption.LOCAL -> ""
    }

    fun getModelFor(provider: AiProviderOption): String {
        val snap = getSnapshot()
        return when (provider) {
            AiProviderOption.GROQ -> snap.groqModel
            AiProviderOption.NVIDIA -> snap.nvidiaModel
            AiProviderOption.GEMINI -> snap.geminiModel
            AiProviderOption.OPENROUTER -> snap.openRouterModel
            AiProviderOption.LOCAL -> snap.selectedLocalModelId
        }
    }

    fun getSnapshot(): SettingsSnapshot {
        val p = prefs
        val groqKey = getGroqApiKey()
        val nvidiaKey = getNvidiaApiKey()
        val geminiKey = getGeminiApiKey()
        val openRouterKey = getOpenRouterApiKey()
        return SettingsSnapshot(
            activeProvider = AiProviderOption.fromId(p?.getString(KEY_ACTIVE_PROVIDER, AiProviderOption.GROQ.id)),
            localOnlyMode = p?.getBoolean(KEY_LOCAL_ONLY, false) ?: false,
            cerMonthlyPct = (p?.getFloat(KEY_CER_MONTHLY, 2.5f) ?: 2.5f).toDouble(),
            brokerFeePct = (p?.getFloat(KEY_BROKER_FEE, 0.6f) ?: 0.6f).toDouble(),
            groqModel = p?.getString(KEY_GROQ_MODEL, "openai/gpt-oss-20b")?.ifBlank { "openai/gpt-oss-20b" } ?: "openai/gpt-oss-20b",
            nvidiaModel = p?.getString(KEY_NVIDIA_MODEL, "meta/llama-3.3-70b-instruct")?.ifBlank { "meta/llama-3.3-70b-instruct" } ?: "meta/llama-3.3-70b-instruct",
            geminiModel = p?.getString(KEY_GEMINI_MODEL, "gemini-2.5-flash")?.ifBlank { "gemini-2.5-flash" } ?: "gemini-2.5-flash",
            openRouterModel = p?.getString(KEY_OPENROUTER_MODEL, "nvidia/nemotron-3-nano-30b-a3b:free")?.ifBlank { "nvidia/nemotron-3-nano-30b-a3b:free" } ?: "nvidia/nemotron-3-nano-30b-a3b:free",
            selectedLocalModelId = p?.getString(KEY_LOCAL_MODEL_ID, "qwen3_1_7b")?.ifBlank { "qwen3_1_7b" } ?: "qwen3_1_7b",
            customLocalModelPath = p?.getString(KEY_CUSTOM_LOCAL_PATH, "").orEmpty(),
            pcSyncUrl = p?.getString(KEY_PC_SYNC_URL, "").orEmpty(),
            hasGroqKey = groqKey.isNotBlank(),
            hasNvidiaKey = nvidiaKey.isNotBlank(),
            hasGeminiKey = geminiKey.isNotBlank(),
            hasOpenRouterKey = openRouterKey.isNotBlank(),
            groqMasked = maskSecret(groqKey),
            nvidiaMasked = maskSecret(nvidiaKey),
            geminiMasked = maskSecret(geminiKey),
            openRouterMasked = maskSecret(openRouterKey),
            keystoreUnavailable = keystoreUnavailable,
            keystoreResetNotice = keystoreResetNotice
        )
    }

    fun setActiveProvider(provider: AiProviderOption) {
        prefs?.edit()?.putString(KEY_ACTIVE_PROVIDER, provider.id)?.apply()
    }

    fun setLocalOnlyMode(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_LOCAL_ONLY, enabled)?.apply()
    }

    fun saveApiKey(provider: AiProviderOption, key: String): Boolean {
        val p = prefs ?: return false
        val clean = key.trim()
        val keyPref = when (provider) {
            AiProviderOption.GROQ -> KEY_GROQ_API
            AiProviderOption.NVIDIA -> KEY_NVIDIA_API
            AiProviderOption.GEMINI -> KEY_GEMINI_API
            AiProviderOption.OPENROUTER -> KEY_OPENROUTER_API
            AiProviderOption.LOCAL -> return true
        }
        p.edit().putString(keyPref, clean).apply()
        return true
    }

    fun clearApiKey(provider: AiProviderOption) {
        val keyPref = when (provider) {
            AiProviderOption.GROQ -> KEY_GROQ_API
            AiProviderOption.NVIDIA -> KEY_NVIDIA_API
            AiProviderOption.GEMINI -> KEY_GEMINI_API
            AiProviderOption.OPENROUTER -> KEY_OPENROUTER_API
            AiProviderOption.LOCAL -> return
        }
        prefs?.edit()?.remove(keyPref)?.apply()
    }

    fun saveModelFor(provider: AiProviderOption, modelId: String) {
        val clean = modelId.trim()
        if (clean.isBlank()) return
        val keyPref = when (provider) {
            AiProviderOption.GROQ -> KEY_GROQ_MODEL
            AiProviderOption.NVIDIA -> KEY_NVIDIA_MODEL
            AiProviderOption.GEMINI -> KEY_GEMINI_MODEL
            AiProviderOption.OPENROUTER -> KEY_OPENROUTER_MODEL
            AiProviderOption.LOCAL -> KEY_LOCAL_MODEL_ID
        }
        prefs?.edit()?.putString(keyPref, clean)?.apply()
    }

    fun saveCustomLocalModelPath(path: String) {
        prefs?.edit()?.putString(KEY_CUSTOM_LOCAL_PATH, path.trim())?.apply()
    }

    fun saveMarketParams(cerMonthlyPct: Double, brokerFeePct: Double) {
        prefs?.edit()?.apply {
            putFloat(KEY_CER_MONTHLY, cerMonthlyPct.coerceIn(0.0, 50.0).toFloat())
            putFloat(KEY_BROKER_FEE, brokerFeePct.coerceIn(0.0, 5.0).toFloat())
            apply()
        }
    }

    fun savePcSyncUrl(url: String) {
        prefs?.edit()?.putString(KEY_PC_SYNC_URL, url.trim())?.apply()
    }

    private fun maskSecret(secret: String): String {
        if (secret.isBlank()) return ""
        if (secret.length <= 8) return "••••"
        return "${secret.take(4)}••••${secret.takeLast(4)}"
    }
}
