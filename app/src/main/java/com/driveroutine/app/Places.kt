package com.driveroutine.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/** Place (geofence) and activity (driving, walking…) triggers via Google Play services. */
object Places {
    private val activityCodes = mapOf(
        "IN_VEHICLE" to DetectedActivity.IN_VEHICLE,
        "WALKING" to DetectedActivity.WALKING,
        "RUNNING" to DetectedActivity.RUNNING,
        "ON_BICYCLE" to DetectedActivity.ON_BICYCLE,
        "STILL" to DetectedActivity.STILL,
    )

    private fun granted(ctx: Context, p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun mutable() = PendingIntent.FLAG_UPDATE_CURRENT or
        if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0

    private fun geofenceIntent(ctx: Context) =
        PendingIntent.getBroadcast(ctx, 9001, Intent(ctx, GeofenceReceiver::class.java), mutable())

    private fun activityIntent(ctx: Context) =
        PendingIntent.getBroadcast(ctx, 9002, Intent(ctx, ActivityReceiver::class.java), mutable())

    /** Re-registers every place and activity the enabled routines watch. */
    @SuppressLint("MissingPermission")
    fun sync(ctx: Context) {
        val routines = Store.routines(ctx).filter { it.enabled }
        try {
            val fences = routines.filter { it.trigger.isPlace && it.hasLocation }.map {
                Geofence.Builder()
                    .setRequestId(it.id.toString())
                    .setCircularRegion(it.lat, it.lng, it.radius.toFloat())
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                    .build()
            }
            val client = LocationServices.getGeofencingClient(ctx)
            client.removeGeofences(geofenceIntent(ctx))
            if (fences.isNotEmpty() && granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)) {
                val req = GeofencingRequest.Builder().setInitialTrigger(0).addGeofences(fences).build()
                client.addGeofences(req, geofenceIntent(ctx))
                    .addOnFailureListener { Store.log(ctx, "장소 등록 실패: 위치를 '항상 허용'으로 해 주세요") }
            }
        } catch (e: Exception) {
            Store.log(ctx, "장소 등록 실패: ${e.message}")
        }

        try {
            val types = routines.filter { it.trigger.isActivity }.mapNotNull { activityCodes[it.activity] }.toSet()
            val client = ActivityRecognition.getClient(ctx)
            client.removeActivityTransitionUpdates(activityIntent(ctx))
            val allowed = Build.VERSION.SDK_INT < 29 || granted(ctx, Manifest.permission.ACTIVITY_RECOGNITION)
            if (types.isNotEmpty() && allowed) {
                val transitions = types.flatMap { t ->
                    listOf(ActivityTransition.ACTIVITY_TRANSITION_ENTER, ActivityTransition.ACTIVITY_TRANSITION_EXIT).map {
                        ActivityTransition.Builder().setActivityType(t).setActivityTransition(it).build()
                    }
                }
                client.requestActivityTransitionUpdates(ActivityTransitionRequest(transitions), activityIntent(ctx))
            }
        } catch (e: Exception) {
            Store.log(ctx, "활동 감지 등록 실패: ${e.message}")
        }
    }

    fun activityName(code: Int) = activityCodes.entries.firstOrNull { it.value == code }?.key

    /** Current position for "use my location"; null without permission or a fix. */
    @SuppressLint("MissingPermission")
    fun current(ctx: Context, done: (Location?) -> Unit) {
        if (!granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION) &&
            !granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
        ) return done(null)
        LocationServices.getFusedLocationProviderClient(ctx)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { done(it) }
            .addOnFailureListener { done(null) }
    }
}

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val enter = when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> true
            Geofence.GEOFENCE_TRANSITION_EXIT -> false
            else -> return
        }
        val ids = event.triggeringGeofences.orEmpty().mapNotNull { it.requestId.toIntOrNull() }
        background(context) { app -> ids.forEach { Engine.fire(app, Event.Place(it, enter)) } }
    }
}

class ActivityReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ActivityTransitionResult.hasResult(intent)) return
        val events = ActivityTransitionResult.extractResult(intent)?.transitionEvents.orEmpty().mapNotNull { e ->
            val name = Places.activityName(e.activityType) ?: return@mapNotNull null
            Event.Activity(name, e.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER)
        }
        background(context) { app -> events.forEach { Engine.fire(app, it) } }
    }
}
