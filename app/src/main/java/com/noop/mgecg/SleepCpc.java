package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (REM) NEW. SleepCpc, cardiopulmonary coupling (Thomas et al. 2005) from a night of Polar H10 chest ECG, by agent cpcbuild (17 Dec; parity with agent remhrv's method: r 1.000 on its beats, .997 from the raw ECG on 2 nights). Pure (java.util only). OVERNIGHT 1: CLASS_NAME[2] 'very slow swings' (agent cpcpsg: on 185 PhysioNet sleep-lab nights the class was often awake or light sleep, only sometimes dreaming sleep; STABLE_RATIO 1.0 kept, best kappa on all 3 sets). Used by NightCpc (the Rest page card 'HEART-BREATHING COUPLING · H10 · RESEARCH'); nothing stored.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 0.145.x CPC: cardiopulmonary coupling (Thomas et al. 2005) from a night's Polar H10 chest ECG. Pure Java (no Android, no libraries) so it runs on the JVM tests.
 *  Input = R-peak times (s) + R amplitudes (uV) (detectR below finds them in the h10_ecg uV samples), optional artefact mask.
 *  Method = agent remhrv's implementation (17 Dec 2026), constants matched: N-N kept 300-2000 ms and within 20 % of the 11-interval median, R amplitude 200-6000 uV;
 *  N-N and EDR (R amplitude) resampled to 2 Hz (linear; a grid point more than 1.5 s from a kept beat = missing); 1024-sample windows (8.5 min), a window needs >= 80 % valid
 *  samples in both series (missing ones interpolated inside it); Welch 3 x 512 Hann sub-windows, 50 % overlap, linear detrend per sub-window (= scipy csd / coherence);
 *  product = squared coherence x |cross-spectrum|; HFC 0.1-0.4 Hz, LFC 0.01-<0.1 Hz, VLFC 0.0039-<0.01 Hz (band sums); log10(HFC / LFC).
 *  Step 256 samples (2.13 min, Thomas); remhrv used 252 (pass it to analyse for parity). Class per window = dominant band: STABLE (HFC > STABLE_RATIO x LFC and HFC >= VLFC),
 *  WAKE_REM (VLFC above both), else UNSTABLE. RESEARCH display only: not a sleep stage, not checked against a sleep lab. */
public final class SleepCpc {
    private SleepCpc() {}

    public static final double FS = 2.0;                 // resample rate (Hz)
    public static final int WIN = 1024, SUB = 512, SUB_STEP = 256, STEP = 256, STEP_REMHRV = 252;
    public static final double NN_MIN = 300, NN_MAX = 2000, NN_DEV = 0.20; public static final int MED_N = 11;
    public static final double AMP_MIN = 200, AMP_MAX = 6000;
    public static final double GAP_S = 3.0;              // a 2-Hz sample needs a kept beat within GAP_S / 2
    public static final double MIN_COVER = 0.80;
    public static final double HF_LO = 0.1, HF_HI = 0.4, LF_LO = 0.01, LF_HI = 0.1, VLF_LO = 0.0039, VLF_HI = 0.01;
    public static final double STABLE_RATIO = 1.0;       // HFC / LFC above this (and HFC >= VLFC) = stable
    public static final int UNSTABLE = 0, STABLE = 1, WAKE_REM = 2;
    public static final String[] CLASS_NAME = { "unstable", "stable", "very slow swings" };      // OVERNIGHT 1 (agent cpcpsg, 185 sleep-lab nights): the third class is "very slow swings" (was "wake/REM-like": often awake or light sleep, only sometimes dreaming sleep)

    /** One 8.5-min window. hfc / lfc / vlfc = band sums of coherence x |CSD| (ms x uV / Hz units); cohHf / cohLf = cross-power-weighted mean squared coherence in the band
     *  (= hfc / sum |CSD|: near 1 when the band's cross-power is coupled, ~0.3 for unrelated noise with 3 sub-windows); cover = valid share (min of the two series). */
    public static final class Window {
        public double centreS, hfc, lfc, vlfc, logRatio, cohHf, cohLf, cover; public int cls;
    }

    public static final class Night {
        public Window[] windows = new Window[0];
        public int nPossible, nWindows, nStable, nUnstable, nWakeRem, step = STEP;
        public double minStable, minUnstable, minWakeRem, shareStable, shareUnstable, shareWakeRem, coverage, medianLogRatio = Double.NaN, cleanShare;
        /** One log line (all numbers, no words that need translating). */
        public String line() {
            return String.format(java.util.Locale.US, "CPC win=%d/%d cover=%.2f stable=%.0fmin(%.2f) unstable=%.0fmin(%.2f) wakerem=%.0fmin(%.2f) medlog=%.2f clean=%.3f",
                    nWindows, nPossible, coverage, minStable, shareStable, minUnstable, shareUnstable, minWakeRem, shareWakeRem, medianLogRatio, cleanShare);
        }
    }

    /** R peaks: t (s), amp (uV, polarity-corrected 0.5-Hz high-passed trace at the apex), pol = polarity of the longest segment. */
    public static final class Peaks { public double[] t = new double[0], amp = new double[0]; public int pol = 1; }

    // ------------------------------------------------------------------ public API
    /** Whole night, default grid: first beat .. last beat, step 256 (Thomas). */
    public static Night analyse(double[] tR, double[] amp, boolean[] artefact) {
        if (tR == null || tR.length < 2) return new Night();
        return analyse(tR, amp, artefact, Math.floor(tR[0]), tR[tR.length - 1], STEP);
    }

    /** gridStartS .. gridEndS = the 2-Hz grid (remhrv: bed - 30 min .. end + 30 min), step in 2-Hz samples (256 Thomas, 252 remhrv). artefact[i] true = beat i dropped before the N-N are formed. */
    public static Night analyse(double[] tR, double[] amp, boolean[] artefact, double gridStartS, double gridEndS, int step) {
        Night N = new Night(); N.step = step;
        if (tR == null || amp == null || tR.length != amp.length || tR.length < 3 || step < 1 || !(gridEndS > gridStartS)) return N;
        int n0 = tR.length, m = 0; double[] t = new double[n0], a = new double[n0];
        for (int i = 0; i < n0; i++) if ((artefact == null || i >= artefact.length || !artefact[i]) && !Double.isNaN(tR[i]) && !Double.isNaN(amp[i])) { t[m] = tR[i]; a[m] = amp[i]; m++; }
        t = Arrays.copyOf(t, m); a = Arrays.copyOf(a, m);
        boolean[] ok = cleanBeats(t, a);
        int nk = 0; for (boolean b : ok) if (b) nk++;
        N.cleanShare = m == 0 ? 0 : (double) nk / m;
        double[] tc = new double[nk], rc = new double[nk], ac = new double[nk]; int q = 0;
        for (int i = 0; i < m; i++) if (ok[i]) { tc[q] = t[i]; rc[q] = (t[i] - t[i - 1]) * 1000.0; ac[q] = a[i]; q++; }
        int len = (int) Math.ceil((gridEndS - gridStartS) * FS - 1e-9);
        if (len <= WIN || nk < 2) { return N; }
        double[] nn2 = resample(tc, rc, gridStartS, len), ed2 = resample(tc, ac, gridStartS, len);
        List<Window> out = new ArrayList<>(); int possible = 0;
        double[] x = new double[WIN], y = new double[WIN];
        for (int s = 0; s < len - WIN; s += step) {          // = python range(0, len - 1024, step)
            possible++;
            double cx = fill(nn2, s, x), cy = fill(ed2, s, y);
            if (cx < MIN_COVER || cy < MIN_COVER) continue;
            Window w = window(x, y); w.centreS = gridStartS + s / FS + WIN / (2 * FS); w.cover = Math.min(cx, cy);
            out.add(w);
        }
        N.windows = out.toArray(new Window[0]); N.nPossible = possible; N.nWindows = N.windows.length;
        double per = step / FS / 60.0; double[] lr = new double[N.nWindows]; int nl = 0;
        for (Window w : N.windows) { if (w.cls == STABLE) N.nStable++; else if (w.cls == WAKE_REM) N.nWakeRem++; else N.nUnstable++; if (!Double.isNaN(w.logRatio) && !Double.isInfinite(w.logRatio)) lr[nl++] = w.logRatio; }
        N.minStable = N.nStable * per; N.minUnstable = N.nUnstable * per; N.minWakeRem = N.nWakeRem * per;
        if (N.nWindows > 0) { N.shareStable = (double) N.nStable / N.nWindows; N.shareUnstable = (double) N.nUnstable / N.nWindows; N.shareWakeRem = (double) N.nWakeRem / N.nWindows; }
        N.coverage = possible == 0 ? 0 : (double) N.nWindows / possible;
        if (nl > 0) { double[] s2 = Arrays.copyOf(lr, nl); Arrays.sort(s2); N.medianLogRatio = nl % 2 == 1 ? s2[nl / 2] : 0.5 * (s2[nl / 2 - 1] + s2[nl / 2]); }
        return N;
    }

    /** Kept beats (remhrv): interval to the previous beat 300-2000 ms and within 20 % of the 11-interval running median (edges = nearest), amplitude 200-6000 uV. Beat 0 never kept. */
    public static boolean[] cleanBeats(double[] t, double[] amp) {
        int n = t.length; boolean[] ok = new boolean[n]; if (n < 2) return ok;
        double[] rr = new double[n]; rr[0] = 0; for (int i = 1; i < n; i++) rr[i] = (t[i] - t[i - 1]) * 1000.0;
        int h = MED_N / 2; double[] buf = new double[MED_N];
        for (int i = 1; i < n; i++) {
            double r = rr[i]; if (!(r > NN_MIN && r < NN_MAX) || !(amp[i] > AMP_MIN && amp[i] < AMP_MAX)) continue;
            for (int k = -h; k <= h; k++) buf[k + h] = rr[Math.max(0, Math.min(n - 1, i + k))];
            double[] s = buf.clone(); Arrays.sort(s); double med = s[h];
            ok[i] = Math.abs(r - med) <= NN_DEV * med;
        }
        return ok;
    }

    /** One window's spectra from two gap-filled 1024-sample series (x = N-N ms, y = EDR uV). */
    public static Window window(double[] x, double[] y) {
        int nb = SUB / 2 + 1; double[] pxx = new double[nb], pyy = new double[nb], cre = new double[nb], cim = new double[nb];
        double[] hw = hann(SUB); double wss = 0; for (double v : hw) wss += v * v;
        double[] xr = new double[SUB], xi = new double[SUB], yr = new double[SUB], yi = new double[SUB];
        int nseg = 0;
        for (int o = 0; o + SUB <= x.length; o += SUB_STEP) {
            detrendWin(x, o, hw, xr); detrendWin(y, o, hw, yr); Arrays.fill(xi, 0); Arrays.fill(yi, 0);
            fft(xr, xi); fft(yr, yi);
            for (int k = 0; k < nb; k++) {
                pxx[k] += xr[k] * xr[k] + xi[k] * xi[k]; pyy[k] += yr[k] * yr[k] + yi[k] * yi[k];
                cre[k] += xr[k] * yr[k] + xi[k] * yi[k]; cim[k] += xr[k] * yi[k] - xi[k] * yr[k];      // conj(X) * Y
            }
            nseg++;
        }
        double sc = 1.0 / (FS * wss * nseg); Window w = new Window(); double mh = 0, ml = 0;
        for (int k = 1; k < nb - 1; k++) {                    // DC and Nyquist are outside every band
            double f = k * FS / SUB, sxx = pxx[k], syy = pyy[k], c2 = cre[k] * cre[k] + cim[k] * cim[k];
            double coh = sxx > 0 && syy > 0 ? c2 / (sxx * syy) : 0, mag = 2 * sc * Math.sqrt(c2), p = coh * mag;
            if (f >= HF_LO && f <= HF_HI) { w.hfc += p; mh += mag; }
            else if (f >= LF_LO && f < LF_HI) { w.lfc += p; ml += mag; }
            else if (f >= VLF_LO && f < VLF_HI) w.vlfc += p;
        }
        w.cohHf = mh > 0 ? w.hfc / mh : 0; w.cohLf = ml > 0 ? w.lfc / ml : 0;
        w.logRatio = w.hfc > 0 && w.lfc > 0 ? Math.log10(w.hfc / w.lfc) : Double.NaN;
        w.cls = w.vlfc > w.hfc && w.vlfc > w.lfc ? WAKE_REM : (w.hfc > STABLE_RATIO * w.lfc && w.hfc >= w.vlfc ? STABLE : UNSTABLE);
        return w;
    }

    // ------------------------------------------------------------------ R peaks from the h10_ecg uV samples
    /** h10_ecg_<s>.csv time axis: sample_time_ns on the phone clock (offset = min(phone_ms / 1000 - sample_time_ns / 1e9)), seconds. */
    public static double[] h10TimeAxis(long[] phoneMs, long[] sampleTimeNs) {
        int n = Math.min(phoneMs.length, sampleTimeNs.length); double off = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) off = Math.min(off, phoneMs[i] / 1000.0 - sampleTimeNs[i] / 1e9);
        double[] t = new double[n]; for (int i = 0; i < n; i++) t[i] = sampleTimeNs[i] / 1e9 + off; return t;
    }

    /** Simple robust R detector (port of agent h10ecg's detector 1): per gap-free stretch (a step > 50 ms or <= 0 splits; a stretch < 5 s gives nothing): Butterworth-2 band 5-25 Hz
     *  (filtfilt), squared derivative, 100-ms moving mean, threshold 0.22 x the 10-s median of the 2-s maximum, peaks >= 0.27 s apart (highest first); polarity = sign with the larger
     *  median excursion of the 0.5-Hz high-passed trace; apex = its argmax within +-62 ms, parabolic time. amp = high-passed value at the apex (uV). */
    public static Peaks detectR(double[] t, double[] uV) {
        Peaks P = new Peaks(); if (t == null || uV == null || t.length != uV.length || t.length < 10) return P;
        int n = t.length; double[] ot = new double[n / 50 + 16], oa = new double[ot.length]; int m = 0, bestLen = 0;
        int a = 0;
        while (a < n) {
            int b = a + 1; while (b < n && t[b] - t[b - 1] > 0 && t[b] - t[b - 1] <= 0.05) b++;
            if (t[b - 1] - t[a] >= 5.0 && b - a >= 50) {
                int[] pol = new int[1]; double[][] r = segPeaks(t, uV, a, b, pol);
                if (m + r[0].length > ot.length) { ot = Arrays.copyOf(ot, (m + r[0].length) * 2); oa = Arrays.copyOf(oa, ot.length); }
                System.arraycopy(r[0], 0, ot, m, r[0].length); System.arraycopy(r[1], 0, oa, m, r[1].length); m += r[0].length;
                if (b - a > bestLen) { bestLen = b - a; P.pol = pol[0]; }
            }
            a = b;
        }
        P.t = Arrays.copyOf(ot, m); P.amp = Arrays.copyOf(oa, m); return P;
    }

    private static double[][] segPeaks(double[] tt, double[] v, int a, int b, int[] polOut) {
        int n = b - a; double fs = (n - 1) / (tt[b - 1] - tt[a]);
        double[] x = Arrays.copyOfRange(v, a, b);
        double[] hp = filtfilt(x, biquad(0.5, fs, true));
        double[] bp = filtfilt(filtfilt(x, biquad(5, fs, true)), biquad(Math.min(25, 0.45 * fs), fs, false));
        double[] e = new double[n]; for (int i = 0; i < n; i++) { double d = i == 0 ? 0 : bp[i] - bp[i - 1]; e[i] = d * d; }
        int w = Math.max(1, (int) (0.10 * fs)); double[] ei = new double[n]; int lo = -(w / 2);
        // centred moving mean (numpy convolve 'same'): ei[i] = mean of e[i - w/2 .. i - w/2 + w - 1], zeros outside
        double[] cs = new double[n + 1]; for (int i = 0; i < n; i++) cs[i + 1] = cs[i] + e[i];
        for (int i = 0; i < n; i++) { int p = Math.max(0, i + lo), q = Math.min(n, i + lo + w); ei[i] = (cs[q] - cs[p]) / w; }
        // threshold: 0.5-s blocks; 2-s max (4 blocks) ; 10-s median of that (20 blocks)
        int B = Math.max(1, (int) Math.round(fs / 2)); int nbk = (n + B - 1) / B; double[] bm = new double[nbk];
        for (int j = 0; j < nbk; j++) { double mx = 0; for (int i = j * B; i < Math.min(n, (j + 1) * B); i++) mx = Math.max(mx, ei[i]); bm[j] = mx; }
        double[] rm = new double[nbk]; for (int j = 0; j < nbk; j++) { double mx = 0; for (int k = Math.max(0, j - 2); k <= Math.min(nbk - 1, j + 1); k++) mx = Math.max(mx, bm[k]); rm[j] = mx; }
        double[] thr = new double[nbk]; double[] wb = new double[20];
        for (int j = 0; j < nbk; j++) { int p = Math.max(0, j - 10), q = Math.min(nbk, j + 10), c = 0; for (int k = p; k < q; k++) wb[c++] = rm[k]; double[] s = Arrays.copyOf(wb, c); Arrays.sort(s); thr[j] = 0.22 * s[c / 2]; }
        List<Integer> cand = new ArrayList<>();
        for (int i = 1; i < n - 1; i++) if (ei[i] > thr[i / B] && ei[i] > ei[i - 1] && ei[i] >= ei[i + 1]) cand.add(i);
        Integer[] ord = cand.toArray(new Integer[0]); final double[] eF = ei;
        Arrays.sort(ord, (p, q) -> Double.compare(eF[q], eF[p]));
        int dist = (int) (0.27 * fs); boolean[] taken = new boolean[n]; List<Integer> kept = new ArrayList<>();
        for (int i : ord) { boolean near = false; for (int k = Math.max(0, i - dist + 1); k <= Math.min(n - 1, i + dist - 1); k++) if (taken[k]) { near = true; break; } if (!near) { taken[i] = true; kept.add(i); } }
        java.util.Collections.sort(kept);
        int r = Math.max(1, (int) Math.round(0.062 * fs)); int nk = kept.size();
        if (nk < 5) { polOut[0] = 1; return new double[][] { new double[0], new double[0] }; }
        double[] mx = new double[nk], mn = new double[nk];
        for (int q = 0; q < nk; q++) { int c = kept.get(q); double hi = -1e300, lo2 = 1e300; for (int k = Math.max(0, c - r); k <= Math.min(n - 1, c + r); k++) { hi = Math.max(hi, hp[k]); lo2 = Math.min(lo2, hp[k]); } mx[q] = hi; mn[q] = -lo2; }
        int pol = median(mx) >= median(mn) ? 1 : -1; polOut[0] = pol;
        double[] ot = new double[nk], oa = new double[nk]; int m = 0, last = -1;
        for (int q = 0; q < nk; q++) {
            int c = kept.get(q), best = Math.max(0, c - r); for (int k = Math.max(0, c - r); k <= Math.min(n - 1, c + r); k++) if (pol * hp[k] > pol * hp[best]) best = k;
            if (best == last) continue; last = best;
            int bb = Math.max(1, Math.min(n - 2, best)); double y0 = pol * hp[bb - 1], y1 = pol * hp[bb], y2 = pol * hp[bb + 1], den = y0 - 2 * y1 + y2;
            double d = Math.abs(den) > 1e-9 ? 0.5 * (y0 - y2) / den : 0; d = Math.max(-0.5, Math.min(0.5, d));
            double tb = d >= 0 ? tt[a + bb] + d * (tt[a + bb + 1] - tt[a + bb]) : tt[a + bb] + d * (tt[a + bb] - tt[a + bb - 1]);
            ot[m] = tb; oa[m] = pol * hp[best]; m++;
        }
        return new double[][] { Arrays.copyOf(ot, m), Arrays.copyOf(oa, m) };
    }

    // ------------------------------------------------------------------ helpers
    /** 2-Hz grid from gridStart, len samples; NaN where no kept beat lies within GAP_S / 2 or outside the beats (= remhrv resample). */
    static double[] resample(double[] t, double[] v, double g0, int len) {
        double[] y = new double[len]; int n = t.length, k = 0;
        for (int i = 0; i < len; i++) {
            double g = g0 + i / FS;
            if (n < 2 || g < t[0] || g > t[n - 1]) { y[i] = Double.NaN; continue; }
            while (k < n && t[k] < g) k++;                    // t[k-1] < g <= t[k]
            int k1 = Math.min(k, n - 1), k0 = Math.max(k - 1, 0);
            if (Math.min(Math.abs(g - t[k0]), Math.abs(t[k1] - g)) > GAP_S / 2) { y[i] = Double.NaN; continue; }
            y[i] = k1 == k0 || t[k1] == t[k0] ? v[k1] : v[k0] + (v[k1] - v[k0]) * (g - t[k0]) / (t[k1] - t[k0]);
        }
        return y;
    }

    /** Copies src[s .. s + WIN) into dst with missing samples linearly interpolated (ends held); returns the valid share. */
    static double fill(double[] src, int s, double[] dst) {
        int nv = 0, last = -1;
        for (int i = 0; i < WIN; i++) {
            double v = src[s + i];
            if (Double.isNaN(v)) continue;
            if (last < 0) for (int j = 0; j < i; j++) dst[j] = v;
            else for (int j = last + 1; j < i; j++) dst[j] = dst[last] + (v - dst[last]) * (j - last) / (double) (i - last);
            dst[i] = v; last = i; nv++;
        }
        if (last < 0) return 0;
        for (int j = last + 1; j < WIN; j++) dst[j] = dst[last];
        return nv / (double) WIN;
    }

    /** Periodic Hann (scipy get_window('hann', n)). */
    static double[] hann(int n) { double[] w = new double[n]; for (int i = 0; i < n; i++) w[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / n); return w; }

    /** out = (x[o .. o + SUB) minus its least-squares line) x window. */
    static void detrendWin(double[] x, int o, double[] w, double[] out) {
        int n = w.length; double mt = (n - 1) / 2.0, sx = 0, stt = 0, stx = 0;
        for (int i = 0; i < n; i++) sx += x[o + i];
        double mx = sx / n;
        for (int i = 0; i < n; i++) { double dt = i - mt; stt += dt * dt; stx += dt * (x[o + i] - mx); }
        double b = stx / stt;
        for (int i = 0; i < n; i++) out[i] = (x[o + i] - mx - b * (i - mt)) * w[i];
    }

    /** In-place iterative radix-2 FFT (forward, e^-i); length must be a power of two. */
    public static void fft(double[] re, double[] im) {
        int n = re.length; if (n != im.length || Integer.bitCount(n) != 1) throw new IllegalArgumentException("fft length " + n);
        for (int i = 1, j = 0; i < n; i++) { int bit = n >> 1; for (; (j & bit) != 0; bit >>= 1) j ^= bit; j ^= bit; if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; } }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len, wr = Math.cos(ang), wi = Math.sin(ang); int h = len >> 1;
            for (int i = 0; i < n; i += len) {
                double cr = 1, ci = 0;
                for (int k = 0; k < h; k++) {
                    int p = i + k, q = p + h; double xr = re[q] * cr - im[q] * ci, xi = re[q] * ci + im[q] * cr;
                    re[q] = re[p] - xr; im[q] = im[p] - xi; re[p] += xr; im[p] += xi;
                    double nr = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = nr;
                }
            }
        }
    }

    /** Butterworth 2nd-order biquad {b0, b1, b2, a1, a2} (bilinear, pre-warped). */
    static double[] biquad(double fc, double fs, boolean high) {
        double K = Math.tan(Math.PI * fc / fs), s2 = Math.sqrt(2), nrm = 1 / (1 + s2 * K + K * K);
        double a1 = 2 * (K * K - 1) * nrm, a2 = (1 - s2 * K + K * K) * nrm;
        return high ? new double[] { nrm, -2 * nrm, nrm, a1, a2 } : new double[] { K * K * nrm, 2 * K * K * nrm, K * K * nrm, a1, a2 };
    }

    /** Zero-phase: forward then backward, odd-reflection padding (3 s or n - 1), steady-state start. */
    static double[] filtfilt(double[] x, double[] c) {
        int n = x.length, pad = Math.min(n - 1, 390); double[] e = new double[n + 2 * pad];
        for (int i = 0; i < pad; i++) { e[i] = 2 * x[0] - x[pad - i]; e[n + pad + i] = 2 * x[n - 1] - x[n - 2 - i]; }
        System.arraycopy(x, 0, e, pad, n);
        run(e, c); reverse(e); run(e, c); reverse(e);
        return Arrays.copyOfRange(e, pad, pad + n);
    }

    private static void run(double[] e, double[] c) {
        double b0 = c[0], b1 = c[1], b2 = c[2], a1 = c[3], a2 = c[4], u = e[0], ys = u * (b0 + b1 + b2) / (1 + a1 + a2);
        double z2 = b2 * u - a2 * ys, z1 = b1 * u - a1 * ys + z2;
        for (int i = 0; i < e.length; i++) { double xi = e[i], yi = b0 * xi + z1; z1 = b1 * xi - a1 * yi + z2; z2 = b2 * xi - a2 * yi; e[i] = yi; }
    }

    private static void reverse(double[] w) { for (int i = 0, j = w.length - 1; i < j; i++, j--) { double t = w[i]; w[i] = w[j]; w[j] = t; } }

    static double median(double[] x) { if (x.length == 0) return Double.NaN; double[] s = x.clone(); Arrays.sort(s); int n = s.length; return n % 2 == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]); }
}
