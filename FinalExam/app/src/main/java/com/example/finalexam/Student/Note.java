package com.example.finalexam.Student;

public class Note {
    private String noteId;
    private String userId;
    private String text;
    private boolean selected;

    public Note() {}

    public Note(String noteId, String userId, String text, boolean selected) {
        this.noteId = noteId;
        this.userId = userId;
        this.text = text;
        this.selected = selected;
    }

    public String getNoteId() {
        return noteId;
    }

    public void setNoteId(String noteId) {
        this.noteId = noteId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}