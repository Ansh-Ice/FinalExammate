package com.example.finalexam.Student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.R;

import java.util.List;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    private List<Note> notesList;
    private OnNoteSelectedListener onNoteSelectedListener;

    public NotesAdapter(List<Note> notesList, OnNoteSelectedListener listener) {
        this.notesList = notesList;
        this.onNoteSelectedListener = listener;
    }

    @Override
    public NoteViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(NoteViewHolder holder, int position) {
        Note note = notesList.get(position);
        holder.noteText.setText(note.getText());
        holder.checkBox.setChecked(note.isSelected());

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            note.setSelected(isChecked);
            onNoteSelectedListener.onNoteSelected(note, isChecked);
        });
    }

    @Override
    public int getItemCount() {
        return notesList.size();
    }

    public static class NoteViewHolder extends RecyclerView.ViewHolder {
        TextView noteText;
        CheckBox checkBox;

        public NoteViewHolder(View itemView) {
            super(itemView);
            noteText = itemView.findViewById(R.id.note_text);
            checkBox = itemView.findViewById(R.id.note_checkbox);
        }
    }

    public interface OnNoteSelectedListener {
        void onNoteSelected(Note note, boolean isSelected);
    }
}