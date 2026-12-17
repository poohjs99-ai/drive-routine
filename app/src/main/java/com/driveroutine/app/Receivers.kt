package com.driveroutine.app

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.concurrent.thread

/** Runs work off the main thread while keeping the broadcast alive. */
fun BroadcastReceiver.background(context: Context, work: (Context) -> Unit) {
    val pending = goAsync()
    val app = context.applicationContext
    thread {
        try { work(app) } catch (e: Exception) { Store.log(app, "오류: ${e.message}") } finally { pending.finish() }
    }
}

class BluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val connected = when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> true
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> false
            else -> return
        }
        @Suppress("DEPRECATION")
        val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        val name = try { device?.name } catch (e: SecurityException) { null }
        background(context) { Engine.fire(it, Event.Bluetooth(device?.address, name, connected)) }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("routineId", -1)
        val type = intent.getStringExtra("type")?.let { runCatching { TriggerType.valueOf(it) }.getOrNull() }
        background(context) { app ->
            val r = Store.routine(app, id)
            if (r != null && type != null) Engine.fire(app, Event.Routine(id, type))
            if (r != null && r.enabled) Scheduler.schedule(app, r)
        }
    }
}

/** After a reboot, an app update or a clock change: re-arm alarms and the monitor. */
class BootReceiver : BroadcastReceiver() {
    private val actions = setOf(
        Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in actions) return
        background(context) {
            Store.applyChanges(it)
            if (intent.action == Intent.ACTION_BOOT_COMPLETED) Engine.fire(it, Event.Simple(TriggerType.BOOT))
        }
    }
}
