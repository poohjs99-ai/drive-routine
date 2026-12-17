package com.driveroutine.app

import android.content.Context
import android.location.Geocoder
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.Locale

/** Turns what the user typed or pasted (address, place name, map link, coordinates) into a position. */
object Geo {
    class Spot(val lat: Double, val lng: Double, val label: String)

    private val patterns = listOf(
        Regex("@(-?\\d{1,2}\\.\\d+),(-?\\d{1,3}\\.\\d+)"),                       // google …/@37.5,127.0,17z
        Regex("!3d(-?\\d{1,2}\\.\\d+)!4d(-?\\d{1,3}\\.\\d+)"),                   // google …data=!3d37.5!4d127.0
        Regex("[?&](?:q|ll|query|center|daddr|destination)=(-?\\d{1,2}\\.\\d+),\\s*\\+?(-?\\d{1,3}\\.\\d+)"),
        Regex("geo:(-?\\d{1,2}\\.\\d+),(-?\\d{1,3}\\.\\d+)"),
        Regex("[?&]lat=(-?\\d{1,2}\\.\\d+)&(?:lng|lon)=(-?\\d{1,3}\\.\\d+)"),
        Regex("^\\s*(-?\\d{1,2}\\.\\d+)\\s*,\\s*(-?\\d{1,3}\\.\\d+)\\s*$"),       // plain "37.5, 127.0"
    )

    fun coordsIn(text: String): Pair<Double, Double>? {
        val t = try { URLDecoder.decode(text, "UTF-8") } catch (e: Exception) { text }
        for (p in patterns) {
            val m = p.find(t) ?: continue
            val lat = m.groupValues[1].toDouble(); val lng = m.groupValues[2].toDouble()
            if (lat in -90.0..90.0 && lng in -180.0..180.0) return lat to lng
        }
        return null
    }

    /** A place name inside a map link, e.g. google …/place/스타벅스+강남점/… or ?q=스타벅스. */
    private fun nameIn(url: String): String? {
        val t = try { URLDecoder.decode(url, "UTF-8") } catch (e: Exception) { url }
        return (Regex("/place/([^/@?]+)").find(t) ?: Regex("[?&](?:q|query)=([^&]+)").find(t))
            ?.groupValues?.get(1)?.replace('+', ' ')?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Follows a short link (maps.app.goo.gl, naver.me, kko.to…) to the address it stands for. */
    private fun expand(link: String): List<String> {
        val seen = mutableListOf(link)
        var url = link
        repeat(8) {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 8000; conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile")
            try {
                val next = conn.getHeaderField("Location")
                if (conn.responseCode !in 300..399 || next == null) return seen
                url = URL(URL(url), next).toString()
                seen += url
            } finally { conn.disconnect() }
        }
        return seen
    }

    /** Call on a background thread. Best matches first; empty when nothing was found. */
    fun resolve(ctx: Context, input: String): List<Spot> {
        val text = input.trim()
        if (text.isEmpty()) return emptyList()
        coordsIn(text)?.let { (lat, lng) -> return listOf(Spot(lat, lng, address(ctx, lat, lng) ?: "붙여넣은 좌표")) }

        val link = Regex("https?://\\S+").find(text)?.value
        if (link != null) {
            val urls = try { expand(link) } catch (e: Exception) { listOf(link) }
            urls.firstNotNullOfOrNull { coordsIn(it) }?.let { (lat, lng) ->
                return listOf(Spot(lat, lng, urls.firstNotNullOfOrNull { nameIn(it) } ?: address(ctx, lat, lng) ?: "지도 링크 위치"))
            }
            val name = urls.firstNotNullOfOrNull { nameIn(it) } ?: return emptyList()
            return search(ctx, name)
        }
        return search(ctx, text)
    }

    @Suppress("DEPRECATION")
    private fun search(ctx: Context, query: String): List<Spot> = try {
        if (!Geocoder.isPresent()) emptyList()
        else Geocoder(ctx, Locale.KOREA).getFromLocationName(query, 5).orEmpty()
            .map { a -> Spot(a.latitude, a.longitude, a.getAddressLine(0) ?: query) }
    } catch (e: Exception) { emptyList() }

    /** Street address for a position, or null offline. Call on a background thread. */
    @Suppress("DEPRECATION")
    fun address(ctx: Context, lat: Double, lng: Double): String? = try {
        if (!Geocoder.isPresent()) null
        else Geocoder(ctx, Locale.KOREA).getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0)
            ?.removePrefix("대한민국 ")
    } catch (e: Exception) { null }
}
