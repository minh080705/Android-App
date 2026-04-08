package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AddTaskActivity extends AppCompatActivity {

    EditText edtTitle, edtDesc;
    Spinner spinner;

    Double lat = null, lng = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add);

        edtTitle = findViewById(R.id.edtTitle);
        edtDesc = findViewById(R.id.edtDesc);
        spinner = findViewById(R.id.spinnerType);

        findViewById(R.id.btnMap).setOnClickListener(v -> {
            startActivityForResult(new Intent(this, MapActivity.class), 100);
        });

        findViewById(R.id.btnSave).setOnClickListener(v -> saveTask());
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
            AppDatabase.getInstance(this).taskDao().insert(task);
            runOnUiThread(this::finish);
        }).start();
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
