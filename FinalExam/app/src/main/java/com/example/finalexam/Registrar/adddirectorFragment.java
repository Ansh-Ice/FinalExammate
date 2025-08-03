package com.example.finalexam.Registrar;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.EncryptionUtils;
import com.example.finalexam.JavaMailAPI;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.example.finalexam.RegistrarDashboardActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

public class adddirectorFragment extends Fragment {

    private EditText directorName, directorEmail;
    private Spinner instituteSpinner;
    private Button btnAddDirector;
    private List<String> instituteNames = new ArrayList<>();
    private List<String> instituteIds = new ArrayList<>();
    private FirebaseFirestore db;
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z ]+$");

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_adddirector, container, false);
        db = FirebaseFirestore.getInstance();

        directorName = view.findViewById(R.id.director_name);
        directorEmail = view.findViewById(R.id.director_email);
        instituteSpinner = view.findViewById(R.id.institute_spinner);
        btnAddDirector = view.findViewById(R.id.btn_add_director);

        fetchInstitutes();

        btnAddDirector.setOnClickListener(v -> addDirector());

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
    private void addDirector() {
        String name = directorName.getText().toString().trim();
        String email = directorEmail.getText().toString().trim();
        int selectedIndex = instituteSpinner.getSelectedItemPosition();

        if (name.isEmpty() || !NAME_PATTERN.matcher(name).matches()) {
            directorName.setError("Valid name required");
            return;
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            directorEmail.setError("Valid email required");
            return;
        }

        if (selectedIndex == 0) {
            Toast.makeText(requireContext(), "Please select an institute", Toast.LENGTH_SHORT).show();
            return;
        }

        String instituteName = instituteNames.get(selectedIndex);
        String instituteId = instituteIds.get(selectedIndex);
        String randomPassword = generateRandomPassword();

        // Check if email already exists
        db.collection("Users")
                .whereEqualTo("Email", email)
                .get()
                .addOnSuccessListener(querySnapshots -> {
                    if (!querySnapshots.isEmpty()) {
                        Toast.makeText(getContext(), "User with this email already exists!", Toast.LENGTH_SHORT).show();
                    } else {
                        showConfirmationDialog(name, email, instituteName, instituteId, randomPassword);
                    }
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Error checking user existence", e));
    }

    private void showConfirmationDialog(String name, String email, String instituteName, String instituteId, String password) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Confirm Director Details");
        builder.setMessage("Name: " + name + "\nEmail: " + email + "\nInstitute: " + instituteName);
        builder.setPositiveButton("Send Email", (dialog, which) -> {
            sendMailInBackground(email, name,password);
            addDirectorToFirestore(name, email, instituteId, password);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
    private void sendMailInBackground(String email, String name , String password) {
        String subject = "🎉 Welcome to ExaMate - Director Account Created!";

        String message = "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "  <style>" +
                "    body { font-family: 'Segoe UI', sans-serif; background-color: #f4f4f4; padding: 20px; color: #333; }" +
                "    .container { background-color: #fff; max-width: 600px; margin: auto; padding: 30px; border-radius: 10px; box-shadow: 0 0 10px rgba(0,0,0,0.05); }" +
                "    .header { font-size: 24px; font-weight: bold; color: #2e7d32; margin-bottom: 20px; }" +
                "    .highlight { background-color: #e8f5e9; padding: 20px; border-radius: 8px; font-size: 16px; }" +
                "    .highlight p { margin: 10px 0; }" +
                "    .footer { font-size: 13px; color: #888; text-align: center; margin-top: 30px; }" +
                "  </style>" +
                "</head>" +
                "<body>" +
                "  <div class='container'>" +
                "    <div class='header'>Welcome aboard, Director " + name + " 👨‍💼</div>" +
                "    <p>We're thrilled to have you as a part of <strong>ExaMate</strong>!</p>" +
                "    <p>Your account has been successfully created. Below are your login credentials:</p>" +
                "    <div class='highlight'>" +
                "      <p><strong>📧 Email:</strong> " + email + "</p>" +
                "      <p><strong>🔑 Temporary Password:</strong> " + password + "</p>" +
                "    </div>" +
                "    <p>💡 <strong>Note:</strong> Please change your password after your first login to ensure your account stays secure.</p>" +
                "    <p>If you need any help or support, don’t hesitate to reach out to our team.</p>" +
                "    <p>Warm regards,<br><strong>ExaMate Team</strong></p>" +
                "    <div class='footer'>📬 Contact us anytime at support@examate.com</div>" +
                "  </div>" +
                "</body>" +
                "</html>";

        JavaMailAPI javaMailAPI = new JavaMailAPI(getActivity(), email, subject, message);
        javaMailAPI.execute();
    }
    private String generateRandomPassword() {
        return String.format("%06d", new Random().nextInt(1000000));
    }
    private void addDirectorToFirestore(String name, String email, String instituteId, String password) {
        try{
        Timestamp timestamp = Timestamp.now();
        String encryptedPassword = EncryptionUtils.encrypt(password);
        Map<String, Object> userData = new HashMap<>();
        userData.put("Email", email);
        userData.put("Password", encryptedPassword);
        userData.put("Role", "Director");
        userData.put("createdAt", timestamp);

        db.collection("Users").add(userData)
                .addOnSuccessListener(userRef -> {
                    String userId = userRef.getId();

                    Map<String, Object> directorData = new HashMap<>();
                    directorData.put("Director_Name", name);
                    directorData.put("Institute_Id", instituteId);
                    directorData.put("User_Id", userId);
                    directorData.put("createdAt", timestamp);
                    directorData.put("modifiedAt", timestamp);

                    db.collection("Directors").add(directorData)
                            .addOnSuccessListener(directorRef -> {
                                Toast.makeText(getContext(), "Director added successfully!", Toast.LENGTH_SHORT).show();
                                navigateToRegistrarDB();
                            })
                            .addOnFailureListener(e -> Log.e("Firestore", "Failed to add director", e));
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Failed to add user", e));
    } catch (Exception e) {
        Toast.makeText(getContext(), "Encryption error: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
    }

    private void navigateToRegistrarDB() {
        startActivity(new Intent(getActivity(), RegistrarDashboardActivity.class));
    }

    private void fetchInstitutes() {
        db.collection("Institutes").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    instituteNames.clear();
                    instituteIds.clear();
                    instituteNames.add("Select Institute");
                    instituteIds.add("");
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        instituteNames.add(document.getString("Institute_Name"));
                        instituteIds.add(document.getId());
                    }
                    instituteSpinner.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, instituteNames));
                });
    }
}