package com.noop.mgecg;

// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) comments only: R26 byte 21 = burst counter (+1 a burst, 1 after wrist-on), byte 22 always 0 (219,190 of 219,190); byte 82 = 1 is a still / usable gate (acc step <= 0.030 g and byte 81 = 0), not a waveform check. No code change.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) Snapshot.pi = the run's own perfusion index (NightPerfusion: the Rest page's Research line compares nights with it). Nothing else changes.
// FILE VERSION 0.119.0 (6 Dec 2026): NEW (SL13). The pulse wave of the strap's own R26 snapshots (25 Hz green, 18-40 s a run, sent in every history pull,
//   also outside ECG), now kept in daylog.db table r26 (DayLog.ingest, 30 days). Per run: beat-by-beat pulse amplitude (AC), level (DC, cross-checked with
//   R18 byte 107), perfusion index, rise time, width at half height, breathing rate from the beat-amplitude modulation, a 0-100 quality; and the night list
//   for the sleep screen. Pure Java (tested off the phone against the Python reference s/pw_ref.py). Reads nothing from the strap, sends nothing.
//   Research only, not a medical measurement.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 // was: * R26 (88 B, decode log 669): byte 10 mode flags, 11-14 record counter, 15-18 strap second, 19-20 sub-second (1/32768 s), 21-22 run number, 23-26 first      // 0.144.0 TEXTS (was)
 * R26 (88 B, decode log 669): byte 10 mode flags, 11-14 record counter, 15-18 strap second, 19-20 sub-second (1/32768 s), 21 burst counter (+1 a burst, 1 after the strap goes on the wrist), 22 always 0, 23-26 first      // 0.144.0 TEXTS
 * green sample (int32), 27-74 24 int16 differences (25 samples a second = every other sample of R20 green block 0 slot A, 2,526 of 2,538 held samples equal),
 * 75-78 acc_step_g (f32, = R18 @41), 79-80 gain word (= R18 75-76: bits 8-11 green LED step, 4-7 photodiode offsets in 8 uA steps, 12-15 saturation),
 * 81 = R18 byte 81. Records of a run follow each other at exactly 1 s, so the run is one continuous 25 Hz series.
 * POLARITY (held, 3 runs with ECG): the raw green FALLS fast 0.2-0.45 s after the ECG R wave, so the pulse (blood volume) is minus the raw value.
 * SATURATED DIFFERENCES (32767 / -32768): the running sum is only approximate from there to the end of the record; those samples are left out of the DC and
 * a beat with such a step (or the record start after it) between its foot and peak gets no amplitude (none in the 145 held records: tested on synthetic runs).
 * DC: the stored level is the light AFTER the photodiode offset current is taken off. Photocurrent (uA) = counts x 32 / 2^19 + offset (gain word bits 4-5 x 8 uA;
 * SL12). The gain word is the firmware's REQUEST: a strap whose sensor chip does not apply its settings (strap A before its 6 Dec reboot: 16 uA applied, 0 asked)
 * gives a wrong DC from R26 alone. R18 byte 107 (= floor(8 x slot-A photocurrent), uses the APPLIED offset, SL12) is the cross-check: where R18 seconds with a
 * fresh byte 107 exist (byte 109 != -128, 107 != 255) the DC comes from them (held: R26 29.30 / 6.43 uA vs R18 29.50 / 6.25 uA, straps B and C).
 * PI = 100 x AC(uA) / DC(uA), only with DC >= 1 uA, no saturation flag and 0 < PI <= 20 %. The night list also gives AC per mA of LED current.
 */
final class PulseWave {
    private PulseWave() {}

    static final int FULL_SCALE = 524287;          // green rail (2^19 - 1)
    static final double MOTION_G = 0.05;           // acc_step_g above this = movement in that second
    static final int QUALITY_MIN = 50;             // runs below this are not used for the night list
    /** Breathing gates: peak share of the 6-30 /min band and peak-to-peak amplitude modulation. Synthetic runs with 15 % beat-to-beat amplitude jitter: 8 % of runs
     *  without breathing get a rate, 61 % of runs with a planted rate get one, all within 1 a minute (SL13 s/brtest2.py). */
    static final double DOM_MIN = 0.5, DEPTH_MIN = 5.0;
    static final double FS = 25.0;
    /** uA per count: photodiode range 32 / 2^19 (SL12: I(uA) = counts x RNG / 2^19 + offset; RNG 32 in every held R20 header, INFERRED constant). */
    static final double K_UA = 32.0 / 524288.0;

    /** Slot-A (green) photodiode offset in uA: gain word bits 4-5 x 8 uA (the firmware's request). */
    static double osaUa(int gainWord) { return 8.0 * ((gainWord >> 4) & 3); }

    /** Green LED current (mA) of the gain word's LED step (bits 8-11); NaN for a step not decoded. */
    static double ledMa(int gainWord) {
        switch ((gainWord >> 8) & 15) { case 7: return 14.0; case 8: return 17.5; case 9: return 22.0; case 10: return 27.5; case 11: return 33.5; default: return Double.NaN; }
    }

    static int u8(byte[] f, int o) { return f[o] & 0xff; }
    static int u16(byte[] f, int o) { return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8); }
    static long u32(byte[] f, int o) { return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24); }
    static boolean isR26(byte[] f) { return f != null && f.length == 88 && u8(f, 8) == 47 && u8(f, 9) == 26; }
    static long ts(byte[] f) { return u32(f, 15); }
    static long idx(byte[] f) { return u32(f, 11); }
    static int run(byte[] f) { return u16(f, 21); }
    static int gain(byte[] f) { return u16(f, 79); }
    static double accStepG(byte[] f) { return Float.intBitsToFloat((int) u32(f, 75)); }

    /** The 25 green samples of one record (raw polarity, counts). */
    static int[] samples(byte[] f) {
        int[] out = new int[25];
        int x = (int) u32(f, 23);
        out[0] = x;
        for (int k = 0; k < 24; k++) { x += (short) u16(f, 27 + 2 * k); out[k + 1] = x; }
        return out;
    }

    /** Per sample k (0..24): true when the step INTO sample k was a saturated int16 difference (32767 / -32768); from there the running sum is only approximate. */
    static boolean[] satSteps(byte[] f) {
        boolean[] out = new boolean[25];
        for (int k = 0; k < 24; k++) { int d = (short) u16(f, 27 + 2 * k); if (d == 32767 || d == -32768) out[k + 1] = true; }
        return out;
    }

    // ------------------------------------------------------------------ small statistics (the same rules as the Python reference)
    static double median(double[] a, int n) {
        if (n <= 0) return Double.NaN;
        double[] s = Arrays.copyOf(a, n); Arrays.sort(s);
        return n % 2 == 1 ? s[n / 2] : (s[n / 2 - 1] + s[n / 2]) / 2.0;
    }
    static double median(List<Double> a) { double[] x = new double[a.size()]; for (int i = 0; i < x.length; i++) x[i] = a.get(i); return median(x, x.length); }
    /** Nearest rank on the sorted values: index floor(p (n - 1)). */
    static double pctl(double[] a, int n, double p) {
        if (n <= 0) return Double.NaN;
        double[] s = Arrays.copyOf(a, n); Arrays.sort(s);
        return s[(int) Math.floor(p * (n - 1))];
    }
    private static boolean fin(double x) { return !Double.isNaN(x) && !Double.isInfinite(x); }

    // ------------------------------------------------------------------ records to contiguous pieces
    private static final Comparator<byte[]> BY_TS_IDX = new Comparator<byte[]>() {
        @Override public int compare(byte[] a, byte[] b) { int c = Long.compare(ts(a), ts(b)); return c != 0 ? c : Long.compare(idx(a), idx(b)); }
    };

    /** One run's records split where the record counter or the strap second does not step by 1, or the run number changes. Duplicates dropped. */
    static List<List<byte[]>> segments(List<byte[]> recs) {
        List<byte[]> r = new ArrayList<>();
        for (byte[] f : recs) if (isR26(f)) r.add(f);
        Collections.sort(r, BY_TS_IDX);
        List<List<byte[]>> out = new ArrayList<>();
        List<byte[]> cur = new ArrayList<>();
        for (byte[] f : r) {
            if (!cur.isEmpty()) {
                byte[] p = cur.get(cur.size() - 1);
                if (idx(f) == idx(p) && ts(f) == ts(p)) continue;
                if (!(idx(f) == idx(p) + 1 && ts(f) == ts(p) + 1 && run(f) == run(p))) { out.add(cur); cur = new ArrayList<>(); }
            }
            cur.add(f);
        }
        if (!cur.isEmpty()) out.add(cur);
        return out;
    }

    /** Stored rows (any order) grouped into runs: a new run where the run number changes or the strap second jumps by more than 5 s. */
    static List<List<byte[]>> splitRuns(List<byte[]> recs) {
        List<byte[]> r = new ArrayList<>();
        for (byte[] f : recs) if (isR26(f)) r.add(f);
        Collections.sort(r, BY_TS_IDX);
        List<List<byte[]>> out = new ArrayList<>();
        List<byte[]> cur = new ArrayList<>();
        for (byte[] f : r) {
            if (!cur.isEmpty()) {
                byte[] p = cur.get(cur.size() - 1);
                if (run(f) != run(p) || ts(f) - ts(p) > 5) { out.add(cur); cur = new ArrayList<>(); }
            }
            cur.add(f);
        }
        if (!cur.isEmpty()) out.add(cur);
        return out;
    }

    /** Number of runs in a list of (strap second, run number) rows sorted by second; the same rule as splitRuns. */
    static int countRuns(long[] ts, int[] run, int n) {
        int c = 0;
        for (int i = 0; i < n; i++) if (i == 0 || run[i] != run[i - 1] || ts[i] - ts[i - 1] > 5) c++;
        return c;
    }

    // ------------------------------------------------------------------ beats
    static final class Beat {
        double t, tFoot, tPeak, ac, rise, width;     // t = time of the steepest upstroke (s); ac in counts; rise, width in s
        boolean ok;
    }

    static double[] smooth(double[] v, double fs) {
        int h = (int) Math.floor(0.05 * fs + 0.5), n = v.length;
        double[] s = new double[n];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - h), b = Math.min(n - 1, i + h);
            double acc = 0.0;
            for (int j = a; j <= b; j++) acc += v[j];
            s[i] = acc / (b - a + 1);
        }
        return s;
    }

    /** {offset -0.5..0.5, value} of the extreme of the parabola through three equally spaced points. */
    static double[] parab(double a, double b, double c) {
        double d = a - 2.0 * b + c;
        if (d == 0.0) return new double[] {0.0, b};
        double off = 0.5 * (a - c) / d;
        if (off > 0.5) off = 0.5;
        if (off < -0.5) off = -0.5;
        return new double[] {off, b - 0.25 * (a - c) * off};
    }

    static List<Beat> beats(double[] v, double fs, double t0) { return beats(v, fs, t0, null); }

    /** Fractional index of the first upward crossing of lev between samples a and b (linear between samples); NaN when none. */
    static double crossUp(double[] p, int a, int b, double lev) {
        for (int j = a + 1; j <= b; j++) if (p[j] >= lev && p[j - 1] < lev) return (j - 1) + (lev - p[j - 1]) / (p[j] - p[j - 1]);
        return Double.NaN;
    }

    /** Beats of one contiguous raw series (counts, raw polarity, fs samples a second, first sample at t0). jump[i] (may be null) = the step into sample i is not
     *  trustworthy (a saturated difference, or the record start after one): a beat with such a step between its foot and its peak gets no amplitude (ok = false). */
    static List<Beat> beats(double[] v, double fs, double t0, boolean[] jump) {
        int n = v.length;
        List<Beat> out = new ArrayList<>();
        if (n < 5) return out;
        double[] p = new double[n];
        for (int i = 0; i < n; i++) p[i] = -v[i];
        double[] s = smooth(p, fs);
        double[] ds = new double[n];
        for (int i = 1; i < n - 1; i++) ds[i] = (s[i + 1] - s[i - 1]) * fs / 2.0;
        int[] cand = new int[n]; int nc = 0;
        for (int i = 2; i < n - 2; i++) if (ds[i] > 0.0 && ds[i] > ds[i - 1] && ds[i] >= ds[i + 1]) cand[nc++] = i;
        if (nc == 0) return out;
        double[] cv = new double[nc];
        for (int i = 0; i < nc; i++) cv[i] = ds[cand[i]];
        double thr = 0.3 * pctl(cv, nc, 0.9), refr = 0.3 * fs;
        int[] ups = new int[nc]; int nu = 0;
        for (int c = 0; c < nc; c++) {
            int i = cand[c];
            if (ds[i] < thr) continue;
            if (nu > 0 && i - ups[nu - 1] < refr) { if (ds[i] > ds[ups[nu - 1]]) ups[nu - 1] = i; continue; }
            ups[nu++] = i;
        }
        int back = (int) Math.floor(0.3 * fs + 0.5), fwd = (int) Math.floor(0.35 * fs + 0.5), tail = (int) Math.floor(1.2 * fs + 0.5);
        int[] pk = new int[nu];
        for (int k = 0; k < nu; k++) {
            int u = ups[k];
            int lo = Math.max(1, u - back);
            if (k > 0 && pk[k - 1] >= 0) lo = Math.max(lo, pk[k - 1]);
            int hi = Math.min(n - 2, u + fwd);
            if (k + 1 < nu) hi = Math.min(hi, ups[k + 1]);
            int f = lo;
            for (int j = lo; j <= u; j++) if (s[j] < s[f]) f = j;
            int q = u;
            for (int j = u; j <= hi; j++) if (s[j] > s[q]) q = j;
            pk[k] = q;
            Beat b = new Beat();
            double uo = parab(ds[u - 1], ds[u], ds[u + 1])[0];
            b.t = t0 + (u + uo) / fs;
            if (f <= 0 || f >= n - 1 || q <= 0 || q >= n - 1 || f >= u || q <= u) {
                b.tFoot = b.tPeak = b.ac = b.rise = b.width = Double.NaN; b.ok = false; out.add(b); continue;
            }
            int fr = f, qr = q;                    // the raw extremes next to the smoothed ones (the smoothing takes about 6 % off the amplitude at 25 Hz)
            for (int j = Math.max(1, f - 1); j <= Math.min(n - 2, f + 1); j++) if (p[j] < p[fr]) fr = j;
            for (int j = Math.max(1, q - 1); j <= Math.min(n - 2, q + 1); j++) if (p[j] > p[qr]) qr = j;
            if (fr >= qr) { b.tFoot = b.tPeak = b.ac = b.rise = b.width = Double.NaN; b.ok = false; out.add(b); continue; }
            double[] fp = parab(p[fr - 1], p[fr], p[fr + 1]), qp = parab(p[qr - 1], p[qr], p[qr + 1]);
            b.tPeak = t0 + (qr + qp[0]) / fs;
            b.tFoot = ds[u] > 0 ? b.t - (s[u] - s[f]) / ds[u] : t0 + (fr + fp[0]) / fs;      // intersecting tangents: the upstroke tangent meets the foot level
            b.ac = qp[1] - fp[1];
            double up10 = crossUp(p, fr, qr, fp[1] + 0.1 * b.ac), up90 = crossUp(p, fr, qr, fp[1] + 0.9 * b.ac), up = crossUp(p, fr, qr, fp[1] + 0.5 * b.ac);
            b.rise = fin(up10) && fin(up90) ? (up90 - up10) / fs : Double.NaN;                  // 10-90 % rise time (linear crossings: little bias at 25 Hz)
            double lev = fp[1] + b.ac / 2.0, dn = Double.NaN;
            int end = Math.min(n - 1, qr + tail);
            if (k + 1 < nu) end = Math.min(end, ups[k + 1]);
            for (int j = qr + 1; j <= end; j++) if (p[j] <= lev && p[j - 1] > lev) { dn = (j - 1) + (p[j - 1] - lev) / (p[j - 1] - p[j]); break; }
            b.width = fin(up) && fin(dn) ? (dn - up) / fs : Double.NaN;
            b.ok = b.ac > 0.0 && fin(b.rise) && b.rise >= 0.02 && b.rise <= 0.5;
            if (jump != null && b.ok) {
                int h = (int) Math.floor(0.05 * fs + 0.5);
                for (int j = Math.max(0, fr - 1 - h); j <= Math.min(n - 1, qr + 1 + h); j++) if (jump[j]) { b.ok = false; break; }
            }
            out.add(b);
        }
        double[] acs = new double[out.size()]; int na = 0;
        for (Beat b : out) if (b.ok) acs[na++] = b.ac;
        if (na > 0) {
            double m = median(acs, na);
            for (Beat b : out) if (b.ok && !(b.ac >= 0.4 * m && b.ac <= 2.5 * m)) b.ok = false;
        }
        return out;
    }

    // ------------------------------------------------------------------ breathing from the beat amplitude
    /** {rate per minute or NaN, dominance 0-1, depth % (peak to peak of the median amplitude)}; beat times ascending. hr = the run's pulse rate (caps the band at 0.45 x the beat rate). */
    static double[] breathing(double[] ts, double[] acs, double hr) {
        double nan = Double.NaN;
        int n = ts.length;
        if (n < 10 || !fin(hr)) return new double[] {nan, nan, nan};
        double span = ts[n - 1] - ts[0];
        if (span < 15.0) return new double[] {nan, nan, nan};
        double m = median(acs, n);
        if (!(m > 0)) return new double[] {nan, nan, nan};
        double[] rel = new double[n];
        for (int i = 0; i < n; i++) rel[i] = acs[i] / m - 1.0;
        int N = (int) Math.floor(span / 0.25) + 1;
        double[] x = new double[N];
        int j = 0;
        for (int k = 0; k < N; k++) {
            double t = ts[0] + 0.25 * k;
            while (j + 1 < n - 1 && ts[j + 1] < t) j++;
            if (t >= ts[n - 1]) { x[k] = rel[n - 1]; continue; }
            double a = ts[j], b = ts[j + 1];
            double w = b > a ? (t - a) / (b - a) : 0.0;
            if (w < 0.0) w = 0.0;
            if (w > 1.0) w = 1.0;
            x[k] = rel[j] + w * (rel[j + 1] - rel[j]);
        }
        double sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (int k = 0; k < N; k++) { double tk = 0.25 * k; sx += tk; sy += x[k]; sxx += tk * tk; sxy += tk * x[k]; }
        double den = N * sxx - sx * sx;
        double sl = den != 0.0 ? (N * sxy - sx * sy) / den : 0.0, ic = (sy - sl * sx) / N, sw = 0.0;
        for (int k = 0; k < N; k++) {
            double w = N > 1 ? 0.5 - 0.5 * Math.cos(2.0 * Math.PI * k / (N - 1)) : 1.0;
            x[k] = (x[k] - (ic + sl * 0.25 * k)) * w; sw += w;
        }
        double fmax = Math.min(0.50, 0.45 * hr / 60.0);
        int nf = (int) Math.floor((0.50 - 0.10) / 0.005 + 0.5) + 1;
        double[] fq = new double[nf], ps = new double[nf], amp = new double[nf];
        int cnt = 0;
        for (int i = 0; i < nf; i++) {
            double f = 0.10 + 0.005 * i;
            if (f > fmax + 1e-9) break;
            double re = 0, im = 0;
            for (int k = 0; k < N; k++) { double ang = 2.0 * Math.PI * f * 0.25 * k; re += x[k] * Math.cos(ang); im -= x[k] * Math.sin(ang); }
            fq[cnt] = f; ps[cnt] = re * re + im * im; amp[cnt] = Math.sqrt(re * re + im * im); cnt++;
        }
        if (cnt < 3) return new double[] {nan, nan, nan};
        int best = 0;
        for (int i = 1; i < cnt; i++) if (ps[i] > ps[best]) best = i;
        double tot = 0, near = 0;
        for (int i = 0; i < cnt; i++) { tot += ps[i]; if (Math.abs(fq[i] - fq[best]) <= 0.03 + 1e-9) near += ps[i]; }
        double dom = tot > 0 ? near / tot : 0.0, f = fq[best];
        double depth = sw > 0 ? 100.0 * 2.0 * 2.0 * amp[best] / sw : nan;
        if (best == 0 || best == cnt - 1 || dom < DOM_MIN || !(depth >= DEPTH_MIN) || span * f < 2.0) return new double[] {nan, dom, depth};
        return new double[] {60.0 * f, dom, depth};
    }

    // ------------------------------------------------------------------ one run
    static final class Run {
        long start = -1;              // strap second of the first record
        int run = -1, records, gainWord, beats, quality;
        double dur, hr, ac, dc, pi, ledMa, acPerMa, rise, width, br, brDom, brDepth;
        double acUa = Double.NaN, dc26 = Double.NaN, dc18 = Double.NaN, dcUa = Double.NaN;      // AC and DC in uA; dc26 from the R26 level + gain-word offset, dc18 from R18 byte 107
        // was: double strapOk = Double.NaN;                                                               // share of records with byte 82 = 1 (the strap's own waveform acceptance)      // 0.144.0 TEXTS (was)
        double strapOk = Double.NaN;                                                               // share of records with byte 82 = 1 (1 whenever the wrist is still, acceleration step <= 0.030 g, and byte 81 = 0: a still / usable gate, not a waveform check)      // 0.144.0 TEXTS
        double cCov, cReg, cAmp, cMot, cSat;
        double[] ibis = new double[0];
        List<Beat> beatList = new ArrayList<>();
    }

    /** A contiguous piece: raw samples, rate, time of the first sample, acc_step_g per second (may be empty), bad seconds (saturation flags, a sample on the rail or
     *  a saturated difference), jump per sample (null = none), dcOk per sample (null = all; false after a saturated difference inside its record). */
    static final class Piece {
        final double[] v; final double fs, t0; final double[] acc; final boolean[] bad, jump, dcOk;
        Piece(double[] v, double fs, double t0, double[] acc, boolean[] bad, boolean[] jump, boolean[] dcOk) { this.v = v; this.fs = fs; this.t0 = t0; this.acc = acc; this.bad = bad; this.jump = jump; this.dcOk = dcOk; }
    }

    private static boolean rail(double x) { return x >= FULL_SCALE || x <= -FULL_SCALE - 1; }

    /** Any raw green series (R20 at 50 Hz, synthetic): seconds = consecutive chunks of fs samples; no motion input; gain word 0 (no LED current, no PI). */
    static Run analyseSeries(double[] v, double fs, double t0) {
        int step = (int) Math.floor(fs + 0.5), nsec = (v.length + step - 1) / step;
        boolean[] bad = new boolean[nsec];
        for (int i = 0; i < v.length; i++) if (rail(v[i])) bad[i / step] = true;
        List<Piece> one = new ArrayList<>();
        one.add(new Piece(v, fs, t0, new double[0], bad, null, null));
        return analysePieces(one, 0);
    }

    /** One R26 run (any order; duplicates allowed). Null when there is no R26 record. */
    static Run analyseRun(List<byte[]> recs) { return analyseRun(recs, null); }

    /** Median green DC (uA) from R18 byte 107 (= floor(8 x mean slot-A photocurrent), SL12) over fresh seconds (byte 109 != -128, byte 107 != 255) with fromTs <= ts < toTs. */
    static double dcR18(List<byte[]> r18, long fromTs, long toTs) {
        List<Double> vals = new ArrayList<>();
        if (r18 != null) for (byte[] f : r18) {
            if (f == null || f.length != 124 || u8(f, 8) != 47 || u8(f, 9) != 18) continue;
            long t = ts(f);
            if (t < fromTs || t >= toTs) continue;
            if (u8(f, 107) == 255 || f[109] == -128) continue;
            vals.add(u8(f, 107) / 8.0);
        }
        return median(vals);
    }

    /** One R26 run with the R18 records of the same seconds (may be null: no DC cross-check; then the DC is the R26 level plus the gain word's offset). */
    static Run analyseRun(List<byte[]> recs, List<byte[]> r18) {
        List<List<byte[]>> sgs = segments(recs);
        if (sgs.isEmpty()) return null;
        List<Piece> ps = new ArrayList<>();
        Map<Integer, Integer> cnt = new HashMap<>();
        int nrec = 0, nb82 = 0;
        for (List<byte[]> sg : sgs) {
            int m = sg.size();
            double[] v = new double[25 * m], acc = new double[m];
            boolean[] bad = new boolean[m], jump = new boolean[25 * m], dcOk = new boolean[25 * m];
            boolean prevSat = false;
            for (int r = 0; r < m; r++) {
                byte[] f = sg.get(r);
                int[] sm = samples(f);
                boolean[] st = satSteps(f);
                boolean rl = false, anyS = false, tainted = false;
                for (int k = 0; k < 25; k++) {
                    v[25 * r + k] = sm[k];
                    if (rail(sm[k])) rl = true;
                    if (st[k]) { anyS = true; tainted = true; }
                    jump[25 * r + k] = st[k] || (k == 0 && prevSat);
                    dcOk[25 * r + k] = !tainted;
                }
                prevSat = anyS;
                acc[r] = accStepG(f);
                int g = gain(f);
                Integer c = cnt.get(g); cnt.put(g, c == null ? 1 : c + 1);
                if (u8(f, 82) == 1) nb82++;
                bad[r] = ((g >> 12) & 15) != 0 || rl || anyS;
            }
            nrec += m;
            ps.add(new Piece(v, FS, ts(sg.get(0)) + u16(sg.get(0), 19) / 32768.0, acc, bad, jump, dcOk));
        }
        int gw = 0, gn = -1;
        for (Map.Entry<Integer, Integer> e : cnt.entrySet()) if (e.getValue() > gn || (e.getValue() == gn && e.getKey() < gw)) { gw = e.getKey(); gn = e.getValue(); }
        Run r = analysePieces(ps, gw);
        r.start = ts(sgs.get(0).get(0)); r.run = run(sgs.get(0).get(0)); r.gainWord = gw; r.records = nrec;
        r.strapOk = nrec > 0 ? (double) nb82 / nrec : Double.NaN;
        r.acUa = fin(r.ac) ? r.ac * K_UA : Double.NaN;
        r.dc26 = fin(r.dc) ? r.dc * K_UA + osaUa(gw) : Double.NaN;
        List<byte[]> last = sgs.get(sgs.size() - 1);
        r.dc18 = dcR18(r18, r.start, ts(last.get(last.size() - 1)) + 1);
        r.dcUa = fin(r.dc18) ? r.dc18 : r.dc26;
        double pi = ((gw >> 12) & 15) == 0 && fin(r.dcUa) && r.dcUa >= 1.0 && fin(r.acUa) ? 100.0 * r.acUa / r.dcUa : Double.NaN;
        r.pi = fin(pi) && pi > 0.0 && pi <= 20.0 ? pi : Double.NaN;
        return r;
    }

    static Run analysePieces(List<Piece> pieces, int gainWord) {
        Run r = new Run();
        List<Beat> all = new ArrayList<>(), best = new ArrayList<>();
        List<Double> ibis = new ArrayList<>();
        double dur = 0, dsum = 0; long dn = 0; int nsec = 0, nmot = 0, nbad = 0, nsecb = 0;
        for (Piece pc : pieces) {
            List<Beat> bs = beats(pc.v, pc.fs, pc.t0, pc.jump);
            dur += pc.v.length / pc.fs;
            for (int i = 0; i < pc.v.length; i++) if (pc.dcOk == null || pc.dcOk[i]) { dsum += pc.v[i]; dn++; }
            for (double a : pc.acc) { nsec++; if (a > MOTION_G) nmot++; }
            for (boolean x : pc.bad) { nsecb++; if (x) nbad++; }
            double prevT = 0.0; boolean prevOk = false;
            List<Beat> okb = new ArrayList<>();
            for (Beat b : bs) {
                if (b.ok) {
                    if (prevOk) { double d = b.t - prevT; if (d >= 0.3 && d <= 2.0) ibis.add(d); }
                    all.add(b); okb.add(b);
                }
                prevT = b.t; prevOk = b.ok;
            }
            if (okb.size() > best.size()) best = okb;
        }
        r.dur = dur; r.beats = all.size(); r.beatList = all;
        r.dc = dn > 0 ? dsum / dn : Double.NaN;
        r.ibis = new double[ibis.size()];
        for (int i = 0; i < r.ibis.length; i++) r.ibis[i] = ibis.get(i);
        double ibiM = median(r.ibis, r.ibis.length);
        r.hr = fin(ibiM) && ibiM > 0 ? 60.0 / ibiM : Double.NaN;
        double[] acs = new double[all.size()], rises = new double[all.size()], ws = new double[all.size()];
        int nw = 0;
        for (int i = 0; i < all.size(); i++) { Beat b = all.get(i); acs[i] = b.ac; rises[i] = b.rise; if (fin(b.width)) ws[nw++] = b.width; }
        r.ac = median(acs, acs.length); r.rise = median(rises, rises.length); r.width = median(ws, nw);
        r.gainWord = gainWord;
        r.ledMa = ledMa(gainWord);
        r.acPerMa = fin(r.ledMa) && fin(r.ac) ? r.ac / r.ledMa : Double.NaN;
        r.pi = Double.NaN;      // set by analyseRun (needs the gain word's offset or R18's DC)
        double[] bt = new double[best.size()], ba = new double[best.size()];
        for (int i = 0; i < bt.length; i++) { bt[i] = best.get(i).t; ba[i] = best.get(i).ac; }
        double[] br = breathing(bt, ba, r.hr);
        r.br = br[0]; r.brDom = br[1]; r.brDepth = br[2];
        r.cCov = fin(r.hr) && dur > 0 ? Math.min(1.0, all.size() / (dur * r.hr / 60.0)) : 0.0;
        if (r.ibis.length > 0) { int ok = 0; for (double d : r.ibis) if (Math.abs(d - ibiM) <= 0.2 * ibiM) ok++; r.cReg = (double) ok / r.ibis.length; } else r.cReg = 0.0;
        if (acs.length > 0) {
            double m = r.ac; double[] dev = new double[acs.length];
            for (int i = 0; i < acs.length; i++) dev[i] = Math.abs(acs[i] - m);
            double mad = median(dev, dev.length);
            r.cAmp = m > 0 ? Math.max(0.0, 1.0 - mad / m) : 0.0;
        } else r.cAmp = 0.0;
        r.cMot = nsec > 0 ? 1.0 - (double) nmot / nsec : 1.0;
        r.cSat = nsecb > 0 ? 1.0 - (double) nbad / nsecb : 1.0;
        double q = 100.0 * r.cCov * r.cReg * r.cMot * r.cSat * (0.5 + 0.5 * r.cAmp);
        r.quality = all.size() >= 8 ? (int) Math.floor(q + 0.5) : 0;
        return r;
    }

    // ------------------------------------------------------------------ the night list for the sleep screen
    static final class Snapshot {
        long time;            // strap second of the run's first record
        double hr, br;        // pulse rate and breathing rate (per minute; NaN = not found)
        double strengthPct;   // pulse amplitude per mA LED current, % of the night's median (NaN when the LED step is not decoded)
        double piPct;         // perfusion index, % of the night's median PI (NaN unless at least 3 usable runs have a PI)
        double pi = Double.NaN;      // 0.122.0 (B122-N2): the run's own perfusion index, % (Run.pi; NightPerfusion compares nights with it)
        int quality;
    }

    /** One snapshot per run with quality >= QUALITY_MIN, oldest first. */
    static List<Snapshot> night(List<Run> runs) {
        List<Run> use = new ArrayList<>();
        for (Run r : runs) if (r != null && r.quality >= QUALITY_MIN) use.add(r);
        Collections.sort(use, new Comparator<Run>() { @Override public int compare(Run a, Run b) { return Long.compare(a.start, b.start); } });
        List<Double> st = new ArrayList<>(), pis = new ArrayList<>();
        for (Run r : use) { if (fin(r.acPerMa)) st.add(r.acPerMa); if (fin(r.pi)) pis.add(r.pi); }
        double ms = median(st), mp = pis.size() >= 3 ? median(pis) : Double.NaN;
        List<Snapshot> out = new ArrayList<>();
        for (Run r : use) {
            Snapshot s = new Snapshot();
            s.time = r.start; s.hr = r.hr; s.br = r.br; s.quality = r.quality; s.pi = r.pi;
            s.strengthPct = fin(ms) && ms > 0 && fin(r.acPerMa) ? 100.0 * r.acPerMa / ms : Double.NaN;
            s.piPct = fin(mp) && mp > 0 && fin(r.pi) ? 100.0 * r.pi / mp : Double.NaN;
            out.add(s);
        }
        return out;
    }

    /** R18 records of a time span (DayLog reads them from table r18); null = none. */
    interface R18Source { List<byte[]> between(long fromTs, long toTs); }

    /** All runs of a list of stored rows, analysed (r18 may be null: no DC cross-check). */
    static List<Run> analyseAll(List<byte[]> rows, R18Source r18) {
        List<Run> out = new ArrayList<>();
        for (List<byte[]> g : splitRuns(rows)) {
            List<byte[]> rr = null;
            if (r18 != null && !g.isEmpty()) { try { rr = r18.between(ts(g.get(0)), ts(g.get(g.size() - 1)) + 1); } catch (Throwable ignored) { } }
            Run r = analyseRun(g, rr);
            if (r != null) out.add(r);
        }
        return out;
    }

    // ------------------------------------------------------------------ words
    /** Strap data line: "pulse-wave snapshots stored: N, last at hh:mm" (N = runs kept; no time when none). */
    static String countLine(long runs, long lastTs, TimeZone tz) {
        if (runs <= 0 || lastTs <= 0) return "pulse-wave snapshots stored: 0";
        SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.UK);
        if (tz != null) hm.setTimeZone(tz);
        return "pulse-wave snapshots stored: " + runs + ", last at " + hm.format(new Date(lastTs * 1000L));
    }

    /** One line per run for a text export. */
    static String csvHeader() { return "start_unix,run,records,gain_word,led_ma,quality,strap_ok_share,beats,pulse_rate,ac_counts,ac_per_ma,ac_ua,level_counts,dc_ua_r26,dc_ua_r18,pi_pct,rise_ms,width_ms,breathing_per_min,breathing_dominance,amplitude_modulation_pct"; }
    static String csvRow(Run r) {
        return String.format(Locale.US, "%d,%d,%d,%d,%s,%d,%s,%d,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s", r.start, r.run, r.records, r.gainWord, num(r.ledMa, 1), r.quality, num(r.strapOk, 2), r.beats,
                num(r.hr, 1), num(r.ac, 0), num(r.acPerMa, 1), num(r.acUa, 4), num(r.dc, 0), num(r.dc26, 2), num(r.dc18, 2), num(r.pi, 2), num(1000 * r.rise, 0), num(1000 * r.width, 0),
                num(r.br, 1), num(r.brDom, 2), num(r.brDepth, 1));
    }
    private static String num(double v, int dp) { return fin(v) ? String.format(Locale.US, "%." + dp + "f", v) : ""; }
}
