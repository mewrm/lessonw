package ru.schoolwidget.core;

/** Текстовые форматы для виджета. */
public final class Fmt {
    private Fmt() {}

    private static final String[] DAYS_WHEN = {
            "В понедельник", "Во вторник", "В среду", "В четверг", "В пятницу", "В субботу", "В воскресенье"};
    public static final String[] DAYS_SHORT = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
    public static final String[] DAYS_FULL = {
            "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};

    /** 8:05 */
    public static String time(int minutes) {
        int h = (minutes / 60) % 24;
        int m = minutes % 60;
        return h + ":" + (m < 10 ? "0" : "") + m;
    }

    /** 8:00 – 8:40 */
    public static String range(Lesson l) {
        return time(l.start) + " – " + time(l.end);
    }

    /** 23 мин / 1 ч 5 мин / 2 ч */
    public static String duration(int minutes) {
        if (minutes < 60) return minutes + " мин";
        int h = minutes / 60;
        int m = minutes % 60;
        return m == 0 ? h + " ч" : h + " ч " + m + " мин";
    }

    /** Сегодня / Завтра / В понедельник */
    public static String dayLabel(int offset, int day) {
        if (offset == 0) return "Сегодня";
        if (offset == 1) return "Завтра";
        return DAYS_WHEN[day];
    }

    public static String ordinal(int slot) {
        return (slot + 1) + "-й урок";
    }
}
