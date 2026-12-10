package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2; = MG_ladder 0.3): ONE meter convention with MG_ladder: every resistance is typed exactly as the meter shows
//   it; the OFFSET comes off every section AND off the jumper, the jumper floored at 0, an empty jumper = 0 (rungsR2). checkInputs refuses the analysis unless each
//   section is within 10 % of 47 / 56 / 220 ohm after the OFFSET (sections metered with the jumpers IN read about 0) and the jumper 0 to 5 ohm. The card prints
//   "polarity inverted" when the ON edges came out negative, and the 'Edges:' line adds MG_ladder 0.2's design-fit check (scheduled edges found, with the design's
//   sign, edges outside the schedule, else CHECK). No result changes.
// FILE VERSION 0.127.0 (9 Dec 2026): NEW. The R2 LADDER run of the Scale lab (one 7-minute reading, the cell-step schedule ON 1:00 3:00 5:00, OFF 2:00 4:00 6:00, R2 a chain
//   47 + 56 + 220 ohm with nested jumpers: J1 out at 2:12, J2 out at 4:12, so the three ON steps are rungs of 47, 103 and 323 ohm, about 11.8k, 25.8k and 80.7k counts at gain 120).
//   Pure-Java port of the Termux scorer MG_ladder.py 0.1 (routes study of 9 Dec) with the MG_cellscore 1.1 functions it uses (to_grid, find_edges, half_instant, fit_edge);
//   Java = Python on synthetic pulls (lab/ladder_check.py). No Android; nothing is applied to the app.
//   (1) edges found in the data (10 + 10 sample median jump over max(10,000, 10 x MAD), grouped within 0.6 s, persisting 0.05-0.25 s), the beats taken out with a narrow
//       edge exclusion (-30 / +40 ms), each edge's half-height instant, the free fit c + A exp(-t / ts) on 20 ms block medians (0.05-2.5 s, three robust passes);
//   (2) ts_ref = median ts of the edges below 50k counts; every edge refitted with ts_ref (robust, 3 passes), and the release of a +3 % step set AFTER the high-pass looked
//       for: a slope-blind jump statistic of the 500 Hz residual over 0.10-1.80 s (QRS +-130 ms masked), one hold H for every edge above 55k (scan -0.05..1.60 s at tx + H,
//       tx = ts_ref ln(|A| / 58k)), joint z = sum / sqrt(n); release when z >= 8 and the drop is 1-6 %: those edges refitted with +3 % until the release;
//   (3) per rung A (mean of the edges), K = 1000 V / A, gain excess e = A K_lin / (1000 V) - 1 against K_lin = the line through the rungs below 50k;
//   (4) the held-level test: the QRS size (projection on the median beat) on each ON plateau over the OFF plateaus either side - 1: a +3 % step set BEFORE the high-pass
//       (on the held input) raises the beats on the plateau, one set after it does not.
//   +3 % step verdict from the rungs above 55k: HELD (beats up > 1.5 % and > 2.5 se, no release), TRANSIENT (a release, beats not up), NO STEP (neither, gain excess
//   under 1.5 %), else UNDECIDED. V per rung = CELL x R2 / (R1 + R2), R2_k = sum of the metered sections up to k (each less the probe offset) + the jumper less the offset (floored at 0; rungs 1, 2).
//   Review of MG_ladder.py 0.1 while porting (findings, kept identical so that Java = Python): the persistence window y[e-125:e-25] wraps round in numpy for an edge in
//   the first 0.25 s (no edge can be there: the finder starts at sample 14 but no schedule edge is before 1:00); the polarity check (inv) is worked out but never used or
//   printed; ts_ref falls back to ALL edges (big ones too) when fewer than two lie below 50k; edge_fixed has no rail check of its own (clipped edges are already out).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class LadderFit {
    private LadderFit() {}

    static final String VERSION = "LadderFit 0.127.0 L2 (MG_ladder 0.3 + MG_cellscore 1.1)";
    static final char MODE = 'Z';
    static final int FS = 500;
    static final double RAIL = 126900, FIT_A = 0.05, FIT_B = 2.5, LOW = 50000.0, BIG = 55000.0, GS_D = 0.03, GS_THR = 58000.0, Z_JOINT = 8.0;
    static final int EX_PRE = 15, EX_POST = 20;
    /** (t s, sign, rung) of each scheduled edge; the rung of an OFF edge is the rung it switches off. L3: the jumpers come out at 2:12 and 4:12. */
    static final double[][] L3 = { { 60, 1, 0 }, { 120, -1, 0 }, { 180, 1, 1 }, { 240, -1, 1 }, { 300, 1, 2 }, { 360, -1, 2 } };
    static final double[][] L4 = { { 30, 1, 0 }, { 60, -1, 0 }, { 90, 1, 1 }, { 120, -1, 1 }, { 150, 1, 2 }, { 180, -1, 2 }, { 210, 1, 3 }, { 270, -1, 3 }, { 315, 1, 3 }, { 375, -1, 3 } };
    static final double[] PULL_AT = { 132, 252 };

    // ------------------------------------------------------------------ small numpy helpers
    static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    static double median(double[] a, int n) { if (n == 0) return Double.NaN; double[] s = Arrays.copyOf(a, n); Arrays.sort(s); return n % 2 == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]); }
    static double median(double[] a) { return median(a, a.length); }
    /** numpy nanmedian of y[lo:hi] (clamped). */
    static double nanmedian(double[] y, int lo, int hi) {
        lo = Math.max(0, lo); hi = Math.min(y.length, hi); if (hi <= lo) return Double.NaN; double[] w = new double[hi - lo]; int m = 0;
        for (int i = lo; i < hi; i++) if (!Double.isNaN(y[i])) w[m++] = y[i];
        return median(w, m);
    }
    /** numpy percentile (linear) of a[0..n). */
    static double percentile(double[] a, int n, double q) { if (n == 0) return Double.NaN; double[] s = Arrays.copyOf(a, n); Arrays.sort(s); double p = (n - 1) * q / 100.0; int i = (int) Math.floor(p); if (i >= n - 1) return s[n - 1]; return s[i] + (p - i) * (s[i + 1] - s[i]); }
    static double sign(double v) { return v > 0 ? 1 : v < 0 ? -1 : 0; }
    /** y with NaN filled by straight lines (np.interp; ends held). */
    static double[] interp(double[] y) {
        int n = y.length; double[] o = y.clone(); int first = -1, last = -1; for (int i = 0; i < n; i++) if (!Double.isNaN(y[i])) { if (first < 0) first = i; last = i; }
        if (first < 0) return o; for (int i = 0; i < first; i++) o[i] = y[first]; for (int i = last + 1; i < n; i++) o[i] = y[last];
        int p = first; for (int i = first + 1; i <= last; i++) if (!Double.isNaN(y[i])) { if (i - p > 1) for (int k = p + 1; k < i; k++) o[k] = y[p] + (y[i] - y[p]) * (k - p) / (double) (i - p); p = i; }
        return o;
    }

    // ------------------------------------------------------------------ MG_cellscore 1.1
    /** The 500 Hz grid of a pull: the app's CellStepFit.Pull (from the live R16 frames or the Full pull CSV). */
    static double[] grid(CellStepFit.Pull P) { return P.y.clone(); }

    static final class Edges { final List<int[]> e = new ArrayList<>(); double thr; }
    static Edges findEdges(double[] y) {
        int n = y.length; double[] J = new double[n]; double[] w = new double[10];
        for (int i = 14; i < n - 14; i++) {
            int m = 0; for (int k = 3; k < 13; k++) if (!Double.isNaN(y[i + k])) w[m++] = y[i + k]; double post = median(w, m);
            m = 0; for (int k = 3; k < 13; k++) if (!Double.isNaN(y[i - k])) w[m++] = y[i - k]; double pre = median(w, m);
            double d = post - pre; J[i] = Double.isNaN(d) ? 0 : d;
        }
        double mj = median(J); double[] ad = new double[n]; for (int i = 0; i < n; i++) ad[i] = Math.abs(J[i] - mj); double mad = median(ad) * 1.4826;
        Edges E = new Edges(); E.thr = Math.max(10000.0, 10 * mad);
        List<Integer> cand = new ArrayList<>(); for (int i = 0; i < n; i++) if (Math.abs(J[i]) > E.thr) cand.add(i);
        int k = 0;
        while (k < cand.size()) {
            int j = k; while (j + 1 < cand.size() && cand.get(j + 1) - cand.get(j) < (int) (0.6 * FS)) j++;
            int e = cand.get(k); for (int q = k; q <= j; q++) if (Math.abs(J[cand.get(q)]) > Math.abs(J[e])) e = cand.get(q);
            double a = nanmedian(y, e + 25, e + 125) - nanmedian(y, e - 125, e - 25);
            if (sign(a) == sign(J[e]) && Math.abs(a) > 0.35 * Math.abs(J[e]) && Math.abs(a) > 6000) E.e.add(new int[] { e, (int) sign(J[e]) });
            k = j + 1;
        }
        return E;
    }

    static double halfInstant(double[] y, int e, int sg) {
        int n = y.length, lo = Math.max(1, e - 12), hi = Math.min(n - 2, e + 12); int m = -1; double best = Double.NEGATIVE_INFINITY;
        for (int q = lo; q < hi; q++) { double d = y[q + 1] - y[q]; if (Double.isNaN(d)) continue; if (sg * d > best) { best = sg * d; m = q; } }
        if (m < 0) return e;
        double pre = nanmedian(y, Math.max(0, m - 12), m - 2), post = nanmedian(y, m + 3, m + 13), half = (pre + post) / 2.0;
        for (int q = Math.max(0, m - 4); q < Math.min(n - 1, m + 6); q++) { double a = y[q], b = y[q + 1]; if (Double.isNaN(a) || Double.isNaN(b)) continue; if ((a - half) * (b - half) <= 0 && a != b) return q + (half - a) / (b - a); }
        return m;
    }

    /** MG_cellscore.fit_edge: {A, ts, c, rms, nblk}; null when the window is short or off the record; CLIPPED when a block holds a rail sample. */
    static final double[] CLIPPED = new double[0];
    static double[] fitEdge(double[] y, double t0, int sg) {
        int i0 = (int) Math.ceil(t0 + FIT_A * FS), i1 = (int) Math.floor(t0 + FIT_B * FS);
        if (i1 >= y.length || i0 < 0) return null;
        int nb = (i1 - i0) / 10; if (nb < 20) return null;
        double[] yb = new double[nb], tb = new double[nb]; boolean[] ok = new boolean[nb]; double[] w10 = new double[10];
        for (int b = 0; b < nb; b++) { int m = 0; for (int k = 0; k < 10; k++) { double v = y[i0 + 10 * b + k]; if (!Double.isNaN(v)) { if (Math.abs(v) >= RAIL) return CLIPPED; w10[m++] = v; } } yb[b] = median(w10, m); tb[b] = (i0 + 10 * b + 4.5 - t0) / FS; ok[b] = !Double.isNaN(yb[b]); }
        double[] y0 = new double[nb]; for (int b = 0; b < nb; b++) y0[b] = ok[b] ? yb[b] : 0;
        boolean[] w = ok.clone(); double ts = Double.NaN; double[] beta = null, r = new double[nb];
        double[] grid = new double[160]; double l0 = Math.log(0.05), l1 = Math.log(5.0), st = (l1 - l0) / 159; for (int i = 0; i < 160; i++) grid[i] = Math.exp(i == 159 ? l1 : l0 + i * st);      // np.linspace
        for (int pass = 0; pass < 3; pass++) {
            int jb = 0; double fb = Double.POSITIVE_INFINITY; for (int i = 0; i < 160; i++) { double f = sse(tb, y0, w, grid[i]); if (f < fb) { fb = f; jb = i; } }
            double a = grid[Math.max(0, jb - 1)], b = grid[Math.min(159, jb + 1)], g = (Math.sqrt(5) - 1) / 2;
            double x1 = b - g * (b - a), x2 = a + g * (b - a), f1 = sse(tb, y0, w, x1), f2 = sse(tb, y0, w, x2);
            for (int it = 0; it < 40; it++) { if (f1 < f2) { b = x2; x2 = x1; f2 = f1; x1 = b - g * (b - a); f1 = sse(tb, y0, w, x1); } else { a = x1; x1 = x2; f1 = f2; x2 = a + g * (b - a); f2 = sse(tb, y0, w, x2); } }
            ts = (a + b) / 2; beta = ls2(tb, y0, w, ts);
            for (int i = 0; i < nb; i++) r[i] = y0[i] - (beta[0] + beta[1] * Math.exp(-tb[i] / ts));
            double[] ar = new double[nb]; int m = 0; for (int i = 0; i < nb; i++) if (ok[i]) ar[m++] = Math.abs(r[i]); double sc = median(ar, m) * 1.4826 + 1e-9;
            for (int i = 0; i < nb; i++) w[i] = ok[i] && Math.abs(r[i]) < 4 * sc;
        }
        double s2 = 0; int ws = 0; for (int i = 0; i < nb; i++) if (w[i]) { s2 += r[i] * r[i]; ws++; }
        return new double[] { beta[1], ts, beta[0], Math.sqrt(s2 / Math.max(1, ws)), ws };
    }
    /** Least squares of y on [1, exp(-t/ts)] over the rows with w (0/1 weights, as lstsq on the weighted rows): {c, A}; NaN when singular. */
    static double[] ls2(double[] t, double[] y, boolean[] w, double ts) {
        double n = 0, se = 0, see = 0, sy = 0, sey = 0; for (int i = 0; i < t.length; i++) if (w[i]) { double e = Math.exp(-t[i] / ts); n++; se += e; see += e * e; sy += y[i]; sey += e * y[i]; }
        double det = n * see - se * se; if (det == 0) return new double[] { Double.NaN, Double.NaN };
        return new double[] { (see * sy - se * sey) / det, (n * sey - se * sy) / det };
    }
    private static double sse(double[] t, double[] y, boolean[] w, double ts) {
        double[] b = ls2(t, y, w, ts); if (Double.isNaN(b[0])) return Double.POSITIVE_INFINITY; double s = 0;
        for (int i = 0; i < t.length; i++) if (w[i]) { double d = y[i] - (b[0] + b[1] * Math.exp(-t[i] / ts)); s += d * d; }
        return s;
    }

    // ------------------------------------------------------------------ MG_ladder 0.1
    /** {tb, yb, ok} of the 20 ms block medians from t0 + 0.05 s to t0 + 2.5 s; null when off the record. */
    static double[][] blocks(double[] ys, double t0) {
        int i0 = (int) Math.ceil(t0 + FIT_A * FS), i1 = (int) Math.floor(t0 + FIT_B * FS); if (i0 < 0 || i1 > ys.length) return null;
        int nb = (i1 - i0) / 10; double[] tb = new double[nb], yb = new double[nb], ok = new double[nb];
        for (int b = 0; b < nb; b++) { yb[b] = nanmedian(ys, i0 + 10 * b, i0 + 10 * b + 10); tb[b] = (i0 + 10 * b + 4.5 - t0) / FS; ok[b] = Double.isNaN(yb[b]) ? 0 : 1; }
        return new double[][] { tb, yb, ok };
    }
    /** fit_rob: least squares on [1, x], blocks beyond 4 x the robust residual scale (+1) dropped, three passes, then a last fit. {c, A}. */
    static double[] fitRob(double[] x, double[] y, double[] ok) {
        int n = x.length; boolean[] w = new boolean[n]; for (int i = 0; i < n; i++) w[i] = ok[i] > 0;
        double[] b = null;
        for (int it = 0; it < 3; it++) {
            b = lin(x, y, w); double[] ar = new double[n]; int m = 0; double[] r = new double[n];
            for (int i = 0; i < n; i++) { r[i] = y[i] - (b[0] + b[1] * x[i]); if (w[i]) ar[m++] = Math.abs(r[i]); }
            double sc = 1.4826 * median(ar, m) + 1.0; for (int i = 0; i < n; i++) w[i] = ok[i] > 0 && Math.abs(r[i]) < 4 * sc;
        }
        return lin(x, y, w);
    }
    private static double[] lin(double[] x, double[] y, boolean[] w) {
        double n = 0, sx = 0, sxx = 0, sy = 0, sxy = 0; for (int i = 0; i < x.length; i++) if (w[i]) { n++; sx += x[i]; sxx += x[i] * x[i]; sy += y[i]; sxy += x[i] * y[i]; }
        double det = n * sxx - sx * sx; if (det == 0) return new double[] { Double.NaN, Double.NaN };
        return new double[] { (sxx * sy - sx * sxy) / det, (n * sxy - sx * sy) / det };
    }

    /** One fixed-ts edge fit with the release probe (edge_fixed). */
    static final class Fx { double A0, c0, z, g = Double.NaN, tRel = Double.NaN, ARel = Double.NaN, J = Double.NaN, gJump = Double.NaN; double[] tj, zt, Jt; }
    static Fx edgeFixed(double[] ys, double t0, double ts, int[] qrs) {
        double[][] B = blocks(ys, t0); if (B == null || B[0].length < 40) return null;
        double[] tb = B[0], yb = B[1], ok = B[2]; int nb = tb.length; double[] y = new double[nb], E = new double[nb];
        for (int i = 0; i < nb; i++) { y[i] = ok[i] > 0 ? yb[i] : 0; E[i] = Math.exp(-tb[i] / ts); }
        double[] b0 = fitRob(E, y, ok); Fx o = new Fx(); o.A0 = b0[1]; o.c0 = b0[0]; o.z = 0;
        int a = (int) Math.ceil(t0 + FIT_A * FS), b = (int) Math.floor(t0 + FIT_B * FS), h = 25, L = b - a;
        double[] res = new double[L]; for (int i = 0; i < L; i++) res[i] = ys[a + i] - (b0[0] + b0[1] * Math.exp(-((a + i) - t0) / (ts * FS)));
        double md = nanmedian(res, 0, L); for (int i = 0; i < L; i++) { res[i] = res[i] - md; if (Double.isNaN(res[i])) res[i] = 0; }
        double[] cs = new double[L + 1]; for (int i = 0; i < L; i++) cs[i + 1] = cs[i] + res[i];
        int nj = L - 4 * h; if (nj <= 0) return o;
        double[] J = new double[nj], tj = new double[nj]; boolean[] m = new boolean[nj]; int cnt = 0; double sA = sign(b0[1]);
        for (int q = 0; q < nj; q++) {
            int j = q + 2 * h; double mLL = (cs[j - h] - cs[j - 2 * h]) / h, mL = (cs[j] - cs[j - h]) / h, mR = (cs[j + h] - cs[j]) / h, mRR = (cs[j + 2 * h] - cs[j + h]) / h;
            J[q] = -sA * ((mR - mL) - 0.5 * ((mRR - mR) + (mL - mLL))); tj[q] = (a + j - t0) / FS; m[q] = tj[q] >= 0.10 && tj[q] <= 1.80;
            if (m[q]) for (int p : qrs) if (Math.abs((a + j) - p) <= 2 * h + 15) { m[q] = false; break; }
            if (m[q]) cnt++;
        }
        if (cnt < 50) return o;
        double[] Jm = new double[cnt]; int[] at = new int[cnt]; int c = 0; for (int q = 0; q < nj; q++) if (m[q]) { Jm[c] = J[q]; at[c++] = q; }
        double mj = median(Jm); double[] ad = new double[cnt]; for (int i = 0; i < cnt; i++) ad[i] = Math.abs(Jm[i] - mj); double sd = 1.4826 * median(ad) + 1e-9;
        int ib = 0; for (int i = 1; i < cnt; i++) if (Jm[i] > Jm[ib]) ib = i;
        int jb = at[ib]; double tr = tj[jb];
        o.z = Jm[ib] / sd; o.tj = tj; o.Jt = J; o.zt = new double[nj]; for (int q = 0; q < nj; q++) o.zt[q] = m[q] ? J[q] / sd : Double.NaN;
        double[] X = new double[nb]; for (int i = 0; i < nb; i++) X[i] = E[i] * (1.0 + GS_D * (tb[i] < tr ? 1 : 0));
        double[] b2 = fitRob(X, y, ok);
        o.tRel = tr; o.J = Jm[ib]; o.g = GS_D; o.ARel = b2[1]; o.gJump = Jm[ib] / (Math.abs(b0[1]) * Math.exp(-tr / ts));
        return o;
    }

    /** QRS peaks of yi (find_peaks): |yi - its 21-sample moving average| over half its 99.5th percentile outside the excluded samples, 0.4 s apart. */
    static int[] findPeaks(double[] yi, boolean[] excl) {
        int n = yi.length; double[] a = new double[n]; final double w = 1.0 / 21;
        for (int i = 0; i < n; i++) { int lo = Math.max(0, i - 10), hi = Math.min(n, i + 11); double s = 0; for (int k = lo; k < hi; k++) s += yi[k] * w; a[i] = excl[i] ? 0 : Math.abs(yi[i] - s); }      // np.convolve(yi, ones(21) / 21, "same"), term by term
        double[] ne = new double[n]; int m = 0; for (int i = 0; i < n; i++) if (!excl[i]) ne[m++] = a[i];
        double thr = 0.5 * percentile(ne, m, 99.5);
        List<Integer> pk = new ArrayList<>(); int i = 0;
        while (i < n) {
            if (a[i] > thr) { int j = Math.min(n, i + (int) (0.1 * FS)); int mm = i; for (int k = i + 1; k < j; k++) if (a[k] > a[mm]) mm = k; if (pk.isEmpty() || mm - pk.get(pk.size() - 1) > (int) (0.4 * FS)) pk.add(mm); i = mm + (int) (0.3 * FS); }
            else i++;
        }
        int[] o = new int[pk.size()]; for (int k = 0; k < o.length; k++) o[k] = pk.get(k); return o;
    }
    private static boolean[] exclude(int n, List<int[]> edges) { boolean[] x = new boolean[n]; for (int[] e : edges) for (int i = Math.max(0, e[0] - EX_PRE); i < Math.min(n, e[0] + EX_POST); i++) x[i] = true; return x; }

    /** subtract_beats2: the median beat (-0.3..+0.6 s) of beats away from the edges, subtracted at every QRS found. out[0] = the result (y's NaN kept), peaks in pk[0]. */
    static double[] subtractBeats(double[] y, List<int[]> edges, int[][] pkOut) {
        int n = y.length; double[] yi = interp(y); int[] pk = findPeaks(yi, exclude(n, edges)); pkOut[0] = pk;
        int pre = (int) (0.3 * FS), post = (int) (0.6 * FS); List<double[]> away = new ArrayList<>();
        for (int p : pk) {
            if (p - pre < 0 || p + post >= n) continue; boolean near = false; for (int[] e : edges) if (e[0] - (int) (0.6 * FS) <= p && p <= e[0] + (int) (3.0 * FS)) { near = true; break; } if (near) continue;
            double[] sg = Arrays.copyOfRange(yi, p - pre, p + post); double md = median(Arrays.copyOf(sg, 40)); for (int k = 0; k < sg.length; k++) sg[k] -= md; away.add(sg);
        }
        if (away.size() < 8) return y.clone();
        int L = pre + post; double[] T = new double[L], col = new double[away.size()];
        for (int k = 0; k < L; k++) { for (int j = 0; j < col.length; j++) col[j] = away.get(j)[k]; T[k] = median(col); }
        double mt = median(Arrays.copyOf(T, 40)); for (int k = 0; k < L; k++) T[k] -= mt;
        double[] out = y.clone();
        for (int p : pk) { int lo = p - pre, hi = p + post; if (lo >= 0 && hi <= n) for (int k = lo; k < hi; k++) out[k] -= T[k - lo]; }
        return out;
    }

    /** beat_scales: per beat the QRS (-0.1..+0.1 s, line through the end means off) projected on the median of the beats 3 s or more after (and 0.5 s or more before) any edge. */
    static final class Scales { int[] pos; double[] sc; boolean[] far; }
    static Scales beatScales(double[] y, int[] edgeIdx) {
        double[] yi = interp(y); int n = yi.length; List<int[]> el = new ArrayList<>(); for (int e : edgeIdx) el.add(new int[] { e, 0 });
        int[] pk = findPeaks(yi, exclude(n, el)); int h = (int) (0.1 * FS);
        List<double[]> segs = new ArrayList<>(); List<Integer> pos = new ArrayList<>();
        for (int p : pk) {
            if (p - h < 0 || p + h >= n) continue; double[] s = Arrays.copyOfRange(yi, p - h, p + h); double a = 0, b = 0; for (int k = 0; k < 10; k++) { a += s[k]; b += s[2 * h - 10 + k]; } a /= 10; b /= 10;
            for (int k = 0; k < 2 * h; k++) s[k] -= a + (b - a) * k / (2.0 * h - 1); segs.add(s); pos.add(p);
        }
        Scales S = new Scales(); int m = segs.size(); S.pos = new int[m]; S.sc = new double[m]; S.far = new boolean[m];
        int nf = 0; for (int i = 0; i < m; i++) { int p = pos.get(i); S.pos[i] = p; boolean f = true; for (int e : edgeIdx) if ((0 <= p - e && p - e < 3 * FS) || (0 <= e - p && e - p < 0.5 * FS)) { f = false; break; } S.far[i] = f; if (f) nf++; }
        double[] T = new double[2 * h], col = new double[nf];
        for (int k = 0; k < 2 * h; k++) { int c = 0; for (int i = 0; i < m; i++) if (S.far[i]) col[c++] = segs.get(i)[k]; T[k] = median(col, c); }
        double tt = 0; for (double v : T) tt += v * v;
        for (int i = 0; i < m; i++) { double d = 0; double[] s = segs.get(i); for (int k = 0; k < 2 * h; k++) d += s[k] * T[k]; S.sc[i] = d / tt; }
        return S;
    }
    /** {median, se, n} of the beat scales on [lo, hi) (far beats; outliers beyond 5 MAD dropped). */
    static double[] plateauRatio(Scales S, int lo, int hi) {
        double[] v = new double[S.pos.length]; int m = 0; for (int i = 0; i < S.pos.length; i++) if (S.far[i] && S.pos[i] >= lo && S.pos[i] < hi) v[m++] = S.sc[i];
        if (m < 5) return new double[] { Double.NaN, Double.NaN, m };
        double med = median(v, m); double[] ad = new double[m]; for (int i = 0; i < m; i++) ad[i] = Math.abs(v[i] - med); double mad = 1.4826 * median(ad, m);
        double[] k = new double[m]; int c = 0; for (int i = 0; i < m; i++) if (Math.abs(v[i] - med) <= 5 * mad + 1e-9) k[c++] = v[i];
        double mean = 0; for (int i = 0; i < c; i++) mean += k[i]; mean /= c; double var = 0; for (int i = 0; i < c; i++) var += (k[i] - mean) * (k[i] - mean); var /= c;
        return new double[] { median(k, c), 1.2533 * Math.sqrt(var) / Math.sqrt(c), c };
    }

    // ------------------------------------------------------------------ the run
    static final class Row { int i, sign, slot = -1, rung = -1; double t, th, A = Double.NaN, ts = Double.NaN; String status = "clean", lab = ""; Fx fx; boolean big, rel; double Ause = Double.NaN, ARel = Double.NaN, tRel = Double.NaN; }
    static final class Rung { int n, nbig, rel; double A = Double.NaN, V, K = Double.NaN, Afree = Double.NaN, e = Double.NaN, se = Double.NaN, beat = Double.NaN, beatSe = Double.NaN, nbOn, nbOff; boolean low, hasBeat; double R2 = Double.NaN; }
    static final class Res {
        final List<Row> rows = new ArrayList<>(); Rung[] R; double tsRef = Double.NaN, sigA = Double.NaN, Klin = Double.NaN, seLin = Double.NaN, Z = Double.NaN, H = Double.NaN, g = Double.NaN; int nJoint, nBeats;
        String verdict = "no rung above 55k counts", verdictWord = "NO RUNG ABOVE 55K"; boolean inv; double thr;
        /** design fit (MG_ladder 0.2): scheduled edges, those found, those with the design's sign (polarity either way), edges outside the schedule */
        int nDesign, nSlot, nSign, nExtra;
        boolean fits() { return nSlot == nDesign && nSign == nSlot && nExtra == 0; }
    }

    /** y = the 500 Hz grid (NaN = no sample); rungV = step V (mV) per rung; design = L3 or L4. */
    static Res analyse(double[] y, double[] rungV, double[][] design) {
        Res out = new Res(); int n = y.length;
        Edges E = findEdges(y); out.thr = E.thr; int[][] pkh = new int[1][]; double[] ys = subtractBeats(y, E.e, pkh); int[] qpk = pkh[0]; out.nBeats = qpk.length;
        for (int[] e : E.e) {
            Row r = new Row(); r.i = e[0]; r.sign = e[1]; r.th = halfInstant(ys, e[0], e[1]); r.t = r.th / FS;
            boolean clip = false; for (int k = Math.max(0, e[0] - 12); k < Math.min(n, e[0] + 50); k++) if (!Double.isNaN(y[k]) && Math.abs(y[k]) >= RAIL) clip = true;
            double[] f = fitEdge(ys, r.th, e[1]);
            if (clip || f == CLIPPED) r.status = "clipped"; else if (f == null) r.status = "short";
            else { r.A = f[0]; r.ts = f[1]; if (!(0.05 < f[1] && f[1] < 5.0) || sign(f[0]) != e[1]) r.status = "bad fit"; }
            out.rows.add(r);
        }
        int nd = design.length; double sp = Double.MAX_VALUE; for (int j = 1; j < nd; j++) sp = Math.min(sp, design[j][0] - design[j - 1][0]); double tol = 0.4 * sp;
        int[] slot = new int[nd]; Arrays.fill(slot, -1);
        for (int i = 0; i < out.rows.size(); i++) {
            Row r = out.rows.get(i); int j = 0; double dj = Double.MAX_VALUE; for (int q = 0; q < nd; q++) { double d = Math.abs(r.t - design[q][0]); if (d < dj) { dj = d; j = q; } }
            if (dj <= tol && (slot[j] < 0 || dj < Math.abs(out.rows.get(slot[j]).t - design[j][0]))) slot[j] = i;
        }
        int agree = 0, slotted = 0; for (int j = 0; j < nd; j++) if (slot[j] >= 0) { slotted++; if (out.rows.get(slot[j]).sign == (int) design[j][1]) agree++; } out.inv = agree < slotted - agree;
        for (int j = 0; j < nd; j++) if (slot[j] >= 0) { Row r = out.rows.get(slot[j]); r.slot = j; r.rung = (int) design[j][2]; r.lab = design[j][1] > 0 ? "ON" : "OFF"; }
        out.nDesign = nd; out.nSlot = slotted; out.nSign = out.inv ? slotted - agree : agree; for (Row r : out.rows) if (r.slot < 0) out.nExtra++;
        List<Row> used = new ArrayList<>(); for (Row r : out.rows) if (r.slot >= 0 && "clean".equals(r.status)) used.add(r);
        List<Double> lowts = new ArrayList<>(); for (Row r : used) if (Math.abs(r.A) < LOW) lowts.add(r.ts);
        if (lowts.size() >= 2) out.tsRef = median(toArr(lowts)); else if (!used.isEmpty()) { double[] a = new double[used.size()]; for (int i = 0; i < a.length; i++) a[i] = used.get(i).ts; out.tsRef = median(a); }
        int[] eidx = new int[out.rows.size()]; for (int i = 0; i < eidx.length; i++) eidx[i] = out.rows.get(i).i;
        Scales SC = beatScales(y, eidx);
        for (Row r : used) { Fx fx = edgeFixed(ys, r.th, out.tsRef, qpk); if (fx == null) { r.status = "short"; continue; } r.fx = fx; r.big = Math.abs(fx.A0) > BIG; r.rel = false; r.Ause = Math.abs(fx.A0); }
        List<Row> u2 = new ArrayList<>(); for (Row r : used) if ("clean".equals(r.status)) u2.add(r); used = u2;
        int nR = rungV.length;
        // the joint release of the +3 % step
        List<Row> bigs = new ArrayList<>(); for (Row r : used) if (r.big && r.fx.tj != null) bigs.add(r);
        out.nJoint = bigs.size();
        if (!bigs.isEmpty()) {
            int nh = (int) Math.ceil((1.601 - (-0.05)) / 0.002); double[] Hs = new double[nh], Zs = new double[nh], Ns = new double[nh]; for (int k = 0; k < nh; k++) Hs[k] = -0.05 + k * 0.002;
            for (Row r : bigs) { double tx = out.tsRef * Math.log(Math.abs(r.fx.A0) / GS_THR); for (int k = 0; k < nh; k++) { long ix = (long) Math.rint((tx + Hs[k] - r.fx.tj[0]) * FS); if (ix >= 0 && ix < r.fx.tj.length) { double z = r.fx.zt[(int) ix]; if (fin(z)) { Zs[k] += z; Ns[k]++; } } } }
            int ib = 0; double zb = Double.NEGATIVE_INFINITY; for (int k = 0; k < nh; k++) { double z = Ns[k] > 0 ? Zs[k] / Math.sqrt(Math.max(Ns[k], 1)) : Double.NEGATIVE_INFINITY; if (z > zb) { zb = z; ib = k; } }
            out.Z = zb; out.H = Hs[ib]; List<Double> gs = new ArrayList<>();
            for (Row r : bigs) { double tx = out.tsRef * Math.log(Math.abs(r.fx.A0) / GS_THR); long i = (long) Math.rint((tx + out.H - r.fx.tj[0]) * FS); if (i >= 0 && i < r.fx.tj.length) gs.add(r.fx.Jt[(int) i] / (Math.abs(r.fx.A0) * Math.exp(-(tx + out.H) / out.tsRef))); }
            out.g = gs.isEmpty() ? Double.NaN : median(toArr(gs));
            if (released(out.Z, out.g)) for (Row r : bigs) {
                double tx = out.tsRef * Math.log(Math.abs(r.fx.A0) / GS_THR), tr = tx + out.H; double[][] B = blocks(ys, r.th); double[] tb = B[0], yb = B[1], ok = B[2], X = new double[tb.length], yy = new double[tb.length];
                for (int i = 0; i < tb.length; i++) { X[i] = Math.exp(-tb[i] / out.tsRef) * (1.0 + GS_D * (tb[i] < tr ? 1 : 0)); yy[i] = ok[i] > 0 ? yb[i] : 0; }
                double[] b2 = fitRob(X, yy, ok); r.rel = true; r.ARel = b2[1]; r.tRel = tr; r.Ause = Math.abs(r.ARel);
            }
        }
        // the rungs
        out.R = new Rung[nR];
        for (int k = 0; k < nR; k++) {
            Rung G = new Rung(); out.R[k] = G; G.V = rungV[k]; List<Row> ek = new ArrayList<>(); for (Row r : used) if (r.rung == k) ek.add(r);
            G.n = ek.size(); if (G.n == 0) continue;
            double s = 0; double[] af = new double[G.n]; for (int i = 0; i < G.n; i++) { Row r = ek.get(i); s += r.Ause; af[i] = Math.abs(r.A); if (r.rel) G.rel++; if (r.big) G.nbig++; }
            G.A = s / G.n; G.K = 1000.0 * G.V / G.A; G.low = G.A < LOW; G.Afree = median(af);
        }
        double num = 0, den = 0;
        for (int k = 0; k < nR; k++) { Rung G = out.R[k]; if (G.n >= 2 && G.low) { for (Row r : used) if (r.rung == k) num += (r.Ause - G.A) * (r.Ause - G.A); den += G.n - 1; } }
        out.sigA = den > 0 ? Math.sqrt(num / den) : Double.NaN;
        double a1 = 0, a2 = 0, a3 = 0; boolean anyLow = false; for (Rung G : out.R) if (G.n > 0 && G.low) { anyLow = true; a1 += G.n * G.V * G.V; a2 += G.n * G.V * G.A; a3 += G.n * G.A * G.A; }
        if (anyLow) { out.Klin = 1000.0 * a1 / a2; out.seLin = out.sigA / Math.sqrt(a3); }
        for (int k = 0; k < nR; k++) {
            Rung G = out.R[k]; if (G.n == 0) continue; G.e = G.A * out.Klin / (1000.0 * G.V) - 1;
            double own = 0; if (G.n >= 3) { double q = 0; for (Row r : used) if (r.rung == k) q += (r.Ause - G.A) * (r.Ause - G.A); own = Math.sqrt(q / (G.n - 1)); }
            double mx = Double.isNaN(out.sigA) ? Double.NaN : Math.max(out.sigA, own); G.se = Math.sqrt(mx * mx / (G.A * G.A) / G.n + out.seLin * out.seLin);
        }
        // the held-level test
        double[] tE = new double[nd]; for (int j = 0; j < nd; j++) tE[j] = slot[j] >= 0 ? out.rows.get(slot[j]).t : design[j][0];
        double ns = n / (double) FS; int[][] plats = new int[nd][4];      // {on, rung, lo, hi}
        for (int j = 0; j < nd; j++) { double a = tE[j], b = j + 1 < nd ? tE[j + 1] : ns; plats[j] = new int[] { design[j][1] > 0 ? 1 : 0, (int) design[j][2], (int) (a * FS), (int) (b * FS) }; }
        int[] firstOff = { 0, -1, 0, (int) (tE[0] * FS) };
        for (int k = 0; k < nR; k++) {
            List<double[]> sOn = new ArrayList<>(); Set<String> seen = new HashSet<>(); List<int[]> offs = new ArrayList<>(); boolean anyOn = false;
            for (int j = 0; j < nd; j++) if (plats[j][0] == 1 && plats[j][1] == k) {
                anyOn = true; sOn.add(plateauRatio(SC, plats[j][2], plats[j][3]));
                int[] prev = j > 0 ? plats[j - 1] : firstOff, nxt = j + 1 < nd ? plats[j + 1] : null;
                for (int[] o : new int[][] { prev, nxt }) if (o != null && o[0] == 0 && seen.add(o[0] + ":" + o[1] + ":" + o[2] + ":" + o[3])) offs.add(o);
            }
            if (!anyOn) continue;
            if (design[0][1] > 0 && (int) design[0][2] == k && seen.add(firstOff[0] + ":" + firstOff[1] + ":" + firstOff[2] + ":" + firstOff[3])) offs.add(firstOff);
            double won = 0, woff = 0, an = 0, bn = 0, sa = 0, sb = 0;
            for (double[] v : sOn) if (v[0] == v[0]) { won += v[2]; an += v[0] * v[2]; sa += (v[1] * v[2]) * (v[1] * v[2]); }
            for (int[] o : offs) { double[] v = plateauRatio(SC, o[2], o[3]); if (v[0] == v[0]) { woff += v[2]; bn += v[0] * v[2]; sb += (v[1] * v[2]) * (v[1] * v[2]); } }
            if (won > 0 && woff > 0) { double a = an / won, b = bn / woff, sea = Math.sqrt(sa) / won, seb = Math.sqrt(sb) / woff; Rung G = out.R[k]; G.hasBeat = true; G.beat = a / b - 1; G.beatSe = Math.sqrt((sea / a) * (sea / a) + (seb / b) * (seb / b)); G.nbOn = won; G.nbOff = woff; }
        }
        // the verdict on the +3 % step
        List<Integer> bigk = new ArrayList<>(); for (int k = 0; k < nR; k++) if (out.R[k].n > 0 && out.R[k].A > BIG) bigk.add(k);
        if (!bigk.isEmpty()) {
            boolean rel = released(out.Z, out.g);
            double sw = 0, sbw = 0; for (int k : bigk) if (out.R[k].hasBeat) { double w = 1 / (out.R[k].beatSe * out.R[k].beatSe); sw += w; sbw += out.R[k].beat * w; }
            double bm = sw > 0 ? sbw / sw : Double.NaN, bs = sw > 0 ? 1 / Math.sqrt(sw) : Double.NaN, em = 0; for (int k : bigk) em += out.R[k].e; em /= bigk.size();
            boolean held = held(bm, bs);
            String rs = String.format(Locale.US, "joint release z %.1f at hold %.2f s, drop %+.1f %% (%d edges)", out.Z, out.H, 100 * out.g, out.nJoint);
            if (held && !rel) { out.verdictWord = "HELD"; out.verdict = String.format(Locale.US, "HELD LEVEL (before the high-pass): beats on the plateau %+.1f %% (se %.1f), rung gain excess %+.1f %%; %s", 100 * bm, 100 * bs, 100 * em, rs); }
            else if (rel && !held) { out.verdictWord = "TRANSIENT"; out.verdict = String.format(Locale.US, "TRANSIENT ONLY (after the high-pass): %s; beats on the plateau %+.1f %% (se %.1f)", rs, 100 * bm, 100 * bs); }
            else if (!held && !rel && Math.abs(em) < 0.015) { out.verdictWord = "NO STEP"; out.verdict = String.format(Locale.US, "NO STEP SEEN at this level: beats %+.1f %% (se %.1f), gain excess %+.1f %%; %s", 100 * bm, 100 * bs, 100 * em, rs); }
            else { out.verdictWord = "UNDECIDED"; out.verdict = String.format(Locale.US, "UNDECIDED: beats %+.1f %% (se %.1f), gain excess %+.1f %%; %s", 100 * bm, 100 * bs, 100 * em, rs); }
        }
        return out;
    }
    /** The joint release of a +3 % step after the high-pass: z >= Z_JOINT (8) and a drop of 1-6 %. */
    static boolean released(double z, double g) { return z >= Z_JOINT && g >= 0.01 && g <= 0.06; }
    /** HELD (step before the high-pass): the beats on the plateau up more than 1.5 % AND more than 2.5 se. */
    static boolean held(double bm, double bs) { return bm == bm && bm > 0.015 && bm > 2.5 * bs; }
    static double[] toArr(List<Double> l) { double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }

    // ------------------------------------------------------------------ the run's cue
    static final long PLAN_MS = 425_000L;
    static final int[] CUE_AT = { 60, 120, 132, 180, 240, 252, 300, 360, 420 };
    static final String[] CUE_WHAT = { "switch ON", "switch OFF", "PULL JUMPER J1 (rung 2: 103 ohm)", "switch ON", "switch OFF", "PULL JUMPER J2 (rung 3: 323 ohm)", "switch ON", "switch OFF", "STOP" };
    /** The cue line at s seconds into the reading: the next action and its time; NOW for 3 s at each action. */
    static String cue(int s) {
        for (int i = 0; i < CUE_AT.length; i++) if (s >= CUE_AT[i] && s < CUE_AT[i] + 3) return CUE_WHAT[i].toUpperCase(Locale.UK) + " NOW  \u00b7  " + clock(s) + "  \u00b7  then hands off";
        String next = "the end"; int nt = (int) (PLAN_MS / 1000); for (int i = 0; i < CUE_AT.length; i++) if (s < CUE_AT[i]) { next = CUE_WHAT[i]; nt = CUE_AT[i]; break; }
        return clock(s) + "  \u00b7  next: " + next + " at " + clock(nt) + "  \u00b7  keep still, no meter now";
    }
    private static String clock(int s) { return (s / 60) + ":" + String.format(Locale.UK, "%02d", s % 60); }

    // ------------------------------------------------------------------ inputs, card, notes
    /** The chain's sections (ohm) the ladder form checks against (L3: 47 + 56 + 220). */
    static final double[] NOM = { 47.0, 56.0, 220.0 };
    static final double SEC_TOL = 0.10, JUMPER_MAX = 5.0;
    /** The jumper as used: the meter's number less the OFFSET, floored at 0 (NaN or empty = 0). */
    static double jumperOhm(double jumperRead, double off) { return fin(jumperRead) ? Math.max(0.0, jumperRead - (fin(off) ? off : 0.0)) : 0.0; }
    /** R2 per rung (ohm), every number as the meter showed it: R2_k = sum_{i <= k} (sec_i - off) + (jumper - off, floored at 0, for every rung but the last). */
    static double[] rungsR2(double[] sections, double off, double jumper) {
        double[] r = new double[sections.length]; double s = 0, j = jumperOhm(jumper, off); for (int k = 0; k < sections.length; k++) { s += sections[k] - off; r[k] = s + (k + 1 < sections.length ? j : 0.0); } return r;
    }
    /** V (mV) = CELL x R2 / (R1 + R2) per rung. */
    static double[] rungsV(double cellMv, double r1, double[] r2) { double[] v = new double[r2.length]; for (int k = 0; k < r2.length; k++) v[k] = cellMv * r2[k] / (r1 + r2[k]); return v; }
    /** null when usable, else the reason (plain words): CELL and R1 in their units; each of the three sections within 10 % of 47 / 56 / 220 ohm after the OFFSET
     *  (metered with the jumpers OUT); the jumper (as shown) 0 or more and under 5 ohm after the OFFSET. jumper NaN = empty = 0. */
    static String checkInputs(double cellMv, double r1, double[] sections, double off, double jumper) {
        if (!fin(cellMv) || !fin(r1) || !fin(off)) return "Type CELL, R1 and the probe OFFSET.";
        for (double s : sections) if (!fin(s)) return "Type the three chain sections (ohm), as the meter shows them.";
        if (!(cellMv >= 100 && cellMv <= 5000) || r1 < 1000) return "CELL is in mV (about 1599, 2000m range) and R1 in ohm (about 100300, or the 100.3 the 200k range shows): check the units.";
        if (!(off >= 0 && off < 5)) return "The OFFSET is the 200 range with the probes touching: a fraction of an ohm.";
        for (int k = 0; k < sections.length && k < NOM.length; k++) {
            double d = sections[k] - off;
            if (Math.abs(d / NOM[k] - 1) > SEC_TOL) return String.format(Locale.UK, "Section %d reads %s ohm (%s after the OFFSET): it should be within 10 %% of %.0f ohm. Meter each section with the jumpers OUT, before you put them in (220 on the 2000 range).", k + 1, f(sections[k], 1), f(d, 1), NOM[k]);
        }
        if (fin(jumper) && jumper < 0) return "The jumper reads below 0: type it as the meter shows it, or leave it empty.";
        if (jumperOhm(jumper, off) >= JUMPER_MAX) return String.format(Locale.UK, "The jumper reads %s ohm (%s after the OFFSET): a jumper is under 5 ohm. Meter one jumper on its own on the 200 range, or leave it empty.", f(jumper, 2), f(jumperOhm(jumper, off), 2));
        return null;
    }

    static String f(double v, int d) { return fin(v) ? String.format(Locale.US, "%." + d + "f", v) : "n/a"; }
    static String mmss(double t) { int m = (int) Math.floor(t / 60); double s = t - 60 * m; return m + ":" + (s < 10 ? "0" : "") + String.format(Locale.US, "%.1f", s); }

    static List<String> card(Res r, double[] r2, double cellMv, double r1) {
        List<String> c = new ArrayList<>();
        StringBuilder in = new StringBuilder("R2 ladder: rungs "); for (int k = 0; k < r2.length; k++) in.append(k > 0 ? ", " : "").append(f(r2[k], 2)).append(" ohm (V ").append(f(r.R[k].V, 4)).append(" mV)");
        c.add(in.append(String.format(Locale.UK, "; cell %.1f mV, R1 %.0f ohm.", cellMv, r1)).toString());
        int nOn = 0, nOff = 0, nClip = 0; for (Row x : r.rows) { if (x.slot >= 0 && "clean".equals(x.status)) { if ("ON".equals(x.lab)) nOn++; else nOff++; } if ("clipped".equals(x.status)) nClip++; }
        c.add(String.format(Locale.UK, "Edges: %d found, %d clean in the schedule (ON %d, OFF %d), %d clipped. Pole of the small edges (ts_ref): %s s. %s", r.rows.size(), nOn + nOff, nOn, nOff, nClip, f(r.tsRef, 4), designFit(r)));
        StringBuilder e = new StringBuilder("Each edge (time, rung, height with ts_ref, free ts):");
        for (Row x : r.rows) {
            e.append('\n').append(mmss(x.t)).append("  ");
            if (x.slot < 0) { e.append("not in the schedule (").append(x.status).append(')'); continue; }
            e.append("rung ").append(x.rung + 1).append(' ').append(x.lab).append("  ");
            if (!"clean".equals(x.status) || x.fx == null) { e.append(x.status); continue; }
            e.append(String.format(Locale.UK, "%,.0f counts  ts %.3f s", x.Ause, x.ts)).append(x.rel ? String.format(Locale.UK, "  (release at %.2f s)", x.tRel) : "");
        }
        c.add(e.toString());
        for (int k = 0; k < r.R.length; k++) {
            Rung G = r.R[k];
            if (G.n == 0) { c.add("Rung " + (k + 1) + ": no clean edge."); continue; }
            c.add(String.format(Locale.UK, "Rung %d (%s ohm): %,.0f counts from %d edge%s, K %s µV per count, against the line through the rungs under 50k %s %% (se %s)%s%s.", k + 1, f(r2[k], 1), G.A, G.n, G.n == 1 ? "" : "s", f(G.K, 5),
                fin(G.e) ? String.format(Locale.US, "%+.2f", 100 * G.e) : "n/a", f(100 * G.se, 2), G.low ? "" : " [above 50k]", G.hasBeat ? String.format(Locale.UK, "; beats ON / OFF %+.2f %% (se %.2f)", 100 * G.beat, 100 * G.beatSe) : ""));
        }
        if (fin(r.Klin)) c.add(String.format(Locale.UK, "K from the rungs under 50k: %.5f µV per count (±%.2f %% from the edge scatter; the meter's own scale adds to it). Gain 120 is K %.5f, gain 160 is %.5f. Ladder ratios: %s.", r.Klin, 100 * r.seLin, CellStepFit.K120, CellStepFit.K160, ratios(r)));
        c.add("+3 % STEP: " + r.verdict + ".");
        c.add("A ladder reading is stored under its own run code and ladder_* notes: it is not taken as a cell-step reading. Nothing is applied to the app.");
        return c;
    }
    /** MG_ladder 0.2's design-fit line, in the same words; the CHECK reason without the script's --design. */
    static String designFit(Res r) {
        return String.format(Locale.UK, "Design fit: %d of %d scheduled edges found, %d with the design's sign%s; %d edge%s outside the schedule%s.", r.nSlot, r.nDesign, r.nSign, r.inv ? " (polarity inverted: ON edges negative)" : "", r.nExtra, r.nExtra == 1 ? "" : "s",
            r.fits() ? "" : "  CHECK: the reading does not follow this design (an edge missed / extra, or a switch flipped off its time)");
    }
    static String ratios(Res r) {
        StringBuilder b = new StringBuilder(); for (int k = 1; k < r.R.length; k++) { Rung p = r.R[k - 1], q = r.R[k]; if (p.n == 0 || q.n == 0) continue; b.append(b.length() > 0 ? ", " : "").append(k).append('/').append(k + 1).append(' ').append(f(p.A / q.A, 4)).append(" (V ").append(f(p.V / q.V, 4)).append(')'); }
        return b.length() == 0 ? "n/a" : b.toString();
    }

    static Map<String, String> notes(Res r, double[] r2, double cellMv, double r1, double[] sections, double off, double jumper) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("ladder_method", VERSION); m.put("ladder_design", "L3 jumpers out at 2:12 4:12");
        StringBuilder s = new StringBuilder(); for (double v : sections) s.append(s.length() > 0 ? ";" : "").append(f(v, 2));
        m.put("ladder_inputs", String.format(Locale.US, "cell %.1f mV; R1 %.0f ohm; sections %s ohm as read; offset %.2f; jumper %.3f as read = %.3f used", cellMv, r1, s, off, fin(jumper) ? jumper : 0.0, jumperOhm(jumper, off)));
        m.put("ladder_fit", String.format(Locale.US, "slots %d/%d sign %d extra %d inv %s %s", r.nSlot, r.nDesign, r.nSign, r.nExtra, r.inv ? "yes" : "no", r.fits() ? "ok" : "CHECK"));
        StringBuilder a = new StringBuilder(), k = new StringBuilder(), v = new StringBuilder(), e = new StringBuilder(), b = new StringBuilder(), rr = new StringBuilder();
        for (int q = 0; q < r.R.length; q++) { Rung G = r.R[q]; String sp = q > 0 ? ";" : ""; rr.append(sp).append(f(r2[q], 3)); v.append(sp).append(f(G.V, 5)); a.append(sp).append(f(G.A, 0)).append(" n").append(G.n); k.append(sp).append(f(G.K, 6)); e.append(sp).append(f(100 * G.e, 3)); b.append(sp).append(G.hasBeat ? f(100 * G.beat, 3) + " se " + f(100 * G.beatSe, 3) : "n/a"); }
        m.put("ladder_R2", rr.toString()); m.put("ladder_V_mV", v.toString()); m.put("ladder_A", a.toString()); m.put("ladder_K", k.toString()); m.put("ladder_excess_pct", e.toString()); m.put("ladder_beats_pct", b.toString());
        m.put("ladder_ts_ref", f(r.tsRef, 4)); m.put("ladder_Klin", f(r.Klin, 6) + " se " + f(100 * r.seLin, 3) + " %"); m.put("ladder_sigA", f(r.sigA, 1));
        m.put("ladder_release", String.format(Locale.US, "z %s H %s g %s n %d", f(r.Z, 2), f(r.H, 3), f(r.g, 4), r.nJoint)); m.put("ladder_step", r.verdictWord); m.put("ladder_verdict", r.verdict.replace(',', ';'));
        StringBuilder t = new StringBuilder(); for (Row x : r.rows) t.append(t.length() > 0 ? ";" : "").append(String.format(Locale.US, "%.2f%s%s", x.t, x.slot >= 0 ? x.lab + (x.rung + 1) : "x", "clean".equals(x.status) ? "" : "-" + x.status.replace(' ', '_')));
        m.put("ladder_edges", t.toString()); m.put("ladder_beats", String.valueOf(r.nBeats));
        return m;
    }
}
