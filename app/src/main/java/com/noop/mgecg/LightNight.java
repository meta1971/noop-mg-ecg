package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTNIGHT) NEW. What the light pages 'QT follows', 'After an early beat' and 'First and last sleep' show, worked out from nights with the chest belt.
//   Pure Java (no Android; tested in Build155GTest). LightNightRead reads the files and the sleep state and calls this off the UI thread.
//   ONE NIGHT (Work): file by file, one unbroken stretch at a time, so half an hour of samples is held at once. True sample times (LightBody.times). The belt's own low corner (FC, a first-order high pass) is undone, then
//     0.15 to 35 Hz. Every main spike gets its wave on a 6 ms grid (a spline through the true times), level zero = the short quiet place just before the spike, a straight line to the next one.
//     TIMING: the wave of a beat against the middle beat of its group of 60 (least squares shift), the group's against the night's: shift of the T wave's end minus shift of the spike, in ms. A beat that does not look like its
//     group (likeness 0.9), or whose gap jumps by 20 %, does not count. Beats are measured, never filled in.
//   The result of a night (Sum) is small: sums, never samples. It is kept as text, so a night is read once.
//   QT FOLLOWS: asleep, stretches of 700 beats without a hole. T end = a weighted sum of the last 399 gaps (log R-R) in ten groups; the weights of all nights together (normal equations), 45-minute pieces, each about its own
//     mean. The share reached n beats after a step of the rate = the running sum of the weights. How well it holds: each night foretold from the others (R2). One night alone is not enough for the slow end of the curve.
//   AFTER AN EARLY BEAT: a gap under 0.8 of the usual one and a longer one after it, the ten beats before and the thirty after it steady, the early beat shaped like the others (0.95).
//   FIRST AND LAST SLEEP: middle beats of 5 minutes asleep; at half the height of the T wave the time from the rise to the top over the time from the top to the fall.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LightNight {
    private LightNight() {}

    static final int RULE = 1;                       // raise when a number can change: kept nights are then worked out again
    static final double FS = 129.9, FC = 0.72, G0 = -0.30, GS = 0.006; static final int GN = 160, GROUP = 60, MIN_ROWS = 6000, HOLD = 399, MIN_PIECE = 700, MIN_PART = 250, PART_S = 2700, BIN_S = 300, BIN_BEATS = 200, AFTER = 8, HOURS = 14;
    static final int NIGHT_BEATS = 9000, FOLLOW_NIGHTS = 5, FOLLOW_BEATS = 40000, EARLY_MIN = 20, EARLY_NIGHTS = 3; static final double FOLLOW_R2 = 0.4, SLEEP_H = 3;
    static final String NO_FOLLOW = "This lights up after " + FOLLOW_NIGHTS + " nights with the chest belt (H10) on and three hours of sleep in each. The strap must be on too: it tells when you sleep.";
    static final String NO_AFTER = "This lights up after " + EARLY_NIGHTS + " belt nights with " + EARLY_MIN + " clean early beats in all. Many people have few of them, so it may stay empty.";
    static final String NO_SLEEP = "This lights up after a night with the chest belt (H10) and the strap on, and three hours of sleep.";

    /** The strap's sleep state at a time (s): 2 = asleep, -1 = not known. */
    interface State { int at(double t); }

    // ------------------------------------------------------------------ what is kept of a night
    static final class Sum {
        long bed, end, bytes, rows; int files, beats, good; double asleepH;                       // good = asleep and counted
        int n; double[] ff = new double[55], fy = new double[10]; double yy, rr = Double.NaN;       // QT follows; rr = middle gap asleep, s
        int early; double[] te = new double[0], ta = new double[0]; double[] wave = new double[(AFTER + 1) * GN];      // after an early beat: AFTER values an early beat (ms; % of the T height), sums of the waves (before, 1st ... after)
        int bins; double spanH; double[] bal = { Double.NaN, Double.NaN }; double[][] shape = new double[2][0]; double[] hour = new double[0]; double[][] hw = new double[0][];      // first and last 1.5 hours; every hour
        boolean night() { return good >= NIGHT_BEATS; }
        boolean slept() { return asleepH >= SLEEP_H && night() && !Double.isNaN(bal[0]) && !Double.isNaN(bal[1]); }

        String line() {
            StringBuilder b = new StringBuilder(); b.append(bed).append(';').append(end).append(';').append(bytes).append(';').append(rows).append(';').append(files).append(';').append(beats).append(';').append(good).append(';').append(asleepH).append(';').append(n).append(';').append(yy).append(';').append(rr).append(';').append(early).append(';').append(bins).append(';').append(spanH);
            put(b, ff, 6); put(b, fy, 6); put(b, te, 1); put(b, ta, 1); put(b, early > 0 ? wave : new double[0], 0); put(b, bal, 3); put(b, shape[0], 0); put(b, shape[1], 0); put(b, hour, 3); for (double[] w : hw) put(b, w, 0); return b.toString();
        }
        private static void put(StringBuilder b, double[] v, int dec) { b.append(';'); double f = Math.pow(10, dec); for (int i = 0; i < v.length; i++) { if (i > 0) b.append(','); if (Double.isNaN(v[i])) b.append('x'); else if (dec == 0) b.append(Math.round(v[i])); else if (dec == 6) b.append(v[i]); else b.append(Math.round(v[i] * f) / f); } }
        private static double[] get(String s) { if (s.isEmpty()) return new double[0]; String[] a = s.split(","); double[] v = new double[a.length]; for (int i = 0; i < v.length; i++) v[i] = a[i].equals("x") ? Double.NaN : Double.parseDouble(a[i]); return v; }
        /** Null when the line is not whole. */
        static Sum of(String l) {
            try {
                String[] a = l.split(";", -1); if (a.length < 23) return null; Sum s = new Sum(); s.bed = Long.parseLong(a[0]); s.end = Long.parseLong(a[1]); s.bytes = Long.parseLong(a[2]); s.rows = Long.parseLong(a[3]); s.files = Integer.parseInt(a[4]); s.beats = Integer.parseInt(a[5]); s.good = Integer.parseInt(a[6]); s.asleepH = Double.parseDouble(a[7]); s.n = Integer.parseInt(a[8]); s.yy = Double.parseDouble(a[9]); s.rr = Double.parseDouble(a[10]); s.early = Integer.parseInt(a[11]); s.bins = Integer.parseInt(a[12]); s.spanH = Double.parseDouble(a[13]);
                s.ff = get(a[14]); s.fy = get(a[15]); s.te = get(a[16]); s.ta = get(a[17]); if (s.early > 0) s.wave = get(a[18]); s.bal = get(a[19]); s.shape = new double[][] { get(a[20]), get(a[21]) }; s.hour = get(a[22]); if (s.ff.length != 55 || s.fy.length != 10 || s.te.length != s.early * AFTER || s.ta.length != s.te.length || s.wave.length != (AFTER + 1) * GN || s.bal.length != 2 || a.length != 23 + s.hour.length) return null;
                s.hw = new double[s.hour.length][]; for (int i = 0; i < s.hw.length; i++) if ((s.hw[i] = get(a[23 + i])).length != GN) return null; for (double[] w : s.shape) if (w.length != 0 && w.length != GN) return null; return s;
            } catch (RuntimeException e) { return null; }
        }
    }

    // ------------------------------------------------------------------ one night
    private static final int[] Q = { 44, 59 }, T = { 72, 117 }, E = { 95, 117 }, LIKE = { 17, 120 }, SPIKE = { 42, 59 };      // places on the 6 ms grid: main spike, T wave, its second half, whole beat, spike alone
    private static final double LEVEL = -0.056;
    static final class Early { int at; float[][] w; }

    /** Collects one night, stretch by stretch in time order. */
    static final class Work {
        final State st; int n, pieces, blocks; double[] t = new double[4096]; float[] rr = new float[4096], es = new float[4096], ta = new float[4096], c = new float[4096]; int[] blk = new int[4096], piece = new int[4096]; byte[] state = new byte[4096]; boolean[] ok = new boolean[4096];
        final List<float[]> group = new ArrayList<>(); final List<Early> early = new ArrayList<>(); final List<double[]> bin = new ArrayList<>(); double t0 = Double.NaN, last = -1;      // bin = 5 minutes asleep: GN sums, beats, sum of the times
        Work(State st) { this.st = st; }
        private void room(int m) { int k = t.length; if (n + m <= k) return; k = Math.max(2 * k, n + m); t = Arrays.copyOf(t, k); rr = Arrays.copyOf(rr, k); es = Arrays.copyOf(es, k); ta = Arrays.copyOf(ta, k); c = Arrays.copyOf(c, k); blk = Arrays.copyOf(blk, k); piece = Arrays.copyOf(piece, k); state = Arrays.copyOf(state, k); ok = Arrays.copyOf(ok, k); }

        /** One recorder file (rows of this night). False when stopped. */
        boolean add(LightBody.Csv f, LightBody.Stop stop) {
            if (f == null || f.n < MIN_ROWS) return true; List<Integer> br = new ArrayList<>(); double[] s = LightBody.times(f, 1000 / 130.0, br);
            for (int q = 0; q + 1 < br.size(); q++) { if (stop != null && stop.stop()) return false; int a = br.get(q), z = br.get(q + 1); if (z - a >= MIN_ROWS) stretch(f, s, a, z); } return true;
        }

        private void stretch(LightBody.Csv f, double[] s, int a, int z) {
            int m = z - a; double[] x = new double[m], tt = Arrays.copyOfRange(s, a, z); double mean = 0; for (int i = 0; i < m; i++) mean += x[i] = f.v[0][a + i]; mean /= m; for (int i = 1; i < m; i++) if (!(tt[i] > tt[i - 1])) return;
            double[][] p = spikes(x); int k = p[0].length; if (k < 40) return; double[] u = new double[m]; double sum = 0; for (int i = 0; i < m; i++) { sum += x[i] - mean; u[i] = x[i] - mean + 2 * Math.PI * FC * sum / FS; }      // the belt's own high pass undone
            double g = Math.tan(Math.PI * 0.15 / FS); u = ProDsp.filtfilt(u, new double[][] { { 1 / (1 + g), -1 / (1 + g), 0, (g - 1) / (g + 1), 0 } }); u = ProDsp.filtfilt(u, ProDsp.butterLow(2, 35, FS)); double[] cc = curve(tt, u);
            double[] r = new double[k]; int from = 0; for (int i = 0; i < k; i++) { int j = Math.min(m - 2, (int) p[0][i]); r[i] = tt[j] + (p[0][i] - j) * (tt[j + 1] - tt[j]); }
            while (from < k && r[from] + f.off - 1.6 <= last) from++; int b = k - from; if (b < 40) return;      // files never count twice
            float[][] w = new float[b][GN]; double[] lev = new double[b]; for (int i = 0; i < b; i++) { double[] y = at(tt, u, cc, r[from + i]); for (int q = 39; q < 43; q++) lev[i] += y[q] / 4; for (int q = 0; q < GN; q++) w[i][q] = (float) y[q]; }
            for (int i = 0; i < b; i++) { double nx = i + 1 < b ? lev[i + 1] - lev[i] : 0, pv = i > 0 ? lev[i - 1] - lev[i] : 0, dn = i + 1 < b ? r[from + i + 1] - r[from + i] : 9, dp = i > 0 ? r[from + i] - r[from + i - 1] : 9; for (int q = 0; q < GN; q++) { double h = G0 + q * GS - LEVEL; w[i][q] -= (float) (lev[i] + (h > 0 ? nx * Math.min(1, h / dn) : pv * Math.min(1, -h / dp))); } }
            room(b); int o = n; for (int i = 0; i < b; i++) { double at = r[from + i] + f.off - 1.6; t[o + i] = at; rr[o + i] = i == 0 ? Float.NaN : (float) (1000 * (r[from + i] - r[from + i - 1])); es[o + i] = ta[o + i] = c[o + i] = Float.NaN; blk[o + i] = -1; piece[o + i] = pieces; state[o + i] = (byte) st.at(at); }
            last = t[o + b - 1]; pieces++; n += b; groups(w, p[1], from, o, b);
            for (int i = 0; i < b; i++) { double v = rr[o + i], pr = i > 0 ? rr[o + i - 1] : Double.NaN, nx = i + 1 < b ? rr[o + i + 1] : Double.NaN; ok[o + i] = c[o + i] > 0.9 && v > 500 && v < 1500 && Math.abs(v / pr - 1) < 0.2 && Math.abs(nx / v - 1) < 0.2; if (ok[o + i] && state[o + i] == 2) five(w[i], t[o + i]); }
            for (int i = 14; i < b - 31; i++) early(w, o, i, b);
        }

        /** Shape and timing of the beats against their group of 60. */
        private void groups(float[][] w, double[] sign, int from, int o, int b) {
            double[] col = new double[GROUP], mid = new double[GN];
            for (int i = 0; i < b - 20; i += GROUP) {
                int[] j = new int[GROUP]; int m = 0; for (int q = i; q < Math.min(i + GROUP, b); q++) if (sign[from + q] > 0) j[m++] = q; if (m < 25) continue;
                for (int q = 0; q < GN; q++) { for (int v = 0; v < m; v++) col[v] = w[j[v]][q]; mid[q] = ProDsp.median(col, 0, m); } double[] tpl = new double[GN]; int g = 0;
                for (int v = 0; v < m; v++) { double l = like(w[j[v]], mid, LIKE[0], LIKE[1]); c[o + j[v]] = (float) l; if (l > 0.9) { g++; for (int q = 0; q < GN; q++) tpl[q] += w[j[v]][q]; } } if (g < 20) continue; for (int q = 0; q < GN; q++) tpl[q] /= g;
                float[] keep = new float[GN]; for (int q = 0; q < GN; q++) keep[q] = (float) tpl[q]; Fit fq = new Fit(tpl, 0, Q), ft = new Fit(tpl, 0, T), fe = new Fit(tpl, 0, E);
                for (int v = 0; v < m; v++) { float[] y = w[j[v]]; fq.of(y); double q0 = fq.shift(); fe.of(y); es[o + j[v]] = (float) (fe.shift() - q0); ft.of(y); ta[o + j[v]] = (float) ft.a; blk[o + j[v]] = blocks; } group.add(keep); blocks++;
            }
        }
        private void five(float[] w, double at) {
            if (Double.isNaN(t0)) t0 = at; int k = (int) ((at - t0) / BIN_S); if (k < 0 || k > 2000) return; while (bin.size() <= k) bin.add(null); double[] b = bin.get(k); if (b == null) bin.set(k, b = new double[GN + 2]); for (int q = 0; q < GN; q++) b[q] += w[q]; b[GN]++; b[GN + 1] += at;
        }
        /** i = the first beat after the pause (in this stretch). */
        private void early(float[][] w, int o, int i, int b) {
            double a = rr[o + i - 1], z = rr[o + i], m = usual(o + i); if (!(a < 0.8 * m && z > 1.05 * m && a > 300)) return;
            for (int q = i - 12; q < i + 31; q++) { if (q == i - 1 || q == i) continue; double v = rr[o + q]; if (Double.isNaN(v) || Math.abs(v / m - 1) > (q < i ? 0.15 : 0.3)) return; } for (int q = i - 12; q < i - 2; q++) if (c[o + q] < 0.85) return; for (int q = i; q < i + 8; q++) if (c[o + q] < 0.8) return;
            double[] ref = new double[GN]; for (int q = i - 12; q < i - 2; q++) for (int v = 0; v < GN; v++) ref[v] += w[q][v] / 10; if (!(like(w[i - 1], ref, SPIKE[0], SPIKE[1]) > 0.95)) return;
            Early e = new Early(); e.at = o + i; e.w = new float[AFTER + 1][]; e.w[0] = new float[GN]; for (int v = 0; v < GN; v++) e.w[0][v] = (float) ref[v]; for (int q = 0; q < AFTER; q++) e.w[q + 1] = w[i + q]; early.add(e);
        }
        private double usual(int i) { double[] v = new double[10]; for (int q = 0; q < 10; q++) v[q] = rr[i - 12 + q]; for (double x : v) if (Double.isNaN(x)) return Double.NaN; return ProDsp.median(v); }

        // ---- the end of the night
        Sum finish(long bed, long end) {
            Sum s = new Sum(); s.bed = bed; s.end = end; s.beats = n; double as = 0; double[] g = new double[n]; for (int i = 0; i < n; i++) if (state[i] == 2) { if (!Float.isNaN(rr[i])) as += rr[i]; if (ok[i]) g[s.good++] = rr[i] / 1000; } s.asleepH = as / 3.6e6; if (s.good > 0) s.rr = ProDsp.median(g, 0, s.good); if (group.size() < 3) return s;
            double[] mid = new double[GN], col = new double[group.size()]; for (int q = 0; q < GN; q++) { for (int i = 0; i < col.length; i++) col[i] = group.get(i)[q]; mid[q] = ProDsp.median(col); }
            double[] se = new double[col.length], sq = new double[col.length], am = new double[col.length]; for (int i = 0; i < col.length; i++) { float[] y = group.get(i); double[] a = fine(y, mid, Q), b = fine(y, mid, E); sq[i] = a[2] > 0.8 ? a[0] : Double.NaN; se[i] = b[2] > 0.8 ? b[0] : Double.NaN; am[i] = fine(y, mid, T)[1]; }
            for (int i = 0; i < n; i++) if (blk[i] >= 0) { es[i] += (float) (se[blk[i]] - sq[blk[i]]); ta[i] *= (float) am[blk[i]]; }
            follow(s); after(s); sleep(s); return s;
        }
        private void follow(Sum s) {
            for (int a = 0; a < n; ) {
                int z = a + 1; while (z < n && piece[z] == piece[a] && t[z] - t[z - 1] <= 2.5 && (state[z] == 2) == (state[a] == 2)) z++; if (state[a] != 2 || z - a < MIN_PIECE) { a = z; continue; }
                int m = z - a; double[] cs = new double[m + 1]; int was = -1; double[] x = new double[m]; for (int i = 0; i < m; i++) { double v = rr[a + i]; x[i] = v > 500 && v < 1500 ? Math.log(v / 1000) : Double.NaN; }      // a short hole in the gaps is bridged for the running means only, never for a measured time
                for (int i = 0; i < m; i++) { if (Double.isNaN(x[i])) continue; for (int q = was + 1; q < i; q++) x[q] = was < 0 ? x[i] : x[was] + (x[i] - x[was]) * (q - was) / (i - was); was = i; } if (was < 0) { a = z; continue; } for (int q = was + 1; q < m; q++) x[q] = x[was]; for (int i = 0; i < m; i++) cs[i + 1] = cs[i] + x[i];
                for (int i = HOLD + 1; i < m; ) { int part = (int) ((t[a + i] - t[a]) / PART_S), e = i; while (e < m && (int) ((t[a + e] - t[a]) / PART_S) == part) e++; part(s, a, i, e, cs); i = e; } a = z;
            }
        }
        private void part(Sum s, int a, int i0, int i1, double[] cs) {
            double[] mf = new double[10], f = new double[10]; double my = 0; int k = 0; for (int i = i0; i < i1; i++) if (ok[a + i] && !Float.isNaN(es[a + i])) { lags(cs, i, f); for (int q = 0; q < 10; q++) mf[q] += f[q]; my += es[a + i]; k++; } if (k < MIN_PART) return; for (int q = 0; q < 10; q++) mf[q] /= k; my /= k;
            for (int i = i0; i < i1; i++) if (ok[a + i] && !Float.isNaN(es[a + i])) { lags(cs, i, f); double y = es[a + i] - my; for (int q = 0, u = 0; q < 10; q++) { f[q] -= mf[q]; s.fy[q] += f[q] * y; for (int v = 0; v <= q; v++) s.ff[u++] += f[q] * f[v]; } s.yy += y * y; } s.n += k;
        }
        private void after(Sum s) {
            List<double[]> te = new ArrayList<>(), tk = new ArrayList<>();
            for (Early e : early) {
                double b = 0, h = 0; int k = 0; for (int q = e.at - 12; q < e.at - 2; q++) if (c[q] > 0.85 && !Float.isNaN(es[q])) { b += es[q]; h += ta[q]; k++; } if (k == 0) continue; b /= k; h /= k; double[] a = new double[AFTER], d = new double[AFTER];
                for (int q = 0; q < AFTER; q++) { boolean g = c[e.at + q] > 0.85; a[q] = g ? es[e.at + q] - b : Double.NaN; d[q] = g ? 100 * (ta[e.at + q] - h) : Double.NaN; } te.add(a); tk.add(d); for (int q = 0; q <= AFTER; q++) for (int v = 0; v < GN; v++) s.wave[q * GN + v] += e.w[q][v];
            }
            s.early = te.size(); s.te = flat(te); s.ta = flat(tk);
        }
        private void sleep(Sum s) {
            List<double[]> f = new ArrayList<>(); List<double[]> w = new ArrayList<>(); for (double[] b : bin) if (b != null && b[GN] >= BIN_BEATS) { double[] m = new double[GN]; for (int q = 0; q < GN; q++) m[q] = b[q] / b[GN]; double[] h = wave(m); if (h == null) continue; f.add(new double[] { b[GN + 1] / b[GN], h[0] }); w.add(m); } s.bins = f.size(); if (s.bins < 25) return;
            double a = f.get(0)[0], z = f.get(s.bins - 1)[0]; s.spanH = (z - a) / 3600; if (s.spanH < 2.5) return; int hs = Math.min(HOURS, (int) s.spanH + 1); s.hour = new double[hs]; s.hw = new double[hs][];
            for (int k = 0; k < 2 + hs; k++) { double lo = k == 0 ? a : k == 1 ? z - 5400 : a + (k - 2) * 3600.0, hi = k == 0 ? a + 5400 : k == 1 ? z + 1 : lo + 3600; double[] v = new double[s.bins], m = new double[GN]; int c = 0; for (int i = 0; i < s.bins; i++) { double q = f.get(i)[0]; if (k == 1 ? q <= lo : q < lo || q >= hi) continue; v[c++] = f.get(i)[1]; for (int u = 0; u < GN; u++) m[u] += w.get(i)[u]; } for (int u = 0; u < GN; u++) m[u] = c < 3 ? Double.NaN : m[u] / c; double r = c < 3 ? Double.NaN : ProDsp.median(v, 0, c); if (k < 2) { s.bal[k] = r; s.shape[k] = m; } else { s.hour[k - 2] = r; s.hw[k - 2] = m; } }
        }
    }
    private static double[] flat(List<double[]> l) { double[] o = new double[l.size() * AFTER]; for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, o, i * AFTER, AFTER); return o; }
    static final int[] LAG = { 1, 2, 3, 5, 9, 17, 33, 65, 129, 257, 400 };
    /** Mean log gap of ten groups of the last 399 gaps; i = place in the stretch, the gap that ends at this beat is the first. */
    private static void lags(double[] cs, int i, double[] f) { for (int q = 0; q < 10; q++) f[q] = (cs[i - LAG[q] + 2] - cs[i - LAG[q + 1] + 2]) / (LAG[q + 1] - LAG[q]); }

    /** Places (parts of a sample) and signs of the main spikes: energy at 5 to 25 Hz against its own surroundings. */
    static double[][] spikes(double[] x) {
        int n = x.length, g = n / 65 + 1, np = 0; double[] y = ProDsp.filtfilt(x, ProDsp.bandPass(5, 25, FS)), en = new double[n], m = new double[g]; double s = 0; for (int i = 0; i < n + 6; i++) { if (i < n) s += y[i] * y[i]; if (i >= 13) s -= y[i - 13] * y[i - 13]; if (i >= 6) en[i - 6] = s / 13; }
        for (int i = 0; i < g; i++) for (int k = Math.max(0, i * 65 - 260); k < Math.min(n, i * 65 + 260); k++) m[i] = Math.max(m[i], en[k]); double top = 4 * ProDsp.median(m); double[] at = new double[n / 30 + 8], v = new double[at.length], sg = new double[at.length];
        for (int i = 0; i < n; ) {
            if (en[i] <= bar(m, i, top)) { i++; continue; } int z = i; while (z < n && en[z] > bar(m, z, top)) z++; int j = Math.max(0, i - 5); for (int k = j; k < Math.min(n, z + 5); k++) if (Math.abs(y[k]) > Math.abs(y[j])) j = k; i = z; if (j <= 45 || j >= n - 100) continue;
            double a = Math.abs(y[j - 1]), b = Math.abs(y[j]), c = Math.abs(y[j + 1]), d = a - 2 * b + c, f = j + (d == 0 ? 0 : Math.max(-0.6, Math.min(0.6, 0.5 * (a - c) / d))); int w = np; if (np > 0 && f - at[np - 1] < 0.28 * FS) { if (b <= v[np - 1]) continue; w = np - 1; } if (w >= at.length) break; at[w] = f; v[w] = b; sg[w] = Math.signum(y[j]); np = w + 1;
        }
        return new double[][] { Arrays.copyOf(at, np), Arrays.copyOf(sg, np) };
    }
    private static double bar(double[] m, int i, double top) { int g = Math.min(m.length - 1, i / 65), h = Math.min(m.length - 1, g + 1); double f = (i - g * 65) / 65.0; return 0.25 * Math.min(top, m[g] * (1 - f) + m[h] * f); }

    /** Second derivatives of the natural spline through (t, y). */
    static double[] curve(double[] t, double[] y) {
        int n = t.length; double[] c = new double[n], u = new double[n]; for (int i = 1; i < n - 1; i++) { double h = t[i] - t[i - 1], g = t[i + 1] - t[i], p = h * c[i - 1] + 2 * (h + g); c[i] = -g / p; u[i] = (6 * ((y[i + 1] - y[i]) / g - (y[i] - y[i - 1]) / h) - h * u[i - 1]) / p; } c[n - 1] = 0; for (int i = n - 2; i > 0; i--) c[i] = c[i] * c[i + 1] + u[i]; c[0] = 0; return c;
    }
    /** The curve on the 6 ms grid about r. */
    private static double[] at(double[] t, double[] y, double[] c, double r) {
        double[] o = new double[GN]; int k = Arrays.binarySearch(t, r + G0); if (k < 0) k = -k - 2; k = Math.max(0, Math.min(t.length - 2, k));
        for (int q = 0; q < GN; q++) { double x = r + G0 + q * GS; while (k < t.length - 2 && t[k + 1] <= x) k++; double h = t[k + 1] - t[k], b = (x - t[k]) / h, a = 1 - b; o[q] = a * y[k] + b * y[k + 1] + ((a * a * a - a) * c[k] + (b * b * b - b) * c[k + 1]) * h * h / 6; } return o;
    }
    static double like(float[] y, double[] m, int a, int z) { double sy = 0, sm = 0, yy = 0, mm = 0, ym = 0; int n = z - a; for (int i = a; i < z; i++) { sy += y[i]; sm += m[i]; } sy /= n; sm /= n; for (int i = a; i < z; i++) { double p = y[i] - sy, q = m[i] - sm; yy += p * p; mm += q * q; ym += p * q; } return ym / Math.sqrt(yy * mm); }

    /** Least squares of a wave against a middle beat: y = a M(t - s) + c in one window; of() gives a and b = a s. */
    static final class Fit {
        final int lo, n; final double[] m, d; final double[][] inv; double a, b;
        Fit(double[] tpl, double by, int[] w) {
            lo = w[0]; n = w[1] - w[0]; double[] s = by == 0 ? tpl : moved(tpl, by), g = ProDsp.gradient(s); m = new double[n]; d = new double[n]; double[][] x = new double[3][3]; for (int i = 0; i < n; i++) { m[i] = s[lo + i]; d[i] = -g[lo + i] / (1000 * GS); double[] r = { m[i], d[i], 1 }; for (int p = 0; p < 3; p++) for (int q = 0; q < 3; q++) x[p][q] += r[p] * r[q]; } inv = inverse(x);
        }
        void of(float[] y) { double p = 0, q = 0, r = 0; for (int i = 0; i < n; i++) { double v = y[lo + i]; p += m[i] * v; q += d[i] * v; r += v; } a = inv[0][0] * p + inv[0][1] * q + inv[0][2] * r; b = inv[1][0] * p + inv[1][1] * q + inv[1][2] * r; }
        double shift() { return Math.abs(a) > 0.2 ? Math.max(-40, Math.min(40, b / a)) : Double.NaN; }
        double like(float[] y) { double sy = 0, sm = 0, yy = 0, mm = 0, ym = 0; for (int i = 0; i < n; i++) { sy += y[lo + i]; sm += m[i]; } sy /= n; sm /= n; for (int i = 0; i < n; i++) { double p = y[lo + i] - sy, q = m[i] - sm; yy += p * p; mm += q * q; ym += p * q; } return ym / Math.sqrt(yy * mm); }
    }
    private static double[] moved(double[] m, double ms) { double[] o = new double[GN]; for (int i = 0; i < GN; i++) { double x = Math.max(0, Math.min(GN - 1, i - ms / (1000 * GS))); int k = Math.min(GN - 2, (int) x); o[i] = m[k] + (x - k) * (m[k + 1] - m[k]); } return o; }
    private static double[][] inverse(double[][] x) { double a = x[0][0], b = x[0][1], c = x[0][2], d = x[1][1], e = x[1][2], f = x[2][2], p = d * f - e * e, q = c * e - b * f, r = b * e - c * d, k = 1 / (a * p + b * q + c * r); return new double[][] { { p * k, q * k, r * k }, { q * k, (a * f - c * c) * k, (b * c - a * e) * k }, { r * k, (b * c - a * e) * k, (a * d - b * b) * k } }; }
    /** {shift ms, size, likeness} of a group's middle beat against the night's, in six steps. */
    private static double[] fine(float[] y, double[] m, int[] w) { double s = 0; Fit f = new Fit(m, 0, w); f.of(y); double v = f.shift(); if (!Double.isNaN(v)) s = v; double a = f.a, l = 0; for (int i = 0; i < 6; i++) { f = new Fit(m, s, w); f.of(y); l = f.like(y); a = f.a; s = Math.max(-80, Math.min(80, s + f.b / f.a)); } return new double[] { s, a, l }; }

    /** {rise / fall, half height on the way up, top, half height on the way down (ms)} of the T wave of a middle beat; null without one. */
    static double[] wave(double[] m) {
        int n = 477; double[] x = new double[GN], xi = new double[n]; for (int i = 0; i < GN; i++) x[i] = i * 6; for (int i = 0; i < n; i++) xi[i] = i * 2; double[] y = ProDsp.spline(x, m, xi), s = new double[n], g = new double[17]; double sum = 0; for (int i = -8; i <= 8; i++) sum += g[i + 8] = Math.exp(-i * i / 8.0); for (int i = 0; i < n; i++) for (int k = -8; k <= 8; k++) { int j = i + k; if (j < 0) j = -j - 1; if (j >= n) j = 2 * n - 1 - j; s[i] += g[k + 8] / sum * y[j]; }
        int k = 250; for (int i = 250; i < 330; i++) if (s[i] > s[k]) k = i; double lev = ProDsp.median(s, 400, 420), h = lev + (s[k] - lev) / 2; if (!(s[k] - lev > 0)) return null; int a = k, b = k; while (a != 200 && s[a] > h) a--; while (b != 400 && s[b] > h) b++; if (a == 200 || b == 400) return null; return new double[] { (k - a) / (double) Math.max(b - k, 1), 2 * a - 300, 2 * k - 300, 2 * b - 300 };
    }

    // ------------------------------------------------------------------ QT follows
    static final class Follow { int nights, n; double[] w, share; double half, most, r2, rr, ms; }
    /** The weights of these nights together; null when they cannot be solved. */
    static double[] solve(List<Sum> l, int without) {
        double[][] a = new double[10][11]; for (int i = 0; i < l.size(); i++) { if (i == without) continue; Sum s = l.get(i); for (int q = 0, u = 0; q < 10; q++) { a[q][10] += s.fy[q]; for (int v = 0; v <= q; v++, u++) { a[q][v] += s.ff[u]; if (v < q) a[v][q] += s.ff[u]; } } }
        for (int i = 0; i < 10; i++) { int p = i; for (int q = i + 1; q < 10; q++) if (Math.abs(a[q][i]) > Math.abs(a[p][i])) p = q; double[] t = a[i]; a[i] = a[p]; a[p] = t; if (Math.abs(a[i][i]) < 1e-12) return null; for (int q = 0; q < 10; q++) if (q != i) { double f = a[q][i] / a[i][i]; for (int v = i; v < 11; v++) a[q][v] -= f * a[i][v]; } } double[] w = new double[10]; for (int i = 0; i < 10; i++) w[i] = a[i][10] / a[i][i]; return w;
    }
    static double r2(Sum s, double[] w) { double e = s.yy; for (int q = 0, u = 0; q < 10; q++) { e -= 2 * w[q] * s.fy[q]; for (int v = 0; v <= q; v++, u++) e += (v < q ? 2 : 1) * w[q] * w[v] * s.ff[u]; } return 1 - e / s.yy; }
    /** Null under two nights or when T end does not grow with the gap. */
    static Follow follow(List<Sum> all) {
        List<Sum> l = new ArrayList<>(); for (Sum s : all) if (s.night() && s.n > 0) l.add(s); Follow f = new Follow(); f.nights = l.size(); double[] rr = new double[l.size()], r = new double[l.size()]; for (int i = 0; i < l.size(); i++) { f.n += l.get(i).n; rr[i] = l.get(i).rr; } if (l.size() < 2 || (f.w = solve(l, -1)) == null) return null;
        for (int i = 0; i < r.length; i++) { double[] w = solve(l, i); r[i] = w == null ? 0 : r2(l.get(i), w); } f.r2 = ProDsp.median(r); f.rr = ProDsp.median(rr); double t = 0; for (double v : f.w) t += v; if (!(t > 0)) return null; f.ms = t * Math.log(1.1); f.share = new double[10]; double c = 0; for (int i = 0; i < 10; i++) f.share[i] = (c += f.w[i]) / t; f.half = reach(f.share, 0.5); f.most = reach(f.share, 0.9); return f;
    }
    /** The beats until a share is reached: the slow part, from the third gap on (the newest gap also carries the breath). */
    static double reach(double[] share, double q) { double was = 0; for (int i = 0; i < 10; i++) { double hi = i == 0 ? share[0] : Math.max(was, share[i]); if (i >= 2 && hi >= q) { if (i == 2) return LAG[3] - 1; return hi == was ? LAG[i + 1] - 1 : LAG[i] - 1 + (q - was) / (hi - was) * (LAG[i + 1] - LAG[i]); } was = hi; } return LAG[10] - 1; }
    static long round(double v) { return v < 20 ? Math.round(v) : v < 60 ? 5 * Math.round(v / 5) : 10 * Math.round(v / 10); }
    static String minutes(double s) { return s < 45 ? "about " + Math.max(10, 10 * Math.round(s / 10)) + " seconds" : s < 90 ? "about a minute" : s < 150 ? "about two minutes" : "about " + Math.round(s / 60) + " minutes"; }
    /** A number and its unit stay on one line. */
    static String nb(String s) { return s.replaceAll("([0-9]) (%|ms\\b)", "$1\u00a0$2"); }
    static String count(int n) { return String.format(Locale.UK, "%,d", n); }

    static String followJson(List<Sum> all) {
        Follow f = follow(all); if (f == null || f.nights < FOLLOW_NIGHTS || f.n < FOLLOW_BEATS || !(f.r2 >= FOLLOW_R2)) return null; double[] s = new double[10], b = new double[10]; double top = 0; for (int i = 1; i < 10; i++) { top = Math.max(top, f.share[i]); s[i] = Math.max(0, Math.min(1, top)); b[i] = LAG[i + 1] - 1; }
        return new LightData.J().n("v", 1).s("page", "follow").s("title", f.nights + " belt nights, asleep").raw("ok", "true").s("head", "Your QT takes about " + round(f.most) + " beats to catch up")
            .s("note", nb("When your heart rate changes, the end of your T wave comes after it: half of the way after about " + round(f.half) + " beats, 90 % after about " + round(f.most) + ". That is " + minutes(f.most * f.rr) + " at your sleeping rate. From " + count(f.n) + " beats of " + f.nights + " nights together; one night alone is too few."))
            .a("b", b, 0).a("s", s, 3).n("half", round(f.half)).n("most", round(f.most))
            .sheet(new String[][] {
                { "Blue", "Your heart rate, drawn as one clean step at beat zero. It is a drawing: at night the rate drifts, and the curve is worked out from that." },
                { "Gold", "How far the end of your T wave (the end of QT) has followed, 100 % = all the way." },
                { "The gap", "What QT still has to do. A QT read just after the rate changed still belongs partly to the old rate. So rest a few minutes before a reading." },
                { "How much", "At a 10 % slower rate the T wave ends about " + Math.round(f.ms) + " ms later, once it has caught up." },
                { "How", "Every beat's T end against the last " + HOLD + " gaps before it, asleep only. Each night was foretold from the other nights: they explain about " + Math.round(100 * f.r2) + " of every 100 parts of its ups and downs." },
                { "First beats", "The last gap also moves the T wave with your breathing. That part comes and goes, so it is left out of the curve." },
                { "Left out", "Beats with movement or an odd shape, uneven gaps, and time awake." },
                { "Keep in mind", "An estimate from a chest belt. The times are for sleep; by day or in exercise they can differ. It says nothing about your health." } }).end();
    }
    /** What is missing, in one sentence. */
    static String followWhy(List<Sum> all) {
        int k = 0, n = 0; for (Sum s : all) if (s.night() && s.n > 0) { k++; n += s.n; } if (k == 0) return NO_FOLLOW;
        if (k < FOLLOW_NIGHTS) return "You have " + k + (k == 1 ? " belt night" : " belt nights") + " with enough sleep; this page needs " + FOLLOW_NIGHTS + ", because one night alone gives no steady number."; return n < FOLLOW_BEATS ? "Your " + k + " belt nights hold " + count(n) + " clean beats without a hole; this page needs " + count(FOLLOW_BEATS) + "." : "In your " + k + " belt nights QT and rate do not follow each other clearly enough to say how fast. More nights may show it.";
    }

    // ------------------------------------------------------------------ after an early beat
    static final class After { int n, nights; double[] te = new double[AFTER], ta = new double[AFTER], es = new double[AFTER], as = new double[AFTER]; boolean later, sooner, lower, higher; int backE, backA; double[][] w = new double[AFTER + 1][GN]; }
    /** Only nights with enough counted sleep: a short false sleep by day (a session at the table) is no belt night. */
    static After after(List<Sum> every) {
        List<Sum> all = new ArrayList<>(); for (Sum s : every) if (s.night()) all.add(s); After a = new After(); for (Sum s : all) if (s.early > 0) { a.n += s.early; a.nights++; for (int q = 0; q <= AFTER; q++) for (int v = 0; v < GN; v++) a.w[q][v] += s.wave[q * GN + v]; } if (a.n == 0) return a; for (double[] w : a.w) for (int v = 0; v < GN; v++) w[v] /= a.n;
        for (int q = 0; q < AFTER; q++) { middle(all, q, false, a.te, a.es); middle(all, q, true, a.ta, a.as); }
        a.later = a.te[0] >= 2 && a.te[0] > 3 * a.es[0]; a.sooner = a.te[0] <= -2 && a.te[0] < -3 * a.es[0]; a.lower = a.ta[0] <= -3 && a.ta[0] < -3 * a.as[0]; a.higher = a.ta[0] >= 3 && a.ta[0] > 3 * a.as[0]; a.backE = back(a.te, 2); a.backA = back(a.ta, 3); return a;
    }
    /** The middle value of one beat over all early beats, and how far chance alone can move it (standard error). */
    private static void middle(List<Sum> all, int q, boolean size, double[] m, double[] e) { int n = 0; for (Sum s : all) n += s.early; double[] v = new double[n]; n = 0; for (Sum s : all) for (int i = 0; i < s.early; i++) { double x = (size ? s.ta : s.te)[i * AFTER + q]; if (!Double.isNaN(x)) v[n++] = x; } v = Arrays.copyOf(v, n); m[q] = n == 0 ? Double.NaN : ProDsp.median(v); for (int i = 0; i < n; i++) v[i] = Math.abs(v[i] - m[q]); e[q] = n == 0 ? Double.NaN : 1.253 * 1.4826 * ProDsp.median(v) / Math.sqrt(n); }
    /** The first beat from which the value stays within lim; 0 = not within the beats shown. */
    static int back(double[] v, double lim) { int k = 0; for (int i = AFTER - 1; i >= 0 && Math.abs(v[i]) < lim; i--) k = i + 1; return k; }

    static String afterJson(List<Sum> all) {
        After a = after(all); if (a.n < EARLY_MIN || a.nights < EARLY_NIGHTS) return null; long e = Math.abs(Math.round(a.te[0])), h = Math.abs(Math.round(a.ta[0])); boolean te = a.later || a.sooner, ta = a.lower || a.higher; String t1 = "the T wave ends about " + e + " ms " + (a.later ? "later" : "earlier"), t2 = "about " + h + " % " + (a.lower ? "lower" : "higher");
        String first = te && ta ? "In the first beat after it " + t1 + " and is " + t2 + "." : te ? "In the first beat after it " + t1 + "." : ta ? "In the first beat after it the T wave is " + t2 + "." : "The first beat after it ends about where the others do, and its T wave is about as high.";
        String back = te && a.backE > 1 ? " Its end is back to usual by beat " + a.backE + (ta && a.backA > 1 ? a.backA == a.backE ? ", its height too." : ", its height by beat " + a.backA + "." : ".") : ta && a.backA > 1 ? " Its height is back to usual by beat " + a.backA + "." : "";
        String head = te ? "After an early beat, " + (a.backE == 2 ? "one T wave comes" : "the T wave comes") + " a little " + (a.later ? "late" : "early") : ta ? "After an early beat, the T wave is a little " + (a.lower ? "lower" : "higher") : "After an early beat, the next beats look as usual"; StringBuilder w = new StringBuilder("["); for (int q = 0; q <= AFTER; q++) w.append(q == 0 ? "" : ",").append(row(a.w[q]));
        return new LightData.J().n("v", 1).s("page", "after").s("title", a.n + " early beats, " + a.nights + " belt nights").raw("ok", "true").s("head", head).s("note", nb(first + back) + " Averages of your own beats, in bed. Early beats are common. Speak to a doctor if you feel them often or feel unwell.")
            .raw("w", w.append(']').toString()).a("te", a.te, 1).a("ta", a.ta, 0).n("ms0", 1000 * G0).n("step", 1000 * GS)
            .sheet(new String[][] {
                { "Grey", "The average of the ten beats before each early beat." },
                { "Gold", "The beat you chose: 1 is the first beat after the pause that follows an early beat, then 2, 3 and so on. The early beat itself is not drawn." },
                { "Why", "The heart had a longer pause and filled a little more, and its recovery needs a moment to settle. Most likely that is why the first T wave differs." },
                { "How", "Each beat against the ten before the same early beat. The numbers are the middle values of all of them, so a single one can differ. Back to usual means within 2 ms, or 3 % of the height, of the beats before." },
                { "Which ones", "Only early beats shaped like your usual beats, with steady clean beats before and after. Others are left out, so " + a.n + " is not how many you had." },
                { "Early beats", "They are common. Speak to a doctor if you feel them often or feel unwell." },
                { "Keep in mind", "This page describes the shape of beats. It does not check your rhythm, and it cannot say that everything is fine." } }).end();
    }
    private static String row(double[] w) { StringBuilder b = new StringBuilder("["); for (int i = 0; i < w.length; i++) { if (i > 0) b.append(','); LightData.num(b, w[i], 0); } return b.append(']').toString(); }
    static String afterWhy(List<Sum> all) { After a = after(all); return a.n == 0 ? NO_AFTER : "Your belt nights hold " + a.n + " clean early beat" + (a.n == 1 ? "" : "s") + " in " + a.nights + " night" + (a.nights == 1 ? "" : "s") + "; this page needs " + EARLY_MIN + " in " + EARLY_NIGHTS + " nights or more. Many people have few, so it may stay empty."; }

    // ------------------------------------------------------------------ first and last sleep
    static final double BAL_CHANGE = 0.05;
    /** 1 = the two halves of the T wave got more alike, -1 = less, 0 = about the same. */
    static int turn(double a, double z) { double d = Math.abs(Math.log(a)) - Math.abs(Math.log(z)); return d >= BAL_CHANGE ? 1 : d <= -BAL_CHANGE ? -1 : 0; }
    static String balance(double r) { return Math.abs(r - 1) < 0.05 ? "the rise takes as long as the fall" : r > 1 ? "the rise takes " + LightBody.f1(r) + " times as long as the fall" : "the fall takes " + LightBody.f1(1 / r) + " times as long as the rise"; }
    /** The newest night with three hours of sleep; all = every night, any order. */
    static String sleepJson(List<Sum> all, TimeZone tz) {
        Sum s = null; int n = 0, same = 0; for (Sum q : all) if (q.slept() && (s == null || q.bed > s.bed)) s = q; if (s == null) return null; int way = turn(s.bal[0], s.bal[1]); for (Sum q : all) if (q.slept()) { n++; if (turn(q.bal[0], q.bal[1]) == way) same++; }
        List<double[]> w = new ArrayList<>(), h = new ArrayList<>(); List<String> d = new ArrayList<>(); for (int i = 0; i < s.hour.length; i++) { double[] q = Double.isNaN(s.hour[i]) ? null : wave(s.hw[i]); if (q == null) continue; w.add(s.hw[i]); h.add(new double[] { s.hour[i], q[1], q[2], q[3] }); d.add(String.valueOf(i + 1)); } if (w.size() < 2) return null;
        StringBuilder b = new StringBuilder("["), k = new StringBuilder("["); for (int i = 0; i < w.size(); i++) { if (i > 0) { b.append(','); k.append(','); } b.append(row(w.get(i))); k.append('['); for (int q = 0; q < 4; q++) { if (q > 0) k.append(','); LightData.num(k, h.get(i)[q], 2); } k.append(']'); }
        String more = n < 2 ? "" : same == n ? (n == 2 ? " Your other belt night went the same way." : " All " + n + " belt nights went the same way.") : " " + same + " of your " + n + " belt nights went this way.";
        return new LightData.J().n("v", 1).s("page", "asleep").s("title", LightBody.nightOf(s.bed, s.end, tz)).raw("ok", "true").s("head", way > 0 ? "Your T wave is more even late in your sleep" : way < 0 ? "Your T wave is less even late in your sleep" : "Your T wave is about as even early and late in sleep")
            .s("note", "First 1.5 hours of sleep: " + balance(s.bal[0]) + ". Last 1.5 hours: " + balance(s.bal[1]) + "." + more + " The T wave is your heart recovering after each beat.").raw("w", b.append(']').toString()).raw("h", k.append(']').toString()).a("d", d.toArray(new String[0])).n("ms0", 1000 * G0).n("step", 1000 * GS)
            .sheet(new String[][] {
                { "Blue", "The rise of the T wave, from half its height to its top." }, { "Rose", "The fall, from the top back to half its height." }, { "The number", "Rise time over fall time. 1 means both take as long." }, { "Grey", "The first hour of sleep, to compare with." },
                { "First, last", "From your newest belt night with three hours of sleep: the middle value of its 5-minute averages. The slider goes hour by hour from falling asleep; an hour without enough clean beats is left out." },
                { "More even", "Said when the two sides get at least 5 % closer to each other." },
                { "Height", "The height changes too, but the belt and the way you lie change it as well, so no number is given for it." },
                { "Left out", "Time awake, movement, uneven gaps. The strap tells when you were asleep." },
                { "Keep in mind", "Why it changes is not known here: slower heart, deeper rest and position can all play a part. It says nothing about your health." } }).end();
    }
}
