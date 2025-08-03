package com.example.finalexam.Student;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.List;

public class AvailableQuizzesFragment extends Fragment {

    private RecyclerView quizRecyclerView;
    private QuizAdapter quizAdapter;
    private List<QuizModel> quizList;
    private ProgressBar progressBar;
    private TextView noQuizText;

    private FirebaseFirestore db;
    private String userId;
    private static final String TAG = "AvailableQuizzes";


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_available_quizzes, container, false);

        quizRecyclerView = view.findViewById(R.id.quizRecyclerView);
        progressBar = view.findViewById(R.id.quizProgressBar);
        noQuizText = view.findViewById(R.id.noQuizText);

        quizList = new ArrayList<>();
        quizAdapter = new QuizAdapter(quizList, getContext());
        quizRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        quizRecyclerView.setAdapter(quizAdapter);

        db = FirebaseFirestore.getInstance();
        getUserIdAndFetchStudentInfo();

        return view;
    }
    private NetworkChangeReceiver networkChangeReceiver = new NetworkChangeReceiver();
    @Override
    public void onStart() {
        super.onStart();

        if (!ConnectivityUtils.isConnected(requireContext())) {
            startActivity(new Intent(requireContext(), NoInternetActivity.class));
            requireActivity().finish();
            return;
        }

        IntentFilter filter = new IntentFilter("android.net.conn.CONNECTIVITY_CHANGE");
        requireContext().registerReceiver(networkChangeReceiver, filter);
    }

    @Override
    public void onStop() {
        super.onStop();
        requireContext().unregisterReceiver(networkChangeReceiver);
    }

    private void getUserIdAndFetchStudentInfo() {
        SharedPreferences prefs = getContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        userId = prefs.getString("userId", null);

        if (userId == null) {
            showNoQuizzes("User ID not found. Please log in again.");
            return;
        }

        Log.d(TAG, "Fetching student document for User_Id: " + userId);

        db.collection("Students")
                .whereEqualTo("User_Id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot studentDoc = snapshot.getDocuments().get(0);
                        String studentDocId = studentDoc.getId();
                        Log.d(TAG, "Found studentDocId: " + studentDocId);
                        loadIncompleteQuizzes(studentDocId);
                    } else {
                        Log.w(TAG, "No student document found for user ID: " + userId);
                        showNoQuizzes("No student profile found for your account.");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch student info", e);
                    showNoQuizzes("Failed to fetch student profile: " + e.getMessage());
                });
    }

    private void loadIncompleteQuizzes(String studentDocId) {
        progressBar.setVisibility(View.GONE);
        Log.d(TAG, "Fetching INCOMPLETE quizzes for student: " + studentDocId);

        db.collection("Students_Quizzes")
                .whereEqualTo("Student_Id", studentDocId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        Log.d(TAG, "No quizzes assigned to this student.");
                        progressBar.setVisibility(View.GONE);
                        showNoQuizzes("No quizzes assigned to you.");
                        return;
                    }

                    quizList.clear();
                    int pendingQueries = snapshot.size();

                    for (DocumentSnapshot doc : snapshot) {
                        String quizId = doc.getString("Quiz_Id");
                        String status = doc.getString("Status");

                        Log.d(TAG, "Found Quiz_Id: " + quizId + ", Status: " + status);

                        // Skip if status IS "complete"
                        if ("complete".equalsIgnoreCase(status)) {
                            Log.d(TAG, "Skipping completed quiz: " + quizId);
                            if (pendingQueries == 0) {
                                checkIfEmptyAndHideProgress();
                            }
                            continue;
                        }

                        if (quizId != null) {
                            fetchQuizDetails(quizId, status, () -> {
                                if (pendingQueries == 0) {
                                    checkIfEmptyAndHideProgress();
                                }
                            });
                        } else {
                            Log.w(TAG, "Quiz_Id is null in Students_Quizzes");
                            if (pendingQueries == 0) {
                                checkIfEmptyAndHideProgress();
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading quizzes", e);
                    showNoQuizzes("Error loading quizzes: " + e.getMessage());
                });
    }
    private void fetchQuizDetails(String quizId, String status, Runnable onComplete) {
        db.collection("Quizzes")
                .document(quizId)
                .get()
                .addOnSuccessListener(quizDoc -> {
                    if (quizDoc.exists()) {
                        QuizModel quiz = new QuizModel();
                        quiz.setId(quizDoc.getId());
                        quiz.setTitle(quizDoc.getString("title"));
                        quiz.setScheduled_Date(quizDoc.getString("available_from"));
                        quiz.setDueDate(quizDoc.getString("due_date"));
                        quiz.setStatus(status);

                        String subjectId = quizDoc.getString("subject_id");
                        if (subjectId != null) {
                            fetchSubjectDetails(quiz, subjectId, onComplete);
                        } else {
                            quiz.setSubject_Name("No Subject Assigned");
                            quizList.add(quiz);
                            quizAdapter.notifyDataSetChanged();
                            onComplete.run();
                        }
                    } else {
                        Log.w(TAG, "Quiz document not found for Quiz_Id: " + quizId);
                        onComplete.run();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch quiz", e);
                    onComplete.run();
                });
    }

    private void fetchSubjectDetails(QuizModel quiz, String subjectId, Runnable onComplete) {
        db.collection("Subjects")
                .document(subjectId)
                .get()
                .addOnSuccessListener(subjectDoc -> {
                    if (subjectDoc.exists()) {
                        String subjectName = subjectDoc.getString("Subject_Name");
                        quiz.setSubject_Name(subjectName != null ? subjectName : "Unknown Subject");
                    } else {
                        quiz.setSubject_Name("Unknown Subject");
                    }
                    quizList.add(quiz);
                    quizAdapter.notifyDataSetChanged();
                    onComplete.run();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to fetch subject", e);
                    quiz.setSubject_Name("Error Loading Subject");
                    quizList.add(quiz);
                    quizAdapter.notifyDataSetChanged();
                    onComplete.run();
                });
    }

    private void checkIfEmptyAndHideProgress() {
        progressBar.setVisibility(View.GONE);
        noQuizText.setVisibility(quizList.isEmpty() ? View.VISIBLE : View.GONE);
        if (quizList.isEmpty()) {
            noQuizText.setText("noQuizzesMessage");
        }
    }
    private void showNoQuizzes(String message) {
        progressBar.setVisibility(View.GONE);
        noQuizText.setVisibility(View.VISIBLE);
        noQuizText.setText(message);
        quizList.clear();
        quizAdapter.notifyDataSetChanged();
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        Log.w(TAG, message);
    }
}
