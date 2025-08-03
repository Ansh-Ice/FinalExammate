package com.example.finalexam.Faculty;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.finalexam.EncryptionUtils;
import com.example.finalexam.Faculty_DashbordActivity;
import com.example.finalexam.JavaMailAPI;
import com.example.finalexam.R;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;
import java.util.regex.Pattern;

public class AddStudentFragment extends Fragment {

    private EditText studentName, studentEmail;
    private Spinner instituteSpinner, courseSpinner, semesterSpinner;
    private Button btnAddStudent, btnUploadCSV;
    private List<String> instituteNames = new ArrayList<>();
    private List<String> instituteIds = new ArrayList<>();
    private List<String> courseNames = new ArrayList<>();
    private List<String> courseIds = new ArrayList<>();
    private FirebaseFirestore db;
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z ]+$");
    private static final int PICK_CSV_FILE = 101;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_student, container, false);
        db = FirebaseFirestore.getInstance();

        studentName = view.findViewById(R.id.student_name);
        studentEmail = view.findViewById(R.id.student_email);
        instituteSpinner = view.findViewById(R.id.institute_spinner);
        courseSpinner = view.findViewById(R.id.course_spinner);
        semesterSpinner = view.findViewById(R.id.semester_spinner);
        btnAddStudent = view.findViewById(R.id.btn_add_student);
        btnUploadCSV = view.findViewById(R.id.btn_upload_csv);

        fetchInstitutes();
        setupSemesterSpinner();

        instituteSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position != 0) fetchCourses();
            }

            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnAddStudent.setOnClickListener(v -> addStudent());
        btnUploadCSV.setOnClickListener(v -> pickCSV());

        return view;
    }

    private void setupSemesterSpinner() {
        List<String> semesters = new ArrayList<>();
        semesters.add("Select Semester");
        for (int i = 1; i <= 6; i++) semesters.add(String.valueOf(i));
        semesterSpinner.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, semesters));
    }

    private void addStudent() {
        String name = studentName.getText().toString().trim();
        String email = studentEmail.getText().toString().trim();
        int insIdx = instituteSpinner.getSelectedItemPosition();
        int courseIdx = courseSpinner.getSelectedItemPosition();
        int semIdx = semesterSpinner.getSelectedItemPosition();

        if (name.isEmpty() || !NAME_PATTERN.matcher(name).matches()) {
            studentName.setError("Valid name required");
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            studentEmail.setError("Valid email required");
            return;
        }
        if (insIdx == 0 || courseIdx == 0 || semIdx == 0) {
            Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String instituteId = instituteIds.get(insIdx);
        String courseId = courseIds.get(courseIdx);
        String semesterId = semesterSpinner.getSelectedItem().toString();
        String password = generateRandomPassword();

        db.collection("Users").whereEqualTo("Email", email).get()
                .addOnSuccessListener(snapshots -> {
                    if (!snapshots.isEmpty()) {
                        Toast.makeText(getContext(), "User already exists!", Toast.LENGTH_SHORT).show();
                    } else {
                        showConfirmationDialog(name, email, instituteId, courseId, semesterId, password);
                    }
                });
    }

    private void showConfirmationDialog(String name, String email, String instituteId, String courseId, String semesterId, String password) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Confirm Student Details")
                .setMessage("Name: " + name + "\nEmail: " + email)
                .setPositiveButton("Send Email", (dialog, which) -> {
                    sendWelcomeEmail(email, name, password);
                    addToFirestore(name, email, instituteId, courseId, semesterId, password);
                })
                .setNegativeButton("Cancel", null)
                .create().show();
    }

    private void sendWelcomeEmail(String email, String name, String password) {
        String subject = "🎉 Welcome to ExaMate – Your Student Account is Ready!";

        String message = "<html><body>" +
                "<div style='font-family:Segoe UI, sans-serif; max-width:600px; margin:auto; padding:20px; background-color:#f9f9f9; border-radius:10px; box-shadow:0 0 10px rgba(0,0,0,0.1);'>" +
                "<h2 style='color:#4CAF50;'>Welcome to ExaMate, " + name + " 👩‍🎓</h2>" +
                "<p style='font-size:16px;'>We’re excited to have you on board! Your student account has been successfully created. Below are your login credentials:</p>" +
                "<div style='background:#fff; padding:15px; border:1px solid #ddd; border-radius:8px; margin:20px 0;'>" +
                "<p><strong>Email:</strong> " + email + "<br>" +
                "<strong>Password:</strong> " + password + "</p>" +
                "</div>" +
                "<p style='font-size:15px;'>For your security, please change your password after your first login.</p>" +
                "<p style='font-size:15px;'>If you have any questions or need help, don’t hesitate to reach out to us.</p>" +
                "<p style='margin-top:30px;'>Warm regards,<br><strong>The ExaMate Team</strong></p>" +
                "</div></body></html>";


        new JavaMailAPI(getActivity(), email, subject, message).execute();
    }

    private void addToFirestore(String name, String email, String instituteId, String courseId, String semesterId, String password) {
        Timestamp timestamp = Timestamp.now();
        try {
            String encryptedPass = EncryptionUtils.encrypt(password);
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("Email", email);
            userMap.put("Password", encryptedPass);
            userMap.put("Role", "Student");
            userMap.put("createdAt", timestamp);

            db.collection("Users").add(userMap)
                    .addOnSuccessListener(userRef -> {
                        Map<String, Object> studentMap = new HashMap<>();
                        studentMap.put("Name", name);
                        studentMap.put("Institute_Id", instituteId);
                        studentMap.put("Course_Id", courseId);
                        studentMap.put("Semester_Id", semesterId);
                        studentMap.put("User_Id", userRef.getId());
                        studentMap.put("createdAt", timestamp);
                        studentMap.put("modifiedAt", timestamp);

                        db.collection("Students").add(studentMap)
                                .addOnSuccessListener(ref -> {
                                    Toast.makeText(getContext(), "Student added!", Toast.LENGTH_SHORT).show();
                                    navigateToFacultyDB();
                                });
                    });
        } catch (Exception e) {
            Log.e("Encryption", "Error encrypting password", e);
        }
    }

    private String generateRandomPassword() {
        return String.format("%06d", new Random().nextInt(1000000));
    }

    private void navigateToFacultyDB() {
        startActivity(new Intent(getActivity(), Faculty_DashbordActivity.class));
    }

    private void pickCSV() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("/"); // Use / to allow any file selection
        startActivityForResult(intent, PICK_CSV_FILE);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_CSV_FILE && resultCode == getActivity().RESULT_OK && data != null) {
            Uri fileUri = data.getData();
            if (fileUri != null) {
                processCSVFile(fileUri);
            }
        }
    }

    private void processCSVFile(Uri fileUri) {
        // Make sure fragment is still attached to the activity before proceeding
        if (!isAdded()) {
            return;
        }

        int insIdx = instituteSpinner.getSelectedItemPosition();
        int courseIdx = courseSpinner.getSelectedItemPosition();
        int semIdx = semesterSpinner.getSelectedItemPosition();

        if (insIdx == 0 || courseIdx == 0 || semIdx == 0) {
            Toast.makeText(getContext(), "Select institute, course & semester first!", Toast.LENGTH_LONG).show();
            return;
        }

        String instituteId = instituteIds.get(insIdx);
        String courseId = courseIds.get(courseIdx);
        String semesterId = semesterSpinner.getSelectedItem().toString();

        try (InputStream inputStream = requireContext().getContentResolver().openInputStream(fileUri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {

            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    String name = parts[0].trim();
                    String email = parts[1].trim();

                    if (Patterns.EMAIL_ADDRESS.matcher(email).matches() && NAME_PATTERN.matcher(name).matches()) {
                        db.collection("Users").whereEqualTo("Email", email).get()
                                .addOnSuccessListener(snapshots -> {
                                    if (snapshots.isEmpty()) {
                                        String password = generateRandomPassword();
                                        sendWelcomeEmail(email, name, password);
                                        addToFirestore(name, email, instituteId, courseId, semesterId, password);
                                    }
                                });
                    }
                }
            }

            Toast.makeText(getContext(), "CSV processing started!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(getContext(), "Error reading file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e("CSV", "Error reading CSV", e);
        }
    }

    private void fetchInstitutes() {
        if (!isAdded()) return;

        db.collection("Institutes").get()
                .addOnSuccessListener(snapshots -> {
                    if (isAdded()) {
                        instituteNames.clear();
                        instituteIds.clear();
                        instituteNames.add("Select Institute");
                        instituteIds.add("");
                        for (DocumentSnapshot document : snapshots) {
                            instituteNames.add(document.getString("Institute_Name"));
                            instituteIds.add(document.getId());
                        }
                        instituteSpinner.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, instituteNames));
                    }
                });
    }

    private void fetchCourses() {
        String instituteId = instituteIds.get(instituteSpinner.getSelectedItemPosition());
        db.collection("Courses").whereEqualTo("InstituteId", instituteId).get()
                .addOnSuccessListener(snapshots -> {
                    if (isAdded()) {
                        courseNames.clear();
                        courseIds.clear();
                        courseNames.add("Select Course");
                        courseIds.add("");
                        for (DocumentSnapshot doc : snapshots) {
                            courseNames.add(doc.getString("CourseName"));
                            courseIds.add(doc.getId());
                        }
                        courseSpinner.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, courseNames));
                    }
                });
    }
}