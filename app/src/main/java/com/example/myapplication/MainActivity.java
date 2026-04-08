package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.List;
import java.util.concurrent.TimeUnit;


public class MainActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    AppDatabase db;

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

        startWorker();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }
    private void loadTasks() {
        List<Task> tasks = db.taskDao().getAllTasks();

        TaskAdapter adapter = new TaskAdapter(tasks);
        recyclerView.setAdapter(adapter);
    }

    private void startWorker() {
        PeriodicWorkRequest work =
                new PeriodicWorkRequest.Builder(LocationWorker.class,
                        15, TimeUnit.MINUTES)
                        .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "location_worker",
                ExistingPeriodicWorkPolicy.KEEP,
                work
        );
    }
}
