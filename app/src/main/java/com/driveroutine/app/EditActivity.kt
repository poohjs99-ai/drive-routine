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
        endCard()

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
        addView(button("${r.trigger.emoji}  ${r.trigger.label}  ▾") { pickTrigger() }, block())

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
            r.trigger.isPlace -> {
                addView(edit(r.placeName, "장소 이름 (예: 회사)") { r.placeName = it })
                addView(hint(if (r.hasLocation) "📍 %.5f, %.5f".format(r.lat, r.lng) else "아직 위치를 정하지 않았어요."))
                addView(button("지금 있는 곳으로 정하기") { useCurrentLocation() }, block(top = 4))
                var typed = ""
                addView(row(
                    edit("", "좌표 또는 구글 지도 링크 붙여넣기") { typed = it }.apply { layoutParams = weight1() },
                    button("적용") { applyCoordinates(typed) }
                ))
                addView(label("반경", 14f).apply { setPadding(0, dp(10), 0, dp(6)) })
                addView(chipRow(listOf(100, 200, 500, 1000), r.radius, { if (it < 1000) "${it}m" else "1km" }) { r.radius = it })
            }
            r.trigger.isActivity -> {
                addView(label("어떤 활동", 14f).apply { setPadding(0, dp(6), 0, dp(6)) })
                addView(chipRow(ACTIVITIES.keys.toList(), r.activity, { ACTIVITIES[it]!! }) { r.activity = it })
                addView(hint("휴대폰 움직임으로 추정해서, 실제보다 1~2분 늦게 알아챌 수 있어요."))
            }
            r.trigger == TriggerType.TIME -> addView(row(
                label("매일  "),
                button(Routine.fmt(r.atMinute)) { pickTime(r.atMinute) { r.atMinute = it } },
                label("  에 실행")
            ))
            r.trigger == TriggerType.INTERVAL -> {
                addView(chipRow(listOf(15, 30, 60, 120, 180, 360), r.intervalMin, { Routine.intervalLabel(it) }) { r.intervalMin = it })
                addView(hint("시계에 맞춰 실행해요 (30분마다 = 매시 00분, 30분). 아래 '시간대'로 범위를 정할 수 있어요."))
            }
            r.trigger.isSun -> {
                addView(chipRow(listOf(-60, -30, 0, 30, 60), r.sunOffset,
                    { when { it < 0 -> "${-it}분 전"; it > 0 -> "${it}분 후"; else -> "정각" } }) { r.sunOffset = it })
                addView(hint(if (r.hasLocation) "내 위치 기준 (%.2f, %.2f)".format(r.lat, r.lng) else "서울 기준이에요. 다른 지역이면 위치를 정해 주세요."))
                addView(button("지금 있는 곳 기준으로") { useCurrentLocation() }, block(top = 4))
            }
            r.trigger.isCalendar -> {
                addView(edit(r.keyword, "일정 제목에 들어간 단어 (비우면 모든 일정)") { r.keyword = it })
                addView(hint("하루 종일 일정은 제외해요. 휴대폰 캘린더(삼성·구글)의 일정을 읽어요."))
            }
            r.trigger.isBattery -> {
                val value = label("${r.battery}%", 16f, bold = true)
                addView(value)
                addView(android.widget.SeekBar(context).apply {
                    max = 95; progress = r.battery - 5
                    setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s: android.widget.SeekBar?, p: Int, u: Boolean) {
                            r.battery = p + 5; value.text = "${r.battery}%"
                        }
                        override fun onStartTrackingTouch(s: android.widget.SeekBar?) {}
                        override fun onStopTrackingTouch(s: android.widget.SeekBar?) {}
                    })
                })
            }
            r.trigger == TriggerType.APP_OPENED ->
                addView(button(if (r.appLabel.isBlank()) "앱 선택" else "${r.appLabel}  ▾") {
                    pickApp(allowAny = false) { pkg, label -> r.appPkg = pkg; r.appLabel = label; render() }
                }, block())
            r.trigger == TriggerType.NOTIFICATION -> {
                addView(button(if (r.appPkg.isBlank()) "모든 앱  ▾" else "${r.appLabel}  ▾") {
                    pickApp(allowAny = true) { pkg, label -> r.appPkg = pkg; r.appLabel = label; render() }
                }, block())
                addView(edit(r.keyword, "알림에 들어간 단어 (비우면 모든 알림)") { r.keyword = it })
            }
            r.trigger == TriggerType.SHORTCUT -> {
                addView(hint("홈 화면에 이 루틴 버튼을 만들어요. 누르면 조건 없이 바로 실행돼요."))
                addView(button("홈 화면에 버튼 추가") { addShortcut() }, block(top = 4))
            }
            r.trigger == TriggerType.NFC -> {
                addView(hint(if (r.tagId.isBlank()) "아직 등록한 태그가 없어요. 쓰기 가능한 NFC 스티커(NTAG213 등)를 준비해 주세요."
                    else "🏷️ 태그 등록됨. 휴대폰 잠금을 풀고 태그에 대면 실행돼요."))
                addView(button(if (waitingForTag) "태그를 휴대폰 뒷면에 대 주세요…" else "NFC 태그 등록") { startTagWrite() }, block(top = 4))
            }
            r.trigger == TriggerType.SHAKE -> addView(hint("휴대폰을 세게 세 번 흔들면 실행돼요. 화면이 꺼져 있으면 동작하지 않을 수 있어요."))
            r.trigger == TriggerType.FACE_DOWN || r.trigger == TriggerType.FACE_UP ->
                addView(hint("책상 위에 화면이 바닥을 향하게 1~2초 두면 '뒤집힘'으로 봐요."))
            else -> addView(hint(r.trigger.label + " 때 실행해요."))
        }
    }

    /** Trigger list grouped under headings, in one scrolling dialog. */
    private fun pickTrigger() {
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(4), dp(8), dp(8)) }
        val dialog = AlertDialog.Builder(this).setTitle("트리거 선택")
            .setView(android.widget.ScrollView(this).apply { addView(list) })
            .setNegativeButton("닫기", null).create()
        TriggerGroup.values().forEach { g ->
            list.addView(label(g.label, 13f, bold = true).apply {
                setTextColor(subText); setPadding(dp(12), dp(14), 0, dp(4))
            })
            TriggerType.values().filter { it.group == g }.forEach { t ->
                list.addView(TextView(this).apply {
                    text = "${t.emoji}   ${t.label}"
                    textSize = 16f
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    if (t == r.trigger) {
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                        background = rounded(tint(accent, 0x14), 12)
                    }
                    setOnClickListener { r.trigger = t; dialog.dismiss(); render() }
                })
            }
        }
        dialog.show()
    }

    private fun <T> chipRow(options: List<T>, current: T, labelOf: (T) -> String, onPick: (T) -> Unit) =
        android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                options.forEach { o -> addView(chip(labelOf(o), o == current) { onPick(o); render() }) }
            })
        }

    private fun useCurrentLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 12)
            return
        }
        toast("위치를 찾는 중…")
        Places.current(this) { loc ->
            if (loc == null) toast("위치를 못 찾았어요. GPS가 켜져 있는지 확인해 주세요.")
            else { r.lat = loc.latitude; r.lng = loc.longitude; render() }
        }
    }

    /** Accepts "37.5,127.0" or a Google Maps link with @lat,lng or q=lat,lng. */
    private fun applyCoordinates(text: String) {
        val m = Regex("(-?\\d{1,2}\\.\\d+)\\s*,\\s*(-?\\d{1,3}\\.\\d+)").find(text)
            ?: return toast("좌표를 찾지 못했어요. 예: 37.5665, 126.9780")
        r.lat = m.groupValues[1].toDouble(); r.lng = m.groupValues[2].toDouble()
        render()
    }

    private fun addShortcut() {
        if (isNew) return toast("먼저 저장한 뒤에 버튼을 만들 수 있어요")
        val sm = getSystemService(android.content.pm.ShortcutManager::class.java)
        if (!sm.isRequestPinShortcutSupported) return toast("이 홈 화면은 버튼 추가를 지원하지 않아요")
        val intent = Intent(this, RunActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra("id", r.id)
        val info = android.content.pm.ShortcutInfo.Builder(this, "routine-${r.id}")
            .setShortLabel(r.name.ifBlank { "루틴" }.take(12))
            .setIcon(android.graphics.drawable.Icon.createWithResource(this, R.mipmap.ic_launcher))
            .setIntent(intent)
            .build()
        sm.requestPinShortcut(info, null)
    }

    // ------------------------------------------------------------------- NFC

    private var waitingForTag = false

    private fun startTagWrite() {
        val adapter = android.nfc.NfcAdapter.getDefaultAdapter(this) ?: return toast("이 휴대폰은 NFC가 없어요")
        if (!adapter.isEnabled) {
            toast("NFC를 켜 주세요")
            startActivity(Intent(android.provider.Settings.ACTION_NFC_SETTINGS))
            return
        }
        waitingForTag = true
        enableTagDispatch()
        render()
    }

    private fun enableTagDispatch() {
        val adapter = android.nfc.NfcAdapter.getDefaultAdapter(this) ?: return
        val flags = if (Build.VERSION.SDK_INT >= 31) android.app.PendingIntent.FLAG_MUTABLE else 0
        val pi = android.app.PendingIntent.getActivity(this, 0,
            Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), flags)
        adapter.enableForegroundDispatch(this, pi, null, null)
    }

    override fun onResume() {
        super.onResume()
        if (waitingForTag) enableTagDispatch()
    }

    override fun onPause() {
        super.onPause()
        android.nfc.NfcAdapter.getDefaultAdapter(this)?.disableForegroundDispatch(this)
    }

    /** Writes myroutine://tag/<id> plus this app's record, so the tag opens the app by itself. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!waitingForTag) return
        @Suppress("DEPRECATION")
        val tag = intent.getParcelableExtra<android.nfc.Tag>(android.nfc.NfcAdapter.EXTRA_TAG) ?: return
        val id = r.tagId.ifBlank { java.util.UUID.randomUUID().toString().take(8) }
        val msg = android.nfc.NdefMessage(arrayOf(
            android.nfc.NdefRecord.createUri("${NfcActivity.SCHEME}://tag/$id"),
            android.nfc.NdefRecord.createApplicationRecord(packageName),
        ))
        thread {
            val ok = try {
                val ndef = android.nfc.tech.Ndef.get(tag)
                if (ndef != null) {
                    ndef.connect(); ndef.writeNdefMessage(msg); ndef.close(); true
                } else {
                    val f = android.nfc.tech.NdefFormatable.get(tag) ?: throw RuntimeException()
                    f.connect(); f.format(msg); f.close(); true
                }
            } catch (e: Exception) { false }
            main.post {
                waitingForTag = false
                if (ok) { r.tagId = id; toast("태그를 등록했어요. 저장을 눌러 주세요") }
                else toast("태그에 쓰지 못했어요. 쓰기 가능한 NFC 스티커인지 확인해 주세요")
                render()
            }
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
        when (requestCode) { 10 -> pickDevices(); 11 -> addCurrentWifi(); 12 -> useCurrentLocation() }
    }

    // ------------------------------------------------------------ conditions

    private fun conditionCard() {
        if (!r.trigger.hasConditions) return
        card {
            addView(title("2. 조건"))
            if (r.trigger.hasTimeWindow) {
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
    }

    /** "끝나면 되돌리기": put sound mode and volume back when the opposite event comes. */
    private fun endCard() {
        val end = r.trigger.endLabel ?: return
        card {
            addView(title("4. 끝났을 때"))
            if (!r.restorable) {
                addView(hint("소리 모드·미디어 볼륨·음악 재생 동작이 있으면, $end 원래대로 되돌릴 수 있어요."))
                return@card
            }
            addView(chipRow(listOf(false, true), r.restoreOnEnd, { if (it) "원래대로 되돌리기" else "그대로 두기" }) {
                r.restoreOnEnd = it
            })
            addView(hint(if (r.restoreOnEnd)
                "$end 음악은 멈추고, 소리 모드와 미디어 볼륨은 루틴 실행 전으로 되돌려요. 앱 실행·링크 같은 동작은 되돌리지 않아요."
            else "$end 바뀐 소리 설정을 그대로 둬요."))
        }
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
                    if (a.type == ActionType.MUSIC) {
                        a.musicMode = Music.Mode.PLAYLIST.name; a.url = "LM"; a.text = Music.PRESETS[0].second
                        render()
                    }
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
            ActionType.MUSIC -> musicBox(this, a)
            ActionType.MUSIC_PAUSE -> addView(hint("지금 재생 중인 음악을 멈춰요."))
        }
    }

    private fun musicBox(box: LinearLayout, a: Action) = with(box) {
        addView(button("${a.musicApp}  ▾") {
            AlertDialog.Builder(this@EditActivity).setTitle("음악 앱")
                .setItems(arrayOf(Music.YT_MUSIC_LABEL, "다른 앱 고르기…")) { _, i ->
                    if (i == 0) { a.pkg = ""; a.appLabel = ""; render() }
                    else pickApp(allowAny = false) { pkg, label -> a.pkg = pkg; a.appLabel = label; render() }
                }.show()
        }, block(top = 6))
        addView(chipRow(Music.Mode.values().toList(), a.music, { it.label }) { m ->
            if (m != a.music) { a.musicMode = m.name; a.url = ""; a.text = "" }
        })
        when (a.music) {
            Music.Mode.RESUME -> addView(hint("${a.musicApp}에서 마지막으로 듣던 곡을 이어서 틀어요."))
            Music.Mode.PLAYLIST -> {
                if (a.musicPkg == Music.YT_MUSIC) addView(chipRow<Pair<String, String>?>(Music.PRESETS, Music.PRESETS.firstOrNull { it.first == a.url },
                    { it?.second ?: "" }) { p -> if (p != null) { a.url = p.first; a.text = p.second } })
                addView(edit(if (Music.PRESETS.any { it.first == a.url }) "" else a.url, "또는 플레이리스트 공유 링크 붙여넣기") {
                    a.url = it.trim(); a.text = if (it.isBlank()) "" else "내 플레이리스트"
                }.apply { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI })
                addView(hint("${a.musicApp}에서 플레이리스트 → 공유 → 링크 복사 후 붙여넣으면 돼요."))
            }
            Music.Mode.SEARCH -> {
                addView(edit(a.text, "예: 출근길 신나는 노래, 아이유") { a.text = it })
                addView(hint("검색 결과 중 가장 잘 맞는 곡이나 재생목록을 바로 틀어요."))
            }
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

    private fun pickApp(a: Action) = pickApp(allowAny = false) { pkg, label -> a.pkg = pkg; a.appLabel = label; render() }

    private fun pickApp(allowAny: Boolean, onPick: (String, String) -> Unit) {
        toast("앱 목록을 불러오는 중…")
        thread {
            val pm = packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != packageName }
                .distinctBy { it.first }
                .sortedBy { it.second }
            val choices = (if (allowAny) listOf("" to "모든 앱") else emptyList()) + apps
            main.post {
                AlertDialog.Builder(this)
                    .setTitle("앱 선택")
                    .setItems(choices.map { it.second }.toTypedArray()) { _, i -> onPick(choices[i].first, choices[i].second) }
                    .show()
            }
        }
    }

    // ------------------------------------------------------------- commands

    private fun problem(): String? = when {
        r.trigger.isBluetooth && r.devices.isEmpty() -> "블루투스 기기를 골라 주세요"
        r.trigger.isWifi && r.ssids.isEmpty() -> "와이파이 이름을 추가해 주세요"
        r.trigger.isPlace && !r.hasLocation -> "장소 위치를 정해 주세요"
        r.trigger == TriggerType.APP_OPENED && r.appPkg.isBlank() -> "앱을 골라 주세요"
        r.trigger == TriggerType.NFC && r.tagId.isBlank() -> "NFC 태그를 등록해 주세요"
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
