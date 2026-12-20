package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (R2) NEW. StrapR17 = trunc(HP_Q24(floor(FIR(trunc(notch(trunc uv)))))) on SYNTHETIC R16 counts: the model equals an independent array implementation
//   of that chain written here sample for sample (batch and streaming), the Q24 coefficients, the steady state of a constant input (0 at once when primed), the decimation index, and that the
//   0.116.0 form (trunc(Z - rint(Z - HP(Z)))) differs on some samples (the change is real). Held pairs (off the repo): 97.55 % exact (was 96.63 %). Synthetic data only.

public final class StrapR17ChainTest {
    private StrapR17ChainTest() {}

    /** The chain as plain arrays, from zero state: returns {R17 per R16 index n (valid where (n + 102) % 5 == 0), old form}. */
    static double[][] reference(int[] c) {
        int N = c.length; double[] x = new double[N], w = new double[N], u = new double[N], s = new double[N], Z = new double[N], y = new double[N], yo = new double[N], newOut = new double[N], oldOut = new double[N];
        double b50 = 0.94448458877032793, a150 = -1.5282081664808578, a250 = 0.88896917754065596, b60 = 0.93593110693958725, a160 = -1.3645288287735065, a260 = 0.8718622138791744;
        double[] h = StrapR17.lpTaps();
        for (int n = 0; n < N; n++) {
            x[n] = (double) (((long) c[n] * 1000000L) / 15728640L);
            w[n] = b50 * x[n] + a150 * at(x, n - 1) + b50 * at(x, n - 2) - a150 * at(w, n - 1) - a250 * at(w, n - 2);
            u[n] = b60 * w[n] + a160 * at(w, n - 1) + b60 * at(w, n - 2) - a160 * at(u, n - 1) - a260 * at(u, n - 2);
            s[n] = (double) (long) u[n];
        }
        for (int n = 0; n < N; n++) {
            double z = 0; for (int m = 0; m < 30; m++) z += h[m] * (at(s, n - m) + at(s, n - 59 + m)); Z[n] = z;
        }
        double[] fz = new double[N]; for (int n = 0; n < N; n++) fz[n] = Math.floor(Z[n]);
        for (int n = 0; n < N; n++) {
            y[n] = StrapR17.HPQ_B0 * fz[n] + StrapR17.HPQ_B1 * at(fz, n - 1) + StrapR17.HPQ_B0 * at(fz, n - 2) - StrapR17.HPQ_A1 * at(y, n - 1) - StrapR17.HPQ_A2 * at(y, n - 2);
            newOut[n] = (double) (long) y[n];
            yo[n] = 0.99556698656926557 * Z[n] - 1.9911339731385311 * at(Z, n - 1) + 0.99556698656926557 * at(Z, n - 2) + 1.9911143324339067 * at(yo, n - 1) - 0.99115361384315537 * at(yo, n - 2);
            oldOut[n] = (double) (long) (Z[n] - Math.rint(Z[n] - yo[n]));
        }
        return new double[][] { newOut, oldOut };
    }
    static double at(double[] a, int i) { return i < 0 ? 0 : a[i]; }

    /** A synthetic ECG-like count stream: 1.1 Hz beats (sharp R, slow T), a slow baseline wander and a little 50 Hz, as R16 counts. */
    static int[] synth(int n, long seed) {
        java.util.Random rnd = new java.util.Random(seed); int[] c = new int[n];
        for (int i = 0; i < n; i++) {
            double t = i / 500.0, ph = (t * 1.1) % 1.0;
            double uv = 900 * Math.exp(-Math.pow((ph - 0.3) / 0.012, 2)) - 150 * Math.exp(-Math.pow((ph - 0.33) / 0.01, 2)) + 220 * Math.exp(-Math.pow((ph - 0.6) / 0.05, 2))
                    + 300 * Math.sin(2 * Math.PI * 0.2 * t) + 25 * Math.sin(2 * Math.PI * 50 * t) + 8 * rnd.nextGaussian();
            c[i] = (int) Math.round(uv / StrapR17.UV_PER_COUNT);
        }
        return c;
    }

    public static void main(String[] a) {
        T.suite("StrapR17ChainTest");
        T.ok("R2: Q24 coefficients as the strap's (b0 0.9955669641494751, b1 -2 b0, a1 -1.9911142587661743, a2 0.9911535382270813)", StrapR17.HPQ_B0 == 0.9955669641494751 && StrapR17.HPQ_B1 == -2 * 0.9955669641494751
                && StrapR17.HPQ_A1 == -1.9911142587661743 && StrapR17.HPQ_A2 == 0.9911535382270813);
        T.ok("R2: the coefficients sit on the 2^-24 grid (truncated, not the design values)", isQ24(StrapR17.HPQ_B0) && isQ24(StrapR17.HPQ_A1) && isQ24(StrapR17.HPQ_A2));
        int total = 0, same = 0, oldSame = 0, idx = 0;
        for (long seed = 1; seed <= 3; seed++) {
            int[] c = synth(15000, seed);
            double[][] ref = reference(c); int[] m = StrapR17.run(c).r17;
            boolean ok = true; int cmp = 0;
            for (int n = 0; n < c.length; n++) {
                if ((n + StrapR17.OFFSET) % StrapR17.DECIM != 0) continue;
                int j = (n + StrapR17.OFFSET) / StrapR17.DECIM; if (j < StrapR17.FIRST_INDEX || j >= m.length) continue;
                cmp++; total++; if (m[j] == (int) ref[0][n]) same++; else ok = false; if (m[j] == (int) ref[1][n]) oldSame++;
                if (seed == 1 && j == 1000) idx = n;
            }
            T.ok("R2: synthetic reading " + seed + ": the model = trunc(HP_Q24(floor(FIR(trunc(notch(trunc uv)))))) sample for sample (" + cmp + " R17 samples)", ok && cmp > 2900);
        }
        T.eq("R2: R17 index j lines up with R16 index 5j - 102 (j 1000 <-> n 4898)", 4898, idx);
        T.ok("R2: the 0.116.0 form differs on some samples (" + (total - oldSame) + " of " + total + "): the change is real", oldSame < total && total - oldSame < total / 5);
        int[] c = synth(8000, 9); StrapR17 f = new StrapR17(); int[] st = new int[StrapR17.run(c).r17.length]; int got = 0;
        for (int v : c) { f.push(v); while (f.available() > 0) { long j = f.nextIndex(); st[(int) j] = f.pull(); got++; } }
        T.ok("R2: streaming push / pull = batch (" + got + " values)", java.util.Arrays.equals(st, StrapR17.run(c).r17));
        int[] dc = new int[6000]; java.util.Arrays.fill(dc, 12000);
        int[] p = StrapR17.run(dc, true).r17; boolean zero = true; for (int j = StrapR17.FIRST_INDEX; j < p.length; j++) zero &= p[j] == 0;
        T.ok("R2: primed on a constant input: R17 is 0 from the first sample (the high-pass in its steady state on floor(Z))", zero);
        int[] q = StrapR17.run(dc, false).r17; int last = q[q.length - 1];
        T.ok("R2: from zero state a constant input settles to 0 (|last| " + Math.abs(last) + " <= 1)", Math.abs(last) <= 1);
        System.exit(T.done());
    }

    static boolean isQ24(double v) { double k = v * (1 << 24); return Math.abs(k - Math.rint(k)) < 1e-6; }
}
