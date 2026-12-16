package com.bytovuha.app;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QuestsFragment extends BaseFragment {
    private static int filter = -1;

    @Override protected void build(Context c) {
        final Activity a = requireActivity();
        Db db = Db.get(c);
        long today = Util.today();
        box.addView(Ui.tv(c, "Квесты", 26, Ui.TEXT, true));

        LinearLayout r1 = Ui.hbox(c);
        r1.addView(Ui.btn(c, "Новый квест", v -> QuestUi.editDialog(a, null, false, this::refresh)), Ui.w(c, 0, 4));
        r1.addView(Ui.ghost(c, "Случайный квест", v -> QuestUi.randomDialog(a, this::refresh)), Ui.w(c, 4, 0));
        Ui.add(box, r1, 10, 8);
        Ui.add(box, Ui.ghost(c, "Библиотека готовых заданий", v -> QuestUi.libraryDialog(a, filter, this::refresh)), 0, 10);

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.hbox(c);
        for (int i = -1; i < 5; i++) {
            final int f = i;
            int col = i < 0 ? Ui.PURPLE : Ui.CAT_COLORS[i];
            TextView ch = Ui.chip(c, i < 0 ? "Все" : Game.CATS[i], col, filter == i);
            ch.setOnClickListener((View v) -> { filter = f; refresh(); });
            chips.addView(ch, Ui.lpm(c, -2, -2, 0, 0, 8, 0));
        }
        hs.addView(chips);
        Ui.add(box, hs, 0, 6);

        String[] sec = {"Ежедневные", "Еженедельные", "Разовые и с дедлайном"};
        int[] reps = {1, 2, 0};
        boolean any = false;
        List<Quest> all = db.quests();
        for (int s = 0; s < 3; s++) {
            List<Quest> act = new ArrayList<>(), dn = new ArrayList<>();
            for (Quest q : all) {
                if (q.rep != reps[s]) continue;
                if (filter >= 0 && q.cat != filter) continue;
                if (db.isDone(q, today)) {
                    if (q.rep > 0 || db.scalar("SELECT COUNT(*) FROM comp WHERE qid=? AND day=?", "" + q.id, "" + today) > 0) dn.add(q);
                } else act.add(q);
            }
            if (act.isEmpty() && dn.isEmpty()) continue;
            any = true;
            Collections.sort(act, (x, y) -> Long.compare(x.due > 0 ? x.due : Long.MAX_VALUE, y.due > 0 ? y.due : Long.MAX_VALUE));
            box.addView(Ui.tv(c, sec[s], 16, Ui.TEXT, true), Ui.lpm(c, -2, -2, 0, 10, 0, 4));
            for (Quest q : act) Ui.add(box, QuestUi.card(a, q, false, this::refresh), 4, 4);
            for (Quest q : dn) Ui.add(box, QuestUi.card(a, q, true, this::refresh), 4, 4);
        }
        if (!any) {
            box.addView(Ui.tv(c, "Здесь пока пусто. Создай свой квест, добавь готовый из библиотеки или попробуй случайный.", 14, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 16, 0, 0));
        }
    }
}
