package com.stoicdawn.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.time.LocalTime;
import java.time.ZonedDateTime;

public final class AlarmReceiver extends BroadcastReceiver {
    private static final String FIRE = "com.stoicdawn.alarm.FIRE";
    private static final String TEST = "com.stoicdawn.alarm.TEST";

    static SharedPreferences prefs(Context context) {
        return context.createDeviceProtectedStorageContext().getSharedPreferences("alarm", Context.MODE_PRIVATE);
    }

    static AlarmManager manager(Context context) {
        return context.getSystemService(AlarmManager.class);
    }

    static PendingIntent openApp(Context context) {
        return PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent operation(Context context, String action) {
        return PendingIntent.getBroadcast(context, 0,
                new Intent(context, AlarmReceiver.class).setAction(action), PendingIntent.FLAG_IMMUTABLE);
    }

    static long nextTime(int hour, int minute) {
        ZonedDateTime now = ZonedDateTime.now();
        LocalTime selected = LocalTime.of(hour, minute);
        ZonedDateTime alarm = now.toLocalDate().atTime(selected).atZone(now.getZone());
        if (!alarm.isAfter(now)) {
            alarm = now.toLocalDate().plusDays(1).atTime(selected).atZone(now.getZone());
        }
        return alarm.toInstant().toEpochMilli();
    }

    static void schedule(Context context, int hour, int minute) {
        set(context, nextTime(hour, minute), FIRE);
    }

    static void test(Context context) {
        set(context, System.currentTimeMillis() + 10000, TEST);
    }

    static void cancel(Context context) {
        manager(context).cancel(operation(context, FIRE));
    }

    private static void set(Context context, long time, String action) {
        manager(context).setAlarmClock(new AlarmManager.AlarmClockInfo(time, openApp(context)),
                operation(context, action));
    }

    @Override public void onReceive(Context context, Intent intent) {
        SharedPreferences state = prefs(context);
        String action = intent.getAction();
        if (TEST.equals(action)) {
            ring(context, true);
            return;
        }
        if (!state.getBoolean("enabled", false)) return;

        if (FIRE.equals(action)) {
            ring(context, false);
            if (!state.getBoolean("daily", true)) {
                state.edit().putBoolean("enabled", false).commit();
                return;
            }
        }
        try {
            schedule(context, state.getInt("hour", 7), state.getInt("minute", 0));
        } catch (SecurityException ignored) {
            // On Android 12 the user can revoke exact alarm access in Settings.
        }
    }

    private void ring(Context context, boolean test) {
        context.startForegroundService(new Intent(context, RingService.class)
                .putExtra(RingService.EXTRA_TEST, test));
    }
}
