package com.example.finalexam.Faculty;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import android.widget.BaseAdapter;
import com.example.finalexam.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentReference;

import java.util.ArrayList;
import java.util.Map;

public class ToDoListAdapter extends BaseAdapter {

    private Context context;
    private ArrayList<Map<String, Object>> tasks;
    private FirebaseFirestore db;

    public ToDoListAdapter(Context context, ArrayList<Map<String, Object>> tasks, FirebaseFirestore db) {
        this.context = context;
        this.tasks = tasks;
        this.db = db;
    }

    @Override
    public int getCount() {
        return tasks.size();
    }

    @Override
    public Object getItem(int position) {
        return tasks.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.to_do, parent, false);
            holder = new ViewHolder();
            holder.taskTextView = convertView.findViewById(R.id.task_name);
            holder.checkBox = convertView.findViewById(R.id.task_checkbox);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Map<String, Object> task = tasks.get(position);
        String taskName = (String) task.get("task_name");
        String status = (String) task.get("status");

        holder.taskTextView.setText(taskName);
        holder.checkBox.setChecked("checked".equals(status));

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            task.put("status", isChecked ? "checked" : "unchecked");
            db.collection("ToDo").document((String) task.get("id"))
                    .update("status", isChecked ? "checked" : "unchecked")
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(context, "Task updated!", Toast.LENGTH_SHORT).show();
                    });
        });

        return convertView;
    }

    public static class ViewHolder {
        TextView taskTextView;
        CheckBox checkBox;
    }
}