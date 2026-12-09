package com.noop.mgecg;

/**
 * FILE VERSION 0.125.0. Pure Java (no Android): when the H10 recorder takes, renews and gives back its CPU wake lock.
 *
 * Why: the H10 watchdog is a Handler on the main looper. Handler delays count UPTIME, and uptime stops while the phone is in deep sleep, so a
 * recording whose notifications stop (31 Oct 22:22: no LOST, WATCHDOG, FAIL or STOPPED line, 4 h lost, rev21 s83-87) is never noticed until
 * something else wakes the phone. A PARTIAL wake lock keeps the CPU running while a recording is wanted, so the 2 s watchdog and the reconnect
 * keep ticking. INFERRED, NOT MEASURED: that this cures the dropout (the cause was never shown; the log has no line for it).
 *
 * Rules (all of them guard against a leaked lock):
 *  - the lock is always taken WITH a timeout (LOCK_MS), never open-ended; the watchdog renews it every RENEW_MS while a recording is wanted;
 *  - when a recording is not wanted any more the lock is released at once;
 *  - a clock that went backwards renews (never waits for a time that may not come);
 *  - when no data has come for SILENT_MAX_MS (the strap is off, in a drawer, or out of range for hours) the lock is given back and not renewed, so a forgotten
 *    START cannot keep the phone awake for days; when data returns the next watchdog tick takes it again.
 * Times are SystemClock.elapsedRealtime() values (it keeps counting in deep sleep).
 */
final class WakeHold {
    private WakeHold() { }
    static final int NONE = 0, ACQUIRE = 1, RENEW = 2, RELEASE = 3;
    /** The lock's own timeout: the longest it can outlive a crashed or stuck recorder. */
    static final long LOCK_MS = 600000L;
    /** Renew when the lock is this old (well inside LOCK_MS, so a late watchdog tick never lets it lapse). */
    static final long RENEW_MS = 240000L;
    /** No data for this long (3 h): the recording is taken as abandoned for the purpose of the lock. */
    static final long SILENT_MAX_MS = 3L * 3600000L;

    /** wanted: a recording is meant to be running. takenAtMs: when the lock was last taken or renewed, or -1 when none is held. silentMs: time since the last data (or since START). */
    static int decide(boolean wanted, long takenAtMs, long nowMs, long silentMs) {
        if (!wanted || silentMs >= SILENT_MAX_MS) return takenAtMs < 0L ? NONE : RELEASE;
        if (takenAtMs < 0L) return ACQUIRE;
        if (nowMs < takenAtMs || nowMs - takenAtMs >= RENEW_MS) return RENEW;
        return NONE;
    }
}
