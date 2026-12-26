package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (Q) wave boundaries (agent ECGDELIN options 1 + 2), report path only (s1; LiveMeasure keeps its 0.108.2 notes): P onset by SixWave.pBounds' slope walk from the table's own P peak (the 12 % walk from a line through the window ends ran into the T-P baseline; PR mean abs error LUDB lead I 21.1 -> 11.7 ms, QTDB lead 1 32.9 -> 11.6); the 12 % walk still gives pEdge (so pPresent is unchanged) and the P offset. T end: the tangent search stops 200 ms after the T peak and a tangent over 120 ms is refused (W1Port.TEND_SEARCH_N / TEND_MAX_EXTRAP_MS, SixWave.tEnd's limits).
// FILE VERSION 0.109.0 (3 Dec 2026, X7): fid() finds T before P; the T-end search stops at the next QRS onset - 20 ms and the P search starts after the previous T end (X9 step 1, STEP1_WINDOWS).

// FILE VERSION 0.7.2 (20 Oct): P wave in 10-beat blocks and PR drift (the PP question); 0.7.1 (20 Oct): every wave and segment of the averaged beat, with 95% ranges and accuracy gates; U wave (0.7.0); TP segment, ST vs TP, ST shape and area, Tp-Te, QTp and more QTc formulas (0.7.1)

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Segment measurement on the AVERAGED heartbeat of one recording. RESEARCH ONLY. Not a diagnosis.
 *
 * Measures: QRS onset and J point (slope thresholds), PR-segment baseline, Q/R/S heights, ST level at J+60 / J+80 ms and slope,
 * P wave (onset, peak, offset, PR interval, PR segment), T peak, T end (tangent plus 15 ms), QT, QTcF (Fridericia), QTcB (Bazett).
 * Each interval gets a 95% range from 200 bootstrap resamples of the beats and is flagged "ok" only when the range is within +-10 ms
 * (QT also needs the T wave at 8x the noise). P duration is not reported: its error was too large.
 *
 * Accuracy (PhysioNet QT Database, 104 annotated records, thresholds tuned on the odd records, scored on the even ones, 10 ms gate):
 * QRS duration median abs error 8 ms, PR 10 ms, QT 12 ms. About one accepted PR or QT value in four is off by more than 20 ms.
 * The test shows how the method behaves on annotated ECGs; it does not validate this strap's lead.
 */
public final class EcgSegments {

    private EcgSegments() {}

    public static final double DT = 2.0;                 // ms per sample at 500 Hz
    public static final double LOW = 0.04;               // "flat" = slope below 4% of the steepest QRS slope, for 3 samples
    public static final double PTHR = 0.12;              // P edges at 12% of the P height
    public static final double TEND_OFF_MS = 15.0;       // tangent T end plus this many ms (same as EcgIntervals)
    public static final double MAX_HALF_WIDTH_MS = 10.0;
    public static final double MIN_T_TO_NOISE = 8.0;
    public static final int BOOTSTRAPS = 200;

    public static final class Result {
        public boolean valid;
        public int beats;
        public double rrMs = Double.NaN, hrBpm = Double.NaN;
        public double rUv = Double.NaN, qUv = Double.NaN, sUv = Double.NaN;
        public double qrsOnMs = Double.NaN, qrsOffMs = Double.NaN, qrsMs = Double.NaN, qrsHwMs = Double.NaN;
        public boolean pPresent;
        public double pAmpUv = Double.NaN, pOnMs = Double.NaN, pPeakMs = Double.NaN, pOffMs = Double.NaN;
        public double prMs = Double.NaN, prHwMs = Double.NaN, prSegMs = Double.NaN;
        public double stJUv = Double.NaN, st60Uv = Double.NaN, st80Uv = Double.NaN, stSlopeUvPerMs = Double.NaN, st60SdUv = Double.NaN;
        public double tAmpUv = Double.NaN, tPeakMs = Double.NaN, tEndMs = Double.NaN, tOverR = Double.NaN;
        public double qtMs = Double.NaN, qtHwMs = Double.NaN, qtcFMs = Double.NaN, qtcFHwMs = Double.NaN, qtcBMs = Double.NaN;
        public double noiseUv = Double.NaN, tToNoise = Double.NaN;
        public boolean qrsOk, prOk, qtOk;
        /** The QT range is within EcgIntervals.QT_WIDE_MS (15 ms) though not within 10: shown only in an even, complete reading (EcgR16Analyzer.openQt155), then qtWideShown. */      // 0.155.0 SEGFIX
        public boolean qtWide, qtWideShown;      // 0.155.0 SEGFIX
        /** 0.109.0 (X7b-4): the signal-quality gate's reason when it turned qtOk (and on R-negative leads qrsOk) off; null otherwise. */
        public String sqiWhy;
        /** U wave: a small same-polarity bump after the T wave. uPresent only when it passes the peak, size and split-half checks. */
        public boolean uPresent;
        public double uAmpUv = Double.NaN, uPeakMs = Double.NaN, uAfterTEndMs = Double.NaN, uPromUv = Double.NaN;
        /** When not seen: why. uBumpUv = the mean of the averaged beat where the U wave sits (150 ms after the T end) above the two places 100 ms either side; uBumpSeUv = its error from the spread between beats; uMore = beats missing. */      // 0.155.0 SEGFIX
        public int uState = U_NONE, uMore; public double uBumpUv = Double.NaN, uBumpSeUv = Double.NaN;      // 0.155.0 SEGFIX
        // 0.7.1: TP segment (level against the PR baseline, flatness, window, duration when the P wave is clear), ST against the TP baseline, ST shape and area,
        // QRS shape numbers, Tp-Te / QTp, more QTc formulas. None of these except Tp-Te and the T peak has been validated against annotations.
        public double tpLevelUv = Double.NaN, tpFlatSdUv = Double.NaN, tpStartMs = Double.NaN, tpEndMs = Double.NaN, tpDurMs = Double.NaN;
        public double st60TpUv = Double.NaN, st80TpUv = Double.NaN, stAreaUvMs = Double.NaN;
        public String stShape = "";
        public double qrsAreaUvMs = Double.NaN, rPeakTimeMs = Double.NaN, rsRatio = Double.NaN;
        public double qtpMs = Double.NaN, tpeMs = Double.NaN, tpeOverQt = Double.NaN, qtOverRr = Double.NaN;
        public double qtcFraminghamMs = Double.NaN, qtcHodgesMs = Double.NaN, qtcRautaharjuMs = Double.NaN;
        // 0.7.2: the P wave cannot be timed beat by beat (single-beat noise is as large as the P wave), but it can be checked in averages of 10 beats.
        public int pBlocksTotal, pBlocksFound;                       // 0 total = the check could not run (heart rate too fast, or too few beats)
        public double pBlockLagSdMs = Double.NaN, ppDiffMs = Double.NaN;   // spread of the P timing between blocks; typical PP-minus-RR difference
        public double[] avg;            // mean beat in uV
        public int rIdx;                // index of the R peak in avg
        public boolean weighted;        // avg and the heights, T, ST, TP and U come from the weighted mean (WeightBeat); the QRS edges and the P start and end always from the plain mean      // 0.155.0 WEIGHTBEAT
        double[] bootQt, bootSt;        // the resampled QT and ST60 values, so EcgIntervals need not make the same 200 resamples again      // 0.155.0 WEIGHTBEAT
        public String note = "";
    }

    /** Fiducials of one beat (times in ms relative to the R peak, heights in uV relative to the PR-segment baseline). */
    static final class Fid {
        double r, q, s, base, qrsOn, qrsOff, qrsMs, stJ, st60, st80, stSlope;
        boolean hasP, pEdge;
        double pAmp = Double.NaN, pOn = Double.NaN, pPeak = Double.NaN, pOff = Double.NaN, pr = Double.NaN, prSeg = Double.NaN;
        boolean hasT;
        double tAmp = Double.NaN, tPeak = Double.NaN, tEnd = Double.NaN, qt = Double.NaN, tRel = Double.NaN;
    }

    // ---------------------------------------------------------------- helpers

    static double[] smooth(double[] b, int n) {              // centred moving average, zero padded like a 'same' convolution
        int half = n / 2;
        double[] o = new double[b.length];
        for (int i = 0; i < b.length; i++) {
            double s = 0;
            for (int k = -half; k <= half; k++) { int j = i + k; if (j >= 0 && j < b.length) s += b[j]; }
            o[i] = s / n;
        }
        return o;
    }

    static double[] gradient(double[] y, double dt) {
        int n = y.length;
        double[] g = new double[n];
        if (n < 2) return g;
        g[0] = (y[1] - y[0]) / dt;
        g[n - 1] = (y[n - 1] - y[n - 2]) / dt;
        for (int i = 1; i < n - 1; i++) g[i] = (y[i + 1] - y[i - 1]) / (2 * dt);
        return g;
    }

    /** first index, scanning from start by step, where mask holds for n consecutive samples (the first sample of that run); -1 if none. */
    static int consec(boolean[] mask, int start, int step, int n) {
        int k = start, run = 0, first = -1;
        while (k >= 0 && k < mask.length) {
            if (mask[k]) {
                run++;
                if (run == 1) first = k;
                if (run >= n) return first;
            } else run = 0;
            k += step;
        }
        return -1;
    }

    static double median(double[] a, int from, int to) {     // [from, to)
        double[] c = Arrays.copyOfRange(a, from, to);
        Arrays.sort(c);
        int m = c.length / 2;
        return c.length % 2 == 1 ? c[m] : 0.5 * (c[m - 1] + c[m]);
    }

    // ---------------------------------------------------------------- one beat

    /** b = mean beat (R positive), i0 = index of the R peak. Returns null if the QRS cannot be delineated. */
    static Fid fid(double[] b, int i0, double rrMs) { return fid(b, i0, rrMs, STEP1_WINDOWS); }

    // 0.155.0 WEIGHTBEAT begin
    /** Times of the QRS and the P edges on the plain mean, everything else on the weighted mean w of the same beats (w null = all on the plain mean).
     *  Checked on real readings: QRS and PR did not repeat better on the weighted mean, the heights, ST, T and QT did. */
    static Fid fid2(double[] plain, double[] w, int i0, double rrMs, boolean s1) {
        Fid p = fid(plain, i0, rrMs, s1); if (p == null || w == null) return p;
        Fid f = fid(w, i0, rrMs, s1, p); return f == null ? p : f;
    }
    // 0.155.0 WEIGHTBEAT end
    /** s1 = the X9 step 1 windows (false for the live path: LiveMeasure keeps the 0.108.2 notes, X7b-7). */
    // was: static Fid fid(double[] b, int i0, double rrMs, boolean s1) {      // 0.155.0 WEIGHTBEAT (was)
    static Fid fid(double[] b, int i0, double rrMs, boolean s1) { return fid(b, i0, rrMs, s1, null); }      // 0.155.0 WEIGHTBEAT
    static Fid fid(double[] b, int i0, double rrMs, boolean s1, Fid edge) {      // edge = the QRS start and end (and P start and end) to use, found on the plain mean of the same beats; null = found here      // 0.155.0 WEIGHTBEAT
        int n = b.length;
        double[] bs = smooth(b, 3);
        double[] d = gradient(bs, DT);
        double[] ad = new double[n];
        double smax = 0;
        for (int i = 0; i < n; i++) {
            ad[i] = Math.abs(d[i]);
            double t = (i - i0) * DT;
            if (t >= -80 && t <= 100 && ad[i] > smax) smax = ad[i];
        }
        if (!(smax > 0)) return null;
        boolean[] big = new boolean[n], lowm = new boolean[n];
        for (int i = 0; i < n; i++) { big[i] = ad[i] >= 0.25 * smax; lowm[i] = ad[i] < LOW * smax; }
        int firstSteep = -1, lastSteep = -1;
        for (int i = 0; i < n; i++) {
            double t = (i - i0) * DT;
            if (big[i] && t >= -100 && t <= 0 && firstSteep < 0) firstSteep = i;
            if (big[i] && t >= 0 && t <= 120) lastSteep = i;
        }
        if (firstSteep < 0 || lastSteep < 0) return null;
        // was: int onset = consec(lowm, firstSteep - 1, -1, 3);      // 0.155.0 WEIGHTBEAT (was)
        int onset = edge != null ? i0 + (int) Math.rint(edge.qrsOn / DT) : consec(lowm, firstSteep - 1, -1, 3);      // 0.155.0 WEIGHTBEAT
        if (onset < 0) return null;
        // was: int J = consec(lowm, lastSteep + 1, 1, 3);      // 0.155.0 WEIGHTBEAT (was)
        int J = edge != null ? i0 + (int) Math.rint(edge.qrsOff / DT) : consec(lowm, lastSteep + 1, 1, 3);      // 0.155.0 WEIGHTBEAT
        if (J < 0) return null;
        Fid f = new Fid();
        int bsA = Math.max(onset - 20, 0), bsE = Math.max(onset - 5, 1);
        if (bsE <= bsA) return null;
        f.base = median(b, bsA, bsE);
        f.r = b[i0] - f.base;
        double qm = Double.MAX_VALUE, sm = Double.MAX_VALUE;
        for (int i = onset; i <= i0; i++) qm = Math.min(qm, b[i]);
        for (int i = i0; i <= J && i < n; i++) sm = Math.min(sm, b[i]);
        f.q = qm - f.base; f.s = sm - f.base;
        f.qrsOn = (onset - i0) * DT; f.qrsOff = (J - i0) * DT; f.qrsMs = f.qrsOff - f.qrsOn;
        f.stJ = at(b, f.base, i0, f.qrsOff);
        f.st60 = at(b, f.base, i0, f.qrsOff + 60);
        f.st80 = at(b, f.base, i0, f.qrsOff + 80);
        f.stSlope = (f.st80 - at(b, f.base, i0, f.qrsOff + 20)) / 60.0;
        // T wave
        int lo = (int) Math.rint((f.qrsOff + 40) / DT) + i0;
        int hi = Math.min((int) Math.rint(Math.min(f.qrsOff + 420, 0.62 * rrMs) / DT) + i0, n - 5);
        if (hi - lo > 20) {
            double[] y = smooth(b, 5);
            for (int i = 0; i < n; i++) y[i] -= f.base;
            int ta = lo;
            for (int i = lo; i < hi; i++) if (Math.abs(y[i]) > Math.abs(y[ta])) ta = i;
            double tp = y[ta] < 0 ? -1 : 1;
            double[] yy = new double[n];
            for (int i = 0; i < n; i++) yy[i] = y[i] * tp;
            double[] dy = gradient(yy, DT);
            int zEnd = tEndSearchEnd(ta, n, i0, rrMs, f.qrsOn, s1), dd = ta;      // 0.109.0 (X7-15, X9 step 1): not past the next QRS onset - 20 ms
            for (int i = ta; i < zEnd; i++) if (dy[i] < dy[dd]) dd = i;
            // was: double tend = dy[dd] < 0 ? (dd - i0) * DT + yy[dd] / (-dy[dd]) + TEND_OFF_MS : Double.NaN;      // 0.149.0 Q (was)
            double tend = dy[dd] < 0 && !(s1 && yy[dd] / (-dy[dd]) > W1Port.TEND_MAX_EXTRAP_MS) ? (dd - i0) * DT + yy[dd] / (-dy[dd]) + TEND_OFF_MS : Double.NaN;      // 0.149.0 Q: a tangent over 120 ms is refused (report path)
            f.hasT = true;
            f.tAmp = y[ta]; f.tPeak = (ta - i0) * DT; f.tEnd = tend;
            f.qt = tend - f.qrsOn;
            f.tRel = f.r != 0 ? y[ta] / f.r : Double.NaN;
        }
        // P wave
        int a = pSearchStart(onset, i0, f.tEnd, rrMs, s1), z = onset - 10;      // 0.109.0 (X7-15, X9 step 1): after the previous beat's T end (T is now found first)
        if (z - a > 20) {
            int len = z - a + 1;
            double pLo = median(bs, a, a + 8), pHi = median(bs, z + 1 - 8, z + 1);
            double[] p = new double[len];
            for (int k = 0; k < len; k++) p[k] = bs[a + k] - (pLo + (pHi - pLo) * k / (len - 1.0));
            int pk = 0;
            for (int k = 0; k < len; k++) if (Math.abs(p[k]) > Math.abs(p[pk])) pk = k;
            double pa = Math.abs(p[pk]);
            double pol = p[pk] < 0 ? -1 : 1;
            double thr = PTHR * pa;
            int l = pk;
            while (l > 0 && Math.abs(p[l]) > thr) l--;
            int rr = pk;
            while (rr < len - 1 && Math.abs(p[rr]) > thr) rr++;
            int on149 = s1 ? SixWave.pBounds(SixWave.smooth(b, 4), a + pk, onset)[0] : -1;      // 0.149.0 Q: P onset by SixWave's slope walk on the same beat, from this P peak and QRS onset (ECGDELIN option 1); -1 = not found: the 12 % walk as before
            f.hasP = true;
            f.pAmp = pol * pa;
            // was: f.pOn = (a + l - i0) * DT; f.pPeak = (a + pk - i0) * DT; f.pOff = (a + rr - i0) * DT;      // 0.149.0 Q (was)
            f.pOn = ((on149 >= 0 ? on149 : a + l) - i0) * DT; f.pPeak = (a + pk - i0) * DT; f.pOff = (a + rr - i0) * DT;      // 0.149.0 Q: the slope walk's onset; P peak and P offset (12 % walk) unchanged
            f.pr = f.qrsOn - f.pOn; f.prSeg = f.qrsOn - f.pOff;
            f.pEdge = (l == 0 || rr == len - 1);
            if (edge != null && edge.hasP) { f.pOn = edge.pOn; f.pOff = edge.pOff; f.pr = edge.pr; f.prSeg = edge.prSeg; f.pEdge = edge.pEdge; }      // 0.155.0 WEIGHTBEAT
        }
        return f;
    }

    /** 0.109.0 (X7-15, X9 step 1 = X3 M2): window fixes only. X9 R-X9-1 (registered, LabD TEST) with the rest of N2; step 1 alone has no precision cost (X9/method.txt);
     *  X3 SKIN SIM: QT at 120 bpm 588 -> 343 ms (envelope 342), PR within 15 ms 30 -> 36 of 38; on his heart (no reading at 79 bpm or more, K7) no change. false = 0.108 windows. */
    static final boolean STEP1_WINDOWS = true;

    /** End (exclusive) of the T-end tangent search: ta + 150 samples, the window end, and (STEP1) the next beat's QRS onset - 20 ms = i0 + (RR + qrsOn - 20) / DT. */
    static int tEndSearchEnd(int ta, int n, int i0, double rrMs, double qrsOnMs, boolean s1) {
        int z = Math.min(ta + 150, n - 2);
        if (s1 && rrMs > 0 && !Double.isNaN(qrsOnMs)) z = Math.min(z, i0 + (int) Math.rint((rrMs + qrsOnMs - 20) / DT));
        if (s1) z = Math.min(z, ta + W1Port.TEND_SEARCH_N);      // 0.149.0 Q: and not past 200 ms after the T peak (ECGDELIN option 2, as W1Port.delin)
        return Math.max(z, ta + 1);
    }

    /** Start of the P search: onset - 160 samples and (STEP1) 10 ms after the previous beat's T end = i0 + (tEnd - RR) / DT + 5. */
    static int pSearchStart(int onset, int i0, double tEndMs, double rrMs, boolean s1) {
        int a = Math.max(onset - 160, 0);
        if (s1 && rrMs > 0 && !Double.isNaN(tEndMs)) a = Math.max(a, i0 + (int) Math.rint((tEndMs - rrMs) / DT) + 5);
        return a;
    }

    static double at(double[] b, double base, int i0, double ms) {
        int k = (int) Math.rint(ms / DT) + i0;
        return k >= 0 && k < b.length ? b[k] - base : Double.NaN;
    }

    // ---------------------------------------------------------------- one recording

    static double[] meanOf(List<double[]> ws, int[] pick) {
        int len = ws.get(0).length, n = pick == null ? ws.size() : pick.length;
        double[] m = new double[len];
        for (int g = 0; g < n; g++) {
            double[] w = ws.get(pick == null ? g : pick[g]);
            for (int j = 0; j < len; j++) m[j] += w[j];
        }
        for (int j = 0; j < len; j++) m[j] /= n;
        return m;
    }

    /** beats = the beats that passed the shape gate (R positive, R at index pre); rrS = median RR in seconds; noiseUv from the odd/even split. */
    public static Result measure(List<double[]> beats, double rrS, double noiseUv, int pre) { return measure(beats, rrS, noiseUv, pre, STEP1_WINDOWS); }

    // was: public static Result measure(List<double[]> beats, double rrS, double noiseUv, int pre, boolean s1) {      // 0.155.0 WEIGHTBEAT (was)
    public static Result measure(List<double[]> beats, double rrS, double noiseUv, int pre, boolean s1) { return measure(beats, rrS, noiseUv, pre, s1, true); }      // 0.155.0 WEIGHTBEAT
    /** ranges false = no resamples: no 95 % ranges and nothing "ok" (used where only the heights are taken). */      // 0.155.0 WEIGHTBEAT
    static Result measure(List<double[]> beats, double rrS, double noiseUv, int pre, boolean s1, boolean ranges) {      // 0.155.0 WEIGHTBEAT
        Result r = new Result();
        if (beats == null || beats.size() < 10 || !(rrS > 0.3)) { r.note = "too few beats"; return r; }
        r.beats = beats.size();
        r.rrMs = rrS * 1000.0; r.hrBpm = 60.0 / rrS; r.noiseUv = noiseUv;
        // was: double[] avg = meanOf(beats, null);      // 0.155.0 WEIGHTBEAT (was)
        final WeightBeat wb = s1 ? new WeightBeat(beats, pre, r.rrMs) : null; final WeightBeat.Work wk = wb == null ? null : wb.work(beats.size()); final double[] plain = meanOf(beats, null), avg = wb == null ? plain : wb.mean();      // 0.155.0 WEIGHTBEAT
        int ri = pre;
        // was: for (int i = Math.max(pre - 12, 0); i <= Math.min(pre + 12, avg.length - 1); i++) if (avg[i] > avg[ri]) ri = i;      // 0.155.0 WEIGHTBEAT (was)
        for (int i = Math.max(pre - 12, 0); i <= Math.min(pre + 12, avg.length - 1); i++) if (plain[i] > plain[ri]) ri = i;      // 0.155.0 WEIGHTBEAT
        r.avg = avg; r.rIdx = ri;
        r.weighted = wb != null;      // 0.155.0 WEIGHTBEAT
        // was: Fid f = fid(avg, ri, r.rrMs, s1);      // 0.155.0 WEIGHTBEAT (was)
        Fid f = fid2(plain, wb == null ? null : avg, ri, r.rrMs, s1);      // 0.155.0 WEIGHTBEAT
        if (f == null) { r.note = "QRS not delineated"; return r; }
        r.valid = true;
        r.rUv = f.r; r.qUv = f.q; r.sUv = f.s;
        r.qrsOnMs = f.qrsOn; r.qrsOffMs = f.qrsOff; r.qrsMs = f.qrsMs;
        r.stJUv = f.stJ; r.st60Uv = f.st60; r.st80Uv = f.st80; r.stSlopeUvPerMs = f.stSlope;
        r.pPresent = f.hasP && !f.pEdge && Math.abs(f.pAmp) >= Math.max(0.03 * f.r, 4.0 * noiseUv);
        if (r.pPresent) { r.pAmpUv = f.pAmp; r.pOnMs = f.pOn; r.pPeakMs = f.pPeak; r.pOffMs = f.pOff; r.prMs = f.pr; r.prSegMs = f.prSeg; }
        if (f.hasT) {
            r.tAmpUv = f.tAmp; r.tPeakMs = f.tPeak; r.tEndMs = f.tEnd; r.tOverR = f.tRel; r.qtMs = f.qt;
            r.qtcFMs = f.qt / Math.cbrt(rrS); r.qtcBMs = f.qt / Math.sqrt(rrS);
            r.tToNoise = noiseUv > 0 ? Math.abs(f.tAmp) / noiseUv : Double.NaN;
        }
        try { uWave(r, beats, f, r.rrMs, noiseUv, ri); } catch (RuntimeException e) { r.uPresent = false; }
        if (wb != null) try { uPlace(r, beats, wb.weights(), f, r.rrMs, ri); } catch (RuntimeException e) { r.uState = U_NONE; }      // 0.155.0 SEGFIX
        try { extras(r, f, r.rrMs, noiseUv, ri); } catch (RuntimeException e) { /* extras stay NaN */ }
        try { pBlocks(r, beats, r.rrMs, pre); } catch (RuntimeException e) { r.pBlocksTotal = 0; r.pBlocksFound = 0; }
        // bootstrap
        Random rng = new Random(12345L);
        double[] qrs = new double[BOOTSTRAPS], pr = new double[BOOTSTRAPS], qt = new double[BOOTSTRAPS], qtc = new double[BOOTSTRAPS], st = new double[BOOTSTRAPS];
        int nq = 0, np = 0, nt = 0, ns = 0;
        int[] pick = new int[beats.size()];
        // was: for (int b = 0; b < BOOTSTRAPS; b++) {      // 0.155.0 WEIGHTBEAT (was)
        for (int b = ranges ? 0 : BOOTSTRAPS; b < BOOTSTRAPS; b++) {      // 0.155.0 WEIGHTBEAT
            for (int i = 0; i < pick.length; i++) pick[i] = rng.nextInt(beats.size());
            double[] ba = meanOf(beats, pick);
            // was: Fid g = fid(ba, ri, r.rrMs, s1);      // 0.155.0 WEIGHTBEAT (was)
            Fid g = fid2(ba, wb == null ? null : wb.mean(pick, wk), ri, r.rrMs, s1);      // 0.155.0 WEIGHTBEAT
            if (g == null) continue;
            qrs[nq++] = g.qrsMs;
            st[ns++] = g.st60;
            if (g.hasP && !g.pEdge) pr[np++] = g.pr;
            if (g.hasT && !Double.isNaN(g.qt)) { qt[nt] = g.qt; qtc[nt] = g.qt / Math.cbrt(rrS); nt++; }
        }
        r.qrsHwMs = halfWidth(qrs, nq);
        r.prHwMs = r.pPresent ? halfWidth(pr, np) : Double.NaN;
        r.qtHwMs = halfWidth(qt, nt);
        r.qtcFHwMs = halfWidth(qtc, nt);
        if (ns >= 20) r.st60SdUv = sd(Arrays.copyOf(st, ns));
        r.bootQt = Arrays.copyOf(qt, nt); r.bootSt = Arrays.copyOf(st, ns);      // 0.155.0 WEIGHTBEAT
        r.qrsOk = nq >= 0.9 * BOOTSTRAPS && r.qrsHwMs <= MAX_HALF_WIDTH_MS;
        r.prOk = r.pPresent && np >= 0.9 * BOOTSTRAPS && r.prHwMs <= MAX_HALF_WIDTH_MS;
        r.qtOk = f.hasT && !Double.isNaN(r.qtMs) && nt >= 0.9 * BOOTSTRAPS && r.qtHwMs <= MAX_HALF_WIDTH_MS && r.tToNoise >= MIN_T_TO_NOISE;
        return r;
    }

    // ---------------------------------------------------------------- 0.7.1 extras

    static String stShape(double slope) {                 // slope in uV per ms (= mV per s)
        if (slope > 1.0) return "upsloping";
        if (slope >= 0.2) return "slowly upsloping";
        if (slope >= -0.2) return "flat";
        return "downsloping";
    }

    // 0.155.0 SEGFIX begin
    /** The quiet level before the P wave, against the PR level: the last 70 to 30 ms before P starts (P not found: 300 to 225 ms before R). It is read BEFORE this beat, where the average is not smeared by the changing gap.
     *  It must start at least TP_CLEAR_MS after the T end of the beat before, else there is no quiet stretch (a fast heart) and nothing is given. */
    static final double TP_FROM = 70.0, TP_TO = 30.0, TP_FAR = 300.0, TP_NEAR = 225.0, TP_CLEAR_MS = 60.0;
    static void tpLevel(Result r, Fid f, double[] y, double rrMs, int i0) {
        if (!f.hasT || Double.isNaN(f.tEnd) || !(rrMs > 0)) return;
        double free = f.tEnd - rrMs + TP_CLEAR_MS; boolean pOk = f.hasP && !f.pEdge;
        double a = pOk ? f.pOn - TP_FROM : -TP_FAR, b = pOk ? f.pOn - TP_TO : -TP_NEAR;
        int ia = (int) Math.rint(a / DT) + i0, ib = (int) Math.rint(b / DT) + i0;
        if (a < free || ia < 2 || ib - ia < 10 || ib > y.length) return;
        double m = 0; for (int k = ia; k < ib; k++) m += y[k]; m /= ib - ia;
        double v = 0; for (int k = ia; k < ib; k++) v += (y[k] - m) * (y[k] - m);
        r.tpLevelUv = median(y, ia, ib); r.tpFlatSdUv = Math.sqrt(v / (ib - ia)); r.tpStartMs = a; r.tpEndMs = b;
        r.tpDurMs = pOk ? rrMs + f.pOn - f.tEnd : Double.NaN;
        r.st60TpUv = f.st60 - r.tpLevelUv; r.st80TpUv = f.st80 - r.tpLevelUv;
    }
    // 0.155.0 SEGFIX end
    static void extras(Result r, Fid f, double rrMs, double noise, int i0) {
        double[] y = smooth(r.avg, 5);
        for (int i = 0; i < y.length; i++) y[i] -= f.base;
        // was: // TP segment: the flattest 40 ms between the T wave tail (and the U wave) and the next P wave      // 0.155.0 SEGFIX (was)
        // was: if (f.hasT && !Double.isNaN(f.tEnd)) {      // 0.155.0 SEGFIX (was)
            // was: double start = f.tEnd + 60.0;      // 0.155.0 SEGFIX (was)
            // was: if (r.uPresent && !Double.isNaN(r.uPeakMs)) start = Math.max(start, r.uPeakMs + 50.0);      // 0.155.0 SEGFIX (was)
            // was: boolean pOk = f.hasP && !f.pEdge;      // 0.155.0 SEGFIX (was)
            // was: double end = Math.min(pOk ? rrMs + f.pOn - 25.0 : rrMs - 260.0, 700.0);      // 0.155.0 SEGFIX (was)
            // was: if (end - start >= 60) {      // 0.155.0 SEGFIX (was)
                // was: int ia = (int) Math.rint(start / DT) + i0, ib = (int) Math.rint(end / DT) + i0;      // 0.155.0 SEGFIX (was)
                // was: double bestSd = Double.NaN, bestMed = Double.NaN;      // 0.155.0 SEGFIX (was)
                // was: for (int i = ia; i < ib - 20; i++) {      // 0.155.0 SEGFIX (was)
                    // was: double m = 0;      // 0.155.0 SEGFIX (was)
                    // was: for (int k = 0; k < 20; k++) m += y[i + k];      // 0.155.0 SEGFIX (was)
                    // was: m /= 20;      // 0.155.0 SEGFIX (was)
                    // was: double v = 0;      // 0.155.0 SEGFIX (was)
                    // was: for (int k = 0; k < 20; k++) v += (y[i + k] - m) * (y[i + k] - m);      // 0.155.0 SEGFIX (was)
                    // was: double sd = Math.sqrt(v / 20);      // 0.155.0 SEGFIX (was)
                    // was: if (Double.isNaN(bestSd) || sd < bestSd) { bestSd = sd; bestMed = median(y, i, i + 20); }      // 0.155.0 SEGFIX (was)
                // was: }      // 0.155.0 SEGFIX (was)
                // was: if (!Double.isNaN(bestSd)) {      // 0.155.0 SEGFIX (was)
                    // was: r.tpLevelUv = bestMed; r.tpFlatSdUv = bestSd; r.tpStartMs = start; r.tpEndMs = end;      // 0.155.0 SEGFIX (was)
                    // was: r.tpDurMs = pOk ? rrMs + f.pOn - f.tEnd : Double.NaN;      // 0.155.0 SEGFIX (was)
                    // was: r.st60TpUv = f.st60 - bestMed; r.st80TpUv = f.st80 - bestMed;      // 0.155.0 SEGFIX (was)
                // was: }      // 0.155.0 SEGFIX (was)
            // was: }      // 0.155.0 SEGFIX (was)
        // was: }      // 0.155.0 SEGFIX (was)
        tpLevel(r, f, y, rrMs, i0);      // the level just before this beat's P wave, not the flattest 40 ms after T, which was often the U wave      // 0.155.0 SEGFIX
        r.stShape = stShape(f.stSlope);
        int jk = (int) Math.rint(f.qrsOff / DT) + i0, ok = (int) Math.rint(f.qrsOn / DT) + i0;
        double sa = 0;
        for (int k = jk; k < jk + 41 && k < r.avg.length; k++) sa += r.avg[k] - f.base;
        r.stAreaUvMs = sa * DT;
        double qa = 0;
        for (int k = ok; k <= jk && k < r.avg.length; k++) qa += r.avg[k] - f.base;
        r.qrsAreaUvMs = qa * DT;
        r.rPeakTimeMs = -f.qrsOn;
        r.rsRatio = Math.abs(f.s) >= 10.0 ? f.r / Math.abs(f.s) : Double.NaN;
        if (f.hasT && !Double.isNaN(f.tEnd)) {
            double hr = 60000.0 / rrMs;
            r.qtpMs = f.tPeak - f.qrsOn;
            r.tpeMs = f.tEnd - f.tPeak;
            r.tpeOverQt = r.tpeMs / f.qt;
            r.qtOverRr = f.qt / rrMs;
            r.qtcFraminghamMs = f.qt + 154.0 * (1.0 - rrMs / 1000.0);
            r.qtcHodgesMs = f.qt + 1.75 * (hr - 60.0);
            r.qtcRautaharjuMs = f.qt * (120.0 + hr) / 180.0;
        }
    }

    // ---------------------------------------------------------------- 0.7.2: P wave in 10-beat blocks

    static final int PB_A = 150, PB_B = 37, PB_TL = 70, PB_MAXLAG = 15, PB_WIN = 100, PB_NOISE = 220, PB_BLOCK = 10;

    /** linear trend removed through the medians of the first and last 10 samples of b[from, to). */
    static double[] pbDetrend(double[] b, int from, int to) {
        int n = to - from;
        double lo = median(b, from, from + 10), hi = median(b, to - 10, to);
        double[] o = new double[n];
        for (int i = 0; i < n; i++) o[i] = b[from + i] - (lo + (hi - lo) * i / (n - 1.0));
        return o;
    }

    /** {best normalised correlation, lag in ms} of the template inside the 100-sample window, lag refined by a parabola through the peak. */
    static double[] pbEstimate(double[] w, double[] tpl, double tn) {
        int nl = 2 * PB_MAXLAG + 1;
        double[] cc = new double[nl];
        for (int k = 0; k < nl; k++) {
            int off = PB_MAXLAG + (k - PB_MAXLAG);
            double m = 0;
            for (int i = 0; i < PB_TL; i++) m += w[off + i];
            m /= PB_TL;
            double dot = 0, nn = 0;
            for (int i = 0; i < PB_TL; i++) { double v = w[off + i] - m; dot += v * tpl[i]; nn += v * v; }
            cc[k] = dot / (Math.sqrt(nn) * tn + 1e-9);
        }
        int kb = 0;
        for (int k = 1; k < nl; k++) if (cc[k] > cc[kb]) kb = k;
        double kk = kb;
        if (kb > 0 && kb < nl - 1) {
            double a = cc[kb - 1], b = cc[kb], d = cc[kb + 1], den = a - 2 * b + d;
            if (den != 0) kk = kb + 0.5 * (a - d) / den;
        }
        return new double[]{cc[kb], (kk - PB_MAXLAG) * DT};
    }

    static double percentile(double[] v, double pct) {
        double[] s = v.clone();
        Arrays.sort(s);
        double idx = pct / 100.0 * (s.length - 1);
        int lo = (int) Math.floor(idx), hi = (int) Math.ceil(idx);
        return s[lo] + (s[hi] - s[lo]) * (idx - lo);
    }

    /** Needs RR >= 860 ms (room for a quiet noise window between the T/U wave and the next P wave), at least 4 blocks of 10 beats and 40 noise windows. */
    static void pBlocks(Result r, List<double[]> beats, double rrMs, int i0) {
        int n = beats.size(), nb = n / PB_BLOCK;
        if (nb < 4 || rrMs < 860 || n < 40) return;
        int plen = PB_A - PB_B;
        double[][] pw = new double[n][], nw = new double[n][];
        for (int i = 0; i < n; i++) {
            double[] b = beats.get(i);
            pw[i] = pbDetrend(b, i0 - PB_A, i0 - PB_B);
            nw[i] = pbDetrend(b, i0 + PB_NOISE, i0 + PB_NOISE + PB_WIN);
        }
        double[] mean = new double[plen];
        for (double[] w : pw) for (int j = 0; j < plen; j++) mean[j] += w[j] / n;
        double[] tl = pbDetrend(mean, 0, plen);
        int c0 = (plen - PB_TL) / 2;
        double[] tpl = Arrays.copyOfRange(tl, c0, c0 + PB_TL);
        double tm = 0;
        for (double v : tpl) tm += v;
        tm /= PB_TL;
        double tn = 0;
        for (int i = 0; i < PB_TL; i++) { tpl[i] -= tm; tn += tpl[i] * tpl[i]; }
        tn = Math.sqrt(tn);
        double[] scores = new double[nb], lags = new double[nb];
        for (int k = 0; k < nb; k++) {
            double[] blk = new double[plen];
            for (int i = 0; i < PB_BLOCK; i++) for (int j = 0; j < plen; j++) blk[j] += pw[k * PB_BLOCK + i][j] / PB_BLOCK;
            int c0w = (plen - PB_WIN) / 2;
            double[] e = pbEstimate(Arrays.copyOfRange(blk, c0w, c0w + PB_WIN), tpl, tn);
            scores[k] = e[0]; lags[k] = e[1];
        }
        int nbn = n / PB_BLOCK;
        double[] nullb = new double[nbn];
        for (int k = 0; k < nbn; k++) {
            double[] blk = new double[PB_WIN];
            for (int i = 0; i < PB_BLOCK; i++) for (int j = 0; j < PB_WIN; j++) blk[j] += nw[k * PB_BLOCK + i][j] / PB_BLOCK;
            nullb[k] = pbEstimate(blk, tpl, tn)[0];
        }
        double thr;
        if (nbn >= 8) thr = percentile(nullb, 95);
        else { thr = nullb[0]; for (double v : nullb) thr = Math.max(thr, v); }
        int found = 0;
        double sum = 0, sq = 0;
        for (int k = 0; k < nb; k++) if (scores[k] > thr) { found++; sum += lags[k]; sq += lags[k] * lags[k]; }
        r.pBlocksTotal = nb; r.pBlocksFound = found;
        if (found > 3) {
            double m = sum / found;
            r.pBlockLagSdMs = Math.sqrt(Math.max(0, sq / found - m * m));
            r.ppDiffMs = 1.414 * r.pBlockLagSdMs;
        }
    }

    // ---------------------------------------------------------------- U wave

    public static final double U_PROM_K = 3.0, U_HALF_K = 2.0, U_MAX_REL_T = 0.6, U_MIN_PROM_UV = 5.0;

    /** scipy.signal.find_peaks(prominence=) on a whole array: local maxima (flat tops take the middle) with prominence >= minProm. Returns {index, prominence} pairs. */
    static java.util.List<double[]> peaksWithProminence(double[] x, double minProm) {
        java.util.List<double[]> out = new ArrayList<>();
        int i = 1, iMax = x.length - 1;
        while (i < iMax) {
            if (x[i - 1] < x[i]) {
                int ahead = i + 1;
                while (ahead < iMax && x[ahead] == x[i]) ahead++;
                if (x[ahead] < x[i]) {
                    int peak = (i + (ahead - 1)) / 2;
                    double leftMin = x[peak], rightMin = x[peak];
                    for (int k = peak; k >= 0 && x[k] <= x[peak]; k--) if (x[k] < leftMin) leftMin = x[k];
                    for (int k = peak; k <= iMax && x[k] <= x[peak]; k++) if (x[k] < rightMin) rightMin = x[k];
                    double prom = x[peak] - Math.max(leftMin, rightMin);
                    if (prom >= minProm) out.add(new double[]{peak, prom});
                    i = ahead;
                }
            }
            i++;
        }
        return out;
    }

    /** {amp, ms from R, prominence} of the most prominent peak in the U window of one (half-)average, or null. */
    static double[] uOne(double[] beat, Fid f, double rrMs, double promMin, int i0) {
        if (!f.hasT || Double.isNaN(f.tEnd)) return null;
        double tp = f.tAmp < 0 ? -1 : 1;
        double aMs = f.tEnd + 15.0, bMs = Math.min(Math.min(f.tEnd + 280.0, rrMs - 300.0), 650.0);
        if (bMs - aMs < 80) return null;
        int ia = (int) Math.rint(aMs / DT) + i0, ib = (int) Math.rint(bMs / DT) + i0;
        if (ib >= beat.length - 2 || ia - 10 < 0) return null;
        double[] y = smooth(beat, 5);
        for (int i = 0; i < y.length; i++) y[i] = (y[i] - f.base) * tp;
        double[] sub = Arrays.copyOfRange(y, ia - 10, ib + 1);
        double[] best = null;
        for (double[] pk : peaksWithProminence(sub, promMin)) {
            int p = (int) pk[0] + ia - 10;
            if (p >= ia && p <= ib - 2 && y[p] > 0 && (best == null || pk[1] > best[2])) best = new double[]{y[p], (p - i0) * DT, pk[1]};
        }
        return best;
    }

    // 0.155.0 SEGFIX begin
    /** U wave states: not checked / seen (the rule above, unchanged) / too noisy (uMore more beats) / a small bump, not sure / quiet enough and nothing there / the next P wave comes too soon. */
    static final int U_NONE = 0, U_SEEN = 1, U_NOISY = 2, U_MAYBE = 3, U_ABSENT = 4, U_FAST = 5;
    /** The usual U wave by this measure (7 uV, lead I; checked on real readings) and how many errors it must stand above zero to be found 4 times in 5 (3 + 0.84). */
    static final double U_USUAL_UV = 7.0, U_NEED = 3.84;
    /** The fixed-place check: no peak search, so noise cannot pose as a wave; it tells how much a longer reading would help. weights = the beats' weights behind r.avg. */
    static void uPlace(Result r, List<double[]> beats, double[] weights, Fid f, double rrMs, int i0) {
        if (!f.hasT || Double.isNaN(f.tEnd)) return;
        if (r.uPresent) { r.uState = U_SEEN; return; }
        int c = i0 + (int) Math.rint((f.tEnd - TEND_OFF_MS + 150.0) / DT), n = beats.size();
        if (c + 62 > i0 + (int) Math.rint((rrMs - 180.0) / DT) || c + 62 >= r.avg.length) { r.uState = U_FAST; return; }
        double pol = f.tAmp < 0 ? -1 : 1, m = 0, sw = 0; double[] u = new double[n];
        for (int i = 0; i < n; i++) {
            double[] b = beats.get(i); double s = 0; for (int j = c - 12; j <= c + 12; j++) s += b[j] - 0.5 * (b[j - 50] + b[j + 50]);
            u[i] = pol * s / 25.0; m += weights[i] * u[i]; sw += weights[i];
        }
        m /= sw; double q = 0; for (int i = 0; i < n; i++) q += weights[i] * weights[i] * (u[i] - m) * (u[i] - m);
        r.uBumpUv = m; r.uBumpSeUv = Math.sqrt(q) / sw * Math.sqrt(n / (n - 1.0));
        double need = U_USUAL_UV / U_NEED;
        if (r.uBumpSeUv > need) { r.uState = U_NOISY; r.uMore = (int) Math.ceil(n * (r.uBumpSeUv * r.uBumpSeUv / (need * need) - 1)); }
        else r.uState = m > 3 * r.uBumpSeUv ? U_MAYBE : U_ABSENT;
    }
    /** What stands in place of "seen, ...". Always starts with a plain word. */
    static String uWords(Result r) {
        switch (r.uState) {
            case U_NOISY: { int m = r.uMore <= 100 ? 10 * (int) Math.ceil(r.uMore / 10.0) : 50 * (int) Math.ceil(r.uMore / 50.0); return "too noisy to see: needs " + (m > 1000 ? "a much quieter reading" : "about " + m + " more beats like these"); }
            case U_MAYBE: return "maybe: a small bump in the right place, but not clear enough to be sure";
            case U_ABSENT: return "not seen, though the reading was quiet enough to show one of your usual size";
            case U_FAST: return "cannot be judged: the next beat comes too soon after the T wave";
            default: return "not seen";
        }
    }
    // 0.155.0 SEGFIX end
    static void uWave(Result r, List<double[]> beats, Fid f, double rrMs, double noise, int i0) {
        double promMin = Math.max(U_PROM_K * noise, U_MIN_PROM_UV);
        double[] u = uOne(r.avg, f, rrMs, promMin, i0);
        if (u == null) return;
        r.uAmpUv = u[0]; r.uPeakMs = u[1]; r.uPromUv = u[2];
        r.uAfterTEndMs = u[1] - f.tEnd;
        if (u[0] > U_MAX_REL_T * Math.abs(f.tAmp)) return;
        int n = beats.size();
        int[] odd = new int[(n + 1) / 2], even = new int[n / 2];
        for (int i = 0; i < n; i++) { if (i % 2 == 0) odd[i / 2] = i; else even[i / 2] = i; }
        // was: double[] u1 = uOne(meanOf(beats, odd), f, rrMs, U_HALF_K * noise, i0);      // 0.155.0 WEIGHTBEAT (was)
        double[] u1 = uOne(r.weighted ? WeightBeat.half(beats, 0, i0, rrMs) : meanOf(beats, odd), f, rrMs, U_HALF_K * noise, i0);      // 0.155.0 WEIGHTBEAT
        // was: double[] u2 = uOne(meanOf(beats, even), f, rrMs, U_HALF_K * noise, i0);      // 0.155.0 WEIGHTBEAT (was)
        double[] u2 = uOne(r.weighted ? WeightBeat.half(beats, 1, i0, rrMs) : meanOf(beats, even), f, rrMs, U_HALF_K * noise, i0);      // 0.155.0 WEIGHTBEAT
        r.uPresent = u1 != null && u2 != null && Math.abs(u1[1] - u[1]) <= 40 && Math.abs(u2[1] - u[1]) <= 40;
    }

    static double halfWidth(double[] v, int n) {
        if (n < 20) return Double.NaN;
        double[] q = Arrays.copyOf(v, n);
        Arrays.sort(q);
        double lo = q[(int) Math.floor(0.025 * (n - 1))], hi = q[(int) Math.ceil(0.975 * (n - 1))];
        return (hi - lo) / 2.0;
    }

    static double sd(double[] v) {
        double m = 0;
        for (double x : v) m += x;
        m /= v.length;
        double s = 0;
        for (double x : v) s += (x - m) * (x - m);
        return Math.sqrt(s / (v.length - 1));
    }
}
