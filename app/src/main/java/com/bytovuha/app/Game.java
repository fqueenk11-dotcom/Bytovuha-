package com.bytovuha.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Правила игры: опыт, уровни, награды, достижения, серии. */
public final class Game {
    private Game() {}

    public static final String[] CATS = {"Здоровье", "Дом", "Работа", "Развитие", "Отдых"};
    public static final String[] STATS = {"Сила", "Выносливость", "Интеллект", "Дисциплина", "Забота"};
    public static final String[] STAT_DESC = {
            "Тренировки, упражнения, активность",
            "Прогулки, сон, восстановление",
            "Чтение, обучение, новые навыки",
            "Домашние дела, работа, выполнение планов",
            "Гигиена, уход за собой, забота о близких и питомцах"};
    public static final int[] STAT_ICONS = {R.drawable.ic_run, R.drawable.ic_moon, R.drawable.ic_star, R.drawable.ic_check, R.drawable.ic_heart};
    public static final String[] DIFF = {"Простое", "Обычное", "Сложное", "Особое"};
    public static final int[] XP = {10, 25, 50, 100};
    public static final String[] REP = {"Один раз", "Каждый день", "Каждую неделю"};

    /** Опыт, нужный чтобы перейти с уровня level на следующий. */
    public static long need(int level) { return 100 + 50L * (level - 1); }

    /** Суммарный опыт, с которого начинается уровень level. */
    public static long cum(int level) { long n = level - 1; return 100 * n + 25 * n * (n - 1); }

    public static int level(long xp) { int l = 1; while (cum(l + 1) <= xp) l++; return l; }

    public static long totalXp(Context c) { return Db.get(c).scalar("SELECT COALESCE(SUM(xp),0) FROM comp"); }

    public static long statPoints(Context c, int stat) {
        return Db.get(c).scalar("SELECT COALESCE(SUM(xp),0) FROM comp WHERE stat=?", "" + stat);
    }

    public static int streak(Context c) {
        Set<Long> days = new HashSet<>();
        for (String[] r : Db.get(c).rows("SELECT DISTINCT day FROM comp")) days.add(Long.parseLong(r[0]));
        long d = Util.today();
        if (!days.contains(d)) d--;
        int s = 0;
        while (days.contains(d)) { s++; d--; }
        return s;
    }

    // ---------- события и результат ----------
    public static final class Event {
        public final String title, text;
        public final int icon;
        public final boolean push;
        public Event(String title, String text, int icon, boolean push) {
            this.title = title; this.text = text; this.icon = icon; this.push = push;
        }
    }

    public static final class Result {
        public int xp, coins;
        public final List<Event> events = new ArrayList<>();
    }

    // ---------- достижения ----------
    public static final class Ach {
        public final String key, name, desc, item;
        public final int target, coins, icon;
        Ach(String key, String name, String desc, int target, int coins, String item, int icon) {
            this.key = key; this.name = name; this.desc = desc; this.target = target;
            this.coins = coins; this.item = item; this.icon = icon;
        }
    }

    public static final Ach[] ACH = {
            new Ach("first", "Первый шаг", "Выполни первое задание", 1, 20, "badge_first", R.drawable.ic_check),
            new Ach("q10", "Десяточка", "Выполни 10 заданий", 10, 50, "rare_crystal", R.drawable.ic_check),
            new Ach("q100", "Сотня", "Выполни 100 заданий", 100, 300, "badge_hundred", R.drawable.ic_badge),
            new Ach("lvl2", "Первый уровень", "Достигни 2 уровня", 2, 30, null, R.drawable.ic_star),
            new Ach("lvl10", "Десятый уровень", "Достигни 10 уровня", 10, 500, "acc_crown", R.drawable.ic_crown),
            new Ach("days7", "Семь дней активности", "Выполняй задания в 7 разных дней", 7, 100, "badge_streak", R.drawable.ic_flame),
            new Ach("home7", "Неделя уюта", "Домашние дела в 7 разных дней", 7, 100, "badge_home", R.drawable.ic_home),
            new Ach("act7", "Неделя движения", "Физическая активность в 7 разных дней", 7, 100, "badge_sport", R.drawable.ic_run),
            new Ach("feel30", "Дневник героя", "30 записей о самочувствии", 30, 150, "badge_diary", R.drawable.ic_mood),
            new Ach("water", "Водный баланс", "Выполни дневную цель по воде", 1, 30, null, R.drawable.ic_water)
    };

    public static long metric(Context c, String key) {
        Db db = Db.get(c);
        switch (key) {
            case "first": case "q10": case "q100":
                return db.scalar("SELECT COUNT(*) FROM comp");
            case "lvl2": case "lvl10":
                return level(totalXp(c));
            case "days7":
                return db.scalar("SELECT COUNT(DISTINCT day) FROM comp");
            case "home7":
                return db.scalar("SELECT COUNT(DISTINCT day) FROM comp WHERE cat=1");
            case "act7":
                return db.scalar("SELECT COUNT(*) FROM (SELECT day FROM comp WHERE cat=0 UNION SELECT day FROM health WHERE type='act')");
            case "feel30":
                return db.scalar("SELECT COUNT(*) FROM health WHERE type='feel'");
            case "water":
                return db.daySum("water", Util.today()) >= Prefs.geti(c, "water_goal", 2000) ? 1 : 0;
            default:
                return 0;
        }
    }

    public static List<Event> checkAch(Context c) {
        List<Event> out = new ArrayList<>();
        Db db = Db.get(c);
        for (Ach a : ACH) {
            if (db.hasAch(a.key)) continue;
            if (metric(c, a.key) >= a.target) {
                db.addAch(a.key);
                Prefs.addCoins(c, a.coins);
                String rt = a.coins + " монет";
                if (a.item != null && !db.owns(a.item)) {
                    db.give(a.item);
                    rt += " и предмет «" + Items.byId(a.item).name + "»";
                }
                out.add(new Event("Достижение: " + a.name, "Награда: " + rt, a.icon, false));
            }
        }
        return out;
    }

    private static String levelReward(Context c, int level) {
        Db db = Db.get(c);
        String id = Items.LEVEL_POOL[(level - 2) % Items.LEVEL_POOL.length];
        if (db.owns(id)) { Prefs.addCoins(c, 100); return "100 монет"; }
        db.give(id);
        return "предмет «" + Items.byId(id).name + "»";
    }

    /** Засчитывает выполнение. Возвращает null, если за это выполнение опыт уже был начислен. */
    public static Result complete(Context c, Quest q) {
        Db db = Db.get(c);
        SQLiteDatabase w = db.getWritableDatabase();
        long day = Util.today();
        Result r = new Result();
        w.beginTransaction();
        try {
            if (db.isDone(q, day)) return null;
            long before = totalXp(c);
            int lb = level(before);
            int xp = XP[q.diff];
            int coins = xp / 2;
            ContentValues v = new ContentValues();
            v.put("qid", q.id); v.put("title", q.title); v.put("cat", q.cat); v.put("stat", q.stat);
            v.put("xp", xp); v.put("coins", coins); v.put("day", day); v.put("ts", System.currentTimeMillis());
            w.insert("comp", null, v);
            if (q.rep == 0) w.execSQL("UPDATE quests SET done=1 WHERE id=?", new Object[]{q.id});
            Prefs.addCoins(c, coins);
            int la = level(before + xp);
            for (int l = lb + 1; l <= la; l++) {
                Prefs.addCoins(c, 50);
                String rew = levelReward(c, l);
                r.events.add(new Event("Уровень " + l, "Награда: " + rew + " и 50 монет", R.drawable.ic_star, true));
            }
            r.events.addAll(checkAch(c));
            r.xp = xp; r.coins = coins;
            w.setTransactionSuccessful();
        } finally {
            w.endTransaction();
        }
        return r;
    }
}
