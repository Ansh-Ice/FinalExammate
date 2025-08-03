package com.example.finalexam;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ListView;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.example.finalexam.Registrar.adddirectorFragment;
import com.example.finalexam.Registrar.addinstituteFragment;
import com.example.finalexam.Registrar.removedirectorFragment;
import com.example.finalexam.Registrar.removeinstituteFragment;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class RegistrarDashboardActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Toolbar toolbar;
    private ListView instituteListView;

    private TextView txtTotalInstitutes, txtTotalFaculty, txtTotalStudents;
    private MaterialButton btnAddInstitute, btnAddDirector;

    private FirebaseFirestore db;
    private Animation bounce, slideUp;

    private boolean isListViewVisible = false;  // Track the visibility of the ListView

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_dashboard);

        // Firebase setup
        db = FirebaseFirestore.getInstance();

        // UI Components
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        toolbar = findViewById(R.id.toolbar);
        txtTotalInstitutes = findViewById(R.id.txt_total_institutes);
        txtTotalFaculty = findViewById(R.id.txt_total_faculty);
        txtTotalStudents = findViewById(R.id.txt_total_students);
        btnAddInstitute = findViewById(R.id.btnAddInstitute);
        btnAddDirector = findViewById(R.id.btnAddDirector);
        instituteListView = findViewById(R.id.listView);

        // Toolbar and Drawer setup
        setSupportActionBar(toolbar);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // Load animations
        slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up);
        bounce = AnimationUtils.loadAnimation(this, R.anim.bounce);

        // Animate and load stats
        animateTextView(txtTotalInstitutes);
        animateTextView(txtTotalFaculty);
        animateTextView(txtTotalStudents);
        loadStatistics();

        // Animate buttons smoothly
        animateButton(btnAddInstitute);
        animateButton(btnAddDirector);

        // Navigation item selection
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.addinstitute) {
                instituteListView.setVisibility(View.GONE);
                callFragment(new addinstituteFragment());
            } else if (id == R.id.removeinstitute) {
                instituteListView.setVisibility(View.GONE);
                callFragment(new removeinstituteFragment());
            } else if (id == R.id.adddirector) {
                instituteListView.setVisibility(View.GONE);
                callFragment(new adddirectorFragment());
            } else if (id == R.id.removedirector) {
                instituteListView.setVisibility(View.GONE);
                callFragment(new removedirectorFragment());
            } else if (id == R.id.logout) {
                logoutUser();
            }

            drawerLayout.closeDrawers();
            return true;
        });

        // OnClick animations and actions
        btnAddInstitute.setOnClickListener(v -> {
            instituteListView.setVisibility(View.GONE);
            v.startAnimation(bounce);
            callFragment(new addinstituteFragment());
        });

        btnAddDirector.setOnClickListener(v -> {
            instituteListView.setVisibility(View.GONE);
            v.startAnimation(bounce);
            callFragment(new adddirectorFragment());
        });

        // Click listener for total institutes
        txtTotalInstitutes.setOnClickListener(v -> {
            if (isListViewVisible) {
                // If the ListView is visible, hide it
                instituteListView.setVisibility(View.GONE);
            } else {
                // If the ListView is hidden, show it
                loadInstituteDetails();
            }
            // Toggle the visibility flag
            isListViewVisible = !isListViewVisible;
        });

        txtTotalFaculty.setOnClickListener(v -> {
            if (isListViewVisible) {
                // If the ListView is visible, hide it
                instituteListView.setVisibility(View.GONE);
            } else {
                // If the ListView is hidden, show it
                loadFacultyDetails();
            }
            // Toggle the visibility flag
            isListViewVisible = !isListViewVisible;
        });

        txtTotalStudents.setOnClickListener(v -> {
            if (isListViewVisible) {
                // If the ListView is visible, hide it
                instituteListView.setVisibility(View.GONE);
            } else {
                // If the ListView is hidden, show it
                loadStudentsDetails();
            }
            // Toggle the visibility flag
            isListViewVisible = !isListViewVisible;
        });
    }

    private void callFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.slide_in_from_right, R.anim.slide_out_to_left)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void logoutUser() {
        SharedPreferences sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.clear();
        editor.apply();

        FirebaseAuth.getInstance().signOut();
        GoogleSignIn.getClient(this, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
                .addOnCompleteListener(this, task -> {
                    Toast.makeText(getApplicationContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();
                });

        Intent i = new Intent(getApplicationContext(), Login.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }

    private void loadStatistics() {
        db.collection("Institutes").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    animateCount(txtTotalInstitutes, count);
                });

        db.collection("Users").whereEqualTo("Role", "Faculty").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    animateCount(txtTotalFaculty, count);
                });

        db.collection("Users").whereEqualTo("Role", "Student").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    animateCount(txtTotalStudents, count);
                });
    }

    private void animateCount(TextView textView, int finalValue) {
        textView.setVisibility(View.VISIBLE);
        textView.startAnimation(slideUp);

        ValueAnimator animator = ValueAnimator.ofInt(0, finalValue);
        animator.setDuration(1000); // Duration in ms
        animator.addUpdateListener(animation -> {
            textView.setText(String.valueOf(animation.getAnimatedValue()));
        });
        animator.start();
    }

    private void animateTextView(TextView textView) {
        textView.setVisibility(View.INVISIBLE);
        textView.setAlpha(0f);
        textView.animate()
                .alpha(1f)
                .setDuration(600)
                .setStartDelay(300)
                .start();
    }

    private void animateButton(MaterialButton button) {
        button.setScaleX(0.5f);
        button.setScaleY(0.5f);
        button.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(600)
                .setStartDelay(400)
                .start();
    }

    private void loadInstituteDetails() {
        // Fetch Institutes from Institutes collection
        db.collection("Institutes")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> instituteDetails = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String instituteId = doc.getId();
                        String instituteName = doc.getString("Institute_Name");

                        // Fetch Director details using InstituteId
                        db.collection("Directors")
                                .whereEqualTo("Institute_Id", instituteId)
                                .get()
                                .addOnSuccessListener(directorSnapshots -> {
                                    if (!directorSnapshots.isEmpty()) {
                                        for (QueryDocumentSnapshot directorDoc : directorSnapshots) {
                                            String directorName = directorDoc.getString("Director_Name");

                                            // Combine institute name and director name
                                            instituteDetails.add("Institute Name: " + instituteName + "\nDirector Name: " + directorName);

                                            // Update ListView after fetching director details
                                            updateListView(instituteDetails);
                                        }
                                    } else {
                                        // Handle case when no director is found for the institute
                                        instituteDetails.add("Institute Name: " + instituteName + "\nDirector Name:  No director assigned yet");
                                        updateListView(instituteDetails);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Error fetching director details", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error fetching institutes", Toast.LENGTH_SHORT).show();
                });
    }
    private void loadFacultyDetails() {
        db.collection("Faculties")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> facultyList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String facultyName = doc.getString("Faculty_Name");
                        facultyList.add("Faculty Name: " + facultyName);
                    }
                    updateListView(facultyList); // reuse same ListView
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error fetching faculty details", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadStudentsDetails() {
        db.collection("Students")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> studentList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String studentName = doc.getString("Name");
                        studentList.add("Student Name: " + studentName);
                    }
                    updateListView(studentList); // reuse same ListView
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error fetching Student details", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateListView(List<String> dataList) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.list_item_card,
                R.id.itemText,
                dataList // <-- Pass the actual data here
        );

        instituteListView.setAdapter(adapter);
        instituteListView.setVisibility(View.VISIBLE); // Also make sure it's shown
    }

}