package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (CATCH) NEW. SleepPull (A2): 15-min pulls while the newest pulled R18 state is STILL / SLEEP / UP, the normal interval otherwise, 3 min in test mode, never a
// longer interval than the user's; no pull within 120 s of a planned window's probe / catch.

import java.util.ArrayList;
import java.util.List;

public final class SleepPullTest {
    private SleepPullTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("SleepPullTest");
        T.eq("WAKE: the normal 30", 30, SleepPull.dueMin(30, 0, false));
        T.eq("STILL: 15 (SLEEP is entered from STILL)", 15, SleepPull.dueMin(30, 1, false));
        T.eq("SLEEP: 15", 15, SleepPull.dueMin(30, 2, false));
        T.eq("UP: 15", 15, SleepPull.dueMin(30, 3, false));
        T.eq("no state known (-1): the normal interval", 30, SleepPull.dueMin(30, -1, false));
        T.eq("a shorter user interval stays (10)", 10, SleepPull.dueMin(10, 2, false));
        T.eq("a longer user interval at night becomes 15", 15, SleepPull.dueMin(60, 2, false));
        T.eq("a longer user interval by day stays", 60, SleepPull.dueMin(60, 0, false));
        T.eq("test mode: 3 whatever the state", 3, SleepPull.dueMin(30, 0, true));
        T.eq("test mode in SLEEP: 3", 3, SleepPull.dueMin(30, 2, true));
        T.eq("dueMs", 900000L, SleepPull.dueMs(30, 2, false));
        T.eq("dueMs test mode", 180000L, SleepPull.dueMs(30, 0, true));
        long I = 4000000L, S = 1797300000L;
        List<byte[]> l = new ArrayList<>(); Spo2CatchTest.add(l, I, S, 100, 1, 0); Spo2CatchTest.add(l, I + 100, S + 100, 1000, 2, 0);
        Spo2Catch.Plan p = Spo2Catch.plan(l, S + 1100);
        long T0 = S + 100 + 1173;
        T.ok("plan for the guard", p.ok && p.nextT == T0);
        T.ok("121 s before the T - 60 probe: go", !SleepPull.nearCatch(p, T0 - 60 - 121));
        T.ok("120 s before the T - 60 probe: wait", SleepPull.nearCatch(p, T0 - 60 - 120));
        T.ok("during the catch (T + 50): wait", SleepPull.nearCatch(p, T0 + 50));
        T.ok("120 s after the catch's end (T + 94 + 120): wait; one second later: go", SleepPull.nearCatch(p, T0 + 94 + 120) && !SleepPull.nearCatch(p, T0 + 94 + 121));
        T.ok("no plan: never waits", !SleepPull.nearCatch(null, T0) && !SleepPull.nearCatch(Spo2Catch.plan(null, S), T0));
        System.exit(T.done());
    }
}
