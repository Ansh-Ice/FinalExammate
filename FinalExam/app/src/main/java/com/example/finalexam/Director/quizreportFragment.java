package com.example.finalexam.Director;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;


public class quizreportFragment extends Fragment {

    FirebaseFirestore db;
    LinearLayout quizListLayout;
    String instituteId;

    public quizreportFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_quizreport, container, false);

        quizListLayout = view.findViewById(R.id.layout_quiz_list1);
        db = FirebaseFirestore.getInstance();

        instituteId = requireActivity().getSharedPreferences("UserPrefs", getContext().MODE_PRIVATE)
                .getString("instituteId", "");

        loadQuizzes();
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
    private void loadQuizzes() {
        db.collection("Quizzes")
                .whereEqualTo("instituteId", instituteId)
                .get()
                .addOnSuccessListener(querySnapshots -> {
                    quizListLayout.removeAllViews();
                    for (DocumentSnapshot doc : querySnapshots) {
                        String quizTitle = doc.getString("title");
                        String subjectId = doc.getString("subjectId");
                        String facultyId = doc.getString("facultyId");

                        // Create container for quiz report
                        LinearLayout container = new LinearLayout(getContext());
                        container.setOrientation(LinearLayout.VERTICAL);
                        container.setPadding(16, 16, 16, 16);
                        container.setBackgroundColor(0xFFE0E0E0);
                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );
                        params.setMargins(0, 0, 0, 20);
                        container.setLayoutParams(params);

                        TextView titleText = new TextView(getContext());
                        titleText.setText("Title: " + quizTitle);
                        titleText.setTextSize(16);
                        titleText.setPadding(0, 0, 0, 5);
                        container.addView(titleText);

                        TextView subjectText = new TextView(getContext());
                        subjectText.setText("Subject ID: " + subjectId);
                        subjectText.setTextSize(14);
                        subjectText.setPadding(0, 0, 0, 5);
                        container.addView(subjectText);

                        TextView facultyText = new TextView(getContext());
                        facultyText.setText("Faculty ID: " + facultyId);
                        facultyText.setTextSize(14);
                        container.addView(facultyText);

                        quizListLayout.addView(container);
                    }

                    if (querySnapshots.isEmpty()) {
                        TextView noData = new TextView(getContext());
                        noData.setText("No quizzes found.");
                        noData.setTextSize(16);
                        quizListLayout.addView(noData);
                    }
                });
    }
}