package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// FILE VERSION 0.141.0 (15 Dec 2026): ONE breathing-rate estimator for night, day and live (his word 21:19 'This needs incorporating into the app').
// The 5-minute spectral method is SleepNight.breathing's (0.122.0), unchanged in every number: 4 Hz linear resample (ends held), linear de-trend, Welch 512-sample Hann
// segments at half overlap, bins 16-51 (0.125-0.398 Hz), CLEAR = peak / band median > 4 and not the first or last bin, parabolic peak. What is new:
//  - the same method on the wrist GRAVITY series (R18 f32 @45 / 49 / 53, 1 Hz per-second means): the axis with the most 0.125-0.4 Hz power is used;
//  - FUSION: the optical-interval value when its window is clear, else the gravity value when that window is clear (src 0 optical, 1 wrist).
// MEASURED (MG_breath160 on his phone, 15 Dec, 8 nights, 574 windows asleep, truth = H10 chest R-R through this method; registration mg_registration_breath163_15dec.md):
//  optical within 1 a minute of the H10 in 95.2 % of 249 windows (MAE 0.18, B2 CONFIRMED); gravity 82.8 % of 331 (MAE 0.55, B4 CONFIRMED); optical-else-gravity covers 68 % of
//  the H10-clear windows (optical alone 48 %), 84.6 % within 1, night-median bias +0.30 against +0.70 for optical alone (POST HOC, A906).
// DAY / LIVE: NOT YET MEASURED against the chest (MG_breath164 registered 21:26); callers say so on screen until it is.
// Pure Java (no Android); tested off the phone (BreathEstTest).
// 0.141.0 (DAYLIVE builder, at the coordinator's word 15 Dec): liveWindow(t, rr, n, end, windowS), a thin wrapper for the live caller (LiveBreathRolling): windowS == WIN -> localFilter +
//   opticalWindow on the beats of [end - 300, end); any other length -> null (no method for it yet). No number of the method above changed.
// 0.141.0 (EST2 builder, owner 15 Dec 'give a better build, don't rush it'): the B164 PhysioNet benchmark winners added as EXACT ports of bench/scripts/blib.py (+ the window rules
//   of run.py, the gates / fusion of summarize.py, nb167.py's f2peak / hmed); every method and number above is unchanged. NEW: opticalWindowF2 (night: the same 300-s Welch
//   pipeline, peak on P x f^2 in bins 10 .. 0.45 x HR, clear = ratio > 8 and not the first bin; nb167 ADOPTED); window4 / specF2 / arPole (Burg AR(10) at 2 Hz, poles by a
//   balanced Hessenberg QR) / countAdv (scipy Butterworth band-pass 0.10-0.50 Hz + sosfiltfilt, ported bit for bit) / fusionB; liveFusion (60 s) and dayFusion (120 s);
//   LiveSmoother; nightMedianOfHourly. Java vs Python on identical inputs: est2_report.md (BreathEst2Test pins a seeded subset to 1e-9).
final class BreathEst {
    private BreathEst() {}

    static final int WIN = 300, FS = 4, SEG = 512, HOP = 256, K_LO = 16, K_HI = 51;
    static final double CLEAR_RATIO = 4.0;
    /** 0.122.0 (SleepNight): an interval is kept when it is within this share of the median of the 11 intervals around it. */
    static final double LOCAL_SHARE = 0.20;
    /** Optical windows: at least this many intervals and no stretch longer than MAX_GAP_S without one (window edges counted). */
    static final int MIN_RR = 144;
    static final double MAX_GAP_S = 20.0;
    /** Gravity windows: at least this many seconds of the window present. */
    static final int MIN_GRAV_S = 240;
    static final int SRC_OPTICAL = 0, SRC_WRIST = 1;

    private static final double[] COS = new double[SEG], SIN = new double[SEG], HANN = new double[SEG];
    static {
        for (int k = 0; k < SEG; k++) {
            COS[k] = Math.cos(2 * Math.PI * k / SEG); SIN[k] = Math.sin(2 * Math.PI * k / SEG);
            HANN[k] = 0.5 - 0.5 * Math.cos(2 * Math.PI * k / SEG);
        }
    }

    /** One window's result. */
    static final class Est {
        long start;            // window start (unix s)
        double perMin;         // breaths a minute (parabolic peak)
        double ratio;          // peak power / median power of the band
        boolean clear;         // ratio > 4 and not an edge bin
        int src;               // SRC_OPTICAL or SRC_WRIST
        double bandPower;      // summed band power (used to pick the gravity axis)
        int peak = -1;         // 0.141.0 EST2: the peak's spectral bin (k x 4 / 512 Hz), set by opticalWindowF2 only
    }

    /** SleepNight's local-median filter: keeps {t, rr} pairs within 20 % of the median of the 11 around them (itself and 5 either side). Input in time order. */
    static List<double[]> localFilter(List<double[]> rr0) {
        List<double[]> rr = new ArrayList<>(rr0.size());
        double[] nb = new double[11];
        for (int i = 0; i < rr0.size(); i++) {
            int a = Math.max(0, i - 5), b = Math.min(rr0.size(), i + 6), k = 0;
            for (int q = a; q < b; q++) nb[k++] = rr0.get(q)[1];
            Arrays.sort(nb, 0, k);
            double md = nb[k / 2];
            if (Math.abs(rr0.get(i)[1] - md) <= LOCAL_SHARE * md) rr.add(rr0.get(i));
        }
        return rr;
    }

    /** The spectral core on a 1,200-sample 4 Hz series (de-trended here). Never null for a finite series; clear tells whether it counts. */
    static Est spectral(double[] y0, long start, int src) {
        int m = WIN * FS;
        double[] y = Arrays.copyOf(y0, m);
        double sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (int k = 0; k < m; k++) { sx += k; sy += y[k]; sxx += (double) k * k; sxy += k * y[k]; }
        double den = m * sxx - sx * sx, slope = (m * sxy - sx * sy) / den, icpt = (sy - slope * sx) / m;
        for (int k = 0; k < m; k++) y[k] -= icpt + slope * k;
        int nseg = (m - SEG) / HOP + 1;
        double[] pw = new double[K_HI - K_LO + 1];
        double[] z = new double[SEG];
        for (int g = 0; g < nseg; g++) {
            int off = g * HOP;
            double mean = 0;
            for (int k = 0; k < SEG; k++) mean += y[off + k];
            mean /= SEG;
            for (int k = 0; k < SEG; k++) z[k] = (y[off + k] - mean) * HANN[k];
            for (int bin = K_LO; bin <= K_HI; bin++) {
                double re = 0, im = 0;
                for (int k = 0; k < SEG; k++) { int ph = (bin * k) % SEG; re += z[k] * COS[ph]; im -= z[k] * SIN[ph]; }
                pw[bin - K_LO] += (re * re + im * im) / nseg;
            }
        }
        int best = 0; double tot = 0;
        for (int q = 0; q < pw.length; q++) { tot += pw[q]; if (pw[q] > pw[best]) best = q; }
        double[] srt = Arrays.copyOf(pw, pw.length); Arrays.sort(srt);
        int n = srt.length; double med = n % 2 == 1 ? srt[n / 2] : 0.5 * (srt[n / 2 - 1] + srt[n / 2]);
        Est e = new Est();
        e.start = start; e.src = src; e.bandPower = tot;
        e.ratio = med > 0 ? pw[best] / med : 0;
        e.clear = best > 0 && best < pw.length - 1 && e.ratio > CLEAR_RATIO;
        double fr = K_LO + best;
        if (best > 0 && best < pw.length - 1) {
            double pa = pw[best - 1], pb = pw[best], pc = pw[best + 1], d = pa - 2 * pb + pc;
            if (d < 0) fr += 0.5 * (pa - pc) / d;
        }
        e.perMin = fr * FS / SEG * 60.0;
        return e;
    }

    /** Linear interpolation of points (t ascending, n used) onto the window grid s + k / 4, ends held (SleepNight's rule). */
    static double[] grid(double[] t, double[] v, int lo, int hi, long s) {
        int m = WIN * FS; double[] y = new double[m];
        int p = lo;
        for (int k = 0; k < m; k++) {
            double tt = s + k / (double) FS;
            while (p + 1 < hi && t[p + 1] <= tt) p++;
            double val;
            if (tt <= t[lo]) val = v[lo];
            else if (tt >= t[hi - 1]) val = v[hi - 1];
            else { double dt = t[p + 1] - t[p]; val = dt > 0 ? v[p] + (v[p + 1] - v[p]) * (tt - t[p]) / dt : v[p]; }
            y[k] = val;
        }
        return y;
    }

    /** Optical window from FILTERED {t, rr} pairs (time order): SleepNight's count and gap rules; null when the window does not qualify. */
    static Est opticalWindow(List<double[]> rr, long s) {
        int lo = 0; while (lo < rr.size() && rr.get(lo)[0] < s) lo++;
        int hi = lo; while (hi < rr.size() && rr.get(hi)[0] < s + WIN) hi++;
        if (hi - lo < MIN_RR) return null;
        double maxGap = Math.max(rr.get(lo)[0] - s, s + WIN - rr.get(hi - 1)[0]);
        for (int q = lo + 1; q < hi; q++) maxGap = Math.max(maxGap, rr.get(q)[0] - rr.get(q - 1)[0]);
        if (maxGap > MAX_GAP_S) return null;
        double[] t = new double[hi - lo], v = new double[hi - lo];
        for (int q = lo; q < hi; q++) { t[q - lo] = rr.get(q)[0]; v[q - lo] = rr.get(q)[1]; }
        return spectral(grid(t, v, 0, t.length, s), s, SRC_OPTICAL);
    }

    /** Wrist-gravity window: ts = record seconds (ascending), g = {gx, gy, gz} per record, only records with use[i] (null = all). Sample time = second + 0.5.
     *  Picks the axis with the most band power; null with fewer than MIN_GRAV_S seconds in the window or a non-finite value. */
    static Est gravityWindow(long[] ts, float[][] g, boolean[] use, int n, long s) {
        int lo = Arrays.binarySearch(ts, 0, n, s); if (lo < 0) lo = -lo - 1;
        int hi = Arrays.binarySearch(ts, 0, n, s + WIN); if (hi < 0) hi = -hi - 1;
        int c = 0; for (int i = lo; i < hi; i++) if (use == null || use[i]) c++;
        if (c < MIN_GRAV_S) return null;
        double[] t = new double[c]; double[][] v = new double[3][c]; int k = 0;
        for (int i = lo; i < hi; i++) {
            if (use != null && !use[i]) continue;
            for (int a = 0; a < 3; a++) { float x = g[a][i]; if (Float.isNaN(x) || Float.isInfinite(x)) return null; v[a][k] = x; }
            t[k++] = ts[i] + 0.5;
        }
        Est best = null;
        for (int a = 0; a < 3; a++) {
            Est e = spectral(grid(t, v[a], 0, c, s), s, SRC_WRIST);
            if (best == null || e.bandPower > best.bandPower) best = e;
        }
        return best;
    }

    /** 0.141.0 (DAYLIVE): the LIVE estimate over the windowS seconds before end, from beats {t[i] (s), rr[i] (ms)} in time order, n used. windowS == WIN: the beats of
     *  [end - 300, end) through localFilter and opticalWindow (the night's method); any other length: null (no method for it yet). Never throws for n = 0. */
    static Est liveWindow(double[] t, double[] rr, int n, double end, int windowS) {
        if (windowS != WIN || t == null || rr == null) return null;
        long s = (long) Math.floor(end - WIN);
        List<double[]> pts = new ArrayList<>(Math.max(0, n));
        for (int i = 0; i < n && i < t.length && i < rr.length; i++) if (t[i] >= s && t[i] < s + WIN) pts.add(new double[] {t[i], rr[i]});
        return opticalWindow(localFilter(pts), s);
    }

    /** Optical when clear, else wrist when clear, else null. */
    static Est fuse(Est optical, Est wrist) {
        if (optical != null && optical.clear) return optical;
        if (wrist != null && wrist.clear) return wrist;
        return null;
    }

    /** Median of the clear values (NaN with none). */
    static double median(List<Est> es) {
        if (es == null || es.isEmpty()) return Double.NaN;
        double[] v = new double[es.size()]; for (int i = 0; i < v.length; i++) v[i] = es.get(i).perMin;
        Arrays.sort(v); int n = v.length;
        return n % 2 == 1 ? v[n / 2] : 0.5 * (v[n / 2 - 1] + v[n / 2]);
    }

    // ================================================================================================================================= 0.141.0 EST2
    // The B164 benchmark winners (PhysioNet, 15 Dec; bench/report.md). EXACT ports: each step copies blib.py (run.py / summarize.py / nb167.py where named) with the Python's
    // own order of floating-point operations wherever it is known: numpy's pairwise sums (sum, mean, std), np.interp, np.hanning, np.percentile (linear), np.median, and scipy's
    // sosfilt / sosfilt_zi / odd padding / Butterworth design are reproduced bit for bit. Three library steps are re-implemented and agree to rounding only (~1e-15 relative):
    // scipy.signal.detrend (LAPACK least squares; here the centred closed form), numpy's FFT (here a direct DFT with an octant-exact table) and numpy.linalg.eigvals (LAPACK;
    // here EISPACK balanc + hqr). Measured Java vs Python on identical inputs, synthetic, PhysioNet and his own nights: est2_report.md; BreathEst2Test pins a seeded subset.

    // ---- night f^2 (nb167.py f2peak; ADOPTED by its pre-registered rule, nb167_out.txt)
    /** Lowest bin of the f^2 search (10 = 0.078 Hz, nb167; the benchmark's wide_bins used 11 = 0.086 Hz) and nb167's bin cap 58 (floor(0.45 x 128) = 57 always comes first). */
    static final int F2_K_LO = 10, F2_K_CAP = 58;
    /** Upper edge of the search: min(F2_F_MAX Hz, F2_HR_SHARE x heart rate in Hz). */
    static final double F2_F_MAX = 0.45, F2_HR_SHARE = 0.45;
    /** CLEAR when the peak / median of the weighted band > this and the peak is not the band's first bin. */
    static final double F2_CLEAR_RATIO = 8.0;

    /** 0.141.0 EST2 (night): opticalWindow's 300-s pipeline (same selection, count and gap rules, grid, de-trend, Welch 512 Hann half overlap) with the peak picked on
     *  P(k) x f(k)^2, f = k x 4 / 512 Hz, in bins F2_K_LO .. min(F2_K_CAP, floor(min(0.45, 0.45 x HR / 60) x 128)); CLEAR = ratio > 8 and the peak not in the first bin (no
     *  high-end edge rule); parabolic peak on the weighted spectrum. This is nb167.py's f2peak. meanHrBpm = the window's heart rate (nb167 used the H10's median beat);
     *  NaN, infinite or <= 0 -> the window's own mean interval (blib night_port / wide_bins: 0.45 x 1000 / mean ms). Null when the window does not qualify (as opticalWindow)
     *  or the band is empty (heart rate under 10.5 a minute). Input: FILTERED {t, rr ms} pairs in time order, as opticalWindow. */
    static Est opticalWindowF2(List<double[]> rr, long s, double meanHrBpm) { return opticalWindowF2(rr, s, meanHrBpm, F2_K_LO); }

    /** As opticalWindowF2 with the lowest bin given (11 reproduces the benchmark's wide_bins; the app uses F2_K_LO). */
    static Est opticalWindowF2(List<double[]> rr, long s, double meanHrBpm, int kLo) {
        int lo = 0; while (lo < rr.size() && rr.get(lo)[0] < s) lo++;
        int hi = lo; while (hi < rr.size() && rr.get(hi)[0] < s + WIN) hi++;
        if (hi - lo < MIN_RR) return null;
        double maxGap = Math.max(rr.get(lo)[0] - s, s + WIN - rr.get(hi - 1)[0]);
        for (int q = lo + 1; q < hi; q++) maxGap = Math.max(maxGap, rr.get(q)[0] - rr.get(q - 1)[0]);
        if (maxGap > MAX_GAP_S) return null;
        double[] t = new double[hi - lo], v = new double[hi - lo];
        for (int q = lo; q < hi; q++) { t[q - lo] = rr.get(q)[0]; v[q - lo] = rr.get(q)[1]; }
        double fhi = meanHrBpm > 0 && !Double.isInfinite(meanHrBpm) ? Math.min(F2_F_MAX, F2_HR_SHARE * meanHrBpm / 60.0)        // nb167
                : Math.min(F2_F_MAX, F2_HR_SHARE * (1000.0 / (npSum(v, 0, v.length) / v.length)));                                 // blib wide_bins
        return f2Spectral(grid(t, v, 0, t.length, s), s, kLo, Math.min(F2_K_CAP, (int) Math.floor(fhi * 128)));
    }

    /** nb167 f2peak on opticalWindow's spectrum, bins kLo..kHi (kLo 11 = the benchmark's wide_bins, for its tables). Null when kHi < kLo. */
    static Est f2Spectral(double[] y0, long s, int kLo, int kHi) {
        if (kHi < kLo) return null;
        double[] pw = welchBins(y0, kLo, kHi);
        int nb = pw.length; double[] p = new double[nb]; double tot = 0;
        for (int q = 0; q < nb; q++) { double f = (kLo + q) * 4 / 512.0; p[q] = pw[q] * (f * f); tot += pw[q]; }
        int j = 0; for (int q = 1; q < nb; q++) if (p[q] > p[j]) j = q;
        double med = medianOf(p, nb);
        Est e = new Est();
        e.start = s; e.src = SRC_OPTICAL; e.bandPower = tot; e.peak = kLo + j;
        e.ratio = med > 0 ? p[j] / med : 0;
        double fr = kLo + j;
        if (j > 0 && j < nb - 1) { double a = p[j - 1], b = p[j], c = p[j + 1], d = a - 2 * b + c; if (d < 0) fr += 0.5 * (a - c) / d; }
        e.perMin = fr * 4 / 512 * 60;
        e.clear = f2Clear(e.ratio, j);
        return e;
    }

    /** opticalWindowF2's CLEAR rule: ratio > F2_CLEAR_RATIO and the peak not in the band's first bin (j = peak index from the band's first bin). */
    static boolean f2Clear(double ratio, int j) { return ratio > F2_CLEAR_RATIO && j > 0; }

    /** spectral()'s Welch power for bins kLo..kHi: the same de-trend, segments, window, DFT and order of operations (bins 16-51 equal spectral()'s bit for bit). */
    static double[] welchBins(double[] y0, int kLo, int kHi) {
        int m = WIN * FS;
        double[] y = Arrays.copyOf(y0, m);
        double sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (int k = 0; k < m; k++) { sx += k; sy += y[k]; sxx += (double) k * k; sxy += k * y[k]; }
        double den = m * sxx - sx * sx, slope = (m * sxy - sx * sy) / den, icpt = (sy - slope * sx) / m;
        for (int k = 0; k < m; k++) y[k] -= icpt + slope * k;
        int nseg = (m - SEG) / HOP + 1;
        double[] pw = new double[kHi - kLo + 1];
        double[] z = new double[SEG];
        for (int g = 0; g < nseg; g++) {
            int off = g * HOP;
            double mean = 0;
            for (int k = 0; k < SEG; k++) mean += y[off + k];
            mean /= SEG;
            for (int k = 0; k < SEG; k++) z[k] = (y[off + k] - mean) * HANN[k];
            for (int bin = kLo; bin <= kHi; bin++) {
                double re = 0, im = 0;
                for (int k = 0; k < SEG; k++) { int ph = (bin * k) % SEG; re += z[k] * COS[ph]; im -= z[k] * SIN[ph]; }
                pw[bin - kLo] += (re * re + im * im) / nseg;
            }
        }
        return pw;
    }

    // ---- short windows: blib tachogram4 + run.py's window rules; spec_batch2 (specF2) / ar_batch (pole) / count_batch (count-adv); summarize.py's gates and fusionB
    /** Tachogram rate: blib tachogram4's grid i / 4 s (record time). */
    static final int TACH_FS = 4;
    /** run.py: every grid point's bracketing kept beats at most this far apart, and the window end at most this far after the last kept beat (s). */
    static final double TACH_MAX_GAP_S = 6.0;
    /** run.py: at least this x W kept beats in [end - W, end]. */
    static final double TACH_MIN_BEATS_PER_S = 0.4;
    /** blib BAND (Hz): the AR-pole band and the count band-pass. */
    static final double SW_F_LO = 0.10, SW_F_HI = 0.50;
    /** spec_batch2: zero-padded FFT length; Welch segment cap (128 s at 4 Hz; 60-s and 120-s windows are one periodogram). */
    static final int SW_NFFT = 4096, SW_SEG_MAX = 512;
    /** specF2 band: 0.08 Hz <= f <= min(0.45 Hz, 0.45 x the window's mean heart rate in Hz). */
    static final double SPEC_F2_LO = 0.08, SPEC_F2_HI = 0.45, SPEC_F2_HR_SHARE = 0.45;
    /** specF2's own gate in the benchmark tables ('specF2 r>8'): ratio > 8 and not edge. fusionB does NOT use it (summarize.py). */
    static final double SPEC_F2_RATIO = 8.0;
    /** ar_batch: Burg order, rate after the 2-Hz pair means; own gate radius > 0.9 (fusionB does NOT use it). */
    static final int AR_ORDER = 10;
    static final double AR_FS = 2.0, AR_RADIUS = 0.9;
    /** count_batch: Butterworth order of the band-pass; count_adv drops extremum pairs closer than 0.1 x Q3 of the first differences; own gate CV < 0.25 with >= 2 intervals
     *  (fusionB does NOT use it). */
    static final int COUNT_BUTTER_ORDER = 2, COUNT_MIN_N = 2;
    static final double COUNT_Q3_SHARE = 0.1, COUNT_CV = 0.25;
    /** fusionB (summarize.py): FUSION_NEED estimates present (finite) and max - min <= FUSION_SPREAD a minute; value = their median. */
    static final int FUSION_NEED = 3;
    static final double FUSION_SPREAD = 2.0;
    /** Window lengths: live (report section 7c) and still daytime minutes (7b). */
    static final int LIVE_W = 60, DAY_W = 120;

    /** One short-window method's result. perMin NaN = no estimate. */
    static final class Rate {
        double perMin = Double.NaN;   // breaths a minute
        double q = Double.NaN;        // quality: specF2 peak / median ratio; AR pole radius; count CV of the breath intervals
        boolean edge;                 // specF2: peak in the band's lowest two bins
        int n;                        // count: number of breath intervals
        boolean ok;                   // the method's own benchmark gate (not used by fusionB)
    }

    /** fusionB's result. */
    static final class Fusion {
        double perMin = Double.NaN;   // the shown value: median when valid, else NaN
        double median = Double.NaN;   // median of the present estimates (FUSION_NEED or more), valid or not
        double spread = Double.NaN;   // max - min of the present estimates
        boolean valid;                // all FUSION_NEED present and spread <= FUSION_SPREAD
        Rate spec, ar, count;
    }

    /** 0.141.0 EST2: run.py's sliding window as a 4 Hz tachogram. Beats {t[i] (s), rr[i] (ms)} in time order, n used; rr / 1000 = the interval in seconds, as blib. Returns
     *  the 4 x windowS samples on the grid i / 4 s, i in [rint(4 end) - 4 windowS, rint(4 end)), or null when run.py would not use the window. Steps: blib
     *  local_median_filter as if over ALL n beats given (decided only for the beats the window reads, so the cost does not grow with n; beats after end may be given; they are then used exactly as the benchmark used the whole record: in the 11-beat filter and
     *  in the gap of the segment that crosses end); null when no kept beat is at or before end, the last one is more than 6 s before end, a grid point's bracketing kept beats
     *  are more than 6 s apart, or fewer than 0.4 x windowS kept beats lie in [end - windowS, end]; values = np.interp of the kept beats, held at the last kept beat at or
     *  before end. Two rules differ from blib's literal code, both outside every benchmark window: a grid point before the first kept beat -> null (blib: gap = that beat's
     *  time from the record start); a grid point after the last kept beat GIVEN -> gap = end - that beat (<= 6 s by the rule above; blib: 99, i.e. the benchmark also needed the
     *  next beat, which a live caller cannot have). */
    static double[] window4(double[] t, double[] rr, int n, double end, int windowS) { return window4(t, rr, 1000.0, n, end, windowS); }

    /** window4 with the intervals already in seconds (the benchmark's diff(beat times)). */
    static double[] window4s(double[] t, double[] v, int n, double end, int windowS) { return window4(t, v, 1.0, n, end, windowS); }

    /** window4's core: interval i = v[i] / div seconds (x / 1.0 is exact), divided only for the beats the window reads. */
    private static double[] window4(double[] t, double[] v, double div, int n, double end, int windowS) {
        if (t == null || v == null) return null;
        n = Math.max(0, Math.min(n, Math.min(t.length, v.length)));
        if (windowS <= 0 || n < 2 || Double.isNaN(end) || Double.isInfinite(end)) return null;
        long i1 = (long) Math.rint(end * TACH_FS), i0 = i1 - (long) windowS * TACH_FS;     // Python round(): half to even
        // The filter decision of beat i reads only v[i - 5 .. i + 5], and the rules below read only the kept beats in [lo, hi] plus the nearest kept beat on either side, so
        // the decisions are made for those beats alone: the same kept set there as blib's filter over the whole series, at a cost set by the window, not by n.
        double lo = Math.min(i0 * (1.0 / TACH_FS), end - windowS), hi = Math.max((i1 - 1) * (1.0 / TACH_FS), end);
        double[] nb = new double[11];
        int a = lower(t, n, lo), b = upper(t, n, hi);
        while (a > 0) { a--; if (kept(v, div, n, a, nb)) break; }
        while (b < n) { b++; if (kept(v, div, n, b - 1, nb)) break; }
        double[] tk = new double[b - a], vk = new double[b - a];
        int m = 0;
        for (int i = a; i < b; i++) if (kept(v, div, n, i, nb)) { tk[m] = t[i]; vk[m] = v[i] / div; m++; }
        if (m < 2) return null;
        int j = upper(tk, m, end) - 1;
        if (j < 0 || end - tk[j] > TACH_MAX_GAP_S) return null;
        int nk = j - lower(tk, m, end - windowS) + 1;
        if (nk < TACH_MIN_BEATS_PER_S * windowS) return null;
        double[] y = new double[(int) (i1 - i0)];
        for (long i = i0; i < i1; i++) {
            double g = i * (1.0 / TACH_FS), gap;
            if (g < tk[0]) gap = Double.POSITIVE_INFINITY;
            else if (g > tk[m - 1]) gap = end - tk[m - 1];
            else { int q = lower(tk, m, g); if (q < 1) q = 1; gap = tk[q] - tk[q - 1]; }
            if (!(gap <= TACH_MAX_GAP_S)) return null;
            y[(int) (i - i0)] = g > tk[j] ? vk[j] : interpNp(g, tk, vk, m);
        }
        return y;
    }

    /** blib local_median_filter's decision for beat i of v[0..n): within 20 % of the median of the up-to-11 around it (k // 2 of the sorted, edges shrink). */
    private static boolean kept(double[] v, double div, int n, int i, double[] nb) {
        int a = Math.max(0, i - 5), b = Math.min(n, i + 6), k = 0;
        for (int q = a; q < b; q++) nb[k++] = v[q] / div;
        Arrays.sort(nb, 0, k);
        double md = nb[k / 2];
        return Math.abs(v[i] / div - md) <= LOCAL_SHARE * md;
    }

    /** spec_batch2's specF2 on one window (4 Hz, seconds): linear de-trend; Welch with min(N, 512)-sample np.hanning segments at half overlap (one periodogram for N <= 512),
     *  each minus its mean; |FFT 4096|^2 summed; bins with 0.08 <= f <= 0.45 Hz weighted by f^2; the search keeps bins f <= min(0.45, 0.45 / mean interval); peak = first
     *  maximum; ratio = peak / median of the kept bins; edge = peak in the lowest two bins; parabolic offset only when the peak is inside the kept bins and the curvature is
     *  negative. blib quirk kept on purpose: the reported bin is the peak clipped to [1, band bins - 2] (a peak in bin 0 reads bin 1, flagged edge; a peak in the band's top
     *  bin reads one bin lower). */
    static Rate specF2(double[] y) {
        Rate r = new Rate();
        int N = y == null ? 0 : y.length;
        if (N < 2) return r;
        double[] x = detrend(y);
        int L = Math.min(N, SW_SEG_MAX), step = L / 2, nseg = (N - L) / step + 1;
        double[] h = hanningNp(L), z = new double[L], P = new double[SF2_NB];
        for (int g = 0; g < nseg; g++) {
            int off = g * step;
            double mean = npSum(x, off, L) / L;
            for (int q = 0; q < L; q++) z[q] = (x[off + q] - mean) * h[q];
            for (int b = 0; b < SF2_NB; b++) {
                int k = SF2_K0 + b, ph = 0;
                double re = 0, im = 0;
                for (int q = 0; q < L; q++) { re += z[q] * C4096[ph]; im -= z[q] * S4096[ph]; ph = (ph + k) & (SW_NFFT - 1); }
                double a = StrictMath.hypot(re, im);
                P[b] += a * a;
            }
        }
        double hr = 1.0 / (npSum(y, 0, N) / N), cap = Math.min(SPEC_F2_HI, SPEC_F2_HR_SHARE * hr);
        double[] pb = new double[SF2_NB];
        int last = -1;
        for (int b = 0; b < SF2_NB; b++) { double f = (SF2_K0 + b) * SF2_DF; pb[b] = P[b] * (f * f); if (f <= cap) last = b; }
        if (last < 0) return r;                                                     // no bin under the heart-rate cap (Python would raise)
        int k = 0; for (int b = 1; b <= last; b++) if (pb[b] > pb[k]) k = b;
        r.q = pb[k] / medianOf(pb, last + 1);
        r.edge = k <= 1;
        int kk = Math.max(1, Math.min(k, SF2_NB - 2));
        double pa = pb[kk - 1], pm = pb[kk], pc = pb[kk + 1], d = pa - 2 * pm + pc;
        double off = k >= 1 && k <= last - 1 && d < 0 ? 0.5 * (pa - pc) / d : 0;
        r.perMin = (SF2_K0 * SF2_DF + (kk + off) * SF2_DF) * 60;
        r.ok = specOk(r.q, r.edge);
        return r;
    }

    /** ar_batch's max-radius pole on one window (4 Hz, seconds): linear de-trend; pair means -> 2 Hz; divided by (population SD + 1e-12); Burg AR(10) (blib burg_batch);
     *  poles = roots of z^10 + a1 z^9 + ... + a10 (companion matrix, EISPACK balanc + hqr); among poles with 0.10 <= angle x 2 / (2 pi) <= 0.50 Hz the largest radius (first
     *  maximum) gives rate = 60 f, q = radius; none -> NaN. ok = radius > 0.9. The eigenvalue routine failing to converge (30 x 10 QR sweeps) -> NaN. */
    static Rate arPole(double[] y) {
        Rate r = new Rate();
        int N = y == null ? 0 : y.length, N2 = N / 2, p = AR_ORDER;
        if (N2 <= p) return r;
        double[] x = detrend(y), w = new double[N2], dv = new double[N2];
        for (int i = 0; i < N2; i++) w[i] = (x[2 * i] + x[2 * i + 1]) / 2;
        double mu = npSum(w, 0, N2) / N2;
        for (int i = 0; i < N2; i++) { double d = w[i] - mu; dv[i] = d * d; }
        double sd = Math.sqrt(npSum(dv, 0, N2) / N2) + 1e-12;
        for (int i = 0; i < N2; i++) w[i] = w[i] / sd;
        double[][] rt = polyRoots(burg(w, p));
        if (rt == null) return r;
        double[] wr = rt[0], wi = rt[1];
        double best = -1, bestF = Double.NaN;
        for (int i = 0; i < p; i++) {
            double fz = StrictMath.atan2(wi[i], wr[i]) * AR_FS / (2 * Math.PI), rad = StrictMath.hypot(wr[i], wi[i]);
            double rm = fz >= SW_F_LO && fz <= SW_F_HI ? rad : -1;
            if (rm > best) { best = rm; bestF = fz; }
        }
        if (best > 0) { r.perMin = bestF * 60; r.q = best; r.ok = arOk(best); }
        return r;
    }

    /** count_batch on one window (4 Hz, seconds): linear de-trend; scipy sosfiltfilt with the Butterworth band-pass (order 2, 0.10-0.50 Hz, odd padding of 15 samples,
     *  sosfilt_zi initial states); then blib count_adv_1d: extrema where the sign of the first difference changes (a zero difference counts as rising); fewer than 4 -> none;
     *  thr = 0.1 x np.percentile(|differences between extremum values|, 75) of the first list; while more than 3 remain, drop the adjacent pair with the smallest difference
     *  if it is below thr; maxima = extrema above both neighbours (the ends above their one); fewer than 3 maxima -> none; rate = 60 / mean interval, q = SD / mean (both
     *  population), n = intervals. ok = q < 0.25 and n >= 2. */
    static Rate countAdv(double[] y) {
        Rate r = new Rate();
        if (y == null || y.length < 2) return r;
        double[] x = sosfiltfilt(BP_SOS, detrend(y));
        if (x == null) return r;
        int N = x.length, ne = 0, sPrev = 0;
        int[] e = new int[N];
        for (int i = 0; i + 1 < N; i++) {
            int s = x[i + 1] - x[i] < 0 ? -1 : 1;                          // np.sign with 0 -> 1
            if (i > 0 && s != sPrev) e[ne++] = i;
            sPrev = s;
        }
        if (ne < 4) return r;
        double[] val = new double[ne], dif = new double[ne - 1];
        for (int i = 0; i < ne; i++) val[i] = x[e[i]];
        for (int i = 0; i + 1 < ne; i++) dif[i] = Math.abs(val[i + 1] - val[i]);
        double thr = COUNT_Q3_SHARE * percentile75(dif);
        int len = ne;
        while (len > 3) {
            int j = 0; double dmin = Math.abs(val[1] - val[0]);
            for (int i = 1; i + 1 < len; i++) { double d = Math.abs(val[i + 1] - val[i]); if (d < dmin) { dmin = d; j = i; } }
            if (dmin >= thr) break;
            System.arraycopy(e, j + 2, e, j, len - j - 2);
            System.arraycopy(val, j + 2, val, j, len - j - 2);
            len -= 2;
        }
        if (len < 3) return r;
        double[] pk = new double[len];
        int np = 0;
        for (int i = 0; i < len; i++) {
            boolean mx = i == 0 ? val[0] > val[1] : i == len - 1 ? val[len - 1] > val[len - 2] : val[i] > val[i - 1] && val[i] > val[i + 1];
            if (mx) pk[np++] = e[i] / (double) TACH_FS;
        }
        if (np < 3) { r.n = Math.max(np - 1, 0); return r; }
        int nd = np - 1;
        double[] d = new double[nd], dv = new double[nd];
        for (int i = 0; i < nd; i++) d[i] = pk[i + 1] - pk[i];
        double mean = npSum(d, 0, nd) / nd;
        for (int i = 0; i < nd; i++) { double q = d[i] - mean; dv[i] = q * q; }
        r.perMin = 60.0 / mean;
        r.n = nd;
        r.q = Math.sqrt(npSum(dv, 0, nd) / nd) / mean;
        r.ok = countOk(r.q, r.n);
        return r;
    }

    /** The methods' own benchmark gates (summarize.py 'specF2 r>8', 'AR10 pole rad>0.9', 'count-adv cv<0.25'); fusionB uses none of them. */
    static boolean specOk(double ratio, boolean edge) { return !edge && ratio > SPEC_F2_RATIO; }
    static boolean arOk(double radius) { return radius > AR_RADIUS; }
    static boolean countOk(double cv, int n) { return cv < COUNT_CV && n >= COUNT_MIN_N; }

    /** summarize.py's fusionB on one window: median(specF2, AR pole, count) of the raw estimates (the methods' own gates are NOT applied), valid when FUSION_NEED are present
     *  and max - min <= FUSION_SPREAD. Null for a null window. */
    static Fusion fusionB(double[] y) {
        if (y == null) return null;
        return fuse3(specF2(y), arPole(y), countAdv(y));
    }

    /** fusionB's rule on three results (any may be null). */
    static Fusion fuse3(Rate s, Rate a, Rate c) {
        Fusion f = new Fusion();
        f.spec = s; f.ar = a; f.count = c;
        double[] v = new double[3]; int k = 0;
        for (Rate r : new Rate[] {s, a, c}) if (r != null && !Double.isNaN(r.perMin) && !Double.isInfinite(r.perMin)) v[k++] = r.perMin;
        if (k == 0 || k < FUSION_NEED) return f;
        Arrays.sort(v, 0, k);
        f.spread = v[k - 1] - v[0];
        f.median = medianOf(v, k);
        f.valid = f.spread <= FUSION_SPREAD;
        if (f.valid) f.perMin = f.median;
        return f;
    }

    /** fusionB over the windowS seconds before end (window4's rules); null when the window does not qualify. */
    static Fusion fusionWindow(double[] t, double[] rr, int n, double end, int windowS) {
        return fusionB(window4(t, rr, n, end, windowS));
    }

    /** LIVE (report 7c): fusionB on the trailing 60 s; call every 5-10 s, show through a LiveSmoother. */
    static Fusion liveFusion(double[] t, double[] rr, int n, double end) { return fusionWindow(t, rr, n, end, LIVE_W); }

    /** STILL DAYTIME MINUTES (report 7b): fusionB on 120 s (two consecutive still minutes); shown only when valid. */
    static Fusion dayFusion(double[] t, double[] rr, int n, double end) { return fusionWindow(t, rr, n, end, DAY_W); }

    /** Live display (summarize.py T4 'median last 30 s'): the median of the valid values among the latest SMOOTH_N, counting only values younger than SMOOTH_HOLD_S;
     *  none -> NaN ("--"). At the benchmark's 10-s cadence this is exactly pandas rolling(3, min_periods=1).median() of the per-window values (invalid = NaN): a value is held
     *  for 20 s and gone at 30 s. Not thread-safe; times in seconds, non-decreasing (reset() after a clock jump or a new session). */
    static final class LiveSmoother {
        static final int SMOOTH_N = 3;
        static final double SMOOTH_HOLD_S = 30.0;
        private final double[] ts = new double[SMOOTH_N], vs = new double[SMOOTH_N];
        private int n;

        /** One estimate at timeS (s): pass the Fusion (null / invalid = no value). Returns the value to show, NaN = none. */
        double push(double timeS, Fusion f) { return push(timeS, f != null && f.valid ? f.perMin : Double.NaN); }

        /** One estimate at timeS (s); NaN or infinite = no value. Returns the value to show, NaN = none. */
        double push(double timeS, double value) {
            if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                if (n == SMOOTH_N) { System.arraycopy(ts, 1, ts, 0, SMOOTH_N - 1); System.arraycopy(vs, 1, vs, 0, SMOOTH_N - 1); n--; }
                ts[n] = timeS; vs[n] = value; n++;
            }
            double[] v = new double[SMOOTH_N]; int k = 0;
            for (int i = 0; i < n; i++) if (timeS - ts[i] < SMOOTH_HOLD_S) v[k++] = vs[i];
            if (k == 0) return Double.NaN;
            Arrays.sort(v, 0, k);
            return medianOf(v, k);
        }

        void reset() { n = 0; }
    }

    /** At least this many clear windows for a night value (nb167 hmed). */
    static final int NIGHT_MIN_WINDOWS = 3;

    /** 0.141.0 EST2: the night value = median of the per-hour medians of the CLEAR windows (nulls and not-clear entries skipped), NaN under NIGHT_MIN_WINDOWS clear windows.
     *  Hour = floor(start / 3600): wall-clock hours, nb167.py's hmed key (int(W // 3600)); in the UK every clock hour, GMT or BST, starts on such a boundary. */
    static double nightMedianOfHourly(List<Est> ests) { return nightMedianOfHourly(ests, 0L); }

    /** As nightMedianOfHourly(ests) with hour = floor((start - hourOrigin) / 3600); hourOrigin 0 is nb167's (and the app's) rule, a bedtime gives hours since bed (the
     *  benchmark's synthetic t9b used seconds from the record start). */
    static double nightMedianOfHourly(List<Est> ests, long hourOrigin) {
        if (ests == null) return Double.NaN;
        java.util.TreeMap<Long, List<Double>> hours = new java.util.TreeMap<>();
        int c = 0;
        for (Est e : ests) {
            if (e == null || !e.clear) continue;
            Long h = Math.floorDiv(e.start - hourOrigin, 3600L);
            List<Double> l = hours.get(h);
            if (l == null) { l = new ArrayList<>(); hours.put(h, l); }
            l.add(e.perMin); c++;
        }
        if (c < NIGHT_MIN_WINDOWS) return Double.NaN;
        double[] hm = new double[hours.size()]; int k = 0;
        for (List<Double> l : hours.values()) {
            double[] v = new double[l.size()];
            for (int i = 0; i < v.length; i++) v[i] = l.get(i);
            Arrays.sort(v);
            hm[k++] = medianOf(v, v.length);
        }
        Arrays.sort(hm);
        return medianOf(hm, hm.length);
    }

    // ---- exact helpers (numpy / scipy semantics)
    /** specF2's band in FFT bins (k / 1024 Hz): first bin and count (82 and 379 for 0.08-0.45 Hz). */
    static final int SF2_K0, SF2_NB;
    static final double SF2_DF;
    private static final double[] C4096 = new double[SW_NFFT], S4096 = new double[SW_NFFT];
    static {
        double val = 1.0 / (SW_NFFT * (1.0 / TACH_FS));                    // np.fft.rfftfreq(4096, 1 / 4): k x val, val = 1 / 1024 exactly
        int k0 = -1, k1 = -1;
        for (int k = 0; k <= SW_NFFT / 2; k++) { double f = k * val; if (f >= SPEC_F2_LO && f <= SPEC_F2_HI) { if (k0 < 0) k0 = k; k1 = k; } }
        SF2_K0 = k0; SF2_NB = k1 - k0 + 1; SF2_DF = val;
        int N = SW_NFFT, e8 = N / 8;                                         // twiddles from the first octant by symmetry: every entry within 1 ulp of cos / sin(2 pi q / N)
        for (int q = 0; q <= e8; q++) {
            double c, s;
            if (q == e8) { c = Math.sqrt(0.5); s = c; } else { double a = 2 * Math.PI * q / N; c = StrictMath.cos(a); s = StrictMath.sin(a); }
            int[] at = {q, N / 4 - q, N / 4 + q, N / 2 - q, N / 2 + q, 3 * N / 4 - q, 3 * N / 4 + q, N - q};
            double[] cv = {c, s, -s, -c, -c, -s, s, c}, sv = {s, c, c, s, -s, -c, -c, -s};
            for (int i = 0; i < 8; i++) { if (at[i] == N) continue; if (q == 0 && i == 7) continue; C4096[at[i]] = cv[i]; S4096[at[i]] = sv[i]; }
        }
    }
    /** scipy.signal.butter(2, [0.10, 0.50], btype='band', fs=4.0, output='sos'), computed by the port below. */
    static final double[][] BP_SOS = butterBandpassSos(COUNT_BUTTER_ORDER, SW_F_LO, SW_F_HI, TACH_FS);

    /** numpy's pairwise summation (np.add.reduce of a contiguous float64 run): sums, means and SDs equal numpy's bit for bit. */
    static double npSum(double[] a, int off, int n) {
        if (n < 8) { double r = 0; for (int i = 0; i < n; i++) r += a[off + i]; return r; }
        if (n <= 128) {
            double r0 = a[off], r1 = a[off + 1], r2 = a[off + 2], r3 = a[off + 3], r4 = a[off + 4], r5 = a[off + 5], r6 = a[off + 6], r7 = a[off + 7];
            int i = 8;
            for (; i < n - (n % 8); i += 8) {
                r0 += a[off + i]; r1 += a[off + i + 1]; r2 += a[off + i + 2]; r3 += a[off + i + 3];
                r4 += a[off + i + 4]; r5 += a[off + i + 5]; r6 += a[off + i + 6]; r7 += a[off + i + 7];
            }
            double res = ((r0 + r1) + (r2 + r3)) + ((r4 + r5) + (r6 + r7));
            for (; i < n; i++) res += a[off + i];
            return res;
        }
        int n2 = n / 2; n2 -= n2 % 8;
        return npSum(a, off, n2) + npSum(a, off + n2, n - n2);
    }

    /** np.median of a[0..n) (a is sorted here if not already): the middle value, or the mean of the middle two. */
    static double medianOf(double[] a, int n) {
        double[] s = Arrays.copyOf(a, n);
        Arrays.sort(s);
        return n % 2 == 1 ? s[n / 2] : (s[n / 2 - 1] + s[n / 2]) / 2;
    }

    /** np.percentile(d, 75), method 'linear', exactly (numpy's virtual index (n - 1) x 0.75 and its two-sided _lerp). */
    static double percentile75(double[] d) {
        double[] s = d.clone();
        Arrays.sort(s);
        int n = s.length;
        double vi = (n - 1) * 0.75;
        if (vi >= n - 1) return s[n - 1];
        int lo = (int) Math.floor(vi);
        double g = vi - lo, a = s[lo], b = s[lo + 1], df = b - a;
        return g >= 0.5 ? b - df * (1 - g) : a + df * g;
    }

    /** np.hanning(M): 0.5 + 0.5 cos(pi n / (M - 1)), n = 1 - M, 3 - M, ..., M - 1. */
    static double[] hanningNp(int M) {
        double[] w = new double[M];
        if (M == 1) { w[0] = 1; return w; }
        for (int k = 0; k < M; k++) { double nn = 1 - M + 2 * k; w[k] = 0.5 + 0.5 * StrictMath.cos(Math.PI * nn / (M - 1.0)); }
        return w;
    }

    /** Linear de-trend. scipy.signal.detrend fits the line by LAPACK least squares; this is the centred closed form of the same line (results agree to rounding). */
    static double[] detrend(double[] y) {
        int n = y.length;
        double kb = (n - 1) / 2.0, ym = npSum(y, 0, n) / n, sxx = 0, sxy = 0;
        for (int k = 0; k < n; k++) { double d = k - kb; sxx += d * d; sxy += d * (y[k] - ym); }
        double sl = sxx > 0 ? sxy / sxx : 0;
        double[] x = new double[n];
        for (int k = 0; k < n; k++) x[k] = (y[k] - ym) - sl * (k - kb);
        return x;
    }

    /** np.interp(x, xp[0..n), fp) for one point, numpy's arithmetic: ends held; slope x (x - xp[j]) + fp[j]. */
    static double interpNp(double x, double[] xp, double[] fp, int n) {
        if (x < xp[0]) return fp[0];
        if (x > xp[n - 1]) return fp[n - 1];
        int j = upper(xp, n, x) - 1;
        if (j == n - 1 || xp[j] == x) return fp[j];
        double slope = (fp[j + 1] - fp[j]) / (xp[j + 1] - xp[j]), r = slope * (x - xp[j]) + fp[j];
        if (Double.isNaN(r)) { r = slope * (x - xp[j + 1]) + fp[j + 1]; if (Double.isNaN(r) && fp[j] == fp[j + 1]) r = fp[j]; }
        return r;
    }

    /** First index in a[0..n) with a[i] >= x (np.searchsorted side='left'). */
    static int lower(double[] a, int n, double x) { int lo = 0, hi = n; while (lo < hi) { int m = (lo + hi) >>> 1; if (a[m] < x) lo = m + 1; else hi = m; } return lo; }

    /** First index in a[0..n) with a[i] > x (np.searchsorted side='right'). */
    static int upper(double[] a, int n, double x) { int lo = 0, hi = n; while (lo < hi) { int m = (lo + hi) >>> 1; if (a[m] <= x) lo = m + 1; else hi = m; } return lo; }

    /** blib burg_batch for one series: a[0] = 1, a[1..p]. */
    static double[] burg(double[] x, int p) {
        int N = x.length;
        double[] f = x.clone(), b = x.clone(), a = new double[p + 1], t1 = new double[N], t2 = new double[N], t3 = new double[N], fn = new double[N], bn = new double[N];
        a[0] = 1;
        for (int m = 1; m <= p; m++) {
            int len = N - m;
            for (int i = 0; i < len; i++) { double ff = f[m + i], bb = b[m - 1 + i]; t1[i] = ff * bb; t2[i] = ff * ff; t3[i] = bb * bb; }
            double k = -2 * npSum(t1, 0, len) / (npSum(t2, 0, len) + npSum(t3, 0, len) + 1e-30);
            double[] an = a.clone();
            for (int i = 1; i <= m; i++) an[i] = a[i] + k * a[m - i];
            a = an;
            for (int i = 0; i < len; i++) { double ff = f[m + i], bb = b[m - 1 + i]; fn[i] = ff + k * bb; bn[i] = bb + k * ff; }
            System.arraycopy(fn, 0, f, m, len);
            System.arraycopy(bn, 0, b, m, len);
        }
        return a;
    }

    /** Roots of z^p + c[1] z^(p-1) + ... + c[p] (c[0] = 1): companion-matrix eigenvalues, {re[], im[]}; null when the QR iteration does not converge. */
    static double[][] polyRoots(double[] c) {
        int p = c.length - 1;
        double[][] m = new double[p][p];
        for (int j = 0; j < p; j++) m[0][j] = -c[j + 1];
        for (int i = 1; i < p; i++) m[i][i - 1] = 1;
        double[] wr = new double[p], wi = new double[p];
        balance(m, p);
        return hqr(m, p, wr, wi) ? new double[][] {wr, wi} : null;
    }

    /** EISPACK balanc (scaling part, radix 2; exact powers of two): D^-1 A D with rows and columns of similar size, which keeps the companion matrix's eigenvalues accurate. */
    static void balance(double[][] a, int n) {
        final double radix = 2, b2 = radix * radix;
        boolean noconv = true;
        while (noconv) {
            noconv = false;
            for (int i = 0; i < n; i++) {
                double c = 0, r = 0;
                for (int j = 0; j < n; j++) if (j != i) { c += Math.abs(a[j][i]); r += Math.abs(a[i][j]); }
                if (c == 0 || r == 0) continue;
                double g = r / radix, f = 1, s = c + r;
                while (c < g) { f *= radix; c *= b2; }
                g = r * radix;
                while (c >= g) { f /= radix; c /= b2; }
                if ((c + r) / f < 0.95 * s) {
                    g = 1 / f; noconv = true;
                    for (int j = 0; j < n; j++) a[i][j] *= g;
                    for (int j = 0; j < n; j++) a[j][i] *= f;
                }
            }
        }
    }

    /** EISPACK hqr (Martin, Peters & Wilkinson; public domain): all eigenvalues of the real upper Hessenberg matrix h (n x n, overwritten) by the double-shift QR method, with
     *  EISPACK's deflation tests and exceptional shifts at iterations 10 and 20. Complex pairs come out as (re, +im), (re, -im). false = no convergence within 30 n iterations. */
    static boolean hqr(double[][] h, int n, double[] wr, double[] wi) {
        double norm = 0, t = 0;
        for (int i = 0; i < n; i++) for (int j = Math.max(i - 1, 0); j < n; j++) norm += Math.abs(h[i][j]);
        int en = n - 1, itn = 30 * n;
        while (en >= 0) {
            int its = 0, na = en - 1, enm2 = na - 1;
            while (true) {
                int l;
                for (l = en; l > 0; l--) {                                   // a single small sub-diagonal element
                    double s = Math.abs(h[l - 1][l - 1]) + Math.abs(h[l][l]);
                    if (s == 0) s = norm;
                    if (s + Math.abs(h[l][l - 1]) == s) break;
                }
                double x = h[en][en];
                if (l == en) { wr[en] = x + t; wi[en] = 0; en = na; break; }                    // one root
                double y = h[na][na], w = h[en][na] * h[na][en];
                if (l == na) {                                                                     // two roots
                    double p = (y - x) / 2, q = p * p + w, zz = Math.sqrt(Math.abs(q));
                    x += t;
                    if (q >= 0) { zz = p + Math.copySign(zz, p); wr[na] = x + zz; wr[en] = zz != 0 ? x - w / zz : wr[na]; wi[na] = 0; wi[en] = 0; }
                    else { wr[na] = x + p; wr[en] = x + p; wi[na] = zz; wi[en] = -zz; }
                    en = enm2; break;
                }
                if (itn == 0) return false;
                if (its == 10 || its == 20) {                                                      // exceptional shift
                    t += x;
                    for (int i = 0; i <= en; i++) h[i][i] -= x;
                    double s = Math.abs(h[en][na]) + Math.abs(h[na][enm2]);
                    x = 0.75 * s; y = x; w = -0.4375 * s * s;
                }
                its++; itn--;
                int m;
                double p = 0, q = 0, r = 0, zz;
                for (m = enm2; ; m--) {                                                            // two consecutive small sub-diagonal elements
                    zz = h[m][m]; r = x - zz; double s = y - zz;
                    p = (r * s - w) / h[m + 1][m] + h[m][m + 1];
                    q = h[m + 1][m + 1] - zz - r - s;
                    r = h[m + 2][m + 1];
                    s = Math.abs(p) + Math.abs(q) + Math.abs(r);
                    p /= s; q /= s; r /= s;
                    if (m == l) break;
                    double tst1 = Math.abs(p) * (Math.abs(h[m - 1][m - 1]) + Math.abs(zz) + Math.abs(h[m + 1][m + 1]));
                    if (tst1 + Math.abs(h[m][m - 1]) * (Math.abs(q) + Math.abs(r)) == tst1) break;
                }
                for (int i = m + 2; i <= en; i++) { h[i][i - 2] = 0; if (i != m + 2) h[i][i - 3] = 0; }
                for (int k = m; k <= na; k++) {                                                    // double QR step, rows l..en, columns m..en
                    boolean notlas = k != na;
                    if (k != m) {
                        p = h[k][k - 1]; q = h[k + 1][k - 1]; r = notlas ? h[k + 2][k - 1] : 0;
                        x = Math.abs(p) + Math.abs(q) + Math.abs(r);
                        if (x == 0) continue;
                        p /= x; q /= x; r /= x;
                    }
                    double s = Math.copySign(Math.sqrt(p * p + q * q + r * r), p);
                    if (k != m) h[k][k - 1] = -s * x;
                    else if (l != m) h[k][k - 1] = -h[k][k - 1];
                    p += s; x = p / s; y = q / s; zz = r / s; q /= p; r /= p;
                    int jm = Math.min(en, k + 3);
                    if (!notlas) {
                        for (int j = k; j <= en; j++) { p = h[k][j] + q * h[k + 1][j]; h[k][j] -= p * x; h[k + 1][j] -= p * y; }
                        for (int i = l; i <= jm; i++) { p = x * h[i][k] + y * h[i][k + 1]; h[i][k] -= p; h[i][k + 1] -= p * q; }
                    } else {
                        for (int j = k; j <= en; j++) { p = h[k][j] + q * h[k + 1][j] + r * h[k + 2][j]; h[k][j] -= p * x; h[k + 1][j] -= p * y; h[k + 2][j] -= p * zz; }
                        for (int i = l; i <= jm; i++) { p = x * h[i][k] + y * h[i][k + 1] + zz * h[i][k + 2]; h[i][k] -= p; h[i][k + 1] -= p * q; h[i][k + 2] -= p * r; }
                    }
                }
            }
        }
        return true;
    }

    /** scipy.signal.sosfiltfilt(sos, x) with scipy's defaults: odd extension of 3 x (2 x sections + 1 - min(#b2 == 0, #a2 == 0)) samples each side, sosfilt_zi initial
     *  states scaled by the first sample of each pass, forward then backward. Null when x is not longer than the padding (scipy raises). */
    static double[] sosfiltfilt(double[][] sos, double[] x) {
        int ns = sos.length, N = x.length, zb = 0, za = 0;
        for (double[] s : sos) { if (s[2] == 0) zb++; if (s[5] == 0) za++; }
        int edge = 3 * (2 * ns + 1 - Math.min(zb, za));
        if (N <= edge) return null;
        double[] ext = new double[N + 2 * edge];
        for (int i = 0; i < edge; i++) ext[i] = 2 * x[0] - x[edge - i];
        System.arraycopy(x, 0, ext, edge, N);
        for (int i = 0; i < edge; i++) ext[edge + N + i] = 2 * x[N - 1] - x[N - 2 - i];
        double[][] zi = sosfiltZi(sos);
        double[] y = sosfilt(sos, ext, zi, ext[0]);
        reverse(y);
        y = sosfilt(sos, y, zi, y[0]);
        reverse(y);
        return Arrays.copyOfRange(y, edge, edge + N);
    }

    /** scipy.signal.sosfilt_zi (scipy 1.18's lfilter_zi: y_inf = sum(b) / sum(a); zi = reversed cumulative sum of b - y_inf a, minus its first element). */
    static double[][] sosfiltZi(double[][] sos) {
        double scale = 1.0;
        double[][] zi = new double[sos.length][2];
        for (int s = 0; s < sos.length; s++) {
            double[] b = {sos[s][0], sos[s][1], sos[s][2]}, a = {sos[s][3], sos[s][4], sos[s][5]};
            double sb0 = (b[0] + b[1]) + b[2], sa0 = (a[0] + a[1]) + a[2];
            if (a[0] != 1) { double a0 = a[0]; for (int i = 0; i < 3; i++) { b[i] = b[i] / a0; a[i] = a[i] / a0; } }
            double yi = ((b[0] + b[1]) + b[2]) / ((a[0] + a[1]) + a[2]);
            double d1 = b[1] - yi * a[1], d2 = b[2] - yi * a[2];
            zi[s][0] = scale * (d2 + d1);
            zi[s][1] = scale * d2;
            scale *= sb0 / sa0;
        }
        return zi;
    }

    /** scipy.signal.sosfilt (direct form II transposed per section, scipy's order of operations) from initial states zi x x0. */
    static double[] sosfilt(double[][] sos, double[] x, double[][] zi, double x0) {
        int ns = sos.length;
        double[][] z = new double[ns][2];
        for (int s = 0; s < ns; s++) { z[s][0] = zi[s][0] * x0; z[s][1] = zi[s][1] * x0; }
        double[] y = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double xc = x[i];
            for (int s = 0; s < ns; s++) {
                double[] c = sos[s];
                double xn = c[0] * xc + z[s][0];
                z[s][0] = c[1] * xc - c[4] * xn + z[s][1];
                z[s][1] = c[2] * xc - c[5] * xn;
                xc = xn;
            }
            y[i] = xc;
        }
        return y;
    }

    private static void reverse(double[] y) { for (int i = 0, j = y.length - 1; i < j; i++, j--) { double q = y[i]; y[i] = y[j]; y[j] = q; } }

    /** scipy.signal.butter(order, [lo, hi], btype='band', fs=fs, output='sos'), ported step for step: Wn = f / (fs / 2); pre-warp 4 tan(pi Wn / 2); buttap poles
     *  -exp(i pi m / 2N); lp2bp_zpk (p bw / 2 +- csqrt((p bw / 2)^2 - wo^2), glibc csqrt); bilinear_zpk at fs 2 (numpy's complex division; N zeros at +1 and N at -1);
     *  zpk2sos 'nearest': from the last section back, the pole nearest the unit circle with its conjugate and the two zeros nearest it; the gain multiplies section 0's
     *  numerator. For (2, 0.10, 0.50, 4) it equals scipy 1.18's array bit for bit (BreathEst2Test). */
    static double[][] butterBandpassSos(int order, double lo, double hi, double fs) {
        int N = order;
        double w0 = lo / (fs / 2), w1 = hi / (fs / 2), f2 = 2.0;
        double wa = 2 * f2 * StrictMath.tan(Math.PI * w0 / f2), wb = 2 * f2 * StrictMath.tan(Math.PI * w1 / f2);
        double bw = wb - wa, wo = Math.sqrt(wa * wb), wo2 = wo * wo;
        double[] pr = new double[2 * N], pim = new double[2 * N];
        for (int q = 0; q < N; q++) {
            int m = -N + 1 + 2 * q;
            double ang = Math.PI * m / (2 * N), lr = -StrictMath.cos(ang) * bw * 0.5, li = -StrictMath.sin(ang) * bw * 0.5;
            double sr = lr * lr - li * li - wo2, si = lr * li + li * lr, d = StrictMath.hypot(sr, si), qr, qi;
            if (sr > 0) { qr = Math.sqrt(0.5 * (d + sr)); qi = 0.5 * (si / qr); }
            else { qi = Math.sqrt(0.5 * (d - sr)); qr = Math.abs(0.5 * (si / qi)); }
            qi = Math.copySign(qi, si);
            pr[q] = lr + qr; pim[q] = li + qi; pr[N + q] = lr - qr; pim[N + q] = li - qi;
        }
        double kbp = 1.0 * StrictMath.pow(bw, N), fs2 = 4.0;
        double[] zr = new double[2 * N], zi = new double[2 * N];                 // bilinear poles
        double nr = 1, ni = 0, dr = 0, di = 0;
        for (int q = 0; q < N; q++) { double tr = nr * fs2 - ni * 0.0, ti = nr * 0.0 + ni * fs2; nr = tr; ni = ti; }
        for (int q = 0; q < 2 * N; q++) {
            double[] z = cdiv(fs2 + pr[q], pim[q], fs2 - pr[q], -pim[q]);
            zr[q] = z[0]; zi[q] = z[1];
            double ar = fs2 - pr[q], ai = -pim[q];
            if (q == 0) { dr = ar; di = ai; } else { double tr = dr * ar - di * ai, ti = dr * ai + di * ar; dr = tr; di = ti; }
        }
        double kz = kbp * cdiv(nr, ni, dr, di)[0];
        // zpk2sos 'nearest': upper-half-plane poles; zeros N x (+1) and N x (-1)
        List<double[]> up = new ArrayList<>();
        for (int q = 0; q < 2 * N; q++) if (zi[q] > 0) up.add(new double[] {zr[q], zi[q]});
        int plus = N, minus = N;
        double[][] sos = new double[N][6];
        for (int si = N - 1; si >= 0; si--) {
            int w = 0;
            for (int q = 1; q < up.size(); q++) if (Math.abs(1 - StrictMath.hypot(up.get(q)[0], up.get(q)[1])) < Math.abs(1 - StrictMath.hypot(up.get(w)[0], up.get(w)[1]))) w = q;
            double[] p1 = up.remove(w);
            double z1 = nearestZero(p1, plus, minus);
            if (z1 > 0) plus--; else minus--;
            double z2 = nearestZero(p1, plus, minus);
            if (z2 > 0) plus--; else minus--;
            sos[si] = new double[] {1, -z2 + -z1, z1 * z2, 1, -p1[0] + -p1[0], p1[0] * p1[0] + p1[1] * p1[1]};
        }
        for (int i = 0; i < 3; i++) sos[0][i] *= kz;
        return sos;
    }

    private static double nearestZero(double[] p, int plus, int minus) {
        if (plus == 0) return -1;
        if (minus == 0) return 1;
        return StrictMath.hypot(1 - p[0], -p[1]) < StrictMath.hypot(-1 - p[0], -p[1]) ? 1 : -1;      // a tie goes to -1, the first in scipy's sorted zeros
    }

    /** numpy's complex division (Smith's method, as in its umath loops). */
    private static double[] cdiv(double ar, double ai, double br, double bi) {
        if (Math.abs(br) >= Math.abs(bi)) { double rat = bi / br, scl = 1.0 / (br + bi * rat); return new double[] {(ar + ai * rat) * scl, (ai - ar * rat) * scl}; }
        double rat = br / bi, scl = 1.0 / (bi + br * rat);
        return new double[] {(ar * rat + ai) * scl, (ai * rat - ar) * scl};
    }
}
