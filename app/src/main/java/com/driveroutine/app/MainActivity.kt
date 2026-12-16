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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import kotlin.concurrent.thread

@SuppressLint("SetTextI18n", "UseSwitchCompatOrMaterialCode")
class MainActivity : BaseActivity() {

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
    }

    /** Category shown, or null for all of them. */
    private var filter: Int? = null
    private var showAllLogs = false
    private var showPermissions = false

    private fun render() {
        root.removeAllViews()
        val routines = Store.routines(this)
        val categories = Store.categories(this)
        if (filter != null && filter != Category.NONE && categories.none { it.id == filter }) filter = null

        header(routines)
        permissionsCard(routines)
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

        root.addView(button("+  새 루틴 만들기", filled = true) { open(-1) }, block(top = 8, bottom = 20))
        logCard()
        root.addView(hint("버전 ${BuildConfig.VERSION_NAME}").apply { gravity = Gravity.CENTER })
    }

    /** Routines whose category was deleted count as "미분류". */
    private fun categoryKey(r: Routine, categories: List<Category>) =
        if (categories.any { it.id == r.categoryId }) r.categoryId else Category.NONE

    private fun header(routines: List<Routine>) {
        root.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, 0, dp(18))
            addView(ImageView(context).apply {
                setImageResource(R.mipmap.ic_launcher)
            }, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginEnd = dp(12) })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(label("나만의 루틴", 26f, bold = true))
                val on = routines.count { it.enabled }
                addView(hint(if (routines.isEmpty()) "조건이 맞으면 휴대폰이 알아서 움직여요" else "켜진 루틴 ${on}개 · 전체 ${routines.size}개"))
            })
        })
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
        val active = routines.filter { it.enabled }
        val actions = active.flatMap { it.actions }
        val items = mutableListOf<Triple<String, String, () -> Unit>>()

        if (Build.VERSION.SDK_INT >= 31 && active.any { it.trigger.isBluetooth } &&
            !granted(Manifest.permission.BLUETOOTH_CONNECT)
        ) items += Triple("근처 기기(블루투스)", "블루투스 연결을 알아채려면 필요해요") {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
        }
        if (actions.any { it.type.opensScreen } && !Settings.canDrawOverlays(this)) {
            items += Triple("다른 앱 위에 표시", "화면을 안 만져도 앱·영상을 바로 열려면 필요해요") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        if (active.any { it.trigger.isWifi }) {
            if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
                items += Triple("위치", "와이파이 이름을 알려면 Android가 위치 권한을 요구해요") {
                    requestPermissions(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 2
                    )
                }
            } else if (Build.VERSION.SDK_INT >= 29 && !granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                items += Triple("위치: 항상 허용", "앱을 닫아도 와이파이를 알아채려면 '항상 허용'을 골라 주세요") {
                    requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 3)
                }
            }
        }
        if (actions.any { it.type == ActionType.SOUND_MODE } &&
            !getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        ) items += Triple("방해 금지 권한", "무음·진동 모드로 바꾸려면 필요해요") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        if (Build.VERSION.SDK_INT >= 31 && active.any { it.trigger == TriggerType.TIME } && !Scheduler.canExact(this)) {
            items += Triple("알람 및 리마인더", "정확한 시각에 실행하려면 필요해요") {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
            items += Triple("알림", "루틴 결과와 알림 동작에 필요해요") {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4)
            }
        }
        if (!getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
            items += Triple("배터리 최적화 제외", "절전 때문에 루틴이 멈추지 않게 해줘요") {
                @SuppressLint("BatteryLife")
                val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
                startActivity(i)
            }
        }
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
            if (showPermissions) items.forEach { (name, why, action) ->
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(12), 0, 0)
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(name, 14f, bold = true))
                        addView(hint(why))
                    }, weight1())
                    addView(button("허용") { action() })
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
            addView(button("업데이트", filled = true) { startUpdate(r) }, block(top = 6))
        }
    }

    private fun startUpdate(r: Updater.Release) {
        if (!packageManager.canRequestPackageInstalls()) {
            toast("'이 출처 허용'을 켜고 돌아와 주세요")
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        toast("새 버전을 내려받는 중…")
        thread {
            try { Updater.install(applicationContext, r) } catch (e: Exception) {
                main.post { toast("업데이트 실패: ${e.message}") }
            }
        }
    }

    // ------------------------------------------------------------------ log

    private fun logCard() = card {
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(title("실행 기록"), weight1())
            addView(button("지우기") { Store.clearLogs(this@MainActivity); render() })
        })
        val logs = Store.logs(this@MainActivity)
        val shown = if (showAllLogs) logs else logs.take(5)
        addView(hint(if (logs.isEmpty()) "아직 기록이 없어요." else shown.joinToString("\n")).apply {
            setLineSpacing(0f, 1.3f)
        })
        if (logs.size > 5) addView(TextView(context).apply {
            text = if (showAllLogs) "접기" else "전체 보기 (${logs.size})"
            setTextColor(accent)
            setPadding(0, dp(8), 0, 0)
            setOnClickListener { showAllLogs = !showAllLogs; render() }
        })
    }
}
