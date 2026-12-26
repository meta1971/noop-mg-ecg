package com.noop.mgecg;

// FILE VERSION 0.116.0 (6 Dec 2026): RQS_WIDE on: table R, Q and S from the 0.5-150 Hz beat (strap roll-off and pole undone; audit item 3, R +4-6 % on the wrist); Result.rMethod ('wide' / '40Hz') is stored with every reading (report meta ecg-rm) so the R trend marks the step as it does for qtMethod.
//   COPY_FC_HZ: this copy's own strap corner (A 0.393 Hz measured, B and C 0.40 until their cell steps; EcgScenario sets it); it is a row of the scenario list (scenarioFcs) and its name says so. Corners print with 3 decimals.
// FILE VERSION 0.109.0 (3 Dec 2026, B3): averaged-beat accuracy, each step behind its own switch (measured on the LabD exact waveforms and his heart readings, B3/notes.txt).
//   ON in 0.109.0: SKIP_PREMATURE, and the detail-card heights; OFF until W1 decides the body-reading method: BASELINE_FIX, HEADLINE_TABLE, RQS_WIDE. All off = 0.108.2 exactly.
//   BASELINE_FIX (X3 M1b): the strap pole is undone ONCE on the continuous run (zero-phase 0.30 Hz high-pass first) and a line through the PR level of every beat is
//     subtracted, instead of integrating each window and levelling it on its last 80 ms (which hold the next P wave from about 65 bpm); per measure (FIX_QT, FIX_T,
//     FIX_ST, FIX_PQRS) the table takes the restored beat or the 0.108.2 one; HEADLINE_TABLE (X3 M3): the QT tile / headline is the table's own delineation
//     (EcgSegments.fid), not a second method that read 17 ms shorter on his heart; SKIP_PREMATURE (X3 M4): a window whose next beat comes early is left out of the
//     average; RQS_WIDE (X8 P3): R, Q and S heights from the 0.5-150 Hz beat with the strap roll-off undone; detail-card heights against the PR baseline (X3 M5).
// FILE VERSION 0.102.0 (1 Dec 2026): the waves-and-segments table (Result.seg) undoes the same strap high-pass corner as the headline (STRAP_HP_FC_HZ; 0 = as recorded, then nothing changes). 0.7.0 (23 Nov): (1) SCENARIOS: every reading measures the same averaged beat under each candidate strap high-pass model (Result.scen); the headline model is a setting
//   (EcgScenario, default as recorded); (2) the 0.5-150 Hz detail beat is corrected for the strap's measured roll-off above 40 Hz (addenda 413, 414)
// FILE VERSION 0.6.0 (20 Oct): segments (EcgSegments) computed on the same kept beats; step-test claim about the strap high-pass withdrawn
// (0.2.8, 3 Oct: slope-based QRS onset, shape gate 0.60, QT per heart-rate band, wide-band detail beat)

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * EXPERIMENTAL single-lead QT measurement from the AVERAGED heartbeat of a stored 500 Hz recording.
 * RESEARCH ONLY. Not a diagnosis, not validated against a 12-lead ECG.
 *
 * Pipeline (pure Java, no Android):
 *  1. each quality-3 run is cleaned with a zero-phase 0.67-40 Hz band-pass plus a 50 Hz notch
 *     (a zero-phase digital high-pass up to 0.67 Hz is within the AHA/AAMI allowance for ST/QT work)
 *  2. a window of 400 ms before to 750 ms after every R peak is cut out (beats that failed the
 *     shape check, and beats near the run edges where the filter has not settled, are skipped)
 *  3. windows that do not match the median beat (correlation < 0.90) are dropped
 *  4. the rest are averaged; noise of the average comes from an odd/even split
 *  5. QRS onset = tangent on the steepest slope into the QRS meeting the PR baseline
 *     T end      = tangent on the steepest descent of the T wave meeting the baseline
 *     QT = T end - QRS onset;  QTcF = QT / RR^(1/3) (Fridericia; Bazett over-corrects at high rates)
 *  6. 200 bootstrap resamples of the beats give a 95% interval
 *
 * A number is only shown when: >= 40 beats, T wave >= 8x the averaged-beat noise, interval half-width
 * <= 30 ms, heart rate 40-110 bpm. Otherwise the reason is shown instead.
 *
 * The ST level (J+60 style, relative to the PR baseline) is computed for the log only. It is NOT
 * shown or interpreted: the wrist-to-finger vector is not a standard lead, so standard ST criteria do
 * not apply, and low-frequency noise (0.5-5 Hz) is large next to a 0.1 mV deviation.
 */
public final class EcgIntervals {

    private EcgIntervals() {}

    public static final int FS = 500;
    public static final int PRE = 200;     // 400 ms before R
    public static final int POST = 375;    // 750 ms after R
    public static final int EDGE_START = 750;   // skip beats in the first 1.5 s of a run (filter settling)
    public static final int EDGE_END = 500;     // and the last 1.0 s
    public static final int MIN_BEATS = 40;
    public static final double MIN_T_TO_NOISE = 8.0;
    public static final double MAX_HALF_WIDTH_MS = 30.0;
    /** The wider range allowed for the averaged-beat QT when nothing else speaks against the reading. Checked on real readings: what it opens fits a neighbouring reading or the person's own QT line; beyond 15 ms not always. */      // 0.155.0 SEGFIX
    static final double QT_WIDE_MS = 15.0;      // 0.155.0 SEGFIX
    /** Beats must correlate this well with the median beat. 0.90 threw away about 60% of beats that were only noisy, not odd
     *  (two real sessions); 0.60 keeps them, narrows the QT range, and still rejects genuinely different beats. */
    public static final double SHAPE_GATE = 0.60;
    public static final int BOOTSTRAPS = 200;

    /** T-end method: 0 = tangent on the steepest descent (used; best across both high-pass cases on 95 annotated QT Database records),
     *  1 = cumulative-area point (overshot by 19-87 ms, unused), 2 = fraction of the T amplitude (good only if the strap has the high-pass). */
    public static volatile int TEND_METHOD = 0;
    /** The tangent crosses the baseline a little before the true T end, so published tangent implementations take the point
     *  this many ms after the crossing (Moeyersons et al. 2017 use 20 ms). 15 ms balances the bias whether or not the strap has the high-pass (QT Database, 95 records). */
    public static volatile double TANGENT_OFFSET_MS = 15;
    /** Share of the area under the T wave (apex to apex + 300 ms) that must be reached for the area method. */
    public static volatile double AREA_FRAC = 0.95;
    /** Fraction of the T amplitude the smoothed down-slope must fall to for the threshold method. */
    public static volatile double THR_FRAC = 0.10;
    /** Corner of a first-order high-pass to undo on the averaged beat before measuring. 0 = measure the beat as recorded (default from 18 Oct 2026).
     *  Earlier builds undid an assumed 1.5 Hz high-pass (T wave about halved, QT 30-40 ms short against one reference device, issue #891).
     *  Not undoing it is kept because the one device comparison on record (Polar H10, one 197 s window: QT 345 ms against 363 ms as recorded and
     *  407 ms with the undo) favours it. The 18 Oct battery step test was WITHDRAWN on 19 Oct (late): on a re-run its amplitudes were mostly
     *  selection bias and its fall/rise ratio cannot show DC coupling, so whether the stored ECG has a high-pass of its own is NOT settled.
     *  The 0.51 Hz second-order filter belongs to the strap's live stream (R17) relative to R16. Set to 1.5 to restore the old behaviour.
     *  0.54.4 (decode log 191): the chip's own input coupling is an EXTERNAL capacitor on CAPP / CAPN (ADI's board: 1 uF = 0.5 Hz); the strap's step decays need 10-22 uF, a corner of 0.02-0.05 Hz (INFERRED). That is far below the T wave's band, which is why 0 stays right. */
    public static volatile double STRAP_HP_FC_HZ = 0.40;
    /** 0.116.0 (audit item 7, N3): this copy's own strap corner (Hz), set by EcgScenario.load from the stored per-copy value (default by copy: A 0.393 from its
     *  start-up decays, ts 0.405 s; B and C 0.40 until their cell steps). It is one row of the scenario list (scenarioFcs) whatever the headline is. 0 = none. */
    public static volatile double COPY_FC_HZ = 0;
    /*  0.79.0 (23 Nov 2026, addendum 414): the default is 0.40 Hz again, on three independent measurements (INFERRED, strong, not yet proven by a known step):
     *  (1) REAL SKIN, no phone: 282 natural start-ups; the unsaturated ones decay as ONE exponential, tau 0.39-0.41 s (0.40 Hz), amplitude 0.995-1.002 of the step, linear in step size (279.2, 280, 282);
     *  (2) tone rig: start-up decay 0.443-0.452 s; (3) tone curve 5..0.25 Hz: one pole 0.40-0.44 Hz that moved x0.949 with a 100.4 kOhm series resistor, equal to the amplitude loading 0.948:
     *  a series capacitor of about 0.2 uF into about 1.8 MOhm at the strap's input (412). The slower decays (2-9 s after steps, 2.4 s after fast-recovery runs) follow overload, not the small-signal corner.
     *  The 30 Oct "flat spectrum down to 0.0125 Hz" cannot exclude a pole (the drift's own spectrum is unknown; on 23 Nov the spectrum rises to low frequency with a knee near 0.2-0.4 Hz).
     *  24 Nov 2026 (decode log 434): four step decays with 100 ohm across the leads and no phone gave 0.382-0.416 s (0.38-0.42 Hz): the strap's own corner. As recorded stays one tap away (EcgScenario) and is printed beside every headline. */

    /** 23 Nov 2026 (addenda 408-414): the candidate strap high-pass models. None is settled, so every reading is measured under all of them and the report lists them.
     *  0     as recorded: 30 Oct test (no strap high-pass down to 0.01 Hz); H10 comparison (strap QT already +12 ms long as recorded).
     *  0.03  slow input coupling: the 8-9 Nov step decays (2-8 s), 10-22 uF (decode log 191).
     *  0.27 / 0.35 / 0.50  the chip's own analog high-pass if the strap has the sister chips' 1 uF between CAPP and CAPN: R 600 / 450 / 320 kOhm (MAX30001 / MAX30003 data sheets;
     *        the MAX86176's own sheet is under NDA, so this is INFERRED from the family).
     *  0.40  the load-dependent pole of the 22-23 Nov tone runs (0.403 and 0.437 fit; start-up decay 0.40 Hz on the tone rig).
     *  0.60  upper test: where the wrist lead's ST reaches zero on 23 Nov (post hoc, one reading).
     *  1.50  the assumption of builds before 18 Oct (withdrawn; kept so old reports can be compared). */
    public static final double[] SCEN_FC = {0, 0.03, 0.27, 0.35, 0.40, 0.50, 0.60, 1.50};
    public static final String[] SCEN_NAME = {
            "As recorded (no strap high-pass)",
            "Slow input coupling, 0.03 Hz (step decays)",
            "Chip high-pass 0.27 Hz (1 uF, 600 kOhm)",
            "Chip high-pass 0.35 Hz (1 uF, 450 kOhm)",
            "Strap corner 0.40 Hz (start-ups, step decays)",
            "Chip high-pass 0.50 Hz (1 uF, 320 kOhm)",
            "Upper test 0.60 Hz",
            "Old assumption 1.50 Hz (withdrawn 18 Oct)"};
    /** One more corner of the owner's choice for the table (0 = none). */
    public static volatile double SCEN_CUSTOM_HZ = 0;

    /** The models of the scenario table: SCEN_FC, then (0.116.0) this copy's corner in its place by size when it is not one of them, then the custom corner. */
    public static double[] scenarioFcs() {
        double[] o = SCEN_FC.clone();
        double cp = COPY_FC_HZ;
        boolean addCp = cp > 0;
        for (double f : o) if (Math.abs(f - cp) < 1e-6) addCp = false;
        if (addCp) {
            int at = 0;
            while (at < o.length && o[at] < cp) at++;
            double[] n = new double[o.length + 1];
            System.arraycopy(o, 0, n, 0, at);
            n[at] = cp;
            System.arraycopy(o, at, n, at + 1, o.length - at);
            o = n;
        }
        double cu = SCEN_CUSTOM_HZ;
        boolean add = cu > 0;
        for (double f : o) if (Math.abs(f - cu) < 1e-6) add = false;
        if (!add) return o;
        double[] w = Arrays.copyOf(o, o.length + 1);
        w[o.length] = cu;
        return w;
    }

    public static String scenarioName(double fc) {
        if (COPY_FC_HZ > 0 && Math.abs(COPY_FC_HZ - fc) < 1e-6) return String.format(Locale.US, "This strap's corner %.3f Hz (set for this copy)", fc);      // 0.116.0 (N3)
        for (int i = 0; i < SCEN_FC.length; i++) if (Math.abs(SCEN_FC[i] - fc) < 1e-6) return SCEN_NAME[i];
        return String.format(Locale.US, "Custom corner %.3f Hz", fc);
    }

    /** Strap response above 40 Hz measured with tones against 54 dB-below-full-scale (addenda 408-413): gain = exp(-(f / 213 Hz)^2)
     *  (20 Hz 0.99, 40 Hz 0.97, 70 Hz 0.90, 110 Hz 0.77, 190 Hz 0.45), linear phase. The detail beat undoes it up to HF_COMP_MAX_HZ and holds that gain above. */
    public static volatile boolean HF_COMP = true;
    public static final double HF_COMP_S_HZ = 213.0, HF_COMP_MAX_HZ = 100.0;

    // ---------------------------------------------------------------- 0.109.0 (B3): switchable steps, each scored on its own (B3/notes.txt)
    /** X3 M1b: undo the strap pole once on the continuous run + PR-knot line (true), or per window as in 0.108.2 (false). Only when STRAP_HP_FC_HZ > 0.
     *  OFF in 0.109.0 until W1 (W1/decision.txt) settles the body-reading T/ST/QT method. Measured (B3/notes.txt): exact skin sims table QT 17 -> 31/38, T 20 -> 38/38,
     *  ST60 8 -> 38/38; his heart readings move little (QT -1 ms, T -1 uV, ST60 +4 uV) and ST60 precision TEST x1.40 (DEV x0.78). */
    public static final boolean BASELINE_FIX = true;      // 0.109.0 (X7b-2): ON for T only (FIX_T), the X3 M1b chain for W1's T = PA
    /** Which table measures take the restored beat when BASELINE_FIX is on (false = that measure stays on the 0.108.2 per-window chain).
     *  QT = QRS onset to T end, T peak time, QTc, U wave; T = T amplitude; ST = ST J/60/80, slope, TP level; PQRS = QRS edges, R/Q/S, P wave, PR. */
    public static final boolean FIX_QT = false, FIX_T = true, FIX_ST = false, FIX_PQRS = false;      // 0.109.0 (X7b-2): T only (W1: QT = PC, ST60/P/PR/QRS stay 0.108.2)
    /** X3 M3: the QT tile / headline (and its 95% range) come from the table's delineation (EcgSegments.fid on the same beats); false = EcgIntervals.measure as in 0.108.2.
     *  OFF in 0.109.0 until W1 decides the body QT method. Measured: skin sims tile QT 0 -> 17/38 within 10 ms (33/38 with BASELINE_FIX); his heart tile QT +23 ms
     *  (tile and table now 121 of 122 readings > 10 ms apart -> 0), tile QT precision x1.27 (the table's own). */
    public static final boolean HEADLINE_TABLE = true;      // 0.109.0 (X7b-2): ON (W1 T8 CONFIRMED: tile T 19.7 uV below the table T on the same beats)
    /** X3 M4: leave out a window whose NEXT beat comes before PREMATURE_NEXT x the run's median gap (its T end and TP are overrun by the early beat).
     *  ON: skin sims premature items 20-22 table QT 642-648 -> 430-462 ms (truth 432); his heart readings: no value moves (median shift 0), precision unchanged. */
    public static final boolean SKIP_PREMATURE = false;      // 0.109.0 (X7b-2): OFF, X3 M4 is not in X3/registered.txt (no frozen TEST)
    public static final double PREMATURE_NEXT = 0.80;
    /** 0.109.0 (W1 via X7c): SHIP QT = PC (W1Beats: X9 level chain + X9 N2 on the kept beats) and SHIP T = PA (W1Port.tPA: B3's BASELINE_FIX restored beats +
     *  X9 N3 T height). Tile, headline, table, trend, PDF and stored meta then carry these values with Result.qtMethod / tMethod = W1Port.METHOD_TAG.
     *  W1/decision.txt (T1 / T4 CONFIRMED on TEST); per-reading Java = w1lib.py: QT 113/113 bit-exact, T 113/113 within 2e-11 uV (X7c/verify.csv).
     *  W1_T needs BASELINE_FIX (else T stays the 0.108.2 table T, tag 0108). Off = 0.108.2 / B3 path unchanged. */
    public static final boolean W1_QT = true, W1_T = true;      // 0.109.0 (X7b-3): static final like the B3 switches
    /** 0.109.0 (X7b-3, main): the table's qtOk ('QT reliable') = the 0.108.2 table bootstrap gate AND PC's own bootstrap gate (never reliable where either is unstable);
     *  false = PC's gate alone (X7c). */
    public static final boolean QT_GATE_BOTH = true;
    /** X8 P3: R, Q and S heights from the 0.5-150 Hz beat (strap roll-off undone) against the PR baseline; false = from the 40 Hz table beat.
     *  OFF in 0.109.0 until W1. Measured: skin sims R median error -13.9 -> +0.9 uV; his heart R +55 uV, R precision x1.42. */
    public static final boolean RQS_WIDE = true;      // 0.116.0 (audit item 3): ON. Held pulls: table R +3.6..+6.0 % wrist, +11..+13 % ankle (B l7, l7b); averaged-beat noise 2-9 uV, so the wide peak bias is <= 9 uV
    /** 0.116.0 (audit item 3, N6): Result.rMethod values, stored with every reading (report meta ecg-rm) so the R trend never joins the two. */
    public static final String R_METHOD_WIDE = "wide", R_METHOD_40 = "40Hz";
    /** Zero-phase high-pass ahead of the run-level undo (X3 M1b; 0.67 Hz kept a step after T on the real beats, 0.30 Hz did not). */
    public static final double CHAIN_HP_HZ = 0.30;
    /** PR knot of each detected beat: placed at R - KNOT_POS samples, value = median of R - KNOT_A .. R - KNOT_B samples (R-110..R-76 ms). */
    static final int KNOT_POS = 46, KNOT_A = 55, KNOT_B = 37;

    /** The restored copy of a window (BASELINE_FIX), keyed by the identity of the as-recorded window that windows() returned, so the callers pass one list as before.
     *  Weak keys: an entry goes when the window list is dropped. fc = the corner the copy was restored with (used only if it still equals STRAP_HP_FC_HZ). */
    private static final class Rest { final double fc; final double[] w; Rest(double fc, double[] w) { this.fc = fc; this.w = w; } }
    private static final Map<double[], Rest> RESTORED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<double[], Rest> RESTORED_WIDE = Collections.synchronizedMap(new WeakHashMap<>());

    public enum Status { OK, TOO_FEW_BEATS, NO_CLEAR_T_WAVE, UNCERTAIN, RATE_OUT_OF_RANGE, FAILED }

    public static final class Result {
        public Status status = Status.FAILED;
        public String reason = "";
        public int beatsUsed, beatsOffered;
        public double rrS = Double.NaN;
        public double qtMs = Double.NaN, ciLoMs = Double.NaN, ciHiMs = Double.NaN, qtcFMs = Double.NaN;
        public double qtAsRecordedMs = Double.NaN;   // same beat and T-end method, strap high-pass NOT undone
        /** 0.109.0 (X7b-4): why the signal-quality gate withholds this QT (EcgR16Analyzer.sqiQtGate), or null. */
        public String sqiVeto;
        /** Scenario table: one row per strap high-pass model, {cornerHz, qtMs, qtcFMs, |T| uV, ST uV, R uV}; NaN where the beat has no measurable T wave under that model. Null if not computed. */
        public double[][] scen;
        /** The corner the headline numbers of this result used (STRAP_HP_FC_HZ at the time). */
        public double headlineFcHz = 0;
        public double qrsOnsetMs = Double.NaN, tApexMs = Double.NaN, tEndMs = Double.NaN;
        public double tAmpUv = Double.NaN, rAmpUv = Double.NaN, noiseUv = Double.NaN;
        /** QRS shape of the averaged beat (research; QRS duration is logged only, never shown). */
        public double qrsOffMs = Double.NaN, qrsDurMs = Double.NaN, rHalfWidthMs = Double.NaN, qsSpanMs = Double.NaN,
                qDepthUv = Double.NaN, sDepthUv = Double.NaN;
        public double stUv = Double.NaN, stSdUv = Double.NaN;
        /** Every wave and segment of the averaged beat (EcgSegments). Null if not computed. */
        public EcgSegments.Result seg;
        public int validBootstraps;
        /** Averaged beat in uV, PRE samples before R (for drawing). Null if not computed. */
        public double[] avg;
        /** The same beats averaged with a 0.5-150 Hz band (fine detail of the QRS). Null if not computed. */
        public double[] avgWide;
        /** 0.109.0 (X3 M5): the fine-detail card's R height and S dip against the PR baseline of the measured beat (median of QRS onset -40..-10 ms),
         *  standard band (the table beat, 40 Hz) and detail band (0.5-150 Hz). NaN if not computed. Replaces peak minus median(R-200..R-120 ms), which sat on the P wave. */
        public double detailRStdUv = Double.NaN, detailSStdUv = Double.NaN, detailRWideUv = Double.NaN, detailSWideUv = Double.NaN;
        /** 0.109.0: which steps this result used (for the log and the report footnote). */
        public boolean usedBaselineFix, usedHeadlineTable, usedRqsWide;
        /** 0.109.0 (W1 via X7c): method of the QT / T shown (W1Port.METHOD_TAG or W1Port.METHOD_TAG_0108); store it with every stored QT / T so the trend can mark the step. */
        public String qtMethod = W1Port.METHOD_TAG_0108, tMethod = W1Port.METHOD_TAG_0108;
        /** 0.116.0 (audit item 3, N6): the band the table R / Q / S (and the tile R) came from: R_METHOD_WIDE (0.5-150 Hz beat, RQS_WIDE) or R_METHOD_40 (the 40 Hz table beat).
         *  Stored with every reading like qtMethod (EcgReport meta ecg-rm) so the R trend marks the step. */
        public String rMethod = R_METHOD_40;
        /** 0.116.0: the table R of the 40 Hz beat when RQS_WIDE replaced it (the scenario rows are all 40 Hz beats, so their R column keeps this one). NaN otherwise. */
        public double rTable40Uv = Double.NaN;
        /** The W1 values as computed (signed T), NaN if not computed; for logs and checks. */
        public double w1QtMs = Double.NaN, w1TUv = Double.NaN;

        public double halfWidthMs() { return (ciHiMs - ciLoMs) / 2.0; }

        @Override public String toString() {
            return String.format(Locale.US,
                    "%s%s beats=%d/%d rr=%.3f qt=%.0f ci=%.0f-%.0f qtcF=%.0f qrsOnset=%.0f tApex=%.0f tEnd=%.0f " +
                            "tAmpUv=%.0f rAmpUv=%.0f noiseUv=%.1f stUv=%.0f stSdUv=%.1f boot=%d " +
                            "qrsDur=%.0f rHalfW=%.1f qsSpan=%.0f qDepth=%.0f sDepth=%.0f",
                    status, reason.isEmpty() ? "" : "(" + reason + ")", beatsUsed, beatsOffered, rrS, qtMs,
                    ciLoMs, ciHiMs, qtcFMs, qrsOnsetMs, tApexMs, tEndMs, tAmpUv, rAmpUv, noiseUv, stUv, stSdUv,
                    validBootstraps, qrsDurMs, rHalfWidthMs, qsSpanMs, qDepthUv, sDepthUv);
        }
    }

    // ---------------------------------------------------------------- cleaning and windows

    /** Zero-phase 0.67-40 Hz Butterworth band-pass (2nd order each side) plus 50 Hz notch. Input and output in uV. */
    public static double[] clean(double[] uv) {
        double[] y = uv;
        double[][] hp = EcgR16Analyzer.coeffs(false, 0.67);
        double[][] lp = EcgR16Analyzer.coeffs(true, 40.0);
        y = zeroPhase(y, hp[0], hp[1]);
        y = zeroPhase(y, lp[0], lp[1]);
        double[][] nt = notch(50.0, 30.0);
        return zeroPhase(y, nt[0], nt[1]);
    }

    /** Zero-phase 0.5-150 Hz plus 50 Hz notch: the "detail" band. Used only for the averaged beat, never for rhythm. */
    public static double[] cleanWide(double[] uv) {
        double[][] hp = EcgR16Analyzer.coeffs(false, 0.5);
        double[][] lp = EcgR16Analyzer.coeffs(true, 150.0);
        double[] y = zeroPhase(uv, hp[0], hp[1]);
        y = zeroPhase(y, lp[0], lp[1]);
        double[][] nt = notch(50.0, 30.0);
        y = zeroPhase(y, nt[0], nt[1]);
        return HF_COMP ? hfCompensate(y) : y;
    }

    private static double[] hfKernel;

    /** Symmetric (zero-phase) FIR that undoes exp(-(f/213)^2) up to 100 Hz: 129 taps, Hann window, unity gain at 0 Hz. */
    static synchronized double[] hfKernel() {
        if (hfKernel != null) return hfKernel;
        final int M = 1024, N = 64;
        double[] h = new double[2 * N + 1];
        double sum = 0;
        for (int n = -N; n <= N; n++) {
            double acc = 0;
            for (int k = 0; k < M; k++) {
                double f = (k <= M / 2 ? k : M - k) * (double) FS / M;
                double g = Math.exp(Math.pow(Math.min(f, HF_COMP_MAX_HZ) / HF_COMP_S_HZ, 2));
                acc += g * Math.cos(2 * Math.PI * k * n / M);
            }
            double w = 0.5 + 0.5 * Math.cos(Math.PI * n / (N + 1));
            h[n + N] = acc / M * w;
            sum += h[n + N];
        }
        for (int i = 0; i < h.length; i++) h[i] /= sum;
        hfKernel = h;
        return h;
    }

    /** Zero-phase high-band compensation (see HF_COMP). Edges are zero-padded; callers skip the first and last seconds anyway. */
    static double[] hfCompensate(double[] y) {
        double[] h = hfKernel();
        int N = (h.length - 1) / 2, n = y.length;
        double[] o = new double[n];
        for (int i = 0; i < n; i++) {
            double a = 0;
            int j0 = Math.max(-N, -i), j1 = Math.min(N, n - 1 - i);
            for (int j = j0; j <= j1; j++) a += h[j + N] * y[i + j];
            o[i] = a;
        }
        return o;
    }

    static double[][] notch(double f0, double q) {
        double w = 2 * Math.PI * f0 / FS, c = Math.cos(w), al = Math.sin(w) / (2 * q);
        double a0 = 1 + al;
        return new double[][]{{1 / a0, -2 * c / a0, 1 / a0}, {1, -2 * c / a0, (1 - al) / a0}};
    }

    static double[] zeroPhase(double[] x, double[] b, double[] a) {
        double[] y = EcgR16Analyzer.biquad(x, b, a);
        return EcgR16Analyzer.reverse(EcgR16Analyzer.biquad(EcgR16Analyzer.reverse(y), b, a));
    }

    /** 0.109.0 (X3 M1b): clean() with the high-pass at CHAIN_HP_HZ (wide = false: 40 Hz low-pass; wide = true: 150 Hz low-pass and the strap roll-off undone). */
    static double[] cleanChain(double[] uv, boolean wide) {
        double[][] hp = EcgR16Analyzer.coeffs(false, CHAIN_HP_HZ);
        double[][] lp = EcgR16Analyzer.coeffs(true, wide ? 150.0 : 40.0);
        double[] y = zeroPhase(uv, hp[0], hp[1]);
        y = zeroPhase(y, lp[0], lp[1]);
        double[][] nt = notch(50.0, 30.0);
        y = zeroPhase(y, nt[0], nt[1]);
        return wide && HF_COMP ? hfCompensate(y) : y;
    }

    /** 0.109.0 (X3 M1b): undoes a first-order high-pass of corner fc once over a whole run: u[i] = u[i-1] + z[i]/a - z[i-1], a = RC / (RC + dt). The integration
     *  leaves a slow drift, which the PR-knot line removes. */
    static double[] undoRun(double[] z, double fc) {
        double rc = 1.0 / (2 * Math.PI * fc), a = rc / (rc + 1.0 / FS);
        double[] u = new double[z.length];
        if (z.length == 0) return u;
        u[0] = z[0];
        for (int i = 1; i < z.length; i++) u[i] = u[i - 1] + z[i] / a - z[i - 1];
        return u;
    }

    /** PR-knot line of a run: knot k at kp[k] with value kv[k]; linear between knots, flat outside. Fills out[0..len) for run samples from..from+len-1. */
    static void knotLine(double[] kp, double[] kv, int from, double[] out) {
        int k = Arrays.binarySearch(kp, from);
        int seg = k >= 0 ? k : -k - 2;                       // last knot at or before 'from'
        for (int j = 0; j < out.length; j++) {
            double x = from + j;
            while (seg + 1 < kp.length && kp[seg + 1] <= x) seg++;
            if (seg < 0) out[j] = kv[0];
            else if (seg >= kp.length - 1) out[j] = kv[kp.length - 1];
            else out[j] = kv[seg] + (kv[seg + 1] - kv[seg]) * (x - kp[seg]) / (kp[seg + 1] - kp[seg]);
        }
    }

    /** Knot positions and values of one restored run at every detected beat (bad ones too: their PR level is still the baseline). Null with no usable beat. */
    static double[][] knots(double[] u, List<Integer> pk) {
        List<double[]> k = new ArrayList<>();
        double last = Double.NEGATIVE_INFINITY;
        for (int p : pk) {
            if (p - KNOT_A < 0 || p - KNOT_B > u.length || p - KNOT_POS <= last) continue;
            k.add(new double[]{p - KNOT_POS, median(u, p - KNOT_A, p - KNOT_B)});
            last = p - KNOT_POS;
        }
        if (k.isEmpty()) return null;
        double[] kp = new double[k.size()], kv = new double[k.size()];
        for (int i = 0; i < kp.length; i++) { kp[i] = k.get(i)[0]; kv[i] = k.get(i)[1]; }
        return new double[][]{kp, kv};
    }

    /**
     * Cuts beat windows out of one run. uv = the run in microvolts (counts x uV/count), pk = R-peak
     * sample indices in that run, bad = peaks that failed the shape check, inv = run polarity is inverted.
     */
    public static List<double[]> windows(double[] uv, List<Integer> pk, Set<Integer> bad, boolean inv) {
        return windows(uv, pk, bad, inv, null);
    }

    /** As above; rrOut (if given) receives, for each kept window, the gap since the previous R peak in seconds (NaN if none). */
    public static List<double[]> windows(double[] uv, List<Integer> pk, Set<Integer> bad, boolean inv, List<Double> rrOut) {
        return windows(uv, pk, bad, inv, rrOut, null);
    }

    /** As above; wideOut (if given) receives, for each kept window, the same beat filtered 0.5-150 Hz. */
    public static List<double[]> windows(double[] uv, List<Integer> pk, Set<Integer> bad, boolean inv, List<Double> rrOut,
                                         List<double[]> wideOut) {
        List<double[]> out = new ArrayList<>();
        if (uv.length < EDGE_START + EDGE_END + PRE + POST) return out;
        double[] z = clean(uv);
        double[] zw = wideOut == null ? null : cleanWide(uv);
        double sign = inv ? -1.0 : 1.0;
        // 0.109.0 (X3 M1b): the restored run (strap pole undone once, PR-knot line removed), kept beside each as-recorded window
        final double fc = STRAP_HP_FC_HZ;
        double[] u = null, uw = null, kp = null, kv = null, kvw = null;
        if (BASELINE_FIX && fc > 0) {
            try {
                u = undoRun(cleanChain(uv, false), fc);
                double[][] k = knots(u, pk);
                if (k == null) u = null; else { kp = k[0]; kv = k[1]; }
                if (u != null && zw != null) {
                    uw = undoRun(cleanChain(uv, true), fc);
                    kvw = new double[kp.length];
                    for (int i = 0; i < kp.length; i++) { int p = (int) kp[i] + KNOT_POS; kvw[i] = median(uw, p - KNOT_A, p - KNOT_B); }
                }
            } catch (RuntimeException e) { u = null; uw = null; }
        }
        // 0.109.0 (X3 M4): the run's median gap, for leaving out windows whose next beat is premature
        double medGap = Double.NaN;
        if (SKIP_PREMATURE && pk.size() >= 3) {
            double[] g = new double[pk.size() - 1];
            for (int i = 1; i < pk.size(); i++) g[i - 1] = pk.get(i) - pk.get(i - 1);
            Arrays.sort(g);
            medGap = g.length % 2 == 1 ? g[g.length / 2] : (g[g.length / 2 - 1] + g[g.length / 2]) / 2.0;
        }
        double[] line = new double[PRE + POST];
        for (int i = 0; i < pk.size(); i++) {
            int p = pk.get(i);
            if (bad != null && bad.contains(p)) continue;
            if (p < EDGE_START || p > z.length - EDGE_END || p - PRE < 0 || p + POST > z.length) continue;
            if (medGap > 0 && i + 1 < pk.size() && pk.get(i + 1) - p < PREMATURE_NEXT * medGap) continue;
            double[] w = new double[PRE + POST];
            for (int j = 0; j < w.length; j++) w[j] = sign * z[p - PRE + j];
            out.add(w);
            double[] ww = null;
            if (zw != null) {
                ww = new double[PRE + POST];
                for (int j = 0; j < ww.length; j++) ww[j] = sign * zw[p - PRE + j];
                wideOut.add(ww);
            }
            if (u != null) {
                knotLine(kp, kv, p - PRE, line);
                double[] wr = new double[PRE + POST];
                for (int j = 0; j < wr.length; j++) wr[j] = sign * (u[p - PRE + j] - line[j]);
                RESTORED.put(w, new Rest(fc, wr));
                if (uw != null && ww != null) {
                    knotLine(kp, kvw, p - PRE, line);
                    double[] wwr = new double[PRE + POST];
                    for (int j = 0; j < wwr.length; j++) wwr[j] = sign * (uw[p - PRE + j] - line[j]);
                    RESTORED_WIDE.put(ww, new Rest(fc, wwr));
                }
            }
            if (rrOut != null) rrOut.add(i > 0 ? (p - pk.get(i - 1)) / (double) FS : Double.NaN);
        }
        return out;
    }

    // ---------------------------------------------------------------- QT per heart-rate band

    /** One slice of the recording measured on its own, so a changing heart rate does not smear the T wave. */
    public static final class Band {
        public double rrS, hr;
        public Result res;
    }

    public static final double BAND_MIN_SPREAD = 1.20;   // slowest/fastest typical gap must differ by at least this much

    /**
     * Splits the beat windows by the gap before each beat into 2 or 3 equal groups and measures each group separately.
     * Returns an empty list when the heart rate barely changed (one average is then right) or there are too few beats.
     */
    public static List<Band> bands(List<double[]> wins, List<Double> rrs) {
        List<Band> out = new ArrayList<>();
        if (wins == null || rrs == null || wins.size() != rrs.size()) return out;
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < wins.size(); i++) {
            double v = rrs.get(i);
            if (!Double.isNaN(v) && v > 0.35 && v < 1.8) idx.add(i);
        }
        int n = idx.size();
        if (n < 2 * MIN_BEATS) return out;
        final List<Double> fr = rrs;
        java.util.Collections.sort(idx, (a, b) -> Double.compare(fr.get(a), fr.get(b)));
        double p10 = rrs.get(idx.get((int) (0.10 * (n - 1)))), p90 = rrs.get(idx.get((int) (0.90 * (n - 1))));
        if (p90 / p10 < BAND_MIN_SPREAD) return out;
        int nb = n >= 3 * MIN_BEATS + 30 ? 3 : 2;
        for (int g = 0; g < nb; g++) {
            int a = g * n / nb, b = (g + 1) * n / nb;
            List<double[]> gw = new ArrayList<>();
            double[] gr = new double[b - a];
            for (int k = a; k < b; k++) {
                gw.add(wins.get(idx.get(k)));
                gr[k - a] = rrs.get(idx.get(k));
            }
            java.util.Arrays.sort(gr);
            double med = gr[gr.length / 2];
            Band bd = new Band();
            bd.rrS = med;
            bd.hr = 60.0 / med;
            bd.res = analyse(gw, med, null, null, false);      // 0.109.0 (X7b-3, main): bands keep QT and T on 0.108.2 (W1 never tested bands); their tags stay "0108"
            out.add(bd);
        }
        return out;
    }

    // ---------------------------------------------------------------- analysis

    public static Result analyse(List<double[]> wins, double rrMedianS) {
        return analyse(wins, rrMedianS, null);
    }

    /** wide (optional) holds the same beats filtered 0.5-150 Hz, in the same order as wins. */
    public static Result analyse(List<double[]> wins, double rrMedianS, List<double[]> wide) {
        return analyse(wins, rrMedianS, wide, null);
    }

    /** 0.109.0 (W1 via X7c): w1 = the W1Beats collector filled beside EcgIntervals.windows for the same runs (same windows, same order), or null (QT stays 0.108.2 / B3). */
    public static Result analyse(List<double[]> wins, double rrMedianS, List<double[]> wide, W1Beats w1) { return analyse(wins, rrMedianS, wide, w1, true); }

    /** allowW1 false = no W1 T or QT at all (heart-rate bands). */
    static Result analyse(List<double[]> wins, double rrMedianS, List<double[]> wide, W1Beats w1, boolean allowW1) {
        Result r = new Result();
        r.beatsOffered = wins == null ? 0 : wins.size();
        r.rrS = rrMedianS;
        if (r.beatsOffered < 10) {
            r.status = Status.TOO_FEW_BEATS;
            r.reason = r.beatsOffered + " usable beats, need " + MIN_BEATS;
            return r;
        }
        int len = PRE + POST;
        // median beat as the shape reference
        double[] tmpl = new double[len];
        double[] col = new double[wins.size()];
        for (int j = 0; j < len; j++) {
            for (int g = 0; g < col.length; g++) col[g] = wins.get(g)[j];
            double[] s = col.clone();
            Arrays.sort(s);
            int m = s.length / 2;
            tmpl[j] = s.length % 2 == 1 ? s[m] : (s[m - 1] + s[m]) / 2.0;
        }
        List<double[]> kept = new ArrayList<>();
        List<double[]> keptWide = new ArrayList<>();
        boolean haveWide = wide != null && wide.size() == wins.size();
        boolean[] keepMask = new boolean[wins.size()];      // 0.109.0 (W1 via X7c): which windows the gate kept, for W1Beats
        for (int wi = 0; wi < wins.size(); wi++) {
            double[] w = wins.get(wi);
            if (corr(w, tmpl, PRE - 50, PRE + 225) >= SHAPE_GATE) {
                keepMask[wi] = true;
                kept.add(w);
                if (haveWide) keptWide.add(wide.get(wi));
            }
        }
        r.beatsUsed = kept.size();
        if (kept.size() < 10) {
            r.status = Status.TOO_FEW_BEATS;
            r.reason = kept.size() + " beats matched the typical shape, need " + MIN_BEATS;
            return r;
        }
        // was: double[] avg = mean(kept, null);      // 0.155.0 WEIGHTBEAT (was)
        double[] avg = WeightBeat.of(kept, PRE, rrMedianS * 1000.0);      // 0.155.0 WEIGHTBEAT
        r.avg = avg;
        // was: if (haveWide && keptWide.size() == kept.size()) r.avgWide = mean(keptWide, null);      // 0.155.0 WEIGHTBEAT (was)
        if (haveWide && keptWide.size() == kept.size()) r.avgWide = WeightBeat.of(keptWide, PRE, rrMedianS * 1000.0);      // 0.155.0 WEIGHTBEAT

        // noise of the averaged beat from an odd/even split: sd(a1 - a2) = 2 x sd of the full average
        double[] a1 = new double[len], a2 = new double[len];
        int n1 = 0, n2 = 0;
        for (int g = 0; g < kept.size(); g++) {
            double[] w = kept.get(g);
            if (g % 2 == 0) { for (int j = 0; j < len; j++) a1[j] += w[j]; n1++; }
            else { for (int j = 0; j < len; j++) a2[j] += w[j]; n2++; }
        }
        double[] diff = new double[len];
        for (int j = 0; j < len; j++) diff[j] = a1[j] / n1 - a2[j] / n2;
        // was: r.noiseUv = sd(diff) / 2.0;      // 0.155.0 WEIGHTBEAT (was)
        r.noiseUv = WeightBeat.noise(kept, PRE, rrMedianS * 1000.0);      // 0.155.0 WEIGHTBEAT
        // 0.102.0: the segment table undoes the same strap high-pass as the headline (STRAP_HP_FC_HZ; 0 = as recorded), so QT, PR, ST and the T amplitude are not biased by it (decode log 497, 555.5)
        // 0.109.0 (B3): with BASELINE_FIX the undo is done once on the continuous run (windows()); FIX_* choose per measure which beat the table takes
        final double fcH = STRAP_HP_FC_HZ;
        List<double[]> rest = fcH > 0 && BASELINE_FIX ? restoredOf(RESTORED, kept, fcH) : null;
        List<double[]> restWide = rest != null && haveWide && keptWide.size() == kept.size() ? restoredOf(RESTORED_WIDE, keptWide, fcH) : null;
        boolean allNew = FIX_QT && FIX_T && FIX_ST && FIX_PQRS;
        List<double[]> oldBeats = kept;
        if (fcH > 0 && (rest == null || !allNew)) { oldBeats = new ArrayList<>(kept.size()); for (double[] w : kept) oldBeats.add(undoHighPass(w, fcH)); }
        EcgSegments.Result segOld = null, segNew = null;
        if (rest == null || !allNew) {
            try { segOld = EcgSegments.measure(oldBeats, rrMedianS, r.noiseUv, PRE); } catch (Throwable t) { segOld = null; }
        }
        if (rest != null) {
            // was: try { segNew = EcgSegments.measure(rest, rrMedianS, r.noiseUv, PRE); } catch (Throwable t) { segNew = null; }      // 0.155.0 WEIGHTBEAT (was)
            try { segNew = EcgSegments.measure(rest, rrMedianS, r.noiseUv, PRE, EcgSegments.STEP1_WINDOWS, segOld == null || !segOld.valid || FIX_QT || FIX_ST || FIX_PQRS); } catch (Throwable t) { segNew = null; }      // 0.155.0 WEIGHTBEAT
        }
        r.seg = mergeSeg(segOld, segNew);
        r.usedBaselineFix = segNew != null && segNew.valid && r.seg != null && (FIX_QT || FIX_T || FIX_ST || FIX_PQRS || segOld == null || !segOld.valid);
        List<double[]> qtBeats = segNew != null && segNew.valid && (FIX_QT || segOld == null || !segOld.valid) ? rest : oldBeats;
        try { rqsAndDetail(r, restWide != null ? restWide : (haveWide && keptWide.size() == kept.size() ? undoAll(keptWide, fcH) : null)); } catch (Throwable t) { /* detail values stay NaN */ }

        double[] m0 = measure(avg, rrMedianS, 0, TEND_METHOD);
        if (m0 != null) r.qtAsRecordedMs = m0[3];
        r.headlineFcHz = fcH;
        double[] qts = new double[BOOTSTRAPS];
        double[] sts = new double[BOOTSTRAPS];
        int nv = 0, ns = 0;
        if (HEADLINE_TABLE) {
            // 0.109.0 (X3 M3): one delineator. The tile is the table's QRS onset, T end, QT, T amplitude and ST60, and its 95% range comes from the same
            // bootstrap of the same beats (EcgSegments.fid). EcgIntervals.measure read 17 ms below the table on his heart (70 of 76 readings > 10 ms apart).
            EcgSegments.Result s = r.seg;
            if (s == null || !s.valid || Double.isNaN(s.qtMs) || Double.isNaN(s.tAmpUv)) {
                r.status = Status.FAILED;
                r.reason = "could not find the T wave";
                return r;
            }
            r.usedHeadlineTable = true;
            r.qrsOnsetMs = s.qrsOnMs; r.tApexMs = s.tPeakMs; r.tEndMs = s.tEndMs; r.qtMs = s.qtMs;
            r.qrsOffMs = s.qrsOffMs; r.qrsDurMs = s.qrsMs;
            r.qDepthUv = Math.max(0, -s.qUv); r.sDepthUv = Math.max(0, -s.sUv);
            final boolean made = s == segOld && qtBeats == oldBeats && s.bootQt != null;      // the table made these very resamples (same beats, same draw)      // 0.155.0 WEIGHTBEAT
            final WeightBeat wbQ = new WeightBeat(qtBeats, PRE, rrMedianS * 1000.0); final WeightBeat.Work wkQ = made ? null : wbQ.work(qtBeats.size());      // 0.155.0 WEIGHTBEAT
            // was: double[] mr = measure(mean(qtBeats, null), rrMedianS, 0, TEND_METHOD);      // 0.155.0 WEIGHTBEAT (was)
            double[] mr = measure(wbQ.mean(), rrMedianS, 0, TEND_METHOD);      // 0.155.0 WEIGHTBEAT
            if (mr != null) { r.rHalfWidthMs = mr[10]; r.qsSpanMs = mr[11]; }
            r.rAmpUv = s.rUv; r.tAmpUv = Math.abs(s.tAmpUv); r.stUv = s.st60Uv;
            r.qtcFMs = r.qtMs / Math.cbrt(rrMedianS);
            Random rng = new Random(12345L);
            int[] pick = new int[qtBeats.size()];
            double rrMs = rrMedianS * 1000.0;
            // was: for (int b = 0; b < BOOTSTRAPS; b++) {      // 0.155.0 WEIGHTBEAT (was)
            if (made) { for (double v : s.bootQt) if (v > 150 && v < 600) qts[nv++] = v; for (double v : s.bootSt) if (!Double.isNaN(v)) sts[ns++] = v; } s.bootQt = s.bootSt = null;      // 0.155.0 WEIGHTBEAT
            for (int b = made ? BOOTSTRAPS : 0; b < BOOTSTRAPS; b++) {      // 0.155.0 WEIGHTBEAT
                for (int i = 0; i < pick.length; i++) pick[i] = rng.nextInt(qtBeats.size());
                EcgSegments.Fid g;
                // was: try { g = EcgSegments.fid(mean(qtBeats, pick), s.rIdx, rrMs); } catch (RuntimeException e) { g = null; }      // 0.155.0 WEIGHTBEAT (was)
                try { g = EcgSegments.fid2(mean(qtBeats, pick), wbQ.mean(pick, wkQ), s.rIdx, rrMs, EcgSegments.STEP1_WINDOWS); } catch (RuntimeException e) { g = null; }      // 0.155.0 WEIGHTBEAT
                if (g == null) continue;
                if (g.hasT && g.qt > 150 && g.qt < 600) qts[nv++] = g.qt;
                if (!Double.isNaN(g.st60)) sts[ns++] = g.st60;
            }
            try { r.scen = scenariosTable(r, avg, rrMedianS); } catch (Throwable t) { r.scen = null; }
        } else {
            double[] m = measure(avg, rrMedianS);
            if (m == null) {
                r.status = Status.FAILED;
                r.reason = "could not find the T wave";
                return r;
            }
            fill(r, m);
            try {
                double[] fcs = scenarioFcs();
                r.scen = new double[fcs.length][];
                for (int si = 0; si < fcs.length; si++) {
                    double[] ms = measure(avg, rrMedianS, fcs[si], TEND_METHOD);
                    boolean okQt = ms != null && ms[3] > 150 && ms[3] < 600;
                    r.scen[si] = ms == null ? new double[]{fcs[si], Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN}
                            : new double[]{fcs[si], okQt ? ms[3] : Double.NaN, okQt ? ms[3] / Math.cbrt(rrMedianS) : Double.NaN, Math.abs(ms[7]), ms[9], ms[8]};
                }
            } catch (Throwable t) { r.scen = null; }
            r.rAmpUv = m[8];
            r.tAmpUv = Math.abs(m[7]);
            r.stUv = m[9];
            r.qtcFMs = r.qtMs / Math.cbrt(rrMedianS);
            if (r.usedRqsWide && r.seg != null) r.rAmpUv = r.seg.rUv;
            // bootstrap
            Random rng = new Random(12345L);
            int[] pick = new int[kept.size()];
            for (int b = 0; b < BOOTSTRAPS; b++) {
                for (int i = 0; i < pick.length; i++) pick[i] = rng.nextInt(kept.size());
                double[] ba = mean(kept, pick);
                double[] mb = measure(ba, rrMedianS);
                if (mb != null) {
                    if (mb[3] > 150 && mb[3] < 600) qts[nv++] = mb[3];
                    sts[ns++] = mb[9];
                }
            }
        }
        r.validBootstraps = nv;
        if (nv >= 20) {
            double[] q = Arrays.copyOf(qts, nv);
            Arrays.sort(q);
            r.ciLoMs = q[(int) Math.floor(0.025 * (nv - 1))];
            r.ciHiMs = q[(int) Math.ceil(0.975 * (nv - 1))];
        }
        if (ns >= 20) r.stSdUv = sd(Arrays.copyOf(sts, ns));

        // 0.109.0 (W1 via X7c): SHIP T = PA, then SHIP QT = PC, into the tile / headline fields AND the table (r.seg), so every reader shows one QT and one T.
        // P, QRS, PR, ST60, R stay as they are (0.108.2 table; HEADLINE_TABLE copies them to the tile). qtAsRecordedMs stays 0.108.2 (between-reading spread).
        if (W1_T && allowW1) {
            W1Port.Fid pa = W1Port.tPA(fcH > 0 && BASELINE_FIX ? rest : null, kept, rrMedianS);
            r.w1TUv = pa.tUv;
            if (!Double.isNaN(pa.tUv)) {
                r.tAmpUv = Math.abs(pa.tUv); r.tMethod = W1Port.METHOD_TAG;
                EcgSegments.Result s = r.seg;
                if (s != null && s.valid) {
                    s.tAmpUv = pa.tUv; s.tToNoise = s.noiseUv > 0 ? Math.abs(pa.tUv) / s.noiseUv : Double.NaN;
                    s.tOverR = s.rUv != 0 ? s.tAmpUv / s.rUv : Double.NaN;
                }
            }
        }
        if (W1_QT && allowW1 && w1 != null) {
            W1Beats.Qt pc = w1.measureKept(keepMask, rrMedianS, true);
            r.w1QtMs = pc.qtMs;
            if (Double.isNaN(pc.qtMs)) {
                r.status = Status.FAILED;
                r.reason = "could not find the T wave";
                r.qtMethod = W1Port.METHOD_TAG;
                return r;
            }
            r.qtMs = pc.qtMs; r.qrsOnsetMs = pc.qrsOnMs; r.tEndMs = pc.tEndMs; r.tApexMs = pc.tPeakMs; r.qtcFMs = pc.qtcFMs;
            r.ciLoMs = pc.ciLoMs; r.ciHiMs = pc.ciHiMs; nv = pc.validBootstraps; r.validBootstraps = nv;
            r.qtMethod = W1Port.METHOD_TAG;
            EcgSegments.Result s = r.seg;
            if (s != null && s.valid) {
                double rrMs = rrMedianS * 1000.0, hr = 60000.0 / rrMs;
                s.qtMs = pc.qtMs; s.tEndMs = pc.tEndMs; s.tPeakMs = pc.tPeakMs; s.qtHwMs = pc.hwMs;
                s.qtcFMs = pc.qtMs / Math.cbrt(rrMedianS); s.qtcFHwMs = pc.hwMs / Math.cbrt(rrMedianS); s.qtcBMs = pc.qtMs / Math.sqrt(rrMedianS);
                s.qtpMs = pc.tPeakMs - pc.qrsOnMs; s.tpeMs = pc.tEndMs - pc.tPeakMs; s.tpeOverQt = s.tpeMs / pc.qtMs; s.qtOverRr = pc.qtMs / rrMs;
                s.qtcFraminghamMs = pc.qtMs + 154.0 * (1.0 - rrMs / 1000.0); s.qtcHodgesMs = pc.qtMs + 1.75 * (hr - 60.0); s.qtcRautaharjuMs = pc.qtMs * (120.0 + hr) / 180.0;
                if (s.uPresent && !Double.isNaN(s.uPeakMs)) s.uAfterTEndMs = s.uPeakMs - pc.tEndMs;
                boolean pcOk = pc.validBootstraps >= 0.9 * EcgSegments.BOOTSTRAPS && pc.hwMs <= EcgSegments.MAX_HALF_WIDTH_MS && s.tToNoise >= EcgSegments.MIN_T_TO_NOISE;
                s.qtOk = QT_GATE_BOTH ? s.qtOk && pcOk : pcOk;      // 0.109.0 (X7b-3, main): both bootstrap gates
                s.qtWide = pc.validBootstraps >= 0.9 * EcgSegments.BOOTSTRAPS && pc.hwMs <= QT_WIDE_MS && s.tToNoise >= EcgSegments.MIN_T_TO_NOISE;      // 0.155.0 SEGFIX
            }
        }
        if (r.scen != null && (r.qtMethod.equals(W1Port.METHOD_TAG) || r.tMethod.equals(W1Port.METHOD_TAG))) {      // the headline corner's row is the headline itself
            for (double[] row : r.scen) {
                if (row == null || row.length < 4 || Math.abs(row[0] - r.headlineFcHz) > 1e-6) continue;
                boolean ok = r.qtMs > 150 && r.qtMs < 600;
                row[1] = ok ? r.qtMs : Double.NaN; row[2] = ok ? r.qtcFMs : Double.NaN; row[3] = r.tAmpUv;
            }
        }

        // gates, in the order a user should hear about them
        double hr = 60.0 / rrMedianS;
        if (hr < 40 || hr > 110) {
            r.status = Status.RATE_OUT_OF_RANGE;
            r.reason = String.format(Locale.US, "heart rate %.0f bpm is outside the 40-110 range this was checked on", hr);
        } else if (r.beatsUsed < MIN_BEATS) {
            r.status = Status.TOO_FEW_BEATS;
            r.reason = r.beatsUsed + " clean beats, need " + MIN_BEATS;
        } else if (r.tAmpUv < MIN_T_TO_NOISE * r.noiseUv || nv < 0.9 * BOOTSTRAPS) {
            r.status = Status.NO_CLEAR_T_WAVE;
            r.reason = "T wave not clear enough above the noise";
        } else if (Double.isNaN(r.ciLoMs) || r.halfWidthMs() > MAX_HALF_WIDTH_MS) {
            r.status = Status.UNCERTAIN;
            r.reason = String.format(Locale.US, "uncertainty too wide (+-%.0f ms)", r.halfWidthMs());
        } else {
            r.status = Status.OK;
        }
        return r;
    }

    // ---------------------------------------------------------------- 0.109.0 (B3) helpers

    /** The restored copies of these windows (BASELINE_FIX), or null unless every one has a copy made with corner fc. */
    /** 0.109.0 (X7b-2): drop the restored copies of these windows once the analyser is done with them (the weak keys would otherwise keep the last reading's copies,
     *  up to 2 x 4.6 kB per beat, in the map until its next use). Safe from any thread: only these keys are removed. */
    static void forget(List<double[]> ws) {
        if (ws == null) return;
        for (double[] w : ws) { RESTORED.remove(w); RESTORED_WIDE.remove(w); }
    }

    static List<double[]> restoredOf(Map<double[], Rest> map, List<double[]> ws, double fc) {
        List<double[]> out = new ArrayList<>(ws.size());
        for (double[] w : ws) {
            Rest e = map.get(w);
            if (e == null || e.w == null || e.w.length != w.length || Math.abs(e.fc - fc) > 1e-9) return null;
            out.add(e.w);
        }
        return out;
    }

    static List<double[]> undoAll(List<double[]> ws, double fc) {
        if (!(fc > 0)) return ws;
        List<double[]> out = new ArrayList<>(ws.size());
        for (double[] w : ws) out.add(undoHighPass(w, fc));
        return out;
    }

    /** The table from the 0.108.2 beat (o) with the measures switched on by FIX_* taken from the restored beat (n). Either may be null. */
    static EcgSegments.Result mergeSeg(EcgSegments.Result o, EcgSegments.Result n) {
        if (n == null || !n.valid) return o;
        if (o == null || !o.valid) return n;
        if (FIX_QT && FIX_T && FIX_ST && FIX_PQRS) return n;
        if (!FIX_QT && !FIX_T && !FIX_ST && !FIX_PQRS) return o;
        if (FIX_PQRS) {
            o.rUv = n.rUv; o.qUv = n.qUv; o.sUv = n.sUv; o.qrsOnMs = n.qrsOnMs; o.qrsOffMs = n.qrsOffMs; o.qrsMs = n.qrsMs; o.qrsHwMs = n.qrsHwMs; o.qrsOk = n.qrsOk;
            o.pPresent = n.pPresent; o.pAmpUv = n.pAmpUv; o.pOnMs = n.pOnMs; o.pPeakMs = n.pPeakMs; o.pOffMs = n.pOffMs;
            o.prMs = n.prMs; o.prHwMs = n.prHwMs; o.prSegMs = n.prSegMs; o.prOk = n.prOk;
            o.qrsAreaUvMs = n.qrsAreaUvMs; o.rPeakTimeMs = n.rPeakTimeMs; o.rsRatio = n.rsRatio;
            o.pBlocksTotal = n.pBlocksTotal; o.pBlocksFound = n.pBlocksFound; o.pBlockLagSdMs = n.pBlockLagSdMs; o.ppDiffMs = n.ppDiffMs;
        }
        if (FIX_QT) {
            o.tPeakMs = n.tPeakMs; o.tEndMs = n.tEndMs; o.qtMs = n.qtMs; o.qtHwMs = n.qtHwMs; o.qtcFMs = n.qtcFMs; o.qtcFHwMs = n.qtcFHwMs; o.qtcBMs = n.qtcBMs; o.qtOk = n.qtOk;
            o.qtpMs = n.qtpMs; o.tpeMs = n.tpeMs; o.tpeOverQt = n.tpeOverQt; o.qtOverRr = n.qtOverRr;
            o.qtcFraminghamMs = n.qtcFraminghamMs; o.qtcHodgesMs = n.qtcHodgesMs; o.qtcRautaharjuMs = n.qtcRautaharjuMs;
            o.uPresent = n.uPresent; o.uAmpUv = n.uAmpUv; o.uPeakMs = n.uPeakMs; o.uAfterTEndMs = n.uAfterTEndMs; o.uPromUv = n.uPromUv;
        }
        if (FIX_T) { o.tAmpUv = n.tAmpUv; o.tToNoise = n.tToNoise; }
        { o.tpLevelUv = n.tpLevelUv; o.tpFlatSdUv = n.tpFlatSdUv; o.tpStartMs = n.tpStartMs; o.tpEndMs = n.tpEndMs; o.st60TpUv = n.st60TpUv; o.st80TpUv = n.st80TpUv; }      // the TP level and ST against it: on the beat whose filter was undone over the whole reading, where they agree with the segment study (ST against TP 2 uV off; on the other chain 13)      // 0.155.0 SEGFIX
        if (FIX_ST) {
            o.stJUv = n.stJUv; o.st60Uv = n.st60Uv; o.st80Uv = n.st80Uv; o.stSlopeUvPerMs = n.stSlopeUvPerMs; o.st60SdUv = n.st60SdUv; o.stShape = n.stShape;
            o.stAreaUvMs = n.stAreaUvMs; o.tpLevelUv = n.tpLevelUv; o.tpFlatSdUv = n.tpFlatSdUv; o.tpStartMs = n.tpStartMs; o.tpEndMs = n.tpEndMs; o.tpDurMs = n.tpDurMs;
            o.st60TpUv = n.st60TpUv; o.st80TpUv = n.st80TpUv;
        }
        o.tOverR = o.rUv != 0 ? o.tAmpUv / o.rUv : Double.NaN;
        if (FIX_QT || FIX_T || FIX_ST) { o.avg = n.avg; o.rIdx = n.rIdx; }
        return o;
    }

    /** X8 P3 (RQS_WIDE): R, Q and S of the table from the 0.5-150 Hz beat; X3 M5: the detail card's heights against the PR baseline (median of QRS onset -40..-10 ms,
     *  the table's own anchor) instead of R-200..R-120 ms (the P wave). wideBeats = the same kept beats in the wide band (restored like the table beat), or null. */
    static void rqsAndDetail(Result r, List<double[]> wideBeats) {
        EcgSegments.Result s = r.seg;
        if (s == null || !s.valid || s.avg == null || Double.isNaN(s.qrsOnMs) || Double.isNaN(s.qrsOffMs)) return;
        double[] a = s.avg;
        int ri = s.rIdx, n = a.length;
        int on = ri + (int) Math.round(s.qrsOnMs / EcgSegments.DT), jp = ri + (int) Math.round(s.qrsOffMs / EcgSegments.DT);
        if (on - 20 < 0 || on - 5 <= on - 20 || ri + 40 >= n || jp >= n || jp < ri || on > ri) return;
        double base = median(a, on - 20, on - 5);
        r.detailRStdUv = a[ri] - base;
        r.detailSStdUv = base - minOf(a, ri + 3, ri + 40);
        if (wideBeats == null || wideBeats.isEmpty()) return;
        // was: double[] w = mean(wideBeats, null);      // 0.155.0 WEIGHTBEAT (was)
        double[] w = WeightBeat.of(wideBeats, PRE, s.rrMs);      // 0.155.0 WEIGHTBEAT
        if (w.length != n) return;
        double bw = median(w, on - 20, on - 5);
        double rw = maxOf(w, ri - 3, ri + 3) - bw;
        r.detailRWideUv = rw;
        r.detailSWideUv = bw - minOf(w, ri + 3, ri + 40);
        if (!RQS_WIDE) return;
        r.rTable40Uv = s.rUv;
        s.rUv = rw;
        s.qUv = minOf(w, on, ri) - bw;
        s.sUv = minOf(w, ri, jp) - bw;
        s.tOverR = s.rUv != 0 ? s.tAmpUv / s.rUv : Double.NaN;
        s.rsRatio = Math.abs(s.sUv) >= 10.0 ? s.rUv / Math.abs(s.sUv) : Double.NaN;
        r.usedRqsWide = true;
        r.rMethod = R_METHOD_WIDE;      // 0.116.0 (N6)
    }

    static double minOf(double[] a, int from, int to) {
        double v = Double.MAX_VALUE;
        for (int i = Math.max(0, from); i <= to && i < a.length; i++) v = Math.min(v, a[i]);
        return v;
    }

    static double maxOf(double[] a, int from, int to) {
        double v = -Double.MAX_VALUE;
        for (int i = Math.max(0, from); i <= to && i < a.length; i++) v = Math.max(v, a[i]);
        return v;
    }

    /** X3 M3: the scenario table with the table's delineator; the headline corner's row is the headline itself. Rows {cornerHz, qtMs, qtcFMs, |T| uV, ST60 uV, R uV}. */
    static double[][] scenariosTable(Result r, double[] avg, double rrS) {
        double[] fcs = scenarioFcs();
        double[][] out = new double[fcs.length][];
        for (int si = 0; si < fcs.length; si++) {
            double fc = fcs[si];
            if (Math.abs(fc - r.headlineFcHz) < 1e-6) {
                boolean ok = r.qtMs > 150 && r.qtMs < 600;
                out[si] = new double[]{fc, ok ? r.qtMs : Double.NaN, ok ? r.qtcFMs : Double.NaN, r.tAmpUv, r.stUv, r.usedRqsWide && !Double.isNaN(r.rTable40Uv) ? r.rTable40Uv : r.rAmpUv};      // 0.116.0: R of the 40 Hz beat like every other row
                continue;
            }
            double[] b = fc > 0 ? undoHighPass(avg, fc) : avg;
            int ri = PRE;
            for (int i = PRE - 12; i <= PRE + 12; i++) if (b[i] > b[ri]) ri = i;
            EcgSegments.Fid g = null;
            try { g = EcgSegments.fid(b, ri, rrS * 1000.0); } catch (RuntimeException e) { g = null; }
            if (g == null || !g.hasT) { out[si] = new double[]{fc, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN}; continue; }
            boolean ok = g.qt > 150 && g.qt < 600;
            out[si] = new double[]{fc, ok ? g.qt : Double.NaN, ok ? g.qt / Math.cbrt(rrS) : Double.NaN, Math.abs(g.tAmp), g.st60, g.r};
        }
        return out;
    }

    private static void fill(Result r, double[] m) {
        r.qrsOnsetMs = m[0];
        r.tApexMs = m[1];
        r.tEndMs = m[2];
        r.qtMs = m[3];
        r.qrsOffMs = m[4];
        r.qrsDurMs = m[4] - m[0];
        r.qDepthUv = m[5];
        r.sDepthUv = m[6];
        r.rHalfWidthMs = m[10];
        r.qsSpanMs = m[11];
    }

    /**
     * Measures one averaged beat. Returns {qrsOnsetMs, tApexMs, tEndMs, qtMs, qrsOffMs, qDepthUv, sDepthUv,
     * tAmpUv(signed), rAmpUv, stUv, rHalfWidthMs, qsSpanMs} with times relative to the R peak, or null if no T wave is found.
     */
    static double[] measure(double[] w, double rrS) {
        return measure(w, rrS, STRAP_HP_FC_HZ, TEND_METHOD);
    }

    /** Undoes a first-order high-pass of corner fc on one averaged beat: x[n] = x[n-1] + y[n]/a - y[n-1], then removes the
     *  straight-line drift between the two quiet ends of the window (the integration turns small offsets into a ramp). */
    static double[] undoHighPass(double[] y, double fc) {
        int n = y.length;
        double rc = 1.0 / (2 * Math.PI * fc), dt = 1.0 / FS, a = rc / (rc + dt);
        double[] x = new double[n];
        x[0] = 0;
        for (int i = 1; i < n; i++) x[i] = x[i - 1] + y[i] / a - y[i - 1];
        int e = (int) (0.08 * FS);
        double m0 = median(x, 0, e), m1 = median(x, n - e, n);
        double c0 = e / 2.0, c1 = n - e / 2.0;
        for (int i = 0; i < n; i++) x[i] -= m0 + (m1 - m0) * (i - c0) / (c1 - c0);
        return x;
    }

    /** T end by the chosen method; falls back to NaN when the method cannot decide. */
    static double tEnd(double[] w, int ta, double base, double tpol, int method) {
        int xmax = Math.min(w.length - 3, ta + (int) (0.30 * FS));
        if (method == 1) {
            double tot = 0;
            for (int i = ta; i <= xmax; i++) tot += Math.max(0, (w[i] - base) * tpol);
            if (tot <= 0) return Double.NaN;
            double acc = 0;
            for (int i = ta; i <= xmax; i++) {
                acc += Math.max(0, (w[i] - base) * tpol);
                if (acc >= AREA_FRAC * tot) return i;
            }
            return Double.NaN;
        }
        if (method == 2) {
            double amp = (w[ta] - base) * tpol;
            if (amp <= 0) return Double.NaN;
            for (int i = ta + 2; i <= xmax - 2; i++) {
                double sm = (w[i - 2] + w[i - 1] + w[i] + w[i + 1] + w[i + 2]) / 5.0;
                if ((sm - base) * tpol <= THR_FRAC * amp) return i;
            }
            return Double.NaN;
        }
        return Double.NaN;
    }

    static double[] measure(double[] w0, double rrS, double hpFc, int tendMethod) {
        double[] w = hpFc > 0 ? undoHighPass(w0, hpFc) : w0;
        int r = PRE;
        double[] d1 = new double[w.length];
        for (int i = 1; i < w.length - 1; i++) d1[i] = (w[i + 1] - w[i - 1]) / 2.0 * FS;
        d1[0] = d1[1];
        d1[w.length - 1] = d1[w.length - 2];

        // PR baseline (after P, before Q) and the isoelectric baseline from the ends of the window
        double pr = median(w, r - (int) (0.11 * FS), r - (int) (0.075 * FS));
        double base = medianTwo(w, 0, (int) (0.08 * FS), w.length - (int) (0.10 * FS), w.length);

        // QRS bounds from the slope envelope: walk out from the R peak until the smoothed |slope| stays under
        // max(12% of the steepest slope, 3x the baseline slope noise) for 12 ms. Unlike picking the Q dip, this does not
        // jump between two similar small dips when noise changes (it moved QT by 33 ms between gate settings).
        double[] env = new double[w.length];
        for (int i = 2; i < w.length - 2; i++) env[i] = (Math.abs(d1[i - 2]) + Math.abs(d1[i - 1]) + Math.abs(d1[i])
                + Math.abs(d1[i + 1]) + Math.abs(d1[i + 2])) / 5.0;
        double peakSlope = 0;
        for (int i = r - 30; i <= r + 30; i++) peakSlope = Math.max(peakSlope, env[i]);
        double[] ns = Arrays.copyOfRange(env, 5, 60);
        Arrays.sort(ns);
        double thr = Math.max(0.12 * peakSlope, 3.0 * ns[ns.length / 2]);
        int on = walkOut(env, r, -1, thr), off = walkOut(env, r, +1, thr);
        double q = on;

        // shape numbers of the R, Q and S waves
        int ir = r;
        for (int i = r - 6; i <= r + 6; i++) if (w[i] > w[ir]) ir = i;
        int qi = r - 40, si = r + 3;
        for (int i = r - 40; i <= r - 3; i++) if (w[i] < w[qi]) qi = i;
        for (int i = r + 3; i <= r + 40; i++) if (w[i] < w[si]) si = i;
        double rAmpPr = w[ir] - pr, halfLevel = pr + rAmpPr / 2.0;
        double left = ir, right = ir;
        for (int i = ir; i > ir - 40; i--) if (w[i - 1] <= halfLevel) { left = i - 1 + (halfLevel - w[i - 1]) / (w[i] - w[i - 1]); break; }
        for (int i = ir; i < ir + 40; i++) if (w[i + 1] <= halfLevel) { right = i + (w[i] - halfLevel) / (w[i] - w[i + 1]); break; }

        // T wave apex: largest deviation from baseline between R+120 ms and R+min(450 ms, 0.55 RR)
        int lo = r + (int) (0.12 * FS);
        int hi = r + (int) (Math.min(0.45, 0.55 * rrS) * FS);
        if (hi <= lo + 10 || hi >= w.length - 5) return null;
        int ta = lo;
        for (int i = lo; i < hi; i++) if (Math.abs(w[i] - base) > Math.abs(w[ta] - base)) ta = i;
        double tpol = Math.signum(w[ta] - base);
        // steepest descent after the apex (towards the baseline)
        int end = Math.min(w.length - 2, ta + (int) (0.25 * FS));
        int ts = ta;
        for (int i = ta; i < end; i++) if (d1[i] * -tpol > d1[ts] * -tpol) ts = i;
        double slope = d1[ts];
        if (Math.abs(slope) < 1e-6) return null;
        double te = ts + (base - w[ts]) / slope * FS + TANGENT_OFFSET_MS * FS / 1000.0;
        if (tendMethod != 0) {
            double alt = tEnd(w, ta, base, tpol, tendMethod);
            if (!Double.isNaN(alt)) te = alt;
        }

        double rAmp = w[r];
        for (int i = r - 6; i <= r + 6; i++) if (w[i] > rAmp) rAmp = w[i];
        rAmp -= pr;
        double st = meanRange(w, r + (int) (0.10 * FS), r + (int) (0.12 * FS)) - pr;
        double ms = 1000.0 / FS;
        return new double[]{(q - r) * ms, (ta - r) * ms, (te - r) * ms, (te - q) * ms, (off - r) * ms,
                Math.max(0, pr - w[qi]), Math.max(0, pr - w[si]), w[ta] - base, rAmp, st,
                (right - left) * ms, (si - qi) * ms};
    }

    // ---------------------------------------------------------------- small helpers

    /** Walks from the R peak in one direction until the slope envelope has stayed under thr for 6 samples (12 ms). */
    static int walkOut(double[] env, int r, int step, double thr) {
        int i = r, quiet = 0;
        while (i > 2 && i < env.length - 3 && Math.abs(i - r) < 60) {
            i += step;
            quiet = env[i] < thr ? quiet + 1 : 0;
            if (quiet >= 6) return i - step * 5;
        }
        return i;
    }

    static double[] mean(List<double[]> ws, int[] pick) {
        int len = ws.get(0).length;
        double[] a = new double[len];
        int n = pick == null ? ws.size() : pick.length;
        for (int g = 0; g < n; g++) {
            double[] w = ws.get(pick == null ? g : pick[g]);
            for (int j = 0; j < len; j++) a[j] += w[j];
        }
        for (int j = 0; j < len; j++) a[j] /= n;
        return a;
    }

    static double corr(double[] a, double[] b, int from, int to) {
        int n = to - from;
        double ma = 0, mb = 0;
        for (int i = from; i < to; i++) { ma += a[i]; mb += b[i]; }
        ma /= n; mb /= n;
        double sxy = 0, sxx = 0, syy = 0;
        for (int i = from; i < to; i++) {
            double x = a[i] - ma, y = b[i] - mb;
            sxy += x * y; sxx += x * x; syy += y * y;
        }
        return sxy / Math.sqrt(sxx * syy + 1e-12);
    }

    static double sd(double[] v) {
        double m = 0;
        for (double x : v) m += x;
        m /= v.length;
        double s = 0;
        for (double x : v) s += (x - m) * (x - m);
        return Math.sqrt(s / v.length);
    }

    static double meanRange(double[] w, int a, int b) {
        double s = 0;
        for (int i = a; i < b; i++) s += w[i];
        return s / (b - a);
    }

    static double median(double[] w, int a, int b) {
        double[] c = Arrays.copyOfRange(w, a, b);
        Arrays.sort(c);
        int m = c.length / 2;
        return c.length % 2 == 1 ? c[m] : (c[m - 1] + c[m]) / 2.0;
    }

    static double medianTwo(double[] w, int a1, int b1, int a2, int b2) {
        double[] c = new double[(b1 - a1) + (b2 - a2)];
        int k = 0;
        for (int i = a1; i < b1; i++) c[k++] = w[i];
        for (int i = a2; i < b2; i++) c[k++] = w[i];
        Arrays.sort(c);
        int m = c.length / 2;
        return c.length % 2 == 1 ? c[m] : (c[m - 1] + c[m]) / 2.0;
    }
}
