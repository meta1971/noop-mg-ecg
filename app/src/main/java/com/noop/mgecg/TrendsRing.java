package com.noop.mgecg;
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) ECG dots use the Baseline call of the card (TrendsScreen.cardUsual -> ecgUsual): inside = within the middle 80 % of comparable earlier readings
//   (p10 to p90, placed on the rim by where in it), slightly outside = outside it by no more than the reading's own error (soft, not counted), clearly outside = Baseline's CLEAR call
//   (lit, counted). Nights unchanged (the middle half and one band width, as 0.110.0).

// FILE VERSION 0.110.0 (4 Dec 2026): NEW. The TRENDS ring on Today, "all measures vs your usual" (owner's choice 4 Dec): the same glowing particle sphere as the other rings (SphereRing, look unchanged)
//   with ONE DOT PER MEASURE in a fixed place round it (the night measures, then the ECG reading measures, in the Trends screen's order; labelled round the big ring at the top of the Trends screen).
//   Every dot is the Trends card's own verdict: the usual of the card (TrendsScreen.cardUsual: the middle half of your own values in the 30 days before the newest one, TrendStats.usual; ECG measures
//   against the same time of day when the card uses it; QT, QTc, T and Tp-Te only from readings of the newest method, TrendSeries.ecg) and its pill (TrendText.usualChip). No second usual is worked out here.
//   Place: on the rim = inside your usual (from its low edge to its high edge); inward = below it, outward = above it, by how many band widths (the band, never under the measure's smallest spread
//   worth believing), up to 2. Colour: green the better way, amber the other way, grey-teal where the measure has no better direction, white inside the band. A measure still learning its usual, or
//   with no values, is a dim hollow mark; a measure whose newest value is old (the card's "latest N days ago": nights over 3 days, ECG over 10) is hollow and not counted.
//   Centre (owner's choice 4 Dec): how many measures are CLEARLY outside their usual, more than one band width beyond its edge, "of N" (N = measures with a usual and a recent value). Those dots are
//   fully lit; a measure only slightly outside (up to one band width) keeps its place in a softer version of its colour and is not counted. The cards' pills are unchanged (any value outside the band).
//   Built off the main thread and kept (the ECG reports are read again only when a report or the notes change).
//   The model, places, colours and words are pure Java (tested off the phone: T110 harness); only the drawing and the view use Android.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

final class TrendsRing {
    private TrendsRing() {}

    /** The ring's own colour (a hue none of the seven rings uses). */
    static final int COLOR = 0xFFE066F5;
    static final int GREY_TEAL = 0xFF8CC8C4;
    static final long SEED = 0x7E2D50L;

    /** One fixed place per measure, clockwise from 12 o'clock: the night measures of the Trends screen, then its ECG measures (TrendSeries.nights, rhythm, ecg names and order). */
    static final String[] SLOTS = { "Recovery", "Resting HR", "HRV", "Sleep", "Breathing", "Skin temp", "Blood oxygen", "Sleep pulse scatter",
            "ECG heart rate", "ECG HRV", "QTc", "QT", "QRS", "R height", "Clean beats", "Signal noise", "P wave", "PR interval", "T wave", "ST level", "Tp-Te" };
    static final String[] SHORT = { "Recovery", "RHR", "HRV", "Sleep", "Breath", "Skin", "SpO2", "Scatter",
            "ECG HR", "ECG HRV", "QTc", "QT", "QRS", "R", "Beats", "Noise", "P", "PR", "T", "ST", "Tp-Te" };
    static final int NIGHT_SLOTS = 8;

    // the dot's distance from the centre as a share of the sphere radius R
    static final double RIM_LO = 0.90, RIM_HI = 1.02;     // inside the usual: from the band's low edge (RIM_LO) to its high edge (RIM_HI)
    static final double GAP = 0.04, SPAN = 0.12, CAP = 2.0;     // outside: a GAP off the rim, then SPAN more at CAP band widths beyond the edge (no further)
    static final double CLEAR = 1.0;                             // counted: more than CLEAR band widths beyond the band's edge ("clearly outside"); up to it "slightly outside"

    static final int NONE = 0, LEARNING = 1, OLD = 2, JUDGED = 3;

    static final class Dot {
        int slot; String name, shortName; boolean ecg; int good;
        int state = NONE;
        TrendSeries.Series series, used;            // the measure's series; the one its usual came from (the card's)
        TrendStats.Usual u = new TrendStats.Usual();
        String ctx = "", verdict = "No values yet"; int kind = TrendText.LEARNING;      // the card's pill text and kind
        int side;                                    // -1 below the usual, 0 inside, 1 above (TrendStats.Usual.side)
        double width = Double.NaN;                   // band width the distance is counted in: max(p75 - p25, smallest spread)
        double over = Double.NaN;                    // band widths beyond the band's edge (0 inside)
        double r = Double.NaN;                       // place, share of R
        double ageDays = Double.NaN;                 // age of the newest value
        int callClear = -1;                          // 0.117.0 (B1): ECG on Baseline's usual: 1 the call is a clear change, 0 within the reading's own error; -1 nights (band widths decide)
        boolean outside() { return state == JUDGED && side != 0; }
        boolean clear() { return outside() && (callClear >= 0 ? callClear == 1 : over > CLEAR); }          // counted in the centre
        boolean slight() { return outside() && !clear(); }      // shown, softer, not counted
    }

    static final class Model {
        final Dot[] dots = new Dot[SLOTS.length];
        int clear, slight, judged, learning, old, none;      // clear = the centre number; slight = outside by up to one band width
        boolean ecgPending;                          // the ECG measures are still being read
    }

    static int slotOf(String name) { for (int k = 0; k < SLOTS.length; k++) if (SLOTS[k].equals(name)) return k; return -1; }

    /** Inside the band: RIM_LO..RIM_HI by place in the band; below / above: GAP + SPAN * min(over, CAP) / CAP off the rim, inward / outward. */
    static double radius(double v, double p25, double p75, double width) {
        if (v > p75) return RIM_HI + GAP + SPAN * Math.min((v - p75) / width, CAP) / CAP;
        if (v < p25) return RIM_LO - GAP - SPAN * Math.min((p25 - v) / width, CAP) / CAP;
        double x = p75 > p25 ? (v - p25) / (p75 - p25) : 0.5;
        return RIM_LO + x * (RIM_HI - RIM_LO);
    }

    /** A value older than this (days) is not "now": the card's own "latest N days ago" rule. */
    static double oldAfter(TrendSeries.Series s) { return TrendsScreen.oldAfter(s); }

    /** The model of every measure in all (any order; names outside SLOTS are left out; the first series of a name counts). nowDay = unix days now. */
    static Model build(List<TrendSeries.Series> all, double nowDay, boolean ecgPending) {
        Model m = new Model(); m.ecgPending = ecgPending;
        for (int k = 0; k < SLOTS.length; k++) { Dot d = new Dot(); d.slot = k; d.name = SLOTS[k]; d.shortName = SHORT[k]; d.ecg = k >= NIGHT_SLOTS; m.dots[k] = d; }
        if (all != null) for (TrendSeries.Series s : all) {
            if (s == null) continue;
            int k = slotOf(s.name); if (k < 0 || m.dots[k].series != null) continue;
            try { fill(m.dots[k], s, nowDay); } catch (Throwable e) { Dot d = new Dot(); d.slot = k; d.name = SLOTS[k]; d.shortName = SHORT[k]; d.ecg = k >= NIGHT_SLOTS; m.dots[k] = d; }
        }
        for (Dot d : m.dots) {
            if (d.state == JUDGED) { m.judged++; if (d.clear()) m.clear++; else if (d.slight()) m.slight++; }
            else if (d.state == OLD) m.old++; else if (d.state == LEARNING) m.learning++; else m.none++;
        }
        return m;
    }

    static void fill(Dot d, TrendSeries.Series s, double nowDay) {
        d.series = s; d.good = s.good; d.ecg = s.ecg;
        if (s.size() == 0) { d.state = NONE; return; }
        TrendsScreen.CardUsual cu = TrendsScreen.cardUsual(s);
        d.used = cu.used; d.u = cu.u; d.ctx = cu.ctx;
        Object[] ch = TrendText.usualChip(s, d.u); d.verdict = (String) ch[0]; d.kind = (Integer) ch[1];
        if (!d.u.enough) { d.state = LEARNING; return; }
        d.side = d.u.side;
        double lo = d.u.baseline ? d.u.p10 : d.u.p25, hi = d.u.baseline ? d.u.p90 : d.u.p75;      // 0.117.0 (B1): ECG: your usual is p10 to p90 of comparable readings
        d.width = Math.max(hi - lo, s.minSpread);
        if (!(d.width > 0)) d.width = 1e-9;
        d.over = d.side > 0 ? Math.max(0.0, d.u.last - hi) / d.width : d.side < 0 ? Math.max(0.0, lo - d.u.last) / d.width : 0.0;
        d.r = radius(d.u.last, lo, hi, d.width);
        if (d.u.baseline) d.callClear = d.u.clear ? 1 : 0;
        d.ageDays = nowDay - d.u.lastDay;
        d.state = d.ageDays > oldAfter(s) ? OLD : JUDGED;
    }

    // ------------------------------------------------------------------ pure: words
    static String big(Model m) { return m == null || m.judged == 0 ? "\u2014" : String.valueOf(m.clear); }

    /** Today's caption under the ring. */
    static String cap(Model m) {
        if (m == null) return "reading\u2026";
        if (m.judged == 0) return m.old > 0 ? "not recent" : m.learning > 0 ? "learning" : "no data";
        return "of " + m.judged + " clearly outside";
    }

    /** The sphere is lit whole once at least one measure is counted (the dots carry the verdicts), dark before. */
    static float frac(Model m) { return m == null || m.judged == 0 ? 0f : 1f; }

    static String word(Dot d) {
        if (d.state == NONE) return "no values yet";
        if (d.state == LEARNING) return "learning your usual";
        String w = d.side > 0 ? "above your usual" : d.side < 0 ? "below your usual" : "inside your usual";
        // was: if (d.side != 0) w += String.format(Locale.UK, " by %.1f band width%s", d.over, Math.abs(d.over - 1.0) < 0.05 ? "" : "s") + (d.over > CLEAR ? ", clearly outside (counted)" : ", slightly outside (not counted)");      // 0.155.0 DOTWORD (was)
        if (d.side != 0) w += String.format(Locale.UK, " by %.1f band width%s", d.over, Math.abs(d.over - 1.0) < 0.05 ? "" : "s") + ((d.callClear >= 0 ? d.callClear == 1 : d.over > CLEAR) ? ", clearly outside" + (d.state == JUDGED ? " (counted)" : "") : ", slightly outside (not counted)");      // 0.155.0 DOTWORD
        return w;
    }

    /** The lines under the big ring: clearly outside (counted), slightly outside (not counted), and what has no recent usual. */
    static String outsideLine(Model m) {
        if (m == null) return "Reading your measures\u2026";
        StringBuilder b = new StringBuilder();
        if (m.judged == 0 && m.old > 0) b.append("No measure has a recent value: a night counts for 3 days, an ECG reading for 10.");
        else if (m.judged == 0 && m.learning > 0) b.append("No measure has a usual yet: each needs ").append(TrendStats.USUAL_MIN).append(" values in the ").append((int) TrendStats.USUAL_DAYS).append(" days before its newest one.");
        else if (m.judged == 0) b.append(m.ecgPending ? "No night values yet." : "No values yet: the ring fills in as nights and ECG readings come in.");
        else {
            if (m.clear == 0) b.append("None of the ").append(m.judged).append(" measures is clearly outside your usual (more than one band width).");
            else { b.append("Clearly outside your usual, ").append(m.clear).append(" of ").append(m.judged).append(" (more than one band width): "); list(b, m, 1); b.append('.'); }
            if (m.slight > 0) { b.append("  Slightly outside, not counted (up to one band width): "); list(b, m, 2); b.append('.'); }
            int in = m.judged - m.clear - m.slight; if (in > 0) b.append("  Inside your usual: ").append(in).append('.');
        }
        if (m.old > 0) { b.append("  Not counted, newest value not recent: "); list(b, m, 3); b.append('.'); }
        if (m.learning > 0) { b.append("  Still learning: "); list(b, m, 4); b.append('.'); }
        if (m.ecgPending) b.append("  Reading your ECG readings\u2026");
        return b.toString();
    }

    /** which: 1 clearly outside, 2 slightly outside (with above / below), 3 old, 4 learning (names only). */
    private static void list(StringBuilder b, Model m, int which) {
        int k = 0;
        for (Dot d : m.dots) {
            boolean in = which == 1 ? d.clear() : which == 2 ? d.slight() : which == 3 ? d.state == OLD : d.state == LEARNING;
            if (!in) continue; if (k++ > 0) b.append(", "); b.append(d.name); if (which <= 2) b.append(d.side > 0 ? " above" : " below");
        }
    }

    /** The tapped dot's line: the card's headline, the verdict and where its usual came from. when = TrendsScreen.when(...) or "latest". */
    static String describe(Dot d, String when) {
        if (d == null) return "";
        if (d.series == null || d.state == NONE) return d.name + ": no values yet.";
        String h = TrendText.headlineText(d.series, d.u, when);
        StringBuilder b = new StringBuilder(d.name).append(": ").append(h);
        if (d.state != LEARNING) b.append("  \u00b7  ").append(word(d));
        if (d.ctx != null && !d.ctx.isEmpty()) b.append("  \u00b7  usual of your ").append(d.ctx);
        if (d.state == OLD) b.append("  \u00b7  latest ").append((int) d.ageDays).append(" days ago, not counted");
        return b.toString();
    }

    static final String LEGEND = "One dot per measure, always in the same place (names round the ring). On the rim: inside your usual, the middle half of your own values in the 30 days before the newest one, as on the cards below. "
            + "Inward: below it; outward: above it, by how many band widths (up to 2). Green the better way, amber the other way, grey-teal where higher or lower is neither, white inside your usual. "
            + "The number counts the measures CLEARLY outside, more than one band width beyond the band: their dots are fully lit; a dot in a softer colour is only slightly outside and not counted. "
            + "A hollow mark is still learning its usual, has no values, or its newest value is not recent (nights over 3 days, ECG over 10): those are not counted. "
            + "ECG measures use the usual of their card: the middle 80 % of your comparable earlier readings (same strap, lead, posture and time of day), and a dot is clearly outside only when the reading sits outside it by more than its own measurement error.";

    /** Digest of what the ring shows (to redraw only when it changed). */
    static String digest(Model m) {
        if (m == null) return "null";
        StringBuilder b = new StringBuilder().append(m.clear).append('/').append(m.slight).append('/').append(m.judged).append(m.ecgPending ? 'p' : '-');
        for (Dot d : m.dots) b.append('|').append(d.state).append(d.side).append(d.kind).append(Double.isNaN(d.r) ? "n" : String.valueOf(Math.round(d.r * 1000)));
        return b.toString();
    }

    // ------------------------------------------------------------------ pure: places and looks
    static int withA(int c, float a) { return (Math.max(0, Math.min(255, Math.round(a * 255f))) << 24) | (c & 0xFFFFFF); }

    /** The colour of a measure's verdict (the card's pill kind): green better, amber the other way, grey-teal no better direction, white inside, muted learning. */
    static int color(Dot d) {
        switch (d.kind) {
            case TrendText.BETTER: return GREEN;
            case TrendText.WATCH: return GOLD;
            case TrendText.NEUTRAL: return GREY_TEAL;
            case TrendText.USUAL: return INK;
            default: return MUT;
        }
    }

    /** Clockwise turn (0..1 from 12 o'clock) of a slot: at the R spike of its beat on the big ring's trace (one beat per slot). */
    static double turn(int slot) { return (slot + SphereRing.R_PEAK_U) / (double) SLOTS.length; }

    static final int HOLLOW = 0, SOLID = 1, GLOW = 2, SOFT = 3;      // SOFT: slightly outside, the verdict colour softened, no glow
    static final float SOFT_ALPHA = 0.5f;

    /** One drawn mark: centre, radius, colour and alpha; GLOW marks a soft disc of radius glow under them; SOLID, SOFT and GLOW a dark edge of width edge; HOLLOW a ring of stroke width edge. */
    static final class Mark { int slot; float x, y, rad, glow, edge; int color; float alpha; int type; }

    /** The marks of the model round a sphere of radius R at (cx, cy); dp = pixels per dp; big = the Trends page ring. Hollow marks first, then inside, slightly outside, clearly outside (on top). */
    static Mark[] marks(Model m, float cx, float cy, float R, float dp, boolean big) {
        if (m == null) return new Mark[0];
        List<Mark> lo = new ArrayList<>(), mid = new ArrayList<>(), soft = new ArrayList<>(), hi = new ArrayList<>();
        float rIn = (big ? 3.6f : 1.8f) * dp, rOut = (big ? 5.2f : 2.7f) * dp, rHol = (big ? 3.4f : 1.8f) * dp, edge = Math.max(1f, (big ? 0.8f : 0.6f) * dp), ring = Math.max(1f, (big ? 1.3f : 0.9f) * dp);
        for (Dot d : m.dots) {
            Mark k = new Mark(); k.slot = d.slot;
            double rr = d.state == JUDGED || d.state == OLD ? d.r : 0.5 * (RIM_LO + RIM_HI), t = turn(d.slot) * 2.0 * Math.PI;
            k.x = cx + (float) (R * rr * Math.sin(t)); k.y = cy - (float) (R * rr * Math.cos(t));
            if (d.slight()) { k.type = SOFT; k.rad = rOut * 0.85f; k.edge = edge; k.color = color(d); k.alpha = SOFT_ALPHA; soft.add(k); }
            else if (d.clear()) { k.type = GLOW; k.rad = rOut; k.glow = rOut * (big ? 2.1f : 1.8f); k.edge = edge; k.color = color(d); k.alpha = 1f; hi.add(k); }
            else if (d.state == JUDGED) { k.type = SOLID; k.rad = rIn; k.edge = edge; k.color = INK; k.alpha = 0.85f; mid.add(k); }
            else if (d.state == OLD) { k.type = HOLLOW; k.rad = d.side != 0 ? rOut : rIn; k.edge = ring; k.color = d.side != 0 ? color(d) : INK; k.alpha = 0.6f; lo.add(k); }
            else { k.type = HOLLOW; k.rad = rHol; k.edge = ring; k.color = MUT; k.alpha = d.state == LEARNING ? 0.75f : 0.45f; lo.add(k); }
        }
        List<Mark> all = new ArrayList<>(lo); all.addAll(mid); all.addAll(soft); all.addAll(hi);
        return all.toArray(new Mark[0]);
    }

    /** The big ring's heart trace: one beat per slot. Outside: the verdict colour, height by distance, full brightness when clearly outside, softer when slightly; inside: a faint white beat; learning, old or no values: fainter. No spark. */
    static SphereRing.Beats beats(Model m) {
        if (m == null) return null;
        SphereRing.Beats b = new SphereRing.Beats(SLOTS.length);
        for (Dot d : m.dots) {
            int k = d.slot;
            if (d.outside()) { b.h[k] = 0.35f + 0.65f * (float) (Math.min(d.over, CAP) / CAP); b.col[k] = color(d); b.al[k] = d.clear() ? 1f : SOFT_ALPHA; }
            else if (d.state == JUDGED) { b.h[k] = 0.35f; b.col[k] = RingUnits.OUTLINE; b.al[k] = 1f; }
            else { b.h[k] = 0.35f; b.col[k] = RingUnits.OUTLINE; b.al[k] = 0.55f; }
        }
        b.ring = -1;
        return b;
    }

    // ------------------------------------------------------------------ Android: drawing
    /** The dots over a sphere of radius R at (cx, cy). */
    static void drawDots(Canvas cv, float dp, float cx, float cy, float R, Model m, boolean big) {
        Mark[] ks = marks(m, cx, cy, R, dp, big);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (Mark k : ks) {
            if (k.type == HOLLOW) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(k.edge); p.setColor(withA(k.color, k.alpha));
                cv.drawCircle(k.x, k.y, k.rad, p);
                continue;
            }
            p.setStyle(Paint.Style.FILL);
            if (k.type == GLOW) { p.setColor(withA(k.color, 0.22f)); cv.drawCircle(k.x, k.y, k.glow, p); }
            p.setColor(withA(BG, 0.7f)); cv.drawCircle(k.x, k.y, k.rad + k.edge, p);      // a dark edge, so the dot reads over the specks
            p.setColor(withA(k.color, k.alpha)); cv.drawCircle(k.x, k.y, k.rad, p);
        }
    }

    // ------------------------------------------------------------------ Android: built off the main thread, kept
    interface Done { void onModel(Model m); }

    private static volatile Model cached;
    private static final Object LOCK = new Object();
    private static boolean busy; private static Done waitDone; private static String waitShown;      // under LOCK: a request made while one runs is answered by that run
    private static String ecgSig, rhySig;
    private static List<TrendSeries.Series> ecgSeries;
    private static TrendSeries.Series rhy;

    /** The last model built for Today (null before the first). */
    static Model peek() { return cached; }

    /** Builds the model in the background (low priority); done (on that thread) only when it differs from shown, the model the caller has drawn. Never throws. */
    static void request(final Context app, final HealthModel.Data d, Model shown, final Done done) {
        if (app == null || d == null) return;
        final String sh = digest(shown);
        synchronized (LOCK) { if (busy) { waitDone = done; waitShown = sh; return; } busy = true; }
        try {
            Thread t = new Thread(new Runnable() { @Override public void run() {
                try {
                    Model m = compute(app, d); cached = m; String dg = digest(m);
                    if (done != null && !dg.equals(sh)) { try { done.onModel(m); } catch (Throwable ignored) { } }
                    Done w; String ws; synchronized (LOCK) { w = waitDone; ws = waitShown; waitDone = null; waitShown = null; }
                    if (w != null && !dg.equals(ws)) { try { w.onModel(m); } catch (Throwable ignored) { } }
                } catch (Throwable ignored) {
                } finally { synchronized (LOCK) { busy = false; } }
            } }, "trends-ring");
            t.setPriority(Thread.MIN_PRIORITY); t.start();
        } catch (Throwable t) { synchronized (LOCK) { busy = false; } }
    }

    /** Throws when the nights or the ECG readings cannot be read (the ring then keeps its last model). */
    private static synchronized Model compute(Context c, HealthModel.Data d) {
        List<TrendSeries.Series> all = new ArrayList<>(TrendSeries.nights(d));
        try {      // Sleep pulse scatter only once its one-time fill has run (the Trends screen starts that fill; this ring never does). Read again at most hourly or when the nights change.
            if (IrregularWatch.backfillDone(c)) {
                String rs = nightSig(d) + "|" + System.currentTimeMillis() / 3600000L;
                if (!rs.equals(rhySig)) { rhy = TrendSeries.rhythm(c, d); rhySig = rs; }
                if (rhy != null && rhy.size() >= 1) all.add(rhy);
            }
        } catch (Throwable ignored) { }
        String es = readingsSig(c, d);      // the ECG reports are read again only when a report, the reading notes or the scale changed
        if (ecgSeries == null || !es.equals(ecgSig)) { List<TrendSeries.EcgPoint> pts = TrendSeries.loadEcg(c, d, 400); ecgSeries = TrendSeries.ecg(pts); ecgSig = es; }
        all.addAll(ecgSeries);
        return build(all, System.currentTimeMillis() / 86400000.0, false);
    }

    private static String nightSig(HealthModel.Data d) {
        long h = 1125899906842597L; int n = 0;
        try { for (TodayModel.NightStat s : Trends.allNights(d)) { h = 31 * h + s.bed; h = 31 * h + Double.doubleToLongBits(s.tstH); n++; } } catch (Throwable ignored) { }
        return n + ":" + h;
    }

    private static String readingsSig(Context c, HealthModel.Data d) {
        long h = 1125899906842597L; int n = 0;
        for (HealthModel.Reading r : d.readings) {
            if (n >= 400) break; n++;
            if (r.file == null) continue;
            h = 31 * h + r.file.getName().hashCode(); h = 31 * h + r.file.lastModified(); h = 31 * h + r.file.length();
        }
        try { File f = new File(c.getExternalFilesDir(null), "reading_notes.csv"); h = 31 * h + f.lastModified(); h = 31 * h + f.length(); } catch (Throwable ignored) { }
        try { File f = new File(c.getExternalFilesDir(null), "reading_tags.csv"); h = 31 * h + f.lastModified(); h = 31 * h + f.length(); } catch (Throwable ignored) { }      // 0.155.0 TAGRING
        try { h = 31 * h + Double.doubleToLongBits(ScaleSetting.uv()); } catch (Throwable ignored) { }
        return n + ":" + h;
    }

    // ------------------------------------------------------------------ Android: the big ring at the top of the Trends screen
    interface Pick { void onPick(String text); }

    /** The Trends ring at full width: the sphere with one heart beat per measure, the dots, the measure names round it, the count in the middle. Tap a dot for its line. */
    static final class BigView extends View {
        private Model m; private SphereRing.Beats beats; private Pick pick; private int picked = -1;
        private final SphereRing.UnitTrace unitTrace = new SphereRing.UnitTrace(); private final SphereRing.Trace plainTrace = new SphereRing.Trace();
        private boolean sphereFailed;
        BigView(Context c) { super(c); setClickable(true); }
        void set(Model model) {
            m = model; beats = null; try { beats = beats(model); } catch (Throwable ignored) { }
            setContentDescription("Trends: " + big(model) + " " + cap(model) + ". " + outsideLine(model));
            if (picked >= 0 && pick != null && m != null) { try { pick.onPick(describe(m.dots[picked], whenOf(m.dots[picked]))); } catch (Throwable ignored) { } }
            invalidate();
        }
        void setPick(Pick p) { pick = p; }
        private float R() { return getWidth() / 2f * 0.62f; }
        @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP && m != null && pick != null) {
                float cx = getWidth() / 2f, cy = getHeight() / 2f, dx = e.getX() - cx, dy = e.getY() - cy;
                if (Math.hypot(dx, dy) > R() * 0.45f) {
                    double t = Math.atan2(dx, -dy) / (2.0 * Math.PI); if (t < 0) t += 1.0;
                    int best = 0; double bd = 9;
                    for (int k = 0; k < SLOTS.length; k++) { double dd = Math.abs(t - turn(k)); dd = Math.min(dd, 1.0 - dd); if (dd < bd) { bd = dd; best = k; } }
                    picked = best;
                    try { pick.onPick(describe(m.dots[best], whenOf(m.dots[best]))); } catch (Throwable ignored) { }
                    invalidate();
                }
            }
            return true;
        }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            int px = getWidth(); if (px <= 0) return;
            float cx = px / 2f, cy = px / 2f, R = R(), dpx = dp(c, 1f);
            boolean sphere = false;
            if (!sphereFailed) {
                try { sphere = SphereRing.drawUnits(cv, getResources().getDisplayMetrics().density, cx, cy, R, frac(m), COLOR, SEED, beats, unitTrace, plainTrace); }
                catch (Throwable e) { sphereFailed = true; sphere = false; }      // a failed bitmap never breaks the page: a plain ring from here on
            }
            if (!sphere) {
                Paint tr = new Paint(Paint.ANTI_ALIAS_FLAG); tr.setStyle(Paint.Style.STROKE); tr.setStrokeWidth(dp(c, 3f)); tr.setColor(withA(COLOR, m != null && m.judged > 0 ? 0.55f : 0.15f));
                cv.drawArc(new RectF(cx - R, cy - R, cx + R, cy + R), 0, 360, false, tr);
            }
            try { drawDots(cv, dpx, cx, cy, R, m, true); } catch (Throwable ignored) { }
            if (picked >= 0) {      // the picked slot ringed
                double t = turn(picked) * 2.0 * Math.PI; Dot d = m == null ? null : m.dots[picked];
                double rr = d != null && (d.state == JUDGED || d.state == OLD) ? d.r : 0.5 * (RIM_LO + RIM_HI);
                Paint pk = new Paint(Paint.ANTI_ALIAS_FLAG); pk.setStyle(Paint.Style.STROKE); pk.setStrokeWidth(dp(c, 1.2f)); pk.setColor(withA(INK, 0.9f));
                cv.drawCircle(cx + (float) (R * rr * Math.sin(t)), cy - (float) (R * rr * Math.cos(t)), dp(c, 9f), pk);
            }
            Paint lab = paint(MUT); lab.setTypeface(font(c, 400)); lab.setTextSize(dp(c, 10f));
            float lr = R * 1.30f;
            for (int k = 0; k < SLOTS.length; k++) {
                double t = turn(k) * 2.0 * Math.PI; float sx = (float) Math.sin(t), sy = (float) -Math.cos(t);
                Dot d = m == null ? null : m.dots[k];
                lab.setColor(d != null && d.clear() ? color(d) : d != null && d.slight() ? withA(color(d), 0.7f) : d != null && d.state == JUDGED ? INK : withA(MUT, 0.8f));
                lab.setTextAlign(sx > 0.1f ? Paint.Align.LEFT : sx < -0.1f ? Paint.Align.RIGHT : Paint.Align.CENTER);
                float ts = lab.getTextSize(), y = cy + lr * sy + (sy > 0.35f ? ts * 0.8f : sy < -0.35f ? 0f : ts * 0.35f);
                cv.drawText(SHORT[k], cx + lr * sx, y, lab);
            }
            float maxW = 2f * R * 0.62f;
            String bg = big(m), label = "CLEARLY OUTSIDE", sub = m == null ? "reading\u2026" : m.judged == 0 ? cap(m) : "of " + m.judged + " measures";
            Paint t = paint(INK); t.setTextAlign(Paint.Align.CENTER); t.setTypeface(font(c, 200)); fit(t, bg, maxW, dp(c, 52));
            float bs = t.getTextSize();
            cv.drawText(bg, cx, cy + bs * 0.34f, t);
            Paint capP = paint(MUT); capP.setTextAlign(Paint.Align.CENTER); capP.setTypeface(font(c, 600)); capP.setLetterSpacing(0.18f); fit(capP, label, maxW, dp(c, 11));
            cv.drawText(label, cx, cy - bs * 0.62f, capP);
            Paint sb = paint(MUT); sb.setTextAlign(Paint.Align.CENTER); sb.setTypeface(font(c, 400)); fit(sb, sub, maxW, dp(c, 13));
            cv.drawText(sub, cx, cy + bs * 0.62f + sb.getTextSize() * 0.9f, sb);
        }
        private static void fit(Paint p, String s, float maxW, float size) { p.setTextSize(size); float w = p.measureText(s); if (w > maxW && w > 0f) p.setTextSize(size * maxW / w); }
        private static String whenOf(Dot d) { try { return d.series == null || Double.isNaN(d.u.lastDay) ? "latest" : TrendsScreen.when(d.series, d.u.lastDay); } catch (Throwable e) { return "latest"; } }
    }
}
