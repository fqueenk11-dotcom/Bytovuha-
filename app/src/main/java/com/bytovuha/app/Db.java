package com.bytovuha.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Вся локальная база (SQLite). При будущих обновлениях добавляй миграции в onUpgrade (ALTER TABLE), без удаления данных. */
public final class Db extends SQLiteOpenHelper {
    private static Db inst;

    public static synchronized Db get(Context c) {
        if (inst == null) inst = new Db(c.getApplicationContext());
        return inst;
    }

    private Db(Context c) { super(c, "bytovuha.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE quests(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT,descr TEXT,cat INTEGER,diff INTEGER,stat INTEGER,due INTEGER,rep INTEGER,remind INTEGER,done INTEGER DEFAULT 0,created INTEGER)");
        d.execSQL("CREATE TABLE comp(id INTEGER PRIMARY KEY AUTOINCREMENT,qid INTEGER,title TEXT,cat INTEGER,stat INTEGER,xp INTEGER,coins INTEGER,day INTEGER,ts INTEGER)");
        d.execSQL("CREATE TABLE health(id INTEGER PRIMARY KEY AUTOINCREMENT,type TEXT,val REAL,txt TEXT,day INTEGER,ts INTEGER)");
        d.execSQL("CREATE TABLE ach(k TEXT PRIMARY KEY,ts INTEGER)");
        d.execSQL("CREATE TABLE inv(item TEXT PRIMARY KEY,qty INTEGER,equipped INTEGER DEFAULT 0)");
        d.execSQL("CREATE INDEX idx_comp_day ON comp(day)");
        d.execSQL("CREATE INDEX idx_health ON health(type,day)");
    }

    @Override public void onUpgrade(SQLiteDatabase d, int o, int n) { /* пока версия 1 */ }

    // ---------- общие запросы ----------
    public long scalar(String sql, String... a) {
        Cursor c = getReadableDatabase().rawQuery(sql, a);
        try { return c.moveToFirst() && !c.isNull(0) ? c.getLong(0) : 0; } finally { c.close(); }
    }

    public List<String[]> rows(String sql, String... a) {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, a);
        try {
            while (c.moveToNext()) {
                String[] r = new String[c.getColumnCount()];
                for (int i = 0; i < r.length; i++) r[i] = c.getString(i);
                out.add(r);
            }
        } finally { c.close(); }
        return out;
    }

    // ---------- квесты ----------
    private static final String QCOLS = "id,title,descr,cat,diff,stat,due,rep,remind,done";

    private Quest q(Cursor c) {
        Quest q = new Quest();
        q.id = c.getLong(0); q.title = c.getString(1); q.desc = Util.nz(c.getString(2));
        q.cat = c.getInt(3); q.diff = c.getInt(4); q.stat = c.getInt(5); q.due = c.getLong(6);
        q.rep = c.getInt(7); q.remind = c.getInt(8); q.done = c.getInt(9);
        return q;
    }

    public List<Quest> quests() {
        List<Quest> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT " + QCOLS + " FROM quests ORDER BY id", null);
        try { while (c.moveToNext()) out.add(q(c)); } finally { c.close(); }
        return out;
    }

    public Quest quest(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT " + QCOLS + " FROM quests WHERE id=?", new String[]{"" + id});
        try { return c.moveToFirst() ? q(c) : null; } finally { c.close(); }
    }

    public long saveQuest(Quest q) {
        ContentValues v = new ContentValues();
        v.put("title", q.title); v.put("descr", q.desc); v.put("cat", q.cat); v.put("diff", q.diff);
        v.put("stat", q.stat); v.put("due", q.due); v.put("rep", q.rep); v.put("remind", q.remind);
        v.put("done", q.done);
        SQLiteDatabase w = getWritableDatabase();
        if (q.id == 0) {
            v.put("created", System.currentTimeMillis());
            q.id = w.insert("quests", null, v);
        } else {
            w.update("quests", v, "id=?", new String[]{"" + q.id});
        }
        return q.id;
    }

    public void deleteQuest(long id) {
        getWritableDatabase().delete("quests", "id=?", new String[]{"" + id}); // история выполнений сохраняется
    }

    public boolean isDone(Quest q, long today) {
        if (q.rep == 0) return q.done == 1;
        if (q.rep == 1) return scalar("SELECT COUNT(*) FROM comp WHERE qid=? AND day=?", "" + q.id, "" + today) > 0;
        long ws = Util.weekStart(today);
        return scalar("SELECT COUNT(*) FROM comp WHERE qid=? AND day>=? AND day<?", "" + q.id, "" + ws, "" + (ws + 7)) > 0;
    }

    public List<String[]> recentComp(int limit, int stat) {
        List<String[]> out = new ArrayList<>();
        List<String[]> r = stat < 0
                ? rows("SELECT day,title,xp FROM comp ORDER BY id DESC LIMIT " + limit)
                : rows("SELECT day,title,xp FROM comp WHERE stat=? ORDER BY id DESC LIMIT " + limit, "" + stat);
        for (String[] x : r) out.add(new String[]{Util.date(Long.parseLong(x[0])), x[1], x[2]});
        return out;
    }

    public float[] compSeries(int days, boolean xp) {
        float[] out = new float[days];
        long start = Util.today() - days + 1;
        for (String[] r : rows("SELECT day,SUM(xp),COUNT(*) FROM comp WHERE day>=? GROUP BY day", "" + start)) {
            int i = (int) (Long.parseLong(r[0]) - start);
            if (i >= 0 && i < days) out[i] = Float.parseFloat(xp ? r[1] : r[2]);
        }
        return out;
    }

    // ---------- здоровье ----------
    public void addHealth(String type, double val, String txt) {
        ContentValues v = new ContentValues();
        v.put("type", type); v.put("val", val); v.put("txt", txt);
        v.put("day", Util.today()); v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insert("health", null, v);
    }

    public double daySum(String type, long day) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(val),0) FROM health WHERE type=? AND day=?", new String[]{type, "" + day});
        try { c.moveToFirst(); return c.getDouble(0); } finally { c.close(); }
    }

    public float[] series(String type, int days, boolean sum) {
        float[] out = new float[days];
        long start = Util.today() - days + 1;
        for (String[] r : rows("SELECT day,SUM(val),AVG(val) FROM health WHERE type=? AND day>=? GROUP BY day", type, "" + start)) {
            int i = (int) (Long.parseLong(r[0]) - start);
            if (i >= 0 && i < days) out[i] = Float.parseFloat(sum ? r[1] : r[2]);
        }
        return out;
    }

    public List<String[]> hist(String type) {
        return rows("SELECT day,val,txt FROM health WHERE type=? ORDER BY id DESC LIMIT 60", type);
    }

    public String[] last(String type) {
        List<String[]> r = rows("SELECT day,val,txt FROM health WHERE type=? ORDER BY id DESC LIMIT 1", type);
        return r.isEmpty() ? null : r.get(0);
    }

    // ---------- инвентарь ----------
    public Map<String, int[]> inv() {
        Map<String, int[]> m = new HashMap<>();
        for (String[] r : rows("SELECT item,qty,equipped FROM inv")) m.put(r[0], new int[]{Integer.parseInt(r[1]), Integer.parseInt(r[2])});
        return m;
    }

    public boolean owns(String id) { return scalar("SELECT COUNT(*) FROM inv WHERE item=?", id) > 0; }

    public void give(String id) {
        getWritableDatabase().execSQL("INSERT OR IGNORE INTO inv(item,qty,equipped) VALUES(?,1,0)", new Object[]{id});
    }

    public void setEquipped(String id, boolean e) {
        getWritableDatabase().execSQL("UPDATE inv SET equipped=? WHERE item=?", new Object[]{e ? 1 : 0, id});
    }

    // ---------- достижения ----------
    public boolean hasAch(String k) { return scalar("SELECT COUNT(*) FROM ach WHERE k=?", k) > 0; }

    public void addAch(String k) {
        getWritableDatabase().execSQL("INSERT OR IGNORE INTO ach(k,ts) VALUES(?,?)", new Object[]{k, System.currentTimeMillis()});
    }

    public Map<String, Long> achs() {
        Map<String, Long> m = new HashMap<>();
        for (String[] r : rows("SELECT k,ts FROM ach")) m.put(r[0], Long.parseLong(r[1]));
        return m;
    }
}
