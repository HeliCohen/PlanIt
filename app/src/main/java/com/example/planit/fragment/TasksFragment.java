package com.example.planit.fragment;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.Event;
import com.example.planit.EventsRepository;
import com.example.planit.R;
import com.example.planit.Task;
import com.example.planit.TasksRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class TasksFragment extends Fragment {

    private RecyclerView rv;
    private HomeTasksAdapter adapter;
    private TextView tvHomeEventTitle;

    private String currentEventId;
    private String currentEventTitle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tasks, container, false);

        tvHomeEventTitle = v.findViewById(R.id.tvHomeEventTitle);
        rv = v.findViewById(R.id.rvHomeTasks);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HomeTasksAdapter();
        rv.setAdapter(adapter);

        pickEventForHome();
        refresh();

        v.findViewById(R.id.btnHomeAddTask).setOnClickListener(view -> showAddDialog());
        return v;
    }

    // בוחר את האירוע הקרוב ביותר לתאריך של היום. אם אין עתידי, בוחר את הקרוב ביותר בכלל.
    private void pickEventForHome() {
        Event chosen = EventsRepository.getClosestUpcoming(requireContext());
        if (chosen == null) {
            currentEventId = null;
            currentEventTitle = null;
            tvHomeEventTitle.setText("אין אירועים קרובים");
            adapter.submit(java.util.Collections.emptyList());
            return;
        }

        currentEventId = chosen.getId();
        currentEventTitle = chosen.getName();

        // אם תרצי, אפשר לשמור זריעת דמו רק אם אין משימות לאירוע הזה
        TasksRepository.seedDemoIfEmpty(requireContext(), currentEventId);

        String date = chosen.getDate() == null ? "" : chosen.getDate();
        tvHomeEventTitle.setText("משימות לאירוע: " + currentEventTitle + " (" + date + ")");
    }


    private void refresh() {
        if (currentEventId == null) {
            adapter.submit(Collections.emptyList());
            return;
        }
        // מציג 3 הקרובות. לרשימה מלאה החליפי ל: TasksRepository.forEvent(requireContext(), currentEventId);
        List<Task> top = TasksRepository.topNByClosestDeadline(requireContext(), currentEventId, 3);
        adapter.submit(top);
    }

    private void showAddDialog() {
        if (currentEventId == null) {
            Toast.makeText(getContext(), "אין אירוע נבחר", Toast.LENGTH_SHORT).show();
            return;
        }
        final android.widget.EditText input = new android.widget.EditText(getContext());
        input.setHint("שם משימה");

        final Calendar cal = Calendar.getInstance();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("הוספת משימה")
                .setView(input)
                .setPositiveButton("בחר דד ליין", (d, w) -> {
                    String title = input.getText().toString().trim();
                    if (TextUtils.isEmpty(title)) {
                        Toast.makeText(getContext(), "שם המשימה ריק", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    DatePickerDialog dp = new DatePickerDialog(
                            requireContext(),
                            (DatePicker view, int y, int m, int day) -> {
                                cal.set(y, m, day, 9, 0, 0);
                                TasksRepository.add(requireContext(), currentEventId, title, cal.getTimeInMillis());
                                refresh();
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                    );
                    dp.show();
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    // ניסיון פרסינג לכמה פורמטים נפוצים - כדי למנוע בחירה שגויה
    private static long parseDateMulti(String date) {
        if (date == null) return -1;
        String[] fmts = {"yyyy-MM-dd", "dd/MM/yyyy", "yyyy/MM/dd", "dd.MM.yyyy"};
        for (String f : fmts) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(f, Locale.US);
                sdf.setLenient(false);
                return atMidnight(sdf.parse(date).getTime());
            } catch (ParseException ignored) {}
        }
        return -1;
    }

    private static long atMidnight(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static class EventWithMs {
        final Event e; final long ms;
        EventWithMs(Event e, long ms) { this.e = e; this.ms = ms; }
    }

    private static class HomeTasksAdapter extends RecyclerView.Adapter<HomeTasksVH> {
        private List<Task> data = new ArrayList<>();
        void submit(List<Task> d) { data = d == null ? new ArrayList<>() : d; notifyDataSetChanged(); }

        @NonNull @Override public HomeTasksVH onCreateViewHolder(@NonNull ViewGroup p, int v) {
            View row = LayoutInflater.from(p.getContext()).inflate(R.layout.task_item_view, p, false);
            return new HomeTasksVH(row);
        }
        @Override public void onBindViewHolder(@NonNull HomeTasksVH h, int pos) { h.bind(data.get(pos)); }
        @Override public int getItemCount() { return data == null ? 0 : data.size(); }
    }

    private static class HomeTasksVH extends RecyclerView.ViewHolder {
        private final android.widget.CheckBox cbDone;
        private final android.widget.TextView tvTitle, tvDeadline;
        private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

        HomeTasksVH(@NonNull View itemView) {
            super(itemView);
            cbDone = itemView.findViewById(R.id.cbDone);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvDeadline = itemView.findViewById(R.id.tvTaskDeadline);
        }

        void bind(Task t) {
            tvTitle.setText(t.title);
            String due = t.deadlineUtcMillis > 0 ? "דד ליין: " + fmt.format(t.deadlineUtcMillis) : "ללא דד ליין";
            tvDeadline.setText(due);
            cbDone.setOnCheckedChangeListener(null);
            cbDone.setChecked(t.done);
            cbDone.setOnCheckedChangeListener((buttonView, isChecked) ->
                    TasksRepository.toggleDone(itemView.getContext(), t.id, isChecked)
            );
        }
    }
}
