package com.example.finalexam;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.security.Key;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class Profile extends Fragment {

    EditText etName, etEmail, etPassword;
    EditText etCurrentPassword, etNewPassword;
    Button btnChangePassword, btnUpdatePassword, btnEditName;
    TextView tvForgotPassword;

    FirebaseFirestore db;
    String userId, userEmail, userRole;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        etName = view.findViewById(R.id.etName);
        etEmail = view.findViewById(R.id.etEmail);
        etPassword = view.findViewById(R.id.etPassword);
        etCurrentPassword = view.findViewById(R.id.etCurrentPassword);
        etNewPassword = view.findViewById(R.id.etNewPassword);
        btnChangePassword = view.findViewById(R.id.btnChangePassword);
        btnUpdatePassword = view.findViewById(R.id.btnUpdatePassword);
        tvForgotPassword = view.findViewById(R.id.tvForgotPassword);
        btnEditName = view.findViewById(R.id.btnEditName);

        db = FirebaseFirestore.getInstance();

        SharedPreferences prefs = getContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        userId = prefs.getString("userId", null);
        userEmail = prefs.getString("email", null);
        userRole = prefs.getString("role", null);

        if (userId == null || userEmail == null || userRole == null) {
            Toast.makeText(getContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(getActivity(), Login.class));
            getActivity().finish();
            return view;
        }

        loadUserProfile();

        btnChangePassword.setOnClickListener(v -> {
            etCurrentPassword.setVisibility(View.VISIBLE);
            etNewPassword.setVisibility(View.VISIBLE);
            btnUpdatePassword.setVisibility(View.VISIBLE);
            tvForgotPassword.setVisibility(View.VISIBLE);
        });

        btnUpdatePassword.setOnClickListener(v -> {
            String current = etCurrentPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();

            if (current.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(getContext(), "Fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("Users").document(userId).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String encryptedStored = doc.getString("Password");
                    String decryptedStored = AESHelper.decrypt(encryptedStored);

                    if (decryptedStored.equals(current)) {
                        String encryptedNew = AESHelper.encrypt(newPass);
                        db.collection("Users").document(userId).update("Password", encryptedNew);
                        Toast.makeText(getContext(), "Password Updated", Toast.LENGTH_SHORT).show();
                        etPassword.setText(newPass);
                        etCurrentPassword.setVisibility(View.GONE);
                        etNewPassword.setVisibility(View.GONE);
                        btnUpdatePassword.setVisibility(View.GONE);
                        tvForgotPassword.setVisibility(View.GONE);
                    } else {
                        Toast.makeText(getContext(), "Current password incorrect", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        });

        tvForgotPassword.setOnClickListener(v -> showForgotDialog());

        btnEditName.setOnClickListener(v -> {
            if (!etName.isEnabled()) {
                etName.setEnabled(true);
                etName.requestFocus();
                btnEditName.setText("Save Name");
            } else {
                String newName = etName.getText().toString().trim();
                if (newName.isEmpty()) {
                    Toast.makeText(getContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show();
                    return;
                }

                String roleCollection = userRole.equalsIgnoreCase("director") ? "Directors" : "Faculties";
                String nameField = userRole.equalsIgnoreCase("director") ? "Director_Name" : "Faculty_Name";

                db.collection(roleCollection)
                        .whereEqualTo("User_Id", userId)
                        .get()
                        .addOnSuccessListener(snapshot -> {
                            if (!snapshot.isEmpty()) {
                                DocumentSnapshot doc = snapshot.getDocuments().get(0);
                                String oldName = doc.getString(nameField);
                                if (newName.equals(oldName)) {
                                    Toast.makeText(getContext(), "Name is already up to date", Toast.LENGTH_SHORT).show();
                                } else {
                                    String docId = doc.getId();
                                    db.collection(roleCollection).document(docId).update(nameField, newName)
                                            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Name updated", Toast.LENGTH_SHORT).show())
                                            .addOnFailureListener(e -> Toast.makeText(getContext(), "Update failed", Toast.LENGTH_SHORT).show());
                                }
                                etName.setEnabled(false);
                                btnEditName.setText("Edit Name");
                            }
                        });
            }
        });

        return view;
    }

    private void loadUserProfile() {
        db.collection("Users").document(userId).get().addOnSuccessListener(document -> {
            if (document.exists()) {
                String encryptedPass = document.getString("Password");
                String decryptedPass = AESHelper.decrypt(encryptedPass);

                etEmail.setText(userEmail);
                etPassword.setText(decryptedPass);

                String roleCollection = userRole.equalsIgnoreCase("director") ? "Directors" : "Faculties";
                String nameField = userRole.equalsIgnoreCase("director") ? "Director_Name" : "Faculty_Name";

                db.collection(roleCollection)
                        .whereEqualTo("User_Id", userId)
                        .get()
                        .addOnSuccessListener(snapshot -> {
                            if (!snapshot.isEmpty()) {
                                DocumentSnapshot snap = snapshot.getDocuments().get(0);
                                etName.setText(snap.getString(nameField));
                            }
                        });
            }
        });
    }

    private void showForgotDialog() {
        String generatedOtp = String.valueOf((int) (Math.random() * 900000) + 100000);

        SharedPreferences prefs = getContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        prefs.edit().putString("OTP", generatedOtp).apply();
        sendMailInBackground(userEmail, "User", generatedOtp);
        Toast.makeText(getContext(), "OTP sent to your registered email: " + userEmail, Toast.LENGTH_LONG).show();

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_change_password, null);

        EditText etOtp = dialogView.findViewById(R.id.etOtp);
        EditText etNewPass = dialogView.findViewById(R.id.etNewPass);
        Button btnVerifyOtp = dialogView.findViewById(R.id.btnVerifyOtp);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        dialog.show();

        btnVerifyOtp.setOnClickListener(v -> {
            String enteredOtp = etOtp.getText().toString().trim();
            String newPassword = etNewPass.getText().toString().trim();
            String savedOtp = prefs.getString("OTP", "");

            if (enteredOtp.isEmpty() || newPassword.isEmpty()) {
                Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!enteredOtp.equals(savedOtp)) {
                Toast.makeText(getContext(), "Invalid OTP", Toast.LENGTH_SHORT).show();
                return;
            }

            String encryptedNewPassword = AESHelper.encrypt(newPassword);
            db.collection("Users").document(userId).update("Password", encryptedNewPassword)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(getContext(), "Password Reset Successful", Toast.LENGTH_SHORT).show();
                        etPassword.setText(newPassword);
                        dialog.dismiss();
                        etCurrentPassword.setVisibility(View.GONE);
                        etNewPassword.setVisibility(View.GONE);
                        btnUpdatePassword.setVisibility(View.GONE);
                        tvForgotPassword.setVisibility(View.GONE);
                    });
        });
    }

    private void sendMailInBackground(String email, String name, String otp) {
        String subject = "🔐 OTP Verification - ExaMate";
        String message = "<!DOCTYPE html><html><head><style>" +
                "body { font-family: 'Segoe UI'; background-color: #f9f9f9; padding: 20px; }" +
                ".container { background: #fff; padding: 20px; border-radius: 10px; }" +
                ".otp-box { font-size: 24px; font-weight: bold; background: #e8f5e9; color: #4CAF50; padding: 15px; text-align: center; border-radius: 8px; }" +
                "</style></head><body><div class='container'>" +
                "<h2>Hi " + name + ",</h2><p>Your OTP for password reset is:</p>" +
                "<div class='otp-box'>" + otp + "</div>" +
                "<p>Do not share this with anyone.</p><p>Regards,<br>ExaMate Team</p></div></body></html>";

        JavaMailAPI javaMailAPI = new JavaMailAPI(getActivity(), email, subject, message);
        javaMailAPI.execute();
    }

    // AES Encryption/Decryption Helper
    static class AESHelper {
        private static final String ALGORITHM = "AES";
        private static final String KEY = "MySecretKey12345"; // 16 char key

        public static String encrypt(String value) {
            try {
                Key key = new SecretKeySpec(KEY.getBytes(), ALGORITHM);
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(Cipher.ENCRYPT_MODE, key);
                byte[] encVal = cipher.doFinal(value.getBytes());
                return Base64.encodeToString(encVal, Base64.DEFAULT);
            } catch (Exception e) {
                return value;
            }
        }

        public static String decrypt(String value) {
            try {
                Key key = new SecretKeySpec(KEY.getBytes(), ALGORITHM);
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(Cipher.DECRYPT_MODE, key);
                byte[] decoded = Base64.decode(value, Base64.DEFAULT);
                byte[] decVal = cipher.doFinal(decoded);
                return new String(decVal);
            } catch (Exception e) {
                return value;
            }
        }
    }
}
