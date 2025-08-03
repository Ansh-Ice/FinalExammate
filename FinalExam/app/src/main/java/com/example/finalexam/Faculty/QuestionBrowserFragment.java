package com.example.finalexam.Faculty;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class QuestionBrowserFragment extends Fragment {

    private ListView listViewQuestions;
    private QuestionAdapter adapter;
    private List<Map<String, Object>> questionList = new ArrayList<>();
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String subjectName, subjectId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_question_browser, container, false);

        TextView tvSubjectTitle = view.findViewById(R.id.tvSubjectTitle);
        listViewQuestions = view.findViewById(R.id.listViewQuestions);

        Button btnAddQuestion = view.findViewById(R.id.btnAddQuestion);
        btnAddQuestion.setOnClickListener(v -> showAddQuestionDialog());

        // Retrieve subject info from Bundle
        Bundle args = getArguments();
        if (args != null) {
            subjectName = args.getString("subjectName");
            subjectId = args.getString("subjectId");
        }

        tvSubjectTitle.setText("Questions for " + subjectName);

        // Create a new instance of the custom adapter
        adapter = new QuestionAdapter(requireContext(), questionList);
        listViewQuestions.setAdapter(adapter);

        // Fetch questions for the subject
        fetchQuestionsForSubject(subjectId);

        return view;
    }

    private void fetchQuestionsForSubject(String subjectId) {
        db.collection("Questions")
                .whereEqualTo("subject_id", subjectId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    questionList.clear();  // Clear the existing list before adding new data

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String questionText = doc.getString("text");
                        String questionType = doc.getString("type");
                        Long points = doc.getLong("points");

                        // Create a map to hold question data
                        Map<String, Object> questionMap = new HashMap<>();
                        questionMap.put("text", questionText);
                        questionMap.put("type", questionType);
                        questionMap.put("points", points);
                        questionMap.put("options", new ArrayList<String>());  // Placeholder for options

                        // Add the question data to the questionList
                        questionList.add(questionMap);

                        // Now fetch the options for the question
                        fetchOptionsForQuestion(doc.getId(), questionMap);
                    }

                    // Notify the adapter that the data has changed
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(requireContext(), "Failed to fetch questions", Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchOptionsForQuestion(String questionId, Map<String, Object> questionMap) {
        db.collection("Options")
                .whereEqualTo("question_id", questionId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> options = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        options.add(doc.getString("text"));
                    }

                    // Update the questionMap with the fetched options
                    questionMap.put("options", options);

                    // Notify the adapter to refresh the list view
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(requireContext(), "Failed to fetch options", Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddQuestionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.item_question_section, null);
        builder.setView(dialogView);

        Spinner spnQuestionType = dialogView.findViewById(R.id.spnQuestionType);
        EditText etPoints = dialogView.findViewById(R.id.etPoints);
        EditText etQuestionText = dialogView.findViewById(R.id.etQuestionText);
        LinearLayout layoutOptions = dialogView.findViewById(R.id.layoutOptions);

        // Set up spinner items
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                new String[]{"Multiple Choice", "True/False", "Fill in the Blank", "One Word Answer"}
        );
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnQuestionType.setAdapter(typeAdapter);

        // Set up listener to update options layout
        spnQuestionType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                layoutOptions.removeAllViews();
                String type = spnQuestionType.getSelectedItem().toString();
                switch (type) {
                    case "Multiple Choice":
                        addMultipleChoiceOptions(layoutOptions);
                        break;
                    case "True/False":
                        addTrueFalseOptions(layoutOptions);
                        break;
                    case "Fill in the Blank":
                    case "One Word Answer":
                        addFillOrOneWordOptions(layoutOptions);
                        break;
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        builder.setPositiveButton("Save", (dialog, which) -> {
            String questionText = etQuestionText.getText().toString().trim();
            String type = spnQuestionType.getSelectedItem().toString();
            String pointsStr = etPoints.getText().toString().trim();

            if (questionText.isEmpty() || pointsStr.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            int points = Integer.parseInt(pointsStr);

            Map<String, Object> questionData = new HashMap<>();
            questionData.put("text", questionText);
            questionData.put("type", type);
            questionData.put("points", points);
            questionData.put("subject_id", subjectId);  // make sure subjectId is correctly received from bundle

            db.collection("Questions").add(questionData)
                    .addOnSuccessListener(documentReference -> {
                        String questionId = documentReference.getId();
                        saveOptionsForQuestion(type, layoutOptions, questionId);
                        Toast.makeText(requireContext(), "Question and options saved", Toast.LENGTH_SHORT).show();
                        fetchQuestionsForSubject(subjectId);  // Refresh list
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(requireContext(), "Failed to save question", Toast.LENGTH_SHORT).show()
                    );
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void addMultipleChoiceOptions(LinearLayout layout) {
        for (int i = 0; i < 4; i++) {
            LinearLayout optionLayout = new LinearLayout(requireContext());
            optionLayout.setOrientation(LinearLayout.HORIZONTAL);

            TextView label = new TextView(requireContext());
            label.setText(i == 0 ? "Correct Answer:" : "Incorrect Answer:");
            label.setTextColor(ContextCompat.getColor(requireContext(), i == 0 ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));

            EditText optionInput = new EditText(requireContext());
            optionInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            optionInput.setHint("Option " + (i + 1));

            optionLayout.addView(label);
            optionLayout.addView(optionInput);
            layout.addView(optionLayout);
        }
    }

    private void addTrueFalseOptions(LinearLayout layout) {
        layout.setOrientation(LinearLayout.VERTICAL);

        LinearLayout correctRow = new LinearLayout(requireContext());
        correctRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView correctLabel = new TextView(requireContext());
        correctLabel.setText("Correct:");
        correctLabel.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark));
        Spinner spCorrect = new Spinner(requireContext());

        LinearLayout incorrectRow = new LinearLayout(requireContext());
        incorrectRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView incorrectLabel = new TextView(requireContext());
        incorrectLabel.setText("Incorrect:");
        incorrectLabel.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark));
        Spinner spIncorrect = new Spinner(requireContext());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, new String[]{"True", "False"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCorrect.setAdapter(adapter);
        spIncorrect.setAdapter(adapter);

        spCorrect.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                spIncorrect.setSelection(1 - position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        spIncorrect.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                spCorrect.setSelection(1 - position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        correctRow.addView(correctLabel);
        correctRow.addView(spCorrect);
        incorrectRow.addView(incorrectLabel);
        incorrectRow.addView(spIncorrect);

        layout.addView(correctRow);
        layout.addView(incorrectRow);
    }

    private void addFillOrOneWordOptions(LinearLayout layout) {
        layout.setOrientation(LinearLayout.VERTICAL);
        for (int i = 1; i <= 2; i++) {
            TextView label = new TextView(requireContext());
            label.setText("Possible Answer " + i);
            label.setTextColor(ContextCompat.getColor(requireContext(), R.color.correct_green));

            EditText input = new EditText(requireContext());
            input.setHint("Enter correct answer " + i);

            layout.addView(label);
            layout.addView(input);
        }
    }

    private void saveOptionsForQuestion(String type, LinearLayout layoutOptions, String questionId) {
        switch (type) {
            case "Multiple Choice":
                for (int i = 0; i < layoutOptions.getChildCount(); i++) {
                    LinearLayout row = (LinearLayout) layoutOptions.getChildAt(i);
                    EditText optionInput = (EditText) row.getChildAt(1); // second child is EditText
                    String optionText = optionInput.getText().toString().trim();

                    if (!optionText.isEmpty()) {
                        Map<String, Object> optionMap = new HashMap<>();
                        optionMap.put("question_id", questionId);
                        optionMap.put("text", optionText);
                        optionMap.put("is_correct", i == 0); // first one is correct

                        db.collection("Options").add(optionMap);
                    }
                }
                break;

            case "True/False":
                LinearLayout correctRow = (LinearLayout) layoutOptions.getChildAt(0);
                Spinner spCorrect = (Spinner) correctRow.getChildAt(1);
                String correctAnswer = spCorrect.getSelectedItem().toString();

                LinearLayout incorrectRow = (LinearLayout) layoutOptions.getChildAt(1);
                Spinner spIncorrect = (Spinner) incorrectRow.getChildAt(1);
                String incorrectAnswer = spIncorrect.getSelectedItem().toString();

                saveOption(questionId, correctAnswer, true);
                saveOption(questionId, incorrectAnswer, false);
                break;

            case "Fill in the Blank":
            case "One Word Answer":
                for (int i = 0; i < layoutOptions.getChildCount(); i += 2) {
                    EditText answerInput = (EditText) layoutOptions.getChildAt(i + 1);
                    String answerText = answerInput.getText().toString().trim();
                    if (!answerText.isEmpty()) {
                        saveOption(questionId, answerText, true);
                    }
                }
                break;
        }
    }

    private void saveOption(String questionId, String text, boolean isCorrect) {
        Map<String, Object> optionMap = new HashMap<>();
        optionMap.put("question_id", questionId);
        optionMap.put("text", text);
        optionMap.put("is_correct", isCorrect);

        db.collection("Options").add(optionMap)
                .addOnSuccessListener(docRef -> Log.d("OptionSave", "Saved: " + docRef.getId()))
                .addOnFailureListener(e -> Log.e("OptionSave", "Failed: " + e.getMessage()));
    }

}