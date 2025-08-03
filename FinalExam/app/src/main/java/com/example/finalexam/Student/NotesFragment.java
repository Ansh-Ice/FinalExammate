package com.example.finalexam.Student;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.ConnectivityUtils;
import com.example.finalexam.NetworkChangeReceiver;
import com.example.finalexam.NoInternetActivity;
import com.example.finalexam.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class NotesFragment extends Fragment {

    private RecyclerView notesRecyclerView;
    private NotesAdapter notesAdapter;
    private List<Note> notesList;
    private FirebaseFirestore db;
    private String userId;
    private EditText noteInput;
    private ImageButton addNoteButton, deleteNotesButton;
    private boolean isAddingNote = false;

    public NotesFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_notes, container, false);

        // Initialize Firestore and Firebase Authentication
        db = FirebaseFirestore.getInstance();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        userId = getActivity().getSharedPreferences("UserPrefs", getContext().MODE_PRIVATE).getString("userId", null);

        // If user is not logged in, show a toast and exit the method
        if (userId == null) {
            Toast.makeText(getContext(), "User is not logged in", Toast.LENGTH_SHORT).show();
            return view;
        }

        // RecyclerView setup
        notesRecyclerView = view.findViewById(R.id.notes_recycler_view);
        notesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        notesList = new ArrayList<>();
        notesAdapter = new NotesAdapter(notesList, this::onNoteSelected);
        notesRecyclerView.setAdapter(notesAdapter);

        // EditText for entering a new note
        noteInput = view.findViewById(R.id.note_input);
        noteInput.setVisibility(View.GONE); // Initially hide the input field

        // Button to add a new note
        addNoteButton = view.findViewById(R.id.fab_add_note);
        addNoteButton.setOnClickListener(v -> {
            if (isAddingNote) {
                String noteText = noteInput.getText().toString().trim();
                if (!TextUtils.isEmpty(noteText)) {
                    addNoteToFirestore(noteText);
                } else {
                    Toast.makeText(getContext(), "Note cannot be empty", Toast.LENGTH_SHORT).show();
                }
            } else {
                // Show the input field to add a note
                noteInput.setVisibility(View.VISIBLE);
                addNoteButton.setImageResource(android.R.drawable.ic_menu_save); // Change icon to save
                isAddingNote = true;
            }
        });

        // Button to delete selected notes
        deleteNotesButton = view.findViewById(R.id.delete_notes_button);
        deleteNotesButton.setOnClickListener(v -> deleteSelectedNotes());

        // Load the user's notes from Firestore
        loadNotes();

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
    private void loadNotes() {
        db.collection("Notes")
                .whereEqualTo("userId", userId)  // Use dynamic userId
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        List<Note> notes = queryDocumentSnapshots.toObjects(Note.class);
                        notesList.clear();
                        notesList.addAll(notes);
                        notesAdapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(getContext(), "No notes found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Failed to load notes", Toast.LENGTH_SHORT).show();
                });
    }

    private void addNoteToFirestore(String noteText) {
        String noteId = db.collection("Notes").document().getId();
        Note note = new Note(noteId, userId, noteText, false); // Use dynamic userId

        // Add note to Firestore
        db.collection("Notes")
                .document(noteId)
                .set(note)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Note added successfully", Toast.LENGTH_SHORT).show();
                    noteInput.setText("");
                    loadNotes(); // Reload the notes list
                    noteInput.setVisibility(View.GONE); // Hide the input field
                    addNoteButton.setImageResource(android.R.drawable.ic_input_add); // Reset icon
                    isAddingNote = false;
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Failed to add note", Toast.LENGTH_SHORT).show();
                });
    }

    private void onNoteSelected(Note note, boolean isSelected) {
        note.setSelected(isSelected);

        // Update the selected status in Firestore
        db.collection("Notes")
                .document(note.getNoteId())
                .update("selected", isSelected)  // Update the selected field in Firestore
                .addOnSuccessListener(aVoid -> {
                    // Optionally show a Toast to confirm the update
                    Toast.makeText(getContext(), "Note selection status updated", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Failed to update note selection", Toast.LENGTH_SHORT).show();
                });
    }

    private void deleteSelectedNotes() {
        List<Note> selectedNotes = new ArrayList<>();
        for (Note note : notesList) {
            if (note.isSelected()) {
                selectedNotes.add(note);
            }
        }

        if (selectedNotes.isEmpty()) {
            Toast.makeText(getContext(), "No notes selected", Toast.LENGTH_SHORT).show();
            return;
        }

        // Delete selected notes
        for (Note note : selectedNotes) {
            db.collection("Notes")
                    .document(note.getNoteId())
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(getContext(), "Selected notes deleted", Toast.LENGTH_SHORT).show();
                        loadNotes(); // Reload the notes list after deletion
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(getContext(), "Failed to delete notes", Toast.LENGTH_SHORT).show();
                    });
        }
    }
}