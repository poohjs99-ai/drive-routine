package com.driveroutine.app

import android.content.Context
import java.time.LocalDate
import java.time.LocalTime

sealed class Event {
    data class Bluetooth(val address: String?, val name: String?, val connected: Boolean) : Event()
    data class Wifi(val ssid: String, val connected: Boolean) : Event()
    /** Events with nothing to compare but their type: screen, charger, boot, shake… */
    data class Simple(val type: TriggerType) : Event()
    data class Battery(val level: Int, val previous: Int) : Event()
    data class App(val pkg: String) : Event()
    data class Notification(val pkg: String, val text: String) : Event()
    data class Place(val routineId: Int, val enter: Boolean) : Event()
    data class Activity(val type: String, val enter: Boolean) : Event()
    data class Nfc(val tagId: String) : Event()
    /** An alarm or button aimed at one routine (time, interval, sun, calendar, shortcut). */
    data class Routine(val routineId: Int, val type: TriggerType) : Event()
}

/** Matches events to routines, checks their conditions and runs their actions. */
object Engine {

    /** Call on a background thread. [fromForeground] is true when the user just tapped something. */
    fun fire(ctx: Context, event: Event, fromForeground: Boolean = false) {
        Store.routines(ctx).filter { it.enabled }.forEach { r ->
            when {
                matches(r, event, r.trigger) -> start(ctx, r, event, fromForeground)
                r.restoreOnEnd && r.trigger.opposite?.let { matches(r, event, it) } == true -> restore(ctx, r)
            }
        }
    }

    private fun start(ctx: Context, r: Routine, event: Event, fromForeground: Boolean) {
        val label = name(r)
        if (r.trigger.hasConditions) skipReason(r)?.let { reason ->
            Store.log(ctx, "「$label」 건너뜀: $reason")
            History.add(ctx, Record(System.currentTimeMillis(), r.id, label, RunStatus.SKIP, reason))
            return
        }
        // A car or headset needs a moment to take over audio.
        if (event is Event.Bluetooth && event.connected && r.actions.any { it.type.opensScreen }) Thread.sleep(3000)
        if (r.restoreOnEnd && r.trigger.opposite != null && r.restorable) {
            History.saveSnapshot(ctx, r.id, Actions.snapshot(ctx, r))
        }
        run(ctx, r, fromForeground, record = true)
    }

    private fun restore(ctx: Context, r: Routine) {
        val snap = History.takeSnapshot(ctx, r.id) ?: return
        val msg = Actions.restore(ctx, snap)
        Store.log(ctx, "「${name(r)}」 되돌림: $msg")
        History.add(ctx, Record(System.currentTimeMillis(), r.id, name(r), RunStatus.RESTORE, msg))
    }

    private fun name(r: Routine) = r.name.ifBlank { r.trigger.label }

    fun matches(r: Routine, e: Event, type: TriggerType): Boolean = when (e) {
        is Event.Bluetooth ->
            type == (if (e.connected) TriggerType.BT_CONNECT else TriggerType.BT_DISCONNECT) &&
                r.devices.any { it.address.equals(e.address, ignoreCase = true) }
        is Event.Wifi ->
            type == (if (e.connected) TriggerType.WIFI_CONNECT else TriggerType.WIFI_DISCONNECT) &&
                r.ssids.any { it == e.ssid }
        is Event.Simple -> type == e.type
        is Event.Battery -> when (type) {
            TriggerType.BATTERY_BELOW -> e.previous > r.battery && e.level <= r.battery
            TriggerType.BATTERY_ABOVE -> e.previous < r.battery && e.level >= r.battery
            else -> false
        }
        is Event.App -> type == TriggerType.APP_OPENED && r.appPkg == e.pkg
        is Event.Notification -> type == TriggerType.NOTIFICATION &&
            (r.appPkg.isBlank() || r.appPkg == e.pkg) &&
            (r.keyword.isBlank() || e.text.contains(r.keyword, ignoreCase = true))
        is Event.Place -> r.id == e.routineId && type == (if (e.enter) TriggerType.PLACE_ENTER else TriggerType.PLACE_EXIT)
        is Event.Activity -> r.activity == e.type &&
            type == (if (e.enter) TriggerType.ACTIVITY_START else TriggerType.ACTIVITY_END)
        is Event.Nfc -> type == TriggerType.NFC && r.tagId.isNotBlank() && r.tagId == e.tagId
        is Event.Routine -> r.id == e.routineId && type == e.type
    }

    private fun skipReason(r: Routine): String? {
        val today = LocalDate.now()
        if (today.dayOfWeek.value !in r.days) return "오늘(${Routine.dayName(today.dayOfWeek.value)})은 설정한 요일이 아님"
        if (r.trigger.hasTimeWindow && r.timeLimit && !inWindow(LocalTime.now(), r.startMinute, r.endMinute)) {
            return "시간대(${Routine.fmt(r.startMinute)}~${Routine.fmt(r.endMinute)}) 밖"
        }
        if (r.oncePerDay && r.lastRunDate == today.toString()) return "오늘 이미 실행함"
        return null
    }

    fun inWindow(now: LocalTime, start: Int, end: Int): Boolean {
        val m = now.hour * 60 + now.minute
        return if (start <= end) m in start until end else m >= start || m < end
    }

    /**
     * Runs every action in order and returns a one-line summary. [record]
     * puts it in the run history; tests from the editor are only logged.
     */
    fun run(ctx: Context, r: Routine, fromForeground: Boolean, record: Boolean = false): String {
        val label = name(r)
        if (r.actions.isEmpty()) return "동작이 없어요".also { Store.log(ctx, "「$label」 $it") }

        val results = r.actions.map { a ->
            try { Actions.run(ctx, a, fromForeground) } catch (e: Exception) {
                Actions.Result(false, "${a.type.label} 실패: ${e.message}")
            }
        }
        val done = results.any { it.done }
        if (record && done) Store.update(ctx, r.id) { it.lastRunDate = LocalDate.now().toString() }
        val summary = results.joinToString(" / ") { it.message }
        Store.log(ctx, (if (record) "「$label」 실행: " else "「$label」 테스트: ") + summary)
        if (record) {
            History.add(ctx, Record(System.currentTimeMillis(), r.id, label, if (done) RunStatus.RUN else RunStatus.FAIL, summary))
        }
        return summary
    }
}
