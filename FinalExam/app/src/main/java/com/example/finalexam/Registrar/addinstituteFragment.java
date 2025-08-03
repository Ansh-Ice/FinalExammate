package com.example.finalexam.Registrar;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.example.finalexam.RegistrarDashboardActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class addinstituteFragment extends Fragment {

    private static final int PICK_CSV_FILE = 1;

    private EditText iname;
    private Button btnAdd, btnBulkAdd;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_addinstitute, container, false);

        db = FirebaseFirestore.getInstance();
        iname = view.findViewById(R.id.iname);
        btnAdd = view.findViewById(R.id.btn_add);
        btnBulkAdd = view.findViewById(R.id.btn_bulk_add);

        btnAdd.setOnClickListener(v -> addInstitute());
        btnBulkAdd.setOnClickListener(v -> openFilePicker());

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
    private void addInstitute() {
        String name = iname.getText().toString().trim();

        if (name.isEmpty()) {
            iname.setError("Institute name is required");
            return;
        }

        if (!name.matches("^[a-zA-Z ]+$")) {
            iname.setError("Invalid name (only letters & spaces allowed)");
            return;
        }

        Timestamp timestamp = Timestamp.now();
        Map<String, Object> data = new HashMap<>();
        data.put("Institute_Name", name);
        data.put("CreatedAt", timestamp);
        data.put("ModifiedAt", timestamp);

        db.collection("Institutes").add(data)
                .addOnSuccessListener(documentReference -> Toast.makeText(getActivity(), "Institute Added Successfully", Toast.LENGTH_SHORT).show())
                .addOnSuccessListener(directorRef -> navigateToRegistrarDB())
                .addOnFailureListener(e -> Toast.makeText(getActivity(), "Failed to Add Institute: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*"); // Change from "text/csv" to "*/*" to allow all files
        startActivityForResult(intent, PICK_CSV_FILE);
    }


    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_CSV_FILE && resultCode == Activity.RESULT_OK && data != null) {
            Uri fileUri = data.getData();
            if (fileUri != null) {
                processCSVFile(fileUri);
            }
        }
    }

    private void processCSVFile(Uri fileUri) {
        try {
            InputStream inputStream = getActivity().getContentResolver().openInputStream(fileUri);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            List<String> validNames = new ArrayList<>();
            String line;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && line.matches("^[a-zA-Z ]+$")) {
                    validNames.add(line);
                }
            }

            reader.close();

            if (validNames.isEmpty()) {
                Toast.makeText(getActivity(), "No valid institute names found in CSV!", Toast.LENGTH_SHORT).show();
                return;
            }

            bulkInsert(validNames);

        } catch (Exception e) {
            Toast.makeText(getActivity(), "Error reading file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void bulkInsert(List<String> names) {
        WriteBatch batch = db.batch();
        Timestamp timestamp = Timestamp.now();

        for (String name : names) {
            Map<String, Object> data = new HashMap<>();
            data.put("Institute_Name", name);
            data.put("CreatedAt", timestamp);
            data.put("ModifiedAt", timestamp);

            batch.set(db.collection("Institutes").document(), data);
        }

        batch.commit()

                .addOnSuccessListener(aVoid -> Toast.makeText(getActivity(), "Bulk Insertion Successful!", Toast.LENGTH_SHORT).show())
                .addOnSuccessListener(directorRef -> navigateToRegistrarDB())
                .addOnFailureListener(e -> Toast.makeText(getActivity(), "Bulk Insertion Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
    private void navigateToRegistrarDB() {
        startActivity(new Intent(getActivity(), RegistrarDashboardActivity.class));
    }

}
