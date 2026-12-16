package com.bytovuha.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Настройки хранятся в SharedPreferences. Числа — только Integer (важно для резервной копии). */
public final class Prefs {
    private Prefs() {}

    public static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("bytovuha", Context.MODE_PRIVATE);
    }
    public static int geti(Context c, String k, int d) { return sp(c).getInt(k, d); }
    public static void puti(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }
    public static boolean getb(Context c, String k, boolean d) { return sp(c).getBoolean(k, d); }
    public static void putb(Context c, String k, boolean v) { sp(c).edit().putBoolean(k, v).apply(); }
    public static String gets(Context c, String k, String d) { return sp(c).getString(k, d); }
    public static void puts(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }

    public static int coins(Context c) { return geti(c, "coins", 0); }
    public static void addCoins(Context c, int n) { puti(c, "coins", Math.max(0, coins(c) + n)); }
}
