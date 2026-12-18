package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (REM) beatSourceLine: which beats staged the night ('Stages worked out with H10 chest beats' / '... with strap beats'), read from SleepStagerV3.Result.sources (the stager is unchanged). Agent remhrv, 17 Dec (OBSERVED): with H10 R-R against strap beats only, REM moved 34.1 -> 24.0 % (31 Oct) and 22.0 -> 13.3 % (12 Dec), epoch agreement .75-.91. The 'with strap beats only REM would read X %' part is not built: it needs a second stager run per night (about a second each), not cheap.
// FILE VERSION 0.120.0 (7 Dec 2026, review): fromV3 / sureSecs: V3's blocks as drawn, and their seconds at 60 % or more, for THE WHOLE NIGHT row and the stage confidence card.
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) sleep stager V3 is the main estimate: HATCH_V3 legends read 'Hatched: the method is less certain here (below 60 %).' on the
//   ring and the hypnogram (Research adds the hatched share as its own sentence); the chips' third line reads 'Confidence 60 % or more: N %' (agreeLine(pct, mode)).
//   The confidence is the trees' 5-epoch mean probability (SleepStagerV3.confidence), no longer the forward-backward posterior. Layout, colours and SURE_MIN unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): NEW. How the night's stages are laid out on the night ring (NightRingView) and on the hypnogram (HypnogramView); Ame: "hard to distinguish between REM, deep and
//   light sleep around the circumference" and "I want an accurate representation of my night's sleep". 0.108.2 drew the night as the sphere's heart trace, one 1.5 dp beat per five minutes in
//   lilac / indigo / cyan / amber on a lilac sphere: light vs deep dE2000 9, light vs REM 0.6 for deuteranopes, light vs the sphere's own limb 6 (SL1 tools/stage_colours.py). Now:
//   (1) every stage is encoded TWICE: its own LANE (ring: deep nearest the sphere, then light, REM, awake outermost; hypnogram: awake, REM, light, deep from the top, the standard order) and its own
//   HUE from a colour-blind-safe palette (indigo, sky blue, orange, warm white: dE2000 >= 27 between any two as drawn on the page for normal, deuteranopic and protanopic vision, >= 31 tritanopic);
//   (2) a block whose confidence is under SURE_MIN (today: the two stager variants disagree) is HATCHED and lighter in its own hue, never another colour; nothing known: a gap;
//   (3) the input is a plain list of Blocks (start, end, stage, confidence), not SleepStager internals, so a new stager only has to fill that list (fromBins adapts today's five-minute bins);
//   (4) clock-hour ticks: on the ring bedtime sits just right of 12 o'clock and the night runs clockwise to waking just left of it (a 16-degree gap keeps the two apart); on the hypnogram time runs
//   along the bottom. Pure Java (no Android), tested off the phone (SL1 test/StageRingTest). Display only: no stage, minute or analysis number changes.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class StageRingLayout {
    private StageRingLayout() {}

    static final int WAKE = 0, LIGHT = 1, DEEP = 2, REM = 3;                 // = HealthModel.WAKE .. REM (the index of every stage array in the app)
    static final int C_AWAKE = 0xFFFAF7F0, C_LIGHT = 0xFF2FB4E8, C_DEEP = 0xFF3A3FCF, C_REM = 0xFFFF7A2F;
    /** Stage colours by stage index (wake, light, deep, rem): warm white, sky blue, indigo, orange. HealthViews.STAGE and RingUnits.STAGE_COL are this array, so every stage view of the app agrees. */
    static final int[] COL = { C_AWAKE, C_LIGHT, C_DEEP, C_REM };
    static final String[] NAME = { "Awake", "Light", "Deep", "REM" };
    /** Ring lanes from the sphere outwards: deep, light, REM, awake (a hypnogram turned round: deeper sleep nearer the middle). Also the order of the ring's legend chips. */
    static final int[] LANE_STAGE = { DEEP, LIGHT, REM, WAKE };
    /** Hypnogram rows from the top: awake, REM, light, deep (the standard hypnogram order). */
    static final int[] ROW_STAGE = { WAKE, REM, LIGHT, DEEP };

    static final int BG = 0xFF07090C;                                         // = HealthViews.BG, the page under the ring
    static final float SURE_MIN = 0.6f;                                       // a block under this confidence is hatched (fromBins: the 60 % agreement rule of HealthModel.stagesFor)
    static final float CONF_UNSURE = 0.4f;                                    // the confidence fromBins gives a bin where the variants disagree
    static final float BAND_ALPHA = 0.92f, STRIPE_ALPHA = 0.90f, UNSURE_UNDER = 0.16f, GLOW_ALPHA = 0.10f, GUIDE_ALPHA = 0.07f, STEP_ALPHA = 0.30f;
    static final float GAP_DEG = 16f;                                         // the ring's gap at 12 o'clock between waking (left of it) and bedtime (right of it)
    static final float PITCH = 0.065f;                                        // ring lane pitch as a share of the view's half size
    static final float BAND = 0.72f;                                          // band width as a share of the pitch (ring and hypnogram rows)
    static final float PITCH_PAGE = 0.074f, BAND_PAGE = 0.78f;                // 0.131.0: the big ring on a ring page (Model.page): wider pitch and bands, about 28 % thicker bands on screen

    static int color(int stage) { return stage >= 0 && stage < COL.length ? COL[stage] : 0; }
    static boolean valid(int stage) { return stage >= 0 && stage <= 3; }

    // ------------------------------------------------------------------ the input: blocks
    /** One stretch of the night: unix seconds [start, end), a stage (WAKE .. REM) and a confidence 0..1 (under SURE_MIN: hatched). */
    static final class Block {
        final long start, end; final int stage; final float conf;
        Block(long start, long end, int stage, float conf) { this.start = start; this.end = end; this.stage = stage; this.conf = conf != conf ? 0f : Math.max(0f, Math.min(1f, conf)); }
        boolean sure() { return conf >= SURE_MIN; }
        long secs() { return Math.max(0L, end - start); }
    }

    /**
     * Today's stager output as blocks: five-minute bins from binStart (HealthModel.Data.binStage / binSure / binStart), consecutive bins of one stage and one certainty merged, sure = 1.0,
     * disagreeing = CONF_UNSURE; bins with no stage (-1) are left out (a gap); the last bin ends at end when end is inside it (end <= 0: whole bins). Sorted, never overlapping.
     */
    static List<Block> fromBins(int[] stage, boolean[] sure, long binStart, long end) {
        List<Block> out = new ArrayList<Block>();
        if (stage == null) return out;
        int n = stage.length, i = 0;
        while (i < n) {
            int st = stage[i];
            boolean sr = sure == null || (i < sure.length && sure[i]);
            int j = i + 1;
            while (j < n && stage[j] == st && (sure == null || (j < sure.length && sure[j])) == sr) j++;
            if (valid(st)) {
                long s = binStart + 300L * i, e = binStart + 300L * j;
                if (end > s && end < e) e = end;
                if (e > s) out.add(new Block(s, e, st, sr ? 1f : CONF_UNSURE));
            }
            i = j;
        }
        return out;
    }

    /** Seconds per stage (wake, light, deep, rem) in the blocks. */
    static long[] secs(List<Block> bl) {
        long[] s = new long[4];
        if (bl != null) for (Block b : bl) if (valid(b.stage)) s[b.stage] += b.secs();
        return s;
    }

    /** 0.120.0 review: sleep stager V3's own blocks (Result.blocks, cut where its confidence crosses 60 %; segs when there are none), as the ring and the hypnogram draw
     *  them. One source for the drawing, the chips, THE WHOLE NIGHT row and the stage confidence card, so their 60 % figures are the same time share. Never null. */
    static List<Block> fromV3(SleepStagerV3.Result v) {
        List<Block> out = new ArrayList<Block>();
        if (v == null) return out;
        for (SleepStagerV3.Seg s : v.blocks.isEmpty() ? v.segs : v.blocks) out.add(new Block(s.start, s.end, s.stage, s.conf));
        return out;
    }

    /** 0.120.0 review: seconds per stage (wake, light, deep, rem) at or over SURE_MIN, i.e. not hatched. */
    static long[] sureSecs(List<Block> bl) {
        long[] s = new long[4];
        if (bl != null) for (Block b : bl) if (valid(b.stage) && b.sure()) s[b.stage] += b.secs();
        return s;
    }

    /** Percent of the staged night per stage, each rounded on its own (as THE WHOLE NIGHT rows on Rest show them, so the two agree). */
    static int[] percents(long[] secs) {
        int[] p = new int[4];
        long tot = 0; for (int k = 0; k < 4; k++) tot += Math.max(0L, secs[k]);
        if (tot <= 0) return p;
        for (int k = 0; k < 4; k++) p[k] = (int) Math.round(100.0 * Math.max(0L, secs[k]) / tot);
        return p;
    }

    /** Share (0..100) of the staged time that is hatched (confidence under SURE_MIN). */
    static int unsurePct(List<Block> bl) {
        long all = 0, bad = 0;
        if (bl != null) for (Block b : bl) if (valid(b.stage)) { all += b.secs(); if (!b.sure()) bad += b.secs(); }
        return all == 0 ? 0 : (int) Math.round(100.0 * bad / all);
    }

    /** Share (0..100) of one stage's time where the estimates agree (confidence at or over SURE_MIN); -1 when the stage has no time. */
    static int agreePct(List<Block> bl, int st) {
        long all = 0, ok = 0;
        if (bl != null) for (Block b : bl) if (b.stage == st) { all += b.secs(); if (b.sure()) ok += b.secs(); }
        return all == 0 ? -1 : (int) Math.round(100.0 * ok / all);
    }

    /** Hypnogram steps: {unix time, stage before, stage after} where one block hands over to the next of another stage with no gap between them. */
    static List<long[]> steps(List<Block> bl) {
        List<long[]> out = new ArrayList<long[]>();
        if (bl == null) return out;
        for (int k = 1; k < bl.size(); k++) {
            Block a = bl.get(k - 1), b = bl.get(k);
            if (a.stage != b.stage && a.end == b.start && valid(a.stage) && valid(b.stage)) out.add(new long[] { b.start, a.stage, b.stage });
        }
        return out;
    }

    // ------------------------------------------------------------------ the ring: geometry
    /** The ring lane of a stage (0 = nearest the sphere), or -1. */
    static int lane(int stage) {
        for (int k = 0; k < LANE_STAGE.length; k++) if (LANE_STAGE[k] == stage) return k;
        return -1;
    }

    /** Radii in px of one night ring: the sphere's limb, the four lane centres (by lane), the band width, the hour ticks and the label circle. */
    static final class Geometry {
        float half, sphereR, pitch, band, outerEdge, tickIn, tickOut, labelR;
        final float[] laneR = new float[4];
        float radius(int stage) { int k = lane(stage); return k < 0 ? Float.NaN : laneR[k]; }
        /** The inner edge of the innermost band. */
        float innerEdge() { return laneR[0] - band / 2f; }
    }

    /**
     * The ring in a square view of half size half px. labelPx: the height of the hour labels in px (0: no labels, Today's small card). The awake band ends inside the ticks and labels;
     * lanes PITCH * half apart (at least 4 dp), bands BAND of that; the sphere's limb a little inside the deep band (at least 3 dp clear of it).
     */
    static Geometry geometry(float half, float density, float labelPx) { return geometry(half, density, labelPx, false); }

    /** wide (0.131.0): a ring page's big ring, PITCH_PAGE / BAND_PAGE in place of PITCH / BAND; everything else as before. */
    static Geometry geometry(float half, float density, float labelPx, boolean wide) {
        Geometry g = new Geometry();
        float dp = Math.max(0.5f, density);
        g.half = half;
        float tickLen = Math.max(3f * dp, 0.024f * half), tickGap = Math.max(1.5f * dp, 0.012f * half);
        float room = labelPx > 0f ? labelPx * 1.30f + 2f * dp : 0.04f * half;
        g.outerEdge = half - room - tickLen - tickGap;
        g.pitch = Math.max(4f * dp, (wide ? PITCH_PAGE : PITCH) * half);
        g.band = (wide ? BAND_PAGE : BAND) * g.pitch;
        for (int k = 0; k < 4; k++) g.laneR[k] = g.outerEdge - g.band / 2f - (3 - k) * g.pitch;
        float clear = Math.max(3f * dp, 0.35f * g.pitch);
        g.sphereR = Math.max(6f, g.innerEdge() - clear);
        g.tickIn = g.outerEdge + tickGap; g.tickOut = g.tickIn + tickLen;
        g.labelR = labelPx > 0f ? g.tickOut + 1f * dp + labelPx * 0.62f : Float.NaN;
        return g;
    }

    // ------------------------------------------------------------------ the ring: angles (degrees clockwise from 12 o'clock)
    /** Where unix time ts falls on the ring of a night from bed to end: bed at GAP_DEG / 2, end at 360 - GAP_DEG / 2 (clamped). */
    static float deg(long ts, long bed, long end) {
        if (end <= bed) return GAP_DEG / 2f;
        double f = (ts - bed) / (double) (end - bed);
        f = Math.max(0.0, Math.min(1.0, f));
        return (float) (GAP_DEG / 2.0 + f * (360.0 - GAP_DEG));
    }
    /** Android's angle (0 = 3 o'clock, clockwise) of a ring angle. */
    static float android(float deg) { return deg - 90f; }

    // ------------------------------------------------------------------ the hypnogram: rows and time
    /** The hypnogram row of a stage (0 = top: awake), or -1. */
    static int row(int stage) {
        for (int k = 0; k < ROW_STAGE.length; k++) if (ROW_STAGE[k] == stage) return k;
        return -1;
    }

    /** x in px of unix time ts on a hypnogram whose plot runs from x0 (bed) to x0 + w (end), clamped. */
    static float x(long ts, long bed, long end, float x0, float w) {
        if (end <= bed) return x0;
        double f = (ts - bed) / (double) (end - bed);
        return x0 + (float) (w * Math.max(0.0, Math.min(1.0, f)));
    }

    /** The centre y of row r (0..3) in a plot from top y0 of height h (four equal rows). */
    static float rowY(int r, float y0, float h) { return y0 + h * (r + 0.5f) / 4f; }

    // ------------------------------------------------------------------ hour ticks (both views)
    /** A clock hour inside the night: its unix time, the local hour (0..23), whether it gets a label. */
    static final class Tick {
        final long ts; final int hour; boolean label;
        Tick(long ts, int hour) { this.ts = ts; this.hour = hour; }
    }

    /** Every whole local hour strictly after bed and before end, in tz (null: UTC); none for a span that is empty or over 24 hours (not a night). No labels yet (see label). */
    static List<Tick> ticks(long bed, long end, TimeZone tz) { return ticks(bed, end, tz, 86400L); }

    /** As ticks(bed, end, tz) for a span of up to maxSpan seconds (0.125.0: the daily Recovery sphere's window is 20 to 48 hours; the night views keep the 24-hour limit above). */
    static List<Tick> ticks(long bed, long end, TimeZone tz, long maxSpan) {
        List<Tick> out = new ArrayList<Tick>();
        if (end <= bed || end - bed > maxSpan || bed <= 0L) return out;
        long off = tz == null ? 0L : tz.getOffset(bed * 1000L) / 1000L;
        long t = Math.floorDiv(bed + off, 3600L) * 3600L - off;
        if (t <= bed) t += 3600L;
        for (; t < end && out.size() < 48; t += 3600L) {
            long o = tz == null ? 0L : tz.getOffset(t * 1000L) / 1000L;
            out.add(new Tick(t, (int) Math.floorMod(Math.floorDiv(t + o, 3600L), 24L)));
        }
        return out;
    }

    /**
     * Labels every step-th hour: the smallest step (1, 2, 3 or 4) at which labels are at least 1.8 label widths apart, given the length one hour takes (px); and none within clear px
     * of either end (where the bedtime and waking labels sit). pos[k]: the position (px along the axis or the label circle) of tick k; lo / hi: the positions of bed and end. Returns the step.
     */
    static int label(List<Tick> ticks, float[] pos, float perHourPx, float labelW, float lo, float hi, float clear) {
        int step = 1;
        if (perHourPx > 0f) while (step < 4 && perHourPx * step < 1.8f * labelW) step++;
        for (int k = 0; k < ticks.size(); k++) {
            Tick t = ticks.get(k);
            float p = pos != null && k < pos.length ? pos[k] : Float.NaN;
            t.label = t.hour % step == 0 && p == p && p - lo >= clear && hi - p >= clear;
        }
        return step;
    }

    static String hh(int hour) { return String.format(Locale.UK, "%02d", ((hour % 24) + 24) % 24); }

    /** "23:12" in tz (null: UTC). */
    static String clock(long ts, TimeZone tz) {
        long o = tz == null ? 0L : tz.getOffset(ts * 1000L) / 1000L;
        long s = Math.floorMod(ts + o, 86400L);
        return String.format(Locale.UK, "%02d:%02d", s / 3600L, (s / 60L) % 60L);
    }

    // ------------------------------------------------------------------ words
    /** "1:31" (h:mm, as HealthModel.hmShort). */
    static String hmShort(long seconds) {
        int m = (int) Math.round(Math.max(0L, seconds) / 60.0);
        return (m / 60) + ":" + String.format(Locale.UK, "%02d", m % 60);
    }

    /** The second line of a legend chip: "1:31 · 20%". */
    static String chipLine(long secs, int pct) { return hmShort(secs) + " \u00b7 " + pct + "%"; }

    /** The third line of a legend chip in Research mode: "agree 74%" (the share of that stage's time where the two estimates agree; never "sure": no wrist estimate is), "no time" when none. */
    static String agreeLine(int agreePct) { return agreePct < 0 ? "no time" : "agree " + agreePct + "%"; }

    /** 0.120.0 (SL11c): with V3 driving the night (HATCH_V3) the line is the share of the stage's time at 60 % confidence or more: "Confidence 60 % or more: 74 %". */
    static String agreeLine(int agreePct, int mode) {
        if (mode != HATCH_V3) return agreeLine(agreePct);
        return agreePct < 0 ? "no time" : "Confidence 60 % or more: " + agreePct + " %";
    }

    /** The plain one-line note that goes with every stage view. */
    static final String NOTE = "Estimated from heart rate and movement; not a sleep-lab measurement.";

    /** 0.119.0 (SL11): what the hatching means. HATCH_AGREE = today's stager, its two runs disagree; HATCH_V3 = sleep stager V3 drives the blocks, its confidence is
     *  under 60 % (0.120.0: the trees' 5-epoch mean probability, calibrated on the lab nights); HATCH_SECOND = today's stager drawn, V3 (a second estimate) disagrees. */
    static final int HATCH_AGREE = 0, HATCH_V3 = 1, HATCH_SECOND = 2;

    /** The sentence under the ring. research: also how the stripes are made and the share striped. */
    // 0.145.0 REM begin
    /** The line under the Rest page's stages: which beats the stager used (SleepStagerV3.Result.sources names them 'beat intervals (H10)' / '(optical)'); null when not known. */
    static String beatSourceLine(String sources) {
        if (sources == null) return null;
        if (sources.contains("beat intervals (H10)")) return "Stages worked out with H10 chest beats. Stage estimates move with the beat source: on 2 checked nights REM read 9 to 10 points lower with strap beats only.";
        if (sources.contains("beat intervals (optical)")) return "Stages worked out with strap beats.";
        return null;
    }
    // 0.145.0 REM end
    static String ringLegend(boolean research, int unsurePct) { return ringLegend(research, unsurePct, HATCH_AGREE); }

    static String ringLegend(boolean research, int unsurePct, int mode) {
        StringBuilder b = new StringBuilder();
        b.append("Bedtime is just right of 12 o'clock and the night runs clockwise to waking, just left of it; the ticks are clock hours. ");
        b.append("Each stage has its own lane and colour: deep nearest the sphere, then light, REM, and awake on the outside. ");
        b.append(hatchLine(research, unsurePct, "Striped", mode));
        if (research) b.append(mode == HATCH_V3 ? " 'Confidence 60 % or more' under each stage is the share of its time at that confidence." : " 'Agree' under each stage is the share of its time where they agree.");
        return b.toString();
    }

    /** "Hatched blocks are less certain." / the research version with the share of the night. */
    static String hatchLine(boolean research, int unsurePct, String word) { return hatchLine(research, unsurePct, word, HATCH_AGREE); }

    static String hatchLine(boolean research, int unsurePct, String word, int mode) {
        if (mode == HATCH_V3) return "Hatched: the method is less certain here (below 60 %)." + (research ? " Hatched: " + unsurePct + " % of the night." : "");      // 0.120.0: one wording on the ring and the hypnogram
        if (mode == HATCH_SECOND && research) return word + " blocks: a second estimate (all sensors, fitted on lab sleep studies, no clock) disagrees there (" + unsurePct + "% of the night).";
        if (research) return word + " blocks: the two stage estimates (heart rate and movement, and the same with the beat intervals) disagree there (" + unsurePct + "% of the night).";
        return word + " blocks are less certain.";
    }

    /** The lines under the hypnogram: what it shows, the hatching, and NOTE. */
    static String hypnoLegend(boolean research, int unsurePct) { return hypnoLegend(research, unsurePct, HATCH_AGREE); }

    static String hypnoLegend(boolean research, int unsurePct, int mode) {
        return "Time runs left to right from bedtime to waking; awake at the top, then REM, light and deep. " + hatchLine(research, unsurePct, "Hatched", mode) + "\n" + NOTE;
    }

    /** For TalkBack: the night in words. */
    static String describe(String asleep, long bed, long end, long[] secs, TimeZone tz) {
        return "Night stages. " + (asleep == null || asleep.length() == 0 ? "" : "Asleep " + asleep + ". ") + "From " + clock(bed, tz) + " to " + clock(end, tz) + ". " + split(secs);
    }

    /** "Awake 0:59, 13 percent. REM 2:06, 28 percent. ..." (the hypnogram's order). */
    static String split(long[] secs) {
        int[] p = percents(secs);
        StringBuilder b = new StringBuilder();
        for (int st : ROW_STAGE) b.append(b.length() == 0 ? "" : " ").append(NAME[st]).append(" ").append(hmShort(secs[st])).append(", ").append(p[st]).append(" percent.");
        return b.toString();
    }
}
