package com.bytovuha.app;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/** Помощники для построения интерфейса в едином стиле Dark Fantasy + Cyberpunk. */
public final class Ui {
    private Ui() {}

    public static final int BG = 0xFF0A0A10, SURF = 0xFF14141F, PURPLE = 0xFF8B5CF6, BLUE = 0xFF38BDF8,
            TEXT = 0xFFF2F2F7, DIM = 0xFF9A9AAE, GOOD = 0xFF34D399, GOLD = 0xFFFBBF24, BAD = 0xFFF87171;
    public static final int[] CAT_COLORS = {0xFF34D399, 0xFFFBBF24, 0xFF38BDF8, 0xFF8B5CF6, 0xFFF472B6};
    public static final int[] AVATARS = {R.drawable.av_1, R.drawable.av_2, R.drawable.av_3, R.drawable.av_4};

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** Параметры: положительные размеры и отступы — в dp, отрицательные (-1/-2) — как есть. */
    public static LinearLayout.LayoutParams lpm(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w > 0 ? dp(c, w) : w, h > 0 ? dp(c, h) : h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    /** Равная доля ширины в горизонтальном ряду. */
    public static LinearLayout.LayoutParams w(Context c, int leftDp, int rightDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(c, leftDp), 0, dp(c, rightDp), 0);
        return p;
    }

    public static void add(LinearLayout parent, View v, int topDp, int bottomDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(parent.getContext(), topDp);
        p.bottomMargin = dp(parent.getContext(), bottomDp);
        parent.addView(v, p);
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        l.setBackgroundResource(R.drawable.bg_card);
        int p = dp(c, 14);
        l.setPadding(p, p, p, p);
        return l;
    }

    private static Button mk(Context c, String t, View.OnClickListener l, int bg, int col) {
        Button b = new Button(c);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(col);
        b.setTextSize(13);
        b.setBackgroundResource(bg);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setStateListAnimator(null);
        int h = dp(c, 14), v = dp(c, 9);
        b.setPadding(h, v, h, v);
        if (l != null) b.setOnClickListener(l);
        return b;
    }

    public static Button btn(Context c, String t, View.OnClickListener l) { return mk(c, t, l, R.drawable.bg_button, TEXT); }

    public static Button ghost(Context c, String t, View.OnClickListener l) { return mk(c, t, l, R.drawable.bg_button_ghost, 0xFFC4B5FD); }

    public static Button small(Button b) {
        Context c = b.getContext();
        b.setTextSize(12);
        b.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 8));
        return b;
    }

    public static ProgressBar bar(Context c, int max, int val) {
        ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        pb.setProgressDrawable(c.getDrawable(R.drawable.bg_progress));
        pb.setMax(Math.max(1, max));
        int v = Math.max(0, Math.min(val, Math.max(1, max)));
        pb.setProgress(0);
        pb.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 10)));
        ObjectAnimator a = ObjectAnimator.ofInt(pb, "progress", 0, v);
        a.setDuration(700);
        a.start();
        return pb;
    }

    public static ImageView icon(Context c, int res, int tint, int sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setColorFilter(tint);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    public static TextView chip(Context c, String s, int color, boolean selected) {
        TextView t = tv(c, s, 11, selected ? BG : color, true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(selected ? color : ((color & 0x00FFFFFF) | 0x33000000));
        g.setCornerRadius(dp(c, 10));
        t.setBackground(g);
        t.setPadding(dp(c, 9), dp(c, 4), dp(c, 9), dp(c, 4));
        return t;
    }

    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }
}
