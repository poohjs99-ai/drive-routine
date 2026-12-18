package com.driveroutine.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Shared look for both screens: grey page, rounded white cards, red accent. */
@SuppressLint("UseSwitchCompatOrMaterialCode", "SetTextI18n")
abstract class BaseActivity : Activity() {
    protected lateinit var root: LinearLayout
    protected val main = Handler(Looper.getMainLooper())

    private val ink = Color.parseColor("#141416")
    private val lime = Color.parseColor("#D7FF3F")
    /** Brand color for filled buttons and selection: ink on light, lime on dark. */
    protected val accent get() = if (night) lime else ink
    /** Text on top of [accent]. */
    protected val onAccent get() = if (night) ink else lime
    protected val night get() =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    protected val cardColor get() = if (night) Color.parseColor("#1A1B1E") else Color.WHITE
    protected val pageColor get() = if (night) Color.parseColor("#0B0B0C") else Color.parseColor("#F4F4F1")
    protected val subText get() = if (night) Color.parseColor("#A0A0A0") else Color.parseColor("#6B6B6B")
    protected val chipColor get() = if (night) Color.parseColor("#26272B") else Color.parseColor("#F1F1EC")

    /** The screens in the ☰ menu. */
    enum class Nav(val label: String, val emoji: String, val cls: Class<out Activity>) {
        HOME("루틴", "⚡", MainActivity::class.java),
        GALLERY("추천 루틴", "💡", GalleryActivity::class.java),
        CALENDAR("캘린더", "📅", CalendarActivity::class.java),
        STATS("통계", "📊", StatsActivity::class.java),
        CATEGORIES("카테고리 편집", "🗂️", CategoryActivity::class.java),
        LOG("실행 기록", "📝", LogActivity::class.java),
        SETTINGS("설정·권한", "⚙️", SettingsActivity::class.java),
    }

    /** The menu entry of this screen, or null for a sub-screen with a back arrow. */
    protected open val nav: Nav? = null

    private lateinit var barTitle: TextView
    private lateinit var barActions: LinearLayout
    private lateinit var scrim: View
    private lateinit var drawer: LinearLayout
    private var drawerOpen = false

    private var langAtCreate = L.KO

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        L.refreshUserText(this)
        langAtCreate = L.lang
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(40))
        }
        val bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(6), dp(12), dp(6))
            addView(TextView(context).apply {
                text = if (nav != null) "☰" else "←"
                textSize = 22f
                gravity = Gravity.CENTER
                setOnClickListener { if (nav != null) openDrawer() else finish() }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
            barTitle = TextView(context).apply {
                textSize = 20f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(4), 0, 0, 0)
                text = nav?.label ?: ""
            }
            addView(barTitle, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            barActions = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
            addView(barActions)
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(ScrollView(context).apply { addView(root) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
        scrim = View(this).apply {
            setBackgroundColor(Color.parseColor("#80000000"))
            visibility = View.GONE
            alpha = 0f
            setOnClickListener { closeDrawer() }
        }
        drawer = buildDrawer()
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(pageColor)
            fitsSystemWindows = true
            addView(column)
            addView(scrim)
            addView(drawer, FrameLayout.LayoutParams(dp(290), MATCH_PARENT, Gravity.START))
        })
        L.watch(window.decorView)
    }

    override fun onResume() {
        super.onResume()
        L.refreshUserText(this)
        // The language was changed on another screen.
        if (L.lang != langAtCreate) recreate()
    }

    /** Puts a small button on the right of the top bar. */
    protected fun topAction(text: String, onClick: () -> Unit) {
        barActions.addView(TextView(this).apply {
            this.text = text
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(12), dp(10), dp(4), dp(10))
            setOnClickListener { onClick() }
        })
    }

    private fun buildDrawer() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(cardColor)
        setPadding(dp(14), dp(24), dp(14), dp(24))
        elevation = dp(8).toFloat()
        visibility = View.GONE
        isClickable = true
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, dp(20))
            addView(android.widget.ImageView(context).apply { setImageResource(R.mipmap.ic_launcher) },
                LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(12) })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(label("나만의 루틴", 18f, bold = true))
                addView(hint("버전 ${BuildConfig.VERSION_NAME}"))
            })
        })
        Nav.values().forEach { n ->
            val current = n == nav
            addView(TextView(context).apply {
                text = "${n.emoji}   ${n.label}"
                textSize = 16f
                setPadding(dp(14), dp(14), dp(14), dp(14))
                if (current) {
                    setTypeface(typeface, Typeface.BOLD)
                    background = rounded(tint(accent, if (night) 0x33 else 0x14), 14)
                }
                setOnClickListener { go(n) }
            }, block(bottom = 4))
        }
    }

    private fun go(n: Nav) {
        closeDrawer()
        if (n == nav) return
        val i = Intent(this, n.cls)
        if (n == Nav.HOME) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(i)
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
        if (nav != Nav.HOME) finish()
    }

    /** On Android 13+ the back gesture goes to this callback while the menu is open. */
    private val backCallback: Any? by lazy {
        if (Build.VERSION.SDK_INT >= 33) android.window.OnBackInvokedCallback { closeDrawer() } else null
    }

    private fun setBackCallback(on: Boolean) {
        if (Build.VERSION.SDK_INT < 33) return
        val cb = backCallback as android.window.OnBackInvokedCallback
        if (on) onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
        else onBackInvokedDispatcher.unregisterOnBackInvokedCallback(cb)
    }

    private fun openDrawer() {
        drawerOpen = true
        setBackCallback(true)
        scrim.visibility = View.VISIBLE
        drawer.visibility = View.VISIBLE
        drawer.translationX = -dp(290).toFloat()
        drawer.animate().translationX(0f).setDuration(200).start()
        scrim.animate().alpha(1f).setDuration(200).start()
    }

    private fun closeDrawer() {
        if (!drawerOpen) return
        drawerOpen = false
        setBackCallback(false)
        drawer.animate().translationX(-dp(290).toFloat()).setDuration(180)
            .withEndAction { drawer.visibility = View.GONE }.start()
        scrim.animate().alpha(0f).setDuration(180).withEndAction { scrim.visibility = View.GONE }.start()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (drawerOpen) closeDrawer() else @Suppress("DEPRECATION") super.onBackPressed()
    }

    /** Sets the top-bar title and, if given, a line of explanation at the top of the page. */
    protected fun heading(t: String, sub: String? = null) {
        barTitle.text = t
        if (sub != null) root.addView(hint(sub).apply { setPadding(dp(4), 0, 0, dp(14)) })
    }

    /** A labelled number, e.g. "실행 · 12". [color] marks its meaning next to the label. */
    protected fun statTile(label: String, value: String, color: Int? = null) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(10), dp(12))
        background = rounded(cardColor, 16)
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            if (color != null) addView(View(context).apply { background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(color) } }, LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(6) })
            addView(TextView(context).apply { text = label; textSize = 13f; setTextColor(subText) })
        })
        addView(TextView(context).apply {
            text = value; textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
        })
    }

    protected fun card(parent: ViewGroup = root, build: LinearLayout.() -> Unit): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(cardColor, 18)
            build()
        }
        parent.addView(c, block(bottom = 12))
        return c
    }

    /** A grey box inside a card, used for each action. */
    protected fun box(parent: LinearLayout, build: LinearLayout.() -> Unit) {
        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(chipColor, 12)
            build()
        }, block(bottom = 8))
    }

    /** A pill that can be selected, used for category filters and pickers. */
    protected fun chip(text: String, selected: Boolean, color: Int = accent, onClick: () -> Unit) =
        TextView(this).apply {
            this.text = text
            textSize = 14f
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = rounded(if (selected) color else chipColor, 20)
            if (selected) {
                setTextColor(if (color == accent) onAccent else Color.WHITE)
                setTypeface(typeface, Typeface.BOLD)
            }
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(8) }
        }

    /** An emoji on a soft tinted circle. */
    protected fun badge(emoji: String, color: Int, size: Int = 44) = TextView(this).apply {
        text = emoji
        textSize = size * 0.42f
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(tint(color, if (night) 0x55 else 0x26))
        }
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)).apply { marginEnd = dp(12) }
    }

    protected fun tint(color: Int, alpha: Int) = (color and 0x00FFFFFF) or (alpha shl 24)

    protected fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    protected fun title(t: String) = TextView(this).apply {
        text = t; textSize = 16f
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, 0, 0, dp(6))
    }

    protected fun label(t: String, size: Float = 15f, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    protected fun hint(t: String) = TextView(this).apply {
        text = t; textSize = 12f
        setTextColor(subText)
        setPadding(0, dp(2), 0, dp(4))
    }

    protected fun switchRow(text: String, value: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        this.text = text; textSize = 15f
        isChecked = value
        setPadding(0, dp(8), 0, dp(8))
        setOnCheckedChangeListener { _, on -> onChange(on) }
    }

    protected fun itemRow(text: String, onRemove: () -> Unit) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(label(text), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(TextView(context).apply {
            this.text = "✕"; textSize = 18f
            setTextColor(subText)
            setPadding(dp(14), dp(8), dp(4), dp(8))
            setOnClickListener { onRemove() }
        })
    }

    protected fun button(text: String, filled: Boolean = false, danger: Boolean = false, onClick: () -> Unit) =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            stateListAnimator = null
            minHeight = 0; minimumHeight = 0
            val color = if (danger) Color.parseColor("#E5484D") else accent
            if (filled) {
                setTextColor(if (danger) Color.WHITE else onAccent); textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                background = rounded(color, 28)
                setPadding(dp(20), dp(15), dp(20), dp(15))
            } else {
                setTextColor(color)
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                background = rounded(tint(color, if (night) 0x26 else 0x0F), 22)
                setPadding(dp(16), dp(10), dp(16), dp(10))
            }
            setOnClickListener { onClick() }
        }

    protected fun edit(value: String, hint: String, onChange: (String) -> Unit) = EditText(this).apply {
        setText(value)
        this.hint = hint
        isSingleLine = true
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = onChange(s.toString())
        })
    }

    protected fun row(vararg views: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        views.forEach { addView(it) }
    }

    protected fun block(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top); bottomMargin = dp(bottom) }

    protected fun weight1() = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)

    // ---------------------------------------------------------------- picker

    class PickItem(val key: String, val emoji: String, val label: String, val desc: String = "")
    class PickGroup(val emoji: String, val label: String, val desc: String, val items: List<PickItem>)

    /**
     * A two-step chooser in a bottom sheet: first the groups as large cards,
     * then the items of the group tapped. The group holding [selected] opens
     * straight away when [openSelected] is set.
     */
    protected fun showPicker(title: String, groups: List<PickGroup>, selected: String?, openSelected: Boolean = false,
                             onPick: (String) -> Unit) {
        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val head = TextView(this).apply { textSize = 19f; setTypeface(typeface, Typeface.BOLD) }
        val back = TextView(this).apply {
            text = "←"; textSize = 22f; gravity = Gravity.CENTER
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(4), dp(16), dp(24)) }
        val scroll = ScrollView(this).apply { addView(body) }
        lateinit var showGroups: () -> Unit

        fun showItems(g: PickGroup) {
            head.text = "${g.emoji}  ${g.label}"
            back.visibility = View.VISIBLE
            body.removeAllViews()
            body.addView(hint(g.desc).apply { setPadding(dp(4), 0, 0, dp(10)) })
            g.items.forEach { item ->
                val on = item.key == selected
                body.addView(LinearLayout(this).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(12), dp(14), dp(12))
                    background = rounded(if (on) tint(accent, if (night) 0x40 else 0x18) else chipColor, 16)
                    addView(badge(item.emoji, accent, 40))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(item.label, 16f, bold = true))
                        if (item.desc.isNotBlank()) addView(hint(item.desc).apply { setPadding(0, dp(2), 0, 0) })
                    }, weight1())
                    addView(TextView(context).apply {
                        text = if (on) "✓" else "›"; textSize = 20f
                        setTextColor(if (on) accent else subText)
                        setPadding(dp(8), 0, 0, 0)
                    })
                    setOnClickListener { dialog.dismiss(); onPick(item.key) }
                }, block(bottom = 8))
            }
            scroll.scrollTo(0, 0)
        }

        showGroups = {
            head.text = title
            back.visibility = View.GONE
            body.removeAllViews()
            groups.chunked(2).forEach { pair ->
                body.addView(LinearLayout(this).apply {
                    pair.forEachIndexed { i, g ->
                        val has = g.items.any { it.key == selected }
                        addView(LinearLayout(context).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(14), dp(14), dp(12), dp(14))
                            background = rounded(if (has) tint(accent, if (night) 0x40 else 0x18) else chipColor, 18)
                            addView(TextView(context).apply { text = g.emoji; textSize = 26f })
                            addView(label(g.label, 16f, bold = true).apply { setPadding(0, dp(8), 0, dp(2)) })
                            addView(hint(g.desc).apply { maxLines = 3 })
                            addView(TextView(context).apply {
                                text = "${g.items.size}  ›"; textSize = 12f
                                setTypeface(typeface, Typeface.BOLD)
                                setTextColor(subText)
                                setPadding(0, dp(6), 0, 0)
                            })
                            setOnClickListener { showItems(g) }
                        }, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply { if (i == 0) marginEnd = dp(10) })
                    }
                    if (pair.size == 1) addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { marginStart = dp(10) })
                }, block(bottom = 10))
            }
            scroll.scrollTo(0, 0)
        }
        back.setOnClickListener { showGroups() }

        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(cardColor)
                val r = dp(24).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            addView(View(context).apply { background = rounded(subText, 3); alpha = 0.4f },
                LinearLayout.LayoutParams(dp(40), dp(5)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(10) })
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(6), dp(8), dp(8))
                addView(back, LinearLayout.LayoutParams(dp(44), dp(44)))
                addView(head, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
                addView(TextView(context).apply {
                    text = "✕"; textSize = 18f; gravity = Gravity.CENTER; setTextColor(subText)
                    setOnClickListener { dialog.dismiss() }
                }, LinearLayout.LayoutParams(dp(44), dp(44)))
            })
            addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
        dialog.setContentView(sheet)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setLayout(MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.82).toInt())
            setGravity(Gravity.BOTTOM)
            L.watch(decorView)
        }
        val open = if (openSelected) groups.firstOrNull { g -> g.items.any { it.key == selected } } else null
        if (open != null) showItems(open) else showGroups()
        dialog.show()
    }

    protected fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    protected fun toast(t: String) = Toast.makeText(this, L.t(t), Toast.LENGTH_SHORT).show()
}
