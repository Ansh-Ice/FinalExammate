package com.example.finalexam.Faculty;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;

import com.example.finalexam.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class SubjectsFragment extends Fragment {

    private GridLayout buttonContainer;  // Changed to GridLayout
    private FirebaseFirestore db;
    private SharedPreferences sharedPref;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_subjects, container, false);

        buttonContainer = view.findViewById(R.id.subject_button_container);
        db = FirebaseFirestore.getInstance();
        sharedPref = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);

        // Set grid column count (can be adjusted based on the desired number of columns)
        buttonContainer.setColumnCount(2);  // Adjust the column count as needed

        loadFacultySubjects();

        return view;
    }

    private void loadFacultySubjects() {
        String facultyId = sharedPref.getString("facultyId", null);
        if (facultyId == null) return;

        db.collection("Faculty_Subjects")
                .whereEqualTo("FacultyId", facultyId)
                .get()
                .addOnSuccessListener(facultySubjectsSnapshot -> {
                    if (facultySubjectsSnapshot.isEmpty()) {
                        showNoSubjectsMessage();
                        return;
                    }

                    List<String> subjectIds = new ArrayList<>();

                    for (DocumentSnapshot doc : facultySubjectsSnapshot) {
                        String subjectId = doc.getString("SubjectId");
                        if (subjectId != null) {
                            subjectIds.add(subjectId);
                        }
                    }

                    if (subjectIds.isEmpty()) {
                        showNoSubjectsMessage();
                        return;
                    }

                    for (String subjectId : subjectIds) {
                        db.collection("Subjects").document(subjectId).get()
                                .addOnSuccessListener(subjectDoc -> {
                                    String subjectName = subjectDoc.getString("Subject_Name");
                                    if (subjectName != null) {
                                        createSubjectButton(subjectName, subjectId);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> showNoSubjectsMessage());
    }

    private void createSubjectButton(String subjectName, String subjectId) {
        MaterialButton btn = new MaterialButton(requireContext());

        btn.setText(subjectName);
        btn.setTextSize(16);
        btn.setCornerRadius((int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics())); // curved square
        btn.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white));
        btn.setAllCaps(false);
        btn.setRippleColorResource(R.color.white);

        // Set fixed light purple color (you can replace 'R.color.light_purple' with your desired color)
//        btn.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.light_purple));

        // Safe screen width and margins for 2 columns
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int totalHorizontalMargin = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 48, getResources().getDisplayMetrics()); // 16dp left + 16dp right + gaps
        int buttonSize = (screenWidth - totalHorizontalMargin) / 2;

        GridLayout.LayoutParams layoutParams = new GridLayout.LayoutParams();
        layoutParams.width = buttonSize;
        layoutParams.height = buttonSize;
        layoutParams.setMargins(8, 16, 8, 16); // spacing between buttons
        btn.setLayoutParams(layoutParams);

        btn.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putString("subjectId", subjectId);
            bundle.putString("subjectName", subjectName);

            SubjectDetailsFragment fragment = new SubjectDetailsFragment();
            fragment.setArguments(bundle);

            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        });

        GridLayout gridLayout = requireView().findViewById(R.id.subject_button_container);
        gridLayout.addView(btn);
    }


    private void showNoSubjectsMessage() {
        Button msg = new Button(requireContext());
        msg.setText("No subjects assigned yet.");
        msg.setEnabled(false);
        msg.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray));
        msg.setBackgroundResource(android.R.color.transparent);

        // Add the message button to the container
        buttonContainer.addView(msg);
    }
}