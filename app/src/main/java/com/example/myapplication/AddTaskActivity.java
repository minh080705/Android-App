package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.Calendar;
import java.util.Collections;

public class AddTaskActivity extends AppCompatActivity implements OnMapReadyCallback {
    Long selectedTimestamp = null;
    private com.google.android.gms.location.FusedLocationProviderClient fusedClient;

    EditText edtTitle, edtDesc;

    Spinner spinner;
    Spinner spinnerRepeat;
    Button btnDelete;
    Double lat = null, lng = null;

    private boolean isEditMode = false;
    private int editTaskId = -1;
    private GoogleMap miniMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add);

        fusedClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this);

        askPermissions();

        edtTitle = findViewById(R.id.edtTitle);
        edtDesc = findViewById(R.id.edtDesc);

        spinner = findViewById(R.id.spinnerType);
        btnDelete = findViewById(R.id.btnDelete);
        spinnerRepeat = findViewById(R.id.spinnerRepeat);
        String[] repeatOptions = {"Chỉ một lần", "Hằng ngày", "Hằng tuần"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, repeatOptions);
        spinnerRepeat.setAdapter(adapter);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.miniMap);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        findViewById(R.id.btnMapOverlay).setOnClickListener(v -> {
            Intent intent = new Intent(this, MapActivity.class);
            if (isEditMode) {
                intent.putExtra("task_id", editTaskId);
                intent.putExtra("is_edit", true);
            }
            startActivityForResult(intent, 100);
        });

        findViewById(R.id.btnPickTime).setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            if (selectedTimestamp != null) {
                calendar.setTimeInMillis(selectedTimestamp);
            }
            new android.app.TimePickerDialog(this, (view, hourOfDay, minute) -> {
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                calendar.set(Calendar.MINUTE, minute);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                }

                selectedTimestamp = calendar.getTimeInMillis();
                String dateStr = String.format("%02d/%02d", calendar.get(Calendar.DAY_OF_MONTH), calendar.get(Calendar.MONTH) + 1);
                ((TextView) findViewById(R.id.txtSelectedTime)).setText(
                        String.format("Nhắc: %s lúc %02d:%02d", dateStr, hourOfDay, minute));

            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
        });

        isEditMode = getIntent().getBooleanExtra("is_edit", false);
        if (isEditMode) {
            editTaskId = getIntent().getIntExtra("task_id", -1);
            btnDelete.setVisibility(android.view.View.VISIBLE);
            loadTaskData();

            btnDelete.setOnClickListener(v -> deleteCurrentTask());
        }

        findViewById(R.id.btnSave).setOnClickListener(v -> saveTask());
    }

    private void askPermissions() {
        java.util.List<String> permissions = new java.util.ArrayList<>();
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permissions.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                permissions.add(android.Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (!permissions.isEmpty()) {
            requestPermissions(permissions.toArray(new String[0]), 100);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                if (miniMap != null) {
                    onMapReady(miniMap);
                }

                if (android.os.Build.VERSION.SDK_INT >= 29 &&
                        checkSelfPermission(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{android.Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 101);
                }
            }
        }
    }

    private void loadTaskData() {
        new Thread(() -> {
            Task task = AppDatabase.getInstance(this).taskDao().getTaskById(editTaskId);
            if (task != null) {
                runOnUiThread(() -> {
                    edtTitle.setText(task.title);
                    edtDesc.setText(task.description);
                    lat = task.latitude;
                    lng = task.longitude;
                    selectedTimestamp = task.reminderTime;
                    if (task.repeatMode != null) {
                        if (task.repeatMode.equals("daily")) spinnerRepeat.setSelection(1);
                        else if (task.repeatMode.equals("weekly")) spinnerRepeat.setSelection(2);
                        else spinnerRepeat.setSelection(0);
                    }

                    if (selectedTimestamp != null) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(selectedTimestamp);
                        ((TextView) findViewById(R.id.txtSelectedTime)).setText(
                                String.format("Nhắc sau: %02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)));
                    }
                    updateMiniMap();
                });
            }
        }).start();
    }

    private void saveTask() {
        if (lat == null || lng == null) {
            Toast.makeText(this, "Chưa chọn vị trí trên bản đồ", Toast.LENGTH_SHORT).show();
            return;
        }
        if (edtTitle.getText().toString().isEmpty()) {
            Toast.makeText(this, "Nhập tiêu đề", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = spinner.getSelectedItem() != null ? spinner.getSelectedItem().toString() : "normal";

        Task task = new Task(edtTitle.getText().toString(), edtDesc.getText().toString(), type, lat, lng, 50f, null, selectedTimestamp);
        int repeatPos = spinnerRepeat.getSelectedItemPosition();
        if (repeatPos == 1) task.repeatMode = "daily";
        else if (repeatPos == 2) task.repeatMode = "weekly";
        else task.repeatMode = "none";
        if (isEditMode) task.id = editTaskId;

        new Thread(() -> {
            if (isEditMode) {
                AppDatabase.getInstance(this).taskDao().update(task);
            } else {
                long id = AppDatabase.getInstance(this).taskDao().insert(task);
                task.id = (int) id;
            }

            if (task.reminderTime != null) {
                setAlarm(this, task);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, isEditMode ? "Đã cập nhật!" : "Đã lưu!", Toast.LENGTH_SHORT).show();
                finish();
            });
            runOnUiThread(() -> addGeofence(task));
        }).start();
    }

    private void deleteCurrentTask() {
        new Thread(() -> {
            Task task = AppDatabase.getInstance(this).taskDao().getTaskById(editTaskId);
            if (task != null) {
                AppDatabase.getInstance(this).taskDao().delete(task);
                com.google.android.gms.location.LocationServices.getGeofencingClient(this)
                        .removeGeofences(Collections.singletonList(String.valueOf(task.id)));
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Đã xóa nhắc nhở", Toast.LENGTH_SHORT).show();
                finish();
            });
        }).start();
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        miniMap = googleMap;
        miniMap.getUiSettings().setAllGesturesEnabled(false);

        if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            miniMap.setMyLocationEnabled(true);

            if (isEditMode && lat != null && lng != null) {
                updateMiniMap();
            } else {
                try {
                    fusedClient.getLastLocation().addOnSuccessListener(location -> {
                        if (location != null && miniMap != null) {
                            LatLng currentPos = new LatLng(location.getLatitude(), location.getLongitude());
                            miniMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentPos, 15));
                        }
                    });
                } catch (SecurityException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void updateMiniMap() {
        if (miniMap != null && lat != null && lng != null) {
            LatLng pos = new LatLng(lat, lng);
            miniMap.clear();
            miniMap.addMarker(new MarkerOptions().position(pos));
            miniMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 15));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            lat = data.getDoubleExtra("lat", 0);
            lng = data.getDoubleExtra("lng", 0);
            updateMiniMap();
        }
    }

    private void addGeofence(Task task) {
        com.google.android.gms.location.GeofencingClient client = com.google.android.gms.location.LocationServices.getGeofencingClient(this);
        GeofenceHelper helper = new GeofenceHelper(this);
        Geofence geofence = helper.createGeofence(task);
        GeofencingRequest request = helper.getGeofencingRequest(geofence);

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            client.addGeofences(request, helper.getPendingIntent())
                    .addOnFailureListener(e -> android.util.Log.e("GEOFENCE_ERROR", e.getMessage()));
        }
    }

    private void setAlarm(Context context, Task task) {
        android.app.AlarmManager alarmManager = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("task_id", task.id);
        android.app.PendingIntent pendingIntent = android.app.PendingIntent.getBroadcast(
                context, task.id, intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);

        if (alarmManager != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
                else alarmManager.set(android.app.AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, task.reminderTime, pendingIntent);
            }
        }
    }
}