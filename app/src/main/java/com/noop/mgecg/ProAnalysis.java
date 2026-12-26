package com.noop.mgecg;

// FILE VERSION 0.116.0 (6 Dec 2026): (1) polarity: one decision per reading as EcgR16Analyzer (5-20 Hz band, -p0.5 > p99.5 per clean segment, length-weighted), the whole trace turned over before the segment loop (Result.inverted; B on the wrist gave R 21-45 uV, T negative); the R17 comparison is turned with it.
// (2) the strap's first-order high-pass (EcgIntervals.STRAP_HP_FC_HZ, 0.40 Hz) is undone on every segment and on the PDF strip (StrapPole, 0.05 Hz pole in its place; the 0.5 Hz zero-phase high-pass / MCR baseline removes the DC): Result.proPoleHz = corner undone (0 = as recorded); held pulls T +20..+46 uV, QT +8..+17 ms, R +1..+2 %.
// (3) a clean segment starts at least 3 s after any second with a fast-recovery, railed or lead-off sample (was 0.5 s; overload recovery runs 2-9 s). (4) tags(r) and methodNote(r) for the reading notes and the PDF.
// (5) beats are still found, scored and timed on the trace as recorded (DETECT_AS_RECORDED: R-R, HRV and beat times as 0.115.0); only the averaged shape uses the undone pole. The quality-3 strip fills gaps (it could come out all NaN).
// FILE VERSION 0.45.1 (9 Nov 2026): QRS delineation back on the 40 Hz low-pass with a 4 % slope rule (was 5 %; 0.45.0 tried 100 Hz and 8 %): on 180 LUDB records (500 Hz, lead I, cardiologists' marks) 40 Hz / 4 % had the lowest error (QRS onset +1.4 ms mean, 9.2 MAE; offset -0.1, 9.5), 100 Hz / 8 % the highest (+8.8 / -10.9); the R wave width at 50 / 25 / 10 % of the peak stays on a 100 Hz trace.
// FILE VERSION 0.45.0 (8 Nov 2026): QRS delineation on a 100 Hz low-pass with the 8 % slope rule (was 40 Hz, 5 %) and the R wave width at 50 / 25 / 10 % of the peak (a); own beat selection by template correlation and amplitude instead of the strap's quality 3 (e);
// beat timing from a 25 Hz low-passed stream with parabolic apex (g); MCR v1 beat pipeline: median-cascade baseline for detection, rho scoring, split-pair merging, step windows (h, ProMcr); the 40 best beats per reading for the personal beat bank (d).
// FILE VERSION 0.23.0 (28 Oct 2026): the 500 Hz analysis behind the professional report: beats, mean beat, intervals with bootstrap confidence ranges, variability,
// bandwidth study (does the part above 40 Hz carry signal?). A Java port of the Python reference (mglib.py, analyse.py), tested against it on real readings. Pure Java.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.zip.CRC32;

final class ProAnalysis {
    private ProAnalysis() {}
    static final int FS = 500, PRE = 250, POST = 400, QW0 = PRE - 20, QW1 = PRE + 30;
    /** 0.54.0: the scale is ONE versioned setting (ScaleSetting; default 0.06358 = 1 V / (2^17 x total gain 120), decode log 161; 0.0621 before 0.53.0). Every analysis reads it here. */
    static double uv() { return ScaleSetting.uv(); }
    static final double UV_OLD = 0.0621;   // every microvolt figure stored before 0.53.0 used this
    static final boolean OWN_DEFAULT = true;                    // 0.45.0 (e): beats are chosen by template correlation and amplitude; false = the strap's quality-3 seconds only, as before. When the own selection leaves fewer than 30 beats (45 s guided runs: 9 of 66 real readings did on 9 Nov) analyse() runs the old selection instead and sets Result.oldSelection
    static final int QRS_LP_HZ = 40, QRS_W_LP_HZ = 100, QRS_MIN_BEATS = 100;     // 0.45.1: delineation on a 40 Hz low-pass (0.45.0 used 100 Hz, which was noisier and farther from the cardiologists on LUDB at 500 Hz); the R wave widths and nothing else use the 100 Hz trace
    static final double QRS_SLOPE = 0.04, QRS_SLOPE_ALT = 0.08;      // 0.45.1: 4 % (QT Database: 3-5 % agree best with the first cardiologist, 8 % is the farthest); the 8 % width stays as a second figure
    static final double[][] BANDS = {{0, 20}, {20, 40}, {40, 60}, {60, 80}, {80, 100}, {100, 130}, {130, 160}, {160, 200}, {200, 250}};

    static final class Iv {
        double sAmp = Double.NaN;      // 0.26.1: S-wave depth, the lowest point from the R apex to 80 ms after it, against the PR baseline
        double qrsOn, qrsOff, qrs, base, rAmp, st = Double.NaN, tAmp = Double.NaN, tPeak = Double.NaN, tEnd = Double.NaN, pAmp = Double.NaN, pPeak = Double.NaN, pOn = Double.NaN, pOff = Double.NaN, pr = Double.NaN, pDur = Double.NaN;
        double qrsAlt = Double.NaN;                                                      // 0.45.1: QRS width by the 8 % rule (the 0.45.0 figure)
        double qt = Double.NaN, qtcB = Double.NaN, qtcF = Double.NaN, qtcFr = Double.NaN; boolean qtValid;
        double rW50 = Double.NaN, rW25 = Double.NaN, rW10 = Double.NaN;      // 0.45.0 (a): width of the R wave (ms) at 50 / 25 / 10 % of its height above the PR baseline, on the 100 Hz low-passed average
        int nBeats; boolean qrsIndicative;                                   // beats in the average; the slope-rule QRS width is only indicative under QRS_MIN_BEATS beats
    }
    static final class Hrv {
        int n, removed; double meanRr, hr, sdnn, sdnnDetr, rmssd, pnn50, sd1, sd2, lf, hf, vlf, fpk;
        double[] rrAll; boolean[] keep; double[] psdF, psdP;
    }
    static final class Result {
        double t0; int seconds, beatsUsed, beatsTotal, cleanSeconds; int[] qcount = new int[4];
        // 0.24.0 conditions: warm-up, the strap's settling phase (status byte 22), contact impedance (real part), early seconds with data
        int firstQ3 = -1, settleEnd = -1, earlyUsable; double impI = Double.NaN, impIFirst10 = Double.NaN, impPoorShare = Double.NaN;
        // 0.25.0 detectors: record times, early beats, QT and ST per 20-beat window with their bootstrap uncertainty
        double[] recT; double[] earlyT = new double[0], earlyR1 = new double[0], earlyR2 = new double[0];
        double[] winT = new double[0], qtWin = new double[0], qtSig = new double[0], stWin = new double[0], stSig = new double[0];
        double qtSdAcross = Double.NaN, qtSigMean = Double.NaN, stSdAcross = Double.NaN, stSigMean = Double.NaN;
        ProDetect.Pat pat;       // set by the report maker from the stored optical records
        int motionDropped; boolean weighted; double nEff = Double.NaN;      // 0.26.1: seconds left out for wrist movement; noise-weighted mean beat and its effective beat count
        int strapHr = -1, strapHrv = -1, strapCode = -1, strapMask = 0;      // 0.27.1: + the strap's result code (byte 23) and unreadable reasons (byte 26) at its verdict
        double twaRms = Double.NaN, twaFloor = Double.NaN, twa95 = Double.NaN;      // 0.27.1: T-wave alternans (odd against even beats, ST-T) and its random-split noise floor   // 0.26.0: the strap's own average heart rate at the verdict (frame byte 27) and its HRV field at the end (bytes 29-30, a rolling RMSSD in ms)
        ProDetect.Opt opt;
        ProDetect.Bcg bcg; ProDetect.Gates gates;      // 0.27.1: wrist heartbeat in the motion sensors; the strap's per-second quality flags      // 0.25.3: green perfusion and the infrared near/far ratio
        String tag = "", hrvNote = ""; double[] rrT = new double[0]; Hrv hrvAll; boolean rateStep; ProDetect.Ex ex;      // 0.25.2: reading tag, steady-phase note, R-R times, the whole-reading variability when a steady phase is used, exercise
        int lifts; double[] liftStart = new double[0], liftLen = new double[0];      // 0.25.1: runs of 2 s or more with the electrodes open after the first contact (start second, length in s)
        double[] rrMs; Hrv hrv; Iv iv; double[][] ci = new double[10][];       // lo, hi per key (see CI_KEYS)
        double[] meanFull, meanLp40, sd; double noiseSingle, noiseMean;
        double[] snrAvg = new double[9], snrSingle = new double[9]; double splitQrs, splitCtl;
        double rFull, rLp40, r100, widthFull, widthLp40; double[] diff, diffSem;
        double nrmssdMedian = Double.NaN; double rrMin, rrMax;
        double[] stripY; int[] stripPeaks; double stripStartS;
        double[] r17Mean; double r17Lag = Double.NaN, r17Height = Double.NaN, r17Width = Double.NaN;      // the filtered 100 Hz stream (R17) around the same beats, on a 2 ms grid from -300 ms
        boolean oldSelection;                                                                         // 0.45.0: the own selection left under 30 beats, so the strap's quality-3 rule was used
        boolean inverted;                                                                             // 0.116.0: the lead was read inverted (strap polarity) and the trace turned over before measuring
        double proPoleHz;                                                                             // 0.116.0: the strap high-pass corner undone (Hz); 0 = the trace as recorded
        int mcrSteps, mcrMerged, mcrRejected, ownKept, ownDisturbed, ownNoisy, ownAmp, ownCorr;      // 0.45.0 (h): steps found, split pairs merged, detections under rho 0.6, and why beats were left out of the average
        double[][] bankBeats = new double[0][];                                                      // 0.45.0 (d): the 40 cleanest kept beats (full band, PRE + POST samples, uV), for the personal beat bank
        double[] r16Grid; double[] beatTimes;        // beat times (s from the start of the reading) from the 40 Hz low-passed signal with parabolic peak refinement; used to pair with the H10
    }
    static final String[] CI_KEYS = {"qrs", "pr", "qt", "qtcF", "qtcB", "pAmp", "rAmp", "tAmp", "st", "pDur"};

    // ---------------------------------------------------------------- loading
    static List<byte[]> frames(byte[] b) {
        List<byte[]> out = new ArrayList<>(); int i = 0;
        while (i + 12 <= b.length) {
            if ((b[i] & 0xFF) != 0xAA || b[i + 1] != 1) { i++; continue; }
            int ln = (b[i + 2] & 0xFF) | ((b[i + 3] & 0xFF) << 8); int e = i + ln + 8;
            if (e > b.length) break;
            out.add(Arrays.copyOfRange(b, i, e)); i = e;
        }
        return out;
    }
    static boolean crcOk(byte[] f) {
        CRC32 c = new CRC32(); c.update(f, 8, f.length - 12);
        long want = (f[f.length - 4] & 0xFFL) | ((f[f.length - 3] & 0xFFL) << 8) | ((f[f.length - 2] & 0xFFL) << 16) | ((f[f.length - 1] & 0xFFL) << 24);
        return c.getValue() == want;
    }

    // ---------------------------------------------------------------- the analysis
    /** Why analyse() returned null (shown by the Pro PDF button). */
    static volatile String why = "";

    /** 0.26.1: noise weighting of the mean beat, tested and left OFF: across 9 readings (odd against even beats) it did not make QRS, PR or QT
     *  more repeatable (median disagreement 2, 4, 1.9 ms weighted against 0, 2, 1.9 ms equal); it helped only the two short noisy morning readings. */
    static final boolean WEIGHTED = false;
    /** 0.116.0: turn an inverted lead over before measuring (one decision per reading, as EcgR16Analyzer). */
    static volatile boolean POLARITY = true;
    /** 0.116.0: undo the strap's first-order high-pass (EcgIntervals.STRAP_HP_FC_HZ) with StrapPole on the segments and the PDF strip. */
    static volatile boolean POLE_UNDO = true;
    /** 0.116.0: a clean segment starts this many seconds after a second with a fast-recovery, railed or lead-off sample (0.5 s before). */
    static volatile int FLAG_GUARD_S = 3;      // 0 = the 0.115.0 rule
    /** 0.116.0: find, score and time the beats on the trace as recorded; only the averaged shape uses the undone pole (false = everything on the undone trace, the audit's test copy). */
    static volatile boolean DETECT_AS_RECORDED = true;
    /** 0.116.0: the corner the next analysis will undo (Hz); 0 = none (switched off, or the scenario 'as recorded'). */
    static double poleNow() { double fc = EcgIntervals.STRAP_HP_FC_HZ; return POLE_UNDO && fc > StrapPole.NEW_FC_HZ ? fc : 0; }
    /** 0.116.0 (N6): the method tags of one Pro result, for the reading notes beside anything derived from it (so a trend can mark the step). */
    static java.util.Map<String, String> tags(Result r) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>(); if (r == null) return m;
        m.put("pro_pole_hz", String.format(java.util.Locale.US, "%.3f", r.proPoleHz)); m.put("pro_inverted", r.inverted ? "1" : "0"); return m;
    }
    /** 0.116.0: one line for the Pro PDF: the strap corner undone and, when set, the polarity. */
    static String methodNote(Result r) {
        if (r == null) return "";
        String s = r.proPoleHz > 0 ? String.format(java.util.Locale.UK, "Strap high-pass %.3f Hz undone (a 0.05 Hz pole in its place, then this report's 0.5 Hz zero-phase filter).", r.proPoleHz) : "Strap high-pass not undone (trace as recorded).";
        return r.inverted ? s + " Lead read inverted (strap polarity): the trace was turned over before measuring." : s;
    }
    static Result analyse(byte[] bin) { return analyse(bin, null); }

    /** 0.26.1: rejectUnix = strap seconds with heavy wrist rotation (from the stored motion record); they are left out of the clean stretches. */
    static Result analyse(byte[] bin, java.util.Set<Long> rejectUnix) {
        Result r = analyseMode(bin, rejectUnix, OWN_DEFAULT);
        if (r == null && OWN_DEFAULT && why.startsWith("only ") && why.contains("beats")) { Result r2 = analyseMode(bin, rejectUnix, false); if (r2 != null) { r2.oldSelection = true; return r2; } }
        return r;
    }

    private static Result analyseMode(byte[] bin, java.util.Set<Long> rejectUnix, final boolean own) {
        final boolean OWN_SELECTION = own;
        why = "";
        List<byte[]> fr = new ArrayList<>();
        List<byte[]> fr17 = new ArrayList<>();
        for (byte[] f : frames(bin)) { if (f.length == 1584 && crcOk(f)) fr.add(f); else if (f.length == 240 && crcOk(f)) fr17.add(f); }
        if (fr.size() < 20) { why = "only " + fr.size() + " live frames in the frame file (20 seconds are needed)"; return null; }
        Result R = new Result(); int sec = fr.size(); R.seconds = sec;
        double[] x = new double[sec * 500]; int[] q = new int[sec]; double[] recT = new double[sec]; boolean[] flagged = new boolean[sec];      // 0.116.0: a fast-recovery, railed or lead-off sample in the second
        for (int s = 0; s < sec; s++) {
            byte[] f = fr.get(s); int n = (f[32] & 0xFF) | ((f[33] & 0xFF) << 8); q[s] = f[21] & 0xFF; if (q[s] < 4) R.qcount[q[s]]++;
            recT[s] = u32(f, 15) + u16(f, 19) / 32768.0;
            if (s == 0) R.t0 = (f[15] & 0xFFL) | ((f[16] & 0xFFL) << 8) | ((f[17] & 0xFFL) << 16) | ((f[18] & 0xFFL) << 24);
            final double uvNow = uv();
            for (int k = 0; k < 500; k++) {
                double v = Double.NaN;
                if (k < n) {
                    int b0 = f[34 + 3 * k] & 0xFF, b1 = f[35 + 3 * k] & 0xFF, b2 = f[36 + 3 * k] & 0xFF; int r = ((b0 & 3) << 16) | (b1 << 8) | b2; if ((r & 0x20000) != 0) r -= 0x40000;
                    if ((b0 & 0x80) != 0 && (b0 & 0x40) == 0 && Math.abs(r) < 126900) v = r * uvNow; else flagged[s] = true;
                }
                x[s * 500 + k] = v;
            }
        }
        R.cleanSeconds = R.qcount[3];
        { int vIdx = -1; for (int s = 0; s < sec; s++) { byte[] f = fr.get(s); if (vIdx < 0 && (f[25] & 0xFF) == 100) { vIdx = s; int h = f[27] & 0xFF; if (h >= 30 && h <= 220) R.strapHr = h; R.strapCode = f[23] & 0xFF; R.strapMask = f[26] & 0xFF; } int v = (f[29] & 0xFF) | ((f[30] & 0xFF) << 8); if (v >= 3 && v <= 300) R.strapHrv = v; } }
        for (int s = 0; s < sec; s++) { byte[] f = fr.get(s); if (R.firstQ3 < 0 && q[s] == 3) R.firstQ3 = s; if (R.settleEnd < 0 && (f[22] & 0xFF) == 8) R.settleEnd = s; }
        if (R.firstQ3 > 0) for (int s = 0; s < R.firstQ3; s++) { if (q[s] != 1 && q[s] != 2) continue; boolean fin = true; for (int k = 0; k < 500; k++) if (Double.isNaN(x[s * 500 + k])) { fin = false; break; } if (fin) R.earlyUsable++; }
        {   // 0.25.1 finger lifts: runs of at least 2 seconds with 90 % of the sampled points flagged lead-off, after the first contact
            List<double[]> runs = new ArrayList<>(); int s0 = -1; boolean seenOn = false;
            for (int s = 0; s <= sec; s++) {
                boolean open = false;
                if (s < sec) { byte[] f = fr.get(s); int n = (f[32] & 0xFF) | ((f[33] & 0xFF) << 8); int off = 0, tot = 0; for (int k = 0; k < n && k < 500; k += 10) { tot++; if ((f[34 + 3 * k] & 0x80) == 0) off++; } open = tot > 0 && off * 10 >= tot * 9; if (tot > 0 && !open) seenOn = true; }
                if (open && seenOn && s0 < 0) s0 = s;
                if (!open && s0 >= 0) { if (s - s0 >= 2) runs.add(new double[] {s0, s - s0}); s0 = -1; }
            }
            R.lifts = runs.size(); R.liftStart = new double[runs.size()]; R.liftLen = new double[runs.size()]; for (int i = 0; i < runs.size(); i++) { R.liftStart[i] = runs.get(i)[0]; R.liftLen[i] = runs.get(i)[1]; }
        }
        {   // contact impedance block, frame bytes 1534 to 1579: n, then n u16 real parts
            List<Double> all = new ArrayList<>(), first = new ArrayList<>(); int poor = 0;
            for (int s = 0; s < sec; s++) { byte[] f = fr.get(s); int n = f[1534] & 0xFF; if (n < 1 || n > 11) continue;
                double si = 0; for (int k = 0; k < n; k++) si += (f[1535 + 2 * k] & 0xFF) | ((f[1536 + 2 * k] & 0xFF) << 8);
                double mi = si / n; all.add(mi); if (s < 10) first.add(mi); if (mi > 200) poor++; }
            if (!all.isEmpty()) { double[] a = new double[all.size()]; for (int i = 0; i < a.length; i++) a[i] = all.get(i); R.impI = ProDsp.median(a); R.impPoorShare = poor / (double) a.length; }
            if (!first.isEmpty()) { double[] a = new double[first.size()]; for (int i = 0; i < a.length; i++) a[i] = first.get(i); R.impIFirst10 = ProDsp.median(a); }
        }
        // clean segments
        List<int[]> segs = new ArrayList<>(); int cur = -1, lastFlag = -1, curFlag = -1;
        for (int s = 0; s < sec; s++) {
            boolean ok = OWN_SELECTION ? (q[s] >= 1 && s >= 13) : q[s] == 3; if (ok) for (int k = 0; k < 500; k++) if (Double.isNaN(x[s * 500 + k])) { ok = false; break; }      // 0.45.0 (e): any second with samples and no flagged ones; the beats are picked by shape and size below, not by the strap's quality byte
            if (ok && rejectUnix != null && rejectUnix.contains(u32(fr.get(s), 15))) { ok = false; R.motionDropped++; }
            if (cur >= 0 && Math.abs(recT[s] - recT[s - 1] - 1.0) > 0.5) { int aa = cur * 500 + 250, bb = s * 500 - 250; if (curFlag >= 0) aa = Math.max(aa, (curFlag + 1 + FLAG_GUARD_S) * 500); if (bb - aa >= 7 * 500) segs.add(new int[] {aa, bb}); cur = -1; }      // a lost second ends the stretch: joined up it made one false beat gap      // 0.155.0 LOSTSEC
            if (ok && cur < 0) { cur = s; curFlag = lastFlag; }
            if ((!ok || s == sec - 1) && cur >= 0) { int e = s + (ok && s == sec - 1 ? 1 : 0); int a0 = cur * 500 + 250, b0 = e * 500 - 250; if (curFlag >= 0) a0 = Math.max(a0, (curFlag + 1 + FLAG_GUARD_S) * 500);      // 0.116.0: 3 s after the last flagged second (was 0.5 s)
                if (b0 - a0 >= 7 * 500) segs.add(new int[] {a0, b0}); cur = -1; }      // 7 s of trace = the old 8 seconds less 0.5 s at each end
            if (flagged[s]) lastFlag = s;
        }
        if (segs.isEmpty()) { why = "no stretch of 8 seconds with quality 3 and no flagged samples (" + R.qcount[3] + " seconds of quality 3 in " + sec + ")"; return null; }
        {   // 0.116.0 (1): polarity, one decision per reading: EcgR16Analyzer.java:915-919 on every clean segment (5-20 Hz, p99.5 against -p0.5), weighted by its length; the whole trace is turned over
            double wInv = 0, wAll = 0;
            for (int[] sg : segs) { double[] yb = EcgR16Analyzer.filtfilt(Arrays.copyOfRange(x, sg[0], sg[1])); int n = yb.length; double hi = EcgR16Analyzer.percentile(yb, 0, n, 99.5), lo = -EcgR16Analyzer.percentile(yb, 0, n, 0.5); wAll += n; if (lo > hi) wInv += n; }
            R.inverted = POLARITY && wAll > 0 && wInv * 2 > wAll;
            if (R.inverted) for (int i = 0; i < x.length; i++) x[i] = -x[i];
        }
        final double poleHz = poleNow(); R.proPoleHz = poleHz;      // 0.116.0 (2): read once (the scenario can change during a reading's analysis)
        double[][] HP = ProDsp.butterHigh2(0.5, FS); double[][] NT = {ProDsp.notch(50, 35, FS)};
        List<Double> btAcc = new ArrayList<>(); List<double[]> beats = new ArrayList<>(); List<Integer> bpos = new ArrayList<>(); List<Double> rrAcc = new ArrayList<>(); List<Boolean> bDist = new ArrayList<>();
        List<Double> earlyT = new ArrayList<>(), earlyR1 = new ArrayList<>(), earlyR2 = new ArrayList<>(), rrTAcc = new ArrayList<>();
        int bestSeg = 0; for (int i = 1; i < segs.size(); i++) if (segs.get(i)[1] - segs.get(i)[0] > segs.get(bestSeg)[1] - segs.get(bestSeg)[0]) bestSeg = i;
        for (int si = 0; si < segs.size(); si++) {
            int a = segs.get(si)[0], b = segs.get(si)[1];
            double[] xs = Arrays.copyOfRange(x, a, b); final double[] xr = xs;                 // xr: as recorded (polarity turned)
            if (poleHz > 0) xs = StrapPole.shift(xs, poleHz);                                   // 0.116.0 (2): the strap pole undone (DC gain about 8: removed by the 0.5 Hz zero-phase high-pass below)
            double[] y = ProDsp.filtfilt(ProDsp.filtfilt(xs, HP), NT);                        // the morphology trace (0.5 Hz high-pass, as before): the averages are cut from it
            final double[] xd = DETECT_AS_RECORDED ? xr : xs;                                 // 0.116.0: beats are found, scored and timed on the trace as recorded (the undo moves only the shape below 1 Hz; on a lead left upside down it made the timing unstable)
            double[] ym = OWN_SELECTION ? ProMcr.trace(xd) : (xd == xs ? y : ProDsp.filtfilt(ProDsp.filtfilt(xd, HP), NT));      // 0.45.0 (h): the MCR trace (median-cascade baseline) finds and scores the beats
            int[] pk = detectR(ym); if (pk.length < 10) continue;
            if (OWN_SELECTION) { ProMcr.Valid vb = ProMcr.validate(ym, pk, null); R.mcrRejected += vb.rejected; R.mcrMerged += vb.merged; pk = vb.idx; if (pk.length < 10) continue; }
            int[] stp = OWN_SELECTION ? ProMcr.steps(xd) : new int[0]; R.mcrSteps += stp.length; boolean[] dist = ProMcr.disturbed(xs.length, stp);
            double[] ylp = ProDsp.filtfilt(ym, ProDsp.butterLow(4, 25, FS));                  // 0.45.0 (g): the beat timing stream, 25 Hz low-pass (best single-beat R-peak SNR, decode log 134.1)
            double[] tt = new double[pk.length]; for (int k = 0; k < pk.length; k++) tt[k] = ProMcr.apex(ylp, pk[k]);
            for (double t : tt) btAcc.add((a + t) / FS);
            for (int i = 1; i < pk.length; i++) { rrAcc.add((tt[i] - tt[i - 1]) * 1000.0 / FS); rrTAcc.add((a + tt[i]) / FS); }
            {   // 0.25.0 early beats: an interval under 80 % of the local median (11 intervals) followed by one over 112 %
                int m = pk.length - 1; double[] rr = new double[m]; for (int i = 0; i < m; i++) rr[i] = (pk[i + 1] - pk[i]) * 1000.0 / FS;
                if (m >= 12) for (int i = 0; i < m - 1; i++) { double med = ProDsp.median(rr, Math.max(0, i - 5), Math.min(m, i + 6)); if (rr[i] < 0.80 * med && rr[i + 1] > 1.12 * med) { earlyT.add((a + pk[i + 1]) / (double) FS); earlyR1.add(rr[i] / med); earlyR2.add(rr[i + 1] / med); } }
            }
            for (int p : pk) if (p - PRE >= 0 && p + POST <= y.length) { beats.add(Arrays.copyOfRange(y, p - PRE, p + POST)); bpos.add(a + p); bDist.add(dist[p]); }
        }

        R.beatsTotal = beats.size(); if (beats.size() < 30) { why = "only " + beats.size() + " beats found in the clean stretches (30 are needed)"; return null; }
        R.beatTimes = new double[btAcc.size()]; for (int i = 0; i < R.beatTimes.length; i++) R.beatTimes[i] = btAcc.get(i);
        R.rrMs = new double[rrAcc.size()]; for (int i = 0; i < R.rrMs.length; i++) R.rrMs[i] = rrAcc.get(i);
        R.rrT = new double[rrTAcc.size()]; for (int i = 0; i < R.rrT.length; i++) R.rrT[i] = rrTAcc.get(i);
        R.rrMin = Arrays.stream(R.rrMs).min().orElse(0); R.rrMax = Arrays.stream(R.rrMs).max().orElse(0);
        // alignment from the 5 to 30 Hz band only (so noise above 30 Hz cannot steer it), shifts applied to the full-band beats
        int nb = beats.size(), L = PRE + POST; double[][] BP = ProDsp.bandPass(5, 30, FS);
        double[][] Lb = new double[nb][]; for (int k = 0; k < nb; k++) Lb[k] = ProDsp.filtfilt(beats.get(k), BP);
        double[] sh = new double[nb]; double[] T = med(Lb, nb, L); double[][] cur2 = new double[nb][];
        for (int it = 0; it < 2; it++) {
            for (int k = 0; k < nb; k++) { cur2[k] = shifted(Lb[k], sh[k]); sh[k] += lag(cur2[k], T); cur2[k] = shifted(Lb[k], sh[k]); }
            T = med(cur2, nb, L);
        }
        List<double[]> kept = new ArrayList<>(); List<Double> keptT = new ArrayList<>(); List<Double> keptNz = new ArrayList<>();
        // 0.45.0 (e): a beat goes into the average when its shape matches the personal template (correlation over 0.95), its R height is 60 to 140 % of the median, it lies outside the step windows and its local noise is at most 1.5 x the quiet noise
        double[] ampB = new double[nb], nzB = new double[nb];
        for (int k = 0; k < nb; k++) { double[] be = beats.get(k); double bs0 = ProDsp.median(be, PRE - 50, PRE - 35), mx0 = -1e18; for (int i = PRE - 6; i <= PRE + 6; i++) mx0 = Math.max(mx0, be[i]); ampB[k] = mx0 - bs0; nzB[k] = ProDsp.std(ProDsp.detrend(Arrays.copyOfRange(be, PRE + 225, PRE + 275)), 1); }
        double ampMed = ProDsp.median(ampB), nzMed = ProDsp.median(nzB);
        for (int k = 0; k < nb; k++) {
            double cw = corrWin(cur2[k], T, PRE - 40, PRE + 60); boolean good;
            if (!OWN_SELECTION) good = cw > 0.9;
            else if (cw <= 0.95) { R.ownCorr++; good = false; }
            else if (ampB[k] < 0.6 * ampMed || ampB[k] > 1.4 * ampMed) { R.ownAmp++; good = false; }
            else if (bDist.get(k)) { R.ownDisturbed++; good = false; }
            else if (nzB[k] > 2.0 * nzMed) { R.ownNoisy++; good = false; }      // 0.46.0: 2.0 (was 1.5): at 1.5 the criterion removed 8 % of the beats with no measurable gain in the interval widths
            else good = true;
            if (good) { kept.add(shifted(beats.get(k), sh[k])); keptNz.add(nzB[k]); int gp = bpos.get(k); keptT.add(recT[Math.min(sec - 1, gp / 500)] + ((gp % 500) + sh[k]) / 500.0); }
        }
        int N = kept.size(); R.beatsUsed = N; R.ownKept = N; if (N < 30) { why = "only " + N + " of " + nb + " beats matched the average beat (30 are needed)"; return null; }
        double[][] Bal = kept.toArray(new double[0][]);
        {   // 0.45.0 (d): the 40 cleanest kept beats (lowest local noise), for the personal beat bank
            Integer[] ord = new Integer[N]; for (int i = 0; i < N; i++) ord[i] = i; final List<Double> kz = keptNz; Arrays.sort(ord, (u, v) -> Double.compare(kz.get(u), kz.get(v)));
            int nbk = Math.min(40, N); R.bankBeats = new double[nbk][]; for (int i = 0; i < nbk; i++) R.bankBeats[i] = Bal[ord[i]];
        }
        double[] avg = new double[L], sd = new double[L];
        // 0.26.1: noise-weighted mean beat. Each beat's noise is measured in the quiet stretch 450 to 550 ms after R; weight = 1 / noise^2,
        // with the noise floored at half the median (no beat counts more than 4 times a typical one).
        final double[] wts = new double[N]; { double[] nz = new double[N]; for (int k = 0; k < N; k++) nz[k] = ProDsp.std(ProDsp.detrend(Arrays.copyOfRange(Bal[k], PRE + 225, PRE + 275)), 1); double md = ProDsp.median(nz);
            double sw = 0, sw2 = 0; for (int k = 0; k < N; k++) { double n = Math.max(nz[k], 0.5 * md); wts[k] = WEIGHTED ? 1.0 / (n * n) : 1.0; sw += wts[k]; } for (int k = 0; k < N; k++) { wts[k] /= sw; sw2 += wts[k] * wts[k]; } R.nEff = 1.0 / sw2; R.weighted = WEIGHTED; }
        for (int k = 0; k < N; k++) for (int i = 0; i < L; i++) avg[i] += wts[k] * Bal[k][i];
        for (double[] b : Bal) for (int i = 0; i < L; i++) sd[i] += (b[i] - avg[i]) * (b[i] - avg[i]);
        for (int i = 0; i < L; i++) sd[i] = Math.sqrt(sd[i] / N);
        R.meanFull = avg; R.sd = sd; R.meanLp40 = ProDsp.filtfilt(avg, ProDsp.butterLow(4, 40, FS));
        if (N >= 60) {   // 0.27.1: T-wave alternans, R+100 to R+400 ms, even against odd beats; noise floor from 200 random half-splits
            int a0 = PRE + 50, a1 = Math.min(L - 1, PRE + 200); R.twaRms = twa(Bal, null, a0, a1);
            Random rp = new Random(7); double[] nul = new double[200]; int[] idx = new int[N]; for (int i = 0; i < N; i++) idx[i] = i;
            for (int p = 0; p < nul.length; p++) { for (int i = N - 1; i > 0; i--) { int j = rp.nextInt(i + 1); int tmp = idx[i]; idx[i] = idx[j]; idx[j] = tmp; } nul[p] = twa(Bal, idx, a0, a1); }
            Arrays.sort(nul); R.twaFloor = nul[nul.length / 2]; R.twa95 = nul[(int) (nul.length * 0.95)];
        }
        // variability
        R.hrv = hrv(R.rrMs, R.rrT); double rrS = ProDsp.median(R.rrMs) / 1000.0;
        R.hrvAll = R.hrv; steadyPhase(R);
        R.iv = intervals(avg, rrS, N);
        {   // 0.25.0 QT and ST per 20-beat window (step 10) with a bootstrap uncertainty for each window
            final int K = 20, STEP = 10; List<Double> wt = new ArrayList<>(), qtl = new ArrayList<>(), qs = new ArrayList<>(), stl = new ArrayList<>(), ss = new ArrayList<>(); Random rb = new Random(7);
            for (int a0 = 0; a0 + K <= N; a0 += STEP) {
                double[] wa = new double[L]; for (int k = a0; k < a0 + K; k++) for (int i = 0; i < L; i++) wa[i] += Bal[k][i] / K;
                Iv iw = intervals(wa, rrS, K); if (iw == null || !iw.qtValid || Double.isNaN(iw.st)) continue;
                List<Double> bq = new ArrayList<>(), bs = new ArrayList<>();
                for (int b = 0; b < 25; b++) { double[] wb = new double[L]; for (int k = 0; k < K; k++) { double[] be = Bal[a0 + rb.nextInt(K)]; for (int i = 0; i < L; i++) wb[i] += be[i] / K; } Iv ib = intervals(wb, rrS, K); if (ib != null && ib.qtValid && !Double.isNaN(ib.st)) { bq.add(ib.qt); bs.add(ib.st); } }
                if (bq.size() < 12) continue;
                wt.add(keptT.get(a0 + K / 2)); qtl.add(iw.qt); stl.add(iw.st); qs.add(sdOf(bq)); ss.add(sdOf(bs));
            }
            int nw = wt.size(); R.winT = new double[nw]; R.qtWin = new double[nw]; R.qtSig = new double[nw]; R.stWin = new double[nw]; R.stSig = new double[nw];
            for (int i = 0; i < nw; i++) { R.winT[i] = wt.get(i); R.qtWin[i] = qtl.get(i); R.qtSig[i] = qs.get(i); R.stWin[i] = stl.get(i); R.stSig[i] = ss.get(i); }
            if (nw >= 4) { R.qtSdAcross = sdOf(qtl); R.stSdAcross = sdOf(stl); }
            if (nw >= 4) { double a = 0, b = 0; for (int i = 0; i < nw; i++) { a += R.qtSig[i]; b += R.stSig[i]; } R.qtSigMean = a / nw; R.stSigMean = b / nw; }
        }
        R.recT = recT; R.earlyT = new double[earlyT.size()]; R.earlyR1 = new double[earlyT.size()]; R.earlyR2 = new double[earlyT.size()];
        for (int i = 0; i < earlyT.size(); i++) { R.earlyT[i] = earlyT.get(i); R.earlyR1[i] = earlyR1.get(i); R.earlyR2[i] = earlyR2.get(i); }
        // bootstrap confidence ranges
        Random rnd = new Random(1); int NB = 300; double[][] bs = new double[CI_KEYS.length][NB]; int ok = 0;
        for (int b = 0; b < NB; b++) {
            double[] m = new double[L]; double swb = 0; for (int i = 0; i < N; i++) { int ix = rnd.nextInt(N); double[] bb = Bal[ix]; double wv = wts[ix]; swb += wv; for (int j = 0; j < L; j++) m[j] += wv * bb[j]; }
            for (int j = 0; j < L; j++) m[j] /= swb;
            Iv v = intervals(m, rrS, N); if (v == null) continue;
            double[] vals = {v.qrs, v.pr, v.qt, v.qtcF, v.qtcB, v.pAmp, v.rAmp, v.tAmp, v.st, v.pDur};
            for (int k = 0; k < vals.length; k++) bs[k][ok] = vals[k]; ok++;
        }
        for (int k = 0; k < CI_KEYS.length; k++) {
            double[] t = new double[ok], tt = new double[ok]; int c = 0; for (int i = 0; i < ok; i++) if (!Double.isNaN(bs[k][i])) tt[c++] = bs[k][i];
            if (c > 20) R.ci[k] = new double[] {ProDsp.percentile(Arrays.copyOf(tt, c), 2.5), ProDsp.percentile(Arrays.copyOf(tt, c), 97.5)};
        }
        // noise and band signal to noise
        double[] ns = new double[N]; for (int k = 0; k < N; k++) { double[] w = Arrays.copyOfRange(Bal[k], PRE + 225, PRE + 275); ns[k] = ProDsp.std(ProDsp.detrend(w), 1); }
        R.noiseSingle = ProDsp.median(ns); if (WEIGHTED) { double v = 0; for (int k = 0; k < N; k++) { double n = ns[k]; v += wts[k] * wts[k] * n * n; } R.noiseMean = Math.sqrt(v); } else R.noiseMean = R.noiseSingle / Math.sqrt(N);      // 0.26.1: noise of the weighted mean
        double[] sig = ProDsp.bandPower(avg, QW0, QW1 - QW0, 256);
        double[] noiseAcc = new double[sig.length]; int NBO = 150;
        for (int b = 0; b < NBO; b++) {
            double[] m = new double[L]; for (int i = 0; i < N; i++) { double s = rnd.nextBoolean() ? 1 : -1; for (int j = QW0; j < QW1; j++) m[j] += s * (Bal[i][j] - avg[j]) / N; }
            double[] p = ProDsp.bandPower(m, QW0, QW1 - QW0, 256); for (int i = 0; i < p.length; i++) noiseAcc[i] += p[i] / NBO;
        }
        for (int bi = 0; bi < 9; bi++) R.snrAvg[bi] = 10 * Math.log10(bandSum(sig, BANDS[bi][0], BANDS[bi][1]) / bandSum(noiseAcc, BANDS[bi][0], BANDS[bi][1]));
        double[][] ratio = new double[9][N];
        for (int k = 0; k < N; k++) { double[] ps = ProDsp.bandPower(Bal[k], QW0, QW1 - QW0, 256), pt = ProDsp.bandPower(Bal[k], PRE + 225, QW1 - QW0, 256); for (int bi = 0; bi < 9; bi++) ratio[bi][k] = bandSum(ps, BANDS[bi][0], BANDS[bi][1]) / bandSum(pt, BANDS[bi][0], BANDS[bi][1]); }
        for (int bi = 0; bi < 9; bi++) R.snrSingle[bi] = 10 * Math.log10(ProDsp.median(ratio[bi]));
        // split-half reproducibility of the 40 to 150 Hz trace
        double[][] HFB = ProDsp.bandPass(40, 150, FS); double sq = 0, sc = 0; int NS = 20;
        for (int s = 0; s < NS; s++) {
            List<Integer> idx = new ArrayList<>(); for (int i = 0; i < N; i++) idx.add(i); java.util.Collections.shuffle(idx, new Random(s));
            double[] m1 = new double[L], m2 = new double[L]; int h = N / 2;
            for (int i = 0; i < h; i++) { double[] b = Bal[idx.get(i)]; for (int j = 0; j < L; j++) m1[j] += b[j] / h; }
            for (int i = h; i < 2 * h; i++) { double[] b = Bal[idx.get(i)]; for (int j = 0; j < L; j++) m2[j] += b[j] / h; }
            double[] f1 = ProDsp.filtfilt(m1, HFB), f2 = ProDsp.filtfilt(m2, HFB);
            sq += ProDsp.corr(Arrays.copyOfRange(f1, QW0, QW1), Arrays.copyOfRange(f2, QW0, QW1)) / NS;
            sc += ProDsp.corr(Arrays.copyOfRange(f1, PRE + 225, PRE + 275), Arrays.copyOfRange(f2, PRE + 225, PRE + 275)) / NS;
        }
        R.splitQrs = sq; R.splitCtl = sc;
        // R17-like comparison on the mean beat
        double base = R.iv.base; R.diff = new double[L]; R.diffSem = new double[L];
        for (int i = 0; i < L; i++) { R.diff[i] = avg[i] - R.meanLp40[i]; R.diffSem[i] = sd[i] / Math.sqrt(N); }
        R.rFull = avg[PRE] - base; R.rLp40 = R.meanLp40[PRE] - base;
        double best = -1e9; for (int i = PRE - 4; i <= PRE + 4; i++) if ((i - PRE) % 5 == 0 || true) { /* 100 Hz grid: every 5th sample of the 500 Hz beat, phase aligned on the R apex */ }
        double r100 = -1e9; for (int off = 0; off < 5; off++) { double m = -1e9; for (int i = PRE - 20 + off; i <= PRE + 20; i += 5) m = Math.max(m, R.meanLp40[i] - base); r100 = Math.max(r100 == -1e9 ? -1e9 : r100, m); if (off == 0) r100 = m; }
        R.r100 = r100;
        R.widthFull = fwhm(avg, PRE); R.widthLp40 = fwhm(R.meanLp40, PRE);
        // irregularity screen: normalised RMSSD over windows of 32 intervals
        List<Double> nr = new ArrayList<>(); double[] rr = R.hrv.rrAll;
        for (int s = 0; s + 32 <= rr.length; s += 16) { double[] w = Arrays.copyOfRange(rr, s, s + 32), d = new double[31]; double m = ProDsp.mean(w), ss = 0; for (int i = 0; i < 31; i++) { d[i] = w[i + 1] - w[i]; ss += d[i] * d[i]; } nr.add(Math.sqrt(ss / 31) / m); }
        if (!nr.isEmpty()) { double[] t = new double[nr.size()]; for (int i = 0; i < t.length; i++) t[i] = nr.get(i); R.nrmssdMedian = ProDsp.median(t); }
        r17Compare(R, fr17, keptT);
        // a 30 s strip from the longest clean segment (0.5 to 40 Hz)
        int[] sg = segs.get(bestSeg); int len = sg[1] - sg[0]; int want = 30 * 500; int a0 = len > want + 2000 ? sg[0] + (int) (len * 0.15) : sg[0]; int b0 = Math.min(sg[1], a0 + want);
        if (b0 - a0 >= 10 * 500) {
            int pa = Math.max(0, a0 - 500), pb = Math.min(x.length, b0 + 500);
            double[] pre; if (OWN_SELECTION) { double[] sg0 = Arrays.copyOfRange(x, pa, pb); ProMcr.gapFill(sg0); if (poleHz > 0) sg0 = StrapPole.shift(sg0, poleHz); pre = ProMcr.trace(sg0); }      // 0.45.0 (h): the strip is the MCR trace, gaps filled; 0.116.0: the strap pole undone before the MCR baseline
            else { double[] sg1 = Arrays.copyOfRange(x, pa, pb); ProMcr.gapFill(sg1); if (poleHz > 0) sg1 = StrapPole.shift(sg1, poleHz); pre = ProDsp.filtfilt(ProDsp.filtfilt(sg1, HP), NT); }      // 0.116.0: gaps filled here too (the 1 s margin can reach a flagged second: the strip came out all NaN)
            int[] pk = detectR(pre);
            double[] lp = ProDsp.filtfilt(pre, ProDsp.butterLow(4, 40, FS)); int o = a0 - pa; double[] sy = Arrays.copyOfRange(lp, o, o + (b0 - a0)); double md = ProDsp.median(sy); for (int i = 0; i < sy.length; i++) sy[i] -= md;
            List<Integer> pl = new ArrayList<>(); for (int p : pk) if (p >= o && p < o + sy.length) pl.add(p - o);
            R.stripY = sy; R.stripPeaks = new int[pl.size()]; for (int i = 0; i < pl.size(); i++) R.stripPeaks[i] = pl.get(i); R.stripStartS = a0 / 500.0;
        }
        return R;
    }

    static double sdOf(List<Double> v) { if (v == null || v.size() < 2) return Double.NaN; double m = 0; for (double x : v) m += x; m /= v.size(); double q = 0; for (double x : v) q += (x - m) * (x - m); return Math.sqrt(q / v.size()); }
    static long u32(byte[] f, int o) { return (f[o] & 0xFFL) | ((f[o + 1] & 0xFFL) << 8) | ((f[o + 2] & 0xFFL) << 16) | ((f[o + 3] & 0xFFL) << 24); }
    static int u16(byte[] f, int o) { return (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8); }

    /** The filtered live stream (R17, 100 Hz, 1 uV per count) averaged around the same beats (phase correct, linear interpolation), its lag against the 500 Hz record, its R height and half-height width. */
    static void r17Compare(Result R, List<byte[]> fr17, List<Double> beatT) {
        List<double[]> pts = new ArrayList<>();
        final double sgn = R.inverted ? -1.0 : 1.0;      // 0.116.0: turned over with the 500 Hz trace
        for (byte[] f : fr17) { int n = u16(f, 32); if (n != 100) continue; double t = u32(f, 15) + u16(f, 19) / 32768.0; for (int k = 0; k < n; k++) pts.add(new double[] {t + k * 0.01, sgn * (short) ((f[34 + 2 * k] & 0xFF) | (f[35 + 2 * k] << 8))}); }
        if (pts.size() < 3000 || beatT.size() < 30) return;
        pts.sort((p, q) -> Double.compare(p[0], q[0])); int n = pts.size(); double[] tt = new double[n], vv = new double[n]; for (int i = 0; i < n; i++) { tt[i] = pts.get(i)[0]; vv[i] = pts.get(i)[1]; }
        double[] g16 = new double[411]; for (int i = 0; i < 411; i++) g16[i] = R.meanLp40[PRE - 150 + i] - R.iv.base; R.r16Grid = g16;         // 2 ms grid from -300 ms
        double bestL = 0, bestC = -2; double[] bestM = null;
        for (double lag = 0.10; lag <= 0.45; lag += 0.004) { double[] m = meanAt(tt, vv, beatT, lag); if (m == null) continue; double c = ProDsp.corr(Arrays.copyOfRange(m, 90, 230), Arrays.copyOfRange(g16, 90, 230)); if (c > bestC) { bestC = c; bestL = lag; bestM = m; } }
        if (bestM == null) return;
        for (double lag = bestL - 0.004; lag <= bestL + 0.004; lag += 0.001) { double[] m = meanAt(tt, vv, beatT, lag); if (m == null) continue; double c = ProDsp.corr(Arrays.copyOfRange(m, 90, 230), Arrays.copyOfRange(g16, 90, 230)); if (c > bestC) { bestC = c; bestL = lag; bestM = m; } }
        double bl = ProDsp.median(bestM, 100, 120); double[] m = new double[411]; for (int i = 0; i < 411; i++) m[i] = bestM[i] - bl;       // baseline: -100 to -60 ms
        R.r17Mean = m; R.r17Lag = bestL; int ap = 150; for (int i = 140; i <= 160; i++) if (m[i] > m[ap]) ap = i; R.r17Height = m[ap];
        double h = m[ap] / 2; int l = ap, r = ap; while (l > 0 && m[l] > h) l--; while (r < 410 && m[r] > h) r++;
        double xl = l + (h - m[l]) / (m[l + 1] - m[l]), xr = r - 1 + (m[r - 1] - h) / (m[r - 1] - m[r]); R.r17Width = (xr - xl) * 2.0;
    }
    static double[] meanAt(double[] tt, double[] vv, List<Double> bt, double lag) {
        double[] acc = new double[411]; int cnt = 0;
        for (double b : bt) {
            double t0 = b + lag - 0.30, t1 = b + lag + 0.52; if (t0 < tt[0] || t1 > tt[tt.length - 1]) continue;
            int j = Arrays.binarySearch(tt, t0); if (j < 0) j = -j - 2; j = Math.max(0, j);
            for (int i = 0; i < 411; i++) { double t = t0 + i * 0.002; while (j + 1 < tt.length - 1 && tt[j + 1] < t) j++; double f = (t - tt[j]) / (tt[j + 1] - tt[j]); acc[i] += vv[j] * (1 - f) + vv[j + 1] * f; }
            cnt++;
        }
        if (cnt < 20) return null; for (int i = 0; i < 411; i++) acc[i] /= cnt; return acc;
    }

    static double bandSum(double[] p, double lo, double hi) { double s = 0; for (int k = 0; k < p.length; k++) { double f = k * 500.0 / 256.0; if (f >= lo && f < hi && !(f > 47 && f < 53)) s += p[k]; } return s; }
    static double fwhm(double[] a, int r) { double base = Math.min(a[r - 60], a[r - 30]) * 0.0; double pk = a[r]; double h = pk / 2; int l = r; while (l > 0 && a[l] > h) l--; int rr = r; while (rr < a.length - 1 && a[rr] > h) rr++; return (rr - l) * 1000.0 / FS; }
    /** 0.45.0 (a): width (ms) of the R wave at frac of its height above base, linear interpolation, within 100 ms either side of the apex; NaN when the wave does not fall to that level. */
    static double rWidth(double[] a, int r, double base, double frac) {
        int rp = r; for (int i = Math.max(1, r - 3); i <= Math.min(a.length - 2, r + 3); i++) if (a[i] > a[rp]) rp = i;
        double h = a[rp] - base; if (!(h > 0)) return Double.NaN; double lev = base + frac * h;
        int l = rp; while (l > Math.max(1, rp - sm(100)) && a[l] > lev) l--; if (a[l] > lev) return Double.NaN;
        int q = rp; while (q < Math.min(a.length - 2, rp + sm(100)) && a[q] > lev) q++; if (a[q] > lev) return Double.NaN;
        double xl = l + (lev - a[l]) / (a[l + 1] - a[l]), xr = q - 1 + (a[q - 1] - lev) / (a[q - 1] - a[q]);
        return (xr - xl) * 1000.0 / FS;
    }
    static double[] med(double[][] B, int n, int L) { double[] m = new double[L], t = new double[n]; for (int j = 0; j < L; j++) { for (int k = 0; k < n; k++) t[k] = B[k][j]; m[j] = ProDsp.median(t); } return m; }
    static double[] shifted(double[] a, double sh) { double[] o = new double[a.length]; for (int i = 0; i < a.length; i++) { double p = i + sh; int i0 = (int) Math.floor(p); double f = p - i0; if (i0 < 0) o[i] = a[0]; else if (i0 >= a.length - 1) o[i] = a[a.length - 1]; else o[i] = a[i0] * (1 - f) + a[i0 + 1] * f; } return o; }
    static double lag(double[] seg, double[] T) {
        int r0 = PRE - 60, r1 = PRE + 80; double ms = 0, mt = 0; for (int n = r0; n < r1; n++) { ms += seg[n]; mt += T[n]; } ms /= (r1 - r0); mt /= (r1 - r0);
        double[] c = new double[51]; for (int d = -25; d <= 25; d++) { double s = 0; for (int n = r0; n < r1; n++) s += (seg[n] - ms) * (T[n - d] - mt); c[d + 25] = s; }
        int bi = 0; for (int i = 1; i < 51; i++) if (c[i] > c[bi]) bi = i; double off = 0; if (bi > 0 && bi < 50) { double a = c[bi - 1], b = c[bi], d = c[bi + 1], den = a - 2 * b + d; if (den != 0) off = 0.5 * (a - d) / den; }
        return bi - 25 + off;
    }
    static double corrWin(double[] a, double[] b, int r0, int r1) { return ProDsp.corr(Arrays.copyOfRange(a, r0, r1), Arrays.copyOfRange(b, r0, r1)); }

    static int[] detectR(double[] y) {
        double[] det = ProDsp.filtfilt(y, ProDsp.bandPass(5, 20, FS)); double[] z = new double[det.length]; for (int i = 0; i < z.length; i++) z[i] = Math.abs(det[i]);
        double thr; if (z.length > 3000) { List<Double> m = new ArrayList<>(); for (int i = 0; i + 1500 <= z.length; i += 750) { double mx = 0; for (int j = i; j < i + 1500; j++) mx = Math.max(mx, z[j]); m.add(mx); } double[] t = new double[m.size()]; for (int i = 0; i < t.length; i++) t[i] = m.get(i); thr = 0.45 * ProDsp.median(t); }
        else { double mx = 0; for (double v : z) mx = Math.max(mx, v); thr = 0.45 * mx; }
        int[] pk = ProDsp.findPeaks(z, thr, (int) (0.30 * FS)); java.util.TreeSet<Integer> out = new java.util.TreeSet<>();
        for (int p : pk) { int l = Math.max(0, p - 12), h = Math.min(y.length, p + 13), bi = l; for (int i = l; i < h; i++) if (y[i] > y[bi]) bi = i; out.add(bi); }
        int[] r = new int[out.size()]; int i = 0; for (int v : out) r[i++] = v; return r;
    }

    // ---------------------------------------------------------------- variability
    /** Median heart rate of the intervals ending in (t0, t1]; NaN with fewer than 8 intervals. */
    static double blockHr(double[] rrT, double[] rr, double t0, double t1) {
        List<Double> v = new ArrayList<>(); for (int i = 0; i < rr.length; i++) if (rrT[i] > t0 && rrT[i] <= t1 && rr[i] > 300 && rr[i] < 2000) v.add(60000.0 / rr[i]);
        if (v.size() < 8) return Double.NaN; double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return ProDsp.median(a);
    }

    /** 0.25.2: when the heart rate steps by more than 12 bpm (between 30 s blocks, or across a finger lift) the variability figures come from the steadiest stretch instead of the whole reading. */
    static void steadyPhase(Result R) {
        int n = R.rrMs.length; if (n < 60) return;
        List<Double> cuts = new ArrayList<>(); double stepA = Double.NaN, stepB = Double.NaN, stepD = 0; boolean step = false;
        for (int i = 0; i < R.lifts; i++) {
            double ls = R.liftStart[i], le = ls + R.liftLen[i]; cuts.add(ls); cuts.add(le);
            double a = blockHr(R.rrT, R.rrMs, ls - 30, ls), b = blockHr(R.rrT, R.rrMs, le, le + 30);
            if (!Double.isNaN(a) && !Double.isNaN(b) && Math.abs(a - b) > 12) { step = true; if (Math.abs(a - b) > stepD) { stepD = Math.abs(a - b); stepA = a; stepB = b; } }
        }
        double lastT = -1e9, bestD = 0, bestT = Double.NaN, bestA = Double.NaN, bestB = Double.NaN;
        for (double t = R.rrT[0] + 30; t + 30 <= R.rrT[n - 1]; t += 5) {
            double a = blockHr(R.rrT, R.rrMs, t - 30, t), b = blockHr(R.rrT, R.rrMs, t, t + 30); if (Double.isNaN(a) || Double.isNaN(b)) continue; double d = Math.abs(a - b);
            if (d > 12) { step = true; if (t - lastT > 30) { if (bestD > 0) cuts.add(bestT); bestD = 0; } if (d > bestD) { bestD = d; bestT = t; bestA = a; bestB = b; } lastT = t; }
        }
        if (bestD > 0) { cuts.add(bestT); if (bestD > stepD) { stepD = bestD; stepA = bestA; stepB = bestB; } }
        if (!step) return;
        java.util.Collections.sort(cuts); List<double[]> spans = new ArrayList<>(); double prev = -1e9; for (double c : cuts) { spans.add(new double[] {prev, c}); prev = c; } spans.add(new double[] {prev, 1e9});
        int bestN = 0; double[] bestRr = null, bestRrT = null; double[] bestSpan = null; StringBuilder all = new StringBuilder();
        for (double[] sp : spans) {
            List<Double> v = new ArrayList<>(), vt = new ArrayList<>(); for (int i = 0; i < n; i++) if (R.rrT[i] > sp[0] && R.rrT[i] - R.rrMs[i] / 1000.0 >= sp[0] && R.rrT[i] <= sp[1]) { v.add(R.rrMs[i]); vt.add(R.rrT[i]); }
            if (v.size() < 30) continue; double[] x = new double[v.size()], xt = new double[v.size()]; for (int i = 0; i < x.length; i++) { x[i] = v.get(i); xt[i] = vt.get(i); } Hrv h = hrv(x, xt);
            double s0 = 1e9, s1 = -1; for (int i = 0; i < n; i++) if (R.rrT[i] > sp[0] && R.rrT[i] <= sp[1]) { s0 = Math.min(s0, R.rrT[i]); s1 = Math.max(s1, R.rrT[i]); }
            all.append(String.format(java.util.Locale.UK, "%d:%02d to %d:%02d, %.0f bpm, RMSSD %.1f ms (%d beats); ", (int) s0 / 60, (int) s0 % 60, (int) s1 / 60, (int) s1 % 60, h.hr, h.rmssd, v.size()));
            if (v.size() > bestN) { bestN = v.size(); bestRr = x; bestRrT = xt; bestSpan = new double[] {s0, s1}; }
        }
        if (bestRr == null) return;
        R.rateStep = true; R.hrv = hrv(bestRr, bestRrT);
        R.hrvNote = String.format(java.util.Locale.UK, "The heart rate changed by %.0f bpm during this reading (%.0f to %.0f). The variability figures use its steadiest stretch, %d:%02d to %d:%02d (%d beats). All stretches: %s", stepD, stepA, stepB, (int) bestSpan[0] / 60, (int) bestSpan[0] % 60, (int) bestSpan[1] / 60, (int) bestSpan[1] % 60, bestN, all.toString().trim());
    }

    /** Half the difference between the means of two halves of the beats, RMS over samples a0..a1. order == null: even against odd beats. */
    static double twa(double[][] B, int[] order, int a0, int a1) {
        int N = B.length, h = N / 2; double[] ma = new double[a1 - a0 + 1], mb = new double[a1 - a0 + 1]; int na = 0, nb = 0;
        for (int k = 0; k < N; k++) {
            if (order != null && k >= 2 * h) continue;
            int ix = order == null ? k : order[k]; boolean first = order == null ? (k % 2 == 0) : (k < h);
            double[] b = B[ix];
            if (first) { for (int s = a0; s <= a1; s++) ma[s - a0] += b[s]; na++; } else { for (int s = a0; s <= a1; s++) mb[s - a0] += b[s]; nb++; }
        }
        double ss = 0; for (int s = 0; s < ma.length; s++) { double d = (ma[s] / na - mb[s] / nb) / 2; ss += d * d; }
        return Math.sqrt(ss / ma.length);
    }

    static Hrv hrv(double[] rrIn) { return hrv(rrIn, null); }

    /** 0.52.1: running median whose window SHIFTS at the ends (its start is clamped to 0 .. n - w) instead of repeating the edge value. ProDsp.runMedian repeats the edge, so for the first and the
     *  last interval 6 of the 11 values were the interval itself: it was its own median and the 20 % rule could never remove it (decode log 154.3: a compensatory pause left at the start read RMSSD 55 ms
     *  where the rest of the series had 1.8 ms). Away from the ends the result is the same as before. */
    static double[] medianShift(double[] x, int w) {
        int n = x.length; double[] r = new double[n]; if (n == 0) return r;
        int ww = Math.min(w, n); double[] t = new double[ww];
        for (int i = 0; i < n; i++) { int s = Math.max(0, Math.min(n - ww, i - ww / 2)); System.arraycopy(x, s, t, 0, ww); java.util.Arrays.sort(t); r[i] = (ww % 2 == 1) ? t[ww / 2] : 0.5 * (t[ww / 2 - 1] + t[ww / 2]); }
        return r;
    }

    /** 0.27.1: gap-aware. t[i] = time (s) of the beat that ends interval i; a successive difference is used only when the two intervals touch
     *  (no contact gap or dropped stretch between them). In the 29 Oct 23:03 reading one cross-gap pair had lifted RMSSD from 12.7 to 24.3 ms. */
    static Hrv hrv(double[] rrIn, double[] t) {
        Hrv h = new Hrv(); int n = rrIn.length; double[] med = medianShift(rrIn, 11); boolean[] keep = new boolean[n]; int kn = 0;      // 0.52.1: edge-safe (see medianShift)
        for (int i = 0; i < n; i++) { keep[i] = Math.abs(rrIn[i] - med[i]) < 0.2 * med[i]; if (keep[i]) kn++; }
        double[] rr = new double[kn]; int c = 0; for (int i = 0; i < n; i++) if (keep[i]) rr[c++] = rrIn[i];
        List<Double> dl = new ArrayList<>(); for (int i = 0; i + 1 < n; i++) if (keep[i] && keep[i + 1] && (t == null || Math.abs((t[i + 1] - t[i]) * 1000.0 - rrIn[i + 1]) < 50.0)) dl.add(rrIn[i + 1] - rrIn[i]);
        double[] d = new double[dl.size()]; for (int i = 0; i < d.length; i++) d[i] = dl.get(i);
        h.rrAll = rrIn; h.keep = keep; h.n = kn + 1; h.removed = n - kn; h.meanRr = ProDsp.mean(rr); h.hr = 60000 / h.meanRr; h.sdnn = ProDsp.std(rr, 1);
        double ss = 0; int p50 = 0; for (double v : d) { ss += v * v; if (Math.abs(v) > 50) p50++; } h.rmssd = Math.sqrt(ss / d.length); h.pnn50 = 100.0 * p50 / d.length;
        double vd = Math.pow(ProDsp.std(d, 1), 2), vr = Math.pow(h.sdnn, 2); h.sd1 = Math.sqrt(0.5) * ProDsp.std(d, 1); h.sd2 = Math.sqrt(Math.max(0, 2 * vr - 0.5 * vd));
        double[] rc = new double[n]; for (int i = 0; i < n; i++) rc[i] = keep[i] ? rrIn[i] : med[i];
        double[] md = ProDsp.runMedian(rc, 41); double[] dt = new double[kn]; c = 0; for (int i = 0; i < n; i++) if (keep[i]) dt[c++] = rrIn[i] - md[i]; h.sdnnDetr = ProDsp.std(dt, 1);      // 0.52.1: the trend is taken from the series with the removed intervals replaced by their local median, so an outlier first interval is no longer the 'trend' of the first 20 (unchanged when nothing is removed)
        double[] tc = new double[kn]; double acc = 0; for (int i = 0; i < kn; i++) { acc += rr[i] / 1000.0; tc[i] = acc; } for (int i = kn - 1; i >= 0; i--) tc[i] -= tc[0];
        int m = (int) Math.floor(tc[kn - 1] / 0.25); double[] ti = new double[m]; for (int i = 0; i < m; i++) ti[i] = i * 0.25;
        double[] ri = ProDsp.detrend(ProDsp.spline(tc, rr, ti)); double[][] w = ProDsp.welch(ri, 4.0, 256); h.psdF = w[0]; h.psdP = w[1]; double df = w[0][1] - w[0][0];
        for (int k = 0; k < w[0].length; k++) { double f = w[0][k]; if (f >= 0.04 && f < 0.15) h.lf += w[1][k] * df; if (f >= 0.15 && f < 0.40) h.hf += w[1][k] * df; if (f >= 0.003 && f < 0.04) h.vlf += w[1][k] * df; }
        double bp = -1; for (int k = 0; k < w[0].length; k++) if (w[0][k] >= 0.1 && w[0][k] <= 0.4 && w[1][k] > bp) { bp = w[1][k]; h.fpk = w[0][k]; }
        return h;
    }

    // ---------------------------------------------------------------- delineation
    static int sm(double ms) { return (int) Math.round(ms * FS / 1000.0); }
    static double ms(double n) { return n * 1000.0 / FS; }

    static Iv intervals(double[] avg, double rrS) { return intervals(avg, rrS, QRS_MIN_BEATS); }
    static Iv intervals(double[] avg, double rrS, int nBeats) {
        Iv o = delineate(avg, rrS, nBeats); if (o == null) return null;
        if (!Double.isNaN(o.tEnd)) {
            o.qt = o.tEnd - o.qrsOn; o.qtValid = o.qt >= 280 && o.qt <= 520 && o.tAmp > 20;
            o.qtcB = o.qt / Math.sqrt(rrS); o.qtcF = o.qt / Math.cbrt(rrS); o.qtcFr = o.qt + 154 * (1 - rrS);
        }
        return o;
    }

    static Iv delineate(double[] avgIn, double rrS) { return delineate(avgIn, rrS, QRS_MIN_BEATS); }
    /** 0.45.1: a 40 Hz low-pass and the 4 % slope rule (0.45.0 tried 100 Hz and 8 %: noisier, and 8 % was the farthest from the cardiologists on LUDB and on the QT Database; qrsAlt keeps the 8 % width as a second figure), meant for averages of QRS_MIN_BEATS beats or more.
     *  With fewer beats (the 20-beat QT windows) the slope noise raises the threshold (4 x the robust slope noise before the P wave) and the width is flagged indicative. P and T keep their own 20 and 15 Hz filters. */
    static Iv delineate(double[] avgIn, double rrS, int nBeats) {
        double[] a = ProDsp.filtfilt(avgIn, ProDsp.butterLow(4, QRS_LP_HZ, FS)); int r = PRE; double thrFrac = QRS_SLOPE;
        double[] d = ProDsp.gradient(a); for (int i = 0; i < d.length; i++) d[i] *= FS;
        int lo = r - sm(40), hi = r + sm(40); if (lo < 2 || hi >= a.length - 2) return null;
        double dm = 0; for (int i = lo; i < hi; i++) dm = Math.max(dm, Math.abs(d[i])); double thr = thrFrac * dm;
        if (nBeats < QRS_MIN_BEATS) { int q0 = Math.max(2, r - sm(450)), q1 = Math.max(q0 + 10, r - sm(250)); double[] ad = new double[q1 - q0]; for (int i = 0; i < ad.length; i++) ad[i] = Math.abs(d[q0 + i]); thr = Math.max(thr, 4.0 * ProDsp.median(ad) / 0.6745); }
        boolean[] act = new boolean[a.length]; for (int i = 0; i < a.length; i++) act[i] = Math.abs(d[i]) > thr;
        int gap = Math.max(1, sm(6)); int i = r, g = 0, on = r;
        while (i > r - sm(120)) { if (act[i]) { on = i; g = 0; } else { g++; if (g > gap) break; } i--; }
        i = r; g = 0; int off = r;
        while (i < r + sm(120)) { if (act[i]) { off = i; g = 0; } else { g++; if (g > gap) break; } i++; }
        double thrAlt = QRS_SLOPE_ALT * dm; if (nBeats < QRS_MIN_BEATS) thrAlt = Math.max(thrAlt, thr);
        int on8 = r, off8 = r; { int ii = r, gg = 0; while (ii > r - sm(120)) { if (Math.abs(d[ii]) > thrAlt) { on8 = ii; gg = 0; } else { gg++; if (gg > gap) break; } ii--; } ii = r; gg = 0; while (ii < r + sm(120)) { if (Math.abs(d[ii]) > thrAlt) { off8 = ii; gg = 0; } else { gg++; if (gg > gap) break; } ii++; } }
        int b0 = on - sm(30), b1 = on - sm(10); double base = (b1 > b0 && b0 >= 0) ? ProDsp.median(a, b0, b1) : ProDsp.median(a, Math.max(0, on - sm(30)), on);
        Iv o = new Iv(); o.qrsOn = ms(on - r); o.qrsOff = ms(off - r); o.qrs = ms(off - on); o.base = base; o.rAmp = a[r] - base; o.nBeats = nBeats; o.qrsIndicative = nBeats < QRS_MIN_BEATS; o.qrsAlt = ms(off8 - on8);
        double[] aw = ProDsp.filtfilt(avgIn, ProDsp.butterLow(4, QRS_W_LP_HZ, FS));      // the R wave widths are read on the 100 Hz trace
        o.rW50 = rWidth(aw, r, base, 0.50); o.rW25 = rWidth(aw, r, base, 0.25); o.rW10 = rWidth(aw, r, base, 0.10);
        { double mn = a[r]; for (int k = r; k <= Math.min(a.length - 1, r + sm(80)); k++) mn = Math.min(mn, a[k]); o.sAmp = mn - base; }
        int j = off + sm(60); if (j + sm(10) < a.length) { double s = 0; int c = 0; for (int k = j - sm(10); k < j + sm(10); k++) { s += a[k]; c++; } o.st = s / c - base; }
        int t0 = off + sm(60), t1 = Math.min(a.length - 1, r + (int) (Math.min(0.55 * rrS, 0.5) * FS));
        double[][] L15 = ProDsp.butterLow(2, 15, FS);
        if (t1 - t0 > sm(60)) {
            double[] ab = new double[a.length]; for (int k = 0; k < a.length; k++) ab[k] = a[k] - base;
            double[] w = ProDsp.filtfilt(ab, L15); int tp = t0; double mx = -1; for (int k = t0; k < t1; k++) if (Math.abs(w[k]) > mx) { mx = Math.abs(w[k]); tp = k; }
            double sgn = (a[tp] - base) >= 0 ? 1 : -1; o.tAmp = a[tp] - base; o.tPeak = ms(tp - r);
            double[] ws = ProDsp.filtfilt(a, L15); double[] g1 = ProDsp.gradient(ws); for (int k = 0; k < g1.length; k++) g1[k] *= FS;
            int e = Math.min(a.length - 2, tp + sm(200)); if (e - tp > 5) {
                int kk = tp; double mn = 1e18; for (int k = tp; k < e; k++) { double v = g1[k] * sgn; if (v < mn) { mn = v; kk = k; } }
                if (mn < 0) { double tt = kk + (base - ws[kk]) / g1[kk] * FS; o.tEnd = ms(tt - r); }
            }
        }
        int p0 = on - sm(230), p1 = on - sm(40);
        if (p0 > sm(20) && p1 - p0 > sm(60)) {
            double[] ab = new double[a.length]; for (int k = 0; k < a.length; k++) ab[k] = a[k] - base;
            double[] f0 = ProDsp.filtfilt(ab, ProDsp.butterLow(2, 20, FS)); double[] w = Arrays.copyOfRange(f0, p0, p1);
            double m1 = ProDsp.median(w, 0, sm(15)), m2 = ProDsp.median(w, w.length - sm(15), w.length);
            for (int k = 0; k < w.length; k++) w[k] -= m1 + (m2 - m1) * k / (w.length - 1);
            int pp = 0; for (int k = 1; k < w.length; k++) if (w[k] > w[pp]) pp = k; double pamp = w[pp];
            if (pamp > 10.0) { double lim = 0.15 * pamp; int ps = pp, pe = pp; while (ps > 0 && w[ps] > lim) ps--; while (pe < w.length - 1 && w[pe] > lim) pe++;
                o.pAmp = pamp; o.pPeak = ms(p0 + pp - r); o.pOn = ms(p0 + ps - r); o.pOff = ms(p0 + pe - r); o.pr = ms(on - (p0 + ps)); o.pDur = ms(pe - ps); }
        }
        return o;
    }
}
