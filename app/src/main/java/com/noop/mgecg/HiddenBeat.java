package com.noop.mgecg;

// FILE VERSION 0.109.0 (3 Dec 2026, builder B2): NEW. Hidden-beat test and gated search-back (X12 I2; registered R-X12-2 and R-X12-10, X12/method.txt C8 and F).
// For every beat interval the largest peak of the app's 5-20 Hz detector stream that lies at least 200 ms from both beats is a HIDDEN beat when it is at least 0.15 x the
// local beat height and its +-100 ms shape correlates at least 0.90 with the reading's median beat. Only when 20 % or more of a reading's beats sit at the end of such an interval
// are the hidden peaks inserted as beats (each only if both new intervals are at least 0.30 s). Measured: LabD 26-28 (alternate small beats x0.5 / 0.35 / 0.25, app 35 bpm,
// truth 70) 128 of 128 intervals flagged, heart rate after search-back 69.9 (3 of 3); his heart 0.45 % of intervals flagged (DEV 41 / 9154, TEST 45 / 9951), no reading reaches
// the 20 % gate (0 of 129 changed). Never insert without the gate: on his heart 0 of 2 H10-checked hidden peaks were beats.
// Pure Java (no Android). Null, empty and short input give an empty result (nothing flagged, nothing inserted).

import java.util.Arrays;

public final class HiddenBeat {
    private HiddenBeat() {}

    public static final int FS = 500;
    /** The search window starts this many samples (200 ms) after the previous beat and ends this many before the next one. */
    public static final int CLEAR = 100;
    /** A window shorter than this (samples) is not searched. */
    public static final int MIN_WINDOW = 10;
    /** Shape window: y[q - HALF .. q + HALF - 1] (+-100 ms), the same window as the beat-shape check. */
    public static final int HALF = 50;
    /** Beat height = median |y| of the beats k - NEIGH .. k + NEIGH - 1. */
    public static final int NEIGH = 10;
    /** Fewer full shape windows than this: no median beat, nothing is flagged. */
    public static final int MIN_TEMPLATE_BEATS = 5;
    public static final double MIN_RATIO = 0.15, MIN_CORR = 0.90;
    /** Search-back only when at least this share of the reading's beats end a hidden-beat interval. */
    public static final double GATE_SHARE = 0.20;
    /** An inserted beat must leave both new intervals at least this long (s). */
    public static final double MIN_SUB_S = 0.30;

    public static final class Result {
        /** Index k = the interval from beat k - 1 to beat k (k = 0 has none). */
        public double[] ratio = new double[0], corr = new double[0];
        /** Sample index of the largest peak in the interval's window (-1 = window too short). */
        public int[] peak = new int[0];
        public boolean[] onBlank = new boolean[0], hidden = new boolean[0];
        public int count;
        /** Number of beats the share is taken over (X12: hidden intervals / beats). */
        public int beats;

        public double share() { return beats > 0 ? count / (double) beats : 0.0; }

        /** True when the gated search-back applies (share >= GATE_SHARE). */
        public boolean gate() { return beats > 0 && share() >= GATE_SHARE; }
    }

    /** Median beat of the reading (per-sample median of every full +-100 ms window of y, then its mean removed); null with fewer than MIN_TEMPLATE_BEATS windows. */
    public static double[] template(double[] y, int[] beats) {
        if (y == null || beats == null) return null;
        int n = y.length, h = HALF, m = 0;
        for (int p : beats) if (p - h >= 0 && p + h < n) m++;
        if (m < MIN_TEMPLATE_BEATS) return null;
        int[] ok = new int[m];
        int c = 0;
        for (int p : beats) if (p - h >= 0 && p + h < n) ok[c++] = p;
        double[] t = new double[2 * h], col = new double[m];
        for (int j = 0; j < 2 * h; j++) {
            for (int g = 0; g < m; g++) col[g] = y[ok[g] - h + j];
            t[j] = median(col, m);
        }
        double mean = 0;
        for (double v : t) mean += v;
        mean /= t.length;
        for (int j = 0; j < t.length; j++) t[j] -= mean;
        return t;
    }

    /** Pearson correlation of y[from .. from + t.length - 1] with the centred template t; NaN when the window does not fit. */
    public static double pearson(double[] y, int from, double[] t) {
        if (y == null || t == null || from < 0 || from + t.length > y.length) return Double.NaN;
        int L = t.length;
        double wm = 0;
        for (int j = 0; j < L; j++) wm += y[from + j];
        wm /= L;
        double dot = 0, wn = 0, tn = 0;
        for (int j = 0; j < L; j++) {
            double d = y[from + j] - wm;
            dot += d * t[j];
            wn += d * d;
            tn += t[j] * t[j];
        }
        return dot / (Math.sqrt(wn) * Math.sqrt(tn) + 1e-12);
    }

    /**
     * The hidden-beat test on every interval.
     * @param y the detector stream (EcgR16Analyzer.filtfilt of the blanked reading, polarity-corrected)
     * @param beats beat sample indices, ascending
     * @param blanked per sample: true inside a blanked (bad-contact) stretch; may be null
     * @param tmpl template(y, beats); null = no median beat, nothing flagged
     */
    public static Result test(double[] y, int[] beats, boolean[] blanked, double[] tmpl) {
        Result r = new Result();
        if (y == null || beats == null) return r;
        int nb = beats.length, n = y.length;
        r.beats = nb;
        r.ratio = new double[nb]; r.corr = new double[nb]; r.peak = new int[nb];
        r.onBlank = new boolean[nb]; r.hidden = new boolean[nb];
        Arrays.fill(r.ratio, Double.NaN); Arrays.fill(r.corr, Double.NaN); Arrays.fill(r.peak, -1);
        if (tmpl == null || nb < 2) return r;
        double[] amp = new double[nb];
        for (int k = 0; k < nb; k++) amp[k] = (beats[k] >= 0 && beats[k] < n) ? Math.abs(y[beats[k]]) : Double.NaN;
        double[] buf = new double[2 * NEIGH];
        for (int k = 1; k < nb; k++) {
            int a = beats[k - 1] + CLEAR, b = beats[k] - CLEAR;
            a = Math.max(0, a); b = Math.min(n, b);
            int lo = Math.max(0, k - NEIGH), hi = Math.min(nb, k + NEIGH);
            int m = 0;
            for (int j = lo; j < hi; j++) buf[m++] = amp[j];
            double med = median(buf, m);
            if (b - a < MIN_WINDOW) { r.ratio[k] = 0.0; continue; }
            int q = a;
            double best = -1;
            for (int i = a; i < b; i++) { double v = Math.abs(y[i]); if (v > best) { best = v; q = i; } }
            r.peak[k] = q;
            r.ratio[k] = Math.abs(y[q]) / (med + 1e-9);
            if (q - HALF >= 0 && q + HALF < n) r.corr[k] = pearson(y, q - HALF, tmpl);
            r.onBlank[k] = blanked != null && q < blanked.length && blanked[q];
            r.hidden[k] = r.ratio[k] >= MIN_RATIO && r.corr[k] >= MIN_CORR && !r.onBlank[k];
            if (r.hidden[k]) r.count++;
        }
        return r;
    }

    /** The peaks the gated search-back inserts (ascending): empty unless r.gate(); each only if both new intervals are >= MIN_SUB_S. */
    public static int[] inserts(int[] beats, Result r) {
        if (beats == null || r == null || !r.gate() || r.hidden.length != beats.length) return new int[0];
        int[] out = new int[beats.length];
        int c = 0;
        int minSub = (int) Math.ceil(MIN_SUB_S * FS - 1e-9);
        for (int k = 1; k < beats.length; k++) {
            if (!r.hidden[k] || r.peak[k] < 0) continue;
            int q = r.peak[k];
            if (q - beats[k - 1] >= minSub && beats[k] - q >= minSub) out[c++] = q;
        }
        return Arrays.copyOf(out, c);
    }

    /** beats with the gated search-back's inserts merged in (ascending); a copy of beats when nothing is inserted. */
    public static int[] searchBack(int[] beats, Result r) {
        if (beats == null) return new int[0];
        int[] add = inserts(beats, r);
        int[] all = Arrays.copyOf(beats, beats.length + add.length);
        System.arraycopy(add, 0, all, beats.length, add.length);
        Arrays.sort(all);
        return all;
    }

    static double median(double[] v, int m) {
        if (m <= 0) return Double.NaN;
        double[] s = Arrays.copyOf(v, m);
        Arrays.sort(s);
        return m % 2 == 1 ? s[m / 2] : (s[m / 2 - 1] + s[m / 2]) / 2.0;
    }
}
