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

enum class TriggerType(val label: String, val emoji: String) {
    BT_CONNECT("블루투스 기기 연결", "🔗"),
    BT_DISCONNECT("블루투스 기기 연결 해제", "👋"),
    TIME("특정 시각", "⏰"),
    WIFI_CONNECT("와이파이 연결", "📶"),
    WIFI_DISCONNECT("와이파이 연결 해제", "🚪"),
    POWER_CONNECT("충전 시작", "🔌"),
    POWER_DISCONNECT("충전 해제", "🔋");

    val isBluetooth get() = this == BT_CONNECT || this == BT_DISCONNECT
    val isWifi get() = this == WIFI_CONNECT || this == WIFI_DISCONNECT
    val isPower get() = this == POWER_CONNECT || this == POWER_DISCONNECT
}

enum class ActionType(val label: String, val emoji: String) {
    YOUTUBE_TODAY("유튜브 오늘 영상 재생", "▶️"),
    LAUNCH_APP("앱 실행", "📱"),
    OPEN_URL("링크 열기", "🔗"),
    SOUND_MODE("소리 모드 바꾸기", "🔔"),
    MEDIA_VOLUME("미디어 볼륨 맞추기", "🔊"),
    NOTIFY("알림 띄우기", "💬");

    val opensScreen get() = this == YOUTUBE_TODAY || this == LAUNCH_APP || this == OPEN_URL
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

    fun summary(): String = when (type) {
        ActionType.YOUTUBE_TODAY ->
            if (channels.isEmpty()) "유튜브 (채널 없음)" else "유튜브: " + channels.joinToString(", ") { it.name }
        ActionType.LAUNCH_APP -> "앱 실행: " + appLabel.ifBlank { "(선택 안 함)" }
        ActionType.OPEN_URL -> "링크: " + url.ifBlank { "(없음)" }
        ActionType.SOUND_MODE -> "소리 모드: " + ringerLabel(ringerMode)
        ActionType.MEDIA_VOLUME -> "미디어 볼륨 $volume%"
        ActionType.NOTIFY -> "알림: " + text.ifBlank { "(내용 없음)" }
    }

    /** A few words for the routine list. */
    fun shortSummary(): String = type.emoji + " " + when (type) {
        ActionType.YOUTUBE_TODAY -> "유튜브" + if (channels.size == 1) " · ${channels[0].name}" else if (channels.size > 1) " · 채널 ${channels.size}개" else ""
        ActionType.LAUNCH_APP -> appLabel.ifBlank { "앱 실행" }
        ActionType.OPEN_URL -> "링크"
        ActionType.SOUND_MODE -> ringerLabel(ringerMode)
        ActionType.MEDIA_VOLUME -> "볼륨 $volume%"
        ActionType.NOTIFY -> "알림"
    }

    companion object {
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
) {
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

    fun copy(): Routine = fromJson(toJson())

    fun triggerSummary(): String {
        val what = when {
            trigger.isBluetooth ->
                (if (devices.isEmpty()) "(기기 선택 안 함)" else devices.joinToString(", ") { it.name }) +
                    if (trigger == TriggerType.BT_CONNECT) " 연결" else " 연결 해제"
            trigger.isWifi ->
                (if (ssids.isEmpty()) "(와이파이 선택 안 함)" else ssids.joinToString(", ")) +
                    if (trigger == TriggerType.WIFI_CONNECT) " 연결" else " 연결 해제"
            trigger == TriggerType.TIME -> "매일 ${fmt(atMinute)}"
            else -> trigger.label
        }
        val parts = mutableListOf(what)
        if (timeLimit && trigger != TriggerType.TIME) parts += "${fmt(startMinute)}~${fmt(endMinute)}"
        if (days.size < 7) parts += daysLabel(days)
        return parts.joinToString(" · ")
    }

    companion object {
        private val dayNames = listOf("월", "화", "수", "목", "금", "토", "일")
        fun dayName(d: Int) = dayNames[d - 1]
        fun fmt(m: Int) = "%02d:%02d".format(m / 60, m % 60)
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
        )
    }
}

fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }
