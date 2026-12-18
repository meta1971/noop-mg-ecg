package com.noop.mgecg;

// FILE VERSION 0.144.0 (17 Dec 2026): (EARLYCUE) NEW. The early 'likely unreadable' cue (spec A943 / decode log 138.5, agent ectopy B1 'P5 + second look'; Java port and the
//   blind-detector guard by agent deepecg, 17 Dec). Pure Java (no Android). Live500.feedFrame hands it every live R16 frame (the whole 1,584-byte frame). DISPLAY ONLY: nothing is
//   stored, sent to the strap, stopped or exported (no database column, no reading note key, no export column, no file). Three app-log lines: EARLY_CUE show / clear (takeLog)
//   and the reading's summary line (logLine, written by EcgPage.finishReading).
//   Per contiguous run of count-500 frames (strap ts +1 each): 20-ms moving average -> 1st-order Butterworth band-pass 12-30 Hz -> negative 5-point derivative, rectified,
//   first 250 samples of a run zeroed; beat peaks = local maxima >= 0.6 x median of the last 8 accepted heights (seeded with the largest value of samples 250-749), peaks
//   within 175 samples are one beat (the taller wins); an interval (175-1000 samples) is scored when its second beat has stood 175 samples:
//   ratio = largest value between the beats (40 samples in from each) / mean of the two beat heights (the strap's own 'extra beat' measure, AUC .936).
//   GUARD (deepecg): every 750 samples (1.5 s) with no accepted peak the 8 remembered heights halve, so a start-up step in the seed (2-12 x the beats) cannot blind the
//   detector for the whole reading (39 of 353 heart readings had no value without it; with it 0, res 2 caught 55 / 61, res 1 false 10 / 233, both halves better or equal).
//   Progress start s = first frame (index among frames with samples) whose byte 25 > 0 after a 0 (reading start counts as 0). From frame s + 4 on, the FIRST frame with
//   >= 3 intervals scored since s decides ONCE: median > T_CUE -> cue on. Second look: while on, each frame takes the median of the intervals scored in the last 5 frames
//   (>= 3); 3 frames in a row under T_CLEAR -> cue off for the rest of the reading. Strap verdict (byte 23 != 0) -> DONE (the result is shown instead). No progress byte: no decision.
//   One threshold for every copy (a per-copy threshold is OPEN: B / C have 5 / 20 res-1 readings). Expected on strap A: about 1 false cue in 50 good readings (4 / 208),
//   about 9 in 10 unreadable results flagged ~25 s before the verdict. About 30 us a frame.

final class EarlyCue {
    static final double T_CUE = 0.27, T_CLEAR = 0.20;
    static final int MIN_IV = 3, FIRST_CHECK = 4, ROLL = 5, CLEAR_N = 3;
    static final int SETTLE = 250, SEED_END = 750, GROUP = 175, EDGE = 40, MIN_DT = 2 * EDGE + 20, MAX_DT = 1000;
    static final double THR = 0.6;
    /** scipy butter(1, [12, 30], 'bandpass', fs=500): b0 0 -b0 / 1 a1 a2. */
    static final double B0 = 0.1019969994093202, A1 = -1.744979347978086, A2 = 0.7960060011813597;
    /** The blind-detector guard is on in the app (deepecg 17 Dec); the no-guard path exists for the tests only. Re-arm after a progress restart: not used (adds nothing). */
    static final boolean STALE_DECAY = true;
    static final int STALE = 750; static final double DECAY = 0.5;

    static final int OFF = 0, ON = 1, CLEARED = 2, DONE = 3;

    private final boolean staleDecay;
    // run state
    private boolean inRun; private long lastTs = -1; private int runN, runStartK;
    private final double[] ma = new double[10]; private double maSum; private int maN;
    private double bz1, bz2; private final double[] y5 = new double[5];
    private final double[] d = new double[2048];                               // rectified derivative, ring (index & 2047)
    private int procTo;                                                         // local maxima examined up to (exclusive)
    private boolean seeded; private final double[] hist = new double[8]; private int histN, lastAcc;
    private int pk = -1; private double pkH; private int pkPrev = -1; private double pkPrevH;
    private boolean pkScored = true;
    // reading state (state / decidedMedian read by the screen thread)
    private int frameK = -1, progStart = -1; private volatile int state = OFF; private boolean prevProg0 = true, decided;
    private final java.util.ArrayList<double[]> iv = new java.util.ArrayList<>();      // {ratio, frame index known}
    private int lowRun; volatile double decidedMedian = Double.NaN; volatile int decidedFrame = -1, clearedFrame = -1; int nIv;
    private String pendingLog;

    EarlyCue() { this(STALE_DECAY); }
    /** Tests only: staleDecay false = the detector as first simulated (no guard). */
    EarlyCue(boolean staleDecay) { this.staleDecay = staleDecay; reset(); }

    /** At the start of every reading (Live500.reset). */
    synchronized void reset() {
        inRun = false; endRun(); lastTs = -1; frameK = -1; progStart = -1; state = OFF; prevProg0 = true; decided = false; iv.clear(); lowRun = 0;
        decidedMedian = Double.NaN; decidedFrame = -1; clearedFrame = -1; nIv = 0; pendingLog = null;
    }
    private void endRun() {
        if (inRun && pk >= 0 && !pkScored) score();                               // the run ended: its last beat can no longer be replaced
        inRun = false; runN = 0; java.util.Arrays.fill(ma, 0); maSum = 0; maN = 0; bz1 = 0; bz2 = 0; java.util.Arrays.fill(y5, 0); procTo = 0;
        seeded = false; histN = 0; pk = -1; pkPrev = -1; pkScored = true;
    }

    int state() { return state; }
    boolean showing() { return state == ON; }

    /** One live R16 frame. Returns state() after it. Never throws on a short, cut or zero frame (returns the state unchanged). */
    synchronized int feed(byte[] f) {
        if (f == null || f.length < 1584 || (f[9] & 0xFF) != 16) return state;
        int before = state;
        int n = (f[32] & 0xFF) | ((f[33] & 0xFF) << 8);
        long ts = (f[15] & 0xFFL) | ((f[16] & 0xFFL) << 8) | ((f[17] & 0xFFL) << 16) | ((f[18] & 0xFFL) << 24);
        int prog = f[25] & 0xFF, code = f[23] & 0xFF;
        if (n <= 0) { endRun(); lastTs = ts; return state; }                   // a status-only frame is a gap for the filters (not counted)
        frameK++;
        if (code != 0) { if (state != DONE) state = DONE; lastTs = ts; return state; }   // verdict: the result takes over
        boolean start = prog > 0 && prevProg0;
        prevProg0 = prog == 0;
        if (start && progStart < 0) progStart = frameK;
        if (n != 500 || (inRun && ts != lastTs + 1)) endRun();
        lastTs = ts;
        if (n == 500) { if (!inRun) runStartK = frameK; inRun = true; for (int i = 0; i < 500; i++) sample(raw(f, i)); scan(); }
        evaluate();
        if (before != ON && state == ON) pendingLog = String.format(java.util.Locale.UK, "EARLY_CUE show frame=%d p5=%.3f", decidedFrame, decidedMedian);
        else if (before == ON && state == CLEARED) pendingLog = "EARLY_CUE clear frame=" + clearedFrame;
        return state;
    }

    /** The show / clear line of the last feed() that changed the cue, once (null when none). */
    synchronized String takeLog() { String s = pendingLog; pendingLog = null; return s; }

    static int raw(byte[] f, int i) { int b0 = f[34 + 3 * i] & 0xFF; int r = ((b0 & 3) << 16) | ((f[35 + 3 * i] & 0xFF) << 8) | (f[36 + 3 * i] & 0xFF); if ((r & 0x20000) != 0) r -= 0x40000; return r; }

    private void sample(double x) {
        maSum += x - ma[maN % 10]; ma[maN % 10] = x; maN++;
        double m = maSum / 10.0;                                                  // lfilter(ones(10)/10): zeros before the run start
        double y = B0 * m + bz1; bz1 = -A1 * y + bz2; bz2 = -B0 * m - A2 * y;     // DF2T, b1 = 0, b2 = -b0
        y5[4] = y5[3]; y5[3] = y5[2]; y5[2] = y5[1]; y5[1] = y5[0]; y5[0] = y;
        double v = runN < 4 ? 0.0 : -(y5[0] + 2 * y5[1] - 2 * y5[3] - y5[4]);
        if (v < 0 || runN < SETTLE) v = 0;
        d[runN & 2047] = v; runN++;
    }

    private void scan() {
        if (!seeded) {
            if (runN < SEED_END) return;
            double s = 0; for (int i = SETTLE; i < SEED_END; i++) s = Math.max(s, d[i & 2047]);
            hist[0] = s; histN = 1; seeded = true; procTo = 1; lastAcc = SETTLE;
        }
        for (int p = Math.max(procTo, 1); p < runN - 1; p++) {
            // a peak is final once 175 samples have passed it (no later local maximum can replace it)
            if (pk >= 0 && !pkScored && p >= pk + GROUP) score();
            double h = d[p & 2047];
            if (!(h >= d[(p - 1) & 2047] && h > d[(p + 1) & 2047])) continue;
            if (staleDecay && p - lastAcc > STALE) { for (int i = 0; i < 8; i++) hist[i] *= DECAY; lastAcc = p; }
            if (h < THR * medHist()) continue;
            lastAcc = p;
            if (pk >= 0 && p - pk < GROUP) { if (h > pkH) { pk = p; pkH = h; hist[(histN - 1) % 8] = h; } continue; }
            if (pk >= 0 && !pkScored) score();
            pkPrev = pk; pkPrevH = pkH; pk = p; pkH = h; pkScored = false; hist[histN % 8] = h; histN++;
        }
        procTo = Math.max(procTo, runN - 1);
        if (pk >= 0 && !pkScored && runN - 1 >= pk + GROUP) score();
    }

    private double medHist() { int k = Math.min(histN, 8); double[] w = new double[k]; for (int i = 0; i < k; i++) w[i] = hist[(histN - k + i) % 8]; java.util.Arrays.sort(w); return k % 2 == 1 ? w[k / 2] : 0.5 * (w[k / 2 - 1] + w[k / 2]); }

    /** pk is final: score the interval pkPrev..pk. Known in the frame that holds sample pk + 175. */
    private void score() {
        pkScored = true;
        if (pkPrev < 0) return;
        int dt = pk - pkPrev; if (dt > MAX_DT || dt < MIN_DT) return;
        double mx = 0; for (int i = pkPrev + EDGE; i < pk - EDGE; i++) mx = Math.max(mx, d[i & 2047]);
        iv.add(new double[] { mx / (0.5 * (pkPrevH + pkH)), runStartK + (pk + GROUP) / 500 }); nIv++;
    }

    private double medSince(int a, int b) {      // intervals known in frames a..b
        java.util.ArrayList<Double> w = new java.util.ArrayList<>();
        for (double[] x : iv) if (x[1] >= a && x[1] <= b) w.add(x[0]);
        if (w.size() < MIN_IV) return Double.NaN;
        java.util.Collections.sort(w); int k = w.size(); return k % 2 == 1 ? w.get(k / 2) : 0.5 * (w.get(k / 2 - 1) + w.get(k / 2));
    }

    private void evaluate() {
        if (progStart < 0 || state == DONE) return;
        if (!decided && frameK >= progStart + FIRST_CHECK) {
            double m = medSince(progStart, frameK);
            if (!Double.isNaN(m)) { decided = true; decidedMedian = m; decidedFrame = frameK; if (m > T_CUE) { state = ON; lowRun = 0; return; } }
        }
        if (state == ON) {
            double m5 = medSince(frameK - (ROLL - 1), frameK);
            lowRun = !Double.isNaN(m5) && m5 < T_CLEAR ? lowRun + 1 : 0;
            if (lowRun >= CLEAR_N) { state = CLEARED; clearedFrame = frameK; }
        }
    }

    /** One line for the app log at the reading's end: "EARLY_CUE p5=0.412 at=13 shown=1 cleared=no iv=27". */
    synchronized String logLine() {
        return String.format(java.util.Locale.UK, "EARLY_CUE p5=%s at=%d shown=%d cleared=%s iv=%d", Double.isNaN(decidedMedian) ? "none" : String.format(java.util.Locale.UK, "%.3f", decidedMedian),
                decidedFrame, decidedMedian > T_CUE ? 1 : 0, clearedFrame >= 0 ? String.valueOf(clearedFrame) : "no", nIv);
    }
}
