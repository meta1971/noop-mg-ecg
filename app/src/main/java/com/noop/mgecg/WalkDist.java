package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (WALKDIST) the walked distance from GPS fixes, for a walk with stops. Pure.
// The rule: a fix that leaps over 8 m/s from the last good one is left out; the position is the mean of the last 5 fixes; a step counts when that position is 10 m or more from the last
// kept point, which then moves there. So standing still adds nothing (the noise of a mean of 5 stays under 10 m of the kept point), and a slow stretch is not lost: it counts when it
// has come 10 m. The rest from the last kept point to the position now is part of meters(), so nothing is missing at the end.
// The rule before (0.36.0) needed 0.4 to 5 m/s between two kept fixes: after a stop the pace since the last kept fix was under 0.4 m/s for good, and the rest of the walk was lost.

final class WalkDist {
    static final int MEAN_OF = 5; static final double STEP_M = 10.0, LEAP_MS = 8.0;
    private final double[] bx = new double[MEAN_OF], by = new double[MEAN_OF]; private int n = 0, at = 0;
    private double lat0, lon0, cos; private boolean origin = false, kept = false;
    private double lx, ly, lt, ax, ay, sum = 0, qx, qy;

    /** One fix: degrees, and its own time in seconds. */
    void add(double lat, double lon, double tS) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || Double.isNaN(tS)) return;
        if (!origin) { lat0 = lat; lon0 = lon; cos = Math.cos(Math.toRadians(lat)); origin = true; }
        addXy((lon - lon0) * 111320.0 * cos, (lat - lat0) * 111132.0, tS);
    }
    /** The same in metres east / north. */
    void addXy(double x, double y, double tS) {
        if (n > 0 && Math.hypot(x - lx, y - ly) / Math.max(1.0, tS - lt) > LEAP_MS) return;
        lx = x; ly = y; lt = tS;
        bx[at] = x; by[at] = y; at = (at + 1) % MEAN_OF; if (n < MEAN_OF) n++;
        if (n < MEAN_OF) return;
        qx = 0; qy = 0; for (int i = 0; i < MEAN_OF; i++) { qx += bx[i] / MEAN_OF; qy += by[i] / MEAN_OF; }
        if (!kept) { ax = qx; ay = qy; kept = true; return; }
        double d = Math.hypot(qx - ax, qy - ay);
        if (d >= STEP_M) { sum += d; ax = qx; ay = qy; }
    }
    /** Metres so far: the kept steps and the rest from the last kept point. */
    double meters() { return kept ? sum + Math.hypot(qx - ax, qy - ay) : 0.0; }
}
