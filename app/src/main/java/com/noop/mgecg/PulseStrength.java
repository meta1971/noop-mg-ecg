package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

// FILE VERSION 0.119.0 (6 Dec 2026, SL12): new. Pulse strength (perfusion / vasomotor) from the stored R18 record only. Pure Java 8, no Android class. Sends nothing.
//
// Decode used (SL12 report, 6 Dec 2026; R20 = raw 50 Hz green with its AFE header, R26 = 25 Hz green slot A):
//   byte 107 = floor(8 x mean slot-A green photocurrent of that second, uA), byte 106 = the same for slot B; 255 = clipped (>= 31.9 uA).
//     OBSERVED 118/119 s within 1 count (6 R20 runs, straps A and C; offset taken from the APPLIED AFE header, also while A's AFE was stuck) and
//     40 s of R26 in 25 Hz mode (B, C; offset from the gain word), |error| <= ~5 counts.
//   bytes 108/109 (int8) = a log pulse-power index of slot B / slot A, about 0.9 x 10log10(0.5-4 Hz power, counts^2) - 14 dB, sd 4 dB
//     (INFERRED, n 108); -128 = not computed, and then bytes 106/107 are frozen at their last value (OBSERVED: every gain-word change in 6,561 s).
//   bytes 75-76 gain word: step = bits 8-11 (7..11 = 14.0/17.5/22.0/27.5/33.5 mA green LED A; 12 = green paused), offsets bits 4-5 / 6-7 (x 8 uA), flags bits 12-15.
// Model (held-out, SL12): ln AC_uA = A_AC + B_AC x pulseDb, pulseDb = (b108 + b109) / 2; ln PI = A_PI + B_PI x (pulseDb ln10/20 - ln DC_uA).
//   PI is LED-independent (AC and DC both scale with the LED current), so the series runs through AGC steps; DC / LED mA is the DC trend.
//   Calibrated on daytime ECG readings only (8 runs, 3 straps). Night use = relative to the night median; absolute PI is approximate (x1.6-1.9 per second).
final class PulseStrength {
    private PulseStrength() {}

    static final double A_AC = -5.260, B_AC = 0.0864, A_PI = -5.875, B_PI = 0.6033;
    static final int F_INVALID = 1, F_CLIPPED = 2, F_PARTIAL = 4, F_AGC = 8, F_MOTION = 16, F_NOTWORN = 32, F_STEP = 64, F_RAW50 = 128;
    static final double MOTION_G = 0.02;
    static final int AGC_HOLD_S = 5, EPOCH_S = 30;
    static final double DROP_LN = Math.log(0.7);          // vasoconstriction burst: smoothed PI >= 30 % below its trailing baseline (PWA-drop convention)
    static final int BASE_S = 60, BASE_MIN = 20, SMOOTH_HALF = 2, DROP_MIN_S = 3, DROP_MAX_S = 60;
    private static final double LN10_20 = Math.log(10) / 20.0;

    static double ledMa(int step) {
        switch (step) { case 7: return 14.0; case 8: return 17.5; case 9: return 22.0; case 10: return 27.5; case 11: return 33.5; default: return Double.NaN; }
    }

    /** One second. lnPi / dcNorm are NaN unless usable. */
    static final class Second {
        long ts; int flags; double pulseDb, acUa, dcUa, lnPi, dcNorm; boolean usable;
        double smooth = Double.NaN, base = Double.NaN; boolean inDrop;
        /** Perfusion index in percent (NaN when not usable). */
        double piPct() { return 100.0 * Math.exp(lnPi); }
    }
    /** One 30-s epoch: features for the stager. piRel / dcRel in ln units vs the night median (0.1 = +10 %); slope in ln units per minute (90-s window). */
    static final class Epoch {
        long start; int n, nUsable, drops, dropSec; double coverage, piRel, dcRel, slopePerMin, sd, piPct;
    }
    static final class Drop { long start; int seconds; double depthLn; }
    static final class Result {
        final List<Second> seconds = new ArrayList<>(); final List<Epoch> epochs = new ArrayList<>(); final List<Drop> drops = new ArrayList<>();
        double nightLnPi = Double.NaN, nightLnDcNorm = Double.NaN;
    }

    private static int u8(byte[] f, int o) { return f[o] & 0xff; }
    private static long u32(byte[] f, int o) { return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24); }
    private static float f32(byte[] f, int o) { return Float.intBitsToFloat((int) u32(f, o)); }
    private static int i16(byte[] f, int o) { return (short) ((f[o] & 0xff) | ((f[o + 1] & 0xff) << 8)); }
    static boolean isR18(byte[] f) { return f != null && f.length == 124 && u8(f, 8) == 47 && u8(f, 9) == 18; }
    static long ts(byte[] f) { return u32(f, 15); }

    static double median(double[] v, int n) {
        if (n == 0) return Double.NaN;
        double[] c = Arrays.copyOf(v, n); Arrays.sort(c);
        return (n % 2 == 1) ? c[n / 2] : 0.5 * (c[n / 2 - 1] + c[n / 2]);
    }

    /** Per-second values from R18 records (any order, duplicates dropped by timestamp). */
    static List<Second> perSecond(List<byte[]> recs) {
        TreeMap<Long, byte[]> m = new TreeMap<>();
        for (byte[] f : recs) if (isR18(f) && !m.containsKey(ts(f))) m.put(ts(f), f);
        List<Second> out = new ArrayList<>(m.size());
        int lastW = -1; long lastChange = Long.MIN_VALUE / 2;
        for (Map.Entry<Long, byte[]> en : m.entrySet()) {
            byte[] f = en.getValue(); long t = en.getKey();
            int b106 = u8(f, 106), b107 = u8(f, 107), b108 = f[108], b109 = f[109];
            int w = u8(f, 75) | (u8(f, 76) << 8), step = (w >> 8) & 15, satf = (w >> 12) & 15;
            double acc = f32(f, 41); int skin = i16(f, 73), hr = u8(f, 22);
            if (lastW >= 0 && w != lastW) lastChange = t;
            lastW = w;
            int fl = 0;
            if (b108 == -128 || b109 == -128 || step == 12 || satf != 0) fl |= F_INVALID;
            if (b106 == 255 && b107 == 255) fl |= F_CLIPPED; else if (b106 == 255 || b107 == 255) fl |= F_PARTIAL;
            if (t - lastChange <= AGC_HOLD_S) fl |= F_AGC;
            if (Double.isNaN(acc) || acc > MOTION_G) fl |= F_MOTION;
            if (skin == -5000 || hr == 0) fl |= F_NOTWORN;
            double led = ledMa(step);
            if (Double.isNaN(led)) fl |= F_STEP;
            if ((u8(f, 10) & 0x80) == 0) fl |= F_RAW50;
            Second s = new Second(); s.ts = t; s.flags = fl;
            s.pulseDb = (b108 + b109) / 2.0;
            double lv = (b106 < 255 && b107 < 255) ? (b106 + b107) / 16.0 : (b107 < 255 ? b107 / 8.0 : (b106 < 255 ? b106 / 8.0 : Double.NaN));
            s.dcUa = lv;
            boolean inv = (fl & F_INVALID) != 0;
            s.acUa = inv ? Double.NaN : Math.exp(A_AC + B_AC * s.pulseDb);
            double lnpi = (!inv && !Double.isNaN(lv) && lv > 0) ? A_PI + B_PI * (s.pulseDb * LN10_20 - Math.log(lv)) : Double.NaN;
            double dcn = (!Double.isNaN(led) && !Double.isNaN(lv) && !inv) ? lv / led : Double.NaN;
            s.usable = (fl & (F_INVALID | F_CLIPPED | F_AGC | F_MOTION | F_NOTWORN)) == 0 && !Double.isNaN(lnpi);
            s.lnPi = s.usable ? lnpi : Double.NaN;
            s.dcNorm = (s.usable && !Double.isNaN(dcn)) ? dcn : Double.NaN;
            out.add(s);
        }
        return out;
    }

    /** Whole analysis. epochStart = first epoch's start (unix s), or null for the first record's second. */
    static Result analyse(List<byte[]> recs, Long epochStart) {
        Result r = new Result();
        List<Second> S = perSecond(recs);
        r.seconds.addAll(S);
        if (S.isEmpty()) return r;
        int n = S.size();
        double[] buf = new double[n]; int k = 0;
        for (Second s : S) if (s.usable) buf[k++] = s.lnPi;
        r.nightLnPi = median(buf, k);
        k = 0;
        for (Second s : S) if (!Double.isNaN(s.dcNorm)) buf[k++] = Math.log(s.dcNorm);
        r.nightLnDcNorm = median(buf, k);
        HashMap<Long, Second> by = new HashMap<>(n * 2);
        for (Second s : S) by.put(s.ts, s);
        double[] w = new double[Math.max(BASE_S, 2 * SMOOTH_HALF + 1)];
        for (Second s : S) {
            int c = 0;
            for (int d = -SMOOTH_HALF; d <= SMOOTH_HALF; d++) { Second q = by.get(s.ts + d); if (q != null && q.usable) w[c++] = q.lnPi; }
            s.smooth = c >= 3 ? median(w, c) : Double.NaN;
            c = 0;
            for (int d = 1; d <= BASE_S; d++) { Second q = by.get(s.ts - d); if (q != null && q.usable) w[c++] = q.lnPi; }
            s.base = c >= BASE_MIN ? median(w, c) : Double.NaN;
            s.inDrop = !Double.isNaN(s.smooth) && !Double.isNaN(s.base) && s.smooth - s.base <= DROP_LN;
        }
        for (int i = 0; i < n; ) {
            if (!S.get(i).inDrop) { i++; continue; }
            int j = i;
            while (j + 1 < n && S.get(j + 1).inDrop && S.get(j + 1).ts == S.get(j).ts + 1) j++;
            int dur = (int) (S.get(j).ts - S.get(i).ts + 1);
            if (dur >= DROP_MIN_S && dur <= DROP_MAX_S) {
                Drop d = new Drop(); d.start = S.get(i).ts; d.seconds = dur; d.depthLn = Double.POSITIVE_INFINITY;
                for (int q = i; q <= j; q++) d.depthLn = Math.min(d.depthLn, S.get(q).smooth - S.get(q).base);
                r.drops.add(d);
            }
            i = j + 1;
        }
        long t0 = epochStart == null ? S.get(0).ts : epochStart;
        long nE = (S.get(n - 1).ts - t0) / EPOCH_S + 1;
        int di = 0;
        double[] lp = new double[EPOCH_S], ld = new double[EPOCH_S];
        double[] wx = new double[EPOCH_S * 3], wy = new double[EPOCH_S * 3];
        for (long e = 0; e < nE; e++) {
            long a = t0 + e * EPOCH_S, b = a + EPOCH_S;
            Epoch ep = new Epoch(); ep.start = a;
            int nl = 0, nd = 0, ds = 0, nsec = 0;
            for (long t = a; t < b; t++) {
                Second s = by.get(t); if (s == null) continue;
                nsec++;
                if (s.usable) lp[nl++] = s.lnPi;
                if (!Double.isNaN(s.dcNorm)) ld[nd++] = Math.log(s.dcNorm);
                if (s.inDrop) ds++;
            }
            ep.n = nsec; ep.nUsable = nl; ep.coverage = nl / (double) EPOCH_S; ep.dropSec = ds;
            double mlp = median(lp, nl);
            ep.piRel = nl >= 5 ? mlp - r.nightLnPi : Double.NaN;
            ep.dcRel = nd >= 5 ? median(ld, nd) - r.nightLnDcNorm : Double.NaN;
            ep.piPct = nl >= 5 ? 100.0 * Math.exp(mlp) : Double.NaN;
            int nw = 0;
            for (long t = a - 30; t < b + 30; t++) { Second s = by.get(t); if (s != null && s.usable) { wx[nw] = s.ts - (a + 15); wy[nw] = s.lnPi; nw++; } }
            if (nw >= 20) {
                double mx = 0, my = 0; for (int q = 0; q < nw; q++) { mx += wx[q]; my += wy[q]; } mx /= nw; my /= nw;
                double sxx = 0, sxy = 0; for (int q = 0; q < nw; q++) { sxx += (wx[q] - mx) * (wx[q] - mx); sxy += (wx[q] - mx) * (wy[q] - my); }
                ep.slopePerMin = sxx > 0 ? 60.0 * sxy / sxx : Double.NaN;
            } else ep.slopePerMin = Double.NaN;
            if (nl >= 10) {
                double m = 0; for (int q = 0; q < nl; q++) m += lp[q]; m /= nl;
                double v = 0; for (int q = 0; q < nl; q++) v += (lp[q] - m) * (lp[q] - m);
                ep.sd = Math.sqrt(v / (nl - 1));
            } else ep.sd = Double.NaN;
            int cnt = 0;
            while (di < r.drops.size() && r.drops.get(di).start < a) di++;
            for (int q = di; q < r.drops.size() && r.drops.get(q).start < b; q++) cnt++;
            ep.drops = cnt;
            r.epochs.add(ep);
        }
        return r;
    }

    /** One line for a report / log: usable share, night median PI and DC trend, drop events per hour of usable data. */
    static String summary(Result r) {
        int u = 0; for (Second s : r.seconds) if (s.usable) u++;
        return String.format(Locale.US, "pulse strength: %d of %d s usable, night median PI %.2f %%, DC %.3f uA/mA, %d vasoconstriction drops (%.1f per usable hour)",
                u, r.seconds.size(), 100.0 * Math.exp(r.nightLnPi), Math.exp(r.nightLnDcNorm), r.drops.size(), u > 0 ? r.drops.size() * 3600.0 / u : 0.0);
    }
}
