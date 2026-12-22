package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (I) NEW. PUBLISHED SIGNAL-QUALITY INDICES on our own beats, for the report's Research fold (agent SQI options 1-2). Pure Java (no Android). Per 10-s
//   window of clean trace (Li 2008), reading value = the median over windows: tSQI = mean correlation of each beat (+-0.5 median beat gap around R) with the window's mean beat, with
//   Orphanidou 2015's feasibility rules (HR 40-180, longest gap < 3 s, longest / shortest gap < 2.2, tSQI >= 0.66 = acceptable); bSQI = beats our detector and a Pan-Tompkins (1985)
//   detector both found within 150 ms / all beats either found (Li 2008); kSQI = kurtosis of the trace (clean ECG above 5). Cut words from his own readings (SQI D): tSQI >= 0.58 matched
//   the app's 'heart rate usable', >= 0.96 its 'QT-grade'. SQI B: the app's own quality gate vs public expert-labelled ECG (BUT QDB, 684 x 60 s): kappa 0.675; unusable 102 of 103 dashed,
//   4 of 581 usable dashed. Display only: no gate, no stored value uses these numbers.

import java.util.Arrays;
import java.util.Locale;

final class PubSqi {
    private PubSqi() {}

    static final int FS = 500, WIN = 10 * FS, MATCH = 75;      // 10 s; 150 ms
    static final double ORPH_T = 0.66, CUT_HR = 0.58, CUT_QT = 0.96;

    static final class Result { int windows; double tSqi = Double.NaN, bSqi = Double.NaN, kSqi = Double.NaN; int acceptable; }

    /** The indices of a trace (mV, 500 Hz, NaN = no signal) and our beats (sample indices). null when no 10-s window of clean trace holds >= 5 of our beats. Never throws. */
    static Result of(double[] mv, int[] beats) {
        try { return of0(mv, beats); } catch (Throwable e) { return null; }      // FIX ROUND NIT-8 (REVIEW148C): Throwable (an OutOfMemoryError on a very long reading must not end EcgReport.html)
    }

    private static Result of0(double[] x, int[] beats) {
        if (x == null || beats == null || beats.length < 5) return null;
        int[] ours = beats.clone(); Arrays.sort(ours);
        java.util.List<Double> ts = new java.util.ArrayList<>(), bs = new java.util.ArrayList<>(), ks = new java.util.ArrayList<>(); int acc = 0, nw = 0;
        int i = 0, n = x.length;
        while (i < n) {
            if (Double.isNaN(x[i])) { i++; continue; }
            int j = i; while (j < n && !Double.isNaN(x[j])) j++;
            if (j - i >= WIN) {
                int[] pt = panTompkins(Arrays.copyOfRange(x, i, j)); for (int k = 0; k < pt.length; k++) pt[k] += i;
                for (int w0 = i; w0 + WIN <= j; w0 += WIN) {
                    int[] o = inside(ours, w0, w0 + WIN), p = inside(pt, w0, w0 + WIN);
                    if (o.length < 5) continue;
                    nw++;
                    int m = 0; for (int a : o) for (int b : p) if (Math.abs(a - b) <= MATCH) { m++; break; }
                    bs.add(o.length + p.length - m > 0 ? m / (double) (o.length + p.length - m) : Double.NaN);
                    double t = tsqi(x, o); ts.add(t);
                    ks.add(kurtosis(x, w0, w0 + WIN));
                    if (orphanidouOk(o) && !Double.isNaN(t) && t >= ORPH_T) acc++;
                }
            }
            i = j;
        }
        if (nw == 0) return null;
        Result R = new Result(); R.windows = nw; R.acceptable = acc; R.tSqi = med(ts); R.bSqi = med(bs); R.kSqi = med(ks);
        return R;
    }

    static int[] inside(int[] v, int a, int b) { int c = 0; for (int x : v) if (x >= a && x < b) c++; int[] o = new int[c]; c = 0; for (int x : v) if (x >= a && x < b) o[c++] = x; return o; }
    static double med(java.util.List<Double> v) { double[] a = new double[v.size()]; int c = 0; for (Double d : v) if (d != null && !Double.isNaN(d)) a[c++] = d; if (c == 0) return Double.NaN; Arrays.sort(a, 0, c); return c % 2 == 1 ? a[c / 2] : (a[c / 2 - 1] + a[c / 2]) / 2.0; }

    /** Orphanidou 2015 feasibility: HR 40-180 bpm (median gap), longest gap < 3 s, longest / shortest < 2.2. */
    static boolean orphanidouOk(int[] b) {
        if (b.length < 3) return false;
        double[] rr = new double[b.length - 1]; for (int k = 1; k < b.length; k++) rr[k - 1] = (b[k] - b[k - 1]) / (double) FS;
        double[] s = rr.clone(); Arrays.sort(s); double medRr = s.length % 2 == 1 ? s[s.length / 2] : (s[s.length / 2 - 1] + s[s.length / 2]) / 2.0, hr = 60.0 / medRr;
        return hr >= 40 && hr <= 180 && s[s.length - 1] < 3.0 && s[0] > 0 && s[s.length - 1] / s[0] < 2.2;
    }

    /** tSQI (Orphanidou 2015): each beat's window (+-0.5 median gap around R) correlated with the mean beat of the window; the mean correlation. */
    static double tsqi(double[] x, int[] b) {
        if (b.length < 3) return Double.NaN;
        double[] rr = new double[b.length - 1]; for (int k = 1; k < b.length; k++) rr[k - 1] = b[k] - b[k - 1]; Arrays.sort(rr);
        int h = (int) Math.round(0.5 * rr[rr.length / 2]); if (h < 25) return Double.NaN;
        java.util.List<double[]> ws = new java.util.ArrayList<>();
        for (int p : b) { if (p - h < 0 || p + h > x.length) continue; double[] w = Arrays.copyOfRange(x, p - h, p + h); boolean ok = true; for (double v : w) if (Double.isNaN(v)) { ok = false; break; } if (ok) ws.add(w); }
        if (ws.size() < 3) return Double.NaN;
        double[] mean = new double[2 * h]; for (double[] w : ws) for (int k = 0; k < mean.length; k++) mean[k] += w[k] / ws.size();
        double s = 0; for (double[] w : ws) s += EarlyType.corr(w, 0, mean);
        return s / ws.size();
    }

    /** Pearson kurtosis (not excess) of x[a, b). */
    static double kurtosis(double[] x, int a, int b) {
        double m = 0; int n = b - a; for (int k = a; k < b; k++) m += x[k]; m /= n;
        double m2 = 0, m4 = 0; for (int k = a; k < b; k++) { double d = x[k] - m; m2 += d * d; m4 += d * d * d * d; } m2 /= n; m4 /= n;
        return m2 > 0 ? m4 / (m2 * m2) : Double.NaN;
    }

    /** A Pan-Tompkins (1985) QRS detector: 5-15 Hz band, five-point derivative, squaring, 150 ms moving integration, adaptive signal / noise peak levels (threshold = noise + 0.25 (signal -
     *  noise)), 200 ms refractory; each detection placed at the largest |band-passed| sample of the 150 ms before the integrated peak. Sample indices of x. */
    static int[] panTompkins(double[] x) {
        int n = x.length; if (n < 2 * FS) return new int[0];
        double[] bp = ProDsp.filtfilt(x, ProDsp.bandPass(5, 15, FS));
        double[] sq = new double[n]; for (int k = 4; k < n; k++) { double d = (2 * bp[k] + bp[k - 1] - bp[k - 3] - 2 * bp[k - 4]) / 8.0; sq[k] = d * d; }
        int W = 75; double[] mi = new double[n]; double acc = 0; for (int k = 0; k < n; k++) { acc += sq[k]; if (k >= W) acc -= sq[k - W]; mi[k] = acc / W; }
        double mx = 0, mean = 0; for (int k = 0; k < Math.min(n, 2 * FS); k++) { mx = Math.max(mx, mi[k]); mean += mi[k]; } mean /= Math.min(n, 2 * FS);
        double spk = 0.25 * mx, npk = 0.5 * mean;
        java.util.List<Integer> out = new java.util.ArrayList<>(); int last = -1000;
        for (int k = 1; k + 1 < n; k++) {
            if (!(mi[k] > mi[k - 1] && mi[k] >= mi[k + 1])) continue;
            double thr = npk + 0.25 * (spk - npk);
            if (mi[k] > thr && k - last > 100) {
                int best = k, a = Math.max(0, k - W); double bv = -1; for (int q = a; q <= k; q++) if (Math.abs(bp[q]) > bv) { bv = Math.abs(bp[q]); best = q; }
                out.add(best); last = k; spk = 0.125 * mi[k] + 0.875 * spk;
            } else npk = 0.125 * mi[k] + 0.875 * npk;
        }
        int[] o = new int[out.size()]; for (int k = 0; k < o.length; k++) o[k] = out.get(k); return o;
    }

    /** The Research-fold row text, or "" without a result. */
    static String row(Result R) {
        if (R == null) return "";
        String grade = Double.isNaN(R.tSqi) ? "not rated" : R.tSqi >= CUT_QT ? "QT-grade" : R.tSqi >= CUT_HR ? "heart rate usable" : "below heart-rate use";
        return String.format(Locale.UK, "tSQI %s (beat template match, Orphanidou 2015; acceptable in %d of %d 10-s windows), bSQI %s (our beats against a Pan-Tompkins detector, Li 2008), kSQI %s (kurtosis; clean ECG above 5). "
                + "On your own readings tSQI %.2f or more matched the app's 'heart rate usable' and %.2f or more its 'QT-grade'; this reading: %s. "      /* FIX ROUND NIT-4 (REVIEW148C): the colon */
                + "The app's own quality gate was checked on public expert-labelled ECG (BUT QDB, 684 one-minute stretches): agreement kappa 0.675; unusable stretches dashed 102 of 103, usable ones 4 of 581.",
                f2(R.tSqi), R.acceptable, R.windows, f2(R.bSqi), Double.isNaN(R.kSqi) ? "-" : String.format(Locale.UK, "%.1f", R.kSqi), CUT_HR, CUT_QT, grade);
    }
    static String f2(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%.2f", v); }
}
