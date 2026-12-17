package com.noop.mgecg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// FILE VERSION 0.143.0 (16 Dec 2026): NEW. STRAPS ON THE POLAR H10 (his words 16 Dec 21:57 'This needs to be incorporated into the app. What's the point of having multiple devices running if you can't see
// the benefits', 21:59 'And B also. Prepare the app for tests including all 3 mgs and h10'). A lead run's straps (one, two or three: A, B, C) are laid on copy A's own Polar H10 recording of the same minutes:
//  (1) the H10 rows of the run window are the ones LeadPull already cuts for the bundle (H10Slice.sliceDir over copy A's h10_ecg files, phone_ms,sample_time_ns,uV); time of a row = the first row's phone time +
//      its sample_time_ns from the first row (the H10's own clock, 130 Hz, steady inside a file);
//  (2) the H10 trace is band-passed 0.5-40 Hz zero-phase (2nd-order Butterworth high-pass and low-pass as RBJ biquads, run forward and backward, 2 s odd reflection at both ends);
//  (3) H10 beats: the 8-30 Hz band squared, a 60 ms moving average, peaks at least 0.4 s apart above a quarter of the 98th percentile; each beat's R apex = the largest deflection of the band-passed trace within
//      +-60 ms in the polarity most beats show, refined by a parabola through the apex sample and its two neighbours;
//  (4) clock: the anchor strap's clean R apex times (its packet's beatS on its own clock) are matched to the H10 apexes: the offset with the most pairs within 20 ms over +-10 s in 2 ms steps (round 0; a strap clock over an hour off: round the most common difference), then a straight line
//      (offset and rate) through the pairs within 40 ms; printed: pairs / strap beats, the spread of the pairs about the line (ms) and the clock rate (ppm, + = the H10's clock runs faster than the strap's);
//  (5) the H10's median beat: the band-passed H10 at 500 Hz (linear interpolation) around every paired H10 apex, the same samples before / after the apex as the strap leads' averaged beats (SixLead.Result.pre and
//      length), each beat's level taken from its first 80 ms, the median over the beats; its apex therefore sits on lead I's apex: the curves line up at the R wave BY CONSTRUCTION (both are each device's own
//      detected R); the shapes and sizes are measured, a timing difference of a few ms between devices is NOT (the card says so);
//  (6) the strip: every strap's own beat windows (the packet's windows: 400 ms before to 752 ms after each clean beat, as recorded) placed on the H10 clock through its offset against the anchor (SixLead /
//      LeadBridge, the same rule as SixLead's own beat check) and the line of (4); each window drawn from half way after the previous beat to half way before the next, its level from its first 80 ms.
// 0.143.0 independent review: (2) parse(buf, count) / of(buf, count, ...) read the ASCII bytes in place (no String of the whole slice, no copy of the buffer); (3) H10 gaps: the H10 rate = 1 / the median
// step between rows, the trace band-passed per gap-free stretch (split at a step over 0.5 s; a stretch under 2 s left at 0 and given no beats), beats found inside a stretch only, a median-beat window
// whose rows hold a step over 50 ms left out; (4) the clock search, when the +-10 s round gives under MIN_PAIRS or under half the strap beats, is run again round the most common difference and the round
// with more pairs kept; (10) a rate over 1000 ppm (offset only) is marked: Fit.rateFitted false, ppm NaN, the card says 'clock rate not fitted'.
// Pure Java 8, no Android classes (tested off the phone, LeadH10Test). Research display, not a diagnosis. Nothing is stored or sent.
final class LeadH10 {
    private LeadH10() {}

    static final double LO_HZ = 0.5, HI_HZ = 40.0, SEARCH_S = 10.0, STEP_S = 0.002, NEAR_S = 0.020, PAIR_S = 0.040;
    static final double GAP_S = 0.5, MIN_SEG_S = 2.0, WIN_STEP_S = 0.050;      // review 3: a gap splits the filter / beat search; a shorter stretch is not filtered; a median-beat window allows steps up to 50 ms
    static final int FS = 500;
    static final int MIN_PAIRS = 10;

    /** The line that puts the anchor strap's clock on the H10's: tH10 = k x tStrap + b (both in seconds). rateFitted false = the rate came out over 1000 ppm and only the offset is used (k = 1, ppm NaN). */
    static final class Fit {
        boolean ok; double k = 1.0, b = 0.0, sdMs = Double.NaN, ppm = Double.NaN; int pairs, of; boolean rateFitted = true;
        double h10(double tStrap) { return k * tStrap + b; }
    }

    static final class Result {
        boolean ok; String why = "";
        double fsH = Double.NaN; int h10Beats;
        final Fit fit = new Fit();
        float[] avg; int pre, len, avgBeats; double rUv = Double.NaN; int sign = 1;
        double[] t; float[] bp; double[] rH;      // the H10 rows' times (s, H10 clock), the band-passed trace (uV), the R apex times
    }

    /** One strap of the strip: its letter, its lead name, its beat times on the H10 clock (s) and its windows (uV as recorded, winPre samples before each apex, FS Hz). */
    static final class Lane {
        String letter = "", lead = ""; double[] at = new double[0]; float[][] win = new float[0][]; int winPre;
    }

    // ------------------------------------------------------------------ the slice rows
    /** The slice CSV (header phone_ms,sample_time_ns,uV, then rows); returns {double[] t (s), float[] uV} or null when fewer than 2 rows. Bad lines are skipped. */
    static Object[] parse(byte[] csv) { return csv == null ? null : parse(csv, csv.length); }

    /** Review 2: the same, over the first count bytes of buf (a ByteArrayOutputStream's buffer as it stands), read in place: no String of the slice and no copy. */
    static Object[] parse(byte[] buf, int count) {
        if (buf == null) return null;
        int end = Math.min(Math.max(0, count), buf.length);
        if (end == 0) return null;
        int n0 = 0; for (int i = 0; i < end; i++) if (buf[i] == '\n') n0++;
        double[] t = new double[n0 + 1]; float[] v = new float[n0 + 1]; int n = 0;
        long ms0 = Long.MIN_VALUE, ns0 = 0L; long prevNs = Long.MIN_VALUE;
        long[] lv = new long[1]; float[] fv = new float[1];
        int st = 0;
        while (st < end) {
            int e = st; while (e < end && buf[e] != '\n') e++;
            int c1 = -1, c2 = -1;
            for (int i = st; i < e; i++) if (buf[i] == ',') { if (c1 < 0) c1 = i; else { c2 = i; break; } }
            if (c1 > st && c2 > c1 && longAt(buf, st, c1, lv)) {
                long ms = lv[0];
                if (longAt(buf, c1 + 1, c2, lv) && floatAt(buf, c2 + 1, e, fv)) {
                    long ns = lv[0]; float uv = fv[0];
                    if (ms0 == Long.MIN_VALUE) { ms0 = ms; ns0 = ns; }
                    if (ns > prevNs && !Float.isNaN(uv) && !Float.isInfinite(uv)) {
                        t[n] = ms0 / 1000.0 + (ns - ns0) / 1e9; v[n] = uv; n++; prevNs = ns;
                    }
                }
            }
            st = e + 1;
        }
        if (n < 2) return null;
        return new Object[] { Arrays.copyOf(t, n), Arrays.copyOf(v, n) };
    }

    private static final double[] P10 = { 1, 1e1, 1e2, 1e3, 1e4, 1e5, 1e6, 1e7, 1e8 };

    /** = Long.parseLong(the bytes a..e trimmed) without a String; false where that would throw (over 18 digits: Long.parseLong itself). */
    private static boolean longAt(byte[] b, int a, int e, long[] out) {
        while (a < e && (b[a] & 0xff) <= ' ') a++;
        while (e > a && (b[e - 1] & 0xff) <= ' ') e--;
        if (a >= e) return false;
        int i = a; boolean neg = false;
        if (b[i] == '-' || b[i] == '+') { neg = b[i] == '-'; i++; }
        if (i >= e) return false;
        if (e - i > 18) { try { out[0] = Long.parseLong(new String(b, a, e - a, StandardCharsets.US_ASCII)); return true; } catch (NumberFormatException x) { return false; } }
        long v = 0;
        for (; i < e; i++) { int d = b[i] - '0'; if (d < 0 || d > 9) return false; v = v * 10 + d; }
        out[0] = neg ? -v : v; return true;
    }

    /** = Float.parseFloat(the bytes a..e trimmed) without a String for a plain decimal (sign, at most 9 digits, at most 8 after the point: m / 10^f in double is close enough that the cast to float
     *  rounds as Float.parseFloat does); anything else (exponent, NaN, more digits) goes through Float.parseFloat on that field alone. False where Float.parseFloat would throw. */
    private static boolean floatAt(byte[] b, int a, int e, float[] out) {
        while (a < e && (b[a] & 0xff) <= ' ') a++;
        while (e > a && (b[e - 1] & 0xff) <= ' ') e--;
        if (a >= e) return false;
        int i = a; boolean neg = false;
        if (b[i] == '-' || b[i] == '+') { neg = b[i] == '-'; i++; }
        long m = 0; int nd = 0, nf = -1; boolean plain = true;
        for (; i < e; i++) {
            int c = b[i];
            if (c >= '0' && c <= '9') { m = m * 10 + (c - '0'); nd++; if (nf >= 0) nf++; if (nd > 9) { plain = false; break; } }
            else if (c == '.' && nf < 0) nf = 0;
            else { plain = false; break; }
        }
        if (plain && nd == 0) return false;      // "-", ".", "+." : Float.parseFloat throws
        if (plain && nf <= 8) { double v = nf > 0 ? m / P10[nf] : (double) m; out[0] = (float) (neg ? -v : v); return true; }
        try { out[0] = Float.parseFloat(new String(b, a, e - a, StandardCharsets.US_ASCII)); return true; } catch (NumberFormatException x) { return false; }
    }

    // ------------------------------------------------------------------ gaps (review 3)
    /** The H10's rate: 1 / the median step between rows (a dropout does not lower it); NaN when under 2 rows or no positive step. */
    static double rate(double[] t) {
        if (t == null || t.length < 2) return Double.NaN;
        double[] d = new double[t.length - 1]; for (int i = 1; i < t.length; i++) d[i - 1] = t[i] - t[i - 1];
        double m = median(d); return m > 0 ? 1.0 / m : Double.NaN;
    }

    /** The gap-free stretches of t as {from0, to0, from1, to1, ...} (to exclusive), split where a step exceeds GAP_S. */
    static int[] segments(double[] t) {
        int n = t == null ? 0 : t.length; if (n == 0) return new int[0];
        int c = 1; for (int i = 1; i < n; i++) if (t[i] - t[i - 1] > GAP_S) c++;
        int[] s = new int[2 * c]; int q = 0; s[q++] = 0;
        for (int i = 1; i < n; i++) if (t[i] - t[i - 1] > GAP_S) { s[q++] = i; s[q++] = i; }
        s[q] = n; return s;
    }

    private static boolean longEnough(double[] t, int a, int b) { return b - a >= 2 && t[b - 1] - t[a] >= MIN_SEG_S; }

    /** bandpass() run on each gap-free stretch of t on its own (no filter across a gap); a stretch under 2 s is left at 0. A null or mismatched t: the whole trace in one. */
    static float[] bandpassSegments(double[] t, float[] x, double fs, double lo, double hi) {
        if (x == null || t == null || t.length != x.length) return bandpass(x, fs, lo, hi);
        int[] sg = segments(t); float[] out = new float[x.length];
        for (int q = 0; q < sg.length; q += 2) {
            int a = sg[q], b = sg[q + 1];
            if (!longEnough(t, a, b)) continue;
            float[] y = a == 0 && b == x.length ? bandpass(x, fs, lo, hi) : bandpass(Arrays.copyOfRange(x, a, b), fs, lo, hi);
            System.arraycopy(y, 0, out, a, b - a);
        }
        return out;
    }

    /** True when the rows that a window from..to (s) is interpolated from hold a step over maxStep (s). */
    private static boolean stepInside(double[] t, double from, double to, double maxStep) {
        int a = Arrays.binarySearch(t, from); if (a < 0) a = Math.max(0, -a - 2);
        int b = Arrays.binarySearch(t, to); if (b < 0) b = Math.min(t.length - 1, -b - 1);
        for (int k = a; k < b; k++) if (t[k + 1] - t[k] > maxStep) return true;
        return false;
    }

    // ------------------------------------------------------------------ filters
    private static double[] biquad(boolean high, double f0, double fs) {
        double w0 = 2 * Math.PI * f0 / fs, c = Math.cos(w0), al = Math.sin(w0) / (2 * Math.sqrt(0.5));
        double a0 = 1 + al;
        double b0 = high ? (1 + c) / 2 : (1 - c) / 2, b1 = high ? -(1 + c) : (1 - c), b2 = b0;
        return new double[] { b0 / a0, b1 / a0, b2 / a0, -2 * c / a0, (1 - al) / a0 };
    }

    private static void run(double[] x, double[] q) {
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        if (x.length > 0) {      // start at rest on the first value (a step from 0 would ring)
            double g = (q[0] + q[1] + q[2]) / (1 + q[3] + q[4]);
            x1 = x2 = x[0]; y1 = y2 = Double.isNaN(g) || Double.isInfinite(g) ? 0 : g * x[0];
        }
        for (int i = 0; i < x.length; i++) {
            double y = q[0] * x[i] + q[1] * x1 + q[2] * x2 - q[3] * y1 - q[4] * y2;
            x2 = x1; x1 = x[i]; y2 = y1; y1 = y; x[i] = y;
        }
    }

    /** Zero-phase band-pass lo..hi Hz (lo <= 0: no high-pass; hi >= fs / 2: no low-pass); never throws; a null or empty input gives an empty array. */
    static float[] bandpass(float[] x, double fs, double lo, double hi) {
        if (x == null || x.length == 0) return new float[0];
        int n = x.length, pad = Math.min(n - 1, (int) Math.round(2 * fs));
        double[] w = new double[n + 2 * pad];
        for (int i = 0; i < pad; i++) { w[pad - 1 - i] = 2.0 * x[0] - x[i + 1]; w[pad + n + i] = 2.0 * x[n - 1] - x[n - 2 - i]; }
        for (int i = 0; i < n; i++) w[pad + i] = x[i];
        List<double[]> st = new ArrayList<>();
        if (lo > 0) st.add(biquad(true, lo, fs));
        if (hi > 0 && hi < fs / 2) st.add(biquad(false, hi, fs));
        for (double[] q : st) { run(w, q); reverse(w); run(w, q); reverse(w); }
        float[] out = new float[n]; for (int i = 0; i < n; i++) out[i] = (float) w[pad + i];
        return out;
    }

    private static void reverse(double[] w) { for (int i = 0, j = w.length - 1; i < j; i++, j--) { double t = w[i]; w[i] = w[j]; w[j] = t; } }

    // ------------------------------------------------------------------ H10 beats
    /** R apex times (s) of the band-passed trace bp (times t, rate fs); r[0] = the polarity used (+1 / -1) is returned in sign[0] when sign is not null. */
    static double[] apexes(double[] t, float[] raw, float[] bp, double fs, int[] sign) {
        int n = t == null ? 0 : t.length;
        if (n < 10 || bp == null || bp.length != n || raw == null || raw.length != n) return new double[0];
        // review 3: every step below runs inside one gap-free stretch of t (no filter, mean, peak spacing or apex search across a gap); a stretch under 2 s gives no beats. One stretch = as before.
        int[] sgs = segments(t); boolean[] use = new boolean[sgs.length / 2]; int nUse = 0;
        for (int q = 0; q < use.length; q++) if (use[q] = longEnough(t, sgs[2 * q], sgs[2 * q + 1])) nUse += sgs[2 * q + 1] - sgs[2 * q];
        if (nUse == 0) return new double[0];
        float[] band = bandpassSegments(t, raw, fs, 8.0, Math.min(30.0, fs / 2 - 1));
        int w = Math.max(1, (int) Math.round(0.06 * fs));
        double[] e = new double[n];
        double[] sq = new double[n]; for (int i = 0; i < n; i++) sq[i] = (double) band[i] * band[i];
        int half = w / 2; double[] ec = new double[n]; double[] srt = new double[nUse]; int ns = 0;
        for (int q = 0; q < use.length; q++) {
            if (!use[q]) continue;
            int a = sgs[2 * q], b = sgs[2 * q + 1]; double acc = 0;
            for (int i = a; i < b; i++) { acc += sq[i]; if (i - a >= w) acc -= sq[i - w]; e[i] = acc / w; }
            for (int i = a; i < b; i++) { ec[i] = e[Math.min(b - 1, i + half)]; srt[ns++] = ec[i]; }      // centre the trailing mean
        }
        Arrays.sort(srt); double thr = 0.25 * srt[(int) Math.min(nUse - 1, Math.floor(0.98 * (nUse - 1)))];
        int dist = (int) Math.round(0.4 * fs); boolean[] taken = new boolean[n]; List<Integer> kept = new ArrayList<>(); List<int[]> span = new ArrayList<>();
        final double[] ecF = ec;
        for (int q = 0; q < use.length; q++) {
            if (!use[q]) continue;
            int a = sgs[2 * q], b = sgs[2 * q + 1];
            List<Integer> cand = new ArrayList<>();
            for (int i = a + 1; i < b - 1; i++) if (ec[i] > thr && ec[i] >= ec[i - 1] && ec[i] > ec[i + 1]) cand.add(i);
            // the highest peaks first, none within 0.4 s of a kept one (scipy's 'distance' rule)
            Integer[] ord = cand.toArray(new Integer[0]);
            Arrays.sort(ord, (p, z) -> Double.compare(ecF[z], ecF[p]));
            List<Integer> k1 = new ArrayList<>();
            for (int i : ord) {
                boolean near = false; for (int k = Math.max(a, i - dist); k <= Math.min(b - 1, i + dist); k++) if (taken[k]) { near = true; break; }
                if (!near) { taken[i] = true; k1.add(i); }
            }
            java.util.Collections.sort(k1);
            int[] ab = { a, b }; for (int c : k1) { kept.add(c); span.add(ab); }
        }
        int r = (int) Math.round(0.06 * fs);
        double[] mx = new double[kept.size()], mn = new double[kept.size()];
        for (int q = 0; q < kept.size(); q++) {
            int c = kept.get(q), a = span.get(q)[0], b = span.get(q)[1]; double hi = -1e18, lo = 1e18;
            for (int k = Math.max(a, c - r); k <= Math.min(b - 1, c + r); k++) { hi = Math.max(hi, bp[k]); lo = Math.min(lo, bp[k]); }
            mx[q] = hi; mn[q] = -lo;
        }
        int sg = median(mx) >= median(mn) ? 1 : -1;
        if (sign != null && sign.length > 0) sign[0] = sg;
        double[] out = new double[kept.size()]; int m = 0;
        for (int q = 0; q < kept.size(); q++) {
            int c = kept.get(q), a = span.get(q)[0], b = span.get(q)[1];
            int best = -1; double bv = -1e18;
            for (int k = Math.max(a + 1, c - r); k <= Math.min(b - 2, c + r); k++) { double v = sg * bp[k]; if (v > bv) { bv = v; best = k; } }
            if (best < a + 1) continue;
            double y0 = sg * bp[best - 1], y1 = sg * bp[best], y2 = sg * bp[best + 1], den = y0 - 2 * y1 + y2;
            double d = den == 0 ? 0 : 0.5 * (y0 - y2) / den; if (d > 0.5) d = 0.5; if (d < -0.5) d = -0.5;
            double tb = t[best] + d * (d >= 0 ? t[best + 1] - t[best] : t[best] - t[best - 1]);
            out[m++] = tb;
        }
        return Arrays.copyOf(out, m);
    }

    static double median(double[] x) {
        if (x == null || x.length == 0) return Double.NaN;
        double[] s = x.clone(); Arrays.sort(s); int n = s.length; return n % 2 == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]);
    }

    // ------------------------------------------------------------------ the clock line
    private static int nearest(double[] ref, double x) {
        int j = Arrays.binarySearch(ref, x); if (j >= 0) return j;
        j = -j - 1; if (j <= 0) return 0; if (j >= ref.length) return ref.length - 1;
        return x - ref[j - 1] <= ref[j] - x ? j - 1 : j;
    }

    /** The most common difference ref - x (s) in 20 ms bins, a bin counted with its two neighbours; at most ~4 million differences (x thinned when longer). */
    private static double vote(double[] ref, double[] x) {
        int stride = Math.max(1, (int) Math.ceil((double) ref.length * x.length / 4e6));
        java.util.HashMap<Long, Integer> h = new java.util.HashMap<>();
        double x0 = x[0];
        for (int i = 0; i < x.length; i += stride) for (double rj : ref) { long q = Math.round(((rj - x0) - (x[i] - x0)) / NEAR_S); Integer c = h.get(q); h.put(q, c == null ? 1 : c + 1); }
        long bestQ = 0; int bestC = -1;
        for (java.util.Map.Entry<Long, Integer> e : h.entrySet()) {
            long q = e.getKey(); Integer a = h.get(q - 1), b = h.get(q + 1);
            int c = e.getValue() + (a == null ? 0 : a) + (b == null ? 0 : b);
            if (c > bestC || (c == bestC && q < bestQ)) { bestC = c; bestQ = q; }
        }
        return bestQ * NEAR_S;
    }

    /** Puts the strap beat times x (s, strap clock, ascending) on the H10 apex times ref (s, ascending). Never throws. */
    static Fit fit(double[] ref, double[] x) {
        Fit f = new Fit(); f.of = x == null ? 0 : x.length;
        if (ref == null || x == null || ref.length < MIN_PAIRS || x.length < MIN_PAIRS) return f;
        double x0 = x[0], r0 = ref[0];
        double base = r0 - x0;      // the straps' clock and the H10's phone-anchored time agree within seconds (real runs of 16 Dec: 0.0 to 0.4 s), so the search is centred on 0
        // far clocks (a strap clock not set): the first beats are no centre (the slice starts 30 s before the run), so the centre is the most common H10-minus-strap difference (20 ms bins)
        double guess = Math.abs(base) < 3600 ? 0 : vote(ref, x);
        double[] sr = search(ref, x, guess);
        // review 4: a strap clock 10 s to 1 h off (or a poor round): search again round the most common difference and keep the round with more pairs
        if (sr[0] < MIN_PAIRS || sr[0] < 0.5 * x.length) {
            double v = Math.abs(base) < 3600 ? vote(ref, x) : guess;
            if (v != guess) { double[] s2 = search(ref, x, v); if (s2[0] > sr[0] || (s2[0] == sr[0] && s2[2] < sr[2])) sr = s2; }
        }
        int bestC = (int) sr[0]; double bestD = sr[1];
        if (bestC < MIN_PAIRS) return f;
        double[] px = new double[x.length], py = new double[x.length]; int m = 0;
        for (double xi : x) { double y = xi + bestD; double rr = ref[nearest(ref, y)]; if (Math.abs(rr - y) <= PAIR_S) { px[m] = xi; py[m] = rr; m++; } }
        if (m < MIN_PAIRS) return f;
        double mx = 0, my = 0; for (int i = 0; i < m; i++) { mx += px[i] - x0; my += py[i] - x0; } mx /= m; my /= m;
        double sxx = 0, sxy = 0; for (int i = 0; i < m; i++) { double a = px[i] - x0 - mx, b = py[i] - x0 - my; sxx += a * a; sxy += a * b; }
        double k = sxx > 0 ? sxy / sxx : 1.0;
        boolean rated = Math.abs(k - 1) < 1e-3;
        if (!rated) k = 1.0;      // more than 1000 ppm is not a clock rate: keep the offset only (review 10: marked, ppm NaN)
        double b = x0 + my - k * (x0 + mx);
        double ss = 0; for (int i = 0; i < m; i++) { double res = py[i] - (k * px[i] + b); ss += res * res; }
        f.k = k; f.b = b; f.pairs = m; f.sdMs = m > 1 ? Math.sqrt(ss / (m - 1)) * 1000.0 : Double.NaN; f.ppm = rated ? (k - 1) * 1e6 : Double.NaN; f.rateFitted = rated;
        f.ok = m >= Math.max(MIN_PAIRS, (int) Math.ceil(0.5 * x.length));
        return f;
    }

    /** One +-SEARCH_S round in STEP_S steps round centre: {pairs within NEAR_S, offset (s), sum of their distances}. */
    private static double[] search(double[] ref, double[] x, double centre) {
        int bestC = -1; double bestD = 0, bestS = 1e18;
        int steps = (int) Math.round(2 * SEARCH_S / STEP_S);
        for (int s = 0; s <= steps; s++) {
            double d = centre - SEARCH_S + s * STEP_S; int c = 0; double sum = 0;
            for (double xi : x) { double y = xi + d; double r = Math.abs(ref[nearest(ref, y)] - y); if (r <= NEAR_S) { c++; sum += r; } }
            if (c > bestC || (c == bestC && sum < bestS)) { bestC = c; bestD = d; bestS = sum; }
        }
        return new double[] { bestC, bestD, bestS };
    }

    // ------------------------------------------------------------------ the median beat
    private static double interp(double[] t, float[] y, double x) {
        int j = Arrays.binarySearch(t, x);
        if (j >= 0) return y[j];
        j = -j - 1; if (j <= 0 || j >= t.length) return Double.NaN;
        double f = (x - t[j - 1]) / (t[j] - t[j - 1]); return y[j - 1] + f * (y[j] - y[j - 1]);
    }

    /** The median beat (FS Hz, pre samples before each time in at, len samples) of y over the times at; level from the first 40 samples (80 ms) of each beat; null when no beat fits. */
    static float[] median(double[] t, float[] y, double[] at, int pre, int len, int[] used) {
        if (t == null || y == null || at == null || at.length == 0 || len <= 0 || pre < 0 || pre >= len) return null;
        List<double[]> seg = new ArrayList<>();
        int lv = Math.min(40, len);
        for (double c : at) {
            if (stepInside(t, c - pre / (double) FS, c + (len - 1 - pre) / (double) FS, WIN_STEP_S)) continue;      // review 3: no window interpolated across a dropout (a row step over 50 ms)
            double[] w = new double[len]; boolean ok = true;
            for (int j = 0; j < len; j++) { double v = interp(t, y, c + (j - pre) / (double) FS); if (Double.isNaN(v)) { ok = false; break; } w[j] = v; }
            if (!ok) continue;
            double[] l = Arrays.copyOf(w, lv); double base = median(l);
            for (int j = 0; j < len; j++) w[j] -= base;
            seg.add(w);
        }
        if (used != null && used.length > 0) used[0] = seg.size();
        if (seg.isEmpty()) return null;
        float[] out = new float[len]; double[] col = new double[seg.size()];
        for (int j = 0; j < len; j++) { for (int q = 0; q < seg.size(); q++) col[q] = seg.get(q)[j]; out[j] = (float) median(col); }
        return out;
    }

    // ------------------------------------------------------------------ the whole step
    /** The H10 against the anchor strap: csv = the slice of the run window, anchor = the anchor packet's clean R apex times ABSOLUTE on its clock (strapStart + beatS), pre / len = the leads' averaged-beat layout. */
    static Result of(byte[] csv, double[] anchor, int pre, int len) { return of(csv, csv == null ? 0 : csv.length, anchor, pre, len); }

    /** Review 2: the same over the first count bytes of buf (e.g. a ByteArrayOutputStream subclass's buf / count), read in place. */
    static Result of(byte[] buf, int count, double[] anchor, int pre, int len) {
        Result r = new Result(); r.pre = pre; r.len = len;
        try {
            Object[] p = parse(buf, count);
            if (p == null) { r.why = "no H10 rows in the run's minutes"; return r; }
            double[] t = (double[]) p[0]; float[] uv = (float[]) p[1];
            double span = t[t.length - 1] - t[0];
            if (span < 10) { r.why = "the H10 covers only " + Math.round(span) + " s of the run"; return r; }
            r.fsH = rate(t);      // review 3: the median row step, so a dropout does not lower the rate
            if (!(r.fsH > 0) || Double.isInfinite(r.fsH)) { r.why = "the H10's sample times are not usable"; return r; }
            r.t = t; r.bp = bandpassSegments(t, uv, r.fsH, LO_HZ, Math.min(HI_HZ, r.fsH / 2 - 1));
            int[] sg = { 1 };
            r.rH = apexes(t, uv, r.bp, r.fsH, sg); r.sign = sg[0]; r.h10Beats = r.rH.length;
            if (anchor == null || anchor.length < MIN_PAIRS) { r.why = "the strap has too few clean beats"; return r; }
            double[] a = new double[anchor.length]; int na = 0; for (double v : anchor) if (!Double.isNaN(v) && !Double.isInfinite(v)) a[na++] = v;      // a NaN would break the binary searches
            a = Arrays.copyOf(a, na); Arrays.sort(a);
            if (na < MIN_PAIRS) { r.why = "the strap has too few clean beats"; return r; }
            Fit f = fit(r.rH, a);
            r.fit.ok = f.ok; r.fit.k = f.k; r.fit.b = f.b; r.fit.sdMs = f.sdMs; r.fit.ppm = f.ppm; r.fit.pairs = f.pairs; r.fit.of = f.of; r.fit.rateFitted = f.rateFitted;
            if (!f.ok) { r.why = f.pairs < MIN_PAIRS ? "the strap's beats and the H10's do not match (not the same minutes, or the H10 was off)" : "only " + f.pairs + " of " + f.of + " strap beats match an H10 beat"; return r; }
            List<Double> paired = new ArrayList<>();
            for (double ai : a) { double y = f.h10(ai); int j = nearest(r.rH, y); if (Math.abs(r.rH[j] - y) <= PAIR_S) paired.add(r.rH[j]); }
            double[] at = new double[paired.size()]; for (int i = 0; i < at.length; i++) at[i] = paired.get(i);
            int[] used = { 0 };
            r.avg = median(t, r.bp, at, pre, len, used); r.avgBeats = used[0];
            if (r.avg == null) { r.why = "no whole H10 beat inside the recording"; return r; }
            int w = Math.round(0.06f * FS); double best = 0; for (int j = Math.max(0, pre - w); j <= Math.min(len - 1, pre + w); j++) if (Math.abs(r.avg[j]) > Math.abs(best)) best = r.avg[j];
            r.rUv = best;
            r.ok = true;
        } catch (Throwable e) { r.ok = false; r.why = "could not work it out (" + e.getClass().getSimpleName() + ")"; }
        return r;
    }

    /** A strap's lane of the strip: its packet's windows at its beat times, put on the anchor clock by offMs (SixLead.matchClocks' offset of this packet against the anchor; 0 for the anchor) and on the H10 by f. */
    static Lane lane(String letter, String lead, LeadPacket p, double offMs, Fit f) { return lane(letter, lead, p, offMs, f, false); }

    /** 0.143.0 review 1: flip = true draws the windows sign-inverted (a strap recorded as minus a lead, SixLead.leadOf(role) starting with '-'), so the strip shows the lead its label names, as the overlay does. */
    static Lane lane(String letter, String lead, LeadPacket p, double offMs, Fit f, boolean flip) {
        Lane l = new Lane(); l.letter = letter == null ? "" : letter; l.lead = lead == null ? "" : lead;
        if (p == null || f == null || !f.ok || Double.isNaN(offMs) || p.beatS == null) return l;
        float[][] w; try { w = p.windows(); } catch (Throwable e) { w = null; }
        if (w == null || w.length == 0) return l;
        int n = Math.min(w.length, p.beatS.length);
        l.at = new double[n]; l.win = new float[n][]; l.winPre = p.winPre;
        for (int i = 0; i < n; i++) {
            l.at[i] = f.h10(p.strapStart + p.beatS[i] - offMs / 1000.0);
            if (flip && w[i] != null) { float[] q = new float[w[i].length]; for (int j = 0; j < q.length; j++) q[j] = -w[i][j]; l.win[i] = q; } else l.win[i] = w[i];
        }
        return l;
    }

    /** The points of one lane inside [t0, t1] (H10 clock s) as {x s from t0, y uV} pairs, each window from half way after the previous beat to half way before the next, level from its first 80 ms; NaN breaks a gap. */
    static float[] lanePoints(Lane l, double t0, double t1) {
        if (l == null || l.at.length == 0) return new float[0];
        List<Float> out = new ArrayList<>();
        for (int i = 0; i < l.at.length; i++) {
            float[] w = l.win[i]; if (w == null || w.length == 0) continue;
            double c = l.at[i], from = i > 0 && c - l.at[i - 1] < 2.0 ? (l.at[i - 1] + c) / 2 : c - l.winPre / (double) FS, to = i + 1 < l.at.length && l.at[i + 1] - c < 2.0 ? (c + l.at[i + 1]) / 2 : c + (w.length - l.winPre) / (double) FS;
            if (to < t0 || from > t1) continue;
            double[] lv = new double[Math.min(40, w.length)]; for (int j = 0; j < lv.length; j++) lv[j] = w[j]; double base = median(lv);
            boolean first = true;
            for (int j = 0; j < w.length; j++) {
                double tt = c + (j - l.winPre) / (double) FS;
                if (tt < from || tt > to || tt < t0 || tt > t1) continue;
                if (first && !out.isEmpty() && i > 0 && (c - l.at[i - 1]) >= 2.0) { out.add(Float.NaN); out.add(Float.NaN); }
                out.add((float) (tt - t0)); out.add((float) (w[j] - base)); first = false;
            }
        }
        float[] r = new float[out.size()]; for (int i = 0; i < r.length; i++) r[i] = out.get(i); return r;
    }

    /** The H10 points inside [t0, t1] as {x s from t0, y uV} pairs (band-passed). */
    static float[] h10Points(Result r, double t0, double t1) {
        if (r == null || r.t == null) return new float[0];
        int a = Arrays.binarySearch(r.t, t0); if (a < 0) a = -a - 1; List<Float> out = new ArrayList<>();
        for (int i = a; i < r.t.length && r.t[i] <= t1; i++) { out.add((float) (r.t[i] - t0)); out.add(r.bp[i]); }
        float[] o = new float[out.size()]; for (int i = 0; i < o.length; i++) o[i] = out.get(i); return o;
    }

    /** The plain-word lines of the card (research display; no diagnosis). leads = the strap leads shown with the H10 (name, signed R of its averaged beat, uV). */
    static List<String> lines(Result r, String anchorName, String[] leadNames, double[] leadR) { return lines(r, anchorName, leadNames, leadR, ""); }

    /** 0.143.0 review 7: tag = ScaleSetting.tag(), written after the strap microvolt figures (the app's rule until the scale is verified). */
    static List<String> lines(Result r, String anchorName, String[] leadNames, double[] leadR, String tag) {
        List<String> out = new ArrayList<>();
        if (r == null) return out;
        if (!r.ok) { out.add("H10: " + (r.why.isEmpty() ? "not worked out" : r.why) + (r.h10Beats > 0 ? " (H10 beats found: " + r.h10Beats + ")" : "") + "."); return out; }
        String rate = r.fit.rateFitted ? String.format(java.util.Locale.UK, "clock rate %+.0f ppm (+ = the H10's clock runs faster)", r.fit.ppm)
                : "clock rate not fitted (the fit gave over 1000 ppm: offset only)";      // review 10
        out.add(String.format(java.util.Locale.UK, "Strap %s's beats on the H10: %d of %d matched, spread %.1f ms about the clock line; %s.",
                anchorName, r.fit.pairs, r.fit.of, r.fit.sdMs, rate));
        StringBuilder sb = new StringBuilder(String.format(java.util.Locale.UK, "Largest QRS deflection: H10 %+.0f uV", r.rUv));
        if (leadNames != null && leadR != null) for (int i = 0; i < Math.min(leadNames.length, leadR.length); i++) if (!Double.isNaN(leadR[i])) sb.append(String.format(java.util.Locale.UK, ", %s %+.0f uV", leadNames[i], leadR[i]));
        out.add(sb.append(tag == null || tag.isEmpty() ? "" : " " + tag.trim()).append(String.format(java.util.Locale.UK, " (median of %d beats).", r.avgBeats)).toString());
        out.add("The curves meet at the R wave by construction (each device's own R); shapes and sizes are measured, a few ms of timing between devices are not. H10 0.5-40 Hz; straps as recorded.");
        return out;
    }

    /** LEAD_H10 log line (numbers only). */
    static String log(String key, Result r) {
        if (r == null) return "LEAD_H10 key=" + key + " none";
        if (!r.ok) return "LEAD_H10 key=" + key + " ok=0 why=" + r.why.replace(' ', '_') + " h10_beats=" + r.h10Beats;
        return String.format(java.util.Locale.US, "LEAD_H10 key=%s ok=1 h10_beats=%d pairs=%d of=%d sd_ms=%.2f ppm=%.1f h10_r_uv=%.0f avg_beats=%d fs_h10=%.3f", key, r.h10Beats, r.fit.pairs, r.fit.of, r.fit.sdMs, r.fit.ppm, r.rUv, r.avgBeats, r.fsH);
    }
}
