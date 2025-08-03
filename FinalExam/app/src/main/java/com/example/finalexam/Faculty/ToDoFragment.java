package com.example.finalexam.Faculty;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.finalexam.R;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class ToDoFragment extends Fragment {

    private EditText editTask;
    private ListView uncheckedListView, checkedListView;
    private Button btnAdd, btnClear;

    private FirebaseFirestore db;
    private String facultyId;

    private ArrayList<Map<String, Object>> checkedTasks = new ArrayList<>();
    private ArrayList<Map<String, Object>> uncheckedTasks = new ArrayList<>();
    private ToDoListAdapter checkedAdapter, uncheckedAdapter;

    public ToDoFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_to_do, container, false);

        editTask = view.findViewById(R.id.edit_task);
        uncheckedListView = view.findViewById(R.id.unchecked_list);
        checkedListView = view.findViewById(R.id.checked_list);
        btnAdd = view.findViewById(R.id.btn_add_task);
        btnClear = view.findViewById(R.id.btn_clear);

        db = FirebaseFirestore.getInstance();
        facultyId = requireActivity().getSharedPreferences("UserPrefs", getContext().MODE_PRIVATE)
                .getString("facultyId", "");

        uncheckedAdapter = new ToDoListAdapter(requireContext(), uncheckedTasks, db);
        checkedAdapter = new ToDoListAdapter(requireContext(), checkedTasks, db);

        uncheckedListView.setAdapter(uncheckedAdapter);
        checkedListView.setAdapter(checkedAdapter);

        loadTasks();

        btnAdd.setOnClickListener(v -> {
            String task = editTask.getText().toString().trim();
            if (!task.isEmpty()) {
                addTaskToFirestore(task);
                editTask.setText("");
            } else {
                Toast.makeText(getContext(), "Please enter a task", Toast.LENGTH_SHORT).show();
            }
        });

        btnClear.setOnClickListener(v -> clearCheckedTasks());

        return view;
    }

    private void loadTasks() {
        db.collection("ToDo")
                .whereEqualTo("faculty_id", facultyId)
                .get()
                .addOnSuccessListener(querySnapshots -> {
                    checkedTasks.clear();
                    uncheckedTasks.clear();
                    for (DocumentSnapshot doc : querySnapshots) {
                        Map<String, Object> task = new HashMap<>();
                        task.put("id", doc.getId());
                        task.put("task_name", doc.getString("task_name"));
                        task.put("status", doc.getString("status"));
                        task.put("faculty_id", doc.getString("faculty_id"));

                        if ("checked".equals(task.get("status"))) {
                            checkedTasks.add(task);
                        } else {
                            uncheckedTasks.add(task);
                        }
                    }
                    checkedAdapter.notifyDataSetChanged();
                    uncheckedAdapter.notifyDataSetChanged();
                });
    }

    private void addTaskToFirestore(String task) {
        Map<String, Object> taskData = new HashMap<>();
        taskData.put("task_name", task);
        taskData.put("faculty_id", facultyId);
        taskData.put("status", "unchecked");
        taskData.put("createdAt", Timestamp.now());

        db.collection("ToDo")
                .add(taskData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(getContext(), "Task added successfully!", Toast.LENGTH_SHORT).show();
                    loadTasks();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error adding task: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void clearCheckedTasks() {
        db.collection("ToDo")
                .whereEqualTo("faculty_id", facultyId)
                .whereEqualTo("status", "checked")
                .get()
                .addOnSuccessListener(querySnapshots -> {
                    for (DocumentSnapshot doc : querySnapshots) {
                        db.collection("ToDo").document(doc.getId()).delete();
                    }
                    Toast.makeText(getContext(), "Checked tasks cleared!", Toast.LENGTH_SHORT).show();
                    loadTasks();
                });
    }
}