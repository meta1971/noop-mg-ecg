package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (CATCH) NEW. A2 night pulls: how often the day logger pulls. Pure Java (no Android).
//
// 15 min while the newest pulled R18 record is in strap state 1 (STILL), 2 (SLEEP) or 3 (UP): SLEEP is entered from STILL, so pulling every 15 min from STILL on finds the entry in time
// for the first window (entry + 1,173 s). SPO2V 18 Dec: a 15-min grid saw .991 / 1.0 / .978 of windows' entries in time (A / B / C), 30 min .926 / .938 / .917. Otherwise the normal interval.
// A guided test (nap, A6) asks for 3 min. A pull is never started within 120 s of a planned catch or probe (the catch runs T + 4 .. T + 94; the probes T - 60 and T + 10).
public final class SleepPull {
    private SleepPull() {}

    static final int NIGHT_MIN = 15, TEST_MIN = 3;
    static final long AVOID_S = 120L, CATCH_START_S = 4L, CATCH_LEN_S = 90L, PROBE_BEFORE_S = 60L;

    /** Minutes to the next pull: test mode 3; newest pulled state 1 / 2 / 3: min(base, 15); else base (DayLog.intervalMin, 30). */
    public static int dueMin(int baseMin, int lastState, boolean testMode) {
        if (testMode) return TEST_MIN;
        if (lastState == 1 || lastState == 2 || lastState == 3) return Math.min(baseMin, NIGHT_MIN);
        return baseMin;
    }

    /** The same in ms. */
    public static long dueMs(int baseMin, int lastState, boolean testMode) { return dueMin(baseMin, lastState, testMode) * 60000L; }

    /** True when a pull at strap second t would come within 120 s of a planned window's probe (T - 60), catch (T + 4 .. T + 94) or probe (T + 10): wait until it is past. */
    public static boolean nearCatch(Spo2Catch.Plan p, long t) {
        if (p == null || !p.ok) return false;
        for (long w : p.slots) if (t >= w - PROBE_BEFORE_S - AVOID_S && t <= w + CATCH_START_S + CATCH_LEN_S + AVOID_S) return true;
        return false;
    }
}
