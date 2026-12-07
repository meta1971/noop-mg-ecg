package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) ONE step-counting rule and ONE walking heart-rate correction for the whole app (AUD-REC 2, 3): stepDelta / MinuteSteps (a counter rise
//   counts only between records one second apart and only when it is 11 or less; a minute's steps count when it holds 30 seconds of records) is used here, by Today / Health
//   (TodayModel: the steps headline is now the corrected estimate, raw in the detail) and by Activity (ActivityDetector); walkHr (minutes of 100 or more steps: heart rate
//   minus 24) is used by Activity, the effort zones (TodayModel), the 24-hour zones (HealthModel) and stress (StressModel).
// FILE VERSION 0.38.0 (1 Nov 2026): corrections for the MG wrist strap, fitted against the other devices on 26 Oct to 1 Nov 2026 (Helio and WHOOP 5 on the biceps, Polar H10 on the chest). Personal to this strap and this person; shown as
// a second opinion beside the raw numbers, never in place of them.
//  - STEPS: the wrist counter over-counts when you are not walking steadily. Helio steps over MG steps by MG steps a minute: 1-19 0.27, 20-39 0.42, 40-59 0.58, 60-79 0.63, 80-99 0.70, 100 or more 0.80; weighting each minute by these
//    brought the daily total within -11 % to +13 % of the Helio on 6 days (factors fitted on the same week).
//  - HRV: ECG RMSSD = 3.867 x (median successive difference of the optical beat intervals, ms) ^ 0.548 in still, pulse-locked 5-minute windows; tested on the second half of 75 H10 windows: median error 11 %, against 37 % for the raw optical RMSSD.
//  - HEART RATE: in sustained walking (100 or more steps a minute) the strap read 24 bpm too high against the H10 on 1 Nov; minutes like that are counted and flagged.

import android.content.Context;
import android.database.Cursor;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class MgCalibrations {
    private MgCalibrations() {}

    static double stepFactor(int perMin) { return perMin < 1 ? 0.0 : perMin < 20 ? 0.27 : perMin < 40 ? 0.42 : perMin < 60 ? 0.58 : perMin < 80 ? 0.63 : perMin < 100 ? 0.70 : 0.80; }

    // ------------------------------------------------------------------ 0.122.0 (B122-R): the app's one step rule and one walking heart-rate correction
    /** A rise of the step counter counts only between records one second apart and only when it is at most this (a bigger jump is a glitch or a refilled gap). */
    static final int MAX_STEPS_PER_S = 11;
    /** A minute's steps count only when the minute holds at least this many records. */
    static final int MIN_MINUTE_RECORDS = 30;
    /** Sustained walking: this many steps in a minute. In such minutes the strap read 24 bpm high against the Polar H10 on 1 Nov (decode log 101). */
    static final int WALK_SPM = 100;
    static final double WALK_HR_BIAS = 24.0;

    /** Steps between two records by the rule above (0 when they are not one second apart or the counter jumped). The counter is 16 bit and wraps. */
    static int stepDelta(long prevT, long prevCounter, long t, long counter) {
        if (prevT < 0 || t != prevT + 1) return 0;
        long d = (counter - prevCounter) & 0xFFFFL;
        return d <= MAX_STEPS_PER_S ? (int) d : 0;
    }

    /** The corrected (Helio-equivalent) steps of one minute with this many counted steps. */
    static double corrected(int stepsInMinute) { return stepsInMinute * stepFactor(stepsInMinute); }

    /** The Activity screen's walking correction: heart rate minus 24 in a minute of 100 or more steps, else unchanged. */
    static double walkHr(double hr, int stepsInMinute) { return walkHr(hr, stepsInMinute, WALK_SPM, WALK_HR_BIAS); }
    static double walkHr(double hr, int stepsInMinute, int walkSteps, double bias) { return stepsInMinute >= walkSteps ? hr - bias : hr; }

    /** Steps per minute bucket by the rule above, fed in time order. bucket(t) = (t - origin) / 60 (origin 0 = UTC minutes). */
    static final class MinuteSteps {
        private final long origin; private long prevT = -1, prevS;
        private final java.util.HashMap<Long, int[]> m = new java.util.HashMap<Long, int[]>();      // bucket -> {steps, records}
        MinuteSteps(long origin) { this.origin = origin; }
        long bucket(long t) { return Math.floorDiv(t - origin, 60L); }
        void feed(long t, long counter) {
            int d = stepDelta(prevT, prevS, t, counter); prevT = t; prevS = counter;
            long b = bucket(t); int[] a = m.get(b); if (a == null) { a = new int[2]; m.put(b, a); }
            a[0] += d; a[1]++;
        }
        /** Steps counted in the bucket (for the walking flag; any number of records). */
        int steps(long bucket) { int[] a = m.get(bucket); return a == null ? 0 : a[0]; }
        /** True when the bucket's steps enter a step total (MIN_MINUTE_RECORDS records). */
        boolean counted(long bucket) { int[] a = m.get(bucket); return a != null && a[1] >= MIN_MINUTE_RECORDS; }
        /** {raw, corrected} totals over the buckets in [fromBucket, toBucket]. */
        double[] totals(long fromBucket, long toBucket) {
            double raw = 0, cor = 0;
            for (java.util.Map.Entry<Long, int[]> e : m.entrySet()) { long b = e.getKey(); int[] a = e.getValue(); if (b < fromBucket || b > toBucket || a[1] < MIN_MINUTE_RECORDS) continue; raw += a[0]; cor += corrected(a[0]); }
            return new double[] { raw, cor };
        }
    }

    /** ECG-equivalent RMSSD (ms) from the median absolute successive difference (ms) of optical intervals. */
    static double eqRmssd(double medAbsDiffMs) { return 3.867 * Math.pow(medAbsDiffMs, 0.548); }

    static final class Day { long dayStart; double raw, corrected; int sustainedMin, sustainedLost; }
    static final class NightH { long bed; double rawFirst3 = Double.NaN, eqFirst3 = Double.NaN, eqLast3 = Double.NaN; }
    static final class Result { final List<Day> days = new ArrayList<Day>(); final List<NightH> nights = new ArrayList<NightH>(); int sustainedMin24, sustainedLost24; double sustainedHr24 = Double.NaN; }

    private static double median(List<Double> v) { if (v.isEmpty()) return Double.NaN; List<Double> b = new ArrayList<Double>(v); Collections.sort(b); int n = b.size(); return n % 2 == 1 ? b.get(n / 2) : 0.5 * (b.get(n / 2 - 1) + b.get(n / 2)); }

    /** Pure: per-second {ts, step counter, pulse lock lost 0/1, hr}; returns days with raw and corrected steps and sustained-walking minutes. */
    static Result steps(List<long[]> secs, long nowSec) {
        Result r = new Result(); TreeMap<Long, int[]> minute = new TreeMap<Long, int[]>(); long prevT = -1, prevS = 0;       // minute start -> {steps, seconds, lost seconds, hr sum, hr n}
        for (long[] s : secs) {
            int d = stepDelta(prevT, prevS, s[0], s[1]); if (d > 0) { int[] m = minute.get(s[0] / 60); if (m == null) { m = new int[5]; minute.put(s[0] / 60, m); } m[0] += d; }      // 0.122.0: the shared rule (same as before: one second apart, under 12)
            int[] m = minute.get(s[0] / 60); if (m == null) { m = new int[5]; minute.put(s[0] / 60, m); } m[1]++; if (s[2] == 1) m[2]++; if (s[3] > 30) { m[3] += (int) s[3]; m[4]++; }
            prevT = s[0]; prevS = s[1];
        }
        Calendar cal = Calendar.getInstance(); Map<Long, Day> days = new TreeMap<Long, Day>(); List<Double> hr24 = new ArrayList<Double>();
        for (Map.Entry<Long, int[]> e : minute.entrySet()) {
            long t = e.getKey() * 60L; int[] m = e.getValue(); if (m[1] < MIN_MINUTE_RECORDS) continue;
            cal.setTimeInMillis(t * 1000L); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0); long d0 = cal.getTimeInMillis() / 1000L;
            Day dy = days.get(d0); if (dy == null) { dy = new Day(); dy.dayStart = d0; days.put(d0, dy); }
            dy.raw += m[0]; dy.corrected += corrected(m[0]);
            if (m[0] >= WALK_SPM) { dy.sustainedMin++; if (m[2] >= m[1] / 2) dy.sustainedLost++; if (t >= nowSec - 86400L) { r.sustainedMin24++; if (m[2] >= m[1] / 2) r.sustainedLost24++; if (m[4] > 0) hr24.add((double) m[3] / m[4]); } }
        }
        r.days.addAll(days.values()); r.sustainedHr24 = median(hr24); return r;
    }

    /** Pure: ECG-equivalent and raw optical RMSSD over still, pulse-locked 5-minute windows of the records in [from, to); NaN with fewer than 3 windows. out = {raw median, equivalent median}. */
    static double[] hrv(List<byte[]> recs, long from, long to) {
        List<Double> raw = new ArrayList<Double>(), eq = new ArrayList<Double>(); long w0 = (from / 300L) * 300L;
        int i = 0, n = recs.size();
        for (long w = w0; w < to; w += 300L) {
            List<Double> iv = new ArrayList<Double>(); int sec = 0, still = 0;
            while (i < n && R18Codec.ts(recs.get(i)) < w) i++;
            int j = i; while (j < n && R18Codec.ts(recs.get(j)) < w + 300L) {
                byte[] f = recs.get(j); j++; long t = R18Codec.ts(f); if (t < from || t >= to) continue; sec++; if (R18Codec.state(f) >= 1) still++;
                if ((R18Codec.u8(f, 33) & 0xF0) != 0 || f[108] == (byte) 0x80) continue; int k = Math.min(4, R18Codec.u8(f, 23));
                for (int q = 0; q < k; q++) { double v = R18Codec.rr(f, q); if (v >= 300 && v <= 2000) iv.add(v); }
            }
            if (iv.size() < 100 || sec == 0 || still < 0.8 * sec) continue;
            List<Double> kept = new ArrayList<Double>();
            for (int a = 0; a < iv.size(); a++) { int lo = Math.max(0, a - 11); double ref; if (a - lo >= 5) { List<Double> p = new ArrayList<Double>(iv.subList(lo, a)); Collections.sort(p); int m = p.size(); ref = m % 2 == 1 ? p.get(m / 2) : 0.5 * (p.get(m / 2 - 1) + p.get(m / 2)); } else ref = iv.get(a); if (Math.abs(iv.get(a) - ref) <= 0.4 * ref) kept.add(iv.get(a)); }
            if (kept.size() < 100) continue;
            List<Double> ad = new ArrayList<Double>(); double sq = 0; for (int a = 1; a < kept.size(); a++) { double d = kept.get(a) - kept.get(a - 1); ad.add(Math.abs(d)); sq += d * d; }
            raw.add(Math.sqrt(sq / ad.size())); eq.add(eqRmssd(median(ad)));
        }
        return raw.size() >= 3 ? new double[] { median(raw), median(eq) } : new double[] { Double.NaN, Double.NaN };
    }

    /** Reads the last 8 days for the steps and the last nights for the HRV (call off the main thread). */
    static Result compute(Context c, List<TodayModel.NightStat> nights) {
        long now = System.currentTimeMillis() / 1000L; List<long[]> secs = new ArrayList<long[]>();
        try {
            Cursor cu = DayLog.db(c).rawQuery("SELECT ts, steps, substr(rec,109,1), hr FROM r18 WHERE ts >= ? ORDER BY ts", new String[] { String.valueOf(now - 8 * 86400L) });
            try { while (cu.moveToNext()) { byte[] lb = cu.getBlob(2); secs.add(new long[] { cu.getLong(0), cu.getLong(1), lb != null && lb.length == 1 && lb[0] == (byte) 0x80 ? 1 : 0, cu.getLong(3) }); } } finally { cu.close(); }
        } catch (Throwable ignored) { }
        Result r = steps(secs, now);
        List<TodayModel.NightStat> ns = new ArrayList<TodayModel.NightStat>(nights); Collections.sort(ns, new java.util.Comparator<TodayModel.NightStat>() { @Override public int compare(TodayModel.NightStat x, TodayModel.NightStat y) { return Long.compare(y.bed, x.bed); } });
        int cnt = 0;
        for (TodayModel.NightStat s : ns) {
            if (cnt++ >= 7) break;
            try {
                Cursor q = DayLog.db(c).rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] { String.valueOf(s.bed - 600L), String.valueOf(s.bed + 13 * 3600L) });
                List<byte[]> recs = new ArrayList<byte[]>(); try { while (q.moveToNext()) { byte[] b = q.getBlob(0); if (b != null) recs.add(b); } } finally { q.close(); }
                SleepNight.Night nt = SleepNight.analyse(recs); if (nt == null) continue; NightH h = new NightH(); h.bed = nt.bedTs;
                double[] f = hrv(recs, nt.bedTs, nt.bedTs + 3 * 3600L), l = hrv(recs, nt.endTs - 3 * 3600L, nt.endTs); h.rawFirst3 = f[0]; h.eqFirst3 = f[1]; h.eqLast3 = l[1]; r.nights.add(h);
            } catch (Throwable ignored) { }
        }
        return r;
    }
}
