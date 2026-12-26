package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (EFFORT) the Effort ring draws motion-only minutes (pulse lock lost, zoned from movement: TodayModel.minuteLoad2) grey, and its legend and description say so.
// FILE VERSION 0.128.0 (10 Dec 2026): words only: the Stress ring says "7-day average N" (stressSub; it was "usual N", but that number is the plain average of the 7 days before
//   yesterday, not the 30-day middle half); Fatigue lane chips print their points with one decimal (fatChip) as the Fatigue page and Z do. Ring geometry and every number unchanged.
// FILE VERSION 0.127.0 (9 Dec 2026): (agent E) the burn-rate ring's needs (EnergyRing, Activity page), all additive and off by default, so every older ring draws operation for operation as before
//   (RingOpsTest, EnergyRingTest): RADIAL BARS (Model.bars: one bar per stretch, from the inner edge of lane 0 outward, height = value / Model.barMax of the space up to the outer edge of the
//   last slot; solid, or striped across in rungs where less certain), a DOTTED LINE at the height of each stretch's usual value joined by dotted risers (Model.usual; LINE ops may now carry a
//   dash, drawn by LaneRingView), and faint scale circles with their numbers in the gap at 12 o'clock (Model.barTicks).
// FILE VERSION 0.126.0 (9 Dec 2026): active() clamps to the 04:00 day (a finished day = the whole circle, for the Activity screen); the Recovery ring model carries a colour key (Model.keyCol / keyTxt / legendShort) shown instead of the long legend; the level colour is judged on the printed number (RingRules.shown).
// FILE VERSION 0.125.0 (8 Dec 2026): the daily Recovery sphere's needs, all additive (the Rest ring and every other ring draw operation for operation as before; RingOpsTest): a SPLIT sphere (Model.split: the left half lit to
//   frac, the right half to frac2, with their own words), dotted 'your usual' hairlines over a lane (Model.hairs), faint spokes (Model.spokes), words that replace a clock tick's hour (Model.tickWord: the weekday at midnight),
//   a name on a rim dot (Dot.name) and dotXY (where a dot is drawn, for a tap).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): NEW. THE REST CIRCLE'S LAYOUT FOR EVERY RING (Ame 7 Dec 20:31: "the layout of our rest circle should be used for the other rings";
//   21:51: "Replace stress and fatigue and other rings using the same information view as the rest ring"). NightRingView's drawing, generalised: the same sphere, StageRingLayout
//   geometry (4 lane slots; more lanes share the same width, the sphere keeps its size), lane widths, faint tracks, glow, radial steps, stripes for 'less certain', start and end
//   marks either side of the gap at 12 o'clock with their words, tick style and label spacing, lane initials in the gap, sphere words. Only the AXIS (clock time, or nights / days)
//   and the LANES change per ring. LANE RULE (MOCK_R): lane 0, nearest the sphere, is what fills the ring's number; fewer than 4 lanes use slots 0..n-1; no track for an unused slot;
//   stripes = the model's own 'less certain' flag, only where one exists; a moment with no category is a gap over the faint tracks.
//   Pure Java (no Android): render() turns a Model into a list of drawing operations (arcs, lines, texts, the sphere) in the order NightRingView 0.122.0 issued its Canvas calls;
//   LaneRingView replays them on a Canvas, the Java2D harness (RINGBUILD/tool) on a BufferedImage. The Rest ring through render() equals 0.122.0's NightRingView op for op
//   (RINGBUILD/test LaneRingTest) and pixel for pixel against MOCK_R's straight Java2D port at 288, 180, 170, 100 and 73 dp; NOT checked on a phone.
//   Builders for the seven rings and their words are below. Palette (MOCK_R, validated for colour-blind viewing on the dark page): HOT magenta, MID olive gold, CALM green-teal,
//   SAND rust, SLP violet. Every ring is an ESTIMATE from the strap's own records; none has ground truth.

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LaneRingLayout {
    private LaneRingLayout() {}

    static final int HOT = 0xFFE666B4, MID = 0xFFA99F1A, CALM = 0xFF009F7A, SAND = 0xFFAB5637, SLP = 0xFF915DC5, PALE = 0xFFC9D2DE;
    static final int INK = HealthViews.INK, MUT = HealthViews.MUT;
    static final float GAP = StageRingLayout.GAP_DEG;

    // ------------------------------------------------------------------ the model
    static final class Lane { final String name, ini; final int col; Lane(String n, String i, int c) { name = n; ini = i; col = c; } }
    /** One stretch on one lane in axis units [s, e); sure = solid, else striped; alpha NaN = StageRingLayout.BAND_ALPHA; col 0 = the lane's colour; width = share of the band. */
    static final class Blk {
        final double s, e; final int lane; final boolean sure; final float alpha; final int col; final float width;
        Blk(double s, double e, int lane, boolean sure, float alpha) { this(s, e, lane, sure, alpha, 0, 1f); }
        Blk(double s, double e, int lane, boolean sure, float alpha, int col, float width) { this.s = s; this.e = e; this.lane = lane; this.sure = sure; this.alpha = alpha; this.col = col; this.width = width; }
    }
    static final class Tk { final double at; final String text; final int key; boolean show; Tk(double at, String text, int key) { this.at = at; this.text = text; this.key = key; } }
    /** 0.127.0: a radial bar over [s, e) in axis units of value v (Model.barMax = the outer edge); col its colour; sure = solid, else striped across. Also one step of the dotted usual line. */
    static final class Bar {
        final double s, e, v; final int col; final boolean sure; final float alpha;      // alpha NaN = StageRingLayout.BAND_ALPHA
        Bar(double s, double e, double v, int col, boolean sure) { this(s, e, v, col, sure, Float.NaN); }
        Bar(double s, double e, double v, int col, boolean sure, float alpha) { this.s = s; this.e = e; this.v = v; this.col = col; this.sure = sure; this.alpha = alpha; }
    }
    /** A dot on the tick circle (Fatigue: each day's score). */
    static final class Dot { final double at; final int col; final String name; Dot(double at, int col) { this(at, col, ""); } Dot(double at, int col, String name) { this.at = at; this.col = col; this.name = name == null ? "" : name; } }

    static final class Model {
        String name = "", legend = "", desc = "";
        double a0, a1; boolean clock; TimeZone tz = TimeZone.getDefault();
        List<Tk> ticks = new ArrayList<>(); int[] unitSteps = { 1, 2, 3, 7 };
        String t0 = "", t1 = "";                                   // the words beside the gap: start (right of 12), end (left of 12)
        Lane[] lanes = new Lane[0]; List<Blk> blocks = new ArrayList<>(); boolean steps = true;
        String big = "—", label = "", sub = ""; float frac; int col; boolean words = true;
        String[] chip = new String[0];                             // the second line of each lane's chip
        List<Dot> dots = new ArrayList<>();
        boolean page;                                               // 0.131.0: this ring is the big ring of a ring page (HealthActivity.ringPageView): thicker bands when drawn with labels; default off, every other ring unchanged
        int scoreLanes = -1;                                        // lanes that make the score (Today's small ring draws these only); -1 = all
        Model grid;                                                 // Today's small ring when it is not the first scoreLanes lanes of this one (Fatigue: the day scores)
        // 0.125.0 (all default to 'off', so every older ring is unchanged)
        boolean longTicks;      // clock axis over 24 hours (up to 48): hour ticks as well (default off: a span over 24 h gets none, as before 0.125.0)
        boolean split; float frac2; int col2; String big2 = "\u2014", label2 = "", sub2 = "";      // a split sphere: left half = big / frac / col, right half = big2 / frac2 / col2
        List<Blk> hairs = new ArrayList<>();                         // dotted 'your usual' arcs over a lane (drawn over the blocks)
        List<Double> spokes = new ArrayList<>();                     // faint radial lines across the lanes (midnight)
        java.util.Map<Long, String> tickWord = new java.util.HashMap<>();      // clock axis: the word that replaces the hour on the tick at this time (the weekday at midnight)
        // 0.126.0 (default off, every older ring unchanged): a colour key shown under the ring instead of the long legend paragraph. keyCol[i] 0 = a heading line, else a swatch of that colour; keyTxt[i] its words.
        int[] keyCol; String[] keyTxt; String legendShort = "";
        // 0.127.0 (default off, every older ring unchanged): radial bars (the burn-rate ring), a dotted usual line over them, scale circles with numbers at 12 o'clock
        List<Bar> bars = new ArrayList<>(); List<Bar> usual = new ArrayList<>(); double barMax; double[] barTicks = new double[0];
        int slots() { return Math.max(4, lanes.length); }
        boolean empty() { return blocks.isEmpty(); }
    }

    /** Today's small ring: the score lanes only, no words round it or in the sphere. */
    static Model gridOf(Model m) {
        if (m == null) return null;
        Model src = m.grid != null ? m.grid : m;
        Model q = new Model();
        q.name = src.name; q.a0 = src.a0; q.a1 = src.a1; q.clock = src.clock; q.tz = src.tz; q.ticks = src.ticks; q.unitSteps = src.unitSteps; q.t0 = src.t0; q.t1 = src.t1;
        int n = src.scoreLanes < 0 ? src.lanes.length : Math.min(src.scoreLanes, src.lanes.length);
        q.lanes = java.util.Arrays.copyOf(src.lanes, n);
        for (Blk b : src.blocks) if (b.lane < n) q.blocks.add(b);
        q.steps = src.steps; q.frac = m.frac; q.col = m.col; q.words = false; q.big = m.big; q.label = m.label; q.sub = m.sub;
        return q;
    }

    // ------------------------------------------------------------------ geometry
    /** StageRingLayout.geometry with n lane slots: 4 or fewer = Rest's slots exactly; more share Rest's lane width (pitch x 4 / n, REC2) and the sphere keeps Rest's radius. */
    static final class Geom {
        float half, sphereR, pitch, band, outerEdge, tickIn, tickOut, labelR; float[] laneR;
        float innerEdge() { return laneR[0] - band / 2f; }
    }
    static Geom geom(float half, float density, float labelPx, int lanes) { return geom(half, density, labelPx, lanes, false); }
    /** wide (0.131.0, Model.page with labels): the ring page's big ring, thicker bands (StageRingLayout.PITCH_PAGE / BAND_PAGE). */
    static Geom geom(float half, float density, float labelPx, int lanes, boolean wide) {
        StageRingLayout.Geometry g = StageRingLayout.geometry(half, density, labelPx, wide);
        Geom q = new Geom(); q.half = g.half; q.sphereR = g.sphereR; q.outerEdge = g.outerEdge; q.tickIn = g.tickIn; q.tickOut = g.tickOut; q.labelR = g.labelR;
        if (lanes <= 4) { q.pitch = g.pitch; q.band = g.band; q.laneR = g.laneR.clone(); return q; }
        q.pitch = g.pitch * 4f / lanes; q.band = (wide ? StageRingLayout.BAND_PAGE : StageRingLayout.BAND) * q.pitch; q.laneR = new float[lanes];
        for (int k = 0; k < lanes; k++) q.laneR[k] = g.outerEdge - q.band / 2f - (lanes - 1 - k) * q.pitch;
        return q;
    }

    /** Ring degrees (clockwise from 12) of axis value at: a0 at GAP / 2, a1 at 360 - GAP / 2 (clamped); = StageRingLayout.deg on a clock axis. */
    static float deg(Model m, double at) {
        if (m.a1 <= m.a0) return GAP / 2f;
        double fr = (at - m.a0) / (m.a1 - m.a0);
        fr = Math.max(0.0, Math.min(1.0, fr));
        return (float) (StageRingLayout.GAP_DEG / 2.0 + fr * (360.0 - StageRingLayout.GAP_DEG));
    }

    // ------------------------------------------------------------------ drawing operations
    static final int ARC = 0, LINE = 1, TEXT = 2, SPHERE = 3, DOT = 4;
    static final int LEFT = 0, CENTER = 1, RIGHT = 2;
    /** One drawing call. ARC: centre x0 y0, radius r, ring degrees d0..d1 (sweep at least 0.6), stroke w, dash on / off (0 = solid), butt cap. LINE: x0 y0 -> x1 y1, stroke w, round cap.
     *  TEXT: text at x0 y0 (baseline), size, weight, align, letter spacing; words = drawn with a fresh HealthViews.paint (the sphere words) else the ring's text paint.
     *  SPHERE: centre x0 y0, radius r, lit share frac, colour col. DOT: a filled circle at x0 y0 of radius r. */
    static final class Op {
        int kind, col, weight, align, half; float x0, y0, x1, y1, r, d0, d1, w, on, off, size, ls, frac; String text; boolean words;      // half (0.125.0): 0 the whole sphere, 1 its left half, 2 its right half
    }
    private static Op arc(float cx, float cy, float r, float d0, float d1, float w, int col, float on, float off) { Op o = new Op(); o.kind = ARC; o.x0 = cx; o.y0 = cy; o.r = r; o.d0 = d0; o.d1 = d1; o.w = w; o.col = col; o.on = on; o.off = off; return o; }
    private static Op line(float x0, float y0, float x1, float y1, float w, int col) { Op o = new Op(); o.kind = LINE; o.x0 = x0; o.y0 = y0; o.x1 = x1; o.y1 = y1; o.w = w; o.col = col; return o; }
    private static Op text(String s, float x, float y, float size, int weight, int col, int align, float ls, boolean words) { Op o = new Op(); o.kind = TEXT; o.text = s; o.x0 = x; o.y0 = y; o.size = size; o.weight = weight; o.col = col; o.align = align; o.ls = ls; o.words = words; return o; }
    private static Op radial(float cx, float cy, float deg, float r0, float r1, float w, int col) {
        double a = Math.toRadians(StageRingLayout.android(deg));
        return line(cx + (float) (r0 * Math.cos(a)), cy + (float) (r0 * Math.sin(a)), cx + (float) (r1 * Math.cos(a)), cy + (float) (r1 * Math.sin(a)), w, col);
    }

    /** Text widths in px (Paint.measureText on the phone; Java2D font metrics in the harness). */
    interface Measure {
        float width(String s, float size, int weight, float letterSpacing);
        /** v sp in px (TypedValue.applyDimension on the phone: not linear at large font scales on Android 14, so never v x sp(1)). */
        float sp(float v);
    }

    /** Text size fitted to maxW (NightRingView.fit). */
    static float fit(Measure ms, String s, float maxW, float size, int weight, float ls) {
        float w = ms.width(s, size, weight, ls);
        return w > maxW && w > 0f ? size * maxW / w : size;
    }

    /** The tick labels shown: clock axis = StageRingLayout.ticks / label exactly as NightRingView.layout; unit axis = the model's ticks every step-th key that fits. */
    static List<Tk> layoutTicks(Model m, Geom g, boolean labels, float labelPx, Measure ms) {
        List<Tk> out = new ArrayList<>();
        if (m.clock) {
            long a0 = (long) m.a0, a1 = (long) m.a1;
            List<StageRingLayout.Tick> tl = m.longTicks ? StageRingLayout.ticks(a0, a1, m.tz, 176400L) : StageRingLayout.ticks(a0, a1, m.tz);
            if (labels && !tl.isEmpty()) {
                float lw = ms.width("00", labelPx, 400, 0f), perHour = (float) (Math.PI * g.labelR * (360f - StageRingLayout.GAP_DEG) / 180f * 3600.0 / Math.max(1L, a1 - a0));
                float[] pos = new float[tl.size()];
                for (int k = 0; k < pos.length; k++) pos[k] = (float) (Math.PI * g.labelR * deg(m, tl.get(k).ts) / 180f);
                float lo = (float) (Math.PI * g.labelR * StageRingLayout.GAP_DEG / 2f / 180f), hi = (float) (Math.PI * g.labelR * (360f - StageRingLayout.GAP_DEG / 2f) / 180f);
                StageRingLayout.label(tl, pos, perHour, lw, lo, hi, ms.width("00:00", labelPx, 400, 0f) + 0.6f * lw);
            }
            for (StageRingLayout.Tick x : tl) { String w = m.tickWord.get(x.ts); Tk k = new Tk(x.ts, w != null ? w : StageRingLayout.hh(x.hour), x.hour); k.show = x.label; out.add(k); }
            return out;
        }
        for (Tk k : m.ticks) { Tk c = new Tk(k.at, k.text, k.key); out.add(c); }
        if (!labels || out.isEmpty()) return out;
        float lw = 0; for (Tk k : out) lw = Math.max(lw, ms.width(k.text, labelPx, 400, 0f));
        float perUnit = (float) (Math.PI * g.labelR * (360f - GAP) / 180f / Math.max(1e-9, m.a1 - m.a0));
        int step = m.unitSteps[m.unitSteps.length - 1];
        for (int s : m.unitSteps) if (perUnit * s >= 1.8f * lw) { step = s; break; }
        float lo = (float) (Math.PI * g.labelR * GAP / 2f / 180f), hi = (float) (Math.PI * g.labelR * (360f - GAP / 2f) / 180f);
        float clear = Math.max(ms.width(m.t0, labelPx, 400, 0f), ms.width(m.t1, labelPx, 400, 0f)) + 0.6f * lw;
        for (Tk k : out) { float p = (float) (Math.PI * g.labelR * deg(m, k.at) / 180f); k.show = Math.floorMod(k.key, step) == 0 && p - lo >= clear && hi - p >= clear; }
        return out;
    }

    /**
     * The ring in a square of px, in NightRingView.onDraw's order: sphere, tracks, glow, steps, blocks, the gap marks, ticks (+ labels), the start / end words and lane initials,
     * the sphere words. density = px per dp; sp sizes from ms.sp; labels = numbered ticks and words round the ring (off on Today's small rings); ink / mut = HealthViews.INK / MUT;
     * mutedText = UxKit.muted(c, MUT) (the tick labels).
     */
    static List<Op> render(Model m, int px, float density, boolean labels, Measure ms, int ink, int mut, int mutedText) {
        List<Op> ops = new ArrayList<>();
        float half = px / 2f, cx = px / 2f, cy = px / 2f;
        float labelPx = labels ? Math.min(ms.sp(10.5f), 0.085f * half) : 0f;
        int nl = m.lanes.length;
        Geom g = geom(half, density, labelPx, m.slots(), m.page && labels);
        List<Tk> ticks = layoutTicks(m, g, labels, labelPx, ms);
        float R = g.sphereR;
        // 1. the sphere
        if (m.split) {
            Op l = new Op(); l.kind = SPHERE; l.half = 1; l.x0 = cx; l.y0 = cy; l.r = R; l.frac = m.frac; l.col = m.col; ops.add(l);
            Op rt = new Op(); rt.kind = SPHERE; rt.half = 2; rt.x0 = cx; rt.y0 = cy; rt.r = R; rt.frac = m.frac2; rt.col = m.col2; ops.add(rt);
        } else { Op sp = new Op(); sp.kind = SPHERE; sp.x0 = cx; sp.y0 = cy; sp.r = R; sp.frac = m.frac; sp.col = m.col; ops.add(sp); }
        float g0 = GAP / 2f, g1 = 360f - GAP / 2f;
        // 2. the lanes' own faint tracks
        for (int k = 0; k < nl; k++) ops.add(arc(cx, cy, g.laneR[k], g0, g1, g.band, DotRing.withA(m.lanes[k].col, StageRingLayout.GUIDE_ALPHA), 0f, 0f));
        if (!m.blocks.isEmpty()) {
            // 3. a soft glow under every block
            for (Blk b : m.blocks) {
                if (b.lane < 0 || b.lane >= nl) continue;
                float af = Float.isNaN(b.alpha) ? 1f : b.alpha / StageRingLayout.BAND_ALPHA;
                int col = b.col != 0 ? b.col : m.lanes[b.lane].col;
                ops.add(arc(cx, cy, g.laneR[b.lane], deg(m, b.s), deg(m, b.e), g.band * 2.1f * b.width, DotRing.withA(col, StageRingLayout.GLOW_ALPHA * (b.sure ? 1f : 0.5f) * af), 0f, 0f));
            }
            // 4. steps between lanes where one block hands over to the next
            if (m.steps) {
                float lw = Math.max(1f, 1f * density); int lc = DotRing.withA(0xFFFFFFFF, StageRingLayout.STEP_ALPHA);
                for (int k = 1; k < m.blocks.size(); k++) {
                    Blk a = m.blocks.get(k - 1), b = m.blocks.get(k);
                    if (a.lane != b.lane && a.e == b.s && a.lane >= 0 && a.lane < nl && b.lane >= 0 && b.lane < nl) ops.add(radial(cx, cy, deg(m, b.s), g.laneR[a.lane], g.laneR[b.lane], lw, lc));
                }
            }
            // 5. the blocks: solid, or striped in the same hue where less certain
            float on = Math.max(1.6f * density, 0.30f * g.pitch), off = Math.max(1.3f * density, 0.22f * g.pitch);
            for (Blk b : m.blocks) {
                if (b.lane < 0 || b.lane >= nl) continue;
                int col = b.col != 0 ? b.col : m.lanes[b.lane].col; float r = g.laneR[b.lane], d0 = deg(m, b.s), d1 = deg(m, b.e), w = g.band * b.width;
                float af = Float.isNaN(b.alpha) ? 1f : b.alpha / StageRingLayout.BAND_ALPHA;
                if (b.sure) ops.add(arc(cx, cy, r, d0, d1, w, DotRing.withA(col, Float.isNaN(b.alpha) ? StageRingLayout.BAND_ALPHA : b.alpha), 0f, 0f));
                else {
                    ops.add(arc(cx, cy, r, d0, d1, w, DotRing.withA(col, StageRingLayout.UNSURE_UNDER), 0f, 0f));
                    ops.add(arc(cx, cy, r, d0, d1, w, DotRing.withA(col, StageRingLayout.STRIPE_ALPHA * af), on, off));
                }
            }
        }
        // 5b. (0.125.0) dotted 'your usual' arcs over the lanes
        for (Blk b : m.hairs) {
            if (b.lane < 0 || b.lane >= nl) continue;
            ops.add(arc(cx, cy, g.laneR[b.lane], deg(m, b.s), deg(m, b.e), Math.max(1f, 1.1f * density), DotRing.withA(ink, 0.70f), Math.max(1f, 1.1f * density), 2.4f * density));
        }
        // 5c. (0.127.0) radial bars and the dotted usual line (the burn-rate ring); no operation at all for a model without them
        if (hasBars(m)) {
            float r0 = g.innerEdge(), span = g.outerEdge - r0;
            ops.add(arc(cx, cy, r0 + span / 2f, g0, g1, span, DotRing.withA(0xFFFFFFFF, 0.035f), 0f, 0f));
            for (double tv : m.barTicks) if (tv > 0 && tv < m.barMax) ops.add(arc(cx, cy, r0 + (float) (tv / m.barMax) * span, g0, g1, Math.max(0.6f, 0.5f * density), DotRing.withA(0xFFFFFFFF, 0.10f), 0f, 0f));
            float pad = 0.35f, on = Math.max(1.6f * density, 0.30f * g.pitch), off = Math.max(1.3f * density, 0.22f * g.pitch);
            for (Bar b : m.bars) {
                float d0 = deg(m, b.s), d1 = deg(m, b.e);
                if (d1 - d0 > 3f * pad) { d0 += pad; d1 -= pad; }
                float ro = r0 + (float) Math.max(0.06, Math.min(1.0, b.v / m.barMax)) * span, w = ro - r0;
                float a = Float.isNaN(b.alpha) ? StageRingLayout.BAND_ALPHA : b.alpha;
                if (b.sure) ops.add(arc(cx, cy, r0 + w / 2f, d0, d1, w, DotRing.withA(b.col, a), 0f, 0f));
                else {                                                                     // striped across: a dim fill and rungs from the inner edge out
                    ops.add(arc(cx, cy, r0 + w / 2f, d0, d1, w, DotRing.withA(b.col, 0.30f * a / StageRingLayout.BAND_ALPHA), 0f, 0f));
                    for (float r = r0; r < ro - 0.25f; r += on + off) { float rw = Math.min(on, ro - r); ops.add(arc(cx, cy, r + rw / 2f, d0, d1, rw, DotRing.withA(b.col, StageRingLayout.STRIPE_ALPHA * a / StageRingLayout.BAND_ALPHA), 0f, 0f)); }
                }
            }
            float lw = Math.max(1f, 1.1f * density), don = Math.max(1f, 1.1f * density), doff = 2.4f * density; int lc = DotRing.withA(ink, 0.80f);
            Bar prev = null; float prevR = 0f;
            for (Bar u : m.usual) {
                float r = r0 + (float) Math.max(0.0, Math.min(1.0, u.v / m.barMax)) * span;
                if (prev != null && prev.e == u.s && Math.abs(r - prevR) > 0.5f) { Op o = radial(cx, cy, deg(m, u.s), prevR, r, lw, lc); o.on = don; o.off = doff; ops.add(o); }
                ops.add(arc(cx, cy, r, deg(m, u.s), deg(m, u.e), lw, lc, don, doff));
                prev = u; prevR = r;
            }
        }
        // 6. the start and end marks across the lanes either side of the gap
        { float lw = Math.max(1f, 1.2f * density); int lc = DotRing.withA(ink, 0.55f);
          for (float d : new float[] { g0, g1 }) ops.add(radial(cx, cy, d, g.innerEdge(), g.tickOut, lw, lc)); }
        // 7. ticks (and their labels)
        { float lw = Math.max(1f, 1f * density); int lc = DotRing.withA(mut, 0.75f);
          for (Tk t : ticks) {
              float d = deg(m, t.at); double a = Math.toRadians(StageRingLayout.android(d));
              float co = (float) Math.cos(a), si = (float) Math.sin(a);
              ops.add(line(cx + g.tickIn * co, cy + g.tickIn * si, cx + g.tickOut * co, cy + g.tickOut * si, lw, lc));
              if (labels && t.show) ops.add(text(t.text, cx + g.labelR * co, cy + g.labelR * si + labelPx * 0.36f, labelPx, 400, mutedText, CENTER, 0f, false));
          } }
        // 7a. (0.125.0) faint spokes across the lanes (midnight)
        { float lw = Math.max(1f, 1f * density); int lc = DotRing.withA(ink, 0.30f);
          for (Double sp : m.spokes) ops.add(radial(cx, cy, deg(m, sp), g.innerEdge(), g.tickOut, lw, lc)); }
        // 7b. dots on the tick circle (Fatigue: each day's score)
        for (Dot dt : m.dots) {
            double a = Math.toRadians(StageRingLayout.android(deg(m, dt.at))); float rr = (g.tickIn + g.tickOut) / 2f;
            Op o = new Op(); o.kind = DOT; o.x0 = cx + rr * (float) Math.cos(a); o.y0 = cy + rr * (float) Math.sin(a); o.r = Math.max(1.6f * density, (g.tickOut - g.tickIn) * 0.6f); o.col = dt.col; ops.add(o);
        }
        // 8. the words at the gap and the lane initials
        if (labels) {
            float y = cy - g.labelR + labelPx * 0.36f, dx = (float) (g.labelR * Math.sin(Math.toRadians(g0)));
            ops.add(text(m.t0, cx + dx, y, labelPx, 400, ink, LEFT, 0f, false));
            ops.add(text(m.t1, cx - dx, y, labelPx, 400, ink, RIGHT, 0f, false));
            float ls = Math.min(ms.sp(9f), g.band * 1.15f);
            float gapW = (float) (g.laneR[0] * Math.toRadians(StageRingLayout.GAP_DEG));
            if (ls >= 6.5f * density && ms.width("D", ls, 600, 0f) < 0.7f * gapW)
                for (int k = 0; k < nl; k++) ops.add(text(m.lanes[k].ini, cx, cy - g.laneR[k] + ls * 0.36f, ls, 600, DotRing.withA(m.lanes[k].col, 0.95f), CENTER, 0f, false));
            if (hasBars(m)) {                                                              // 0.127.0: the bar scale's numbers in the gap
                float r0 = g.innerEdge(), span = g.outerEdge - r0, ts = Math.min(ms.sp(8f), 0.8f * labelPx);
                for (double tv : m.barTicks) if (tv > 0 && tv < m.barMax) ops.add(text(String.valueOf(Math.round(tv)), cx, cy - (r0 + (float) (tv / m.barMax) * span) + ts * 0.36f, ts, 400, mut, CENTER, 0f, false));
            }
        }
        // 9. the words in the sphere (as UnitRingView)
        if (m.words && m.split) {
            float maxW = R * 0.78f, off = R * 0.44f;
            for (int side = 0; side < 2; side++) {
                String bg = side == 0 ? m.big : m.big2, lb = side == 0 ? m.label : m.label2, sb = side == 0 ? m.sub : m.sub2; float x = cx + (side == 0 ? -off : off);
                float bs = fit(ms, bg, maxW, 38f * density, 200, 0f);
                ops.add(text(bg, x, cy + bs * 0.34f, bs, 200, ink, CENTER, 0f, true));
                float cs = fit(ms, lb, maxW, 9f * density, 600, 0.14f);
                ops.add(text(lb, x, cy - bs * 0.62f, cs, 600, mut, CENTER, 0.14f, true));
                if (sb.length() > 0) { float ss = fit(ms, sb, maxW, 11f * density, 400, 0f); ops.add(text(sb, x, cy + bs * 0.62f + ss * 0.9f, ss, 400, mut, CENTER, 0f, true)); }
            }
        } else if (m.words) {
            float maxW = 2f * R * 0.64f;
            float bs = fit(ms, m.big, maxW, 56f * density, 200, 0f);
            ops.add(text(m.big, cx, cy + bs * 0.34f, bs, 200, ink, CENTER, 0f, true));
            float cs = fit(ms, m.label, maxW, 11f * density, 600, 0.18f);
            ops.add(text(m.label, cx, cy - bs * 0.62f, cs, 600, mut, CENTER, 0.18f, true));
            if (m.sub.length() > 0) { float ss = fit(ms, m.sub, maxW, 13f * density, 400, 0f); ops.add(text(m.sub, cx, cy + bs * 0.62f + ss * 0.9f, ss, 400, mut, CENTER, 0f, true)); }
        }
        return ops;
    }

    /** Where dot k of m is drawn in a px x px square (the middle of the tick circle at the dot's time), as render does: {x, y}, or null when k is out of range. For a tap on a dot. */
    static float[] dotXY(Model m, int px, float density, boolean labels, Measure ms, int k) {
        if (m == null || k < 0 || k >= m.dots.size()) return null;
        float half = px / 2f, labelPx = labels ? Math.min(ms.sp(10.5f), 0.085f * half) : 0f;
        Geom g = geom(half, density, labelPx, m.slots(), m.page && labels);
        double a = Math.toRadians(StageRingLayout.android(deg(m, m.dots.get(k).at))); float rr = (g.tickIn + g.tickOut) / 2f;
        return new float[] { half + rr * (float) Math.cos(a), half + rr * (float) Math.sin(a) };
    }

    /** 0.127.0: the model draws radial bars (or their usual line). */
    static boolean hasBars(Model m) { return m.barMax > 0 && (!m.bars.isEmpty() || !m.usual.isEmpty()); }

    /** The sphere's radius at px (for a number drawn over a small ring). */
    static float sphereR(int px, float density, int lanes) { return geom(px / 2f, density, 0f, Math.max(4, lanes)).sphereR; }

    // ------------------------------------------------------------------ small words
    static String hm(long secs) { return StageRingLayout.hmShort(secs); }
    static String pct(long part, long all) { return Math.round(100.0 * part / Math.max(1L, all)) + " %"; }
    static int dom(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); return c.get(Calendar.DAY_OF_MONTH); }
    static int dow(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); return c.get(Calendar.DAY_OF_WEEK); }
    static final String[] MONS = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec" };
    static String dateText(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); return c.get(Calendar.DAY_OF_MONTH) + " " + MONS[c.get(Calendar.MONTH)]; }
    /** Adds b to blocks, joining it to the last block when they touch on the same lane with the same certainty and look. */
    static void join(List<Blk> out, Blk b) {
        if (!out.isEmpty()) { Blk p = out.get(out.size() - 1);
            if (p.lane == b.lane && p.e == b.s && p.sure == b.sure && p.col == b.col && p.width == b.width && (p.alpha == b.alpha || (Float.isNaN(p.alpha) && Float.isNaN(b.alpha)))) { out.set(out.size() - 1, new Blk(p.s, b.e, p.lane, p.sure, p.alpha, p.col, p.width)); return; } }
        out.add(b);
    }
    static final String NO_TRUTH = "An estimate from the strap's own records; there is no ground truth for it on this strap.";

    // ------------------------------------------------------------------ REST (NightRingView, unchanged)
    /** The Rest night: lanes = StageRingLayout.LANE_STAGE (deep, light, REM, awake) in their stage colours, axis bed..end in clock hours. */
    static Model rest(String big, String label, String sub, float frac, int color, List<StageRingLayout.Block> bl, long bed, long end, TimeZone tz) {
        Model m = new Model();
        m.name = "Sleep"; m.a0 = bed; m.a1 = end; m.clock = true; m.tz = tz == null ? TimeZone.getDefault() : tz;
        m.t0 = StageRingLayout.clock(bed, m.tz); m.t1 = StageRingLayout.clock(end, m.tz);
        m.lanes = new Lane[4];
        for (int k = 0; k < 4; k++) { int st = StageRingLayout.LANE_STAGE[k]; m.lanes[k] = new Lane(StageRingLayout.NAME[st], StageRingLayout.NAME[st].substring(0, 1), StageRingLayout.COL[st]); }
        if (bl != null) for (StageRingLayout.Block b : bl) if (StageRingLayout.valid(b.stage)) m.blocks.add(new Blk(b.start, b.end, StageRingLayout.lane(b.stage), b.sure(), Float.NaN));
        m.big = big == null ? "—" : big; m.label = label == null ? "" : label; m.sub = sub == null ? "" : sub; m.frac = SphereRing.clamp01(frac); m.col = color;
        m.desc = StageRingLayout.describe(m.big, bed, end, StageRingLayout.secs(bl), m.tz);
        return m;
    }

    // ------------------------------------------------------------------ RECOVERY (RecoveryV2): the last 30 nights, lane 0 = the score's band, lanes 1-5 = the inputs' tiers
    static final String[] REC_LANE = { "Recovery", "HRV", "Sleeping HR", "Time asleep", "Breathing", "Temperature" };
    static final String[] REC_INI = { "R", "V", "H", "S", "B", "T" };
    static int bandCol(int band) { return band == 3 ? CALM : band == 2 ? MID : HOT; }
    static int catCol(int cat) { return cat == RecoveryV2.CAT_BETTER || cat == RecoveryV2.CAT_BETTER2 ? CALM : cat == RecoveryV2.CAT_WORSE || cat == RecoveryV2.CAT_WORSE2 ? HOT : cat == RecoveryV2.CAT_OTHER || cat == RecoveryV2.CAT_OTHER2 ? SAND : PALE; }
    static float catAlpha(int cat) { return cat == RecoveryV2.CAT_WITHIN ? 0.18f : cat == RecoveryV2.CAT_BETTER2 || cat == RecoveryV2.CAT_WORSE2 || cat == RecoveryV2.CAT_OTHER2 ? 0.92f : 0.55f; }

    static Model recovery(List<RecoveryV2.RingNight> nights, int span, TimeZone tz) {
        Model m = new Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        m.name = "Recovery"; m.a0 = 0; m.a1 = span; m.clock = false; m.unitSteps = new int[] { 7 }; m.steps = false; m.scoreLanes = 1;
        m.lanes = new Lane[6];
        m.lanes[0] = new Lane(REC_LANE[0], REC_INI[0], INK);
        for (int k = 1; k < 6; k++) m.lanes[k] = new Lane(REC_LANE[k], REC_INI[k], PALE);
        int n = nights == null ? 0 : nights.size(), off = span - n; int[] cnt = new int[4];
        for (int i = 0; i < n; i++) {
            RecoveryV2.RingNight rn = nights.get(i); double k = off + i;
            long eve = rn.night.bed - 6 * 3600L;                                          // the evening's date (a bed after midnight belongs to the evening before)
            if (k > 0) m.ticks.add(new Tk(k, String.valueOf(dom(eve, m.tz)), dow(eve, m.tz) == Calendar.MONDAY ? 0 : 1));
            if (i == 0) m.t0 = dateText(eve, m.tz);
            if (i == n - 1) m.t1 = dateText(eve, m.tz);
            cnt[rn.band]++;
            if (rn.band > 0) m.blocks.add(new Blk(k + 0.04, k + 0.96, 0, rn.sure[0], Float.NaN, bandCol(rn.band), 1f));
            for (int q = 0; q < RecoveryV2.LANE_PART.length; q++) {
                int cat = rn.cat[q]; if (cat == RecoveryV2.CAT_NONE) continue;
                m.blocks.add(new Blk(k + 0.04, k + 0.96, q + 1, rn.sure[q + 1], catAlpha(cat), catCol(cat), 1f));
            }
        }
        m.chip = new String[6];
        m.chip[0] = cnt[3] + " / " + cnt[2] + " / " + cnt[1] + " nights";
        RecoveryV2.RingNight last = n > 0 ? nights.get(n - 1) : null;
        for (int q = 0; q < RecoveryV2.LANE_PART.length; q++) {
            RecoveryV2.Part P = last == null ? null : last.res.parts[RecoveryV2.LANE_PART[q]];
            m.chip[q + 1] = P == null || Double.isNaN(P.value) ? "no value" : RecoveryV2.valueText(P.id, P.value) + (P.id == RecoveryV2.SLEEP ? "" : " " + RecoveryV2.UNIT[P.id]) + (P.hasUsual() ? " · " + shortTier(P) : "");
        }
        if (last != null && last.res.scored()) { m.big = Math.round(last.res.score) + "%"; m.frac = (float) (last.res.score / 100.0); m.sub = RecoveryV2.bandName(last.band).toLowerCase(Locale.UK); }
        else { m.big = "—"; m.frac = 0f; m.sub = "not scored"; }
        m.label = "RECOVERY"; m.col = DailyViews.RING_RECOVERY;
        m.legend = "The last " + span + " nights round the ring, the oldest just right of 12 o'clock, last night just left of it; ticks are nights, labelled on Mondays. "
                + "Nearest the sphere: each night's recovery band (green 67 and over, olive 34 to 66, magenta under 34). Outside it, one lane per input, each night against your usual "
                + "of the 30 days before it: faint grey within, green better, magenta worse, rust lower but not scored; brighter = clearly outside, dimmer = a little. "
                + "Striped: less certain (part of the night missing, or beats on under 70 % of it). Chips: last night. " + NO_TRUTH;
        m.legendShort = "The last " + span + " nights round the ring, the oldest just right of 12 o'clock, last night just left of it; ticks are nights, labelled on Mondays. Chips: last night. " + NO_TRUTH;      // 0.126.0
        m.keyCol = new int[] { 0, CALM, MID, HOT, 0, PALE, CALM, HOT, SAND, 0 };
        m.keyTxt = new String[] { "Nearest the sphere: that night's recovery",
                "Recovered, 67 and over", "Partly recovered, 34 to 66", "Not recovered, under 34",
                "Outside it: one lane per input, that night against your usual of the 30 days before",
                "Within your usual", "Better than usual", "Worse than usual", "Lower than usual, not part of the score",
                "Brighter = clearly outside your usual, dimmer = a little. Striped = less certain (part of the night missing, or beats on under 70 % of it). The same green and magenta mean a band nearest the sphere and better / worse than usual outside it." };
        m.desc = "Recovery, the last " + n + " nights. " + (last != null && last.res.scored() ? "Last night " + Math.round(last.res.score) + " percent, " + RecoveryV2.bandName(last.band) + ". " : "Last night not scored. ")
                + cnt[3] + " recovered, " + cnt[2] + " partly, " + cnt[1] + " not recovered.";
        return m;
    }
    static String shortTier(RecoveryV2.Part P) {
        if (P.level == 0) return "usual";
        String w = Math.abs(P.level) == 2 ? "clearly " : "a little ";
        return w + (P.level > 0 ? "higher" : "lower");
    }

    // ------------------------------------------------------------------ EFFORT: zone minutes from waking (or 04:00) to now
    static Model effort(TodayModel.Day day, TimeZone tz) {
        Model m = new Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        m.name = "Effort"; m.a0 = day.dayStart; m.a1 = Math.max(day.newestTs, day.dayStart + 60L); m.clock = true;
        m.t0 = StageRingLayout.clock(day.dayStart, m.tz); m.t1 = "now";
        m.lanes = new Lane[] { new Lane("Zone 4–5", "4", HOT), new Lane("Zone 3", "3", MID), new Lane("Zone 2", "2", CALM), new Lane("Zone 1", "1", SAND) };
        double[] load = new double[4]; int[] mins = new int[4];
        // was: byte[] z = day.zoneByMin; boolean[] wk = day.walkByMin;      // 0.145.0 EFFORT (was)
        byte[] z = day.zoneByMin; boolean[] wk = day.walkByMin; boolean[] mob = day.motionByMin;      // 0.145.0 EFFORT
        int n = z == null ? 0 : z.length;
        for (int i = 0; i < n; ) {
            int lane = laneOfZone(z[i]);
            if (lane < 0) { i++; continue; }
            // was: boolean w = wk != null && i < wk.length && wk[i];      // 0.145.0 EFFORT (was)
            boolean w = wk != null && i < wk.length && wk[i]; boolean mo = mob != null && i < mob.length && mob[i];      // 0.145.0 EFFORT
            // was: int j = i + 1; while (j < n && laneOfZone(z[j]) == lane && (wk != null && j < wk.length && wk[j]) == w) j++;      // 0.145.0 EFFORT (was)
            int j = i + 1; while (j < n && laneOfZone(z[j]) == lane && (wk != null && j < wk.length && wk[j]) == w && (mob != null && j < mob.length && mob[j]) == mo) j++;      // 0.145.0 EFFORT
            long s = day.dayStart + 60L * i, e = Math.min(day.dayStart + 60L * j, (long) m.a1);
            // was: if (e > s) m.blocks.add(new Blk(s, e, lane, !w, Float.NaN));      // 0.145.0 EFFORT (was)
            if (e > s) m.blocks.add(mo ? new Blk(s, e, lane, !w, Float.NaN, MOTION_GREY, 1f) : new Blk(s, e, lane, !w, Float.NaN));      // 0.145.0 EFFORT
            for (int q = i; q < j; q++) { mins[lane]++; load[lane] += z[q]; }
            i = j;
        }
        // was: double tot = Math.max(1.0, day.trimp);      // 0.155.0 SHARE100 (was)
        double tot = Math.max(1.0, Math.max(day.trimp, load[0] + load[1] + load[2] + load[3]));      // 0.155.0 SHARE100
        m.chip = new String[4]; for (int k = 0; k < 4; k++) m.chip[k] = hm(mins[k] * 60L) + " · " + Math.round(100.0 * load[k] / tot) + " %";
        m.big = String.format(Locale.UK, "%.1f", day.effort); m.label = "EFFORT"; m.sub = "of 21 today"; m.frac = (float) Math.max(0.0, Math.min(1.0, day.effort / 21.0)); m.col = DailyViews.RING_EFFORT;
        int z1 = (int) Math.round(0.50 * day.maxHr);
        m.legend = "From " + (m.t0) + " (waking, or 04:00), just right of 12 o'clock, clockwise to now; the ticks are clock hours. Each heart-rate zone has its own lane, zones 4 and 5 "
                + "nearest the sphere; zone 0 (under " + z1 + " bpm) adds nothing and is left empty. Striped: walking minutes (100 or more steps), zoned at heart rate minus 24. "
                + "% = share of today's effort load. " + NO_TRUTH;
        int mz = 0; if (mob != null && z != null) for (int i = 0; i < Math.min(z.length, mob.length); i++) if (mob[i] && z[i] >= 1) mz++;      // 0.145.0 REVIEWFIX: review 145 F3: the motion-only minutes drawn (zone 1 or more)
        if (day.motionMin > 0) m.legend = m.legend.replace("% = share of today's effort load. ", "Grey: " + day.motionMin + " min counted from movement only (pulse lock lost), " + mz + " of them at zone 1 or more (grey). % = share of today's effort load. ");      // 0.145.0 EFFORT
        m.desc = "Effort " + m.big + " of 21 today. Zones 4 and 5 " + hm(mins[0] * 60L) + ", zone 3 " + hm(mins[1] * 60L) + ", zone 2 " + hm(mins[2] * 60L) + ", zone 1 " + hm(mins[3] * 60L) + ".";
        if (day.motionMin > 0) m.desc += " " + day.motionMin + " minutes from movement only.";      // 0.145.0 EFFORT
        return m;
    }
    static int laneOfZone(int z) { return z >= 4 ? 0 : z == 3 ? 1 : z == 2 ? 2 : z == 1 ? 3 : -1; }
    static final int MOTION_GREY = 0xFF8A93A0;      // 0.145.0 EFFORT: motion-only minutes on the Effort ring

    // ------------------------------------------------------------------ ACTIVE: moving / still / asleep by the minute, 04:00 to now
    static Model active(ActivityPlus.DayStats s, long nowTs, int movingMin, int goalMin, TimeZone tz) {
        Model m = new Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        final boolean whole = nowTs >= s.dayStart + 86400L;      // 0.126.0: a finished day (the Activity screen browses days) is the whole circle, ending where it began; today is clamped to its own 04:00 day
        m.name = "Active"; m.a0 = s.dayStart; m.a1 = Math.min(Math.max(nowTs, s.dayStart + 60L), s.dayStart + 86400L); m.clock = true; m.t0 = StageRingLayout.clock(s.dayStart, m.tz); m.t1 = whole ? m.t0 : "now";      // a finished day ends where it began (also on the two clock-change days)
        m.lanes = new Lane[] { new Lane("Moving", "M", CALM), new Lane("Still", "S", SAND), new Lane("Asleep", "A", SLP) };
        int nowMin = (int) Math.max(0L, Math.min(1440L, (nowTs - s.dayStart) / 60L)); int[] mins = new int[3];
        for (int i = 0; i < nowMin; ) {
            int lane = laneOfState(s.minState[i]);
            if (lane < 0) { i++; continue; }
            int j = i + 1; while (j < nowMin && laneOfState(s.minState[j]) == lane) j++;
            m.blocks.add(new Blk(s.dayStart + 60L * i, s.dayStart + 60L * j, lane, true, Float.NaN)); mins[lane] += j - i; i = j;
        }
        int tot = mins[0] + mins[1] + mins[2];
        m.chip = new String[3]; for (int k = 0; k < 3; k++) m.chip[k] = hm(mins[k] * 60L) + " · " + Math.round(100.0 * mins[k] / Math.max(1, tot)) + " %";
        m.big = ActivityPlus.hmClock(Math.max(0, movingMin)); m.label = "ACTIVE"; int g = Math.max(30, goalMin);
        m.sub = "goal " + (g % 60 == 0 ? (g / 60) + " h" : ActivityPlus.hmClock(g)); m.frac = Math.max(0.02f, Math.min(1f, movingMin / (float) g)); m.col = DailyViews.RING_ACTIVE;
        m.legend = "From 04:00, just right of 12 o'clock, clockwise " + (whole ? "round the whole day" : "to now") + "; the ticks are clock hours. Each minute in its own lane: moving nearest the sphere, then still, then asleep "
                + "(the Activity screen's detector). No stripes: the detector gives no certainty. Empty: no records. " + NO_TRUTH;
        m.desc = "Active " + m.big + (whole ? " moving that day. Still " : " moving today. Still ") + hm(mins[1] * 60L) + ", asleep " + hm(mins[2] * 60L) + ".";
        return m;
    }
    static int laneOfState(int st) { return st == DotRing.S_MOVE ? 0 : st == DotRing.S_STILL ? 1 : st == DotRing.S_SLEEP ? 2 : -1; }

    // ------------------------------------------------------------------ STRESS: high / medium / low, 04:00 to now (v3 per minute, drawn in runs of 3 minutes or more)
    // >>> 0.128.0: Stress's 'usual' is the plain average of its 7 days before yesterday (StressV3 / StressModel Result.week), not the middle half of 30 days that 'usual' means
    //   everywhere else: the words say '7-day average'. The number itself is unchanged.
    static final String STRESS_WEEK = "7-day average";
    /** The Stress ring's line under its number: "not scored" (today < 0), "low today" (no 7-day average yet), else "7-day average 23". */
    static String stressSub(int today, double week, String level) { return today < 0 ? "not scored" : Double.isNaN(week) ? level + " today" : STRESS_WEEK + " " + Math.round(week); }
    /** Today against the 7-day average, df = round(today - average): "about your 7-day average" (within 3), "5 above your 7-day average", "4 below your 7-day average". */
    static String stressVsWeek(long df) { return Math.abs(df) <= 3 ? "about your " + STRESS_WEEK : df > 0 ? df + " above your " + STRESS_WEEK : (-df) + " below your " + STRESS_WEEK; }
    /** A Fatigue lane chip: "63 · 12.4 pts" (lane score whole, its points with one decimal as on the Fatigue page and in Z), "63" before the score is worked out, or "not worked out". */
    static String fatChip(double lane, double pts, boolean scored) { return Double.isNaN(lane) ? "not worked out" : Math.round(lane) + (scored && !Double.isNaN(pts) ? " · " + String.format(Locale.UK, "%.1f", pts) + " pts" : ""); }
    // <<< 0.128.0

    static Model stress(StressSource src, TimeZone tz) {
        Model m = new Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        long ds = src.dayStart(), now = Math.max(src.now(), ds + 60L);
        m.name = "Stress"; m.a0 = ds; m.a1 = now; m.clock = true; m.t0 = StageRingLayout.clock(ds, m.tz); m.t1 = "now";
        m.lanes = new Lane[] { new Lane("High", "H", HOT), new Lane("Medium", "M", MID), new Lane("Low", "L", CALM) };
        long[] secs = new long[3];
        for (long[] r : src.runs(ds, now)) { int lane = (int) r[2]; if (lane < 0 || lane > 2) continue; m.blocks.add(new Blk(r[0], Math.min(r[1], now), lane, r[3] != 0, Float.NaN)); secs[lane] += Math.max(0L, Math.min(r[1], now) - r[0]); }
        long tot = secs[0] + secs[1] + secs[2];
        m.chip = new String[3]; for (int k = 0; k < 3; k++) m.chip[k] = hm(secs[k]) + " · " + Math.round(100.0 * secs[k] / Math.max(1L, tot)) + " %";
        int t = src.today();
        m.big = t >= 0 ? String.valueOf(t) : "—"; m.label = "STRESS"; m.sub = stressSub(t, src.week(), src.level());      // 0.128.0: "7-day average N", was "usual N"
        m.frac = t >= 0 ? Math.max(0.02f, t / 100f) : 0f; m.col = DailyViews.RING_STRESS;
        boolean v3 = src.version() >= 3;
        m.legend = "From 04:00, just right of 12 o'clock, clockwise to now; the ticks are clock hours. High (50 and over) nearest the sphere, then medium (20 to 49), then low. "
                + (v3 ? "Scored each minute and drawn in runs of 3 minutes or more. Striped: less certain (hard physical work, held at medium at most; recovering after it; walking; "
                        + "a short or patchy minute). Asleep and the first hour after waking are not scored: faint track only. "
                      : "Per 5 minutes. Asleep and the first hour after waking are not scored: faint track only. ") + NO_TRUTH;
        m.desc = "Stress " + m.big + " today. High " + hm(secs[0]) + ", medium " + hm(secs[1]) + ", low " + hm(secs[2]) + ".";
        return m;
    }

    // ------------------------------------------------------------------ FATIGUE (FatigueV2): 14 days, each judged at the same clock time as now; lanes = its four groups
    static final int[] FAT_LANE_GROUP = { FatigueV2.G_SLEEP, FatigueV2.G_LOAD, FatigueV2.G_BODY, FatigueV2.G_STRESS };
    static final int[] FAT_COL = { SLP, SAND, CALM, HOT };
    static float fatAlpha(double v) { return v <= 0 ? 0.30f : v < 25 ? 0.38f : v < 50 ? 0.56f : v < 75 ? 0.74f : 0.92f; }
    static int levelCol(double s) { s = RingRules.shown(s); return Double.isNaN(s) ? PALE : s < RingRules.FAT_LOW_BELOW ? CALM : s < RingRules.FAT_HIGH_FROM ? MID : HOT; }

    static Model fatigue(FatigueV2.Result[] days, long nowTs, TimeZone tz) {
        Model m = new Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        int n = days == null ? 0 : days.length;
        m.name = "Fatigue"; m.a0 = 0; m.a1 = Math.max(1, n); m.clock = false; m.steps = false; m.unitSteps = new int[] { 1, 2, 3, 7 };
        m.lanes = new Lane[4];
        for (int k = 0; k < 4; k++) m.lanes[k] = new Lane(FatigueV2.GROUP_NAME[FAT_LANE_GROUP[k]], FatigueV2.GROUP_NAME[FAT_LANE_GROUP[k]].substring(0, 1), FAT_COL[k]);
        Model g = new Model(); g.tz = m.tz; g.name = m.name; g.a0 = m.a0; g.a1 = m.a1; g.clock = false; g.steps = false; g.lanes = new Lane[] { new Lane("Fatigue", "F", PALE) };
        for (int j = 0; j < n; j++) {
            FatigueV2.Result r = days[j]; long at = r.at > 0 ? r.at : nowTs;
            if (j > 0) m.ticks.add(new Tk(j, String.valueOf(dom(at, m.tz)), j - (n - 1)));
            if (j == 0) m.t0 = dateText(at, m.tz);
            for (int k = 0; k < 4; k++) {
                int gi = FAT_LANE_GROUP[k]; double v = r.lane[gi];
                if (Double.isNaN(v)) continue;
                m.blocks.add(new Blk(j + 0.04, j + 0.96, k, r.laneFull[gi], fatAlpha(v), 0, v <= 0 ? 0.22f : 1f));
            }
            if (r.scored()) { m.dots.add(new Dot(j + 0.5, levelCol(r.score))); g.blocks.add(new Blk(j + 0.04, j + 0.96, 0, true, Float.NaN, levelCol(r.score), 1f)); }
        }
        g.ticks = m.ticks; m.grid = g; m.t1 = "now"; g.t0 = m.t0; g.t1 = m.t1;
        FatigueV2.Result f = n > 0 ? days[n - 1] : null;
        m.chip = new String[4];
        for (int k = 0; k < 4; k++) { int gi = FAT_LANE_GROUP[k]; m.chip[k] = f == null ? "not worked out" : fatChip(f.lane[gi], f.lanePts[gi], f.scored()); }      // 0.128.0: points with one decimal (fatChip)
        boolean sc = f != null && f.scored();
        m.big = sc ? String.valueOf(f.rounded()) : "—"; m.label = "FATIGUE"; m.sub = sc ? f.level() : "not scored"; m.frac = sc ? Math.max(0.02f, (float) (f.score / 100.0)) : 0f; m.col = DailyViews.RING_FATIGUE;
        m.legend = "The last " + n + " days round the ring, the oldest just right of 12 o'clock, today (now) just left of it; each day is worked out at the same clock time as now, from what "
                + "was known then. Lanes from the sphere out: sleep, work load, body signs, day stress; brighter = more worse than your usual (0 to 100); a thin line = worked out and 0; "
                + "empty = not worked out; striped = fewer data than its window. The dot on the tick circle is that day's fatigue (green under 30, olive 30 to 59, magenta 60 and over). " + NO_TRUTH;
        m.desc = "Fatigue " + m.big + (sc ? ", " + f.level() : "") + ", the last " + n + " days at this time of day.";
        return m;
    }

    // ------------------------------------------------------------------ HEART WATCH: rest windows of the last 24 h
    static Model heartWatch(AlertEngine.Result a, long nowTs, TimeZone tz) {
        Model m = new Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        long now = a != null && a.winNow > 0 ? a.winNow : nowTs;
        m.name = "Heart Watch"; m.a0 = now - 86400L; m.a1 = now; m.clock = true; m.t0 = StageRingLayout.clock(now - 86400L, m.tz); m.t1 = "now";
        m.lanes = new Lane[] { new Lane("Irregular", "I", HOT), new Lane("Early beats", "E", MID), new Lane("Regular", "R", CALM) };
        int[] cnt = new int[3];
        if (a != null) for (long[] w : a.win24) {
            int fl = (int) w[4], lane = (fl & 2) != 0 ? 0 : (fl & 16) != 0 ? 1 : (fl & 4) != 0 ? 2 : -1;
            if (lane < 0) continue; cnt[lane]++;
            join(m.blocks, new Blk(w[0], w[0] + AlertEngine.WIN_S, lane, true, Float.NaN));
        }
        m.chip = new String[3]; for (int k = 0; k < 3; k++) m.chip[k] = cnt[k] + (cnt[k] == 1 ? " window" : " windows") + " · " + hm(cnt[k] * (long) AlertEngine.WIN_S);
        int tier = a == null ? AlertEngine.NONE : a.tier;
        m.big = a == null ? "—" : a.big(); m.label = "HEART WATCH"; m.sub = a == null ? "not scored" : a.caption();
        m.frac = a == null || tier == AlertEngine.NONE ? 0f : Math.max(0.02f, a.fill()); m.col = DailyViews.heartColor(tier);
        m.legend = "The last 24 hours, from just right of 12 o'clock to now; the ticks are clock hours. Each 5-minute rest window with a clean enough pulse in its own lane: irregular "
                + "nearest the sphere, then early beats (shown, not counted), then regular. Windows that could not be judged (moving, poor signal) are left empty. The word in the sphere "
                + "also takes in the night signs and the heart rate at rest (below). A screen from the pulse, not an ECG. " + NO_TRUTH;
        m.desc = "Heart Watch " + m.big + ". Last 24 hours: " + cnt[0] + " irregular, " + cnt[1] + " early-beat and " + cnt[2] + " regular rest windows.";
        return m;
    }
}
