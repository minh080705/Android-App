package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingRequest;

public class AddTaskActivity extends AppCompatActivity {
    private com.google.android.gms.location.FusedLocationProviderClient fusedClient;

    EditText edtTitle, edtDesc;
    Spinner spinner;

    Double lat = null, lng = null;
    private void askPermissions() {

        java.util.List<String> permissions = new java.util.ArrayList<>();

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permissions.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        }

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                permissions.add(android.Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (!permissions.isEmpty()) {
            requestPermissions(permissions.toArray(new String[0]), 100);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        fusedClient = com.google.android.gms.location.LocationServices
                .getFusedLocationProviderClient(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add);

        askPermissions();

        edtTitle = findViewById(R.id.edtTitle);
        edtDesc = findViewById(R.id.edtDesc);
        spinner = findViewById(R.id.spinnerType);

        findViewById(R.id.btnMap).setOnClickListener(v -> {
            startActivityForResult(new Intent(this, MapActivity.class), 100);
        });

        findViewById(R.id.btnSave).setOnClickListener(v -> saveTask());
    }

    private void addGeofence(Task task) {
        com.google.android.gms.location.GeofencingClient client =
                com.google.android.gms.location.LocationServices.getGeofencingClient(this);

        GeofenceHelper helper = new GeofenceHelper(this);

        com.google.android.gms.location.Geofence geofence = helper.createGeofence(task);
        com.google.android.gms.location.GeofencingRequest request = helper.getGeofencingRequest(geofence);

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {

            client.addGeofences(request, helper.getPendingIntent())
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Thêm nhắc nhở vị trí thành công!", Toast.LENGTH_SHORT).show();

                        android.location.LocationManager lm =
                                (android.location.LocationManager) getSystemService(LOCATION_SERVICE);

                        if (lm != null) {
                            lm.requestLocationUpdates(
                                    android.location.LocationManager.GPS_PROVIDER,
                                    1000,
                                    1,
                                    new android.location.LocationListener() {
                                        @Override
                                        public void onLocationChanged(android.location.Location location) {
                                            lm.removeUpdates(this);
                                        }
                                    }
                            );
                        }
                    })
                    .addOnFailureListener(e -> {
                        android.util.Log.e("GEOFENCE_ERROR", e.getMessage());
                    });
        }
    }

    private void saveTask() {
        if (lat == null || lng == null) {
            Toast.makeText(this, "Chưa chọn vị trí", Toast.LENGTH_SHORT).show();
            return;
        }
        if (edtTitle.getText().toString().isEmpty()) {
            Toast.makeText(this, "Nhập tiêu đề", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = spinner.getSelectedItem() != null
                ? spinner.getSelectedItem().toString()
                : "normal";

        if (type.equals("location") && lat == null) {
            Toast.makeText(this, "Chọn vị trí trên map", Toast.LENGTH_SHORT).show();
            return;
        }

        Task task = new Task(
                edtTitle.getText().toString(),
                edtDesc.getText().toString(),
                type,
                lat, lng,
                50f,
                null
        );

        new Thread(() -> {

            long id = AppDatabase.getInstance(this).taskDao().insert(task);
            task.id = (int) id;

            runOnUiThread(() -> {
                NotificationUtils.showNotification(this, "Đã thêm task mới");
                finish();
            });
            runOnUiThread(() -> addGeofence(task));
        }).start();

    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 100) {

            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {

                if (android.os.Build.VERSION.SDK_INT >= 29 &&
                        checkSelfPermission(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                                != android.content.pm.PackageManager.PERMISSION_GRANTED) {

                    requestPermissions(new String[]{
                            android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    }, 101);
                }
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            lat = data.getDoubleExtra("lat", 0);
            lng = data.getDoubleExtra("lng", 0);
        }
    }
}