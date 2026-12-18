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
            addView(title("언어"))
            val current = L.choice(this@SettingsActivity)
            val chips = L.choices.map { (code, name) ->
                chip(name, code == current) {
                    if (code == current) return@chip
                    L.set(this@SettingsActivity, code)
                    Actions.ensureChannels(this@SettingsActivity)
                    recreate()
                }
            }
            // "Follow system" on its own line, the four languages below it.
            addView(row(chips[0]), block(top = 4))
            addView(row(*chips.drop(1).toTypedArray()), block(top = 8))
        }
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
            if (Updater.configured) addView(button("새 버전 확인") { checkUpdate() }, block(top = 8))
            else addView(hint("Play 스토어에서 자동으로 업데이트돼요."))
        }

        card {
            addView(title("백업"))
            addView(hint("루틴과 카테고리를 파일로 저장해 두면, 앱을 다시 깔거나 휴대폰을 바꿔도 그대로 되살릴 수 있어요."))
            addView(button("백업 파일로 저장") {
                val name = "나만의루틴-백업-" + java.time.LocalDate.now() + ".json"
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json").putExtra(Intent.EXTRA_TITLE, name), SAVE)
            }, block(top = 8))
            addView(button("백업 파일에서 되살리기") {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*"), LOAD)
            }, block(top = 6))
        }

        card {
            addView(title("데이터"))
            addView(hint("루틴과 기록은 이 휴대폰에만 저장되고 어디로도 보내지 않아요."))
            addView(button("실행 이력 지우기 (캘린더·통계)", danger = true) {
                Dlg(this@SettingsActivity)
                    .setMessage("캘린더와 통계에 쓰이는 실행 이력을 모두 지울까요?")
                    .setPositiveButton("지우기") { _, _ -> History.clear(this@SettingsActivity); toast("지웠어요") }
                    .setNegativeButton("취소", null).show()
            }, block(top = 8))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            SAVE -> thread {
                val ok = try {
                    contentResolver.openOutputStream(uri, "wt")!!.use { it.write(Store.exportJson(this).toByteArray()) }; true
                } catch (e: Exception) { false }
                main.post { toast(if (ok) "백업 파일을 저장했어요" else "저장하지 못했어요") }
            }
            LOAD -> {
                val text = try { contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() } } catch (e: Exception) { "" }
                Dlg(this)
                    .setMessage("지금 있는 루틴과 카테고리를 백업 파일 내용으로 바꿀까요?")
                    .setPositiveButton("되살리기") { _, _ ->
                        thread {
                            val msg = try { "루틴 ${Store.importJson(applicationContext, text)}개를 되살렸어요" }
                                catch (e: Exception) { e.message ?: "백업 파일을 읽지 못했어요" }
                            main.post { toast(msg); render() }
                        }
                    }
                    .setNegativeButton("취소", null).show()
            }
        }
    }

    private companion object { const val SAVE = 31; const val LOAD = 32 }

    private fun checkUpdate() {
        toast("확인 중…")
        thread {
            val r = try { Updater.check() } catch (e: Exception) { null }
            main.post {
                if (r == null) toast("최신 버전이에요")
                else Dlg(this)
                    .setTitle("새 버전 1.${r.versionCode}")
                    .setMessage(r.notes.take(500).ifBlank { "새 버전이 있어요." })
                    .setPositiveButton("내려받기") { _, _ -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.apkUrl))) }
                    .setNegativeButton("나중에", null).show()
            }
        }
    }
}
