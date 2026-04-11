package com.example.myapplication;

import static com.google.android.gms.location.GeofencingRequest.INITIAL_TRIGGER_ENTER;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingRequest;

public class GeofenceHelper {
    private Context context;

    public GeofenceHelper(Context context) {
        this.context = context;
    }

    public Geofence createGeofence(Task task) {
        return new Geofence.Builder()
                .setRequestId(String.valueOf(task.id))
                .setCircularRegion(task.latitude, task.longitude, task.radius != null ? task.radius : 50f)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .setNotificationResponsiveness(1000)
                .build();
    }

    public GeofencingRequest getGeofencingRequest(Geofence geofence) {
        return new GeofencingRequest.Builder()
                .setInitialTrigger(INITIAL_TRIGGER_ENTER)
                .addGeofence(geofence)
                .build();
    }

    public PendingIntent getPendingIntent() {
        Intent intent = new Intent(context, GeofenceReceiver.class);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    }
}