package com.driveroutine.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/** One permission or setting the user's routines need. */
class Perm(val name: String, val why: String, val granted: Boolean, val request: () -> Unit)

/** Works out which permissions the enabled routines need, and how to ask for each. */
object Perms {
    private fun has(a: Activity, p: String) = a.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    fun notificationListenerOn(a: Activity): Boolean {
        val cn = ComponentName(a, NotificationWatcher::class.java)
        return if (Build.VERSION.SDK_INT >= 27) {
            a.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(cn)
        } else {
            Settings.Secure.getString(a.contentResolver, "enabled_notification_listeners")?.contains(cn.flattenToString()) == true
        }
    }

    @SuppressLint("BatteryLife")
    fun list(a: Activity, routines: List<Routine>): List<Perm> {
        val active = routines.filter { it.enabled }
        val triggers = active.map { it.trigger }.toSet()
        val actions = active.flatMap { it.actions }.map { it.type }.toSet()
        val pkg = "package:${a.packageName}"
        val out = mutableListOf<Perm>()
        fun ask(vararg p: String) = { a.requestPermissions(arrayOf(*p), 1) }
        fun open(action: String, uri: String? = null) = {
            a.startActivity(Intent(action).apply { if (uri != null) data = Uri.parse(uri) })
        }

        if (Build.VERSION.SDK_INT >= 31 && triggers.any { it.isBluetooth }) out += Perm(
            "근처 기기(블루투스)", "블루투스 연결을 알아채려면 필요해요",
            has(a, Manifest.permission.BLUETOOTH_CONNECT), ask(Manifest.permission.BLUETOOTH_CONNECT))

        if (triggers.any { it.isWifi || it.isPlace } || ActionType.PARK in actions || active.any { it.atPlace }) {
            val fine = has(a, Manifest.permission.ACCESS_FINE_LOCATION)
            out += Perm("위치", "와이파이 이름, 장소, 주차 위치를 알려면 필요해요", fine,
                ask(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            if (Build.VERSION.SDK_INT >= 29) out += Perm(
                "위치: 항상 허용", "앱을 닫아도 동작하려면 '항상 허용'을 골라 주세요",
                has(a, Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                if (fine) ask(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                else ask(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
        if (Build.VERSION.SDK_INT >= 29 && triggers.any { it.isActivity }) out += Perm(
            "신체 활동", "운전·걷기 같은 활동을 알아채려면 필요해요",
            has(a, Manifest.permission.ACTIVITY_RECOGNITION), ask(Manifest.permission.ACTIVITY_RECOGNITION))

        if (TriggerType.CALL_RINGING in triggers || TriggerType.CALL_ENDED in triggers) out += Perm(
            "전화", "전화가 오고 끝나는 걸 알려면 필요해요 (번호는 읽지 않아요)",
            has(a, Manifest.permission.READ_PHONE_STATE), ask(Manifest.permission.READ_PHONE_STATE))

        if (triggers.any { it.isCalendar } || active.any { r -> r.actions.any { it.type == ActionType.SPEAK && it.agenda } }) out += Perm(
            "캘린더", "일정 시각을 알고 읽어주려면 필요해요",
            has(a, Manifest.permission.READ_CALENDAR), ask(Manifest.permission.READ_CALENDAR))

        if (TriggerType.APP_OPENED in triggers) out += Perm(
            "사용 정보 접근", "어떤 앱을 열었는지 알려면 필요해요. 목록에서 '나만의 루틴'을 켜 주세요",
            MonitorService.hasUsageAccess(a), open(Settings.ACTION_USAGE_ACCESS_SETTINGS))

        if (TriggerType.NOTIFICATION in triggers) out += Perm(
            "알림 읽기", "받은 알림에 반응하려면 필요해요. 내용은 저장·전송하지 않아요",
            notificationListenerOn(a), open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        else if (ActionType.MUSIC in actions || ActionType.MUSIC_PAUSE in actions || ActionType.YOUTUBE_TODAY in actions) out += Perm(
            "알림 읽기 (재생 제어)", "유튜브·음악 앱이 잠금 상태에서도 재생을 시작하게 하려면 필요해요. 알림 내용은 읽지 않아요",
            notificationListenerOn(a), open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

        if (TriggerType.NFC in triggers) {
            val adapter = NfcAdapter.getDefaultAdapter(a)
            if (adapter != null) out += Perm("NFC 켜기", "태그를 읽으려면 NFC가 켜져 있어야 해요",
                adapter.isEnabled, open(Settings.ACTION_NFC_SETTINGS))
        }

        if (actions.any { it.opensScreen }) out += Perm(
            "다른 앱 위에 표시", "화면을 안 만져도 앱·영상을 바로 열려면 필요해요",
            Settings.canDrawOverlays(a), open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg))

        if (ActionType.SOUND_MODE in actions || active.any { it.restoreOnEnd }) out += Perm(
            "방해 금지 권한", "무음·진동 모드로 바꾸거나 되돌리려면 필요해요",
            a.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
            open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))

        val timed = setOf(TriggerType.TIME, TriggerType.INTERVAL, TriggerType.SUNRISE, TriggerType.SUNSET,
            TriggerType.CALENDAR_START, TriggerType.CALENDAR_END)
        if (Build.VERSION.SDK_INT >= 31 && (triggers.any { it in timed } || ActionType.WAIT in actions ||
                ActionType.SLEEP_TIMER in actions)) out += Perm(
            "알람 및 리마인더", "정확한 시각에 실행하려면 필요해요",
            Scheduler.canExact(a), open(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg))

        if (Build.VERSION.SDK_INT >= 33) out += Perm(
            "알림", "루틴 결과와 알림 동작에 필요해요",
            has(a, Manifest.permission.POST_NOTIFICATIONS), ask(Manifest.permission.POST_NOTIFICATIONS))

        out += Perm("배터리 최적화 제외", "절전 때문에 루틴이 멈추지 않게 해줘요",
            a.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(a.packageName),
            {
                android.widget.Toast.makeText(a, L.t(a, "목록에서 '나만의 루틴'을 찾아 '최적화 안 함'으로 바꿔 주세요"), android.widget.Toast.LENGTH_LONG).show()
                a.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            })
        return out
    }
}
