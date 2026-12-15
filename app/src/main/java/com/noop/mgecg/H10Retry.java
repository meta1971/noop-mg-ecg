package com.noop.mgecg;

// FILE VERSION 0.140.0 (15 Dec 2026): NEW. H10 LOGGER RESILIENCE (the owner's request of 14 Dec 10:56 to work on the H10 code). On 14 Dec the H10 day logger ended itself twice
//   ('FAIL could not switch on notifications (status 133)' at 08:38:35 and 14:44:09, both on a reconnect after the phone had been out of range) and stayed off until START was pressed
//   again (09:22:30, 15:10:02). From 0.140.0 a failed step on a session that has already recorded (START pressed, at least one ECG frame received, STOP not pressed) keeps the session:
//   the recorder drops the link as a lost link is dropped and reconnects after the backoff below, and the new link switches the notifications on and starts the ECG (the
//   accelerometer after it, R-R with the heart-rate notifications) exactly as at START. This class only decides; the recorder in DayLogActivity.java does the rest.
//   Pure Java (no Android type), tested by H10RetryTest.
//   Review 140 (M4): 'recorded' means an ECG FRAME arrived in this session (the recorder's frame counter, reset only at START), not the ECG start's acceptance; a storage failure
//   ('could not write the ECG file') keeps the old stop with its message (it is not a link problem); the retry count starts again only after 60 s of ECG data since the last
//   accepted start (a failure right after each accepted start no longer loops every 5 s).

/** When and how soon the H10 recorder tries again after a failed step, and its log / panel words. Pure. */
final class H10Retry {
    private H10Retry() { }

    /** Backoff steps in ms: 5, 10, 20, 40 s, then every 60 s for as long as the session is wanted. */
    static final long[] STEPS_MS = { 5000L, 10000L, 20000L, 40000L, 60000L };

    /** True when a failure must keep the session (and retry) instead of ending it: START pressed and not stopped, at least one ECG frame received in this session (framesSeen),
     *  and not a storage failure. A failure before the first ECG frame of a session, and a failed ECG file write, still end it with the message, as before. */
    static boolean keep(boolean wanted, boolean framesSeen, String why) { return wanted && framesSeen && !storage(why); }

    /** Review 140 (M4): the failures that are about the phone's storage, not the link: the old stop stays for them. */
    static boolean storage(String why) { return why != null && why.startsWith("could not write the ECG file"); }

    /** Review 140 (M4): the 'ECG start accepted' time that may reset the retry count: only once 60 s of ECG data followed it (else 0 = no reset). */
    static long okAfterData(long cpOkMs, long lastFrameMs) { return cpOkMs > 0L && lastFrameMs - cpOkMs >= 60000L ? cpOkMs : 0L; }

    /** The retry number of this failure (1 = first): starts again at 1 when the ECG start was accepted after the previous retry (okMs > lastRetryMs)
     *  or when the previous retry belongs to an earlier session (lastRetryMs before this session's START, sessionStartMs). */
    static int nextFails(int fails, long lastRetryMs, long okMs, long sessionStartMs) {
        if (fails <= 0 || lastRetryMs <= 0L || lastRetryMs < sessionStartMs || okMs > lastRetryMs) return 1;
        return fails + 1;
    }

    /** The wait before reconnect number n (1 = first). */
    static long delayMs(int n) { return STEPS_MS[Math.max(0, Math.min(STEPS_MS.length - 1, n - 1))]; }

    /** The h10_log line of one retry. */
    static String line(String why, int n, long delayMs, boolean acc, boolean mem) {
        return "RETRY " + why + ": the session is kept (no STOP), link dropped, reconnect " + n + " in " + (delayMs / 1000L) + " s; the new link switches the notifications on and starts the ECG"
                + (acc ? ", the accelerometer" : "") + " and R-R again" + (mem ? " (H10 memory: carried on as after a lost link)" : "");
    }

    /** The panel / notification state while it waits. */
    static String status(String why, long delayMs) { return why + ": trying again in " + (delayMs / 1000L) + " s"; }
}
