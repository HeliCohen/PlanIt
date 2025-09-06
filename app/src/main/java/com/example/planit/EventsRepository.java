package com.example.planit;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class EventsRepository {

    private static final String PREFS = "events_repo_prefs";
    private static final String KEY_EVENTS = "events_json";
    private static final Gson gson = new Gson();

    // טען את כל האירועים
    public static List<Event> getAll(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_EVENTS, null);
        if (json == null || json.isEmpty()) return new ArrayList<>();
        Type t = new TypeToken<List<Event>>(){}.getType();
        List<Event> list = gson.fromJson(json, t);
        return list != null ? list : new ArrayList<>();
    }

    // שמור את כל הרשימה
    private static void saveAll(Context ctx, List<Event> list) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EVENTS, gson.toJson(list))
                .apply();
    }

    // ודא שלכל אירוע יש מזהה
    public static void ensureIds(Context ctx) {
        List<Event> list = getAll(ctx);
        boolean changed = false;
        for (Event e : list) {
            if (e.getId() == null || e.getId().isEmpty()) {
                e.setId(java.util.UUID.randomUUID().toString());
                changed = true;
            }
        }
        if (changed) saveAll(ctx, list);
    }

    // קבל לפי id
    public static Event getById(Context ctx, String id) {
        for (Event e : getAll(ctx)) {
            if (e.getId() != null && e.getId().equals(id)) return e;
        }
        return null;
    }

    // עדכון או הוספה
    public static void upsert(Context ctx, Event ev) {
        List<Event> list = getAll(ctx);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            String existingId = list.get(i).getId();
            if (existingId != null && existingId.equals(ev.getId())) {
                list.set(i, ev);
                found = true;
                break;
            }
        }
        if (!found) list.add(ev);
        saveAll(ctx, list);
    }

    // מחיקה לפי ID
    public static void deleteById(Context ctx, String id) {
        if (id == null) return;
        List<Event> list = getAll(ctx);
        if (list.isEmpty()) return;

        for (int i = 0; i < list.size(); i++) {
            Event e = list.get(i);
            if (e.getId() != null && e.getId().equals(id)) {
                list.remove(i);
                break;
            }
        }
        saveAll(ctx, list);
    }

    // עדכון שדות עיקריים
    public static void updateFields(Context ctx, String id, String name, String date, String hour, String location, String description) {
        List<Event> list = getAll(ctx);
        for (int i = 0; i < list.size(); i++) {
            Event e = list.get(i);
            if (e.getId() != null && e.getId().equals(id)) {
                if (name != null) e.setName(name);
                if (date != null) e.setDate(date);
                if (hour != null) e.setHour(hour);
                if (location != null) e.setLocation(location);
                if (description != null) e.setDescription(description);
                list.set(i, e);
                saveAll(ctx, list);
                return;
            }
        }
    }

    // בחרי אירוע קרוב לתאריך היום. קודם עתידי, אם אין - הקרוב בכלל
    public static Event getClosestUpcoming(Context ctx) {
        List<Event> events = getAll(ctx);
        if (events == null || events.isEmpty()) return null;

        long today = atMidnight(System.currentTimeMillis());

        Event bestFuture = null;
        long bestFutureMs = Long.MAX_VALUE;

        Event bestAny = null;
        long bestAnyDist = Long.MAX_VALUE;

        for (Event e : events) {
            long ms = parseDateMulti(e.getDate());
            if (ms <= 0) continue;

            long dist = Math.abs(ms - today);
            if (dist < bestAnyDist) {
                bestAnyDist = dist;
                bestAny = e;
            }
            if (ms >= today && ms < bestFutureMs) {
                bestFutureMs = ms;
                bestFuture = e;
            }
        }
        return bestFuture != null ? bestFuture : bestAny;
    }

    public static String getClosestUpcomingId(Context ctx) {
        Event e = getClosestUpcoming(ctx);
        return e != null ? e.getId() : null;
    }

    // זריעת דמו
    public static void seedDemoIfEmpty(Context ctx) {
        List<Event> list = getAll(ctx);
        if (!list.isEmpty()) return;

        // אירוע דנה ומאור עם מזהה קבוע למסך הבית
        Event dana = new Event(
                MainActivity.DEMO_EVENT_ID,
                "חתונה של דנה ומאור",
                "2025-07-01",
                "19:30",
                "אולמי הכוכב, חדרה",
                "אירוע דמו"
        );

        Event team = Event.create(
                "אירוע צוות PLANIT",
                "2025-06-14",
                "18:00",
                "WeWork הרצליה",
                "הרצאה"
        );

        Event birthday = Event.create(
                "יום הולדת לחלי",
                "2025-06-20",
                "20:00",
                "מסעדת גוצ'ה, תל אביב",
                "מסיבה"
        );

        list.add(team);
        list.add(birthday);
        list.add(dana);

        saveAll(ctx, list);
    }

    // ---------- עזרי תאריך ----------

    private static long parseDateMulti(String date) {
        if (date == null) return -1;
        String[] fmts = {"yyyy-MM-dd", "dd/MM/yyyy", "yyyy/MM/dd", "dd.MM.yyyy"};
        for (String f : fmts) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(f, Locale.US);
                sdf.setLenient(false);
                long t = sdf.parse(date).getTime();
                return atMidnight(t);
            } catch (Exception ignored) {}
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
}
