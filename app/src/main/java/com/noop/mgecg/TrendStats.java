package com.noop.mgecg;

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
    static Result analyse(double[] day, double[] v, double winDays, double baseDays, double minSpread, double slopeUnit) {
        Result r = new Result(); int N = day.length; if (N == 0) return r;
        int last = -1; for (int i = N - 1; i >= 0; i--) if (!Double.isNaN(v[i])) { last = i; break; }
        if (last < 0) return r;
        double tEnd = day[last]; r.last = v[last]; r.lastDay = tEnd;
        // display window
        List<Integer> win = new ArrayList<>();
        for (int i = 0; i <= last; i++) if (!Double.isNaN(v[i]) && day[i] >= tEnd - winDays) win.add(i);
        r.n = win.size();
        if (r.n > 0) { r.min = 1e300; r.max = -1e300; for (int i : win) { r.min = Math.min(r.min, v[i]); r.max = Math.max(r.max, v[i]); } }
        // recent values and the personal usual (earlier values only, so a new shift is not absorbed into the usual)
        double[] rec = new double[N]; int nr = 0; double[] base = new double[N]; int nb = 0;
        for (int i = 0; i <= last; i++) {
            if (Double.isNaN(v[i])) continue;
            if (day[i] > tEnd - RECENT_DAYS) rec[nr++] = v[i];
            else if (day[i] >= tEnd - RECENT_DAYS - baseDays) base[nb++] = v[i];
        }
        r.recent = nr > 0 ? median(rec, nr) : r.last; r.nBase = nb;
        if (nb >= MIN_BASE) {
            r.enough = true; r.base = median(base, nb);
            double[] dev = new double[nb]; for (int i = 0; i < nb; i++) dev[i] = Math.abs(base[i] - r.base);
            double mad = median(dev, nb); r.spread = Math.max(1.4826 * mad, minSpread);
            r.lo = r.base - r.spread; r.hi = r.base + r.spread;
            r.delta = r.recent - r.base; r.z = r.delta / r.spread;
            double az = Math.abs(r.z); int s = az >= 2.0 ? 2 : az >= 1.0 ? 1 : 0; r.status = r.z < 0 ? -s : s;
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
    static Usual usual(double[] day, double[] v, double cutDay, double baseDays) {
        Usual u = new Usual(); int N = day == null ? 0 : Math.min(day.length, v.length); int last = -1;
        for (int i = N - 1; i >= 0; i--) if (!Double.isNaN(v[i])) { last = i; break; }
        if (last < 0) return u;
        u.last = v[last]; u.lastDay = day[last];
        double[] b = new double[N]; int nb = 0;
        for (int i = 0; i < N; i++) if (i != last && !Double.isNaN(v[i]) && day[i] < cutDay && day[i] >= cutDay - baseDays) b[nb++] = v[i];
        u.n = nb;
        if (nb >= USUAL_MIN) {
            Arrays.sort(b, 0, nb); u.enough = true;
            u.p25 = pct(b, nb, 0.25); u.med = pct(b, nb, 0.5); u.p75 = pct(b, nb, 0.75);
            u.delta = u.last - u.med; u.side = u.last > u.p75 ? 1 : u.last < u.p25 ? -1 : 0;
        }
        return u;
    }

    /** 0.101.0: trailing mean over the last span days, one point per calendar day that holds at least one of the first n values (day = unix days, ascending). Returns {x[], y[]}; x is the mean day of that calendar day's values, y the mean of every value on that calendar day and the span-1 calendar days before it. */
    static double[][] trailing(double[] day, double[] v, int n, double span) {
        double[] gx = new double[n], gy = new double[n]; int g = 0;
        for (int i = 0; i < n; ) {
            long fd = (long) Math.floor(day[i]); double sx = 0; int c = 0; int j = i;
            while (j < n && (long) Math.floor(day[j]) == fd) { sx += day[j]; c++; j++; }
            double x = sx / c, sum = 0; int m = 0;
            for (int q = 0; q < n; q++) if (day[q] >= fd - span + 1 && day[q] < fd + 1) { sum += v[q]; m++; }      // whole calendar days: this day and the span-1 before it
            gx[g] = x; gy[g] = m == 0 ? Double.NaN : sum / m; g++; i = j;
        }
        return new double[][] { java.util.Arrays.copyOf(gx, g), java.util.Arrays.copyOf(gy, g) };
    }
}
