package com.bytovuha.app;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.InputStream;
import java.io.OutputStream;

/** Первый запуск (first = true) и экран настроек. */
public class SetupActivity extends AppCompatActivity {
    private boolean first;
    private int avatar;
    private final ImageView[] avs = new ImageView[4];
    private final CheckBox[] cats = new CheckBox[5];
    private final SwitchCompat[] sw = new SwitchCompat[5];
    private final String[] swKey = {"n_morning", "n_evening", "n_water", "n_habit", "n_quest"};
    private final String[] swName = {"Утреннее предложение квестов", "Вечернее подведение итогов", "Напоминания о воде", "Напоминания о привычках", "Напоминания о заданиях"};
    private final boolean[] swDef = {true, true, false, false, true};
    private final String[] tKey = {"t_morning", "t_evening", null, "t_habit", null};
    private final int[] tDef = {540, 1260, 0, 1080, 0};
    private final int[] times = new int[5];
    private EditText name;
    private Spinner goal, water, wint;
    private ActivityResultLauncher<String> exportL;
    private ActivityResultLauncher<String[]> importL;
    private static final int[] WATER = {1500, 2000, 2500, 3000, 3500};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        first = getIntent().getBooleanExtra("first", false);
        exportL = registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
            if (uri == null) return;
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                Backup.export(this, os);
                Ui.toast(this, "Резервная копия сохранена");
            } catch (Exception e) { Ui.toast(this, "Не удалось сохранить: " + e.getMessage()); }
        });
        importL = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri == null) return;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                Backup.restore(this, is);
                Notifier.rescheduleAll(this);
                Ui.toast(this, "Данные восстановлены");
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            } catch (Exception e) { Ui.toast(this, "Не удалось восстановить: " + e.getMessage()); }
        });

        avatar = Prefs.geti(this, "avatar", 0) % 4;
        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout box = Ui.vbox(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p, p, p);
        sv.addView(box);
        setContentView(sv);

        box.addView(Ui.tv(this, first ? "Добро пожаловать в Bytovuha" : "Настройки", 26, Ui.TEXT, true));
        box.addView(Ui.tv(this, first ? "Создай своего героя. Всё можно будет изменить позже." : "Изменения применяются после нажатия «Сохранить».", 13, Ui.DIM, false), Ui.lpm(this, -2, -2, 0, 4, 0, 10));

        LinearLayout c1 = Ui.card(this);
        c1.addView(Ui.tv(this, "Имя персонажа", 14, Ui.DIM, false));
        name = new EditText(this);
        name.setSingleLine(true);
        name.setText(Prefs.gets(this, "name", ""));
        name.setHint("Герой");
        name.setTextColor(Ui.TEXT);
        name.setHintTextColor(Ui.DIM);
        c1.addView(name);
        c1.addView(Ui.tv(this, "Аватар", 14, Ui.DIM, false), Ui.lpm(this, -2, -2, 0, 12, 0, 6));
        LinearLayout ar = Ui.hbox(this);
        ar.setGravity(Gravity.CENTER);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            ImageView iv = new ImageView(this);
            iv.setImageResource(Ui.AVATARS[i]);
            iv.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
            iv.setOnClickListener(v -> { avatar = k; markAvatar(); });
            avs[i] = iv;
            ar.addView(iv, new LinearLayout.LayoutParams(0, Ui.dp(this, 72), 1));
        }
        c1.addView(ar);
        markAvatar();
        Ui.add(box, c1, 0, 10);

        LinearLayout c2 = Ui.card(this);
        c2.addView(Ui.tv(this, "Дневные цели", 16, Ui.TEXT, true));
        String[] g = new String[10];
        for (int i = 0; i < 10; i++) g[i] = (i + 1) + " " + (i == 0 ? "задание" : i < 4 ? "задания" : "заданий") + " в день";
        goal = spin(g, Prefs.geti(this, "goal", 3) - 1);
        c2.addView(goal);
        String[] w = new String[WATER.length];
        for (int i = 0; i < w.length; i++) w[i] = "Вода: " + WATER[i] + " мл в день";
        int wi = 1;
        for (int i = 0; i < WATER.length; i++) if (WATER[i] == Prefs.geti(this, "water_goal", 2000)) wi = i;
        water = spin(w, wi);
        c2.addView(water);
        Ui.add(box, c2, 0, 10);

        LinearLayout c3 = Ui.card(this);
        c3.addView(Ui.tv(this, "Интересующие категории", 16, Ui.TEXT, true));
        int mask = Prefs.geti(this, "cats", 31);
        for (int i = 0; i < 5; i++) {
            cats[i] = new CheckBox(this);
            cats[i].setText(Game.CATS[i]);
            cats[i].setTextColor(Ui.TEXT);
            cats[i].setChecked((mask & (1 << i)) != 0);
            c3.addView(cats[i]);
        }
        Ui.add(box, c3, 0, 10);

        LinearLayout c4 = Ui.card(this);
        c4.addView(Ui.tv(this, "Уведомления", 16, Ui.TEXT, true));
        for (int i = 0; i < 5; i++) {
            final int k = i;
            LinearLayout row = Ui.hbox(this);
            sw[i] = new SwitchCompat(this);
            sw[i].setText(swName[i]);
            sw[i].setTextColor(Ui.TEXT);
            sw[i].setChecked(Prefs.getb(this, swKey[i], swDef[i]));
            row.addView(sw[i], new LinearLayout.LayoutParams(0, -2, 1));
            if (tKey[i] != null) {
                times[i] = Prefs.geti(this, tKey[i], tDef[i]);
                Button tb = Ui.small(Ui.ghost(this, Util.hm(times[i]), null));
                tb.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
                    times[k] = h * 60 + m;
                    tb.setText(Util.hm(times[k]));
                }, times[k] / 60, times[k] % 60, true).show());
                row.addView(tb);
            }
            c4.addView(row, Ui.lpm(this, -1, -2, 0, 8, 0, 0));
        }
        c4.addView(Ui.tv(this, "Как часто напоминать о воде (с 9:00 до 22:00)", 12, Ui.DIM, false), Ui.lpm(this, -2, -2, 0, 12, 0, 0));
        wint = spin(new String[]{"каждый час", "каждые 2 часа", "каждые 3 часа", "каждые 4 часа"}, Prefs.geti(this, "water_int", 2) - 1);
        c4.addView(wint);
        c4.addView(Ui.tv(this, "Время срабатывания может отличаться на несколько минут — так Android экономит батарею.", 11, Ui.DIM, false), Ui.lpm(this, -2, -2, 0, 6, 0, 0));
        Ui.add(box, c4, 0, 10);

        if (!first) {
            LinearLayout c5 = Ui.card(this);
            c5.addView(Ui.tv(this, "Резервная копия данных", 16, Ui.TEXT, true));
            c5.addView(Ui.tv(this, "Сохраняет всё: уровень, квесты, здоровье, достижения, инвентарь и настройки — в файл JSON.", 12, Ui.DIM, false), Ui.lpm(this, -2, -2, 0, 4, 0, 8));
            c5.addView(Ui.ghost(this, "Сохранить копию в файл", v -> exportL.launch("bytovuha-backup.json")));
            c5.addView(Ui.ghost(this, "Восстановить из файла", v -> new MaterialAlertDialogBuilder(this)
                    .setTitle("Восстановить данные?")
                    .setMessage("Текущие данные приложения будут заменены данными из файла.")
                    .setPositiveButton("Выбрать файл", (d, x) -> importL.launch(new String[]{"application/json", "*/*"}))
                    .setNegativeButton("Отмена", null).show()), Ui.lpm(this, -2, -2, 0, 8, 0, 0));
            Ui.add(box, c5, 0, 10);
        }

        Ui.add(box, Ui.btn(this, first ? "Начать приключение" : "Сохранить", v -> save()), 4, 20);
    }

    private Spinner spin(String[] items, int sel) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        s.setSelection(Math.max(0, Math.min(sel, items.length - 1)));
        return s;
    }

    private void markAvatar() {
        for (int i = 0; i < 4; i++) avs[i].setBackgroundResource(i == avatar ? R.drawable.bg_sel : 0);
    }

    private void save() {
        String n = name.getText().toString().trim();
        Prefs.puts(this, "name", n.isEmpty() ? "Герой" : n);
        Prefs.puti(this, "avatar", avatar);
        Prefs.puti(this, "goal", goal.getSelectedItemPosition() + 1);
        Prefs.puti(this, "water_goal", WATER[water.getSelectedItemPosition()]);
        int mask = 0;
        for (int i = 0; i < 5; i++) if (cats[i].isChecked()) mask |= 1 << i;
        if (mask == 0) mask = 31;
        Prefs.puti(this, "cats", mask);
        for (int i = 0; i < 5; i++) {
            Prefs.putb(this, swKey[i], sw[i].isChecked());
            if (tKey[i] != null) Prefs.puti(this, tKey[i], times[i]);
        }
        Prefs.puti(this, "water_int", wint.getSelectedItemPosition() + 1);
        Prefs.putb(this, "onboarded", true);
        Notifier.createChannels(this);
        if (first) {
            Library.seed(this, mask);
            Notifier.rescheduleAll(this);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        } else {
            Notifier.rescheduleAll(this);
            Ui.toast(this, "Настройки сохранены");
            finish();
        }
    }
}
