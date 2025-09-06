package com.example.planit;

import java.util.UUID;

/** מודל אירוע לדמו – מזהה, שם, תאריך, שעה, מיקום, תיאור. */
public class Event {

    private String id;
    private String name;
    private String date;        // YYYY-MM-DD
    private String hour;        // HH:mm
    private String location;
    private String description;

    // בנאי ריק – נחוץ ל-Gson
    public Event() { }

    public Event(String id, String name, String date, String hour, String location, String description) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.hour = hour;
        this.location = location;
        this.description = description;
    }

    /** מפעל נוח ליצירת אירוע חדש עם מזהה אוטומטי (בלי guestCount). */
    public static Event create(String name, String date, String hour, String location, String description) {
        return new Event(UUID.randomUUID().toString(), name, date, hour, location, description);
    }

    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public String getDate() { return date; }
    public String getHour() { return hour; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }

    // Setters
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDate(String date) { this.date = date; }
    public void setHour(String hour) { this.hour = hour; }
    public void setLocation(String location) { this.location = location; }
    public void setDescription(String description) { this.description = description; }
}
