package com.bytovuha.app;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

public final class Util {
    private Util() {}

    public static final String[] DOW = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};

    public static long today() { return LocalDate.now().toEpochDay(); }

    /** Номер недели (неделя начинается с понедельника). */
    public static long weekIdx(long day) { return Math.floorDiv(day + 3, 7); }

    public static long weekStart(long day) { return weekIdx(day) * 7 - 3; }

    public static String dow(long day) {
        return DOW[LocalDate.ofEpochDay(day).getDayOfWeek().getValue() - 1];
    }

    public static String date(long day) {
        LocalDate d = LocalDate.ofEpochDay(day);
        return String.format(Locale.ROOT, "%02d.%02d.%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }

    public static String shortDate(long day) {
        LocalDate d = LocalDate.ofEpochDay(day);
        return String.format(Locale.ROOT, "%02d.%02d", d.getDayOfMonth(), d.getMonthValue());
    }

    public static long dayOf(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
    }

    public static String hm(int minutes) {
        return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
    }

    public static String num(double d) {
        if (d == Math.rint(d)) return String.valueOf((long) d);
        return String.format(Locale.ROOT, "%.1f", d);
    }

    public static String nz(String s) { return s == null ? "" : s; }

    public static String[] labels(int days) {
        String[] out = new String[days];
        long t = today();
        for (int i = 0; i < days; i++) {
            long d = t - days + 1 + i;
            out[i] = days <= 7 ? dow(d) : String.valueOf(LocalDate.ofEpochDay(d).getDayOfMonth());
        }
        return out;
    }
}
