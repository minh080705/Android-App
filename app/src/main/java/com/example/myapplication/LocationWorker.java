package com.example.myapplication;

import android.content.Context;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;

public class LocationWorker extends Worker {

    public LocationWorker(@NonNull Context context,
                          @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        List<Task> tasks = db.taskDao().getAllTasks();

        Location current = LocationUtils.getCurrentLocation(getApplicationContext());

        if (current == null) return Result.success();

        for (Task task : tasks) {

            if ("location".equals(task.type)
                    && task.latitude != null
                    && task.longitude != null) {

                float distance = LocationUtils.distance(
                        current.getLatitude(),
                        current.getLongitude(),
                        task.latitude,
                        task.longitude
                );

                if (distance < (task.radius != null ? task.radius : 200)) {

                    if (!task.isNotified) {

                        NotificationUtils.showNotification(
                                getApplicationContext(),
                                task.title
                        );

                        task.isNotified = true;
                        db.taskDao().update(task);
                    }
                } else {
                    task.isNotified = false;
                    db.taskDao().update(task);
                }
            }
        }

        return Result.success();
    }
}
