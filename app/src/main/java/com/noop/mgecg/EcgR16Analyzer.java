package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the search-back keeps a beat only when it is as sharp as its neighbours; HrGuards checks the finished result (hrGuard: no rate, HRV or QT; afKept151: an AF-like word stays). (HRHOLD) no HRV on the ECG screen unless the report shows it. (QTRULE, QTNOTE) the QT words.
// FILE VERSION 0.148.0 (21 Dec 2026): (J) Result.early148 (EarlyType: the early beats checked and typed; display and the rhythm word only, Result.early unchanged).
// FILE VERSION 0.148.0 (21 Dec 2026): (F) Result.hrMove2m148 (display only: the QT-lag note).
// FILE VERSION 0.145.0 (17 Dec 2026): (ECG) OVERNIGHT 4 (agent beatbench, P2; agent corpus: SHIP): AfScreen's AF-like is confirmed only when the timing model calls the rhythm IRREGULAR and also reaches AF_CONFIRM_P 0.50 (or its strict 'strong' cutoff); else the reading reads Inconclusive (uneven), as 0.82.0 did without the timing model's IRREGULAR. PhysioNet held-out halves: sinus false AF-like 22 -> 10, AF windows kept 233 -> 232 of 302; his 386 heart readings: 0 changes in any field; 1 lab / replay reading AF-like -> Inconclusive, whose RMSSD regime then switches (95.7 -> 84.4 ms, a side effect of the unconfirmed path).
// FILE VERSION 0.119.0 (6 Dec 2026, E1 task 3): Strip.recImp, the lead-off trailer's |I + jQ| per stored record, for CoachRules.split (contact in the report's fix line). No analysis number changes.
// FILE VERSION 0.116.0 (6 Dec 2026): accuracy audit items 4, 8, 9, 11. (4) The report strip trace undoes the strap's analogue high-pass (StrapPole.shift to 0.05 Hz, corner EcgIntervals.STRAP_HP_FC_HZ) before its 0.67-40 Hz filter, and a short record (the first, 245 samples) sits at the END of its second (500 - n), as in the live graph and the replay, not 0.51 s early with a false gap; it holds the strap's start-up step (6-7 mV, ts 0.4 s), so it is kept in rawUv but not drawn and not searched for beats (as 0.115.0 and the replay). (8) Seconds with max |counts| >= LEVEL_STEP_COUNTS (57,000, the +3 % level-step onset) and the LEVEL_RELEASE_S (1.1 s) after them leave the amplitude and averaged-beat set (measureAmplitude, the QT / W1 windows); rhythm, HRV and the beat count keep them. (9) HRV numbers (the X11 NN set: RMSSD, SDNN, pNN50, SD1 / SD2) from fractional beat times (subSample, HRV_SUBSAMPLE; Result.rrFineMs); the rhythm word, early beats, AF screen and Result.rrMs keep whole-sample times (SUBSAMPLE stays false). (11) Result.rAmpUv quotes the averaged-beat table R (the R of the average-beat card, ecg-r) when the table has one from at least 40 beats (QUOTE_TABLE_R; rAmpFrom = "table"); otherwise the per-beat measureAmplitude median as before ("beats").
// FILE VERSION 0.109.0 (3 Dec 2026, X7): saved detector X10 S2 matched-filter pass (MF_PASS) and S3 sub-sample beat times (SUBSAMPLE; peaksFine, intervals in fractional ms). X11 H1 HRV NN set and E1 / R1 rhythm rules (NnFilter, RhythmRule from B1; applyX11, USE_X11_RULES; H1b and R1d held). beforePremature() (X3 M4) is in place but HELD off (QT_SKIP_PREMATURE false). Strip carries the R18 optical heart rate, intervals and wrist accel step per record (StrapDecode.attachR18). peaks() gets an absolute floor (FLOOR_FRAC 0.10 x the median block P99.5 of the energy; THR_FRAC 0.35 kept; A603.8 / K7). Result.qtHtml follows the QT gate (EcgReport.qtReliable). Strip carries the strap's verdict record bytes 26 (reason mask) and 27 (HR byte), the per-record sample map and contact-off counts, and the lead-on index c (StrapDecode, A604.4 / A604.5).
// FILE VERSION 0.89.0 (25 Nov 2026): Result.slowTone (SlowTone.find on the whole reading; decode log 438).
// FILE VERSION 0.76.0 (21 Nov 2026, addenda 365-366): peaks() aligns the beats TWICE (the template of the second pass is built from beats already aligned). Cause: the first template is built from unaligned detector peaks, and a biphasic QRS (lead III on the ankle: about -411 / +126 uV, lobes about 16 ms apart) smears it, so the alignment locked onto either lobe: 7 ms timing jitter against the H10 and 32-36 % of beats cut by the shape gate on the ankle readings; with the second pass 1.4-3.2 ms and 0-1 % (copy A unchanged: 1.1-1.4 ms, 0 %). New diagnostics only (nothing is excluded for them): ALIGN2 (what the old one-pass alignment would have cut, how far the second pass moved the peaks) and LATE_ART (beat windows disturbed 350-650 ms after R) in the R16_ANALYSIS line.
// FILE VERSION 0.103.0 (1 Dec 2026): the AF screen's shortest window is 40 clean beats (AfScreen.MIN_WINDOW, was 64); the 'AF screen not run' hint says about 30 to 60 s of steady hold; 0.84.0 (24 Nov 2026): a shape-blocked reading whose beat gaps the 128-beat screen finds uneven is marked blockedUneven (decode log 426); 0.71.3 (20 Nov 2026): beat-shape gate (ShapeGate: 3 odd beats in a row or 5 % odd among the last 129 withhold the AF screen and the rhythm word; nothing is repaired); 0.39.0 (3 Nov): settling switch (first 12.8 s left out, rounded up to 13 stored seconds), strip keeps the raw uV trace, the strap RMSSD (bytes 29-30) and result code (byte 23) for the report. 0.5.10 (11 Oct): own-validity gate v2 (a short noisy reading is no longer erased by the second pass); contains lastResult and the report hook in strip(); QT per heart-rate band, wide-band detail beat
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) text only (coordinator's Q3 sweep): the summary's QT accuracy words are a median error of about 11 ms with about 1 in 10 readings more than 50 ms off (ECGDELIN C). No analysis change.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Analyses the strap's STORED 500 Hz ECG (history record type 47, layout 16,
 * 1584 bytes) after a session. Pure Java (no Android) so it can be tested
 * off-device against the Python reference.
 *
 * Record: samples @34, 500 x 3 bytes (tag byte bits 1-0 + 2 bytes = 18-bit
 * signed); tag bit 7 = electrode-contact flag (0 in every quality-0 record,
 * 1 in quality 1-3); quality @21; word count @32-33; record index @11.
 *
 * Method (validated 27 Sep 2026 on this project's 24 stored sessions):
 *  - a second is usable if: 500 samples, strap quality >= 1, contact flag on
 *    >= 450 of 500 samples, no sample beyond +-125,000 (clipping guard), no
 *    fast-recovery sample, no lead-off (see "Own-validity gate" below)
 *  - consecutive usable seconds form runs; the first 3 s of each run are
 *    skipped (settling); runs need >= 10 s after that
 *  - beats: 2nd-order Butterworth high-pass 5 Hz + low-pass 20 Hz, run
 *    forward and backward; polarity from the larger tail; energy peaks above
 *    0.35 x the 99.5th percentile of a local 15 s window; >= 330 ms apart;
 *    then each beat is placed where it best matches the session's median
 *    beat shape (+-100 ms window, +-25 ms search). No beat is dropped for
 *    being irregular (that would hide AF).
 *  - intervals only within runs; a beat interval differing by > 20% from
 *    the median of its up-to-4 neighbours is set aside; RMSSD only between
 *    adjacent kept intervals
 *  - if > 15% of intervals are set aside the result is Inconclusive (no HR
 *    or rhythm verdict shown)
 *  - with >= 128 clean intervals, the published AF screen (AfScreen, Dash et
 *    al. 2009) runs on the last 128
 * Checked: over the 30 s before the strap's verdict, our RMSSD fell within
 * the strap's own RMSSD values (+-3 ms) in 13/13 readable sessions.
 *
 * Beat-shape gate (added 28 Sep after a noisy session the strap called
 * Unreadable: 27% of beats misshapen, misplaced beats 13-18% off time slipped
 * past the 20% rule and pushed nRMSSD to 0.090). Each beat (+-100 ms) is
 * correlated with its run's median beat; below 0.8 = bad shape. Intervals
 * touching a bad-shape beat are left out of HR, HRV and the AF screen.
 * Inconclusive if > 15% of intervals fail the rhythm rule OR > 10% of beats
 * fail the shape test. On 25 sessions: all 16 the strap could read (codes 1
 * and 6) give a result (bad shapes 0-9.4%); 6 of 7 it called unreadable
 * (code 2) come out Inconclusive (5.9-82%); RMSSD agreement stays 13/13.
 * Not a diagnosis.
 *
 * Contact and units (added 28 Sep, from the official WHOOP app + this
 * project's data; constants in EcgWhoopSpec):
 *  - a second is also unusable if any sample carries tag bit 6 (the
 *    amplifier's 500 ms fast-recovery window after saturation) or if the
 *    electrode-impedance block @1534 reads lead-off (mean I > 200)
 *  - R-wave amplitude and beat-to-beat noise are reported in microvolts
 *    (R16 = 0.0621 uV/count, derived from R17 = 1 uV/count), measured on the
 *    zero-phase 0.67-40 Hz + 50 Hz-notch signal
 *
 * Own-validity gate (0.5.5, 10 Oct): the strap's quality byte is no longer the
 * gate for beat timing. On the 10 Oct staged run (602 s, nine contact
 * conditions) the shipped quality-3-only rule kept 205 intervals; the optical
 * pulse showed beats still present in 91% / 75% of quality-2 / quality-1
 * seconds. Now a quality 1-2 second counts if the strap does not flag it
 * (contact, fast recovery, lead-off, clipping) AND every beat in it passes our
 * own shape check: analyse() runs twice and the second pass drops any quality
 * 1-2 second that held a misshapen beat. Validity is decided by shape only,
 * never by rhythm, so an irregular stretch cannot be preferentially dropped.
 * Staged run: 409 intervals, HR 58.8 (58.7), RMSSD 22.0 (21.4), 0 irregular /
 * AF-like windows, every interval with an optical pulse pair within 60 ms of
 * it. Morphology (QT, P wave, R height, noise) still uses only quality-3
 * seconds at least SETTLE_S into an unbroken quality-3 stretch, and the
 * breathing R-height series only quality-3 seconds, because the strap's first
 * ~8 s after contact (quality 1) moved QT and noise in the 10 Oct readings.
 * Optical-pulse corroboration was tested and left out: the pulse drops out
 * during muscle tension while the ECG beats stay regular.
 *
 * RR-irregularity screen (added 2 Oct, EcgRhythm): the raw beat timing of the
 * same accepted runs, cut at bad-shape beats, with NO repair and NO premature-beat
 * removal, goes to EcgRhythm (five features, logistic model fitted on the
 * PhysioNet/CinC 2017 training set). It is shown and logged beside the AF screen
 * so the two can be compared on the same recording. Research only.
 */
public final class EcgR16Analyzer {

    static final int FS = 500;
    static final int SETTLE_S = 3;
    static final int MIN_RUN_S = 10;
    /** 0.5.5 own-validity gate: lowest strap quality byte a second may carry (see the class comment). */
    static final int MIN_STRAP_Q = 1;

    private EcgR16Analyzer() {}

    /** The most recent analyse() result, so strip() (called right after it on the same data) can write the report. */
    static volatile Result lastResult;
    private static final ThreadLocal<java.lang.ref.WeakReference<Result>> OWN151 = new ThreadLocal<>();      // 0.151.0 LIGHT: the last analysis made on this thread

    public static final class Result {
        public int recordsIn, usableSeconds, intervals, excluded, early, rhythmOut;
        public int beatsChecked, beatsBadShape;
        /** 0.109.0 (X7-19 / X7b-1): the noise measure of the 0.108 detector pass (no floor), which gates the AF screen; the rhythm word that pass gives (EcgReport.rhythmTile0108), or null. */
        public double noiseFraction0 = Double.NaN; public String[] word0108;
        /** 0.109.0 (X7b-1): the 0.108 pass's shape gate blocked the reading; afHeld0108 = an AF-like result was withdrawn for it (AF_NEEDS_BOTH_GATES). */
        public boolean shapeBlocked0, afHeld0108;
        /** 0.71.3 shape gate (ShapeGate): beats judged / odd / longest odd run among the last 129, and whether the AF screen and rhythm word were withheld. */
        public int shapeBeats, shapeOdd, shapeRun;
        public boolean shapeBlocked;
        /** 0.84.0 diagnostics: what the two timing screens say on a shape-blocked reading (-1 / null when not blocked). Not shown as a verdict. */
        public int blockedAfState = -1; public EcgRhythm.Result blockedRhythm;
        /** 0.84.0 (decode log 426): shape-blocked AND the 128-beat screen found the beat gaps uneven. Shown as "Inconclusive", never as AF-like. */
        public boolean blockedUneven;
        /** 0.5.5: usable seconds the strap rated quality 1-2, and quality 1-2 seconds our shape check dropped. */
        public int lowQSeconds, ownGateDroppedS;
        /** 0.76.0 diagnostics: beats the old one-pass alignment would have cut as odd-shaped / checked, the shift (ms) between the old and the new alignment, and beat windows disturbed 350-650 ms after R (nothing is excluded for them). */
        public int alignOldBad, alignOldChecked, lateArt, lateChecked;
        public double alignShiftMedMs = Double.NaN, alignShiftP95Ms = Double.NaN, lateThrUv = Double.NaN;
        public double noiseFraction;
        public double hr = Double.NaN, rmssd = Double.NaN;
        public transient double hrMove2m148 = Double.NaN;      // 0.148.0 F: (transient: not an analysis output, GoldenTest skips it) how far the strap's heart rate moved in the 2 min before the reading (bpm; EcgOpinion.hrMove148, set by MainActivity), for the QT-lag note
        public transient EarlyType.Result early148;      // 0.148.0 J: (transient: not an analysis output) the E1 flags checked and typed on the strip (EarlyType.check, set by EcgReport.html; display and the rhythm word only)
        /** 0.109.0 (X7b-4, X12 SQI v1, B2 SignalQuality option B): per-beat / per-interval quality of the whole reading, trust words, reasons, repeat prompt; null if off or failed.
         *  Display and the QT gate only: hr / rmssd stay on the run-based intervals. */
        public SignalQuality.Result sqi;
        /** The reading SignalQuality analysed (kept for the re-run with R18 accel in EcgAux.attach) and the 10 s segment QTs given to it (EcgIntervals, as shipped). */
        public transient SignalQuality.Reading sqiReading;
        public double[] sqiSegQt;
        /** 0.109.0 round 4 (X7e-6): the reading's first stored record (sequence number, time stamp) = Strip.firstSeq / startUnix of the same records (readingId). */
        public long readingSeq, readingStart;
        /** 0.109.0 round 4 (X7e-1): the 0.109 analysis failed (fallbackWhy = the error's class) and this is the 0.108 detector pass ("analysed with the previous method"). */
        public boolean fallback0108; public String fallbackWhy = "";
        /** 0.109.0 (X7b-4, X12 R-X12-10): the gated search-back inserted hidden beats into the runs (SQI hidden share >= 0.20). */
        public boolean searchBackRuns;
        /** Beats the search-back added and the sharpness rule kept. */      // 0.155.0 SBTRUE
        public transient int sbKept;      // 0.155.0 SBTRUE
        /** Lead I (wrist to finger): PR, QRS and QT may be given as an estimate for wrist and ankle together. Set by the report from the reading's lead note; true = the usual way. No measurement reads it. */      // 0.155.0 SEGFIX
        public transient boolean leadI155 = true;      // 0.155.0 SEGFIX
        /** 0.109.0 (X7-13, X11 H1 registered, B1 NnFilter): the one NN set behind RMSSD, SDNN, pNN50, SD1/SD2, min/max HR; null with < 10 intervals. */
        public NnFilter.Stats nn;
        /** 0.109.0 (X7-14, X11 E1 / E2 registered, B1 RhythmRule): early-beat flags per interval, uneven count. */
        public RhythmRule.Timing timing;
        /** 0.109.0 (X7-14, X11 R1 registered): the rhythm word decision; null with < 10 intervals (EcgReport.rhythmDecision computes it then). */
        public RhythmRule.Decision rhythmWord;
        public int fastRecoverySeconds, leadOffSeconds;
        public double rAmpUv = Double.NaN, noiseUv = Double.NaN;
        /** 0.116.0 (audit item 11): where rAmpUv came from: "table" (the averaged-beat table R, QUOTE_TABLE_R) or "beats" (median of the single-beat heights, measureAmplitude);
         *  rAmpBeatsUv = the per-beat median whatever rAmpUv quotes. */
        public String rAmpFrom = "beats"; public double rAmpBeatsUv = Double.NaN;
        /** 0.116.0 (audit item 8): stored seconds at or above LEVEL_STEP_COUNTS in the measured runs, and beats left out of the amplitude / averaged-beat set for them. */
        public int levelStepSeconds, levelStepBeats;
        public boolean inverted;
        public boolean screenRun, afLike, inconclusive;
        public double[] dash;
        /** 0.1.7 screen outcome: AfScreen.AF_LIKE / IRREGULAR / NOT_AF_LIKE / INCONCLUSIVE, and its detail. */
        public int afState = AfScreen.INCONCLUSIVE;
        public AfScreen.Outcome af;
        /** 0.80.0: set when the record is not a heartbeat (a 10 Hz test tone, or a beat too small to be one): the reason in plain words. The rhythm is then not judged. */
        public String notHeart;
        // 0.151.0 HRFIX begin
        /** Set when HrGuards found the beat count unsafe: the reason in plain words. No rate, HRV or QT is shown then. */
        public String hrGuard;
        /** KEEPAF: the AF-like word, sentence and colour kept when a guard hides the rate of such a reading; null = no word kept. */
        String[] afKept151;
        /** The rate the guard hid (not shown; it only decides whether AF is judged at this rate, RhythmStatement). */
        Double bandHr151;
        // 0.151.0 HRFIX end
        /** 0.80.0: 10 Hz line of the record, counts (90th percentile of the one-second values). */
        public double tone10Counts = Double.NaN;
        /** 0.80.0: median over the full seconds of the peak-to-peak of the record after a 100 ms moving average is removed and a 20 ms average applied (50 Hz cancels), uV. A heartbeat gives its R-to-S height here. */
        public double fastPpUv = Double.NaN;
        /** The same over pairs of seconds: at 32 bpm or less more than half of the single seconds hold no beat. */      // 0.155.0 SLOWBEAT
        public transient double fastPp2Uv = Double.NaN;      // 0.155.0 SLOWBEAT
        /** 0.83.0 (decode log 423.2, 425): this reading's own start-up decay, when the start-up stayed inside the range: time constant in seconds (NaN when not measurable) and the step in counts. */
        public double startTauS = Double.NaN, startStepCounts = Double.NaN;
        /** 0.89.0 (decode log 438): the slow-tone scale check found in this reading, or null. */
        public SlowTone.Result slowTone;
        /** RR-irregularity screen (EcgRhythm) on the raw beat timing of the accepted runs; null if it did not run. */
        public EcgRhythm.Result rhythm;
        /** 0.3.2 breathing rate from R-wave height and beat timing (research only); null if it did not run. */
        public Breath.Result breath;
        /** EXPERIMENTAL QT from the averaged beat (EcgIntervals); null if it did not run. */
        public EcgIntervals.Result qt;
        /** QT measured separately in 2 or 3 heart-rate bands when the rate changed during the recording (else empty). */
        public List<EcgIntervals.Band> qtBands = new ArrayList<>();
        /** For the report: every beat-to-beat interval (ms), the time its second beat occurred (s from the first
         *  stored second), and whether it touches a beat that failed the shape check. */
        public double[] rrMs = new double[0], rrTimeS = new double[0];
        public boolean[] rrBad = new boolean[0];
        /** 0.116.0 (audit item 9): the same intervals as rrMs (same order, same length) from fractional beat times (HRV_SUBSAMPLE); the HRV numbers (nn) use these. */
        public double[] rrFineMs = new double[0];
        /** For the report: one byte per second of the recording: 0 signal too weak, 1 usable but settling or too
         *  short, 2 measured, 3 contact lost or amplifier recovering. */
        public byte[] secondStates = new byte[0];
        public String note = "";
        /** 0.39.0: stored seconds left out at the start by the settling switch (0 = off). */
        public int settleDroppedS;

        public String toLog() {
            return String.format(Locale.US,
                    "R16_ANALYSIS records=%d usableS=%d intervals=%d excluded=%d rhythmOut=%d " +
                            "badShape=%d/%d early=%d hr=%.1f rmssd=%.1f inconclusive=%b " +
                            "screenRun=%b afLike=%b rAmpUv=%.0f noiseUv=%.0f inverted=%b " +
                            "fastRecoveryS=%d leadOffS=%d lowQS=%d ownDropS=%d gate=2%s",
                    recordsIn, usableSeconds, intervals, excluded, rhythmOut,
                    beatsBadShape, beatsChecked, early, hr, rmssd,
                    inconclusive, screenRun, afLike, rAmpUv, noiseUv, inverted,
                    fastRecoverySeconds, leadOffSeconds, lowQSeconds, ownGateDroppedS,
                    (dash == null ? "" : String.format(Locale.US,
                            " nrmssd=%.4f she=%.3f tp=%d tpRandom=%b",
                            dash[0], dash[1], (int) dash[2], dash[5] > 0.5))
                            + String.format(Locale.US, " SHAPE_GATE beats=%d odd=%d run=%d blocked=%b", shapeBeats, shapeOdd, shapeRun, shapeBlocked)
                            + String.format(Locale.US, " ALIGN2 oldBad=%d/%d shiftMedMs=%.1f shiftP95Ms=%.1f LATE_ART n=%d/%d thrUv=%.0f", alignOldBad, alignOldChecked, alignShiftMedMs, alignShiftP95Ms, lateArt, lateChecked, lateThrUv)
                            + (af == null ? " afState=4 why=not_run" : " " + af.toLog())
                            + (rhythm == null ? " RR_SCREEN not_run" : " RR_SCREEN " + rhythm)
                            + (breath == null ? " BREATH not_run" : " BREATH " + breath)
                            + " " + (sqi == null ? "SQI null" : sqi.toLog())      // 0.109.0 (X7b-4)
                            + (qt == null ? " QT_EXPERIMENTAL not_run" : " QT_EXPERIMENTAL " + qt)
                            + qtBandsLog()
                            + (fallback0108 ? " FALLBACK_0108 why=" + fallbackWhy : ""));      // 0.109.0 round 4 (X7e-1): only on a fallback, so the line is unchanged otherwise
        }

        String qtBandsLog() {
            if (qtBands == null || qtBands.isEmpty()) return "";
            StringBuilder b = new StringBuilder(" QT_BANDS");
            for (EcgIntervals.Band bd : qtBands) {
                b.append(String.format(Locale.US, " [hr=%.0f %s beats=%d qt=%.0f qtcF=%.0f ci=%.0f-%.0f]", bd.hr, bd.res.status,
                        bd.res.beatsUsed, bd.res.qtMs, bd.res.qtcFMs, bd.res.ciLoMs, bd.res.ciHiMs));
            }
            return b.toString();
        }

        public String toHtml() {
            StringBuilder b = new StringBuilder("<b>Stored 500 Hz ECG (from the strap's memory)</b><br>");
            if (fallback0108) b.append("<small><b>Analysed with the previous method</b> (the 0.108.2 beat finder): the new analysis could not finish on this phone (")      // 0.109.0 round 4 (X7e-1)
                    .append(fallbackWhy).append("). QT, T wave and breathing are not measured for this reading.</small><br>");
            if (leadOffSeconds > 0 || fastRecoverySeconds > 0) {
                b.append(String.format(Locale.UK, "<small>Contact: fingers off for %d s, " +
                        "amplifier recovering for %d s (both left out)</small><br>",
                        leadOffSeconds, fastRecoverySeconds));
            }
            if (usableSeconds == 0 || intervals < 10) {
                return b.append("<small>").append(note.isEmpty() ?
                        "Not enough usable stored ECG for an analysis." : note)
                        .append("</small>").toString();
            }
            b.append(String.format(Locale.UK, "<small>%d s usable, %d beat intervals, " +
                    "%d set aside, %d early beat(s)</small><br>", usableSeconds, intervals, excluded, early));
            if (!Double.isNaN(rAmpUv)) {
                b.append(String.format(Locale.UK, "<small>R wave %.2f mV%s &middot; " +
                                "beat-to-beat noise %.0f &micro;V (the chip itself adds ~0.6 " +
                                "&micro;V; the rest is muscle and contact)</small><br>",
                        rAmpUv / 1000.0, inverted ? " (inverted)" : "", noiseUv));
            }
            if (noiseFraction > 0.10) {
                return b.append("<b>Inconclusive</b> &mdash; ")
                        .append(String.format(Locale.UK, "%.0f%% of beats did not look like a clean " +
                                "heartbeat (signal too noisy)", 100 * noiseFraction))
                        .append(", so no heart rate or rhythm verdict. Hold still with firm, steady " +
                                "finger contact and try again.").toString();
            }
            int shareOut = intervals == 0 ? 0 : (int) Math.round(100.0 * rhythmOut / intervals);
            if (inconclusive) {
                // more than 15% of intervals differ by over 20% from their neighbours: no heart-rate
                // number, but say what the AF screen found
                if (afState == AfScreen.AF_LIKE) {
                    return b.append(afLikeHtml()).append(rhythmHtml()).append(qtHtml()).append(sqiHtml()).toString();
                }
                if (afState == AfScreen.IRREGULAR) {
                    return b.append(irregularHtml(shareOut)).append(rhythmHtml()).append(qtHtml()).append(sqiHtml()).toString();
                }
                return b.append("<b>Inconclusive</b> &mdash; ")
                        .append(String.format(Locale.UK, "%d%% of beat intervals were irregular or " +
                                "mis-detected", shareOut))
                        .append(", so no heart rate or rhythm verdict. Hold still with firm, steady " +
                                "finger contact and try again.").append(rhythmHtml()).append(qtHtml()).append(sqiHtml()).toString();
            }
            // was: b.append("Heart rate <b>").append(num0(hr)).append("</b> bpm &middot; HRV (RMSSD) <b>").append(num0(rmssd)).append("</b> ms<br>");      // 0.109.0 round 4 (X7e-4, R1 N11): a dash, never "NaN", on not-heart records      // 0.151.0 HRHOLD (was)
            // was: b.append("Heart rate <b>").append(num0(hr)).append("</b> bpm &middot; HRV (RMSSD) ").append(EcgReport.hrvShown(this) ? "<b>" + num0(rmssd) + "</b> ms<br>" : "not shown<br>");      // 0.109.0 round 4 (X7e-4, R1 N11): a dash, never "NaN", on not-heart records      // 0.151.0 HRHOLD      // 0.155.0 SAMERATE (was)
            b.append("Heart rate <b>").append(num0(EcgReport.reportHr(this))).append("</b> bpm &middot; HRV (RMSSD) ").append(EcgReport.hrvShown(this) ? "<b>" + num0(rmssd) + "</b> ms<br>" : "not shown<br>");      // 0.109.0 round 4 (X7e-4, R1 N11): a dash, never "NaN", on not-heart records      // 0.151.0 HRHOLD      // 0.155.0 SAMERATE
            if (afState == AfScreen.AF_LIKE) {
                b.append(afLikeHtml());
            } else if (afState == AfScreen.IRREGULAR) {
                b.append(irregularHtml(shareOut));
            } else if (afState == AfScreen.NOT_AF_LIKE && dash != null) {
                b.append(String.format(Locale.UK,
                        "<b><font color='#39FF6A'>AF screen (research): no AF-like pattern</font></b> " +
                                "<small>(%d beats; nRMSSD %.3f, entropy %.2f, turning points %s)</small><br>" +
                                "<small>A clean result does not rule anything out.</small>",
                        af.window, dash[0], dash[1], dash[5] > 0.5 ? "random-like" : "not random"));
            } else if (shapeBlocked && blockedUneven) {
                b.append("<small><b>Rhythm inconclusive: uneven beat gaps and odd-shaped beats</b> (").append(shapeOdd).append(" of the last ")
                        .append(shapeBeats).append(" beats had an odd shape). Movement or poor contact can cause both. Hold still with firm, steady finger contact and try again.</small>");
            } else if (shapeBlocked) {
                b.append("<small><b>Rhythm not judged: signal not clean enough</b> (").append(shapeOdd).append(" of the last ")
                        .append(shapeBeats).append(" beats had an odd shape). Hold still with firm, steady finger contact and try again.</small>");
            } else {
                String why = af == null || af.why.isEmpty() ? "not enough clean beats" : af.why;
                b.append("<small>AF screen not run: ").append(why).append(" (this session had ")
                        .append(af == null ? intervals - excluded : af.cleaned)
                        .append(" clean intervals; it needs ").append(AfScreen.MIN_WINDOW)
                        .append(", about 30 to 60 s of steady hold, depending on your heart rate).</small>");
            }
            b.append(rhythmHtml()).append(qtHtml()).append(sqiHtml());
            return b.toString();
        }

        /** 0.109.0 round 4 (X7e-4): a number with no decimals, or a dash when it is NaN or infinite (the same text as String.format(Locale.UK, "%.0f") otherwise). */
        static String num0(double v) { return Double.isNaN(v) || Double.isInfinite(v) ? "&mdash;" : String.format(Locale.UK, "%.0f", v); }

        /** RR-irregularity screen (EcgRhythm), research only. Empty if it did not run. */
        private String rhythmHtml() {
            if (rhythm == null) return "";
            String head;
            switch (rhythm.verdict) {
                case REGULAR:
                    head = "<font color='#39FF6A'>timing looks regular</font>";
                    break;
                case IRREGULAR:
                    head = rhythm.strong ? "<font color='#FF5555'>AF-like pattern</font>"
                            : "<font color='#FFB020'>inconclusive: the rhythm did not look clearly regular</font>";
                    break;
                case CANNOT_ANALYSE:
                    head = "not run (" + rhythm.reason + ")";
                    break;
                default:
                    head = "not calibrated";
                    break;
            }
            StringBuilder s = new StringBuilder("<br><small><b>RR screen (research):</b> ").append(head);
            if (rhythm.features != null) {
                s.append(String.format(Locale.UK, " &middot; %d intervals, nRMSSD %.3f, SampEn %.2f",
                        rhythm.intervals, rhythm.features[0], rhythm.features[4]));
                if (!Double.isNaN(rhythm.probability)) {
                    s.append(String.format(Locale.UK, ", score %.2f", rhythm.probability));
                }
            }
            s.append("<br>Beat timing only. Fitted on PhysioNet AF Holter and CinC 2017 recordings (v4), not checked against AF on this strap. " +
                    "Regular does not mean normal. Not a diagnosis.</small>");
            return s.toString();
        }

        /** EXPERIMENTAL QT from the averaged beat. Empty if it did not run. ST is logged only, never shown. */
        /** 0.109.0 (X7b-4, X12 I4 / B2 4b): the repeat prompt on the ECG screen's stored-result line, when the SQI asks for one. */
        private String sqiHtml() {
            try { String t = SignalQuality.repeatText(sqi); return t == null ? "" : "<br><small>" + t + "</small>"; } catch (RuntimeException e) { return ""; }
        }

        private String qtHtml() {
            if (qt == null) return "";
            StringBuilder s = new StringBuilder("<br><small><b>QT (experimental):</b> ");
            if (EcgReport.qtVetoed(qt)) {      // 0.109.0 (X7-3): the report's QT gate on the ECG screen too
                // was: s.append("not reliable (about ").append(Math.round(qt.qtMs)).append(" ms on the average beat; ").append(EcgReport.qtVetoWhyText(qt.seg))      // 0.151.0 QTRULE (was)
                s.append(HrGuards.noNumber(qt) ? "not reliable (" : "not reliable (about " + Math.round(qt.qtMs) + " ms on the average beat; ").append(EcgReport.qtVetoWhyText(qt.seg))      // 0.151.0 QTRULE
                        .append("). No corrected QT is given for this reading.</small>");
            } else if (qt.status == EcgIntervals.Status.OK) {
                s.append(String.format(Locale.UK,
                        "<b>%.0f ms</b> (this reading, 95%% range %.0f-%.0f, beat sampling only) &middot; QTc Fridericia <b>%.0f ms</b> &middot; %d averaged beats, T wave %.0f &micro;V",
                        qt.qtMs, qt.ciLoMs, qt.ciHiMs, qt.qtcFMs, qt.beatsUsed, qt.tAmpUv));
                String few = ReadingRules.fewBeatsNote(qt.beatsUsed), btw = ReadingRules.betweenReadings();
                if (!few.isEmpty()) s.append("<br><b>").append(few).append("</b>");
                // was: if (!btw.isEmpty()) s.append("<br>").append(btw);      // 0.151.0 QTNOTE (was)
                if (!btw.isEmpty()) s.append("<br>").append(btw).append(" ").append(SafeWords151.QT_NOTE);      // 0.151.0 QTNOTE
                s.append("<br>Wrist-to-finger single lead, not checked against a 12-lead ECG. Smartwatch QTc studies " +
                        "differ from 12-lead by up to about 60 ms. Not a diagnosis.</small>");
            } else {
                s.append("not measured (").append(qt.reason.isEmpty() ? "not enough clean data" : qt.reason)
                        // was: .append("). It needs about 40 clean beats and a clear T wave.</small>");      // 0.151.0 QTRULE (was)
                        .append("). It ").append(SafeWords151.QT_MISSING).append(" It needs " + EcgIntervals.MIN_BEATS + " clean beats and a clear T wave. ").append(SafeWords151.QT_ADVICE).append("</small>");      // 0.151.0 QTRULE
            }
            return s.toString() + segmentsHtml();
        }

        /** 0.7.0: every wave and segment of the averaged beat, shown right on the ECG screen. A value appears only when its 95% range is within +-10 ms. */
        private String segmentsHtml() {
            if (qt == null || qt.seg == null || !qt.seg.valid || qt.beatsUsed < 25) return "";
            EcgSegments.Result g = qt.seg;
            String no = "n/a";
            StringBuilder s = new StringBuilder("<br><br><b>Heartbeat segments</b> <small>(" + g.beats
                    // was: + " beats averaged; a number shows only when its range is within &plusmn;10 ms; the ranges are for this reading only" + (g.beats < ReadingRules.FEW_BEATS ? "; fewer than 60 beats, so ST and T are rougher" : "") + ")</small><br>");      // 0.155.0 SEGFIX (was)
                    + " beats averaged; a number shows only when its range is within &plusmn;10 ms, QT up to 15 in an even, complete reading; the ranges are for this reading only" + (g.beats < ReadingRules.FEW_BEATS ? "; fewer than 60 beats, so ST and T are rougher" : "") + ")</small><br>");      // 0.155.0 SEGFIX
            s.append(String.format(Locale.UK, "Heart rate <b>%.0f</b> &middot; QRS <b>%s</b><br>", g.hrBpm,
                    g.qrsOk ? String.format(Locale.UK, "%.0f ms</b> (&plusmn;%.0f)<b>", g.qrsMs, g.qrsHwMs) : no));
            s.append("P wave <b>").append(g.pPresent ? String.format(Locale.UK, "%.0f &micro;V", Math.abs(g.pAmpUv)) : "not clear").append("</b> &middot; PR <b>")
                    .append(g.prOk ? String.format(Locale.UK, "%.0f ms</b> (&plusmn;%.0f), segment %.0f ms<b>", g.prMs, g.prHwMs, g.prSegMs) : no).append("</b><br>");
            s.append(String.format(Locale.UK, "ST 60 ms after J <b>%s</b> &middot; T wave <b>%s</b><br>",
                    Double.isNaN(g.st60Uv) ? no : String.format(Locale.UK, "%+.0f &micro;V", g.st60Uv),
                    Double.isNaN(g.tAmpUv) ? no : String.format(Locale.UK, "%.0f &micro;V (%.0f%% of R)", Math.abs(g.tAmpUv), 100.0 * Math.abs(g.tOverR))));
            s.append("QT <b>").append(g.qtOk ? String.format(Locale.UK, "%.0f ms</b> (&plusmn;%.0f) &middot; QTc F <b>%.0f</b> / B <b>%.0f", g.qtMs, g.qtHwMs, g.qtcFMs, g.qtcBMs) : no).append("</b><br>");
            if (g.pBlocksTotal > 0) s.append("P wave in 10-beat averages <b>").append(g.pBlocksFound).append(" of ").append(g.pBlocksTotal).append("</b>")
                    .append(Double.isNaN(g.pBlockLagSdMs) ? "" : String.format(Locale.UK, " &middot; PR drift &plusmn;%.1f ms", g.pBlockLagSdMs)).append("<br>");
            if (!Double.isNaN(g.tpLevelUv) || !Double.isNaN(g.tpeMs)) {
                s.append("TP segment <b>").append(Double.isNaN(g.tpLevelUv) ? "n/a" : String.format(Locale.UK, "%+.0f &micro;V", g.tpLevelUv))
                        .append("</b> &middot; Tp-Te <b>").append(g.qtOk && !Double.isNaN(g.tpeMs) ? String.format(Locale.UK, "%.0f ms", g.tpeMs) : "n/a").append("</b><br>");
            }
            // was: s.append("U wave <b>").append(g.uPresent ? String.format(Locale.UK, "seen, %.0f &micro;V, %.0f ms after the T wave ends", g.uAmpUv, g.uAfterTEndMs) : "not seen").append("</b>");      // 0.155.0 SEGFIX (was)
            s.append("U wave <b>").append(g.uPresent ? String.format(Locale.UK, "seen, %.0f &micro;V, %.0f ms after the T wave ends", g.uAmpUv, g.uAfterTEndMs) : EcgSegments.uWords(g)).append("</b>");      // 0.155.0 SEGFIX
            if (leadI155 && (g.prOk || g.qrsOk || g.qtOk)) s.append("<br><small>With wrist and ankle together, about:").append(g.prOk ? " PR " + Math.round(LeadEstimate.pr(g.prMs)) + " ms." : "").append(g.qrsOk ? " QRS " + Math.round(LeadEstimate.qrs(g.qrsMs)) + " ms." : "").append(g.qtOk ? " QT " + Math.round(LeadEstimate.qt(g.qtMs)) + " ms." : "").append(" Estimates: one wrist lead reads them short.</small>");      // 0.155.0 SEGFIX
            if (!g.uPresent) s.append(" <small>(found in about half of cases where a cardiologist marks one, less often above 70 bpm; not seeing it does not mean it is absent)</small>");
            // was: s.append("<br><small>Research only. Tested against 104 annotated ECGs: typical error 8 ms for QRS, 10 for PR, 12 for QT; ST is a measurement only.</small>");      // 0.149.0 Q (was)
            s.append("<br><small>Research only. Tested against 104 annotated ECGs: typical error 8 ms for QRS and 10 for PR; QT median error about 11 ms, about 1 in 10 readings more than 50 ms off; ST is a measurement only.</small>");      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)
            return s.toString();
        }

        private String afLikeHtml() {
            return String.format(Locale.UK,
                    "<b><font color='#FF5555'>AF screen (research): AF-like pattern</font></b><br>" +
                            "<small>Last %d cleaned beats%s: nRMSSD %.3f, entropy %.2f, turning points %s. " +
                            "%d merged, %d split, %d premature beat(s) removed first. Frequent premature " +
                            "beats, poor contact or movement can also look like this. Not a diagnosis.</small>",
                    af.window, af.window == AfScreen.WINDOW ? " (both halves agree)" : "",
                    dash[0], dash[1], dash[5] > 0.5 ? "random-like" : "not random",
                    af.merged, af.split, af.premature);
        }

        private String irregularHtml(int shareOut) {
            return String.format(Locale.UK,
                    "<b><font color='#FFB020'>Irregular rhythm, cause unclear</font></b><br>" +
                            "<small>%d%% of beat intervals differ by more than 20%% from their neighbours%s. " +
                            "Frequent premature beats, mis-detected beats or an irregular rhythm can each do " +
                            "this and the screen cannot tell them apart here. This is not reassuring and not " +
                            "a diagnosis. Hold still with firm, steady finger contact and try again.</small>",
                    shareOut, af != null && af.rawAfLike ? ", and the uncleaned series is AF-like" : "");
        }
    }

    // ---------------------------------------------------------------- decode

    static int u32(byte[] f, int o) {
        return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8) | ((f[o + 2] & 0xff) << 16) | ((f[o + 3] & 0xff) << 24);
    }

    static boolean usable(byte[] f) {
        if (f.length != 1584) return false;
        if (((f[32] & 0xff) | ((f[33] & 0xff) << 8)) != 500) return false;
        if ((f[21] & 0xff) < MIN_STRAP_Q) return false;   // 0.5.5: quality 1-2 admitted, then checked by shape
        int contact = 0, maxAbs = 0;
        for (int k = 0; k < 500; k++) {
            int o = 34 + 3 * k;
            int t = f[o] & 0xff;
            contact += (t >> 7) & 1;
            int v = sample(f, k);
            maxAbs = Math.max(maxAbs, Math.abs(v));
        }
        return contact >= 450 && maxAbs < 125000
                && EcgWhoopSpec.r16FastRecoveryCount(f) == 0
                && EcgWhoopSpec.r16LeadOffMeanI(f) <= EcgWhoopSpec.LEAD_OFF_I_THRESHOLD
                && EcgWhoopSpec.r16LeadOffMeanMag(f) <= EcgWhoopSpec.LEAD_OFF_MAG_THRESHOLD;
    }

    /** The strap's own artifact flags for one second: lost contact, an amplifier recovery sample, or a high lead-off impedance. */
    /** The strap's quality byte (0-3) for the second that holds sample p of a run. */
    static int strapQ(List<byte[]> use, int p) {
        return use.get(Math.max(0, Math.min(use.size() - 1, p / FS)))[21] & 0xff;
    }

    /** Record sequence number of the second that holds sample p of a run. */
    static long seqOf(List<byte[]> use, int p) {
        return u32(use.get(Math.max(0, Math.min(use.size() - 1, p / FS))), 11) & 0xffffffffL;
    }

    static boolean tagFlag(byte[] f) {
        if (f.length != 1584) return false;
        int contact = 0;
        for (int k = 0; k < 500; k++) contact += ((f[34 + 3 * k] & 0xff) >> 7) & 1;
        return contact < 450 || EcgWhoopSpec.r16FastRecoveryCount(f) > 0
                || EcgWhoopSpec.r16LeadOffMeanI(f) > EcgWhoopSpec.LEAD_OFF_I_THRESHOLD
                || EcgWhoopSpec.r16LeadOffMeanMag(f) > EcgWhoopSpec.LEAD_OFF_MAG_THRESHOLD;
    }

    static int sample(byte[] f, int k) {
        int o = 34 + 3 * k;
        int raw = ((f[o] & 0x03) << 16) | ((f[o + 1] & 0xff) << 8) | (f[o + 2] & 0xff);
        return raw >= 131072 ? raw - 262144 : raw;
    }

    // --------------------------------------------------------------- filters

    static double[][] coeffs(boolean low, double fc) {
        double K = Math.tan(Math.PI * fc / FS), q = 1 / Math.sqrt(2), n = 1 / (1 + K / q + K * K);
        double[] b = low ? new double[]{K * K * n, 2 * K * K * n, K * K * n} : new double[]{n, -2 * n, n};
        double[] a = {1, 2 * (K * K - 1) * n, (1 - K / q + K * K) * n};
        return new double[][]{b, a};
    }

    static double[] biquad(double[] x, double[] b, double[] a) {
        double[] y = new double[x.length];
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        for (int i = 0; i < x.length; i++) {
            double o = b[0] * x[i] + b[1] * x1 + b[2] * x2 - a[1] * y1 - a[2] * y2;
            x2 = x1; x1 = x[i]; y2 = y1; y1 = o; y[i] = o;
        }
        return y;
    }

    static double[] reverse(double[] x) {
        double[] r = new double[x.length];
        for (int i = 0; i < x.length; i++) r[i] = x[x.length - 1 - i];
        return r;
    }

    static double[] filtfilt(double[] x) {
        boolean[] kinds = {false, true};          // high-pass 5 Hz, then low-pass 20 Hz
        double[] fcs = {5.0, 20.0};
        for (int i = 0; i < 2; i++) {
            double[][] c = coeffs(kinds[i], fcs[i]);
            x = biquad(x, c[0], c[1]);
            x = reverse(biquad(reverse(x), c[0], c[1]));
        }
        return x;
    }

    static double percentile(double[] v, int from, int to, double p) {   // numpy 'linear'
        double[] a = Arrays.copyOfRange(v, from, to);
        Arrays.sort(a);
        double pos = p / 100.0 * (a.length - 1);
        int f = (int) Math.floor(pos), c = Math.min(f + 1, a.length - 1);
        return a[f] + (a[c] - a[f]) * (pos - f);
    }

    // ----------------------------------------------------------------- beats

    /** 0.76.0: number of template alignments (1 = the old behaviour); a third pass changed nothing on the real readings (peaks stay within 2 ms). */
    static final int ALIGN_PASSES = 2;

    static List<Integer> peaks(double[] x) { return peaks(x, ALIGN_PASSES); }

    /** 0.109.0 (X7-12, X3 M4): a beat whose NEXT interval is shorter than this x the run's median interval is left out of the QT average (its T wave runs into the early beat). */
    static final double QT_NEXT_RR_FRAC = 0.80;
    /** HELD in 0.109.0 (false = the 0.108 QT average): X3 M4 is measured on simulated skin only (no registered held-out test); the build plan admits QT / interval changes only with W1's word. */
    static final boolean QT_SKIP_PREMATURE = false;
    /** The peaks of one run whose next interval is under frac x the median interval of that run. X3 M4 (SKIN SIM, exact LabD waveforms): LabD 20 / 21 / 22 QT 648 -> 436 / 446 / 460 ms
     *  (envelope 432), 19 / 23 / 24 unchanged within 2 ms; on his heart at most one early beat per reading, so about no effect. Pure. */
    static java.util.Set<Integer> beforePremature(List<Integer> pk, double frac) {
        java.util.Set<Integer> out = new java.util.HashSet<>();
        if (pk == null || pk.size() < 4) return out;
        double[] rr = new double[pk.size() - 1];
        for (int i = 0; i + 1 < pk.size(); i++) rr[i] = pk.get(i + 1) - pk.get(i);
        double[] srt = rr.clone(); Arrays.sort(srt);
        double med = srt.length % 2 == 1 ? srt[srt.length / 2] : (srt[srt.length / 2 - 1] + srt[srt.length / 2]) / 2.0;
        for (int i = 0; i < rr.length; i++) if (rr[i] < frac * med) out.add(pk.get(i));
        return out;
    }

    /** Local threshold: this fraction of the 99.5th percentile of the energy (5-20 Hz signal squared) over the 15 s around each 5 s block. Unchanged (0.20 was tested and HELD: extra beats 63 -> 135 on 126 heart readings, A603.8). */
    static final double THR_FRAC = 0.35;
    /** 0.109.0 (X7-1, A603.8 / K7, D2 fix 1 floor only): absolute floor = FLOOR_FRAC x the median over the 5 s blocks of each block's 99.5th energy percentile.
     *  Stops beat-free blocks (silence after a replay, contact on with no heart) from getting a threshold from noise. Re-scored on the corpus port: 0 of 126 heart readings changed,
     *  replay extra beats 207 -> 47 (readings with extras 23 -> 4). FLOOR_FRAC = 0 gives the 0.108 detector back. */
    static final double FLOOR_FRAC = 0.10;

    /** The floor of peaks() for the energy e and block length w (numpy median of the block values, as the port). Pure. */
    static double detectorFloor(double[] e, int w) {
        int n = e.length;
        if (FLOOR_FRAC <= 0 || n == 0) return 0;
        double[] blk = new double[(n + w - 1) / w];
        int nb = 0;
        for (int s = 0; s < n; s += w) blk[nb++] = percentile(e, s, Math.min(n, s + w), 99.5);
        Arrays.sort(blk, 0, nb);
        double med = nb % 2 == 1 ? blk[nb / 2] : (blk[nb / 2 - 1] + blk[nb / 2]) / 2.0;
        return FLOOR_FRAC * med;
    }

    static List<Integer> peaks(double[] x, int passes) { return peaksFine(x, passes).pk; }

    /** 0.109.0 (X7-16, X10 S1-S3): the beats and their sub-sample offsets (frac, samples, by beat index) from the last alignment pass. */
    static final class Peaks { List<Integer> pk = new ArrayList<>(); java.util.Map<Integer, Double> frac = new java.util.HashMap<>();
        double fracOf(int p) { Double f = frac.get(p); return f == null ? 0.0 : f; } }

    /** X10 S2 (registered, TEST once; X10/method.txt): matched-filter pass that adds beats with correlation >= 0.95 to the reading's own average beat. X10 TEST replays
     *  754 -> 767 of 768 found, false 9 -> 0; lead-I heart 1986 -> 1990 of 1992, no new false beats. false = the 0.108 peak list. */
    static final boolean MF_PASS = false;      // DROPPED (Z2 final, XR4: 5 false splits of a normal interval on heart readings without an H10); mfGate kept for the record
    static final double MF_CORR = 0.95, MF_GAIN = 0.15;
    /** X10 S3: sub-sample beat time from the last alignment pass (parabola through the correlation peak). false = whole samples. */
    static final boolean SUBSAMPLE = false;      // HELD (Z2 row 30c): V1 combined build turned LabD D07-D09 / D30 Regular -> Inconclusive; until its ablation clears it
    /** 0.116.0 (audit item 9): the sub-sample beat times (X10 S3) for the HRV numbers only (Result.rrFineMs -> the X11 NN set). The rhythm word, early beats, AF screen,
     *  Result.rrMs and the breathing estimate keep whole-sample times, so the reason SUBSAMPLE is held (rhythm words on LabD) does not apply. On a 2 ms grid RMSSD^2 gains about 2 ms^2:
     *  +0.3..0.7 % at 11-20 ms, +10 % at 3 ms. false = HRV on whole-sample times as in 0.115.0. */
    static final boolean HRV_SUBSAMPLE = true;
    /** 0.116.0 (audit item 8): the strap's +3 % level step starts at 57,446 counts (decode log; levels.py on the held pulls); a stored second whose max |counts| reaches this,
     *  and the LEVEL_RELEASE_S after it, leave the amplitude and averaged-beat set. Copy A on the wrist never reaches it (max 38.5k); B / C on the ankle or moving: 2-7 s per pull. */
    static final int LEVEL_STEP_COUNTS = 57000;
    static final double LEVEL_RELEASE_S = 1.1;
    /** 0.116.0 (audit item 11): Result.rAmpUv = the averaged-beat table R (EcgIntervals.Result.rAmpUv; with RQS_WIDE the 0.5-150 Hz beat, strap pole undone) when the table has one,
     *  so the report, the strip scale and the average-beat card quote one R (p97: 1050 per-beat vs 1060 table vs 1121 wide). false = always the per-beat median (0.115.0). */
    static final boolean QUOTE_TABLE_R = true;

    /** S2: y = the polarity-corrected 5-20 Hz trace peaks() uses; pk = its peak list (sorted). Returns the merged sorted list. Pure. */
    static List<Integer> matchedFilterPass(double[] y, List<Integer> pk, int refr) {
        int n = y.length, H = 50, W = 100;
        if (pk.size() < 5 || n < W + 2) return pk;
        List<Integer> good = new ArrayList<>();
        for (int p : pk) if (p - H >= 0 && p + H < n) good.add(p);
        if (good.size() < 5) return pk;
        double[] tm = new double[W], col = new double[good.size()];
        for (int j = 0; j < W; j++) { for (int g = 0; g < good.size(); g++) col[g] = y[good.get(g) - H + j]; tm[j] = medianOf(col); }
        double mt = 0; for (double v : tm) mt += v; mt /= W;
        double tn2 = 0; for (int j = 0; j < W; j++) { tm[j] -= mt; tn2 += tm[j] * tm[j]; }
        if (!(tn2 > 0)) return pk;
        int m = n - W + 1; double[] c = new double[m], g = new double[m];
        double sy = 0, sy2 = 0; for (int j = 0; j < W; j++) { sy += y[j]; sy2 += y[j] * y[j]; }
        for (int i = 0; i < m; i++) {
            if (i > 0) { double a = y[i - 1], b = y[i + W - 1]; sy += b - a; sy2 += b * b - a * a; }
            double num = 0; for (int j = 0; j < W; j++) num += y[i + j] * tm[j];
            double var = Math.max(sy2 - sy * sy / W, 1e-12);
            c[i] = num / Math.sqrt(var * tn2); g[i] = num / tn2;
        }
        List<int[]> cand = new ArrayList<>();
        for (int i = 1; i <= n - 101 && i + 1 < m; i++) if (c[i] >= MF_CORR && c[i] >= c[i - 1] && c[i] >= c[i + 1] && g[i] >= MF_GAIN) cand.add(new int[] { i });
        final double[] cc = c;
        cand.sort((u, v) -> Double.compare(cc[v[0]], cc[u[0]]));
        List<Integer> all = new ArrayList<>(pk), added = new ArrayList<>();
        for (int[] ci : cand) {
            int q = ci[0] + H; boolean ok = true;
            for (int p : all) if (Math.abs(q - p) < refr) { ok = false; break; }
            if (ok) { all.add(q); added.add(q); }
        }
        if (added.isEmpty()) return pk;
        added = mfGate(pk, added);      // 0.109.0 (X7-16b): fills only, no splits of a normal interval
        if (added.isEmpty()) return pk;
        all = new ArrayList<>(pk); all.addAll(added);
        java.util.Collections.sort(all);
        return all;
    }

    /** 0.109.0 (X7-16b, XR4 problem 2): an S2 beat is kept only where it fills a missing beat: the gap it falls in (between two original peaks) is at least MF_GAP x the median of
     *  the up to 4 original intervals around it; or the reading is at half rate throughout (at least MF_SHARE of the original gaps receive one, LabD 26-28 alternating small beats).
     *  XR4 (126 heart pulls): S2 added 18 beats in 9 pulls, 13 fills of missed beats and 5 false splits of a normal 890-1070 ms interval; the splits sit at 1.0 x the median. Stated, not fitted per reading. */
    static final double MF_GAP = 1.5, MF_SHARE = 0.20;
    static List<Integer> mfGate(List<Integer> pk, List<Integer> added) {
        int m = pk.size(); if (m < 3) return new ArrayList<>();
        double[] rr = new double[m - 1]; for (int i = 0; i + 1 < m; i++) rr[i] = pk.get(i + 1) - pk.get(i);
        java.util.Set<Integer> gapsHit = new java.util.HashSet<>(); List<Integer> fill = new ArrayList<>();
        for (int q : added) {
            int gi = -1; for (int i = 0; i + 1 < m; i++) if (pk.get(i) < q && q < pk.get(i + 1)) { gi = i; break; }
            if (gi < 0) continue;
            gapsHit.add(gi);
            int a = Math.max(0, gi - 2), b = Math.min(rr.length, gi + 3); double[] loc = new double[b - a - 1]; int c = 0;
            for (int i = a; i < b; i++) if (i != gi) loc[c++] = rr[i];
            double med = c > 0 ? medianOf(Arrays.copyOf(loc, c)) : rr[gi];
            if (rr[gi] >= MF_GAP * med) fill.add(q);
        }
        if (gapsHit.size() >= MF_SHARE * rr.length) return added;      // half rate throughout: every candidate stays
        return fill;
    }

    static double medianOf(double[] a) { double[] s = a.clone(); Arrays.sort(s); int k = s.length / 2; return s.length % 2 == 1 ? s[k] : (s[k - 1] + s[k]) / 2.0; }

    static Peaks peaksFine(double[] x, int passes) { return peaksFine(x, passes, true); }

    /** v109 false = the 0.108 detector (no floor, no matched-filter pass): used only for the 0.108 noise measure that gates the AF screen and the rhythm word (X7-19). */
    static Peaks peaksFine(double[] x, int passes, boolean v109) {
        Peaks out = new Peaks();
        int n = x.length;
        double[] y = filtfilt(x);
        double hi = percentile(y, 0, n, 99.5), lo = -percentile(y, 0, n, 0.5);
        if (lo > hi) for (int i = 0; i < n; i++) y[i] = -y[i];
        double[] e = new double[n];
        for (int i = 0; i < n; i++) e[i] = y[i] * y[i];
        int w = 5 * FS;
        double[] thr = new double[n];
        double floor = v109 ? detectorFloor(e, w) : 0;      // 0.109.0 (X7-1): absolute floor, applied after the local threshold
        for (int s = 0; s < n; s += w) {
            double t = Math.max(THR_FRAC * percentile(e, Math.max(0, s - w), Math.min(n, s + 2 * w), 99.5), floor);
            for (int i = s; i < Math.min(n, s + w); i++) thr[i] = t;
        }
        List<Integer> pk = new ArrayList<>();
        int last = Integer.MIN_VALUE / 2, refr = (int) (0.33 * FS);
        for (int i = 1; i < n - 1; i++) {
            if (e[i] > thr[i] && e[i] >= e[i - 1] && e[i] >= e[i + 1] && i - last >= refr) {
                pk.add(i); last = i;
            }
        }
        if (MF_PASS && v109) pk = matchedFilterPass(y, pk, refr);      // 0.109.0 (X7-16, X10 S2)
        // template alignment (0.76.0: repeated; each pass builds its template from the beats the pass before aligned)
        int h = (int) (0.10 * FS), L = (int) (0.025 * FS);
        for (int pass = 0; pass < Math.max(1, passes); pass++) {
        List<Integer> good = new ArrayList<>();
        for (int p : pk) if (p - h - L >= 0 && p + h + L < n) good.add(p);
        if (good.size() < 5) { out.pk = pk; return out; }
        boolean lastPass = pass == Math.max(1, passes) - 1;
        double[] tmpl = new double[2 * h];
        double[] col = new double[good.size()];
        for (int j = 0; j < 2 * h; j++) {
            for (int g = 0; g < good.size(); g++) col[g] = y[good.get(g) - h + j];
            double[] s = col.clone();
            Arrays.sort(s);
            int m = s.length / 2;
            tmpl[j] = s.length % 2 == 1 ? s[m] : (s[m - 1] + s[m]) / 2.0;
        }
        double tm = 0;
        for (double v : tmpl) tm += v;
        tm /= tmpl.length;
        double tn = 0;
        for (int j = 0; j < tmpl.length; j++) { tmpl[j] -= tm; tn += tmpl[j] * tmpl[j]; }
        tn = Math.sqrt(tn) + 1e-9;
        List<Integer> ref = new ArrayList<>();
        java.util.Map<Integer, Double> fr = new java.util.HashMap<>();
        double[] cl = new double[2 * L + 1];
        for (int p : pk) {
            int q = p;
            if (!(p - h - L >= 0 && p + h + L < n)) { ref.add(p); continue; }
            double fq = 0;
            {
                double best = -2;
                int bl = 0;
                for (int l = -L; l <= L; l++) {
                    int a0 = p + l - h;
                    double wm = 0;
                    for (int j = 0; j < 2 * h; j++) wm += y[a0 + j];
                    wm /= 2 * h;
                    double dot = 0, wn = 0;
                    for (int j = 0; j < 2 * h; j++) {
                        double d = y[a0 + j] - wm;
                        dot += d * tmpl[j];
                        wn += d * d;
                    }
                    double c = dot / (Math.sqrt(wn) * tn + 1e-9);
                    cl[l + L] = c;
                    if (c > best) { best = c; bl = l; }
                }
                q = p + bl;
                if ((SUBSAMPLE || HRV_SUBSAMPLE) && lastPass) fq = subSample(cl, bl + L);      // 0.109.0 (X7-16, X10 S3); 0.116.0: also for HRV_SUBSAMPLE (the beat list itself does not change)
            }
            if (ref.isEmpty() || q - ref.get(ref.size() - 1) >= refr) { ref.add(q); if (fq != 0) fr.put(q, fq); }
        }
        pk = ref;
        if (lastPass) out.frac = fr;
        }
        out.pk = pk;
        return out;
    }

    /** X10 S3: parabola through c[j-1], c[j], c[j+1] around the best lag j; the offset in samples (0 at the ends or when not a maximum). Pure. */
    static double subSample(double[] c, int j) {
        if (j <= 0 || j >= c.length - 1) return 0;
        double den = c[j - 1] - 2 * c[j] + c[j + 1];
        return den < 0 ? 0.5 * (c[j - 1] - c[j + 1]) / den : 0;
    }

    // --------------------------------------------------------------- analyse

    /**
     * @param records stored R16 frames (1584 bytes each), any order
     * 0.5.5: two passes. The first finds quality 1-2 seconds holding a misshapen beat; the second
     * analyses again without them. Quality-3 seconds are treated exactly as before.
     */
    /** 0.39.0: Settings switch "ecg_settle128" (research): leave out the first 12.8 s after the first sample; read through EcgReport.appCtx. */
    static boolean settleOn() {
        try {
            android.content.Context c = EcgReport.appCtx;
            return c != null && c.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE).getBoolean("ecg_settle128", false);
        } catch (Throwable t) { return false; }
    }

    /** 0.39.0: the first stored record that holds samples is second 0; records 0-12 go, so analysis starts at 13.0 s (12.8 s rounded up to a whole stored second). Pure. */
    static final int SETTLE_RECORDS = 13;
    static List<byte[]> dropSettling(List<byte[]> records, int nRec) {
        long first = Long.MAX_VALUE;
        for (byte[] f : records) if (f.length == 1584 && EcgWhoopSpec.r16Count(f) > 0) first = Math.min(first, u32(f, 11) & 0xffffffffL);
        if (first == Long.MAX_VALUE) return records;
        List<byte[]> out = new ArrayList<>();
        for (byte[] f : records) if (f.length != 1584 || (u32(f, 11) & 0xffffffffL) >= first + nRec) out.add(f);
        return out;
    }

    public static Result analyse(List<byte[]> records) {
        boolean settle = settleOn();
        List<byte[]> all = records;
        if (settle) records = dropSettling(records, SETTLE_RECORDS);
        SignalQuality.Reading sqRd = null; SignalQuality.Result sq = null;
        if (SQI_ON) try {      // 0.109.0 (X7b-4, X12 I1-I4, B2): signal quality of the WHOLE reading (`all`: the SQI has its own span rules), app detector on the blanked reading
            if (SQI_LENGTH_FIRST && SignalQuality.overMaxSamples(all)) sq = SignalQuality.tooLong();      // 0.109.0 round 4 (X7e-2, R1 S2): > 20 min = not checked, decided before the whole-reading data and detector are built
            else {
                sqRd = SignalQuality.fromRecords(all);
                if (sqRd != null) {
                    List<Integer> pk = peaks(SignalQuality.blanked(sqRd));      // the app 0.109 detector (THR 0.35, floor 0.10), whole reading, not per run
                    int[] b = new int[pk.size()];
                    for (int i = 0; i < b.length; i++) b[i] = pk.get(i);
                    sq = SignalQuality.analyse(sqRd, b);                         // search-back on, floor 0.10
                } else sq = SignalQuality.analyse(null, null);                  // valid = false
            }
        } catch (Throwable t) { sq = null; sqRd = null; }
        if (SQI_LENGTH_FIRST && (sq == null || !sq.valid)) sqRd = null;      // 0.109.0 round 4 (X7e-2): the reading is kept only for a valid SQI (EcgAux.attach re-runs only those)
        final boolean sb = SEARCH_BACK && sq != null && sq.valid && sq.searchBack;      // 0.109.0 (X7b-4, R-X12-10): the reading's hidden share >= 0.20
        Result g0 = null;      // 0.109.0 (X7b-1): the 0.108 detector pass (no floor), only for the rhythm-word gates; nothing else is taken from it
        if (GATE_ON_0108) try { g0 = analyseAll(records, false, null, false); } catch (RuntimeException | OutOfMemoryError ex) { g0 = null; }      // round 4 (X7e-1): OOM too
        Result res;
        boolean fellBack = false;
        if (FAIL_SOFT) {
            try { res = analyseAll(records, true, g0, sb); }
            catch (RuntimeException | OutOfMemoryError ex) {      // 0.109.0 round 4 (X7e-1, R1 S1): the 0.109 pass failed (a 120 min reading ran out of memory at 128 / 160 MB): the 0.108 pass instead
                sqRd = null;      // free it before the fallback works
                res = fallback0108(records, g0, ex);
                fellBack = true;
            }
        } else res = analyseAll(records, true, g0, sb);
        if (g0 != null) try { res.word0108 = EcgReport.rhythmTile0108(g0); } catch (RuntimeException ex) { res.word0108 = null; }
        if (fellBack) { res.sqi = null; res.sqiReading = null; res.searchBackRuns = false; }      // the fallback carries nothing of the 0.109 analysis
        else { res.sqi = sq; res.sqiReading = sqRd; res.searchBackRuns = sb; }
        if (sb && !fellBack && res.sbKept == 0) try { SignalQuality.Result q1 = SignalQuality.analyse(sqRd, sq.detected, false, SignalQuality.FLOOR_FRAC); q1.reasons.remove(SignalQuality.MISSED_BEATS); sq = q1; res.sqi = q1; res.searchBackRuns = false; } catch (RuntimeException ignored) { }      // none was kept: the words "recomputed with them" and the score of that pass do not belong to this reading      // 0.155.0 SBTRUE
        readingId(all, res);      // 0.109.0 round 4 (X7e-6, R1 N3): which reading this is, so EcgAux.attach never mixes a Result and a Strip of different readings
        if (!fellBack && sq != null && sq.valid) {
            if (SQI_SEG_QT) try { res.sqiSegQt = sqiSegmentQt(sqRd, sq); if (res.sqiSegQt != null) sq.setSegmentQt(res.sqiSegQt); } catch (Throwable t) { res.sqiSegQt = null; }
            try { sqiQtGate(res); } catch (RuntimeException ignored) { }
        }
        if (settle) { res.settleDroppedS = all.size() - records.size(); res.recordsIn = all.size(); }      // recordsIn stays the full count so strip() still matches it
        if (res.qt != null && res.qt.seg != null && res.qt.seg.qtOk && res.qt.status != EcgIntervals.Status.OK) { res.qt.seg.qtOk = false; if (res.qt.seg.sqiWhy == null) res.qt.seg.sqiWhy = res.qt.reason; }      // a QT the tile calls "not measured" was printed as a number in the table below it      // 0.155.0 QTONEGATE
        try { HrGuards.apply(res, all); } catch (Throwable e) { HrGuards.failed(e, all.size()); }      // 0.151.0 HRFIX
        try { openQt155(res); } catch (RuntimeException ignored) { }      // 0.155.0 SEGFIX
        lastResult = res;
        OWN151.set(new java.lang.ref.WeakReference<Result>(res));      // 0.151.0 LIGHT
        return res;
    }

    /** 0.109.0 round 4 (X7e-1, R1 S1): true = analyse() never lets the 0.109 pass's RuntimeException or OutOfMemoryError out; it falls back to the 0.108 pass (fallback0108).
     *  false = as X7d round 3 (the 0.109 pass unguarded). */
    static final boolean FAIL_SOFT = true;
    /** 0.109.0 round 4 (X7e-2, R1 S2): true = a reading over SignalQuality.MAX_SAMPLES (20 min) is marked "not checked" before its whole-reading data and detector are built
     *  (the same invalid Result as before), and Result.sqiReading is kept only for a valid SQI. false = as X7d round 3. */
    static final boolean SQI_LENGTH_FIRST = true;

    /** 0.109.0 round 4 (X7e-1): the 0.109 pass failed: the 0.108 detector pass g0 (beats, HR, HRV, rhythm word; no QT, no breathing), or that pass run now when g0 is null,
     *  marked fallback0108 so the screen and the report say "analysed with the previous method". If that fails too: an empty Result with the reason (no beats, nothing measured). Never throws. */
    private static Result fallback0108(List<byte[]> records, Result g0, Throwable why) {
        String w = why == null ? "error" : why.getClass().getSimpleName();
        Result f = g0;
        if (f == null) {
            try { f = analyseAll(records, false, null, false); } catch (RuntimeException | OutOfMemoryError ex) { f = null; }
        }
        if (f == null) {
            f = new Result();
            f.recordsIn = records == null ? 0 : records.size();
            f.note = "The stored ECG could not be analysed on this phone (" + w + ").";
        }
        f.qt = null; f.qtBands = new ArrayList<>(); f.breath = null;      // the 0.108 pass gathers no beat windows: its QT says "0 usable beats", which is not true of the reading
        f.fallback0108 = true; f.fallbackWhy = w;
        return f;
    }

    /** 0.109.0 round 4 (X7e-6): the first stored record (lowest sequence number, first of equals as stripImpl's stable sort takes it): its sequence number and time stamp.
     *  The same pair as Strip.firstSeq / Strip.startUnix of the same records; 0 / 0 when there is none (the empty Strip's values). */
    static void readingId(List<byte[]> all, Result r) {
        long seq = Long.MAX_VALUE, start = 0;
        if (all != null) for (byte[] f : all) {
            if (f == null || f.length != 1584) continue;
            long q = u32(f, 11) & 0xffffffffL;
            if (q < seq) { seq = q; start = u32(f, 15) & 0xffffffffL; }
        }
        r.readingSeq = seq == Long.MAX_VALUE ? 0 : seq; r.readingStart = seq == Long.MAX_VALUE ? 0 : start;
    }

    /** v109 false = the 0.108 detector (no floor, no matched-filter pass) and no QT / breathing work (X7b-1 word pass); g0 = that pass's result for the word gates, or null. */
    private static Result analyseAll(List<byte[]> records, boolean v109, Result g0, boolean sb) {
        java.util.Set<Long> suspect = new java.util.HashSet<>();
        Result r = analyse0(records, java.util.Collections.<Long>emptySet(), suspect, true, v109, g0, sb);
        if (!suspect.isEmpty()) {
            // v1 (0.5.5): remove the suspect seconds. Right for a long recording, but each removal splits the run and costs
            // the settling guard on both sides, which erased a readable 46 s reading on 11 Oct (every piece under 10 s).
            Result dropped = analyse0(records, suspect, new java.util.HashSet<>(), true, v109, g0, sb);
            if (dropped.intervals >= MIN_INTERVALS_AFTER_DROP) {
                r = dropped;
            } else {
                // v2 (0.5.10): keep the run whole and exclude only the beats in the suspect seconds (and the intervals
                // touching them). The reading is then usually "inconclusive" (too many excluded beats) but still reports
                // its heart rate and RMSSD instead of nothing.
                r = analyse0(records, suspect, new java.util.HashSet<>(), false, v109, g0, sb);
            }
            r.ownGateDroppedS = suspect.size();
        }
        return r;
    }

    /** Own-validity gate v2: fewer intervals than this after removing the suspect seconds means the removal erased the reading. */
    static final int MIN_INTERVALS_AFTER_DROP = 20;

    private static Result analyse0(List<byte[]> records, java.util.Set<Long> drop, java.util.Set<Long> suspect, boolean splitOnDrop, boolean v109, Result g0, boolean sb) {
        Result r = new Result();
        EcgScenario.ensure();      // 0.79.0: the strap-model setting, also when no screen has loaded it yet
        r.recordsIn = records.size();
        List<byte[]> recs = new ArrayList<>(records);
        recs.sort((a, b) -> Long.compare(u32(a, 11) & 0xffffffffL, u32(b, 11) & 0xffffffffL));
        for (byte[] f : recs) {
            if (f.length != 1584 || EcgWhoopSpec.r16Count(f) == 0) continue;
            if (EcgWhoopSpec.r16FastRecoveryCount(f) > 0) r.fastRecoverySeconds++;
            if (EcgWhoopSpec.r16LeadOffCount(f) > 250
                    || EcgWhoopSpec.r16LeadOffMeanI(f) > EcgWhoopSpec.LEAD_OFF_I_THRESHOLD) r.leadOffSeconds++;
        }
        r.tone10Counts = tone10(recs);
        // was: r.fastPpUv = fastPp(recs);      // 0.155.0 SLOWBEAT (was)
        r.fastPpUv = fastPp(recs, false); r.fastPp2Uv = fastPp(recs, true);      // 0.155.0 SLOWBEAT
        double[] su = startupDecay(recs); if (su != null) { r.startTauS = su[0]; r.startStepCounts = su[1]; }
        try { r.slowTone = SlowTone.find(SlowTone.counts(recs)); } catch (Throwable ignored) { }      // 0.89.0
        List<Double> ampAll = new ArrayList<>(), noiseAll = new ArrayList<>();
        List<Double> brT = new ArrayList<>(), brA = new ArrayList<>();   // 0.3.2: per-beat R-S height for breathing
        int invRuns = 0, runsMeasured = 0;

        // per-second map for the report
        final long firstSeq = recs.isEmpty() ? 0 : u32(recs.get(0), 11) & 0xffffffffL;
        final long lastSeq = recs.isEmpty() ? 0 : u32(recs.get(recs.size() - 1), 11) & 0xffffffffL;
        final int nSec = (int) Math.max(0, Math.min(lastSeq - firstSeq + 1, 7200));
        final byte[] states = new byte[nSec];
        for (byte[] f : recs) {
            if (f.length != 1584) continue;
            int si = (int) ((u32(f, 11) & 0xffffffffL) - firstSeq);
            if (si < 0 || si >= nSec) continue;
            boolean lost = EcgWhoopSpec.r16FastRecoveryCount(f) > 0 || EcgWhoopSpec.r16LeadOffCount(f) > 250
                    || EcgWhoopSpec.r16LeadOffMeanI(f) > EcgWhoopSpec.LEAD_OFF_I_THRESHOLD || (f[21] & 0xff) == 0;
            states[si] = (byte) (lost ? 3 : (usable(f) ? 1 : 0));
        }
        List<Double> rrAllMs = new ArrayList<>(), rrAllTime = new ArrayList<>();
        List<Boolean> rrAllBad = new ArrayList<>();
        List<Double> rrAllFine = new ArrayList<>();      // 0.116.0 (audit item 9)

        // v4: one second either side of a second the strap itself flagged is not trusted either (settling after contact changes)
        java.util.Set<Long> guard = new java.util.HashSet<>();
        for (byte[] f : recs) {
            if (f.length == 1584 && (f[21] & 0xff) > 0 && tagFlag(f)) {
                long q = u32(f, 11) & 0xffffffffL;
                guard.add(q - 1); guard.add(q + 1);
            }
        }
        List<double[]> atrialSegs = new ArrayList<>();
        List<Double> atrialAbs = new ArrayList<>();
        List<List<byte[]>> runs = new ArrayList<>();
        List<byte[]> cur = new ArrayList<>();
        for (byte[] f : recs) {
            long fq = u32(f, 11) & 0xffffffffL;
            boolean ok = usable(f) && !guard.contains(fq) && !(splitOnDrop && drop.contains(fq));
            if (ok && !cur.isEmpty() && (u32(f, 11) & 0xffffffffL) == (u32(cur.get(cur.size() - 1), 11) & 0xffffffffL) + 1) {
                cur.add(f);
            } else {
                if (cur.size() >= MIN_RUN_S) runs.add(cur);
                cur = new ArrayList<>();
                if (ok) cur.add(f);
            }
        }
        if (cur.size() >= MIN_RUN_S) runs.add(cur);

        List<List<Double>> rrRuns = new ArrayList<>();
        List<List<Boolean>> badRuns = new ArrayList<>();
        List<double[]> gateWins = new ArrayList<>();   // 0.71.3: +-100 ms window of every evaluated beat, newest ShapeGate.WINDOW kept
        List<double[]> qtWins = new ArrayList<>();
        double w1Fc = EcgIntervals.STRAP_HP_FC_HZ;      // 0.109.0 (W1 via X7c): the level chain shifts the headline strap pole (0.40 Hz body) to 0.02 Hz
        W1Beats w1 = EcgIntervals.W1_QT ? new W1Beats(w1Fc > 0 ? new double[]{w1Fc} : new double[0], EcgIntervals.SKIP_PREMATURE ? EcgIntervals.PREMATURE_NEXT : 0.0) : null;
        List<Double> qtRrs = new ArrayList<>();
        List<double[]> qtWide = new ArrayList<>();
        List<Double> alignShift = new ArrayList<>();   // 0.76.0 diagnostics
        for (List<byte[]> run : runs) {
            if (run.size() - SETTLE_S < MIN_RUN_S) continue;
            List<byte[]> use = run.subList(SETTLE_S, run.size());
            r.usableSeconds += use.size();
            for (byte[] uf : use) if ((uf[21] & 0xff) < 3) r.lowQSeconds++;
            final double runOffsetS = (u32(use.get(0), 11) & 0xffffffffL) - firstSeq;
            for (byte[] uf : use) {
                int si = (int) ((u32(uf, 11) & 0xffffffffL) - firstSeq);
                if (si >= 0 && si < nSec) states[si] = 2;
            }
            double[] x = new double[500 * use.size()];
            for (int s = 0; s < use.size(); s++)
                for (int k = 0; k < 500; k++) x[500 * s + k] = sample(use.get(s), k);
            Peaks pf = peaksFine(x, ALIGN_PASSES, v109);      // 0.109.0 (X7-16): beats + sub-sample offsets (X10 S3); v109 false = the 0.108 detector (X7b-1 word pass)
            List<Integer> pk = pf.pk;
            // same filtered, polarity-corrected signal peaks() used
            double[] y = filtfilt(x);
            int n = y.length;
            double hi = percentile(y, 0, n, 99.5), lo = -percentile(y, 0, n, 0.5);
            boolean inv = lo > hi;
            if (inv) for (int i = 0; i < n; i++) y[i] = -y[i];
            final List<Integer> pkMorph = pk;      // 0.109.0 round 3 (X7d): the run's beats before the search-back, for the averaged-beat windows (SB_COUNT_ONLY)
            // was: if (sb && v109) pk = searchBackRun(y, pk);      // 0.109.0 (X7b-4, R-X12-10): gated by the whole reading's hidden share (SQI); never fires on his heart (X12 max 0.097)      // 0.151.0 HRFIX (was)
            if (sb && v109) pk = SHARP_SEARCH_BACK > 0 ? sharpOnly(x, pk, searchBackRun(y, pk)) : searchBackRun(y, pk);      // 0.109.0 (X7b-4, R-X12-10): gated by the whole reading's hidden share (SQI); never fires on his heart (X12 max 0.097)      // 0.151.0 HRFIX
            if (sb && v109) r.sbKept += pk.size() - pkMorph.size();      // 0.155.0 SBTRUE
            int h = 50;
            List<Integer> ok = new ArrayList<>();
            for (int p : pk) if (p - h >= 0 && p + h < n) ok.add(p);
            for (int p : ok) gateWins.add(Arrays.copyOfRange(y, p - h, p + h));
            if (gateWins.size() > ShapeGate.WINDOW) gateWins.subList(0, gateWins.size() - ShapeGate.WINDOW).clear();
            java.util.Set<Integer> bad = new java.util.HashSet<>();
            if (ok.size() >= 5) {
                double[] T = new double[2 * h];
                double[] col = new double[ok.size()];
                for (int j = 0; j < 2 * h; j++) {
                    for (int g = 0; g < ok.size(); g++) col[g] = y[ok.get(g) - h + j];
                    double[] srt = col.clone();
                    Arrays.sort(srt);
                    int m = srt.length / 2;
                    T[j] = srt.length % 2 == 1 ? srt[m] : (srt[m - 1] + srt[m]) / 2.0;
                }
                for (int p : ok) if (pearson(y, p - h, T) < 0.8) bad.add(p);
            }
            {   // 0.76.0 diagnostics: the same gate on the OLD one-pass alignment, and how far the second pass moved the peaks (nothing here changes a result)
                List<Integer> pk1 = peaksFine(x, 1, v109).pk;
                List<Integer> ok1 = new ArrayList<>();
                for (int p : pk1) if (p - h >= 0 && p + h < n) ok1.add(p);
                if (ok1.size() >= 5) {
                    double[] T1 = new double[2 * h];
                    double[] col1 = new double[ok1.size()];
                    for (int j = 0; j < 2 * h; j++) {
                        for (int g = 0; g < ok1.size(); g++) col1[g] = y[ok1.get(g) - h + j];
                        double[] s1 = col1.clone();
                        Arrays.sort(s1);
                        int m1 = s1.length / 2;
                        T1[j] = s1.length % 2 == 1 ? s1[m1] : (s1[m1 - 1] + s1[m1]) / 2.0;
                    }
                    for (int p : ok1) if (pearson(y, p - h, T1) < 0.8) r.alignOldBad++;
                    r.alignOldChecked += ok1.size();
                }
                int j1 = 0;
                for (int p : pk) {
                    if (pk1.isEmpty()) break;
                    while (j1 + 1 < pk1.size() && Math.abs(pk1.get(j1 + 1) - p) <= Math.abs(pk1.get(j1) - p)) j1++;
                    alignShift.add(Math.abs(pk1.get(j1) - p) * 1000.0 / FS);
                }
            }
            // v2: keep-in-run pass: every beat in a suspect quality 1-2 second is excluded, the run is not split
            if (!splitOnDrop && !drop.isEmpty()) for (int p : pk) if (drop.contains(seqOf(use, p))) bad.add(p);
            r.beatsChecked += ok.size();
            r.beatsBadShape += bad.size();
            // 0.5.5 own-validity gate: a quality 1-2 second holding a misshapen beat is dropped in the second pass
            for (int p : bad) if (strapQ(use, p) < 3) suspect.add(seqOf(use, p));
            // morphology only from quality-3 seconds at least SETTLE_S into an unbroken quality-3 stretch
            boolean[] morphOk = new boolean[use.size()];
            int streak = 0;
            for (int si = 0; si < use.size(); si++) {
                streak = (use.get(si)[21] & 0xff) >= 3 ? streak + 1 : 0;
                morphOk[si] = streak > SETTLE_S;
            }
            java.util.Set<Integer> badM = new java.util.HashSet<>(bad);
            for (int p : pk) if (!morphOk[Math.max(0, Math.min(use.size() - 1, p / FS))]) badM.add(p);
            EcgAtrial.collect(x, pk, badM, inv, atrialSegs, atrialAbs);
            // 0.116.0 (audit item 8): beats whose window touches a level-step second (or its release) leave the amplitude and averaged-beat set only
            java.util.Set<Integer> badLvl = levelStepBeats(run, SETTLE_S, pk, r);
            java.util.Set<Integer> badAmp = badM;
            if (!badLvl.isEmpty()) { badAmp = new java.util.HashSet<>(badM); badAmp.addAll(badLvl); }
            if (v109) {   // beat windows (uV) for the averaged-beat QT measurement (not in the X7b-1 word pass)
                double[] uvRun = new double[x.length];
                for (int i = 0; i < uvRun.length; i++) uvRun[i] = x[i] * ScaleSetting.uv();
                java.util.Set<Integer> badQt = new java.util.HashSet<>(badAmp); if (QT_SKIP_PREMATURE) badQt.addAll(beforePremature(pk, QT_NEXT_RR_FRAC));      // 0.109.0 (X7-12, X3 M4): HELD (off) until W1 decides on interval fixes
                final List<Integer> pkW = SB_COUNT_ONLY ? pkMorph : pk;      // 0.109.0 round 3 (X7d): search-back beats never enter the averaged beat
                qtWins.addAll(EcgIntervals.windows(uvRun, pkW, badQt, inv, qtRrs, qtWide));
                if (w1 != null) { w1.addRun(uvRun, pkW, badQt, inv); if (w1.size() != qtWins.size()) w1 = null; }      // 0.109.0 (W1 via X7c): same windows, same order, or no W1 QT
            }
            if (measureAmplitude(x, pk, badAmp, inv, ampAll, noiseAll)) {
                runsMeasured++;
                if (inv) invRuns++;
            }
            for (int p : pk) {   // 0.3.2: R-S height of every accepted beat, for the breathing estimate
                if (bad.contains(p) || strapQ(use, p) < 3 || p < 20 || p + 30 >= n) continue;   // R height: quality 3 only
                double mx = -1e18, mn = 1e18;
                for (int q = p - 10; q <= p + 10; q++) mx = Math.max(mx, y[q]);
                for (int q = p + 5; q <= p + 30; q++) mn = Math.min(mn, y[q]);
                brT.add(runOffsetS + p / (double) FS);
                brA.add(mx - mn);
            }
            List<Double> rr = new ArrayList<>();
            List<Boolean> bd = new ArrayList<>();
            for (int i = 1; i < pk.size(); i++) {
                double t1 = pk.get(i) + (SUBSAMPLE ? pf.fracOf(pk.get(i)) : 0), t0 = pk.get(i - 1) + (SUBSAMPLE ? pf.fracOf(pk.get(i - 1)) : 0);      // 0.109.0 (X7-16, X10 S3): beat times to a fraction of a sample; 0.116.0: only with SUBSAMPLE (the fractions now exist for HRV_SUBSAMPLE too)
                rr.add((t1 - t0) * 1000.0 / FS);
                bd.add(bad.contains(pk.get(i - 1)) || bad.contains(pk.get(i)));
                rrAllMs.add((t1 - t0) * 1000.0 / FS);
                rrAllFine.add((pk.get(i) + pf.fracOf(pk.get(i)) - pk.get(i - 1) - pf.fracOf(pk.get(i - 1))) * 1000.0 / FS);      // 0.116.0 (audit item 9): HRV only
                rrAllTime.add(runOffsetS + t1 / FS);
                rrAllBad.add(bad.contains(pk.get(i - 1)) || bad.contains(pk.get(i)));
            }
            rrRuns.add(rr);
            badRuns.add(bd);
        }

        List<Double> clean = new ArrayList<>();
        List<Integer> allRr = new ArrayList<>();
        double sumSq = 0;
        int nDiff = 0;
        for (int ri = 0; ri < rrRuns.size(); ri++) {
            List<Double> rr = rrRuns.get(ri);
            List<Boolean> bd = badRuns.get(ri);
            boolean[] keep = new boolean[rr.size()];
            for (int i = 0; i < rr.size(); i++) {
                List<Double> nb = new ArrayList<>();
                for (int j = Math.max(0, i - 2); j < i; j++) nb.add(rr.get(j));
                for (int j = i + 1; j < Math.min(rr.size(), i + 3); j++) nb.add(rr.get(j));
                double med = nb.isEmpty() ? rr.get(i) : median(nb);
                boolean rhythmOk = Math.abs(rr.get(i) - med) <= 0.2 * med;
                if (!rhythmOk) r.rhythmOut++;
                keep[i] = rhythmOk && !bd.get(i);
                if (!keep[i]) r.excluded++;
                else clean.add(rr.get(i));
                allRr.add((int) Math.round(rr.get(i)));
            }
            for (int i = 0; i < rr.size() - 1; i++) {
                if (keep[i] && keep[i + 1]) {
                    double d = rr.get(i + 1) - rr.get(i);
                    sumSq += d * d;
                    nDiff++;
                }
            }
        }
        r.intervals = allRr.size();
        r.secondStates = states;
        r.rrMs = new double[rrAllMs.size()];
        r.rrTimeS = new double[rrAllMs.size()];
        r.rrBad = new boolean[rrAllMs.size()];
        r.rrFineMs = new double[rrAllMs.size()];
        for (int i = 0; i < r.rrMs.length; i++) {
            r.rrFineMs[i] = i < rrAllFine.size() ? rrAllFine.get(i) : rrAllMs.get(i);
            r.rrMs[i] = rrAllMs.get(i);
            r.rrTimeS[i] = rrAllTime.get(i);
            r.rrBad[i] = rrAllBad.get(i);
        }
        if (v109) {   // 0.3.2: breathing from R-wave height (EDR) and from interval timing (RSA) (not in the X7b-1 word pass)
            int gi = 0;
            for (boolean bdv : rrAllBad) if (!bdv) gi++;
            double[] gt = new double[gi], gv = new double[gi];
            int gk = 0;
            for (int i = 0; i < rrAllMs.size(); i++) {
                if (!rrAllBad.get(i)) { gt[gk] = rrAllTime.get(i); gv[gk] = rrAllMs.get(i); gk++; }
            }
            double[] bt = new double[brT.size()], ba = new double[brA.size()];
            for (int i = 0; i < bt.length; i++) { bt[i] = brT.get(i); ba[i] = brA.get(i); }
            try { r.breath = Breath.estimate(bt, ba, gt, gv); } catch (RuntimeException ex) { r.breath = null; }
        }
        final int[] runBounds = NnFilter.boundsOf(rrRuns);      // 0.109.0: r.rrMs / r.rrBad are rrRuns flattened in the same order (same loop)
        if (USE_X11_RULES) { r.timing = RhythmRule.timing(r.rrMs, r.rrBad, runBounds); r.early = r.timing.earlyCount; }      // 0.109.0 (X7-14, X11 E1): centred median of 8, 0.82 / 1.08
        else r.early = AfScreen.earlyBeats(allRr);
        if (!ampAll.isEmpty()) { r.rAmpUv = median(ampAll); r.rAmpBeatsUv = r.rAmpUv; }
        if (!noiseAll.isEmpty()) r.noiseUv = median(noiseAll);
        r.inverted = runsMeasured > 0 && invRuns * 2 > runsMeasured;
        if (r.intervals < 10) {
            r.note = "Only " + r.usableSeconds + " s of settled, good-contact stored ECG.";
            EcgIntervals.forget(qtWins); EcgIntervals.forget(qtWide);      // 0.109.0 (X7b-2)
            return r;
        }
        r.noiseFraction = r.beatsBadShape / (double) Math.max(1, r.beatsChecked);
        r.noiseFraction0 = g0 != null ? g0.noiseFraction : r.noiseFraction;      // 0.109.0 (X7-19 / X7b-1): the 0.108 pass's noise measure gates the AF screen
        r.shapeBlocked0 = g0 != null && g0.shapeBlocked;
        if (g0 != null && SHAPE_GATE_FROM_0108) {      // 0.109.0 (X7b-1): the shape gate verdict of the 0.108 pass (its own runs, drops and peaks), so the floor cannot block or unblock the rhythm word
            r.shapeBeats = g0.shapeBeats; r.shapeOdd = g0.shapeOdd; r.shapeRun = g0.shapeRun; r.shapeBlocked = g0.shapeBlocked;
            if (g0.shapeBlocked) r.note = g0.note;
        } else {   // 0.71.3: odd shapes among the last 129 beats block the AF screen and the rhythm word (nothing is repaired)
            ShapeGate.Result sg = ShapeGate.checkBeats(gateWins);
            r.shapeBeats = sg.evaluated; r.shapeOdd = sg.odd; r.shapeRun = sg.longestRun; r.shapeBlocked = sg.blocked;
            if (sg.blocked) r.note = "signal not clean enough: " + sg.why;
        }
        r.inconclusive = r.rhythmOut > 0.15 * r.intervals || r.noiseFraction > 0.10;
        if (!clean.isEmpty()) r.hr = 60000.0 / median(clean);
        if (nDiff > 0) r.rmssd = Math.sqrt(sumSq / nDiff);
        if (r.noiseFraction0 <= 0.10) {      // 0.109.0 (X7-19): the 0.108 noise measure, so the detector floor cannot change the rhythm word by itself
            // 0.1.7: repair detector errors, remove premature beats with their pauses, then the Dash
            // screen on 128 (or AfScreen.MIN_WINDOW = 40, was 64 before 0.103.0) cleaned beats. A beat that failed the shape check is a rejected
            // interval: runs are cut there, so no interval is ever joined across it.
            List<double[]> segs = new ArrayList<>();
            for (int ri = 0; ri < rrRuns.size(); ri++) {
                List<Double> rr = rrRuns.get(ri);
                List<Boolean> bd = badRuns.get(ri);
                List<Double> seg = new ArrayList<>();
                for (int i = 0; i <= rr.size(); i++) {
                    if (i == rr.size() || bd.get(i)) {
                        if (!seg.isEmpty()) {
                            double[] a = new double[seg.size()];
                            for (int k = 0; k < a.length; k++) a[k] = seg.get(k);
                            segs.add(a);
                            seg.clear();
                        }
                    } else {
                        seg.add(rr.get(i));
                    }
                }
            }
            if (r.shapeBlocked) {
                r.af = new AfScreen.Outcome();                       // state stays INCONCLUSIVE, no window, no dash
                r.af.why = "signal not clean enough (" + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape)";
            } else {
                r.af = AfScreen.screen(segs);
            }
            r.afState = r.af.state;
            r.dash = r.af.dash;
            r.screenRun = r.af.dash != null;
            r.afLike = r.af.state == AfScreen.AF_LIKE;

            // RR-irregularity screen: the same segments, but as raw beat times (no repair, no
            // premature-beat removal). EcgRhythm splits at any interval outside 0.3-2.0 s and
            // uses the longest clean stretch.
            List<double[]> beatRuns = new ArrayList<>();
            for (double[] sg : segs) {
                double[] bt = new double[sg.length + 1];
                for (int k = 0; k < sg.length; k++) bt[k + 1] = bt[k] + sg[k] / 1000.0;
                beatRuns.add(bt);
            }
            double[] atr = EcgAtrial.features(atrialSegs, atrialAbs);
            r.rhythm = r.shapeBlocked ? null : EcgRhythm.analyzeRuns(beatRuns, atr == null ? null : new double[] {atr[0], atr[1], r.noiseFraction});
            if (r.shapeBlocked) { try { r.blockedAfState = AfScreen.screen(segs).state; r.blockedRhythm = EcgRhythm.analyzeRuns(beatRuns, atr == null ? null : new double[] {atr[0], atr[1], r.noiseFraction}); } catch (RuntimeException ex) { r.blockedAfState = -1; r.blockedRhythm = null; }
                r.blockedUneven = r.blockedAfState == AfScreen.AF_LIKE || r.blockedAfState == AfScreen.IRREGULAR; }
            // 0.82.0 (decode log 424): on clinical records run through this whole analyser, 27 of 28 false "AF-like" results on normal rhythm came from AfScreen alone while the timing model
            // (EcgRhythm, with the P-wave input) called the same beats regular. AfScreen's AF-like now needs the timing model to call the rhythm irregular too; otherwise it is shown as uneven (Inconclusive).
            // was: if (r.afState == AfScreen.AF_LIKE && !(r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR)) {      // 0.145.0 ECG (was)
            if (r.afState == AfScreen.AF_LIKE && !afConfirmed(r.rhythm)) {      // 0.145.0 ECG: the timing model must call it IRREGULAR and reach AF_CONFIRM_P (or strong)
                r.afState = AfScreen.IRREGULAR; r.afLike = false;
                if (r.af != null) { r.af.state = AfScreen.IRREGULAR; r.af.why = "AF-like by the 128-beat screen, not confirmed by the timing model"; }
            }
            // 0.109.0 (X7b-1): AF-like needs the shape gate of the 0.108 detector pass too; withdrawn everywhere (tile, opinion, session text, history, HRV regime)
            if (AF_NEEDS_BOTH_GATES && r.shapeBlocked0 && (r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong))) {
                if (r.afState == AfScreen.AF_LIKE) r.afState = AfScreen.IRREGULAR;
                r.afLike = false; r.afHeld0108 = true;
                if (r.rhythm != null) r.rhythm.strong = false;
                if (r.af != null) { r.af.state = r.afState; r.af.why = "AF-like on the new beat set, but the 0.108 beat set had too many odd shapes to judge"; }
            }

            // 0.76.0 diagnostics only: the shift of the second alignment, and beat windows disturbed 350-650 ms after R (about the median window; flagged above max(50 uV, 3 x the median); nothing is excluded for it)
            if (!alignShift.isEmpty()) {
                double[] sh = new double[alignShift.size()];
                for (int i = 0; i < sh.length; i++) sh[i] = alignShift.get(i);
                Arrays.sort(sh);
                r.alignShiftMedMs = sh[sh.length / 2];
                r.alignShiftP95Ms = sh[(int) Math.min(sh.length - 1, Math.floor(0.95 * sh.length))];
            }
            if (qtWins.size() >= 20) {
                int a0 = EcgIntervals.PRE + 175, a1 = EcgIntervals.PRE + 325, nw = qtWins.size();
                double[] med = new double[a1 - a0], colw = new double[nw];
                for (int j = a0; j < a1; j++) {
                    for (int g = 0; g < nw; g++) colw[g] = qtWins.get(g)[j];
                    double[] sw = colw.clone();
                    Arrays.sort(sw);
                    med[j - a0] = nw % 2 == 1 ? sw[nw / 2] : (sw[nw / 2 - 1] + sw[nw / 2]) / 2.0;
                }
                double[] rm = new double[nw];
                for (int g = 0; g < nw; g++) {
                    double ss = 0;
                    for (int j = a0; j < a1; j++) { double d = qtWins.get(g)[j] - med[j - a0]; ss += d * d; }
                    rm[g] = Math.sqrt(ss / (a1 - a0));
                }
                double[] rs = rm.clone();
                Arrays.sort(rs);
                double thr = Math.max(50.0, 3.0 * (nw % 2 == 1 ? rs[nw / 2] : (rs[nw / 2 - 1] + rs[nw / 2]) / 2.0));
                r.lateThrUv = thr;
                r.lateChecked = nw;
                for (int g = 0; g < nw; g++) if (rm[g] > thr) r.lateArt++;
            }

            // EXPERIMENTAL QT: averaged beat, tangent method, bootstrap interval
            r.qt = EcgIntervals.analyse(qtWins, clean.isEmpty() ? 1.0 : median(clean) / 1000.0, qtWide, w1);
            // QT depends on the beat before it, so averaging over an uneven rhythm is not meaningful
            boolean uneven = r.afState == AfScreen.IRREGULAR || r.afState == AfScreen.AF_LIKE
                    || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR);
            if (uneven && r.qt.status == EcgIntervals.Status.OK) {
                r.qt.status = EcgIntervals.Status.UNCERTAIN;
                r.qt.reason = "the rhythm was too uneven for an averaged QT";
            }
            // heart rate changed during the recording (for example recovering from exercise): measure per band
            if (!uneven) r.qtBands = EcgIntervals.bands(qtWins, qtRrs);
            EcgIntervals.forget(qtWins); EcgIntervals.forget(qtWide);      // 0.109.0 (X7b-2): free the BASELINE_FIX copies now
            quoteTableR(r);      // 0.116.0 (audit item 11)
        }
        notHeartGate(r);
        if (USE_X11_RULES) applyX11(r, runBounds);      // 0.109.0 (X7-13 / X7-14)
        return r;
    }

    /** 0.109.0 (X7-19, redone X7b-1): analyse() first runs the whole analysis once more with the 0.108 detector (no floor, no matched-filter pass, no QT / breathing),
     *  and takes from it only the shape-gate verdict and the noise measure that gates the AF screen, plus its 0.108 rhythm word (Result.word0108) for EcgReport's fallbacks.
     *  X7's first version re-ran only the peak picking inside the 0.109 runs, whose dropped seconds come from the floored beats: it shape-blocked 14 readings 0.108.2 never
     *  blocked (LabD D02/D05/D09..., 1795725433: Regular -> Not judged). false = everything from the 0.109 detector. */
    static final boolean GATE_ON_0108 = true;
    // 0.145.0 ECG begin
    /** OVERNIGHT 4 (beatbench P2): AfScreen's AF-like is confirmed only when the timing model's probability is at least this (model B's inconclusive cutoff is 0.113; A's 0.549).
     *  PhysioNet held-out halves: sinus false AF-like 22 -> 10; AF windows kept 233 -> 232 of 302 (MIT-BIH + AFDB + Icentia). A NaN probability (not calibrated) does not block. */
    static final double AF_CONFIRM_P = 0.50;
    /** OVERNIGHT 4: the timing model confirms an AF-like screen: verdict IRREGULAR and (strong, or probability not under AF_CONFIRM_P). */
    static boolean afConfirmed(EcgRhythm.Result rh) { return rh != null && rh.verdict == EcgRhythm.Verdict.IRREGULAR && (rh.strong || !(rh.probability < AF_CONFIRM_P)); }
    // 0.145.0 ECG end
    /** 0.109.0 (X7b-1): true = the shape gate verdict also comes from the 0.108 pass; false = the 0.109 runs' own shape gate (the AF-screen noise gate stays on the 0.108 pass).
     *  X7b 240 rhythm words wrong vs reference (0.108.2: 35): true 32 (0 new wrong), false 18 (1 new: 1795875592 AF-like) and with EcgReport.AF_NEEDS_BOTH_GATES see changes.txt X7b-1. */
    static final boolean SHAPE_GATE_FROM_0108 = false;
    /** 0.109.0 (X7b-1): stated rule: 'AF-like pattern' only when the shape gate of the 0.108 detector pass passes too; otherwise afState AF_LIKE -> IRREGULAR, the timing
     *  model's strong flag off, and the report shows the 0.108.2 word (Result.afHeld0108). Without it the floor's cleaner beat set turns sinus-arrhythmia replay 1795875592
     *  (0.108.2 shape-blocked, 'Inconclusive') 'AF-like'. Also withdraws AF-like on AF replays 1795727501 / 1795876831 / 1795941743 (0.108.2 'Inconclusive', reference AF-like). */
    static final boolean AF_NEEDS_BOTH_GATES = true;

    /** 0.109.0 (X7b-4): X12 SQI v1 (B2 SignalQuality / HiddenBeat), option B: trust words, reasons, repeat prompt, QT gates; HR / HRV stay run-based. false = no SQI. */
    static final boolean SQI_ON = true;
    /** 0.109.0 (X7b-4, X12 R-X12-10): gated search-back in the runs (hidden peaks inserted as beats when the SQI's hidden share >= 0.20). LabD 26-28 (alternating small beats,
     *  S2 off) 35 -> 70 bpm; heart readings 0 changed. false = no insertion. */
    static final boolean SEARCH_BACK = true;
    /** 0.109.0 round 3 (X7d, V1 regressions D26 fine-detail R 420 -> 321, D26-D28 PR and P hidden): beats inserted by the search-back count for heart rate, intervals and the
     *  beat count only; the averaged-beat windows (EcgIntervals: QT, T, PR, P, QRS, fine-detail R / S, ST; W1 PC / PA) are cut on the run's beats before the search-back.
     *  false = the inserted beats enter the averaged beat too. */
    static final boolean SB_COUNT_ONLY = true;
    /** 0.109.0 (X7b-4, X12 I3 + lead rule): QT not stated when the SQI's QT trust (10 s segment gate) is NONE; no QT / QRS on an R-negative reading. */
    static final boolean SQI_QT_GATE = false, NO_QT_R_NEGATIVE = false;
    /** NO_QT_R_NEGATIVE OFF (X7b-4, V1 22:54): it keys on polarity (SignalQuality inverted = the app's flip), which is set for every flipped recording: the LabD rig and
     *  reversed-electrode wrist readings as well as true R-negative (ankle III-like) leads. On 240 all 45 inverted readings with a 0.108.2 table QT lost it (his heart QT table
     *  80 -> 68, QRS 89 -> 77; LabD QRS 35 -> 1, QT 31 -> 1; replays QRS 23 -> 1). Needs the strap position (ankle) to be right; not available to the analyser. */
    /** 0.109.0 (X7b-4): OFF. B2's 10 s segment QT (sqiSegmentQt) goes through EcgIntervals.analyse, which needs MIN_BEATS 40 beats: a 10 s segment never has them, so every
     *  segment QT was NaN on all 240 held readings, the QT trust NONE everywhere, the segment gate would hide every QT (102 readings lost a reliable QT) and the repeat prompt
     *  fired with any reason (e.g. 1793309999). Off: no QT trust word, SQI_QT_GATE has nothing to act on, repeat = HR POOR only (B2: 'without setSegmentQt it is HR POOR only'). */
    static final boolean SQI_SEG_QT = false;

    /** The run's beats with the hidden peaks of HiddenBeat.test inserted (both new intervals >= 0.30 s); the reading-level gate is decided by the caller. */
    static List<Integer> searchBackRun(double[] y, List<Integer> pk) {
        if (pk.size() < HiddenBeat.MIN_TEMPLATE_BEATS) return pk;
        int[] b = new int[pk.size()];
        for (int i = 0; i < b.length; i++) b[i] = pk.get(i);
        HiddenBeat.Result h = HiddenBeat.test(y, b, null, HiddenBeat.template(y, b));
        int minSub = (int) Math.ceil(HiddenBeat.MIN_SUB_S * FS - 1e-9);
        List<Integer> out = new ArrayList<>(pk);
        for (int k = 1; k < b.length && k < h.hidden.length; k++)
            if (h.hidden[k] && h.peak[k] >= 0 && h.peak[k] - b[k - 1] >= minSub && b[k] - h.peak[k] >= minSub) out.add(h.peak[k]);
        if (out.size() == pk.size()) return pk;
        java.util.Collections.sort(out);
        return out;
    }

    // 0.151.0 HRFIX begin
    /** A beat added by the search-back stays only when its 8-25 Hz energy is at least this share of the smaller found neighbour's. Without it tall T waves were counted
     *  (MUSIC P0009: 95 to 155 shown for about 75, grade A). 0 = the search-back as before. */
    static final double SHARP_SEARCH_BACK = 0.2;
    /** 8-25 Hz energy: second-order high- and low-pass run forward and back, squared, 30-sample mean. */
    static double[] sharpEnergy(double[] x) {
        double[][] hp = coeffs(false, 8), lp = coeffs(true, 25);
        double[] z = biquad(biquad(x, hp[0], hp[1]), lp[0], lp[1]);
        z = reverse(z);
        z = reverse(biquad(biquad(z, hp[0], hp[1]), lp[0], lp[1]));
        int n = z.length;
        double[] c = new double[n + 1], o = new double[n];
        for (int i = 0; i < n; i++) c[i + 1] = c[i] + z[i] * z[i];
        for (int i = 0; i < n; i++) o[i] = (c[Math.min(n, i + 15)] - c[Math.max(0, i - 15)]) / 30;
        return o;
    }
    /** Highest value of v within h samples of p. */
    static double top(double[] v, int p, int h) {
        double m = 0;
        for (int i = Math.max(0, p - h); i <= Math.min(v.length - 1, p + h); i++) m = Math.max(m, v[i]);
        return m;
    }
    /** all = found plus the search-back's additions, both in time order: the additions that are not sharp are taken out again. */
    static List<Integer> sharpOnly(double[] x, List<Integer> found, List<Integer> all) {
        if (all.size() == found.size()) return all;
        double[] q = sharpEnergy(x);
        java.util.Set<Integer> f = new java.util.HashSet<>(found);
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            int p = all.get(i);
            if (f.contains(p) || i == 0 || i == all.size() - 1) { out.add(p); continue; }
            int a = i - 1, b = i + 1;
            while (a > 0 && !f.contains(all.get(a))) a--;
            while (b < all.size() - 1 && !f.contains(all.get(b))) b++;
            if (top(q, p, 25) >= SHARP_SEARCH_BACK * Math.min(top(q, all.get(a), 25), top(q, all.get(b), 25))) out.add(p);
        }
        return out;
    }
    // 0.151.0 HRFIX end
    /** 10 s segment QTs for the SQI QT trust (B2 1d): GOOD beats of gated segments, averaged by EcgIntervals as shipped (so they follow its QT method). */
    static double[] sqiSegmentQt(SignalQuality.Reading rd, SignalQuality.Result q) {
        if (rd == null || q == null || !q.valid || q.nSeg == 0) return null;
        double[] blk = SignalQuality.blanked(rd), uv = new double[blk.length];
        for (int i = 0; i < uv.length; i++) uv[i] = blk[i] * ScaleSetting.uv();
        double[] out = new double[q.nSeg];
        Arrays.fill(out, Double.NaN);
        for (int j = 0; j < q.nSeg; j++) {
            if (!q.segQtOk[j]) continue;
            int[] ks = q.segmentBeats(j);
            if (ks.length < SignalQuality.SEG_QT_MIN_BEATS) continue;
            List<Integer> pk = new ArrayList<>(); List<Double> rrs = new ArrayList<>();
            for (int k : ks) { pk.add(q.beats[k]); if (k > 0 && !Double.isNaN(q.rrS[k])) rrs.add(q.rrS[k]); }
            List<double[]> w = EcgIntervals.windows(uv, pk, null, q.inverted);
            try {
                if (w.size() < SignalQuality.SEG_QT_MIN_BEATS) continue;
                double[] rr = new double[rrs.size()];
                for (int i = 0; i < rr.length; i++) rr[i] = rrs.get(i);
                EcgIntervals.Result r = EcgIntervals.analyse(w, rr.length == 0 ? 1.0 : medianOf(rr));
                if (r.status == EcgIntervals.Status.OK) out[j] = r.qtMs;
            } finally { EcgIntervals.forget(w); }
        }
        return out;
    }

    // 0.155.0 SEGFIX begin
    /** A QT whose 95 % range is 10 to 15 ms, or whose second, older check was wider than 10, is shown when the reading itself gives no reason for doubt: rhythm word Regular, not one early beat, no seconds lost (80 % of
     *  them usable), hardly any beat of an odd shape or disturbed in the ST / T part (3 % and 5 %), upright lead, 40 beats, heart-rate checks passed. Everything else stays withheld as before. */
    static final double QT155_USABLE = 0.80, QT155_ODD = 0.03, QT155_LATE = 0.05;
    static void openQt155(Result r) {
        EcgSegments.Result s = r.qt == null ? null : r.qt.seg;
        if (s == null || !s.valid || s.qtOk || !s.qtWide || s.sqiWhy != null || r.qt.sqiVeto != null || r.qt.status != EcgIntervals.Status.OK || r.qt.beatsUsed < EcgIntervals.MIN_BEATS) return;
        if (r.hrGuard != null || r.notHeart != null || r.inverted || r.early != 0 || r.shapeBlocked || r.shapeBlocked0 || r.blockedUneven || r.inconclusive || !(r.usableSeconds >= QT155_USABLE * r.recordsIn)) return;
        if (r.shapeOdd > QT155_ODD * r.shapeBeats || r.lateChecked <= 0 || r.lateArt > QT155_LATE * r.lateChecked || !"Regular".equals(EcgReport.rhythmTile(r)[0])) return;
        s.qtOk = true; s.qtWideShown = true;
    }
    // 0.155.0 SEGFIX end
    /** X12 I3 + lead rule on the stored QT: the table's qtOk off and the reason kept (EcgReport.qtReliable / qtVetoWhy follow it everywhere). */
    static void sqiQtGate(Result r) {
        SignalQuality.Result q = r.sqi;
        if (r.qt == null || q == null || !q.valid) return;
        String why = null;
        boolean neg = NO_QT_R_NEGATIVE && q.inverted;
        if (neg) why = "the R wave points down on this lead (ankle or lead III-like), where 10-second QTs scatter by more than 20 ms";
        else if (SQI_QT_GATE && SignalQuality.W_NONE.equals(q.qtTrustSignal)) why = "fewer than 2 clean 10-second stretches gave a QT";
        if (why == null) return;
        r.qt.sqiVeto = why;
        if (r.qt.seg != null) { r.qt.seg.sqiWhy = why; r.qt.seg.qtOk = false; if (neg) r.qt.seg.qrsOk = false; }
    }

    /** 0.109.0: X11's registered rules H1 (HRV NN set) and E1 / E2 / R1 (early beats, uneven count, rhythm word), ported by B1. false = the 0.108 rules. */
    static final boolean USE_X11_RULES = true;
    /** HELD in 0.109.0: X11's post hoc additions H1b (drop runs of up to 4 short intervals with their pause) and R1d (no early count on AF-like; uneven blocks the shape-gate
     *  Early beats word) were fitted after TEST was seen; only the registered H1 and R1 ship (R1 alone TEST 86 / 3 / 8 correct / wrong / not judged; R1 + R1d 85 / 3 / 9). */
    static final boolean X11_R1D = false;
    /** 0.109.0 round 3 (X7d, V1 regression 1793738683): H1b ON, POST HOC (fitted after X11's TEST was seen; X11 TEST 270 -> 275 / 296). It removes a burst of up to 4 short
     *  intervals with its pause from the NN set (1793738683: 614/638/584/540 + 1184 ms run, H10 NN RMSSD 11.0: shown 33 -> 11). V1 / X7d 240: 0 reference values worse. false = H1 alone. */
    static final boolean X11_H1B = true;

    /** H1: every HRV number from one NN set (regime from the FINAL afState, after the not-heart gate, as X11 scored it); R1: the rhythm word. X11 TEST: HRV 8 statistics
     *  270 of 296 within tolerance (0.108.2: 235), RMSSD 31 / 37 (28 / 37); rhythm statement wrong 3 (0.108.2: 4), early beats TP / FP / FN 14 / 9 / 0 (12 / 15 / 2). */
    /** 0.109.0 round 3 (X7d, V1 regression 1795727501 track G AF): the HRV NN regime (X11 H1 AF regime: 300 < rr < 2000 ms, no ectopic filter) follows R1's own AF decision
     *  (afState AF_LIKE or timing-model strong, after the 0.82.0 demotion) before AF_NEEDS_BOTH_GATES withdraws it for the display (afHeld0108); the shown word, opinion card,
     *  session text and history stay as the gate leaves them. false = the regime follows the shown word. */
    static final boolean AF_REGIME_FROM_R1 = true;

    static void applyX11(Result r, int[] runBounds) {
        boolean afRegime = r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong);
        boolean hrvAf = afRegime || (AF_REGIME_FROM_R1 && r.afHeld0108 && r.notHeart == null);      // 0.109.0 round 3 (X7d): R1's AF decision before the display gate
        double[] rrHrv = HRV_SUBSAMPLE && r.rrFineMs != null && r.rrFineMs.length == r.rrMs.length ? r.rrFineMs : r.rrMs;      // 0.116.0 (audit item 9): HRV on fractional beat times
        r.nn = NnFilter.compute(rrHrv, r.rrBad, runBounds, hrvAf, X11_H1B);
        boolean tone = !Double.isNaN(r.tone10Counts) && r.tone10Counts >= TONE_GATE_COUNTS;
        r.rmssd = tone ? Double.NaN : r.nn.rmssd;      // was the 20 % rule; tone records stay NaN as notHeartGate set them
        r.rhythmWord = RhythmRule.decide(r.notHeart != null, afRegime,
                r.afState == AfScreen.IRREGULAR || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR),
                r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.REGULAR,
                r.shapeBlocked, r.blockedUneven, r.intervals, r.timing, X11_R1D);
    }

    /** 0.80.0 (decode log 404.6, 405, 407): test-tone readings were saved as "Regular, 86 bpm" and a rig reading with a 36 uV beat as "AF-like pattern". */
    public static final double TONE_GATE_COUNTS = 15000, MIN_HEART_PP_UV = 200;

    /** One exponential + level fitted to the first 1.6 s of the record (25-sample medians), only when the first 400 samples stay under 120,000 counts, the step is 3,000 counts or more
     *  and the fit leaves under 8 % of the step. Returns {tau s, step counts, residual share} or null. Same rule as the offline script of decode log 418.2. */
    static double[] startupDecay(List<byte[]> recs) {
        double[] x = new double[1500]; int n = 0;
        for (byte[] f : recs) {
            if (f.length != 1584) continue;
            int c = EcgWhoopSpec.r16Count(f); if (c <= 0) { if (n > 0) break; else continue; }
            for (int i = 0; i < c && n < x.length; i++) x[n++] = EcgWhoopSpec.r16Sample(f, i);
            if (n >= x.length) break;
        }
        if (n < 1200) return null;
        for (int i = 0; i < 400; i++) if (Math.abs(x[i]) >= 120000) return null;
        int nb = n / 25; double[] tb = new double[nb], yb = new double[nb]; int m = 0;
        for (int b = 0; b < nb; b++) {
            double t = (b * 25 + 12.5) / 500.0; if (t <= 0.02 || t >= 1.6) continue;
            double[] w = Arrays.copyOfRange(x, b * 25, b * 25 + 25); Arrays.sort(w); tb[m] = t; yb[m] = w[12]; m++;
        }
        if (m < 20) return null;
        double best = Double.MAX_VALUE, bTau = Double.NaN, bA = 0;
        for (int k = 0; k <= 120; k++) {
            double tau = 0.10 * Math.pow(30.0, k / 120.0);       // 0.10 .. 3.0 s
            double se = 0, s1 = m, sy = 0, see = 0, sey = 0;
            for (int i = 0; i < m; i++) { double e = Math.exp(-tb[i] / tau); se += e; see += e * e; sy += yb[i]; sey += e * yb[i]; }
            double det = see * s1 - se * se; if (Math.abs(det) < 1e-12) continue;
            double A = (sey * s1 - se * sy) / det, B = (see * sy - se * sey) / det, ss = 0;
            for (int i = 0; i < m; i++) { double d = yb[i] - (A * Math.exp(-tb[i] / tau) + B); ss += d * d; }
            if (ss < best) { best = ss; bTau = tau; bA = A; }
        }
        double sd = Math.sqrt(best / m);
        if (Double.isNaN(bTau) || Math.abs(bA) < 3000 || sd > 0.08 * Math.abs(bA) || bTau <= 0.1001 || bTau >= 2.99) return null;
        return new double[]{bTau, bA, sd / Math.abs(bA)};
    }

    // was: static double fastPp(List<byte[]> recs) {      // 0.155.0 SLOWBEAT (was)
    static double fastPp(List<byte[]> recs, boolean pairs) {      // 0.155.0 SLOWBEAT
        List<Double> a = new ArrayList<>();
        double uv = ScaleSetting.uv();
        for (byte[] f : recs) {
            if (f.length != 1584 || EcgWhoopSpec.r16Count(f) != 500 || EcgWhoopSpec.r16LeadOffCount(f) > 0) continue;
            double[] x = new double[500], c = new double[501];
            for (int i = 0; i < 500; i++) { x[i] = EcgWhoopSpec.r16Sample(f, i) * uv; c[i + 1] = c[i] + x[i]; }
            double[] y = new double[500], d = new double[501];
            for (int i = 0; i < 500; i++) { int lo = Math.max(0, i - 25), hi = Math.min(500, i + 26); y[i] = x[i] - (c[hi] - c[lo]) / (hi - lo); d[i + 1] = d[i] + y[i]; }
            double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE;
            for (int i = 30; i + 10 <= 470; i++) { double v = (d[i + 10] - d[i]) / 10; if (v < mn) mn = v; if (v > mx) mx = v; }
            a.add(mx - mn);
        }
        if (a.size() < 8) return Double.NaN;
        if (pairs) for (int i = 0; i + 1 < a.size(); i++) a.set(i, Math.max(a.get(i), a.get(i + 1)));      // 0.155.0 SLOWBEAT
        java.util.Collections.sort(a);
        return a.get(a.size() / 2);
    }

    /** 10 Hz line of the record: one lock-in value per full second, their 90th percentile, in counts. */
    static double tone10(List<byte[]> recs) {
        List<Double> a = new ArrayList<>();
        for (byte[] f : recs) {
            if (f.length != 1584 || EcgWhoopSpec.r16Count(f) != 500) continue;
            double m = 0; for (int i = 0; i < 500; i++) m += EcgWhoopSpec.r16Sample(f, i); m /= 500;
            double si = 0, sq = 0;
            for (int i = 0; i < 500; i++) { double ph = 2 * Math.PI * 10.0 * i / 500.0, v = EcgWhoopSpec.r16Sample(f, i) - m; si += v * Math.cos(ph); sq += v * Math.sin(ph); }
            a.add(2.0 * Math.hypot(si / 500, sq / 500));
        }
        if (a.size() < 8) return Double.NaN;
        java.util.Collections.sort(a);
        return a.get((int) Math.min(a.size() - 1, Math.floor(0.9 * (a.size() - 1) + 0.5)));
    }

    static void notHeartGate(Result r) {
        if (!Double.isNaN(r.tone10Counts) && r.tone10Counts >= TONE_GATE_COUNTS)
            r.notHeart = String.format(Locale.UK, "A 10 Hz test tone is in this record (%.0f counts), so it is not read as a heartbeat.", r.tone10Counts);
        // was: else if (!Double.isNaN(r.fastPpUv) && r.fastPpUv < MIN_HEART_PP_UV)      // 0.155.0 SLOWBEAT (was)
        else if (!Double.isNaN(r.fastPpUv) && r.fastPpUv < MIN_HEART_PP_UV && !(r.hr <= 40 && r.fastPp2Uv >= MIN_HEART_PP_UV))      // 0.155.0 SLOWBEAT
            r.notHeart = String.format(Locale.UK, "The fast part of this record is only %.0f uV peak to peak, too small to be read as a heartbeat.", r.fastPpUv);
        if (r.notHeart == null) return;
        r.afState = AfScreen.INCONCLUSIVE; r.afLike = false; r.screenRun = false; r.dash = null; r.rhythm = null;
        if (r.af != null) { r.af.state = AfScreen.INCONCLUSIVE; r.af.dash = null; r.af.why = "not a heartbeat record"; }
        if (r.qt != null && r.qt.status == EcgIntervals.Status.OK) { r.qt.status = EcgIntervals.Status.UNCERTAIN; r.qt.reason = "the record is not a heartbeat"; }
        r.qtBands = null;
        if (r.tone10Counts >= TONE_GATE_COUNTS) { r.hr = Double.NaN; r.rmssd = Double.NaN; }
    }

    /** 0.116.0 (audit item 11): rAmpUv quotes the averaged-beat table R when there is one (QUOTE_TABLE_R). Pure. */
    static void quoteTableR(Result r) {
        if (!QUOTE_TABLE_R || r == null || r.qt == null || r.qt.seg == null || !r.qt.seg.valid || r.qt.beatsUsed < EcgIntervals.MIN_BEATS) return;      // under 40 averaged beats the per-beat median (more beats) stays
        double t = Math.abs(r.qt.rAmpUv);
        if (Double.isNaN(t) || Double.isInfinite(t) || t <= 0) return;
        r.rAmpUv = t; r.rAmpFrom = "table";
    }

    /** 0.116.0 (audit item 8): the beats of a run (pk: sample index within run[skip..]) whose averaged-beat window (EcgIntervals.PRE before to POST after R; the per-beat amplitude window
     *  is inside it) touches a stored second with max |counts| >= LEVEL_STEP_COUNTS or the LEVEL_RELEASE_S after one. The skipped settling seconds count too (their release can reach the run).
     *  Adds the measured seconds and the beats to r's counters. Pure. */
    static java.util.Set<Integer> levelStepBeats(List<byte[]> run, int skip, List<Integer> pk, Result r) {
        java.util.Set<Integer> out = new java.util.HashSet<>();
        int nAll = run.size() * FS, rel = (int) Math.round(LEVEL_RELEASE_S * FS), off = skip * FS;
        int[] cum = null;
        for (int s = 0; s < run.size(); s++) {
            byte[] f = run.get(s);
            int mx = 0;
            for (int k = 0; k < FS; k++) mx = Math.max(mx, Math.abs(sample(f, k)));
            if (mx < LEVEL_STEP_COUNTS) continue;
            if (cum == null) cum = new int[nAll + 1];
            if (s >= skip && r != null) r.levelStepSeconds++;
            int a = s * FS, b = Math.min(nAll, (s + 1) * FS + rel);
            cum[a] += 1; cum[b] -= 1;      // difference array, summed below
        }
        if (cum == null) return out;
        int run1 = 0;
        int[] pre = new int[nAll + 1];      // pre[i] = flagged samples in [0, i)
        for (int i = 0; i < nAll; i++) { run1 += cum[i]; pre[i + 1] = pre[i] + (run1 > 0 ? 1 : 0); }
        for (int p : pk) {
            int a = Math.max(0, off + p - EcgIntervals.PRE), b = Math.min(nAll, off + p + EcgIntervals.POST + 1);
            if (b > a && pre[b] - pre[a] > 0) out.add(p);
        }
        if (r != null) r.levelStepBeats += out.size();
        return out;
    }

    /*
     * R-wave amplitude (uV) and beat-to-beat noise (uV RMS of each beat minus
     * the run's median beat, -300..+550 ms) on the zero-phase 0.67-40 Hz +
     * 50 Hz-notch signal. Baseline = median of -200..-80 ms (PR segment).
     * Misshapen beats are skipped. Returns false if too few beats.
     */
    static boolean measureAmplitude(double[] counts, List<Integer> pk, java.util.Set<Integer> bad,
                                    boolean inv, List<Double> ampOut, List<Double> noiseOut) {
        double[] u = new double[counts.length];
        for (int i = 0; i < u.length; i++) u[i] = counts[i] * ScaleSetting.uv();
        double[] z = EcgWhoopSpec.improvedFilter(u);
        int pre = (int) (0.30 * FS), post = (int) (0.55 * FS), srch = (int) (0.03 * FS);
        int b0 = (int) (0.20 * FS), b1 = (int) (0.08 * FS);
        List<double[]> beats = new ArrayList<>();
        List<Double> amps = new ArrayList<>();
        for (int p : pk) {
            if (bad.contains(p) || p - pre < 0 || p + post >= z.length) continue;
            double base = median(sub(z, p - b0, p - b1));
            double pkv = inv ? Double.MAX_VALUE : -Double.MAX_VALUE;
            for (int i = p - srch; i <= p + srch; i++) pkv = inv ? Math.min(pkv, z[i]) : Math.max(pkv, z[i]);
            amps.add(Math.abs(pkv - base));
            double[] w = new double[pre + post];
            for (int j = 0; j < w.length; j++) w[j] = z[p - pre + j] - base;
            beats.add(w);
        }
        if (beats.size() < 5) return false;
        int len = pre + post;
        double[] tmpl = new double[len];
        double[] col = new double[beats.size()];
        for (int j = 0; j < len; j++) {
            for (int g = 0; g < beats.size(); g++) col[g] = beats.get(g)[j];
            Arrays.sort(col);
            int m = col.length / 2;
            tmpl[j] = col.length % 2 == 1 ? col[m] : (col[m - 1] + col[m]) / 2.0;
        }
        for (double[] w : beats) {
            double ss = 0;
            for (int j = 0; j < len; j++) { double d = w[j] - tmpl[j]; ss += d * d; }
            noiseOut.add(Math.sqrt(ss / len));
        }
        ampOut.addAll(amps);
        return true;
    }

    static List<Double> sub(double[] a, int from, int to) {
        List<Double> out = new ArrayList<>();
        for (int i = from; i < to; i++) out.add(a[i]);
        return out;
    }

    /** Pearson correlation of y[from .. from+t.length) with t (numpy corrcoef) */
    static double pearson(double[] y, int from, double[] t) {
        int n = t.length;
        double my = 0, mt = 0;
        for (int i = 0; i < n; i++) { my += y[from + i]; mt += t[i]; }
        my /= n; mt /= n;
        double sxy = 0, sxx = 0, syy = 0;
        for (int i = 0; i < n; i++) {
            double a = y[from + i] - my, c = t[i] - mt;
            sxy += a * c; sxx += a * a; syy += c * c;
        }
        return sxy / Math.sqrt(sxx * syy);
    }

    static double median(List<Double> v) {
        double[] a = new double[v.size()];
        for (int i = 0; i < a.length; i++) a[i] = v.get(i);
        Arrays.sort(a);
        int m = a.length / 2;
        return a.length % 2 == 1 ? a[m] : (a[m - 1] + a[m]) / 2.0;
    }

    // ------------------------------------------------------------------ strip

    /**
     * The whole stored recording laid out for the saved ECG image. Pure Java
     * so it can be tested against real captures without a phone.
     */
    public static final class Strip {
        /** Display trace in mV (zero-phase 0.67-40 Hz + 50 Hz notch; from 0.116.0 after the strap pole is undone, StrapPole); NaN = no usable signal. */
        public double[] mv = new double[0];
        /** Strap quality byte (0-3) of the record each sample came from. */
        public byte[] quality = new byte[0];
        /** R-peak sample indices, found only inside quality-3 stretches of 5 s or more. */
        public int[] beats = new int[0];
        public long startUnix;
        /** Record sequence number of sample 0, so other streams can be laid on the same clock. */
        public long firstSeq;
        /**
         * Optical pulse (R20), six channels at 50 Hz, band-passed and inverted so the pulse peak
         * points up; NaN = none. Channel i sits at byte offset EcgAux.PULSE_OFFS[i]. See EcgAux.
         */
        public double[][] pulse = new double[0][];
        /** Per channel {beat-locked swing, random-time control, steepest rise ms, its SD, foot ms, its SD, peak ms, beats}. */
        public double[][] pulseStats = new double[0][];
        /** Indices of the (up to two) channels that lock best to the heartbeat, best first. */
        public int[] pulseShow = new int[0];
        /** Wrist motion, 100 Hz, mg of acceleration change within each second; NaN = none. See EcgAux. */
        public double[] motionMg = new double[0];
        /** 0.91.0: per sample on the same grid as mv: 1 = at the rail (|counts| >= 126976), 2 = inside the strap's own fast-recovery window (tag bit 6), 0 = neither or no sample. Read from the stored frames, not estimated. */
        public byte[] flags = new byte[0];
        /** 0.39.0: unfiltered trace in uV on the same sample grid as mv (NaN = rail, fast recovery or no sample). */
        public double[] rawUv = new double[0];
        /** 0.39.0: sample index of the first stored record that holds samples (the event 118 anchor is this + 1.01 s). */
        public int firstSampleIdx;
        /** 0.39.0: strap RMSSD in ms (R16 bytes 29-30, u16 LE) from the last record where it is not 65535; -1 = never released. */
        public int strapRmssd = -1;
        /** 0.39.0: strap result code (R16 byte 23) of the last record where it is not 0; 0 = no verdict. */
        public int strapResult;
        /** 0.109.0 (X7-7): bytes 26 (result-2 reason mask, bits 0-3 low amplitude / significant noise / unstable signal / not enough data, rev21 s100.1) and 27 (the strap's heart rate)
         *  of that same verdict record; both are latched at the verdict (A603.1, A603.4). -1 = no verdict record. */
        public int strapMask = -1, strapHr = -1;
        /** 0.109.0 (X7-7): per stored record (index = sequence - firstSeq): samples it holds, the stream index of its first sample (samples counted from the first one, no gaps), contact-off samples (b0 bit 7 clear) and the quality byte; -1 / 0 where there is no record. */
        public int[] recCount = new int[0], recStream0 = new int[0], recOff = new int[0], recQ = new int[0];
        /** 0.109.0 (B4): per stored record the progress byte (R16 byte 25) and result byte (23); 0 where there is no record. StrapTrust.verdictRun finds the strap's verdict run with them. */
        public int[] recProg = new int[0], recRes = new int[0];
        /** 0.109.0 (X7-7f, XR1): per stored record, true when its FIRST sample is contact-off (the contact bit can change at a record start). */
        public boolean[] recFirstOff = new boolean[0];
        /** 0.119.0 (E1 task 3): per stored record (index = sequence - firstSeq) the lead-off trailer's mean |I + jQ| (EcgWhoopSpec.r16LeadOffMeanMag; about 80 with good contact,
         *  120 at 10 kOhm on the 18 Oct ladder); NaN where there is no record or no trailer. For CoachRules.split (the report's one fix line). */
        public double[] recImp = new double[0];
        /** 0.109.0 (X7-7, A604.5): the lead-on index c (first sample of the first contact run of at least 63 samples; 1 for a normal start; -1 none). The strap's 118 clock: ms of stream sample k = 541 + 2k - 2(c - 1). */
        public int leadOnC = -1;
        /** 0.109.0 (X7-7): the first HEAD_S seconds of the stream, uV, every sample as stored (rail and fast-recovery samples kept, missing records NaN): input of the strap-window measures (StrapDecode). */
        public double[] headUv = new double[0];
        /** 0.109.0 (X7-7): per head sample: bit 0 contact off, bit 1 at the rail, bit 2 fast recovery (StrapDecode.HF_*); 0 = a clean sample. */
        public byte[] headFlag = new byte[0];
        /** 0.109.0 (X7-8): the strap's per-second record R18 laid on the stored records (index = R18 time stamp - startUnix; X6 finding 1: R18 second s = the R16 record stamped [s + phase, s + phase + 1)):
         *  optical heart rate (byte 22), the optical beat intervals it lists (byte 23 = count, up to 4 u16 ms from byte 24), wrist accel step in g (float at byte 41). -1 / null / NaN where none. */
        public int[] r18Hr = new int[0];
        public int[][] r18Rr = new int[0][];
        public double[] r18StepG = new double[0];
    }

    /** @param records stored R16 frames (1584 bytes each), any order */
    public static Strip strip(List<byte[]> records) { return stripImpl(records, true); }

    /** 0.92.0: the same strip with no side effects (no pooling of the beats, no report rewrite): for the strip viewer, which may open a reading that was analysed a moment ago. */
    public static Strip stripQuiet(List<byte[]> records) { return stripImpl(records, false); }

    private static Strip stripImpl(List<byte[]> records, boolean publish) {
        Strip s = new Strip();
        List<byte[]> recs = new ArrayList<>();
        for (byte[] f : records) if (f.length == 1584) recs.add(f);
        if (recs.isEmpty()) return s;
        recs.sort((a, b) -> Long.compare(u32(a, 11) & 0xffffffffL, u32(b, 11) & 0xffffffffL));
        long first = u32(recs.get(0), 11) & 0xffffffffL;
        long last = u32(recs.get(recs.size() - 1), 11) & 0xffffffffL;
        int nRec = (int) Math.min(last - first + 1, 3600);          // at most one hour
        int n = nRec * FS;
        double[] raw = new double[n];
        Arrays.fill(raw, Double.NaN);
        byte[] q = new byte[n];
        byte[] flg = new byte[n];
        double[] imp = new double[nRec];      // 0.119.0 (E1 task 3)
        Arrays.fill(imp, Double.NaN);
        boolean[] startRec = new boolean[n];      // 0.116.0: samples of a short record (the first, 245: the strap's start-up step, 6-7 mV decaying with ts 0.4 s) are placed but not drawn
        for (byte[] f : recs) {
            long idx = (u32(f, 11) & 0xffffffffL) - first;
            if (idx < 0 || idx >= nRec) continue;
            int cnt = Math.min(EcgWhoopSpec.r16Count(f), FS), base = (int) idx * FS, off = cnt < FS ? FS - cnt : 0;      // 0.116.0 (audit item 4): a short record (the first, 245) is the END of its second, as the live graph and the replay
            { double mg = EcgWhoopSpec.r16LeadOffMeanMag(f); if (mg > 0) imp[(int) idx] = mg; }      // 0.119.0 (E1 task 3)
            for (int k = 0; k < FS; k++) q[base + k] = f[21];
            for (int k = 0; k < cnt; k++) {
                int v = EcgWhoopSpec.r16Sample(f, k);
                if (off > 0) startRec[base + off + k] = true;
                // rail samples and the amplifier's fast-recovery window are not ECG
                if (EcgWhoopSpec.r16FastRecovery(f, k)) { flg[base + off + k] = 2; continue; }
                if (Math.abs(v) >= EcgWhoopSpec.R16_RAIL) { flg[base + off + k] = 1; continue; }
                raw[base + off + k] = v;
            }
        }
        double[] draw = raw.clone();      // 0.116.0: the display trace and the strip's beats leave a short record out, as 0.115.0 did (rawUv keeps every sample in place)
        for (int k = 0; k < n; k++) if (startRec[k]) draw[k] = Double.NaN;
        double[] mv = new double[n];
        Arrays.fill(mv, Double.NaN);
        int i = 0;
        while (i < n) {
            if (Double.isNaN(draw[i])) { i++; continue; }
            int j = i;
            while (j < n && !Double.isNaN(draw[j])) j++;
            if (j - i >= FS) {
                double[] uv = new double[j - i];
                for (int k = 0; k < uv.length; k++) uv[k] = draw[i + k] * ScaleSetting.uv();
                double[] z = EcgWhoopSpec.improvedFilter(StrapPole.shift(uv, EcgIntervals.STRAP_HP_FC_HZ));      // 0.116.0 (audit item 4): strap pole undone (0.05 Hz in its place; the 0.67 Hz zero-phase high-pass removes the DC it leaves)
                for (int k = 0; k < z.length; k++) mv[i + k] = z[k] / 1000.0;
            }
            i = j;
        }
        List<Integer> beats = new ArrayList<>();
        i = 0;
        while (i < n) {
            if (Double.isNaN(draw[i]) || q[i] != 3) { i++; continue; }
            int j = i;
            while (j < n && !Double.isNaN(draw[j]) && q[j] == 3) j++;
            if (j - i >= 5 * FS) {
                double[] seg = Arrays.copyOfRange(draw, i, j);
                for (int p : peaks(seg)) beats.add(i + p);
            }
            i = j;
        }
        s.mv = mv;
        s.quality = q;
        s.flags = flg;
        s.recImp = imp;      // 0.119.0 (E1 task 3)
        s.rawUv = new double[n];
        for (int k = 0; k < n; k++) s.rawUv[k] = Double.isNaN(raw[k]) ? Double.NaN : raw[k] * ScaleSetting.uv();
        long firstWithSamples = -1;
        for (byte[] f : recs) {
            if (EcgWhoopSpec.r16Count(f) > 0 && firstWithSamples < 0) firstWithSamples = (u32(f, 11) & 0xffffffffL) - first;
            int hv = (f[29] & 0xff) | ((f[30] & 0xff) << 8);
            if (hv != 0xFFFF && hv > 0) s.strapRmssd = hv;
            if ((f[23] & 0xff) != 0) { s.strapResult = f[23] & 0xff; s.strapMask = f[26] & 0xff; s.strapHr = f[27] & 0xff; }      // 0.109.0 (X7-7): bytes 26 and 27 of the same record
        }
        try { StrapDecode.mapRecords(s, recs, first, nRec); } catch (Throwable ignored) { }      // 0.109.0 (X7-7): record map, contact counts, lead-on c, the stream head
        s.firstSampleIdx = (int) Math.max(0, firstWithSamples) * FS;      // 0.116.0: still the START of that record's second (StrapBeatCheck's fallback B / 2 was fitted on it); a short first record's samples now sit at its end
        s.beats = new int[beats.size()];
        for (int k = 0; k < s.beats.length; k++) s.beats[k] = beats.get(k);
        s.startUnix = u32(recs.get(0), 15) & 0xffffffffL;
        s.firstSeq = first;
        Result analysed = lastResult;
        { java.lang.ref.WeakReference<Result> w = OWN151.get(); Result own = w == null ? null : w.get(); if (own != null && own.recordsIn == records.size() && EcgAux.sameReading(own, s)) analysed = own; }      // 0.151.0 LIGHT: this thread's own analysis of this reading: the light pages analyse another one at any time, and the report of a new reading must not be lost to that
        if (publish && analysed != null && analysed.recordsIn == records.size() && (!EcgAux.SAME_READING_ONLY || EcgAux.sameReading(analysed, s))) { PooledSegments.addReading(EcgReport.appCtx, s); EcgReport.saveReportFile(analysed, s); }   // 0.40.0: pool the beats; 0.109.0 (R3 N4): only when lastResult is this reading (same first record), not another reading with the same record count
        return s;
    }

    /*
     * Breathing rate from the ECG, research only (0.3.2). Two independent estimates from the same beats:
     * EDR (R-S height modulated by breathing: with paced breathing at 6 and 12 per minute the height swings
     * peaked at 6.0 and 12.3 per minute) and RSA (beat interval lengthens and shortens with breathing).
     * Both are a Lomb-Scargle peak between 6 and 30 per minute. When they agree within 1 per minute the
     * estimate is marked good. Not a medical measurement.
     */
    public static final class Breath {
    private Breath() {}

    public static final double MIN_PER_MIN = 6, MAX_PER_MIN = 30;
    public static final int MIN_BEATS = 40;
    public static final double MIN_SPAN_S = 40;

    public static final class Result {
        public int beats, intervals;
        public double spanS = Double.NaN;
        public double edrRate = Double.NaN, edrRatio = Double.NaN;
        public double rsaRate = Double.NaN, rsaRatio = Double.NaN;
        public double ampModPct = Double.NaN;
        public boolean enough, agree;
        public String note = "";

        /** Best single estimate: the EDR rate (it held at paced 6 and 12 per minute; the RSA peak did not at 6). */
        public double rate() { return enough ? edrRate : Double.NaN; }

        @Override
        public String toString() {
            if (!enough) return String.format(Locale.US, "not_enough beats=%d spanS=%.0f %s", beats, spanS, note).trim();
            return String.format(Locale.US,
                    "rate=%.1f ratio=%.1f rsa=%.1f rsaRatio=%.1f ampModPct=%.1f agree=%b beats=%d intervals=%d spanS=%.0f",
                    edrRate, edrRatio, rsaRate, rsaRatio, ampModPct, agree, beats, intervals, spanS);
        }
    }

    /**
     * @param beatT   time (s) of each accepted beat
     * @param beatAmp R-S height of that beat (any consistent unit)
     * @param rrT     time (s) of the beat that ends each interval
     * @param rrMs    interval (ms); intervals touching a rejected beat must already be left out
     */
    public static Result estimate(double[] beatT, double[] beatAmp, double[] rrT, double[] rrMs) {
        Result r = new Result();
        int n = Math.min(beatT.length, beatAmp.length);
        r.beats = n;
        if (n < MIN_BEATS) { r.note = "few_beats"; return r; }
        double[] med = new double[n];
        System.arraycopy(beatAmp, 0, med, 0, n);
        java.util.Arrays.sort(med);
        double m = med[n / 2];
        if (!(m > 0)) { r.note = "no_amplitude"; return r; }
        double[] t = new double[n], a = new double[n];
        int k = 0;
        for (int i = 0; i < n; i++) {
            if (beatAmp[i] > 0.5 * m && beatAmp[i] < 1.8 * m) { t[k] = beatT[i]; a[k] = beatAmp[i]; k++; }
        }
        if (k < MIN_BEATS) { r.note = "few_beats_after_outliers"; return r; }
        t = java.util.Arrays.copyOf(t, k);
        a = java.util.Arrays.copyOf(a, k);
        r.beats = k;
        r.spanS = t[k - 1] - t[0];
        if (r.spanS < MIN_SPAN_S) { r.note = "short"; return r; }
        double mean = 0;
        for (double v : a) mean += v;
        mean /= k;
        double var = 0;
        for (double v : a) var += (v - mean) * (v - mean);
        r.ampModPct = 100.0 * Math.sqrt(var / k) / mean;
        double[] e = peak(t, a);
        r.edrRate = e[0];
        r.edrRatio = e[1];
        // interval series
        int cnt = 0;
        int rn = Math.min(rrT.length, rrMs.length);
        double[] rt = new double[rn], rv = new double[rn];
        for (int i = 0; i < rn; i++) {
            if (rrMs[i] > 500 && rrMs[i] < 1500) { rt[cnt] = rrT[i]; rv[cnt] = rrMs[i]; cnt++; }
        }
        r.intervals = cnt;
        if (cnt >= MIN_BEATS) {
            double[] s = peak(java.util.Arrays.copyOf(rt, cnt), java.util.Arrays.copyOf(rv, cnt));
            r.rsaRate = s[0];
            r.rsaRatio = s[1];
            r.agree = Math.abs(r.rsaRate - r.edrRate) <= 1.5;
        }
        r.enough = true;
        return r;
    }

    /** Lomb-Scargle over 6..30 per minute; returns {peak rate per minute, peak power / median power}. */
    static double[] peak(double[] t, double[] x) {
        int n = t.length;
        double mean = 0;
        for (double v : x) mean += v;
        mean /= n;
        double[] y = new double[n];
        for (int i = 0; i < n; i++) y[i] = x[i] - mean;
        int steps = 81;
        double lo = MIN_PER_MIN / 60.0, hi = MAX_PER_MIN / 60.0;
        double[] p = new double[steps];
        double bestP = -1;
        int best = 0;
        for (int s = 0; s < steps; s++) {
            double f = lo + (hi - lo) * s / (steps - 1);
            double w = 2 * Math.PI * f;
            double sn = 0, cs = 0;
            for (int i = 0; i < n; i++) { sn += Math.sin(2 * w * t[i]); cs += Math.cos(2 * w * t[i]); }
            double tau = Math.atan2(sn, cs) / (2 * w);
            double yc = 0, ys = 0, cc = 0, ss = 0;
            for (int i = 0; i < n; i++) {
                double c = Math.cos(w * (t[i] - tau)), si = Math.sin(w * (t[i] - tau));
                yc += y[i] * c; ys += y[i] * si; cc += c * c; ss += si * si;
            }
            p[s] = 0.5 * ((cc > 1e-12 ? yc * yc / cc : 0) + (ss > 1e-12 ? ys * ys / ss : 0));
            if (p[s] > bestP) { bestP = p[s]; best = s; }
        }
        double[] srt = p.clone();
        java.util.Arrays.sort(srt);
        double med = (srt[steps / 2 - 1] + srt[steps / 2]) / 2.0;
        double f = lo + (hi - lo) * best / (steps - 1);
        return new double[]{f * 60.0, med > 0 ? bestP / med : Double.NaN};
    }
}
}
