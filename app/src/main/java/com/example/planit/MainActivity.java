package com.example.planit;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "UserProfilePrefs";
    private static final String KEY_PICTURE_URI = "pictureUri";
    private static final String KEY_FIRST_NAME = "firstName";

    private FirebaseAuth mAuth;
    private DatabaseReference userRef;
    private ImageView ivProfileImage;
    private TextView tvGreeting;

    public static final String DEMO_EVENT_ID = "dana_maor_demo";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // מצמידים את TasksFragment אם טרם נוסף
        if (getSupportFragmentManager().findFragmentById(R.id.tasksFragment) == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.tasksFragment, new com.example.planit.fragment.TasksFragment())
                    .commit();
        }

        // Edge to edge
        View root = findViewById(R.id.main);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
                return insets;
            });
        }

        // Views
        ivProfileImage = findViewById(R.id.profileImage);
        tvGreeting = findViewById(R.id.tvGreeting);

        // כרטיסים לחיצים במסך הראשי
        View llCreateEventCard = findViewById(R.id.llCreateEventCard);
        View llMyEventsCard = findViewById(R.id.llMyEventsCard);

        // התחברות ל Firebase
        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }
        String uid = mAuth.getCurrentUser().getUid();
        userRef = FirebaseDatabase.getInstance().getReference("Users").child(uid);

        // ניווט מהיר לכפתורי כרטיסים
        if (llCreateEventCard != null) {
            llCreateEventCard.setOnClickListener(v ->
                    startActivity(new Intent(MainActivity.this, CreateEvent.class))
            );
        }
        if (llMyEventsCard != null) {
            llMyEventsCard.setOnClickListener(v ->
                    startActivity(new Intent(MainActivity.this, MyEventsActivity.class))
            );
        }

        // טוען נתוני משתמש
        loadUserData();

        // מכין את כרטיס האירוע הקרוב
        EventsRepository.ensureIds(this);
        updateFeaturedCard();

        // ניווט תחתון
        setupBottomNav(R.id.nav_home);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // בכל חזרה ל MainActivity נטען שוב נתונים ונעדכן כרטיס אירוע קרוב
        loadUserData();
        EventsRepository.ensureIds(this);
        updateFeaturedCard();
    }

    // הגדרת ניווט תחתון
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
                if (selectedItemId != R.id.nav_profile) {
                    Intent i = new Intent(this, ProfileActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(i);
                    overridePendingTransition(0, 0);
                }
                return true;
            }
            return false;
        });
    }

    // מציג ומחבר את כרטיס האירוע הקרוב ביותר
    private void updateFeaturedCard() {
        View panelUpcomingEvent = findViewById(R.id.panelUpcomingEvent);
        if (panelUpcomingEvent == null) return;

        // טקסטים אופציונליים אם קיימים בפריסה שלך
        TextView tvTitle = findViewById(R.id.tvUpcomingEventTitle);
        TextView tvDate = findViewById(R.id.tvUpcomingEventDate);
        TextView tvHour = findViewById(R.id.tvUpcomingEventHour);
        TextView tvLocation = findViewById(R.id.tvUpcomingEventLocation);

        Event featured = EventsRepository.getClosestUpcoming(this);
        if (featured == null) {
            if (tvTitle != null) tvTitle.setText("אין אירועים קרובים");
            if (tvDate != null) tvDate.setText("");
            if (tvHour != null) tvHour.setText("");
            if (tvLocation != null) tvLocation.setText("");
            panelUpcomingEvent.setOnClickListener(null);
            return;
        }

        if (tvTitle != null) tvTitle.setText(featured.getName());
        if (tvDate != null) tvDate.setText(featured.getDate());
        if (tvHour != null) tvHour.setText(featured.getHour());
        if (tvLocation != null) tvLocation.setText(featured.getLocation());

        panelUpcomingEvent.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, ViewEventActivity.class);
            i.putExtra("EVENT_ID", featured.getId());
            i.putExtra("TITLE", featured.getName());
            i.putExtra("DATE", featured.getDate());
            i.putExtra("HOUR", featured.getHour());
            i.putExtra("LOCATION", featured.getLocation());
            i.putExtra("DESC", featured.getDescription());
            startActivity(i);
        });
    }

    private void loadUserData() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snap) {
                String firstName = snap.child("firstName").getValue(String.class);
                if (firstName != null && !firstName.isEmpty()) {
                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    prefs.edit().putString(KEY_FIRST_NAME, firstName).apply();
                    tvGreeting.setText("היי " + firstName + ", מוכנ/ה לתכנן משהו גדול? 🎉");
                } else {
                    loadFirstNameFromLocal();
                }

                String pictureUrl = snap.child("picture").getValue(String.class);
                if (pictureUrl != null && !pictureUrl.isEmpty()) {
                    Glide.with(MainActivity.this)
                            .load(pictureUrl)
                            .circleCrop()
                            .error(R.drawable.default_profile)
                            .into(ivProfileImage);
                } else {
                    loadPictureFromLocal();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                loadFirstNameFromLocal();
                loadPictureFromLocal();
            }
        });
    }

    private void loadPictureFromLocal() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedUri = prefs.getString(KEY_PICTURE_URI, null);
        if (savedUri != null) {
            Glide.with(MainActivity.this)
                    .load(Uri.parse(savedUri))
                    .circleCrop()
                    .error(R.drawable.default_profile)
                    .into(ivProfileImage);
        } else {
            ivProfileImage.setImageResource(R.drawable.default_profile);
        }
    }

    private void loadFirstNameFromLocal() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedName = prefs.getString(KEY_FIRST_NAME, null);
        if (savedName != null) {
            tvGreeting.setText("היי " + savedName + ", מוכנ/ה לתכנן משהו גדול? 🎉");
        }
    }
}
