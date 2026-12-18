package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (NIGHTZ) NEW. 'HRV steadiness (7 nights)', a research line on the Trends screen (agent nightz, OVERNIGHT 2): 100 x the sample SD of ln(night RMSSD) /
//   the mean of ln(night RMSSD) over the nights with bed in the last 7 days, shown with 5 nights or more (the >= 5 of 7 nights rule of Grosicki & Carter, AJP-Heart: ICC >= 0.80;
//   the same formula as FatigueV2.weekOf, whose own MIN_CV_NIGHTS 4 and part 9 are unchanged). Judged only against his own usual: the p25-p75 band (UsualRule, at least 5 values)
//   of the same figure at each earlier night's bed in the 30 days before. On strap A (nightz, 67 windows): median 4.2 %, p25-p75 3.5-5.0 %, range 2.5-6.2; the strap's HRV moves less
//   than a chest strap's, so WHOOP's published bands do not apply. Text only: no alert, no score, nothing stored. Pure Java.
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class HrvSteady {
    private HrvSteady() {}

    static final int MIN_NIGHTS = 5;
    static final long WEEK_S = 7L * 86400L, USUAL_S = 30L * 86400L;

    /** 100 x SD / mean of ln RMSSD (sample SD) over the nights with bed in (t - 7 d, t]; NaN under MIN_NIGHTS nights with an RMSSD. */
    static double cv(List<TodayModel.NightStat> nights, long t) {
        double s = 0, s2 = 0; int n = 0;
        if (nights != null) for (TodayModel.NightStat o : nights) {
            if (o == null || o.bed > t || o.bed <= t - WEEK_S || !(o.rmssd > 0)) continue;
            double x = Math.log(o.rmssd); s += x; s2 += x * x; n++;
        }
        if (n < MIN_NIGHTS) return Double.NaN;
        double m = s / n;
        return 100.0 * Math.sqrt(Math.max(0, (s2 - n * m * m) / (n - 1))) / Math.abs(m);
    }

    /** Nights with an RMSSD in (t - 7 d, t]. */
    static int count(List<TodayModel.NightStat> nights, long t) {
        int n = 0; if (nights != null) for (TodayModel.NightStat o : nights) if (o != null && o.bed <= t && o.bed > t - WEEK_S && o.rmssd > 0) n++;
        return n;
    }

    /** His usual: the band of cv() at each earlier night's bed in [t - 30 d, t - 7 d]. */
    static UsualRule.Band usual(List<TodayModel.NightStat> nights, long t) {
        List<Double> v = new ArrayList<>();
        if (nights != null) for (TodayModel.NightStat o : nights) {
            if (o == null || o.bed > t - WEEK_S || o.bed < t - USUAL_S) continue;
            double c = cv(nights, o.bed); if (!Double.isNaN(c)) v.add(c);
        }
        double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i);
        return UsualRule.ofValues(a, a.length);
    }

    /** The line: 'HRV steadiness (7 nights): 4.2 % · your usual 3.5-5.0 % · within your usual' (or 'steadier than usual' / 'less steady than usual'; 'usual not known yet' under 5 values);
     *  'HRV steadiness (7 nights): needs 5 nights in the last 7 days (3 so far)' with fewer. t = now (unix s). */
    static String line(List<TodayModel.NightStat> nights, long t) {
        double c = cv(nights, t);
        if (Double.isNaN(c)) return "HRV steadiness (7 nights): needs " + MIN_NIGHTS + " nights in the last 7 days (" + count(nights, t) + " so far)";
        UsualRule.Band b = usual(nights, t);
        String s = String.format(Locale.UK, "HRV steadiness (7 nights): %.1f %%", c);
        if (!b.enough) return s + " \u00b7 usual not known yet";
        String w = c < b.p25 ? "steadier than usual" : c > b.p75 ? "less steady than usual" : "within your usual";
        return s + String.format(Locale.UK, " \u00b7 your usual %.1f-%.1f %% \u00b7 ", b.p25, b.p75) + w;
    }

    static final String NOTE = "How much your night HRV moved this week (the spread of the last 7 nights' HRV, at least 5 nights). Lower = steadier. The strap's HRV moves less than a chest strap's, "
            + "so compare only with your own weeks, not WHOOP's numbers. Research, not a diagnosis.";
}
