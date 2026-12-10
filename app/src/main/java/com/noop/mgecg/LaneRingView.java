package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026): (agent E) a LINE op with a dash (on > 0: the burn-rate ring's dotted risers) is drawn dashed; every other op is drawn exactly as before (solid lines
//   never had a dash, and the line paint is left without one after a dashed line).
// FILE VERSION 0.125.0 (8 Dec 2026): SPHERE ops with half 1 / 2 (the split daily sphere) are drawn clipped to the left / right half of the sphere, each with its own beat trace, and a fine line down the middle; whole
//   spheres (half 0) are drawn exactly as before.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): NEW. Draws a LaneRingLayout.Model: the Rest circle's layout for every ring (Recovery, Effort, Active, Sleep / Rest, Stress, Fatigue,
//   Heart Watch). It replays LaneRingLayout.render's operations with the Canvas calls and Paint settings NightRingView 0.122.0 used (one arc paint: stroke, butt cap, solid or the
//   stripe dash; one line paint: round cap; one text paint for ticks, gap words and initials; a fresh HealthViews.paint for each sphere word; the sphere by SphereRing.drawScore with
//   the same seed and beat rule, and the same thin-arc fallback). So the Rest ring (NightRingView, now a thin wrapper) draws as before by construction; proven op for op and in a
//   Java2D port (RINGBUILD/test), NOT checked on a phone. Display only; nothing here reads the disk.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.List;

import static com.noop.mgecg.HealthViews.*;

class LaneRingView extends View {
    final LaneRingLayout.Model m; final boolean labels;      // 0.125.0: package-private (DailySphereView reads them to find a tapped dot)
    final Painter pn;
    private int kPx = -1; private List<LaneRingLayout.Op> ops;

    /** labels: numbered ticks and the words round the ring (off on Today's small cards). */
    LaneRingView(Context c, LaneRingLayout.Model m, boolean labels) {
        super(c);
        this.m = m; this.labels = labels; this.pn = new Painter(c);
        if (m != null && m.desc.length() > 0) setContentDescription(m.desc);
    }

    @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }

    @Override protected void onDraw(Canvas cv) {
        int px = getWidth(); if (px <= 0 || m == null) return;
        if (px != kPx || ops == null) { ops = pn.render(m, px, labels); kPx = px; }
        pn.draw(cv, ops, 0f, 0f);
    }

    /** The Canvas side, shared with Today's grid (DailyViews.RingsView): measures text, renders a model and replays its operations at an offset. */
    static final class Painter implements LaneRingLayout.Measure {
        private final Context c;
        private final SphereRing.Trace trace = new SphereRing.Trace(), traceR = new SphereRing.Trace();
        private boolean sphereFailed;
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG), dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint meas = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private DashPathEffect dash; private float dashOn = -1f, dashOff = -1f;
        private DashPathEffect lineDash; private float lineOn = -1f, lineOff = -1f;      // 0.127.0: dashed LINE ops (none before; solid lines draw as before)

        Painter(Context c) {
            this.c = c;
            arc.setStyle(Paint.Style.STROKE); arc.setStrokeCap(Paint.Cap.BUTT);
            line.setStyle(Paint.Style.STROKE); line.setStrokeCap(Paint.Cap.ROUND);
            txt.setTextAlign(Paint.Align.CENTER);
            dot.setStyle(Paint.Style.FILL);
        }

        @Override public float sp(float v) { return android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics()); }

        @Override public float width(String s, float size, int weight, float ls) {
            meas.setTextSize(size); meas.setTypeface(font(c, weight)); meas.setLetterSpacing(ls);
            return meas.measureText(s);
        }

        List<LaneRingLayout.Op> render(LaneRingLayout.Model m, int px, boolean labels) {
            float density = c.getResources().getDisplayMetrics().density;
            return LaneRingLayout.render(m, px, density, labels, this, INK, MUT, UxKit.muted(c, MUT));
        }

        private void band(Canvas cv, float cx, float cy, float r, float d0, float d1) {
            float sw = Math.max(0.6f, d1 - d0);
            oval.set(cx - r, cy - r, cx + r, cy + r);
            cv.drawArc(oval, StageRingLayout.android(d0), sw, false, arc);
        }

        private static Paint.Align align(int a) { return a == LaneRingLayout.LEFT ? Paint.Align.LEFT : a == LaneRingLayout.RIGHT ? Paint.Align.RIGHT : Paint.Align.CENTER; }

        void draw(Canvas cv, List<LaneRingLayout.Op> ops, float ox, float oy) {
            if (ops == null) return;
            float density = c.getResources().getDisplayMetrics().density;
            boolean moved = ox != 0f || oy != 0f;
            if (moved) { cv.save(); cv.translate(ox, oy); }
            try {
                for (LaneRingLayout.Op o : ops) {
                    switch (o.kind) {
                        case LaneRingLayout.SPHERE: {
                            boolean sphere = false, clipped = o.half != 0;
                            if (clipped) { cv.save(); cv.clipRect(o.half == 1 ? o.x0 - o.r * 1.4f : o.x0, o.y0 - o.r * 1.4f, o.half == 1 ? o.x0 : o.x0 + o.r * 1.4f, o.y0 + o.r * 1.4f); }
                            try {
                                if (!sphereFailed) {
                                    boolean small = o.r / Math.max(0.5f, density) < 60f;
                                    try { sphere = SphereRing.drawScore(cv, density, o.x0, o.y0, o.r, o.frac, o.col, 0x0B1600L + (o.col & 0xFFFF), small ? SphereRing.BEATS_TODAY : SphereRing.BEATS_PAGE, small ? SphereRing.AMP_TODAY : SphereRing.AMP_PAGE, o.half == 2 ? traceR : trace); }
                                    catch (Throwable e) { sphereFailed = true; sphere = false; }
                                }
                                if (!sphere) {
                                    arc.setPathEffect(null); arc.setStrokeWidth(dp(c, 3f)); arc.setColor(0x1FFFFFFF);
                                    band(cv, o.x0, o.y0, o.r - dp(c, 2f), 0f, 360f);
                                    if (o.frac > 0.004f) { arc.setColor(o.col); band(cv, o.x0, o.y0, o.r - dp(c, 2f), 0f, 360f * o.frac); }
                                }
                            } finally { if (clipped) cv.restore(); }
                            if (o.half == 2) { line.setStrokeWidth(Math.max(1f, density)); line.setColor(0x33FFFFFF); cv.drawLine(o.x0, o.y0 - o.r * 0.96f, o.x0, o.y0 + o.r * 0.96f, line); }
                            break;
                        }
                        case LaneRingLayout.ARC: {
                            if (o.on > 0f) { if (dash == null || dashOn != o.on || dashOff != o.off) { dash = new DashPathEffect(new float[] { o.on, o.off }, 0f); dashOn = o.on; dashOff = o.off; } arc.setPathEffect(dash); }
                            else arc.setPathEffect(null);
                            arc.setStrokeWidth(o.w); arc.setColor(o.col);
                            band(cv, o.x0, o.y0, o.r, o.d0, o.d1);
                            break;
                        }
                        case LaneRingLayout.LINE: {
                            if (o.on > 0f) { if (lineDash == null || lineOn != o.on || lineOff != o.off) { lineDash = new DashPathEffect(new float[] { o.on, o.off }, 0f); lineOn = o.on; lineOff = o.off; } line.setPathEffect(lineDash); }      // 0.127.0: a dotted riser
                            line.setStrokeWidth(o.w); line.setColor(o.col); cv.drawLine(o.x0, o.y0, o.x1, o.y1, line);
                            if (o.on > 0f) line.setPathEffect(null);
                            break;
                        }
                        case LaneRingLayout.DOT: dot.setColor(o.col); cv.drawCircle(o.x0, o.y0, o.r, dot); break;
                        case LaneRingLayout.TEXT: {
                            if (o.words) { Paint t = paint(o.col); t.setTextAlign(align(o.align)); t.setTypeface(font(c, o.weight)); if (o.ls != 0f) t.setLetterSpacing(o.ls); t.setTextSize(o.size); cv.drawText(o.text, o.x0, o.y0, t); }
                            else { txt.setTextSize(o.size); txt.setTypeface(font(c, o.weight)); txt.setColor(o.col); txt.setTextAlign(align(o.align)); txt.setLetterSpacing(o.ls); cv.drawText(o.text, o.x0, o.y0, txt); }
                            break;
                        }
                        default: break;
                    }
                }
                arc.setPathEffect(null);
            } finally { if (moved) cv.restore(); }
        }
    }
}
