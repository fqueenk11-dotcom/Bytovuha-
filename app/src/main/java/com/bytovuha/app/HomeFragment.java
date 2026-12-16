package com.bytovuha.app;

import android.app.Activity;
import android.content.Context;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class HomeFragment extends BaseFragment {
    @Override protected void build(Context c) {
        final Activity a = requireActivity();
        Db db = Db.get(c);
        long today = Util.today();
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String g = hr < 5 ? "Доброй ночи" : hr < 12 ? "Доброе утро" : hr < 18 ? "Добрый день" : "Добрый вечер";
        box.addView(Ui.tv(c, g + ",", 14, Ui.DIM, false));
        box.addView(Ui.tv(c, Prefs.gets(c, "name", "Герой"), 28, Ui.TEXT, true));

        // карточка персонажа
        long xp = Game.totalXp(c);
        int lvl = Game.level(xp);
        long cur = xp - Game.cum(lvl), nd = Game.need(lvl);
        LinearLayout card = Ui.card(c);
        LinearLayout top = Ui.hbox(c);
        ImageView av = new ImageView(c);
        av.setImageResource(Ui.AVATARS[Prefs.geti(c, "avatar", 0) % 4]);
        top.addView(av, Ui.lpm(c, 64, 64, 0, 0, 14, 0));
        LinearLayout col = Ui.vbox(c);
        col.addView(Ui.tv(c, "Уровень " + lvl, 20, Ui.GOLD, true));
        LinearLayout chips = Ui.hbox(c);
        chips.addView(Ui.chip(c, "Монеты: " + Prefs.coins(c), Ui.GOLD, false));
        chips.addView(Ui.chip(c, "Серия: " + Game.streak(c) + " дн.", Ui.BLUE, false), Ui.lpm(c, -2, -2, 6, 0, 0, 0));
        col.addView(chips, Ui.lpm(c, -2, -2, 0, 6, 0, 0));
        top.addView(col);
        card.addView(top);
        card.addView(Ui.bar(c, (int) nd, (int) cur), Ui.lpm(c, -1, 10, 0, 14, 0, 0));
        card.addView(Ui.tv(c, cur + " / " + nd + " XP до следующего уровня", 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));
        LinearLayout stats = Ui.hbox(c);
        for (int i = 0; i < 5; i++) {
            LinearLayout s = Ui.vbox(c);
            s.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            s.addView(Ui.tv(c, String.valueOf(Game.statPoints(c, i) / 100 + 1), 18, Ui.TEXT, true));
            TextView n = Ui.tv(c, Game.STATS[i], 10, Ui.DIM, false);
            n.setSingleLine(true);
            s.addView(n);
            stats.addView(s, new LinearLayout.LayoutParams(0, -2, 1));
        }
        card.addView(stats, Ui.lpm(c, -1, -2, 0, 12, 0, 0));
        Ui.add(box, card, 14, 10);

        // дневной прогресс
        long n = db.scalar("SELECT COUNT(*) FROM comp WHERE day=?", "" + today);
        long txp = db.scalar("SELECT COALESCE(SUM(xp),0) FROM comp WHERE day=?", "" + today);
        int goal = Prefs.geti(c, "goal", 3);
        LinearLayout dc = Ui.card(c);
        dc.addView(Ui.tv(c, "Сегодня", 16, Ui.TEXT, true));
        dc.addView(Ui.bar(c, goal, (int) n), Ui.lpm(c, -1, 10, 0, 10, 0, 0));
        dc.addView(Ui.tv(c, "Выполнено: " + n + " из " + goal + " · получено " + txp + " XP", 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));
        Ui.add(box, dc, 0, 10);

        // кнопки
        LinearLayout row = Ui.hbox(c);
        row.addView(Ui.btn(c, "Быстрое задание", v -> QuestUi.editDialog(a, null, true, this::refresh)), Ui.w(c, 0, 4));
        row.addView(Ui.ghost(c, "Случайный квест", v -> QuestUi.randomDialog(a, this::refresh)), Ui.w(c, 4, 0));
        Ui.add(box, row, 0, 12);

        // ближайшие задания
        box.addView(Ui.tv(c, "Ближайшие задания", 16, Ui.TEXT, true));
        List<Quest> open = new ArrayList<>();
        for (Quest q : db.quests()) if (!db.isDone(q, today)) open.add(q);
        Collections.sort(open, (x, y) -> {
            long dx = x.due > 0 ? x.due : Long.MAX_VALUE, dy = y.due > 0 ? y.due : Long.MAX_VALUE;
            return Long.compare(dx, dy);
        });
        if (open.isEmpty()) {
            box.addView(Ui.tv(c, "Все задания выполнены. Создай новое или попробуй случайный квест.", 13, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 6, 0, 0));
        }
        for (int i = 0; i < Math.min(4, open.size()); i++) Ui.add(box, QuestUi.miniRow(a, open.get(i), this::refresh), 8, 0);
    }
}
