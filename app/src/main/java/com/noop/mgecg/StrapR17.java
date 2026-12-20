// FILE VERSION 0.147.0 (19 Dec 2026): (R2) STRAPR17 CHAIN (s146.3, ECGMISC r17final.py / r17model.py): R17 = trunc(HP_Q24(floor(FIR(trunc(notch(trunc uv)))))): the high-pass now runs on floor(Z) with the Q24-truncated coefficients (HPQ_*, DF1) and R17 is the truncated high-pass output (was trunc(Z - rint(Z - HP(Z))) with the -1.1e-8 fudge); held pairs (499 readings, 6,147,326 samples): 97.55 % exact (was 96.63 %). Display only (CrossChecks / EcgR17Fit model).
// FILE VERSION 0.116.0 (6 Dec 2026): new. Sample-exact model of the strap firmware's R16 -> R17 chain (decoded 6 Dec 2026), streaming + batch + integrity check. Pure Java 8, no Android.
package com.noop.mgecg;

import java.util.Locale;

/**
 * The strap's filtered 100 Hz stream (R17, integer microvolts) rebuilt from the 500 Hz R16 counts of the same reading.
 *
 * Firmware chain, per R16 sample n (all filter arithmetic in double; the four quantisers are what make it sample-exact):
 *   x[n] = (c[n] x 1,000,000) / 15,728,640                integer uV, truncated toward zero (K = 1e6 / (2^17 x 120) = 0.0635783 uV/count)
 *   s[n] = trunc0( N60( N50( x ) ) )                      RBJ notch biquads 50 Hz and 60 Hz, Q 5, unity DC gain; output truncated, state kept in full precision
 *   Z[n] = sum h[m] s[n-m], m = 0..59                     60-tap linear-phase low-pass, DC gain 1.00818 (LS fit on 121k samples, symmetric)
 *   B[n] = Z[n] - HP(Z)[n]                                baseline; HP = 2nd-order Butterworth high-pass 0.5 Hz, Q 0.7071, bilinear at 500 Hz
 *   R17[j] = trunc0( Z[n] - rint(B[n]) ),  n = 5j - 102   decimation by 5; R17[j] lines up with R16[5j] by index (first frames 245 / 49 samples)
 * The HP denominator is the textbook one moved by -1.1e-8 on a1 and a2 (A(1) 0.06 % lower, as if the corner were 0.49988 Hz): the rounding of B
 * makes the output sensitive to 1e-8 there and the shift lifts exact samples from 95.9 % to 96.7 %. Its origin is not known (INFERRED).
 * Test on 12 held pulls of 6 Dec (A, B, C) + the post-reboot pull of strap A: see report r17 of 6 Dec 2026.
 *
 * Use: new StrapR17() starts from zero state, as the firmware does at ECG start; push R16 counts in order, pull R17 values (index = R17 sample number).
 * run(int[]) does a whole reading; check(r16, r17) compares a reading's real R17 with the model and flags seconds that do not match.
 */
public final class StrapR17 {

    // ------------------------------------------------------------------ constants
    /** Firmware conversion: x = (count x UV_NUM) / UV_DEN with truncating long division. */
    public static final long UV_NUM = 1000000L, UV_DEN = 15728640L;
    /** 1e6 / (2^17 x 120) = 0.0635782877604 uV per R16 count (the app's 0.06358 is a rounded copy). */
    public static final double UV_PER_COUNT = 1e6 / 15728640.0;
    public static final int FS = 500, DECIM = 5, OFFSET = 102, TAPS = 60;
    /** First R17 index whose input lies inside the R16 array (5 x 21 - 102 = 3). */
    public static final int FIRST_INDEX = 21;
    /** Design values of the firmware high-pass and notches (for display and for code that still filters on its own). */
    public static final double HP_CORNER_HZ = 0.5, HP_Q = 0.7071067811865476, NOTCH_Q = 5.0;
    /** R17[j] is centred on R16 sample 5j - 131.5: the content of R17 is 0.263 s older than the R16 sample of the same index x 5. */
    public static final double DELAY_S = (OFFSET + (TAPS - 1) / 2.0) / FS;
    /** Gain of the chain at 0 Hz, R17 uV per firmware uV (equiripple crest; the passband ripple centre is 0.9996). */
    public static final double LP_DC_GAIN = 1.0081791217533551;

    // RBJ notches: b = {B0, A1, B0}, a = {1, A1, A2}
    private static final double N50_B0 = 0.94448458877032793, N50_A1 = -1.5282081664808578, N50_A2 = 0.88896917754065596;
    private static final double N60_B0 = 0.93593110693958725, N60_A1 = -1.3645288287735065, N60_A2 = 0.8718622138791744;
    // high-pass: b = HP_B0 x {1, -2, 1}, a = {1, HP_A1, HP_A2}
    private static final double HP_B0 = 0.99556698656926557, HP_B1 = -1.9911339731385311, HP_A1 = -1.9911143324339067, HP_A2 = 0.99115361384315537;
    // 0.147.0 R2: the high-pass the strap runs (ECGMISC 19 Dec, r17final.py): DF1 biquad on floor(Z) with Q24-truncated coefficients; R17 = trunc of its output      // 0.147.0 R2
    static final double HPQ_B0 = 0.9955669641494751, HPQ_B1 = -2 * HPQ_B0, HPQ_A1 = -1.9911142587661743, HPQ_A2 = 0.9911535382270813;      // 0.147.0 R2
    // low-pass, first half (taps 30..59 mirror these)
    private static final double[] H = {
            -5.5812605187992066e-05, 0.00029318074275971439, 0.00071610305911026936, 0.0014568496501406679, 0.0021902055206841041,
            0.0026341271944453374, 0.0024196336613449753, 0.0012288744946775229, -0.00085349614933029328, -0.0034785878154055708,
            -0.0057924823957553337, -0.0066534578832406367, -0.0052598199711270796, -0.0012153070044404095, 0.0047183639515953274,
            0.010869748915070244, 0.014845094921852372, 0.014242754392974174, 0.0078369376118717256, -0.0039315902989933583,
            -0.018244771649329153, -0.030416773356795043, -0.034782212290669266, -0.026647632748783248, -0.0035699432471316076,
            0.033199059364242035, 0.078588588371416634, 0.1246150179842314, 0.16205184352649293, 0.18308506492995716
    };

    /** The 60 low-pass taps (copy). */
    public static double[] lpTaps() { double[] h = new double[TAPS]; for (int i = 0; i < 30; i++) { h[i] = H[i]; h[TAPS - 1 - i] = H[i]; } return h; }

    /** Firmware integer microvolts of one R16 count. */
    public static long uv(int count) { return ((long) count * UV_NUM) / UV_DEN; }

    // ------------------------------------------------------------------ streaming state
    private double p1, p2, q1, q2;          // notch 50: x[n-1], x[n-2], y[n-1], y[n-2]
    private double r1, r2, t1, t2;          // notch 60
    private final double[] s = new double[TAPS];  // circular history of s
    private int pos;                        // next write position in s
    private double z1, z2, y1, y2;          // high-pass on Z
    private long n;                         // R16 samples pushed so far (index of the next one)
    private int[] qv = new int[16]; private int qHead, qSize; private long qIndex;   // R17 output queue, qIndex = R17 index of qv[qHead]

    /** Zero state, as the firmware at ECG start. */
    public StrapR17() { }

    /** Back to zero state; the next push is R16 index 0 again. */
    public void reset() {
        p1 = p2 = q1 = q2 = r1 = r2 = t1 = t2 = z1 = z2 = y1 = y2 = 0; java.util.Arrays.fill(s, 0); pos = 0; n = 0; qHead = qSize = 0; qIndex = 0;
    }

    /**
     * Steady state for a constant input `count` (use when starting mid-stream, e.g. after a gap). Keeps the R16 index; R17 output then needs about 3 s
     * (the baseline's memory) before it can be exact again.
     */
    public void prime(int count) {
        double x = uv(count);
        p1 = p2 = q1 = q2 = r1 = r2 = t1 = t2 = x;
        java.util.Arrays.fill(s, x);
        double z = x * LP_DC_GAIN;
        // was: z1 = z2 = z; y1 = y2 = 0;      // 0.147.0 R2 (was)
        z1 = z2 = Math.floor(z); y1 = y2 = 0;      // 0.147.0 R2: steady state of the HP input (floor(Z))
    }

    /** Test hooks (StrapR17Test gaps): high-pass state to zero; R16 index override after reset(). */
    void hpZero() { z1 = z2 = y1 = y2 = 0; }
    void setIndex(long i) { n = i; }

    /** R16 samples pushed so far. */
    public long samplesIn() { return n; }

    /** Push one R16 count (the reading's samples in order, no gaps). At most one R17 value becomes available. */
    public void push(int count) {
        double x = (double) (((long) count * UV_NUM) / UV_DEN);
        double w = N50_B0 * x + N50_A1 * p1 + N50_B0 * p2 - N50_A1 * q1 - N50_A2 * q2;
        p2 = p1; p1 = x; q2 = q1; q1 = w;
        double u = N60_B0 * w + N60_A1 * r1 + N60_B0 * r2 - N60_A1 * t1 - N60_A2 * t2;
        r2 = r1; r1 = w; t2 = t1; t1 = u;
        s[pos] = (double) (long) u;
        // Z = sum h[m] s[n-m]; newest at pos, symmetric taps folded
        double z = 0;
        int a = pos, b = pos + 1; if (b == TAPS) b = 0;   // a walks back from s[n], b walks forward from s[n-59]
        for (int m = 0; m < 30; m++) {
            z += H[m] * (s[a] + s[b]);
            if (--a < 0) a = TAPS - 1;
            if (++b == TAPS) b = 0;
        }
        if (++pos == TAPS) pos = 0;
        // was: double y = HP_B0 * z + HP_B1 * z1 + HP_B0 * z2 - HP_A1 * y1 - HP_A2 * y2;      // 0.147.0 R2 (was)
        double zf = Math.floor(z), y = HPQ_B0 * zf + HPQ_B1 * z1 + HPQ_B0 * z2 - HPQ_A1 * y1 - HPQ_A2 * y2;      // 0.147.0 R2: HP_Q24 (Q24-truncated coefficients, DF1) on floor(Z)
        // was: z2 = z1; z1 = z; y2 = y1; y1 = y;      // 0.147.0 R2 (was)
        z2 = z1; z1 = zf; y2 = y1; y1 = y;      // 0.147.0 R2: the HP input history is floor(Z)
        if ((n + OFFSET) % DECIM == 0) {
            // was: double base = z - y;      // 0.147.0 R2 (was)
            // was: enqueue((n + OFFSET) / DECIM, (int) (long) (z - Math.rint(base)));      // 0.147.0 R2 (was)
            enqueue((n + OFFSET) / DECIM, (int) (long) y);      // 0.147.0 R2: R17 = trunc(HP_Q24(floor(Z))): 97.55 % exact on the 499 held pairs (was 96.63 %)
        }
        n++;
    }

    /** Push counts[off .. off+len-1]. */
    public void push(int[] counts, int off, int len) { for (int i = off; i < off + len; i++) push(counts[i]); }

    /** R17 values ready to pull. */
    public int available() { return qSize; }

    /** R17 index j of the next value pull() returns (it lines up with R16 index 5j). */
    public long nextIndex() { return qIndex; }

    /** Next R17 value (integer uV, as the strap sends it). */
    public int pull() {
        if (qSize == 0) throw new IllegalStateException("no R17 value ready");
        int v = qv[qHead]; qHead = (qHead + 1) % qv.length; qSize--; qIndex++; return v;
    }

    private void enqueue(long j, int v) {
        if (qSize == 0) qIndex = j;
        if (qSize == qv.length) { int[] g = new int[qv.length * 2]; for (int i = 0; i < qSize; i++) g[i] = qv[(qHead + i) % qv.length]; qv = g; qHead = 0; }
        qv[(qHead + qSize) % qv.length] = v; qSize++;
    }

    // ------------------------------------------------------------------ batch
    /** Model R17 of a whole reading. r17[j] is valid for j >= firstIndex (earlier entries 0); r17[j] lines up with R16[5j]. */
    public static final class Batch {
        public final int[] r17; public final int firstIndex, offset, decim;
        Batch(int[] r17) { this.r17 = r17; this.firstIndex = FIRST_INDEX; this.offset = OFFSET; this.decim = DECIM; }
    }

    /** Runs the chain from zero state over r16 (counts, the reading's complete stored R16 from its first sample). */
    public static Batch run(int[] r16) { return run(r16, false); }

    /** midReading: r16 starts mid-reading (frame boundary); the chain is primed with r16[0] and needs about 4 s to become exact. */
    public static Batch run(int[] r16, boolean midReading) {
        int n17 = r16.length == 0 ? 0 : (r16.length - 1 + OFFSET) / DECIM + 1;
        int[] out = new int[n17];
        StrapR17 f = new StrapR17();
        if (midReading && r16.length > 0) f.prime(r16[0]);
        for (int c : r16) { f.push(c); while (f.available() > 0) { long j = f.nextIndex(); out[(int) j] = f.pull(); } }
        return new Batch(out);
    }

    // ------------------------------------------------------------------ integrity check
    /** R16 rail (62 x 2048 counts): amplifier limit; fast recovery follows it. */
    public static final int RAIL = 126976;
    /** Thresholds from the 6 Dec test (report r17): see check(). */
    public static final int BLANK_RUN = 5;            // real R17 zero runs of 5+ samples are firmware blanking (start, lead-off): not compared
    public static final int BLANK_SETTLE = 400;       // R17 samples (4 s) after a blank, and at the start of the arrays: baseline settling (not reproduced)
    public static final int BAD_GUARD16 = 1000;       // R16 samples (2 s) after a rail / fast-recovery / lead-off sample: firmware output differs there
    public static final int MIN_SAMPLES_SEC = 50;     // a second is judged only with 50+ compared samples
    public static final double SEC_EXACT_MIN = 0.70;  // suspect second: fewer than 70 % exact ...
    public static final int SEC_ABS_MAX = 3;          // ... or any |error| >= 3 counts

    public static final class Result {
        public int compared;            // R17 samples compared
        public double rms = Double.NaN, exactFrac = Double.NaN;
        public int maxAbs;
        public int judgedSeconds;
        public int worstSecond = -1;    // second (R17 frame: 0 = the first frame, 49 samples at reading start, then 100 each) with the lowest exact share
        public double worstSecondExact = Double.NaN;
        public int[] suspectSeconds = new int[0];
        public int firstSuspect = -1;   // set when every judged second from here to the end is suspect (2+): a dropped or extra R16 sample
        public double[] secExact = new double[0];   // per second: exact share, NaN if not judged
        public int[] secMaxAbs = new int[0];        // per second: largest |error|

        public String toLog() {
            return String.format(Locale.US, "R17_CHECK n=%d exact=%.4f rms=%.3f max=%d judged_s=%d worst_s=%d worst_exact=%.3f suspect=%d first_suspect=%d",
                    compared, exactFrac, rms, maxAbs, judgedSeconds, worstSecond, worstSecondExact, suspectSeconds.length, firstSuspect);
        }
    }

    /** Second (R17 frame) of R17 index j, for the standard 49-sample first frame. */
    public static int secondOf(int j) { return secondOf(j, 49); }

    /** Second (R17 frame) of R17 index j when the arrays' first R17 frame has firstFrame samples (49 at reading start, 100 from a full frame). */
    public static int secondOf(int j, int firstFrame) { return j < firstFrame ? 0 : 1 + (j - firstFrame) / 100; }

    /** check() with rail samples (|count| >= RAIL) as the only known bad R16 samples. */
    public static Result check(int[] r16, int[] r17) { return check(r16, r17, null); }

    /**
     * Compares a reading's real R17 (r17[j], from its first R17 sample) with the model run on its stored R16 counts (r16[i], from its first sample,
     * complete). r16Bad (may be null) marks R16 samples with lead-off, fast recovery or rail from the frames; rail counts are always bad.
     * The arrays may also start mid-reading at a frame boundary (R16 start index = 5 x R17 start index, e.g. after a lost R16 frame).
     * Not compared: j < FIRST_INDEX + BLANK_SETTLE (model start-up); real zero runs of BLANK_RUN+ samples and BLANK_SETTLE samples after each; R17 whose R16 window
     * [5j - 161 - BAD_GUARD16, 5j - 102] holds a bad sample.
     */
    public static Result check(int[] r16, int[] r17, boolean[] r16Bad) { return check(r16, r17, r16Bad, 49); }

    /** As check(r16, r17, r16Bad); seconds counted from a first R17 frame of firstFrame samples (100 when the arrays start at a full frame). */
    public static Result check(int[] r16, int[] r17, boolean[] r16Bad, int firstFrame) {
        Result res = new Result();
        int[] m = run(r16).r17;
        int n = Math.min(m.length, r17.length);
        boolean[] skip = new boolean[n];
        for (int j = 0; j < n; ) {
            if (r17[j] != 0) { j++; continue; }
            int e = j; while (e < n && r17[e] == 0) e++;
            if (e - j >= BLANK_RUN) for (int k = j; k < Math.min(n, e + BLANK_SETTLE); k++) skip[k] = true;
            j = e;
        }
        int[] badCum = new int[r16.length + 1];
        for (int i = 0; i < r16.length; i++) badCum[i + 1] = badCum[i] + ((Math.abs(r16[i]) >= RAIL || (r16Bad != null && i < r16Bad.length && r16Bad[i])) ? 1 : 0);
        int nsec = secondOf(Math.max(0, n - 1), firstFrame) + 1;
        int[] sc = new int[nsec], se = new int[nsec], smax = new int[nsec];
        long ex = 0; double ss = 0; int cnt = 0, mx = 0;
        for (int j = FIRST_INDEX + BLANK_SETTLE; j < n; j++) {
            if (skip[j]) continue;
            int hi = Math.min(5 * j - OFFSET, r16.length - 1), lo = Math.max(0, 5 * j - OFFSET - (TAPS - 1) - BAD_GUARD16);
            if (badCum[hi + 1] - badCum[lo] > 0) continue;
            int d = Math.abs(r17[j] - m[j]); int sec = secondOf(j, firstFrame);
            cnt++; ss += (double) d * d; if (d == 0) { ex++; se[sec]++; } if (d > mx) mx = d; sc[sec]++; if (d > smax[sec]) smax[sec] = d;
        }
        res.compared = cnt; res.maxAbs = mx; res.secMaxAbs = smax; res.secExact = new double[nsec];
        for (int k = 0; k < nsec; k++) res.secExact[k] = sc[k] >= MIN_SAMPLES_SEC ? se[k] / (double) sc[k] : Double.NaN;
        if (cnt == 0) return res;
        res.rms = Math.sqrt(ss / cnt); res.exactFrac = ex / (double) cnt;
        int[] sus = new int[nsec]; int ns = 0; double worst = 2;
        for (int k = 0; k < nsec; k++) {
            if (sc[k] < MIN_SAMPLES_SEC) continue;
            res.judgedSeconds++;
            double f = se[k] / (double) sc[k];
            if (f < worst) { worst = f; res.worstSecond = k; }
            if (f < SEC_EXACT_MIN || smax[k] >= SEC_ABS_MAX) sus[ns++] = k;
        }
        if (res.worstSecond >= 0) res.worstSecondExact = worst;
        res.suspectSeconds = java.util.Arrays.copyOf(sus, ns);
        int run = 0, start = -1;
        for (int k = nsec - 1; k >= 0; k--) {
            if (sc[k] < MIN_SAMPLES_SEC) continue;
            if (java.util.Arrays.binarySearch(res.suspectSeconds, k) < 0) break;
            run++; start = k;
        }
        if (run >= 2) res.firstSuspect = start;
        return res;
    }
}
