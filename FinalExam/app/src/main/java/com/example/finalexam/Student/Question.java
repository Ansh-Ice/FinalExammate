package com.example.finalexam.Student;

import java.util.List;

public class Question {
    private String questionId;
    private String text;
    private List<String> options;  // List of options for the question
    private String correctAnswer;


    // Constructors, getters, and setters
    public Question() {}

    public Question(String text, List<String> options) {
        this.text = text;
        this.options = options;
    }








    // Getter and Setter methods
    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }
}
