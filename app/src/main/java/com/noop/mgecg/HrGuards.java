package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (HALFTWIN) every second beat very small: a small copy of the beat in the middle of the average gap hides the halved rate too.      // 0.155.0 HALFTWIN
// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) FASTPART checks only pieces with electrode contact, so a lifted finger is no longer called very fast. Nothing changes where there is contact.
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) strips the beat finder can read as an ordinary heart while they are not (HALFRATE, FASTPART, FASTREST) and QTMAX. (KEEPAF) an AF-like word is never taken away. Pure Java, no Android.

import java.util.Arrays;
import java.util.List;

/** Checks made on the whole record after the analysis. When one fires, the heart rate, HRV, rhythm word and QT are not shown.
 *  Not a diagnosis: the words only say that the numbers cannot be trusted and what to do. */
final class HrGuards {
    private HrGuards() { }

    static final boolean ON = true;
    /** HALFRATE: middle share of sharp energy halfway between two beats (0 = none, 1 = as sharp as a beat). */
    static final double HALF_MAX = 0.6;
    /** SLOWHALF: at a shown rate this low the gaps are too long for HALFRATE (over 1.48 s); a smaller sharp wave halfway is then enough to doubt the count (a run with every second beat at 45 % height read 35 for 70). */
    static final double SLOW_HR = 45, SLOW_HALF_MAX = 0.35;
    static final int GAP_MAX = 740, SLOW_GAP_MAX = 1500;
    /** FASTREST: an even rhythm this fast is not called Regular unless the person has just been active. */
    static final double FAST_REST = 120;
    /** FASTPART: one 8 s piece that is busy (share of samples over 0.2 of its peak), repeats at this rate and at this self-match height. */
    static final double PART_BUSY = 0.55, PART_RATE = 150, PART_MATCH = 0.3;
    static final int PART_SKIP_S = 13;      // the strap's settling seconds
    /** QTMAX: a QT longer than this share of the beat gap is a T wave found in the wrong beat. */
    static final double QT_MAX_SHARE = 0.9;

    static final String T_HALF = "Something as sharp as a heartbeat sits halfway between the beats, so the rate could be half of the real one and is not shown. Hold still and repeat. If you feel unwell, faint or short of breath, get medical help now.";
    static final String T_PART = "Part of this record is very fast and has no quiet stretch between beats. Movement can cause this. Hold still and repeat. If you feel unwell, faint or short of breath, get medical help now.";
    static final String T_REST = "The beats are even but fast, 120 a minute or more. That is usual during and just after exercise, not at rest. Rest for ten minutes and repeat. If you feel unwell, faint or short of breath, get medical help now.";

    /** Exercise check for FASTREST, to be set by the app: was the person active in the ten minutes before this time (Unix seconds)? null = not known, treated as at rest. */
    interface Active { boolean before(long unixS); }
    static volatile Active activity;
    private static boolean active(List<byte[]> recs) {
        Active a = activity;
        if (a == null) return false;
        for (byte[] f : recs) if (f.length == 1584) {
            long t = (f[15] & 0xffL) | (f[16] & 0xffL) << 8 | (f[17] & 0xffL) << 16 | (f[18] & 0xffL) << 24;
            try { return a.before(t); } catch (RuntimeException e) { return false; }
        }
        return false;
    }

    /** Runs the checks and hides what cannot be trusted. Called once at the end of EcgR16Analyzer.analyse(). Everything that can fail comes first: when it throws, r is untouched and the
     *  reading stands as in the build before (the caller logs it, failed()). */
    static void apply(EcgR16Analyzer.Result r, List<byte[]> recs) {
        if (!ON || r == null || r.notHeart != null) return;
        String g = find(r, recs), was[] = g == null ? null : EcgReport.rhythmTile(r); double hr = g == null ? Double.NaN : EcgReport.reportHr(r);
        if (r.qt != null && r.qt.seg != null && r.qt.seg.qtOk && r.qt.beatsUsed < EcgIntervals.MIN_BEATS) {      // QTRULE: one minimum for the tile and the beat table
            r.qt.seg.qtOk = false; r.qt.seg.sqiWhy = r.qt.beatsUsed + " clean beats, it needs " + EcgIntervals.MIN_BEATS;
        }
        if (r.qt != null && r.qt.rrS > 0 && r.qt.qtMs > QT_MAX_SHARE * r.qt.rrS * 1000) noQt(r, W_LONG);      // QTMAX
        if (g == null) return;
        if (was[0].startsWith("AF-like")) keepAf(r, g, was); else hide(r, g);
        r.bandHr151 = hr;
    }

    /** The guard that fires, null = none. Reads only. */
    private static String find(EcgR16Analyzer.Result r, List<byte[]> recs) {
        if (SignalQuality.overMaxSamples(recs)) return null;      // over 20 minutes: not checked, as the signal quality
        double[] x = samples(recs);
        if (!Double.isNaN(r.hr) && half(x) > HALF_MAX) return T_HALF;      // no beats counted = no rate that could be half: the reading's own reason (no clean seconds, finger off) stays
        // was: if (r.hr <= SLOW_HR && half(x, SLOW_GAP_MAX) > SLOW_HALF_MAX) return T_HALF;      // 0.155.0 HALFTWIN (was)
        if (r.hr <= SLOW_HR && (half(x, SLOW_GAP_MAX) > SLOW_HALF_MAX || twin155(x))) return T_HALF;      // 0.155.0 HALFTWIN
        // was: if (fastPart(x, PART_SKIP_S)) return T_PART;      // 0.151.1 READFIX (was)
        if (fastPart(x, PART_SKIP_S, Contact1511.off(recs))) return T_PART;      // 0.151.1 READFIX
        return "Regular".equals(EcgReport.rhythmTile(r)[0]) && r.hr >= FAST_REST && !active(recs) ? T_REST : null;
    }

    // 0.155.0 GUARDLATE begin
    /** The word can turn "Regular" only after the early beats were checked on the trace: the even-but-fast rule once more. */
    static void again155(EcgR16Analyzer.Result r, long startUnix) {
        if (!ON || r == null || r.hrGuard != null || r.notHeart != null || !(r.hr >= FAST_REST) || !"Regular".equals(EcgReport.rhythmTile(r)[0])) return;
        Active a = activity; try { if (a != null && a.before(startUnix)) return; } catch (RuntimeException ignored) { }
        double hr = EcgReport.reportHr(r); hide(r, T_REST); r.bandHr151 = hr;
    }
    // 0.155.0 GUARDLATE end
    /** One app-log line when the checks themselves failed (no numbers of the reading in it). */
    static void failed(Throwable e, int records) {
        try { MainActivity.appLog("HR_GUARDS_FAILED records=" + records + " " + e.getClass().getSimpleName() + ": this reading was not checked, it stands as in the build before"); } catch (Throwable ignored) { }
    }

    /** KEEPAF: a fast or half-counted record whose word was AF-like keeps the word, its sentence and its colour; only the rate, HRV and QT go, and the guard's words are added. */
    static void keepAf(EcgR16Analyzer.Result r, String why, String[] was) {
        r.hrGuard = why; r.hr = Double.NaN; r.rmssd = Double.NaN; r.qtBands = new java.util.ArrayList<>();
        r.afKept151 = new String[] { was[0], was[1] + " " + why, was[2] };
        noQt(r, W_COUNT);
    }

    // ------------------------------------------------------------------ the saved report's head and the rhythm statement
    private static final String[] CODE = { "half", "part", "rest" }, TEXT = { T_HALF, T_PART, T_REST };
    /** The report's ecg-guard tag ("part/163": which guard, the rate it hid), only when one fired. */
    static String meta(EcgR16Analyzer.Result r) {
        if (r.notHeart != null) return "<meta name=\"ecg-guard\" content=\"heart/-\">";      // 0.155.0 NOTHEART
        for (int i = 0; i < CODE.length; i++) if (TEXT[i].equals(r.hrGuard))
            return "<meta name=\"ecg-guard\" content=\"" + CODE[i] + "/" + (r.bandHr151 == null || Double.isNaN(r.bandHr151) ? "-" : String.valueOf(Math.round(r.bandHr151))) + "\">";
        return "";
    }
    /** The guard's words from that tag, null when there is none. */
    static String textOf(String tag) {
        if (tag != null && tag.startsWith("heart")) return "This record could not be read as a heartbeat (a test signal, or a signal that is too small). If it was you, press steadily on the clasp and repeat the reading.";      // 0.155.0 NOTHEART
        if (tag != null) for (int i = 0; i < CODE.length; i++) if (tag.startsWith(CODE[i])) return TEXT[i];
        return null;
    }
    // was: static void into(RhythmStatement.Input in, EcgR16Analyzer.Result r) { in.guard151 = r.hrGuard; in.bandHr151 = r.bandHr151 == null ? Double.NaN : r.bandHr151; }      // 0.155.0 NOTHEART (was)
    static void into(RhythmStatement.Input in, EcgR16Analyzer.Result r) { in.guard151 = r.hrGuard != null ? r.hrGuard : r.notHeart; in.bandHr151 = r.bandHr151 == null ? Double.NaN : r.bandHr151; }      // 0.155.0 NOTHEART
    static void into(RhythmStatement.Input in, String tag) {
        in.guard151 = textOf(tag);
        if (in.guard151 != null) try { in.bandHr151 = Double.parseDouble(tag.substring(tag.indexOf('/') + 1)); } catch (NumberFormatException e) { in.bandHr151 = Double.NaN; }
    }

    /** No rate, HRV, rhythm word or QT: the reason goes to r.hrGuard (the rhythm tile shows it). */
    static void hide(EcgR16Analyzer.Result r, String why) {
        r.hrGuard = why; r.hr = Double.NaN; r.rmssd = Double.NaN;
        r.afState = AfScreen.INCONCLUSIVE; r.afLike = false; r.screenRun = false; r.dash = null; r.rhythm = null;
        if (r.af != null) { r.af.state = AfScreen.INCONCLUSIVE; r.af.dash = null; r.af.why = "the heart rate could not be trusted"; }
        r.qtBands = new java.util.ArrayList<>();
        noQt(r, W_COUNT);
        if (r.qt != null && r.qt.seg != null) { r.qt.seg.prOk = false; r.qt.seg.qrsOk = false; }      // the averaged beat may be built on the wrong tops
    }

    private static final String W_LONG = "it is longer than the gap between the beats allows", W_COUNT = "the heartbeats could not be counted safely";
    /** This QT was withheld here: no 'about N ms' beside 'not reliable' either. */
    static boolean noNumber(EcgIntervals.Result q) { return q != null && (W_LONG.equals(q.sqiVeto) || W_COUNT.equals(q.sqiVeto)); }
    private static void noQt(EcgR16Analyzer.Result r, String why) {
        if (r.qt == null) return;
        r.qt.sqiVeto = why;
        if (r.qt.status != EcgIntervals.Status.OK) r.qt.reason = why;      // its own reason can name the hidden rate
        if (r.qt.seg != null) { r.qt.seg.sqiWhy = why; r.qt.seg.qtOk = false; }
    }

    /** All samples in time order, microvolts, middle value taken off. */
    static double[] samples(List<byte[]> recs) {
        int n = 0;
        for (byte[] f : recs) if (f.length == 1584) n += Math.max(0, EcgWhoopSpec.r16Count(f));
        double[] x = new double[n];
        int k = 0; double uv = ScaleSetting.uv();
        for (byte[] f : recs) { if (f.length != 1584) continue; int c = EcgWhoopSpec.r16Count(f); for (int i = 0; i < c; i++) x[k++] = EcgWhoopSpec.r16Sample(f, i) * uv; }
        minusMedian(x);
        return x;
    }

    // ------------------------------------------------------------------ HALFRATE
    static final double[][] SOS_8_25 = {{0.0009951735615644866, 0.001990347123128973, 0.0009951735615644866, 1.0, -1.7777641691712147, 0.8063221045221779}, {1.0, 0.0, -1.0, 1.0, -1.773312968978885, 0.8551237088102586}, {1.0, -2.0, 1.0, 1.0, -1.9343336544726435, 0.945257912179653}};
    static final double[][] ZI_8_25 = {{0.13839495381764355, -0.11139816729645298}, {-0.13939012737920803, -0.13939012737920803}, {0.0, 0.0}};

    /** Middle value over the beat gaps (0.33 to 1.48 s) of sqrt(highest 8-25 Hz energy at 0.4 to 0.6 of the gap / the smaller beat's energy); 0 when 5 gaps or fewer, NaN under 8 beats. */
    static double half(double[] x) { return half(x, GAP_MAX); }
    static double half(double[] x, int maxGap) {
        int n = x.length;
        if (n < 1500) return Double.NaN;
        double[] y = filtfilt(x, SOS_8_25, ZI_8_25, 21), c = new double[n + 1], e = new double[n];
        for (int i = 0; i < n; i++) c[i + 1] = c[i] + y[i] * y[i];
        for (int i = 0; i < n; i++) e[i] = (c[Math.min(n, i + 15)] - c[Math.max(0, i - 15)]) / 30;
        int m = 0; double[] bm = new double[n / 750 + 1];
        for (int i = 0; i < n - 750; i += 750) { double v = 0; for (int j = i; j < i + 750; j++) v = Math.max(v, e[j]); bm[m++] = v; }
        double th = 0.3 * EcgR16Analyzer.medianOf(Arrays.copyOf(bm, m));
        int[] p = peaks(e, 0, n, 165);
        int k = 0; for (int q : p) if (e[q] > th) p[k++] = q;
        if (k < 8) return Double.NaN;
        double[] r = new double[k]; int nr = 0;
        for (int i = 1; i < k; i++) {
            int a = p[i - 1], d = p[i] - a;
            if (d < 165 || d > maxGap) continue;
            double v = 0; for (int j = a + (int) (0.4 * d); j < a + (int) (0.6 * d); j++) v = Math.max(v, e[j]);
            r[nr++] = Math.sqrt(v / Math.min(e[a], e[p[i]]));
        }
        return nr > 5 ? EcgR16Analyzer.medianOf(Arrays.copyOf(r, nr)) : 0;
    }

    // 0.155.0 HALFTWIN begin
    /** HALFTWIN: a small copy of the beat in the middle of the averaged gap: how alike (1 = the same shape) and how high against the beat. A replayed run with every second beat at a quarter of its height read 35 for 70. */
    static final double TWIN_LIKE = 0.85, TWIN_HIGH = 0.12;
    static boolean twin155(double[] x) { double[] t = twinOf155(x); return t[0] >= TWIN_LIKE && t[1] >= TWIN_HIGH; }
    /** {likeness, height share} of the best match of the average beat (8 to 25 Hz, 60 ms each side) near the middle of the average gap; {0, 0} with fewer than 8 gaps of a like length.
     *  The average is used, not single gaps: noise in one gap can look like anything, noise over many gaps goes away. A slow heart has nothing there: its T wave is over before 40 % of the gap. */
    static double[] twinOf155(double[] x) {
        int n = x.length, H = 30; double[] none = { 0, 0 };
        if (n < 1500) return none;
        double[] y = filtfilt(x, SOS_8_25, ZI_8_25, 21), c = new double[n + 1], e = new double[n];
        for (int i = 0; i < n; i++) c[i + 1] = c[i] + y[i] * y[i];
        for (int i = 0; i < n; i++) e[i] = (c[Math.min(n, i + 15)] - c[Math.max(0, i - 15)]) / 30;
        int m = 0; double[] bm = new double[n / 750 + 1];
        for (int i = 0; i < n - 750; i += 750) { double v = 0; for (int j = i; j < i + 750; j++) v = Math.max(v, e[j]); bm[m++] = v; }
        double th = 0.3 * EcgR16Analyzer.medianOf(Arrays.copyOf(bm, m));
        int[] p = peaks(e, 0, n, 165); int k = 0; for (int q : p) if (e[q] > th) p[k++] = q;
        double[] g = new double[Math.max(0, k)]; int ng = 0; for (int i = 1; i < k; i++) { int d = p[i] - p[i - 1]; if (d >= 165 && d <= SLOW_GAP_MAX) g[ng++] = d; }
        if (ng < 8) return none;
        double med = EcgR16Analyzer.medianOf(Arrays.copyOf(g, ng)); int W = (int) (0.1 * med) + H; double[] mid = new double[2 * W + 1], beat = new double[2 * H + 1]; int used = 0;
        for (int i = 1; i < k; i++) {
            int a = p[i - 1], d = p[i] - a, h = a + d / 2; if (Math.abs(d - med) > 0.1 * med || a < H || h - W < 0 || h + W >= n) continue;
            double big = 0; for (int j = h - W; j <= h + W; j++) big = Math.max(big, Math.abs(y[j])); if (big > 0.8 * Math.sqrt(2 * e[a])) continue;      // a jolt in this gap
            used++; for (int j = -W; j <= W; j++) mid[j + W] += y[h + j]; for (int j = -H; j <= H; j++) beat[j + H] += y[a + j];
        }
        if (used < 8) return none;
        double bb = 0; for (double v : beat) bb += v * v; double like = 0, high = 0;
        for (int s = 0; s + 2 * H < mid.length; s++) { double mm = 0, mb = 0; for (int j = 0; j <= 2 * H; j++) { mm += mid[s + j] * mid[s + j]; mb += mid[s + j] * beat[j]; } if (mm > 0 && mb / Math.sqrt(mm * bb) > like) { like = mb / Math.sqrt(mm * bb); high = mb / bb; } }
        return new double[] { like, high };
    }
    // 0.155.0 HALFTWIN end
    // ------------------------------------------------------------------ FASTPART
    static final double[][] SOS_1_20 = {{0.1906166000974976, 0.3812332001949952, 0.1906166000974976, 1.0, -0.42353116456830175, 0.2257098675420977}, {1.0, -2.0, 1.0, 1.0, -1.9115512375082104, 0.9156533004832735}};
    static final double[][] ZI_1_20 = {{0.7598778440499396, -0.02391937499052027}, {-0.9504944441474373, 0.9504944441474373}};

    /** True when any 8 s piece (one every 4 s, from skipS on) is busy, fast and repeats. */
    // was: static boolean fastPart(double[] x500, int skipS) {      // 0.151.1 READFIX (was)
    static boolean fastPart(double[] x500, int skipS) { return fastPart(x500, skipS, null); }      // 0.151.1 READFIX
    /** off: samples without electrode contact (Contact1511); a piece without contact for more than half of it is not checked. */      // 0.151.1 READFIX
    static boolean fastPart(double[] x500, int skipS, boolean[] off) {      // 0.151.1 READFIX
        double[] z = down5(x500);
        if (z.length < 500) return false;
        minusMedian(z);
        double[] y = filtfilt(z, SOS_1_20, ZI_1_20, 15);
        // was: if (y.length < 800) return skipS <= 0 && busyFast(y, 0, y.length);      // 0.151.1 READFIX (was)
        if (y.length < 800) return skipS <= 0 && !Contact1511.none(off, 0, y.length) && busyFast(y, 0, y.length);      // 0.151.1 READFIX
        // was: for (int s = 0; s + 800 <= y.length; s += 400) if (s >= skipS * 100 && busyFast(y, s, 800)) return true;      // 0.151.1 READFIX (was)
        for (int s = 0; s + 800 <= y.length; s += 400) if (s >= skipS * 100 && !Contact1511.none(off, s, 800) && busyFast(y, s, 800)) return true;      // 0.151.1 READFIX
        return false;
    }

    private static boolean busyFast(double[] y, int s, int n) {
        double[] bm = new double[n / 200 + 1]; int m = 0;
        for (int i = 0; i < n - 100; i += 200) { double v = 0; for (int j = i; j < Math.min(n, i + 200); j++) v = Math.max(v, Math.abs(y[s + j])); bm[m++] = v; }
        double sc = EcgR16Analyzer.medianOf(Arrays.copyOf(bm, m)) + 1e-9, mean = 0; int b = 0;
        for (int i = 0; i < n; i++) { if (Math.abs(y[s + i]) > 0.2 * sc) b++; mean += y[s + i]; }
        if (b / (double) n < PART_BUSY) return false;
        mean /= n;
        double c0 = 0; for (int i = 0; i < n; i++) c0 += (y[s + i] - mean) * (y[s + i] - mean);
        double[] c = new double[170];
        for (int l = 17; l < 170; l++) { double v = 0; for (int i = 0; i + l < n; i++) v += (y[s + i] - mean) * (y[s + i + l] - mean); c[l] = v / (c0 + 1e-9) / (1 - l / (double) n); }
        int[] p = peaks(c, 17, 170, 1);
        double top = 0; for (int q : p) top = Math.max(top, c[q]);
        if (top <= 0) return false;
        for (int q : p) if (c[q] >= 0.85 * top) return 6000.0 / q >= PART_RATE && c[q] >= PART_MATCH;
        return false;
    }

    // ------------------------------------------------------------------ small tools
    static void minusMedian(double[] x) { if (x.length == 0) return; double m = EcgR16Analyzer.medianOf(x); for (int i = 0; i < x.length; i++) x[i] -= m; }

    /** Every fifth sample after a 101-point low-pass (Kaiser 5.0, cut at 50 Hz); outside the record = 0. */
    static double[] down5(double[] x) {
        double[] h = new double[101]; double sum = 0;
        for (int i = 0; i < 101; i++) { double t = (i - 50) / 5.0, s = i == 50 ? 1 : Math.sin(Math.PI * t) / (Math.PI * t), u = (i - 50) / 50.0; h[i] = s * i0(5.0 * Math.sqrt(1 - u * u)); sum += h[i]; }
        double[] o = new double[(x.length + 4) / 5];
        for (int i = 0; i < o.length; i++) { double v = 0; for (int k = 0; k < 101; k++) { int j = 5 * i + 50 - k; if (j >= 0 && j < x.length) v += h[k] * x[j]; } o[i] = v / sum; }
        return o;
    }
    private static double i0(double x) { double s = 1, t = 1; for (int k = 1; k < 40; k++) { t *= (x / (2 * k)) * (x / (2 * k)); s += t; } return s; }

    /** Second-order sections forward and back with odd ends (as scipy sosfiltfilt). */
    static double[] filtfilt(double[] x, double[][] sos, double[][] zi, int pad) {
        int n = x.length; double[] e = new double[n + 2 * pad];
        for (int i = 0; i < pad; i++) { e[i] = 2 * x[0] - x[pad - i]; e[n + pad + i] = 2 * x[n - 1] - x[n - 2 - i]; }
        System.arraycopy(x, 0, e, pad, n);
        pass(e, sos, zi); flip(e); pass(e, sos, zi); flip(e);
        return Arrays.copyOfRange(e, pad, pad + n);
    }
    private static void pass(double[] e, double[][] sos, double[][] zi) {
        double x0 = e[0];
        for (int s = 0; s < sos.length; s++) {
            double[] c = sos[s]; double a = zi[s][0] * x0, b = zi[s][1] * x0;
            for (int i = 0; i < e.length; i++) { double u = e[i], v = c[0] * u + a; a = c[1] * u - c[4] * v + b; b = c[2] * u - c[5] * v; e[i] = v; }
        }
    }
    private static void flip(double[] e) { for (int i = 0, j = e.length - 1; i < j; i++, j--) { double t = e[i]; e[i] = e[j]; e[j] = t; } }

    /** Local tops of v[from, to) at least dist apart, the higher ones kept first. */
    static int[] peaks(double[] v, int from, int to, int dist) {
        int n = 0; int[] p = new int[(to - from) / 2 + 1];
        for (int i = from + 1; i < to - 1; i++) {
            if (!(v[i - 1] < v[i])) continue;
            int j = i; while (j + 1 < to - 1 && v[j + 1] == v[i]) j++;
            if (v[j + 1] < v[i]) { p[n++] = (i + j) / 2; }
            i = j;
        }
        p = Arrays.copyOf(p, n);
        if (dist <= 1) return p;
        Integer[] o = new Integer[n]; for (int i = 0; i < n; i++) o[i] = i;
        final int[] q = p; Arrays.sort(o, (a, b) -> Double.compare(v[q[b]], v[q[a]]));
        boolean[] out = new boolean[n]; int kept = 0;
        for (int i : o) { if (out[i]) continue; kept++;
            for (int k = i - 1; k >= 0 && p[i] - p[k] < dist; k--) out[k] = true;
            for (int k = i + 1; k < n && p[k] - p[i] < dist; k++) out[k] = true; }
        int[] r = new int[kept]; int k = 0; for (int i = 0; i < n; i++) if (!out[i]) r[k++] = p[i];
        return r;
    }
}
