package com.noop.mgecg;

// FILE VERSION 0.126.0 (9 Dec 2026): the level / colour of a ring score is judged on the whole number the screens print (RingRules.shown), so the word and the number never disagree (66.6 printed 67 and read 'partly' before).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): RingsView: with lane models (setLanes) Today's grid goes 3 to a row (MOCK_R R3b: rings up to 100 dp, the number 18-25 dp) and each ring is
//   its page ring at Today size (LaneRingView's operations, no words round it), drawing the score lanes only (Recovery: the band lane; Fatigue: each day's score); Sleep = the
//   small Rest ring; the Trends ring as before. Recovery colour and plan cut-offs from RingRules.
// FILE VERSION 0.122.0 (7 Dec 2026): (INT122) breathing: B122-N2's decimals (SleepNight.brDec) on B122-R's band (UsualRule floor 0.94 a minute of band width = SD 0.70);
//   B122-N2's 0.5 SD floor (BR_SD_FLOOR) is not kept: the band floor is wider, so one old 0.47 step still cannot be coloured.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) monitor: breathing shows decimals as SleepNight.brText (1 only when the night median is that precise) and its smallest spread is
//   0.5 a minute (BR_SD_FLOOR; was 0.4: one step of the old 0.47-a-minute grid read amber).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) KEY STATISTICS judge last night against THE usual (UsualRule: the 25th-75th percentile of the nights in the 30 days before it; inside /
//   outside at the printed precision; three tiers: within / a little off (no colour) / clearly off = more than one band width (amber), as the Trends ring counts), not mean +- SD
//   of 14; the band view draws that band, the delta is from its median.
// FILE VERSION 0.110.0 (4 Dec 2026): RingsView.setTrends(i, model): ring i is the Trends ring; its number, caption and lit share come from the model (TrendsRing) and its dots are drawn over its sphere. Rings without it are drawn exactly as before.
// FILE VERSION 0.107.0 (2 Dec 2026): RingsView draws every ring as a glowing particle sphere with a heart trace round its limb (SphereRing: lit and bright from 12 o'clock to the value, a white spark where it stops) instead of the track and value arcs; the number (with its live pulse), label and caption are as before. Falls back to the arcs if a sphere cannot be drawn.
// FILE VERSION 0.99.0 (28 Nov 2026): StageStrip, the night as one bar per 5 minutes in its stage colours (the "You slept" card on Today).
// FILE VERSION 0.96.0 (28 Nov 2026): RingsView (Today's seven rings, the ECG page's three) is back to the plain arcs of 0.94.0: at about 100 dp the dots were too small to read; the dot rings now open each ring's own page at full width (DotRing.BigRingView). Heart Watch usual is orange.
// FILE VERSION 0.95.0 (28 Nov 2026): the seven rings are dot fields (DotRing); Active is teal (was orange), Heart Watch usual is ice white (was mint).
// FILE VERSION 0.63.0 (16 Nov 2026): Metric.deltaText() (the distance from your usual on the Today key statistics). The seven equal rings of RingsView are back (0.62.0's TodayRingsView hero row removed).
// FILE VERSION 0.56.0 (14 Nov 2026): RING_COLORS / RING_NAMES gain the seventh ring, Heart Watch; heartColor(tier).
// FILE VERSION 0.55.0 (14 Nov 2026): a fixed colour for each of the six rings (RING_COLORS). 0.54.4: RingsView draws 4 rings to a row and more beneath (bigger rings, centred last row, height from the rows, ringAt() for taps). 0.12.0 (26 Oct): the daily dashboard pieces: three rings, the health monitor against your own baseline. Research only.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

/**
 * What a daily strap app shows first: Recovery, Effort and Sleep as three rings, a short plan for the day, and a monitor that sets
 * last night's resting heart rate, overnight HRV, breathing, SpO2 and skin temperature against YOUR usual range (the earlier nights,
 * up to 14). Every figure is an estimate from this strap's own records and is labelled that way. Not a medical device.
 */
final class DailyViews {
    private DailyViews() {}

    static final int RED = 0xFFFF5C6C, AMBER = 0xFFF2B35B, OK = 0xFF5CE5A0, GREY = 0xFF6B7585;

    /** 0.55.0: one fixed colour per ring, six clearly different hues, so each ring reads apart at a glance. How high or low it is stays in the number and the caption. Order: Recovery, Effort, Active, Sleep, Stress, Fatigue. */
    static final int RING_RECOVERY = 0xFF3DDC84, RING_EFFORT = 0xFF2FA8F0, RING_ACTIVE = 0xFF4EE3CB, RING_SLEEP = 0xFF9B8CFF, RING_STRESS = 0xFFFF5C8A, RING_FATIGUE = 0xFFFFD60A;
    /** 0.56.0: the seventh ring, HEART WATCH, takes its colour from its level (usual mint, WATCH amber, CHECK red, not scored grey), see heartColor. */
    static final int RING_HEART = 0xFFFF8A1F;      // 0.96.0: orange (0.95.0 ice white, 0.94.0 mint); WATCH stays amber and CHECK red
    static final int[] RING_COLORS = { RING_RECOVERY, RING_EFFORT, RING_ACTIVE, RING_SLEEP, RING_STRESS, RING_FATIGUE, RING_HEART };
    static final String[] RING_NAMES = { "Recovery", "Effort", "Active", "Sleep", "Stress", "Fatigue", "Heart Watch" };

    static int heartColor(int tier) { return tier == AlertEngine.CHECK ? RED : tier == AlertEngine.WATCH ? AMBER : tier == AlertEngine.GREEN ? RING_HEART : 0xFF8A93A0; }

    /** Recovery band colour: 67 and over green, 34 to 66 amber, below that red. */
    static int recoveryColor(double r) { r = RingRules.shown(r); return Double.isNaN(r) ? GREY : r >= RingRules.REC_HIGH_FROM ? OK : r >= RingRules.REC_LOW_FROM ? AMBER : RED; }      // 0.123.0: cut-offs in one place; 0.126.0: on the printed number

    /** A plan for the day from recovery, as an effort range on the 0 to 21 scale. An estimate, not advice. */
    static String plan(double recovery) {
        if (Double.isNaN(recovery)) return "Recovery appears after " + TodayModel.recoveryNeeds() + " nights are logged. Until then there is no effort target.";
        if (RingRules.shown(recovery) >= RingRules.REC_HIGH_FROM) return "Recovered. An effort of about 14 to 18 would suit today.";      // 0.126.0: the word follows the printed number
        if (RingRules.shown(recovery) >= RingRules.REC_LOW_FROM) return "Partly recovered. An effort of about 10 to 14 would suit today.";
        return "Not recovered. Keeping effort under about 10 would suit today.";
    }

    /** Rings with a big number, a label and a one-line caption: up to three side by side, four or more four to a row with the last row centred (0.54.4). */
    static final class RingsView extends View {
        private final float[] frac;
        private final int[] col;
        private final String[] big, label, cap;
        RingsView(Context c, float[] frac, int[] col, String[] big, String[] label, String[] cap) {
            super(c);
            this.frac = frac; this.col = col; this.big = big; this.label = label; this.cap = cap;
        }
        // 0.107.0: each ring is a sphere (SphereRing); its paths and baked layers are kept per ring so a pulse frame only draws bitmaps and a few paths
        private static final long SPHERE_SEED = 0x5A1E00L;
        private SphereRing.Trace[] traces = new SphereRing.Trace[0];
        private boolean sphereFailed;
        private SphereRing.Trace trace(int i) {
            if (traces.length <= i) traces = java.util.Arrays.copyOf(traces, Math.max(i + 1, frac.length));
            if (traces[i] == null) traces[i] = new SphereRing.Trace();
            return traces[i];
        }
        // 0.110.0: the Trends ring (TrendsRing): one dot per measure over its sphere; -1 = none
        private int trendsAt = -1; private TrendsRing.Model trends;
        void setTrends(int i, TrendsRing.Model m) {
            trendsAt = i; trends = m;
            if (i >= 0 && i < frac.length) { frac[i] = TrendsRing.frac(m); if (i < big.length) big[i] = TrendsRing.big(m); if (i < cap.length) cap[i] = TrendsRing.cap(m); }
            invalidate();
        }
        // 0.44.0 (decode log 50.6 item 1, A2): the number of one ring pulses (about 120 ms, up to 16 % larger) when a new R marker of the live graph appears
        private static final long PULSE_MS = 120L;
        private int pulseRing = -1; private double lastPulseDue = Double.NaN; private long pulseStart;
        /** ring index whose number pulses with the live heartbeat, or -1 for none */
        void setPulse(int ring) { pulseRing = ring; lastPulseDue = Double.NaN; pulseStart = 0L; invalidate(); }
        private float pulseScale() {
            if (pulseRing < 0) return 1f;
            long now = System.currentTimeMillis();
            double due = Live500.newestBeatDue(now);
            if (!Double.isNaN(due) && (Double.isNaN(lastPulseDue) || due > lastPulseDue + 1.0)) {
                boolean fresh = now - due < 1500.0;                       // a beat first seen long after its time (page start, a stall) does not pulse
                lastPulseDue = due; if (fresh) pulseStart = now;
            }
            long age = now - pulseStart;
            postInvalidateOnAnimation();
            if (pulseStart > 0L && age >= 0L && age < PULSE_MS) return 1f + 0.16f * (float) Math.sin(Math.PI * age / (double) PULSE_MS);
            return 1f;
        }
        // 0.54.4: up to 3 rings stay in one row (as before); 4 or more go 4 to a row, bigger than the 5-in-a-row of 0.54.0, and the last row is centred
        static final int GRID_PER_ROW = 4;
        // >>> RINGBUILD 0.123.0: Today's lane rings (MOCK_R R3b): 3 to a row, rings up to 100 dp
        static final int LANE_PER_ROW = 3; static final float LANE_DIA_DP = 112f;      // 0.131.0: 100 -> 112 dp (his 11 Dec 18:25 word: slightly bigger, all eight still on the first screen)
        private LaneRingLayout.Model[] lanes; private LaneRingView.Painter painter; private List<LaneRingLayout.Op>[] laneOps; private int[] laneOpsPx;
        /** Ring i drawn as its lane ring (LaneRingLayout.gridOf: score lanes only, no words round it) where ms[i] is not null; the grid goes 3 to a row. */
        @SuppressWarnings("unchecked")
        void setLanes(LaneRingLayout.Model[] ms) {
            lanes = ms; laneOps = ms == null ? null : new List[ms.length]; laneOpsPx = ms == null ? null : new int[ms.length];
            if (ms != null && painter == null) painter = new LaneRingView.Painter(getContext());
            requestLayout(); invalidate();
        }
        private int gridPer() { return lanes != null ? LANE_PER_ROW : GRID_PER_ROW; }
        // <<< RINGBUILD
        private boolean grid() { return frac.length > 3; }
        private int perRow() { return grid() ? gridPer() : Math.max(1, frac.length); }
        private float gridDia(Context c, float w) { return lanes != null ? Math.min(w / LANE_PER_ROW - dp(c, 4), dp(c, LANE_DIA_DP)) : Math.min(w / GRID_PER_ROW - dp(c, 8), dp(c, 92)); }
        private float rowH(Context c, float w) { return grid() ? dp(c, 4) + gridDia(c, w) + dp(c, 50) : 0f; }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            int w = View.MeasureSpec.getSize(wSpec);
            if (grid() && View.MeasureSpec.getMode(hSpec) != View.MeasureSpec.EXACTLY) {
                int rows = (frac.length + gridPer() - 1) / gridPer();
                setMeasuredDimension(w, Math.round(rows * rowH(getContext(), w) + dp(getContext(), 4)));
            } else super.onMeasure(wSpec, hSpec);
        }
        /** Index of the ring under a touch, or -1 for none. */
        int ringAt(float x, float y) {
            int nr = frac.length; float w = getWidth(); if (nr == 0 || w <= 0) return -1;
            if (!grid()) return Math.max(0, Math.min(nr - 1, (int) (x / (w / nr))));
            int per = gridPer();
            float rh = rowH(getContext(), w); int row = (int) (y / rh); int rows = (nr + per - 1) / per;
            if (row < 0 || row >= rows) return -1;
            int count = Math.min(per, nr - row * per); float off = (per - count) / 2f;
            int ci = (int) Math.floor(x / (w / per) - off);
            return ci < 0 || ci >= count ? -1 : row * per + ci;
        }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            final float pulse = pulseScale();
            final int nr = Math.max(1, frac.length); final boolean g = grid(); final int per = perRow();
            float w = getWidth(), cellW = w / per;
            float dia = g ? gridDia(c, w) : Math.min(cellW - dp(c, 14), dp(c, 104));
            float sw = dp(c, g ? 8f : 9f), rh = rowH(c, w), density = getResources().getDisplayMetrics().density;
            for (int i = 0; i < nr; i++) {
                int row = i / per, colI = i % per, count = Math.min(per, nr - row * per);
                float off = (per - count) / 2f;
                float cx = cellW * (off + colI + 0.5f), top = dp(c, 4) + row * rh;
                float f = Math.max(0f, Math.min(1f, frac[i]));
                // >>> RINGBUILD 0.123.0: a lane ring (its page ring at Today size) with the number fitted inside its sphere
                if (g && lanes != null && i < lanes.length && lanes[i] != null) {
                    try {
                        int px = Math.max(1, Math.round(dia));
                        if (laneOps[i] == null || laneOpsPx[i] != px) { laneOps[i] = painter.render(lanes[i], px, false); laneOpsPx[i] = px; }
                        painter.draw(cv, laneOps[i], cx - px / 2f, top);
                        float R = LaneRingLayout.sphereR(px, density, lanes[i].lanes.length), maxW = 2f * R * 0.64f;
                        Paint t = paint(INK); t.setTextAlign(Paint.Align.CENTER); t.setTypeface(font(c, 300));
                        float size = Math.min(dp(c, big[i].length() > 3 ? 19 : 25), 2f * R * 0.62f); t.setTextSize(size);
                        float tw = t.measureText(big[i]); if (tw > maxW && tw > 0f) { size = size * maxW / tw; t.setTextSize(size); }
                        t.setTextSize(size * (i == pulseRing && !"--".equals(big[i]) ? pulse : 1f));
                        cv.drawText(big[i], cx, top + px / 2f + size * 0.34f, t);
                        Paint l = paint(INK); l.setTextAlign(Paint.Align.CENTER); l.setTypeface(font(c, 400)); l.setTextSize(dp(c, 10f)); l.setLetterSpacing(0.08f);
                        float lw = l.measureText(label[i]); if (lw > cellW - dp(c, 4) && lw > 0f) l.setTextSize(dp(c, 10f) * (cellW - dp(c, 4)) / lw);
                        cv.drawText(label[i], cx, top + dia + dp(c, 20), l);
                        Paint k = paint(MUT); k.setTextAlign(Paint.Align.CENTER); k.setTypeface(font(c, 400)); k.setTextSize(dp(c, 9.5f));
                        float kw = k.measureText(cap[i]); if (kw > cellW - dp(c, 4) && kw > 0f) k.setTextSize(dp(c, 9.5f) * (cellW - dp(c, 4)) / kw);
                        cv.drawText(cap[i], cx, top + dia + dp(c, 36), k);
                        continue;
                    } catch (Throwable e) { lanes[i] = null; }      // a ring that cannot be drawn this way falls back to the sphere below
                }
                // <<< RINGBUILD
                boolean sphere = false;
                if (!sphereFailed) {
                    try { sphere = SphereRing.draw(cv, density, cx, top + dia / 2f, dia, f, col[i], SPHERE_SEED + i, trace(i)); }
                    catch (Throwable e) { sphereFailed = true; sphere = false; }      // a failed bitmap never breaks the screen: the plain arcs from here on
                }
                if (!sphere) {
                    RectF r = new RectF(cx - dia / 2f + sw / 2f, top + sw / 2f, cx + dia / 2f - sw / 2f, top + dia - sw / 2f);
                    Paint tr = new Paint(Paint.ANTI_ALIAS_FLAG);
                    tr.setStyle(Paint.Style.STROKE); tr.setStrokeWidth(sw); tr.setColor(0x1FFFFFFF); tr.setStrokeCap(Paint.Cap.ROUND);
                    cv.drawArc(r, 0, 360, false, tr);
                    if (f > 0.004f) {
                        Paint pr = new Paint(tr); pr.setColor(col[i]);
                        cv.drawArc(r, -90, 360f * f, false, pr);
                    }
                }
                if (i == trendsAt) { try { TrendsRing.drawDots(cv, density, cx, top + dia / 2f, dia / 2f * 0.94f, trends, false); } catch (Throwable ignored) { } }      // 0.110.0: the limb of SphereRing.draw
                Paint t = paint(INK); t.setTextAlign(Paint.Align.CENTER); t.setTypeface(font(c, 300)); t.setTextSize(dp(c, g ? (big[i].length() > 3 ? 19 : 25) : (big[i].length() > 3 ? 22 : 28)) * (i == pulseRing && !"--".equals(big[i]) ? pulse : 1f));
                cv.drawText(big[i], cx, top + dia / 2f + dp(c, g ? 8 : 9), t);
                Paint l = paint(INK); l.setTextAlign(Paint.Align.CENTER); l.setTypeface(font(c, 400)); l.setTextSize(dp(c, g ? 10f : 11f)); l.setLetterSpacing(g ? 0.08f : 0.14f);
                cv.drawText(label[i], cx, top + dia + dp(c, 20), l);
                Paint k = paint(MUT); k.setTextAlign(Paint.Align.CENTER); k.setTypeface(font(c, 400)); k.setTextSize(dp(c, g ? 9.5f : 10.5f));
                cv.drawText(cap[i], cx, top + dia + dp(c, 36), k);
            }
        }
    }

    /** One monitor line: last night's value, your usual range, and where the value sits. 0.122.0: the usual is UsualRule's band (lo / med / hi = p25 / median / p75). */
    static final class Metric {
        String name, unit;
        double now = Double.NaN, mean = Double.NaN, sd = Double.NaN;      // 0.122.0: mean = the band's median, sd = its width (kept for older readers)
        double lo = Double.NaN, med = Double.NaN, hi = Double.NaN, minWidth;
        int n;
        boolean lowerBetter;
        int dec;
        UsualRule.Band band() { UsualRule.Band b = new UsualRule.Band(); b.n = n; b.enough = n >= UsualRule.MIN_N && !Double.isNaN(med); b.p25 = lo; b.med = med; b.p75 = hi; return b; }
        int status() {                       // 0 within your usual, 1 a little off (not an alert), 2 clearly off (more than one band width), -1 no usual yet
            if (Double.isNaN(now) || n < UsualRule.MIN_N || Double.isNaN(med)) return -1;
            return Math.abs(UsualRule.level(now, band(), dec, minWidth));
        }
        /** 0.122.0: the tier in words ('within your usual', 'a little higher than usual', 'clearly lower than usual'); "" without a usual. */
        String tierText() { return status() < 0 ? "" : UsualRule.words(UsualRule.level(now, band(), dec, minWidth)); }
        String valueText() { return Double.isNaN(now) ? "\u2014" : String.format(Locale.UK, "%." + dec + "f", now) + (unit.isEmpty() ? "" : " " + unit); }
        String rangeText() {
            if (n < UsualRule.MIN_N || Double.isNaN(med)) return "usual range after " + UsualRule.MIN_N + " nights in 30 days (" + n + " so far)";
            String f = "%." + dec + "f";
            return "usual " + String.format(Locale.UK, f, lo) + " to " + String.format(Locale.UK, f, hi) + (unit.isEmpty() ? "" : " " + unit);
        }
        int color() { int s = status(); return s == 0 || s == 1 ? OK : s == 2 ? AMBER : GREY; }      // 0.122.0: only 'clearly' is coloured
        /** 0.63.0: how far last night sits from your usual (its median), e.g. "\u25B2 5" or "\u25BC 2"; "usual" when it rounds to nothing; empty without a usual. */
        String deltaText() {
            if (status() < 0) return "";
            double d = now - med;
            String f = "%." + dec + "f";
            String mag = String.format(Locale.UK, f, Math.abs(d));
            if (Double.parseDouble(mag) == 0.0) return "usual";
            return (d > 0 ? "\u25B2 " : "\u25BC ") + mag;
        }
    }

    /** 0.122.0: the band of the values (UsualRule); minWidth = the measure's band-width floor (UsualRule.floor). B122-R.
     *  INT122: B122-N2 had raised the breathing line's smallest SD 0.4 -> 0.5 a minute so one step of the old 0.469-a-minute grid did not read amber (z 1.17); with B122-R's
     *  band the breathing floor is 0.94 a minute of band width (= SD 0.70) and only 'clearly' (more than one band width outside) is coloured, so a one-step change stays
     *  uncoloured and the separate 0.5 SD floor (BR_SD_FLOOR) is not needed. */
    private static void fill(Metric m, List<Double> vals, double minWidth) {
        double[] a = new double[vals.size()]; for (int i = 0; i < a.length; i++) a[i] = vals.get(i);
        UsualRule.Band b = UsualRule.ofValues(a, a.length);
        m.n = b.n; m.minWidth = minWidth;
        if (!b.enough) return;
        m.lo = b.p25; m.med = b.med; m.hi = b.p75; m.mean = b.med; m.sd = b.width(minWidth);
    }

    /** The five monitor lines for the latest night against the nights in the 30 days before it (UsualRule). */
    static List<Metric> monitor(HealthModel.Data d) {
        List<Metric> out = new ArrayList<>();
        SleepNight.Night ln = d == null || d.day == null ? null : d.day.night;
        if (ln == null) return out;
        List<TodayModel.NightStat> earlier = new ArrayList<>();
        for (TodayModel.NightStat s : d.nights) if (s.bed < ln.bedTs - 3600L && s.bed >= ln.bedTs - (long) (UsualRule.DAYS * 86400L)) earlier.add(s);      // 0.122.0: 30 days (an hour's margin: the same night is never its own usual)
        List<Double> rhr = new ArrayList<>(), hrv = new ArrayList<>(), br = new ArrayList<>(), sp = new ArrayList<>(), sk = new ArrayList<>();
        for (TodayModel.NightStat s : earlier) {
            if (!Double.isNaN(s.hrLow5)) rhr.add(s.hrLow5);
            if (!Double.isNaN(s.rmssd) && s.rmssd > 0) hrv.add(s.rmssd);
            if (!Double.isNaN(s.br)) br.add(s.br);
            if (s.spo2Median > 0) sp.add((double) s.spo2Median);
            if (!Double.isNaN(s.skin)) sk.add(s.skin);
        }
        Metric a = new Metric(); a.name = "Resting heart rate"; a.unit = "bpm"; a.lowerBetter = true; a.dec = 0; a.now = ln.hrLow5; fill(a, rhr, UsualRule.floor(UsualRule.RHR, Double.NaN)); out.add(a);
        Metric b = new Metric(); b.name = "Heart rate variability"; b.unit = "ms"; b.dec = 0; b.now = ln.rmssd; fill(b, hrv, UsualRule.floor(UsualRule.HRV, med(hrv))); out.add(b);
        Metric c = new Metric(); c.name = "Breathing"; c.unit = "per min"; c.dec = SleepNight.brDec(ln); c.now = ln.brMedian; fill(c, br, UsualRule.floor(UsualRule.BREATHING, Double.NaN)); out.add(c);      // 0.122.0: decimals as SleepNight.brText (B122-N2); band floor UsualRule (B122-R)
        Metric e = new Metric(); e.name = "Blood oxygen"; e.unit = "%"; e.dec = 0; e.now = d.day.spo2 != null && d.day.spo2.validWindows > 0 ? d.day.spo2.median : Double.NaN; fill(e, sp, UsualRule.floor(UsualRule.SPO2, Double.NaN)); out.add(e);
        Metric f = new Metric(); f.name = "Skin temperature"; f.unit = "\u00b0C"; f.dec = 1; f.now = ln.skinMedian; fill(f, sk, UsualRule.floor(UsualRule.SKIN, Double.NaN)); out.add(f);
        return out;
    }

    private static double med(List<Double> v) { if (v.isEmpty()) return Double.NaN; double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); java.util.Arrays.sort(a); return UsualRule.pct(a, a.length, 0.5); }

    private static double avg(List<Double> v) { double s = 0; for (double x : v) s += x; return s / v.size(); }

    /** A horizontal track with the usual range shaded and a dot where last night sits. */
    static final class BandView extends View {
        private final Metric m;
        BandView(Context c, Metric m) { super(c); this.m = m; }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth(), h = getHeight(), y = h / 2f;
            Paint tr = paint(0x1AFFFFFF);
            cv.drawRoundRect(new RectF(0, y - dp(c, 2), w, y + dp(c, 2)), dp(c, 2), dp(c, 2), tr);
            if (Double.isNaN(m.now)) return;
            if (m.n >= UsualRule.MIN_N && !Double.isNaN(m.med)) {      // 0.122.0: the band p25-p75 with two band widths either side
                double bw = Math.max(m.hi - m.lo, m.minWidth); if (!(bw > 0)) bw = 1.0;
                double lo = m.lo - 2.0 * bw, hi = m.hi + 2.0 * bw;
                double v = Math.max(lo, Math.min(hi, m.now));
                float x1 = (float) (w * (m.lo - lo) / (hi - lo)), x2 = (float) (w * (m.hi - lo) / (hi - lo));
                cv.drawRoundRect(new RectF(x1, y - dp(c, 5), x2, y + dp(c, 5)), dp(c, 5), dp(c, 5), paint(0x3346D8A0));
                float x = (float) (w * (v - lo) / (hi - lo));
                cv.drawCircle(x, y, dp(c, 8), paint(alpha(m.color(), 0.30f)));
                cv.drawCircle(x, y, dp(c, 4.5f), paint(m.color()));
            } else {
                cv.drawCircle(w / 2f, y, dp(c, 4.5f), paint(GREY));
            }
        }
    }

    // ------------------------------------------------------------------ 0.99.0: the night in one line
    /** One thin bar per 5-minute bin of the night, in the stage colours; paler where the two staging estimates disagree; a gap where nothing is known. */
    static final class StageStrip extends View {
        private final int[] stage; private final boolean[] sure;
        StageStrip(Context c, int[] stage, boolean[] sure) { super(c); this.stage = stage == null ? new int[0] : stage; this.sure = sure; setContentDescription("The night in five-minute stages"); }
        @Override protected void onDraw(Canvas cv) {
            int n = stage.length; float w = getWidth(), h = getHeight(); if (n == 0 || w <= 0) return;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.FILL);
            float bw = w / n, gap = bw > 3f ? 0.6f : 0f;
            for (int i = 0; i < n; i++) {
                int st = stage[i]; if (st < 0 || st > 3) continue;
                boolean sr = sure != null && i < sure.length && sure[i];
                p.setColor(DotRing.withA(RingUnits.STAGE_COL[st], sr ? 1f : 0.62f));
                float top = st == 0 ? 0f : st == 3 ? h * 0.12f : st == 1 ? h * 0.30f : h * 0.50f;      // awake highest, then REM, light, deep: a hypnogram in one line
                cv.drawRect(i * bw, top, (i + 1) * bw - gap, h, p);
            }
        }
    }
}
