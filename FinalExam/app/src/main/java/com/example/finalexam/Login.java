package com.example.finalexam;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.*;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class Login extends AppCompatActivity {

    private static final int RC_SIGN_IN = 1001;

    EditText eduser, edpassword;
    Button btnlogin, btnGoogleLogin;
    TextView tvForgotPassword;

    GoogleSignInClient googleSignInClient;
    FirebaseAuth firebaseAuth;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        String role = sharedPref.getString("role", null);
        String userId = sharedPref.getString("userId", null);

        if (role != null && userId != null) {
            redirectToDashboard(role, sharedPref.getString("instituteId", null));
            return;
        }

        setContentView(R.layout.activity_login);

        // 🌟 Fade-in animation on layout
        LinearLayout loginLayout = findViewById(R.id.loginContainer); // Make sure your layout has this ID
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        loginLayout.startAnimation(fadeIn);

        eduser = findViewById(R.id.eduser);
        edpassword = findViewById(R.id.edpassword);
        btnlogin = findViewById(R.id.btnlogin);
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

// 🔄 Load and apply focus animation to EditTexts
        Animation focusAnim = AnimationUtils.loadAnimation(this, R.anim.edittext_focus_scale);

        eduser.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                v.startAnimation(focusAnim);  // Apply animation
                eduser.setBackgroundResource(R.drawable.edittext_focus_background);  // Change background
            } else {
                eduser.setBackgroundResource(R.drawable.edittext_normal_background);  // Revert to normal background
            }
        });

        edpassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                v.startAnimation(focusAnim);  // Apply animation
                edpassword.setBackgroundResource(R.drawable.edittext_focus_background);  // Change background
            } else {
                edpassword.setBackgroundResource(R.drawable.edittext_normal_background);  // Revert to normal background
            }
        });




        firebaseAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);

        edpassword.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (event.getRawX() >= (edpassword.getRight() - edpassword.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width())) {
                    if (edpassword.getInputType() == (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)) {
                        edpassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                        edpassword.setCompoundDrawablesWithIntrinsicBounds(R.drawable.password, 0, R.drawable.openeye, 0);
                    } else {
                        edpassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                        edpassword.setCompoundDrawablesWithIntrinsicBounds(R.drawable.password, 0, R.drawable.closeeye, 0);
                    }
                    edpassword.setSelection(edpassword.getText().length());
                    return true;
                }
            }
            return false;
        });

        btnlogin.setOnClickListener(v -> loginUser());
        tvForgotPassword.setOnClickListener(v -> showForgotDialog());
        btnGoogleLogin.setOnClickListener(v -> {
            googleSignInClient.signOut().addOnCompleteListener(this, task ->
                    startActivityForResult(googleSignInClient.getSignInIntent(), RC_SIGN_IN)
            );
        });
    }

    private void loginUser() {
        String email = eduser.getText().toString().trim().toLowerCase();
        String password = edpassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter Username and Password", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("Users")
                .whereEqualTo("Email", email)
                .get()
                .addOnSuccessListener(userSnapshots -> {
                    if (!userSnapshots.isEmpty()) {
                        DocumentSnapshot userDoc = userSnapshots.getDocuments().get(0);
                        String encryptedPassword = userDoc.getString("Password");
                        String decryptedPassword = Profile.AESHelper.decrypt(encryptedPassword);

                        if (password.equals(decryptedPassword)) {
                            String role = userDoc.getString("Role");
                            String userId = userDoc.getId();
                            saveAndRedirect(userId, email, role);
                        } else {
                            Toast.makeText(this, "Invalid Username or Password", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Invalid Username or Password", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Login Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void showForgotDialog() {
        AlertDialog.Builder emailPrompt = new AlertDialog.Builder(this);
        View emailView = LayoutInflater.from(this).inflate(R.layout.dialog_enter_email, null);
        EditText etEmail = emailView.findViewById(R.id.etEmail);
        emailPrompt.setView(emailView);

        emailPrompt.setPositiveButton("Send OTP", (dialogInterface, i) -> {
            String email = etEmail.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("Users")
                    .whereEqualTo("Email", email)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            DocumentSnapshot userDoc = querySnapshot.getDocuments().get(0);
                            String userId = userDoc.getId();
                            String generatedOtp = String.valueOf((int) (Math.random() * 900000) + 100000);

                            SharedPreferences prefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
                            prefs.edit().putString("OTP", generatedOtp).putString("resetUserId", userId).apply();

                            sendMailInBackground(email, "User", generatedOtp);
                            showOtpDialog(email);
                        } else {
                            Toast.makeText(this, "Email not found", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        emailPrompt.setNegativeButton("Cancel", null);
        emailPrompt.show();
    }

    private void showOtpDialog(String email) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_change_password, null);

        EditText etOtp = dialogView.findViewById(R.id.etOtp);
        EditText etNewPass = dialogView.findViewById(R.id.etNewPass);
        Button btnVerifyOtp = dialogView.findViewById(R.id.btnVerifyOtp);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        dialog.show();

        btnVerifyOtp.setOnClickListener(v -> {
            String enteredOtp = etOtp.getText().toString().trim();
            String newPassword = etNewPass.getText().toString().trim();

            SharedPreferences prefs = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
            String savedOtp = prefs.getString("OTP", "");
            String userId = prefs.getString("resetUserId", "");

            if (enteredOtp.isEmpty() || newPassword.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!enteredOtp.equals(savedOtp)) {
                Toast.makeText(this, "Invalid OTP", Toast.LENGTH_SHORT).show();
                return;
            }

            String encryptedNewPassword = Profile.AESHelper.encrypt(newPassword);
            db.collection("Users").document(userId).update("Password", encryptedNewPassword)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Password Reset Successful", Toast.LENGTH_SHORT).show();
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

        JavaMailAPI javaMailAPI = new JavaMailAPI(getApplicationContext(), email, subject, message);
        javaMailAPI.execute();
    }

    private void saveAndRedirect(String userId, String email, String role) {
        SharedPreferences sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putString("userId", userId);
        editor.putString("email", email);
        editor.putString("role", role);

        if (role.equalsIgnoreCase("director")) {
            db.collection("Directors")
                    .whereEqualTo("User_Id", userId)
                    .get()
                    .addOnSuccessListener(docs -> {
                        if (!docs.isEmpty()) {
                            String instituteId = docs.getDocuments().get(0).getString("Institute_Id");
                            editor.putString("instituteId", instituteId);
                            editor.apply();
                            startActivity(new Intent(this, DirectorDashboardActivity.class));
                            finish();
                        } else {
                            Toast.makeText(this, "Director Info Not Found", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else if(role.equalsIgnoreCase("student")) {
            db.collection("Students")
                    .whereEqualTo("User_Id", userId)
                    .get()
                    .addOnSuccessListener(docs -> {
                        if (!docs.isEmpty()) {
                            String UserId = docs.getDocuments().get(0).getString("User_Id");
                            editor.putString("UserId", UserId);
                            editor.apply();
                            startActivity(new Intent(this, Student_DashboardActivity.class));
                            finish();
                        } else {
                            Toast.makeText(this, "Student Info Not Found", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            editor.apply();
            redirectToDashboard(role, null);
        }
    }

    private void redirectToDashboard(String role, String instituteId) {
        Intent intent;
        switch (role.toLowerCase()) {
            case "registrar":
                intent = new Intent(this, RegistrarDashboardActivity.class);
                break;
            case "director":
                intent = new Intent(this, DirectorDashboardActivity.class);
                break;
            case "faculty":
                intent = new Intent(this, Faculty_DashbordActivity.class);
                break;
            case "student":
                intent = new Intent(this, Student_DashboardActivity.class);
                break;
            default:
                Toast.makeText(this, "Unknown role", Toast.LENGTH_SHORT).show();
                return;
        }
        startActivity(intent);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    firebaseAuthWithGoogle(account);
                }
            } catch (ApiException e) {
                Toast.makeText(this, "Google Sign-In failed", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(GoogleSignInAccount account) {
        AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
        firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    String email = account.getEmail();
                    db.collection("Users")
                            .whereEqualTo("Email", email)
                            .get()
                            .addOnSuccessListener(querySnapshot -> {
                                if (!querySnapshot.isEmpty()) {
                                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                                    String role = doc.getString("Role");
                                    String userId = doc.getId();
                                    saveAndRedirect(userId, email, role);
                                } else {
                                    Toast.makeText(this, "This email is not registered", Toast.LENGTH_LONG).show();
                                    firebaseAuth.signOut();
                                }
                            });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Google Sign-In Error", Toast.LENGTH_SHORT).show()
                );
    }
}
