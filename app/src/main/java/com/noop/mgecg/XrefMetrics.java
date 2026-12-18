package com.noop.mgecg;

// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) words only: the strap's heart rate trails about 7 to 9 s (was 'about 7 s'; +6 s against the H10 R-R file, which itself trails the H10 ECG by 2.68 s). LAG_S = 7 and every number unchanged.
// FILE VERSION 0.129.0 (10 Dec 2026, XREF review): words: 'a strap move', 'the pulse under the strap' (a copy may sit on an ankle or arm, not a wrist); the breath rule in its own
//   helper (breaths: 2-10 s between up-crossings). Numbers unchanged.
// FILE VERSION 0.129.0 (10 Dec 2026, XREF): NEW (builder X). The five 'More from your data' estimates of the Recovery sphere page. Pure Java (no Android classes): tested off the phone
//   with synthetic fixtures (XrefMetricsTest) and checked against the design scripts (xref/dip2.py, arousal7b.py, rsa.py, hrr.py, pat.py) on the owner's 3-10 Dec strap records outside
//   the repository. Inputs: the MG strap's own per-second records (R18; no chest strap) and, for the pulse arrival, one ECG reading's R16 samples and R20 green-light samples.
//   Nothing is stored, sent to the strap or changed here. Each rule is one HOW_* line (the detail page prints it); too little data gives NaN with enough = false ('not enough data').
// was: //   R18 bytes read: 22 heart rate (smoothed by the strap, trails the ECG by about 7 s; 0 = none), 23 beat-interval count, 24-31 four interval slots (u16, ms), 41-44 acceleration step      // 0.144.0 TEXTS (was)
//   R18 bytes read: 22 heart rate (smoothed by the strap, trails the ECG by about 7 to 9 s; 0 = none), 23 beat-interval count, 24-31 four interval slots (u16, ms), 41-44 acceleration step      // 0.144.0 TEXTS
//   (float32, g), 81 bits 4-5 sleep state (2 = asleep; 0 awake, 1 settling), 108 pulse-strength index (int8; -128 = pulse lock lost).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

final class XrefMetrics {
    private XrefMetrics() {}

    // ------------------------------------------------------------------ the rules (one line each, printed on the detail pages)
    static final String HOW_DIP = "Night = median of the 5-minute average heart rate 23:00–07:00 (seconds with pulse lock; a 5-minute stretch counts with 150 s or more of them). "
            + "Day = median heart rate of still, awake minutes 07:00–23:00 the day before (55 s or more under 0.03 g, 40 s or more with pulse lock, strap awake). Dip = (day − night) ÷ day.";
    static final String HOW_AROUSAL = "Surge = the strap's heart rate 10 bpm or more over the median of its last 60 s within 10 s, held 3 s (moved back 7 s for the strap's lag; surges under 30 s apart are one). "
            + "Counted when the strap said asleep 30 s before it and a strap move over 0.05 g (±10 s) or a pulse-strength drop of 6 or more or lost pulse lock (−2 to +10 s) came with it; per hour asleep 23:00–07:00.";
    static final String HOW_RSA = "Beat-by-beat heart rate from the strap's own beat intervals, 4 points a second, kept to 0.1–0.5 Hz (6–30 breaths a minute); rise to fall of each breath (2–10 s long), "
            + "median per 5 minutes asleep and still (90 % or more of the seconds asleep and under 0.03 g, 10 breaths or more), median of those 5-minute stretches 23:00–07:00.";
    static final String HOW_SETTLE = "Burst = 30 s or more of 5-second average movement over 0.10 g after a still spell (60 % of the minute before under 0.05 g), then rest (70 % of the next 2 minutes under 0.05 g), "
            + "with the pulse-locked heart rate rising more than 5 bpm over its 2 minutes before. Seconds from the stop until 10 s in a row within 5 bpm of that start; median of the day 07:00–21:00. "
            // was: + "The strap's heart rate trails about 7 s, so this includes that lag.";      // 0.144.0 TEXTS (was)
            + "The strap's heart rate trails about 7 to 9 s, so this includes that lag.";      // 0.144.0 TEXTS
    static final String HOW_PAT = "ECG R peak (5–30 Hz) to the foot of the green-light pulse under the strap (where the tangent at its steepest rise meets the low point before it), beat by beat, "
            + "from the strap's own ECG and pulse records of that reading, both on the strap's sample clock; median of the still beats (no movement noted in that second or the next).";
    static final String MIN_DIP = "Needs 2 hours of 5-minute stretches at night and 10 still minutes by day.";
    static final String MIN_AROUSAL = "Needs 3 hours asleep with the strap's heart rate.";
    static final String MIN_RSA = "Needs 6 still, asleep 5-minute stretches with beat intervals.";
    static final String MIN_SETTLE = "Needs 2 timed bursts in the day.";
    static final String MIN_PAT = "Needs 30 still beats with both an ECG R peak and a pulse under the strap, the middle half of them within 80 ms of each other (wider = the beats disagree).";

    // ------------------------------------------------------------------ constants (the design scripts' values)
    static final int LAG_S = 7;                                   // byte 22 trails the ECG heart rate (D1: xcorr best at 7 s)
    static final double SURGE_BPM = 10.0; static final int SURGE_HOLD = 3, SURGE_WITHIN = 10, SURGE_BASE = 60; static final double SURGE_MERGE = 30.0;
    static final double MOVE_G = 0.05, PULSE_DROP = 6.0;
    static final int MIN_NIGHT_WIN = 24, MIN_STILL_MIN = 10, MIN_RSA_WIN = 6, MIN_BURSTS = 2, MIN_PAT_BEATS = 30;
    static final double MAX_PAT_IQR_MS = 80.0;                    // 74 readings 3-9 Dec: worn readings 5-56 ms wide, signal-generator runs 300+ (beats unrelated to a pulse)
    static final double MIN_ASLEEP_H = 3.0;

    // ------------------------------------------------------------------ per-second strap values on one contiguous grid of seconds
    static final class Grid {
        final long t0; final int n;
        final double[] hr, mv, p8;           // byte 22 (NaN = 0 / no record), acceleration step g (NaN = no record), byte 108 int8 (NaN = -128 / no record)
        final boolean[] lost, has;           // pulse lock lost (byte 108 == -128); a record is there
        final int[] st, cnt, slot;           // sleep state (-1 = no record); beat-interval count (<= 4); slots, 4 per second (ms)
        Grid(long t0, int n) {
            this.t0 = t0; this.n = Math.max(0, n);
            hr = new double[this.n]; mv = new double[this.n]; p8 = new double[this.n]; lost = new boolean[this.n]; has = new boolean[this.n];
            st = new int[this.n]; cnt = new int[this.n]; slot = new int[4 * this.n];
            Arrays.fill(hr, Double.NaN); Arrays.fill(mv, Double.NaN); Arrays.fill(p8, Double.NaN); Arrays.fill(st, -1);
        }
        int at(long ts) { long k = ts - t0; return k >= 0 && k < n ? (int) k : -1; }
        int records() { int c = 0; for (boolean b : has) if (b) c++; return c; }
    }

    private static int u8(byte[] b, int o) { return b[o] & 0xFF; }
    private static int u16(byte[] b, int o) { return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8); }
    private static int i32(byte[] b, int o) { return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8) | ((b[o + 2] & 0xFF) << 16) | ((b[o + 3] & 0xFF) << 24); }

    /** Puts one R18 record at second ts: byte i of the record is b[i - base] (base 0 = the whole 124-byte record; base 22 = the bytes 22..108 the data class reads). */
    static void put(Grid g, long ts, byte[] b, int base) {
        int k = g.at(ts);
        if (k < 0 || b == null || base < 0 || base > 22 || b.length < 109 - base) return;
        int h = u8(b, 22 - base); g.hr[k] = h == 0 ? Double.NaN : h;
        g.cnt[k] = Math.min(u8(b, 23 - base), 4);
        for (int j = 0; j < 4; j++) g.slot[4 * k + j] = u16(b, 24 + 2 * j - base);
        g.mv[k] = Float.intBitsToFloat(i32(b, 41 - base));
        g.st[k] = (u8(b, 81 - base) >> 4) & 3;
        int q = b[108 - base];
        g.lost[k] = q == -128; g.p8[k] = q == -128 ? Double.NaN : q;
        g.has[k] = true;
    }

    // ------------------------------------------------------------------ 1. NIGHT / DAY DIP
    static final class Dip { double value = Double.NaN, night = Double.NaN, day = Double.NaN; int nWin, nStill; boolean enough; }

    /** Night [n0, n1) in 5-minute stretches from n0; day [d0, d1) in minutes from d0 (the day before the night). = dip2.py. */
    static Dip dip(Grid g, long n0, long n1, long d0, long d1) {
        Dip r = new Dip();
        int W = (int) Math.max(0L, (n1 - n0) / 300L); double[] wm = new double[W]; int nw = 0;
        for (int w = 0; w < W; w++) {
            double s = 0; int c = 0;
            for (int i = 0; i < 300; i++) { int k = g.at(n0 + 300L * w + i); if (k < 0 || g.lost[k] || Double.isNaN(g.hr[k])) continue; s += g.hr[k]; c++; }
            if (c >= 150) wm[nw++] = s / c;
        }
        r.nWin = nw; r.night = median(wm, nw);
        int M = (int) Math.max(0L, (d1 - d0) / 60L); double[] dm = new double[M]; int nd = 0;
        for (int m = 0; m < M; m++) {
            int still = 0, c = 0; double s = 0; boolean awake = true;
            for (int i = 0; i < 60; i++) {
                int k = g.at(d0 + 60L * m + i);
                if (k < 0) { awake = false; continue; }
                if (!Double.isNaN(g.mv[k]) && g.mv[k] < 0.03) still++;
                if (!g.lost[k] && !Double.isNaN(g.hr[k])) { s += g.hr[k]; c++; }
                if (g.st[k] != 0 && g.st[k] != 1) awake = false;
            }
            if (still >= 55 && c >= 40 && awake) dm[nd++] = s / c;
        }
        r.nStill = nd; r.day = median(dm, nd);
        r.enough = r.nWin >= MIN_NIGHT_WIN && r.nStill >= MIN_STILL_MIN && !Double.isNaN(r.day) && r.day > 0;
        if (r.enough) r.value = 100.0 * (r.day - r.night) / r.day;
        return r;
    }

    // ------------------------------------------------------------------ 2. AROUSAL INDEX
    static final class Surge { long t; boolean move, weak; double rise = Double.NaN; }
    static final class Arousal {
        double perHour = Double.NaN, hoursAsleep, chancePct = Double.NaN, riseMed = Double.NaN; boolean enough;
        int surges, with, both, moveOnly, weakOnly, neither;
        final List<Surge> list = new ArrayList<>();
        long a0, a1; int[] hAll = new int[0], hBoth = new int[0], hOne = new int[0], hNone = new int[0]; int[] hAsleepMin = new int[0];
    }

    /** Strap heart rate on its own clock moved back LAG_S, as hr_surges sees it (MG_h10night.py): the event times, and the valid mask over [x0, x0 + valid.length). */
    static final class SurgeRun { long[] ev = new long[0]; long x0; boolean[] valid = new boolean[0]; double[] hv = new double[0]; }

    /** hr_surges on whole-second points (t ascending, v bpm). = MG_h10night.hr_surges with good all true and no exclusions. */
    static SurgeRun surges(long[] t, double[] v, int m) {
        SurgeRun out = new SurgeRun();
        if (m < 120) return out;
        long x0 = t[0]; int N = (int) (t[m - 1] - x0 + 1);
        double[] h1 = new double[N]; boolean[] valid = new boolean[N];
        int j = 0;
        for (int i = 0; i < N; i++) {
            long x = x0 + i;
            while (j < m && t[j] < x) j++;                       // searchsorted left
            int jj = Math.max(1, Math.min(m - 1, j));
            valid[i] = t[jj] - t[jj - 1] <= 3;
            if (j < m && t[j] == x) h1[i] = v[j];
            else { int a = Math.max(0, j - 1), b = Math.min(m - 1, j); h1[i] = b == a ? v[a] : (v[b] - v[a]) / (double) (t[b] - t[a]) * (double) (x - t[a]) + v[a]; }
        }
        double[] hv = new double[N];
        for (int i = 0; i < N; i++) hv[i] = valid[i] ? h1[i] : Double.NaN;
        out.x0 = x0; out.valid = valid; out.hv = hv;
        int B = SURGE_BASE;
        if (N < B + 20) return out;
        double[] thr = new double[N]; Arrays.fill(thr, Double.NaN);
        double[] buf = new double[B];
        for (int k = B; k < N; k++) {
            int c = 0; for (int i = k - B; i < k; i++) if (!Double.isNaN(hv[i])) buf[c++] = hv[i];
            if (c >= 0.75 * B) thr[k] = median(buf, c) + SURGE_BPM;
        }
        int w = SURGE_WITHIN, h = SURGE_HOLD;
        List<Long> cross = new ArrayList<>();
        for (int s = 0; s < N; s++) {
            if (Double.isNaN(thr[s]) || !valid[s] || !(h1[s] < thr[s])) continue;
            for (int i = 0; i < w; i++) {
                boolean all = true;
                for (int d = 0; d < h; d++) { int q = s + 1 + i + d; if (q >= N || !(hv[q] >= thr[s])) { all = false; break; } }
                if (all) { cross.add(x0 + s + 1 + i); break; }
            }
        }
        long[] cs = new long[cross.size()]; for (int i = 0; i < cs.length; i++) cs[i] = cross.get(i);
        Arrays.sort(cs);
        List<long[]> ev = new ArrayList<>();
        for (int i = 0; i < cs.length; i++) {
            if (i > 0 && cs[i] == cs[i - 1]) continue;
            if (!ev.isEmpty() && cs[i] - ev.get(ev.size() - 1)[1] < SURGE_MERGE) ev.get(ev.size() - 1)[1] = cs[i];
            else ev.add(new long[] { cs[i], cs[i] });
        }
        out.ev = new long[ev.size()]; for (int i = 0; i < out.ev.length; i++) out.ev[i] = ev.get(i)[0];
        return out;
    }

    private static boolean validAt(SurgeRun s, long x) { long i = x - s.x0; return i >= 0 && i < s.valid.length && s.valid[(int) i]; }

    /** {move, weak} around second t (strap clock): = arousal.py classify. */
    static boolean[] classify(Grid g, long t) {
        double mx = 0; for (long s = t - 10; s <= t + 10; s++) { int k = g.at(s); double v = k < 0 || Double.isNaN(g.mv[k]) ? 0.0 : g.mv[k]; if (v > mx) mx = v; }
        boolean move = mx > MOVE_G;
        double[] b = new double[55]; int nb = 0; for (long s = t - 60; s < t - 5; s++) { int k = g.at(s); if (k >= 0 && !Double.isNaN(g.p8[k])) b[nb++] = g.p8[k]; }
        double base = median(b, nb);
        boolean weak = false;
        for (long s = t - 2; s <= t + 10; s++) {
            int k = g.at(s); if (k < 0) continue;
            if (g.lost[k]) weak = true;
            if (!Double.isNaN(base) && !Double.isNaN(g.p8[k]) && g.p8[k] <= base - PULSE_DROP) weak = true;
        }
        return new boolean[] { move, weak };
    }

    /** Night [a0, a1): the strap's heart rate over [a0 - 3600, a1 + 600] (= arousal7b.py), per hour asleep. Hour bins of 3600 s from a0 (7 or 9 of them on a clock-change night). */
    static Arousal arousal(Grid g, long a0, long a1) {
        Arousal r = new Arousal(); r.a0 = a0; r.a1 = a1;
        long from = a0 - 3600, to = a1 + 600;
        int cap = (int) Math.max(0, to - from + 1); long[] t = new long[cap]; double[] v = new double[cap]; int m = 0;
        for (long s = from; s <= to; s++) { int k = g.at(s); if (k < 0 || Double.isNaN(g.hr[k])) continue; t[m] = s - LAG_S; v[m] = 60000.0 / (60000.0 / g.hr[k]); m++; }
        SurgeRun sr = surges(t, v, m);
        long asleep = 0;
        for (long s = a0; s < a1; s++) { int k = g.at(s); if (k >= 0 && g.st[k] == 2 && validAt(sr, s)) asleep++; }
        r.hoursAsleep = asleep / 3600.0;
        int H = (int) Math.max(0L, (a1 - a0 + 3599) / 3600L);
        r.hAll = new int[H]; r.hBoth = new int[H]; r.hOne = new int[H]; r.hNone = new int[H]; r.hAsleepMin = new int[H];
        for (int hb = 0; hb < H; hb++) { long h0 = a0 + 3600L * hb, h1 = Math.min(a1, h0 + 3600L); int c = 0; for (long s = h0; s < h1; s++) { int k = g.at(s); if (k >= 0 && g.st[k] == 2 && validAt(sr, s)) c++; } r.hAsleepMin[hb] = Math.round(c / 60f); }
        List<Double> rises = new ArrayList<>();
        for (long e : sr.ev) {
            if (e < a0 || e >= a1) continue;
            int k30 = g.at(e - 30); if (k30 < 0 || g.st[k30] != 2) continue;
            boolean[] c = classify(g, e);
            Surge x = new Surge(); x.t = e; x.move = c[0]; x.weak = c[1];
            double[] pre = new double[60]; int np = 0; double post = Double.NaN;
            for (long s = e - 60; s < e - 2; s++) { long i = s - sr.x0; if (i >= 0 && i < sr.hv.length && !Double.isNaN(sr.hv[(int) i])) pre[np++] = sr.hv[(int) i]; }
            for (long s = e; s < e + 15; s++) { long i = s - sr.x0; if (i >= 0 && i < sr.hv.length && !Double.isNaN(sr.hv[(int) i])) post = Double.isNaN(post) ? sr.hv[(int) i] : Math.max(post, sr.hv[(int) i]); }
            if (np > 20 && !Double.isNaN(post)) { x.rise = post - median(pre, np); rises.add(x.rise); }
            r.list.add(x); r.surges++;
            if (x.move && x.weak) r.both++; else if (x.move) r.moveOnly++; else if (x.weak) r.weakOnly++; else r.neither++;
            int hb = (int) ((e - a0) / 3600L);
            if (hb >= 0 && hb < H) { r.hAll[hb]++; if (x.move && x.weak) r.hBoth[hb]++; else if (x.move || x.weak) r.hOne[hb]++; else r.hNone[hb]++; }
        }
        r.with = r.both + r.moveOnly + r.weakOnly;
        double[] ra = new double[rises.size()]; for (int i = 0; i < ra.length; i++) ra[i] = rises.get(i); r.riseMed = median(ra, ra.length);
        int tried = 0, hit = 0;                                   // chance: every 30th sleeping second (state 1 or 2), as arousal.py's random moments
        for (long s = a0 + 60; s < a1 - 20; s += 30) { int k = g.at(s); if (k < 0 || (g.st[k] != 1 && g.st[k] != 2)) continue; boolean[] c = classify(g, s); tried++; if (c[0] || c[1]) hit++; }
        if (tried >= 20) r.chancePct = 100.0 * hit / tried;
        r.enough = r.hoursAsleep >= MIN_ASLEEP_H;
        if (r.enough) r.perHour = r.with / r.hoursAsleep;
        return r;
    }

    /** One character a minute over [from, to): '2' mostly asleep, '1' mostly settling, '0' otherwise ('-' no record); upper-case letters A/B/C = the same with a strap move over 0.05 g. */
    static String timeline(Grid g, long from, long to) {
        int n = (int) Math.max(0L, (to - from) / 60L); StringBuilder sb = new StringBuilder(n);
        for (int m = 0; m < n; m++) {
            int a = 0, s1 = 0, rec = 0; double mx = 0;
            for (int i = 0; i < 60; i++) { int k = g.at(from + 60L * m + i); if (k < 0 || !g.has[k]) continue; rec++; if (g.st[k] == 2) a++; else if (g.st[k] == 1) s1++; if (!Double.isNaN(g.mv[k]) && g.mv[k] > mx) mx = g.mv[k]; }
            char c = rec == 0 ? '-' : a > 30 ? '2' : s1 > 30 ? '1' : '0';
            if (rec > 0 && mx > MOVE_G) c = c == '2' ? 'C' : c == '1' ? 'B' : 'A';
            sb.append(c);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ 3. BREATHING SWING (RSA gain)
    static final class Rsa { double value = Double.NaN, breathsPerMin = Double.NaN, q25 = Double.NaN, q75 = Double.NaN; int windows; boolean enough; }

    /** The strap's beats in [from, to] (record seconds): times chained from the record stamps, intervals ms, and the good mask (= rsa.py). Returns {t, ibiMs, good(1/0)}. */
    static double[][] beats(Grid g, long from, long to) {
        int cap = 0; for (long s = from; s <= to; s++) { int k = g.at(s); if (k >= 0) cap += g.cnt[k]; }
        double[] tt = new double[cap], ii = new double[cap]; int m = 0;
        for (long s = from; s <= to; s++) {
            int k = g.at(s); if (k < 0 || g.cnt[k] <= 0) continue;
            int n = g.cnt[k]; double[] v = new double[n]; for (int j = 0; j < n; j++) v[j] = g.slot[4 * k + j] / 1000.0;
            double[] rc = new double[n]; double acc = 0; for (int j = n - 1; j >= 0; j--) { acc += v[j]; rc[j] = acc; }      // cumsum(v[::-1])[::-1]
            for (int j = 0; j < n; j++) { tt[m] = s - (rc[j] - v[j]); ii[m] = v[j]; m++; }
        }
        double[] tc = Arrays.copyOf(tt, m), ms = new double[m], good = new double[m];
        for (int k = 1; k < m; k++) { double c = tc[k - 1] + ii[k]; if (Math.abs(c - tt[k]) < 1.0) tc[k] = c; }
        for (int k = 0; k < m; k++) ms[k] = ii[k] * 1000.0;
        double[] med = medfilt(ms, 11);
        for (int k = 0; k < m; k++) good[k] = ii[k] > 0.3 && ii[k] < 2.0 && Math.abs(ms[k] - med[k]) <= 0.2 * med[k] ? 1 : 0;
        return new double[][] { tc, ms, good };
    }

    /** Night [a0, a1): beats from [a0 - 600, a1 + 600]; 5-minute stretches from a0. = rsa.py rsa_night on the strap's slots. */
    static Rsa rsa(Grid g, long a0, long a1) {
        Rsa r = new Rsa();
        double[][] B = beats(g, a0 - 600, a1 + 600);
        int m = 0; for (double x : B[2]) if (x > 0) m++;
        double[] t = new double[m], v = new double[m]; int q = 0;
        for (int k = 0; k < B[0].length; k++) if (B[2][k] > 0) { t[q] = B[0][k]; v[q] = 60000.0 / B[1][k]; q++; }
        int win = 300; List<Double> vals = new ArrayList<>(), rates = new ArrayList<>();
        for (long w0 = a0; w0 <= a1 - win; w0 += win) {
            int i0 = lower(t, w0 - 5.0), i1 = lower(t, w0 + win + 5.0);
            if (i1 - i0 < 150) continue;
            if (t[i0] > w0 + 2 || t[i1 - 1] < w0 + win - 2) continue;
            boolean gap = false; for (int k = i0 + 1; k < i1; k++) if (t[k] - t[k - 1] > 3.0) { gap = true; break; }
            if (gap) continue;
            int asl = 0, still = 0;
            for (int i = 0; i < win; i++) { int k = g.at(w0 + i); if (k < 0) continue; if (g.st[k] == 2) asl++; if (!Double.isNaN(g.mv[k]) && g.mv[k] < 0.03) still++; }
            if (asl < 0.9 * win || still < 0.9 * win) continue;
            double[] gg = new double[win * 4]; for (int i = 0; i < gg.length; i++) gg[i] = w0 + i / 4.0;
            double[] x = interp(gg, t, v, i0, i1);
            double[] hf = bandPass(x, 4.0, 0.1, 0.5);
            double[] a = breaths(hf);
            if (a.length >= 10) { vals.add(median(a, a.length)); rates.add(a.length / (win / 60.0)); }
        }
        r.windows = vals.size();
        double[] va = new double[vals.size()], ra = new double[rates.size()]; for (int i = 0; i < va.length; i++) { va[i] = vals.get(i); ra[i] = rates.get(i); }
        r.breathsPerMin = median(ra, ra.length);
        if (va.length > 0) { double[] s = va.clone(); Arrays.sort(s); r.q25 = pct(s, 25); r.q75 = pct(s, 75); }
        r.enough = r.windows >= MIN_RSA_WIN;
        if (r.enough) r.value = median(va, va.length);
        return r;
    }

    /** Rise to fall of each breath in a band-passed 4 Hz series: between two up-crossings (h[i] < 0 <= h[i + 1]) 8 to 40 points apart (2-10 s), max - min. = rsa.py. */
    static double[] breaths(double[] h) {
        List<Double> amps = new ArrayList<>(); int prev = -1;
        for (int i = 0; i + 1 < h.length; i++) {
            if (!(h[i] < 0 && h[i + 1] >= 0)) continue;
            if (prev >= 0 && i - prev >= 8 && i - prev <= 40) { double mx = h[prev], mn = h[prev]; for (int k = prev; k < i; k++) { mx = Math.max(mx, h[k]); mn = Math.min(mn, h[k]); } amps.add(mx - mn); }
            prev = i;
        }
        double[] a = new double[amps.size()]; for (int i = 0; i < a.length; i++) a[i] = amps.get(i);
        return a;
    }

    // ------------------------------------------------------------------ 4. SETTLING AFTER WORK
    static final class Burst { long t; int dur; double base = Double.NaN, peak = Double.NaN, lat = Double.NaN; }
    static final class Settle { double value = Double.NaN, q25 = Double.NaN, q75 = Double.NaN; int bursts, timed; boolean enough; final List<Burst> list = new ArrayList<>(); }

    /** Day [d0, d1) (07:00-21:00). = hrr.py. */
    static Settle settling(Grid g, long d0, long d1) {
        Settle r = new Settle();
        int n = (int) Math.max(0L, d1 - d0);
        double[] mv = new double[n], hr = new double[n];
        for (int i = 0; i < n; i++) { int k = g.at(d0 + i); mv[i] = k < 0 || Double.isNaN(g.mv[k]) ? 0.0 : g.mv[k]; hr[i] = k < 0 || g.lost[k] ? Double.NaN : g.hr[k]; }
        boolean[] on = new boolean[n];
        for (int i = 0; i < n; i++) { double s = 0; for (int j = -2; j <= 2; j++) { int q = i + j; if (q >= 0 && q < n) s += mv[q] * 0.2; } on[i] = s > 0.10; }
        List<int[]> M = new ArrayList<>();
        for (int i = 0; i < n; ) {
            if (!on[i]) { i++; continue; }
            int a = i; while (i < n && on[i]) i++;
            if (!M.isEmpty() && a - M.get(M.size() - 1)[1] < 20) M.get(M.size() - 1)[1] = i; else M.add(new int[] { a, i });
        }
        for (int[] ab : M) {
            int a = ab[0], b = ab[1];
            if (b - a < 30 || a < 120 || b + 180 > n) continue;
            if (frac(mv, a - 60, a - 5, 0.05) < 0.6) continue;
            if (finite(hr, a - 120, a - 5) < 20) continue;
            if (frac(mv, b, b + 120, 0.05) < 0.7) continue;
            if (finite(hr, b, b + 60) < 15) continue;
            double base = nanmedian(hr, a - 120, a - 5);
            double[] hs = new double[180];
            for (int i = 0; i < 180; i++) hs[i] = nanmedian(hr, b + Math.max(0, i - 2), b + Math.min(180, i + 3));
            double pk = Double.NaN; for (int i = 0; i < 40; i++) if (!Double.isNaN(hs[i])) pk = Double.isNaN(pk) ? hs[i] : Math.max(pk, hs[i]);
            if (!(pk > base + 5)) continue;
            double lat = Double.NaN;
            for (int i = 0; i < 170; i++) { boolean all = true; for (int q = i; q < i + 10; q++) if (!(hs[q] <= base + 5)) { all = false; break; } if (all) { lat = i; break; } }
            Burst x = new Burst(); x.t = d0 + a; x.dur = b - a; x.base = base; x.peak = pk; x.lat = lat; r.list.add(x);
        }
        r.bursts = r.list.size();
        double[] l = new double[r.bursts]; int c = 0; for (Burst x : r.list) if (!Double.isNaN(x.lat)) l[c++] = x.lat;
        r.timed = c;
        if (c > 0) { double[] s = Arrays.copyOf(l, c); Arrays.sort(s); r.q25 = pct(s, 25); r.q75 = pct(s, 75); }
        r.enough = c >= MIN_BURSTS;
        if (r.enough) r.value = median(l, c);
        return r;
    }

    // ------------------------------------------------------------------ 5. PULSE ARRIVAL
    static final class Pat { double value = Double.NaN, q25 = Double.NaN, q75 = Double.NaN; int beats, rPeaks; boolean enough; double[] ms = new double[0], at = new double[0]; }

    /** One reading: ECG (times s, values, bad = rail or lead off) and the green slot-A light (times s ascending, raw counts; more blood = less light), t0 = the reading's start second, moving =
     *  seconds from t0 with movement. = pat.py (foot by tangent). */
    static Pat pat(double[] et, double[] ex, boolean[] ebad, double[] ot, double[] ox, double t0, Set<Integer> moving) {
        Pat P = new Pat();
        int ne = et == null ? 0 : Math.min(et.length, Math.min(ex.length, ebad.length)), no = ot == null ? 0 : Math.min(ot.length, ox.length);
        if (ne < 1000 || no < 150) return P;
        double[] tR = rPeaks(et, ex, ebad, ne);
        P.rPeaks = tR.length;
        if (tR.length < 3) return P;
        double[] xo = new double[no]; for (int i = 0; i < no; i++) xo[i] = -ox[i];
        double[] xf = bandPass(xo, 50.0, 0.5, 8.0);
        Opt o = new Opt(ot, xf, no);
        List<Double> out = new ArrayList<>(), at = new ArrayList<>();
        for (int i = 0; i + 1 < tR.length; i++) {
            double t = tR[i];
            if (moving != null) { long s = (long) (t - t0); if (moving.contains((int) s) || moving.contains((int) s + 1)) continue; }
            int a = o.ss(t + 0.10), b = o.ss(Math.min(t + 0.60, tR[i + 1] + 0.10));
            if (b - a < 100 || a - 100 < 0 || o.gap(a, b)) continue;
            int lo = a - 101, hi = b + 1;                                // xs over [lo, hi), d1 over [a, b)
            double[] xs = new double[hi - lo];
            for (int k = lo; k < hi; k++) { double s = 0; for (int q = k - 10; q <= k + 10; q++) s += o.xu(q) * (1.0 / 21.0); xs[k - lo] = s; }
            int j = -1; double best = 0;
            for (int k = a; k < b; k++) { double d1 = o.d1(xs, lo, k); if (j < 0 || d1 > best) { best = d1; j = k; } }
            if (!(best > 0)) continue;
            int a2 = Math.max(a - 100, j - 250), m0 = a2; for (int k = a2; k < j; k++) if (xs[k - lo] < xs[m0 - lo]) m0 = k;
            double ft = o.tu(j) - (xs[j - lo] - xs[m0 - lo]) / best;
            out.add((ft - t) * 1000.0); at.add(t);
        }
        P.beats = out.size(); P.ms = new double[out.size()]; P.at = new double[out.size()]; for (int i = 0; i < P.ms.length; i++) { P.ms[i] = out.get(i); P.at[i] = at.get(i); }
        if (P.ms.length > 0) { double[] s = P.ms.clone(); Arrays.sort(s); P.q25 = pct(s, 25); P.q75 = pct(s, 75); }
        P.enough = P.beats >= MIN_PAT_BEATS && P.q75 - P.q25 <= MAX_PAT_IQR_MS;
        if (P.enough) { double[] s = P.ms.clone(); Arrays.sort(s); P.value = pct(s, 50); }
        return P;
    }

    /** The optical series on numpy's 1 kHz grid (arange(to[0], to[-1], 0.001): its step is (to0 + 0.001) - to0 on this clock), interpolated, with the gaps over 0.05 s. */
    private static final class Opt {
        final double[] t, f; final int n, L; final double t0, dt; final List<double[]> gaps = new ArrayList<>();
        Opt(double[] t, double[] f, int n) {
            this.t = t; this.f = f; this.n = n; t0 = t[0]; dt = (t0 + 0.001) - t0; L = (int) Math.ceil((t[n - 1] - t0) / 0.001);
            for (int k = 0; k + 1 < n; k++) if (t[k + 1] - t[k] > 0.05) gaps.add(new double[] { t[k], t[k + 1] });
        }
        double tu(int i) { return i == 0 ? t0 : t0 + i * dt; }
        int ss(double v) {                                             // searchsorted(tu, v)
            int i = (int) Math.ceil((v - t0) / dt); i = Math.max(0, Math.min(L, i));
            while (i > 0 && tu(i - 1) >= v) i--;
            while (i < L && tu(i) < v) i++;
            return i;
        }
        boolean gap(int a, int b) { if (b <= a) return false; double x0 = tu(a), x1 = tu(b - 1); for (double[] g : gaps) if (x1 >= g[0] && x0 <= g[1]) return true; return false; }
        double xu(int i) {                                             // interp(tu, t, f) with zeros outside [0, L) (np.convolve 'same')
            if (i < 0 || i >= L) return 0.0;
            double x = tu(i); int j = lower(t, x, 0, n);
            if (j < n && t[j] == x) return f[j];
            if (j <= 0) return f[0];
            if (j >= n) return f[n - 1];
            return (f[j] - f[j - 1]) / (t[j] - t[j - 1]) * (x - t[j - 1]) + f[j - 1];
        }
        double d1(double[] xs, int lo, int k) {                        // np.gradient(xs, 0.001)
            if (k <= 0) return (xs[1 - lo] - xs[0 - lo]) / 0.001;
            if (k >= L - 1) return (xs[k - lo] - xs[k - 1 - lo]) / 0.001;
            return (xs[k + 1 - lo] - xs[k - 1 - lo]) / (2.0 * 0.001);
        }
    }

    /** R peaks (times) of an ECG: 5-30 Hz, |x| over 0.45 x its 99th percentile, local maxima 300 ms apart (the larger kept), then the raw peak within +-20 ms; bad samples dropped. = pat.py. */
    static double[] rPeaks(double[] et, double[] ex, boolean[] bad, int n) {
        double[] s = Arrays.copyOf(ex, n); Arrays.sort(s); double med = pct(s, 50);
        double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = bad[i] ? med : ex[i];
        double[] xf = bandPassChunked(x, 500.0, 5.0, 30.0);
        double[] env = new double[n]; for (int i = 0; i < n; i++) env[i] = Math.abs(xf[i]);
        double[] es = env.clone(); Arrays.sort(es); double thr = 0.45 * pct(es, 99);
        List<Integer> R = new ArrayList<>();
        for (int c = 0; c < n; c++) {
            double prev = env[(c - 1 + n) % n], next = env[(c + 1) % n];
            if (!(env[c] > thr && env[c] >= prev && env[c] >= next)) continue;
            if (!R.isEmpty() && c - R.get(R.size() - 1) < 150) { if (env[c] > env[R.get(R.size() - 1)]) R.set(R.size() - 1, c); continue; }
            R.add(c);
        }
        if (R.isEmpty()) return new double[0];
        double[] d = new double[R.size()]; for (int i = 0; i < d.length; i++) d[i] = ex[R.get(i)] - med;
        Arrays.sort(d); double sm = pct(d, 50); double sgn = sm > 0 ? 1 : sm < 0 ? -1 : 0;
        List<Double> out = new ArrayList<>();
        for (int r : R) {
            int lo = Math.max(0, r - 10), hi = Math.min(n, r + 10), best = lo;
            for (int k = lo; k < hi; k++) if (sgn * ex[k] > sgn * ex[best]) best = k;
            int rr = r - 10 + (best - lo);
            if (rr < 0 || rr >= n || bad[rr]) continue;
            out.add(et[rr]);
        }
        double[] o = new double[out.size()]; for (int i = 0; i < o.length; i++) o[i] = out.get(i);
        return o;
    }

    // ------------------------------------------------------------------ the 'your usual' band (UsualRule's middle half, here only from 7 values on)
    static final int USUAL_MIN = 7;

    /** {p25, median, p75} of the values with stamp in [cut - days*86400, cut) (NaN skipped), or null with fewer than USUAL_MIN. */
    static double[] usual(long[] stamp, double[] v, long cut, int days) {
        int n = stamp == null || v == null ? 0 : Math.min(stamp.length, v.length); double[] b = new double[n]; int k = 0;
        for (int i = 0; i < n; i++) if (!Double.isNaN(v[i]) && stamp[i] < cut && stamp[i] >= cut - days * 86400L) b[k++] = v[i];
        if (k < USUAL_MIN) return null;
        UsualRule.Band bd = UsualRule.ofValues(b, k);
        return new double[] { bd.p25, bd.med, bd.p75, k };
    }

    // ------------------------------------------------------------------ small numerics
    static double median(double[] a, int n) {
        if (n <= 0) return Double.NaN;
        double[] s = Arrays.copyOf(a, n); Arrays.sort(s);
        return n % 2 == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]);
    }

    /** numpy percentile (linear) of an ASCENDING array. */
    static double pct(double[] s, double p) {
        int n = s.length; if (n == 0) return Double.NaN; if (n == 1) return s[0];
        double pos = p / 100.0 * (n - 1); int i = (int) Math.floor(pos); double f = pos - i;
        if (i + 1 >= n) return s[n - 1];
        double d = s[i + 1] - s[i];
        return f >= 0.5 ? s[i + 1] - d * (1 - f) : s[i] + d * f;
    }

    static double nanmedian(double[] a, int from, int to) {
        from = Math.max(0, from); to = Math.min(a.length, to);
        double[] b = new double[Math.max(0, to - from)]; int k = 0; for (int i = from; i < to; i++) if (!Double.isNaN(a[i])) b[k++] = a[i];
        return median(b, k);
    }

    private static int finite(double[] a, int from, int to) { int c = 0; for (int i = Math.max(0, from); i < Math.min(a.length, to); i++) if (!Double.isNaN(a[i])) c++; return c; }
    private static double frac(double[] a, int from, int to, double lim) { int c = 0, n = 0; for (int i = Math.max(0, from); i < Math.min(a.length, to); i++) { n++; if (a[i] < lim) c++; } return n == 0 ? 0 : c / (double) n; }

    /** Median of the n values i-h..i+h, ends padded with the end value (= MG_h10night.medfilt). */
    static double[] medfilt(double[] x, int w) {
        int n = x.length, h = w / 2; double[] out = new double[n], b = new double[w];
        for (int i = 0; i < n; i++) { for (int j = 0; j < w; j++) { int q = Math.max(0, Math.min(n - 1, i - h + j)); b[j] = x[q]; } out[i] = median(b, w); }
        return out;
    }

    /** First index in [from, to) with a[i] >= v (a ascending). */
    static int lower(double[] a, double v, int from, int to) { int lo = from, hi = to; while (lo < hi) { int m = (lo + hi) >>> 1; if (a[m] < v) lo = m + 1; else hi = m; } return lo; }
    static int lower(double[] a, double v) { return lower(a, v, 0, a.length); }

    /** np.interp(x, t[i0:i1], v[i0:i1]) (ends held). */
    static double[] interp(double[] x, double[] t, double[] v, int i0, int i1) {
        double[] y = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double xv = x[i]; int j = lower(t, xv, i0, i1);
            if (j < i1 && t[j] == xv) y[i] = v[j];
            else if (j <= i0) y[i] = v[i0];
            else if (j >= i1) y[i] = v[i1 - 1];
            else y[i] = (v[j] - v[j - 1]) / (t[j] - t[j - 1]) * (xv - t[j - 1]) + v[j - 1];
        }
        return y;
    }

    // ------------------------------------------------------------------ the brick-wall band-pass of the design scripts (FFT, bins outside [lo, hi] set to zero)
    /** x minus its mean, every DFT bin with frequency below lo or above hi set to zero, back again (= numpy irfft(rfft) of the scripts' bp()). Any length (Bluestein). */
    static double[] bandPass(double[] x, double fs, double lo, double hi) {
        int n = x.length; if (n == 0) return new double[0];
        double mean = 0; for (double v : x) mean += v; mean /= n;
        double[] re = new double[n], im = new double[n]; for (int i = 0; i < n; i++) re[i] = x[i] - mean;
        dft(re, im, false);
        double val = 1.0 / (n * (1.0 / fs));
        for (int k = 0; k <= n / 2; k++) {
            double f = k * val;
            if (f < lo || f > hi) { re[k] = 0; im[k] = 0; if (k > 0) { re[n - k] = 0; im[n - k] = 0; } }
            else if (k > 0 && k < n - k) { re[n - k] = re[k]; im[n - k] = -im[k]; }
        }
        dft(re, im, true);
        double[] y = new double[n]; for (int i = 0; i < n; i++) y[i] = re[i] / n;
        return y;
    }

    static final int SINGLE = 131072, PIECE = 65536, OVERLAP = 8192;

    /** bandPass on the whole series up to SINGLE samples (about 4 min at 500 Hz; exact, = the scripts); longer series in PIECE pieces with OVERLAP samples either side (memory), the middle of each kept. */
    static double[] bandPassChunked(double[] x, double fs, double lo, double hi) {
        int n = x.length; if (n <= SINGLE) return bandPass(x, fs, lo, hi);
        double[] y = new double[n];
        for (int s = 0; s < n; s += PIECE) {
            int a = Math.max(0, s - OVERLAP), b = Math.min(n, s + PIECE + OVERLAP);
            double[] part = bandPass(Arrays.copyOfRange(x, a, b), fs, lo, hi);
            for (int i = s; i < Math.min(n, s + PIECE); i++) y[i] = part[i - a];
        }
        return y;
    }

    /** In-place DFT of any length (radix 2 when the length is a power of two, else Bluestein). inverse = no 1/n. */
    static void dft(double[] re, double[] im, boolean inverse) {
        int n = re.length; if (n <= 1) return;
        if ((n & (n - 1)) == 0) { fft2(re, im, inverse); return; }
        int M = 1; while (M < 2 * n - 1) M <<= 1;
        double sg = inverse ? 1 : -1;
        double[] wr = new double[n], wi = new double[n];
        for (int k = 0; k < n; k++) { long kk = ((long) k * k) % (2L * n); double ang = sg * Math.PI * kk / n; wr[k] = Math.cos(ang); wi[k] = Math.sin(ang); }
        double[] ar = new double[M], ai = new double[M], br = new double[M], bi = new double[M];
        for (int k = 0; k < n; k++) { ar[k] = re[k] * wr[k] - im[k] * wi[k]; ai[k] = re[k] * wi[k] + im[k] * wr[k]; }
        br[0] = wr[0]; bi[0] = -wi[0];
        for (int k = 1; k < n; k++) { br[k] = wr[k]; bi[k] = -wi[k]; br[M - k] = wr[k]; bi[M - k] = -wi[k]; }
        fft2(ar, ai, false); fft2(br, bi, false);
        for (int k = 0; k < M; k++) { double r = ar[k] * br[k] - ai[k] * bi[k], i = ar[k] * bi[k] + ai[k] * br[k]; ar[k] = r; ai[k] = i; }
        fft2(ar, ai, true);
        for (int k = 0; k < n; k++) { double r = ar[k] / M, i = ai[k] / M; re[k] = r * wr[k] - i * wi[k]; im[k] = r * wi[k] + i * wr[k]; }
    }

    /** Radix-2 in place (length a power of two). inverse = no 1/n. */
    static void fft2(double[] re, double[] im, boolean inverse) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) { int bit = n >> 1; for (; (j & bit) != 0; bit >>= 1) j ^= bit; j ^= bit; if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; } }
        double sg = inverse ? 1 : -1;
        for (int len = 2; len <= n; len <<= 1) {
            int h = len >> 1; double ang = sg * 2 * Math.PI / len;
            for (int k = 0; k < h; k++) {
                double wr = Math.cos(ang * k), wi = Math.sin(ang * k);
                for (int i = k; i < n; i += len) {
                    int j = i + h; double xr = re[j] * wr - im[j] * wi, xi = re[j] * wi + im[j] * wr;
                    re[j] = re[i] - xr; im[j] = im[i] - xi; re[i] += xr; im[i] += xi;
                }
            }
        }
    }
}
