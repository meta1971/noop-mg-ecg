package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYCORE) NEW. The chest belt's acceleration (25 samples a second, no turn rate) as the body's own up direction. Pure Java, sends nothing.
// AXES: +x down, +z out of the chest, +y to the wearer's RIGHT: mirror-handed (as ChestAcc found), so left = front x up written out on the three numbers.

final class BodyChest {
    static final int CAP = 25 * 12; static final double FS = 25.0;
    private final double[] t = new double[CAP]; private final double[][] a = new double[CAP][3]; private int head, size;
    final BodyPose.Clock clock = new BodyPose.Clock(); private double shift = Double.NaN, lastT = Double.NaN, lastRx = Double.NaN;
    /** Unit vectors in the belt's axes, from standing upright: forward, left, up. null = not calibrated. */
    double[][] frame;

    /** One H10 frame; false = not an acceleration frame, or an old one. */
    boolean add(byte[] v, double rx) {
        H10Acc.Frame f = H10Acc.parse(v); if (f == null || f.why != H10Acc.OK || f.n <= 0) return false;
        double st = f.tsNs / 1e9;
        if (shift != shift) shift = rx - st;
        else if (Math.abs((rx - lastRx) - (st + shift - lastT)) > 3.0) { shift = Math.max(rx - st, lastT + (f.n + 0.5) / FS - st); clock.clear(); }      // the belt's clock jumped, or the link came back with its clock set anew
        double e = st + shift; if (e <= lastT) return false;
        for (int i = 0; i < f.n; i++) {
            double x = e - (f.n - 1 - i) / FS; if (x <= lastT) continue;
            t[head] = x; a[head][0] = f.x[i] / 1000.0; a[head][1] = f.y[i] / 1000.0; a[head][2] = f.z[i] / 1000.0; head = (head + 1) % CAP; if (size < CAP) size++;
        }
        lastT = e; lastRx = rx; clock.add(rx, e); return true;
    }
    double newest() { return size == 0 ? Double.NaN : lastT; }
    double lastRx() { return lastRx; }

    /** The acceleration around second x (own clock), a smooth window of w seconds each side; null = no samples there. out3 (optional): [0] = spread in g. */
    double[] at(double x, double w, double[] spread) {
        double[] s = new double[3]; double n = 0, q = 0;
        for (int i = 0; i < size; i++) { double d = Math.abs(t[i] - x); if (d >= w) continue; double k = 0.5 + 0.5 * Math.cos(Math.PI * d / w); n += k; for (int c = 0; c < 3; c++) s[c] += k * a[i][c]; }
        if (n < 1) return null;
        for (int c = 0; c < 3; c++) s[c] /= n;
        if (spread != null) { for (int i = 0; i < size; i++) { double d = Math.abs(t[i] - x); if (d >= w) continue; double k = 0.5 + 0.5 * Math.cos(Math.PI * d / w); for (int c = 0; c < 3; c++) q += k * (a[i][c] - s[c]) * (a[i][c] - s[c]); } spread[0] = Math.sqrt(q / n); }
        return s;
    }

    /** The belt's frame from the acceleration while standing upright; null when the reading cannot be standing (over 40 degrees from upright). */
    static double[][] frameOf(double[] up) {
        double n = BodyPose.norm(up); if (!(n > 0.8 && n < 1.2)) return null;
        double[] u = BodyPose.unit(up); if (Math.abs(u[0]) < Math.cos(Math.toRadians(40))) return null;
        double[] f = { 0, 0, 1 }; double d = u[2]; for (int c = 0; c < 3; c++) f[c] -= d * u[c]; f = BodyPose.unit(f);
        return new double[][] { f, BodyPose.cross(f, u), u };
    }
    /** Up, seen from the body: forward, left, up shares (unit); null = nothing there or not calibrated. */
    double[] up(double x) {
        if (frame == null) return null;
        double[] v = at(x, 0.4, null); if (v == null || BodyPose.norm(v) < 0.2) return null;
        return BodyPose.unit(new double[] { BodyPose.dot(v, frame[0]), BodyPose.dot(v, frame[1]), BodyPose.dot(v, frame[2]) });
    }
}
