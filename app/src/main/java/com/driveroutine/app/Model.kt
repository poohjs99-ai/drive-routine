package com.driveroutine.app

import org.json.JSONArray
import org.json.JSONObject

data class Channel(val id: String, val name: String)
data class Device(val address: String, val name: String)

/** A user-made group of routines, e.g. 🚗 운전 or 🏠 집. id 0 means "미분류". */
class Category(var id: Int, var name: String, var emoji: String, var color: Int) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("emoji", emoji).put("color", color)

    companion object {
        const val NONE = 0
        val PALETTE = listOf(
            0xFF3B82F6, 0xFF8B5CF6, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899,
            0xFFEF4444, 0xFF14B8A6, 0xFF6366F1, 0xFF64748B,
        ).map { it.toInt() }
        val EMOJIS = listOf(
            "🚗", "🏢", "🏠", "🌙", "☀️", "🏃", "🎧", "📚", "💼", "🛒", "☕", "🎮",
            "🍳", "💤", "🏋️", "🚇", "✈️", "🐶", "🎵", "📺", "💡", "⭐", "❤️", "🔔",
        )
        val uncategorized get() = Category(NONE, "미분류", "📁", PALETTE.last())

        fun defaults() = listOf(
            Category(1, "운전", "🚗", PALETTE[0]),
            Category(2, "출근·업무", "🏢", PALETTE[1]),
            Category(3, "집", "🏠", PALETTE[2]),
            Category(4, "수면", "🌙", PALETTE[7]),
        )

        fun fromJson(o: JSONObject) =
            Category(o.getInt("id"), o.optString("name"), o.optString("emoji", "⭐"), o.optInt("color", PALETTE[0]))
    }
}

enum class TriggerGroup(val label: String, val emoji: String, val desc: String) {
    CONNECT("연결", "🔗", "블루투스·와이파이·이어폰이 연결되거나 끊길 때"),
    PLACE("장소·움직임", "📍", "장소 도착·출발, 운전·걷기, 흔들기·뒤집기"),
    TIME("시간", "⏰", "정한 시각, 반복, 일출·일몰, 캘린더 일정"),
    PHONE("휴대폰 상태", "📱", "충전, 배터리, 화면, 잠금, 비행기·방해 금지"),
    APPS("앱·소통", "💬", "앱을 열 때, 알림·전화가 올 때"),
    MANUAL("직접 실행", "👆", "홈 화면 버튼, NFC 태그"),
}

enum class ActionGroup(val label: String, val emoji: String, val desc: String) {
    MEDIA("미디어", "🎬", "유튜브·음악 재생, 일시정지, 슬립 타이머"),
    SOUND("소리", "🔊", "소리 모드, 미디어 볼륨"),
    CAR("차·이동", "🚗", "길안내, 주차 위치 저장"),
    TELL("알림·음성", "💬", "알림 띄우기, 날씨·일정 읽어주기"),
    APPS("앱·링크", "📱", "앱 실행, 링크 열기"),
    FLOW("흐름", "⏳", "잠깐 기다렸다가 이어서 실행"),
}

enum class TriggerType(val label: String, val emoji: String, val group: TriggerGroup) {
    BT_CONNECT("블루투스 기기 연결", "🔗", TriggerGroup.CONNECT),
    BT_DISCONNECT("블루투스 기기 연결 해제", "👋", TriggerGroup.CONNECT),
    WIFI_CONNECT("와이파이 연결", "📶", TriggerGroup.CONNECT),
    WIFI_DISCONNECT("와이파이 연결 해제", "🚪", TriggerGroup.CONNECT),
    HEADSET_PLUG("유선 이어폰 꽂음", "🎧", TriggerGroup.CONNECT),
    HEADSET_UNPLUG("유선 이어폰 뺌", "🔇", TriggerGroup.CONNECT),

    PLACE_ENTER("장소 도착", "📍", TriggerGroup.PLACE),
    PLACE_EXIT("장소 떠남", "🏃", TriggerGroup.PLACE),
    ACTIVITY_START("활동 시작 (운전·걷기 등)", "🚘", TriggerGroup.PLACE),
    ACTIVITY_END("활동 끝남", "🅿️", TriggerGroup.PLACE),
    SHAKE("휴대폰 흔들기", "📳", TriggerGroup.PLACE),
    FACE_DOWN("화면이 바닥으로 뒤집힘", "🙃", TriggerGroup.PLACE),
    FACE_UP("뒤집힌 휴대폰을 다시 듦", "🙂", TriggerGroup.PLACE),

    TIME("특정 시각", "⏰", TriggerGroup.TIME),
    INTERVAL("주기적으로 반복", "🔁", TriggerGroup.TIME),
    SUNRISE("일출", "🌅", TriggerGroup.TIME),
    SUNSET("일몰", "🌇", TriggerGroup.TIME),
    CALENDAR_START("캘린더 일정 시작", "📅", TriggerGroup.TIME),
    CALENDAR_END("캘린더 일정 끝남", "🗓️", TriggerGroup.TIME),

    POWER_CONNECT("충전 시작", "🔌", TriggerGroup.PHONE),
    POWER_DISCONNECT("충전 해제", "🔋", TriggerGroup.PHONE),
    BATTERY_BELOW("배터리가 정한 %보다 낮아짐", "🪫", TriggerGroup.PHONE),
    BATTERY_ABOVE("배터리가 정한 %보다 높아짐", "🔋", TriggerGroup.PHONE),
    SCREEN_ON("화면 켜짐", "💡", TriggerGroup.PHONE),
    SCREEN_OFF("화면 꺼짐", "🌑", TriggerGroup.PHONE),
    UNLOCK("잠금 해제", "🔓", TriggerGroup.PHONE),
    AIRPLANE_ON("비행기 모드 켜짐", "✈️", TriggerGroup.PHONE),
    AIRPLANE_OFF("비행기 모드 꺼짐", "🛬", TriggerGroup.PHONE),
    DND_ON("방해 금지 켜짐", "⛔", TriggerGroup.PHONE),
    DND_OFF("방해 금지 꺼짐", "🔔", TriggerGroup.PHONE),
    BOOT("휴대폰 켜짐(재시작)", "📱", TriggerGroup.PHONE),

    APP_OPENED("특정 앱을 열었을 때", "🚀", TriggerGroup.APPS),
    NOTIFICATION("알림을 받았을 때", "💬", TriggerGroup.APPS),
    CALL_RINGING("전화가 올 때", "📞", TriggerGroup.APPS),
    CALL_ENDED("통화가 끝났을 때", "☎️", TriggerGroup.APPS),

    SHORTCUT("홈 화면 버튼", "👆", TriggerGroup.MANUAL),
    NFC("NFC 태그", "🏷️", TriggerGroup.MANUAL),
    ;

    val isBluetooth get() = this == BT_CONNECT || this == BT_DISCONNECT
    val isWifi get() = this == WIFI_CONNECT || this == WIFI_DISCONNECT
    val isPower get() = this == POWER_CONNECT || this == POWER_DISCONNECT
    val isPlace get() = this == PLACE_ENTER || this == PLACE_EXIT
    val isActivity get() = this == ACTIVITY_START || this == ACTIVITY_END
    val isSun get() = this == SUNRISE || this == SUNSET
    val isCalendar get() = this == CALENDAR_START || this == CALENDAR_END
    val isBattery get() = this == BATTERY_BELOW || this == BATTERY_ABOVE

    /** The event that ends what this one started, used to restore sound settings. */
    val opposite: TriggerType?
        get() = when (this) {
            BT_CONNECT -> BT_DISCONNECT; BT_DISCONNECT -> BT_CONNECT
            WIFI_CONNECT -> WIFI_DISCONNECT; WIFI_DISCONNECT -> WIFI_CONNECT
            HEADSET_PLUG -> HEADSET_UNPLUG; HEADSET_UNPLUG -> HEADSET_PLUG
            PLACE_ENTER -> PLACE_EXIT; PLACE_EXIT -> PLACE_ENTER
            ACTIVITY_START -> ACTIVITY_END; ACTIVITY_END -> ACTIVITY_START
            FACE_DOWN -> FACE_UP; FACE_UP -> FACE_DOWN
            CALENDAR_START -> CALENDAR_END; CALENDAR_END -> CALENDAR_START
            POWER_CONNECT -> POWER_DISCONNECT; POWER_DISCONNECT -> POWER_CONNECT
            BATTERY_BELOW -> BATTERY_ABOVE; BATTERY_ABOVE -> BATTERY_BELOW
            SCREEN_ON -> SCREEN_OFF; SCREEN_OFF -> SCREEN_ON; UNLOCK -> SCREEN_OFF
            AIRPLANE_ON -> AIRPLANE_OFF; AIRPLANE_OFF -> AIRPLANE_ON
            DND_ON -> DND_OFF; DND_OFF -> DND_ON
            CALL_RINGING -> CALL_ENDED
            else -> null
        }

    /** Words for "when it ends", shown next to the restore option. */
    val endLabel: String?
        get() = opposite?.let {
            when (this) {
                ACTIVITY_START -> "활동이 끝나면"
                PLACE_ENTER -> "장소를 떠나면"
                CALL_RINGING -> "통화가 끝나면"
                else -> "'${it.label}' 때"
            }
        }

    /** Conditions (time window, days) make no sense for a button the user presses. */
    val hasConditions get() = this != SHORTCUT
    val hasTimeWindow get() = this != TIME && !isSun && this != SHORTCUT
}

/** Google's activity types, with the words shown for them. */
val ACTIVITIES = linkedMapOf(
    "IN_VEHICLE" to "🚗 차량 이동",
    "WALKING" to "🚶 걷기",
    "RUNNING" to "🏃 달리기",
    "ON_BICYCLE" to "🚴 자전거",
    "STILL" to "🧍 가만히 있기",
)

enum class ActionType(val label: String, val emoji: String, val group: ActionGroup, val desc: String) {
    YOUTUBE_TODAY("유튜브 오늘 영상 재생", "▶️", ActionGroup.MEDIA, "고른 채널에 오늘 올라온 영상을 틀어요"),
    LAUNCH_APP("앱 실행", "📱", ActionGroup.APPS, "원하는 앱을 열어요"),
    OPEN_URL("링크 열기", "🔗", ActionGroup.APPS, "웹페이지·재생목록·지도 링크를 열어요"),
    SOUND_MODE("소리 모드 바꾸기", "🔔", ActionGroup.SOUND, "소리·진동·무음으로 바꿔요"),
    MEDIA_VOLUME("미디어 볼륨 맞추기", "🔊", ActionGroup.SOUND, "음악·영상 볼륨을 맞춰요"),
    NOTIFY("알림 띄우기", "💬", ActionGroup.TELL, "원하는 문구로 알림을 띄워요"),
    MUSIC("음악 재생", "🎵", ActionGroup.MEDIA, "최근 곡·플레이리스트·검색어로 음악을 틀어요"),
    MUSIC_PAUSE("음악 일시정지", "⏸️", ActionGroup.MEDIA, "재생 중인 음악·영상을 멈춰요"),
    NAVIGATE("길안내 시작", "🧭", ActionGroup.CAR, "카카오맵·네이버·티맵으로 목적지를 안내해요"),
    PARK("주차 위치 저장", "🅿️", ActionGroup.CAR, "지금 위치를 주차 위치로 저장해요"),
    SPEAK("음성으로 읽어주기", "🗣️", ActionGroup.TELL, "인사말·날씨·일정을 소리로 읽어줘요"),
    WAIT("잠깐 기다리기", "⏳", ActionGroup.FLOW, "기다렸다가 다음 동작을 실행해요"),
    SLEEP_TIMER("슬립 타이머", "💤", ActionGroup.MEDIA, "정한 시간 뒤 음악을 꺼요");

    val opensScreen get() = this == YOUTUBE_TODAY || this == LAUNCH_APP || this == OPEN_URL || this == MUSIC || this == NAVIGATE
}

/** One action of a routine. Only the fields of its type are used. */
class Action(
    var type: ActionType,
    var channels: MutableList<Channel> = mutableListOf(),
    var excludeShorts: Boolean = true,
    var fallbackLatest: Boolean = false,
    var pkg: String = "",
    var appLabel: String = "",
    var url: String = "",
    /** AudioManager.RINGER_MODE_*: 0 silent, 1 vibrate, 2 normal. */
    var ringerMode: Int = 2,
    var volume: Int = 50,
    var text: String = "",
    /** For MUSIC: one of Music.Mode. */
    var musicMode: String = "RESUME",
    /** For YOUTUBE_TODAY: "YOUTUBE" or "YT_MUSIC" (sound only, keeps playing in the background with Premium). */
    var player: String = "YOUTUBE",
    /** For actions that open a screen, when the phone is locked: "AUDIO" keeps it locked, "UNLOCK" asks to unlock. */
    var lockMode: String = "AUDIO",
    /** For NAVIGATE: the destination; its name is in [text] and the map app in [pkg]. */
    var lat: Double = Double.NaN,
    var lng: Double = Double.NaN,
    /** For WAIT and SLEEP_TIMER. */
    var seconds: Int = 60,
    /** For SPEAK: also read today's weather and calendar. */
    var weather: Boolean = true,
    var agenda: Boolean = true,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("type", type.name)
        .put("channels", JSONArray().apply {
            channels.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) }
        })
        .put("excludeShorts", excludeShorts)
        .put("fallbackLatest", fallbackLatest)
        .put("pkg", pkg).put("appLabel", appLabel)
        .put("url", url)
        .put("ringerMode", ringerMode)
        .put("volume", volume)
        .put("text", text)
        .put("musicMode", musicMode)
        .put("player", player).put("lockMode", lockMode)
        .put("seconds", seconds).put("weather", weather).put("agenda", agenda)
        .apply { if (!lat.isNaN() && !lng.isNaN()) put("lat", lat).put("lng", lng) }

    val music get() = try { Music.Mode.valueOf(musicMode) } catch (e: Exception) { Music.Mode.RESUME }
    val musicPkg get() = pkg.ifBlank { Music.YT_MUSIC }
    val musicApp get() = if (pkg.isBlank()) Music.YT_MUSIC_LABEL else appLabel.ifBlank { Music.app(pkg)?.label ?: pkg }

    private fun musicWhat() = when (music) {
        Music.Mode.RESUME -> "최근 듣던 곡"
        Music.Mode.PLAYLIST -> text.ifBlank { "플레이리스트" }
        Music.Mode.SEARCH -> "'${text.ifBlank { "?" }}'"
    }

    fun summary(): String = when (type) {
        ActionType.YOUTUBE_TODAY ->
            if (channels.isEmpty()) "유튜브 (채널 없음)" else "유튜브: " + channels.joinToString(", ") { it.name }
        ActionType.LAUNCH_APP -> "앱 실행: " + appLabel.ifBlank { "(선택 안 함)" }
        ActionType.OPEN_URL -> "링크: " + url.ifBlank { "(없음)" }
        ActionType.SOUND_MODE -> "소리 모드: " + ringerLabel(ringerMode)
        ActionType.MEDIA_VOLUME -> "미디어 볼륨 $volume%"
        ActionType.NOTIFY -> "알림: " + text.ifBlank { "(내용 없음)" }
        ActionType.MUSIC -> "$musicApp: ${musicWhat()}"
        ActionType.MUSIC_PAUSE -> "음악 일시정지"
        ActionType.NAVIGATE -> "길안내: " + text.ifBlank { "(목적지 없음)" }
        ActionType.PARK -> "주차 위치 저장"
        ActionType.SPEAK -> "읽어주기: " + speakWhat()
        ActionType.WAIT -> durationLabel(seconds) + " 기다리기"
        ActionType.SLEEP_TIMER -> durationLabel(seconds) + " 뒤 음악 끄기"
    }

    private fun speakWhat() = listOfNotNull(text.takeIf { it.isNotBlank() }?.let { "'$it'" },
        "날씨".takeIf { weather }, "일정".takeIf { agenda }).joinToString(" · ").ifBlank { "(내용 없음)" }

    /** A few words for the routine list. */
    fun shortSummary(): String = type.emoji + " " + when (type) {
        ActionType.YOUTUBE_TODAY -> "유튜브" + if (channels.size == 1) " · ${channels[0].name}" else if (channels.size > 1) " · 채널 ${channels.size}개" else ""
        ActionType.LAUNCH_APP -> appLabel.ifBlank { "앱 실행" }
        ActionType.OPEN_URL -> "링크"
        ActionType.SOUND_MODE -> ringerLabel(ringerMode)
        ActionType.MEDIA_VOLUME -> "볼륨 $volume%"
        ActionType.NOTIFY -> "알림"
        ActionType.MUSIC -> musicWhat()
        ActionType.MUSIC_PAUSE -> "일시정지"
        ActionType.NAVIGATE -> text.ifBlank { "길안내" }
        ActionType.PARK -> "주차 위치"
        ActionType.SPEAK -> speakWhat()
        ActionType.WAIT -> durationLabel(seconds)
        ActionType.SLEEP_TIMER -> durationLabel(seconds)
    }

    companion object {
        /** 30 → "30초", 300 → "5분", 3600 → "1시간". */
        fun durationLabel(s: Int) = when {
            s < 60 -> "${s}초"
            s % 3600 == 0 -> "${s / 3600}시간"
            else -> "${s / 60}분"
        }

        fun ringerLabel(mode: Int) = when (mode) { 0 -> "무음"; 1 -> "진동"; else -> "소리" }

        fun fromJson(o: JSONObject) = Action(
            type = ActionType.valueOf(o.getString("type")),
            channels = o.optJSONArray("channels").objects()
                .map { Channel(it.getString("id"), it.getString("name")) }.toMutableList(),
            excludeShorts = o.optBoolean("excludeShorts", true),
            fallbackLatest = o.optBoolean("fallbackLatest", false),
            pkg = o.optString("pkg"), appLabel = o.optString("appLabel"),
            url = o.optString("url"),
            ringerMode = o.optInt("ringerMode", 2),
            volume = o.optInt("volume", 50),
            text = o.optString("text"),
            musicMode = o.optString("musicMode", "RESUME"),
            player = o.optString("player", "YOUTUBE"),
            lockMode = o.optString("lockMode", "AUDIO"),
            lat = o.optDouble("lat"), lng = o.optDouble("lng"),
            seconds = o.optInt("seconds", 60),
            weather = o.optBoolean("weather", true), agenda = o.optBoolean("agenda", true),
        )
    }
}

class Routine(
    var id: Int,
    var name: String = "",
    var categoryId: Int = Category.NONE,
    var enabled: Boolean = true,
    var trigger: TriggerType = TriggerType.BT_CONNECT,
    var devices: MutableList<Device> = mutableListOf(),
    var ssids: MutableList<String> = mutableListOf(),
    /** For TIME triggers: minute of the day it fires. */
    var atMinute: Int = 7 * 60,
    var timeLimit: Boolean = false,
    var startMinute: Int = 7 * 60,
    var endMinute: Int = 9 * 60,
    /** java.time.DayOfWeek values: 1 = Monday ... 7 = Sunday. */
    var days: MutableSet<Int> = (1..7).toMutableSet(),
    var oncePerDay: Boolean = false,
    var actions: MutableList<Action> = mutableListOf(),
    var lastRunDate: String = "",
    // Settings of the other triggers; each type uses its own.
    var placeName: String = "",
    /** Street address shown for the place, filled in when it is picked. */
    var placeAddress: String = "",
    var lat: Double = Double.NaN,
    var lng: Double = Double.NaN,
    var radius: Int = 200,
    var activity: String = "IN_VEHICLE",
    var battery: Int = 20,
    var appPkg: String = "",
    var appLabel: String = "",
    var keyword: String = "",
    var intervalMin: Int = 60,
    var sunOffset: Int = 0,
    var tagId: String = "",
    /** When the opposite event comes, put the sound mode and volume back. */
    var restoreOnEnd: Boolean = false,
    // Extra conditions.
    var skipHolidays: Boolean = false,
    var needHeadset: Boolean = false,
    var needCharging: Boolean = false,
    var atPlace: Boolean = false,
    var atName: String = "",
    var atLat: Double = Double.NaN,
    var atLng: Double = Double.NaN,
    /** Ask with a notification before running. */
    var confirm: Boolean = false,
    /** A date (yyyy-mm-dd) on which the routine rests. */
    var skipDate: String = "",
) {
    val hasAtPlace get() = !atLat.isNaN() && !atLng.isNaN()
    val restsToday get() = skipDate == java.time.LocalDate.now().toString()

    val hasLocation get() = !lat.isNaN() && !lng.isNaN()
    val restorable get() = actions.any { it.type == ActionType.SOUND_MODE || it.type == ActionType.MEDIA_VOLUME || it.type == ActionType.MUSIC || it.type == ActionType.YOUTUBE_TODAY }

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("categoryId", categoryId).put("enabled", enabled)
        .put("trigger", trigger.name)
        .put("devices", JSONArray().apply {
            devices.forEach { put(JSONObject().put("address", it.address).put("name", it.name)) }
        })
        .put("ssids", JSONArray(ssids))
        .put("atMinute", atMinute)
        .put("timeLimit", timeLimit).put("start", startMinute).put("end", endMinute)
        .put("days", JSONArray(days.sorted()))
        .put("oncePerDay", oncePerDay)
        .put("actions", JSONArray().apply { actions.forEach { put(it.toJson()) } })
        .put("lastRunDate", lastRunDate)
        .put("placeName", placeName).put("placeAddress", placeAddress).put("radius", radius).put("activity", activity)
        .put("battery", battery).put("appPkg", appPkg).put("appLabel", appLabel).put("keyword", keyword)
        .put("intervalMin", intervalMin).put("sunOffset", sunOffset).put("tagId", tagId)
        .put("restoreOnEnd", restoreOnEnd)
        .put("skipHolidays", skipHolidays).put("needHeadset", needHeadset).put("needCharging", needCharging)
        .put("atPlace", atPlace).put("atName", atName).put("confirm", confirm).put("skipDate", skipDate)
        .apply { if (hasAtPlace) put("atLat", atLat).put("atLng", atLng) }
        .apply { if (hasLocation) put("lat", lat).put("lng", lng) }

    fun copy(): Routine = fromJson(toJson())

    fun triggerSummary(): String {
        val what = when {
            trigger.isBluetooth ->
                (if (devices.isEmpty()) "(기기 선택 안 함)" else devices.joinToString(", ") { it.name }) +
                    if (trigger == TriggerType.BT_CONNECT) " 연결" else " 연결 해제"
            trigger.isWifi ->
                (if (ssids.isEmpty()) "(와이파이 선택 안 함)" else ssids.joinToString(", ")) +
                    if (trigger == TriggerType.WIFI_CONNECT) " 연결" else " 연결 해제"
            trigger.isPlace -> placeName.ifBlank { "(장소)" } + if (trigger == TriggerType.PLACE_ENTER) " 도착" else " 떠남"
            trigger.isActivity -> (ACTIVITIES[activity]?.substringAfter(" ") ?: activity) +
                if (trigger == TriggerType.ACTIVITY_START) " 시작" else " 끝남"
            trigger == TriggerType.TIME -> "매일 ${fmt(atMinute)}"
            trigger == TriggerType.INTERVAL -> intervalLabel(intervalMin) + "마다"
            trigger.isSun -> trigger.label + when {
                sunOffset < 0 -> " ${-sunOffset}분 전"
                sunOffset > 0 -> " ${sunOffset}분 후"
                else -> ""
            }
            trigger.isCalendar -> (if (keyword.isBlank()) "모든 일정" else "'$keyword' 일정") +
                if (trigger == TriggerType.CALENDAR_START) " 시작" else " 끝남"
            trigger == TriggerType.BATTERY_BELOW -> "배터리 $battery% 이하"
            trigger == TriggerType.BATTERY_ABOVE -> "배터리 $battery% 이상"
            trigger == TriggerType.APP_OPENED -> appLabel.ifBlank { "(앱)" } + " 열 때"
            trigger == TriggerType.NOTIFICATION -> appLabel.ifBlank { "모든 앱" } + " 알림" +
                if (keyword.isNotBlank()) " ('$keyword' 포함)" else ""
            else -> trigger.label
        }
        val parts = mutableListOf(what)
        if (timeLimit && trigger.hasTimeWindow) parts += "${fmt(startMinute)}~${fmt(endMinute)}"
        if (days.size < 7 && trigger.hasConditions) parts += daysLabel(days)
        if (restoreOnEnd && trigger.opposite != null && restorable) parts += "끝나면 되돌림"
        return parts.joinToString(" · ")
    }

    companion object {
        private val dayNames = listOf("월", "화", "수", "목", "금", "토", "일")
        fun dayName(d: Int) = dayNames[d - 1]
        fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
        fun intervalLabel(min: Int) = if (min % 60 == 0) "${min / 60}시간" else "${min}분"
        fun daysLabel(days: Set<Int>) = when (days) {
            setOf(1, 2, 3, 4, 5) -> "평일"
            setOf(6, 7) -> "주말"
            else -> days.sorted().joinToString("") { dayName(it) }
        }

        fun fromJson(o: JSONObject) = Routine(
            id = o.getInt("id"),
            name = o.optString("name"),
            categoryId = o.optInt("categoryId", Category.NONE),
            enabled = o.optBoolean("enabled", true),
            trigger = TriggerType.valueOf(o.optString("trigger", "BT_CONNECT")),
            devices = o.optJSONArray("devices").objects()
                .map { Device(it.getString("address"), it.getString("name")) }.toMutableList(),
            ssids = o.optJSONArray("ssids").strings().toMutableList(),
            atMinute = o.optInt("atMinute", 7 * 60),
            timeLimit = o.optBoolean("timeLimit", false),
            startMinute = o.optInt("start", 7 * 60),
            endMinute = o.optInt("end", 9 * 60),
            days = o.optJSONArray("days").let { a ->
                if (a == null) (1..7).toMutableSet() else (0 until a.length()).map { a.getInt(it) }.toMutableSet()
            },
            oncePerDay = o.optBoolean("oncePerDay", false),
            actions = o.optJSONArray("actions").objects().map { Action.fromJson(it) }.toMutableList(),
            lastRunDate = o.optString("lastRunDate"),
            placeName = o.optString("placeName"),
            placeAddress = o.optString("placeAddress"),
            lat = o.optDouble("lat"), lng = o.optDouble("lng"),
            radius = o.optInt("radius", 200),
            activity = o.optString("activity", "IN_VEHICLE"),
            battery = o.optInt("battery", 20),
            appPkg = o.optString("appPkg"), appLabel = o.optString("appLabel"),
            keyword = o.optString("keyword"),
            intervalMin = o.optInt("intervalMin", 60),
            sunOffset = o.optInt("sunOffset", 0),
            tagId = o.optString("tagId"),
            restoreOnEnd = o.optBoolean("restoreOnEnd", false),
            skipHolidays = o.optBoolean("skipHolidays", false),
            needHeadset = o.optBoolean("needHeadset", false),
            needCharging = o.optBoolean("needCharging", false),
            atPlace = o.optBoolean("atPlace", false),
            atName = o.optString("atName"),
            atLat = o.optDouble("atLat"), atLng = o.optDouble("atLng"),
            confirm = o.optBoolean("confirm", false),
            skipDate = o.optString("skipDate"),
        )
    }
}

fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }
