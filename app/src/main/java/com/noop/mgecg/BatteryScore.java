package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW, pure Java (no Android). Scores one battery reading after its pull: the lag of the played design in the strap's R16 stream
//   (truth vs strap, start and end, drift), the lead-on index and the start frame (G7 / G8), the truth beats on the strap clock aligned to the reading's own 118 B, own118
//   (CrossChecks) and own119 with its identities (CrossChecks.own119 / ids119), the per-second census of the R16 header bytes, and the tests of every hypothesis the reading can
//   decide (HypothesisBank). Output: notes bat_*, rows for battery_truth_ / battery_frames_ / battery_score_<s>.csv. Never throws.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

final class BatteryScore {
    private BatteryScore() {}

    static final int FS = 500;
    /** The strap's fiducial of the beat at B lies in [B - g / 2, B + g / 2) (B on its g-ms grid) and every other beat keeps its offset to that one only on a lattice design (all RR multiples
     *  of 8 ms, identical beats: each beat meets the 2-ms sampling at the same phase); elsewhere JITTER_MS more either way. A prediction counts only when it holds at every phase. */
    static final double JITTER_MS = 2.0; static final int EPS_N = 9;
    /** The phases (ms) a prediction must hold over: g / 2 (+ JITTER_MS off the lattice), kept 0.08 ms off the rounding ties. */
    static double[] eps(int g, boolean lattice) { double h = g / 2.0 + (lattice ? 0 : JITTER_MS) - 0.08; double[] e = new double[EPS_N]; for (int i = 0; i < EPS_N; i++) e[i] = -h + 2 * h * i / (EPS_N - 1); return e; }
    /** All intervals of the design multiples of 8 ms (beats on one 8-ms lattice). */
    static boolean lattice(EcgDesigns.Design d) {
        if (d == null || d.bt.length < 2) return false;
        for (int i = 0; i + 1 < d.bt.length; i++) { double v = (d.bt[i + 1] - d.bt[i]) * 1000 / 8; if (Math.abs(v - Math.rint(v)) > 1e-6) return false; }
        if (d.amps != null) for (double a : d.amps) if (a != d.amps[0]) return false;
        return d.sec == null && d.qrsW == null;
    }
    /** Largest |our mapped beat - B| accepted (ms), and the A cross-check tolerance. */
    static final double ALIGN_MAX_MS = 40, A_TOL_MS = 10;
    /** A play stamp further than this from the measured lag flags the reading (ecgapp). */
    static final double STAMP_FLAG_S = 0.15;
    /** Lowest normalised correlation of design and record for a valid lag. */
    static final double MIN_CORR = 0.5;

    // ------------------------------------------------------------------ input / output
    static final class Input {
        String reading = "", sessionKey = ""; long startSec; int session, step;
        EcgDesigns.Design d; double off48S;                 // lead trim applied (s; > 0 = the start of the file was skipped)
        List<byte[]> f16 = new ArrayList<>(), f17 = new ArrayList<>();
        List<StrapEvents.Raw> ev118 = new ArrayList<>(), ev119 = new ArrayList<>(); long endSec;
        double elAudio0S = Double.NaN;                      // reading-clock second at which audio sample 0 was heard (AudioTrack time stamps)
        double s0CalS = Double.NaN;                         // calibration: reading-clock second of stream sample 0 (median of earlier readings)
        double playStrapS = Double.NaN; long playTsNs; String playMode = ""; int stampN;
    }

    static final class Result {
        final Map<String, String> notes = new LinkedHashMap<>();
        final StringBuilder truth = new StringBuilder(), frames = new StringBuilder(), score = new StringBuilder();
        boolean lagOk, aligned; double lagS = Double.NaN, corr = Double.NaN, s0S = Double.NaN; int g = -1, result = -1; String why = "";
        final List<String> tested = new ArrayList<>();
    }

    // ------------------------------------------------------------------ the R16 stream
    static final class Stream {
        double[] x = new double[0]; boolean[] on = new boolean[0], have = new boolean[0]; int c = -1; long f1 = -1, last = -1; int n0;
        final TreeMap<Long, byte[]> byC = new TreeMap<>();
    }
    /** Contiguous stream from the reading's first sample (first record ~245 samples, then 500; a missing record passes on the strap's clock), lead-on index c as StrapDecode.mapRecords. */
    static Stream stream(List<byte[]> f16) {
        Stream s = new Stream(); if (f16 == null) return s;
        for (byte[] f : f16) if (f != null && f.length == 1584) s.byC.put(ProAnalysis.u32(f, 11), f);
        for (Map.Entry<Long, byte[]> e : s.byC.entrySet()) if (EcgWhoopSpec.r16Count(e.getValue()) > 0) { if (s.f1 < 0) s.f1 = e.getKey(); s.last = e.getKey(); }
        if (s.f1 < 0 || s.last - s.f1 > 3600) return s;
        s.n0 = Math.min(500, EcgWhoopSpec.r16Count(s.byC.get(s.f1))); int N = s.n0 + 500 * (int) (s.last - s.f1);
        s.x = new double[N]; s.on = new boolean[N]; s.have = new boolean[N];
        int k = 0, run = 0, runStart = -1;
        for (long ctr = s.f1; ctr <= s.last; ctr++) {
            int want = ctr == s.f1 ? s.n0 : 500; byte[] f = s.byC.get(ctr);
            if (f == null) { k += want; run = 0; continue; }
            int n = Math.min(want, EcgWhoopSpec.r16Count(f));
            for (int i = 0; i < n && k + i < N; i++) {
                int kk = k + i; boolean glitch = ctr == s.f1 && i >= StrapDecode.REC0_GLITCH_FROM && i <= StrapDecode.REC0_GLITCH_TO;
                boolean on = EcgWhoopSpec.r16LeadOn(f, i) || glitch; s.x[kk] = EcgWhoopSpec.r16Sample(f, i); s.on[kk] = on; s.have[kk] = true;
                if (s.c < 0) { if (on) { if (run == 0) runStart = kk; if (++run >= StrapDecode.LEADON_RUN) s.c = Math.max(1, runStart); } else run = 0; }
            }
            k += want;
        }
        return s;
    }

    private static double[] band(double[] x) { double[] y = ProDsp.filtfilt(x, ProDsp.butterLow(4, 40, FS)); return ProDsp.filtfilt(y, ProDsp.butterHigh2(5, FS)); }

    /** Lag (stream samples of track t = 0, sub-sample), normalised correlation and polarity, searched in [lo, hi] samples. */
    static double[] lag(double[] cb, double[] rb, int lo, int hi, int i0, int i1) {
        int best = lo; double bv = -1; i1 = Math.min(i1, rb.length);
        for (int L = lo; L <= hi; L += 5) { double s = 0; for (int i = i0; i < i1; i += 5) { int k = L + i; if (k >= 0 && k < cb.length) s += cb[k] * rb[i]; } if (Math.abs(s) > bv) { bv = Math.abs(s); best = L; } }
        int b2 = best; double[] sv = new double[13]; bv = -1;
        for (int j = 0; j < 13; j++) { int L = best - 6 + j; double s = 0; for (int i = i0; i < i1; i++) { int k = L + i; if (k >= 0 && k < cb.length) s += cb[k] * rb[i]; } sv[j] = s; if (Math.abs(s) > bv) { bv = Math.abs(s); b2 = L; } }
        int j = b2 - (best - 6); double frac = 0; if (j > 0 && j < 12) { double a = Math.abs(sv[j - 1]), b = Math.abs(sv[j]), c = Math.abs(sv[j + 1]), den = a - 2 * b + c; if (den != 0) frac = 0.5 * (a - c) / den; }
        double sxy = 0, sxx = 0, syy = 0; for (int i = i0; i < i1; i++) { int k = b2 + i; if (k < 0 || k >= cb.length) continue; sxy += cb[k] * rb[i]; sxx += rb[i] * rb[i]; syy += cb[k] * cb[k]; }
        double corr = sxx > 0 && syy > 0 ? sxy / Math.sqrt(sxx * syy) : 0;
        return new double[] { b2 + frac, Math.abs(corr), Math.signum(corr) };
    }

    // ------------------------------------------------------------------ the beats on the strap clock
    /** What the predictors see: aligned fiducial ms of every truth beat (unquantised), the beat at B, B and A, and the design. */
    static final class Ctx {
        double[] ms = new double[0]; double[] secMs = new double[0]; int jB = -1; double B = Double.NaN, A = Double.NaN; EcgDesigns.Design d; boolean nominal, lattice;
        double n1Lo = EcgDesigns.N1_END_S * 1000 - 11, n1Hi = EcgDesigns.N1_END_S * 1000 + 10;      // (30278, 30299]
    }
    /** The nominal context of a design (the bisection picker): o, contact from the first sample, B = the first beat after 6,550 strap ms (G7 with T ~6.55 s). */
    static Ctx nominal(EcgDesigns.Design d, double o) {
        Ctx x = new Ctx(); x.d = d; x.nominal = true; x.lattice = lattice(d); x.ms = new double[d.bt.length]; double ap = EcgDesigns.apexS();
        for (int i = 0; i < d.bt.length; i++) x.ms[i] = 1000 * EcgDesigns.strapAt(d.bt[i] + ap, o) + StrapDecode.FID_UP_MS;
        x.secMs = secTimes(d, x.ms);
        for (int i = 0; i < x.ms.length; i++) if (q8(x.ms[i]) > 6550) { x.jB = i; x.B = q8(x.ms[i]); break; }
        if (x.jB >= 0) { double dl = x.B - x.ms[x.jB]; x.ms = shift(x.ms, dl); x.secMs = shift(x.secMs, dl); if (x.jB + 1 < x.ms.length) x.A = q8(x.ms[x.jB + 1]); }
        return x;
    }
    private static double[] shift(double[] a, double d) { double[] o = new double[a.length]; for (int i = 0; i < a.length; i++) o[i] = a[i] + d; return o; }
    /** Times of the second peaks counted as beats candidates (REFR designs): fiducial + delay, for beats with a second peak of 0.3 x R or more. */
    static double[] secTimes(EcgDesigns.Design d, double[] ms) {
        if (d.sec == null) return new double[0]; List<Double> l = new ArrayList<>();
        for (int i = 0; i < ms.length && i < d.sec.length; i++) if (d.sec[i] != null && d.sec[i][0] >= 0.3) l.add(ms[i] + 1000 * d.sec[i][1]);
        double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a;
    }
    static double q8(double t) { return 8 * Math.rint(t / 8); }
    static double q(double t, int g) { return g * Math.rint(t / g); }
    /** Median of a sorted copy; variant 0 = mean of the middle two, 1 = lower, 2 = upper (an even count only). */
    static double med(double[] v, int variant) {
        double[] s = v.clone(); Arrays.sort(s); int n = s.length; if (n == 0) return Double.NaN; if (n % 2 == 1) return s[n / 2];
        return variant == 1 ? s[n / 2 - 1] : variant == 2 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]);
    }
    /** The beat at B quantised to g at phase e: B itself on the 8-ms grid; on the 2-ms grid within B +- 4 ms. */
    static double bAt(Ctx x, int g, double e) { return g == 8 ? x.B : q(x.ms[x.jB] + Math.max(-3.92, Math.min(3.92, e)), g); }
    /** Beat i quantised to g at phase e (the beat at B is bAt). */
    static double qb(Ctx x, int i, int g, double e) { return i == x.jB ? bAt(x, g, e) : q(x.ms[i] + e, g); }
    /** Beats (quantised to g at phase e) in the window [start, end) or [start, end] when closed; start = the quantised beat at B. null without a B. */
    static double[] window(Ctx x, int g, double e, String w) {
        if (x.jB < 0) return null;
        double bq = bAt(x, g, e);
        boolean closed = w.equals("WB30"); double end = w.equals("WB30") ? bq + 30000 : 30289;
        List<Double> l = new ArrayList<>();
        for (int i = 0; i < x.ms.length; i++) { double qt = qb(x, i, g, e); if (qt >= bq && (closed ? qt <= end : qt < end)) l.add(qt); }
        double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a;
    }
    private static double[] rr(double[] b) { if (b == null || b.length < 2) return new double[0]; double[] r = new double[b.length - 1]; for (int i = 0; i < r.length; i++) r[i] = b[i + 1] - b[i]; return r; }

    // ------------------------------------------------------------------ predictions (one candidate, one reading)
    /** The candidate's predicted observation for the reading, or AMBIGUOUS. Observations: NRULE = 118 N; N1END = 118 n1; RES6 = 1 for result 6 / 0 for 1; DET / REFR = 1 counted / 0 not;
     *  HRVF = 1 kept / 0 not; G7T = index of the beat at B; ID* = 1. */
    static int predict(String item, HypothesisBank.Cand c, Ctx x) {
        final int AMB = HypothesisBank.AMBIGUOUS;
        switch (item) {
            case "NRULE": {
                String fn = c.tag(0), w = c.tag(2); int g = "8".equals(c.tag(1)) ? 8 : 2; int v = Integer.MIN_VALUE;
                for (double e : eps(g, x.lattice)) { double[] b = window(x, g, e, w); if (b == null) return AMB; double[] r = rr(b); if (r.length < 5) return AMB;
                    for (int var = 0; var < 3; var++) { double m = med(r, var), val = 30000.0 / m; int n = fn.equals("floor") ? (int) Math.floor(val + 1e-9) : (int) Math.round(val); if (v == Integer.MIN_VALUE) v = n; else if (v != n) return AMB; } }
                return v == Integer.MIN_VALUE ? AMB : v;
            }
            case "N1END": {
                int v = Integer.MIN_VALUE;
                for (double e : eps(8, x.lattice)) {
                    if (x.jB < 0) return AMB; double bq = x.B;
                    int lo = 0, hi = 0; for (int i = 0; i < x.ms.length; i++) { double qt = qb(x, i, 8, e); if (qt < bq) continue; if (qt <= c.lo) lo++; if (qt < c.hi) hi++; }
                    if (lo != hi) return AMB; if (v == Integer.MIN_VALUE) v = lo; else if (v != lo) return AMB;
                }
                return v == Integer.MIN_VALUE ? AMB : v;
            }
            case "RES6": {
                double tl = Math.rint(Double.parseDouble(c.tag(0)) * 1e7) / 1e9, th = Math.rint(Double.parseDouble(c.tag(1)) * 1e7) / 1e9; int K = Integer.parseInt(c.tag(2)); String w = c.tag(3); int v = Integer.MIN_VALUE;      // % to a fraction on the same 1e-9 grid as the deviations
                for (int g : new int[] { 8, 2 }) for (double e : eps(g, x.lattice)) { double[] b = window(x, g, e, w); if (b == null) return AMB; double[] r = rr(b); if (r.length < 10) return AMB;
                    for (int var = 0; var < 3; var++) { double m = med(r, var); int cl = 0, ch = 0; for (double q : r) { double dv = Math.rint(Math.abs(q / m - 1) * 1e9) / 1e9; if (dv > tl) cl++; if (dv >= th) ch++; }
                        int p = ch >= K ? 1 : cl < K ? 0 : AMB; if (p == AMB) return AMB; if (v == Integer.MIN_VALUE) v = p; else if (v != p) return AMB; } }
                return v == Integer.MIN_VALUE ? AMB : v;
            }
            case "DET": { double r = param(x.d, "ratio"); if (Double.isNaN(r)) return AMB; return r >= c.hi ? 1 : r <= c.lo ? 0 : AMB; }
            case "REFR": { double d = param(x.d, "delay_ms"); if (Double.isNaN(d)) return AMB; return d >= c.hi ? 1 : d <= c.lo ? 0 : AMB; }      // R in [lo, hi): d > R for all R iff d >= hi
            case "HRVF": { double f = param(x.d, "dRR_frac"); if (Double.isNaN(f)) return AMB; return f <= c.lo ? 1 : f >= c.hi ? 0 : AMB; }      // f in [lo, hi): kept for all iff x <= lo
            case "G7T": {
                int v = Integer.MIN_VALUE;
                for (double e : eps(8, x.lattice)) { if (x.jB < 0) return AMB;
                    int a = -1, b = -1; for (int i = 0; i < x.ms.length; i++) { double qt = qb(x, i, 8, e); if (a < 0 && qt > c.lo) a = i; if (b < 0 && qt >= c.hi) b = i; }      // T in [lo, hi)
                    if (a != b) return AMB; if (v == Integer.MIN_VALUE) v = a; else if (v != a) return AMB; }
                return v == Integer.MIN_VALUE ? AMB : v;
            }
            default: return item.startsWith("ID") ? 1 : AMB;
        }
    }
    /** A number from a design's params ("key=value;..."); NaN when absent. */
    static double param(EcgDesigns.Design d, String key) {
        if (d == null || d.params == null) return Double.NaN;
        for (String kv : d.params.split(";")) { int e = kv.indexOf('='); if (e > 0 && kv.substring(0, e).equals(key)) try { return Double.parseDouble(kv.substring(e + 1)); } catch (NumberFormatException ex) { return Double.NaN; } }
        return Double.NaN;
    }
    /** n1 predictions over the live N1END classes (min, max) for beat times ms (+ extra times), 8-ms beats from B. */
    static int[] n1Range(Ctx x, double[] extra, HypothesisBank bank) {
        int mn = Integer.MAX_VALUE, mx = Integer.MIN_VALUE; double lo = x.n1Lo, hi = x.n1Hi;
        if (bank != null) { lo = Double.MAX_VALUE; hi = -1; for (HypothesisBank.Cand c : bank.item("N1END").alive()) { lo = Math.min(lo, c.lo); hi = Math.max(hi, c.hi); } if (hi < 0) { lo = x.n1Lo; hi = x.n1Hi; } }
        double[] all = extra == null ? x.ms : concat(x.ms, extra); boolean lat = x.lattice && extra == null;
        for (double e : eps(8, lat)) { if (x.jB < 0) break; double bq = x.B;
            int a = 0, b = 0; for (double t : all) { double qt = Math.abs(t - x.ms[x.jB]) < 1e-9 ? bq : q8(t + e); if (qt < bq) continue; if (qt <= lo) a++; if (qt < hi) b++; } mn = Math.min(mn, a); mx = Math.max(mx, b); }
        return mn == Integer.MAX_VALUE ? null : new int[] { mn, mx };
    }
    private static double[] concat(double[] a, double[] b) { double[] o = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length); Arrays.sort(o); return o; }

    /** AF statistics over the aligned beats in [B, B + 30 s]: CV, SD1 / mean RR, SD1 / SD2. */
    static Map<String, Double> afStats(Ctx x) {
        Map<String, Double> m = new LinkedHashMap<>(); if (x.jB < 0) return m;
        List<Double> l = new ArrayList<>(); for (double t : x.ms) if (t >= x.B - 4 && t <= x.B + 30000) l.add(t);
        double[] b = new double[l.size()]; for (int i = 0; i < b.length; i++) b[i] = l.get(i); double[] r = rr(b); if (r.length < 10) return m;
        double mean = EcgDesigns.mean(r); double[] s = EcgDesigns.sd12(r);
        m.put("CV", EcgDesigns.sd(r) / mean); m.put("SD1N", s[0] / mean); m.put("RATIO", s[1] > 0 ? s[0] / s[1] : Double.NaN); return m;
    }

    /** A design whose strap beat set should equal its truth beats (no second peaks, odd shapes, noise, tones, small beats or very short intervals). */
    static boolean cleanBeats(EcgDesigns.Design d) {
        if (d == null || !d.audio || d.bt.length < 20 || d.sec != null || d.qrsW != null || !d.noise.isEmpty() || !d.tones.isEmpty()) return false;
        if (d.amps != null) for (double a : d.amps) if (a < 0.5) return false;
        for (int i = 0; i + 1 < d.bt.length; i++) if (d.bt[i + 1] - d.bt[i] < 0.36) return false;
        return true;
    }

    // ------------------------------------------------------------------ the census
    static final class Census {
        long f1 = -1; int g = -1, result = -1, mask = -1, hrv1 = -1, resets, q3win = -1, finalHr = -1, verdictIdx = -1; final StringBuilder rows = new StringBuilder();
    }
    static Census census(Stream s, List<byte[]> f17, String reading) {
        Census c = new Census(); if (s.f1 < 0) return c; c.f1 = s.f1;
        TreeMap<Long, Integer> hr17 = new TreeMap<>(); if (f17 != null) for (byte[] f : f17) if (f != null && f.length == 240) hr17.put(ProAnalysis.u32(f, 11), f[28] & 0xFF);
        int prev = -1, lastRes = -1; int q3 = 0, qn = 0;
        for (Map.Entry<Long, byte[]> e : s.byC.entrySet()) {
            long k = e.getKey(); byte[] f = e.getValue(); int idx = (int) (k - s.f1);
            int q = f[21] & 0xFF, res = f[23] & 0xFF, st = f[24] & 0xFF, prog = f[25] & 0xFF, mask = f[26] & 0xFF, hr = f[27] & 0xFF, hrv = ProAnalysis.u16(f, 29), n = EcgWhoopSpec.r16Count(f);
            int on = 0; for (int i = 0; i < Math.min(500, n); i++) if (EcgWhoopSpec.r16LeadOn(f, i)) on++;
            if (c.g < 0 && prog > 0 && idx >= 0) c.g = idx;
            if (prev > 0 && prog < prev) c.resets++;
            if (prog == 100 && c.verdictIdx < 0) { c.verdictIdx = idx; c.result = res; c.mask = mask; c.finalHr = hr; }
            if (res != 0) lastRes = res;
            if (c.hrv1 < 0 && hrv != 65535 && hrv != 0) c.hrv1 = hrv;
            if (idx >= 1 && idx <= 30) { qn++; if (q == 3) q3++; }
            prev = prog;
            Integer h17 = hr17.get(k);
            c.rows.append(reading).append(',').append(k).append(',').append(idx).append(',').append(q).append(',').append(mask).append(',').append(res).append(',').append(st).append(',').append(prog).append(',')
                  .append(hr).append(',').append(hrv).append(',').append(h17 == null ? "" : String.valueOf(h17)).append(',').append(n).append(',').append(n > 0 ? String.format(Locale.US, "%.3f", on / (double) Math.min(500, n)) : "").append('\n');
        }
        if (c.result < 0) c.result = lastRes;
        if (qn == 30) c.q3win = q3;
        return c;
    }

    // ------------------------------------------------------------------ score one reading
    static final String TRUTH_HEADER = "reading,design,beat,track_s,amp,second_peak,qrs_w,strap_ms_aligned";
    static final String FRAMES_HEADER = "reading,counter,sec_from_f1,q_b21,mask_b26,res_b23,state_b24,prog_b25,hr_b27,hrv_b29,r17_hr_b28,samples,contact";
    static final String SCORE_HEADER = "reading,session,step,design,item,tested,dropped,state";

    static Result score(Input in, HypothesisBank bank) {
        Result R = new Result();
        try { run(in, bank, R); } catch (Throwable t) { R.why = "error " + t.getClass().getSimpleName(); R.notes.put("bat_error", R.why); }
        return R;
    }

    private static void run(Input in, HypothesisBank bank, Result R) {
        EcgDesigns.Design d = in.d; Map<String, String> N = R.notes;
        N.put("bat_session", String.valueOf(in.session)); N.put("bat_step", String.valueOf(in.step)); N.put("bat_design", d == null ? "" : d.id); N.put("bat_ver", "0.146.0");
        N.put("bat_params", d == null ? "" : d.params); N.put("bat_play_mode", in.playMode); if (in.playTsNs != 0) N.put("bat_play_ts_ns", String.valueOf(in.playTsNs));
        if (!Double.isNaN(in.playStrapS)) N.put("bat_play_strap_s", String.format(Locale.US, "%.3f", in.playStrapS)); if (!Double.isNaN(in.elAudio0S)) N.put("bat_play_el_s", String.format(Locale.US, "%.4f", in.elAudio0S));
        N.put("bat_off48_s", String.format(Locale.US, "%.4f", in.off48S)); N.put("bat_stamps", String.valueOf(in.stampN));
        Stream s = stream(in.f16); Census cs = census(s, in.f17, in.reading); R.frames.append(cs.rows);
        R.g = cs.g; R.result = cs.result;
        N.put("bat_c", String.valueOf(s.c)); N.put("bat_G", cs.g < 0 ? "" : String.valueOf(cs.g)); N.put("bat_res", String.valueOf(cs.result)); N.put("bat_mask", String.valueOf(cs.mask)); N.put("bat_hrv1", String.valueOf(cs.hrv1));
        N.put("bat_q3", String.valueOf(cs.q3win)); N.put("bat_resets", String.valueOf(cs.resets)); N.put("bat_hr_final", String.valueOf(cs.finalHr));
        byte[] e118 = CrossChecks.own118(in.ev118, in.endSec), e119 = CrossChecks.own119(in.ev119, in.endSec, e118);
        Map<String, String> ids = CrossChecks.ids119(e119, e118, in.f16); N.putAll(ids);
        long A = -1, B = -1, NN = -1, n1 = -1, n2 = -1;
        if (e118 != null && e118.length >= 31) { A = StrapEvents.u32(e118, 5); B = StrapEvents.u32(e118, 9); NN = StrapEvents.u32(e118, 19); n1 = StrapEvents.u32(e118, 23); n2 = StrapEvents.u32(e118, 27);
            N.put("bat_A", String.valueOf(A)); N.put("bat_B", String.valueOf(B)); N.put("bat_N", String.valueOf(NN)); N.put("bat_n1", String.valueOf(n1)); N.put("bat_D", String.valueOf(n1 - n2)); }
        else N.put("bat_118", "missing");
        if (e119 == null) N.put("bat_119", "missing");
        // identities first: they need no design
        if (bank != null) for (String[] p : new String[][] { { "ID119_N", "id119_N" }, { "ID119_N1", "id119_n1" }, { "ID119_F13", "id119_f13" }, { "ID119_F17", "id119_f17" }, { "ID119_Q", "id119_q" }, { "ID118_8MS", "id118_8ms" } }) {
            String v = ids.get(p[1]); if (v == null || v.isEmpty()) continue;
            testItem(R, bank, in, p[0], c -> 1, "1".equals(v) ? 1 : 0, v);
        }
        if (d == null || !d.audio || d.bt.length == 0) { R.why = d == null ? "no design" : "no beats to score (cue-only or tone design)"; scoreRows(R, in, bank); return; }
        // lag of the design in the record
        if (s.x.length < 20 * FS) { R.why = "record shorter than 20 s"; scoreRows(R, in, bank); return; }
        double[] y = EcgDesigns.render(d), x = s.x.clone(); for (int i = 0; i < x.length; i++) if (!s.have[i]) x[i] = 0;
        double[] rb = band(y), cb = band(x);
        double exp = !Double.isNaN(in.elAudio0S) && !Double.isNaN(in.s0CalS) ? (in.elAudio0S - in.s0CalS + EcgDesigns.LEAD_S - in.off48S) : Double.NaN;
        int lo, hi; if (!Double.isNaN(exp)) { lo = (int) Math.round((exp - 0.3) * FS); hi = (int) Math.round((exp + 0.3) * FS); } else { lo = (int) ((EcgDesigns.O_LO - 3 + EcgDesigns.LEAD_S) * FS); hi = (int) ((EcgDesigns.O_HI + 5 + EcgDesigns.LEAD_S) * FS); }      // calibrated: +-0.3 s (under one beat at 150 bpm), else the old phone's whole range
        int iEnd = Math.min(y.length, (int) (d.playS * FS));
        double[] L = lag(cb, rb, lo, hi, 0, iEnd);
        R.lagS = L[0] / FS; R.corr = L[1]; R.lagOk = L[1] >= MIN_CORR;
        N.put("bat_lag_s", String.format(Locale.US, "%.4f", R.lagS)); N.put("bat_corr", String.format(Locale.US, "%.3f", R.corr)); N.put("bat_polarity", L[2] < 0 ? "down" : "up");
        if (!R.lagOk) { R.why = "the design was not found in the record (correlation " + String.format(Locale.US, "%.2f", R.corr) + ")"; N.put("bat_flag", "no_lag"); scoreRows(R, in, bank); return; }
        // start / end halves: drift
        int mid = iEnd / 2; double[] L1 = lag(cb, rb, (int) L[0] - 10, (int) L[0] + 10, 0, mid), L2 = lag(cb, rb, (int) L[0] - 10, (int) L[0] + 10, mid, iEnd);
        double t1 = mid / 2.0 / FS, t2 = (mid + iEnd) / 2.0 / FS; boolean drift = L1[1] >= 0.3 && L2[1] >= 0.3;
        double ppm = drift ? (L2[0] - L1[0]) / ((t2 - t1) * FS) * 1e6 : Double.NaN;
        N.put("bat_lag_end_s", drift ? String.format(Locale.US, "%.4f", L2[0] / FS) : ""); N.put("bat_drift_ppm", drift ? String.format(Locale.US, "%.0f", ppm) : "");
        if (!Double.isNaN(in.elAudio0S)) { R.s0S = in.elAudio0S + EcgDesigns.LEAD_S - in.off48S - R.lagS; N.put("bat_s0_s", String.format(Locale.US, "%.4f", R.s0S)); }
        if (!Double.isNaN(exp)) { double df = R.lagS - exp; N.put("bat_stamp_lag_diff_s", String.format(Locale.US, "%.3f", df)); if (Math.abs(df) > STAMP_FLAG_S) N.put("bat_flag", "stamp_vs_lag"); }
        N.put("bat_o_s", String.format(Locale.US, "%.4f", R.lagS - EcgDesigns.LEAD_S));
        // truth beats on the strap clock
        double ap = EcgDesigns.apexS(), fid = L[2] < 0 ? StrapDecode.FID_DOWN_MS : StrapDecode.FID_UP_MS; int c = Math.max(1, s.c);
        double[] raw = new double[d.bt.length];
        for (int i = 0; i < raw.length; i++) { double t = d.bt[i] + ap, lagAt = drift ? L1[0] + (L2[0] - L1[0]) * (t - t1) / (t2 - t1) : L[0]; raw[i] = StrapDecode.strapMs(lagAt + t * FS, c) + fid; }
        Ctx cx = new Ctx(); cx.d = d; cx.lattice = lattice(d); double[] sec = secTimes(d, raw);
        if (B >= 0 && B != 0xFFFFFFFFL) {
            int j = -1; double bd = Double.MAX_VALUE; for (int i = 0; i < raw.length; i++) if (Math.abs(raw[i] - B) < bd) { bd = Math.abs(raw[i] - B); j = i; }
            boolean secB = false; for (double t : sec) if (Math.abs(t - B) < bd) { bd = Math.abs(t - B); secB = true; }
            double dl = secB ? Double.NaN : B - raw[j];
            N.put("bat_B_truth_ms", j >= 0 ? String.format(Locale.US, "%.1f", raw[j]) : ""); N.put("bat_align_ms", Double.isNaN(dl) ? "" : String.format(Locale.US, "%.1f", dl));
            if (!secB && j >= 0 && Math.abs(dl) <= ALIGN_MAX_MS) {
                cx.ms = shift(raw, dl); cx.secMs = shift(sec, dl); cx.jB = j; cx.B = B; R.aligned = true;
                if (A != 0xFFFFFFFFL && A > B) { double ad = Double.MAX_VALUE; for (double t : cx.ms) ad = Math.min(ad, Math.abs(t - A)); for (double t : cx.secMs) ad = Math.min(ad, Math.abs(t - A)); cx.A = A; if (ad > A_TOL_MS) { R.aligned = false; N.put("bat_flag", "A_off_" + Math.round(ad) + "ms"); } }
            } else N.put("bat_flag", secB ? "B_on_second_peak" : "B_off_" + Math.round(bd) + "ms");
        }
        for (int i = 0; i < d.bt.length; i++) {
            double[] sc = d.sec != null && i < d.sec.length ? d.sec[i] : null;
            R.truth.append(in.reading).append(',').append(d.id).append(',').append(i).append(',').append(String.format(Locale.US, "%.6f", d.bt[i])).append(',').append(String.format(Locale.US, "%.4f", d.amp(i))).append(',')
                   .append(sc == null ? "" : String.format(Locale.US, "%.3f@%.1f", sc[0], sc[1] * 1000)).append(',').append(d.qrsW == null || i >= d.qrsW.length ? "" : String.format(Locale.US, "%.2f", d.qrsW[i])).append(',')
                   .append(R.aligned ? String.format(Locale.US, "%.1f", cx.ms[i]) : "").append('\n');
        }
        if (bank == null || !R.aligned) { if (!R.aligned && R.why.isEmpty()) R.why = "not aligned to the reading's B"; scoreRows(R, in, bank); return; }
        // the hypotheses this reading decides
        boolean clean = cleanBeats(d);
        int[] nr = n1Range(cx, null, bank);
        boolean sameSet = clean && nr != null && n1 >= nr[0] && n1 <= nr[1];
        if (clean && !sameSet) { N.put("bat_flag", "beat_set_differs"); bank.note(in.reading, "N1END", "n1 " + n1 + " outside " + (nr == null ? "?" : nr[0] + "-" + nr[1]) + ": the strap's beats differ from the design's"); }
        if (sameSet) {
            testItem(R, bank, in, "N1END", cd -> predict("N1END", cd, cx), (int) n1, String.valueOf(n1));
            if (NN >= 0) testItem(R, bank, in, "NRULE", cd -> predict("NRULE", cd, cx), (int) NN, String.valueOf(NN));
            if (cs.result == 6 || cs.result == 1) testItem(R, bank, in, "RES6", cd -> predict("RES6", cd, cx), cs.result == 6 ? 1 : 0, String.valueOf(cs.result));
            if (cs.result == 4 || cs.result == 1 || cs.result == 6) { Map<String, Double> st = afStats(cx); if (!st.isEmpty()) { bank.narrow(in.reading, "AFRULE", st, cs.result == 4); R.tested.add("AFRULE"); N.put("bat_hyp_AFRULE", st.toString().replace(',', ' ')); } }
            if (cs.g == 7) testItem(R, bank, in, "G7T", cd -> predict("G7T", cd, cx), cx.jB, "jB" + cx.jB);
        }
        if (d.id.startsWith("BD_")) {      // detector: all beats counted vs only the big ones
            int[] all = n1Range(cx, null, bank); double[] big = new double[(cx.ms.length + 1) / 2]; for (int i = 0, k = 0; i < cx.ms.length; i += 2) big[k++] = cx.ms[i];
            Ctx cb2 = new Ctx(); cb2.d = d; cb2.ms = big; cb2.jB = cx.jB % 2 == 0 ? cx.jB / 2 : -1; cb2.B = cx.B; cb2.lattice = lattice(d); int[] half = cb2.jB < 0 ? null : n1Range(cb2, null, bank);
            int obs = cx.jB % 2 == 1 ? 1 : inRange(n1, all) && !inRange(n1, half) ? 1 : inRange(n1, half) && !inRange(n1, all) ? 0 : HypothesisBank.AMBIGUOUS;
            if (obs != HypothesisBank.AMBIGUOUS) testItem(R, bank, in, "DET", cd -> predict("DET", cd, cx), obs, obs == 1 ? "counted" : "missed"); else bank.note(in.reading, "DET", "n1 " + n1 + " fits neither");
        }
        if (d.id.startsWith("BR_")) {      // refractory: second peaks counted (n1 about doubles) or not
            int[] one = n1Range(cx, null, bank), two = n1Range(cx, cx.secMs, bank);
            int obs = inRange(n1, two) && !inRange(n1, one) ? 1 : inRange(n1, one) && !inRange(n1, two) ? 0 : HypothesisBank.AMBIGUOUS;
            if (obs != HypothesisBank.AMBIGUOUS) testItem(R, bank, in, "REFR", cd -> predict("REFR", cd, cx), obs, obs == 1 ? "doubled" : "single"); else bank.note(in.reading, "REFR", "n1 " + n1 + " fits neither");
        }
        if (d.id.startsWith("BV_")) {      // RMSSD filter: the strap's first RMSSD = |dRR| when the pairs are kept, not released when they are dropped
            double want = param(d, "dRR_frac") * 857; int obs = cs.hrv1 < 0 ? 0 : Math.abs(cs.hrv1 - want) <= Math.max(4, 0.1 * want) ? 1 : cs.hrv1 < 0.5 * want ? 0 : HypothesisBank.AMBIGUOUS;
            if (obs != HypothesisBank.AMBIGUOUS) testItem(R, bank, in, "HRVF", cd -> predict("HRVF", cd, cx), obs, "hrv " + cs.hrv1); else bank.note(in.reading, "HRVF", "hrv " + cs.hrv1 + " fits neither");
        }
        scoreRows(R, in, bank);
    }
    private static boolean inRange(long v, int[] r) { return r != null && v >= r[0] && v <= r[1]; }

    private static void testItem(Result R, HypothesisBank bank, Input in, String item, HypothesisBank.Predictor p, int obs, String obsText) {
        int before = bank.item(item).alive().size(); int dr = bank.test(in.reading, item, p, obs);
        R.tested.add(item); R.notes.put("bat_hyp_" + item, "obs " + obsText + " dropped " + dr + " of " + before);
    }

    private static void scoreRows(Result R, Input in, HypothesisBank bank) {
        String base = in.reading + "," + in.session + "," + in.step + "," + (in.d == null ? "" : in.d.id) + ",";
        R.score.append(base).append("_reading,").append(R.lagOk ? 1 : 0).append(',').append(R.aligned ? 1 : 0).append(',').append(R.why.isEmpty() ? "ok" : R.why.replace(',', ';'))
               .append(String.format(Locale.US, " lag %.4f corr %.3f G %d result %d", R.lagS, R.corr, R.g, R.result)).append('\n');
        if (bank == null) return;
        for (String it : R.tested) { HypothesisBank.Item x = bank.item(it); String v = R.notes.get("bat_hyp_" + it); R.score.append(base).append(it).append(",1,").append(v == null ? "" : v.replace(',', ';')).append(',').append(x.state().replace(',', ';')).append('\n'); }
    }
}
