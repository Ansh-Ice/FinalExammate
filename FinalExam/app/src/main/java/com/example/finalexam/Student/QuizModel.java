package com.example.finalexam.Student;

public class QuizModel {
    private String id;
    private String Title;
    private String Subject_Name;
    private String Scheduled_Date;
    private String status;
    private String userId;
    private int score;

    public QuizModel() {}

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return Title;
    }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public void setTitle(String title) {
        Title = title;
    }
    private String dueDate;
    public String getDueDate() {
        return dueDate;
    }
    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getSubject_Name() {
        return Subject_Name;
    }

    public void setSubject_Name(String subjectName) {
        Subject_Name = subjectName;
    }

    public String getScheduled_Date() {
        return Scheduled_Date;
    }

    public void setScheduled_Date(String scheduledDate) {
        Scheduled_Date = scheduledDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
