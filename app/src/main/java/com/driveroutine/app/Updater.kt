package com.driveroutine.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the GitHub repository's latest release (tag "v<versionCode>") and
 * installs its APK in place. Android still asks the user to confirm.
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
        val assets = json.optJSONArray("assets").objects()
        val apk = assets.firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
        return Release(code, apk.getString("browser_download_url"), json.optString("body"))
    }

    /** Downloads the APK into an installer session and asks Android to install it. */
    fun install(ctx: Context, release: Release) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            var url = URL(release.apkUrl)
            var conn: HttpURLConnection
            // GitHub redirects downloads to another host; follow by hand.
            while (true) {
                conn = url.openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 15000; conn.readTimeout = 30000
                val code = conn.responseCode
                if (code in 300..399) { url = URL(url, conn.getHeaderField("Location")); conn.disconnect(); continue }
                if (code != 200) throw RuntimeException("다운로드 실패 (HTTP $code)")
                break
            }
            conn.inputStream.use { input ->
                session.openWrite("update.apk", 0, conn.contentLengthLong.coerceAtLeast(-1)).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            conn.disconnect()
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val pi = PendingIntent.getBroadcast(ctx, sessionId, Intent(ctx, InstallReceiver::class.java), flags)
            session.commit(pi.intentSender)
        }
    }
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> {}
            else -> Store.log(context, "업데이트 실패: ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
        }
    }
}
