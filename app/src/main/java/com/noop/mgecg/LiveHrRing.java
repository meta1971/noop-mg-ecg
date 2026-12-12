package com.noop.mgecg;

// FILE VERSION 0.132.0 (12 Dec 2026): NEW. The big ring of the live heart-rate screen. The ring itself is drawn by the same code as every ring page (LaneRingView.Painter:
//   LaneRingLayout.render + SphereRing), so it looks like the Rest ring; this view adds two things: (1) the ball swells about 5.5 % on each beat (the canvas is scaled
//   round the ball's centre, so the sphere's cached bitmaps are reused; no other ring draws through here) and (2) each band's word and live number are written along the
//   band (the word just after the gap reading clockwise, the number at the bottom reading left to right), each on a dark strip so it reads over the moving blocks.
//   Review: everything but the ball is drawn once per model (once a second) into a bitmap; a pulse frame draws the scaled ball and that bitmap, and frames stop
//   once the swell is under 0.2 %.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import static com.noop.mgecg.HealthViews.*;

final class LiveHrRing extends View {
    private LaneRingLayout.Model m;
    private String[] words = new String[0], vals = new String[0];
    private final LaneRingView.Painter pn;
    private List<LaneRingLayout.Op> ball = new ArrayList<>(), rest = new ArrayList<>();
    private int kPx = -1; private boolean dirty = true;
    private android.graphics.Bitmap cache; private Canvas cacheCv;
    private long pulseAt = 0L; private int pulseMs = 800;
    private final Paint back = new Paint(Paint.ANTI_ALIAS_FLAG), word = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(); private final RectF oval = new RectF(); private final Rect tb = new Rect();

    LiveHrRing(Context c) {
        super(c);
        pn = new LaneRingView.Painter(c);
        back.setStyle(Paint.Style.STROKE); back.setStrokeCap(Paint.Cap.ROUND); back.setColor(0xDE0B0E13);
        word.setTypeface(font(c, 600)); word.setLetterSpacing(0.10f); word.setTextAlign(Paint.Align.LEFT);
    }

    /** A new model and band words / numbers (same order as the model's lanes). */
    void setModel(LaneRingLayout.Model model, String[] w, String[] v) {
        m = model; words = w == null ? new String[0] : w; vals = v == null ? new String[0] : v; dirty = true;
        if (m != null && m.desc.length() > 0) setContentDescription(m.desc);
        invalidate();
    }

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
            if (cache == null || cache.getWidth() != px) {
                if (cache != null) cache.recycle();
                cache = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888); cacheCv = new Canvas(cache);
            }
            cache.eraseColor(0);
            pn.draw(cacheCv, rest, 0f, 0f);
            try { bandWords(cacheCv, px); } catch (Throwable ignored) { }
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

    /** The band words: lane radii and pitch from LaneRingLayout.geom with the same arguments render used (page ring, labels on). */
    private void bandWords(Canvas cv, int px) {
        int nl = m.lanes.length; if (nl == 0) return;
        float density = getResources().getDisplayMetrics().density, half = px / 2f, cx = half, cy = half;
        float labelPx = Math.min(pn.sp(10.5f), 0.085f * half);
        LaneRingLayout.Geom g = LaneRingLayout.geom(half, density, labelPx, m.slots(), m.page);
        float pitch = g.pitch, size = Math.min(0.64f * pitch, pn.sp(8.5f));
        if (size < 4f * density * 0.9f) return;      // too small to read: leave the bands bare
        word.setTextSize(size);
        word.getTextBounds("H", 0, 1, tb);
        float capH = tb.height();
        back.setStrokeWidth(0.90f * pitch);
        float start = StageRingLayout.GAP_DEG / 2f + 4f;
        for (int k = 0; k < nl && k < g.laneR.length; k++) {
            float r = g.laneR[k];
            oval.set(cx - r, cy - r, cx + r, cy + r);
            int col = m.lanes[k].col;
            if (k < words.length && words[k] != null && words[k].length() > 0) text(cv, words[k], r, pitch, capH, start, true, col);
            if (k < vals.length && vals[k] != null && vals[k].length() > 0) text(cv, vals[k], r, pitch, capH, 180f, false, INK);
        }
    }

    /** top: starts at ring degree at and reads clockwise; else centred on ring degree at (the bottom) and reads left to right (anticlockwise). */
    private void text(Canvas cv, String s, float r, float pitch, float capH, float at, boolean top, int col) {
        float tw = word.measureText(s), span = (float) Math.toDegrees(tw / r), pad = (float) Math.toDegrees(0.55f * pitch / r);
        float d0 = top ? at : at - span / 2f, d1 = d0 + span;
        cv.drawArc(oval, StageRingLayout.android(d0 - pad), span + 2f * pad, false, back);
        path.reset();
        if (top) path.addArc(oval, StageRingLayout.android(d0), span);
        else path.addArc(oval, StageRingLayout.android(d1), -span);
        word.setColor(col);
        cv.drawTextOnPath(s, path, 0f, capH / 2f, word);
    }
}
