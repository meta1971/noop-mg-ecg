package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (FLATGUARD) NEW, pure-Java class (agent flatguard; OVERNIGHT 3).
// WHY: SleepStagerV3 leaves its motion expert (and the trees' motion features) out when gravity is NaN, its designed missing-sensor path, but CONSTANT gravity reads as a wrist that
// never moved: on PSG nights with gravity held at (0, 0, 1) g wake recall fell from .56 to .03 (HMC, n 142) and from .47 to .01 (ucddb, n 25), and 38 % of PSG wake became REM
// (agent hmcstager, 17 Dec). This class finds gravity that no worn strap writes and hands it to the stager as missing, so the motion expert drops out instead of voting 'still'.
// WHAT IS NOT PHYSICAL (agent flatguard, measured on every R18 second of straps A (5,925,704 s), B (337,050) and C (388,465) from >= 21 Nov for B / C, subject-D window out):
//   gravity f32 @45/49/53 is the 1-s mean of 100 accelerometer samples on a 1/409,600 g grid (0.244 mg LSB / 100). No two consecutive seconds were ever bit-identical on all three
//   axes (0 of 6.65 M; one axis alone: longest run 3 s). The quietest 5-min window while worn and asleep still spans >= 1.34 mg on its widest axis and >= 0.78 mg on its narrowest
//   (per-axis SD >= 0.15 mg = the sensor's own noise on a 1-s mean). Off the wrist the strap writes no R18 at all (30 of 30 A WRIST_OFF..WRIST_ON spans: 0 rows), so real
//   off-wrist time is already a gap (= missing) and never reaches this class.
// RULE: a second is masked when it lies in a stretch of >= FLAT_S (120) consecutive valid seconds (no gap > MAX_GAP_S between them) in which every axis stays within FLAT_G
//   (0.05 mg = 20 grid steps) peak to peak. That is far below anything a worn strap wrote (see FlatGuardTest and the agent's report for the margins); a stuck sensor, a frozen
//   register, a replayed / synthetic constant stream or a hold of more than 2 min trips it.
// Pure Java: no android.* reference.

final class MotionSanity {
    private MotionSanity() {}

    /** Peak-to-peak limit on every axis, g: 0.05 mg (his quietest worn 2-min stretch: see the report; the sensor's 1-s-mean noise SD is about 0.15 mg). */
    static final double FLAT_G = 5e-5;
    /** Shortest flat stretch that is masked, in valid seconds. */
    static final int FLAT_S = 120;
    /** A gap in ts longer than this (s) ends a stretch. */
    static final long MAX_GAP_S = 60;

    static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    /**
     * For every sample i, the first index s(i) of the longest run [s(i), i] of valid samples (all three axes finite, no ts gap > MAX_GAP_S inside) in which every axis stays
     * within thrG peak to peak; -1 where sample i is not valid. O(n) (two pointers, one monotone min and max queue per axis). ts may be null (1 sample a second, no gaps).
     */
    static int[] flatStarts(long[] ts, double[] gx, double[] gy, double[] gz, double thrG) {
        int n = gx == null ? 0 : gx.length;
        int[] st = new int[n];
        if (n == 0 || gy == null || gz == null || gy.length < n || gz.length < n) { java.util.Arrays.fill(st, -1); return st; }
        if (!(thrG >= 0)) thrG = 0;                               // a negative or NaN limit = exact repeats only
        double[][] a = {gx, gy, gz};
        int[][] qmax = new int[3][n], qmin = new int[3][n];
        int[] hmax = new int[3], tmax = new int[3], hmin = new int[3], tmin = new int[3];
        int s = 0;
        for (int i = 0; i < n; i++) {
            boolean ok = fin(gx[i]) && fin(gy[i]) && fin(gz[i]);
            if (!ok) { st[i] = -1; s = i + 1; for (int k = 0; k < 3; k++) { hmax[k] = tmax[k] = hmin[k] = tmin[k] = 0; } continue; }
            if (i > s && ts != null && Math.abs(ts[i] - ts[i - 1]) > MAX_GAP_S) { s = i; for (int k = 0; k < 3; k++) { hmax[k] = tmax[k] = hmin[k] = tmin[k] = 0; } }
            for (int k = 0; k < 3; k++) {
                double v = a[k][i];
                while (tmax[k] > hmax[k] && a[k][qmax[k][tmax[k] - 1]] <= v) tmax[k]--;
                qmax[k][tmax[k]++] = i;
                while (tmin[k] > hmin[k] && a[k][qmin[k][tmin[k] - 1]] >= v) tmin[k]--;
                qmin[k][tmin[k]++] = i;
            }
            while (true) {
                boolean in = true;
                for (int k = 0; k < 3 && in; k++) if (a[k][qmax[k][hmax[k]]] - a[k][qmin[k][hmin[k]]] > thrG) in = false;
                if (in) break;
                s++;
                for (int k = 0; k < 3; k++) { if (qmax[k][hmax[k]] < s) hmax[k]++; if (qmin[k][hmin[k]] < s) hmin[k]++; }
            }
            st[i] = s;
        }
        return st;
    }

    /** true where the sample lies in a flat stretch: >= minS valid samples with every axis within thrG peak to peak (see flatStarts). Never null; length = gx.length (0 for null). */
    static boolean[] flatMask(long[] ts, double[] gx, double[] gy, double[] gz, double thrG, int minS) {
        int n = gx == null ? 0 : gx.length;
        boolean[] m = new boolean[n];
        if (n == 0 || gy == null || gz == null || gy.length < n || gz.length < n) return m;
        int[] st = flatStarts(ts, gx, gy, gz, thrG);
        int done = -1;                                            // highest index already marked
        for (int i = 0; i < n; i++) {
            if (st[i] < 0 || i - st[i] + 1 < minS) continue;
            for (int j = Math.max(st[i], done + 1); j <= i; j++) m[j] = true;
            done = i;
        }
        return m;
    }

    /** The stager's guard: sets gx / gy / gz to NaN in place on every flat second (FLAT_G, FLAT_S). Returns the number of seconds masked (0 = nothing changed). */
    static int maskFlat(long[] ts, double[] gx, double[] gy, double[] gz) {
        boolean[] m = flatMask(ts, gx, gy, gz, FLAT_G, FLAT_S);
        int c = 0;
        for (int i = 0; i < m.length; i++) if (m[i]) { gx[i] = Double.NaN; gy[i] = Double.NaN; gz[i] = Double.NaN; c++; }
        return c;
    }
}
