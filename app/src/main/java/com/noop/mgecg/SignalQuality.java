package com.noop.mgecg;

// FILE VERSION 0.109.0 (3 Dec 2026, builder B2): NEW. Signal quality index of a stored ECG reading (X12 SQI v1, rules frozen 21:08 UTC 3 Dec, X12/method.txt; registered R-X12-1..10).
// I1 sample-level beat gate: a beat is out (BAD) when a raw bad sample (contact bit off, fast-recovery bit on, or |count| >= 126975) lies < 0.50 s before it or < 0.25 s after it,
//    or its record has lead-off I > 200, |I,Q| > 250 or quality 0, or its shape correlates < 0.80 with the reading's median beat; an interval is out when either beat is out, when
//    a hidden beat sits inside it (HiddenBeat), or when it is < 0.30 s or > 2.00 s. HR / RMSSD use every interval not out that passes the app's 20 % rule (median of 2 before + 2 after).
//    It replaces the per-second run gate (settle 13 records, +-1 s guard, runs >= 10 s, 3 s dropped) for HR / RMSSD. TEST (his heart, H10): 2313 of 2336 checked intervals used
//    (app gate 2024), 4 wrong used (app 4); RMSSD within 10 % of H10 17 / 21 (app 16), HR within 0.5 bpm 19 / 21 (app 14).
// I2 hidden beats + gated search-back (HiddenBeat). I3 10 s morphology gate for QT / QRS (min shape corr >= 0.95, 8-25 Hz noise <= 35 uV, 100 ms baseline step <= 100 uV,
//    |ln beat-height ratio| <= 0.40) and no QT / QRS on an R-negative (inverted) reading. I4 trust words GOOD / FAIR / POOR / NONE for HR, RMSSD and QT, the reasons MOVEMENT,
//    POOR_CONTACT, MAINS, MUSCLE_NOISE, MISSED_BEATS, ODD_BEATS and the repeat prompt (HR POOR, or QT NONE with movement / contact / mains / muscle noise). I6 contact warning:
//    10 % or more of the full-contact seconds with lead-off I >= 110.
// Analysis and display only: nothing here touches capture. Pure Java 8 (no Android). Null, empty and short input give a Result with valid = false (HR POOR, RMSSD / QT NONE).
// Thresholds in uV assume UV_PER_COUNT = 0.06358 (the scale X12 calibrated them with), whatever the display scale setting is.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SignalQuality {
    private SignalQuality() {}

    // ------------------------------------------------------------------ states, words, reasons
    public static final int GOOD = 0, GREY = 1, BAD = 2, NO_RR = -1;
    public static final String W_GOOD = "GOOD", W_FAIR = "FAIR", W_POOR = "POOR", W_NONE = "NONE";
    public static final String MOVEMENT = "MOVEMENT", POOR_CONTACT = "POOR_CONTACT", MAINS = "MAINS", MUSCLE_NOISE = "MUSCLE_NOISE",
            MISSED_BEATS = "MISSED_BEATS", ODD_BEATS = "ODD_BEATS";
    /** Why a beat is BAD (contact, shape) or GREY (shape, noise, movement, weak, strap_q; the first that applies, in this order). "" = GOOD. */
    public static final String WHY_CONTACT = "contact", WHY_SHAPE = "shape", WHY_NOISE = "noise", WHY_MOVEMENT = "movement", WHY_WEAK = "weak", WHY_STRAP_Q = "strap_q";

    // ------------------------------------------------------------------ constants (X12/method.txt, s15_sqi.py dict C)
    public static final int FS = 500;
    public static final double UV_PER_COUNT = 0.06358;
    /** |count| at or above this is a rail sample (rail +-126976). */
    public static final int RAIL_COUNTS = 126975;
    /** Every raw-bad run [a, b) is blanked over [a - 50, b + 100) samples (-100 / +200 ms) before filtering. */
    public static final int BLANK_BEFORE = 50, BLANK_AFTER = 100;
    /** Fewer unblanked samples than this: no analysis (X12 'nogood'). */
    public static final int MIN_CLEAN_SAMPLES = 2000;
    /** Longer readings (20 min) are not checked (memory: about 14 double arrays of the reading's length); the caller keeps its own gate then. His readings: up to 10 min. */
    public static final int MAX_SAMPLES = 1200 * 500;
    public static final double BAD_BEFORE_S = 0.50, BAD_AFTER_S = 0.25;
    public static final double LO_I_BAD = 200, LO_MAG_BAD = 250;
    public static final double TC_BAD = 0.80, TC_GREY = 0.95;
    public static final double NOISE_GREY_UV = 45, WSTEP_GREY_UV = 100, ACC_GREY_G = 0.05, EMAR_GREY = 1.5;
    public static final int Q_LOCK = 3;
    public static final double RR_MIN_S = 0.30, RR_MAX_S = 2.00, RHYTHM_TOL = 0.20;
    /** Beats for the averaged beat: GOOD, no raw bad sample within 3 s before or 0.5 s after. */
    public static final double MORPH_CLEAR_BEFORE_S = 3.0, MORPH_CLEAR_AFTER_S = 0.5;
    public static final double SEG_S = 10.0;
    public static final int SEG_MIN_FRAMES = 5, SEG_HR_MIN_RR = 5;
    public static final double SEG_HR_MIN_SHARE = 0.60, SEG_BAD_SQI = 50;
    public static final double SEG_QT_TC = 0.95, SEG_QT_NOISE_UV = 35, SEG_QT_WSTEP_UV = 100, SEG_QT_AMPDEV = 0.40;
    /** The caller measures a segment's QT from at least this many beats (else passes NaN). */
    public static final int SEG_QT_MIN_BEATS = 4;
    public static final int HR_GOOD_N = 30, HR_FAIR_N = 15, RM_GOOD_N = 30, RM_FAIR_N = 15, QT_GOOD_SEG = 3, QT_FAIR_SEG = 2;
    public static final double HR_GOOD_SHARE = 0.70, QT_MAD_MS = 10.0;
    /** Reason span: first full-contact 500-sample record + 2 .. last full-contact record. */
    public static final int SPAN_SKIP_FRAMES = 2;
    public static final double FULL_CONTACT = 0.999, LOSS_CONTACT = 0.9;
    public static final double MOVE_SHARE = 0.10, MOVE_ACC_LOSS_G = 0.03;
    public static final int LOSS_FRAMES = 2;
    public static final double CONTACT_WEAK_I = 110, CONTACT_WEAK_SHARE = 0.10;
    public static final double MAINS_UV = 25, MUSCLE_UV = 35, ODD_TC_P10 = 0.97;
    /** His usual lead-off I with strap A on the left wrist (X12 J, 113 readings), for the contact text. */
    public static final double USUAL_I = 78;
    /** Timing SD against the H10 (TEST): GOOD beats 0.85 ms, GREY 0.97 ms (X12 I5). */
    public static final double TIMING_SD_GOOD_MS = 0.85, TIMING_SD_GREY_MS = 0.97;
    /** Detector threshold used for the energy margin: THR_FRAC x P99.5 of the energy over [block - 5 s, block + 10 s), floored at floorFrac x the median block P99.5 (EcgR16Analyzer 0.109.0: 0.10). */
    public static final double THR_FRAC = 0.35, FLOOR_FRAC = 0.10;
    /** 8-25 Hz noise: samples outside [p - 50, p + 75) of every beat (-100 / +150 ms) and not blanked; at least 100 of them in the record. */
    public static final int NOISE_PRE = 50, NOISE_POST = 75, NOISE_MIN_SAMPLES = 100;
    /** Baseline step: largest change of the 0.7 Hz low-pass over 50 samples (100 ms) inside the record. */
    public static final int WSTEP_LAG = 50;
    /** Records with fewer samples than this get no per-record features. */
    public static final int FRAME_MIN_SAMPLES = 100;
    public static final double MAINS_HZ = 50, MAINS_MIN_CLEAN = 0.8;

    /** Butterworth-2 band-pass 8-25 Hz at 500 Hz (= LiveBands.SOS[1]), second-order sections {b0, b1, b2, 1, a1, a2}. */
    public static final double[][] SOS_NOISE = {
            {0.009884183769069532, 0.019768367538139063, 0.009884183769069532, 1.0, -1.738070250524083, 0.8074498208819249},
            {1.0, -2.0, 1.0, 1.0, -1.9031643937077067, 0.9155541480081073}};
    /** Butterworth-2 low-pass 0.7 Hz at 500 Hz (method.txt C5 to 9 digits; full scipy values). */
    public static final double[][] SOS_WANDER = {
            {1.9224722961887212e-05, 3.8449445923774425e-05, 1.9224722961887212e-05, 1.0, -1.9875600867156733, 0.9876369856075209}};

    // ------------------------------------------------------------------ input

    /** One reading: every R16 sample in record-counter order (no gaps filled) and the per-record values. Build it with fromRecords(). */
    public static final class Reading {
        /** Raw counts of every sample. */
        public double[] counts = new double[0];
        /** Per sample: bit 0 contact off, bit 1 fast recovery, bit 2 at the rail. */
        public byte[] flags = new byte[0];
        /** Per sample: seconds on the record-counter grid (record time of the first full record + counter difference + 1 - (n - k) x 2 ms). */
        public double[] t = new double[0];
        /** Per sample: index of its record. */
        public int[] frameOf = new int[0];
        /** Per record (ascending counter, duplicates dropped; records without samples included). */
        public long[] counter = new long[0];
        public int[] n = new int[0], q = new int[0], start = new int[0];
        /** Record start on the same grid (s). */
        public double[] ft = new double[0];
        /** Share of samples with the contact bit on. */
        public double[] contact = new double[0];
        /** Median lead-off I, Q and |I,Q| of the record's trailer words (NaN = none). */
        public double[] loI = new double[0], loQ = new double[0], loMag = new double[0];
        /** R18 wrist accel step (g) of the record's second; NaN = none (setAccel / setAccelByCounter). */
        public double[] accel = new double[0];

        public int samples() { return counts.length; }

        public int frames() { return counter.length; }
    }

    static long u32(byte[] f, int o) {
        return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24);
    }

    /** 0.109.0 round 4 (X7e-2, R1 S2): true when fromRecords(records) would give a reading over MAX_SAMPLES, which analyse() rejects ("longer than 20 min: not checked").
     *  Counts the same samples as fromRecords (first record of each counter, min(500, bytes 32-33)) without building the arrays; false when fromRecords would return null. */
    public static boolean overMaxSamples(List<byte[]> records) {
        if (records == null) return false;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        long total = 0; boolean any500 = false;
        for (byte[] f : records) {
            if (f == null || f.length != 1584) continue;
            if (!seen.add(u32(f, 11))) continue;      // a later duplicate of a counter: fromRecords keeps the first
            int n = (f[32] & 0xff) | ((f[33] & 0xff) << 8);
            if (n == 500) any500 = true;
            total += Math.min(500, n);
        }
        return any500 && total > MAX_SAMPLES;
    }

    /** 0.109.0 round 4 (X7e-2): the Result analyse() gives a reading over MAX_SAMPLES (valid = false, the same note and repeat flag), without the reading. */
    public static Result tooLong() {
        Result e = new Result();
        e.note = "longer than 20 min: not checked";
        e.repeat = true;
        return e;
    }

    /**
     * Builds the reading from stored R16 records (1584 bytes each, any order; other lengths and nulls are skipped). Records are sorted by counter (byte 11), the first of
     * duplicates kept. Null when there is no record holding 500 samples (as X12).
     */
    public static Reading fromRecords(List<byte[]> records) {
        if (records == null) return null;
        List<byte[]> recs = new ArrayList<>();
        for (byte[] f : records) if (f != null && f.length == 1584) recs.add(f);
        if (recs.isEmpty()) return null;
        java.util.Collections.sort(recs, new java.util.Comparator<byte[]>() {      // stable
            @Override public int compare(byte[] a, byte[] b) { return Long.compare(u32(a, 11), u32(b, 11)); }
        });
        List<byte[]> uniq = new ArrayList<>();
        long last = -1;
        for (byte[] f : recs) { long c = u32(f, 11); if (uniq.isEmpty() || c != last) { uniq.add(f); last = c; } }
        long baseC = -1;
        double baseT = 0;
        for (byte[] f : uniq) {
            if (((f[32] & 0xff) | ((f[33] & 0xff) << 8)) == 500) { baseC = u32(f, 11); baseT = u32(f, 15) + ((f[19] & 0xff) | ((f[20] & 0xff) << 8)) / 32768.0; break; }
        }
        if (baseC < 0) return null;
        int nF = uniq.size(), total = 0;
        Reading r = new Reading();
        r.counter = new long[nF]; r.n = new int[nF]; r.q = new int[nF]; r.start = new int[nF]; r.ft = new double[nF]; r.contact = new double[nF];
        r.loI = new double[nF]; r.loQ = new double[nF]; r.loMag = new double[nF]; r.accel = new double[nF];
        Arrays.fill(r.accel, Double.NaN);
        for (int i = 0; i < nF; i++) { byte[] f = uniq.get(i); r.n[i] = Math.min(500, (f[32] & 0xff) | ((f[33] & 0xff) << 8)); total += r.n[i]; }
        r.counts = new double[total]; r.flags = new byte[total]; r.t = new double[total]; r.frameOf = new int[total];
        int s = 0;
        for (int i = 0; i < nF; i++) {
            byte[] f = uniq.get(i);
            long c = u32(f, 11);
            r.counter[i] = c;
            r.q[i] = f[21] & 0xff;
            r.ft[i] = baseT + (double) (c - baseC);
            r.start[i] = s;
            int m = Math.min(11, f[1534] & 0xff);
            if (m > 0) {
                double[] I = new double[m], Q = new double[m], M = new double[m];
                for (int j = 0; j < m; j++) {
                    I[j] = (f[1535 + 2 * j] & 0xff) | ((f[1536 + 2 * j] & 0xff) << 8);
                    Q[j] = (short) ((f[1557 + 2 * j] & 0xff) | ((f[1558 + 2 * j] & 0xff) << 8));
                    M[j] = Math.hypot(I[j], Q[j]);
                }
                r.loI[i] = median(I, m); r.loQ[i] = median(Q, m); r.loMag[i] = median(M, m);
            } else { r.loI[i] = Double.NaN; r.loQ[i] = Double.NaN; r.loMag[i] = Double.NaN; }
            int n = r.n[i], on = 0;
            double tEnd = r.ft[i] + 1.0;
            for (int k = 0; k < n; k++) {
                int o = 34 + 3 * k, b0 = f[o] & 0xff;
                int v = ((b0 & 3) << 16) | ((f[o + 1] & 0xff) << 8) | (f[o + 2] & 0xff);
                if (v >= (1 << 17)) v -= (1 << 18);
                byte fl = 0;
                if (((b0 >> 7) & 1) == 0) fl |= 1; else on++;
                if (((b0 >> 6) & 1) == 1) fl |= 2;
                if (Math.abs(v) >= RAIL_COUNTS) fl |= 4;
                r.counts[s] = v; r.flags[s] = fl; r.t[s] = tEnd - (n - k) * 0.002; r.frameOf[s] = i;
                s++;
            }
            r.contact[i] = on / (double) Math.max(1, n);
        }
        return r;
    }

    /** Per record: R18 accel step (g) of the R18 row whose time is the last one at or before the record's middle (record time + 0.5 s), when within 1.5 s (X12 s2_tab). */
    public static void setAccel(Reading r, double[] r18UnixS, double[] stepG) {
        if (r == null || r18UnixS == null || stepG == null) return;
        int m = Math.min(r18UnixS.length, stepG.length);
        for (int i = 0; i < r.frames(); i++) {
            double tm = r.ft[i] + 0.5;
            int j = upperBound(r18UnixS, m, tm) - 1;
            if (j >= 0 && j < m && Math.abs(r18UnixS[j] - tm) < 1.5) r.accel[i] = stepG[j];
        }
    }

    /**
     * Per record accel step from EcgR16Analyzer.Strip.r18StepG (index j = R18 time stamp - strip.startUnix, NaN = no R18 that second): the rows that exist are mapped as setAccel()
     * (X12 s2_tab: the last R18 row at or before the record's middle, within 1.5 s).
     */
    public static void setAccelFromStrip(Reading r, long startUnix, double[] r18StepG) {
        if (r == null || r18StepG == null) return;
        int m = 0;
        for (double v : r18StepG) if (!Double.isNaN(v)) m++;
        double[] ut = new double[m], g = new double[m];
        for (int j = 0, c = 0; j < r18StepG.length; j++) if (!Double.isNaN(r18StepG[j])) { ut[c] = startUnix + j; g[c] = r18StepG[j]; c++; }
        setAccel(r, ut, g);
    }

    /** Per record accel step (g) given by record counter. */
    public static void setAccelByCounter(Reading r, long[] counters, double[] stepG) {
        if (r == null || counters == null || stepG == null) return;
        java.util.HashMap<Long, Double> m = new java.util.HashMap<>();
        for (int i = 0; i < Math.min(counters.length, stepG.length); i++) m.put(counters[i], stepG[i]);
        for (int i = 0; i < r.frames(); i++) { Double v = m.get(r.counter[i]); if (v != null) r.accel[i] = v; }
    }

    /** Raw bad samples: contact off, fast recovery, or at the rail. */
    public static boolean[] rawBad(Reading r) {
        if (r == null) return new boolean[0];
        boolean[] b = new boolean[r.samples()];
        for (int i = 0; i < b.length; i++) b[i] = r.flags[i] != 0;
        return b;
    }

    /** Blanked samples: every raw-bad run widened by BLANK_BEFORE / BLANK_AFTER samples. */
    public static boolean[] blankMask(Reading r) {
        boolean[] bad = rawBad(r);
        int n = bad.length;
        boolean[] bl = new boolean[n];
        int i = 0;
        while (i < n) {
            if (!bad[i]) { i++; continue; }
            int j = i;
            while (j < n && bad[j]) j++;
            for (int k = Math.max(0, i - BLANK_BEFORE); k < Math.min(n, j + BLANK_AFTER); k++) bl[k] = true;
            i = j;
        }
        return bl;
    }

    /** The reading in counts with blanked samples replaced by straight lines between the nearest unblanked samples: the input of EcgR16Analyzer.peaks() for analyse(). */
    public static double[] blanked(Reading r) {
        if (r == null) return new double[0];
        return interp(r.counts, blankMask(r));
    }

    // ------------------------------------------------------------------ output

    public static final class Result {
        /** False: no reading, no record with 500 samples, or fewer than MIN_CLEAN_SAMPLES clean samples. Words are then POOR / NONE and the arrays empty. */
        public boolean valid;
        public String note = "";
        /** R-negative reading (the detector stream was turned over): no QT / QRS. */
        public boolean inverted;
        /** Beats (sample index into Reading.counts), ascending; after the search-back when it applied. */
        public int[] beats = new int[0];
        /** The beats as given to analyse() (sorted, de-duplicated): pass these again to re-run with R18 accel attached. */
        public int[] detected = new int[0];
        public boolean[] inserted = new boolean[0];
        /** Seconds from the reading's first sample. */
        public double[] beatT = new double[0];
        public int[] beatFrame = new int[0];
        /** Index on EcgR16Analyzer.Strip's sample grid: (record counter - first record counter) x 500 + sample within the record. */
        public int[] beatStrip = new int[0];
        public int[] state = new int[0];
        public String[] why = new String[0];
        public double[] tc = new double[0], emar = new double[0], dprevS = new double[0], dnextS = new double[0];
        public double[] noiseN = new double[0], wstepN = new double[0], accN = new double[0], ampRatio = new double[0];
        /** GOOD, no raw bad sample 3 s before or 0.5 s after: may enter the averaged beat (with averaging()). */
        public boolean[] morphOk = new boolean[0];
        /** Index k = the interval from beat k - 1 to beat k (k = 0: none, rrS NaN, rrState NO_RR). */
        public double[] rrS = new double[0];
        public int[] rrState = new int[0];
        public boolean[] hidden = new boolean[0], rhythmOk = new boolean[0], used = new boolean[0];
        public HiddenBeat.Result hiddenTest = new HiddenBeat.Result();
        /** Per record: 8-25 Hz noise between beats, 100 ms baseline step, 50 Hz amplitude (uV; NaN = not measured), and whether it holds a BAD beat (grey band). */
        public double[] frameNoiseUv = new double[0], frameWstepUv = new double[0], frameMainsUv = new double[0];
        public boolean[] frameBad = new boolean[0];
        /** 10 s segments j = [10 j, 10 j + 10) s from the first sample. HR side: intervals, used, GOOD; seg_hr_ok; seg_sqi (0-100, -1 = no interval). */
        public int nSeg;
        public int[] segRr = new int[0], segUsed = new int[0], segGood = new int[0], segSqi = new int[0];
        public boolean[] segHrOk = new boolean[0];
        /** Morphology side (full segments with >= 5 records only): exists, the gate's inputs and the gate (before the QT value). */
        public boolean[] segExists = new boolean[0], segQtOk = new boolean[0];
        public double[] segTcMin = new double[0], segNoiseMax = new double[0], segWstepMax = new double[0], segAmpDev = new double[0];
        public int[] segMorphBeats = new int[0];
        /** Reading. */
        public int nBeats, nRr, nUsed, nPairs, nGood, nGrey, nBad, nHidden, sqi;
        public double hrBpm = Double.NaN, rmssdMs = Double.NaN, hiddenShare, tcP10 = Double.NaN;
        public String hrTrust = W_POOR, rmssdTrust = W_NONE;
        /** Set by setSegmentQt(); null before. qtTrustSignal ignores the lead rule (used for repeat); qtTrust = NONE on an inverted reading. */
        public String qtTrust, qtTrustSignal;
        public double qtMs = Double.NaN, qtMadMs = Double.NaN;
        public int qtSegments;
        public List<String> reasons = new ArrayList<>();
        public boolean repeat, contactWeak;
        public double movementShare = Double.NaN, contactWeakShare = Double.NaN, loIMedian = Double.NaN, mainsUv = Double.NaN, noiseUv = Double.NaN;
        public int contactLossFrames, contactLossMoving;
        /** First and last record of the span with movement (s from the first sample; NaN = none). */
        public double movementFromS = Double.NaN, movementToS = Double.NaN;
        /** Gated search-back: applied, beats inserted, and the first pass's hidden share / HR (before insertion). */
        public boolean searchBack;
        public int insertedCount;
        public double hiddenShareFirst, hrBpmFirst = Double.NaN;

        public boolean has(String reason) { return reasons.contains(reason); }

        /** Intervals in ms, index i = the interval from beat i to beat i + 1 (length nRr): the input of NnFilter / charts. */
        public double[] rrMs() {
            double[] o = new double[nRr];
            for (int i = 0; i < nRr; i++) o[i] = rrS[i + 1] * 1000.0;
            return o;
        }

        /** Per interval of rrMs(): true when BAD (contact, shape, hidden beat, < 0.30 s or > 2.00 s). */
        public boolean[] rrBad() {
            boolean[] o = new boolean[nRr];
            for (int i = 0; i < nRr; i++) o[i] = rrState[i + 1] == BAD;
            return o;
        }

        /** Interval end times (s from the first sample), as EcgR16Analyzer.Result.rrTimeS. */
        public double[] rrTimeS() {
            double[] o = new double[nRr];
            for (int i = 0; i < nRr; i++) o[i] = beatT[i + 1];
            return o;
        }

        /** Run bounds for NnFilter (bounds[0] = 0, last = nRr): runs of non-BAD intervals, every BAD interval a run of its own. */
        public int[] nnBounds() {
            boolean[] bad = rrBad();
            int[] b = new int[2 * nRr + 2];
            int m = 0;
            b[m++] = 0;
            for (int i = 0; i < nRr; i++) {
                if (bad[i]) { if (b[m - 1] != i) b[m++] = i; b[m++] = i + 1; }
            }
            if (b[m - 1] != nRr) b[m++] = nRr;
            return Arrays.copyOf(b, m);
        }

        /** One line for the analysis log / reading notes. */
        public String toLog() {
            return String.format(java.util.Locale.US, "SQI valid=%b sqi=%d hr=%.1f hr_trust=%s rmssd=%.1f rmssd_trust=%s qt_trust=%s qt_signal=%s qt_segs=%d reasons=%s repeat=%b used=%d/%d bad=%d hidden=%.3f searchback=%b inserted=%d inverted=%b contact_weak=%b loI=%.0f",
                    valid, sqi, hrBpm, hrTrust, rmssdMs, rmssdTrust, qtTrust, qtTrustSignal, qtSegments, String.join("|", reasons), repeat, nUsed, nRr, nBad, hiddenShareFirst,
                    searchBack, insertedCount, inverted, contactWeak, loIMedian);
        }

        /**
         * The QT side of the trust words: segQtMs[j] = QT (ms) the caller measured on segment j's averaged beat (from beats with averaging() true, at least SEG_QT_MIN_BEATS; NaN = none).
         * Sets qtTrustSignal, qtTrust (NONE on an inverted reading), qtMs (median over gated segments; NaN when inverted), qtMadMs, qtSegments and repeat.
         */
        public void setSegmentQt(double[] segQtMs) {
            double[] v = new double[nSeg];
            int m = 0;
            if (segQtMs != null) for (int j = 0; j < Math.min(nSeg, segQtMs.length); j++) if (segQtOk[j] && !Double.isNaN(segQtMs[j])) v[m++] = segQtMs[j];
            qtSegments = m;
            double med = median(v, m);
            double[] d = new double[m];
            for (int i = 0; i < m; i++) d[i] = Math.abs(v[i] - med);
            qtMadMs = median(d, m);
            qtTrustSignal = (m >= QT_GOOD_SEG && qtMadMs <= QT_MAD_MS) ? W_GOOD : (m >= QT_FAIR_SEG ? W_FAIR : W_NONE);
            qtTrust = inverted ? W_NONE : qtTrustSignal;
            qtMs = inverted ? Double.NaN : med;
            repeat = repeatRule(hrTrust, qtTrustSignal, reasons);
        }

        /** Per beat: may enter the averaged beat (morphOk, in a gated morphology segment whose seg_sqi >= 50). */
        public boolean[] averaging() {
            boolean[] a = new boolean[beats.length];
            for (int k = 0; k < beats.length; k++) {
                int j = (int) Math.floor(beatT[k] / SEG_S);
                a[k] = morphOk[k] && j >= 0 && j < nSeg && segQtOk[j] && segSqi[j] >= SEG_BAD_SQI;
            }
            return a;
        }

        /** Beats (indices into beats) of segment j that may enter its averaged beat. */
        public int[] segmentBeats(int j) {
            boolean[] a = averaging();
            int[] out = new int[beats.length];
            int c = 0;
            for (int k = 0; k < beats.length; k++) if (a[k] && (int) Math.floor(beatT[k] / SEG_S) == j) out[c++] = k;
            return Arrays.copyOf(out, c);
        }
    }

    static boolean repeatRule(String hrTrust, String qtTrustSignal, List<String> reasons) {
        if (W_POOR.equals(hrTrust)) return true;
        return W_NONE.equals(qtTrustSignal) && (reasons.contains(MOVEMENT) || reasons.contains(POOR_CONTACT) || reasons.contains(MUSCLE_NOISE) || reasons.contains(MAINS));
    }

    // ------------------------------------------------------------------ analysis

    /** analyse(r, beats, true, FLOOR_FRAC): beats = EcgR16Analyzer.peaks(blanked(r)) (the whole reading, not per run). */
    public static Result analyse(Reading r, int[] beats) { return analyse(r, beats, true, FLOOR_FRAC); }

    /**
     * @param r the reading (fromRecords); null gives an invalid Result
     * @param beats beat sample indices into r.counts (any order; out-of-range and duplicate indices dropped)
     * @param searchBack apply the gated search-back (HiddenBeat) and analyse again with the inserted beats
     * @param floorFrac detector-floor fraction for the energy margin's threshold (EcgR16Analyzer.FLOOR_FRAC, 0.10 in 0.109.0; X12 ran 0)
     */
    public static Result analyse(Reading r, int[] beats, boolean searchBack, double floorFrac) {
        Core c = Core.prepare(r, floorFrac);
        if (c == null) {
            Result e = new Result();
            e.note = r == null ? "no reading" : (r.samples() == 0 || r.frames() == 0 ? "no samples" : r.samples() > MAX_SAMPLES ? "longer than 20 min: not checked" : "too little clean signal");
            e.repeat = true;
            return e;
        }
        int[] pk = clean(beats, c.n);
        Result first = c.run(pk);
        first.detected = pk;
        first.hiddenShareFirst = first.hiddenShare;
        first.hrBpmFirst = first.hrBpm;
        if (!searchBack || !first.hiddenTest.gate()) return first;
        int[] add = HiddenBeat.inserts(pk, first.hiddenTest);
        if (add.length == 0) return first;
        int[] all = HiddenBeat.searchBack(pk, first.hiddenTest);
        Result second = c.run(all);
        second.searchBack = true;
        second.insertedCount = add.length;
        second.inserted = new boolean[all.length];
        for (int k = 0, j = 0; k < all.length; k++) { while (j < add.length && add[j] < all[k]) j++; second.inserted[k] = j < add.length && add[j] == all[k]; }
        second.detected = pk;
        second.hiddenShareFirst = first.hiddenShare;
        second.hrBpmFirst = first.hrBpm;
        if (first.has(MISSED_BEATS) && !second.has(MISSED_BEATS)) second.reasons.add(MISSED_BEATS);
        second.repeat = repeatRule(second.hrTrust, second.qtTrustSignal, second.reasons);
        return second;
    }

    static int[] clean(int[] beats, int n) {
        if (beats == null) return new int[0];
        int[] b = beats.clone();
        Arrays.sort(b);
        int c = 0;
        for (int i = 0; i < b.length; i++) if (b[i] >= 0 && b[i] < n && (c == 0 || b[i] != b[c - 1])) b[c++] = b[i];
        return Arrays.copyOf(b, c);
    }

    /** Everything that does not depend on the beat list. */
    static final class Core {
        Reading rd;
        int n, nF;
        boolean[] bad, blank;
        double[] x, xi, y, e, thr, nz, wd;
        boolean inverted;
        int[] braw;
        double[] mains, wstep;
        int first3;

        static Core prepare(Reading r, double floorFrac) {
            if (r == null || r.samples() == 0 || r.frames() == 0 || r.samples() > MAX_SAMPLES) return null;
            Core c = new Core();
            c.rd = r; c.n = r.samples(); c.nF = r.frames();
            c.bad = rawBad(r);
            c.blank = blankMask(r);
            int good = 0;
            for (boolean b : c.blank) if (!b) good++;
            if (good < MIN_CLEAN_SAMPLES) return null;
            c.x = new double[c.n];
            for (int i = 0; i < c.n; i++) c.x[i] = r.counts[i] * UV_PER_COUNT;
            c.xi = interp(c.x, c.blank);
            c.y = filtfilt520(c.xi);
            int n = c.n;
            double hi = percentile(c.y, 0, n, 99.5), lo = -percentile(c.y, 0, n, 0.5);
            c.inverted = lo > hi;
            if (c.inverted) for (int i = 0; i < n; i++) c.y[i] = -c.y[i];
            c.e = new double[n];
            for (int i = 0; i < n; i++) c.e[i] = c.y[i] * c.y[i];
            int w = 5 * FS;
            double floor = 0;
            if (floorFrac > 0) {
                double[] blk = new double[(n + w - 1) / w];
                int nb = 0;
                for (int s = 0; s < n; s += w) blk[nb++] = percentile(c.e, s, Math.min(n, s + w), 99.5);
                floor = floorFrac * median(blk, nb);
            }
            c.thr = new double[n];
            for (int s = 0; s < n; s += w) {
                double t = Math.max(THR_FRAC * percentile(c.e, Math.max(0, s - w), Math.min(n, s + 2 * w), 99.5), floor);
                for (int i = s; i < Math.min(n, s + w); i++) c.thr[i] = t;
            }
            c.nz = sosfiltfilt(SOS_NOISE, c.xi);
            c.wd = sosfiltfilt(SOS_WANDER, c.xi);
            int nbad = 0;
            for (boolean b : c.bad) if (b) nbad++;
            c.braw = new int[nbad];
            for (int i = 0, j = 0; i < n; i++) if (c.bad[i]) c.braw[j++] = i;
            // per-record features that do not depend on the beats
            c.mains = new double[c.nF]; c.wstep = new double[c.nF];
            Arrays.fill(c.mains, Double.NaN); Arrays.fill(c.wstep, Double.NaN);
            c.first3 = Integer.MAX_VALUE;
            for (int i = 0; i < c.nF; i++) {
                if (r.n[i] > 0 && r.q[i] == Q_LOCK && c.first3 == Integer.MAX_VALUE) c.first3 = i;
                int a = r.start[i], b = a + r.n[i];
                if (b - a < FRAME_MIN_SAMPLES) continue;
                int clean = 0;
                for (int k = a; k < b; k++) if (!c.blank[k]) clean++;
                if (clean / (double) (b - a) > MAINS_MIN_CLEAN) c.mains[i] = goertzel(c.x, a, b, MAINS_HZ);
                if (b - a > 60) {
                    double mx = 0;
                    for (int k = a; k + WSTEP_LAG < b; k++) mx = Math.max(mx, Math.abs(c.wd[k + WSTEP_LAG] - c.wd[k]));
                    c.wstep[i] = mx;
                }
            }
            return c;
        }

        Result run(int[] pk) {
            Reading r = rd;
            Result o = new Result();
            o.valid = true;
            o.inverted = inverted;
            int nb = pk.length;
            o.beats = pk.clone();
            o.inserted = new boolean[nb];
            o.nBeats = nb;
            double t0 = r.t[0];
            long c0 = r.counter[0];
            o.beatT = new double[nb]; o.beatFrame = new int[nb]; o.beatStrip = new int[nb];
            for (int k = 0; k < nb; k++) {
                int p = pk[k], fi = r.frameOf[p];
                o.beatT[k] = r.t[p] - t0;
                o.beatFrame[k] = fi;
                o.beatStrip[k] = (int) ((r.counter[fi] - c0) * FS + (p - r.start[fi]));
            }
            // record noise (depends on the beat windows)
            boolean[] qmask = new boolean[n];
            for (int p : pk) for (int k = Math.max(0, p - NOISE_PRE); k < Math.min(n, p + NOISE_POST); k++) qmask[k] = true;
            double[] noise = new double[nF];
            Arrays.fill(noise, Double.NaN);
            for (int i = 0; i < nF; i++) {
                int a = r.start[i], b = a + r.n[i];
                if (b - a < FRAME_MIN_SAMPLES) continue;
                double ss = 0;
                int m = 0;
                for (int k = a; k < b; k++) if (!qmask[k] && !blank[k]) { ss += nz[k] * nz[k]; m++; }
                if (m >= NOISE_MIN_SAMPLES) noise[i] = Math.sqrt(ss / m);
            }
            o.frameNoiseUv = noise; o.frameWstepUv = wstep.clone(); o.frameMainsUv = mains.clone();
            // shape: template correlation against the median beat
            double[] tmpl = HiddenBeat.template(y, pk);
            o.tc = new double[nb];
            Arrays.fill(o.tc, Double.NaN);
            if (tmpl != null) for (int k = 0; k < nb; k++) { int p = pk[k]; if (p - HiddenBeat.HALF >= 0 && p + HiddenBeat.HALF < n) o.tc[k] = HiddenBeat.pearson(y, p - HiddenBeat.HALF, tmpl); }
            // energy margin, distance to raw bad samples, beat height ratio
            o.emar = new double[nb]; o.dprevS = new double[nb]; o.dnextS = new double[nb]; o.ampRatio = new double[nb];
            double[] amp = new double[nb];
            for (int k = 0; k < nb; k++) amp[k] = Math.abs(y[pk[k]]);
            double[] buf = new double[21];
            for (int k = 0; k < nb; k++) {
                int p = pk[k];
                double mx = Double.NEGATIVE_INFINITY;
                for (int i = Math.max(0, p - 10); i < Math.min(n, p + 11); i++) mx = Math.max(mx, e[i]);
                o.emar[k] = mx / Math.max(thr[p], 1e-9);
                int j = lowerBound(braw, p);
                o.dprevS[k] = j > 0 ? Math.min((p - braw[j - 1]) / (double) FS, 99.0) : 99.0;
                o.dnextS[k] = j < braw.length ? Math.min((braw[j] - p) / (double) FS, 99.0) : 99.0;
                int lo = Math.max(0, k - 10), hi = Math.min(nb, k + 11), m = 0;
                for (int i = lo; i < hi; i++) buf[m++] = amp[i];
                o.ampRatio[k] = amp[k] / (median(buf, m) + 1e-9);
            }
            // beat state
            o.state = new int[nb]; o.why = new String[nb];
            o.noiseN = new double[nb]; o.wstepN = new double[nb]; o.accN = new double[nb];
            for (int k = 0; k < nb; k++) {
                int fi = o.beatFrame[k], lo = Math.max(0, fi - 1), hi = Math.min(nF, fi + 2);
                o.noiseN[k] = nanMax(noise, lo, hi); o.wstepN[k] = nanMax(wstep, lo, hi); o.accN[k] = nanMax(r.accel, lo, hi);
                int q = r.q[fi];
                boolean contactBad = o.dprevS[k] < BAD_BEFORE_S || o.dnextS[k] < BAD_AFTER_S || r.loI[fi] > LO_I_BAD || r.loMag[fi] > LO_MAG_BAD || q == 0;
                boolean shapeBad = Double.isNaN(o.tc[k]) || o.tc[k] < TC_BAD;
                if (contactBad || shapeBad) { o.state[k] = BAD; o.why[k] = contactBad ? WHY_CONTACT : WHY_SHAPE; continue; }
                String g = o.tc[k] < TC_GREY ? WHY_SHAPE
                        : o.noiseN[k] > NOISE_GREY_UV ? WHY_NOISE
                        : (o.wstepN[k] > WSTEP_GREY_UV || o.accN[k] > ACC_GREY_G) ? WHY_MOVEMENT
                        : o.emar[k] < EMAR_GREY ? WHY_WEAK
                        : (fi >= first3 && q < Q_LOCK) ? WHY_STRAP_Q : "";
                o.state[k] = g.isEmpty() ? GOOD : GREY;
                o.why[k] = g;
            }
            // hidden beats
            o.hiddenTest = HiddenBeat.test(y, pk, blank, tmpl);
            o.hidden = o.hiddenTest.hidden;
            o.nHidden = o.hiddenTest.count;
            o.hiddenShare = o.hiddenTest.share();
            // intervals
            o.rrS = new double[nb]; o.rrState = new int[nb]; o.rhythmOk = new boolean[nb]; o.used = new boolean[nb];
            if (nb > 0) { o.rrS[0] = Double.NaN; o.rrState[0] = NO_RR; }
            for (int k = 1; k < nb; k++) {
                o.rrS[k] = r.t[pk[k]] - r.t[pk[k - 1]];
                boolean rb = o.state[k - 1] == BAD || o.state[k] == BAD || o.hidden[k] || o.rrS[k] < RR_MIN_S || o.rrS[k] > RR_MAX_S;
                o.rrState[k] = rb ? BAD : Math.max(o.state[k - 1], o.state[k]);
            }
            double[] nbuf = new double[4];
            for (int k = 1; k < nb; k++) {
                int m = 0;
                for (int j = Math.max(1, k - 2); j < k; j++) nbuf[m++] = o.rrS[j];
                for (int j = k + 1; j < Math.min(nb, k + 3); j++) nbuf[m++] = o.rrS[j];
                double med = m > 0 ? median(nbuf, m) : o.rrS[k];
                o.rhythmOk[k] = Math.abs(o.rrS[k] - med) <= RHYTHM_TOL * med;
                o.used[k] = (o.rrState[k] == GOOD || o.rrState[k] == GREY) && o.rhythmOk[k];
            }
            o.morphOk = new boolean[nb];
            for (int k = 0; k < nb; k++) o.morphOk[k] = o.state[k] == GOOD && o.dprevS[k] >= MORPH_CLEAR_BEFORE_S && o.dnextS[k] >= MORPH_CLEAR_AFTER_S;
            o.frameBad = new boolean[nF];
            for (int k = 0; k < nb; k++) if (o.state[k] == BAD) o.frameBad[o.beatFrame[k]] = true;
            // reading counts, HR, RMSSD
            o.nRr = Math.max(0, nb - 1);
            double[] u = new double[nb];
            double sum2 = 0;
            for (int k = 1; k < nb; k++) {
                if (o.rrState[k] == GOOD) o.nGood++; else if (o.rrState[k] == GREY) o.nGrey++; else o.nBad++;
                if (o.used[k]) u[o.nUsed++] = o.rrS[k];
                if (k >= 2 && o.used[k] && o.used[k - 1]) { double d = (o.rrS[k] - o.rrS[k - 1]) * 1000.0; sum2 += d * d; o.nPairs++; }
            }
            if (o.nUsed >= 3) o.hrBpm = 60.0 / median(u, o.nUsed);
            if (o.nPairs >= 3) o.rmssdMs = Math.sqrt(sum2 / o.nPairs);
            o.sqi = (int) Math.rint(100.0 * o.nGood / Math.max(1, o.nRr));
            o.hrTrust = (o.nUsed >= HR_GOOD_N && o.nUsed >= HR_GOOD_SHARE * o.nRr) ? W_GOOD : (o.nUsed >= HR_FAIR_N ? W_FAIR : W_POOR);
            o.rmssdTrust = o.nPairs >= RM_GOOD_N ? W_GOOD : (o.nPairs >= RM_FAIR_N ? W_FAIR : W_NONE);
            {
                double[] tv = new double[nb];
                int m = 0;
                for (double v : o.tc) if (!Double.isNaN(v)) tv[m++] = v;
                if (m > 0) o.tcP10 = percentile(tv, 0, m, 10.0);
            }
            segments(o, t0);
            reasons(o, noise, t0);
            o.repeat = repeatRule(o.hrTrust, o.qtTrustSignal, o.reasons);
            return o;
        }

        void segments(Result o, double t0) {
            Reading r = rd;
            int nb = o.beats.length;
            int nMorph = (int) Math.floor((r.t[n - 1] - t0) / SEG_S);
            int nHr = 0;
            for (int k = 1; k < nb; k++) nHr = Math.max(nHr, (int) Math.floor(o.beatT[k] / SEG_S) + 1);
            int ns = Math.max(Math.max(nMorph, nHr), 0);
            o.nSeg = ns;
            o.segRr = new int[ns]; o.segUsed = new int[ns]; o.segGood = new int[ns]; o.segSqi = new int[ns]; o.segHrOk = new boolean[ns];
            o.segExists = new boolean[ns]; o.segQtOk = new boolean[ns]; o.segMorphBeats = new int[ns];
            o.segTcMin = new double[ns]; o.segNoiseMax = new double[ns]; o.segWstepMax = new double[ns]; o.segAmpDev = new double[ns];
            Arrays.fill(o.segTcMin, Double.NaN); Arrays.fill(o.segNoiseMax, Double.NaN); Arrays.fill(o.segWstepMax, Double.NaN); Arrays.fill(o.segAmpDev, Double.NaN);
            for (int k = 1; k < nb; k++) {
                int j = (int) Math.floor(o.beatT[k] / SEG_S);
                if (j < 0 || j >= ns) continue;
                o.segRr[j]++;
                if (o.used[k]) o.segUsed[j]++;
                if (o.rrState[k] == GOOD) o.segGood[j]++;
            }
            for (int j = 0; j < ns; j++) {
                o.segHrOk[j] = o.segUsed[j] >= SEG_HR_MIN_RR && o.segUsed[j] >= SEG_HR_MIN_SHARE * o.segRr[j];
                o.segSqi[j] = o.segRr[j] > 0 ? (int) Math.rint(100.0 * o.segGood[j] / o.segRr[j]) : -1;
            }
            for (int j = 0; j < Math.min(nMorph, ns); j++) {
                double a = t0 + j * SEG_S, b = t0 + (j + 1) * SEG_S;
                int nfr = 0;
                double nmax = Double.NaN, wmax = Double.NaN;
                for (int i = 0; i < nF; i++) {
                    double tm = r.ft[i] + 0.5;
                    if (!(tm >= a && tm < b && r.n[i] > 0)) continue;
                    nfr++;
                    nmax = nanMax2(nmax, o.frameNoiseUv[i]);
                    wmax = nanMax2(wmax, o.frameWstepUv[i]);
                }
                if (nfr < SEG_MIN_FRAMES) continue;
                o.segExists[j] = true;
                o.segNoiseMax[j] = nmax; o.segWstepMax[j] = wmax;
                double tmin = Double.NaN, ad = Double.NaN;
                for (int k = 0; k < nb; k++) {
                    double tb = r.t[o.beats[k]];
                    if (!(tb >= a && tb < b)) continue;
                    if (!Double.isNaN(o.tc[k])) tmin = Double.isNaN(tmin) ? o.tc[k] : Math.min(tmin, o.tc[k]);
                    double l = Math.abs(Math.log(o.ampRatio[k]));
                    if (!Double.isNaN(l)) ad = Double.isNaN(ad) ? l : Math.max(ad, l);
                    if (o.morphOk[k]) o.segMorphBeats[j]++;
                }
                o.segTcMin[j] = tmin; o.segAmpDev[j] = ad;
                o.segQtOk[j] = tmin >= SEG_QT_TC && nmax <= SEG_QT_NOISE_UV && wmax <= SEG_QT_WSTEP_UV && ad <= SEG_QT_AMPDEV;
            }
        }

        void reasons(Result o, double[] noise, double t0) {
            Reading r = rd;
            int fcMin = Integer.MAX_VALUE, fcMax = -1;
            for (int i = 0; i < nF; i++) if (r.n[i] == 500 && r.contact[i] >= FULL_CONTACT) { fcMin = Math.min(fcMin, i); fcMax = i; }
            int nSpan = 0, nMove = 0, nFull = 0, nWeak = 0;
            double[] ms = new double[nF], ns = new double[nF], li = new double[nF];
            int nms = 0, nns = 0, nli = 0;
            for (int i = 0; i < nF && fcMax >= 0; i++) {
                if (r.n[i] != 500 || i < fcMin + SPAN_SKIP_FRAMES || i > fcMax) continue;
                nSpan++;
                boolean mv = wstep[i] > WSTEP_GREY_UV || r.accel[i] > ACC_GREY_G;
                if (mv) {
                    nMove++;
                    double ts = r.ft[i] - t0;
                    if (Double.isNaN(o.movementFromS)) o.movementFromS = ts;
                    o.movementToS = ts + 1.0;
                }
                if (r.contact[i] < LOSS_CONTACT) { o.contactLossFrames++; if (r.accel[i] > MOVE_ACC_LOSS_G) o.contactLossMoving++; }
                if (r.contact[i] >= FULL_CONTACT) { nFull++; if (r.loI[i] >= CONTACT_WEAK_I) nWeak++; if (!Double.isNaN(r.loI[i])) li[nli++] = r.loI[i]; }
                if (!Double.isNaN(mains[i])) ms[nms++] = mains[i];
                if (!Double.isNaN(noise[i])) ns[nns++] = noise[i];
            }
            if (nSpan > 0) o.movementShare = nMove / (double) nSpan;
            if (nFull > 0) o.contactWeakShare = nWeak / (double) nFull;
            o.loIMedian = median(li, nli);
            o.mainsUv = median(ms, nms);
            o.noiseUv = median(ns, nns);
            o.contactWeak = o.contactWeakShare >= CONTACT_WEAK_SHARE;
            if (o.movementShare >= MOVE_SHARE || o.contactLossMoving > 0) o.reasons.add(MOVEMENT);
            if (o.contactLossFrames >= LOSS_FRAMES || o.contactWeak) o.reasons.add(POOR_CONTACT);
            if (o.mainsUv >= MAINS_UV) o.reasons.add(MAINS);
            if (o.noiseUv >= MUSCLE_UV) o.reasons.add(MUSCLE_NOISE);
            if (o.hiddenShare >= HiddenBeat.GATE_SHARE) o.reasons.add(MISSED_BEATS);
            if (o.tcP10 < ODD_TC_P10) o.reasons.add(ODD_BEATS);
        }
    }

    // ------------------------------------------------------------------ texts (X12/method.txt I)

    /** One sentence for a reason (null for an unknown reason). */
    public static String reasonText(String reason, Result r) {
        if (MOVEMENT.equals(reason)) {
            String at = (r != null && !Double.isNaN(r.movementFromS)) ? String.format(java.util.Locale.UK, " at %.0f-%.0f s", r.movementFromS, r.movementToS) : "";
            return "Movement" + at + ": hold the arm still on a table.";
        }
        if (POOR_CONTACT.equals(reason)) {
            String v = (r != null && !Double.isNaN(r.loIMedian) && r.contactWeak) ? String.format(java.util.Locale.UK, " (I %.0f vs your usual %.0f)", r.loIMedian, USUAL_I) : "";
            return "Contact weak" + v + ": press the fingertip flat on the clasp, moisten the skin.";
        }
        if (MAINS.equals(reason)) return "Mains hum: move away from chargers / cables.";
        if (MUSCLE_NOISE.equals(reason)) return "Muscle noise: relax the shoulder and hand.";
        if (MISSED_BEATS.equals(reason)) return "Small beats may have been missed: heart rate recomputed with them.";
        if (ODD_BEATS.equals(reason)) return "Some beats look unusual (movement or extra beats): the strap's verdict may be inconclusive.";
        return null;
    }

    /** "Please repeat the reading" + the top reason, or null when no repeat is needed. */
    public static String repeatText(Result r) {
        if (r == null || !r.repeat) return null;
        String[] order = {MOVEMENT, POOR_CONTACT, MUSCLE_NOISE, MAINS, MISSED_BEATS, ODD_BEATS};
        for (String s : order) if (r.has(s)) return "Please repeat the reading. " + reasonText(s, r);
        return "Please repeat the reading.";
    }

    // ------------------------------------------------------------------ maths

    /** EcgR16Analyzer.filtfilt: biquad high-pass 5 Hz then low-pass 20 Hz, each forward then backward from rest. */
    static double[] filtfilt520(double[] x) {
        boolean[] kinds = {false, true};
        double[] fcs = {5.0, 20.0};
        for (int i = 0; i < 2; i++) {
            double[][] c = coeffs(kinds[i], fcs[i]);
            x = biquad(x, c[0], c[1]);
            x = reverse(biquad(reverse(x), c[0], c[1]));
        }
        return x;
    }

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

    /** scipy.signal.sosfiltfilt (odd extension of 3 x (2 sections + 1) samples, steady-state initial conditions). Falls back to a plain forward-backward pass on very short input. */
    static double[] sosfiltfilt(double[][] sos, double[] x) {
        int n = x.length, ns = sos.length;
        if (n == 0) return new double[0];
        int zb = 0, za = 0;
        for (double[] s : sos) { if (s[2] == 0) zb++; if (s[5] == 0) za++; }
        int edge = 3 * (2 * ns + 1 - Math.min(zb, za));
        double[][] zi = sosfiltZi(sos);
        if (n <= edge) {
            double[] y = sosfilt(sos, x, zi, 0.0);
            return reverse(sosfilt(sos, reverse(y), zi, 0.0));
        }
        double[] ext = new double[n + 2 * edge];
        for (int i = 0; i < edge; i++) ext[i] = 2 * x[0] - x[edge - i];
        System.arraycopy(x, 0, ext, edge, n);
        for (int i = 0; i < edge; i++) ext[edge + n + i] = 2 * x[n - 1] - x[n - 2 - i];
        double[] y = sosfilt(sos, ext, zi, ext[0]);
        double[] rv = reverse(y);
        y = reverse(sosfilt(sos, rv, zi, rv[0]));
        return Arrays.copyOfRange(y, edge, edge + n);
    }

    /** Direct form II transposed, per section, states zi x x0 at the start (scipy sosfilt). */
    static double[] sosfilt(double[][] sos, double[] x, double[][] zi, double x0) {
        int ns = sos.length;
        double[][] z = new double[ns][2];
        for (int s = 0; s < ns; s++) { z[s][0] = zi[s][0] * x0; z[s][1] = zi[s][1] * x0; }
        double[] y = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double v = x[i];
            for (int s = 0; s < ns; s++) {
                double[] c = sos[s];
                double o = c[0] * v + z[s][0];
                z[s][0] = c[1] * v - c[4] * o + z[s][1];
                z[s][1] = c[2] * v - c[5] * o;
                v = o;
            }
            y[i] = v;
        }
        return y;
    }

    /** scipy.signal.sosfilt_zi for sections with a0 = 1. */
    static double[][] sosfiltZi(double[][] sos) {
        double[][] zi = new double[sos.length][2];
        double scale = 1.0;
        for (int s = 0; s < sos.length; s++) {
            double[] c = sos[s];
            double b0 = c[0], b1 = c[1], b2 = c[2], a1 = c[4], a2 = c[5];
            double B0 = b1 - a1 * b0, B1 = b2 - a2 * b0;
            double z0 = (B0 + B1) / (1 + a1 + a2), z1 = B1 - a2 * z0;
            zi[s][0] = scale * z0; zi[s][1] = scale * z1;
            scale *= (b0 + b1 + b2) / (1 + a1 + a2);
        }
        return zi;
    }

    /** 2 |sum (x - mean) h e^(-j 2 pi f i / FS)| / sum h over x[a .. b - 1], h = Hann (numpy.hanning). */
    static double goertzel(double[] x, int a, int b, double f) {
        int n = b - a;
        if (n < FRAME_MIN_SAMPLES) return Double.NaN;
        double mean = 0;
        for (int i = a; i < b; i++) mean += x[i];
        mean /= n;
        double re = 0, im = 0, ws = 0;
        for (int i = 0; i < n; i++) {
            double h = n == 1 ? 1.0 : 0.5 - 0.5 * Math.cos(2 * Math.PI * i / (n - 1));
            double s = (x[a + i] - mean) * h, ph = -2 * Math.PI * f * i / FS;
            re += s * Math.cos(ph); im += s * Math.sin(ph); ws += h;
        }
        return 2 * Math.sqrt(re * re + im * im) / ws;
    }

    /** numpy.interp of the unblanked samples over the blanked ones (edges held). */
    static double[] interp(double[] x, boolean[] blank) {
        int n = x.length;
        double[] o = x.clone();
        int prev = -1;
        int i = 0;
        while (i < n) {
            if (!blank[i]) { prev = i; i++; continue; }
            int j = i;
            while (j < n && blank[j]) j++;
            for (int k = i; k < j; k++) {
                if (prev < 0 && j >= n) o[k] = x[k];
                else if (prev < 0) o[k] = x[j];
                else if (j >= n) o[k] = x[prev];
                else { double sl = (x[j] - x[prev]) / (double) (j - prev); o[k] = sl * (k - prev) + x[prev]; }
            }
            i = j;
        }
        return o;
    }

    /** numpy percentile, linear, of v[from .. to - 1]. */
    static double percentile(double[] v, int from, int to, double p) {
        if (to <= from) return Double.NaN;
        double[] a = Arrays.copyOfRange(v, from, to);
        Arrays.sort(a);
        double pos = p / 100.0 * (a.length - 1);
        int f = (int) Math.floor(pos), c = Math.min(f + 1, a.length - 1);
        return a[f] + (a[c] - a[f]) * (pos - f);
    }

    static double median(double[] v, int m) {
        if (v == null || m <= 0) return Double.NaN;
        double[] s = Arrays.copyOf(v, m);
        Arrays.sort(s);
        return m % 2 == 1 ? s[m / 2] : (s[m / 2 - 1] + s[m / 2]) / 2.0;
    }

    static double nanMax(double[] v, int lo, int hi) {
        double m = Double.NaN;
        for (int i = lo; i < hi; i++) m = nanMax2(m, v[i]);
        return m;
    }

    static double nanMax2(double a, double b) {
        if (Double.isNaN(a)) return b;
        if (Double.isNaN(b)) return a;
        return Math.max(a, b);
    }

    /** First index with a[i] >= key. */
    static int lowerBound(int[] a, int key) {
        int lo = 0, hi = a.length;
        while (lo < hi) { int m = (lo + hi) >>> 1; if (a[m] < key) lo = m + 1; else hi = m; }
        return lo;
    }

    /** First index with a[i] > key among a[0 .. m - 1]. */
    static int upperBound(double[] a, int m, double key) {
        int lo = 0, hi = m;
        while (lo < hi) { int md = (lo + hi) >>> 1; if (a[md] <= key) lo = md + 1; else hi = md; }
        return lo;
    }
}
