package ru.schoolwidget.core;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

/** Вся логика расписания. Без зависимостей от Android — проверяется обычными тестами. */
public final class Engine {
    private Engine() {}

    /** Расписание ведётся по московскому времени. */
    public static final TimeZone MSK = TimeZone.getTimeZone("Europe/Moscow");
    public static final int MAX_LATER = 3;

    public static Calendar calendar(long millis) {
        Calendar c = Calendar.getInstance(MSK);
        c.setTimeInMillis(millis);
        return c;
    }

    /** 0 = понедельник ... 6 = воскресенье. */
    public static int dayIndex(Calendar c) {
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    public static State compute(Config cfg, long nowMillis) {
        Calendar c = calendar(nowMillis);
        return compute(cfg, dayIndex(c), c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE), c.get(Calendar.SECOND));
    }

    public static State compute(Config cfg, int day, int minute, int second) {
        int t = minute * 60 + second;
        List<Lesson> today = cfg.lessonsOf(day);
        boolean doneToday = false;

        for (int i = 0; i < today.size(); i++) {
            Lesson l = today.get(i);
            if (t < l.start * 60) {
                State.Kind k = (i == 0) ? State.Kind.BEFORE : State.Kind.BREAK;
                return new State(k, l, 0, day, ceilMinutes(l.start * 60 - t), 0f, laterAfter(today, i));
            }
            if (t < l.end * 60) {
                float p = (t - l.start * 60f) / Math.max(1f, (l.end - l.start) * 60f);
                return new State(State.Kind.LESSON, l, 0, day, ceilMinutes(l.end * 60 - t),
                        Math.min(1f, Math.max(0f, p)), laterAfter(today, i));
            }
        }
        if (!today.isEmpty()) doneToday = true;

        for (int off = 1; off <= 7; off++) {
            int d = (day + off) % 7;
            List<Lesson> list = cfg.lessonsOf(d);
            if (!list.isEmpty()) {
                return new State(doneToday ? State.Kind.DONE : State.Kind.OFF, list.get(0), off, d, 0, 0f, laterAfter(list, 0));
            }
        }
        return new State(State.Kind.EMPTY, null, 0, day, 0, 0f, Collections.<Lesson>emptyList());
    }

    private static List<Lesson> laterAfter(List<Lesson> list, int index) {
        List<Lesson> out = new ArrayList<>();
        for (int i = index + 1; i < list.size() && out.size() < MAX_LATER; i++) out.add(list.get(i));
        return out;
    }

    private static int ceilMinutes(int seconds) {
        return Math.max(1, (seconds + 59) / 60);
    }

    /** Через сколько секунд нужно перерисовать виджет. */
    public static int secondsToRefresh(Config cfg, long nowMillis) {
        Calendar c = calendar(nowMillis);
        int sec = c.get(Calendar.SECOND);
        int t = (c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)) * 60 + sec;
        State s = compute(cfg, dayIndex(c), t / 60, sec);
        int raw;
        switch (s.kind) {
            case LESSON:
            case BREAK:
                raw = 60 - sec;
                break;
            case BEFORE: {
                int toStart = s.main.start * 60 - t;
                raw = toStart <= 3600 ? 60 - sec : Math.min(600, toStart - 3600);
                break;
            }
            default:
                raw = 86400 - t;           // до полуночи
        }
        return Math.max(2, raw) + 1;
    }
}
