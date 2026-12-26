package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (BELTLIVE) NEW. The engine of the page 'Belt live': the Polar H10's ECG taken frame by frame as it arrives (or as it is read back from the recorder's own csv, the same
//   frames), its beats, gaps, early beats, sudden fast runs and long gaps, the signal's state, and the last 10 minutes for the page. Pure Java, no Android, no file, no clock of its own: BeltLiveRead feeds it.
//   TIME: only a frame's LAST sample carries the belt's own time; the samples between two such times are spread evenly (about 129.9 a second, not 130). A hole in the times cuts the chain: no gap is ever
//   measured across it.
//   BEATS: 5-25 Hz without delay error (a symmetric filter, so everything is known 0.2 s late), squared, averaged over 0.1 s, against a quarter of the largest of the last 2 s and the next 0.5 s, held between
//   limits from the last beats. Each beat has the likeness of its spike to the running pattern (like) and the unrest between the spikes (rough).
//   SUDDEN CHANGE: 4 or more gaps of 0.6 s or less in a row, coming within two beats out of a rhythm under 90 a minute, with the body still. A gap over 2 s counts with the same good spikes on both sides and
//   nothing between them. It MARKS, it does not judge. Limits of every rule: see the report of the build. Research only, not a medical device, not an alarm.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class BeltLive {
    static final double FS = 129.9;
    static final int KEEP = 130 * 600, MASK_N = 1024 * 80;                     // the ring: 10 minutes and a little
    static final int TAPS = 53, HALF = 26, MWI = 6, AHEAD = 65, BACK = 260, DEAD = 36;      // samples: filter, energy window, look ahead (0.5 s), look back (2 s), shortest gap (0.28 s)
    static final double FAST = 0.600, SLOW = 0.667, DROP = 0.80, LONG_S = 2.0;
    static final int RUN_N = 4;
    static final double STILL_MG = ChestAcc.MOVE_MG;

    /** Signal states. */
    static final int NONE = 0, WAIT = 1, GOOD = 2, SLIP = 3, DRY = 4;

    /** One beat. at = sample number (fraction), t = seconds on the belt's clock, gap = seconds since the beat before (NaN after a hole or at the start). */
    static final class Beat { double at, t, gap = Double.NaN, amp, like, rough; boolean good, early, fast; float[] w; }

    static final int RUN = 1, GAP = 2, MARK = 3, FEW = 4;
    /** One marked moment. from / to on the belt's clock; beats = fast gaps; rate = mean a minute; before = the median gap before; still: 1 yes, 0 no, -1 no movement data; ms = phone time. */
    static final class Event { int kind, beats, still = -1; double from, to = Double.NaN, rate, before, top; long ms; String word = ""; boolean open, sure; long i0, i1; }

    interface Out {
        /** A run reached four fast beats (live hint, may still be taken back when the body turns out to have moved). */
        void hint(Event e);
        /** The moment is complete: 60 s after it are in (or the recording ended). The samples are still in the ring. */
        void done(Event e);
    }
    Out out;

    // ---- the ring (index = sample number modulo the length)
    private final float[] x = new float[MASK_N], y = new float[MASK_N], en = new float[MASK_N];
    private final double[] ts = new double[MASK_N];
    private long n, brk;                      // samples taken; first sample after the last hole
    private long scan;                        // energy decided up to here
    private double lastEnd = Double.NaN; private long lastNs = Long.MIN_VALUE;
    double off = Double.NaN;                  // phone seconds minus belt seconds
    long lastMs, holes;
    private static final double[] H = taps();
    private static int m(long i) { return (int) (i % MASK_N); }

    private static double[] taps() {
        double[] h = new double[TAPS]; double a = 5 / FS, b = 25 / FS;
        for (int i = 0; i < TAPS; i++) { int k = i - HALF; double w = 0.54 + 0.46 * Math.cos(Math.PI * k / HALF); h[i] = w * (k == 0 ? 2 * (b - a) : (Math.sin(2 * Math.PI * b * k) - Math.sin(2 * Math.PI * a * k)) / (Math.PI * k)); }
        double s = 0; for (double v : h) s += v; for (int i = 0; i < TAPS; i++) h[i] -= s / TAPS;      // no level comes through
        return h;
    }

    long count() { return n; }
    long first() { return Math.max(base, n - KEEP); }
    private long base;                        // first sample after the belt's clock was last set back: older ones carry later times
    /** The belt's clock starts again when it was off the skin: what waits is given out now, with its own ECG; the counts and the start move onto the new clock (o = its phone seconds minus belt seconds). */
    private void setBack(double o) {
        hole(); flush(true); base = n; if (Double.isNaN(off)) return; double old = off; off = o; double d = old - o; startT += d; long q = Math.round(d / 60);
        long[] k = mk.clone(); int[][] c = mc.clone(); double[] a = ms2.clone(), b = mg.clone(); Arrays.fill(mk, 0); for (int i = 0; i < MIN_N; i++) { mc[i] = new int[5]; ms2[i] = mg[i] = 0; }
        for (int i = 0; i < MIN_N; i++) if (k[i] + q > 0 && k[i] > 0) { int p = (int) ((k[i] + q) % MIN_N); mk[p] = k[i] + q; mc[p] = c[i]; ms2[p] = a[i]; mg[p] = b[i]; }
    }
    double timeOf(long i) { return ts[m(i)]; }
    float raw(long i) { return x[m(i)]; }
    /** True when a hole in the data lies just before sample i. */
    boolean holeAt(long i) { return i > first() && (ts[m(i)] - ts[m(i - 1)] > 1.6 / FS || ts[m(i)] < ts[m(i - 1)]); }
    double newest() { return n == 0 ? Double.NaN : ts[m(n - 1)]; }

    /** The recording was stopped: what is open is closed, moments still waiting for their 60 s are given out as they are. */
    void cut() { hole(); flush(true); }
    private void hole() { closeRun(true); brk = n; scan = Math.max(scan, n); lastEnd = Double.NaN; lastNs = Long.MIN_VALUE; pend = null; prev = null; hist = 0; fastN = 0; upFrom = -1; }

    /** One frame as it came: phoneMs = arrival, ns = the belt's time of the last sample, k samples in microvolts. */
    void frame(long phoneMs, long ns, int[] uv, int k) {
        if (k <= 0 || k > 2000) return;
        double end = ns / 1e9;
        if (lastNs != Long.MIN_VALUE && ns <= lastNs) { if (ns > lastNs - 5000000000L) return; setBack(phoneMs / 1e3 - end); }       // the same frame again; or the belt's clock was set back
        double step = 1 / FS;
        if (!Double.isNaN(lastEnd)) { double d = (end - lastEnd) / k; if (Math.abs(d * FS - 1) < 0.06) step = d; else { holes++; if (!Double.isNaN(off) && Math.abs(phoneMs / 1e3 - end - off) > 5) setBack(phoneMs / 1e3 - end); else hole(); } }
        for (int i = 0; i < k; i++) {
            int p = m(n); x[p] = uv[i]; ts[p] = end - (k - 1 - i) * step; y[p] = 0; en[p] = 0; n++;
            long c = n - 1 - HALF; if (c - HALF >= brk) { double s = 0; for (int j = 0; j < TAPS; j++) s += H[j] * x[m(c - HALF + j)]; y[m(c)] = (float) s; }
            long q = c - MWI; if (q - MWI >= brk + HALF) { float s = 0; for (int j = -MWI; j <= MWI; j++) { float v = y[m(q + j)]; s += v * v; } en[m(q)] = s / (2 * MWI + 1); }
        }
        lastEnd = end; lastNs = ns; lastMs = phoneMs;
        double o = phoneMs / 1e3 - end; if (Double.isNaN(off) || Math.abs(o - off) > 5) off = o; else off += (o < off ? 0.2 : 0.002) * (o - off);      // the quickest arrivals are the truest
        run(); flush(false);
    }

    // ---- movement: SD of the belt's acceleration per second of the belt's clock, and the last 30 minutes of it for the readers of ChestAcc
    static final int ACC_S = 2048;
    private final double[] a0 = new double[ACC_S], ax = new double[ACC_S], ay = new double[ACC_S], az = new double[ACC_S], sq = new double[ACC_S]; private final long[] as = new long[ACC_S];
    long accFrames; double accEnd = Double.NaN; private double accOff;
    void acc(long phoneMs, long ns, int[] v3, int k) {
        if (k <= 0) return; double end = ns / 1e9; accFrames++;
        if (!Double.isNaN(accEnd) && end < accEnd - 5) {      // the belt's clock started again: the kept seconds move onto the new one, the raw half hour begins afresh
            long q = Math.round(accOff - (phoneMs / 1e3 - end)); long[] s = as.clone(); double[][] v = {a0.clone(), ax.clone(), ay.clone(), az.clone(), sq.clone()}; Arrays.fill(as, 0); keep.clear();
            for (int i = 0; i < ACC_S; i++) if (s[i] > 0 && s[i] + q > 0) { int p = (int) ((s[i] + q) % ACC_S); as[p] = s[i] + q; a0[p] = v[0][i]; ax[p] = v[1][i]; ay[p] = v[2][i]; az[p] = v[3][i]; sq[p] = v[4][i]; }
        }
        accOff = phoneMs / 1e3 - end;
        short[] v = new short[3 * k]; for (int i = 0; i < v.length; i++) v[i] = (short) Math.max(-32000, Math.min(32000, v3[i])); keep.addLast(new Object[] {phoneMs, ns, v}); while (keep.size() > KEEP_ACC) keep.removeFirst();
        for (int i = 0; i < k; i++) {
            long s = (long) Math.floor(end - (k - 1 - i) / 25.0); int p = (int) (s % ACC_S); if (p < 0) continue; if (as[p] != s) { as[p] = s; a0[p] = ax[p] = ay[p] = az[p] = sq[p] = 0; }
            double X = v3[3 * i], Y = v3[3 * i + 1], Z = v3[3 * i + 2], c = ++a0[p], a = X - ax[p], b = Y - ay[p], e = Z - az[p];
            ax[p] += a / c; ay[p] += b / c; az[p] += e / c; sq[p] += a * (X - ax[p]) + b * (Y - ay[p]) + e * (Z - az[p]);
        }
        accEnd = end;
    }
    private static final int KEEP_ACC = 1290;      // about 30 minutes of frames of 36 samples
    private final java.util.ArrayDeque<Object[]> keep = new java.util.ArrayDeque<Object[]>();
    /** The last `secs` seconds of the acceleration as a finished ChestAcc (its own rules for breathing, side and walking); null without data. */
    ChestAcc chest(int secs) { return chest(accKept(), secs); }
    /** The kept frames, to be worked on without holding the engine. */
    List<Object[]> accKept() { return new ArrayList<Object[]>(keep); }
    static ChestAcc chest(List<Object[]> keep, int secs) {
        if (keep.isEmpty()) return null; long end = (Long) keep.get(keep.size() - 1)[1]; ChestAcc c = new ChestAcc(); int[][] b = new int[3][]; long[] t = null;
        for (Object[] f : keep) {
            long ns = (Long) f[1]; if (ns < end - secs * 1000000000L || ns > end) continue; short[] v = (short[]) f[2]; int k = v.length / 3; if (t == null || t.length < k) { t = new long[k]; for (int i = 0; i < 3; i++) b[i] = new int[k]; }
            for (int i = 0; i < k; i++) { t[i] = ns - (k - 1 - i) * 39062500L; for (int j = 0; j < 3; j++) b[j][i] = v[3 * i + j]; }
            c.frame((Long) f[0], t, b[0], b[1], b[2], k);
        }
        c.finish(); return c.seconds() < 10 ? null : c;
    }
    /** Breaths a minute over the last 5 minutes (NightChest's way: ChestAcc.fives, the last clear minute when 5 minutes are not clear); NaN = not clear. */
    static double breath(ChestAcc c) {
        if (c == null) return Double.NaN; List<ChestAcc.Win> w = c.fives(); if (!w.isEmpty() && w.get(w.size() - 1).clear) return w.get(w.size() - 1).perMin;
        w = c.minutes(); for (int i = w.size() - 1; i >= Math.max(0, w.size() - 3); i--) if (w.get(i).clear) return w.get(i).perMin; return Double.NaN;
    }
    /** The mean lean (mg) of the last still seconds (at most 10 of the last 12); null when he moves or nothing is known. */
    double[] lean() {
        if (Double.isNaN(accEnd)) return null; double[] v = new double[3]; int c = 0; long z = (long) Math.floor(accEnd) - 1;
        for (long s = z; s > z - 12 && c < 10; s--) { double[] q = leanAt(s); if (q == null || moveAt(s) > STILL_MG) continue; for (int j = 0; j < 3; j++) v[j] += q[j]; c++; }
        if (c < 5) return null; for (int j = 0; j < 3; j++) v[j] /= c; return v;
    }

    // ---- for the page
    /** Samples with from <= time < to into v and t (seconds after from); returns how many. A NaN stands where data are missing. */
    int window(double from, double to, float[] v, float[] t) {
        long a = first(), z = n; while (a < z) { long q = (a + z) >>> 1; if (ts[m(q)] < from) a = q + 1; else z = q; }
        int c = 0; for (long i = a; i < n && ts[m(i)] < to && c < v.length - 1; i++) { if (c > 0 && holeAt(i)) { t[c] = (float) (ts[m(i)] - from); v[c++] = Float.NaN; if (c >= v.length) break; } t[c] = (float) (ts[m(i)] - from); v[c++] = x[m(i)]; }
        return c;
    }
    /** Beats between two times, oldest first. */
    List<Beat> between(double from, double to) { List<Beat> o = new ArrayList<Beat>(); for (int i = 0; i < beatCount(); i++) { Beat b = back(i); if (b == null || b.at < base || b.t < from) break; if (b.t < to) o.add(0, b); } return o; }

    /** Movement (mg) in second s of the belt's clock; NaN = not known. */
    double moveAt(long s) { int p = (int) (s % ACC_S); return p < 0 || as[p] != s || a0[p] < 12 ? Double.NaN : Math.sqrt(Math.max(0, sq[p]) / a0[p]); }
    double[] leanAt(long s) { int p = (int) (s % ACC_S); return p < 0 || as[p] != s || a0[p] < 12 ? null : new double[] {ax[p], ay[p], az[p]}; }
    /** 1 still, 0 moved, -1 not known (over half of the seconds missing) for the seconds a..z: still when at most a quarter of them move. */
    int still(double a, double z) { int k = 0, mv = 0, all = 0; for (long s = (long) Math.floor(a); s <= (long) Math.floor(z); s++) { all++; double v = moveAt(s); if (Double.isNaN(v)) continue; k++; if (v > STILL_MG) mv++; } return k * 2 < all || k == 0 ? -1 : mv * 4 <= k ? 1 : 0; }

    // ---- beats
    private static final int NB = 2048;
    private final Beat[] beats = new Beat[NB]; long beatN;
    private Beat pend, prev;                  // the newest beat, still replaceable; the last settled one
    private final float[] pk = new float[12]; private int pkN;
    private long upFrom = -1; private double upTh;
    private static final int W = 13;          // the spike's window, samples each side
    private float[] tpl; private final float[][] cand = new float[8][]; private int candN, off90;

    int beatCount() { return (int) Math.min(beatN, NB); }
    /** The settled beats, 0 = the oldest kept. */
    Beat beat(int i) { return beats[(int) ((beatN - beatCount() + i) % NB)]; }

    private double level() { if (pkN == 0) return 0; float[] q = Arrays.copyOf(pk, Math.min(pkN, pk.length)); Arrays.sort(q); return q[q.length / 2]; }
    private double lvl;
    private void run() {
        long top = n - 1 - HALF - MWI - AHEAD;
        for (long i = Math.max(scan, brk + HALF + MWI + MWI); i <= top; i++, scan = i) {
            if ((i & 7) == 0 || lvl == 0) lvl = thAt(i);
            boolean up = en[m(i)] > lvl && lvl > 0;
            if (up && upFrom < 0) upFrom = i;
            if (!up && upFrom >= 0) { long a = Math.max(brk + HALF, upFrom - 5), z = i + 4; upFrom = -1; if (pend != null && a - pend.at > DEAD) settle(); if (pend == null && due(a, 1.4)) search(a); peak(a, z); }
            if (pend != null && i > pend.at + DEAD + 8) settle();
            if (upFrom < 0 && pend == null && prev != null && prev.at >= brk && (i & 15) == 0) again(i);
        }
        if (scan < top) scan = top + 1;
    }
    /** A quarter of the largest energy near sample i, at most 4 times and at least a twelfth of the usual beat's; the lower limit melts when no beat comes for over 3 s. */
    private double thAt(long i) {
        float mx = 0; long a = Math.max(brk + HALF + MWI, i - BACK); for (long j = a; j <= i + AHEAD; j++) { float v = en[m(j)]; if (v > mx) mx = v; }
        double u = level(); if (u <= 0) return 0.25 * mx;
        Beat b = pend != null ? pend : prev; double since = b == null ? 99 : (i - b.at) / FS;
        return 0.25 * Math.max(Math.min(mx, 4 * u), since < 3 ? u / 3 : u / 3 * Math.pow(0.5, since - 3));
    }

    /** No beat for 1.5 usual gaps: the stretch since the last one is searched once more with a low limit, so a run of lower, wider beats after tall ones is not lost. The T wave of a usual beat (0.4 s) is left out. */
    private void again(long i) { if (due(i, 1.5)) search(i - 8); }
    private boolean due(long i, double f) {
        if (prev == null || prev.at < brk) return false; double u = usual(-1, 8); if (Double.isNaN(u)) return false; if (prev.like <= 0.90 && prev.gap < u) u = prev.gap;
        return i - prev.at > f * u * FS && i - prev.at < 12 * FS;
    }
    private void search(long z) {
        long a = (long) prev.at + (prev.like > 0.90 ? 52 : DEAD + 2); float mx = 0; for (long j = Math.max(a, z - 260); j < z; j++) mx = Math.max(mx, en[m(j)]); if (mx < 0.055 * level()) return;
        long up = -1; for (long j = a; j < z; j++) { boolean q = en[m(j)] > 0.35 * mx; if (q && up < 0) up = j; if (!q && up >= 0) { peak(up - 5, j + 4); up = -1; } }
        if (pend != null) settle();
    }

    private void peak(long a, long z) {
        long j = a; for (long i = a; i <= z; i++) if (Math.abs(y[m(i)]) > Math.abs(y[m(j)])) j = i;
        if (j - W - 1 < brk + HALF || j + W + 1 > n - 1 - HALF) return;
        double u0 = Math.abs(y[m(j - 1)]), u1 = Math.abs(y[m(j)]), u2 = Math.abs(y[m(j + 1)]), d = u0 - 2 * u1 + u2, f = d == 0 ? 0 : Math.max(-0.6, Math.min(0.6, 0.5 * (u0 - u2) / d));
        if (u1 < 20) return; Beat b = new Beat(); b.at = j + f; b.amp = u1;      // under 20 microvolts nothing is a spike
        if (pend != null && b.at - pend.at < DEAD) { if (b.amp <= pend.amp) return; } else if (pend != null) settle();
        b.w = new float[2 * W + 1]; for (int k = -W; k <= W; k++) b.w[k + W] = y[m(j + k)];
        pend = b;
    }

    private static double like(float[] a, float[] b) { double s = 0, p = 0, q = 0; for (int i = 0; i < a.length; i++) { s += a[i] * b[i]; p += a[i] * a[i]; q += b[i] * b[i]; } return p > 0 && q > 0 ? s / Math.sqrt(p * q) : 0; }

    private void learn(Beat b) {
        if (tpl == null || off90 >= 12) {      // a new pattern: the one of eight that is most like the others
            cand[candN++ % 8] = b.w; if (candN < 8) return;
            int bi = -1; double bs = 0.85; for (int i = 0; i < 8; i++) { double[] q = new double[8]; for (int k = 0; k < 8; k++) q[k] = like(cand[i], cand[k]); Arrays.sort(q); if (q[3] > bs) { bs = q[3]; bi = i; } }
            if (bi >= 0) { tpl = unit(cand[bi]); off90 = 0; candN = 0; }
        } else if (b.like > 0.92) { float[] u = unit(b.w); for (int i = 0; i < tpl.length; i++) tpl[i] += (u[i] - tpl[i]) / 16; candN = 0; }
    }
    private static float[] unit(float[] a) { double s = 0; for (float v : a) s += v * v; s = Math.sqrt(s); float[] o = new float[a.length]; for (int i = 0; i < a.length; i++) o[i] = (float) (a[i] / Math.max(1e-9, s)); return o; }

    private void settle() {
        Beat b = pend; pend = null; long j = Math.round(b.at); int f = (int) Math.floor(b.at - Math.floor(b.at) + 0.0); long l = (long) Math.floor(b.at);
        double t0 = ts[m(l)], t1 = ts[m(l + 1)]; b.t = t0 + (b.at - l) * Math.min(t1 - t0, 2 / FS);
        b.like = tpl == null ? 0 : like(b.w, tpl);
        // unrest between this spike and the one before, as a share of the spike
        long a = prev != null && prev.at >= brk ? Math.max((long) prev.at + 16, j - 200) : j - 80, z = j - 16; a = Math.max(a, brk + HALF);
        double s = 0; int c = 0; for (long i = a; i < z; i++) { float v = y[m(i)]; s += v * v; c++; }
        b.rough = c < 8 ? 0 : Math.sqrt(s / c) / Math.max(1, b.amp);
        b.good = b.like > 0.90 && b.rough < 0.20;
        if (prev != null && prev.at >= brk) b.gap = b.t - prev.t;
        pk[pkN++ % pk.length] = en(j); off90 = b.like > 0.90 ? 0 : off90 + 1; learn(b);
        beats[(int) (beatN++ % NB)] = b; prev = b; count(b); rules(b);
    }
    private float en(long j) { float q = 0; for (long i = j - MWI; i <= j + MWI; i++) q = Math.max(q, en[m(i)]); return q; }

    // ---- what the beats do
    private int hist, fastN;                  // gaps in the chain; fast gaps in a row
    private Event open; private double fastSum, minGap; private int slowN;
    private Beat back(int k) { return beatN - 1 - k < 0 || k >= NB - 1 ? null : beats[(int) ((beatN - 1 - k) % NB)]; }
    /** The median of the k gaps before the beat `skip` back (0 = the newest beat's own gap is left out); NaN without 5. */
    private double usual(int skip, int k) { double[] v = new double[k]; int c = 0; for (int i = skip + 1; c < k; i++) { Beat b = back(i); if (b == null || Double.isNaN(b.gap)) break; v[c++] = b.gap; } if (c < 5) return Double.NaN; Arrays.sort(v, 0, c); return c % 2 == 1 ? v[c / 2] : 0.5 * (v[c / 2 - 1] + v[c / 2]); }

    private void rules(Beat b) {
        if (Double.isNaN(b.gap)) { hist = 0; fastN = 0; closeRun(false); return; }
        hist++;
        early(); few(); longGap(b);
        boolean fast = b.gap <= FAST;
        if (open == null) {
            fastN = fast ? fastN + 1 : 0;
            if (fastN >= RUN_N && fastN <= 2 * RUN_N) begin(fastN);
        } else if (fast) { slowN = 0; fastN++; b.fast = true; grow(open, b); }
        else if (++slowN >= 2 || b.gap > DROP * open.before) closeRun(false);
    }

    /** The beat BEFORE the newest one is settled as early or not: short against the usual gap, and the gap after it is longer again. */
    private void early() {
        Beat b = back(1), nx = back(0), pv = back(2); if (b == null || pv == null || Double.isNaN(b.gap) || Double.isNaN(nx.gap)) return;
        double u = usual(1, 10); if (Double.isNaN(u) || b.gap > DROP * u || b.gap < 0.28 || nx.gap < 1.15 * b.gap || pv.gap < 0.85 * u) return;
        if (nx.like < 0.90 || pv.like < 0.90 || b.rough > 0.20 || nx.rough > 0.20) return;
        if (b.like < 0.90 && (b.amp < 0.5 * pv.amp || b.gap + nx.gap < 1.5 * u)) return;                 // another shape: only a big one with the full wait after it
        if (b.gap + nx.gap < 1.25 * u && b.like < 0.97) return;                                         // squeezed between two regular beats: a jolt, unless it is the same spike
        b.early = true; tally(b.t, 0, 1, 0, 0);
    }

    /** 3 or more gaps under 0.8 of the usual one in a row, straight out of a steady rhythm and straight back into it (the gap after them is the usual one or longer): too short or too slow for RUN. */
    private void few() {
        Beat nx = back(0); if (open != null || !nx.good) return; double w = usual(0, 24); if (Double.isNaN(w) || back(1).gap > DROP * w) return;
        int k = 1; while (k < 12 && back(k + 1) != null && back(k + 1).gap <= DROP * w) k++;
        if (k < 3 || k >= 12) return;
        double u = usual(k, 8); Beat p1 = back(k + 1); if (Double.isNaN(u) || nx.gap < 0.98 * u || nx.gap > LONG_S || p1 == null || !p1.good || p1.gap < 0.85 * u) return;
        double sum = 0, mn = 9; for (int i = 1; i <= k; i++) { Beat q = back(i); if (q.gap > DROP * u || q.fast || q.like < 0.90 || q.rough > 0.20) return; sum += q.gap; mn = Math.min(mn, q.gap); }
        Event e = new Event(); e.kind = FEW; e.from = p1.t; e.to = back(1).t; e.i0 = (long) p1.at; e.i1 = (long) back(1).at; e.before = u; e.beats = k; e.rate = 60 * k / sum; e.top = 60 / mn; e.ms = wall(e.from); e.still = still(e.from - 5, e.to);
        if (e.still == 0) return; for (int i = 1; i <= k; i++) back(i).early = true; tally(e.from, 0, k, 0, 0); add(e);
    }

    /** k = the fast gaps so far (looked at again up to twice RUN_N, when the first beats were blurred by the T wave before them). */
    private void begin(int k) {
        Beat f = back(k - 1), p1 = back(k), p2 = back(k + 1); double u = usual(k - 1, 8);
        if (f == null || p1 == null || p2 == null || Double.isNaN(u) || u < SLOW || f.gap > DROP * u || Double.isNaN(p2.gap) || p2.gap < 0.9 * u) return;
        double sum = 0, mn = 9; for (int i = 0; i < k; i++) { double g = back(i).gap; sum += g; mn = Math.min(mn, g); }
        int ok = 0; for (int i = 0; i < k; i++) if (back(i).like > 0.90 && back(i).rough < 0.25) ok++;
        if (ok < k) {                                                                                     // not his usual spike: then the last ones must be like each other and not tiny; the first may be blurred
            Beat z = back(0); for (int i = 0; i < k; i++) { Beat q = back(i); if (q.amp < 0.25 * p1.amp || q.rough > 0.60 || like(z.w, q.w) < (i < RUN_N - 1 ? 0.90 : 0.50)) return; }
        }
        Event e = new Event(); e.kind = RUN; e.open = true; e.from = p1.t; e.to = back(0).t; e.before = u; e.beats = k; fastSum = sum; minGap = mn; e.i0 = (long) p1.at; e.i1 = (long) back(0).at;
        e.still = still(e.from - 5, e.to); if (e.still == 0) return;
        set(e); for (int i = 0; i < k; i++) back(i).fast = true; open = e; slowN = 0; e.ms = wall(e.from); if (out != null) out.hint(e);
    }
    private void grow(Event e, Beat b) { fastSum += b.gap; minGap = Math.min(minGap, b.gap); e.beats++; e.to = b.t; e.i1 = (long) b.at; set(e); }
    private void set(Event e) { e.rate = 60 * e.beats / fastSum; e.top = 60 / minGap; }
    private void closeRun(boolean end) {
        fastN = 0; if (open == null) return; Event e = open; open = null; slowN = 0; e.open = false; add(e);
    }
    Event openRun() { return open; }

    private void longGap(Beat b) {
        if (b.gap <= LONG_S || b.gap > 20) return; Beat p = back(1), q = back(2); if (p == null || q == null || !b.good || !p.good || b.amp < 0.7 * p.amp || b.amp > 1.4 * p.amp) return;
        double mx = 0; for (long i = (long) p.at + 60; i < (long) b.at - 30; i++) mx = Math.max(mx, Math.abs(y[m(i)])); if (mx > 0.2 * p.amp) return;
        Event e = new Event(); e.kind = GAP; e.from = p.t; e.to = b.t; e.i0 = (long) p.at; e.i1 = (long) b.at; e.before = usual(0, 8); e.rate = b.gap; e.beats = 0; e.ms = wall(e.from); e.still = still(e.from - 5, e.to); if (e.still != 0) add(e);
    }

    long wall(double t) { return Math.round((t + (Double.isNaN(off) ? 0 : off)) * 1000); }

    // ---- moments waiting for their 60 s after
    static final double SIDE = 60; static final int MAX_LEN = 300;
    private final List<Event> wait = new ArrayList<Event>();
    final List<Event> events = new ArrayList<Event>();
    private void add(Event e) { wait.add(e); }
    /** His own mark, now. */
    Event mark(String word) { if (n == 0) return null; Event e = new Event(); e.kind = MARK; e.from = e.to = newest(); e.i0 = e.i1 = n - 1; e.ms = wall(e.from); e.word = word == null ? "" : word; e.still = still(e.from - 5, e.to); wait.add(e); return e; }
    int waiting() { return wait.size(); }
    private void flush(boolean end) {
        for (int i = 0; i < wait.size(); ) {
            Event e = wait.get(i); double now = newest();
            if (e.kind != MARK && !checked(e, end, now)) { if (e.still == 0) { wait.remove(i); for (int k = 0; k < beatCount(); k++) { Beat b = beat(k); if (e.kind == RUN && b.t >= e.from && b.t <= e.to) b.fast = false; } } else i++; continue; }
            if (!end && now < e.to + SIDE && now - e.from < MAX_LEN - SIDE) { i++; continue; }
            wait.remove(i); if (e.kind != MARK) { events.add(e); if (events.size() > 200) events.remove(0); tally(e.from, 0, 0, 1, 0); } if (out != null) out.done(e);
        }
    }
    /** The movement during the run is looked at once more 3 s after its end, when the slower acceleration frames are in. */
    private boolean checked(Event e, boolean end, double now) { if (e.sure) return true; if (!end && now < e.to + 3) return false; e.still = still(e.from - 5, Math.min(e.to, e.from + 20)); if (e.still == 0) return false; e.sure = true; return true; }

    // ---- counts by the minute (3 hours) and since the start
    static final int MIN_N = 180;
    private final long[] mk = new long[MIN_N]; private final int[][] mc = new int[MIN_N][5]; private final double[] ms2 = new double[MIN_N], mg = new double[MIN_N];
    long allBeats, allEarly, allEvents; double startT = Double.NaN;
    private int slot(double t) { long k = (long) Math.floor(t / 60); int p = (int) (k % MIN_N); if (p < 0) p += MIN_N; if (mk[p] != k) { mk[p] = k; Arrays.fill(mc[p], 0); ms2[p] = 0; mg[p] = 0; } return p; }
    private void tally(double t, int b, int e, int v, int k) { int p = slot(t); mc[p][0] += b; mc[p][1] += e; mc[p][2] += v; allBeats += b; allEarly += e; allEvents += v; }
    private void count(Beat b) {
        if (Double.isNaN(startT)) startT = b.t; int p = slot(b.t); tally(b.t, 1, 0, 0, 0);
        Beat a = back(1), z = back(2); if (a == null || z == null || !b.good || !a.good || Double.isNaN(b.gap) || Double.isNaN(a.gap)) return;
        if (b.gap < 0.3 || b.gap > LONG_S || Math.abs(b.gap / a.gap - 1) > 0.20) return;                 // early beats and jumps are not heart rate variability
        double d = (b.gap - a.gap) * 1000; ms2[p] += d * d; mc[p][3]++; mg[p] += b.gap;
    }
    /** {beats, early, events} in the last `min` minutes. */
    int[] last(int min) { int[] o = new int[3]; if (n == 0) return o; long k = (long) Math.floor(newest() / 60); for (int i = 0; i < MIN_N; i++) if (mc[i][0] + mc[i][1] + mc[i][2] > 0 && mk[i] > k - min && mk[i] <= k) for (int j = 0; j < 3; j++) o[j] += mc[i][j]; return o; }

    /** {RMSSD ms, minutes used, minutes since the newest of them}: the last 5 whole still minutes of the last hour with 30 gap pairs or more; null under 3. Without movement data every such minute counts (last value 1 in [3]). */
    double[] hrv() {
        if (n == 0) return null; long now = (long) Math.floor(newest() / 60); double s = 0; int c = 0, u = 0, blind = 0; long nw = -1;
        for (long k = now - 1; k > now - 61 && u < 5; k--) {
            int p = (int) (k % MIN_N); if (p < 0 || mk[p] != k || mc[p][3] < 30) continue; int st = 0, kn = 0; for (long q = k * 60; q < k * 60 + 60; q++) { double v = moveAt(q); if (Double.isNaN(v)) continue; kn++; if (v <= STILL_MG) st++; }
            if (kn >= 30 ? st < 0.9 * kn : accFrames > 0) continue; if (kn < 30) blind = 1;
            s += ms2[p]; c += mc[p][3]; u++; if (nw < 0) nw = k;
        }
        return u < 3 ? null : new double[] {Math.sqrt(s / c), u, now - nw - 1, blind};
    }

    /** Heart rate from the last gaps (the middle one of up to 8 in the last 12 s); 0 = none. */
    int rate() { double[] v = new double[8]; int c = 0; for (int i = 0; i < 9 && c < 8; i++) { Beat b = back(i); if (b == null || b.at < base || newest() - b.t > 12) break; if (!Double.isNaN(b.gap)) v[c++] = b.gap; } if (c < 2 || newest() - back(0).t > 4) return 0; Arrays.sort(v, 0, c); double g = c % 2 == 1 ? v[c / 2] : 0.5 * (v[c / 2 - 1] + v[c / 2]); return (int) Math.round(60 / g); }

    // ---- the state of the signal
    /** ageMs = since the last frame. SLIP = unclear while the body moves, DRY = unclear or tiny while it does not. */
    int state(long ageMs) {
        if (n == 0 || ageMs < 0) return ageMs > 4000 || ageMs < 0 && n > 0 ? NONE : WAIT;
        if (ageMs > 4000) return NONE;
        if (n - brk < 130 * 5 || tpl == null) return n - brk > 130 * 20 ? moving() ? SLIP : DRY : WAIT;
        int c = 0, g = 0; double am = 0; for (int i = 0; i < 40; i++) { Beat b = back(i); if (b == null || b.at < base || newest() - b.t > 8) break; c++; if (b.good) g++; am += b.amp; }
        if (c >= 3 && g >= 0.6 * c && am / c >= MIN_UV) return GOOD;
        return moving() ? SLIP : DRY;
    }
    static final double MIN_UV = 60;
    boolean moving() { return !Double.isNaN(accEnd) && still(accEnd - 8, accEnd - 1) == 0; }

    // ---- the average beat
    static final int AV_A = 40, AV_Z = 78, AV_N = 2 * (AV_A + AV_Z) + 1;      // samples before and after the spike; two values a sample
    /** The mean of the last `want` good beats of the last 10 minutes on a grid of half samples, level just before the spike = 0; used[0] = how many. Null under 10. */
    double[] average(int want, int[] used) {
        double[] o = new double[AV_N]; int c = 0;
        for (int i = 0; i < beatCount() - 1 && c < want; i++) {
            Beat b = back(i); if (b == null || b.at - AV_A - 3 < first()) break; if (!b.good || b.early || b.fast || b.at + AV_Z + 3 > n || !(b.gap > 0.45)) continue;
            Beat nx = i == 0 ? null : back(i - 1); if (nx != null && nx.gap < 0.6) continue;
            long l = (long) Math.floor(b.at); double f = b.at - l; boolean hole = false; for (long q = l - AV_A - 1; q <= l + AV_Z + 1; q++) if (holeAt(q)) { hole = true; break; } if (hole) continue;
            double z = 0; int zc = 0; for (long q = l - 9; q <= l - 6; q++) { z += x[m(q)]; zc++; } z /= zc;
            for (int k = 0; k < AV_N; k++) { double p = b.at - AV_A + k / 2.0; long q = (long) Math.floor(p); double g = p - q, v0 = x[m(q - 1)], v1 = x[m(q)], v2 = x[m(q + 1)], v3 = x[m(q + 2)];
                o[k] += v1 + 0.5 * g * (v2 - v0 + g * (2 * v0 - 5 * v1 + 4 * v2 - v3 + g * (3 * (v1 - v2) + v3 - v0))) - z; }
            c++;
        }
        if (used != null) used[0] = c; if (c < 10) return null; for (int k = 0; k < AV_N; k++) o[k] /= c; return o;
    }
    /** Where P, the spike and T stand on the average beat (indices into it, -1 = not clear). */
    static int[] parts(double[] a) {
        int r = 2 * AV_A; double top = 0; for (int i = r - 14; i <= r + 14; i++) if (Math.abs(a[i]) > Math.abs(top)) { top = a[i]; }
        int s = r; for (int i = r - 14; i <= r + 14; i++) if (a[i] == top) s = i;
        double[] q = new double[a.length]; for (int i = 0; i < a.length; i++) { double v = 0; int c = 0; for (int k = Math.max(0, i - 3); k <= Math.min(a.length - 1, i + 3); k++) { v += a[k]; c++; } q[i] = v / c; }
        return new int[] {bump(q, 6, r - 18, Math.max(8, 0.015 * Math.abs(top))), s, bump(q, r + 34, a.length - 20, Math.max(15, 0.03 * Math.abs(top)))};
    }
    /** The top of the largest bump between a and z that stands `min` above (or below) the straight line through the ends of its own hill; -1 when none. */
    private static int bump(double[] q, int a, int z, double min) {
        int b = -1; double bv = min;
        for (int i = a + 1; i < z; i++) { double v = q[i] - 0.5 * (q[Math.max(a, i - 16)] + q[Math.min(z, i + 16)]); if (Math.abs(v) > bv && (v > 0 ? q[i] >= q[i - 1] && q[i] >= q[i + 1] : q[i] <= q[i - 1] && q[i] <= q[i + 1])) { bv = Math.abs(v); b = i; } }
        return b;
    }
}
