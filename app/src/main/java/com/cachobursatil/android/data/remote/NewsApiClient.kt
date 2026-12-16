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

    suspend fun fetchRecentNews(
        ticker: String? = null,
        assetType: String = ""
    ): List<NewsItemEntity> = withContext(Dispatchers.IO) {
        val cleanTicker = ticker?.trim()?.uppercase().orEmpty()
        val isUsOrCedear = assetType.equals("CEDEAR", ignoreCase = true) ||
            (cleanTicker.isNotBlank() &&
                !assetType.equals("BONO", ignoreCase = true) &&
                !assetType.equals("LETRA", ignoreCase = true) &&
                !assetType.equals("ON", ignoreCase = true) &&
                !assetType.equals("ACCION", ignoreCase = true) &&
                cleanTicker.none { it.isDigit() })

        val feeds = mutableListOf<Pair<String, String>>()

        if (cleanTicker.isNotBlank()) {
            val qEs = URLEncoder.encode("$cleanTicker bolsa acciones mercado Investing", "UTF-8")
            feeds += "Google Finanzas ES" to "https://news.google.com/rss/search?q=$qEs&hl=es-419&gl=AR&ceid=AR:es-419"

            if (isUsOrCedear) {
                val qUs = URLEncoder.encode(
                    "$cleanTicker stock OR earnings OR CNBC OR Benzinga OR Zacks OR MarketScreener",
                    "UTF-8"
                )
                val qGeo = URLEncoder.encode(
                    "$cleanTicker tariff OR China OR oil OR war OR Fed OR chip OR geopolitics",
                    "UTF-8"
                )
                feeds += "Yahoo Finance" to "https://feeds.finance.yahoo.com/rss/2.0/headline?s=$cleanTicker&region=US&lang=en-US"
                feeds += "Wall Street News" to "https://news.google.com/rss/search?q=$qUs&hl=en-US&gl=US&ceid=US:en"
                feeds += "Geopolítica & Sector" to "https://news.google.com/rss/search?q=$qGeo&hl=en-US&gl=US&ceid=US:en"
            } else {
                feeds += "Ámbito Finanzas" to "https://www.ambito.com/rss/pages/finanzas.xml"
                feeds += "Cronista Finanzas" to "https://www.cronista.com/files/rss/finanzas-mercados.xml"
            }
        } else {
            val qGen = URLEncoder.encode("bolsa argentina merval cedears bonos economia", "UTF-8")
            val qUsGen = URLEncoder.encode("Wall Street Fed rates oil China chips stocks CNBC Benzinga", "UTF-8")
            feeds += "Google Finanzas ES" to "https://news.google.com/rss/search?q=$qGen&hl=es-419&gl=AR&ceid=AR:es-419"
            feeds += "Wall Street News" to "https://news.google.com/rss/search?q=$qUsGen&hl=en-US&gl=US&ceid=US:en"
            feeds += "Ámbito Finanzas" to "https://www.ambito.com/rss/pages/finanzas.xml"
            feeds += "Ámbito Economía" to "https://www.ambito.com/rss/pages/economia.xml"
            feeds += "Cronista Finanzas" to "https://www.cronista.com/files/rss/finanzas-mercados.xml"
        }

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
        defaultSource: String,
        url: String,
        cutoff: Instant,
        nowIso: String,
        requestedTicker: String
    ): List<NewsItemEntity> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) CachoBursatil/4.0")
            .build()

        val xml = client.executeCancellable(req).use { res ->
            if (!res.isSuccessful) return emptyList()
            res.body?.string().orEmpty()
        }
        if (xml.isBlank()) return emptyList()

        val itemRegex = Regex("""<item>([\s\S]*?)</item>""", RegexOption.IGNORE_CASE)
        val result = mutableListOf<NewsItemEntity>()

        for (match in itemRegex.findAll(xml).take(12)) {
            val block = match.groupValues[1]
            val rawTitle = extractTag(block, "title").cleanHtml()
            val link = extractTag(block, "link").cleanHtml()
            val pubRaw = extractTag(block, "pubDate").cleanHtml()
            val desc = extractTag(block, "description").cleanHtml().take(240)
            val xmlSource = extractTag(block, "source").cleanHtml()
            if (rawTitle.isBlank() || link.isBlank()) continue

            val (cleanTitle, realSource) = splitTitleAndSource(rawTitle, xmlSource, defaultSource)
            val pubInstant = parseRssDate(pubRaw) ?: Instant.now()
            if (pubInstant.isBefore(cutoff)) continue

            val sentiment = inferSentiment("$cleanTitle $desc")
            val mentionsTicker = requestedTicker.isNotBlank() &&
                (cleanTitle.uppercase().contains(requestedTicker) || desc.uppercase().contains(requestedTicker))
            val tagCsv = when {
                defaultSource == "Geopolítica & Sector" -> if (mentionsTicker) "$requestedTicker,GEOPOLITICA" else "GEOPOLITICA"
                mentionsTicker -> requestedTicker
                defaultSource in setOf("Google Finanzas ES", "Wall Street News", "Yahoo Finance") && requestedTicker.isNotBlank() -> requestedTicker
                else -> "MERCADO"
            }

            result.add(
                NewsItemEntity(
                    id = sha1Short("$cleanTitle|$link"),
                    titulo = cleanTitle,
                    fuente = realSource,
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

    private fun splitTitleAndSource(rawTitle: String, xmlSource: String, defaultSource: String): Pair<String, String> {
        val parts = rawTitle.split(" - ")
        if (parts.size >= 2 && parts.last().length in 2..36) {
            val src = xmlSource.ifBlank { parts.last().trim() }
            val title = parts.dropLast(1).joinToString(" - ").trim()
            return title.ifBlank { rawTitle } to src
        }
        return rawTitle to xmlSource.ifBlank { defaultSource }
    }

    fun selectTopRelevantForRag(
        ticker: String,
        allNews: List<NewsItemEntity>,
        limit: Int = 5
    ): List<NewsItemEntity> {
        val clean = ticker.trim().uppercase()
        val premiumSources = listOf("CNBC", "BENZINGA", "ZACKS", "INVESTING", "MARKETSCREENER", "REUTERS", "YAHOO", "BLOOMBERG", "SEMAFOR", "ÁMBITO", "CRONISTA")
        return allNews
            .map { item ->
                val text = "${item.titulo} ${item.resumen}".uppercase()
                val srcUp = item.fuente.uppercase()
                var score = 0
                if (clean.isNotBlank() && text.contains(clean)) score += 10
                if (item.activosCsv.contains("GEOPOLITICA")) score += 4
                if (premiumSources.any { srcUp.contains(it) }) score += 5
                if (item.sesgo != "NEUTRAL") score += 2
                score to item
            }
            .sortedByDescending { it.first }
            .map { it.second }
            .take(limit)
    }

    private fun extractTag(block: String, tag: String): String {
        val regex = Regex("""<$tag(?:\s[^>]*)?>([\s\S]*?)</$tag>""", RegexOption.IGNORE_CASE)
        val raw = regex.find(block)?.groupValues?.getOrNull(1).orEmpty()
        return raw
            .replace(Regex("""<!\[CDATA\[([\s\S]*?)]]>""", RegexOption.IGNORE_CASE), "$1")
            .trim()
    }

    private fun String.cleanHtml(): String =
        this.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun parseRssDate(raw: String): Instant? {
        if (raw.isBlank()) return null
        return runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant() }.getOrNull()
            ?: runCatching { Instant.parse(raw) }.getOrNull()
    }

    private fun inferSentiment(text: String): String {
        val low = text.lowercase()
        val pos = listOf("sube", "alza", "récord", "record", "ganancia", "supera", "rally", "compra", "crece", "expansión", "surge", "beat", "upgrade", "bull", "soar", "rally")
        val neg = listOf("cae", "baja", "pérdida", "perdida", "riesgo", "crisis", "alerta", "desplome", "venta", "caída", "recesión", "plunge", "fall", "low", "downgrade", "bear", "miss", "tariff", "war", "sanction", "ban")
        val pCount = pos.count { low.contains(it) }
        val nCount = neg.count { low.contains(it) }
        return when {
            pCount > nCount -> "POSITIVO"
            nCount > pCount -> "NEGATIVO"
            else -> "NEUTRAL"
        }
    }

    private fun sha1Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }
}
