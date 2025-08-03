package com.example.finalexam.Faculty;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentResponsesFragment extends Fragment {
    private String quizId;
    private FirebaseFirestore db;
    private LinearLayout layoutResponses;

    public StudentResponsesFragment(String quizId) {
        this.quizId = quizId;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_student_responses, container, false);
        layoutResponses = view.findViewById(R.id.layoutStudentResponses);
        db = FirebaseFirestore.getInstance();

        loadResponses();

        return view;
    }

    private void loadResponses() {
        db.collection("Student_response")
                .whereEqualTo("quiz_id", quizId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (QueryDocumentSnapshot studentDoc : snapshot) {
                        String studentId = studentDoc.getString("studentId");
                        List<Map<String, Object>> answers = (List<Map<String, Object>>) studentDoc.get("question_answers");

                        if (answers == null) continue;

                        db.collection("Students").document(studentId).get().addOnSuccessListener(studentSnap -> {
                            String studentName = studentSnap.getString("Name");
                            if (studentName == null) studentName = "Unknown Student";

                            // Create a card-style container
                            LinearLayout studentCard = new LinearLayout(getContext());
                            studentCard.setOrientation(LinearLayout.VERTICAL);
                            studentCard.setPadding(24, 24, 24, 24);

                            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                            );
                            cardParams.setMargins(16, 16, 16, 16);
                            studentCard.setLayoutParams(cardParams);
                            studentCard.setBackground(ContextCompat.getDrawable(getContext(), R.drawable.card_background));

                            // Add student name
                            TextView tvStudentHeader = new TextView(getContext());
                            tvStudentHeader.setText("Student: " + studentName);
                            tvStudentHeader.setTextSize(18f);
                            tvStudentHeader.setTypeface(null, Typeface.BOLD);
                            tvStudentHeader.setPadding(0, 0, 0, 16);
                            studentCard.addView(tvStudentHeader);

                            // Add answers inside the card
                            for (Map<String, Object> answer : answers) {
                                String questionId = (String) answer.get("question_id");
                                String studentAnswer = (String) answer.get("answer");

                                db.collection("Questions").document(questionId).get().addOnSuccessListener(questionSnap -> {
                                    String questionText = questionSnap.getString("text");

                                    TextView tvResponse = new TextView(getContext());
                                    tvResponse.setText("Q: " + questionText + "\nAnswer: " + studentAnswer);
                                    tvResponse.setPadding(0, 0, 0, 16);
                                    studentCard.addView(tvResponse);
                                });
                            }

                            // Finally, add the card to the main layout
                            layoutResponses.addView(studentCard);
                        });
                    }
                });
    }


}
