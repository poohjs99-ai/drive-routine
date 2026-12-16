package com.driveroutine.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.concurrent.thread

@SuppressLint("SetTextI18n")
class EditActivity : BaseActivity() {

    private lateinit var r: Routine
    private val isNew get() = r.id <= 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra("id", -1)
        r = Store.routine(this, id)?.copy()
            ?: Routine(id = -1, categoryId = intent.getIntExtra("categoryId", Category.NONE))
        render()
    }

    private fun render() {
        root.removeAllViews()
        heading(if (isNew) "새 루틴" else "루틴 수정")

        card {
            addView(title("이름"))
            addView(edit(r.name, "예: 출근길 유튜브") { r.name = it })
        }
        categoryCard()
        triggerCard()
        conditionCard()
        actionsCard()

        root.addView(button("저장", filled = true) { save() }, block(top = 4, bottom = 8))
        root.addView(button("▶  지금 테스트 실행") { test() }, block(bottom = 8))
        root.addView(hint("테스트는 트리거·조건과 상관없이 동작만 바로 실행해요."))
        if (!isNew) root.addView(button("이 루틴 삭제", danger = true) { delete() }, block(top = 16))
    }

    // -------------------------------------------------------------- category

    private fun categoryCard() = card {
        addView(title("카테고리"))
        val categories = Store.categories(this@EditActivity)
        val row = LinearLayout(context)
        (categories + Category.uncategorized).forEach { c ->
            row.addView(chip("${c.emoji} ${c.name}", r.categoryId == c.id ||
                (c.id == Category.NONE && categories.none { it.id == r.categoryId }), c.color) {
                r.categoryId = c.id; render()
            })
        }
        addView(android.widget.HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })
    }

    // --------------------------------------------------------------- trigger

    private fun triggerCard() = card {
        addView(title("1. 언제 (트리거)"))
        addView(button("${r.trigger.emoji}  ${r.trigger.label}  ▾") {
            val types = TriggerType.values()
            AlertDialog.Builder(this@EditActivity)
                .setTitle("트리거 선택")
                .setSingleChoiceItems(types.map { "${it.emoji}  ${it.label}" }.toTypedArray(), types.indexOf(r.trigger)) { d, i ->
                    r.trigger = types[i]; d.dismiss(); render()
                }
                .show()
        }, block())

        when {
            r.trigger.isBluetooth -> {
                if (r.devices.isEmpty()) addView(hint("기기를 골라야 동작해요. 차, 이어폰 등 선택한 기기에만 반응해요."))
                r.devices.forEach { d -> addView(itemRow("🔵  ${d.name}") { r.devices.remove(d); render() }) }
                addView(button("페어링된 기기에서 선택") { pickDevices() }, block(top = 4))
            }
            r.trigger.isWifi -> {
                if (r.ssids.isEmpty()) addView(hint("와이파이 이름을 추가해 주세요."))
                r.ssids.toList().forEach { s -> addView(itemRow("📶  $s") { r.ssids.remove(s); render() }) }
                var typed = ""
                addView(row(
                    edit("", "와이파이 이름") { typed = it }.apply { layoutParams = weight1() },
                    button("추가") {
                        val s = typed.trim()
                        if (s.isNotEmpty() && s !in r.ssids) r.ssids += s
                        render()
                    }
                ))
                addView(button("지금 연결된 와이파이 추가") { addCurrentWifi() }, block(top = 4))
            }
            r.trigger == TriggerType.TIME -> {
                addView(row(
                    label("매일  "),
                    button(Routine.fmt(r.atMinute)) { pickTime(r.atMinute) { r.atMinute = it } },
                    label("  에 실행")
                ))
            }
            else -> addView(hint("충전기를 ${if (r.trigger == TriggerType.POWER_CONNECT) "꽂을" else "뺄"} 때 실행해요."))
        }
    }

    @SuppressLint("MissingPermission")
    private fun pickDevices() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
            return
        }
        val adapter = getSystemService(BluetoothManager::class.java)?.adapter ?: return toast("블루투스를 쓸 수 없어요")
        val bonded = adapter.bondedDevices.orEmpty().map { Device(it.address, it.name ?: it.address) }.sortedBy { it.name }
        if (bonded.isEmpty()) return toast("페어링된 기기가 없어요. 먼저 기기와 연결해 주세요.")
        val chosen = r.devices.map { it.address }.toSet()
        val checked = BooleanArray(bonded.size) { bonded[it].address in chosen }
        AlertDialog.Builder(this)
            .setTitle("블루투스 기기 선택")
            .setMultiChoiceItems(bonded.map { it.name }.toTypedArray(), checked) { _, i, on -> checked[i] = on }
            .setPositiveButton("확인") { _, _ ->
                r.devices = bonded.filterIndexed { i, _ -> checked[i] }.toMutableList(); render()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun addCurrentWifi() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 11)
            return
        }
        val ssid = Wifi.current(this) ?: return toast("와이파이 이름을 못 읽었어요. 위치(GPS)가 켜져 있는지 확인해 주세요.")
        if (ssid !in r.ssids) r.ssids += ssid
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED) return
        when (requestCode) { 10 -> pickDevices(); 11 -> addCurrentWifi() }
    }

    // ------------------------------------------------------------ conditions

    private fun conditionCard() = card {
        addView(title("2. 조건"))
        if (r.trigger != TriggerType.TIME) {
            addView(switchRow("시간대 정하기", r.timeLimit) { r.timeLimit = it; render() })
            if (r.timeLimit) addView(row(
                button(Routine.fmt(r.startMinute)) { pickTime(r.startMinute) { r.startMinute = it } },
                label("  부터  "),
                button(Routine.fmt(r.endMinute)) { pickTime(r.endMinute) { r.endMinute = it } },
                label("  까지")
            ))
        }
        addView(label("요일").apply { setPadding(0, dp(10), 0, dp(2)) })
        addView(LinearLayout(context).apply {
            (1..7).forEach { d ->
                addView(CheckBox(context).apply {
                    text = Routine.dayName(d)
                    isChecked = d in r.days
                    setOnCheckedChangeListener { _, on -> if (on) r.days += d else r.days -= d }
                }, weight1())
            }
        })
        addView(switchRow("하루에 한 번만 실행", r.oncePerDay) { r.oncePerDay = it })
    }

    private fun pickTime(current: Int, save: (Int) -> Unit) {
        TimePickerDialog(this, { _, h, m -> save(h * 60 + m); render() }, current / 60, current % 60, false).show()
    }

    // --------------------------------------------------------------- actions

    private fun actionsCard() = card {
        addView(title("3. 무엇을 (동작)"))
        if (r.actions.isEmpty()) addView(hint("동작을 하나 이상 추가해 주세요. 위에서부터 순서대로 실행돼요."))
        r.actions.forEachIndexed { i, a -> actionBox(this, i, a) }
        addView(button("+ 동작 추가") {
            val types = ActionType.values()
            AlertDialog.Builder(this@EditActivity)
                .setTitle("동작 선택")
                .setItems(types.map { "${it.emoji}  ${it.label}" }.toTypedArray()) { _, i ->
                    val a = Action(types[i])
                    r.actions += a
                    render()
                    if (a.type == ActionType.LAUNCH_APP) pickApp(a)
                }
                .show()
        }, block(top = 4))
    }

    private fun actionBox(parent: LinearLayout, index: Int, a: Action) = box(parent) {
        addView(row(
            label("${index + 1}.  ${a.type.emoji} ${a.type.label}", bold = true).apply { layoutParams = weight1() },
            TextView(context).apply {
                text = "✕"; textSize = 18f; setTextColor(subText)
                setPadding(dp(14), dp(4), dp(4), dp(4))
                setOnClickListener { r.actions.removeAt(index); render() }
            }
        ))
        when (a.type) {
            ActionType.YOUTUBE_TODAY -> {
                if (a.channels.isEmpty()) addView(hint("채널을 추가해 주세요."))
                a.channels.toList().forEach { ch -> addView(itemRow("📺  ${ch.name}") { a.channels.remove(ch); render() }) }
                var typed = ""
                val input = edit("", "@채널핸들 또는 채널 주소") { typed = it }.apply {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                    layoutParams = weight1()
                }
                addView(row(input, button("추가") { addChannel(a, typed) }))
                addView(hint("유튜브 앱에서 채널 → 공유 → 링크 복사 후 붙여넣으면 돼요. 내 유튜브 앱(프리미엄 계정)으로 열려요."))
                addView(switchRow("쇼츠(Shorts) 제외", a.excludeShorts) { a.excludeShorts = it })
                addView(switchRow("오늘 영상이 없으면 가장 최근 영상", a.fallbackLatest) { a.fallbackLatest = it })
            }
            ActionType.LAUNCH_APP ->
                addView(button(if (a.appLabel.isBlank()) "앱 선택" else "${a.appLabel}  ▾") { pickApp(a) }, block())
            ActionType.OPEN_URL -> {
                addView(edit(a.url, "https://...") { a.url = it }.apply {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                })
                addView(hint("유튜브 재생목록, 지도 길찾기 링크 등. 맞는 앱이 있으면 그 앱으로 열려요."))
            }
            ActionType.SOUND_MODE -> {
                val modes = listOf(2 to "소리", 1 to "진동", 0 to "무음")
                addView(LinearLayout(context).apply {
                    modes.forEach { (mode, name) ->
                        addView(button(name, filled = a.ringerMode == mode) { a.ringerMode = mode; render() }, weight1())
                    }
                })
            }
            ActionType.MEDIA_VOLUME -> {
                val value = label("${a.volume}%")
                addView(value)
                addView(SeekBar(context).apply {
                    max = 100; progress = a.volume
                    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                            a.volume = p; value.text = "$p%"
                        }
                        override fun onStartTrackingTouch(s: SeekBar?) {}
                        override fun onStopTrackingTouch(s: SeekBar?) {}
                    })
                })
            }
            ActionType.NOTIFY -> addView(edit(a.text, "예: 우산 챙기세요") { a.text = it })
        }
    }

    private fun addChannel(a: Action, text: String) {
        if (text.isBlank()) return
        toast("채널을 찾는 중…")
        thread {
            try {
                val ch = YouTube.resolveChannel(text)
                main.post {
                    if (a.channels.none { it.id == ch.id }) a.channels += ch
                    toast("${ch.name} 추가됨"); render()
                }
            } catch (e: Exception) {
                main.post { toast("추가 실패: ${e.message}") }
            }
        }
    }

    private fun pickApp(a: Action) {
        toast("앱 목록을 불러오는 중…")
        thread {
            val pm = packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != packageName }
                .distinctBy { it.first }
                .sortedBy { it.second }
            main.post {
                AlertDialog.Builder(this)
                    .setTitle("실행할 앱")
                    .setItems(apps.map { it.second }.toTypedArray()) { _, i ->
                        a.pkg = apps[i].first; a.appLabel = apps[i].second; render()
                    }
                    .show()
            }
        }
    }

    // ------------------------------------------------------------- commands

    private fun problem(): String? = when {
        r.trigger.isBluetooth && r.devices.isEmpty() -> "블루투스 기기를 골라 주세요"
        r.trigger.isWifi && r.ssids.isEmpty() -> "와이파이 이름을 추가해 주세요"
        r.days.isEmpty() -> "요일을 하나 이상 골라 주세요"
        r.actions.isEmpty() -> "동작을 하나 이상 추가해 주세요"
        r.actions.any { it.type == ActionType.YOUTUBE_TODAY && it.channels.isEmpty() } -> "유튜브 채널을 추가해 주세요"
        r.actions.any { it.type == ActionType.LAUNCH_APP && it.pkg.isBlank() } -> "실행할 앱을 골라 주세요"
        else -> null
    }

    private fun save() {
        problem()?.let { return toast(it) }
        if (r.name.isBlank()) r.name = r.trigger.label
        val routine = r
        thread {
            Store.save(applicationContext, routine)
            main.post { toast("저장했어요"); finish() }
        }
    }

    private fun test() {
        if (r.actions.isEmpty()) return toast("동작을 먼저 추가해 주세요")
        toast("실행 중…")
        val routine = r.copy()
        thread {
            val result = Engine.run(this, routine, fromForeground = true)
            main.post { toast(result) }
        }
    }

    private fun delete() {
        AlertDialog.Builder(this)
            .setMessage("「${r.name}」 루틴을 삭제할까요?")
            .setPositiveButton("삭제") { _, _ ->
                val id = r.id
                thread { Store.delete(applicationContext, id); main.post { finish() } }
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
