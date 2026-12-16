package com.bytovuha.app;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import java.util.List;

public class StatsFragment extends BaseFragment {
    private static int range = 7;

    @Override protected void build(Context c) {
        Db db = Db.get(c);
        box.addView(Ui.tv(c, "Статистика", 26, Ui.TEXT, true));

        long total = db.scalar("SELECT COUNT(*) FROM comp");
        long xp = Game.totalXp(c);
        int lvl = Game.level(xp);
        long days = db.scalar("SELECT COUNT(DISTINCT day) FROM comp");
        String[][] tiles = {
                {"Заданий выполнено", String.valueOf(total)},
                {"Получено опыта", xp + " XP"},
                {"Текущий уровень", String.valueOf(lvl)},
                {"Дней активности", String.valueOf(days)},
                {"Текущая серия", Game.streak(c) + " дн."},
                {"Монеты", String.valueOf(Prefs.coins(c))}};
        for (int r = 0; r < 3; r++) {
            LinearLayout row = Ui.hbox(c);
            for (int k = 0; k < 2; k++) {
                String[] t = tiles[r * 2 + k];
                LinearLayout card = Ui.card(c);
                card.addView(Ui.tv(c, t[1], 20, Ui.GOLD, true));
                card.addView(Ui.tv(c, t[0], 12, Ui.DIM, false));
                row.addView(card, Ui.w(c, k == 0 ? 0 : 5, k == 0 ? 5 : 0));
            }
            Ui.add(box, row, r == 0 ? 10 : 0, 8);
        }

        List<String[]> top = db.rows("SELECT cat,COUNT(*) c FROM comp GROUP BY cat ORDER BY c DESC LIMIT 1");
        LinearLayout best = Ui.card(c);
        best.addView(Ui.tv(c, "Самая активная категория", 12, Ui.DIM, false));
        best.addView(Ui.tv(c, top.isEmpty() ? "пока нет данных" : Game.CATS[Integer.parseInt(top.get(0)[0])] + " · заданий: " + top.get(0)[1], 17, Ui.TEXT, true));
        Ui.add(box, best, 0, 10);

        LinearLayout rr = Ui.hbox(c);
        Button w = range == 7 ? Ui.btn(c, "Неделя", v -> { range = 7; refresh(); }) : Ui.ghost(c, "Неделя", v -> { range = 7; refresh(); });
        Button m = range == 30 ? Ui.btn(c, "Месяц", v -> { range = 30; refresh(); }) : Ui.ghost(c, "Месяц", v -> { range = 30; refresh(); });
        rr.addView(w, Ui.w(c, 0, 4));
        rr.addView(m, Ui.w(c, 4, 0));
        Ui.add(box, rr, 0, 10);

        LinearLayout c1 = Ui.card(c);
        c1.addView(Ui.tv(c, "Опыт по дням", 16, Ui.TEXT, true));
        ChartView x1 = new ChartView(c);
        x1.set(db.compSeries(range, true), Util.labels(range), false, Ui.PURPLE);
        c1.addView(x1, Ui.lpm(c, -1, -2, 0, 6, 0, 0));
        Ui.add(box, c1, 0, 10);

        LinearLayout c2 = Ui.card(c);
        c2.addView(Ui.tv(c, "Выполненные задания по дням", 16, Ui.TEXT, true));
        ChartView x2 = new ChartView(c);
        x2.set(db.compSeries(range, false), Util.labels(range), false, Ui.BLUE);
        c2.addView(x2, Ui.lpm(c, -1, -2, 0, 6, 0, 0));
        Ui.add(box, c2, 0, 10);

        LinearLayout c3 = Ui.card(c);
        c3.addView(Ui.tv(c, "Прогресс характеристик", 16, Ui.TEXT, true));
        for (int i = 0; i < 5; i++) {
            long pts = Game.statPoints(c, i);
            c3.addView(Ui.tv(c, Game.STATS[i] + " · ур. " + (pts / 100 + 1) + " · " + pts + " очков", 13, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 10, 0, 4));
            c3.addView(Ui.bar(c, 100, (int) (pts % 100)));
        }
        Ui.add(box, c3, 0, 10);

        LinearLayout c4 = Ui.card(c);
        c4.addView(Ui.tv(c, "Задания по категориям", 16, Ui.TEXT, true));
        long mx = Math.max(1, db.scalar("SELECT COALESCE(MAX(n),0) FROM (SELECT COUNT(*) n FROM comp GROUP BY cat)"));
        for (int i = 0; i < 5; i++) {
            long n = db.scalar("SELECT COUNT(*) FROM comp WHERE cat=?", "" + i);
            c4.addView(Ui.tv(c, Game.CATS[i] + ": " + n, 13, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 10, 0, 4));
            c4.addView(Ui.bar(c, (int) mx, (int) n));
        }
        Ui.add(box, c4, 0, 10);

        LinearLayout c5 = Ui.card(c);
        c5.addView(Ui.tv(c, "История опыта", 16, Ui.TEXT, true));
        List<String[]> h = db.recentComp(20, -1);
        if (h.isEmpty()) c5.addView(Ui.tv(c, "Пока пусто — выполни первое задание.", 13, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 6, 0, 0));
        for (String[] r : h) {
            LinearLayout row = Ui.hbox(c);
            row.addView(Ui.tv(c, r[0] + "  " + r[1], 13, Ui.TEXT, false), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(Ui.tv(c, "+" + r[2] + " XP", 13, Ui.GOOD, true));
            c5.addView(row, Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        }
        Ui.add(box, c5, 0, 10);
    }
}
