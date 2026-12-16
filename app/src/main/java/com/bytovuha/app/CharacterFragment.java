package com.bytovuha.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class CharacterFragment extends BaseFragment {
    private static int tab = 0;
    private Activity a;
    private Context c;

    @Override protected void build(Context ctx) {
        c = ctx;
        a = requireActivity();
        Db db = Db.get(c);

        LinearLayout head = Ui.hbox(c);
        head.addView(Ui.tv(c, "Персонаж", 26, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ui.ghost(c, "Настройки", v -> startActivity(new Intent(a, SetupActivity.class))));
        box.addView(head);

        long xp = Game.totalXp(c);
        int lvl = Game.level(xp);
        LinearLayout card = Ui.card(c);
        LinearLayout top = Ui.hbox(c);
        ImageView av = new ImageView(c);
        av.setImageResource(Ui.AVATARS[Prefs.geti(c, "avatar", 0) % 4]);
        top.addView(av, Ui.lpm(c, 72, 72, 0, 0, 14, 0));
        LinearLayout col = Ui.vbox(c);
        col.addView(Ui.tv(c, Prefs.gets(c, "name", "Герой"), 20, Ui.TEXT, true));
        col.addView(Ui.tv(c, "Уровень " + lvl + " · " + xp + " XP", 13, Ui.GOLD, false));
        col.addView(Ui.tv(c, "Монеты: " + Prefs.coins(c), 13, Ui.DIM, false));
        top.addView(col);
        card.addView(top);
        // надетые предметы
        Map<String, int[]> inv = db.inv();
        LinearLayout worn = Ui.hbox(c);
        int cnt = 0;
        for (Items.Item it : Items.ALL) {
            int[] st = inv.get(it.id);
            if (it.wearable() && st != null && st[1] == 1) {
                LinearLayout cell = Ui.vbox(c);
                cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                cell.addView(Ui.icon(c, it.icon, Items.RCOL[it.rarity], 32));
                TextView n = Ui.tv(c, it.name, 10, Ui.DIM, false);
                n.setGravity(android.view.Gravity.CENTER);
                n.setMaxLines(2);
                cell.addView(n);
                worn.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
                cnt++;
            }
        }
        if (cnt == 0) card.addView(Ui.tv(c, "Ничего не надето. Предметы можно надеть во вкладке «Инвентарь».", 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 10, 0, 0));
        else card.addView(worn, Ui.lpm(c, -1, -2, 0, 10, 0, 0));
        Ui.add(box, card, 10, 10);

        String[] tn = {"Статы", "Инвентарь", "Комната", "Награды"};
        LinearLayout tabs = Ui.hbox(c);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            Button b = tab == i ? Ui.btn(c, tn[i], v -> { tab = k; refresh(); }) : Ui.ghost(c, tn[i], v -> { tab = k; refresh(); });
            tabs.addView(Ui.small(b), Ui.w(c, i == 0 ? 0 : 3, 0));
        }
        Ui.add(box, tabs, 0, 10);

        switch (tab) {
            case 0: statsTab(); break;
            case 1: invTab(inv); break;
            case 2: roomTab(inv); break;
            default: achTab(db); break;
        }
    }

    private void statsTab() {
        for (int i = 0; i < 5; i++) {
            final int s = i;
            long pts = Game.statPoints(c, i);
            LinearLayout card = Ui.card(c);
            LinearLayout h = Ui.hbox(c);
            h.addView(Ui.icon(c, Game.STAT_ICONS[i], Ui.PURPLE, 24), Ui.lpm(c, -2, -2, 0, 0, 10, 0));
            h.addView(Ui.tv(c, Game.STATS[i], 17, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
            h.addView(Ui.tv(c, "Ур. " + (pts / 100 + 1), 15, Ui.GOLD, true));
            card.addView(h);
            card.addView(Ui.bar(c, 100, (int) (pts % 100)), Ui.lpm(c, -1, 10, 0, 8, 0, 0));
            card.addView(Ui.tv(c, Game.STAT_DESC[i] + " · " + pts + " очков", 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));
            card.setOnClickListener(v -> statDialog(s));
            Ui.add(box, card, 0, 8);
        }
        box.addView(Ui.tv(c, "Характеристики — часть игры и не используются для медицинской оценки. Нажми на карточку, чтобы увидеть прогресс.", 11, Ui.DIM, false));
    }

    private void statDialog(int s) {
        Db db = Db.get(c);
        long pts = Game.statPoints(c, s);
        long n = db.scalar("SELECT COUNT(*) FROM comp WHERE stat=?", "" + s);
        StringBuilder sb = new StringBuilder();
        sb.append("Уровень ").append(pts / 100 + 1).append(" · ").append(pts).append(" очков\nДо следующего уровня: ")
                .append(100 - pts % 100).append("\nВыполнено заданий: ").append(n).append("\n\nПоследние выполнения:\n");
        List<String[]> r = db.recentComp(8, s);
        if (r.isEmpty()) sb.append("пока нет");
        for (String[] x : r) sb.append(x[0]).append(" — ").append(x[1]).append(" (+").append(x[2]).append(")\n");
        new MaterialAlertDialogBuilder(a).setTitle(Game.STATS[s]).setMessage(sb.toString()).setPositiveButton("Закрыть", null).show();
    }

    private void invTab(Map<String, int[]> inv) {
        boolean any = false;
        for (int type = 0; type < 4; type++) {
            List<Items.Item> list = new ArrayList<>();
            for (Items.Item it : Items.ALL) if (it.type == type && inv.containsKey(it.id)) list.add(it);
            if (list.isEmpty()) continue;
            any = true;
            box.addView(Ui.tv(c, Items.TYPES[type], 15, Ui.TEXT, true), Ui.lpm(c, -2, -2, 0, 6, 0, 4));
            for (Items.Item it : list) {
                LinearLayout row = Ui.hbox(c);
                row.setBackgroundResource(R.drawable.bg_card);
                int p = Ui.dp(c, 12);
                row.setPadding(p, p, p, p);
                row.addView(Ui.icon(c, it.icon, Items.RCOL[it.rarity], 30), Ui.lpm(c, -2, -2, 0, 0, 12, 0));
                LinearLayout t = Ui.vbox(c);
                t.addView(Ui.tv(c, it.name, 15, Ui.TEXT, true));
                t.addView(Ui.tv(c, Items.RARITY[it.rarity], 12, Items.RCOL[it.rarity], false));
                row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
                if (it.wearable()) {
                    boolean on = inv.get(it.id)[1] == 1;
                    row.addView(Ui.small(on ? Ui.btn(c, "Снять", v -> { Items.toggleEquip(c, it); refresh(); })
                            : Ui.ghost(c, "Надеть", v -> { Items.toggleEquip(c, it); refresh(); })));
                } else {
                    row.addView(Ui.tv(c, "В коллекции", 12, Ui.DIM, false));
                }
                Ui.add(box, row, 0, 6);
            }
        }
        if (!any) box.addView(Ui.tv(c, "Инвентарь пуст. Предметы выдаются за уровни и достижения.", 14, Ui.DIM, false));
    }

    private void roomTab(Map<String, int[]> inv) {
        List<Items.Item> placed = new ArrayList<>(), shop = new ArrayList<>();
        int roomTotal = 0;
        for (Items.Item it : Items.ALL) {
            if (it.roomItem()) {
                roomTotal++;
                if (inv.containsKey(it.id)) placed.add(it);
            }
            if (it.price > 0 && !inv.containsKey(it.id)) shop.add(it);
        }
        Collections.sort(shop, (x, y) -> Integer.compare(x.price, y.price));

        LinearLayout room = Ui.card(c);
        room.addView(Ui.tv(c, "Моя комната", 17, Ui.TEXT, true));
        room.addView(Ui.tv(c, "Уют: " + (placed.size() * 100 / Math.max(1, roomTotal)) + "% · Монеты: " + Prefs.coins(c), 12, Ui.GOLD, false), Ui.lpm(c, -2, -2, 0, 2, 0, 8));
        room.addView(Ui.bar(c, Math.max(1, roomTotal), placed.size()));
        if (placed.isEmpty()) {
            room.addView(Ui.tv(c, "Комната пока пустая. Выполняй задания, копи монеты и покупай мебель ниже.", 13, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 10, 0, 0));
        } else {
            LinearLayout rowL = null;
            for (int i = 0; i < placed.size(); i++) {
                if (i % 4 == 0) {
                    rowL = Ui.hbox(c);
                    room.addView(rowL, Ui.lpm(c, -1, -2, 0, 10, 0, 0));
                }
                Items.Item it = placed.get(i);
                LinearLayout cell = Ui.vbox(c);
                cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                cell.addView(Ui.icon(c, it.icon, Items.RCOL[it.rarity], 34));
                TextView n = Ui.tv(c, it.name, 10, Ui.DIM, false);
                n.setGravity(android.view.Gravity.CENTER);
                n.setMaxLines(2);
                cell.addView(n);
                rowL.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
            }
            // выравниваем последнюю строку
            int rest = (4 - placed.size() % 4) % 4;
            for (int i = 0; i < rest && rowL != null; i++) rowL.addView(new android.view.View(c), new LinearLayout.LayoutParams(0, 1, 1));
        }
        Ui.add(box, room, 0, 10);

        box.addView(Ui.tv(c, "Магазин (за игровые монеты)", 16, Ui.TEXT, true), Ui.lpm(c, -2, -2, 0, 4, 0, 6));
        if (shop.isEmpty()) box.addView(Ui.tv(c, "Всё куплено!", 14, Ui.DIM, false));
        for (Items.Item it : shop) {
            LinearLayout row = Ui.hbox(c);
            row.setBackgroundResource(R.drawable.bg_card);
            int p = Ui.dp(c, 12);
            row.setPadding(p, p, p, p);
            row.addView(Ui.icon(c, it.icon, Items.RCOL[it.rarity], 28), Ui.lpm(c, -2, -2, 0, 0, 12, 0));
            LinearLayout t = Ui.vbox(c);
            t.addView(Ui.tv(c, it.name, 15, Ui.TEXT, true));
            t.addView(Ui.tv(c, Items.TYPES[it.type], 12, Ui.DIM, false));
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(Ui.small(Ui.btn(c, it.price + " монет", v -> {
                if (Items.buy(c, it)) { Ui.toast(c, "Куплено: " + it.name); refresh(); }
                else Ui.toast(c, "Не хватает монет — выполняй задания!");
            })));
            Ui.add(box, row, 0, 6);
        }
    }

    private void achTab(Db db) {
        Map<String, Long> got = db.achs();
        for (Game.Ach a0 : Game.ACH) {
            boolean ok = got.containsKey(a0.key);
            long cur = Math.min(Game.metric(c, a0.key), a0.target);
            LinearLayout card = Ui.card(c);
            LinearLayout h = Ui.hbox(c);
            h.addView(Ui.icon(c, a0.icon, ok ? Ui.GOLD : Ui.DIM, 28), Ui.lpm(c, -2, -2, 0, 0, 12, 0));
            LinearLayout t = Ui.vbox(c);
            t.addView(Ui.tv(c, a0.name, 16, ok ? Ui.TEXT : Ui.DIM, true));
            t.addView(Ui.tv(c, a0.desc, 12, Ui.DIM, false));
            h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            card.addView(h);
            if (ok) {
                card.addView(Ui.tv(c, "Получено " + Util.date(Util.dayOf(got.get(a0.key))), 12, Ui.GOOD, true), Ui.lpm(c, -2, -2, 0, 8, 0, 0));
            } else {
                card.addView(Ui.bar(c, a0.target, (int) cur), Ui.lpm(c, -1, 10, 0, 8, 0, 0));
                card.addView(Ui.tv(c, cur + " / " + a0.target, 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));
            }
            String rew = a0.coins + " монет" + (a0.item != null ? " + «" + Items.byId(a0.item).name + "»" : "");
            card.addView(Ui.tv(c, "Награда: " + rew, 12, Ui.GOLD, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));
            Ui.add(box, card, 0, 8);
        }
    }
}
