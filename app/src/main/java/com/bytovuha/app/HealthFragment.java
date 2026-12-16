package com.bytovuha.app;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.function.Consumer;

public class HealthFragment extends BaseFragment {
    private static int range = 7;
    private static final String[] MOODS = {"Ужасно", "Плохо", "Нормально", "Хорошо", "Отлично"};
    private static final String[] FEELS = {"1 — очень плохо", "2 — плохо", "3 — так себе", "4 — хорошо", "5 — отлично"};
    private static final String[] ACTS = {"Прогулка", "Тренировка", "Растяжка", "Другое"};
    private Activity a;
    private Context c;

    @Override protected void build(Context ctx) {
        c = ctx;
        a = requireActivity();
        Db db = Db.get(c);
        long today = Util.today();
        box.addView(Ui.tv(c, "Здоровье", 26, Ui.TEXT, true));
        box.addView(Ui.tv(c, "Личный дневник самочувствия. Все данные вводишь ты сам. Это не медицинское приложение: оно не ставит диагнозов и не даёт медицинских рекомендаций.", 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));

        LinearLayout rr = Ui.hbox(c);
        Button w = range == 7 ? Ui.btn(c, "Неделя", v -> { range = 7; refresh(); }) : Ui.ghost(c, "Неделя", v -> { range = 7; refresh(); });
        Button m = range == 30 ? Ui.btn(c, "Месяц", v -> { range = 30; refresh(); }) : Ui.ghost(c, "Месяц", v -> { range = 30; refresh(); });
        rr.addView(w, Ui.w(c, 0, 4));
        rr.addView(m, Ui.w(c, 4, 0));
        Ui.add(box, rr, 10, 10);

        water(db, today);
        sleep(db);
        weight(db);
        mood(db, today);
        feel(db);
        activity(db, today);
    }

    private LinearLayout section(String title, String value) {
        LinearLayout card = Ui.card(c);
        LinearLayout h = Ui.hbox(c);
        h.addView(Ui.tv(c, title, 17, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.tv(c, value, 13, Ui.GOLD, true));
        card.addView(h);
        Ui.add(box, card, 0, 10);
        return card;
    }

    private ChartView chart(String type, boolean sum, boolean line, int color) {
        ChartView cv = new ChartView(c);
        cv.set(Db.get(c).series(type, range, sum), Util.labels(range), line, color);
        return cv;
    }

    private void hist(LinearLayout card, String title, String type) {
        card.addView(Ui.ghost(c, "История записей", v -> showHistory(title, type)), Ui.lpm(c, -2, -2, 0, 8, 0, 0));
    }

    private void afterAdd() {
        List<Game.Event> ev = Game.checkAch(c);
        refresh();
        QuestUi.showEvents(a, ev, 0);
    }

    private void input(String title, String hint, boolean decimal, Consumer<String> ok) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.DIM);
        e.setInputType(decimal ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL) : InputType.TYPE_CLASS_NUMBER);
        LinearLayout b = Ui.vbox(c);
        int p = Ui.dp(c, 20);
        b.setPadding(p, Ui.dp(c, 8), p, 0);
        b.addView(e);
        new MaterialAlertDialogBuilder(a).setTitle(title).setView(b)
                .setPositiveButton("Сохранить", (d, w) -> ok.accept(e.getText().toString().trim().replace(',', '.')))
                .setNegativeButton("Отмена", null).show();
    }

    private void showHistory(String title, String type) {
        List<String[]> h = Db.get(c).hist(type);
        if (h.isEmpty()) {
            new MaterialAlertDialogBuilder(a).setTitle(title).setMessage("Пока нет записей.").setPositiveButton("Закрыть", null).show();
            return;
        }
        String[] items = new String[h.size()];
        for (int i = 0; i < items.length; i++) {
            String[] r = h.get(i);
            double val = Double.parseDouble(r[1]);
            String txt = Util.nz(r[2]);
            String body;
            switch (type) {
                case "water": body = Util.num(val) + " мл"; break;
                case "sleep": body = txt + " · " + Util.num(Math.round(val * 10) / 10.0) + " ч"; break;
                case "weight": body = Util.num(val) + " кг"; break;
                case "mood": body = txt; break;
                case "feel": body = (int) val + "/5" + (txt.isEmpty() ? "" : " · " + txt); break;
                default: body = txt + " · " + (int) val + " мин"; break;
            }
            items[i] = Util.date(Long.parseLong(r[0])) + "  —  " + body;
        }
        new MaterialAlertDialogBuilder(a).setTitle(title).setItems(items, null).setPositiveButton("Закрыть", null).show();
    }

    // ---------- вода ----------
    private void water(Db db, long today) {
        int goal = Prefs.geti(c, "water_goal", 2000);
        int ml = (int) db.daySum("water", today);
        LinearLayout card = section("Вода", ml + " / " + goal + " мл");
        card.addView(Ui.bar(c, goal, ml), Ui.lpm(c, -1, 10, 0, 10, 0, 0));
        LinearLayout row = Ui.hbox(c);
        int[] amounts = {150, 250, 500};
        for (int i = 0; i < 3; i++) {
            final int amt = amounts[i];
            row.addView(Ui.small(Ui.btn(c, "+" + amt, v -> { db.addHealth("water", amt, null); afterAdd(); })), Ui.w(c, i == 0 ? 0 : 4, 0));
        }
        row.addView(Ui.small(Ui.ghost(c, "Своё", v -> input("Сколько мл выпито?", "Миллилитры", false, s -> {
            try {
                int n = Integer.parseInt(s);
                if (n < 1 || n > 5000) throw new NumberFormatException();
                db.addHealth("water", n, null);
                afterAdd();
            } catch (NumberFormatException ex) { Ui.toast(c, "Введи число от 1 до 5000"); }
        }))), Ui.w(c, 4, 0));
        card.addView(row, Ui.lpm(c, -1, -2, 0, 10, 0, 0));
        card.addView(chart("water", true, false, Ui.BLUE), Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        hist(card, "История воды", "water");
    }

    // ---------- сон ----------
    private void sleep(Db db) {
        String[] last = db.last("sleep");
        LinearLayout card = section("Сон", last == null ? "нет записей" : Util.num(Math.round(Double.parseDouble(last[1]) * 10) / 10.0) + " ч");
        if (last != null) card.addView(Ui.tv(c, "Последняя запись: " + Util.nz(last[2]) + " (" + Util.date(Long.parseLong(last[0])) + ")", 12, Ui.DIM, false), Ui.lpm(c, -2, -2, 0, 4, 0, 0));
        card.addView(Ui.btn(c, "Добавить сон", v -> sleepDialog()), Ui.lpm(c, -2, -2, 0, 10, 0, 0));
        card.addView(chart("sleep", true, false, Ui.PURPLE), Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        hist(card, "История сна", "sleep");
    }

    private void sleepDialog() {
        final int[] bed = {23 * 60}, wake = {7 * 60};
        Button b1 = Ui.ghost(c, "Лёг спать: " + Util.hm(bed[0]), null);
        Button b2 = Ui.ghost(c, "Проснулся: " + Util.hm(wake[0]), null);
        b1.setOnClickListener(v -> new TimePickerDialog(a, (tp, h, m) -> { bed[0] = h * 60 + m; b1.setText("Лёг спать: " + Util.hm(bed[0])); }, bed[0] / 60, bed[0] % 60, true).show());
        b2.setOnClickListener(v -> new TimePickerDialog(a, (tp, h, m) -> { wake[0] = h * 60 + m; b2.setText("Проснулся: " + Util.hm(wake[0])); }, wake[0] / 60, wake[0] % 60, true).show());
        LinearLayout b = Ui.vbox(c);
        int p = Ui.dp(c, 20);
        b.setPadding(p, Ui.dp(c, 8), p, 0);
        b.addView(b1);
        b.addView(b2, Ui.lpm(c, -2, -2, 0, 8, 0, 0));
        new MaterialAlertDialogBuilder(a).setTitle("Запись сна").setView(b)
                .setPositiveButton("Сохранить", (d, w) -> {
                    int dur = ((wake[0] - bed[0]) + 1440) % 1440;
                    if (dur == 0) { Ui.toast(c, "Время отхода ко сну и пробуждения совпадают"); return; }
                    Db.get(c).addHealth("sleep", dur / 60.0, Util.hm(bed[0]) + "–" + Util.hm(wake[0]));
                    afterAdd();
                })
                .setNegativeButton("Отмена", null).show();
    }

    // ---------- вес ----------
    private void weight(Db db) {
        String[] last = db.last("weight");
        LinearLayout card = section("Вес", last == null ? "нет записей" : Util.num(Double.parseDouble(last[1])) + " кг");
        card.addView(Ui.btn(c, "Добавить вес", v -> input("Вес в килограммах", "Например, 72.5", true, s -> {
            try {
                double kg = Double.parseDouble(s);
                if (kg < 20 || kg > 400) throw new NumberFormatException();
                db.addHealth("weight", kg, null);
                afterAdd();
            } catch (NumberFormatException ex) { Ui.toast(c, "Введи вес от 20 до 400 кг"); }
        })), Ui.lpm(c, -2, -2, 0, 10, 0, 0));
        card.addView(chart("weight", false, true, Ui.GOOD), Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        hist(card, "История веса", "weight");
    }

    // ---------- настроение ----------
    private void mood(Db db, long today) {
        String[] last = db.last("mood");
        String cur = last != null && Long.parseLong(last[0]) == today ? Util.nz(last[2]) : "не отмечено";
        LinearLayout card = section("Настроение", "сегодня: " + cur);
        LinearLayout row = Ui.hbox(c);
        for (int i = 0; i < 5; i++) {
            final int k = i;
            row.addView(Ui.small(Ui.ghost(c, MOODS[i], v -> { db.addHealth("mood", k + 1, MOODS[k]); afterAdd(); })), Ui.w(c, i == 0 ? 0 : 3, 0));
        }
        card.addView(row, Ui.lpm(c, -1, -2, 0, 10, 0, 0));
        card.addView(chart("mood", false, false, Ui.CAT_COLORS[4]), Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        hist(card, "История настроения", "mood");
    }

    // ---------- самочувствие ----------
    private void feel(Db db) {
        long n = db.scalar("SELECT COUNT(*) FROM health WHERE type='feel'");
        LinearLayout card = section("Самочувствие", "записей: " + n);
        card.addView(Ui.btn(c, "Записать самочувствие", v -> feelDialog()), Ui.lpm(c, -2, -2, 0, 10, 0, 0));
        card.addView(chart("feel", false, false, Ui.GOLD), Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        hist(card, "История самочувствия", "feel");
    }

    private void feelDialog() {
        Spinner sp = new Spinner(c);
        ArrayAdapter<String> ad = new ArrayAdapter<>(c, android.R.layout.simple_spinner_item, FEELS);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setSelection(2);
        EditText note = new EditText(c);
        note.setHint("Заметка (необязательно)");
        note.setTextColor(Ui.TEXT);
        note.setHintTextColor(Ui.DIM);
        LinearLayout b = Ui.vbox(c);
        int p = Ui.dp(c, 20);
        b.setPadding(p, Ui.dp(c, 8), p, 0);
        b.addView(sp);
        b.addView(note);
        new MaterialAlertDialogBuilder(a).setTitle("Самооценка состояния").setView(b)
                .setPositiveButton("Сохранить", (d, w) -> {
                    Db.get(c).addHealth("feel", sp.getSelectedItemPosition() + 1, note.getText().toString().trim());
                    afterAdd();
                })
                .setNegativeButton("Отмена", null).show();
    }

    // ---------- активность ----------
    private void activity(Db db, long today) {
        LinearLayout card = section("Активность", "сегодня: " + (int) db.daySum("act", today) + " мин");
        card.addView(Ui.btn(c, "Добавить активность", v -> actDialog()), Ui.lpm(c, -2, -2, 0, 10, 0, 0));
        card.addView(chart("act", true, false, Ui.GOOD), Ui.lpm(c, -1, -2, 0, 8, 0, 0));
        hist(card, "История активности", "act");
    }

    private void actDialog() {
        Spinner sp = new Spinner(c);
        ArrayAdapter<String> ad = new ArrayAdapter<>(c, android.R.layout.simple_spinner_item, ACTS);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        EditText min = new EditText(c);
        min.setHint("Минут");
        min.setTextColor(Ui.TEXT);
        min.setHintTextColor(Ui.DIM);
        min.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout b = Ui.vbox(c);
        int p = Ui.dp(c, 20);
        b.setPadding(p, Ui.dp(c, 8), p, 0);
        b.addView(sp);
        b.addView(min);
        new MaterialAlertDialogBuilder(a).setTitle("Физическая активность").setView(b)
                .setPositiveButton("Сохранить", (d, w) -> {
                    try {
                        int n = Integer.parseInt(min.getText().toString().trim());
                        if (n < 1 || n > 1440) throw new NumberFormatException();
                        Db.get(c).addHealth("act", n, ACTS[sp.getSelectedItemPosition()]);
                        afterAdd();
                    } catch (NumberFormatException ex) { Ui.toast(c, "Введи число минут от 1 до 1440"); }
                })
                .setNegativeButton("Отмена", null).show();
    }
}
