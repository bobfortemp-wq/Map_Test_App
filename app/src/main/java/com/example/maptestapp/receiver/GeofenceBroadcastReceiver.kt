package com.example.maptestapp.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent!!)
        if (geofencingEvent!!.hasError()) {
            //Handle Error
            Log.e("GEOFENCE", "Error receiving geofence event")
            return
        }
        when (geofencingEvent.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                val localIntent = Intent("Geofence Entered")
                    .setPackage(context!!.packageName).apply {
                    putExtra("locationName", "ITG")
                    putExtra("latitude", 28.658103)
                    putExtra("longitude", 77.150388)
                }
                context.sendBroadcast(localIntent)
                Log.d("GEOFENCE", "Entered GeoFencing")
            }

            Geofence.GEOFENCE_TRANSITION_EXIT ->
                Log.d("GEOFENCE", "Exited geofence!")
        }
    }
}