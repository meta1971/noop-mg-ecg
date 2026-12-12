package com.noop.mgecg;

// FILE VERSION 0.133.0 (12 Dec 2026): the band words and numbers written along the bands are gone (about 5 sp on a dark strip: he could not read them, 12 Dec 12:30); the numbers are the tiles under
//   the ring now (LiveUi). The ring keeps its lane letters. New setLit(lane): a tapped tile lights its band (the other bands keep a fifth of their alpha, the lit one is ringed in its colour).
// FILE VERSION 0.132.0 (12 Dec 2026): NEW. The big ring of the live heart-rate screen. The ring itself is drawn by the same code as every ring page (LaneRingView.Painter:
//   LaneRingLayout.render + SphereRing), so it looks like the Rest ring; this view adds two things: (1) the ball swells about 5.5 % on each beat (the canvas is scaled
//   round the ball's centre, so the sphere's cached bitmaps are reused; no other ring draws through here) and (2) each band's word and live number are written along the
//   band (the word just after the gap reading clockwise, the number at the bottom reading left to right), each on a dark strip so it reads over the moving blocks.
//   Review: everything but the ball is drawn once per model (once a second) into a bitmap; a pulse frame draws the scaled ball and that bitmap, and frames stop
//   once the swell is under 0.2 %.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import static com.noop.mgecg.HealthViews.*;

final class LiveHrRing extends View {
    private LaneRingLayout.Model m;
    private final LaneRingView.Painter pn;
    private List<LaneRingLayout.Op> ball = new ArrayList<>(), rest = new ArrayList<>();
    private int kPx = -1; private boolean dirty = true;
    private android.graphics.Bitmap cache; private Canvas cacheCv;
    private long pulseAt = 0L; private int pulseMs = 800;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int lit = -1;      // the band lit by a tapped tile (-1 = all)

    LiveHrRing(Context c) {
        super(c);
        pn = new LaneRingView.Painter(c);
    }

    /** A new model (the six bands, the ball's number). */
    void setModel(LaneRingLayout.Model model) {
        m = model; dirty = true;
        if (m != null && m.desc.length() > 0) setContentDescription(m.desc);
        invalidate();
    }

    /** Lights one band (0-5, inside out) and dims the others; -1 lights all again. */
    void setLit(int lane) { if (lane == lit) return; lit = lane; dirty = true; invalidate(); }

    /** Start one swell of the ball lasting one beat interval (ms). */
    void pulse(int rrMs) {
        pulseAt = SystemClock.uptimeMillis(); pulseMs = Math.max(300, Math.min(2000, rrMs));
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }

    @Override protected void onDraw(Canvas cv) {
        int px = getWidth(); if (px <= 0 || m == null) return;
        if (dirty || px != kPx || cache == null) {
            List<LaneRingLayout.Op> ops = pn.render(m, px, true);
            ball = new ArrayList<>(); rest = new ArrayList<>();
            for (LaneRingLayout.Op o : ops) (o.kind == LaneRingLayout.SPHERE ? ball : rest).add(o);
            try { lightBand(null, rest, px, false); } catch (Throwable ignored) { }
            if (cache == null || cache.getWidth() != px) {
                if (cache != null) cache.recycle();
                cache = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888); cacheCv = new Canvas(cache);
            }
            cache.eraseColor(0);
            pn.draw(cacheCv, rest, 0f, 0f);
            try { lightBand(cacheCv, rest, px, true); } catch (Throwable ignored) { }
            kPx = px; dirty = false;
        }
        long el = SystemClock.uptimeMillis() - pulseAt;
        float s = pulseAt > 0L ? LiveCalc.pulseScale(el / (double) pulseMs) : 1f;
        if (!ball.isEmpty()) {
            cv.save();
            LaneRingLayout.Op b0 = ball.get(0);
            if (s != 1f) cv.scale(s, s, b0.x0, b0.y0);
            pn.draw(cv, ball, 0f, 0f);
            cv.restore();
        }
        cv.drawBitmap(cache, 0f, 0f, null);
        if (pulseAt > 0L && el < pulseMs && (el < 0.2 * pulseMs || s > 1.002f)) postInvalidateDelayed(33L);
    }

    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); if (cache != null) { cache.recycle(); cache = null; cacheCv = null; } }

    /** Dims every band but the lit one (ARC / LINE ops of the other lanes keep a fifth of their alpha) and rings the lit band; lane = nearest lane radius (LaneRingLayout.geom, as render used it). */
    private void lightBand(Canvas cv, List<LaneRingLayout.Op> ops, int px, boolean outline) {
        int nl = m.lanes.length; if (lit < 0 || lit >= nl) return;
        float density = getResources().getDisplayMetrics().density, half = px / 2f;
        float labelPx = Math.min(pn.sp(10.5f), 0.085f * half);
        LaneRingLayout.Geom g = LaneRingLayout.geom(half, density, labelPx, m.slots(), m.page);
        if (g.laneR.length < nl) return;
        if (!outline) {
            for (LaneRingLayout.Op o : ops) {
                float r;
                if (o.kind == LaneRingLayout.ARC) r = o.r;
                else if (o.kind == LaneRingLayout.LINE) r = (float) Math.hypot((o.x0 + o.x1) / 2f - half, (o.y0 + o.y1) / 2f - half);
                else continue;
                int k = -1; float best = 0.6f * g.pitch;
                for (int i = 0; i < nl; i++) { float dd = Math.abs(g.laneR[i] - r); if (dd < best) { best = dd; k = i; } }
                if (k < 0 || k == lit) continue;
                int a = (o.col >>> 24) & 0xFF; o.col = (Math.round(a * 0.2f) << 24) | (o.col & 0x00FFFFFF);
            }
            return;
        }
        ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(Math.max(1f, 1.6f * density)); ring.setColor((0xE6 << 24) | (m.lanes[lit].col & 0x00FFFFFF));
        cv.drawCircle(half, half, g.laneR[lit] + 0.62f * g.pitch, ring); cv.drawCircle(half, half, g.laneR[lit] - 0.62f * g.pitch, ring);
    }
}
