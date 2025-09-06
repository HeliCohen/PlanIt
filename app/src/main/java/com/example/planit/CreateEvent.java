package com.example.planit;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.storage.FirebaseStorage;

import java.util.Calendar;
import java.util.Locale;

public class CreateEvent extends AppCompatActivity {

    private EditText etEventTitle;
    private EditText etEventDate;
    private EditText etEventLocation;
    private EditText etEventDescription;
    private EditText etGuestNumber;

    private Button btnUploadGuestFile;
    private Button btnFinish;

    private String pickedDateIso = "";
    private String pickedHour    = "";

    // Excel
    private static final int PICK_EXCEL_REQUEST = 101;
    private Uri selectedExcelUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_event);

        // בלי מאזין Insets לטולבר - כמו במסך פרופיל

        etEventTitle       = findViewById(R.id.etEventTitle);
        etEventDate        = findViewById(R.id.etEventDate);
        etEventLocation    = findViewById(R.id.etEventLocation);
        etEventDescription = findViewById(R.id.etEventDescription);
        etGuestNumber      = findViewById(R.id.etGuestNumber);
        btnUploadGuestFile = findViewById(R.id.btnUploadGuestFile);
        btnFinish          = findViewById(R.id.btnFinish);

        etEventDate.setFocusable(false);
        etEventDate.setOnClickListener(v -> openDateThenTimePickers());

        btnUploadGuestFile.setOnClickListener(v -> openFileChooser());

        btnFinish.setOnClickListener(v -> {
            String title = getTextOf(etEventTitle);
            String date  = pickedDateIso;
            String hour  = pickedHour;
            String loc   = getTextOf(etEventLocation);
            String desc  = getTextOf(etEventDescription);
            int guestCount = parseIntSafe(getTextOf(etGuestNumber), 0);

            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(date) || TextUtils.isEmpty(hour)) {
                Toast.makeText(this, "שם, תאריך ושעה הם שדות חובה", Toast.LENGTH_SHORT).show();
                return;
            }

            Event ev = Event.create(title, date, hour, loc, desc);
            EventsRepository.upsert(this, ev);

            if (selectedExcelUri != null) {
                uploadExcelToFirebase(ev.getId());
            }

            Toast.makeText(this, "האירוע נוצר", Toast.LENGTH_SHORT).show();

            Intent back = new Intent(CreateEvent.this, MyEventsActivity.class);
            back.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(back);
            finish();
        });

        // ניווט תחתון - ids קיימים: nav_home, nav_profile
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                startActivity(new Intent(CreateEvent.this, MainActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(CreateEvent.this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });

        // קליק על תמונת הפרופיל בטולבר
        ImageView toolbarProfile = findViewById(R.id.profileImage);
        if (toolbarProfile != null) {
            toolbarProfile.setOnClickListener(v ->
                    startActivity(new Intent(CreateEvent.this, ProfileActivity.class))
            );
        }
    }

    private void openDateThenTimePickers() {
        final Calendar c = Calendar.getInstance();
        int y = c.get(Calendar.YEAR);
        int m = c.get(Calendar.MONTH);
        int d = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dp = new DatePickerDialog(this, (view, yy, mm, dd) -> {
            pickedDateIso = String.format(Locale.US, "%04d-%02d-%02d", yy, mm + 1, dd);
            int h = c.get(Calendar.HOUR_OF_DAY);
            int min = c.get(Calendar.MINUTE);
            TimePickerDialog tp = new TimePickerDialog(this, (vw, hourOfDay, minute) -> {
                pickedHour = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                etEventDate.setText(pickedDateIso + " " + pickedHour);
            }, h, min, true);
            tp.show();
        }, y, m, d);
        dp.show();
    }

    private void openFileChooser() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "בחר קובץ Excel"), PICK_EXCEL_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_EXCEL_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            selectedExcelUri = data.getData();
            Toast.makeText(this, "נבחר קובץ: " + selectedExcelUri.getLastPathSegment(), Toast.LENGTH_SHORT).show();
        }
    }

    private void uploadExcelToFirebase(String eventId) {
        if (selectedExcelUri != null) {
            FirebaseStorage.getInstance().getReference("EventExcels")
                    .child(eventId + ".xlsx")
                    .putFile(selectedExcelUri)
                    .addOnSuccessListener(taskSnapshot ->
                            Toast.makeText(this, "קובץ הועלה בהצלחה!", Toast.LENGTH_LONG).show()
                    )
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "שגיאה בהעלאת הקובץ: " + e.getMessage(), Toast.LENGTH_LONG).show()
                    );
        }
    }

    private static String getTextOf(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }
}
