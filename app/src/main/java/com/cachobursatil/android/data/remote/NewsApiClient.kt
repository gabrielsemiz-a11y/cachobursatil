package com.cachobursatil.android.data.remote

import com.cachobursatil.android.data.local.NewsItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class NewsApiClient(private val client: OkHttpClient) {

    suspend fun fetchRecentNews(ticker: String? = null): List<NewsItemEntity> = withContext(Dispatchers.IO) {
        val cleanTicker = ticker?.trim()?.uppercase().orEmpty()
        val query = if (cleanTicker.isNotBlank()) {
            URLEncoder.encode("$cleanTicker bolsa acciones mercado", "UTF-8")
        } else {
            URLEncoder.encode("bolsa argentina merval cedears bonos economia", "UTF-8")
        }

        val feeds = listOf(
            "Google Finanzas" to "https://news.google.com/rss/search?q=$query&hl=es-419&gl=AR&ceid=AR:es-419",
            "Ámbito Finanzas" to "https://www.ambito.com/rss/pages/finanzas.xml",
            "Ámbito Economía" to "https://www.ambito.com/rss/pages/economia.xml",
            "Cronista Finanzas" to "https://www.cronista.com/files/rss/finanzas-mercados.xml"
        )

        val cutoff = Instant.now().minus(3, ChronoUnit.DAYS)
        val nowIso = Instant.now().toString()

        val allItems = coroutineScope {
            feeds.map { (source, url) ->
                async {
                    runCatching { fetchSingleFeed(source, url, cutoff, nowIso, cleanTicker) }
                        .getOrElse { emptyList() }
                }
            }.awaitAll().flatten()
        }

        allItems
            .distinctBy { it.titulo.lowercase().take(70) }
            .sortedByDescending { it.publicadaEn }
            .take(30)
    }

    private suspend fun fetchSingleFeed(
        source: String,
        url: String,
        cutoff: Instant,
        nowIso: String,
        requestedTicker: String
    ): List<NewsItemEntity> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CachoBursatilAndroid/4.0")
            .build()

        val xml = client.executeCancellable(req).use { res ->
            if (!res.isSuccessful) return emptyList()
            res.body?.string().orEmpty()
        }
        if (xml.isBlank()) return emptyList()

        val itemRegex = Regex("<item>([\\s\\S]*?)</item>", RegexOption.IGNORE_CASE)
        val result = mutableListOf<NewsItemEntity>()

        for (match in itemRegex.findAll(xml).take(12)) {
            val block = match.groupValues[1]
            val title = extractTag(block, "title").cleanHtml()
            val link = extractTag(block, "link").cleanHtml()
            val pubRaw = extractTag(block, "pubDate").cleanHtml()
            val desc = extractTag(block, "description").cleanHtml().take(220)
            if (title.isBlank() || link.isBlank()) continue

            val pubInstant = parseRssDate(pubRaw) ?: Instant.now()
            if (pubInstant.isBefore(cutoff)) continue

            val sentiment = inferSentiment("$title $desc")
            val mentionsTicker = requestedTicker.isNotBlank() &&
                (title.uppercase().contains(requestedTicker) || desc.uppercase().contains(requestedTicker))
            val tagCsv = when {
                mentionsTicker -> requestedTicker
                source == "Google Finanzas" && requestedTicker.isNotBlank() -> requestedTicker
                else -> "MERCADO"
            }

            result.add(
                NewsItemEntity(
                    id = sha1Short("$title|$link"),
                    titulo = title,
                    fuente = source,
                    url = link,
                    publicadaEn = pubInstant.toString(),
                    resumen = desc,
                    sesgo = sentiment,
                    activosCsv = tagCsv,
                    guardadaEn = nowIso
                )
            )
        }
        return result
    }

    fun selectTopRelevantForRag(
        ticker: String,
        allNews: List<NewsItemEntity>,
        limit: Int = 3
    ): List<NewsItemEntity> {
        val clean = ticker.trim().uppercase()
        return allNews
            .map { item ->
                val text = "${item.titulo} ${item.resumen}".uppercase()
                var score = 0
                if (clean.isNotBlank() && text.contains(clean)) score += 10
                if (clean.isNotBlank() && item.activosCsv.uppercase().contains(clean)) score += 6
                if (item.sesgo != "Neutral") score += 2
                item to score
            }
            .sortedWith(compareByDescending<Pair<NewsItemEntity, Int>> { it.second }.thenByDescending { it.first.publicadaEn })
            .take(limit)
            .map { it.first }
    }

    private fun extractTag(block: String, tag: String): String {
        val regex = Regex("<$tag[^>]*>([\\s\\S]*?)</$tag>", RegexOption.IGNORE_CASE)
        return regex.find(block)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun String.cleanHtml(): String {
        return this
            .replace(Regex("<!\\[CDATA\\[|\\]\\]>"), "")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseRssDate(raw: String): Instant? {
        if (raw.isBlank()) return null
        return runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant() }.getOrNull()
            ?: runCatching { Instant.parse(raw) }.getOrNull()
    }

    private fun inferSentiment(text: String): String {
        val lower = text.lowercase()
        val negHits = listOf("cae", "caída", "baja", "pérdida", "riesgo", "crisis", "desplome", "recorte", "déficit", "inflación sube")
            .count { lower.contains(it) }
        val posHits = listOf("sube", "suba", "récord", "crece", "ganancia", "superávit", "repunte", "alza", "acuerdo", "impulso")
            .count { lower.contains(it) }
        return when {
            negHits > posHits -> "Negativa"
            posHits > negHits -> "Positiva"
            else -> "Neutral"
        }
    }

    private fun sha1Short(input: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        return md.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
    }
}
