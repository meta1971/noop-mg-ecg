package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (WEIGHTBEAT) the average beat of the segment table as a weighted mean: a noisy beat counts less.
//   Checked on real readings: noise power left on the average x 0.55 against the plain mean, no shift of P, ST or T. In the app's own chain, which keeps more slow wander: x 0.79.
//   M = median beat; v = mean of (beat - M)^2 over the window; w = 1 / (v + half the 10th percentile of v); M = weighted mean; one more round.
//   Each beat's own PR level is taken off before v is measured (baseline wander is not noise of the shape), and the weighted mean of the levels is put back.
//   Which beats are accepted is decided before this class and does not change. Pure arithmetic, no Android, no state.

import java.util.Arrays;
import java.util.List;

final class WeightBeat {
    /** v is measured from 300 ms before R to 600 ms after it, ending 180 ms before the next R (the next P wave moves with the beat gap: that is not noise). */
    static final int FROM_N = 150, TO_N = 300, NEXT_N = 90;
    /** PR level of one beat: 64 to 44 ms before R. */
    static final int PR_A = 32, PR_B = 22;
    /** Every second sample is enough for v (the beats hold nothing above 40 to 60 Hz). */
    static final int STEP = 2;
    /** Smallest variance added, uV^2, so beats that are exactly alike do not divide by zero. */
    static final double TINY = 0.01;

    final int n, len, from, to;
    private final double[][] x;      // the beats as given (not copied)
    private final double[] off;      // their PR levels
    private final double[] full;     // the weighted mean of all beats, levels off
    private final double[] v0;       // v of every beat against it
    private final double[] weight;   // the weights behind full
    private final double fullOff;

    /** beats of equal length with R at sample r; rrMs = the typical gap in ms (NaN = the whole 600 ms after R). */
    WeightBeat(List<double[]> beats, int r, double rrMs) {
        n = beats.size(); len = beats.get(0).length; x = new double[n][]; off = new double[n];
        from = Math.max(0, r - FROM_N);
        int t = r + TO_N; if (rrMs > 0) t = Math.min(t, r + (int) (rrMs / 2.0) - NEXT_N);
        to = Math.min(len, Math.max(t, r + 100));
        int a = Math.max(0, r - PR_A), b = Math.max(a + 1, r - PR_B);
        for (int i = 0; i < n; i++) { x[i] = beats.get(i); off[i] = EcgSegments.median(x[i], a, b); }
        double[] m = new double[len], v = new double[n]; weight = new double[n];
        medianBeat(m);
        for (int round = 0; round < 2; round++) { spread(m, v); weights(v, null, weight, new double[n]); mean(null, weight, m); }
        full = m; v0 = new double[n]; spread(full, v0); fullOff = level(null, weight);
    }

    /** The weighted mean of all beats. */
    double[] mean() { return lifted(full, fullOff, new double[len]); }

    /** The weights behind mean(), in the order of the beats. */
    double[] weights() { return weight.clone(); }
    /** Effective number of beats: (sum w)^2 / sum w^2. */
    double effective() { double s = 0, q = 0; for (double w : weight) { s += w; q += w * w; } return q > 0 ? s * s / q : n; }

    /** Work space for resamples, so 200 of them make no new arrays. */
    static final class Work { double[] m, v, w, s, out; int k; }
    Work work(int k) { Work q = new Work(); q.k = k; q.m = new double[len]; q.v = new double[n]; q.w = new double[k]; q.s = new double[k]; q.out = new double[len]; return q; }

    /** The weighted mean of the picked beats (a beat may come more than once), its weights found anew: two rounds, starting from the mean of all beats.
     *  The array returned belongs to q and is overwritten by the next call. pick.length must be q.k. */
    double[] mean(int[] pick, Work q) {
        weights(v0, pick, q.w, q.s); mean(pick, q.w, q.m);
        spread(q.m, q.v); weights(q.v, pick, q.w, q.s); mean(pick, q.w, q.m);
        return lifted(q.m, level(pick, q.w), q.out);
    }

    // ---- one beat list in one call
    static double[] of(List<double[]> beats, int r, double rrMs) { return beats == null || beats.isEmpty() ? new double[0] : new WeightBeat(beats, r, rrMs).mean(); }

    /** Noise left on the weighted mean from its odd and even beats, each half weighted on its own: sd(odd mean - even mean) / 2, as the plain mean's figure. */
    static double noise(List<double[]> beats, int r, double rrMs) {
        if (beats == null || beats.size() < 2) return Double.NaN;
        double[] d = half(beats, 0, r, rrMs), e = half(beats, 1, r, rrMs);
        for (int j = 0; j < d.length; j++) d[j] -= e[j];
        return EcgIntervals.sd(d) / 2.0;
    }
    static double[] half(List<double[]> beats, int start, int r, double rrMs) {
        java.util.ArrayList<double[]> h = new java.util.ArrayList<>((beats.size() + 1) / 2);
        for (int i = start; i < beats.size(); i += 2) h.add(beats.get(i));
        return of(h, r, rrMs);
    }

    // ---- parts
    private void medianBeat(double[] m) {
        double[] c = new double[n]; int h = n / 2;
        for (int j = 0; j < len; j++) { for (int i = 0; i < n; i++) c[i] = x[i][j] - off[i]; Arrays.sort(c); m[j] = n % 2 == 1 ? c[h] : 0.5 * (c[h - 1] + c[h]); }
    }
    private void spread(double[] m, double[] v) {
        for (int i = 0; i < n; i++) { double s = 0, o = off[i]; double[] b = x[i]; int k = 0; for (int j = from; j < to; j += STEP) { double d = b[j] - o - m[j]; s += d * d; k++; } v[i] = s / Math.max(1, k); }
    }
    /** w = 1 / (v + half the 10th percentile of v) of the picked beats (pick null = all). s = scratch of the same length as w. */
    private static void weights(double[] v, int[] pick, double[] w, double[] s) {
        int k = w.length; for (int g = 0; g < k; g++) s[g] = v[pick == null ? g : pick[g]];
        Arrays.sort(s); double at = 0.1 * (k - 1); int lo = (int) at, hi = Math.min(k - 1, lo + 1); double fl = 0.5 * (s[lo] + (s[hi] - s[lo]) * (at - lo)) + TINY;
        for (int g = 0; g < k; g++) w[g] = 1.0 / (v[pick == null ? g : pick[g]] + fl);
    }
    private void mean(int[] pick, double[] w, double[] m) {
        Arrays.fill(m, 0); double sw = 0;
        for (int g = 0; g < w.length; g++) { int i = pick == null ? g : pick[g]; double q = w[g], o = off[i]; double[] b = x[i]; sw += q; for (int j = 0; j < len; j++) m[j] += q * (b[j] - o); }
        for (int j = 0; j < len; j++) m[j] /= sw;
    }
    private double level(int[] pick, double[] w) { double s = 0, sw = 0; for (int g = 0; g < w.length; g++) { s += w[g] * off[pick == null ? g : pick[g]]; sw += w[g]; } return s / sw; }
    private static double[] lifted(double[] m, double o, double[] out) { for (int j = 0; j < m.length; j++) out[j] = m[j] + o; return out; }
}
