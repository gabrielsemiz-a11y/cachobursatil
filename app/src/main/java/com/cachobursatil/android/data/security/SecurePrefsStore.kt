package com.cachobursatil.android.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

enum class AnalysisDepth(val label: String, val maxTokens: Int) {
    RAPIDO("Rápido", 450),
    EQUILIBRADO("Equilibrado", 900),
    PROFUNDO("Profundo", 1600)
}

data class EvaluationCriteriaConfig(
    val buffett: Boolean = true,
    val fink: Boolean = true,
    val dumraufIamc: Boolean = true,
    val grahamBogleDalio: Boolean = true,
    val tecnicoTradingView: Boolean = true,
    val noticiasRecientes3d: Boolean = true
)

data class AppSettingsSnapshot(
    val caucionTnaManual: Double = 24.0,
    val inflacionMensualCer: Double = 2.5,
    val simFeePct: Double = 0.6,
    val defaultTcMep: Double = 1200.0,
    val privacyPercentagesOnly: Boolean = true,
    val openRouterDenyDataCollection: Boolean = true,
    val localOnlyMode: Boolean = false,
    val analysisDepth: AnalysisDepth = AnalysisDepth.EQUILIBRADO,
    val criteria: EvaluationCriteriaConfig = EvaluationCriteriaConfig(),
    val groqModel: String = "llama-3.3-70b-versatile",
    val openRouterNemotronModel: String = "nvidia/nemotron-3-ultra-550b-a55b:free",
    val localModelPath: String = "",
    val groqConfigured: Boolean = false,
    val groqMasked: String = "",
    val openRouterConfigured: Boolean = false,
    val openRouterMasked: String = "",
    val geminiConfigured: Boolean = false,
    val geminiMasked: String = "",
    val iolConfigured: Boolean = false,
    val iolUsername: String = ""
)

class SecurePrefsStore(context: Context) {
    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences(FALLBACK_FILE_NAME, Context.MODE_PRIVATE)
        }
    }

    fun getSnapshot(): AppSettingsSnapshot {
        val groq = getGroqApiKey()
        val openRouter = getOpenRouterApiKey()
        val gemini = getGeminiApiKey()
        val iolUser = prefs.getString(KEY_IOL_USER, "").orEmpty()
        val iolPass = getIolPassword()
        val depthRaw = prefs.getString(KEY_DEPTH, AnalysisDepth.EQUILIBRADO.name).orEmpty()
        val depth = runCatching { AnalysisDepth.valueOf(depthRaw) }.getOrDefault(AnalysisDepth.EQUILIBRADO)

        return AppSettingsSnapshot(
            caucionTnaManual = prefs.getString(KEY_CAUCION_TNA, "24.0")?.toDoubleOrNull() ?: 24.0,
            inflacionMensualCer = prefs.getString(KEY_CER_PCT, "2.5")?.toDoubleOrNull() ?: 2.5,
            simFeePct = prefs.getString(KEY_SIM_FEE, "0.6")?.toDoubleOrNull() ?: 0.6,
            defaultTcMep = prefs.getString(KEY_DEFAULT_MEP, "1200.0")?.toDoubleOrNull() ?: 1200.0,
            privacyPercentagesOnly = prefs.getBoolean(KEY_PRIVACY_PCT_ONLY, true),
            openRouterDenyDataCollection = prefs.getBoolean(KEY_OR_DENY_COLLECTION, true),
            localOnlyMode = prefs.getBoolean(KEY_LOCAL_ONLY, false),
            analysisDepth = depth,
            criteria = EvaluationCriteriaConfig(
                buffett = prefs.getBoolean(KEY_CRIT_BUFFETT, true),
                fink = prefs.getBoolean(KEY_CRIT_FINK, true),
                dumraufIamc = prefs.getBoolean(KEY_CRIT_DUMRAUF, true),
                grahamBogleDalio = prefs.getBoolean(KEY_CRIT_GRAHAM, true),
                tecnicoTradingView = prefs.getBoolean(KEY_CRIT_TECNICO, true),
                noticiasRecientes3d = prefs.getBoolean(KEY_CRIT_NOTICIAS, true)
            ),
            groqModel = prefs.getString(KEY_GROQ_MODEL, "llama-3.3-70b-versatile").orEmpty(),
            openRouterNemotronModel = prefs.getString(
                KEY_OR_NEMOTRON_MODEL,
                "nvidia/nemotron-3-ultra-550b-a55b:free"
            ).orEmpty(),
            localModelPath = prefs.getString(KEY_LOCAL_MODEL_PATH, "").orEmpty(),
            groqConfigured = groq.isNotBlank(),
            groqMasked = maskSecret(groq),
            openRouterConfigured = openRouter.isNotBlank(),
            openRouterMasked = maskSecret(openRouter),
            geminiConfigured = gemini.isNotBlank(),
            geminiMasked = maskSecret(gemini),
            iolConfigured = iolUser.isNotBlank() && iolPass.isNotBlank(),
            iolUsername = iolUser
        )
    }

    fun getGroqApiKey(): String = prefs.getString(KEY_GROQ_API, "").orEmpty().trim()
    fun getOpenRouterApiKey(): String = prefs.getString(KEY_OPENROUTER_API, "").orEmpty().trim()
    fun getGeminiApiKey(): String = prefs.getString(KEY_GEMINI_API, "").orEmpty().trim()
    fun getIolUsername(): String = prefs.getString(KEY_IOL_USER, "").orEmpty().trim()
    fun getIolPassword(): String = prefs.getString(KEY_IOL_PASS, "").orEmpty().trim()

    fun saveApiKeys(
        groqKey: String? = null,
        openRouterKey: String? = null,
        geminiKey: String? = null,
        iolUser: String? = null,
        iolPass: String? = null
    ) {
        prefs.edit().apply {
            groqKey?.let { if (it.isNotBlank()) putString(KEY_GROQ_API, it.trim()) }
            openRouterKey?.let { if (it.isNotBlank()) putString(KEY_OPENROUTER_API, it.trim()) }
            geminiKey?.let { if (it.isNotBlank()) putString(KEY_GEMINI_API, it.trim()) }
            iolUser?.let { putString(KEY_IOL_USER, it.trim()) }
            iolPass?.let { if (it.isNotBlank()) putString(KEY_IOL_PASS, it.trim()) }
        }.apply()
    }

    fun saveMarketParams(caucionTna: Double, inflacionCer: Double, feePct: Double = 0.6) {
        prefs.edit()
            .putString(KEY_CAUCION_TNA, caucionTna.coerceIn(0.0, 300.0).toString())
            .putString(KEY_CER_PCT, inflacionCer.coerceIn(0.0, 50.0).toString())
            .putString(KEY_SIM_FEE, feePct.coerceIn(0.0, 5.0).toString())
            .apply()
    }

    fun savePrivacySettings(
        percentagesOnly: Boolean,
        openRouterDenyCollection: Boolean,
        localOnly: Boolean
    ) {
        prefs.edit()
            .putBoolean(KEY_PRIVACY_PCT_ONLY, percentagesOnly)
            .putBoolean(KEY_OR_DENY_COLLECTION, openRouterDenyCollection)
            .putBoolean(KEY_LOCAL_ONLY, localOnly)
            .apply()
    }

    fun saveModels(groqModel: String, nemotronModel: String, localModelPath: String) {
        prefs.edit()
            .putString(KEY_GROQ_MODEL, groqModel.trim().ifBlank { "llama-3.3-70b-versatile" })
            .putString(
                KEY_OR_NEMOTRON_MODEL,
                nemotronModel.trim().ifBlank { "nvidia/nemotron-3-ultra-550b-a55b:free" }
            )
            .putString(KEY_LOCAL_MODEL_PATH, localModelPath.trim())
            .apply()
    }

    fun saveAnalysisDepth(depth: AnalysisDepth) {
        prefs.edit().putString(KEY_DEPTH, depth.name).apply()
    }

    fun saveCriteria(criteria: EvaluationCriteriaConfig) {
        prefs.edit()
            .putBoolean(KEY_CRIT_BUFFETT, criteria.buffett)
            .putBoolean(KEY_CRIT_FINK, criteria.fink)
            .putBoolean(KEY_CRIT_DUMRAUF, criteria.dumraufIamc)
            .putBoolean(KEY_CRIT_GRAHAM, criteria.grahamBogleDalio)
            .putBoolean(KEY_CRIT_TECNICO, criteria.tecnicoTradingView)
            .putBoolean(KEY_CRIT_NOTICIAS, criteria.noticiasRecientes3d)
            .apply()
    }

    companion object {
        private const val FILE_NAME = "cacho_bursatil_secure_prefs"
        private const val FALLBACK_FILE_NAME = "cacho_bursatil_prefs_fallback"

        const val KEY_GROQ_API = "groq_api_key"
        const val KEY_OPENROUTER_API = "openrouter_api_key"
        const val KEY_GEMINI_API = "gemini_api_key"
        const val KEY_IOL_USER = "iol_username"
        const val KEY_IOL_PASS = "iol_password"

        private const val KEY_CAUCION_TNA = "caucion_tna_manual"
        private const val KEY_CER_PCT = "inflacion_mensual_cer"
        private const val KEY_SIM_FEE = "sim_fee_pct"
        private const val KEY_DEFAULT_MEP = "default_tc_mep"
        private const val KEY_PRIVACY_PCT_ONLY = "privacy_pct_only"
        private const val KEY_OR_DENY_COLLECTION = "openrouter_deny_collection"
        private const val KEY_LOCAL_ONLY = "local_only_mode"
        private const val KEY_DEPTH = "analysis_depth"
        private const val KEY_GROQ_MODEL = "groq_model"
        private const val KEY_OR_NEMOTRON_MODEL = "openrouter_nemotron_model"
        private const val KEY_LOCAL_MODEL_PATH = "local_model_path"

        private const val KEY_CRIT_BUFFETT = "crit_buffett"
        private const val KEY_CRIT_FINK = "crit_fink"
        private const val KEY_CRIT_DUMRAUF = "crit_dumrauf"
        private const val KEY_CRIT_GRAHAM = "crit_graham"
        private const val KEY_CRIT_TECNICO = "crit_tecnico"
        private const val KEY_CRIT_NOTICIAS = "crit_noticias"

        fun maskSecret(raw: String): String {
            val cleaned = raw.trim()
            if (cleaned.isEmpty()) return ""
            if (cleaned.length <= 8) return "•".repeat(cleaned.length)
            return "${cleaned.take(4)}••••${cleaned.takeLast(4)}"
        }
    }
}
