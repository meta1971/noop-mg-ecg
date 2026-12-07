package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Night summary from the strap's per-second records (R18). Pure Java so it can be tested off the phone.
 * Only what was validated against a second strap is reported: the sleep window and sleep time from the band's own
 * state, restless spells, heart rate (overall and by hour), overnight RMSSD from the strap's R-R words, breathing rate
 * from the R-R tachogram (matched a WHOOP 5 at 9.4 per minute over one 3.5 h stretch), skin temperature, and the
 * byte-82 measurement windows. A night is flagged PARTIAL when the log starts or ends while the band is still in
 * sleep, because the totals then cover only the logged part. NO sleep stages: state UP means arm movement while
 * lying down (heart rate and posture stay as in sleep), not standing, and no staging method has been validated
 * here. RESEARCH ONLY.
 */
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) the p60 rule, POST HOC: Night.mark (the asleep mask per second), wake() (WASO wall clock, woke >= 5 min on 30-s epochs, as MG_sleep124
//   124.3 frame_numbers), applyStagerWake (asleep minus the stager's sure wake after first sleep), staged() (stages that add up to asleep), wakeLine(); describe() adds one line.
//   analyse()'s own numbers are unchanged (tstH / effPct are the frame's until applyStagerWake runs).
// FILE VERSION 0.105.1 (2 Dec 2026): the "up bridge": clusters(sleepTs, gaps), GapStates, gapsOf, upBridge. A later sleep block within 3 hours stays in the night when the strap kept its sleep session through the gap (state 3 or 2 in 80 % of the gap's records, state 0 in at most 10 %, records for half of the gap). analyse() is unchanged.
final class SleepNight {
    private SleepNight() {}

    static final class Night {
        long bedTs, firstSleepTs, endTs;
        double tibH, tstH, effPct, settleMin;
        final List<long[]> restless = new ArrayList<>();      // {startTs, seconds}
        double hrMean = Double.NaN, hrLow5 = Double.NaN, hrFirst30 = Double.NaN, hrLast30 = Double.NaN;
        long hrLow5Ts;
        double rmssd = Double.NaN;
        double rmssdAll = Double.NaN;      // 0.54.1: the same rule over every second (no gate); rmssd is the gated figure
        double rrKeptPct = Double.NaN;     // 0.54.1: gated intervals as a share of all intervals, percent
        double[] rmssdByHour = new double[0];
        double skinMedian = Double.NaN, skinMin = Double.NaN, skinMax = Double.NaN;
        int windows, validN, b82Median, b82Min;
        boolean partialStart, partialEnd;                     // log begins / ends while the band is still in sleep
        double coveragePct = 100.0;                           // records present over the seconds between bed and end
        double minStill, minWake, minUp;                      // minutes between bed and end in each non-SLEEP band state
        double[] hrByHour = new double[0];
        double hrFirst3 = Double.NaN, hrLast3 = Double.NaN, rmFirst3 = Double.NaN, rmLast3 = Double.NaN;   // 0.33.0: heart rate (bpm) and optical RMSSD (ms) over the first and last 3 hours in bed
        double brMedian = Double.NaN;                         // breaths per minute, median of the clear 5-minute windows
        int brWindows;
        double[] brByHour = new double[0];
        // 0.121.0 (SLP60, the p60 rule; POST HOC): the asleep mask of the night and what the stager's sure wake takes out of it (applyStagerWake).
        /** Per second from bedTs (index ts - bedTs; endTs - bedTs + 1 + TAIL_S long): M_NONE no record, M_AWAKE a record not asleep, M_ASLEEP asleep (band SLEEP + the 0.32.0
         *  credit), M_SURE_WAKE asleep by the frame but cleared as the stager's sure wake. The last TAIL_S seconds after endTs only say whether a record is there (frame_numbers' epochs). */
        byte[] mark = new byte[0];
        int asleepFrameS;                                     // the frame's asleep seconds (= tstH before applyStagerWake)
        double tstFrameH = Double.NaN, effFramePct = Double.NaN;
        /** Awake after first falling asleep: seconds of [firstSleepTs, endTs] not asleep, wall clock (a second with no record counts as awake), in minutes; the same over the
         *  second half [(firstSleepTs + endTs) / 2, endTs]. = MG_sleep124 frame_numbers' WASO. NaN without a mask. */
        double wasoMin = Double.NaN, waso2Min = Double.NaN;
        /** Woke for 5 minutes or more: runs of 10 or more 30-s epochs (from bedTs) not asleep between the epoch of firstSleepTs and that of endTs; an epoch is asleep when at least
         *  half of its records are (none: not asleep). = MG_sleep124 frame_numbers' aw5. -1 without a mask. */
        int woke5 = -1;
        double wasoFrameMin = Double.NaN; int woke5Frame = -1;  // the same by the frame alone
        double stagerWakeMin;                                 // frame asleep time the stager's sure wake took out, minutes (0 when not applied)
        boolean stagerApplied;                                // applyStagerWake ran with the stager's trees (else the frame's totals stand)
    }

    /** 0.121.0: mark codes (Night.mark). */
    static final byte M_NONE = 0, M_AWAKE = 1, M_ASLEEP = 2, M_SURE_WAKE = 3;
    /** 0.121.0: seconds kept after endTs in Night.mark (records there fill the last epoch's count, as MG_sleep124 frame_secs keeps final + 30 s). */
    static final int TAIL_S = 30;
    /** 0.121.0: 'woke' needs a run of this many 30-s epochs not asleep (5 minutes). */
    static final int WOKE_EPOCHS = 10;

    /** 0.44.0 nap rule (decode log 50.6 B). The 20 min threshold, the 10 min merge gap and the 30 min guard are GUESSES, to be tuned on his own daytime data. */
    static final long NAP_MIN_S = 1200L, NAP_MERGE_GAP_S = 600L, NAP_GUARD_S = 1800L;

    /**
     * Naps after the latest night: {startTs, endTs, sleepSeconds}. A nap is a stretch of the band's SLEEP state (gaps of up to 10 minutes merged) of at least 20 minutes
     * that starts more than 30 minutes after the night's end, has itself ended (its last SLEEP second is more than 10 minutes before the newest record: a sleep that is
     * still going on is not counted yet) and is not itself the size of a night (3 h span and 2 h asleep: that is the next night). Naps never enter the night's own numbers.
     * Input: timestamps of every record whose band state is SLEEP, sorted.
     * 0.105.1: nightEndTs must be the end of the night as clusters(sleepTs, gaps) joined it (a sleep block joined over an 'up' gap lies before that end, so it is never listed here).
     */
    static List<long[]> naps(long[] sleepTs, long nightEndTs, long newestTs) {
        List<long[]> out = new ArrayList<>();
        int i = 0;
        while (i < sleepTs.length) {
            int j = i;
            while (j + 1 < sleepTs.length && sleepTs[j + 1] - sleepTs[j] <= NAP_MERGE_GAP_S) j++;
            long s = sleepTs[i], e = sleepTs[j], asleep = j - i + 1;
            boolean nightSized = e - s >= 3 * 3600 && asleep >= 2 * 3600;
            if (s > nightEndTs + NAP_GUARD_S && e - s >= NAP_MIN_S && e < newestTs - NAP_MERGE_GAP_S && !nightSized) out.add(new long[] {s, e, asleep});
            i = j + 1;
        }
        return out;
    }

    /** 3 hours: the longest wake inside one night (the 0.44.0 value, unchanged; only 31-58 minute wakes have been seen in his logs). */
    static final long NIGHT_JOIN_S = 10800L;

    /** 0.71.1: the sleep each of two halves of a split night must hold (1 h 45 min, seconds of SLEEP state). A GUESS: the 19 Nov halves held 2 h 21 and 2 h 10; naps seen so far are 20-85 min. */
    static final long SPLIT_PIECE_MIN_S = 6300L;

    /** The size of a night: 3 h span and 2 h asleep. {startTs, endTs, sleepSeconds}. */
    static boolean nightSized(long[] c) { return c[1] - c[0] >= 3 * 3600 && c[2] >= 2 * 3600; }

    // ------------------------------------------------------------------ 0.105.1 (2 Dec 2026): the "up bridge"
    // The night of 1-2 Dec 2026: asleep 22:55-01:26, up 15 min, asleep 01:41-03:42, UP (state 3) 03:42-04:15 (a walk to the toilet, 44 steps), asleep 04:15-05:40. The gap of 33 minutes is over
    // the 30 minute guard and the last block (1 h 25) is not night-sized, so the night ended at 03:41 and the rest was shown as "Nap 1:25". The strap itself never left its sleep session: the
    // whole gap is state 3 (up), and over that 24 h log state 3 occurs only inside the night; awake outside the night is state 0. So the records INSIDE the gap decide: a later sleep block
    // joins the cluster before it when the gap is at most NIGHT_JOIN_S (3 h), the gap has records for at least half of its seconds, at least 80 % of them are in state 3 (up) or 2 (sleep), and
    // state 0 (awake) is at most 10 % of them. The older joins are unchanged, and a gap in state 0 (or one with no / too few records) is judged by them alone (123.3 test 7: 35 minutes
    // awake, then 1 hour of sleep = a nap). The three shares are GUESSES from this one night. The time awake is not credited as sleep: analyse() has its own rule for that (0.32.0).
    /** The band states of the records strictly between two times. */
    interface GapStates {
        /** {awake (0), still (1), sleep (2), up (3)}: the number of records with afterTs < ts < beforeTs in each band state; null when that is not known. */
        long[] counts(long afterTs, long beforeTs);
    }

    /** GapStates over records held in memory: ts sorted ascending, state[i] the band state (0-3) of the record at ts[i]. */
    static GapStates gapsOf(final long[] ts, final byte[] state) {
        final int n = Math.min(ts.length, state.length);
        final int[][] cum = new int[4][n + 1];
        for (int i = 0; i < n; i++) { for (int s = 0; s < 4; s++) cum[s][i + 1] = cum[s][i]; cum[state[i] & 3][i + 1]++; }
        return new GapStates() {
            private int firstAfter(long t) { int lo = 0, hi = n; while (lo < hi) { int m = (lo + hi) >>> 1; if (ts[m] <= t) lo = m + 1; else hi = m; } return lo; }      // first index with ts > t
            @Override public long[] counts(long afterTs, long beforeTs) {
                if (beforeTs <= afterTs) return new long[4];
                int a = firstAfter(afterTs), b = firstAfter(beforeTs - 1);
                if (b < a) b = a;
                return new long[] {cum[0][b] - cum[0][a], cum[1][b] - cum[1][a], cum[2][b] - cum[2][a], cum[3][b] - cum[3][a]};
            }
        };
    }

    /** GapStates of a list of R18 records sorted by time (one per second at most). */
    static GapStates gapsOf(List<byte[]> recs) {
        long[] ts = new long[recs.size()]; byte[] st = new byte[ts.length];
        for (int i = 0; i < ts.length; i++) { ts[i] = R18Codec.ts(recs.get(i)); st[i] = (byte) R18Codec.state(recs.get(i)); }
        return gapsOf(ts, st);
    }

    /** 0.105.1: true when the records between the last SLEEP second of one block (endTs) and the first of the next (startTs) show the strap still in its sleep session. Never throws. */
    static boolean upBridge(long endTs, long startTs, GapStates g) {
        if (g == null) return false;
        long gap = startTs - endTs - 1;                                    // the seconds strictly between the two
        if (gap <= 0 || startTs - endTs > NIGHT_JOIN_S) return false;
        long[] c;
        try { c = g.counts(endTs, startTs); } catch (Throwable t) { return false; }
        if (c == null || c.length < 4) return false;
        long n = c[0] + c[1] + c[2] + c[3];
        if (n <= 0 || 2 * n < gap) return false;                           // records for under half of the gap: not enough to say, the older rule stands
        return 5 * (c[2] + c[3]) >= 4 * n && 10 * c[0] <= n;               // 80 % or more up or sleep, 10 % or less awake
    }

    /** Clusters of sleep: {startTs, endTs, sleepSeconds}. Input: timestamps of every record whose band state is SLEEP, sorted. No knowledge of the gaps: the rules before 0.105.1 alone. */
    static List<long[]> clusters(long[] sleepTs) { return clusters(sleepTs, null); }

    /** 0.105.1: the same, with the band states inside the gaps (null = not known), so that getting up during the night does not end it (upBridge). */
    static List<long[]> clusters(long[] sleepTs, GapStates gaps) {
        List<long[]> blocks = new ArrayList<>();
        int i = 0;
        while (i < sleepTs.length) {
            int j = i;
            while (j + 1 < sleepTs.length && sleepTs[j + 1] - sleepTs[j] <= 600) j++;
            if (sleepTs[j] - sleepTs[i] >= 600) blocks.add(new long[] {sleepTs[i], sleepTs[j], j - i + 1});
            i = j + 1;
        }
        List<long[]> out = new ArrayList<>();
        long[] cur = null;
        for (long[] b : blocks) {
            // 0.44.0: a later block joins the night when it is within 30 minutes of it, or within 3 hours and itself the size of a night (a second sleep after a long wake).
            // A shorter block more than 30 minutes after the night is a nap (SleepNight.naps), not part of the night: before 0.44.0 it was merged and inflated the time in bed.
            boolean bigBlock = nightSized(b);
            // 0.105.1: or within 3 hours when the strap stayed in its sleep session through the gap (upBridge).
            if (cur != null && (b[0] - cur[1] <= (bigBlock ? NIGHT_JOIN_S : NAP_GUARD_S) || upBridge(cur[1], b[0], gaps))) { cur[1] = b[1]; cur[2] += b[2]; }
            else { if (cur != null) out.add(cur); cur = new long[] {b[0], b[1], b[2]}; }
        }
        if (cur != null) out.add(cur);
        // 0.54.2: the size test above looks at one block at a time, so a night broken by a wake of 30 to 60 minutes was split in two whenever the sleep after the wake came in
        // pieces or was shorter than 3 hours (14 Nov 2026: 23:06-03:08, up 58 min with 455 steps, 04:07-06:54 and 07:22-07:46 = two logged nights with 62 min of the same time in bed).
        // Now the later cluster as a whole is measured: when it is night-sized itself, and the cluster before it is too, and the gap is within 3 hours, they are one night.
        // A shorter later sleep (a nap) is still not merged (decode log 123.3 test 7: 35 min wake, then only 1 h of sleep = a nap).
        // 0.71.1: the same test missed a night broken by a long wake into two halves that were EACH short of 3 h in bed but each long on sleep (19 Nov 2026: asleep 23:08-01:43 = 2 h 21 in a
        // 2 h 35 span, up 90 min, asleep 03:13-05:38 = 2 h 10 in a 2 h 25 span: neither half is night-sized, so the whole night was dropped, Rest and the Today header kept showing the night
        // before, and every sleep block since was counted as a nap). Two clusters that are NEITHER night-sized join when the gap is at most 3 h and each holds at least SPLIT_PIECE_MIN_S of
        // sleep (a nap is shorter: 123.3 test 7, X15 2c, 2e, 2f stand because there the first part is night-sized and only a night-sized later part joins it).
        List<long[]> joined = new ArrayList<>();
        for (long[] c : out) {
            long[] p = joined.isEmpty() ? null : joined.get(joined.size() - 1);
            boolean twoNights = p != null && nightSized(p) && nightSized(c);
            boolean twoHalves = p != null && !nightSized(p) && !nightSized(c) && p[2] >= SPLIT_PIECE_MIN_S && c[2] >= SPLIT_PIECE_MIN_S && nightSized(new long[] {p[0], c[1], p[2] + c[2]});
            if (p != null && (twoNights || twoHalves) && c[0] - p[1] <= NIGHT_JOIN_S) { p[1] = c[1]; p[2] += c[2]; }
            else joined.add(c);
        }
        List<long[]> keep = new ArrayList<>();
        for (long[] c : joined) if (nightSized(c)) keep.add(c);
        return keep;
    }

    private static double median(double[] v, int from, int to) {
        double[] a = Arrays.copyOfRange(v, from, to);
        Arrays.sort(a);
        int m = a.length / 2;
        return a.length % 2 == 1 ? a[m] : (a[m - 1] + a[m]) / 2.0;
    }

    private static double meanHr(List<byte[]> recs, long[] ts, int bed, int end, long from, long to) {
        double sum = 0; int c = 0; for (int q = bed; q <= end; q++) { if (ts[q] < from || ts[q] >= to) continue; int h = R18Codec.hr(recs.get(q)); if (h > 30 && h < 200) { sum += h; c++; } }
        return c >= 600 ? sum / c : Double.NaN;
    }

    /** Median optical RMSSD (ms) of the still 5-minute windows in [from, to), from the watch's window rule; NaN with fewer than 3 windows. */
    private static double windowRmssd(List<byte[]> recs, long[] ts, int bed, int end, long from, long to) {
        List<byte[]> sub = new ArrayList<>(); for (int q = bed; q <= end; q++) if (ts[q] >= from && ts[q] < to) sub.add(recs.get(q));
        List<IrregularWatch.Win> w = IrregularWatch.windows(sub); List<Double> v = new ArrayList<>();
        for (IrregularWatch.Win x : w) if (x.rest && x.hr > 0) v.add(x.nr * 60000.0 / x.hr);
        if (v.size() < 3) return Double.NaN; Collections.sort(v); int m = v.size(); return m % 2 == 1 ? v.get(m / 2) : 0.5 * (v.get(m / 2 - 1) + v.get(m / 2));
    }

    /** Records must be sorted by time and cover the night with a little margin either side. */
    static Night analyse(List<byte[]> recs) { return analyse(recs, 0L, 0L); }

    /** logStartTs / logEndTs: first and last record time in the whole log (0 = unknown, no partial-night check). */
    static Night analyse(List<byte[]> recs, long logStartTs, long logEndTs) {
        int n = recs.size();
        if (n < 3600) return null;
        long[] ts = new long[n];
        int[] st = new int[n];
        for (int i = 0; i < n; i++) { ts[i] = R18Codec.ts(recs.get(i)); st[i] = R18Codec.state(recs.get(i)); }
        // contiguous SLEEP runs of 10 minutes or more
        int first = -1, last = -1;
        int i = 0;
        while (i < n) {
            if (st[i] == 2) {
                int j = i;
                while (j + 1 < n && st[j + 1] == 2 && ts[j + 1] - ts[j] <= 2) j++;
                if (j - i + 1 >= 600) { if (first < 0) first = i; last = j; }
                i = j + 1;
            } else i++;
        }
        if (first < 0) return null;
        int bed = first;
        while (bed > 0 && (st[bed - 1] == 1 || st[bed - 1] == 2) && ts[bed] - ts[bed - 1] <= 2) bed--;
        int end = last;
        Night nt = new Night();
        nt.bedTs = ts[bed]; nt.firstSleepTs = ts[first]; nt.endTs = ts[end];
        int len = end - bed + 1;
        nt.tibH = (ts[end] - ts[bed] + 1) / 3600.0;
        int asleep = 0;
        for (int k = bed; k <= end; k++) if (st[k] == 2) asleep++;
        // 0.32.0: the band's SLEEP state alone undercounts (on 1 Nov it gave 7.25 h of a 9.11 h night although the only real wake was about 30 minutes at 02:30). A stretch of STILL or UP seconds
        // between the first and the last SLEEP second counts as sleep when it is at most 30 minutes long, the wrist is quiet (5 % or less of its seconds moving) and its heart rate is within 6 bpm of
        // the night's SLEEP median. Settling before the first SLEEP second and the last minutes are never credited.
        double[] sh = new double[asleep]; int sc = 0;
        for (int k = bed; k <= end && sc < sh.length; k++) if (st[k] == 2) { int h0 = R18Codec.hr(recs.get(k)); if (h0 > 0) sh[sc++] = h0; }
        // 0.121.0: the asleep mask, per second from bed (SLEEP records now, credited runs below), plus TAIL_S seconds after the end (records there: present, not asleep)
        int span = (int) Math.min(Integer.MAX_VALUE - TAIL_S, ts[end] - ts[bed] + 1);
        byte[] mk = new byte[span + TAIL_S];
        for (int q = bed; q < n && ts[q] - ts[bed] < mk.length; q++) { int o = (int) (ts[q] - ts[bed]); if (o >= 0 && mk[o] == M_NONE) mk[o] = q <= end && st[q] == 2 ? M_ASLEEP : M_AWAKE; }
        if (sc >= 600) {
            double hrSleep = median(sh, 0, sc); int credit = 0;
            int k2 = first;
            while (k2 <= last) {
                if (st[k2] != 2) {
                    int j = k2; while (j + 1 <= last && st[j + 1] != 2) j++;
                    int rl = j - k2 + 1;
                    if (rl <= 1800 && ts[j] - ts[k2] <= 1800) {
                        int mv = 0, nh = 0; double[] hh = new double[rl];
                        for (int q = k2; q <= j; q++) { if (R18Codec.u8(recs.get(q), 63) > 0) mv++; int h1 = R18Codec.hr(recs.get(q)); if (h1 > 0) hh[nh++] = h1; }
                        if (nh >= rl / 2 && mv <= 0.05 * rl && median(hh, 0, nh) <= hrSleep + 6.0) { credit += rl; for (int q = k2; q <= j; q++) mk[(int) (ts[q] - ts[bed])] = M_ASLEEP; }      // 0.121.0: in the mask too
                    }
                    k2 = j + 1;
                } else k2++;
            }
            asleep += credit;
        }
        nt.tstH = asleep / 3600.0;
        nt.effPct = 100.0 * nt.tstH / nt.tibH;
        nt.mark = mk; nt.asleepFrameS = asleep; nt.tstFrameH = nt.tstH; nt.effFramePct = nt.effPct;      // 0.121.0
        wake(nt); nt.wasoFrameMin = nt.wasoMin; nt.woke5Frame = nt.woke5;
        nt.settleMin = (ts[first] - ts[bed]) / 60.0;
        nt.partialStart = logStartTs > 0 && bed == 0 && ts[0] <= logStartTs + 120 && (st[0] == 1 || st[0] == 2);
        nt.partialEnd = logEndTs > 0 && end == n - 1 && ts[n - 1] >= logEndTs - 120;
        nt.coveragePct = Math.min(100.0, 100.0 * len / (double) (ts[end] - ts[bed] + 1));
        int cStill = 0, cWake = 0, cUp = 0;
        for (int q = bed; q <= end; q++) { if (st[q] == 1) cStill++; else if (st[q] == 0) cWake++; else if (st[q] == 3) cUp++; }
        nt.minStill = cStill / 60.0; nt.minWake = cWake / 60.0; nt.minUp = cUp / 60.0;
        // restless spells: 2 minutes or more outside SLEEP that include WAKE or UP
        int k = bed;
        while (k <= end) {
            if (st[k] != 2) {
                int j = k; boolean act = false;
                while (j + 1 <= end && st[j + 1] != 2) j++;
                for (int q = k; q <= j; q++) if (st[q] == 0 || st[q] == 3) { act = true; break; }
                if (j - k + 1 >= 120 && act) nt.restless.add(new long[] {ts[k], j - k + 1});
                k = j + 1;
            } else k++;
        }
        // heart rate
        List<Double> hv = new ArrayList<>(); List<Long> ht = new ArrayList<>();
        for (int q = bed; q <= end; q++) { int h = R18Codec.hr(recs.get(q)); if (h > 0) { hv.add((double) h); ht.add(ts[q]); } }
        if (hv.size() > 2400) {
            double[] h = new double[hv.size()];
            double sum = 0;
            for (int q = 0; q < h.length; q++) { h[q] = hv.get(q); sum += h[q]; }
            nt.hrMean = sum / h.length;
            double best = 1e9; int bi = 1800;
            for (int q = 1800; q + 300 <= h.length; q += 60) { double m = median(h, q, q + 300); if (m < best) { best = m; bi = q; } }
            nt.hrLow5 = best; nt.hrLow5Ts = ht.get(bi);
            nt.hrFirst30 = median(h, 0, 1800); nt.hrLast30 = median(h, h.length - 1800, h.length);
        }
        // heart rate by hour (median per clock hour counted from bed)
        int hrHours = (int) nt.tibH + 1;
        nt.hrByHour = new double[hrHours];
        for (int hh = 0; hh < hrHours; hh++) {
            long a = ts[bed] + hh * 3600L, b = a + 3600;
            List<Double> in = new ArrayList<>();
            for (int q = 0; q < ht.size(); q++) { long t = ht.get(q); if (t >= a && t < b) in.add(hv.get(q)); }
            if (in.size() > 600) { double[] w = new double[in.size()]; for (int q = 0; q < w.length; q++) w[q] = in.get(q); nt.hrByHour[hh] = median(w, 0, w.length); }
            else nt.hrByHour[hh] = Double.NaN;
        }
        // R-R words -> RMSSD overall and by hour
        List<double[]> rr = rrWords(recs, ts, bed, end, false);      // every interval (the breathing estimate keeps using these)
        List<double[]> rrG = rrWords(recs, ts, bed, end, true);      // 0.54.1: only seconds the strap does not mark as degraded or pulse-lock-lost (the RMSSD uses these)
        nt.rmssd = rmssd(rrG, 0, rrG.size(), 100);
        nt.rmssdAll = rmssd(rr, 0, rr.size(), 100);
        nt.rrKeptPct = rr.isEmpty() ? Double.NaN : 100.0 * rrG.size() / rr.size();
        int hours = (int) nt.tibH + 1;
        nt.rmssdByHour = new double[hours];
        for (int hh = 0; hh < hours; hh++) {
            long a = ts[bed] + hh * 3600L, b = a + 3600;
            int lo = -1, hi = -1;
            for (int q = 0; q < rrG.size(); q++) { double t = rrG.get(q)[0]; if (t >= a && t < b) { if (lo < 0) lo = q; hi = q + 1; } }
            nt.rmssdByHour[hh] = (lo >= 0 && hi - lo > 200) ? rmssd(rrG, lo, hi, 100) : Double.NaN;
        }
        // breathing rate from the R-R tachogram
        List<double[]> clear = breathing(rr, ts[bed], ts[end] + 1);
        nt.brWindows = clear.size();
        if (clear.size() >= 3) {
            double[] bv = new double[clear.size()];
            for (int q = 0; q < bv.length; q++) bv[q] = clear.get(q)[1];
            nt.brMedian = median(bv, 0, bv.length);
        }
        nt.brByHour = new double[hours];
        for (int hh = 0; hh < hours; hh++) {
            long a = ts[bed] + hh * 3600L, b = a + 3600;
            List<Double> in = new ArrayList<>();
            for (double[] w : clear) if (w[0] >= a && w[0] < b) in.add(w[1]);
            if (in.size() >= 2) { double[] w = new double[in.size()]; for (int q = 0; q < w.length; q++) w[q] = in.get(q); nt.brByHour[hh] = median(w, 0, w.length); }
            else nt.brByHour[hh] = Double.NaN;
        }
        // skin temperature after the first 45 minutes
        if (len > 2800) {
            double[] sk = new double[len - 2700];
            double mn = 1e9, mx = -1e9;
            for (int q = 0; q < len; q++) { double s = R18Codec.skinC(recs.get(bed + q)); mn = Math.min(mn, s); mx = Math.max(mx, s); if (q >= 2700) sk[q - 2700] = s; }
            nt.skinMedian = median(sk, 0, sk.length); nt.skinMin = mn; nt.skinMax = mx;
        }
        // byte-82 windows
        List<Integer> vals = new ArrayList<>();
        int prev = 0, wins = 0;
        for (int q = bed; q <= end; q++) {
            byte[] f = recs.get(q);
            boolean w = R18Codec.spo2Window(f);
            if (w && (prev == 0)) wins++;
            prev = w ? 1 : 0;
            if (w) { int v = R18Codec.u8(f, 82); if (v >= 70 && v <= 100) vals.add(v); }
        }
        nt.windows = wins; nt.validN = vals.size();
        if (!vals.isEmpty()) {
            double[] v = new double[vals.size()]; int mn = 1000;
            for (int q = 0; q < v.length; q++) { v[q] = vals.get(q); mn = Math.min(mn, vals.get(q)); }
            nt.b82Median = (int) Math.round(median(v, 0, v.length)); nt.b82Min = mn;
        }
        try {                                                                // 0.33.0: first and last 3 hours of the night
            long b3 = nt.bedTs + 3 * 3600L, e3 = nt.endTs - 3 * 3600L;
            nt.hrFirst3 = meanHr(recs, ts, bed, end, nt.bedTs, b3); nt.hrLast3 = meanHr(recs, ts, bed, end, e3, nt.endTs + 1);
            nt.rmFirst3 = windowRmssd(recs, ts, bed, end, nt.bedTs, b3); nt.rmLast3 = windowRmssd(recs, ts, bed, end, e3, nt.endTs + 1);
        } catch (Throwable ignored) { }
        return nt;
    }

    // ------------------------------------------------------------------ 0.121.0 (SLP60): the p60 rule, POST HOC
    // SLW (7 Dec 2026) chose it AFTER seeing the pre-listed rules fail: asleep = the frame's asleep seconds (band SLEEP + the 0.32.0 credit) minus the seconds after first sleep that
    // sleep stager V3 (E0, with its trees) labels WAKE with confidence >= SleepStagerV3.SURE (0.6, solid on the ring). Bench, 72 nights against the frame: TST MAE +1.1 [-0.7, +2.8] min,
    // WASO MAE -1.7 [-3.3, -0.1] min. Definitions = MG_sleep124 124.3 (S124_3) e0_wake / frame_numbers, so the phone script and the app give the same numbers.

    /** WASO (wall clock), its second half, and woke >= 5 min (30-s epochs from bedTs) from the night's mask, as MG_sleep124 frame_numbers counts them. */
    static void wake(Night n) {
        if (n == null || n.mark.length == 0 || n.firstSleepTs < n.bedTs || n.endTs < n.firstSleepTs) return;
        byte[] m = n.mark;
        int o0 = (int) (n.firstSleepTs - n.bedTs), o1 = (int) (n.endTs - n.bedTs), om = (int) ((n.firstSleepTs + n.endTs) / 2 - n.bedTs);
        int asl = 0, asl2 = 0;
        for (int o = o0; o <= o1; o++) if (m[o] == M_ASLEEP) { asl++; if (o >= om) asl2++; }
        n.wasoMin = ((o1 - o0 + 1) - asl) / 60.0;
        n.waso2Min = ((o1 - om + 1) - asl2) / 60.0;
        int run = 0, woke = 0;
        for (int e = o0 / 30; e <= o1 / 30; e++) {
            int c = 0, s = 0;
            for (int o = 30 * e; o < 30 * e + 30 && o < m.length; o++) { if (m[o] == M_NONE) continue; c++; if (m[o] == M_ASLEEP && o >= o0 && o <= o1) s++; }
            if (c > 0 && 2 * s >= c) { if (run >= WOKE_EPOCHS) woke++; run = 0; } else run++;
        }
        if (run >= WOKE_EPOCHS) woke++;
        n.woke5 = woke;
    }

    /** True when r is sleep stager V3 WITH its trees (calibrated confidence) run on this night's own window [bedTs, endTs). */
    static boolean stagerUsable(Night n, SleepStagerV3.Result r) {
        if (n == null || r == null || !r.withTrees || r.label.length == 0 || r.conf.length != r.label.length) return false;
        return r.firstEpoch >= n.bedTs && r.firstEpoch < n.bedTs + SleepStagerV3.EPOCH && r.firstEpoch + (long) SleepStagerV3.EPOCH * r.label.length >= n.endTs;
    }

    /** The stager's epoch of second t (SleepStagerV3.stage: the first epoch from the window's start, the last to its end). */
    static int stagerEpoch(SleepStagerV3.Result r, long t) {
        if (t < r.firstEpoch) return 0;
        return (int) Math.min(r.label.length - 1, (t - r.firstEpoch) / SleepStagerV3.EPOCH);
    }

    /**
     * 0.121.0: the p60 rule on one night. Clears, in [firstSleepTs, endTs) (the stager's window ends at endTs), every asleep second whose stager epoch is WAKE at
     * SleepStagerV3.SURE or more, then sets tstH, effPct, wasoMin, waso2Min, woke5 and stagerWakeMin. Without the trees, or with a result of another window, the frame's
     * totals stand (0.120.0's fallback). Idempotent: every call starts again from the frame. Returns the seconds taken out.
     */
    static int applyStagerWake(Night n, SleepStagerV3.Result r) {
        if (n == null || n.mark.length == 0) return 0;
        byte[] m = n.mark;
        for (int i = 0; i < m.length; i++) if (m[i] == M_SURE_WAKE) m[i] = M_ASLEEP;
        n.tstH = n.tstFrameH; n.effPct = n.effFramePct; n.stagerWakeMin = 0; n.stagerApplied = false;
        int moved = 0;
        if (stagerUsable(n, r)) {
            int o0 = (int) (n.firstSleepTs - n.bedTs), o1 = (int) (n.endTs - 1 - n.bedTs);
            for (int o = Math.max(0, o0); o <= o1; o++) {
                if (m[o] != M_ASLEEP) continue;
                int k = stagerEpoch(r, n.bedTs + o);
                if (r.label[k] == SleepStagerV3.WAKE && r.conf[k] >= SleepStagerV3.SURE) { m[o] = M_SURE_WAKE; moved++; }
            }
            n.tstH = (n.asleepFrameS - moved) / 3600.0; n.effPct = 100.0 * n.tstH / n.tibH; n.stagerWakeMin = moved / 60.0; n.stagerApplied = true;
        }
        wake(n);
        return moved;
    }

    /** 0.121.0: the night's stages under the p60 rule. r = a NEW SleepStagerV3.Result (the cached one is never changed) whose segs / blocks / stageSecs tile [bedTs, endTs]:
     *  an asleep second takes its stager epoch's stage (WAKE there, i.e. hatched wake, counts as LIGHT), every other second is WAKE; so light + deep + REM = the asleep
     *  seconds exactly and awake = in bed - asleep. A second is drawn plain only where its shown stage is the stager's own label at 60 % or more (conf = that label's
     *  confidence; 0, hatched, where the shown stage is not the label). binStage / binSure: per 5 minutes from bedTs, the commonest stage and whether its mean
     *  confidence is 60 % or more. */
    static final class Staged {
        SleepStagerV3.Result r; long[] secs = new long[4]; int[] binStage; boolean[] binSure;
    }

    /** null unless applyStagerWake has run with v on this night (stagerApplied). */
    static Staged staged(Night n, SleepStagerV3.Result v) {
        if (n == null || !n.stagerApplied || !stagerUsable(n, v)) return null;
        int span = (int) (n.endTs - n.bedTs + 1);
        if (span <= 0 || n.mark.length < span) return null;
        byte[] stg = new byte[span]; float[] cf = new float[span];
        for (int o = 0; o < span; o++) {
            int k = stagerEpoch(v, n.bedTs + o), lab = v.label[k];
            int s = n.mark[o] == M_ASLEEP ? (lab == SleepStagerV3.WAKE ? SleepStagerV3.LIGHT : lab) : SleepStagerV3.WAKE;
            stg[o] = (byte) s; cf[o] = s == lab ? (float) v.conf[k] : 0f;
        }
        Staged S = new Staged();
        SleepStagerV3.Result r = new SleepStagerV3.Result();
        r.firstEpoch = v.firstEpoch; r.label = v.label; r.post = v.post; r.conf = v.conf; r.cycle = v.cycle; r.withTrees = v.withTrees;
        r.epH = v.epH; r.epR = v.epR; r.epM = v.epM; r.epochs = v.epochs; r.sources = v.sources; r.remLatencyMin = v.remLatencyMin; r.remPeriods = v.remPeriods;
        r.remFirstQuarterPct = v.remFirstQuarterPct; r.flags = new ArrayList<String>(v.flags);
        int a = 0;
        while (a < span) {                                                       // segs: runs of one stage; blocks: cut again where the 60 % line is crossed
            int b = a; double cs = 0;
            while (b < span && stg[b] == stg[a]) { cs += cf[b]; b++; }
            r.segs.add(new SleepStagerV3.Seg(n.bedTs + a, n.bedTs + b, stg[a], (float) (cs / (b - a))));
            r.stageSecs[stg[a]] += b - a;
            int p = a;
            while (p < b) {
                boolean sure = cf[p] >= SleepStagerV3.SURE; int q = p; double cq = 0;
                while (q < b && (cf[q] >= SleepStagerV3.SURE) == sure) { cq += cf[q]; q++; }
                r.blocks.add(new SleepStagerV3.Seg(n.bedTs + p, n.bedTs + q, stg[a], (float) (cq / (q - p))));
                p = q;
            }
            a = b;
        }
        long sleep = r.stageSecs[SleepStagerV3.LIGHT] + r.stageSecs[SleepStagerV3.DEEP] + r.stageSecs[SleepStagerV3.REM], all = sleep + r.stageSecs[SleepStagerV3.WAKE];
        if (all > 0) r.pctOfSleep[SleepStagerV3.WAKE] = 100.0 * r.stageSecs[SleepStagerV3.WAKE] / all;
        for (int s = 1; s < 4; s++) r.pctOfSleep[s] = sleep > 0 ? 100.0 * r.stageSecs[s] / sleep : Double.NaN;
        System.arraycopy(r.stageSecs, 0, S.secs, 0, 4);
        int bins = (int) ((n.endTs - n.bedTs + 299) / 300);
        S.binStage = new int[bins]; S.binSure = new boolean[bins];
        int[][] cnt = new int[bins][4]; double[][] csum = new double[bins][4];
        for (int o = 0; o < span; o++) { int bi = Math.min(bins - 1, o / 300); cnt[bi][stg[o]]++; csum[bi][stg[o]] += cf[o]; }
        for (int i = 0; i < bins; i++) {
            int best = -1, bc = 0;
            for (int k = 0; k < 4; k++) if (cnt[i][k] > bc) { bc = cnt[i][k]; best = k; }
            S.binStage[i] = best;
            S.binSure[i] = best >= 0 && csum[i][best] / cnt[i][best] >= SleepStagerV3.SURE;
        }
        S.r = r;
        return S;
    }

    /** "7 h 20" (MG_sleep124 hmin). */
    static String hmin(double minutes) { long m = Math.round(minutes); return (m / 60) + " h " + String.format(java.util.Locale.UK, "%02d", m % 60); }

    /** 0.121.0: 'Asleep 7 h 20 · awake 25 min after you first fell asleep · woke twice for 5 minutes or more.' (just 'Asleep 7 h 20.' without a mask). */
    static String wakeLine(Night n) {
        if (n == null) return "";
        StringBuilder b = new StringBuilder("Asleep ").append(hmin(n.tstH * 60.0));
        if (!Double.isNaN(n.wasoMin) && n.woke5 >= 0) {
            long w = Math.round(n.wasoMin);
            b.append(" · awake ").append(w < 60 ? w + " min" : hmin(w)).append(" after you first fell asleep · ").append(wokeWords(n.woke5));
        }
        return b.append('.').toString();
    }

    /** 'did not wake for 5 minutes or more' / 'woke once ...' / 'woke twice ...' / 'woke 3 times ...'. */
    static String wokeWords(int k) {
        return (k <= 0 ? "did not wake" : k == 1 ? "woke once" : k == 2 ? "woke twice" : "woke " + k + " times") + " for 5 minutes or more";
    }

    /**
     * Breathing rate from the R-R tachogram. Walks 5-minute windows from t0 to t1; a window needs at least 144 beats and no
     * gap over 8 s. The R-R series is resampled to 4 Hz, de-trended, and a Welch spectrum (512-sample Hann segments, half
     * overlap) is searched between 0.12 and 0.40 Hz. A window counts only when its peak is more than 4 times the median of
     * that band. Returns {windowStartTs, breathsPerMinute, peakRatio} for the clear windows.
     */
    static List<double[]> breathing(List<double[]> rr, long t0, long t1) {
        List<double[]> out = new ArrayList<>();
        final int win = 300, fs = 4, seg = 512, kLo = 16, kHi = 51;
        final double[] cosT = new double[seg], sinT = new double[seg];
        for (int k = 0; k < seg; k++) { cosT[k] = Math.cos(2 * Math.PI * k / seg); sinT[k] = Math.sin(2 * Math.PI * k / seg); }
        int lo = 0;
        for (long s = t0; s + win <= t1; s += win) {
            while (lo < rr.size() && rr.get(lo)[0] < s) lo++;
            int hi = lo;
            while (hi < rr.size() && rr.get(hi)[0] < s + win) hi++;
            int cnt = hi - lo;
            if (cnt < 144) continue;
            double maxGap = 0;
            for (int q = lo + 1; q < hi; q++) maxGap = Math.max(maxGap, rr.get(q)[0] - rr.get(q - 1)[0]);
            if (maxGap > 8.0) continue;
            int m = win * fs;
            double[] y = new double[m];
            int p = lo;
            for (int k = 0; k < m; k++) {
                double tt = s + k / (double) fs;
                while (p + 1 < hi && rr.get(p + 1)[0] <= tt) p++;
                double v;
                if (tt <= rr.get(lo)[0]) v = rr.get(lo)[1];
                else if (tt >= rr.get(hi - 1)[0]) v = rr.get(hi - 1)[1];
                else {
                    double[] a = rr.get(p), b = rr.get(p + 1);
                    v = a[1] + (b[1] - a[1]) * (tt - a[0]) / (b[0] - a[0]);
                }
                y[k] = v;
            }
            // linear de-trend
            double sx = 0, sy = 0, sxx = 0, sxy = 0;
            for (int k = 0; k < m; k++) { sx += k; sy += y[k]; sxx += (double) k * k; sxy += k * y[k]; }
            double den = m * sxx - sx * sx, slope = (m * sxy - sx * sy) / den, icpt = (sy - slope * sx) / m;
            for (int k = 0; k < m; k++) y[k] -= icpt + slope * k;
            int nseg = (m - seg) / 256 + 1;
            double[] pw = new double[kHi - kLo + 1];
            for (int g = 0; g < nseg; g++) {
                int off = g * 256;
                double mean = 0;
                for (int k = 0; k < seg; k++) mean += y[off + k];
                mean /= seg;
                double[] z = new double[seg];
                for (int k = 0; k < seg; k++) z[k] = (y[off + k] - mean) * (0.5 - 0.5 * Math.cos(2 * Math.PI * k / seg));
                for (int bin = kLo; bin <= kHi; bin++) {
                    double re = 0, im = 0;
                    for (int k = 0; k < seg; k++) { int ph = (bin * k) % seg; re += z[k] * cosT[ph]; im -= z[k] * sinT[ph]; }
                    pw[bin - kLo] += (re * re + im * im) / nseg;
                }
            }
            int best = 0;
            for (int q = 1; q < pw.length; q++) if (pw[q] > pw[best]) best = q;
            double med = median(pw, 0, pw.length);
            double ratio = pw[best] / med;
            if (ratio > 4.0) out.add(new double[] {s, (kLo + best) * (double) fs / seg * 60.0, ratio});
        }
        return out;
    }

    private static String f0(double v) { return Double.isNaN(v) ? "n/a" : String.format(java.util.Locale.US, "%.0f", v); }
    private static String f1(double v) { return Double.isNaN(v) ? "n/a" : String.format(java.util.Locale.US, "%.1f", v); }

    /** Values by hour, without a trailing part-hour that had too little data to report. */
    private static int shown(double[] v) {
        int k = v.length;
        while (k > 0 && Double.isNaN(v[k - 1])) k--;
        return k;
    }

    /** The text block for one night, exactly as the SLEEP REPORT screen shows it. */
    static String describe(Night n, java.text.SimpleDateFormat day, java.text.SimpleDateFormat hm) {
        StringBuilder s = new StringBuilder();
        s.append(day.format(new java.util.Date(n.bedTs * 1000L))).append(" to ").append(hm.format(new java.util.Date(n.endTs * 1000L))).append('\n');
        if (n.partialStart)
            s.append("  PARTIAL NIGHT: the log starts at ").append(hm.format(new java.util.Date(n.bedTs * 1000L)))
                    .append(" with the band already asleep, so the earlier part of this night is not in the log. The figures below cover only the logged part.\n");
        if (n.partialEnd)
            s.append("  PARTIAL NIGHT: the log ends at ").append(hm.format(new java.util.Date(n.endTs * 1000L)))
                    .append(" with the band still asleep. Pull the strap's history again to complete it.\n");
        if (n.coveragePct < 98.0)
            s.append(String.format(java.util.Locale.US, "  records present: %.0f%% of the seconds (the log has gaps)\n", n.coveragePct));
        s.append(String.format(java.util.Locale.US, "  %s %.1f h, asleep %.1f h (%.0f%%), %s\n",
                n.partialStart ? "logged" : "in bed", n.tibH, n.tstH, n.effPct,
                n.partialStart ? "settle-in not known" : String.format(java.util.Locale.US, "settled in %.0f min", n.settleMin)));
        s.append(String.format(java.util.Locale.US, "  not asleep while in bed: still %.0f min, awake %.0f min, arm movement %.0f min\n", n.minStill, n.minWake, n.minUp));
        if (!Double.isNaN(n.wasoMin)) s.append(String.format(java.util.Locale.US, "  after first sleep: awake %.0f min, %s%s\n", n.wasoMin, wokeWords(n.woke5),      // 0.121.0 (review: 'woke once', not 'woke 1 times'; 'confidence', not 'sure')
                n.stagerApplied ? String.format(java.util.Locale.US, "; V3 wake at 60 %% confidence or more took %.0f min off asleep (frame alone: %.1f h, awake %.0f min)", n.stagerWakeMin, n.tstFrameH, n.wasoFrameMin) : ""));
        s.append("  restless: ");
        if (n.restless.isEmpty()) s.append("none");
        for (long[] x : n.restless) s.append(hm.format(new java.util.Date(x[0] * 1000L))).append(' ').append(x[1] / 60).append(" min  ");
        s.append('\n');
        s.append("  heart rate: mean ").append(f0(n.hrMean)).append(", lowest 5 min ").append(f0(n.hrLow5));
        if (n.hrLow5Ts > 0) s.append(" at ").append(hm.format(new java.util.Date(n.hrLow5Ts * 1000L)));
        s.append(", first 30 min ").append(f0(n.hrFirst30)).append(", last 30 min ").append(f0(n.hrLast30)).append('\n');
        s.append("  heart rate by hour");
        for (int q = 0; q < shown(n.hrByHour); q++) s.append(' ').append(f0(n.hrByHour[q]));
        s.append('\n');
        s.append("  breathing ").append(f1(n.brMedian)).append(" per min (").append(n.brWindows).append(" clear 5-min windows); by hour");
        for (int q = 0; q < shown(n.brByHour); q++) s.append(' ').append(f0(n.brByHour[q]));
        s.append('\n');
        s.append("  RMSSD ").append(f1(n.rmssd)).append(" ms; by hour");
        for (int q = 0; q < shown(n.rmssdByHour); q++) s.append(' ').append(f0(n.rmssdByHour[q]));
        s.append('\n');
        s.append("  skin ").append(String.format(java.util.Locale.US, "%.2f", n.skinMedian)).append(" C after warm-up (").append(f1(n.skinMin)).append("-").append(f1(n.skinMax)).append(")\n");
        s.append("  byte 82: ").append(n.windows).append(" windows, ").append(n.validN).append(" valid values, median ").append(n.b82Median).append(", lowest ").append(n.b82Min).append("\n\n");
        return s.toString();
    }

    /** One night as per-minute series for the chart, from bed minus 20 minutes to the end plus 20 minutes. */
    static final class Series {
        long t0;                       // epoch seconds of minute 0
        int n;                         // number of minutes
        float[] hr, rmssd, br, skin;   // NaN where there is no value (rmssd and br hold the 5-minute window value in each of its minutes)
        byte[] state;                  // -1 no data, else 0 WAKE, 1 STILL, 2 SLEEP, 3 UP (arm movement)
        Night night;
        int index, count;              // this night's place among all nights found (0 = oldest)
        String title = "", report = "";
    }

    /** Builds the chart series for a night analysed from the same records. Returns null when there is nothing to draw. */
    static Series series(List<byte[]> recs, Night nt) {
        if (recs == null || recs.isEmpty() || nt == null) return null;
        long t0 = (nt.bedTs - 1200L) / 60L * 60L, t1 = nt.endTs + 1200L;
        int n = (int) ((t1 - t0) / 60L) + 1;
        if (n < 30 || n > 1800) return null;
        Series se = new Series();
        se.t0 = t0; se.n = n; se.night = nt;
        se.hr = new float[n]; se.rmssd = new float[n]; se.br = new float[n]; se.skin = new float[n]; se.state = new byte[n];
        float[][] hv = new float[n][60], kv = new float[n][60];
        int[] hc = new int[n], kc = new int[n];
        int[][] sc = new int[n][4];
        List<double[]> rr = new ArrayList<>();
        List<double[]> rrG = new ArrayList<>();                  // 0.54.1: gated intervals for the RMSSD windows
        for (byte[] f : recs) {
            long t = R18Codec.ts(f);
            if (t < t0 || t > t1) continue;
            int m = (int) ((t - t0) / 60L);
            if (m < 0 || m >= n) continue;
            int h = R18Codec.hr(f);
            if (h > 30 && hc[m] < 60) hv[m][hc[m]++] = h;
            double k = R18Codec.skinC(f);
            if (k > 20 && k < 45 && kc[m] < 60) kv[m][kc[m]++] = (float) k;
            sc[m][R18Codec.state(f)]++;
            int c = Math.min(R18Codec.u8(f, 23), 4);
            boolean gOk = rrGateOk(f);
            for (int w = 0; w < c; w++) { double v = R18Codec.rr(f, w); if (v > 300 && v < 2000) { double[] e = new double[] {t + w * 0.01, v}; rr.add(e); if (gOk) rrG.add(e); } }
        }
        for (int m = 0; m < n; m++) {
            se.hr[m] = hc[m] >= 20 ? medianF(hv[m], hc[m]) : Float.NaN;
            se.skin[m] = kc[m] >= 20 ? medianF(kv[m], kc[m]) : Float.NaN;
            int best = -1, bc = 0;
            for (int q = 0; q < 4; q++) if (sc[m][q] > bc) { bc = sc[m][q]; best = q; }
            se.state[m] = (byte) (bc >= 20 ? best : -1);
            se.rmssd[m] = Float.NaN; se.br[m] = Float.NaN;
        }
        // RMSSD in 5-minute windows
        int lo = 0;
        for (int b = 0; b + 5 <= n; b += 5) {
            long a = t0 + b * 60L, e = a + 300L;
            while (lo < rrG.size() && rrG.get(lo)[0] < a) lo++;
            int hi = lo;
            while (hi < rrG.size() && rrG.get(hi)[0] < e) hi++;
            double v = hi - lo > 100 ? rmssd(rrG, lo, hi, 100) : Double.NaN;
            if (!Double.isNaN(v)) for (int q = b; q < b + 5; q++) se.rmssd[q] = (float) v;
        }
        // breathing rate in the clear 5-minute windows (the same estimator as the report)
        for (double[] w : breathing(rr, t0, t1)) {
            int b = (int) ((((long) w[0]) - t0) / 60L);
            for (int q = b; q < b + 5 && q < n; q++) if (q >= 0) se.br[q] = (float) w[1];
        }
        return se;
    }

    private static float medianF(float[] v, int c) {
        float[] t = java.util.Arrays.copyOf(v, c);
        java.util.Arrays.sort(t);
        return c % 2 == 1 ? t[c / 2] : 0.5f * (t[c / 2 - 1] + t[c / 2]);
    }

    /**
     * 0.54.1: the strap's own mark on a second's pulse signal. Byte 33 high nibble non-zero = graded degradation, byte 108 = -128 = pulse lock lost (log 101, 141.2; the same gate MgCalibrations.hrv uses).
     * MG_rr_check3.py on this strap (23 sleeps, 14 Nov 2026): without those seconds the nightly RMSSD is a median 0.94 of the all-seconds figure (0.82-1.00), and the 20 % local-median rule reads
     * 1.08 times the 12 % rule (1.03-1.17) instead of 1.19 times (1.09-1.73); those seconds are 5 % of the pairs but 68 % of the pairs the 12 % rule rejects.
     */
    static boolean rrGateOk(byte[] f) { return (R18Codec.u8(f, 33) & 0xF0) == 0 && R18Codec.u8(f, 108) != 0x80; }

    /** The R-R words (time, ms) of recs[bed..end], 300 to 2000 ms; with gated true only seconds that pass [rrGateOk]. */
    static List<double[]> rrWords(List<byte[]> recs, long[] ts, int bed, int end, boolean gated) {
        List<double[]> rr = new ArrayList<>();
        for (int q = bed; q <= end; q++) {
            byte[] f = recs.get(q);
            if (gated && !rrGateOk(f)) continue;
            int c = Math.min(R18Codec.u8(f, 23), 4);
            for (int w = 0; w < c; w++) { double v = R18Codec.rr(f, w); if (v > 300 && v < 2000) rr.add(new double[] {ts[q] + w * 0.01, v}); }
        }
        return rr;
    }

    /** Successive differences kept when under this share of the interval. 0.05 from 0.54.3 (14 Nov 2026, Ame's decision); 0.12 until 0.54.2; 0.20 before that.
     *  0.12 (was 0.20): on the night of 21-22 Oct 2026, against an H10 chest strap in 97 five-minute windows, the strap's optical intervals gave RMSSD +26.6 ms
     *  too high with 0.20 and +7.2 ms with 0.12 (correlation 0.69 either way). 0.05 (log 187.13, 14 Nov 2026, 5 nights, 474 windows, gated seconds): within 25 % of the
     *  H10 in 68 % of the windows against 55 % at 0.12 (70 % at 0.04); est/H10 median 1.193 at 0.12, 1.067 at 0.04. NOT validated out of sample (one person, five nights);
     *  it may clip real high-HRV differences; behaviour below 0.04 is untested. The value is still an optical estimate that reads high; see TodayModel. */
    static final double RMSSD_KEEP_SHARE = 0.05;

    /** RMSSD over rr[from..to): successive differences kept when under [RMSSD_KEEP_SHARE] of the interval and under 2.5 s apart. */
    static double rmssd(List<double[]> rr, int from, int to, int minDiffs) {
        double s = 0; int c = 0;
        for (int q = from + 1; q < to; q++) {
            double d = rr.get(q)[1] - rr.get(q - 1)[1];
            if (Math.abs(d) < RMSSD_KEEP_SHARE * rr.get(q)[1] && rr.get(q)[0] - rr.get(q - 1)[0] < 2.5) { s += d * d; c++; }
        }
        return c > minDiffs ? Math.sqrt(s / c) : Double.NaN;
    }
}
