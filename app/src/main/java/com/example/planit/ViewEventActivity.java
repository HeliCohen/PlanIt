package com.example.planit;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ViewEventActivity extends AppCompatActivity {

    private static final int EDIT_EVENT_REQUEST = 123;

    private TextView tvEventTitle, tvEventDate, tvEventHour, tvEventLocation, tvEventDesc, tvGuestsCount, tvRsvpCount;
    private Button btnViewGuestsExcel, btnSendInvitation, btnAddTask, btnEditEvent;
    private RecyclerView rvTasks;

    private String eventId;
    private Event event; // האובייקט הנטען מהריפו

    private TasksAdapterForEvent tasksAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_event);

        // views
        tvEventTitle       = findViewById(R.id.tvEventTitle);
        tvEventDate        = findViewById(R.id.tvEventDate);
        tvEventHour        = findViewById(R.id.tvEventHour);
        tvEventLocation    = findViewById(R.id.tvEventLocation);
        tvEventDesc        = findViewById(R.id.tvEventDesc);
        tvGuestsCount      = findViewById(R.id.tvGuestsCount);
        tvRsvpCount        = findViewById(R.id.tvRsvpCount);
        btnViewGuestsExcel = findViewById(R.id.btnViewGuestsExcel);
        btnSendInvitation  = findViewById(R.id.btnSendInvitation);
        btnAddTask         = findViewById(R.id.btnAddTask);
        btnEditEvent       = findViewById(R.id.btnEditEvent);
        rvTasks            = findViewById(R.id.rvTasks);

        // טוענים לפי EVENT_ID קודם - זה הכי יציב
        Intent i = getIntent();
        eventId = i.getStringExtra("EVENT_ID");
        if (!TextUtils.isEmpty(eventId)) {
            event = EventsRepository.getById(this, eventId);
        }

        // אם לא נמצא בריפו - ננסה למלא מאקסטרות
        if (event == null) {
            String title = i.getStringExtra("TITLE");
            String date  = i.getStringExtra("DATE");
            String hour  = i.getStringExtra("HOUR");
            String loc   = i.getStringExtra("LOCATION");
            String desc  = i.getStringExtra("DESC");
            // נבנה אובייקט זמני כדי שלא יהיה null
            event = new Event(
                    eventId != null ? eventId : java.util.UUID.randomUUID().toString(),
                    safe(title, "אירוע"),
                    safe(date, ""),
                    safe(hour, ""),
                    safe(loc, ""),
                    safe(desc, "")
            );
        }

        // ממלאים UI
        put(tvEventTitle,    event.getName());
        put(tvEventDate,     event.getDate());
        put(tvEventHour,     event.getHour());
        put(tvEventLocation, event.getLocation());
        put(tvEventDesc,     event.getDescription());

        if (tvGuestsCount != null) tvGuestsCount.setText("מספר מוזמנים: 0");
        if (tvRsvpCount   != null) tvRsvpCount.setText("מספר אנשים שאישרו הגעה: 0 מתוך 0");

        // משימות של האירוע - תצוגה מלאה
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        tasksAdapter = new TasksAdapterForEvent(event.getId());
        rvTasks.setAdapter(tasksAdapter);
        refreshTasks();

        // צפייה ב"מוזמנים" - דמו
        btnViewGuestsExcel.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("רשימת מוזמנים")
                        .setMessage("דמו - אין קובץ מוזמנים משויך")
                        .setPositiveButton("סגור", null)
                        .show()
        );

        // שליחת הזמנה - דמו
        btnSendInvitation.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("שליחת הזמנה")
                        .setMessage("האם לשלוח את ההזמנה לכלל המוזמנים")
                        .setPositiveButton("כן", (d, w) ->
                                new MaterialAlertDialogBuilder(this)
                                        .setTitle("ההזמנה נשלחה")
                                        .setMessage("נשלחו הזמנות ל-0 מוזמנים")
                                        .setPositiveButton("סגור", null)
                                        .show()
                        )
                        .setNegativeButton("ביטול", null)
                        .show()
        );

        // הוספת משימה לאירוע הזה
        btnAddTask.setOnClickListener(v -> {
            final android.widget.EditText input = new android.widget.EditText(this);
            input.setHint("שם משימה");

            final Calendar cal = Calendar.getInstance();
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("הוספת משימה")
                    .setView(input)
                    .setPositiveButton("בחר דד ליין", (d, w) -> {
                        String t = input.getText().toString().trim();
                        if (TextUtils.isEmpty(t)) {
                            Toast.makeText(this, "שם המשימה ריק", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        new android.app.DatePickerDialog(
                                this,
                                (view, yy, mm, dd) -> {
                                    cal.set(yy, mm, dd, 9, 0, 0);
                                    TasksRepository.add(this, event.getId(), t, cal.getTimeInMillis());
                                    refreshTasks();
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                        ).show();
                    })
                    .setNegativeButton("ביטול", null)
                    .show();
        });

        // עריכת אירוע - שולח את ה-ID כדי שהמסך הבא יוכל לעדכן בריפו
        btnEditEvent.setOnClickListener(v -> {
            Intent edit = new Intent(ViewEventActivity.this, EventDetailsActivity.class);
            edit.putExtra("EVENT_ID", event.getId());
            edit.putExtra("TITLE", event.getName());
            edit.putExtra("DATE", event.getDate());
            edit.putExtra("HOUR", event.getHour());
            edit.putExtra("LOCATION", event.getLocation());
            edit.putExtra("DESC", event.getDescription());
            edit.putExtra("EDIT_MODE", true);
            startActivityForResult(edit, EDIT_EVENT_REQUEST);
        });
    }

    private void refreshTasks() {
        List<Task> list = TasksRepository.forEvent(this, event.getId());
        tasksAdapter.submit(list);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == EDIT_EVENT_REQUEST && resultCode == RESULT_OK && data != null) {
            // רפרוש מהמאגר לפי ID
            Event fresh = EventsRepository.getById(this, event.getId());
            if (fresh != null) event = fresh;

            put(tvEventTitle,    event.getName());
            put(tvEventDate,     event.getDate());
            put(tvEventHour,     event.getHour());
            put(tvEventLocation, event.getLocation());
            put(tvEventDesc,     event.getDescription());

            // חוזרים אוטומטית אם זה מה שרצית - כאן נשארים ומרעננים
        }
    }

    private static void put(TextView tv, String v) {
        if (tv != null) tv.setText(v != null ? v : "");
    }
    private static String safe(String v, String def) { return v == null ? def : v; }

    // אדפטר קטן שמציג את משימות האירוע הזה
    private static class TasksAdapterForEvent extends RecyclerView.Adapter<TasksAdapterForEvent.VH> {
        private final String eventId;
        private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        private java.util.List<Task> data = new java.util.ArrayList<>();

        TasksAdapterForEvent(String eventId) { this.eventId = eventId; }
        void submit(java.util.List<Task> d) { data = d == null ? new java.util.ArrayList<>() : d; notifyDataSetChanged(); }

        static class VH extends RecyclerView.ViewHolder {
            android.widget.CheckBox cb;
            android.widget.TextView tvTitle, tvDeadline;
            VH(android.view.View v) {
                super(v);
                cb = v.findViewById(R.id.cbDone);
                tvTitle = v.findViewById(R.id.tvTaskTitle);
                tvDeadline = v.findViewById(R.id.tvTaskDeadline);
            }
        }

        @Override public VH onCreateViewHolder(android.view.ViewGroup p, int t) {
            android.view.View v = android.view.LayoutInflater.from(p.getContext())
                    .inflate(R.layout.task_item_view, p, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(VH h, int pos) {
            Task t = data.get(pos);
            h.tvTitle.setText(t.title);
            String due = t.deadlineUtcMillis > 0 ? "דד ליין: " + fmt.format(t.deadlineUtcMillis) : "ללא דד ליין";
            h.tvDeadline.setText(due);
            h.cb.setOnCheckedChangeListener(null);
            h.cb.setChecked(t.done);
            h.cb.setOnCheckedChangeListener((b, checked) ->
                    TasksRepository.toggleDone(h.itemView.getContext(), t.id, checked)
            );
        }

        @Override public int getItemCount() { return data == null ? 0 : data.size(); }
    }
}
