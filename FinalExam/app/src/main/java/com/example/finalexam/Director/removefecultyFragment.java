package com.example.finalexam.Director;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.DirectorDashboardActivity;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class removefecultyFragment extends Fragment {

    FirebaseFirestore db;
    Spinner facultySpinner;
    Button btnRemoveFaculty;
    List<String> facultyList;
    List<String> facultyUserIds;
    List<String> facultyDocIds;
    String directorInstituteId;

    public removefecultyFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_removefeculty, container, false);

        // Initialize Firestore and views
        db = FirebaseFirestore.getInstance();
        facultySpinner = view.findViewById(R.id.faculty_spinner);
        btnRemoveFaculty = view.findViewById(R.id.btn_remove_faculty);
        facultyList = new ArrayList<>();
        facultyUserIds = new ArrayList<>();
        facultyDocIds = new ArrayList<>();

        // Get the logged-in user's institute ID from SharedPreferences
        directorInstituteId = requireActivity()
                .getSharedPreferences("UserPrefs", requireContext().MODE_PRIVATE)
                .getString("instituteId", null);

        // Load faculty data into Spinner
        loadFaculties();

        // Set up button click listener
        btnRemoveFaculty.setOnClickListener(v -> {
            int selectedPosition = facultySpinner.getSelectedItemPosition();
            if (selectedPosition != 0) { // Don't process if "Select Faculty" is selected
                String selectedFacultyId = facultyDocIds.get(selectedPosition - 1);
                String userId = facultyUserIds.get(selectedPosition - 1);
                removeFaculty(selectedFacultyId, userId);
            } else {
                Toast.makeText(requireContext(), "Please select a faculty to remove", Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }

    // Load faculties into Spinner from Firestore based on the institute ID
    private void loadFaculties() {
        db.collection("Faculties")
                .whereEqualTo("InstituteId", directorInstituteId) // Filter by institute ID
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    facultyList.clear();
                    facultyUserIds.clear();
                    facultyDocIds.clear();
                    facultyList.add("Select Faculty"); // Default prompt

                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        String facultyName = document.getString("Faculty_Name");
                        String userId = document.getString("User_Id");
                        String docId = document.getId();

                        if (facultyName != null && userId != null && docId != null) {
                            facultyList.add(facultyName);
                            facultyUserIds.add(userId);
                            facultyDocIds.add(docId);
                        }
                    }

                    // Set adapter for the Spinner
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, facultyList);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    facultySpinner.setAdapter(adapter);
                })
                .addOnFailureListener(e -> Toast.makeText(requireContext(), "Failed to load faculties", Toast.LENGTH_SHORT).show());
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

    // Remove the selected faculty from Firestore
    private void removeFaculty(String facultyDocId, String userId) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Remove Faculty")
                .setMessage("Are you sure you want to remove this faculty?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    // Remove faculty from "Faculties" collection
                    db.collection("Faculties").document(facultyDocId).delete()
                            .addOnSuccessListener(aVoid -> {
                                // Remove the associated user from "Users" collection
                                db.collection("Users").document(userId).delete()
                                        .addOnSuccessListener(aVoid1 -> {
                                            Toast.makeText(requireContext(), "Faculty removed successfully", Toast.LENGTH_SHORT).show();
                                            loadFaculties(); // Refresh the spinner list
                                            Intent intent = new Intent(requireContext(), DirectorDashboardActivity.class);
                                            startActivity(intent);
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(requireContext(), "Error removing faculty from Users", Toast.LENGTH_SHORT).show());
                            })
                            .addOnFailureListener(e -> Toast.makeText(requireContext(), "Error removing faculty", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}