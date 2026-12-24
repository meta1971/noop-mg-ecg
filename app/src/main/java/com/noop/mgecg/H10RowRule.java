package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) NEW. The pure words of H10Row, the Chest belt (H10) row on Today and the ECG tab: state line, button word, and when STOP asks first. No Android; tested off the phone.

final class H10RowRule {
    private H10RowRule() { }

    static final String NAME = "Chest belt (H10)";
    /** A recording this long is not ended by one touch: STOP asks. */
    static final long ASK_MS = 10L * 60000L;
    /** The recorder closes a stopped link 0.6 s later: a START inside that would be closed with it, so the button rests this long after a touch. */
    static final long REST_MS = 1500L;
    static final int QUIET = 0, PLAIN = 1, GOOD = 2, WARN = 3;

    static final class Line { final String text, button; final int look; Line(String t, String b, int l) { text = t; button = b; look = l; } }

    /** wanted / record / age (ms since the last frame, -1 = none yet) / paused as in H10Control.line; ranMs since START; known = an H10 was used before; asked = the permission question is open; forWhat = "live body" / "recording" when one of them started it, else "". */
    static Line line(boolean wanted, boolean record, long age, boolean paused, long ranMs, int hr, String state, boolean known, boolean missing, boolean asked, String forWhat) {
        String s = state == null ? "" : state; int nl = s.indexOf('\n'); if (nl >= 0) s = s.substring(0, nl);
        if (!wanted) {
            if (asked) return new Line("Allow it when Android asks. It then starts by itself.", "START", WARN);
            if (s.startsWith("STOPPED: ")) return new Line(s.substring(9), "START", WARN);
            if (s.startsWith("stopping")) return new Line("Stopping, saving the files", "START", PLAIN);
            if (!known) return new Line(missing ? "Not used yet. Needs Android's permission" : "Not used yet", "START", QUIET);
            return new Line(missing ? "Off. Needs Android's permission" : "Off", "START", PLAIN);
        }
        String bpm = hr > 0 && age >= 0L && age <= H10Control.FRESH_MS ? ", heart rate " + hr : "";
        if (age < 0L) return new Line("Looking for it. Put it on, wet the pads.", "STOP", WARN);
        if (age > H10Control.FRESH_MS) return new Line("No data for " + H10Control.dur(age) + ". Trying again", "STOP", WARN);
        if (!record) return new Line("Preview only, nothing is saved" + bpm, "RECORD", PLAIN);
        if (!forWhat.isEmpty()) return new Line("On for the " + forWhat + ", stops with it" + bpm, "KEEP ON", GOOD);
        if (paused) return new Line("On, beats only" + bpm + ". ECG is kept only during readings", "STOP", GOOD);
        return new Line("Recording, on for " + H10Control.dur(Math.max(0L, ranMs)) + bpm, "STOP", GOOD);
    }

    static boolean asks(long ranMs) { return ranMs >= ASK_MS; }
    static String ask(long ranMs) { return "It has been on for " + H10Control.dur(ranMs) + ". What it recorded is kept."; }
}
