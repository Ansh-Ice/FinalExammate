package com.example.finalexam.Student;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.view.WindowManager;
import android.content.pm.ActivityInfo;
import android.os.Build;
import com.example.finalexam.R;
import com.example.finalexam.Student_DashboardActivity;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.*;

import java.util.*;

public class QuizQuestionActivity extends AppCompatActivity {

    TextView questionText, questionNumber, timerText;
    Button nextButton, previousButton, submitButton;
    RadioGroup radioGroup;
    EditText answerEditText;
    boolean shuffleAnswers = false;
    private FirebaseFirestore db;
    String quizId, currentQuestionId, accessCode;
    List<String> questionIds = new ArrayList<>();
    List<String> answers = new ArrayList<>();
    List<String> questionTexts = new ArrayList<>();
    List<String> questionTypes = new ArrayList<>();
    String studentId;
    int currentIndex = 0;
    long timeRemaining;
    boolean hideAnswersAt = false;

    CountDownTimer countDownTimer;
    String userId;
    boolean timeLimitEnabled, accessCodeEnabled;
    long timeLimit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preventScreenshotsAndRecording();
        setContentView(R.layout.activity_quiz_question);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
        }
        questionText = findViewById(R.id.questionText);
        questionNumber = findViewById(R.id.questionNumber);
        timerText = findViewById(R.id.timerText);
        nextButton = findViewById(R.id.nextButton);
        previousButton = findViewById(R.id.previousButton);
        submitButton = findViewById(R.id.submitButton);
        radioGroup = findViewById(R.id.radioGroup);
        answerEditText = findViewById(R.id.answerEditText);

        db = FirebaseFirestore.getInstance();
        quizId = getIntent().getStringExtra("quizId");
        timeLimit = getIntent().getLongExtra("timeLimit", 0);
        timeLimitEnabled = getIntent().getBooleanExtra("time_limit_enabled", false);

        userId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("UserId", "");
        getStudentIdByUserId(userId);

        if (quizId == null || quizId.isEmpty()) {
            Toast.makeText(this, "Quiz ID missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Log.d("QUIZ_LOG", "Quiz ID: " + quizId);
        fetchQuizSettings();

        nextButton.setOnClickListener(v -> {
            storeAnswer();
            if (currentIndex < questionIds.size() - 1) {
                currentIndex++;
                loadQuestion(questionIds.get(currentIndex));
            }
        });

        previousButton.setOnClickListener(v -> {
            storeAnswer();
            if (currentIndex > 0) {
                currentIndex--;
                loadQuestion(questionIds.get(currentIndex));
            }
        });

        submitButton.setOnClickListener(v -> {
            storeAnswer();
            showReviewDialog(); // Triggering review dialog before submitting
        });
    }
    private void preventScreenshotsAndRecording() {
        // 1. Block screenshots and screen recording
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );

        // 2. Lock orientation to portrait
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        // 3. Show security warning
        Toast.makeText(this,
                "Security: Screenshots and screen recording are disabled",
                Toast.LENGTH_LONG).show();
    }
// In your QuizQuestionActivity.java

    @SuppressLint("MissingSuperCall")
    @Override
    public void onBackPressed() {
        // Create an alert dialog to warn users
        new AlertDialog.Builder(this)
                .setTitle("Warning")
                .setMessage("You cannot go back during the quiz. Do you want to submit now?")
                .setPositiveButton("Submit Quiz", (dialog, which) -> {
                    // Force submit if they choose to
                    submitQuizToFirebase();
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    // Do nothing - keeps them in the quiz
                    dialog.dismiss();
                })
                .setCancelable(false) // Prevent dismissing by tapping outside
                .show();
    }
    // Add this to prevent recent apps button usage
    // Optional: Also disable the recent apps button
    @Override
    protected void onPause() {
        super.onPause();
        // Show warning if user tries to leave via recent apps
        Toast.makeText(this, "Return to the quiz immediately!", Toast.LENGTH_SHORT).show();

        if (!mIsQuizSubmitted) {
            if (!mIsWarningShown) {
                // First time - show warning
                mIsWarningShown = true;
                Toast.makeText(this, "Warning: Don't leave the quiz! Next time it will auto-submit.",
                        Toast.LENGTH_LONG).show();
            } else {
                // Second time - auto submit
                mIsQuizSubmitted = true;
                submitQuizToFirebase();
                finish();
            }
        }
    }
    @Override
    protected void onResume() {
        super.onResume();
        // Reapply security when activity resumes
        preventScreenshotsAndRecording();
        if (!mIsQuizSubmitted) {
            mIsWarningShown = false;
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) {
            // Warn when app loses focus
            Toast.makeText(this,
                    "Warning: Don't switch apps during the quiz!",
                    Toast.LENGTH_SHORT).show();
            Toast.makeText(this, "Please return to the quiz", Toast.LENGTH_LONG).show();

        }
    }

    // Add these variables to your class
    private boolean mIsWarningShown = false;
    private boolean mIsQuizSubmitted = false;


    @Override
    protected void onStop() {
        super.onStop();
        // Additional protection if needed
        if (!mIsQuizSubmitted && mIsWarningShown) {
            mIsQuizSubmitted = true;
            submitQuizToFirebase();
            finish();
        }
    }


    // Add this to reset flags if user returns to quiz

    private void fetchQuizSettings() {
        db.collection("Quizzes").document(quizId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        accessCodeEnabled = Boolean.TRUE.equals(doc.getBoolean("access_code_enabled"));
                        accessCode = doc.getString("access_code");
                        Log.d("QUIZ_LOG", "Access code enabled: " + accessCodeEnabled);
                        shuffleAnswers = Boolean.TRUE.equals(doc.getBoolean("shuffle_answers"));
                        hideAnswersAt = Boolean.TRUE.equals(doc.getBoolean("view_answers"));

                        if (accessCodeEnabled) showAccessCodeDialog();
                        else startQuiz();
                    } else {
                        Log.e("QUIZ_LOG", "Quiz document not found");
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("QUIZ_LOG", "Failed to fetch quiz settings", e);
                    finish();
                });
    }

    private void showAccessCodeDialog() {
        EditText input = new EditText(this);
        input.setHint("Enter access code");

        new AlertDialog.Builder(this)
                .setTitle("Access Code Required")
                .setMessage("Please enter the quiz access code.")
                .setCancelable(false)
                .setView(input)
                .setPositiveButton("Submit", (dialog, which) -> {
                    String entered = input.getText().toString().trim();
                    Log.d("QUIZ_LOG", "Entered access code: " + entered);
                    if (entered.equals(accessCode)) {
                        Toast.makeText(this, "Access Granted", Toast.LENGTH_SHORT).show();
                        startQuiz();
                    } else {
                        Toast.makeText(this, "Incorrect code", Toast.LENGTH_SHORT).show();
                        showAccessCodeDialog();
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> finish())
                .show();
    }

    private void startQuiz() {
        if (timeLimitEnabled && timeLimit > 0) {
            timerText.setVisibility(View.VISIBLE);
            startTimer(timeLimit * 60 * 1000);
        } else {
            timerText.setVisibility(View.GONE);
        }

        loadQuestions();
    }

    private void startTimer(long millis) {
        countDownTimer = new CountDownTimer(millis, 1000) {
            public void onTick(long millisUntilFinished) {
                int min = (int) (millisUntilFinished / 1000) / 60;
                int sec = (int) (millisUntilFinished / 1000) % 60;
                timerText.setText(String.format("%02d:%02d", min, sec));
            }

            public void onFinish() {
                Log.d("QUIZ_LOG", "Timer finished");
                Toast.makeText(QuizQuestionActivity.this, "Time's up!", Toast.LENGTH_SHORT).show();
                submitQuizToFirebase();
            }
        }.start();
    }

    private void loadQuestions() {
        db.collection("Quiz_Questions").whereEqualTo("quiz_id", quizId)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        DocumentSnapshot doc = query.getDocuments().get(0);
                        questionIds = (List<String>) doc.get("question_ids");
                        Log.d("QUIZ_LOG", "Question IDs loaded: " + questionIds);

                        if (questionIds != null && !questionIds.isEmpty()) {
                            for (int i = 0; i < questionIds.size(); i++) {
                                answers.add("");
                                questionTypes.add("");
                                questionTexts.add("");
                            }
                            loadQuestion(questionIds.get(0));
                        } else {
                            Toast.makeText(this, "No questions found", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    } else {
                        Log.e("QUIZ_LOG", "Quiz structure not found");
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("QUIZ_LOG", "Error loading question structure", e);
                    finish();
                });
    }

    private void loadQuestion(String qid) {
        currentQuestionId = qid;
        Log.d("QUIZ_LOG", "Loading question ID: " + qid);

        db.collection("Questions").document(qid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String question = doc.getString("text");
                        String type = doc.getString("type");

                        Log.d("QUIZ_LOG", "Question loaded: " + question);
                        Log.d("QUIZ_LOG", "Question type: " + type);

                        questionTexts.set(currentIndex, question);
                        questionTypes.set(currentIndex, type);
                        questionText.setText(question != null ? question : "No Question");
                        questionNumber.setText("Question " + (currentIndex + 1) + " of " + questionIds.size());

                        setupUI(type);
                        updateNavigationButtons();
                    } else {
                        questionText.setText("Question not found");
                        Log.e("QUIZ_LOG", "Question document missing");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("QUIZ_LOG", "Failed to load question", e);
                    questionText.setText("Error loading question");
                });
    }

    private void setupUI(String type) {
        radioGroup.removeAllViews();
        radioGroup.setVisibility(View.GONE);
        answerEditText.setText("");
        answerEditText.setVisibility(View.GONE);

        switch (type) {
            case "True/False":
                radioGroup.setVisibility(View.VISIBLE);
                radioGroup.addView(newRadioButton("True"));
                radioGroup.addView(newRadioButton("False"));
                break;

            case "Multiple Choice":
                radioGroup.setVisibility(View.VISIBLE);
                db.collection("Options").whereEqualTo("question_id", currentQuestionId)
                        .get()
                        .addOnSuccessListener(options -> {
                            List<String> optionTexts = new ArrayList<>();
                            for (DocumentSnapshot option : options) {
                                String text = option.getString("text");
                                if (text != null) optionTexts.add(text);
                            }

                            if (shuffleAnswers) {
                                Collections.shuffle(optionTexts);
                            }

                            for (String text : optionTexts) {
                                radioGroup.addView(newRadioButton(text));
                            }

                            restoreAnswer();
                        });
                return;

            case "One Word Answer":
            case "Fill in the Blank":
                answerEditText.setVisibility(View.VISIBLE);
                break;
        }

        restoreAnswer();
    }

    private RadioButton newRadioButton(String text) {
        RadioButton rb = new RadioButton(this);
        rb.setText(text);
        return rb;
    }

    private void restoreAnswer() {
        String ans = answers.get(currentIndex);
        if (ans == null || ans.isEmpty() || ans.equals("No answer selected")) return;

        String type = questionTypes.get(currentIndex);
        if (type.equals("True/False") || type.equals("Multiple Choice")) {
            for (int i = 0; i < radioGroup.getChildCount(); i++) {
                RadioButton rb = (RadioButton) radioGroup.getChildAt(i);
                if (rb.getText().toString().equals(ans)) {
                    rb.setChecked(true);
                    break;
                }
            }
        } else {
            answerEditText.setText(ans);
        }
    }

    private void storeAnswer() {
        if (currentIndex >= questionTypes.size()) return;

        String type = questionTypes.get(currentIndex);
        String ans = "";

        if (type.equals("True/False") || type.equals("Multiple Choice")) {
            int selectedId = radioGroup.getCheckedRadioButtonId();
            if (selectedId != -1) {
                RadioButton selected = findViewById(selectedId);
                ans = selected.getText().toString();
            }
        } else {
            ans = answerEditText.getText().toString().trim();
        }

        answers.set(currentIndex, ans.isEmpty() ? "No answer selected" : ans);
        Log.d("QUIZ_LOG", "Stored answer for Q" + (currentIndex + 1) + ": " + answers.get(currentIndex));
    }

    private void updateNavigationButtons() {
        nextButton.setVisibility(currentIndex == questionIds.size() - 1 ? View.GONE : View.VISIBLE);
        submitButton.setVisibility(currentIndex == questionIds.size() - 1 ? View.VISIBLE : View.GONE);
    }

    private void showReviewDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Review Your Answers")
                .setMessage("Would you like to review your answers before submitting?")
                .setCancelable(false)
                .setPositiveButton("Submit Quiz", (dialog, which) -> submitQuizToFirebase())
                .setNegativeButton("Cancel", null)
                .show();
    }
    private void getStudentIdByUserId(String userId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Query the "Students" collection using the userId to get a single student document
        db.collection("Students")
                .whereEqualTo("User_Id", userId)  // Query by userId
                .limit(1)  // Ensure only one document is returned
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        // Extract the first document found
                        DocumentSnapshot documentSnapshot = queryDocumentSnapshots.getDocuments().get(0);

                        // Get the student ID (document ID or a field inside the document)
                         studentId = documentSnapshot.getId();  // This is the student ID if you use the document ID
                        // Or, if studentId is stored as a field, use:
                        // String studentId = documentSnapshot.getString("studentId");

                        // Now you can use the studentId, for example, displaying it
                        Toast.makeText(this, "Student ID: " + studentId, Toast.LENGTH_LONG).show();
                    } else {
                        // No document found for the given userId
                        Toast.makeText(this, "No student found with the given user ID", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    // Handle any error
                    Toast.makeText(this, "Error retrieving student ID: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }



    private void submitQuizToFirebase() {
        Log.d("QUIZ_LOG", "Submitting quiz answers to Firebase");

        try {
            String currentUser = userId;
            if (currentUser == null) {
                Log.e("QUIZ_LOG", "User not logged in. Cannot submit quiz.");
                Toast.makeText(this, "Please login again to submit quiz.", Toast.LENGTH_LONG).show();
                return;
            }

            FirebaseFirestore db = FirebaseFirestore.getInstance();

            // Build the basic submission data
            Map<String, Object> submissionData = new HashMap<>();
            submissionData.put("studentId", studentId);
            submissionData.put("quiz_id", quizId);
            submissionData.put("timestamp", FieldValue.serverTimestamp());
            submissionData.put("submissionTime", System.currentTimeMillis());
            submissionData.put("quizStatus", "Completed");

            // Store question-answer pairs in the submission data
            List<Map<String, Object>> questionsWithAnswers = new ArrayList<>();
            for (int i = 0; i < questionIds.size(); i++) {
                Map<String, Object> qaPair = new HashMap<>();
                qaPair.put("question_id", questionIds.get(i));
                qaPair.put("answer", answers.get(i));
                questionsWithAnswers.add(qaPair);
            }
            submissionData.put("question_answers", questionsWithAnswers);

            // Calculate score by checking each student's answer
            // Use a mutable array for accumulating points
            final int[] totalPoints = {0};
            List<Task<?>> scoreTasks = new ArrayList<>();

            // For every question, check correctness and add points if correct
            for (int i = 0; i < questionIds.size(); i++) {
                final String qId = questionIds.get(i);
                final String studentAnswer = answers.get(i);

                // Query the Options collection to see if the student's answer is correct
                Task<QuerySnapshot> optionQuery = db.collection("Options")
                        .whereEqualTo("question_id", qId)
                        .whereEqualTo("text", studentAnswer)
                        .get()
                        .continueWithTask(task -> {
                            if (task.isSuccessful()) {
                                QuerySnapshot snapshot = task.getResult();
                                if (snapshot != null && !snapshot.isEmpty()) {
                                    DocumentSnapshot optionDoc = snapshot.getDocuments().get(0);
                                    Boolean isCorrect = optionDoc.getBoolean("is_correct");
                                    // If the answer is correct, query the Questions collection for points
                                    if (isCorrect != null && isCorrect) {
                                        return db.collection("Questions")
                                                .document(qId) // Assumes document ID equals question ID
                                                .get()
                                                .continueWith(innerTask -> {
                                                    if (innerTask.isSuccessful()) {
                                                        DocumentSnapshot questionDoc = innerTask.getResult();
                                                        if (questionDoc != null && questionDoc.exists()) {
                                                            Long points = questionDoc.getLong("points");
                                                            if (points != null) {
                                                                totalPoints[0] += points.intValue();
                                                            }
                                                        }
                                                    }
                                                    return null; // Return value isn't used; side-effect only.
                                                });
                                    }
                                }
                            }
                            return Tasks.forResult(null); // Continue even if the answer is wrong
                        });

                scoreTasks.add(optionQuery);
            }

            // Wait for all score-related queries to complete
            Tasks.whenAll(scoreTasks)
                    .addOnSuccessListener(aVoid -> {
                        // After computing the total score, add it to submissionData
                        submissionData.put("score", totalPoints[0]);

                        // Now submit the complete submissionData to Firestore
                        db.collection("Student_response")
                                .add(submissionData)
                                .addOnSuccessListener(documentReference -> {
                                    Log.d("QUIZ_LOG", "Quiz submitted with score: " + totalPoints[0]);
                                    updateQuizStatusForStudent(); // Update status after successful submission
                                    Toast.makeText(this, "Quiz Submitted", Toast.LENGTH_SHORT).show();

                                    if (hideAnswersAt == false) {
                                        startActivity(new Intent(this, Student_DashboardActivity.class));
                                    } else {
                                        Intent intent = new Intent(this, QuizAnswersActivity.class);
                                        intent.putExtra("quizId", quizId);
                                        intent.putExtra("studentId", studentId);
                                        startActivity(intent);
                                    }
                                    finish();
                                })

                                .addOnFailureListener(e -> {
                                    Log.e("QUIZ_LOG", "Submission failed", e);
                                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e("QUIZ_LOG", "Score computation failed", e);
                        Toast.makeText(this, "Error while computing score: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });

        } catch (Exception e) {
            Log.e("QUIZ_LOG", "Exception: ", e);
            Toast.makeText(this, "Unexpected error", Toast.LENGTH_SHORT).show();
        }
    }

    // Method to update the quiz status after submission
    private void updateQuizStatusForStudent() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("Students_Quizzes")
                .whereEqualTo("Student_Id", studentId)
                .whereEqualTo("Quiz_Id", quizId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        // Update the existing document
                        DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                        doc.getReference()
                                .update(
                                        "Status", "Complete",
                                        "Created_At", FieldValue.serverTimestamp()
                                )
                                .addOnSuccessListener(aVoid ->
                                        Log.d("QUIZ_LOG", "Status updated to Complete"))
                                .addOnFailureListener(e ->
                                        Log.e("QUIZ_LOG", "Update failed", e));
                    } else {
                        // Optionally create a new document if it doesn't exist
                        Map<String, Object> newQuizStatus = new HashMap<>();
                        newQuizStatus.put("studentId", studentId);
                        newQuizStatus.put("quizId", quizId);
                        newQuizStatus.put("Status", "Complete");
                        newQuizStatus.put("completedAt", FieldValue.serverTimestamp());

                        db.collection("Students_Quizzes")
                                .add(newQuizStatus)
                                .addOnSuccessListener(docRef ->
                                        Log.d("QUIZ_LOG", "New status document created"))
                                .addOnFailureListener(e ->
                                        Log.e("QUIZ_LOG", "Failed to create document", e));
                    }
                })
                .addOnFailureListener(e ->
                        Log.e("QUIZ_LOG", "Query failed", e));
    }


}
