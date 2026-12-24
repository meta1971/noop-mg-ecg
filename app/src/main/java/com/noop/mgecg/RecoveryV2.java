package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) on copy C (the strap sleeps on the ankle) time asleep is left out of the score, with the reason, and out of its usual: 5 of 7 such nights began 2 to 5.6 h early. Copies A and B (wrist) read exactly as before. Worked out at display, never stored: no NIGHT_RULE bump.
// FILE VERSION 0.148.0 (21 Dec 2026): (D) (agent RECOV) the HRV part's NUMBER: 0.6 from last night, 0.4 from the 7-night HRV balance (HrvBalance, the Trends card's figure), both on ln RMSSD against the mean +- SD of the usable earlier nights in the 30 days before (at least 5; SD floored 0.05 ln, never binds on strap A). last-night share = 100 x Phi((ln x - mean) / SD); 7-night share = 100 x Phi((7-night mean ln - mean) / (0.5 SD)), one smallest worthwhile change = one z (Vesterinen 2016 MSSE 48:1347; Javaloyes 2019 IJSPP 14:23; Plews 2012 EJAP 112:3729); under 3 nights in the last 7 days last night alone. 0.6 = the strap's measured reliability for one night (1 - residual variance vs the H10 / his night-to-night variance = 1 - (0.077 / 0.12)^2 = 0.59; the best one-night estimate leans on the recent average by the rest). Replaces the floored band for the NUMBER only: the HRV line's words and the ring's HRV lane keep UsualRule's tier of last night's value, as every other screen. Why (RECOV, strap A, 75 nights, halves = even / odd wake day): the old floor (20 % of the median, >= 3 ms) bound on 71 / 75 scored nights (even 33 / 35, odd 38 / 40; band IQR median 2.22 ms), so HRV was scored on a fixed 3 ms whatever his spread; the strap's single-night HRV follows a chest strap only r .74 (7 H10 nights, slope .48, residual SD .077 ln against his own 30-night SD .095-.149) while sleeping HR matched it within 0.15 bpm on 6 / 6 nights; with that error put back in (Monte Carlo, 200 runs), the share of the score's spread that is measurement error falls 12.2 % -> 9.3 % (even 11.0 -> 8.7, odd 13.1 -> 9.8), the score's SD 16.3 -> 15.9, past scores move 3.1 points on average (max 9.2; 6 / 75 change band). No ground truth: steadier and less error-driven, not proven closer to how he felt. Weights, the other parts, quality rules, bands and the 1-99 limit are unchanged. Recovery is worked out at display and export, never stored: no NIGHT_RULE bump.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141 N10: SETTLE_WHY says 'mostly very early or very late' in place of 'nearly always' (the audit: 57 % of 74 nights under 15 % and 28 % over 85 %, 85 % at the ends). Text only; no weight or score changes.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) sleep audit of 15 Dec. (C) HR settling: weight 0, shown, not counted (as blood oxygen): on 74 nights its part was bimodal (57 % of nights under 15 %, 28 % over 85 %) and flipped between about 2 and 98 points on a 1-2 bpm difference between the halves' lowest heart rates (audit Q2, INFERRED); the other five keep their proportions, scaled to sum to 1 (HRV .35, sleeping HR .25, sleep .15, breathing .10, skin .10, each / 0.95). (D) Breathing's quality rule: since 0.141.0 the night breathing value also comes from wrist movement, so beat coverage no longer says how well it was measured; now the share of the night's asleep 5-min windows with a counted breathing value (Night.brShare = SleepNight.brShare): >= BR_SHARE_FULL (0.50) full weight, BR_SHARE_HALF (0.30) to 0.50 half (striped), under 0.30 left out. The thresholds are a 0.141.0 choice (INFERRED: the measured fused coverage on his 8 H10 nights was about 0.6-0.68, on a different denominator), not measured. A night without the share (every night read back from night_stats, which keeps no window count) keeps the 0.123.0 beat-coverage rule for breathing. HRV keeps the beat-coverage rule.
// FILE VERSION 0.126.0 (9 Dec 2026): the level / colour of a ring score is judged on the whole number the screens print (RingRules.shown), so the word and the number never disagree (66.6 printed 67 and read 'partly' before).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): WIRED IN. Recovery v2 replaces v1 wherever recovery is used (Today, the ring page, Trends, mg_nights.csv; TodayModel.recoveryNow) unless
//   Research > 'Recovery: the old rule (v1)' is on (RingRules.recoveryV1). The bands come from RingRules (67 / 34, one place). of(NightStat) now fills HR settling (lowTs / firstSleep / end),
//   beat coverage and deep + REM from the night_stats columns NIGHT_RULE 11 adds; context parts (effort and stress the day before) from the day-load history (DayLoad).
// FILE VERSION 0.123.0-REC2 (7 Dec 2026): NEW (REC2, prototype; not called by any screen, TodayModel.recovery unchanged). RECOVERY v2: the night judged on six things the strap
//   measures instead of two, each against YOUR usual by THE usual rule (UsualRule: p25-p75 of the nights in the 30 days before, 5 needed, the one floor table, three tiers),
//   each turned into 0-100 on its own line, combined with fixed, stated weights. Nothing here is fitted to how anyone felt: there is no ground truth for recovery on this strap.
//   Ame 7 Dec 21:15: "Use more data points to get a better representation of recovery."
//
// WHAT THE PUBLIC COMPOSITES USE (method notes, not their formulas):
//   WHOOP Recovery: HRV, resting heart rate, sleep (slept vs needed), respiratory rate; HRV carries the most weight, sleep less (WHOOP Recovery 101,
//     https://www.whoop.com/thelocker/how-does-whoop-recovery-work-101/ ; podcast 84 'Recovery update', https://www.whoop.com/us/en/thelocker/podcast-84-recovery-update/).
//   Oura Readiness: lowest night heart rate vs your long-term average, HRV balance (14 days vs 3 months), body temperature (higher, or substantially lower, than usual),
//     recovery index (how early in the night the heart rate reaches its low; 'lowest point in the second half of the night: late meals, caffeine, alcohol, exercise'),
//     sleep, sleep balance, previous-day activity, activity balance (https://support.ouraring.com/hc/en-us/articles/360057791533).
//   Garmin Training Readiness: last night's sleep score, recovery time, HRV status, acute load, sleep history (3 nights), stress history (3 days)
//     (https://www8.garmin.com/manuals/webhelp/GUID-31D23DBB-57C2-4DF7-A0C9-8D1A00AB4BE7/EN-US/GUID-C21BE0C8-A08E-4DA1-B6C6-2E0E2DDDB372.html).
// RESEARCH BEHIND EACH PART:
//   HRV: ln RMSSD against the person's own spread is the most used marker of training response; single days are noisy, the 7-day rolling mean tracks adaptation
//     (Plews 2012, Eur J Appl Physiol, https://pubmed.ncbi.nlm.nih.gov/22367011/ ; Plews 2014 IJSPP, at least 3 values a week, https://pubmed.ncbi.nlm.nih.gov/24334285/ ;
//     Buchheit 2014 Front Physiol, resting HR and HRV, https://pmc.ncbi.nlm.nih.gov/articles/PMC3936188 ).
//   Sleeping heart rate and its timing: alcohol raises sleeping HR and lowers HRV in the first hours of sleep, dose-dependently (Pietila 2018, 4098 people,
//     https://pmc.ncbi.nlm.nih.gov/articles/PMC5878366 ); Oura's recovery index for the timing of the low.
//   Breathing: the nightly median is very stable within a person and rises with respiratory infection (Miller 2020 PLOS ONE, WHOOP, https://pmc.ncbi.nlm.nih.gov/articles/PMC7728254 ;
//     Natarajan 2021 npj Digit Med, rises with nocturnal HR, https://pmc.ncbi.nlm.nih.gov/articles/PMC8443549 ).
//   Skin temperature: illness raises nightly peripheral temperature against the person's baseline (Smarr 2020 Sci Rep, https://pmc.ncbi.nlm.nih.gov/articles/PMC7736301 ;
//     Mason 2022 Sci Rep TemPredict, https://pubmed.ncbi.nlm.nih.gov/35236896/ ).
//   Sleep stages from wrist devices are inconsistent against PSG (Chinoy 2021 Sleep, https://pmc.ncbi.nlm.nih.gov/articles/PMC8120339 ).
// HOW WELL THIS STRAP MEASURES EACH (the project's own checks):
//   HRV (app rule, SleepNight.rmssd; NOT HRV1): 3 H10 nights (MG_sleep124 --h10all, 7 Dec 20:46): whole night app 15.2 / 14.7 / 17.5 ms vs H10 12.2 / 14.3 / 14.5 (MAE 2.1 ms;
//     HRV1 2.8); on the same 5-min windows bias +2.0, MAE 2.0, log slope 0.50 (the app figure moves about half as much as the H10's). HRV1 report: in simulation the app rule
//     saturates at 20-28 ms true. Good enough to compare a night with your own nights; the score uses your spread, so the halved swing is partly absorbed.
//   Sleeping HR (hrLow5, B122-N2 rule): the same 3 nights, strap minus H10 heart rate median +0.0 to +0.1 bpm, |d| 0.5-0.6, within 5 bpm in 96-97 % of seconds. The best measured input.
//   Breathing: matched a WHOOP 5 at 9.4 a minute on one 3.5 h stretch (SleepNight header); B122-N2: not checked on a real night; a slow breather (6 a minute) can read ~9.9 (synthetic).
//   Skin: no reference thermometer; room and bedding move it. Relative change only, never a fever reading.
//   Time asleep: band state + the p60 rule (POST HOC); the sleep window matched a second strap.
//   NOT COUNTED (shown on their own lines, weight 0): blood oxygen (no oximeter calibration; ~30-s windows every ~20 min, Spo2 header); deep + REM (E0 vs the H10 recipe kappa
//     0.26-0.42 on 3 nights); pulse strength (R26 perfusion, relative, unvalidated, NightPerfusion header); the 7-night HRV mean, sleep debt, the day before's effort and stress
//     (load, not the body's answer to it; Fatigue counts them: counting them here too would count them twice, and every workday night would read worse whatever the body did).
//
// THE RULE (all constants below):
//   usual of a part = UsualRule.ofValues over the earlier nights with bed in the 30 days before this one (at least 5 values; the night itself never in it);
//   z = 1.349 x (x - median) / width, width = p75 - p25 floored by UsualRule.floor (one scale both sides: a half band from 30 nights is too noisy to scale on its own):
//     median -> 50, p25 / p75 -> 25 / 75 when the band sits evenly round its median, 'clearly outside' (more than a band width past the edge) -> about 2 or 98;
//   part 0-100 = 100 x Phi(z) when higher is better, 100 x Phi(-z) when lower is better; breathing and skin: higher is worse, lower gets no credit (50: a cool room or slow
//     breathing is not better recovery); blood oxygen the other way round;
//   tier (the ring's colour) = UsualRule.level at the printed precision (the words every other screen uses);
//   score = sum of weight x part over the parts that could be worked out, the weights scaled up to 1 (a missing part is left out, never filled), limited to 1-99;
//     needs HRV and sleeping heart rate; bands as DailyViews.recoveryColor (67+ recovered, 34-66 partly, under 34 not).
//   WEIGHTS (stated, fixed; HRV largest as in every public composite, then resting HR; the illness signs and sleep smaller): HRV 0.35, sleeping HR 0.25, time asleep 0.15,
//     breathing 0.10, skin 0.10, HR settling 0.05.
//     0.141.0 SLEEPPOLISH: HR settling 0 (shown, not counted); the five others in the same proportions summing to 1 (each / 0.95): 0.368, 0.263, 0.158, 0.105, 0.105.
//   DATA QUALITY: beat coverage = share of asleep seconds with a gate-ok interval (his 7 nights 30 Nov-7 Dec: 82-88 %). Under 70 %: HRV and breathing (both from the
//     intervals) count half and are striped; under 50 %: they are left out (so no score). A partial night (records under 90 %): every lane striped, time asleep left out.
//     0.141.0 SLEEPPOLISH: breathing has its own quality rule (share of asleep 5-min windows with a counted value: >= 0.50 full, 0.30-0.50 half, under 0.30 out); beat coverage stays HRV's rule and breathing's when the share is not known.
//   With only random night-to-night noise every part is uniform 0-100 (mean 50), except breathing / skin (mean 37.5: no credit on the low side), so an ordinary night
//   sits near 47. POST HOC constants (chosen here, not tested on his data): the coverage limits 70 / 50, the floors of the new parts, the settling floor of 10 points.
// Pure Java, no Android. RESEARCH ONLY: an estimate built from the strap's own records, not a medical measure.

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class RecoveryV2 {
    private RecoveryV2() {}

    // was: static final int VERSION = 1;      // 0.148.0 D (was)
    static final int VERSION = 2;      // 0.148.0 D: the HRV part's number = 0.6 last night + 0.4 the 7-night balance
    // 0.148.0 D begin
    /** 0.148.0 (D): share of the HRV part's number from last night (the rest from the 7-night balance, HrvBalance). */
    static final double HRV_NIGHT_SHARE = 0.6;      // = 1 - (0.077 / 0.12)^2 = 0.59: the share of the strap's night-to-night HRV spread a chest strap also sees (RECOV: 7 H10 nights; INFERRED)
    // 0.148.0 D end
    static final String OFF_WRIST = "left out: on the ankle the strap often calls sleep hours too early";      // 0.151.1 TRUTH
    static final double DAYS = UsualRule.DAYS;                                  // the usual window: 30 days before the night

    // ------------------------------------------------------------------ parts
    static final int HRV = 0, RHR = 1, SLEEP = 2, BREATH = 3, SKIN = 4, SETTLE = 5;                       // counted
    static final int SPO2 = 6, RESTORE = 7, PERF = 8, HRV7 = 9, DEBT = 10, EFFORT = 11, STRESS = 12, COVER = 13;      // shown, not counted
    static final int N_PARTS = 14, N_COUNTED = 6;
    static final String[] NAME = { "Heart rate variability", "Sleeping heart rate", "Time asleep", "Breathing", "Skin temperature", "Heart rate settling",
            "Blood oxygen", "Deep + REM sleep", "Pulse strength", "HRV, 7-night mean", "Sleep debt", "Effort the day before", "Stress the day before", "Beat coverage" };
    static final String[] SHORT = { "HRV", "Sleeping HR", "Sleep", "Breathing", "Temperature", "Settling", "SpO2", "Deep+REM", "Pulse", "HRV 7 nights", "Debt", "Effort", "Stress", "Coverage" };
    static final String[] UNIT = { "ms", "bpm", "min", "/min", "°C", "% of the night", "%", "min", "% of usual", "ms", "h", "of 21", "", "%" };
    // was: static final double[] WEIGHT = { 0.35, 0.25, 0.15, 0.10, 0.10, 0.05, 0, 0, 0, 0, 0, 0, 0, 0 };      // 0.141.0 SLEEPPOLISH (was)
    static final double[] WEIGHT = { 0.35 / 0.95, 0.25 / 0.95, 0.15 / 0.95, 0.10 / 0.95, 0.10 / 0.95, 0, 0, 0, 0, 0, 0, 0, 0, 0 };      // 0.141.0 SLEEPPOLISH (C): HR settling 0 (shown, not counted), the five others in their 0.123.0 proportions, summing to 1
    /** 0.141.0 SLEEPPOLISH (C): a part carries weight in the score (index under N_COUNTED and a weight above 0); HR settling stays a counted-index part with weight 0, shown, not counted. */
    static boolean counts(int p) { return p >= 0 && p < N_COUNTED && WEIGHT[p] > 0; }      // 0.141.0 SLEEPPOLISH
    /** 0.141.0 SLEEPPOLISH (C): why HR settling has no weight, for the screens. */
    // was: static final String SETTLE_WHY = "Where in the night your lowest 5 minutes fell (0 % = at first sleep, 100 % = at waking). Shown, not counted since 0.141.0: on 74 nights it was nearly always very early or very late, and a 1 to 2 bpm difference between the two halves of the night flipped it.";      // 0.141.0 SLEEPPOLISH      // 0.141.0 REVIEWFIX (was)
    static final String SETTLE_WHY = "Where in the night your lowest 5 minutes fell (0 % = at first sleep, 100 % = at waking). Shown, not counted since 0.141.0: on 74 nights it was mostly very early or very late, and a 1 to 2 bpm difference between the two halves of the night flipped it.";      // 0.141.0 REVIEWFIX (N10): 'nearly always' -> 'mostly' (85 % of the 74 nights at the ends)
    /** 0.141.0 SLEEPPOLISH (D): breathing's quality = the share of the night's asleep 5-min windows with a counted breathing value (Night.brShare): at least BR_SHARE_FULL full weight, BR_SHARE_HALF up to BR_SHARE_FULL half (striped), under BR_SHARE_HALF left out. A 0.141.0 choice, not measured (INFERRED: fused coverage about 0.6-0.68 on his 8 H10 nights). */
    static final double BR_SHARE_FULL = 0.50, BR_SHARE_HALF = 0.30;      // 0.141.0 SLEEPPOLISH
    /** 0.141.0 SLEEPPOLISH (C): the Recovery page's 'shown, not counted' sentence. */
    static String notCountedText() { return "Shown for context with no weight: how early in the night the heart rate settled (since 0.141.0; it flipped between very early and very late on a 1 to 2 bpm difference), blood oxygen (no oximeter check), deep + REM (the stager is not good enough per night), pulse strength (unvalidated), the 7-night HRV trend, sleep debt and the day before's effort and stress (that is load, which Fatigue counts; counting it here too would count it twice)."; }      // 0.141.0 SLEEPPOLISH
    /** 0.141.0 SLEEPPOLISH (D): the quality rules in words, from the constants. */
    static String qualityText() { return String.format(Locale.UK, "When beats cover under %.0f %% of the asleep time, HRV counts half and the night is striped; under %.0f %% HRV is left out. Breathing, which since 0.141.0 also comes from wrist movement, goes by the share of 5-minute stretches asleep that have a breathing value: under %.0f %% it counts half, under %.0f %% it is left out (limits chosen for 0.141.0, not measured). A night read back from storage keeps no stretch count, so for it breathing follows the beat rule.", COVER_HALF, COVER_DROP, 100 * BR_SHARE_FULL, 100 * BR_SHARE_HALF); }      // 0.141.0 SLEEPPOLISH
    /** Direction: UP_GOOD higher is better; DOWN_GOOD lower is better; UP_BAD higher is worse, lower gets no credit; DOWN_BAD lower is worse, higher no credit; NONE context only. */
    static final int UP_GOOD = 1, DOWN_GOOD = -1, UP_BAD = 2, DOWN_BAD = -2, NONE = 0;
    static final int[] DIR = { UP_GOOD, DOWN_GOOD, UP_GOOD, UP_BAD, UP_BAD, DOWN_GOOD, DOWN_BAD, UP_GOOD, NONE, UP_GOOD, NONE, NONE, NONE, NONE };
    /** Decimals the tier is judged at (as printed): HRV and resting HR whole (DailyViews KEY STATISTICS), sleep whole minutes (UxLogic), breathing and skin 1. */
    static final int[] DEC = { 0, 0, 0, 1, 1, 0, 0, 0, 0, 0, 1, 1, 0, 0 };
    /** Band-width floors of the parts UsualRule's table has no row for (POST HOC): settling 10 points of the night, deep + REM 20 min, pulse 10 %, debt 0.4 h,
     *  effort 2 of 21, stress 6, coverage 5 %. */
    static final double SETTLE_FLOOR = 10.0, RESTORE_FLOOR = 20.0, PERF_FLOOR = 10.0, DEBT_FLOOR = 0.4, EFFORT_FLOOR = 2.0, STRESS_FLOOR = 6.0, COVER_FLOOR = 5.0;
    /** Beat coverage (%): under COVER_HALF the interval parts count half (striped), under COVER_DROP they are left out. POST HOC. */
    static final double COVER_HALF = 70.0, COVER_DROP = 50.0;
    static final double Z_W = 1.349;                                          // a normal spread's IQR in SDs: an even band's edge reads 25 / 75
    static final double LOW_FROM = RingRules.REC_LOW_FROM, HIGH_FROM = RingRules.REC_HIGH_FROM;      // = DailyViews.recoveryColor / plan (one place: RingRules)
    static final int HRV7_NIGHTS = 7, HRV7_MIN = 3;                           // Plews: 7-day rolling mean, at least 3 values

    /** Band-width floor of part p (median med for HRV's relative floor). */
    static double floor(int p, double med) {
        switch (p) {
            case HRV: case HRV7: return UsualRule.floor(UsualRule.HRV, med);
            case RHR: return UsualRule.floor(UsualRule.RHR, med);
            case SLEEP: return 60.0 * UsualRule.floor(UsualRule.SLEEP, med);      // judged in minutes
            case BREATH: return UsualRule.floor(UsualRule.BREATHING, med);
            case SKIN: return UsualRule.floor(UsualRule.SKIN, med);
            case SPO2: return UsualRule.floor(UsualRule.SPO2, med);
            case SETTLE: return SETTLE_FLOOR;
            case RESTORE: return RESTORE_FLOOR;
            case PERF: return PERF_FLOOR;
            case DEBT: return DEBT_FLOOR;
            case EFFORT: return EFFORT_FLOOR;
            case STRESS: return STRESS_FLOOR;
            default: return COVER_FLOOR;
        }
    }

    // ------------------------------------------------------------------ one night's inputs
    static final class Night {
        long bed, end;
        double hrv = Double.NaN;            // ms, the app's nightly RMSSD (SleepNight.Night.rmssd = NightStat.rmssd)
        double rhr = Double.NaN;            // bpm, lowest 5-min median while asleep (hrLow5)
        double asleepH = Double.NaN;        // h asleep (the p60 rule)
        double br = Double.NaN;             // breaths a minute, night median
        double skin = Double.NaN;           // degC, night median after the warm-up
        double settle = Double.NaN;         // % of the asleep span (first sleep -> end) at which the lowest 5-min window's centre falls (settleOf)
        double spo2 = Double.NaN;           // %, median of the night's SpO2 windows
        double deepRemMin = Double.NaN;     // min, E0 deep + REM
        double perf = Double.NaN;           // pulse strength (R26 perfusion) as % of usual (NightPerfusion.pctOfUsual)
        double cover = Double.NaN;          // % of asleep seconds with a gate-ok beat interval (NaN = not known: no quality rule applied)
        double brShare = Double.NaN;        // 0.141.0 SLEEPPOLISH (D): share 0-1 of the night's asleep 5-min windows with a counted breathing value (SleepNight.brShare); NaN = not known (a stored night): breathing then keeps the beat-coverage rule
        double debtH = Double.NaN;          // sleep debt at this morning, h (SleepDebt.of(...).totalH)
        double effortBefore = Double.NaN;   // the effort of the day that ended at this bed, 0-21
        double stressBefore = Double.NaN;   // that day's stress score, 0-100
        boolean partial;                    // records cover under 90 % of the night, or the log starts / ends in it (NightStat.partial)
        boolean offWrist;      // 0.151.1 TRUTH: the strap sleeps on the ankle (copy C), where it calls sleep hours early: time asleep is left out of the score and of the usual

        double raw(int p) {
            switch (p) {
                case HRV: return hrv; case RHR: return rhr; case SLEEP: return Double.isNaN(asleepH) ? Double.NaN : 60.0 * asleepH; case BREATH: return br; case SKIN: return skin;
                case SETTLE: return settle; case SPO2: return spo2; case RESTORE: return deepRemMin; case PERF: return perf; case DEBT: return debtH;
                case EFFORT: return effortBefore; case STRESS: return stressBefore; case COVER: return cover; default: return Double.NaN;
            }
        }
    }

    /** The inputs TodayModel already keeps per night (hrv, sleeping HR, asleep, breathing, skin, SpO2, partial); the rest stay NaN. */
    static Night of(TodayModel.NightStat s) {
        Night n = new Night();
        if (s == null) return n;
        n.bed = s.bed; n.hrv = s.rmssd > 0 ? s.rmssd : Double.NaN; n.rhr = s.hrLow5; n.asleepH = s.tstH; n.br = s.br; n.skin = s.skin;
        n.spo2 = s.spo2Median > 0 ? s.spo2Median : Double.NaN; n.partial = s.partial;
        n.offWrist = CopyB.C;      // 0.151.1 TRUTH
        n.end = s.end;                                                                     // 0.123.0 (NIGHT_RULE 11): the night's end, coverage, settling, deep + REM
        n.cover = s.cover;
        n.brShare = s.brShare;                                                             // 0.141.0 SLEEPPOLISH (D): known for the latest night only (TodayModel.latestStat)
        n.settle = settleOf(s.lowTs, s.firstSleep, s.end);
        n.deepRemMin = Double.isNaN(s.deepMin) || Double.isNaN(s.remMin) ? Double.NaN : s.deepMin + s.remMin;
        return n;
    }

    /** 0.123.0: every stat as a Night (order kept). */
    static List<Night> ofAll(List<TodayModel.NightStat> all) {
        List<Night> out = new ArrayList<>();
        if (all != null) for (TodayModel.NightStat s : all) if (s != null) out.add(of(s));
        return out;
    }

    /** Where the low falls: the centre of the lowest 5-min window (start lowTs) as % of first sleep -> end; NaN when outside or unknown. */
    static double settleOf(long lowTs, long firstSleepTs, long endTs) {
        if (lowTs <= 0 || endTs <= firstSleepTs) return Double.NaN;
        double f = 100.0 * (lowTs + SleepNight.RHR_WIN_S / 2.0 - firstSleepTs) / (endTs - firstSleepTs);
        return f < 0 || f > 100 ? Double.NaN : f;
    }

    // ------------------------------------------------------------------ result
    static final class Part {
        int id; String name;
        double value = Double.NaN;          // last night's value in UNIT (time asleep and deep + REM in minutes)
        UsualRule.Band band;                // your usual (null when no earlier value)
        double score = Double.NaN;          // 0-100, NaN when not worked out or context only
        double weight, contrib;             // after scaling to the parts present; contrib = points of the final score
        int level;                          // UsualRule.level: -2 clearly lower .. 2 clearly higher (0 inside or no band)
        int good;                           // the same in goodness terms: -2 clearly worse .. 2 clearly better (0 inside, or outside the side that gets no credit)
        boolean neutral;                    // outside the usual on the side that gets no credit (breathing / skin lower, SpO2 higher) or a context part outside
        boolean sure = true;                // false: partial night or low beat coverage (the ring stripes it)
        boolean counted;                    // carries weight in this night's score
        String note = "";                   // why missing / less certain
        double hrvNight = Double.NaN, hrvWeek = Double.NaN;      // 0.148.0 D: the HRV part's two shares (0-100); hrvWeek NaN = under 3 nights in 7 days
        HrvBalance.Result bal;                                   // 0.148.0 D: the 7-night balance behind hrvWeek (HRV part only)
        boolean ok() { return !Double.isNaN(score); }
        boolean hasUsual() { return band != null && band.enough; }
    }

    static final class Result {
        final Part[] parts = new Part[N_PARTS];
        double score = Double.NaN;          // 1-99, NaN when not scored
        String why = "";                    // when not scored
        int baseNights;                     // earlier nights inside the 30-day window
        boolean partial, lowCover;
        Result() { for (int i = 0; i < N_PARTS; i++) { parts[i] = new Part(); parts[i].id = i; parts[i].name = NAME[i]; } }
        boolean scored() { return !Double.isNaN(score); }
        int band() { return bandOf(score); }
    }

    /** 3 recovered (67+), 2 partly (34-66), 1 not recovered, 0 not scored; on the whole number the screens print (66.5 and over counts as 67). */
    static int bandOf(double s) { s = RingRules.shown(s); return Double.isNaN(s) ? 0 : s >= HIGH_FROM ? 3 : s >= LOW_FROM ? 2 : 1; }      // 0.126.0: judged on the printed whole number
    static String bandName(int b) { return b == 3 ? "Recovered" : b == 2 ? "Partly recovered" : b == 1 ? "Not recovered" : "Not scored"; }

    // ------------------------------------------------------------------ the numbers
    /** z of x on your usual: 1.349 x distance from the median in band widths (width floored as UsualRule.width): median 0, an even band's edges -/+0.6745 (normal quartiles). */
    static double zOf(double x, UsualRule.Band b, double fl) {
        if (b == null || !b.enough || Double.isNaN(x)) return Double.NaN;
        double w = b.width(fl); if (!(w > 0)) w = 1e-9;
        return Z_W * (x - b.med) / w;
    }

    /** 0-100 from z by the part's direction (NaN for context parts). */
    static double partScore(int dir, double z) {
        if (Double.isNaN(z)) return Double.NaN;
        switch (dir) {
            case UP_GOOD: return 100.0 * TodayModel.phi(z);
            case DOWN_GOOD: return 100.0 * TodayModel.phi(-z);
            case UP_BAD: return z > 0 ? 100.0 * TodayModel.phi(-z) : 50.0;
            case DOWN_BAD: return z < 0 ? 100.0 * TodayModel.phi(z) : 50.0;
            default: return Double.NaN;
        }
    }

    /** Goodness tier from UsualRule's level by direction; [1] = 1 when outside on the no-credit side (or a context part outside). */
    static int[] goodOf(int dir, int level) {
        if (level == 0) return new int[] { 0, 0 };
        switch (dir) {
            case UP_GOOD: return new int[] { level, 0 };
            case DOWN_GOOD: return new int[] { -level, 0 };
            case UP_BAD: return level > 0 ? new int[] { -level, 0 } : new int[] { 0, 1 };
            case DOWN_BAD: return level < 0 ? new int[] { level, 0 } : new int[] { 0, 1 };
            default: return new int[] { 0, 1 };
        }
    }

    /** The geometric mean of HRV over now and the earlier nights with bed in the HRV7_NIGHTS days up to now (needs HRV7_MIN), ms. */
    static double hrv7(Night now, List<Night> earlier) {
        double s = 0; int n = 0;
        if (now.hrv > 0 && !(now.cover < COVER_DROP)) { s += Math.log(now.hrv); n++; }
        for (Night e : earlier) if (e.bed < now.bed && e.bed >= now.bed - HRV7_NIGHTS * 86400L + 3600L && e.hrv > 0 && !(e.cover < COVER_DROP)) { s += Math.log(e.hrv); n++; }
        return n >= HRV7_MIN ? Math.exp(s / n) : Double.NaN;
    }

    /** Whether earlier night e may stand in the usual of part p (time asleep: not partial; interval parts: coverage not under COVER_DROP). */
    static boolean usable(int p, Night e) {
        if (p == SLEEP && e.partial) return false;
        if (p == SLEEP && e.offWrist) return false;      // 0.151.1 TRUTH
        // was: if ((p == HRV || p == BREATH || p == HRV7) && e.cover < COVER_DROP) return false;      // 0.141.0 SLEEPPOLISH (was)
        if ((p == HRV || p == HRV7) && e.cover < COVER_DROP) return false;      // 0.141.0 SLEEPPOLISH: HRV keeps the beat-coverage rule
        if (p == BREATH && brDrop(e)) return false;      // 0.141.0 SLEEPPOLISH (D): breathing by its own quality (beat coverage when the share is not known)
        return true;
    }
    /** 0.141.0 SLEEPPOLISH (D): breathing left out: share known and under BR_SHARE_HALF; share not known: beat coverage under COVER_DROP (the 0.123.0 rule). */
    static boolean brDrop(Night n) { return Double.isNaN(n.brShare) ? n.cover < COVER_DROP : n.brShare < BR_SHARE_HALF; }      // 0.141.0 SLEEPPOLISH
    /** 0.141.0 SLEEPPOLISH (D): breathing counts half: not left out and share under BR_SHARE_FULL; share not known: beat coverage under COVER_HALF (the 0.123.0 rule). */
    static boolean brHalf(Night n) { return !brDrop(n) && (Double.isNaN(n.brShare) ? n.cover < COVER_HALF : n.brShare < BR_SHARE_FULL); }      // 0.141.0 SLEEPPOLISH
    /** 0.141.0 SLEEPPOLISH (D): the breathing part's note under the share rule: 'left out: a breathing value in 24 % of the 5-minute stretches asleep (under 30 %)' / 'counts half: ... (under 50 %)'. */
    static String brNote(Night n, boolean drop) { return String.format(Locale.UK, "%s: a breathing value in %.0f %% of the 5-minute stretches asleep (under %.0f %%)", drop ? "left out" : "counts half", Math.floor(100.0 * n.brShare), 100.0 * (drop ? BR_SHARE_HALF : BR_SHARE_FULL)); }      // 0.141.0 SLEEPPOLISH
    // 0.148.0 D begin

    /** 0.148.0 (D): the HRV part's number: HRV_NIGHT_SHARE x last night + the rest x the 7-night balance, both against the mean +- SD of ln RMSSD of the usable nights
     *  in win (the 30 days before; HrvBalance.of: at least 5, SD floored); the 7-night half needs 3 nights in the last 7 days, else last night alone. P.score left as it was
     *  (the 0.141.0 floored band) only when HrvBalance has no usual, which cannot happen when P has a band (both need 5 usable nights in the same window). */
    static void hrvNumber(Part P, Night now, List<Night> win) {
        int n = win.size() + 1; long[] b = new long[n]; double[] h = new double[n], c = new double[n];
        for (int i = 0; i < win.size(); i++) { Night e = win.get(i); b[i] = e.bed; h[i] = e.hrv; c[i] = e.cover; }
        b[n - 1] = now.bed; h[n - 1] = now.hrv; c[n - 1] = now.cover;
        HrvBalance.Result r = HrvBalance.of(now.bed, b, h, c);
        if (Double.isNaN(r.mu) || !(now.hrv > 0)) return;
        P.bal = r;
        P.hrvNight = 100.0 * TodayModel.phi((Math.log(now.hrv) - r.mu) / r.sd);
        P.hrvWeek = r.enough() ? 100.0 * TodayModel.phi(r.z) : Double.NaN;
        P.score = Double.isNaN(P.hrvWeek) ? P.hrvNight : HRV_NIGHT_SHARE * P.hrvNight + (1.0 - HRV_NIGHT_SHARE) * P.hrvWeek;
    }
    // 0.148.0 D end

    /**
     * Recovery v2 of night now against the earlier nights (any order; nights at or after now.bed, and before the 30-day window, are ignored).
     */
    static Result compute(Night now, List<Night> earlier) {
        Result R = new Result();
        if (now == null) { R.why = "no night"; return R; }
        List<Night> win = new ArrayList<>();
        if (earlier != null) for (Night e : earlier) if (e != null && e.bed < now.bed && e.bed >= now.bed - (long) (DAYS * 86400L)) win.add(e);
        R.baseNights = win.size();
        R.partial = now.partial;
        R.lowCover = now.cover < COVER_HALF;
        boolean dropBeats = now.cover < COVER_DROP, halfBeats = !dropBeats && now.cover < COVER_HALF;
        boolean dropBr = brDrop(now), halfBr = brHalf(now);      // 0.141.0 SLEEPPOLISH (D): breathing's own quality (= dropBeats / halfBeats when the share is not known)
        for (int p = 0; p < N_PARTS; p++) {
            Part P = R.parts[p];
            double[] vals = new double[win.size()]; int k = 0;
            if (p == HRV7) { for (Night e : win) if (usable(p, e)) { double v = hrv7(e, win); if (!Double.isNaN(v)) vals[k++] = v; } }
            else for (Night e : win) if (usable(p, e)) { double v = e.raw(p); if (!Double.isNaN(v) && !Double.isInfinite(v)) vals[k++] = v; }
            P.band = UsualRule.ofValues(vals, k);
            double x = p == HRV7 ? hrv7(now, win) : now.raw(p);
            if (Double.isInfinite(x)) x = Double.NaN;
            // was: if ((p == HRV || p == BREATH) && dropBeats && !Double.isNaN(x)) { P.note = String.format(Locale.UK, "left out: beats on %.0f %% of the night (under %.0f %%)", now.cover, COVER_DROP); x = Double.NaN; }      // 0.141.0 SLEEPPOLISH (was)
            if ((p == HRV && dropBeats || p == BREATH && dropBr) && !Double.isNaN(x)) { P.note = p == BREATH && !Double.isNaN(now.brShare) ? brNote(now, true) : String.format(Locale.UK, "left out: beats on %.0f %% of the night (under %.0f %%)", now.cover, COVER_DROP); x = Double.NaN; }      // 0.141.0 SLEEPPOLISH (D)
            if (p == SLEEP && now.partial && !Double.isNaN(x)) { P.note = "left out: part of the night is missing"; x = Double.NaN; }
            if (p == SLEEP && now.offWrist && !Double.isNaN(x)) { P.note = OFF_WRIST; x = Double.NaN; }      // 0.151.1 TRUTH
            P.value = x;
            if (now.partial) P.sure = false;
            if (Double.isNaN(x)) { if (P.note.isEmpty()) P.note = "no value last night"; continue; }
            // was: if ((p == HRV || p == BREATH) && halfBeats) { P.sure = false; P.note = String.format(Locale.UK, "counts half: beats on %.0f %% of the night", now.cover); }      // 0.141.0 SLEEPPOLISH (was)
            if (p == HRV && halfBeats || p == BREATH && halfBr) { P.sure = false; P.note = p == BREATH && !Double.isNaN(now.brShare) ? brNote(now, false) : String.format(Locale.UK, "counts half: beats on %.0f %% of the night", now.cover); }      // 0.141.0 SLEEPPOLISH (D)
            if (!P.band.enough) { P.note = "needs " + UsualRule.MIN_N + " earlier nights in " + (int) DAYS + " days; has " + P.band.n; continue; }
            double fl = floor(p, P.band.med);
            P.level = UsualRule.level(x, P.band, DEC[p], fl);
            int[] g = goodOf(DIR[p], P.level); P.good = g[0]; P.neutral = g[1] == 1;
            P.score = partScore(DIR[p], zOf(x, P.band, fl));
            if (p == HRV) hrvNumber(P, now, win);      // 0.148.0 D: the number from last night and the 7-night balance (the tier above stays UsualRule's)
        }
        // combine the counted parts
        Part h = R.parts[HRV], r = R.parts[RHR];
        if (!h.ok() || !r.ok()) {
            StringBuilder m = new StringBuilder("Needs heart rate variability and sleeping heart rate against your usual. ");
            if (!h.ok()) m.append("HRV: ").append(h.note).append(". ");
            if (!r.ok()) m.append("Sleeping heart rate: ").append(r.note).append('.');
            R.why = m.toString().trim();
            return R;
        }
        double wsum = 0;
        double[] w = new double[N_COUNTED];
        for (int p = 0; p < N_COUNTED; p++) {
            if (!R.parts[p].ok()) continue;
            // was: w[p] = WEIGHT[p] * ((p == HRV || p == BREATH) && halfBeats ? 0.5 : 1.0);      // 0.141.0 SLEEPPOLISH (was)
            if (!counts(p)) continue;      // 0.141.0 SLEEPPOLISH (C): HR settling (weight 0) is shown, not counted
            w[p] = WEIGHT[p] * (p == HRV && halfBeats || p == BREATH && halfBr ? 0.5 : 1.0);      // 0.141.0 SLEEPPOLISH (D)
            wsum += w[p];
        }
        double tot = 0;
        for (int p = 0; p < N_COUNTED; p++) {
            Part P = R.parts[p];
            if (!P.ok()) continue;
            if (!counts(p)) continue;      // 0.141.0 SLEEPPOLISH (C)
            P.counted = true; P.weight = w[p] / wsum; P.contrib = P.weight * P.score; tot += P.contrib;
        }
        R.score = Math.max(1.0, Math.min(99.0, tot));
        return R;
    }

    // ------------------------------------------------------------------ the ring: the last N nights, lane 0 = the score band, lanes 1-5 = the inputs by tier
    /** The input lanes outward from the score band (heaviest nearest the sphere). */
    static final int[] LANE_PART = { HRV, RHR, SLEEP, BREATH, SKIN };
    /** Tier categories of an input lane. */
    static final int CAT_NONE = 0, CAT_WITHIN = 1, CAT_BETTER = 2, CAT_BETTER2 = 3, CAT_WORSE = 4, CAT_WORSE2 = 5, CAT_OTHER = 6, CAT_OTHER2 = 7;

    static int catOf(Part P) {
        if (Double.isNaN(P.value) || !P.hasUsual()) return CAT_NONE;
        if (P.neutral) return Math.abs(P.level) == 2 ? CAT_OTHER2 : CAT_OTHER;
        if (P.good == 0) return CAT_WITHIN;
        return P.good > 0 ? (P.good == 2 ? CAT_BETTER2 : CAT_BETTER) : (P.good == -2 ? CAT_WORSE2 : CAT_WORSE);
    }

    static final class RingNight {
        Night night; Result res;
        int band;                                         // bandOf(score): 0 not scored
        final int[] cat = new int[LANE_PART.length];
        final boolean[] sure = new boolean[LANE_PART.length + 1];
    }

    /** The newest `last` nights of all (any order), oldest first, each judged against every night before it. */
    static List<RingNight> ring(List<Night> all, int last) {
        List<Night> s = new ArrayList<>(all);
        Collections.sort(s, new Comparator<Night>() { @Override public int compare(Night a, Night b) { return Long.compare(a.bed, b.bed); } });
        List<RingNight> out = new ArrayList<>();
        for (int i = Math.max(0, s.size() - last); i < s.size(); i++) {
            RingNight rn = new RingNight(); rn.night = s.get(i); rn.res = compute(s.get(i), s);
            rn.band = rn.res.band();
            rn.sure[0] = !rn.night.partial && !rn.res.lowCover;
            for (int k = 0; k < LANE_PART.length; k++) { Part P = rn.res.parts[LANE_PART[k]]; rn.cat[k] = catOf(P); rn.sure[k + 1] = P.sure; }
            out.add(rn);
        }
        return out;
    }

    // ------------------------------------------------------------------ text (one line per part)
    static String valueText(int p, double v) {
        if (Double.isNaN(v)) return "—";
        switch (p) {
            case SLEEP: case RESTORE: { long m = Math.round(v); return (m / 60) + " h " + String.format(Locale.UK, "%02d", m % 60); }
            case BREATH: case SKIN: case DEBT: case EFFORT: return String.format(Locale.UK, "%.1f", v);
            default: return String.format(Locale.UK, "%.0f", v);
        }
    }

    /** 'HRV 14 ms (usual 12-16): a little higher than usual, part 71, x 0.35 = 24.9 points' and the like. */
    static String line(Part P) {
        StringBuilder b = new StringBuilder(SHORT[P.id]).append(' ').append(valueText(P.id, P.value));
        if (!UNIT[P.id].isEmpty() && !Double.isNaN(P.value) && P.id != SLEEP && P.id != RESTORE) b.append(' ').append(UNIT[P.id]);
        if (P.hasUsual()) b.append(" (usual ").append(valueText(P.id, P.band.p25)).append('-').append(valueText(P.id, P.band.p75)).append(')');
        if (!Double.isNaN(P.value) && P.hasUsual()) b.append(": ").append(UsualRule.words(P.level));
        if (P.ok()) b.append(String.format(Locale.UK, ", part %.0f", P.score));
        // 0.148.0 D begin
        if (P.id == HRV && P.bal != null && !Double.isNaN(P.hrvNight)) b.append(Double.isNaN(P.hrvWeek) ? String.format(Locale.UK, " (last night only: under %d nights this week)", HrvBalance.MIN7)
                : String.format(Locale.UK, " (last night %.0f x 0.6 + 7-night %.1f ms vs your range %.1f-%.1f ms: %.0f x 0.4)", P.hrvNight, P.bal.ms7(), P.bal.lo(), P.bal.hi(), P.hrvWeek));      // 0.148.0 D
        // 0.148.0 D end
        if (P.counted) b.append(String.format(Locale.UK, " x %.2f = %.1f points", P.weight, P.contrib));
        else if (WEIGHT[P.id] == 0) b.append(", not counted");
        if (!P.note.isEmpty() && (Double.isNaN(P.value) || !P.sure || !P.hasUsual())) b.append(" [").append(P.note).append(']');
        return b.toString();
    }
}
