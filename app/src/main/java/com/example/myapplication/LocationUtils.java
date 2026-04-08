package com.example.myapplication;

import android.content.Context;
import android.location.Location;

public class LocationUtils {

    public static float distance(double lat1, double lon1,
                                 double lat2, double lon2) {

        float[] result = new float[1];
        Location.distanceBetween(lat1, lon1, lat2, lon2, result);
        return result[0];
    }

    public static Location getCurrentLocation(Context context) {
        Location location = new Location("");
        location.setLatitude(21.0285);
        location.setLongitude(105.8542);
        return location;
    }
}
