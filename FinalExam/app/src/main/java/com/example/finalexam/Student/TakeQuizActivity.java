package com.example.finalexam.Student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class TakeQuizActivity extends AppCompatActivity {

    TextView quizTitleText, quizSubjectText, quizTimeLimitText, quizNumberOfQuestionsText, quizScheduledDate, quizDueDate, quizMessageText;
    Button startQuizButton;

    FirebaseFirestore firestore;
    String quizId,title,subjectId,scheduledDate,dueDate,userId;
    Boolean timeLimitEnabled;
    Long timeLimit;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_take_quiz);

        quizTitleText = findViewById(R.id.quizTitleText);
        quizSubjectText = findViewById(R.id.quizSubjectText);
        quizTimeLimitText = findViewById(R.id.quizTimeLimitText);
        quizNumberOfQuestionsText = findViewById(R.id.quizNumberOfQuestionsText);
        quizScheduledDate = findViewById(R.id.quizScheduledDate);
        quizDueDate = findViewById(R.id.quizDueDate);
        quizMessageText = findViewById(R.id.quizMessageText);
        startQuizButton = findViewById(R.id.startQuizButton);

        firestore = FirebaseFirestore.getInstance();

        quizId = getIntent().getStringExtra("quizId");
        userId = getIntent().getStringExtra("userId");

        if (quizId != null && !quizId.isEmpty()) {
            loadQuizDetails(quizId);
        } else {
            Toast.makeText(this, "Quiz ID not found", Toast.LENGTH_SHORT).show();
            finish();
        }

       click();

    }

    private void loadQuizDetails(String quizId) {
        DocumentReference quizRef = firestore.collection("Quizzes").document(quizId);
        quizRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                 title = documentSnapshot.getString("title");
                 subjectId = documentSnapshot.getString("subject_id");
                 timeLimitEnabled = documentSnapshot.getBoolean("time_limit_enabled");
                 timeLimit = documentSnapshot.getLong("time_limit");
                 scheduledDate = documentSnapshot.getString("available_from");
                 dueDate = documentSnapshot.getString("due_date");

                quizTitleText.setText(title != null ? title : "Quiz Title");
                quizTimeLimitText.setText("Time Limit: " + ((timeLimitEnabled != null && timeLimitEnabled) ? (timeLimit + " min") : "No Time Limit"));
                quizScheduledDate.setText("Scheduled Date: " + (scheduledDate != null ? scheduledDate : "N/A"));
                quizDueDate.setText("Due Date: " + (dueDate != null ? dueDate : "N/A"));

                if (subjectId != null && !subjectId.isEmpty()) {
                    loadSubjectName(subjectId);
                } else {
                    quizSubjectText.setText("Subject: N/A");
                }

                // 👉 Fetch number of questions from Quiz_Questions collection
                FirebaseFirestore firestore = FirebaseFirestore.getInstance();

                firestore.collection("Quiz_Questions")
                        .whereEqualTo("quiz_id", quizId)  // Match the quizId field, not the document ID
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            if (!queryDocumentSnapshots.isEmpty()) {
                                DocumentSnapshot questionsSnapshot = queryDocumentSnapshots.getDocuments().get(0);

                                List<String> questionIds = (List<String>) questionsSnapshot.get("question_ids");
                                int numberOfQuestions = (questionIds != null) ? questionIds.size() : 0;

                                quizNumberOfQuestionsText.setText("Number of Questions: " + numberOfQuestions);
                            } else {
                                quizNumberOfQuestionsText.setText("Number of Questions: 0");
                            }
                        })
                        .addOnFailureListener(e -> {
                            quizNumberOfQuestionsText.setText("Number of Questions: Load error");
                        });


            } else {
                Toast.makeText(TakeQuizActivity.this, "Quiz not found", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(TakeQuizActivity.this, "Failed to load quiz details", Toast.LENGTH_SHORT).show();
        });
    }

 public void click(){
     startQuizButton.setOnClickListener(v -> {
         Intent intent = new Intent(TakeQuizActivity.this, QuizQuestionActivity.class);
         intent.putExtra("quizId", quizId);
         intent.putExtra("userId", userId);
         intent.putExtra("timeLimit", timeLimit); // pass the quiz ID to the next activity
         intent.putExtra("time_limit_enabled", timeLimitEnabled); // pass the quiz ID to the next activity
         intent.putExtra("scheduledDate", scheduledDate);
         intent.putExtra("dueDate", dueDate);
         startActivity(intent);
     });

 }
    private void loadSubjectName(String subjectId) {
        DocumentReference subjectRef = firestore.collection("Subjects").document(subjectId);
        subjectRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                String subjectName = documentSnapshot.getString("Subject_Name");
                quizSubjectText.setText("Subject: " + (subjectName != null ? subjectName : "N/A"));
            } else {
                quizSubjectText.setText("Subject: Not found");
            }
        }).addOnFailureListener(e -> {
            quizSubjectText.setText("Subject: Load error");
        });
    }
}
