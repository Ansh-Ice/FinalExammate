package com.example.finalexam.Student;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finalexam.R;
import com.example.finalexam.Student_DashboardActivity;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Map;

public class QuizAnswersActivity extends AppCompatActivity {

    private String quizId;
    private String studentId;
    private TextView answersTextView;
    private Button goToDashboardButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_answers);

        // Get data from Intent
        quizId = getIntent().getStringExtra("quizId");
        studentId = getIntent().getStringExtra("studentId");

        answersTextView = findViewById(R.id.answersTextView);
        goToDashboardButton = findViewById(R.id.goToDashboardButton);

        // Load quiz answers from Firebase
        loadQuizAnswers();

        // Set up the button to go back to Dashboard
        goToDashboardButton.setOnClickListener(v -> {
            Intent intent = new Intent(QuizAnswersActivity.this, Student_DashboardActivity.class);
            startActivity(intent);
            finish(); // Close this activity after navigating
        });
    }

    private void loadQuizAnswers() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Reference to the 'Student_response' collection
        CollectionReference studentResponseRef = db.collection("Student_response");

        // Query to find the document where studentId matches the specific studentId
        studentResponseRef.whereEqualTo("studentId", studentId).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot studentResponseDoc = queryDocumentSnapshots.getDocuments().get(0);
                        Log.d("QUIZ_LOG", "Student Response Document: " + studentResponseDoc.getId());

                        CollectionReference responsesRef = studentResponseDoc.getReference().collection("responses");

                        responsesRef.whereEqualTo("quizId", quizId).get()
                                .addOnSuccessListener(responseSnapshots -> {
                                    Log.d("QUIZ_LOG", "Number of responses: " + responseSnapshots.size());
                                    if (!responseSnapshots.isEmpty()) {
                                        for (DocumentSnapshot responseDoc : responseSnapshots) {
                                            String questionId = responseDoc.getString("questionId");
                                            String studentAnswer = responseDoc.getString("answer");
                                            Log.d("QUIZ_LOG", "Response: " + questionId + " - " + studentAnswer);
                                            fetchQuestionAndAnswer(questionId, studentAnswer);
                                        }
                                    } else {
                                        Log.d("QUIZ_LOG", "No responses found for this quiz");
                                        Toast.makeText(QuizAnswersActivity.this, "No responses found for this quiz", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e("QUIZ_LOG", "Error loading responses", e);
                                    Toast.makeText(QuizAnswersActivity.this, "Error loading responses", Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Log.d("QUIZ_LOG", "Student responses not found");
                        Toast.makeText(QuizAnswersActivity.this, "Student responses not found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("QUIZ_LOG", "Error loading student response document", e);
                    Toast.makeText(QuizAnswersActivity.this, "Error loading student response document", Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchQuestionAndAnswer(String questionId, String studentAnswer) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Fetch the question details from the 'Questions' collection
        DocumentReference questionRef = db.collection("Questions").document(questionId);

        questionRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                String questionText = documentSnapshot.getString("text");

                // Fetch the correct answer for this question from the 'Options' collection
                fetchCorrectAnswer(questionId, studentAnswer, questionText);
            } else {
                Log.d("QUIZ_LOG", "Question not found: " + questionId);
                Toast.makeText(QuizAnswersActivity.this, "Question not found", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> {
            Log.e("QUIZ_LOG", "Error fetching question", e);
            Toast.makeText(QuizAnswersActivity.this, "Error fetching question", Toast.LENGTH_SHORT).show();
        });
    }

    private void fetchCorrectAnswer(String questionId, String studentAnswer, String questionText) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Fetch the correct answer from the 'Options' collection
        DocumentReference optionsRef = db.collection("Options").document(questionId);

        optionsRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                String correctAnswer = documentSnapshot.getString("correctAnswer");

                // Compare the student's answer with the correct one
                boolean isCorrect = studentAnswer.equals(correctAnswer);
                displayAnswer(questionText, studentAnswer, correctAnswer, isCorrect);
            } else {
                Log.d("QUIZ_LOG", "Options not found for this question");
                Toast.makeText(QuizAnswersActivity.this, "Options not found for this question", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> {
            Log.e("QUIZ_LOG", "Error fetching correct answer", e);
            Toast.makeText(QuizAnswersActivity.this, "Error fetching correct answer", Toast.LENGTH_SHORT).show();
        });
    }

    private void displayAnswer(String questionText, String studentAnswer, String correctAnswer, boolean isCorrect) {
        TextView answerTextView = new TextView(QuizAnswersActivity.this);

        // Format the display based on whether the answer is correct or not
        if (isCorrect) {
            answerTextView.setText("Question: " + questionText + "\nYour Answer: " + studentAnswer + "\nCorrect!");
            answerTextView.setTextColor(Color.GREEN);  // Show in green if correct
        } else {
            answerTextView.setText("Question: " + questionText + "\nYour Answer: " + studentAnswer + "\nCorrect Answer: " + correctAnswer);
            answerTextView.setTextColor(Color.RED);  // Show in red if incorrect
        }

        // Add the TextView to the answersLayout
        LinearLayout layout = findViewById(R.id.answersLayout);
        layout.addView(answerTextView);
    }



}