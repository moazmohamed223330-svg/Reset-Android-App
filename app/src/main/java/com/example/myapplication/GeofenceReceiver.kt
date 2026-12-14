package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

// Runs when the phone enters the radius of a task place
class GeofenceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_GEOFENCE) return

        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return

        val triggered = event.triggeringGeofences ?: return
        val tasks = TaskAlertStore.loadCache(context)

        for (geofence in triggered) {
            val task = tasks.firstOrNull { it.id == geofence.requestId } ?: continue
            if (task.done || !task.alertsEnabled) continue
            TaskNotifications.showPlaceAlert(context, task)
        }
    }

    companion object {
        const val ACTION_GEOFENCE = "com.example.myapplication.geofence.ENTER"
    }
}
