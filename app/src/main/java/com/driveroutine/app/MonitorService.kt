package com.driveroutine.app

import android.annotation.TargetApi
import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.provider.CalendarContract
import android.provider.Settings
import android.telephony.TelephonyManager
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * Android no longer wakes apps for most phone-state changes, so routines with
 * those triggers need this small always-on service (with a silent notification).
 */
class MonitorService : Service(), SensorEventListener {
    companion object {
        const val CHANNEL = "monitor"

        private val watched = setOf(
            TriggerType.WIFI_CONNECT, TriggerType.WIFI_DISCONNECT,
            TriggerType.HEADSET_PLUG, TriggerType.HEADSET_UNPLUG,
            TriggerType.SHAKE, TriggerType.FACE_DOWN, TriggerType.FACE_UP,
            TriggerType.POWER_CONNECT, TriggerType.POWER_DISCONNECT,
            TriggerType.BATTERY_BELOW, TriggerType.BATTERY_ABOVE,
            TriggerType.SCREEN_ON, TriggerType.SCREEN_OFF, TriggerType.UNLOCK,
            TriggerType.AIRPLANE_ON, TriggerType.AIRPLANE_OFF, TriggerType.DND_ON, TriggerType.DND_OFF,
            TriggerType.APP_OPENED, TriggerType.CALL_RINGING, TriggerType.CALL_ENDED,
            TriggerType.CALENDAR_START, TriggerType.CALENDAR_END,
        )

        private fun active(ctx: Context) = Store.routines(ctx).filter { it.enabled }

        fun needed(ctx: Context) = active(ctx).any { it.trigger in watched }

        fun sync(ctx: Context) {
            val intent = Intent(ctx, MonitorService::class.java)
            if (needed(ctx)) {
                try { ctx.startForegroundService(intent) } catch (e: Exception) {
                    Store.log(ctx, "백그라운드 감시 시작 실패: ${e.message}")
                }
            } else {
                ctx.stopService(intent)
            }
        }

        fun hasUsageAccess(ctx: Context): Boolean {
            val ops = ctx.getSystemService(AppOpsManager::class.java)
            @Suppress("DEPRECATION")
            val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
            return mode == AppOpsManager.MODE_ALLOWED
        }
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val wifiByNetwork = ConcurrentHashMap<Network, String>()
    private var startedAt = 0L
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null

    private var battery = -1
    private var airplane: Boolean? = null
    private var dnd: Boolean? = null
    private var callState = TelephonyManager.EXTRA_STATE_IDLE
    private var callActive = false

    private var sensorOn = false
    private var faceDown = false
    private var faceDownSince = 0L
    private var lastShake = 0L
    private var shakeCount = 0
    private var lastShakeSpike = 0L

    private var lastApp: String? = null
    private var polling = false

    private fun fire(event: Event) = worker.execute {
        try { Engine.fire(applicationContext, event) } catch (e: Exception) { Store.log(this, "오류: ${e.message}") }
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> fire(Event.Simple(TriggerType.POWER_CONNECT))
                Intent.ACTION_POWER_DISCONNECTED -> fire(Event.Simple(TriggerType.POWER_DISCONNECT))
                Intent.ACTION_SCREEN_ON -> { fire(Event.Simple(TriggerType.SCREEN_ON)); configure() }
                Intent.ACTION_SCREEN_OFF -> { fire(Event.Simple(TriggerType.SCREEN_OFF)); configure() }
                Intent.ACTION_USER_PRESENT -> fire(Event.Simple(TriggerType.UNLOCK))
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    if (level < 0) return
                    val pct = level * 100 / scale
                    if (battery >= 0 && pct != battery) fire(Event.Battery(pct, battery))
                    battery = pct
                }
                AudioManager.ACTION_HEADSET_PLUG -> {
                    if (isInitialStickyBroadcast) return
                    val plugged = intent.getIntExtra("state", 0) == 1
                    fire(Event.Simple(if (plugged) TriggerType.HEADSET_PLUG else TriggerType.HEADSET_UNPLUG))
                }
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val on = intent.getBooleanExtra("state", false)
                    if (airplane != on) fire(Event.Simple(if (on) TriggerType.AIRPLANE_ON else TriggerType.AIRPLANE_OFF))
                    airplane = on
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    val f = getSystemService(NotificationManager::class.java).currentInterruptionFilter
                    val on = f != NotificationManager.INTERRUPTION_FILTER_ALL
                    if (dnd != on) fire(Event.Simple(if (on) TriggerType.DND_ON else TriggerType.DND_OFF))
                    dnd = on
                }
                TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                    val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
                    if (state == callState) return // phones send this twice
                    callState = state
                    when (state) {
                        TelephonyManager.EXTRA_STATE_RINGING -> { callActive = true; fire(Event.Simple(TriggerType.CALL_RINGING)) }
                        TelephonyManager.EXTRA_STATE_OFFHOOK -> callActive = true
                        TelephonyManager.EXTRA_STATE_IDLE -> if (callActive) {
                            callActive = false; fire(Event.Simple(TriggerType.CALL_ENDED))
                        }
                    }
                }
            }
        }
    }

    private val calendarObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            main.removeCallbacks(resync)
            main.postDelayed(resync, 3000)
        }
    }
    private val resync = Runnable { worker.execute { Scheduler.syncAll(applicationContext) } }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        Actions.ensureChannels(this)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(L.t(this, "루틴 대기 중"))
            .setContentText(L.t(this, "휴대폰 상태 변화를 지켜보고 있어요"))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        startedAt = SystemClock.elapsedRealtime()

        val nm = getSystemService(NotificationManager::class.java)
        dnd = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        airplane = Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            // Only delivered once the phone permission is granted.
            addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        }
        // System broadcasts; the flag is only required from Android 13 on.
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stateReceiver, filter, Context.RECEIVER_EXPORTED)
        else registerReceiver(stateReceiver, filter)

        registerWifi()
        try {
            contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, calendarObserver)
        } catch (e: Exception) { /* no calendar permission */ }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!needed(this)) stopSelf() else configure()
        return START_STICKY
    }

    /** Turns the sensor and app-launch polling on only while a routine needs them. */
    private fun configure() {
        val routines = active(this)
        val wantSensor = routines.any { it.trigger == TriggerType.SHAKE || it.trigger == TriggerType.FACE_DOWN || it.trigger == TriggerType.FACE_UP }
        val sm = getSystemService(SensorManager::class.java)
        if (wantSensor && !sensorOn) {
            sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            sensorOn = true
        } else if (!wantSensor && sensorOn) {
            sm.unregisterListener(this); sensorOn = false
        }

        val screenOn = getSystemService(PowerManager::class.java).isInteractive
        val wantPoll = screenOn && routines.any { it.trigger == TriggerType.APP_OPENED } && hasUsageAccess(this)
        if (wantPoll && !polling) { polling = true; main.post(poll) }
        if (!wantPoll) { polling = false; main.removeCallbacks(poll) }
    }

    override fun onDestroy() {
        try { unregisterReceiver(stateReceiver) } catch (e: Exception) {}
        try { contentResolver.unregisterContentObserver(calendarObserver) } catch (e: Exception) {}
        wifiCallback?.let { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(it) }
        getSystemService(SensorManager::class.java).unregisterListener(this)
        main.removeCallbacksAndMessages(null)
        worker.shutdown()
        super.onDestroy()
    }

    // ------------------------------------------------------------- app launch

    /** Checks every 2 seconds, only while the screen is on, which app came to the front. */
    private val poll = object : Runnable {
        override fun run() {
            if (!polling) return
            worker.execute {
                val usm = getSystemService(UsageStatsManager::class.java)
                val now = System.currentTimeMillis()
                val events = usm.queryEvents(now - 4000, now)
                val e = UsageEvents.Event()
                var top: String? = null
                while (events.hasNextEvent()) {
                    events.getNextEvent(e)
                    @Suppress("DEPRECATION")
                    if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) top = e.packageName
                }
                if (top != null && top != lastApp && top != packageName) {
                    lastApp = top
                    Engine.fire(applicationContext, Event.App(top))
                } else if (top == packageName) lastApp = top
            }
            main.postDelayed(this, 2000)
        }
    }

    // ---------------------------------------------------------------- sensors

    override fun onSensorChanged(e: SensorEvent) {
        val (x, y, z) = Triple(e.values[0], e.values[1], e.values[2])
        val now = SystemClock.elapsedRealtime()

        val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (g > 2.5f) {
            if (now - lastShakeSpike > 120) shakeCount = if (now - lastShakeSpike < 700) shakeCount + 1 else 1
            lastShakeSpike = now
            if (shakeCount >= 3 && now - lastShake > 2500) {
                lastShake = now; shakeCount = 0
                fire(Event.Simple(TriggerType.SHAKE))
            }
        }

        if (z < -8.5f) {
            if (faceDownSince == 0L) faceDownSince = now
            if (!faceDown && now - faceDownSince > 1500) { faceDown = true; fire(Event.Simple(TriggerType.FACE_DOWN)) }
        } else {
            faceDownSince = 0L
            if (faceDown && z > 3f) { faceDown = false; fire(Event.Simple(TriggerType.FACE_UP)) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // ------------------------------------------------------------------- wifi

    private fun registerWifi() {
        val cm = getSystemService(ConnectivityManager::class.java)
        val cb = if (Build.VERSION.SDK_INT >= 31) {
            WifiCallback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO)
        } else {
            WifiCallback()
        }
        val req = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        try {
            cm.registerNetworkCallback(req, cb)
            wifiCallback = cb
        } catch (e: Exception) {
            Store.log(this, "와이파이 감시 실패: ${e.message}")
        }
    }

    private inner class WifiCallback : ConnectivityManager.NetworkCallback {
        constructor() : super()
        @TargetApi(31) constructor(flags: Int) : super(flags)

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            if (wifiByNetwork.containsKey(network)) return
            val ssid = ssidOf(caps) ?: return
            wifiByNetwork[network] = ssid
            // Ignore the network that was already connected when we started.
            if (SystemClock.elapsedRealtime() - startedAt > 5000) fire(Event.Wifi(ssid, true))
        }

        override fun onLost(network: Network) {
            val ssid = wifiByNetwork.remove(network) ?: return
            fire(Event.Wifi(ssid, false))
        }
    }

    private fun ssidOf(caps: NetworkCapabilities): String? {
        val raw = if (Build.VERSION.SDK_INT >= 31) {
            (caps.transportInfo as? WifiInfo)?.ssid
        } else {
            @Suppress("DEPRECATION")
            getSystemService(WifiManager::class.java).connectionInfo?.ssid
        }
        return Wifi.clean(raw)
    }
}

object Wifi {
    fun clean(raw: String?): String? {
        val s = raw?.trim()?.removeSurrounding("\"") ?: return null
        return if (s.isEmpty() || s == "<unknown ssid>" || s == WifiManager.UNKNOWN_SSID) null else s
    }

    @Suppress("DEPRECATION")
    fun current(ctx: Context): String? =
        clean(ctx.applicationContext.getSystemService(WifiManager::class.java).connectionInfo?.ssid)
}
