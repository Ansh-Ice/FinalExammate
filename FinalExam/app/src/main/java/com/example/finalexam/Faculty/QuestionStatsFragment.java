package com.example.finalexam.Faculty;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuestionStatsFragment extends Fragment {
    private final String quizId;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public QuestionStatsFragment(String quizId) {
        this.quizId = quizId;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_question_stats, container, false);
        LinearLayout statsContainer = view.findViewById(R.id.statsContainer);
        loadQuestionStats(statsContainer);
        return view;
    }

    private void loadQuestionStats(LinearLayout container) {
        db.collection("Student_response")
                .whereEqualTo("quiz_id", quizId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    Map<String, Map<String, Integer>> answerCountPerQuestion = new HashMap<>();
                    Map<String, Integer> totalResponses = new HashMap<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        List<Map<String, Object>> answers = (List<Map<String, Object>>) doc.get("question_answers");
                        if (answers != null) {
                            for (Map<String, Object> ans : answers) {
                                String qid = (String) ans.get("question_id");
                                String selected = (String) ans.get("answer");

                                answerCountPerQuestion.putIfAbsent(qid, new HashMap<>());
                                Map<String, Integer> optionCounts = answerCountPerQuestion.get(qid);
                                optionCounts.put(selected, optionCounts.getOrDefault(selected, 0) + 1);

                                totalResponses.put(qid, totalResponses.getOrDefault(qid, 0) + 1);
                            }
                        }
                    }

                    for (String questionId : answerCountPerQuestion.keySet()) {
                        db.collection("Questions").document(questionId).get().addOnSuccessListener(questionDoc -> {
                            String questionText = (String) questionDoc.get("text");
                            db.collection("Options")
                                    .whereEqualTo("question_id", questionId)
                                    .get()
                                    .addOnSuccessListener(optionSnapshot -> {
                                        String correctAnswer = null;
                                        List<String> allOptions = new ArrayList<>();

                                        for (QueryDocumentSnapshot opt : optionSnapshot) {
                                            String text = opt.getString("text");
                                            allOptions.add(text);
                                            if (Boolean.TRUE.equals(opt.getBoolean("is_correct"))) {
                                                correctAnswer = text;
                                            }
                                        }

                                        Map<String, Integer> counts = answerCountPerQuestion.get(questionId);
                                        int total = totalResponses.getOrDefault(questionId, 1);

                                        int correctCount = counts.getOrDefault(correctAnswer, 0);
                                        int incorrectCount = total - correctCount;

                                        TextView tv = new TextView(requireContext());
                                        StringBuilder builder = new StringBuilder();

                                        builder.append("\u2022 ").append(questionText).append("\n");

                                        for (String option : allOptions) {
                                            int count = counts.getOrDefault(option, 0);
                                            float percentage = 100f * count / total;
                                            builder.append(String.format(Locale.getDefault(), "    - %s: %.1f%% (%d)\n", option, percentage, count));
                                        }

                                        builder.append(String.format(Locale.getDefault(), "    \u2714 Correct: %.1f%%\n", 100f * correctCount / total));
                                        builder.append(String.format(Locale.getDefault(), "    \u274C Incorrect: %.1f%%\n\n", 100f * incorrectCount / total));

                                        tv.setText(builder.toString());
                                        tv.setPadding(16, 16, 16, 16);
                                        container.addView(tv);
                                    });
                        });
                    }
                });
    }
}
