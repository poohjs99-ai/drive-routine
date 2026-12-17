package com.driveroutine.app

import android.os.Bundle

/** The plain-text run log, newest first. */
class LogActivity : BaseActivity() {
    override val nav = Nav.LOG

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        heading("실행 기록")
        topAction("지우기") { Store.clearLogs(this); render() }
        render()
    }

    private fun render() {
        root.removeAllViews()
        root.addView(hint("루틴이 실행되거나 건너뛴 이유가 최근 50개까지 남아요.").apply { setPadding(dp(4), 0, 0, dp(10)) })
        val logs = Store.logs(this)
        card {
            if (logs.isEmpty()) addView(hint("아직 기록이 없어요."))
            logs.forEach { line ->
                val stamp = line.substringBefore("] ").removePrefix("[")
                val rest = line.substringAfter("] ")
                addView(label(rest, 14f).apply { setPadding(0, dp(8), 0, 0) })
                addView(hint(stamp))
            }
        }
    }
}
