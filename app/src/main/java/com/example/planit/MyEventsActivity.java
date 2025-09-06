package com.example.planit;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;


import java.util.List;

public class MyEventsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EventsAdapter adapter;
    private List<Event> events;

    private FloatingActionButton btnAddEvent;


    private TextView tvEmpty; // אם אין ב-XML אפשר להשאיר null

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_events);

        // טולבר: קליק על תמונת הפרופיל
        ImageView toolbarProfile = findViewById(R.id.profileImage);
        if (toolbarProfile != null) {
            toolbarProfile.setOnClickListener(v ->
                    startActivity(new Intent(MyEventsActivity.this, ProfileActivity.class))
            );
        }

        recyclerView = findViewById(R.id.recyclerViewEvents);
        btnAddEvent  = findViewById(R.id.btnAddEvent);
        tvEmpty      = findViewById(R.id.tvEmpty); // קיים ב-XML שהצעתי. אם אין - זה פשוט יישאר null

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        loadEvents(this);

        btnAddEvent.setOnClickListener(v -> {
            Intent i = new Intent(MyEventsActivity.this, CreateEvent.class);
            startActivity(i);
        });

        // ניווט תחתון - ids לפי bottom_nav_menu.xml שלך
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        if (bottomNav != null) {
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_home) {
                    startActivity(new Intent(MyEventsActivity.this, MainActivity.class));
                    overridePendingTransition(0, 0);
                    return true;
                } else if (id == R.id.nav_profile) {
                    startActivity(new Intent(MyEventsActivity.this, ProfileActivity.class));
                    overridePendingTransition(0, 0);
                    return true;
                }
                return false;
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEvents(this);
    }

    private void loadEvents(Context ctx) {
        events = EventsRepository.getAll(ctx);
        if (adapter == null) {
            adapter = new EventsAdapter(events, this::onDeleteEventClicked);
            recyclerView.setAdapter(adapter);
        } else {
            // ודאי של-EventsAdapter יש updateList שעושה clear+addAll+notifyDataSetChanged
            adapter.updateList(events);
        }
        toggleEmpty();
    }

    private void toggleEmpty() {
        if (tvEmpty == null) return;
        boolean empty = events == null || events.isEmpty();
        tvEmpty.setVisibility(empty ? android.view.View.VISIBLE : android.view.View.GONE);
        recyclerView.setVisibility(empty ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    private void onDeleteEventClicked(Event ev, int position) {
        new AlertDialog.Builder(this)
                .setTitle("מחיקת אירוע")
                .setMessage("האם למחוק את האירוע \"" + ev.getName() + "\"?")
                .setPositiveButton("מחק", (dialog, which) -> {
                    // מוחקים מהדאטה
                    EventsRepository.deleteById(this, ev.getId());

                    // מעדכנים UI מייד
                    if (position >= 0 && position < events.size()) {
                        events.remove(position);
                        adapter.notifyItemRemoved(position);
                        adapter.notifyItemRangeChanged(position, adapter.getItemCount() - position);
                    } else {
                        // גיבוי אם המיקום לא תקין
                        loadEvents(this);
                    }
                    toggleEmpty();

                    Toast.makeText(this, "האירוע נמחק", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("ביטול", null)
                .show();
    }
}
