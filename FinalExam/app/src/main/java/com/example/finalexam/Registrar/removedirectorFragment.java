package com.example.finalexam.Registrar;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.example.finalexam.RegistrarDashboardActivity;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class removedirectorFragment extends Fragment {

    private Spinner director_spinner;
    private Button btn_remove_director;
    private FirebaseFirestore db;
    private ArrayAdapter<String> adapter;
    private List<String> directorList;
    private List<String> instituteIds;  // Store corresponding Institute IDs

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_removedirector, container, false);

        db = FirebaseFirestore.getInstance();
        director_spinner = view.findViewById(R.id.director_spinner);
        btn_remove_director = view.findViewById(R.id.btn_remove_director);
        directorList = new ArrayList<>();
        instituteIds = new ArrayList<>();

        loadDirectors(); // Load directors into the Spinner

        btn_remove_director.setOnClickListener(v -> {
            int selectedPosition = director_spinner.getSelectedItemPosition();
            if (selectedPosition > 0) { // Ignore the first "Select Director" option
                String selectedDirector = director_spinner.getSelectedItem().toString();
                String instituteId = instituteIds.get(selectedPosition - 1); // Get corresponding Institute_Id
                removeDirector(selectedDirector, instituteId);
            } else {
                Toast.makeText(requireContext(), "Please select a valid director", Toast.LENGTH_SHORT).show();
            }
        });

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

    // Load directors from Firestore into the Spinner
    private void loadDirectors() {
        db.collection("Directors").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    directorList.clear();
                    instituteIds.clear();
                    directorList.add("Select Director");  // Default option

                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        String directorName = document.getString("Director_Name");
                        String instituteId = document.getString("Institute_Id");
                        if (directorName != null && !directorName.isEmpty() && instituteId != null) {
                            directorList.add(directorName);
                            instituteIds.add(instituteId);
                        }
                    }

                    if (directorList.size() == 1) {
                        Toast.makeText(requireContext(), "No directors available!", Toast.LENGTH_SHORT).show();
                    }

                    adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, directorList);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    director_spinner.setAdapter(adapter);
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Error fetching directors", e);
                    Toast.makeText(requireContext(), "Error loading directors!", Toast.LENGTH_SHORT).show();
                });
    }

    // Remove the selected director and its associated Users collection document
    private void removeDirector(String directorName, String instituteId) {
        db.collection("Directors")
                .whereEqualTo("Director_Name", directorName)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        for (QueryDocumentSnapshot doc : querySnapshot) {
                            String userId = doc.getString("User_Id"); // Get userId here itself
                            db.collection("Directors").document(doc.getId()).delete()
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(requireContext(), "Director removed from Directors!", Toast.LENGTH_SHORT).show();
                                        removeFromUsers(userId);  // Pass userId directly
                                    })
                                    .addOnFailureListener(e -> Log.e("Firestore", "Error removing director", e));
                        }
                    }
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Error finding director", e));
    }

    private void removeFromUsers(String userId) {
        db.collection("Users").document(userId).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(requireContext(), "Director removed from Users!", Toast.LENGTH_SHORT).show();
                    navigateToRegistrarDB();
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Error removing director from Users", e));
    }



    private void navigateToRegistrarDB() {
        startActivity(new Intent(getActivity(), RegistrarDashboardActivity.class));
    }
}