package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (STARTRACE) NEW. Which timed steps of an ECG start or stop may still run. Pure Java; sends nothing itself.
//
// WHY: an ECG start is a chain of posted steps (0x8B at 0.5 s, 0x7D at 1.0 s, 0x7E at 1.15 s, 0x14 at 1.5 s, 0x7C arg 2 at 2.0 s, 81 / 106 at 15 s ...), a stop too (0x7C arg 1 at once, toggles off at 0.4 to 2.2 s).
// A STOP inside the first 2 s was followed by the start's own 0x7C arg 2, so the strap recorded on to its 10-minute cap while the page said it had stopped.
//
// RULE: a start step runs only while ITS start is the live one: STOP, screen closed, link lost, the pull watchdog or a newer START ends it. A stop step runs unless a newer START has begun.
// The steps stay posted at their times; one that is no longer wanted only writes a line: ECG_START_STEP_DROPPED / ECG_STOP_STEP_DROPPED step=... why=...
final class StartSteps {
    interface Log { void line(String s); }

    private final Log log;
    private int last;            // number of the newest start
    private int live;            // number of the start that may still run its steps, 0 = none
    private String endWhy = "no start";      // why the newest start ended

    StartSteps(Log log) { this.log = log; }

    /** A START: its number is the live one from now on. */
    synchronized int begin() { live = ++last; endWhy = ""; return live; }

    /** A step added to a reading that is running: it joins the live start, or opens a number of its own when the link was lost and came back inside the reading. */
    synchronized int join() { return live != 0 ? live : begin(); }

    /** The live start is over (link lost, watchdog, screen closed). Steps of a stop still run. */
    synchronized void end(String why) { if (live != 0) { live = 0; endWhy = why; } }

    /** A STOP: ends the live start; the stop's own steps are made with stopStep right after this. */
    synchronized void stop(String why) { end(why); }

    /** A timed step of the start that is live now. */
    synchronized Runnable step(final String name, final Runnable r) {
        final int mine = live;
        return new Runnable() { @Override public void run() {
            String why = whyNot(mine);
            if (why == null) r.run(); else log.line("ECG_START_STEP_DROPPED step=" + name + " why=" + why);
        } };
    }

    /** A timed step of the stop that runs now: only a newer START makes it do nothing. */
    synchronized Runnable stopStep(final String name, final Runnable r) {
        final int mine = last;
        return new Runnable() { @Override public void run() {
            if (newest() == mine) r.run(); else log.line("ECG_STOP_STEP_DROPPED step=" + name + " why=newer START");
        } };
    }

    private synchronized int newest() { return last; }

    private synchronized String whyNot(int mine) {
        if (mine != 0 && mine == live) return null;
        return mine != 0 && mine != last ? "newer START" : endWhy;
    }
}
