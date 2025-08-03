package com.example.finalexam;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;


import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.FragmentTransaction;

import com.example.finalexam.Faculty.AddStudentFragment;
import com.example.finalexam.Faculty.CalendarFragment;
import com.example.finalexam.Faculty.CreateQuizActivity;
import com.example.finalexam.Faculty.QuestionBankFragment;
import com.example.finalexam.Faculty.SettingsFragment;
import com.example.finalexam.Faculty.SubjectsFragment;
import com.example.finalexam.Faculty.ToDoFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class Faculty_DashbordActivity extends AppCompatActivity {

    DrawerLayout drawerLayout;
    NavigationView navigationView;
    Toolbar toolbar;
    BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        SharedPreferences sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_dashbord);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        toolbar = findViewById(R.id.toolbar);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.setDrawerIndicatorEnabled(true); // 👈 ADD THIS LINE
        toggle.syncState();


        // Load SubjectsFragment manually and mark as selected
        loadFragment(new SubjectsFragment());
        bottomNavigationView.setSelectedItemId(R.id.nav_subjects);



        bottomNavigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_subjects) {
                loadFragment(new SubjectsFragment());
            } else if (id == R.id.nav_calendar) {
                loadFragment(new CalendarFragment());
            } else if (id == R.id.nav_todo) {
                loadFragment(new ToDoFragment());
            } else if (id == R.id.nav_question_bank) {
                loadFragment(new QuestionBankFragment());
            }
            return true;
        });

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.profile) {
                loadFragment(new Profile());
            } else if (id == R.id.nav_settings) {
                loadFragment(new SettingsFragment());
            }else if (id == R.id.addstudent) {
                loadFragment(new AddStudentFragment());
            }else if (id == R.id.logout) {
                SharedPreferences.Editor editor = sharedPref.edit();
                editor.clear(); // Clears all saved login/session data
                editor.apply();

                Intent i = new Intent(getApplicationContext(), Login.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Clears back stack
                startActivity(i);
                finish(); // Finish current activity
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });


        String userId = sharedPref.getString("userId", null);

        if (userId != null) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            db.collection("Faculties")
                    .whereEqualTo("User_Id", userId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        if (!queryDocumentSnapshots.isEmpty()) {
                            DocumentSnapshot facultyDoc = queryDocumentSnapshots.getDocuments().get(0);
                            String facultyName = facultyDoc.getString("Name");
                            String facultyId = facultyDoc.getId(); // Use document ID as faculty ID

                            // Save facultyId to SharedPreferences
                            SharedPreferences.Editor editor = sharedPref.edit();
                            editor.putString("facultyId", facultyId);
                            editor.apply();

                            // Set Toolbar title to greeting
                            if (facultyName != null) {
                                getSupportActionBar().setTitle("Hello, " + facultyName + " 👋");
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error loading faculty info", Toast.LENGTH_SHORT).show();
                    });
        }

        FloatingActionButton fabAddQuiz = findViewById(R.id.fab_add_quiz);
        fabAddQuiz.setOnClickListener(v -> {
            // Restart current activity (CreateQuizActivity)
            Intent intent = new Intent(getApplicationContext(), CreateQuizActivity.class);
            startActivity(intent);
        });


    }

    private void loadFragment(Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.setCustomAnimations(R.anim.zoom_in, R.anim.zoom_out);
        transaction.replace(R.id.fragment_container, fragment);
        transaction.commit();
    }

}