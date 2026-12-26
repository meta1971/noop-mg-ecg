package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) NEW. Breathing rate, lying side and turns from the Polar H10's chest acceleration. Research only.
//   LEFT AND RIGHT: the H10's three axes are mirror-handed: with +x down and +z out of the chest, +y points to HIS RIGHT. Settled on a labelled session (told to
//   roll on to the left side: +y up; right side: -y up) and checked twice against the ankle strap (its own axes checked right-handed against its gyro): in that session and in one night.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Breathing rate, lying side and movement from the H10's chest acceleration (h10_acc_<s>.csv, 25 Hz, mg). Pure Java, no libraries, no Android classes.
 * One night: call frame() for every group of rows with the same phone_ms (file order), then finish(), then the readers. Memory: 5 means a second + 1 second-row, about 3.4 MB for 9 h.
 */
final class ChestAcc {
    static final double PEAK_POWER = 1.0, CONF = 0.50, MOVE_MG = 30.0;
    static final int FS = 5, NF = 85, K0 = 16, MIN_RUN = 40, MIN_PIECES = 4, MAX_H = 16, MIN_PER_S = 15;
    static final double DF = 0.005;
    static final int UNSURE = 0, BACK = 1, FRONT = 2, LEFT = 3, RIGHT = 4, UPRIGHT = 5;
    static final String[] POS = {"not sure", "back", "front", "left", "right", "upright"};

    /** One window: start (unix s), breaths a minute (NaN = none), conf 0-1, clear, still seconds (1 min) or still pieces (5 min). */
    static final class Win { long start; double perMin = Double.NaN, conf; boolean clear; int still; }

    // ---- input
    private long t0 = Long.MIN_VALUE, sn0; private int cap, s;                 // s = seconds held
    private float[] gx = new float[0], gy = gx, gz = gx; private short[] gc = new short[0];
    private float[] mx = gx, my = gx, mz = gx, sq = gx; private short[] mc = new short[0]; private float[] sd;
    private boolean have0, cur0; private double cur, pend; private int pc; private long p0; int framesLeftOut, reanchors;
    private boolean[] have, still;

    /** One frame: phoneMs (arrival), the samples' sensor times (ns) and x, y, z (mg), n of them. */
    void frame(long phoneMs, long[] sensorNs, int[] x, int[] y, int[] z, int n) {
        if (n <= 0) return;
        if (!have0) { have0 = true; sn0 = sensorNs[0]; p0 = phoneMs; }
        double o = (phoneMs - p0) / 1e3 - (sensorNs[n - 1] - sn0) / 1e9;
        if (!cur0) { cur = o; cur0 = true; }
        double d = o - cur;
        if (Math.abs(d) <= 5) { cur += 0.01 * d; pc = 0; }
        else {
            pc = pc > 0 && Math.abs(o - pend) <= 1 ? pc + 1 : 1; pend = o;
            if (pc < 3) { framesLeftOut++; return; }
            cur = o; pc = 0; reanchors++;
        }
        for (int i = 0; i < n; i++) add(p0 / 1e3 + (sensorNs[i] - sn0) / 1e9 + cur, x[i], y[i], z[i]);
    }

    /** A new file: the sensor clock may have started again. */
    void newFile() { cur0 = false; pc = 0; have0 = false; }

    private void add(double t, int x, int y, int z) {
        if (t0 == Long.MIN_VALUE) t0 = (long) Math.floor(t);
        long k = (long) Math.floor((t - t0) * FS);
        if (k < 0 || k >= (long) MAX_H * 3600 * FS) return;
        int i = (int) k, q = i / FS;
        if (q >= cap) grow(Math.max(q + 1, Math.min(MAX_H * 3600, Math.max(3600, cap + cap / 2))));
        if (q >= s) s = q + 1;
        int c = ++gc[i]; gx[i] += (x - gx[i]) / c; gy[i] += (y - gy[i]) / c; gz[i] += (z - gz[i]) / c;
        c = ++mc[q]; double a = x - mx[q], b = y - my[q], e = z - mz[q];       // Welford
        mx[q] += a / c; my[q] += b / c; mz[q] += e / c;
        sq[q] += a * (x - mx[q]) + b * (y - my[q]) + e * (z - mz[q]);
    }

    private void grow(int n) {
        gx = Arrays.copyOf(gx, n * FS); gy = Arrays.copyOf(gy, n * FS); gz = Arrays.copyOf(gz, n * FS); gc = Arrays.copyOf(gc, n * FS);
        mx = Arrays.copyOf(mx, n); my = Arrays.copyOf(my, n); mz = Arrays.copyOf(mz, n); sq = Arrays.copyOf(sq, n); mc = Arrays.copyOf(mc, n); cap = n;
    }

    void finish() {
        sd = sq; have = new boolean[s]; still = new boolean[s];
        for (int q = 0; q < s; q++) {
            sd[q] = (float) Math.sqrt(Math.max(0, sq[q]) / Math.max(1, mc[q]));
            boolean ok = mc[q] >= MIN_PER_S; for (int j = 0; j < FS; j++) ok &= gc[q * FS + j] > 0;
            have[q] = ok; still[q] = ok && sd[q] <= MOVE_MG;
        }
    }

    long start() { return t0 == Long.MIN_VALUE ? 0 : t0; }
    int seconds() { return s; }
    boolean haveAt(int q) { return have[q]; }
    boolean stillAt(int q) { return still[q]; }

    // ---- breathing rate
    private double[] cos, sin; private int tabN = -1;
    private void tables(int n) {
        if (tabN == n) return;
        cos = new double[NF * n]; sin = new double[NF * n];
        for (int f = 0; f < NF; f++) for (int k = 0; k < n; k++) { double h = 0.5 - 0.5 * Math.cos(2 * Math.PI * k / (n - 1)), a = 2 * Math.PI * (K0 + f) * DF * k / FS; cos[f * n + k] = h * Math.cos(a); sin[f * n + k] = h * Math.sin(a); }
        tabN = n;
    }

    /** Power (.080 .. .500 Hz) summed over the three axes of seconds [a, z), straight line taken off, Hann. */
    double[] power(int a, int z) {
        int n = (z - a) * FS, o = a * FS; double[] p = new double[NF], y = new double[n]; float[][] g = {gx, gy, gz}; tables(n);
        for (int c = 0; c < 3; c++) {
            double m = 0, sl = 0, kk = 0, mid = (n - 1) / 2.0;
            for (int k = 0; k < n; k++) m += g[c][o + k];
            m /= n;
            for (int k = 0; k < n; k++) { sl += (k - mid) * (g[c][o + k] - m); kk += (k - mid) * (k - mid); }
            sl /= kk;
            for (int k = 0; k < n; k++) y[k] = g[c][o + k] - m - sl * (k - mid);
            for (int f = 0; f < NF; f++) { double re = 0, im = 0; int r = f * n; for (int k = 0; k < n; k++) { re += y[k] * cos[r + k]; im += y[k] * sin[r + k]; } p[f] += re * re + im * im; }
        }
        return p;
    }

    private static void peak(double[] p, Win w) {
        double[] v = new double[NF]; double tot = 0; int j = 0;
        for (int f = 0; f < NF; f++) { v[f] = p[f] * Math.pow((K0 + f) * DF, PEAK_POWER); tot += p[f]; if (v[f] > v[j]) j = f; }
        double fr = j;
        if (j > 0 && j < NF - 1) { double a = v[j - 1], b = v[j], c = v[j + 1], d = a - 2 * b + c; if (d < 0) fr += 0.5 * (a - c) / d; }
        double near = 0; for (int f = Math.max(0, j - 5); f <= Math.min(NF - 1, j + 5); f++) near += p[f];
        w.perMin = (K0 + fr) * DF * 60; w.conf = tot > 0 ? near / tot : 0; w.clear = w.conf >= CONF && j > 0 && j < NF - 1;
    }

    List<Win> minutes() {
        List<Win> out = new ArrayList<>();
        for (int m = 0; m < s / 60; m++) {
            Win w = new Win(); w.start = t0 + m * 60L; int ba = 0, bz = 0;
            for (int a = m * 60; a < m * 60 + 60; ) { if (!still[a]) { a++; continue; } int z = a; while (z < m * 60 + 60 && still[z]) z++; w.still += z - a; if (z - a > bz - ba) { ba = a; bz = z; } a = z; }
            if (bz - ba >= MIN_RUN) peak(power(ba, bz), w);
            out.add(w);
        }
        return out;
    }

    List<Win> fives() {
        List<Win> out = new ArrayList<>();
        for (int m = 0; m < s / 300; m++) {
            Win w = new Win(); w.start = t0 + m * 300L; double[] sum = new double[NF];
            for (int i = 0; i < 9; i++) {
                int a = m * 300 + 30 * i; boolean ok = true; for (int q = a; q < a + 60; q++) ok &= still[q];
                if (!ok) continue;
                double[] p = power(a, a + 60); double t = 0; for (double v : p) t += v; if (t > 0) for (int f = 0; f < NF; f++) sum[f] += p[f] / t;
                w.still++;
            }
            if (w.still >= MIN_PIECES) { for (int f = 0; f < NF; f++) sum[f] /= w.still; peak(sum, w); }
            out.add(w);
        }
        return out;
    }

    // ---- which way he lies
    /** What an upright moment teaches: up, front, left (unit vectors in the pod's axes); any null = that part is not known. Keep it for the next nights. */
    static final class Frame { double[] up, front, left; int walkS; double bend = Double.NaN; boolean frontSure; }

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    private static double[] unit(double[] a) { double n = Math.sqrt(dot(a, a)); return new double[] {a[0] / n, a[1] / n, a[2] / n}; }
    private double[] dir(int q) { return unit(new double[] {mx[q], my[q], mz[q]}); }

    /** From walking: runs of 10 s or more with SD 60-600 mg and a steady direction, 30 s at least. Null up = none found (then use the last night's frame or 'not sure'). */
    Frame learn() {
        Frame r = new Frame(); List<double[]> v = new ArrayList<>();
        for (int a = 0; a < s; ) {
            if (!walk(a)) { a++; continue; }
            int z = a; while (z < s && walk(z)) z++;
            if (z - a >= 10) { double[] c = new double[3]; for (int q = a; q < z; q++) { double[] d = dir(q); for (int j = 0; j < 3; j++) c[j] += d[j] / (z - a); } if (Math.sqrt(dot(c, c)) >= 0.95) for (int q = a; q < z; q++) v.add(dir(q)); }
            a = z;
        }
        if (v.size() < 30) return r;
        double[] u = new double[3];
        for (int j = 0; j < 3; j++) { double[] w = new double[v.size()]; for (int i = 0; i < w.length; i++) w[i] = v.get(i)[j]; Arrays.sort(w); int n = w.length; u[j] = n % 2 == 1 ? w[n / 2] : 0.5 * (w[n / 2 - 1] + w[n / 2]); }
        u = unit(u); double[] c = new double[3]; int k = 0;
        for (double[] d : v) if (dot(d, u) > 0.9) { k++; for (int j = 0; j < 3; j++) c[j] += d[j]; }
        r.walkS = k; if (k < 30 || k < 0.6 * v.size()) return r;
        r.up = unit(c); side(r); return r;
    }
    /** The frame of a kept 'up' (an earlier night's). */
    static Frame frameOf(double[] up) { Frame r = new Frame(); if (up != null && up.length == 3 && Math.sqrt(dot(up, up)) > 0.5) { r.up = unit(up); side(r); } return r; }
    private boolean walk(int q) { return have[q] && sd[q] > 60 && sd[q] < 600; }

    /** front = the way the pod faces, made level, pointing OUT of the chest: +z is out of the chest (settled 23 Dec 2026: face down in press-ups z is negative, on the back positive). */
    private static void side(Frame r) {
        double[] u = r.up; double t = u[2]; double[] f = {-u[0] * t, -u[1] * t, 1 - u[2] * t};
        if (Math.sqrt(dot(f, f)) < 0.5) return;
        f = unit(f); r.front = f; r.left = cross(f, u); r.frontSure = true;      // front x up, not up x front: the axes are mirror-handed (see the head of this file)
    }
    private static double[] cross(double[] a, double[] b) { return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }

    static int position(double[] v, Frame r) {
        double n = Math.sqrt(dot(v, v)); if (r == null || r.up == null || !(n > 800 && n < 1200)) return UNSURE;
        v = unit(v); double c = dot(v, r.up);
        if (c > 0.707) return UPRIGHT;
        if (r.front == null || !r.frontSure || c < -0.707) return UNSURE;
        double a = Math.toDegrees(Math.atan2(dot(v, r.left), dot(v, r.front))), b = Math.abs(a);
        return b <= 40 ? BACK : b >= 140 ? FRONT : b >= 50 && b <= 130 ? (a > 0 ? RIGHT : LEFT) : UNSURE;
    }

    /** Seconds with data in minute m. */
    int haveIn(int m) { int c = 0; for (int q = m * 60; q < m * 60 + 60 && q < s; q++) if (have[q]) c++; return c; }
    // 0.155.0 LIGHT6 begin
    /** Axis k (0 x, 1 y, 2 z) of the seconds [a, z), FS values a second, mg; a part without data holds the value before it. After finish(). */
    double[] grid155(int k, int a, int z) { float[] g = k == 0 ? gx : k == 1 ? gy : gz; double[] o = new double[(z - a) * FS]; for (int i = 0; i < o.length; i++) o[i] = gc[a * FS + i] > 0 ? g[a * FS + i] : i > 0 ? o[i - 1] : Double.NaN; for (int i = o.length - 2; i >= 0; i--) if (Double.isNaN(o[i])) o[i] = o[i + 1]; return o; }
    // 0.155.0 LIGHT6 end

    /** One position a minute (30 still seconds or more, else not sure). */
    int[] positions(Frame r) {
        int[] out = new int[s / 60];
        for (int m = 0; m < out.length; m++) {
            double[] v = new double[3]; int c = 0; for (int q = m * 60; q < m * 60 + 60; q++) if (still[q]) { v[0] += mx[q]; v[1] += my[q]; v[2] += mz[q]; c++; }
            if (c >= 30) { for (int j = 0; j < 3; j++) v[j] /= c; out[m] = position(v, r); }
        }
        return out;
    }

    // ---- movement
    /** {unix s, degrees}: the lying direction 30 degrees or more different before and after, still runs of 20 s or more. Needs no upright moment. */
    List<double[]> turns() {
        List<double[]> out = new ArrayList<>(); double[] l = null; int lz = 0;
        for (int a = 0; a < s; ) {
            if (!still[a]) { a++; continue; } int z = a; while (z < s && still[z]) z++;
            if (z - a >= 20) {
                double[] v = mean(a, a + 20), w = mean(z - 20, z);
                if (l != null) { double d = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot(l, v))))); if (d >= 30) out.add(new double[] {t0 + (lz + a) / 2, d}); }
                l = w; lz = z;
            }
            a = z;
        }
        return out;
    }
    private double[] raw(int a, int z) { double[] v = new double[3]; for (int q = a; q < z; q++) { v[0] += mx[q]; v[1] += my[q]; v[2] += mz[q]; } for (int j = 0; j < 3; j++) v[j] /= z - a; return v; }

    /** Unix seconds of the turns in bed: from one lying position (back, front, left, right) to another, 30 degrees or more apart, still runs of 20 s or more. Getting up is not a turn, and
     *  neither is another side after being up: UP_S seconds upright in between, or an upright still run, start the count afresh. Empty without a frame. */
    List<Long> lyingTurns(Frame r) {
        List<Long> out = new ArrayList<>(); if (r == null || r.up == null || r.front == null) return out;
        int lab = UNSURE, lt = 0; double[] ld = null;
        for (int a = 0; a < s; ) {
            if (!still[a]) { a++; continue; } int z = a; while (z < s && still[z]) z++;
            if (z - a >= 20) {
                if (lab != UNSURE) { int up = 0; for (int q = lt; q < a; q++) if (have[q] && dot(dir(q), r.up) > 0.707) up++; if (up >= UP_S) lab = UNSURE; }
                for (int e = 0; e < 2; e++) {
                    double[] v = e == 0 ? raw(a, a + 20) : raw(z - 20, z); int p = position(v, r);
                    if (p == UPRIGHT) { lab = UNSURE; continue; }
                    if (p == UNSURE) continue;
                    v = unit(v);
                    if (lab != UNSURE && p != lab) { if (Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot(ld, v))))) < 30) continue; out.add(t0 + (lt + (e == 0 ? a : z)) / 2); }
                    lab = p; ld = v; lt = e == 0 ? a : z;
                }
            }
            a = z;
        }
        return out;
    }
    static final int UP_S = 5;
    private double[] mean(int a, int z) { double[] v = new double[3]; for (int q = a; q < z; q++) { v[0] += mx[q]; v[1] += my[q]; v[2] += mz[q]; } return unit(v); }
}
