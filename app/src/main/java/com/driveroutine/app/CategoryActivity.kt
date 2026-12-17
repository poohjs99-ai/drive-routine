package com.driveroutine.app

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Add, rename, recolor, reorder and delete the categories routines are grouped by. */
@SuppressLint("SetTextI18n")
class CategoryActivity : BaseActivity() {
    override val nav = Nav.CATEGORIES

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render() {
        root.removeAllViews()
        heading("카테고리 편집", "루틴을 묶어서 한눈에 보이게 정리해요. 눌러서 이름·아이콘·색을 바꾸고, 화살표로 순서를 바꿔요.")

        val categories = Store.categories(this).toMutableList()
        val routines = Store.routines(this)

        if (categories.isEmpty()) card { addView(hint("카테고리가 없어요. 아래에서 추가해 주세요.")) }
        categories.forEachIndexed { i, c ->
            val count = routines.count { it.categoryId == c.id }
            card {
                setPadding(dp(14), dp(12), dp(8), dp(12))
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(badge(c.emoji, c.color))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(c.name, 16f, bold = true))
                        addView(hint("루틴 ${count}개"))
                    }, weight1())
                    addView(arrow("▲", enabled = i > 0) { move(categories, i, -1) })
                    addView(arrow("▼", enabled = i < categories.size - 1) { move(categories, i, 1) })
                })
                setOnClickListener { editDialog(c) }
            }
        }

        root.addView(button("+  새 카테고리", filled = true) {
            editDialog(Category(0, "", Category.EMOJIS[categories.size % Category.EMOJIS.size],
                Category.PALETTE[categories.size % Category.PALETTE.size]))
        }, block(top = 8))
    }

    private fun arrow(text: String, enabled: Boolean, onClick: () -> Unit) = TextView(this).apply {
        this.text = text
        textSize = 16f
        gravity = Gravity.CENTER
        setTextColor(if (enabled) accent else tint(subText, 0x40))
        setPadding(dp(12), dp(10), dp(12), dp(10))
        if (enabled) setOnClickListener { onClick() }
    }

    private fun move(list: MutableList<Category>, i: Int, by: Int) {
        val j = i + by
        if (j !in list.indices) return
        list[i] = list[j].also { list[j] = list[i] }
        Store.saveCategories(this, list)
        render()
    }

    private fun editDialog(original: Category) {
        val c = Category(original.id, original.name, original.emoji, original.color)
        val isNew = c.id <= 0

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), 0)
        }
        val preview = badge(c.emoji, c.color, size = 64).apply {
            (layoutParams as LinearLayout.LayoutParams).apply { marginEnd = 0; gravity = Gravity.CENTER_HORIZONTAL }
        }
        val name = EditText(this).apply {
            setText(c.name); hint = "카테고리 이름 (예: 운동)"; isSingleLine = true
        }
        content.addView(preview)
        content.addView(name)

        content.addView(label("아이콘", 14f, bold = true).apply { setPadding(0, dp(12), 0, dp(6)) })
        val emojiCells = mutableListOf<TextView>()
        val grid = GridLayout(this).apply { columnCount = 8 }
        fun refreshEmoji() = emojiCells.forEach { cell ->
            cell.background = if (cell.text == c.emoji) rounded(tint(c.color, 0x33), 10) else null
        }
        Category.EMOJIS.forEach { e ->
            val cell = TextView(this).apply {
                text = e; textSize = 20f; gravity = Gravity.CENTER
                setOnClickListener {
                    c.emoji = e; preview.text = e; refreshEmoji()
                }
            }
            emojiCells += cell
            grid.addView(cell, GridLayout.LayoutParams().apply { width = dp(36); height = dp(40) })
        }
        content.addView(grid)

        content.addView(label("색", 14f, bold = true).apply { setPadding(0, dp(12), 0, dp(6)) })
        val swatches = mutableListOf<Pair<TextView, Int>>()
        fun refreshColor() {
            swatches.forEach { (v, col) ->
                (v.background as GradientDrawable).setStroke(if (col == c.color) dp(3) else 0, if (night) Color.WHITE else Color.parseColor("#222222"))
                v.text = if (col == c.color) "✓" else ""
            }
            (preview.background as GradientDrawable).setColor(tint(c.color, if (night) 0x55 else 0x26))
            refreshEmoji()
        }
        content.addView(LinearLayout(this).apply {
            Category.PALETTE.forEach { col ->
                val v = TextView(context).apply {
                    gravity = Gravity.CENTER; setTextColor(Color.WHITE); textSize = 13f
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(col) }
                    setOnClickListener { c.color = col; refreshColor() }
                }
                swatches += v to col
                addView(v, LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(6) })
            }
        })
        refreshColor()

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (isNew) "새 카테고리" else "카테고리 수정")
            .setView(android.widget.ScrollView(this).apply { addView(content) })
            .setPositiveButton("저장", null)
            .setNegativeButton("취소", null)
        if (!isNew) dialog.setNeutralButton("삭제") { _, _ -> confirmDelete(c) }
        val d = dialog.show()
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val n = name.text.toString().trim()
            if (n.isEmpty()) return@setOnClickListener toast("이름을 입력해 주세요")
            c.name = n
            Store.upsertCategory(this, c)
            d.dismiss()
            render()
        }
    }

    private fun confirmDelete(c: Category) {
        AlertDialog.Builder(this)
            .setMessage("「${c.name}」 카테고리를 삭제할까요?\n안에 있던 루틴은 지워지지 않고 '미분류'로 옮겨져요.")
            .setPositiveButton("삭제") { _, _ -> Store.deleteCategory(this, c.id); render() }
            .setNegativeButton("취소", null)
            .show()
    }
}
