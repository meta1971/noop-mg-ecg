package com.noop.mgecg;

// FILE VERSION 0.109.0 (3 Dec 2026, X7c): per-reading collector for W1's SHIP QT (PC). One instance per analysis (no static state).
//   addRun() is called beside every EcgIntervals.windows(uvRun, pk, badQt, inv, ...) call with the same arguments: it keeps the X9 level signal of the run
//   and the positions of exactly the windows EcgIntervals.windows cuts (same order). measure() then takes the app's tile corr gate on those clean windows
//   (or a given keep mask), averages the kept LEVEL windows and delineates with X9 N2 (W1Port.n2). Bootstrap 200 x Random(12345) for the 95 % range.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class W1Beats {

    /** SHIP QT result. Times in ms re the R index of the level average; NaN when not measured (why says the reason). */
    public static final class Qt {
        public double qtMs = Double.NaN, qtcFMs = Double.NaN, qrsOnMs = Double.NaN, qrsOffMs = Double.NaN, tPeakMs = Double.NaN, tEndMs = Double.NaN;
        /** 95 % bootstrap range of QT (EcgIntervals rule: values 150..600 ms, >= 20 valid, floor / ceil of 0.025 / 0.975 x (n-1)); hwMs = (hi - lo) / 2. */
        public double ciLoMs = Double.NaN, ciHiMs = Double.NaN, hwMs = Double.NaN;
        public int validBootstraps, beatsOffered, beatsUsed;
        /** The level average the QT was delineated on (R up, W1Port.LEN samples) and its R index. Null if not measured. */
        public double[] avg;
        public int rIdx = -1;
        public String method = W1Port.METHOD_TAG, why = "";
    }

    private final double[] poles;
    private final double prematureNext;
    private final List<double[]> level = new ArrayList<>();      // level signal of each run that gave >= 1 window (null = chain failed)
    private int[] wRun = new int[64], wPos = new int[64];
    private double[] wSign = new double[64];
    private int n;

    /** Body chain (one 0.40 Hz pole), no premature skip (W1's registered beat set). */
    public W1Beats() { this(new double[]{W1Port.BODY_POLE_HZ}, 0.0); }

    /** poles = strap poles to shift (body {0.40}; LabD rig {0.44, 0.44}); prematureNext = B3 EcgIntervals.PREMATURE_NEXT when its SKIP_PREMATURE is on
     *  (a window whose next peak comes before prematureNext x the run's median gap is not cut), 0 when off. Must mirror EcgIntervals.windows. */
    public W1Beats(double[] poles, double prematureNext) {
        this.poles = poles == null ? new double[0] : poles.clone();
        this.prematureNext = prematureNext;
    }

    /** Number of windows collected so far (must equal the number of windows EcgIntervals.windows returned for the same runs). */
    public int size() { return n; }

    /**
     * Same arguments as EcgIntervals.windows(uv, pk, bad, inv, ...). Adds this run's windows (same rule, same order) and returns how many.
     * Never throws: a run whose level chain fails still adds its windows (so the counts stay aligned) and makes measure() return NaN if one is kept.
     */
    public int addRun(double[] uv, List<Integer> pk, Set<Integer> bad, boolean inv) {
        if (uv == null || pk == null) return 0;
        int len = uv.length, added = 0;
        if (len < W1Port.EDGE_START + W1Port.EDGE_END + W1Port.PRE + W1Port.POST) return 0;
        int[] p = new int[pk.size()];
        try {
            for (int i = 0; i < p.length; i++) p[i] = pk.get(i);
        } catch (RuntimeException e) { return 0; }
        double medGap = Double.NaN;
        if (prematureNext > 0 && p.length >= 3) {
            double[] g = new double[p.length - 1];
            for (int i = 1; i < p.length; i++) g[i - 1] = p[i] - p[i - 1];
            Arrays.sort(g);
            medGap = g.length % 2 == 1 ? g[g.length / 2] : (g[g.length / 2 - 1] + g[g.length / 2]) / 2.0;
        }
        int runIdx = level.size();
        double sign = inv ? -1.0 : 1.0;
        for (int i = 0; i < p.length; i++) {
            int q = p[i];
            if (bad != null && bad.contains(q)) continue;
            if (q < W1Port.EDGE_START || q > len - W1Port.EDGE_END || q - W1Port.PRE < 0 || q + W1Port.POST > len) continue;
            if (medGap > 0 && i + 1 < p.length && p[i + 1] - q < prematureNext * medGap) continue;
            push(runIdx, q, sign);
            added++;
        }
        if (added > 0) level.add(W1Port.levelRun(uv, p, poles));
        return added;
    }

    private void push(int run, int pos, double sign) {
        if (n == wRun.length) {
            wRun = Arrays.copyOf(wRun, 2 * n); wPos = Arrays.copyOf(wPos, 2 * n); wSign = Arrays.copyOf(wSign, 2 * n);
        }
        wRun[n] = run; wPos[n] = pos; wSign[n] = sign; n++;
    }

    /** SHIP QT with the app's tile corr gate taken on cleanWins (the list EcgIntervals.windows built for these runs, before EcgIntervals.analyse). */
    public Qt measure(List<double[]> cleanWins, double rrS, boolean bootstrap) {
        Qt r = new Qt();
        r.beatsOffered = n;
        if (cleanWins == null || cleanWins.size() != n) { r.why = "window lists differ (" + (cleanWins == null ? -1 : cleanWins.size()) + " vs " + n + ")"; return r; }
        boolean[] keep = W1Port.tileGate(cleanWins);
        if (keep == null) { r.why = "gate failed"; return r; }
        return measureKept(keep, rrS, bootstrap);
    }

    /** SHIP QT on the windows with keep[i] true (i in collection order). Needs >= 10 kept windows (EcgIntervals). */
    public Qt measureKept(boolean[] keep, double rrS, boolean bootstrap) {
        Qt r = new Qt();
        r.beatsOffered = n;
        try {
            if (keep == null || keep.length != n) { r.why = "keep mask length"; return r; }
            int k = 0;
            for (boolean b : keep) if (b) k++;
            r.beatsUsed = k;
            if (k < 10) { r.why = k + " kept beats, need 10"; return r; }
            if (!(rrS > 0) || Double.isInfinite(rrS)) { r.why = "no RR"; return r; }
            int[] idx = new int[k];
            k = 0;
            for (int i = 0; i < n; i++) if (keep[i]) { if (level.get(wRun[i]) == null) { r.why = "level chain failed"; return r; } idx[k++] = i; }
            // was: double[] avg = mean(idx, null);      // 0.155.0 WEIGHTBEAT (was)
            final WeightBeat wb = weighted(idx, rrS * 1000.0); final WeightBeat.Work wk = wb.work(k); double[] avg = wb.mean();      // 0.155.0 WEIGHTBEAT
            double rrMs = rrS * 1000.0;
            W1Port.Fid f = W1Port.n2(avg, rrMs);
            r.avg = avg; r.rIdx = f.rIdx;
            r.qrsOnMs = f.qrsOnMs; r.qrsOffMs = f.qrsOffMs; r.tPeakMs = f.tPeakMs; r.tEndMs = f.tEndMs; r.qtMs = f.qtMs;
            r.qtcFMs = r.qtMs / Math.cbrt(rrS);
            r.why = f.why;
            if (bootstrap && !Double.isNaN(r.qtMs)) {
                Random rng = new Random(W1Port.SEED);
                double[] qts = new double[W1Port.BOOTSTRAPS];
                int nv = 0;
                int[] pick = new int[idx.length];
                for (int b = 0; b < W1Port.BOOTSTRAPS; b++) {
                    for (int i = 0; i < pick.length; i++) pick[i] = rng.nextInt(idx.length);
                    // was: W1Port.Fid g = W1Port.n2(mean(idx, pick), rrMs);      // 0.155.0 WEIGHTBEAT (was)
                    W1Port.Fid g = W1Port.n2(wb.mean(pick, wk), rrMs);      // 0.155.0 WEIGHTBEAT
                    if (g.qtMs > 150 && g.qtMs < 600) qts[nv++] = g.qtMs;
                }
                r.validBootstraps = nv;
                if (nv >= 20) {
                    double[] q = Arrays.copyOf(qts, nv);
                    Arrays.sort(q);
                    r.ciLoMs = q[(int) Math.floor(0.025 * (nv - 1))];
                    r.ciHiMs = q[(int) Math.ceil(0.975 * (nv - 1))];
                    r.hwMs = (r.ciHiMs - r.ciLoMs) / 2.0;
                }
            }
        } catch (RuntimeException e) {
            Qt z = new Qt(); z.beatsOffered = n; z.beatsUsed = r.beatsUsed; z.why = "failed: " + e.getClass().getSimpleName(); return z;
        }
        return r;
    }

    // 0.155.0 WEIGHTBEAT begin
    /** The kept level windows as weighted beats (WeightBeat). */
    private WeightBeat weighted(int[] idx, double rrMs) {
        List<double[]> w = new ArrayList<>(idx.length); for (int i : idx) w.add(window(i));
        return new WeightBeat(w, W1Port.PRE, rrMs);
    }
    // 0.155.0 WEIGHTBEAT end
    /** Mean of the level windows idx[pick[g]] (pick null = all of idx), summed in order then divided (numpy mean over axis 0). */
    private double[] mean(int[] idx, int[] pick) {
        double[] s = new double[W1Port.LEN];
        int m = pick == null ? idx.length : pick.length;
        for (int g = 0; g < m; g++) {
            int i = idx[pick == null ? g : pick[g]];
            double[] y = level.get(wRun[i]);
            double sg = wSign[i];
            int o = wPos[i] - W1Port.PRE;
            for (int j = 0; j < W1Port.LEN; j++) s[j] += sg * y[o + j];
        }
        for (int j = 0; j < W1Port.LEN; j++) s[j] = s[j] / m;
        return s;
    }

    /** Level window i (R up), for drawing or checks; null if out of range or its run failed. */
    public double[] window(int i) {
        if (i < 0 || i >= n) return null;
        double[] y = level.get(wRun[i]);
        if (y == null) return null;
        double[] w = new double[W1Port.LEN];
        for (int j = 0; j < W1Port.LEN; j++) w[j] = wSign[i] * y[wPos[i] - W1Port.PRE + j];
        return w;
    }

    /** Run index (order of addRun calls that added windows) and R sample of window i; {-1, -1} if out of range. */
    public int[] where(int i) { return i < 0 || i >= n ? new int[]{-1, -1} : new int[]{wRun[i], wPos[i]}; }
}
