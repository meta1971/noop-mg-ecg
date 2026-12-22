package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (E) NEW. MORNING FEEL RATING: one optional tap 'How do you feel? 1-5' on the Today page in the morning (04:00-12:00 local), at most once a morning, and
//   'Not now' hides it until the next morning (never a notification, never asked again the same morning). Stored as a row of the existing daylog events table (kind 'feel', text '1'..'5'),
//   as the 'marker' rows are: no schema change. Shown in Trends beside recovery (a dot row per morning with that night's recovery), exported as mg_feel.csv in the summary exports
//   (24 h / all, by their own period). It is your own rating, not a measurement: it scores nothing and changes no other value. The pure parts (due, parse, csv, the Trends lines) are tested
//   off the phone; save / dismiss / rows touch the phone's database and prefs only.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class MorningFeel {
    private MorningFeel() {}

    static final String KIND = "feel", PREFS = "morningfeel";
    static final int FROM_H = 4, TO_H = 12, MIN = 1, MAX = 5;
    static final String QUESTION = "How do you feel this morning?", HINT = "1 = poorly, 5 = very well. Optional, once a morning; Trends shows it beside your recovery.";
    static final String[] WORDS = { "", "poorly", "not great", "okay", "good", "very well" };

    /** The start (ms) of the local day that holds t, the day starting at FROM_H (a tap at 02:00 belongs to the day before). */
    static long dayStart(long tMs, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz); c.setTimeInMillis(tMs);
        if (c.get(Calendar.HOUR_OF_DAY) < FROM_H) c.add(Calendar.DAY_OF_MONTH, -1);
        c.set(Calendar.HOUR_OF_DAY, FROM_H); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
    /** Ask now? Only in the morning window, when this morning has no rating yet and was not dismissed. lastFeelMs / dismissedMs: 0 = never. */
    static boolean due(long nowMs, long lastFeelMs, long dismissedMs, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz); c.setTimeInMillis(nowMs); int h = c.get(Calendar.HOUR_OF_DAY);
        if (h < FROM_H || h >= TO_H) return false;
        long d0 = dayStart(nowMs, tz);
        return lastFeelMs < d0 && dismissedMs < d0;
    }
    /** '1'..'5' -> 1..5, anything else 0. */
    static int parse(String s) { try { int v = Integer.parseInt(s == null ? "" : s.trim()); return v >= MIN && v <= MAX ? v : 0; } catch (NumberFormatException e) { return 0; } }
    /** The dots of a rating: filled for the score, open for the rest ('3' -> three filled, two open). */
    static String dots(int v) { StringBuilder b = new StringBuilder(); for (int i = 1; i <= MAX; i++) b.append(i <= v ? '\u25CF' : '\u25CB'); return b.toString(); }

    /** mg_feel.csv: unix_ms, local time, the rating; rows at or after sinceSec (0 = all). The newest rating of a morning counts; earlier ones of the same morning are kept as rows too. */
    static String csv(long[] ms, int[] v, long sinceSec, TimeZone tz) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US); f.setTimeZone(tz);
        StringBuilder b = new StringBuilder("unix_ms,local_time,feel_1_to_5\n");
        for (int i = 0; i < Math.min(ms.length, v.length); i++) if (ms[i] / 1000L >= sinceSec && v[i] >= MIN) b.append(ms[i]).append(',').append(f.format(new Date(ms[i]))).append(',').append(v[i]).append('\n');
        return b.toString();
    }

    /** Trends lines, newest first, one per rated morning (at most maxRows): 'Mon 22 Dec  ●●●○○ okay  ·  recovery 55'. Recovery = the night point whose time lies in the 20 hours before
     *  the tap (or 2 h after it), nearest; '-' when none. recTs = unix s of the recovery points (TrendSeries 'Recovery'), recV their values. Empty when no rating. */
    static List<String> trendLines(long[] ms, int[] v, long[] recTs, double[] recV, TimeZone tz, int maxRows) {
        List<String> out = new ArrayList<>(); SimpleDateFormat f = new SimpleDateFormat("EEE d MMM", Locale.UK); f.setTimeZone(tz);
        long lastDay = Long.MIN_VALUE;
        for (int i = Math.min(ms.length, v.length) - 1; i >= 0 && out.size() < maxRows; i--) {
            if (v[i] < MIN) continue;
            long d0 = dayStart(ms[i], tz); if (d0 == lastDay) continue; lastDay = d0;      // the newest rating of each morning
            long t = ms[i] / 1000L; double rec = Double.NaN; long best = Long.MAX_VALUE;
            if (recTs != null && recV != null) for (int k = 0; k < Math.min(recTs.length, recV.length); k++) { long dt = t - recTs[k]; if (dt >= -2 * 3600L && dt <= 20 * 3600L && Math.abs(dt) < best && !Double.isNaN(recV[k])) { best = Math.abs(dt); rec = recV[k]; } }
            out.add(f.format(new Date(ms[i])) + "  " + dots(v[i]) + " " + WORDS[v[i]] + "  \u00b7  recovery " + (Double.isNaN(rec) ? "-" : String.valueOf(Math.round(rec))));
        }
        return out;
    }

    // ---------------------------------------------------------------- phone side (database and prefs; never on a strap)
    /** Saves a rating: one events row (kind 'feel', text '1'..'5') on the daylog-bg thread, the time taken now. */
    static void save(android.content.Context c, int v) { if (v < MIN || v > MAX) return; DayLog.addEventAsync(c, KIND, String.valueOf(v)); c.getApplicationContext().getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putLong("lastMs", System.currentTimeMillis()).apply(); }
    /** The newest rating's time as noted in prefs (no database read: safe on the main thread). */
    static long lastNotedMs(android.content.Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getLong("lastMs", 0L); }
    /** 'Not now': hides the question until the next morning. */
    static void dismiss(android.content.Context c) { c.getApplicationContext().getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putLong("dismissedMs", System.currentTimeMillis()).apply(); }
    static long dismissedMs(android.content.Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getLong("dismissedMs", 0L); }
    /** The ratings since sinceMs, oldest first: {ms[], v[]} (read only). Never throws. */
    static Object[] rows(android.content.Context c, long sinceMs) {
        List<long[]> r = new ArrayList<>();
        try {
            android.database.Cursor q = DayLog.db(c).rawQuery("SELECT ms, text FROM events WHERE kind = 'feel' AND ms >= ? ORDER BY ms", new String[] { String.valueOf(sinceMs) });
            try { while (q.moveToNext()) { int v = parse(q.getString(1)); if (v > 0) r.add(new long[] { q.getLong(0), v }); } } finally { q.close(); }
        } catch (Throwable ignored) { }
        long[] ms = new long[r.size()]; int[] v = new int[r.size()]; for (int i = 0; i < ms.length; i++) { ms[i] = r.get(i)[0]; v[i] = (int) r.get(i)[1]; }
        return new Object[] { ms, v };
    }
    /** The newest rating's time (ms), 0 = none. */
    static long lastMs(android.content.Context c) { Object[] r = rows(c, System.currentTimeMillis() - 2L * 86400000L); long[] ms = (long[]) r[0]; return ms.length == 0 ? 0L : ms[ms.length - 1]; }
}
