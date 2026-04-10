package com.example.myapplication;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

public class GeofenceReceiver extends BroadcastReceiver {


    @Override
    public void onReceive(Context context, Intent intent) {
        android.util.Log.d("GEOFENCE", "ENTER TRIGGER");

        GeofencingEvent event = GeofencingEvent.fromIntent(intent);

        if (event.hasError()) return;

        if (event.getGeofenceTransition() == Geofence.GEOFENCE_TRANSITION_ENTER) {
            android.util.Log.d("GEOFENCE", "ENTER TRIGGER");

            for (Geofence geofence : event.getTriggeringGeofences()) {

                String id = geofence.getRequestId();

                AppDatabase db = AppDatabase.getInstance(context);
                Task task = null;

                for (Task t : db.taskDao().getAllTasks()) {
                    if (String.valueOf(t.id).equals(id)) {
                        task = t;
                        break;
                    }
                }

                if (task != null) {
                    NotificationUtils.showNotification(context, task.title);
                }
            }
        }
    }
}

