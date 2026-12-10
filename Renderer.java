package ru.schoolwidget;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

import ru.schoolwidget.core.Engine;
import ru.schoolwidget.core.Fmt;
import ru.schoolwidget.core.Lesson;
import ru.schoolwidget.core.State;
import ru.schoolwidget.core.Subjects;

/** Собирает RemoteViews виджета под текущее состояние, тему и размер. */
final class Renderer {
    private Renderer() {}

    static RemoteViews build(Context ctx, Store.Settings s, int wDp, int hDp, long now) {
        final float dp = ctx.getResources().getDisplayMetrics().density;
        final Palette p = Palette.of(s);
        final float opacity = s.opacity / 100f;
        final State st = Engine.compute(s.cfg, now);
        final RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget);

        wDp = Math.max(60, wDp);
        hDp = Math.max(50, hDp);
        final float rad = s.radiusDp;

        // Фон ровно под размер виджета
        rv.setImageViewBitmap(R.id.bg, Draw.background(Math.round(wDp * dp), Math.round(hDp * dp), rad * dp, dp, p, opacity));

        // Отступы растут вместе с закруглением, чтобы текст не упирался в углы
        float padHdp = 8f + rad * 0.3f;
        float padVdp = 6f + rad * 0.1f;
        rv.setViewPadding(R.id.content, Math.round(padHdp * dp), Math.round(padVdp * dp), Math.round(padHdp * dp), Math.round(padVdp * dp));

        // Тексты
        String label;
        switch (st.kind) {
            case LESSON: label = "СЕЙЧАС ИДЁТ УРОК"; break;
            case BREAK: label = "ПЕРЕМЕНА"; break;
            case DONE: label = "УРОКИ ОКОНЧЕНЫ"; break;
            case OFF: label = "ВЫХОДНОЙ"; break;
            case EMPTY: label = "РАСПИСАНИЕ ПУСТО"; break;
            default: label = "СЛЕДУЮЩИЙ УРОК";
        }
        final Lesson main = st.main;
        String subject = main == null ? "Добавьте уроки" : main.name;
        String time = main == null ? "—" : Fmt.range(main);
        String emoji = main == null ? "🗓" : Subjects.emojiFor(main.name);
        String caption = main == null ? "Нажмите на виджет"
                : Fmt.dayLabel(st.dayOffset, st.mainDay) + " · " + Fmt.ordinal(main.slot);

        rv.setTextViewText(R.id.label, label);
        rv.setTextColor(R.id.label, p.label);
        rv.setTextViewText(R.id.subject, subject);
        rv.setTextColor(R.id.subject, p.text);
        rv.setTextViewText(R.id.time, time);
        rv.setTextColor(R.id.time, p.text);
        rv.setTextViewText(R.id.caption, caption);
        rv.setTextColor(R.id.caption, p.text2);
        rv.setImageViewBitmap(R.id.tile, Draw.tile(Math.round(24 * dp), 7 * dp, emoji, p));

        // Капсула «ещё 23 мин» / «через 7 мин»
        String chip = null;
        if (st.kind == State.Kind.LESSON) chip = "ещё " + Fmt.duration(st.minutes);
        else if (st.kind == State.Kind.BEFORE || st.kind == State.Kind.BREAK) chip = "через " + Fmt.duration(st.minutes);
        if (chip != null) {
            rv.setImageViewBitmap(R.id.chip, Draw.chip(chip, 10.5f * dp, Math.round(17 * dp), dp, p));
            rv.setViewVisibility(R.id.chip, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.chip, View.GONE);
        }

        // Во время урока вместо подписи — полоска прогресса
        if (st.kind == State.Kind.LESSON) {
            rv.setImageViewBitmap(R.id.bar, Draw.progress(480, 8, st.progress, p));
            rv.setViewVisibility(R.id.bar, View.VISIBLE);
            rv.setViewVisibility(R.id.caption, View.GONE);
        } else {
            rv.setViewVisibility(R.id.bar, View.GONE);
            rv.setViewVisibility(R.id.caption, View.VISIBLE);
        }

        // Правая панель «Дальше»; на узком виджете прячем
        boolean showPanel = wDp >= 210;
        rv.setViewVisibility(R.id.panel, showPanel ? View.VISIBLE : View.GONE);
        if (showPanel) {
            float panelWdp = (wDp - 2 * padHdp - 8f) * 0.38f;
            float panelHdp = hDp - 2 * padVdp;
            rv.setImageViewBitmap(R.id.panelBg, Draw.panel(Math.max(1, Math.round(panelWdp * dp)),
                    Math.max(1, Math.round(panelHdp * dp)), Math.min(rad * 0.6f, 18f) * dp, dp, p, opacity));
            rv.setTextColor(R.id.panelTitle, p.label);

            int[] rows = {R.id.n1, R.id.n2, R.id.n3};
            int[] names = {R.id.n1name, R.id.n2name, R.id.n3name};
            int[] times = {R.id.n1time, R.id.n2time, R.id.n3time};
            int maxRows = hDp >= 125 ? 3 : 2;
            List<Lesson> later = st.later;
            int shown = later.isEmpty() ? 1 : Math.min(maxRows, later.size());
            for (int i = 0; i < rows.length; i++) {
                if (i >= shown) {
                    rv.setViewVisibility(rows[i], View.GONE);
                    continue;
                }
                rv.setViewVisibility(rows[i], View.VISIBLE);
                rv.setTextColor(names[i], p.text);
                rv.setTextColor(times[i], p.text2);
                if (later.isEmpty()) {
                    rv.setTextViewText(names[i], "Больше уроков нет");
                    rv.setViewVisibility(times[i], View.GONE);
                } else {
                    Lesson l = later.get(i);
                    rv.setTextViewText(names[i], Subjects.emojiFor(l.name) + " " + l.name);
                    rv.setTextViewText(times[i], Fmt.range(l));
                    rv.setViewVisibility(times[i], View.VISIBLE);
                }
            }
        }

        // Нажатие на виджет открывает настройки
        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.root, pi);
        return rv;
    }
}
