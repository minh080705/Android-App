package com.example.myapplication;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.LocationServices;
import java.util.List;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            new Thread(() -> {
                AppDatabase db = AppDatabase.getInstance(context);
                List<Task> tasks = db.taskDao().getAllTasks();
                GeofencingClient client = LocationServices.getGeofencingClient(context);
                GeofenceHelper helper = new GeofenceHelper(context);

                for (Task task : tasks) {
                    if (task.reminderTime != null && task.reminderTime > System.currentTimeMillis()) {
                        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                        Intent alarmIntent = new Intent(context, AlarmReceiver.class);
                        alarmIntent.putExtra("task_id", task.id);
                        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                                context, task.id, alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                        if (alarmManager != null) {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                if (alarmManager.canScheduleExactAlarms()) alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                                else alarmManager.set(AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                            } else {
                                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                            }
                        }
                    }

                    if (task.latitude != null && task.longitude != null) {
                        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            try {
                                client.addGeofences(helper.getGeofencingRequest(helper.createGeofence(task)), helper.getPendingIntent());
                            } catch (SecurityException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }

                Intent serviceIntent = new Intent(context, LocationService.class);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }
            }).start();
        }
    }
}