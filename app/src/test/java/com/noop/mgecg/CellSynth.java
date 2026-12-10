package com.noop.mgecg;

import java.util.Random;

/**
 * Synthetic cell-step / R2-ladder pulls (test helper, NOT strap data): the model of gen_cell.py / gen_ladder.py (t4) in Java with java.util.Random: per-step levels at
 * the input, the wearer's ECG (QRS 12 ms, T 50 ms, 62 bpm with jitter), breathing wander, the strap pole ts (one-pole high-pass), the +3 % step before ('pre') or after
 * ('post', with a hold) the high-pass, FIR [0.22 0.64 0.14], white noise, rounding, the rail at 126,976 counts. Returns a CellStepFit.Pull on the 500 Hz grid.
 */
final class CellSynth {
    double K = CellStepFit.K120, ts = 0.405, ecgUv = 250, noise = 30, jitter = 1.5, wanderUv = 5, dur = 425, gsG = 0.03, gsThr = 58000, gsHold = 0, atten = 1.0;
    String gs = null; long seed = 1;
    /** schedule: {t s, sign, level mV} (a level of NaN = V of the run). */
    double[][] sched;

    CellStepFit.Pull make(double vMv) {
        int FS = 500, n = (int) (dur * FS); Random rng = new Random(seed), rb = new Random(seed + 7919); double dt = 1.0 / FS;
        double[] step = new double[n];
        for (double[] e : sched) { double tt = e[0] + jitter * (2 * rng.nextDouble() - 1); double lv = Double.isNaN(e[2]) ? vMv : e[2]; int i0 = (int) Math.ceil(tt * FS); for (int i = Math.max(0, i0); i < n; i++) step[i] = e[1] > 0 ? lv * 1000.0 * atten : 0.0; }
        double[] ecg = new double[n]; double tb = 0.5;
        while (tb < dur) { int c = (int) (tb * FS); for (int k = Math.max(0, c - 40); k < Math.min(n, c + 250); k++) { double t = k * dt - tb; ecg[k] += ecgUv * Math.exp(-0.5 * (t / 0.012) * (t / 0.012)) + 0.3 * ecgUv * Math.exp(-0.5 * ((t - 0.28) / 0.05) * ((t - 0.28) / 0.05)); } tb += 60 / 62.0 + 0.02 * rng.nextGaussian(); }
        double f1 = 0.20 + 0.13 * rb.nextDouble(), f2 = 0.05 + 0.05 * rb.nextDouble(), p1 = 6.3 * rb.nextDouble(), p2 = 6.3 * rb.nextDouble();
        double[] u = new double[n];
        for (int i = 0; i < n; i++) { double t = i * dt; u[i] = (step[i] + ecg[i] + wanderUv * Math.sin(2 * Math.PI * f1 * t + p1) + 0.5 * wanderUv * Math.sin(2 * Math.PI * f2 * t + p2)) / K; if ("pre".equals(gs) && Math.abs(u[i]) > gsThr) u[i] *= 1 + gsG; }
        double a = ts / (ts + dt), yp = 0, xp = u[0]; double[] y = new double[n];
        for (int i = 0; i < n; i++) { yp = a * (yp + u[i] - xp); xp = u[i]; y[i] = yp; }
        if ("post".equals(gs)) { int h = (int) Math.round(gsHold * FS), last = -10000000; double[] z = y.clone(); for (int i = 0; i < n; i++) { if (Math.abs(y[i]) > gsThr) last = i; if (i - last <= h) z[i] = y[i] * (1 + gsG); } y = z; }
        double[] t = new double[n], c = new double[n]; boolean[] rail = new boolean[n];
        for (int i = 0; i < n; i++) { double v = 0.22 * y[i] + (i >= 1 ? 0.64 * y[i - 1] : 0) + (i >= 2 ? 0.14 * y[i - 2] : 0) + noise * rng.nextGaussian(); v = Math.rint(v); if (v > 126976) v = 126976; if (v < -126976) v = -126976; c[i] = v; t[i] = 1797000000 + 2.52 + i * dt; rail[i] = Math.abs(v) >= 126900; }
        return CellStepFit.grid(t, c, null, null, rail, Double.NaN);
    }

    static double[][] cellSchedule() { double[][] s = new double[6][]; double[] tt = CellStepFit.SCHED_T; for (int i = 0; i < 6; i++) s[i] = new double[] { tt[i], CellStepFit.SCHED_S[i], Double.NaN }; return s; }
    static double[][] ladderSchedule(double[] V) { double[][] d = LadderFit.L3, s = new double[d.length][]; for (int i = 0; i < d.length; i++) s[i] = new double[] { d[i][0], d[i][1], V[(int) d[i][2]] }; return s; }
}
