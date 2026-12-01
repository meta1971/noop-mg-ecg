package com.noop.mgecg;

// FILE VERSION 0.102.0 (1 Dec 2026): the waves-and-segments table (Result.seg) undoes the same strap high-pass corner as the headline (STRAP_HP_FC_HZ; 0 = as recorded, then nothing changes). 0.7.0 (23 Nov): (1) SCENARIOS: every reading measures the same averaged beat under each candidate strap high-pass model (Result.scen); the headline model is a setting
//   (EcgScenario, default as recorded); (2) the 0.5-150 Hz detail beat is corrected for the strap's measured roll-off above 40 Hz (addenda 413, 414)
// FILE VERSION 0.6.0 (20 Oct): segments (EcgSegments) computed on the same kept beats; step-test claim about the strap high-pass withdrawn
// (0.2.8, 3 Oct: slope-based QRS onset, shape gate 0.60, QT per heart-rate band, wide-band detail beat)

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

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

    public static double[] scenarioFcs() {
        double cu = SCEN_CUSTOM_HZ;
        boolean add = cu > 0;
        for (double f : SCEN_FC) if (Math.abs(f - cu) < 1e-6) add = false;
        if (!add) return SCEN_FC.clone();
        double[] o = Arrays.copyOf(SCEN_FC, SCEN_FC.length + 1);
        o[SCEN_FC.length] = cu;
        return o;
    }

    public static String scenarioName(double fc) {
        for (int i = 0; i < SCEN_FC.length; i++) if (Math.abs(SCEN_FC[i] - fc) < 1e-6) return SCEN_NAME[i];
        return String.format(Locale.US, "Custom corner %.2f Hz", fc);
    }

    /** Strap response above 40 Hz measured with tones against 54 dB-below-full-scale (addenda 408-413): gain = exp(-(f / 213 Hz)^2)
     *  (20 Hz 0.99, 40 Hz 0.97, 70 Hz 0.90, 110 Hz 0.77, 190 Hz 0.45), linear phase. The detail beat undoes it up to HF_COMP_MAX_HZ and holds that gain above. */
    public static volatile boolean HF_COMP = true;
    public static final double HF_COMP_S_HZ = 213.0, HF_COMP_MAX_HZ = 100.0;

    public enum Status { OK, TOO_FEW_BEATS, NO_CLEAR_T_WAVE, UNCERTAIN, RATE_OUT_OF_RANGE, FAILED }

    public static final class Result {
        public Status status = Status.FAILED;
        public String reason = "";
        public int beatsUsed, beatsOffered;
        public double rrS = Double.NaN;
        public double qtMs = Double.NaN, ciLoMs = Double.NaN, ciHiMs = Double.NaN, qtcFMs = Double.NaN;
        public double qtAsRecordedMs = Double.NaN;   // same beat and T-end method, strap high-pass NOT undone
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
        for (int i = 0; i < pk.size(); i++) {
            int p = pk.get(i);
            if (bad != null && bad.contains(p)) continue;
            if (p < EDGE_START || p > z.length - EDGE_END || p - PRE < 0 || p + POST > z.length) continue;
            double[] w = new double[PRE + POST];
            for (int j = 0; j < w.length; j++) w[j] = sign * z[p - PRE + j];
            out.add(w);
            if (zw != null) {
                double[] ww = new double[PRE + POST];
                for (int j = 0; j < ww.length; j++) ww[j] = sign * zw[p - PRE + j];
                wideOut.add(ww);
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
            bd.res = analyse(gw, med);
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
        for (int wi = 0; wi < wins.size(); wi++) {
            double[] w = wins.get(wi);
            if (corr(w, tmpl, PRE - 50, PRE + 225) >= SHAPE_GATE) {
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
        double[] avg = mean(kept, null);
        r.avg = avg;
        if (haveWide && keptWide.size() == kept.size()) r.avgWide = mean(keptWide, null);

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
        r.noiseUv = sd(diff) / 2.0;
        // 0.102.0: the segment table undoes the same strap high-pass as the headline (STRAP_HP_FC_HZ; 0 = as recorded), so QT, PR, ST and the T amplitude are not biased by it (decode log 497, 555.5)
        try {
            List<double[]> segBeats = kept;
            if (STRAP_HP_FC_HZ > 0) { segBeats = new ArrayList<>(kept.size()); for (double[] w : kept) segBeats.add(undoHighPass(w, STRAP_HP_FC_HZ)); }
            r.seg = EcgSegments.measure(segBeats, rrMedianS, r.noiseUv, PRE);
        } catch (Throwable t) { r.seg = null; }

        double[] m = measure(avg, rrMedianS);
        if (m == null) {
            r.status = Status.FAILED;
            r.reason = "could not find the T wave";
            return r;
        }
        fill(r, m);
        double[] m0 = measure(avg, rrMedianS, 0, TEND_METHOD);
        if (m0 != null) r.qtAsRecordedMs = m0[3];
        r.headlineFcHz = STRAP_HP_FC_HZ;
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

        // bootstrap
        Random rng = new Random(12345L);
        double[] qts = new double[BOOTSTRAPS];
        double[] sts = new double[BOOTSTRAPS];
        int nv = 0, ns = 0;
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
        r.validBootstraps = nv;
        if (nv >= 20) {
            double[] q = Arrays.copyOf(qts, nv);
            Arrays.sort(q);
            r.ciLoMs = q[(int) Math.floor(0.025 * (nv - 1))];
            r.ciHiMs = q[(int) Math.ceil(0.975 * (nv - 1))];
        }
        if (ns >= 20) r.stSdUv = sd(Arrays.copyOf(sts, ns));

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
