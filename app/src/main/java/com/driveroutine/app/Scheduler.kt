package com.driveroutine.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** One exact alarm per enabled TIME routine, re-armed after each run. */
object Scheduler {
    private fun pending(ctx: Context, id: Int, create: Boolean): PendingIntent? {
        val intent = Intent(ctx, AlarmReceiver::class.java).putExtra("routineId", id)
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(ctx, id, intent, flags)
    }

    fun syncAll(ctx: Context) {
        Store.routines(ctx).forEach { r ->
            if (r.enabled && r.trigger == TriggerType.TIME && r.days.isNotEmpty()) schedule(ctx, r) else cancel(ctx, r.id)
        }
    }

    fun cancel(ctx: Context, id: Int) {
        pending(ctx, id, create = false)?.let {
            ctx.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    fun canExact(ctx: Context) =
        Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun schedule(ctx: Context, r: Routine) {
        val next = nextTime(r) ?: return cancel(ctx, r.id)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, r.id, create = true)!!
        if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    private fun nextTime(r: Routine): LocalDateTime? {
        val now = LocalDateTime.now()
        val at = LocalTime.of(r.atMinute / 60, r.atMinute % 60)
        for (i in 0..7) {
            val day = LocalDate.now().plusDays(i.toLong())
            val t = day.atTime(at)
            if (t.isAfter(now) && day.dayOfWeek.value in r.days) return t
        }
        return null
    }
}
