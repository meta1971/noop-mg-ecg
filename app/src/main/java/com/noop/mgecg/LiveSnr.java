package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (C3) NEW. SNR CUE: the live signal-to-noise of the reading from first contact, the measure that predicts the strap's 'unreadable' (result 2) on body
//   readings (ECGCONTACT 19 Dec, s146.5: SNR < 12 -> result 2 in 40 / 40; SNR >= 30 -> result 2 in 0 / 197; 50 % point 16.3; AUC 0.986). Pure Java (no Android), tested off the phone.
//   DISPLAY ONLY: nothing is stored, sent, stopped or exported; EcgPage shows one cue ('Probably unreadable: relax your hand and rest your forearm', decided at 20 s from contact) merged with the early cue (EarlyCue).
// THE DEFINITION (ECGCONTACT build2.py / a1b.py, ported step by step): from the first frame with >= 450 lead-on samples (contact), over the window from it:
//   bad = lead-off (tag bit 7 clear), fast recovery (bit 6) or rail (|count| >= 126976); bad samples linearly interpolated; R peaks by ECGX lib.detect (8-25 Hz zero-phase band, 80-ms mean of
//   |gradient|, local threshold 0.35 x the 99.5th percentile over 15 s, peaks 0.3 s apart, polarity from the 0.5-40 Hz trace, apex there); e = 0.5-40 Hz zero-phase; xn = 50 / 100 / 150 Hz
//   notches (Q 10, zero-phase); beats -250..+450 ms (no bad sample inside) -> the median template of xn (level = median of its first 100 ms) and of e; R-S = max - min of the e template;
//   residual = xn minus the template scaled per beat (least squares over +-100 ms of R, 0.3-2.0); 15-40 Hz zero-phase residual rms per frame (>= 250 good samples), median over the frames;
//   SNR = R-S / that rms. Every filter is scipy's (Butterworth order 2 band-passes as two sections, iirnotch), filtfilt with odd padding and steady-state start (padlen 15 / 9).
// LIVE: the window is contact to 20 s (tried again each frame to 23 s when it has too few beats); decided once; SNR < 12 -> low (cue 'Probably unreadable: relax your hand and rest your
//   forearm'). The strap's verdict ends it. (Audit C3: the research SNR is the first 32 s from contact; the cue waits to 20 s, see DECIDE_S.)
// Held body readings (377, ECGCONTACT Yread): this code over the agent's own 32-s window is on the same side of 12 in 98.7 %, of 30 in 97.6 %, of both in 96.3 % (BUILD_REPORT 0.147.0);
//   the live 20-s value: same side of 12 in 97.1 % (the cue uses 12 only).

final class LiveSnr {
    static final double FS = 500.0, LOW = 12.0, HIGH = 30.0;
    /** Decided once at 20 s from contact (tried again each frame to 23 s). Basis (held body readings 377, ECGCONTACT Yread, this code): the 20-s value has median ratio 1.00 to the research
     *  32-s SNR; at the cut 12 it cues 37 readings, 35 of them strap result 2 (PPV 0.95), catches 35 of 62 result 2, and sits on the same side of 12 as the research SNR in 97.1 %.
     *  At 12 s the same cut: 32 cues, 30 result 2, 95.8 %; scaling the cut to 10.2 at 12 s: 15 cues, all result 2, but 15 of 62 caught (audit C3: show from 20 s chosen). */
    static final int CONTACT_ON = 450, RAIL = 126976, DECIDE_S = 20, LAST_S = 23, MIN_GOOD = 2500, MIN_BEATS = 5;
    static final int A0 = 125, A1 = 225;      // beat window -250 .. +450 ms
    // scipy butter(2, [lo, hi], 'band', fs=500, output='sos'): {b0, b1, b2, 1, a1, a2} per section
    static final double[][] BP_05_40 = { { 0.04514066794816029, 0.09028133589632058, 0.04514066794816029, 1.0, -1.319138627887857, 0.5005903642577213 }, { 1.0, -2.0, 1.0, 1.0, -1.9911187667380432, 0.991159031285118 } };
    static final double[][] BP_15_40 = { { 0.02008336556421125, 0.0401667311284225, 0.02008336556421125, 1.0, -1.5683276941008661, 0.740934275808766 }, { 1.0, -2.0, 1.0, 1.0, -1.8239300533181375, 0.8655984194515716 } };
    static final double[][] BP_8_25 = { { 0.009884183769069532, 0.019768367538139063, 0.009884183769069532, 1.0, -1.738070250524083, 0.8074498208819249 }, { 1.0, -2.0, 1.0, 1.0, -1.9031643937077067, 0.9155541480081073 } };
    // scipy iirnotch(f, 10, fs=500): b, a
    static final double[][] N50 = { { 0.9695312529087462, -1.5687345203616219, 0.9695312529087462 }, { 1.0, -1.5687345203616219, 0.9390625058174924 } };
    static final double[][] N100 = { { 0.9408092961815945, -0.5814521219720921, 0.9408092961815945 }, { 1.0, -0.5814521219720921, 0.881618592363189 } };
    static final double[][] N150 = { { 0.9136359729862378, 0.5646580846500756, 0.9136359729862378 }, { 1.0, 0.5646580846500756, 0.8272719459724756 } };

    // ---- live state
    private int[] cnt = new int[LAST_S * 500 + 600]; private byte[] tag = new byte[LAST_S * 500 + 600]; private int[] frm = new int[LAST_S * 500 + 600];
    private int n, frameNo, contactFrame = -1; private boolean done;
    private volatile double snr = Double.NaN; private volatile boolean low, decided;
    volatile String log;

    LiveSnr() { reset(); }
    synchronized void reset() { n = 0; frameNo = 0; contactFrame = -1; done = false; snr = Double.NaN; low = false; decided = false; log = null; }
    /** The decided SNR (NaN until decided or when it could not be worked out). */
    double snr() { return snr; }
    /** True once decided with SNR < LOW (until the next reset). */
    boolean low() { return low; }
    boolean decided() { return decided; }
    /** A one-time app-log line when the value is decided (null otherwise); taken once. */
    synchronized String takeLog() { String l = log; log = null; return l; }

    /** One live R16 frame (the whole 1,584-byte frame; the same layout Live500.feedFrame reads): count u16 @32, 3-byte samples from byte 34 (b0 bit 7 lead-on, bit 6 fast recovery,
     *  bits 0-1 and b1 b2 the 18-bit signed count), result byte 23. Status-only or short frames are ignored. */
    void feedFrame(byte[] f) {
        if (f == null || f.length < 34) return;
        int m = (f[32] & 0xFF) | ((f[33] & 0xFF) << 8);
        if (m < 1 || m > 500 || f.length < 34 + 3 * m) return;
        int[] c = new int[m]; byte[] t = new byte[m];
        for (int k = 0; k < m; k++) {
            int b0 = f[34 + 3 * k] & 0xFF, b1 = f[35 + 3 * k] & 0xFF, b2 = f[36 + 3 * k] & 0xFF;
            int raw = ((b0 & 3) << 16) | (b1 << 8) | b2; if ((raw & 0x20000) != 0) raw -= 0x40000;
            c[k] = raw; t[k] = (byte) b0;
        }
        feed(c, t, m, f[23] & 0xFF);
    }

    /** One frame as counts and sample tag bytes; verdict = the frame's result byte (non-zero: the strap decided, nothing more is worked out). */
    synchronized void feed(int[] counts, byte[] tags, int m, int verdict) {
        if (done) return;
        if (verdict != 0) { done = true; return; }
        int on = 0; for (int k = 0; k < m; k++) if ((tags[k] & 0x80) != 0) on++;
        int fno = frameNo++;
        if (contactFrame < 0) { if (on < CONTACT_ON) return; contactFrame = fno; }
        for (int k = 0; k < m && n < cnt.length; k++) { cnt[n] = counts[k]; tag[n] = tags[k]; frm[n] = fno; n++; }
        if (n >= DECIDE_S * 500) {
            double v = snrOf(cnt, tag, frm, Math.min(n, LAST_S * 500));
            if (!Double.isNaN(v) || n >= LAST_S * 500) {
                done = true; decided = true; snr = v; low = !Double.isNaN(v) && v < LOW;
                log = String.format(java.util.Locale.US, "LIVE_SNR snr=%.1f window_s=%.1f low=%s (R-S over the 15-40 Hz residual from contact; < %.0f: likely unreadable)", v, Math.min(n, LAST_S * 500) / FS, low ? "yes" : "no", LOW);
            }
        }
    }

    /** The SNR of the samples [0, len) (counts, tag bytes, frame number per sample: the frames for the per-frame rms), all from contact on. NaN when it cannot be worked out
     *  (under MIN_GOOD good samples, under MIN_BEATS usable beats). */
    static double snrOf(int[] counts, byte[] tags, int[] frame, int len) {
        double[] out = new double[3];
        return snrOf(counts, tags, frame, len, out);
    }

    /** As snrOf; out = {R-S uV, residual rms uV, beats used} (scale 0.0621 uV per count as the agent; the ratio does not depend on it). */
    static double snrOf(int[] counts, byte[] tags, int[] frame, int len, double[] out) {
        int n = len; if (n < MIN_GOOD) return Double.NaN;
        boolean[] bad = new boolean[n]; int good = 0;
        for (int i = 0; i < n; i++) { int t = tags[i] & 0xFF; bad[i] = (t & 0x80) == 0 || (t & 0x40) != 0 || Math.abs(counts[i]) >= RAIL; if (!bad[i]) good++; }
        if (good < MIN_GOOD) return Double.NaN;
        double[] xx = new double[n]; for (int i = 0; i < n; i++) xx[i] = counts[i] * 0.0621;
        double[] xi = interpBad(xx, bad);
        double[] raw = new double[n]; for (int i = 0; i < n; i++) raw[i] = counts[i];
        double[] kS = detect(raw, bad);
        if (kS.length < MIN_BEATS) return Double.NaN;
        double[] e = sosfiltfilt(BP_05_40, xi);
        double[] xn = filtfilt(N150, filtfilt(N100, filtfilt(N50, xi)));
        double[] resid = xn.clone();
        int nb = kS.length; int[] kk = new int[nb]; boolean[] ok = new boolean[nb], okc = new boolean[nb]; int nok = 0;
        for (int i = 0; i < nb; i++) {
            kk[i] = (int) Math.rint(kS[i]); ok[i] = kk[i] - A0 >= 0 && kk[i] + A1 < n; okc[i] = ok[i];
            if (ok[i]) for (int j = kk[i] - A0; j < kk[i] + A1; j++) if (bad[j]) { okc[i] = false; break; }
            if (okc[i]) nok++;
        }
        if (nok < MIN_BEATS) return Double.NaN;
        int L = A0 + A1; double[][] M = new double[nok][], E = new double[nok][]; int r = 0;
        for (int i = 0; i < nb; i++) if (okc[i]) {
            double[] row = java.util.Arrays.copyOfRange(xn, kk[i] - A0, kk[i] + A1); double b = median(java.util.Arrays.copyOf(row, 50)); for (int j = 0; j < L; j++) row[j] -= b; M[r] = row;
            E[r] = java.util.Arrays.copyOfRange(e, kk[i] - A0, kk[i] + A1); r++;
        }
        double[] tm = colMedian(M), te = colMedian(E);
        double tb = median(java.util.Arrays.copyOf(tm, 50)); for (int j = 0; j < L; j++) tm[j] -= tb;
        double mx = -1e300, mn = 1e300; for (double v : te) { mx = Math.max(mx, v); mn = Math.min(mn, v); }
        double rs = mx - mn;
        double tt = 0; for (int j = A0 - 50; j < A0 + 50; j++) tt += tm[j] * tm[j];
        for (int i = 0; i < nb; i++) {
            if (!ok[i]) continue;
            int s0 = kk[i] - A0; double[] seg = java.util.Arrays.copyOfRange(xn, s0, s0 + L); double base = median(java.util.Arrays.copyOf(seg, 50));
            double num = 0; for (int j = A0 - 50; j < A0 + 50; j++) num += (seg[j] - base) * tm[j];
            double a = num / Math.max(tt, 1e-9); a = Math.max(0.3, Math.min(2.0, a));
            for (int j = 0; j < L; j++) resid[s0 + j] -= a * tm[j];
        }
        double[] y = sosfiltfilt(BP_15_40, resid);
        java.util.ArrayList<Double> vals = new java.util.ArrayList<Double>();
        int i0 = 0;
        while (i0 < n) {
            int i1 = i0; double ss = 0; int g = 0;
            while (i1 < n && frame[i1] == frame[i0]) { if (!bad[i1]) { ss += y[i1] * y[i1]; g++; } i1++; }
            if (g >= 250) vals.add(Math.sqrt(ss / g));
            i0 = i1;
        }
        if (vals.isEmpty()) return Double.NaN;
        double[] vv = new double[vals.size()]; for (int i = 0; i < vv.length; i++) vv[i] = vals.get(i);
        double noise = median(vv);
        if (out != null && out.length >= 3) { out[0] = rs; out[1] = noise; out[2] = nok; }
        return noise > 0 ? rs / noise : Double.NaN;
    }

    // ------------------------------------------------------------------ the agent's R detector (ECGX lib.detect, refr 0.30, thr 0.35, band 8-25 Hz, window 15 s)
    static double[] detect(double[] x0, boolean[] bad) {
        int n = x0.length; int good = 0; for (boolean b : bad) if (!b) good++;
        if (good < FS * 5) return new double[0];
        double[] x = interpBad(x0, bad);
        double[] y = sosfiltfilt(BP_8_25, x), w = sosfiltfilt(BP_05_40, x);
        double[] g = new double[n];
        for (int i = 0; i < n; i++) g[i] = Math.abs(n == 1 ? 0 : i == 0 ? y[1] - y[0] : i == n - 1 ? y[n - 1] - y[n - 2] : 0.5 * (y[i + 1] - y[i - 1]));
        int K = (int) (0.08 * FS); double[] e = new double[n];      // np.convolve(|g|, ones(40) / 40, 'same'): e[i] = mean of g[i - 20 .. i + 19]
        double[] cs = new double[n + 1]; for (int i = 0; i < n; i++) cs[i + 1] = cs[i] + g[i];
        for (int i = 0; i < n; i++) { int a = Math.max(0, i - K / 2), b = Math.min(n, i + K - K / 2); e[i] = (cs[b] - cs[a]) / K; }
        for (int i = 0; i < n; i++) if (bad[i]) e[i] = 0;
        int W = (int) (15.0 * FS); double[] th = new double[n];
        for (int a = 0; a < n; a += W / 3) {
            int s0 = Math.max(0, a - W / 2), s1 = Math.min(n, a + W / 2);
            double t = s1 > s0 ? 0.35 * percentile(java.util.Arrays.copyOfRange(e, s0, s1), 99.5) : 0;
            for (int i = a; i < Math.min(n, a + W / 3); i++) th[i] = t;
        }
        int[] pk = findPeaks(e, th, (int) (0.30 * FS));
        if (pk.length == 0) return new double[0];
        int hw = (int) (0.06 * FS);
        double[] pos = new double[pk.length], neg = new double[pk.length];
        for (int q = 0; q < pk.length; q++) {
            int a = Math.max(0, pk[q] - hw), b = Math.min(n, pk[q] + hw); double[] seg = java.util.Arrays.copyOfRange(w, a, b); double md = median(seg.clone());
            double smx = -1e300, smn = 1e300; for (double v : seg) { smx = Math.max(smx, v - md); smn = Math.min(smn, v - md); }
            pos[q] = smx; neg[q] = -smn;
        }
        int pol = median(pos) >= median(neg) ? 1 : -1;
        double[] out = new double[pk.length]; int m = 0;
        for (int p : pk) {
            int a = Math.max(1, p - hw), b = Math.min(n - 1, p + hw); int j = a; double best = -1e300;
            for (int i = a; i < b; i++) if (pol * w[i] > best) { best = pol * w[i]; j = i; }
            double off = 0;
            if (j >= 1 && j < n - 1) { double y0 = pol * w[j - 1], y1 = pol * w[j], y2 = pol * w[j + 1], den = y0 - 2 * y1 + y2; off = den != 0 ? 0.5 * (y0 - y2) / den : 0; off = Math.max(-1, Math.min(1, off)); }
            out[m++] = j + off;
        }
        double[] keep = new double[m]; int k = 0;
        for (int i = 0; i < m; i++) if (i == 0 || out[i] - out[i - 1] > 0.30 * FS * 0.8) keep[k++] = out[i];
        return java.util.Arrays.copyOf(keep, k);
    }

    /** scipy.signal.find_peaks(x, height=th, distance=d): local maxima (a flat top at its middle), height >= th there, then the highest first, dropping others closer than d. */
    static int[] findPeaks(double[] x, double[] th, int d) {
        int n = x.length; int[] pk = new int[n]; int m = 0;
        int i = 1, last = n - 1;
        while (i < last) {
            if (x[i - 1] < x[i]) {
                int ahead = i + 1;
                while (ahead < last && x[ahead] == x[i]) ahead++;
                if (x[ahead] < x[i]) { int mid = (i + ahead - 1) / 2; if (x[mid] >= th[mid]) pk[m++] = mid; i = ahead; }
            }
            i++;
        }
        pk = java.util.Arrays.copyOf(pk, m);
        if (m < 2 || d <= 1) return pk;
        Integer[] ord = new Integer[m]; for (int q = 0; q < m; q++) ord[q] = q;
        final int[] P = pk; final double[] X = x;
        java.util.Arrays.sort(ord, new java.util.Comparator<Integer>() { @Override public int compare(Integer a, Integer b) { int c = Double.compare(X[P[b]], X[P[a]]); return c != 0 ? c : Integer.compare(b, a); } });
        boolean[] keep = new boolean[m]; java.util.Arrays.fill(keep, true);
        for (int q = 0; q < m; q++) {
            int j = ord[q]; if (!keep[j]) continue;
            for (int k = j - 1; k >= 0 && P[j] - P[k] < d; k--) keep[k] = false;
            for (int k = j + 1; k < m && P[k] - P[j] < d; k++) keep[k] = false;
        }
        int[] o = new int[m]; int c = 0; for (int q = 0; q < m; q++) if (keep[q]) o[c++] = P[q];
        return java.util.Arrays.copyOf(o, c);
    }

    // ------------------------------------------------------------------ scipy helpers (filtfilt / sosfiltfilt with odd padding and lfilter_zi start, percentile, median, interp)
    static double[] filtfilt(double[][] ba, double[] x) {
        double[][] sos = { { ba[0][0], ba[0][1], ba[0][2], 1.0, ba[1][1], ba[1][2] } };
        return zeroPhase(sos, x, 9);
    }
    static double[] sosfiltfilt(double[][] sos, double[] x) { return zeroPhase(sos, x, 15); }
    private static double[] zeroPhase(double[][] sos, double[] x, int padlen) {
        int n = x.length; if (n <= padlen) return x.clone();
        double[] ext = new double[n + 2 * padlen];
        for (int i = 0; i < padlen; i++) ext[i] = 2 * x[0] - x[padlen - i];
        System.arraycopy(x, 0, ext, padlen, n);
        for (int i = 0; i < padlen; i++) ext[padlen + n + i] = 2 * x[n - 1] - x[n - 2 - i];
        double[] f = sosfilt(sos, ext, ext[0]);
        double[] rev = new double[f.length]; for (int i = 0; i < f.length; i++) rev[i] = f[f.length - 1 - i];
        double[] b = sosfilt(sos, rev, rev[0]);
        double[] out = new double[n]; for (int i = 0; i < n; i++) out[i] = b[b.length - 1 - (padlen + i)];
        return out;
    }
    /** Direct form II transposed per section, every section started in its steady state for a constant input x0 (scipy sosfilt_zi x x0). */
    static double[] sosfilt(double[][] sos, double[] x, double x0) {
        double[] y = x.clone(); double scale = 1.0;
        for (double[] s : sos) {
            double b0 = s[0], b1 = s[1], b2 = s[2], a1 = s[4], a2 = s[5];
            double dc = (b0 + b1 + b2) / (1 + a1 + a2);
            double z2 = (b2 - a2 * dc) * scale * x0, z1 = (b1 - a1 * dc) * scale * x0 + z2;
            for (int i = 0; i < y.length; i++) { double v = y[i], o = b0 * v + z1; z1 = b1 * v - a1 * o + z2; z2 = b2 * v - a2 * o; y[i] = o; }
            scale *= dc;
        }
        return y;
    }
    static double[] interpBad(double[] x, boolean[] bad) {
        int n = x.length; double[] o = x.clone(); int prev = -1;
        for (int i = 0; i < n; i++) {
            if (bad[i]) continue;
            if (prev < 0) { for (int j = 0; j < i; j++) o[j] = x[i]; }
            else if (i - prev > 1) for (int j = prev + 1; j < i; j++) o[j] = x[prev] + (x[i] - x[prev]) * (j - prev) / (double) (i - prev);
            prev = i;
        }
        if (prev >= 0) for (int j = prev + 1; j < n; j++) o[j] = x[prev];
        return o;
    }
    /** numpy percentile (linear). a is sorted in place. */
    static double percentile(double[] a, double p) {
        if (a.length == 0) return 0; java.util.Arrays.sort(a);
        double r = p / 100.0 * (a.length - 1); int lo = (int) Math.floor(r), hi = Math.min(a.length - 1, lo + 1);
        return a[lo] + (a[hi] - a[lo]) * (r - lo);
    }
    /** numpy median. a is sorted in place. */
    static double median(double[] a) {
        if (a.length == 0) return Double.NaN; java.util.Arrays.sort(a);
        int m = a.length / 2; return a.length % 2 == 1 ? a[m] : 0.5 * (a[m - 1] + a[m]);
    }
    static double[] colMedian(double[][] M) {
        int L = M[0].length, r = M.length; double[] o = new double[L], col = new double[r];
        for (int j = 0; j < L; j++) { for (int i = 0; i < r; i++) col[i] = M[i][j]; o[j] = median(col.clone()); }
        return o;
    }
}
