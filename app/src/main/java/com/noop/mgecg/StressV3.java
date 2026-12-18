package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (REVIEWFIX) review 145: F1 load() extends stress_min under MIN_LOCK (single flight: the 90-s stuck guard or RingDetail / StressFullActivity can no longer start a second 14-day read); F5 brLine labels the day breathing '(not checked)'; NIT 6 hrvLine words 'HRV points in K min, from N still minutes today (10 needed for a day reading)' (no score change).
// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) the HRV parts by day come from STILL minutes only: MinuteAgg keeps a minute's beat-interval pairs (sign 2, HRV) and its breathing beats only when the minute passes StillGate (wrist still: byte 63 = 0 in 90 % of its 60 s, median dyn_g <= 0.015 g, awake state 0 / 1 in 80 %, wrist angle steady within 10 degrees, pulse lock held in 80 %); MIN_RULE 1 -> 2 empties stress_min once and rebuilds it from r18 (the existing rule path; hr, steps, arm work and the other columns are made as before). Result.stillMin (today's awake minutes with STILL_PAIRS, 40, or more kept pairs; dayval tweak: only such minutes enter the day HRV window, which needs DAY_HRV_MIN_PAIRS 180, was 120), hrvMeasMin (minutes with an HRV value), brTodayN (minutes with a breathing value); hrvLine / brLine say how many still minutes each part is based on, or 'too few' instead of a number. The heart-rate sign (1) and the score's rules are unchanged.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): WIRED IN (RingRules.STRESS_V3): the Stress ring, its page, StressFullActivity, RingDetail and Fatigue v2's day stress read v3; load(db)
//   keeps the minutes of the last 14 days in table stress_min (MIN_RULE; the first run reads 14 days of r18 records once, then only the new minutes) and scores them. VO2 max keeps
//   stress v2's still baseline (HealthModel.Data.stressV2, Ame's decision 7 Dec). Still OPEN from STR3: no run on his export yet, no daytime H10 check of HRV / breathing, the 15 C
//   indoor line is a guess, phone timing not measured.
// FILE VERSION 0.123.0-proto (7 Dec 2026): (STR3) NEW, PROTOTYPE, NOT WIRED IN. The STRESS estimate, version 3: more of the strap's data, scored per MINUTE. StressModel (v2) is unchanged and stays the app's figure until this is chosen.
// Ame 7 Dec 21:15: "Use more data points to get a better representation of recovery. Also stress and fatigue." An ESTIMATE with NO ground truth on this strap: nothing below was fitted to how anyone felt; every weight,
// percentile and limit is a choice, written here so it can be checked. Research only; not a medical measure.
//
// WHAT IT SCORES: each awake MINUTE (04:00 to now; asleep minutes and the first hour after the night's end are not scored, as v2) gets 0-100 points from up to three signs; low under 20, medium 20-49, high 50 and over (= v2).
//  1 HEART RATE ABOVE YOUR EXPECTED (0-100 points, the main sign; v2's scale: 3 % above reads 0, 25 % above reads 100). The minute's heart rate = the median of byte 22 over the minute, then the median of it and
//    its neighbours (3 minutes; a single minute is noisier than v2's 5, and the 20th percentile of a noisier value sits lower). Expected = YOUR OWN heart rate at this movement AND arm work AND time of day:
//    - movement = this minute's steps (the app's one step rule, MgCalibrations.stepDelta), five bands as v2 (0, 1-4, 5-19, 20-39, 40+ a minute); 100 or more steps read at heart rate minus 24 (MgCalibrations.walkHr);
//    - ARM WORK (new) = the share of the minute's seconds whose accel step (R18 float @41, the largest change of |a| between the 100 Hz samples of that second; >= 0.05 g = the app's 'moving' line: AlertWatch,
//      Spo2) is 0.05 g or more; four bands cut at YOUR OWN 60th / 80th / 93rd percentiles of awake minutes over 14 days. Lifting, digging and carrying move the arms and raise the heart rate with few steps: v2
//      read that as stress (on the synthetic days below v2 called 96 % of heavy-lifting minutes high);
//    - each cell (step band x arm band) holds a PERCENTILE of your heart rate over 14 days (60 minutes or more), taken from STEADY minutes only (no harder load in the 10 minutes before): the 20th where you
//      are still (v2's), rising with the load level L = (step band - 1, not below 0) + arm band, at most 3: 20 / 30 / 40 / 50th. Why: under load the spread of heart rate is mostly how hard you work, not stress,
//      so 'above your 20th percentile' would call most hard minutes stress. Interpolated along steps between the cells' centres; never falls as steps or arm work rise (v2's rule);
//    - the heart rate lags the load: after a harder minute the expectation falls back to this minute's with a 5-minute time constant (over at most 20 minutes) - the recovery after lifting is not stress;
//    - time of day: v2's offset (20th percentile of what movement leaves, per clock hour, 100 minutes or more, smoothed over the neighbouring hours), from steady load-0 minutes only;
//    - POSTURE (new, switches itself on): in quiet minutes the wrist's mean gravity (R18 f32 @45/49/53) falls in two clusters of YOUR quiet minutes (k-means on the unit vector); each cluster gets its own offset
//      (its 20th percentile of what is left), but only when both hold 120 minutes or more and they differ by 3 bpm or more (capped at 8). The wrist reports the FOREARM's angle, not the trunk's: arm hanging
//      (often standing) against forearm level (often sitting). Standing raises the heart rate over sitting, so a still minute standing at work is not read as stress.
//    QUIET (for 2, 3 and posture) = 4 steps or fewer, under 15 % of seconds moving, not recovering from load (expectation raised under 3 bpm).
//  2 HRV LOWER THAN YOURS AT THIS HEART RATE (0-15 points; quiet minutes only). Robust RMSSD over the 5 minutes centred on the minute from gate-ok beat intervals (byte 33 high nibble 0, byte 108 not -128;
//    300-2000 ms; within 20 % of the median of the 10 before; neighbours 2 s or less apart): r = 1.4826 x median |difference| (pair-weighted median of the minutes' medians), then the HRV1 floor
//    sqrt(max(r^2 - 10^2, 0.09 r^2)) (HRV1 report, 7 Dec). Compared, in logs, with YOUR still awake minutes in the same 5-bpm heart-rate band over 14 days (median, 1.4826 x MAD, at least 0.10): HRV falls as heart
//    rate rises (Sacha 2014, Ann Noninvasive Electrocardiol 19:207; de Geus 2019, Psychophysiology 56:e13287), so the band takes heart rate out. Points = 15 x clamp((-z - 1) / 2, 0, 1) (0 above 1 spread below your usual, 15 at 3). Needs 120 pairs.
//    LIMITS (this strap): gate-ok interval timing |error| median 3.8 ms against a Polar H10 asleep (A690, 79,577 pairs) but 7.0 ms (p90 25.5) in held daytime seated readings (HRV1); successive-difference
//    noise about 20 ms rms; 60-s RMSSD over-reads by about +11 ms even with the floor (x1.3) and below about 15 ms true the strap cannot resolve it (HRV1: his held daytime readings had ECG RMSSD 4.6-21 ms, median 15.9).
//    So this sign is weak by design: small weight, quiet minutes only, counted only beyond 1 spread of the person's own.
//  3 SKIN COOLING (0 or 5 points, a confirming sign only): acute stress narrows skin vessels and cools distal skin (Vinkers 2013, Stress 16:520: fingertip falls, proximal skin unchanged; Herborn 2015, Physiol
//    Behav 152:225). The wrist is between the two, and cold, sweat and work move it far more, so: quiet for the last 10 minutes, indoors (housing sensor @71 at 15 C or more and within 0.5 C over the 10 minutes),
//    skin (@73) 0.30 C or more below its highest of minutes t-10..t-3, and only when sign 1 already gives 20 or more or sign 2 gives points.
//  NOT SCORED, SHOWN: breathing rate from the beat intervals' sinus arrhythmia (LiveBreath.estimate on a still minute's gate-ok beats) against your 14-day still median. Stress often quickens breathing, but
//    LiveBreath has not been checked against a breathing reference (its own header) and talking breaks it: weight 0 until a daytime H10 pairing is done (OPEN).
//  PHYSICAL LOAD GUARD: a minute at load level 2 or more, one read at heart rate minus 24 (100+ steps), or one whose expectation is still raised 10 bpm or more by the load before it, cannot score above
//    49 (medium) and is marked less certain (striped); raised 3-10 bpm: less certain only. Firstbeat does not score stress
//    during physical activity at all and Garmin shows such periods as unmeasurable (Firstbeat 2014 white paper 'Stress and recovery analysis method based on 24-hour HRV'); v1 did the same and left a
//    labourer's ring empty, so v3 scores them but never calls them high.
//  LESS CERTAIN (stripes): under 45 s of heart rate in the minute, pulse lock lost (byte 108 = -128) in 20 % of its seconds or more, the load guard, recovering from load, the walking correction, or arm
//    work unknown.
//  CHOSEN AFTER SEEING SYNTHETIC RESULTS (POST HOC, on days we generated, not his): the minute's own load with steady-minute cells and the 5-minute fall-back (a 20-minute decayed maximum of the load had
//    left 2,023 of 2,031 still minutes out of the still band), the 3-minute heart rate, the time-of-day offset from load-0 minutes, the quiet gate, and the HRV start at 1 spread (0.5 gave 28 % of calm quiet
//    minutes points). The percentiles by load, the guard, the weights and the bands were set before any run.
//  MISSING DATA: a minute with under 30 s of heart rate is not scored (a gap). A missing sign (no intervals, no gravity, no housing temperature) adds no points and is never filled in; the minute is scored from
//    what it has. Under 2 movement cells with 60 minutes: v2's fallback (still baseline from the nights' resting rate x 1.15 + 0.25 bpm per step a minute).
//  WHAT IT CANNOT TELL APART (do not claim otherwise): caffeine, alcohol (his evening ciders), a meal, heat, illness, dehydration and heavy lifting the accelerometer misses all raise the heart rate or lower HRV like
//    stress does; the score says 'above YOUR usual for this load', not why. It does not see emotion without a body response. Wrist studies with more sensors than this strap (WESAD: Empatica E4 BVP + EDA + skin
//    temperature + ACC, 15 people, lab protocol; Schmidt 2018, ICMI) reach about 88-93 % stress vs not-stress in the LAB, much less in daily life; Kim 2018 (Psychiatry Investig 15:235, 37 studies): stress mostly
//    lowers the high-frequency (vagal) HRV. Bent 2020 (npj Digit Med 3:18): optical heart rate is least accurate during activity, which the load guard also covers.
//  SCALE: minutes, so a day is about 1,000 values; the ring draws a 3-minute centred median and joins runs under 3 minutes to their neighbour (runs()), which the phone ring can resolve (0.55 dp a minute at 288 dp).
// FOR FATIGUE (stable API): Day / days() / dayMean() give the 04:00-to-04:00 daily summaries; asV2() turns a result into StressModel.Result 5-minute bins so FatigueModel.compute reads v3 unchanged.
// Pure Java (no Android). Input: per-second R18 records through MinuteAgg (or per-minute rows), the nights' frames, the time zone.

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.TimeZone;

final class StressV3 {
    private StressV3() {}

    static final int VERSION = 3;
    static final int WINDOW_DAYS = 14, MIN_HR_SEC = 30, SURE_HR_SEC = 45, MIN_CELL_MIN = 60, MIN_HOUR_MIN = 100, MIN_TODAY_MIN = 30, MIN_DAY_MIN = 120, MIN_WEEK_MIN = 90, WAKING_MIN = 60;
    static final double PCT_ZERO = StressModel.PCT_ZERO, PCT_SPAN = StressModel.PCT_SPAN;
    static final double[] STEP_EDGES = StressModel.EDGES;                                  // 0.5 / 5 / 20 / 40 steps a minute
    static final double[] STEP_CENTRE0 = { 0.0, 2.5, 12.0, 30.0, 60.0 };                  // used only for a cell with no minutes
    static final double LAG_TAU_MIN = 5.0; static final int LAG_SPAN_MIN = 20, STEADY_MIN = 10; static final double BOOST_UNSURE = 3.0, BOOST_GUARD = 10.0, MOT_QUIET = 0.15; static final int STEPS_QUIET = 4;
    static final double MOT_G = 0.05;                                                       // a 'moving' second: accel step >= 0.05 g
    static final double[] MOT_Q = { 0.60, 0.80, 0.93 };                                     // arm-work band edges: your own percentiles of awake minutes
    static final double[] LOAD_Q = { 0.20, 0.30, 0.40, 0.50 };                              // the cell's percentile by load level 0..3
    static final int LOAD_GUARD = 2, CAP_UNDER_LOAD = 49;
    static final int W_HRV = 15, W_SKIN = 5, W_BR = 0;                                      // points; breathing is shown, not scored
    static final double HRV_FLOOR_MS = 10.0, HRV_Z0 = 1.0, HRV_ZSPAN = 2.0, HRV_MIN_SD = 0.10; static final int HRV_MIN_PAIRS = 120, HRV_BAND_BPM = 5, HRV_MIN_BAND = 60, HRV_MIN_POOL = 120;
    static final double SKIN_DROP_C = 0.30, AMB_STEADY_C = 0.5, AMB_INDOOR_C = 15.0; static final int SKIN_LOOK_MIN = 10;
    static final double POSTURE_MIN_BPM = 3.0, POSTURE_CAP_BPM = 8.0; static final int POSTURE_MIN_MIN = 120;
    static final double LOST_UNSURE_PCT = 20.0;
    static final int SMOOTH_MIN = 3;
    /** Why a minute is less certain (bit flags). */
    static final int U_FEW = 1, U_LOCK = 2, U_LOAD = 4, U_WALK = 8, U_NOMOT = 16;
    static final int STILL_PAIRS = 40;      // 0.145.0 STILLDAY: dayval tweak (was 20): a still minute counts for the HRV coverage, and enters the day HRV window, with 40 or more kept beat pairs (two thirds of a minute's beats at 60 bpm)
    static final int DAY_HRV_MIN_PAIRS = 180;      // 0.145.0 STILLDAY: dayval tweak: the day HRV value (5 minutes centred, still minutes only) needs 180 kept pairs (was HRV_MIN_PAIRS 120; against the H10 on 26 days awake, median |error| 4.8 -> 4.2 ms, bias +2.1 -> +0.3, 45 % fewer values); NightHrvCheck keeps its own 150

    static String levelOf(int s) { return StressModel.levelOf(s); }
    static int laneOf(int s) { return s < 0 ? -1 : s >= 50 ? 0 : s >= 20 ? 1 : 2; }       // ring lanes: 0 high, 1 medium, 2 low

    /** One minute. Inputs first (NaN / 0 = not measured), then what score() works out. */
    static final class Minute {
        long t;                       // minute start, unix s (UTC minute)
        int sec, hrN, steps;          // records, seconds with a heart rate, steps (the app's rule)
        float hr = Float.NaN;         // median heart rate of the minute (byte 22), read at minus 24 when steps >= 100
        float mot = Float.NaN;        // arm work: share of seconds with accel step >= 0.05 g (0..1); from an export, the minute's largest step (g)
        float gx = Float.NaN, gy = Float.NaN, gz = Float.NaN;      // mean gravity (g)
        int pairs; float dMed = Float.NaN;                         // gate-ok neighbour pairs and their median |difference| (ms)
        float br = Float.NaN;         // breathing a minute (LiveBreath) on a still minute
        float skin = Float.NaN, amb = Float.NaN, lostPct = Float.NaN;
        boolean awake = true, walkCorr;
        // worked out
        boolean waking; float hrS = Float.NaN, effSpm, effMot, boost, exp = Float.NaN, lnHrv = Float.NaN; int sBand, mBand = -1, load, cluster = -1;
        int hrPts = -1, hrvPts, skinPts, score = -1, unsure; boolean capped;
        boolean scored() { return score >= 0; }
        boolean sure() { return unsure == 0; }
        boolean still() { return sBand == 0 && mBand == 0; }
        /** Quiet enough for HRV, skin and posture: 4 steps or fewer, under 15 % of seconds moving (when known), not recovering from load (expectation raised under 3 bpm). */
        boolean quiet() { return steps <= STEPS_QUIET && (Float.isNaN(mot) || mot < MOT_QUIET) && boost < BOOST_UNSURE; }
    }

    static final class Day {
        long dayStart; int scoredMin, lowMin, medMin, highMin, unsureMin, cappedMin, peak = -1; double mean = Double.NaN;
        boolean enough() { return scoredMin >= MIN_DAY_MIN; }
    }

    static final class Result {
        final int version = VERSION;
        int today = -1, now = -1, peak = -1; long peakT, dayStart, nowT;
        int lowMin, medMin, highMin, unsureMin, cappedMin, hrvMin, skinMin, scoredMin;
        double yesterday = Double.NaN, week = Double.NaN, baseline = Double.NaN, brUsual = Double.NaN, brToday = Double.NaN;
        boolean fallback, baselineFromNights, postureOn; double postureSplitBpm = Double.NaN, postureOff0, postureOff1; int[] postureN = new int[2];
        double[] motEdges = { Double.NaN, Double.NaN, Double.NaN };
        double[][] cell = new double[5][4], centre = new double[5][4]; int[][] cellN = new int[5][4]; double[] hourOffset = new double[24];
        final List<Minute> minutes = new ArrayList<>();     // today's minutes, dayStart..now, scored or not
        final List<Minute> all = new ArrayList<>();         // every minute of the window
        final List<Day> days = new ArrayList<>();           // 04:00-to-04:00 summaries, oldest first, today last
        int stillMin, hrvMeasMin, brTodayN;      // 0.145.0 STILLDAY: today's awake still minutes (STILL_PAIRS or more kept pairs), minutes with an HRV value, minutes with a breathing value
        String level() { return levelOf(today); }
    }

    // ------------------------------------------------------------------ per-second R18 records -> minutes
    /** Feed R18 records (124 B) in time order; finish() returns the minutes. Pure. */
    static final class MinuteAgg {
        final List<Minute> out = new ArrayList<>();
        private long cur = Long.MIN_VALUE, prevT = -1, prevS; private int k, sec, sleep, lost, moving, gn, skinN, ambN; private final int[] hrs = new int[120];
        private double gx, gy, gz, skin, amb; private float mot0 = Float.NaN;
        private final double[] recent = new double[10]; private int nRecent, rIdx; private double lastRr = Double.NaN; private long lastRrSec = Long.MIN_VALUE;
        private final double[] diffs = new double[600]; private int nd;
        private final double[] beatT = new double[600]; private int nb; private double chainT; private long chainS = Long.MIN_VALUE;
        private int steps;
        private final StillGate.Win still = new StillGate.Win(60);      // 0.145.0 STILLDAY: the minute's still / awake / locked test

        void feed(byte[] f) {
            if (!R18Codec.isR18(f)) return;
            long ts = R18Codec.ts(f), m = ts / 60L * 60L;
            if (m != cur) { flush(); cur = m; k = 0; sec = 0; sleep = 0; lost = 0; moving = 0; gn = 0; skinN = 0; ambN = 0; gx = gy = gz = skin = amb = 0; nd = 0; nb = 0; steps = 0; }
            if (sec == 0) still.reset(cur);      // 0.145.0 STILLDAY
            sec++;
            still.add(f);      // 0.145.0 STILLDAY
            steps += MgCalibrations.stepDelta(prevT, prevS, ts, R18Codec.steps(f)); prevT = ts; prevS = R18Codec.steps(f);
            int h = R18Codec.hr(f); if (h > 30 && h < 230 && k < hrs.length) hrs[k++] = h;
            if (R18Codec.state(f) == 2) sleep++;
            if (R18Codec.u8(f, 108) == 0x80) lost++;
            double dyn = R18Codec.f32(f, 41); if (fin(dyn) && dyn >= MOT_G) moving++;
            double x = R18Codec.f32(f, 45), y = R18Codec.f32(f, 49), z = R18Codec.f32(f, 53);
            if (fin(x) && fin(y) && fin(z) && Math.abs(x) < 8 && Math.abs(y) < 8 && Math.abs(z) < 8) { gx += x; gy += y; gz += z; gn++; }
            if (R18Codec.skinOk(f)) { skin += R18Codec.skinC(f); skinN++; }
            amb += R18Codec.i16(f, 71) / 10.0; ambN++;
            if (SleepStagerV3.gateOk(f)) {
                int n = Math.min(4, R18Codec.u8(f, 23));
                for (int q = 0; q < n; q++) { double v = R18Codec.rr(f, q); if (v > 300 && v < 2000) interval(ts, v); }
            }
        }
        /** One gate-ok interval: kept when within 20 % of the median of the 10 kept before it; a pair with the previous kept one when they are 2 s apart or less. */
        private void interval(long ts, double v) {
            boolean keep = true;
            if (nRecent >= 5) { double[] c = Arrays.copyOf(recent, nRecent); Arrays.sort(c); double med = c[nRecent / 2]; keep = Math.abs(v - med) <= 0.20 * med; }
            if (!keep) return;
            if (!Double.isNaN(lastRr) && ts - lastRrSec <= 2 && nd < diffs.length) diffs[nd++] = Math.abs(v - lastRr);
            lastRr = v; lastRrSec = ts; recent[rIdx] = v; rIdx = (rIdx + 1) % recent.length; if (nRecent < recent.length) nRecent++;
            // beat times by SleepStagerV3.beatsFromSeconds' chaining rule (for the breathing estimate)
            double r = v / 1000.0, t;
            if (chainS != Long.MIN_VALUE && ts - chainS >= 0 && ts - chainS <= r + 1.0) { t = chainT + r; if (t < ts) t = ts; if (t > ts + 0.999) t = ts + 0.999; } else t = ts + 0.5;
            chainT = t; chainS = ts; if (nb < beatT.length) beatT[nb++] = t;
        }
        private void flush() {
            if (cur == Long.MIN_VALUE || sec == 0) return;
            Minute M = new Minute(); M.t = cur; M.sec = sec; M.hrN = k; M.steps = steps; M.awake = sleep < 0.1 * sec; M.lostPct = (float) (100.0 * lost / sec);
            if (k >= MIN_HR_SEC) { int[] v = Arrays.copyOf(hrs, k); Arrays.sort(v); double med = v[k / 2]; M.walkCorr = steps >= MgCalibrations.WALK_SPM; M.hr = (float) MgCalibrations.walkHr(med, steps); }
            M.mot = (float) (moving / (double) sec);
            if (gn > 0) { M.gx = (float) (gx / gn); M.gy = (float) (gy / gn); M.gz = (float) (gz / gn); }
            if (skinN > 0) M.skin = (float) (skin / skinN);
            if (ambN > 0) M.amb = (float) (amb / ambN);
            boolean stillOk = still.still();      // 0.145.0 STILLDAY: pairs and breathing beats only from a still, awake, locked minute (StillGate R1-R5)
            // was: if (nd > 0) { double[] d = Arrays.copyOf(diffs, nd); Arrays.sort(d); M.pairs = nd; M.dMed = (float) (nd % 2 == 1 ? d[nd / 2] : 0.5 * (d[nd / 2 - 1] + d[nd / 2])); }      // 0.145.0 STILLDAY (was)
            if (stillOk && nd > 0) { double[] d = Arrays.copyOf(diffs, nd); Arrays.sort(d); M.pairs = nd; M.dMed = (float) (nd % 2 == 1 ? d[nd / 2] : 0.5 * (d[nd / 2 - 1] + d[nd / 2])); }      // 0.145.0 STILLDAY
            // was: if (nb >= LiveBreath.MIN_BEATS && M.mot < 0.10 && steps < 5) { LiveBreath.Est e = LiveBreath.estimate(Arrays.copyOf(beatT, nb), nb); if (e != null) M.br = (float) e.perMin; }      // 0.145.0 STILLDAY (was)
            if (stillOk && nb >= LiveBreath.MIN_BEATS && M.mot < 0.10 && steps < 5) { LiveBreath.Est e = LiveBreath.estimate(Arrays.copyOf(beatT, nb), nb); if (e != null) M.br = (float) e.perMin; }      // 0.145.0 STILLDAY
            out.add(M);
        }
        List<Minute> finish() { flush(); cur = Long.MIN_VALUE; sec = 0; return out; }
    }
    private static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    // ------------------------------------------------------------------ the score
    private static int off(TimeZone tz, long t) { return tz == null ? 0 : tz.getOffset(t * 1000L) / 1000; }
    private static double pct(float[] v, int n, double q) { Arrays.sort(v, 0, n); return v[(int) Math.floor(q * (n - 1))]; }
    private static double median(double[] v, int n) { if (n == 0) return Double.NaN; double[] c = Arrays.copyOf(v, n); Arrays.sort(c); return n % 2 == 1 ? c[n / 2] : 0.5 * (c[n / 2 - 1] + c[n / 2]); }
    static int stepBand(double spm) { int b = 0; while (b < STEP_EDGES.length && spm >= STEP_EDGES[b]) b++; return b; }
    static int loadOf(int sBand, int mBand) { return Math.min(3, Math.max(0, sBand - 1) + Math.max(0, mBand)); }
    static int hrPoints(double hr, double expected) { return StressModel.scoreOf(hr, expected); }

    /** Bins whose middle lies inside a night {bed, end} are asleep, whatever the band said (= StressModel.markNights). */
    static void markNights(List<Minute> ms, long[][] frames) {
        if (frames == null) return;
        for (Minute m : ms) { long mid = m.t + 30; for (long[] f : frames) if (mid >= f[0] && mid <= f[1]) { m.awake = false; break; } }
    }

    /**
     * minutes: any order (sorted here); dayStart = local 04:00 of today; now = the newest strap second; nightsLowHr = median lowest heart rate of the nights (NaN if none);
     * tz = the minutes' time zone (each minute's own offset; null = UTC); nights = {bed, end} of each night (asleep and the waking hour; null = the band's flag and v2's old waking rule).
     */
    static Result score(List<Minute> minutes, long dayStart, long now, double nightsLowHr, TimeZone tz, long[][] nights) {
        Result R = new Result(); R.dayStart = dayStart; R.nowT = now;
        long from = now - WINDOW_DAYS * 86400L;
        List<Minute> ms = new ArrayList<>(); for (Minute m : minutes) if (m.t >= from && m.t <= now) ms.add(m);
        Collections.sort(ms, new Comparator<Minute>() { @Override public int compare(Minute a, Minute b) { return Long.compare(a.t, b.t); } });
        int n = ms.size(); if (n == 0) return R; R.all.addAll(ms);
        markNights(ms, nights);
        for (Minute m : ms) { m.waking = false; m.exp = Float.NaN; m.lnHrv = Float.NaN; m.hrPts = -1; m.hrvPts = 0; m.skinPts = 0; m.score = -1; m.unsure = 0; m.capped = false; m.cluster = -1; }

        // waking hour (= v2: the hour after each night's end; a day with no night end: the first awake minute after 04:00)
        java.util.HashSet<Long> nightDay = new java.util.HashSet<>(); if (nights != null) for (long[] f : nights) nightDay.add(Math.floorDiv(f[1] + off(tz, f[1]), 86400L));
        HashMap<Long, Long> firstAwake = new HashMap<>();
        for (Minute m : ms) if (m.awake) { long dk = Math.floorDiv(m.t + off(tz, m.t) - 4 * 3600L, 86400L); if (!firstAwake.containsKey(dk)) firstAwake.put(dk, m.t); }
        for (Minute m : ms) {
            boolean w = false;
            if (nights != null) for (long[] f : nights) if (m.t + 60 > f[1] && m.t < f[1] + WAKING_MIN * 60L) { w = true; break; }
            long dk = Math.floorDiv(m.t + off(tz, m.t) - 4 * 3600L, 86400L);
            if (!w && !nightDay.contains(Math.floorDiv(m.t + off(tz, m.t), 86400L))) { Long f = firstAwake.get(dk); w = f != null && m.t >= f && m.t < f + WAKING_MIN * 60L; }
            m.waking = w;
        }

        // the minute's heart rate for scoring: the median of the minute and its neighbours (1 minute either side, when there): a minute of byte 22 is noisier than v2's 5 minutes and the
        // 20th percentile of a noisier value sits lower, which would read more minutes as raised
        for (int i = 0; i < n; i++) {
            Minute m = ms.get(i); if (Float.isNaN(m.hr)) { m.hrS = Float.NaN; continue; }
            float[] v = new float[3]; int c = 0;
            for (int j = Math.max(0, i - 1); j <= Math.min(n - 1, i + 1); j++) { Minute p = ms.get(j); if (Math.abs(p.t - m.t) <= 60 && !Float.isNaN(p.hr) && p.awake == m.awake) v[c++] = p.hr; }
            Arrays.sort(v, 0, c); m.hrS = c == 2 ? 0.5f * (v[0] + v[1]) : v[c / 2];
        }
        // this minute's load: step band (its own steps) and arm band (its own arm work, cut at your own percentiles of awake minutes)
        { float[] mv = new float[n]; int c = 0; for (Minute m : ms) if (m.awake && !Float.isNaN(m.mot)) mv[c++] = m.mot;
          if (c >= MIN_CELL_MIN) { Arrays.sort(mv, 0, c); double prev = -1; for (int q = 0; q < 3; q++) { double e = mv[(int) Math.floor(MOT_Q[q] * (c - 1))]; if (e <= prev) e = prev + 1e-4; R.motEdges[q] = e; prev = e; } } }
        for (Minute m : ms) {
            m.sBand = stepBand(m.steps);
            if (Float.isNaN(m.mot) || Double.isNaN(R.motEdges[0])) { m.mBand = 0; m.unsure |= U_NOMOT; }
            else { int b = 0; while (b < 3 && m.mot > R.motEdges[b]) b++; m.mBand = b; }      // above the edge: ties (a constant value) stay in the lower band
            m.load = loadOf(m.sBand, m.mBand);
        }
        // the cells: from STEADY minutes only (no harder load in the 10 minutes before), the percentile by load level of your heart rate in each step band x arm band
        boolean[] steady = new boolean[n];
        for (int i = 0; i < n; i++) { Minute m = ms.get(i); boolean ok = true; for (int j = i - 1; j >= 0; j--) { Minute p = ms.get(j); if (m.t - p.t > STEADY_MIN * 60L) break; if (p.load > m.load) { ok = false; break; } } steady[i] = ok; }
        float[][][] hv = new float[5][4][n]; int[][] cn = new int[5][4]; double[][] esum = new double[5][4];
        for (int i = 0; i < n; i++) { Minute m = ms.get(i); if (steady[i] && m.awake && !m.waking && !Float.isNaN(m.hrS)) { int s = m.sBand, b = m.mBand; hv[s][b][cn[s][b]++] = m.hrS; esum[s][b] += m.steps; } }
        int valid0 = 0;
        for (int s = 0; s < 5; s++) for (int b = 0; b < 4; b++) {
            R.cellN[s][b] = cn[s][b];
            if (cn[s][b] >= MIN_CELL_MIN) { R.cell[s][b] = pct(hv[s][b], cn[s][b], LOAD_Q[loadOf(s, b)]); R.centre[s][b] = esum[s][b] / cn[s][b]; if (b == 0) valid0++; }
            else { R.cell[s][b] = Double.NaN; R.centre[s][b] = Double.NaN; }
        }
        if (valid0 < 2) {                                                         // pooled over arm work, then v2's fallback
            int pooled = 0; double[] pv = new double[5], pc = new double[5];
            for (int s = 0; s < 5; s++) { int c = 0; float[] v = new float[n]; double es = 0; for (int b = 0; b < 4; b++) for (int q = 0; q < cn[s][b]; q++) v[c++] = hv[s][b][q]; for (int b = 0; b < 4; b++) es += esum[s][b];
                if (c >= MIN_CELL_MIN) { pv[s] = pct(v, c, LOAD_Q[loadOf(s, 0)]); pc[s] = es / c; pooled++; } else { pv[s] = Double.NaN; pc[s] = Double.NaN; } }
            if (pooled >= 2) { for (int s = 0; s < 5; s++) { R.cell[s][0] = pv[s]; R.centre[s][0] = pc[s]; } }
            else {
                double base0 = pooled == 1 && !Double.isNaN(pv[0]) ? pv[0] : pooled == 1 && !Double.isNaN(pv[1]) ? pv[1] : Double.NaN;      // only still / light minutes: their percentile (= v2)
                if (!Double.isNaN(base0)) R.fallback = true;
                else if (!Double.isNaN(nightsLowHr) && nightsLowHr > 30) { base0 = nightsLowHr * 1.15; R.fallback = true; R.baselineFromNights = true; }
                if (Double.isNaN(base0)) return R;
                for (int s = 0; s < 5; s++) { R.cell[s][0] = base0 + StressModel.FALLBACK_SLOPE * STEP_CENTRE0[s]; R.centre[s][0] = STEP_CENTRE0[s]; }
            }
            for (int b = 1; b < 4; b++) for (int s = 0; s < 5; s++) { R.cell[s][b] = Double.NaN; R.centre[s][b] = Double.NaN; }
        }
        // fill and make monotone: a missing cell takes the band below; the expected heart rate never falls as steps or arm work rise
        for (int b = 0; b < 4; b++) {
            int have = 0; for (int s = 0; s < 5; s++) if (!Double.isNaN(R.cell[s][b])) have++;
            for (int s = 0; s < 5; s++) {
                if (b > 0 && (have < 2 || Double.isNaN(R.cell[s][b]))) { R.cell[s][b] = R.cell[s][b - 1]; R.centre[s][b] = R.centre[s][b - 1]; }
                if (Double.isNaN(R.centre[s][b])) R.centre[s][b] = STEP_CENTRE0[s];
            }
        }
        for (int b = 0; b < 4; b++) {
            double last = Double.NaN; for (int s = 0; s < 5; s++) { if (Double.isNaN(R.cell[s][b])) continue; if (!Double.isNaN(last) && R.cell[s][b] < last) R.cell[s][b] = last; last = R.cell[s][b]; }
            for (int s = 1; s < 5; s++) if (R.centre[s][b] <= R.centre[s - 1][b]) R.centre[s][b] = R.centre[s - 1][b] + 0.1;
        }
        for (int s = 0; s < 5; s++) for (int b = 1; b < 4; b++) if (!Double.isNaN(R.cell[s][b - 1]) && (Double.isNaN(R.cell[s][b]) || R.cell[s][b] < R.cell[s][b - 1])) R.cell[s][b] = R.cell[s][b - 1];
        R.baseline = R.cell[0][0];
        if (Double.isNaN(R.baseline)) { for (int s = 0; s < 5 && Double.isNaN(R.baseline); s++) R.baseline = R.cell[s][0]; }
        double[] mvE = new double[n]; for (int i = 0; i < n; i++) { Minute m = ms.get(i); mvE[i] = interp(R, m.mBand, m.steps); }
        // the heart rate lags the load: after a harder minute the expectation falls back with a 5-minute time constant (over at most 20 minutes)
        for (int i = 0; i < n; i++) {
            Minute m = ms.get(i); double boost = 0;
            for (int j = i - 1; j >= 0; j--) { Minute p = ms.get(j); double dt = (m.t - p.t) / 60.0; if (dt > LAG_SPAN_MIN) break; if (!Double.isNaN(mvE[j]) && mvE[j] > mvE[i]) boost = Math.max(boost, (mvE[j] - mvE[i]) * Math.exp(-dt / LAG_TAU_MIN)); }
            m.boost = (float) boost; m.effSpm = m.steps; m.effMot = m.mot;
        }
        for (int i = 0; i < n; i++) mvE[i] += ms.get(i).boost;

        // time of day (= v2's offset, from steady load-0 minutes only: under load the cells hold higher percentiles, whose residuals would pull the hour's offset down)
        float[][] rv = new float[24][n]; int[] rc = new int[24];
        for (int i = 0; i < n; i++) { Minute m = ms.get(i); if (!m.awake || m.waking || Float.isNaN(m.hrS) || Double.isNaN(mvE[i]) || !steady[i] || m.load != 0 || m.boost >= BOOST_UNSURE) continue; int hh = hourOf(tz, m.t); rv[hh][rc[hh]++] = (float) (m.hrS - mvE[i]); }
        double[] raw = new double[24]; boolean[] have = new boolean[24]; int nh = 0;
        for (int h = 0; h < 24; h++) if (rc[h] >= MIN_HOUR_MIN) { raw[h] = Math.max(-6.0, Math.min(25.0, pct(rv[h], rc[h], 0.20))); have[h] = true; nh++; }
        if (nh >= 6) for (int h = 0; h < 24; h++) {
            double sw = 0, sv = 0; for (int d = -1; d <= 1; d++) { int k = (h + d + 24) % 24; if (!have[k]) continue; double w = d == 0 ? 0.5 : 0.25; sw += w; sv += w * raw[k]; }
            if (sw == 0) { int a = h, guard = 0; while (!have[a] && guard++ < 24) a = (a + 1) % 24; R.hourOffset[h] = have[a] ? raw[a] : 0.0; } else R.hourOffset[h] = sv / sw;
        }
        double[] ex = new double[n]; for (int i = 0; i < n; i++) ex[i] = mvE[i] + R.hourOffset[hourOf(tz, ms.get(i).t)];

        // posture (still minutes): two clusters of the wrist's gravity; on only when they differ by 3 bpm or more
        posture(R, ms, ex);
        for (int i = 0; i < n; i++) { Minute m = ms.get(i); if (m.cluster >= 0 && R.postureOn) ex[i] += m.cluster == 0 ? R.postureOff0 : R.postureOff1; }

        // HRV: robust RMSSD of the 5 minutes centred on a still minute, against your still minutes in the same 5-bpm band
        for (int i = 0; i < n; i++) {
            Minute m = ms.get(i); if (!m.quiet() || Float.isNaN(m.hr)) continue;
            int pairs = 0; List<double[]> w = new ArrayList<>();
            // was: for (int j = Math.max(0, i - 2); j <= Math.min(n - 1, i + 2); j++) { Minute p = ms.get(j); if (Math.abs(p.t - m.t) > 120 || p.pairs == 0 || Float.isNaN(p.dMed)) continue; pairs += p.pairs; w.add(new double[] { p.dMed, p.pairs }); }      // 0.145.0 STILLDAY (was)
            for (int j = Math.max(0, i - 2); j <= Math.min(n - 1, i + 2); j++) { Minute p = ms.get(j); if (Math.abs(p.t - m.t) > 120 || p.pairs < STILL_PAIRS || Float.isNaN(p.dMed)) continue; pairs += p.pairs; w.add(new double[] { p.dMed, p.pairs }); }      // 0.145.0 STILLDAY: dayval tweak: only minutes with STILL_PAIRS (40) or more kept pairs enter the day HRV window (H10, 26 days awake: bias +2.1 -> +0.3 ms with DAY_HRV_MIN_PAIRS)
            // was: if (pairs < HRV_MIN_PAIRS) continue;      // 0.145.0 STILLDAY (was)
            if (pairs < DAY_HRV_MIN_PAIRS) continue;      // 0.145.0 STILLDAY: dayval tweak: 180 pairs (was HRV_MIN_PAIRS 120)
            Collections.sort(w, new Comparator<double[]>() { @Override public int compare(double[] a, double[] b) { return Double.compare(a[0], b[0]); } });
            double half = pairs / 2.0, acc = 0, dm = w.get(w.size() - 1)[0]; for (double[] x : w) { acc += x[1]; if (acc >= half) { dm = x[0]; break; } }
            double r = 1.4826 * dm, rc2 = Math.sqrt(Math.max(r * r - HRV_FLOOR_MS * HRV_FLOOR_MS, 0.09 * r * r));
            if (rc2 > 0) m.lnHrv = (float) Math.log(rc2);
        }
        HashMap<Integer, double[]> hb = new HashMap<>(); double[] pool;
        { HashMap<Integer, List<Double>> by = new HashMap<>(); List<Double> all = new ArrayList<>();
          for (Minute m : ms) if (m.awake && !m.waking && !Float.isNaN(m.lnHrv)) { int k = (int) Math.floor(m.hr / HRV_BAND_BPM); List<Double> l = by.get(k); if (l == null) { l = new ArrayList<>(); by.put(k, l); } l.add((double) m.lnHrv); all.add((double) m.lnHrv); }
          for (java.util.Map.Entry<Integer, List<Double>> e : by.entrySet()) if (e.getValue().size() >= HRV_MIN_BAND) hb.put(e.getKey(), medMad(e.getValue()));
          pool = all.size() >= HRV_MIN_POOL ? medMad(all) : null; }

        // breathing (shown only)
        { double[] bv = new double[n]; int c = 0, ct = 0; double[] bt = new double[n];
          for (Minute m : ms) if (m.awake && !m.waking && !Float.isNaN(m.br)) { bv[c++] = m.br; if (m.t >= dayStart) bt[ct++] = m.br; }
          if (c >= 30) R.brUsual = median(bv, c); if (ct >= 5) R.brToday = median(bt, ct); }
        R.brTodayN = 0; for (Minute m : ms) if (m.awake && !m.waking && !Float.isNaN(m.br) && m.t >= dayStart) R.brTodayN++;      // 0.145.0 STILLDAY: = ct above (today's minutes with a breathing value)

        // score every awake minute
        for (int i = 0; i < n; i++) {
            Minute m = ms.get(i);
            if (!m.awake || m.waking || Float.isNaN(m.hr) || m.hrN < MIN_HR_SEC || Double.isNaN(ex[i])) continue;
            m.exp = (float) ex[i]; m.hrPts = hrPoints(m.hrS, ex[i]);
            if (!Float.isNaN(m.lnHrv)) {
                double[] b = hb.get((int) Math.floor(m.hr / HRV_BAND_BPM)); if (b == null) b = pool;
                if (b != null) { double z = (m.lnHrv - b[0]) / Math.max(HRV_MIN_SD, b[1]); m.hrvPts = (int) Math.round(W_HRV * clamp01((-z - HRV_Z0) / HRV_ZSPAN)); }
            }
            if ((m.hrPts >= 20 || m.hrvPts > 0) && skinCooling(ms, i)) m.skinPts = W_SKIN;
            int s = Math.min(100, m.hrPts + m.hrvPts + m.skinPts);
            if (m.hrN < SURE_HR_SEC) m.unsure |= U_FEW;
            if (!Float.isNaN(m.lostPct) && m.lostPct >= LOST_UNSURE_PCT) m.unsure |= U_LOCK;
            if (m.walkCorr) m.unsure |= U_WALK;
            if (m.boost >= BOOST_UNSURE) m.unsure |= U_LOAD;
            if (m.load >= LOAD_GUARD || m.walkCorr || m.boost >= BOOST_GUARD) { m.unsure |= U_LOAD; if (s > CAP_UNDER_LOAD) { s = CAP_UNDER_LOAD; m.capped = true; } }
            m.score = s;
        }

        for (Minute m : ms) if (m.awake && !m.waking && m.t >= dayStart && m.t <= now) { if (m.pairs >= STILL_PAIRS) R.stillMin++; if (!Float.isNaN(m.lnHrv)) R.hrvMeasMin++; }      // 0.145.0 STILLDAY: coverage of the HRV part
        // today, yesterday, the week before (= v2's windows), the days
        long sumT = 0; int cT = 0; long sumY = 0; int cY = 0; long sumW = 0; int cW = 0;
        for (Minute m : ms) {
            if (m.t >= dayStart && m.t <= now) R.minutes.add(m);
            if (!m.scored()) continue;
            if (m.t >= dayStart && m.t <= now) {
                sumT += m.score; cT++; R.scoredMin++;
                int ln = laneOf(m.score); if (ln == 2) R.lowMin++; else if (ln == 1) R.medMin++; else R.highMin++;
                if (!m.sure()) R.unsureMin++; if (m.capped) R.cappedMin++; if (m.hrvPts > 0) R.hrvMin++; if (m.skinPts > 0) R.skinMin++;
                if (m.score > R.peak) { R.peak = m.score; R.peakT = m.t; }
                if (now - (m.t + 60) <= 1200) R.now = m.score;
            } else if (m.t >= dayStart - 86400L && m.t < dayStart) { sumY += m.score; cY++; }
            else if (m.t >= dayStart - 8 * 86400L && m.t < dayStart - 86400L) { sumW += m.score; cW++; }
        }
        if (cT >= MIN_TODAY_MIN) R.today = (int) Math.round(sumT / (double) cT);
        if (cY >= MIN_DAY_MIN) R.yesterday = sumY / (double) cY;
        if (cW >= MIN_WEEK_MIN) R.week = sumW / (double) cW;
        R.days.addAll(days(ms, dayStart, tz));
        return R;
    }

    // 0.145.0 STILLDAY begin
    /** The stress page's HRV row: how many still minutes today the HRV part is based on (StillGate), or 'too few' instead of a number. */
    static String hrvLine(Result r) {
        if (r == null) return "\u2014";
        String s = StillGate.basedOn(r.stillMin, StillGate.HRV_MIN_STILL);
        if (r.stillMin >= StillGate.HRV_MIN_STILL) return s + ": HRV worked out in " + r.hrvMeasMin + " min, points in " + r.hrvMin + " min";
        return "HRV points in " + r.hrvMin + " min, from " + r.stillMin + (r.stillMin == 1 ? " still minute" : " still minutes") + " today (" + StillGate.HRV_MIN_STILL + " needed for a day reading)";      // 0.145.0 REVIEWFIX: review 145 NIT 6 words (the HRV sign still scores; no score change)
    }
    /** The stress page's breathing row (shown, not counted): today's value with the still minutes it is based on, or 'too few' instead of a number. */
    static String brLine(Result r) {
        if (r == null) return "\u2014";
        String u = Double.isNaN(r.brUsual) ? "not known" : String.format(java.util.Locale.UK, "%.1f", r.brUsual);
        if (Double.isNaN(r.brToday) || r.brTodayN < StillGate.BR_MIN_STILL) return StillGate.basedOn(r.brTodayN, StillGate.BR_MIN_STILL) + " (usual " + u + ")";
        return String.format(java.util.Locale.UK, "%.1f a minute (not checked), ", r.brToday) + StillGate.basedOn(r.brTodayN, StillGate.BR_MIN_STILL) + " (usual " + u + ")";      // 0.145.0 REVIEWFIX: review 145 F5 (day breathing not checked against a chest reference)
    }
    // 0.145.0 STILLDAY end
    static double clamp01(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    private static int hourOf(TimeZone tz, long t) { return (int) ((((t + off(tz, t)) % 86400L) + 86400L) % 86400L / 3600L); }
    private static double[] medMad(List<Double> l) { double[] v = new double[l.size()]; for (int i = 0; i < v.length; i++) v[i] = l.get(i); double md = median(v, v.length); double[] a = new double[v.length]; for (int i = 0; i < v.length; i++) a[i] = Math.abs(v[i] - md); return new double[] { md, 1.4826 * median(a, a.length) }; }

    /** Along steps within one arm band (v2's interpolation: flat below the first centre, the last slope (0 or more) for at most 40 steps a minute above the last). */
    private static double interp(Result R, int b, double x) {
        double[] c = new double[5], v = new double[5]; int k = 0;
        for (int s = 0; s < 5; s++) if (!Double.isNaN(R.cell[s][b])) { c[k] = R.centre[s][b]; v[k] = R.cell[s][b]; k++; }
        if (k == 0) return Double.NaN; if (k == 1 || x <= c[0]) return v[0];
        for (int i = 1; i < k; i++) if (x <= c[i]) { double w = (x - c[i - 1]) / Math.max(1e-6, c[i] - c[i - 1]); return v[i - 1] + w * (v[i] - v[i - 1]); }
        double sl = Math.max(0.0, (v[k - 1] - v[k - 2]) / Math.max(1e-6, c[k - 1] - c[k - 2])); return v[k - 1] + sl * Math.min(40.0, x - c[k - 1]);
    }

    /** Skin cooled 0.30 C or more against its highest of minutes t-10..t-3, the wrist still and indoors (housing sensor 15 C or more, within 0.5 C) over those 10 minutes. */
    private static boolean skinCooling(List<Minute> ms, int i) {
        Minute m = ms.get(i); if (!m.quiet() || Float.isNaN(m.skin) || Float.isNaN(m.amb)) return false;
        double hi = Double.NEGATIVE_INFINITY, aLo = Double.POSITIVE_INFINITY, aHi = Double.NEGATIVE_INFINITY; int seen = 0;
        for (int j = i - 1; j >= 0; j--) {
            Minute p = ms.get(j); long dt = (m.t - p.t) / 60; if (dt > SKIN_LOOK_MIN) break;
            if (!p.quiet() || Float.isNaN(p.amb)) return false;
            aLo = Math.min(aLo, p.amb); aHi = Math.max(aHi, p.amb); seen++;
            if (dt >= 3 && !Float.isNaN(p.skin)) hi = Math.max(hi, p.skin);
        }
        if (seen < SKIN_LOOK_MIN - 2 || Double.isInfinite(hi)) return false;
        aLo = Math.min(aLo, m.amb); aHi = Math.max(aHi, m.amb);
        return aLo >= AMB_INDOOR_C && aHi - aLo <= AMB_STEADY_C && m.skin <= hi - SKIN_DROP_C;
    }

    // ------------------------------------------------------------------ posture: k-means (k = 2) on the unit gravity of still awake minutes
    private static void posture(Result R, List<Minute> ms, double[] ex) {
        int n = ms.size(); List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < n; i++) { Minute m = ms.get(i); if (m.quiet() && m.awake && !m.waking && !Float.isNaN(m.hrS) && !Float.isNaN(m.gx) && !Double.isNaN(ex[i])) { double g = Math.sqrt(m.gx * m.gx + m.gy * m.gy + m.gz * m.gz); if (g > 0.5 && g < 1.5) idx.add(i); } }
        if (idx.size() < 2 * POSTURE_MIN_MIN) return;
        double[][] u = new double[idx.size()][3];
        for (int q = 0; q < u.length; q++) { Minute m = ms.get(idx.get(q)); double g = Math.sqrt(m.gx * m.gx + m.gy * m.gy + m.gz * m.gz); u[q][0] = m.gx / g; u[q][1] = m.gy / g; u[q][2] = m.gz / g; }
        double[] c0 = u[0].clone(), c1 = u[0].clone(); double worst = 2;      // start: the first vector and the one farthest from it
        for (double[] x : u) { double d = dot(x, c0); if (d < worst) { worst = d; c1 = x.clone(); } }
        int[] lab = new int[u.length];
        for (int it = 0; it < 12; it++) {
            double[] s0 = new double[3], s1 = new double[3];
            for (int q = 0; q < u.length; q++) { lab[q] = dot(u[q], c0) >= dot(u[q], c1) ? 0 : 1; double[] s = lab[q] == 0 ? s0 : s1; s[0] += u[q][0]; s[1] += u[q][1]; s[2] += u[q][2]; }
            double n0 = Math.sqrt(dot(s0, s0)), n1 = Math.sqrt(dot(s1, s1)); if (n0 == 0 || n1 == 0) return;
            for (int a = 0; a < 3; a++) { c0[a] = s0[a] / n0; c1[a] = s1[a] / n1; }
        }
        float[] r0 = new float[u.length], r1 = new float[u.length], ra = new float[u.length]; int k0 = 0, k1 = 0;
        for (int q = 0; q < u.length; q++) { int i = idx.get(q); Minute m = ms.get(i); float res = (float) (m.hrS - ex[i]); ra[q] = res; if (lab[q] == 0) r0[k0++] = res; else r1[k1++] = res; m.cluster = lab[q]; }
        R.postureN[0] = k0; R.postureN[1] = k1;
        if (k0 < POSTURE_MIN_MIN || k1 < POSTURE_MIN_MIN) return;
        double p0 = pct(r0, k0, 0.20), p1 = pct(r1, k1, 0.20), pa = pct(ra, u.length, 0.20);
        R.postureSplitBpm = p1 - p0;
        if (Math.abs(p1 - p0) < POSTURE_MIN_BPM) return;
        R.postureOn = true;
        R.postureOff0 = Math.max(-POSTURE_CAP_BPM, Math.min(POSTURE_CAP_BPM, p0 - pa));
        R.postureOff1 = Math.max(-POSTURE_CAP_BPM, Math.min(POSTURE_CAP_BPM, p1 - pa));
    }
    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    // ------------------------------------------------------------------ daily summaries (the API the Fatigue ring reads; keep stable)
    private static List<Day> days(List<Minute> ms, long todayStart, TimeZone tz) {
        HashMap<Long, Day> map = new HashMap<>(); List<Day> out = new ArrayList<>();
        for (Minute m : ms) {
            long dk = Math.floorDiv(m.t + off(tz, m.t) - 4 * 3600L, 86400L);
            Day d = map.get(dk);
            if (d == null) { d = new Day(); long guess = dk * 86400L + 4 * 3600L; d.dayStart = guess - off(tz, guess); map.put(dk, d); out.add(d); }
            if (!m.scored()) continue;
            d.scoredMin++; int ln = laneOf(m.score); if (ln == 2) d.lowMin++; else if (ln == 1) d.medMin++; else d.highMin++;
            if (!m.sure()) d.unsureMin++; if (m.capped) d.cappedMin++; if (m.score > d.peak) d.peak = m.score;
            d.mean = (Double.isNaN(d.mean) ? 0 : d.mean) + m.score;
        }
        for (Day d : out) if (d.scoredMin > 0) d.mean /= d.scoredMin;
        Collections.sort(out, new Comparator<Day>() { @Override public int compare(Day a, Day b) { return Long.compare(a.dayStart, b.dayStart); } });
        return out;
    }
    /** The daily summaries, oldest first (today last, unfinished). */
    static List<Day> days(Result r) { return r == null ? new ArrayList<Day>() : r.days; }
    /** The mean score of the day starting at dayStart (local 04:00), NaN when it has under MIN_DAY_MIN scored minutes. */
    static double dayMean(Result r, long dayStart) { if (r != null) for (Day d : r.days) if (Math.abs(d.dayStart - dayStart) < 2 * 3600L) return d.enough() ? d.mean : Double.NaN; return Double.NaN; }

    /** v3 as v2's result: 5-minute bins (score = the mean of their scored minutes, 3 or more), so FatigueModel.compute and the v2 screens can read it unchanged. */
    static StressModel.Result asV2(Result r) {
        StressModel.Result o = new StressModel.Result(); if (r == null) return o;
        o.dayStart = r.dayStart; o.nowT = r.nowT; o.today = r.today; o.now = r.now; o.peak = r.peak; o.peakT = r.peakT; o.yesterday = r.yesterday; o.week = r.week; o.baseline = r.baseline; o.fallback = r.fallback; o.baselineFromNights = r.baselineFromNights;
        o.lowMin = r.lowMin; o.medMin = r.medMin; o.highMin = r.highMin; o.hourOffset = r.hourOffset.clone();
        long cur = Long.MIN_VALUE; int sum = 0, cnt = 0, nm = 0, nh = 0, ne = 0; double hs = 0, es = 0, ss = 0; StressModel.Bin B = null;
        for (int i = 0; i <= r.all.size(); i++) {
            Minute m = i < r.all.size() ? r.all.get(i) : null; long b = m == null ? Long.MAX_VALUE : m.t / StressModel.BIN_S * StressModel.BIN_S;
            if (b != cur) {
                if (B != null) {
                    if (cnt >= 3) B.score = (int) Math.round(sum / (double) cnt);
                    if (nh > 0) B.hr = (float) (hs / nh); if (ne > 0) B.exp = (float) (es / ne); if (nm > 0) { B.spm = (float) (ss / nm); B.eff = B.spm; B.band = StressModel.bandOf(B.spm); }      // 0.123.0: the minutes' means, for the full-screen graph and RingDetail
                    o.all.add(B); if (B.score >= 0 && B.t >= r.dayStart && B.t <= r.nowT) o.bins.add(B);
                }
                if (m == null) break;
                cur = b; sum = 0; cnt = 0; nm = 0; nh = 0; ne = 0; hs = 0; es = 0; ss = 0; B = new StressModel.Bin(); B.t = b; B.awake = true;
            }
            B.sec += m.sec; if (!m.awake) B.awake = false; if (m.scored()) { sum += m.score; cnt++; }
            nm++; ss += m.steps; if (!Float.isNaN(m.hr)) { hs += m.hr; nh++; } if (!Float.isNaN(m.exp)) { es += m.exp; ne++; }
        }
        return o;
    }

    // ------------------------------------------------------------------ the ring
    /** Runs to draw from..to: {start, end, lane (0 high, 1 medium, 2 low), sure 1/0}. Lane = the 3-minute centred median of the scores (scored minutes 2 min apart or less), a minute is sure when 2 of the 3 are;
     *  runs shorter than SMOOTH_MIN minutes join the run before them when it touches (else the one after). minRun 1 = no joining (the raw minutes). */
    static List<long[]> runs(Result r, long from, long to, int minRun) {
        List<Minute> sc = new ArrayList<>(); for (Minute m : r.all) if (m.scored() && m.t >= from && m.t < to) sc.add(m);
        int n = sc.size(); List<long[]> out = new ArrayList<>(); if (n == 0) return out;
        int[] lane = new int[n]; int[] sure = new int[n];
        for (int i = 0; i < n; i++) {
            int[] v = new int[3]; int c = 0, su = 0;
            for (int j = i - 1; j <= i + 1; j++) { if (j < 0 || j >= n || Math.abs(sc.get(j).t - sc.get(i).t) > 120) continue; v[c++] = sc.get(j).score; if (sc.get(j).sure()) su++; }
            Arrays.sort(v, 0, c); lane[i] = minRun <= 1 ? laneOf(sc.get(i).score) : laneOf(v[c / 2]); sure[i] = minRun <= 1 ? (sc.get(i).sure() ? 1 : 0) : (2 * su > c ? 1 : 0);
        }
        for (int i = 0; i < n; i++) {
            long s = sc.get(i).t, e = s + 60;
            if (!out.isEmpty()) { long[] p = out.get(out.size() - 1); if (p[1] == s && p[2] == lane[i] && p[3] == sure[i]) { p[1] = e; continue; } }
            out.add(new long[] { s, e, lane[i], sure[i] });
        }
        if (minRun > 1) {
            boolean changed = true;
            while (changed) {
                changed = false;
                for (int i = 0; i < out.size(); i++) {
                    long[] x = out.get(i); if (x[1] - x[0] >= 60L * minRun) continue;
                    long[] p = i > 0 ? out.get(i - 1) : null, q = i + 1 < out.size() ? out.get(i + 1) : null;
                    if (p != null && p[1] == x[0]) { p[1] = x[1]; out.remove(i); changed = true; break; }
                    if (q != null && q[0] == x[1]) { q[0] = x[0]; out.remove(i); changed = true; break; }
                }
            }
            for (int i = out.size() - 1; i > 0; i--) { long[] p = out.get(i - 1), x = out.get(i); if (p[1] == x[0] && p[2] == x[2] && p[3] == x[3]) { p[1] = x[1]; out.remove(i); } }
        }
        return out;
    }

    // ------------------------------------------------------------------ database (Android; worker threads only)
    /** The rule the stored minutes (stress_min) were made with; a different number empties the table once. 1 = MinuteAgg of 0.123.0. */
    // was: static final int MIN_RULE = 1;      // 0.145.0 STILLDAY (was)
    static final int MIN_RULE = 2;      // 0.145.0 STILLDAY: 2 = pairs and breathing beats from still minutes only (StillGate); a different number empties stress_min once (rebuilt from r18)
    static final String SQL_MIN = "CREATE TABLE IF NOT EXISTS stress_min (t INTEGER PRIMARY KEY, sec INTEGER, hr_n INTEGER, steps INTEGER, hr REAL, mot REAL, gx REAL, gy REAL, gz REAL, "
            + "pairs INTEGER, d_med REAL, br REAL, skin REAL, amb REAL, lost REAL, awake INTEGER, walk INTEGER)";

    private static Object nz(float v) { return Float.isNaN(v) ? null : (Object) Double.valueOf(v); }
    private static float fl(Cursor q, int i) { return q.isNull(i) ? Float.NaN : (float) q.getDouble(i); }

    private static final Object MIN_LOCK = new Object();      // 0.145.0 REVIEWFIX: review 145 F1: single flight of the stress_min extend step (the first open after MIN_RULE 2 reads 14 days of r18)
    /**
     * Extends the stored minutes with the new seconds (the first run reads the whole 14-day window of r18 records once, streamed; later runs from the last stored minute less 2,
     * fed from 10 minutes earlier so the step counter and the interval filter are warm) and scores the window. nights: the stored nights (their median resting rate is the
     * fallback baseline). As StressModel.load, call off the main thread.
     */
    static Result load(SQLiteDatabase db, long newest, List<TodayModel.NightStat> nights) {
        double low = Double.NaN;
        if (nights != null && !nights.isEmpty()) { List<Double> l = new ArrayList<>(); for (TodayModel.NightStat s : nights) if (!Double.isNaN(s.hrLow5)) l.add(s.hrLow5);
            if (!l.isEmpty()) { double[] v = new double[l.size()]; for (int i = 0; i < v.length; i++) v[i] = l.get(i); Arrays.sort(v); low = v[v.length / 2]; } }
        long windowStart = newest - WINDOW_DAYS * 86400L;
        synchronized (MIN_LOCK) {      // 0.145.0 REVIEWFIX: review 145 F1: one stress_min extend at a time (a second caller waits, then reads only the new minutes)
        db.execSQL(SQL_MIN);
        db.execSQL("CREATE TABLE IF NOT EXISTS stress_min_rule (v INTEGER)");
        int rule = 0; Cursor rq = db.rawQuery("SELECT MAX(v) FROM stress_min_rule", null); try { if (rq.moveToFirst() && !rq.isNull(0)) rule = rq.getInt(0); } finally { rq.close(); }
        if (rule != MIN_RULE) { db.execSQL("DELETE FROM stress_min"); db.execSQL("DELETE FROM stress_min_rule"); db.execSQL("INSERT INTO stress_min_rule (v) VALUES (?)", new Object[] { MIN_RULE }); }
        long last = 0; Cursor m = db.rawQuery("SELECT MAX(t) FROM stress_min", null); try { if (m.moveToFirst() && !m.isNull(0)) last = m.getLong(0); } finally { m.close(); }
        long from = Math.max(windowStart / 60L * 60L, last > 0 ? last - 120L : 0L);
        MinuteAgg agg = new MinuteAgg();
        Cursor q = db.rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] { String.valueOf(from - 600L) });
        try { while (q.moveToNext()) agg.feed(q.getBlob(0)); } finally { q.close(); }
        List<Minute> fresh = agg.finish();
        db.beginTransaction();
        try {
            for (Minute x : fresh) {
                if (x.t < from) continue;
                db.execSQL("INSERT OR REPLACE INTO stress_min (t, sec, hr_n, steps, hr, mot, gx, gy, gz, pairs, d_med, br, skin, amb, lost, awake, walk) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        new Object[] { x.t, x.sec, x.hrN, x.steps, nz(x.hr), nz(x.mot), nz(x.gx), nz(x.gy), nz(x.gz), x.pairs, nz(x.dMed), nz(x.br), nz(x.skin), nz(x.amb), nz(x.lostPct), x.awake ? 1 : 0, x.walkCorr ? 1 : 0 });
            }
            db.execSQL("DELETE FROM stress_min WHERE t < ?", new Object[] { windowStart - 86400L });
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        }      // 0.145.0 REVIEWFIX: end of the MIN_LOCK block
        List<Minute> all = new ArrayList<>();
        Cursor r = db.rawQuery("SELECT t, sec, hr_n, steps, hr, mot, gx, gy, gz, pairs, d_med, br, skin, amb, lost, awake, walk FROM stress_min WHERE t >= ? ORDER BY t", new String[] { String.valueOf(windowStart) });
        try {
            while (r.moveToNext()) {
                Minute x = new Minute(); x.t = r.getLong(0); x.sec = r.getInt(1); x.hrN = r.getInt(2); x.steps = r.getInt(3); x.hr = fl(r, 4); x.mot = fl(r, 5); x.gx = fl(r, 6); x.gy = fl(r, 7); x.gz = fl(r, 8);
                x.pairs = r.getInt(9); x.dMed = fl(r, 10); x.br = fl(r, 11); x.skin = fl(r, 12); x.amb = fl(r, 13); x.lostPct = fl(r, 14); x.awake = r.getInt(15) == 1; x.walkCorr = r.getInt(16) == 1;
                all.add(x);
            }
        } finally { r.close(); }
        long[][] fr = null; try { fr = StressModel.nightFrames(db, windowStart - 86400L, newest); } catch (Throwable ignored) { }
        return score(all, TodayModel.dayStartOf(newest), newest, low, TimeZone.getDefault(), fr);
    }

    /** The stress model in use as 5-minute bins (StressFullActivity, RingDetail): v3's view when RingRules.STRESS_V3 (v2 if v3 fails), else v2. Worker threads only. */
    static StressModel.Result inUse(SQLiteDatabase db, long newest, List<TodayModel.NightStat> nights) {
        if (RingRules.STRESS_V3) { try { return asV2(load(db, newest, nights)); } catch (Throwable ignored) { } }
        return StressModel.load(db, newest, nights);
    }
}
