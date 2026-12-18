package com.driveroutine.app

import android.annotation.SuppressLint
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import kotlin.concurrent.thread

/**
 * Recommended routines. The list lives in templates/routines.json in the
 * GitHub repository, so new ideas reach everyone without an app update;
 * a copy ships with the app for the first start and for offline use.
 */
object Templates {
    class Item(val id: String, val emoji: String, val title: String, val desc: String, val routine: JSONObject)
    class Group(val emoji: String, val title: String, val items: List<Item>)

    private const val URL_REMOTE = "https://raw.githubusercontent.com/poohjs99-ai/drive-routine/main/templates/routines.json"
    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("templates", Context.MODE_PRIVATE)

    /** Turns {"ko":…,"en":…} into the text of the current language, everywhere in [v]. */
    fun localize(v: Any?): Any? = when (v) {
        is JSONObject -> if (v.has("ko") && v.keys().asSequence().all { it.length == 2 })
            v.optString(L.lang).ifBlank { v.optString("ko") }
        else JSONObject().also { o -> v.keys().forEach { k -> o.put(k, localize(v.get(k))) } }
        is JSONArray -> JSONArray().also { a -> for (i in 0 until v.length()) a.put(localize(v.get(i))) }
        else -> v
    }

    fun load(ctx: Context): List<Group> {
        L.load(ctx)
        val text = sp(ctx).getString("json", null)
            ?: ctx.resources.openRawResource(R.raw.templates).bufferedReader().use { it.readText() }
        return try { parse(text) } catch (e: Exception) {
            parse(ctx.resources.openRawResource(R.raw.templates).bufferedReader().use { it.readText() })
        }
    }

    private fun parse(text: String): List<Group> {
        val groups = JSONObject(text).getJSONArray("groups")
        return (0 until groups.length()).map { groups.getJSONObject(it) }.map { g ->
            val items = g.getJSONArray("items")
            Group(g.optString("emoji"), localize(g.get("title")).toString(),
                (0 until items.length()).map { items.getJSONObject(it) }.mapNotNull { t ->
                    val routine = localize(t.getJSONObject("routine")) as JSONObject
                    // Skip ideas that need a newer app (unknown trigger or action).
                    try { Routine.fromJson(routine) } catch (e: Exception) { return@mapNotNull null }
                    Item(t.optString("id"), t.optString("emoji"), localize(t.get("title")).toString(),
                        localize(t.opt("desc")).toString(), routine)
                })
        }.filter { it.items.isNotEmpty() }
    }

    /** Fetches the newest list at most twice a day; call off the main thread. */
    fun refresh(ctx: Context) {
        val sp = sp(ctx)
        if (System.currentTimeMillis() - sp.getLong("at", 0) < 12 * 3600_000L) return
        try {
            val conn = URL(URL_REMOTE).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000; conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", "MyRoutine-Android/${BuildConfig.VERSION_NAME}")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            parse(text)
            sp.edit().putString("json", text).putLong("at", System.currentTimeMillis()).apply()
        } catch (e: Exception) { /* keep what we have */ }
    }

    /** A new routine filled in from [routine], named [title]. */
    fun routine(ctx: Context, routine: JSONObject, title: String): Routine = Routine.fromJson(routine).apply {
        id = -1
        name = title
        if (Store.categories(ctx).none { it.id == categoryId }) categoryId = Category.NONE
    }
}

/** The few events worth noticing patterns in, kept on the phone only. */
object EventLog {
    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("events", Context.MODE_PRIVATE)

    class Entry(val time: Long, val kind: String, val key: String, val name: String)

    fun record(ctx: Context, e: Event) {
        val entry = when (e) {
            is Event.Bluetooth -> if (e.connected && e.address != null) Entry(now(), "bt", e.address, e.name ?: e.address) else null
            is Event.Wifi -> if (e.connected) Entry(now(), "wifi", e.ssid, e.ssid) else null
            is Event.Simple -> when (e.type) {
                TriggerType.HEADSET_PLUG -> Entry(now(), "headset", "", "")
                TriggerType.POWER_CONNECT -> Entry(now(), "power", "", "")
                else -> null
            }
            else -> null
        } ?: return
        synchronized(this) {
            val arr = JSONArray(sp(ctx).getString("list", "[]"))
            val out = JSONArray().put(JSONObject().put("t", entry.time).put("k", entry.kind).put("a", entry.key).put("n", entry.name))
            for (i in 0 until minOf(arr.length(), 299)) out.put(arr.get(i))
            sp(ctx).edit().putString("list", out.toString()).apply()
        }
    }

    private fun now() = System.currentTimeMillis()

    fun all(ctx: Context): List<Entry> = JSONArray(sp(ctx).getString("list", "[]")).objects()
        .map { Entry(it.getLong("t"), it.getString("k"), it.optString("a"), it.optString("n")) }
}

/** Routines suggested from what the user keeps doing, worked out on the phone. */
object Suggest {
    class Idea(val id: String, val emoji: String, val title: String, val desc: String, val routine: Routine)

    private fun p(ko: String, en: String, zh: String, ja: String) = when (L.lang) {
        L.EN -> en; L.ZH -> zh; L.JA -> ja; else -> ko
    }
    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("suggest", Context.MODE_PRIVATE)
    fun dismiss(ctx: Context, id: String) =
        sp(ctx).edit().putStringSet("no", (sp(ctx).getStringSet("no", emptySet())!! + id)).apply()

    private fun day(t: Long) = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun hour(t: Long) = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).hour

    @SuppressLint("MissingPermission")
    private fun isCar(ctx: Context, address: String): Boolean = try {
        val d = ctx.getSystemService(BluetoothManager::class.java).adapter.bondedDevices.firstOrNull { it.address == address }
        val c = d?.bluetoothClass?.deviceClass
        c == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO || c == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE
    } catch (e: Exception) { false }

    /** The app most often opened within 3 minutes after each of [times], if one stands out. */
    private fun appAfter(ctx: Context, times: List<Long>): String? {
        if (!MonitorService.hasUsageAccess(ctx)) return null
        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        val skip = setOf(ctx.packageName, "com.sec.android.app.launcher", "com.android.systemui", "com.google.android.apps.nexuslauncher")
        val counts = HashMap<String, Int>()
        times.forEach { t ->
            val ev = usm.queryEvents(t, t + 3 * 60_000)
            val e = UsageEvents.Event()
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                @Suppress("DEPRECATION")
                if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND && e.packageName !in skip) {
                    counts[e.packageName] = (counts[e.packageName] ?: 0) + 1
                    break
                }
            }
        }
        return counts.maxByOrNull { it.value }?.takeIf { it.value >= 3 }?.key
    }

    private fun appLabel(ctx: Context, pkg: String) = try {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    /** Call off the main thread. */
    fun compute(ctx: Context): List<Idea> {
        L.load(ctx)
        val since = System.currentTimeMillis() - 14 * 86_400_000L
        val events = EventLog.all(ctx).filter { it.time > since }
        val routines = Store.routines(ctx)
        val no = sp(ctx).getStringSet("no", emptySet())!!
        val out = mutableListOf<Idea>()

        // Bluetooth devices connected on three or more days with no routine yet.
        events.filter { it.kind == "bt" }.groupBy { it.key }.forEach { (address, list) ->
            if (list.map { day(it.time) }.toSet().size < 3) return@forEach
            if (routines.any { r -> r.devices.any { it.address.equals(address, true) } }) return@forEach
            val name = list.first().name
            val device = Device(address, name)
            val app = appAfter(ctx, list.map { it.time })
            when {
                app != null -> {
                    val label = appLabel(ctx, app)
                    val music = Music.APPS.firstOrNull { it.pkg == app }
                    val action = if (music != null) Action(ActionType.MUSIC, pkg = app, appLabel = music.label)
                        else Action(ActionType.LAUNCH_APP, pkg = app, appLabel = label)
                    out += Idea("bt:$address:app", "🔗",
                        p("「$name」 연결되면 $label 열기", "Open $label when “$name” connects", "连接「$name」时打开 $label", "「$name」に接続したら $label を開く"),
                        p("연결된 뒤 자주 $label 을(를) 여셨어요.", "You often open $label right after connecting.", "你经常在连接后打开 $label。", "接続後によく $label を開いています。"),
                        Routine(-1, trigger = TriggerType.BT_CONNECT, devices = mutableListOf(device), actions = mutableListOf(action)))
                }
                isCar(ctx, address) -> {
                    out += Idea("bt:$address:park", "🅿️",
                        p("「$name」에서 내리면 주차 위치 저장", "Save the parking spot when you leave “$name”", "离开「$name」时保存停车位置", "「$name」から降りたら駐車位置を保存"),
                        p("차에서 자주 연결하는 기기예요. 끊기면 그 자리를 기억해 둘게요.", "This looks like your car. When it disconnects, the spot is saved.", "这像是你的车。断开时会记住位置。", "車のようです。切断時に場所を記録します。"),
                        Routine(-1, trigger = TriggerType.BT_DISCONNECT, devices = mutableListOf(device), actions = mutableListOf(Action(ActionType.PARK))))
                    out += Idea("bt:$address:music", "🚗",
                        p("「$name」에 타면 듣던 음악 이어 듣기", "Resume music when you get in “$name”", "上「$name」时继续播放音乐", "「$name」に乗ったら音楽の続きを再生"),
                        p("차에 연결되면 음악을 이어서 틀어요.", "Plays your music when the car connects.", "连接车辆时继续播放音乐。", "車に接続すると音楽を続けて再生します。"),
                        Routine(-1, trigger = TriggerType.BT_CONNECT, devices = mutableListOf(device),
                            actions = mutableListOf(Action(ActionType.MUSIC, pkg = Music.defaultApp(ctx).pkg, appLabel = Music.defaultApp(ctx).label))))
                }
                else -> out += Idea("bt:$address:music", "🎧",
                    p("「$name」 연결되면 음악 이어 듣기", "Resume music when “$name” connects", "连接「$name」时继续播放音乐", "「$name」に接続したら音楽の続きを再生"),
                    p("자주 연결하는 기기예요.", "You connect this device often.", "你经常连接这个设备。", "よく接続するデバイスです。"),
                    Routine(-1, trigger = TriggerType.BT_CONNECT, devices = mutableListOf(device),
                        actions = mutableListOf(Action(ActionType.MUSIC, pkg = Music.defaultApp(ctx).pkg, appLabel = Music.defaultApp(ctx).label))))
            }
        }

        // Wi-Fi joined on four or more days: work hours → vibrate, evenings → sound on.
        events.filter { it.kind == "wifi" }.groupBy { it.key }.forEach { (ssid, list) ->
            if (list.map { day(it.time) }.toSet().size < 4) return@forEach
            if (routines.any { ssid in it.ssids }) return@forEach
            val morning = list.count { hour(it.time) in 7..11 && day(it.time).dayOfWeek.value <= 5 }
            val evening = list.count { hour(it.time) >= 17 }
            if (morning * 2 >= list.size) out += Idea("wifi:$ssid:work", "🏢",
                p("「$ssid」에 연결되면 진동", "Vibrate when “$ssid” connects", "连接「$ssid」时振动", "「$ssid」に接続したらバイブ"),
                p("평일 아침마다 연결돼요. 회사 와이파이 같아요.", "It connects on weekday mornings — looks like work.", "工作日早上都会连接，像是公司 Wi-Fi。", "平日の朝に接続します。会社の Wi-Fi のようです。"),
                Routine(-1, trigger = TriggerType.WIFI_CONNECT, ssids = mutableListOf(ssid), restoreOnEnd = true,
                    actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 1))))
            else if (evening * 2 >= list.size) out += Idea("wifi:$ssid:home", "🏠",
                p("「$ssid」에 연결되면 소리 켜기", "Sound on when “$ssid” connects", "连接「$ssid」时开启响铃", "「$ssid」に接続したらサウンドオン"),
                p("저녁마다 연결돼요. 집 와이파이 같아요.", "It connects in the evenings — looks like home.", "每天晚上都会连接，像是家里的 Wi-Fi。", "夕方に接続します。家の Wi-Fi のようです。"),
                Routine(-1, trigger = TriggerType.WIFI_CONNECT, ssids = mutableListOf(ssid),
                    actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 2))))
        }

        // Charging late at night on three or more days.
        val nights = events.filter { it.kind == "power" && (hour(it.time) >= 21 || hour(it.time) < 3) }.map { day(it.time) }.toSet()
        if (nights.size >= 3 && routines.none { it.trigger == TriggerType.POWER_CONNECT }) out += Idea("power:night", "🌙",
            p("밤에 충전하면 무음·볼륨 낮추기", "Silent and quieter when charging at night", "夜间充电时静音并调低音量", "夜に充電したらサイレント・音量ダウン"),
            p("밤마다 충전기를 꽂으시네요.", "You plug in the charger most nights.", "你几乎每晚都会充电。", "毎晩充電しているようです。"),
            Routine(-1, trigger = TriggerType.POWER_CONNECT, timeLimit = true, startMinute = 21 * 60, endMinute = 3 * 60,
                actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 0), Action(ActionType.MEDIA_VOLUME, volume = 20))))

        // Wired earphones used on three or more days.
        if (events.filter { it.kind == "headset" }.map { day(it.time) }.toSet().size >= 3 &&
            routines.none { it.trigger == TriggerType.HEADSET_PLUG }) out += Idea("headset:music", "🎧",
            p("이어폰 꽂으면 음악 이어 듣기", "Resume music when earphones are plugged in", "插入耳机时继续播放音乐", "イヤホンを挿したら音楽の続きを再生"),
            p("이어폰을 자주 쓰시네요.", "You use wired earphones often.", "你经常使用有线耳机。", "有線イヤホンをよく使っています。"),
            Routine(-1, trigger = TriggerType.HEADSET_PLUG,
                actions = mutableListOf(Action(ActionType.MUSIC, pkg = Music.defaultApp(ctx).pkg, appLabel = Music.defaultApp(ctx).label))))

        return out.filter { it.id !in no }
    }
}

/** 추천 루틴: suggestions for this user, then ideas by theme. */
class GalleryActivity : BaseActivity() {
    override val nav = Nav.GALLERY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        heading("추천 루틴", "눌러서 불러온 뒤, 빈 곳만 채워 저장하면 돼요.")
        render(emptyList())
        thread {
            Templates.refresh(applicationContext)
            val ideas = Suggest.compute(applicationContext)
            main.post { render(ideas) }
        }
    }

    private var header: android.view.View? = null

    private fun render(ideas: List<Suggest.Idea>) {
        // Keep the explanation line that heading() put first.
        while (root.childCount > 1) root.removeViewAt(1)
        if (ideas.isNotEmpty()) {
            root.addView(label("✨  나에게 맞춘 제안", 17f, bold = true).apply { setPadding(dp(4), dp(4), 0, dp(8)) })
            ideas.forEach { idea ->
                ideaCard(idea.emoji, idea.title, idea.desc, Charts.GOOD) {
                    Suggest.dismiss(this, idea.id)
                    openEditor(idea.routine.toJson().toString(), idea.title)
                }
            }
        }
        Templates.load(this).forEach { g ->
            root.addView(label("${g.emoji}  ${g.title}", 17f, bold = true).apply { setPadding(dp(4), dp(16), 0, dp(8)) })
            g.items.forEach { t -> ideaCard(t.emoji, t.title, t.desc, accent) { openEditor(t.routine.toString(), t.title) } }
        }
    }

    private fun ideaCard(emoji: String, title: String, desc: String, color: Int, onClick: () -> Unit) {
        val c = card {
            addView(LinearLayout(context).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL
                addView(badge(emoji, color, 46))
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label(title, 16f, bold = true))
                    addView(hint(desc).apply { setPadding(0, dp(3), 0, 0) })
                }, weight1())
                addView(TextView(context).apply {
                    text = "추가 ›"; textSize = 14f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setTextColor(accent)
                    setPadding(dp(10), dp(8), dp(2), dp(8))
                })
            })
        }
        c.setOnClickListener { onClick() }
    }

    private fun openEditor(json: String, title: String) = startActivity(
        Intent(this, EditActivity::class.java).putExtra("template", json).putExtra("title", title))
}
