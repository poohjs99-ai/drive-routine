package com.driveroutine.app

import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.EditText
import android.widget.TextView
import java.util.Locale

/**
 * The app is written in Korean. In English mode every text that reaches the screen
 * (views, dialogs, toasts, notifications) goes through [t], which turns it into English:
 * whole phrases first, then patterns with numbers, then known pieces inside longer text.
 * Things the user typed (routine, place, channel names…) are left as they are.
 */
object L {
    const val SYSTEM = "system"
    const val KO = "ko"
    const val EN = "en"
    private const val PREFS = "settings"

    const val ZH = "zh"
    const val JA = "ja"
    /** The choices in Settings, each in its own language. */
    val choices = listOf(SYSTEM to "시스템 설정 따름", KO to "한국어", EN to "English", ZH to "中文", JA to "日本語")

    @Volatile private var loaded: String? = null
    /** The language on screen: ko, en, zh or ja. */
    @Volatile var lang = KO
        private set
    /** True when text is translated, i.e. not Korean. */
    val on get() = lang != KO
    val en get() = lang == EN

    fun choice(ctx: Context): String =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", SYSTEM)!!

    fun load(ctx: Context) {
        val c = choice(ctx)
        if (c == loaded) return
        loaded = c
        lang = if (c != SYSTEM) c else when (Locale.getDefault().language) {
            "ko" -> KO; "zh" -> ZH; "ja" -> JA; else -> EN
        }
        synchronized(cache) { cache.clear() }
    }

    fun set(ctx: Context, c: String) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lang", c).commit()
        load(ctx)
    }

    /** For tests. */
    internal fun force(l: String) { lang = l; loaded = l; synchronized(cache) { cache.clear() } }

    val locale: Locale get() = when (lang) { EN -> Locale.ENGLISH; ZH -> Locale.SIMPLIFIED_CHINESE; JA -> Locale.JAPANESE; else -> Locale.KOREAN }

    /** Translates with the language read from [ctx], for code outside the screens. */
    fun t(ctx: Context, s: String): String { load(ctx); return t(s) }

    private val hangul = Regex("[가-힣]")
    private val cache = HashMap<String, String>()

    /** Text the user typed, which must not be translated. Refreshed when a screen opens. */
    @Volatile private var keep: List<String> = emptyList()

    fun refreshUserText(ctx: Context) {
        load(ctx)
        if (!on) return
        val s = HashSet<String>()
        Store.routines(ctx).forEach { r ->
            s += r.name; s += r.placeName; s += r.placeAddress; s += r.keyword; s += r.appLabel
            s += r.ssids; r.devices.forEach { s += it.name }
            r.actions.forEach { a -> s += a.text; s += a.appLabel; a.channels.forEach { s += it.name } }
        }
        Store.categories(ctx).forEach { s += it.name }
        val list = s.filter { it.length >= 2 && hangul.containsMatchIn(it) && it !in Dict.keys }
            .sortedByDescending { it.length }
        if (list != keep) { keep = list; synchronized(cache) { cache.clear() } }
    }

    fun t(s: String): String {
        if (!on || !hangul.containsMatchIn(s)) return s
        synchronized(cache) { cache[s]?.let { return it } }
        val out = translate(s)
        synchronized(cache) { if (cache.size > 4000) cache.clear(); cache[s] = out }
        return out
    }

    private val quoted = Regex("(?<=「)[^」]*(?=」)|(?<=재생: )\\[[^\\]]*] [^(]*(?= \\()")

    private val segment = Regex("^([^가-힣A-Za-z0-9(]*)(.+?)( \\d+)?\\s*$")

    private fun translate(input: String): String {
        Dict.words[input]?.let { return it }
        // Hide user text behind markers so nothing below touches it.
        val held = ArrayList<String>()
        fun hold(x: String): String { held += x; return "\u0001${held.size - 1}\u0002" }
        var s = quoted.replace(input) { hold(it.value) }
        keep.forEach { k -> if (s.contains(k)) s = s.replace(k, hold(k)) }
        Dict.words[s.trim()]?.let { w -> s = s.replace(s.trim(), w) }
        Dict.patterns.forEach { (re, f) -> s = re.replace(s, f) }
        s = s.split(" · ").joinToString(" · ") { seg ->
            val m = segment.matchEntire(seg) ?: return@joinToString seg
            Dict.words[m.groupValues[2]]?.let { m.groupValues[1] + it + m.groupValues[3] } ?: seg
        }
        s = Dict.pieces.replace(s) { Dict.words[it.value] ?: it.value }
        s = Regex("\u0001(\\d+)\u0002").replace(s) { held[it.groupValues[1].toInt()] }
        if (lang == EN) s = s.replace('「', '“').replace('」', '”')
        // A sentence that started in Korean starts with a capital in English.
        if (lang == EN && s.isNotEmpty() && s[0].isLowerCase() && !input[0].isLetter().and(input[0] < '\u0080')) s = s[0].uppercase() + s.substring(1)
        return s
    }

    // ------------------------------------------------------------------ views

    /** Translates every text in [root] each time it is about to be drawn. */
    fun watch(root: View) {
        val listener = ViewTreeObserver.OnPreDrawListener { if (on) walk(root); true }
        if (root.isAttachedToWindow) root.viewTreeObserver.addOnPreDrawListener(listener)
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.viewTreeObserver.removeOnPreDrawListener(listener)
                v.viewTreeObserver.addOnPreDrawListener(listener)
            }
            override fun onViewDetachedFromWindow(v: View) {}
        })
    }

    fun walk(v: View) {
        if (v is TextView) {
            if (v !is EditText) {
                val cur = v.text?.toString() ?: ""
                val tr = t(cur)
                if (tr != cur) v.text = tr
            }
            val h = v.hint?.toString()
            if (h != null) { val th = t(h); if (th != h) v.hint = th }
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
    }
}

/** An AlertDialog builder whose dialogs follow the language setting. */
class Dlg(ctx: Context) : AlertDialog.Builder(ctx) {
    init { L.load(ctx) }
    override fun create(): AlertDialog = super.create().also { d ->
        d.window?.decorView?.let { L.watch(it) }
    }
}
