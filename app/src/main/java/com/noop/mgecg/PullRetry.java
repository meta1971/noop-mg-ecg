package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) NEW. A day-logger pull that dies (link lost, stalled) is not recorded as done: the time of the last pull goes back to what it was, and an ordinary tick tries again,
// at least 5 minutes after the failed start (10 after the second failure in a row, 15 after the third, never longer than the ordinary interval). Pure Java, no Android.

final class PullRetry {
    static final long WAIT_MS = 5L * 60000L;
    private long prevMs, startMs; private int gen = -1, fails; private boolean open, failed;

    /** A pull of the day logger started: prev = the 'last pull' time before it, generation = MainActivity's pull generation of this pull. */
    synchronized void started(long prev, long now, int generation) { if (!failed) fails = 0; prevMs = prev; startMs = now; gen = generation; open = true; failed = false; }

    /** The running pull (generation) failed. The 'last pull' time to put back, or -1 when this pull is not the logger's or was counted already. */
    synchronized long failed(int generation) { if (!open || generation != gen) return -1L; open = false; failed = true; fails++; return prevMs; }

    /** False while a failed pull has to wait for its next try. */
    synchronized boolean mayStart(long now, long dueMs) { return !failed || now < startMs || now - startMs >= Math.min(WAIT_MS * Math.max(1, fails), Math.max(WAIT_MS, dueMs)); }
}
