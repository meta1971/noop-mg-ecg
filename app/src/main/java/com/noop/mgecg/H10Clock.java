package com.noop.mgecg;

// FILE VERSION 0.136.0 (12 Dec 2026, H10): NEW. The timing of a Polar H10 recording, fitted per run from its own rows (phone_ms = frame ARRIVAL, sample_time_ns = the H10 clock).
//  frames      rows that share one phone_ms are one frame (a frame is written in one go; a step in sample_time_ns that is not about 1/130 s also starts a new frame).
//  fsH10       samples per H10 second: over each pair of frames in a row whose last-sample times are as far apart as the later frame's samples need (within 5 % of 130 Hz;
//              a lost frame or a restart is a gap and is left out), the samples counted over the time elapsed. Exact to the H10's own time stamps.
//  envelope    a frame can only arrive late, never early: arrival = a + b * H10 time + lateness, lateness >= 0. A robust LOWER ENVELOPE of arrival against the frame's last-sample
//              H10 time: a provisional line through block minima (Theil-Sen), frames far below it left out (a phone clock step), then the line that touches the lowest frames
//              and keeps every frame on or above it with the least total lateness (the lower convex hull's edge over the mean H10 time, a linear programme's answer).
//  fsPhone     fsH10 over the envelope's slope (samples per phone second); lateness per frame = arrival minus the envelope.
//  corrected   the phone time of every sample: its frame anchored at its LAST sample on the envelope, stepped back by 1/fs (the phone-clock length of one sample) per sample.
// What this fit gives on the two real recordings of 12 Dec (whole files; review 136H, F1, re-run on this code): h10_ecg_1797111907.csv (17.1 min, 1829 frames) and h10_ecg_1797115508.csv
// (10.6 min, 1131 frames): fs on the H10 clock 129.889 / 129.927 Hz, on the phone clock 129.893 / 129.927 Hz, phone against the H10 -29.0 / -0.7 ppm, frame lateness median 53 / 81 ms,
// p90 98 / 122 ms, max 206 / 209 ms; every frame 73 samples, no gap, none early. Pure Java (no Android classes), tested off the phone on SYNTHETIC data only (H10Test: 129.914 Hz, 73-sample
// frames, 0-190 ms uniform random lateness -> fs within 0.01 Hz, every sample within 5 ms over fixed seeds; that 5 ms is a synthetic figure, not the accuracy on real data).
// KNOWN RISK (review 136H, F1): on real data the fit of a window of a few minutes is good to about +-10 ms only (the real lateness is sparse at its floor: overlapping 150 s windows of one recording
// disagree by up to 10.5 ms; the window-alone fit of the 21:59 L1 run (2.75 min) read +184.9 ppm and was up to 25.8 ms from its whole-file fit); lbscore.py fits beats itself and does not use this fit.
// So LeadPull fits over the run window plus 10 min each side, as far as recorded (H10Slice.FIT_MARGIN_MS: 0.3 / 0.0 ms from the whole-file fits on both real runs), and takes the lateness figures
// over the run window's frames only (fit(..., statLo, statHi)). corrected() is not called in the app. NOT RUN ON A DEVICE.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class H10Clock {
    private H10Clock() { }

    static final double FS_NOMINAL = 130.0;
    /** A frame pair whose last-sample gap is more than this far from (samples of the later frame) / 130 Hz is a gap (lost frame, restart, clock jump). */
    static final double GAP_TOL = 0.05;
    /** Frames more than max(EARLY_MIN_MS, 4 x the spread of the block minima) below the provisional line are left out of the envelope (counted as early). */
    static final double EARLY_MIN_MS = 40.0;
    static final int MIN_FRAMES = 4;

    static final class Fit {
        boolean ok; String why = "";
        int rows, frames, pairs, gaps, early, hull;
        double fsH10 = Double.NaN, fsPhone = Double.NaN, ppm = Double.NaN;
        /** phone_ms = refMs + a + b * (h10_ns - refNs) / 1e9 (b in phone ms per H10 second). */
        long refNs, refMs; double a = Double.NaN, b = Double.NaN;
        double lateMedMs = Double.NaN, lateP90Ms = Double.NaN, lateMaxMs = Double.NaN;
        /** Review 136H (F1): the lateness figures are over the envelope frames that arrive in [statLo, statHi] (statFrames of them); the fit itself uses every frame. */
        long statLo = Long.MIN_VALUE, statHi = Long.MAX_VALUE; int statFrames;
        /** Per frame: first row, rows, the last row's H10 time, the arrival, the lateness (negative for a frame left out as early). */
        int[] fStart = new int[0], fLen = new int[0]; long[] fLastNs = new long[0], fArrMs = new long[0]; double[] lateMs = new double[0];
    }

    /** Fits rows 0..n-1 (phone_ms, sample_time_ns, in file order). Never throws; ok = false with why when it cannot. */
    static Fit fit(long[] phoneMs, long[] sampleNs, int n) { return fit(phoneMs, sampleNs, n, Long.MIN_VALUE, Long.MAX_VALUE); }
    /** The same; the lateness median / p90 / max only over the frames that arrive in [statLo, statHi] (phone ms; the run's slice window), while the envelope is fitted on every frame. */
    static Fit fit(long[] phoneMs, long[] sampleNs, int n, long statLo, long statHi) {
        Fit f = new Fit(); f.statLo = statLo; f.statHi = statHi;
        try { fitInto(f, phoneMs, sampleNs, n); }
        catch (Throwable t) { f.ok = false; f.why = "error " + t.getClass().getSimpleName(); }
        return f;
    }

    private static void fitInto(Fit f, long[] phoneMs, long[] sampleNs, int n) {
        f.rows = Math.max(0, n);
        if (phoneMs == null || sampleNs == null || n <= 0) { f.why = "no rows"; return; }
        // frames
        double step = 1e9 / FS_NOMINAL;
        List<int[]> fr = new ArrayList<>();
        int s0 = 0;
        for (int i = 1; i <= n; i++) {
            boolean cut = i == n || phoneMs[i] != phoneMs[i - 1];
            if (!cut) { long d = sampleNs[i] - sampleNs[i - 1]; cut = d < 0.5 * step || d > 1.5 * step; }
            if (cut) { fr.add(new int[] { s0, i - s0 }); s0 = i; }
        }
        int m = fr.size();
        f.frames = m;
        f.fStart = new int[m]; f.fLen = new int[m]; f.fLastNs = new long[m]; f.fArrMs = new long[m]; f.lateMs = new double[m];
        for (int k = 0; k < m; k++) { int[] q = fr.get(k); f.fStart[k] = q[0]; f.fLen[k] = q[1]; f.fLastNs[k] = sampleNs[q[0] + q[1] - 1]; f.fArrMs[k] = phoneMs[q[0]]; }
        if (m < MIN_FRAMES) { f.why = "too few frames (" + m + ")"; return; }
        // fs on the H10 clock
        long sumN = 0L; double sumDt = 0.0;
        for (int k = 1; k < m; k++) {
            double dt = f.fLastNs[k] - f.fLastNs[k - 1], want = f.fLen[k] * step;
            if (dt > 0 && Math.abs(dt / want - 1.0) < GAP_TOL) { sumN += f.fLen[k]; sumDt += dt; f.pairs++; } else f.gaps++;
        }
        if (f.pairs < 3 || sumDt <= 0) { f.why = "too few unbroken frame pairs (" + f.pairs + ")"; return; }
        f.fsH10 = sumN / (sumDt / 1e9);
        // the points: x = H10 seconds of each frame's last sample, y = arrival ms (both from the first frame)
        f.refNs = f.fLastNs[0]; f.refMs = f.fArrMs[0];
        double[] x = new double[m], y = new double[m];
        for (int k = 0; k < m; k++) { x[k] = (f.fLastNs[k] - f.refNs) / 1e9; y[k] = f.fArrMs[k] - f.refMs; }
        double xmin = x[0], xmax = x[0]; for (int k = 1; k < m; k++) { xmin = Math.min(xmin, x[k]); xmax = Math.max(xmax, x[k]); }
        if (!(xmax - xmin > 1.0)) { f.why = "recording too short"; return; }
        // provisional slope: least squares
        double mx = 0, my = 0; for (int k = 0; k < m; k++) { mx += x[k]; my += y[k]; } mx /= m; my /= m;
        double sxy = 0, sxx = 0; for (int k = 0; k < m; k++) { sxy += (x[k] - mx) * (y[k] - my); sxx += (x[k] - mx) * (x[k] - mx); }
        double b0 = sxx > 0 ? sxy / sxx : 1000.0;
        // block minima over equal stretches of H10 time, Theil-Sen through them
        int nb = Math.max(2, Math.min(64, m / 20));
        int[] best = new int[nb]; Arrays.fill(best, -1);
        double span = xmax - xmin;
        for (int k = 0; k < m; k++) {
            int bi = (int) Math.min(nb - 1, Math.floor((x[k] - xmin) / span * nb));
            if (best[bi] < 0 || y[k] - b0 * x[k] < y[best[bi]] - b0 * x[best[bi]]) best[bi] = k;
        }
        List<Integer> mins = new ArrayList<>(); for (int v : best) if (v >= 0) mins.add(v);
        double b1 = b0;
        if (mins.size() >= 2) {
            List<Double> sl = new ArrayList<>();
            for (int i = 0; i < mins.size(); i++) for (int j = i + 1; j < mins.size(); j++) { double dx = x[mins.get(j)] - x[mins.get(i)]; if (dx > 0) sl.add((y[mins.get(j)] - y[mins.get(i)]) / dx); }
            if (!sl.isEmpty()) b1 = median(sl);
        }
        List<Double> r0 = new ArrayList<>(); for (int v : mins) r0.add(y[v] - b1 * x[v]);
        double a1 = median(r0);
        List<Double> dev = new ArrayList<>(); for (double v : r0) dev.add(Math.abs(v - a1));
        double thr = Math.max(EARLY_MIN_MS, 4.0 * 1.4826 * median(dev));
        // the frames the envelope may rest on
        boolean[] use = new boolean[m]; int nu = 0;
        for (int k = 0; k < m; k++) { use[k] = y[k] - (a1 + b1 * x[k]) >= -thr; if (use[k]) nu++; else f.early++; }
        if (nu < MIN_FRAMES) { f.why = "too few frames on the envelope (" + nu + ")"; return; }
        // lower convex hull of the frames in use (by x, then y), and its edge over the mean x
        Integer[] ord = new Integer[nu]; int c = 0; double xbar = 0;
        for (int k = 0; k < m; k++) if (use[k]) { ord[c++] = k; xbar += x[k]; }
        xbar /= nu;
        final double[] fx = x, fy = y;
        Arrays.sort(ord, (p, q) -> fx[p] != fx[q] ? Double.compare(fx[p], fx[q]) : Double.compare(fy[p], fy[q]));
        int[] h = new int[nu]; int hn = 0;
        for (int i = 0; i < nu; i++) {
            int p = ord[i];
            if (hn > 0 && x[h[hn - 1]] == x[p]) continue;      // same H10 time: the lower one is already in
            while (hn >= 2 && cross(x, y, h[hn - 2], h[hn - 1], p) <= 0) hn--;
            h[hn++] = p;
        }
        f.hull = hn;
        if (hn < 2) { f.why = "no envelope (one H10 time)"; return; }
        int e = 0; while (e < hn - 2 && x[h[e + 1]] < xbar) e++;
        int p1 = h[e], p2 = h[e + 1];
        double b = (y[p2] - y[p1]) / (x[p2] - x[p1]), a = y[p1] - b * x[p1];
        if (!(b > 0)) { f.why = "envelope slope not positive"; return; }
        f.a = a; f.b = b;
        f.fsPhone = f.fsH10 * 1000.0 / b;
        f.ppm = (b / 1000.0 - 1.0) * 1e6;
        List<Double> late = new ArrayList<>();
        double mxl = 0;
        for (int k = 0; k < m; k++) { f.lateMs[k] = y[k] - (a + b * x[k]); if (use[k] && f.fArrMs[k] >= f.statLo && f.fArrMs[k] <= f.statHi) { late.add(f.lateMs[k]); mxl = Math.max(mxl, f.lateMs[k]); } }
        f.statFrames = late.size();
        f.lateMedMs = median(late); f.lateP90Ms = quantile(late, 0.90); f.lateMaxMs = late.isEmpty() ? Double.NaN : mxl;
        f.ok = true;
    }

    /** The corrected phone time (ms) of rows 0..n-1 of the fitted rows; NaN for every row when the fit is not ok. */
    static double[] corrected(Fit f, int n) {
        double[] t = new double[Math.max(0, n)];
        Arrays.fill(t, Double.NaN);
        if (f == null || !f.ok) return t;
        double perSample = f.b / f.fsH10;      // phone ms per sample (= 1000 / fsPhone)
        for (int k = 0; k < f.fStart.length; k++) {
            double anchor = f.refMs + f.a + f.b * ((f.fLastNs[k] - f.refNs) / 1e9);
            int s = f.fStart[k], len = f.fLen[k];
            for (int i = 0; i < len; i++) { int row = s + i; if (row < t.length) t[row] = anchor - (len - 1 - i) * perSample; }
        }
        return t;
    }

    private static double cross(double[] x, double[] y, int o, int a, int b) { return (x[a] - x[o]) * (y[b] - y[o]) - (y[a] - y[o]) * (x[b] - x[o]); }
    static double median(List<Double> v) { return quantile(v, 0.5); }
    static double quantile(List<Double> v, double q) {
        if (v == null || v.isEmpty()) return Double.NaN;
        double[] s = new double[v.size()]; for (int i = 0; i < s.length; i++) s[i] = v.get(i); Arrays.sort(s);
        double pos = q * (s.length - 1); int lo = (int) Math.floor(pos), hi = (int) Math.ceil(pos);
        return s[lo] + (s[hi] - s[lo]) * (pos - lo);
    }
}
