package com.bytovuha.app;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.animation.OvershootInterpolator;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Общие диалоги и карточки квестов. */
public final class QuestUi {
    private QuestUi() {}

    private static final int[] DEF_STAT = {0, 3, 3, 2, 1};
    private static final int[] MINS = {5, 15, 30, 60};

    // ---------- выполнение и награды ----------
    public static void complete(Activity a, Quest q, Runnable refresh) {
        Game.Result r = Game.complete(a, q);
        if (r == null) {
            Ui.toast(a, "Это задание уже засчитано — повторно опыт не начисляется");
            refresh.run();
            return;
        }
        Ui.toast(a, "+" + r.xp + " XP, +" + r.coins + " монет");
        refresh.run();
        showEvents(a, r.events, 0);
    }

    public static void showEvents(Activity a, List<Game.Event> ev, int i) {
        if (ev == null || i >= ev.size() || a.isFinishing() || a.isDestroyed()) return;
        Game.Event e = ev.get(i);
        if (e.push) Notifier.show(a, "reward", 4000 + i, e.title, e.text);

        int s = Ui.dp(a, 150);
        FrameLayout stage = new FrameLayout(a);
        View glow = new View(a);
        glow.setBackgroundResource(R.drawable.bg_glow);
        stage.addView(glow, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        ImageView ic = Ui.icon(a, e.icon, Ui.GOLD, 72);
        stage.addView(ic, new FrameLayout.LayoutParams(Ui.dp(a, 72), Ui.dp(a, 72), Gravity.CENTER));

        LinearLayout box = Ui.vbox(a);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(a, 20);
        box.setPadding(p, p, p, 0);
        box.addView(stage, new LinearLayout.LayoutParams(s, s));
        TextView t = Ui.tv(a, e.title, 22, Ui.TEXT, true);
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        TextView x = Ui.tv(a, e.text, 14, Ui.DIM, false);
        x.setGravity(Gravity.CENTER);
        box.addView(x, Ui.lpm(a, -2, -2, 0, 8, 0, 0));

        ic.setScaleX(0); ic.setScaleY(0); t.setAlpha(0); x.setAlpha(0);
        ObjectAnimator pulse = ObjectAnimator.ofFloat(glow, "alpha", 0.35f, 1f);
        pulse.setDuration(900);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);

        AlertDialog dlg = new MaterialAlertDialogBuilder(a)
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Отлично", (d, w) -> showEvents(a, ev, i + 1))
                .create();
        dlg.setOnDismissListener(d -> pulse.cancel());
        dlg.show();
        pulse.start();
        ic.animate().scaleX(1).scaleY(1).rotationBy(360).setDuration(700).setInterpolator(new OvershootInterpolator()).start();
        t.animate().alpha(1).setStartDelay(300).setDuration(400).start();
        x.animate().alpha(1).setStartDelay(500).setDuration(400).start();
    }

    // ---------- карточки ----------
    public static View card(Activity a, Quest q, boolean done, Runnable refresh) {
        LinearLayout card = Ui.card(a);
        LinearLayout top = Ui.hbox(a);
        top.addView(Ui.chip(a, Game.CATS[q.cat], Ui.CAT_COLORS[q.cat], false));
        top.addView(Ui.chip(a, Game.DIFF[q.diff], Ui.PURPLE, false), Ui.lpm(a, -2, -2, 6, 0, 0, 0));
        top.addView(Ui.chip(a, Game.STATS[q.stat], Ui.BLUE, false), Ui.lpm(a, -2, -2, 6, 0, 0, 0));
        card.addView(top);

        TextView t = Ui.tv(a, q.title, 17, done ? Ui.DIM : Ui.TEXT, true);
        if (done) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        card.addView(t, Ui.lpm(a, -1, -2, 0, 8, 0, 0));
        if (!q.desc.isEmpty()) card.addView(Ui.tv(a, q.desc, 13, Ui.DIM, false), Ui.lpm(a, -1, -2, 0, 2, 0, 0));

        StringBuilder m = new StringBuilder("Награда: +" + q.xp() + " XP, +" + q.coins() + " монет");
        if (q.due > 0) m.append(" · срок ").append(Util.date(q.due));
        if (q.remind >= 0) m.append(" · напомнить в ").append(Util.hm(q.remind));
        card.addView(Ui.tv(a, m.toString(), 12, Ui.GOLD, false), Ui.lpm(a, -1, -2, 0, 6, 0, 0));
        if (!done && q.due > 0 && q.due < Util.today()) {
            card.addView(Ui.tv(a, "Срок прошёл — ничего страшного, выполни, когда сможешь.", 12, Ui.DIM, false), Ui.lpm(a, -1, -2, 0, 2, 0, 0));
        }

        LinearLayout row = Ui.hbox(a);
        if (done) {
            row.addView(Ui.tv(a, "Выполнено", 13, Ui.GOOD, true), new LinearLayout.LayoutParams(0, -2, 1));
        } else {
            row.addView(Ui.btn(a, "Выполнить", v -> complete(a, q, refresh)), Ui.w(a, 0, 6));
        }
        row.addView(Ui.ghost(a, "Изменить", v -> editDialog(a, q, false, refresh)), Ui.lpm(a, -2, -2, 0, 0, 6, 0));
        row.addView(Ui.ghost(a, "Удалить", v -> confirmDelete(a, q, refresh)));
        card.addView(row, Ui.lpm(a, -1, -2, 0, 10, 0, 0));
        return card;
    }

    public static View miniRow(Activity a, Quest q, Runnable refresh) {
        LinearLayout row = Ui.hbox(a);
        row.setBackgroundResource(R.drawable.bg_card);
        int p = Ui.dp(a, 12);
        row.setPadding(p, p, p, p);
        View dot = new View(a);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Ui.CAT_COLORS[q.cat]);
        dot.setBackground(g);
        row.addView(dot, Ui.lpm(a, 10, 10, 0, 0, 12, 0));
        LinearLayout col = Ui.vbox(a);
        col.addView(Ui.tv(a, q.title, 15, Ui.TEXT, true));
        col.addView(Ui.tv(a, Game.CATS[q.cat] + " · +" + q.xp() + " XP" + (q.due > 0 ? " · до " + Util.shortDate(q.due) : ""), 12, Ui.DIM, false));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.btn(a, "Готово", v -> complete(a, q, refresh)));
        return row;
    }

    private static void confirmDelete(Activity a, Quest q, Runnable refresh) {
        new MaterialAlertDialogBuilder(a).setTitle("Удалить квест?").setMessage(q.title)
                .setPositiveButton("Удалить", (d, w) -> {
                    Db.get(a).deleteQuest(q.id);
                    Notifier.cancelQuest(a, q.id);
                    refresh.run();
                })
                .setNegativeButton("Отмена", null).show();
    }

    // ---------- создание / редактирование ----------
    private static EditText field(Activity a, String hint, String text, boolean multi) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setText(text);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.DIM);
        if (multi) { e.setMinLines(2); e.setMaxLines(4); }
        else e.setSingleLine(true);
        return e;
    }

    private static Spinner spin(Activity a, String[] items, int sel) {
        Spinner s = new Spinner(a);
        ArrayAdapter<String> ad = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        s.setSelection(Math.max(0, Math.min(sel, items.length - 1)));
        return s;
    }

    private static TextView label(Activity a, String s) {
        TextView t = Ui.tv(a, s, 12, Ui.DIM, false);
        t.setPadding(0, Ui.dp(a, 12), 0, 0);
        return t;
    }

    private static String dueText(long due) { return due > 0 ? "Срок: " + Util.date(due) : "Срок: без срока"; }

    private static String remText(int m) { return m >= 0 ? "Напоминание: " + Util.hm(m) : "Напоминание: нет"; }

    private static String[] diffLabels() {
        String[] r = new String[4];
        for (int i = 0; i < 4; i++) r[i] = Game.DIFF[i] + " (" + Game.XP[i] + " XP)";
        return r;
    }

    public static void editDialog(Activity a, Quest src, boolean quick, Runnable done) {
        final Quest q = src != null ? src : new Quest();
        LinearLayout box = Ui.vbox(a);
        int p = Ui.dp(a, 20);
        box.setPadding(p, Ui.dp(a, 8), p, 0);
        EditText title = field(a, "Название", q.title, false);
        EditText desc = field(a, "Описание (необязательно)", q.desc, true);
        box.addView(title);
        if (!quick) box.addView(desc);
        Spinner cat = spin(a, Game.CATS, q.cat);
        Spinner diff = spin(a, diffLabels(), q.diff);
        Spinner stat = spin(a, Game.STATS, q.stat);
        Spinner rep = spin(a, Game.REP, q.rep);
        box.addView(label(a, "Категория"));
        box.addView(cat);
        box.addView(label(a, "Сложность"));
        box.addView(diff);

        final long[] due = {q.due};
        final int[] rem = {q.remind};
        final Button dueB = Ui.ghost(a, dueText(due[0]), null);
        final Button remB = Ui.ghost(a, remText(rem[0]), null);
        if (!quick) {
            box.addView(label(a, "Развивает характеристику"));
            box.addView(stat);
            box.addView(label(a, "Повтор"));
            box.addView(rep);
            box.addView(label(a, "Срок выполнения"));
            LinearLayout r1 = Ui.hbox(a);
            r1.addView(dueB);
            r1.addView(Ui.ghost(a, "Сбросить", v -> { due[0] = 0; dueB.setText(dueText(0)); }), Ui.lpm(a, -2, -2, 8, 0, 0, 0));
            box.addView(r1);
            box.addView(label(a, "Напоминание"));
            LinearLayout r2 = Ui.hbox(a);
            r2.addView(remB);
            r2.addView(Ui.ghost(a, "Сбросить", v -> { rem[0] = -1; remB.setText(remText(-1)); }), Ui.lpm(a, -2, -2, 8, 0, 0, 0));
            box.addView(r2);
            dueB.setOnClickListener(v -> {
                LocalDate d = due[0] > 0 ? LocalDate.ofEpochDay(due[0]) : LocalDate.now();
                new DatePickerDialog(a, (dpk, y, m, day) -> {
                    due[0] = LocalDate.of(y, m + 1, day).toEpochDay();
                    dueB.setText(dueText(due[0]));
                }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
            });
            remB.setOnClickListener(v -> {
                int m0 = rem[0] >= 0 ? rem[0] : 540;
                new TimePickerDialog(a, (tp, h, mi) -> {
                    rem[0] = h * 60 + mi;
                    remB.setText(remText(rem[0]));
                }, m0 / 60, m0 % 60, true).show();
            });
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        AlertDialog dlg = new MaterialAlertDialogBuilder(a)
                .setTitle(src == null ? "Новый квест" : "Изменить квест")
                .setView(sv)
                .setPositiveButton("Сохранить", null)
                .setNegativeButton("Отмена", null)
                .create();
        dlg.setOnShowListener(d -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String t = title.getText().toString().trim();
            if (t.isEmpty()) { Ui.toast(a, "Введи название квеста"); return; }
            q.title = t;
            q.cat = cat.getSelectedItemPosition();
            q.diff = diff.getSelectedItemPosition();
            if (quick) {
                if (src == null) q.stat = DEF_STAT[q.cat];
            } else {
                q.desc = desc.getText().toString().trim();
                q.stat = stat.getSelectedItemPosition();
                q.rep = rep.getSelectedItemPosition();
                q.due = due[0];
                q.remind = rem[0];
            }
            Db.get(a).saveQuest(q);
            Notifier.cancelQuest(a, q.id);
            if (Prefs.getb(a, "n_quest", true)) Notifier.schedule(a, "quest", q.id);
            dlg.dismiss();
            done.run();
        }));
        dlg.show();
    }

    // ---------- случайный квест ----------
    public static void randomDialog(Activity a, Runnable done) {
        String[] cats = new String[6];
        cats[0] = "Любая категория";
        System.arraycopy(Game.CATS, 0, cats, 1, 5);
        Spinner cat = spin(a, cats, 0);
        Spinner dur = spin(a, new String[]{"5 минут", "15 минут", "30 минут", "60 минут"}, 1);
        LinearLayout box = Ui.vbox(a);
        int p = Ui.dp(a, 20);
        box.setPadding(p, Ui.dp(a, 8), p, 0);
        box.addView(label(a, "Категория"));
        box.addView(cat);
        box.addView(label(a, "Сколько у тебя времени?"));
        box.addView(dur);
        new MaterialAlertDialogBuilder(a).setTitle("Случайный квест").setView(box)
                .setPositiveButton("Подобрать", (d, w) ->
                        propose(a, cat.getSelectedItemPosition() - 1, MINS[dur.getSelectedItemPosition()], null, done))
                .setNegativeButton("Отмена", null).show();
    }

    private static void propose(Activity a, int cat, int min, Library.Tpl prev, Runnable done) {
        Library.Tpl t = Library.random(cat, min, prev, Prefs.geti(a, "cats", 31));
        String msg = t.desc + "\n\n" + Game.CATS[t.cat] + " · " + Game.DIFF[t.diff] + " · около " + t.min + " мин"
                + "\nНаграда: +" + Game.XP[t.diff] + " XP, +" + (Game.XP[t.diff] / 2) + " монет";
        new MaterialAlertDialogBuilder(a).setTitle(t.title).setMessage(msg)
                .setPositiveButton("Принять", (d, w) -> {
                    Quest q = Library.toQuest(t, 0, Util.today());
                    Db.get(a).saveQuest(q);
                    Ui.toast(a, "Квест добавлен в список");
                    done.run();
                })
                .setNeutralButton("Другой", (d, w) -> propose(a, cat, min, t, done))
                .setNegativeButton("Отказаться", null).show();
    }

    // ---------- библиотека ----------
    public static void libraryDialog(Activity a, int catFilter, Runnable done) {
        List<Library.Tpl> list = new ArrayList<>();
        for (Library.Tpl t : Library.ALL) if (catFilter < 0 || t.cat == catFilter) list.add(t);
        String[] items = new String[list.size()];
        for (int i = 0; i < items.length; i++) {
            Library.Tpl t = list.get(i);
            items[i] = t.title + " (" + t.min + " мин, " + Game.XP[t.diff] + " XP)";
        }
        new MaterialAlertDialogBuilder(a).setTitle(catFilter < 0 ? "Библиотека заданий" : "Библиотека: " + Game.CATS[catFilter])
                .setItems(items, (d, which) -> {
                    Library.Tpl t = list.get(which);
                    new MaterialAlertDialogBuilder(a).setTitle("Как часто: " + t.title).setItems(Game.REP, (d2, rep) -> {
                        Db.get(a).saveQuest(Library.toQuest(t, rep, 0));
                        Ui.toast(a, "Квест добавлен");
                        done.run();
                    }).show();
                })
                .setNegativeButton("Закрыть", null).show();
    }
}
