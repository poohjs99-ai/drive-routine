package com.driveroutine.app

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.annotation.TargetApi
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Android no longer wakes apps for Wi-Fi or charger changes, so routines with
 * those triggers need this small always-on service (with a silent notification).
 */
class MonitorService : Service() {
    companion object {
        const val CHANNEL = "monitor"

        fun needed(ctx: Context) = Store.routines(ctx).any { it.enabled && (it.trigger.isWifi || it.trigger.isPower) }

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
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val wifiByNetwork = ConcurrentHashMap<Network, String>()
    private var startedAt = 0L
    private var callback: ConnectivityManager.NetworkCallback? = null

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val on = intent.action == Intent.ACTION_POWER_CONNECTED
            fire(Event.Power(on))
        }
    }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        Actions.ensureChannels(this)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("루틴 대기 중")
            .setContentText("와이파이·충전 변화를 지켜보고 있어요")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
        startedAt = SystemClock.elapsedRealtime()

        registerReceiver(powerReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        })
        registerWifi()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!needed(this)) stopSelf()
        return START_STICKY
    }

    override fun onDestroy() {
        try { unregisterReceiver(powerReceiver) } catch (e: Exception) {}
        callback?.let { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(it) }
        worker.shutdown()
        super.onDestroy()
    }

    private fun fire(event: Event) = worker.execute {
        try { Engine.fire(applicationContext, event) } catch (e: Exception) { Store.log(this, "오류: ${e.message}") }
    }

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
            callback = cb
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
