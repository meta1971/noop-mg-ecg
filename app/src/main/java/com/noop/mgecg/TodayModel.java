package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.List;

// FILE VERSION 0.145.0 (17 Dec 2026): (EFFORT) effort and day load with a TRUST split (Ame 17 Dec 19:47 'Do items 1-3 in the build', item 3). minuteLoad2 = minuteLoad plus the pulse lock of each second (StillGate.lockLost: byte 109 / 108 = 0x80) and its dyn_g: a minute with 20 or more heart-rate seconds WITH the lock held is zoned from the median of those seconds only (the walking correction as before); a minute with fewer (byte 22 is held / smoothed while the lock is lost and lags 7-9 s) but 20 or more records is MOTION ONLY: zoned from its movement band (still / light / arm work / walking / running, from dyn_g, byte 63 and steps) at the mean zone of the same day's heart-rate minutes of that band shrunk toward (OVERNIGHT 1; was: from 10 of them on, else) the band's load measured with his Polar H10 on a work day (14 Dec: still 0, light 0, arm work 0.01, walking 0.12 a minute; running 3, a choice). Load = heart-rate load + motion load; MinuteLoad and Day carry the split (hrMin, motionMin, trimpHr, trimpMotion, motionByMin). compute() uses it (Today's effort, its ring, Fatigue's today); DayLoad's history uses it too (EFFORT_RULE 2). Values change on purpose (his word).
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) NightStat.brShare (in memory only, never stored: night_stats has no column for it) = SleepNight.brShare, set for the LATEST night only by latestStat (Today's compute and refreshNight, HealthModel's ring night), so Recovery v2's breathing quality rule (RecoveryV2.BR_SHARE_*) applies to last night; nights read back from storage keep the beat-coverage rule, the same in every session.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): (1) NightStat gains the night's end, first sleep, the time of its lowest 5 minutes, beat coverage and V3's stage minutes (night_stats
//   columns of NIGHT_RULE 11) for Recovery v2 and Fatigue v2; statOf fills the first four, stagesInto the minutes. (2) recoveryNow = THE recovery: RecoveryV2 unless Research >
//   'Recovery: the old rule (v1)' is on (RingRules.recoveryV1); compute / refreshNight use it (Today, the morning note, the ring page). Day.recV2 keeps the v2 detail for the page.
//   (3) the effort minute loop is one pure function (minuteLoad) used by compute AND by the day-load history (DayLoad), so a closed day is worked out by the same rule as Today;
//   it also keeps each minute's zone and walking bit (Day.zoneByMin / walkByMin) for the Effort ring. compute's numbers are unchanged (tests: RingBuildTest 'minuteLoad = 0.122').
// FILE VERSION 0.122.0 (7 Dec 2026): (INT122) NightStat.partial = B122-N1's statOf (records under 90 % of the night, or the log starts / ends inside it), the flag B122-R's
//   SleepDebt skips; Day.restingHr = the night's hrLow5 (B122-N2's asleep rule), the 24-h lowest 5-minute median kept apart as low24 (B122-R).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) one resting heart rate: Day.restingHr = the latest night's hrLow5 (SleepNight: the lowest 5-min median of gate-ok interval heart rate
//   over asleep seconds, 0.1 bpm); the rolling 24-h 'lowest 5-minute median' of the strap's 1-s heart rate is gone (the 24-h chart keeps its 5-min medians). Day.spo2 = the night's
//   own (SleepNight.Night.spo2: Spo2's rule over its asleep seconds). refreshNight(day): after the p60 rule changed the night's mask (DayLog.today / HealthModel.load), the
//   night's stat, SpO2, resting rate and recovery are taken again.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) effort minutes use the Activity screen's walking correction (MgCalibrations.walkHr: minutes of 100 or more steps read at heart rate
//   minus 24; walkCorrectedMin counts them) and trimpHour (the effort each hour from 04:00, for the effort ring) comes from the same minutes; steps = the corrected (Helio-equivalent)
//   ESTIMATE by the app's one step rule (MgCalibrations.MinuteSteps), stepsRaw = the counter by that rule (it added any jump up to 2000, also across gaps);
//   restingHr = THE night resting heart rate (the latest night's hrLow5, the rule of SleepNight / B122-N2) and NaN without a night; the lowest 5-minute bin of the last 24 h
//   is low24 (it was called 'resting' and 'last night's lowest'). NightStat.partial (a night whose log starts or ends inside it): left out of the sleep debt (SleepDebt).
/**
 * What the Today screen shows, computed from the per-second records (R18). Pure Java so it can be tested off the phone.
 *
 * Everything here is an ESTIMATE built from the strap's own records and is labelled that way on screen:
 *  - sleep: the band's own sleep state (SleepNight), against a goal in hours;
 *  - recovery: tonight's resting heart rate and overnight RMSSD against YOUR previous nights (needs at least
 *    {@link #MIN_BASELINE} of them; until then it is not shown). RMSSD from the strap's optical intervals reads
 *    about 1.5 times an ECG strap's value on the validation night, which a within-wearer baseline absorbs;
 *  - effort: heart-rate zone minutes as a percentage of an assumed maximum heart rate, weighted 1-5 (the Edwards
 *    TRIMP idea) and squashed onto 0-21 with 21 * (1 - exp(-TRIMP / 150)). This is NOT WHOOP's strain.
 * Research only, not a medical record.
 */
final class TodayModel {
    private TodayModel() {}

    static final int MIN_BASELINE = 4, MAX_BASELINE = 14;
    static final double TRIMP_SCALE = 150.0;

    /** Per-night numbers kept so the recovery baseline does not have to re-read old nights. */
    static final class NightStat {
        long bed;
        double tstH = Double.NaN, hrLow5 = Double.NaN, rmssd = Double.NaN, skin = Double.NaN, br = Double.NaN;
        int spo2Median = -1;
        boolean partial;                         // 0.122.0 (B122-N1 F5 + B122-R): part of the night is missing: records cover under 90 % of it (Night.partial) or the log starts / ends inside it (partialStart / partialEnd); left out of the sleep debt (SleepDebt)
        // 0.123.0 (RINGBUILD, NIGHT_RULE 11): for Recovery v2 (settling, coverage, deep + REM) and Fatigue v2 (wake, regularity, late to bed, deep + REM share); 0 / NaN = not known
        long end, firstSleep, lowTs;             // the night's end (last sleep second of the joined night), first sleep, start of the lowest 5-min window (hrLow5Ts)
        double cover = Double.NaN;               // % of asleep seconds with a gate-ok beat interval (SleepNight.Night.beatCoverPct)
        double brShare = Double.NaN;             // 0.141.0 SLEEPPOLISH (D): share 0-1 of asleep 5-min windows with a counted breathing value (SleepNight.brShare); latestStat only, never stored
        double deepMin = Double.NaN, remMin = Double.NaN, lightMin = Double.NaN, wakeMin = Double.NaN;      // sleep stager V3's minutes under the p60 rule (SleepNight.staged); NaN without V3's trees
    }

    static final class Day {
        SleepNight.Night night;                 // latest complete night, or null
        Spo2.Summary spo2;                      // that night's SpO2 windows, or null
        double sleepGoalH = 8.0, sleepPct = Double.NaN;
        double restingHr = Double.NaN;          // 0.122.0: THE night resting heart rate = night.hrLow5 (NaN without a night); was the lowest 5-minute bin of the last 24 h
        double low24 = Double.NaN;              // 0.122.0: the lowest 5-minute median heart rate in the last 24 h (naps and evenings included)
        long[] hrT = new long[0];               // 5-minute medians over the last 24 h
        float[] hrV = new float[0];
        int[] zoneMin = new int[6];             // minutes in zones 0 (<50 %), 1 (50-60 %) ... 5 (90 % and over)
        double trimp, effort;
        int steps, walkMin, runMin;             // 0.122.0: steps = corrected estimate (MgCalibrations), the headline
        int stepsRaw;                           // 0.122.0: the strap's counter by the app's one rule
        int walkCorrectedMin;                   // 0.122.0: effort minutes of 100 or more steps, zoned at heart rate minus 24
        double[] trimpHour = new double[24];    // 0.122.0: load per hour from local 04:00 (dayStartOf(newestTs)), the same minutes as trimp
        long dayStart;                          // effort and steps count from here
        double loggedH;
        long newestTs, oldestTs;
        double recovery = Double.NaN;           // 1-99, or NaN while the baseline is too short
        int baselineNights;
        double zRhr = Double.NaN, zHrv = Double.NaN;
        NightStat nowStat; List<NightStat> earlierNights;      // 0.74.0: for the detail under the recovery circle
        RecoveryV2.Result recV2;                // 0.123.0: last night's Recovery v2 detail (null with v1 or no night)
        byte[] zoneByMin = new byte[0];         // 0.123.0: each effort minute's zone from dayStart (-1 = under 20 s of heart rate), for the Effort ring
        boolean[] walkByMin = new boolean[0];   // 0.123.0: that minute read at heart rate minus 24 (100 or more steps)
        boolean[] motionByMin = new boolean[0]; int hrMin, motionMin; double trimpHr, trimpMotion;      // 0.145.0 EFFORT: the trust split (minuteLoad2): motion-only minutes (pulse lock lost) and the load from each source
        long awakeSec, lockedSec;      // 0.145.0 DAILY: D2: awake seconds today (state not 2, from dayStart) and of them with the pulse lock held
        int maxHr = 167;
        List<long[]> naps = new ArrayList<>();  // 0.44.0: naps since the latest night {startTs, endTs, sleepSeconds}
        double napH;                            // hours asleep in those naps; the night's own numbers (efficiency, HRV, recovery) never include them
    }

    /** Local 04:00 on or before [nowSec]. */
    static long dayStartOf(long nowSec) {
        GregorianCalendar c = new GregorianCalendar();
        c.setTimeInMillis(nowSec * 1000L);
        c.set(GregorianCalendar.MILLISECOND, 0);
        c.set(GregorianCalendar.SECOND, 0);
        c.set(GregorianCalendar.MINUTE, 0);
        c.set(GregorianCalendar.HOUR_OF_DAY, 4);
        long s = c.getTimeInMillis() / 1000L;
        // was: if (s > nowSec) s -= 86400L;      // 0.155.0 DSTDAY (was)
        if (s > nowSec) { c.add(GregorianCalendar.DAY_OF_MONTH, -1); s = c.getTimeInMillis() / 1000L; }      // the calendar day before, not 24 hours: right on the two clock-change nights      // 0.155.0 DSTDAY
        return s;
    }

    static int zoneOf(double hr, int maxHr) {
        double p = hr / maxHr;
        if (p >= 0.90) return 5;
        if (p >= 0.80) return 4;
        if (p >= 0.70) return 3;
        if (p >= 0.60) return 2;
        if (p >= 0.50) return 1;
        return 0;
    }

    static double effortOf(double trimp) { return 21.0 * (1.0 - Math.exp(-Math.max(0, trimp) / TRIMP_SCALE)); }

    static double median(double[] v, int n) {
        double[] t = Arrays.copyOf(v, n);
        Arrays.sort(t);
        return n % 2 == 1 ? t[n / 2] : 0.5 * (t[n / 2 - 1] + t[n / 2]);
    }

    /** Standard normal CDF (Abramowitz-Stegun 26.2.17), good to about 1e-7. */
    static double phi(double z) {
        double t = 1.0 / (1.0 + 0.2316419 * Math.abs(z));
        double d = 0.3989423 * Math.exp(-z * z / 2.0);
        double p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274))));
        return z > 0 ? 1.0 - p : p;
    }

    /**
     * Recovery estimate for a night against earlier nights. Returns {score 1-99, zRhr, zHrv, n} or null when
     * there are fewer than {@link #MIN_BASELINE} earlier nights with both numbers.
     */
    static double[] recovery(NightStat now, List<NightStat> earlier) {
        if (now == null || Double.isNaN(now.hrLow5) || Double.isNaN(now.rmssd) || now.rmssd <= 0) return null;
        List<NightStat> use = new ArrayList<>();
        for (NightStat s : earlier) {
            if (s.bed >= now.bed) continue;
            if (Double.isNaN(s.hrLow5) || Double.isNaN(s.rmssd) || s.rmssd <= 0) continue;
            use.add(s);
        }
        Collections.sort(use, new Comparator<NightStat>() {
            @Override public int compare(NightStat a, NightStat b) { return Long.compare(b.bed, a.bed); }
        });
        if (use.size() > MAX_BASELINE) use = use.subList(0, MAX_BASELINE);
        int n = use.size();
        if (n < MIN_BASELINE) return null;
        double mr = 0, ml = 0;
        for (NightStat s : use) { mr += s.hrLow5; ml += Math.log(s.rmssd); }
        mr /= n; ml /= n;
        double vr = 0, vl = 0;
        for (NightStat s : use) { vr += (s.hrLow5 - mr) * (s.hrLow5 - mr); double d = Math.log(s.rmssd) - ml; vl += d * d; }
        double sr = Math.max(2.0, Math.sqrt(vr / Math.max(1, n - 1)));        // floors keep a few similar nights from
        double sl = Math.max(0.15, Math.sqrt(vl / Math.max(1, n - 1)));       // making every small change look large
        double zr = (mr - now.hrLow5) / sr;                                   // a LOWER resting rate is better
        double zh = (Math.log(now.rmssd) - ml) / sl;                          // a HIGHER RMSSD is better
        double z = 0.5 * zr + 0.5 * zh;
        double score = Math.min(99.0, Math.max(1.0, 100.0 * phi(z)));
        return new double[] {score, zr, zh, n};
    }

    /** 0.123.0 (RINGBUILD): THE recovery of a night: {score 1-99, zRhr, zHrv, baseline nights} or null when it cannot be worked out. RecoveryV2 (six parts against the usual of
     *  the 30 days before) unless RingRules.recoveryV1 (Research switch): then version 1 above. zRhr / zHrv are NaN with v2 (its parts are on the page instead). */
    static double[] recoveryNow(NightStat now, List<NightStat> earlier) {
        if (RingRules.recoveryV1) return recovery(now, earlier);
        if (now == null) return null;
        RecoveryV2.Result r = RecoveryV2.compute(RecoveryV2.of(now), RecoveryV2.ofAll(earlier));
        return r.scored() ? new double[] {r.score, Double.NaN, Double.NaN, r.baseNights} : null;
    }

    /** 0.123.0: nights needed before recovery shows: v2 5 in the 30 days before (UsualRule.MIN_N), v1 4. */
    static int recoveryNeeds() { return RingRules.recoveryV1 ? MIN_BASELINE : UsualRule.MIN_N; }

    /** 0.123.0: the nights the recovery of now would be compared with (v1: earlier nights with both numbers; v2: nights in the 30 days before). */
    static int baselineCount(NightStat now, List<NightStat> earlier) {
        int c = 0;
        if (now == null || earlier == null) return 0;
        for (NightStat s : earlier) {
            if (s.bed >= now.bed) continue;
            if (RingRules.recoveryV1) { if (!Double.isNaN(s.hrLow5) && !Double.isNaN(s.rmssd)) c++; }
            else if (s.bed >= now.bed - (long) (RecoveryV2.DAYS * 86400L)) c++;
        }
        return c;
    }

    /** 0.123.0: the night's recovery onto the Day (score, z, baseline count, v2 detail). */
    private static void setRecovery(Day d, NightStat now, List<NightStat> earlier) {
        d.recovery = Double.NaN; d.zRhr = Double.NaN; d.zHrv = Double.NaN; d.recV2 = null;
        double[] rec = recoveryNow(now, earlier);
        if (rec != null) { d.recovery = rec[0]; d.zRhr = rec[1]; d.zHrv = rec[2]; d.baselineNights = (int) rec[3]; }
        else d.baselineNights = baselineCount(now, earlier);
        if (!RingRules.recoveryV1 && now != null) { try { d.recV2 = RecoveryV2.compute(RecoveryV2.of(now), RecoveryV2.ofAll(earlier)); } catch (Throwable ignored) { } }
    }

    /** 0.74.0: everything behind one recovery number (the same filter, sort, floors and formula as recovery(); a test compares the two). */
    static final class RecDetail { double mr, sr, ml, sl, zr, zh, z, score; boolean srFloor, slFloor; List<NightStat> use; }

    static RecDetail recoveryDetail(NightStat now, List<NightStat> earlier) {
        if (now == null || Double.isNaN(now.hrLow5) || Double.isNaN(now.rmssd) || now.rmssd <= 0) return null;
        List<NightStat> use = new ArrayList<>();
        for (NightStat s : earlier) {
            if (s.bed >= now.bed) continue;
            if (Double.isNaN(s.hrLow5) || Double.isNaN(s.rmssd) || s.rmssd <= 0) continue;
            use.add(s);
        }
        Collections.sort(use, new Comparator<NightStat>() {
            @Override public int compare(NightStat a, NightStat b) { return Long.compare(b.bed, a.bed); }
        });
        if (use.size() > MAX_BASELINE) use = use.subList(0, MAX_BASELINE);
        int n = use.size();
        if (n < MIN_BASELINE) return null;
        double mr = 0, ml = 0;
        for (NightStat s : use) { mr += s.hrLow5; ml += Math.log(s.rmssd); }
        mr /= n; ml /= n;
        double vr = 0, vl = 0;
        for (NightStat s : use) { vr += (s.hrLow5 - mr) * (s.hrLow5 - mr); double d = Math.log(s.rmssd) - ml; vl += d * d; }
        double sr0 = Math.sqrt(vr / Math.max(1, n - 1)), sl0 = Math.sqrt(vl / Math.max(1, n - 1));
        RecDetail r = new RecDetail();
        r.mr = mr; r.ml = ml; r.sr = Math.max(2.0, sr0); r.sl = Math.max(0.15, sl0); r.srFloor = sr0 < 2.0; r.slFloor = sl0 < 0.15;
        r.zr = (mr - now.hrLow5) / r.sr; r.zh = (Math.log(now.rmssd) - ml) / r.sl; r.z = 0.5 * r.zr + 0.5 * r.zh;
        r.score = Math.min(99.0, Math.max(1.0, 100.0 * phi(r.z))); r.use = use;
        return r;
    }

    /** 0.74.0: inverse of phi by bisection (p in 0..1). */
    static double phiInv(double p) {
        double lo = -8, hi = 8;
        for (int i = 0; i < 60; i++) { double mid = 0.5 * (lo + hi); if (phi(mid) < p) lo = mid; else hi = mid; }
        return 0.5 * (lo + hi);
    }

    static NightStat statOf(SleepNight.Night n, Spo2.Summary sp) {
        NightStat s = new NightStat();
        s.bed = n.bedTs;
        s.tstH = n.tstH; s.hrLow5 = n.hrLow5; s.rmssd = n.rmssd; s.skin = n.skinMedian; s.br = n.brMedian;
        s.spo2Median = sp == null ? -1 : sp.median;
        s.partial = n.partial || n.partialStart || n.partialEnd;
        s.end = n.endTs; s.firstSleep = n.firstSleepTs; s.lowTs = n.hrLow5Ts; s.cover = n.beatCoverPct;      // 0.123.0 (NIGHT_RULE 11)
        return s;
    }

    /** 0.141.0 SLEEPPOLISH (D): statOf for the LATEST night (the one scored now), with brShare (SleepNight.brShare) for Recovery v2's breathing quality; stored nights never get it. */
    static NightStat latestStat(SleepNight.Night n, Spo2.Summary sp) { NightStat s = statOf(n, sp); s.brShare = SleepNight.brShare(n); return s; }      // 0.141.0 SLEEPPOLISH
    /** 0.123.0 (NIGHT_RULE 11): V3's stage minutes of the night under the p60 rule (SleepNight.staged) into s; left NaN without V3's trees. */
    static void stagesInto(NightStat s, SleepNight.Night n, SleepStagerV3.Result v) {
        if (s == null) return;
        SleepNight.Staged st = null;
        try { st = SleepNight.staged(n, v); } catch (Throwable ignored) { }
        if (st == null) return;
        s.wakeMin = st.secs[SleepStagerV3.WAKE] / 60.0; s.lightMin = st.secs[SleepStagerV3.LIGHT] / 60.0; s.deepMin = st.secs[SleepStagerV3.DEEP] / 60.0; s.remMin = st.secs[SleepStagerV3.REM] / 60.0;
    }

    /** 0.122.0: after the night's asleep mask changed (SleepNight.applyStagerWake: the vitals follow it), take the night's stat, SpO2, resting rate and recovery again
     *  (the same rules as compute; the sleep ring % is left to the caller, as before). */
    static void refreshNight(Day d) {
        if (d == null || d.night == null) return;
        if (d.night.spo2 != null) d.spo2 = d.night.spo2;
        d.restingHr = d.night.hrLow5;
        // was: NightStat now = statOf(d.night, d.spo2);      // 0.141.0 SLEEPPOLISH (was)
        NightStat now = latestStat(d.night, d.spo2);      // 0.141.0 SLEEPPOLISH (D)
        if (d.nowStat != null) { now.bed = d.nowStat.bed; now.deepMin = d.nowStat.deepMin; now.remMin = d.nowStat.remMin; now.lightMin = d.nowStat.lightMin; now.wakeMin = d.nowStat.wakeMin; }
        d.nowStat = now;
        List<NightStat> earlier = d.earlierNights == null ? new ArrayList<NightStat>() : d.earlierNights;
        setRecovery(d, now, earlier);                                       // 0.123.0: THE recovery (v2 unless the Research switch)
    }

    /**
     * Today's numbers. [recs] are R18 records covering at least the last 24 h plus the latest night (any order, duplicates
     * ignored); [earlier] are stats of previous nights for the recovery baseline.
     */
    static Day compute(List<byte[]> recs, List<NightStat> earlier, long nowSec, int maxHr, double sleepGoalH) {
        Day d = new Day();
        d.maxHr = maxHr;
        d.sleepGoalH = sleepGoalH;
        List<byte[]> r = new ArrayList<>();
        for (byte[] f : recs) if (R18Codec.isR18(f)) r.add(f);
        Collections.sort(r, new Comparator<byte[]>() {
            @Override public int compare(byte[] a, byte[] b) { return Long.compare(R18Codec.ts(a), R18Codec.ts(b)); }
        });
        // drop duplicate seconds
        List<byte[]> u = new ArrayList<>(r.size());
        long last = -1;
        for (byte[] f : r) { long t = R18Codec.ts(f); if (t != last) { u.add(f); last = t; } }
        if (u.isEmpty()) return d;
        d.oldestTs = R18Codec.ts(u.get(0));
        d.newestTs = R18Codec.ts(u.get(u.size() - 1));

        // latest complete night
        int ns = 0;
        long[] st = new long[u.size()];
        for (byte[] f : u) if (R18Codec.state(f) == 2) st[ns++] = R18Codec.ts(f);
        List<long[]> cl = SleepNight.clusters(Arrays.copyOf(st, ns), SleepNight.gapsOf(u));      // 0.105.1: with the band states inside the gaps (u: sorted, one record per second)
        if (!cl.isEmpty()) {
            long[] cc = cl.get(cl.size() - 1);
            List<byte[]> nr = new ArrayList<>();
            for (byte[] f : u) { long t = R18Codec.ts(f); if (t >= cc[0] - 7200L && t <= cc[1] + 600L) nr.add(f); }
            d.night = SleepNight.analyse(nr, d.oldestTs, d.newestTs);
            if (d.night != null) {
                d.naps = SleepNight.naps(Arrays.copyOf(st, ns), Math.max(d.night.endTs, cc[1]), d.newestTs);      // 0.105.1: the end of the JOINED night (a block joined over an up gap is never a nap)
                double napSec = 0; for (long[] nb : d.naps) napSec += nb[2];
                d.napH = napSec / 3600.0;
                d.spo2 = d.night.spo2 != null ? d.night.spo2 : Spo2.summarize(Spo2.windows(nr));      // 0.122.0: the night's own (Spo2's rule over its asleep seconds)
                d.sleepPct = 100.0 * (d.night.tstH + d.napH) / sleepGoalH;                  // 0.44.0: the sleep ring shows night plus naps
                // was: NightStat now = statOf(d.night, d.spo2);      // 0.141.0 SLEEPPOLISH (was)
                NightStat now = latestStat(d.night, d.spo2);      // 0.141.0 SLEEPPOLISH (D)
                d.nowStat = now; d.earlierNights = earlier;
                setRecovery(d, now, earlier);                               // 0.123.0: THE recovery (v2 unless the Research switch)
            }
        }

        // last 24 h: 5-minute median heart rate (the chart), logged hours; 0.122.0: the resting heart rate is the night's (restingHr below)
        long from24 = d.newestTs - 86400L;
        int nBins = 288;
        double[][] bins = new double[nBins][];
        int[] cnt = new int[nBins];
        for (int i = 0; i < nBins; i++) bins[i] = new double[300];
        int logged = 0;
        for (byte[] f : u) {
            long t = R18Codec.ts(f);
            if (t < from24) continue;
            logged++;
            int h = R18Codec.hr(f);
            if (h <= 30) continue;
            int b = (int) ((t - from24) / 300L);
            if (b >= 0 && b < nBins && cnt[b] < 300) bins[b][cnt[b]++] = h;
        }
        d.loggedH = logged / 3600.0;
        List<Long> ht = new ArrayList<>();
        List<Float> hv = new ArrayList<>();
        double rest = Double.NaN;                                         // 0.122.0 (B122-R): the lowest 5-minute median of the last 24 h, kept as low24 (B122-N2 dropped it as 'resting')
        for (int i = 0; i < nBins; i++) {
            if (cnt[i] < 120) continue;
            double m = median(bins[i], cnt[i]);
            ht.add(from24 + i * 300L + 150L);
            hv.add((float) m);
            if (Double.isNaN(rest) || m < rest) rest = m;
        }
        d.low24 = rest;                                                   // 0.122.0 (B122-R): the 24-h low kept apart, not called resting
        d.restingHr = d.night != null ? d.night.hrLow5 : Double.NaN;      // 0.122.0: one resting heart rate, the night's (B122-N2's hrLow5 over asleep seconds)
        d.hrT = new long[ht.size()];
        d.hrV = new float[hv.size()];
        for (int i = 0; i < d.hrT.length; i++) { d.hrT[i] = ht.get(i); d.hrV[i] = hv.get(i); }

        // today: from the later of wake-up and local 04:00
        long ds = dayStartOf(d.newestTs);
        if (d.night != null && d.night.endTs > ds && d.night.endTs < d.newestTs) ds = d.night.endTs;
        d.dayStart = ds;
        // was: long[] mts = new long[u.size()]; int[] mhr = new int[mts.length], mst = new int[mts.length], mact = new int[mts.length];      // 0.145.0 EFFORT (was)
        long[] mts = new long[u.size()]; int[] mhr = new int[mts.length], mst = new int[mts.length], mact = new int[mts.length]; boolean[] mlost = new boolean[mts.length]; float[] mdyn = new float[mts.length];      // 0.145.0 EFFORT
        // was: for (int i = 0; i < mts.length; i++) { byte[] f = u.get(i); mts[i] = R18Codec.ts(f); mhr[i] = R18Codec.hr(f); mst[i] = R18Codec.steps(f); mact[i] = R18Codec.u8(f, 63); }      // 0.145.0 EFFORT (was)
        for (int i = 0; i < mts.length; i++) { byte[] f = u.get(i); mts[i] = R18Codec.ts(f); mhr[i] = R18Codec.hr(f); mst[i] = R18Codec.steps(f); mact[i] = R18Codec.u8(f, 63); mlost[i] = StillGate.lockLost(f); float x = R18Codec.f32(f, 41); mdyn[i] = Float.isInfinite(x) ? Float.NaN : x; }      // 0.145.0 EFFORT
        // was: MinuteLoad ml = minuteLoad(mts, mhr, mst, mact, mts.length, ds, d.newestTs, maxHr);      // 0.123.0: one pure function (also DayLoad's), numbers as 0.122.0      // 0.145.0 EFFORT (was)
        MinuteLoad ml = minuteLoad2(mts, mhr, mst, mact, mlost, mdyn, mts.length, ds, d.newestTs, maxHr);      // 0.145.0 EFFORT: the trust split (also DayLoad's, EFFORT_RULE 2)
        d.walkMin = ml.walkMin; d.runMin = ml.runMin; d.stepsRaw = ml.stepsRaw; d.steps = ml.steps; d.walkCorrectedMin = ml.walkCorrectedMin;
        d.zoneMin = ml.zoneMin; d.trimp = ml.trimp; d.trimpHour = ml.trimpHour; d.zoneByMin = ml.zoneByMin; d.walkByMin = ml.walkByMin;
        d.motionByMin = ml.motionByMin; d.hrMin = ml.hrMin; d.motionMin = ml.motionMin; d.trimpHr = ml.trimpHr; d.trimpMotion = ml.trimpMotion;      // 0.145.0 EFFORT
        for (byte[] f : u) { long tt = R18Codec.ts(f); if (tt < ds || tt > d.newestTs || R18Codec.state(f) == 2) continue; d.awakeSec++; if (!StillGate.lockLost(f)) d.lockedSec++; }      // 0.145.0 DAILY: D2: awake (state not 2) and locked seconds from waking (or 04:00)
        d.effort = effortOf(d.trimp);
        return d;
    }

    /** 0.123.0: the effort minutes of one day, from ds (the later of waking and local 04:00) to endTs (inclusive): zone minutes, load (TRIMP), load per hour from local 04:00 of endTs,
     *  walking-corrected minutes, steps (the app's one rule), the strap's walk / run seconds, and each minute's zone and walking bit. */
    static final class MinuteLoad {
        int[] zoneMin = new int[6]; double trimp; double[] trimpHour = new double[24];
        int steps, stepsRaw, walkMin, runMin, walkCorrectedMin, minutesWithHr;
        byte[] zoneByMin = new byte[0]; boolean[] walkByMin = new boolean[0];
        long ds, ds4;
        int hrMin, motionMin; double trimpHr, trimpMotion; int[] motionZoneMin = new int[6], motionBandMin = new int[5]; boolean[] motionByMin = new boolean[0]; double[] calLoad = { -1, -1, -1, -1, -1 };      // 0.145.0 EFFORT: minuteLoad2 only: heart-rate vs motion-only minutes and load, the motion minutes by zone and by band, the band loads (OVERNIGHT 1: the day's heart-rate minutes of the band shrunk toward MB_LOAD; set for every band)
    }

    /**
     * 0.123.0 (RINGBUILD): TodayModel.compute's minute loop as a pure function (unchanged rule, 0.122.0 B122-R): per-second records ts / hr / steps (the running counter) / act (byte 63)
     * in time order, one per second, n of them; minutes counted from ds; records after endTs are ignored, records before ds only set the step counter. A minute with 20 or more seconds of
     * heart rate over 30 is zoned at its walking-corrected median (MgCalibrations.walkHr: 100 or more steps read at heart rate minus 24); zone 0 weighs 0, zones 1-5 weigh 1-5.
     */
    static MinuteLoad minuteLoad(long[] ts, int[] hr, int[] steps, int[] act, int n, long ds, long endTs, int maxHr) {
        MinuteLoad L = new MinuteLoad(); L.ds = ds;
        int minutes = (int) Math.max(0, (endTs - ds) / 60L);
        double[][] mb = new double[Math.max(1, minutes + 1)][];
        int[] mc = new int[mb.length];
        for (int i = 0; i < mb.length; i++) mb[i] = new double[60];
        long walk = 0, run = 0;
        MgCalibrations.MinuteSteps ms = new MgCalibrations.MinuteSteps(ds);      // 0.122.0: the app's one step rule, minutes counted from ds like the effort minutes
        for (int k = 0; k < n; k++) {
            long t = ts[k];
            if (t > endTs) break;
            ms.feed(t, steps[k]);                                              // records before ds only set the counter the first step of the day is counted from
            if (t < ds) continue;
            int h = hr[k];
            int m = (int) ((t - ds) / 60L);
            if (h > 30 && m >= 0 && m < mb.length && mc[m] < 60) mb[m][mc[m]++] = h;
            int a = act[k];
            if (a == 1) walk++; else if (a == 2) run++;
        }
        L.walkMin = (int) (walk / 60L); L.runMin = (int) (run / 60L);
        double[] st2 = ms.totals(0, mb.length - 1);
        L.stepsRaw = (int) Math.round(st2[0]); L.steps = (int) Math.round(st2[1]);
        long ds4 = dayStartOf(endTs); L.ds4 = ds4;
        L.zoneByMin = new byte[mb.length]; L.walkByMin = new boolean[mb.length];
        Arrays.fill(L.zoneByMin, (byte) -1);
        for (int i = 0; i < mb.length; i++) {
            if (mc[i] < 20) continue;
            L.minutesWithHr++;
            int sm = ms.steps(i);
            boolean wk = sm >= MgCalibrations.WALK_SPM;
            if (wk) L.walkCorrectedMin++;
            int z = zoneOf(MgCalibrations.walkHr(median(mb[i], mc[i]), sm), maxHr);      // 0.122.0: the Activity screen's walking correction
            L.zoneMin[z]++;
            L.trimp += z;               // zone 0 weighs 0, zones 1-5 weigh 1-5 per minute
            L.zoneByMin[i] = (byte) z; L.walkByMin[i] = wk;
            long mt = ds + 60L * i; int hk = (int) Math.floorDiv(mt - ds4, 3600L);
            if (hk >= 0 && hk < 24) L.trimpHour[hk] += z;
        }
        return L;
    }
    // 0.145.0 EFFORT begin
    /** 0.145.0 EFFORT: the movement bands of a motion-only minute (minuteLoad2), their prior load a minute (the day's heart-rate minutes of the band pull it toward their own mean,
     *  CAL_PRIOR_MIN = the prior's weight in minutes; OVERNIGHT 1), and the limits.
     *  MB_LOAD = the mean heart-rate zone a minute MEASURED with his Polar H10 chest strap in motion-only minutes of each band on the one work day with H10 cover (Mon 14 Dec 2026,
     *  07-17, 413 minutes: arm work 0.01 (n 178, H10 median 68 bpm), walking 0.12 (n 166, median 77 bpm), light 0.00 (n 11), still 0.00 (locked minutes, n 25)); running: no
     *  minute on record, 3 (a choice). POST HOC and in-sample (one day, one person): the zone 0 / 0 / 1 / 1 / 3 guesses this build first had read that day's load 344 against
     *  the H10's 23 (the old held-byte rule 69, these 22): to be checked on a second H10 work day (OPEN). */
    static final int MB_STILL = 0, MB_LIGHT = 1, MB_WORK = 2, MB_WALK = 3, MB_RUN = 4;
    static final String[] MB_NAME = { "still", "light movement", "arm work", "walking", "running" };
    static final double[] MB_LOAD = { 0.0, 0.0, 0.01, 0.12, 3.0 };
    static final int HR_LOCK_SEC = 20, MOTION_REC = 20, CLASS_SEC = 30;
    /** OVERNIGHT 1 (agent smoke145 on his 56 days): the band load = (sum of the day's heart-rate minute zones of the band + CAL_PRIOR_MIN x MB_LOAD) / (their count + CAL_PRIOR_MIN),
     *  a shrinkage toward the chest-strap value instead of the hard 10-minute gate: on 11 Nov 10 locked minutes at a mean zone 0.2 had set 348 motion minutes to 0.2 (effort 9.93 against
     *  3.79); it was the only one of 56 days that moved more than 1 point. With 0 minutes the load is MB_LOAD exactly, with 10 it is 3/4 MB_LOAD, with 300 it is 10/11 the band's own mean. */
    static final double CAL_PRIOR_MIN = 30.0;
    static final double MOVING_G = 0.05, LIGHT_SHARE = 0.15, WORK_SHARE = 0.50;

    /** The movement band of a minute: running (byte 63 = 2 in 30 s or more), walking (100 or more steps, or byte 63 = 1 in 30 s or more), arm work (half or more of its seconds with dyn_g
     *  >= 0.05 g, the app's moving line), light (15 % or more), else still. */
    static int motionBand(int steps, int walkSec, int runSec, int movingSec, int rec) {
        if (runSec >= CLASS_SEC) return MB_RUN;
        if (steps >= MgCalibrations.WALK_SPM || walkSec >= CLASS_SEC) return MB_WALK;
        double sh = rec > 0 ? movingSec / (double) rec : 0.0;
        if (sh >= WORK_SHARE) return MB_WORK;
        if (sh >= LIGHT_SHARE) return MB_LIGHT;
        return MB_STILL;
    }

    /**
     * 0.145.0 EFFORT: minuteLoad with a trust split. lost[k] = pulse lock lost in second k (null = every second locked: then the result equals minuteLoad's), dyn[k] = its dyn_g (g; null or NaN =
     * not known). A minute with HR_LOCK_SEC (20) or more seconds of heart rate over 30 WITH the lock held is zoned from the median of those seconds (the walking correction as minuteLoad); one
     * with fewer but MOTION_REC (20) or more records is motion only: its load is the mean zone of this call's heart-rate minutes of the same movement band shrunk toward MB_LOAD
     * (measured with the chest strap) with CAL_PRIOR_MIN minutes of weight (OVERNIGHT 1); its zone (zoneMin, zoneByMin, the ring) is that load rounded. Load (TRIMP) = both; load per hour carries both;
     * motionByMin marks the motion-only minutes.
     */
    static MinuteLoad minuteLoad2(long[] ts, int[] hr, int[] steps, int[] act, boolean[] lost, float[] dyn, int n, long ds, long endTs, int maxHr) {
        MinuteLoad L = new MinuteLoad(); L.ds = ds;
        int minutes = (int) Math.max(0, (endTs - ds) / 60L);
        int nm = Math.max(1, minutes + 1);
        double[][] mb = new double[nm][];
        int[] mc = new int[nm], rec = new int[nm], wsec = new int[nm], rsec = new int[nm], mov = new int[nm];
        for (int i = 0; i < nm; i++) mb[i] = new double[60];
        long walk = 0, run = 0;
        MgCalibrations.MinuteSteps ms = new MgCalibrations.MinuteSteps(ds);
        for (int k = 0; k < n; k++) {
            long t = ts[k];
            if (t > endTs) break;
            ms.feed(t, steps[k]);
            if (t < ds) continue;
            int m = (int) ((t - ds) / 60L);
            if (m < 0 || m >= nm) continue;
            int h = hr[k];
            boolean locked = lost == null || !lost[k];
            if (h > 30 && locked && mc[m] < 60) mb[m][mc[m]++] = h;
            rec[m]++;
            int a = act[k];
            if (a == 1) { walk++; wsec[m]++; } else if (a == 2) { run++; rsec[m]++; }
            if (dyn != null && !Float.isNaN(dyn[k]) && dyn[k] >= MOVING_G) mov[m]++;
        }
        L.walkMin = (int) (walk / 60L); L.runMin = (int) (run / 60L);
        double[] st2 = ms.totals(0, nm - 1);
        L.stepsRaw = (int) Math.round(st2[0]); L.steps = (int) Math.round(st2[1]);
        long ds4 = dayStartOf(endTs); L.ds4 = ds4;
        L.zoneByMin = new byte[nm]; L.walkByMin = new boolean[nm]; L.motionByMin = new boolean[nm];
        Arrays.fill(L.zoneByMin, (byte) -1);
        int[] band = new int[nm]; int[][] bz = new int[5][nm]; int[] bn = new int[5];
        for (int i = 0; i < nm; i++) {                                         // pass 1: the heart-rate minutes (as minuteLoad, locked seconds only)
            int sm = ms.steps(i);
            band[i] = motionBand(sm, wsec[i], rsec[i], mov[i], rec[i]);
            if (mc[i] < HR_LOCK_SEC) continue;
            L.minutesWithHr++;
            boolean wk = sm >= MgCalibrations.WALK_SPM;
            if (wk) L.walkCorrectedMin++;
            int z = zoneOf(MgCalibrations.walkHr(median(mb[i], mc[i]), sm), maxHr);
            L.zoneMin[z]++; L.trimp += z; L.trimpHr += z; L.hrMin++;
            L.zoneByMin[i] = (byte) z; L.walkByMin[i] = wk;
            bz[band[i]][bn[band[i]]++] = z;
            long mt = ds + 60L * i; int hk = (int) Math.floorDiv(mt - ds4, 3600L);
            if (hk >= 0 && hk < 24) L.trimpHour[hk] += z;
        }
        if (lost == null) return L;
        for (int b = 0; b < 5; b++) { double sz = 0; for (int q = 0; q < bn[b]; q++) sz += bz[b][q]; L.calLoad[b] = (sz + CAL_PRIOR_MIN * MB_LOAD[b]) / (bn[b] + CAL_PRIOR_MIN); }      // OVERNIGHT 1: shrinkage toward MB_LOAD (was: the band mean from 10 minutes on)
        for (int i = 0; i < nm; i++) {                                         // pass 2: motion-only minutes (pulse lock lost: too few locked heart-rate seconds)
            if (mc[i] >= HR_LOCK_SEC || rec[i] < MOTION_REC) continue;
            int b = band[i]; double w = L.calLoad[b] >= 0 ? L.calLoad[b] : MB_LOAD[b]; int z = (int) Math.max(0, Math.min(5, Math.round(w)));
            L.zoneMin[z]++; L.trimp += w; L.trimpMotion += w; L.motionMin++; L.motionZoneMin[z]++; L.motionBandMin[b]++;
            L.zoneByMin[i] = (byte) z; L.motionByMin[i] = true; L.walkByMin[i] = b == MB_WALK;
            long mt = ds + 60L * i; int hk = (int) Math.floorDiv(mt - ds4, 3600L);
            if (hk >= 0 && hk < 24) L.trimpHour[hk] += w;
        }
        return L;
    }

    /** 0.145.0 EFFORT: the split in words, e.g. 'from heart rate 380 min (load 520) · motion only 140 min (load 60, pulse lock lost)'. */
    static String splitText(int hrMin, double trimpHr, int motionMin, double trimpMotion) {
        return "from heart rate " + hrMin + " min (load " + Math.round(trimpHr) + ")  \u00b7  motion only " + motionMin + " min (load " + Math.round(trimpMotion) + ", pulse lock lost)";
    }
    // 0.145.0 EFFORT end
    // 0.145.0 DAILY begin
    /** D2: 'Pulse locked X % of awake time today \u00b7 N still minutes' (stillMin < 0 = not known: the locked share alone); null with under 10 awake minutes. */
    static String coverLine(long awakeSec, long lockedSec, int stillMin) {
        if (awakeSec < 600L) return null;
        String s = "Pulse locked " + Math.round(100.0 * lockedSec / awakeSec) + " % of awake time today";
        return stillMin >= 0 ? s + "  \u00b7  " + stillMin + (stillMin == 1 ? " still minute" : " still minutes") : s;
    }
    // 0.145.0 DAILY end
}
