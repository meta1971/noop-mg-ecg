package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (P) P5 (BPPAT item 6): pat() inverts the raw green counts before filtering (more blood = less light, as XrefMetrics.pat and EcgAux do), so its peaks are the systolic peaks and foot148 finds the tangent foot of the real upstroke (before: the 'peak' was the pulse valley, and a foot came on 0 of 29 clean readings).
// FILE VERSION 0.148.0 (21 Dec 2026): (F) Pat also gives pulse arrival at the FOOT of the pulse rise (footMedianMs / footSdMs, foot148), the report card's definition; the peak values and every other field unchanged (BpCapture keeps the peak).
// FILE VERSION 0.25.0 (29 Oct 2026): pulse arrival time (ECG R wave to the wrist green-LED pulse peak) from the stored 50 Hz optical records of the reading. Pure Java. Research only.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class ProDetect {
    private ProDetect() {}

    static final class Ex {
        boolean found, ecgCovers; double startRel, durS, steps, cadence, peakHr = Double.NaN, restHr = Double.NaN, hr0 = Double.NaN, hr30 = Double.NaN, hr60 = Double.NaN, hr90 = Double.NaN;
    }

    private static double hrBetween(double[] bt, double a, double b) {
        double sum = 0; int n = 0; for (int i = 1; i < bt.length; i++) { if (bt[i - 1] >= a && bt[i] <= b) { double d = bt[i] - bt[i - 1]; if (d > 0.35 && d < 1.6) { sum += d; n++; } } }
        return n >= 4 ? 60.0 / (sum / n) : Double.NaN;
    }

    /** Exercise (activity class above 0 in the strap's per-second records) in the 10 minutes before or during the reading, with the heart-rate recovery taken from the ECG (the optical rate reads low after exercise). */
    static Ex exercise(ProAnalysis.Result R, List<byte[]> r18) {
        Ex E = new Ex(); if (R == null || r18 == null || r18.size() < 60 || R.beatTimes == null || R.recT == null) return E;
        java.util.TreeMap<Long, int[]> m = new java.util.TreeMap<>(); for (byte[] f : r18) m.put(ProAnalysis.u32(f, 15), new int[] {f[22] & 0xFF, ProAnalysis.u16(f, 57), f[63] & 0xFF});
        long[] ks = new long[m.size()]; int c = 0; for (Long k : m.keySet()) ks[c++] = k;
        List<long[]> runs = new ArrayList<>(); long rs = -1, re = -1;
        for (long t : ks) { if (m.get(t)[2] > 0) { if (rs < 0) { rs = t; re = t; } else if (t - re <= 5) re = t; else { runs.add(new long[] {rs, re}); rs = t; re = t; } } }
        if (rs >= 0) runs.add(new long[] {rs, re});
        long[] best = null; double lim = R.t0 + R.seconds;
        for (long[] r : runs) { int st = (m.get(r[1])[1] - m.get(r[0])[1]) & 0xFFFF; if (r[1] - r[0] >= 20 && st >= 30 && st * 60.0 / (r[1] - r[0] + 1) >= 80 && r[1] <= lim && r[0] >= R.t0 - 600) best = r; }      // 0.25.3: 80 steps a minute or more, so a short walk to a chair is not called exercise
        if (best == null) return E;
        long a = best[0], b = best[1]; E.found = true; E.startRel = a - R.t0; E.durS = b - a + 1; E.steps = (m.get(b)[1] - m.get(a)[1]) & 0xFFFF; E.cadence = E.steps * 60.0 / E.durS;
        double pk = 0; for (long t : ks) if (t >= a && t <= b + 5) pk = Math.max(pk, m.get(t)[0]); E.peakHr = pk;
        List<Double> rest = new ArrayList<>(); for (long t : ks) if (t >= a - 90 && t <= a - 10 && m.get(t)[0] > 30) rest.add((double) m.get(t)[0]);
        if (rest.size() >= 30) { double[] x = new double[rest.size()]; for (int i = 0; i < x.length; i++) x[i] = rest.get(i); E.restHr = ProDsp.median(x); }
        double[] bt = new double[R.beatTimes.length]; for (int i = 0; i < bt.length; i++) { int s = (int) Math.floor(R.beatTimes[i]); s = Math.max(0, Math.min(R.recT.length - 1, s)); bt[i] = R.recT[s] + (R.beatTimes[i] - s); }
        E.hr0 = hrBetween(bt, b + 3, b + 13); E.hr30 = hrBetween(bt, b + 25, b + 35); E.hr60 = hrBetween(bt, b + 55, b + 65); E.hr90 = hrBetween(bt, b + 85, b + 95); E.ecgCovers = !Double.isNaN(E.hr0);
        return E;
    }

    /** 0.26.1: strap seconds whose wrist rotation (SD of the gyroscope magnitude over the second, stored 100 Hz motion) is above max(1.5 deg/s, 4 x the reading's median). */
    static java.util.Set<Long> motionRejects(List<byte[]> r21) {
        java.util.Set<Long> out = new java.util.HashSet<>(); if (r21 == null || r21.size() < 20) return out;
        List<double[]> v = new ArrayList<>();
        for (byte[] f : r21) { double s = 0, s2 = 0; for (int k = 0; k < 100; k++) { double gx = (short) ((f[640 + 2 * k] & 0xFF) | ((f[641 + 2 * k] & 0xFF) << 8)) / 16.384, gy = (short) ((f[840 + 2 * k] & 0xFF) | ((f[841 + 2 * k] & 0xFF) << 8)) / 16.384, gz = (short) ((f[1040 + 2 * k] & 0xFF) | ((f[1041 + 2 * k] & 0xFF) << 8)) / 16.384; double g = Math.sqrt(gx * gx + gy * gy + gz * gz); s += g; s2 += g * g; }
            double m = s / 100, sd = Math.sqrt(Math.max(0, s2 / 100 - m * m)); v.add(new double[] {ProAnalysis.u32(f, 15), sd}); }
        double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i)[1]; double thr = Math.max(1.5, 4 * ProDsp.median(a));
        for (double[] x : v) if (x[1] > thr) out.add((long) x[0]);
        return out;
    }

    // 0.27.1 ----------------------------------------------------------------------------------------------------------------
    /** The heartbeat seen by the wrist motion sensors (a wrist ballistocardiogram): the stored 100 Hz gyroscope and accelerometer, band-passed 1 to 15 Hz,
     *  averaged around every ECG R wave from -200 to +800 ms. snr = variance of the average against the residual variance per beat / beats
     *  (random timing gives about 1). Found on 27, 28 and 29 Oct with SNR 18 to 409; gyroscope peak 190 to 230 ms after R. */
    static final class Bcg { int beats; double gyroOnsetMs = Double.NaN, gyroPeakMs = Double.NaN, gyroPeakDps = Double.NaN, gyroSnr = Double.NaN, accPeakMs = Double.NaN, accPeakMg = Double.NaN, accSnr = Double.NaN; }

    static Bcg bcg(ProAnalysis.Result R, List<byte[]> r21) {
        Bcg B = new Bcg(); if (R == null || R.beatTimes == null || R.recT == null || r21 == null || r21.size() < 30) return B;
        List<byte[]> fr = new ArrayList<>(r21); fr.sort((a, b) -> Double.compare(ProAnalysis.u32(a, 15) + ProAnalysis.u16(a, 19) / 32768.0, ProAnalysis.u32(b, 15) + ProAnalysis.u16(b, 19) / 32768.0));
        int n = fr.size() * 100; double[] t = new double[n]; double[][] x = new double[6][n]; int m = 0;
        for (byte[] f : fr) {
            if (f.length < 1240 || ProAnalysis.u16(f, 24) < 100 || ProAnalysis.u16(f, 630) < 100) continue;
            double t0 = ProAnalysis.u32(f, 15) + ProAnalysis.u16(f, 19) / 32768.0;
            for (int k = 0; k < 100; k++) {
                t[m] = t0 + k / 100.0;
                for (int a = 0; a < 3; a++) x[a][m] = (short) ((f[640 + 200 * a + 2 * k] & 0xFF) | ((f[641 + 200 * a + 2 * k] & 0xFF) << 8)) / 16.384;      // gyroscope, deg/s
                for (int a = 0; a < 3; a++) x[3 + a][m] = (short) ((f[28 + 200 * a + 2 * k] & 0xFF) | ((f[29 + 200 * a + 2 * k] & 0xFF) << 8)) / 4096.0 * 1000.0;   // accelerometer, mg
                m++;
            }
        }
        if (m < 3000) return B;
        double[][] bp = ProDsp.bandPass(1, 15, 100);
        double[][] y = new double[6][m];
        int c0 = 0;
        for (int i = 1; i <= m; i++) {      // filter each contiguous chunk on its own
            if (i == m || t[i] - t[i - 1] > 0.05) {
                if (i - c0 >= 200) for (int a = 0; a < 6; a++) { double[] seg = new double[i - c0]; double mean = 0; for (int k = c0; k < i; k++) mean += x[a][k]; mean /= (i - c0); for (int k = c0; k < i; k++) seg[k - c0] = x[a][k] - mean; double[] f = ProDsp.filtfilt(seg, bp); System.arraycopy(f, 0, y[a], c0, f.length); }
                c0 = i;
            }
        }
        double[] tt = java.util.Arrays.copyOf(t, m);
        List<Integer> starts = new ArrayList<>();
        for (double tb : R.beatTimes) {
            int s = (int) Math.floor(tb); if (s < 0 || s >= R.recT.length) continue; double abs = R.recT[s] + (tb - s);
            int j = java.util.Arrays.binarySearch(tt, abs); if (j < 0) j = -j - 1;
            if (j - 20 < 0 || j + 80 > m) continue; if (tt[j + 79] - tt[j - 20] > 1.05) continue; starts.add(j - 20);
        }
        int N = starts.size(); B.beats = N; if (N < 40) return B;
        double[][] avg = new double[6][100]; double[] snr = new double[6];
        for (int a = 0; a < 6; a++) {
            for (int s0 : starts) for (int k = 0; k < 100; k++) avg[a][k] += y[a][s0 + k] / N;
            double va = 0, ma = 0; for (int k = 0; k < 100; k++) ma += avg[a][k] / 100; for (int k = 0; k < 100; k++) va += (avg[a][k] - ma) * (avg[a][k] - ma) / 100;
            double vr = 0; for (int s0 : starts) { double mr = 0; for (int k = 0; k < 100; k++) mr += (y[a][s0 + k] - avg[a][k]) / 100; double v = 0; for (int k = 0; k < 100; k++) { double d = y[a][s0 + k] - avg[a][k] - mr; v += d * d / 100; } vr += v / N; }
            snr[a] = vr > 0 ? va / (vr / N) : Double.NaN;
        }
        double[] mag = new double[100]; for (int k = 0; k < 100; k++) mag[k] = Math.sqrt(avg[0][k] * avg[0][k] + avg[1][k] * avg[1][k] + avg[2][k] * avg[2][k]);
        double bm = 0, bs = 0; for (int k = 0; k < 20; k++) bm += mag[k] / 20; for (int k = 0; k < 20; k++) bs += (mag[k] - bm) * (mag[k] - bm) / 20; bs = Math.sqrt(bs);
        int pk = 20; for (int k = 20; k < 100; k++) if (mag[k] > mag[pk]) pk = k;
        int on = -1; for (int k = 20; k <= pk; k++) if (mag[k] > bm + 4 * bs) { on = k; break; }
        B.gyroPeakMs = (pk - 20) * 10.0; B.gyroPeakDps = mag[pk]; B.gyroOnsetMs = on < 0 ? Double.NaN : (on - 20) * 10.0; B.gyroSnr = Math.max(snr[0], Math.max(snr[1], snr[2]));
        int ba = 3; for (int a = 4; a < 6; a++) if (snr[a] > snr[ba]) ba = a;
        int pa = 20; for (int k = 20; k < 100; k++) if (Math.abs(avg[ba][k]) > Math.abs(avg[ba][pa])) pa = k;
        B.accPeakMs = (pa - 20) * 10.0; B.accPeakMg = Math.abs(avg[ba][pa]); B.accSnr = snr[ba];
        return B;
    }

    /** The strap's own per-second quality flags during the reading (R18): optical saturation (gain word bits 12-15), strap-fit classifier (byte 81 bits 2-3),
     *  infrared chosen as the heart-rate source (byte 36 bit 4) and the optical log-variance (float at 113; lower is cleaner). Layouts from OpenStrap gen5_records.dart,
     *  checked on 438,764 seconds of this strap. */
    static final class Gates { int seconds, saturated, fitFlag, irSource; double logVar = Double.NaN; }

    static Gates gates(List<byte[]> r18, double t0, double t1) {
        Gates G = new Gates(); if (r18 == null) return G; List<Double> lv = new ArrayList<>();
        for (byte[] f : r18) {
            if (f.length < 124) continue; double t = ProAnalysis.u32(f, 15); if (t < t0 || t > t1) continue; G.seconds++;
            int w1 = (f[75] & 0xFF) | ((f[76] & 0xFF) << 8); if ((w1 & 0xF000) != 0) G.saturated++;
            if ((((f[81] & 0xFF) >> 2) & 3) != 0) G.fitFlag++;
            if ((f[36] & 0x10) != 0) G.irSource++;
            float v = Float.intBitsToFloat((int) ProAnalysis.u32(f, 113)); if (!Float.isNaN(v) && !Float.isInfinite(v) && v > -20 && v < 20) lv.add((double) v);
        }
        if (!lv.isEmpty()) G.logVar = med(lv);
        return G;
    }

    static final class Opt { String settings = ""; int settingChanges; int seconds; double greenPi = Double.NaN, greenDc = Double.NaN, irNear = Double.NaN, irFar = Double.NaN, irRatio = Double.NaN, irRatioMin = Double.NaN, irRatioMax = Double.NaN; }

    /** 0.25.3: green perfusion (median pulse peak-to-peak per second against the steady level, %) and the infrared near/far photodiode ratio (block 4, slot A over slot B) per 20 s, from the stored 50 Hz optical records of the reading. */
    static Opt optics(List<byte[]> r20, double t0, double t1) {
        Opt O = new Opt(); if (r20 == null) return O; String lastSet = "";
        List<double[]> g = new ArrayList<>(); List<Double> pp = new ArrayList<>(), dc = new ArrayList<>(), na = new ArrayList<>(), fa = new ArrayList<>(); java.util.TreeMap<Integer, List<Double>> rw = new java.util.TreeMap<>();
        for (byte[] f : r20) {
            double t = ProAnalysis.u32(f, 15); if (t < t0 || t > t1) continue; O.seconds++;
            { String st = String.format(java.util.Locale.UK, "LED %.1f mA, offsets %.0f / %.0f uA", ProAnalysis.u16(f, 28) / 100.0, (short) ProAnalysis.u16(f, 38) / 100.0, (short) ProAnalysis.u16(f, 45) / 100.0); if (!st.equals(lastSet)) { if (!lastSet.isEmpty()) O.settingChanges++; lastSet = st; if (!O.settings.contains(st)) O.settings += (O.settings.isEmpty() ? "" : "; ") + st; } }      // 0.27.1
            int n = f[26] & 0xFF; if (n >= 40 && n <= 50) { double[] x = new double[n]; double mx = -1e18, mn = 1e18, s = 0; for (int k = 0; k < n; k++) { int o = 26 + 21 + 4 * k; int r = (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8) | ((f[o + 2] & 0xFF) << 16); if ((r & 0x800000) != 0) r -= 0x1000000; x[k] = r; s += r; mx = Math.max(mx, r); mn = Math.min(mn, r); } pp.add(mx - mn); dc.add(s / n); }
            int ob = 26 + 422 * 4, m = f[ob] & 0xFF; if (m >= 40 && m <= 50) { double sa = 0, sb = 0; for (int k = 0; k < m; k++) { int oa = ob + 21 + 4 * k, obb = ob + 221 + 4 * k; int ra = (f[oa] & 0xFF) | ((f[oa + 1] & 0xFF) << 8) | ((f[oa + 2] & 0xFF) << 16), rb = (f[obb] & 0xFF) | ((f[obb + 1] & 0xFF) << 8) | ((f[obb + 2] & 0xFF) << 16); if ((ra & 0x800000) != 0) ra -= 0x1000000; if ((rb & 0x800000) != 0) rb -= 0x1000000; sa += ra; sb += rb; }
                sa /= m; sb /= m; na.add(sa); fa.add(sb); if (sb > 100) { int w = (int) ((t - t0) / 20); rw.computeIfAbsent(w, kk -> new ArrayList<>()).add(sa / sb); } }
        }
        if (pp.size() >= 20) { double d = med(dc); O.greenDc = d; if (Math.abs(d) > 10000) O.greenPi = 100.0 * med(pp) / Math.abs(d); }
        if (na.size() >= 20) { O.irNear = med(na); O.irFar = med(fa); }
        if (rw.size() >= 2) { List<Double> ws = new ArrayList<>(); for (List<Double> v : rw.values()) if (v.size() >= 5) ws.add(med(v)); if (!ws.isEmpty()) { O.irRatio = med(ws); O.irRatioMin = java.util.Collections.min(ws); O.irRatioMax = java.util.Collections.max(ws); } }
        return O;
    }
    private static double med(List<Double> v) { double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return ProDsp.median(a); }

    static final class Pat {
        int covered, confirmed, ivChecked, ivDisagree, earlyTotal, earlyNoPulse; List<Double> unconfirmedT = new ArrayList<>();      // 0.27.0 pulse-confirmed beats
        int beats, withPulse; double medianMs = Double.NaN, sdMs = Double.NaN, madMs = Double.NaN, breathPerMin = Double.NaN; double[] ms = new double[0]; double[] t = new double[0]; String note = "";
        double footMedianMs = Double.NaN, footSdMs = Double.NaN; int footBeats;      // 0.148.0 F: pulse arrival at the FOOT of the pulse rise (intersecting tangent: the steepest rise traced back to the lowest point before it), the report card's definition (EcgAux.shape)
    }

    // 0.148.0 F begin
    /** 0.148.0 (F, LITECG option 6): the foot of the pulse whose peak is at index i of the filtered chunk y (times tt, 50 Hz): the steepest rise in the 0.4 s before the peak, traced back
     *  along its tangent to the lowest point between 0.4 s before the peak and that rise (as EcgAux.shape does on the beat-locked average). NaN when the rise is not positive. */
    static double foot148(double[] y, double[] tt, int i) {
        int j0 = Math.max(1, i - 20), k = -1; double gk = 0;
        for (int j = j0; j < i && j + 1 < y.length; j++) { double dt = tt[j + 1] - tt[j - 1]; if (!(dt > 0)) continue; double g = (y[j + 1] - y[j - 1]) / dt; if (g > gk) { gk = g; k = j; } }      // FIX ROUND NIT-9 (REVIEW148C): two samples with one time stamp are skipped (no division by zero)
        if (k < 0 || gk <= 0) return Double.NaN;
        double mn = Double.MAX_VALUE; for (int j = Math.max(0, i - 20); j <= k; j++) mn = Math.min(mn, y[j]);
        return tt[k] - (y[k] - mn) / gk;
    }
    // 0.148.0 F end
    static Pat pat(ProAnalysis.Result R, List<byte[]> r20) {
        Pat P = new Pat();
        if (R == null || R.beatTimes == null || R.recT == null || r20 == null || r20.size() < 20) { P.note = "No stored optical data was found for this reading (the strap sends it with the next history pull)."; return P; }
        int nf = r20.size(); double[] ft = new double[nf]; double[][] fv = new double[nf][];
        for (int i = 0; i < nf; i++) {
            byte[] f = r20.get(i); ft[i] = ProAnalysis.u32(f, 15) + ProAnalysis.u16(f, 19) / 32768.0; int n = f[26] & 0xFF; if (n < 1 || n > 50) n = 0;
            fv[i] = new double[n]; for (int k = 0; k < n; k++) { int o = 26 + 21 + 4 * k; int r = (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8) | ((f[o + 2] & 0xFF) << 16); if ((r & 0x800000) != 0) r -= 0x1000000; fv[i][k] = r; }
        }
        // contiguous chunks (a gap of more than 1.5 s starts a new chunk), filtered 0.6 to 8 Hz, systolic peaks
        List<double[]> peaks = new ArrayList<>();
        int i0 = 0;
        while (i0 < nf) {
            int i1 = i0 + 1; while (i1 < nf && ft[i1] - ft[i1 - 1] <= 1.5) i1++;
            int tot = 0; for (int i = i0; i < i1; i++) tot += fv[i].length;
            if (tot >= 150) {
                double[] x = new double[tot], tt = new double[tot]; int p = 0; double mean = 0;
                for (int i = i0; i < i1; i++) for (int k = 0; k < fv[i].length; k++) { x[p] = fv[i][k]; tt[p] = ft[i] + k / 50.0; mean += x[p]; p++; }
                mean /= tot; for (int i = 0; i < tot; i++) x[i] -= mean;
                for (int i = 0; i < tot; i++) x[i] = -x[i];      // 0.149.0 P: P5 (BPPAT 6): blood volume = minus the green light (XrefMetrics.pat xo = -ox, EcgAux); was the raw light, whose 'peak' is the pulse valley
                double[] y = ProDsp.filtfilt(x, ProDsp.bandPass(0.6, 8, 50)); double sd = 0; for (double v : y) sd += v * v; sd = Math.sqrt(sd / tot);
                int last = -100;
                for (int i = 2; i < tot - 2; i++) {
                    if (!(y[i] >= y[i - 1] && y[i] > y[i + 1])) continue;
                    double lo = y[i]; for (int j = Math.max(0, i - 20); j < i; j++) lo = Math.min(lo, y[j]);
                    if (y[i] - lo < 0.3 * sd) continue;
                    // was: if (i - last < 20) { if (y[i] > peaks.get(peaks.size() - 1)[1]) { peaks.set(peaks.size() - 1, new double[] {tt[i], y[i]}); last = i; } continue; }      // 0.148.0 F (was)
                    if (i - last < 20) { if (y[i] > peaks.get(peaks.size() - 1)[1]) { peaks.set(peaks.size() - 1, new double[] {tt[i], y[i], foot148(y, tt, i)}); last = i; } continue; }      // 0.148.0 F: + the foot of this pulse
                    // was: peaks.add(new double[] {tt[i], y[i]}); last = i;      // 0.148.0 F (was)
                    peaks.add(new double[] {tt[i], y[i], foot148(y, tt, i)}); last = i;      // 0.148.0 F: + the foot of this pulse
                }
            }
            i0 = i1;
        }
        if (peaks.size() < 20) { P.note = "Too few pulse peaks in the optical record."; return P; }
        double[] pt = new double[peaks.size()]; for (int i = 0; i < pt.length; i++) pt[i] = peaks.get(i)[0];
        P.beats = R.beatTimes.length; List<Double> pat = new ArrayList<>(), at = new ArrayList<>();
        List<Double> foot148 = new ArrayList<>();      // 0.148.0 F
        for (double tb : R.beatTimes) {
            int s = (int) Math.floor(tb); if (s < 0 || s >= R.recT.length) continue; double abs = R.recT[s] + (tb - s);
            int j = Arrays.binarySearch(pt, abs + 0.10); if (j < 0) j = -j - 1;
            if (j < pt.length && pt[j] - abs < 0.7) { pat.add((pt[j] - abs) * 1000.0); at.add(abs); }
            if (j < pt.length && pt[j] - abs < 0.7) { double ft148 = peaks.get(j)[2]; if (!Double.isNaN(ft148) && ft148 > abs && ft148 < pt[j]) foot148.add((ft148 - abs) * 1000.0); }      // 0.148.0 F: the foot of the same matched pulse
        }
        P.withPulse = pat.size(); if (pat.size() < 20) { P.note = "Pulse found for only " + pat.size() + " beats."; return P; }
        P.footBeats = foot148.size(); if (foot148.size() >= 20) { double[] fa = new double[foot148.size()]; double fm = 0, fq = 0; for (int i = 0; i < fa.length; i++) { fa[i] = foot148.get(i); fm += fa[i]; } fm /= fa.length; for (double v : fa) fq += (v - fm) * (v - fm); P.footMedianMs = ProDsp.median(fa); P.footSdMs = Math.sqrt(fq / fa.length); }      // 0.148.0 F
        P.ms = new double[pat.size()]; P.t = new double[pat.size()]; for (int i = 0; i < P.ms.length; i++) { P.ms[i] = pat.get(i); P.t[i] = at.get(i); }
        P.medianMs = ProDsp.median(P.ms); double m = 0, q = 0; for (double v : P.ms) m += v; m /= P.ms.length; for (double v : P.ms) q += (v - m) * (v - m); P.sdMs = Math.sqrt(q / P.ms.length);
        double[] dev = new double[P.ms.length]; for (int i = 0; i < dev.length; i++) dev[i] = Math.abs(P.ms[i] - P.medianMs); P.madMs = ProDsp.median(dev);
        // 0.27.0 pulse-confirmed beats: confirmed when a pulse peak lies within 120 ms of this reading's usual delay; beats with no optical data within 1.5 s are not counted.
        {   int nb = R.beatTimes.length; double[] absB = new double[nb], pk = new double[nb]; Arrays.fill(pk, Double.NaN);
            for (int i = 0; i < nb; i++) {
                double tb = R.beatTimes[i]; int s = (int) Math.floor(tb); if (s < 0 || s >= R.recT.length) { absB[i] = Double.NaN; continue; } double abs = R.recT[s] + (tb - s); absB[i] = abs;
                double want = abs + P.medianMs / 1000.0; int j = Arrays.binarySearch(pt, want); if (j < 0) j = -j - 1; double best = Double.NaN, bd = 1e9;
                for (int c = Math.max(0, j - 1); c <= Math.min(pt.length - 1, j); c++) { double dd = Math.abs(pt[c] - want); if (dd < bd) { bd = dd; best = pt[c]; } }
                if (bd > 1.5) continue;
                P.covered++; if (bd <= 0.12) { P.confirmed++; pk[i] = best; } else P.unconfirmedT.add(tb);
            }
            for (int i = 1; i < nb; i++) if (!Double.isNaN(pk[i]) && !Double.isNaN(pk[i - 1])) { double rr = absB[i] - absB[i - 1], pp = pk[i] - pk[i - 1]; if (rr > 0.3 && rr < 2.0) { P.ivChecked++; if (Math.abs(rr - pp) > 0.06) P.ivDisagree++; } }
            if (R.earlyT != null) for (double te : R.earlyT) { int bi = -1; double bd2 = 1e9; for (int i = 0; i < nb; i++) { double dd = Math.abs(R.beatTimes[i] - te); if (dd < bd2) { bd2 = dd; bi = i; } }
                if (bi >= 0 && bd2 < 0.05) { P.earlyTotal++; if (Double.isNaN(pk[bi])) P.earlyNoPulse++; } }
        }
        // breathing: spectral peak of the pulse arrival series between 0.1 and 0.4 Hz (4 Hz grid)
        if (P.ms.length >= 30) {
            double t0 = P.t[0], t1 = P.t[P.t.length - 1]; int G = (int) ((t1 - t0) * 4); if (t1 - t0 >= 120 && G >= 64) {      // 0.25.2: breathing from this series needs 2 minutes or more
                double[] g = new double[G]; int k = 0;
                for (int i = 0; i < G; i++) { double tg = t0 + i * 0.25; while (k < P.t.length - 2 && P.t[k + 1] < tg) k++; double a = P.t[k], b = P.t[k + 1]; double w = b > a ? (tg - a) / (b - a) : 0; w = Math.max(0, Math.min(1, w)); g[i] = P.ms[k] * (1 - w) + P.ms[k + 1] * w - P.medianMs; }
                double mx = 0, my = 0, sxx = 0, sxy = 0; for (int i = 0; i < G; i++) { mx += i; my += g[i]; } mx /= G; my /= G; for (int i = 0; i < G; i++) { sxx += (i - mx) * (i - mx); sxy += (i - mx) * (g[i] - my); } double slope = sxx > 0 ? sxy / sxx : 0; for (int i = 0; i < G; i++) g[i] -= my + slope * (i - mx);
                double best = -1, bf = Double.NaN;
                for (double fq = 0.12; fq <= 0.401; fq += 0.005) { double re = 0, im = 0; for (int i = 0; i < G; i++) { double hw = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / (G - 1)); re += hw * g[i] * Math.cos(2 * Math.PI * fq * i * 0.25); im += hw * g[i] * Math.sin(2 * Math.PI * fq * i * 0.25); } double pw = re * re + im * im; if (pw > best) { best = pw; bf = fq; } }
                P.breathPerMin = bf * 60.0;
            }
        }
        return P;
    }
}
