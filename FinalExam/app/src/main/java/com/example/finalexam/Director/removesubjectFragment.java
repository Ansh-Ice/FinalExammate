package com.example.finalexam.Director;

import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.DirectorDashboardActivity;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class removesubjectFragment extends Fragment {

    Spinner spinnerCourses, spinnerSubjects;
    Button btnRemoveSubject;

    FirebaseFirestore db;
    List<String> courseNames = new ArrayList<>();
    List<String> courseIds = new ArrayList<>();

    List<String> subjectNames = new ArrayList<>();
    List<String> subjectIds = new ArrayList<>();

    String instituteId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_removesubject, container, false);

        spinnerCourses = view.findViewById(R.id.spinner_courses);
        spinnerSubjects = view.findViewById(R.id.spinner_subjects);
        btnRemoveSubject = view.findViewById(R.id.btn_remove_subject);

        db = FirebaseFirestore.getInstance();

        // Get Institute ID
        SharedPreferences prefs = requireActivity().getSharedPreferences("UserPrefs", getContext().MODE_PRIVATE);
        instituteId = prefs.getString("instituteId", null);

        if (instituteId == null) {
            Toast.makeText(getContext(), "Institute ID not found", Toast.LENGTH_SHORT).show();
            return view;
        }

        fetchCourses();

        spinnerCourses.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (pos > 0) {
                    String selectedCourseId = courseIds.get(pos);
                    fetchSubjects(selectedCourseId);
                }
            }

            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnRemoveSubject.setOnClickListener(v -> removeSelectedSubject());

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

    private void fetchCourses() {
        db.collection("Courses")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    courseNames.clear();
                    courseIds.clear();

                    courseNames.add("Select Course");
                    courseIds.add("");

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        courseNames.add(doc.getString("CourseName"));
                        courseIds.add(doc.getId());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, courseNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerCourses.setAdapter(adapter);
                });
    }

    private void fetchSubjects(String courseId) {
        db.collection("Subjects")
                .whereEqualTo("Course_Id", courseId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    subjectNames.clear();
                    subjectIds.clear();

                    subjectNames.add("Select Subject");
                    subjectIds.add("");

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        subjectNames.add(doc.getString("Subject_Name"));
                        subjectIds.add(doc.getId());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, subjectNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerSubjects.setAdapter(adapter);
                });
    }

    private void removeSelectedSubject() {
        int subjectIndex = spinnerSubjects.getSelectedItemPosition();
        if (subjectIndex <= 0) {
            Toast.makeText(getContext(), "Select a subject to remove", Toast.LENGTH_SHORT).show();
            return;
        }

        String subjectId = subjectIds.get(subjectIndex);

        // Check in Quizzes collection
        db.collection("Quizzes")
                .whereEqualTo("subject_id", subjectId)
                .get()
                .addOnSuccessListener(quizSnapshot -> {
                    if (!quizSnapshot.isEmpty()) {
                        Toast.makeText(getContext(), "❌ Cannot delete. Subject is linked to quizzes.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Check in Questions collection
                    db.collection("Questions")
                            .whereEqualTo("subject_id", subjectId)
                            .get()
                            .addOnSuccessListener(questionSnapshot -> {
                                if (!questionSnapshot.isEmpty()) {
                                    Toast.makeText(getContext(), "❌ Cannot delete. Subject is linked to quiz questions.", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                // Safe to delete subject
                                db.collection("Subjects").document(subjectId)
                                        .delete()
                                        .addOnSuccessListener(aVoid -> {
                                            Toast.makeText(getContext(), "Subject removed successfully", Toast.LENGTH_SHORT).show();
                                            spinnerSubjects.setSelection(0);
                                            Intent intent = new Intent(getActivity(), DirectorDashboardActivity.class);
                                            startActivity(intent);
                                            requireActivity().finish();
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to remove: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                            });
                });
    }
}