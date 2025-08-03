package com.example.finalexam.Faculty;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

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

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import android.app.ProgressDialog;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.snackbar.Snackbar;

public class SubjectDetailsFragment extends Fragment {

    private ListView listView;
    private Button createQuizBtn;
    private LinearLayout emptyLayout;
    private FirebaseFirestore db;
    private SharedPreferences sharedPref;
    private String facultyId, subjectId;
    private Calendar showAtCalendar, hideAtCalendar, availableFromCalendar, dueDateCalendar;
    private EditText etAccessCode, etAvailableFrom, etDueDate;


    private EditText etShowAt, etHideAt;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_subject_details, container, false);

        listView = view.findViewById(R.id.quiz_list_view);
        createQuizBtn = view.findViewById(R.id.btn_create_quiz);
        emptyLayout = view.findViewById(R.id.empty_layout);

        db = FirebaseFirestore.getInstance();
        sharedPref = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        facultyId = sharedPref.getString("facultyId", null);

        if (getArguments() != null) {
            subjectId = getArguments().getString("subjectId");
            Log.d("SubjectDetails", "SubjectId: " + subjectId);
        }

        loadQuizzes();

        createQuizBtn.setOnClickListener(v -> {
            Intent i = new Intent(getActivity(), CreateQuizActivity.class);
            startActivity(i);
        });

        return view;
    }

    private void loadQuizzes() {
        if (subjectId == null) return;

        db.collection("Quizzes")
                .whereEqualTo("faculty_id", facultyId)
                .whereEqualTo("subject_id", subjectId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<DocumentSnapshot> quizDocs = new ArrayList<>(snapshot.getDocuments());

                    if (quizDocs.isEmpty()) {
                        listView.setVisibility(View.GONE);
                        emptyLayout.setVisibility(View.VISIBLE);
                    } else {
                        QuizListAdapter adapter = new QuizListAdapter(requireContext(), quizDocs, new QuizListAdapter.OnQuizActionListener() {
                            @Override
                            public void onEdit(DocumentSnapshot quiz) {
                                showEditQuizDialog(quiz);
                            }
                            @Override
                            public void onDelete(DocumentSnapshot quiz) {
                                String quizId = quiz.getId();

                                ProgressDialog progressDialog = new ProgressDialog(requireContext());
                                progressDialog.setMessage("Deleting quiz...");
                                progressDialog.setCancelable(false);
                                progressDialog.show();

                                // Delete Student_Quizzes
                                db.collection("Student_Quizzes")
                                        .whereEqualTo("quiz_id", quizId)
                                        .get()
                                        .addOnSuccessListener(studentSnapshots -> {
                                            for (DocumentSnapshot doc : studentSnapshots) {
                                                db.collection("Student_Quizzes").document(doc.getId()).delete();
                                            }

                                            // Delete Quiz_Questions
                                            db.collection("Quiz_Questions")
                                                    .whereEqualTo("quiz_id", quizId)
                                                    .get()
                                                    .addOnSuccessListener(questionSnapshots -> {
                                                        for (DocumentSnapshot doc : questionSnapshots) {
                                                            db.collection("Quiz_Questions").document(doc.getId()).delete();
                                                        }

                                                        // Delete the quiz
                                                        db.collection("Quizzes").document(quizId)
                                                                .delete()
                                                                .addOnSuccessListener(aVoid -> {
                                                                    progressDialog.dismiss();
                                                                    quizDocs.remove(quiz);
                                                                    listView.setAdapter(new QuizListAdapter(requireContext(), quizDocs, this));

                                                                    Snackbar.make(listView, "Quiz deleted successfully", Snackbar.LENGTH_LONG).show();
                                                                })
                                                                .addOnFailureListener(e -> {
                                                                    progressDialog.dismiss();
                                                                    Snackbar.make(listView, "Failed to delete quiz", Snackbar.LENGTH_LONG).show();
                                                                });
                                                    });
                                        });
                            }

                            public void onViewResult(DocumentSnapshot quiz) {
                                Intent intent = new Intent(requireContext(), QuizResultActivity.class);
                                intent.putExtra("quiz_id", quiz.getId());
                                intent.putExtra("quiz_title", quiz.getString("title"));
                                startActivity(intent);
                            }
                        });

                        listView.setAdapter(adapter);
                        listView.setVisibility(View.VISIBLE);
                        emptyLayout.setVisibility(View.GONE);
                    }
                });
    }
    private void showEditQuizDialog(DocumentSnapshot quizDoc) {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        View dialogView = inflater.inflate(R.layout.dialog_edit_quiz, null);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setView(dialogView);

        EditText etQuizTitle = dialogView.findViewById(R.id.etQuizTitle);
        EditText etQuizInstructions = dialogView.findViewById(R.id.etQuizInstructions);
        EditText etTimeLimit = dialogView.findViewById(R.id.etTimeLimit);
        EditText etPassingPercentage = dialogView.findViewById(R.id.etPassingPercentage);
        EditText etMaxAttempts = dialogView.findViewById(R.id.etMaxAttempts);
        Spinner spinnerScoreStrategy = dialogView.findViewById(R.id.spinnerScoreStrategy);
        EditText etShowAt = dialogView.findViewById(R.id.etShowCorrectAt);
        EditText etHideAt = dialogView.findViewById(R.id.etHideCorrectAt);
        EditText etAccessCode = dialogView.findViewById(R.id.etAccessCode);

        CheckBox cbShuffleAnswers = dialogView.findViewById(R.id.cbShuffleAnswers);
        CheckBox cbTimeLimit = dialogView.findViewById(R.id.cbTimeLimit);
        CheckBox cbMultipleAttempts = dialogView.findViewById(R.id.cbMultipleAttempts);
        CheckBox cbViewResponses = dialogView.findViewById(R.id.cbSeeResponses);
        CheckBox cbViewAnswers = dialogView.findViewById(R.id.cbSeeCorrectAnswers);
        CheckBox cbShowOneQuestion = dialogView.findViewById(R.id.cbOneQuestionAtATime);
        CheckBox cbLockQuestions = dialogView.findViewById(R.id.cbLockQuestionAfterAnswer);
        CheckBox cbAccessCode = dialogView.findViewById(R.id.cbRequireAccessCode);

        LinearLayout layoutTimeLimit = dialogView.findViewById(R.id.layoutTimeLimit);
        LinearLayout layoutAttempts = dialogView.findViewById(R.id.layoutMultipleAttempts);
        LinearLayout layoutViewAnswers = dialogView.findViewById(R.id.layoutSeeCorrectAnswersGroup);
        LinearLayout layoutAccessCode = dialogView.findViewById(R.id.layoutAccessCode);

        TextView clearShowAt = dialogView.findViewById(R.id.tvClearShowCorrect);
        TextView clearHideAt = dialogView.findViewById(R.id.tvClearHideCorrect);

        // Pre-fill values
        etQuizTitle.setText(quizDoc.getString("title"));
        etQuizInstructions.setText(quizDoc.getString("instructions"));
        cbShuffleAnswers.setChecked(quizDoc.getBoolean("shuffle_answers") != null && quizDoc.getBoolean("shuffle_answers"));

        boolean hasTimeLimit = quizDoc.contains("time_limit") && quizDoc.get("time_limit") != null;
        cbTimeLimit.setChecked(hasTimeLimit);
        etTimeLimit.setText(hasTimeLimit ? String.valueOf(quizDoc.getLong("time_limit")) : "");
        layoutTimeLimit.setVisibility(hasTimeLimit ? View.VISIBLE : View.GONE);

        boolean multipleAttempts = quizDoc.getBoolean("multiple_attempts") != null && quizDoc.getBoolean("multiple_attempts");
        cbMultipleAttempts.setChecked(multipleAttempts);
        layoutAttempts.setVisibility(multipleAttempts ? View.VISIBLE : View.GONE);


        cbViewResponses.setChecked(quizDoc.getBoolean("view_responses") != null && quizDoc.getBoolean("view_responses"));
        boolean showAnswers = cbViewResponses.isChecked() && !multipleAttempts;
        layoutViewAnswers.setVisibility(showAnswers ? View.VISIBLE : View.GONE);

        cbViewAnswers.setChecked(quizDoc.getBoolean("see_correct_answers") != null && quizDoc.getBoolean("see_correct_answers"));

        etShowAt.setText(quizDoc.getString("show_answers_at"));
        etHideAt.setText(quizDoc.getString("hide_answers_at"));

        cbShowOneQuestion.setChecked(quizDoc.getBoolean("one_question_at_a_time") != null && quizDoc.getBoolean("one_question_at_a_time"));
        cbLockQuestions.setVisibility(cbShowOneQuestion.isChecked() ? View.VISIBLE : View.GONE);
        cbLockQuestions.setChecked(quizDoc.getBoolean("lock_questions") != null && quizDoc.getBoolean("lock_questions"));

        boolean requireAccessCode = quizDoc.getBoolean("access_code_enabled") != null && quizDoc.getBoolean("access_code_enabled");
        cbAccessCode.setChecked(requireAccessCode);
        layoutAccessCode.setVisibility(requireAccessCode ? View.VISIBLE : View.GONE);
        etAccessCode.setText(quizDoc.getString("access_code"));

        cbTimeLimit.setOnCheckedChangeListener((btn, isChecked) -> layoutTimeLimit.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        cbMultipleAttempts.setOnCheckedChangeListener((btn, isChecked) -> {
            layoutAttempts.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked) {
                layoutViewAnswers.setVisibility(View.GONE);
                cbViewAnswers.setChecked(false);
            }
        });
        cbViewResponses.setOnCheckedChangeListener((btn, isChecked) -> {
            boolean show = isChecked && !cbMultipleAttempts.isChecked();
            layoutViewAnswers.setVisibility(show ? View.VISIBLE : View.GONE);
        });
        cbViewAnswers.setOnCheckedChangeListener((btn, isChecked) -> {
            int v = isChecked ? View.VISIBLE : View.GONE;
            etShowAt.setVisibility(v);
            etHideAt.setVisibility(v);
            clearShowAt.setVisibility(v);
            clearHideAt.setVisibility(v);
        });
        cbShowOneQuestion.setOnCheckedChangeListener((btn, isChecked) -> cbLockQuestions.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        cbAccessCode.setOnCheckedChangeListener((btn, isChecked) -> layoutAccessCode.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        etShowAt.setOnClickListener(v -> pickDateTime(etShowAt));
        etHideAt.setOnClickListener(v -> pickDateTime(etHideAt));
        clearShowAt.setOnClickListener(v -> etShowAt.setText(""));
        clearHideAt.setOnClickListener(v -> etHideAt.setText(""));

        builder.setPositiveButton("Update", (dialog, which) -> {
            // Update Firestore with new values
            Map<String, Object> updatedQuiz = new HashMap<>();

            updatedQuiz.put("title", etQuizTitle.getText().toString());
            updatedQuiz.put("instructions", etQuizInstructions.getText().toString());
            updatedQuiz.put("shuffle_answers", cbShuffleAnswers.isChecked());
            updatedQuiz.put("time_limit", cbTimeLimit.isChecked() ? Long.valueOf(etTimeLimit.getText().toString()) : null);
            updatedQuiz.put("multiple_attempts", cbMultipleAttempts.isChecked());
            updatedQuiz.put("view_responses", cbViewResponses.isChecked());
            updatedQuiz.put("view_answers", cbViewAnswers.isChecked());
            updatedQuiz.put("show_answers_at", etShowAt.getText().toString());
            updatedQuiz.put("hide_answers_at", etHideAt.getText().toString());
            updatedQuiz.put("one_question_at_a_time", cbShowOneQuestion.isChecked());
            updatedQuiz.put("lock_questions", cbLockQuestions.isChecked());
            updatedQuiz.put("access_code_enabled", cbAccessCode.isChecked());
            updatedQuiz.put("access_code", cbAccessCode.isChecked() ? etAccessCode.getText().toString() : null);

            // Get reference to the specific quiz document
            DocumentReference quizRef = FirebaseFirestore.getInstance().collection("Quizzes").document(quizDoc.getId());

            // Update the Firestore document
            quizRef.update(updatedQuiz).addOnSuccessListener(aVoid -> {
                // Notify user that the update was successful (maybe with a Toast)
                Toast.makeText(requireContext(), "Quiz updated successfully!", Toast.LENGTH_SHORT).show();
            }).addOnFailureListener(e -> {
                // Notify user of the error (maybe with a Toast)
                Toast.makeText(requireContext(), "Error updating quiz: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void pickDateTime(EditText targetField) {
        Calendar calendar = Calendar.getInstance();

        // Use getActivity() or requireContext() to get the proper context
        new DatePickerDialog(requireContext(), (view, year, month, day) ->
                new TimePickerDialog(requireContext(), (view1, hour, minute) -> {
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

}