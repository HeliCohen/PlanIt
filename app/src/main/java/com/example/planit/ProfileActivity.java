package com.example.planit;

import android.app.DatePickerDialog;
import java.util.Calendar;
import java.util.Locale;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "UserProfilePrefs";
    private static final String KEY_PICTURE_URI = "pictureUri";

    private ImageView ivProfileImage;
    private EditText  etFirstName, etLastName, etEmail, etDob, etPhone, etPassword;
    private Button    btnSaveProfile;

    private DatabaseReference userRef;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        // Edge to edge padding
        View root = findViewById(R.id.profileRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
                return insets;
            });
        }

        // Views
        ivProfileImage = findViewById(R.id.profileImage);
        etFirstName    = findViewById(R.id.etFirstName);
        etLastName     = findViewById(R.id.etLastName);
        etEmail        = findViewById(R.id.etEmail);
        etDob          = findViewById(R.id.etDob);
        etPhone        = findViewById(R.id.etPhone);
        etPassword     = findViewById(R.id.etPassword);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);

        // טעינת תמונה ששמרת מקומית
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            String savedUri = prefs.getString(KEY_PICTURE_URI, null);
            if (savedUri != null && ivProfileImage != null) {
                ivProfileImage.setImageURI(Uri.parse(savedUri));
            }
        } catch (Exception ignored) {}

        // Firebase
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        userRef = FirebaseDatabase.getInstance().getReference("Users").child(uid);

        // שדות קריא בלבד כברירת מחדל, נפתחים לעריכה בלחיצה
        makeReadOnly(etFirstName);
        makeReadOnly(etLastName);
        makeReadOnly(etDob);
        makeReadOnly(etPhone);
        // אימייל לא נערך כדי לא לשבור את Auth
        if (etEmail != null) etEmail.setEnabled(false);

        if (etFirstName != null) etFirstName.setOnClickListener(v -> makeEditable(etFirstName));
        if (etLastName  != null) etLastName.setOnClickListener(v  -> makeEditable(etLastName));
        if (etDob != null) etDob.setOnClickListener(v -> openDobPicker());
        if (etPhone     != null) etPhone.setOnClickListener(v     -> makeEditable(etPhone));

        // טעינת נתוני פרופיל מהמסד
        loadProfile();

        // שמירה
        if (btnSaveProfile != null) {
            btnSaveProfile.setOnClickListener(v -> saveProfile());
        }

        // ניווט תחתון
        setupBottomNav(R.id.nav_profile);
    }

    private void loadProfile() {
        if (userRef == null) return;

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                if (etFirstName != null) etFirstName.setText(safe(snap.child("firstName").getValue(String.class)));
                if (etLastName  != null) etLastName.setText(safe(snap.child("lastName").getValue(String.class)));
                if (etEmail     != null) etEmail.setText(safe(snap.child("email").getValue(String.class)));
                if (etDob       != null) etDob.setText(safe(snap.child("dob").getValue(String.class)));
                // phone לא נשמר בהרשמה, נטען אם קיים
                if (etPhone     != null) etPhone.setText(safe(snap.child("phone").getValue(String.class)));
            }
            @Override public void onCancelled(DatabaseError error) {
                Toast.makeText(ProfileActivity.this, "שגיאה בטעינת הפרופיל: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openDobPicker() {
        if (etDob == null) return;

        // אתחול לתאריך קיים אם יש בפורמט YYYY-MM-DD
        Calendar c = Calendar.getInstance();
        String cur = textOf(etDob);
        try {
            if (cur.matches("\\d{4}-\\d{2}-\\d{2}")) {
                String[] p = cur.split("-");
                int yy = Integer.parseInt(p[0]);
                int mm = Integer.parseInt(p[1]) - 1;
                int dd = Integer.parseInt(p[2]);
                c.set(yy, mm, dd);
            }
        } catch (Exception ignored) {}

        int y = c.get(Calendar.YEAR);
        int m = c.get(Calendar.MONTH);
        int d = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dp = new DatePickerDialog(this, (view, yy, mm, dd) -> {
            String dob = String.format(Locale.US, "%04d-%02d-%02d", yy, mm + 1, dd); // YYYY-MM-DD
            etDob.setText(dob);
        }, y, m, d);

        // לא מאפשרים תאריך עתידי
        dp.getDatePicker().setMaxDate(System.currentTimeMillis());
        dp.show();
    }

    private void saveProfile() {
        if (userRef == null || auth.getCurrentUser() == null) return;

        String first = textOf(etFirstName);
        String last  = textOf(etLastName);
        String dob   = textOf(etDob);
        String phone = textOf(etPhone);
        String newPw = textOf(etPassword);

        Map<String, Object> map = new HashMap<>();
        map.put("firstName", first);
        map.put("lastName",  last);
        map.put("dob",       dob);
        // אימייל לא משתנה כאן
        if (!phone.isEmpty()) map.put("phone", phone);

        userRef.updateChildren(map).addOnSuccessListener(aVoid -> {
            // עדכון סיסמה אופציונלי
            if (!newPw.isEmpty()) {
                auth.getCurrentUser().updatePassword(newPw)
                        .addOnSuccessListener(x -> showSavedAndGoHome("הפרופיל נשמר בהצלחה"))
                        .addOnFailureListener(e -> {
                            // לעדכון סיסמה לעיתים צריך התחברות מחדש
                            Toast.makeText(ProfileActivity.this, "שמירת פרופיל הצליחה. עדכון סיסמה נכשל: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            showSavedAndGoHome("הפרופיל נשמר בהצלחה");
                        });
            } else {
                showSavedAndGoHome("הפרופיל נשמר בהצלחה");
            }
        }).addOnFailureListener(e ->
                Toast.makeText(ProfileActivity.this, "שגיאה בשמירת הפרופיל: " + e.getMessage(), Toast.LENGTH_LONG).show()
        );
    }

    private void showSavedAndGoHome(String msg) {
        new AlertDialog.Builder(this)
                .setTitle("שמירה")
                .setMessage(msg)
                .setPositiveButton("אישור", (d, w) -> {
                    Intent i = new Intent(ProfileActivity.this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    finish();
                })
                .show();
    }

    private static void makeReadOnly(EditText e) {
        if (e == null) return;
        e.setFocusable(false);
        e.setFocusableInTouchMode(false);
        e.setClickable(true);
        e.setCursorVisible(false);
    }

    private static void makeEditable(EditText e) {
        if (e == null) return;
        e.setFocusable(true);
        e.setFocusableInTouchMode(true);
        e.setCursorVisible(true);
        e.requestFocus();
        try { e.setSelection(e.getText().length()); } catch (Exception ignored) {}
    }

    private static String textOf(EditText e) {
        return e == null || e.getText() == null ? "" : e.getText().toString().trim();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private void setupBottomNav(int selectedItemId) {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav == null) return;

        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemReselectedListener(item -> {});

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                if (selectedItemId != R.id.nav_home) {
                    Intent i = new Intent(this, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(i);
                    overridePendingTransition(0, 0);
                }
                return true;
            } else if (id == R.id.nav_profile) {
                return true;
            }
            return false;
        });
    }
}
