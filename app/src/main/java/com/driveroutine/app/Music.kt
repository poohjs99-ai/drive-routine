package com.driveroutine.app

import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent

/**
 * Starts music in another app. Three ways, in order of preference:
 * its media session (needs notification access), a media-button broadcast
 * to the app, and finally opening the app and pressing "play" for it.
 */
object Music {
    const val YT_MUSIC = "com.google.android.apps.youtube.music"
    const val YT_MUSIC_LABEL = "YouTube Music"

    /** A music app the editor knows how to set up. */
    class App(
        val pkg: String,
        val label: String,
        /** Whether the app opens its own playlist share links. */
        val playlists: Boolean = true,
        /** Playlists everyone has: id or link to label. */
        val presets: List<Pair<String, String>> = emptyList(),
    )

    /** The music apps most used in Korea, roughly by popularity. */
    val APPS = listOf(
        App(YT_MUSIC, YT_MUSIC_LABEL, presets = listOf(
            "LM" to "좋아요 표시한 음악",
            "RDTMAK5uy_kset8DisdE7LSD4TNjEVvrKRTmG7a56sY" to "마이 슈퍼믹스",
        )),
        App("com.iloen.melon", "멜론"),
        App("com.ktmusic.geniemusic", "지니뮤직"),
        App("com.spotify.music", "스포티파이", presets = listOf("spotify:collection:tracks" to "좋아요 표시한 곡")),
        App("skplanet.musicmate", "FLO"),
        App("com.naver.vibe", "바이브(VIBE)"),
        App("com.neowiz.android.bugs", "벅스"),
        App("com.sec.android.app.music", "삼성 뮤직", playlists = false),
        App("com.apple.android.music", "Apple Music"),
        App("com.soundcloud.android", "사운드클라우드"),
    )

    fun app(pkg: String) = APPS.firstOrNull { it.pkg == pkg }

    fun installed(ctx: Context, pkg: String) = try {
        ctx.packageManager.getPackageInfo(pkg, 0); true
    } catch (e: Exception) { false }

    /** Whether the app can start playing from a search ("검색해서 재생"). */
    fun supportsSearch(ctx: Context, pkg: String) =
        ctx.packageManager.queryIntentActivities(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).setPackage(pkg), 0).isNotEmpty()

    /** First installed app of the list; YouTube Music when none is. */
    fun defaultApp(ctx: Context) = APPS.firstOrNull { installed(ctx, it.pkg) } ?: APPS[0]

    enum class Mode(val label: String) { RESUME("최근 듣던 곡"), PLAYLIST("플레이리스트"), SEARCH("검색해서 재생") }


    private fun sessions(ctx: Context): List<MediaController> = try {
        ctx.getSystemService(MediaSessionManager::class.java)
            .getActiveSessions(ComponentName(ctx, NotificationWatcher::class.java))
    } catch (e: SecurityException) { emptyList() }

    private fun session(ctx: Context, pkg: String) = sessions(ctx).firstOrNull { it.packageName == pkg }

    fun isPlaying(ctx: Context, pkg: String) = session(ctx, pkg)?.playbackState?.state == PlaybackState.STATE_PLAYING

    /** Sends play/pause to [pkg]'s own media-button receiver, which also wakes a closed app. */
    private fun mediaButton(ctx: Context, pkg: String, code: Int) {
        val t = SystemClock.uptimeMillis()
        listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
            ctx.sendBroadcast(Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg)
                .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(t, t, action, code, 0)))
        }
    }

    /** A media key to whichever app played last: what a headset button does. */
    private fun systemKey(ctx: Context, code: Int) {
        val audio = ctx.getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun waitPlaying(ctx: Context, pkg: String, ms: Long): Boolean {
        val end = SystemClock.uptimeMillis() + ms
        while (SystemClock.uptimeMillis() < end) {
            if (isPlaying(ctx, pkg)) return true
            Thread.sleep(300)
        }
        return isPlaying(ctx, pkg)
    }

    /** Resumes the last song in [pkg]. [open] starts an activity (or posts a notification). Returns how it went. */
    fun resume(ctx: Context, pkg: String, open: (Intent) -> Unit): String {
        if (!installed(ctx, pkg)) throw RuntimeException("앱이 설치돼 있지 않아요")
        session(ctx, pkg)?.let { c ->
            c.transportControls.play()
            if (waitPlaying(ctx, pkg, 2500)) return "이어 재생"
        }
        mediaButton(ctx, pkg, KeyEvent.KEYCODE_MEDIA_PLAY)
        if (waitPlaying(ctx, pkg, 3000)) return "이어 재생"
        // Last resort: bring the app up, then press play once it is the active player.
        val launch = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: throw RuntimeException("앱이 설치돼 있지 않아요")
        open(launch)
        Thread.sleep(2500)
        session(ctx, pkg)?.transportControls?.play() ?: systemKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY)
        return if (waitPlaying(ctx, pkg, 3000)) "앱을 열고 재생" else "앱을 열고 재생 신호를 보냄"
    }

    /** Turns a share link (or a preset ID) into the link that plays it in [pkg]. */
    fun playlistUri(link: String, pkg: String = YT_MUSIC): Uri {
        val t = link.trim()
        if (pkg != YT_MUSIC) {
            // Spotify web links open the app more reliably as spotify: URIs.
            Regex("open\\.spotify\\.com/(?:intl-[a-z]+/)?(playlist|album|artist|track)/([A-Za-z0-9]+)").find(t)?.let {
                return Uri.parse("spotify:${it.groupValues[1]}:${it.groupValues[2]}")
            }
            return Uri.parse(if (t.contains(":")) t else "https://$t")
        }
        val id = Regex("[?&]list=([A-Za-z0-9_-]+)").find(t)?.groupValues?.get(1)
            ?: t.takeIf { Regex("[A-Za-z0-9_-]+").matches(it) }
        return if (id != null) Uri.parse("https://music.youtube.com/watch?list=$id")
        else Uri.parse(if (t.contains("://")) t else "https://$t")
    }

    fun playlist(ctx: Context, pkg: String, link: String, open: (Intent) -> Unit): String {
        if (!installed(ctx, pkg)) throw RuntimeException("앱이 설치돼 있지 않아요")
        open(Intent(Intent.ACTION_VIEW, playlistUri(link, pkg)).setPackage(pkg))
        // Some apps only show the list; press play if nothing started.
        if (!waitPlaying(ctx, pkg, 5000)) {
            session(ctx, pkg)?.transportControls?.play() ?: systemKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY)
        }
        return "플레이리스트 재생"
    }

    fun search(ctx: Context, pkg: String, query: String, open: (Intent) -> Unit): String {
        if (!installed(ctx, pkg)) throw RuntimeException("앱이 설치돼 있지 않아요")
        open(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).setPackage(pkg)
            .putExtra(SearchManager.QUERY, query)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*"))
        return "'$query' 검색해서 재생"
    }

    /**
     * After an app was opened behind the lock screen: if it isn't playing
     * yet, press play for it. Returns true when playback was confirmed.
     */
    fun nudge(ctx: Context, pkg: String): Boolean? {
        if (waitPlaying(ctx, pkg, 4000)) return true
        session(ctx, pkg)?.transportControls?.play() ?: mediaButton(ctx, pkg, KeyEvent.KEYCODE_MEDIA_PLAY)
        if (waitPlaying(ctx, pkg, 3000)) return true
        // Without notification access we can't see the app's player state.
        return if (sessions(ctx).isEmpty()) null else false
    }

    /** Pauses whatever is playing. */
    fun pause(ctx: Context): String {
        val playing = sessions(ctx).filter { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        if (playing.isNotEmpty()) playing.forEach { it.transportControls.pause() }
        else systemKey(ctx, KeyEvent.KEYCODE_MEDIA_PAUSE)
        return "음악 일시정지"
    }
}
