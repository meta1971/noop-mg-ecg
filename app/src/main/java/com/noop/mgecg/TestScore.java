package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW, item B9: the guided-test scorer. Runs after each closing pull (+2 and +10 min) on the stored frames (R18 / R20 / R21) and
//   strap events of the test's own span, plus the test's marks (GuidedTest.Run). For each test: what was expected (mgapp design, MGV / SPO2V corrections) and what happened,
//   as OBSERVED numbers or 'not enough data' - never a verdict the data does not carry. Output: a result card (one line) and test_<id>_<start>_score.txt (GuidedTest writes it).
//   Pure Java, no Android.
//   FIX146 (review B2): the nap tests count a catch's hold only from the test's OWN capture (its CAPTURE_<kind>_<ms> mark near the window; none = 'did not run'), never another
//   path's red / infrared in the span; the phone SpO2 is shown only beside the strap's value on the same seconds (never alone).

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

final class TestScore {
    private TestScore() {}

    /** One strap event: id, strap ts (s), inner bytes (StrapEvents.inner of the payload). */
    static final class Ev {
        final int id; final long ts; final byte[] in;
        Ev(int id, long ts, byte[] in) { this.id = id; this.ts = ts; this.in = in == null ? new byte[0] : in; }
    }
    static final class Score {
        String id = "", title = "", verdict = "NOT_ENOUGH_DATA", card = "", headline = "";
        int pass; boolean enough;
        final List<String> expected = new ArrayList<>(), observed = new ArrayList<>();
        void obs(String s) { observed.add("OBSERVED: " + s); }
        void ned(String s) { observed.add("not enough data: " + s); }
    }

    static final String[] STATE = { "WAKE", "STILL", "SLEEP", "UP" };
    static String stateName(int s) { return s >= 0 && s < 4 ? STATE[s] : "?"; }

    // ------------------------------------------------------------------ the data of the span
    static final class Data {
        long[] ts = new long[0]; int[] state = new int[0], move = new int[0], fit = new int[0], b105 = new int[0], b82 = new int[0], steps = new int[0], b59 = new int[0]; double[] dyn = new double[0];
        final List<byte[]> r20 = new ArrayList<>(); int r21;
        final List<Ev> ev = new ArrayList<>();
        int n() { return ts.length; }
        int from(double t) { int lo = 0, hi = ts.length; while (lo < hi) { int m = (lo + hi) >>> 1; if (ts[m] < t) lo = m + 1; else hi = m; } return lo; }
        int seconds(double a, double b) { return Math.max(0, from(b) - from(a)); }
        int stateAt(double t) { int i = from(t + 1) - 1; return i >= 0 && i < ts.length ? state[i] : -1; }
        List<Ev> events(int id, double a, double b) { List<Ev> o = new ArrayList<>(); for (Ev e : ev) if (e.id == id && e.ts >= a && e.ts < b) o.add(e); return o; }
        Ev first(int id, double a, double b) { for (Ev e : ev) if (e.id == id && e.ts >= a && e.ts < b) return e; return null; }
        List<byte[]> r20(double a, double b) { List<byte[]> o = new ArrayList<>(); for (byte[] f : r20) { long t = Spo2Calc.ts(f); if (t >= a && t < b) o.add(f); } return o; }
        int redIr(double a, double b) { int n = 0; for (byte[] f : r20(a, b)) if (Spo2Calc.redIr(f)) n++; return n; }
        /** Starts of byte-82 windows (runs of non-zero seconds, gaps of 3 s or less) in [a, b). */
        List<long[]> windows(double a, double b) {
            List<long[]> o = new ArrayList<>(); long st = -1, last = -1; int n = 0;
            for (int i = from(a); i < ts.length && ts[i] < b; i++) {
                if (b82[i] == 0) continue;
                if (st >= 0 && ts[i] - last > 3) { o.add(new long[] { st, last, n }); st = -1; }
                if (st < 0) { st = ts[i]; n = 0; }
                last = ts[i]; n++;
            }
            if (st >= 0) o.add(new long[] { st, last, n });
            return o;
        }
    }

    static Data data(List<byte[]> frames, List<Ev> events) {
        Data x = new Data();
        Map<Long, byte[]> r18 = new HashMap<>(); Map<Long, byte[]> r20 = new HashMap<>(); int r21 = 0;
        if (frames != null) for (byte[] f : frames) {
            if (R18Codec.isR18(f)) r18.put(R18Codec.ts(f), f);
            else if (Spo2Calc.isR20(f)) r20.put(Spo2Calc.idx(f), f);
            else if (f != null && f.length == AuxSummary.R21_LEN) r21++;
        }
        List<Long> keys = new ArrayList<>(r18.keySet()); Collections.sort(keys);
        int n = keys.size();
        x.ts = new long[n]; x.state = new int[n]; x.move = new int[n]; x.fit = new int[n]; x.b105 = new int[n]; x.b82 = new int[n]; x.steps = new int[n]; x.b59 = new int[n]; x.dyn = new double[n];
        for (int i = 0; i < n; i++) {
            byte[] f = r18.get(keys.get(i));
            x.ts[i] = keys.get(i); x.state[i] = R18Codec.state(f); int b81 = R18Codec.u8(f, 81);
            x.move[i] = b81 & 1; x.fit[i] = (b81 >> 2) & 3; x.b105[i] = R18Codec.u8(f, 105); x.b82[i] = R18Codec.u8(f, 82);
            x.steps[i] = R18Codec.u16(f, 57); x.b59[i] = R18Codec.u8(f, 59); x.dyn[i] = R18Codec.f32(f, 41);
        }
        List<byte[]> l20 = new ArrayList<>(r20.values());
        Collections.sort(l20, new Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { return Long.compare(Spo2Calc.ts(a), Spo2Calc.ts(b)); } });
        x.r20.addAll(l20); x.r21 = r21;
        if (events != null) for (Ev e : events) if (e != null) x.ev.add(e);
        Collections.sort(x.ev, new Comparator<Ev>() { @Override public int compare(Ev a, Ev b) { return Long.compare(a.ts, b.ts); } });
        return x;
    }

    // ------------------------------------------------------------------ entry
    static Score score(GuidedTest.Def d, GuidedTest.Run r, List<byte[]> frames, List<Ev> events, int pass) {
        Score s = new Score();
        s.id = d == null ? "?" : d.id; s.title = d == null ? "?" : d.title; s.pass = pass;
        Data x = data(frames, events);
        if (r == null) { s.ned("no test run"); }
        else {
            double end = r.endMs > 0 ? r.strapAt(r.endMs) : Double.NaN;
            s.obs(String.format(Locale.UK, "data in the span: %d R18 s, %d R20 frames, %d R21 frames, %d events%s", x.n(), x.r20.size(), x.r21, x.ev.size(), r.stopped ? "; the test was STOPPED early" : ""));
            switch (s.id) {
                case "G1": g1(x, r, s); break;
                case "G2": g2(x, r, s, end); break;
                case "G3": g3(x, r, s, end); break;
                case "G4": g4(x, r, s, end); break;
                case "G5": g5(x, r, s, end); break;
                case "D2": d2(x, r, s); break;
                case "A6": case "A6B": case "A6C": nap(x, r, s); break;
                case "A5": a5(x, r, s); break;
                default: s.ned("no scorer for this test");
            }
        }
        s.verdict = s.enough ? "OBSERVED" : "NOT_ENOUGH_DATA";
        s.card = s.title + " \u00b7 " + (s.enough ? "OBSERVED" : "not enough data") + (s.headline.isEmpty() ? "" : ": " + s.headline) + (pass < 2 ? " (first look; final after the +10 min pull)" : "");
        return s;
    }

    static String fileText(Score s) {
        StringBuilder b = new StringBuilder();
        b.append("test ").append(s.id).append(" (").append(s.title).append(") pass ").append(s.pass).append('\n');
        b.append("verdict ").append(s.verdict).append('\n');
        b.append("EXPECTED (design, earlier checks):\n"); for (String e : s.expected) b.append("  ").append(e).append('\n');
        b.append("WHAT HAPPENED:\n"); for (String o : s.observed) b.append("  ").append(o).append('\n');
        b.append("card: ").append(s.card).append('\n');
        return b.toString();
    }

    // ------------------------------------------------------------------ helpers
    static double markS(GuidedTest.Run r, String name) { GuidedTest.Mark m = r.mark(name); return m == null ? Double.NaN : m.strapS; }
    static double lastMarkS(GuidedTest.Run r, String name) { double v = Double.NaN; for (GuidedTest.Mark m : r.marks) if (m.text.equals(name)) v = m.strapS; return v; }
    /** Segments between the named marks in the given order (missing marks skipped); the last runs to end. Map name -> {from, to}. */
    static Map<String, double[]> segments(GuidedTest.Run r, String[] names, double end) {
        List<String> got = new ArrayList<>(); List<Double> at = new ArrayList<>();
        for (String n : names) { double t = markS(r, n); if (!Double.isNaN(t)) { got.add(n); at.add(t); } }
        Map<String, double[]> out = new LinkedHashMap<>();
        for (int i = 0; i < got.size(); i++) { double b = i + 1 < got.size() ? at.get(i + 1) : (Double.isNaN(end) ? at.get(i) + 120 : end); out.put(got.get(i), new double[] { at.get(i), b }); }
        return out;
    }
    static double median(List<Double> v) { if (v.isEmpty()) return Double.NaN; List<Double> s = new ArrayList<>(v); Collections.sort(s); int n = s.size(); return n % 2 == 1 ? s.get(n / 2) : 0.5 * (s.get(n / 2 - 1) + s.get(n / 2)); }
    static String f1(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%.1f", v); }
    static String f2(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%.2f", v); }
    static String f3(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%.3f", v); }
    static String delay(Ev e, double t) { return e == null ? "none" : String.format(Locale.UK, "%+d s", Math.round(e.ts - t)); }
    static int u8(byte[] b, int o) { return o < b.length ? b[o] & 0xff : -1; }
    static long u32(byte[] b, int o) { return o + 3 < b.length ? (b[o] & 0xffL) | ((b[o + 1] & 0xffL) << 8) | ((b[o + 2] & 0xffL) << 16) | ((b[o + 3] & 0xffL) << 24) : -1; }

    // ------------------------------------------------------------------ G1 charge
    static void g1(Data x, GuidedTest.Run r, Score s) {
        s.expected.add("Charger events (7 charging on, 117 charger state) within seconds of 'Plugged in'; 8 / 117 at 'Unplugged'.");
        s.expected.add("Event 3 time-to-full (byte 15 min + 60 x byte 16 h) falls as the % rises. The time-LEFT factor does not change while charging (MGV 8): this test cannot set it.");
        double plug = markS(r, "PLUG_IN"), unplug = markS(r, "UNPLUG");
        if (Double.isNaN(plug)) { s.ned("no 'Plugged in' tap"); s.headline = "no 'Plugged in' tap"; return; }
        double stop = Double.isNaN(unplug) ? (r.endMs > 0 ? r.strapAt(r.endMs) : plug + 3600) : unplug;
        s.obs("plug-in: event 7 " + delay(x.first(7, plug - 120, plug + 600), plug) + ", event 117 " + delay(x.first(117, plug - 120, plug + 600), plug) + " after the tap");
        if (!Double.isNaN(unplug)) s.obs("unplug: event 8 " + delay(x.first(8, unplug - 120, unplug + 600), unplug) + ", event 117 " + delay(x.first(117, unplug - 120, unplug + 600), unplug) + " after the tap");
        else s.ned("no 'Unplugged' tap");
        List<Ev> e3 = new ArrayList<>(); for (Ev e : x.events(3, plug - 60, stop + 60)) if (e.in.length >= 17) e3.add(e);
        if (e3.size() < 2) { s.ned("fewer than 2 battery events (3) while charging (" + e3.size() + ")"); s.headline = "too few battery events"; return; }
        s.enough = true;
        StringBuilder pairs = new StringBuilder(); long lastP = -1000; int listed = 0;
        double predFull = Double.NaN, predAt = Double.NaN, fullAt = Double.NaN;
        for (Ev e : e3) {
            long p10 = u32(e.in, 1); int ttf = u8(e.in, 15) + 60 * u8(e.in, 16);
            if (Double.isNaN(predFull) && ttf > 0 && e.ts >= plug) { predFull = e.ts + ttf * 60.0; predAt = e.ts; }
            if (Double.isNaN(fullAt) && p10 >= 1000) fullAt = e.ts;
            if (p10 - lastP >= 50 && listed < 10) { pairs.append(String.format(Locale.UK, "%s%.1f %% -> %d min", listed == 0 ? "" : ", ", p10 / 10.0, ttf)); lastP = p10; listed++; }
        }
        s.obs("battery events while charging: " + e3.size() + "; % -> time-to-full: " + pairs);
        if (!Double.isNaN(predFull) && !Double.isNaN(fullAt)) {
            double err = (fullAt - predFull) / 60.0;
            s.obs(String.format(Locale.UK, "time-to-full at %.0f min after the tap said full at +%.0f min; 100 %% came at +%.0f min (%+.1f min)", (predAt - plug) / 60.0, (predFull - plug) / 60.0, (fullAt - plug) / 60.0, err));
            s.headline = String.format(Locale.UK, "full %+.0f min against the strap's own time-to-full", err);
        } else {
            s.ned("100 % not reached before unplugging, so the time-to-full could not be checked end to end");
            s.headline = e3.size() + " battery events logged; 100 % not reached";
        }
    }

    // ------------------------------------------------------------------ G2 wear bench
    static final String[] G2_SEG = { "ON_WRIST", "FACE_UP", "FACE_DOWN", "SOCK", "TORCH", "PALM", "BACK_ON" };
    static void g2(Data x, GuidedTest.Run r, Score s, double end) {
        s.expected.add("Wear changes in event 120 with a debug code (1->3 codes 4 / 5 / 6 / 11 / 12 / 16; 3->1 20-24; 2->3 17 / 18), wrist off / on (10 / 9), R20 levels that differ on and off the body.");
        Map<String, double[]> seg = segments(r, G2_SEG, Double.isNaN(end) ? Double.NaN : end);
        int withData = 0; TreeSet<String> codes = new TreeSet<>();
        for (Map.Entry<String, double[]> e : seg.entrySet()) {
            double a = e.getValue()[0], b = e.getValue()[1];
            int sec = x.seconds(a, b); if (sec >= 30) withData++;
            StringBuilder w = new StringBuilder();
            for (Ev v : x.events(120, a, b)) { int f = u8(v.in, 1), t = u8(v.in, 2), c = u8(v.in, 3); w.append(String.format(Locale.UK, " ev120 %d->%d code %d at %+d s;", f, t, c, Math.round(v.ts - a))); codes.add(f + "->" + t + ":" + c); }
            for (Ev v : x.events(10, a, b)) w.append(String.format(Locale.UK, " wrist off %+d s;", Math.round(v.ts - a)));
            for (Ev v : x.events(9, a, b)) w.append(String.format(Locale.UK, " wrist on %+d s;", Math.round(v.ts - a)));
            List<byte[]> fr = x.r20(a, b); double b3 = 0, b4 = 0; int n3 = 0, n4 = 0;
            for (byte[] f : fr) { double[] m3 = slotAMean(f, 3), m4 = slotAMean(f, 4); if (m3 != null) { b3 += m3[0]; n3++; } if (m4 != null) { b4 += m4[0]; n4++; } }
            s.obs(String.format(Locale.UK, "%s (%.0f s): R18 %d s, end state %s, R20 %d s, block 3 slot A mean %s, block 4 slot A mean %s;%s", e.getKey(), b - a, sec, stateName(x.stateAt(b - 1)), fr.size(),
                    n3 == 0 ? "-" : String.format(Locale.UK, "%.0f", b3 / n3), n4 == 0 ? "-" : String.format(Locale.UK, "%.0f", b4 / n4), w.length() == 0 ? " no wear events" : w.toString()));
        }
        s.enough = withData >= 5;
        s.headline = s.enough ? "wear transitions (from->to:code) " + (codes.isEmpty() ? "none logged" : String.join(", ", codes)) : "fewer than 5 of the 7 steps have data";
    }
    /** Slot A mean (counts) of one R20 block, null when empty. */
    static double[] slotAMean(byte[] f, int block) {
        int o = AuxSummary.R20_BLOCK[block], n = Math.min(50, f[o] & 0xff);
        if (n == 0) return null;
        double sum = 0; for (int k = 0; k < n; k++) sum += Spo2Calc.s24(f, o + 21 + 4 * k);
        return new double[] { sum / n };
    }

    // ------------------------------------------------------------------ G3 desk fit + rolls + taps
    static void g3(Data x, GuidedTest.Run r, Score s, double end) {
        s.expected.add("Fit bits (byte 81 bits 2-3) only while walking (byte 105 not 0); never seated (MGV 5). Tight vs loose may give a different class (OPEN).");
        s.expected.add("Rolls: dyn_g grows with roll size; the byte-36 step onset sits at some angle (OPEN). Taps: event 14 (double tap) above some force (OPEN).");
        Map<String, double[]> walk = segments(r, new String[] { "TIGHT_WALK", "LOOSE_WALK", "SIT" }, end);
        int good = 0, fitNoGait = 0;
        for (String k : new String[] { "TIGHT_WALK", "LOOSE_WALK" }) {
            double[] ab = walk.get(k); if (ab == null) { s.ned(k + " mark missing"); continue; }
            int i0 = x.from(ab[0] + 15), i1 = x.from(ab[1]); int n = Math.max(0, i1 - i0), gait = 0, fit = 0; int[] cls = new int[4];
            for (int i = i0; i < i1; i++) { if (x.b105[i] != 0) gait++; if (x.fit[i] != 0) { fit++; cls[x.fit[i]]++; if (x.b105[i] == 0) fitNoGait++; } }
            if (n >= 60) good++;
            s.obs(String.format(Locale.UK, "%s: %d s, gait (byte 105 not 0) %d s, fit bits set %d s (class 1 / 2 / 3: %d / %d / %d)", k, n, gait, fit, cls[1], cls[2], cls[3]));
        }
        s.obs("fit bits set with byte 105 = 0 while walking: " + fitNoGait + " s (expected 0)");
        StringBuilder roll = new StringBuilder();
        for (int deg : GuidedTests.ROLL_DEG) {
            double mx = Double.NaN; int mv = 0;
            for (int rep = 1; rep <= 2; rep++) {
                double a = markS(r, "ROLL_" + deg + "_" + rep), b = markS(r, "BACK_" + deg + "_" + rep);
                if (Double.isNaN(a)) continue; double to = Double.isNaN(b) ? a + 27 : b + 15;
                for (int i = x.from(a); i < x.from(to); i++) { if (Double.isNaN(mx) || x.dyn[i] > mx) mx = x.dyn[i]; mv += x.move[i]; }
            }
            roll.append(String.format(Locale.UK, "%s%d deg max dyn_g %s g, %d movement s", roll.length() == 0 ? "" : "; ", deg, f3(mx), mv));
        }
        s.obs("rolls (both repeats): " + roll);
        StringBuilder tap = new StringBuilder();
        String[] tb = { "TAPS_LIGHT", "TAPS_MEDIUM", "TAPS_FIRM" };
        for (int i = 0; i < tb.length; i++) {
            double a = markS(r, tb[i]); if (Double.isNaN(a)) continue;
            double b = i + 1 < tb.length && !Double.isNaN(markS(r, tb[i + 1])) ? markS(r, tb[i + 1]) : a + 15;
            int mv = 0; for (int q = x.from(a); q < x.from(b); q++) mv += x.move[q];
            tap.append(String.format(Locale.UK, "%s%s: event 14 x%d, %d movement s", tap.length() == 0 ? "" : "; ", tb[i], x.events(14, a, b + 5).size(), mv));
        }
        s.obs("taps: " + (tap.length() == 0 ? "no tap marks" : tap.toString()));
        s.enough = good == 2;
        s.headline = s.enough ? "fit bits without gait " + fitNoGait + " s; see the file for tight / loose classes, rolls and taps" : "the two walking blocks lack 60 s of data each";
    }

    // ------------------------------------------------------------------ G4 metronome walk
    static void g4(Data x, GuidedTest.Run r, Score s, double end) {
        s.expected.add("Byte 105 x 0.7324 = arm-swing frequency = half the cadence (MGV 4: median ratio .99, exact in about 5 %); the step counter rises by about the cadence each minute.");
        Map<String, double[]> seg = segments(r, new String[] { "SPM90", "SPM110", "SPM130", "STAIRS" }, end);
        int ok = 0; StringBuilder head = new StringBuilder();
        for (int k = 0; k < GuidedTests.SPM.length; k++) {
            String name = "SPM" + GuidedTests.SPM[k]; double[] ab = seg.get(name);
            if (ab == null) { s.ned(name + " mark missing"); continue; }
            int i0 = x.from(ab[0] + 20), i1 = x.from(ab[1]);
            List<Double> b105 = new ArrayList<>(), b59 = new ArrayList<>();
            for (int i = i0; i < i1; i++) { if (x.b105[i] != 0) b105.add((double) x.b105[i]); if (x.b59[i] != 0) b59.add((double) x.b59[i]); }
            double stepsPerMin = Double.NaN;
            if (i1 - i0 >= 60) { int d = (x.steps[i1 - 1] - x.steps[i0] + 65536) % 65536; stepsPerMin = d * 60.0 / Math.max(1, x.ts[i1 - 1] - x.ts[i0]); }
            double mb = median(b105), cad = 2 * 0.7324 * mb, ratio = cad / GuidedTests.SPM[k], mi = median(b59);
            if (b105.size() >= 60) ok++;
            s.obs(String.format(Locale.UK, "%d steps/min: %d s with byte 105, median %s -> 2 x 0.7324 x b105 = %s steps/min (ratio %s); counter %s steps/min; byte 59 median %s (x 5.02 ms = %s steps/min)",
                    GuidedTests.SPM[k], b105.size(), f1(mb), f1(cad), f3(ratio), f1(stepsPerMin), f1(mi), Double.isNaN(mi) ? "-" : f1(60000.0 / (mi * 5.02))));
            if (!Double.isNaN(ratio)) head.append(head.length() == 0 ? "" : " / ").append(f2(ratio));
        }
        s.enough = ok >= 2;
        s.headline = s.enough ? "cadence from byte 105 / beat = " + head + " at 90 / 110 / 130" : "fewer than 2 blocks with 60 s of byte 105";
    }

    // ------------------------------------------------------------------ G5 rolls vs taps
    static void g5(Data x, GuidedTest.Run r, Score s, double end) {
        s.expected.add("SLEEP about 13.5 min (or more) after the last movement (MGV 7). Slow rolls keep dyn_g at most .030 with no movement seconds IF they do not count; taps give 46+ movement seconds in 60 s and reset the state.");
        double lie = markS(r, "LIE");
        if (Double.isNaN(lie) || x.n() < 600) { s.ned("lying start or 10 min of R18 missing (" + x.n() + " s)"); s.headline = "too little data"; return; }
        StringBuilder tl = new StringBuilder(); int prev = -1; double sleepAt = Double.NaN;
        for (int i = x.from(lie); i < x.n() && (Double.isNaN(end) || x.ts[i] <= end + 60); i++) {
            if (x.state[i] != prev) { tl.append(String.format(Locale.UK, "%s%s at %s", tl.length() == 0 ? "" : ", ", stateName(x.state[i]), GuidedTest.clock(x.ts[i] - (long) lie))); if (x.state[i] == 2 && prev == 1 && Double.isNaN(sleepAt)) sleepAt = x.ts[i]; prev = x.state[i]; }
        }
        s.obs("states after lying down: " + tl);
        int rollsWithMove = 0, rolls = 0; double mx = Double.NaN;
        List<double[]> rollWin = new ArrayList<>();
        for (GuidedTest.Mark m : r.marks) if (m.text.startsWith("ROLL_UP_") || m.text.startsWith("ROLL_DOWN_")) {
            rolls++; int mv = 0; rollWin.add(new double[] { m.strapS, m.strapS + 15 });
            for (int i = x.from(m.strapS); i < x.from(m.strapS + 15); i++) { mv += x.move[i]; if (Double.isNaN(mx) || x.dyn[i] > mx) mx = x.dyn[i]; }
            if (mv > 0) rollsWithMove++;
        }
        s.obs(String.format(Locale.UK, "rolls: %d of %d had movement seconds (byte 81 bit 0); largest dyn_g in a roll %s g", rollsWithMove, rolls, f3(mx)));
        if (!Double.isNaN(sleepAt)) {
            double lastMove = Double.NaN; boolean inRoll = false;
            for (int i = x.from(lie); i < x.from(sleepAt); i++) if (x.move[i] == 1) { lastMove = x.ts[i]; inRoll = false; for (double[] w : rollWin) if (x.ts[i] >= w[0] && x.ts[i] < w[1]) inRoll = true; }
            s.obs(String.format(Locale.UK, "SLEEP at %s after lying; last movement second before it %s%s", GuidedTest.clock((long) (sleepAt - lie)), Double.isNaN(lastMove) ? "none" : GuidedTest.clock((long) (lastMove - lie)), Double.isNaN(lastMove) ? "" : (inRoll ? " (inside a roll)" : " (not a roll)")));
        } else s.ned("no STILL -> SLEEP entry in the span");
        double ta = markS(r, "TAPS_START"), tb = markS(r, "TAPS_END");
        if (!Double.isNaN(ta)) {
            double to = Double.isNaN(tb) ? ta + 60 : tb; int mv = 0; for (int i = x.from(ta); i < x.from(to); i++) mv += x.move[i];
            int before = x.stateAt(ta - 1), low = 9; for (int i = x.from(ta); i < x.from(to + 60); i++) low = Math.min(low, x.state[i]);
            s.obs(String.format(Locale.UK, "taps: %d movement s in %.0f s (expected 46+); state %s before, lowest %s during / after", mv, to - ta, stateName(before), low == 9 ? "?" : stateName(low)));
        } else s.ned("no tap block mark");
        s.enough = x.seconds(lie, lie + 1500) >= 1200;
        s.headline = s.enough ? rollsWithMove + " of " + rolls + " slow rolls counted as movement" + (Double.isNaN(sleepAt) ? "; no SLEEP entry" : "; SLEEP at " + GuidedTest.clock((long) (sleepAt - lie))) : "under 20 min of R18 in the first 25 min";
    }

    // ------------------------------------------------------------------ D2 wrist cycles
    static void d2(Data x, GuidedTest.Run r, Score s) {
        s.expected.add("Each OFF: wrist off (event 10) and state UP (3); each ON: wrist on (event 9) at the same second as 3->1 (MGV 2: 32 / 32); orientation and debug codes in event 120.");
        int offs = 0, ons = 0, offEv = 0, onEv = 0, up = 0, back = 0; List<Double> dOff = new ArrayList<>(), dOn = new ArrayList<>(); TreeSet<Integer> codes = new TreeSet<>(); int n120 = 0;
        for (int i = 1; i <= 15; i++) {
            double a = markS(r, "OFF_" + i), b = markS(r, "ON_" + i);
            if (!Double.isNaN(a)) { offs++; Ev e = x.first(10, a - 5, a + 60); if (e != null) { offEv++; dOff.add(e.ts - a); }
                boolean u = false; for (int q = x.from(a); q < x.from(a + 60); q++) if (x.state[q] == 3) u = true; if (u) up++; }
            if (!Double.isNaN(b)) { ons++; Ev e = x.first(9, b - 5, b + 90); if (e != null) { onEv++; dOn.add(e.ts - b); }
                for (int q = Math.max(1, x.from(b)); q < x.from(b + 90); q++) if (x.state[q - 1] == 3 && x.state[q] == 1) { back++; break; } }
        }
        double first = markS(r, "START"); double last = markS(r, "END");
        for (Ev e : x.events(120, Double.isNaN(first) ? 0 : first, Double.isNaN(last) ? Double.MAX_VALUE : last + 120)) { n120++; codes.add(u8(e.in, 3)); }
        s.obs(String.format(Locale.UK, "OFF cues %d: wrist-off event in %d (median %s s after the cue), state UP within 60 s in %d", offs, offEv, f1(median(dOff)), up));
        s.obs(String.format(Locale.UK, "ON cues %d: wrist-on event in %d (median %s s after the cue), 3->1 within 90 s in %d", ons, onEv, f1(median(dOn)), back));
        s.obs("event 120 rows " + n120 + ", debug codes " + (codes.isEmpty() ? "none" : codes.toString()));
        s.enough = offs >= 10 && x.n() >= 1500;
        s.headline = s.enough ? String.format(Locale.UK, "%d / %d off and %d / %d on events logged", offEv, offs, onEv, ons) : "fewer than 10 cycles or 25 min of R18";
    }

    // ------------------------------------------------------------------ A6 nap SpO2 (and variants)
    static void nap(Data x, GuidedTest.Run r, Score s) {
        s.expected.add("SLEEP 13.5-30 min after lying (MGV 7). Window 1 at entry + 1,173 s (entry + 1,773 after a high-freq window at + 573). The catch at T1 + 5 holds red / infrared to its end (pass: 60 s or more). The 600-s catch shows how long a hold lasts.");
        if ("A6B".equals(s.id)) s.expected.add("Palm up before window 2: code 3 seconds (low perfusion / strap inverted) are expected in window 2.");
        if ("A6C".equals(s.id)) s.expected.add("The capture started 30 s before window 2 should SKIP that window (slot rule, 8 / 8 by day).");
        s.expected.add("Phone SpO2 is shown only beside the strap's value: " + Spo2Calc.LABEL + ".");
        double lie = markS(r, "LIE"), gate = markS(r, "CAPTURE_OPTICAL_60000");
        if (!Double.isNaN(gate)) {
            List<byte[]> g = x.r20(gate - 2, gate + 120); long lastT = -1; for (byte[] f : g) lastT = Math.max(lastT, Spo2Calc.ts(f));
            s.obs(g.isEmpty() ? "60-s capture at +60 s: no R20 stored" : String.format(Locale.UK, "60-s capture at +60 s: %d R20 frames stored, the last %+.0f s after the start (ends at 60 s: %s)", g.size(), lastT - gate, Math.abs(lastT - gate - 60) <= 3 ? "yes" : "no"));
        }
        double entry = lastMarkS(r, "SLEEP_ENTRY"), w1 = lastMarkS(r, "WINDOW_T");
        if (Double.isNaN(entry)) { s.ned("no SLEEP entry found during the test"); s.headline = "no SLEEP entry"; return; }
        s.obs(String.format(Locale.UK, "SLEEP entry %s after lying down", Double.isNaN(lie) ? "?" : GuidedTest.clock((long) (entry - lie))));
        if (Double.isNaN(w1)) { s.ned("no window time planned"); s.headline = "no window planned"; return; }
        List<long[]> ws = x.windows(w1 - 60, w1 + 200);
        s.obs(ws.isEmpty() ? String.format(Locale.UK, "window 1 planned at entry + %.0f s: no byte-82 window seen near it", w1 - entry)
                : String.format(Locale.UK, "window 1 planned at entry + %.0f s; seen at %+d s from the plan, %d s long", w1 - entry, ws.get(0)[0] - Math.round(w1), ws.get(0)[1] - ws.get(0)[0] + 1));
        double[] c1 = ownCapture(r, w1);
        List<byte[]> held = new ArrayList<>();
        if (c1 != null) for (byte[] f : x.r20(c1[0] - 2, c1[0] + c1[1] / 1000.0 + 10)) if (Spo2Calc.redIr(f)) held.add(f);
        if (c1 == null) s.ned("catch 1 did not run (the test's own capture at window 1 was refused or skipped): no hold is counted");
        else s.obs(String.format(Locale.UK, "catch 1: %d s of red / infrared held (pass at 60 s or more: %s)", held.size(), held.size() >= 60 ? "PASS" : "not reached"));
        Spo2Calc.Result res = Spo2Calc.compute(held);
        Spo2Calc.Agree g = agreeWithData(res, x);
        boolean beside = res.median >= 0 && g.n > 0 && g.phoneMedian >= 0;
        if (beside) s.obs(String.format(Locale.UK, "phone SpO2 %s (%s) beside the strap's %d %% on the same %d s (of %d phone seconds): within 1 point %s, exact %s, median difference %s", Spo2Calc.phoneText(g.phoneMedian), Spo2Calc.LABEL, g.strapMedian, g.n, res.estimates(),
                Double.isNaN(g.within1) ? "-" : String.format(Locale.UK, "%.0f %%", 100 * g.within1), Double.isNaN(g.exact) ? "-" : String.format(Locale.UK, "%.0f %%", 100 * g.exact), f1(g.medianErr)));
        else if (res.median >= 0) s.ned("the strap gave no 70-100 value on the " + res.estimates() + " phone seconds: the phone estimate is not shown alone (" + Spo2Calc.LABEL + ")");
        else s.ned("no red / infrared seconds for the phone estimate");
        int[] fl = flagCounts(x, w1 - 5, w1 + 200);
        s.obs(String.format(Locale.UK, "window 1 seconds: %d %%-values, flags 0x10 %d, 0x20 / 0x80 %d, codes 1 / 2 / 3: %d / %d / %d", fl[0], fl[1], fl[2], fl[3], fl[4], fl[5]));
        double w2 = w1 + GuidedTest.WIN_EVERY_S;
        List<long[]> ws2 = x.windows(w2 - 5, w2 + 60);
        if ("A6C".equals(s.id)) {
            double cap = markS(r, "EARLY_CAPTURE");
            s.obs(String.format(Locale.UK, "window 2 (capture started %s s before it): %s", Double.isNaN(cap) ? "?" : f1(w2 - cap), ws2.isEmpty() ? "SKIPPED (no byte-82 window), as the slot rule says" : "PRESENT, against the slot rule (" + ws2.get(0)[2] + " s)"));
        } else {
            double[] c2 = ownCapture(r, w2);
            String hold2 = c2 == null ? "catch 2 did not run (the test's own capture at window 2 was refused or skipped)" : String.format(Locale.UK, "catch 2 held red / infrared for %d s", x.redIr(c2[0] - 2, c2[0] + c2[1] / 1000.0 + 10));
            s.obs(String.format(Locale.UK, "window 2: %s; %s", ws2.isEmpty() ? "no byte-82 window seen" : "window seen (" + ws2.get(0)[2] + " s of byte 82)", hold2));
            if ("A6B".equals(s.id)) { int[] f2 = flagCounts(x, w2 - 5, w2 + 700); s.obs("window 2 code 3 seconds: " + f2[5] + " (palm up)"); }
        }
        s.enough = held.size() > 0 || !ws.isEmpty();
        s.headline = held.size() >= 60 ? (beside ? "held " + held.size() + " s of red / infrared; phone " + Spo2Calc.phoneText(g.phoneMedian) + " beside strap " + g.strapMedian + " % (" + Spo2Calc.LABEL + ")" : "held " + held.size() + " s of red / infrared")
                : c1 == null ? (ws.isEmpty() ? "no window data; catch 1 did not run" : "window seen; catch 1 did not run (refused or skipped)")
                : (s.enough ? "window seen, red / infrared held " + held.size() + " s (under 60)" : "no window data");
    }
    static Spo2Calc.Agree agreeWithData(Spo2Calc.Result res, Data x) {
        Spo2Calc.Agree g = new Spo2Calc.Agree();
        Map<Long, Integer> byTs = new HashMap<>(); for (int i = 0; i < x.n(); i++) byTs.put(x.ts[i], x.b82[i]);
        List<Integer> err = new ArrayList<>(), strap = new ArrayList<>(), phone = new ArrayList<>();
        for (Spo2Calc.Sec sc : res.secs) { Integer v = byTs.get(sc.ts); if (v == null || v < Spo2Calc.PCT_LO || v > Spo2Calc.PCT_HI || sc.pct < 0) continue; err.add(sc.pct - v); strap.add(v); phone.add(sc.pct); }
        g.n = err.size();
        if (g.n > 0) { int w1 = 0, ex = 0; List<Double> e = new ArrayList<>(); for (int v : err) { if (Math.abs(v) <= 1) w1++; if (v == 0) ex++; e.add((double) v); } g.within1 = w1 / (double) g.n; g.exact = ex / (double) g.n; g.medianErr = median(e); g.strapMedian = Spo2Calc.medianInt(strap); g.phoneMedian = Spo2Calc.medianInt(phone); }
        return g;
    }
    /** FIX146: the test's own capture at window t: {start strap s, ms} of its CAPTURE_<kind>_<ms> mark started within 60 s of t; null when it did not run. */
    static double[] ownCapture(GuidedTest.Run r, double t) {
        if (r == null) return null;
        for (GuidedTest.Mark m : r.marks) {
            if (!(m.text.startsWith("CAPTURE_OPTICAL_") || m.text.startsWith("CAPTURE_MOTION_")) || m.strapS < t - 60 || m.strapS > t + 60) continue;
            try { return new double[] { m.strapS, Long.parseLong(m.text.substring(m.text.lastIndexOf('_') + 1)) }; } catch (NumberFormatException e) { /* not a capture mark */ }
        }
        return null;
    }
    /** {% seconds, 0x10 seconds, 0x20/0x80 seconds, code 1, code 2, code 3} of byte 82 in [a, b). */
    static int[] flagCounts(Data x, double a, double b) {
        int[] c = new int[6];
        for (int i = x.from(a); i < x.n() && x.ts[i] < b; i++) {
            int v = x.b82[i]; int k = Spo2Night.kind(v);
            if (k == 1) c[0]++; else if (k == 2) c[2 + v]++; else if (k == 3) { if ((v & Spo2Night.F_BREAK) != 0) c[1]++; if ((v & (Spo2Night.F_MOVE_A | Spo2Night.F_MOVE_B)) != 0) c[2]++; }
        }
        return c;
    }

    // ------------------------------------------------------------------ A5 slot rule
    static void a5(Data x, GuidedTest.Run r, Score s) {
        s.expected.add("A capture running when a window is due skips it (SPO2V 4: 8 / 8 by day). The 30-min capture from T - 300 covers T and T + 1,200: both should be skipped; windows return after it.");
        double w = lastMarkS(r, "WINDOW_T"), cap = markS(r, "SLOT_CAPTURE");
        if (Double.isNaN(w)) { s.ned("no window planned (no SLEEP entry?)"); s.headline = "no window planned"; return; }
        if (x.seconds(w - 10, w + 40) < 30) { s.ned("R18 around the planned window is missing"); s.headline = "R18 missing at the window"; return; }
        s.enough = true;
        List<long[]> a = x.windows(w - 5, w + 40), b = x.windows(w + GuidedTest.WIN_EVERY_S - 5, w + GuidedTest.WIN_EVERY_S + 40), c = x.windows(w + 2 * GuidedTest.WIN_EVERY_S - 5, w + 2 * GuidedTest.WIN_EVERY_S + 40);
        s.obs(String.format(Locale.UK, "capture started %s s before T; window at T: %s", Double.isNaN(cap) ? "?" : f1(w - cap), a.isEmpty() ? "SKIPPED" : "PRESENT (" + a.get(0)[2] + " s)"));
        if (x.seconds(w + GuidedTest.WIN_EVERY_S - 10, w + GuidedTest.WIN_EVERY_S + 40) >= 30) s.obs("window at T + 1,200 (still under the capture): " + (b.isEmpty() ? "SKIPPED" : "PRESENT (" + b.get(0)[2] + " s)"));
        else s.ned("R18 at T + 1,200 missing");
        if (x.seconds(w + 2 * GuidedTest.WIN_EVERY_S - 10, w + 2 * GuidedTest.WIN_EVERY_S + 40) >= 30) s.obs("window at T + 2,400 (after the capture): " + (c.isEmpty() ? "none" : "present (" + c.get(0)[2] + " s)"));
        s.headline = a.isEmpty() ? "window at T skipped, as the slot rule says" : "window at T PRESENT, against the slot rule";
    }
}
