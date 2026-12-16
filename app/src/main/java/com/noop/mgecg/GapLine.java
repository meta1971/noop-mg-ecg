package com.noop.mgecg;

// FILE VERSION 0.142.0 (16 Dec 2026): NEW (GAPLINE). One plain line under the 24-hour heart-rate chart: how many hours of the last 24 have a stored heart rate, and each stretch of 30 minutes or more
//   with little or none (from / to / length, roughly: the bins are 15 minutes). Reads the bin counts HeartGraph.load already makes (seconds with a heart rate in each bin, live seconds included), so it costs no query. The reason of a gap is NOT
//   stored anywhere, so none is claimed: the line names the usual causes only (strap off, out of range, not yet fetched from the strap). PURE JAVA (no Android). Display only: nothing is stored, sent or exported.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class GapLine {
    private GapLine() {}

    /** A bin with fewer than this share of its seconds holding a heart rate counts as empty (choice, not fitted: 45 of 900 s). */
    static final double EMPTY_BELOW = 0.05;
    /** A gap is this many empty bins in a row (2 x 15 min = 30 min on the 96-bin chart). */
    static final int MIN_BINS = 2;
    /** At most this many gaps are written out (the newest); the older ones are counted. */
    static final int MAX_SHOWN = 4;

    /** The gaps as {from, to} unix seconds (to = the end of the last empty bin), oldest first. cnt[b] = seconds with a heart rate in bin b of nb equal bins of [t0, t1). */
    static List<long[]> gaps(long t0, long t1, int nb, int[] cnt) {
        List<long[]> out = new ArrayList<>();
        if (cnt == null || nb <= 0 || cnt.length < nb || t1 <= t0) return out;
        double binS = (t1 - t0) / (double) nb, floor = binS * EMPTY_BELOW;
        int b = 0;
        while (b < nb) {
            if (cnt[b] >= floor) { b++; continue; }
            int e = b; while (e < nb && cnt[e] < floor) e++;
            if (e - b >= MIN_BINS) out.add(new long[] { t0 + (long) (b * (long) (t1 - t0) / nb), e >= nb ? t1 : t0 + (long) (e * (long) (t1 - t0) / nb) });
            b = e;
        }
        return out;
    }

    /** Hours with a heart rate: the bins' seconds over 3600. */
    static double storedHours(int nb, int[] cnt) {
        if (cnt == null) return 0.0;
        long s = 0L; for (int b = 0; b < nb && b < cnt.length; b++) s += Math.max(0, cnt[b]);
        return s / 3600.0;
    }

    static String lengthWords(long sec) {
        long m = Math.round(sec / 60.0);
        if (m < 60L) return m + " min";
        long h = m / 60L, r = m % 60L;
        return r == 0L ? h + " h" : h + " h " + r + " min";
    }

    /** The line, "" when there is nothing to say: no usable bins, or no heart rate at all (HeartGraph.load answers an unreadable database with empty bins too, so "none stored" is not claimed).
     *  Gaps are found on whole bins, so their times are good to about one bin (15 min) at each end and the line says "roughly". A gap that starts at the window's start is written "before" (it can be only that no earlier data exists); a gap that runs to now is written "since". Only the newest MAX_SHOWN gaps are written. tz = the phone's zone (a parameter so the test is the same everywhere). */
    static String text(long t0, long t1, int nb, int[] cnt, TimeZone tz) {
        if (cnt == null || nb <= 0 || cnt.length < nb || t1 <= t0) return "";
        double hrs = storedHours(nb, cnt), span = (t1 - t0) / 3600.0;
        if (hrs <= 0.0) return "";
        String head = String.format(Locale.UK, "Heart rate stored for %.1f h of the last %.0f h.", hrs, span);
        List<long[]> g = gaps(t0, t1, nb, cnt);
        if (g.isEmpty()) return head + " No two empty 15-minute steps in a row.";
        if (g.size() == 1 && g.get(0)[0] == t0 && g.get(0)[1] == t1) return String.format(Locale.UK, "Almost no heart rate stored in the last %.0f h (%.1f h in all).", span, hrs);
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.UK); f.setTimeZone(tz);
        StringBuilder b = new StringBuilder(head);
        long[] lead = g.get(0)[0] == t0 ? g.remove(0) : null;
        if (lead != null) b.append(" Little or none stored before about ").append(f.format(new Date(lead[1] * 1000L))).append('.');
        if (!g.isEmpty()) {
            b.append(" Little or none stored, roughly ");
            int from = Math.max(0, g.size() - MAX_SHOWN);
            if (from > 0) b.append(from).append(from == 1 ? " earlier gap, then " : " earlier gaps, then ");
            for (int i = from; i < g.size(); i++) {
                long[] x = g.get(i);
                if (i > from) b.append(", ");
                if (x[1] == t1) b.append("since ").append(f.format(new Date(x[0] * 1000L)));
                else b.append(f.format(new Date(x[0] * 1000L))).append('\u2013').append(f.format(new Date(x[1] * 1000L)));
                b.append(" (about ").append(lengthWords(x[1] - x[0])).append(')');
            }
            b.append('.');
        }
        b.append(" Usual causes: strap off, out of range, not yet fetched from the strap, or no earlier data.");
        return b.toString();
    }
}
