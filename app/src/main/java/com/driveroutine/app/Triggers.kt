package com.driveroutine.app

import android.app.Activity
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.widget.Toast
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/** Reads incoming notifications for "알림을 받았을 때" routines. Nothing is stored or sent. */
class NotificationWatcher : NotificationListenerService() {
    private val worker = Executors.newSingleThreadExecutor()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val extras = sbn.notification.extras
        val text = listOfNotNull(
            extras.getCharSequence(android.app.Notification.EXTRA_TITLE),
            extras.getCharSequence(android.app.Notification.EXTRA_TEXT),
            extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT),
        ).joinToString(" ")
        val app = applicationContext
        worker.execute {
            try { Engine.fire(app, Event.Notification(sbn.packageName, text)) } catch (e: Exception) {}
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}

/** Opened by a home-screen button: runs one routine right away, then closes. */
class RunActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra("id", -1)
        val name = Store.routine(this, id)?.name
        if (name == null) {
            Toast.makeText(this, L.t(this, "삭제된 루틴이에요"), Toast.LENGTH_SHORT).show()
            return finish()
        }
        Toast.makeText(this, L.t(this, "「$name」 실행"), Toast.LENGTH_SHORT).show()
        thread {
            Engine.fire(this, Event.Routine(id, TriggerType.SHORTCUT), fromForeground = true)
            runOnUiThread { finish() }
        }
    }
}

/** Opened when a tag written by this app (myroutine://tag/<id>) touches the phone. */
class NfcActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tagId = tagIdOf(intent)
        if (tagId == null) return finish()
        thread {
            Engine.fire(this, Event.Nfc(tagId), fromForeground = true)
            runOnUiThread { finish() }
        }
    }

    companion object {
        const val SCHEME = "myroutine"

        fun tagIdOf(intent: Intent): String? {
            intent.data?.let { if (it.scheme == SCHEME) return it.lastPathSegment }
            @Suppress("DEPRECATION")
            val msgs = intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES) ?: return null
            for (m in msgs) for (rec in (m as NdefMessage).records) {
                val uri = rec.toUri() ?: continue
                if (uri.scheme == SCHEME) return uri.lastPathSegment
            }
            return null
        }
    }
}
