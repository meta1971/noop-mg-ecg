package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (SPO2CALC) NEW, item A7. On-phone SpO2 from the strap's own red / infrared samples (R20 blocks 1 and 2), shown ONLY beside the strap's
//   value (R18 byte 82) and always labelled 'formula not yet checked'. Recipe = the one that reproduced the strap on the single held window (A 3 Dec 14:27, 91 frames):
//   slot B (photodiode B, block + 221), signed 24-bit LE samples x the block's range / 2^19 (uA) + the block's offset current (OSB x 0.01 uA; SPO2V: the line holds only with
//   the offset added to DC, else R .37 -> 104 %), zero-phase band-pass 0.5-4 Hz (2nd-order Butterworth run forward and back, as scipy filtfilt), AC = peak-to-peak over the
//   last 2 s at each second, DC = mean of the same 2 s, R = (ACred / DCred) / (ACir / DCir), mean over the last 4 s, % = round(110.6446 - 18.8995 R) (firmware 50.41 line,
//   f32 42dd4a09 / 4197322d). Frames with any block count over 50 (FIFO glitch) are dropped. On that window: median error 0, within 1 point 84 %, exact 41 % (n 37) - no better
//   than a constant 100 there (SPO2V 6), so it is NOT validated. Pure Java. Research only.
//   FIX146 (review NIT 1): card() shows the phone value only beside the strap's on the same seconds (Agree), never alone.
// FILE VERSION 0.147.0 (19 Dec 2026): (SPO2RATE) the sample rate per run from the block count (25 or 50 a second; a change splits the run), the 2-s window and the 0.5-4 Hz filter at that rate (AUDIT-BODY S1: the 19 Dec catch frames are 25 a second, the code assumed 50). Display only; the label stays 'formula not yet checked'.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Phone-side SpO2 estimate from the R20 red / infrared blocks (they hold samples only while an SpO2 window runs or a capture holds one). Every number this class gives
 * carries {@link #LABEL}. Layout (AuxSummary): block = R20_BLOCK[b]; byte 0 = samples (25 / 50); bytes 8-11 RNGA, 12-13 OSA, 15-18 RNGB (u32, full scale uA), 19-20 OSB
 * (u16, x 10 nA); slot B samples at block + 221, 4 bytes each, signed 24-bit LE. Red = block 1 (LED 127.5 mA), infrared = block 2 (53 mA) per the AFE map.
 */
final class Spo2Calc {
    private Spo2Calc() {}

    static final String LABEL = "formula not yet checked";
    /** The firmware line's coefficients exactly as stored (f32). */
    static final double A0 = Float.intBitsToFloat(0x42dd4a09), B0 = Float.intBitsToFloat(0x4197322d);
    static final int FS = 50, WIN_S = 2, MEAN_S = 4, MAX_COUNT = 50, RED_BLOCK = 1, IR_BLOCK = 2, SLOT_B = 221;
    static final double BAND_LO_HZ = 0.5, BAND_HI_HZ = 4.0;
    /** Strap values counted as a percentage (SPO2V 7: 56 / 52 are flag words). */
    static final int PCT_LO = 70, PCT_HI = 100;

    /** One second (one R20 frame) with red / infrared. pct = -1 where no estimate (the first seconds of a run, or a bad window). */
    static final class Sec {
        long ts, idx; double r = Double.NaN, r4 = Double.NaN, est4 = Double.NaN; int pct = -1;
    }
    static final class Result {
        final List<Sec> secs = new ArrayList<>();
        int frames, glitch, redIrFrames, runs;
        /** Median of the per-second phone values (-1 = none). */
        int median = -1;
        long first, last;
        int estimates() { int n = 0; for (Sec s : secs) if (s.pct >= 0) n++; return n; }
    }
    /** Phone vs strap on the same records. */
    static final class Agree {
        int n; double medianErr = Double.NaN, within1 = Double.NaN, exact = Double.NaN; int strapMedian = -1, phoneMedian = -1;
    }

    static int u8(byte[] f, int o) { return f[o] & 0xff; }
    static int u16(byte[] f, int o) { return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8); }
    static long u32(byte[] f, int o) { return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24); }
    static int s24(byte[] f, int o) { int v = (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8) | ((f[o + 2] & 0xff) << 16); return (v << 8) >> 8; }

    static boolean isR20(byte[] f) { return f != null && f.length == AuxSummary.R20_LEN && u8(f, 9) == 20; }
    static long idx(byte[] f) { return u32(f, 11); }
    static long ts(byte[] f) { return u32(f, 15); }
    static int count(byte[] f, int block) { return u8(f, AuxSummary.R20_BLOCK[block]); }
    /** A FIFO-glitch frame: any block claims more than 50 samples (SPO2V 5: 71 / 133 / 92 seen). */
    static boolean glitch(byte[] f) { for (int b = 0; b < 5; b++) if (count(f, b) > MAX_COUNT) return true; return false; }
    /** Both SpO2 blocks hold samples, the same number, and the frame is not a glitch frame. */
    static boolean redIr(byte[] f) { if (!isR20(f) || glitch(f)) return false; int r = count(f, RED_BLOCK), i = count(f, IR_BLOCK); return r > 0 && r == i && rangeB(f, RED_BLOCK) > 0 && rangeB(f, IR_BLOCK) > 0; }
    /** Slot B full scale of a block in uA (u32 at block + 15). */
    static long rangeB(byte[] f, int block) { return u32(f, AuxSummary.R20_BLOCK[block] + 15); }
    /** Slot B offset current of a block in uA (u16 x 10 nA at block + 19). */
    static double offsetB(byte[] f, int block) { return u16(f, AuxSummary.R20_BLOCK[block] + 19) * 0.01; }
    /** Slot B samples of a block in uA: s24 x range / 2^19 + offset. */
    static double[] slotB(byte[] f, int block) {
        int o = AuxSummary.R20_BLOCK[block], n = Math.min(MAX_COUNT, count(f, block));
        double sc = rangeB(f, block) / 524288.0, off = offsetB(f, block);
        double[] x = new double[n];
        for (int k = 0; k < n; k++) x[k] = s24(f, o + SLOT_B + 4 * k) * sc + off;
        return x;
    }

    /** The firmware line (not validated). */
    static double line(double r) { return A0 - B0 * r; }

    /** Estimate from R20 frames in any order (duplicates by record index dropped). Frames without red / infrared are skipped; a gap in the record index starts a new run. */
    static Result compute(List<byte[]> frames) {
        Result res = new Result();
        Map<Long, byte[]> byIdx = new HashMap<>();
        if (frames != null) for (byte[] f : frames) {
            if (!isR20(f)) continue;
            res.frames++;
            if (glitch(f)) { res.glitch++; continue; }
            if (!redIr(f)) continue;
            byIdx.put(idx(f), f);
        }
        List<byte[]> fs = new ArrayList<>(byIdx.values());
        Collections.sort(fs, new Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { return Long.compare(idx(a), idx(b)); } });
        res.redIrFrames = fs.size();
        int i = 0;
        while (i < fs.size()) {
            int j = i + 1;
            // was: while (j < fs.size() && idx(fs.get(j)) == idx(fs.get(j - 1)) + 1) j++;      // 0.147.0 SPO2RATE (was)
            while (j < fs.size() && idx(fs.get(j)) == idx(fs.get(j - 1)) + 1 && count(fs.get(j), RED_BLOCK) == count(fs.get(j - 1), RED_BLOCK)) j++;      // 0.147.0 SPO2RATE: SPO2RATE (AUDIT-BODY S1): a change of the samples per block (25 <-> 50 a second) starts a new run too
            run(fs.subList(i, j), res);
            res.runs++;
            i = j;
        }
        List<Integer> ps = new ArrayList<>();
        for (Sec s : res.secs) if (s.pct >= 0) ps.add(s.pct);
        res.median = medianInt(ps);
        if (!res.secs.isEmpty()) { res.first = res.secs.get(0).ts; res.last = res.secs.get(res.secs.size() - 1).ts; }
        return res;
    }

    private static void run(List<byte[]> fs, Result res) {
        int total = 0; for (byte[] f : fs) total += count(f, RED_BLOCK);
        double[] red = new double[total], ir = new double[total]; int[] end = new int[fs.size()];
        int at = 0;
        for (int k = 0; k < fs.size(); k++) {
            double[] r = slotB(fs.get(k), RED_BLOCK), q = slotB(fs.get(k), IR_BLOCK);
            System.arraycopy(r, 0, red, at, r.length); System.arraycopy(q, 0, ir, at, q.length);
            at += r.length; end[k] = at;
        }
        // was: double[][] ba = bandpass();      // 0.147.0 SPO2RATE (was)
        int rate = count(fs.get(0), RED_BLOCK); if (rate < MIN_RATE) { for (byte[] f : fs) { Sec s = new Sec(); s.ts = ts(f); s.idx = idx(f); res.secs.add(s); } return; } double[][] ba = bandpass(rate);      // 0.147.0 SPO2RATE: SPO2RATE: the run's own rate (one R20 frame a second, so samples per block = samples a second: 25 on the 19 Dec catch frames, 50 in an ECG); the filter designed for it
        double[] fr = filtfilt(ba[0], ba[1], red), fi = filtfilt(ba[0], ba[1], ir);
        // was: int w = WIN_S * FS;      // 0.147.0 SPO2RATE (was)
        int w = WIN_S * rate;      // 0.147.0 SPO2RATE: SPO2RATE: 2 s at the run's rate (it was 100 samples = 4 s on 25-a-second frames)
        List<Sec> mine = new ArrayList<>();
        for (int k = 0; k < fs.size(); k++) {
            Sec s = new Sec(); s.ts = ts(fs.get(k)); s.idx = idx(fs.get(k));
            int e = end[k], a = e - w;
            if (fr != null && a >= 0) {
                double acr = ptp(fr, a, e), aci = ptp(fi, a, e), dcr = mean(red, a, e), dci = mean(ir, a, e);
                if (aci > 0 && dcr != 0 && dci != 0) { double r = (acr / dcr) / (aci / dci); if (!Double.isNaN(r) && !Double.isInfinite(r)) s.r = r; }
            }
            mine.add(s);
        }
        for (int k = 0; k < mine.size(); k++) {
            if (k < MEAN_S - 1) continue;
            double sr = 0; int n = 0;
            for (int q = k - MEAN_S + 1; q <= k; q++) if (!Double.isNaN(mine.get(q).r)) { sr += mine.get(q).r; n++; }
            if (n == 0) continue;
            Sec s = mine.get(k); s.r4 = sr / n; s.est4 = line(s.r4); s.pct = (int) Math.rint(s.est4);
        }
        res.secs.addAll(mine);
    }

    static double ptp(double[] x, int a, int e) { double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY; for (int i = a; i < e; i++) { if (x[i] < lo) lo = x[i]; if (x[i] > hi) hi = x[i]; } return hi - lo; }
    static double mean(double[] x, int a, int e) { double s = 0; for (int i = a; i < e; i++) s += x[i]; return s / Math.max(1, e - a); }

    // ------------------------------------------------------------------ the filter (as scipy butter(2, [lo, hi], 'band') and filtfilt(b, a, x), padtype odd)
    private static double[][] BA;
    /** {b, a} of the 2nd-order Butterworth band-pass 0.5-4 Hz at 50 Hz (5 coefficients each). */
    static synchronized double[][] bandpass() { if (BA == null) BA = butterBand(2, BAND_LO_HZ / (FS / 2.0), BAND_HI_HZ / (FS / 2.0)); return BA; }
    // 0.147.0 SPO2RATE begin
    /** 0.147.0 (AUDIT-BODY S1; OPTICAL 9 OBSERVED: whole R20 sessions at 25 samples a second, e.g. 19 Dec 1,271 / 1,271 catch frames): the slowest run rate used (0.5-4 Hz needs over 8). */
    static final int MIN_RATE = 10;
    private static final Map<Integer, double[][]> BAS = new HashMap<>();
    /** {b, a} of the 0.5-4 Hz band-pass at fs samples a second (cached per rate; 50 = bandpass()). */
    static synchronized double[][] bandpass(int fs) { if (fs == FS) return bandpass(); double[][] ba = BAS.get(fs); if (ba == null) { ba = butterBand(2, BAND_LO_HZ / (fs / 2.0), BAND_HI_HZ / (fs / 2.0)); BAS.put(fs, ba); } return ba; }
    // 0.147.0 SPO2RATE end

    /** Digital Butterworth band-pass of order n (scipy's design: prewarp, analog prototype, lowpass-to-bandpass, bilinear at fs = 2). wlo / whi as fractions of Nyquist. */
    static double[][] butterBand(int n, double wlo, double whi) {
        double fs = 2.0;
        double w1 = 2 * fs * Math.tan(Math.PI * wlo / fs), w2 = 2 * fs * Math.tan(Math.PI * whi / fs);
        double bw = w2 - w1, wo = Math.sqrt(w1 * w2);
        // prototype poles -exp(j pi m / (2n)), m = -n+1, -n+3, ..., n-1
        double[][] p = new double[n][];
        for (int k = 0; k < n; k++) { int m = -n + 1 + 2 * k; double th = Math.PI * m / (2.0 * n); p[k] = new double[] { -Math.cos(th), -Math.sin(th) }; }
        // lowpass -> bandpass: p_lp = p bw / 2; p_bp = p_lp +- sqrt(p_lp^2 - wo^2); n zeros at 0; gain bw^n
        double[][] pb = new double[2 * n][];
        for (int k = 0; k < n; k++) {
            double[] pl = { p[k][0] * bw / 2, p[k][1] * bw / 2 };
            double[] sq = csqrt(csub(cmul(pl, pl), new double[] { wo * wo, 0 }));
            pb[k] = cadd(pl, sq); pb[k + n] = csub(pl, sq);
        }
        double kk = Math.pow(bw, n);
        // bilinear (fs2 = 4): z -> (4 + z) / (4 - z); zeros: n at (4+0)/(4-0) = 1, n more at -1
        double fs2 = 2 * fs;
        double[][] pz = new double[2 * n][];
        double[] num = { 1, 0 }, den = { 1, 0 };
        for (int k = 0; k < 2 * n; k++) { pz[k] = cdiv(new double[] { fs2 + pb[k][0], pb[k][1] }, new double[] { fs2 - pb[k][0], -pb[k][1] }); den = cmul(den, new double[] { fs2 - pb[k][0], -pb[k][1] }); }
        for (int k = 0; k < n; k++) num = cmul(num, new double[] { fs2, 0 });
        double kz = kk * cdiv(num, den)[0];
        double[] zs = new double[2 * n]; for (int k = 0; k < n; k++) { zs[k] = 1; zs[k + n] = -1; }
        double[] b = polyReal(zs); for (int k = 0; k < b.length; k++) b[k] *= kz;
        double[] a = polyComplexReal(pz);
        return new double[][] { b, a };
    }
    private static double[] polyReal(double[] roots) { double[] c = { 1 }; for (double r : roots) { double[] d = new double[c.length + 1]; for (int i = 0; i < c.length; i++) { d[i] += c[i]; d[i + 1] -= r * c[i]; } c = d; } return c; }
    private static double[] polyComplexReal(double[][] roots) {
        double[][] c = { { 1, 0 } };
        for (double[] r : roots) { double[][] d = new double[c.length + 1][2]; for (int i = 0; i < c.length; i++) { d[i][0] += c[i][0]; d[i][1] += c[i][1]; double[] m = cmul(c[i], r); d[i + 1][0] -= m[0]; d[i + 1][1] -= m[1]; } c = d; }
        double[] out = new double[c.length]; for (int i = 0; i < c.length; i++) out[i] = c[i][0]; return out;
    }
    private static double[] cadd(double[] x, double[] y) { return new double[] { x[0] + y[0], x[1] + y[1] }; }
    private static double[] csub(double[] x, double[] y) { return new double[] { x[0] - y[0], x[1] - y[1] }; }
    private static double[] cmul(double[] x, double[] y) { return new double[] { x[0] * y[0] - x[1] * y[1], x[0] * y[1] + x[1] * y[0] }; }
    private static double[] cdiv(double[] x, double[] y) { double d = y[0] * y[0] + y[1] * y[1]; return new double[] { (x[0] * y[0] + x[1] * y[1]) / d, (x[1] * y[0] - x[0] * y[1]) / d }; }
    private static double[] csqrt(double[] x) { double m = Math.hypot(x[0], x[1]); double re = Math.sqrt(Math.max(0, (m + x[0]) / 2)), im = Math.sqrt(Math.max(0, (m - x[0]) / 2)); return new double[] { re, x[1] < 0 ? -im : im }; }

    /** Zero-phase filtering as scipy.signal.filtfilt(b, a, x) with its defaults (odd extension of 3 x max(len(a), len(b)) samples, lfilter_zi start). Null when x is too short. */
    static double[] filtfilt(double[] b, double[] a, double[] x) {
        int pad = 3 * Math.max(a.length, b.length);
        if (x == null || x.length <= pad) return null;
        int n = x.length;
        double[] ext = new double[n + 2 * pad];
        for (int i = 0; i < pad; i++) ext[i] = 2 * x[0] - x[pad - i];
        System.arraycopy(x, 0, ext, pad, n);
        for (int i = 0; i < pad; i++) ext[pad + n + i] = 2 * x[n - 1] - x[n - 2 - i];
        double[] zi = lfilterZi(b, a);
        double[] y = lfilter(b, a, ext, scale(zi, ext[0]));
        double[] r = new double[y.length]; for (int i = 0; i < y.length; i++) r[i] = y[y.length - 1 - i];
        double[] y2 = lfilter(b, a, r, scale(zi, r[0]));
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = y2[y2.length - 1 - (pad + i)];
        return out;
    }
    private static double[] scale(double[] v, double s) { double[] o = new double[v.length]; for (int i = 0; i < v.length; i++) o[i] = v[i] * s; return o; }
    /** Direct form II transposed with initial state z (length max(len a, len b) - 1); a[0] = 1. */
    static double[] lfilter(double[] b, double[] a, double[] x, double[] z0) {
        int m = Math.max(a.length, b.length);
        double[] bb = Arrays.copyOf(b, m), aa = Arrays.copyOf(a, m);
        double[] z = Arrays.copyOf(z0, m - 1), y = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double xi = x[i], yi = bb[0] * xi + (m > 1 ? z[0] : 0);
            for (int k = 0; k < m - 2; k++) z[k] = bb[k + 1] * xi + z[k + 1] - aa[k + 1] * yi;
            if (m > 1) z[m - 2] = bb[m - 1] * xi - aa[m - 1] * yi;
            y[i] = yi;
        }
        return y;
    }
    /** scipy lfilter_zi: solve (I - A^T companion) zi = b[1:] - a[1:] b[0]. */
    static double[] lfilterZi(double[] b, double[] a) {
        int m = Math.max(a.length, b.length), k = m - 1;
        double[] bb = Arrays.copyOf(b, m), aa = Arrays.copyOf(a, m);
        double[][] M = new double[k][k + 1];
        // companion(a).T: first column = -a[1:], superdiagonal of the transpose... built as I - C^T with C = companion(a)
        double[][] C = new double[k][k];
        for (int j = 0; j < k; j++) C[0][j] = -aa[j + 1];
        for (int i = 1; i < k; i++) C[i][i - 1] = 1;
        for (int i = 0; i < k; i++) for (int j = 0; j < k; j++) M[i][j] = (i == j ? 1 : 0) - C[j][i];
        for (int i = 0; i < k; i++) M[i][k] = bb[i + 1] - aa[i + 1] * bb[0];
        for (int c = 0; c < k; c++) {
            int piv = c; for (int r = c + 1; r < k; r++) if (Math.abs(M[r][c]) > Math.abs(M[piv][c])) piv = r;
            double[] t = M[c]; M[c] = M[piv]; M[piv] = t;
            for (int r = 0; r < k; r++) { if (r == c) continue; double f = M[r][c] / M[c][c]; for (int q = c; q <= k; q++) M[r][q] -= f * M[c][q]; }
        }
        double[] zi = new double[k]; for (int i = 0; i < k; i++) zi[i] = M[i][k] / M[i][i];
        return zi;
    }

    // ------------------------------------------------------------------ phone vs strap
    /** Phone values against R18 byte 82 (70-100 only) on the same record index. */
    static Agree agree(Result r, List<byte[]> r18) {
        Agree g = new Agree();
        Map<Long, Integer> b82 = new HashMap<>();
        if (r18 != null) for (byte[] f : r18) if (R18Codec.isR18(f)) b82.put(R18Codec.u32(f, 11), R18Codec.u8(f, 82));
        List<Integer> err = new ArrayList<>(), strap = new ArrayList<>(), phone = new ArrayList<>();
        if (r != null) for (Sec s : r.secs) {
            Integer v = b82.get(s.idx);
            if (v == null || v < PCT_LO || v > PCT_HI || s.pct < 0) continue;
            err.add(s.pct - v); strap.add(v); phone.add(s.pct);
        }
        g.n = err.size();
        if (g.n > 0) {
            int w1 = 0, ex = 0; for (int e : err) { if (Math.abs(e) <= 1) w1++; if (e == 0) ex++; }
            g.within1 = w1 / (double) g.n; g.exact = ex / (double) g.n;
            List<Integer> se = new ArrayList<>(err); Collections.sort(se);
            g.medianErr = se.size() % 2 == 1 ? se.get(se.size() / 2) : 0.5 * (se.get(se.size() / 2 - 1) + se.get(se.size() / 2));
            g.strapMedian = medianInt(strap); g.phoneMedian = medianInt(phone);
        }
        return g;
    }

    /** The strap's own value for the newest window seconds in these R18 records: median of 70-100 values at window seconds 4 and later of the newest window (-1 none). */
    static int strapNow(List<byte[]> r18) {
        List<byte[]> w = new ArrayList<>();
        if (r18 != null) for (byte[] f : r18) if (R18Codec.isR18(f) && R18Codec.u8(f, 82) != 0) w.add(f);
        if (w.isEmpty()) return -1;
        Collections.sort(w, new Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { return Long.compare(R18Codec.ts(a), R18Codec.ts(b)); } });
        int s = w.size() - 1; while (s > 0 && R18Codec.ts(w.get(s)) - R18Codec.ts(w.get(s - 1)) <= 3) s--;
        long t0 = R18Codec.ts(w.get(s));
        List<Integer> v = new ArrayList<>();
        for (int i = s; i < w.size(); i++) { int b = R18Codec.u8(w.get(i), 82); if (R18Codec.ts(w.get(i)) - t0 >= 4 && b >= PCT_LO && b <= PCT_HI) v.add(b); }
        return medianInt(v);
    }

    static int medianInt(List<Integer> v) {
        if (v == null || v.isEmpty()) return -1;
        List<Integer> s = new ArrayList<>(v); Collections.sort(s); int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : (int) Math.round(0.5 * (s.get(n / 2 - 1) + s.get(n / 2)));
    }

    // ------------------------------------------------------------------ text, file rows, key line
    /** The 'SpO2 now' card (A6): the strap's value first, the phone's beside it, labelled. */
    static String card(int strap, Result r, Agree g) {
        StringBuilder b = new StringBuilder("SpO2 now: ");
        b.append(strap >= 0 ? "strap " + strap + " %" : "strap value not in this pull");
        boolean beside = r != null && r.median >= 0 && g != null && g.n > 0 && g.phoneMedian >= 0;      // FIX146 (review NIT 1): the phone's value only beside the strap's on the same seconds
        if (beside) b.append(" \u00b7 phone ").append(phoneText(g.phoneMedian)).append(" (" + LABEL + ")");
        else b.append(" \u00b7 phone ").append(r != null && r.median >= 0 ? "estimate not shown: no strap 70-100 value on the same seconds" : "no red / infrared seconds").append(" (" + LABEL + ")");
        if (r != null && r.median >= 0) b.append(String.format(Locale.UK, ". %d seconds of red / infrared", r.estimates()));
        if (beside) b.append(String.format(Locale.UK, "; phone vs strap on the same %d seconds (strap %d %% there): within 1 point %.0f %%, median difference %+.1f", g.n, g.strapMedian, 100 * g.within1, g.medianErr));
        b.append(". Strap estimate, not checked against an oximeter.");
        return b.toString();
    }
    /** A phone value as shown: '96 %'; outside 70-100 the strap would give a code instead of a value (1 = 69 or lower, 2 = 101-103, 3 = 104 or more). */
    static String phoneText(int p) { return p > PCT_HI ? "above 100 (" + p + ")" : p < PCT_LO ? "below 70 (" + p + ")" : p + " %"; }
    static String text(Result r) {
        if (r == null || r.median < 0) return "Phone SpO2: no red / infrared seconds (" + LABEL + ")";
        return String.format(Locale.UK, "Phone SpO2 %s over %d seconds (%s)", phoneText(r.median), r.estimates(), LABEL);
    }
    static final String CSV_HEADER = "ts,rec_idx,r,r_4s,est_4s,pct_4s,note";
    static List<String> csvRows(Result r) {
        List<String> out = new ArrayList<>();
        if (r == null) return out;
        for (Sec s : r.secs) out.add(String.format(Locale.UK, "%d,%d,%s,%s,%s,%d,%s", s.ts, s.idx, num(s.r), num(s.r4), num(s.est4), s.pct, LABEL));
        return out;
    }
    private static String num(double v) { return Double.isNaN(v) ? "" : String.format(Locale.UK, "%.5f", v); }
    /** SPO2_CALC key line (no identifiers). */
    static String keyLine(Result r, Agree g, int strap) {
        return String.format(Locale.UK, "SPO2_CALC frames=%d redir=%d glitch=%d runs=%d est=%d phone=%d strap=%d n=%d med_err=%s within1=%s exact=%s note=not_checked",
                r == null ? 0 : r.frames, r == null ? 0 : r.redIrFrames, r == null ? 0 : r.glitch, r == null ? 0 : r.runs, r == null ? 0 : r.estimates(), r == null ? -1 : r.median, strap,
                g == null ? 0 : g.n, g == null || Double.isNaN(g.medianErr) ? "-" : String.format(Locale.UK, "%.1f", g.medianErr),
                g == null || Double.isNaN(g.within1) ? "-" : String.format(Locale.UK, "%.2f", g.within1), g == null || Double.isNaN(g.exact) ? "-" : String.format(Locale.UK, "%.2f", g.exact));
    }
}
