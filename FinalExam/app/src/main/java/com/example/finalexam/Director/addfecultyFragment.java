package com.example.finalexam.Director;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.DirectorDashboardActivity;
import com.example.finalexam.EncryptionUtils;
import com.example.finalexam.JavaMailAPI;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

public class addfecultyFragment extends Fragment {
    private EditText facultyName, facultyEmail;
    private Button btnAddFaculty;
    private FirebaseFirestore db;
    private String instituteId;

    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z ]+$");

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_addfeculty, container, false);

        facultyName = view.findViewById(R.id.faculty_name);
        facultyEmail = view.findViewById(R.id.faculty_email);
        btnAddFaculty = view.findViewById(R.id.btn_add_faculty);

        db = FirebaseFirestore.getInstance();

        SharedPreferences prefs = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        instituteId = prefs.getString("instituteId", null);

        btnAddFaculty.setOnClickListener(v -> addFaculty());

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

    private void addFaculty() {
        String name = facultyName.getText().toString().trim();
        String email = facultyEmail.getText().toString().trim();

        if (name.isEmpty() || !NAME_PATTERN.matcher(name).matches()) {
            facultyName.setError("Valid name required");
            return;
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            facultyEmail.setError("Valid email required");
            return;
        }

        String password = String.format("%06d", new Random().nextInt(1000000)); // Generate 6-digit temp password

        db.collection("Users")
                .whereEqualTo("Email", email)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        Toast.makeText(getContext(), "User with this email already exists!", Toast.LENGTH_SHORT).show();
                    } else {
                        showConfirmationDialog(name, email, password);
                    }
                });
    }

    private void showConfirmationDialog(String name, String email, String password) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Confirm Faculty Details")
                .setMessage("Name: " + name + "\nEmail: " + email)
                .setPositiveButton("Send Email", (dialog, which) -> {
                    sendMailInBackground(email, name, password);
                    addFacultyToFirestore(name, email, password);
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .create()
                .show();
    }

    private void sendMailInBackground(String email, String name, String password) {
        String subject = "🎉 Welcome to ExaMate - Registration Successful!";
        String message = "<!DOCTYPE html><html><head><style>" +
                "body { font-family: 'Segoe UI', sans-serif; background-color: #f4f6f8; padding: 20px; color: #333; }" +
                ".container { background-color: #ffffff; max-width: 600px; margin: auto; border-radius: 10px; padding: 30px; border: 1px solid #e0e0e0; }" +
                ".header { font-size: 22px; color: #2e7d32; font-weight: bold; margin-bottom: 20px; }" +
                ".credentials { background-color: #f1f8e9; padding: 20px; border-radius: 8px; margin: 20px 0; }" +
                ".credentials p { margin: 8px 0; font-size: 16px; }" +
                ".footer { font-size: 12px; color: #999; margin-top: 30px; text-align: center; }" +
                "</style></head><body>" +
                "<div class='container'>" +
                "<div class='header'>Welcome to ExaMate, " + name + " 👋</div>" +
                "<p>We're excited to have you join as a faculty member!</p>" +
                "<p>Your account has been successfully created. You can now log in using the following credentials:</p>" +
                "<div class='credentials'><p><strong>Email:</strong> " + email + "</p>" +
                "<p><strong>Temporary Password:</strong> " + password + "</p></div>" +
                "<p>🔐 <strong>Important:</strong> Please change your password after your first login to keep your account secure.</p>" +
                "<p>Warm regards,<br><strong>ExaMate Team</strong></p>" +
                "<div class='footer'>Need help? Contact us at support@examate.com</div></div></body></html>";

        JavaMailAPI javaMailAPI = new JavaMailAPI(getActivity(), email, subject, message);
        javaMailAPI.execute();
    }

    private void addFacultyToFirestore(String name, String email, String password) {
        Timestamp timestamp = Timestamp.now();

        try {
            String encryptedPassword = EncryptionUtils.encrypt(password);

            Map<String, Object> userMap = new HashMap<>();
            userMap.put("Email", email);
            userMap.put("Password", encryptedPassword);
            userMap.put("Role", "Faculty");
            userMap.put("createdAt", timestamp);

            db.collection("Users").add(userMap).addOnSuccessListener(userRef -> {
                String userId = userRef.getId();

                Map<String, Object> facultyMap = new HashMap<>();
                facultyMap.put("Faculty_Name", name);
                facultyMap.put("User_Id", userId);
                facultyMap.put("InstituteId", instituteId);
                facultyMap.put("createdAt", timestamp);
                facultyMap.put("modifiedAt", timestamp);

                db.collection("Faculties").add(facultyMap).addOnSuccessListener(docRef -> {
                    Toast.makeText(getContext(), "Faculty added successfully", Toast.LENGTH_SHORT).show();
                    navigateToRegistrarDB();
                    facultyName.setText("");
                    facultyEmail.setText("");
                });
            });

        } catch (Exception e) {
            Toast.makeText(getContext(), "Encryption error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void navigateToRegistrarDB() {
        startActivity(new Intent(getActivity(), DirectorDashboardActivity.class));
    }
}
