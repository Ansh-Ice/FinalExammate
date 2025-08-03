package com.example.finalexam;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.finalexam.Director.AllocateSubjectToFacultyFragment;
import com.example.finalexam.Director.addcourseFragment;
import com.example.finalexam.Director.addfecultyFragment;
import com.example.finalexam.Director.addsubjectFragment;
import com.example.finalexam.Director.quizreportFragment;
import com.example.finalexam.Director.removecouresFragment;
import com.example.finalexam.Director.removefecultyFragment;
import com.example.finalexam.Director.removesubjectFragment;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class DirectorDashboardActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Toolbar toolbar;
    private ListView instituteListView;
    private boolean isListViewVisible = false;
    private CardView card_courses, card_subjects, card_faculty, card_students;

    private TextView txtTotalCourses, txtTotalSubjects, txtTotalFaculty, txtTotalStudents;
    private FirebaseFirestore db;
    private String instituteId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_director_dashboard);

        db = FirebaseFirestore.getInstance();

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        toolbar = findViewById(R.id.toolbar);
        instituteListView = findViewById(R.id.listView);
        card_courses = findViewById(R.id.card_courses);
        card_subjects = findViewById(R.id.card_subjects);
        card_faculty = findViewById(R.id.card_faculty);
        card_students = findViewById(R.id.card_students);

        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        txtTotalCourses = findViewById(R.id.txt_total_courses);
        txtTotalSubjects = findViewById(R.id.txt_total_subjects);
        txtTotalFaculty = findViewById(R.id.txt_total_faculty);
        txtTotalStudents = findViewById(R.id.txt_total_students);

        instituteId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("instituteId", "");

        loadStatistics();

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            card_courses.setVisibility(View.GONE);
            card_subjects.setVisibility(View.GONE);
            card_faculty.setVisibility(View.GONE);
            card_students.setVisibility(View.GONE);
            instituteListView.setVisibility(View.GONE);

            if (id == R.id.add_course) {
                callFragment(new addcourseFragment());
            } else if (id == R.id.remove_course) {
                callFragment(new removecouresFragment());
            } else if (id == R.id.add_subject) {
                callFragment(new addsubjectFragment());
            } else if (id == R.id.remove_subject) {
                callFragment(new removesubjectFragment());
            } else if (id == R.id.add_faculty) {
                callFragment(new addfecultyFragment());
            } else if (id == R.id.alocate) {
                callFragment(new AllocateSubjectToFacultyFragment());
            } else if (id == R.id.remove_faculty) {
                callFragment(new removefecultyFragment());
            } else if (id == R.id.report_quizzes) {
                callFragment(new quizreportFragment());
            } else if (id == R.id.profile) {
                callFragment(new Profile());
            } else if (id == R.id.logout) {
                logout();
            }

            drawerLayout.closeDrawers();
            return true;
        });

        txtTotalCourses.setOnClickListener(v -> {
            if (isListViewVisible) {
                // If the ListView is visible, hide it
                instituteListView.setVisibility(View.GONE);
            } else {
                // If the ListView is hidden, show it
                loadCourseDetails();
            }
            // Toggle the visibility flag
            isListViewVisible = !isListViewVisible;
        });

        txtTotalSubjects.setOnClickListener(v -> {
            if (isListViewVisible) {
                // If the ListView is visible, hide it
                instituteListView.setVisibility(View.GONE);
            } else {
                // If the ListView is hidden, show it
                loadSubjectDetails();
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

    private void toggleListView(Runnable loadFunction) {
        if (isListViewVisible) {
            instituteListView.setVisibility(View.GONE);
        } else {
            loadFunction.run();
        }
        isListViewVisible = !isListViewVisible;
    }
    @Override
    protected void onResume() {
        super.onResume();

        // Show main cards again when coming back from any fragment
        card_courses.setVisibility(View.VISIBLE);
        card_subjects.setVisibility(View.VISIBLE);
        card_faculty.setVisibility(View.VISIBLE);
        card_students.setVisibility(View.VISIBLE);
        instituteListView.setVisibility(View.GONE);
        isListViewVisible = false;
    }

    private void logout() {
        SharedPreferences sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.clear();
        editor.apply();

        FirebaseAuth.getInstance().signOut();
        GoogleSignIn.getClient(this, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
                .addOnCompleteListener(this, task -> {
                    Toast.makeText(getApplicationContext(), "Logged out successfully", Toast.LENGTH_SHORT).show();
                    Intent i = new Intent(getApplicationContext(), Login.class);
                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                });
    }

    private void loadStatistics() {
        db.collection("Courses")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(courseSnapshots -> {
                    txtTotalCourses.setText("Courses: " + courseSnapshots.size());

                    List<String> courseIds = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : courseSnapshots) {
                        courseIds.add(doc.getId());
                    }

                    if (!courseIds.isEmpty()) {
                        db.collection("Subjects")
                                .whereIn("Course_Id", courseIds)
                                .get()
                                .addOnSuccessListener(subjectSnapshots ->
                                        txtTotalSubjects.setText("Subjects: " + subjectSnapshots.size()));
                    } else {
                        txtTotalSubjects.setText("Subjects: 0");
                    }

// Move this outside
                    db.collection("Students")
                            .whereEqualTo("Institute_Id", instituteId)
                            .get()
                            .addOnSuccessListener(studentSnapshots ->
                                    txtTotalStudents.setText("Students: " + studentSnapshots.size()));

                });

        db.collection("Faculties")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(facultySnapshots ->
                        txtTotalFaculty.setText("Faculty: " + facultySnapshots.size()));
    }

    private void loadFacultyDetails() {
        db.collection("Faculties")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> facultyList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String name = doc.getString("Faculty_Name");
                        facultyList.add("Faculty Name: " + name);
                    }
                    updateListView(facultyList);
                })
                .addOnFailureListener(e -> showToast("Error fetching faculty details"));
    }

    private void loadStudentsDetails() {
        db.collection("Courses")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(courseSnapshots -> {
                    List<String> courseIds = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : courseSnapshots) {
                        courseIds.add(doc.getId());
                    }

                    db.collection("Students")
                            .whereIn("Course_Id", courseIds)
                            .get()
                            .addOnSuccessListener(studentSnapshots -> {
                                List<String> studentList = new ArrayList<>();
                                for (QueryDocumentSnapshot doc : studentSnapshots) {
                                    String name = doc.getString("Name");
                                    studentList.add("Student Name: " + name);
                                }
                                updateListView(studentList);
                            });
                })
                .addOnFailureListener(e -> showToast("Error fetching student details"));
    }

    private void loadCourseDetails() {
        db.collection("Courses")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> courseList = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String name = doc.getString("CourseName");
                        courseList.add("Course Name: " + name);
                    }
                    updateListView(courseList);
                })
                .addOnFailureListener(e -> showToast("Error fetching course details"));
    }

    private void loadSubjectDetails() {
        db.collection("Courses")
                .whereEqualTo("InstituteId", instituteId)
                .get()
                .addOnSuccessListener(courseSnapshots -> {
                    List<String> courseIds = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : courseSnapshots) {
                        courseIds.add(doc.getId());
                    }

                    db.collection("Subjects")
                            .whereIn("Course_Id", courseIds)
                            .get()
                            .addOnSuccessListener(subjectSnapshots -> {
                                List<String> subjectList = new ArrayList<>();
                                for (QueryDocumentSnapshot doc : subjectSnapshots) {
                                    String name = doc.getString("Subject_Name");
                                    subjectList.add("Subject Name: " + name);
                                }
                                updateListView(subjectList);
                            });
                })
                .addOnFailureListener(e -> showToast("Error fetching subject details"));
    }

    private void updateListView(List<String> dataList) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.list_item_card,
                R.id.itemText,
                dataList
        );

        instituteListView.setAdapter(adapter);
        instituteListView.setVisibility(View.VISIBLE);
    }

    private void callFragment(androidx.fragment.app.Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}