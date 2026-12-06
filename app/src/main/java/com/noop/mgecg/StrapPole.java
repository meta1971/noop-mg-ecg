// FILE VERSION 0.116.0 (6 Dec 2026): NEW. Undoes the strap's first-order analogue high-pass (corner fc, about 0.40 Hz; strap A 0.393) on a
// trace in microvolts and puts a gentle 0.05 Hz pole in its place, so T, ST and the slow parts of the beat are drawn and measured as the skin
// signal rather than as the strap recorded them. Shared by ProAnalysis (Pro report and beat bank), the report strip and the replay trace.
// H(z) = g (1 - pO z^-1) / (1 - pN z^-1), pO = exp(-2 pi fc / 500), pN = exp(-2 pi 0.05 / 500), g = (1 + pN) / (1 + pO): gain 1 at high frequency (without g the strap pole + this filter
// read 0.22 % low at every frequency above 1 Hz for fc 0.40); DC gain g (1 - pO) / (1 - pN)
// (about 8 for 0.40 -> 0.05 Hz), so every caller removes DC afterwards with its own high-pass (all current callers already do).
// The state is settled on the first finite sample; a NaN passes through as NaN and the filter settles again on the next finite sample.
package com.noop.mgecg;

final class StrapPole {
    private StrapPole() { }

    static final double FS = 500.0;
    /** The pole put in place of the strap's own (Hz). */
    static final double NEW_FC_HZ = 0.05;

    /** shift(x, fcOld, 0.05). fcOld <= 0 returns a copy of x. */
    static double[] shift(double[] x, double fcOld) { return shift(x, fcOld, NEW_FC_HZ); }

    static double[] shift(double[] x, double fcOld, double fcNew) {
        if (x == null) return null;
        double[] y = new double[x.length];
        if (!(fcOld > 0) || !(fcNew > 0) || fcNew >= fcOld) { System.arraycopy(x, 0, y, 0, x.length); return y; }
        double pO = Math.exp(-2 * Math.PI * fcOld / FS), pN = Math.exp(-2 * Math.PI * fcNew / FS);
        double dc = (1 - pO) / (1 - pN), g = (1 + pN) / (1 + pO);      // g: unity gain at Nyquist (the strap pole x this filter is then within 0.01 % of the 0.05 Hz pole alone above 1 Hz)
        boolean settled = false;
        double xp = 0, yp = 0;
        for (int i = 0; i < x.length; i++) {
            double v = x[i];
            if (Double.isNaN(v) || Double.isInfinite(v)) { y[i] = Double.NaN; settled = false; continue; }
            if (!settled) { xp = v; yp = v * dc; settled = true; }
            double o = v - pO * xp + pN * yp;
            y[i] = g * o; xp = v; yp = o;
        }
        return y;
    }

    /** The same on a float trace (the replay / strip paths keep floats). */
    static float[] shift(float[] x, double fcOld) {
        if (x == null) return null;
        double[] d = new double[x.length];
        for (int i = 0; i < x.length; i++) d[i] = x[i];
        double[] o = shift(d, fcOld, NEW_FC_HZ);
        float[] f = new float[x.length];
        for (int i = 0; i < x.length; i++) f[i] = (float) o[i];
        return f;
    }
}
