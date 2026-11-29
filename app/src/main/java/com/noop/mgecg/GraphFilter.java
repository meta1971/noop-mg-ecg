package com.noop.mgecg;

// FILE VERSION 0.100.0 (29 Nov 2026): NEW. Display-only filters of the live ECG graph: a second-order Butterworth low-pass (40, 30 or 20 Hz at the graph's 100 Hz) and an optional first-order
// baseline stabiliser (0.5 Hz high-pass, started on the first sample so it does not ring). Pure Java, no Android. Nothing recorded, exported or analysed ever passes through here.

final class GraphFilter {
    private final double fs;
    private int lp = 0;
    private boolean stab = false;
    private double b0 = 1, b1 = 0, b2 = 0, a1 = 0, a2 = 0, x1, x2, y1, y2;
    private double hpA = 0, hpB = 1, hpX, hpY;
    private boolean lpWarm, hpWarm;

    static final double STAB_HZ = 0.5;

    GraphFilter(double fs) { this.fs = fs; design(); }

    /** Sets the low-pass corner (0 = off) and the stabiliser; a change restarts both filters on the next sample. */
    void configure(int lpHz, boolean stabOn) {
        if (lpHz == lp && stabOn == stab) return;
        lp = lpHz; stab = stabOn; design(); restart();
    }

    void restart() { lpWarm = false; hpWarm = false; }

    private void design() {
        if (lp <= 0 || lp >= fs * 0.49) { b0 = 1; b1 = 0; b2 = 0; a1 = 0; a2 = 0; }
        else {
            double k = Math.tan(Math.PI * lp / fs), r2 = Math.sqrt(2.0), norm = 1.0 / (1.0 + r2 * k + k * k);
            b0 = k * k * norm; b1 = 2 * b0; b2 = b0; a1 = 2.0 * (k * k - 1.0) * norm; a2 = (1.0 - r2 * k + k * k) * norm;
        }
        double kh = Math.tan(Math.PI * STAB_HZ / fs); hpA = (1.0 - kh) / (1.0 + kh); hpB = 1.0 / (1.0 + kh);      // bilinear first-order high-pass: -3 dB at exactly STAB_HZ, 0.9988 at 10 Hz
    }

    float process(float v) {
        if (lp <= 0 && !stab) return v;
        double x = v;
        if (stab) {
            if (!hpWarm) { hpX = x; hpY = 0; hpWarm = true; }
            double y = hpA * hpY + hpB * (x - hpX); hpX = x; hpY = y; x = y;
        }
        if (lp > 0) {
            if (!lpWarm) { x1 = x; x2 = x; y1 = x; y2 = x; lpWarm = true; }
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y; x = y;
        }
        return (float) x;
    }

    /** Gain of the low-pass at f Hz (test helper). */
    double lpGain(double f) {
        double w = 2 * Math.PI * f / fs, c1 = Math.cos(w), s1 = Math.sin(w), c2 = Math.cos(2 * w), s2 = Math.sin(2 * w);
        double nr = b0 + b1 * c1 + b2 * c2, ni = -(b1 * s1 + b2 * s2), dr = 1 + a1 * c1 + a2 * c2, di = -(a1 * s1 + a2 * s2);
        return Math.hypot(nr, ni) / Math.hypot(dr, di);
    }
}
