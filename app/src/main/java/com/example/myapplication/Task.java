package com.example.myapplication;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks")
public class Task {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public String description;
    public String type;

    public Double latitude;
    public Double longitude;
    public Float radius;

    public String routePoints;

    public boolean isNotified;
    
    public long createdAt;
    public long scheduledTime;

    public Task() {}

    public Task(String title, String description, String type,
                Double latitude, Double longitude,
                Float radius, String routePoints, long scheduledTime) {

        this.title = title;
        this.description = description;
        this.type = type;
        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;
        this.routePoints = routePoints;
        this.isNotified = false;
        this.createdAt = System.currentTimeMillis();
        this.scheduledTime = scheduledTime;
    }
}
