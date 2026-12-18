package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) R5 = pulse lock held (StillGate.lockLost: byte 109 / 108 not 0x80) in >= 80 % of a window's seconds, so a still window is still, awake AND locked (StillGate's one test; Result.lockRejected counts the windows it drops). Coverage in still minutes: Result.todayStillMin = the minutes today's still stretches span, todayValuedMin = those of the stretches with a value; the sub-line says 'N still min' after the stretches, and with under StillGate.BR_MIN_STILL (5) valued still minutes today it says 'too few still minutes' instead of today's number (the Latest 2-minute entry stays); the detail says so too.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141 F1 / F2 / N2 / N3 / N5 (this file was never released, so it is edited directly; the 0.141.0 BREATHV2 file is git ee6a34c).
//   F1: HOW no longer says that a number only shows when you have been still (true by day, not live): 'By day it only shows after 2 still minutes. Moving, turning your wrist and
//   working with your hands stop it.' ('talking' left out: no day rule sees it) and a live line 'Live cannot tell whether you are moving: a live number while you move, talk or work is
//   not your breathing.' (LiveBreathRolling's header gives the measured false-show share). F2: the unchecked numbers of Today's sub-line carry their label: 'Now 14 a minute (live, not
//   checked)', 'Latest 15 a minute (still 2 min to 10:00, not checked)', 'today 13.5 (not checked) from 3 still stretches'; last night's value stays unlabelled (it is checked).
//   N2: a still stretch is today's when it ENDS after local midnight (Result.isToday); today(), todayOf(), todayValued(), todayAgree, todayCount and todayMedian all follow it
//   (today's value = the middle of the readings of today's stretches), so a stretch over midnight no longer reads 'today 15.0 from 0 still stretches'; the Latest entry is today's by
//   the end of its window. N3: the night line reads SleepNight.BR_NIGHT_CHECK's new words ('At night (asleep) the value comes from your beats, and the method was checked on ...').
//   N5: 'yesterday' = the calendar day before (Result.yesterdayStart = local midnight of the day before, 23 / 24 / 25 h), not dayStart - 86400; HealthActivity passes LONDON.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) the day value by the B164 PhysioNet benchmark's winner for still daytime minutes (bench report 7b; real respiration
// reference): BreathEst.dayFusion on 120 s of gate-ok beats = the median of three estimates (specF2: f^2-weighted spectral peak; AR pole: Burg AR(10); count: band-pass and
// count the breaths), shown only when all three are present and their spread is at most 2 a minute (BreathEst.FUSION_NEED / FUSION_SPREAD). On PhysioNet at rest (Fantasia +
// slpdb awake, ECG beats): within 1 a minute of the breathing sensor in 90.2 % of the windows it shows (coverage 59.5 %, MAE 0.43; est2_report.md, Java = benchmark).
// NOT YET CHECKED against a chest breathing sensor on him (MG_breath164 pending): the screens say so (DAY_CHECK).
// The still-awake rule is unchanged (R1 byte 63, R2 dyn_g, R3 state, R4 wrist angle; same limits) but evaluated per 2-MINUTE window (WIN = BreathEst.DAY_W = 120 s) on a
// 60-s grid (STEP_S): two consecutive still minutes. The wrist never gives a value by day; it only sets 'agrees with wrist movement' on a still STRETCH (a run of still windows
// one minute apart) of 5 minutes or more, by the unchanged rules on its 5-minute windows (BreathEst.gravityWindow; clear AND peak ratio > 20 AND away from the heartbeat alias
// |HR - 60|; within 1.5 a minute of the stretch's value). Today's value = the median of today's 2-minute values; the detail lists each still stretch with the middle of its values.
// Replaces the 0.141.0 DAYLIVE 5-minute optical-window rule (BreathEst.opticalWindow on 300 s, ratio > 4): that file is git 4e9b826; this file was never released.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) detail(..., nightSource, tz): last night's value with its source ('from beats and wrist movement', SleepNight.brSource); HOW adds one line: the night value also uses wrist movement where the beats are unclear (83 % within 1 a minute). The day and live values are unchanged.
// FILE VERSION 0.141.0 (15 Dec 2026): NEW (DAYLIVE). DAYTIME breathing rate from the stored per-second records (his word 21:19 'Why isn't breathing rate calculated during the day or live?').
// Input: the last 24 h of R18 records, read the way DayLog.today / HealthModel.load read them ('SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts'; read-only; HealthModel.dayBreath).
// STILL AWAKE window (only these are worked out), counted over its seconds (a missing record counts against it):
//   R1 byte 63 (activity class) == 0 in >= STILL_SHARE (90 %) of the seconds;
//   R2 median dyn_g (f32 @41, over the records present) <= DYN_MAX_G (0.015 g);
//   R3 sleep state 0 or 1 in >= AWAKE_SHARE (80 %) of the seconds;
//   R4 wrist angle steady: the angle between the first 10-s mean gravity vector (ANGLE_BLOCK_S) and every later one is <= ANGLE_MAX_DEG (10 degrees).
// Beats: gate-ok intervals (SleepNight.rrGateOk, 300-2000 ms); interval time = record second + slot index x 0.01 s (SleepNight's convention: Vit.rrO, vitals(), rrWords()).
// THE WRIST BY DAY (owner's data, MG_breath164, still-awake windows with the H10, 15 Dec): wrist gravity alone matched the chest strap's beat-derived rate in 25 % (n 75, slow by day),
//   so it never gives a value; the 1-Hz gravity series folds the wrist's heartbeat motion to |HR - 60| a minute, inside the breathing band by day (HR 66-90), hence the alias guard
//   (ALIAS_TOL_PER_MIN 1.0, mean byte 22, 0 left out; no heart rate = does not count) and the ratio guard (WRIST_DAY_RATIO 20; nights: 94 % within 1 at > 20 against 83 % at > 4).
// Output: every still-awake 2-minute window {start, fusion, value, meanHr}, every still stretch {start, end, value, wrist, agree, kind}, the latest window with a value, today's value
// with its count, and the coverage counts. Nothing is stored. Pure Java (no Android); tested off the phone (DayBreathTest).
final class DayBreath {
    private DayBreath() {}

    static final int WIN = BreathEst.DAY_W;               // 120 s: the window the value is worked out on (two still minutes)
    static final int STEP_S = 60;                         // the grid: a window starts every minute (start = a multiple of 60 s)
    static final int WRIST_WIN = BreathEst.WIN;           // 300 s: the wrist's windows inside a still stretch (BreathEst.gravityWindow's own length)
    static final long SPAN_S = 86400L;                    // the last 24 h
    static final double STILL_SHARE = 0.90, AWAKE_SHARE = 0.80, DYN_MAX_G = 0.015;      // R1, R3, R2 (brief, 14 Dec work-day clue)
    static final int ANGLE_BLOCK_S = 10;                  // R4: 10-s mean gravity vectors
    static final double ANGLE_MAX_DEG = 10.0;             // R4: largest angle from the first one
    static final double WRIST_DAY_RATIO = 20.0;           // the wrist counts for the AGREE flag only above this peak ratio
    static final double ALIAS_TOL_PER_MIN = 1.0;          // heartbeat alias guard (flag only): |peak - |HR - 60|| must be more than this
    static final double AGREE_PER_MIN = 1.5;              // the wrist within this of the stretch's value = AGREE
    static final int K_NONE = 0, K_AGREE = 1, K_OPTICAL = 2;
    static final TimeZone LONDON = TimeZone.getTimeZone("Europe/London");
    /** What the day value was checked against (screens; est2_report: fusionB 120 s, PhysioNet awake at rest, 90.2 % within 1 a minute of the windows it shows). */
    static final String DAY_CHECK = "not yet checked against a chest breathing sensor on you; on public recordings at rest 90 % within 1 a minute when shown";

    /** One still-awake 2-minute window [start, start + WIN). */
    static final class Win {
        long start;
        BreathEst.Fusion fusion;                          // BreathEst.dayFusion's result; null = too few clean beats (window4's rules)
        double value = Double.NaN;                        // the shown value = fusion.perMin when the fusion is valid, else NaN
        double meanHr = Double.NaN;                       // mean strap heart rate of the window (byte 22, 0 left out)
        boolean hasValue() { return !Double.isNaN(value); }
    }

    /** A still stretch: still windows one minute apart, [start, end). */
    static final class Stretch {
        long start, end;
        final List<Win> windows = new ArrayList<>();
        int valued;                                       // windows with a value
        double value = Double.NaN;                        // the middle (median) of their values, NaN without one
        final List<BreathEst.Est> wrist = new ArrayList<>();      // the wrist estimate of each 5-minute window inside the stretch (null-free; only stretches of 5 minutes or more)
        int wristCounted;                                 // of them, counted for the flag (clear, ratio > 20, away from the heartbeat alias, a heart rate)
        double wristValue = Double.NaN;                   // the median of the counted ones
        boolean agree;                                    // a value, a counted wrist value, within AGREE_PER_MIN
        int kind = K_NONE;                                // K_AGREE / K_OPTICAL (a value) / K_NONE (no clear rhythm from the beats)
        int minutes() { return (int) ((end - start) / 60L); }
    }

    /** The day's result. */
    static final class Result {
        long endTs;                                       // the newest record (end of the 24 h)
        long dayStart;                                    // local midnight of today (Europe/London)
        long yesterdayStart;                              // local midnight of the day before (a calendar day: 23, 24 or 25 h before dayStart)
        final List<Win> windows = new ArrayList<>();      // every still-awake 2-minute window of the last 24 h, oldest first
        final List<Stretch> stretches = new ArrayList<>();      // the still stretches, oldest first
        int angleRejected;                                // windows that passed R1-R3 but not R4 (the wrist turned)
        int lockRejected;      // 0.145.0 STILLDAY: windows that passed R1 and R3 but not R5 (pulse lock lost in more than 20 % of the seconds)
        int todayStillMin, todayValuedMin;      // 0.145.0 STILLDAY: the minutes today's still stretches span, and those of the stretches with a value (what the day value is based on)
        Win latest;                                       // the newest window with a value, null when none
        double todayMedian = Double.NaN;                  // today's value: median of the window values of today's stretches (NaN with none)
        int todayCount;                                   // the windows with a value in today's stretches
        int todayAgree;                                   // today's stretches with a value that agree with wrist movement

        /** A stretch is today's when it ends after local midnight (a stretch over midnight counts as today's; its end is exclusive). */
        boolean isToday(Stretch s) { return s.end > dayStart; }
        /** Today's stretches. */
        List<Stretch> today() { List<Stretch> o = new ArrayList<>(); for (Stretch s : stretches) if (isToday(s)) o.add(s); return o; }
        int stillToday() { return today().size(); }
        /** Today's stretches of one kind. */
        int todayOf(int kind) { int k = 0; for (Stretch s : stretches) if (isToday(s) && s.kind == kind) k++; return k; }
        /** Today's stretches with a value. */
        int todayValued() { int k = 0; for (Stretch s : stretches) if (isToday(s) && s.valued > 0) k++; return k; }
    }

    /** Local midnight (tz) of the day holding nowSec. */
    static long dayStartOf(long nowSec, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz, Locale.UK);
        c.setTimeInMillis(nowSec * 1000L);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis() / 1000L;
    }

    /** The heartbeat alias of a 1-Hz series: |HR - 60| a minute. */
    static double aliasOf(double meanHr) { return Math.abs(meanHr - 60.0); }

    /** Angle between two vectors in degrees (0 when either is zero). */
    static double angleDeg(double ax, double ay, double az, double bx, double by, double bz) {
        double na = Math.sqrt(ax * ax + ay * ay + az * az), nb = Math.sqrt(bx * bx + by * by + bz * bz);
        if (!(na > 1e-9) || !(nb > 1e-9)) return 0;
        double c = (ax * bx + ay * by + az * bz) / (na * nb);
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, c))));
    }

    private static final int F_STILL = 1, F_AWAKE = 2;
    private static final int F_LOCK = 4;      // 0.145.0 STILLDAY: R5, pulse lock held in this second

    /** One pass over the records: the few fields the windows need, per second (about 41 bytes a second, so a day is ~3.5 MB, not 86,400 record copies). */
    static final class Acc {
        long[] ts = new long[4096]; byte[] fl = new byte[4096]; byte[] hr = new byte[4096]; float[] dyn = new float[4096];
        float[][] g = new float[3][4096]; short[] rr = new short[4 * 4096];   // rr[4 i + slot] = gate-ok interval in ms (300-2000), 0 = none
        int n; boolean sorted = true;

        void add(byte[] f) {
            if (!R18Codec.isR18(f)) return;
            if (n == ts.length) grow();
            long t = R18Codec.ts(f);
            if (n > 0 && t <= ts[n - 1]) sorted = false;
            ts[n] = t;
            int st = R18Codec.state(f);
            // was: fl[n] = (byte) ((R18Codec.u8(f, 63) == 0 ? F_STILL : 0) | (st == 0 || st == 1 ? F_AWAKE : 0));      // 0.145.0 STILLDAY (was)
            fl[n] = (byte) ((R18Codec.u8(f, 63) == 0 ? F_STILL : 0) | (st == 0 || st == 1 ? F_AWAKE : 0) | (StillGate.lockLost(f) ? 0 : F_LOCK));      // 0.145.0 STILLDAY
            hr[n] = (byte) R18Codec.hr(f);
            dyn[n] = R18Codec.f32(f, 41);
            g[0][n] = R18Codec.f32(f, 45); g[1][n] = R18Codec.f32(f, 49); g[2][n] = R18Codec.f32(f, 53);
            if (SleepNight.rrGateOk(f)) {
                int c = Math.min(R18Codec.u8(f, 23), 4);
                for (int w = 0; w < c; w++) { double v = R18Codec.rr(f, w); if (v > 300 && v < 2000) rr[4 * n + w] = (short) v; }
            }
            n++;
        }

        private void grow() {
            int m = 2 * ts.length;
            ts = Arrays.copyOf(ts, m); fl = Arrays.copyOf(fl, m); hr = Arrays.copyOf(hr, m); dyn = Arrays.copyOf(dyn, m);
            for (int a = 0; a < 3; a++) g[a] = Arrays.copyOf(g[a], m);
            rr = Arrays.copyOf(rr, 4 * m);
        }

        /** Time order, one record a second (the database gives that already; a list out of order is sorted and a repeated second keeps its first record). */
        private void order() {
            if (sorted) return;
            long[] key = new long[n];
            for (int i = 0; i < n; i++) key[i] = (ts[i] << 21) | i;          // ts < 2^40, i < 2^21 (compute() passes 24 h only)
            Arrays.sort(key);
            long[] t2 = new long[n]; byte[] f2 = new byte[n], h2 = new byte[n]; float[] d2 = new float[n]; float[][] g2 = new float[3][n]; short[] r2 = new short[4 * n];
            int m = 0;
            for (int k = 0; k < n; k++) {
                int i = (int) (key[k] & ((1 << 21) - 1));
                if (m > 0 && ts[i] == t2[m - 1]) continue;
                t2[m] = ts[i]; f2[m] = fl[i]; h2[m] = hr[i]; d2[m] = dyn[i];
                for (int a = 0; a < 3; a++) g2[a][m] = g[a][i];
                System.arraycopy(rr, 4 * i, r2, 4 * m, 4);
                m++;
            }
            ts = t2; fl = f2; hr = h2; dyn = d2; g = g2; rr = r2; n = m; sorted = true;
        }

        /** R4: the wrist angle stays within ANGLE_MAX_DEG of the first 10-s mean gravity vector over [s, s + WIN) (blocks without a finite record are skipped). */
        boolean angleSteady(long s, int p, int q) {
            int nb = WIN / ANGLE_BLOCK_S;
            double[] sx = new double[nb], sy = new double[nb], sz = new double[nb]; int[] c = new int[nb];
            for (int i = p; i < q; i++) {
                int b = (int) ((ts[i] - s) / ANGLE_BLOCK_S); if (b < 0 || b >= nb) continue;
                float x = g[0][i], y = g[1][i], z = g[2][i];
                if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z) || Float.isInfinite(x) || Float.isInfinite(y) || Float.isInfinite(z)) continue;
                sx[b] += x; sy[b] += y; sz[b] += z; c[b]++;
            }
            int f = -1;
            for (int b = 0; b < nb; b++) {
                if (c[b] == 0) continue;
                if (f < 0) { f = b; continue; }
                if (angleDeg(sx[f], sy[f], sz[f], sx[b], sy[b], sz[b]) > ANGLE_MAX_DEG) return false;
            }
            return true;
        }

        /** The gate-ok beats of every record, in time order: {time (record second + slot x 0.01 s)}, {interval ms}; the count in [0]. */
        private int beats(double[] bt, double[] bv) {
            int k = 0;
            for (int i = 0; i < n; i++) for (int w = 0; w < 4; w++) { int v = rr[4 * i + w]; if (v > 0) { bt[k] = ts[i] + w * 0.01; bv[k] = v; k++; } }
            return k;
        }

        /** Mean byte-22 heart rate over records [p, q) (0 left out), NaN with none. */
        private double meanHr(int p, int q) { double hs = 0; int hc = 0; for (int i = p; i < q; i++) { int h = hr[i] & 0xff; if (h > 0) { hs += h; hc++; } } return hc > 0 ? hs / hc : Double.NaN; }

        private int first(long t) { int lo = 0, hi = n; while (lo < hi) { int m = (lo + hi) >>> 1; if (ts[m] < t) lo = m + 1; else hi = m; } return lo; }

        /** The windows and stretches of the 24 h ending at endTs; today = from local midnight (tz) of nowSec. */
        Result result(long endTs, long nowSec, TimeZone tz) {
            order();
            Result r = new Result();
            r.endTs = endTs; r.dayStart = dayStartOf(nowSec, tz); r.yesterdayStart = dayStartOf(r.dayStart - 1, tz);
            long s0 = Math.floorDiv(endTs - SPAN_S + STEP_S - 1, (long) STEP_S) * STEP_S;      // the first grid start inside the 24 h
            int needStill = (int) Math.ceil(STILL_SHARE * WIN - 1e-9), needAwake = (int) Math.ceil(AWAKE_SHARE * WIN - 1e-9);
            int needLock = StillGate.need(StillGate.LOCK_SHARE, WIN);      // 0.145.0 STILLDAY: R5, 96 of 120 seconds
            double[] bt = new double[4 * n], bv = new double[4 * n];
            int nb = beats(bt, bv);
            float[] dv = new float[WIN + 1];
            int p = 0;
            for (long s = s0; s + WIN <= endTs + 1; s += STEP_S) {
                while (p < n && ts[p] < s) p++;
                int q = p; while (q < n && ts[q] < s + WIN) q++;
                if (q - p < needStill) continue;
                int still = 0, awake = 0, nd = 0;
                for (int i = p; i < q; i++) {
                    if ((fl[i] & F_STILL) != 0) still++;
                    if ((fl[i] & F_AWAKE) != 0) awake++;
                }
                if (still < needStill || awake < needAwake) continue;                    // R1, R3
                int lock = 0; for (int i = p; i < q; i++) if ((fl[i] & F_LOCK) != 0) lock++;      // 0.145.0 STILLDAY
                if (lock < needLock) { r.lockRejected++; continue; }      // 0.145.0 STILLDAY: R5
                for (int i = p; i < q; i++) { float x = dyn[i]; if (!Float.isNaN(x) && !Float.isInfinite(x) && nd < dv.length) dv[nd++] = x; }
                if (nd == 0) continue;
                Arrays.sort(dv, 0, nd);
                double md = nd % 2 == 1 ? dv[nd / 2] : 0.5 * (dv[nd / 2 - 1] + dv[nd / 2]);
                if (!(md <= DYN_MAX_G)) continue;                                         // R2
                if (!angleSteady(s, p, q)) { r.angleRejected++; continue; }               // R4
                Win w = new Win(); w.start = s;
                w.fusion = BreathEst.dayFusion(bt, bv, nb, s + WIN);                      // every estimate through BreathEst (window4 + fusionB on 120 s)
                if (w.fusion != null && w.fusion.valid) w.value = w.fusion.perMin;        // the value: the fusion when valid, never the wrist
                w.meanHr = meanHr(p, q);
                r.windows.add(w);
            }
            Stretch cur = null;
            for (Win w : r.windows) {
                if (cur == null || w.start != cur.windows.get(cur.windows.size() - 1).start + STEP_S) { cur = new Stretch(); cur.start = w.start; r.stretches.add(cur); }
                cur.windows.add(w); cur.end = w.start + WIN;
            }
            for (Stretch st : r.stretches) stretch(st);
            for (Win w : r.windows) if (w.hasValue()) r.latest = w;
            List<Double> vs = new ArrayList<>();
            for (Stretch st : r.today()) for (Win w : st.windows) if (w.hasValue()) vs.add(w.value);      // today's value: the readings of today's stretches (the same rule as today())
            r.todayCount = vs.size(); r.todayMedian = median(vs);
            for (Stretch st : r.today()) { r.todayStillMin += st.minutes(); if (st.valued > 0) r.todayValuedMin += st.minutes(); }      // 0.145.0 STILLDAY
            for (Stretch st : r.today()) if (st.agree) r.todayAgree++;
            return r;
        }

        /** A stretch's value (median of its window values), its wrist windows (5 minutes each from its start, the AGREE flag only) and its kind. */
        void stretch(Stretch st) {
            List<Double> vs = new ArrayList<>();
            for (Win w : st.windows) if (w.hasValue()) vs.add(w.value);
            st.valued = vs.size(); st.value = median(vs);
            List<Double> wv = new ArrayList<>();
            for (long s = st.start; s + WRIST_WIN <= st.end; s += WRIST_WIN) {
                BreathEst.Est e = BreathEst.gravityWindow(ts, g, null, n, s);
                if (e == null) continue;
                st.wrist.add(e);
                double hr5 = meanHr(first(s), first(s + WRIST_WIN));
                if (wristCounts(e, hr5)) { st.wristCounted++; wv.add(e.perMin); }
            }
            st.wristValue = median(wv);
            st.agree = st.valued > 0 && !Double.isNaN(st.wristValue) && Math.abs(st.value - st.wristValue) <= AGREE_PER_MIN;
            st.kind = st.valued == 0 ? K_NONE : st.agree ? K_AGREE : K_OPTICAL;
        }
    }

    /** The wrist estimate counts for the AGREE flag: clear, peak ratio > WRIST_DAY_RATIO, a heart rate, and more than ALIAS_TOL_PER_MIN from the heartbeat alias |HR - 60|. */
    static boolean wristCounts(BreathEst.Est e, double meanHr) {
        return e != null && e.clear && e.ratio > WRIST_DAY_RATIO && !Double.isNaN(meanHr) && Math.abs(e.perMin - aliasOf(meanHr)) > ALIAS_TOL_PER_MIN;
    }

    /** Median of the values (NaN with none). */
    static double median(List<Double> v) {
        if (v == null || v.isEmpty()) return Double.NaN;
        double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i);
        Arrays.sort(a); int m = a.length;
        return m % 2 == 1 ? a[m / 2] : 0.5 * (a[m / 2 - 1] + a[m / 2]);
    }

    /** The day's result from a list of records (any order); endTs = the newest record, nowSec = the phone's clock (for 'today'). */
    static Result compute(List<byte[]> recs, long endTs, long nowSec, TimeZone tz) {
        Acc a = new Acc();
        if (recs != null) for (byte[] f : recs) if (f != null && R18Codec.isR18(f) && R18Codec.ts(f) > endTs - SPAN_S - WIN && R18Codec.ts(f) <= endTs) a.add(f);
        return a.result(endTs, nowSec, tz);
    }

    // ------------------------------------------------------------------ one kept result (HealthModel.load runs every 60 s; records arrive every 30 min)
    private static Result kept;

    /** The kept result when it is for the same newest record and the same local day, else null. */
    static synchronized Result cached(long endTs, long nowSec, TimeZone tz) {
        Result r = kept;
        return r != null && r.endTs == endTs && r.dayStart == dayStartOf(nowSec, tz) ? r : null;
    }

    static synchronized Result keep(Result r) { kept = r; return r; }

    // ------------------------------------------------------------------ words (plain, for the Today page and its detail view)
    static String rate0(double v) { return String.format(Locale.UK, "%.0f", v); }
    static String rate1(double v) { return String.format(Locale.UK, "%.1f", v); }
    static String hm(long ts, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz, Locale.UK); c.setTimeInMillis(ts * 1000L);
        return String.format(Locale.UK, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }
    static String stretches(int k) { return k == 1 ? "1 still stretch" : k + " still stretches"; }

    /** What a stretch's line says after its times. */
    static String kindWords(Stretch s) {
        switch (s.kind) {
            case K_AGREE: return rate0(s.value) + " a minute  beats, agrees with wrist movement";
            case K_OPTICAL: return rate0(s.value) + " a minute  beats";
            default: return "\u2014  no clear rhythm from your beats";
        }
    }

    /** A stretch's line: '19:40-19:52  14 a minute  beats'. */
    static String stretchLine(Stretch s, TimeZone tz) { return hm(s.start, tz) + "-" + hm(s.end, tz) + "  " + kindWords(s); }

    /** Today's value: one decimal from 3 values on, else whole numbers; a dash with none. */
    // was: static String todayText(Result r) { return r == null || r.todayCount == 0 ? "\u2014" : r.todayCount >= 3 ? rate1(r.todayMedian) : rate0(r.todayMedian); }      // 0.145.0 STILLDAY (was)
    static String todayText(Result r) { return r == null || r.todayCount == 0 || !enoughToday(r) ? "\u2014" : r.todayCount >= 3 ? rate1(r.todayMedian) : rate0(r.todayMedian); }      // 0.145.0 STILLDAY: a dash with too few still minutes
    /** Enough still minutes today for a day value (StillGate.BR_MIN_STILL). */      // 0.145.0 STILLDAY
    static boolean enoughToday(Result r) { return r != null && r.todayValuedMin >= StillGate.BR_MIN_STILL; }      // 0.145.0 STILLDAY
    /** ', N still min' after the stretches. */      // 0.145.0 STILLDAY
    static String stillMin(int min) { return ", " + min + " still min"; }      // 0.145.0 STILLDAY

    /** The words after a day or live number that has not been checked on him (review 141 F2; DAY_CHECK / LiveBreathRolling.LIVE_CHECK give the public-recordings figures). */
    static final String NOT_CHECKED = "not checked";

    /** The sub-line of Today's Breathing row, e.g. 'Now 14 a minute (live, not checked) \u00b7 today 13.5 (not checked) from 3 still stretches \u00b7 last night 10.3'. live = LiveBreathRolling's
     *  shown value or null; nightText = SleepNight.brText of last night ('\u2014' when none; checked, so no label). Coverage in words; no number when there is none to trust.
     *  The Latest entry's day is the day its window ends in (today / yesterday = the calendar day before / earlier); tz = the zone of the day boundary (LONDON on the phone). */
    static String subLine(Result r, BreathEst.Est live, String nightText, TimeZone tz) {
        List<String> parts = new ArrayList<>();
        if (live != null) parts.add("Now " + rate0(live.perMin) + " a minute (live, " + NOT_CHECKED + ")");
        else if (r != null && r.latest != null) {
            long end = r.latest.start + WIN;
            parts.add("Latest " + rate0(r.latest.value) + " a minute (still 2 min to " + hm(end, tz) + (end > r.dayStart ? "" : end > r.yesterdayStart ? " yesterday" : " earlier") + ", " + NOT_CHECKED + ")");
        }
        if (r != null) {
            int st = r.stillToday(), sv = r.todayValued();
            // was: if (r.todayCount > 0) parts.add("today " + todayText(r) + " (" + NOT_CHECKED + ") from " + stretches(sv));      // 0.145.0 STILLDAY (was)
            if (r.todayCount > 0 && enoughToday(r)) parts.add("today " + todayText(r) + " (" + NOT_CHECKED + ") from " + stretches(sv) + stillMin(r.todayValuedMin));      // 0.145.0 STILLDAY
            else if (r.todayCount > 0) parts.add("today " + StillGate.basedOn(r.todayValuedMin, StillGate.BR_MIN_STILL).replace(" today", ""));      // 0.145.0 STILLDAY: 'too few still minutes (3; needs 5)', no number
            // was: else if (st > 0) parts.add("today " + stretches(st) + ", no clear rhythm yet");      // 0.145.0 STILLDAY (was)
            else if (st > 0) parts.add("today " + stretches(st) + stillMin(r.todayStillMin) + ", no clear rhythm yet");      // 0.145.0 STILLDAY
        }
        if (nightText != null && !nightText.isEmpty() && !"\u2014".equals(nightText)) parts.add("last night " + nightText);
        if (parts.isEmpty()) return "No value yet: it needs you to keep still, awake, for 2 minutes. Tap for how it works";
        StringBuilder b = new StringBuilder();
        for (String s : parts) { if (b.length() > 0) b.append(" \u00b7 "); b.append(s); }
        return b.toString();
    }

    /** Live has no stillness test (LiveBreathRolling's header: the measured false-show share on beats with no breathing in them), so the screens say so (review 141 F1). */
    static final String LIVE_MOVING = "Live cannot tell whether you are moving: a live number while you move, talk or work is not your breathing.";

    static final String HOW = "HOW THIS WORKS\n"
            + "Your heart speeds up a little as you breathe in and slows as you breathe out. The strap times every beat, and the app reads that rhythm.\n"
            + "By day, after 2 still minutes, the app reads the last 2 minutes of beats in three ways (the strongest rhythm, a breathing model, and counting the breaths); "
            + "a number shows only when all three agree within 2 a minute. It is " + DAY_CHECK + ".\n"
            + "Live, the app does the same on the last minute every 10 seconds and shows the middle of the last three readings (each kept for up to 30 seconds). It is " + LiveBreathRolling.LIVE_CHECK + ".\n"
            + "The app also looks at the small rocking of your wrist with each breath. By day it is never used on its own (on your own still stretches it read too slow); "
            + "when a still stretch of 5 minutes or more gives the same rate within 1.5 a minute, the stretch is marked 'agrees with wrist movement'.\n"
            + "Today's value is the middle of the 2-minute readings of today's still stretches (a stretch that runs past midnight counts as today's); each still stretch shows the middle of its own.\n"
            + "At night (asleep) the value comes from your beats, and " + SleepNight.BR_NIGHT_CHECK + ".\n"
            + "Where the beats are unclear at night, last night's value also uses the wrist movement of breathing (" + SleepNight.BR_WRIST_CHECK + ").\n"
            + "By day it only shows after 2 still minutes. Moving, turning your wrist and working with your hands stop it.\n"
            + LIVE_MOVING + "\n"
            + "An estimate for your own interest, not a medical measurement.";

    /** 0.141.0 SLEEPPOLISH (E): detail(...) with last night's source after its value ('Last night (asleep): 12 a minute, from beats and wrist movement'); nightSource "" or null = as detail(...). */
    static String detail(Result r, BreathEst.Est live, String liveLabel, String liveReason, String nightText, String nightSource, TimeZone tz) {      // 0.141.0 SLEEPPOLISH
        String d = detail(r, live, liveLabel, liveReason, nightText, tz), key = "Last night (asleep): " + nightText + " a minute\n";      // 0.141.0 SLEEPPOLISH
        int i = nightSource == null || nightSource.isEmpty() ? -1 : d.indexOf(key);      // 0.141.0 SLEEPPOLISH
        return i < 0 ? d : d.substring(0, i + key.length() - 1) + ", " + nightSource + d.substring(i + key.length() - 1);      // 0.141.0 SLEEPPOLISH
    }      // 0.141.0 SLEEPPOLISH
    /** The detail view's text: the live value, today's still stretches (times, value, which estimate), today's value with its coverage, and the note. */
    static String detail(Result r, BreathEst.Est live, String liveLabel, String liveReason, String nightText, TimeZone tz) {
        StringBuilder b = new StringBuilder();
        b.append(liveLabel).append(": ").append(live != null ? rate0(live.perMin) + " a minute" : "\u2014 " + (liveReason == null ? "" : liveReason)).append('\n');
        if (nightText != null && !"\u2014".equals(nightText)) b.append("Last night (asleep): ").append(nightText).append(" a minute\n");
        b.append('\n');
        List<Stretch> td = r == null ? new ArrayList<Stretch>() : r.today();
        boolean earlier = td.isEmpty() && r != null && !r.stretches.isEmpty();
        List<Stretch> list = earlier ? r.stretches : td;
        b.append(earlier ? "STILL STRETCHES IN THE LAST 24 HOURS (none yet today)\n" : "TODAY'S STILL STRETCHES (2 minutes or more)\n");
        if (list.isEmpty()) b.append("None yet. A stretch counts when you have been still and awake for 2 minutes.\n");
        for (Stretch s : list) b.append(stretchLine(s, tz)).append('\n');
        if (r != null && !earlier && !td.isEmpty()) {
            int mins = 0; for (Stretch s : td) mins += s.minutes();
            b.append("Today: ").append(stretches(td.size())).append(" (").append(mins).append(" min), ").append(r.todayValued()).append(" with a value from your beats (")
                    .append(r.todayAgree).append(" of them agree with wrist movement)");
            int none = r.todayOf(K_NONE);
            if (none > 0) b.append(", ").append(none).append(" with no clear rhythm");
            b.append(".\n");
            // was: if (r.todayCount > 0) b.append("Today's value: ").append(todayText(r)).append(" a minute, the middle of ").append(r.todayCount).append(r.todayCount == 1 ? " 2-minute reading" : " 2-minute readings").append(".\n");      // 0.145.0 STILLDAY (was)
            if (r.todayCount > 0 && enoughToday(r)) b.append("Today's value: ").append(todayText(r)).append(" a minute, the middle of ").append(r.todayCount).append(r.todayCount == 1 ? " 2-minute reading" : " 2-minute readings").append(", ").append(StillGate.basedOn(r.todayValuedMin, StillGate.BR_MIN_STILL)).append(".\n");      // 0.145.0 STILLDAY
            else if (r.todayCount > 0) b.append("No day value: ").append(StillGate.basedOn(r.todayValuedMin, StillGate.BR_MIN_STILL)).append(".\n");      // 0.145.0 STILLDAY
            else b.append("No value today yet.\n");
        }
        b.append('\n').append(HOW);
        return b.toString();
    }
}
