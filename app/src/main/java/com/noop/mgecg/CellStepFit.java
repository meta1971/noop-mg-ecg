package com.noop.mgecg;

// FILE VERSION 0.116.0 (6 Dec 2026): NEW. The scorer of the Scale lab run 'B   Cell steps', a pure-Java port of the Termux scorer MG_cell124.py v1.2 (md5 4d36d9bb):
//   switch edges found in the data (3-vs-3 sample jump, a step must persist, a QRS or spike does not; clipped, chatter, contact/gap kept apart), the median heartbeat
//   subtracted, each clean edge fitted c + A exp(-(t - t0) / ts) on 20 ms means from t0 + 0.05 s to t0 + 2.5 s (variable projection, log grid 0.05-5 s, golden refine)
//   and taken back to the half-height instant t0; the +3 % level step above ~58k counts modelled when its release is resolved (else a WARN with the K it would give);
//   K = 1000 V / |A|, V = CELL x (R2 - OFFSET) / (R1 + R2 - OFFSET); schedule ON 1:00 / 3:00 / 5:00, OFF 2:00 / 4:00 / 6:00 (+-25 s, a hint: missing / extra / polarity);
//   median K and ts with a bootstrap 95 % range (2000 resamples, numpy PCG64 seed 124: the same numbers as the Termux script); verdict GAIN 120 / GAIN 160 /
//   NO VERDICT (any clipped edge, under 3 clean edges, height scatter over 8 %, K within 10 % of neither); the rail test for clipped edges.
//   Works in counts: K does not depend on the app's scale. No Android: tested off the phone against the Python on the synthetic 7-minute pulls.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class CellStepFit {
    private CellStepFit() {}

    static final String VERSION = "CellStepFit 0.116.0 (MG_cell124 v1.2)";
    static final int FS = 500;
    static final double RAIL = 126976.0, K120 = 0.0635783, K160 = 0.0476837;
    static final double GS_D = 0.03, GS_THR = 58000.0, GS_MODEL_MIN = 55000.0;        // +3 % level step above ~58k counts
    static final double[] SCHED_T = { 60, 120, 180, 240, 300, 360 };
    static final int[] SCHED_S = { 1, -1, 1, -1, 1, -1 };
    static final double SCHED_TOL = 25.0;                                              // s, the schedule is only a hint
    static final double FIT_A = 0.05, FIT_B = 2.5, MIN_WIN = 1.0;                        // fit window after the edge (s), shortest usable window
    static final int BLK = 10;                                                         // 20 ms block means
    static final double THR_MIN = 7000.0, THR_SIG = 6.0;                                 // edge detector threshold (counts; x robust sigma)
    static final int MERGE = (int) (0.6 * FS);                                         // candidates closer than this are one switching event
    static final double TS_LO = 0.05, TS_HI = 5.0, SCATTER_MAX = 0.08;
    /** 'Use this K' is offered only for GAIN 120 / GAIN 160 with at least this many clean edges and the 95 % range within +-USE_CI of K. */
    static final int USE_MIN_N = 5;
    static final double USE_CI = 0.02, METER_TOL_MV = 0.3;

    // ------------------------------------------------------------------ inputs
    /** R1 as typed: the 200k range shows kohm, so 50 to 999.9 is read as kohm (100.4 = 100,400 ohm). */
    static double r1Ohm(double typed) { return typed >= 50 && typed < 1000 ? typed * 1000 : typed; }
    /** V_step (mV) = CELL x (R2 - OFFSET) / (R1 + R2 - OFFSET). */
    static double vStep(double cellMv, double r1, double r2Read, double off) { double r2 = r2Read - off; return cellMv * r2 / (r1 + r2); }
    /** null when the four numbers are usable, else the reason (the Termux script's unit check). */
    static String checkInputs(double cellMv, double r1, double r2Read, double off) {
        if (!fin(cellMv) || !fin(r1) || !fin(r2Read) || !fin(off)) return "Type all four numbers: CELL, R1, R2 and OFFSET.";
        if (r2Read - off <= 0 || r1 <= 0 || cellMv <= 0) return "CELL, R1 and R2 - OFFSET must be positive.";
        if (!(cellMv >= 100 && cellMv <= 5000) || r1 < 1000) return "CELL is in mV (about 1599, 2000m range) and R1 in ohm (about 100400, or the 100.4 the 200k range shows): check the units.";
        return null;
    }

    // ------------------------------------------------------------------ the 500 Hz grid
    /** One reading on a 500 Hz grid: counts (NaN = no sample), lead-off, fast recovery and rail flags. */
    static final class Pull { double[] y; boolean[] lo, fr, rail; double t0; int n, filled; String src = ""; }

    /**
     * MG_cell124.to_grid: sample i at round((t[i] - t0) x 500); t0 = t[0] (tRef NaN) or tRef; row order when the clock is broken. c = counts (rounded here);
     * leadOn / fastRec / railF may be null (lead on, no flag). null when under 1 s of samples.
     */
    static Pull grid(double[] t, double[] c, boolean[] leadOn, boolean[] fastRec, boolean[] railF, double tRef) {
        int m = 0; for (int i = 0; i < t.length; i++) if (fin(t[i]) && fin(c[i])) m++;
        if (m < FS) return null;
        int[] keep = new int[m]; m = 0; for (int i = 0; i < t.length; i++) if (fin(t[i]) && fin(c[i])) keep[m++] = i;
        double t0 = Double.isNaN(tRef) ? t[keep[0]] : tRef;
        long[] idx = new long[m]; boolean neg = false; long mx = Long.MIN_VALUE;
        for (int j = 0; j < m; j++) { idx[j] = (long) Math.rint((t[keep[j]] - t0) * FS); if (idx[j] < 0) neg = true; mx = Math.max(mx, idx[j]); }
        if (neg || mx > 1.5 * m + 5 * FS) { for (int j = 0; j < m; j++) idx[j] = j; mx = m - 1; }      // broken clock: row order
        Pull P = new Pull(); P.n = (int) mx + 1; P.t0 = t0;
        P.y = new double[P.n]; Arrays.fill(P.y, Double.NaN); P.lo = new boolean[P.n]; P.fr = new boolean[P.n]; P.rail = new boolean[P.n];
        for (int j = 0; j < m; j++) {
            int k = (int) idx[j], i = keep[j];
            P.y[k] = Math.rint(c[i]);
            P.lo[k] = leadOn != null && !leadOn[i]; P.fr[k] = fastRec != null && fastRec[i]; P.rail[k] = railF != null && railF[i];
        }
        return P;
    }

    /** MG_cell124.load_pull: holes of the live grid G filled from the stored-R16 grid S (same clock) when the two agree (median |diff| <= 2 counts). Returns the samples filled. */
    static int fill(Pull G, Pull S) {
        if (G == null || S == null) return 0;
        boolean hole = false; for (double v : G.y) if (Double.isNaN(v)) { hole = true; break; }
        if (!hole) return 0;
        int m = Math.min(G.n, S.n); double[] d = new double[m]; int nb = 0;
        for (int i = 0; i < m; i++) if (fin(G.y[i]) && fin(S.y[i])) d[nb++] = Math.abs(G.y[i] - S.y[i]);
        if (nb <= FS || median(Arrays.copyOf(d, nb)) > 2) return 0;
        int f = 0; for (int i = 0; i < m; i++) if (Double.isNaN(G.y[i]) && fin(S.y[i])) { G.y[i] = S.y[i]; G.lo[i] = false; f++; }
        G.filled = f; return f;
    }

    // ------------------------------------------------------------------ result types
    static final class Group { int[] c; int k1, k2, end, km = -1, sign, nsub; boolean clipped; double smax, net = Double.NaN; String kind; }
    static final class Det { final List<Group> ev = new ArrayList<>(), art = new ArrayList<>(); double thr; int start; boolean[] bad, clip; double[] s; }
    static final class Beats { int[] R; double[] T; double rr, ptp; int n, nsub; }
    static final class Fit { String err; double ts = Double.NaN, c = Double.NaN, A = Double.NaN, sse, rms, maxres, win, gs = Double.NaN; int nb, a, b; boolean bound; }
    static final class Row {
        String kind, lab = "", note = ""; int sign, k1, kend, slot = -1, nsub; double t, t0i = Double.NaN, base, raw, peak, K = Double.NaN, A0 = Double.NaN; Fit fit; boolean clean;
        double ts() { return clean && fit != null ? fit.ts : Double.NaN; }
        double H() { return clean && fit != null ? fit.A : Double.NaN; }
        private void add(String s) { note = (note + " " + s).trim(); }
    }
    static final class Res {
        double V = Double.NaN, uvc = Double.NaN; double[] meter;      // meter = the seven optional R2 readings (mV), for the cross-check
        List<Row> rows = new ArrayList<>(); Det D; Beats B; boolean inv; int[] slot = new int[6];
        int nClean, nClip, gsN, gsNz; boolean gsOn;
        double K = Double.NaN, ts = Double.NaN, Kplain = Double.NaN, scatter = Double.NaN, tsOn = Double.NaN, tsOff = Double.NaN, KOn = Double.NaN, KOff = Double.NaN;
        double[] Kci = { Double.NaN, Double.NaN }, tsCi = { Double.NaN, Double.NaN }, KOnCi = { Double.NaN, Double.NaN }, KOffCi = { Double.NaN, Double.NaN };
        int nKOn, nKOff, tsnOn, tsnOff;
        String verdict = "NO VERDICT", why;
        final List<double[]> rail = new ArrayList<>();      // per clipped edge in a schedule slot: {baseline uV, K max}
        final List<String> warn = new ArrayList<>();
        int onFound() { int c = 0; for (Row r : rows) if ("ON".equals(r.lab) && r.slot >= 0) c++; return c; }
        int offFound() { int c = 0; for (Row r : rows) if ("OFF".equals(r.lab) && r.slot >= 0) c++; return c; }
        int count(String kind) { int c = 0; for (Row r : rows) if (kind.equals(r.kind)) c++; return c; }
    }

    // ------------------------------------------------------------------ edge detection
    /** Switch events in y (counts). Candidates: 3-vs-3 sample mean jump above thr; a step must persist (0.08-0.12 s after: >= 40 % of the jump, 0.18-0.22 s: >= 25 %). */
    static Det detect(Pull P, double[] y) {
        int n = P.n; Det D = new Det();
        boolean[] clip = new boolean[n], bad = new boolean[n];
        for (int i = 0; i < n; i++) { double v = P.y[i]; clip[i] = P.rail[i] || Math.abs(Double.isNaN(v) ? 0.0 : v) >= RAIL - 1; bad[i] = clip[i] || P.fr[i] || P.lo[i] || Double.isNaN(y[i]); }
        int start = 3 * FS;
        List<int[]> frr = runs(P.fr);
        for (int[] r : frr) if (r[0] < FS) start = Math.max(start, r[1] + (int) (1.5 * FS));
        double[] c = new double[n + 1]; long[] ci = new long[n + 1];
        for (int i = 0; i < n; i++) { c[i + 1] = c[i] + (fin(y[i]) ? y[i] : 0.0); ci[i + 1] = ci[i] + (Double.isNaN(y[i]) || P.fr[i] || P.lo[i] ? 1 : 0); }
        double[] s = new double[n];
        for (int k = 3; k < n - 3; k++) { s[k] = (c[k + 3] - c[k]) / 3.0 - (c[k] - c[k - 3]) / 3.0; if (ci[k + 3] - ci[k - 3] > 0) s[k] = 0.0; }
        for (int k = 0; k < Math.min(start, n); k++) s[k] = 0.0;
        for (int k = Math.max(0, n - FS / 2); k < n; k++) s[k] = 0.0;
        double sig = rsig(slice(s, start, n - FS / 2));
        double thr = Math.max(THR_MIN, THR_SIG * sig);
        List<Integer> cand = new ArrayList<>();
        for (int sg : new int[] { 1, -1 }) {
            boolean[] m = new boolean[n]; for (int i = 0; i < n; i++) m[i] = sg * s[i] > thr;
            for (int[] r : runs(m)) { int best = r[0]; double bv = -1; for (int k = r[0]; k < r[1]; k++) if (Math.abs(s[k]) > bv) { bv = Math.abs(s[k]); best = k; } cand.add(best); }
        }
        Collections.sort(cand);
        List<Group> groups = new ArrayList<>(); int i = 0;
        while (i < cand.size()) {
            int k1 = cand.get(i);
            boolean clipped = any(clip, Math.max(0, k1 - 2), k1 + 50) || any(P.fr, k1, k1 + (int) (0.75 * FS));
            int end = k1 + MERGE;
            if (clipped) {
                int fe = -1; for (int[] r : frr) if (k1 <= r[0] && r[0] <= k1 + (int) (0.75 * FS)) { fe = r[1]; break; }
                int ce = -1; for (int k = k1; k < Math.min(n, k1 + (int) (0.75 * FS)); k++) if (clip[k]) ce = k - k1;
                end = Math.max(end, (fe >= 0 ? fe : k1 + (ce >= 0 ? ce : 0)) + (int) (0.25 * FS));
            }
            List<Integer> g = new ArrayList<>(); g.add(k1); int j = i + 1;
            while (j < cand.size() && cand.get(j) <= end) { g.add(cand.get(j)); if (!clipped) end = cand.get(j) + MERGE; j++; }
            Group G = new Group(); G.c = toInt(g); G.k1 = G.c[0]; G.k2 = G.c[G.c.length - 1]; G.clipped = clipped; G.end = end;
            groups.add(G); i = j;
        }
        for (Group G : groups) {
            int k1 = G.k1, k2 = G.k2; double amax = 0; for (int x : G.c) amax = Math.max(amax, Math.abs(s[x])); G.smax = amax;
            if (any(P.lo, Math.max(0, k1 - FS / 4), G.end + FS / 4) || (anyNaN(y, Math.max(0, k1 - 25), k2 + 110) && !G.clipped)) { G.kind = "contact/gap"; D.art.add(G); continue; }
            if (G.clipped) { G.kind = "clipped"; G.sign = (int) Math.signum(s[G.c[0]]); D.ev.add(G); continue; }
            List<Integer> sc = new ArrayList<>(); for (int x : G.c) if (Math.abs(s[x]) >= 0.5 * amax) sc.add(x);
            if (sc.size() == 1) {
                int km = sc.get(0); int sg = (int) Math.signum(s[km]);
                double pre = lev(y, km - 25, km - 2), p0 = lev(y, km + 5, km + 30) - pre, p1 = lev(y, km + 40, km + 60) - pre, p2 = lev(y, km + 90, km + 110) - pre;
                G.net = p0;
                if (sg * p0 >= 0.5 * amax && sg * p1 >= 0.4 * amax && sg * p2 >= 0.25 * amax) { G.kind = "edge"; G.sign = sg; G.km = km; D.ev.add(G); }
                else { G.kind = "spike"; D.art.add(G); }
                continue;
            }
            int kl = sc.get(sc.size() - 1);
            double pre = lev(y, k1 - 25, k1 - 2), net = lev(y, kl + 5, kl + 30) - pre, p2 = lev(y, kl + 90, kl + 110) - pre;
            int sg = fin(net) ? (int) Math.signum(net) : 0;
            G.net = net;
            if (sg != 0 && Math.abs(net) >= 0.3 * amax && sg * p2 >= 0.2 * amax) { G.kind = "chatter"; G.sign = sg; G.nsub = sc.size(); D.ev.add(G); }
            else { G.kind = "spike"; D.art.add(G); }
        }
        D.thr = thr; D.start = start; D.bad = bad; D.clip = clip; D.s = s;
        return D;
    }

    private static double lev(double[] y, int a, int b) {
        int lo = Math.max(0, a), hi = Math.min(y.length, b); if (hi <= lo) return Double.NaN;
        double[] w = new double[hi - lo]; int m = 0; for (int i = lo; i < hi; i++) if (fin(y[i])) w[m++] = y[i];
        return m == 0 ? Double.NaN : median(Arrays.copyOf(w, m));
    }

    static double refineT0(double[] y, int km, int sign) {
        double pre = nanmean(y, km - 5, km - 1);
        double h = sign * Math.abs(nanmean(y, km, km + 3) - pre);
        double mid = pre + h / 2.0;
        for (int j = km - 2; j < km + 3; j++) {
            if (j - 1 < 0 || j >= y.length) continue;
            double a = y[j - 1] - mid, b = y[j] - mid;
            if (fin(a) && fin(b) && sign * a < 0 && 0 <= sign * b && b != a) return j - 1 + (-a) / (b - a);
        }
        return km - 0.5;
    }

    // ------------------------------------------------------------------ beats
    /** Groups kept out of beat detection: every event, contact/gap, and any jump >= 1.5 x threshold (a step, not a QRS). */
    private static List<Group> masked(Det D) {
        List<Group> out = new ArrayList<>();
        for (Group G : D.ev) if (!"spike".equals(G.kind) || G.smax >= 1.5 * D.thr) out.add(G);
        for (Group G : D.art) if (!"spike".equals(G.kind) || G.smax >= 1.5 * D.thr) out.add(G);
        return out;
    }

    static Beats beats(Pull P, Det D) {
        double[] y = P.y; int n = P.n;
        double[] yf = new double[n]; for (int i = 0; i < n; i++) yf[i] = fin(y[i]) ? y[i] : 0.0;
        double[] m5 = movavg(yf, 5), m41 = movavg(yf, 41), g = new double[n]; for (int i = 0; i < n; i++) g[i] = m5[i] - m41[i];
        boolean[] dm = D.bad.clone();
        for (int[] r : runs(D.bad)) set(dm, Math.max(0, r[0] - 25), r[1] + 25);
        set(dm, 0, D.start);
        boolean[] zone = new boolean[n];
        for (Group G : masked(D)) {
            int a = G.k1 - (int) (0.05 * FS), b = Math.max(G.k2, G.clipped ? G.end : 0) + (int) (0.05 * FS);
            set(dm, Math.max(0, a), b);
            set(zone, Math.max(0, G.k1 - (int) (0.3 * FS)), G.k2 + 3 * FS);
        }
        boolean[] cl = new boolean[n]; int ncl = 0; for (int i = 0; i < n; i++) if (cl[i] = !dm[i] && !zone[i]) ncl++;
        if (ncl < 10 * FS) return null;
        double[] e = new double[n]; for (int i = 0; i < n; i++) e[i] = dm[i] ? 0.0 : Math.abs(g[i]);
        double[] ec = new double[ncl], gc = new double[ncl]; int q = 0; for (int i = 0; i < n; i++) if (cl[i]) { ec[q] = e[i]; gc[q++] = g[i]; }
        double thr = Math.max(0.4 * percentile(ec, 99.5), 5.0 * rsig(gc));
        List<Integer> pk = new ArrayList<>(); for (int i = 1; i < n - 1; i++) if (e[i] > e[i - 1] && e[i] >= e[i + 1] && e[i] > thr) pk.add(i);
        final double[] fe = e; Collections.sort(pk, new Comparator<Integer>() { @Override public int compare(Integer u, Integer v) { return Double.compare(fe[v], fe[u]); } });
        boolean[] taken = new boolean[n];
        for (int p : pk) if (!any(taken, Math.max(0, p - 125), p + 126)) taken[p] = true;
        int nR = 0; for (boolean b : taken) if (b) nR++;
        if (nR < 20) return null;
        int[] R0 = new int[nR]; double[] gR = new double[nR]; q = 0; for (int i = 0; i < n; i++) if (taken[i]) { R0[q] = i; gR[q++] = g[i]; }
        double pol = median(gR) >= 0 ? 1.0 : -1.0;
        List<Integer> Rl = new ArrayList<>();
        for (int r : R0) if (10 <= r && r < n - 11) { int best = r - 10; double bv = Double.NEGATIVE_INFINITY; for (int k = r - 10; k < r + 11; k++) if (pol * g[k] > bv) { bv = pol * g[k]; best = k; } Rl.add(best); }
        int[] R = toInt(Rl);
        List<Double> rr = new ArrayList<>(); for (int i = 1; i < R.length; i++) { double d = (R[i] - R[i - 1]) / (double) FS; if (d > 0.3 && d < 2.0) rr.add(d); }
        if (rr.size() < 10) return null;
        double rrm = median(toArr(rr));
        List<double[]> segs = new ArrayList<>();
        for (int r : R) if (r - 100 >= 0 && r + 250 <= n && all(cl, r - 100, r + 250)) {
            double[] sg = Arrays.copyOfRange(y, r - 100, r + 250);
            double a = mean(sg, 0, 10), b = mean(sg, 340, 350), step = (b - a) / 349.0;
            for (int k = 0; k < 349; k++) sg[k] -= k * step + a;
            sg[349] -= b;
            segs.add(sg);
        }
        if (segs.size() < 15) return null;
        double[] T = new double[350]; double[] col = new double[segs.size()];
        for (int k = 0; k < 350; k++) { for (int j = 0; j < col.length; j++) col[j] = segs.get(j)[k]; T[k] = median(col.clone()); }
        double[] cc = new double[segs.size()]; for (int j = 0; j < cc.length; j++) cc[j] = corr(segs.get(j), T);
        if (median(cc) < 0.5) return null;
        Beats B = new Beats(); B.R = R; B.T = T; B.rr = rrm; B.n = segs.size();
        double mx = Double.NEGATIVE_INFINITY, mn = Double.POSITIVE_INFINITY; for (double v : T) { mx = Math.max(mx, v); mn = Math.min(mn, v); } B.ptp = mx - mn;
        return B;
    }

    /** y minus the median beat at every detected R; R inside an edge zone is put back from the RR of its neighbours when the gap holds a whole number of beats. */
    static double[] subtractBeats(double[] y, Beats B, Det D) {
        if (B == null) return y.clone();
        List<Integer> R = new ArrayList<>(); for (int r : B.R) R.add(r);
        int[] Ra = B.R; double rr = B.rr * FS;
        for (Group G : masked(D)) {
            int za = G.k1 - (int) (0.05 * FS), zb = Math.max(G.k2, G.clipped ? G.end : 0) + (int) (0.05 * FS);
            int before = Integer.MIN_VALUE, after = Integer.MIN_VALUE; boolean hb = false, ha = false;
            for (int r : Ra) { if (r < za) { before = r; hb = true; } if (r > zb && !ha) { after = r; ha = true; } }
            if (hb && ha) {
                int gap = after - before; int m = (int) Math.rint(gap / rr);
                if (m >= 2 && Math.abs(gap - m * rr) < 0.25 * rr) for (int j = 1; j < m; j++) R.add((int) Math.rint(before + j * (double) gap / m));
            }
        }
        int[] Ru = toInt(R); Arrays.sort(Ru); int nu = 0; for (int i = 0; i < Ru.length; i++) if (i == 0 || Ru[i] != Ru[i - 1]) Ru[nu++] = Ru[i];
        double[] ys = y.clone();
        for (int i = 0; i < nu; i++) {
            int r = Ru[i], a = r - 100, b = r + 250, ta = Math.max(a, 0), tb = Math.min(b, ys.length);
            for (int k = ta; k < tb; k++) ys[k] -= B.T[k - a];
        }
        B.nsub = nu;
        return ys;
    }

    // ------------------------------------------------------------------ fit
    /**
     * y = c + A exp(-(t - t0) / ts) on 20 ms block means over t0 + 0.05 .. t0 + 2.5 s (cut before the next event or flag), ts by variable projection
     * (log grid 0.05-5 s, golden refine); A = the fit taken back to the edge instant t0. gsRel (s, NaN = none): the +3 % level step holds until gsRel.
     */
    static Fit fitEdge(double[] ys, double t0, int kend, int sign, double gsRel) {
        Fit o = new Fit(); o.gs = gsRel;
        int a = (int) Math.ceil(t0 + FIT_A * FS);
        int b = (int) Math.floor(Math.min(t0 + FIT_B * FS, kend));
        int nb = b - a >= 0 ? (b - a) / BLK : -1;
        if (nb * BLK < (MIN_WIN - FIT_A) * FS) { o.err = "short window " + fx((b - t0) / FS, 2) + " s"; return o; }
        final double[] Y = new double[nb]; final double[][] tt = new double[nb][BLK], w = new double[nb][BLK];
        for (int i = 0; i < nb; i++) {
            double s = 0; for (int k = 0; k < BLK; k++) { int kk = a + i * BLK + k; s += ys[kk]; tt[i][k] = (kk - t0) / FS; w[i][k] = Double.isNaN(gsRel) ? 1.0 : 1.0 + GS_D * (tt[i][k] < gsRel ? 1 : 0); }
            Y[i] = s / BLK;
        }
        for (double v : Y) if (!fin(v)) { o.err = "gap in window"; return o; }
        double Syy = 0, Sy = 0; for (double v : Y) { Syy += v * v; Sy += v; }
        double[] grid = new double[100]; double l0 = Math.log(TS_LO), l1 = Math.log(TS_HI), st = (l1 - l0) / 99;
        for (int i = 0; i < 100; i++) grid[i] = Math.exp(i == 99 ? l1 : i * st + l0);
        int ib = -1; double best = Double.NaN;
        double[] E = new double[nb], out = new double[3];
        for (int i = 0; i < 100; i++) { basis(tt, w, grid[i], E); solve(E, Y, Syy, Sy, out); if (!Double.isNaN(out[0]) && (ib < 0 || out[0] < best)) { best = out[0]; ib = i; } }
        if (ib < 0) { o.err = "poor fit"; return o; }
        double lo = Math.log(grid[Math.max(0, ib - 1)]), hi = Math.log(grid[Math.min(99, ib + 1)]);
        double r = (Math.sqrt(5) - 1) / 2;
        double x1 = hi - r * (hi - lo), x2 = lo + r * (hi - lo);
        double f1 = sseAt(tt, w, Y, Syy, Sy, x1, E, out), f2 = sseAt(tt, w, Y, Syy, Sy, x2, E, out);
        for (int it = 0; it < 36; it++) {
            if (f1 < f2) { hi = x2; x2 = x1; f2 = f1; x1 = hi - r * (hi - lo); f1 = sseAt(tt, w, Y, Syy, Sy, x1, E, out); }
            else { lo = x1; x1 = x2; f1 = f2; x2 = lo + r * (hi - lo); f2 = sseAt(tt, w, Y, Syy, Sy, x2, E, out); }
        }
        double ts = Math.exp((lo + hi) / 2);
        basis(tt, w, ts, E); solve(E, Y, Syy, Sy, out);
        o.ts = ts; o.sse = out[0]; o.c = out[1]; o.A = out[2]; o.nb = nb; o.win = (b - t0) / FS; o.a = a; o.b = a + nb * BLK; o.bound = ib == 0 || ib == 99;
        o.rms = Math.sqrt(Math.max(o.sse, 0) / nb);
        double mr = 0; for (int i = 0; i < nb; i++) { double d = Math.abs(Y[i] - o.c - o.A * E[i]); if (d > mr || Double.isNaN(d)) mr = d; } o.maxres = mr;
        if (o.bound || !(0.1 < ts && ts < 2.0)) o.err = "ts " + fx(ts, 2) + " s off range";
        else if (Math.signum(o.A) != sign) o.err = "fit sign";
        else if (o.rms > 0.25 * Math.abs(o.A)) o.err = "poor fit";
        else if (o.maxres > 0.5 * Math.abs(o.A)) o.err = "artefact in window";
        return o;
    }
    private static void basis(double[][] tt, double[][] w, double ts, double[] E) {
        for (int i = 0; i < tt.length; i++) { double s = 0; for (int k = 0; k < BLK; k++) s += Math.exp(-tt[i][k] / ts) * w[i][k]; E[i] = s / BLK; }
    }
    /** out = {sse, c, A} of y = c + A E (least squares). */
    private static void solve(double[] E, double[] Y, double Syy, double Sy, double[] out) {
        int nb = E.length; double Se = 0, See = 0, Sey = 0; for (int i = 0; i < nb; i++) { Se += E[i]; See += E[i] * E[i]; Sey += E[i] * Y[i]; }
        double det = nb * See - Se * Se, A = (nb * Sey - Se * Sy) / det, c = (Sy - A * Se) / nb;
        out[0] = Syy - c * Sy - A * Sey; out[1] = c; out[2] = A;
    }
    private static double sseAt(double[][] tt, double[][] w, double[] Y, double Syy, double Sy, double lt, double[] E, double[] out) { basis(tt, w, Math.exp(lt), E); solve(E, Y, Syy, Sy, out); return out[0]; }

    /** Release of the +3 % level step: {time after the edge (s), z}; {NaN, 0} when not probed. */
    static double[] gsProbe(double[] ys, double t0, Fit f) {
        double A = f.A, ts = f.ts;
        if (Math.abs(A) <= GS_THR) return new double[] { Double.NaN, 0 };
        double tx = ts * Math.log(Math.abs(A) / GS_THR);
        int a = f.a, b = f.b, L = b - a, h = 30;
        double[] c = new double[L + 1];
        for (int k = 0; k < L; k++) c[k + 1] = c[k] + (ys[a + k] - (f.c + A * Math.exp(-((a + k) - t0) / (ts * FS))));
        int nj = L - 2 * h; if (nj <= 0) return new double[] { Double.NaN, 0 };
        double[] st = new double[nj], rel = new double[nj]; double sA = Math.signum(A);
        List<Double> late = new ArrayList<>();
        for (int q = 0; q < nj; q++) { int j = q + h; st[q] = -sA * ((c[j + h] - c[j]) - (c[j] - c[j - h])) / h; rel[q] = (a + j - t0) / FS; if (rel[q] > 0.15) late.add(st[q]); }
        double sd = rsig(toArr(late));
        int ib = -1; for (int q = 0; q < nj; q++) if (rel[q] >= tx + 0.36 && rel[q] <= tx + 1.14 && (ib < 0 || st[q] > st[ib])) ib = q;
        if (sd <= 0 || ib < 0) return new double[] { Double.NaN, 0 };
        return new double[] { rel[ib], st[ib] / sd };
    }

    // ------------------------------------------------------------------ analysis
    /** The whole run: vMv = V_step in mV; uvc = microvolts per count of the app (only for the rail test's baseline, 0.3 mV). */
    static Res analyse(Pull P, double vMv, double uvc) {
        Res res = new Res(); res.V = vMv; res.uvc = uvc;
        Det D1 = detect(P, P.y);
        Beats B = beats(P, D1);
        double[] y; Det D;
        if (B != null) { y = subtractBeats(P.y, B, D1); D = detect(P, y); } else { y = P.y; D = D1; }
        res.D = D; res.B = B;
        int n = P.n;
        List<Group> evs = new ArrayList<>(D.ev); sortK1(evs);
        List<Group> allg = new ArrayList<>(D.ev); allg.addAll(D.art); sortK1(allg);
        boolean[] bad = D.bad;
        List<Row> rows = res.rows;
        for (Group G : evs) {
            Row r = new Row(); r.kind = G.kind; r.sign = G.sign; r.k1 = G.k1; r.nsub = G.nsub;
            int kend = n - 1; for (Group H : allg) if (H.k1 > G.k2 + 1 && !"spike".equals(H.kind)) { kend = H.k1 - (int) (0.1 * FS); break; }
            r.base = nanmean(y, Math.max(0, G.k1 - 150), G.k1 - 10);
            if ("edge".equals(G.kind)) {
                int km = G.km; double t0 = refineT0(y, km, G.sign);
                int it0 = (int) t0;
                for (int k = it0 + 1; k < Math.min(n, (int) (t0 + FIT_B * FS) + 2); k++) if (bad[k]) { kend = Math.min(kend, k - (int) (0.05 * FS)); break; }
                Fit f = fitEdge(y, t0, kend, G.sign, Double.NaN);
                r.kend = kend; r.t0i = t0;
                int k0 = (int) Math.ceil(t0);
                double pre = nanmedian(y, k0 - 25, k0 - 1);
                int ib = -1; double bv = 0; boolean nanFirst = false;
                for (int k = k0; k < Math.min(n, k0 + 10); k++) { double v = G.sign * (y[k] - pre); if (Double.isNaN(v)) { ib = k; nanFirst = true; break; } if (ib < 0 || v > bv) { bv = v; ib = k; } }
                r.raw = ib < 0 || nanFirst ? Double.NaN : y[ib] - pre;
                double pk = Double.NaN; for (int k = k0; k < Math.min(n, k0 + (int) (FIT_A * FS)); k++) { double v = Math.abs(P.y[k]); if (!Double.isNaN(v) && (Double.isNaN(pk) || v > pk)) pk = v; } r.peak = pk;
                r.t = t0 / FS; r.fit = f; r.A0 = f.A;
                if (f.err != null) r.note = f.err;
                r.clean = f.err == null;
            } else {
                r.t = G.k1 / (double) FS; r.clean = false;
                if ("clipped".equals(G.kind)) { r.raw = G.sign * RAIL - r.base; r.peak = RAIL; r.note = "clipped"; }
                else {
                    r.raw = G.net;
                    double pk = Double.NaN; for (int k = G.k1; k < Math.min(n, G.k2 + 25); k++) { double v = Math.abs(P.y[k]); if (!Double.isNaN(v) && (Double.isNaN(pk) || v > pk)) pk = v; } r.peak = pk;
                    r.note = "chatter x" + G.nsub;
                }
            }
            rows.add(r);
        }
        // +3 % level step: decided once per run from the edges whose fitted level is above ~58k
        List<Row> big = new ArrayList<>(); for (Row r : rows) if ("edge".equals(r.kind) && r.clean && Math.abs(r.fit.A) > GS_MODEL_MIN && r.peak > GS_MODEL_MIN) big.add(r);
        List<double[]> gsz = new ArrayList<>(); for (Row r : big) gsz.add(gsProbe(y, r.t0i, r.fit));
        int nz = 0; for (double[] z : gsz) if (!Double.isNaN(z[0]) && z[1] >= 4.0) nz++;
        boolean gsOn = !big.isEmpty() && nz >= Math.max(1, (big.size() + 1) / 2);
        res.gsN = big.size(); res.gsNz = nz; res.gsOn = gsOn;
        if (gsOn) for (int i = 0; i < big.size(); i++) {
            Row r = big.get(i); double trel = gsz.get(i)[0]; if (Double.isNaN(trel)) continue;
            Fit f = fitEdge(y, r.t0i, r.kend, r.sign, trel);
            if (f.err == null) { r.fit = f; r.note = "gstep " + fx(trel, 2) + "s"; }
        }
        // schedule hint: match, polarity, labels
        int[] slot = res.slot; Arrays.fill(slot, -1);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i); int j = 0; double dj = Double.POSITIVE_INFINITY;
            for (int q = 0; q < 6; q++) { double d = Math.abs(r.t - SCHED_T[q]); if (d < dj) { dj = d; j = q; } }
            if (dj <= SCHED_TOL && (slot[j] < 0 || dj < Math.abs(rows.get(slot[j]).t - SCHED_T[j]))) slot[j] = i;
        }
        int agree = 0, disagree = 0; for (int j = 0; j < 6; j++) if (slot[j] >= 0) { if (rows.get(slot[j]).sign == SCHED_S[j]) agree++; else disagree++; }
        boolean inv = disagree > agree; res.inv = inv; int iv = inv ? -1 : 1;
        for (Row r : rows) { r.lab = r.sign * iv > 0 ? "ON" : "OFF"; r.slot = -1; }
        for (int j = 0; j < 6; j++) if (slot[j] >= 0) { Row r = rows.get(slot[j]); r.slot = j; if (r.sign * iv != SCHED_S[j]) r.add("sign vs sched"); }
        for (Row r : rows) if (r.slot < 0) r.add("extra");
        // pooled
        List<Row> cl = new ArrayList<>();
        for (Row r : rows) { r.K = r.clean ? 1000.0 * vMv / Math.abs(r.fit.A) : Double.NaN; if (r.clean) cl.add(r); }
        double[] Ks = new double[cl.size()], tss = new double[cl.size()], Hs = new double[cl.size()];
        for (int i = 0; i < cl.size(); i++) { Ks[i] = cl.get(i).K; tss[i] = cl.get(i).fit.ts; Hs[i] = Math.abs(cl.get(i).fit.A); }
        res.nClean = cl.size();
        res.K = Ks.length > 0 ? median(Ks.clone()) : Double.NaN;
        res.Kci = bootCi(Ks);
        for (String lab : new String[] { "ON", "OFF" }) {
            List<Double> vk = new ArrayList<>(), vt = new ArrayList<>(); for (Row r : cl) if (lab.equals(r.lab)) { vk.add(r.K); vt.add(r.fit.ts); }
            double km = vk.isEmpty() ? Double.NaN : median(toArr(vk)), tm = vt.isEmpty() ? Double.NaN : median(toArr(vt)); double[] kc = bootCi(toArr(vk));
            if (lab.equals("ON")) { res.KOn = km; res.KOnCi = kc; res.nKOn = vk.size(); res.tsOn = tm; res.tsnOn = vt.size(); }
            else { res.KOff = km; res.KOffCi = kc; res.nKOff = vk.size(); res.tsOff = tm; res.tsnOff = vt.size(); }
        }
        if (!cl.isEmpty()) { double[] kp = new double[cl.size()]; for (int i = 0; i < kp.length; i++) kp[i] = 1000.0 * vMv / Math.abs(cl.get(i).A0); res.Kplain = median(kp); }
        res.ts = tss.length > 0 ? median(tss.clone()) : Double.NaN;
        res.tsCi = bootCi(tss);
        if (Hs.length >= 3) { double mh = median(Hs.clone()); double[] d = new double[Hs.length]; for (int i = 0; i < d.length; i++) d[i] = Math.abs(Hs[i] - mh); res.scatter = 1.4826 * median(d) / mh; }
        if (!cl.isEmpty()) { double mh = median(Hs.clone()); for (Row r : cl) if (Math.abs(Math.abs(r.fit.A) / mh - 1) > 0.15) r.add("outlier"); }
        List<Row> clipped = new ArrayList<>(); for (Row r : rows) if ("clipped".equals(r.kind)) clipped.add(r);
        res.nClip = clipped.size();
        String why = null;
        if (!clipped.isEmpty()) why = String.format(Locale.US, "%d clipped edge%s", clipped.size(), clipped.size() > 1 ? "s" : "");
        else if (cl.size() < 3) why = String.format(Locale.US, "%d clean edge%s (< 3)", cl.size(), cl.size() == 1 ? "" : "s");
        else if (res.scatter > SCATTER_MAX) why = "height scatter " + fx(100 * res.scatter, 1) + " % > 8 %";
        else {
            double r120 = res.K / K120 - 1, r160 = res.K / K160 - 1;
            if (Math.abs(r120) <= 0.10 && Math.abs(r120) < Math.abs(r160)) res.verdict = "GAIN 120";
            else if (Math.abs(r160) <= 0.10) res.verdict = "GAIN 160";
            else why = "K fits neither gain (within 10 %)";
        }
        if (why != null) res.verdict = "NO VERDICT";
        res.why = why;
        // rail test (clipped edges): headroom = rail - sign x baseline - the largest heartbeat excursion that way; with the +3 % step K < 1000 V x 1.03 / headroom
        for (Row r : clipped) {
            if (r.slot < 0) continue;      // a clip away from the schedule is a contact artefact, not a cell edge
            double bm = 0; if (B != null) { bm = Double.NEGATIVE_INFINITY; for (double v : B.T) bm = Math.max(bm, r.sign * v); }
            double hb = RAIL - r.sign * r.base - Math.max(bm, 0.0);
            res.rail.add(new double[] { r.base * uvc, 1000.0 * vMv * (1 + GS_D) / hb });
        }
        // warnings
        StringBuilder ms = new StringBuilder(); for (int j = 0; j < 6; j++) if (slot[j] < 0) ms.append(ms.length() > 0 ? ", " : "").append(SCHED_S[j] > 0 ? "ON " : "OFF ").append(mmss(SCHED_T[j]).substring(0, mmss(SCHED_T[j]).length() - 2));
        if (ms.length() > 0) res.warn.add("MISSING " + ms);
        StringBuilder ex = new StringBuilder(); for (Row r : rows) if (r.slot < 0) ex.append(ex.length() > 0 ? ", " : "").append(mmss(r.t));
        if (ex.length() > 0) res.warn.add("EXTRA edge at " + ex);
        if (inv) res.warn.add("polarity inverted vs schedule (ON edges negative): labels follow the schedule");
        StringBuilder ch = new StringBuilder(); for (Row r : rows) if ("chatter".equals(r.kind)) ch.append(ch.length() > 0 ? ", " : "").append(mmss(r.t));
        if (ch.length() > 0) res.warn.add("CHATTER at " + ch + ": not scored");
        if (!D.art.isEmpty()) {
            Map<String, Integer> kinds = new LinkedHashMap<>(); for (Group G : D.art) kinds.put(G.kind, (kinds.containsKey(G.kind) ? kinds.get(G.kind) : 0) + 1);
            StringBuilder sb = new StringBuilder(); for (Map.Entry<String, Integer> e : kinds.entrySet()) sb.append(sb.length() > 0 ? ", " : "").append(e.getValue()).append(' ').append(e.getKey());
            res.warn.add("ignored jumps: " + sb);
        }
        if (!big.isEmpty() && !gsOn) {
            double ka = Double.NaN;
            if (!cl.isEmpty()) { double[] kk = new double[cl.size()]; for (int i = 0; i < kk.length; i++) kk[i] = cl.get(i).K * (big.contains(cl.get(i)) ? 1 + GS_D : 1); ka = median(kk); }
            res.warn.add(">58k: +3 % gain step not resolved (" + nz + "/" + big.size() + " edges); if it applied K = " + fx(ka, 5));
        }
        return res;
    }

    // ------------------------------------------------------------------ what the app shows and stores
    /** The rail-test line of the Termux report ("" when no clipped edge sits in a schedule slot). */
    static String railLine(Res r) {
        if (r.rail.isEmpty()) return "";
        List<Double> kk = new ArrayList<>(); for (double[] x : r.rail) if (Math.abs(x[0]) <= 300) kk.add(x[1]);
        List<Double> kd = new ArrayList<>(); for (double k : kk) if (K160 < k && k < K120) kd.add(k);
        String t = !kk.isEmpty() && kd.size() >= Math.max(2, (kk.size() + 1) / 2) ? String.format(Locale.UK, "%d need K < %.5f < gain-120 K -> GAIN 160 only", kd.size(), median(toArr(kd)))
            : !kk.isEmpty() ? String.format(Locale.UK, "%d of %d need gain-160 K < K < gain-120 K: not decisive", kd.size(), kk.size()) : "not decisive";
        return String.format(Locale.UK, "Rail test: %d clipped in schedule slots (%d with the baseline within +-0.3 mV): %s", r.rail.size(), kk.size(), t);
    }

    /**
     * Why 'Use this K' is not offered; null when it is: GAIN 120 or 160, n >= 5 clean edges, 95 % range within +-2 % of K, K inside the app's 0.02-0.2 guard; and two
     * locks of this port: no unresolved +3 % level step (K would then be uncertain by 3 %) and no meter-check flag (V itself in doubt).
     */
    static String useBlock(Res r) {
        if (r == null) return "no result";
        if (!"GAIN 120".equals(r.verdict) && !"GAIN 160".equals(r.verdict)) return "the verdict is NO VERDICT";
        if (r.nClean < USE_MIN_N) return String.format(Locale.UK, "%d clean edges, %d needed", r.nClean, USE_MIN_N);
        if (!fin(r.Kci[0]) || !fin(r.Kci[1])) return "no 95 % range";
        if (r.Kci[0] < r.K * (1 - USE_CI) || r.Kci[1] > r.K * (1 + USE_CI)) return String.format(Locale.UK, "the 95 %% range %+.1f / %+.1f %% is wider than +-2 %%", 100 * (r.Kci[0] / r.K - 1), 100 * (r.Kci[1] / r.K - 1));
        if (!(r.K > 0.02 && r.K < 0.2)) return "K is outside 0.02 to 0.2 uV per count";
        if (r.gsN > 0 && !r.gsOn) return "the +3 % level step above 58k counts was not resolved, so K is uncertain by 3 %";
        if (meterFlag(r.meter, r.V)) return "the meter readings differ from the computed V by more than 0.3 mV";
        return null;
    }

    /** The ON meter readings (segments 1-2, 3-4, 5-6 min, mV) against V: "" when none typed, else one line; flagged when any differs by more than 0.3 mV. */
    static String meterCheck(double[] meter7, double vMv) {
        if (meter7 == null) return "";
        StringBuilder sb = new StringBuilder(); boolean flag = false; int n = 0;
        for (int seg : new int[] { 1, 3, 5 }) {
            if (seg >= meter7.length || !fin(meter7[seg])) continue; n++;
            double d = meter7[seg] - vMv; if (Math.abs(d) > METER_TOL_MV) flag = true;
            sb.append(sb.length() > 0 ? ", " : "").append(String.format(Locale.UK, "%.2f", meter7[seg]));
        }
        if (n == 0) return "";
        return String.format(Locale.UK, "Meter check: ON reading%s %s mV against the computed V %.3f mV: %s", n > 1 ? "s" : "", sb, vMv,
            flag ? "FLAG, at least one differs by more than 0.3 mV (check R2, the OFFSET, the cell and the range; the K above uses the computed V)" : "agree within 0.3 mV");
    }
    static boolean meterFlag(double[] meter7, double vMv) { return meterCheck(meter7, vMv).contains("FLAG"); }

    /** The result card, one paragraph per entry. */
    static List<String> card(Res r, double cellMv, double r1, double r2Read, double off, double[] meter7, double appUv) {
        List<String> c = new ArrayList<>();
        c.add(String.format(Locale.UK, "Step V %.4f mV (cell %.1f mV, R1 %.0f ohm, R2 %.1f - %.1f = %.1f ohm).", r.V, cellMv, r1, r2Read, off, r2Read - off));
        c.add(String.format(Locale.UK, "Edges found: ON %d of 3, OFF %d of 3 in the schedule; %d in all (clean %d, clipped %d, chatter %d).", r.onFound(), r.offFound(), r.rows.size(), r.nClean, r.nClip, r.count("chatter")));
        if (r.rows.isEmpty()) c.add(String.format(Locale.UK, "No edge found (no step above %.0f counts after %.1f s).", r.D.thr, r.D.start / (double) FS));
        else {
            StringBuilder sb = new StringBuilder("Each edge (time, label, fitted height, ts, K):");
            for (Row x : r.rows) {
                sb.append('\n').append(mmss(x.t)).append("  ").append(x.lab).append("  ");
                if (x.clean) sb.append(String.format(Locale.UK, "%+.0f counts  ts %.3f s  K %.5f", x.fit.A, x.fit.ts, x.K)); else sb.append("not scored");
                if (!x.note.isEmpty()) sb.append("  (").append(x.note).append(')');
            }
            c.add(sb.toString());
        }
        if (r.nClean > 0) {
            c.add(String.format(Locale.UK, "K %.5f µV per count, 95 %% %s (n %d). ON %s, OFF %s.", r.K, ci(r.Kci, "%.5f"), r.nClean, r.nKOn > 0 ? String.format(Locale.UK, "%.5f (n %d)", r.KOn, r.nKOn) : "-", r.nKOff > 0 ? String.format(Locale.UK, "%.5f (n %d)", r.KOff, r.nKOff) : "-"));
            c.add(String.format(Locale.UK, "ts %.3f s, 95 %% %s (n %d); ts(ON) %s, ts(OFF) %s.", r.ts, ci(r.tsCi, "%.3f"), r.nClean, fin(r.tsOn) ? String.format(Locale.UK, "%.3f s (n %d)", r.tsOn, r.tsnOn) : "-", fin(r.tsOff) ? String.format(Locale.UK, "%.3f s (n %d)", r.tsOff, r.tsnOff) : "-"));
            c.add(String.format(Locale.UK, "Gain 120: K %.7f, measured %+.2f %%. Gain 160: K %.7f, measured %+.2f %%.", K120, 100 * (r.K / K120 - 1), K160, 100 * (r.K / K160 - 1)));
            if (r.gsOn) c.add(String.format(Locale.UK, "The +3 %% level step was resolved and modelled (%d of %d edges above 58k counts); K without that model %.5f.", r.gsNz, r.gsN, r.Kplain));
        } else c.add(String.format(Locale.UK, "No clean edge: no K. Gain 120 K %.7f, gain 160 K %.7f.", K120, K160));
        c.add("VERDICT: " + r.verdict + (r.why != null ? " (" + r.why + ")" : ""));
        String rl = railLine(r); if (!rl.isEmpty()) c.add(rl);
        String mc = meterCheck(meter7, r.V); if (!mc.isEmpty()) c.add(mc);
        StringBuilder w = new StringBuilder();
        StringBuilder cp = new StringBuilder(); for (Row x : r.rows) if ("clipped".equals(x.kind)) cp.append(cp.length() > 0 ? ", " : "").append(mmss(x.t));
        if (cp.length() > 0) w.append("Warning: CLIPPED at ").append(cp).append(": the edge reached the amplifier limit, not scored.");
        for (String s : r.warn) w.append(w.length() > 0 ? "\n" : "").append("Warning: ").append(s);
        if (w.length() > 0) c.add(w.toString());
        if (fin(r.K) && appUv > 0) c.add(String.format(Locale.UK, "The app uses %.5f µV per count now: the measured K is %+.2f %% from it.", appUv, 100 * (r.K / appUv - 1)));
        String ub = useBlock(r);
        c.add(ub == null ? "Use this K is offered below. Nothing changes unless you press it and confirm." : "Nothing is applied (" + ub + ").");
        return c;
    }

    /** The reading notes of the run (the Full pull carries them). */
    static Map<String, String> notes(Res r, double cellMv, double r1, double r2Read, double off, double[] meter7) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("cellstep_method", VERSION);
        m.put("cellstep_inputs", String.format(Locale.US, "cell %.1f mV; R1 %.0f ohm; R2 %.2f ohm; offset %.2f ohm", cellMv, r1, r2Read, off));
        m.put("cellstep_V_mV", String.format(Locale.US, "%.5f", r.V));
        m.put("cellstep_K", f("%.6f", r.K));
        m.put("cellstep_K_ci", f("%.6f", r.Kci[0]) + "-" + f("%.6f", r.Kci[1]));
        m.put("cellstep_ts", f("%.4f", r.ts));
        m.put("cellstep_ts_ci", f("%.4f", r.tsCi[0]) + "-" + f("%.4f", r.tsCi[1]));
        m.put("cellstep_ts_on", f("%.4f", r.tsOn));
        m.put("cellstep_ts_off", f("%.4f", r.tsOff));
        m.put("cellstep_K_on", f("%.6f", r.KOn) + " n" + r.nKOn);
        m.put("cellstep_K_off", f("%.6f", r.KOff) + " n" + r.nKOff);
        m.put("cellstep_K_plain", f("%.6f", r.Kplain));
        m.put("cellstep_verdict", r.verdict);
        if (r.why != null) m.put("cellstep_why", r.why);
        m.put("cellstep_n", String.valueOf(r.nClean));
        m.put("cellstep_edges", String.format(Locale.US, "on %d/3 off %d/3 clean %d clipped %d chatter %d", r.onFound(), r.offFound(), r.nClean, r.nClip, r.count("chatter")));
        StringBuilder t = new StringBuilder(), h = new StringBuilder(), ts = new StringBuilder(), k = new StringBuilder();
        for (Row x : r.rows) {
            String sep = t.length() > 0 ? ";" : "";
            t.append(sep).append(String.format(Locale.US, "%.2f%s%s", x.t, x.lab, x.clean ? "" : "-" + x.kind));
            h.append(sep).append(f("%.0f", x.H())); ts.append(sep).append(f("%.4f", x.ts())); k.append(sep).append(f("%.6f", x.K));
        }
        m.put("cellstep_t_edges", t.toString()); m.put("cellstep_H_edges", h.toString()); m.put("cellstep_ts_edges", ts.toString()); m.put("cellstep_K_edges", k.toString());
        m.put("cellstep_scatter", f("%.4f", r.scatter));
        m.put("cellstep_gstep", String.format(Locale.US, "big %d resolved %d on %d", r.gsN, r.gsNz, r.gsOn ? 1 : 0));
        m.put("cellstep_thr", String.format(Locale.US, "%.0f", r.D.thr));
        m.put("cellstep_beats", r.B == null ? "none" : String.format(Locale.US, "%d subtracted template %d", r.B.nsub, r.B.n));
        String rl = railLine(r); if (!rl.isEmpty()) m.put("cellstep_rail", rl);
        if (!r.warn.isEmpty()) { StringBuilder w = new StringBuilder(); for (String s : r.warn) w.append(w.length() > 0 ? " | " : "").append(s); m.put("cellstep_warn", w.toString()); }
        if (meter7 != null) {
            StringBuilder mv = new StringBuilder(); boolean any = false; for (double v : meter7) { mv.append(mv.length() > 0 ? ";" : "").append(f("%.2f", v)); any |= fin(v); }
            if (any) { m.put("cellstep_meter_mV", mv.toString()); m.put("cellstep_meter_check", meterFlag(meter7, r.V) ? "flag" : "ok"); }
        }
        String ub = useBlock(r); m.put("cellstep_use", ub == null ? "offered" : "not offered: " + ub);
        return m;
    }

    // ------------------------------------------------------------------ bootstrap (numpy Generator(PCG64(124)): the same resamples as the Termux script)
    static double[] bootCi(double[] v) {
        int n = v.length; if (n < 2) return new double[] { Double.NaN, Double.NaN };
        Pcg64 g = new Pcg64(124); double[] m = new double[2000], row = new double[n];
        for (int b = 0; b < 2000; b++) { for (int j = 0; j < n; j++) row[j] = v[g.below(n)]; m[b] = median(row); }
        Arrays.sort(m);
        return new double[] { pctSorted(m, 2.5), pctSorted(m, 97.5) };
    }

    /** numpy's PCG64 (XSL-RR 128/64) seeded through SeedSequence, with next_uint32 and the unbuffered Lemire bounded draw of Generator.integers. */
    static final class Pcg64 {
        private static final long MHI = 2549297995355413924L, MLO = 4865540595714422341L;
        private long sHi, sLo, iHi, iLo; private boolean has32; private int u32;
        Pcg64(long seed) {
            long[] v = seedSeq(seed, 4);
            iHi = (v[2] << 1) | (v[3] >>> 63); iLo = (v[3] << 1) | 1L; sHi = 0; sLo = 0;
            step(); long lo = sLo + v[1]; sHi = sHi + v[0] + (Long.compareUnsigned(lo, sLo) < 0 ? 1 : 0); sLo = lo; step();
        }
        private void step() {
            long lo = sLo * MLO, hi = mulhi(sLo, MLO) + sLo * MHI + sHi * MLO;
            long lo2 = lo + iLo; sHi = hi + iHi + (Long.compareUnsigned(lo2, lo) < 0 ? 1 : 0); sLo = lo2;
        }
        long next64() { step(); return Long.rotateRight(sHi ^ sLo, (int) (sHi >>> 58)); }
        int next32() { if (has32) { has32 = false; return u32; } long v = next64(); has32 = true; u32 = (int) (v >>> 32); return (int) v; }
        /** integers(0, n) for 2 <= n < 2^31. */
        int below(int n) {
            long ex = n, rng = n - 1L;
            long m = (next32() & 0xFFFFFFFFL) * ex, left = m & 0xFFFFFFFFL;
            if (left < ex) { long thr = ((0xFFFFFFFFL - rng) & 0xFFFFFFFFL) % ex; while (left < thr) { m = (next32() & 0xFFFFFFFFL) * ex; left = m & 0xFFFFFFFFL; } }
            return (int) (m >>> 32);
        }
        private static long mulhi(long a, long b) {
            long a0 = a & 0xFFFFFFFFL, a1 = a >>> 32, b0 = b & 0xFFFFFFFFL, b1 = b >>> 32;
            long p00 = a0 * b0, p01 = a0 * b1, p10 = a1 * b0, p11 = a1 * b1;
            long mid = (p00 >>> 32) + (p01 & 0xFFFFFFFFL) + (p10 & 0xFFFFFFFFL);
            return p11 + (p01 >>> 32) + (p10 >>> 32) + (mid >>> 32);
        }
        /** SeedSequence(entropy).generate_state(n, uint64) for 0 <= entropy < 2^32 (pool of 4 words). */
        static long[] seedSeq(long entropy, int n) {
            int[] pool = new int[4]; int[] hc = { 0x43b0d7e5 };
            for (int i = 0; i < 4; i++) pool[i] = hashmix(i == 0 ? (int) entropy : 0, hc);
            for (int s = 0; s < 4; s++) for (int d = 0; d < 4; d++) if (s != d) pool[d] = mix(pool[d], hashmix(pool[s], hc));
            int h = 0x8b51f9dd; int[] st = new int[2 * n];
            for (int i = 0; i < 2 * n; i++) { int v = pool[i % 4]; v ^= h; h *= 0x58f38ded; v *= h; v ^= v >>> 16; st[i] = v; }
            long[] out = new long[n]; for (int k = 0; k < n; k++) out[k] = (st[2 * k] & 0xFFFFFFFFL) | ((long) st[2 * k + 1] << 32);
            return out;
        }
        private static int hashmix(int v, int[] hc) { v ^= hc[0]; hc[0] *= 0x931e8875; v *= hc[0]; v ^= v >>> 16; return v; }
        private static int mix(int x, int y) { int r = 0xca01f9dd * x - 0x4973f715 * y; r ^= r >>> 16; return r; }
    }

    // ------------------------------------------------------------------ helpers (numpy semantics)
    static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    static String f(String fmt, double v) { return fin(v) ? String.format(Locale.US, fmt, v) : "nan"; }
    static String ci(double[] c, String fmt) { return fin(c[0]) && fin(c[1]) ? String.format(Locale.UK, fmt + "-" + fmt, c[0], c[1]) : "-"; }
    static String mmss(double t) { int m = (int) Math.floor(t / 60); String s = fx(t - 60 * m, 1); while (s.length() < 4) s = "0" + s; return m + ":" + s; }
    /** Fixed-point text of v as C / Python print it (the exact binary value, ties to even); Java's %.Nf rounds its shortest decimal half-up and can differ in the last digit. */
    static String fx(double v, int d) { if (!fin(v)) return "nan"; return new java.math.BigDecimal(v).setScale(d, java.math.RoundingMode.HALF_EVEN).toPlainString(); }
    /** [a, b) runs of true. */
    static List<int[]> runs(boolean[] m) {
        List<int[]> out = new ArrayList<>(); int i = 0;
        while (i < m.length) { if (!m[i]) { i++; continue; } int j = i; while (j < m.length && m[j]) j++; out.add(new int[] { i, j }); i = j; }
        return out;
    }
    private static boolean any(boolean[] a, int lo, int hi) { for (int i = Math.max(0, lo); i < Math.min(a.length, hi); i++) if (a[i]) return true; return false; }
    private static boolean all(boolean[] a, int lo, int hi) { for (int i = lo; i < hi; i++) if (!a[i]) return false; return true; }
    private static boolean anyNaN(double[] a, int lo, int hi) { for (int i = Math.max(0, lo); i < Math.min(a.length, hi); i++) if (Double.isNaN(a[i])) return true; return false; }
    private static void set(boolean[] a, int lo, int hi) { for (int i = Math.max(0, lo); i < Math.min(a.length, hi); i++) a[i] = true; }
    private static double[] slice(double[] a, int lo, int hi) { lo = Math.max(0, Math.min(a.length, lo)); hi = Math.max(lo, Math.min(a.length, hi)); return Arrays.copyOfRange(a, lo, hi); }
    private static double mean(double[] a, int lo, int hi) { double s = 0; for (int i = lo; i < hi; i++) s += a[i]; return s / (hi - lo); }
    static double nanmean(double[] a, int lo, int hi) { double s = 0; int n = 0; for (int i = Math.max(0, lo); i < Math.min(a.length, hi); i++) if (!Double.isNaN(a[i])) { s += a[i]; n++; } return n == 0 ? Double.NaN : s / n; }
    static double nanmedian(double[] a, int lo, int hi) { return lev(a, lo, hi); }
    /** Median (mean of the two middle values for an even count); sorts its argument. */
    static double median(double[] a) { if (a.length == 0) return Double.NaN; Arrays.sort(a); int n = a.length; return n % 2 == 1 ? a[n / 2] : (a[n / 2 - 1] + a[n / 2]) / 2.0; }
    static double rsig(double[] v) {
        double[] w = new double[v.length]; int m = 0; for (double x : v) if (fin(x)) w[m++] = x; if (m == 0) return 0.0;
        w = Arrays.copyOf(w, m); double md = median(w.clone()); for (int i = 0; i < m; i++) w[i] = Math.abs(w[i] - md); return 1.4826 * median(w);
    }
    /** numpy.percentile, method linear (the lerp numpy uses). */
    static double percentile(double[] a, double q) { double[] s = a.clone(); Arrays.sort(s); return pctSorted(s, q); }
    private static double pctSorted(double[] s, double q) {
        if (s.length == 0) return Double.NaN;
        double vi = (s.length - 1) * (q / 100.0); int lo = (int) Math.floor(vi); int hi = Math.min(s.length - 1, lo + 1); double g = vi - lo;
        double a = s[lo], b = s[hi], d = b - a; return g >= 0.5 ? b - d * (1 - g) : a + d * g;
    }
    static double[] movavg(double[] x, int w) {
        int n = x.length; double[] c = new double[n + 1]; for (int i = 0; i < n; i++) c[i + 1] = c[i] + x[i];
        double[] o = new double[n];
        for (int i = 0; i < n; i++) { int lo = Math.max(0, Math.min(n, i - w / 2)), hi = Math.max(0, Math.min(n, i + w / 2 + 1)); o[i] = (c[hi] - c[lo]) / (hi - lo); }
        return o;
    }
    private static double corr(double[] x, double[] y) {
        int n = x.length; double mx = 0, my = 0; for (int i = 0; i < n; i++) { mx += x[i]; my += y[i]; } mx /= n; my /= n;
        double sxy = 0, sxx = 0, syy = 0; for (int i = 0; i < n; i++) { double a = x[i] - mx, b = y[i] - my; sxy += a * b; sxx += a * a; syy += b * b; }
        double r = sxy / Math.sqrt(sxx * syy); return Math.max(-1, Math.min(1, r));
    }
    private static void sortK1(List<Group> l) { Collections.sort(l, new Comparator<Group>() { @Override public int compare(Group a, Group b) { return Integer.compare(a.k1, b.k1); } }); }
    static double[] toArr(List<Double> l) { double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }
    private static int[] toInt(List<Integer> l) { int[] a = new int[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }
}
