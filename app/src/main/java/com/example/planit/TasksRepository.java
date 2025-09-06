package com.example.planit;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class TasksRepository {

    private static final String PREFS = "TasksRepoPrefs";
    private static final String KEY_TASKS_JSON = "tasks_json";

    public static List<Task> getAll(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_TASKS_JSON, "[]");
        List<Task> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Task t = new Task();
                t.id = o.optString("id");
                t.eventId = o.optString("eventId");
                t.title = o.optString("title");
                t.deadlineUtcMillis = o.optLong("deadlineUtcMillis");
                t.done = o.optBoolean("done");
                t.assignee = o.optString("assignee", null);
                t.assigneePhone = o.optString("assigneePhone", null);
                out.add(t);
            }
        } catch (JSONException ignore) {}
        return out;
    }

    private static void saveAll(Context ctx, List<Task> tasks) {
        JSONArray arr = new JSONArray();
        for (Task t : tasks) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", t.id);
                o.put("eventId", t.eventId);
                o.put("title", t.title);
                o.put("deadlineUtcMillis", t.deadlineUtcMillis);
                o.put("done", t.done);
                if (t.assignee != null) o.put("assignee", t.assignee);
                if (t.assigneePhone != null) o.put("assigneePhone", t.assigneePhone);
                arr.put(o);
            } catch (JSONException ignore) {}
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_TASKS_JSON, arr.toString()).apply();
    }

    public static Task add(Context ctx, String eventId, String title, long deadlineUtcMillis) {
        List<Task> all = getAll(ctx);
        Task t = new Task(UUID.randomUUID().toString(), eventId, title, deadlineUtcMillis, false);
        all.add(t);
        saveAll(ctx, all);
        return t;
    }

    public static void toggleDone(Context ctx, String taskId, boolean done) {
        List<Task> all = getAll(ctx);
        for (Task t : all) {
            if (t.id.equals(taskId)) {
                t.done = done;
                break;
            }
        }
        saveAll(ctx, all);
    }

    public static void updateFields(Context ctx, String taskId, String title, Long deadlineUtcMillis) {
        List<Task> all = getAll(ctx);
        for (Task t : all) {
            if (t.id.equals(taskId)) {
                if (title != null) t.title = title;
                if (deadlineUtcMillis != null) t.deadlineUtcMillis = deadlineUtcMillis;
                break;
            }
        }
        saveAll(ctx, all);
    }

    // עדכון אחריות
    public static void updateAssignee(Context ctx, String taskId, String name, String phone) {
        List<Task> all = getAll(ctx);
        for (Task t : all) {
            if (t.id.equals(taskId)) {
                t.assignee = name;
                t.assigneePhone = phone;
                break;
            }
        }
        saveAll(ctx, all);
    }

    public static void deleteById(Context ctx, String taskId) {
        List<Task> all = getAll(ctx);
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(taskId)) {
                all.remove(i);
                break;
            }
        }
        saveAll(ctx, all);
    }

    public static List<Task> forEvent(Context ctx, String eventId) {
        List<Task> out = new ArrayList<>();
        for (Task t : getAll(ctx)) {
            if (eventId.equals(t.eventId)) out.add(t);
        }
        sortByDeadline(out);
        return out;
    }

    public static List<Task> topNByClosestDeadline(Context ctx, String eventId, int n) {
        List<Task> list = forEvent(ctx, eventId);
        return list.size() <= n ? list : new ArrayList<>(list.subList(0, n));
    }

    private static void sortByDeadline(List<Task> list) {
        Collections.sort(list, Comparator.comparingLong(t ->
                t.deadlineUtcMillis <= 0 ? Long.MAX_VALUE : t.deadlineUtcMillis));
    }

    // ---------- תוספת חדשה: זריעת משימות דמו לאירוע ----------
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    public static void seedDemoIfEmpty(Context ctx, String eventId) {
        // אם כבר קיימות משימות לאירוע הזה - לא מוסיפים
        if (!forEvent(ctx, eventId).isEmpty()) return;

        long now = System.currentTimeMillis();
        add(ctx, eventId, "לאשר די ג'יי", now + 2 * DAY_MS);
        add(ctx, eventId, "בחירת תפריט",  now + 3 * DAY_MS);
        add(ctx, eventId, "סידורי ישיבה", now + 7 * DAY_MS);
    }
    // ----------------------------------------------------------

    public static class Stats {
        public final int total;
        public final int done;
        public final int overdue;
        public Stats(int total, int done, int overdue) {
            this.total = total;
            this.done = done;
            this.overdue = overdue;
        }
    }
}
