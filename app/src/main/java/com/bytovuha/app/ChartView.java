package com.bytovuha.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Простой график: столбики или линия. */
public class ChartView extends View {
    private float[] v = new float[0];
    private String[] lb = new String[0];
    private boolean line;
    private int color = Ui.PURPLE;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ChartView(Context c) { super(c); }

    public void set(float[] values, String[] labels, boolean asLine, int col) {
        v = values; lb = labels; line = asLine; color = col;
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(getContext(), 160));
    }

    private float d(float x) { return Ui.dp(getContext(), x); }

    @Override protected void onDraw(Canvas cv) {
        int n = v.length;
        if (n == 0) return;
        float l = d(6), r = getWidth() - d(6), t = d(18), b = getHeight() - d(22);
        float max = 0, min = Float.MAX_VALUE;
        for (float f : v) { max = Math.max(max, f); if (f > 0) min = Math.min(min, f); }
        float slot = (r - l) / n;
        p.setTextSize(d(11));
        if (max <= 0) {
            p.setColor(Ui.DIM);
            p.setTextAlign(Paint.Align.CENTER);
            cv.drawText("Пока нет данных", (l + r) / 2, (t + b) / 2, p);
        } else {
            p.setColor(0x33FFFFFF);
            p.setStrokeWidth(d(1));
            cv.drawLine(l, b, r, b, p);
            p.setColor(Ui.DIM);
            p.setTextAlign(Paint.Align.LEFT);
            cv.drawText("макс. " + Util.num(max), l, t - d(5), p);
            if (!line) {
                for (int i = 0; i < n; i++) {
                    float h = (b - t) * v[i] / max;
                    float x = l + slot * i + slot * 0.2f;
                    RectF rc = new RectF(x, b - Math.max(h, d(2)), x + slot * 0.6f, b);
                    p.setColor(v[i] > 0 ? color : 0x22FFFFFF);
                    cv.drawRoundRect(rc, d(3), d(3), p);
                }
            } else {
                float range = Math.max(max - min, 0.5f);
                float lo = min - range * 0.2f, hi = max + range * 0.2f;
                float px = -1, py = -1;
                p.setStrokeWidth(d(2));
                for (int i = 0; i < n; i++) {
                    if (v[i] <= 0) continue;
                    float x = l + slot * i + slot / 2;
                    float y = b - (v[i] - lo) / (hi - lo) * (b - t);
                    p.setColor(color);
                    if (px >= 0) cv.drawLine(px, py, x, y, p);
                    cv.drawCircle(x, y, d(3.5f), p);
                    px = x; py = y;
                }
            }
        }
        p.setColor(Ui.DIM);
        p.setTextSize(d(10));
        p.setTextAlign(Paint.Align.CENTER);
        int step = n > 10 ? 5 : 1;
        for (int i = 0; i < n && i < lb.length; i++) {
            if (i % step == 0 || i == n - 1) cv.drawText(lb[i], l + slot * i + slot / 2, getHeight() - d(6), p);
        }
    }
}
