package com.driveroutine.app

import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** How the routines have been doing: totals, days, hours, and each routine. */
@SuppressLint("SetTextI18n")
class StatsActivity : BaseActivity() {
    override val nav = Nav.STATS

    private var days = 7
    private val zone = ZoneId.systemDefault()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        heading("통계")
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        root.removeAllViews()
        root.addView(LinearLayout(this).apply {
            setPadding(0, 0, 0, dp(12))
            listOf(7 to "최근 7일", 30 to "최근 30일", 90 to "최근 90일").forEach { (n, l) ->
                addView(chip(l, days == n) { days = n; render() })
            }
        })

        val from = LocalDate.now().minusDays(days - 1L)
        val records = History.all(this).filter {
            !Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate().isBefore(from) && it.status != RunStatus.RESTORE
        }
        val run = records.count { it.status == RunStatus.RUN }
        val skip = records.count { it.status == RunStatus.SKIP }
        val fail = records.count { it.status == RunStatus.FAIL }

        // totals
        val rate = if (run + fail == 0) "–" else "${run * 100 / (run + fail)}%"
        listOf(
            listOf(Triple("실행", "$run", Charts.GOOD), Triple("건너뜀", "$skip", Charts.WARNING)),
            listOf(Triple("실패", "$fail", Charts.CRITICAL), Triple("성공률", rate, null)),
        ).forEach { pair ->
            root.addView(LinearLayout(this).apply {
                pair.forEachIndexed { i, (l, v, c) ->
                    addView(statTile(l, v, c), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (i == 0) marginEnd = dp(8) })
                }
            }, block(bottom = 8))
        }
        root.addView(hint("성공률 = 실행 ÷ (실행 + 실패). 조건이 안 맞아 건너뛴 건 실패로 치지 않아요.")
            .apply { setPadding(dp(4), 0, 0, dp(12)) })

        if (records.isEmpty()) {
            card {
                addView(label("아직 기록이 없어요", 16f, bold = true))
                addView(hint("루틴이 실행되면 날짜별·시간대별로 여기에 쌓여요."))
            }
            return
        }

        // by day: stacked run / skipped / failed
        card {
            addView(title("날짜별"))
            addView(legend())
            val byDay = records.groupBy { Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate() }
            addView(ColumnChart(context).apply {
                surface = cardColor
                colors = listOf(Charts.GOOD, Charts.WARNING, Charts.CRITICAL)
                labelEvery = when (days) { 7 -> 1; 30 -> 5; else -> 15 }
                columns = (0 until days).map { i ->
                    val d = from.plusDays(i.toLong())
                    val list = byDay[d].orEmpty()
                    ColumnChart.Column(
                        if (days == 7) d.format(DateTimeFormatter.ofPattern("E", L.locale)) else "${d.monthValue}/${d.dayOfMonth}",
                        listOf(list.count { it.status == RunStatus.RUN }, list.count { it.status == RunStatus.SKIP },
                            list.count { it.status == RunStatus.FAIL }),
                    )
                }
            }, block(top = 8))
        }

        // by hour: when routines actually run
        card {
            addView(title("시간대별 실행"))
            addView(hint("루틴이 실제로 실행된 시각이에요."))
            val ran = records.filter { it.status == RunStatus.RUN }
            val byHour = IntArray(24)
            ran.forEach { byHour[Instant.ofEpochMilli(it.time).atZone(zone).hour]++ }
            addView(ColumnChart(context).apply {
                surface = cardColor
                colors = listOf(Charts.GOOD)
                labelEvery = 6
                columns = (0 until 24).map { h -> ColumnChart.Column(when (L.lang) { L.EN -> "$h"; L.ZH -> "${h}时"; L.JA -> "${h}時"; else -> "${h}시" }, listOf(byHour[h])) }
            }, block(top = 8))
        }

        // each routine
        card {
            addView(title("루틴별"))
            val routines = Store.routines(this@StatsActivity)
            val byRoutine = records.groupBy { it.routineId }
            val ids = (routines.map { it.id } + byRoutine.keys).distinct()
            ids.forEach { id ->
                val list = byRoutine[id].orEmpty()
                val r = routines.firstOrNull { it.id == id }
                val name = r?.name?.ifBlank { r.trigger.label } ?: list.firstOrNull()?.name ?: return@forEach
                val rRun = list.count { it.status == RunStatus.RUN }
                val rSkip = list.count { it.status == RunStatus.SKIP }
                val rFail = list.count { it.status == RunStatus.FAIL }
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, dp(10), 0, dp(10))
                    addView(LinearLayout(context).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        addView(label((r?.trigger?.emoji ?: "🗑️") + "  " + name, 15f, bold = true), weight1())
                        addView(TextView(context).apply {
                            text = if (rRun + rFail == 0) "–" else "${rRun * 100 / (rRun + rFail)}%"
                            textSize = 15f; setTypeface(typeface, android.graphics.Typeface.BOLD)
                        })
                    })
                    addView(Meter(context).apply {
                        share = if (rRun + rFail == 0) 0f else rRun.toFloat() / (rRun + rFail)
                    }, block(top = 6, bottom = 6))
                    addView(hint("실행 $rRun · 건너뜀 $rSkip · 실패 $rFail" + (list.maxByOrNull { it.time }?.let {
                        " · 마지막 " + Instant.ofEpochMilli(it.time).atZone(zone)
                            .format(DateTimeFormatter.ofPattern("M/d HH:mm"))
                    } ?: "")))
                    list.filter { it.status == RunStatus.SKIP }.groupingBy { it.detail }.eachCount()
                        .maxByOrNull { it.value }?.let { (reason, n) -> addView(hint("자주 건너뛴 이유: $reason (${n}번)")) }
                })
            }
        }
    }

    private fun legend() = LinearLayout(this).apply {
        listOf(RunStatus.RUN, RunStatus.SKIP, RunStatus.FAIL).forEach { s ->
            addView(View(context).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Charts.color(s)) }
            }, LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(4); topMargin = dp(1) })
            addView(TextView(context).apply {
                text = s.label; textSize = 12f; setTextColor(subText); setPadding(0, 0, dp(14), 0)
            })
        }
        gravity = Gravity.CENTER_VERTICAL
    }
}
