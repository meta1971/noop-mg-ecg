package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 4): minimum sizes before an HRV number is SHOWN (the statistics are still computed as before): RMSSD from at least
//   RMSSD_MIN_PAIRS NN pairs whose kept intervals cover HRV_MIN_S s (Munoz et al. 2015, PLoS ONE 10:e0138921, 3,387 adults: 30-s RMSSD against 4-5 min r 0.93,
//   Cohen's d 0.10; SDNN needs longer, d 0.52 at 30 s and 0.14 at 120 s), SDNN and pNN50 from at least SDNN_SHOW_MIN kept intervals covering SDNN_SHOW_MIN_S s. Before: RMSSD from 1 pair, SDNN from 3.
// FILE VERSION 0.109.0 (3 Dec 2026, builder B1): NEW, pure Java (no Android). The ONE normal-to-normal (NN) interval set behind every HRV number of a reading:
// RMSSD, SDNN, pNN50, SD1 / SD2, mean / lowest / highest heart rate. Before 0.109.0 RMSSD used the 20 % neighbour rule (EcgR16Analyzer.analyse0) while SDNN, pNN50 and
// min / max HR came from EcgReport.rrStats (every interval 300-2000 ms) and SD1 / SD2 from the Poincare pairs, so the numbers disagreed (item 37: RMSSD 2 next to SDNN 119).
// Rule = X11 H1 (registered 3 Dec 20:38 UTC, CONFIRMED on held-out TEST) + X11 H1b (post hoc ectopic-run drop, recommended), exact constants from X11/method.txt section A.
// Scores (X11/hrv_eval.csv, 99 windows x 8 statistics, hit = within max(2 ms, 10 %) / 3 points / 1.0 bpm / 1.5 bpm of truth):
//   0.108.2 DEV 396/496, TEST 235/296;  H1 DEV 464/496, TEST 270/296;  H1b DEV 464/496, TEST 275/296. Reproduced exactly by this class (B1/test/HarnessB1.java).

import java.util.List;

/**
 * NN interval selection (X11 H1 + H1b) and the HRV statistics on the kept set.
 *
 * Input: the analyser's beat intervals in ms (EcgR16Analyzer: rrRuns flattened = Result.rrMs), the bad-shape flag per interval
 * (Result.rrBad: the interval touches a beat that failed the shape check) and the run bounds (a run = consecutive intervals with no
 * contact loss between them; a run never spans a gap). bounds[r] .. bounds[r+1]-1 are the intervals of run r; bounds[0] = 0, last = rr.length.
 * A null bounds array means one run.
 *
 * Sinus regime, interval i of a run of n intervals is kept iff all of (X11/method.txt A3):
 *   (a) not bad-shape;
 *   (b) |rr[i] - m| <= 0.32 m, m = median of rr[i-2], rr[i-1], rr[i+1], rr[i+2] (those inside the run; none -> m = rr[i]);
 *   (c) not in an ectopic pair: for every j in 0..n-2, L = median of rr[j-4..j-1] and rr[j+2..j+5] (inside the run, >= 2 values, else skip j):
 *       rr[j] < 0.88 L and rr[j+1] > 1.08 L -> j and j+1 dropped;
 *       H1b (runDrop): for every j and k = 1..4 (first k that fires; e = j + k < n), L = median of rr[j-4..j-1] and rr[e+1..e+4] (>= 2 values, else next k):
 *       rr[j..e-1] all < 0.88 L and rr[e] > 1.08 L -> j..e dropped (k = 1 is the pair rule; k = 2-4 a burst of fast beats and its pause);
 *   (d) run-edge guard: i != 0 and i != n-1.
 * AF regime (the reading's word is "AF-like pattern": final afState == AF_LIKE or the timing model's strong flag), X11/method.txt A2:
 *   kept iff not bad-shape and 300 < rr < 2000 ms.
 * Statistics (A4), on the kept set only: pairs = (rr[i], rr[i+1]) with both kept in the same run.
 *   RMSSD = sqrt(mean of squared pair differences); SDNN = sample SD (n-1) of all kept (needs >= 3); pNN50 = % of pairs with |diff| > 50 ms;
 *   SD1 / SD2 from the pairs (needs >= 8; same formula as EcgReport.sdOverlay); HR = 60000 / mean(kept); lowest HR = 60000 / max(kept); highest HR = 60000 / min(kept).
 *   Missing values are NaN. Medians: the middle value, or the mean of the two middle values for an even count.
 *
 * Safe on null / empty / short input (returns an all-NaN Stats with zero counts). Non-finite intervals are never kept.
 * Allocation: the keep array and one scratch array per call; the hot loops use a fixed 8-slot median buffer.
 * Sources: X11/method.txt A1-A4, X11/freeze_hrv.py keepH1, X11/est.py keep2 / ect_pairs_c / edge_guard / metrics_vd, X11/h1b.py ect_runs (Python reference).
 */
final class NnFilter {
    private NnFilter() { }

    /** (b) neighbour tolerance and neighbours each side. */
    static final double NEIGH_TOL = 0.32;
    static final int NEIGH_SIDE = 2;
    /** (c) ectopic pair / run: short interval below ECT_SHORT x L, pause above ECT_LONG x L, L = centred median of up to ECT_REF_SIDE each side (>= ECT_MIN_REF values). */
    static final double ECT_SHORT = 0.88, ECT_LONG = 1.08;
    static final int ECT_REF_SIDE = 4, ECT_MIN_REF = 2;
    /** H1b: longest burst of short intervals dropped with its pause (1 = H1 pair rule only). */
    static final int ECT_RUN_MAX = 4;
    /** H1b on (X11 I1b: SHIP with I1). */
    static final boolean RUN_DROP = true;
    /** AF regime range, ms (exclusive). */
    static final double AF_MIN_MS = 300, AF_MAX_MS = 2000;
    /** Minimum kept intervals for SDNN, minimum pairs for SD1 / SD2. */
    static final int SDNN_MIN = 3, POINCARE_MIN_PAIRS = 8;
    /** 0.122.0: shown only from these sizes (see the file note): RMSSD 30 NN pairs over 30 s of kept intervals; SDNN and pNN50 60 kept intervals over 60 s. */
    static final int RMSSD_MIN_PAIRS = 30, SDNN_SHOW_MIN = 60;
    static final double HRV_MIN_S = 30.0, SDNN_SHOW_MIN_S = 60.0;
    /** 0.122.0: enough NN pairs and kept time for an RMSSD to be shown. */
    static boolean rmssdOk(Stats s) { return s != null && !Double.isNaN(s.rmssd) && s.pairs >= RMSSD_MIN_PAIRS && s.kept * s.meanRrMs >= HRV_MIN_S * 1000.0; }
    /** 0.122.0: enough kept intervals and time for SDNN and pNN50 to be shown. */
    static boolean sdnnOk(Stats s) { return s != null && !Double.isNaN(s.sdnn) && s.kept >= SDNN_SHOW_MIN && s.kept * s.meanRrMs >= SDNN_SHOW_MIN_S * 1000.0; }
    /** Two intervals belong to one run when the second starts within this of the first's end (s); the analyser's rrTimeS is on a 2 ms grid. */
    static final double CONTIGUOUS_S = 0.0015;

    /** HRV of one reading on the kept NN set. All doubles NaN when not computable. */
    static final class Stats {
        public boolean afRegime;
        public int intervals;                 // intervals given
        public int kept;                      // NN intervals kept
        public int pairs;                     // adjacent kept pairs (same run)
        public double rmssd = Double.NaN, sdnn = Double.NaN, pnn50 = Double.NaN, sd1 = Double.NaN, sd2 = Double.NaN;
        public double meanRrMs = Double.NaN, hr = Double.NaN, minHr = Double.NaN, maxHr = Double.NaN;
        public double minRrMs = Double.NaN, maxRrMs = Double.NaN;
        public double pairMeanX = Double.NaN, pairMeanY = Double.NaN;      // centre of the Poincare ellipse (mean of this gap / next gap over the pairs)
        public boolean[] keep = new boolean[0];                           // per input interval

        public String toLog() {
            return String.format(java.util.Locale.US, "NN regime=%s kept=%d/%d pairs=%d rmssd=%.1f sdnn=%.1f pnn50=%.1f sd1=%.1f sd2=%.1f hr=%.1f minHr=%.1f maxHr=%.1f",
                    afRegime ? "AF" : "sinus", kept, intervals, pairs, rmssd, sdnn, pnn50, sd1, sd2, hr, minHr, maxHr);
        }
    }

    // ------------------------------------------------------------------ run bounds

    /** Bounds from run sizes, e.g. the sizes of EcgR16Analyzer's rrRuns lists (empty runs allowed). */
    static int[] bounds(int... sizes) {
        if (sizes == null) return new int[] { 0 };
        int[] b = new int[sizes.length + 1];
        for (int r = 0; r < sizes.length; r++) b[r + 1] = b[r] + Math.max(0, sizes[r]);
        return b;
    }

    /** Bounds from a list of runs (EcgR16Analyzer.analyse0 rrRuns). */
    static int[] boundsOf(List<? extends List<?>> runs) {
        if (runs == null) return new int[] { 0 };
        int[] s = new int[runs.size()];
        for (int r = 0; r < s.length; r++) s[r] = runs.get(r) == null ? 0 : runs.get(r).size();
        return bounds(s);
    }

    /**
     * Bounds recovered from the stored arrays (Result.rrMs, Result.rrTimeS = end time of each interval, s): interval i continues the run of
     * interval i-1 when it starts where i-1 ended (within CONTIGUOUS_S). Same split as X11 (est.app_runs, rhfeat.runs_of).
     */
    static int[] boundsFromTimes(double[] rrMs, double[] rrTimeS) {
        int n = rrMs == null ? 0 : rrMs.length;
        if (rrTimeS == null || rrTimeS.length < n) return new int[] { 0, n };
        if (n == 0) return new int[] { 0 };
        int runs = 1;
        for (int i = 1; i < n; i++) if (!(Math.abs((rrTimeS[i] - rrMs[i] / 1000.0) - rrTimeS[i - 1]) < CONTIGUOUS_S)) runs++;
        int[] b = new int[runs + 1];
        int r = 1;
        for (int i = 1; i < n; i++) if (!(Math.abs((rrTimeS[i] - rrMs[i] / 1000.0) - rrTimeS[i - 1]) < CONTIGUOUS_S)) b[r++] = i;
        b[runs] = n;
        return b;
    }

    // ------------------------------------------------------------------ keep mask

    /** Kept NN intervals (H1 + H1b as shipped). */
    static boolean[] keep(double[] rr, boolean[] bad, int[] bounds, boolean afRegime) {
        return keep(rr, bad, bounds, afRegime, RUN_DROP);
    }

    /** Kept NN intervals; runDrop false = H1 alone (the registered rule), true = H1 + H1b. */
    static boolean[] keep(double[] rr, boolean[] bad, int[] bounds, boolean afRegime, boolean runDrop) {
        int n = rr == null ? 0 : rr.length;
        boolean[] k = new boolean[n];
        if (n == 0) return k;
        boolean[] drop = new boolean[n];
        double[] buf = new double[2 * ECT_REF_SIDE];
        int[] b = safeBounds(bounds, n);
        for (int r = 0; r + 1 < b.length; r++) {
            int from = b[r], to = b[r + 1];
            if (to <= from) continue;
            if (afRegime) {
                for (int i = from; i < to; i++) k[i] = !isBad(bad, i) && rr[i] > AF_MIN_MS && rr[i] < AF_MAX_MS;
                continue;
            }
            // (b) neighbour median, (a) bad shape
            for (int i = from; i < to; i++) {
                double v = rr[i];
                if (!finite(v) || isBad(bad, i)) { k[i] = false; continue; }
                int c = 0;
                for (int j = Math.max(from, i - NEIGH_SIDE); j < i; j++) buf[c++] = rr[j];
                for (int j = i + 1; j < Math.min(to, i + 1 + NEIGH_SIDE); j++) buf[c++] = rr[j];
                double m = c == 0 ? v : median(buf, c);
                k[i] = Math.abs(v - m) <= NEIGH_TOL * m;
            }
            // (c) ectopic pairs (H1) or runs of 1..ECT_RUN_MAX short intervals ended by a pause (H1b)
            ectopic(rr, from, to, runDrop ? ECT_RUN_MAX : 1, drop, buf);
            for (int i = from; i < to; i++) if (drop[i]) k[i] = false;
            // (d) run-edge guard
            k[from] = false;
            k[to - 1] = false;
        }
        return k;
    }

    /** Marks drop[from..to) for ectopic pairs (kmax = 1) or runs (kmax = 2..4). Same loop order as X11 h1b.ect_runs; with kmax = 1 identical to est.ect_pairs_c. */
    private static void ectopic(double[] rr, int from, int to, int kmax, boolean[] drop, double[] buf) {
        for (int i = from; i < to; i++) drop[i] = false;
        for (int j = from; j < to; j++) {
            for (int len = 1; len <= kmax; len++) {
                int e = j + len;
                if (e >= to) break;
                int c = 0;
                for (int q = Math.max(from, j - ECT_REF_SIDE); q < j; q++) buf[c++] = rr[q];
                for (int q = e + 1; q < Math.min(to, e + 1 + ECT_REF_SIDE); q++) buf[c++] = rr[q];
                if (c < ECT_MIN_REF) continue;
                double L = median(buf, c);
                boolean allShort = true;
                for (int q = j; q < e; q++) if (!(rr[q] < ECT_SHORT * L)) { allShort = false; break; }
                if (allShort && rr[e] > ECT_LONG * L) {
                    for (int q = j; q <= e; q++) drop[q] = true;
                    break;
                }
            }
        }
    }

    // ------------------------------------------------------------------ statistics

    /** HRV statistics on a given keep mask (pairs only inside a run). */
    static Stats stats(double[] rr, boolean[] keep, int[] bounds) {
        Stats s = new Stats();
        int n = rr == null ? 0 : rr.length;
        s.intervals = n;
        s.keep = keep == null ? new boolean[n] : keep;
        if (n == 0 || keep == null || keep.length < n) return s;
        int[] b = safeBounds(bounds, n);
        int nk = 0, np = 0, over = 0;
        double sum = 0, lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY, sumSq = 0, sx = 0, sy = 0;
        for (int r = 0; r + 1 < b.length; r++) {
            for (int i = b[r]; i < b[r + 1]; i++) {
                if (!keep[i] || !finite(rr[i])) continue;
                nk++; sum += rr[i];
                if (rr[i] < lo) lo = rr[i];
                if (rr[i] > hi) hi = rr[i];
                if (i + 1 < b[r + 1] && keep[i + 1] && finite(rr[i + 1])) {
                    double d = rr[i + 1] - rr[i];
                    sumSq += d * d; np++; sx += rr[i]; sy += rr[i + 1];
                    if (Math.abs(d) > 50) over++;
                }
            }
        }
        s.kept = nk; s.pairs = np;
        if (nk > 0) {
            s.meanRrMs = sum / nk;
            s.hr = 60000.0 / s.meanRrMs;
            s.minRrMs = lo; s.maxRrMs = hi;
            s.minHr = 60000.0 / hi;
            s.maxHr = 60000.0 / lo;
        }
        if (nk >= SDNN_MIN) {
            double ss = 0;
            for (int i = 0; i < n; i++) if (keep[i] && finite(rr[i])) { double d = rr[i] - s.meanRrMs; ss += d * d; }
            s.sdnn = Math.sqrt(ss / (nk - 1));
        }
        if (np > 0) {
            s.rmssd = Math.sqrt(sumSq / np);
            s.pnn50 = 100.0 * ((double) over / np);
            s.pairMeanX = sx / np; s.pairMeanY = sy / np;
        }
        if (np >= POINCARE_MIN_PAIRS) {
            double s1 = 0, s2 = 0, r2 = Math.sqrt(2.0);
            for (int r = 0; r + 1 < b.length; r++) {
                for (int i = b[r]; i + 1 < b[r + 1]; i++) {
                    if (!keep[i] || !keep[i + 1] || !finite(rr[i]) || !finite(rr[i + 1])) continue;
                    double a = rr[i] - s.pairMeanX, c = rr[i + 1] - s.pairMeanY;
                    double d1 = (c - a) / r2, d2 = (a + c) / r2;
                    s1 += d1 * d1; s2 += d2 * d2;
                }
            }
            s.sd1 = Math.sqrt(s1 / (np - 1));
            s.sd2 = Math.sqrt(s2 / (np - 1));
        }
        return s;
    }

    /** Keep mask + statistics (H1 + H1b as shipped). */
    static Stats compute(double[] rr, boolean[] bad, int[] bounds, boolean afRegime) {
        return compute(rr, bad, bounds, afRegime, RUN_DROP);
    }

    static Stats compute(double[] rr, boolean[] bad, int[] bounds, boolean afRegime, boolean runDrop) {
        Stats s = stats(rr, keep(rr, bad, bounds, afRegime, runDrop), bounds);
        s.afRegime = afRegime;
        return s;
    }

    /** On the stored Result arrays (rrMs, rrBad, rrTimeS): runs recovered from the times. */
    static Stats computeFromTimes(double[] rrMs, boolean[] rrBad, double[] rrTimeS, boolean afRegime) {
        return compute(rrMs, rrBad, boundsFromTimes(rrMs, rrTimeS), afRegime, RUN_DROP);
    }

    // ------------------------------------------------------------------ helpers

    /** Median of buf[0..c) (sorts that part in place; c <= buf.length, c >= 1). */
    static double median(double[] buf, int c) {
        for (int i = 1; i < c; i++) {
            double v = buf[i];
            int j = i - 1;
            while (j >= 0 && buf[j] > v) { buf[j + 1] = buf[j]; j--; }
            buf[j + 1] = v;
        }
        return (c & 1) == 1 ? buf[c / 2] : (buf[c / 2 - 1] + buf[c / 2]) / 2.0;
    }

    /** Valid bounds: starts at 0, ends at n, never decreasing; anything else falls back to one run. */
    static int[] safeBounds(int[] bounds, int n) {
        if (bounds == null || bounds.length < 2 || bounds[0] != 0 || bounds[bounds.length - 1] != n) return new int[] { 0, n };
        for (int r = 1; r < bounds.length; r++) if (bounds[r] < bounds[r - 1]) return new int[] { 0, n };
        return bounds;
    }

    private static boolean isBad(boolean[] bad, int i) {
        return bad != null && i < bad.length && bad[i];
    }

    private static boolean finite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }
}
