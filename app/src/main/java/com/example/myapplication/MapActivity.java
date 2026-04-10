package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    GoogleMap map;
    LatLng selectedLatLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.  onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        map.setOnMapClickListener(latLng -> {
            selectedLatLng = latLng;
            map.clear();
            map.addMarker(new MarkerOptions().position(latLng));
        });

        findViewById(R.id.btnSelect).setOnClickListener(v -> {
            if (selectedLatLng == null) {
                Toast.makeText(this, "Chọn vị trí", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent();
            intent.putExtra("lat", selectedLatLng.latitude);
            intent.putExtra("lng", selectedLatLng.longitude);
            setResult(RESULT_OK, intent);
            finish();
        });

    }
}
