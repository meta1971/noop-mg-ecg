package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.List;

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
        if (s > nowSec) s -= 86400L;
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
        return s;
    }

    /** 0.122.0: after the night's asleep mask changed (SleepNight.applyStagerWake: the vitals follow it), take the night's stat, SpO2, resting rate and recovery again
     *  (the same rules as compute; the sleep ring % is left to the caller, as before). */
    static void refreshNight(Day d) {
        if (d == null || d.night == null) return;
        if (d.night.spo2 != null) d.spo2 = d.night.spo2;
        d.restingHr = d.night.hrLow5;
        NightStat now = statOf(d.night, d.spo2);
        if (d.nowStat != null) now.bed = d.nowStat.bed;
        d.nowStat = now;
        List<NightStat> earlier = d.earlierNights == null ? new ArrayList<NightStat>() : d.earlierNights;
        double[] rec = recovery(now, earlier);
        d.recovery = Double.NaN; d.zRhr = Double.NaN; d.zHrv = Double.NaN;
        if (rec != null) { d.recovery = rec[0]; d.zRhr = rec[1]; d.zHrv = rec[2]; d.baselineNights = (int) rec[3]; }
        else { int c = 0; for (NightStat s : earlier) if (s.bed < now.bed && !Double.isNaN(s.hrLow5) && !Double.isNaN(s.rmssd)) c++; d.baselineNights = c; }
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
                NightStat now = statOf(d.night, d.spo2);
                d.nowStat = now; d.earlierNights = earlier;
                double[] rec = recovery(now, earlier);
                if (rec != null) { d.recovery = rec[0]; d.zRhr = rec[1]; d.zHrv = rec[2]; d.baselineNights = (int) rec[3]; }
                else {
                    int c = 0;
                    for (NightStat s : earlier) if (s.bed < now.bed && !Double.isNaN(s.hrLow5) && !Double.isNaN(s.rmssd)) c++;
                    d.baselineNights = c;
                }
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
        int minutes = (int) Math.max(0, (d.newestTs - ds) / 60L);
        double[][] mb = new double[Math.max(1, minutes + 1)][];
        int[] mc = new int[mb.length];
        for (int i = 0; i < mb.length; i++) mb[i] = new double[60];
        long walk = 0, run = 0;
        MgCalibrations.MinuteSteps ms = new MgCalibrations.MinuteSteps(ds);      // 0.122.0: the app's one step rule, minutes counted from ds like the effort minutes
        for (byte[] f : u) {
            long t = R18Codec.ts(f);
            ms.feed(t, R18Codec.steps(f));                                     // records before ds only set the counter the first step of the day is counted from
            if (t < ds) continue;
            int h = R18Codec.hr(f);
            int m = (int) ((t - ds) / 60L);
            if (h > 30 && m >= 0 && m < mb.length && mc[m] < 60) mb[m][mc[m]++] = h;
            int act = R18Codec.u8(f, 63);
            if (act == 1) walk++; else if (act == 2) run++;
        }
        d.walkMin = (int) (walk / 60L); d.runMin = (int) (run / 60L);
        double[] st2 = ms.totals(0, mb.length - 1);
        d.stepsRaw = (int) Math.round(st2[0]); d.steps = (int) Math.round(st2[1]);
        long ds4 = dayStartOf(d.newestTs);
        for (int i = 0; i < mb.length; i++) {
            if (mc[i] < 20) continue;
            int sm = ms.steps(i);
            if (sm >= MgCalibrations.WALK_SPM) d.walkCorrectedMin++;
            int z = zoneOf(MgCalibrations.walkHr(median(mb[i], mc[i]), sm), maxHr);      // 0.122.0: the Activity screen's walking correction
            d.zoneMin[z]++;
            d.trimp += z;               // zone 0 weighs 0, zones 1-5 weigh 1-5 per minute
            long mt = ds + 60L * i; int hk = (int) Math.floorDiv(mt - ds4, 3600L);
            if (hk >= 0 && hk < 24) d.trimpHour[hk] += z;
        }
        d.effort = effortOf(d.trimp);
        return d;
    }
}
