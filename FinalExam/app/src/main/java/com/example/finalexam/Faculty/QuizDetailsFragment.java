package com.example.finalexam.Faculty;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.finalexam.JavaMailAPI;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuizDetailsFragment extends Fragment {

    private EditText etTitle, etInstructions, etTimeLimit, etAttempts, etShowAt, etHideAt;
    private EditText etAccessCode, etAvailableFrom, etDueDate;
    private Spinner spinnerScoreType;
    private CheckBox cbShuffleAnswers, cbTimeLimit, cbMultipleAttempts,
            cbViewResponses, cbViewAnswers, cbShowOneQuestion, cbLockQuestions,
            cbAccessCode;
    private LinearLayout layoutTimeLimit, layoutAttempts, layoutViewAnswers, layoutAccessCode, layoutAssignTo;
    private TextView clearShowAt, clearHideAt, clearAvailableFrom, clearDueDate;
    private ListView lvStudents;
    private Button btnSelectAll;

    Spinner subjectSpinner;
    List<String> subjectNames = new ArrayList<>();
    List<String> subjectIds = new ArrayList<>();
    ArrayAdapter<String> subjectAdapter;

    private Calendar showAtCalendar, hideAtCalendar, availableFromCalendar, dueDateCalendar;

    public QuizDetailsFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_quiz_details, container, false);

        // Basic Fields
        etTitle = view.findViewById(R.id.etQuizTitle);
        etInstructions = view.findViewById(R.id.etQuizInstructions);
        subjectSpinner = view.findViewById(R.id.subject_spinner);

        Button btnSave = view.findViewById(R.id.btnSaveQuizDetails);
        btnSave.setOnClickListener(v -> onSaveClicked());


        SharedPreferences sharedPref = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        String userId = sharedPref.getString("userId", null); // Fetching userId from SharedPreferences

        if (userId != null) {
            fetchFacultyIdAndLoadSubjects(userId); // Fetch faculty ID based on userId
        } else {
            Toast.makeText(getContext(), "User not logged in", Toast.LENGTH_SHORT).show();
        }

        // Shuffle Answers
        cbShuffleAnswers = view.findViewById(R.id.cbShuffleAnswers);
        cbTimeLimit = view.findViewById(R.id.cbTimeLimit);
        etTimeLimit = view.findViewById(R.id.etTimeLimit);
        layoutTimeLimit = view.findViewById(R.id.layoutTimeLimit);

        cbMultipleAttempts = view.findViewById(R.id.cbMultipleAttempts);
        etAttempts = view.findViewById(R.id.etMaxAttempts);
        spinnerScoreType = view.findViewById(R.id.spinnerScoreStrategy);
        layoutAttempts = view.findViewById(R.id.layoutMultipleAttempts);

        cbViewResponses = view.findViewById(R.id.cbSeeResponses);
        cbViewAnswers = view.findViewById(R.id.cbSeeCorrectAnswers);
        layoutViewAnswers = view.findViewById(R.id.layoutSeeCorrectAnswersGroup);
        etShowAt = view.findViewById(R.id.etShowCorrectAt);
        etHideAt = view.findViewById(R.id.etHideCorrectAt);
        clearShowAt = view.findViewById(R.id.tvClearShowCorrect);
        clearHideAt = view.findViewById(R.id.tvClearHideCorrect);

        cbShowOneQuestion = view.findViewById(R.id.cbOneQuestionAtATime);
        cbLockQuestions = view.findViewById(R.id.cbLockQuestionAfterAnswer);

        cbAccessCode = view.findViewById(R.id.cbRequireAccessCode);
        layoutAccessCode = view.findViewById(R.id.layoutAccessCode);
        etAccessCode = view.findViewById(R.id.etAccessCode);

        layoutAssignTo = view.findViewById(R.id.layoutAssignTo);
        lvStudents = view.findViewById(R.id.lvStudents);
        btnSelectAll = view.findViewById(R.id.btnSelectAll);
        etAvailableFrom = view.findViewById(R.id.etAvailableFrom);
        etDueDate = view.findViewById(R.id.etDueDate);
        clearAvailableFrom = view.findViewById(R.id.clearAvailableFrom);
        clearDueDate = view.findViewById(R.id.clearDueDate);

        ArrayAdapter<String> scoreTypeAdapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item,
                new String[]{"Highest", "Latest", "Average"});
        scoreTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerScoreType.setAdapter(scoreTypeAdapter);

        // Toggle visibility logic
        cbTimeLimit.setOnCheckedChangeListener((buttonView, isChecked) -> etTimeLimit.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        cbMultipleAttempts.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutAttempts.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked) {
                layoutViewAnswers.setVisibility(View.GONE);
                cbViewAnswers.setChecked(false);
            }
        });
        cbViewResponses.setOnCheckedChangeListener((buttonView, isChecked) -> {
            boolean canShow = isChecked && !cbMultipleAttempts.isChecked();
            layoutViewAnswers.setVisibility(canShow ? View.VISIBLE : View.GONE);
        });
        cbViewAnswers.setOnCheckedChangeListener((buttonView, isChecked) -> {
            etShowAt.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            etHideAt.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            clearShowAt.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            clearHideAt.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        cbShowOneQuestion.setOnCheckedChangeListener((buttonView, isChecked) -> cbLockQuestions.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        cbAccessCode.setOnCheckedChangeListener((buttonView, isChecked) -> layoutAccessCode.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        // DateTime pickers
        etShowAt.setOnClickListener(v -> pickDateTime(etShowAt, true));
        etHideAt.setOnClickListener(v -> pickDateTime(etHideAt, false));
        clearShowAt.setOnClickListener(v -> etShowAt.setText(""));
        clearHideAt.setOnClickListener(v -> etHideAt.setText(""));

        etAvailableFrom.setOnClickListener(v -> pickDateTime(etAvailableFrom, true));
        etDueDate.setOnClickListener(v -> pickDateTime(etDueDate, false));
        clearAvailableFrom.setOnClickListener(v -> etAvailableFrom.setText(""));
        clearDueDate.setOnClickListener(v -> etDueDate.setText(""));


        FirebaseFirestore db = FirebaseFirestore.getInstance();

// Use stored user ID from SharedPreferences
//        SharedPreferences sharedPref = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        String userId1 = sharedPref.getString("userId", null);

        if (userId == null) {
            Toast.makeText(getContext(), "User ID not found", Toast.LENGTH_SHORT).show();
            return view;
        }

        ListView lvStudents = view.findViewById(R.id.lvStudents);
        lvStudents.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        Button btnSelectAll = view.findViewById(R.id.btnSelectAll);

// Step 1: Fetch Faculty document based on userId
        db.collection("Faculties")
                .whereEqualTo("User_Id", userId1)
                .get()
                .addOnSuccessListener(facultySnapshot -> {
                    if (!facultySnapshot.isEmpty()) {
                        DocumentSnapshot facultyDoc = facultySnapshot.getDocuments().get(0);
                        String instituteId = facultyDoc.getString("InstituteId");

                        if (instituteId != null) {
                            // Step 2: Fetch Students from the same institute
                            db.collection("Students")
                                    .whereEqualTo("Institute_Id", instituteId)
                                    .get()
                                    .addOnSuccessListener(studentSnapshots -> {
                                        List<String> studentNames = new ArrayList<>();
                                        for (DocumentSnapshot studentDoc : studentSnapshots) {
                                            String name = studentDoc.getString("Name"); // Adjust to your Firestore field
                                            if (name != null) studentNames.add(name);
                                        }

                                        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                                                android.R.layout.simple_list_item_multiple_choice, studentNames);
                                        lvStudents.setAdapter(adapter);

                                        // Select All functionality
                                        btnSelectAll.setOnClickListener(v -> {
                                            for (int i = 0; i < adapter.getCount(); i++) {
                                                lvStudents.setItemChecked(i, true);
                                            }
                                        });
                                    });
                        } else {
                            Toast.makeText(getContext(), "Institute ID not found", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(getContext(), "Faculty not found", Toast.LENGTH_SHORT).show();
                    }
                });

        return view;
    }

    // Fetch Faculty ID based on user ID
    private void fetchFacultyIdAndLoadSubjects(String userId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Query the Faculties collection to get the faculty ID
        db.collection("Faculties")
                .whereEqualTo("User_Id", userId)
                .get()
                .addOnSuccessListener(facultySnapshot -> {
                    if (!facultySnapshot.isEmpty()) {
                        String facultyId = facultySnapshot.getDocuments().get(0).getId(); // Get Faculty Document ID
                        loadSubjectsForFaculty(facultyId);
                    } else {
                        Toast.makeText(getContext(), "Faculty not found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("QuizDetails", "Error fetching Faculty document", e);
                    Toast.makeText(getContext(), "Error fetching Faculty details.", Toast.LENGTH_SHORT).show();
                });
    }

    // Load Subjects for the Faculty
    private void loadSubjectsForFaculty(String facultyId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("Faculty_Subjects")
                .whereEqualTo("FacultyId", facultyId)
                .get()
                .addOnSuccessListener(facultySubjects -> {
                    List<String> subjectIdList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : facultySubjects) {
                        String subjectId = doc.getString("SubjectId");
                        if (subjectId != null) {
                            subjectIdList.add(subjectId);
                        }
                    }

                    if (subjectIdList.isEmpty()) {
                        subjectNames.add("No subjects found");
                        subjectSpinner.setEnabled(false);
                        subjectAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, subjectNames);
                        subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                        subjectSpinner.setAdapter(subjectAdapter);
                    } else {
                        db.collection("Subjects")
                                .whereIn(FieldPath.documentId(), subjectIdList)
                                .get()
                                .addOnSuccessListener(subjectsSnapshot -> {
                                    subjectNames.clear();
                                    subjectIds.clear();
                                    for (QueryDocumentSnapshot doc : subjectsSnapshot) {
                                        String name = doc.getString("Subject_Name");
                                        subjectNames.add(name != null ? name : "Unnamed Subject");
                                        subjectIds.add(doc.getId());
                                    }

                                    subjectAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, subjectNames);
                                    subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                                    subjectSpinner.setAdapter(subjectAdapter);
                                    subjectSpinner.setEnabled(true);
                                });
                    }
                });
    }

    private void pickDateTime(EditText targetField, boolean isStart) {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                (view, year, month, dayOfMonth) -> {
                    TimePickerDialog timePickerDialog = new TimePickerDialog(getContext(),
                            (view1, hourOfDay, minute) -> {
                                calendar.set(year, month, dayOfMonth, hourOfDay, minute);
                                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                                targetField.setText(sdf.format(calendar.getTime()));

                                if (targetField == etShowAt) showAtCalendar = calendar;
                                else if (targetField == etHideAt) hideAtCalendar = calendar;
                                else if (targetField == etAvailableFrom)
                                    availableFromCalendar = calendar;
                                else if (targetField == etDueDate) dueDateCalendar = calendar;
                            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true);
                    timePickerDialog.show();
                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void onSaveClicked() {
        String title = etTitle.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();
        String selectedSubject = subjectSpinner.getSelectedItem() != null ? subjectSpinner.getSelectedItem().toString() : null;

        if (title.isEmpty()) {
            etTitle.setError("Title is required");
            etTitle.requestFocus();
            return;
        }

        if (selectedSubject == null || selectedSubject.equals("No subjects found")) {
            Toast.makeText(getContext(), "Please select a valid subject", Toast.LENGTH_SHORT).show();
            return;
        }

        if (cbTimeLimit.isChecked()) {
            String timeLimit = etTimeLimit.getText().toString().trim();
            if (timeLimit.isEmpty()) {
                etTimeLimit.setError("Enter time limit in minutes");
                etTimeLimit.requestFocus();
                return;
            }
            try {
                int mins = Integer.parseInt(timeLimit);
                if (mins <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                etTimeLimit.setError("Enter valid positive number");
                etTimeLimit.requestFocus();
                return;
            }
        }

        if (cbMultipleAttempts.isChecked()) {
            String attempts = etAttempts.getText().toString().trim();
            if (attempts.isEmpty()) {
                etAttempts.setError("Enter number of attempts");
                etAttempts.requestFocus();
                return;
            }
            try {
                int count = Integer.parseInt(attempts);
                if (count <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                etAttempts.setError("Enter valid number > 0");
                etAttempts.requestFocus();
                return;
            }
        }

        if (cbAccessCode.isChecked()) {
            String code = etAccessCode.getText().toString().trim();
            if (code.isEmpty()) {
                etAccessCode.setError("Access code required");
                etAccessCode.requestFocus();
                return;
            }
        }

        if (cbViewResponses.isChecked() && cbViewAnswers.isChecked()) {
            if (etShowAt.getText().toString().trim().isEmpty() || etHideAt.getText().toString().trim().isEmpty()) {
                Toast.makeText(getContext(), "Show/Hide correct answer datetime is required", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (etAvailableFrom.getText().toString().trim().isEmpty()) {
            etAvailableFrom.setError("Start datetime required");
            etAvailableFrom.requestFocus();
            return;
        }

        if (etDueDate.getText().toString().trim().isEmpty()) {
            etDueDate.setError("Due datetime required");
            etDueDate.requestFocus();
            return;
        }

        // Optional: You can also validate that AvailableFrom < DueDate

        Toast.makeText(getContext(), "Validation passed ✅", Toast.LENGTH_SHORT).show();
        saveQuizDetails();
        Toast.makeText(getContext(), "Validation passed ✅", Toast.LENGTH_SHORT).show();

//// Switch to Questions tab
//        ViewPager2 viewPager = requireActivity().findViewById(R.id.viewPager);
//        viewPager.setCurrentItem(1, true);


    }

    private void saveQuizDetails() {
        String title = etTitle.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();
        String subjectId = subjectIds.size() > 0 ? subjectIds.get(subjectSpinner.getSelectedItemPosition()) : null;

        if (title.isEmpty() || subjectId == null) {
            Toast.makeText(getContext(), "Please enter title and select a subject", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> quizData = new HashMap<>();
        quizData.put("Title", title);
        quizData.put("Instructions", instructions);
        quizData.put("SubjectId", subjectId);
        quizData.put("ShuffleAnswers", cbShuffleAnswers.isChecked());

        if (cbTimeLimit.isChecked()) {
            quizData.put("TimeLimitMinutes", etTimeLimit.getText().toString().trim());
        }

        if (cbMultipleAttempts.isChecked()) {
            quizData.put("MultipleAttempts", true);
            quizData.put("MaxAttempts", etAttempts.getText().toString().trim());
            quizData.put("ScoreStrategy", spinnerScoreType.getSelectedItem().toString());
        }

        if (cbViewResponses.isChecked()) {
            quizData.put("AllowViewResponses", true);

            if (cbViewAnswers.isChecked()) {
                quizData.put("AllowViewAnswers", true);
                quizData.put("ShowAnswersAt", etShowAt.getText().toString().trim());
                quizData.put("HideAnswersAt", etHideAt.getText().toString().trim());
            }
        }

        quizData.put("ShowOneQuestion", cbShowOneQuestion.isChecked());
        if (cbShowOneQuestion.isChecked()) {
            quizData.put("LockQuestionAfterAnswer", cbLockQuestions.isChecked());
        }

        if (cbAccessCode.isChecked()) {
            quizData.put("AccessCode", etAccessCode.getText().toString().trim());
        }

        quizData.put("AvailableFrom", etAvailableFrom.getText().toString().trim());
        quizData.put("DueDate", etDueDate.getText().toString().trim());

        // Get selected student names
        ArrayList<String> selectedStudentNames = new ArrayList<>();
        for (int i = 0; i < lvStudents.getCount(); i++) {
            if (lvStudents.isItemChecked(i)) {
                selectedStudentNames.add(lvStudents.getItemAtPosition(i).toString());
            }
        }

        quizData.put("AssignedTo", selectedStudentNames);

        FirebaseFirestore.getInstance()
                .collection("Quizzes")
                .add(quizData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(getContext(), "Quiz details saved!", Toast.LENGTH_SHORT).show();

                    // Step 1: Fetch students by name
                    FirebaseFirestore.getInstance()
                            .collection("Students")
                            .whereIn("Name", selectedStudentNames)
                            .get()
                            .addOnSuccessListener(studentSnapshots -> {
                                List<String> userIds = new ArrayList<>();

                                for (DocumentSnapshot studentDoc : studentSnapshots) {
                                    String userId = studentDoc.getString("User_Id");
                                    if (userId != null) {
                                        userIds.add(userId);
                                    }
                                }

                                if (!userIds.isEmpty()) {
                                    // Step 2: Fetch emails using User_Id from Users collection
                                    FirebaseFirestore.getInstance()
                                            .collection("Users")
                                            .whereIn(FieldPath.documentId(), userIds)
                                            .get()
                                            .addOnSuccessListener(userSnapshots -> {
                                                for (DocumentSnapshot userDoc : userSnapshots) {
                                                    String email = userDoc.getString("Email");
                                                    if (email != null && !email.isEmpty()) {
                                                        String subject = "📚 New Quiz: " + title;

                                                        String message = "<html>" +
                                                                "<body style='font-family: Arial, sans-serif; background-color: #f4f7fc; color: #333; padding: 20px;'>" +
                                                                "<div style='max-width: 600px; margin: auto; background-color: #ffffff; padding: 30px; border-radius: 8px; box-shadow: 0px 0px 10px rgba(0, 0, 0, 0.1);'>" +

                                                                "<h2 style='text-align: center; color: #4CAF50;'>You've Been Assigned a New Quiz!</h2>" +

                                                                "<p style='font-size: 16px;'>Hello <strong>Student</strong>,</p>" +

                                                                "<p style='font-size: 16px;'>You have a new quiz titled <strong style='color: #007BFF;'>" + title + "</strong> waiting for you!</p>" +

                                                                "<p style='font-size: 16px;'>Here are the details:</p>" +

                                                                "<table style='width: 100%; border-collapse: collapse; margin-bottom: 20px;'>" +
                                                                "<tr><td style='font-size: 16px; padding: 8px;'><strong>Instructions:</strong></td><td style='padding: 8px;'>" + instructions + "</td></tr>" +
                                                                "<tr><td style='font-size: 16px; padding: 8px;'><strong>Available From:</strong></td><td style='padding: 8px;'>" + etAvailableFrom.getText().toString().trim() + "</td></tr>" +
                                                                "<tr><td style='font-size: 16px; padding: 8px;'><strong>Due Date:</strong></td><td style='padding: 8px;'>" + etDueDate.getText().toString().trim() + "</td></tr>" +
                                                                "</table>" +

                                                                "<p style='font-size: 16px;'>Make sure you complete it before the due date. We wish you the best of luck!</p>" +

                                                                "<div style='text-align: center; margin-top: 20px;'>" +
                                                                "<a href='#' style='padding: 10px 20px; background-color: #4CAF50; color: white; text-decoration: none; border-radius: 5px;'>Start the Quiz</a>" +
                                                                "</div>" +

                                                                "<p style='font-size: 14px; color: #777; text-align: center; margin-top: 30px;'>If you have any questions, feel free to contact us.</p>" +
                                                                "<p style='font-size: 14px; color: #777; text-align: center;'>Best Regards, <br> The ExaMate Team</p>" +

                                                                "</div>" +
                                                                "</body>" +
                                                                "</html>";

                                                        JavaMailAPI javaMailAPI = new JavaMailAPI(getContext(), email, subject, message);
                                                        javaMailAPI.execute();
                                                    }
                                                }
                                            })
                                            .addOnFailureListener(e -> {
                                                Log.e("QuizSave", "Error fetching user emails", e);
                                                Toast.makeText(getContext(), "Failed to fetch user emails", Toast.LENGTH_SHORT).show();
                                            });
                                } else {
                                    Toast.makeText(getContext(), "No students matched", Toast.LENGTH_SHORT).show();
                                }
                            })
                            .addOnFailureListener(e -> {
                                Log.e("QuizSave", "Error fetching students", e);
                                Toast.makeText(getContext(), "Failed to fetch student info", Toast.LENGTH_SHORT).show();
                            });

                })
                .addOnFailureListener(e -> {
                    Log.e("QuizSave", "Error saving quiz", e);
                    Toast.makeText(getContext(), "Failed to save quiz", Toast.LENGTH_SHORT).show();
                });

    }
}