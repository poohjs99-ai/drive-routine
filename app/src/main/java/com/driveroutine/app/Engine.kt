package com.driveroutine.app

import android.content.Context
import java.time.LocalDate
import java.time.LocalTime

sealed class Event {
    data class Bluetooth(val address: String?, val name: String?, val connected: Boolean) : Event()
    data class Wifi(val ssid: String, val connected: Boolean) : Event()
    data class Power(val connected: Boolean) : Event()
    data class Time(val routineId: Int) : Event()
}

/** Matches events to routines, checks their conditions and runs their actions. */
object Engine {

    /** Call on a background thread. */
    fun fire(ctx: Context, event: Event) {
        Store.routines(ctx).filter { it.enabled && matches(it, event) }.forEach { r ->
            val label = r.name.ifBlank { r.trigger.label }
            val skip = skipReason(r)
            if (skip != null) {
                Store.log(ctx, "「$label」 건너뜀: $skip")
                return@forEach
            }
            // A car or headset needs a moment to take over audio.
            if (event is Event.Bluetooth && event.connected && r.actions.any { it.type.opensScreen }) {
                Thread.sleep(3000)
            }
            run(ctx, r, fromForeground = false)
        }
    }

    private fun matches(r: Routine, e: Event): Boolean = when (e) {
        is Event.Bluetooth ->
            r.trigger == (if (e.connected) TriggerType.BT_CONNECT else TriggerType.BT_DISCONNECT) &&
                r.devices.any { it.address.equals(e.address, ignoreCase = true) }
        is Event.Wifi ->
            r.trigger == (if (e.connected) TriggerType.WIFI_CONNECT else TriggerType.WIFI_DISCONNECT) &&
                r.ssids.any { it == e.ssid }
        is Event.Power ->
            r.trigger == (if (e.connected) TriggerType.POWER_CONNECT else TriggerType.POWER_DISCONNECT)
        is Event.Time -> r.trigger == TriggerType.TIME && r.id == e.routineId
    }

    private fun skipReason(r: Routine): String? {
        val today = LocalDate.now()
        if (today.dayOfWeek.value !in r.days) return "오늘(${Routine.dayName(today.dayOfWeek.value)})은 설정한 요일이 아님"
        if (r.trigger != TriggerType.TIME && r.timeLimit &&
            !inWindow(LocalTime.now(), r.startMinute, r.endMinute)
        ) return "시간대(${Routine.fmt(r.startMinute)}~${Routine.fmt(r.endMinute)}) 밖"
        if (r.oncePerDay && r.lastRunDate == today.toString()) return "오늘 이미 실행함"
        return null
    }

    fun inWindow(now: LocalTime, start: Int, end: Int): Boolean {
        val m = now.hour * 60 + now.minute
        return if (start <= end) m in start until end else m >= start || m < end
    }

    /** Runs every action in order. Returns a one-line summary of what happened. */
    fun run(ctx: Context, r: Routine, fromForeground: Boolean): String {
        val label = r.name.ifBlank { r.trigger.label }
        if (r.actions.isEmpty()) return "동작이 없어요".also { Store.log(ctx, "「$label」 $it") }

        val results = r.actions.map { a ->
            try { Actions.run(ctx, a, fromForeground) } catch (e: Exception) {
                Actions.Result(false, "${a.type.label} 실패: ${e.message}")
            }
        }
        if (!fromForeground && results.any { it.done }) {
            Store.update(ctx, r.id) { it.lastRunDate = LocalDate.now().toString() }
        }
        val summary = results.joinToString(" / ") { it.message }
        Store.log(ctx, (if (fromForeground) "「$label」 테스트: " else "「$label」 실행: ") + summary)
        return summary
    }
}
