package com.example.finalexam.Director;

import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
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
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class addsubjectFragment extends Fragment {

    private Spinner courseSpinner, semSpinner;
    private EditText subjectName;
    private Button btnAddSingle;
    private FirebaseFirestore db;
    private List<String> courseIds = new ArrayList<>();
    private List<String> courseNames = new ArrayList<>();
    private List<String> semIds = new ArrayList<>();
    private List<String> semNames = new ArrayList<>();
    private String instituteId;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_addsubject, container, false);

        courseSpinner = view.findViewById(R.id.spinner_courses);
        semSpinner = view.findViewById(R.id.spinner_semesters);
        subjectName = view.findViewById(R.id.edit_subject_name);
        btnAddSingle = view.findViewById(R.id.btn_add_single);
        db = FirebaseFirestore.getInstance();

        SharedPreferences prefs = requireActivity().getSharedPreferences("UserPrefs", requireContext().MODE_PRIVATE);
        instituteId = prefs.getString("instituteId", null);

        if (instituteId == null) {
            Toast.makeText(getContext(), "Institute ID not found", Toast.LENGTH_SHORT).show();
            return view;
        }

        fetchCourses();
        fetchSemesters();

        btnAddSingle.setOnClickListener(v -> addSingleSubject());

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

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, courseNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    courseSpinner.setAdapter(adapter);
                });
    }

    private void fetchSemesters() {
        db.collection("Semesters")
                .get()
                .addOnSuccessListener(snapshot -> {
                    semNames.clear();
                    semIds.clear();
                    semNames.add("Select Semester");
                    semIds.add("");

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        semNames.add("Sem " + doc.getId());
                        semIds.add(doc.getId());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, semNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    semSpinner.setAdapter(adapter);
                });
    }

    private void addSingleSubject() {
        int courseIndex = courseSpinner.getSelectedItemPosition();
        int semIndex = semSpinner.getSelectedItemPosition();
        String name = subjectName.getText().toString().trim();

        if (courseIndex == 0 || semIndex == 0 || TextUtils.isEmpty(name)) {
            Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String courseId = courseIds.get(courseIndex);
        String semesterId = semIds.get(semIndex);

        // Check for duplicate subject name in the same course and semester
        db.collection("Subjects")
                .whereEqualTo("Course_Id", courseId)
                .whereEqualTo("Semester_Id", semesterId)
                .whereEqualTo("Subject_Name", name)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        Toast.makeText(getContext(), "Subject already exists", Toast.LENGTH_SHORT).show();
                    } else {
                        Map<String, Object> subject = new HashMap<>();
                        subject.put("Subject_Name", name);
                        subject.put("Course_Id", courseId);
                        subject.put("Semester_Id", semesterId);
                        subject.put("createdAt", new Date());

                        db.collection("Subjects").add(subject)
                                .addOnSuccessListener(docRef -> {
                                    subjectName.setText("");
                                    Toast.makeText(getContext(), "Subject added", Toast.LENGTH_SHORT).show();
                                    startActivity(new Intent(getActivity(), DirectorDashboardActivity.class));
                                    requireActivity().finish();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Check failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}