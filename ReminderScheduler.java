package ru.schoolwidget;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import ru.schoolwidget.core.Fmt;
import ru.schoolwidget.core.Reminders;

/** Напоминания «Скоро урок». Всегда ставится один будильник — на ближайший урок. */
final class ReminderScheduler {
    private ReminderScheduler() {}

    static final String ACTION = "ru.schoolwidget.REMIND";
    private static final String CHANNEL = "lessons";

    static void rearm(Context context) {
        Context app = context.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pending(app, new Intent(app, ReminderReceiver.class).setAction(ACTION)));

        Store.Settings s = Store.load(app);
        if (!s.remind) return;
        long now = System.currentTimeMillis();
        Reminders.Next n = Reminders.next(s.cfg, s.remindMinutes, now, Store.lastReminderKey(app));
        if (n == null) return;

        Intent i = new Intent(app, ReminderReceiver.class).setAction(ACTION)
                .putExtra("key", n.key)
                .putExtra("name", n.lesson.name)
                .putExtra("startAt", n.triggerAt + s.remindMinutes * 60000L);
        PendingIntent pi = pending(app, i);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.triggerAt, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.triggerAt, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.triggerAt, pi);
        }
    }

    private static PendingIntent pending(Context app, Intent i) {
        return PendingIntent.getBroadcast(app, 2002, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Показать уведомление об уроке. startAt — когда урок начнётся (мс). */
    static void notifyLesson(Context context, String name, long startAt) {
        Context app = context.getApplicationContext();
        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        long left = (startAt - System.currentTimeMillis() + 59999L) / 60000L;
        if (left < -10) return;   // сильно опоздали (телефон спал) — не беспокоим
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Напоминания об уроках", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Скоро начнётся урок");
            nm.createNotificationChannel(ch);
        }
        String text;
        if (left <= 0) text = "Урок уже начался";
        else text = "Начало через " + Fmt.duration((int) left);

        Intent open = new Intent(app, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(app, 3003, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Скоро урок: " + name)
                .setContentText(text)
                .setContentIntent(content)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setTimeoutAfter(15 * 60000L);
        nm.notify(7001, b.build());
    }
}
