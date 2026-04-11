package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import java.util.List;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {
    com.google.android.gms.location.FusedLocationProviderClient client;
    com.google.android.gms.location.LocationCallback locationCallback;
    AppDatabase db;
    GoogleMap map;
    LatLng selectedLatLng;
    boolean isFirstLocation = true;
    int editingTaskId = -1;
    boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Phải để super lên đầu tiên
        setContentView(R.layout.activity_map);

        // Khởi tạo database và client sau super.onCreate
        db = AppDatabase.getInstance(this);
        client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this);

        // Nhận dữ liệu sửa
        editingTaskId = getIntent().getIntExtra("task_id", -1);
        isEditMode = getIntent().getBooleanExtra("is_edit", false);

        locationCallback = new com.google.android.gms.location.LocationCallback() {
            @Override
            public void onLocationResult(com.google.android.gms.location.LocationResult result) {
                if (result == null || map == null) return;
                android.location.Location location = result.getLastLocation();
                LatLng current = new LatLng(location.getLatitude(), location.getLongitude());

                if (isFirstLocation) {
                    // Nếu là chế độ sửa, ưu tiên bay tới vị trí của Task đó
                    if (isEditMode) {
                        new Thread(() -> {
                            Task task = db.taskDao().getTaskById(editingTaskId);
                            if (task != null && task.latitude != null) {
                                runOnUiThread(() -> {
                                    LatLng taskPos = new LatLng(task.latitude, task.longitude);
                                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(taskPos, 16));
                                    selectedLatLng = taskPos;
                                    updateMarker(taskPos, "Vị trí hiện tại của Task");
                                });
                            }
                        }).start();
                    } else {
                        map.moveCamera(CameraUpdateFactory.newLatLngZoom(current, 16));
                    }
                    isFirstLocation = false;
                }
            }
        };

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);

        findViewById(R.id.btnSelect).setOnClickListener(v -> {
            if (selectedLatLng == null) {
                Toast.makeText(this, "Vui lòng chọn một điểm trên bản đồ", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent();
            intent.putExtra("lat", selectedLatLng.latitude);
            intent.putExtra("lng", selectedLatLng.longitude);
            intent.putExtra("task_id", editingTaskId); // Gửi lại ID để MainActivity nhận diện
            setResult(RESULT_OK, intent);
            finish();
        });
    }

    private void updateMarker(LatLng latLng, String title) {
        map.clear(); // Xóa hết để vẽ lại

        // 1. Vẽ lại các task cũ đã có trong DB
        showTasks();

        // 2. Vẽ cái Marker mới đang chọn (Màu xanh Azure cho nổi bật)
        map.addMarker(new MarkerOptions()
                .position(latLng)
                .title(title)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
    }

    private void showTasks() {
        new Thread(() -> {
            // Lấy tất cả task từ Database
            List<Task> tasks = db.taskDao().getAllTasks();

            runOnUiThread(() -> {
                for (Task task : tasks) {
                    // Kiểm tra nếu task có tọa độ và không phải là task đang chỉnh sửa
                    if (task.latitude != null && task.longitude != null && task.id != editingTaskId) {

                        LatLng pos = new LatLng(task.latitude, task.longitude);

                        // Thêm Marker cho các task cũ
                        map.addMarker(new MarkerOptions()
                                .position(pos)
                                .title(task.title)
                                .snippet(task.description) // Hiện thêm mô tả ngắn
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))); // Màu đỏ cho task cũ
                    }
                }
            });
        }).start();
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        showTasks();
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            map.setMyLocationEnabled(true);
        }

        com.google.android.gms.location.LocationRequest request = com.google.android.gms.location.LocationRequest.create()
                .setInterval(5000)
                .setFastestInterval(2000)
                .setPriority(com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY);

        client.requestLocationUpdates(request, locationCallback, null);

        map.setOnMapClickListener(latLng -> {
            selectedLatLng = latLng;
            updateMarker(latLng, "Vị trí mới chọn");
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (client != null) client.removeLocationUpdates(locationCallback);
    }
}