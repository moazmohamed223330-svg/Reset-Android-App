package com.example.myapplication

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

// Registering geofences: when the phone enters a task place radius an alert fires once
object GeofenceManager {

    fun hasFineLocation(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocation(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 29) return hasFineLocation(context)
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Called after any task change or when permissions change
    fun sync(context: Context, tasks: List<PlannerTask>) {
        if (!hasFineLocation(context) || !hasBackgroundLocation(context)) return

        val client = LocationServices.getGeofencingClient(context)
        val pending = pendingIntent(context)
        val fences = buildFences(tasks)

        client.removeGeofences(pending).addOnCompleteListener {
            if (fences.isEmpty()) return@addOnCompleteListener
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(fences)
                .build()
            try {
                client.addGeofences(request, pending)
            } catch (e: SecurityException) {
                // The permission was revoked midway
            }
        }
    }

    fun clear(context: Context) {
        try {
            LocationServices.getGeofencingClient(context).removeGeofences(pendingIntent(context))
        } catch (e: SecurityException) {
            // No permission, nothing registered anyway
        }
    }

    private fun buildFences(tasks: List<PlannerTask>): List<Geofence> {
        val list = mutableListOf<Geofence>()
        for (task in tasks) {
            if (task.id.isEmpty() || task.done || !task.alertsEnabled) continue
            if (task.lat == 0.0 && task.lng == 0.0) continue
            list.add(
                Geofence.Builder()
                    .setRequestId(task.id)
                    .setCircularRegion(
                        task.lat,
                        task.lng,
                        task.radiusMeters.toFloat().coerceIn(100f, 2000f)
                    )
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                    .build()
            )
        }
        return list.take(90)
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GeofenceReceiver::class.java)
            .setAction(GeofenceReceiver.ACTION_GEOFENCE)
        return PendingIntent.getBroadcast(
            context,
            9101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
