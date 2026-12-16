package com.driveroutine.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(40))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(pageColor)
            fitsSystemWindows = true
            addView(root)
        })
    }

    protected fun heading(t: String, sub: String? = null) {
        root.addView(TextView(this).apply {
            text = t; textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(4), 0, 0, dp(4))
        })
        if (sub != null) root.addView(TextView(this).apply {
            text = sub; setTextColor(subText)
            setPadding(dp(4), 0, 0, dp(16))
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

    protected fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    protected fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
}
