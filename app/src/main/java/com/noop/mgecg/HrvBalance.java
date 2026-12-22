package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (D) NEW (agent RECOV option A + the recovery rule's 7-night half). 'HRV balance (7 nights)', a research card on the Trends screen (option A of DREC):
//   your night HRV averaged over the last 7 nights against your usual range, the literature's smallest-worthwhile-change band.
//   7-night value = exp(mean ln RMSSD) of tonight and the earlier nights with bed in (t - 7 d + 1 h, t] with beat coverage >= 50 % (= RecoveryV2.hrv7: at least 3 nights,
//     Plews 2014 IJSPP 9:783, doi 10.1123/ijspp.2013-0455: at least 3 values a week);
//   usual = mean +- SD of ln RMSSD of the usable nights with bed in [t - 30 d, t) (UsualRule.DAYS, at least UsualRule.MIN_N = 5; SD floored at 0.05 ln, POST HOC, never binds on
//     strap A: its 30-day SD was 0.095-0.149 on 75 nights);
//   range ('balanced') = exp(mean +- 0.5 SD): the smallest worthwhile change of HRV-guided training (Vesterinen 2016 MSSE 48:1347, doi 10.1249/MSS.0000000000000910;
//     Javaloyes 2019 IJSPP 14:23, doi 10.1123/ijspp.2018-0122: mean +- 0.5 SD of the baseline; Plews 2012 EJAP 112:3729: 7-day rolling ln rMSSD vs the SWC);
//   z = (7-night ln - mean) / (0.5 SD): |z| <= 1 balanced, 1-2 above / below, over 2 well above / well below (Garmin HRV status words 'balanced / unbalanced / low' are the
//     same idea; Oura's HRV balance compares a recent weighted average with ~2-3 months). Text only: no score, no alert, nothing stored. Pure Java.
//   Strap A, 75 nights 1 Oct - 21 Dec (RECOV): balanced 63, above 10, below 2, not known 5 (both halves); last 7-night 16.0 ms vs range 14.2-15.8 ms (21 Dec).
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class HrvBalance {
    private HrvBalance() {}

    static final double SWC_SD = 0.5;          // the band: mean +- 0.5 SD (Vesterinen 2016, Javaloyes 2019)
    static final double LN_SD_FLOOR = 0.05;    // POST HOC: a few near-equal nights must not make every change look large
    static final int MIN7 = 3;                 // = RecoveryV2.HRV7_MIN (Plews 2014)
    static final double COVER_DROP = 50.0;     // = RecoveryV2.COVER_DROP: nights with beats on under 50 % of the night are left out
    static final long DAY_S = 86400L;

    static final class Result {
        double mu = Double.NaN, sd = Double.NaN;     // mean and SD (floored) of ln RMSSD, the usual nights
        int nBase, n7;                               // usual nights; nights in the 7-night value (tonight included)
        double ln7 = Double.NaN;                     // mean ln RMSSD of the 7-night window (NaN under MIN7)
        double z = Double.NaN;                       // in smallest worthwhile changes (0.5 SD): (ln7 - mu) / (0.5 sd); NaN when not known
        boolean enough() { return !Double.isNaN(z); }
        double ms7() { return Math.exp(ln7); }
        double lo() { return Math.exp(mu - SWC_SD * sd); }
        double mid() { return Math.exp(mu); }
        double hi() { return Math.exp(mu + SWC_SD * sd); }
    }

    static boolean usable(double rmssd, double cover) { return rmssd > 0 && !(cover < COVER_DROP); }

    /** The balance at bed t (unix s) of the nights given as arrays (any order; the night at t itself included in the 7-night value when present). The ln values are sorted
     *  before they are added, so the answer does not depend on the order of the nights to the last bit (RecoveryV2Test: 'earlier nights in reverse order'). */
    static Result of(long t, long[] bed, double[] rmssd, double[] cover) {
        Result r = new Result();
        int n = bed == null ? 0 : bed.length;
        double[] base = new double[n], wk = new double[n]; int k = 0, k7 = 0;
        for (int i = 0; i < n; i++) {
            if (!usable(rmssd[i], cover[i])) continue;
            if (bed[i] < t && bed[i] >= t - 30L * DAY_S) base[k++] = Math.log(rmssd[i]);
            if (bed[i] <= t && bed[i] >= t - 7L * DAY_S + 3600L) wk[k7++] = Math.log(rmssd[i]);
        }
        r.nBase = k; r.n7 = k7;
        if (k < UsualRule.MIN_N) return r;
        Arrays.sort(base, 0, k); Arrays.sort(wk, 0, k7);
        double s = 0; for (int i = 0; i < k; i++) s += base[i];
        double m = s / k, v = 0; for (int i = 0; i < k; i++) { double d = base[i] - m; v += d * d; }
        r.mu = m; r.sd = Math.max(LN_SD_FLOOR, Math.sqrt(v / (k - 1)));
        if (k7 >= MIN7) { double s7 = 0; for (int i = 0; i < k7; i++) s7 += wk[i]; r.ln7 = s7 / k7; r.z = (r.ln7 - r.mu) / (SWC_SD * r.sd); }
        return r;
    }

    /** The same from the stored nights (TodayModel.NightStat, any order) at time t: the newest night with bed <= t is 'tonight'. */
    static Result of(List<TodayModel.NightStat> nights, long t) {
        int n = nights == null ? 0 : nights.size(); long[] b = new long[n]; double[] h = new double[n], c = new double[n]; long last = Long.MIN_VALUE;
        for (int i = 0; i < n; i++) { TodayModel.NightStat o = nights.get(i); if (o == null) { b[i] = Long.MAX_VALUE; continue; } b[i] = o.bed; h[i] = o.rmssd; c[i] = o.cover; if (o.bed <= t && o.bed > last) last = o.bed; }
        return last == Long.MIN_VALUE ? new Result() : of(last, b, h, c);
    }

    /** One decimal, as printed (HRV on this strap sits near 15 ms: a whole number hides a band edge). */
    static double r1(double x) { return Math.round(x * 10.0) / 10.0; }

    /** -2 well below, -1 below, 0 balanced, 1 above, 2 well above. Inside / outside judged on the printed values (one decimal, as UsualRule.side: '16.0 ms, range 14.2-15.8'
     *  cannot read balanced and '15.8 ms, range 14.2-15.8' cannot read above); 'well' = more than 2 smallest worthwhile changes from the middle. 0 when not known. */
    static int level(Result r) {
        if (r == null || !r.enough()) return 0;
        double v = r1(r.ms7());
        int side = v > r1(r.hi()) ? 1 : v < r1(r.lo()) ? -1 : 0;
        return side == 0 ? 0 : Math.abs(r.z) > 2 ? 2 * side : side;
    }

    static String words(int level) {
        switch (level) { case 2: return "well above your usual range"; case 1: return "above your usual range"; case -1: return "below your usual range"; case -2: return "well below your usual range"; default: return "balanced"; }
    }

    /** 'HRV balance (7 nights): 16.0 ms · your usual range 14.2-15.8 ms · above your usual range'; with too few nights says what is missing. */
    static String line(Result r) {
        if (r.nBase < UsualRule.MIN_N) return "HRV balance (7 nights): needs " + UsualRule.MIN_N + " nights in the last 30 days (" + r.nBase + " so far)";
        if (!r.enough()) return "HRV balance (7 nights): needs " + MIN7 + " nights in the last 7 days (" + r.n7 + " so far)";
        return String.format(Locale.UK, "HRV balance (7 nights): %.1f ms \u00b7 your usual range %.1f-%.1f ms \u00b7 %s", r.ms7(), r.lo(), r.hi(), words(level(r)));
    }

    static final String NOTE = "Your night HRV averaged over the last 7 nights (at least 3), against your usual range: the average of your nights in the 30 days before, plus or minus "
            + "half their spread (the 'smallest worthwhile change' used in HRV training studies). Inside the range = balanced. One night on its own moves a lot; the 7-night "
            + "average is the steadier signal. Above the range often follows rest or an easy spell; below it often follows hard days, short or broken sleep, drinks or illness. "
            + "The strap's HRV moves about half as much as a chest strap's, so compare only with your own weeks. Research, not a diagnosis.";
}
