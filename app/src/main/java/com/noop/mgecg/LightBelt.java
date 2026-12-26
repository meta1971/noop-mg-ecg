package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHT6) NEW. What the light pages 'Breath and beat', 'Strap and belt' and 'The sea' show, one JSON object a page: the strap beside the Polar H10 chest belt.
//   Pure Java (no Android; tested in Build155LTest). LightMore reads the files and the day log and calls this off the UI thread. Nothing is stored by this class.
//   BREATH AND BEAT: the ankle strap's beats (the packet's windows) on the H10's clock (LeadH10's fit of the run), the lowest point 0 to 70 ms after the spike against the level just before it; the belt's
//     acceleration of the same seconds, 0.1 to 0.6 Hz. MATCH = the best correlation over the three axes and a lag of up to 1 s. CHANCE = the same search with the beats' values moved on by 12 s or more (round the
//     run's end to its start); the page says 'moves with your breathing' only when the match is 0.5 or more and above every one of those. Beats within 2 s of a hole in the belt's record are not matched.
//   STRAP AND BELT: 10-second medians of the strap's per-second heart rate and of the belt's beat gaps over the newest walk (StressV3's minutes, 60 steps or more, 10 minutes or longer, pauses up to 3 minutes).
//   THE SEA: one minute of every ten from ChestAcc's 5 Hz means; the breathing rate of a row and of the night is ChestAcc's own (the Rest page's chest card): clear minutes only.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LightBelt {
    private LightBelt() {}

    static final int RULE = 1;                       // raise when a number can change: kept pages are then worked out again
    static final String NO_BREATH = "This lights up after a lead run with a strap on the ankle and the chest belt (H10) on. " + LightLeads.HERE;
    static final String NO_WALK = "This lights up after a walk of 10 minutes or more with the strap and the chest belt (H10) both on. Start the belt on Today, then walk.";
    static final String NO_SEA = "This lights up after a night with the chest belt (H10) on. Start the belt on Today before you go to bed.";

    // ------------------------------------------------------------------ the belt's samples of a few minutes
    static final class Acc { double[] t; double[][] v; int n; }      // t = seconds on the H10's clock as LeadH10 counts it; v = x, y, z (mg)
    /** Rows of one h10_acc csv with fromMs <= phone_ms < toMs added to a; ms0 / ns0 = the first row of the ECG slice (LeadH10.parse's zero). Rows whose clock is over 3 s from the phone's are left out. */
    static void acc(java.io.BufferedReader r, long ms0, long ns0, long fromMs, long toMs, Acc a) throws java.io.IOException {
        if (a.t == null) { a.t = new double[8192]; a.v = new double[3][8192]; }
        for (String l; (l = r.readLine()) != null; ) {
            int c1 = l.indexOf(','), c2 = l.indexOf(',', c1 + 1), c3 = l.indexOf(',', c2 + 1), c4 = l.indexOf(',', c3 + 1); if (c1 <= 0 || c2 < 0 || c3 < 0 || c4 < 0) continue;
            try {
                long ms = Long.parseLong(l.substring(0, c1)); if (ms < fromMs) continue; if (ms >= toMs) break;
                double t = ms0 / 1000.0 + (Long.parseLong(l.substring(c1 + 1, c2)) - ns0) / 1e9; if (Math.abs(t - ms / 1000.0) > 3 || (a.n > 0 && t <= a.t[a.n - 1]) || a.n >= 60000) continue;
                if (a.n == a.t.length) { a.t = java.util.Arrays.copyOf(a.t, 2 * a.n); for (int k = 0; k < 3; k++) a.v[k] = java.util.Arrays.copyOf(a.v[k], 2 * a.n); }
                a.v[0][a.n] = Integer.parseInt(l.substring(c2 + 1, c3)); a.v[1][a.n] = Integer.parseInt(l.substring(c3 + 1, c4)); a.v[2][a.n] = Integer.parseInt(l.substring(c4 + 1).trim()); a.t[a.n++] = t;
            } catch (NumberFormatException ignored) { }
        }
    }

    // ------------------------------------------------------------------ breath and beat
    static final double LAG = 1.0, LAG_STEP = 0.1, OFF_MIN = 12, HZ = 5, MIN_MATCH = 0.5, HOLE_S = 0.5, HOLE_MAX = 6, NEAR = 2; static final int SMOOTH = 15, MIN_OFF = 12, MIN_BEATS = 30, W_N = 40;
    static final class Breath { long ms; double[] t, s, bt, b; double[][] w; double r, chance; int beats, offs; boolean moves; double dip; }

    private static double at(double[] y, double t0, double t) { double f = (t - t0) * HZ; int i = (int) Math.floor(f); if (i < 0 || i + 1 >= y.length) return Double.NaN; f -= i; return y[i] * (1 - f) + y[i + 1] * f; }
    /** r of d against y at the beats, the belt taken off seconds later; NaN when a beat falls outside the belt's data. */
    private static double match(double[] d, double[] t, double[] y, double t0, double off) { double[] u = new double[t.length]; for (int i = 0; i < u.length; i++) { u[i] = at(y, t0, t[i] + off); if (Double.isNaN(u[i])) return Double.NaN; } return ProDsp.corr(d, u); }
    /** {r, axis, lag} of the largest |r|; r NaN = not all beats covered at every lag. */
    private static double[] best(double[] d, double[] t, double[][] y, double t0, double off) { double[] o = { 0, 0, 0 }; for (int ax = 0; ax < 3; ax++) for (int q = (int) -Math.round(LAG / LAG_STEP); q <= Math.round(LAG / LAG_STEP); q++) { double r = match(d, t, y[ax], t0, off + q * LAG_STEP); if (Double.isNaN(r)) return new double[] { Double.NaN, 0, 0 }; if (Math.abs(r) > Math.abs(o[0])) o = new double[] { r, ax, q * LAG_STEP }; } return o; }

    /** The ankle packet p of the run (offMs = its clock against the run's first strap, shiftMs = its spike after that strap's), the fit of that first strap on the H10's clock, the belt. Null = not enough of either. */
    static Breath breath(long ms, LeadPacket p, double offMs, double shiftMs, boolean flip, LeadH10.Fit fit, Acc a) {
        float[][] win = p == null ? null : p.windows(); if (win == null || fit == null || !fit.ok || a == null || a.n < 1000 || Double.isNaN(offMs) || Double.isNaN(shiftMs)) return null;
        // the belt on an even 5 Hz grid (means of its 25 samples a second), a hole of up to 6 s bridged by a straight line
        double from = fit.h10(p.strapStart + p.beatS[0] - offMs / 1000.0), to = fit.h10(p.strapStart + p.beatS[p.beatS.length - 1] - offMs / 1000.0), mid = (from + to) / 2; int m = 0; while (m < a.n - 1 && a.t[m] < mid) m++;
        int i0 = m, i1 = m; while (i0 > 0 && a.t[i0] - a.t[i0 - 1] < HOLE_MAX) i0--; while (i1 < a.n - 1 && a.t[i1 + 1] - a.t[i1] < HOLE_MAX) i1++;
        double t0 = Math.ceil(a.t[i0]) + 0.5 / HZ; int n = (int) Math.floor((a.t[i1] - t0) * HZ); if (n < 60 * HZ || a.t[i0] > from || a.t[i1] < to) return null;
        double[][] y = new double[3][n]; int[] c = new int[n]; for (int i = i0; i <= i1; i++) { int k = (int) Math.floor((a.t[i] - t0) * HZ + 0.5); if (k < 0 || k >= n) continue; c[k]++; for (int x = 0; x < 3; x++) y[x][k] += a.v[x][i]; }
        for (int x = 0; x < 3; x++) { int h = -1; for (int k = 0; k < n; k++) if (c[k] > 0) { y[x][k] /= c[k]; for (int g = h + 1; g < k; g++) y[x][g] = h < 0 ? y[x][k] : y[x][h] + (y[x][k] - y[x][h]) * (g - h) / (k - h); h = k; } for (int g = h + 1; g < n; g++) y[x][g] = y[x][h]; y[x] = ProDsp.filtfilt(y[x], ProDsp.bandPass(0.1, 0.6, HZ)); }
        List<double[]> row = new ArrayList<>(); List<Double> t = new ArrayList<>(), s = new ArrayList<>(); int ctr = p.winPre - (int) Math.round(shiftMs / 2), sg = flip ? -1 : 1;
        for (int g = 0; g < win.length && g < p.beatS.length; g++) {
            float[] w = win[g]; if (ctr - 60 < 0 || ctr + 100 >= w.length) return null; double z = 0; for (int i = ctr - 40; i < ctr - 30; i++) z += w[i] / 10.0;
            double lo = 1e9; for (int i = ctr; i < ctr + 35; i++) lo = Math.min(lo, sg * (w[i] - z)); double[] q = new double[W_N]; for (int k = 0; k < W_N; k++) q[k] = sg * (w[ctr - 60 + 4 * k] - z);
            row.add(q); s.add(lo); t.add(fit.h10(p.strapStart + p.beatS[g] - offMs / 1000.0));
        }
        int N = row.size(); if (N < MIN_BEATS) return null; double[] tt = new double[N], ss = new double[N], d = new double[N]; for (int i = 0; i < N; i++) { tt[i] = t.get(i); ss[i] = s.get(i); }
        for (int i = 0; i < N; i++) { double q = 0; for (int k = -SMOOTH / 2; k <= SMOOTH / 2; k++) q += ss[Math.max(0, Math.min(N - 1, i + k))]; d[i] = ss[i] - q / SMOOTH; }
        // only beats 2 s or more from a hole are matched; most of them must be
        boolean[] ok = new boolean[N]; java.util.Arrays.fill(ok, true); int nk = N; for (int i = i0; i < i1; i++) if (a.t[i + 1] - a.t[i] > HOLE_S) for (int g = 0; g < N; g++) if (ok[g] && tt[g] > a.t[i] - NEAR && tt[g] < a.t[i + 1] + NEAR) { ok[g] = false; nk--; }
        if (nk < MIN_BEATS || nk < 0.7 * N) return null; double[] dk = new double[nk], tk = new double[nk]; for (int i = 0, g = 0; i < N; i++) if (ok[i]) { dk[g] = d[i]; tk[g++] = tt[i]; }
        double[] b = best(dk, tk, y, t0, 0); if (Double.isNaN(b[0])) return null;
        Breath r = new Breath(); r.ms = ms; r.beats = N; r.r = Math.abs(b[0]); r.dip = ProDsp.median(ss);
        int far = (int) Math.ceil(OFF_MIN * nk / Math.max(1, tk[nk - 1] - tk[0])); double[] e = new double[nk]; for (int o = far; o <= nk - far; o++) { for (int i = 0; i < nk; i++) e[i] = dk[(i + o) % nk]; r.offs++; r.chance = Math.max(r.chance, Math.abs(best(e, tk, y, t0, 0)[0])); }
        r.moves = r.r >= MIN_MATCH && r.offs >= MIN_OFF && r.r > r.chance;
        double[] yy = y[(int) b[1]]; int k0 = Math.max(0, (int) Math.ceil((tt[0] + b[2] - t0) * HZ)), k1 = Math.min(n - 1, (int) ((tt[N - 1] + b[2] - t0) * HZ)); r.bt = new double[k1 - k0 + 1]; r.b = new double[r.bt.length];
        for (int k = k0; k <= k1; k++) { r.bt[k - k0] = t0 + k / HZ - b[2] - tt[0]; r.b[k - k0] = Math.signum(b[0]) * yy[k]; }
        r.t = new double[N]; r.s = ss; r.w = row.toArray(new double[0][]); for (int i = 0; i < N; i++) r.t[i] = tt[i] - tt[0];
        return r;
    }

    static String breathHead(Breath b) { return b.dip > -50 ? "Almost no S dip in this run" : b.moves ? "The S dip moves with your breathing" : "No clear link between breath and S dip this time"; }
    static String breathNote(Breath b, int moved, int of) {
        return "Rows are beats, back to front. The blue line joins the lowest point after each spike, the S dip. The teal line is your chest moving, from the belt. " + (b.dip > -50 ? "The dip is too small here to say much" : b.moves ? "They rise and fall together here" : "They show no clear link here") + String.format(Locale.UK, " (match %.2f).", b.r) + (of > 1 ? " It showed in " + moved + " of your last " + of + " runs with the belt." : "");
    }
    /** l = the runs that could be laid on the belt, newest first. */
    static String breathJson(List<Breath> l, TimeZone tz) {
        if (l == null || l.isEmpty()) return null; int mv = 0; for (Breath b : l) if (b.moves) mv++; StringBuilder o = new StringBuilder("[");
        for (Breath b : l) {
            if (o.length() > 1) o.append(','); StringBuilder w = new StringBuilder("["); for (double[] q : b.w) { if (w.length() > 1) w.append(','); w.append('['); for (int k = 0; k < q.length; k++) { if (k > 0) w.append(','); LightData.num(w, q[k], 0); } w.append(']'); }
            o.append(new LightData.J().s("n", LightLeads.fmt(b.ms, tz, "d MMM HH:mm")).s("title", LightLeads.when(b.ms, tz) + ", " + b.beats + " beats, ankle strap").s("head", breathHead(b)).s("note", breathNote(b, mv, l.size())).a("t", b.t, 2).a("s", b.s, 0).a("bt", b.bt, 2).a("b", b.b, 2).raw("w", w.append(']').toString()).end());
        }
        return new LightData.J().n("v", 1).s("page", "breath").s("title", LightLeads.when(l.get(0).ms, tz)).raw("ok", "true").s("head", breathHead(l.get(0))).raw("runs", o.append(']').toString()).n("ms0", -120).n("step", 8)
            .sheet(new String[][] {
                { "Gold rows", "Every clean beat of the ankle strap, from just before the spike to just after it." },
                { "Blue line", "How low the trace goes in the 0.07 s after the spike, beat by beat." },
                { "Teal line", "Your chest moving in and out: the belt's movement sensor, only the slow part (one breath in 2 to 10 seconds). Up on the picture need not be breathing in. Its height has no unit here." },
                { "Match", "0 is no link, 1 is a perfect one. The belt may lead or lag by up to 1 second. 'Moves with your breathing' is said only when the match is 0.5 or more and higher than chance: the same sum with the beats moved to other seconds." },
                { "Why it moves", "Most likely your heart turns and shifts a little with each breath, so the ankle strap sees the beat from a slightly different side." },
                { "Keep in mind", "Two minutes a run. No match does not mean anything is wrong. Slide the row of dates for older runs." } }).end();
    }

    // ------------------------------------------------------------------ strap and belt
    static final int WALK_SPM = 60, WALK_MIN = 10, WALK_GAP = 3, BIN = 10, MAX_BINS = 1080;      // three hours at most
    /** {from, to} unix seconds of the walks in the minutes (time order), newest first. */
    static List<long[]> walks(List<StressV3.Minute> ms) {
        List<long[]> o = new ArrayList<>(); if (ms == null) return o; long a = -1, z = -1; int c = 0;
        for (int i = 0; i <= ms.size(); i++) {
            StressV3.Minute m = i < ms.size() ? ms.get(i) : null; if (m != null && m.steps < WALK_SPM) continue;
            if (a >= 0 && (m == null || m.t - z > (WALK_GAP + 1) * 60L)) { int n = (int) ((z - a) / 60) + 1; if (n >= WALK_MIN && c >= 0.7 * n) o.add(0, new long[] { a, z + 60 }); a = -1; c = 0; }
            if (m != null) { if (a < 0) a = m.t; z = m.t; c++; }
        }
        return o;
    }
    /** Medians of v in bins of BIN seconds from t0; NaN under min values. */
    static double[] bins(double[] t, double[] v, int c, long t0, int n, int min) {
        double[] o = new double[n]; int i = 0; while (i < c && t[i] < t0) i++;
        for (int k = 0; k < n; k++) { int a = i; while (i < c && t[i] < t0 + (k + 1) * (long) BIN) i++; o[k] = i - a < min ? Double.NaN : ProDsp.median(v, a, i); } return o;
    }
    /** {median gap, share of bins over 10 bpm apart, bins with both}. */
    static double[] gap(double[] s, double[] h) { double[] d = new double[s.length]; int c = 0, far = 0; for (int i = 0; i < d.length; i++) { double x = Math.abs(s[i] - h[i]); if (Double.isNaN(x)) continue; d[c++] = x; if (x > 10) far++; } return new double[] { c == 0 ? Double.NaN : ProDsp.median(d, 0, c), c == 0 ? Double.NaN : far / (double) c, c }; }
    static String walkHead(double med, double far) { return med <= 3 && far <= 0.10 ? "Your strap stayed with the belt" : med <= 6 && far <= 0.25 ? "Your strap stayed close to the belt, with some slips" : far >= 0.5 ? "Your strap was far from the belt for half of this walk or more" : "Your strap was often far from the belt on this walk"; }
    /** Enough of the walk with both on: 80 % of it from the belt, half of it from the strap, both for 5 minutes. */
    static boolean covers(double[] s, double[] h) { int a = 0, b = 0; for (int i = 0; i < h.length; i++) { if (!Double.isNaN(h[i])) b++; if (!Double.isNaN(s[i])) a++; } return b >= 0.8 * h.length && a >= 0.5 * h.length && gap(s, h)[2] >= 30; }

    static String walkJson(long from, double[] s, double[] h, String letter, TimeZone tz) {
        double[] g = gap(s, h); double lo = 1e9, hi = 0; for (double[] v : new double[][] { s, h }) for (double x : v) if (!Double.isNaN(x)) { lo = Math.min(lo, x); hi = Math.max(hi, x); }
        long to = from + (long) h.length * BIN; int up = 0, dn = 0; for (int i = 0; i < h.length; i++) if (Math.abs(s[i] - h[i]) > 10) { if (s[i] > h[i]) up++; else dn++; }
        String note = String.format(Locale.UK, "White is the chest belt, teal is strap %s. Typical gap: %s bpm. More than 10 bpm apart for %d %% of the walk%s.", letter, one(g[0]), Math.round(100 * g[1]), up + dn == 0 ? "" : up >= 3 * dn ? ", mostly too high" : dn >= 3 * up ? ", mostly too low" : "");
        return new LightData.J().n("v", 1).s("page", "walk").s("title", LightLeads.fmt(from * 1000L, tz, "d MMMM") + ", walk, " + LightLeads.fmt(from * 1000L, tz, "HH:mm") + " to " + LightLeads.fmt(to * 1000L, tz, "HH:mm")).raw("ok", "true").s("head", walkHead(g[0], g[1]))
            .n("m0", LightData.minuteOf(from, tz)).n("s0", Math.floorMod(from, 60L)).n("step", BIN).n("lo", Math.floor(lo / 10) * 10).n("hi", Math.ceil(hi / 10) * 10).a("h", h, 0).raw("straps", "[" + new LightData.J().s("n", letter).a("v", s, 0).end() + "]").s("note", note)
            .sheet(new String[][] {
                { "Chest belt", "Heart rate from the time between beats, from the belt's own ECG. It is the reference here." },
                { "Strap", "The heart rate strap " + letter + " wrote down every second, from its green light, as it came. The app's own corrections for walking are not in it." },
                { "Each point", "The middle value of 10 seconds. Where a line breaks, nothing was recorded." },
                { "Red lines", "Where strap and belt are more than 10 bpm apart." },
                { "Other straps", "Straps B and C keep their heart rate in their own copy of the app, so this page shows only the strap of this copy." },
                { "Keep in mind", "One walk. While walking the light can count your steps in place of your heart. How tight the strap sits matters." } }).end();
    }
    static String one(double v) { return Double.isNaN(v) ? "\u2013" : v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.UK, "%.1f", v); }

    // ------------------------------------------------------------------ the sea
    static final int SEA_EVERY = 600, SEA_N = 150, SEA_MIN_ROWS = 6, SEA_CLEAR = 20, SEA_MAX = 72, MOVED_S = 10;
    static final class Row { long t; double rate = Double.NaN, sd; int moved; double[] y; }
    /** One minute of every ten of the night, from the ten-minute mark after bed. */
    static List<Row> sea(ChestAcc c, long bed, long end) {
        List<Row> o = new ArrayList<>(); List<ChestAcc.Win> w = c.minutes();
        for (long t = (bed + SEA_EVERY - 1) / SEA_EVERY * SEA_EVERY; t + 60 <= end && o.size() < SEA_MAX; t += SEA_EVERY) {
            int m = (int) Math.floorDiv(t - c.start() + 30, 60L); if (m < 0 || m >= w.size() || c.haveIn(m) < 55) continue;
            int a = m * 60, p = a, q = a + 60; while (p > 0 && a - p < 20 && c.haveAt(p - 1)) p--; while (q < c.seconds() && q - a - 60 < 20 && c.haveAt(q)) q++;
            Row r = new Row(); r.t = t; ChestAcc.Win x = w.get(m); r.moved = c.haveIn(m) - x.still; if (x.clear) r.rate = x.perMin;
            double best = -1; for (int k = 0; k < 3; k++) { double[] g = ProDsp.filtfilt(c.grid155(k, p, q), ProDsp.bandPass(0.1, 0.6, ChestAcc.FS)); double[] y = java.util.Arrays.copyOfRange(g, (a - p) * ChestAcc.FS, (a - p + 60) * ChestAcc.FS); double sd = ProDsp.std(y, 0); if (sd > best) { best = sd; r.y = y; } }
            r.sd = best; if (best > 0) o.add(r);
        }
        return o;
    }
    /** Middle rate of the clear minutes in the first and the last third of the night {first, last, minutes in the first, in the last, all of the night, minutes}. */
    static double[] thirds(ChestAcc c, long bed, long end) {
        List<ChestAcc.Win> w = c.minutes(); double[] a = new double[w.size()], z = new double[w.size()], all = new double[w.size()]; int na = 0, nz = 0, n = 0; long lo = Math.max(bed, c.start()), hi = Math.min(end, c.start() + c.seconds()), th = (hi - lo) / 3;
        for (ChestAcc.Win x : w) if (x.clear && x.start >= lo && x.start + 60 <= hi) { all[n++] = x.perMin; if (x.start < lo + th) a[na++] = x.perMin; else if (x.start >= hi - th) z[nz++] = x.perMin; }
        return new double[] { na == 0 ? Double.NaN : ProDsp.median(a, 0, na), nz == 0 ? Double.NaN : ProDsp.median(z, 0, nz), na, nz, n == 0 ? Double.NaN : ProDsp.median(all, 0, n), n };
    }
    static String seaHead(double[] th) { if (th[2] < SEA_CLEAR || th[3] < SEA_CLEAR) return "Your breathing, one minute from every ten"; double d = th[1] - th[0]; return d <= -1 ? "Your breathing was slower late in the night" : d >= 1 ? "Your breathing was faster late in the night" : "Your breathing rate was about the same early and late"; }

    static String seaJson(List<Row> l, double[] th, long bed, long end, TimeZone tz) {
        if (l == null || l.size() < SEA_MIN_ROWS) return null; StringBuilder b = new StringBuilder("["); boolean mv = false;
        for (Row r : l) { double[] y = new double[SEA_N]; for (int k = 0; k < SEA_N; k++) y[k] = Math.max(-2.4, Math.min(2.4, r.y[k * r.y.length / SEA_N] / r.sd)); boolean m = r.moved >= MOVED_S; mv |= m; if (b.length() > 1) b.append(','); b.append(new LightData.J().s("t", LightLeads.fmt(r.t * 1000L, tz, "HH:mm")).n("b", UsualRule.round(r.rate, 1)).n("mv", m ? 1 : 0).a("y", y, 2).end()); }
        String d0 = LightLeads.fmt(bed * 1000L, tz, "d MMMM"), d1 = LightLeads.fmt(end * 1000L, tz, "d MMMM"), m0 = LightLeads.fmt(bed * 1000L, tz, "MMMM"), m1 = LightLeads.fmt(end * 1000L, tz, "MMMM");
        String night = d0.equals(d1) ? "Night of " + d0 : "Night of " + (m0.equals(m1) ? LightLeads.fmt(bed * 1000L, tz, "d") : d0) + " to " + d1;
        String note = "Each wave is one real minute of your chest moving, one from every ten. " + (th[2] >= SEA_CLEAR && th[3] >= SEA_CLEAR ? String.format(Locale.UK, "Typical rate: %.1f breaths a minute in the first third of the night, %.1f in the last. ", th[0], th[1]) : "") + (mv ? "Gold rows: you moved. " : "") + "Each row is drawn to its own height.";
        return new LightData.J().n("v", 1).s("page", "sea").s("title", night + ", chest belt").raw("ok", "true").s("head", seaHead(th)).raw("rows", b.append(']').toString()).s("note", note)
            .sheet(new String[][] {
                { "One wave", "One minute from the belt's movement sensor, only the slow part: one breath in 2 to 10 seconds. Bed time is at the back, morning in front." },
                { "Breaths a minute", "Counted from that minute, the same way as the chest belt card on the Rest page. A dash means it was not clear enough to count." },
                { "Height", "Every row is stretched to the same height, so a tall wave is not a deep breath." },
                { "Gold", "You moved for " + MOVED_S + " seconds or more of that minute." },
                th[5] > 0 ? new String[] { "The whole night", String.format(Locale.UK, "Typical rate: %.1f breaths a minute, from %d clear minutes.", th[4], (int) th[5]) } : null,
                { "Keep in mind", "One night. Breathing changes with the stage of sleep, the way you lie and what you ate or drank." } }).end();
    }
}
