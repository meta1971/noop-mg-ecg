package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) NEW. The pure rules and words of 'Record my movements' (BodyRec, BodyRecRow): lengths, the 23:00 end, who records, what is missing. No Android; tested off the phone.

import java.util.Calendar;
import java.util.Map;
import java.util.TimeZone;

final class BodyRecRule {
    private BodyRecRule() { }

    static final int[] LENGTHS = { 30, 60, 120 };
    static final String[] LENGTH_WORDS = { "30 minutes", "1 hour", "2 hours" };
    /** A recording shorter than this is not started (just before 23:00). */
    static final long SHORTEST_MS = 5L * 60000L;
    /** A copy that has not answered by then does not answer. */
    static final long ANSWER_MS = 8000L;
    /** Used the first time, when nothing is remembered: the three straps; the belt is his choice. */
    static final String FIRST = "ABC";
    static final String ORDER = "ABCH";

    /** 23:00 of the day of now. */
    static long evening(long now, TimeZone z) { Calendar c = Calendar.getInstance(z); c.setTimeInMillis(now); c.set(Calendar.HOUR_OF_DAY, BodyLinkRule.NIGHT_FROM); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }
    /** The end of a recording of min minutes started now: never past 23:00. */
    static long until(long now, int min, TimeZone z) { return Math.min(now + min * 60000L, evening(now, z)); }
    /** The capture length (30 / 60 / 120) that reaches the end; it is stopped before its own end when it is longer. */
    static int length(long leftMs) { for (int m : LENGTHS) if (leftMs <= m * 60000L) return m; return LENGTHS[LENGTHS.length - 1]; }

    static String clean(String w) { StringBuilder b = new StringBuilder(); if (w != null) for (int i = 0; i < ORDER.length(); i++) if (w.indexOf(ORDER.charAt(i)) >= 0) b.append(ORDER.charAt(i)); return b.toString(); }
    static String minus(String a, String b) { StringBuilder o = new StringBuilder(); for (int i = 0; i < a.length(); i++) if (b.indexOf(a.charAt(i)) < 0) o.append(a.charAt(i)); return o.toString(); }
    /** What is ticked at first: what he wore last, corrected by what the copies say now: "worn" ticked, "off" (not connected) not; "" / "on" (connected, no heart rate) leaves it. The belt: only when it is on now. */
    static String preselect(String last, Map<String, String> now, boolean beltOn) {
        StringBuilder b = new StringBuilder(); String w = clean(last == null || last.isEmpty() ? FIRST : last);
        for (String l : new String[] { "A", "B", "C" }) { String s = now.get(l); if ("worn".equals(s) || !"off".equals(s) && w.contains(l)) b.append(l); }
        return beltOn ? b + "H" : b.toString();
    }

    /** One device's answer. state: "" asked, "recording", "paused" (a reading runs), "silent" (runs, no data now), "wait" (starting), "no_strap", "refused", "stopped", "none" (no answer), "ready" (belt: looking). */
    static final class Dev { String state = "", why = ""; long askedMs; Dev() { } Dev(String s, String w, long a) { state = s; why = w; askedMs = a; } }

    static boolean runs(String s) { return "recording".equals(s) || "paused".equals(s) || "silent".equals(s) || "wait".equals(s); }
    static String shown(Dev d, long now) { return d == null ? "none" : d.state.isEmpty() ? now - d.askedMs >= ANSWER_MS || now < d.askedMs ? "none" : "" : d.state; }
    /** Can (and need) this one be started again? */
    static boolean failed(String s) { return "none".equals(s) || "no_strap".equals(s) || "refused".equals(s) || "stopped".equals(s); }
    /** The first device that needs him, "" = none. */
    static String retry(String wear, Map<String, Dev> d, long now) { for (int i = 0; i < wear.length(); i++) { String l = wear.substring(i, i + 1); if (failed(shown(d.get(l), now))) return l; } return ""; }

    static String name(String l) { return "H".equals(l) ? "the belt" : l; }
    static String names(String w) {
        StringBuilder b = new StringBuilder(); int n = w.length();
        for (int i = 0; i < n; i++) b.append(i == 0 ? "" : i == n - 1 ? " and " : ", ").append(name(w.substring(i, i + 1)));
        return b.toString();
    }
    static String left(long ms) { long m = (Math.max(0L, ms) + 59999L) / 60000L; return m < 60L ? m + " min left" : m / 60L + " h" + (m % 60L == 0L ? "" : " " + m % 60L + " min") + " left"; }

    /** The row's words while a recording is on: who records and how long, then each one that does not, once. */
    static String text(String wear, Map<String, Dev> d, long now, long until) {
        StringBuilder on = new StringBuilder(), more = new StringBuilder(); boolean asked = false;
        for (int i = 0; i < wear.length(); i++) {
            String l = wear.substring(i, i + 1), s = shown(d.get(l), now); Dev x = d.get(l); String w = x == null ? "" : x.why, n = "H".equals(l) ? "The belt" : l;
            if (runs(s)) on.append(l);
            if (s.isEmpty() || "wait".equals(s)) asked = true;
            if ("none".equals(s)) more.append('\n').append(n).append(" does not answer.");
            else if ("silent".equals(s)) more.append('\n').append(n).append(" sends nothing just now. It goes on when it is back in reach.");
            else if ("paused".equals(s)) more.append('\n').append(n).append(" waits for the ECG reading, then goes on.");
            else if ("ready".equals(s)) more.append('\n').append("Looking for the belt. Put it on, wet the pads.");
            else if (failed(s)) more.append('\n').append(n).append(": ").append(w.isEmpty() ? "does not record." : w);
        }
        String head = on.length() > 0 ? "Recording: " + names(on.toString()) + ", " + left(until - now) : asked ? "Starting" : "Nothing records";
        return head + more;
    }

    static final String NAME = "Record my movements", IDLE = "It runs with the phone in your pocket and the screen off";
    static final String W_NEAR = "Too close to 23:00: the night's own measurements come first. Start it tomorrow.";
    static final String W_REC = "A recording of your movements has started here. The live body can be opened again: it uses that recording.";
    static final String W_OVER = "Finished.", W_BY_HAND = "Stopped.", W_ELSE = "The capture was stopped.";
    static final String W_NOT_HERE = "this copy of the app is not on the phone.";
    /** Measured on his straps, 22 and 23 Dec: battery 0.4 to 0.7 % an hour as usual, 0.6 to 1.4 % while it captures; 6 to 7 MB handed over in 5 to 7 minutes. */
    static final String COST = "Each strap uses up to about 1 % more battery an hour. Afterwards it hands its data over, 5 to 10 minutes for 2 hours. The phone keeps about 20 MB a strap for 2 hours.";
    static final String RULES = "An ECG reading comes first: the recording waits and goes on after it.";
}
