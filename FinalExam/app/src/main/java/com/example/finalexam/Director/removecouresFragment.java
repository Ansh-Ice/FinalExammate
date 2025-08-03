package com.example.finalexam.Director;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.DirectorDashboardActivity;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class removecouresFragment extends Fragment {

    private Spinner courseSpinner;
    private FirebaseFirestore db;
    private List<String> courseNames = new ArrayList<>();
    private List<String> courseIds = new ArrayList<>();
    private String directorInstituteId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_removecoures, container, false);
        courseSpinner = view.findViewById(R.id.spinner_course_remove);
        db = FirebaseFirestore.getInstance();

        directorInstituteId = requireActivity()
                .getSharedPreferences("UserPrefs", requireContext().MODE_PRIVATE)
                .getString("instituteId", null);

        loadCourses();

        view.findViewById(R.id.btn_remove_course).setOnClickListener(v -> {
            int selectedIndex = courseSpinner.getSelectedItemPosition();

            if (selectedIndex <= 0) {
                Toast.makeText(requireContext(), "Please select a course", Toast.LENGTH_SHORT).show();
                return;
            }

            String courseId = courseIds.get(selectedIndex);

            // Step 1: Check if subjects are associated
            db.collection("Subjects")
                    .whereEqualTo("Course_Id", courseId)
                    .get()
                    .addOnSuccessListener(subjectSnapshots -> {
                        if (!subjectSnapshots.isEmpty()) {
                            Toast.makeText(requireContext(),
                                    "❌ Cannot delete course. Delete subjects first.",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            // Step 2: Delete course
                            db.collection("Courses").document(courseId)
                                    .delete()
                                    .addOnSuccessListener(unused -> {
                                        Toast.makeText(requireContext(),
                                                "✅ Course deleted successfully",
                                                Toast.LENGTH_SHORT).show();

                                        // Navigate to Director Dashboard
                                        startActivity(new Intent(requireContext(), DirectorDashboardActivity.class));
                                        requireActivity().finish();
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(requireContext(),
                                                "Error deleting course: " + e.getMessage(),
                                                Toast.LENGTH_SHORT).show();
                                    });
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(requireContext(),
                                "Error checking subjects: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
        });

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
    private void loadCourses() {
        db.collection("Courses")
                .whereEqualTo("InstituteId", directorInstituteId)
                .get()
                .addOnSuccessListener(courseSnapshots -> {
                    courseNames.clear();
                    courseIds.clear();

                    courseNames.add("Select Course");
                    courseIds.add("");

                    for (QueryDocumentSnapshot doc : courseSnapshots) {
                        String name = doc.getString("CourseName");
                        courseNames.add(name);
                        courseIds.add(doc.getId());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            requireContext(),
                            android.R.layout.simple_spinner_item,
                            courseNames
                    );
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    courseSpinner.setAdapter(adapter);
                });
    }
}
