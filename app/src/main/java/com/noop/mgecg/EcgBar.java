package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) a rhythm word that gives no answer says so.
// FILE VERSION 0.131.0 (11 Dec 2026): NEW. The pure rules of the ECG bar: the slim bar under the page title on every screen of the main app after a reading ends
// ("ECG 18:32 · report being made…", then "ECG 18:32 · 66 bpm · Regular"), one tap opens the Readings page at that reading (ReadingsActivity, extra EXTRA_LAND_MS).
// Display only: nothing here reads or writes a file, a preference or the strap. The reading's end time is NewLookActivity.lastReadingEndMs (in memory, as before).

import java.util.Locale;
import java.util.TimeZone;

final class EcgBar {
    private EcgBar() {}

    /** Intent extras of ReadingsActivity: the end (ms) and the start (ms, 0 = unknown) of the reading to land on. */
    static final String EXTRA_LAND_MS = "land_ms", EXTRA_LAND_START_MS = "land_start_ms";
    static final int NONE = 0, PENDING = 1, READY = 2;
    /** Start unknown: a report is 'made' once the newest report starts this close to (or after) lastEnd; the rule HealthActivity's 'Preparing your report' row has always used. */
    static final long MATCH_BEFORE_MS = 300000L;
    /** Start known: a report belongs to the reading when it starts at or after (reading start - this). A reading lasts at least 150 s, so the report of the one before can not start this late. */
    static final long START_TOL_MS = 120000L;
    /** A start further than this before the end is not this reading's start (a stale stamp from an earlier reading): the end rule applies. The end is stamped when the page is LEFT, so a reading plus time on the result page can be long: 2 h. */
    static final long START_MAX_AGE_MS = 2 * 3600000L;
    /** The bar waits this long for a report (as 'Preparing your report' did), then goes: no report came, there is nothing to open. */
    static final long WAIT_MS = 6 * 60000L;
    /** A ready bar stays this long, then goes by itself. */
    static final long KEEP_MS = 24 * 3600000L;

    /** The earliest report start (ms) that counts as this reading's report. lastStartMs: when the reading began (0 = not known). Pure. */
    static long matchFrom(long lastEndMs, long lastStartMs) {
        return startKnown(lastEndMs, lastStartMs) ? lastStartMs - START_TOL_MS : lastEndMs - MATCH_BEFORE_MS;
    }

    /** The time the bar and the pending row show: the reading's start when known (the listed report carries its start too), else its end. */
    static long shownMs(long lastEndMs, long lastStartMs) { return startKnown(lastEndMs, lastStartMs) ? lastStartMs : lastEndMs; }

    /** The start is used only when it is set, not after the end, and within 2 h of it. */
    static boolean startKnown(long lastEndMs, long lastStartMs) { return lastStartMs > 0L && lastStartMs <= lastEndMs && lastEndMs - lastStartMs <= START_MAX_AGE_MS; }

    /**
     * NONE / PENDING / READY. lastEndMs: when the last reading ended (0 = none ran in this process); lastStartMs: when it began (0 = not known); dismissedFor: the lastEndMs the cross was tapped for
     * (0 = none); newestReadingMs: start of the newest saved report (0 = no reports). Pure.
     */
    static int state(long lastEndMs, long lastStartMs, long dismissedFor, long nowMs, long newestReadingMs) {
        if (lastEndMs <= 0L || lastEndMs == dismissedFor) return NONE;
        long age = nowMs - lastEndMs;
        if (age < 0L || age > KEEP_MS) return NONE;
        if (newestReadingMs > 0L && newestReadingMs >= matchFrom(lastEndMs, lastStartMs)) return READY;
        return age < WAIT_MS ? PENDING : NONE;
    }

    /** "ECG 18:32 · report being made…" or "ECG 18:32 · 66 bpm · Regular" (parts that are missing are left out). whenMs: the time shown (EcgBar.shownMs while pending, the report's start once listed). */
    static String text(int state, long whenMs, String hr, String rhythm, TimeZone tz) {
        StringBuilder b = new StringBuilder("ECG ").append(clock(whenMs, tz));
        if (state == PENDING) return b.append(" · report being made…").toString();
        if (hr != null && !"-".equals(hr) && !hr.trim().isEmpty()) b.append(" · ").append(hr.trim()).append(" bpm");
        // was: if (rhythm != null && !"-".equals(rhythm) && !rhythm.trim().isEmpty()) b.append(" · ").append(rhythm.trim());      // 0.151.0 SAFELINE (was)
        if (rhythm != null && !"-".equals(rhythm) && !rhythm.trim().isEmpty()) b.append(" · ").append(SafeWords151.row(rhythm.trim()));      // 0.151.0 SAFELINE
        return b.toString();
    }

    static String clock(long ms, TimeZone tz) {
        java.util.GregorianCalendar c = new java.util.GregorianCalendar(tz == null ? TimeZone.getDefault() : tz);
        c.setTimeInMillis(ms);
        return String.format(Locale.UK, "%02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
    }

    /** ReadingsActivity: the saved reading to land on = the newest one whose start is at or after matchFrom(landMs, landStartMs); -1 when none (the report is not made yet). Pure. */
    static int landIndex(long[] itemTsSeconds, long landMs, long landStartMs) {
        if (landMs <= 0L) return -1;
        int best = -1; long bestTs = Long.MIN_VALUE; long from = matchFrom(landMs, landStartMs);
        for (int i = 0; i < itemTsSeconds.length; i++) {
            long ms = itemTsSeconds[i] * 1000L;
            if (ms >= from && ms > bestTs) { best = i; bestTs = ms; }
        }
        return best;
    }

    /** ReadingsActivity: a 'report being made' row is shown (and the list re-read every 10 s) while no report matches and the reading ended less than WAIT_MS ago. Pure. */
    static boolean pendingRow(long landMs, long nowMs, int landIdx) {
        return landMs > 0L && landIdx < 0 && nowMs - landMs >= 0L && nowMs - landMs < WAIT_MS;
    }
}
