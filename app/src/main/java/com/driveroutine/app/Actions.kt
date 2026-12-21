package com.driveroutine.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.os.Build
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

object Actions {
    data class Result(val done: Boolean, val message: String)

    const val CHANNEL_ROUTINE = "routine"
    private val notifId = AtomicInteger(100)

    fun run(ctx: Context, a: Action, fromForeground: Boolean): Result = when (a.type) {
        ActionType.YOUTUBE_TODAY -> {
            val v = findVideo(a)
            if (v == null) Result(false, "오늘 올라온 영상 없음")
            else {
                val music = a.player == "YT_MUSIC" && Music.installed(ctx, Music.YT_MUSIC)
                val intent = if (music) Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=${v.id}"))
                    .setPackage(Music.YT_MUSIC) else youtubeIntent(v.id)
                val how = openScreen(ctx, intent, fromForeground, "▶ ${v.channel}", v.title, a.lockMode,
                    playPkg = if (music) Music.YT_MUSIC else "com.google.android.youtube")
                Result(true, (if (music) "유튜브 뮤직" else "유튜브") + " 재생: [${v.channel}] ${v.title} ($how)")
            }
        }
        ActionType.LAUNCH_APP -> {
            val intent = ctx.packageManager.getLaunchIntentForPackage(a.pkg)
            if (intent == null) Result(false, "앱을 찾을 수 없음: ${a.appLabel}")
            else {
                val how = openScreen(ctx, intent, fromForeground, a.appLabel, "눌러서 열기", a.lockMode)
                Result(true, "${a.appLabel} 실행 ($how)")
            }
        }
        ActionType.OPEN_URL -> {
            if (a.url.isBlank()) Result(false, "링크가 비어 있음")
            else {
                val url = if (a.url.contains("://")) a.url.trim() else "https://" + a.url.trim()
                val how = openScreen(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)), fromForeground, "링크 열기", url, a.lockMode)
                Result(true, "링크 열기 ($how)")
            }
        }
        ActionType.SOUND_MODE -> {
            val audio = ctx.getSystemService(AudioManager::class.java)
            try {
                audio.ringerMode = a.ringerMode
                Result(true, "소리 모드 → ${Action.ringerLabel(a.ringerMode)}")
            } catch (e: SecurityException) {
                Result(false, "소리 모드 실패: '방해 금지 권한'을 허용해 주세요")
            }
        }
        ActionType.MEDIA_VOLUME -> {
            val audio = ctx.getSystemService(AudioManager::class.java)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(max * a.volume / 100f), 0)
            Result(true, "미디어 볼륨 ${a.volume}%")
        }
        ActionType.NOTIFY -> {
            notify(ctx, "나만의 루틴", a.text.ifBlank { "루틴이 실행됐어요" }, null)
            Result(true, "알림: ${a.text}")
        }
        ActionType.MUSIC -> {
            val open = { i: Intent -> openScreen(ctx, i, fromForeground, "🎵 ${a.musicApp}", "눌러서 음악 재생", a.lockMode); Unit }
            val msg = when (a.music) {
                Music.Mode.RESUME -> Music.resume(ctx, a.musicPkg, open)
                Music.Mode.PLAYLIST ->
                    if (a.url.isBlank()) throw RuntimeException("플레이리스트 링크가 없어요")
                    else Music.playlist(ctx, a.musicPkg, a.url, open)
                Music.Mode.SEARCH ->
                    if (a.text.isBlank()) throw RuntimeException("검색어가 없어요")
                    else Music.search(ctx, a.musicPkg, a.text, open)
            }
            Result(true, "${a.musicApp} $msg")
        }
        ActionType.MUSIC_PAUSE -> Result(true, Music.pause(ctx))
        ActionType.NAVIGATE -> {
            if (a.lat.isNaN()) Result(false, "목적지가 없어요")
            else {
                val pkg = a.pkg.takeIf { Music.installed(ctx, it) } ?: Navi.installed(ctx).firstOrNull()?.pkg
                if (pkg == null) Result(false, "길안내 앱이 없어요")
                else {
                    val how = openScreen(ctx, Navi.intent(ctx, pkg, a.lat, a.lng, a.text), fromForeground,
                        "🧭 ${a.text}", "눌러서 길안내 시작", a.lockMode)
                    Result(true, "길안내: ${a.text} ($how)")
                }
            }
        }
        ActionType.PARK -> {
            val loc = PhoneState.location(ctx)
            if (loc == null) Result(false, "주차 위치를 못 찾았어요 (위치 권한·GPS 확인)")
            else {
                val address = Geo.address(ctx, loc.latitude, loc.longitude) ?: ""
                Parking.save(ctx, loc.latitude, loc.longitude, address)
                notify(ctx, "🅿️ 주차 위치를 저장했어요", address.ifBlank { "눌러서 지도에서 보기" },
                    Parking.get(ctx)?.let { Parking.mapIntent(it) })
                Result(true, "주차 위치 저장" + if (address.isNotBlank()) " ($address)" else "")
            }
        }
        ActionType.SPEAK -> {
            val text = Briefing.compose(ctx, a)
            if (text.isBlank()) Result(false, "읽어줄 내용이 없어요")
            else if (Speech.say(ctx, text)) Result(true, "읽어줌: ${text.take(60)}")
            else Result(false, "음성 읽기를 쓸 수 없어요 (TTS 엔진 확인)")
        }
        ActionType.WAIT -> Result(true, "")
        ActionType.SLEEP_TIMER -> {
            Later.sleepTimer(ctx, a.seconds)
            Result(true, "💤 ${Action.durationLabel(a.seconds)} 뒤 음악 끄기 예약")
        }
    }

    // ------------------------------------------------------------- restore

    /**
     * Where media sound goes now. Android keeps a separate media volume for
     * each output (phone speaker, earphones, car), so a saved volume is only
     * put back on the output it was read from.
     */
    fun audioRoute(ctx: Context): String {
        val types = ctx.getSystemService(AudioManager::class.java)
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type }.toSet()
        val bt = mutableSetOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        if (Build.VERSION.SDK_INT >= 31) bt += setOf(AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER)
        return when {
            types.any { it in bt } -> "bt"
            types.any { it == AudioDeviceInfo.TYPE_WIRED_HEADSET || it == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it == AudioDeviceInfo.TYPE_USB_HEADSET } -> "wired"
            else -> "speaker"
        }
    }

    /** The sound settings this routine changes, saved so they can be put back. */
    fun snapshot(ctx: Context, r: Routine): org.json.JSONObject {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val o = org.json.JSONObject()
            .put("pauseMusic", r.actions.any { it.type == ActionType.MUSIC || it.type == ActionType.YOUTUBE_TODAY })
        if (r.actions.any { it.type == ActionType.SOUND_MODE }) o.put("ringer", audio.ringerMode)
        if (r.actions.any { it.type == ActionType.MEDIA_VOLUME }) {
            o.put("volume", audio.getStreamVolume(AudioManager.STREAM_MUSIC)).put("route", audioRoute(ctx))
        }
        return o
    }

    fun restore(ctx: Context, snap: org.json.JSONObject): String {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val parts = mutableListOf<String>()
        if (snap.optBoolean("pauseMusic")) {
            Music.pause(ctx)
            parts += "음악 멈춤"
        }
        var note = ""
        val sameRoute = snap.optString("route") == audioRoute(ctx)
        if (snap.has("volume") && !sameRoute) {
            // e.g. read in the car, but the car is gone now: that volume was the
            // car's, and putting it on the phone speaker would blast it.
            note = "미디어 볼륨은 출력 기기가 바뀌어 그대로 둠"
        } else if (snap.has("volume")) {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, snap.getInt("volume"), 0)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            parts += "미디어 볼륨 ${Math.round(snap.getInt("volume") * 100f / max)}%"
        }
        if (snap.has("ringer")) {
            try {
                audio.ringerMode = snap.getInt("ringer")
                parts += "소리 모드 ${Action.ringerLabel(snap.getInt("ringer"))}"
            } catch (e: SecurityException) {
                parts += "소리 모드는 권한이 없어 못 되돌림"
            }
        }
        val done = if (parts.isEmpty()) "" else parts.joinToString(", ") + "(으)로 되돌림"
        return listOf(done, note).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { "되돌릴 것 없음" }
    }

    // ------------------------------------------------------------- youtube

    /**
     * Opens the installed YouTube app, signed in to the user's account (so
     * Premium applies). Falls back to the browser only if the app is missing.
     */
    fun youtubeIntent(videoId: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId"))
            .setPackage("com.google.android.youtube")

    /** Newest of today's uploads across the action's channels. */
    fun findVideo(a: Action): Video? {
        if (a.channels.isEmpty()) throw RuntimeException("등록된 채널이 없어요")
        val pool = Executors.newFixedThreadPool(minOf(a.channels.size, 6))
        val futures = a.channels.map { ch -> pool.submit<List<Video>> { YouTube.fetchFeed(ch.id).second } }
        val all = mutableListOf<Video>()
        var errors = 0
        futures.forEach { try { all += it.get(15, TimeUnit.SECONDS) } catch (e: Exception) { errors++ } }
        pool.shutdownNow()
        if (errors == a.channels.size) throw RuntimeException("인터넷 연결을 확인해 주세요")

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val candidates = all.filter { !(a.excludeShorts && it.isShort) }.sortedByDescending { it.published }
        return candidates.firstOrNull { it.published.atZoneSameInstant(zone).toLocalDate() == today }
            ?: if (a.fallbackLatest) candidates.firstOrNull() else null
    }

    // ------------------------------------------------------------- helpers

    /**
     * Android only lets a background app open a screen when "display over
     * other apps" is allowed; otherwise a tappable notification is posted.
     */
    private const val PENDING_ID = 99

    /**
     * Opens a screen and says how it went, for the run log. Android only lets
     * a background app open a screen when "display over other apps" is on;
     * otherwise a tappable notification is posted. A locked phone wakes up
     * and asks to be unlocked first (OpenActivity), with the notification as
     * a backup if the unlock is skipped.
     */
    private fun openScreen(
        ctx: Context, intent: Intent, fromForeground: Boolean, title: String, text: String,
        lockMode: String = "UNLOCK", playPkg: String? = null,
    ): String {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        fun start(i: Intent) = try { ctx.startActivity(i) } catch (e: ActivityNotFoundException) {
            if (i.`package` == null) throw e
            ctx.startActivity(Intent(i).setPackage(null))
        }
        fun played(): String = when (playPkg?.let { Music.nudge(ctx, it) }) {
            null -> if (playPkg == null) "" else " · 재생 신호 보냄"
            true -> " · 재생 확인"
            false -> " · 재생이 시작되지 않음"
        }
        if (fromForeground) {
            start(intent)
            return "화면에 열림"
        }
        if (!Settings.canDrawOverlays(ctx)) {
            notify(ctx, title, text, intent)
            return "알림으로 보냄 · '다른 앱 위에 표시'를 허용하면 바로 열려요"
        }
        val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
        val locked = km.isKeyguardLocked
        if (locked && !km.isDeviceLocked) {
            // Lock screen without a PIN, e.g. Samsung "Extend Unlock" with the car as a trusted device:
            // swipe it away and open the app on screen, where YouTube starts playing normally.
            ctx.startActivity(Intent(ctx, OpenActivity::class.java)
                .putExtra(OpenActivity.EXTRA_TARGET, intent)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
            if (playPkg != null) try { Thread.sleep(2500) } catch (e: InterruptedException) {}
            return "잠금 해제 상태 유지 중이라 화면에 열림" + played()
        }
        if (locked && lockMode == "AUDIO") {
            // Opened behind the lock screen; with background play (e.g. Premium) the sound goes on.
            start(intent)
            return "잠금 상태로 뒤에서 열림" + played()
        }
        if (locked) {
            notify(ctx, title, text, intent, PENDING_ID)
            ctx.startActivity(Intent(ctx, OpenActivity::class.java)
                .putExtra(OpenActivity.EXTRA_TARGET, intent)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
            return "잠금 화면이라 잠금 해제를 요청함"
        }
        start(intent)
        return "화면에 열림" + played()
    }

    /** Removes the backup notification once the screen has opened. */
    fun cancelPending(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).cancel(PENDING_ID)

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ROUTINE, L.t(ctx, "루틴 실행"), NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(
            NotificationChannel(MonitorService.CHANNEL, L.t(ctx, "백그라운드 감시"), NotificationManager.IMPORTANCE_MIN)
        )
    }

    private fun notify(ctx: Context, title: String, text: String, intent: Intent?, fixedId: Int? = null) {
        ensureChannels(ctx)
        val id = fixedId ?: notifId.incrementAndGet()
        val b = Notification.Builder(ctx, CHANNEL_ROUTINE)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(L.t(ctx, title))
            .setContentText(L.t(ctx, text))
            .setStyle(Notification.BigTextStyle().bigText(L.t(ctx, text)))
            .setAutoCancel(true)
        if (intent != null) {
            b.setContentIntent(
                PendingIntent.getActivity(ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
        }
        try {
            ctx.getSystemService(NotificationManager::class.java).notify(id, b.build())
        } catch (e: SecurityException) { /* notifications not allowed */ }
    }
}
