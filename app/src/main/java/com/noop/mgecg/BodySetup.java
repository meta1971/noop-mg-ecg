package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) alone(): a wrist strap checked by a walk without an ankle strap.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYCORE) NEW. How each strap sits on its limb: learned from a walk (one strap at a time, short pieces of walking added together), kept as one line of text, compared when he stands.
// Pure Java, no Android classes, sends nothing. A sample is { own second, acceleration x y z (g), rate x y z (dps), orientation w x y z, rate usable 1/0 }, 50 a second.
// What a stand can show: gravity in the strap's own axes, so a strap that is upside down or tipped. What it can NOT show: a strap turned about the length of the limb. Only a walk shows that (the axis the limb swings about).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class BodySetup {
    private BodySetup() { }
    static final int A = 0, B = 1, C = 2;
    /** At most this many degrees between gravity at a stand and the remembered one. Wide enough for the way arms hang from one stand to the next, too narrow for a strap that is tipped by 20 degrees or an arm that is bent. */
    static final double[] STAND_DEG = { 13, 13, 12 };
    /** More than this between the axis of a later walk and the one in use: the strap was turned, it is learned again. First for long even steps, then for short ones, whose axis is less sure. */
    static final double[][] TURN_DEG = { { 20, 20, 12 }, { 40, 40, 25 } };
    static final double KEEP_S = 60;
    private static final int[] TRY = { 10, 14, 20, 30 };
    private static final String[] SIDE = { "left", "right" };

    /** Does this limb hang (or stand) straight? The strap's x axis lies along the limb on wrist and ankle. */
    static boolean hangs(int i, double[] up) { return Math.abs(BodyPose.unit(up)[0]) >= (i == C ? 0.85 : 0.75); }
    /** How a wrist strap normally sits: its case on the back of the wrist, which looks outward and, on a hanging arm, about 15 degrees forward. Used only when an arm does not swing enough to be learned; corr 0.01 marks it. */
    static BodyPose.Mount usual(int i, double[] up) {
        double[] z = BodyPose.unit(up), y = { 0, 0, i == A ? 1 : -1 }; double k = BodyPose.dot(y, z); for (int q = 0; q < 3; q++) y[q] -= k * z[q]; double a = Math.toRadians(i == A ? 15 : -15);
        return BodyPose.mount(up, BodyPose.rot(BodyPose.axis(a, z[0], z[1], z[2]), BodyPose.unit(y)), new double[] { 0, 0 }, 0.01);
    }

    // ------------------------------------------------------------------ the walk
    /** The whole seconds { from, to, index } from own second 'since' on in which the limb swings as in walking (root mean square rate at least min, the next or the last second too). */
    static List<double[]> walking(List<double[]> l, double[] bias, double min, double since) {
        List<double[]> o = new ArrayList<double[]>(); boolean was = false; double[] one = null;
        for (int i = 0; i + 50 <= l.size(); i += 50) {
            double[] f = l.get(i), e = l.get(i + 49); if (f[0] < since) continue; double s = 0; for (int j = i; j < i + 50; j++) { double[] r = l.get(j); for (int q = 0; q < 3; q++) s += (r[4 + q] - bias[q]) * (r[4 + q] - bias[q]) / 50; }
            boolean on = e[0] - f[0] < 1.3 && Math.sqrt(s) >= min; double[] me = { f[0], e[0], i }; if (on && was) { if (one != null) o.add(one); one = null; o.add(me); } else one = on ? me : null; was = on;
        }
        return o;
    }
    /** The step-rate part of the turn rates: the mean over 0.14 s minus the mean over 1.4 s; { time, x, y, z }. */
    static List<double[]> swing(List<double[]> l) {
        int n = l.size(); double[][] c = new double[n + 1][3]; for (int i = 0; i < n; i++) for (int q = 0; q < 3; q++) c[i + 1][q] = c[i][q] + l.get(i)[4 + q] * l.get(i)[11];
        List<double[]> o = new ArrayList<double[]>(n); for (int i = 0; i < n; i++) { int a = Math.max(0, i - 3), b = Math.min(n, i + 4), e = Math.max(0, i - 35), f = Math.min(n, i + 36); double[] r = { l.get(i)[0], 0, 0, 0 }; for (int q = 0; q < 3; q++) r[1 + q] = (c[b][q] - c[a][q]) / (b - a) - (c[f][q] - c[e][q]) / (f - e); o.add(r); }
        return o;
    }
    static double[] near(List<double[]> l, double t) { int lo = 0, hi = l.size(); while (lo < hi) { int m = (lo + hi) >>> 1; if (l.get(m)[0] < t) lo = m + 1; else hi = m; } return lo < l.size() && Math.abs(l.get(lo)[0] - t) < 0.06 ? l.get(lo) : null; }
    /** The samples of the seconds sec (the lead's own time; ours = theirs + sh); null when more than a tenth is missing. */
    static double[][] pick(List<double[]> sw, List<double[]> sec, double sh) {
        double[][] g = new double[sec.size() * 50][3]; int k = 0, lost = 0; for (double[] s : sec) for (int j = 0; j < 50; j++) { double[] r = near(sw, s[0] + sh + 0.02 * j); if (r == null) lost++; else for (int q = 0; q < 3; q++) g[k][q] = r[1 + q]; k++; }
        return lost > 0.1 * g.length ? null : g;
    }

    /** How far the foot is in front of the knee (degrees, + = ahead) over the seconds, sorted; left = the shank's left axis in the strap's axes. */
    static double[] ahead(List<double[]> l, List<double[]> sec, double[] up, double[] left) {
        double[] z = BodyPose.unit(up), x = BodyPose.cross(left, z), v = new double[sec.size() * 50]; int c = 0;
        for (double[] s : sec) for (int j = 0; j < 50; j++) { double[] r = near(l, s[0] + 0.02 * j); if (r == null) continue; double[] u = BodyPose.rot(new double[] { r[7], -r[8], -r[9], -r[10] }, new double[] { 0, 0, 1 }); v[c++] = Math.toDegrees(Math.atan2(BodyPose.dot(u, x), BodyPose.dot(u, z))); }
        v = Arrays.copyOf(v, c); Arrays.sort(v); return v;
    }
    /** Do these seconds look like walking forward, with this left axis? The shank swings fastest forward (skew), its foot goes far behind the knee and, unlike in marching on the spot or a turned axis, never mostly ahead. */
    static boolean forward(double[][] g, List<double[]> l, List<double[]> sec, double[] up, double[] left) {
        double m = 0, s2 = 0, s3 = 0; for (double[] v : g) m += BodyPose.dot(v, left) / g.length; for (double[] v : g) { double y = BodyPose.dot(v, left) - m; s2 += y * y / g.length; s3 += y * y * y / g.length; }
        if (!(s2 > 0) || -s3 / Math.pow(s2, 1.5) < 0.4) return false; double[] a = ahead(l, sec, up, left); return a.length > 100 && a[a.length / 20] <= -20 && -a[a.length / 20] > a[a.length * 19 / 20] && a[a.length * 19 / 20] >= 0;
    }

    /** One strap's mounting from the walk: tried on the newest 10, 14, 20 and 30 walking seconds, the first good one counts, so a busy hand at the start does not spoil the rest. why[0] = what was wrong with the last try. null = not yet.
     *  l = the strap's samples, sw = swing(l), sec = walking seconds in the lead's time, sh = ours minus the lead's; legL / leg = the ankle's samples and swing, legM its mounting (null = no ankle strap: a wrist's sign stays open). */
    static BodyPose.Mount learn(int i, double[] up, List<double[]> l, List<double[]> sw, List<double[]> sec, double sh, List<double[]> legL, List<double[]> leg, BodyPose.Mount legM, String[] why) {
        for (int n : TRY) {
            if (sec.size() < n) break; List<double[]> s = sec.subList(sec.size() - n, sec.size()); double[][] g = pick(sw, s, sh); if (g == null) { why[0] = "data from the " + (i == C ? "left ankle" : SIDE[i] + " wrist") + " is missing"; continue; }
            int h = g.length / 2; BodyPose.Mount m;
            if (i == C) {
                m = BodyPose.ankle(up, g); if (m.share < 0.8 || m.rms < 45) { why[0] = "walk on, normal steps"; continue; }
                if (!forward(g, l, s, up, m.left)) { why[0] = "walk forward, marching on the spot is not enough"; continue; }
                if (Math.min(BodyPose.dot(BodyPose.ankle(up, Arrays.copyOfRange(g, 0, h)).left, m.left), BodyPose.dot(BodyPose.ankle(up, Arrays.copyOfRange(g, h, 2 * h)).left, m.left)) < 0.94) { why[0] = "walk on, normal steps"; continue; }
                m.clean = m.share >= 0.95 && m.rms >= 125; return m;
            }
            double[] ref = null; double legRms = 0; if (legM != null) {
                double[][] c = pick(leg, s, 0); if (c == null) { why[0] = "data from the left ankle is missing"; continue; } if (!forward(c, legL, s, upOf(legM), legM.left)) { why[0] = "walk forward, marching on the spot is not enough"; continue; }
                ref = new double[c.length]; for (int j = 0; j < c.length; j++) { ref[j] = BodyPose.dot(c[j], legM.left); legRms += ref[j] * ref[j] / c.length; } legRms = Math.sqrt(legRms);
            }
            m = BodyPose.wrist(i, up, g, ref, 50); if (m.rms < 12 || m.share < 0.8) { why[0] = "let the " + SIDE[i] + " arm swing freely, nothing in the hand"; continue; }
            if (ref != null) {
                if (m.corr < (deg(m.left, usual(i, up).left) > 60 ? 0.65 : legRms >= 120 ? 0.5 : 0.58)) { why[0] = "the " + SIDE[i] + " arm does not swing with your steps: empty hands, arms loose"; continue; }
                double c = 1; for (int e = 0; e < 2; e++) c = Math.min(c, BodyPose.dot(BodyPose.wrist(i, up, Arrays.copyOfRange(g, e * h, e * h + h), Arrays.copyOfRange(ref, e * h, e * h + h), 50).left, m.left)); if (c < 0.85) { why[0] = "the " + SIDE[i] + " arm swings differently from step to step: empty hands, arms loose"; continue; }
                m.clean = legRms >= 125 && m.corr >= 0.6;
            }
            return m;
        }
        return null;
    }
    /** A wrist strap from a walk without an ankle strap: the axis the loose arm swings about, only when it swings evenly, step after step, and hangs. The end nearer to the axis in use is his left. null = not yet. */
    static BodyPose.Mount alone(int i, BodyPose.Mount now, List<double[]> l, double[] bias) {
        List<double[]> sec = walking(l, bias, 25, l.get(l.size() - 1)[0] - KEEP_S); if (sec.size() < TRY[0]) return null; List<double[]> sw = swing(l); double[] up = upOf(now);
        for (int n : TRY) {
            if (sec.size() < n) break; List<double[]> s = sec.subList(sec.size() - n, sec.size()); double[][] g = pick(sw, s, 0); if (g == null || deg(mean(l, s, 0), up) > 25) continue;
            BodyPose.Mount m = near(i, up, g, now); if (m.share < 0.85 || m.rms < 25 || beat(g, m.left) < 0.6) continue;
            int h = g.length / 2; if (BodyPose.dot(near(i, up, Arrays.copyOfRange(g, 0, h), now).left, m.left) < 0.94 || BodyPose.dot(near(i, up, Arrays.copyOfRange(g, h, 2 * h), now).left, m.left) < 0.94) continue;
            m.clean = m.share >= 0.93 && m.rms >= 40; return m;
        }
        return null;
    }
    private static BodyPose.Mount near(int i, double[] up, double[][] g, BodyPose.Mount now) { BodyPose.Mount m = BodyPose.wrist(i, up, g, null, 50); if (BodyPose.dot(m.left, now.left) < 0) BodyPose.flip(m); m.corr = 0.02; return m; }
    /** How well a swing repeats itself after one stride (0.85 to 1.35 s), 1 = exactly. */
    static double beat(double[][] g, double[] left) {
        int n = g.length; double[] y = new double[n]; double m = 0, best = -1; for (int k = 0; k < n; k++) { y[k] = BodyPose.dot(g[k], left); m += y[k] / n; }
        for (int lag = 42; lag <= 68 && lag < n / 2; lag++) { double a = 0, b = 0, c = 0; for (int k = 0; k + lag < n; k++) { double p = y[k] - m, q = y[k + lag] - m; a += p * q; b += p * p; c += q * q; } best = Math.max(best, a / Math.sqrt(b * c + 1e-9)); }
        return best;
    }
    /** Mean gravity over the seconds. */
    static double[] mean(List<double[]> l, List<double[]> sec, double sh) { double[] v = new double[3]; for (double[] s : sec) for (int j = 0; j < 50; j++) { double[] r = near(l, s[0] + sh + 0.02 * j); if (r != null) for (int q = 0; q < 3; q++) v[q] += r[1 + q]; } return v; }

    // ------------------------------------------------------------------ remembered
    static double deg(double[] a, double[] b) { return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, BodyPose.dot(BodyPose.unit(a), BodyPose.unit(b)))))); }
    static double[] upOf(BodyPose.Mount m) { return BodyPose.rot(BodyPose.conj(m.q), new double[] { 0, 0, 1 }); }
    /** The same mounting with the up of today's stand: the small tilt between the two stands is taken out, the turn about the limb stays. */
    static BodyPose.Mount tilted(BodyPose.Mount m, double[] up) {
        BodyPose.Mount r = new BodyPose.Mount(); r.q = BodyPose.unit(BodyPose.mul(m.q, BodyPose.arc(BodyPose.unit(up), upOf(m)))); r.left = BodyPose.rot(BodyPose.conj(r.q), new double[] { 0, 1, 0 }); r.share = m.share; r.corr = m.corr; r.rms = m.rms; r.skew = m.skew; r.clean = m.clean; return r;
    }
    /** "mount1;A,w,x,y,z;B,...;C,..." (sensor to limb); "" = nothing learned. */
    static String line(BodyPose.Mount[] m) {
        StringBuilder b = new StringBuilder(); for (int i = 0; i < 3; i++) if (m[i] != null) b.append(String.format(Locale.US, ";%s,%.6f,%.6f,%.6f,%.6f", "ABC".charAt(i), m[i].q[0], m[i].q[1], m[i].q[2], m[i].q[3]));
        return b.length() == 0 ? "" : "mount1" + b;
    }
    /** Strict: anything wrong in the line and nothing of it is used. */
    static BodyPose.Mount[] parse(String s) {
        BodyPose.Mount[] m = new BodyPose.Mount[3], none = new BodyPose.Mount[3]; if (s == null || s.length() > 400 || !s.startsWith("mount1;")) return none;
        for (String p : s.substring(7).split(";", -1)) {
            String[] f = p.split(",", -1); int i = f.length == 5 && f[0].length() == 1 ? "ABC".indexOf(f[0]) : -1; if (i < 0 || m[i] != null) return none; double[] q = new double[4]; double n = 0;
            for (int k = 0; k < 4; k++) { if (!f[1 + k].matches("-?[01]\\.[0-9]{1,8}")) return none; q[k] = Double.parseDouble(f[1 + k]); n += q[k] * q[k]; }
            if (Math.abs(n - 1) > 0.001) return none; m[i] = new BodyPose.Mount(); m[i].q = BodyPose.unit(q); m[i].left = BodyPose.rot(BodyPose.conj(m[i].q), new double[] { 0, 1, 0 }); m[i].corr = 1; m[i].share = 1;
        }
        return m;
    }
}
