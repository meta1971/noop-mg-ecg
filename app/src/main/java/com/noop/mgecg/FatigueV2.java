package com.noop.mgecg;

// FILE VERSION 0.126.0 (9 Dec 2026): the level / colour of a ring score is judged on the whole number the screens print (RingRules.shown), so the word and the number never disagree (66.6 printed 67 and read 'partly' before).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): WIRED IN: Fatigue v2 REPLACES v1 on Today, the ring page and its 14-day ring (HealthModel.load works it out on the worker thread).
//   Inputs now come from the app: nights with their end and V3's stage minutes (night_stats, NIGHT_RULE 11), the day-load history (DayLoad, table day_load) for effort and the
//   acute:chronic load, the sleep goal = the app's own Sleep goal setting (not a fixed 8 h), and day stress through DayStress from stress v3 (StressV3Days) with the stored day means
//   of the day-load history behind it (DayLoad.StressHistory: up to 30 usual days instead of 11). Levels from RingRules (30 / 60, one place).
//   DAY STRESS FLOOR (DayStress.floor): v2 6 points; v3 3 points (POST HOC, synthetic): stress v3's day means are lower and narrower than v2's (STR3's synthetic workdays, two seeds:
//   v2 means 21-57, p25-p75 band width 11.3 / 7.8; v3 means 1.7-12.5, band width 6.3 / 3.4: ratio 0.56 / 0.44), so v2's floor of 6 would be as wide as v3's whole band on one seed and
//   hold the part near 0; 3 = 6 x 0.5 keeps the floor at the same share of the band.
//   The full-scale point (2 band widths beyond the edge, 100) is relative to his own band, so it is kept. To be checked on his export (FAT2/tool/run_fat.sh).
// FILE VERSION 0.123.0-proto (7 Dec 2026): (FAT2) NEW. PROTOTYPE of the FATIGUE estimate, version 2. Not wired to any screen; FatigueModel (version 1) is unchanged and stays the ring's number.
// WHAT IT IS: an ESTIMATE of how worn down you are, from twelve things this strap and app can see, each turned into 0-100 (0 = nothing worse than your usual, 100 = a lot worse) and
//   combined with FIXED weights. There is NO ground truth for fatigue here: nothing was fitted to how anyone felt, the weights and the full-scale points are choices, and the page says so.
// FOUR GROUPS = the ring's four lanes (inner to outer): SLEEP 0.35, WORK LOAD 0.25, BODY SIGNS 0.25, DAY STRESS 0.15. Each part has one line on the page (lines()).
// THREE TIERS (UsualRule, the app's one 'your usual' since 0.122.0): a part judged against your usual takes UsualRule's band (25th-75th percentile of YOUR values in the 30 days
//   before what is judged, at least 5) and its distance beyond the worse edge in band widths (UsualRule.over, the band width floored per measure):
//   inside the band = 0 ('within your usual'); up to 1 band width = 1-50 ('a little'); more than 1 = 51-100 ('clearly'); 100 at 2 band widths (FULL_OVER).
//   7-DAY figures are judged against the 7-day figures of the 30 days BEFORE the 7-day window (not overlapping it: the 'mathematical coupling' Lolli 2019 showed in the ACWR),
//   with the measure's floor x 1/sqrt(7) (UsualRule's floors are 1.349 x the noise SD of ONE night; a mean of 7 has about 1/sqrt(7) of that noise).
//
// PART (group, weight) | what | literature | how well the strap measures it | baseline | missing-data rule
//  1 Sleep debt (S 0.17) | SleepDebt.of (0.122.0): the nights dated in the 7 days before today, recent-weighted shortfall against the goal; 100 = 2 h a night (as v1).
//     | Van Dongen 2003 (Sleep 26:117): 14 days of 6 h in bed gave cumulative, dose-dependent deficits while sleepiness ratings barely moved; lapses tracked wake beyond 15.84 h a day.
//     | asleep time = the p60 rule on band sleep states, not EEG | against the goal, not a band | needs 3 nights; striped under 5; partial nights left out (SleepDebt).
//  2 Time awake (S 0.10) | hours since the night ended; 0 up to 6 h, 100 at 18 h (as v1). Borbely 1982 two-process model (sleep pressure builds with time awake);
//     Dawson & McCulloch 2005 (Sleep Med Rev 9:365, prior sleep/wake model: under 5 h sleep in 24 h or wake longer than sleep is a fatigue risk); Van Dongen 2003 (above).
//     | the night's end is the band's sleep state; naps do not reset it | absolute | skipped when no night ended in the last 24 h.
//  3 Sleep regularity (S 0.04) | Sleep Regularity Index (Phillips 2017, Sci Rep 7:3216): -100 + 200 x the share of minutes in the same state (asleep / awake) 24 h apart, over 7 days
//     (100 = the same times every day, 0 = random). HERE: the sleep PERIOD (bed to wake of each stored night) stands in for minute sleep, so waking in the night and naps are not in it.
//     Irregular sleep went with delayed circadian timing and worse performance (Phillips 2017). | bed / wake times from the band's states (good to minutes) | lower than the band of
//     the 7-day SRIs of the 30 days before (floor 5 points) | days run 15:00 to 15:00 (one main night each, weekday or weekend); a day counts only with a whole (not partial)
//     night ending in it; needs 4 pairs of following days.
//  4 Late to bed (S 0.02) | last night's bed time against your usual bed time for the same kind of night (before a workday Mon-Fri / before a day off), later is worse (a late start
//     on a fixed-alarm night shortens sleep and delays the clock; Wittmann 2006 social jetlag) | band of bed times of the same kind of night in the 30 days before (floor 30 min);
//     fewer than 5 of that kind: all nights (striped).
//  5 Deep + REM share (S 0.02) | the share of time asleep staged deep or REM by sleep stager V3 (E0p), last 3 nights 3:2:1, lower than usual is worse. WEIGHT KEPT SMALL: on the SL4 bench
//     (195 PSG nights) V3's per-night deep % and REM % miss by 10.2 and 7.4 points on average (SL11b), more than most real night-to-night changes. Alcohol suppresses REM.
//     | band of single-night shares in the 30 days before each night (floor 5 points) | needs 2 of the last 3 nights with stages.
//  6 Effort so far today (L 0.10) | today's effort on its 0-21 scale (TodayModel: walking-corrected zone minutes, Edwards TRIMP idea), so far; 100 = 21 (as v1). Absolute: a hard day
//     tires you even when it is a usual day. | wrist optical heart rate during hard outdoor work; walking minutes read at HR - 24 (AUD-REC 2); not checked against a chest strap at work
//     | absolute | no load record for today: left out.
//  7 Load: this week vs the month (L 0.15) | acute:chronic ratio of daily load, exponentially weighted (Williams 2017, BJSM 51:209: lambda = 2 / (N + 1), N 7 and 28), finished days
//     up to yesterday. 0 at a ratio of 1.0 or less (no heavier than he is used to), 100 at 1.5 (the edge of Gabbett 2016's 'danger zone'). CRITICISM, said on the page: the ratio
//     was built for injury risk in team sport, not fatigue; the acute load is part of the chronic (coupling: Lolli 2019, BJSM 53:921, spurious r ~0.5); its injury link is disputed
//     and the chronic part can be replaced by made-up values without losing it (Impellizzeri 2020 IJSPP 15:907; 2021 Sports Med 51:581). Here it says only 'this week has been
//     heavier than your month', a description, not a risk. | the same load as part 6, all day | its own ratio (no band) | a day counts with 14 h logged; a day short of that takes the
//     mean of the known days of its kind (workday / weekend) in the span (striped); needs 21 known of the last 28 days and 28 days in the span (at most 56 used).
//  8 Last 3 nights (B 0.08) | each of the last 3 nights' resting HR (hrLow5, higher is worse) and overnight RMSSD (lower is worse) against the band of the 30 days before that night,
//     newest weighted 3, 2, 1 (v1's body signs, now on UsualRule's band instead of the recovery z). Buchheit 2014 (Front Physiol 5:73). Evening alcohol raises resting HR and lowers
//     HRV dose-dependently (Pietila 2018, JMIR Ment Health 5:e23): a drinking night reads as worse here, which is real strain, not fatigue from work.
//     | RMSSD: app rule MAE 2.1 ms against a Polar H10 on 3 nights (A690); resting HR the lowest 5-min median asleep | floors 2.7 bpm, 20 % of the median HRV (at least 3 ms)
//     | needs 2 of the last 3 nights (within 4 days) with a band.
//  9 HRV, 7-day average (B 0.06) | the 7-day rolling mean of ln RMSSD (Plews 2012 Eur J Appl Physiol 112:3729; 2013 Sports Med 43:773; AIS HRV guide: weekly averages beat single
//     days) against the 7-day means of the 30 days before (floor 20 % x 1/sqrt7), lower is worse (75 %); plus its coefficient of variation against its usual, a change EITHER way
//     (25 %): Plews 2012 saw the CV fall before non-functional overreaching, Flatt 2019 (case, PMC6572754) and others see it rise with fatigue - the direction is not settled.
//     | as part 8 | needs 3 nights in the 7 days (Plews 2014 IJSPP 9:783: 3 valid days a week); CV needs 4; striped under 5 nights.
// 10 Resting HR, 7-day average (B 0.03) | 7-day mean of hrLow5 against the 7-day means of the 30 days before (floor 2.7 x 1/sqrt7 bpm), higher is worse. Buchheit 2014.
//     | as part 8 | needs 3 nights in the 7 days; striped under 5.
// 11 Illness signs (B 0.08) | the last 2 nights (newest 2:1): how many of four night measures are worse than usual TOGETHER: resting HR up, HRV down, breathing up, wrist skin
//     temperature up, each against the band of the 30 days before that night ('clearly' worse counts 1, 'a little' 0.5); 0 with one measure or less (about a third of ordinary
//     nights have something 'a little' off), 50 at two, 100 at three or more. Several signals moving together is what the wearable illness studies use: Miller 2020 (PLOS ONE
//     15:e0243693, WHOOP night respiratory rate rose before COVID-19 symptoms), Mason 2022 (Sci Rep 12:3463, Oura: dermal temperature with heart rate and breathing). Resting HR and
//     HRV are also in part 8 on purpose: here only their agreement with breathing and skin counts. | breathing from optical beat intervals in clear 5-min windows asleep (brCi);
//     skin from the wrist sensor after warm-up, moved by bedding and room temperature; no reference check of either found in the 0.122 tree | needs 3 of the 4 measures on the
//     newest night, each with 5 nights before it.
// 12 Daytime stress (D 0.15) | each of the last 3 finished days' stress average against the band of the earlier days OF ITS KIND (workday / day off; under 5 of that kind: all
//     days, striped), newest 3:2:1, floor 6 points, higher is worse (a weekend in the 3 days no longer pulls a workday week down). Through DayStress so
//     another stress model (STR3) can replace StressModel's daily average without touching this class. | StressModel version 2 (heart rate above YOUR usual for the movement and hour)
//     | needs 2 of the last 3 days and 5 earlier days (StressModel keeps 14 days, so up to 11).
// COMBINED: the parts present, weights scaled up to 1. Scored only with sleep debt or a body part, at least 4 parts, and at least 0.40 of the weight present. LEVELS as v1: under 30 low,
//   30-59 moderate, 60 and over high (v2 reads lower than v1 on usual days: most parts sit at 0 inside your usual; see FAT2/spec.txt).
// RING: days(in, n) works each of the last n days out AT THE SAME CLOCK TIME as now (like for like: effort and time awake to that hour), using only what was known then.
// Pure Java, no Android.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class FatigueV2 {
    private FatigueV2() {}

    static final int VERSION = 2;

    static final int G_SLEEP = 0, G_LOAD = 1, G_BODY = 2, G_STRESS = 3, GROUPS = 4;
    static final String[] GROUP_NAME = { "Sleep", "Work load", "Body signs", "Day stress" };

    static final int P_DEBT = 0, P_AWAKE = 1, P_REGULAR = 2, P_LATE = 3, P_STAGES = 4, P_EFFORT = 5, P_RATIO = 6, P_NIGHTS = 7, P_HRV7 = 8, P_RHR7 = 9, P_ILL = 10, P_STRESS = 11, PARTS = 12;
    static final String[] NAME = { "Sleep debt", "Time awake", "Sleep regularity", "Late to bed", "Deep + REM share", "Effort so far today", "Load: this week vs the month",
            "Last 3 nights: resting HR + HRV", "HRV, 7-day average", "Resting HR, 7-day average", "Illness signs together", "Daytime stress" };
    static final int[] GROUP = { G_SLEEP, G_SLEEP, G_SLEEP, G_SLEEP, G_SLEEP, G_LOAD, G_LOAD, G_BODY, G_BODY, G_BODY, G_BODY, G_STRESS };
    static final double[] WEIGHT = { 0.17, 0.10, 0.04, 0.02, 0.02, 0.10, 0.15, 0.08, 0.06, 0.03, 0.08, 0.15 };

    static final double FULL_OVER = 2.0;                                   // band widths beyond the edge that read 100
    static final double DEBT_FULL_H = 2.0, AWAKE_ZERO_H = 6.0, AWAKE_FULL_H = 18.0, EFFORT_FULL = 21.0;
    static final int MIN_SLEEP_NIGHTS = 3, FULL_SLEEP_NIGHTS = 5;
    static final int SRI_DAYS = 7, SRI_MIN_PAIRS = 4; static final double SRI_FLOOR = 5.0;
    static final double LATE_FLOOR_MIN = 30.0, STAGE_FLOOR_PCT = 5.0;
    static final int ACUTE_N = 7, CHRONIC_N = 28, LOAD_SPAN_DAYS = 56, MIN_KNOWN_DAYS = 21; static final double KNOWN_LOGGED_H = 14.0, RATIO_ZERO = 1.0, RATIO_FULL = 1.5, CHRONIC_FLOOR = 30.0;
    static final int BODY_NIGHTS = 3, MIN_BODY_NIGHTS = 2; static final double BODY_MAX_AGE_D = 4.0;
    static final int WEEK_DAYS = 7, MIN_WEEK_NIGHTS = 3, FULL_WEEK_NIGHTS = 5, MIN_CV_NIGHTS = 4; static final double WEEK_FLOOR = 1.0 / Math.sqrt(7.0), CV_FLOOR = 1.0, CV_SHARE = 0.25;
    static final int STRESS_RECENT = 3, MIN_STRESS_RECENT = 2, STRESS_USUAL_DAYS = 30, FULL_STRESS_USUAL = 7; static final double STRESS_FLOOR = 6.0, STRESS_FLOOR_V3 = 3.0;      // 0.123.0: per stress version (DayStress.floor), v3 POST HOC (header)
    static final int MIN_DAY_BINS = 24;                                    // = FatigueModel.MIN_DAY_BINS: a day's stress average needs 2 h of scored 5-min bins
    static final int MIN_PARTS = 4; static final double MIN_WEIGHT = 0.40;
    static final double LOW_BELOW = RingRules.FAT_LOW_BELOW, HIGH_FROM = RingRules.FAT_HIGH_FROM;      // one place: RingRules
    static final double USUAL_DAYS = UsualRule.DAYS;

    // ------------------------------------------------------------------ inputs
    /** One stored night: NightStat's numbers plus the end of the night (wake) and V3's deep / REM minutes (NaN = not staged). */
    static final class Night {
        long bed, wake;
        double tstH = Double.NaN, hrLow5 = Double.NaN, rmssd = Double.NaN, skin = Double.NaN, br = Double.NaN, deepMin = Double.NaN, remMin = Double.NaN;
        boolean partial;
        static Night of(TodayModel.NightStat s, long wake, double deepMin, double remMin) {
            Night n = new Night(); n.bed = s.bed; n.wake = wake; n.tstH = s.tstH; n.hrLow5 = s.hrLow5; n.rmssd = s.rmssd; n.skin = s.skin; n.br = s.br; n.partial = s.partial;
            n.deepMin = deepMin; n.remMin = remMin; return n;
        }
        TodayModel.NightStat stat() { TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = bed; s.tstH = tstH; s.hrLow5 = hrLow5; s.rmssd = rmssd; s.skin = skin; s.br = br; s.partial = partial; return s; }
        double stageShare() { return Double.isNaN(deepMin) || Double.isNaN(remMin) || !(tstH > 0) ? Double.NaN : 100.0 * (deepMin + remMin) / (tstH * 60.0); }
    }

    /** One effort day (local 04:00 to 04:00): loadHour[k] = the effort load (TodayModel's zone-weighted minutes, walking-corrected, from the later of waking and 04:00)
     *  of the k-th hour from start, exactly as TodayModel.Day.trimpHour; loggedH = hours of records in the day (NaN = unknown, taken as known). */
    // was: static final class Day { long start; double[] loadHour = new double[24]; double loggedH = Double.NaN;      // 0.155.0 HOURCUT (was)
    static final class Day { long start, asOf; double[] loadHour = new double[24]; double loggedH = Double.NaN;      // 0.155.0 HOURCUT
        double total() { double s = 0; for (double v : loadHour) s += v; return s; } }

    /** A day's stress average (0-100) for the day starting at local 04:00 dayStart; NaN when that day was not scored. StressModel's today, or STR3's model. */
    interface DayStress { double mean(long dayStart); /** 0.123.0: the band-width floor of the day means of this model (points). */ double floor(); }

    /** DayStress from StressModel's 14-day bins: the mean of each day's scored 5-minute bins (04:00 to 04:00, local), at least MIN_DAY_BINS of them (as FatigueModel v1). */
    static final class StressDays implements DayStress {
        final Map<Long, double[]> byDay = new HashMap<>(); final TimeZone tz;
        StressDays(TimeZone tz) { this.tz = tz; }
        static StressDays of(StressModel.Result r, TimeZone tz) {
            StressDays s = new StressDays(tz);
            if (r != null) for (StressModel.Bin b : r.all) if (b.score >= 0) s.add(b.t, b.score);
            return s;
        }
        void add(long t, double score) { long k = dayKey(t, tz); double[] a = byDay.get(k); if (a == null) byDay.put(k, a = new double[2]); a[0] += score; a[1]++; }
        @Override public double mean(long dayStart) { double[] a = byDay.get(dayKey(dayStart, tz)); return a == null || a[1] < MIN_DAY_BINS ? Double.NaN : a[0] / a[1]; }
        @Override public double floor() { return STRESS_FLOOR; }
    }

    /** 0.123.0: DayStress from stress v3 (StressV3.dayMean: the day's scored minutes, 120 or more). */
    static final class StressV3Days implements DayStress {
        final StressV3.Result r;
        StressV3Days(StressV3.Result r) { this.r = r; }
        @Override public double mean(long dayStart) { return StressV3.dayMean(r, dayStart); }
        @Override public double floor() { return STRESS_FLOOR_V3; }
    }

    static final class Input {
        List<Night> nights = new ArrayList<>();
        List<Day> days = new ArrayList<>();
        DayStress stress;
        double goalH = 8.0;
        long nowTs;                 // unix s, the newest record
        long wakeTs;                // the end of the latest night (0 = take it from nights)
        TimeZone tz = TimeZone.getDefault();
        Input copyAt(long t) { Input c = new Input(); c.nights = nights; c.days = days; c.stress = stress; c.goalH = goalH; c.nowTs = t; c.wakeTs = 0; c.tz = tz; return c; }
    }

    // ------------------------------------------------------------------ outputs
    static final class Part {
        String name, detail = ""; int group;
        double score = Double.NaN;          // 0-100, NaN when it could not be worked out
        double weight;                      // after scaling to the parts present (0 when missing)
        double contrib;                     // points of the final score
        boolean full = true;                // false = worked out from less than its window (the ring stripes it)
        int tier;                           // UsualRule level of the headline value (-2..2; 0 inside or not judged against a band)
        boolean ok() { return !Double.isNaN(score); }
    }

    static final class Result {
        final Part[] parts = new Part[PARTS];
        final double[] lane = new double[GROUPS];       // each group's 0-100 (weighted mean of its parts present), NaN when none
        final double[] lanePts = new double[GROUPS];    // each group's points of the score
        final boolean[] laneFull = new boolean[GROUPS];
        double score = Double.NaN, addedToday = Double.NaN;
        long at; String why = "";
        Result() { for (int i = 0; i < PARTS; i++) { parts[i] = new Part(); parts[i].name = NAME[i]; parts[i].group = GROUP[i]; } Arrays.fill(lane, Double.NaN); }
        boolean scored() { return !Double.isNaN(score); }
        int rounded() { return (int) Math.round(score); }
        String level() { return levelOf(score); }
    }

    static String levelOf(double s) { s = RingRules.shown(s); return Double.isNaN(s) ? "" : s < LOW_BELOW ? "low" : s < HIGH_FROM ? "moderate" : "high"; }
    static double clamp01(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }

    // ------------------------------------------------------------------ time
    static long localDay(long t, TimeZone tz) { return Math.floorDiv(t + tz.getOffset(t * 1000L) / 1000L, 86400L); }
    /** The 04:00-to-04:00 day of t (TodayModel's effort day), as a local day number. */
    static long dayKey(long t, TimeZone tz) { return localDay(t - 4 * 3600L, tz); }
    /** Local 04:00 on or before t (TodayModel.dayStartOf with a given zone). */
    static long dayStart(long t, TimeZone tz) {
        GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(t * 1000L);
        c.set(GregorianCalendar.MILLISECOND, 0); c.set(GregorianCalendar.SECOND, 0); c.set(GregorianCalendar.MINUTE, 0); c.set(GregorianCalendar.HOUR_OF_DAY, 4);
        if (c.getTimeInMillis() / 1000L > t) c.add(GregorianCalendar.DAY_OF_MONTH, -1);
        return c.getTimeInMillis() / 1000L;
    }
    /** The same local clock time k days earlier. */
    static long daysBefore(long t, int k, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(t * 1000L); c.add(GregorianCalendar.DAY_OF_MONTH, -k); return c.getTimeInMillis() / 1000L; }
    /** Monday to Friday, for a local day number (1970-01-01 was a Thursday). */
    static boolean workday(long localDayNo) { int w = (int) Math.floorMod(localDayNo + 4, 7L); return w >= 1 && w <= 5; }
    static int minuteOfDay(long t, TimeZone tz) { long s = t + tz.getOffset(t * 1000L) / 1000L; return (int) (Math.floorMod(s, 86400L) / 60L); }

    // ------------------------------------------------------------------ the tier rule
    /** 0-100 from how far x lies beyond the WORSE edge of band b (worse = +1: higher is worse; -1: lower is worse), in band widths floored at minWidth. NaN without a band. */
    static double tierScore(double x, UsualRule.Band b, double minWidth, int worse) {
        double o = UsualRule.over(x, b, minWidth);
        if (Double.isNaN(o)) return Double.NaN;
        return 100.0 * clamp01(worse * o / FULL_OVER);
    }
    static int tierOf(double x, UsualRule.Band b, double minWidth) { if (b == null || !b.enough || Double.isNaN(x)) return 0; double o = UsualRule.over(x, b, minWidth); return o == 0 ? 0 : Math.abs(o) > UsualRule.CLEAR ? (o > 0 ? 2 : -2) : (o > 0 ? 1 : -1); }
    // 0.155.0 SAMEWORD begin
    /** The WORDS of a night figure, rounded first as Today and Recovery do (UsualRule.level); the scores keep the raw values. */
    static int word155(double x, UsualRule.Band b, double minWidth) { return b == null || !b.enough || Double.isNaN(x) ? 0 : UsualRule.level(x, b, 0, minWidth); }
    // 0.155.0 SAMEWORD end
    static UsualRule.Band band(List<Double> v) { double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return UsualRule.ofValues(a, a.length); }

    // ------------------------------------------------------------------ compute
    static Result compute(Input in) {
        Result R = new Result(); long now = in.nowTs; TimeZone tz = in.tz == null ? TimeZone.getDefault() : in.tz; R.at = now;
        // nights known at 'now': ended by then (a night with no end is taken as ended if its bed is over 16 h before now)
        List<Night> ns = new ArrayList<>();
        if (in.nights != null) for (Night n : in.nights) if (n != null && n.bed < now && (n.wake > 0 ? n.wake <= now : now - n.bed > 16 * 3600L)) ns.add(n);
        Collections.sort(ns, new Comparator<Night>() { @Override public int compare(Night a, Night b) { return Long.compare(a.bed, b.bed); } });
        Night last = ns.isEmpty() ? null : ns.get(ns.size() - 1);
        long wake = in.wakeTs > 0 && in.wakeTs <= now ? in.wakeTs : last != null && last.wake > 0 ? last.wake : 0L;

        sleepDebt(R.parts[P_DEBT], ns, in.goalH, now, tz);
        timeAwake(R.parts[P_AWAKE], wake, now);
        // was: regularity(R.parts[P_REGULAR], ns, tz);      // 0.155.0 OLDNIGHT (was)
        if (last != null && now - last.bed > BODY_MAX_AGE_D * 86400) R.parts[P_REGULAR].detail = "no recent night"; else regularity(R.parts[P_REGULAR], ns, tz);      // 0.155.0 OLDNIGHT
        // was: lateToBed(R.parts[P_LATE], ns, tz);      // 0.155.0 OLDNIGHT (was)
        if (last != null && now - last.bed > BODY_MAX_AGE_D * 86400) R.parts[P_LATE].detail = "no recent night"; else lateToBed(R.parts[P_LATE], ns, tz);      // 0.155.0 OLDNIGHT
        stages(R.parts[P_STAGES], ns, now);
        Map<Long, Day> days = new HashMap<>(); if (in.days != null) for (Day d : in.days) if (d != null) days.put(dayKey(d.start + 1, tz), d);
        effortToday(R.parts[P_EFFORT], days, now, tz);
        loadRatio(R.parts[P_RATIO], days, now, tz);
        lastNights(R.parts[P_NIGHTS], ns, now);
        week(R.parts[P_HRV7], ns, now, true);
        week(R.parts[P_RHR7], ns, now, false);
        illness(R.parts[P_ILL], ns, now);
        dayStress(R.parts[P_STRESS], in.stress, now, tz);

        double wsum = 0; int present = 0;
        for (int i = 0; i < PARTS; i++) if (R.parts[i].ok()) { wsum += WEIGHT[i]; present++; }
        boolean anchor = R.parts[P_DEBT].ok() || R.parts[P_NIGHTS].ok() || R.parts[P_HRV7].ok() || R.parts[P_RHR7].ok();
        if (!anchor || present < MIN_PARTS || wsum < MIN_WEIGHT - 1e-9) {
            StringBuilder m = new StringBuilder();
            if (!anchor) m.append("needs sleep debt or a body part from the nights. ");
            if (present < MIN_PARTS) m.append("has ").append(present).append(" of ").append(MIN_PARTS).append(" parts needed. ");
            else if (wsum < MIN_WEIGHT) m.append(String.format(Locale.UK, "the parts present carry %.0f %% of the weight, %d %% needed. ", 100 * wsum, Math.round(100 * MIN_WEIGHT)));
            for (int i = 0; i < PARTS; i++) if (!R.parts[i].ok()) m.append(NAME[i].toLowerCase(Locale.UK)).append(": ").append(R.parts[i].detail).append("; ");
            R.why = m.toString().trim();
            lanes(R, false);
            return R;
        }
        double tot = 0;
        for (int i = 0; i < PARTS; i++) { Part p = R.parts[i]; if (p.ok()) { p.weight = WEIGHT[i] / wsum; p.contrib = p.score * p.weight; tot += p.contrib; } }
        R.score = tot;
        R.addedToday = (R.parts[P_AWAKE].ok() ? R.parts[P_AWAKE].contrib : 0) + (R.parts[P_EFFORT].ok() ? R.parts[P_EFFORT].contrib : 0);
        lanes(R, true);
        return R;
    }

    private static void lanes(Result R, boolean pts) {
        for (int g = 0; g < GROUPS; g++) {
            double w = 0, s = 0, c = 0; boolean full = true, any = false;
            for (int i = 0; i < PARTS; i++) { Part p = R.parts[i]; if (p.group != g || !p.ok()) continue; any = true; w += WEIGHT[i]; s += WEIGHT[i] * p.score; c += p.contrib; full &= p.full; }
            R.lane[g] = w > 0 ? s / w : Double.NaN; R.lanePts[g] = pts ? c : Double.NaN; R.laneFull[g] = any && full;
        }
    }

    /** The last n days, each worked out at the same local clock time as in.nowTs (index n - 1 = now), each from what was known at its own time. */
    static Result[] days(Input in, int n) {
        Result[] out = new Result[n];
        for (int k = 0; k < n; k++) { int back = n - 1 - k; out[k] = back == 0 ? compute(in) : compute(in.copyAt(daysBefore(in.nowTs, back, in.tz))); }
        return out;
    }

    // ------------------------------------------------------------------ 1 sleep debt
    static void sleepDebt(Part p, List<Night> ns, double goalH, long now, TimeZone tz) {
        List<TodayModel.NightStat> st = new ArrayList<>(); for (Night n : ns) st.add(n.stat());
        SleepDebt.Out sd = SleepDebt.of(st, goalH, now, tz);
        String part = sd.skippedPartial > 0 ? " (" + sd.skippedPartial + " partial left out)" : "";
        if (sd.nights >= MIN_SLEEP_NIGHTS && !Double.isNaN(sd.weightedH)) {
            p.score = 100.0 * clamp01(sd.weightedH / DEBT_FULL_H); p.full = sd.nights >= FULL_SLEEP_NIGHTS;
            p.detail = String.format(Locale.UK, "%d of 7 nights%s, %.1f h a night under your %.1f h goal (recent first); 100 = 2 h", sd.nights, part, sd.weightedH, goalH);
        } else p.detail = "needs " + MIN_SLEEP_NIGHTS + " nights in the last 7 days; has " + sd.nights + part;
    }

    // ------------------------------------------------------------------ 2 time awake
    static void timeAwake(Part p, long wake, long now) {
        double h = wake > 0 ? (now - wake) / 3600.0 : Double.NaN;
        if (!Double.isNaN(h) && h >= 0 && h < 24.0) {
            p.score = 100.0 * clamp01((h - AWAKE_ZERO_H) / (AWAKE_FULL_H - AWAKE_ZERO_H));
            p.detail = String.format(Locale.UK, "%d h %02d min since the night ended; 0 to 6 h, 100 at 18 h", (int) h, (int) Math.floor((h - (int) h) * 60.0));
        } else p.detail = "no night ended in the last 24 h";
    }

    // ------------------------------------------------------------------ 3 sleep regularity (SRI on the sleep period)
    /** {SRI, day-pairs} over the 7 x 24 h before end; NaN with no pair. Blocks count with a whole night ending in them. */
    static double[] sri(List<Night> ns, long end) {
        final int M = 1440, D = SRI_DAYS; long start = end - D * 86400L;
        boolean[] asleep = new boolean[D * M], known = new boolean[D];
        for (Night n : ns) {
            if (n.wake <= 0 || n.wake <= start || n.bed >= end) continue;
            long a = Math.max(n.bed, start), b = Math.min(n.wake, end);
            int i0 = (int) Math.max(0, (a - start + 59) / 60), i1 = (int) Math.min(D * M, (b - start + 59) / 60);
            for (int i = i0; i < i1; i++) asleep[i] = true;
            if (!n.partial && n.wake > start && n.wake <= end) known[(int) Math.min(D - 1, (n.wake - start - 1) / 86400L)] = true;
        }
        int pairs = 0; long agree = 0;
        for (int k = 0; k + 1 < D; k++) { if (!known[k] || !known[k + 1]) continue; pairs++; for (int i = 0; i < M; i++) if (asleep[k * M + i] == asleep[(k + 1) * M + i]) agree++; }
        return pairs == 0 ? new double[] { Double.NaN, 0 } : new double[] { -100.0 + 200.0 * agree / ((double) M * pairs), pairs };
    }

    /** The end of the SRI window for a night ending at wake: local 15:00 on or after it, so every 24-h block (15:00 to 15:00) holds one main night, weekday or weekend. */
    static long sriEnd(long wake, TimeZone tz) {
        GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(wake * 1000L);
        c.set(GregorianCalendar.MILLISECOND, 0); c.set(GregorianCalendar.SECOND, 0); c.set(GregorianCalendar.MINUTE, 0); c.set(GregorianCalendar.HOUR_OF_DAY, 15);
        if (c.getTimeInMillis() / 1000L < wake) c.add(GregorianCalendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis() / 1000L;
    }

    static void regularity(Part p, List<Night> ns, TimeZone tz) {
        Night last = null; for (int i = ns.size() - 1; i >= 0; i--) if (ns.get(i).wake > 0) { last = ns.get(i); break; }
        if (last == null) { p.detail = "no night with a wake time"; return; }
        long end = sriEnd(last.wake, tz);
        double[] now = sri(ns, end);
        if (Double.isNaN(now[0]) || now[1] < SRI_MIN_PAIRS) { p.detail = "needs " + SRI_MIN_PAIRS + " pairs of following days with whole nights in the last 7; has " + (int) now[1]; return; }
        long wStart = end - SRI_DAYS * 86400L; List<Double> base = new ArrayList<>(); java.util.HashSet<Long> seen = new java.util.HashSet<>();
        for (Night n : ns) {
            if (n.wake <= 0 || n.partial) continue; long e = sriEnd(n.wake, tz);
            if (e > wStart || e <= wStart - (long) (USUAL_DAYS * 86400) || !seen.add(e)) continue;
            double[] s = sri(ns, e); if (s[1] >= SRI_MIN_PAIRS) base.add(s[0]);
        }
        UsualRule.Band b = band(base);
        if (!b.enough) { p.detail = String.format(Locale.UK, "regularity %.0f (100 = same times daily); needs %d earlier weeks to know your usual, has %d", now[0], UsualRule.MIN_N, b.n); return; }
        p.score = tierScore(now[0], b, SRI_FLOOR, -1); p.tier = tierOf(now[0], b, SRI_FLOOR); p.full = now[1] >= SRI_DAYS - 1;
        p.detail = String.format(Locale.UK, "%.0f over 7 days (100 = same times daily), %s (%.0f to %.0f); bed-to-wake only", now[0], UsualRule.words(p.tier), b.p25, b.p75);
    }

    // ------------------------------------------------------------------ 4 late to bed
    static void lateToBed(Part p, List<Night> ns, TimeZone tz) {
        if (ns.isEmpty()) { p.detail = "no night"; return; }
        Night last = ns.get(ns.size() - 1);
        boolean type = workday(SleepDebt.nightDay(last.bed, tz) + 1);
        List<Double> same = new ArrayList<>(), all = new ArrayList<>();
        for (Night n : ns) {
            if (n == last || n.bed >= last.bed || n.bed < last.bed - (long) (USUAL_DAYS * 86400)) continue;
            double m = bedMin(n.bed, tz); all.add(m); if (workday(SleepDebt.nightDay(n.bed, tz) + 1) == type) same.add(m);
        }
        UsualRule.Band b = band(same); boolean full = true;
        if (!b.enough) { b = band(all); full = false; }
        double x = bedMin(last.bed, tz);
        if (!b.enough) { p.detail = "needs " + UsualRule.MIN_N + " nights in the 30 days before to know your usual bed time; has " + all.size(); return; }
        p.score = tierScore(x, b, LATE_FLOOR_MIN, 1); p.tier = tierOf(x, b, LATE_FLOOR_MIN); p.full = full;
        p.detail = String.format(Locale.UK, "%s, %s before %s (%s to %s)%s", clock(x), p.tier > 0 ? UsualRule.words(p.tier).replace("higher", "later") : p.tier < 0 ? "earlier than usual" : "within your usual",
                type ? "a workday" : "a day off", clock(b.p25), clock(b.p75), full ? "" : "; all nights (too few of that kind)");
    }
    /** Minutes after local 18:00 (so a bed after midnight is not 'early'). */
    static double bedMin(long bed, TimeZone tz) { return Math.floorMod(minuteOfDay(bed, tz) - 18 * 60, 1440); }
    static String clock(double minAfter18) { int m = (int) Math.round(minAfter18) + 18 * 60; m = Math.floorMod(m, 1440); return String.format(Locale.UK, "%02d:%02d", m / 60, m % 60); }

    // ------------------------------------------------------------------ 5 deep + REM share
    static void stages(Part p, List<Night> ns, long now) {
        double ws = 0, ww = 0; int seen = 0, used = 0; double lastShare = Double.NaN; int lastTier = 0;
        for (int i = ns.size() - 1; i >= 0 && seen < BODY_NIGHTS; i--) {
            Night n = ns.get(i); if (now - n.bed > BODY_MAX_AGE_D * 86400) break;
            int rank = seen++; double w = BODY_NIGHTS - rank, x = n.stageShare();
            if (Double.isNaN(x)) continue;
            UsualRule.Band b = bandBefore(ns, n, 's');
            double s = tierScore(x, b, STAGE_FLOOR_PCT, -1); if (Double.isNaN(s)) continue;
            ws += w * s; ww += w; used++; if (Double.isNaN(lastShare)) { lastShare = x; lastTier = tierOf(x, b, STAGE_FLOOR_PCT); }
        }
        if (used >= MIN_BODY_NIGHTS) {
            p.score = ws / ww; p.tier = lastTier; p.full = used >= BODY_NIGHTS;
            p.detail = String.format(Locale.UK, "last night %.0f %% deep or REM, %s; low weight: the stager misses by 7-10 points a night", lastShare, UsualRule.words(lastTier));
        } else p.detail = "needs " + MIN_BODY_NIGHTS + " of the last 3 nights staged, with 5 staged nights in the 30 days before each";
    }

    /** The band of one measure on the nights in the 30 days before night n ('r' resting HR, 'h' RMSSD, 'b' breathing, 't' skin, 's' stage share). */
    static UsualRule.Band bandBefore(List<Night> ns, Night n, char m) {
        List<Double> v = new ArrayList<>();
        for (Night o : ns) { if (o.bed >= n.bed || o.bed < n.bed - (long) (USUAL_DAYS * 86400)) continue; double x = val(o, m); if (!Double.isNaN(x)) v.add(x); }
        return band(v);
    }
    static double val(Night n, char m) {
        switch (m) { case 'r': return n.hrLow5; case 'h': return n.rmssd > 0 ? n.rmssd : Double.NaN; case 'b': return n.br; case 't': return n.skin; case 's': return n.stageShare(); default: return Double.NaN; }
    }

    // ------------------------------------------------------------------ 6 effort so far today
    /** The load of day d from its start up to time t (whole hours, then a share of the hour t falls in). */
    static double loadTo(Day d, long t) {
        if (d.asOf > 0 && t >= d.asOf) return d.total();      // today: the current hour holds only what was done so far, it was cut a second time      // 0.155.0 HOURCUT
        double h = (t - d.start) / 3600.0; if (h <= 0) return 0; double s = 0;
        for (int k = 0; k < 24; k++) { if (k + 1 <= h) s += d.loadHour[k]; else { if (k < h) s += d.loadHour[k] * (h - k); break; } }
        return s;
    }
    static void effortToday(Part p, Map<Long, Day> days, long now, TimeZone tz) {
        Day d = days.get(dayKey(now, tz));
        if (d == null) { p.detail = "no effort record today"; return; }
        double e = TodayModel.effortOf(loadTo(d, now));
        p.score = 100.0 * clamp01(e / EFFORT_FULL);
        p.detail = String.format(Locale.UK, "%.1f of 21 so far today", e);
    }

    // ------------------------------------------------------------------ 7 load ratio (EWMA acute:chronic, finished days)
    /** {acute, chronic, ratio, known of the last 28, span days, imputed in the last 28}; null when not enough days. */
    static double[] ratio(Map<Long, Day> days, long now, TimeZone tz) {
        long today = dayKey(now, tz);
        double[] load = new double[LOAD_SPAN_DAYS]; boolean[] known = new boolean[LOAD_SPAN_DAYS]; boolean[] have = new boolean[LOAD_SPAN_DAYS];
        int first = -1;
        for (int i = 0; i < LOAD_SPAN_DAYS; i++) {                         // i = 0 the oldest, LOAD_SPAN_DAYS - 1 = yesterday
            Day d = days.get(today - LOAD_SPAN_DAYS + i);
            if (d == null) continue; have[i] = true; load[i] = d.total();
            known[i] = Double.isNaN(d.loggedH) || d.loggedH >= KNOWN_LOGGED_H;
            if (known[i] && first < 0) first = i;
        }
        if (first < 0) return null;
        int span = LOAD_SPAN_DAYS - first, k28 = 0;
        for (int i = LOAD_SPAN_DAYS - CHRONIC_N; i < LOAD_SPAN_DAYS; i++) if (known[i]) k28++;
        if (span < CHRONIC_N || k28 < MIN_KNOWN_DAYS) return new double[] { Double.NaN, Double.NaN, Double.NaN, k28, span, 0 };
        double[] sum = new double[2]; int[] cnt = new int[2];
        for (int i = first; i < LOAD_SPAN_DAYS; i++) if (known[i]) { int t = workday(today - LOAD_SPAN_DAYS + i) ? 1 : 0; sum[t] += load[i]; cnt[t]++; }
        double all = (sum[0] + sum[1]) / Math.max(1, cnt[0] + cnt[1]); int imputed = 0;
        for (int i = first; i < LOAD_SPAN_DAYS; i++) if (!known[i]) { int t = workday(today - LOAD_SPAN_DAYS + i) ? 1 : 0; load[i] = cnt[t] > 0 ? sum[t] / cnt[t] : all; if (i >= LOAD_SPAN_DAYS - CHRONIC_N) imputed++; }
        double seed = 0; int ns = Math.min(ACUTE_N, span); for (int i = first; i < first + ns; i++) seed += load[i]; seed /= ns;
        double la = 2.0 / (ACUTE_N + 1), lc = 2.0 / (CHRONIC_N + 1), a = seed, c = seed;
        for (int i = first; i < LOAD_SPAN_DAYS; i++) { a = load[i] * la + (1 - la) * a; c = load[i] * lc + (1 - lc) * c; }
        return new double[] { a, c, a / Math.max(c, CHRONIC_FLOOR), k28, span, imputed };
    }
    static void loadRatio(Part p, Map<Long, Day> days, long now, TimeZone tz) {
        double[] r = ratio(days, now, tz);
        if (r == null || Double.isNaN(r[2])) { p.detail = "needs " + MIN_KNOWN_DAYS + " known days of the last 28 (14 h logged each) and 4 weeks of days; has " + (r == null ? 0 : (int) r[3]); return; }
        p.score = 100.0 * clamp01((r[2] - RATIO_ZERO) / (RATIO_FULL - RATIO_ZERO)); p.full = r[5] == 0;
        p.detail = String.format(Locale.UK, "this week %.2f x your month (%.0f vs %.0f a day); 0 at 1.0, 100 at 1.5%s; not an injury risk",
                r[2], r[0], r[1], r[5] > 0 ? "; " + (int) r[5] + " short days filled in" : "");
    }

    // ------------------------------------------------------------------ 8 last 3 nights (resting HR + HRV)
    static void lastNights(Part p, List<Night> ns, long now) {
        double ws = 0, ww = 0; int seen = 0, used = 0; String first = "";
        for (int i = ns.size() - 1; i >= 0 && seen < BODY_NIGHTS; i--) {
            Night n = ns.get(i); if (now - n.bed > BODY_MAX_AGE_D * 86400) break;
            int rank = seen++; double w = BODY_NIGHTS - rank;
            UsualRule.Band br = bandBefore(ns, n, 'r'), bh = bandBefore(ns, n, 'h');
            double sr = tierScore(n.hrLow5, br, UsualRule.floor(UsualRule.RHR, br.med), 1), sh = tierScore(val(n, 'h'), bh, UsualRule.floor(UsualRule.HRV, bh.med), -1);
            double s = Double.isNaN(sr) ? sh : Double.isNaN(sh) ? sr : 0.5 * (sr + sh);
            if (Double.isNaN(s)) continue;
            ws += w * s; ww += w; used++;
            if (first.isEmpty()) {
                // was: int tr = tierOf(n.hrLow5, br, UsualRule.floor(UsualRule.RHR, br.med)), th = tierOf(val(n, 'h'), bh, UsualRule.floor(UsualRule.HRV, bh.med));      // 0.155.0 SAMEWORD (was)
                int tr = word155(n.hrLow5, br, UsualRule.floor(UsualRule.RHR, br.med)), th = word155(val(n, 'h'), bh, UsualRule.floor(UsualRule.HRV, bh.med));      // 0.155.0 SAMEWORD
                first = String.format(Locale.UK, "last night resting HR %s %s, HRV %s %s", Double.isNaN(n.hrLow5) ? "-" : String.format(Locale.UK, "%.0f", n.hrLow5), UsualRule.words(tr).replace(" than usual", ""),
                        Double.isNaN(n.rmssd) ? "-" : String.format(Locale.UK, "%.0f ms", n.rmssd), UsualRule.words(th).replace(" than usual", ""));
                p.tier = Math.abs(tr) >= Math.abs(th) ? tr : th;
            }
        }
        if (used >= MIN_BODY_NIGHTS) { p.score = ws / ww; p.full = used >= BODY_NIGHTS; p.detail = first + "; " + used + " nights 3:2:1"; }
        else p.detail = "needs " + MIN_BODY_NIGHTS + " of the last 3 nights with 5 nights in the 30 days before each";
    }

    // ------------------------------------------------------------------ 9 / 10 seven-day HRV and resting HR
    /** {mean, cv %, n} of the nights with bed in (t - 7 d, t]: HRV as the mean of ln RMSSD (cv of ln), resting HR plain. */
    static double[] weekOf(List<Night> ns, long t, boolean hrv) {
        double s = 0, s2 = 0; int n = 0;
        for (Night o : ns) { if (o.bed > t || o.bed <= t - WEEK_DAYS * 86400L) continue; double x = hrv ? (o.rmssd > 0 ? Math.log(o.rmssd) : Double.NaN) : o.hrLow5; if (Double.isNaN(x)) continue; s += x; s2 += x * x; n++; }
        if (n == 0) return new double[] { Double.NaN, Double.NaN, 0 };
        double m = s / n, cv = n >= MIN_CV_NIGHTS ? 100.0 * Math.sqrt(Math.max(0, (s2 - n * m * m) / (n - 1))) / Math.abs(m) : Double.NaN;
        return new double[] { m, cv, n };
    }
    static void week(Part p, List<Night> ns, long now, boolean hrv) {
        double[] w = weekOf(ns, now, hrv);
        if (w[2] < MIN_WEEK_NIGHTS) { p.detail = "needs " + MIN_WEEK_NIGHTS + " nights in the last 7 days; has " + (int) w[2]; return; }
        long cut = now - WEEK_DAYS * 86400L; List<Double> bm = new ArrayList<>(), bc = new ArrayList<>();
        for (Night o : ns) {
            if (o.bed > cut || o.bed <= cut - (long) (USUAL_DAYS * 86400)) continue;
            double[] x = weekOf(ns, o.bed, hrv); if (x[2] < MIN_WEEK_NIGHTS) continue;
            bm.add(hrv ? Math.exp(x[0]) : x[0]); if (!Double.isNaN(x[1])) bc.add(x[1]);
        }
        UsualRule.Band b = band(bm);
        double val = hrv ? Math.exp(w[0]) : w[0];
        if (!b.enough) { p.detail = String.format(Locale.UK, hrv ? "7-day HRV %.1f ms; needs 5 earlier 7-day figures in the 30 days before the week, has %d" : "7-day resting HR %.1f; needs 5 earlier 7-day figures in the 30 days before the week, has %d", val, b.n); return; }
        double fl = (hrv ? UsualRule.floor(UsualRule.HRV, b.med) : UsualRule.floor(UsualRule.RHR, b.med)) * WEEK_FLOOR;
        double s1 = tierScore(val, b, fl, hrv ? -1 : 1); p.tier = tierOf(val, b, fl); p.full = w[2] >= FULL_WEEK_NIGHTS;
        String cvText = "";
        if (hrv) {
            UsualRule.Band cb = band(bc); double s2 = Double.NaN;
            if (cb.enough && !Double.isNaN(w[1])) { double o = UsualRule.over(w[1], cb, CV_FLOOR); s2 = 100.0 * clamp01(Math.abs(o) / FULL_OVER);
                cvText = String.format(Locale.UK, "; swing %.1f %%, %s", w[1], UsualRule.words(tierOf(w[1], cb, CV_FLOOR)).replace(" than usual", "")); }
            p.score = Double.isNaN(s2) ? s1 : (1 - CV_SHARE) * s1 + CV_SHARE * s2;
        } else p.score = s1;
        p.detail = String.format(Locale.UK, hrv ? "%.1f ms over %d nights, %s (%.1f to %.1f)%s" : "%.1f bpm over %d nights, %s (%.1f to %.1f)%s", val, (int) w[2], UsualRule.words(p.tier), b.p25, b.p75, cvText);
    }

    // ------------------------------------------------------------------ 11 illness signs together
    static final int ILL_NIGHTS = 2; static final char[] ILL_M = { 'r', 'h', 'b', 't' }; static final int[] ILL_WORSE = { 1, -1, 1, 1 };
    static final String[] ILL_NAME = { "resting HR", "HRV", "breathing", "skin" };
    static double illFloor(char m, double med) { return m == 'r' ? UsualRule.floor(UsualRule.RHR, med) : m == 'h' ? UsualRule.floor(UsualRule.HRV, med) : m == 'b' ? UsualRule.floor(UsualRule.BREATHING, med) : UsualRule.floor(UsualRule.SKIN, med); }
    static void illness(Part p, List<Night> ns, long now) {
        double ws = 0, ww = 0; int seen = 0, used = 0; String first = "";
        for (int i = ns.size() - 1; i >= 0 && seen < ILL_NIGHTS; i--) {
            Night n = ns.get(i); if (now - n.bed > BODY_MAX_AGE_D * 86400) break;
            int rank = seen++; double c = 0; int have = 0; StringBuilder off = new StringBuilder();
            for (int k = 0; k < 4; k++) {
                double x = val(n, ILL_M[k]); UsualRule.Band b = bandBefore(ns, n, ILL_M[k]); if (Double.isNaN(x) || !b.enough) continue; have++;
                int t = tierOf(x, b, illFloor(ILL_M[k], b.med)) * ILL_WORSE[k];
                if (t > 0) { c += t == 2 ? 1.0 : 0.5; off.append(off.length() > 0 ? ", " : "").append(ILL_NAME[k]).append(t == 2 ? " clearly" : " a little"); }
            }
            if (have < 3) { if (rank == 0) break; continue; }
            double w = ILL_NIGHTS - rank; ws += w * 100.0 * clamp01((c - 1.0) / 2.0); ww += w; used++;
            if (rank == 0) { first = off.length() == 0 ? "last night none of the 4 worse than usual" : "last night worse: " + off; p.tier = (int) Math.min(2, Math.round(c)); }
        }
        if (used == 0 || first.isEmpty()) { p.detail = "needs 3 of resting HR, HRV, breathing and skin temperature on the newest night, with 5 nights before it"; return; }
        p.score = ws / ww; p.full = used >= ILL_NIGHTS;
        p.detail = first + "; 0 at one or none, 50 at two, 100 at three or more (resting HR, HRV, breathing, skin)";
    }

    // ------------------------------------------------------------------ 12 day stress
    static void dayStress(Part p, DayStress src, long now, TimeZone tz) {
        if (src == null) { p.detail = "no stress days"; return; }
        long ds = dayStart(now, tz); List<Double> uAll = new ArrayList<>(), uWork = new ArrayList<>(), uOff = new ArrayList<>();
        for (int j = STRESS_RECENT + 1; j <= STRESS_RECENT + STRESS_USUAL_DAYS; j++) {
            long d = daysBefore(ds, j, tz); double m = src.mean(d); if (Double.isNaN(m)) continue;
            uAll.add(m); (workday(dayKey(d + 1, tz)) ? uWork : uOff).add(m);
        }
        UsualRule.Band all = band(uAll), bw = band(uWork), bo = band(uOff);
        double ws = 0, ww = 0; int rn = 0; boolean full = true; String first = "";
        for (int j = 1; j <= STRESS_RECENT; j++) {
            long d = daysBefore(ds, j, tz); double m = src.mean(d); if (Double.isNaN(m) || !all.enough) continue;
            boolean wk = workday(dayKey(d + 1, tz)); UsualRule.Band b = wk ? bw : bo; boolean same = b.enough; if (!same) { b = all; full = false; }
            double w = STRESS_RECENT + 1 - j; ws += w * tierScore(m, b, src.floor(), 1); ww += w; rn++;
            if (first.isEmpty()) { int t = tierOf(m, b, src.floor()); p.tier = t;
                first = String.format(Locale.UK, "%s %.0f, %s for %s (%.0f to %.0f)", j == 1 ? "yesterday" : j + " days ago", m, UsualRule.words(t).replace(" than usual", ""), same ? (wk ? "a workday" : "a day off") : "any day", b.p25, b.p75); }
        }
        if (rn < MIN_STRESS_RECENT || !all.enough) { p.detail = "needs " + MIN_STRESS_RECENT + " of the last 3 finished days and " + UsualRule.MIN_N + " earlier days scored; has " + rn + " and " + all.n; return; }
        p.score = ws / ww; p.full = full && rn >= STRESS_RECENT && all.n >= FULL_STRESS_USUAL;
        p.detail = first + "; " + rn + " days 3:2:1, each against its kind of day" + (full ? "" : " (or all days)");
    }

    // ------------------------------------------------------------------ the page
    /** One line a part for the page: {name, score or '-', points or '', weight %, detail}. Missing parts say what they need. */
    static List<String[]> lines(Result R) {
        List<String[]> out = new ArrayList<>();
        for (int g = 0; g < GROUPS; g++) for (int i = 0; i < PARTS; i++) {
            Part p = R.parts[i]; if (p.group != g) continue;
            out.add(new String[] { p.name, p.ok() ? String.valueOf(Math.round(p.score)) : "-", p.ok() && R.scored() ? String.format(Locale.UK, "%.1f", p.contrib) : "",
                    String.valueOf(Math.round(100 * WEIGHT[i])), (p.full ? "" : "(fewer data) ") + p.detail });
        }
        return out;
    }
    static final String NO_TRUTH = "An estimate: twelve things the strap can see, each 0 to 100 against your usual or a fixed point, added with fixed weights. "
            + "Nothing here was checked against how tired you felt; there is no ground truth for fatigue on this strap.";
}
