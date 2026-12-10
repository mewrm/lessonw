package ru.schoolwidget.core;

import java.util.Calendar;
import java.util.List;

/** Когда напомнить о следующем уроке. */
public final class Reminders {
    private Reminders() {}

    public static final class Next {
        public final long triggerAt;
        public final Lesson lesson;
        public final long key;      // уникален для (дата, номер урока)

        Next(long triggerAt, Lesson lesson, long key) {
            this.triggerAt = triggerAt;
            this.lesson = lesson;
            this.key = key;
        }
    }

    /**
     * Ближайшее напоминание строго позже now. Урок с ключом lastKey пропускается
     * (чтобы не напомнить дважды, если будильник сработал чуть раньше).
     */
    public static Next next(Config cfg, int leadMinutes, long nowMillis, long lastKey) {
        Calendar base = Engine.calendar(nowMillis);
        base.set(Calendar.HOUR_OF_DAY, 0);
        base.set(Calendar.MINUTE, 0);
        base.set(Calendar.SECOND, 0);
        base.set(Calendar.MILLISECOND, 0);
        int day0 = Engine.dayIndex(base);

        for (int off = 0; off <= 8; off++) {
            Calendar d = (Calendar) base.clone();
            d.add(Calendar.DAY_OF_YEAR, off);
            List<Lesson> list = cfg.lessonsOf((day0 + off) % 7);
            for (Lesson l : list) {
                long trigger = d.getTimeInMillis() + (l.start - leadMinutes) * 60000L;
                long key = d.getTimeInMillis() / 60000L * 10 + l.slot;
                if (trigger > nowMillis && key != lastKey) return new Next(trigger, l, key);
            }
        }
        return null;
    }
}
