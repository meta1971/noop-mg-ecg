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
 // was: * sleep, because the totals then cover only the logged part. NO sleep stages: state UP means arm movement while      // 0.144.0 TEXTS (was)
 * sleep, because the totals then cover only the logged part. NO sleep stages: state UP starts after a whole-body movement      // 0.144.0 TEXTS
 // was: * lying down (heart rate and posture stay as in sleep), not standing, and no staging method has been validated      // 0.144.0 TEXTS (was)
 * and holds at least 13.5 min before sleep resumes (10.5 before awake; heart rate mostly as in sleep), and no staging method has been validated      // 0.144.0 TEXTS
 * here. RESEARCH ONLY.
 */
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) display only: the lowest and highest skin temperature count from 90 min after bed and need 2 h asleep (the lowest was over 5 C under the median on 40 of 82 nights: the skin warming up). The median, the only one stored, is unchanged.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) REVIEW149 MUST-1, night rule 18: staged() shows every second the sleep-start credit added (M_ONSET / M_ONSET_GAP) as light sleep, on every night, hatched unless the stager's own label is light; on his 7 V3 + H10 nights the stager's label had put 79 % of those minutes in deep (61.9 of 78.5 min; wav2sleep scored 13 % of those epochs deep). Sleep time, WASO, woke, the vitals and the mask are unchanged; only the stage split of the credited minutes moves.
// FILE VERSION 0.149.0 (21 Dec 2026): (S) H (coordinator, 22 Dec): on a STAGER2 night applyStagerWake takes the p60 wake mask from its V3 run (Stager2Night.wakeOf), exactly rule 16's mask; staged() keeps STAGER2's labels inside sleep. Placement guard: onsetCredit credits nothing on a night Stager2Night marked (strap not on the wrist).
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (N3, agent NORMSBODY) EFF_NOTE / EFF_SHORT: what the efficiency figure counts from (stillness, not lights out) and the sleep-lab figures (Mitterling 2015). Text only: no night value or rule changes.
// FILE VERSION 0.149.0 (21 Dec 2026): (O) night rule 17, the SLEEP-ONSET FRAME (agent W2S option 1; ledger: the strap calls SLEEP only after >= 630 s in state 1 with <= 9 s of dyn_g > 0.05 g in the previous 600 s, A855.2 / A921): applyStagerWake also credits as asleep the quiet seconds before the frame's first SLEEP second when the night's stager gives P(asleep) = 1 - P(wake) >= 0.60, walking back epoch by epoch from the first SLEEP and stopping at the first epoch that fails, never before bed (onsetCredit; mask codes M_ONSET / M_ONSET_GAP, undone on every call). They count in tstH / effPct, the stages (staged) and firstSleepTs (sleep start, now the run's first second; firstSleepFrameTs keeps the frame's); WASO, its second half and woke still run from the frame's first sleep and the vitals stay over the frame + p60 seconds, so nothing else in the night changes. W2S, 8 H10 nights: the app's onset ran 10.8 min (median) after wav2sleep's, raw V3 within 0.5 min.
// FILE VERSION 0.146.0 (18 Dec 2026): (SPO2NIGHT) item A8, display only: vitals() also keeps Spo2Night.lines over the same asleep window seconds as Spo2.windows (Night.spo2Night: per-window levels, codes, flags, the night median and spread, one plain line for the Rest SpO2 card). Spo2.windows / summarize, every stored, exported or golden number unchanged; nothing stored.
// FILE VERSION 0.144.0 (17 Dec 2026): (REVIEWFIX) words only (review 144): describe() says the strap waits at least 10.5 min of stillness (as SETTLE_NOTE).
// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) words only: state UP starts after a whole-body movement and holds at least 13.5 min before sleep resumes (10.5 before awake) (class comment, describe() 'up N min', the Series comment); SETTLE_NOTE 'at least 10.5 minutes' (the strap's state-1-to-2 wait: 21 ticks of 30 s). No value changes.
// FILE VERSION 0.144.0 (17 Dec 2026): (RULE16) night rule 16 (DayLog.NIGHT_RULE 16, RhythmData.REST_RULE 6), agent deepsleep 17 Dec: the 0.32.0 credit of a non-SLEEP stretch between the first and last SLEEP second drops the 30-min cap (span < CREDIT_MAX_S = NIGHT_JOIN_S, 3 h), allows at most min(5 %, 90 s) walking seconds (byte 63 > 0) and compares its median byte-22 heart rate with the LOCAL sleep heart rate + 3 bpm (median of SLEEP seconds within 1,800 s either side, >= 300 values, else the night's SLEEP median; was the night's SLEEP median + 6). On his 78 nights (Java harness, after the p60 stager): 11 nights change (10 up, 1 down), +5.4 min a night on average, max +68.5 min. Nothing else in the file changes.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141 N3: BR_NIGHT_CHECK says whose beats were checked against what: 'the method was checked on public recordings (chest ECG beats) against a breathing sensor: 96 % within 1 a minute; on your H10 nights it matched the chest strap's beats in 98 %' (the 96 % is the method on other people's chest-ECG beats, est2 95.8 %; on his optical beats the check was against the H10's beats, 97.8 %; both numbers unchanged). Its users (DayBreath.HOW, Explain) reworded to fit. Text only; no value, rule or stored field changes.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) night rule 15 (DayLog.NIGHT_RULE 15), NIGHTBR167 ADOPT M1 (pre-registered, his 7 scored H10 nights) + the B164 PhysioNet benchmark (real respiration reference). Per 5-min window of breathAll's grid the OPTICAL estimate is now BreathEst.opticalWindowF2 (the same gate-ok asleep intervals, 20 % local filter, count and gap rules and Welch spectrum; the peak picked on power x f^2 in bins 10 .. min(0.45 Hz, 0.45 x the window's heart rate), i.e. 4.7 a minute up to 0.45 x HR; CLEAR = peak / median > 8 and not the band's first bin; brHr: the window's heart rate = 60000 / median of its filtered intervals, else the strap's 1-s heart rate median of its asleep seconds); if it is not clear, the WRIST estimate counts when clear (BreathEst.gravityWindow on asleep seconds, app band, ratio > 4: unchanged). The night value = BreathEst.nightMedianOfHourly of the counted windows (median of the per-hour medians, hour = floor(start / 3600), wall-clock UTC hours = UK clock hours; NaN under 3 windows). brAll keeps every window's three estimates (optical f^2 src 0, wrist src 1, and the 0.140.0 optical app-band estimate as BR_SRC_APP = 2, a reference that is never counted and equals breathing() bit for bit). brWindows / brCi / brByHour / brShare / brSource / the chart follow the counted windows as before. Measured: optical f^2 against the H10's f^2 within 1 a minute in 97.8 % of 185 windows (nb167, his nights); on PhysioNet sleep (ECG beats, real respiration) 95.8 % of clear windows (est2, bin 10); wrist (app band) against the H10's f^2: 88.4 % of all 276 clear wrist windows but 72.3 % of the 101 where it counts (optical f^2 not clear; nb167 grid) and 77.3 % of 75 on the app's own windows (wire harness, 16 Dec, POST HOC): the screens give the counted figure. Wired on his 7 scored H10 nights (wire harness): night value against truth A mean |bias| 0.36 a minute (0.140.0: 0.83), mean -0.05.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) sleep audit of 15 Dec (8 H10 nights + 74 nights), owner 'Sleep analysis is so important in our apk': (A) settleMin is the strap's own stillness wait before it calls sleep (state 1 lasts >= 630 s; 89 % of 74 nights at 9-12 min), so every screen words it SETTLE_LABEL / SETTLE_NOTE (settleText) and describe() says so; the number is unchanged. (B) rmFirst3 / rmLast3 by the night value's rule (rmssdSpan: gated intervals, 5 % keep share, pooled; was IrregularWatch's 20 % window rule, 1.0-2.0x the night figure); never stored or exported. (D) brShare(n): the share of the night's asleep 5-min windows (>= BR_ASLEEP_S asleep seconds) with a counted breathing value (RecoveryV2's breathing quality). (E) brSource(n): 'from beats' / 'from wrist movement' / 'from beats and wrist movement' (brLabel, brSourceTail for the screens). (F) series(): the chart's optical breathing intervals are the night's asleep seconds only (asleepOnly), as the night value; the chart grid is unchanged. No stored value, export column or night rule changes (DayLog.NIGHT_RULE stays 14).
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 BREATHFUSE) night rule 14 (DayLog.NIGHT_RULE 14), owner 15 Dec 21:19 / 21:41. vitals() keeps BOTH breathing estimates of every 5-min window of breathing()'s grid from bed, clear or not, with their peak ratio (Night.brAll, breathAll): optical = BreathEst.opticalWindow on the gate-ok intervals of asleep seconds (= breathing()'s numbers bit for bit), wrist = BreathEst.gravityWindow on the window's ASLEEP seconds of wrist gravity (Vit.gx / gy / gz = R18Codec.f32 @45 / 49 / 53, NaN = no record). The night rule lives in nightWindows (per window BreathEst.fuse: optical when clear, else wrist when clear; a clear optical window is never replaced) and nightBreathing (median of those, NaN under 3). brWindows / brCi / brByHour follow nightWindows; Night.brOpticalWindows / brWristWindows (not stored); describe() shows the split and a wrist note; series() uses the same rule (Series.brWrist). MG_breath160 (8 nights, 574 windows asleep, H10 truth): optical within 1 a minute in 95 %, wrist 83 %; together 68 % of windows instead of 48 %.
// FILE VERSION 0.138.0 (14 Dec 2026): (0.138.0 SPLITFIX) night rule 13 (DayLog.NIGHT_RULE 13): clusters() joins to each kept night the nearest pass-1 cluster before it (gap <= 45 min, >= 60 min asleep, starting 20:00-11:59 London) and after it (gap <= 45 min, >= 90 min asleep), repeated outward (splitFix); review fix R1: mainCluster passes its window's first record (EdgeGaps), so a block the window cut (its start not seen) is never pre-joined; everything else unchanged.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): Night.beatCoverPct = the share of asleep seconds with a gate-ok beat interval (worked out in vitals(), so it follows the p60 mask);
//   Recovery v2 counts HRV and breathing half under 70 % and leaves them out under 50 % (REC2). No other number changes.
// FILE VERSION 0.122.0 (7 Dec 2026): (INT122, POST HOC) DOZE_SHARE 0.60 -> 0.30 after B122-N1's lab bench: 0.60 called real sleep a nap on 4 of 60 HMC nights, 0.30 on 1;
//   sleep-accel 0 of 31 at both. The two 0.122.0 blocks below are merged as written (night rule 9 frame + asleep-second vitals); DayLog.NIGHT_RULE is 10.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N1, AUD-TRENDS F1 F2 F5) night rule 9. (1) analyse(): a break of under 60 s (no record or a non-SLEEP second) between two SLEEP
//   seconds no longer ends a 10-min SLEEP run (sleepRuns, BRIDGE_MAX_S); the night is the main sleep cluster of its window (mainCluster): a doze before it is never its
//   start; the gap bridge of MG_sleep124 124.4 (bridgeGaps, S124_4/gap_rule.txt) fills holes of 1-59 s in the asleep mask; Night.partial when records cover under 90 %
//   of bed..end. (2) clusters(): an earlier block joins a later one over more than 30 min only when it holds 30 % or more of the later one's sleep (DOZE_SHARE; B122-N1 had 60 %, INT122 30 %), else it
//   is a nap; a gap the strap did not log (records for under half of it, 10 % or less awake) joins within 3 h (bridgeKind OFF: the night goes on, flagged partial).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) the night's vitals come from its ASLEEP seconds (Night.mark; after applyStagerWake the p60 mask) and are worked out again by
//   applyStagerWake from a compact per-night store (Night.vit, vitals()): resting heart rate = the lowest 5-minute median of gate-ok interval heart rate (0.1 bpm; the strap's
//   1-s heart rate only when no window has enough intervals; the 0.121.0 value stays in hrLow5Old for the export, one release), mean and by-hour heart rate; breathing from
//   gate-ok intervals with a 20 % local-median filter, a gap test that includes the window edges (20 s), no peak in an edge bin and a parabolic peak (brCi: the median's 95 %
//   half-width; brText shows 1 decimal only when it is 0.25 a minute or less); skin after the wear-on warm-up (45 min, or less once the 5-min rise is under 0.05 C), skinOk
//   everywhere; SpO2 by Spo2's gated rule (spo2, spo2Windows; windows / validN / b82Median / b82Min from it). RMSSD, the first / last 30 min and 3 h are unchanged.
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
        boolean partial;                                      // 0.122.0 (F5): coveragePct under PARTIAL_COVER_PCT (the strap did not log part of the night): 'Part of this night is missing'
        int bridgedS;                                         // 0.122.0: seconds with no record made asleep by the gap bridge (bridgeGaps), inside asleepFrameS
        double minStill, minWake, minUp;                      // minutes between bed and end in each non-SLEEP band state
        double[] hrByHour = new double[0];
        double hrFirst3 = Double.NaN, hrLast3 = Double.NaN, rmFirst3 = Double.NaN, rmLast3 = Double.NaN;   // 0.33.0: heart rate (bpm) and optical RMSSD (ms) over the first and last 3 hours in bed
        double brMedian = Double.NaN;                         // breaths per minute, median of the clear 5-minute windows
        int brWindows;
        int brOpticalWindows, brWristWindows;                 // 0.141.0 BREATHFUSE: brWindows = brOpticalWindows (clear optical windows) + brWristWindows (clear wrist-gravity windows where the optical one is not clear); never stored
        /** 0.141.0 BREATHFUSE: every 5-min window of the grid from bed (vitals(): breathAll) with BOTH estimates, clear or not, with their peak ratio: the optical one where the window qualifies (144 intervals, no gap over 20 s), the wrist one where it has 240 asleep seconds with gravity; time order, optical first within a window. nightWindows / nightBreathing read it; never stored. */
        List<BreathEst.Est> brAll = new ArrayList<>();      // 0.141.0 BREATHFUSE
        // 0.141.0 BREATHV2: since night rule 15 brAll holds per window the optical f^2 estimate (src 0, opticalWindowF2), the wrist one (src 1) and the 0.140.0 optical app-band one (src BR_SRC_APP = 2, reference only, never counted); brMedian = the median of the hourly medians of the counted windows (nightBreathing)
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
        // 0.122.0 (B122-N2): vitals over asleep seconds (vitals(); applyStagerWake works them out again on the p60 mask)
        /** The 0.121.0 resting heart rate (5-min medians of the strap's 1-s heart rate over every in-bed record from the 1800th, every 60 records; the lowest) and its time. Export only, one release. */
        double hrLow5Old = Double.NaN; long hrLow5OldTs;
        /** Where hrLow5 came from: RHR_NONE, RHR_RR (gate-ok beat intervals) or RHR_B22 (the strap's 1-s heart rate: no 5-min window had enough intervals). */
        int hrLow5Src;
        int hrLow5Windows;                                    // 5-min windows (every 60 s) that qualified for hrLow5
        double brCi = Double.NaN;                             // 95 % half-width of brMedian (1.58 x IQR / sqrt(windows), McGill 1978), breaths a minute
        double skinWarmMin = Double.NaN;                      // minutes of skin left out as the warm-up at the start of the night
        int skinN;                                            // seconds behind skinMedian / skinMin / skinMax
        long asleepS;                                         // asleep seconds of the mask the vitals were taken over
        double beatCoverPct = Double.NaN;                     // 0.123.0: % of those asleep seconds with a gate-ok beat interval (300-2000 ms), NaN with none asleep
        Spo2.Summary spo2 = new Spo2.Summary();               // Spo2's rule over the asleep window seconds (nightSeconds = asleepS)
        List<Spo2.Window> spo2Windows = new ArrayList<>();
        Spo2Night.Night spo2Night;      // 0.146.0 SPO2NIGHT: A8, the strap's SpO2 windows of the asleep seconds as one night line (Spo2Night.lines); display only, never stored or exported; null when not worked out
        Vit vit;                                              // the inputs of vitals(), kept so applyStagerWake can work them out again
        // 0.149.0 O begin
        /** Night rule 17: the frame's first sleep (firstSleepTs as analyse found it; 0 until applyStagerWake first runs, which keeps it) and the seconds the onset rule credited asleep before it
         *  (M_ONSET / M_ONSET_GAP; firstSleepTs is then the run's first second, the sleep start). Both back to the frame at the start of every applyStagerWake. */
        long firstSleepFrameTs;
        int onsetCreditS;
        // 0.149.0 O end
    }

    /** 0.122.0: hrLow5Src codes. */
    static final int RHR_NONE = 0, RHR_RR = 1, RHR_B22 = 2;
    /** 0.122.0: a resting-heart-rate window: 5 minutes, started every 60 s from bed, with at least RHR_MIN_BEATS gate-ok intervals from asleep seconds and at least RHR_MIN_ASLEEP_S asleep seconds. */
    static final int RHR_WIN_S = 300, RHR_STEP_S = 60, RHR_MIN_BEATS = 144, RHR_MIN_ASLEEP_S = 240;
    /** 0.122.0: skin warm-up after a wear-on (bed, or skin back after 5 minutes or more without it): it ends when the 5-min change of the 1-min medians is under SKIN_SETTLE_C, 45 min at most. */
    static final int SKIN_WARM_MAX_S = 2700, SKIN_GAP_S = 300; static final double SKIN_SETTLE_C = 0.05;
    /** 0.122.0: brText shows one decimal only when the night median's 95 % half-width is at most this (breaths a minute) and there are BR_FINE_MIN windows; otherwise whole numbers. */
    static final double BR_FINE_CI = 0.25; static final int BR_FINE_MIN = 12;
    static final short SKIN_NONE = Short.MIN_VALUE;
    // 0.151.1 TRUTH begin
    /** The lowest and highest skin temperature count from this long after bed (the skin is still warming up well past the median's own rule), and only on a night with this much sleep. Display only. */
    static final int SKIN_RANGE_FROM_S = 5400, SKIN_RANGE_MIN_S = 7200;
    // 0.151.1 TRUTH end

    /** 0.122.0: the inputs of the night's vitals, per second from bedTs (index = ts - bedTs, endTs - bedTs + 1 long), about 0.3 MB for a 10-h night. */
    static final class Vit {
        byte[] hr;                     // the strap's 1-s heart rate (byte 22), 0 = none or no record
        short[] skin;                  // skin temperature x 100, SKIN_NONE = no record or not available (skinOk false)
        int[] rrO = new int[0]; short[] rrV = new short[0]; int nrr;      // gate-ok intervals 300-2000 ms: time = bedTs + rrO / 4 + (rrO % 4) x 0.01 s, value ms
        int[] spO = new int[0]; byte[] spB = new byte[0]; boolean[] spOk = new boolean[0]; int nsp;      // SpO2-window seconds: offset, byte 82, Spo2.gateOk
        float[] gx = new float[0], gy = new float[0], gz = new float[0];      // 0.141.0 BREATHFUSE: wrist gravity per second (R18Codec.f32 @45 / 49 / 53, g), NaN = no record; 12 B a second (0.43 MB for a 10-h night); empty = none
    }

    /** 0.122.0 (F5): a night whose records cover under this share of bed..end is flagged partial. */
    static final double PARTIAL_COVER_PCT = 90.0;

    /** 0.121.0: mark codes (Night.mark). */
    static final byte M_NONE = 0, M_AWAKE = 1, M_ASLEEP = 2, M_SURE_WAKE = 3;
    // 0.149.0 O begin
    /** Night rule 17 (onsetCredit): seconds before the frame's first sleep credited asleep, M_ONSET with a record (awake by the frame), M_ONSET_GAP a hole without one (the bed walk-back allows 1-s holes). */
    static final byte M_ONSET = 4, M_ONSET_GAP = 5;
    /** Night rule 17: an epoch before the first strap SLEEP counts as asleep when the night's stager gives P(asleep) = 1 - P(wake) at or over this (W2S option 1 / SPEC 0.149.0 O). */
    static final double ONSET_P = 0.60;
    /** True for the mask codes that count as asleep in tstH and the stages: the frame's (M_ASLEEP) and the onset credit's. */
    static boolean asleepMark(byte b) { return b == M_ASLEEP || b == M_ONSET || b == M_ONSET_GAP; }
    // 0.149.0 O end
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

    // ------------------------------------------------------------------ 0.122.0 (7 Dec 2026, B122-N1): night rule 9 (AUD-TRENDS F1, F5)
    /** F1: an earlier block joins a later one over a gap of more than 30 minutes only when it holds at least this share of the later one's sleep; otherwise it is a nap
     *  (AudNight: a 40-min doze 1-2.5 h before bed became the night's start: in bed +1.7..+3.2 h, efficiency 93 -> 66-76 %). The share was set by the coordinator before the
     *  bench (not tuned). Lab bench (B122N1/bench/f1_bench.py; every lab block is real night sleep, so a block left out is a false nap): sleep-accel 0 of 31 nights;
     *  HMC 4 of 60 (sleep clinic; first parts of 1.1-2.0 h before 31-130 min wakes; shares 0.2 / 0.3 would lose 1 of 60, 0.4 2).
     *  0.122.0 (INT122, POST HOC): 0.60 -> 0.30, chosen AFTER the bench above: 0.60 called real sleep a nap on 4 of 60 HMC nights, 0.30 on 1 (SN003: 3.88 -> 3.81 h);
     *  sleep-accel 0 of 31 at both. A doze before bed is still a nap when it holds under 30 % of the night's sleep (a 40-min doze before a 7.6-h night: 9 %). */
    static final double DOZE_SHARE = 0.3;
    static final int BR_NONE = 0, BR_UP = 1, BR_OFF = 2;

    /** F5: what the records between two sleep blocks say. BR_UP = upBridge (the strap kept its sleep session); BR_OFF = the strap logged under half of the gap and at most 10 %
     *  of what it logged is awake (strap off the wrist, flat or not pulled while asleep: the night goes on through the hole and records cover less of it, Night.partial);
     *  both only within NIGHT_JOIN_S. Never throws. */
    static int bridgeKind(long endTs, long startTs, GapStates g) {
        if (g == null) return BR_NONE;
        long gap = startTs - endTs - 1;
        if (gap <= 0 || startTs - endTs > NIGHT_JOIN_S) return BR_NONE;
        long[] c;
        try { c = g.counts(endTs, startTs); } catch (Throwable t) { return BR_NONE; }
        if (c == null || c.length < 4) return BR_NONE;
        long n = c[0] + c[1] + c[2] + c[3];
        if (2 * n < gap) return 10 * c[0] <= n ? BR_OFF : BR_NONE;
        return 5 * (c[2] + c[3]) >= 4 * n && 10 * c[0] <= n ? BR_UP : BR_NONE;
    }
    // 0.138.0 SPLITFIX begin

    // ------------------------------------------------------------------ 0.138.0 (14 Dec 2026): the night split fix (night rule 13, DayLog.NIGHT_RULE 13)
    // OBSERVED on his data (MG_hunt138 N1, MG_nightsplit): the Rest page showed the night of 12-13 Dec as 01:34-08:29 although he slept from about 23:40. Pass 1 joins over more
    // than 30 min only when the later block is night-sized AND the earlier part holds DOZE_SHARE of its sleep (0.122.0 F1): the block 23:40-01:10 (1 h 29 asleep) is under 30 % of
    // the 6-h night after a 37-min wake, so it stayed a cluster of its own and fell to the night-sized filter. The mirror case, 31 Oct: the block 05:16-07:53 (157 min asleep)
    // after a 37-min wake (04:39-05:16) was dropped (not night-sized, gap over 30 min, no BR_UP / BR_OFF). In 54 nights of copy A these were the only early loss and the
    // largest late loss. Now, after pass 1 and pass 2 and before the night-sized filter, each kept night takes in the nearest pass-1 cluster before it and after it when it
    // is close and holds enough sleep (splitFix); the older joins, analyse() and every other rule are unchanged.
    /** Pre-join: the nearest earlier pass-1 cluster joins a kept night when it ends at most this long before the night's start (45 min). */
    static final long PRE_JOIN_GAP_S = 2700L;
    /** Pre-join: ... and holds at least this much sleep (60 min of SLEEP seconds; the 12-13 Dec block held 89 min, a 40-min doze before bed stays a nap). */
    static final long PRE_JOIN_MIN_S = 3600L;
    /** Pre-join, the evening guard: ... and starts at or after 20:00 London time (an afternoon or early-evening doze never joins). */
    static final int PRE_JOIN_FROM_H = 20;
    /** The evening guard's other end: a start from 12:00 to 19:59 London is an afternoon or early-evening doze; from 20:00 through the night to 11:59 it can join. */
    static final int PRE_JOIN_TO_H = 12;
    /** The evening guard's clock: Europe/London (GMT / BST), fixed, so the rule does not move with the phone's or a test machine's zone. */
    static final java.util.TimeZone PRE_JOIN_TZ = java.util.TimeZone.getTimeZone("Europe/London");
    /** Post-join: the nearest later pass-1 cluster joins a kept night when it starts at most this long after the night's end (45 min). */
    static final long POST_JOIN_GAP_S = 2700L;
    /** Post-join: ... and holds at least this much sleep (90 min of SLEEP seconds; keeps decode log 123.3 test 7 standing: a 35-min wake, then about 1 h of sleep = a nap). */
    static final long POST_JOIN_MIN_S = 5400L;
    /** Review fix R1 (14 Dec 2026): analyse() re-clusters its own window (records from 2 h before the cluster, mainCluster), and the window can cut a block's start: a sofa
     *  doze 19:45-21:30 before bed at 22:10 is seen from 20:10 there, so its start passed the evening guard although the whole log refused it (bed shown 20:21, not 22:10).
     *  A pre-join is therefore refused for a unit starting within this long after the window's first record (a cluster joins blocks up to 30 min apart, a block's SLEEP
     *  seconds up to 10 min apart, so a cut unit starts at most 40 min into the window). Only mainCluster passes an edge; the whole-log callers have none. */
    static final long PRE_JOIN_EDGE_S = NAP_GUARD_S + 600L;
    /** Review fix R1: gap states with the time of the window's first record (mainCluster). Counts are those of the wrapped gap states. */
    static final class EdgeGaps implements GapStates {
        final GapStates g; final long edgeTs;
        EdgeGaps(GapStates g, long edgeTs) { this.g = g; this.edgeTs = edgeTs; }
        @Override public long[] counts(long afterTs, long beforeTs) { return g == null ? null : g.counts(afterTs, beforeTs); }
    }
    /** Review fix R1: the window edge carried by g, Long.MIN_VALUE (no edge) for plain gap states or null. */
    static long edgeOf(GapStates g) { return g instanceof EdgeGaps ? ((EdgeGaps) g).edgeTs : Long.MIN_VALUE; }

    /** 0.138.0: true when ts (unix s) is from 20:00 to 11:59 London time (PRE_JOIN_FROM_H .. PRE_JOIN_TO_H), the evening guard of the pre-join. */
    static boolean eveningStart(long ts) {
        long sod = Math.floorMod(ts + PRE_JOIN_TZ.getOffset(ts * 1000L) / 1000L, 86400L);
        return sod >= PRE_JOIN_FROM_H * 3600L || sod < PRE_JOIN_TO_H * 3600L;
    }

    /** 0.138.0: the night split fix. joined = pass 2's clusters, first = pass 1's clusters as they were before pass 2 (sorted, more than 30 min apart). The units, in time
     *  order: each night-sized cluster of joined whole (a kept night), every pass-1 cluster that lies in no kept night on its own. For each kept night N, earliest first: the
     *  unit just before N joins it when it ends at most PRE_JOIN_GAP_S before N's start, holds at least PRE_JOIN_MIN_S of sleep and starts 20:00-11:59 London (eveningStart);
     *  the unit just after N joins it when it starts at most POST_JOIN_GAP_S after N's end and holds at least POST_JOIN_MIN_S of sleep; repeated while a join holds (a chain).
     *  A joined unit's sleep seconds add to N's; start / end move. Returns the kept nights (a night nothing joined is the same array as in joined). When no unit qualifies the
     *  result is what the night-sized filter of 0.137.0 kept; when the two lists do not fit together (never seen) joined is returned as it is. Never throws on sorted input. */
    static List<long[]> splitFix(List<long[]> joined, List<long[]> first) { return splitFix(joined, first, Long.MIN_VALUE); }

    /** Review fix R1: as splitFix(joined, first); edgeTs = the first record of a window (Long.MIN_VALUE = none): no pre-join of a unit starting within PRE_JOIN_EDGE_S of it. */
    static List<long[]> splitFix(List<long[]> joined, List<long[]> first, long edgeTs) {
        if (joined == null || first == null) return joined;
        List<long[]> kept = new ArrayList<>();
        for (long[] c : joined) if (nightSized(c)) kept.add(c);
        if (kept.isEmpty()) return joined;
        List<long[]> u = new ArrayList<>();                                   // {start, end, sleep, index in kept or -1}
        int k = 0, seen = 0;
        for (long[] f : first) {
            while (k < kept.size() && kept.get(k)[1] < f[0]) k++;
            if (k < kept.size() && kept.get(k)[0] <= f[0] && f[1] <= kept.get(k)[1]) {
                if (u.isEmpty() || u.get(u.size() - 1)[3] != k) { long[] K = kept.get(k); u.add(new long[] {K[0], K[1], K[2], k}); seen++; }
            } else u.add(new long[] {f[0], f[1], f[2], -1});
        }
        if (seen != kept.size()) return joined;                               // a kept night not made of pass-1 clusters: leave the old result
        for (int x = 0; x < u.size(); x++) {
            long[] n = u.get(x);
            if (n[3] < 0) continue;
            boolean grew = true;
            while (grew) {
                grew = false;
                if (x > 0) {
                    long[] p = u.get(x - 1);
                    boolean uncut = edgeTs == Long.MIN_VALUE || p[0] - edgeTs > PRE_JOIN_EDGE_S;      // review fix R1: the unit's start is its real start, not the window's cut
                    if (n[0] - p[1] <= PRE_JOIN_GAP_S && p[2] >= PRE_JOIN_MIN_S && eveningStart(p[0]) && uncut) { n[0] = p[0]; n[2] += p[2]; u.remove(x - 1); x--; grew = true; }
                }
                if (x + 1 < u.size()) {
                    long[] q = u.get(x + 1);
                    if (q[0] - n[1] <= POST_JOIN_GAP_S && q[2] >= POST_JOIN_MIN_S) { n[1] = q[1]; n[2] += q[2]; u.remove(x + 1); grew = true; }
                }
            }
        }
        List<long[]> out = new ArrayList<>();
        for (long[] n : u) {
            if (n[3] < 0) continue;
            long[] K = kept.get((int) n[3]);
            out.add(n[0] == K[0] && n[1] == K[1] && n[2] == K[2] ? K : new long[] {n[0], n[1], n[2]});
        }
        return out;
    }
    // 0.138.0 SPLITFIX end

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
            // 0.122.0 (F1): over more than 30 minutes only when the earlier part holds DOZE_SHARE of the block's sleep (else it is a nap); (F5) a gap the strap did not log joins (BR_OFF).
            boolean join = false;
            if (cur != null) {
                long gap = b[0] - cur[1];
                int bk = gap <= NAP_GUARD_S ? BR_NONE : bridgeKind(cur[1], b[0], gaps);
                join = gap <= NAP_GUARD_S || bk == BR_OFF || ((bigBlock && gap <= NIGHT_JOIN_S || bk == BR_UP) && cur[2] >= DOZE_SHARE * b[2]);
            }
            if (join) { cur[1] = b[1]; cur[2] += b[2]; }
            else { if (cur != null) out.add(cur); cur = new long[] {b[0], b[1], b[2]}; }
        }
        if (cur != null) out.add(cur);
        List<long[]> first = new ArrayList<>(); for (long[] c : out) first.add(c.clone());      // 0.138.0 SPLITFIX: pass 1's clusters as they are now (pass 2 grows them in place), for splitFix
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
            boolean near = p != null && c[0] - p[1] <= NIGHT_JOIN_S, share = p != null && p[2] >= DOZE_SHARE * c[2];      // 0.122.0 (F1)
            if (near && (twoNights || twoHalves) && share) { p[1] = c[1]; p[2] += c[2]; }
            else if (near && twoNights) joined.set(joined.size() - 1, c);        // 0.122.0 (F1): a night-sized sleep under 30 % (DOZE_SHARE) of the night 3 h or less after it is a nap before that night
            else joined.add(c);
        }
        joined = splitFix(joined, first, edgeOf(gaps));      // 0.138.0 SPLITFIX: each kept night takes in the nearest pass-1 cluster before it (<= 45 min, >= 60 min asleep, from 20:00) and after it (<= 45 min, >= 90 min asleep)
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

    // ------------------------------------------------------------------ 0.122.0 (B122-N1): the frame bridge, the main cluster, the gap bridge
    /** 0.122.0: the gap bridge's longest hole, 59 s (shorter than 60 s): MG_sleep124 124.4 BRIDGE_MAX_S (S124_4/gap_rule.txt). The frame bridge (sleepRuns) uses the same constant. */
    static final int BRIDGE_MAX_S = 59;

    /** 0.122.0 (F2): {first, last} record indices of the first and last run of 600 SLEEP seconds or more whose SLEEP seconds lie in [lo, hi]; null when none. In a run, two
     *  SLEEP seconds follow each other when at most BRIDGE_MAX_S seconds lie between them (seconds with no record or with another band state: the frame bridge, B122N1/gap_rule.txt);
     *  before 0.122.0 one non-SLEEP second or a hole of 2 s or more ended the run (AudNight: 1 % single STILL seconds -> a night of 7.08 h asleep shown as 2.99 h or lost). */
    static int[] sleepRuns(long[] ts, int[] st, long lo, long hi) {
        int n = ts.length, first = -1, last = -1, i = 0;
        while (i < n) {
            if (st[i] == 2 && ts[i] >= lo && ts[i] <= hi) {
                int j = i, sl = 1, k = i + 1;
                while (k < n && ts[k] - ts[j] <= BRIDGE_MAX_S + 1 && ts[k] <= hi) { if (st[k] == 2) { j = k; sl++; } k++; }
                if (sl >= 600) { if (first < 0) first = i; last = j; }
                i = j + 1;
            } else i++;
        }
        return first < 0 ? null : new int[] {first, last};
    }

    /** 0.122.0 (F1): the window's main sleep: of the night-sized clusters (clusters() with the window's own gap states) the one with the most sleep, the later on a tie;
     *  null when there is none. ts sorted, st the band states. */
    static long[] mainCluster(long[] ts, int[] st) {
        int ns = 0; long[] sl = new long[ts.length]; byte[] s8 = new byte[ts.length];
        for (int i = 0; i < ts.length; i++) { s8[i] = (byte) st[i]; if (st[i] == 2) sl[ns++] = ts[i]; }
        long[] best = null;
        try { for (long[] c : clusters(Arrays.copyOf(sl, ns), new EdgeGaps(gapsOf(ts, s8), ts.length > 0 ? ts[0] : Long.MIN_VALUE))) if (best == null || c[2] >= best[2]) best = c; } catch (Throwable t) { return null; }      // 0.138.0 SPLITFIX (review fix R1): the window's first record is its edge (no pre-join of a block the window cut)
        // was: try { for (long[] c : clusters(Arrays.copyOf(sl, ns), gapsOf(ts, s8))) if (best == null || c[2] >= best[2]) best = c; } catch (Throwable t) { return null; }      // 0.138.0 SPLITFIX (was)
        return best;
    }

    /** 0.122.0 gap bridge (MG_sleep124 124.4 gap_rule.txt, S124BridgeParity.bridgeGaps): a hole of 1-59 s with no record between two records of [o0, o1] takes their state when
     *  they agree (both asleep: asleep; both awake: present, not asleep); neighbours that differ leave it (awake by the wall clock, not counted in its epoch). Returns the seconds made asleep. */
    static int bridgeGaps(byte[] m, int o0, int o1) {
        int added = 0, o = o0 + 1;
        while (o < o1) {
            if (m[o] != M_NONE) { o++; continue; }
            int b = o;
            while (b + 1 < o1 && m[b + 1] == M_NONE) b++;
            int len = b - o + 1;
            byte l = m[o - 1], r = m[b + 1];
            if (len <= BRIDGE_MAX_S && l == r && (l == M_ASLEEP || l == M_AWAKE)) {
                for (int q = o; q <= b; q++) m[q] = l;
                if (l == M_ASLEEP) added += len;
            }
            o = b + 1;
        }
        return added;
    }

    /** 0.122.0 (F5): 'Part of this night is missing: the strap logged 73 % of it.' for a partial night, else "". */
    static String partialNote(Night n) {
        return n == null || !n.partial ? "" : String.format(java.util.Locale.UK, "Part of this night is missing: the strap logged %.0f %% of it.", Math.floor(n.coveragePct));
    }

    // 0.144.0 RULE16 begin
    // ------------------------------------------------------------------ 0.144.0 (17 Dec 2026): night rule 16, the 0.32.0 credit with a local heart-rate reference and no 30-min cap (agent deepsleep)
    /** A non-SLEEP stretch between the first and last SLEEP second is judged only when it spans under this long (3 h = NIGHT_JOIN_S; was 1800 s). */
    static final long CREDIT_MAX_S = NIGHT_JOIN_S;
    /** Its median heart rate (byte 22) must be at most the local sleep heart rate + this (bpm); was the night's SLEEP median + 6.0. */
    static final double CREDIT_HR_DELTA = 3.0;
    /** The local sleep heart rate: SLEEP records within this long before the stretch's first record or after its last. */
    static final long CREDIT_LOCAL_S = 1800L;
    /** ... with at least this many heart rates (byte 22 > 0); fewer: the night's SLEEP median. */
    static final int CREDIT_LOCAL_MIN = 300;
    /** Share of the stretch's records with byte 63 > 0 (walking) allowed: 5 % (0.32.0, unchanged). */
    static final double CREDIT_MOVE_SHARE = 0.05;
    /** ... and at most this many such records (90 = 5 % of the old 1800-s cap: a stretch with a real get-up, 2 min or more of walking, is not credited whatever its length). */
    static final int CREDIT_MOVE_MAX_S = 90;

    /** The median byte-22 heart rate (> 0) of the SLEEP records with ts in [ts[k2] - CREDIT_LOCAL_S, ts[k2]) or (ts[j], ts[j] + CREDIT_LOCAL_S]; the night's (night) when fewer than
     *  CREDIT_LOCAL_MIN. ts strictly ascending, so records k2 - 1800 .. j + 1800 hold every candidate. */
    static double localSleepHr(List<byte[]> recs, long[] ts, int[] st, int k2, int j, double night) {
        int n = ts.length, q0 = (int) Math.max(0L, k2 - CREDIT_LOCAL_S), q1 = (int) Math.min((long) n - 1, j + CREDIT_LOCAL_S);
        double[] fh = new double[Math.max(0, q1 - q0 + 1)]; int fn = 0;
        for (int q = q0; q <= q1; q++) {
            if (q >= k2 && q <= j) continue;
            if (st[q] != 2 || (q < k2 ? ts[k2] - ts[q] : ts[q] - ts[j]) > CREDIT_LOCAL_S) continue;
            int h = R18Codec.hr(recs.get(q)); if (h > 0) fh[fn++] = h;
        }
        return fn >= CREDIT_LOCAL_MIN ? median(fh, 0, fn) : night;
    }

    // 0.144.0 RULE16 end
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
        // 0.122.0 (F2): of 600 SLEEP seconds or more, a break of under 60 s (no record or non-SLEEP seconds) between two SLEEP seconds bridged (sleepRuns); (F1) inside the
        // window's main sleep cluster (mainCluster), so a doze before it is not the night's start; a window without a night-sized cluster is searched whole, as before.
        long[] main = mainCluster(ts, st);
        int[] fl = main == null ? null : sleepRuns(ts, st, main[0], main[1]);
        if (fl == null) fl = sleepRuns(ts, st, Long.MIN_VALUE, Long.MAX_VALUE);
        if (fl == null) return null;
        int first = fl[0], last = fl[1];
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
        // 0.144.0 RULE16: night rule 16 replaces the 30-minute cap and the night-median test: under 3 h, walking at most min(5 %, 90 s), heart rate within 3 bpm of the local sleep heart rate (SLEEP seconds within 30 min either side).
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
                    // was: if (rl <= 1800 && ts[j] - ts[k2] <= 1800) {      // 0.144.0 RULE16 (was)
                    if (ts[j] - ts[k2] < CREDIT_MAX_S) {      // 0.144.0 RULE16: no 30-min cap (the 3-h guard never bites on his 78 nights)
                        int mv = 0, nh = 0; double[] hh = new double[rl];
                        for (int q = k2; q <= j; q++) { if (R18Codec.u8(recs.get(q), 63) > 0) mv++; int h1 = R18Codec.hr(recs.get(q)); if (h1 > 0) hh[nh++] = h1; }
                        // was: if (nh >= rl / 2 && mv <= 0.05 * rl && median(hh, 0, nh) <= hrSleep + 6.0) { credit += rl; for (int q = k2; q <= j; q++) mk[(int) (ts[q] - ts[bed])] = M_ASLEEP; }      // 0.121.0: in the mask too      // 0.144.0 RULE16 (was)
                        if (nh >= rl / 2 && mv <= Math.min(CREDIT_MOVE_SHARE * rl, CREDIT_MOVE_MAX_S) && median(hh, 0, nh) <= localSleepHr(recs, ts, st, k2, j, hrSleep) + CREDIT_HR_DELTA) { credit += rl; for (int q = k2; q <= j; q++) mk[(int) (ts[q] - ts[bed])] = M_ASLEEP; }      // 0.144.0 RULE16: local reference + 3, walking <= min(5 %, 90 s); 0.121.0: in the mask too
                    }
                    k2 = j + 1;
                } else k2++;
            }
            asleep += credit;
        }
        nt.bridgedS = bridgeGaps(mk, (int) (ts[first] - ts[bed]), (int) (ts[end] - ts[bed]));      // 0.122.0: the gap bridge (MG_sleep124 124.4, S124_4/gap_rule.txt)
        asleep += nt.bridgedS;
        nt.tstH = asleep / 3600.0;
        nt.effPct = 100.0 * nt.tstH / nt.tibH;
        nt.mark = mk; nt.asleepFrameS = asleep; nt.tstFrameH = nt.tstH; nt.effFramePct = nt.effPct;      // 0.121.0
        wake(nt); nt.wasoFrameMin = nt.wasoMin; nt.woke5Frame = nt.woke5;
        nt.settleMin = (ts[first] - ts[bed]) / 60.0;
        nt.partialStart = logStartTs > 0 && bed == 0 && ts[0] <= logStartTs + 120 && (st[0] == 1 || st[0] == 2);
        nt.partialEnd = logEndTs > 0 && end == n - 1 && ts[n - 1] >= logEndTs - 120;
        nt.coveragePct = Math.min(100.0, 100.0 * len / (double) (ts[end] - ts[bed] + 1));
        nt.partial = nt.coveragePct < PARTIAL_COVER_PCT;                    // 0.122.0 (F5)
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
        // heart rate: the first and last 30 minutes in bed (every in-bed record, unchanged) and the 0.121.0 lowest 5 minutes (hrLow5Old: export only, one release)
        List<Double> hv = new ArrayList<>(); List<Long> ht = new ArrayList<>();
        for (int q = bed; q <= end; q++) { int h = R18Codec.hr(recs.get(q)); if (h > 0) { hv.add((double) h); ht.add(ts[q]); } }
        if (hv.size() > 2400) {
            double[] h = new double[hv.size()];
            for (int q = 0; q < h.length; q++) h[q] = hv.get(q);
            double best = 1e9; int bi = 1800;
            for (int q = 1800; q + 300 <= h.length; q += 60) { double m = median(h, q, q + 300); if (m < best) { best = m; bi = q; } }
            nt.hrLow5Old = best; nt.hrLow5OldTs = ht.get(bi);
            nt.hrFirst30 = median(h, 0, 1800); nt.hrLast30 = median(h, h.length - 1800, h.length);
        }
        // R-R words -> RMSSD overall and by hour
        List<double[]> rr = rrWords(recs, ts, bed, end, false);      // every interval (rmssdAll, rrKeptPct)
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
        // 0.122.0: resting, mean and by-hour heart rate, breathing, skin and SpO2 over the asleep seconds (the frame's mask here; applyStagerWake works them out again on the p60 mask)
        nt.vit = store(recs, ts, bed, end, nt.bedTs, span);
        vitals(nt);
        try {                                                                // 0.33.0: first and last 3 hours of the night
            long b3 = nt.bedTs + 3 * 3600L, e3 = nt.endTs - 3 * 3600L;
            nt.hrFirst3 = meanHr(recs, ts, bed, end, nt.bedTs, b3); nt.hrLast3 = meanHr(recs, ts, bed, end, e3, nt.endTs + 1);
            // was: nt.rmFirst3 = windowRmssd(recs, ts, bed, end, nt.bedTs, b3); nt.rmLast3 = windowRmssd(recs, ts, bed, end, e3, nt.endTs + 1);      // 0.141.0 SLEEPPOLISH (was)
            nt.rmFirst3 = rmssdSpan(rrG, nt.bedTs, b3); nt.rmLast3 = rmssdSpan(rrG, e3, nt.endTs + 1);      // 0.141.0 SLEEPPOLISH: the night value's rule (audit Q3: the 20 % window rule read 1.0-2.0x the night figure on 7 of 7 H10 nights)
        } catch (Throwable ignored) { }
        return nt;
    }

    // ------------------------------------------------------------------ 0.122.0 (B122-N2): the night's vitals over its asleep seconds
    // AUD-NIGHT (7 Dec 2026) found the vitals taken over every in-bed second (awake, moving and gate-fail ones included), the resting rate from the strap's smoothed integer
    // heart rate (byte 22 minus interval heart rate in gate-fail seconds: p10 / p90 -28 / +17 bpm), breathing from ungated intervals with edge-bin peaks on a 0.47-a-minute grid,
    // skin min / max inside the warm-up and without skinOk, and a second SpO2 rule. vitals() reads only the store and the mask, so applyStagerWake can run it again.

    /** The vitals' inputs from recs[bed..end] (sorted, one record a second), per second from bedTs over span seconds. */
    static Vit store(List<byte[]> recs, long[] ts, int bed, int end, long bedTs, int span) {
        Vit v = new Vit();
        v.hr = new byte[span]; v.skin = new short[span]; Arrays.fill(v.skin, SKIN_NONE);
        v.gx = new float[span]; v.gy = new float[span]; v.gz = new float[span]; Arrays.fill(v.gx, Float.NaN); Arrays.fill(v.gy, Float.NaN); Arrays.fill(v.gz, Float.NaN);      // 0.141.0 BREATHFUSE
        int cap = Math.max(64, 2 * (end - bed + 1)), n = recs.size();
        int[] rrO = new int[cap]; short[] rrV = new short[cap]; int nrr = 0;
        int[] spO = new int[256]; byte[] spB = new byte[256]; boolean[] spOk = new boolean[256]; int nsp = 0;
        for (int q = bed; q <= end; q++) {
            byte[] f = recs.get(q);
            long o = ts[q] - bedTs;
            if (o < 0 || o >= span) continue;
            int oi = (int) o;
            v.hr[oi] = (byte) R18Codec.hr(f);
            if (R18Codec.skinOk(f)) v.skin[oi] = (short) R18Codec.i16(f, 73);
            v.gx[oi] = R18Codec.f32(f, 45); v.gy[oi] = R18Codec.f32(f, 49); v.gz[oi] = R18Codec.f32(f, 53);      // 0.141.0 BREATHFUSE: wrist gravity (per-second means of the accelerometer)
            if (rrGateOk(f)) {
                int c = Math.min(R18Codec.u8(f, 23), 4);
                for (int w = 0; w < c; w++) {
                    double val = R18Codec.rr(f, w);
                    if (!(val > 300 && val < 2000)) continue;
                    if (nrr == rrO.length) { rrO = Arrays.copyOf(rrO, 2 * nrr); rrV = Arrays.copyOf(rrV, 2 * nrr); }
                    rrO[nrr] = 4 * oi + w; rrV[nrr] = (short) val; nrr++;
                }
            }
            if (R18Codec.spo2Window(f)) {
                if (nsp == spO.length) { spO = Arrays.copyOf(spO, 2 * nsp); spB = Arrays.copyOf(spB, 2 * nsp); spOk = Arrays.copyOf(spOk, 2 * nsp); }
                spO[nsp] = oi; spB[nsp] = (byte) R18Codec.u8(f, 82); spOk[nsp] = Spo2.gateOk(q > 0 ? recs.get(q - 1) : null, f, q + 1 < n ? recs.get(q + 1) : null); nsp++;
            }
        }
        v.rrO = Arrays.copyOf(rrO, nrr); v.rrV = Arrays.copyOf(rrV, nrr); v.nrr = nrr;
        v.spO = Arrays.copyOf(spO, nsp); v.spB = Arrays.copyOf(spB, nsp); v.spOk = Arrays.copyOf(spOk, nsp); v.nsp = nsp;
        return v;
    }

    /** The vitals of night n over its asleep seconds (n.mark == M_ASLEEP): hrMean, hrByHour, hrLow5 (+ Ts, Src, Windows), brMedian / brWindows / brByHour / brCi, skinMedian / Min / Max
     *  (+ N, WarmMin), spo2 / spo2Windows and the byte-82 fields. Needs n.vit (set by analyse); does nothing without it. */
    static void vitals(Night n) {
        Vit v = n == null ? null : n.vit;
        if (v == null) return;
        int span = v.hr.length;
        byte[] m = n.mark;
        boolean[] as = new boolean[span]; int[] cumA = new int[span + 1]; int asl = 0;
        for (int o = 0; o < span; o++) { as[o] = o < m.length && m[o] == M_ASLEEP; if (as[o]) asl++; cumA[o + 1] = asl; }
        n.asleepS = asl;
        // heart rate: mean and by hour (the strap's 1-s heart rate) over asleep seconds
        double sum = 0; int c = 0;
        for (int o = 0; o < span; o++) if (as[o]) { int h = v.hr[o] & 0xff; if (h > 0) { sum += h; c++; } }
        n.hrMean = c > 2400 ? sum / c : Double.NaN;
        int hours = (int) n.tibH + 1;
        n.hrByHour = new double[hours];
        double[] hb = new double[3600];
        for (int hh = 0; hh < hours; hh++) {
            int k = 0;
            for (int o = hh * 3600; o < Math.min(span, hh * 3600 + 3600); o++) if (as[o]) { int h = v.hr[o] & 0xff; if (h > 0) hb[k++] = h; }
            n.hrByHour[hh] = k > 600 ? median(hb, 0, k) : Double.NaN;
        }
        restingHr(n, v, as, cumA);
        { boolean[] hasB = new boolean[span]; int cov = 0;                   // 0.123.0: beat coverage (Recovery v2's quality rule)
          for (int i = 0; i < v.nrr; i++) { int o = v.rrO[i] >> 2; if (o >= 0 && o < span && as[o] && !hasB[o]) { hasB[o] = true; cov++; } }
          n.beatCoverPct = asl > 0 ? 100.0 * cov / asl : Double.NaN; }
        // breathing from the gate-ok intervals of asleep seconds
        List<double[]> rrA = new ArrayList<>();
        for (int i = 0; i < v.nrr; i++) { int o = v.rrO[i] >> 2; if (o < span && as[o]) rrA.add(new double[] {n.bedTs + o + (v.rrO[i] & 3) * 0.01, v.rrV[i]}); }
        // was: List<double[]> clear = breathing(rrA, n.bedTs, n.endTs + 1);      // 0.141.0 BREATHFUSE (was)
        n.brAll = breathAll(n, rrA, n.bedTs, n.endTs + 1);      // 0.141.0 BREATHFUSE: every window of breathing()'s grid, both sources, clear or not (the clear optical ones = breathing()'s, bit for bit)
        List<BreathEst.Est> used = nightWindows(n.brAll); List<double[]> clear = rows(used);      // 0.141.0 BREATHFUSE: the windows that count (the night rule, nightWindows)
        n.brOpticalWindows = srcCount(used, BreathEst.SRC_OPTICAL); n.brWristWindows = srcCount(used, BreathEst.SRC_WRIST);      // 0.141.0 BREATHFUSE
        n.brWindows = clear.size(); n.brMedian = Double.NaN; n.brCi = Double.NaN;
        if (clear.size() >= 3) {
            double[] bv = new double[clear.size()];
            for (int q = 0; q < bv.length; q++) bv[q] = clear.get(q)[1];
            Arrays.sort(bv);
            // was: n.brMedian = median(bv, 0, bv.length);      // 0.141.0 BREATHFUSE (was)
            n.brCi = 1.58 * (quantile(bv, 0.75) - quantile(bv, 0.25)) / Math.sqrt(bv.length);
        }
        n.brMedian = nightBreathing(n.brAll);      // 0.141.0 BREATHFUSE: the night's value through the one rule (median of nightWindows, NaN under 3 windows: 0.140.0's numbers when no wrist window counts)
        n.brByHour = new double[hours];
        for (int hh = 0; hh < hours; hh++) {
            long a = n.bedTs + hh * 3600L, b = a + 3600;
            List<Double> in = new ArrayList<>();
            for (double[] w : clear) if (w[0] >= a && w[0] < b) in.add(w[1]);
            if (in.size() >= 2) { double[] w = new double[in.size()]; for (int q = 0; q < w.length; q++) w[q] = in.get(q); n.brByHour[hh] = median(w, 0, w.length); }
            else n.brByHour[hh] = Double.NaN;
        }
        skin(n, v, as);
        // SpO2: Spo2's rule over the asleep window seconds
        long[] sts = new long[v.nsp]; int[] sb = new int[v.nsp]; boolean[] sok = new boolean[v.nsp]; int k = 0;
        for (int i = 0; i < v.nsp; i++) { int o = v.spO[i]; if (o < span && as[o]) { sts[k] = n.bedTs + o; sb[k] = v.spB[i] & 0xff; sok[k] = v.spOk[i]; k++; } }
        n.spo2Windows = Spo2.windows(sts, sb, sok, k);
        try { n.spo2Night = Spo2Night.lines(sts, sb, null, k); } catch (Throwable t) { n.spo2Night = null; }      // 0.146.0 SPO2NIGHT: A8 over the same seconds (display only; Spo2's numbers above unchanged)
        n.spo2 = Spo2.summarize(n.spo2Windows);
        n.spo2.nightSeconds = asl;
        int counted = 0; for (Spo2.Window w : n.spo2Windows) counted += w.valid;
        n.windows = n.spo2Windows.size(); n.validN = counted;
        n.b82Median = Math.max(0, n.spo2.median); n.b82Min = Math.max(0, n.spo2.min);
    }

    /** Linear-interpolated quantile of a sorted array. */
    static double quantile(double[] sorted, double p) {
        if (sorted.length == 0) return Double.NaN;
        double x = p * (sorted.length - 1); int i = (int) Math.floor(x); if (i >= sorted.length - 1) return sorted[sorted.length - 1];
        return sorted[i] + (x - i) * (sorted[i + 1] - sorted[i]);
    }

    /** The resting heart rate: 5-min windows started every 60 s from bed with RHR_MIN_ASLEEP_S asleep seconds and RHR_MIN_BEATS gate-ok intervals from asleep seconds;
     *  a window's value = the median of 60000 / interval, rounded to 0.1 bpm; the night's = the lowest (the first if tied), its time the window's start. With no such window:
     *  the same windows on the strap's 1-s heart rate (whole bpm, RHR_B22). */
    static void restingHr(Night n, Vit v, boolean[] as, int[] cumA) {
        int span = as.length;
        n.hrLow5 = Double.NaN; n.hrLow5Ts = 0; n.hrLow5Src = RHR_NONE; n.hrLow5Windows = 0;
        int[] ao = new int[v.nrr]; double[] ah = new double[v.nrr]; int na = 0;
        for (int i = 0; i < v.nrr; i++) { int o = v.rrO[i] >> 2; if (o < span && as[o]) { ao[na] = o; ah[na] = 60000.0 / v.rrV[i]; na++; } }
        double best = Double.POSITIVE_INFINITY; long bestTs = 0;
        double[] buf = new double[64];
        int lo = 0, hi = 0;
        for (int a = 0; a + RHR_WIN_S <= span; a += RHR_STEP_S) {
            while (lo < na && ao[lo] < a) lo++;
            if (hi < lo) hi = lo;
            while (hi < na && ao[hi] < a + RHR_WIN_S) hi++;
            if (cumA[a + RHR_WIN_S] - cumA[a] < RHR_MIN_ASLEEP_S || hi - lo < RHR_MIN_BEATS) continue;
            int cnt = hi - lo;
            if (buf.length < cnt) buf = new double[2 * cnt];
            System.arraycopy(ah, lo, buf, 0, cnt);
            double med = Math.round(10.0 * median(buf, 0, cnt)) / 10.0;
            n.hrLow5Windows++;
            if (med < best) { best = med; bestTs = n.bedTs + a; }
        }
        if (n.hrLow5Windows > 0) { n.hrLow5 = best; n.hrLow5Ts = bestTs; n.hrLow5Src = RHR_RR; return; }
        double[] hb = new double[RHR_WIN_S];
        for (int a = 0; a + RHR_WIN_S <= span; a += RHR_STEP_S) {
            if (cumA[a + RHR_WIN_S] - cumA[a] < RHR_MIN_ASLEEP_S) continue;
            int k = 0;
            for (int o = a; o < a + RHR_WIN_S; o++) if (as[o]) { int h = v.hr[o] & 0xff; if (h > 0) hb[k++] = h; }
            if (k < RHR_MIN_ASLEEP_S) continue;
            double med = median(hb, 0, k);
            if (med < best) { best = med; bestTs = n.bedTs + a; }
        }
        if (bestTs > 0) { n.hrLow5 = best; n.hrLow5Ts = bestTs; n.hrLow5Src = RHR_B22; }
    }

    /** Skin over asleep seconds with a reading (skinOk), leaving out the warm-up after each wear-on: the night's first second with skin, or skin back after SKIN_GAP_S or more
     *  without it. The warm-up ends at the end of the first minute whose 1-min median is less than SKIN_SETTLE_C above the median 5 minutes before, SKIN_WARM_MAX_S at most.
     *  skinMedian / Min / Max over what is left (600 seconds or more), skinN, skinWarmMin (the first warm-up). */
    static void skin(Night n, Vit v, boolean[] as) {
        int span = v.skin.length, nm = (span + 59) / 60;
        n.skinMedian = n.skinMin = n.skinMax = Double.NaN; n.skinN = 0; n.skinWarmMin = Double.NaN;
        double[] med = new double[nm], mb = new double[60];
        for (int k = 0; k < nm; k++) {
            int c = 0;
            for (int o = 60 * k; o < Math.min(span, 60 * k + 60); o++) if (v.skin[o] != SKIN_NONE) mb[c++] = v.skin[o] / 100.0;
            med[k] = c >= 20 ? median(mb, 0, c) : Double.NaN;
        }
        boolean[] warm = new boolean[span];
        int last = -SKIN_GAP_S;
        for (int o = 0; o < span; o++) {
            if (v.skin[o] == SKIN_NONE) continue;
            if (o - last >= SKIN_GAP_S || o == 0) {
                int cap = o + SKIN_WARM_MAX_S, e = cap;
                for (int k = o / 60 + 1 + 5; k < nm && 60 * k < cap; k++)
                    if (!Double.isNaN(med[k]) && !Double.isNaN(med[k - 5]) && med[k] - med[k - 5] < SKIN_SETTLE_C) { e = Math.min(cap, 60 * k + 60); break; }
                for (int q = o; q < Math.min(span, e); q++) warm[q] = true;
                if (Double.isNaN(n.skinWarmMin)) n.skinWarmMin = (Math.min(span, e) - o) / 60.0;
            }
            last = o;
        }
        double[] sk = new double[span]; int c = 0;
        for (int o = 0; o < span; o++) if (as[o] && !warm[o] && v.skin[o] != SKIN_NONE) sk[c++] = v.skin[o] / 100.0;
        if (c < 600) return;
        double mn = 1e9, mx = -1e9;
        // was: for (int q = 0; q < c; q++) { mn = Math.min(mn, sk[q]); mx = Math.max(mx, sk[q]); }      // 0.151.1 TRUTH (was)
        int slept = 0; for (int o = 0; o < span; o++) if (as[o]) slept++;      // 0.151.1 TRUTH
        if (slept >= SKIN_RANGE_MIN_S) for (int o = SKIN_RANGE_FROM_S; o < span; o++) if (as[o] && !warm[o] && v.skin[o] != SKIN_NONE) { double x = v.skin[o] / 100.0; mn = Math.min(mn, x); mx = Math.max(mx, x); }      // 0.151.1 TRUTH: the range only; the median above it is unchanged
        // was: n.skinMedian = median(sk, 0, c); n.skinMin = mn; n.skinMax = mx; n.skinN = c;      // 0.151.1 TRUTH (was)
        n.skinMedian = median(sk, 0, c); if (mn <= mx) { n.skinMin = mn; n.skinMax = mx; } n.skinN = c;      // 0.151.1 TRUTH
    }

    /** 0.122.0: one decimal for breathing only when the night median is that precise (brCi at most BR_FINE_CI from BR_FINE_MIN windows or more). */
    static boolean brFine(Night n) { return n != null && !Double.isNaN(n.brMedian) && n.brWindows >= BR_FINE_MIN && !Double.isNaN(n.brCi) && n.brCi <= BR_FINE_CI; }
    /** Decimals to show breathing with: 1 when brFine, else 0. */
    static int brDec(Night n) { return brFine(n) ? 1 : 0; }
    /** Breathing a minute as shown: '13.6' when brFine, else '14'; a dash without a value. */
    static String brText(Night n) { return n == null || Double.isNaN(n.brMedian) ? "—" : String.format(java.util.Locale.UK, brFine(n) ? "%.1f" : "%.0f", n.brMedian); }

    // ------------------------------------------------------------------ 0.121.0 (SLP60): the p60 rule, POST HOC
    // SLW (7 Dec 2026) chose it AFTER seeing the pre-listed rules fail: asleep = the frame's asleep seconds (band SLEEP + the 0.32.0 credit) minus the seconds after first sleep that
    // sleep stager V3 (E0, with its trees) labels WAKE with confidence >= SleepStagerV3.SURE (0.6, solid on the ring). Bench, 72 nights against the frame: TST MAE +1.1 [-0.7, +2.8] min,
    // WASO MAE -1.7 [-3.3, -0.1] min. Definitions = MG_sleep124 124.3 (S124_3) e0_wake / frame_numbers, so the phone script and the app give the same numbers.

    /** WASO (wall clock), its second half, and woke >= 5 min (30-s epochs from bedTs) from the night's mask, as MG_sleep124 frame_numbers counts them. */
    static void wake(Night n) {
        // was: if (n == null || n.mark.length == 0 || n.firstSleepTs < n.bedTs || n.endTs < n.firstSleepTs) return;      // 0.149.0 O (was)
        long fs = n == null ? 0L : n.firstSleepFrameTs > 0 ? n.firstSleepFrameTs : n.firstSleepTs;      // 0.149.0 O: from the frame's first sleep (the onset credit before it leaves WASO, its second half and woke as they were)
        if (n == null || n.mark.length == 0 || fs < n.bedTs || n.endTs < fs) return;      // 0.149.0 O
        byte[] m = n.mark;
        // was: int o0 = (int) (n.firstSleepTs - n.bedTs), o1 = (int) (n.endTs - n.bedTs), om = (int) ((n.firstSleepTs + n.endTs) / 2 - n.bedTs);      // 0.149.0 O (was)
        int o0 = (int) (fs - n.bedTs), o1 = (int) (n.endTs - n.bedTs), om = (int) ((fs + n.endTs) / 2 - n.bedTs);      // 0.149.0 O
        int asl = 0, asl2 = 0;
        for (int o = o0; o <= o1; o++) if (m[o] == M_ASLEEP) { asl++; if (o >= om) asl2++; }
        n.wasoMin = ((o1 - o0 + 1) - asl) / 60.0;
        n.waso2Min = ((o1 - om + 1) - asl2) / 60.0;
        int run = 0, woke = 0;
        for (int e = o0 / 30; e <= o1 / 30; e++) {
            int c = 0, s = 0;
            // was: for (int o = 30 * e; o < 30 * e + 30 && o < m.length; o++) { if (m[o] == M_NONE) continue; c++; if (m[o] == M_ASLEEP && o >= o0 && o <= o1) s++; }      // 0.149.0 O (was)
            for (int o = 30 * e; o < 30 * e + 30 && o < m.length; o++) { if (m[o] == M_NONE || m[o] == M_ONSET_GAP) continue; c++; if (m[o] == M_ASLEEP && o >= o0 && o <= o1) s++; }      // 0.149.0 O: a credited hole is still no record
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
     * SleepStagerV3.SURE or more, then sets tstH, effPct, wasoMin, waso2Min, woke5 and stagerWakeMin, and (0.122.0) works out the vitals again over the new mask. Without the trees, or with a result of another window, the frame's
     * totals stand (0.120.0's fallback). Idempotent: every call starts again from the frame. Returns the seconds taken out.
     */
    static int applyStagerWake(Night n, SleepStagerV3.Result r) {
        if (n == null || n.mark.length == 0) return 0;
        byte[] m = n.mark;
        for (int i = 0; i < m.length; i++) if (m[i] == M_SURE_WAKE) m[i] = M_ASLEEP;
        onsetUndo(n);      // 0.149.0 O: the onset credit back to the frame too (first sleep included)
        n.tstH = n.tstFrameH; n.effPct = n.effFramePct; n.stagerWakeMin = 0; n.stagerApplied = false;
        int moved = 0;
        if (stagerUsable(n, r)) {
            int o0 = (int) (n.firstSleepTs - n.bedTs), o1 = (int) (n.endTs - 1 - n.bedTs);
            SleepStagerV3.Result w = Stager2Night.wakeOf(r); if (w == null || !stagerUsable(n, w)) w = r;      // 0.149.0 S: H: on a STAGER2 night the p60 wake mask is its V3 run's, exactly rule 16's mask (STAGER2 stages the sleep and gives the onset credit)
            for (int o = Math.max(0, o0); o <= o1; o++) {
                if (m[o] != M_ASLEEP) continue;
                // was: int k = stagerEpoch(r, n.bedTs + o);      // 0.149.0 S (was)
                int k = stagerEpoch(w, n.bedTs + o);      // 0.149.0 S
                // was: if (r.label[k] == SleepStagerV3.WAKE && r.conf[k] >= SleepStagerV3.SURE) { m[o] = M_SURE_WAKE; moved++; }      // 0.149.0 S (was)
                if (w.label[k] == SleepStagerV3.WAKE && w.conf[k] >= SleepStagerV3.SURE) { m[o] = M_SURE_WAKE; moved++; }      // 0.149.0 S
            }
            n.tstH = (n.asleepFrameS - moved) / 3600.0; n.effPct = 100.0 * n.tstH / n.tibH; n.stagerWakeMin = moved / 60.0; n.stagerApplied = true;
            onsetCredit(n, r, moved);      // 0.149.0 O: night rule 17, the quiet seconds before the first strap SLEEP that the stager calls asleep (tstH, effPct, firstSleepTs follow)
        }
        wake(n);
        vitals(n);                                                           // 0.122.0: the vitals follow the asleep mask (the p60 one when the stager ran, else the frame's)
        return moved;
    }

    // 0.149.0 O begin
    /** Night rule 17: puts the onset credit back to the frame (M_ONSET -> M_AWAKE, M_ONSET_GAP -> M_NONE, firstSleepTs = the frame's); keeps the frame's first sleep on the first call. */
    static void onsetUndo(Night n) {
        if (n.firstSleepFrameTs <= 0) n.firstSleepFrameTs = n.firstSleepTs;
        if (n.onsetCreditS > 0) { byte[] m = n.mark; for (int i = 0; i < m.length; i++) { if (m[i] == M_ONSET) m[i] = M_AWAKE; else if (m[i] == M_ONSET_GAP) m[i] = M_NONE; } }
        n.onsetCreditS = 0; n.firstSleepTs = n.firstSleepFrameTs;
    }

    /** Night rule 17, the sleep-onset frame (W2S option 1). The strap calls SLEEP only after >= 630 s still (state 1), so the frame starts sleep late. Walking back from the stager epoch
     *  that holds the frame's first SLEEP second (its seconds before that second), then epoch by epoch, an epoch's seconds in [bedTs, first sleep) are credited asleep while the stager gives
     *  that epoch P(asleep) = 1 - post[WAKE] >= ONSET_P and the span holds a record and nothing but frame-awake seconds, short SLEEP runs and holes (analyse's bed walk-back keeps only
     *  state 1 / 2 records 1-2 s apart there: the strap's still state); the first epoch that fails ends the run, and nothing before bedTs is looked at. No change without the stager's
     *  posteriors, when the night starts in SLEEP, or when the first epoch fails. Credited seconds become M_ONSET (record) / M_ONSET_GAP (hole): tstH = (frame asleep - p60 moved +
     *  credited) / 3600, effPct, and firstSleepTs = the run's first second. Returns the seconds credited. Call after the p60 rule (applyStagerWake). */
    static int onsetCredit(Night n, SleepStagerV3.Result r, int moved) {
        if (n == null || r == null || r.post == null || r.post.length != r.label.length || r.label.length == 0) return 0;
        if (Stager2Night.isOnsetOff(r)) return 0;      // 0.149.0 S: placement guard (strap not on the wrist): night rule 16's night, no credit
        long fs = n.firstSleepFrameTs > 0 ? n.firstSleepFrameTs : n.firstSleepTs;
        if (fs <= n.bedTs || fs - n.bedTs >= n.mark.length) return 0;
        byte[] m = n.mark; long from = fs;
        for (int k = stagerEpoch(r, fs); k >= 0; k--) {
            long e0 = k == 0 ? n.bedTs : Math.max(n.bedTs, r.firstEpoch + (long) SleepStagerV3.EPOCH * k), e1 = Math.min(fs, r.firstEpoch + (long) SleepStagerV3.EPOCH * (k + 1));
            if (e1 <= e0) continue;                                              // the first SLEEP second starts this epoch: nothing of it before
            double[] p = r.post[k];
            if (p == null || p.length < 4 || !(1.0 - p[SleepStagerV3.WAKE] >= ONSET_P)) break;
            boolean rec = false, other = false;
            for (long t = e0; t < e1; t++) { byte b = m[(int) (t - n.bedTs)]; if (b == M_AWAKE || b == M_ASLEEP) rec = true; else if (b != M_NONE) other = true; }
            if (!rec || other) break;
            from = e0;
        }
        if (from >= fs) return 0;
        int c = 0;
        for (long t = from; t < fs; t++) { int o = (int) (t - n.bedTs); if (m[o] == M_AWAKE) { m[o] = M_ONSET; c++; } else if (m[o] == M_NONE) { m[o] = M_ONSET_GAP; c++; } }
        n.onsetCreditS = c; n.firstSleepTs = from;
        if (c > 0) { n.tstH = (n.asleepFrameS - moved + c) / 3600.0; n.effPct = 100.0 * n.tstH / n.tibH; }
        return c;
    }

    // 0.149.0 O end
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
            // was: int s = n.mark[o] == M_ASLEEP ? (lab == SleepStagerV3.WAKE ? SleepStagerV3.LIGHT : lab) : SleepStagerV3.WAKE;      // 0.149.0 O (was)
            int s = n.mark[o] == M_ONSET || n.mark[o] == M_ONSET_GAP ? SleepStagerV3.LIGHT : asleepMark(n.mark[o]) ? (lab == SleepStagerV3.WAKE ? SleepStagerV3.LIGHT : lab) : SleepStagerV3.WAKE;      // 0.150.0 M1 (REVIEW149 MUST-1): a second the sleep-start credit added is sleep onset, shown as light sleep on every night (hatched unless the stager's own label is light); on V3 + H10 nights the stager's label had shown 79 % of it as deep (wav2sleep: 13 %)
            // was: int s = asleepMark(n.mark[o]) ? (lab == SleepStagerV3.WAKE ? SleepStagerV3.LIGHT : lab) : SleepStagerV3.WAKE;      // 0.149.0 O: the onset credit counts as asleep      // 0.150.0 M1 (was)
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

    /** 0.122.0: breathing windows: an interval is kept when it is within this share of the median of the 11 intervals around it (itself and 5 either side). */
    static final double BR_LOCAL_SHARE = 0.20;
    /** 0.122.0: the longest stretch without an interval a window may have, counting from the window's start to the first interval and from the last one to its end (s). */
    static final double BR_MAX_GAP_S = 20.0;

    /**
     * Breathing rate from the R-R tachogram. 0.122.0: callers pass GATE-OK intervals (rrGateOk; analyse: asleep seconds only). Intervals more than BR_LOCAL_SHARE from the
     * median of the 11 around them are dropped first. Walks 5-minute windows from t0 to t1; a window needs at least 144 intervals and no stretch over BR_MAX_GAP_S without one,
     * the window's two edges included (until 0.121.0: no gap over 8 s between intervals, edges not checked). The series is resampled to 4 Hz, de-trended, and a Welch
     * spectrum (512-sample Hann segments, half overlap) is searched between 0.12 and 0.40 Hz. A window counts only when its peak is more than 4 times the median of that band
     * and not in the band's first or last bin (until 0.121.0 an edge peak was kept: 7.5 a minute); the rate comes from a parabola through the peak and its two neighbours
     * (until 0.121.0 the bin itself: steps of 0.47 a minute). AUD-NIGHT's synthetic nights (20 x 7 h per cell, 9.4-18 a minute, 5 and 13 % gate-fail seconds): see the
     * 0.122.0 changelog. Returns {windowStartTs, breathsPerMinute, peakRatio} for the clear windows.
     */
    static List<double[]> breathing(List<double[]> rr0, long t0, long t1) {
        List<double[]> rr = new ArrayList<>(rr0.size());
        double[] nb = new double[11];
        for (int i = 0; i < rr0.size(); i++) {
            int a = Math.max(0, i - 5), b = Math.min(rr0.size(), i + 6), k = 0;
            for (int q = a; q < b; q++) nb[k++] = rr0.get(q)[1];
            Arrays.sort(nb, 0, k);
            double md = nb[k / 2];
            if (Math.abs(rr0.get(i)[1] - md) <= BR_LOCAL_SHARE * md) rr.add(rr0.get(i));
        }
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
            double maxGap = Math.max(rr.get(lo)[0] - s, s + win - rr.get(hi - 1)[0]);
            for (int q = lo + 1; q < hi; q++) maxGap = Math.max(maxGap, rr.get(q)[0] - rr.get(q - 1)[0]);
            if (maxGap > BR_MAX_GAP_S) continue;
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
            if (best == 0 || best == pw.length - 1 || !(ratio > 4.0)) continue;
            double pa = pw[best - 1], pb = pw[best], pc = pw[best + 1], d = pa - 2 * pb + pc, fr = kLo + best;
            if (d < 0) fr += 0.5 * (pa - pc) / d;                                  // parabolic peak (within half a bin of the peak bin)
            out.add(new double[] {s, fr * fs / seg * 60.0, ratio});
        }
        return out;
    }

    // 0.141.0 BREATHFUSE begin
    /**
     * 0.141.0: both breathing estimates for every window of breathing()'s 5-minute grid (s = t0, t0 + 300, ... while s + 300 <= t1), clear or not, in time order (optical before wrist
     * within a window). Optical: BreathEst.opticalWindow on rr0 through BreathEst.localFilter (rr0 = gate-ok {time, ms} in time order, as breathing() takes them; none where the window
     * does not qualify) = breathing()'s numbers bit for bit (NightBreathFuseTest). Wrist: wristWindow, i.e. BreathEst.gravityWindow on the window's ASLEEP seconds (n.mark == M_ASLEEP)
     * with a record and finite gravity (n.vit.gx / gy / gz); none under 240 such seconds, with no gravity or no mark. Awake, stager-wake and unlogged seconds never enter.
     */
    static List<BreathEst.Est> breathAll(Night n, List<double[]> rr0, long t0, long t1) {
        List<BreathEst.Est> out = new ArrayList<>();
        List<double[]> rr = BreathEst.localFilter(rr0);
        Vit v = n == null ? null : n.vit;
        boolean grav = v != null && n.mark != null && v.gx.length > 0 && v.gy.length > 0 && v.gz.length > 0;
        long[] ts = new long[BreathEst.WIN]; float[][] g = new float[3][BreathEst.WIN]; boolean[] use = new boolean[BreathEst.WIN];
        for (long s = t0; s + BreathEst.WIN <= t1; s += BreathEst.WIN) {
            // was: BreathEst.Est o = BreathEst.opticalWindow(rr, s);      // 0.141.0 BREATHV2 (was)
            BreathEst.Est o = BreathEst.opticalWindowF2(rr, s, brHr(n, rr, s));      // 0.141.0 BREATHV2: the counted optical estimate (nb167 f^2, clear > 8, band capped at 0.45 x the window's heart rate)
            if (o != null) out.add(o);
            BreathEst.Est w = grav ? wristWindow(n, v, s, ts, g, use) : null;
            if (w != null) out.add(w);
            BreathEst.Est a = BreathEst.opticalWindow(rr, s);      // 0.141.0 BREATHV2: the 0.140.0 app-band estimate (= breathing() bit for bit), kept as a reference only
            if (a != null) { a.src = BR_SRC_APP; out.add(a); }      // 0.141.0 BREATHV2: never counted (nightWindows reads src 0 and 1 only)
        }
        return out;
    }

    /**
     * 0.141.0 THE NIGHT RULE, part 1 (which windows count): per window, BreathEst.fuse(optical, wrist) = the optical estimate when it is clear, else the wrist one when it is clear,
     * else none. all = breathAll's list (time order; a window's estimates next to each other). brWindows / brCi / brByHour / the split and the chart use these windows.
     * MG_breath160 (8 nights, 574 windows asleep, H10 truth): optical within 1 a minute in 95.2 % (MAE 0.18), wrist 82.8 % (MAE 0.55); this rule covers 68 % of windows (optical alone 48 %).
     */
    // 0.141.0 BREATHV2: unchanged code, new inputs: src 0 is now the optical f^2 estimate (clear > 8), src 1 the wrist (clear > 4); BR_SRC_APP entries are skipped (never counted).
    static List<BreathEst.Est> nightWindows(List<BreathEst.Est> all) {
        List<BreathEst.Est> out = new ArrayList<>();
        if (all == null) return out;
        int i = 0;
        while (i < all.size()) {
            long s = all.get(i).start; BreathEst.Est o = null, w = null;
            while (i < all.size() && all.get(i).start == s) { BreathEst.Est e = all.get(i++); if (e.src == BreathEst.SRC_OPTICAL) o = e; else if (e.src == BreathEst.SRC_WRIST) w = e; }
            BreathEst.Est f = BreathEst.fuse(o, w);
            if (f != null) out.add(f);
        }
        return out;
    }

    /** 0.141.0 THE NIGHT RULE, part 2 (the night's value): the median of nightWindows(all), NaN under 3 windows (as since 0.122.0). The one place to switch to a pooled or weighted rule. */
    static double nightBreathing(List<BreathEst.Est> all) {
        List<BreathEst.Est> w = nightWindows(all);
        // was: return w.size() >= 3 ? BreathEst.median(w) : Double.NaN;      // 0.141.0 BREATHV2 (was)
        return BreathEst.nightMedianOfHourly(w);      // 0.141.0 BREATHV2: the median of the per-hour medians of the counted windows (hour = floor(start / 3600)), NaN under 3 (NIGHTBR167 M1)
    }

    /** 0.141.0: {start, perMin, ratio, src} rows, as breathing()'s (plus the source). */
    static List<double[]> rows(List<BreathEst.Est> es) {
        List<double[]> out = new ArrayList<>(es.size());
        for (BreathEst.Est e : es) out.add(new double[] {e.start, e.perMin, e.ratio, e.src});
        return out;
    }

    static int srcCount(List<BreathEst.Est> es, int src) { int c = 0; for (BreathEst.Est e : es) if (e.src == src) c++; return c; }

    /** 0.141.0: BreathEst.gravityWindow on window [s, s + 300) of night n: the seconds with a record and finite gravity, use = asleep (n.mark == M_ASLEEP); null with none.
     *  ts / g / use: scratch arrays of BreathEst.WIN, reused across windows. */
    static BreathEst.Est wristWindow(Night n, Vit v, long s, long[] ts, float[][] g, boolean[] use) {
        int span = Math.min(v.gx.length, Math.min(v.gy.length, v.gz.length)), c = 0;
        for (int k = 0; k < BreathEst.WIN; k++) {
            long o = s + k - n.bedTs;
            if (o < 0 || o >= span) continue;
            int i = (int) o;
            float x = v.gx[i], y = v.gy[i], z = v.gz[i];
            if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z) || Float.isInfinite(x) || Float.isInfinite(y) || Float.isInfinite(z)) continue;      // no record, or a value that is not a number
            ts[c] = s + k; g[0][c] = x; g[1][c] = y; g[2][c] = z; use[c] = i < n.mark.length && n.mark[i] == M_ASLEEP; c++;
        }
        return c == 0 ? null : BreathEst.gravityWindow(ts, g, use, c, s);
    }

    /** 0.141.0: ': 28 from beats, 13 from wrist movement' after the window count of the SLEEP REPORT ("" with no window). */
    static String brSplit(Night n) {
        return n == null || n.brWindows <= 0 ? "" : ": " + n.brOpticalWindows + " from beats, " + n.brWristWindows + " from wrist movement";
    }

    // 0.141.0 BREATHFUSE end
    // 0.141.0 SLEEPPOLISH begin
    // The sleep audit of 15 Dec 2026 (app 0.140.0 run in a harness on 8 H10 nights and the 74-night MG_deep152 export; one person, no PSG). Display and quality only: nothing
    // here is stored, exported or feeds a night rule.

    /** (A) What settleMin is (audit Q1, OBSERVED): the strap holds state 1 for 630 s or more before its first state-2 second (74 nights: median 12 min, 89 % at 9-12 min;
     *  state 1 starts 2-6 min after the last walking), so the minutes from bed to first sleep are the strap's own stillness wait, not how fast he fell asleep. One wording for
     *  every screen: label, short label (tight rows), the one-line note. */
    static final String SETTLE_LABEL = "Still before sleep was called";
    static final String SETTLE_SHORT = "Still before sleep";
    // was: static final String SETTLE_NOTE = "The strap waits about 10 minutes of stillness before it calls sleep, so this is not how fast you fell asleep.";      // 0.144.0 TEXTS (was)
    static final String SETTLE_NOTE = "The strap waits at least 10.5 minutes of stillness before it calls sleep, so this is not how fast you fell asleep.";      // 0.144.0 TEXTS
    static final String EFF_NOTE = "Efficiency here is time asleep as a share of the time from when you lay still: the strap cannot see time in bed before that, and since 0.149.0 the still minutes before the strap called sleep count as asleep when the stager says so. A sleep lab counts from lights out; there healthy adults read about 87 % under 30 and about 80 % over 60 (Mitterling 2015), so this figure reads higher. Compare it with your own nights.";      // 0.150.0 T: N3: Mitterling 2015 (Sleep 38:867), median 87.0 % at 30 or under, 79.7 % over 60
    static final String EFF_SHORT = "Efficiency counts from when you lay still, not from lights out, so it reads higher than a sleep lab's.";      // 0.150.0 T: N3: Mitterling 2015 (Sleep 38:867), median 87.0 % at 30 or under, 79.7 % over 60

    /** (A) '12 min' (settleMin rounded); a dash without a night or a value. */
    static String settleText(Night n) { return n == null || Double.isNaN(n.settleMin) ? "—" : Math.round(n.settleMin) + " min"; }

    /** (B) RMSSD of rr (time order: rrWords' gated list) over the intervals with from <= t < to, by the night value's rule (rmssd: 5 % keep share, pairs under 2.5 s apart,
     *  more than 100 differences), so Rest's first / last 3 h figures and the night figure are one scale. NaN with too few. */
    static double rmssdSpan(List<double[]> rr, double from, double to) {
        int lo = 0; while (lo < rr.size() && rr.get(lo)[0] < from) lo++;
        int hi = lo; while (hi < rr.size() && rr.get(hi)[0] < to) hi++;
        return rmssd(rr, lo, hi, 100);
    }

    /** (D) A window of the night's breathing grid counts as asleep when at least this many of its 300 seconds are asleep (80 %; = BreathEst.MIN_GRAV_S, the wrist window's least). */
    static final int BR_ASLEEP_S = 240;

    /** (D) The windows of the night's breathing grid (breathAll's: s = bedTs, +300, ... while s + 300 <= endTs + 1) with at least BR_ASLEEP_S asleep seconds (n.mark). */
    static int brAsleepWindows(Night n) {
        if (n == null || n.mark == null || n.mark.length == 0) return 0;
        int c = 0;
        for (long s = n.bedTs; s + BreathEst.WIN <= n.endTs + 1; s += BreathEst.WIN) if (asleepIn(n, s) >= BR_ASLEEP_S) c++;
        return c;
    }

    /** (D) Asleep seconds (n.mark == M_ASLEEP) of [s, s + 300). */
    static int asleepIn(Night n, long s) {
        int a = 0;
        for (long t = s; t < s + BreathEst.WIN; t++) { long o = t - n.bedTs; if (o >= 0 && o < n.mark.length && n.mark[(int) o] == M_ASLEEP) a++; }
        return a;
    }

    /** (D) The share of the night's asleep windows (brAsleepWindows) that have a counted breathing value (nightWindows of brAll: optical when clear, else wrist when clear),
     *  0-1; NaN without an asleep window. Recovery v2's breathing quality (RecoveryV2.BR_SHARE_FULL / BR_SHARE_HALF). Worked out from the night in memory; never stored. */
    static double brShare(Night n) {
        int all = brAsleepWindows(n);
        if (all == 0) return Double.NaN;
        int c = 0;
        for (BreathEst.Est e : nightWindows(n.brAll)) if (asleepIn(n, e.start) >= BR_ASLEEP_S) c++;
        return (double) c / all;
    }

    /** (E) Where the night's breathing value came from, in a few words: 'from beats', 'from wrist movement' or 'from beats and wrist movement'; "" without a value. */
    static String brSource(Night n) {
        if (n == null || Double.isNaN(n.brMedian) || n.brWindows <= 0) return "";
        if (n.brWristWindows <= 0) return "from beats";
        if (n.brOpticalWindows <= 0) return "from wrist movement";
        return "from beats and wrist movement";
    }

    /** (E) The night breathing row's label with its source, 'Breathing (from beats and wrist movement)'; plain 'Breathing' without a value. */
    static String brLabel(Night n) { String s = brSource(n); return s.isEmpty() ? "Breathing" : "Breathing (" + s + ")"; }

    /** (E) '; from beats and wrist movement' after Recovery's breathing line; "" without a value. */
    static String brSourceTail(Night n) { String s = brSource(n); return s.isEmpty() ? "" : "; " + s; }

    /** (F) The intervals of rr ({t, ms}, time order) whose record second is asleep in the night's mask (n.mark == M_ASLEEP), as vitals() takes them for the night value. */
    static List<double[]> asleepOnly(Night n, List<double[]> rr) {
        List<double[]> out = new ArrayList<>();
        if (n == null || n.mark == null) return out;
        for (double[] e : rr) { long o = (long) Math.floor(e[0]) - n.bedTs; if (o >= 0 && o < n.mark.length && n.mark[(int) o] == M_ASLEEP) out.add(e); }
        return out;
    }
    // 0.141.0 SLEEPPOLISH end
    // 0.141.0 BREATHV2 begin
    // Night rule 15 (NIGHTBR167 ADOPT M1, pre-registered on his 7 scored H10 nights: mean |bias| 0.54 a minute against 0.71 for the 0.141.0 merge's rule M0, mean -0.06; per window
    // optical f^2 within 1 a minute of the H10's f^2 in 97.8 % of 185; B164 PhysioNet sleep, real respiration reference, ECG beats: 95.8 % of clear windows, MAE 0.32).

    /** brAll's source code for the 0.140.0 optical app-band estimate (BreathEst.opticalWindow, = breathing() bit for bit): kept beside the counted ones as a reference, never counted. */
    static final int BR_SRC_APP = 2;

    /** The heart rate (a minute) that caps window [s, s + 300)'s f^2 search: 60000 / the median of the window's filtered gate-ok intervals (rr: BreathEst.localFilter's output, time
     *  order); with none there, the median of the strap's 1-s heart rate (byte 22, 0 left out) over the window's asleep seconds (n.mark, n.vit); NaN with neither (opticalWindowF2 then
     *  uses the window's own mean interval; a window without intervals has no optical estimate anyway). */
    static double brHr(Night n, List<double[]> rr, long s) {
        int lo = firstAtOrAfter(rr, s), hi = firstAtOrAfter(rr, s + BreathEst.WIN);
        if (hi > lo) { double[] v = new double[hi - lo]; for (int q = lo; q < hi; q++) v[q - lo] = rr.get(q)[1]; return 60000.0 / median(v, 0, v.length); }
        Vit vt = n == null ? null : n.vit;
        if (vt == null || vt.hr == null || n.mark == null) return Double.NaN;
        double[] h = new double[BreathEst.WIN]; int k = 0;
        for (long t = s; t < s + BreathEst.WIN; t++) {
            long o = t - n.bedTs;
            if (o < 0 || o >= vt.hr.length || o >= n.mark.length || n.mark[(int) o] != M_ASLEEP) continue;
            int x = vt.hr[(int) o] & 0xff; if (x > 0) h[k++] = x;
        }
        return k > 0 ? median(h, 0, k) : Double.NaN;
    }

    /** The first index of rr ({t, ms}, t ascending) with t >= x (rr.size() when none). */
    static int firstAtOrAfter(List<double[]> rr, double x) {
        int lo = 0, hi = rr.size();
        while (lo < hi) { int m = (lo + hi) >>> 1; if (rr.get(m)[0] < x) lo = m + 1; else hi = m; }
        return lo;
    }

    /** What the night breathing value was checked against (plain words for the screens; est2_report / nb167, 15 Dec): the beats method on public recordings with a real breathing
     *  sensor (PhysioNet sleep, 95.8 % of clear 5-min windows within 1 a minute) and on his H10 nights against the chest strap's beats (97.8 % of 185 windows). */
    // was: static final String BR_NIGHT_CHECK = "checked against real breathing sensors on public recordings: 96 % within 1 a minute; on your H10 nights 98 % (against the chest strap's beats)";      // 0.141.0 REVIEWFIX (was)
    static final String BR_NIGHT_CHECK = "the method was checked on public recordings (chest ECG beats) against a breathing sensor: 96 % within 1 a minute; on your H10 nights it matched the chest strap's beats in 98 %";      // 0.141.0 REVIEWFIX (N3): whose beats were checked against what
    /** The wrist estimate's check, for the windows where it COUNTS (the optical f^2 estimate not clear): within 1 a minute of the H10's f^2 in 77.3 % of 75 windows on the app's own
     *  windows (wire harness, his 7 scored H10 nights, POST HOC; nb167's grid: 72.3 % of 101). Over every clear wrist window it reads 88.4 % (nb167), which overstates what is used.
     *  No public recordings for the wrist. */
    static final String BR_WRIST_CHECK = "on your H10 nights within 1 a minute of the chest strap's beats in 77 % of the 5-minute stretches where it is used";
    // 0.141.0 BREATHV2 end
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
        if (n.partial) s.append("  ").append(partialNote(n)).append('\n');      // 0.122.0 (F5)
        s.append(String.format(java.util.Locale.US, "  %s %.1f h, asleep %.1f h (%.0f%%), %s\n",
                n.partialStart ? "logged" : "in bed", n.tibH, n.tstH, n.effPct,
                // was: n.partialStart ? "settle-in not known" : String.format(java.util.Locale.US, "settled in %.0f min", n.settleMin)));      // 0.141.0 SLEEPPOLISH (was)
                // was: n.partialStart ? "time still before sleep not known" : String.format(java.util.Locale.US, "still %.0f min before the strap called sleep (it waits about 10 min of stillness; not how fast you fell asleep)", n.settleMin)));      // 0.141.0 SLEEPPOLISH (A)      // 0.144.0 REVIEWFIX (was)
                n.partialStart ? "time still before sleep not known" : String.format(java.util.Locale.US, "still %.0f min before the strap called sleep (it waits at least 10.5 min of stillness; not how fast you fell asleep)", n.settleMin)));      // 0.141.0 SLEEPPOLISH (A)      // 0.144.0 REVIEWFIX: review 144: the same number as SETTLE_NOTE
        // was: s.append(String.format(java.util.Locale.US, "  not asleep while in bed: still %.0f min, awake %.0f min, arm movement %.0f min\n", n.minStill, n.minWake, n.minUp));      // 0.144.0 TEXTS (was)
        s.append(String.format(java.util.Locale.US, "  not asleep while in bed: still %.0f min, awake %.0f min, up %.0f min\n", n.minStill, n.minWake, n.minUp));      // 0.144.0 TEXTS
        if (!Double.isNaN(n.wasoMin)) s.append(String.format(java.util.Locale.US, "  after first sleep: awake %.0f min, %s%s\n", n.wasoMin, wokeWords(n.woke5),      // 0.121.0 (review: 'woke once', not 'woke 1 times'; 'confidence', not 'sure')
                n.stagerApplied ? String.format(java.util.Locale.US, "; V3 wake at 60 %% confidence or more took %.0f min off asleep (frame alone: %.1f h, awake %.0f min)", n.stagerWakeMin, n.tstFrameH, n.wasoFrameMin) : ""));
        s.append("  restless: ");
        if (n.restless.isEmpty()) s.append("none");
        for (long[] x : n.restless) s.append(hm.format(new java.util.Date(x[0] * 1000L))).append(' ').append(x[1] / 60).append(" min  ");
        s.append('\n');
        s.append("  heart rate asleep: mean ").append(f0(n.hrMean)).append(", lowest 5 min ").append(f1(n.hrLow5));      // 0.122.0: asleep seconds; the lowest 5 min from gate-ok beat intervals (0.1 bpm)
        if (n.hrLow5Ts > 0) s.append(" at ").append(hm.format(new java.util.Date(n.hrLow5Ts * 1000L)));
        if (n.hrLow5Src == RHR_B22) s.append(" (from the strap's 1-s heart rate: no 5 minutes with enough clean beat intervals)");
        else if (n.hrLow5Src == RHR_RR) s.append(" (beat intervals, ").append(n.hrLow5Windows).append(" windows)");
        s.append("; in bed: first 30 min ").append(f0(n.hrFirst30)).append(", last 30 min ").append(f0(n.hrLast30)).append('\n');
        s.append("  heart rate by hour asleep");
        for (int q = 0; q < shown(n.hrByHour); q++) s.append(' ').append(f0(n.hrByHour[q]));
        s.append('\n');
        // was: s.append("  breathing ").append(Double.isNaN(n.brMedian) ? "n/a" : brText(n)).append(" per min (").append(n.brWindows).append(" clear 5-min windows asleep")      // 0.141.0 BREATHFUSE (was)
        // was:         .append(Double.isNaN(n.brCi) ? "" : String.format(java.util.Locale.US, ", median +-%.2f", n.brCi)).append("); by hour");      // 0.141.0 BREATHFUSE (was)
        // was: s.append("  breathing ").append(Double.isNaN(n.brMedian) ? "n/a" : brText(n)).append(" per min (").append(n.brWindows).append(" clear 5-min windows asleep").append(brSplit(n))      // 0.141.0 BREATHFUSE: beats / wrist split      // 0.141.0 BREATHV2 (was)
        // was:         .append(Double.isNaN(n.brCi) ? "" : String.format(java.util.Locale.US, "; median +-%.2f", n.brCi)).append("); by hour");      // 0.141.0 BREATHFUSE      // 0.141.0 BREATHV2 (was)
        s.append("  breathing ").append(Double.isNaN(n.brMedian) ? "n/a" : brText(n)).append(" per min (").append(n.brWindows).append(" clear 5-min windows asleep").append(brSplit(n))      // 0.141.0 BREATHV2: beats / wrist split
                .append(Double.isNaN(n.brMedian) ? "" : "; value = median of hourly medians").append(Double.isNaN(n.brCi) ? "" : String.format(java.util.Locale.US, "; window median +-%.2f", n.brCi)).append("); by hour");      // 0.141.0 BREATHV2: night rule 15 (nightBreathing)
        for (int q = 0; q < shown(n.brByHour); q++) s.append(' ').append(f0(n.brByHour[q]));
        s.append('\n');
        // was: if (n.brWristWindows > 0) s.append("  (breathing from wrist movement is less exact than from beats: within 1 a minute of a chest strap in 83 % of 5-min windows, beats 95 %; 8 nights, one person)\n");      // 0.141.0 BREATHFUSE      // 0.141.0 BREATHV2 (was)
        if (n.brWristWindows > 0) s.append("  (breathing from wrist movement is less exact than from beats: " + BR_WRIST_CHECK + ", from beats 98 %; one person)\n");      // 0.141.0 BREATHV2: against the H10's f^2 (wrist where it counts 77.3 % of 75 windows; beats 98.3 % of 180, nb167 97.8 % of 185)
        s.append("  RMSSD ").append(f1(n.rmssd)).append(" ms; by hour");
        for (int q = 0; q < shown(n.rmssdByHour); q++) s.append(' ').append(f0(n.rmssdByHour[q]));
        s.append('\n');
        s.append("  skin ").append(Double.isNaN(n.skinMedian) ? "n/a" : String.format(java.util.Locale.US, "%.2f", n.skinMedian)).append(" C asleep after the warm-up")
                // was: .append(Double.isNaN(n.skinWarmMin) ? "" : " (" + Math.round(n.skinWarmMin) + " min)").append(" (").append(f1(n.skinMin)).append("-").append(f1(n.skinMax)).append(")\n");      // 0.151.1 TRUTH (was)
                .append(Double.isNaN(n.skinWarmMin) ? "" : " (" + Math.round(n.skinWarmMin) + " min)").append(Double.isNaN(n.skinMin) ? "" : " (" + f1(n.skinMin) + "-" + f1(n.skinMax) + " from 90 min after bed)").append("\n");      // 0.151.1 TRUTH
        Spo2.Summary sp = n.spo2;      // 0.122.0: Spo2's gated rule over the asleep window seconds (was: byte 82 70-100, no gate, a one-second 'lowest')
        if (sp == null || sp.validWindows == 0) s.append("  SpO2 (strap estimate): ").append(n.windows).append(" windows, none with 8 counted seconds\n\n");
        else s.append(String.format(java.util.Locale.US, "  SpO2 (strap estimate): %d windows (%d counted), %d counted seconds, median %d%%, lowest window %d%%, windows below 94%%: %s\n\n",
                n.windows, sp.validWindows, n.validN, sp.median, sp.min, Spo2.belowText(sp, sp.below94)));
        return s.toString();
    }

    /** One night as per-minute series for the chart, from bed minus 20 minutes to the end plus 20 minutes. */
    static final class Series {
        long t0;                       // epoch seconds of minute 0
        int n;                         // number of minutes
        float[] hr, rmssd, br, skin;   // NaN where there is no value (rmssd and br hold the 5-minute window value in each of its minutes)
        boolean[] brWrist = new boolean[0];      // 0.141.0 BREATHFUSE: true in the minutes whose br comes from wrist movement (a wrist-gravity window where the optical one is not clear)
        // was: byte[] state;                  // -1 no data, else 0 WAKE, 1 STILL, 2 SLEEP, 3 UP (arm movement)      // 0.144.0 TEXTS (was)
        byte[] state;                  // -1 no data, else 0 WAKE, 1 STILL, 2 SLEEP, 3 UP (after a whole-body movement)      // 0.144.0 TEXTS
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
            if (R18Codec.skinOk(f) && k > 20 && k < 45 && kc[m] < 60) kv[m][kc[m]++] = (float) k;      // 0.122.0: skinOk too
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
        // breathing rate in the clear 5-minute windows (the same estimator as the report; 0.122.0: on the gate-ok intervals, as the night's value)
        // was: for (double[] w : breathing(rrG, t0, t1)) {      // 0.141.0 BREATHFUSE (was)
        se.brWrist = new boolean[n];      // 0.141.0 BREATHFUSE
        // was: for (double[] w : rows(nightWindows(breathAll(nt, rrG, t0, t1)))) {      // 0.141.0 BREATHFUSE: the night's rule on the chart's grid (optical = breathing()'s; wrist from the night's asleep seconds where the optical window is not clear)      // 0.141.0 SLEEPPOLISH (was)
        for (double[] w : rows(nightWindows(breathAll(nt, asleepOnly(nt, rrG), t0, t1)))) {      // 0.141.0 SLEEPPOLISH (F): optical from the asleep seconds only, as the night value (audit Q5); the chart's grid unchanged
            int b = (int) ((((long) w[0]) - t0) / 60L);
            for (int q = b; q < b + 5 && q < n; q++) if (q >= 0) se.br[q] = (float) w[1];
            if (w[3] == BreathEst.SRC_WRIST) for (int q = b; q < b + 5 && q < n; q++) if (q >= 0) se.brWrist[q] = true;      // 0.141.0 BREATHFUSE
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
