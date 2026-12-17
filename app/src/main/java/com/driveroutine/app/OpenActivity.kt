package com.driveroutine.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

/**
 * Opens another app's screen for a routine. When the phone is locked it
 * wakes the screen and asks for the unlock (face, fingerprint or PIN), then
 * opens the app, so a video started in the car is actually seen.
 */
class OpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        val target = intent.getParcelableExtra<Intent>(EXTRA_TARGET) ?: return finish()
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!keyguard.isKeyguardLocked) return open(target)
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = open(target)
            override fun onDismissCancelled() = finish()
            override fun onDismissError() = finish()
        })
    }

    private fun open(target: Intent) {
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(target)
        } catch (e: ActivityNotFoundException) {
            // The chosen app is gone: let any app that can handle it open it.
            if (target.`package` != null) try { startActivity(Intent(target).setPackage(null)) } catch (e2: Exception) {}
        }
        Actions.cancelPending(this)
        finish()
    }

    companion object {
        const val EXTRA_TARGET = "target"
    }
}
