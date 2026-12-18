package com.example.alarmclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.util.Calendar;

/** Talks to AlarmManager. Uses setAlarmClock so alarms fire exactly, even in Doze. */
public final class AlarmScheduler {
    public static final String EXTRA_ID = "alarm_id";
    public static final String EXTRA_SNOOZE = "snooze";
    public static final int SNOOZE_MINUTES = 10;
    private static final int SNOOZE_OFFSET = 1_000_000;

    private AlarmScheduler() {}

    /** Calendar.DAY_OF_WEEK -> our index (Mon=0..Sun=6). */
    static int dayIndex(int calendarDay) { return (calendarDay + 5) % 7; }

    public static long nextTrigger(Alarm a, long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, a.hour);
        c.set(Calendar.MINUTE, a.minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 8; i++) {
            if (c.getTimeInMillis() > now
                    && (a.days == 0 || a.hasDay(dayIndex(c.get(Calendar.DAY_OF_WEEK))))) {
                return c.getTimeInMillis();
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return c.getTimeInMillis();
    }

    private static PendingIntent ringIntent(Context ctx, int id, boolean snooze) {
        Intent i = new Intent(ctx, AlarmActivity.class)
                .setData(Uri.parse("alarm://" + (snooze ? "snooze/" : "") + id))
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_SNOOZE, snooze)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
        return PendingIntent.getActivity(ctx, snooze ? SNOOZE_OFFSET + id : id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent showIntent(Context ctx) {
        Intent i = new Intent(ctx, MainActivity.class);
        return PendingIntent.getActivity(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void setAt(Context ctx, long when, PendingIntent op) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, showIntent(ctx)), op);
    }

    /** (Re)schedules an alarm, or cancels it if disabled. Returns trigger time or -1. */
    public static long schedule(Context ctx, Alarm a) {
        cancel(ctx, a.id);
        if (!a.enabled) return -1;
        long when = nextTrigger(a, System.currentTimeMillis());
        setAt(ctx, when, ringIntent(ctx, a.id, false));
        return when;
    }

    public static void snooze(Context ctx, int id) {
        long when = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L;
        setAt(ctx, when, ringIntent(ctx, id, true));
    }

    public static void cancelSnooze(Context ctx, int id) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.cancel(ringIntent(ctx, id, true));
    }

    public static void cancel(Context ctx, int id) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.cancel(ringIntent(ctx, id, false));
        cancelSnooze(ctx, id);
    }

    public static void rescheduleAll(Context ctx) {
        for (Alarm a : AlarmStore.load(ctx)) schedule(ctx, a);
    }

    public static String untilText(long when) {
        long mins = Math.max(1, (when - System.currentTimeMillis() + 59_999) / 60_000);
        long d = mins / 1440, h = (mins % 1440) / 60, m = mins % 60;
        StringBuilder sb = new StringBuilder("Alarm in ");
        if (d > 0) sb.append(d).append(d == 1 ? " day " : " days ");
        if (h > 0) sb.append(h).append(h == 1 ? " hour " : " hours ");
        if (m > 0 || (d == 0 && h == 0)) sb.append(m).append(m == 1 ? " minute" : " minutes");
        return sb.toString().trim();
    }
}
