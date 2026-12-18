package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (FLATGUARD) NEW. MotionSanity on synthetic gravity only (agent flatguard, 44 checks).

import java.util.Arrays;
import java.util.Random;

/** 0.145.0 FLATGUARD (agent flatguard; OVERNIGHT 3): MotionSanity's flat-gravity mask and its effect on SleepStagerV3 (constant gravity -> the designed missing-motion path; real-like still noise untouched). */
public class MotionSanityTest {
    static final double Q = 1.0 / 409600.0;                       // the gravity grid: 1-s mean of 100 samples at 0.244 mg LSB

    static long[] secs(int n, long t0) { long[] t = new long[n]; for (int i = 0; i < n; i++) t[i] = t0 + i; return t; }
    static double[] fill(int n, double v) { double[] a = new double[n]; Arrays.fill(a, v); return a; }
    static int count(boolean[] m) { int c = 0; for (boolean b : m) if (b) c++; return c; }
    static boolean allIn(boolean[] m, int a, int b, boolean v) { for (int i = a; i < b; i++) if (m[i] != v) return false; return true; }
    /** A still worn wrist: a posture plus Gaussian noise of sd g per axis (his quietest 5-min windows: per-axis SD >= 0.15 mg). */
    static double[][] still(int n, double sd, long seed) {
        Random r = new Random(seed); double[][] g = new double[3][n];
        for (int i = 0; i < n; i++) { g[0][i] = 0.12 + sd * r.nextGaussian(); g[1][i] = -0.31 + sd * r.nextGaussian(); g[2][i] = 0.94 + sd * r.nextGaussian(); }
        return g;
    }
    static boolean[] mask(long[] ts, double[][] g) { return MotionSanity.flatMask(ts, g[0], g[1], g[2], MotionSanity.FLAT_G, MotionSanity.FLAT_S); }

    public static void main(String[] args) {
        T.suite("MotionSanityTest");
        T.near("FLAT_G = 0.05 mg", 5e-5, MotionSanity.FLAT_G, 0);
        T.eq("FLAT_S = 120 s", 120, MotionSanity.FLAT_S);
        T.eq("MAX_GAP_S = 60 s", 60L, MotionSanity.MAX_GAP_S);

        // 1. constant gravity is masked whole, in place, and the count is returned
        { int n = 600; long[] ts = secs(n, 1797000000L); double[] x = fill(n, 0), y = fill(n, 0), z = fill(n, 1);
          int c = MotionSanity.maskFlat(ts, x, y, z);
          T.eq("constant 600 s: 600 masked", 600, c);
          boolean allNan = true; for (int i = 0; i < n; i++) if (!Double.isNaN(x[i]) || !Double.isNaN(y[i]) || !Double.isNaN(z[i])) allNan = false;
          T.ok("constant 600 s: every axis NaN", allNan);
          T.eq("second call on the NaN result masks nothing", 0, MotionSanity.maskFlat(ts, x, y, z)); }

        // 2. duration edge: 119 s constant inside real-like noise stays, 120 s is masked exactly (no bleed into the noise)
        for (int L : new int[] {119, 120, 121}) {
            int n = 1200; long[] ts = secs(n, 1797000000L); double[][] g = still(n, 1.5e-4, 7 + L);
            for (int i = 500; i < 500 + L; i++) { g[0][i] = 0.2; g[1][i] = -0.3; g[2][i] = 0.93; }
            boolean[] m = mask(ts, g);
            if (L < 120) T.eq("constant " + L + " s in noise: nothing masked", 0, count(m));
            else { T.eq("constant " + L + " s in noise: exactly " + L + " masked", L, count(m)); T.ok("constant " + L + " s: the masked seconds are the flat ones", allIn(m, 500, 500 + L, true)); }
        }

        // 3. sub-noise-floor jitter (+-1 grid step, 2.4 ug) is still flat
        { int n = 900; long[] ts = secs(n, 1797000000L); Random r = new Random(3); double[][] g = new double[3][n];
          for (int i = 0; i < n; i++) { g[0][i] = 0.1 + Q * (r.nextInt(3) - 1); g[1][i] = 0.2 + Q * (r.nextInt(3) - 1); g[2][i] = 0.97 + Q * (r.nextInt(3) - 1); }
          T.eq("+-1 grid step jitter, 900 s: all masked", n, count(mask(ts, g))); }
        { int n = 900; long[] ts = secs(n, 1797000000L); Random r = new Random(4); double[][] g = new double[3][n];
          for (int i = 0; i < n; i++) { g[0][i] = 0.1 + 2e-5 * (r.nextDouble() - 0.5); g[1][i] = 0.2 + 2e-5 * (r.nextDouble() - 0.5); g[2][i] = 0.97 + 2e-5 * (r.nextDouble() - 0.5); }
          T.eq("uniform 0.02 mg p2p jitter: all masked", n, count(mask(ts, g))); }

        // 4. real-like still wrists are never masked: his sensor floor (0.15 mg SD) and well below it
        for (double sd : new double[] {1.5e-4, 1e-4, 5e-5, 3e-5}) {
            int n = 8 * 3600; long[] ts = secs(n, 1797000000L);
            T.eq("still wrist, SD " + (sd * 1000) + " mg, 8 h: nothing masked", 0, count(mask(ts, still(n, sd, (long) (sd * 1e7)))));
        }
        // a quiet axis pair is not enough: one live axis keeps the second
        { int n = 900; long[] ts = secs(n, 1797000000L); double[][] g = still(n, 1.5e-4, 11); Arrays.fill(g[0], 0.1); Arrays.fill(g[1], 0.2);
          T.eq("two axes constant, one with noise: nothing masked", 0, count(mask(ts, g))); }
        // slow posture creep of 1 mg per 2 min is movement; a creep of 0.01 mg per 2 min is not physical
        { int n = 1800; long[] ts = secs(n, 1797000000L); double[][] g = new double[3][n];
          for (int i = 0; i < n; i++) { g[0][i] = 0.1 + 1e-3 * i / 120.0; g[1][i] = 0.2; g[2][i] = 0.97; }
          T.eq("drift 1 mg / 2 min, axes otherwise frozen: nothing masked", 0, count(mask(ts, g)));
          for (int i = 0; i < n; i++) g[0][i] = 0.1 + 1e-5 * i / 120.0;
          T.eq("drift 0.01 mg / 2 min: all masked", n, count(mask(ts, g))); }

        // 5. gaps and missing seconds end a stretch
        { long[] ts = new long[200]; for (int i = 0; i < 100; i++) ts[i] = 1797000000L + i; for (int i = 100; i < 200; i++) ts[i] = 1797000000L + 99 + 61 + (i - 100);
          double[] x = fill(200, 0.1), y = fill(200, 0.2), z = fill(200, 0.97);
          T.eq("100 s + 61-s gap + 100 s constant: nothing masked (gap > 60 s)", 0, count(MotionSanity.flatMask(ts, x, y, z, MotionSanity.FLAT_G, MotionSanity.FLAT_S)));
          for (int i = 100; i < 200; i++) ts[i] = 1797000000L + 99 + 60 + (i - 100);
          T.eq("100 s + 60-s gap + 100 s constant: all 200 masked", 200, count(MotionSanity.flatMask(ts, x, y, z, MotionSanity.FLAT_G, MotionSanity.FLAT_S))); }
        { int n = 201; long[] ts = secs(n, 1797000000L); double[] x = fill(n, 0.1), y = fill(n, 0.2), z = fill(n, 0.97); y[100] = Double.NaN;
          boolean[] m = MotionSanity.flatMask(ts, x, y, z, MotionSanity.FLAT_G, MotionSanity.FLAT_S);
          T.eq("100 + NaN + 100 constant: nothing masked", 0, count(m));
          z[100] = Double.POSITIVE_INFINITY; y[100] = 0.2;
          T.eq("an infinite value also ends a stretch", 0, count(MotionSanity.flatMask(ts, x, y, z, MotionSanity.FLAT_G, MotionSanity.FLAT_S))); }
        { int n = 300; double[] x = fill(n, 0.1), y = fill(n, 0.2), z = fill(n, 0.97);
          T.eq("ts null = 1 Hz without gaps", n, count(MotionSanity.flatMask(null, x, y, z, MotionSanity.FLAT_G, MotionSanity.FLAT_S))); }

        // 6. array edges, empty and null input
        { int n = 1000; long[] ts = secs(n, 1797000000L); double[][] g = still(n, 1.5e-4, 21);
          for (int i = 0; i < 150; i++) { g[0][i] = 0.1; g[1][i] = 0.2; g[2][i] = 0.97; }
          for (int i = n - 130; i < n; i++) { g[0][i] = -0.4; g[1][i] = 0.5; g[2][i] = 0.75; }
          boolean[] m = mask(ts, g);
          T.ok("flat at the start: first 150 masked", allIn(m, 0, 150, true));
          T.ok("flat at the end: last 130 masked", allIn(m, n - 130, n, true));
          T.eq("only those 280", 280, count(m)); }
        T.eq("null gx: empty mask", 0, MotionSanity.flatMask(null, null, null, null, MotionSanity.FLAT_G, MotionSanity.FLAT_S).length);
        T.eq("null gy: nothing masked", 0, count(MotionSanity.flatMask(null, fill(300, 0.1), null, fill(300, 1), MotionSanity.FLAT_G, MotionSanity.FLAT_S)));
        T.eq("length 0", 0, MotionSanity.maskFlat(new long[0], new double[0], new double[0], new double[0]));
        T.eq("negative limit = exact repeats only", 300, count(MotionSanity.flatMask(null, fill(300, 0.1), fill(300, 0.2), fill(300, 1), -1, 120)));

        // 6b. the limit is inclusive: peak to peak exactly equal to it is flat, a hair more is not
        { int n = 300; double h = Math.scalb(1.0, -15); double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = 0.5 + (i % 2) * h;
          T.eq("p2p = limit: flat", n, count(MotionSanity.flatMask(null, x, fill(n, 0.25), fill(n, 0.75), h, 120)));
          T.eq("p2p > limit: not flat", 0, count(MotionSanity.flatMask(null, x, fill(n, 0.25), fill(n, 0.75), Math.nextDown(h), 120))); }

        // 7. flatStarts: the longest flat run ending at each sample
        { double[] x = {0, 0, 0, 1, 1, Double.NaN, 2, 2}, y = new double[8], z = new double[8];
          int[] s = MotionSanity.flatStarts(null, x, y, z, 0);
          T.eq("flatStarts", "[0, 0, 0, 3, 3, -1, 6, 6]", Arrays.toString(s)); }

        // 8. the stager: constant gravity after the guard = gravity NaN (the designed path), label for label; still-wrist noise is not touched
        { int n = 6 * 3600; long start = 1797000000L - (1797000000L % 30);
          SleepStagerV3.Input base = night(n, start);
          SleepStagerV3.Input c = night(n, start), nn = night(n, start), q = night(n, start);
          Arrays.fill(c.gx, 0.0); Arrays.fill(c.gy, 0.0); Arrays.fill(c.gz, 1.0);
          Arrays.fill(nn.gx, Double.NaN); Arrays.fill(nn.gy, Double.NaN); Arrays.fill(nn.gz, Double.NaN);
          SleepStagerV3.Result rC = SleepStagerV3.stage(c);
          T.eq("guard masks every constant second", c.ts.length, MotionSanity.maskFlat(c.ts, c.gx, c.gy, c.gz));
          SleepStagerV3.Result rG = SleepStagerV3.stage(c), rN = SleepStagerV3.stage(nn);
          T.eq("constant + guard: labels = gravity NaN", Arrays.toString(rN.label), Arrays.toString(rG.label));
          T.eq("constant + guard: confidence = gravity NaN", Arrays.toString(rN.conf), Arrays.toString(rG.conf));
          T.eq("constant + guard: motion epochs 0", 0, rG.epM);
          T.ok("without the guard the constant night had motion epochs", rC.epM > 0);
          SleepStagerV3.Result rB = SleepStagerV3.stage(base);
          T.eq("still-wrist noise: guard masks nothing", 0, MotionSanity.maskFlat(q.ts, q.gx, q.gy, q.gz));
          SleepStagerV3.Result rQ = SleepStagerV3.stage(q);
          T.eq("still-wrist noise: labels unchanged by the guard", Arrays.toString(rB.label), Arrays.toString(rQ.label)); }

        // 9. fromR18 calls the guard: R18 frames with frozen gravity come out NaN, frames with live gravity come out as written
        { java.util.List<byte[]> fr = new java.util.ArrayList<byte[]>(); long t0 = 1797000000L; Random r = new Random(5);
          for (int i = 0; i < 1200; i++) { boolean frozen = i >= 300 && i < 900;
            fr.add(r18(t0 + i, frozen ? 0.3f : (float) (0.1 + 1.5e-4 * r.nextGaussian()), frozen ? 0.1f : (float) (0.2 + 1.5e-4 * r.nextGaussian()), frozen ? 0.95f : (float) (0.97 + 1.5e-4 * r.nextGaussian()))); }
          SleepStagerV3.Input in = SleepStagerV3.fromR18(fr, t0 + 300, t0 + 900, null);
          int nanIn = 0, nanOut = 0; for (int i = 0; i < in.ts.length; i++) { boolean fz = in.ts[i] >= t0 + 300 && in.ts[i] < t0 + 900; if (Double.isNaN(in.gx[i])) { if (fz) nanIn++; else nanOut++; } }
          T.eq("fromR18: 600 frozen seconds -> NaN", 600, nanIn);
          T.eq("fromR18: live seconds kept", 0, nanOut); }

        System.exit(T.done());
    }

    /** A 6-h synthetic night (heart rate with a 90-min cycle, beats, a still wrist with sensor noise and rare turns). */
    static SleepStagerV3.Input night(int n, long start) {
        Random r = new Random(41);
        SleepStagerV3.Input in = new SleepStagerV3.Input();
        in.start = start; in.end = start + n;
        in.ts = new long[n]; in.hr = new double[n]; in.gx = new double[n]; in.gy = new double[n]; in.gz = new double[n]; in.state = new int[n]; in.skin = new double[n]; in.ambient = new double[n];
        double px = 0.1, py = 0.2, pz = 0.97;
        java.util.List<Double> bt = new java.util.ArrayList<Double>(), rr = new java.util.ArrayList<Double>();
        for (int i = 0; i < n; i++) {
            in.ts[i] = start + i;
            double cyc = Math.sin(2 * Math.PI * i / 5400.0);
            in.hr[i] = 58 - 5 * Math.max(0, cyc) + 3 * Math.max(0, -cyc) + 1.5 * r.nextGaussian();
            if (r.nextDouble() < 0.002) { px = 0.1 + 0.3 * r.nextGaussian(); py = 0.2 + 0.3 * r.nextGaussian(); pz = Math.sqrt(Math.max(0.05, 1 - px * px - py * py)); }
            in.gx[i] = px + 1.5e-4 * r.nextGaussian(); in.gy[i] = py + 1.5e-4 * r.nextGaussian(); in.gz[i] = pz + 1.5e-4 * r.nextGaussian();
            in.state[i] = -1; in.skin[i] = Double.NaN; in.ambient[i] = Double.NaN;
        }
        double t = start + 0.5, hv = 0;
        while (t < start + n - 1) { double h = in.hr[(int) (t - start)]; hv = 0.7 * hv + 13 * r.nextGaussian(); double ibi = 60000.0 / h + hv; bt.add(t); rr.add(ibi); t += ibi / 1000.0; }
        in.beatT = new double[bt.size()]; in.beatRr = new double[bt.size()];
        for (int i = 0; i < bt.size(); i++) { in.beatT[i] = bt.get(i); in.beatRr[i] = rr.get(i); }
        in.beatSource = "optical";
        return in;
    }

    /** A minimal R18 record (history type 47, layout 18): ts u32 @15, heart rate @22, gravity f32 @45/49/53, state SLEEP. */
    static byte[] r18(long ts, float x, float y, float z) {
        byte[] f = new byte[124];
        f[0] = (byte) 0xAA; f[8] = 47; f[9] = 18;
        for (int k = 0; k < 4; k++) f[15 + k] = (byte) (ts >>> (8 * k));
        f[22] = 58; f[81] = (byte) (2 << 4);
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(f).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.putFloat(45, x); b.putFloat(49, y); b.putFloat(53, z);
        return f;
    }
}
