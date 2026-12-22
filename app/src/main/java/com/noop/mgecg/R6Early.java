package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (H) NEW. EARLY RESULT-6 FLAG, RESEARCH ONLY (agent DETMAX options 1-2). A MAX30001-style R-to-R detector rebuilt on the reading's stored stream head
//   (Strip.headUv, the strap's 118 clock: ms of stream sample k = 541 + 2k - 2(c - 1)), ported from DETMAX scripts/lib.py + maxsm.c + early.py: 125 Hz on the strap's 8-ms grid (tick m =
//   strap ms 8m = stream position 4m + c - 272; NaN filled linearly; causal 45 Hz Butterworth-4 anti-alias; half-sample average), a causal 5-25 Hz Butterworth-2 band-pass from tick
//   max(first, 68), the Pan-Tompkins five-point derivative, squaring, an 8-tick (64 ms) moving integration; on the integrator's local maxima a detection needs >= (k + 1) / 16 of the
//   running peak average (k = 2) outside the hold-off max(HOFF 32 ticks, RHSF 3 / 8 x the interval average), moved to the highest local maximum within 8 ticks; PAVG 8, RAVG 2; start
//   3 s, PA0 = the median of four 0.5-s block maxima (DETMAX's 'even' configuration, the one chosen on the even half and tested on the odd half: k 2, HOFF 32, RHSF 3, RAVG 2, PAVG 8,
//   WNDW 8, start 3 s, no search-back). Detection time = 8 x tick - 128 ms (R-up) / 104 ms (R-down), DETMAX's latency fit. Extras = detections in [6100, 30289) strap ms with no
//   fiducial of OUR beats within 60 ms, the fiducials as StrapDecode.window makes them (EcgR16Analyzer.peaks on the unbroken contact stretch of the head around 7000 ms, DETMAX's proxy B,
//   strapMs + FID_UP_MS / FID_DOWN_MS), and only inside that beat span; no line when the stretch does not run through the window (as DETMAX's reading set: window ok, n1 countable).
//   2 or more extras = the research line R6_EARLY ('strap likely double-counting, result 6 likely') with the time it would have fired. NOT shown to the user: a log line only, scored
//   later against the strap's verdict, which the line carries. Pure Java (no Android).
// FILE VERSION 0.148.0 (21 Dec 2026): (H) FIX ROUND F1 (SMOKE148 issue 1, REVIEW148C S8): the first version matched against Strip.beats (only quality-3 stretches of >= 5 s), so
//   every rebuild beat where the app had no beat counted as an extra (543 / 606 readings fired; DETMAX's set result 1: 233 / 240). Now the window fiducials, DETMAX's exact pipeline and
//   latency, and only inside the beat span (rates on DETMAX's 289-reading set: BUILDER148 REPORT.md, FIX ROUND).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class R6Early {
    private R6Early() {}

    static final int K = 2, HOFF = 32, RHSF = 3, RAVG = 2, PAVG = 8, WNDW = 8, START_TICK = 375, M0_MIN = 68, SETTLE_TICKS = 63, PA0_TICKS = 248;
    static final double FROM_MS = 6100, TO_MS = 30289, MATCH_MS = 60, PROXY_B_MS = 7000, LAT_UP_MS = 128, LAT_DOWN_MS = 104;
    static final double FROM_S = FROM_MS / 1000.0, TO_S = 30.3, MATCH_S = MATCH_MS / 1000.0;
    static final int EXTRAS_MIN = 2;
    /** scipy.signal.butter(4, 45, fs=500, output='sos') (the anti-alias of DETMAX ticks125), b0 b1 b2 a1 a2 per section. */
    static final double[][] AA = { { 0.0033628151286823928, 0.0067256302573647855, 0.0033628151286823928, -1.1295059120217161, 0.33775737827235996 },
                                   { 1.0, 2.0, 1.0, -1.401313635492332, 0.6596793652882532 } };
    /** scipy.signal.butter(2, [5, 25], btype='band', fs=125, output='sos') (DETMAX mwi125, band 5-25 Hz). */
    static final double[][] BP = { { 0.14532388387704245, 0.2906477677540849, 0.14532388387704245, -0.5517527876574595, 0.34142383834834245 },
                                   { 1.0, -2.0, 1.0, -1.6701821290166798, 0.7390363470310124 } };

    static final class Result { int rebuilt, extras, fids; double callS = Double.NaN; boolean flag; }

    /** The flag on a strip (headUv, headFlag, leadOnC); inverted = the analysis found the lead upside down (latency and fiducial offset). null when the head has no unbroken stretch
     *  through the window (no line then). Never throws. */
    static Result of(EcgR16Analyzer.Strip s, boolean inverted) {
        try { return of0(s, inverted); } catch (RuntimeException e) { return null; }
    }

    /** scipy sosfilt: direct form II transposed, zero initial state. */
    static double[] sosfilt(double[][] sos, double[] x) {
        double[] y = Arrays.copyOf(x, x.length);
        for (double[] q : sos) { double z1 = 0, z2 = 0; for (int i = 0; i < y.length; i++) { double in = y[i], out = q[0] * in + z1; z1 = q[1] * in - q[3] * out + z2; z2 = q[2] * in - q[4] * out; y[i] = out; } }
        return y;
    }

    /** DETMAX ticks125: {y (NaN where no tick), first valid tick} or null. */
    static Object[] ticks125(double[] h, int c) {
        int n = h.length; double[] x = Arrays.copyOf(h, n); int first = -1, last = -1;
        for (int i = 0; i < n; i++) if (!Double.isNaN(x[i])) { if (first < 0) first = i; last = i; }
        if (first < 0) return null;
        int prev = -1;
        for (int i = 0; i < n; i++) {
            if (!Double.isNaN(x[i])) { prev = i; continue; }
            if (i < first) { x[i] = h[first]; continue; }
            if (i > last) { x[i] = h[last]; continue; }
            int nx = i; while (Double.isNaN(h[nx])) nx++;
            x[i] = h[prev] + (h[nx] - h[prev]) * (i - prev) / (double) (nx - prev);
        }
        double x0 = x[0]; for (int i = 0; i < n; i++) x[i] -= x0;
        double[] z = sosfilt(AA, x);
        int m0 = Math.max(0, (int) Math.ceil((272 - c) / 4.0)), m1 = Math.floorDiv(n - 1 - c + 271, 4);
        if (m1 < m0) return null;
        double[] y = new double[m1 + 1]; Arrays.fill(y, Double.NaN); int mf = -1;
        for (int m = m0; m <= m1; m++) { int k = 4 * m + c - 272; if (k >= 0 && k + 1 < n) { y[m] = 0.5 * (z[k] + z[k + 1]); if (mf < 0) mf = m; } }
        return mf < 0 ? null : new Object[] { y, mf };
    }

    /** DETMAX mwi125 from tick m0: the moving-window integral (0 before m0). */
    static double[] mwi(double[] y, int m0, int w) {
        int n = y.length - m0; if (n <= 0) return new double[y.length];
        double[] v = new double[n]; double v0 = y[m0]; for (int i = 0; i < n; i++) { double d = y[m0 + i] - v0; v[i] = Double.isNaN(d) ? 0 : d; }
        double[] b = sosfilt(BP, v), sq = new double[n];
        for (int i = 4; i < n; i++) { double d = (2 * b[i] + b[i - 1] - b[i - 3] - 2 * b[i - 4]) / 8.0; sq[i] = d * d; }
        double[] cs = new double[n + 1]; for (int i = 0; i < n; i++) cs[i + 1] = cs[i] + sq[i];
        double[] out = new double[y.length]; for (int i = 0; i < n; i++) { int lo = Math.max(0, i - w + 1); out[m0 + i] = (cs[i + 1] - cs[lo]) / w; }
        return out;
    }

    /** maxsm.c (search-back off): detections (tick indices) on the local maxima pt / pv from tstart. */
    static List<Integer> maxsm(int[] pt, double[] pv, int tstart, double pa0) {
        List<Integer> out = new ArrayList<>(); double pa = pa0, ia = 0; int last = -1000000, i = 0, npk = pt.length;
        while (i < npk) {
            int t = pt[i];
            if (t < tstart) { i++; continue; }
            int hold = HOFF; if (RHSF > 0 && ia > 0) { int dyn = (int) (RHSF * ia / 8.0); if (dyn > hold) hold = dyn; }
            double thr = (K + 1) * pa / 16.0;
            if (!out.isEmpty() && t - last < hold) { i++; continue; }
            if (pv[i] < thr) { i++; continue; }
            int best = i; for (int j = i + 1; j < npk && pt[j] - t <= WNDW; j++) if (pv[j] > pv[best]) best = j;
            int tb = pt[best];
            pa = (pv[best] + (PAVG - 1) * pa) / PAVG;
            if (!out.isEmpty()) { double iv = tb - last; ia = ia <= 0 ? iv : (iv + (RAVG - 1) * ia) / RAVG; }
            last = tb; out.add(tb); i = best + 1;
        }
        return out;
    }

    /** Our beats' fiducials (strap ms) on the unbroken stretch of the head around PROXY_B_MS, as StrapDecode.window; null when the stretch does not run through the window. */
    static double[] fiducials(EcgR16Analyzer.Strip s, boolean inverted) {
        int c = s.leadOnC; double[] x = s.headUv; byte[] hf = s.headFlag; int n = x == null || hf == null ? 0 : Math.min(x.length, hf.length), FS = StrapDecode.FS;
        int kb = (int) Math.round(StrapDecode.streamAt(PROXY_B_MS, c));
        if (kb < 0 || kb >= n || hf[kb] != 0) return null;
        int a = kb, z = kb; while (a > 0 && hf[a - 1] == 0) a--; while (z < n && hf[z] == 0) z++;
        int k0 = a + FS, k1 = Math.min(z, kb + 120 * FS); if (kb - k0 < FS / 2) k0 = Math.max(a, kb - FS / 2);
        if (k1 - k0 < 10 * FS) return null;
        if (z < n && StrapDecode.strapMs(z, c) < StrapDecode.n1EndMs(c)) return null;      // the stretch ends inside the window (DETMAX: n1 not countable)
        List<Integer> pk = EcgR16Analyzer.peaks(Arrays.copyOfRange(x, k0, k1));
        double fo = inverted ? StrapDecode.FID_DOWN_MS : StrapDecode.FID_UP_MS; double[] f = new double[pk.size()];
        for (int i = 0; i < f.length; i++) f[i] = StrapDecode.strapMs(k0 + pk.get(i), c) + fo;
        return f;
    }

    private static Result of0(EcgR16Analyzer.Strip s, boolean inverted) {
        if (s == null || s.headUv == null || s.headFlag == null || s.leadOnC < 1) return null;
        double[] fid = fiducials(s, inverted); if (fid == null) return null;
        Object[] tk = ticks125(s.headUv, s.leadOnC); if (tk == null) return null;
        double[] y = (double[]) tk[0]; int m0 = Math.max((Integer) tk[1], M0_MIN);
        if (m0 >= y.length - 2) return null;
        double[] mw = mwi(y, m0, WNDW);
        int na = mw.length - m0;
        int[] pt = new int[Math.max(0, na)]; double[] pv = new double[Math.max(0, na)]; int np = 0;
        for (int i = m0 + 1; i + 1 < mw.length; i++) if (mw[i] > mw[i - 1] && mw[i] >= mw[i + 1]) { pt[np] = i; pv[np] = mw[i]; np++; }
        pt = Arrays.copyOf(pt, np); pv = Arrays.copyOf(pv, np);
        int ts = Math.max(m0 + SETTLE_TICKS, START_TICK); if (ts >= mw.length) return null;
        double pa0;
        if (ts + PA0_TICKS <= mw.length) { double[] bm = new double[4]; for (int q = 0; q < 4; q++) { double m = -Double.MAX_VALUE; for (int t = ts + 62 * q; t < ts + 62 * (q + 1); t++) m = Math.max(m, mw[t]); bm[q] = m; } Arrays.sort(bm); pa0 = (bm[1] + bm[2]) / 2.0; }
        else { pa0 = -Double.MAX_VALUE; for (int t = ts; t < mw.length; t++) pa0 = Math.max(pa0, mw[t]); }
        List<Integer> det = maxsm(pt, pv, ts, pa0);
        double lat = inverted ? LAT_DOWN_MS : LAT_UP_MS;
        Result R = new Result(); R.rebuilt = det.size(); R.fids = fid.length;
        double f0 = fid.length == 0 ? Double.NaN : fid[0] - MATCH_MS, f1 = fid.length == 0 ? Double.NaN : fid[fid.length - 1] + MATCH_MS;
        for (int tb : det) {
            double d = 8.0 * tb - lat;
            if (d < FROM_MS || d >= TO_MS) continue;
            if (fid.length == 0 || d < f0 || d > f1) continue;      // only inside the span of our beats (F1)
            boolean near = false; for (double v : fid) if (Math.abs(v - d) <= MATCH_MS) { near = true; break; }
            if (!near) { R.extras++; if (R.extras == EXTRAS_MIN) R.callS = d / 1000.0; }
        }
        R.flag = R.extras >= EXTRAS_MIN;
        return R;
    }

    /** The research log line (only when flagged), with the strap's verdict code when known (0 = none yet), to score it later. */
    static String line(Result R, int strapResult) {
        if (R == null || !R.flag) return null;
        return String.format(Locale.US, "R6_EARLY extras=%d rebuilt=%d fids=%d window=%.1f-%.1fs call_s=%.1f strap_result=%d research=\"strap likely double-counting, result 6 likely\" shown=no", R.extras, R.rebuilt, R.fids, FROM_S, TO_S, R.callS, strapResult);
    }
}
