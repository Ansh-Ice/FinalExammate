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

public class removeinstituteFragment extends Fragment {

    private Spinner instituteSpinner;
    private Button btnRemoveInstitute;
    private FirebaseFirestore db;
    private ArrayAdapter<String> adapter;
    private List<String> instituteList;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_removeinstitute, container, false);

        db = FirebaseFirestore.getInstance();
        instituteSpinner = view.findViewById(R.id.institute_spinner);
        btnRemoveInstitute = view.findViewById(R.id.btn_remove_institute);
        instituteList = new ArrayList<>();

        loadInstitutes(); // Load institutes into the Spinner

        btnRemoveInstitute.setOnClickListener(v -> {
            String selectedInstitute = instituteSpinner.getSelectedItem().toString();
            if (!selectedInstitute.equals("Select Institute")) {
                checkAndRemoveInstitute(selectedInstitute);
            } else {
                Toast.makeText(requireContext(), "Please select a valid institute", Toast.LENGTH_SHORT).show();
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

    // Load institutes from Firestore into the Spinner
    private void loadInstitutes() {
        db.collection("Institutes").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    instituteList.clear();
                    instituteList.add("Select Institute");  // Default option

                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        String instituteName = document.getString("Institute_Name");
                        if (instituteName != null && !instituteName.isEmpty()) {
                            instituteList.add(instituteName);
                        }
                    }

                    if (instituteList.size() == 1) {
                        Toast.makeText(requireContext(), "No institutes available!", Toast.LENGTH_SHORT).show();
                    }

                    adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, instituteList);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    instituteSpinner.setAdapter(adapter);
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Error fetching institutes", e);
                    Toast.makeText(requireContext(), "Error loading institutes!", Toast.LENGTH_SHORT).show();
                });
    }

    // Modified: Fetch Institute_Id using name, then check if any director exists
    private void checkAndRemoveInstitute(String instituteName) {
        db.collection("Institutes")
                .whereEqualTo("Institute_Name", instituteName)
                .get()
                .addOnSuccessListener(instituteSnapshot -> {
                    if (!instituteSnapshot.isEmpty()) {
                        DocumentSnapshot instituteDoc = instituteSnapshot.getDocuments().get(0);
                        String instituteId = instituteDoc.getId();

                        db.collection("Directors")
                                .whereEqualTo("Institute_Id", instituteId)
                                .get()
                                .addOnSuccessListener(directorSnapshot -> {
                                    if (!directorSnapshot.isEmpty()) {
                                        Toast.makeText(requireContext(), "❌ Cannot delete! Directors are still assigned to this institute.", Toast.LENGTH_LONG).show();
                                    } else {
                                        removeInstitute(instituteName);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e("Firestore", "Error checking directors", e);
                                    Toast.makeText(requireContext(), "Error checking director information!", Toast.LENGTH_SHORT).show();
                                });

                    } else {
                        Toast.makeText(requireContext(), "Institute not found!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Error fetching institute ID", e);
                    Toast.makeText(requireContext(), "Error fetching institute info!", Toast.LENGTH_SHORT).show();
                });
    }

    // Remove the selected institute from Firestore
    private void removeInstitute(String institute) {
        db.collection("Institutes")
                .whereEqualTo("Institute_Name", institute)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        for (QueryDocumentSnapshot doc : querySnapshot) {
                            db.collection("Institutes").document(doc.getId()).delete()
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(requireContext(), "✅ Institute removed successfully!", Toast.LENGTH_SHORT).show();
                                        loadInstitutes(); // Refresh the spinner
                                    })
                                    .addOnSuccessListener(directorRef -> navigateToRegistrarDB())
                                    .addOnFailureListener(e -> Log.e("Firestore", "Error removing institute", e));
                        }
                    } else {
                        Toast.makeText(requireContext(), "Institute not found!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Error removing institute", e));
    }

    private void navigateToRegistrarDB() {
        startActivity(new Intent(getActivity(), RegistrarDashboardActivity.class));
    }
}