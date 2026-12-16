package com.driveroutine.app

import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime

data class Video(
    val id: String,
    val title: String,
    val channel: String,
    val published: OffsetDateTime,
    val isShort: Boolean,
)

/**
 * Talks to YouTube without an API key: channel pages to resolve @handles,
 * and each channel's public RSS feed to list its newest uploads.
 */
object YouTube {
    private val CHANNEL_ID = Regex("UC[\\w-]{22}")

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 7000
        conn.readTimeout = 7000
        conn.setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        )
        conn.setRequestProperty("Accept-Language", "ko-KR,ko;q=0.9,en;q=0.8")
        conn.setRequestProperty("Cookie", "CONSENT=YES+1; SOCS=CAI")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw RuntimeException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Accepts "@handle", "handle", a channel ID (UC...), or any youtube.com
     * channel URL, and returns the channel's ID and name.
     */
    fun resolveChannel(input: String): Channel {
        val s = input.trim().removeSuffix("/")
        require(s.isNotEmpty()) { "채널을 입력해 주세요" }

        val directId = when {
            Regex("^UC[\\w-]{22}$").matches(s) -> s
            s.contains("/channel/") -> CHANNEL_ID.find(s.substringAfter("/channel/"))?.value
            else -> null
        }
        val id = directId ?: run {
            val url = when {
                s.startsWith("http://") || s.startsWith("https://") ->
                    s.replace("://m.youtube.com", "://www.youtube.com")
                s.contains("youtube.com/") -> "https://" + s.substringAfter("://").replace("m.youtube.com", "www.youtube.com")
                else -> "https://www.youtube.com/@" + Uri.encode(s.removePrefix("@"))
            }
            val html = get(url)
            Regex("<link rel=\"canonical\" href=\"https://www\\.youtube\\.com/channel/(UC[\\w-]{22})\"")
                .find(html)?.groupValues?.get(1)
                ?: Regex("\"externalId\":\"(UC[\\w-]{22})\"").find(html)?.groupValues?.get(1)
                ?: Regex("<meta itemprop=\"(?:channelId|identifier)\" content=\"(UC[\\w-]{22})\"")
                    .find(html)?.groupValues?.get(1)
                ?: throw RuntimeException("채널을 찾지 못했어요")
        }
        val (name, _) = fetchFeed(id)
        return Channel(id, name.ifBlank { id })
    }

    /** Returns the channel name and its most recent uploads (about 15). */
    fun fetchFeed(channelId: String): Pair<String, List<Video>> {
        val xml = get("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(StringReader(xml))

        var channelName = ""
        val videos = mutableListOf<Video>()
        var inEntry = false
        var id = ""; var title = ""; var published = ""; var link = ""; var author = ""
        var inAuthor = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "entry" -> {
                        inEntry = true
                        id = ""; title = ""; published = ""; link = ""; author = ""
                    }
                    "author" -> inAuthor = true
                    "videoId" -> if (inEntry) id = parser.nextText().trim()
                    "title" -> {
                        // media:group also has a <media:title>; only take the Atom one.
                        if (parser.namespace == "http://www.w3.org/2005/Atom") {
                            val t = parser.nextText().trim()
                            if (inEntry) title = t else if (channelName.isEmpty()) channelName = t
                        }
                    }
                    "name" -> if (inAuthor && inEntry) author = parser.nextText().trim()
                    "published" -> if (inEntry) published = parser.nextText().trim()
                    "link" -> if (inEntry && parser.getAttributeValue(null, "rel") == "alternate") {
                        link = parser.getAttributeValue(null, "href") ?: ""
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "author" -> inAuthor = false
                    "entry" -> {
                        inEntry = false
                        val date = try { OffsetDateTime.parse(published) } catch (e: Exception) { null }
                        if (id.isNotEmpty() && date != null) {
                            videos += Video(
                                id = id,
                                title = title,
                                channel = author.ifBlank { channelName },
                                published = date,
                                isShort = link.contains("/shorts/"),
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        return channelName to videos
    }
}
