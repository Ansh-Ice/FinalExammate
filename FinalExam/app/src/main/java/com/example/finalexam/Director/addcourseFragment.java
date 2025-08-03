package com.example.finalexam.Director;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.DirectorDashboardActivity;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class addcourseFragment extends Fragment {

    private EditText edtCourseName;
    private Button btnAddCourse;
    private FirebaseFirestore db;

    private String instituteId; // Auto loaded for logged-in director

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_addcoures, container, false);

        edtCourseName = view.findViewById(R.id.edt_course_name);
        btnAddCourse = view.findViewById(R.id.btn_add_course);
        db = FirebaseFirestore.getInstance();

        // Load Institute ID from SharedPreferences (or pass via Intent if you prefer)
        SharedPreferences sharedPref = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        instituteId = sharedPref.getString("instituteId", null);

        btnAddCourse.setOnClickListener(v -> addCourse());

        return view;
    }
    private NetworkChangeReceiver networkChangeReceiver = new NetworkChangeReceiver();
    @Override
    public void onStart() {
        super.onStart();

        if (!ConnectivityUtils.isConnected(requireContext())) {
            startActivity(new Intent(requireContext(), NoInternetActivity.class));
            requireActivity().finish();
            return;
        }

        IntentFilter filter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        requireContext().registerReceiver(networkChangeReceiver, filter);
    }

    @Override
    public void onStop() {
        super.onStop();
        requireContext().unregisterReceiver(networkChangeReceiver);
    }

    private void addCourse() {
        String courseName = edtCourseName.getText().toString().trim();

        if (TextUtils.isEmpty(courseName)) {
            edtCourseName.setError("Course name is required");
            edtCourseName.requestFocus();
            return;
        }

        if (!courseName.matches("^[A-Za-z ]+$")) {
            edtCourseName.setError("Only alphabets and spaces allowed");
            edtCourseName.requestFocus();
            return;
        }

        if (courseName.length() < 3) {
            edtCourseName.setError("Course name must be at least 3 characters long");
            edtCourseName.requestFocus();
            return;
        }

        if (instituteId == null) {
            Toast.makeText(getContext(), "Institute ID not found for this user", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if course already exists for the same institute
        db.collection("Courses")
                .whereEqualTo("InstituteId", instituteId)
                .whereEqualTo("CourseName", courseName)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        edtCourseName.setError("Course already exists");
                        edtCourseName.requestFocus();
                    } else {
                        // Proceed to add course
                        Map<String, Object> course = new HashMap<>();
                        course.put("CourseName", courseName);
                        course.put("InstituteId", instituteId);

                        db.collection("Courses")
                                .add(course)
                                .addOnSuccessListener(documentReference -> {
                                    Toast.makeText(getContext(), "Course added successfully!", Toast.LENGTH_SHORT).show();
                                    edtCourseName.setText("");
                                    Intent intent = new Intent(getActivity(), DirectorDashboardActivity.class);
                                    startActivity(intent);
                                    requireActivity().finish(); // Optional
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(getContext(), "Failed to add course: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Failed to check existing courses: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

}