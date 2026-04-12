package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    AppDatabase db;
    private android.media.MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = AppDatabase.getInstance(this);
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btnAdd).setOnClickListener(v -> {
            startActivity(new Intent(this, AddTaskActivity.class));
        });

        Intent serviceIntent = new Intent(this, LocationService.class);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        mediaPlayer = android.media.MediaPlayer.create(this, R.raw.nhac_nen2);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(true);
            mediaPlayer.start();
        }

        ItemTouchHelper.SimpleCallback simpleItemTouchCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                TaskAdapter adapter = (TaskAdapter) recyclerView.getAdapter();
                if (adapter != null) {
                    Task task = adapter.list.get(position);
                    deleteTask(MainActivity.this, task);
                }
            }

            @Override
            public void onChildDraw(@NonNull android.graphics.Canvas c, @NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {

                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    android.view.View itemView = viewHolder.itemView;
                    android.graphics.Paint p = new android.graphics.Paint();

                    // Vẽ nền đỏ
                    p.setColor(android.graphics.Color.parseColor("#D32F2F"));
                    android.graphics.RectF background = new android.graphics.RectF(
                            (float) itemView.getRight() + dX, (float) itemView.getTop() + 30,
                            (float) itemView.getRight(), (float) itemView.getBottom() - 30);
                    c.drawRoundRect(background, 40, 40, p);

                    // Vẽ icon thùng rác (sử dụng icon hệ thống có sẵn)
                    android.graphics.drawable.Drawable icon = androidx.core.content.ContextCompat.getDrawable(MainActivity.this, android.R.drawable.ic_menu_delete);
                    if (icon != null) {
                        int itemHeight = itemView.getBottom() - itemView.getTop();
                        int intrinsicWidth = icon.getIntrinsicWidth();
                        int intrinsicHeight = icon.getIntrinsicHeight();

                        int iconTop = itemView.getTop() + (itemHeight - intrinsicHeight) / 2;
                        int iconMargin = (itemHeight - intrinsicHeight) / 2;
                        int iconLeft = itemView.getRight() - iconMargin - intrinsicWidth;
                        int iconRight = itemView.getRight() - iconMargin;
                        int iconBottom = iconTop + intrinsicHeight;

                        icon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
                        icon.setTint(android.graphics.Color.WHITE);
                        icon.draw(c);
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }
        };

        new ItemTouchHelper(simpleItemTouchCallback).attachToRecyclerView(recyclerView);

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(simpleItemTouchCallback);
        itemTouchHelper.attachToRecyclerView(recyclerView);
    }


    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    private void loadTasks() {
        new Thread(() -> {
            List<Task> tasks = db.taskDao().getAllTasks();
            runOnUiThread(() -> {
                TaskAdapter adapter = (TaskAdapter) recyclerView.getAdapter();
                if (adapter == null) {
                    adapter = new TaskAdapter(tasks, task -> {
                        Intent intent = new Intent(MainActivity.this, AddTaskActivity.class);
                        intent.putExtra("task_id", task.id);
                        startActivity(intent);
                    });
                    recyclerView.setAdapter(adapter);
                } else {
                    adapter.list = tasks;
                    adapter.notifyDataSetChanged();
                }
                requestLocation();
            });
        }).start();
    }

    private void requestLocation() {
        if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)
                .getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        TaskAdapter adapter = (TaskAdapter) recyclerView.getAdapter();
                        if (adapter != null) {
                            adapter.setCurrentLocation(location);
                        }
                    }
                });
    }

    public void deleteTask(Context context, Task task) {
        new Thread(() -> {
            db.taskDao().delete(task);
            com.google.android.gms.location.GeofencingClient client =
                    com.google.android.gms.location.LocationServices.getGeofencingClient(context);
            client.removeGeofences(java.util.Collections.singletonList(String.valueOf(task.id)));
            runOnUiThread(() -> loadTasks());
        }).start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 999 && resultCode == RESULT_OK && data != null) {
            double lat = data.getDoubleExtra("lat", 0);
            double lng = data.getDoubleExtra("lng", 0);
            int taskId = data.getIntExtra("task_id", -1);

            if (taskId != -1) {
                updateTaskLocation(taskId, lat, lng);
            }
        }
    }

    private void updateTaskLocation(int id, double lat, double lng) {
        new Thread(() -> {
            Task task = db.taskDao().getTaskById(id);
            if (task != null) {
                com.google.android.gms.location.GeofencingClient client =
                        com.google.android.gms.location.LocationServices.getGeofencingClient(this);

                client.removeGeofences(java.util.Collections.singletonList(String.valueOf(task.id)));

                task.latitude = lat;
                task.longitude = lng;
                db.taskDao().update(task);

                GeofenceHelper helper = new GeofenceHelper(this);
                com.google.android.gms.location.Geofence geofence = helper.createGeofence(task);
                com.google.android.gms.location.GeofencingRequest request = helper.getGeofencingRequest(geofence);
                android.app.PendingIntent pendingIntent = helper.getPendingIntent();

                try {
                    client.addGeofences(request, pendingIntent);
                } catch (SecurityException e) {
                    e.printStackTrace();
                }

                runOnUiThread(() -> {
                    loadTasks();
                    Toast.makeText(this, "Đã cập nhật vị trí!", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}