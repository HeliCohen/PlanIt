package com.example.planit;

public class Task {
    public String id;
    public String eventId;
    public String title;
    public long deadlineUtcMillis;
    public boolean done;

    // אחריות - אופציונלי
    public String assignee;       // למשל: "חלי"
    public String assigneePhone;  // למשל: "0501234567"

    public Task() {}

    public Task(String id, String eventId, String title, long deadlineUtcMillis, boolean done) {
        this.id = id;
        this.eventId = eventId;
        this.title = title;
        this.deadlineUtcMillis = deadlineUtcMillis;
        this.done = done;
    }

    public Task(String id, String eventId, String title, long deadlineUtcMillis, boolean done,
                String assignee, String assigneePhone) {
        this(id, eventId, title, deadlineUtcMillis, done);
        this.assignee = assignee;
        this.assigneePhone = assigneePhone;
    }
}
