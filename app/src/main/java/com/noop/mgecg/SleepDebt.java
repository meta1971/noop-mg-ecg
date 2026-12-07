package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): NEW (B122-R). THE sleep debt of the app (AUD-REC 10: Rest's week line summed the last 7 stored nights, the Fatigue ring weighted 7 calendar days).
//   Nights counted: those dated in the 7 days before today (a night's date = the local date of bed minus 12 h, so a bed after midnight belongs to the evening before; 'today'
//   = the local date of nowTs; the night that ended this morning is yesterday's), one per date (the longer if two), with a time asleep (the 0.121.0 asleep: the p60 rule),
//   and NOT flagged partial (TodayModel.NightStat.partial: the log starts or ends inside the night, so its total is short by an unknown amount).
//   Shortfall of a night = max(0, goal - asleep); a longer night does not cancel a short one. A date with no counted night is no information, not zero sleep. Naps are not credited.
//   totalH = the plain sum (Rest's THIS WEEK line); weightedH = the mean with recent nights counting more (0.85 a day of age, FatigueModel's part 1).

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

final class SleepDebt {
    private SleepDebt() {}

    static final int DAYS = 7;
    static final double DECAY_PER_DAY = 0.85;

    static final class Out {
        int nights;                                    // nights counted
        int skippedPartial;                            // nights in the window left out as partial
        double totalH;                                 // plain sum of the shortfalls, hours
        double weightedH = Double.NaN;                 // recency-weighted mean shortfall a night, hours (NaN with no night)
        final List<TodayModel.NightStat> used = new ArrayList<TodayModel.NightStat>();
    }

    /** Local day number (days since 1970-01-01 on the local clock) of unix second t. */
    static long localDay(long t, TimeZone tz) { return Math.floorDiv(t + tz.getOffset(t * 1000L) / 1000L, 86400L); }

    /** The night's date: the local day of bed minus 12 hours. */
    static long nightDay(long bed, TimeZone tz) { return localDay(bed - 12 * 3600L, tz); }

    /** nights in any order; goalH the sleep goal; nowTs unix seconds 'now' (the newest record); tz the local zone. Pure. */
    static Out of(List<TodayModel.NightStat> nights, double goalH, long nowTs, TimeZone tz) {
        Out o = new Out();
        if (nights == null) return o;
        long today = localDay(nowTs, tz);
        java.util.TreeMap<Long, TodayModel.NightStat> best = new java.util.TreeMap<Long, TodayModel.NightStat>();
        for (TodayModel.NightStat s : nights) {
            if (s == null || Double.isNaN(s.tstH) || s.bed > nowTs) continue;
            long d = nightDay(s.bed, tz);
            if (d < today - DAYS || d > today - 1) continue;
            if (s.partial) { o.skippedPartial++; continue; }
            TodayModel.NightStat b = best.get(d);
            if (b == null || s.tstH > b.tstH) best.put(d, s);
        }
        double sw = 0, ss = 0;
        for (TodayModel.NightStat s : best.values()) {
            double sf = Math.max(0.0, goalH - s.tstH), w = Math.pow(DECAY_PER_DAY, Math.max(0.0, (nowTs - s.bed) / 86400.0));
            o.totalH += sf; sw += w; ss += w * sf; o.nights++; o.used.add(s);
        }
        if (sw > 0) o.weightedH = ss / sw;
        return o;
    }

    static Out of(List<TodayModel.NightStat> nights, double goalH, long nowTs) { return of(nights, goalH, nowTs, TimeZone.getDefault()); }
}
