package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): NEW (B122-R, AUD-TRENDS F3, AUD-REC 6). ONE 'your usual' for every night figure, used by Today's KEY STATISTICS (DailyViews), the Rest and Heart
//   answers and the Rest card (UxLogic.nightRange), the Trends cards and the Trends ring (TrendStats.usual), Trends 'what changed' (TrendStats.analyse) and Heart Watch (AlertEngine).
//   Before: five rules (mean +- SD of 14; p10-p90 of 30; p25-p75 of 30 days; median +- MAD of 3-63 days; median / MAD of 7-14, z >= 2) disagreed on about half of unchanged nights.
//   THE RULE is the one the owner defined for the Trends cards (0.108.0, 2 Dec) and chose for the Trends ring (0.110.0, 4 Dec), already used by the card, its headline and pill,
//   and the ring (the most screens of any rule, and the only one he chose):
//     band   = the 25th to the 75th percentile (linear between ranks) of YOUR values on the nights in the 30 days before the night judged; at least 5 of them;
//     inside = the value, rounded as it is printed, lies between the band edges rounded the same way (so '55 bpm, higher than your usual 49 to 55' cannot happen);
//     clearly outside = beyond the nearer edge by more than one band width (width floored per measure): the ring's count. For normally spread nights that is 2.0 SD from the
//       median, the same point as Heart Watch's old z of 2, so Heart Watch keeps its meaning (its 'big' step, z 3, = 1.75 band widths).
//   Percentiles do not care whether HRV is taken in ms or log ms; the distance in band widths is taken in the screen's own unit.
//   THREE TIERS (coordinator, 7 Dec): inside the band 'within your usual'; outside but within one band width 'a little higher / lower than usual' (no colour alert, not counted by
//   'what changed' or Heart Watch); more than one band width out 'clearly higher / lower than usual' (counted, coloured). The middle half puts about a third of ordinary nights in
//   the 'a little' tier by design, so only 'clearly' is an alert.
//   BAND-WIDTH FLOORS (one table, every screen and Heart Watch): 1.349 x the noise SDs the app already used for recovery and Heart Watch (2 bpm, 0.15 ln, 0.3 degC, 0.7 per min,
//   1 %): resting HR 2.7 bpm, HRV 20 % of the median (at least 3 ms), skin 0.40 degC, breathing 0.94 per min, blood oxygen 1.35 %; sleep 0.4 h and recovery 6 (the Trends floors).

import java.util.Arrays;

final class UsualRule {
    private UsualRule() {}

    static final double DAYS = 30.0;          // = TrendStats.USUAL_DAYS
    static final int MIN_N = 5;               // = TrendStats.USUAL_MIN
    static final double CLEAR = 1.0;          // band widths beyond the edge: clearly outside
    static final double BIG = 1.75;           // band widths beyond the edge: Heart Watch's 'big' step (z 3 for normal nights)

    static final int RECOVERY = 0, RHR = 1, HRV = 2, SLEEP = 3, BREATHING = 4, SKIN = 5, SPO2 = 6;
    static final double[] ABS = { 6.0, 2.7, 3.0, 0.4, 0.94, 0.40, 1.35 };
    static final double HRV_REL = 0.20;

    /** The band-width floor of a measure (HRV: 20 % of med, at least 3 ms; med NaN = the absolute part). */
    static double floor(int measure, double med) {
        if (measure == HRV) return Double.isNaN(med) ? ABS[HRV] : Math.max(ABS[HRV], HRV_REL * Math.abs(med));
        return measure >= 0 && measure < ABS.length ? ABS[measure] : 0.0;
    }

    /** 'within your usual' / 'a little higher than usual' / 'clearly lower than usual' for a level (-2..2). */
    static String words(int level) {
        if (level == 0) return "within your usual";
        return (Math.abs(level) == 2 ? "clearly " : "a little ") + (level > 0 ? "higher" : "lower") + " than usual";
    }

    static final class Band {
        int n; double p25 = Double.NaN, med = Double.NaN, p75 = Double.NaN; boolean enough;
        double width(double floor) { return Math.max(p75 - p25, floor); }
    }

    /** Value at quantile q of the first n of an ASCENDING array, linear between ranks (= TrendStats.pct). */
    static double pct(double[] sorted, int n, double q) {
        if (n <= 0) return Double.NaN; if (n == 1) return sorted[0];
        double h = (n - 1) * Math.max(0.0, Math.min(1.0, q)); int lo = (int) Math.floor(h), hi = Math.min(lo + 1, n - 1);
        return sorted[lo] + (h - lo) * (sorted[hi] - sorted[lo]);
    }

    /** The band of the first n values of vals (any order, NaN skipped). */
    static Band ofValues(double[] vals, int n) {
        Band b = new Band(); double[] a = new double[Math.max(0, n)]; int k = 0;
        for (int i = 0; i < n; i++) if (!Double.isNaN(vals[i]) && !Double.isInfinite(vals[i])) a[k++] = vals[i];
        b.n = k;
        if (k >= MIN_N) { Arrays.sort(a, 0, k); b.enough = true; b.p25 = pct(a, k, 0.25); b.med = pct(a, k, 0.5); b.p75 = pct(a, k, 0.75); }
        return b;
    }

    /** The band of the values with day in [cutDay - days, cutDay) (days: any unit consistent with day; skip = an index left out, -1 none). */
    static Band of(double[] day, double[] v, double cutDay, double days, int skip) {
        int N = day == null || v == null ? 0 : Math.min(day.length, v.length); double[] b = new double[N]; int nb = 0;
        for (int i = 0; i < N; i++) if (i != skip && !Double.isNaN(v[i]) && day[i] < cutDay && day[i] >= cutDay - days) b[nb++] = v[i];
        return ofValues(b, nb);
    }

    /** x rounded to dec decimals (dec < 0: as it is). */
    static double round(double x, int dec) { if (dec < 0 || Double.isNaN(x)) return x; double f = Math.pow(10, dec); return Math.round(x * f) / f; }

    /** -1 below, 0 inside, 1 above, judged at the printed precision (dec decimals; -1 = raw). 0 without a band or a value. */
    static int side(double x, Band b, int dec) {
        if (b == null || !b.enough || Double.isNaN(x)) return 0;
        double xr = round(x, dec), lo = round(b.p25, dec), hi = round(b.p75, dec);
        return xr > hi ? 1 : xr < lo ? -1 : 0;
    }

    /** How far x lies beyond the nearer band edge, in band widths (width floored at minWidth): positive above, negative below, 0 inside (raw values). */
    static double over(double x, Band b, double minWidth) {
        if (b == null || !b.enough || Double.isNaN(x)) return Double.NaN;
        double w = b.width(minWidth); if (!(w > 0)) w = 1e-9;
        return x > b.p75 ? (x - b.p75) / w : x < b.p25 ? (x - b.p25) / w : 0.0;
    }

    /** -2 clearly below, -1 below, 0 inside, 1 above, 2 clearly above (inside / outside at the printed precision, 'clearly' = more than CLEAR band widths). */
    static int level(double x, Band b, int dec, double minWidth) {
        int s = side(x, b, dec); if (s == 0) return 0;
        double o = over(x, b, minWidth);
        return Math.abs(o) > CLEAR ? 2 * s : s;
    }
}
