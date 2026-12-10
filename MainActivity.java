package ru.schoolwidget;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import ru.schoolwidget.core.Config;
import ru.schoolwidget.core.Engine;
import ru.schoolwidget.core.Fmt;
import ru.schoolwidget.core.Subjects;

/** Экран настроек: вид виджета, уроки, звонки, напоминания. Весь интерфейс собран кодом. */
public class MainActivity extends Activity {
    private static final int BG = 0xFF0E1015;
    private static final int CARD = 0xFF1A1D26;
    private static final int TXT = 0xFFFFFFFF;
    private static final int TXT2 = 0xFF9AA3B2;
    private static final int REQ_NOTIF = 11;
    private static final String[] TABS = {"Вид", "Уроки", "Звонки", "Напоминания"};

    private Store.Settings s;
    private float dp;
    private FrameLayout previewBox;
    private LinearLayout page;
    private ScrollView scroll;
    private final TextView[] tabViews = new TextView[TABS.length];
    private int tab = 0;
    private int day = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        s = Store.load(this);
        day = Math.min(4, Engine.dayIndex(Engine.calendar(System.currentTimeMillis())));
        getWindow().getDecorView().setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            v.setPadding(ins.getSystemWindowInsetLeft(), ins.getSystemWindowInsetTop(),
                    ins.getSystemWindowInsetRight(), ins.getSystemWindowInsetBottom());
            return ins;
        });

        TextView title = text("Следующий урок", 22, TXT, true);
        title.setPadding(px(16), px(14), px(16), px(2));
        root.addView(title);
        TextView sub = text("Настройка виджета расписания", 13, TXT2, false);
        sub.setPadding(px(16), 0, px(16), px(10));
        root.addView(sub);

        previewBox = new FrameLayout(this);
        previewBox.setBackground(previewBackdrop());
        previewBox.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(118));
        plp.setMargins(px(16), 0, px(16), px(10));
        root.addView(previewBox, plp);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(px(12), 0, px(12), px(6));
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = text(TABS[i], 13, TXT2, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(px(4), px(9), px(4), px(9));
            t.setSingleLine(true);
            t.setOnClickListener(v -> selectTab(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(px(3), 0, px(3), 0);
            tabs.addView(t, lp);
            tabViews[i] = t;
        }
        root.addView(tabs, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(px(16), px(4), px(16), px(24));
        scroll.addView(page, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        selectTab(0);
        refreshPreview();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPreview();
        WidgetProvider.refreshAll(this);
        ReminderScheduler.rearm(this);
    }

    // ---------------------------------------------------------------- общее

    private int px(int v) {
        return Math.round(v * dp);
    }

    private GradientDrawable previewBackdrop() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF2B1A4A, 0xFF0F3D4F, 0xFF3A1A3A});
        g.setCornerRadius(px(24));
        return g;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(px(radiusDp));
        return g;
    }

    private TextView text(String t, int sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(CARD, 18));
        c.setPadding(px(14), px(12), px(14), px(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, px(6), 0, px(6));
        page.addView(c, lp);
        return c;
    }

    private TextView title(LinearLayout parent, String t) {
        TextView v = text(t, 15, TXT, true);
        v.setPadding(0, 0, 0, px(8));
        parent.addView(v);
        return v;
    }

    private TextView hint(LinearLayout parent, String t) {
        TextView v = text(t, 12, TXT2, false);
        v.setPadding(0, px(6), 0, 0);
        parent.addView(v);
        return v;
    }

    private TextView pill(String label, boolean selected, View.OnClickListener l) {
        TextView v = text(label, 13, selected ? 0xFFFFFFFF : TXT2, true);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        v.setPadding(px(6), px(9), px(6), px(9));
        v.setBackground(round(selected ? s.accent : 0xFF262A36, 12));
        v.setOnClickListener(l);
        return v;
    }

    private void addEqual(LinearLayout row, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(px(3), px(3), px(3), px(3));
        row.addView(v, lp);
    }

    private LinearLayout hRow(LinearLayout parent) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(r, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private TextView swatch(int color, String label, boolean selected, View.OnClickListener l) {
        TextView v = text(label == null ? "" : label, 12, (Color.luminance(color) > 0.6f) ? 0xFF000000 : 0xFFFFFFFF, true);
        v.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        g.setStroke(px(selected ? 3 : 1), selected ? 0xFFFFFFFF : 0x44FFFFFF);
        v.setBackground(g);
        v.setOnClickListener(l);
        return v;
    }

    private void addSwatch(LinearLayout row, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(34), px(34));
        lp.setMargins(px(3), px(3), px(3), px(3));
        row.addView(v, lp);
    }

    private SeekBar seek(int max, int value) {
        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setProgress(value);
        sb.setProgressTintList(ColorStateList.valueOf(s.accent));
        sb.setThumbTintList(ColorStateList.valueOf(s.accent));
        return sb;
    }

    private void toast(String t) {
        Toast.makeText(this, t, Toast.LENGTH_LONG).show();
    }

    // ---------------------------------------------------------------- сохранение и превью

    /** Сохранить, обновить виджет на рабочем столе, превью и напоминания. */
    private void changed() {
        Store.save(this, s);
        WidgetProvider.refreshAll(this);
        ReminderScheduler.rearm(this);
        refreshPreview();
    }

    private void refreshPreview() {
        if (previewBox == null) return;
        previewBox.removeAllViews();
        try {
            int wDp = Math.max(120, Math.min(420, getResources().getConfiguration().screenWidthDp - 32));
            RemoteViews rv = Renderer.build(this, s, wDp, 118, System.currentTimeMillis());
            View v = rv.apply(this, previewBox);
            previewBox.addView(v, new FrameLayout.LayoutParams(px(wDp), px(118)));
        } catch (RuntimeException e) {
            previewBox.addView(text("Не удалось показать превью", 13, TXT2, false));
        }
    }

    private void rebuild() {
        final int y = scroll.getScrollY();
        showPage();
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private void selectTab(int i) {
        tab = i;
        for (int k = 0; k < tabViews.length; k++) {
            boolean sel = k == i;
            tabViews[k].setTextColor(sel ? 0xFFFFFFFF : TXT2);
            tabViews[k].setBackground(round(sel ? s.accent : 0xFF1A1D26, 12));
        }
        showPage();
        scroll.scrollTo(0, 0);
    }

    private void showPage() {
        page.removeAllViews();
        switch (tab) {
            case 1: pageLessons(); break;
            case 2: pageBells(); break;
            case 3: pageReminders(); break;
            default: pageLook();
        }
        // цвет вкладки зависит от выбранного акцента
        for (int k = 0; k < tabViews.length; k++) {
            if (k == tab) tabViews[k].setBackground(round(s.accent, 12));
        }
    }

    // ---------------------------------------------------------------- вкладка «Вид»

    private void pageLook() {
        TextView add = text("＋  Добавить виджет на экран", 15, 0xFFFFFFFF, true);
        add.setGravity(Gravity.CENTER);
        add.setPadding(px(12), px(14), px(12), px(14));
        add.setBackground(round(s.accent, 16));
        add.setOnClickListener(v -> pinWidget());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0, px(6), 0, px(6));
        page.addView(add, alp);

        LinearLayout c = card();
        title(c, "Тема");
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hRow(c);
            for (int k = 0; k < 3; k++) {
                final int idx = r * 3 + k;
                addEqual(row, pill(Store.THEME_NAMES[idx], s.theme == idx, v -> {
                    s.theme = idx;
                    changed();
                    rebuild();
                }));
            }
        }

        c = card();
        final TextView rt = title(c, "Закругление: " + s.radiusDp + " dp");
        SeekBar rs = seek(40, s.radiusDp);
        rs.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                s.radiusDp = p;
                rt.setText("Закругление: " + p + " dp");
                refreshPreview();
            }
            @Override public void onStopTrackingTouch(SeekBar sb) { changed(); }
        });
        c.addView(rs);

        c = card();
        final TextView ot = title(c, "Прозрачность фона: " + s.opacity + "%");
        SeekBar os = seek(80, s.opacity - 20);
        os.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean user) {
                s.opacity = p + 20;
                ot.setText("Прозрачность фона: " + s.opacity + "%");
                refreshPreview();
            }
            @Override public void onStopTrackingTouch(SeekBar sb) { changed(); }
        });
        c.addView(os);

        c = card();
        title(c, "Цвет");
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hRow(c);
            row.setGravity(Gravity.CENTER_HORIZONTAL);
            for (int k = 0; k < 5; k++) {
                final int col = Store.COLORS[r * 5 + k];
                addSwatch(row, swatch(col, null, s.accent == col, v -> {
                    s.accent = col;
                    changed();
                    rebuild();
                }));
            }
        }

        c = card();
        title(c, "Цвет текста");
        int[] opts = new int[13];
        opts[0] = 0;
        opts[1] = 0xFFFFFFFF;
        opts[2] = 0xFF000000;
        for (int i = 0; i < 10; i++) opts[3 + i] = Store.COLORS[i];
        LinearLayout row = null;
        for (int i = 0; i < opts.length; i++) {
            if (i % 7 == 0) {
                row = hRow(c);
                row.setGravity(Gravity.CENTER_HORIZONTAL);
            }
            final int col = opts[i];
            boolean sel = (s.textColor == 0 && col == 0) || (col != 0 && (s.textColor | 0xFF000000) == col && s.textColor != 0);
            addSwatch(row, swatch(col == 0 ? 0xFF3A3F4D : col, col == 0 ? "А" : null, sel, v -> {
                s.textColor = col;
                changed();
                rebuild();
            }));
        }
        hint(c, "«А» — цвет текста подбирается под тему автоматически.");
    }

    private void pinWidget() {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(this);
            if (m.isRequestPinAppWidgetSupported()) {
                m.requestPinAppWidget(new ComponentName(this, WidgetProvider.class), null, null);
                return;
            }
        } catch (RuntimeException ignored) {
            // переходим к ручной инструкции
        }
        toast("Удерживайте палец на пустом месте рабочего стола → «Виджеты» → «Следующий урок».");
    }

    // ---------------------------------------------------------------- вкладка «Уроки»

    private void pageLessons() {
        LinearLayout c = card();
        title(c, "День недели");
        LinearLayout row = hRow(c);
        for (int d = 0; d < 7; d++) {
            final int idx = d;
            addEqual(row, pill(Fmt.DAYS_SHORT[d], day == d, v -> {
                day = idx;
                rebuild();
            }));
        }

        c = card();
        title(c, Fmt.DAYS_FULL[day]);
        for (int i = 0; i < Config.SLOTS; i++) {
            final int slot = i;
            String name = s.cfg.days[day][i];
            boolean empty = name == null || name.trim().isEmpty();
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(round(0xFF22262F, 12));
            r.setPadding(px(10), px(11), px(10), px(11));
            TextView num = text(String.valueOf(i + 1), 14, 0xFFFFFFFF, true);
            num.setGravity(Gravity.CENTER);
            num.setBackground(round(s.accent, 10));
            r.addView(num, new LinearLayout.LayoutParams(px(28), px(28)));
            TextView nm = text(empty ? "— нет урока —" : Subjects.emojiFor(name) + "  " + name, 16, empty ? TXT2 : TXT, !empty);
            nm.setPadding(px(12), 0, 0, 0);
            r.addView(nm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tm = text(Fmt.time(s.cfg.start[i]), 12, TXT2, false);
            r.addView(tm);
            r.setOnClickListener(v -> pickSubject(slot));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, px(3), 0, px(3));
            c.addView(r, lp);
        }
        hint(c, "Нажмите на урок, чтобы изменить. «Нет урока» — окно или короткий день.");
    }

    private void pickSubject(final int slot) {
        final String[] items = new String[Subjects.PRESETS.length + 2];
        items[0] = "🚫  Нет урока";
        for (int i = 0; i < Subjects.PRESETS.length; i++) {
            items[i + 1] = Subjects.emojiFor(Subjects.PRESETS[i]) + "  " + Subjects.PRESETS[i];
        }
        items[items.length - 1] = "✏️  Свой вариант…";
        new AlertDialog.Builder(this)
                .setTitle(Fmt.DAYS_FULL[day] + ", " + (slot + 1) + "-й урок")
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        setLesson(slot, "");
                    } else if (which == items.length - 1) {
                        customSubject(slot);
                    } else {
                        setLesson(slot, Subjects.PRESETS[which - 1]);
                    }
                })
                .show();
    }

    private void customSubject(final int slot) {
        final EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setHint("Название урока");
        String cur = s.cfg.days[day][slot];
        if (cur != null) et.setText(cur);
        new AlertDialog.Builder(this)
                .setTitle("Свой урок")
                .setView(et)
                .setPositiveButton("Готово", (d, w) -> setLesson(slot, et.getText().toString().trim()))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void setLesson(int slot, String name) {
        s.cfg.days[day][slot] = name;
        changed();
        rebuild();
    }

    // ---------------------------------------------------------------- вкладка «Звонки»

    private void pageBells() {
        LinearLayout c = card();
        title(c, "Расписание звонков");
        for (int i = 0; i < Config.SLOTS; i++) {
            final int slot = i;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView num = text(String.valueOf(i + 1), 14, 0xFFFFFFFF, true);
            num.setGravity(Gravity.CENTER);
            num.setBackground(round(s.accent, 10));
            r.addView(num, new LinearLayout.LayoutParams(px(28), px(28)));
            View sp = new View(this);
            r.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
            r.addView(timeButton(s.cfg.start[i], t -> {
                s.cfg.start[slot] = t;
                changed();
                rebuild();
            }));
            TextView dash = text("—", 16, TXT2, false);
            dash.setPadding(px(10), 0, px(10), 0);
            r.addView(dash);
            r.addView(timeButton(s.cfg.end[i], t -> {
                s.cfg.end[slot] = t;
                changed();
                rebuild();
            }));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, px(4), 0, px(4));
            c.addView(r, lp);
        }
        hint(c, "Звонки одинаковые каждый день. Нажмите на время, чтобы изменить.");

        TextView reset = text("Вернуть звонки по умолчанию", 14, TXT, true);
        reset.setGravity(Gravity.CENTER);
        reset.setPadding(px(12), px(12), px(12), px(12));
        reset.setBackground(round(0xFF262A36, 14));
        reset.setOnClickListener(v -> {
            s.cfg.setBells(Config.defaultStarts(), Config.defaultEnds());
            changed();
            rebuild();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, px(6), 0, 0);
        page.addView(reset, lp);
    }

    private interface TimeSetter {
        void set(int minutes);
    }

    private TextView timeButton(final int minutes, final TimeSetter setter) {
        TextView v = text(Fmt.time(minutes), 17, TXT, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(px(14), px(9), px(14), px(9));
        v.setBackground(round(0xFF262A36, 12));
        v.setOnClickListener(x -> new TimePickerDialog(MainActivity.this,
                (view, h, m) -> setter.set(h * 60 + m), minutes / 60, minutes % 60, true).show());
        return v;
    }

    // ---------------------------------------------------------------- вкладка «Напоминания»

    private void pageReminders() {
        LinearLayout c = card();
        Switch sw = new Switch(this);
        sw.setText("Напоминать о следующем уроке");
        sw.setTextColor(TXT);
        sw.setTextSize(15);
        sw.setChecked(s.remind);
        sw.setOnCheckedChangeListener((b, checked) -> {
            s.remind = checked;
            if (checked && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            }
            changed();
        });
        c.addView(sw);
        hint(c, "Придёт уведомление «Скоро урок: Физкультура» перед началом.");

        c = card();
        title(c, "За сколько минут до урока");
        int[] mins = {1, 2, 3, 5, 10, 15};
        for (int r = 0; r < 2; r++) {
            LinearLayout row = hRow(c);
            for (int k = 0; k < 3; k++) {
                final int m = mins[r * 3 + k];
                addEqual(row, pill(m + " мин", s.remindMinutes == m, v -> {
                    s.remindMinutes = m;
                    changed();
                    rebuild();
                }));
            }
        }

        c = card();
        title(c, "Если уведомления не приходят");
        actionButton(c, "Проверить: показать тестовое уведомление", v -> {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                return;
            }
            ReminderScheduler.notifyLesson(this, "Физкультура", System.currentTimeMillis() + s.remindMinutes * 60000L);
        });
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                actionButton(c, "Разрешить точные напоминания", v -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
                    } catch (ActivityNotFoundException e) {
                        openAppSettings();
                    }
                });
            }
        }
        actionButton(c, "Настройки приложения (автозапуск, батарея)", v -> openAppSettings());
        hint(c, "На Xiaomi: «Автозапуск» — включить, «Экономия заряда» — «Нет ограничений». Тогда виджет и напоминания не засыпают.");
    }

    private void actionButton(LinearLayout parent, String label, View.OnClickListener l) {
        TextView v = text(label, 14, TXT, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(px(12), px(12), px(12), px(12));
        v.setBackground(round(0xFF262A36, 14));
        v.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, px(4), 0, px(4));
        parent.addView(v, lp);
    }

    private void openAppSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            toast("Откройте Настройки → Приложения → Следующий урок");
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == REQ_NOTIF && results.length > 0 && results[0] != PackageManager.PERMISSION_GRANTED) {
            s.remind = false;
            changed();
            toast("Без разрешения на уведомления напоминания не придут.");
            if (tab == 3) rebuild();
        }
    }

    /** SeekBar-слушатель с пустыми методами по умолчанию. */
    private abstract static class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar sb) {}
        @Override public void onStopTrackingTouch(SeekBar sb) {}
    }
}
