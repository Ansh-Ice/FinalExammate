package com.example.finalexam.Student;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.JavaMailAPI;
import com.example.finalexam.Login;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.security.Key;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class StudentProfileFragment extends Fragment {

    private EditText etName, etEmail, etPassword, etCurrentPassword, etNewPassword;
    private Button btnChangePassword, btnUpdatePassword, btnEditName;
    private TextView tvForgotPassword;

    private FirebaseFirestore db;
    private String userId, userEmail;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_student_profile, container, false);
        initViews(view);
        initFirebase();
        checkLoggedIn();
        loadStudentProfile();
        setupListeners();
        return view;
    }

    private void initViews(View view) {
        etName = view.findViewById(R.id.etName);
        etEmail = view.findViewById(R.id.etEmail);
        etPassword = view.findViewById(R.id.etPassword);
        etCurrentPassword = view.findViewById(R.id.etCurrentPassword);
        etNewPassword = view.findViewById(R.id.etNewPassword);
        btnChangePassword = view.findViewById(R.id.btnChangePassword);
        btnUpdatePassword = view.findViewById(R.id.btnUpdatePassword);
        btnEditName = view.findViewById(R.id.btnEditName);
        tvForgotPassword = view.findViewById(R.id.tvForgotPassword);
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
    private void initFirebase() {
        db = FirebaseFirestore.getInstance();
    }

    private void checkLoggedIn() {
        SharedPreferences prefs = getContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        userId = prefs.getString("userId", null);
        userEmail = prefs.getString("email", null);

        if (userId == null || userEmail == null) {
            Toast.makeText(getContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(getActivity(), Login.class));
            getActivity().finish();
        }
    }

    private void setupListeners() {
        btnChangePassword.setOnClickListener(v -> togglePasswordFields(true));

        btnUpdatePassword.setOnClickListener(v -> {
            String current = etCurrentPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();

            if (current.isEmpty() || newPass.isEmpty()) {
                showToast("Fill all fields");
                return;
            }

            db.collection("Users").document(userId).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String encryptedStored = doc.getString("Password");
                    String decryptedStored = AESHelper.decrypt(encryptedStored);

                    if (decryptedStored.equals(current)) {
                        db.collection("Users").document(userId).update("Password", AESHelper.encrypt(newPass));
                        etPassword.setText(newPass);
                        showToast("Password Updated");
                    } else {
                        showToast("Current password incorrect");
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
                    showToast("Name cannot be empty");
                    return;
                }

                db.collection("Students").whereEqualTo("User_Id", userId).get().addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        String oldName = doc.getString("Name");
                        if (!newName.equals(oldName)) {
                            db.collection("Students").document(doc.getId())
                                    .update("Name", newName)
                                    .addOnSuccessListener(aVoid -> showToast("Name updated"))
                                    .addOnFailureListener(e -> showToast("Update failed"));
                        } else {
                            showToast("Name is already up to date");
                        }
                        etName.setEnabled(false);
                        btnEditName.setText("Edit Name");
                    }
                });
            }
        });
    }

    private void loadStudentProfile() {
        db.collection("Users").document(userId).get().addOnSuccessListener(document -> {
            if (document.exists()) {
                String decryptedPass = AESHelper.decrypt(document.getString("Password"));
                etEmail.setText(userEmail);
                etPassword.setText(decryptedPass);

                db.collection("Students").whereEqualTo("User_Id", userId).get().addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot snap = snapshot.getDocuments().get(0);
                        etName.setText(snap.getString("Name"));
                    }
                });
            }
        });
    }

    private void showForgotDialog() {
        String generatedOtp = String.valueOf((int) (Math.random() * 900000) + 100000);
        SharedPreferences prefs = getContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        prefs.edit().putString("OTP", generatedOtp).apply();

        sendMailInBackground(userEmail, "Student", generatedOtp);
        showToast("OTP sent to your email: " + userEmail);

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
                showToast("Please fill all fields");
                return;
            }

            if (!enteredOtp.equals(savedOtp)) {
                showToast("Invalid OTP");
                return;
            }

            db.collection("Users").document(userId)
                    .update("Password", AESHelper.encrypt(newPassword))
                    .addOnSuccessListener(unused -> {
                        showToast("Password Reset Successful");
                        etPassword.setText(newPassword);
                        dialog.dismiss();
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

    private void togglePasswordFields(boolean visible) {
        int vis = visible ? View.VISIBLE : View.GONE;
        etCurrentPassword.setVisibility(vis);
        etNewPassword.setVisibility(vis);
        btnUpdatePassword.setVisibility(vis);
        tvForgotPassword.setVisibility(vis);
    }

    private void showToast(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }

    static class AESHelper {
        private static final String ALGORITHM = "AES";
        private static final String KEY = "MySecretKey12345"; // 16 chars

        public static String encrypt(String value) {
            try {
                Key key = new SecretKeySpec(KEY.getBytes(), ALGORITHM);
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(Cipher.ENCRYPT_MODE, key);
                return Base64.encodeToString(cipher.doFinal(value.getBytes()), Base64.DEFAULT);
            } catch (Exception e) {
                return value;
            }
        }

        public static String decrypt(String value) {
            try {
                Key key = new SecretKeySpec(KEY.getBytes(), ALGORITHM);
                Cipher cipher = Cipher.getInstance(ALGORITHM);
                cipher.init(Cipher.DECRYPT_MODE, key);
                return new String(cipher.doFinal(Base64.decode(value, Base64.DEFAULT)));
            } catch (Exception e) {
                return value;
            }
        }
    }
}
