package com.example.finalexam;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatwActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.example.finalexam.Student.AvailableQuizzesFragment;
import com.example.finalexam.Student.PreviousQuizResultsFragment;
import com.example.finalexam.Student.StudentProfileFragment;

import com.example.finalexam.Student.NotesFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;

public class Student_DashboardActivity extends AppCompatActivity {
    private NetworkChangeReceiver networkChangeReceiver = new NetworkChangeReceiver();
    DrawerLayout drawerLayout;
    NavigationView navigationView;
    ActionBarDrawerToggle toggle;
    BottomNavigationView bottomNavigationView;

    private String Name;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (!ConnectivityUtils.isConnected(this)) {
            startActivity(new Intent(this, NoInternetActivity.class));
            finish();
            return;
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        Toolbar toolbar = findViewById(R.id.student_toolbar);
        setSupportActionBar(toolbar);

        toggle = new ActionBarDrawerToggle(
                Student_DashboardActivity.this, drawerLayout, toolbar, R.string.open, R.string.close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        Name = getSharedPreferences("UserPrefs", MODE_PRIVATE).getString("Name", "");

        toggle.setHomeAsUpIndicator(R.drawable.ic_menu_custom);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Student Dashboard");

        // 🧭 Drawer menu
        navigationView.setNavigationItemSelectedListener(item -> {
            Fragment fragment = null;

            int itemId = item.getItemId();
            if (itemId == R.id.nav_profile) {
                fragment = new StudentProfileFragment();
            } else if (itemId == R.id.nav_quiz) {
                fragment = new AvailableQuizzesFragment();
            } else if (itemId == R.id.nav_results) {
                fragment = new PreviousQuizResultsFragment();
            } else if (itemId == R.id.nav_logout) {
                SharedPreferences.Editor editor = getSharedPreferences("UserPrefs", MODE_PRIVATE).edit();
                editor.clear();
                editor.apply();
                startActivity(new Intent(getApplicationContext(), Login.class));

                return true;
            }

            if (fragment != null) {
                loadFragment(fragment);
            }

            drawerLayout.closeDrawers();
            return true;
        });

        // 🔽 Bottom navigation menu
        bottomNavigationView = findViewById(R.id.student_bottom_nav);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment fragment = null;

            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                fragment = new AvailableQuizzesFragment();
            } else if (itemId == R.id.nav_notes) {
                fragment = new NotesFragment();
            } else if (itemId == R.id.nav_results) {
                fragment = new PreviousQuizResultsFragment();
            } else if (itemId == R.id.nav_profile) {
                fragment = new StudentProfileFragment();
            }

            if (fragment != null) {
                loadFragment(fragment);
            }

            return true;
        });

        // Default screen
        if (savedInstanceState == null) {
            loadFragment(new AvailableQuizzesFragment()); // Directly load AvailableQuizzesFragment
            bottomNavigationView.setSelectedItemId(R.id.nav_home); // Ensure the bottom navigation matches
        }
    }
    //    Network code
    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(networkChangeReceiver); // ✅ correct one
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.student_fragment_container, fragment)
                .commit();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (toggle.onOptionsItemSelected(item))
            return true;
        return super.onOptionsItemSelected(item);
    }
}