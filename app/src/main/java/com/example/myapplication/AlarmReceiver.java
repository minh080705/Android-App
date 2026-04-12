package com.example.myapplication;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import java.util.Calendar;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int taskId = intent.getIntExtra("task_id", -1);
        if (taskId == -1) return;

        final PendingResult pendingResult = goAsync();
        new Thread(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(context);
                Task task = db.taskDao().getTaskById(taskId);

                if (task != null) {
                    FusedLocationProviderClient fusedClient = LocationServices.getFusedLocationProviderClient(context);
                    try {
                        fusedClient.getLastLocation().addOnSuccessListener(location -> {
                            boolean isAtLocation = false;

                            if (location != null && task.latitude != null && task.longitude != null) {
                                float[] results = new float[1];
                                Location.distanceBetween(
                                        location.getLatitude(), location.getLongitude(),
                                        task.latitude, task.longitude, results);
                                if (results[0] <= (task.radius != null ? task.radius : 50f)) {
                                    isAtLocation = true;
                                }
                            }
                            if (isAtLocation) {
                                NotificationUtils.showNotification(context, "Đã đến giờ và bạn đang ở: " + task.title);
                            } else {
                                NotificationUtils.showMapNotification(context, "Đã đến giờ! Hãy di chuyển đến: " + task.title, task.id);
                            }

                            if (task.repeatMode != null && !task.repeatMode.equals("none")) {
                                Calendar cal = Calendar.getInstance();
                                cal.setTimeInMillis(task.reminderTime);

                                if (task.repeatMode.equals("daily")) cal.add(Calendar.DAY_OF_YEAR, 1);
                                else if (task.repeatMode.equals("weekly")) cal.add(Calendar.WEEK_OF_YEAR, 1);

                                task.reminderTime = cal.getTimeInMillis();
                                db.taskDao().update(task);
                                android.app.AlarmManager alarmManager = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                                Intent newIntent = new Intent(context, AlarmReceiver.class);
                                newIntent.putExtra("task_id", task.id);
                                android.app.PendingIntent pendingIntent = android.app.PendingIntent.getBroadcast(
                                        context, task.id, newIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);

                                if (alarmManager != null) {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        if (alarmManager.canScheduleExactAlarms()) alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                                        else alarmManager.set(android.app.AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                                    } else {
                                        alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                                    }
                                }
                            } else {
                            if (isAtLocation) {
                                    db.taskDao().delete(task);
                                    LocationServices.getGeofencingClient(context)
                                            .removeGeofences(java.util.Collections.singletonList(String.valueOf(task.id)));
                                }
                            }
                        });
                    } catch (SecurityException e) {
                        e.printStackTrace();
                    }
                }
            } finally {
                pendingResult.finish();
            }
        }).start();
    }
}