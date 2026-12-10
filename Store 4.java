package ru.schoolwidget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import ru.schoolwidget.core.Config;

/** Все настройки приложения. Хранятся в SharedPreferences. */
public final class Store {
    private Store() {}

    public static final int THEME_COUNT = 6;
    public static final String[] THEME_NAMES = {"Стекло", "Тёмная", "Неон", "Пастель", "Светлая", "Закат"};

    /** 10 цветов, как на видео: красный … розовый. */
    public static final int[] COLORS = {
            0xFFE53935, 0xFFFB8C00, 0xFFFFB300, 0xFFFDD835, 0xFF7CB342,
            0xFF43A047, 0xFF00ACC1, 0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A};

    public static final class Settings {
        public int theme = 0;
        public int accent = COLORS[9];
        public int radiusDp = 28;
        public int opacity = 100;         // 20..100
        public int textColor = 0;         // 0 = авто
        public boolean remind = false;
        public int remindMinutes = 2;
        public Config cfg = Config.defaults();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("school_widget", Context.MODE_PRIVATE);
    }

    public static Settings load(Context c) {
        SharedPreferences p = prefs(c);
        Settings s = new Settings();
        s.theme = clamp(p.getInt("theme", s.theme), 0, THEME_COUNT - 1);
        s.accent = p.getInt("accent", s.accent);
        s.radiusDp = clamp(p.getInt("radius", s.radiusDp), 0, 40);
        s.opacity = clamp(p.getInt("opacity", s.opacity), 20, 100);
        s.textColor = p.getInt("textColor", s.textColor);
        s.remind = p.getBoolean("remind", s.remind);
        s.remindMinutes = clamp(p.getInt("remindMin", s.remindMinutes), 1, 60);
        try {
            String days = p.getString("days", null);
            if (days != null) {
                JSONArray arr = new JSONArray(days);
                for (int d = 0; d < Config.DAYS && d < arr.length(); d++) {
                    JSONArray row = arr.getJSONArray(d);
                    for (int i = 0; i < Config.SLOTS && i < row.length(); i++) {
                        s.cfg.days[d][i] = row.getString(i);
                    }
                }
            }
            String st = p.getString("starts", null);
            String en = p.getString("ends", null);
            if (st != null && en != null) {
                JSONArray a = new JSONArray(st);
                JSONArray b = new JSONArray(en);
                if (a.length() >= Config.SLOTS && b.length() >= Config.SLOTS) {
                    for (int i = 0; i < Config.SLOTS; i++) {
                        s.cfg.start[i] = a.getInt(i);
                        s.cfg.end[i] = b.getInt(i);
                    }
                }
            }
        } catch (JSONException e) {
            s.cfg = Config.defaults();   // повреждённые данные — вернуть расписание по умолчанию
        }
        return s;
    }

    public static void save(Context c, Settings s) {
        JSONArray days = new JSONArray();
        JSONArray starts = new JSONArray();
        JSONArray ends = new JSONArray();
        for (int d = 0; d < Config.DAYS; d++) {
            JSONArray row = new JSONArray();
            for (int i = 0; i < Config.SLOTS; i++) row.put(s.cfg.days[d][i]);
            days.put(row);
        }
        for (int i = 0; i < Config.SLOTS; i++) {
            starts.put(s.cfg.start[i]);
            ends.put(s.cfg.end[i]);
        }
        prefs(c).edit()
                .putInt("theme", s.theme)
                .putInt("accent", s.accent)
                .putInt("radius", s.radiusDp)
                .putInt("opacity", s.opacity)
                .putInt("textColor", s.textColor)
                .putBoolean("remind", s.remind)
                .putInt("remindMin", s.remindMinutes)
                .putString("days", days.toString())
                .putString("starts", starts.toString())
                .putString("ends", ends.toString())
                .apply();
    }

    public static long lastReminderKey(Context c) {
        return prefs(c).getLong("lastReminderKey", -1L);
    }

    public static void setLastReminderKey(Context c, long key) {
        prefs(c).edit().putLong("lastReminderKey", key).apply();
    }

    public static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
