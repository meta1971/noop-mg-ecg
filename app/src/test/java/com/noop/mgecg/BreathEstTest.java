package com.noop.mgecg;
// FILE VERSION 0.141.0 (15 Dec 2026): NEW. BreathEst (the one breathing estimator for night, day and live). Pins: opticalWindow(localFilter(..)) == SleepNight.breathing (0.122.0) on 50 seeded
// windows (to 1e-9; clear and not-clear windows both present, ratios either side of 4); planted rates recovered within 0.3 a minute (optical intervals and 1 Hz wrist gravity); white noise
// is not clear; the window rules (143 / 144 intervals, a 20 / 20.5 / 21-s gap inside and at the edges, 239 / 240 gravity seconds, the use[] mask, NaN); the 20 % local-median rule
// (19 % kept, 21 % dropped); the gravity axis; fuse() priority and median(). Pure, synthetic. Off-phone validation against the Python port (MG_breath160 / 164): valid_report.md.

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** BreathEst against SleepNight.breathing (the 0.122.0 night estimator) and against planted signals. Pure, synthetic, fixed seeds. */
public final class BreathEstTest {
    private BreathEstTest() {}

    static final long W0 = 1797000000L;

    /** R-R pairs {t, ms} from W - 30 to W + 330: sinusoidal RSA + slow drift + white noise; art = share of beats scaled by a factor near / beyond the 20 % rule;
     *  strap = SleepNight's time rule (second + w * 0.01, at most 4 a second) with gate-fail seconds dropped. */
    static List<double[]> beats(Random r, long W, double hr, double rate, double amp, double noise, double art, boolean strap, double gateFail) {
        double f = rate / 60.0, ph = r.nextDouble() * 2 * Math.PI, mean = 60000.0 / hr, t = W - 30 - r.nextDouble();
        double fd = 0.02 + 0.06 * r.nextDouble(), drift = 20 * r.nextDouble();
        double[] fac = {0.5, 0.78, 0.82, 1.18, 1.22, 1.6};
        List<double[]> phys = new ArrayList<>();
        while (t < W + 330) {
            double v = mean + amp * Math.sin(2 * Math.PI * f * t + ph) + drift * Math.sin(2 * Math.PI * fd * t) + noise * r.nextGaussian();
            v = Math.max(320, Math.min(1950, v));
            t += v / 1000.0;
            if (r.nextDouble() < art) v *= fac[r.nextInt(fac.length)];
            phys.add(new double[] {t, v});
        }
        if (!strap) return phys;
        List<double[]> out = new ArrayList<>();
        int i = 0;
        while (i < phys.size()) {
            long sec = (long) Math.floor(phys.get(i)[0]); int j = i;
            while (j < phys.size() && (long) Math.floor(phys.get(j)[0]) == sec) j++;
            if (r.nextDouble() >= gateFail) for (int w = 0; w < Math.min(4, j - i); w++) out.add(new double[] {sec + w * 0.01, Math.rint(phys.get(i + w)[1])});
            i = j;
        }
        return out;
    }

    /** Per-second wrist gravity, records W - 20 .. W + 319: g = u + d * a * sin(2 pi f t) averaged over 25 samples a second, plus noise (g). */
    static float[][] gravity(Random r, long[] ts, double rate, double a, double noise, double[] u, double[] d) {
        float[][] g = new float[3][ts.length];
        double f = rate / 60.0, ph = r.nextDouble() * 2 * Math.PI;
        for (int i = 0; i < ts.length; i++) {
            double[] m = new double[3];
            for (int k = 0; k < 25; k++) { double tt = ts[i] + k * 0.04, s = Math.sin(2 * Math.PI * f * tt + ph); for (int x = 0; x < 3; x++) m[x] += (u[x] + d[x] * a * s + noise * r.nextGaussian()) / 25.0; }
            for (int x = 0; x < 3; x++) g[x][i] = (float) m[x];
        }
        return g;
    }

    static long[] secs(long from, long to) { long[] ts = new long[(int) (to - from)]; for (int i = 0; i < ts.length; i++) ts[i] = from + i; return ts; }

    /** Even 1-s beats W + 0.5 + k with RSA (already "filtered" input for opticalWindow), minus those strictly inside (a, b) (window offsets). */
    static List<double[]> evenBeats(long W, double rate, double a, double b) {
        List<double[]> rr = new ArrayList<>();
        for (int k = -10; k < 310; k++) { double t = W + 0.5 + k; if (t - W > a && t - W < b) continue; rr.add(new double[] {t, 1000 + 40 * Math.sin(2 * Math.PI * rate / 60.0 * t)}); }
        return rr;
    }

    static BreathEst.Est est(double perMin, boolean clear, int src) { BreathEst.Est e = new BreathEst.Est(); e.perMin = perMin; e.clear = clear; e.src = src; e.ratio = clear ? 10 : 2; return e; }

    public static void main(String[] args) {
        T.suite("BreathEstTest");

        // 1. the same numbers as SleepNight 0.122.0
        T.eq("LOCAL_SHARE = SleepNight.BR_LOCAL_SHARE", SleepNight.BR_LOCAL_SHARE, BreathEst.LOCAL_SHARE);
        T.eq("MAX_GAP_S = SleepNight.BR_MAX_GAP_S", SleepNight.BR_MAX_GAP_S, BreathEst.MAX_GAP_S);
        int clear = 0, notClear = 0, nul = 0, below4 = 0, above4 = 0;
        for (int i = 0; i < 50; i++) {
            Random r = new Random(141000L + i);
            long W = W0 + 300L * i;
            double hr = 45 + 65 * r.nextDouble(), rate = i % 10 == 0 ? 7.5 : i % 10 == 1 ? 23.9 : 6 + 20 * r.nextDouble();
            double amp = 5 + 75 * r.nextDouble() * r.nextDouble(), noise = 30 * r.nextDouble();
            boolean strap = i % 2 == 1;
            List<double[]> rr0 = beats(r, W, hr, rate, amp, noise, 0.05, strap, strap ? 0.25 : 0.0);
            if (i % 8 == 5) { final long w = W; rr0.removeIf(p -> p[0] > w + 100 && p[0] < w + 125); }   // a 25-s hole: no window
            BreathEst.Est e = BreathEst.opticalWindow(BreathEst.localFilter(rr0), W);
            List<double[]> sn = SleepNight.breathing(rr0, W, W + 300);
            if (e == null) nul++; else if (e.clear) clear++; else notClear++;
            if (e != null && e.ratio > 3 && e.ratio <= 4) below4++;
            if (e != null && e.ratio > 4 && e.ratio <= 5 && e.clear) above4++;
            if (sn.isEmpty()) { T.ok("window " + i + ": SleepNight not clear -> BreathEst null or not clear", e == null || !e.clear); continue; }
            T.ok("window " + i + ": SleepNight clear -> BreathEst clear", e != null && e.clear);
            if (e == null) continue;
            T.near("window " + i + ": perMin == SleepNight", sn.get(0)[1], e.perMin, 1e-9);
            T.near("window " + i + ": ratio == SleepNight", sn.get(0)[2], e.ratio, 1e-9 * Math.max(1, sn.get(0)[2]));
            T.eq("window " + i + ": start", W, e.start);
            T.eq("window " + i + ": src optical", BreathEst.SRC_OPTICAL, e.src);
        }
        T.ok("seeded windows cover clear (" + clear + "), not clear (" + notClear + ") and null (" + nul + ")", clear >= 15 && notClear >= 5 && nul >= 1);
        T.ok("ratios just under (" + below4 + ") and just over (" + above4 + ") the clear line 4", below4 >= 1 && above4 >= 1);

        // 2. the 20 % local-median rule
        List<double[]> lf = new ArrayList<>();
        for (int k = 0; k < 40; k++) lf.add(new double[] {k, k == 10 ? 1190 : k == 25 ? 1210 : k == 32 ? 810 : k == 36 ? 790 : 1000});
        List<double[]> kept = BreathEst.localFilter(lf);
        T.eq("local filter keeps 19 % off the median and drops 21 % (both sides)", 38, kept.size());
        boolean has1190 = false, has1210 = false, has810 = false, has790 = false;
        for (double[] p : kept) { has1190 |= p[1] == 1190; has1210 |= p[1] == 1210; has810 |= p[1] == 810; has790 |= p[1] == 790; }
        T.ok("1190 and 810 kept, 1210 and 790 dropped", has1190 && has810 && !has1210 && !has790);
        List<double[]> ends = new ArrayList<>();   // 6 neighbours at the start: the upper middle of the sorted six (nb[k / 2]) is the median used
        double[] ev = {1000, 1000, 1000, 1300, 1300, 1300, 1300, 1300, 1300, 1300, 1300, 1300};
        for (int k = 0; k < ev.length; k++) ends.add(new double[] {k, ev[k]});
        T.eq("series start: the median of 6 / 7 / 8 is the upper middle (1300; the Python port's np.sort(..)[n // 2] too), so the three 1000s are dropped", 9, BreathEst.localFilter(ends).size());

        // 3. planted rates
        for (double rate : new double[] {8, 10, 12, 15, 18, 22}) {
            Random r = new Random(7000 + (long) (rate * 10));
            long W = W0 + 3600;
            BreathEst.Est e = BreathEst.opticalWindow(BreathEst.localFilter(beats(r, W, 60, rate, 40, 5, 0.0, false, 0)), W);
            T.ok("optical " + rate + "/min: clear", e != null && e.clear);
            if (e != null) T.near("optical " + rate + "/min recovered", rate, e.perMin, 0.3);
            BreathEst.Est es = BreathEst.opticalWindow(BreathEst.localFilter(beats(r, W, 60, rate, 40, 5, 0.0, true, 0.2)), W);
            T.ok("optical (strap times, 20 % gate-fail seconds) " + rate + "/min: clear", es != null && es.clear);
            if (es != null) T.near("optical (strap times) " + rate + "/min recovered", rate, es.perMin, 0.3);
            long[] ts = secs(W - 20, W + 320);
            float[][] g = gravity(r, ts, rate, 0.003, 0.002, new double[] {0.2, -0.5, 0.84}, new double[] {0.3, 0.9, 0.3});
            BreathEst.Est eg = BreathEst.gravityWindow(ts, g, null, ts.length, W);
            T.ok("gravity " + rate + "/min: clear", eg != null && eg.clear);
            if (eg != null) { T.near("gravity " + rate + "/min recovered", rate, eg.perMin, 0.3); T.eq("gravity src wrist", BreathEst.SRC_WRIST, eg.src); }
        }

        // 4. noise: white noise (25 ms; 3 mg a sample) with a slow drift is NOT reliably 'not clear'. The 4 Hz linear resample of beat times / 1-s means reddens it, so the
        //    band's low bins often stand 4 times over the band median. Measured off the phone (valid_report.md, 1,000 windows): clear in 12.6 % (optical) and 20.8 % (gravity),
        //    false values mostly 7.8-9.5 a minute. Pinned here as rates over 200 windows, and the median ratio of noise stays under the clear line.
        int nOpt = 0, nGrav = 0; double[] ro = new double[200], rg = new double[200];
        for (int s = 0; s < 200; s++) {
            Random r = new Random(9100 + s); long W = W0 + 7200;
            BreathEst.Est e = BreathEst.opticalWindow(BreathEst.localFilter(beats(r, W, 70, 12, 0, 25, 0.0, false, 0)), W);
            if (e != null && e.clear) nOpt++;
            ro[s] = e == null ? 0 : e.ratio;
            long[] ts = secs(W - 20, W + 320);
            BreathEst.Est eg = BreathEst.gravityWindow(ts, gravity(r, ts, 12, 0, 0.003, new double[] {0, 0.6, 0.8}, new double[] {1, 0, 0}), null, ts.length, W);
            if (eg != null && eg.clear) nGrav++;
            rg[s] = eg == null ? 0 : eg.ratio;
        }
        java.util.Arrays.sort(ro); java.util.Arrays.sort(rg);
        T.ok("white-noise optical windows: clear in under 20 % of 200 (got " + nOpt + ")", nOpt < 40);
        T.ok("white-noise gravity windows: clear in under 30 % of 200 (got " + nGrav + ")", nGrav < 60);
        T.ok("white-noise median ratio under 4 (optical " + ro[100] + ", gravity " + rg[100] + ")", ro[100] < 4 && rg[100] < 4);

        // 5. window rules
        long W = W0 + 10800;
        List<double[]> e144 = new ArrayList<>(), e143 = new ArrayList<>();
        for (int k = 0; k < 144; k++) e144.add(new double[] {W + 1 + k * (298.0 / 143), 1000 + 40 * Math.sin(2 * Math.PI * 0.2 * k * (298.0 / 143))});
        for (int k = 0; k < 143; k++) e143.add(new double[] {W + 1 + k * (298.0 / 142), 1000 + 40 * Math.sin(2 * Math.PI * 0.2 * k * (298.0 / 142))});
        T.ok("144 intervals: a window", BreathEst.opticalWindow(e144, W) != null);
        T.ok("143 intervals: null", BreathEst.opticalWindow(e143, W) == null);
        T.ok("143 intervals: SleepNight has no window either", SleepNight.breathing(e143, W, W + 300).isEmpty());
        T.ok("a 20.0-s gap inside: a window", BreathEst.opticalWindow(evenBeats(W, 12, 100.5, 120.5), W) != null);
        T.ok("a 20.5-s gap inside: null", BreathEst.opticalWindow(evenBeats(W, 12, 100.5, 121.0), W) == null);
        T.ok("a 21-s gap inside: null", BreathEst.opticalWindow(evenBeats(W, 12, 100.5, 121.5), W) == null);
        List<double[]> g20 = evenBeats(W, 12, -11, 20.4); g20.add(0, new double[] {W + 20.0, 1000});      // nothing before the window either
        T.ok("first interval 20.0 s after the window start: a window", BreathEst.opticalWindow(g20, W) != null);
        T.ok("first interval 20.5 s after the window start: null", BreathEst.opticalWindow(evenBeats(W, 12, -11, 20.4), W) == null);
        T.ok("last interval 20.5 s before the window end: null", BreathEst.opticalWindow(evenBeats(W, 12, 279.4, 400), W) == null);
        T.ok("20.5-s edge gap: SleepNight has no window either", SleepNight.breathing(evenBeats(W, 12, -11, 20.4), W, W + 300).isEmpty());
        {
            Random r = new Random(5150);
            long[] ts = secs(W, W + 300);
            float[][] g = gravity(r, ts, 12, 0.003, 0.0005, new double[] {0, 0.6, 0.8}, new double[] {0, 0, 1});
            long[] t240 = new long[240], t239 = new long[239]; float[][] g240 = new float[3][240], g239 = new float[3][239];
            for (int i = 0, k = 0, k2 = 0; i < 300; i++) {
                if (i % 5 == 0) continue;                                   // 240 of 300 seconds
                t240[k] = ts[i]; for (int x = 0; x < 3; x++) g240[x][k] = g[x][i]; k++;
                if (i != 299) { t239[k2] = ts[i]; for (int x = 0; x < 3; x++) g239[x][k2] = g[x][i]; k2++; }
            }
            T.ok("240 gravity seconds: a window", BreathEst.gravityWindow(t240, g240, null, 240, W) != null);
            T.ok("239 gravity seconds: null", BreathEst.gravityWindow(t239, g239, null, 239, W) == null);
            boolean[] use = new boolean[300]; for (int i = 0; i < 300; i++) use[i] = i >= 60;
            T.ok("use[] with 240 seconds: a window", BreathEst.gravityWindow(ts, g, use, 300, W) != null);
            use[60] = false;
            T.ok("use[] with 239 seconds: null", BreathEst.gravityWindow(ts, g, use, 300, W) == null);
            float[][] gn = new float[][] {g[0].clone(), g[1].clone(), g[2].clone()}; gn[1][150] = Float.NaN;
            T.ok("a NaN in the window: null", BreathEst.gravityWindow(ts, gn, null, 300, W) == null);
            gn[1][150] = g[1][150]; gn[0][10] = Float.POSITIVE_INFINITY;
            T.ok("an infinite value in the window: null", BreathEst.gravityWindow(ts, gn, null, 300, W) == null);
            long[] tso = new long[301]; float[][] go = new float[3][301]; tso[0] = W - 1; for (int x = 0; x < 3; x++) go[x][0] = Float.NaN;
            for (int i = 0; i < 300; i++) { tso[i + 1] = ts[i]; for (int x = 0; x < 3; x++) go[x][i + 1] = g[x][i]; }
            T.ok("a NaN outside the window is ignored", BreathEst.gravityWindow(tso, go, null, 301, W) != null);
            // the axis: the signal is on z; the result is z's spectral result, bit for bit
            BreathEst.Est eg = BreathEst.gravityWindow(ts, g, null, 300, W);
            double[] tt = new double[300], vz = new double[300]; for (int i = 0; i < 300; i++) { tt[i] = ts[i] + 0.5; vz[i] = g[2][i]; }
            BreathEst.Est ez = BreathEst.spectral(BreathEst.grid(tt, vz, 0, 300, W), W, BreathEst.SRC_WRIST);
            T.ok("gravity picks the axis carrying the breathing (z)", eg != null && eg.perMin == ez.perMin && eg.ratio == ez.ratio && eg.bandPower == ez.bandPower);
        }
        { // a flat series is never a window value: SleepNight gives no window and BreathEst no clear one when the series is exactly constant
            List<double[]> flat = new ArrayList<>(); for (int k = 0; k < 300; k++) flat.add(new double[] {W + 0.5 + k, 1000});
            BreathEst.Est e = BreathEst.opticalWindow(flat, W);
            T.ok("constant 1000 ms: not clear (ratio 0)", e != null && !e.clear && e.ratio == 0);
            T.ok("constant 1000 ms: SleepNight no window", SleepNight.breathing(flat, W, W + 300).isEmpty());
        }

        // 6. fuse() and median()
        BreathEst.Est oc = est(12, true, BreathEst.SRC_OPTICAL), on = est(13, false, BreathEst.SRC_OPTICAL), wc = est(14, true, BreathEst.SRC_WRIST), wn = est(15, false, BreathEst.SRC_WRIST);
        T.ok("fuse: optical clear beats wrist clear", BreathEst.fuse(oc, wc) == oc);
        T.ok("fuse: optical clear, wrist null", BreathEst.fuse(oc, null) == oc);
        T.ok("fuse: optical not clear -> wrist clear", BreathEst.fuse(on, wc) == wc);
        T.ok("fuse: optical null -> wrist clear", BreathEst.fuse(null, wc) == wc);
        T.ok("fuse: neither clear -> null", BreathEst.fuse(on, wn) == null);
        T.ok("fuse: both null -> null", BreathEst.fuse(null, null) == null);
        T.ok("fuse: optical not clear, wrist null -> null", BreathEst.fuse(on, null) == null);
        List<BreathEst.Est> ms = new ArrayList<>();
        T.ok("median of none = NaN", Double.isNaN(BreathEst.median(ms)) && Double.isNaN(BreathEst.median(null)));
        ms.add(est(12, true, 0)); ms.add(est(10, true, 0)); ms.add(est(16, true, 1));
        T.near("median of 3", 12, BreathEst.median(ms), 0);
        ms.add(est(13, true, 0));
        T.near("median of 4 = mean of the middle two", 12.5, BreathEst.median(ms), 1e-12);

        System.exit(T.done());
    }
}
