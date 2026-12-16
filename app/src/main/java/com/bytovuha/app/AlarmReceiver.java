package com.bytovuha.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String type = i.getStringExtra("type");
        long qid = i.getLongExtra("qid", 0);
        if (type == null) return;
        Notifier.createChannels(c);
        Db db = Db.get(c);
        switch (type) {
            case "morning":
                if (Prefs.getb(c, "n_morning", true)) {
                    Notifier.show(c, "morning", 2001, "Bytovuha: новый день", "Выбери квест на сегодня — хоть самый маленький.");
                    Notifier.schedule(c, "morning", 0);
                }
                break;
            case "evening":
                if (Prefs.getb(c, "n_evening", true)) {
                    long n = db.scalar("SELECT COUNT(*) FROM comp WHERE day=?", "" + Util.today());
                    long xp = db.scalar("SELECT COALESCE(SUM(xp),0) FROM comp WHERE day=?", "" + Util.today());
                    Notifier.show(c, "evening", 2002, "Итоги дня",
                            n > 0 ? "Выполнено заданий: " + n + ", опыт: +" + xp + ". Отличная работа!"
                                    : "Сегодня без заданий — и это нормально. Завтра новый день.");
                    Notifier.schedule(c, "evening", 0);
                }
                break;
            case "water":
                if (Prefs.getb(c, "n_water", false)) {
                    Notifier.show(c, "water", 2003, "Время воды", "Выпей стакан воды и отметь его в разделе «Здоровье».");
                    Notifier.schedule(c, "water", 0);
                }
                break;
            case "habit":
                if (Prefs.getb(c, "n_habit", false)) {
                    Notifier.show(c, "habit", 2004, "Привычки", "Загляни в ежедневные квесты — есть что отметить.");
                    Notifier.schedule(c, "habit", 0);
                }
                break;
            default: {
                Quest q = db.quest(qid);
                if (q != null && Prefs.getb(c, "n_quest", true) && !db.isDone(q, Util.today())) {
                    Notifier.show(c, "quest", 3000 + (int) qid, "Задание: " + q.title, "Награда: " + q.xp() + " XP");
                }
                if (q != null && q.rep > 0) Notifier.schedule(c, "quest", qid);
            }
        }
    }
}
