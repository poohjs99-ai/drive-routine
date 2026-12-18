package com.driveroutine.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import kotlin.concurrent.thread

@SuppressLint("SetTextI18n", "UseSwitchCompatOrMaterialCode")
class MainActivity : BaseActivity() {

    override val nav = Nav.HOME

    private var release: Updater.Release? = null
    private var lastCheck = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Actions.ensureChannels(this)
        thread { Store.applyChanges(applicationContext) }
    }

    override fun onResume() {
        super.onResume()
        render()
        checkUpdate()
        thread {
            val found = try { Suggest.compute(applicationContext).firstOrNull() } catch (e: Exception) { null }
            main.post { if (found?.id != idea?.id) { idea = found; render() } }
        }
    }

    /** One routine suggested from the user's habits, worked out in the background. */
    private var idea: Suggest.Idea? = null

    private fun suggestionCard() {
        val i = idea ?: return
        card {
            addView(hint("💡 이런 루틴은 어때요?").apply { setPadding(0, 0, 0, dp(8)) })
            addView(row(
                badge(i.emoji, Charts.GOOD, 40),
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label(i.title, 15f, bold = true))
                    addView(hint(i.desc))
                    layoutParams = weight1()
                },
            ))
            addView(LinearLayout(context).apply {
                gravity = Gravity.END
                setPadding(0, dp(10), 0, 0)
                addView(button("괜찮아요") { Suggest.dismiss(this@MainActivity, i.id); idea = null; render() })
                addView(button("만들기", filled = true) {
                    Suggest.dismiss(this@MainActivity, i.id); idea = null
                    startActivity(Intent(this@MainActivity, EditActivity::class.java)
                        .putExtra("template", i.routine.toJson().toString()).putExtra("title", i.title))
                }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
            })
        }
    }

    /** Category shown, or null for all of them. */
    private var filter: Int? = null
    private var showPermissions = false

    private fun render() {
        root.removeAllViews()
        val routines = Store.routines(this)
        val categories = Store.categories(this)
        if (filter != null && filter != Category.NONE && categories.none { it.id == filter }) filter = null

        header(routines)
        permissionsCard(routines)
        parkingCard()
        suggestionCard()
        updateCard()
        filterChips(routines, categories)

        val shown = if (filter == null) routines else routines.filter { categoryKey(it, categories) == filter }
        if (shown.isEmpty()) {
            emptyState(filter?.let { Store.categoryOf(this, it, categories) })
        } else if (filter == null) {
            // Grouped by category, in the user's order, then "미분류".
            (categories + Category.uncategorized).forEach { c ->
                val inCat = routines.filter { categoryKey(it, categories) == c.id }
                if (inCat.isEmpty()) return@forEach
                sectionHeader(c, inCat.size)
                inCat.forEach { routineCard(it, c) }
            }
        } else {
            val c = Store.categoryOf(this, filter!!, categories)
            shown.forEach { routineCard(it, c) }
        }

        root.addView(button("+  새 루틴 만들기", filled = true) { open(-1) }, block(top = 8))
        if (shown.isNotEmpty()) root.addView(button("💡  추천 루틴 둘러보기") {
            startActivity(Intent(this, GalleryActivity::class.java))
        }, block(top = 8, bottom = 20))
    }

    /** Routines whose category was deleted count as "미분류". */
    private fun categoryKey(r: Routine, categories: List<Category>) =
        if (categories.any { it.id == r.categoryId }) r.categoryId else Category.NONE

    private fun header(routines: List<Routine>) {
        val on = routines.count { it.enabled }
        root.addView(hint(if (routines.isEmpty()) "조건이 맞으면 휴대폰이 알아서 움직여요"
            else "켜진 루틴 ${on}개 · 전체 ${routines.size}개").apply { setPadding(dp(4), 0, 0, dp(12)) })
        if (routines.isEmpty()) return

        // Today at a glance; tap for the statistics screen.
        val today = java.time.LocalDate.now()
        val zone = java.time.ZoneId.systemDefault()
        val records = History.all(this).filter {
            java.time.Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate() == today
        }
        root.addView(LinearLayout(this).apply {
            listOf(
                Triple("오늘 실행", RunStatus.RUN, Charts.GOOD),
                Triple("건너뜀", RunStatus.SKIP, Charts.WARNING),
                Triple("실패", RunStatus.FAIL, Charts.CRITICAL),
            ).forEachIndexed { i, (name, status, color) ->
                addView(statTile(name, "${records.count { it.status == status }}", color),
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (i < 2) marginEnd = dp(8) })
            }
            setOnClickListener { startActivity(Intent(this@MainActivity, StatsActivity::class.java)) }
        }, block(bottom = 14))
    }

    private fun filterChips(routines: List<Routine>, categories: List<Category>) {
        val row = LinearLayout(this).apply { setPadding(0, 0, 0, dp(14)) }
        row.addView(chip("전체 ${routines.size}", filter == null) { filter = null; render() })
        val withNone = if (routines.any { categoryKey(it, categories) == Category.NONE }) categories + Category.uncategorized else categories
        withNone.forEach { c ->
            val n = routines.count { categoryKey(it, categories) == c.id }
            row.addView(chip("${c.emoji} ${c.name} $n", filter == c.id, c.color) { filter = c.id; render() })
        }
        row.addView(chip("✎ 카테고리 편집", false) {
            startActivity(Intent(this, CategoryActivity::class.java))
        })
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })
    }

    private fun sectionHeader(c: Category, count: Int) {
        root.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(6), 0, dp(8))
            addView(View(context).apply { background = rounded(c.color, 4) }, LinearLayout.LayoutParams(dp(4), dp(18)).apply { marginEnd = dp(10) })
            addView(label("${c.emoji}  ${c.name}", 15f, bold = true))
            addView(hint("  $count"))
        })
    }

    private fun emptyState(c: Category?) = card {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(20), dp(28), dp(20), dp(28))
        addView(TextView(context).apply { text = c?.emoji ?: "✨"; textSize = 40f; gravity = Gravity.CENTER })
        addView(label(if (c == null) "첫 루틴을 만들어 보세요" else "「${c.name}」에 루틴이 없어요", 17f, bold = true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(4))
        })
        addView(hint("예: 차에 타면 유튜브, 회사 와이파이에 연결되면 진동, 밤 11시에 볼륨 줄이기").apply { gravity = Gravity.CENTER })
        addView(button("💡 추천 루틴에서 고르기", filled = true) {
            startActivity(Intent(this@MainActivity, GalleryActivity::class.java))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
    }

    private fun routineCard(r: Routine, c: Category) {
        val card = card {
            setPadding(dp(14), dp(14), dp(10), dp(14))
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(badge(r.trigger.emoji, c.color))
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label(r.name.ifBlank { r.trigger.label }, 16f, bold = true))
                    addView(hint(r.triggerSummary()).apply { setPadding(0, dp(2), 0, dp(6)) })
                    addView(LinearLayout(context).apply {
                        r.actions.take(3).forEach { a -> addView(miniChip(a.shortSummary(), c.color)) }
                        if (r.actions.size > 3) addView(miniChip("+${r.actions.size - 3}", c.color))
                        if (r.actions.isEmpty()) addView(miniChip("동작 없음", c.color))
                        if (r.restsToday) addView(miniChip("💤 오늘 쉼", c.color), 0)
                    })
                }, weight1())
                addView(Switch(context).apply {
                    isChecked = r.enabled
                    setOnCheckedChangeListener { _, on ->
                        r.enabled = on
                        thread { Store.save(applicationContext, r); main.post { render() } }
                    }
                })
            })
        }
        if (!r.enabled) card.alpha = 0.5f
        card.setOnClickListener { open(r.id) }
        card.setOnLongClickListener { routineMenu(r); true }
    }

    /** Long press: rest today, run now, duplicate. */
    private fun routineMenu(r: Routine) {
        val items = listOf(
            (if (r.restsToday) "💤 오늘 쉬기 취소" else "💤 오늘만 쉬기") to {
                thread {
                    Store.update(applicationContext, r.id) { it.skipDate = if (r.restsToday) "" else java.time.LocalDate.now().toString() }
                    main.post { render() }
                }
            },
            "▶ 지금 실행" to {
                toast("실행 중…")
                thread { val msg = Engine.run(applicationContext, r, fromForeground = true, record = true); main.post { toast(msg); render() } }
            },
            "⧉ 복제" to {
                val copy = r.copy().apply { id = 0; name = name.ifBlank { trigger.label } + " (2)"; skipDate = ""; lastRunDate = "" }
                thread { Store.save(applicationContext, copy); main.post { render() } }
            },
        )
        Dlg(this).setTitle(r.name.ifBlank { r.trigger.label })
            .setItems(items.map { it.first }.toTypedArray()) { _, i -> items[i].second() }
            .show()
    }

    /** Where the car was left, for two days after a "주차 위치 저장" action. */
    private fun parkingCard() {
        val p = Parking.get(this) ?: return
        val ago = (System.currentTimeMillis() - p.time) / 60_000
        if (ago > 48 * 60) return
        card {
            addView(row(
                badge("🅿️", Charts.GOOD, 40),
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label("주차 위치", 15f, bold = true))
                    addView(hint((if (ago < 1) "방금 저장" else if (ago < 60) "${ago}분 전에 저장" else "${ago / 60}시간 전에 저장") +
                        if (p.address.isNotBlank()) " · ${p.address}" else ""))
                    layoutParams = weight1()
                },
                TextView(context).apply {
                    text = "지도 ›"; textSize = 14f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setPadding(dp(10), dp(8), dp(4), dp(8))
                    setOnClickListener {
                        try { startActivity(Parking.mapIntent(p)) } catch (e: Exception) { toast("지도 앱이 없어요") }
                    }
                },
                TextView(context).apply {
                    text = "✕"; textSize = 16f; setTextColor(subText)
                    setPadding(dp(12), dp(8), dp(4), dp(8))
                    setOnClickListener { Parking.clear(this@MainActivity); render() }
                },
            ))
        }
    }

    private fun miniChip(text: String, color: Int) = TextView(this).apply {
        this.text = text
        textSize = 12f
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        maxWidth = dp(130)
        setPadding(dp(8), dp(3), dp(8), dp(3))
        background = rounded(tint(color, if (night) 0x40 else 0x1A), 8)
        layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(6) }
    }

    private fun open(id: Int) = startActivity(
        Intent(this, EditActivity::class.java)
            .putExtra("id", id)
            .putExtra("categoryId", filter ?: Category.NONE)
    )

    // ---------------------------------------------------------- permissions

    private fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun permissionsCard(routines: List<Routine>) {
        val items = Perms.list(this, routines).filter { !it.granted }
        if (items.isEmpty()) return

        card {
            background = rounded(tint(Color.parseColor("#F59E0B"), if (night) 0x33 else 0x1F), 18)
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label("⚠ 권한 ${items.size}개가 필요해요", 15f, bold = true))
                    addView(hint(if (showPermissions) "하나씩 눌러 허용해 주세요" else "허용해야 루틴이 제대로 동작해요"))
                }, weight1())
                addView(button(if (showPermissions) "접기" else "설정하기") { showPermissions = !showPermissions; render() })
            })
            if (showPermissions) items.forEach { p ->
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(12), 0, 0)
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(p.name, 14f, bold = true))
                        addView(hint(p.why))
                    }, weight1())
                    addView(button("허용") { p.request() })
                })
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        thread { Store.applyChanges(applicationContext) }
        render()
    }

    // --------------------------------------------------------------- update

    private fun checkUpdate() {
        if (!Updater.configured || System.currentTimeMillis() - lastCheck < 10 * 60_000) return
        lastCheck = System.currentTimeMillis()
        thread {
            val r = try { Updater.check() } catch (e: Exception) { null }
            main.post { release = r; render() }
        }
    }

    private fun updateCard() {
        val r = release ?: return
        card {
            addView(title("🎉 새 버전이 있어요 (1.${r.versionCode})"))
            if (r.notes.isNotBlank()) addView(hint(r.notes.take(400)))
            addView(button("새 버전 내려받기", filled = true) { startUpdate(r) }, block(top = 6))
        }
    }

    /** Opens the APK download in the browser; Android's installer does the rest. */
    private fun startUpdate(r: Updater.Release) {
        toast("다운로드가 끝나면 알림을 눌러 설치해 주세요")
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.apkUrl)))
    }

}
