package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (H10AUTO) the pure rules of LeadH10Auto: when the H10 that a lead run started is stopped again, and the one line shown before the start. Tested off the phone (Runs151Test).

final class H10AutoRule {
    private H10AutoRule() { }

    /** Kept recording this long after the last strap stopped: the H10 slice of a run reaches past its end (H10Slice). */
    static final long TAIL_MS = 20000L, START_GRACE_MS = 10000L, CAP_EXTRA_MS = 30000L, SAY_MS = 6000L;

    /** One lead run whose H10 this copy started. */
    static final class State { long triAt, lastActiveMs; boolean checked; State(long t) { triAt = t; } }

    /** "" = keep; else why it is stopped now. armed = the shared start is still armed (only asked before it); recording = H10 rows arrive; active = a strap of the run records; capMs = the run's longest length. */
    static String step(State s, long now, boolean armed, boolean recording, boolean active, long capMs) {
        if (now < s.triAt - 300L) return armed ? "" : "cancelled";
        if (now < s.triAt) return "";
        if (!s.checked) { s.checked = true; if (!recording) return "not_found"; }      // the search ends at the start: the radio is quiet for the run, which goes on without the H10
        if (now > s.triAt + capMs + CAP_EXTRA_MS) return "cap";
        if (active) { s.lastActiveMs = now; return ""; }
        if (now < s.triAt + START_GRACE_MS) return "";
        return now - Math.max(s.lastActiveMs, s.triAt) >= TAIL_MS ? "run_end" : "";
    }

    static final String REC = "H10 recording", CONNECTING = "H10 connecting", NONE = "H10 not found, the run goes on without it", NO_PERMISSION = "H10 needs the Bluetooth permission. The run goes on without it";

    /** The line before the start; "" when the switch is off and no H10 records. */
    static String line(boolean wanted, boolean ours, boolean recording, boolean permission, long leftMs) {
        if (recording) return REC;
        if (!wanted) return "";
        if (!permission) return NO_PERMISSION;
        return ours && leftMs > SAY_MS ? CONNECTING : NONE;
    }
}
