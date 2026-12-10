package ru.schoolwidget.core;

import java.util.List;

/** Что показывать на виджете прямо сейчас. */
public final class State {
    public enum Kind {
        BEFORE,   // сегодня уроки ещё не начались
        LESSON,   // идёт урок
        BREAK,    // перемена между уроками
        DONE,     // уроки на сегодня закончились
        OFF,      // сегодня выходной
        EMPTY     // в расписании вообще нет уроков
    }

    public final Kind kind;
    /** Главный урок: текущий, либо ближайший следующий. null только для EMPTY. */
    public final Lesson main;
    /** 0 = сегодня, 1 = завтра, ... */
    public final int dayOffset;
    /** День недели главного урока (0 = пн). */
    public final int mainDay;
    /** LESSON: минут до конца; BREAK/BEFORE: минут до начала. */
    public final int minutes;
    /** LESSON: 0..1 */
    public final float progress;
    /** Следующие уроки после главного (до 3). */
    public final List<Lesson> later;

    public State(Kind kind, Lesson main, int dayOffset, int mainDay, int minutes, float progress, List<Lesson> later) {
        this.kind = kind;
        this.main = main;
        this.dayOffset = dayOffset;
        this.mainDay = mainDay;
        this.minutes = minutes;
        this.progress = progress;
        this.later = later;
    }
}
