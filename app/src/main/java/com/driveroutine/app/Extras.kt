package com.driveroutine.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.CalendarContract
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Korean public holidays, substitute days included. */
object Holidays {
    private val days = setOf(
        // 2026
        "2026-01-01", "2026-02-16", "2026-02-17", "2026-02-18", "2026-03-01", "2026-03-02", "2026-05-05",
        "2026-05-24", "2026-05-25", "2026-06-03", "2026-06-06", "2026-08-15", "2026-08-17", "2026-09-24",
        "2026-09-25", "2026-09-26", "2026-10-03", "2026-10-05", "2026-10-09", "2026-12-25",
        // 2027
        "2027-01-01", "2027-02-06", "2027-02-07", "2027-02-08", "2027-02-09", "2027-03-01", "2027-05-05",
        "2027-05-13", "2027-06-06", "2027-08-15", "2027-08-16", "2027-09-14", "2027-09-15", "2027-09-16",
        "2027-10-03", "2027-10-04", "2027-10-09", "2027-10-11", "2027-12-25", "2027-12-27",
        // 2028
        "2028-01-01", "2028-01-26", "2028-01-27", "2028-01-28", "2028-03-01", "2028-04-12", "2028-05-02",
        "2028-05-05", "2028-06-06", "2028-08-15", "2028-10-02", "2028-10-03", "2028-10-04", "2028-10-05",
        "2028-10-09", "2028-12-25",
    )

    fun isHoliday(d: LocalDate) = d.toString() in days
}

/** Quick checks of the phone's state for routine conditions. */
object PhoneState {
    fun headset(ctx: Context): Boolean {
        val outs = ctx.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val kinds = setOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_USB_HEADSET,
            26 /* BLE_HEADSET */, 27 /* BLE_SPEAKER */)
        return outs.any { it.type in kinds }
    }

    fun charging(ctx: Context) = ctx.getSystemService(BatteryManager::class.java).isCharging

    /** The current position, waiting up to [seconds]; call off the main thread. */
    fun location(ctx: Context, seconds: Long = 25): Location? {
        val latch = CountDownLatch(1)
        var result: Location? = null
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Places.current(ctx) { result = it; latch.countDown() }
        }
        latch.await(seconds, TimeUnit.SECONDS)
        return result
    }

    fun distance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, out)
        return out[0]
    }
}

/** Where the car was left. */
object Parking {
    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("parking", Context.MODE_PRIVATE)

    data class Spot(val lat: Double, val lng: Double, val time: Long, val address: String)

    fun get(ctx: Context): Spot? {
        val sp = sp(ctx)
        val lat = sp.getString("lat", null)?.toDoubleOrNull() ?: return null
        val lng = sp.getString("lng", null)?.toDoubleOrNull() ?: return null
        return Spot(lat, lng, sp.getLong("time", 0), sp.getString("address", "")!!)
    }

    fun save(ctx: Context, lat: Double, lng: Double, address: String) = sp(ctx).edit()
        .putString("lat", lat.toString()).putString("lng", lng.toString())
        .putLong("time", System.currentTimeMillis()).putString("address", address).apply()

    fun clear(ctx: Context) = sp(ctx).edit().clear().apply()

    fun mapIntent(s: Spot) = Intent(Intent.ACTION_VIEW,
        Uri.parse("geo:${s.lat},${s.lng}?q=${s.lat},${s.lng}(${Uri.encode(L.t("주차 위치"))})"))
}

/** Map apps that can start turn-by-turn directions. */
object Navi {
    data class App(val pkg: String, val label: String)

    val apps = listOf(
        App("net.daum.android.map", "카카오맵"),
        App("com.nhn.android.nmap", "네이버 지도"),
        App("com.skt.tmap.ku", "티맵"),
        App("com.google.android.apps.maps", "구글 지도"),
    )

    fun installed(ctx: Context) = apps.filter { Music.installed(ctx, it.pkg) }

    fun intent(ctx: Context, pkg: String, lat: Double, lng: Double, name: String): Intent {
        val n = Uri.encode(name)
        val uri = when (pkg) {
            "net.daum.android.map" -> "kakaomap://route?ep=$lat,$lng&by=CAR"
            "com.nhn.android.nmap" -> "nmap://navigation?dlat=$lat&dlng=$lng&dname=$n&appname=${ctx.packageName}"
            "com.skt.tmap.ku" -> "tmap://route?goalname=$n&goalx=$lng&goaly=$lat"
            else -> "google.navigation:q=$lat,$lng"
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(pkg)
    }
}

/** Builds the words of a spoken briefing: the user's own text, the weather, the day's calendar. */
object Briefing {
    private fun p(ko: String, en: String, zh: String, ja: String) = when (L.lang) {
        L.EN -> en; L.ZH -> zh; L.JA -> ja; else -> ko
    }

    fun compose(ctx: Context, a: Action): String {
        L.load(ctx)
        val parts = mutableListOf<String>()
        if (a.text.isNotBlank()) parts += a.text.trim()
        if (a.weather) parts += weather(ctx) ?: p("날씨 정보를 가져오지 못했어요.", "Couldn't get the weather.", "无法获取天气。", "天気を取得できませんでした。")
        if (a.agenda) parts += agenda(ctx)
        return parts.joinToString(" ")
    }

    private fun sky(code: Int) = when (code) {
        0 -> p("맑음", "clear", "晴", "晴れ")
        1, 2 -> p("구름 조금", "partly cloudy", "少云", "晴れ時々曇り")
        3 -> p("흐림", "cloudy", "阴", "曇り")
        45, 48 -> p("안개", "foggy", "雾", "霧")
        in 51..57 -> p("이슬비", "drizzle", "毛毛雨", "霧雨")
        in 61..67, in 80..82 -> p("비", "rain", "雨", "雨")
        in 71..77, 85, 86 -> p("눈", "snow", "雪", "雪")
        in 95..99 -> p("뇌우", "thunderstorms", "雷雨", "雷雨")
        else -> p("알 수 없음", "unknown", "未知", "不明")
    }

    /** Today's forecast from Open-Meteo for roughly where the phone is (Seoul if unknown). */
    fun weather(ctx: Context): String? = try {
        val loc = PhoneState.location(ctx, 10)
        // Rounded to about 1 km so the exact position never leaves the phone.
        val lat = "%.2f".format(java.util.Locale.US, loc?.latitude ?: 37.5665)
        val lng = "%.2f".format(java.util.Locale.US, loc?.longitude ?: 126.978)
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng" +
            "&current=temperature_2m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=auto&forecast_days=1")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 8000; conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "MyRoutine-Android/${BuildConfig.VERSION_NAME}")
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val d = json.getJSONObject("daily")
        val code = d.getJSONArray("weather_code").getInt(0)
        val hi = Math.round(d.getJSONArray("temperature_2m_max").getDouble(0))
        val lo = Math.round(d.getJSONArray("temperature_2m_min").getDouble(0))
        val rain = d.getJSONArray("precipitation_probability_max").optInt(0, 0)
        val now = Math.round(json.getJSONObject("current").getDouble("temperature_2m"))
        val wet = rain >= 50 || code in 51..67 || code in 80..82 || code in 95..99
        p("오늘 날씨는 ${sky(code)}, 지금 ${now}도, 최고 ${hi}도 최저 ${lo}도예요. 비 올 확률은 ${rain}%예요.",
            "Today's weather: ${sky(code)}, $now degrees now, high of $hi and low of $lo. Chance of rain $rain percent.",
            "今天天气${sky(code)}，现在${now}度，最高${hi}度，最低${lo}度。降雨概率${rain}%。",
            "今日の天気は${sky(code)}、今${now}度、最高${hi}度、最低${lo}度です。降水確率は${rain}%です。") +
            if (wet) " " + p("우산 챙기세요.", "Take an umbrella.", "记得带伞。", "傘を持っていきましょう。") else ""
    } catch (e: Exception) { null }

    /** The rest of today's calendar, all-day events left out. */
    fun agenda(ctx: Context): String {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED)
            return p("캘린더 권한이 없어 일정을 읽지 못했어요.", "No calendar permission, so events weren't read.",
                "没有日历权限，无法读取日程。", "カレンダーの権限がないため予定を読めませんでした。")
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val end = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, now); android.content.ContentUris.appendId(it, end)
        }.build()
        val events = mutableListOf<Pair<LocalDateTime, String>>()
        ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.TITLE,
            CalendarContract.Instances.ALL_DAY), null, null, CalendarContract.Instances.BEGIN)?.use { c ->
            while (c.moveToNext()) {
                if (c.getInt(2) == 1) continue
                val t = java.time.Instant.ofEpochMilli(c.getLong(0)).atZone(zone).toLocalDateTime()
                if (t.toLocalDate() == LocalDate.now()) events += t to (c.getString(1) ?: "")
            }
        }
        if (events.isEmpty()) return p("남은 일정은 없어요.", "No more events today.", "今天没有其他日程。", "今日の残りの予定はありません。")
        val list = events.take(5).joinToString(", ") { (t, title) ->
            val time = when (L.lang) {
                L.EN -> t.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH))
                L.KO -> (if (t.hour < 12) "오전 " else "오후 ") + "${(t.hour + 11) % 12 + 1}시" + (if (t.minute > 0) " ${t.minute}분" else "")
                else -> "${t.hour}:${"%02d".format(t.minute)}"
            }
            "$time $title"
        }
        val n = events.size
        return p("오늘 남은 일정은 ${n}개예요. $list.", "You have $n more events today: $list.",
            "今天还有${n}个日程：$list。", "今日の残りの予定は${n}件です。$list。")
    }
}

/** Reads text aloud through whatever is playing sound (the car, earphones). */
object Speech {
    fun say(ctx: Context, text: String): Boolean {
        val ready = CountDownLatch(1)
        var ok = false
        var tts: TextToSpeech? = null
        tts = TextToSpeech(ctx.applicationContext) { status -> ok = status == TextToSpeech.SUCCESS; ready.countDown() }
        if (!ready.await(10, TimeUnit.SECONDS) || !ok) { tts.shutdown(); return false }
        L.load(ctx)
        if (tts.setLanguage(L.locale) < 0) tts.language = java.util.Locale.getDefault()
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        tts.setAudioAttributes(attrs)
        val audio = ctx.getSystemService(AudioManager::class.java)
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attrs).build()
        audio.requestAudioFocus(focus)
        val done = CountDownLatch(1)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) = done.countDown()
            @Deprecated("Deprecated in Java") override fun onError(id: String?) = done.countDown()
        })
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "routine")
        done.await((10 + text.length / 5).toLong().coerceAtMost(120), TimeUnit.SECONDS)
        audio.abandonAudioFocusRequest(focus)
        tts.shutdown()
        return true
    }
}

/**
 * Work for later: the rest of a routine after "잠깐 기다리기", or the sleep timer.
 * Short waits stay awake in a thread; longer ones use an alarm.
 */
object Later {
    fun runRest(ctx: Context, routineId: Int, from: Int, seconds: Int) {
        if (seconds <= 120) {
            val wake = ctx.getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "routine:wait").apply { acquire((seconds + 30) * 1000L) }
            thread {
                try {
                    Thread.sleep(seconds * 1000L)
                    Store.routine(ctx, routineId)?.let { Engine.runFrom(ctx, it, from) }
                } catch (e: Exception) { Store.log(ctx, "오류: ${e.message}") } finally { if (wake.isHeld) wake.release() }
            }
        } else alarm(ctx, seconds, routineId * 100 + from,
            Intent(ctx, LaterReceiver::class.java).putExtra("routineId", routineId).putExtra("from", from))
    }

    fun sleepTimer(ctx: Context, seconds: Int) =
        alarm(ctx, seconds, 999_999, Intent(ctx, LaterReceiver::class.java).putExtra("sleep", true))

    private fun alarm(ctx: Context, seconds: Int, code: Int, intent: Intent) {
        val pi = PendingIntent.getBroadcast(ctx, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val at = System.currentTimeMillis() + seconds * 1000L
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (Scheduler.canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }
}

class LaterReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        background(context) { app ->
            if (intent.getBooleanExtra("sleep", false)) {
                Store.log(app, "💤 슬립 타이머: " + Music.pause(app))
            } else {
                val r = Store.routine(app, intent.getIntExtra("routineId", -1)) ?: return@background
                Engine.runFrom(app, r, intent.getIntExtra("from", 0))
            }
        }
    }
}

/** "실행 전에 물어보기": a notification with Run and Rest-today buttons. */
object Confirm {
    private fun id(r: Routine) = 3000 + r.id

    fun ask(ctx: Context, r: Routine) {
        Actions.ensureChannels(ctx)
        fun button(label: String, what: String) = Notification.Action.Builder(null, L.t(ctx, label),
            PendingIntent.getBroadcast(ctx, id(r) * 10 + what.length,
                Intent(ctx, ConfirmReceiver::class.java).putExtra("routineId", r.id).putExtra("what", what),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
        val n = Notification.Builder(ctx, Actions.CHANNEL_ROUTINE)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(L.t(ctx, "「${r.name.ifBlank { r.trigger.label }}」 실행할까요?"))
            .setContentText(L.t(ctx, r.triggerSummary()))
            .addAction(button("▶ 실행", "run"))
            .addAction(button("오늘은 쉬기", "rest"))
            .setTimeoutAfter(15 * 60_000L)
            .setAutoCancel(true)
            .build()
        try { ctx.getSystemService(NotificationManager::class.java).notify(id(r), n) } catch (e: SecurityException) {}
    }

    fun handle(ctx: Context, routineId: Int, what: String) {
        val r = Store.routine(ctx, routineId) ?: return
        ctx.getSystemService(NotificationManager::class.java).cancel(id(r))
        if (what == "run") Engine.go(ctx, r, fromForeground = false)
        else {
            Store.update(ctx, r.id) { it.skipDate = LocalDate.now().toString() }
            Store.log(ctx, "「${r.name}」 오늘은 쉬기로 함")
        }
    }
}

class ConfirmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("routineId", -1)
        val what = intent.getStringExtra("what") ?: return
        background(context) { Confirm.handle(it, id, what) }
    }
}
