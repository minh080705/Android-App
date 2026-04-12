package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public interface OnItemClickListener {
        void onItemClick(Task task);
    }

    private OnItemClickListener listener;
    List<Task> list;
    private android.location.Location currentLocation;

    public TaskAdapter(List<Task> list, OnItemClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    public void setCurrentLocation(android.location.Location location) {
        this.currentLocation = location;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view, listener, list);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = list.get(position);
        holder.txtTitle.setText(task.title);
        holder.txtDesc.setText(task.description);
        if (task.latitude != null && task.longitude != null) {
            holder.txtLocation.setText(String.format(Locale.getDefault(), "Vị trí: %.4f, %.4f", task.latitude, task.longitude));
            holder.txtLocation.setVisibility(View.VISIBLE);
        } else {
            holder.txtLocation.setVisibility(View.GONE);
        }
        
        holder.txtCreatedAt.setText("Tạo: " + dateFormat.format(new Date(task.createdAt)));
        if (task.scheduledTime > 0) {
            holder.txtScheduledAt.setText("Dự kiến: " + dateFormat.format(new Date(task.scheduledTime)));
        } else {
            holder.txtScheduledAt.setText("");
        }

        if (currentLocation != null && task.latitude != null && task.longitude != null) {
            float[] results = new float[1];
            android.location.Location.distanceBetween(currentLocation.getLatitude(), currentLocation.getLongitude(),
                    task.latitude, task.longitude, results);
            float distanceInMeters = results[0];
            
            String distanceStr;
            if (distanceInMeters < 1000) {
                distanceStr = String.format(Locale.getDefault(), "Cách đây: %.0fm", distanceInMeters);
            } else {
                distanceStr = String.format(Locale.getDefault(), "Cách đây: %.2fkm", distanceInMeters / 1000f);
            }
            holder.txtDistance.setText(distanceStr);
            holder.txtDistance.setVisibility(View.VISIBLE);
        } else {
            holder.txtDistance.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return list != null ? list.size() : 0;
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitle, txtDesc, txtLocation, txtCreatedAt, txtScheduledAt, txtDistance;

        public TaskViewHolder(@NonNull View itemView, OnItemClickListener listener, List<Task> list) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txtTitle);
            txtDesc = itemView.findViewById(R.id.txtDesc);
            txtLocation = itemView.findViewById(R.id.txtLocation);
            txtCreatedAt = itemView.findViewById(R.id.txtCreatedAt);
            txtScheduledAt = itemView.findViewById(R.id.txtScheduledAt);
            txtDistance = itemView.findViewById(R.id.txtDistance);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onItemClick(list.get(position));
                }
            });
        }
    }
}
