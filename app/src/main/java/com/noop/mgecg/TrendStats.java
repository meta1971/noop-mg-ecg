package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N1, AUD-TRENDS F8) windows of whole local days: analyse(..., night) keeps the values of the last winDays days ending with the newest
// value's day (windowStart: a night's day is the evening it began, noon to noon; a reading's the calendar day), so '7 days' holds 7 nights (it held 8 on 49-100 % of days:
// the window was closed at both ends); trailing(..., night) groups the same local days (it grouped UTC days).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) the usual is UsualRule (one rule for every screen): usual(..., dec) judges inside / outside at the printed precision; analyse()
//   ('what changed') now judges the recent median against the same band (25th-75th percentile of the 30 days before the recent days; status 1 outside, 2 clearly outside =
//   more than one band width; z = band widths beyond the edge, 0 inside; spread = the band width) instead of median +- 1.4826 MAD of 60 days. baseDays is no longer used there.
//   Three tiers (UsualRule): status +-1 = 'a little' (shown, not counted), +-2 = 'clearly' (counted by what changed); Usual.clear for night cards.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) Usual carries Baseline's usual for the ECG cards (ofBand): p10 and p90 (the band "your usual" means: the middle 80 % of comparable earlier
// readings), p25 to p75 (the middle half, drawn darker), the side and clear from Baseline.judge (outside by more than the reading's own error), how many readings and from which time of day.
// FILE VERSION 0.108.0 (2 Dec 2026): usual(): YOUR usual as the owner defined it for the Trends cards: the middle half (25th to 75th percentile) of your own values in the 30 days before the newest one, with its median, the newest value and the change from that median. pct() (linear between ranks). Display only; analyse() unchanged.
// FILE VERSION 0.101.0 (29 Nov 2026): trailing(day, v, n, span): the mean over the last span calendar days, one point per day with readings (the 7-day average line of the detail chart). Pure Java.
// FILE VERSION 0.49.0 (9 Nov 2026): the engine of the Trends screen. Every number is judged against THIS person's own usual (robust median and spread of their own earlier values), never against a population or another device:
// different devices give different absolute results for the same night or reading, but each follows a trend that can be analysed. Pure Java (no Android classes), so it can be tested off the phone.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class TrendStats {
    private TrendStats() {}

    /** Result of one series. NaN where a figure does not exist (too few points). */
    static final class Result {
        int n;                         // finite points in the display window
        int nBase;                     // points behind the personal usual
        double base = Double.NaN;      // the usual: median of the person's earlier values
        double spread = Double.NaN;    // the usual spread: 1.4826 x median absolute deviation, floored
        double lo = Double.NaN, hi = Double.NaN;   // usual range = base -/+ spread
        double last = Double.NaN;      // the newest value
        double lastDay = Double.NaN;   // its time (days)
        double recent = Double.NaN;    // median of the values of the last RECENT_DAYS days (the newest value when none)
        double delta = Double.NaN;     // recent - base
        double z = Double.NaN;         // delta / spread
        int status = 0;                // -2 well below, -1 below, 0 within the usual, 1 above, 2 well above
        double slopePerWeek = Double.NaN;   // Theil-Sen slope over the display window, per 7 days
        double p = Double.NaN;         // two-sided p of the Mann-Kendall trend test
        int trend = 0;                 // -1 falling, 0 steady, 1 rising (needs 6 or more points, p under 0.10 and a slope worth saying)
        double min = Double.NaN, max = Double.NaN;   // lowest and highest value in the window
        boolean enough;                // a usual could be made (5 or more earlier values)
    }

    static final double RECENT_DAYS = 3.0;
    static final int MIN_BASE = 5;

    static double median(double[] a, int n) {
        if (n == 0) return Double.NaN; double[] b = Arrays.copyOf(a, n); Arrays.sort(b); return n % 2 == 1 ? b[n / 2] : 0.5 * (b[n / 2 - 1] + b[n / 2]);
    }

    /** Standard normal cumulative distribution (Abramowitz and Stegun 7.1.26). */
    static double phi(double x) {
        double t = 1.0 / (1.0 + 0.2316419 * Math.abs(x)), d = 0.3989423 * Math.exp(-x * x / 2.0);
        double p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274))));
        return x > 0 ? 1.0 - p : p;
    }

    /**
     * @param day       time of each value in days (any origin), ascending
     * @param v         the values (NaN allowed)
     * @param winDays   the display window: the last winDays days before the newest value
     * @param baseDays  how far back the personal usual may reach (before the recent days)
     * @param minSpread the smallest spread worth believing (the unit of the metric), so a very steady person does not get a hairline band
     * @param slopeUnit the smallest slope per week worth calling a trend
     */
    static Result analyse(double[] day, double[] v, double winDays, double baseDays, double minSpread, double slopeUnit) { return analyse(day, v, winDays, baseDays, minSpread, slopeUnit, true); }

    /** 0.122.0 (F8): night = the values are nights (day = bed time, unix days), else readings: the display window is the last winDays whole local days (windowStart). */
    static Result analyse(double[] day, double[] v, double winDays, double baseDays, double minSpread, double slopeUnit, boolean night) {
        Result r = new Result(); int N = day.length; if (N == 0) return r;
        int last = -1; for (int i = N - 1; i >= 0; i--) if (!Double.isNaN(v[i])) { last = i; break; }
        if (last < 0) return r;
        double tEnd = day[last]; r.last = v[last]; r.lastDay = tEnd;
        // display window
        List<Integer> win = new ArrayList<>();
        double w0 = windowStart(tEnd, winDays, night);                      // 0.122.0 (F8): was day >= tEnd - winDays (winDays + 1 nights)
        for (int i = 0; i <= last; i++) if (!Double.isNaN(v[i]) && day[i] >= w0) win.add(i);
        r.n = win.size();
        if (r.n > 0) { r.min = 1e300; r.max = -1e300; for (int i : win) { r.min = Math.min(r.min, v[i]); r.max = Math.max(r.max, v[i]); } }
        // recent values and the personal usual (earlier values only, so a new shift is not absorbed into the usual)
        double[] rec = new double[N]; int nr = 0; double[] base = new double[N]; int nb = 0;
        for (int i = 0; i <= last; i++) {
            if (Double.isNaN(v[i])) continue;
            if (day[i] > tEnd - RECENT_DAYS) rec[nr++] = v[i];
            else if (day[i] >= tEnd - RECENT_DAYS - USUAL_DAYS) base[nb++] = v[i];      // 0.122.0: the one usual's 30 days (was baseDays, 60)
        }
        r.recent = nr > 0 ? median(rec, nr) : r.last; r.nBase = nb;
        UsualRule.Band ub = UsualRule.ofValues(base, nb);                                    // 0.122.0: the one usual (UsualRule)
        if (ub.enough) {
            r.enough = true; r.base = ub.med; r.lo = ub.p25; r.hi = ub.p75; r.spread = ub.width(minSpread);
            r.delta = r.recent - r.base; r.z = UsualRule.over(r.recent, ub, minSpread);
            r.status = UsualRule.level(r.recent, ub, -1, minSpread);
        }
        // trend over the display window: Theil-Sen slope and the Mann-Kendall test
        if (r.n >= 6 && day[win.get(win.size() - 1)] - day[win.get(0)] >= winDays / 3.0) {
            int m = win.size(); double[] sl = new double[m * (m - 1) / 2]; int k = 0; long S = 0;
            for (int a = 0; a < m; a++) for (int b = a + 1; b < m; b++) {
                double dt = day[win.get(b)] - day[win.get(a)], dv = v[win.get(b)] - v[win.get(a)];
                if (dt > 0) { sl[k++] = dv / dt; S += dv > 0 ? 1 : dv < 0 ? -1 : 0; }
            }
            if (k > 0) {
                r.slopePerWeek = 7.0 * median(sl, k);
                double var = m * (m - 1.0) * (2.0 * m + 5.0) / 18.0, z = S == 0 ? 0.0 : (S > 0 ? (S - 1.0) : (S + 1.0)) / Math.sqrt(var);
                r.p = 2.0 * (1.0 - phi(Math.abs(z)));
                if (r.p < 0.10 && Math.abs(r.slopePerWeek) >= slopeUnit) r.trend = r.slopePerWeek > 0 ? 1 : -1;
            }
        }
        return r;
    }

    /** 0.122.0 (F8): the local day of a time (unix days) in the phone's time zone: for a night the evening it belongs to (noon to noon, so a bed after midnight belongs
     *  to the evening before, as YOUR LAST SEVEN slots it), for a reading its calendar day. */
    static long localDay(double day, boolean night) {
        long ms = Math.round(day * 86400000.0);
        return Math.floorDiv(ms + java.util.TimeZone.getDefault().getOffset(ms) - (night ? 12L * 3600000L : 0L), 86400000L);
    }

    /** 0.122.0 (F8): the start (unix days) of the last winDays whole local days ending with the day of tEnd: local noon (nights) or midnight (readings) of the first of them. */
    static double windowStart(double tEnd, double winDays, boolean night) {
        long d0 = localDay(tEnd, night) - Math.max(1L, Math.round(winDays)) + 1L;
        long ms = d0 * 86400000L + (night ? 12L * 3600000L : 0L);
        ms -= java.util.TimeZone.getDefault().getOffset(ms - 43200000L);       // the zone's offset half a day earlier: right on both sides of a clock change (01:00-02:00)
        return ms / 86400000.0;
    }

    // ------------------------------------------------------------------ 0.108.0: the usual of the Trends cards
    static final double USUAL_DAYS = 30.0;
    static final int USUAL_MIN = 5;

    /** The middle half of your own earlier values (the shaded band), its median, the newest value and how far it sits from that median. NaN where a figure does not exist. */
    static final class Usual {
        int n;                                  // earlier values behind the band
        double p25 = Double.NaN, med = Double.NaN, p75 = Double.NaN;
        double last = Double.NaN, lastDay = Double.NaN, delta = Double.NaN;      // newest value, its time (days), newest minus the median
        int side;                               // -1 below the band, 0 inside it, 1 above it
        boolean enough;                         // USUAL_MIN or more earlier values
        // 0.117.0 (B1): ECG cards on Baseline's usual (baseline = true): the band is p10 to p90, side and clear from Baseline.judge
        boolean baseline, clear, newMethod;
        double p10 = Double.NaN, p90 = Double.NaN, windowDays = Double.NaN;
        int bucket = -1, need = 8;
    }

    /** 0.117.0 (B1): an ECG card's usual from Baseline (band of the newest reading against its comparable earlier readings, and its call); last / lastDay = the newest value and its time (days). */
    static Usual ofBand(Baseline.Band b, Baseline.Call c, double last, double lastDay) {
        Usual u = new Usual(); u.baseline = true; u.last = last; u.lastDay = lastDay;
        if (b == null) return u;
        u.n = b.n; u.enough = b.enough; u.newMethod = !b.enough && b.newMethod; u.bucket = Double.isNaN(b.perHour) ? b.bucket : -1; u.windowDays = b.windowDays;
        if (!b.enough) return u;
        u.p10 = b.p10; u.p25 = b.p25; u.med = b.med; u.p75 = b.p75; u.p90 = b.p90; u.delta = last - b.med;
        int code = c == null ? Baseline.USUAL : c.code;
        u.side = code == Baseline.EDGE_HIGH || code == Baseline.CLEAR_HIGH ? 1 : code == Baseline.EDGE_LOW || code == Baseline.CLEAR_LOW ? -1 : 0;
        u.clear = c != null && c.clear();
        return u;
    }

    /** Value at quantile q (0..1) of the first n entries of an ASCENDING array, linear between neighbouring ranks (the usual spreadsheet / numpy rule). */
    static double pct(double[] sorted, int n, double q) {
        if (n <= 0) return Double.NaN; if (n == 1) return sorted[0];
        double h = (n - 1) * Math.max(0.0, Math.min(1.0, q)); int lo = (int) Math.floor(h), hi = Math.min(lo + 1, n - 1);
        return sorted[lo] + (h - lo) * (sorted[hi] - sorted[lo]);
    }

    /**
     * @param day      time of each value in days, ascending
     * @param v        the values (NaN allowed)
     * @param cutDay   only values strictly before this time make the usual (the newest value's own time for nights, the start of its calendar day for ECG readings, so today's other readings are left out)
     * @param baseDays how far back before cutDay the usual reaches (USUAL_DAYS)
     */
    static Usual usual(double[] day, double[] v, double cutDay, double baseDays) { return usual(day, v, cutDay, baseDays, -1); }

    /** 0.122.0 (B122-R): the same, with inside / outside judged at the printed precision (dec decimals, as TrendText prints the value and the band; -1 = raw). UsualRule. */
    static Usual usual(double[] day, double[] v, double cutDay, double baseDays, int dec) { return usual(day, v, cutDay, baseDays, dec, 0.0); }

    /** 0.122.0 (B122-R): ... and clear = more than one band width out (width floored at minWidth, UsualRule's floor): the 'clearly' tier. */
    static Usual usual(double[] day, double[] v, double cutDay, double baseDays, int dec, double minWidth) {
        Usual u = new Usual(); int N = day == null ? 0 : Math.min(day.length, v.length); int last = -1;
        for (int i = N - 1; i >= 0; i--) if (!Double.isNaN(v[i])) { last = i; break; }
        if (last < 0) return u;
        u.last = v[last]; u.lastDay = day[last];
        UsualRule.Band b = UsualRule.of(day, v, cutDay, baseDays, last);
        u.n = b.n;
        if (b.enough) {
            u.enough = true;
            u.p25 = b.p25; u.med = b.med; u.p75 = b.p75;
            u.delta = u.last - u.med; u.side = UsualRule.side(u.last, b, dec);
            u.clear = u.side != 0 && Math.abs(UsualRule.over(u.last, b, minWidth)) > UsualRule.CLEAR;
        }
        return u;
    }

    /** 0.101.0: trailing mean over the last span days, one point per calendar day that holds at least one of the first n values (day = unix days, ascending). Returns {x[], y[]}; x is the mean day of that calendar day's values, y the mean of every value on that calendar day and the span-1 calendar days before it. */
    static double[][] trailing(double[] day, double[] v, int n, double span) { return trailing(day, v, n, span, false); }

    /** 0.122.0 (F8): the same over local days (localDay: evenings for nights, calendar days for readings); before, UTC days. */
    static double[][] trailing(double[] day, double[] v, int n, double span, boolean night) {
        double[] gx = new double[n], gy = new double[n]; int g = 0;
        for (int i = 0; i < n; ) {
            long fd = localDay(day[i], night); double sx = 0; int c = 0; int j = i;
            while (j < n && localDay(day[j], night) == fd) { sx += day[j]; c++; j++; }
            double x = sx / c, sum = 0; int m = 0;
            for (int q = 0; q < n; q++) { long dq = localDay(day[q], night); if (dq >= fd - (long) span + 1 && dq <= fd) { sum += v[q]; m++; } }      // whole local days: this day and the span-1 before it
            gx[g] = x; gy[g] = m == 0 ? Double.NaN : sum / m; g++; i = j;
        }
        return new double[][] { java.util.Arrays.copyOf(gx, g), java.util.Arrays.copyOf(gy, g) };
    }
}
