package com.cachobursatil.android.data.remote

import com.cachobursatil.android.data.local.NewsRagEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

class NewsApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val itemRegex = Regex("<item>([\\s\\S]*?)</item>", RegexOption.IGNORE_CASE)
    private val titleRegex = Regex("<title><!\\[CDATA\\[([\\s\\S]*?)]]></title>|<title>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE)
    private val linkRegex = Regex("<link>([\\s\\S]*?)</link>", RegexOption.IGNORE_CASE)
    private val pubDateRegex = Regex("<pubDate>([\\s\\S]*?)</pubDate>", RegexOption.IGNORE_CASE)

    suspend fun fetchRecentNews(ticker: String? = null, maxAgeDays: Long = 3L): List<NewsRagEntity> =
        withContext(Dispatchers.IO) {
            val urls = buildList {
                if (!ticker.isNullOrBlank()) {
                    val enc = URLEncoder.encode("${ticker.trim()} bolsa OR acciones OR CEDEAR when:${maxAgeDays}d", "UTF-8")
                    add("Google Finanzas" to "https://news.google.com/rss/search?q=$enc&hl=es-419&gl=AR&ceid=AR:es-419")
                }
                add("Ámbito Finanzas" to "https://www.ambito.com/rss/pages/finanzas.xml")
                add("Ámbito Política" to "https://www.ambito.com/rss/pages/politica.xml")
                add("El Cronista" to "https://www.cronista.com/files/rss/finanzas-mercados.xml")
                add("Pulso Global" to "https://news.google.com/rss/search?q=Wall+Street+OR+BYMA+OR+Fed+when:${maxAgeDays}d&hl=es-419&gl=AR&ceid=AR:es-419")
            }

            val cutoff = Instant.now().minus(maxAgeDays, ChronoUnit.DAYS)
            val nowIso = Instant.now().toString()
            val collected = mutableListOf<NewsRagEntity>()

            for ((sourceName, url) in urls) {
                val xml = runCatching { download(url) }.getOrNull() ?: continue
                val matches = itemRegex.findAll(xml).take(6)
                for (m in matches) {
                    val block = m.groupValues[1]
                    val titleMatch = titleRegex.find(block)
                    val title = cleanText(titleMatch?.groupValues?.get(1)?.ifBlank { titleMatch.groupValues[2] }.orEmpty())
                    val link = cleanText(linkRegex.find(block)?.groupValues?.get(1).orEmpty())
                    val pubRaw = cleanText(pubDateRegex.find(block)?.groupValues?.get(1).orEmpty())
                    if (title.isBlank() || link.isBlank()) continue

                    val pubInstant = parseRssDate(pubRaw) ?: continue
                    if (pubInstant.isBefore(cutoff)) continue

                    val sesgo = inferSentiment(title)
                    collected.add(
                        NewsRagEntity(
                            urlHash = sha256(link),
                            fuente = sourceName,
                            titulo = title.take(180),
                            url = link,
                            publicadaEn = pubInstant.toString(),
                            hechoClave = title.take(220),
                            activosJson = if (!ticker.isNullOrBlank()) "[\"${ticker.uppercase()}\"]" else "[]",
                            sesgo = sesgo,
                            relevancia = if (!ticker.isNullOrBlank()) 4 else 3,
                            categoria = if (sourceName.contains("Política")) "politica_ar" else "mercado",
                            creadoEn = nowIso
                        )
                    )
                }
            }
            collected.distinctBy { it.urlHash }.sortedByDescending { it.publicadaEn }.take(25)
        }

    private fun download(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 CachoBursatilAndroid/3.0")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }

    companion object {
        fun parseRssDate(raw: String): Instant? {
            if (raw.isBlank()) return null
            return runCatching {
                ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
            }.getOrElse {
                runCatching { Instant.parse(raw) }.getOrNull()
            }
        }

        fun isWithinDays(publishedIso: String, maxAgeDays: Long, now: Instant = Instant.now()): Boolean {
            val inst = runCatching { Instant.parse(publishedIso) }.getOrNull() ?: return false
            return !inst.isBefore(now.minus(maxAgeDays, ChronoUnit.DAYS))
        }

        private fun inferSentiment(title: String): String {
            val lower = title.lowercase(Locale.ROOT)
            val pos = listOf("sube", "alza", "récord", "record", "gana", "crece", "supera", "baja el riesgo")
            val neg = listOf("cae", "baja", "desplome", "crisis", "alerta", "pierde", "inflación", "tensión")
            return when {
                pos.any { lower.contains(it) } -> "positivo"
                neg.any { lower.contains(it) } -> "negativo"
                else -> "neutral"
            }
        }

        private fun cleanText(raw: String): String {
            return raw.replace(Regex("<[^>]+>"), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }.take(24)
        }
    }
}
