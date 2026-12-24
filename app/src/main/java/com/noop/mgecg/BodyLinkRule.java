package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLINK) NEW. The pure rules of BodyLink: when a live 3D body session may start, when its frames are held back, when it ends, and the words. No Android; tested off the phone
//   (BodyLink1520Test).

final class BodyLinkRule {
    private BodyLinkRule() { }

    /** The length asked of the timed raw motion capture: always 30 minutes (its shortest). */
    static final int MINUTES = 30;
    /** The page beats every 10 s: no beat for HOLD_MS = nothing is sent any more; for END_MS = the session ends and its capture is stopped. */
    static final long HOLD_MS = 30000L, END_MS = 120000L;
    /** A START older than this never starts anything (a broadcast delivered late is not a tap). */
    static final long LATE_MS = 60000L;
    /** The capture's start sends 106 [01 01] 600 ms after its 81: a STOP sooner than SETTLE_MS waits, or that late 106 would switch the motion stream on again after the stop. */
    static final long SETTLE_MS = 2000L;
    /** The capture's stop sends 82 after 400 ms and checks its reply until 3.4 s (then maybe one more 82, checked 3 s): a START sooner than REST_MS after a stop waits, or that 82 would end the new capture. */
    static final long REST_MS = 7000L;
    /** No frame for this long = the device is reported as not sending. */
    static final long SILENT_MS = 10000L;
    /** The longest session without a strap capture (copy A with the chest belt alone). */
    static final long MAX_MS = (MINUTES + 1) * 60000L;
    /** Night = 23:00 to 04:59 on the phone's clock. */
    static final int NIGHT_FROM = 23, NIGHT_TO = 5;

    static boolean night(int hour) { return hour >= NIGHT_FROM || hour < NIGHT_TO; }

    /** True when a START with this session number (its tap, phone ms) may not start anything: none, from the future, too old, or a session that already ended. */
    static boolean late(long session, long ended, long now) { return session <= 0L || session <= ended || now - session > LATE_MS || session - now > 5000L; }

    static boolean sends(long beatMs, long now) { return now - beatMs < HOLD_MS; }

    /** MainActivity.busy151's words: a reading or a lead run (also one that is only armed) comes first; a pull does not end a session. */
    static boolean reading(String busy) { return busy != null && (busy.equals("a lead run is running") || busy.equals("an ECG reading is running")); }

    static long waitStop(long startMs, long now) { long w = startMs + SETTLE_MS - now; return w <= 0L ? 0L : Math.min(w, SETTLE_MS); }
    static long waitStart(boolean stopSent, long stopMs, long now) { long w = stopMs + REST_MS - now; return !stopSent || w <= 0L ? 0L : Math.min(w, REST_MS); }

    /** Why the session ends now, "" = it goes on. strap = this copy's strap capture belongs to the session. */
    static String end(long openMs, long beatMs, long now, boolean reading, boolean night, boolean strap, boolean captureRuns) {
        if (reading) return W_READING;
        if (night) return W_NIGHT;
        if (now - beatMs >= END_MS) return W_BEAT;
        if (strap ? !captureRuns : now - openMs >= MAX_MS) return W_OVER;
        return "";
    }

    static final String W_READING = "An ECG reading comes first: the live body has stopped. Start it again after the reading.";
    static final String W_NIGHT = "Not between 23:00 and 05:00: the night's own measurements come first.";
    static final String W_BEAT = "The page was closed or did not answer for 2 minutes.";
    static final String W_OVER = "The capture has ended (30 minutes at most). Tap START for more.";
    static final String W_LATE = "That START came too late. Tap START again.";
    static final String W_NONE = "No live session runs here. Tap START.";
    static final String W_STOP = "Stopped.";
    static final String W_SILENT = "No movement data from this strap for 10 seconds.";
    static final String W_H10_OFF = "The chest belt is off. Tap START beside Chest belt (H10) on Today.";
    static final String W_H10_ACC = "The chest belt's accelerometer is off. Switch it on in the day logger, POLAR H10, then STOP and START the belt on Today.";
    static final String W_H10_LOOK = "Looking for the chest belt. Put it on, wet the pads.";
    static final String W_H10_PERM = "Android's permission for the chest belt is missing. Tap START beside Chest belt (H10) on Today and allow it.";
    static final String W_H10_SILENT = "The chest belt is on but sends no movement data yet.";

    static String left(long remainingMs) { return (Math.max(0L, remainingMs) + 59999L) / 60000L + " min left"; }
}
