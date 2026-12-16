package com.cachobursatil.android.domain.engine

import android.content.Context
import com.cachobursatil.android.data.local.NewsItemEntity
import com.cachobursatil.android.data.remote.executeCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.pow

@Serializable
data class MacroSnapshot(
    val inflationMonthlyPct: Double = 1.75,
    val inflationAnnualPct: Double = 23.5,
    val inflationSourceLabel: String = "Consenso REM BCRA (próximos 6 meses)",
    val inflationHorizonUntilIso: String = LocalDate.now().plusMonths(6).toString(),
    val lastMacroFetchIso: String = "",
    val auctionSummary: String = "Última licitación: BONCER CER +8,2% a +8,6% · LECAPs ~2,2–2,5% TEM · Tasas cortas ~24–25%",
    val auctionNewsDateIso: String = "",
    val macroHeadlines: List<String> = emptyList(),
    val usInflationAnnualPct: Double = 3.7,
    val usInflationForecastPct: Double = 3.5,
    val fedFundsRange: String = "4,00% - 4,25%",
    val fedCycleSummary: String = "Fed en ciclo alcista (+25 pb el 09/12/2026; dot plot proyecta 2–3 subas en 2027, comprime valuaciones)"
) {
    fun isInflationHorizonValid(today: LocalDate = CaucionCalculator.todayAr()): Boolean {
        val until = runCatching { LocalDate.parse(inflationHorizonUntilIso) }.getOrNull() ?: return false
        return !today.isAfter(until)
    }

    fun isAuctionFreshWithin7Days(now: Instant = Instant.now()): Boolean {
        val dt = runCatching { Instant.parse(auctionNewsDateIso) }.getOrNull() ?: return false
        return ChronoUnit.DAYS.between(dt, now) <= 7
    }

    fun formatForUi(): String {
        val mens = Formatters.pct(inflationMonthlyPct, signed = false)
        val anual = Formatters.pct(inflationAnnualPct, signed = false)
        return "Inflación local prevista: $mens mensual (~$anual anual) · $inflationSourceLabel (vigente hasta ${formatShortDate(inflationHorizonUntilIso)})"
    }

    fun formatForUsUi(): String {
        val usCpi = Formatters.pct(usInflationAnnualPct, signed = false)
        val usEst = Formatters.pct(usInflationForecastPct, signed = false)
        return "EE.UU.: Inflación $usCpi anual (est. ~$usEst) · Tasa Fed $fedFundsRange · $fedCycleSummary"
    }

    fun formatForAiPrompt(): String = buildString {
        appendLine("Contexto macro vigente (medios, REM y Fed últimos 7 días / horizonte semestral):")
        appendLine("- Inflación local esperada (AR): ${"%.2f".format(inflationMonthlyPct)}% mensual (~${"%.1f".format(inflationAnnualPct)}% anual) · Fuente: $inflationSourceLabel · Vigencia hasta $inflationHorizonUntilIso.")
        appendLine("- Regla pesos: toda inversión en ARS debe intentar ganarle a esa inflación local.")
        appendLine("- EE.UU. (para CEDEARs/USD): Inflación EE.UU. ${"%.1f".format(usInflationAnnualPct)}% anual (est. ${"%.1f".format(usInflationForecastPct)}%) · Tasa Fed $fedFundsRange · $fedCycleSummary.")
        appendLine("- Regla CEDEARs: exigir retorno esperado en USD superior a la inflación de EE.UU. y ponderar compresión de múltiplos si la Fed sube tasas.")
        if (auctionSummary.isNotBlank()) {
            appendLine("- Licitaciones y tasas recientes (<=7 días): $auctionSummary")
        }
        macroHeadlines.take(3).forEach { appendLine("- Titular macro: $it") }
    }

    private fun formatShortDate(iso: String): String =
        runCatching {
            val d = LocalDate.parse(iso)
            "${d.dayOfMonth}/${d.monthValue}/${d.year}"
        }.getOrElse { iso }
}

class MacroContextEngine(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val cacheFile = File(context.filesDir, "macro_context_v4.json")

    @Volatile
    private var cachedSnapshot: MacroSnapshot? = null

    fun getCachedOrDefault(fallbackMonthlyPct: Double = 1.8): MacroSnapshot {
        cachedSnapshot?.let { if (it.isInflationHorizonValid()) return it }
        val loaded = runCatching {
            if (cacheFile.exists()) json.decodeFromString<MacroSnapshot>(cacheFile.readText()) else null
        }.getOrNull()
        if (loaded != null && loaded.isInflationHorizonValid()) {
            cachedSnapshot = loaded
            return loaded
        }
        val annual = (((1.0 + fallbackMonthlyPct / 100.0).pow(12.0)) - 1.0) * 100.0
        return MacroSnapshot(
            inflationMonthlyPct = fallbackMonthlyPct.coerceIn(0.8, 12.0),
            inflationAnnualPct = annual,
            inflationSourceLabel = "Parámetro REM / usuario",
            inflationHorizonUntilIso = CaucionCalculator.todayAr().plusMonths(6).toString()
        )
    }

    /**
     * Busca noticias de los últimos 7 días sobre inflación prevista (REM / consultoras)
     * y licitaciones del Tesoro. Si la proyección cubre el semestre se mantiene vigente,
     * pero si hay noticias nuevas en los últimos 7 días se actualiza automáticamente.
     */
    suspend fun refreshIfNeeded(userFallbackMonthlyPct: Double): MacroSnapshot = withContext(Dispatchers.IO) {
        val current = getCachedOrDefault(userFallbackMonthlyPct)
        val needsRefresh = runCatching {
            if (current.lastMacroFetchIso.isBlank()) true
            else ChronoUnit.HOURS.between(Instant.parse(current.lastMacroFetchIso), Instant.now()) >= 6
        }.getOrDefault(true)

        if (!needsRefresh && current.isInflationHorizonValid() && current.isAuctionFreshWithin7Days()) {
            return@withContext current
        }

        val now = Instant.now()
        val cutoff7d = now.minus(7, ChronoUnit.DAYS)

        val feeds = listOf(
            "REM Inflación" to "https://news.google.com/rss/search?q=REM+BCRA+inflacion+proyectada+argentina&hl=es-419&gl=AR&ceid=AR:es-419",
            "Licitación Tesoro" to "https://news.google.com/rss/search?q=licitacion+tesoro+lecap+boncer+tasa+argentina&hl=es-419&gl=AR&ceid=AR:es-419",
            "Ámbito Finanzas" to "https://www.ambito.com/rss/pages/finanzas.xml",
            "Cronista Finanzas" to "https://www.cronista.com/files/rss/finanzas-mercados.xml"
        )

        val articles = coroutineScope {
            feeds.map { (src, url) ->
                async { runCatching { fetchRssHeadlines(src, url, cutoff7d) }.getOrElse { emptyList() } }
            }.awaitAll().flatten()
        }.distinctBy { it.first.lowercase().take(65) }

        val monthlySamples = mutableListOf<Double>()
        val annualSamples = mutableListOf<Double>()
        val auctionNotes = mutableListOf<String>()
        val topHeadlines = mutableListOf<String>()

        articles.forEach { (title, desc) ->
            val combined = "$title $desc"
            val lower = combined.lowercase()
            val isInflationNote = listOf("inflaci", "rem ", "ipc", "precios").any { lower.contains(it) }
            val isAuctionNote = listOf("licitaci", "tesoro", "lecap", "boncer", "tamar", "tasa").any { lower.contains(it) }

            if (isInflationNote || isAuctionNote) {
                if (topHeadlines.size < 4) topHeadlines.add(title)
            }
            if (isInflationNote) {
                Regex("(\\d{1,2}[.,]\\d{1,2})\\s*%").findAll(combined).forEach { m ->
                    val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@forEach
                    val ctx = combined.substring((m.range.first - 20).coerceAtLeast(0), (m.range.last + 25).coerceAtMost(combined.length)).lowercase()
                    if (v in 0.8..6.0 && (ctx.contains("mensual") || ctx.contains("enero") || ctx.contains("febrero") || ctx.contains("marzo") || ctx.contains("abril") || ctx.contains("mayo") || ctx.contains("diciembre") || ctx.contains("noviembre"))) {
                        monthlySamples.add(v)
                    } else if (v in 12.0..60.0 && (ctx.contains("anual") || ctx.contains("2027") || ctx.contains("12 meses") || ctx.contains("interanual"))) {
                        annualSamples.add(v)
                    }
                }
            }
            if (isAuctionNote && auctionNotes.size < 2) {
                auctionNotes.add(title)
            }
        }

        // Promedio ponderado: muestras mensuales directas + conversión de muestras anuales
        val convertedFromAnnual = annualSamples.map { ann ->
            (((1.0 + ann / 100.0).pow(1.0 / 12.0)) - 1.0) * 100.0
        }
        val allMonthly = monthlySamples + convertedFromAnnual
        val avgMonthly = if (allMonthly.isNotEmpty()) {
            allMonthly.average().coerceIn(0.8, 12.0)
        } else if (current.isInflationHorizonValid()) {
            current.inflationMonthlyPct
        } else {
            userFallbackMonthlyPct.coerceIn(0.8, 12.0)
        }
        val avgAnnual = if (annualSamples.isNotEmpty() && monthlySamples.isEmpty()) {
            annualSamples.average()
        } else {
            (((1.0 + avgMonthly / 100.0).pow(12.0)) - 1.0) * 100.0
        }

        val sourceDesc = if (allMonthly.isNotEmpty()) {
            "Promedio medios / REM (últimos 7 días)"
        } else {
            current.inflationSourceLabel
        }

        val updated = MacroSnapshot(
            inflationMonthlyPct = avgMonthly,
            inflationAnnualPct = avgAnnual,
            inflationSourceLabel = sourceDesc,
            inflationHorizonUntilIso = CaucionCalculator.todayAr().plusMonths(6).toString(),
            lastMacroFetchIso = now.toString(),
            auctionSummary = if (auctionNotes.isNotEmpty()) {
                auctionNotes.joinToString(" · ")
            } else {
                current.auctionSummary
            },
            auctionNewsDateIso = if (auctionNotes.isNotEmpty()) now.toString() else current.auctionNewsDateIso.ifBlank { now.toString() },
            macroHeadlines = if (topHeadlines.isNotEmpty()) topHeadlines else current.macroHeadlines
        )

        cachedSnapshot = updated
        runCatching { cacheFile.writeText(json.encodeToString(updated)) }
        updated
    }

    private suspend fun fetchRssHeadlines(
        source: String,
        url: String,
        cutoff: Instant
    ): List<Pair<String, String>> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CachoBursatilAndroid/4.0")
            .build()
        val xml = httpClient.executeCancellable(req).use { res ->
            if (!res.isSuccessful) return emptyList()
            res.body?.string().orEmpty()
        }
        if (xml.isBlank()) return emptyList()

        val itemRegex = Regex("<item>([\\s\\S]*?)</item>", RegexOption.IGNORE_CASE)
        val out = mutableListOf<Pair<String, String>>()
        for (m in itemRegex.findAll(xml)) {
            val block = m.groupValues[1]
            val pubRaw = extractTag(block, "pubDate")
            val pubInst = parseRssDate(pubRaw) ?: continue
            if (pubInst.isBefore(cutoff)) continue
            val title = extractTag(block, "title").cleanHtml()
            val desc = extractTag(block, "description").cleanHtml().take(280)
            if (title.isNotBlank()) out.add("$title ($source)" to desc)
            if (out.size >= 10) break
        }
        return out
    }

    private fun extractTag(block: String, tag: String): String {
        val r = Regex("<$tag[^>]*>([\\s\\S]*?)</$tag>", RegexOption.IGNORE_CASE)
        return r.find(block)?.groupValues?.get(1)?.trim().orEmpty()
    }

    private fun String.cleanHtml(): String =
        replace(Regex("<!\\[CDATA\\[|\\]\\]>"), "")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun parseRssDate(raw: String): Instant? {
        if (raw.isBlank()) return null
        return runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant() }
            .recoverCatching { Instant.parse(raw) }
            .getOrNull()
    }
}
