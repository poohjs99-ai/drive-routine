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
        val template = intent.getStringExtra("template")
        r = Store.routine(this, id)?.copy()
            ?: template?.let { Templates.routine(this, org.json.JSONObject(it), intent.getStringExtra("title") ?: "") }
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
                addView(label("장소 이름", 13f).apply { setTextColor(subText); setPadding(dp(4), dp(14), 0, 0) })
                addView(edit(r.placeName, "예: 회사, 집, 헬스장") { r.placeName = it })
                addView(placeBox(), block(top = 10))
                addView(LinearLayout(context).apply {
                    addView(smallButton("📍  현재 위치") { useCurrentLocation() }, weight1())
                    addView(smallButton("🔍  주소·링크 검색") { searchPlace() }, weight1().apply { marginStart = dp(8) })
                }, block(top = 10))
                addView(label("반경", 13f).apply { setTextColor(subText); setPadding(dp(4), dp(16), 0, dp(6)) })
                addView(chipRow(listOf(100, 200, 500, 1000), r.radius, { if (it < 1000) "${it}m" else "1km" }) { r.radius = it })
                if (r.hasLocation && Build.VERSION.SDK_INT >= 29 &&
                    checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED)
                    addView(TextView(context).apply {
                        text = "⚠ 앱을 닫아도 감지하려면 위치를 '항상 허용'으로  ›"
                        textSize = 13f
                        setTextColor(subText)
                        setPadding(dp(4), dp(12), 0, dp(2))
                        setOnClickListener { offerBackgroundLocation() }
                    })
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

    /** Trigger groups as cards; tap one to see its triggers. */
    internal fun pickTrigger() {
        val groups = TriggerGroup.values().map { g ->
            PickGroup(g.emoji, g.label, g.desc, TriggerType.values().filter { it.group == g }.map { PickItem(it.name, it.emoji, it.label) })
        }
        showPicker("언제 실행할까요?", groups, r.trigger.name, openSelected = !isNew) { key ->
            val t = TriggerType.valueOf(key)
            r.trigger = t; render()
            if (t.isPlace && !r.hasLocation) useCurrentLocation()
        }
    }

    private fun <T> chipRow(options: List<T>, current: T, labelOf: (T) -> String, onPick: (T) -> Unit) =
        android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                options.forEach { o -> addView(chip(labelOf(o), o == current) { onPick(o); render() }) }
            })
        }

    private var locating = false

    /** "지금 있는 곳으로": permission → location switch → fix → offer "항상 허용". */
    private fun useCurrentLocation() {
        val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            val asked = getPreferences(MODE_PRIVATE).getBoolean("askedLocation", false)
            if (asked && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                // Android won't show the dialog again; only the settings page can grant it now.
                return askToOpen("위치 권한이 꺼져 있어요", "설정 → 권한 → 위치에서 '앱 사용 중에만 허용'과 '정확한 위치'를 켜 주세요.",
                    Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName")))
            }
            getPreferences(MODE_PRIVATE).edit().putBoolean("askedLocation", true).apply()
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 12)
            return
        }
        if (!Places.locationOn(this)) return askToOpen("휴대폰 위치가 꺼져 있어요",
            "빠른 설정에서 '위치'를 켜거나, 아래 버튼으로 위치 설정을 켜 주세요.",
            Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        if (locating) return
        locating = true
        render()
        Places.current(this) { loc ->
            locating = false
            if (loc == null) {
                toast("위치를 못 찾았어요. 창가나 밖에서 다시 눌러 주세요")
                render()
                return@current
            }
            r.lat = loc.latitude; r.lng = loc.longitude
            r.placeAddress = ""
            thread {
                val address = Geo.address(applicationContext, loc.latitude, loc.longitude)
                main.post { if (address != null && r.lat == loc.latitude) { r.placeAddress = address; render() } }
            }
            if (r.trigger.isPlace && loc.hasAccuracy() && loc.accuracy > r.radius) r.radius = listOf(100, 200, 500, 1000)
                .firstOrNull { it >= loc.accuracy } ?: 1000
            lastAccuracy = if (loc.hasAccuracy()) loc.accuracy.toInt() else null
            render()
            if (!fine) toast("대략적인 위치라 오차가 커요. 권한에서 '정확한 위치'를 켜면 더 정확해요")
            else if (r.trigger.isPlace) offerBackgroundLocation()
        }
    }

    private var lastAccuracy: Int? = null

    /** Geofences only fire with the app closed when location is "항상 허용". */
    private fun offerBackgroundLocation() {
        if (Build.VERSION.SDK_INT < 29 ||
            checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) return
        Dlg(this)
            .setTitle("위치를 '항상 허용'으로 바꿔 주세요")
            .setMessage("앱을 닫아 두어도 장소에 도착·출발하는 걸 알려면 필요해요.\n\n다음 화면에서 '항상 허용'을 골라 주세요.")
            .setPositiveButton("설정하기") { _, _ -> requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 13) }
            .setNegativeButton("나중에", null).show()
    }

    private fun askToOpen(title: String, msg: String, intent: Intent) {
        Dlg(this).setTitle(title).setMessage(msg)
            .setPositiveButton("설정 열기") { _, _ -> startActivity(intent) }
            .setNegativeButton("취소", null).show()
    }

    /** Map apps that understand a position, each in its own link format. */
    private fun mapApps(): List<Pair<String, Intent>> {
        val lat = r.lat; val lng = r.lng
        val name = android.net.Uri.encode(r.placeName.ifBlank { "루틴 장소" })
        return listOf(
            "카카오맵" to Intent(Intent.ACTION_VIEW, android.net.Uri.parse("kakaomap://look?p=$lat,$lng")).setPackage("net.daum.android.map"),
            "네이버 지도" to Intent(Intent.ACTION_VIEW,
                android.net.Uri.parse("nmap://place?lat=$lat&lng=$lng&name=$name&appname=$packageName")).setPackage("com.nhn.android.nmap"),
            "구글 지도" to Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:$lat,$lng?q=$lat,$lng($name)"))
                .setPackage("com.google.android.apps.maps"),
        ).filter { it.second.resolveActivity(packageManager) != null }
    }

    private fun showOnMap() {
        val apps = mapApps()
        when (apps.size) {
            0 -> startActivity(Intent(Intent.ACTION_VIEW,
                android.net.Uri.parse("https://www.openstreetmap.org/?mlat=${r.lat}&mlon=${r.lng}#map=17/${r.lat}/${r.lng}")))
            1 -> startActivity(apps[0].second)
            else -> Dlg(this).setTitle("어느 지도로 볼까요?")
                .setItems(apps.map { it.first }.toTypedArray()) { _, i -> startActivity(apps[i].second) }.show()
        }
    }

    /** A quieter, single-line button for secondary actions. */
    private fun smallButton(text: String, onClick: () -> Unit) = button(text) { onClick() }.apply {
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
        textSize = 14f
        setPadding(dp(8), dp(12), dp(8), dp(12))
    }

    /** Where the place is: a small map with the radius, its address, or what is happening right now. */
    private fun placeBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(chipColor, 16)
        setPadding(dp(6), dp(6), dp(6), dp(12))
        when {
            locating -> addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), 0)
                addView(label("📡  현재 위치를 찾는 중…", 15f, bold = true))
                addView(hint("최대 20초 걸려요. 실내라면 창가에서 더 빨라요."))
            })
            r.hasLocation -> {
                addView(MiniMap(context, night, accent).apply {
                    show(r.lat, r.lng, r.radius)
                    setOnClickListener { showOnMap() }
                }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(170)))
                addView(LinearLayout(context).apply {
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(10), dp(6), 0)
                    addView(LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(label(r.placeAddress.ifBlank { "선택한 위치" }, 15f, bold = true))
                        val accuracy = lastAccuracy?.let { " · 오차 약 ${it}m" } ?: ""
                        addView(hint("반경 ${if (r.radius < 1000) "${r.radius}m" else "1km"} 안에 들어오면 감지$accuracy"))
                    }, weight1())
                    addView(TextView(context).apply {
                        text = "지도 ›"; textSize = 13f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                        setTextColor(accent)
                        setPadding(dp(10), dp(8), dp(4), dp(8))
                        setOnClickListener { showOnMap() }
                    })
                })
            }
            else -> addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), 0)
                addView(label("아직 장소를 정하지 않았어요", 15f, bold = true))
                addView(hint("그곳에 있다면 '현재 위치', 아니면 주소나 지도 앱의 공유 링크로 찾아 주세요."))
            })
        }
    }

    private fun setPlace(lat: Double, lng: Double, address: String?) {
        r.lat = lat; r.lng = lng
        r.placeAddress = address.orEmpty()
        render()
    }

    /** One box for an address, a place name, a map link (short links too) or coordinates. */
    private fun searchPlace() = searchSpot { lat, lng, label ->
        lastAccuracy = null
        setPlace(lat, lng, label)
        if (r.placeName.isBlank()) toast("장소 이름도 적어 주세요 (예: 회사)")
    }

    /** Finds a spot from what the user types and hands it to [onPick]. */
    private fun searchSpot(onPick: (Double, Double, String) -> Unit) {
        val input = android.widget.EditText(this).apply {
            hint = "주소, 장소 이름 또는 지도 링크"
            isSingleLine = true
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        val dialog = Dlg(this)
            .setTitle("장소 검색")
            .setMessage("예: 천안시청 · 서울 중구 세종대로 110 · 구글/네이버/카카오 지도에서 '공유 → 링크 복사'한 주소")
            .setView(input)
            .setPositiveButton("찾기", null)
            .setNegativeButton("취소", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = input.text.toString()
                if (text.isBlank()) return@setOnClickListener
                dialog.dismiss()
                toast("찾는 중…")
                thread {
                    val spots = Geo.resolve(applicationContext, text)
                    main.post {
                        when (spots.size) {
                            0 -> toast("찾지 못했어요. 주소를 더 자세히 쓰거나 지도 앱의 공유 링크를 붙여넣어 주세요")
                            1 -> onPick(spots[0].lat, spots[0].lng, spots[0].label)
                            else -> Dlg(this).setTitle("어느 곳인가요?")
                                .setItems(spots.map { it.label }.toTypedArray()) { _, i ->
                                    onPick(spots[i].lat, spots[i].lng, spots[i].label)
                                }.show()
                        }
                    }
                }
            }
        }
        dialog.show()
        input.requestFocus()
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
        Dlg(this)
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
        // Approximate-only location still counts: any granted result goes on.
        if (grantResults.none { it == PackageManager.PERMISSION_GRANTED }) {
            if (requestCode == 12) toast("위치 권한이 없으면 현재 위치를 쓸 수 없어요")
            return
        }
        when (requestCode) {
            10 -> pickDevices()
            11 -> addCurrentWifi()
            12 -> useCurrentLocation()
            13 -> { toast("'항상 허용'이 켜졌어요"); render() }
        }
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
            val extra = listOf(r.skipHolidays, r.needHeadset, r.needCharging, r.atPlace, r.confirm, r.restsToday).count { it }
            if (extra > 0) moreConditions = true
            addView(TextView(context).apply {
                text = (if (moreConditions) "▾  " else "▸  ") + "조건 더 보기" + if (extra > 0) " · ${extra}개 켜짐" else ""
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(accent)
                setPadding(0, dp(14), 0, dp(6))
                setOnClickListener { moreConditions = !moreConditions; render() }
            })
            if (!moreConditions) {
                addView(hint("공휴일 쉬기 · 이어폰 · 충전 중 · 장소 · 실행 전 확인 · 오늘만 쉬기"))
                return@card
            }
            addView(switchRow("공휴일에는 쉬기", r.skipHolidays) { r.skipHolidays = it })
            addView(switchRow("이어폰이 연결돼 있을 때만", r.needHeadset) { r.needHeadset = it })
            addView(switchRow("충전 중일 때만", r.needCharging) { r.needCharging = it })
            addView(switchRow("특정 장소에 있을 때만", r.atPlace) { r.atPlace = it; render() })
            if (r.atPlace) {
                addView(label(if (r.hasAtPlace) "📍 " + r.atName.ifBlank { "선택한 위치" } else "아직 장소를 정하지 않았어요", 14f, bold = true)
                    .apply { setPadding(0, dp(4), 0, dp(4)) })
                addView(LinearLayout(context).apply {
                    addView(smallButton("📍  현재 위치") { locateOnce { lat, lng, label -> r.atLat = lat; r.atLng = lng; r.atName = label; render() } },
                        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
                    addView(smallButton("🔍  주소·링크 검색") { searchSpot { lat, lng, label -> r.atLat = lat; r.atLng = lng; r.atName = label; render() } },
                        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                })
                addView(hint("반경 300m 안에 있을 때만 실행해요. 확인할 때 위치를 한 번 읽어요."))
            }
            addView(switchRow("실행 전에 물어보기", r.confirm) { r.confirm = it; render() })
            if (r.confirm) addView(hint("조건이 맞으면 알림으로 [실행] / [오늘은 쉬기]를 물어봐요. 15분 안에 안 누르면 넘어가요."))
            addView(switchRow("오늘만 쉬기", r.restsToday) { r.skipDate = if (it) java.time.LocalDate.now().toString() else "" })
        }
    }

    private var moreConditions = false

    /** Reads the current position once (for "장소에 있을 때만"), asking for permission first if needed. */
    private fun locateOnce(done: (Double, Double, String) -> Unit) {
        val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 14)
            return
        }
        if (!Places.locationOn(this)) return askToOpen("휴대폰 위치가 꺼져 있어요",
            "빠른 설정에서 '위치'를 켜거나, 아래 버튼으로 위치 설정을 켜 주세요.",
            Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        toast("위치를 찾는 중…")
        Places.current(this) { loc ->
            if (loc == null) return@current toast("위치를 못 찾았어요. 창가나 밖에서 다시 눌러 주세요")
            thread {
                val address = Geo.address(applicationContext, loc.latitude, loc.longitude) ?: "현재 위치"
                main.post { done(loc.latitude, loc.longitude, address) }
            }
        }
    }

    /** "끝나면 되돌리기": put sound mode and volume back when the opposite event comes. */
    private fun endCard() {
        val end = r.trigger.endLabel ?: return
        card {
            addView(title("4. 끝났을 때"))
            if (!r.restorable) {
                addView(hint("소리 모드·미디어 볼륨·음악·유튜브 재생 동작이 있으면, $end 원래대로 되돌릴 수 있어요."))
                return@card
            }
            addView(chipRow(listOf(false, true), r.restoreOnEnd, { if (it) "원래대로 되돌리기" else "그대로 두기" }) {
                r.restoreOnEnd = it
            })
            addView(hint(if (r.restoreOnEnd)
                "$end 음악·영상은 멈추고, 소리 모드와 미디어 볼륨은 루틴 실행 전으로 되돌려요. 앱 실행·링크 같은 동작은 되돌리지 않아요."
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
            val groups = ActionGroup.values().map { g ->
                PickGroup(g.emoji, g.label, g.desc, ActionType.values().filter { it.group == g }.map { PickItem(it.name, it.emoji, it.label, it.desc) })
            }
            showPicker("무엇을 할까요?", groups, null) { key ->
                val a = Action(ActionType.valueOf(key))
                r.actions += a
                when (a.type) {
                    ActionType.NAVIGATE -> {
                        a.lockMode = "UNLOCK"
                        Navi.installed(this@EditActivity).firstOrNull()?.let { a.pkg = it.pkg }
                    }
                    ActionType.WAIT -> a.seconds = 30
                    ActionType.SLEEP_TIMER -> a.seconds = 1800
                    ActionType.MUSIC -> {
                        val app = Music.defaultApp(this@EditActivity)
                        a.pkg = app.pkg; a.appLabel = app.label; a.musicMode = Music.Mode.RESUME.name
                    }
                    else -> {}
                }
                render()
                if (a.type == ActionType.LAUNCH_APP) pickApp(a)
            }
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
                addView(hint("유튜브 앱에서 채널 → 공유 → 링크 복사 후 붙여넣으면 돼요. 내 계정(프리미엄)으로 열려요."))
                addView(label("어디서 재생", 13f).apply { setTextColor(subText); setPadding(0, dp(10), 0, dp(4)) })
                addView(chipRow(listOf("YOUTUBE", "YT_MUSIC"), a.player,
                    { if (it == "YOUTUBE") "유튜브 (영상)" else "유튜브 뮤직 (소리만)" }) { a.player = it })
                if (a.player == "YT_MUSIC") addView(hint("같은 영상을 유튜브 뮤직에서 틀어요. 잠금 상태·백그라운드 재생에 더 잘 맞아요."))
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
            ActionType.NAVIGATE -> {
                addView(label(if (a.lat.isNaN()) "아직 목적지를 정하지 않았어요" else "🏁 ${a.text}", 14f, bold = true)
                    .apply { setPadding(0, dp(4), 0, dp(4)) })
                addView(button("🔍  목적지 찾기") {
                    searchSpot { lat, lng, label -> a.lat = lat; a.lng = lng; a.text = label; render() }
                }, block(top = 2))
                val apps = Navi.installed(this@EditActivity)
                if (apps.isEmpty()) addView(hint("카카오맵·네이버 지도·티맵·구글 지도 중 하나를 설치해 주세요."))
                else {
                    if (apps.none { it.pkg == a.pkg }) a.pkg = apps[0].pkg
                    addView(label("길안내 앱", 13f).apply { setTextColor(subText); setPadding(0, dp(10), 0, dp(4)) })
                    addView(chipRow(apps.map { it.pkg }, a.pkg, { p -> apps.first { it.pkg == p }.label }) { a.pkg = it })
                }
            }
            ActionType.PARK -> addView(hint("지금 위치를 주차 위치로 저장하고 알림으로 알려 줘요. 첫 화면에서도 볼 수 있어요. " +
                "'블루투스 기기 연결 해제'(차) 트리거와 함께 쓰면 좋아요."))
            ActionType.SPEAK -> {
                addView(edit(a.text, "읽어줄 말 (선택) 예: 좋은 아침이에요") { a.text = it })
                addView(switchRow("오늘 날씨 읽어주기", a.weather) { a.weather = it })
                addView(switchRow("오늘 남은 일정 읽어주기", a.agenda) { a.agenda = it })
                addView(hint("차나 이어폰으로 연결된 스피커에서 음성으로 읽어 줘요. 날씨는 대략적인 위치로 Open-Meteo에서 가져와요."))
            }
            ActionType.WAIT -> {
                addView(chipRow(listOf(10, 30, 60, 300, 600, 1800, 3600), a.seconds, { Action.durationLabel(it) }) { a.seconds = it })
                addView(hint("기다린 뒤 아래에 있는 동작을 이어서 실행해요."))
            }
            ActionType.SLEEP_TIMER -> {
                addView(chipRow(listOf(900, 1800, 2700, 3600, 5400), a.seconds, { Action.durationLabel(it) }) { a.seconds = it })
                addView(hint("정한 시간이 지나면 재생 중인 음악·영상을 멈춰요."))
            }
        }
        if (a.type.opensScreen) {
            addView(label("휴대폰이 잠겨 있을 때", 13f).apply { setTextColor(subText); setPadding(0, dp(12), 0, dp(4)) })
            addView(chipRow(listOf("AUDIO", "UNLOCK"), a.lockMode,
                { if (it == "AUDIO") "🔒 잠금 그대로 재생" else "🔓 잠금 해제 요청" }) { a.lockMode = it })
            addView(hint(if (a.lockMode == "AUDIO")
                "화면은 잠긴 채로 앱을 뒤에서 열고 재생을 눌러요. 블루투스로 소리만 들을 때 좋아요 (백그라운드 재생: 유튜브 프리미엄)."
            else "화면을 켜고 잠금 해제를 요청한 뒤 앱을 열어요."))
            addView(hint("💡 갤럭시 '잠금 해제 상태 유지'에 차 블루투스를 신뢰할 수 있는 기기로 등록하면, 차에서는 잠금이 바로 풀려 앱이 화면에 열리고 재생이 확실해져요  ›").apply {
                setPadding(0, dp(6), 0, dp(4))
                setOnClickListener {
                    try { startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)) }
                    catch (e: Exception) { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
                    toast("잠금화면 → 잠금 해제 상태 유지 → 신뢰할 수 있는 기기")
                }
            })
        }
    }

    private fun musicBox(box: LinearLayout, a: Action) = with(box) {
        val known = Music.app(a.musicPkg)
        val installed = Music.installed(context, a.musicPkg)
        val modes = Music.Mode.values().filter {
            when (it) {
                Music.Mode.RESUME -> true
                Music.Mode.PLAYLIST -> known?.playlists ?: true
                Music.Mode.SEARCH -> Music.supportsSearch(context, a.musicPkg)
            }
        }
        if (a.music !in modes) a.musicMode = Music.Mode.RESUME.name

        addView(button("${a.musicApp}  ▾") { pickMusicApp(a) }, block(top = 6))
        if (!installed) addView(button("⚠ ${a.musicApp} 설치하기") { openStore(a.musicPkg) }, block(top = 4))
        addView(chipRow(modes, a.music, { it.label }) { m ->
            if (m != a.music) { a.musicMode = m.name; a.url = ""; a.text = "" }
        })
        when (a.music) {
            Music.Mode.RESUME -> addView(hint("${a.musicApp}에서 마지막으로 듣던 곡을 이어서 틀어요."))
            Music.Mode.PLAYLIST -> {
                val presets = known?.presets.orEmpty()
                if (presets.isNotEmpty()) addView(chipRow<Pair<String, String>?>(presets, presets.firstOrNull { it.first == a.url },
                    { it?.second ?: "" }) { p -> if (p != null) { a.url = p.first; a.text = p.second } })
                addView(edit(if (presets.any { it.first == a.url }) "" else a.url,
                    if (presets.isEmpty()) "플레이리스트 공유 링크 붙여넣기" else "또는 플레이리스트 공유 링크 붙여넣기") {
                    a.url = it.trim(); a.text = if (it.isBlank()) "" else "내 플레이리스트"
                }.apply { inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI })
                addView(hint("${a.musicApp}에서 플레이리스트 화면 → 공유(⋮ 또는 ↗) → 링크 복사 후 붙여넣으면 돼요. " +
                    "링크만 열리고 재생이 안 되면 재생 버튼을 대신 눌러요."))
            }
            Music.Mode.SEARCH -> {
                addView(edit(a.text, "예: 출근길 신나는 노래, 아이유") { a.text = it })
                addView(hint("검색 결과 중 가장 잘 맞는 곡이나 재생목록을 바로 틀어요."))
            }
        }
        if (known?.playlists == false) addView(hint("${a.musicApp}은(는) 플레이리스트 링크를 지원하지 않아 '최근 듣던 곡'만 쓸 수 있어요."))
        if (installed && !Music.supportsSearch(context, a.musicPkg))
            addView(hint("${a.musicApp}은(는) '검색해서 재생'을 지원하지 않아요."))
    }

    /** The popular music apps, installed ones first, plus any other app. */
    private fun pickMusicApp(a: Action) {
        val apps = Music.APPS.sortedBy { !Music.installed(this, it.pkg) }
        val names = apps.map { if (Music.installed(this, it.pkg)) "✓  ${it.label}" else "     ${it.label}  (설치 안 됨)" } + "기타 앱 고르기…"
        Dlg(this).setTitle("음악 앱")
            .setItems(names.toTypedArray()) { _, i ->
                if (i == apps.size) pickApp(allowAny = false) { pkg, label -> a.pkg = pkg; a.appLabel = label; render() }
                else { a.pkg = apps[i].pkg; a.appLabel = apps[i].label; a.url = ""; a.text = ""; render() }
            }.show()
    }

    private fun openStore(pkg: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$pkg"))) }
        catch (e: Exception) { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))) }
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
                Dlg(this)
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
        r.actions.any { it.type == ActionType.NAVIGATE && it.lat.isNaN() } -> "길안내 목적지를 정해 주세요"
        r.atPlace && !r.hasAtPlace -> "조건의 장소를 정해 주세요"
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
        Dlg(this)
            .setMessage("「${r.name}」 루틴을 삭제할까요?")
            .setPositiveButton("삭제") { _, _ ->
                val id = r.id
                thread { Store.delete(applicationContext, id); main.post { finish() } }
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
