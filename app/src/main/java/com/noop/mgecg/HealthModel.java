package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (N) REVIEW149 NIT-5: v3Cached's cache key holds the strap position at the night (Stager2Night.placement, as forNight asks it), so a position change inside one process stages the night again. Nothing else here changes.
// FILE VERSION 0.149.0 (21 Dec 2026): (S) v3Cached asks Stager2Night first: on a wrist night without chest-strap beats (fromR18 kept no H10 beats) STAGER2 stages it (the strap's 1-s heart rate and gravity, V3's grid and window) and V3 still runs as before: its wake (60 % or more) stays the p60 mask, exactly rule 16's (H, coordinator 22 Dec); the STAGER2 result is cached under the same key; an H10 night, a non-wrist night (placement guard) or a night whose model or inputs are missing is staged by V3 exactly as before (reason in the app log). load / forNight / stagerWake hand their context to Stager2Night (the asset read).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL N2, REVIEW-FINAL, 20 Dec) the zone card's grey band is 'estimate (lock lost)' (EST_BAND / EST_BAND_WHY; was 'moving, lock lost': it also holds still seconds with the lock lost over 60 s).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-8, REVIEW-CODE-2, 20 Dec) allLeftOut: '\u2014 (N h of estimates left out)' for the 24-h row / Today strip when every second of the 24 h was left out.
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-7, REVIEW-CODE-2, 20 Dec) LOCK_MEASURED: the PULSE LOCK row's numbers are labelled 'measured on your own H10 periods (Dec 2026)', with this rule and its re-lock guard (they differ from the older sheet without the guard).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL ZONE, main-session decision, 20 Dec) Day24.estZones / Data.zoneEstSec: the 24-h seconds the trust rule leaves out, by zone at the walking-corrected heart rate (MgCalibrations.walkHrLost, this strap's bias on lock-lost seconds), for the zone card's grey band 'estimate (lock lost)' (EST_BAND, estZoneLine). Display only: low / average / high and the zones stay over trusted seconds; nothing stored; night paths untouched.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXM2) THE SETTLED HR TRUST RULE replaces D1 (AUDIT-BODY M2 + C1; VERIFY 7 / HRCROSS R9, H10 chest strap, both halves): a heart rate is shown as measured (level 0) iff the newest record holds the pulse lock, or the lock was lost 60 s or less ago AND the wrist was still (mean dyn_g, R18 f32 @41, of the records in the last 60 s under 0.05 g); otherwise 'estimate' (level 1) while lost 30 s or less, grey (level 2) after. C1 guard: a locked record in the first 10 s of a re-lock while the 60-s motion mean is 0.1 g or more is 'estimate' (strap B's number lags about 8 s after a re-lock). load() reads dyn with the lock bytes (substr(rec, 42, 4), read only); the one-argument forms (no motion known) treat the wrist as moving. Text / colour only.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXS5) LOCK_INFO per strap (A / B / C numbers against the chest strap). Night values do not use any of these paths.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXS4) the 24-hour low / average / high and zones count trusted seconds only (level 0 of the rule above); Data.hr24LeftOutS = the heart-rate seconds left out.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXS3) the 24-hour zones use the per-strap walking correction on lock-lost seconds only (MgCalibrations.walkHrLost).
// FILE VERSION 0.145.0 (17 Dec 2026): (DAILY) D1 HR TRUST BY TIME SINCE LOCK (agent dailyA, 17 Dec; 33 h awake with a Polar H10, both halves: the strap's held number within 5 bpm 88 % in the first 10 s after losing lock, 71 % at 10-30 s, 55-62 % after): Data.nowSinceLock = seconds since the newest record with the pulse lock held (bytes 108 / 109 not 0x80; 0 = the newest record is locked; -1 = none in the last LOCK_SCAN_S), read with the newest record (substr of rec, read only); trustLevel / trustTag / liveTrustTag: lock held or lost <= 10 s normal, 10-30 s ' · estimate', over 30 s grey + ' · estimate, pulse lock lost N min' (N s under a minute). Text / colour only.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) the latest night joins d.nights through TodayModel.latestStat (statOf plus the in-memory breathing share for Recovery v2's breathing quality rule), so the ring's last night and Today's recovery read alike. Nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): (DAYLIVE) Data.breath = today's still-stretch breathing (DayBreath) from the last 24 h of per-second records, worked out in load() by dayBreath():
//   the same read-only query as DayLog.today ('SELECT rec FROM r18 WHERE ts >= ? ...'), and only when a newer record or a new local day arrived (DayBreath keeps one result);
//   a night's copy (forNight) shares it. Nothing else changed.
// FILE VERSION 0.140.0 (15 Dec 2026): (LIVETRUST) Data.nowB108 = the pulse-SNR byte 108 (int8) of the newest per-second record (read with its heart rate), and lockTag(): 'pulse locked'
//   (byte 108 != -128) / 'estimate (moving)' (byte 108 == -128, lock lost) for the heart rate shown on Today and the Heart tab; review 140 (M5) liveLockTag: beside a live heart rate
//   only when that record is within 60 s of the live sample. Nothing else changed.

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): load() also works out, on its worker thread: stress v3 (StressV3.load, table stress_min; d.stress = its 5-minute view for the
//   older readers, d.stressV2 = version 2 kept for VO2 max's still baseline only), the day-load history (DayLoad: closed days written, the first-run back-fill on its own thread),
//   Recovery v2 for the last 30 nights (the ring), Fatigue v2 for the last 14 days at this clock time (the Sleep goal setting, not a fixed 8 h) and the lane-ring models of
//   Recovery, Effort, Stress, Fatigue and Heart Watch (LaneRingLayout). RingRules.read(c) first (the Research switch for Recovery v1).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N1, AUD-TRENDS F8) YOUR LAST SEVEN: lastSevenBed holds each slot's own evening (local noon of the noon-to-noon day the slot
//   is), so a bed after midnight is labelled with the evening before and an empty slot with its own day (before: the bed's weekday, empty slots counted back from the last bed).
//   The p60 mask is bridged inside SleepNight.analyse (gap bridge, MG_sleep124 124.4), so stagerWake and the stages see it.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) load / forNight: the night's SpO2 and windows are its own (SleepNight.Night.spo2 / spo2Windows: Spo2's rule over asleep seconds) and
//   load takes the Today numbers again after the p60 rule (TodayModel.refreshNight: the vitals follow the mask).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) the 24-hour zones (zoneSec) are worked out by zonesFor: each second at its minute's walking-corrected heart rate (MgCalibrations.walkHr,
//   the Activity screen's correction: minutes of 100 or more steps by the app's one step rule read at heart rate minus 24); maxHr is the profile's (HrProfile.maxHr). Low, mean, high stay raw.
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) the p60 rule (POST HOC): with V3's trees, asleep = the frame's asleep seconds minus V3's sure wake (WAKE at >= 0.6) after first sleep
//   (SleepNight.applyStagerWake) and the stages follow that mask (SleepNight.staged: light + deep + REM = asleep). stagerWake() applies it to a night from the day log (the Rest
//   page's V3 inputs and cache); load / forNight / stagesForExport take the night along. Without the trees the frame's totals stand.
// FILE VERSION 0.120.0 (7 Dec 2026, review): V3 is the main estimate only when its trees ran (Result.withTrees); without them today's stager, as in 0.119.0.
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) V3_MAIN = true (sleep stager V3 arm E0p is the main estimate); binSure = V3's mean confidence (the trees' 5-epoch mean) >= 0.6
//   per 5-min bin; stagesForExport for Export summary; V3 cache 16 nights, least recently used out, key + a record checksum.
/**
 * Everything the heart-first screens show, gathered in one place. Pure computation lives in {@link #stagesFor} and
 * {@link #zonesFor}; {@link #load} is the thin database wrapper. Research only.
 */
final class HealthModel {
    private HealthModel() {}

    static final int WAKE = 0, LIGHT = 1, DEEP = 2, REM = 3;

    /** One ECG reading saved by the app, as listed on the ECG tab. */
    static final class Reading {
        File file;
        long timeMs;
        String when, hr = "-", hrv = "-", rhythm = "-", grade = "-";
    }

    static final class Data {
        TodayModel.Day day;
        int nowHr;                                   // latest per-second heart rate, 0 when none
        long nowTs;
        int nowB108 = NO_B108;                       // 0.140.0 (LIVETRUST): byte 108 (int8, pulse SNR; -128 = lock lost) of that newest record; NO_B108 when unknown
        long nowSinceLock = -2;      // 0.145.0 DAILY: D1: seconds since the pulse lock was last held at the newest record (0 = locked now; -1 = not within LOCK_SCAN_S; -2 = unknown)
        double nowDyn60 = Double.NaN;      // 0.147.0 FIXM2: mean dyn_g (f32 @41) of the records in the 60 s up to the newest (NaN = none)
        int nowLockRun = -1;      // 0.147.0 FIXM2: C1: locked records in a row before the newest, 1 s apart (counted up to RELOCK_S; -1 = the newest is not locked or unknown)
        long hr24LeftOutS;      // 0.147.0 FIXS4: heart-rate seconds of the last 24 h left out of low / average / high and zones (not trusted by the M2 rule)
        long[] zoneEstSec = new long[5];      // 0.147.0 FINALZONE: those left-out seconds by zone at the walking-corrected heart rate (this strap's bias, lock-lost seconds): the zone card's grey 'estimate' band only (display)
        // sleep stages for the latest night (estimate)
        List<SleepStager.Segment> stages = new ArrayList<>();
        long[] stageSecs = new long[4];              // wake, light, deep, rem
        int[] binStage = new int[0];                 // one per 5-minute bin from bed, -1 when none
        boolean[] binSure = new boolean[0];          // true where the two staging variants agree; 0.120.0 (V3 drives the night): where V3's mean confidence is 60 % or more
        long binStart;                               // unix seconds of bin 0
        // heart-rate time in zones over the last 24 h logged, seconds: resting, easy, steady, hard, all out
        long[] zoneSec = new long[5];
        long hr24Min = 0, hr24Max = 0;
        double hr24Mean = Double.NaN;
        // nights for the last-seven bars, oldest first, tst in hours or NaN
        double[] lastSeven = new double[7];
        long[] lastSevenBed = new long[7];
        List<TodayModel.NightStat> nights = new ArrayList<>();
        StressModel.Result stress;                    // 0.53.0: daytime stress estimate (null when it could not be worked out)
        List<Reading> readings = new ArrayList<>();
        List<Spo2.Window> spo2Windows = new ArrayList<>();
        AlertEngine.Result alert;                      // 0.56.0: the Heart Watch ring (null when it could not be worked out)
        // 0.119.0 (SL11): sleep stager V3 (every stored sensor, fitted on lab sleep studies, no clock). stagesV3.segs = blocks (start, end, stage, confidence) for the
        // night ring / hypnogram. When V3_MAIN is false it is a SECOND ESTIMATE beside today's stager (the views may hatch where they disagree); when true the stages above are V3's.
        SleepStagerV3.Result stagesV3;
        boolean stagesFromV3;
        // 0.123.0 (RINGBUILD): the rings in the Rest layout
        StressModel.Result stressV2;                  // stress version 2: VO2 max's still baseline only (Healthspan); d.stress is the model in use (v3 as 5-minute bins)
        StressV3.Result stress3;                      // stress version 3 (per minute), null when it could not be worked out or RingRules.STRESS_V3 is off
        StressSource stressSrc;                       // the stress model in use, behind one interface
        List<DayLoad.Row> dayLoads = new ArrayList<>();      // the day-load history (closed days of the last 56)
        List<RecoveryV2.RingNight> recNights = new ArrayList<>();      // Recovery v2, the last 30 nights (oldest first)
        FatigueV2.Result[] fat;                       // Fatigue v2, the last 14 days at this clock time ([13] = now)
        final LaneRingLayout.Model[] rings = new LaneRingLayout.Model[7];      // 0 recovery, 1 effort, 4 stress, 5 fatigue, 6 heart watch (2 active, 3 sleep: built by the screen)
        DayBreath.Result breath;                      // 0.141.0 (DAYLIVE): today's still-stretch breathing, null when it could not be worked out
    }

    static final int REC_NIGHTS = 30, FAT_DAYS = 14;

    /** 0.119.0 (SL11): true = the Sleep screens draw V3's stages; false = today's SleepStager stays the main estimate and V3 is kept as a second estimate.
     *  0.119.0 had false (V3 = logistic experts alone: deep in the 2nd half and REM latency not better than today's). 0.120.0 (SL11c): TRUE. V3 is now SL11b's arm E0p
     *  (the logistic experts + SL3's gradient-boosting trees in log space + the night's own NREM-REM cycle). SL4 bench, 195 PSG nights, subject-grouped 5-fold, E0 minus
     *  today with paired bootstrap 95 % CI, on every fold split tried (E0: seeds 0, 1, 2; E0p, what ships: seeds 0, 1): kappa +0.16; REM minutes in the 1st half error -8.6 to -9.7 min;
     *  deep minutes in the 2nd half correlation +0.20 to +0.23 (CI above 0 on every one); REM latency error -4.3 to +1.9 min. REM latency missed the pre-set rule
     *  (CI upper bound under +10 min) on 2 of the 5 runs, one of them E0p's main split (upper +13.0); after seeing these results the coordinator accepted it as equal within noise (no method has a per-night first-REM
     *  signal; a constant 90 min scores better than all of them). Confidence of a block = the trees' 5-epoch mean probability (calibrated: ECE 0.05). */
    static final boolean V3_MAIN = true;

    // ------------------------------------------------------------------ pure parts
    private static List<SleepStager.Sec> secsFrom(List<byte[]> recs, boolean withRr) {
        List<SleepStager.Sec> out = new ArrayList<>(recs.size());
        long last = -1;
        for (byte[] f : recs) {
            if (!R18Codec.isR18(f)) continue;
            long t = R18Codec.ts(f);
            if (t == last) continue;
            last = t;
            SleepStager.Sec s = new SleepStager.Sec();
            s.ts = t;
            int h = R18Codec.hr(f);
            if (h > 30) s.hr = h;
            s.gx = R18Codec.f32(f, 45);
            s.gy = R18Codec.f32(f, 49);
            s.gz = R18Codec.f32(f, 53);
            if (Double.isNaN(s.gx) || Double.isInfinite(s.gx) || Double.isNaN(s.gy) || Double.isNaN(s.gz)) { s.gx = s.gy = s.gz = Double.NaN; }
            if (withRr) {
                int n = Math.min(4, R18Codec.u8(f, 23));
                double[] rr = new double[n];
                int k = 0;
                for (int i = 0; i < n; i++) {
                    double v = R18Codec.rr(f, i);                  // already milliseconds
                    if (v > 300 && v < 2000) rr[k++] = v;
                }
                s.rr = java.util.Arrays.copyOf(rr, k);
            }
            out.add(s);
        }
        return out;
    }

    private static int stageIndex(String s) {
        return "wake".equals(s) ? WAKE : "deep".equals(s) ? DEEP : "rem".equals(s) ? REM : LIGHT;
    }

    /**
     * Without V3 as the main estimate: main labels come from the heart-rate-and-movement variant (no beat intervals). A second pass that adds the strap's optical
     * beat intervals is run only to mark where the two disagree; a bin is "sure" when at least 60% of its epochs agree. 0.120.0: V3_MAIN is true, see below.
     */
    // 0.119.0 review: this short form (Export summary, one call per stored night) runs V3 only when V3 is the main estimate: its rows use today's totals and agreement, so
    // V3 there would add 1-4 s a night (up to 60 nights) and change nothing in the file.
    static void stagesFor(List<byte[]> nightRecs, long bed, long wake, Data d) { stagesFor(nightRecs, bed, wake, d, null, null, null, V3_MAIN, null); }

    /** 0.120.0 (SL11c): Export summary. V3 only when it is the main estimate (then the file's stage columns are V3's), fed like the Rest page (H10 beats and phone light
     *  when the caller has them) so the exported minutes are the ones the app shows and a night the screens already staged comes from the cache. */
    static void stagesForExport(List<byte[]> nightRecs, long bed, long wake, Data d, List<double[]> h10, long[] luxT, double[] lux) {
        stagesFor(nightRecs, bed, wake, d, h10, luxT, lux, V3_MAIN, null);
    }

    /** 0.121.0 (SLP60): the same with the night itself: the p60 rule is applied to n (asleep, efficiency, WASO, woke) and the stages follow it, as on the Rest page. */
    static void stagesForExport(List<byte[]> nightRecs, long bed, long wake, Data d, List<double[]> h10, long[] luxT, double[] lux, SleepNight.Night n) {
        stagesFor(nightRecs, bed, wake, d, h10, luxT, lux, V3_MAIN, n);
    }

    /** 0.119.0 (SL11): also runs SleepStagerV3 (h10 = Polar H10 beats {time s, rr ms} or null; luxT / lux = phone light readings or null). With V3_MAIN false the
     *  stages, totals and 'sure' bins are today's (unchanged) and V3 goes to d.stagesV3; with V3_MAIN true they come from V3 and a bin is 'sure' when V3's mean confidence
     *  (0.120.0: SleepStagerV3.Result.conf, the trees' 5-epoch mean) over the bin's epochs of its main stage is >= 0.6. Call off the main thread: V3 takes 0.1-0.7 s a
     *  night on one desktop core (SL11c), longer on a phone; results are cached per night (v3Cached). */
    static void stagesFor(List<byte[]> nightRecs, long bed, long wake, Data d, List<double[]> h10, long[] luxT, double[] lux) { stagesFor(nightRecs, bed, wake, d, h10, luxT, lux, true, null); }

    /** 0.121.0 (SLP60): n = the night itself (bed = n.bedTs, wake = n.endTs): with V3's trees the p60 rule is applied to n and the stages, totals and bins follow its mask
     *  (SleepNight.staged; d.stagesV3 is then that new Result, the cached one is untouched); without them n keeps the frame's totals. n null = as before. */
    static void stagesFor(List<byte[]> nightRecs, long bed, long wake, Data d, List<double[]> h10, long[] luxT, double[] lux, SleepNight.Night n) { stagesFor(nightRecs, bed, wake, d, h10, luxT, lux, true, n); }

    private static void stagesFor(List<byte[]> nightRecs, long bed, long wake, Data d, List<double[]> h10, long[] luxT, double[] lux, boolean withV3, SleepNight.Night night) {
        if (night != null && (night.bedTs != bed || night.endTs != wake)) night = null;      // only the night these stages are for
        if (wake - bed < 1800L) { if (night != null) SleepNight.applyStagerWake(night, null); return; }
        SleepStagerV3.Result v3 = null;
        if (withV3) try { v3 = v3Cached(nightRecs, bed, wake, h10, luxT, lux); } catch (Throwable ignored) { }
        d.stagesV3 = v3;
        boolean main = V3_MAIN && v3 != null && !v3.segs.isEmpty() && v3.withTrees;
        if (night != null) {                                      // 0.121.0: the p60 rule (frame totals when V3 does not drive the night)
            SleepNight.applyStagerWake(night, main ? v3 : null);
            SleepNight.Staged st = main ? SleepNight.staged(night, v3) : null;
            if (st != null) {
                d.stagesFromV3 = true; d.stagesV3 = st.r;
                d.stages = SleepStagerV3.asSegments(st.r);
                System.arraycopy(st.secs, 0, d.stageSecs, 0, 4);
                d.binStart = bed; d.binStage = st.binStage; d.binSure = st.binSure;
                return;
            }
        }
        // 0.120.0 review: V3 drives the night only WITH its trees (what was benched for 0.120.0). Without them (SleepGbData unreadable, or SleepGb failed on this night) V3 is
        // 0.119.0's logistic-only model, which failed the ship rule: today's stager is then the main estimate again and V3 the second estimate, exactly as in 0.119.0.
        if (main) {
            d.stagesFromV3 = true;
            d.stages = SleepStagerV3.asSegments(v3);
            for (SleepStagerV3.Seg s : v3.segs) d.stageSecs[s.stage] += s.end - s.start;
            int bins = (int) ((wake - bed + 299) / 300);
            d.binStart = bed; d.binStage = new int[bins]; d.binSure = new boolean[bins];
            for (int i = 0; i < bins; i++) {
                long t0 = bed + i * 300L, t1 = Math.min(wake, t0 + 300L);
                int[] cnt = new int[4]; double[] conf = new double[4];
                for (long t = t0 + 15; t < t1; t += 30) {
                    int k = (int) ((t - v3.firstEpoch) / 30);
                    if (t < v3.firstEpoch || k >= v3.label.length) continue;
                    cnt[v3.label[k]]++; conf[v3.label[k]] += k < v3.conf.length ? v3.conf[k] : v3.post[k][v3.label[k]];      // 0.120.0: the trees' calibrated confidence
                }
                int best = -1, bc = 0;
                for (int k = 0; k < 4; k++) if (cnt[k] > bc) { bc = cnt[k]; best = k; }
                d.binStage[i] = best;
                d.binSure[i] = best >= 0 && conf[best] / cnt[best] >= SleepStagerV3.SURE;
            }
            return;
        }
        List<SleepStager.Segment> a = SleepStager.stage(bed, wake, secsFrom(nightRecs, false));
        List<SleepStager.Segment> b = SleepStager.stage(bed, wake, secsFrom(nightRecs, true));
        d.stages = a;
        for (SleepStager.Segment s : a) d.stageSecs[stageIndex(s.stage)] += s.end - s.start;
        int bins = (int) ((wake - bed + 299) / 300);
        d.binStart = bed;
        d.binStage = new int[bins];
        d.binSure = new boolean[bins];
        for (int i = 0; i < bins; i++) {
            long t0 = bed + i * 300L, t1 = Math.min(wake, t0 + 300L);
            int[] cnt = new int[4];
            int agree = 0, tot = 0;
            for (long t = t0 + 15; t < t1; t += 30) {
                int sa = labelAt(a, t), sb = labelAt(b, t);
                if (sa < 0) continue;
                cnt[sa]++;
                tot++;
                if (sa == sb) agree++;
            }
            int best = -1, bc = 0;
            for (int k = 0; k < 4; k++) if (cnt[k] > bc) { bc = cnt[k]; best = k; }
            d.binStage[i] = best;
            d.binSure[i] = tot > 0 && agree >= 0.6 * tot;
        }
    }

    // 0.119.0 (SL11): V3 takes about a second or more per night on a phone, and the Rest page reloads often: the last few results are kept, keyed by the night and its data.
    // 0.120.0 (SL11c): 16 nights (was 8): Today, the Rest pager with its prefetch, the architecture screen and the export all ask for nights now that V3 is the main estimate.
    private static final java.util.LinkedHashMap<String, SleepStagerV3.Result> V3_CACHE = new java.util.LinkedHashMap<String, SleepStagerV3.Result>(32, 0.75f, true);      // access order: least recently used goes first
    static final int V3_CACHE_MAX = 16;

    static SleepStagerV3.Result v3Cached(List<byte[]> recs, long bed, long wake, List<double[]> h10, long[] luxT, double[] lux) {
        long lastTs = recs.isEmpty() ? 0 : R18Codec.ts(recs.get(recs.size() - 1));
        java.util.zip.Adler32 sum = new java.util.zip.Adler32();                // 0.120.0 (SL11c): + a checksum of every 64th record, so two captures with the same times never share an entry
        for (int i = 0; i < recs.size(); i += 64) { byte[] f = recs.get(i); if (f != null) sum.update(f, 0, f.length); }
        String key = bed + "|" + wake + "|" + recs.size() + "|" + lastTs + "|" + (h10 == null ? 0 : h10.size()) + "|" + (luxT == null ? 0 : luxT.length) + "|" + Long.toHexString(sum.getValue()) + "|" + Stager2Night.placement(wake);      // 0.150.0 N: (REVIEW149 NIT-5) + the strap position at the night (Stager2Night.placement, as forNight asks it): a position change inside one process stages the night again instead of keeping the old entry
        // was: String key = bed + "|" + wake + "|" + recs.size() + "|" + lastTs + "|" + (h10 == null ? 0 : h10.size()) + "|" + (luxT == null ? 0 : luxT.length) + "|" + Long.toHexString(sum.getValue());      // 0.150.0 N (was)
        synchronized (V3_CACHE) { SleepStagerV3.Result r = V3_CACHE.get(key); if (r != null) return r; }
        SleepStagerV3.Input in = SleepStagerV3.fromR18(recs, bed, wake, h10);
        in.luxT = luxT; in.lux = lux;
        SleepStagerV3.Result s2 = Stager2Night.forNight(recs, in);      // 0.149.0 S: STAGER2 on a strap-only wrist night (null: an H10 night, or the model / the night's inputs missing: V3 alone as before; RULE16: the placement guard); V3 below runs on every night
        try {                                                     // SL12 pulse strength (ln perfusion index from b106-109, usable seconds only): the optional vasomotor slot
            java.util.HashMap<Long, Double> pi = new java.util.HashMap<Long, Double>();
            for (PulseStrength.Second x : PulseStrength.perSecond(recs)) if (x.usable && !Double.isNaN(x.lnPi) && !Double.isInfinite(x.lnPi)) pi.put(x.ts, x.lnPi);
            if (pi.size() >= 600) { in.pulse = new double[in.ts.length]; for (int i = 0; i < in.ts.length; i++) { Double v = pi.get(in.ts[i]); in.pulse[i] = v != null ? v : Double.NaN; } }
        } catch (Throwable ignored) { }
        SleepStagerV3.Result r = SleepStagerV3.stage(in);
        if (s2 == Stager2Night.RULE16) Stager2Night.onsetOff(r);      // 0.149.0 S: placement guard: the strap was not on the wrist, so this V3 night gets no onset credit either (night rule 16's night)
        else if (s2 != null) r = Stager2Night.withWakeOf(s2, r);      // 0.149.0 S: H (coordinator, 22 Dec): STAGER2's stages and onset with this V3 run as the p60 wake mask, exactly rule 16's mask (V3 itself when it would not have driven the night)
        synchronized (V3_CACHE) { V3_CACHE.put(key, r); while (V3_CACHE.size() > V3_CACHE_MAX) V3_CACHE.remove(V3_CACHE.keySet().iterator().next()); }
        return r;
    }

    /** 0.121.0 (SLP60): the p60 rule on a night from the day log, staged as the Rest page stages it (records bed - 10 min .. end + 10 min, H10 beats, phone light; the
     *  same cache entry). Sets n's asleep, efficiency, WASO and woke (frame totals when V3's trees did not run). Returns V3's result (null when it could not run). Reads
     *  the day log and runs V3 (about a second a night, cached): call off the main thread. */
    static SleepStagerV3.Result stagerWake(Context c, SQLiteDatabase db, SleepNight.Night n) {
        if (n == null) return null;
        Stager2Night.remember(c);      // 0.149.0 S
        SleepStagerV3.Result v = null;
        if (V3_MAIN && n.endTs - n.bedTs >= 1800L) {
            try {
                List<byte[]> recs = new ArrayList<>();
                Cursor q = db.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(n.bedTs - 600L), String.valueOf(n.endTs + 600L)});
                try { while (q.moveToNext()) recs.add(q.getBlob(0)); } finally { q.close(); }
                Object[] lx = phoneLux(db, n.bedTs - 600L, n.endTs + 600L);
                List<double[]> h10 = null; try { h10 = H10Hrv.beatsBetween(c, n.bedTs - 600L, n.endTs + 600L); } catch (Throwable ignored) { }
                v = v3Cached(recs, n.bedTs, n.endTs, h10, (long[]) lx[0], (double[]) lx[1]);
            } catch (Throwable t) { v = null; }
        }
        SleepNight.applyStagerWake(n, v);
        return v;
    }

    /** Phone light readings (DayLog events 'phone', text lux=..;hpa=..) in [from, to] unix seconds: {times} and {lux}; never null. */
    static Object[] phoneLux(SQLiteDatabase db, long from, long to) {
        List<long[]> t = new ArrayList<>(); List<Double> v = new ArrayList<>();
        try {
            Cursor q = db.rawQuery("SELECT ms, text FROM events WHERE kind = 'phone' AND ms BETWEEN ? AND ? ORDER BY ms", new String[] {String.valueOf(from * 1000L), String.valueOf(to * 1000L)});
            try {
                while (q.moveToNext()) {
                    String tx = q.getString(1); if (tx == null || !tx.startsWith("lux=")) continue;
                    int e = tx.indexOf(';'); double lx;
                    try { lx = Double.parseDouble(tx.substring(4, e > 0 ? e : tx.length())); } catch (Exception ex) { continue; }
                    if (lx < 0) continue;
                    t.add(new long[] {q.getLong(0) / 1000L}); v.add(lx);
                }
            } finally { q.close(); }
        } catch (Throwable ignored) { }
        long[] ts = new long[t.size()]; double[] lx = new double[v.size()];
        for (int i = 0; i < ts.length; i++) { ts[i] = t.get(i)[0]; lx[i] = v.get(i); }
        return new Object[] {ts, lx};
    }

    private static int labelAt(List<SleepStager.Segment> segs, long t) {
        for (SleepStager.Segment s : segs) if (t >= s.start && t < s.end) return stageIndex(s.stage);
        return -1;
    }

    /** Zone edges in bpm for a maximum heart rate: round(max x 0.37, 0.575, 0.77, 0.91), i.e. 62, 96, 129, 152 at 167. */
    static int[] zoneEdges(int maxHr) {
        return new int[] {(int) Math.round(maxHr * 0.37), (int) Math.round(maxHr * 0.575), (int) Math.round(maxHr * 0.77), (int) Math.round(maxHr * 0.91)};
    }

    static int zoneOfHr(int hr, int maxHr) {
        int[] e = zoneEdges(maxHr);
        if (hr >= e[3]) return 4;
        if (hr >= e[2]) return 3;
        if (hr >= e[1]) return 2;
        if (hr >= e[0]) return 1;
        return 0;
    }

    /** 0.122.0 (B122-R): seconds in each of the five zones (zoneOfHr) of per-second records in time order (ts ascending, hr 0 = none, steps = the strap's counter): each heart
     *  rate over 30 is taken at its minute's walking-corrected value (MgCalibrations.walkHr; the minute's steps by MgCalibrations.MinuteSteps, UTC minutes). Pure. */
    static long[] zonesFor(long[] ts, int[] hr, int[] steps, int maxHr) {
        long[] z = new long[5]; int n = Math.min(ts.length, Math.min(hr.length, steps.length));
        MgCalibrations.MinuteSteps ms = new MgCalibrations.MinuteSteps(0L);
        for (int i = 0; i < n; i++) ms.feed(ts[i], steps[i]);
        for (int i = 0; i < n; i++) { if (hr[i] <= 30) continue; z[zoneOfHr((int) Math.round(MgCalibrations.walkHr(hr[i], ms.steps(ms.bucket(ts[i])))), maxHr)]++; }
        return z;
    }

    // ------------------------------------------------------------------ 0.140.0 (LIVETRUST): the pulse lock of the newest record (pure)
    static final int NO_B108 = Integer.MIN_VALUE;

    /** Byte 108 of a per-second record as int8, or NO_B108 when the record is missing or not a per-second record. */
    static int b108Of(byte[] rec) { return rec != null && R18Codec.isR18(rec) ? (int) (byte) rec[108] : NO_B108; }

    /** The words after the heart rate: '  \u00b7  pulse locked' (byte 108 != -128), '  \u00b7  estimate (moving)' (byte 108 == -128, pulse lock lost), '' when unknown. */
    static String lockTag(int b108) {
        if (b108 == NO_B108) return "";
        return b108 == -128 ? "  \u00b7  estimate (moving)" : "  \u00b7  pulse locked";
    }

    /** Review 140 (M5): the tag beside a LIVE heart rate (liveMs): only when the newest pulled record (recTs, unix s) is within 60 s of that live sample, else none. */
    static String liveLockTag(int b108, long liveMs, long recTs) { return recTs > 0L && Math.abs(liveMs / 1000L - recTs) <= 60L ? lockTag(b108) : ""; }

    // 0.145.0 DAILY begin
    /** D1: how far back load() looks for a locked second (2 h). */
    static final long LOCK_SCAN_S = 7200L;
    /** D1: seconds since the newest locked record: ts / lost newest first, n of them; 0 when the newest is locked, -1 when none is, -2 when n = 0 (unknown). */
    static long sinceLock(long[] ts, boolean[] lost, int n) {
        if (n <= 0) return -2L;
        for (int i = 0; i < n; i++) if (!lost[i]) return Math.max(0L, ts[0] - ts[i]);
        return -1L;
    }
    // was: /** D1: 0 normal (lock held, or lost 10 s or less), 1 estimate (10-30 s), 2 grey (over 30 s, or not held in the whole scan); -2 (no data) = 0. */      // 0.147.0 FIXM2 (was)
    /** M2: the settled rule with no motion known (the wrist counts as moving, no re-lock guard): 0 lock held now, 1 estimate (lost 1-30 s), 2 grey (over 30 s, or not held in the whole scan); -2 (no data) = 0. */      // 0.147.0 FIXM2
    // was: static int trustLevel(long sinceS) { if (sinceS == -2L) return 0; if (sinceS < 0) return 2; return sinceS <= 10L ? 0 : sinceS <= 30L ? 1 : 2; }      // 0.147.0 FIXM2 (was)
    static int trustLevel(long sinceS) { return trustLevel(sinceS, Double.NaN, Integer.MAX_VALUE); }      // 0.147.0 FIXM2
    // was: /** D1: the words after the heart rate: '  \u00b7  pulse locked' (held now), '' (lost 10 s or less), '  \u00b7  estimate' (10-30 s), '  \u00b7  estimate, pulse lock lost N s / N min' (over 30 s; over 2 h: '120+ min'). */      // 0.147.0 FIXM2 (was)
    /** M2 with no motion known: '  \u00b7  pulse locked' (held now), '  \u00b7  estimate' (lost 1-30 s), '  \u00b7  estimate, pulse lock lost N s / N min' (over 30 s; over 2 h: '120+ min'); '' unknown. */      // 0.147.0 FIXM2
    static String trustTag(long sinceS) {
        if (sinceS == -2L) return "";
        if (sinceS == 0L) return "  \u00b7  pulse locked";
        int lv = trustLevel(sinceS);
        if (lv == 0) return "";
        if (lv == 1) return "  \u00b7  estimate";
        String n = sinceS < 0 ? (LOCK_SCAN_S / 60L) + "+ min" : sinceS < 60L ? sinceS + " s" : (sinceS / 60L) + " min";
        return "  \u00b7  estimate, pulse lock lost " + n;
    }
    /** D1: beside a LIVE heart rate (liveMs) only when the newest record (recTs) is within 60 s of it (review 140 M5's rule), else ''. */
    static String liveTrustTag(long sinceS, long liveMs, long recTs) { return recTs > 0L && Math.abs(liveMs / 1000L - recTs) <= 60L ? trustTag(sinceS) : ""; }
    /** D1: grey the shown number (live: only when the newest record is within 60 s of the live sample). */
    static boolean greyHr(long sinceS, boolean live, long liveMs, long recTs) { if (live && !(recTs > 0L && Math.abs(liveMs / 1000L - recTs) <= 60L)) return false; return trustLevel(sinceS) == 2; }
    // was: static final String LOCK_INFO = "When the strap loses the pulse lock (movement), the number is the strap's held estimate. Against a chest strap it was within 5 bpm 88 % of the time in the first 10 s after losing lock, 71 % at 10-30 s and 55-62 % after that (33 h awake with a Polar H10, both halves).";      // 0.147.0 FIXS5 (was)
    static final String LOCK_INFO = lockInfo(CopyB.C ? 'C' : CopyB.B ? 'B' : 'A');      // 0.147.0 FIXS5: this copy's strap
    // 0.147.0 FIXS5 begin
    /** S5 (AUDIT-BODY S5, measured on the H10 chest-strap periods of HRCROSS, awake seconds with the lock lost, both halves (even / odd clock hour) within 2-6 points): the share within
     *  5 bpm of the chest strap by the time since the lock was lost, 1-10 / 11-30 / over 30 s: A 95 / 76 / 61 % (15.8 h), B 72 / 47 / 17 % (8.8 h), C 78 / 54 / 48 % (6.8 h).
     *  Strap B's tracker has no motion check (KALMAN 6, OBSERVED); that its firmware 50.35 is the cause is INFERRED ('probably'). Copy H (no strap) uses A's text. */
    static String lockInfo(char strap) {
        String p = strap == 'B' ? "72 % of the time in the first 10 s after losing lock, 47 % at 11-30 s and 17 % after that (9 h"
                : strap == 'C' ? "78 % of the time in the first 10 s after losing lock, 54 % at 11-30 s and 48 % after that (7 h"
                : "95 % of the time in the first 10 s after losing lock, 76 % at 11-30 s and 61 % after that (16 h";
        String s = "When the strap loses the pulse lock (movement), the number is the strap's held estimate. Against a chest strap (Polar H10) strap " + (strap == 'B' || strap == 'C' ? strap : 'A')
                + "'s number was within 5 bpm " + p + " awake with the lock lost, both halves).";
        if (strap == 'B') s += " Its heart-rate tracker has no motion check, so it reads high after losing the lock while moving (probably its older firmware, 50.35).";
        return s;
    }
    // 0.147.0 FIXS5 end
    // 0.147.0 FIXM2 begin
    /** M2: the settled rule's limits (VERIFY 7, HRCROSS R9 and AUDIT-BODY C1; H10 chest strap, both halves). */
    static final long STILL_LOST_S = 60L, EST_LOST_S = 30L, RELOCK_S = 10L, DYN_WIN_S = 60L;
    static final double STILL_G = 0.05, RELOCK_MOVE_G = 0.1;

    /** M2: the mean of the finite dyn_g values (g) of the records in (ts[0] - 60, ts[0]], newest first, n of them; NaN when there is none. */
    static double dyn60(long[] ts, float[] dyn, int n) {
        double s = 0; int c = 0;
        for (int i = 0; i < n && ts[i] > ts[0] - DYN_WIN_S; i++) { float v = dyn[i]; if (!Float.isNaN(v) && !Float.isInfinite(v)) { s += v; c++; } }
        return c > 0 ? s / c : Double.NaN;
    }

    /** M2: dyn_g from the 4 bytes substr(rec, 42, 4) (R18 f32 @41, little-endian, as R18Codec.f32); NaN when missing, not 4 bytes, or not finite. */
    static float dynOf(byte[] b) {
        if (b == null || b.length != 4) return Float.NaN;
        float v = Float.intBitsToFloat((b[0] & 0xff) | ((b[1] & 0xff) << 8) | ((b[2] & 0xff) << 16) | ((b[3] & 0xff) << 24));
        return Float.isInfinite(v) ? Float.NaN : v;
    }

    /** C1: the locked records in a row just before the newest, each 1 s after the one before (0 = the newest is the first locked second); counted up to RELOCK_S; -1 when the newest is lost or n = 0. */
    static int lockedRun(long[] ts, boolean[] lost, int n) {
        if (n <= 0 || lost[0]) return -1;
        int r = 0;
        while (r < RELOCK_S && r + 1 < n && !lost[r + 1] && ts[r] - ts[r + 1] == 1L) r++;
        return r;
    }

    /** M2: 0 normal (lock held; or lost STILL_LOST_S or less with dyn60 under STILL_G), 1 estimate (C1: locked with run under RELOCK_S and dyn60 at or over RELOCK_MOVE_G; or lost EST_LOST_S
     *  or less), 2 grey (the rest: lost over 30 s while moving, over 60 s, or no lock in the scan). sinceS -2 (no data) = 0. dyn60 NaN = not known: never still, no C1. */
    static int trustLevel(long sinceS, double dyn60, int run) {
        if (sinceS == -2L) return 0;
        if (sinceS < 0) return 2;
        if (sinceS == 0L) return run >= 0 && run < RELOCK_S && dyn60 >= RELOCK_MOVE_G ? 1 : 0;
        if (sinceS <= STILL_LOST_S && dyn60 < STILL_G) return 0;
        return sinceS <= EST_LOST_S ? 1 : 2;
    }

    /** M2: the words after the heart rate: '  \u00b7  pulse locked'; '  \u00b7  pulse lock lost N s, wrist still' (level 0 while lost); '  \u00b7  estimate, pulse lock just regained' (C1);
     *  '  \u00b7  estimate' (lost 30 s or less, moving); '  \u00b7  estimate, pulse lock lost N s / N min / 120+ min' (grey); '' unknown. */
    static String trustTag(long sinceS, double dyn60, int run) {
        if (sinceS == -2L) return "";
        int lv = trustLevel(sinceS, dyn60, run);
        if (sinceS == 0L) return lv == 0 ? "  \u00b7  pulse locked" : "  \u00b7  estimate, pulse lock just regained";
        if (lv == 0) return "  \u00b7  pulse lock lost " + sinceS + " s, wrist still";
        if (lv == 1) return "  \u00b7  estimate";
        String n = sinceS < 0 ? (LOCK_SCAN_S / 60L) + "+ min" : sinceS < 60L ? sinceS + " s" : (sinceS / 60L) + " min";
        return "  \u00b7  estimate, pulse lock lost " + n;
    }

    /** M2 on the newest record that load() read (d.nowSinceLock, d.nowDyn60, d.nowLockRun); 0 when d is null. */
    static int trustLevel(Data d) { return d == null ? 0 : trustLevel(d.nowSinceLock, d.nowDyn60, d.nowLockRun); }
    static String trustTag(Data d) { return d == null ? "" : trustTag(d.nowSinceLock, d.nowDyn60, d.nowLockRun); }
    /** M2 beside a LIVE heart rate (liveMs): only when the newest record is within 60 s of it (review 140 M5), else ''. */
    static String liveTrustTag(Data d, long liveMs) { return d != null && d.nowTs > 0L && Math.abs(liveMs / 1000L - d.nowTs) <= 60L ? trustTag(d) : ""; }
    /** M2: grey the shown number at level 2 (live: only when the newest record is within 60 s of the live sample). */
    static boolean greyHr(Data d, boolean live, long liveMs) { if (d == null) return false; if (live && !(d.nowTs > 0L && Math.abs(liveMs / 1000L - d.nowTs) <= 60L)) return false; return trustLevel(d) == 2; }

    /** M2 / S4: the level of EVERY record (ts ascending, at most one a second; lost = pulse lock lost (byte 108 or 109 = 0x80); dyn = f32 @41, NaN = none), each worked out exactly as
     *  load() works it out for its newest record: since = seconds since the newest locked record in (t - LOCK_SCAN_S, t] (-1 none), dyn60 over (t - 60, t], the locked run before it. Pure. */
    static int[] trustLevels(long[] ts, boolean[] lost, float[] dyn, int n) {
        int[] out = new int[Math.max(0, n)];
        long lastLock = Long.MIN_VALUE; int run = -1; double s = 0; int c = 0, lo = 0;
        for (int i = 0; i < n; i++) {
            float v = dyn[i]; if (!Float.isNaN(v) && !Float.isInfinite(v)) { s += v; c++; }
            while (ts[lo] <= ts[i] - DYN_WIN_S) { float w = dyn[lo]; if (!Float.isNaN(w) && !Float.isInfinite(w)) { s -= w; c--; } lo++; }
            if (!lost[i]) { run = i > 0 && !lost[i - 1] && ts[i] - ts[i - 1] == 1L && run >= 0 ? Math.min(run + 1, (int) RELOCK_S) : 0; lastLock = ts[i]; }
            else run = -1;
            long since = lastLock != Long.MIN_VALUE && lastLock > ts[i] - LOCK_SCAN_S ? ts[i] - lastLock : -1L;
            out[i] = trustLevel(since, c > 0 ? s / c : Double.NaN, run);
        }
        return out;
    }

    /** M2: the 60-s rule's text for the PULSE LOCK row (Explain), with this strap's measured share of seconds shown as measured that were more than 10 bpm off the chest strap
     *  (fixC harness, app classes on the HRCROSS H10 periods, even / odd clock hour: A 0.22 / 0.24 %, B 0.68 / 0.90 %, C 0.25 / 0.42 %; D1 had 0.29 / 0.25, 2.28 / 3.15, 0.82 / 1.37 %). */
    static final String TRUST_RULE = trustRule(CopyB.C ? 'C' : CopyB.B ? 'B' : 'A');
    /** FINAL (REVIEW-CODE-2 NIT-7): where the PULSE LOCK row's numbers (LOCK_INFO and TRUST_RULE) come from: his own H10 periods, measured with the settled rule and the re-lock guard
     *  (fixC / AUDIT-BODY harness, both halves); they differ from the older sheet (KNOWLEDGE 6), which had no re-lock guard. */
    static final String LOCK_MEASURED = "These numbers were measured on your own H10 periods (Dec 2026), with this rule and its re-lock guard.";
    static String trustRule(char strap) {
        return "The number shows as measured while the lock is held, and for up to 60 s after losing it while the wrist is still (average movement under 0.05 g over the last minute). "
                + "Moving, it is marked 'estimate' for the first 30 s and goes grey after that. For the first 10 s after the lock comes back while moving it is still marked 'estimate' "
                + "(the strap's number lags about 8 s). Against a chest strap (Polar H10, both halves) the seconds strap " + (strap == 'B' || strap == 'C' ? strap : 'A') + " showed as measured were more than 10 bpm off in "
                + (strap == 'B' ? "0.68-0.90 %" : strap == 'C' ? "0.25-0.42 %" : "0.22-0.24 %") + " of the time.";
    }
    // 0.147.0 FIXM2 end
    // 0.147.0 FIXS4 begin
    /** S4: the last 24 hours over trusted seconds only. n = trusted heart-rate seconds (hr over 30), leftOutS = heart-rate seconds the rule did not trust (estimate or grey). */
    static final class Day24 { long min, max, n, leftOutS; double mean = Double.NaN; long[] zones = new long[5];
        /** FINAL (main-session ZONE decision): the left-out seconds by zone, each at the minute's walking-corrected heart rate (MgCalibrations.walkHrLost: this strap's bias on lock-lost
         *  seconds), for the zone card's grey band 'estimate (lock lost)'. They add up to leftOutS. Display only: low / average / high and zones stay over trusted seconds. */
        long[] estZones = new long[5]; }

    /** S4 (pure): per-second records in time order (ts ascending, hr 0 = none, steps = the strap's counter, lost / dyn as trustLevels); records with ts >= from and heart rate over 30
     *  count: level 0 (trustLevels) -> low / average / high and its zone at the minute's walking-corrected value (zoneOfHr; S3: MgCalibrations.walkHrLost); any other level -> leftOutS.
     *  Records before from only feed the rule (time since lock, 60-s motion) and the steps. */
    static Day24 day24(long[] ts, int[] hr, int[] steps, boolean[] lost, float[] dyn, int n, long from, int maxHr) {
        Day24 r = new Day24(); int[] lv = trustLevels(ts, lost, dyn, n);
        MgCalibrations.MinuteSteps ms = new MgCalibrations.MinuteSteps(0L);
        for (int i = 0; i < n; i++) ms.feed(ts[i], steps[i]);
        long sum = 0, mn = Long.MAX_VALUE, mx = 0;
        for (int i = 0; i < n; i++) {
            int h = hr[i];
            if (ts[i] < from || h <= 30) continue;
            if (lv[i] != 0) { r.leftOutS++; r.estZones[zoneOfHr((int) Math.round(MgCalibrations.walkHrLost(h, ms.steps(ms.bucket(ts[i])), lost[i])), maxHr)]++; continue; }      // FINAL ZONE: the estimate band by zone (walking-corrected)
            sum += h; r.n++; if (h < mn) mn = h; if (h > mx) mx = h;
            r.zones[zoneOfHr((int) Math.round(MgCalibrations.walkHrLost(h, ms.steps(ms.bucket(ts[i])), lost[i])), maxHr)]++;      // 0.147.0 FIXS3: this strap's walking bias, lock-lost seconds only
        }
        if (r.n > 0) { r.mean = sum / (double) r.n; r.min = mn; r.max = mx; }
        return r;
    }

    /** FINAL (main-session ZONE decision): the zone card's grey band for the left-out seconds (name, then why). */
    static final String EST_BAND_NAME = "Estimate", EST_BAND_WHY = "(lock lost)", EST_BAND = "estimate (lock lost)";      // FINAL N2 (REVIEW-FINAL): not 'moving': the band also holds still seconds with the lock lost over 60 s (held A: 1.5 h of them 'resting'; was 'estimate (moving, lock lost)')
    /** FINAL ZONE: the line under the grey band: the left-out time by zone at the walking-corrected heart rate, and that it is not counted in the zones or low / average / high; '' when
     *  there is none. strap = this copy's strap letter (its walking correction is named). Pure. */
    static String estZoneLine(long[] est, char strap) {
        if (est == null) return "";
        long tot = 0; for (long v : est) tot += v; if (tot <= 0L) return "";
        String[] nm = { "resting", "easy", "steady", "hard", "all out" }; StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5 && i < est.length; i++) if (est[i] > 0L) b.append(b.length() == 0 ? "" : ", ").append(nm[i]).append(' ').append(hm(est[i] / 3600.0));
        return "Grey: " + hm(tot / 3600.0) + " " + EST_BAND + ", left out of the zones above and of low / average / high. At its heart rate with this strap's walking correction (minus about "
                + Math.round(MgCalibrations.walkBias(strap)) + " bpm in walking minutes with the lock lost) it was " + b + ".";
    }

    /** S4: the footnote under the 24-hour numbers: 'N min of estimates left out' (under an hour) / 'N.N h of estimates left out'; '' when none. */
    static String leftOutNote(long s) {
        if (s <= 0L) return "";
        return s < 3600L ? Math.max(1L, Math.round(s / 60.0)) + " min of estimates left out" : String.format(Locale.UK, "%.1f h of estimates left out", s / 3600.0);
    }

    /** FINAL (REVIEW-CODE-2 NIT-8): the 24-h row / Today strip when every heart-rate second of the 24 h was left out (no trusted low / average / high): a dash with the note. Pure. */
    static String allLeftOut(long s) { return "\u2014 (" + leftOutNote(s) + ")"; }

    private static final Object D24_LOCK = new Object();
    private static String d24Key;
    private static Day24 d24;

    /** S4 (database, worker thread): the records of [newest - 24 h - LOCK_SCAN_S, newest] (the earlier 2 h only feed the rule) with the lock bytes and dyn_g (substr of rec, read only);
     *  the result is kept while newest, the maximum heart rate and the record count stay the same (load() runs every minute, records arrive about every 30 min). */
    static Day24 day24(SQLiteDatabase db, long newest, int maxHr) {
        long from = newest - 86400L, scan = from - LOCK_SCAN_S; long cnt = 0;
        Cursor q = db.rawQuery("SELECT COUNT(*) FROM r18 WHERE ts >= ? AND ts <= ?", new String[] {String.valueOf(scan), String.valueOf(newest)});
        try { if (q.moveToFirst()) cnt = q.getLong(0); } finally { q.close(); }
        String key = newest + "|" + maxHr + "|" + cnt;
        synchronized (D24_LOCK) { if (key.equals(d24Key) && d24 != null) return d24; }
        q = db.rawQuery("SELECT ts, hr, steps, substr(rec, 109, 2), substr(rec, 42, 4) FROM r18 WHERE ts >= ? AND ts <= ? ORDER BY ts", new String[] {String.valueOf(scan), String.valueOf(newest)});
        int m = Math.max(0, q.getCount()); long[] zt = new long[m]; int[] zh = new int[m], zs = new int[m]; boolean[] zl = new boolean[m]; float[] zd = new float[m]; int k = 0;
        try {
            while (k < m && q.moveToNext()) {
                zt[k] = q.getLong(0); zh[k] = q.getInt(1); zs[k] = q.getInt(2);
                byte[] b = q.isNull(3) ? null : q.getBlob(3); zl[k] = b != null && b.length == 2 && ((b[0] & 0xff) == 0x80 || (b[1] & 0xff) == 0x80);
                zd[k] = dynOf(q.isNull(4) ? null : q.getBlob(4)); k++;
            }
        } finally { q.close(); }
        Day24 r = day24(zt, zh, zs, zl, zd, k, from, maxHr);
        synchronized (D24_LOCK) { d24Key = key; d24 = r; }
        return r;
    }
    // 0.147.0 FIXS4 end

    // 0.145.0 DAILY end
    // ------------------------------------------------------------------ database wrapper (call off the main thread)
    static Data load(Context c, int maxHr, double goalH) {
        Stager2Night.remember(c);      // 0.149.0 S: the context for STAGER2's model file
        RingRules.read(c);                                                   // 0.123.0: the Research switch (Recovery v1) before any recovery is worked out
        Data d = new Data();
        List<TodayModel.NightStat> earlier = DayLog.nightStats(c);          // 0.113.0: once per refresh (it ran twice: inside today() and for the last seven nights below)
        d.day = DayLog.today(c, maxHr, goalH, new ArrayList<TodayModel.NightStat>(earlier));      // a copy: the Day keeps its list, d.nights gets the current night added below
        try {
            SQLiteDatabase db = DayLog.db(c);
            long newest = 0;
            Cursor q = db.rawQuery("SELECT MAX(ts) FROM r18", null);
            if (q.moveToFirst()) newest = q.getLong(0);
            q.close();
            d.nowTs = newest;
            if (newest > 0) {
                q = db.rawQuery("SELECT hr, rec FROM r18 WHERE ts = ?", new String[] {String.valueOf(newest)});
                if (q.moveToFirst()) { d.nowHr = q.getInt(0); d.nowB108 = b108Of(q.getBlob(1)); }      // 0.140.0 (LIVETRUST): and its pulse lock byte
                q.close();      // 0.145.0 DAILY: D1: the last LOCK_SCAN_S seconds, newest first (bytes 108-109; read only)
                // was: q = db.rawQuery("SELECT ts, substr(rec, 109, 2) FROM r18 WHERE ts > ? ORDER BY ts DESC", new String[] {String.valueOf(newest - LOCK_SCAN_S)});      // 0.145.0 DAILY      // 0.147.0 FIXM2 (was)
                q = db.rawQuery("SELECT ts, substr(rec, 109, 2), substr(rec, 42, 4) FROM r18 WHERE ts > ? ORDER BY ts DESC", new String[] {String.valueOf(newest - LOCK_SCAN_S)});      // 0.147.0 FIXM2: + dyn_g (f32 @41), read only
                // was: { long[] lt = new long[q.getCount()]; boolean[] ll = new boolean[lt.length]; int kk = 0; while (kk < lt.length && q.moveToNext()) { byte[] b = q.isNull(1) ? null : q.getBlob(1); lt[kk] = q.getLong(0); ll[kk] = b != null && b.length == 2 && ((b[0] & 0xff) == 0x80 || (b[1] & 0xff) == 0x80); kk++; } d.nowSinceLock = sinceLock(lt, ll, kk); }      // 0.145.0 DAILY      // 0.147.0 FIXM2 (was)
                { long[] lt = new long[q.getCount()]; boolean[] ll = new boolean[lt.length]; float[] ld = new float[lt.length]; int kk = 0; while (kk < lt.length && q.moveToNext()) { byte[] b = q.isNull(1) ? null : q.getBlob(1); lt[kk] = q.getLong(0); ll[kk] = b != null && b.length == 2 && ((b[0] & 0xff) == 0x80 || (b[1] & 0xff) == 0x80); ld[kk] = dynOf(q.isNull(2) ? null : q.getBlob(2)); kk++; } d.nowSinceLock = sinceLock(lt, ll, kk); d.nowDyn60 = kk > 0 ? dyn60(lt, ld, kk) : Double.NaN; d.nowLockRun = lockedRun(lt, ll, kk); }      // 0.147.0 FIXM2
                q.close();
                // was: // zones, min, mean and max over the last 24 h (0.122.0: every record, for the steps of each minute; zones walking-corrected by zonesFor)      // 0.147.0 FIXS4 (was)
                // was: q = db.rawQuery("SELECT ts, hr, steps FROM r18 WHERE ts >= ? ORDER BY ts", new String[] {String.valueOf(newest - 86400L)});      // 0.147.0 FIXS4 (was)
                // was: int nr = q.getCount(); long[] zt = new long[Math.max(0, nr)]; int[] zh = new int[zt.length], zs = new int[zt.length]; int k = 0;      // 0.147.0 FIXS4 (was)
                // was: long sum = 0, cnt = 0, mn = Long.MAX_VALUE, mx = 0;      // 0.147.0 FIXS4 (was)
                // was: while (q.moveToNext() && k < zt.length) {      // 0.147.0 FIXS4 (was)
                    // was: zt[k] = q.getLong(0); int h = q.getInt(1); zh[k] = h; zs[k] = q.getInt(2); k++;      // 0.147.0 FIXS4 (was)
                    // was: if (h <= 30) continue;      // 0.147.0 FIXS4 (was)
                    // was: sum += h; cnt++;      // 0.147.0 FIXS4 (was)
                    // was: if (h < mn) mn = h;      // 0.147.0 FIXS4 (was)
                    // was: if (h > mx) mx = h;      // 0.147.0 FIXS4 (was)
                // was: }      // 0.147.0 FIXS4 (was)
                // was: q.close();      // 0.147.0 FIXS4 (was)
                // was: if (k < zt.length) { zt = java.util.Arrays.copyOf(zt, k); zh = java.util.Arrays.copyOf(zh, k); zs = java.util.Arrays.copyOf(zs, k); }      // 0.147.0 FIXS4 (was)
                // was: d.zoneSec = zonesFor(zt, zh, zs, maxHr);      // 0.147.0 FIXS4 (was)
                // was: if (cnt > 0) { d.hr24Mean = sum / (double) cnt; d.hr24Min = mn; d.hr24Max = mx; }      // 0.147.0 FIXS4 (was)
                // 0.147.0 FIXS4 begin
                // S4: low / average / high and zones over the trusted seconds of the last 24 h (the M2 rule, level 0), read with the lock bytes and dyn_g (read only; kept while newest and the count stay)
                try { Day24 z = day24(db, newest, maxHr); d.zoneSec = z.zones; d.hr24LeftOutS = z.leftOutS; d.zoneEstSec = z.estZones; if (z.n > 0) { d.hr24Mean = z.mean; d.hr24Min = z.min; d.hr24Max = z.max; } } catch (Throwable ignored) { }
                // 0.147.0 FIXS4 end
            }
            // stages for the latest night
            if (d.day != null && d.day.night != null) {
                SleepNight.Night n = d.day.night;
                q = db.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts",
                        new String[] {String.valueOf(n.bedTs - 600L), String.valueOf(n.endTs + 600L)});
                List<byte[]> recs = new ArrayList<>();
                while (q.moveToNext()) recs.add(q.getBlob(0));
                q.close();
                Object[] lx = phoneLux(db, n.bedTs - 600L, n.endTs + 600L);                          // 0.119.0 (SL11): V3 inputs beyond R18
                List<double[]> h10 = null; try { h10 = H10Hrv.beatsBetween(c, n.bedTs - 600L, n.endTs + 600L); } catch (Throwable ignored) { }
                stagesFor(recs, n.bedTs, n.endTs, d, h10, (long[]) lx[0], (double[]) lx[1], n);          // 0.121.0: the p60 rule on the night (DayLog.today applied it already: same V3, cached)
                d.day.sleepPct = 100.0 * (n.tstH + d.day.napH) / goalH;
                TodayModel.refreshNight(d.day);                                                         // 0.122.0: stat, SpO2, resting rate, recovery from the p60 night (= DayLog.today's)
                d.spo2Windows = n.spo2Windows;                                                          // 0.122.0: the night's own windows (asleep seconds, Spo2's rule)
            }
            // last seven nights
            d.nights = earlier;                                                // 0.113.0: the same nightStats result as today() used
            if (d.day != null && d.day.night != null) {
                // was: TodayModel.NightStat cur = TodayModel.statOf(d.day.night, d.day.spo2);      // 0.141.0 SLEEPPOLISH (was)
                TodayModel.NightStat cur = TodayModel.latestStat(d.day.night, d.day.spo2);      // 0.141.0 SLEEPPOLISH (D): the ring's last night with its breathing share, as Today's
                if (d.day.nowStat != null) { cur.deepMin = d.day.nowStat.deepMin; cur.remMin = d.day.nowStat.remMin; cur.lightMin = d.day.nowStat.lightMin; cur.wakeMin = d.day.nowStat.wakeMin; }      // 0.123.0
                d.nights.add(cur);
            }
            try { if (newest > 0) d.breath = dayBreath(db, newest, DayLog.nowMs() / 1000L); } catch (Throwable ignored) { }      // 0.141.0 (DAYLIVE)
            try { if (newest > 0) d.stress = StressModel.load(db, newest, d.nights); } catch (Throwable ignored) { }      // 0.53.0
            d.stressV2 = d.stress;                                             // 0.123.0: version 2 kept for VO2 max's still baseline
            if (RingRules.STRESS_V3 && newest > 0) {                           // 0.123.0: stress version 3 drives the ring, the page and Fatigue's day stress
                try { d.stress3 = StressV3.load(db, newest, d.nights); d.stress = StressV3.asV2(d.stress3); } catch (Throwable ignored) { d.stress3 = null; d.stress = d.stressV2; }
            }
            d.stressSrc = d.stress3 != null ? new StressSource.V3(d.stress3) : new StressSource.V2(d.stressV2, java.util.TimeZone.getDefault());
            java.util.Arrays.fill(d.lastSeven, Double.NaN);
            Collections.sort(d.nights, new Comparator<TodayModel.NightStat>() {
                @Override public int compare(TodayModel.NightStat a, TodayModel.NightStat b) { return Long.compare(a.bed, b.bed); }
            });
            try { d.alert = AlertWatch.current(c, d.nights); } catch (Throwable ignored) { }      // 0.56.0: Heart Watch
            try { rings(c, db, d, maxHr, goalH, newest); } catch (Throwable ignored) { }      // 0.123.0 (RINGBUILD)
            if (!d.nights.isEmpty()) {
                long lastDay = dayIndex(d.nights.get(d.nights.size() - 1).bed);
                for (TodayModel.NightStat s : d.nights) {
                    int slot = 6 - (int) (lastDay - dayIndex(s.bed));
                    if (slot >= 0 && slot < 7) { d.lastSeven[slot] = s.tstH; d.lastSevenBed[slot] = s.bed; }
                }
                for (int i = 0; i < 7; i++) d.lastSevenBed[i] = dayNoon(lastDay - (6 - i));      // 0.122.0 (F8): every slot labelled by its own evening (the bed's date, after midnight the day before)
            }
        } catch (Throwable ignored) { }
        d.readings = readings(c);
        return d;
    }

    /** 0.141.0 (DAYLIVE): today's still-stretch breathing (DayBreath) from the per-second records of the 24 h ending at newest, read as DayLog.today reads them (read-only).
     *  The kept result is used while the newest record and the local day are the same (load runs every 60 s, records arrive about every 30 min). Call off the main thread. */
    static DayBreath.Result dayBreath(SQLiteDatabase db, long newest, long nowSec) {
        DayBreath.Result r = DayBreath.cached(newest, nowSec, DayBreath.LONDON);
        if (r != null) return r;
        DayBreath.Acc acc = new DayBreath.Acc();
        Cursor q = db.rawQuery("SELECT rec FROM r18 WHERE ts >= ? AND ts <= ? ORDER BY ts", new String[] {String.valueOf(newest - DayBreath.SPAN_S - DayBreath.WIN), String.valueOf(newest)});
        try { while (q.moveToNext()) acc.add(q.getBlob(0)); } finally { q.close(); }
        return DayBreath.keep(acc.result(newest, nowSec, DayBreath.LONDON));
    }

    // ------------------------------------------------------------------ 0.123.0 (RINGBUILD): the rings in the Rest layout (worker thread)
    /** The day-load history (closed days; a back-fill runs on its own thread), Recovery v2's last 30 nights, Fatigue v2's last 14 days and the lane-ring models. d.nights sorted. */
    static void rings(Context c, SQLiteDatabase db, Data d, int maxHr, double goalH, long newest) {
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        try { DayLoad.refresh(c, db, newest, d.nights, d.stressSrc, d.stress3, maxHr); } catch (Throwable ignored) { }
        try { d.dayLoads = DayLoad.rows(db, DayLoad.shift(TodayModel.dayStartOf(Math.max(1L, newest)), -DayLoad.BACKFILL_DAYS)); } catch (Throwable ignored) { }
        // Recovery v2: the last 30 nights, each against the nights before it; the day before's effort and stress (shown, not counted) from the day-load history
        try {
            List<RecoveryV2.Night> rn = RecoveryV2.ofAll(d.nights);
            for (RecoveryV2.Night n : rn) for (DayLoad.Row r : d.dayLoads) if (n.bed >= r.day && n.bed < r.day + 86400L) { n.effortBefore = r.effort; n.stressBefore = r.stressMean; }
            d.recNights = RecoveryV2.ring(rn, REC_NIGHTS);
        } catch (Throwable ignored) { }
        // Fatigue v2: the last 14 days, each at this clock time, from what was known then
        try {
            if (d.day != null && d.day.newestTs > 0) {
                FatigueV2.Input in = new FatigueV2.Input();
                for (TodayModel.NightStat s : d.nights) in.nights.add(FatigueV2.Night.of(s, s.end, s.deepMin, s.remMin));
                in.days = DayLoad.fatDays(d.dayLoads, d.day);
                in.stress = new DayLoad.StressHistory(d.dayLoads, d.stressSrc, tz);
                in.goalH = goalH > 0 ? goalH : d.day.sleepGoalH;                 // the app's own Sleep goal setting
                in.nowTs = d.day.newestTs; in.wakeTs = d.day.night != null ? d.day.night.endTs : 0L; in.tz = tz;
                d.fat = FatigueV2.days(in, FAT_DAYS);
            }
        } catch (Throwable ignored) { d.fat = null; }
        try { if (!d.recNights.isEmpty()) d.rings[0] = LaneRingLayout.recovery(d.recNights, REC_NIGHTS, tz); } catch (Throwable ignored) { }
        try { if (d.day != null && d.day.newestTs > 0) d.rings[1] = LaneRingLayout.effort(d.day, tz); } catch (Throwable ignored) { }
        try { if (d.stressSrc != null && d.stressSrc.dayStart() > 0) d.rings[4] = LaneRingLayout.stress(d.stressSrc, tz); } catch (Throwable ignored) { }
        try { if (d.fat != null) d.rings[5] = LaneRingLayout.fatigue(d.fat, d.day.newestTs, tz); } catch (Throwable ignored) { }
        try { d.rings[6] = LaneRingLayout.heartWatch(d.alert, newest, tz); } catch (Throwable ignored) { }
    }

    /** 0.53.1: the full Data of an EARLIER night (night numbers, stages, the shape of it, SpO2) for the pager on the Rest page; everything else is shared with [base]. Reads the day log: call off the main thread.
     *  [bed] is the NightStat.bed of the night (the start of its sleep cluster). Returns null when the night cannot be rebuilt. */
    static Data forNight(Context c, Data base, long bed, double goalH) {
        Stager2Night.remember(c);      // 0.149.0 S
        try {
            SQLiteDatabase db = DayLog.db(c);
            Cursor q = db.rawQuery("SELECT ts FROM r18 WHERE state = 2 AND ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(bed - 3600L), String.valueOf(bed + 24 * 3600L)});
            List<Long> tl = new ArrayList<>(); while (q.moveToNext()) tl.add(q.getLong(0)); q.close();
            long[] st = new long[tl.size()]; for (int i = 0; i < st.length; i++) st[i] = tl.get(i);
            long[] cc = null; for (long[] x : SleepNight.clusters(st, DayLog.gapStates(db))) if (Math.abs(x[0] - bed) <= 3600L) { cc = x; break; }
            if (cc == null) return null;
            q = db.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 600L)});
            List<byte[]> recs = new ArrayList<>(); while (q.moveToNext()) recs.add(q.getBlob(0)); q.close();
            SleepNight.Night n = SleepNight.analyse(recs); if (n == null) return null;
            Data d = new Data(); d.nowHr = base.nowHr; d.nowTs = base.nowTs; d.nowB108 = base.nowB108; d.zoneSec = base.zoneSec; d.hr24Min = base.hr24Min; d.hr24Max = base.hr24Max; d.hr24Mean = base.hr24Mean;
            d.nowSinceLock = base.nowSinceLock;      // 0.145.0 DAILY: D1: carried with the newest record
            d.nowDyn60 = base.nowDyn60; d.nowLockRun = base.nowLockRun;      // 0.147.0 FIXM2: carried with the newest record
            d.hr24LeftOutS = base.hr24LeftOutS;      // 0.147.0 FIXS4: with the 24-h stats
            d.zoneEstSec = base.zoneEstSec;      // 0.147.0 FINALZONE: the zone card's estimate band, with the 24-h stats
            d.lastSeven = base.lastSeven; d.lastSevenBed = base.lastSevenBed; d.nights = base.nights; d.stress = base.stress; d.readings = base.readings;
            d.stressV2 = base.stressV2; d.stress3 = base.stress3; d.stressSrc = base.stressSrc; d.dayLoads = base.dayLoads; d.recNights = base.recNights; d.fat = base.fat;      // 0.123.0
            System.arraycopy(base.rings, 0, d.rings, 0, d.rings.length);
            d.breath = base.breath;                                                                    // 0.141.0 (DAYLIVE)
            TodayModel.Day dy = new TodayModel.Day(); dy.sleepGoalH = goalH; dy.maxHr = base.day != null ? base.day.maxHr : 167; dy.night = n; dy.spo2 = n.spo2; dy.napH = 0; dy.sleepPct = 100.0 * n.tstH / goalH;
            d.day = dy; d.spo2Windows = n.spo2Windows;                                                 // 0.122.0: the night's own SpO2 (Spo2's rule over asleep seconds)
            q = db.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(n.bedTs - 600L), String.valueOf(n.endTs + 600L)});
            List<byte[]> nr = new ArrayList<>(); while (q.moveToNext()) nr.add(q.getBlob(0)); q.close();
            Object[] lx = phoneLux(db, n.bedTs - 600L, n.endTs + 600L);                              // 0.119.0 (SL11)
            List<double[]> h10 = null; try { h10 = H10Hrv.beatsBetween(c, n.bedTs - 600L, n.endTs + 600L); } catch (Throwable ignored) { }
            stagesFor(nr, n.bedTs, n.endTs, d, h10, (long[]) lx[0], (double[]) lx[1], n);            // 0.121.0: the p60 rule (asleep, efficiency, WASO, woke; stages follow)
            dy.sleepPct = 100.0 * n.tstH / goalH;
            dy.spo2 = n.spo2; d.spo2Windows = n.spo2Windows; dy.restingHr = n.hrLow5;                  // 0.122.0: the vitals followed the p60 mask
            return d;
        } catch (Throwable t) { return null; }
    }

    static long dayIndex(long unix) {
        return (unix + new java.util.GregorianCalendar().getTimeZone().getOffset(unix * 1000L) / 1000L - 12 * 3600L) / 86400L;
    }

    /** 0.122.0 (F8): unix seconds of local noon of the day dayIndex names (the evening a slot of YOUR LAST SEVEN stands for). */
    static long dayNoon(long dayIdx) {
        long t = dayIdx * 86400L + 12 * 3600L;
        return t - new java.util.GregorianCalendar().getTimeZone().getOffset(t * 1000L) / 1000L;
    }

    // ------------------------------------------------------------------ ECG readings saved by the app
    /** 0.67.0: parsed report heads, keyed name|lastModified|length (a report never changes once written), so the 16 KB read per file happens once per file, not once per refresh. */
    private static final java.util.HashMap<String, String[]> READ_CACHE = new java.util.HashMap<>();

    static List<Reading> readings(Context c) {
        List<Reading> out = new ArrayList<>();
        File dir = c.getExternalFilesDir(null);
        if (dir == null) return out;
        File[] all = dir.listFiles();
        if (all == null) return out;
        for (File f : all) {
            String n = f.getName();
            if (!(n.startsWith("ecg_report_") && n.endsWith(".html"))) continue;
            String key = n + "|" + f.lastModified() + "|" + f.length();
            String[] row;
            synchronized (READ_CACHE) { row = READ_CACHE.get(key); }
            if (row == null) {
                row = parseReading(f);
                synchronized (READ_CACHE) { READ_CACHE.put(key, row); }
            }
            if (row[0] == null) continue;                          // a fragment (late tail), not a reading
            Reading r = new Reading();
            r.file = f;
            r.timeMs = Long.parseLong(row[0]);
            r.when = row[1];
            r.hr = row[2]; r.hrv = row[3]; r.rhythm = row[4]; r.grade = row[5];
            out.add(r);
        }
        Collections.sort(out, new Comparator<Reading>() {
            @Override public int compare(Reading a, Reading b) { return Long.compare(b.timeMs, a.timeMs); }
        });
        return out;
    }

    /** One report file to {timeMs, when, hr, hrv, rhythm, grade}; row[0] == null when the file is a fragment. */
    private static String[] parseReading(File f) {
        String n = f.getName();
        long t = f.lastModified();
        try {
            long unix = Long.parseLong(n.substring("ecg_report_".length(), n.length() - ".html".length()));
            if (unix >= 1672531200L && unix <= 1924992000L) t = unix * 1000L;
        } catch (Exception ignored) { }
        String head = readHead(f, 16000);
        int tot = fragmentSeconds(head);                           // 0.15.2: the late tail of a reading ("0 of 3 seconds"): not a reading
        if (tot >= 0 && tot < 20) return new String[] {null, null, null, null, null, null};
        String hr = meta(head, "ecg-hr"), hrv = meta(head, "ecg-hrv"), rh = meta(head, "ecg-rhythm"), gr = meta(head, "ecg-grade");
        return new String[] {
            String.valueOf(t),
            new SimpleDateFormat("EEE d MMM, HH:mm", Locale.UK).format(new Date(t)),
            hr != null ? hr : "-", hrv != null ? hrv : "-", rh != null ? rh : "-", gr != null ? gr : "-"
        };
    }

    /** Total seconds a report says it covers ("54 of 61 seconds", "for 40 of 62 seconds"), or -1 when the text is not there. Pure. */
    static int fragmentSeconds(String head) {
        Matcher m = Pattern.compile("(\\d+) of (\\d+) seconds").matcher(head == null ? "" : head);
        if (!m.find()) return -1;
        try { return Integer.parseInt(m.group(2)); } catch (Exception e) { return -1; }
    }

    private static String readHead(File f, int max) {
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                byte[] b = new byte[max];
                int n = in.read(b);
                return n <= 0 ? "" : new String(b, 0, n, "UTF-8");
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return "";
        }
    }

    private static String meta(String head, String name) {
        Matcher m = Pattern.compile("<meta\\s+name=\"" + Pattern.quote(name) + "\"\\s+content=\"([^\"]*)\"").matcher(head);
        return m.find() ? m.group(1) : null;
    }

    // ------------------------------------------------------------------ formatting helpers
    static String hm(double hours) {
        if (Double.isNaN(hours)) return "\u2014";
        int m = (int) Math.round(hours * 60.0);
        return (m / 60) + "h " + String.format(Locale.UK, "%02d", m % 60) + "m";
    }

    static String hmShort(long seconds) {
        int m = (int) Math.round(seconds / 60.0);
        return (m / 60) + ":" + String.format(Locale.UK, "%02d", m % 60);
    }
}
