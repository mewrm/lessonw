package ru.schoolwidget.core;

/** Один урок: номер звонка, название и время (в минутах от полуночи). */
public final class Lesson {
    public final int slot;      // 0 = первый урок
    public final String name;
    public final int start;     // минуты от 00:00
    public final int end;

    public Lesson(int slot, String name, int start, int end) {
        this.slot = slot;
        this.name = name;
        this.start = start;
        this.end = end;
    }
}
