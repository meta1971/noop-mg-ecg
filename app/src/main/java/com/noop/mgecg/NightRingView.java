package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026): NEW. The night ring on Rest, on the Sleep ring page and on Today's LAST NIGHT card (replaces DotRing.UnitRingView with RingUnits.sleep there): the sleep SPHERE as
//   before (SphereRing.drawScore, the same colour and seed, lit to your sleep need with its heart trace and spark) with the night drawn round it as a RADIAL HYPNOGRAM (StageRingLayout): four lanes,
//   deep nearest the sphere, then light, REM and awake outermost, each stage in its own colour-blind-safe hue on a faint track of its own; blocks under StageRingLayout.SURE_MIN confidence are
//   striped in the same hue; thin radial steps join the lanes where the stage changes; clock-hour ticks round the outside (numbered when labels is on), bedtime just right of 12 o'clock and
//   waking just left of it, with their times; the lane initials in the gap at the top. Hour and time labels are in sp (they follow the text-size setting). Drawn with plain arcs and lines (no
//   bitmaps beyond the sphere's own cached layers); if the sphere fails a thin arc is drawn instead, the lanes always. Display only.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.View;

import java.util.List;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class NightRingView extends View {
    private final String big, label, sub; private final float frac; private final int color;
    private final List<StageRingLayout.Block> blocks; private final long bed, end; private final boolean labels;
    private final SphereRing.Trace trace = new SphereRing.Trace();
    private boolean sphereFailed;
    private int kPx = -1; private StageRingLayout.Geometry g; private List<StageRingLayout.Tick> ticks; private float labelPx;
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    /** big / label / sub: the words in the sphere (as UnitRingView); frac: the sphere's lit share (sleep against need); color: the sphere's colour; blocks from bed to end; labels: numbered hours (off on Today's small card). */
    NightRingView(Context c, String big, String label, String sub, float frac, int color, List<StageRingLayout.Block> blocks, long bed, long end, boolean labels) {
        super(c);
        this.big = big == null ? "—" : big; this.label = label == null ? "" : label; this.sub = sub == null ? "" : sub;
        this.frac = SphereRing.clamp01(frac); this.color = color; this.blocks = blocks; this.bed = bed; this.end = end; this.labels = labels;
        arc.setStyle(Paint.Style.STROKE); arc.setStrokeCap(Paint.Cap.BUTT);
        line.setStyle(Paint.Style.STROKE); line.setStrokeCap(Paint.Cap.ROUND);
        txt.setTextAlign(Paint.Align.CENTER);
        setContentDescription(StageRingLayout.describe(this.big, bed, end, StageRingLayout.secs(blocks), TimeZone.getDefault()));
    }

    @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }

    private float sp(float v) { return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics()); }

    private static void fit(Paint p, String s, float maxW, float size) {
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > maxW && w > 0f) p.setTextSize(size * maxW / w);
    }

    private void layout(int px, float density) {
        if (px == kPx && g != null) return;
        float half = px / 2f;
        labelPx = labels ? Math.min(sp(10.5f), 0.085f * half) : 0f;
        g = StageRingLayout.geometry(half, density, labelPx);
        ticks = StageRingLayout.ticks(bed, end, TimeZone.getDefault());
        if (labels && !ticks.isEmpty()) {
            txt.setTextSize(labelPx); txt.setTypeface(font(getContext(), 400));
            float lw = txt.measureText("00"), perHour = (float) (Math.PI * g.labelR * (360f - StageRingLayout.GAP_DEG) / 180f * 3600.0 / Math.max(1L, end - bed));
            float[] pos = new float[ticks.size()];
            for (int k = 0; k < pos.length; k++) pos[k] = (float) (Math.PI * g.labelR * StageRingLayout.deg(ticks.get(k).ts, bed, end) / 180f);
            float lo = (float) (Math.PI * g.labelR * StageRingLayout.GAP_DEG / 2f / 180f), hi = (float) (Math.PI * g.labelR * (360f - StageRingLayout.GAP_DEG / 2f) / 180f);
            StageRingLayout.label(ticks, pos, perHour, lw, lo, hi, txt.measureText("00:00") + 0.6f * lw);
        }
        kPx = px;
    }

    private void band(Canvas cv, float cx, float cy, float r, float d0, float d1) {
        float sw = Math.max(0.6f, d1 - d0);
        oval.set(cx - r, cy - r, cx + r, cy + r);
        cv.drawArc(oval, StageRingLayout.android(d0), sw, false, arc);
    }

    @Override protected void onDraw(Canvas cv) {
        Context c = getContext();
        int px = getWidth(); if (px <= 0) return;
        float density = getResources().getDisplayMetrics().density;
        layout(px, density);
        float cx = px / 2f, cy = px / 2f, R = g.sphereR;
        // 1. the sphere, as every ring: lit to the need, its heart trace and spark
        boolean sphere = false;
        if (!sphereFailed) {
            boolean small = R / Math.max(0.5f, density) < 60f;
            try { sphere = SphereRing.drawScore(cv, density, cx, cy, R, frac, color, 0x0B1600L + (color & 0xFFFF), small ? SphereRing.BEATS_TODAY : SphereRing.BEATS_PAGE, small ? SphereRing.AMP_TODAY : SphereRing.AMP_PAGE, trace); }
            catch (Throwable e) { sphereFailed = true; sphere = false; }
        }
        if (!sphere) {
            arc.setPathEffect(null); arc.setStrokeWidth(dp(c, 3f)); arc.setColor(0x1FFFFFFF);
            band(cv, cx, cy, R - dp(c, 2f), 0f, 360f);
            if (frac > 0.004f) { arc.setColor(color); band(cv, cx, cy, R - dp(c, 2f), 0f, 360f * frac); }
        }
        float g0 = StageRingLayout.GAP_DEG / 2f, g1 = 360f - StageRingLayout.GAP_DEG / 2f;
        // 2. the lanes' own faint tracks
        arc.setPathEffect(null); arc.setStrokeWidth(g.band);
        for (int k = 0; k < 4; k++) { arc.setColor(DotRing.withA(StageRingLayout.COL[StageRingLayout.LANE_STAGE[k]], StageRingLayout.GUIDE_ALPHA)); band(cv, cx, cy, g.laneR[k], g0, g1); }
        if (blocks != null) {
            // 3. a soft glow under every block
            arc.setStrokeWidth(g.band * 2.1f);
            for (StageRingLayout.Block b : blocks) {
                if (!StageRingLayout.valid(b.stage)) continue;
                arc.setColor(DotRing.withA(StageRingLayout.color(b.stage), StageRingLayout.GLOW_ALPHA * (b.sure() ? 1f : 0.5f)));
                band(cv, cx, cy, g.radius(b.stage), StageRingLayout.deg(b.start, bed, end), StageRingLayout.deg(b.end, bed, end));
            }
            // 4. the hypnogram's steps between lanes
            line.setStrokeWidth(Math.max(1f, dp(c, 1f))); line.setColor(DotRing.withA(0xFFFFFFFF, StageRingLayout.STEP_ALPHA));
            for (long[] s : StageRingLayout.steps(blocks)) {
                double a = Math.toRadians(StageRingLayout.android(StageRingLayout.deg(s[0], bed, end)));
                float r0 = g.radius((int) s[1]), r1 = g.radius((int) s[2]);
                cv.drawLine(cx + (float) (r0 * Math.cos(a)), cy + (float) (r0 * Math.sin(a)), cx + (float) (r1 * Math.cos(a)), cy + (float) (r1 * Math.sin(a)), line);
            }
            // 5. the blocks: solid, or striped in the same hue where the estimate is less certain
            float on = Math.max(dp(c, 1.6f), 0.30f * g.pitch), off = Math.max(dp(c, 1.3f), 0.22f * g.pitch);
            DashPathEffect stripes = new DashPathEffect(new float[] { on, off }, 0f);
            arc.setStrokeWidth(g.band);
            for (StageRingLayout.Block b : blocks) {
                if (!StageRingLayout.valid(b.stage)) continue;
                int col = StageRingLayout.color(b.stage); float r = g.radius(b.stage), d0 = StageRingLayout.deg(b.start, bed, end), d1 = StageRingLayout.deg(b.end, bed, end);
                if (b.sure()) { arc.setPathEffect(null); arc.setColor(DotRing.withA(col, StageRingLayout.BAND_ALPHA)); band(cv, cx, cy, r, d0, d1); }
                else {
                    arc.setPathEffect(null); arc.setColor(DotRing.withA(col, StageRingLayout.UNSURE_UNDER)); band(cv, cx, cy, r, d0, d1);
                    arc.setPathEffect(stripes); arc.setColor(DotRing.withA(col, StageRingLayout.STRIPE_ALPHA)); band(cv, cx, cy, r, d0, d1);
                }
            }
            arc.setPathEffect(null);
        }
        // 6. bedtime and waking: a mark across the lanes at each side of the gap, and their times
        line.setStrokeWidth(Math.max(1f, dp(c, 1.2f))); line.setColor(DotRing.withA(INK, 0.55f));
        for (float d : new float[] { g0, g1 }) {
            double a = Math.toRadians(StageRingLayout.android(d));
            float r0 = g.innerEdge(), r1 = g.tickOut;
            cv.drawLine(cx + (float) (r0 * Math.cos(a)), cy + (float) (r0 * Math.sin(a)), cx + (float) (r1 * Math.cos(a)), cy + (float) (r1 * Math.sin(a)), line);
        }
        // 7. clock hours
        line.setStrokeWidth(Math.max(1f, dp(c, 1f))); line.setColor(DotRing.withA(MUT, 0.75f));
        txt.setTypeface(font(c, 400));
        for (StageRingLayout.Tick t : ticks) {
            double a = Math.toRadians(StageRingLayout.android(StageRingLayout.deg(t.ts, bed, end)));
            float co = (float) Math.cos(a), si = (float) Math.sin(a);
            cv.drawLine(cx + g.tickIn * co, cy + g.tickIn * si, cx + g.tickOut * co, cy + g.tickOut * si, line);
            if (labels && t.label) { txt.setTextSize(labelPx); txt.setColor(UxKit.muted(c, MUT)); txt.setTextAlign(Paint.Align.CENTER); cv.drawText(StageRingLayout.hh(t.hour), cx + g.labelR * co, cy + g.labelR * si + labelPx * 0.36f, txt); }
        }
        if (labels) {
            TimeZone tz = TimeZone.getDefault();
            txt.setTextSize(labelPx); txt.setColor(INK);
            float y = cy - g.labelR + labelPx * 0.36f, dx = (float) (g.labelR * Math.sin(Math.toRadians(g0)));
            txt.setTextAlign(Paint.Align.LEFT); cv.drawText(StageRingLayout.clock(bed, tz), cx + dx, y, txt);
            txt.setTextAlign(Paint.Align.RIGHT); cv.drawText(StageRingLayout.clock(end, tz), cx - dx, y, txt);
            // lane initials in the gap, each in its stage's colour
            float ls = Math.min(sp(9f), g.band * 1.15f);
            float gapW = (float) (g.laneR[0] * Math.toRadians(StageRingLayout.GAP_DEG));
            txt.setTextSize(ls); txt.setTypeface(font(c, 600)); txt.setTextAlign(Paint.Align.CENTER);
            if (ls >= dp(c, 6.5f) && txt.measureText("D") < 0.7f * gapW) {
                for (int k = 0; k < 4; k++) { int st = StageRingLayout.LANE_STAGE[k]; txt.setColor(DotRing.withA(StageRingLayout.COL[st], 0.95f)); cv.drawText(StageRingLayout.NAME[st].substring(0, 1), cx, cy - g.laneR[k] + ls * 0.36f, txt); }
            }
        }
        // 8. the words in the sphere (as UnitRingView)
        float maxW = 2f * R * 0.64f;
        Paint t = paint(INK); t.setTextAlign(Paint.Align.CENTER); t.setTypeface(font(c, 200)); fit(t, big, maxW, dp(c, 56));
        float bs = t.getTextSize();
        cv.drawText(big, cx, cy + bs * 0.34f, t);
        Paint cap = paint(MUT); cap.setTextAlign(Paint.Align.CENTER); cap.setTypeface(font(c, 600)); cap.setLetterSpacing(0.18f); fit(cap, label, maxW, dp(c, 11));
        cv.drawText(label, cx, cy - bs * 0.62f, cap);
        if (sub.length() > 0) { Paint sb = paint(MUT); sb.setTextAlign(Paint.Align.CENTER); sb.setTypeface(font(c, 400)); fit(sb, sub, maxW, dp(c, 13)); cv.drawText(sub, cx, cy + bs * 0.62f + sb.getTextSize() * 0.9f, sb); }
    }
}
