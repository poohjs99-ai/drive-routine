package com.driveroutine.app

import android.content.Context
import org.json.JSONArray
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Routines and the run log, kept in SharedPreferences. */
object Store {
    private const val FILE = "store"
    private val lock = Any()

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun routines(ctx: Context): List<Routine> = synchronized(lock) {
        val sp = sp(ctx)
        if (!sp.contains("routines")) migrateV1(ctx)
        val arr = try { JSONArray(sp.getString("routines", "[]")) } catch (e: Exception) { JSONArray() }
        arr.objects().mapNotNull { try { Routine.fromJson(it) } catch (e: Exception) { null } }
    }

    fun routine(ctx: Context, id: Int) = routines(ctx).firstOrNull { it.id == id }

    private fun saveAll(ctx: Context, list: List<Routine>) {
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        sp(ctx).edit().putString("routines", arr.toString()).commit()
    }

    /** Inserts or replaces a routine, then re-arms alarms and the monitor service. */
    fun save(ctx: Context, r: Routine) {
        synchronized(lock) {
            val list = routines(ctx).toMutableList()
            if (r.id <= 0) r.id = nextId(ctx)
            val i = list.indexOfFirst { it.id == r.id }
            if (i >= 0) list[i] = r else list += r
            saveAll(ctx, list)
        }
        applyChanges(ctx)
    }

    fun delete(ctx: Context, id: Int) {
        synchronized(lock) { saveAll(ctx, routines(ctx).filter { it.id != id }) }
        Scheduler.cancel(ctx, id)
        applyChanges(ctx)
    }

    /** Changes one routine in place without re-arming anything (e.g. lastRunDate). */
    fun update(ctx: Context, id: Int, change: (Routine) -> Unit) = synchronized(lock) {
        val list = routines(ctx)
        list.firstOrNull { it.id == id }?.let(change)
        saveAll(ctx, list)
    }

    fun applyChanges(ctx: Context) {
        Scheduler.syncAll(ctx)
        MonitorService.sync(ctx)
        Places.sync(ctx)
    }

    private fun nextId(ctx: Context): Int {
        val sp = sp(ctx)
        val id = maxOf(sp.getInt("nextId", 1), (routines(ctx).maxOfOrNull { it.id } ?: 0) + 1)
        sp.edit().putInt("nextId", id + 1).commit()
        return id
    }

    // --------------------------------------------------------------- backup

    /** Routines and categories as one JSON file the user can keep. */
    fun exportJson(ctx: Context): String = synchronized(lock) {
        org.json.JSONObject()
            .put("app", "myroutine").put("format", 1)
            .put("routines", JSONArray().apply { routines(ctx).forEach { put(it.toJson()) } })
            .put("categories", JSONArray().apply { categories(ctx).forEach { put(it.toJson()) } })
            .toString(2)
    }

    /** Replaces routines and categories with a backup; returns how many routines came back. */
    fun importJson(ctx: Context, text: String): Int {
        val o = org.json.JSONObject(text)
        require(o.optString("app") == "myroutine") { "나만의 루틴 백업 파일이 아니에요" }
        val list = o.getJSONArray("routines").objects().map { Routine.fromJson(it) }
        val cats = o.optJSONArray("categories")?.objects()?.map { Category.fromJson(it) }
        synchronized(lock) {
            if (cats != null) saveCategories(ctx, cats)
            saveAll(ctx, list)
            sp(ctx).edit().putInt("nextId", (list.maxOfOrNull { it.id } ?: 0) + 1).commit()
        }
        applyChanges(ctx)
        return list.size
    }

    // ----------------------------------------------------------- categories

    fun categories(ctx: Context): List<Category> = synchronized(lock) {
        val sp = sp(ctx)
        if (!sp.contains("categories")) saveCategories(ctx, Category.defaults())
        val arr = try { JSONArray(sp.getString("categories", "[]")) } catch (e: Exception) { JSONArray() }
        arr.objects().map { Category.fromJson(it) }
    }

    /** The category a routine shows under; "미분류" when it has none or it was deleted. */
    fun categoryOf(ctx: Context, id: Int, all: List<Category> = categories(ctx)) =
        all.firstOrNull { it.id == id } ?: Category.uncategorized

    /** Saves the whole list; its order is the order on screen. */
    fun saveCategories(ctx: Context, list: List<Category>) = synchronized(lock) {
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        sp(ctx).edit().putString("categories", arr.toString()).commit()
    }

    fun upsertCategory(ctx: Context, c: Category) = synchronized(lock) {
        val list = categories(ctx).toMutableList()
        if (c.id <= 0) c.id = (list.maxOfOrNull { it.id } ?: 0) + 1
        val i = list.indexOfFirst { it.id == c.id }
        if (i >= 0) list[i] = c else list += c
        saveCategories(ctx, list)
    }

    /** Deletes a category; its routines move to "미분류". */
    fun deleteCategory(ctx: Context, id: Int) = synchronized(lock) {
        saveCategories(ctx, categories(ctx).filter { it.id != id })
        saveAll(ctx, routines(ctx).onEach { if (it.categoryId == id) it.categoryId = Category.NONE })
    }

    // ------------------------------------------------------------------ log

    fun logs(ctx: Context): List<String> =
        sp(ctx).getString("logs", "")!!.split("\n").filter { it.isNotBlank() }

    fun log(ctx: Context, message: String) = synchronized(lock) {
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
        val updated = (listOf("[$stamp] $message") + logs(ctx)).take(50)
        sp(ctx).edit().putString("logs", updated.joinToString("\n")).apply()
    }

    fun clearLogs(ctx: Context) = sp(ctx).edit().remove("logs").apply()

    // ------------------------------------------------------------ migration

    /** Turns the settings of version 1.0 (a single car routine) into the first routine. */
    private fun migrateV1(ctx: Context) {
        val old = ctx.applicationContext.getSharedPreferences("routine", Context.MODE_PRIVATE)
        val list = mutableListOf<Routine>()
        if (old.contains("channels") || old.contains("devices")) {
            val channels = JSONArray(old.getString("channels", "[]")).objects()
                .map { Channel(it.getString("id"), it.getString("name")) }
            val devices = JSONArray(old.getString("devices", "[]")).objects()
                .map { Device(it.getString("address"), it.getString("name")) }
            list += Routine(
                id = 1,
                name = "차 타면 유튜브",
                categoryId = 1, // 🚗 운전 in the default categories
                enabled = old.getBoolean("enabled", true),
                trigger = TriggerType.BT_CONNECT,
                devices = devices.toMutableList(),
                timeLimit = old.getBoolean("timeLimit", true),
                startMinute = old.getInt("start", 7 * 60),
                endMinute = old.getInt("end", 9 * 60),
                days = old.getString("days", "1,2,3,4,5,6,7")!!.split(",")
                    .mapNotNull { it.toIntOrNull() }.toMutableSet(),
                oncePerDay = old.getBoolean("oncePerDay", true),
                actions = mutableListOf(
                    Action(
                        ActionType.YOUTUBE_TODAY,
                        channels = channels.toMutableList(),
                        excludeShorts = old.getBoolean("excludeShorts", true),
                        fallbackLatest = old.getBoolean("fallbackLatest", false),
                    )
                ),
                lastRunDate = old.getString("lastRunDate", "")!!,
            )
        }
        saveAll(ctx, list)
        sp(ctx).edit().putInt("nextId", 2).commit()
    }
}
