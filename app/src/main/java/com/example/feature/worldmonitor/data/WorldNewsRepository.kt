package com.example.feature.worldmonitor.data

import android.util.Xml
import com.example.feature.worldmonitor.model.MonitorCategory
import com.example.feature.worldmonitor.model.NewsArticle
import com.example.feature.worldmonitor.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Fetches REAL global headlines from free, authoritative public RSS feeds (BBC, UN News)
 * with zero API keys, deduplication, country ISO tagging, and transparent verification labels.
 */
class WorldNewsRepository(
    private val directory: CountryDirectory,
    private val cache: WorldMonitorCache
) {
    private data class FeedSource(
        val name: String,
        val url: String,
        val category: MonitorCategory,
        val defaultStatus: VerificationStatus
    )

    private val feeds = listOf(
        FeedSource("BBC World", "https://feeds.bbci.co.uk/news/world/rss.xml", MonitorCategory.TOP_NEWS, VerificationStatus.CONFIRMED),
        FeedSource("UN News", "https://news.un.org/feed/subscribe/en/news/all/rss.xml", MonitorCategory.RELATIONS, VerificationStatus.CONFIRMED),
        FeedSource("BBC Tech", "https://feeds.bbci.co.uk/news/technology/rss.xml", MonitorCategory.TECH, VerificationStatus.CONFIRMED),
        FeedSource("BBC Business", "https://feeds.bbci.co.uk/news/business/rss.xml", MonitorCategory.ECONOMY, VerificationStatus.CONFIRMED),
        FeedSource("BBC Science", "https://feeds.bbci.co.uk/news/science_and_environment/rss.xml", MonitorCategory.SCIENCE, VerificationStatus.CONFIRMED),
        FeedSource("BBC Sport", "https://feeds.bbci.co.uk/sport/rss.xml", MonitorCategory.SPORTS, VerificationStatus.CONFIRMED)
    )

    data class FetchOutcome(
        val articles: List<NewsArticle>,
        val fromCache: Boolean,
        val error: String? = null
    )

    suspend fun loadNews(forceRefresh: Boolean = false): FetchOutcome = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val cached = cache.readNews()
            if (cached != null && (System.currentTimeMillis() - cached.savedAtMs) < 10 * 60_000L) {
                val parsed = decodeCache(cached.json)
                if (parsed.isNotEmpty()) {
                    return@withContext FetchOutcome(parsed, fromCache = true)
                }
            }
        }

        val collected = mutableListOf<NewsArticle>()
        val errors = mutableListOf<String>()

        feeds.forEach { feed ->
            runCatching { parseRss(httpGet(feed.url), feed) }
                .onSuccess { collected.addAll(it) }
                .onFailure { errors.add("${feed.name}: ${it.localizedMessage ?: "unavailable"}") }
        }

        val deduped = collected
            .distinctBy { it.title.lowercase().replace(Regex("[^a-z0-9]"), "") }
            .sortedByDescending { it.timestampMs }
            .take(120)

        if (deduped.isNotEmpty()) {
            cache.saveNews(encodeCache(deduped))
            FetchOutcome(
                articles = deduped,
                fromCache = false,
                error = errors.takeIf { it.isNotEmpty() && errors.size == feeds.size }?.joinToString(" • ")
            )
        } else {
            val fallback = cache.readNews()?.let { decodeCache(it.json) }.orEmpty()
            FetchOutcome(
                articles = fallback,
                fromCache = fallback.isNotEmpty(),
                error = errors.joinToString(" • ").ifBlank { "Unable to fetch live news feeds." }
            )
        }
    }

    private fun parseRss(xml: String, source: FeedSource): List<NewsArticle> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val items = mutableListOf<NewsArticle>()
        var inItem = false
        var title = ""
        var desc = ""
        var link = ""
        var pubDate = ""
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT && items.size < 24) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    "item", "entry" -> {
                        inItem = true
                        title = ""; desc = ""; link = ""; pubDate = ""
                    }
                    "title" -> if (inItem) title = runCatching { parser.nextText() }.getOrDefault("")
                    "description", "summary" -> if (inItem) desc = runCatching { parser.nextText() }.getOrDefault("")
                    "link" -> if (inItem) {
                        val href = parser.getAttributeValue(null, "href")
                        link = if (!href.isNullOrBlank()) href else runCatching { parser.nextText() }.getOrDefault("")
                    }
                    "pubdate", "updated" -> if (inItem) pubDate = runCatching { parser.nextText() }.getOrDefault("")
                }
                XmlPullParser.END_TAG -> if (inItem && (parser.name.lowercase() == "item" || parser.name.lowercase() == "entry")) {
                    inItem = false
                    val cleanTitle = stripHtml(title).trim()
                    val cleanDesc = stripHtml(desc).trim()
                    if (cleanTitle.isNotEmpty()) {
                        val country = directory.findByNameOrAlias("$cleanTitle $cleanDesc")
                        val category = classifyCategory("$cleanTitle $cleanDesc", source.category)
                        val verification = classifyVerification(cleanTitle, source.defaultStatus)
                        val ts = parseDateMs(pubDate)
                        val label = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(ts))
                        items.add(
                            NewsArticle(
                                id = "${source.name}_${cleanTitle.hashCode()}",
                                title = cleanTitle,
                                summary = cleanDesc.take(240),
                                source = source.name,
                                publishedLabel = label,
                                timestampMs = ts,
                                url = link.trim(),
                                category = category,
                                countryIso2 = country?.iso2,
                                continent = country?.continent,
                                verification = verification
                            )
                        )
                    }
                }
            }
            event = parser.next()
        }
        return items
    }

    private fun classifyCategory(text: String, fallback: MonitorCategory): MonitorCategory {
        val lower = text.lowercase()
        return when {
            listOf("earthquake", "flood", "hurricane", "cyclone", "wildfire", "volcano", "tsunami", "storm").any { it in lower } ->
                MonitorCategory.DISASTERS
            listOf("election", "parliament", "president", "minister", "senate", "policy").any { it in lower } ->
                MonitorCategory.POLITICS
            listOf("climate", "emissions", "deforestation", "renewable", "drought").any { it in lower } ->
                MonitorCategory.ENVIRONMENT
            else -> fallback
        }
    }

    private fun classifyVerification(title: String, defaultStatus: VerificationStatus): VerificationStatus {
        val lower = title.lowercase()
        return when {
            listOf("unconfirmed", "rumour", "rumor", "alleged", "claims").any { it in lower } ->
                VerificationStatus.UNVERIFIED
            listOf("breaking", "developing", "live:", "latest", "updates").any { it in lower } ->
                VerificationStatus.DEVELOPING
            else -> defaultStatus
        }
    }

    private fun parseDateMs(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in formats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(raw.trim())
                if (parsed != null) return parsed.time
            }
        }
        return System.currentTimeMillis()
    }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")

    private fun encodeCache(items: List<NewsArticle>): String {
        val arr = JSONArray()
        items.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("summary", n.summary)
                    put("source", n.source)
                    put("publishedLabel", n.publishedLabel)
                    put("timestampMs", n.timestampMs)
                    put("url", n.url)
                    put("category", n.category.name)
                    put("countryIso2", n.countryIso2 ?: "")
                    put("continent", n.continent ?: "")
                    put("verification", n.verification.name)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCache(raw: String): List<NewsArticle> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    NewsArticle(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        summary = o.optString("summary"),
                        source = o.optString("source"),
                        publishedLabel = o.optString("publishedLabel"),
                        timestampMs = o.optLong("timestampMs"),
                        url = o.optString("url"),
                        category = runCatching { MonitorCategory.valueOf(o.optString("category")) }.getOrDefault(MonitorCategory.TOP_NEWS),
                        countryIso2 = o.optString("countryIso2").ifBlank { null },
                        continent = o.optString("continent").ifBlank { null },
                        verification = runCatching { VerificationStatus.valueOf(o.optString("verification")) }.getOrDefault(VerificationStatus.CONFIRMED)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9_000
            readTimeout = 11_000
            setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
            setRequestProperty("User-Agent", "AftabianJarvisAndroid/1.0")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }
}
