package com.noop.mgecg;

// FILE VERSION 0.125.0 (8 Dec 2026): NEW. The daily Recovery sphere on the screen: LaneRingView (the ring engine's drawing) plus taps: a dot on the rim says its name, the sphere opens Z (the numbers behind it).
//   RecBars = the last seven nights' Recovery as bars, with the 34 and 67 cut-offs. Display only; nothing here reads the disk. NOT checked on a phone.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;

import static com.noop.mgecg.HealthViews.*;

final class DailySphereView extends LaneRingView {
    interface Tap { void onDot(String name); void onSphere(); }

    static final float DOT_HIT_DP = 24f;
    private final Tap tap; private float downX, downY;

    DailySphereView(Context c, LaneRingLayout.Model m, Tap tap) { super(c, m, true); this.tap = tap; }

    /** The index of the dot nearest to (x, y) within DOT_HIT_DP, or -1. */
    int dotAt(float x, float y) {
        int w = getWidth(); if (w <= 0 || m == null) return -1;
        float density = getResources().getDisplayMetrics().density, best = dp(getContext(), DOT_HIT_DP); int hit = -1;
        for (int k = 0; k < m.dots.size(); k++) {
            float[] xy = LaneRingLayout.dotXY(m, w, density, labels, pn, k); if (xy == null) continue;
            float d = (float) Math.hypot(x - xy[0], y - xy[1]);
            if (d <= best) { best = d; hit = k; }
        }
        return hit;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); return true; }
        if (e.getAction() == MotionEvent.ACTION_UP && tap != null && Math.hypot(e.getX() - downX, e.getY() - downY) < dp(getContext(), 10f)) {
            int k = dotAt(e.getX(), e.getY());
            if (k >= 0) { tap.onDot(m.dots.get(k).name); performClick(); }
            else if (Math.hypot(e.getX() - getWidth() / 2f, e.getY() - getHeight() / 2f) < 0.34f * getWidth()) { tap.onSphere(); performClick(); }
            return true;
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    /** The last seven nights' Recovery, oldest first, as bars; NaN = not scored (no bar). Lines at the low / high cut-offs. */
    static final class RecBars extends View {
        private final double[] v; private final String[] lab;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RecBars(Context c, double[] v, String[] lab) { super(c); this.v = v; this.lab = lab; }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) dp(getContext(), 120f)); }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight(), n = v.length; if (n == 0 || w <= 0) return;
            float top = dp(getContext(), 14f), bot = h - dp(getContext(), 18f), plot = bot - top, slot = w / (float) n, bw = slot * 0.56f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, dp(getContext(), 0.8f))); p.setColor(0x33FFFFFF);
            float yLo = bot - (float) (RingRules.REC_LOW_FROM / 100.0) * plot, yHi = bot - (float) (RingRules.REC_HIGH_FROM / 100.0) * plot;
            cv.drawLine(0, yLo, w, yLo, p); cv.drawLine(0, yHi, w, yHi, p);
            p.setStyle(Paint.Style.FILL); p.setTextSize(dp(getContext(), 10f)); p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < n; i++) {
                float cx = slot * (i + 0.5f);
                if (!Double.isNaN(v[i])) {
                    float y = bot - (float) (Math.max(0.0, Math.min(100.0, v[i])) / 100.0) * plot;
                    p.setColor(DailyViews.recoveryColor(v[i])); cv.drawRoundRect(cx - bw / 2f, y, cx + bw / 2f, bot, dp(getContext(), 3f), dp(getContext(), 3f), p);
                    p.setColor(INK); cv.drawText(String.valueOf(Math.round(v[i])), cx, y - dp(getContext(), 3f), p);
                }
                p.setColor(MUT); cv.drawText(i < lab.length ? lab[i] : "", cx, h - dp(getContext(), 4f), p);
            }
        }
    }
}
