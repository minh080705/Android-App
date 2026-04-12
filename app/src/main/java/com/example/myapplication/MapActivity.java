package com.example.myapplication;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {
    com.google.android.gms.location.FusedLocationProviderClient client;
    com.google.android.gms.location.LocationCallback locationCallback;
    AppDatabase db;
    GoogleMap map;
    LatLng selectedLatLng;
    boolean isFirstLocation = true;
    int editingTaskId = -1;
    boolean isEditMode = false;

    EditText edtSearchLocation;
    ImageView btnSearchLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        db = AppDatabase.getInstance(this);
        client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this);

        editingTaskId = getIntent().getIntExtra("task_id", -1);
        isEditMode = getIntent().getBooleanExtra("is_edit", false);

        edtSearchLocation = findViewById(R.id.edtSearchLocation);
        btnSearchLocation = findViewById(R.id.btnSearchLocation);
        btnSearchLocation.setOnClickListener(v -> searchLocation());
        edtSearchLocation.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchLocation();
                return true;
            }
            return false;
        });

        locationCallback = new com.google.android.gms.location.LocationCallback() {
            @Override
            public void onLocationResult(com.google.android.gms.location.LocationResult result) {
                if (result == null || map == null) return;
                android.location.Location location = result.getLastLocation();
                LatLng current = new LatLng(location.getLatitude(), location.getLongitude());

                if (isFirstLocation) {
                    if (isEditMode) {
                        new Thread(() -> {
                            Task task = db.taskDao().getTaskById(editingTaskId);
                            if (task != null && task.latitude != null) {
                                runOnUiThread(() -> {
                                    LatLng taskPos = new LatLng(task.latitude, task.longitude);
                                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(taskPos, 16));
                                    selectedLatLng = taskPos;
                                    updateMarker(taskPos, "Vị trí hiện tại");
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
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        findViewById(R.id.btnSelect).setOnClickListener(v -> {
            if (selectedLatLng == null) {
                Toast.makeText(this, "Vui lòng chọn một điểm", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent();
            intent.putExtra("lat", selectedLatLng.latitude);
            intent.putExtra("lng", selectedLatLng.longitude);
            intent.putExtra("task_id", editingTaskId);
            setResult(RESULT_OK, intent);
            finish();
        });
    }
    private void searchLocation() {
        String query = edtSearchLocation.getText().toString().trim();
        if (query.isEmpty()) return;
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(edtSearchLocation.getWindowToken(), 0);

        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocationName(query, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                LatLng target = new LatLng(address.getLatitude(), address.getLongitude());

                selectedLatLng = target;
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 16));
                updateMarker(target, address.getAddressLine(0));
            } else {
                Toast.makeText(this, "Không tìm thấy địa điểm này", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Lỗi kết nối mạng", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateMarker(LatLng latLng, String title) {
        if (map == null) return;
        map.clear();
        showTasks();
        map.addMarker(new MarkerOptions()
                .position(latLng)
                .title(title)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
    }

    private void showTasks() {
        new Thread(() -> {
            List<Task> tasks = db.taskDao().getAllTasks();
            runOnUiThread(() -> {
                if (map == null) return;
                for (Task task : tasks) {
                    if (task.latitude != null && task.longitude != null && task.id != editingTaskId) {
                        map.addMarker(new MarkerOptions()
                                .position(new LatLng(task.latitude, task.longitude))
                                .title(task.title)
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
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
                .setPriority(com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY);

        client.requestLocationUpdates(request, locationCallback, null);

        map.setOnMapClickListener(latLng -> {
            selectedLatLng = latLng;
            updateMarker(latLng, "Vị trí đã chọn");
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (client != null) client.removeLocationUpdates(locationCallback);
    }
}