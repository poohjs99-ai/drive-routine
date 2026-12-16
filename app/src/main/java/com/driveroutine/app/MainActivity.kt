package com.driveroutine.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Switch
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

    private fun render() {
        root.removeAllViews()
        heading("드라이브 루틴", "조건이 맞으면 휴대폰이 알아서 움직여요.")

        val routines = Store.routines(this)
        permissionsCard(routines)
        updateCard()

        if (routines.isEmpty()) {
            card {
                addView(title("아직 루틴이 없어요"))
                addView(hint("아래 버튼으로 첫 루틴을 만들어 보세요. 예: 차에 타면 유튜브, 회사 와이파이에 연결되면 진동 모드."))
            }
        }
        routines.forEach { routineCard(it) }

        root.addView(button("+  새 루틴 만들기", filled = true) { open(-1) }, block(top = 4, bottom = 16))

        logCard()
        root.addView(hint("버전 ${BuildConfig.VERSION_NAME}").apply { gravity = Gravity.CENTER })
    }

    private fun routineCard(r: Routine) {
        val c = card {
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(label(r.name.ifBlank { r.trigger.label }, 17f, bold = true))
                    addView(hint("⏱  " + r.triggerSummary()))
                    addView(hint("▶  " + if (r.actions.isEmpty()) "동작 없음" else r.actions.joinToString("\n     ") { it.summary() }))
                }, weight1())
                addView(Switch(context).apply {
                    isChecked = r.enabled
                    setOnCheckedChangeListener { _, on ->
                        r.enabled = on
                        thread { Store.save(applicationContext, r) }
                    }
                })
            })
        }
        if (!r.enabled) c.alpha = 0.55f
        c.setOnClickListener { open(r.id) }
    }

    private fun open(id: Int) = startActivity(Intent(this, EditActivity::class.java).putExtra("id", id))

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
            addView(title("⚠ 권한 설정이 필요해요"))
            items.forEach { (name, why, action) ->
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, dp(6))
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(name))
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
        addView(hint(if (logs.isEmpty()) "아직 기록이 없어요." else logs.joinToString("\n")).apply {
            setLineSpacing(0f, 1.3f)
        })
    }
}
