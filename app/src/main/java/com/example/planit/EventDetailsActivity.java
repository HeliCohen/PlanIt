package com.example.planit;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class EventDetailsActivity extends AppCompatActivity {

    private EditText etEventName, etEventDate, etEventHour, etEventLocation, etEventDesc;
    private Button btnUpdateEvent;

    private String eventId; // מזהה האירוע לעריכה

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        // Views
        etEventName     = findViewById(R.id.etEventName);
        etEventDate     = findViewById(R.id.etEventDate);
        etEventHour     = findViewById(R.id.etEventHour);
        etEventLocation = findViewById(R.id.etEventLocation);
        etEventDesc     = findViewById(R.id.etEventDesc);
        btnUpdateEvent  = findViewById(R.id.btnUpdateEvent);

        // קבלת נתונים מה־Intent
        Intent in = getIntent();
        eventId = in.getStringExtra("EVENT_ID");

        // מילוי השדות עם הנתונים הקיימים (אם הגיעו)
        setIfNotEmpty(etEventName,     first(in.getStringExtra("event_name"),     in.getStringExtra("TITLE")));
        setIfNotEmpty(etEventDate,     first(in.getStringExtra("event_date"),     in.getStringExtra("DATE")));
        setIfNotEmpty(etEventHour,     first(in.getStringExtra("event_hour"),     in.getStringExtra("HOUR")));
        setIfNotEmpty(etEventLocation, first(in.getStringExtra("event_location"), in.getStringExtra("LOCATION")));
        setIfNotEmpty(etEventDesc,     in.getStringExtra("DESC"));

        // כפתור שמירה / עדכון
        btnUpdateEvent.setOnClickListener(v -> {
            String name = txt(etEventName);
            String date = txt(etEventDate);
            String hour = txt(etEventHour);
            String loc  = txt(etEventLocation);
            String desc = txt(etEventDesc);

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(date) || TextUtils.isEmpty(hour)) {
                Toast.makeText(this, "שם, תאריך ושעה הם שדות חובה", Toast.LENGTH_SHORT).show();
                return;
            }

            Event ev;
            if (!TextUtils.isEmpty(eventId)) {
                ev = new Event(eventId, name, date, hour, loc, desc);
            } else {
                ev = Event.create(name, date, hour, loc, desc);
            }

            EventsRepository.upsert(this, ev);

            String toastMsg = (!TextUtils.isEmpty(eventId)) ? "האירוע עודכן" : "אירוע חדש נוסף";
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();

            Intent back = new Intent(this, MyEventsActivity.class);
            back.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(back);
            finish();
        });
    }

    private static void setIfNotEmpty(EditText et, String v) {
        if (et != null && v != null && !v.isEmpty()) et.setText(v);
    }

    private static String first(String a, String b) {
        return (a != null && !a.isEmpty()) ? a : b;
    }

    private static String txt(EditText e) {
        return e.getText() != null ? e.getText().toString().trim() : "";
    }
}
