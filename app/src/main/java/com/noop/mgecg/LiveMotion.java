package com.noop.mgecg;

// FILE VERSION 0.61.0 (15 Nov 2026): also keeps the second (from the reading start) of every MOVING frame, at most 600, for the marks on the replay (movingTimesCsv, reading note motion_moving_times_s). The rule itself is unchanged.
// FILE VERSION 0.46.1 (9 Nov 2026): live motion from the strap's R21 frames (type 43, layout 21, 1,244 bytes, one a second: 100 samples of accelerometer and gyroscope) that arrive when
// Settings > Live motion capture (test) asked for the IMU stream (START_RAW_DATA 81 [01], then TOGGLE_IMU_MODE 106 [01 01]). Decoding as AuxSummary: accelerometer x, y, z from byte 28 (100 int16 each,
// 4096 counts per g), gyroscope from byte 640 (16.384 counts per dps); checked exact against the history copy of the same reading on 9 Nov (0.00000 g difference). Per second: the largest
// accelerometer deviation from the median (g), the largest tilt of the gravity direction from its median (degrees) and the largest gyroscope magnitude (dps). A second counts as MOVING above the 95th
// percentiles of the 62-reading analysis at rest (decode log 50.5 rev30): 0.027 g, 3.95 degrees, 7.3 dps; on 9 Nov two relaxed readings had 0 to 1 % of their seconds above them. Pure Java.

// FILE VERSION 0.124.0 (8 Dec 2026): feed() leaves out empty slots (all six values 0) of an R21 frame; see feed().
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): also keeps the newest frame's per-axis accelerometer mean and its step (gravity(): the strap's gravity vector, = R18 gravity) for the lead runs' posture
// check (PostureCheck). Every output above is unchanged.
final class LiveMotion {
    private LiveMotion() {}
    static final double DEV_G = 0.027, TILT_DEG = 3.95, GYRO_DPS = 7.3;
    private static final Object L = new Object();
    private static long lastMs; private static double dev = Double.NaN, tilt = Double.NaN, gyro = Double.NaN;
    private static boolean moving; private static int frames, movingSec;
    private static long resetMs; private static final double[] mvTimes = new double[600]; private static int mvN;      // 0.61.0: seconds from the reading start of each MOVING second (at most 600)

    static void reset() { synchronized (L) { lastMs = 0; dev = tilt = gyro = Double.NaN; moving = false; frames = 0; movingSec = 0; resetMs = System.currentTimeMillis(); mvN = 0; grav = null; } }
    private static double[] grav;      // 0.123.0 (LEADUX): the newest frame's per-axis accelerometer MEAN (g, strap axes; = R18 gravity) and its step, for the lead runs' posture check (PostureCheck)

    private static int i16(byte[] f, int o) { return (short) ((f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8)); }

    /** One R21 frame (1,244 bytes). Returns true when it was decoded. */
    static boolean feed(byte[] f, long nowMs) {
        if (f == null || f.length != 1244) return false;
        // 0.124.0 (L1 run 8 Dec 21:12): a frame can hold an EMPTY slot (all six values 0; frames whose count byte says 99; 4 in A's 123 frames, 3 in C's). Taken as a sample it was a drop of 1 g to 0: a false
        //   "moving" second (2 of A's 8 moving seconds) and a step of 1 g, which failed A's posture check (step p90 0.998 g with the gravity steady to 0.5 deg). Empty slots are now left out of every
        //   figure (mean, median, deviation, tilt, gyro, step); a frame with fewer than 50 samples is ignored. Frames without an empty slot give exactly the 0.123.0 numbers.
        double[][] a = new double[100][3]; double[] gm = new double[100]; int m = 0;
        for (int k = 0; k < 100; k++) {
            int ax = i16(f, 28 + 2 * k), ay = i16(f, 228 + 2 * k), az = i16(f, 428 + 2 * k), gx0 = i16(f, 640 + 2 * k), gy0 = i16(f, 840 + 2 * k), gz0 = i16(f, 1040 + 2 * k);
            if (ax == 0 && ay == 0 && az == 0 && gx0 == 0 && gy0 == 0 && gz0 == 0) continue;      // an empty slot
            a[m][0] = ax / 4096.0; a[m][1] = ay / 4096.0; a[m][2] = az / 4096.0;
            double gx = gx0 / 16.384, gy = gy0 / 16.384, gz = gz0 / 16.384;
            gm[m] = Math.sqrt(gx * gx + gy * gy + gz * gz); m++;
        }
        if (m < 50) return false;
        double[] med = new double[3]; double[] col = new double[m];
        double[] ms = new double[4]; double prevN = Double.NaN;      // 0.123.0 (LEADUX): mean per axis and the step (largest | |a_k| - |a_(k-1)| |), as POSTURE's posture_check.txt reads R18
        for (int k = 0; k < m; k++) { ms[0] += a[k][0] / m; ms[1] += a[k][1] / m; ms[2] += a[k][2] / m; double nk = Math.sqrt(a[k][0] * a[k][0] + a[k][1] * a[k][1] + a[k][2] * a[k][2]); if (prevN == prevN) ms[3] = Math.max(ms[3], Math.abs(nk - prevN)); prevN = nk; }
        for (int c = 0; c < 3; c++) { for (int k = 0; k < m; k++) col[k] = a[k][c]; med[c] = ProDsp.median(col); }
        double mn = Math.sqrt(med[0] * med[0] + med[1] * med[1] + med[2] * med[2]); if (!(mn > 0.3)) return false;      // not a gravity vector: ignore
        double d = 0, t = 0, g = 0;
        for (int k = 0; k < m; k++) {
            for (int c = 0; c < 3; c++) d = Math.max(d, Math.abs(a[k][c] - med[c]));
            double nk = Math.sqrt(a[k][0] * a[k][0] + a[k][1] * a[k][1] + a[k][2] * a[k][2]); if (nk <= 0) continue;
            double dot = (a[k][0] * med[0] + a[k][1] * med[1] + a[k][2] * med[2]) / (nk * mn);
            t = Math.max(t, Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot)))));
            g = Math.max(g, gm[k]);
        }
        synchronized (L) {
            dev = d; tilt = t; gyro = g; lastMs = nowMs; frames++; grav = ms;
            moving = d > DEV_G || t > TILT_DEG || g > GYRO_DPS; if (moving) { movingSec++; if (mvN < mvTimes.length && resetMs > 0) mvTimes[mvN++] = Math.max(0.0, (nowMs - resetMs) / 1000.0); }
        }
        return true;
    }

    static int frames() { synchronized (L) { return frames; } }
    static int movingSeconds() { synchronized (L) { return movingSec; } }
    /** 0.61.0: seconds from the reading start of each moving second, ';' between (frame arrival, about 1 s after its samples). */
    static String movingTimesCsv() { synchronized (L) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < mvN; i++) { if (i > 0) sb.append(';'); sb.append(String.format(java.util.Locale.US, "%.0f", mvTimes[i])); } return sb.toString(); } }
    /** True when a frame arrived in the last 3 s. */
    static boolean fresh(long nowMs) { synchronized (L) { return frames > 0 && nowMs - lastMs <= 3000; } }
    static boolean moving() { synchronized (L) { return moving; } }
    static double[] last() { synchronized (L) { return new double[] { dev, tilt, gyro }; } }
    /** 0.123.0 (LEADUX): the newest R21 frame's { mean gx, gy, gz (g, the axes as decoded above), step (g) }, or null when no frame arrived in the last 3 s. */
    static double[] gravity(long nowMs) { synchronized (L) { return grav != null && frames > 0 && nowMs - lastMs <= 3000 ? grav.clone() : null; } }
}
