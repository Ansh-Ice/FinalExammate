package com.example.finalexam.Student;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.List;

public class PreviousQuizResultsFragment extends Fragment {

    private LinearLayout quizContainer;
    private ProgressBar progressBar;
    private TextView noQuizText;
    private FirebaseFirestore db;
    private String userId;
    private NetworkChangeReceiver networkChangeReceiver = new NetworkChangeReceiver();
    private List<String> loadedQuizIds = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Use fragment_previous_quiz_results_simple.xml layout
        View view = inflater.inflate(R.layout.fragment_previous_quiz_results, container, false);

        // Initialize views with proper hierarchy finding
        progressBar = view.findViewById(R.id.progressBar);
        noQuizText = view.findViewById(R.id.noQuizText);

        // Find the ScrollView first
        View scrollView = view.findViewById(R.id.scrollView);
        if (scrollView != null) {
            // Then find the quizContainer inside it
            quizContainer = scrollView.findViewById(R.id.quizContainer);
        } else {
            // Fallback - try to find directly in view
            quizContainer = view.findViewById(R.id.quizContainer);
        }

        if (quizContainer == null) {
            Log.e("QuizResults", "Failed to find quizContainer");
            Toast.makeText(getContext(), "Layout error occurred", Toast.LENGTH_SHORT).show();
        }

        // Initialize Firestore
        db = FirebaseFirestore.getInstance();

        // Load quiz data
        getUserIdAndFetchStudentInfo();

        return view;
    }

    private void getUserIdAndFetchStudentInfo() {
        SharedPreferences prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        userId = prefs.getString("userId", null);

        if (userId == null) {
            showNoQuizzes("Please log in to view quiz results");
            return;
        }

        db.collection("Students")
                .whereEqualTo("User_Id", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String studentId = snapshot.getDocuments().get(0).getId();
                        loadCompletedQuizzes(studentId);
                    } else {
                        showNoQuizzes("Student profile not found");
                    }
                })
                .addOnFailureListener(e -> {
                    showNoQuizzes("Failed to load profile");
                    Log.e("QuizResults", "Error loading student", e);
                });
    }

    private void loadCompletedQuizzes(String studentId) {
        progressBar.setVisibility(View.VISIBLE);
        if (quizContainer != null) {
            quizContainer.removeAllViews();
        }
        loadedQuizIds.clear();

        db.collection("Student_response")
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("quizStatus", "Completed")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        showNoQuizzes("No completed quizzes yet");
                        return;
                    }

                    for (DocumentSnapshot responseDoc : queryDocumentSnapshots) {
                        String quizId = responseDoc.getString("quiz_id");
                        Long scoreLong = responseDoc.getLong("score");
                        int score = scoreLong != null ? scoreLong.intValue() : 0;

                        if (quizId != null && !loadedQuizIds.contains(quizId)) {
                            loadedQuizIds.add(quizId);
                            fetchQuizDetails(quizId, score);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    showNoQuizzes("Failed to load quizzes");
                    Log.e("QuizResults", "Error loading quizzes", e);
                });
    }

    private void fetchQuizDetails(String quizId, int score) {
        db.collection("Quizzes").document(quizId)
                .get()
                .addOnSuccessListener(quizDoc -> {
                    if (quizDoc.exists()) {
                        String title = quizDoc.getString("title");
                        String subjectId = quizDoc.getString("subject_id");

                        if (subjectId != null) {
                            fetchSubjectName(quizId, title, score, subjectId);
                        } else {
                            addQuizToView(quizId, title, score, "General");
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("QuizResults", "Error loading quiz details", e);
                });
    }

    private void fetchSubjectName(String quizId, String title, int score, String subjectId) {
        db.collection("Subjects").document(subjectId)
                .get()
                .addOnSuccessListener(subjectDoc -> {
                    String subjectName = subjectDoc.exists() ?
                            subjectDoc.getString("Subject_Name") : "Unknown Subject";
                    addQuizToView(quizId, title, score, subjectName);
                })
                .addOnFailureListener(e -> {
                    addQuizToView(quizId, title, score, "Unknown Subject");
                    Log.e("QuizResults", "Error loading subject", e);
                });
    }

    private void addQuizToView(String quizId, String title, int score, String subjectName) {
        if (quizContainer == null) return;

        // Inflate the quiz item layout
        View quizView = LayoutInflater.from(getContext())
                .inflate(R.layout.item_quiz_result_simple, quizContainer, false);

        // Get references to views
        TextView titleView = quizView.findViewById(R.id.quizTitle);
        TextView subjectView = quizView.findViewById(R.id.quizSubject);
        TextView scoreView = quizView.findViewById(R.id.quizScore);

        // Set data
        titleView.setText(title != null ? title : "Untitled Quiz");
        subjectView.setText(subjectName);
        scoreView.setText("Score: " + score + "/100"); // Adjust as needed

        // Set click listener
        quizView.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), QuizAnswersActivity.class);
            intent.putExtra("quizId", quizId);
            intent.putExtra("quizTitle", title);
            intent.putExtra("score", score);
            startActivity(intent);
        });

        // Add to container
        quizContainer.addView(quizView);
        progressBar.setVisibility(View.GONE);
        noQuizText.setVisibility(View.GONE);
    }

    private void showNoQuizzes(String message) {
        progressBar.setVisibility(View.GONE);
        noQuizText.setVisibility(View.VISIBLE);
        noQuizText.setText(message);
    }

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
}