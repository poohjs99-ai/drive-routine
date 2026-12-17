package com.driveroutine.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class RunStatus(val label: String) {
    RUN("실행"), SKIP("건너뜀"), FAIL("실패"), RESTORE("되돌림");
}

/** One time a routine was triggered: what happened and why. */
data class Record(
    val time: Long,
    val routineId: Int,
    val name: String,
    val status: RunStatus,
    val detail: String,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("t", time).put("id", routineId).put("n", name).put("s", status.name).put("d", detail)

    companion object {
        fun fromJson(o: JSONObject) = Record(
            o.getLong("t"), o.getInt("id"), o.optString("n"),
            RunStatus.valueOf(o.optString("s", "RUN")), o.optString("d"),
        )
    }
}

/** Run history for the calendar and statistics screens (last 120 days). */
object History {
    private const val MAX = 4000
    private const val KEEP_MS = 120L * 24 * 3600 * 1000
    private val lock = Any()

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("history", Context.MODE_PRIVATE)

    fun all(ctx: Context): List<Record> = synchronized(lock) {
        val arr = try { JSONArray(sp(ctx).getString("records", "[]")) } catch (e: Exception) { JSONArray() }
        arr.objects().mapNotNull { try { Record.fromJson(it) } catch (e: Exception) { null } }
    }

    fun add(ctx: Context, r: Record) = synchronized(lock) {
        val cutoff = System.currentTimeMillis() - KEEP_MS
        val list = (all(ctx) + r).filter { it.time >= cutoff }.takeLast(MAX)
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        sp(ctx).edit().putString("records", arr.toString()).apply()
    }

    fun clear(ctx: Context) = sp(ctx).edit().remove("records").apply()

    // ------------------------------------------------- restore snapshots

    /** Sound settings saved just before a routine changed them, per routine. */
    fun saveSnapshot(ctx: Context, routineId: Int, snapshot: JSONObject) = synchronized(lock) {
        val key = "snap_$routineId"
        // Keep the first one: the state from before the routine started.
        if (!sp(ctx).contains(key)) sp(ctx).edit().putString(key, snapshot.toString()).apply()
    }

    fun takeSnapshot(ctx: Context, routineId: Int): JSONObject? = synchronized(lock) {
        val key = "snap_$routineId"
        val s = sp(ctx).getString(key, null) ?: return null
        sp(ctx).edit().remove(key).apply()
        try { JSONObject(s) } catch (e: Exception) { null }
    }
}
