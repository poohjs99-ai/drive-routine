package com.driveroutine.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the GitHub repository's latest release (tag "v<versionCode>").
 * The app never installs anything itself: it only opens the download in the
 * browser, and Android's own installer takes it from there.
 */
object Updater {
    data class Release(val versionCode: Int, val apkUrl: String, val notes: String)

    val configured get() = BuildConfig.UPDATE_REPO.isNotBlank()

    fun check(): Release? {
        if (!configured) return null
        val conn = URL("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest")
            .openConnection() as HttpURLConnection
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.connectTimeout = 8000; conn.readTimeout = 8000
        val json = try {
            if (conn.responseCode != 200) return null
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally { conn.disconnect() }

        val code = json.optString("tag_name").filter { it.isDigit() }.toIntOrNull() ?: return null
        if (code <= BuildConfig.VERSION_CODE) return null
        val apk = json.optJSONArray("assets").objects().firstOrNull { it.optString("name").endsWith(".apk") }
            ?: return null
        return Release(code, apk.getString("browser_download_url"), json.optString("body"))
    }
}
