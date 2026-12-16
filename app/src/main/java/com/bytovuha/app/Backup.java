package com.bytovuha.app;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Резервная копия в локальный JSON-файл. */
public final class Backup {
    private Backup() {}

    private static final String[] TABLES = {"quests", "comp", "health", "ach", "inv"};

    public static void export(Context c, OutputStream os) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Bytovuha");
        root.put("version", 1);
        SQLiteDatabase d = Db.get(c).getReadableDatabase();
        JSONObject tables = new JSONObject();
        for (String tb : TABLES) {
            JSONArray arr = new JSONArray();
            Cursor cur = d.rawQuery("SELECT * FROM " + tb, null);
            try {
                while (cur.moveToNext()) {
                    JSONObject o = new JSONObject();
                    for (int i = 0; i < cur.getColumnCount(); i++) {
                        String n = cur.getColumnName(i);
                        switch (cur.getType(i)) {
                            case Cursor.FIELD_TYPE_INTEGER: o.put(n, cur.getLong(i)); break;
                            case Cursor.FIELD_TYPE_FLOAT: o.put(n, cur.getDouble(i)); break;
                            case Cursor.FIELD_TYPE_STRING: o.put(n, cur.getString(i)); break;
                            default: break;
                        }
                    }
                    arr.put(o);
                }
            } finally { cur.close(); }
            tables.put(tb, arr);
        }
        root.put("tables", tables);
        JSONObject prefs = new JSONObject();
        for (Map.Entry<String, ?> e : Prefs.sp(c).getAll().entrySet()) prefs.put(e.getKey(), e.getValue());
        root.put("prefs", prefs);
        os.write(root.toString(1).getBytes(StandardCharsets.UTF_8));
        os.flush();
    }

    public static void restore(Context c, InputStream is) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        JSONObject root = new JSONObject(new String(bo.toByteArray(), StandardCharsets.UTF_8));
        if (!"Bytovuha".equals(root.optString("app"))) throw new Exception("Это не файл резервной копии Bytovuha");
        JSONObject tables = root.getJSONObject("tables");
        JSONObject prefs = root.optJSONObject("prefs");

        SQLiteDatabase d = Db.get(c).getWritableDatabase();
        d.beginTransaction();
        try {
            for (String tb : TABLES) {
                d.delete(tb, null, null);
                JSONArray a = tables.optJSONArray(tb);
                if (a == null) continue;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    Iterator<String> it = o.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        Object val = o.get(k);
                        if (val instanceof Integer || val instanceof Long) v.put(k, ((Number) val).longValue());
                        else if (val instanceof Number) v.put(k, ((Number) val).doubleValue());
                        else if (val instanceof String) v.put(k, (String) val);
                    }
                    d.insert(tb, null, v);
                }
            }
            d.setTransactionSuccessful();
        } finally { d.endTransaction(); }

        if (prefs != null) {
            SharedPreferences.Editor ed = Prefs.sp(c).edit();
            ed.clear();
            Iterator<String> it = prefs.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object val = prefs.get(k);
                if (val instanceof Boolean) ed.putBoolean(k, (Boolean) val);
                else if (val instanceof Number) ed.putInt(k, ((Number) val).intValue());
                else if (val instanceof String) ed.putString(k, (String) val);
            }
            ed.commit();
        }
    }
}
