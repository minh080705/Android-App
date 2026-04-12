package com.example.myapplication;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingEvent;
import com.google.android.gms.location.LocationServices;
import java.util.Collections;

public class GeofenceReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        GeofencingEvent event = GeofencingEvent.fromIntent(intent);

        if (event == null || event.hasError()) return;

        if (event.getGeofenceTransition() == Geofence.GEOFENCE_TRANSITION_ENTER) {

            final PendingResult pendingResult = goAsync();

            new Thread(() -> {
                try {
                    AppDatabase db = AppDatabase.getInstance(context);
                    GeofencingClient client = LocationServices.getGeofencingClient(context);

                    for (Geofence geofence : event.getTriggeringGeofences()) {
                        try {
                            String requestId = geofence.getRequestId();
                            int taskId = Integer.parseInt(requestId);
                            Task task = db.taskDao().getTaskById(taskId);

                            if (task != null) {
                                long currentTime = System.currentTimeMillis();

                                if (task.reminderTime == null || currentTime >= task.reminderTime) {
                                    NotificationUtils.showNotification(context, "Đã đến: " + task.title);
                                    if (task.repeatMode == null || task.repeatMode.equals("none")) {
                                        client.removeGeofences(Collections.singletonList(requestId));
                                        db.taskDao().delete(task);
                                    }
                                } else {
                                }
                            }
                        } catch (NumberFormatException e) {
                            e.printStackTrace();
                        }
                    }
                } finally {
                    pendingResult.finish();
                }
            }).start();
        }
    }
}