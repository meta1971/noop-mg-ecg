package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (ACTIVE) was the person active in the ten minutes before a reading? Pure rule for HrGuards.activity (a fast even heartbeat is usual after exercise, not at rest).

/** Pure, no Android. Not known is never "active": an empty or missing record leaves the guard on. */
final class ActiveRule151 {
    private ActiveRule151() { }

    static final long WINDOW_S = 600;
    /** Steps in the window that count as activity (about two minutes of walking). */
    static final int STEPS_MIN = 200;
    /** Seconds the strap itself called walking or running. */
    static final int WALK_S = 90, RUN_S = 30;
    /** Movement without steps (press-ups, lifting): seconds with at least MOVE_G of movement. */
    static final double MOVE_G = 0.05;
    static final int MOVE_S = 240;
    /** A heart rate that comes down step by step: at least FALL_BPM from its highest minute to the last one, the highest minute at least FALL_FROM, no single minute-to-minute step above STEP_SHARE of the fall. */
    static final double FALL_BPM = 20, FALL_FROM = 120, STEP_SHARE = 0.6;

    /** The strap's one-second records of the window, oldest first. dyn NaN = not known. */
    static boolean moved(long[] ts, int[] steps, int[] act, float[] dyn, int n) {
        int st = 0, walk = 0, run = 0, mov = 0;
        for (int i = 0; i < n; i++) {
            if (i > 0 && ts[i] > ts[i - 1] && ts[i] - ts[i - 1] <= 5) { int d = steps[i] - steps[i - 1]; if (d < 0) d += 65536; if (d > 0 && d < 50) st += d; }      // the counter wraps at 65536; a jump over a gap does not count
            if (act[i] == 1) walk++; else if (act[i] == 2) run++;
            if (!Float.isNaN(dyn[i]) && !Float.isInfinite(dyn[i]) && dyn[i] >= MOVE_G) mov++;
        }
        return st >= STEPS_MIN || walk + run >= WALK_S || run >= RUN_S || mov >= MOVE_S;
    }

    /** ts (Unix seconds) and hr of the ten minutes before t, any order. True when the rate fell clearly and gradually; a sudden drop is no sign of exercise. */
    static boolean falling(long t, long[] ts, int[] hr, int n) {
        double[] m = new double[10];      // m[0] = ten to nine minutes before, m[9] = the last minute
        for (int k = 0; k < 10; k++) {
            double[] v = new double[n]; int c = 0;
            for (int i = 0; i < n; i++) if (hr[i] >= 30 && hr[i] <= 230 && ts[i] < t && (t - 1 - ts[i]) / 60 == 9 - k) v[c++] = hr[i];
            m[k] = c < 10 ? Double.NaN : EcgR16Analyzer.medianOf(java.util.Arrays.copyOf(v, c));
        }
        int last = 9; while (last > 7 && Double.isNaN(m[last])) last--;
        if (Double.isNaN(m[last])) return false;
        int top = -1; for (int k = 0; k < last; k++) if (!Double.isNaN(m[k]) && (top < 0 || m[k] >= m[top])) top = k;
        if (top < 0 || m[top] < FALL_FROM || m[top] - m[last] < FALL_BPM || last - top < 2) return false;
        double fall = m[top] - m[last], prev = m[top];
        for (int k = top + 1; k <= last; k++) { if (Double.isNaN(m[k])) return false; if (prev - m[k] > STEP_SHARE * fall) return false; prev = m[k]; }
        return true;
    }

    /** The reading's own tag, and the guided exercise run (X) of this reading or of one that started in the thirteen minutes before it (the run takes three). */
    static boolean said(String tag) { return tag != null && Baseline.AFTER_EXERCISE.equals(Baseline.postureClass(tag)); }
    static boolean exerciseRun(long t, java.util.Map<Long, java.util.Map<String, String>> notes) {
        if (notes != null) for (java.util.Map.Entry<Long, java.util.Map<String, String>> e : notes.entrySet()) {
            long d = t - e.getKey();
            if (d >= -30 && d <= WINDOW_S + 180 && "X".equals(e.getValue().get("run"))) return true;
        }
        return false;
    }
}
