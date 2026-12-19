package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (D1) START_RAW_DATA revision 2 (81 [02][u32 LE ms], the strap's own timer; revision 1 [01] was its 24-h default): each send asks for at most 600,000 ms (the app's clamp; a longer strap timer is OPEN, the A4 second tap tests it), the capture's planned end + 30 s, and while it runs it is sent again every 590 s (a re-send during a running timer only answers result 0 + the time left, CMDV 2: then once more 1 s after that time). The stop is checked: the 82 reply must say result 1, else the 82 goes once more (CAPTURE_STOP_VERIFY). Pure helpers chunkMs / body81 / needsResend / nextResendMs; the line words name the new bodies. Nothing else changes.
// FILE VERSION 0.140.0 (15 Dec 2026): NEW. TIMED RAW MOTION CAPTURE (the owner's word 14 Dec 22:32 'Do what you need to do', told that it is a strap capture change). You > Settings >
//   Research and tests: 'Raw motion capture (timed)', 30 / 60 / 120 min (default 60), OFF until START is tapped. MainActivity sends the commands (the bodies and order of the 0.46.0
//   'Live motion capture (test)': START_RAW_DATA 81 [01], then TOGGLE_IMU_MODE 106 [01 01]; stop as its stale-stream guard: 106 [01 00], then STOP_RAW_DATA 82 [01]); this class keeps
//   the start time and length (prefs raw_capture, so a capture left on survives the process) and decides, pure: is one running, is it past its time, may it start, is another path's
//   81 / 82 / 106 held while it runs (a second START is not idempotent; the ECG reading's motion request and its stop, and the per-connection stale-stream guard, would restart or end it).
//   START is never sent again on a reconnect. Tested by RawCaptureTest. No stored format changes: the strap's motion records reach historical_bin through the normal pulls.
//   Review 140: (M1) after the stop pair the capture stays marked (RESEND: stop_sent) and the pair goes out once more at the first check after the next connection, then it is cleared;
//   (M2) START is refused while the day logger is off (with it off, closing the screen closes the link and its timer); (M3) startable(): IDLE or RESEND, for the button.

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** The timed raw motion capture's state and rules. The static methods without a Context are pure. */
final class RawCapture {
    private RawCapture() { }

    static final String PREFS = "raw_capture";
    static final int[] MINUTES = { 30, 60, 120 };
    static final int DEFAULT_MIN = 60;
    /** Every command of the capture itself carries this in its log name; the hold lets those through. */
    static final String LABEL = "[RAW CAPTURE]";
    static final int IDLE = 0, RUNNING = 1, EXPIRED = 2, RESEND = 3;
    /** Refusals of a start (0 = started). */
    static final int OK = 0, NOT_CONNECTED = 1, READING = 2, ALREADY = 3, PULLING = 4, NONE = 5, LOGGER_OFF = 6;

    // ------------------------------------------------------------------ pure
    /** One of 30 / 60 / 120; anything else is 60. */
    static int duration(int min) { for (int m : MINUTES) if (m == min) return m; return DEFAULT_MIN; }

    /** The next choice after min (30 -> 60 -> 120 -> 30). */
    static int nextDuration(int min) { int d = duration(min); for (int i = 0; i < MINUTES.length; i++) if (MINUTES[i] == d) return MINUTES[(i + 1) % MINUTES.length]; return DEFAULT_MIN; }

    /** The planned end; a Stop the user asked for while the strap was away (stopMs > 0) ends it then. */
    static long endMs(long startMs, int min, long stopMs) { long e = startMs + duration(min) * 60000L; return stopMs > 0L && stopMs < e ? stopMs : e; }

    /** IDLE (none), RUNNING (in its time) or EXPIRED (past its time or stopped while away, the stop not yet sent). */
    static int state(boolean active, long startMs, int min, long stopMs, long now) {
        if (!active || startMs <= 0L) return IDLE;
        return now < endMs(startMs, min, stopMs) ? RUNNING : EXPIRED;
    }

    /** Review 140 (M1): as above, and RESEND once the stop pair went out: it goes out once more at the first check after the next connection, then IDLE. */
    static int state(boolean active, long startMs, int min, long stopMs, boolean stopSent, long now) {
        int st = state(active, startMs, min, stopMs, now);
        return st != IDLE && stopSent ? RESEND : st;
    }

    /** Review 140 (M3): a new capture may start (the button reads START): none runs, or the last one is only waiting for its stop to be repeated. */
    static boolean startable(int state) { return state == IDLE || state == RESEND; }

    /** Review 140 (M3): what a tap does, from the label he saw (true = 'Start') and the state now: BTN_START, BTN_STOP, or BTN_ENDED / BTN_RUNNING when the label is stale
     *  (the timer ended the capture, or one started elsewhere): only the label and the status line are refreshed; a 'Stop' tap never starts a capture. */
    static final int BTN_START = 1, BTN_STOP = 2, BTN_ENDED = 3, BTN_RUNNING = 4;
    static int buttonAction(boolean labelStart, int state) {
        boolean can = startable(state);
        if (labelStart) return can ? BTN_START : BTN_RUNNING;
        return can ? BTN_ENDED : BTN_STOP;
    }

    static long remainingMs(long startMs, int min, long stopMs, long now) { return Math.max(0L, endMs(startMs, min, stopMs) - now); }

    /** True when a raw / motion command of another path (81 START_RAW_DATA, 82 STOP_RAW_DATA, 106 TOGGLE_IMU_MODE) must not go out: a capture runs and the command is not its own. */
    static boolean holds(int cmd, String name, boolean running) {
        return running && (cmd == 81 || cmd == 82 || cmd == 106) && (name == null || !name.contains(LABEL));
    }

    /** OK, or why a start is refused: the day logger is off (review 140 M2), not connected, an ECG reading runs, a capture already runs, a pull runs (checked in that order). */
    static int startRefusal(boolean logger, boolean linked, boolean running, boolean reading, boolean pulling) {
        if (!logger) return LOGGER_OFF;
        if (!linked) return NOT_CONNECTED;
        if (reading) return READING;
        if (running) return ALREADY;
        if (pulling) return PULLING;
        return OK;
    }

    static String refusalText(int r) {
        switch (r) {
            case NOT_CONNECTED: return "The strap is not connected.";
            case READING: return "An ECG reading is running: try again after the reading.";
            case ALREADY: return "A raw motion capture is already running.";
            case PULLING: return "A pull is running: try again in a minute.";
            case NONE: return "No raw motion capture is running.";
            case LOGGER_OFF: return "Turn on the day logger first: the capture is timed by the strap link that stays open with the screen closed.";
            default: return "";
        }
    }

    /** The flash backlog words of the log lines: the newest condition report (event 29, decoded text with its time) and the newest data range (pointers in pages). */
    static String backlog(String ev29, long write, long read, long behind, long atMs) {
        String dr = behind >= 0L ? "data_range write=" + write + " read=" + read + " behind_pages=" + behind + (atMs > 0L ? " at " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.UK).format(new Date(atMs)) : "") : "data_range none";
        return "backlog: event29 " + (ev29 == null || ev29.isEmpty() ? "none" : ev29.replace('\n', ' ')) + " | " + dr;
    }

    /** CAPTURE_START / CAPTURE_STOP / CAPTURE_CLEANUP line. */
    static String line(String kind, String why, long startMs, int min, long now, String backlog) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm:ss", Locale.UK);
        // was: return kind + " why=" + why + " (start 81 [01] + 106 [01 01]; stop 106 [01 00] + 82 [01]) length=" + duration(min) + " min start=" + (startMs > 0L ? f.format(new Date(startMs)) : "-")      // 0.146.0 D1 (was)
        return kind + " why=" + why + " (start 81 [02][ms] rev 2, at most 600 s a send, re-sent every 590 s + 106 [01 01]; stop 106 [01 00] + 82 [01], its result checked) length=" + duration(min) + " min start=" + (startMs > 0L ? f.format(new Date(startMs)) : "-")      // 0.146.0 D1
                + " planned_end=" + (startMs > 0L ? f.format(new Date(endMs(startMs, min, 0L))) : "-") + " ran_min=" + (startMs > 0L ? Math.max(0L, now - startMs) / 60000L : 0L) + "; " + backlog;
    }

    /** The settings line. */
    static String statusText(boolean active, long startMs, int min, long stopMs, long now) { return statusText(active, startMs, min, stopMs, false, now); }

    static String statusText(boolean active, long startMs, int min, long stopMs, boolean stopSent, long now) {
        int st = state(active, startMs, min, stopMs, stopSent, now);
        if (st == RESEND) return "Stopped at " + new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(endMs(startMs, min, stopMs))) + "; the stop is sent once more at the next connection. A new capture may start.";
        if (st == IDLE) return "Off. Tap START: the strap sends its raw motion data for the length chosen, then the app stops it.";
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.UK);
        if (st == RUNNING) return "Running since " + f.format(new Date(startMs)) + ", " + duration(min) + " min: stops at " + f.format(new Date(endMs(startMs, min, stopMs))) + " (" + ((remainingMs(startMs, min, stopMs, now) + 59999L) / 60000L) + " min left).";
        return "Ended at " + f.format(new Date(endMs(startMs, min, stopMs))) + ": the stop goes out as soon as the strap is connected.";
    }

    // 0.146.0 D1 begin
    /** 0.146.0 (D1): one revision-2 send asks for at most REV2_MAX_MS (the app's clamp, as the reading's 81); while the capture runs it goes again every RESEND_EVERY_MS; each send
     *  asks for the time left + CHUNK_TAIL_MS, so the app's stop pair, not the strap's timer, ends the capture at its planned end. The stop's 82 reply is awaited STOP_VERIFY_MS. */
    static final int REV2_MAX_MS = 600000, RESEND_EVERY_MS = 590000, CHUNK_TAIL_MS = 30000, STOP_VERIFY_MS = 3000;

    /** The ms of the next revision-2 send for remainingMs of capture left: remaining + 30 s, within 1,000 .. 600,000. */
    static int chunkMs(long remainingMs) { long m = Math.max(0L, remainingMs) + CHUNK_TAIL_MS; return (int) Math.max(1000L, Math.min((long) REV2_MAX_MS, m)); }

    /** The 81 body: revision 2, the length in ms as u32 LE (600,000 = 02 C0 27 09 00). */
    static byte[] body81(int ms) { return new byte[] { 2, (byte) ms, (byte) (ms >>> 8), (byte) (ms >>> 16), (byte) (ms >>> 24) }; }

    /** True when one send cannot cover what is left (it must be sent again while the capture runs). */
    static boolean needsResend(long remainingMs) { return Math.max(0L, remainingMs) + CHUNK_TAIL_MS > REV2_MAX_MS; }

    /** When the next send goes after a reply: a re-send that found the timer still running (result 0, left ms < 590 s) goes again 1 s after that time (a re-send does not restart
     *  a running timer, CMDV 2); anything else (result 1, no reply, an odd value) waits the full 590 s. */
    static long nextResendMs(int result, long leftMs) { return result == 0 && leftMs > 0L && leftMs < RESEND_EVERY_MS ? leftMs + 1000L : RESEND_EVERY_MS; }

    /** The CAPTURE_STOP_VERIFY line: try 1 or 2, the 82 reply's result (-1 = none in 3 s), what happens next. */
    static String stopVerifyLine(int attempt, int result, boolean resend) {
        return "CAPTURE_STOP_VERIFY try=" + attempt + " result=" + result + (result == 1 ? " ok" : resend ? " not confirmed: STOP_RAW_DATA 82 [01] sent once more" : " not confirmed after the second 82 (the strap's timer ends it at the latest)");
    }
    // 0.146.0 D1 end
    // ------------------------------------------------------------------ preferences (per app copy)
    private static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static boolean active(Context c) { return p(c).getBoolean("active", false); }
    static long startMs(Context c) { return p(c).getLong("start_ms", 0L); }
    static int minutes(Context c) { return duration(p(c).getInt("dur_min", DEFAULT_MIN)); }
    static long stopMs(Context c) { return p(c).getLong("stop_ms", 0L); }
    static boolean stopSent(Context c) { return p(c).getBoolean("stop_sent", false); }
    static int state(Context c, long now) { return state(active(c), startMs(c), minutes(c), stopMs(c), stopSent(c), now); }
    static long remainingMs(Context c, long now) { return remainingMs(startMs(c), minutes(c), stopMs(c), now); }
    static boolean running(Context c, long now) { try { return state(c, now) == RUNNING; } catch (Throwable t) { return false; } }
    static int choice(Context c) { return duration(p(c).getInt("choice_min", DEFAULT_MIN)); }
    static void setChoice(Context c, int min) { p(c).edit().putInt("choice_min", duration(min)).apply(); }
    static void begin(Context c, long now, int min) { p(c).edit().putBoolean("active", true).putLong("start_ms", now).putInt("dur_min", duration(min)).putLong("stop_ms", 0L).putBoolean("stop_sent", false).commit(); }
    /** Review 140 (M1): the stop pair went out; the capture stays marked (RESEND) until it is repeated after the next connection. */
    static void stopSentNow(Context c, long now) { long s = stopMs(c); p(c).edit().putLong("stop_ms", s > 0L && s < now ? s : now).putBoolean("stop_sent", true).commit(); }
    /** The user's Stop with no link: the capture counts as ended now; the first check after the next connection sends the stop (CAPTURE_CLEANUP). */
    static void stopWhenLinked(Context c, long now) { p(c).edit().putLong("stop_ms", now).commit(); }
    static void clear(Context c) { p(c).edit().putBoolean("active", false).putLong("stop_ms", 0L).putBoolean("stop_sent", false).commit(); }
    static String statusText(Context c, long now) { return statusText(active(c), startMs(c), minutes(c), stopMs(c), stopSent(c), now); }
}
