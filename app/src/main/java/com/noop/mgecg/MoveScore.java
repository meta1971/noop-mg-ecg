package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) the tests for one arm; no hand's direction without the ankle strap.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) a result and its poses carry the set-up they were made under (setup, its moment in ms).
// FILE VERSION 0.153.0 (24 Dec 2026): (MOVETEST) NEW. Scores one movement test from the 3D body's own angles: repeats found, how alike they are, back to the start, error at a known pose. Pure Java.
// It counts and compares the movement that was asked for; it does not recognise which movement it was. No diagnosis.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class MoveScore {
    private MoveScore() {}
    static final double DT = 0.04, HOLE_S = 0.6;                                  // the common 25 a second; a longer hole than this is missing data
    static final double STILL_G = 0.05, STILL_S = 0.8;                            // every device quiet this long = the repeat is over
    static final int CURVE = 40;
    static final String[] DEV = { "left wrist", "right wrist", "left ankle", "chest belt" };
    static final String[] JOINT = { "forearm_L", "forearm_R", "shin_L", "chest" };
    static final String[] PART = { "the chest's forward lean", "the chest's side lean", "the left forearm", "the right forearm", "the left shin", "the left forearm's twist", "the right forearm's twist", "the left forearm's direction", "the right forearm's direction", "the left shin's direction" };
    static final int[] DEV_OF = { 3, 3, 0, 1, 2, 0, 1, 0, 1, 2 };

    // ------------------------------------------------------------------ what was recorded
    /** Filled while the test runs. t = the moment SHOWN (not the later moment it was drawn), in ms on the same clock as the beeps. */
    static final class Rec {
        int n; long[] t = new long[1024]; float[][] ang = new float[1024][]; float[][] mv = new float[1024][]; float[][] up = new float[1024][];
        final List<long[]> go = new ArrayList<>(), end = new ArrayList<>();        // {repeat, ms}: the real beep, the real low tone
        void add(long ms, double[] angles, double[] move, boolean[] have) { add(ms, angles, move, have, null); }
        /** page = the solver's frame text of the same moment; only its joints are read; a hand's direction only with the ankle strap, as nothing else says which way he faces (the tuner and the test of a whole turn need them). null = none. */
        void add(long ms, double[] angles, double[] move, boolean[] have, String page) {
            if (angles == null || (n > 0 && ms <= t[n - 1])) return;                // a repeated or late frame
            if (n == t.length) { int m = n * 2; t = Arrays.copyOf(t, m); ang = Arrays.copyOf(ang, m); mv = Arrays.copyOf(mv, m); up = Arrays.copyOf(up, m); }
            float[] a = new float[10], v = new float[4]; Arrays.fill(a, Float.NaN); Arrays.fill(v, Float.NaN);
            for (int i = 0; i < 9 && i < angles.length; i++) if (have == null || have[DEV_OF[i]]) a[i] = (float) angles[i];
            for (int i = 0; i < 4 && move != null && i < move.length; i++) if (have == null || have[i]) v[i] = (float) move[i];
            float[] u = null;
            if (page != null) { double[] sh = have == null || have[2] ? joint(page, JOINT[2]) : null; if (sh != null) a[9] = (float) facing(sh); u = new float[14]; Arrays.fill(u, Float.NaN); double[] c = joint(page, JOINT[3]);
                for (int d = 0; d < 4; d++) { double[] q = joint(page, JOINT[d]); if (q == null || (have != null && !have[d])) continue; double[] s = upIn(q); for (int k = 0; k < 3; k++) u[3 * d + k] = (float) s[k]; if (d < 2 && c != null && (have == null || have[2])) u[12 + d] = (float) aim(q, c); } }
            t[n] = ms; ang[n] = a; mv[n] = v; up[n++] = u;
        }
        void go(int rep, long ms) { go.add(new long[] { rep, ms }); }
        void end(int rep, long ms) { end.add(new long[] { rep, ms }); }
    }

    /** One joint's quaternion (w, x, y, z) out of a page frame, or null. */
    static double[] joint(String page, String name) {
        int i = page.indexOf("\"" + name + "\""); if (i < 0) return null; int a = page.indexOf('[', i), b = a < 0 ? -1 : page.indexOf(']', a); if (b < 0 || page.substring(i + name.length() + 2, a).trim().length() != 1) return null;
        String[] f = page.substring(a + 1, b).split(","); if (f.length != 4) return null; double[] q = new double[4]; double s = 0;
        try { for (int k = 0; k < 4; k++) { q[k] = Double.parseDouble(f[k].trim()); s += q[k] * q[k]; } } catch (NumberFormatException e) { return null; }
        if (!(s > 0.5 && s < 2)) return null; s = Math.sqrt(s); for (int k = 0; k < 4; k++) q[k] /= s; return q;
    }
    static double[] turn(double[] q, double[] v) {      // q v q*, w x y z
        double w = q[0], x = q[1], y = q[2], z = q[3], a = 2 * (y * v[2] - z * v[1]), b = 2 * (z * v[0] - x * v[2]), c = 2 * (x * v[1] - y * v[0]);
        return new double[] { v[0] + w * a + y * c - z * b, v[1] + w * b + z * a - x * c, v[2] + w * c + x * b - y * a };
    }
    /** Which way is up, seen from the limb (page axes: x his left, y along the limb, z forward). */
    static double[] upIn(double[] q) { return turn(new double[] { q[0], -q[1], -q[2], -q[3] }, new double[] { 0, 1, 0 }); }
    /** Where the hand points against the chest's front, degrees, + = towards his left; NaN when the forearm is nearly upright. */
    static double aim(double[] q, double[] chest) {
        double[] h = turn(q, new double[] { 0, -1, 0 }), f = turn(chest, new double[] { 0, 0, 1 }); if (Math.hypot(h[0], h[2]) < 0.5 || Math.hypot(f[0], f[2]) < 0.3) return Double.NaN;
        return wrap(Math.toDegrees(Math.atan2(h[0], h[2]) - Math.atan2(f[0], f[2])));
    }
    /** Which way the limb's left side points round the vertical, degrees: turns with the whole body. */
    static double facing(double[] q) { double[] l = turn(q, new double[] { 1, 0, 0 }); return Math.toDegrees(Math.atan2(l[2], l[0])); }
    static double wrap(double d) { d %= 360; return d > 180 ? d - 360 : d <= -180 ? d + 360 : d; }

    // ------------------------------------------------------------------ on one clock
    /** The recording on an even 25 a second; a hole over 0.6 s stays empty (NaN). Twists and directions unwrapped. */
    static final class Grid { long t0; int n; double[][] a = new double[10][], m = new double[4][]; int at(long ms) { return (int) Math.max(0, Math.min(n - 1, Math.round((ms - t0) / (DT * 1000)))); } }
    static Grid grid(Rec r) {
        Grid g = new Grid(); if (r.n < 2) return g; g.t0 = r.t[0]; g.n = (int) Math.min(25 * 1800, (r.t[r.n - 1] - g.t0) / 40 + 1);
        for (int c = 0; c < 14; c++) {
            double[] o = new double[g.n]; Arrays.fill(o, Double.NaN); double prev = Double.NaN, pv = Double.NaN; long pt = 0;
            for (int i = 0; i < r.n; i++) {
                double v = c < 10 ? r.ang[i][c] : r.mv[i][c - 10]; if (v != v) continue; long t = r.t[i];
                if (c >= 5 && c < 10 && pv == pv) v = pv + wrap(v - pv);
                if (prev == prev && t - pt <= HOLE_S * 1000) for (int k = (int) ((pt - g.t0 + 39) / 40); k < g.n && g.t0 + 40L * k <= t; k++) o[k] = prev + (v - prev) * (g.t0 + 40L * k - pt) / (t - pt);
                prev = v; pv = v; pt = t;
            }
            if (c < 10) g.a[c] = o; else g.m[c - 10] = o;
        }
        return g;
    }
    static double[] smooth(double[] x, int half) {
        double[] r = new double[x.length];
        for (int i = 0; i < x.length; i++) { if (x[i] != x[i]) { r[i] = Double.NaN; continue; } double s = 0; int c = 0; for (int k = Math.max(0, i - half); k <= i + half && k < x.length; k++) if (x[k] == x[k]) { s += x[k]; c++; } r[i] = s / c; }
        return r;
    }
    static double median(double[] x, int a, int b) { double[] v = new double[Math.max(0, b - a)]; int n = 0; for (int i = Math.max(0, a); i < b && i < x.length; i++) if (x[i] == x[i]) v[n++] = x[i]; if (n == 0) return Double.NaN; v = Arrays.copyOf(v, n); Arrays.sort(v); return n % 2 == 1 ? v[n / 2] : (v[n / 2 - 1] + v[n / 2]) / 2; }
    static double mean(double[] x) { double s = 0; for (double v : x) s += v; return s / x.length; }
    static double sd(double[] x) { if (x.length < 2) return Double.NaN; double m = mean(x), s = 0; for (double v : x) s += (v - m) * (v - m); return Math.sqrt(s / (x.length - 1)); }

    /** Every device that is there is quiet; false when none is. */
    static boolean[] still(Grid g) {
        double[] thr = new double[4];
        for (int d = 0; d < 4; d++) { double[] s = new double[g.n]; int k = 0; for (double v : g.m[d]) if (v == v) s[k++] = v; s = Arrays.copyOf(s, k); Arrays.sort(s); thr[d] = k == 0 ? 0 : Math.max(STILL_G, Math.min(2 * STILL_G, 4 * s[k / 20])); }
        boolean[] r = new boolean[g.n]; for (int i = 0; i < g.n; i++) { boolean any = false, ok = true; for (int d = 0; d < 4; d++) if (g.m[d][i] == g.m[d][i]) { any = true; ok &= g.m[d][i] <= thr[d]; } r[i] = any && ok; }
        return r;
    }

    // ------------------------------------------------------------------ the repeats
    static final class Rep { int i0, i1; double peak, durS, path, ret = Double.NaN; double[][] curve; long ms; }

    /** The signal a repeat is told by, in degrees from the start pose (never negative for a twist). */
    static double[] signal(MoveTest t, Grid g, double base) {
        double[] x = new double[g.n];
        for (int i = 0; i < g.n; i++) { double v = raw(t, g, i); x[i] = t.rule == MoveTest.TWIST ? Math.abs(v - base) : v - base; }
        return smooth(x, 3);
    }
    private static double raw(MoveTest t, Grid g, int i) {
        double l = g.a[MoveTest.TWIST_L][i], r = g.a[MoveTest.TWIST_R][i];
        if (t.rule == MoveTest.TWIST && t.key == MoveTest.TWIST_L) return r == r ? l - r : l;
        if (t.rule == MoveTest.TWIST) return l == l ? r - l : r;                      // the whole body's turn is taken off by the other wrist
        return g.a[t.key][i];
    }
    /** The start pose: the last 3 quiet seconds before the first beep (looked for up to 8 s back; when he was never quiet, simply the last 3 s). */
    static double base(MoveTest t, Grid g, int first, boolean[] q) {
        double[] w = new double[g.n]; for (int i = 0; i < g.n; i++) w[i] = raw(t, g, i); return start(w, q, first);
    }
    private static double start(double[] w, boolean[] q, int first) {
        double[] v = new double[75]; int n = 0; for (int i = Math.min(w.length - 1, first + 5); i >= 0 && i > first - 200 && n < 75; i--) if (q[i] && w[i] == w[i]) v[n++] = w[i];
        return n >= 25 ? median(v, 0, n) : median(w, first - 75, first + 5);
    }

    /** Every repeat in the recording. first = the first beep's place. */
    static List<Rep> find(MoveTest t, Grid g, int first) {
        List<Rep> r = new ArrayList<>(); if (g.n < 25) return r; boolean[] q = still(g); double base = base(t, g, first, q); if (base != base) return r;
        double[] x = signal(t, g, base); int from = Math.max(0, first - 10);
        if (t.rule == MoveTest.TURN) turns(t, x, from, r); else if (t.rule == MoveTest.STEP) steps(t, x, from, r); else if (t.rule == MoveTest.SIT) sits(t, g, x, from, r);
        else rises(t, x, q, from, t.endS, r);
        List<Rep> ok = new ArrayList<>();
        for (Rep p : r) { p.durS = (p.i1 - p.i0) * DT; if (p.durS < t.minS || p.durS > t.maxS) continue; int bad = 0; for (int i = p.i0; i <= p.i1; i++) if (x[i] != x[i]) bad++; if (bad > 0.1 * (p.i1 - p.i0)) continue; ok.add(p); }
        for (int i = 0; i < ok.size(); i++) finish(t, g, x, q, first, ok.get(i), i + 1 < ok.size() ? ok.get(i + 1).i0 : g.n);
        return ok;
    }
    /** Up over lo, down under lo. endS > 0: under lo that long ends it. endS = 0: it ends when he is back AND everything is quiet, so a hand that leaves the door and comes back is one repeat. */
    private static void rises(MoveTest t, double[] x, boolean[] q, int from, double endS, List<Rep> out) {
        int i0 = -1, last = 0, calm = 0; double pk = 0; int need = (int) Math.round((endS > 0 ? endS : STILL_S) / DT);
        for (int i = from; i < x.length; i++) {
            if (x[i] != x[i]) continue;
            if (x[i] > t.lo) { if (i0 < 0) { i0 = i; pk = 0; } last = i; calm = 0; pk = Math.max(pk, x[i]); }
            else if (i0 >= 0 && ((endS > 0 || q[i]) ? ++calm : (calm = 0)) >= need) { add(out, i0, last, pk, t.hi); i0 = -1; }
        }
        if (i0 >= 0 && calm > 0) add(out, i0, last, pk, t.hi);
    }
    private static void add(List<Rep> out, int a, int b, double pk, double hi) { if (pk < hi) return; Rep r = new Rep(); r.i0 = a; r.i1 = b; r.peak = pk; out.add(r); }
    /** Seated = the shin leans back to its sitting angle and the ankle stays quiet. When the shin does not change (feet far under the chair): the chest nods twice, down and up. */
    private static void sits(MoveTest t, Grid g, double[] x, int from, List<Rep> out) {
        double[] c = smooth(g.a[MoveTest.CHEST], 3), mv = smooth(g.m[2], 12); int i0 = -1; double pk = 0, move = 0; int k = 0;
        for (int i = from; i < x.length; i++) {
            if (x[i] != x[i]) continue;
            if (i0 < 0) { if (x[i] > t.hi) { i0 = i; pk = x[i]; move = 0; k = 0; } }
            else if (x[i] < t.lo) { if (move / Math.max(1, k) < 0.08) add(out, i0, i, pk, t.hi); i0 = -1; }
            else { pk = Math.max(pk, x[i]); if (mv[i] == mv[i]) move += mv[i]; k++; }
        }
        double cb = median(c, from - 65, from + 15);
        List<Rep> keep = new ArrayList<>();
        for (Rep r : out) { double m = 0; for (int i = Math.max(from, r.i0 - 60); i <= Math.min(x.length - 1, r.i1 + 60); i++) if (c[i] == c[i]) m = Math.max(m, c[i] - cb); if (cb != cb || m >= 10) { if (cb == cb) r.peak = m; keep.add(r); } }
        double most = 0; for (int i = from; i < x.length; i++) if (x[i] == x[i] && mv[i] < 0.05) most = Math.max(most, x[i]);
        out.clear(); out.addAll(keep); if (!out.isEmpty() || most >= t.hi || cb != cb) return;
        List<int[]> nod = new ArrayList<>(); int a = -1; double p = 0; List<Double> h = new ArrayList<>();
        for (int i = from; i < c.length; i++) { double v = c[i] - cb; if (v != v) continue; if (a < 0) { if (v > 10) { a = i; p = v; } } else { p = Math.max(p, v); if (v < 0.6 * p || v < 10) { if (p >= 14 && p <= 50) { nod.add(new int[] { a, i }); h.add(p); } a = -2; } } if (a == -2 && v < 10) a = -1; }
        for (int i = 0; i + 1 < nod.size(); i++) if ((nod.get(i + 1)[0] - nod.get(i)[1]) * DT <= 6 && quiet(mv, nod.get(i)[0], nod.get(i + 1)[1])) { add(out, nod.get(i)[0], nod.get(i + 1)[1], Math.max(h.get(i), h.get(i + 1)), 14); i++; }
    }
    private static boolean quiet(double[] mv, int a, int b) { for (int i = a; i <= b; i++) if (mv[i] > 0.12) return false; return true; }
    /** Two lifts of the left foot = up and down again. */
    private static void steps(MoveTest t, double[] x, int from, List<Rep> out) {
        List<double[]> l = new ArrayList<>(); int a = -1; double p = 0;
        for (int i = from; i < x.length; i++) { if (x[i] != x[i]) continue; if (a < 0) { if (x[i] > t.hi) { a = i; p = x[i]; } } else { p = Math.max(p, x[i]); if (x[i] < Math.max(t.lo, 0.45 * p)) { if ((i - a) * DT <= 2) { if (!l.isEmpty() && (a - l.get(l.size() - 1)[1]) * DT < 0.3) { double[] q = l.get(l.size() - 1); q[1] = i; q[2] = Math.max(q[2], p); } else l.add(new double[] { a, i, p }); } a = -1; } } }
        for (int i = 0; i + 1 < l.size(); i++) if ((l.get(i + 1)[0] - l.get(i)[1]) * DT <= 5) { add(out, (int) l.get(i)[0], (int) l.get(i + 1)[1], Math.max(l.get(i)[2], l.get(i + 1)[2]), t.hi); i++; }
    }
    /** From standing still to standing still: how far the body has turned. One turn is 360 degrees, whoever turns. */
    private static void turns(MoveTest t, double[] x, int from, List<Rep> out) {
        int i0 = -1, last = 0, calm = 0;
        for (int i = Math.max(from, 12); i + 12 < x.length; i++) {
            double w = Math.abs(x[i + 12] - x[i - 12]) / 0.96; if (w != w) continue;
            if (w > 15) { if (i0 < 0) i0 = i; last = i; calm = 0; }
            else if (i0 >= 0 && ++calm >= 20) { double d = Math.abs(x[Math.min(x.length - 1, last + 12)] - x[Math.max(0, i0 - 12)]); if (d <= 450) add(out, i0, last, d, t.hi); i0 = -1; }
        }
    }
    private static final int[] SHAPE = { MoveTest.CHEST, MoveTest.ARM_L, MoveTest.ARM_R, MoveTest.SHIN_L };
    private static void finish(MoveTest t, Grid g, double[] x, boolean[] q, int first, Rep p, int next) {
        double prev = Double.NaN; for (int i = p.i0; i <= p.i1; i++) if (x[i] == x[i]) { if (prev == prev) p.path += Math.abs(x[i] - prev); prev = x[i]; }
        p.ms = g.t0 + 40L * p.i0; boolean own = t.rule == MoveTest.TWIST || t.rule == MoveTest.TURN; int nc = own ? 1 : SHAPE.length; p.curve = new double[nc][CURVE]; int len = p.i1 - p.i0;
        for (int c = 0; c < nc; c++) { double[] s = own ? x : smooth(g.a[SHAPE[c]], 6); double b = own && t.rule == MoveTest.TWIST ? 0 : own ? x[p.i0] : start(s, q, first); for (int k = 0; k < CURVE; k++) p.curve[c][k] = s[p.i0 + (int) Math.round((double) len * k / (CURVE - 1))] - b; if (own && t.rule == MoveTest.TURN && p.curve[c][CURVE - 1] < 0) for (int k = 0; k < CURVE; k++) p.curve[c][k] = -p.curve[c][k]; }
        // back at the start: the first quiet half second after it, within 4 s and before the next one; not when he stands still somewhere else
        if (t.rule == MoveTest.TURN) { p.ret = Math.abs(p.peak - 360); return; }
        for (int i = p.i1 + 5; i + 13 < Math.min(g.n, next) && i < p.i1 + 100; i++) { boolean ok = true; for (int k = 0; k < 13 && ok; k++) ok = q[i + k] && Math.abs(x[i + k]) < Math.max(t.lo, 12); if (ok) { p.ret = Math.abs(median(x, i, i + 13)); break; } }
    }
    /** 100 = every repeat exactly the same; what is missing to 100 is how far the repeats differ from their own average, as a share of the movement's size. NaN with fewer than two. */
    static double alike(List<Rep> r) {
        if (r.size() < 2) return Double.NaN; double d = 0, s = 0; int nc = r.get(0).curve.length;
        for (int c = 0; c < nc; c++) for (int k = 0; k < CURVE; k++) { double m = 0; for (Rep p : r) m += p.curve[c][k] / r.size(); if (m != m) continue; s += m * m; for (Rep p : r) d += (p.curve[c][k] - m) * (p.curve[c][k] - m) / (r.size() - 1); }
        return s <= 0 ? Double.NaN : Math.max(0, 100 * (1 - Math.sqrt(d / s)));
    }

    // ------------------------------------------------------------------ the result
    /** One pose seen by one device, for the tuner: pose "hang" (the limb hangs or stands upright), "level", "table" (level too), "up"; up = where up is, seen from the limb; aim = the hand's direction against the chest. */
    static final class Obs { int dev; String pose; double[] up; double aim = Double.NaN; long ms, setup; }

    static final class Result {
        String test = "", noScore = "", line = "", tune = ""; long startMs, setup; int asked, found;
        double peak = Double.NaN, peakSd = Double.NaN, peakPct = Double.NaN, dur = Double.NaN, durSd = Double.NaN, durPct = Double.NaN, path = Double.NaN, pathSd = Double.NaN, pathPct = Double.NaN, back = Double.NaN, alike = Double.NaN;
        double[] pose = {}, err = {};                                              // KNOWN: the angle shown and its error, signed, for each angle of the test
        final List<String> nums = new ArrayList<>(); final List<Obs> obs = new ArrayList<>(); List<Rep> reps = new ArrayList<>();
        boolean scored() { return noScore.isEmpty(); }
        /** The one number days are compared by; smaller is better: degrees the repeats differ, or the largest error at the known pose. */
        double metric() { if (!scored()) return Double.NaN; if (err.length > 0) { double m = 0; for (double e : err) m = Math.max(m, Math.abs(e)); return m; } return peakSd; }
    }
    static String deg(double v) { return Math.round(v) + "\u00b0"; }

    static Result score(MoveTest t, Rec rec, int asked, String tune) {
        Result r = new Result(); r.test = t.id; r.asked = t.kind == MoveTest.KNOWN ? t.holds : asked; r.tune = tune == null ? "" : tune; r.startMs = rec.n > 0 ? rec.t[0] : 0;
        if (rec.go.isEmpty()) { r.noScore = r.line = "Stopped before the first beep, so there is no score."; return r; }
        Grid g = grid(rec); long g0 = rec.go.get(0)[1], g1 = rec.go.get(rec.go.size() - 1)[1] + (long) (1000 * (t.kind == MoveTest.KNOWN ? 2 + t.holdS : t.actS));
        if (g.n < 25 || rec.t[rec.n - 1] < g1 - 1000 || rec.t[0] > g0 - 500) { r.noScore = r.line = rec.go.size() < r.asked ? "Stopped early, so there is no score." : "The 3D body was not running for the whole test, so there is no score."; return r; }
        // missing data in what this test stands on
        int[] need = t.kind == MoveTest.KNOWN ? t.want : t.rule == MoveTest.SIT ? new int[] { MoveTest.SHIN_L, MoveTest.CHEST } : new int[] { t.key };
        for (int k : need) { int a = g.at(g0 - 1000), b = g.at(g1), miss = 0, run = 0, most = 0; for (int i = a; i <= b; i++) if (g.a[k][i] != g.a[k][i]) { miss++; most = Math.max(most, ++run); } else run = 0;
            if (most * DT > 1.5 || miss > 0.1 * (b - a + 1)) { r.noScore = r.line = miss * DT >= 0.8 * (b - a) * DT ? "No data from the " + DEV[DEV_OF[k]] + ", so there is no score." : "The " + DEV[DEV_OF[k]] + " was silent for " + Math.max(1, Math.round(miss * DT)) + " s of the test, so there is no score."; return r; } }
        boolean[] q = still(g); rests(t, g, rec, q, r);
        if (t.kind == MoveTest.KNOWN) poses(t, g, rec, r); else repeats(t, g, rec, r);
        return r;
    }

    private static void repeats(MoveTest t, Grid g, Rec rec, Result r) {
        r.reps = find(t, g, g.at(rec.go.get(0)[1])); r.found = r.reps.size(); int n = r.found;
        if (n > 0) { double[] p = new double[n], d = new double[n], w = new double[n], b = new double[n]; int nb = 0; for (int i = 0; i < n; i++) { Rep x = r.reps.get(i); p[i] = x.peak; d[i] = x.durS; w[i] = x.path; if (x.ret == x.ret) b[nb++] = x.ret; }
            r.peak = mean(p); r.dur = mean(d); r.path = mean(w); r.back = median(b, 0, nb); r.peakSd = sd(p); r.durSd = sd(d); r.pathSd = sd(w); r.peakPct = 100 * r.peakSd / r.peak; r.durPct = 100 * r.durSd / r.dur; r.pathPct = 100 * r.pathSd / r.path; r.alike = alike(r.reps); }
        r.nums.add("found " + n + " of " + r.asked);
        if (n < 3) { r.noScore = r.line = n == 0 ? "This movement was not seen, so there is no score. Do it a little larger, and stand still in between." : "Too few repeats were seen for a score. Stand still in between, arms hanging."; return; }
        r.nums.add("they differ by " + deg(r.peakSd)); if (r.back == r.back) r.nums.add((t.rule == MoveTest.TURN ? "off a full turn by " : "back to the start within ") + deg(Math.ceil(r.back)));
        String how = r.alike >= 80 ? "they were much alike" : r.alike >= 60 ? "they were fairly alike" : "they were clearly different from each other";
        r.line = n == r.asked ? "Every repeat was seen, and " + how + "." : n < r.asked ? "Some repeats were not seen; of those seen, " + how + "." : "More movements were seen than asked for, so something in between was counted too; " + how + ".";
    }

    private static void poses(MoveTest t, Grid g, Rec rec, Result r) {
        int k = t.want.length; double[][] v = new double[k][t.holds]; int n = 0;
        for (long[] go : rec.go) { int a = g.at(go[1] + 1500), b = g.at(go[1] + (long) (1000 * (2 + t.holdS))); int w = (int) Math.round((t.holdS >= 5 ? 3 : 1.6) / DT), best = -1; double bs = 6;
            for (int i = a; i + w <= b; i += 3) { double s = 0; for (int c : t.want) { double m = 0, d = 0; for (int j = i; j < i + w; j++) m += g.a[c][j] / w; for (int j = i; j < i + w; j++) d += (g.a[c][j] - m) * (g.a[c][j] - m) / w; d = Math.sqrt(d); s = d == d ? Math.max(s, d) : 99; } if (s < bs) { bs = s; best = i; } }
            if (best < 0 || n >= t.holds) continue;
            for (int c = 0; c < k; c++) v[c][n] = median(g.a[t.want[c]], best, best + w); n++;
            for (int c : t.want) obs(r, g, rec, DEV_OF[c], t.base().equals("table") || t.base().equals("up") ? t.base() : t.deg[0] == 90 ? "level" : "hang", best, best + w);
        }
        r.found = n; r.nums.clear(); if (n < 2) { r.noScore = r.line = "The pose was not held still long enough, so there is no score."; return; }
        r.pose = new double[k]; r.err = new double[k]; int bad = -1; double worst = 1;
        for (int c = 0; c < k; c++) { r.pose[c] = median(v[c], 0, n); r.err[c] = r.pose[c] - t.deg[c]; if (Math.abs(r.err[c]) / t.tol[c] > worst) { worst = Math.abs(r.err[c]) / t.tol[c]; bad = c; } }
        if (k == 2) { r.nums.add("left " + deg(r.pose[0])); r.nums.add("right " + deg(r.pose[1])); } else r.nums.add("shown " + deg(r.pose[0])); r.nums.add("should be " + deg(t.deg[0]));
        r.line = bad < 0 ? "The 3D body agrees with this pose." : "The 3D body shows " + PART[t.want[bad]] + " " + (t.deg[bad] == 0 ? "too far from upright" : t.want[bad] == MoveTest.CHEST ? r.err[bad] > 0 ? "bent too far" : "bent too little" : r.err[bad] > 0 ? "too high" : "too low") + " for this pose. Either it is off there, or the pose was not quite that.";
    }

    /** The quiet standing moments between the repeats: arms hanging is a known pose too. The first is taken before the first beep. */
    private static void rests(MoveTest t, Grid g, Rec rec, boolean[] q, Result r) {
        if (t.base().equals("table") || t.base().equals("hang")) return; int last = -1000;
        for (int j = 0; j <= rec.go.size(); j++) {
            int b = j < rec.go.size() ? g.at(rec.go.get(j)[1]) : g.n - 1, a = Math.max(last, b - 75), i = b - 25; while (i > a) { boolean ok = true; for (int k = 0; k < 25 && ok; k++) ok = q[i + k]; if (ok) break; i--; }
            if (i > a && i > 0) { boolean low = true; for (int c : new int[] { MoveTest.ARM_L, MoveTest.ARM_R }) if (g.a[c][i] == g.a[c][i] && g.a[c][i] > 35) low = false; if (low) for (int d = 0; d < 4; d++) obs(r, g, rec, d, "hang", i, i + 25); }
            last = b + 25;
        }
    }
    private static void obs(Result r, Grid g, Rec rec, int dev, String pose, int a, int b) {
        long t0 = g.t0 + 40L * a, t1 = g.t0 + 40L * b; double[] s = new double[3]; double ax = 0, ay = 0; int n = 0, m = 0;
        for (int i = 0; i < rec.n; i++) { if (rec.t[i] < t0 || rec.t[i] > t1 || rec.up[i] == null || rec.up[i][3 * dev] != rec.up[i][3 * dev]) continue; for (int k = 0; k < 3; k++) s[k] += rec.up[i][3 * dev + k]; n++; if (dev < 2 && rec.up[i][12 + dev] == rec.up[i][12 + dev]) { double h = Math.toRadians(rec.up[i][12 + dev]); ax += Math.cos(h); ay += Math.sin(h); m++; } }
        double l = Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]); if (n < 10 || l < 0.9 * n) return;
        Obs o = new Obs(); o.dev = dev; o.pose = pose; o.up = new double[] { s[0] / l, s[1] / l, s[2] / l }; o.ms = t0; if (m >= 10 && pose.equals("level")) o.aim = Math.toDegrees(Math.atan2(ay, ax)); r.obs.add(o);
    }

    // ------------------------------------------------------------------ the same test on other days
    /** old = earlier results of the same test, any order. A day counts once (its middle run). Better or worse is said only beyond twice the spread between the earlier days, and at least 3 degrees. */
    static String compare(Result now, List<Result> old, java.util.TimeZone tz) {
        if (!now.scored()) return ""; java.util.TreeMap<Long, List<Double>> day = new java.util.TreeMap<>(); long today = dayOf(now.startMs, tz); boolean tuned = false; int runs = 0;
        for (Result o : old) { double m = o.metric(); if (!o.test.equals(now.test) || o.startMs >= now.startMs || m != m) continue; runs++; if (!o.tune.equals(now.tune)) { tuned = true; continue; } long d = dayOf(o.startMs, tz); if (d == today) continue; List<Double> l = day.get(d); if (l == null) day.put(d, l = new ArrayList<>()); l.add(m); }
        if (runs == 0) return "First run of this test."; int n = day.size();
        if (n < 3) return tuned ? "The tuning changed since the earlier runs, so they are not compared." : "Too early to compare: 3 earlier days are needed, there " + (n == 1 ? "is 1" : "are " + n) + ".";
        double[] v = new double[n], dv = new double[n]; int i = 0; for (List<Double> l : day.values()) { double[] x = new double[l.size()]; for (int k = 0; k < x.length; k++) x[k] = l.get(k); v[i++] = median(x, 0, x.length); }
        double mid = median(v, 0, n), lim = Math.max(3, 2 * sd(v)), d = now.metric() - mid;
        return d < -lim ? "Better than your earlier days, by more than they differ from each other." : d > lim ? "Worse than your earlier days, by more than they differ from each other." : "The same as your earlier days, within their usual spread.";
    }
    private static long dayOf(long ms, java.util.TimeZone tz) { return Math.floorDiv(ms + tz.getOffset(ms), 86400000L); }

    // ------------------------------------------------------------------ one line of text
    private static String num(double v, int dec) { return v != v || Double.isInfinite(v) ? "null" : String.format(Locale.US, "%." + dec + "f", v); }
    static String quote(String s) { StringBuilder b = new StringBuilder("\""); for (char c : s.toCharArray()) { if (c == '"' || c == '\\') b.append('\\').append(c); else if (c < 32) b.append(' '); else b.append(c); } return b.append('"').toString(); }
    /** The result first, the recording last ("raw": tenths of a degree and thousandths of g, 25 a second, null = no data). */
    static String json(Result r, Rec rec) {
        StringBuilder b = new StringBuilder("{\"v\":1,\"test\":" + quote(r.test) + ",\"start_ms\":" + r.startMs + ",\"asked\":" + r.asked + ",\"found\":" + r.found + ",\"no_score\":" + quote(r.noScore) + ",\"line\":" + quote(r.line) + ",\"tune\":" + quote(r.tune) + ",\"setup\":" + r.setup);
        String[] k = { "peak", "peak_sd", "peak_pct", "dur_s", "dur_sd", "dur_pct", "path", "path_sd", "path_pct", "back", "alike" }; double[] v = { r.peak, r.peakSd, r.peakPct, r.dur, r.durSd, r.durPct, r.path, r.pathSd, r.pathPct, r.back, r.alike };
        for (int i = 0; i < k.length; i++) b.append(",\"" + k[i] + "\":" + num(v[i], 2)); arr(b, "pose", r.pose, 2); arr(b, "err", r.err, 2);
        b.append(",\"obs\":["); for (int i = 0; i < r.obs.size(); i++) { Obs o = r.obs.get(i); b.append(i > 0 ? ",[" : "[").append(o.dev).append(",").append(quote(o.pose)).append(",").append(o.ms); for (double u : o.up) b.append(",").append(num(u, 4)); b.append(",").append(num(o.aim, 1)).append("]"); } b.append("]");
        b.append(",\"reps\":["); for (int i = 0; i < r.reps.size(); i++) { Rep p = r.reps.get(i); b.append(i > 0 ? ",[" : "[").append(p.ms).append(",").append(num(p.durS, 2)).append(",").append(num(p.peak, 1)).append(",").append(num(p.path, 1)).append(",").append(num(p.ret, 1)).append("]"); } b.append("]");
        if (rec != null) { b.append(",\"raw\":{\"go\":["); marks(b, rec.go); b.append("],\"end\":["); marks(b, rec.end); b.append("],\"dt\":["); for (int i = 0; i < rec.n; i++) b.append(i > 0 ? "," : "").append(rec.t[i] - r.startMs); b.append("]");
            for (int c = 0; c < 14; c++) { b.append(c < 10 ? ",\"a" + c + "\":[" : ",\"m" + "ABCH".charAt(c - 10) + "\":["); for (int i = 0; i < rec.n; i++) { float x = c < 10 ? rec.ang[i][c] : rec.mv[i][c - 10]; b.append(i > 0 ? "," : "").append(x != x ? "null" : String.valueOf(Math.round(x * (c < 10 ? 10 : 1000)))); } b.append("]"); } b.append("}"); }
        return b.append("}").toString();
    }
    private static void marks(StringBuilder b, List<long[]> l) { for (int i = 0; i < l.size(); i++) b.append(i > 0 ? "," : "").append("[").append(l.get(i)[0]).append(",").append(l.get(i)[1]).append("]"); }
    private static void arr(StringBuilder b, String k, double[] v, int dec) { b.append(",\"" + k + "\":["); for (int i = 0; i < v.length; i++) b.append(i > 0 ? "," : "").append(num(v[i], dec)); b.append("]"); }

    /** The result part of a stored line (the recording is not read back), or null when the line is not whole. */
    static Result parse(String s) {
        if (s == null || !s.startsWith("{\"v\":1,\"test\":") || !s.endsWith("}")) return null; int raw = s.indexOf(",\"raw\":{"); if (raw > 0) s = s.substring(0, raw);
        try {
            Result r = new Result(); r.test = str(s, "test"); r.startMs = Long.parseLong(val(s, "start_ms")); r.asked = Integer.parseInt(val(s, "asked")); r.found = Integer.parseInt(val(s, "found")); r.noScore = str(s, "no_score"); r.line = str(s, "line"); r.tune = str(s, "tune"); r.setup = Long.parseLong(val(s, "setup"));
            r.peak = dbl(val(s, "peak")); r.peakSd = dbl(val(s, "peak_sd")); r.peakPct = dbl(val(s, "peak_pct")); r.dur = dbl(val(s, "dur_s")); r.durSd = dbl(val(s, "dur_sd")); r.durPct = dbl(val(s, "dur_pct")); r.path = dbl(val(s, "path")); r.pathSd = dbl(val(s, "path_sd")); r.pathPct = dbl(val(s, "path_pct")); r.back = dbl(val(s, "back")); r.alike = dbl(val(s, "alike"));
            r.pose = list(s, "pose"); r.err = list(s, "err"); int a = s.indexOf("\"obs\":[") + 7, b = s.indexOf("],\"reps\":[", a);
            if (b > a) for (String x : s.substring(a + 1, b - 1).split("\\],\\[")) { String[] f = x.split(","); Obs o = new Obs(); o.dev = Integer.parseInt(f[0]); o.pose = f[1].replace("\"", ""); o.ms = Long.parseLong(f[2]); o.up = new double[] { dbl(f[3]), dbl(f[4]), dbl(f[5]) }; o.aim = dbl(f[6]); if (o.dev < 0 || o.dev > 3) return null; r.obs.add(o); }
            return r;
        } catch (RuntimeException e) { return null; }
    }
    private static int key(String s, String k) { int i = s.indexOf(",\"" + k + "\":"); if (i < 0) throw new IllegalArgumentException(k); return i + k.length() + 4; }
    private static String val(String s, String k) { int a = key(s, k), b = a; while (b < s.length() && s.charAt(b) != ',' && s.charAt(b) != '}') b++; return s.substring(a, b); }
    private static double dbl(String v) { return v.equals("null") ? Double.NaN : Double.parseDouble(v); }
    private static String str(String s, String k) { int a = key(s, k) + 1; StringBuilder b = new StringBuilder(); for (int i = a; s.charAt(i) != '"'; i++) { if (s.charAt(i) == '\\') i++; b.append(s.charAt(i)); } return b.toString(); }
    private static double[] list(String s, String k) { int a = key(s, k) + 1, b = s.indexOf(']', a); if (a == b) return new double[0]; String[] f = s.substring(a, b).split(","); double[] r = new double[f.length]; for (int i = 0; i < r.length; i++) r[i] = dbl(f[i]); return r; }
}
