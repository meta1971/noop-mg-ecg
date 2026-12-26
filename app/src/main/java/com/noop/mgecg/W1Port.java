package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (Q) T-end caps (agent ECGDELIN option 2): the N2 tangent search stops 200 ms after the T peak (TEND_SEARCH_N) and a tangent that runs more than 120 ms past its point is refused (TEND_MAX_EXTRAP_MS), SixWave.tEnd's own limits; the search ran on into the next beat's P wave (LUDB 106: T end 641 ms against 350). Values on every qtOk record unchanged (ECGDELIN: LUDB 60, QTDB 134).
// FILE VERSION 0.109.0 (3 Dec 2026, X7c): W1's registered averaged-beat QT and T (W1/decision.txt, last two lines; W1/registered.txt R-W1-1).
//   SHIP QT = PC: the app's kept QT windows (EcgR16Analyzer runs / peaks / shape and quality-3 exclusions, EcgIntervals tile corr gate >= 0.60)
//     + X9 level chain per continuous run (pole 0.40 -> 0.02 Hz, zero-phase 50 Hz notch Q30, no HP / LP, Hermite PR-knot baseline)
//     + X9 N2 delineation on the plain mean (QRS onset on a zero-phase LP60 copy; T end = steepest-descent tangent on a zero-phase LP20 copy + 20 ms,
//       search stops at the next QRS onset - 20 ms).
//   SHIP T = PA: the X3 M1b chain (B3's EcgIntervals BASELINE_FIX restored windows, reused, not re-ported) + X9 N3 T height on the same kept beats
//     (QRS edges on the app clean() average of the same beats; T = signed max |MA9(zero-phase LP40 copy) - PR anchor| in J+40 .. min(J+420, 0.62 RR) ms).
// Python reference: W1/w1lib.py chain_signal('x9') + delineate(..., 'n2') for QT; chain_signal('x3b') + delineate(..., 'n3') field T for T.
// Filters reproduce scipy.signal.lfilter exactly (transposed direct form II, zero initial state; zero-phase = forward, reverse, forward, reverse, no padding on
// runs; 100 samples of edge value padded on each end of an averaged beat), so values match w1lib.py to the last bits on the same inputs (X7c/verify.csv).
// Standalone: no Android imports, no static mutable state; every public entry returns NaN instead of throwing.

import java.util.Arrays;
import java.util.List;

public final class W1Port {
    private W1Port() { }

    /** Stored with every QT / T value this class produced (trend: the method step; the stored QT moves about +23..+26 ms vs the 0.108.2 tile). */
    public static final String METHOD_TAG = "W1-PC.PA-1";
    /** Tag for a value that still comes from the 0.108.2 path (fallback or switch off). */
    public static final String METHOD_TAG_0108 = "0108";

    public static final double FS = 500.0, DT = 2.0;
    public static final int PRE = 200, POST = 375, LEN = PRE + POST;
    /** EcgIntervals.windows: beats in the first 1.5 s and last 1.0 s of a run are not cut. */
    public static final int EDGE_START = 750, EDGE_END = 500;
    /** EcgIntervals.analyse tile corr gate: Pearson r vs the median window over R-100..R+450 ms. */
    public static final double TILE_GATE = 0.60;
    public static final int GATE_FROM = PRE - 50, GATE_TO = PRE + 225;
    /** Body strap pole (EcgIntervals.STRAP_HP_FC_HZ) and the pole it is replaced by. */
    public static final double BODY_POLE_HZ = 0.40, TARGET_POLE_HZ = 0.02;
    /** PR knots: R-100 .. R-70 ms (samples p-50 .. p-35 inclusive), placed at p-42.5; knot outlier rule 40 uV vs the 5-knot median. */
    static final int KNOT_K0 = -50, KNOT_K1 = -35;
    static final double KNOT_OUTLIER_UV = 40.0;
    /** Averaged-beat copies: samples of edge value padded on each end before a zero-phase filter. */
    static final int PAD = 100;
    static final int QSM = 3, QN = 3, TSM = 9;
    static final double BIG = 0.25, LOW = 0.04, LPD_HZ = 60.0, ALP_HZ = 40.0, TLP_HZ = 20.0, TOFF_MS = 20.0;
    // 0.149.0 Q begin
    /** 0.149.0 (Q, ECGDELIN option 2): the T-end tangent search ends this many samples (200 ms) after the T peak, and a tangent that meets the baseline more than
     *  TEND_MAX_EXTRAP_MS past its point is refused (NaN): SixWave.tEnd's limits (search last + 100 samples, MAX_EXTRAP_MS 120), not fitted. EcgSegments.fid uses the same two. */
    static final int TEND_SEARCH_N = 100;
    static final double TEND_MAX_EXTRAP_MS = 120.0;
    // 0.149.0 Q end
    public static final int BOOTSTRAPS = 200;
    public static final long SEED = 12345L;

    // ---------------------------------------------------------------- filter primitives (exactly what W1 / X9 scored)

    /** BW2 biquad, bilinear with pre-warp (X9/method.txt sec. 0): {b, a}. */
    static double[][] bw2(boolean low, double fc) {
        double K = Math.tan(Math.PI * fc / FS), q = 1 / Math.sqrt(2), n = 1 / (1 + K / q + K * K);
        double[] b = low ? new double[]{K * K * n, 2 * K * K * n, K * K * n} : new double[]{n, -2 * n, n};
        double[] a = {1, 2 * (K * K - 1) * n, (1 - K / q + K * K) * n};
        return new double[][]{b, a};
    }

    /** 50 Hz notch, Q 30: {b, a}. */
    static double[][] notch() {
        double w = 2 * Math.PI * 50.0 / FS, c = Math.cos(w), al = Math.sin(w) / (2 * 30.0), a0 = 1 + al;
        return new double[][]{{1 / a0, -2 * c / a0, 1 / a0}, {1, -2 * c / a0, (1 - al) / a0}};
    }

    /** scipy.signal.lfilter for 2- or 3-tap b / a: transposed direct form II, zero initial state, coefficients divided by a[0]. */
    static double[] lfilter(double[] b0, double[] a0, double[] x) {
        int m = b0.length;
        double[] b = new double[m], a = new double[m];
        double g = a0[0];
        for (int i = 0; i < m; i++) { b[i] = b0[i] / g; a[i] = a0[i] / g; }
        double[] y = new double[x.length];
        if (m == 3) {
            double z0 = 0, z1 = 0;
            for (int k = 0; k < x.length; k++) {
                double xn = x[k], yn = z0 + b[0] * xn;
                z0 = z1 + xn * b[1] - yn * a[1];
                z1 = xn * b[2] - yn * a[2];
                y[k] = yn;
            }
        } else {
            double z0 = 0;
            for (int k = 0; k < x.length; k++) {
                double xn = x[k], yn = z0 + b[0] * xn;
                z0 = xn * b[1] - yn * a[1];
                y[k] = yn;
            }
        }
        return y;
    }

    static double[] reverse(double[] x) {
        double[] r = new double[x.length];
        for (int i = 0; i < x.length; i++) r[i] = x[x.length - 1 - i];
        return r;
    }

    /** Zero-phase: forward with zero state, reverse, forward again, reverse (x9lib.zp; no padding). */
    static double[] zp(double[] x, double[][] ba) {
        return reverse(lfilter(ba[0], ba[1], reverse(lfilter(ba[0], ba[1], x))));
    }

    /** Zero-phase BW2 low-pass copy of an averaged beat: PAD samples of b[0] in front and of b[n-1] behind, zp, pads dropped. */
    static double[] lpCopy(double[] b, double fc) {
        int n = b.length;
        double[] p = new double[n + 2 * PAD];
        for (int i = 0; i < PAD; i++) { p[i] = b[0]; p[PAD + n + i] = b[n - 1]; }
        System.arraycopy(b, 0, p, PAD, n);
        double[] f = zp(p, bw2(true, fc));
        return Arrays.copyOfRange(f, PAD, PAD + n);
    }

    /** Replace a causal first-order high-pass pole fc by one at fn (newpipe.pole_shift): z[i] = (an/ac) y[i] - an y[i-1] + an z[i-1]. */
    static double[] poleShift(double[] y, double fc, double fn) {
        if (!(fc > 0) || Double.isInfinite(fc)) return y.clone();      // no strap pole to replace (strap model "as recorded")
        double dt = 1 / FS;
        double ac = (1 / (2 * Math.PI * fc)) / (1 / (2 * Math.PI * fc) + dt);
        double an = fn <= 0 ? 1.0 : (1 / (2 * Math.PI * fn)) / (1 / (2 * Math.PI * fn) + dt);
        return lfilter(new double[]{an / ac, -an}, new double[]{1, -an}, y);
    }

    /** Median of a[from .. to) (numpy slice); NaN if empty. */
    static double median(double[] a, int from, int to) {
        from = Math.max(0, from); to = Math.min(a.length, to);
        if (to <= from) return Double.NaN;
        double[] c = Arrays.copyOfRange(a, from, to);
        Arrays.sort(c);
        int m = c.length / 2;
        return c.length % 2 == 1 ? c[m] : (c[m - 1] + c[m]) / 2.0;
    }

    /** Centred moving average, zero-padded (np.convolve(x, ones(k), 'same') / k), sum left to right. */
    static double[] smooth(double[] x, int k) {
        int n = x.length, h = (k - 1) / 2;
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            double s = 0;
            for (int j = Math.max(0, i - h); j <= Math.min(n - 1, i + h); j++) s += x[j];
            y[i] = s / k;
        }
        return y;
    }

    /** np.gradient(x, DT): central differences inside, one-sided at the ends. */
    static double[] gradient(double[] x) {
        int n = x.length;
        double[] d = new double[n];
        if (n < 2) return d;
        for (int i = 1; i < n - 1; i++) d[i] = (x[i + 1] - x[i - 1]) / (2.0 * DT);
        d[0] = (x[1] - x[0]) / DT;
        d[n - 1] = (x[n - 1] - x[n - 2]) / DT;
        return d;
    }

    // ---------------------------------------------------------------- X9 level chain (QT, PC)

    /**
     * The X9 level signal of one continuous run (newpipe.prep with FZ.N2): y = uv - median(uv); each pole in poles shifted to TARGET_POLE_HZ
     * (body: {0.40}; LabD rig: {0.44, 0.44}); zero-phase notch; minus the Hermite PR-knot baseline through EVERY peak of the run.
     * uv = the run in uV (counts x uV/count, as EcgIntervals.windows gets it); peaks = all detected R peaks of the run (sample indices, ascending).
     * Returns null if the run cannot be processed (null / non-finite input).
     */
    public static double[] levelRun(double[] uv, int[] peaks, double[] poles) {
        try {
            if (uv == null || uv.length == 0) return null;
            for (double v : uv) if (Double.isNaN(v) || Double.isInfinite(v)) return null;
            int n = uv.length;
            double med = median(uv, 0, n);
            double[] y = new double[n];
            for (int i = 0; i < n; i++) y[i] = uv[i] - med;
            if (poles != null) for (double fc : poles) y = poleShift(y, fc, TARGET_POLE_HZ);
            y = zp(y, notch());
            int[] pk = peaks == null ? new int[0] : peaks.clone();
            Arrays.sort(pk);
            double[] kp = new double[pk.length], kv = new double[pk.length];
            int k = 0;
            for (int p : pk) {
                if (p + KNOT_K0 >= 0 && p + KNOT_K1 < n) {
                    kp[k] = p + (KNOT_K0 + KNOT_K1) / 2.0;
                    kv[k] = median(y, p + KNOT_K0, p + KNOT_K1 + 1);
                    k++;
                }
            }
            double[] base = hermiteBase(n, Arrays.copyOf(kp, k), Arrays.copyOf(kv, k));
            for (int i = 0; i < n; i++) y[i] = y[i] - base[i];
            return y;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Live500.applyBase form (newpipe.hermite_base): 3-point median of the knot values, values > 40 uV from the 5-knot median replaced (in order),
     *  central-difference tangents, cubic Hermite between knots, flat outside. Fewer than 2 knots: zero baseline. */
    static double[] hermiteBase(int n, double[] tt, double[] yy) {
        int k = tt.length;
        double[] base = new double[n];
        if (k < 2) return base;
        double[] ym = new double[k];
        for (int j = 0; j < k; j++) {
            double a = yy[Math.max(0, j - 1)], b = yy[j], c = yy[Math.min(k - 1, j + 1)];
            ym[j] = Math.max(Math.min(a, b), Math.min(Math.max(a, b), c));
        }
        for (int j = 0; j < k; j++) {
            int lo = Math.max(0, j - 2), hi = Math.min(k - 1, j + 2);
            double m5 = median(ym, lo, hi + 1);
            if (Math.abs(ym[j] - m5) > KNOT_OUTLIER_UV) ym[j] = m5;
        }
        double[] mt = new double[k];
        for (int j = 0; j < k; j++) {
            int a = Math.max(0, j - 1), b = Math.min(k - 1, j + 1);
            mt[j] = b > a ? (ym[b] - ym[a]) / (tt[b] - tt[a]) : 0.0;
        }
        int seg = 0;
        for (int i = 0; i < n; i++) {
            double x = i;
            if (x <= tt[0]) { base[i] = ym[0]; continue; }
            if (x >= tt[k - 1]) { base[i] = ym[k - 1]; continue; }
            while (seg + 1 < k - 1 && tt[seg + 1] < x) seg++;          // largest seg with tt[seg] < x (searchsorted left - 1), clipped to k-2
            double h = tt[seg + 1] - tt[seg], s = (x - tt[seg]) / h, s2 = s * s, s3 = s2 * s;
            base[i] = (2 * s3 - 3 * s2 + 1) * ym[seg] + (s3 - 2 * s2 + s) * h * mt[seg] + (-2 * s3 + 3 * s2) * ym[seg + 1] + (s3 - s2) * h * mt[seg + 1];
        }
        return base;
    }

    // ---------------------------------------------------------------- delineation (X9 newpipe.delin, N2 / N3 options, the fields W1 ships)

    /** One averaged beat's fiducials. Times in ms re the R index; heights in uV re the PR anchor. NaN where not found. */
    public static final class Fid {
        public int rIdx = -1;
        public double qrsOnMs = Double.NaN, qrsOffMs = Double.NaN, tPeakMs = Double.NaN, tEndMs = Double.NaN, qtMs = Double.NaN;
        /** Signed T height (uV) re the PR anchor (N2: MA9 of the beat; N3: MA9 of its LP40 copy). */
        public double tUv = Double.NaN;
        public double baseUv = Double.NaN;
        public String why = "";
    }

    /** R index of an averaged beat: first maximum of avg[PRE-12 .. PRE+12]. */
    static int rIndex(double[] avg) {
        int ri = PRE - 12;
        for (int i = PRE - 12; i <= PRE + 12; i++) if (avg[i] > avg[ri]) ri = i;
        return ri;
    }

    static int consec(boolean[] mask, int start, int step, int need) {
        int k = start, run = 0, first = -1;
        while (k >= 0 && k < mask.length) {
            if (mask[k]) {
                run++;
                if (run == 1) first = k;
                if (run >= need) return first;
            } else run = 0;
            k += step;
        }
        return -1;
    }

    /**
     * n3 = false: N2 (QRS edges on a zero-phase LP60 copy of b; T height on MA9(b); T end on the LP20 copy).
     * n3 = true : N3 (QRS edges on the edge beat be, MA3; T height on MA9 of the LP40 copy of b re its own anchor).
     * b = averaged beat (R up, LEN samples), rrMs = the reading's median RR in ms.
     */
    static Fid delin(double[] b, double rrMs, boolean n3, double[] be) {
        Fid F = new Fid();
        int n = b.length;
        if (n != LEN || (n3 && (be == null || be.length != LEN))) { F.why = "bad beat length"; return F; }
        int i0 = rIndex(b);
        F.rIdx = i0;
        double[] bd = n3 ? be : lpCopy(b, LPD_HZ);
        double[] ad = gradient(smooth(bd, QSM));
        for (int i = 0; i < n; i++) ad[i] = Math.abs(ad[i]);
        double sm = Double.NEGATIVE_INFINITY;
        for (int i = Math.max(0, i0 - 40); i <= Math.min(n - 1, i0 + 50); i++) sm = Math.max(sm, ad[i]);
        boolean[] big = new boolean[n], lowm = new boolean[n];
        for (int i = 0; i < n; i++) { big[i] = ad[i] >= BIG * sm; lowm[i] = ad[i] < LOW * sm; }
        int fs = -1, ls = -1;
        for (int i = Math.max(0, i0 - 50); i <= i0; i++) if (big[i]) { fs = i; break; }
        for (int i = i0; i <= Math.min(n - 1, i0 + 60); i++) if (big[i]) ls = i;
        if (fs < 0 || ls < 0) { F.why = "QRS not found"; return F; }
        int onset = consec(lowm, fs - 1, -1, QN), J = consec(lowm, ls + 1, 1, QN);
        if (onset < 0 || J < 0) { F.why = "QRS edges not found"; return F; }
        double base = median(b, Math.max(onset - 20, 0), Math.max(onset - 5, 1));
        double[] bt = b;
        double baseT = base;
        if (n3) {
            bt = lpCopy(b, ALP_HZ);
            baseT = median(bt, Math.max(onset - 20, 0), Math.max(onset - 5, 1));
        }
        F.baseUv = base;
        F.qrsOnMs = (onset - i0) * DT;
        F.qrsOffMs = (J - i0) * DT;
        int lo = (int) Math.rint((F.qrsOffMs + 40) / DT) + i0;
        int hi = Math.min((int) Math.rint(Math.min(F.qrsOffMs + 420, 0.62 * rrMs) / DT) + i0, n - 5);
        if (hi - lo <= 20) { F.why = "T window too short"; return F; }
        double[] y = smooth(bt, TSM);
        for (int i = 0; i < n; i++) y[i] = y[i] - baseT;
        int ta = lo;
        double best = Math.abs(y[lo]);
        for (int i = lo + 1; i < hi; i++) { double v = Math.abs(y[i]); if (v > best) { best = v; ta = i; } }
        int tp = y[ta] < 0 ? -1 : 1;
        F.tUv = y[ta];
        F.tPeakMs = (ta - i0) * DT;
        if (n3) return F;                                   // PA ships the T height only; QT comes from PC
        double[] yy = lpCopy(b, TLP_HZ);
        for (int i = 0; i < n; i++) yy[i] = (yy[i] - baseT) * tp;
        double[] dy = gradient(yy);
        int zE = Math.min(ta + 150, n - 2);
        zE = Math.min(zE, i0 + (int) Math.rint((rrMs + F.qrsOnMs - 20) / DT));
        zE = Math.min(zE, ta + TEND_SEARCH_N);      // 0.149.0 Q: and not past 200 ms after the T peak (the next P wave's down-slope was taken as the T end)
        if (zE > ta + 2) {
            int dd = ta;
            for (int i = ta + 1; i < zE; i++) if (dy[i] < dy[dd]) dd = i;
            if (dy[dd] < 0 && yy[dd] / (-dy[dd]) > TEND_MAX_EXTRAP_MS) F.why = "T end tangent runs more than 120 ms";      // 0.149.0 Q: refused, as SixWave.tEnd
            // was: if (dy[dd] < 0) F.tEndMs = (dd - i0) * DT + yy[dd] / (-dy[dd]) + TOFF_MS;      // 0.149.0 Q (was)
            else if (dy[dd] < 0) F.tEndMs = (dd - i0) * DT + yy[dd] / (-dy[dd]) + TOFF_MS;      // 0.149.0 Q: the same value when the tangent is accepted
            else F.why = "no descending T slope";
        } else F.why = "T end search window empty";
        F.qtMs = F.tEndMs - F.qrsOnMs;
        return F;
    }

    /** SHIP QT delineator: X9 N2 on a level average (R up). Never throws. */
    public static Fid n2(double[] levelAvg, double rrMs) {
        try {
            if (levelAvg == null || !(rrMs > 0) || Double.isInfinite(rrMs)) { Fid f = new Fid(); f.why = "no beat"; return f; }
            return delin(levelAvg, rrMs, false, null);
        } catch (RuntimeException e) {
            Fid f = new Fid(); f.why = "failed: " + e.getClass().getSimpleName(); return f;
        }
    }

    // ---------------------------------------------------------------- SHIP T (PA)

    /**
     * SHIP T (PA) of one reading. restoredKept = the kept windows on the X3 M1b chain (B3: EcgIntervals BASELINE_FIX restored copies, R up);
     * cleanKept = the SAME kept windows as recorded (EcgIntervals.clean() windows, the edge beat); rrS = the reading's median clean RR (s).
     * Fid.tUv = signed T height (uV); the app shows |T| as before. NaN (Fid.why set) if the lists differ, hold fewer than 10 beats, or no T is found.
     */
    public static Fid tPA(List<double[]> restoredKept, List<double[]> cleanKept, double rrS) {
        Fid bad = new Fid();
        try {
            if (restoredKept == null || cleanKept == null || restoredKept.size() != cleanKept.size()) { bad.why = "beat lists differ"; return bad; }
            if (restoredKept.size() < 10) { bad.why = "fewer than 10 beats"; return bad; }
            if (!(rrS > 0) || Double.isInfinite(rrS)) { bad.why = "no RR"; return bad; }
            // was: double[] a = meanOf(restoredKept), e = meanOf(cleanKept);      // 0.155.0 WEIGHTBEAT (was)
            double[] a = weighted(restoredKept, rrS), e = weighted(cleanKept, rrS);      // 0.155.0 WEIGHTBEAT
            if (a == null || e == null) { bad.why = "bad window"; return bad; }
            return delin(a, rrS * 1000.0, true, e);
        } catch (RuntimeException ex) {
            bad.why = "failed: " + ex.getClass().getSimpleName(); return bad;
        }
    }

    // 0.155.0 WEIGHTBEAT begin
    /** WeightBeat's mean; null if a window is missing or not LEN long. */
    static double[] weighted(List<double[]> ws, double rrS) {
        for (double[] w : ws) if (w == null || w.length != LEN) return null;
        return WeightBeat.of(ws, PRE, rrS * 1000.0);
    }
    // 0.155.0 WEIGHTBEAT end
    /** Sample-wise mean (sum in list order, then divide); null if a window is missing or not LEN long. */
    static double[] meanOf(List<double[]> ws) {
        if (ws == null || ws.isEmpty()) return null;
        double[] s = new double[LEN];
        for (double[] w : ws) {
            if (w == null || w.length != LEN) return null;
            for (int j = 0; j < LEN; j++) s[j] += w[j];
        }
        for (int j = 0; j < LEN; j++) s[j] = s[j] / ws.size();
        return s;
    }

    // ---------------------------------------------------------------- the app's tile corr gate (copy of EcgIntervals.analyse, so the kept set is the app's)

    /** keep[i] = Pearson r of wins[i] vs the sample-wise median of all wins over GATE_FROM..GATE_TO >= TILE_GATE (EcgIntervals.corr, + 1e-12).
     *  All false if there are fewer than 10 windows (EcgIntervals: TOO_FEW_BEATS). Null on a missing / short window. */
    public static boolean[] tileGate(List<double[]> wins) {
        try {
            if (wins == null) return null;
            int nw = wins.size();
            boolean[] keep = new boolean[nw];
            if (nw < 10) return keep;
            for (double[] w : wins) if (w == null || w.length != LEN) return null;
            double[] tmpl = new double[LEN], col = new double[nw];
            for (int j = 0; j < LEN; j++) {
                for (int g = 0; g < nw; g++) col[g] = wins.get(g)[j];
                double[] s = col.clone();
                Arrays.sort(s);
                int m = s.length / 2;
                tmpl[j] = s.length % 2 == 1 ? s[m] : (s[m - 1] + s[m]) / 2.0;
            }
            for (int g = 0; g < nw; g++) keep[g] = corr(wins.get(g), tmpl, GATE_FROM, GATE_TO) >= TILE_GATE;
            return keep;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** EcgIntervals.corr, unchanged. */
    static double corr(double[] a, double[] b, int from, int to) {
        int n = to - from;
        double ma = 0, mb = 0;
        for (int i = from; i < to; i++) { ma += a[i]; mb += b[i]; }
        ma /= n; mb /= n;
        double sxy = 0, sxx = 0, syy = 0;
        for (int i = from; i < to; i++) {
            double x = a[i] - ma, y = b[i] - mb;
            sxy += x * y; sxx += x * x; syy += y * y;
        }
        return sxy / Math.sqrt(sxx * syy + 1e-12);
    }
}
