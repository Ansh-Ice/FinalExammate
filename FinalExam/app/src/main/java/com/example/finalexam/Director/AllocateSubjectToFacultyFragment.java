package com.example.finalexam.Director;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.DirectorDashboardActivity;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class AllocateSubjectToFacultyFragment extends Fragment {

    private Spinner facultySpinner, courseSpinner;
    private LinearLayout subjectCheckboxLayout;
    private Button btnAllocate;

    private FirebaseFirestore db;
    private List<String> facultyIds = new ArrayList<>();
    private List<String> facultyNames = new ArrayList<>();
    private List<String> courseIds = new ArrayList<>();
    private List<String> courseNames = new ArrayList<>();
    private Map<String, CheckBox> subjectCheckboxes = new HashMap<>();

    private String instituteId;

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_allocate_subject_to_faculty, container, false);

        facultySpinner = view.findViewById(R.id.spinner_faculty);
        courseSpinner = view.findViewById(R.id.spinner_course);
        subjectCheckboxLayout = view.findViewById(R.id.layout_subjects);
        btnAllocate = view.findViewById(R.id.btn_allocate);

        db = FirebaseFirestore.getInstance();

        SharedPreferences prefs = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        instituteId = prefs.getString("instituteId", null);

        fetchFaculties();
        fetchCourses();

        courseSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    fetchSubjects(courseIds.get(position));
                } else {
                    subjectCheckboxLayout.removeAllViews();
                    subjectCheckboxes.clear();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnAllocate.setOnClickListener(v -> allocateSubjects());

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
    private void fetchFaculties() {
        db.collection("Faculties").whereEqualTo("InstituteId", instituteId).get()
                .addOnSuccessListener(snapshot -> {
                    facultyNames.clear();
                    facultyIds.clear();
                    facultyNames.add("Select Faculty");
                    facultyIds.add("");

                    for (DocumentSnapshot doc : snapshot) {
                        facultyNames.add(doc.getString("Faculty_Name"));
                        facultyIds.add(doc.getId());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, facultyNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    facultySpinner.setAdapter(adapter);
                });
    }

    private void fetchCourses() {
        db.collection("Courses").whereEqualTo("InstituteId", instituteId).get()
                .addOnSuccessListener(snapshot -> {
                    courseNames.clear();
                    courseIds.clear();
                    courseNames.add("Select Course");
                    courseIds.add("");

                    for (DocumentSnapshot doc : snapshot) {
                        courseNames.add(doc.getString("CourseName"));
                        courseIds.add(doc.getId());
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, courseNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    courseSpinner.setAdapter(adapter);
                });
    }

    private void fetchSubjects(String courseId) {
        db.collection("Subjects").whereEqualTo("Course_Id", courseId).get()
                .addOnSuccessListener(snapshot -> {
                    subjectCheckboxLayout.removeAllViews();
                    subjectCheckboxes.clear();

                    for (DocumentSnapshot doc : snapshot) {
                        String name = doc.getString("Subject_Name");
                        String id = doc.getId();

                        CheckBox checkBox = new CheckBox(getContext());
                        checkBox.setText(name);
                        subjectCheckboxLayout.addView(checkBox);
                        subjectCheckboxes.put(id, checkBox);
                    }
                });
    }

    private void allocateSubjects() {
        int facultyIndex = facultySpinner.getSelectedItemPosition();
        int courseIndex = courseSpinner.getSelectedItemPosition();

        if (facultyIndex == 0) {
            Toast.makeText(getContext(), "Please select a faculty", Toast.LENGTH_SHORT).show();
            return;
        }

        if (courseIndex == 0) {
            Toast.makeText(getContext(), "Please select a course", Toast.LENGTH_SHORT).show();
            return;
        }

        String facultyId = facultyIds.get(facultyIndex);
        List<String> selectedSubjectIds = new ArrayList<>();

        for (Map.Entry<String, CheckBox> entry : subjectCheckboxes.entrySet()) {
            if (entry.getValue().isChecked()) {
                selectedSubjectIds.add(entry.getKey());
            }
        }

        if (selectedSubjectIds.isEmpty()) {
            Toast.makeText(getContext(), "Please select at least one subject", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("Faculty_Subjects")
                .whereEqualTo("FacultyId", facultyId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<String> alreadyAssigned = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot) {
                        String subjectId = doc.getString("SubjectId");
                        if (selectedSubjectIds.contains(subjectId)) {
                            alreadyAssigned.add(subjectId);
                        }
                    }

                    selectedSubjectIds.removeAll(alreadyAssigned);

                    if (selectedSubjectIds.isEmpty()) {
                        Toast.makeText(getContext(), "Selected subjects are already assigned", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    for (String subjectId : selectedSubjectIds) {
                        Map<String, Object> map = new HashMap<>();
                        map.put("FacultyId", facultyId);
                        map.put("SubjectId", subjectId);
                        db.collection("Faculty_Subjects").add(map);
                    }

                    Toast.makeText(getContext(), "Subjects allocated successfully", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(requireContext(), DirectorDashboardActivity.class);
                    startActivity(intent);
                    // Optional reset after allocation
                    courseSpinner.setSelection(0);
                    facultySpinner.setSelection(0);
                    subjectCheckboxLayout.removeAllViews();
                });
    }
}