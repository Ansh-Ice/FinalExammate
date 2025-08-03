package com.example.finalexam.Faculty;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CreateQuizActivity extends AppCompatActivity {

    private EditText etTitle, etInstructions, etTimeLimit, etAttempts, etShowAt, etHideAt, etPassingPercentage;
    private EditText etAccessCode, etAvailableFrom, etDueDate;
    private Spinner spinnerScoreType, subjectSpinner;
    private CheckBox cbShuffleAnswers, cbTimeLimit, cbMultipleAttempts,
            cbViewResponses, cbViewAnswers, cbShowOneQuestion, cbLockQuestions,
            cbAccessCode;
    private LinearLayout layoutTimeLimit, layoutAttempts, layoutViewAnswers, layoutAccessCode;
    private TextView clearShowAt, clearHideAt, clearAvailableFrom, clearDueDate;
    private ListView lvStudents;
    private Button btnSelectAll;

    private String facultyId="";

    private final List<String> subjectNames = new ArrayList<>();
    private final List<String> subjectIds = new ArrayList<>();
    private final Map<String, String> studentNameToIdMap = new HashMap<>();
    private final List<String> studentNames = new ArrayList<>();
    private Calendar showAtCalendar, hideAtCalendar, availableFromCalendar, dueDateCalendar;

    private static final String TAG = "CreateQuizActivity";

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_quiz);

        @SuppressLint({"MissingInflatedId", "LocalSuppress"}) Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());


        initViews();
        setupListeners();

        SharedPreferences sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String userId = sharedPref.getString("userId", null);

        if (userId != null) {
            fetchFacultyIdAndLoadSubjects(userId);
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
        }

        findViewById(R.id.btnNext).setOnClickListener(v -> {
            onSaveClicked();
        });
    }

    private void initViews() {
        etTitle = findViewById(R.id.etQuizTitle);
        etInstructions = findViewById(R.id.etQuizInstructions);
        subjectSpinner = findViewById(R.id.subject_spinner);

        cbShuffleAnswers = findViewById(R.id.cbShuffleAnswers);
        cbTimeLimit = findViewById(R.id.cbTimeLimit);
        etTimeLimit = findViewById(R.id.etTimeLimit);
        layoutTimeLimit = findViewById(R.id.layoutTimeLimit);
        etPassingPercentage = findViewById(R.id.etPassingPercentage);

        cbMultipleAttempts = findViewById(R.id.cbMultipleAttempts);
        etAttempts = findViewById(R.id.etMaxAttempts);
        spinnerScoreType = findViewById(R.id.spinnerScoreStrategy);
        layoutAttempts = findViewById(R.id.layoutMultipleAttempts);

        cbViewResponses = findViewById(R.id.cbSeeResponses);
        cbViewAnswers = findViewById(R.id.cbSeeCorrectAnswers);
        layoutViewAnswers = findViewById(R.id.layoutSeeCorrectAnswersGroup);
        etShowAt = findViewById(R.id.etShowCorrectAt);
        etHideAt = findViewById(R.id.etHideCorrectAt);
        clearShowAt = findViewById(R.id.tvClearShowCorrect);
        clearHideAt = findViewById(R.id.tvClearHideCorrect);

        cbShowOneQuestion = findViewById(R.id.cbOneQuestionAtATime);
        cbLockQuestions = findViewById(R.id.cbLockQuestionAfterAnswer);

        cbAccessCode = findViewById(R.id.cbRequireAccessCode);
        layoutAccessCode = findViewById(R.id.layoutAccessCode);
        etAccessCode = findViewById(R.id.etAccessCode);

        lvStudents = findViewById(R.id.lvStudents);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        etAvailableFrom = findViewById(R.id.etAvailableFrom);
        etDueDate = findViewById(R.id.etDueDate);
        clearAvailableFrom = findViewById(R.id.clearAvailableFrom);
        clearDueDate = findViewById(R.id.clearDueDate);

        lvStudents.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

        ArrayAdapter<String> scoreTypeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Highest", "Latest", "Average"});
        scoreTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerScoreType.setAdapter(scoreTypeAdapter);
    }

    private void setupListeners() {
        cbTimeLimit.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(getApplicationContext(), "Time Limit: " + isChecked, Toast.LENGTH_SHORT).show();
            layoutTimeLimit.setVisibility(isChecked ? View.VISIBLE : View.GONE);});

        cbMultipleAttempts.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutAttempts.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked) {
                layoutViewAnswers.setVisibility(View.GONE);
                cbViewAnswers.setChecked(false);
            }
        });

        cbViewResponses.setOnCheckedChangeListener((buttonView, isChecked) -> {
            boolean showAnswers = isChecked && !cbMultipleAttempts.isChecked();
            layoutViewAnswers.setVisibility(showAnswers ? View.VISIBLE : View.GONE);
        });

        cbViewAnswers.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int visibility = isChecked ? View.VISIBLE : View.GONE;
            etShowAt.setVisibility(visibility);
            etHideAt.setVisibility(visibility);
            clearShowAt.setVisibility(visibility);
            clearHideAt.setVisibility(visibility);
        });

        cbShowOneQuestion.setOnCheckedChangeListener((buttonView, isChecked) ->
                cbLockQuestions.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        cbAccessCode.setOnCheckedChangeListener((buttonView, isChecked) ->
                layoutAccessCode.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        etShowAt.setOnClickListener(v -> pickDateTime(etShowAt));
        etHideAt.setOnClickListener(v -> pickDateTime(etHideAt));
        etAvailableFrom.setOnClickListener(v -> pickDateTime(etAvailableFrom));
        etDueDate.setOnClickListener(v -> pickDateTime(etDueDate));

        clearShowAt.setOnClickListener(v -> etShowAt.setText(""));
        clearHideAt.setOnClickListener(v -> etHideAt.setText(""));
        clearAvailableFrom.setOnClickListener(v -> etAvailableFrom.setText(""));
        clearDueDate.setOnClickListener(v -> etDueDate.setText(""));
    }

    private void pickDateTime(EditText targetField) {
        Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) ->
                new TimePickerDialog(this, (view1, hour, minute) -> {
                    calendar.set(year, month, day, hour, minute);
                    String formatted = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(calendar.getTime());
                    targetField.setText(formatted);

                    if (targetField == etShowAt) showAtCalendar = calendar;
                    else if (targetField == etHideAt) hideAtCalendar = calendar;
                    else if (targetField == etAvailableFrom) availableFromCalendar = calendar;
                    else if (targetField == etDueDate) dueDateCalendar = calendar;

                }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show(),
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void fetchFacultyIdAndLoadSubjects(String userId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Faculties")
                .whereEqualTo("User_Id", userId)
                .get()
                .addOnSuccessListener(facultySnapshot -> {
                    if (!facultySnapshot.isEmpty()) {
                        facultyId = facultySnapshot.getDocuments().get(0).getId();
                        loadSubjectsForFaculty(facultyId);
                    } else {
                        Toast.makeText(this, "Faculty not found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching faculty ID", e);
                    Toast.makeText(this, "Error fetching faculty", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadSubjectsForFaculty(String facultyId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Faculty_Subjects")
                .whereEqualTo("FacultyId", facultyId)
                .get()
                .addOnSuccessListener(facultySubjects -> {
                    List<String> subjectIdList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : facultySubjects) {
                        String id = doc.getString("SubjectId");
                        if (id != null) subjectIdList.add(id);
                    }

                    if (subjectIdList.isEmpty()) {
                        subjectNames.add("No subjects found");
                        subjectSpinner.setEnabled(false);
                        subjectSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, subjectNames));
                        return;
                    }

                    db.collection("Subjects")
                            .whereIn(FieldPath.documentId(), subjectIdList)
                            .get()
                            .addOnSuccessListener(subjects -> {
                                subjectNames.clear();
                                subjectIds.clear();
                                for (DocumentSnapshot doc : subjects) {
                                    subjectNames.add(doc.getString("Subject_Name"));
                                    subjectIds.add(doc.getId());
                                }

                                subjectSpinner.setEnabled(true);
                                subjectSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, subjectNames));
                                subjectSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                                    @Override
                                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                                        fetchStudentsForSubject(subjectIds.get(position), facultyId);
                                    }

                                    @Override
                                    public void onNothingSelected(AdapterView<?> parent) {}
                                });
                            });
                });
    }

    private void fetchStudentsForSubject(String subjectId, String facultyId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("Subjects").document(subjectId).get()
                .addOnSuccessListener(subjectDoc -> {
                    String semesterId = subjectDoc.getString("Semester_Id");

                    db.collection("Faculties").document(facultyId).get()
                            .addOnSuccessListener(facultyDoc -> {
                                String instituteId = facultyDoc.getString("InstituteId");

                                db.collection("Students")
                                        .whereEqualTo("Semester_Id", semesterId)
                                        .whereEqualTo("Institute_Id", instituteId)
                                        .get()
                                        .addOnSuccessListener(students -> {
                                            studentNames.clear();
                                            studentNameToIdMap.clear();

                                            for (DocumentSnapshot studentDoc : students) {
                                                String name = studentDoc.getString("Name");
                                                if (name != null) {
                                                    studentNames.add(name);
                                                    studentNameToIdMap.put(name, studentDoc.getId());
                                                }
                                            }

                                            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                                                    android.R.layout.simple_list_item_multiple_choice, studentNames);
                                            lvStudents.setAdapter(adapter);

                                            btnSelectAll.setOnClickListener(v -> {
                                                for (int i = 0; i < adapter.getCount(); i++) {
                                                    lvStudents.setItemChecked(i, true);
                                                }
                                            });
                                        });
                            });
                });
    }

    private void onSaveClicked() {
        String title = etTitle.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();
        String selectedSubject = subjectSpinner.getSelectedItem() != null ? subjectSpinner.getSelectedItem().toString() : null;
        String percentageStr = etPassingPercentage.getText().toString().trim();


        // Title validation
        if (title.isEmpty()) {
            etTitle.setError("Title is required");
            etTitle.requestFocus();
            return;
        }
        //Passing percentage validation
        if (percentageStr.isEmpty()) {
            etPassingPercentage.setError("Percentage is required");
            etPassingPercentage.requestFocus();
            return;
        }

        // Subject validation
        if (selectedSubject == null || selectedSubject.equals("No subjects found")) {
            Toast.makeText(this, "Please select a valid subject", Toast.LENGTH_SHORT).show();
            return;
        }

        // Time limit validation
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

        // Multiple attempts validation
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

        // Access code validation
        if (cbAccessCode.isChecked()) {
            String code = etAccessCode.getText().toString().trim();
            if (code.isEmpty()) {
                etAccessCode.setError("Access code required");
                etAccessCode.requestFocus();
                return;
            }
        }

        // Show/Hide answers datetime validation
        if (cbViewResponses.isChecked() && cbViewAnswers.isChecked()) {
            if (etShowAt.getText().toString().trim().isEmpty() || etHideAt.getText().toString().trim().isEmpty()) {
                Toast.makeText(this, "Show/Hide correct answer datetime is required", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // Available From datetime validation
        if (etAvailableFrom.getText().toString().trim().isEmpty()) {
            etAvailableFrom.setError("Start datetime required");
            etAvailableFrom.requestFocus();
            return;
        }

        // Due Date validation
        if (etDueDate.getText().toString().trim().isEmpty()) {
            etDueDate.setError("Due datetime required");
            etDueDate.requestFocus();
            return;
        }

        // Save quiz data in SharedPreferences
        saveQuizData();
    }


    private void saveQuizData() {
        SharedPreferences prefs = getSharedPreferences("QuizData", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putString("title", etTitle.getText().toString());
        editor.putString("instructions", etInstructions.getText().toString());
        editor.putString("subjectId", subjectIds.get(subjectSpinner.getSelectedItemPosition()));
        editor.putString("facultyId", facultyId);

        editor.putBoolean("shuffleAnswers", cbShuffleAnswers.isChecked());
        editor.putBoolean("timeLimitEnabled", cbTimeLimit.isChecked());
        editor.putString("timeLimit", etTimeLimit.getText().toString());
        editor.putString("passingPercentage", etPassingPercentage.getText().toString());

        editor.putBoolean("multipleAttempts", cbMultipleAttempts.isChecked());
        editor.putString("attempts", etAttempts.getText().toString());
        editor.putString("scoreStrategy", spinnerScoreType.getSelectedItem().toString());

        editor.putBoolean("viewResponses", cbViewResponses.isChecked());
        editor.putBoolean("viewAnswers", cbViewAnswers.isChecked());
        editor.putString("showAt", etShowAt.getText().toString());
        editor.putString("hideAt", etHideAt.getText().toString());

        editor.putBoolean("showOneQuestion", cbShowOneQuestion.isChecked());
        editor.putBoolean("lockQuestions", cbLockQuestions.isChecked());

        editor.putBoolean("requireAccessCode", cbAccessCode.isChecked());
        editor.putString("accessCode", etAccessCode.getText().toString());

        editor.putString("availableFrom", etAvailableFrom.getText().toString());
        editor.putString("dueDate", etDueDate.getText().toString());

        // Selected students
        Set<String> selectedStudentIds = new HashSet<>();
        for (int i = 0; i < lvStudents.getCount(); i++) {
            if (lvStudents.isItemChecked(i)) {
                String name = studentNames.get(i);
                selectedStudentIds.add(studentNameToIdMap.get(name));
            }
        }
        editor.putStringSet("selectedStudentIds", selectedStudentIds);

        editor.apply();
        Intent intent = new Intent(this, AddQuestionsActivity.class);
        startActivity(intent);
    }
}