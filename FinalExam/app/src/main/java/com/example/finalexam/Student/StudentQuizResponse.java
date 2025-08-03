package com.example.finalexam.Student;

import java.util.List;

public class StudentQuizResponse {
    private String userId;
    private String quizId;
    private List<String> questionIds; // List of question IDs
    private List<String> answers; // List of answers

    // Default constructor required for Firestore
    public StudentQuizResponse() {
    }

    // Constructor to initialize the response
    public StudentQuizResponse(String userId, String quizId, List<String> questionIds, List<String> answers) {
        this.userId = userId;
        this.quizId = quizId;
        this.questionIds = questionIds;
        this.answers = answers;
    }

    // Getter and Setter methods for each field
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getQuizId() {
        return quizId;
    }

    public void setQuizId(String quizId) {
        this.quizId = quizId;
    }

    public List<String> getQuestionIds() {
        return questionIds;
    }

    public void setQuestionIds(List<String> questionIds) {
        this.questionIds = questionIds;
    }

    public List<String> getAnswers() {
        return answers;
    }

    public void setAnswers(List<String> answers) {
        this.answers = answers;
    }
}
