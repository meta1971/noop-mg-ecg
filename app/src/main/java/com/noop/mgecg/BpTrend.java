package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (U6) agent BPPAT option 2: a 'CUFF AND ECG, SIDE BY SIDE' card: one row per cuff reading with an ECG beside it (cuff values, minutes before or after the ECG's start, that ECG's heart rate, HRV, QTc, pulse arrival foot +- its beat spread, grade, where the strap sat) and the progress toward 30 pairs. The pulse arrival is XrefData.patOf per reading (read only, on its own low-priority thread, kept in memory). No fitted line, no mmHg axis on pulse arrival, no blood-pressure estimate; nothing written.
// FILE VERSION 0.108.0 (2 Dec 2026): NEW. BLOOD PRESSURE AND YOUR ECG, the section of the Trends screen that puts the cuff log (BpCapture, bp_captures.csv) beside the ECG readings (TrendSeries.loadEcg):
// (a) systolic and diastolic over time, the before and after cuff readings of one ECG joined by a short line; (b) the cuff reading against that ECG's heart rate, HRV, QT and QTc (grade A or B readings; its "before" cuff
// reading, or its "after" one when there is no before), the number of pairs and a Spearman rank correlation from 8 pairs; (c) the change from before to after per ECG.
// Matching: the reading's own notes (bp_before / bp_after), then a cuff reading tagged for it (ecg_start_unix, phase), then by time with the app's own windows (BpLog: up to 10 min before the start, up to 20 min after it) for
// untagged cuff readings, which is every reading typed before 0.104.0. Display only: nothing is written, nothing is estimated from the strap, no colour judges a blood pressure (the Today card's two neutral colours).
// build() and corr() are pure; every card is built in its own try/catch and says "Could not draw this card." when it fails.

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

final class BpTrend {
    private BpTrend() {}

    static final int MIN_PAIRS = 8;
    static final long MATCH_S = 30L;                         // a tag belongs to the reading that started within this many seconds (as the report's cuff line, ReadingNotes.forReading)
    static final int SYS = 0xFFE6ECF4, DIA = 0xFF7F8CA0;      // the cuff colours of the Today card (BpLog.SparkView): neutral
    static final String[] X_NAME = { "Heart rate", "HRV", "QT", "QTc" }, X_UNIT = { "bpm", "ms", "ms", "ms" }, X_WORD = { "heart rate", "HRV", "QT", "QTc" };
    private static int xSel = 0;                             // the reading measure of the scatter (kept while the app runs, like the range)

    static final class Cuff { long ms; int sys, dia, pulse; boolean tagged; }

    static final class Pair {
        long ecgTs; Cuff before, after; boolean good; String grade = "-";
        double hr = Double.NaN, hrv = Double.NaN, qt = Double.NaN, qtc = Double.NaN;
        int pos150 = -1;      // 0.150.0 U6: where the strap was worn for this ECG (TrendSeries.EcgPoint.pos: 0 wrist, 1 ankle, -1 elsewhere or not noted)
        Cuff paired() { return before != null ? before : after; }
    }

    // was: static final class Model { final List<Cuff> all = new ArrayList<>(); final List<Pair> pairs = new ArrayList<>(); int tagged, timed; }      // 0.150.0 U6 (was)
    static final class Model { final List<Cuff> all = new ArrayList<>(); final List<Pair> pairs = new ArrayList<>(); int tagged, timed; java.util.Map<Long, Pat150> pat150; int patState150; double win150 = 30; }      // 0.150.0 U6: + the pulse arrival of the paired ECGs (ECG start -> result; null until worked out), its state (0 not started, 1 working, 2 done) and the range last drawn

    // ------------------------------------------------------------------ model (pure)
    private static Cuff cuff(BpCapture.Cap c, boolean tagged) { Cuff k = new Cuff(); k.ms = c.ms; k.sys = c.sys; k.dia = c.dia; k.pulse = c.pulse; k.tagged = tagged; return k; }

    private static Cuff fromNote(String v) {
        long[] o = BpLog.parseNote(v); if (o == null) return null;
        Cuff k = new Cuff(); k.sys = (int) o[0]; k.dia = (int) o[1]; k.pulse = (int) o[2]; k.ms = o[3] * 1000L; k.tagged = true; return k;
    }

    /** Review C: a note keeps the cuff time to the second; take the exact time of the logged cuff reading it came from (same second, same values), so the over-time view can say "before / after the HH:mm ECG" for it. */
    private static Cuff exact(Cuff k, List<BpCapture.Cap> caps) {
        if (k == null) return null;
        for (BpCapture.Cap c : caps) if (c.ms / 1000L == k.ms / 1000L && c.sys == k.sys && c.dia == k.dia) { k.ms = c.ms; break; }
        return k;
    }

    private static BpCapture.Cap taggedFor(List<BpCapture.Cap> caps, long ecgSec, String phase) {
        BpCapture.Cap best = null; long bd = Long.MAX_VALUE;
        for (BpCapture.Cap c : caps) { if (!phase.equals(c.phase) || c.ecgSec <= 0L) continue; long d = Math.abs(c.ecgSec - ecgSec); if (d <= MATCH_S && d < bd) { bd = d; best = c; } }
        return best;
    }

    /** caps = BpCapture.load (any order), pts = TrendSeries.loadEcg (oldest first). */
    static Model build(List<BpCapture.Cap> caps0, List<TrendSeries.EcgPoint> pts) {
        Model m = new Model();
        List<BpCapture.Cap> caps = new ArrayList<>(), plain = new ArrayList<>();
        if (caps0 != null) for (BpCapture.Cap c : caps0) if (c != null && c.sys > 0 && c.dia > 0 && c.ms > 0L) caps.add(c);
        Collections.sort(caps, new Comparator<BpCapture.Cap>() { @Override public int compare(BpCapture.Cap a, BpCapture.Cap b) { return Long.compare(a.ms, b.ms); } });
        for (BpCapture.Cap c : caps) { m.all.add(cuff(c, BpLog.isPhase(c.phase))); if (!BpLog.isPhase(c.phase)) plain.add(c); }
        if (pts == null) return m;
        for (TrendSeries.EcgPoint p : pts) {
            if (p == null || p.ts <= 0L) continue;
            Pair q = new Pair(); q.ecgTs = p.ts; q.good = p.good(); q.grade = p.grade; q.hr = p.hr; q.hrv = p.rmssd; q.qt = p.qtAny; q.qtc = p.QTcF;
            q.pos150 = p.pos;      // 0.150.0 U6
            long st = p.ts * 1000L;
            q.before = exact(fromNote(p.bpBefore), caps);
            if (q.before == null) { BpCapture.Cap t = taggedFor(caps, p.ts, "before"); if (t != null) q.before = cuff(t, true); }
            if (q.before == null) { BpCapture.Cap b = BpLog.beforeOf(plain, st); if (b != null) q.before = cuff(b, false); }      // the app's own "before" rule (10 minutes)
            q.after = exact(fromNote(p.bpAfter), caps);
            if (q.after == null) { BpCapture.Cap t = taggedFor(caps, p.ts, "after"); if (t != null) q.after = cuff(t, true); }
            if (q.after == null) for (BpCapture.Cap c : plain) {                                                                       // the app's own "after" window (BpLog.afterDue: 20 minutes from the start)
                if (c.ms > st && c.ms - st <= BpLog.AFTER_MAX_MS && (q.before == null || c.ms != q.before.ms)) { q.after = cuff(c, false); break; }
            }
            if (q.before == null && q.after == null) continue;
            for (Cuff k : new Cuff[] { q.before, q.after }) if (k != null) { if (k.tagged) m.tagged++; else m.timed++; }
            m.pairs.add(q);
        }
        return m;
    }

    static double xOf(Pair p, int x) { double v = x == 0 ? p.hr : x == 1 ? p.hrv : x == 2 ? p.qt : p.qtc; return v > 0 ? v : Double.NaN; }

    /** The pairs of the scatter: grade A or B, with a value of measure x, and a cuff reading. */
    static List<Pair> usable(List<Pair> ps, int x) {
        List<Pair> o = new ArrayList<>(); if (ps == null) return o;
        for (Pair p : ps) if (p.good && p.paired() != null && !Double.isNaN(xOf(p, x))) o.add(p);
        return o;
    }

    /** {n, rho}: Spearman rank correlation (ties share their mean rank) of systolic (sys) or diastolic against measure x; rho NaN under MIN_PAIRS pairs or with no spread. */
    static double[] corr(List<Pair> ps, int x, boolean sys) {
        List<Pair> u = usable(ps, x); int n = u.size(); double[] a = new double[n], b = new double[n];
        for (int i = 0; i < n; i++) { a[i] = xOf(u.get(i), x); Cuff k = u.get(i).paired(); b[i] = sys ? k.sys : k.dia; }
        return new double[] { n, n >= MIN_PAIRS ? DayTimeline.spearman(a, b) : Double.NaN };
    }

    static String strength(double r) { double a = Math.abs(r); return a < 0.2 ? "no clear link" : a < 0.4 ? "a weak link" : a < 0.6 ? "a moderate link" : "a strong link"; }
    static String rho(double r) { return Double.isNaN(r) ? "—" : String.format(Locale.UK, "%+.2f", r).replace('-', '−'); }

    private static double median(List<Double> v) { if (v.isEmpty()) return Double.NaN; List<Double> b = new ArrayList<>(v); Collections.sort(b); int n = b.size(); return n % 2 == 1 ? b.get(n / 2) : 0.5 * (b.get(n / 2 - 1) + b.get(n / 2)); }
    private static String sg(double v) { long r = Math.round(v); return r > 0 ? "+" + r : r < 0 ? "−" + (-r) : "0"; }

    // ------------------------------------------------------------------ section
    private static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 20)); int p = Math.round(dp(c, 16)); l.setPadding(p, Math.round(dp(c, 14)), p, Math.round(dp(c, 14))); return l;
    }
    private static TextView cap(Context c, String s) { TextView t = HeartGraph.label(c, s, 11, MUT, 400); t.setLineSpacing(0, 1.25f); return t; }
    private static TextView body(Context c, String s) { TextView t = HeartGraph.label(c, s, 14, INK, 400); t.setLineSpacing(0, 1.28f); return t; }
    private static View failed(Context c, String title) { LinearLayout l = card(c); l.addView(HeartGraph.label(c, title, 11, MUT, 400)); l.addView(cap(c, "Could not draw this card."), HeartGraph.lp(c, -1, -2, 6)); return l; }

    private static CharSequence legend(int[] cols, String[] marks, String[] names) {
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        for (int i = 0; i < names.length; i++) { int st = sb.length(); sb.append(marks[i]).append(' '); sb.setSpan(new android.text.style.ForegroundColorSpan(cols[i]), st, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); sb.append(names[i]).append(i + 1 < names.length ? "     " : ""); }
        return sb;
    }

    private static String day(long ms) { return new SimpleDateFormat("EEE d MMM, HH:mm", Locale.UK).format(new Date(ms)); }
    private static String hm(long ms) { return new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(ms)); }

    /** Fills box (main thread). m null = still loading. winDays = the screen's range. */
    static void fill(final Activity a, LinearLayout box, Model m, double winDays) {
        box.removeAllViews();
        if (m == null) { box.addView(HeartGraph.label(a, "Reading your cuff readings…", 13, MUT, 400)); return; }
        if (m.all.isEmpty() && m.pairs.isEmpty()) {
            LinearLayout c = card(a); c.addView(HeartGraph.label(a, "NO CUFF READINGS YET", 11, MUT, 400));
            c.addView(body(a, "The app offers a cuff reading before and after every ECG (Cuff reading first? and Cuff reading now?). Each one appears here beside that ECG's heart rate, HRV and QT."), HeartGraph.lp(a, -1, -2, 8));
            box.addView(c); return;
        }
        long tEnd = 0L; for (Cuff k : m.all) tEnd = Math.max(tEnd, k.ms); for (Pair p : m.pairs) { if (p.before != null) tEnd = Math.max(tEnd, p.before.ms); if (p.after != null) tEnd = Math.max(tEnd, p.after.ms); }
        long t0 = tEnd - Math.round(winDays * 86400000.0);
        try { box.addView(timeCard(a, m, t0, tEnd, winDays), HeartGraph.lp(a, -1, -2, 0)); } catch (Throwable e) { box.addView(failed(a, "CUFF READINGS OVER TIME"), HeartGraph.lp(a, -1, -2, 0)); }
        try { box.addView(scatterCard(a, m), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { box.addView(failed(a, "YOUR CUFF AGAINST THE ECG"), HeartGraph.lp(a, -1, -2, 10)); }
        try { box.addView(changeCard(a, m, t0, tEnd, winDays), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { box.addView(failed(a, "BEFORE TO AFTER"), HeartGraph.lp(a, -1, -2, 10)); }
        try { box.addView(pairLogCard150(a, box, m, winDays), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { box.addView(failed(a, PAIRS_TITLE150), HeartGraph.lp(a, -1, -2, 10)); }      // 0.150.0 U6: the cuff and ECG paired log (agent BPPAT option 2)
        try {
            box.addView(cap(a, "Matches to an ECG: " + m.tagged + " from the ECG's own notes or tags, " + m.timed + " by time with the app's own windows (up to 10 min before the start, up to 20 min after it; cuff readings typed before 1 Dec carry no tag). A cuff log only: nothing here is estimated from the strap, and no colour judges a pressure."), HeartGraph.lp(a, -1, -2, 8));
        } catch (Throwable ignored) { }
    }

    // 0.150.0 U6 begin
    // ------------------------------------------------------------------ (d) 0.150.0 U6: cuff and ECG, side by side (agent BPPAT option 2; display only)
    /** 0.150.0 (U6, BPPAT option 2): one row per cuff reading that has an ECG beside it (the pairs above): when, the cuff values, minutes before or after the ECG's start, and that ECG's heart
     *  rate, HRV, QTc and pulse arrival (the foot, median of the still beats +- their spread), its grade and where the strap sat; progress toward PAIRS_TARGET150 pairs. Measured values only:
     *  no fitted line, no axis of pulse arrival in mmHg, no blood-pressure estimate. BPPAT: about 30 pairs detect a within-person correlation of r 0.5 (two-sided 0.05, power 0.8; 14 for
     *  r 0.7, 85 for r 0.3); his held data had 4 such ECGs (all lead runs, which the Xref card leaves out, so the pulse arrival is worked out here per reading). */
    static final int PAIRS_TARGET150 = 30, ROWS150 = 12, PAT_MAX150 = 40;
    static final String PAIRS_TITLE150 = "CUFF AND ECG, SIDE BY SIDE";
    static final String PAIRS_HOW150 = "Side by side, not a blood-pressure estimate. Each row is one cuff reading and the ECG it was taken with (up to 10 min before the ECG's start or 20 min after it). "
            + "Pulse arrival is the time from the ECG's R wave to the foot of the pulse-light rise at the strap: the median of the still beats, \u00b1 their spread (SD). It also changes with heart rate, "
            + "skin temperature, arm height, strap tension and where the strap sits, so it is not a blood-pressure measurement and no line is fitted to it here. A pair counts toward the "
            + PAIRS_TARGET150 + " when its ECG is grade A or B (not a test run) and has a pulse arrival: about " + PAIRS_TARGET150 + " pairs are needed before even a moderate link between your cuff and your pulse arrival could be detected.";
    static final String NO_FILE150 = "no ECG file on this phone", NO_R20_150 = "no pulse-light record yet (a later pull brings it)", FEW150 = "not enough still beats", NOT_READ150 = "could not be measured";
    /** The pulse arrival of one ECG for the paired log (XrefData.patOf: the tangent foot of the inverted green light, the Xref card's and the report card's definition). ms / sd NaN = none. */
    static final class Pat150 { double ms = Double.NaN, sd = Double.NaN; int beats; String why = ""; boolean needHist; long hist; }
    /** Results kept for the process, by live ECG file name and length (a result still waiting for its pulse-light record is worked out again after a newer history file). */
    private static final java.util.Map<String, Pat150> CACHE150 = new java.util.HashMap<>();

    /** One row per cuff reading of the pairs, newest cuff first: {Cuff, Pair}. Pure. */
    static List<Object[]> rows150(List<Pair> ps) {
        List<Object[]> o = new ArrayList<>(); if (ps == null) return o;
        for (Pair p : ps) { if (p == null) continue; if (p.before != null) o.add(new Object[] { p.before, p }); if (p.after != null) o.add(new Object[] { p.after, p }); }
        Collections.sort(o, new Comparator<Object[]>() { @Override public int compare(Object[] x, Object[] y) { return Long.compare(((Cuff) y[0]).ms, ((Cuff) x[0]).ms); } });
        return o;
    }
    /** "2 min before the ECG" / "4 min after the ECG started" (BpLog.minutes: 'under 1 min' below half a minute). Pure. */
    static String apart150(Cuff k, long ecgTs) {
        long st = ecgTs * 1000L;
        return k.ms <= st ? BpLog.minutes((st - k.ms) / 1000L) + " before the ECG" : BpLog.minutes((k.ms - st) / 1000L) + " after the ECG started";
    }
    static String head150(Cuff k, Pair p) { return day(k.ms) + "  \u00b7  cuff " + k.sys + "/" + k.dia + "  \u00b7  " + apart150(k, p.ecgTs); }
    static String site150(int pos) { return pos == 0 ? "wrist" : pos == 1 ? "ankle" : "strap elsewhere or not noted"; }
    private static String n150(double v, String unit) { return v > 0 && !Double.isNaN(v) && !Double.isInfinite(v) ? Math.round(v) + unit : "\u2014"; }
    /** The pulse arrival words of a row: a value with its spread, the reason there is none, or 'working it out'. Pure. */
    static String patWord150(Pat150 t, boolean working) {
        if (t == null) return working ? "pulse arrival: working it out\u2026" : "pulse arrival \u2014";
        if (!Double.isNaN(t.ms)) return "pulse arrival " + Math.round(t.ms) + " \u00b1 " + (Double.isNaN(t.sd) ? "\u2014" : String.valueOf(Math.round(t.sd))) + " ms";
        return "pulse arrival: " + (t.why == null || t.why.isEmpty() ? FEW150 : t.why);
    }
    /** The ECG's numbers in a row. Pure. */
    static String vals150(Pair p, Pat150 t, boolean working) {
        return "heart rate " + n150(p.hr, " bpm") + "  \u00b7  HRV " + n150(p.hrv, " ms") + "  \u00b7  QTc " + n150(p.qtc, " ms") + "  \u00b7  " + patWord150(t, working) + "  \u00b7  grade " + p.grade
                + "  \u00b7  " + site150(p.pos150) + (p.good ? "" : "  \u00b7  not counted");
    }
    /** Pairs counted toward the target: a grade A or B ECG (Pair.good: not a lab or test run) with a cuff reading and a pulse arrival value. Pure. */
    static int counted150(List<Pair> ps, java.util.Map<Long, Pat150> pats) {
        int n = 0; if (ps == null || pats == null) return 0;
        for (Pair p : ps) { if (p == null || !p.good || p.paired() == null) continue; Pat150 t = pats.get(p.ecgTs); if (t != null && !Double.isNaN(t.ms)) n++; }
        return n;
    }
    static String progress150(int n) { return Math.min(n, PAIRS_TARGET150) + " of " + PAIRS_TARGET150 + " pairs with a pulse arrival" + (n > PAIRS_TARGET150 ? " (" + n + " in all)" : ""); }
    private static double sd150(double[] v) {
        if (v == null || v.length < 2) return Double.NaN; double s = 0; for (double x : v) s += x; double mu = s / v.length, q = 0; for (double x : v) q += (x - mu) * (x - mu); return Math.sqrt(q / (v.length - 1));
    }

    /** The pulse arrival of the given pairs from the files in dir (read only: live ECG files, history files, reading notes, as the Xref card reads them), into out by ECG start. Worker threads only. */
    static void patAll150(java.io.File dir, List<Pair> want, java.util.Map<Long, Pat150> out) {
        java.io.File[] fs = dir == null ? null : dir.listFiles(); if (fs == null || want == null) return;
        java.util.Map<Long, java.io.File> bins = new java.util.HashMap<>(); long hist = 0;
        for (java.io.File f : fs) {
            String n = f.getName();
            if (n.startsWith("historical_bin_") && n.endsWith(".bin")) { try { hist = Math.max(hist, Long.parseLong(n.substring(15, n.length() - 4))); } catch (NumberFormatException ignored) { } continue; }
            if (!n.startsWith("realtime_ecg_bin_") || !n.endsWith(".bin") || f.length() < 60000) continue;
            try { long st = Long.parseLong(n.substring(17, n.length() - 4)); java.io.File o = bins.get(st); if (o == null || f.length() > o.length()) bins.put(st, f); } catch (NumberFormatException ignored) { }
        }
        java.util.Map<Long, java.util.Map<String, String>> notes = null;
        for (Pair p : want) {
            if (p == null) continue;
            java.io.File bin = null; long bs = 0L;
            for (java.util.Map.Entry<Long, java.io.File> e : bins.entrySet()) { long d = Math.abs(e.getKey() - p.ecgTs); if (d <= MATCH_S && (bin == null || d < Math.abs(bs - p.ecgTs))) { bin = e.getValue(); bs = e.getKey(); } }
            Pat150 r;
            if (bin == null) { r = new Pat150(); r.why = NO_FILE150; }
            else {
                String key = bin.getName() + ":" + bin.length();
                synchronized (CACHE150) { r = CACHE150.get(key); }
                if (r == null || (r.needHist && hist > r.hist)) {
                    if (notes == null) notes = ReadingNotes.all(dir);
                    r = patOne150(dir, bin, notes, bs, hist);
                    synchronized (CACHE150) { CACHE150.put(key, r); }
                }
            }
            out.put(p.ecgTs, r);
        }
    }
    /** One ECG: XrefData.patOf on its live file (its notes give the still seconds when noted, else the strap's movement records). Never throws. */
    static Pat150 patOne150(java.io.File dir, java.io.File bin, java.util.Map<Long, java.util.Map<String, String>> notes, long binStart, long hist) {
        Pat150 o = new Pat150(); o.hist = hist;
        try {
            long[] ns = { 0L }; java.util.Map<String, String> note = XrefData.noteOf(notes == null ? new java.util.HashMap<Long, java.util.Map<String, String>>() : notes, binStart, ns);
            XrefData.Reading r = new XrefData.Reading();
            XrefData.patOf(dir, bin, note, ns[0], r);
            o.needHist = r.needHist;
            if (r.pat != null) { o.beats = r.pat.beats; if (r.pat.enough) { o.ms = r.pat.value; o.sd = sd150(r.pat.ms); } }
            o.why = r.needHist ? NO_R20_150 : r.pat == null ? NOT_READ150 : r.pat.enough ? "" : FEW150;
        } catch (Throwable t) { o.why = NOT_READ150; }
        return o;
    }
    /** Works out the pulse arrival of the newest PAT_MAX150 paired ECGs on its own low-priority thread (once per model), then draws the section again if it is still on screen. */
    private static void startPat150(final Activity a, final LinearLayout box, final Model m) {
        m.patState150 = 1;
        final List<Pair> want = new ArrayList<>(); for (int i = m.pairs.size() - 1; i >= 0 && want.size() < PAT_MAX150; i--) want.add(m.pairs.get(i));      // pairs are oldest first
        Thread t = new Thread(new Runnable() { @Override public void run() {
            final java.util.Map<Long, Pat150> out = new java.util.HashMap<>();
            try { patAll150(a.getExternalFilesDir(null), want, out); } catch (Throwable ignored) { }
            a.runOnUiThread(new Runnable() { @Override public void run() {
                try { m.pat150 = out; m.patState150 = 2; if (box.isAttachedToWindow()) fill(a, box, m, m.win150); } catch (Throwable ignored) { }
            } });
        } }, "bp-pat150");
        t.setPriority(Thread.MIN_PRIORITY); t.setDaemon(true); t.start();
    }
    /** The card (main thread). */
    private static View pairLogCard150(final Activity a, final LinearLayout box, final Model m, double winDays) {
        m.win150 = winDays;
        LinearLayout c = card(a); c.addView(HeartGraph.label(a, PAIRS_TITLE150, 11, MUT, 400));
        boolean working = m.patState150 != 2;
        List<Object[]> rows = rows150(m.pairs);
        c.addView(body(a, progress150(counted150(m.pairs, m.pat150)) + (working && !rows.isEmpty() ? "  \u00b7  working out pulse arrival\u2026" : "")), HeartGraph.lp(a, -1, -2, 8));
        if (rows.isEmpty()) c.addView(cap(a, "No cuff reading sits within 10 minutes before or 20 minutes after an ECG yet."), HeartGraph.lp(a, -1, -2, 8));
        for (int i = 0; i < Math.min(ROWS150, rows.size()); i++) {
            Cuff k = (Cuff) rows.get(i)[0]; Pair p = (Pair) rows.get(i)[1]; Pat150 t = m.pat150 == null ? null : m.pat150.get(p.ecgTs);
            c.addView(HeartGraph.label(a, head150(k, p), 13, INK, 400), HeartGraph.lp(a, -1, -2, 10));
            c.addView(cap(a, vals150(p, t, working)), HeartGraph.lp(a, -1, -2, 2));
        }
        if (rows.size() > ROWS150) c.addView(cap(a, (rows.size() - ROWS150) + " older cuff " + (rows.size() - ROWS150 == 1 ? "reading" : "readings") + " not listed here."), HeartGraph.lp(a, -1, -2, 8));
        c.addView(cap(a, PAIRS_HOW150), HeartGraph.lp(a, -1, -2, 10));
        if (m.patState150 == 0 && !rows.isEmpty()) startPat150(a, box, m);
        return c;
    }
    // 0.150.0 U6 end
    // ------------------------------------------------------------------ (a) over time
    private static View timeCard(final Activity a, Model m, long t0, long t1, double winDays) {
        LinearLayout c = card(a); c.addView(HeartGraph.label(a, "CUFF READINGS OVER TIME", 11, MUT, 400));
        List<Cuff> in = new ArrayList<>(); for (Cuff k : m.all) if (k.ms >= t0 && k.ms <= t1) in.add(k);
        List<Pair> both = new ArrayList<>(); for (Pair p : m.pairs) if (p.before != null && p.after != null && p.before.ms >= t0 && p.after.ms <= t1) both.add(p);
        if (in.isEmpty()) { c.addView(body(a, "No cuff readings in the last " + (int) winDays + " days."), HeartGraph.lp(a, -1, -2, 8)); return c; }
        List<Double> sy = new ArrayList<>(), di = new ArrayList<>(); for (Cuff k : in) { sy.add((double) k.sys); di.add((double) k.dia); }
        Cuff last = in.get(in.size() - 1);
        c.addView(body(a, "latest " + last.sys + "/" + last.dia + "  ·  middle of " + (int) winDays + " days " + Math.round(median(sy)) + "/" + Math.round(median(di)) + "  ·  " + in.size() + (in.size() == 1 ? " reading" : " readings")), HeartGraph.lp(a, -1, -2, 8));
        final TextView ro = cap(a, "Tap a point to read it.");
        TimeView v = new TimeView(a); v.set(in, both, m.pairs, t0, t1, ro); c.addView(v, HeartGraph.lp(a, -1, Math.round(dp(a, 170)), 10));
        TextView lg = HeartGraph.label(a, "", 11, MUT, 400); lg.setText(legend(new int[] { SYS, DIA, INK, INK }, new String[] { "●", "●", "●", "○" }, new String[] { "systolic", "diastolic", "before", "after an ECG (joined)" })); c.addView(lg, HeartGraph.lp(a, -1, -2, 6));
        c.addView(ro, HeartGraph.lp(a, -1, -2, 4));
        return c;
    }

    static final class TimeView extends View {
        private List<Cuff> in = new ArrayList<>(); private List<Pair> both = new ArrayList<>(), pairs = new ArrayList<>(); private long t0, t1; private TextView ro; private float touchX = -1f;
        private double lo, hi;
        TimeView(Context c) { super(c); }
        void set(List<Cuff> in, List<Pair> both, List<Pair> pairs, long t0, long t1, TextView ro) {
            this.in = in; this.both = both; this.pairs = pairs; this.t0 = t0; this.t1 = Math.max(t1, t0 + 1); this.ro = ro;
            lo = 1e9; hi = -1e9; for (Cuff k : in) { lo = Math.min(lo, k.dia); hi = Math.max(hi, k.sys); }
            for (Pair p : both) for (Cuff k : new Cuff[] { p.before, p.after }) { lo = Math.min(lo, k.dia); hi = Math.max(hi, k.sys); }
            lo = Math.floor((lo - 6) / 10.0) * 10.0; hi = Math.ceil((hi + 6) / 10.0) * 10.0; if (hi - lo < 40) hi = lo + 40;
            invalidate();
        }
        private float padL() { return dp(getContext(), 28); }
        private float xOf(long ms) { float w = getWidth(), pl = padL(), pr = dp(getContext(), 8); return pl + (float) ((w - pl - pr) * (ms - t0) / (double) (t1 - t0)); }
        private float yOf(double v) { float top = dp(getContext(), 6), ch = getHeight() - dp(getContext(), 20); return (float) (top + (ch - top) * (1 - (v - lo) / (hi - lo))); }
        @Override public boolean onTouchEvent(MotionEvent e) {
            try {
                int act = e.getActionMasked(); if (in.isEmpty() || !(act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE)) return true;
                Cuff best = null; float bd = 1e9f; for (Cuff k : in) { float d = Math.abs(xOf(k.ms) - e.getX()); if (d < bd) { bd = d; best = k; } }
                if (best == null) return true; touchX = xOf(best.ms);
                String role = ""; for (Pair p : pairs) { if (p.before != null && p.before.ms == best.ms) { role = "  ·  before the " + hm(p.ecgTs * 1000L) + " ECG"; break; } if (p.after != null && p.after.ms == best.ms) { role = "  ·  after the " + hm(p.ecgTs * 1000L) + " ECG"; break; } }
                if (ro != null) ro.setText(day(best.ms) + "  ·  " + best.sys + "/" + best.dia + (best.pulse > 0 ? "  ·  pulse " + best.pulse : "") + role);
                invalidate();
            } catch (Throwable ignored) { }
            return true;
        }
        @Override protected void onDraw(Canvas cv) { try { paintIt(cv); } catch (Throwable ignored) { } }
        private void paintIt(Canvas cv) {
            if (in.isEmpty()) return; Context c = getContext(); float w = getWidth(), h = getHeight();
            Paint g = paint(0x14FFFFFF); g.setStrokeWidth(dp(c, 1)); Paint tx = paint(MUT); tx.setTextSize(dp(c, 10)); tx.setTypeface(font(c, 400)); tx.setTextAlign(Paint.Align.RIGHT);
            double step = hi - lo > 80 ? 20 : 10;
            for (double v = Math.ceil(lo / step) * step; v <= hi + 1e-9; v += step) { float y = yOf(v); cv.drawLine(padL(), y, w, y, g); cv.drawText(String.valueOf((int) v), padL() - dp(c, 4), y + dp(c, 3.5f), tx); }
            float rd = dp(c, in.size() > 60 ? 2.0f : 2.8f);
            for (Cuff k : in) { float x = xOf(k.ms); cv.drawCircle(x, yOf(k.sys), rd, paint(alpha(SYS, 0.85f))); cv.drawCircle(x, yOf(k.dia), rd, paint(alpha(DIA, 0.95f))); }
            Paint ln = paint(0); ln.setStyle(Paint.Style.STROKE); ln.setStrokeWidth(dp(c, 1.6f)); ln.setStrokeCap(Paint.Cap.ROUND);
            Paint ring = paint(0); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(dp(c, 1.5f));
            float pr = dp(c, 3.6f);
            for (Pair p : both) {
                float xb = xOf(p.before.ms), xa = xOf(p.after.ms);
                for (int s = 0; s < 2; s++) {
                    int col = s == 0 ? SYS : DIA; double vb = s == 0 ? p.before.sys : p.before.dia, va = s == 0 ? p.after.sys : p.after.dia;
                    float yb = yOf(vb), ya = yOf(va);
                    ln.setColor(alpha(col, 0.7f)); cv.drawLine(xb, yb, xa, ya, ln);
                    cv.drawCircle(xb, yb, pr, paint(col));
                    cv.drawCircle(xa, ya, pr, paint(BG)); ring.setColor(col); cv.drawCircle(xa, ya, pr, ring);
                }
            }
            tx.setTextAlign(Paint.Align.LEFT); SimpleDateFormat f = new SimpleDateFormat("d MMM", Locale.UK); cv.drawText(f.format(new Date(t0)), padL(), h - dp(c, 4), tx);
            tx.setTextAlign(Paint.Align.CENTER); cv.drawText(f.format(new Date(t0 + (t1 - t0) / 2)), xOf(t0 + (t1 - t0) / 2), h - dp(c, 4), tx);
            tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(f.format(new Date(t1)), w, h - dp(c, 4), tx);
            tx.setTextAlign(Paint.Align.LEFT); cv.drawText("mmHg", padL() + dp(c, 4), dp(c, 14), tx);
            if (touchX >= 0f) { Paint cur = paint(0x66FFFFFF); cur.setStrokeWidth(dp(c, 1)); cv.drawLine(touchX, dp(c, 6), touchX, h - dp(c, 20), cur); }
        }
    }

    // ------------------------------------------------------------------ (b) against the reading
    private static View scatterCard(final Activity a, final Model m) {
        final LinearLayout c = card(a); c.addView(HeartGraph.label(a, "YOUR CUFF AGAINST THE ECG", 11, MUT, 400));
        final LinearLayout chips = new LinearLayout(a); chips.setOrientation(LinearLayout.HORIZONTAL); HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); hs.addView(chips); c.addView(hs, HeartGraph.lp(a, -1, -2, 10));
        final TextView head = body(a, ""); c.addView(head, HeartGraph.lp(a, -1, -2, 10));
        final ScatterView v = new ScatterView(a); c.addView(v, HeartGraph.lp(a, -1, Math.round(dp(a, 190)), 8));
        TextView lg = HeartGraph.label(a, "", 11, MUT, 400); lg.setText(legend(new int[] { SYS, DIA, INK }, new String[] { "●", "●", "○" }, new String[] { "systolic", "diastolic", "newest" })); c.addView(lg, HeartGraph.lp(a, -1, -2, 6));
        final TextView all = cap(a, ""); c.addView(all, HeartGraph.lp(a, -1, -2, 8));
        c.addView(cap(a, "Each point is one ECG of grade A or B with its cuff reading from before it, or from after it when there was none before. Every pair so far is used, not only this period, so the link has as many pairs as possible. Spearman rank correlation: +1 = the two rise together, −1 = one falls as the other rises, 0 = no link; shown from " + MIN_PAIRS + " pairs. A link in your own readings is not cause and effect."), HeartGraph.lp(a, -1, -2, 8));
        final Runnable[] draw = new Runnable[1];
        draw[0] = new Runnable() { @Override public void run() {
            try {
                chips.removeAllViews();
                for (int i = 0; i < X_NAME.length; i++) {
                    final int xi = i; boolean on = i == xSel; TextView t = HeartGraph.pill(a, X_NAME[i], on ? BLUE : 0x1AFFFFFF, on ? 0xFF05131E : INK); t.setTextSize(12);
                    t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View vv) { xSel = xi; draw[0].run(); } });
                    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = Math.round(dp(a, 8)); chips.addView(t, l);
                }
                int x = xSel; double[] cs = corr(m.pairs, x, true), cd = corr(m.pairs, x, false); int n = (int) cs[0];
                android.text.SpannableStringBuilder hb = new android.text.SpannableStringBuilder();
                if (n < MIN_PAIRS) hb.append(n + (n == 1 ? " pair" : " pairs") + " with " + X_WORD[x] + "  ·  too few pairs yet (" + n + " of " + MIN_PAIRS + ")");
                else {
                    hb.append(n + " pairs  ·  ");
                    int st = hb.length(); hb.append("systolic ρ " + rho(cs[1])); hb.setSpan(new android.text.style.ForegroundColorSpan(SYS), st, hb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    hb.append(", " + (Double.isNaN(cs[1]) ? "no spread to rank" : strength(cs[1])) + "  ·  ");
                    st = hb.length(); hb.append("diastolic ρ " + rho(cd[1])); hb.setSpan(new android.text.style.ForegroundColorSpan(DIA), st, hb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    hb.append(", " + (Double.isNaN(cd[1]) ? "no spread to rank" : strength(cd[1])) + ".");
                    if (!Double.isNaN(cs[1]) && Math.abs(cs[1]) >= 0.2) hb.append(" Higher " + X_WORD[x] + " went with " + (cs[1] > 0 ? "higher" : "lower") + " systolic.");
                }
                head.setText(hb);
                v.set(usable(m.pairs, x), x);
                StringBuilder t = new StringBuilder("All four, systolic / diastolic:  ");
                for (int k = 0; k < X_NAME.length; k++) { double[] a1 = corr(m.pairs, k, true), a2 = corr(m.pairs, k, false); t.append(X_WORD[k]).append(' ').append(rho(a1[1])).append(" / ").append(rho(a2[1])).append(" (").append((int) a1[0]).append(')').append(k + 1 < X_NAME.length ? "  ·  " : ""); }
                all.setText(t.toString());
            } catch (Throwable e) { head.setText("Could not draw this card."); }
        } };
        draw[0].run();
        return c;
    }

    static final class ScatterView extends View {
        private List<Pair> ps = new ArrayList<>(); private int x;
        ScatterView(Context c) { super(c); }
        void set(List<Pair> ps, int x) { this.ps = ps; this.x = x; invalidate(); }
        @Override protected void onDraw(Canvas cv) { try { paintIt(cv); } catch (Throwable ignored) { } }
        private void paintIt(Canvas cv) {
            Context c = getContext(); float w = getWidth(), h = getHeight(), padL = dp(c, 30), padB = dp(c, 20), padT = dp(c, 8), pw = w - padL - dp(c, 8), ph = h - padB - padT;
            Paint tx = paint(MUT); tx.setTextSize(dp(c, 10)); tx.setTypeface(font(c, 400));
            if (ps.isEmpty()) { tx.setTextAlign(Paint.Align.CENTER); cv.drawText("No pairs with " + X_WORD[x] + " yet", w / 2f, h / 2f, tx); return; }
            double xl = 1e9, xh = -1e9, yl = 1e9, yh = -1e9; long newest = -1;
            for (Pair p : ps) { double xv = xOf(p, x); Cuff k = p.paired(); xl = Math.min(xl, xv); xh = Math.max(xh, xv); yl = Math.min(yl, k.dia); yh = Math.max(yh, k.sys); newest = Math.max(newest, p.ecgTs); }
            double xs = x == 0 ? 5 : x == 1 ? 5 : 10; xl = Math.floor((xl - xs) / xs) * xs; xh = Math.ceil((xh + xs) / xs) * xs; if (xh - xl < 4 * xs) xh = xl + 4 * xs;
            yl = Math.floor((yl - 6) / 10.0) * 10.0; yh = Math.ceil((yh + 6) / 10.0) * 10.0; if (yh - yl < 40) yh = yl + 40;
            Paint g = paint(0x14FFFFFF); g.setStrokeWidth(dp(c, 1));
            double ys = yh - yl > 80 ? 20 : 10; tx.setTextAlign(Paint.Align.RIGHT);
            for (double v = Math.ceil(yl / ys) * ys; v <= yh + 1e-9; v += ys) { float y = (float) (padT + ph * (1 - (v - yl) / (yh - yl))); cv.drawLine(padL, y, padL + pw, y, g); cv.drawText(String.valueOf((int) v), padL - dp(c, 4), y + dp(c, 3.5f), tx); }
            double xt = xs; for (double cand : new double[] { 5, 10, 20, 25, 50, 100, 200 }) { xt = cand; if ((xh - xl) / cand <= 6) break; } tx.setTextAlign(Paint.Align.CENTER);      // at most about six ticks
            for (double v = Math.ceil(xl / xt) * xt; v <= xh + 1e-9; v += xt) { float xx = padL + (float) ((v - xl) / (xh - xl) * pw); cv.drawLine(xx, padT, xx, padT + ph, g); cv.drawText(String.valueOf((int) v), xx, h - dp(c, 5), tx); }
            tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(X_NAME[x] + ", " + X_UNIT[x], padL + pw, padT + ph - dp(c, 4), tx);
            tx.setTextAlign(Paint.Align.LEFT); cv.drawText("mmHg", padL + dp(c, 4), padT + dp(c, 10), tx);
            float rd = dp(c, ps.size() > 40 ? 2.6f : 3.4f);
            for (Pair p : ps) {
                float xx = padL + (float) ((xOf(p, x) - xl) / (xh - xl) * pw); Cuff k = p.paired();
                float ys1 = (float) (padT + ph * (1 - (k.sys - yl) / (yh - yl))), yd = (float) (padT + ph * (1 - (k.dia - yl) / (yh - yl)));
                cv.drawCircle(xx, ys1, rd, paint(alpha(SYS, 0.85f))); cv.drawCircle(xx, yd, rd, paint(alpha(DIA, 0.95f)));
                if (p.ecgTs == newest) { Paint r = paint(INK); r.setStyle(Paint.Style.STROKE); r.setStrokeWidth(dp(c, 1.4f)); cv.drawCircle(xx, ys1, rd + dp(c, 3.5f), r); cv.drawCircle(xx, yd, rd + dp(c, 3.5f), r); }
            }
        }
    }

    // ------------------------------------------------------------------ (c) before to after
    private static View changeCard(final Activity a, Model m, long t0, long t1, double winDays) {
        LinearLayout c = card(a); c.addView(HeartGraph.label(a, "BEFORE TO AFTER", 11, MUT, 400));
        List<Pair> both = new ArrayList<>(); for (Pair p : m.pairs) if (p.before != null && p.after != null && p.ecgTs * 1000L >= t0 && p.ecgTs * 1000L <= t1 + BpLog.AFTER_MAX_MS) both.add(p);
        if (both.isEmpty()) { c.addView(body(a, "No ECG in the last " + (int) winDays + " days has a cuff reading both before and after it yet."), HeartGraph.lp(a, -1, -2, 8)); return c; }
        List<Double> ds = new ArrayList<>(), dd = new ArrayList<>(); for (Pair p : both) { ds.add((double) (p.after.sys - p.before.sys)); dd.add((double) (p.after.dia - p.before.dia)); }
        android.text.SpannableStringBuilder hb = new android.text.SpannableStringBuilder("middle change after the ECG  ·  ");
        int st = hb.length(); hb.append("systolic " + sg(median(ds))); hb.setSpan(new android.text.style.ForegroundColorSpan(SYS), st, hb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hb.append("  ·  "); st = hb.length(); hb.append("diastolic " + sg(median(dd))); hb.setSpan(new android.text.style.ForegroundColorSpan(DIA), st, hb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hb.append("  ·  " + both.size() + (both.size() == 1 ? " ECG" : " ECGs"));
        TextView head = body(a, ""); head.setText(hb); c.addView(head, HeartGraph.lp(a, -1, -2, 8));
        final TextView ro = cap(a, "Tap a pair of bars to read it.");
        ChangeView v = new ChangeView(a); v.set(both, ro); c.addView(v, HeartGraph.lp(a, -1, Math.round(dp(a, 130)), 10));
        c.addView(ro, HeartGraph.lp(a, -1, -2, 6));
        c.addView(cap(a, "Each pair of bars is one ECG with a cuff reading before and after it: after minus before, in mmHg (systolic light, diastolic grey). A single cuff reading varies by several mmHg on its own."), HeartGraph.lp(a, -1, -2, 6));
        return c;
    }

    static final class ChangeView extends View {
        private List<Pair> ps = new ArrayList<>(); private TextView ro; private int sel = -1; private double mx = 10;
        ChangeView(Context c) { super(c); }
        void set(List<Pair> ps, TextView ro) { this.ps = ps; this.ro = ro; mx = 10; for (Pair p : ps) { mx = Math.max(mx, Math.abs(p.after.sys - p.before.sys)); mx = Math.max(mx, Math.abs(p.after.dia - p.before.dia)); } mx = Math.ceil(mx / 5.0) * 5.0; invalidate(); }
        private float padL() { return dp(getContext(), 28); }
        private float slot() { return (getWidth() - padL() - dp(getContext(), 6)) / Math.max(1, ps.size()); }
        @Override public boolean onTouchEvent(MotionEvent e) {
            try {
                int act = e.getActionMasked(); if (ps.isEmpty() || !(act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE)) return true;
                int i = (int) Math.floor((e.getX() - padL()) / slot()); i = Math.max(0, Math.min(ps.size() - 1, i)); sel = i; Pair p = ps.get(i);
                if (ro != null) ro.setText(day(p.ecgTs * 1000L) + " ECG  ·  before " + p.before.sys + "/" + p.before.dia + "  ·  after " + p.after.sys + "/" + p.after.dia + "  (" + sg(p.after.sys - p.before.sys) + " / " + sg(p.after.dia - p.before.dia) + ")");
                invalidate();
            } catch (Throwable ignored) { }
            return true;
        }
        @Override protected void onDraw(Canvas cv) { try { paintIt(cv); } catch (Throwable ignored) { } }
        private void paintIt(Canvas cv) {
            if (ps.isEmpty()) return; Context c = getContext(); float w = getWidth(), h = getHeight(), top = dp(c, 6), bot = h - dp(c, 18), mid = (top + bot) / 2f, pl = padL();
            Paint g = paint(0x14FFFFFF); g.setStrokeWidth(dp(c, 1)); Paint tx = paint(MUT); tx.setTextSize(dp(c, 10)); tx.setTypeface(font(c, 400)); tx.setTextAlign(Paint.Align.RIGHT);
            for (int k = -1; k <= 1; k++) { float y = mid - k * (mid - top); Paint gp = k == 0 ? paint(0x44FFFFFF) : g; gp.setStrokeWidth(dp(c, 1)); cv.drawLine(pl, y, w, y, gp); cv.drawText(k == 0 ? "0" : (k > 0 ? "+" : "−") + (int) mx, pl - dp(c, 4), y + dp(c, 3.5f), tx); }
            float sw = slot(), bw = Math.min(dp(c, 10), sw * 0.32f), r = Math.min(dp(c, 3), bw / 2f);
            for (int i = 0; i < ps.size(); i++) {
                Pair p = ps.get(i); float cx = pl + sw * (i + 0.5f);
                if (i == sel) cv.drawRoundRect(new RectF(cx - sw / 2f + dp(c, 1), top, cx + sw / 2f - dp(c, 1), bot), dp(c, 6), dp(c, 6), paint(0x10FFFFFF));
                for (int s = 0; s < 2; s++) {
                    double d = s == 0 ? p.after.sys - p.before.sys : p.after.dia - p.before.dia; float hgt = (float) (d / mx * (mid - top)); float x0 = s == 0 ? cx - bw - dp(c, 1) : cx + dp(c, 1);
                    RectF rc = d >= 0 ? new RectF(x0, mid - Math.max(hgt, dp(c, 1.5f)), x0 + bw, mid) : new RectF(x0, mid, x0 + bw, mid - hgt);
                    cv.drawRoundRect(rc, r, r, paint(s == 0 ? SYS : DIA));
                }
            }
            tx.setTextAlign(Paint.Align.LEFT); SimpleDateFormat f = new SimpleDateFormat("d MMM", Locale.UK); cv.drawText(f.format(new Date(ps.get(0).ecgTs * 1000L)), pl, h - dp(c, 3), tx);
            if (ps.size() > 1) { tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(f.format(new Date(ps.get(ps.size() - 1).ecgTs * 1000L)), w, h - dp(c, 3), tx); }
        }
    }
}
