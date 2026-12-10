package ru.schoolwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;

import ru.schoolwidget.core.Config;
import ru.schoolwidget.core.Engine;

public class WidgetProvider extends AppWidgetProvider {
    static final String ACTION_REFRESH = "ru.schoolwidget.REFRESH";

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String a = intent == null ? null : intent.getAction();
        if (a == null) return;
        switch (a) {
            case ACTION_REFRESH:
                refreshAll(context);      // плановое обновление раз в минуту — напоминания трогать не нужно
                break;
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case Intent.ACTION_DATE_CHANGED:
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
                refreshAll(context);
                ReminderScheduler.rearm(context);
                break;
            default:
                break;
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refreshAll(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle newOptions) {
        refreshAll(context);
    }

    @Override
    public void onDisabled(Context context) {
        cancelAlarm(context.getApplicationContext());
    }

    /** Перерисовать все виджеты и поставить будильник на следующее обновление. */
    static void refreshAll(Context context) {
        Context app = context.getApplicationContext();
        AppWidgetManager m = AppWidgetManager.getInstance(app);
        int[] ids = m.getAppWidgetIds(new ComponentName(app, WidgetProvider.class));
        if (ids == null || ids.length == 0) {
            cancelAlarm(app);
            return;
        }
        Store.Settings s = Store.load(app);
        long now = System.currentTimeMillis();
        for (int id : ids) {
            int[] size = sizeOf(app, m, id);
            try {
                m.updateAppWidget(id, Renderer.build(app, s, size[0], size[1], now));
            } catch (RuntimeException e) {
                // один сбойный виджет не должен ронять остальные
            }
        }
        scheduleNext(app, s.cfg, now);
    }

    private static int[] sizeOf(Context ctx, AppWidgetManager m, int id) {
        Bundle o = m.getAppWidgetOptions(id);
        boolean land = ctx.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int w = land ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int h = land ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (w <= 0) w = 250;
        if (h <= 0) h = 110;
        return new int[]{w, h};
    }

    private static PendingIntent pending(Context app) {
        Intent i = new Intent(app, WidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(app, 1001, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void scheduleNext(Context app, Config cfg, long now) {
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long at = now + Engine.secondsToRefresh(cfg, now) * 1000L;
        // RTC (без пробуждения): экран выключен — телефон не будим, при включении виджет обновится сразу
        am.setAndAllowWhileIdle(AlarmManager.RTC, at, pending(app));
    }

    private static void cancelAlarm(Context app) {
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(app));
    }
}
