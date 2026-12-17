package com.driveroutine.app

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * One exact alarm per routine whose trigger is a moment in time (a clock time,
 * an interval, sunrise or sunset, a calendar event), re-armed after each run.
 */
object Scheduler {
    private val timed = setOf(
        TriggerType.TIME, TriggerType.INTERVAL, TriggerType.SUNRISE, TriggerType.SUNSET,
        TriggerType.CALENDAR_START, TriggerType.CALENDAR_END,
    )

    private fun pending(ctx: Context, id: Int, type: TriggerType?, create: Boolean): PendingIntent? {
        val intent = Intent(ctx, AlarmReceiver::class.java).putExtra("routineId", id)
        if (type != null) intent.putExtra("type", type.name)
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(ctx, id, intent, flags)
    }

    fun syncAll(ctx: Context) {
        Store.routines(ctx).forEach { r ->
            if (r.enabled && r.trigger in timed && r.days.isNotEmpty()) schedule(ctx, r) else cancel(ctx, r.id)
        }
    }

    fun cancel(ctx: Context, id: Int) {
        pending(ctx, id, null, create = false)?.let {
            ctx.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    fun canExact(ctx: Context) =
        Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun schedule(ctx: Context, r: Routine) {
        val (next, type) = next(ctx, r) ?: return cancel(ctx, r.id)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, r.id, type, create = true)!!
        if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    /** When this routine's alarm should next go off, and which event it is. */
    fun next(ctx: Context, r: Routine): Pair<LocalDateTime, TriggerType>? {
        val now = LocalDateTime.now()
        return when (r.trigger) {
            TriggerType.TIME -> daily(r) { day -> day.atTime(LocalTime.of(r.atMinute / 60, r.atMinute % 60)) }
                ?.let { it to r.trigger }
            TriggerType.INTERVAL -> {
                // Aligned to the clock (every 30 min = :00 and :30) so it does not drift.
                val step = r.intervalMin.coerceAtLeast(15)
                val minutes = now.hour * 60 + now.minute
                val nextMin = (minutes / step + 1) * step
                now.toLocalDate().atStartOfDay().plusMinutes(nextMin.toLong()) to r.trigger
            }
            TriggerType.SUNRISE, TriggerType.SUNSET -> {
                val lat = if (r.hasLocation) r.lat else Sun.SEOUL_LAT
                val lng = if (r.hasLocation) r.lng else Sun.SEOUL_LNG
                daily(r) { day ->
                    Sun.time(day, lat, lng, rise = r.trigger == TriggerType.SUNRISE)?.plusMinutes(r.sunOffset.toLong())
                }?.let { it to r.trigger }
            }
            TriggerType.CALENDAR_START, TriggerType.CALENDAR_END -> nextCalendar(ctx, r)
            else -> null
        }
    }

    private fun daily(r: Routine, at: (LocalDate) -> LocalDateTime?): LocalDateTime? {
        val now = LocalDateTime.now()
        for (i in 0..8) {
            val day = LocalDate.now().plusDays(i.toLong())
            if (day.dayOfWeek.value !in r.days) continue
            val t = at(day) ?: continue
            if (t.isAfter(now)) return t
        }
        return null
    }

    /**
     * Next start or end of a matching event in the coming two weeks. With the
     * restore option the other edge is armed too, so sound comes back afterwards.
     */
    private fun nextCalendar(ctx: Context, r: Routine): Pair<LocalDateTime, TriggerType>? {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().let {
            android.content.ContentUris.appendId(it, now - 24 * 3600_000L)
            android.content.ContentUris.appendId(it, now + 14 * 24 * 3600_000L)
            it.build()
        }
        val wantStart = r.trigger == TriggerType.CALENDAR_START || r.restoreOnEnd
        val wantEnd = r.trigger == TriggerType.CALENDAR_END || r.restoreOnEnd
        var best: Pair<Long, TriggerType>? = null
        fun consider(t: Long, type: TriggerType) {
            if (t > now && (best == null || t < best!!.first)) best = t to type
        }
        try {
            ctx.contentResolver.query(
                uri,
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    if (c.getInt(3) == 1) continue // all-day events have no real start
                    val title = c.getString(0) ?: ""
                    if (r.keyword.isNotBlank() && !title.contains(r.keyword, ignoreCase = true)) continue
                    if (wantStart) consider(c.getLong(1), TriggerType.CALENDAR_START)
                    if (wantEnd) consider(c.getLong(2), TriggerType.CALENDAR_END)
                }
            }
        } catch (e: Exception) {
            return null
        }
        return best?.let { (t, type) ->
            LocalDateTime.ofInstant(Instant.ofEpochMilli(t), ZoneId.systemDefault()) to type
        }
    }
}

/** Sunrise and sunset from the classic almanac formula (accurate to about a minute). */
object Sun {
    const val SEOUL_LAT = 37.5665
    const val SEOUL_LNG = 126.9780

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun norm(v: Double, m: Double) = ((v % m) + m) % m

    fun time(date: LocalDate, lat: Double, lng: Double, rise: Boolean): LocalDateTime? {
        val n = date.dayOfYear
        val lngHour = lng / 15
        val t = n + ((if (rise) 6.0 else 18.0) - lngHour) / 24
        val m = 0.9856 * t - 3.289
        val l = norm(m + 1.916 * sin(rad(m)) + 0.020 * sin(rad(2 * m)) + 282.634, 360.0)
        var ra = norm(deg(atan(0.91764 * tan(rad(l)))), 360.0)
        ra += floor(l / 90) * 90 - floor(ra / 90) * 90
        ra /= 15
        val sinDec = 0.39782 * sin(rad(l))
        val cosDec = cos(asin(sinDec))
        val cosH = (cos(rad(90.833)) - sinDec * sin(rad(lat))) / (cosDec * cos(rad(lat)))
        if (cosH > 1 || cosH < -1) return null // polar day or night
        val h = (if (rise) 360 - deg(acos(cosH)) else deg(acos(cosH))) / 15
        val localT = h + ra - 0.06571 * t - 6.622
        val ut = norm(localT - lngHour, 24.0)
        val utc = date.atStartOfDay(ZoneId.of("UTC")).plusSeconds((ut * 3600).toLong())
        var local = utc.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
        // The formula works in UTC days; bring the result back onto the asked local date.
        if (local.toLocalDate().isAfter(date)) local = local.minusDays(1)
        if (local.toLocalDate().isBefore(date)) local = local.plusDays(1)
        return local
    }
}
