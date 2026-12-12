package com.noop.mgecg;

// FILE VERSION 0.133.0 (12 Dec 2026): NEW. The small drawing views of the live heart-rate page (his mix of the mock-ups, 12 Dec 12:44): Strip (the 5-minute strip in a tile: a range bar,
//   a line, ticks or spans), Graph (the 5-minute heart-rate graph, also the HRV graph of the Calm tab) and Pacer (the Calm tab's breathing ball: the same sphere the ring uses, scaled
//   round its centre so its cached bitmaps are reused, 4 s in and 6 s out). All draw from numbers LiveHist prepares; nothing is stored.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import static com.noop.mgecg.HealthViews.*;

final class LiveCharts {
    private LiveCharts() {}

    static int alpha(int col, float a) { return (Math.round(255f * Math.max(0f, Math.min(1f, a))) << 24) | (col & 0x00FFFFFF); }

    /** The strip under a tile's value: kind RANGE (min-max bar, the average and now), LINE (the series), TICKS (gold ticks), SPANS (spells). The window is 300 s ending now. */
    static final class Strip extends View {
        static final int RANGE = 0, LINE = 1, TICKS = 2, SPANS = 3;
        static final double WIN_S = 300.0;
        private final int kind, color; private final float d;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
        private List<double[]> pts = new ArrayList<>(); private List<Double> ticks = new ArrayList<>(); private List<double[]> spans = new ArrayList<>();
        private double lo, hi, avg = Double.NaN, now = Double.NaN;

        Strip(Context c, int kind, int color) { super(c); this.kind = kind; this.color = color; d = c.getResources().getDisplayMetrics().density; }

        void setRange(double lo, double hi, double avg, double now) { this.lo = lo; this.hi = hi; this.avg = avg; this.now = now; invalidate(); }
        void setLine(List<double[]> pts) { this.pts = pts == null ? new ArrayList<double[]>() : pts; invalidate(); }
        void setTicks(List<Double> t) { ticks = t == null ? new ArrayList<Double>() : t; invalidate(); }
        void setSpans(List<double[]> s) { spans = s == null ? new ArrayList<double[]>() : s; invalidate(); }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), mid = h / 2f; if (w <= 0f || h <= 0f) return;
            p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            if (kind == RANGE) {
                p.setStrokeWidth(3f * d); p.setColor(0x26FFFFFF); cv.drawLine(3f * d, mid, w - 3f * d, mid, p);
                if (Double.isNaN(now) || hi <= 0) return;
                double a = lo - 6, b = hi + 6; float x0 = 3f * d, ww = w - 6f * d;
                p.setStrokeWidth(8f * d); p.setColor(alpha(color, 0.45f)); cv.drawLine(x0 + (float) ((lo - a) / (b - a)) * ww, mid, x0 + (float) ((hi - a) / (b - a)) * ww, mid, p);
                if (!Double.isNaN(avg)) { p.setStrokeWidth(1.4f * d); p.setColor(0x99FFFFFF); float xa = x0 + (float) ((avg - a) / (b - a)) * ww; cv.drawLine(xa, mid - 7f * d, xa, mid + 7f * d, p); }
                float xn = x0 + (float) ((now - a) / (b - a)) * ww;
                p.setStyle(Paint.Style.FILL); p.setColor(alpha(color, 0.30f)); cv.drawCircle(xn, mid, 5.5f * d, p); p.setColor(color); cv.drawCircle(xn, mid, 3.6f * d, p);
            } else if (kind == LINE) {
                if (pts.size() < 2) return;
                double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE; for (double[] q : pts) { mn = Math.min(mn, q[1]); mx = Math.max(mx, q[1]); }
                double pad = (mx - mn) * 0.25 + 0.5; mn -= pad; mx += pad;
                path.reset(); boolean first = true; double[] lastP = null;
                for (double[] q : pts) {
                    float x = (float) ((q[0] + WIN_S) / WIN_S) * w, y = (float) (h - (q[1] - mn) / (mx - mn) * h);
                    if (lastP != null && q[0] - lastP[0] > 20.0) first = true;
                    if (first) path.moveTo(x, y); else path.lineTo(x, y);
                    first = false; lastP = q;
                }
                p.setStrokeWidth(1.8f * d); p.setColor(color); cv.drawPath(path, p);
                double[] e = pts.get(pts.size() - 1);
                float ex = (float) ((e[0] + WIN_S) / WIN_S) * w, ey = (float) (h - (e[1] - mn) / (mx - mn) * h);
                p.setStyle(Paint.Style.FILL); p.setColor(alpha(color, 0.25f)); cv.drawCircle(ex, ey, 6.5f * d, p); p.setColor(color); cv.drawCircle(ex, ey, 3.6f * d, p);
            } else {
                p.setStrokeWidth(1f * d); p.setColor(0x22FFFFFF); cv.drawLine(0f, mid, w, mid, p);
                if (kind == TICKS) {
                    p.setStrokeWidth(3f * d); p.setColor(color);
                    for (double t : ticks) { float x = (float) ((t + WIN_S) / WIN_S) * w; cv.drawLine(x, 3f * d, x, h - 3f * d, p); }
                } else {
                    p.setStyle(Paint.Style.FILL); p.setColor(color);
                    for (double[] s : spans) { float a = (float) ((s[0] + WIN_S) / WIN_S) * w, b = Math.max(a + 3f * d, (float) ((s[1] + WIN_S) / WIN_S) * w); cv.drawRoundRect(a, 3f * d, b, h - 3f * d, 3f * d, 3f * d, p); }
                }
            }
        }
    }

    /** A line graph with a y scale, optional movement spans and early-beat ticks, a footer line and the window's two end labels. Window = seconds before now (win). */
    static final class Graph extends View {
        private final int color; private final float d;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path(), fill = new Path();
        private List<double[]> pts = new ArrayList<>(), spans = new ArrayList<>(); private List<Double> ticks = new ArrayList<>();
        private double win = 300.0, lo = 50, hi = 100, avg = Double.NaN; private String left = "5 min ago", foot = "", empty = "";
        private Shader sh; private int shH = -1;

        Graph(Context c, int color) {
            super(c); this.color = color; d = c.getResources().getDisplayMetrics().density;
            tx.setTypeface(font(c, 400)); tx.setColor(MUT);
        }

        /** pts = {seconds before now, value}; the y range is chosen from them (pad 6 for a rate, 4 for others via pad). */
        void setData(List<double[]> pts, List<double[]> spans, List<Double> ticks, double win, double pad, double avg, String left, String foot, String empty) {
            this.pts = pts == null ? new ArrayList<double[]>() : pts; this.spans = spans == null ? new ArrayList<double[]>() : spans; this.ticks = ticks == null ? new ArrayList<Double>() : ticks;
            this.win = Math.max(30.0, win); this.avg = avg; this.left = left == null ? "" : left; this.foot = foot == null ? "" : foot; this.empty = empty == null ? "" : empty;
            double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE; for (double[] q : this.pts) { mn = Math.min(mn, q[1]); mx = Math.max(mx, q[1]); }
            if (mn <= mx) { lo = mn - pad; hi = mx + pad; } else { lo = 50; hi = 100; }
            if (hi - lo < 10) { double m = (hi + lo) / 2; lo = m - 5; hi = m + 5; }
            invalidate();
        }

        private float sp(float v) { return v * getResources().getDisplayMetrics().scaledDensity; }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(); if (w <= 0f || h <= 0f) return;
            float x0 = 34f * d, x1 = w - 6f * d, y0 = 6f * d, y1 = h - 30f * d, pw = x1 - x0, ph = y1 - y0;
            tx.setTextSize(sp(11f));
            if (pts.size() < 2) {
                tx.setTextAlign(Paint.Align.CENTER); tx.setTextSize(sp(12.5f)); cv.drawText(empty.length() > 0 ? empty : "Waiting for live beats", w / 2f, h / 2f, tx); return;
            }
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            for (double[] s : spans) { float a = x0 + (float) ((s[0] + win) / win) * pw, b = x0 + (float) ((s[1] + win) / win) * pw; if (b < x0 || a > x1) continue; p.setColor(alpha(0xFFFF9F43, 0.13f)); cv.drawRect(Math.max(x0, a), y0, Math.min(x1, b), y1, p); }
            double step = (hi - lo) <= 30 ? 5 : (hi - lo) <= 60 ? 10 : (hi - lo) <= 120 ? 20 : 50;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1f * d); tx.setTextAlign(Paint.Align.RIGHT);
            for (double v = Math.ceil(lo / step) * step; v <= hi; v += step) {
                float y = y1 - (float) ((v - lo) / (hi - lo)) * ph;
                p.setColor(0x14FFFFFF); cv.drawLine(x0, y, x1, y, p); cv.drawText(String.valueOf(Math.round(v)), x0 - 6f * d, y + 4f * d, tx);
            }
            path.reset(); fill.reset(); boolean first = true; double[] lp = null; float lastX = x0;
            for (double[] q : pts) {
                float x = x0 + (float) ((q[0] + win) / win) * pw, y = y1 - (float) ((q[1] - lo) / (hi - lo)) * ph;
                if (x < x0) continue;
                if (lp != null && q[0] - lp[0] > 20.0) { fill.lineTo(lastX, y1); fill.close(); first = true; }      // a gap of over 20 s: the stroke and the fill both break
                if (first) { path.moveTo(x, y); fill.moveTo(x, y1); fill.lineTo(x, y); } else { path.lineTo(x, y); fill.lineTo(x, y); }
                first = false; lp = q; lastX = x;
            }
            if (lp != null) {
                fill.lineTo(lastX, y1); fill.close();
                if (sh == null || shH != (int) h) { sh = new LinearGradient(0f, y0, 0f, y1, alpha(color, 0.28f), alpha(color, 0f), Shader.TileMode.CLAMP); shH = (int) h; }
                p.setStyle(Paint.Style.FILL); p.setShader(sh); cv.drawPath(fill, p); p.setShader(null);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            if (!Double.isNaN(avg)) { float y = y1 - (float) ((avg - lo) / (hi - lo)) * ph; p.setStrokeWidth(1f * d); p.setColor(0x55FFFFFF); cv.drawLine(x0, y, x1, y, p); }
            p.setStrokeWidth(2.2f * d); p.setColor(color); cv.drawPath(path, p);
            p.setStrokeWidth(2.2f * d); p.setColor(0xFFF2B35B);
            for (double t : ticks) { float x = x0 + (float) ((t + win) / win) * pw; if (x >= x0) cv.drawLine(x, y1 - 10f * d, x, y1, p); }
            if (lp != null) {
                float ex = x0 + (float) ((lp[0] + win) / win) * pw, ey = y1 - (float) ((lp[1] - lo) / (hi - lo)) * ph;
                p.setStyle(Paint.Style.FILL); p.setColor(alpha(color, 0.25f)); cv.drawCircle(ex, ey, 6.5f * d, p); p.setColor(color); cv.drawCircle(ex, ey, 3.6f * d, p);
            }
            tx.setTextSize(sp(11f)); float ty = h - 8f * d;
            float footW = 0f;
            if (foot.length() > 0) { tx.setTextSize(sp(11.5f)); footW = tx.measureText(foot); tx.setTextSize(sp(11f)); }
            float leftW = left.length() > 0 ? tx.measureText(left) : 0f, nowW = tx.measureText("now"), mid = (x0 + x1) / 2f;
            boolean leftFits = footW == 0f || mid - footW / 2f >= x0 + leftW + 8f * d;      // at a large font size the foot would run into the left label: the foot is the more useful, the label goes
            boolean nowFits = footW == 0f || mid + footW / 2f <= x1 - nowW - 8f * d;
            if (leftFits) { tx.setTextAlign(Paint.Align.LEFT); cv.drawText(left, x0, ty, tx); }
            if (nowFits) { tx.setTextAlign(Paint.Align.RIGHT); cv.drawText("now", x1, ty, tx); }
            if (foot.length() > 0) { tx.setTextAlign(Paint.Align.CENTER); tx.setColor(INK); tx.setTextSize(sp(11.5f)); cv.drawText(foot, mid, ty, tx); tx.setColor(MUT); }
        }
    }

    /** The Calm tab's breathing ball: two guide circles (full and empty), the sphere between them, the word and the seconds left. Animates only while run(true). */
    static final class Pacer extends View {
        private final LaneRingView.Painter pn; private final float d; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<LaneRingLayout.Op> ball = new ArrayList<>();
        private boolean running; private long startMs;

        Pacer(Context c) {
            super(c); pn = new LaneRingView.Painter(c); d = c.getResources().getDisplayMetrics().density;
            tx.setTypeface(font(c, 400)); tx.setTextAlign(Paint.Align.CENTER);
        }

        /** Starts (from = the moment Calm began, so the first breath is an in-breath) or stops the animation. */
        void run(boolean on, long fromMs) { running = on; startMs = fromMs; invalidate(); }

        @Override protected void onDetachedFromWindow() { running = false; super.onDetachedFromWindow(); }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(); if (w <= 0f || h <= 0f) return;
            float cx = w / 2f, cy = h / 2f, rOut = Math.min(w, h) / 2f - 4f * d, rIn = 0.56f * rOut;
            long since = running ? System.currentTimeMillis() - startMs : 0L;
            float sz = running ? LiveHist.paceSize(since) : 0.5f;
            p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f * d);
            p.setColor(0x40FFFFFF); cv.drawCircle(cx, cy, rOut, p); p.setColor(0x22FFFFFF); cv.drawCircle(cx, cy, rIn, p);
            ball.clear(); LaneRingLayout.Op o = new LaneRingLayout.Op(); o.kind = LaneRingLayout.SPHERE; o.x0 = cx; o.y0 = cy; o.r = rOut * 0.97f; o.frac = 1f; o.col = LiveCalc.C_BR; ball.add(o);
            float s = (rIn + (rOut - rIn) * sz) / rOut;
            cv.save(); cv.scale(s, s, cx, cy); pn.draw(cv, ball, 0f, 0f); cv.restore();
            tx.setColor(INK); tx.setTextSize(26f * getResources().getDisplayMetrics().scaledDensity); cv.drawText(running ? LiveHist.paceWord(since) : "Calm", cx, cy, tx);
            if (running) { tx.setColor(MUT); tx.setTextSize(15f * getResources().getDisplayMetrics().scaledDensity); cv.drawText(LiveHist.paceLeft(since) + " s", cx, cy + 26f * d, tx); }
            if (running) postInvalidateOnAnimation();
        }
    }
}
