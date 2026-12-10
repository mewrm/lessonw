package ru.schoolwidget.core;

import java.util.ArrayList;
import java.util.List;

/** Расписание уроков и звонков. Дни: 0 = понедельник ... 6 = воскресенье. */
public final class Config {
    public static final int SLOTS = 6;
    public static final int DAYS = 7;

    public final String[][] days = new String[DAYS][SLOTS];
    public final int[] start = new int[SLOTS];
    public final int[] end = new int[SLOTS];

    public Config() {
        for (int d = 0; d < DAYS; d++) {
            for (int i = 0; i < SLOTS; i++) days[d][i] = "";
        }
    }

    /** Расписание 5 класса из заявки пользователя. */
    public static Config defaults() {
        Config c = new Config();
        set(c, 0, "Разговоры о важном", "Математика", "Физкультура", "Русский язык", "Литература", "Математика");
        set(c, 1, "Математика", "История", "Труд", "Труд", "Русский язык", "Литература");
        set(c, 2, "Математика", "История", "Музыка", "Информатика", "Русский язык", "Иностранный язык");
        set(c, 3, "Математика", "Физкультура", "Русский язык", "Биология", "Литература", "Информатика");
        set(c, 4, "Математика", "История", "Иностранный язык", "География", "ИЗО", "Русский язык");
        c.setBells(defaultStarts(), defaultEnds());
        return c;
    }

    public static int[] defaultStarts() {
        return new int[]{8 * 60, 8 * 60 + 50, 9 * 60 + 45, 10 * 60 + 40, 11 * 60 + 30, 12 * 60 + 20};
    }

    public static int[] defaultEnds() {
        return new int[]{8 * 60 + 40, 9 * 60 + 30, 10 * 60 + 25, 11 * 60 + 20, 12 * 60 + 10, 13 * 60};
    }

    private static void set(Config c, int day, String... names) {
        for (int i = 0; i < SLOTS && i < names.length; i++) c.days[day][i] = names[i];
    }

    public void setBells(int[] starts, int[] ends) {
        for (int i = 0; i < SLOTS; i++) {
            start[i] = starts[i];
            end[i] = ends[i];
        }
    }

    /** Непустые уроки дня по порядку. */
    public List<Lesson> lessonsOf(int day) {
        List<Lesson> out = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            String n = days[day][i];
            if (n != null && !n.trim().isEmpty()) {
                out.add(new Lesson(i, n.trim(), start[i], end[i]));
            }
        }
        return out;
    }
}
