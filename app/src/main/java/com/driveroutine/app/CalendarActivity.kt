package com.driveroutine.app

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Month view of the run history: dots per day, details for the chosen day. */
@SuppressLint("SetTextI18n")
class CalendarActivity : BaseActivity() {
    override val nav = Nav.CALENDAR

    private var month = YearMonth.now()
    private var selected = LocalDate.now()
    private var filter: Int? = null
    private val zone = ZoneId.systemDefault()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        heading("캘린더")
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun dayOf(r: Record) = Instant.ofEpochMilli(r.time).atZone(zone).toLocalDate()

    private fun render() {
        root.removeAllViews()
        root.addView(hint("루틴이 언제 실행되고 건너뛰었는지 날짜별로 보여줘요.").apply { setPadding(dp(4), 0, 0, dp(10)) })

        val routines = Store.routines(this)
        val records = History.all(this).filter { filter == null || it.routineId == filter }
        val byDay = records.groupBy { dayOf(it) }

        // routine filter
        val chips = LinearLayout(this).apply { setPadding(0, 0, 0, dp(12)) }
        chips.addView(chip("전체", filter == null) { filter = null; render() })
        routines.forEach { r ->
            chips.addView(chip(r.trigger.emoji + " " + r.name.ifBlank { r.trigger.label }, filter == r.id) { filter = r.id; render() })
        }
        root.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chips) })

        card {
            // month switcher
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(arrow("‹") { month = month.minusMonths(1); render() })
                addView(label(if (L.on) month.format(DateTimeFormatter.ofPattern(if (L.en) "MMMM yyyy" else "yyyy年M月", L.locale)) else "${month.year}년 ${month.monthValue}월", 18f, bold = true).apply { gravity = Gravity.CENTER },
                    weight1())
                addView(arrow("›") { month = month.plusMonths(1); render() })
            })
            addView(legend(), block(top = 4, bottom = 8))

            // weekday header, Sunday first like the phone's calendar
            val names = listOf("일", "월", "화", "수", "목", "금", "토")
            addView(LinearLayout(context).apply {
                names.forEachIndexed { i, n ->
                    addView(TextView(context).apply {
                        text = n; textSize = 12f; gravity = Gravity.CENTER
                        setTextColor(when (i) { 0 -> Charts.CRITICAL; 6 -> Color.parseColor("#3B82F6"); else -> subText })
                    }, weight1())
                }
            }, block(bottom = 4))

            val first = month.atDay(1)
            val offset = first.dayOfWeek.value % 7 // Sunday = 0
            val cells = offset + month.lengthOfMonth()
            val rows = (cells + 6) / 7
            for (row in 0 until rows) {
                addView(LinearLayout(context).apply {
                    for (col in 0 until 7) {
                        val dayNum = row * 7 + col - offset + 1
                        if (dayNum < 1 || dayNum > month.lengthOfMonth()) {
                            addView(View(context), LinearLayout.LayoutParams(0, dp(52), 1f))
                        } else {
                            val date = month.atDay(dayNum)
                            addView(dayCell(date, byDay[date].orEmpty()), LinearLayout.LayoutParams(0, dp(52), 1f))
                        }
                    }
                })
            }
        }

        // the chosen day
        val list = byDay[selected].orEmpty().sortedByDescending { it.time }
        card {
            addView(title(selected.format(DateTimeFormatter.ofPattern(when (L.lang) { L.EN -> "EEE, MMM d"; L.KO -> "M월 d일 (E)"; else -> "M月d日 (E)" }, L.locale))))
            if (list.isEmpty()) addView(hint("이 날은 실행된 루틴이 없어요."))
            list.forEach { r ->
                addView(LinearLayout(context).apply {
                    gravity = Gravity.TOP
                    setPadding(0, dp(8), 0, dp(8))
                    addView(TextView(context).apply {
                        text = Instant.ofEpochMilli(r.time).atZone(zone).toLocalTime()
                            .format(DateTimeFormatter.ofPattern("HH:mm"))
                        textSize = 13f; setTextColor(subText)
                    }, LinearLayout.LayoutParams(dp(48), android.view.ViewGroup.LayoutParams.WRAP_CONTENT))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(LinearLayout(context).apply {
                            gravity = Gravity.CENTER_VERTICAL
                            addView(statusPill(r.status))
                            addView(label(r.name, 15f, bold = true))
                        })
                        addView(hint(r.detail))
                    }, weight1())
                })
            }
        }
    }

    private fun arrow(t: String, onClick: () -> Unit) = TextView(this).apply {
        text = t; textSize = 26f; gravity = Gravity.CENTER
        setPadding(dp(16), 0, dp(16), dp(4))
        setOnClickListener { onClick() }
    }

    private fun legend() = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        listOf(RunStatus.RUN, RunStatus.SKIP, RunStatus.FAIL).forEach { s ->
            addView(dot(Charts.color(s), 8))
            addView(TextView(context).apply {
                text = s.label; textSize = 12f; setTextColor(subText); setPadding(dp(4), 0, dp(14), 0)
            })
        }
    }

    private fun dot(color: Int, size: Int) = View(this).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)).apply { marginEnd = dp(2); marginStart = dp(2) }
    }

    private fun statusPill(s: RunStatus) = TextView(this).apply {
        text = s.label; textSize = 11f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (s == RunStatus.SKIP) Color.parseColor("#0B0B0B") else Color.WHITE)
        setPadding(dp(7), dp(2), dp(7), dp(2))
        background = rounded(Charts.color(s), 8)
        layoutParams = LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
    }

    private fun dayCell(date: LocalDate, records: List<Record>) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, dp(4), 0, dp(4))
        val isSel = date == selected
        val isToday = date == LocalDate.now()
        addView(TextView(context).apply {
            text = "${date.dayOfMonth}"
            textSize = 14f
            gravity = Gravity.CENTER
            if (isToday || isSel) setTypeface(typeface, Typeface.BOLD)
            if (isSel) {
                setTextColor(onAccent)
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(accent) }
            } else if (isToday) {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setStroke(dp(1), accent); setColor(Color.TRANSPARENT)
                }
            }
        }, LinearLayout.LayoutParams(dp(28), dp(28)))
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
            listOf(RunStatus.RUN, RunStatus.SKIP, RunStatus.FAIL).forEach { s ->
                if (records.any { it.status == s }) addView(dot(Charts.color(s), 6))
            }
        })
        setOnClickListener { selected = date; render() }
    }
}
