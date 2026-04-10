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
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add);

        askPermissions(); //ask for permission//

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
                com.google.android.gms.location.LocationServices
                        .getGeofencingClient(this);

        Geofence geofence = GeofenceHelper.createGeofence(task);
        GeofencingRequest request = GeofenceHelper.createRequest(geofence);

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {

            client.addGeofences(request,
                            GeofenceHelper.getPendingIntent(this))
                    .addOnSuccessListener(aVoid ->
                            Toast.makeText(this, "Thêm geofence OK", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    private void saveTask() {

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
                200f,
                null
        );

        new Thread(() -> {

            long id = AppDatabase.getInstance(this).taskDao().insert(task);
            task.id = (int) id; // 👈 QUAN TRỌNG

            runOnUiThread(() -> {
                NotificationUtils.showNotification(this, "Đã thêm task mới");
                finish();
            });

            // 👉 ADD GEOFENCE SAU KHI CÓ ID
            runOnUiThread(() -> addGeofence(task));
        }).start();

        com.google.android.gms.location.GeofencingClient client =
                com.google.android.gms.location.LocationServices
                        .getGeofencingClient(this);

        Geofence geofence = GeofenceHelper.createGeofence(task);

        GeofencingRequest request =
                GeofenceHelper.createRequest(geofence);

        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {

            client.addGeofences(request,
                            GeofenceHelper.getPendingIntent(this))
                    .addOnSuccessListener(aVoid ->
                            Toast.makeText(this, "Thêm geofence thành công", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Lỗi geofence: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }

    }
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 100) {
            if (grantResults.length > 0 &&
                    grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {

                NotificationUtils.showNotification(this, "Đã thêm task mới");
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
