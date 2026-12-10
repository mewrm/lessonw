package ru.schoolwidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ReminderScheduler.ACTION.equals(intent.getAction())) return;
        Store.Settings s = Store.load(context);
        long key = intent.getLongExtra("key", -1L);
        if (s.remind && key != -1L) {
            Store.setLastReminderKey(context, key);
            String name = intent.getStringExtra("name");
            long startAt = intent.getLongExtra("startAt", System.currentTimeMillis());
            ReminderScheduler.notifyLesson(context, name == null ? "урок" : name, startAt);
        }
        ReminderScheduler.rearm(context);   // поставить следующее
    }
}
