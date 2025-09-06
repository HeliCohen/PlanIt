package com.example.planit;

public class User {
    private String uid;
    private String firstName;
    private String lastName;
    private String email;
    private String dob;
    private String imageUrl;

    // קונסטרקטור ריק - נדרש ע"י Firebase
    public User() {
    }

    // קונסטרקטור ללא UID (לשימוש בהרשמה רגילה)
    public User(String firstName, String lastName, String email, String dob, String imageUrl) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.dob = dob;
        this.imageUrl = imageUrl;
    }

    // קונסטרקטור עם UID (לשימוש עתידי אם צריך)
    public User(String uid, String firstName, String lastName, String email, String dob, String imageUrl) {
        this.uid = uid;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.dob = dob;
        this.imageUrl = imageUrl;
    }

    // Getters
    public String getUid() { return uid; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getDob() { return dob; }
    public String getImageUrl() { return imageUrl; }

    // Setters
    public void setUid(String uid) { this.uid = uid; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public void setEmail(String email) { this.email = email; }
    public void setDob(String dob) { this.dob = dob; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    // לעזר בדיבוג או בעתיד להצגה
    @Override
    public String toString() {
        return firstName + " " + lastName + " (" + email + ")";
    }
}
