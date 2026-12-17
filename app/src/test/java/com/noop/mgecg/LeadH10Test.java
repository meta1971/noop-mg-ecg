package com.noop.mgecg;

// FILE VERSION 0.143.0 (16 Dec 2026): NEW. LeadH10 (straps on the Polar H10) on SYNTHETIC data only: a 130 Hz H10 ECG (Gaussian QRS 1200 uV upright, a small T wave, noise, 0.3 Hz wander, an offset) of 150 s,
// RR 0.9-1.1 s, written as the slice CSV (phone_ms per 73-sample frame, sample_time_ns in 1e9/130 steps); the strap's beats = the true beats x (1 - 35e-6) + 1.6 s + 0.3 ms jitter (its clock 35 ppm slow).
// parse (rows, times, bad lines), bandpass (offset gone, 10 Hz kept), apexes (every beat within 5 ms), fit (+35 ppm, every strap beat paired; a far strap clock), median (1200 uV within 10%, apex at pre),
// of (end to end; null / empty / too few / unrelated beats refused with a reason; an inverted H10), lane / lanePoints (points inside the window, a NaN break only at a gap over 2 s), h10Points, lines, log.
// Review fixes: parse(buf, count) = parse(byte[]) (CR LF, junk past count, a line cut by count, decimals = Float.parseFloat); a 60 s H10 dropout in 4 min (rate ~130 Hz, every beat outside found, none across,
// 1200 uV, no window across the gap); a strap clock +1800 s off found; a rate over 1000 ppm (x 1.002) marked 'clock rate not fitted', ppm NaN.
// The tolerances are synthetic figures over fixed seeds, not the accuracy on real data.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class LeadH10Test {
    private LeadH10Test() {}

    static final double FS_H = 130.0, SECS = 150.0, SLOW = 35e-6, LAG_S = 1.6;
    static final long MS0 = 1797453451226L, NS0 = 599616152323979276L;

    public static void main(String[] a) throws Exception {
        T.suite("LeadH10Test");
        parseRows();
        bandpassKeeps();
        apexesAll();
        fitRate();
        medianBeat();
        ofEndToEnd();
        ofRefuses();
        ofInverted();
        lanes();
        textLines();
        parseBuf();
        gapDropout();
        clockOffset1800();
        rateClamped();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ 0.143.0 review fixes (2, 3, 4, 10)
    static boolean sameRows(Object[] a, Object[] b) {
        if (a == null || b == null) return a == b;
        double[] ta = (double[]) a[0], tb = (double[]) b[0]; float[] va = (float[]) a[1], vb = (float[]) b[1];
        if (ta.length != tb.length || va.length != vb.length) return false;
        for (int i = 0; i < ta.length; i++) if (Double.doubleToLongBits(ta[i]) != Double.doubleToLongBits(tb[i]) || Float.floatToIntBits(va[i]) != Float.floatToIntBits(vb[i])) return false;
        return true;
    }

    /** Review 2: parse(buf, count) reads only the first count bytes, in place, and gives what parse(byte[]) gives on those bytes. */
    static void parseBuf() {
        String body = "phone_ms,sample_time_ns,uV\r\n1000,5000000000,10\r\n1001,5007692308,-12.5\r\n1002,5015384615, 13.25 \r\n1003,5023076923,+7\r\n1004,5030769231,1e1\r\n";
        String tail = "1005,5038461538,99\r\n1006,5046153846,98\r\n";
        byte[] all = (body + tail).getBytes(StandardCharsets.US_ASCII);
        byte[] buf = java.util.Arrays.copyOf(all, all.length + 64);      // spare capacity, as a ByteArrayOutputStream's buffer has
        int count = body.length();
        Object[] a = LeadH10.parse(buf, count), b = LeadH10.parse(java.util.Arrays.copyOf(buf, count));
        T.ok("parse(buf, count): = parse(byte[]) of the same bytes (CR LF)", a != null && sameRows(a, b));
        T.eq("parse(buf, count): only the rows inside count", 5, ((double[]) a[0]).length);
        float[] v = (float[]) a[1];
        T.ok("parse(buf, count): decimals, spaces, a plus sign, an exponent (" + java.util.Arrays.toString(v) + ")", v[1] == -12.5f && v[2] == 13.25f && v[3] == 7f && v[4] == 10f);
        int cut = count + "1005,5038461538,9".length();      // the buffer ends inside a line
        Object[] c = LeadH10.parse(buf, cut);
        T.ok("parse(buf, count): a line cut by count read as parse(byte[]) reads it", sameRows(c, LeadH10.parse(java.util.Arrays.copyOf(buf, cut))) && ((double[]) c[0]).length == 6 && ((float[]) c[1])[5] == 9f);
        T.ok("parse(buf, count): count 0 / negative / null", LeadH10.parse(buf, 0) == null && LeadH10.parse(buf, -5) == null && LeadH10.parse(null, 10) == null);
        T.ok("parse(buf, count): count past the end = the whole buffer", sameRows(LeadH10.parse(all, all.length + 100), LeadH10.parse(all)));
        // decimal microvolts: the same floats as Float.parseFloat
        Random rnd = new Random(212); StringBuilder sb = new StringBuilder("phone_ms,sample_time_ns,uV\r\n"); List<String> vals = new ArrayList<>();
        for (int i = 0; i < 5000; i++) { String q = String.format(java.util.Locale.US, "%." + rnd.nextInt(5) + "f", (rnd.nextDouble() - 0.5) * Math.pow(10, rnd.nextInt(7))); vals.add(q); sb.append(1000 + i).append(',').append(5000000000L + 7692308L * i).append(',').append(q).append("\r\n"); }
        Object[] d = LeadH10.parse(sb.toString().getBytes(StandardCharsets.US_ASCII));
        int bad = 0; float[] dv = (float[]) d[1]; for (int i = 0; i < vals.size(); i++) if (Float.floatToIntBits(dv[i]) != Float.floatToIntBits(Float.parseFloat(vals.get(i)))) bad++;
        T.ok("parse: 5000 decimal values = Float.parseFloat bit for bit (" + bad + " differ)", dv.length == vals.size() && bad == 0);
        // the whole step over a padded buffer
        Syn s = syn(14, 1); double[] x = strap(s, 141);
        byte[] pad = java.util.Arrays.copyOf(s.csv, s.csv.length + 4096); for (int i = s.csv.length; i < pad.length; i++) pad[i] = (byte) "9,9,9\n".charAt(i % 6);
        T.ok("parse(buf, count): the synthetic H10 with junk after count", sameRows(LeadH10.parse(pad, s.csv.length), LeadH10.parse(s.csv)));
        LeadH10.Result r1 = LeadH10.of(s.csv, x, 200, 576), r2 = LeadH10.of(pad, s.csv.length, x, 200, 576);
        T.ok("of(buf, count): = of(byte[]) (" + r2.fit.pairs + " pairs, " + r2.rUv + " uV)", r1.ok && r2.ok && r1.fit.pairs == r2.fit.pairs && r1.rUv == r2.rUv && r1.avgBeats == r2.avgBeats);
    }

    /** Review 3: a 60 s H10 dropout inside 4 minutes. */
    static void gapDropout() {
        Syn s = syn(11, 1, 240, 100, 60);
        T.ok("gap: a dropout of about 60 s (" + (s.gapTo - s.gapFrom) + " s)", Math.abs(s.gapTo - s.gapFrom - 60) < 1.5);
        double[] x = strap(s, 111, 0.0003, 10, 230);      // the strap kept recording through the dropout
        LeadH10.Result r = LeadH10.of(s.csv, x, 200, 576);
        T.ok("gap: ok (" + r.why + ")", r.ok);
        T.ok("gap: H10 rate ~130 Hz within 1% (" + r.fsH + ")", Math.abs(r.fsH - FS_H) <= 0.01 * FS_H);
        int[] sg = LeadH10.segments(r.t);
        T.eq("gap: two gap-free stretches", 4, sg.length);
        int outside = 0, found = 0; double worst = 0;
        for (double tb : s.beats) {
            if (tb > s.gapFrom && tb < s.gapTo) continue;
            outside++; double d = Double.MAX_VALUE; for (double q : r.rH) d = Math.min(d, Math.abs(q - tb)); worst = Math.max(worst, d); if (d <= 0.005) found++;
        }
        T.eq("gap: every beat outside the dropout found within 5 ms (worst " + worst * 1000 + " ms)", outside, found);
        T.eq("gap: no H10 beat inside or across the dropout", outside, r.h10Beats);
        T.ok("gap: median beat 1200 uV within 10% (" + r.rUv + ")", Math.abs(r.rUv - 1200) <= 120);
        int strapOut = 0; for (double tb : s.beats) { double rel = tb - s.t0; if (rel >= 10 && rel <= 230 && !(tb > s.gapFrom && tb < s.gapTo)) strapOut++; }
        T.eq("gap: pairs = the strap beats outside the dropout", strapOut, r.fit.pairs);
        int k = 1; while (r.t[k] - r.t[k - 1] <= LeadH10.GAP_S) k++;
        double tB = r.t[k - 1], tA = r.t[k];      // the last row before the dropout, the first after
        int expect = 0; double lastBefore = Double.NaN;
        for (double tb : s.beats) {
            double rel = tb - s.t0; if (rel < 10 || rel > 230 || (tb > s.gapFrom && tb < s.gapTo)) continue;
            if (tb < s.gapFrom) lastBefore = tb;
            if (!(tb - 200 / 500.0 < tA && tb + 375 / 500.0 > tB)) expect++;
        }
        T.ok("gap: some paired beat's window runs into the dropout", expect < r.fit.pairs);
        T.eq("gap: no beat window spanning the dropout used", expect, r.avgBeats);
        int[] used = { -1 };
        T.ok("gap: median() leaves out the beat just before the dropout", LeadH10.median(r.t, r.bp, new double[] { lastBefore }, 200, 576, used) == null && used[0] == 0);
        double[] tt = new double[2000]; float[] yy = new float[2000]; for (int i = 0; i < tt.length; i++) tt[i] = i / 500.0 + (i >= 1000 ? 0.1 : 0);
        T.ok("median: a window across a 100 ms hole left out", LeadH10.median(tt, yy, new double[] { 2.0 }, 200, 576, null) == null);
        T.ok("median: a window clear of it kept", LeadH10.median(tt, yy, new double[] { 0.8 }, 200, 576, null) != null);
        float[] bpS = LeadH10.bandpassSegments(new double[] { 0, 0.01, 5, 5.01 }, new float[] { 1, 2, 3, 4 }, FS_H, 0.5, 40);
        T.ok("bandpassSegments: stretches under 2 s left at 0", bpS.length == 4 && bpS[0] == 0 && bpS[3] == 0);
    }

    /** Review 4: a strap clock 1800 s off (between the +-10 s round and the 1 h far-clock rule). */
    static void clockOffset1800() {
        Syn s = syn(12, 1);
        double[] x = strap(s, 121); for (int i = 0; i < x.length; i++) x[i] += 1800.0;
        Object[] p = LeadH10.parse(s.csv); double[] t = (double[]) p[0]; float[] v = (float[]) p[1];
        double[] r = LeadH10.apexes(t, v, LeadH10.bandpass(v, FS_H, LeadH10.LO_HZ, LeadH10.HI_HZ), FS_H, null);
        LeadH10.Fit f = LeadH10.fit(r, x);
        T.ok("fit: a strap clock +1800 s off found (" + f.pairs + " of " + x.length + ")", f.ok && f.pairs == x.length);
        T.near("fit: +1800 s: clock rate +35 ppm (within 5)", 35.0, f.ppm, 5.0);
        LeadH10.Result o = LeadH10.of(s.csv, x, 200, 576);
        T.ok("of: a strap clock +1800 s off (" + o.why + ")", o.ok && o.fit.pairs == x.length);
    }

    /** Review 10: a rate over 1000 ppm keeps the offset only and says so. */
    static void rateClamped() {
        Syn s = syn(13, 1);
        double[] x = strap(s, 131, 0.0003, 40, 70);      // 30 s of strap beats: offset only still pairs them all
        double[] y = x.clone(); for (int i = 0; i < y.length; i++) y[i] = x[0] + (x[i] - x[0]) * 1.002;
        LeadH10.Result r = LeadH10.of(s.csv, y, 200, 576);
        T.ok("clamp: ok (" + r.why + ", " + r.fit.pairs + " of " + r.fit.of + ")", r.ok && r.fit.pairs == y.length);
        T.ok("clamp: rateFitted false, ppm NaN, k = 1", !r.fit.rateFitted && Double.isNaN(r.fit.ppm) && r.fit.k == 1.0);
        List<String> ls = LeadH10.lines(r, "A", null, null);
        T.ok("clamp: lines say 'clock rate not fitted' (" + ls.get(0) + ")", ls.get(0).contains("clock rate not fitted") && !ls.get(0).contains("ppm ("));
        T.ok("clamp: log ppm=NaN (" + LeadH10.log("k", r) + ")", LeadH10.log("k", r).contains("ppm=NaN"));
        LeadH10.Result n = LeadH10.of(s.csv, x, 200, 576);
        T.ok("rate: fitted normally (" + n.fit.ppm + " ppm)", n.ok && n.fit.rateFitted && !Double.isNaN(n.fit.ppm) && LeadH10.lines(n, "A", null, null).get(0).contains(" ppm (+ = "));
    }

    // ------------------------------------------------------------------ the synthetic H10
    static final class Syn { double t0, gapFrom = Double.NaN, gapTo = Double.NaN; double[] beats; byte[] csv; int rows; }

    /** A synthetic H10 recording (sign -1 = the whole trace inverted); beats = the true R times on the H10 clock (s, as parse() counts it: the first row's phone time + sample time). */
    static Syn syn(long seed, double sign) { return syn(seed, sign, SECS, 0, 0); }

    /** secs long; gapLen > 0: the rows from half way between the beats round gapAt to half way between the beats round gapAt + gapLen are dropped (an H10 dropout; s.gapFrom / gapTo absolute). */
    static Syn syn(long seed, double sign, double secs, double gapAt, double gapLen) {
        Random rnd = new Random(seed);
        List<Double> b = new ArrayList<>();
        for (double tb = 0.8; tb < secs - 0.6; tb += 0.9 + 0.2 * rnd.nextDouble()) b.add(tb);
        double gf = Double.NaN, gt = Double.NaN;
        if (gapLen > 0) for (int i = 0; i + 1 < b.size(); i++) {
            if (b.get(i) <= gapAt && gapAt < b.get(i + 1)) gf = (b.get(i) + b.get(i + 1)) / 2;
            if (b.get(i) <= gapAt + gapLen && gapAt + gapLen < b.get(i + 1)) gt = (b.get(i) + b.get(i + 1)) / 2;
        }
        int n = (int) Math.round(secs * FS_H);
        double[] v = new double[n];
        for (int i = 0; i < n; i++) { double t = i / FS_H; v[i] = 300 + 100 * Math.sin(2 * Math.PI * 0.3 * t) + 15 * rnd.nextGaussian(); }
        for (double tb : b) {
            for (int i = Math.max(0, (int) ((tb - 0.1) * FS_H)); i < Math.min(n, (int) ((tb + 0.1) * FS_H) + 1); i++) { double d = i / FS_H - tb; v[i] += 1200 * Math.exp(-0.5 * (d / 0.014) * (d / 0.014)); }
            for (int i = Math.max(0, (int) ((tb + 0.01) * FS_H)); i < Math.min(n, (int) ((tb + 0.51) * FS_H) + 1); i++) { double d = i / FS_H - tb - 0.26; v[i] += 180 * Math.exp(-0.5 * (d / 0.045) * (d / 0.045)); }
        }
        StringBuilder sb = new StringBuilder("phone_ms,sample_time_ns,uV\n");
        long first = -1; int rows = 0;
        for (int f = 0; f * 73 < n; f++) {
            int end = Math.min(n, (f + 1) * 73);
            long phone = MS0 + Math.round(end / FS_H * 1000.0) + rnd.nextInt(40);      // a frame arrives after its last sample, a little late
            if (first < 0) first = phone;
            for (int i = f * 73; i < end; i++) {
                if (i / FS_H > gf && i / FS_H < gt) continue;      // the dropout
                sb.append(phone).append(',').append(NS0 + Math.round(i * 1e9 / FS_H)).append(',').append(Math.round(sign * v[i])).append('\n'); rows++;
            }
        }
        Syn s = new Syn(); s.t0 = first / 1000.0; s.rows = rows; s.gapFrom = s.t0 + gf; s.gapTo = s.t0 + gt;
        s.beats = new double[b.size()]; for (int i = 0; i < s.beats.length; i++) s.beats[i] = s.t0 + b.get(i);
        s.csv = sb.toString().getBytes(StandardCharsets.US_ASCII);
        return s;
    }

    /** The strap's beats on its own clock (35 ppm slow, 1.6 s behind, 0.3 ms jitter) for the true beats 10 s .. SECS - 10 s. */
    static double[] strap(Syn s, long seed) { return strap(s, seed, 0.0003); }

    static double[] strap(Syn s, long seed, double jitS) { return strap(s, seed, jitS, 10, SECS - 10); }

    static double[] strap(Syn s, long seed, double jitS, double from, double to) {
        Random rnd = new Random(seed); List<Double> o = new ArrayList<>();
        for (double tb : s.beats) { double rel = tb - s.t0; if (rel >= from && rel <= to) o.add(s.t0 + LAG_S + rel * (1 - SLOW) + jitS * rnd.nextGaussian()); }
        double[] x = new double[o.size()]; for (int i = 0; i < x.length; i++) x[i] = o.get(i); return x;
    }

    static int inRange(Syn s, double lo, double hi) { int c = 0; for (double tb : s.beats) if (tb - s.t0 >= lo && tb - s.t0 <= hi) c++; return c; }

    // ------------------------------------------------------------------ parse
    static void parseRows() {
        Syn s = syn(1, 1);
        Object[] p = LeadH10.parse(s.csv);
        T.ok("parse: a result", p != null);
        double[] t = (double[]) p[0]; float[] v = (float[]) p[1];
        T.eq("parse: every row", s.rows, t.length);
        T.eq("parse: a value per row", s.rows, v.length);
        T.near("parse: the first time = the first phone time", s.t0, t[0], 1e-9);
        double worst = 0; for (int i = 0; i < t.length; i++) worst = Math.max(worst, Math.abs(t[i] - t[0] - i / FS_H));
        T.ok("parse: times step 1/130 s on the sample clock (worst " + worst + " s)", worst < 1e-6);
        String bad = "phone_ms,sample_time_ns,uV\n1000,5000000000,10\nx,y,z\n1001,5000000000,11\n1002,5007692308,12\n1003,5015384615\n1004,5023076923,NaN\n1005,5030769231,13\r\n";
        Object[] q = LeadH10.parse(bad.getBytes(StandardCharsets.US_ASCII));
        T.ok("parse: bad lines, a repeated sample time, a short line and NaN skipped", q != null && ((double[]) q[0]).length == 3);
        T.near("parse: a CR LF line read", 13.0, ((float[]) q[1])[2], 1e-6);
        T.ok("parse: null", LeadH10.parse(null) == null);
        T.ok("parse: empty", LeadH10.parse(new byte[0]) == null);
        T.ok("parse: header only", LeadH10.parse("phone_ms,sample_time_ns,uV\n".getBytes(StandardCharsets.US_ASCII)) == null);
    }

    // ------------------------------------------------------------------ bandpass
    static void bandpassKeeps() {
        int n = (int) (20 * FS_H); float[] x = new float[n];
        for (int i = 0; i < n; i++) x[i] = (float) (1000 + 50 * Math.sin(2 * Math.PI * 10 * i / FS_H));
        float[] y = LeadH10.bandpass(x, FS_H, 0.5, 40);
        T.eq("bandpass: same length", n, y.length);
        double mean = 0, hi = -1e9, lo = 1e9; int a = (int) (5 * FS_H), b = (int) (15 * FS_H);
        for (int i = a; i < b; i++) { mean += y[i]; hi = Math.max(hi, y[i]); lo = Math.min(lo, y[i]); }
        mean /= (b - a);
        T.ok("bandpass: the 1000 uV offset removed (mean " + mean + ")", Math.abs(mean) < 2);
        T.ok("bandpass: a 10 Hz sine kept within 5% (half range " + (hi - lo) / 2 + ")", Math.abs((hi - lo) / 2 - 50) <= 2.5);
        T.eq("bandpass: null -> empty", 0, LeadH10.bandpass(null, FS_H, 0.5, 40).length);
        T.eq("bandpass: one sample", 1, LeadH10.bandpass(new float[] { 5f }, FS_H, 0.5, 40).length);
    }

    // ------------------------------------------------------------------ apexes
    static void apexesAll() {
        Syn s = syn(2, 1);
        Object[] p = LeadH10.parse(s.csv); double[] t = (double[]) p[0]; float[] v = (float[]) p[1];
        float[] bp = LeadH10.bandpass(v, FS_H, LeadH10.LO_HZ, LeadH10.HI_HZ);
        int[] sg = { 0 };
        double[] r = LeadH10.apexes(t, v, bp, FS_H, sg);
        T.eq("apexes: every beat", s.beats.length, r.length);
        T.eq("apexes: upright", 1, sg[0]);
        int near = 0; double worst = 0;
        for (double tb : s.beats) { double d = Double.MAX_VALUE; for (double x : r) d = Math.min(d, Math.abs(x - tb)); worst = Math.max(worst, d); if (d <= 0.005) near++; }
        T.ok("apexes: every beat within 5 ms (worst " + worst * 1000 + " ms)", near == s.beats.length);
        T.eq("apexes: too short", 0, LeadH10.apexes(new double[5], new float[5], new float[5], FS_H, null).length);
        T.eq("apexes: null", 0, LeadH10.apexes(null, null, null, FS_H, null).length);
    }

    // ------------------------------------------------------------------ fit
    static void fitRate() {
        Syn s = syn(3, 1);
        double[] exact = strap(s, 33, 0);
        LeadH10.Fit e = LeadH10.fit(s.beats, exact);      // no jitter, the true H10 beats: the line itself
        T.ok("fit (exact beats): ok", e.ok);
        T.eq("fit (exact beats): every strap beat paired", exact.length, e.pairs);
        T.near("fit (exact beats): +35 ppm", 1e6 / (1 - SLOW) - 1e6, e.ppm, 0.05);
        double ew = 0; for (double xi : exact) { double y = e.h10(xi), d = Double.MAX_VALUE; for (double tb : s.beats) d = Math.min(d, Math.abs(tb - y)); ew = Math.max(ew, d); }
        T.ok("fit (exact beats): each strap beat on its H10 beat within 0.05 ms (worst " + ew * 1000 + " ms)", ew < 5e-5);
        T.ok("fit (exact beats): no spread (" + e.sdMs + " ms)", e.sdMs < 0.01);
        double[] x = strap(s, 33);
        Object[] p = LeadH10.parse(s.csv); double[] t = (double[]) p[0]; float[] v = (float[]) p[1];
        double[] r = LeadH10.apexes(t, v, LeadH10.bandpass(v, FS_H, LeadH10.LO_HZ, LeadH10.HI_HZ), FS_H, null);
        LeadH10.Fit f = LeadH10.fit(r, x);
        T.ok("fit: ok", f.ok);
        T.eq("fit: every strap beat paired", x.length, f.pairs);
        T.eq("fit: of = strap beats", x.length, f.of);
        T.near("fit: clock rate +35 ppm (within 5)", 35.0, f.ppm, 5.0);
        T.ok("fit: spread under 3 ms (" + f.sdMs + ")", f.sdMs < 3.0);
        double worst = 0; for (double xi : x) { double y = f.h10(xi); double d = Double.MAX_VALUE; for (double tb : s.beats) d = Math.min(d, Math.abs(tb - y)); worst = Math.max(worst, d); }
        T.ok("fit: each strap beat lands on its true H10 beat within 5 ms (worst " + worst * 1000 + " ms)", worst < 0.005);
        // a strap clock not set (1e6 s away): the search is centred on the most common difference, not on the first beats (the H10 starts earlier)
        double[] far = x.clone(); for (int i = 0; i < far.length; i++) far[i] -= 1.0e6;
        LeadH10.Fit g = LeadH10.fit(r, far);
        T.ok("fit: far strap clock found", g.ok && g.pairs == x.length);
        T.near("fit: far strap clock rate", 35.0, g.ppm, 5.0);
        T.ok("fit: null", !LeadH10.fit(null, x).ok);
        T.ok("fit: too few", !LeadH10.fit(r, new double[] { 1, 2, 3 }).ok);
    }

    // ------------------------------------------------------------------ median beat
    static void medianBeat() {
        Syn s = syn(4, 1);
        Object[] p = LeadH10.parse(s.csv); double[] t = (double[]) p[0]; float[] v = (float[]) p[1];
        float[] bp = LeadH10.bandpass(v, FS_H, LeadH10.LO_HZ, LeadH10.HI_HZ);
        double[] r = LeadH10.apexes(t, v, bp, FS_H, null);
        int[] used = { 0 };
        float[] m = LeadH10.median(t, bp, r, 200, 576, used);
        T.ok("median: a beat", m != null && m.length == 576);
        int arg = 0; for (int j = 1; j < m.length; j++) if (Math.abs(m[j]) > Math.abs(m[arg])) arg = j;
        T.eq("median: the apex at index pre", 200, arg);
        T.ok("median: 1200 uV within 10% (" + m[200] + ")", Math.abs(m[200] - 1200) <= 120);
        T.ok("median: beats used (" + used[0] + ")", used[0] >= r.length - 2 && used[0] <= r.length);
        T.ok("median: null times", LeadH10.median(t, bp, null, 200, 576, null) == null);
        T.ok("median: pre outside the beat", LeadH10.median(t, bp, r, 576, 576, null) == null);
    }

    // ------------------------------------------------------------------ the whole step
    static void ofEndToEnd() {
        Syn s = syn(5, 1);
        double[] x = strap(s, 55);
        long t0 = System.nanoTime();
        LeadH10.Result r = LeadH10.of(s.csv, x, 200, 576);
        double ms = (System.nanoTime() - t0) / 1e6;
        T.ok("of: ok (" + r.why + ")", r.ok);
        T.eq("of: why empty", "", r.why);
        T.near("of: H10 rate", FS_H, r.fsH, 0.01);
        T.eq("of: H10 beats", s.beats.length, r.h10Beats);
        T.eq("of: pairs", x.length, r.fit.pairs);
        T.near("of: ppm", 35.0, r.fit.ppm, 5.0);
        T.eq("of: sign", 1, r.sign);
        T.ok("of: rUv about +1200 (" + r.rUv + ")", Math.abs(r.rUv - 1200) <= 120);
        T.eq("of: median of every paired beat", x.length, r.avgBeats);
        T.ok("of: the median beat laid out as asked", r.avg != null && r.avg.length == 576 && r.pre == 200 && r.len == 576);
        T.ok("of: under 2 s (" + Math.round(ms) + " ms)", ms < 2000);
        double[] shuffled = x.clone(); for (int i = 0; i < shuffled.length / 2; i++) { double q = shuffled[i]; shuffled[i] = shuffled[shuffled.length - 1 - i]; shuffled[shuffled.length - 1 - i] = q; }
        LeadH10.Result u = LeadH10.of(s.csv, shuffled, 200, 576);
        T.ok("of: unsorted strap beats sorted first", u.ok && u.fit.pairs == x.length);
        double[] withNaN = new double[x.length + 1]; System.arraycopy(x, 0, withNaN, 0, x.length); withNaN[x.length] = Double.NaN;
        LeadH10.Result w = LeadH10.of(s.csv, withNaN, 200, 576);
        T.ok("of: a NaN beat time left out", w.ok && w.fit.pairs == x.length);
    }

    static void ofRefuses() {
        Syn s = syn(6, 1);
        LeadH10.Result a = LeadH10.of(null, strap(s, 66), 200, 576);
        T.ok("of: null csv refused with a reason", !a.ok && !a.why.isEmpty());
        LeadH10.Result b = LeadH10.of(new byte[0], strap(s, 66), 200, 576);
        T.ok("of: empty csv refused with a reason", !b.ok && !b.why.isEmpty());
        LeadH10.Result c = LeadH10.of(s.csv, new double[] { s.t0 + 20, s.t0 + 21, s.t0 + 22, s.t0 + 23, s.t0 + 24 }, 200, 576);
        T.ok("of: too few strap beats refused (" + c.why + ")", !c.ok && c.why.contains("too few"));
        T.ok("of: too few: the H10 beats still counted", c.h10Beats == s.beats.length);
        LeadH10.Result d = LeadH10.of(s.csv, null, 200, 576);
        T.ok("of: no strap beats refused", !d.ok && !d.why.isEmpty());
        Random rnd = new Random(606); List<Double> o = new ArrayList<>();
        for (double tt = s.t0 + 10; tt < s.t0 + SECS - 10; tt += 0.9 + 0.2 * rnd.nextDouble()) o.add(tt);      // another heart's beats over the same minutes
        double[] un = new double[o.size()]; for (int i = 0; i < un.length; i++) un[i] = o.get(i);
        LeadH10.Result e = LeadH10.of(s.csv, un, 200, 576);
        T.ok("of: unrelated strap beats refused (" + e.fit.pairs + " of " + e.fit.of + ": " + e.why + ")", !e.ok && !e.why.isEmpty());
        double[] uni = new double[130]; for (int i = 0; i < uni.length; i++) uni[i] = s.t0 + 10 + 130 * rnd.nextDouble(); java.util.Arrays.sort(uni);
        LeadH10.Result f = LeadH10.of(s.csv, uni, 200, 576);
        T.ok("of: random strap times refused", !f.ok && !f.why.isEmpty());
        String shortCsv = "phone_ms,sample_time_ns,uV\n1000,5000000000,10\n1001,5007692308,12\n";
        LeadH10.Result g = LeadH10.of(shortCsv.getBytes(StandardCharsets.US_ASCII), strap(s, 66), 200, 576);
        T.ok("of: a few rows refused (" + g.why + ")", !g.ok && g.why.contains("covers only"));
    }

    static void ofInverted() {
        Syn s = syn(7, -1);
        double[] x = strap(s, 77);
        LeadH10.Result r = LeadH10.of(s.csv, x, 200, 576);
        T.ok("inverted: ok", r.ok);
        T.eq("inverted: sign -1", -1, r.sign);
        T.ok("inverted: rUv about -1200 (" + r.rUv + ")", r.rUv < 0 && Math.abs(r.rUv + 1200) <= 120);
        T.eq("inverted: pairs", x.length, r.fit.pairs);
    }

    // ------------------------------------------------------------------ the strip
    static LeadPacket packet(double[] x, double start, int dropFrom, int dropTo) {
        LeadPacket p = new LeadPacket(); p.strapStart = start; p.fs = 500;
        List<Double> b = new ArrayList<>();
        for (int i = 0; i < x.length; i++) if (i < dropFrom || i >= dropTo) b.add(x[i] - start);
        p.beatS = new double[b.size()]; for (int i = 0; i < p.beatS.length; i++) p.beatS[i] = b.get(i);
        List<double[]> w = new ArrayList<>();
        for (int i = 0; i < p.beatS.length; i++) { double[] q = new double[576]; for (int j = 0; j < 576; j++) q[j] = 50 + 900 * Math.exp(-0.5 * ((j - 200) / 7.0) * ((j - 200) / 7.0)); w.add(q); }
        T.eq("packet: every window stored", p.beatS.length, p.setWindows(w, 200, 1 << 20));
        return p;
    }

    static void lanes() {
        Syn s = syn(8, 1);
        double[] x = strap(s, 88);
        LeadH10.Result r = LeadH10.of(s.csv, x, 200, 576);
        T.ok("lane: the fit for the strip", r.ok);
        LeadPacket p = packet(x, x[0] - 0.4, 60, 64);      // four beats missing: a gap of about 5 s
        LeadH10.Lane l = LeadH10.lane("A", "I", p, 0, r.fit);
        T.eq("lane: letter", "A", l.letter);
        T.eq("lane: lead", "I", l.lead);
        T.eq("lane: a time per window", p.beatS.length, l.at.length);
        T.eq("lane: winPre", 200, l.winPre);
        double worst = 0; for (double at : l.at) { double d = Double.MAX_VALUE; for (double tb : s.beats) d = Math.min(d, Math.abs(tb - at)); worst = Math.max(worst, d); }
        T.ok("lane: each window on its true H10 beat within 5 ms (worst " + worst * 1000 + " ms)", worst < 0.005);
        double[] ahead = x.clone(); for (int i = 0; i < ahead.length; i++) ahead[i] += 0.25;
        LeadPacket p2 = packet(ahead, ahead[0] - 0.4, 60, 64);      // a second strap whose clock is 250 ms ahead (offset +250 ms against the anchor)
        LeadH10.Lane l2 = LeadH10.lane("B", "II", p2, 250, r.fit);
        double dmax = 0; for (int i = 0; i < l.at.length; i++) dmax = Math.max(dmax, Math.abs(l.at[i] - l2.at[i]));
        T.ok("lane: the offset against the anchor taken off (" + dmax + " s)", l2.at.length == l.at.length && dmax < 1e-6);
        T.eq("lane: null packet", 0, LeadH10.lane("A", "I", null, 0, r.fit).at.length);
        T.eq("lane: no fit", 0, LeadH10.lane("A", "I", p, 0, new LeadH10.Fit()).at.length);
        T.eq("lane: NaN offset", 0, LeadH10.lane("A", "I", p, Double.NaN, r.fit).at.length);
        LeadPacket bare = new LeadPacket(); bare.beatS = new double[] { 1, 2, 3 };
        T.eq("lane: no windows", 0, LeadH10.lane("A", "I", bare, 0, r.fit).at.length);
        // the window [t0, t1] holds the gap
        double t0 = l.at[40] - 0.3, t1 = l.at[80] + 0.3;
        float[] pts = LeadH10.lanePoints(l, t0, t1);
        T.ok("lanePoints: points", pts.length > 1000 && pts.length % 2 == 0);
        int nan = 0; boolean inside = true, rising = true; double last = -1, hi = -1e9;
        for (int i = 0; i < pts.length; i += 2) {
            if (Float.isNaN(pts[i])) { T.ok("lanePoints: a NaN break is a NaN pair", Float.isNaN(pts[i + 1])); nan++; last = -1; continue; }
            if (pts[i] < 0 || pts[i] > t1 - t0 + 1e-6) inside = false;
            if (pts[i] < last - 1e-6) rising = false;
            last = pts[i]; hi = Math.max(hi, pts[i + 1]);
        }
        int gaps = 0; for (int i = 41; i <= 80; i++) if (l.at[i] - l.at[i - 1] >= 2.0) gaps++;
        T.eq("lanePoints: the 5 s gap is in the window", 1, gaps);
        T.eq("lanePoints: a NaN break only at the gap over 2 s", gaps, nan);
        T.ok("lanePoints: every point inside the window", inside);
        T.ok("lanePoints: time runs forward between breaks", rising);
        T.ok("lanePoints: level from the first 80 ms (peak " + hi + ")", Math.abs(hi - 900) < 5);
        double c0 = l.at[45], c1 = l.at[46];
        float[] one = LeadH10.lanePoints(l, c0 - 0.01, c1 + 0.01);
        boolean noBreak = true; for (int i = 0; i < one.length; i += 2) if (Float.isNaN(one[i])) noBreak = false;
        T.ok("lanePoints: no break between beats under 2 s apart", one.length > 0 && noBreak);
        T.eq("lanePoints: empty lane", 0, LeadH10.lanePoints(new LeadH10.Lane(), t0, t1).length);
        T.eq("lanePoints: null lane", 0, LeadH10.lanePoints(null, t0, t1).length);
        float[] hp = LeadH10.h10Points(r, t0, t0 + 10);
        T.ok("h10Points: about 130 points a second (" + hp.length / 2 + " in 10 s)", Math.abs(hp.length / 2 - 1300) <= 2);
        boolean hin = true; for (int i = 0; i < hp.length; i += 2) if (hp[i] < 0 || hp[i] > 10 + 1e-6) hin = false;
        T.ok("h10Points: inside the window", hin);
        T.eq("h10Points: null", 0, LeadH10.h10Points(null, t0, t1).length);
    }

    // ------------------------------------------------------------------ the card's words and the log
    static void textLines() {
        Syn s = syn(9, 1);
        LeadH10.Result r = LeadH10.of(s.csv, strap(s, 99), 200, 576);
        List<String> ls = LeadH10.lines(r, "A", new String[] { "I", "II" }, new double[] { 900, Double.NaN });
        T.ok("lines: three lines", ls.size() == 3);
        T.ok("lines: the anchor and the match", ls.get(0).contains("Strap A") && ls.get(0).contains(r.fit.pairs + " of " + r.fit.of));
        T.ok("lines: the strap lead's R, a NaN lead left out", ls.get(1).contains(", I +900 uV") && !ls.get(1).contains("II"));
        LeadH10.Result bad = LeadH10.of(null, null, 200, 576);
        List<String> lb = LeadH10.lines(bad, "A", null, null);
        T.ok("lines: a refusal in words", lb.size() == 1 && lb.get(0).startsWith("H10: ") && lb.get(0).length() > 6);
        T.eq("lines: null result", 0, LeadH10.lines(null, "A", null, null).size());
        String g = LeadH10.log("L1|123", r);
        T.ok("log: LEAD_H10 ok=1 (" + g + ")", g.startsWith("LEAD_H10 ") && g.contains("ok=1") && g.contains("pairs=" + r.fit.pairs));
        String b = LeadH10.log("L1|123", bad);
        T.ok("log: refusal, no spaces in why (" + b + ")", b.contains("LEAD_H10") && b.contains("ok=0") && b.split(" ").length == 5);
        T.ok("log: null", LeadH10.log("k", null).contains("LEAD_H10"));
    }
}
