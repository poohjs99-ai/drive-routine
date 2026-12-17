package com.driveroutine.app

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import kotlin.concurrent.thread

/** Every permission the routines use, app updates, and data. */
class SettingsActivity : BaseActivity() {
    override val nav = Nav.SETTINGS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        heading("설정·권한")
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        thread { Store.applyChanges(applicationContext) }
        render()
    }

    private fun render() {
        root.removeAllViews()
        val perms = Perms.list(this, Store.routines(this))
        card {
            addView(title("권한"))
            addView(hint("지금 켜 둔 루틴에 필요한 것만 보여줘요."))
            perms.forEach { p ->
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(10), 0, 0)
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(p.name, 14f, bold = true))
                        addView(hint(p.why))
                    }, weight1())
                    if (p.granted) addView(label("✓ 허용됨", 13f).apply { setTextColor(Charts.GOOD) })
                    else addView(button("허용") { p.request() })
                })
            }
        }

        card {
            addView(title("업데이트"))
            addView(hint("지금 버전 ${BuildConfig.VERSION_NAME}"))
            addView(button("새 버전 확인") { checkUpdate() }, block(top = 8))
        }

        card {
            addView(title("데이터"))
            addView(hint("루틴과 기록은 이 휴대폰에만 저장되고 어디로도 보내지 않아요."))
            addView(button("실행 이력 지우기 (캘린더·통계)", danger = true) {
                AlertDialog.Builder(this@SettingsActivity)
                    .setMessage("캘린더와 통계에 쓰이는 실행 이력을 모두 지울까요?")
                    .setPositiveButton("지우기") { _, _ -> History.clear(this@SettingsActivity); toast("지웠어요") }
                    .setNegativeButton("취소", null).show()
            }, block(top = 8))
        }
    }

    private fun checkUpdate() {
        toast("확인 중…")
        thread {
            val r = try { Updater.check() } catch (e: Exception) { null }
            main.post {
                if (r == null) toast("최신 버전이에요")
                else AlertDialog.Builder(this)
                    .setTitle("새 버전 1.${r.versionCode}")
                    .setMessage(r.notes.take(500).ifBlank { "새 버전이 있어요." })
                    .setPositiveButton("내려받기") { _, _ -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.apkUrl))) }
                    .setNegativeButton("나중에", null).show()
            }
        }
    }
}
