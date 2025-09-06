package com.example.planit.models;

public class Task {
    public String id;
    public String text;
    public boolean completed;

    public Task() {}                 // נדרש ל-Firebase

    public Task(String id, String text, boolean completed) {
        this.id = id;
        this.text = text;
        this.completed = completed;
    }
}
