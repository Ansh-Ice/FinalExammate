package com.example.finalexam.Faculty;

import static java.security.AccessController.getContext;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.R;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.example.finalexam.JavaMailAPI;

public class AddQuestionsActivity extends AppCompatActivity {

    private LinearLayout questionsContainer;
    private Button btnNewQuestion, btnQuestionBank, btnSaveQuestions;
    private LayoutInflater inflater;
    private int questionCount = 0;
    private String questionId="", subjectId="";
    List<String> questionIdList = new ArrayList<>();
    int maximumMarks = 0;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_questions); // your XML file

        inflater = LayoutInflater.from(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());


        SharedPreferences prefs = getSharedPreferences("QuizData", MODE_PRIVATE);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        subjectId = prefs.getString("subjectId", "");


        questionsContainer = findViewById(R.id.questionsContainer);
        btnNewQuestion = findViewById(R.id.btnNewQuestion);
        btnQuestionBank = findViewById(R.id.btnQuestionBank);
        btnSaveQuestions = findViewById(R.id.btnSaveQuestions);

        btnNewQuestion.setOnClickListener(v -> addQuestionSection());

        btnQuestionBank.setOnClickListener(v -> showQuestionBankDialogWithDetails());

        btnSaveQuestions.setOnClickListener(v -> {
            saveQuestionsToSharedPreferences();
            Toast.makeText(this, "Quiz Saved and Allocated. Ready to Go!!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showQuestionBankDialogWithDetails() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        List<Map<String, Object>> questionList = new ArrayList<>();
        List<String> selectedQuestionIds = new ArrayList<>();

        db.collection("Questions")
                .whereEqualTo("subject_id", subjectId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String questionId = doc.getId();
                        String questionText = doc.getString("text");
                        String questionType = doc.getString("type");
                        Long points = doc.getLong("points");

                        Map<String, Object> questionMap = new HashMap<>();
                        questionMap.put("id", questionId);
                        questionMap.put("text", questionText);
                        questionMap.put("type", questionType);
                        questionMap.put("points", points);
                        questionMap.put("options", new ArrayList<String>());

                        questionList.add(questionMap);

                        // Fetch options for each question
                        db.collection("Options")
                                .whereEqualTo("question_id", questionId)
                                .get()
                                .addOnSuccessListener(optionsSnapshot -> {
                                    List<String> options = new ArrayList<>();
                                    for (DocumentSnapshot optionDoc : optionsSnapshot) {
                                        options.add(optionDoc.getString("text"));
                                    }

                                    questionMap.put("options", options);

                                    // If all questions are ready, show the dialog
                                    if (allQuestionsHaveOptions(questionList)) {
                                        showSelectionDialog(questionList, selectedQuestionIds);
                                    }
                                });
                    }

                    if (questionList.isEmpty()) {
                        Toast.makeText(this, "No questions found.", Toast.LENGTH_SHORT).show();
                    }

                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load question bank", Toast.LENGTH_SHORT).show()
                );
    }

    private boolean allQuestionsHaveOptions(List<Map<String, Object>> questionList) {
        for (Map<String, Object> q : questionList) {
            if (q.get("options") == null || ((List<?>) q.get("options")).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void showSelectionDialog(List<Map<String, Object>> questions, List<String> selectedQuestionIds) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_question_bank_list, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerQuestionBank);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        Set<String> selectedIdsSet = new HashSet<>(selectedQuestionIds);  // To prevent duplicate entries
        QuestionBankAdapter adapter = new QuestionBankAdapter(questions, selectedIdsSet);
        recyclerView.setAdapter(adapter);

        new AlertDialog.Builder(this)
                .setTitle("Select Questions from Bank")
                .setView(dialogView)
                .setPositiveButton("Add", (dialog, which) -> {
                    selectedQuestionIds.clear();
                    selectedQuestionIds.addAll(selectedIdsSet);
                    questionIdList.addAll(selectedQuestionIds);
                    Toast.makeText(this, selectedIdsSet.size() + " questions added", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addQuestionSection() {
        questionCount++;

        View questionView = inflater.inflate(R.layout.item_question_section, null);

        TextView tvQuestionNumber = questionView.findViewById(R.id.tvQuestionNumber);
        Spinner spnQuestionType = questionView.findViewById(R.id.spnQuestionType);
        EditText etPoints = questionView.findViewById(R.id.etPoints);
        EditText etQuestionText = questionView.findViewById(R.id.etQuestionText);
        Button btnDelete = questionView.findViewById(R.id.btnDeleteQuestion);
        LinearLayout layoutOptions = questionView.findViewById(R.id.layoutOptions);

        tvQuestionNumber.setText("Q" + questionCount);

        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"Multiple Choice", "True/False", "Fill in the Blank", "One Word Answer"});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnQuestionType.setAdapter(typeAdapter);

        spnQuestionType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                layoutOptions.removeAllViews();
                String type = parent.getItemAtPosition(position).toString();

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

        btnDelete.setOnClickListener(v -> {
            questionsContainer.removeView(questionView);
            questionCount--;
            updateQuestionNumbers();
        });

        questionsContainer.addView(questionView);
    }

    private void updateQuestionNumbers() {
        for (int i = 0; i < questionsContainer.getChildCount(); i++) {
            View qView = questionsContainer.getChildAt(i);
            TextView tvQuestionNumber = qView.findViewById(R.id.tvQuestionNumber);
            tvQuestionNumber.setText("Q" + (i + 1));
        }
    }

    private void addMultipleChoiceOptions(LinearLayout layout) {
        for (int i = 0; i < 4; i++) {
            LinearLayout optionLayout = new LinearLayout(this);
            optionLayout.setOrientation(LinearLayout.HORIZONTAL);

            TextView label = new TextView(this);
            label.setText(i == 0 ? "Correct Answer:" : "Incorrect Answer:");
            label.setTextColor(getResources().getColor(i == 0 ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));

            EditText optionInput = new EditText(this);
            optionInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            optionInput.setHint("Option " + (i + 1));

            optionLayout.addView(label);
            optionLayout.addView(optionInput);
            layout.addView(optionLayout);
        }
    }

    private void addTrueFalseOptions(LinearLayout layout) {
        layout.setOrientation(LinearLayout.VERTICAL);

        LinearLayout correctRow = new LinearLayout(this);
        correctRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView correctLabel = new TextView(this);
        correctLabel.setText("Correct:");
        correctLabel.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        Spinner spCorrect = new Spinner(this);

        LinearLayout incorrectRow = new LinearLayout(this);
        incorrectRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView incorrectLabel = new TextView(this);
        incorrectLabel.setText("Incorrect:");
        incorrectLabel.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        Spinner spIncorrect = new Spinner(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"True", "False"});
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
            TextView label = new TextView(this);
            label.setText("Possible Answer " + i);
            label.setTextColor(ContextCompat.getColor(this, R.color.correct_green));

            EditText input = new EditText(this);
            input.setHint("Enter correct answer " + i);

            layout.addView(label);
            layout.addView(input);
        }
    }

    private void saveQuestionsToSharedPreferences() {
        SharedPreferences prefs = getSharedPreferences("QuizData", MODE_PRIVATE);
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        try {
            Log.d("Firestore", "Quiz Saving Started ");

            // 1. Quiz Data
            String quizId = UUID.randomUUID().toString().replace("-", "").substring(0, 12); // New quiz ID
            long createdAt = System.currentTimeMillis();

            String title = prefs.getString("title", "");
            String instructions = prefs.getString("instructions", "");
            String facultyId = prefs.getString("facultyId", "");

            boolean shuffleAnswers = prefs.getBoolean("shuffleAnswers", false);
            boolean timeLimitEnabled = prefs.getBoolean("timeLimitEnabled", false);

            String rawTimeLimit = prefs.getString("timeLimit", "0");
            int timeLimit = 0;
            try {
                timeLimit = Integer.parseInt(rawTimeLimit);
            } catch (NumberFormatException e) {
                Log.e("ParseError", "Invalid timeLimit: " + rawTimeLimit);
            }

            boolean allowMultipleAttempts = prefs.getBoolean("multipleAttempts", false);

            String rawAttempts = prefs.getString("attempts", "1");
            int maxAttempts = 1;
            try {
                maxAttempts = Integer.parseInt(rawAttempts);
            } catch (NumberFormatException e) {
                Log.e("ParseError", "Invalid maxAttempts: " + rawAttempts);
            }

            String scorePolicy = prefs.getString("scoreStrategy", "Latest");

            boolean viewResponses = prefs.getBoolean("viewResponses", false);
            boolean viewAnswers = prefs.getBoolean("viewAnswers", false);
            String showAnswersAt = prefs.getString("showAt", "");
            String hideAnswersAt = prefs.getString("hideAt", "");

            boolean oneQuestionAtATime = prefs.getBoolean("showOneQuestion", false);
            boolean lockQuestions = prefs.getBoolean("lockQuestions", false);

            boolean accessCodeEnabled = prefs.getBoolean("requireAccessCode", false);
            String accessCode = prefs.getString("accessCode", "");

            String availableFrom = prefs.getString("availableFrom", "");
            String dueDate = prefs.getString("dueDate", "");

            Log.d("Firestore", "Quiz Saving Started 2 ");

            // Build Quiz Map
            Map<String, Object> quizData = new HashMap<>();
            quizData.put("quiz_id", quizId);
            quizData.put("title", title);
            quizData.put("subject_id", subjectId);
            quizData.put("faculty_id", facultyId);
            quizData.put("instructions", instructions);
            quizData.put("shuffle_answers", shuffleAnswers);
            quizData.put("time_limit_enabled", timeLimitEnabled);
            quizData.put("time_limit", timeLimit);
            quizData.put("multiple_attempts", allowMultipleAttempts);
            quizData.put("max_attempts", maxAttempts);
            quizData.put("score_policy", scorePolicy);
            quizData.put("view_responses", viewResponses);
            quizData.put("view_answers", viewAnswers);
            quizData.put("show_answers_at", showAnswersAt);
            quizData.put("hide_answers_at", hideAnswersAt);
            quizData.put("one_question_at_a_time", oneQuestionAtATime);
            quizData.put("lock_questions", lockQuestions);
            quizData.put("access_code_enabled", accessCodeEnabled);
            quizData.put("access_code", accessCode);
            quizData.put("available_from", availableFrom);
            quizData.put("due_date", dueDate);
            quizData.put("created_at", createdAt);

            // Save to Firestore
            db.collection("Quizzes").document(quizId).set(quizData);


            //Save Questions Temporarily
            JSONArray questionsArray = new JSONArray();
            for (int i = 0; i < questionsContainer.getChildCount(); i++) {
                View questionView = questionsContainer.getChildAt(i);

                Spinner spnQuestionType = questionView.findViewById(R.id.spnQuestionType);
                EditText etPoints = questionView.findViewById(R.id.etPoints);
                EditText etQuestionText = questionView.findViewById(R.id.etQuestionText);
                LinearLayout layoutOptions = questionView.findViewById(R.id.layoutOptions);

                String type = spnQuestionType.getSelectedItem().toString();
                String text = etQuestionText.getText().toString().trim();
                String points = etPoints.getText().toString().trim();
                maximumMarks += Integer.parseInt(points);


                JSONObject questionObject = new JSONObject();
                try {
                    questionObject.put("type", type);
                    questionObject.put("text", text);
                    questionObject.put("points", Integer.parseInt(points));

                    JSONArray optionsArray = new JSONArray();

                    switch (type) {
                        case "Multiple Choice":
                            for (int j = 0; j < layoutOptions.getChildCount(); j++) {
                                View optLayout = layoutOptions.getChildAt(j);
                                if (optLayout instanceof LinearLayout) {
                                    LinearLayout inner = (LinearLayout) optLayout;
                                    EditText optInput = (EditText) inner.getChildAt(1);
                                    String optionText = optInput.getText().toString().trim();

                                    JSONObject optObj = new JSONObject();
                                    optObj.put("text", optionText);
                                    optObj.put("is_correct", j == 0); // First one is correct
                                    optionsArray.put(optObj);
                                }
                            }
                            break;

                        case "True/False":
                            Spinner spCorrect = ((Spinner) ((LinearLayout) layoutOptions.getChildAt(0)).getChildAt(1));
                            String correctAns = spCorrect.getSelectedItem().toString();

                            JSONObject trueFalseObj = new JSONObject();
                            trueFalseObj.put("text", correctAns);
                            trueFalseObj.put("is_correct", true);
                            optionsArray.put(trueFalseObj);

                            String incorrectAns = correctAns.equals("True") ? "False" : "True";
                            JSONObject incorrectObj = new JSONObject();
                            incorrectObj.put("text", incorrectAns);
                            incorrectObj.put("is_correct", false);
                            optionsArray.put(incorrectObj);
                            break;

                        case "Fill in the Blank":
                        case "One Word Answer":
                            for (int j = 0; j < layoutOptions.getChildCount(); j++) {
                                View view = layoutOptions.getChildAt(j);
                                if (view instanceof EditText) {
                                    String answer = ((EditText) view).getText().toString().trim();
                                    if (!answer.isEmpty()) {
                                        JSONObject obj = new JSONObject();
                                        obj.put("text", answer);
                                        obj.put("is_correct", true);
                                        optionsArray.put(obj);
                                    }
                                }
                            }
                            break;
                    }

                    questionObject.put("options", optionsArray);
                    questionsArray.put(questionObject);

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

//            SharedPreferences prefs = getSharedPreferences("QuizPrefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString("questions_list", questionsArray.toString());
            editor.apply();


            // 2. Save Questions
            String questionsJson = prefs.getString("questions_list", "[]");
            JSONArray questionsArray1 = new JSONArray(questionsJson);

            Log.d("Firestore", "Quiz Saving Started 3 ");



            for (int i = 0; i < questionsArray1.length(); i++) {
                JSONObject q = questionsArray1.getJSONObject(i);

                // ✅ Generate a new ID BEFORE using it
                String questionId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                questionIdList.add(questionId);  // Save for Quiz_Questions reference

                // Save question
                Map<String, Object> questionMap = new HashMap<>();
                questionMap.put("subject_id", subjectId);
                questionMap.put("text", q.getString("text"));
                questionMap.put("type", q.getString("type"));
                questionMap.put("points", q.optInt("points", 10));
                questionMap.put("created_at", createdAt);

                db.collection("Questions").document(questionId).set(questionMap)
                        .addOnSuccessListener(aVoid -> Log.d("Firestore", "Question saved: " + questionId))
                        .addOnFailureListener(e -> Log.e("Firestore", "Failed to save question: " + e.getMessage()));

                // Save options
                if (q.has("options")) {
                    JSONArray options = q.getJSONArray("options");

                    for (int j = 0; j < options.length(); j++) {
                        JSONObject opt = options.getJSONObject(j);
                        String optionText = opt.getString("text");
                        boolean isCorrect = opt.getBoolean("is_correct");

                        Map<String, Object> optionMap = new HashMap<>();
                        optionMap.put("question_id", questionId);  // ✅ Use correct ID
                        optionMap.put("text", optionText);
                        optionMap.put("is_correct", isCorrect);

                        db.collection("Options").add(optionMap)
                                .addOnSuccessListener(docRef -> Log.d("Firestore", "Option saved: " + docRef.getId()))
                                .addOnFailureListener(e -> Log.e("Firestore", "Failed to save option: " + e.getMessage()));
                    }
                }
            }
// 3. Create Quiz_Questions collection
// Here we are saving an array of question ids associated with a quiz


// Convert JSONArray to a List<String>
//            List<String> questionIdList = new ArrayList<>();


// Now save this list to a new collection "Quiz_Questions"
            Map<String, Object> quizQuestionsMap = new HashMap<>();
            quizQuestionsMap.put("quiz_id", quizId); // Reference the quiz
            quizQuestionsMap.put("question_ids", questionIdList); // Store question IDs as a List

            db.collection("Quiz_Questions").add(quizQuestionsMap)
                    .addOnSuccessListener(documentReference -> {
                        Log.d("Firestore", "Quiz_Questions saved with ID: " + documentReference.getId());
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Firestore", "Failed to save Quiz_Questions: " + e.getMessage());
                    });

            int passingpercentage = Integer.parseInt(prefs.getString("passingPercentage", ""));

            int passingMarks = (int) Math.ceil(maximumMarks * (passingpercentage / 100.0));

            Map<String, Object> updateMap = new HashMap<>();
            updateMap.put("maximum_marks", maximumMarks);
            updateMap.put("passing_marks", passingMarks);

// Update the existing Quiz document in "Quizzes" collection
            db.collection("Quizzes").document(quizId)
                    .update(updateMap)
                    .addOnSuccessListener(aVoid -> {
                        Log.d("Firestore", "Quiz updated with marks for quizId: " + quizId);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Firestore", "Failed to update Quiz marks: " + e.getMessage());
                    });
            // 3. Save Students_Quizzes Mapping
            Set<String> studentIds = prefs.getStringSet("selectedStudentIds", new HashSet<>());
            for (String studentId : studentIds) {
                Map<String, Object> studentQuizMap = new HashMap<>();
                studentQuizMap.put("Student_Id", studentId);
                studentQuizMap.put("Quiz_Id", quizId);
                studentQuizMap.put("Attempts", 0);
                studentQuizMap.put("Created_At", createdAt);
                studentQuizMap.put("Last_Attempt_Time", "");
                studentQuizMap.put("Status", "Pending");

                db.collection("Students_Quizzes").add(studentQuizMap)
                        .addOnSuccessListener(docRef ->
                                Log.d("Firestore", "Assigned quiz to student: " + studentId))

                        .addOnFailureListener(e ->
                                Log.e("Firestore", "Failed to assign quiz to student: " + studentId, e));


                // Step 4: After everything is saved, fetch emails and send mail
                fetchStudentEmailsAndSendMail(quizId, new ArrayList<>(studentIds));

            }

        } catch (Exception e) {
            Log.e("SaveQuiz", "Error saving quiz", e);
            Toast.makeText(this, "Failed to save quiz data", Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchStudentEmailsAndSendMail(String quizId, ArrayList<String> studentIds) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        List<String> tasks = new ArrayList<>();
        List<Task<DocumentSnapshot>> studentTasks = new ArrayList<>();

        for (String studentId : studentIds) {
            Task<DocumentSnapshot> task = db.collection("Students").document(studentId).get();
            studentTasks.add(task);
        }

        Tasks.whenAllSuccess(studentTasks).addOnSuccessListener(results -> {
            List<String> userIds = new ArrayList<>();

            for (Object result : results) {
                DocumentSnapshot doc = (DocumentSnapshot) result;
                String userId = doc.getString("User_Id");
                if (userId != null) {
                    userIds.add(userId);
                }
            }

            if (userIds.isEmpty()) return;

            db.collection("Users")
                    .whereIn(FieldPath.documentId(), userIds)
                    .get()
                    .addOnSuccessListener(userSnapshot -> {
                        List<String> emailList = new ArrayList<>();
                        for (DocumentSnapshot userDoc : userSnapshot) {
                            String email = userDoc.getString("Email");
                            if (email != null && !email.isEmpty()) {
                                emailList.add(email);
                            }
                        }

                        // Now fetch quiz details
                        db.collection("Quizzes").document(quizId).get()
                                .addOnSuccessListener(quizDoc -> {
                                    String title = quizDoc.getString("title");
                                    String instructions = quizDoc.getString("instructions");
                                    String availableFrom = quizDoc.getString("available_from");
                                    String dueDate = quizDoc.getString("due_date");

                                    for (String email : emailList) {
                                        String subject = "📚 New Quiz: " + title;

                                        String message = "<html>" +
                                                "<body style='font-family: Arial, sans-serif; background-color: #f4f7fc; color: #333; padding: 20px;'>" +
                                                "<div style='max-width: 600px; margin: auto; background-color: #ffffff; padding: 30px; border-radius: 8px; box-shadow: 0px 0px 10px rgba(0, 0, 0, 0.1);'>" +

                                                "<h2 style='text-align: center; color: #4CAF50;'>You've Been Assigned a New Quiz!</h2>" +

                                                "<p style='font-size: 16px;'>Hello <strong>Student</strong>,</p>" +
                                                "<p style='font-size: 16px;'>You have a new quiz titled <strong style='color: #007BFF;'>" + title + "</strong> waiting for you!</p>" +
                                                "<p style='font-size: 16px;'>Here are the details:</p>" +

                                                "<table style='width: 100%; border-collapse: collapse; margin-bottom: 20px;'>" +
                                                "<tr><td style='font-size: 16px; padding: 8px;'><strong>Instructions:</strong></td><td style='padding: 8px;'>" + instructions + "</td></tr>" +
                                                "<tr><td style='font-size: 16px; padding: 8px;'><strong>Available From:</strong></td><td style='padding: 8px;'>" + availableFrom + "</td></tr>" +
                                                "<tr><td style='font-size: 16px; padding: 8px;'><strong>Due Date:</strong></td><td style='padding: 8px;'>" + dueDate + "</td></tr>" +
                                                "</table>" +

                                                "<p style='font-size: 16px;'>Make sure you complete it before the due date. We wish you the best of luck!</p>" +

                                                "<div style='text-align: center; margin-top: 20px;'>" +
                                                "<a href='#' style='padding: 10px 20px; background-color: #4CAF50; color: white; text-decoration: none; border-radius: 5px;'>Start the Quiz</a>" +
                                                "</div>" +

                                                "<p style='font-size: 14px; color: #777; text-align: center; margin-top: 30px;'>If you have any questions, feel free to contact us.</p>" +
                                                "<p style='font-size: 14px; color: #777; text-align: center;'>Best Regards, <br> The ExaMate Team</p>" +

                                                "</div>" +
                                                "</body>" +
                                                "</html>";

                                        JavaMailAPI javaMailAPI = new JavaMailAPI(this, email, subject, message);
                                        javaMailAPI.execute();
                                    }
                                });
                    });
        }).addOnFailureListener(e -> Log.e("FetchError", "Error fetching student user IDs", e));
    }
}