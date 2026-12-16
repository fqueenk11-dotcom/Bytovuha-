package com.bytovuha.app;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.Calendar;

/** Локальные уведомления. Напоминания ставятся неточными будильниками — это не требует особых разрешений. */
public final class Notifier {
    private Notifier() {}

    public static void createChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        String[][] ch = {{"quest", "Напоминания о заданиях"}, {"water", "Напоминания о воде"},
                {"habit", "Напоминания о привычках"}, {"morning", "Утренние квесты"},
                {"evening", "Вечерний итог"}, {"reward", "Награды"}};
        for (String[] x : ch) nm.createNotificationChannel(new NotificationChannel(x[0], x[1], NotificationManager.IMPORTANCE_DEFAULT));
    }

    public static void show(Context c, String channel, int id, String title, String text) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_star)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(pi)
                .setColor(Ui.PURPLE)
                .setAutoCancel(true)
                .build();
        c.getSystemService(NotificationManager.class).notify(id, n);
    }

    private static PendingIntent pi(Context c, int req, String type, long qid) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("type", type);
        i.putExtra("qid", qid);
        return PendingIntent.getBroadcast(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static long nextAt(int minuteOfDay) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60);
        cal.set(Calendar.MINUTE, minuteOfDay % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1);
        return cal.getTimeInMillis();
    }

    private static long nextWater(Context c) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, Prefs.geti(c, "water_int", 2));
        int h = cal.get(Calendar.HOUR_OF_DAY);
        if (h >= 22 || h < 9) {
            cal.set(Calendar.HOUR_OF_DAY, 9);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            if (cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }

    private static int req(String type, long qid) {
        switch (type) {
            case "morning": return 1;
            case "evening": return 2;
            case "water": return 3;
            case "habit": return 4;
            default: return (int) (1000 + qid);
        }
    }

    /** Ставит следующее срабатывание уведомления данного типа. */
    public static void schedule(Context c, String type, long qid) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        long at;
        switch (type) {
            case "morning": at = nextAt(Prefs.geti(c, "t_morning", 540)); break;
            case "evening": at = nextAt(Prefs.geti(c, "t_evening", 1260)); break;
            case "habit": at = nextAt(Prefs.geti(c, "t_habit", 1080)); break;
            case "water": at = nextWater(c); break;
            default: {
                Quest q = Db.get(c).quest(qid);
                if (q == null || q.remind < 0) return;
                if (q.rep == 0 && q.done == 1) return;
                at = nextAt(q.remind);
                if (q.due > 0 && Util.dayOf(at) > q.due) return;
            }
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, req(type, qid), type, qid));
    }

    public static void cancel(Context c, String type, long qid) {
        c.getSystemService(AlarmManager.class).cancel(pi(c, req(type, qid), type, qid));
    }

    public static void cancelQuest(Context c, long qid) { cancel(c, "quest", qid); }

    public static void rescheduleAll(Context c) {
        String[][] t = {{"morning", "n_morning", "1"}, {"evening", "n_evening", "1"}, {"water", "n_water", "0"}, {"habit", "n_habit", "0"}};
        for (String[] x : t) {
            cancel(c, x[0], 0);
            if (Prefs.getb(c, x[1], x[2].equals("1"))) schedule(c, x[0], 0);
        }
        boolean qOn = Prefs.getb(c, "n_quest", true);
        for (Quest q : Db.get(c).quests()) {
            cancelQuest(c, q.id);
            if (qOn && q.remind >= 0) schedule(c, "quest", q.id);
        }
    }
}
