package com.noop.mgecg;

// FILE VERSION 0.116.0 (6 Dec 2026): the R17 constants follow the decoded firmware chain (StrapR17, 6 Dec): high-pass 0.500 Hz Q 0.70711 (was the fit 0.53 Hz Q 0.72),
//   delay 263 ms = (102 + 29.5) / 500 s (was 264.5), low-pass -1 dB 37.6 Hz and -3 dB 41.2 Hz of the whole chain against its 3-25 Hz passband (was 37.4 / 41.0 measured), plus the
//   design edges of the 60-tap equiripple low-pass (35.6 / 63.7 Hz) and the notches (50 and 60 Hz, Q 5). whoopLiveReplica() now runs the same chain (notches, 0.5 Hz high-pass,
//   the firmware's 60 taps, R17[j] from sample 5j - 102) instead of the 29 Sep Kaiser fit; same signature and alignment. The scale R16_UV_PER_COUNT stays 0.06358.
// FILE VERSION 0.149.0 (21 Dec 2026): (D) comment only: the R16 tag's bit 7 (lead-on) is reported per 50-sample block (decode log rev21 44A). No code change.

import java.util.ArrayList;
import java.util.List;

/**
 * WHOOP MG ECG ("Labrador") facts recovered from the official WHOOP Android
 * app (obfuscated DEX, read directly on 28 Sep 2026) and checked against this
 * project's own capture of the same day (216 live R17 frames + 215 stored R16
 * records from one session).
 *
 * Pure Java, no Android. Offsets are FRAME offsets, the convention used
 * everywhere else in this app (frame = "AA 01 len len 00 01 crc crc" + payload;
 * WHOOP's own code indexes the payload, i.e. frame offset - 8).
 */
public final class EcgWhoopSpec {

    private EcgWhoopSpec() {}

    // Status block - identical in live R17 (type 43) and stored R16 (layout 16)
    public static final int F_QUALITY = 21;   // 0..3, a state not a scale
    public static final int F_FLAGS = 22;     // bit1 = acquiring (WHOOP bit 9), bit3 = contact (WHOOP bit 11)
    public static final int F_RESULT = 23;    // HeartKey result code (mapping = MainActivity.strapCategory)
    public static final int F_STATE = 24;     // 1 active, 2 complete
    public static final int F_PROGRESS = 25;  // 0..100, 255 = failed
    public static final int F_REASONS = 26;   // reasons bitmask, see REASON_*
    public static final int F_AVG_HR = 27;    // WHOOP's saved result uses this HR
    public static final int F_LIVE_HR = 28;   // WHOOP's on-screen result uses this HR (0 in R16)
    public static final int F_RMSSD = 29;     // u16 ms, 0xFFFF = none (not read by WHOOP's app)
    public static final int F_COUNT = 32;     // u16 sample count
    public static final int F_SAMPLES = 34;

    /*
     * Reasons bitmask @26 - WHOOP's own enum, names and bit values verbatim.
     * The official app reads it when a reading ends Inconclusive.
     */
    public static final int REASON_LOW_AMPLITUDE = 1;
    public static final int REASON_SIGNIFICANT_NOISE = 2;
    public static final int REASON_UNSTABLE_SIGNAL = 4;
    public static final int REASON_NOT_ENOUGH_DATA = 8;

    public static List<String> reasons(int mask) {
        List<String> out = new ArrayList<>();
        if ((mask & REASON_LOW_AMPLITUDE) != 0) out.add("low amplitude");
        if ((mask & REASON_SIGNIFICANT_NOISE) != 0) out.add("significant noise");
        if ((mask & REASON_UNSTABLE_SIGNAL) != 0) out.add("unstable signal");
        if ((mask & REASON_NOT_ENOUGH_DATA) != 0) out.add("not enough data");
        if ((mask & ~0x0F) != 0) out.add("unknown bits 0x" + Integer.toHexString(mask & ~0x0F));
        return out;
    }

    // ------------------------------------------------------------------ units
    /*
     * R17 (live, 100 Hz): 1 count = 1 uV. WHOOP's app plots raw R17 samples
     * unscaled (clamped to +/-1000) in the same -1000..+2000 window it uses for
     * its cloud report waveform, whose grid is 6 boxes of 500 = standard
     * 0.5 mV boxes. OpenStrap documents the same.
     */
    public static final double R17_UV_PER_COUNT = 1.0;

    /*
     * R16 (stored, 500 Hz): passband gain R17/R16 = 0.0621 +/- 0.0003
     * (ten 20 s blocks, coherence > 0.98, 28 Sep session). As good as the
     * R17 figure above. R16 clips at +/-126976 counts = about +/-7.9 mV at 0.0621 (+/-8.07 mV at 0.06358).
     *
     * NOTE 29 Sep 2026: two runs measured 0.0628 (spectral gain, 8 blocks of
     * 20 s, SD 0.0001) and 0.0629-0.0630 (least-squares fit of the R17 filter),
     * about 1.3% above this constant. The constant is left as it was because
     * the difference moves every uV figure by only ~1% and it is not yet known
     * whether the scale differs from day to day.
     *
     * 18 Oct 2026: six windows (three ladder, three step-pulse) fitted with the same
     * model (R17 = 0.51 Hz 2nd-order high-pass of R16 x 0.0621, 260 ms delay) gave gain
     * 1.000 +/- 0.008 (SE): R16 and R17 agree to about 1% (a relative statement). ABSOLUTE scale and R16's own high-pass: the 18 Oct battery step test
     * was WITHDRAWN on 19 Oct (late). On a re-run the same method returned 0.5 mV on random times with no step (selection bias), a fixed-window
     * measurement gave 0.69 +/- 0.18 mV against 1.626 expected, and the fall/rise ratio cannot show DC coupling (any high-pass gives equal jumps).
     * So the constant stays at the design value with NO established error bound (an Apple Watch comparison by another contributor read R16 x 0.0621
     * about 6% low), and whether R16 has a high-pass of its own is OPEN. The 0.5 Hz corner below belongs to R17 relative to R16.
     */
    public static final double R16_UV_PER_COUNT = 0.06358;      // 0.53.0 (decode log 161): the strap's own microvolts (filtered-stream plateau 1.0228-1.0243 x 0.0621) = 1 V / (2^17 x gain 120); was 0.0621
    public static final int R16_RAIL = 126976;      // 0.53.9: = 62 x 2048 = 62 / 64 of the 131,072 full scale; OBSERVED as a hard limit over 9.24 million stored samples (72,547 on it, none beyond except 96 at +126,977); the fast-recovery threshold reading of it is INFERRED
    public static final int ECG_TOTAL_GAIN_ASSUMED = 120;       // INFERRED (decode log 184, 185): INA 30 x PGA 4 or INA 60 x PGA 2
    public static final double ECG_VREF_V_ASSUMED = 1.0;        // INFERRED: the data sheet cover's 15.6 ENOB with 0.6 uV rms fixes a full scale of 100 +- 4 mV p-p at the lowest gain (20 V/V), i.e. 1.0 V
    public static final int ECG_ADC_CLOCK_HZ = 32000;           // OBSERVED effective: divider 64 (register 0x90 = 0x82) and 500 samples a second; the mains line falls at 49.97 Hz at 500 a second (33 of 116 clean stretches, 12 Nov)

    /*
     * 0.53.2 (11-12 Nov 2026, decode log 158, 159, 161, 164). SCALE: 0.06358 uV per count is 1 V / (2^17 x total gain 120), the only value of the chip's gain table (INA 20/30/40/60 x PGA 1/2/4/8/16, ADC reference ASSUMED 1.000 V)
     * near the strap's own microvolts: the plateau of the filtered stream's high-pass fit over 99 readings is 1.0228-1.0243 x 0.0621 = 0.06352-0.06361. Other lines: the 29 Sep spectral gains 0.0628-0.0630 (a power-weighted
     * average over a passband that droops above 30 Hz, so low by about 1 %), another contributor's Apple Watch comparison (R16 x 0.0621 about 6 % low), the 8 Nov step bound (at most 0.068). AGAINST: the strap's end-of-reading
     * event 118 reads E = R16 x 0.0621 x 1.002 (+-0.009, 3 readings, decode log 143.14), i.e. the firmware's beat analyser seems to work at about 0.0621; with 0.06358 the same check reads 0.98. E's definition (S window, filter)
     * is uncertain by 1-2 %, so it cannot separate the two (the app writes E over our mean at BOTH scales); the difference is 2.3 %. NOT yet confirmed by a known source (Lab S runs D to G).
     * FILTERED STREAM R17 (100 Hz, int16, the strap's own microvolts), measured: second-order high-pass 0.53 Hz (Q 0.72), low-pass -1 dB 37.4 Hz and -3 dB 41.0 Hz (steep), flat within about 1 % from 3 to 25 Hz, delay 264.5 ms.
     * (0.116.0: superseded by the decoded chain, see R17_HP_CORNER_HZ below.)
     * 0.53.9 (12 Nov 2026, decode log 182-186): STATE OF THE EVIDENCE FOR 0.06358. FOR: the firmware's own constant (above); the public data sheet cover (15.6 ENOB at 0.6 uV rms = full scale 100 +- 4 mV p-p at the
     * lowest gain = 1.0 V reference); the chip's gain table has no 100 V/V (a third party's 76.29 nV per count needs 100 V/V at 1.0 V or 120 V/V at 1.2 V); the step bound (at most 0.068 with the largest edge, 0.072 with the
     * full model of decode log 159.2: the bound depends on how the edge is fitted and is weak). AGAINST: one third party (sennnen/maverick ADR-034) compared WHOOP's printed report with decoded counts of one 29 s recording
     * and found 0.842 mV printed for 11,089 counts = 75.9 nV per count (+19 %); no chip setting reproduces it, and the report's amplitude definition is unknown. An Apple Watch comparison by another contributor read
     * R16 x 0.0621 about 6 % low (scale about 0.066). NOT settled: the data sheet's register pages (83-166) are under NDA; a known-voltage test is the decider.
     * RAW STREAM R16: decays after steps with time constants of 2 to 9 s (corners 0.02-0.08 Hz, median 0.03 Hz, contact dependent); the chip's analog high-pass with about 10 uF is the best reading (INFERRED).
     */
    /* 0.116.0 (6 Dec 2026): DECODED firmware chain (StrapR17): x = trunc0(count x 1e6 / (2^17 x 120)) -> RBJ notches 50 and 60 Hz Q 5 -> 60-tap linear-phase equiripple low-pass
     * (design edges 35.6 / 63.7 Hz) -> 2nd-order Butterworth high-pass 0.500 Hz Q 0.7071 (bilinear, 500 Hz) -> R17[j] from sample 5j - 102: R17[j] lines up with R16[5j] by index,
     * its content 263 ms behind. -1 / -3 dB of the whole chain against its 3-25 Hz passband: 37.6 / 41.2 Hz. Was (fits, 0.53.2): 0.53 Hz, Q 0.72, 37.4 / 41.0 Hz, 264.5 ms. */
    public static final double R17_HP_CORNER_HZ = 0.500, R17_HP_Q = 0.70711, R17_LP_MINUS1DB_HZ = 37.6, R17_LP_MINUS3DB_HZ = 41.2, R17_DELAY_MS = 263.0;
    public static final double R17_LP_PASS_EDGE_HZ = 35.6, R17_LP_STOP_EDGE_HZ = 63.7, R17_NOTCH_Q = 5.0;
    public static final int R17_LP_TAPS = 60, R17_OFFSET = 102;          // R17[j] = chain output at R16 sample 5j - 102 (StrapR17.OFFSET)
    public static final double R17_PASSBAND_OVER_OLD_R16 = 1.0238;               // R17 microvolts / (R16 counts x 0.0621) between 3 and 25 Hz = 0.06358 / 0.0621
    public static final double R16_HP_CORNER_HZ_EST = 0.035, R16_HP_CORNER_HZ_LOW = 0.019, R16_HP_CORNER_HZ_HIGH = 0.076;   // the raw stream's own low-frequency decay (contact dependent; INFERRED)

    /*
     * 0.54.4 (14 Nov 2026, decode log 189-191): THE ECG CHAIN AFTER THE 14 NOV SEARCH. No public source holds the MAX86176's own gain table, reference, noise per gain or register pages. What is new:
     * SCALE: counts x VREF / (2^17 x gain) with VREF 1.000 V and full scale = VREF / gain is OBSERVED on the sister chips (MAX30001, MAX30003, MAX86178); VREF of the MAX86176 itself is INFERRED (1.0 V).
     * RAIL: 126,976 = 62 x 2048 matches the documented automatic fast-recovery trigger (+-2048 x threshold code) with code 62 = 0x3E (INFERRED; the sister default is 63).
     * ENOB CHECK (INFERRED, medium-low): 15.6 bits at 0.6 uV rms (MAX86176) and 15.3 bits at 0.72 uV rms (MAX86178) both give about 100 mV p-p = VREF / 20 at 1.0 V, good to about +-0.25 bit.
     * HIGH-PASS (OBSERVED architecture, ADI MAXREFDES104 board): an EXTERNAL capacitor on CAPP / CAPN (balls B5, B6) with an internal resistor; the board fits 1 uF = 0.5 Hz (R about 318.3 kohm). The strap's decays (tau 2-9 s)
     * need 10-22 uF at that resistor: corner 0.023-0.050 Hz (INFERRED). The 0.53 Hz second-order filter is firmware (R17). The measured decay corners above (0.019-0.076 Hz) agree with this and depend on contact.
     * NOISE: 0.6 uV rms over 0.05-40 Hz is the cover's figure at an unstated gain (9.4 counts at 0.06358); no 0.5-40 Hz figure exists. In contact the strap reads 24-26 uV between beats (body/electrode, not the chip).
     * OPEN: VREF_ECG voltage, register bytes 0x91 / 0x92, noise by gain, register pages (NDA). A known-voltage run decides the scale.
     */
    public static final double R16_FULL_SCALE_UV_ASSUMED = 131072.0 * R16_UV_PER_COUNT;      // 8333.6 uV, INFERRED
    public static final double R16_RAIL_UV = R16_RAIL * R16_UV_PER_COUNT;                      // 8073.1 uV
    public static final int R16_FAST_RECOVERY_CODE = 62;                                       // INFERRED: R16_RAIL = 2048 x 62
    public static final double ECG_HPF_CAP_UF_LOW = 10.0, ECG_HPF_CAP_UF_HIGH = 22.0, ECG_HPF_R_KOHM = 318.3;       // INFERRED capacitor range; R from ADI's 1 uF = 0.5 Hz
    public static final double R16_HP_MODEL_HZ_LOW = 0.0227, R16_HP_MODEL_HZ_HIGH = 0.0501;     // 1 / (2 pi R C) for 22 uF and 10 uF
    public static final double CHIP_NOISE_UV_RMS_PUBLIC = 0.6;                                 // data sheet cover, 0.05-40 Hz, gain not stated

    // ------------------------------------------------------------ R16 words
    /*
     * Each R16 sample = [tag][hi][lo]:
     // was: *   tag bit7 = lead-on (clears within one sample when fingers leave)      // 0.149.0 D (was)
     *   tag bit7 = lead-on, reported per 50-sample block: in full R16 frames it changes only at samples 51, 101, ..., 451 (1,700 / 1,700 changes; 10 or 11 lead-state groups per frame; decode log rev21 44A)      // 0.149.0 D: comment only
     *   tag bit6 = amplifier fast-recovery window: a contiguous 250-sample
     *              (500 ms) run that starts ~125-130 ms after the signal hits
     *              the rail - the documented automatic fast-settling behaviour
     *              of this Maxim/ADI biopotential family. Not ECG.
     *   tag bits1-0 = bits 17-16 of an 18-bit two's-complement value
     */
    public static int r16Sample(byte[] f, int i) {
        int o = F_SAMPLES + 3 * i;
        int v = ((f[o] & 0x03) << 16) | ((f[o + 1] & 0xFF) << 8) | (f[o + 2] & 0xFF);
        return v >= (1 << 17) ? v - (1 << 18) : v;
    }

    public static boolean r16LeadOn(byte[] f, int i) {
        return (f[F_SAMPLES + 3 * i] & 0x80) != 0;
    }

    public static boolean r16FastRecovery(byte[] f, int i) {
        return (f[F_SAMPLES + 3 * i] & 0x40) != 0;
    }

    public static int r16Count(byte[] f) {
        return Math.min(500, (f[F_COUNT] & 0xFF) | ((f[F_COUNT + 1] & 0xFF) << 8));
    }

    public static int r16FastRecoveryCount(byte[] f) {
        int n = r16Count(f), c = 0;
        for (int i = 0; i < n; i++) if (r16FastRecovery(f, i)) c++;
        return c;
    }

    public static int r16LeadOffCount(byte[] f) {
        int n = r16Count(f), c = 0;
        for (int i = 0; i < n; i++) if (!r16LeadOn(f, i)) c++;
        return c;
    }

    /*
     * R16 trailer @1534 = electrode impedance, I/Q: count (10 or 11), then
     * 11 x int16 I, then 11 x int16 Q. Good contact on this unit: I ~78,
     * Q ~-21. Fingers off: I ~420-440, Q ~280-290.
     */
    public static final int F_LEADOFF_IQ = F_SAMPLES + 3 * 500;   // 1534
    // 18 Oct 2026 resistor ladder (finger on foil in series with an indent): magnitude 79 (0 ohm), 86 (1 k), 120 (10 k), 195-217 (100 k and up, Q flips
    // from -20 to +55); the strap's contact bit drops at magnitude about 207 / I about 200, which is this threshold. Open circuit reads 320-470 depending on parasitics.
    // The reading is a saturating contact-quality indicator, not an ohmmeter.
    public static final double LEAD_OFF_I_THRESHOLD = 200;
    /** Mean |I+jQ| of the lead-off trailer: about 80-90 with good contact, about 450 for the seconds after a finger lift. */
    public static final double LEAD_OFF_MAG_THRESHOLD = 250;

    public static double r16LeadOffMeanMag(byte[] f) {
        if (f.length < F_LEADOFF_IQ + 1 + 44) return 0;
        int n = Math.min(11, f[F_LEADOFF_IQ] & 0xFF);
        if (n == 0) return 0;
        double s = 0;
        for (int k = 0; k < n; k++) {
            int oi = F_LEADOFF_IQ + 1 + 2 * k, oq = F_LEADOFF_IQ + 1 + 22 + 2 * k;
            double i = (short) ((f[oi] & 0xFF) | ((f[oi + 1] & 0xFF) << 8));
            double q = (short) ((f[oq] & 0xFF) | ((f[oq + 1] & 0xFF) << 8));
            s += Math.hypot(i, q);
        }
        return s / n;
    }

    public static double r16LeadOffMeanI(byte[] f) {
        if (f.length < F_LEADOFF_IQ + 1 + 44) return 0;
        int n = Math.min(11, f[F_LEADOFF_IQ] & 0xFF);
        if (n == 0) return 0;
        double s = 0;
        for (int k = 0; k < n; k++) {
            int o = F_LEADOFF_IQ + 1 + 2 * k;
            s += (short) ((f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8));
        }
        return s / n;
    }

    // ------------------------------------------------------------ R17 frames
    /** Fingers off: the strap keeps sending R17 frames but zeroes every sample. */
    public static boolean r17AllZero(byte[] f) {
        if (f.length < 240) return false;
        int n = Math.min(100, (f[F_COUNT] & 0xFF) | ((f[F_COUNT + 1] & 0xFF) << 8));
        if (n == 0) return false;
        for (int i = 0; i < n; i++) {
            if (f[F_SAMPLES + 2 * i] != 0 || f[F_SAMPLES + 2 * i + 1] != 0) return false;
        }
        return true;
    }

    // --------------------------------------------------------------- filters
    /*
     * The strap's own live filter (decoded 6 Dec 2026, StrapR17; earlier text measured it):
     * 2nd-order Butterworth high-pass 0.500 Hz, notches 50 and 60 Hz, a 60-tap
     * linear-phase low-pass (-3 dB 41.2 Hz), 263 ms delay, then every 5th
     * sample kept (500 -> 100 Hz). whoopLiveReplica() runs the same chain (0.116.0). R17 needs no further filtering on the phone (WHOOP's
     * app applies none; 50 Hz mains sits at R17's Nyquist, above its band).
     *
     * improvedFilter() is for stored R16: zero-phase 0.67 Hz high-pass (the
     * diagnostic-ECG rule allows 0.67 Hz only when zero-phase - no ST
     * distortion), a 50 Hz UK mains notch, zero-phase 40 Hz low-pass.
     * Best beat-to-beat SNR of the chains tested on 28 Sep (5.7 vs 4.9).
     */
    public static final class Biquad {
        final double b0, b1, b2, a1, a2;
        double x1, x2, y1, y2;

        Biquad(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = b0 / a0; this.b1 = b1 / a0; this.b2 = b2 / a0;
            this.a1 = a1 / a0; this.a2 = a2 / a0;
        }

        static Biquad highPass(double fs, double f0, double q) {
            double w = 2 * Math.PI * f0 / fs, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al);
        }

        static Biquad lowPass(double fs, double f0, double q) {
            double w = 2 * Math.PI * f0 / fs, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + al, -2 * c, 1 - al);
        }

        static Biquad notch(double fs, double f0, double q) {
            double w = 2 * Math.PI * f0 / fs, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad(1, -2 * c, 1, 1 + al, -2 * c, 1 - al);
        }

        double step(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return y;
        }

        void prime(double x0) {   // start in steady state for a constant input
            double dc = (b0 + b1 + b2) / (1 + a1 + a2);
            x1 = x2 = x0;
            y1 = y2 = x0 * dc;
        }
    }

    private static double[] runCausal(double[] x, Biquad... chain) {
        double[] y = x.clone();
        for (Biquad b : chain) {
            if (y.length == 0) return y;
            b.prime(y[0]);
            for (int i = 0; i < y.length; i++) y[i] = b.step(y[i]);
        }
        return y;
    }

    private static void reverse(double[] a) {
        for (int i = 0, j = a.length - 1; i < j; i++, j--) { double t = a[i]; a[i] = a[j]; a[j] = t; }
    }

    /** Forward-backward, with up to 1 s of odd mirror padding at each end. */
    private static double[] runZeroPhase(double[] x, int pad, Biquad... chain) {
        if (x.length < 3) return x.clone();
        pad = Math.min(pad, x.length - 1);
        double[] ext = new double[x.length + 2 * pad];
        for (int i = 0; i < pad; i++) {
            ext[i] = 2 * x[0] - x[pad - i];
            ext[ext.length - 1 - i] = 2 * x[x.length - 1] - x[x.length - 1 - pad + i];
        }
        System.arraycopy(x, 0, ext, pad, x.length);
        double[] f = runCausal(ext, chain);
        reverse(f);
        f = runCausal(f, chain);
        reverse(f);
        double[] out = new double[x.length];
        System.arraycopy(f, pad, out, 0, x.length);
        return out;
    }

    /** Stored R16 display/measurement filter. 500 Hz, uV in, uV out. */
    public static double[] improvedFilter(double[] uv500) {
        double fs = 500;
        return runZeroPhase(uv500, 500,
                Biquad.highPass(fs, 0.67, Math.sqrt(0.5)),
                Biquad.notch(fs, 50.0, 30.0),
                Biquad.lowPass(fs, 40.0, 0.5411961),
                Biquad.lowPass(fs, 40.0, 1.3065630));
    }

    /**
     * Reproduces the strap's live R17 from R16 (uV in at 500 Hz, uV out at 100 Hz).
     *
     * 0.116.0: the decoded firmware chain (StrapR17) without its integer steps: notches 50 and 60 Hz (Q 5), the firmware's 60 low-pass taps, 0.500 Hz Q 0.7071
     * high-pass; out[j] = chain output at input sample 5j - 102 (the first samples repeat input 0), so out[j] lines up with R16[5j] as the strap's R17[j] does.
     * For a sample-exact R17 from counts use StrapR17. The history below is the 29 Sep fit this replaced.
     *
     * Refitted 29 Sep 2026 on two runs (about 6 minutes of paired R16/R17, output
     * of a free 800-tap least-squares filter as the ceiling): causal 2nd-order
     * high-pass at 0.50 Hz (Q 0.716), then a 271-tap linear-phase low-pass
     * (-3 dB about 41 Hz, Kaiser window beta 15, cutoff 42.6 Hz), keeping
     * filtered samples 3, 8, 13 ... (500 -> 100 Hz). That has ~270 ms group
     * delay and lines up with R17 sample for sample. Unexplained variance was
     * 0.44% on run 1 and 0.26% on run 2, against 0.10% (in-sample) and 0.28%
     * (out-of-sample) for the free filter, so what is left is not a fixed
     * filter. The previous 125-tap version was ~140 ms too early, at a 1.6%
     * higher gain than R17 counts (see R16_UV_PER_COUNT).
     */
    public static double[] whoopLiveReplica(double[] uv500) {
        double fs = 500;
        double[] y = runCausal(uv500, Biquad.notch(fs, 50.0, R17_NOTCH_Q), Biquad.notch(fs, 60.0, R17_NOTCH_Q), Biquad.highPass(fs, R17_HP_CORNER_HZ, StrapR17.HP_Q));      // linear: the order does not matter without the firmware's integer steps
        double[] h = StrapR17.lpTaps();
        int n = uv500.length - 3;
        double[] out = new double[Math.max(0, (n + 4) / 5)];      // same length as before 0.116.0
        for (int k = 0; k < out.length; k++) {
            int idx = Math.min(uv500.length - 1, k * 5 - R17_OFFSET);
            double s = 0;
            for (int j = 0; j < h.length; j++) s += h[j] * y[Math.max(0, idx - j)];
            out[k] = s;
        }
        return out;
    }

    /** Zeroth-order modified Bessel function, series form (enough terms for a Kaiser window). */
    private static double bessel0(double x) {
        double sum = 1, term = 1, q = x * x / 4;
        for (int k = 1; k < 60; k++) {
            term *= q / ((double) k * k);
            sum += term;
        }
        return sum;
    }

    /** Linear-phase low-pass, windowed sinc with a Kaiser window, unity gain at DC. */
    static double[] firLowPassKaiser(int taps, double fc, double fs, double beta) {
        double[] h = new double[taps];
        double m = (taps - 1) / 2.0, sum = 0, i0b = bessel0(beta);
        for (int i = 0; i < taps; i++) {
            double t = i - m;
            double sinc = t == 0 ? 2 * fc / fs : Math.sin(2 * Math.PI * fc / fs * t) / (Math.PI * t);
            double r = t / m;
            double w = bessel0(beta * Math.sqrt(Math.max(0, 1 - r * r))) / i0b;
            h[i] = sinc * w;
            sum += h[i];
        }
        for (int i = 0; i < taps; i++) h[i] /= sum;
        return h;
    }

    static double[] firLowPass(int taps, double fc, double fs) {
        double[] h = new double[taps];
        double m = (taps - 1) / 2.0, sum = 0;
        for (int i = 0; i < taps; i++) {
            double t = i - m;
            double sinc = t == 0 ? 2 * fc / fs : Math.sin(2 * Math.PI * fc / fs * t) / (Math.PI * t);
            h[i] = sinc * (0.54 - 0.46 * Math.cos(2 * Math.PI * i / (taps - 1)));
            sum += h[i];
        }
        for (int i = 0; i < taps; i++) h[i] /= sum;
        return h;
    }
}
