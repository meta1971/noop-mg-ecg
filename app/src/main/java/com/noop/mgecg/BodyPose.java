package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYCORE) NEW. Turns the straps' live motion frames (type 43, layout 21, 1,244 bytes, 100 samples a second) into limb orientations for the live 3D body.
// Pure Java, no Android classes, sends nothing. The filter follows the published VQF method (D. Laidig, T. Seel, "VQF: Highly accurate IMU orientation estimation with bias estimation and magnetic disturbance
// rejection", Information Fusion 91, 2023; reference code https://github.com/dlaidig/vqf, MIT licence, Copyright (c) 2021 Daniel Laidig): gyroscope integration, the acceleration low-passed in the integrated
// frame, a tilt correction, a rest detector with gyroscope offset learning. Written new for this app, no code copied. Different from VQF: a first offset up to 8 dps is accepted (VQF's default limit is 2), no
// magnetometer (the strap has none), no offset learning while moving, and while the strap rests the rate is taken as zero, so the heading stands still.
// Frames: sensor S (as the strap sends it), earth E (z up, heading free: there is no compass), limb L (x forward, y to the wearer's left, z up along the limb when standing).

final class BodyPose {
    private BodyPose() { }

    static final double ACC_LSB = 4096.0, GYR_LSB = 16.384, RAIL_DPS = 1999.0;
    static final int LEFT_WRIST = 0, RIGHT_WRIST = 1, LEFT_ANKLE = 2;

    // ------------------------------------------------------------------ the frame
    /** One decoded frame. t = strap seconds of each sample (the frame's stamp is the END of its second); gOk false = no usable rate (gyroscope not started, or at its rail). */
    static final class Frame { double stamp; int n; final double[] t = new double[100]; final double[][] a = new double[100][3], g = new double[100][3]; final boolean[] gOk = new boolean[100]; }

    private static int i16(byte[] f, int o) { return (short) ((f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8)); }

    static Frame parse(byte[] f) {
        if (f == null || f.length != 1244 || (f[9] & 0xFF) != 21) return null;
        Frame r = new Frame(); long s = 0; for (int i = 3; i >= 0; i--) s = (s << 8) | (f[15 + i] & 0xFF);
        r.stamp = s + ((f[19] & 0xFF) | ((f[20] & 0xFF) << 8)) / 32768.0;
        int[] v = new int[6];
        for (int k = 0; k < 100; k++) {
            int any = 0;
            for (int c = 0; c < 3; c++) { v[c] = i16(f, 28 + 200 * c + 2 * k); v[3 + c] = i16(f, 640 + 200 * c + 2 * k); any |= v[c] | v[3 + c]; }
            if (any == 0) continue;                                             // an empty slot
            int m = r.n++; r.t[m] = r.stamp - 1.0 + (k + 1) / 100.0;
            boolean ok = (v[3] | v[4] | v[5]) != 0;                              // the first 100 samples after the start hold no rate
            for (int c = 0; c < 3; c++) { r.a[m][c] = v[c] / ACC_LSB; r.g[m][c] = v[3 + c] / GYR_LSB; if (Math.abs(r.g[m][c]) >= RAIL_DPS) ok = false; }      // the first 3 or 4 rate samples are -2000 on all axes
            r.gOk[m] = ok;
        }
        return r.n == 0 ? null : r;
    }

    // ------------------------------------------------------------------ small vector and quaternion helpers (w, x, y, z)
    static double[] mul(double[] p, double[] q) { return new double[] { p[0] * q[0] - p[1] * q[1] - p[2] * q[2] - p[3] * q[3], p[0] * q[1] + p[1] * q[0] + p[2] * q[3] - p[3] * q[2], p[0] * q[2] - p[1] * q[3] + p[2] * q[0] + p[3] * q[1], p[0] * q[3] + p[1] * q[2] - p[2] * q[1] + p[3] * q[0] }; }
    static double[] conj(double[] q) { return new double[] { q[0], -q[1], -q[2], -q[3] }; }
    static double[] rot(double[] q, double[] v) { double[] r = mul(mul(q, new double[] { 0, v[0], v[1], v[2] }), conj(q)); return new double[] { r[1], r[2], r[3] }; }
    static double[] unit(double[] q) { double n = 0; for (double x : q) n += x * x; n = Math.sqrt(n); if (!(n > 1e-12)) return q.clone(); double[] r = new double[q.length]; for (int i = 0; i < r.length; i++) r[i] = q[i] / n; return r; }
    static double norm(double[] v) { return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]); }
    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double[] cross(double[] a, double[] b) { return new double[] { a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0] }; }
    static double wrap(double a) { return Math.atan2(Math.sin(a), Math.cos(a)); }
    /** A turn of a (rad) about an axis (unit). */
    static double[] axis(double a, double x, double y, double z) { double s = Math.sin(a / 2); return new double[] { Math.cos(a / 2), x * s, y * s, z * s }; }
    /** The shortest turn that takes unit vector a to unit vector b. */
    static double[] arc(double[] a, double[] b) {
        double d = dot(a, b); if (d < -0.999999) { double[] o = unit(cross(a, Math.abs(a[0]) < 0.8 ? new double[] { 1, 0, 0 } : new double[] { 0, 1, 0 })); return new double[] { 0, o[0], o[1], o[2] }; }
        double[] c = cross(a, b); return unit(new double[] { 1 + d, c[0], c[1], c[2] });
    }
    /** From p to q, share k (0..1), the short way. */
    static double[] slerp(double[] p, double[] q, double k) {
        double d = p[0] * q[0] + p[1] * q[1] + p[2] * q[2] + p[3] * q[3], s = d < 0 ? -1 : 1; d = Math.abs(d); double a = 1 - k, b = k;
        if (d < 0.9995) { double th = Math.acos(d), sn = Math.sin(th); a = Math.sin((1 - k) * th) / sn; b = Math.sin(k * th) / sn; }
        return unit(new double[] { a * p[0] + s * b * q[0], a * p[1] + s * b * q[1], a * p[2] + s * b * q[2], a * p[3] + s * b * q[3] });
    }
    /** Quaternion of the rotation matrix whose ROWS are the limb axes written in the sensor frame: it takes a sensor vector to the limb frame. */
    static double[] fromRows(double[] x, double[] y, double[] z) {
        double[][] m = { x, y, z }; double tr = x[0] + y[1] + z[2]; double[] q = new double[4];
        if (tr > 0) { double s = Math.sqrt(tr + 1) * 2; q[0] = s / 4; q[1] = (m[2][1] - m[1][2]) / s; q[2] = (m[0][2] - m[2][0]) / s; q[3] = (m[1][0] - m[0][1]) / s; }
        else { int i = m[1][1] > m[0][0] ? 1 : 0; if (m[2][2] > m[i][i]) i = 2; int j = (i + 1) % 3, k = (i + 2) % 3; double s = Math.sqrt(m[i][i] - m[j][j] - m[k][k] + 1) * 2; q[i + 1] = s / 4; q[0] = (m[k][j] - m[j][k]) / s; q[j + 1] = (m[j][i] + m[i][j]) / s; q[k + 1] = (m[k][i] + m[i][k]) / s; }
        return unit(q);
    }

    // ------------------------------------------------------------------ the orientation filter of one strap
    static final class Filter {
        static final double TAU_ACC = 3.0, TAU_REST = 0.5, REST_S = 1.5, REST_G = 2.0, REST_A = 0.05, CLIP_FIRST = 8.0, CLIP = 1.5, STUCK_S = 20.0;      // s, s, s, dps, g, dps, dps, s
        private double[] qg = { 1, 0, 0, 0 }, qa = { 1, 0, 0, 0 };
        private final double[][] lp = new double[3][2]; private final double[] aAvg = new double[3]; private double seen;       // the acceleration in the integrated frame, second order low-pass
        final double[] bias = new double[3]; boolean biasKnown; private double restLearn, stuck;
        private final double[] gLp = new double[3], aLp = new double[3]; private double restFor; boolean rest; private boolean first = true;
        private double lastT = Double.NaN; private final double[] lastG = new double[3];

        /** One sample: seconds, acceleration in g, rate in dps, gOk false = no rate. A hole up to 0.1 s is bridged with the last rate; after a longer one the tilt is found again from gravity and the heading is kept. False = a repeated or late sample, not used. */
        boolean add(double t, double[] a, double[] g, boolean gOk) {
            double dt = lastT != lastT ? 0.01 : t - lastT;
            if (dt <= 0) return false;
            lastT = t;
            if (dt > 0.1) { seen = 0; aAvg[0] = aAvg[1] = aAvg[2] = 0; restFor = 0; rest = false; first = true; dt = 0.01; }
            double[] rate = gOk ? g : lastG.clone(); if (gOk) System.arraycopy(g, 0, lastG, 0, 3);
            // rest
            double k = 1 - Math.exp(-dt / TAU_REST);
            if (first) { System.arraycopy(rate, 0, gLp, 0, 3); System.arraycopy(a, 0, aLp, 0, 3); first = false; }
            double dg = 0, da = 0, o2 = 0;
            for (int c = 0; c < 3; c++) { gLp[c] += k * (rate[c] - gLp[c]); aLp[c] += k * (a[c] - aLp[c]); dg += (rate[c] - gLp[c]) * (rate[c] - gLp[c]); da += (a[c] - aLp[c]) * (a[c] - aLp[c]); o2 += (gLp[c] - bias[c]) * (gLp[c] - bias[c]); }
            boolean still = gOk && dg < REST_G * REST_G && da < REST_A * REST_A && norm(gLp) < CLIP_FIRST;
            if (still && biasKnown && Math.sqrt(o2) > CLIP) { stuck += dt; if (stuck < STUCK_S) still = false; } else if (still) stuck = 0;      // a slow even turn is not an offset; after 20 s of it, it is
            restFor = still ? restFor + dt : 0; rest = restFor >= REST_S;
            if (rest) { restLearn += dt; double kb = Math.max(1 - Math.exp(-dt / 5.0), biasKnown ? 0 : dt / Math.max(dt, restLearn)); for (int c = 0; c < 3; c++) bias[c] += kb * (gLp[c] - bias[c]); if (restLearn >= 0.5) biasKnown = true; }
            // integrate (nothing while at rest: the heading stands still)
            if (!rest) {
                double w0 = Math.toRadians(rate[0] - bias[0]), w1 = Math.toRadians(rate[1] - bias[1]), w2 = Math.toRadians(rate[2] - bias[2]), n = Math.sqrt(w0 * w0 + w1 * w1 + w2 * w2), h = n * dt / 2, s = n > 1e-9 ? Math.sin(h) / n : dt / 2;
                qg = unit(mul(qg, new double[] { Math.cos(h), w0 * s, w1 * s, w2 * s }));
            }
            // tilt
            double[] ai = rot(qg, a); seen += dt; double[] f = new double[3];
            if (seen < TAU_ACC) { for (int c = 0; c < 3; c++) { aAvg[c] += (ai[c] - aAvg[c]) * dt / seen; f[c] = lp[c][0] = lp[c][1] = aAvg[c]; } }
            else { double kk = 1 - Math.exp(-dt / ((rest ? TAU_REST : TAU_ACC) / 2));      // at rest gravity is all there is: 0.5 s
                for (int c = 0; c < 3; c++) { lp[c][0] += kk * (ai[c] - lp[c][0]); lp[c][1] += kk * (lp[c][0] - lp[c][1]); f[c] = lp[c][1]; } }
            if (norm(f) < 0.2) return true;
            double[] e = unit(rot(qa, f)); double w = Math.sqrt(Math.max(0, (e[2] + 1) / 2));
            double[] c = w > 1e-6 ? new double[] { w, 0.5 * e[1] / w, -0.5 * e[0] / w, 0 } : new double[] { 0, 1, 0, 0 };
            qa = unit(mul(c, qa));
            return true;
        }
        /** Sensor to earth. */
        double[] quat() { return unit(mul(qa, qg)); }
    }

    // ------------------------------------------------------------------ which way the strap sits on the limb: stand still 3 s, then walk
    /** q takes a sensor vector to the limb frame; share = how much of the swing is about one axis (0.5 = no axis, 1 = one axis); skew = how much faster the ankle swings one way than the other; corr = how well a wrist's swing follows the ankle's (sign included, 0 = not known); clean = learned from long, even steps. */
    static final class Mount { double[] q; double share, corr, rms, skew; double[] left; boolean clean; }

    /** The swing axis of a walk, square to up, sign open. g = rates (dps) with the offset already taken off. */
    static double[] swingAxis(double[][] g, double[] up, double[] shareOut) {
        double[] z = unit(up), e1 = unit(cross(Math.abs(z[0]) < 0.8 ? new double[] { 1, 0, 0 } : new double[] { 0, 1, 0 }, z)), e2 = cross(z, e1);
        double m1 = 0, m2 = 0; for (double[] v : g) { m1 += dot(v, e1) / g.length; m2 += dot(v, e2) / g.length; }
        double a = 0, b = 0, c = 0; for (double[] v : g) { double p = dot(v, e1) - m1, q = dot(v, e2) - m2; a += p * p; b += p * q; c += q * q; }
        double th = 0.5 * Math.atan2(2 * b, a - c), d = Math.sqrt((a - c) * (a - c) / 4 + b * b), top = (a + c) / 2 + d;
        if (shareOut != null) { shareOut[0] = a + c > 0 ? top / (a + c) : 0; shareOut[1] = Math.sqrt(top / Math.max(1, g.length)); }
        double[] r = new double[3]; for (int i = 0; i < 3; i++) r[i] = Math.cos(th) * e1[i] + Math.sin(th) * e2[i]; return unit(r);
    }

    /** An ankle's mounting. The largest rate of a step is the forward swing of the shank, a NEGATIVE turn about the axis to the left: that fixes the sign. */
    static Mount ankle(double[] up, double[][] g) {
        double[] sh = new double[2], m = swingAxis(g, up, sh); double s3 = 0, mean = 0; for (double[] v : g) mean += dot(v, m) / g.length; for (double[] v : g) { double x = dot(v, m) - mean; s3 += x * x * x; }
        double sd = 0; for (double[] v : g) { double x = dot(v, m) - mean; sd += x * x / g.length; }
        if (s3 > 0) for (int i = 0; i < 3; i++) m[i] = -m[i];
        Mount r = mount(up, m, sh, 1); r.skew = sd > 0 ? Math.abs(s3) / g.length / Math.pow(sd, 1.5) : 0; return r;
    }

    /** A wrist's mounting. ref = the left turn rate of the LEFT shank over the same samples (null = no ankle strap: the sign stays open, corr 0): the right arm swings with the left leg, the left arm against it, and an arm turns 0 to 0.35 s before the shank does (measured); looking further would find the opposite swing. */
    static Mount wrist(int site, double[] up, double[][] g, double[] ref, int fs) {
        double[] sh = new double[2], m = swingAxis(g, up, sh); if (ref == null) return mount(up, m, sh, 0);
        int n = Math.min(g.length, ref.length), lo = -fs / 16, hi = fs * 35 / 100; double best = 0, sg = 0, sr = 0, mg = 0, mr = 0; double[] y = new double[n];
        for (int i = 0; i < n; i++) { y[i] = dot(g[i], m); mg += y[i] / n; mr += ref[i] / n; }
        for (int i = 0; i < n; i++) { sg += (y[i] - mg) * (y[i] - mg); sr += (ref[i] - mr) * (ref[i] - mr); }
        for (int lag = lo; lag <= hi; lag++) { double s = 0; for (int i = Math.max(0, -lag); i < n && i + lag < n; i++) s += (y[i] - mg) * (ref[i + lag] - mr); if (Math.abs(s) > Math.abs(best)) best = s; }
        double c = sg > 0 && sr > 0 ? Math.abs(best) / Math.sqrt(sg * sr) : 0;
        if ((site == RIGHT_WRIST) != (best > 0)) for (int i = 0; i < 3; i++) m[i] = -m[i];
        return mount(up, m, sh, c);
    }

    static Mount mount(double[] up, double[] left, double[] share, double corr) { Mount r = new Mount(); double[] z = unit(up); r.left = left; r.share = share[0]; r.rms = share[1]; r.corr = corr; r.q = fromRows(cross(left, z), left, z); return r; }
    /** The same strap turned half round the limb: forward and left change sign. */
    static void flip(Mount m) { double[] z = rot(conj(m.q), new double[] { 0, 0, 1 }); for (int i = 0; i < 3; i++) m.left[i] = -m.left[i]; m.q = fromRows(cross(m.left, z), m.left, z); }

    // ------------------------------------------------------------------ the playback clock
    /** One stream's place on the phone clock: the smallest (arrival - stamp) of the last 400 frames, so the device's own clock error drops out even when the link lags for minutes (the chest belt does); late() = how far the last 30 frames lagged behind that. */
    static final class Clock {
        private final double[] d = new double[400]; private int n;
        void clear() { n = 0; }
        int count() { return n; }
        void add(double arrivalS, double stamp) { d[n++ % d.length] = arrivalS - stamp; }
        double offset() { double m = Double.NaN; for (int i = 0; i < Math.min(n, d.length); i++) if (!(d[i] >= m)) m = d[i]; return m; }
        /** share 1 = the latest of the 30, 0.8 = all but the latest few. */
        double late(double share) { int k = Math.min(n, 30); if (k == 0) return 0; double[] v = new double[k]; double o = offset(); for (int i = 0; i < k; i++) v[i] = d[(n - 1 - i) % d.length] - o; java.util.Arrays.sort(v); return v[(int) Math.round((k - 1) * share)]; }
    }
    /** Longest wait: 2.6 s is enough for the straps; the chest belt can fall further behind (seconds, on a weak link), and a chest that freezes and jumps is worse than a later picture. */
    static final double MAX_DELAY = 3.6;
    /** Seconds between a movement and its picture, from what the slowest stream needs: between 1.5 and MAX_DELAY; it grows at once and shrinks 0.02 s a second, so the figure does not jump. */
    static double delay(double prev, double need, double dt) { double want = Math.max(1.5, Math.min(MAX_DELAY, need)); return want >= prev ? want : Math.max(want, prev - 0.02 * dt); }
}
