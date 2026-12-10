package com.noop.mgecg;

import java.util.Random;

/**
 * Synthetic 500 Hz strap records of the Scale lab rig (test helper, NOT strap data). The chain (decode log): WAV x old phone's full scale -> the old phone's output
 * high-pass (one pole tau1) = the lead across T-S (what the DC meter reads) -> + the wearer's ECG and wander -> / K (uV per count) -> the strap's own high-pass (pole ts)
 * -> optional +3 % level step -> FIR [0.22 0.64 0.14] (as gen_cell.py) -> + 50 Hz hum + white noise -> rounded, clipped at the rail. Together
 * H = G P s^2 / ((1 + tau1 s)(1 + ts s)). Every random part is seeded.
 */
final class HoldSynth {
    interface Wav { double at(double fileS); }

    double tau1 = 0.34, ts = 0.40, K = CellStepFit.K120, vfs = 514.4, playAt = 10.3, secs = 0;
    double humRms = 1200, noise = 30, wanderUv = 30, rUv = 1000, bpm = 62, meterOffset = -0.1, meterJitterS = 0.4;
    /** step: 0 none, 1 after the high-pass (|y| > 58,000 and hold s after it), 2 before it (|input| > 58,000). */
    int step = 0; double stepHold = 0.6, stepG = 0.03, stepThr = 58000;
    long seed = 1;
    double[] lead;   // mV across T-S on the 500 Hz grid (after the run)

    HoldRun.Data make(Wav w, double fileSeconds) {
        int FS = 500; double dur = playAt + fileSeconds + 8.0; if (secs > 0) dur = secs; int n = (int) (dur * FS);
        Random rng = new Random(seed), rb = new Random(seed + 7919);
        double dt = 1.0 / FS, a1 = tau1 / (tau1 + dt), a2 = ts / (ts + dt);
        lead = new double[n]; double[] u = new double[n];
        double yp = 0, xp = 0;
        for (int i = 0; i < n; i++) { double f = i * dt - playAt; double src = f >= 0 && f < fileSeconds ? vfs * w.at(f) : 0; yp = a1 * (yp + src - xp); xp = src; lead[i] = yp; }
        double[] ecg = new double[n]; double tb = 0.5; double wf1 = 0.20 + 0.13 * rb.nextDouble(), wph = 6.3 * rb.nextDouble(), wf2 = 0.05 + 0.05 * rb.nextDouble(), wph2 = 6.3 * rb.nextDouble();
        while (tb < dur) {
            int c = (int) (tb * FS); for (int k = Math.max(0, c - 40); k < Math.min(n, c + 250); k++) { double t = k * dt - tb; ecg[k] += rUv * Math.exp(-0.5 * (t / 0.012) * (t / 0.012)) + 0.3 * rUv * Math.exp(-0.5 * ((t - 0.28) / 0.05) * ((t - 0.28) / 0.05)) - 0.15 * rUv * Math.exp(-0.5 * ((t - 0.025) / 0.01) * ((t - 0.025) / 0.01)); }
            tb += 60.0 / bpm + 0.02 * rng.nextGaussian();
        }
        for (int i = 0; i < n; i++) { double t = i * dt; double wd = wanderUv * Math.sin(2 * Math.PI * wf1 * t + wph) + 0.5 * wanderUv * Math.sin(2 * Math.PI * wf2 * t + wph2); u[i] = (lead[i] * 1000.0 + ecg[i] + wd) / K; if (step == 2 && Math.abs(u[i]) > stepThr) u[i] *= 1 + stepG; }
        double[] y = new double[n]; yp = 0; xp = u[0];
        for (int i = 0; i < n; i++) { yp = a2 * (yp + u[i] - xp); xp = u[i]; y[i] = yp; }
        if (step == 1) { int h = (int) Math.round(stepHold * FS), last = -1000000; for (int i = 0; i < n; i++) { if (Math.abs(y[i]) > stepThr) last = i; if (i - last <= h) y[i] *= 1 + stepG; } }
        double humA = humRms * Math.sqrt(2), hph = 6.3 * rb.nextDouble();
        HoldRun.Data D = new HoldRun.Data(); D.c = new double[n]; D.have = new boolean[n]; D.bad = new boolean[n];
        for (int i = 0; i < n; i++) {
            double v = 0.22 * y[i] + (i >= 1 ? 0.64 * y[i - 1] : 0) + (i >= 2 ? 0.14 * y[i - 2] : 0);
            v += humA * Math.sin(2 * Math.PI * 50 * i * dt + hph) + noise * rng.nextGaussian();
            v = Math.rint(v); if (v > 126976) v = 126976; if (v < -126976) v = -126976;
            D.c[i] = v; D.have[i] = true; D.bad[i] = Math.abs(v) >= 126900;
        }
        return D;
    }

    /** The 14 meter numbers: Z0 (offset), the twelve reads at their WAV times (+- jitter), Z1; to 0.1 mV as the DT832 shows them. */
    double[] meter() {
        Random r = new Random(seed + 31); double[] m = new double[HoldRun.N_METER];
        m[0] = q(meterOffset);
        for (int k = 0; k < 12; k++) m[k + 1] = q(leadAt(HoldRun.READ_T[k] + meterJitterS * (2 * r.nextDouble() - 1)) + meterOffset);
        m[13] = q(leadAt(HoldRun.READ_Z1) + meterOffset);
        return m;
    }
    double leadAt(double fileS) { int i = (int) Math.round((playAt + fileS) * 500); return i >= 0 && i < lead.length ? lead[i] : 0; }
    static double q(double mv) { return Math.rint(mv * 10.0) / 10.0; }
}
