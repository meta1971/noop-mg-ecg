package com.noop.mgecg;

/** The pure logic behind the link chip and the Bluetooth watchdog (rev21 sections 33, 60, 61): who is told what, and when the stack is switched on. */
public final class StabilityLogicTest {
    private StabilityLogicTest() {}

    static LinkState.Info d(boolean logger, boolean running, boolean ready, boolean connecting, boolean passive, long rx, long live, boolean btOff, boolean bleOnly) {
        return LinkState.describe(logger, running, ready, connecting, passive, rx, 66, live, btOff, bleOnly, 120000L);
    }

    public static void main(String[] a) {
        T.suite("StabilityLogicTest");

        // ---- LinkState: order of the checks and the words
        LinkState.Info i = d(false, true, true, false, false, 1000, 1000, false, false);
        T.eq("logger off beats everything", "off", i.code); T.eq("logger off: bad", LinkState.BAD, i.level); T.eq("logger off: offers turn on", LinkState.ACT_TURN_ON, i.action);
        i = d(true, false, true, false, false, 1000, 1000, false, false);
        T.eq("link code not running", "idle", i.code); T.eq("offers start", LinkState.ACT_START, i.action);
        i = d(true, true, false, false, false, -1, -1, true, false);
        T.eq("Bluetooth off and scanning off", "btoff", i.code);
        i = d(true, true, true, false, false, 1000, 2000, true, true);
        T.eq("Bluetooth off but BLE-only scanning on: judged by the link", "live", i.code);
        i = d(true, true, true, false, false, 5000, 5000, false, false);
        T.eq("data 5 s old", "live", i.code); T.eq("live is good", LinkState.GOOD, i.level);
        T.ok("live text carries the heart rate", i.detail.contains("66 bpm"));
        i = d(true, true, true, false, false, 5 * 60000L, -1, false, false);
        T.eq("data 5 min old", "connected", i.code); T.eq("connected is good", LinkState.GOOD, i.level);
        i = d(true, true, true, false, false, -1, -1, false, false);
        T.eq("nothing yet this session", "connected", i.code);
        i = d(true, true, true, false, false, 16 * 60000L, -1, false, false);
        T.eq("silent 16 min", "silent", i.code); T.eq("silent is a warning", LinkState.WARN, i.level); T.eq("silent offers reconnect", LinkState.ACT_RECONNECT, i.action);
        T.eq("14 min is still connected", "connected", d(true, true, true, false, false, 14 * 60000L, -1, false, false).code);
        T.eq("connecting", "connecting", d(true, true, false, true, false, -1, -1, false, false).code);
        T.eq("waiting (passive)", "waiting", d(true, true, false, false, true, -1, -1, false, false).code);
        i = d(true, true, false, false, false, -1, -1, false, false);
        T.eq("down", "down", i.code); T.ok("down names the retry time", i.detail.contains("2 min"));
        T.ok("every state has chip, title and detail", i.chip.length() > 0 && i.title.length() > 0 && i.detail.length() > 0);

        // ---- the stale-data banner (0.13.4: a healthy link legitimately shows data 20-25 min old)
        T.ok("good link: no banner at 74 min", !LinkState.staleBanner(LinkState.GOOD, 74 * 60L));
        T.ok("good link: banner at 76 min", LinkState.staleBanner(LinkState.GOOD, 76 * 60L));
        T.ok("link not good: no banner at 19 min", !LinkState.staleBanner(LinkState.WARN, 19 * 60L));
        T.ok("link not good: banner at 21 min", LinkState.staleBanner(LinkState.BAD, 21 * 60L));
        T.eq("age 45 s", "45 s", LinkState.age(45000L)); T.eq("age 10 min", "10 min", LinkState.age(600000L)); T.eq("age 2 h", "2.0 h", LinkState.age(7200000L));
        T.eq("age never negative", "0 s", LinkState.age(-5L));

        // ---- BtStuckTracker: switch the stack on after 30 s of continuous failure, then back off 2, 4, 8 ... minutes
        BtStuckTracker t = new BtStuckTracker();
        T.eq("first failure", -1L, t.bad("h10", 0L, false));
        T.eq("29.9 s of failure", -1L, t.bad("h10", 29900L, false));
        T.eq("30 s of failure: switch on, says how long", 30L, t.bad("h10", 30000L, false));
        T.eq("switch already on: nothing to do", -1L, t.bad("h10", 31000L, true));
        T.eq("inside the 2 min cooldown", -1L, t.bad("h10", 60000L, false));
        T.eq("inside it at 120 s", -1L, t.bad("h10", 120000L, false));
        T.eq("still inside it at 149 s", -1L, t.bad("h10", 149000L, false));
        T.eq("after the cooldown (150 s): second try", 150L, t.bad("h10", 150000L, false));
        T.eq("then 4 min of cooldown: not at 210 s", -1L, t.bad("h10", 210000L, false));
        T.eq("not at 270 s", -1L, t.bad("h10", 270000L, false));
        T.eq("not at 300 s", -1L, t.bad("h10", 300000L, false));
        T.ok("third try after 4 min (at 390 s)", fireAfter(t, "h10", 330000L, 390000L, 30000L));
        t.ok("h10");
        T.eq("a success resets the clock", -1L, t.bad("h10", 400000L, false));
        T.eq("and the next failure starts from the short cooldown", 30L, t.bad("h10", 430000L, false));
        // a gap longer than 90 s restarts the failure clock
        BtStuckTracker g = new BtStuckTracker();
        g.bad("strap", 0L, false);
        T.eq("failure after a 100 s gap counts from zero", -1L, g.bad("strap", 100000L, false));
        T.eq("then 30 s on, it fires", 30L, g.bad("strap", 130000L, false));
        // clients are independent
        BtStuckTracker c = new BtStuckTracker();
        c.bad("a", 0L, false); c.bad("b", 20000L, false);
        T.eq("client a fires at 30 s", 30L, c.bad("a", 30000L, false));
        T.eq("client b has only failed 15 s", -1L, c.bad("b", 35000L, false));
        // the cooldown never exceeds 30 min
        T.eq("cooldown cap", 1800000L, BtStuckTracker.MAX_COOLDOWN_MS);
        System.exit(T.done());
    }

    /** Keeps failing every step ms from from to to; true when the tracker fires exactly at the end and not before. */
    static boolean fireAfter(BtStuckTracker t, String who, long from, long to, long step) {
        for (long now = from; now < to; now += step) if (t.bad(who, now, false) != -1L) return false;
        return t.bad(who, to, false) != -1L;
    }
}
