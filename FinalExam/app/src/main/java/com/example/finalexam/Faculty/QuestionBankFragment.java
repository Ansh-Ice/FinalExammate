package com.example.finalexam.Faculty;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.example.finalexam.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;


public class QuestionBankFragment extends Fragment {

    private LinearLayout buttonContainer;
    private SharedPreferences sharedPref;
    private FirebaseFirestore db;

    public QuestionBankFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Initialize Firestore and SharedPreferences
        db = FirebaseFirestore.getInstance();
        sharedPref = getActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_question_bank, container, false);

        // Get the container to add subject buttons
        buttonContainer = view.findViewById(R.id.buttonContainer);

        // Load faculty subjects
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

                    // Fetch subject names and create buttons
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
        btn.setCornerRadius(40);
        btn.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.white));
        btn.setAllCaps(false);
        btn.setRippleColorResource(R.color.white);

        // Random color logic
        int[] colors = {
                R.color.solid_red, R.color.solid_blue,
                R.color.solid_green, R.color.solid_orange,
                R.color.solid_purple, R.color.solid_teal
        };
        int randomColorRes = colors[(int) (Math.random() * colors.length)];
        btn.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), randomColorRes));

        int heightInDp = 100;
        int heightInPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                heightInDp,
                getResources().getDisplayMetrics()
        );

        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightInPx
        );
        layoutParams.setMargins(0, 16, 0, 0);
        btn.setLayoutParams(layoutParams);

        btn.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putString("subjectName", subjectName);
            bundle.putString("subjectId", subjectId);  // Add this line

            QuestionBrowserFragment qb = new QuestionBrowserFragment();
            qb.setArguments(bundle);

            requireActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, qb)
                    .addToBackStack(null)
                    .commit();
        });

        // Add the button to the layout
        buttonContainer.addView(btn);
    }

    private void showNoSubjectsMessage() {
        Toast.makeText(requireContext(), "No subjects assigned to this faculty.", Toast.LENGTH_SHORT).show();
    }
}