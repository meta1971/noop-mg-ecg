package com.noop.mgecg;

// FILE VERSION 0.115.0 (6 Dec 2026): one user-confirmed strap restart, REBOOT_STRAP (opcode 29) with an empty body, the frame the
// NOOP app's "Restart strap" sends (NOOP 12.0.0 WhoopBleClient.rebootStrap: AA 01 08 00 00 01 E6 71 | 23 seq 1D 00 | CRC32, written
// with response; hardware-confirmed there on a WHOOP 5.0 at firmware 50.40.1.0, not yet seen on an MG). NOOP: the strap drops the link
// for about 30 s, keeps its stored data and comes back by itself; a strap in the middle of a history transfer finishes it first.
// Opcode 29 stays on the blocked list (MainActivity.isForbiddenOpcode); this class opens it only for the one send it makes
// (passesGuard), set and cleared around that single call. 32 POWER_CYCLE_STRAP stays blocked.
// The trail: STRAP_RESTART request / sent / reply / link_dropped / reconnected / no_disconnect_12s / not_settled_60s (app log).
// Pure Java, no Android classes.

final class StrapRestart {
    private StrapRestart() {}

    static final int OPCODE = 29;
    static final long NO_DISCONNECT_MS = 12000L;
    static final long SETTLE_MS = 60000L;

    private static volatile boolean sending = false;     // true only around the one send call
    private static volatile long sentMs = 0L;            // phone ms of the send; 0 = none in flight
    private static volatile long droppedMs = 0L;         // phone ms of the link drop after the send; 0 = not yet
    private static volatile int replyCode = -1;          // the strap's result byte for 29 (-1 = none)
    static volatile boolean lastDone = false;
    static volatile String lastSummary = "";

    /** MainActivity.isForbiddenOpcode: 29 passes only during the single send this class makes. */
    static boolean passesGuard(int op) { return op == OPCODE && sending; }

    static void sendingNow(boolean on) { sending = on; }

    /** A restart is in flight: sent less than SETTLE_MS ago and not yet settled. */
    static boolean inFlight(long now) { return sentMs > 0L && now - sentMs < SETTLE_MS; }

    static void begin(long now) { sentMs = now; droppedMs = 0L; replyCode = -1; lastDone = false; lastSummary = ""; }

    static void reply(int code) { if (sentMs > 0L) replyCode = code; }

    static int replyCode() { return replyCode; }

    /** Link dropped: returns seconds since the send, or -1 when no restart was in flight. */
    static double dropped(long now) {
        if (sentMs <= 0L || droppedMs > 0L) return -1;
        droppedMs = now;
        return (now - sentMs) / 1000.0;
    }

    /** Link back after a drop: returns seconds since the send, or -1 when not a restart reconnect. Ends the restart. */
    static double reconnected(long now) {
        if (sentMs <= 0L || droppedMs <= 0L) return -1;
        double s = (now - sentMs) / 1000.0;
        double d = (droppedMs - sentMs) / 1000.0;
        finish(String.format(java.util.Locale.UK, "Restart done. The strap answered %s, dropped the link %.1f s after the send and was back %.1f s after it.", codeText(), d, s));
        return s;
    }

    /** True when no drop came within NO_DISCONNECT_MS (the strap ignored or refused it); ends the restart. */
    static boolean noDisconnect(long now) {
        if (sentMs <= 0L || droppedMs > 0L || now - sentMs < NO_DISCONNECT_MS) return false;
        finish("No restart seen: the link did not drop within 12 s. The strap answered " + codeText() + ". Nothing was changed on the phone.");
        return true;
    }

    /** True when the link dropped but did not come back within SETTLE_MS; ends the restart. */
    static boolean notSettled(long now) {
        if (sentMs <= 0L || droppedMs <= 0L || now - sentMs < SETTLE_MS) return false;
        finish("The strap dropped the link but is not back after 60 s. If the day logger is off, tap Sync now; otherwise wait for it to reconnect.");
        return true;
    }

    static String codeText() {
        int c = replyCode;
        return c == 1 ? "SUCCESS (1)" : c == 0 ? "FAILURE (0)" : c == 2 ? "PENDING (2)" : c == 3 ? "UNSUPPORTED (3)" : c < 0 ? "nothing" : "code " + c;
    }

    private static void finish(String s) { lastSummary = s; lastDone = true; sentMs = 0L; droppedMs = 0L; }
}
