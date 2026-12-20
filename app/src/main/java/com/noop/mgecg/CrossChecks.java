package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-2, REVIEW-CODE-2, 20 Dec) ev118: a window already skipped (stopped / failed / placeholder E) with no mean beat keeps its reason: ev118_skipped 'stopped;no_mean_beat' (was overwritten by 'no_mean_beat').
// FILE VERSION 0.147.0 (19 Dec 2026): (M3) MERGE of FIX-B's NEEDS: the reading notes stop storing event 118 fill values: ev118() writes ev118_E (and E_pred / E_resid_pct) only for a complete window (b39 = 2) with a real E, else ev118_skipped = stopped / failed / placeholder_E (our_p2p_uV kept); ev118Window() writes ev118_C / ev118_D and the E / C / D ratios only then.
// FILE VERSION 0.147.0 (19 Dec 2026): (ID119) the ECG battery's id119_q counts q over the 30 frames after the first frame with q > 0 (byte 21), not after the first frame with samples (AUDIT-DECODE S19; ECGSESS 3 430 / 439 against 160 / 172).
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) own119 (the reading's own event 119, chosen by the 119 / 118 identities) and ids119 (the identities of a 119 against its 118 and the reading's R16 frames: N, n1 - 1, f32 @13 / @17, the quality window, 118 A / B on the 8-ms grid) for the ECG battery's scorer (BatteryScore). Nothing else changes.
// FILE VERSION 0.116.0 (6 Dec 2026): R17 against R16 on the EXACT firmware chain (StrapR17, decoded 6 Dec): the reading's R16 counts from its first sample (first frame 245, then 500;
//   a live gap is filled from the stored copy when given) run through the chain from zero state, R17[j] lines up with R16[5j] by index (no lag scan, no frame-stamp times).
//   r17_r16_gain / r17_r16_corr / r17_r16_sec / r17_lag_ms (263, the chain's own delay) / r17_gain_f6_30 / r17_coh_f6_30 / r17_uV_per_count / r17_windows keep their keys; new:
//   r17_method, r17_exact_pct, r17_res_rms, r17_res_max, r17_bad_n, r17_first_bad (bad = |R17 - model| >= 4 counts, or >= 3 on 3 samples running; judged after the first 10 s and
//   6 s clear of any lead-off / fast-recovery / rail / missing R16 sample or R17 blank run). When the reading's first R16 frame is missing the old lag scan runs (r17_method
//   lag_scan_*), now on the 0.500 Hz / Q 0.7071 high-pass. integrity(): one R16 note per reading (r16_integrity). startupNotes(): startup_tau_s / startup_step_counts / startup_resid
//   from EcgR16Analyzer.startupDecay (read only). Fix: ev118_C_over_min and ev118_D_over_max were behind '//' since 0.53.2 and never written.
// 0.51.1 (10 Nov 2026): frequency-domain R17 / R16 gain and the event 118 window decode test. FILE VERSION 0.51.0 (10 Nov 2026): silent per-reading cross-checks (build brief 0.51.0 item 5). Pure Java (no Android), tested off the phone.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * (1) R17 against R16: the strap's own 100 Hz stream (R17, 240-byte type 43 frames, int16 at byte 34 + 2k, said to be integer microvolts) is regressed on
 * R16 x 0.0621 passed through a causal 0.51 Hz second-order high-pass (the strap's R17 filter as logged), a zero-phase 40 Hz anti-alias low-pass and taken
 * at the R17 sample times; lag by cross-correlation (-1 to +1 s), then gain (no intercept, both de-meaned per stretch) and correlation over R16 quality-3
 * seconds, at least 20 s. Logged before: gain 1.000 +- 0.008, lag 264 ms. A drift of this ratio is itself a finding.
 * (2) Event 118 field E against our average beat: E_pred = 1.326 x (R minus S of the mean beat, uV at the design scale) - 107 (decode log, 16 sessions).
 */
final class CrossChecks {
    private CrossChecks() {}

    static final int FS = 500;

    static Map<String, String> r17(byte[] bin) {
        List<byte[]> f16 = new ArrayList<>(), f17 = new ArrayList<>();
        for (byte[] f : ProAnalysis.frames(bin)) { if (!ProAnalysis.crcOk(f)) continue; if (f.length == 1584) f16.add(f); else if (f.length == 240) f17.add(f); }
        return r17(f16, f17);
    }

    static Map<String, String> r17(List<byte[]> f16, List<byte[]> f17) { return r17(f16, f17, null); }

    /** 0.116.0: the exact chain when the reading's start is in f16 (stored16 = the history copy, may be null, fills live gaps), else the old lag scan. */
    static Map<String, String> r17(List<byte[]> f16, List<byte[]> f17, List<byte[]> stored16) {
        Map<String, String> m = new LinkedHashMap<>();
        if (f17.isEmpty()) { m.put("r17_r16_skipped", "no_r17"); return m; }
        if (f16.size() < 20) { m.put("r17_r16_skipped", "no_r16"); return m; }
        Aligned al = align(f16, f17, stored16);
        if (al.why.isEmpty()) { exact(m, al); return m; }
        m.put("r17_method", "lag_scan_" + al.why);
        // R16 continuous stretches (finite, contiguous counter), times on the strap clock
        int S = f16.size();
        List<double[]> segX = new ArrayList<>(); List<Double> segT0 = new ArrayList<>(); List<boolean[]> segQ = new ArrayList<>();
        int s = 0;
        while (s < S) {
            if (ProAnalysis.u16(f16.get(s), 32) != 500) { s++; continue; }                 // every reading opens with an empty and a ~245-sample frame (138.8)
            int e = s + 1; while (e < S && ProAnalysis.u32(f16.get(e), 11) == ProAnalysis.u32(f16.get(e - 1), 11) + 1 && ProAnalysis.u16(f16.get(e), 32) == 500) e++;
            double[] x = new double[(e - s) * 500]; boolean[] q = new boolean[e - s]; boolean bad = false;
            for (int i = s; i < e; i++) { byte[] f = f16.get(i); q[i - s] = (f[21] & 0xFF) == 3; for (int k = 0; k < 500; k++) { if (!SpectrumBlock.sampleOk(f, k)) { q[i - s] = false; } x[(i - s) * 500 + k] = SpectrumBlock.counts(f, k) * ProAnalysis.uv(); } }
            if (e - s >= 20 && !bad) { segX.add(x); segT0.add((double) ProAnalysis.u32(f16.get(s), 11)); segQ.add(q); }      // 0.51.1: times from the frame COUNTER (the frame time stamps jitter in 10 ms steps, sd up to 4.7 ms)
            s = e;
        }
        if (segX.isEmpty()) { m.put("r17_r16_skipped", "no_r16_stretch"); return m; }
        // filtered R16
        double[] hp = ProDsp.hp2(EcgWhoopSpec.R17_HP_CORNER_HZ, FS, EcgWhoopSpec.R17_HP_Q);      // 0.53.2: the measured R17 high-pass (0.53 Hz, Q 0.72; was 0.51 Hz, Q 0.7071); 0.116.0: the decoded 0.500 Hz, Q 0.7071 (fallback path only)
        List<double[]> segY = new ArrayList<>();
        for (double[] x : segX) { double[] y = ProDsp.sos(x, new double[][] { hp }, 1.0); y = ProDsp.filtfilt(y, ProDsp.butterLow(4, 40, FS)); segY.add(y); }
        // R17 points
        List<double[]> pts = new ArrayList<>();
        for (byte[] f : f17) { int n = ProAnalysis.u16(f, 32); if (n < 1 || n > 100 || 34 + 2 * n > f.length - 4) continue; double t = ProAnalysis.u32(f, 11); for (int k = 0; k < n; k++) pts.add(new double[] { t + k * 0.01, (short) ((f[34 + 2 * k] & 0xFF) | (f[35 + 2 * k] << 8)) }); }
        // lag scan: R17(t) against R16f(t - lag)
        double best = -2, bestLag = 0;
        for (int lagMs = -1000; lagMs <= 1000; lagMs += 2) { double c = corrAt(pts, segY, segT0, segQ, lagMs / 1000.0, null); if (c > best) { best = c; bestLag = lagMs; } }
        double[] g = new double[2]; double c = corrAt(pts, segY, segT0, segQ, bestLag / 1000.0, g);
        if (g[1] < 20 * 100) { m.put("r17_r16_skipped", "q3_overlap_" + (int) (g[1] / 100) + "_s"); return m; }
        m.put("r17_r16_gain", String.format(Locale.US, "%.4f", g[0]));
        m.put("r17_r16_corr", String.format(Locale.US, "%.4f", c));
        m.put("r17_lag_ms", String.format(Locale.US, "%.0f", bestLag));
        m.put("r17_r16_sec", String.format(Locale.US, "%.0f", g[1] / 100));
        try { freqGain(m, pts, segY, segT0, segQ, bestLag / 1000.0); } catch (Throwable ignored) { }
        return m;
    }

    /**
     * 0.51.1: R17 / R16 gain in the frequency domain, 6-30 Hz, where both streams are flat and coherent: Welch cross-spectrum over 10 s Hann windows (hop 5 s)
     * of R17 against the filtered R16 at the R17 sample times (after the lag), H = Sxy / Sxx per 0.1 Hz bin, corrected for our own zero-phase 40 Hz low-pass,
     * averaged with coherence weights over bins with coherence 0.98 or more. Unlike the time-domain regression above it is not pulled down by disturbed
     * stretches or by the filter mismatch at the band edges. r17_uV_per_count = 0.0621 x gain = the strap firmware's own microvolts per R16 count.
     * Python reference on the 10 Nov pulls (raw R16, FIR anti-alias): 1.0078 / 1.0107 / 1.0136; delay 265.5 ms in all three.
     */
    static void freqGain(Map<String, String> m, List<double[]> pts, List<double[]> segY, List<Double> segT0, List<boolean[]> segQ, double lag) {
        final int L = 1000, HOPW = 500, K0 = 60, K1 = 300;
        List<double[]> xs = new ArrayList<>(), ys = new ArrayList<>();
        double[] curX = new double[0]; List<Double> cx = new ArrayList<>(), cy = new ArrayList<>(); double lastT = -1e9; int si = 0;
        for (double[] p : pts) {
            double t = p[0] - lag; boolean ok = false; double xv = 0;
            while (si < segY.size() && t > segT0.get(si) + segY.get(si).length / (double) FS) si++;
            if (si < segY.size()) { double rel = t - segT0.get(si); int sec = (int) rel; if (rel >= 2.0 && sec < segQ.get(si).length && segQ.get(si)[sec]) { double fi = rel * FS; int i0 = (int) fi; if (i0 + 1 < segY.get(si).length) { double fr = fi - i0; xv = segY.get(si)[i0] * (1 - fr) + segY.get(si)[i0 + 1] * fr; ok = true; } } }
            if (!ok || p[0] - lastT > 0.015) { if (cx.size() >= L) { xs.add(toArr(cx)); ys.add(toArr(cy)); } cx.clear(); cy.clear(); }
            if (ok) { cx.add(xv); cy.add(p[1]); lastT = p[0]; }
        }
        if (cx.size() >= L) { xs.add(toArr(cx)); ys.add(toArr(cy)); }
        int nb = K1 - K0 + 1; double[] sxr = new double[nb], sxi = new double[nb], sxx = new double[nb], syy = new double[nb]; int nw = 0;
        double[] w = new double[L]; for (int i = 0; i < L; i++) w[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / L);
        double[] cs = new double[L], sn = new double[L]; for (int i = 0; i < L; i++) { cs[i] = Math.cos(2 * Math.PI * i / L); sn[i] = Math.sin(2 * Math.PI * i / L); }
        for (int s = 0; s < xs.size(); s++) {
            double[] x = xs.get(s), y = ys.get(s);
            for (int a = 0; a + L <= x.length; a += HOPW) {
                double mx = 0, my = 0; for (int i = 0; i < L; i++) { mx += x[a + i]; my += y[a + i]; } mx /= L; my /= L;
                for (int k = K0; k <= K1; k++) {
                    double xr = 0, xi = 0, yr = 0, yi = 0; int idx = 0;
                    for (int i = 0; i < L; i++) { double u = (x[a + i] - mx) * w[i], v = (y[a + i] - my) * w[i]; xr += u * cs[idx]; xi -= u * sn[idx]; yr += v * cs[idx]; yi -= v * sn[idx]; idx += k; if (idx >= L) idx -= L; }
                    int b = k - K0; sxr[b] += xr * yr + xi * yi; sxi[b] += xr * yi - xi * yr; sxx[b] += xr * xr + xi * xi; syy[b] += yr * yr + yi * yi;
                }
                nw++;
            }
        }
        if (nw < 3) { m.put("r17_gain_f6_30", "skipped_" + nw + "_windows"); return; }
        double sw = 0, sg = 0, sc = 0; int nc = 0;
        for (int b = 0; b < nb; b++) {
            double f = (b + K0) * 0.1, mag = Math.hypot(sxr[b], sxi[b]), coh = mag * mag / (sxx[b] * syy[b]);
            double lp = 1.0 / (1.0 + Math.pow(f / 40.0, 8));                 // our filtfilt 4th-order 40 Hz low-pass, squared magnitude
            double gain = mag / sxx[b] / lp;
            sc += coh; nc++;
            if (coh < 0.98) continue; double wt = coh / (1 - coh); sg += wt * gain; sw += wt;
        }
        if (sw == 0) { m.put("r17_gain_f6_30", "low_coherence"); m.put("r17_coh_f6_30", String.format(Locale.US, "%.4f", sc / nc)); return; }
        double G = sg / sw;
        m.put("r17_gain_f6_30", String.format(Locale.US, "%.4f", G));
        m.put("r17_coh_f6_30", String.format(Locale.US, "%.4f", sc / nc));
        m.put("r17_uV_per_count", String.format(Locale.US, "%.5f", G * ProAnalysis.uv()));
        m.put("r17_windows", String.valueOf(nw));
    }

    static double[] toArr(List<Double> l) { double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }

    /**
     * 0.51.1 DECODE TEST of event 118 against our own beats in the strap's window. Finding of 10 Nov (3 readings): with B in MILLISECONDS from the first
     * R16 sample, the beats in [B / 1000 + 5.49 s, 36.21 s] number n1 (27 / 27, 24 / 24, 25 / 26), and on R16 x 0.0621 through a CAUSAL 0.51 Hz
     * second-order high-pass (the strap's R17 filter) the R-minus-S amplitudes (S = minimum within 60 ms after the R apex) give mean / E = 1.003, 0.994
     * (two clean readings; 0.935 on a noisy one), min ~ C and max ~ D within 1-3 %, and A - B ~ one R-R interval. This writes the same numbers for every
     * reading so the rule is tested on many: ev118_n1_ours, ev118_mean_ours, ev118_min_ours, ev118_max_ours, ev118_E_over_mean, ev118_C_over_min,
     * ev118_D_over_max, ev118_AB_ms, ev118_rr_ms.
     */
    /** 0.74.0: the reading's own event 118. A later short session writes a 118 whose body is all FF (A and B 4294967295); it must not be taken for the reading's (addendum 350.1: ev118_A_ms 4294967295 in the notes of strap B's first reading). Among the valid bodies the one whose strap time is nearest endSec; null while none is valid. */
    static byte[] own118(List<StrapEvents.Raw> ev, long endSec) {
        byte[] best = null; long bd = Long.MAX_VALUE;
        if (ev == null) return null;
        for (StrapEvents.Raw r : ev) {
            if (r == null || r.in == null || r.in.length < 19 || (r.in[0] & 0xFF) != 2) continue;
            if (r.in.length >= 13 && (u32(r.in, 5) == 0xFFFFFFFFL || u32(r.in, 9) == 0xFFFFFFFFL)) continue;
            long dd = Math.abs(r.ts - endSec);
            if (dd < bd) { bd = dd; best = r.in; }
        }
        return best;
    }
    // 0.146.0 BATTERY begin

    /** 0.146.0 (BATTERY): the reading's own event 119 (01 | u32 @1, @5, @9 | f32 @13, @17 | q0..q3 f32 @21..33). Among the valid bodies (first byte 1, at least 37 bytes, u32 @1 not
     *  FFFFFFFF) the ones that fit the reading's 118 by the identities (119 u32@1 = 118 N, u32@5 = max(118 n1 - 1, 0): 255 / 255 pairs, ecgopen; 275 / 275, ECGV) come first, the
     *  nearest to endSec among them; with no 118, or none fitting, the valid body nearest endSec. null while none is valid. */
    static byte[] own119(List<StrapEvents.Raw> ev, long endSec, byte[] in118) {
        if (ev == null) return null;
        byte[] best = null, fit = null; long bd = Long.MAX_VALUE, fd = Long.MAX_VALUE;
        long n = -1, n1 = -1; if (in118 != null && in118.length >= 27 && (in118[0] & 0xFF) == 2) { n = StrapEvents.u32(in118, 19); n1 = StrapEvents.u32(in118, 23); }
        for (StrapEvents.Raw r : ev) {
            if (r == null || r.in == null || r.in.length < 37 || (r.in[0] & 0xFF) != 1 || StrapEvents.u32(r.in, 1) == 0xFFFFFFFFL) continue;
            long dd = Math.abs(r.ts - endSec);
            if (dd < bd) { bd = dd; best = r.in; }
            if (n >= 0 && StrapEvents.u32(r.in, 1) == n && StrapEvents.u32(r.in, 5) == Math.max(n1 - 1, 0) && dd < fd) { fd = dd; fit = r.in; }
        }
        return fit != null ? fit : best;
    }

    /** 0.146.0 (BATTERY): the identities of a 119 against its 118 and the reading's R16 frames, each "1" (holds), "0" (fails) or "" (not testable):
     *  id119_N    119 u32@1 = 118 N;                       id119_n1  119 u32@5 = max(118 n1 - 1, 0);
     *  id119_f13  f32@13 = 100 x u32@5 / N (0.01);         id119_f17 f32@17 = 100 x u32@9 / N (0.01);
     // was: *  id119_q    q0..q3 = 100 x the frames of quality (byte 21) 0..3 / 30 over the 30 frames after the first frame with samples (0.01; 160 / 172, ecgopen: late lead-on shifts it);      // 0.147.0 ID119 (was)
     *  id119_q    q0..q3 = 100 x the frames of quality (byte 21) 0..3 / 30 over the 30 frames after the first frame with q > 0 (0.01; ECGSESS 3: 430 / 439; 0.146.0 used the first frame with samples, 160 / 172);      // 0.147.0 ID119: ID119 (S19)
     *  id118_8ms  118 A and B multiples of 8 ms (ECGV).
     *  Values: ev119_N, ev119_u5, ev119_u9, ev119_f13, ev119_f17, ev119_q (q0;q1;q2;q3), ev119_q_ours (our four counts x 100 / 30). Pure; never throws. */
    static Map<String, String> ids119(byte[] in119, byte[] in118, List<byte[]> f16) {
        Map<String, String> m = new LinkedHashMap<>();
        try {
            boolean ok119 = in119 != null && in119.length >= 37 && (in119[0] & 0xFF) == 1, ok118 = in118 != null && in118.length >= 31 && (in118[0] & 0xFF) == 2;
            long u1 = ok119 ? StrapEvents.u32(in119, 1) : -1, u5 = ok119 ? StrapEvents.u32(in119, 5) : -1, u9 = ok119 ? StrapEvents.u32(in119, 9) : -1;
            double f13 = ok119 ? StrapEvents.f32(in119, 13) : Double.NaN, f17 = ok119 ? StrapEvents.f32(in119, 17) : Double.NaN;
            long N = ok118 ? StrapEvents.u32(in118, 19) : -1, n1 = ok118 ? StrapEvents.u32(in118, 23) : -1;
            if (ok119) { m.put("ev119_N", String.valueOf(u1)); m.put("ev119_u5", String.valueOf(u5)); m.put("ev119_u9", String.valueOf(u9)); m.put("ev119_f13", String.format(Locale.US, "%.4f", f13)); m.put("ev119_f17", String.format(Locale.US, "%.4f", f17)); }
            m.put("id119_N", ok119 && ok118 ? (u1 == N ? "1" : "0") : "");
            m.put("id119_n1", ok119 && ok118 ? (u5 == Math.max(n1 - 1, 0) ? "1" : "0") : "");
            m.put("id119_f13", ok119 && u1 > 0 && u1 != 0xFFFFFFFFL ? (Math.abs(f13 - 100.0 * u5 / u1) < 0.01 ? "1" : "0") : "");
            m.put("id119_f17", ok119 && u1 > 0 && u1 != 0xFFFFFFFFL ? (Math.abs(f17 - 100.0 * u9 / u1) < 0.01 ? "1" : "0") : "");
            String q = "";
            if (ok119 && f16 != null && !f16.isEmpty()) {
                java.util.TreeMap<Long, byte[]> byC = new java.util.TreeMap<>();
                for (byte[] f : f16) if (f != null && f.length >= 34) byC.put(ProAnalysis.u32(f, 11), f);
                // was: long first = -1; for (Map.Entry<Long, byte[]> e : byC.entrySet()) if (ProAnalysis.u16(e.getValue(), 32) > 0) { first = e.getKey(); break; }      // 0.147.0 ID119 (was)
                long first = -1; for (Map.Entry<Long, byte[]> e : byC.entrySet()) if ((e.getValue()[21] & 0xFF) > 0) { first = e.getKey(); break; }      // 0.147.0 ID119: ID119 (AUDIT-DECODE S19): the anchor is the first frame with q > 0 (byte 21), + 1 (ECGSESS 3: 430 / 439), not the first frame with samples (160 / 172)
                if (first >= 0) {
                    int[] cnt = new int[4]; boolean all = true;
                    for (long k = first + 1; k <= first + 30; k++) { byte[] f = byC.get(k); if (f == null) { all = false; break; } int qq = f[21] & 0xFF; if (qq <= 3) cnt[qq]++; }
                    if (all) {
                        boolean eq = true; StringBuilder ours = new StringBuilder(), theirs = new StringBuilder();
                        for (int i = 0; i < 4; i++) { double want = 100.0 * cnt[i] / 30.0, got = StrapEvents.f32(in119, 21 + 4 * i); if (Math.abs(got - want) >= 0.01) eq = false;
                            ours.append(i == 0 ? "" : ";").append(String.format(Locale.US, "%.2f", want)); theirs.append(i == 0 ? "" : ";").append(String.format(Locale.US, "%.2f", got)); }
                        q = eq ? "1" : "0"; m.put("ev119_q", theirs.toString()); m.put("ev119_q_ours", ours.toString());
                    }
                }
            }
            m.put("id119_q", q);
            m.put("id118_8ms", ok118 && StrapEvents.u32(in118, 5) != 0xFFFFFFFFL ? (StrapEvents.u32(in118, 5) % 8 == 0 && StrapEvents.u32(in118, 9) % 8 == 0 ? "1" : "0") : "");
        } catch (Throwable ignored) { }
        return m;
    }
    // 0.146.0 BATTERY end

    static Map<String, String> ev118Window(byte[] in, List<byte[]> f16) {
        Map<String, String> m = new LinkedHashMap<>();
        if (in == null || in.length < 31 || (in[0] & 0xFF) != 2 || f16 == null || f16.size() < 40) return m;
        long A = u32(in, 5), B = u32(in, 9); int C = u16(in, 13), D = u16(in, 15), E = u16(in, 17); long n1 = u32(in, 23);
        int end147 = in.length >= 40 ? in[39] & 0xFF : 2; boolean real147 = end147 == 2 && E != 0x7FFF && E != 0x8000 && E != 0xFFFF;      // 0.147.0 M3: C / D / E are the strap's amplitudes only in a complete window (b39 = 2; an older short payload counts as complete) with a real E
        long c0 = ProAnalysis.u32(f16.get(0), 11); int S = (int) Math.min(900, ProAnalysis.u32(f16.get(f16.size() - 1), 11) - c0 + 1); if (S < 40) return m;
        double[] x = new double[S * 500]; int i0 = -1;
        for (byte[] f : f16) { long s = ProAnalysis.u32(f, 11) - c0; if (s < 0 || s >= S) continue; int n = Math.min(500, ProAnalysis.u16(f, 32)); for (int k = 0; k < n; k++) if (SpectrumBlock.sampleOk(f, k)) { int i = (int) s * 500 + k; x[i] = SpectrumBlock.counts(f, k) * ProAnalysis.uv(); if (i0 < 0 || i < i0) i0 = i; } }
        if (i0 < 0) return m;
        int end = Math.min(x.length, i0 + 40 * FS); double[] xs = java.util.Arrays.copyOfRange(x, 0, end);
        double[] z = ProDsp.sos(xs, new double[][] { ProDsp.hp2(0.51, FS, ProDsp.Q2) }, 0.0);
        int[] pk0 = ProAnalysis.detectR(java.util.Arrays.copyOfRange(z, i0, z.length));      // threshold from the median of block maxima: a contact spike does not hide the beats
        int[] pk = new int[pk0.length]; for (int i = 0; i < pk.length; i++) pk[i] = pk0[i] + i0;
        double lo = B / 1000.0 + 5.49, hi = 36.21; List<Double> amp = new ArrayList<>(), tb = new ArrayList<>();
        for (int k : pk) {
            int a = Math.max(0, k - 20), b = Math.min(z.length - 31, k + 20); if (b <= a) continue; int c = a; for (int i = a; i <= b; i++) if (z[i] > z[c]) c = i;
            double mn = z[c]; for (int i = c; i < c + 30; i++) mn = Math.min(mn, z[i]);
            double t = (c - i0) / (double) FS; tb.add(t); if (t >= lo && t <= hi) amp.add(z[c] - mn);
        }
        // was: m.put("ev118_A_ms", String.valueOf(A)); m.put("ev118_B_ms", String.valueOf(B)); m.put("ev118_C", String.valueOf(C)); m.put("ev118_D", String.valueOf(D)); m.put("ev118_n1", String.valueOf(n1));      // 0.147.0 M3 (was)
        m.put("ev118_A_ms", String.valueOf(A)); m.put("ev118_B_ms", String.valueOf(B)); if (real147) { m.put("ev118_C", String.valueOf(C)); m.put("ev118_D", String.valueOf(D)); } m.put("ev118_n1", String.valueOf(n1));      // 0.147.0 M3: no placeholder C / D in the notes (stopped / failed window or a fill E)
        m.put("ev118_AB_ms", String.valueOf(A - B));
        { double best = Double.NaN; for (int i = 1; i < tb.size(); i++) if (tb.get(i - 1) >= B / 1000.0 - 0.5) { best = (tb.get(i) - tb.get(i - 1)) * 1000; break; } if (!Double.isNaN(best)) m.put("ev118_rr_ms", String.format(Locale.US, "%.0f", best)); }
        m.put("ev118_n1_ours", String.valueOf(amp.size()));
        if (amp.size() < 3) return m;
        double s = 0, mn = 1e18, mx = -1e18; for (double v : amp) { s += v; mn = Math.min(mn, v); mx = Math.max(mx, v); } double mean = s / amp.size();
        m.put("ev118_mean_ours", String.format(Locale.US, "%.0f", mean)); m.put("ev118_min_ours", String.format(Locale.US, "%.0f", mn)); m.put("ev118_max_ours", String.format(Locale.US, "%.0f", mx));
        // was: m.put("ev118_E_over_mean", String.format(Locale.US, "%.4f", E / mean)); m.put("ev118_E_over_mean_0p0621", String.format(Locale.US, "%.4f", E / (mean * ProAnalysis.UV_OLD / ProAnalysis.uv())));      // 0.53.2: the same ratio at the old scale 0.0621 (the series before 0.53.0 is on that scale)      // 0.147.0 M3 (was)
        if (real147) { m.put("ev118_E_over_mean", String.format(Locale.US, "%.4f", E / mean)); m.put("ev118_E_over_mean_0p0621", String.format(Locale.US, "%.4f", E / (mean * ProAnalysis.UV_OLD / ProAnalysis.uv()))); }      // 0.147.0 M3: no ratio of a placeholder E
        // was: m.put("ev118_C_over_min", String.format(Locale.US, "%.4f", C / mn)); m.put("ev118_D_over_max", String.format(Locale.US, "%.4f", D / mx));      // 0.116.0: were after the '//' above and never written      // 0.147.0 M3 (was)
        if (real147) { m.put("ev118_C_over_min", String.format(Locale.US, "%.4f", C / mn)); m.put("ev118_D_over_max", String.format(Locale.US, "%.4f", D / mx)); }      // 0.147.0 M3: only from a complete window with a real E
        return m;
    }
    private static long u32(byte[] b, int o) { return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24); }
    private static int u16(byte[] b, int o) { return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8); }

    /** Correlation of R17 with the filtered R16 at t - lag over quality-3 seconds; out[0] = gain (R17 per R16), out[1] = points used. */
    private static double corrAt(List<double[]> pts, List<double[]> segY, List<Double> segT0, List<boolean[]> segQ, double lag, double[] out) {
        double sx = 0, sy = 0, sxx = 0, syy = 0, sxy = 0; int n = 0;
        int si = 0;
        for (double[] p : pts) {
            double t = p[0] - lag;
            while (si < segY.size() && t > segT0.get(si) + segY.get(si).length / (double) FS) si++;
            if (si >= segY.size()) break;
            double rel = t - segT0.get(si); if (rel < 2.0) continue;                      // 2 s of filter settling at a stretch start
            int sec = (int) rel; if (sec >= segQ.get(si).length || !segQ.get(si)[sec]) continue;
            double fi = rel * FS; int i0 = (int) fi; if (i0 + 1 >= segY.get(si).length) continue; double fr = fi - i0;
            double xv = segY.get(si)[i0] * (1 - fr) + segY.get(si)[i0 + 1] * fr, yv = p[1];
            sx += xv; sy += yv; sxx += xv * xv; syy += yv * yv; sxy += xv * yv; n++;
        }
        if (n < 100) { if (out != null) { out[0] = Double.NaN; out[1] = n; } return -2; }
        double cxx = sxx - sx * sx / n, cyy = syy - sy * sy / n, cxy = sxy - sx * sy / n;
        if (out != null) { out[0] = cxy / cxx; out[1] = n; }
        return cxx > 0 && cyy > 0 ? cxy / Math.sqrt(cxx * cyy) : -2;
    }

    // ------------------------------------------------------------------ 0.116.0: exact R17 chain, R16 integrity, start-up decay

    static final String INTEGRITY_KEY = "r16_integrity";
    /** R17 samples not judged at the start of a reading (10 s). */
    static final int SKIP_START17 = 1000;
    /** R16 samples (6 s) kept clear after any lead-off, fast-recovery, rail or missing R16 sample, and R17 samples (6 s) after an R17 blank run (5+ zeros). */
    static final int GUARD16 = 3000, GUARD17 = 600;
    /** Bad R17 sample: |R17 - model| >= BAD_ABS counts, or >= BAD_RUN_ABS on BAD_RUN_N judged samples running. */
    static final int BAD_ABS = 4, BAD_RUN_ABS = 3, BAD_RUN_N = 3;

    /** One reading's streams by index: c[i] = R16 count i from the reading's first sample; flag[i] = lead-off / fast recovery / rail / not received; r17[j] with r17ok[j]. */
    static final class Aligned {
        int[] c = new int[0]; boolean[] flag = new boolean[0]; int[] r17 = new int[0]; boolean[] r17ok = new boolean[0];
        long c0 = -1; int nFirst, gapFrames, filledFrames, cutAt = -1; boolean fromStart; String why = "";
    }

    private static long ctr(byte[] f) { return ProAnalysis.u32(f, 11); }
    private static int cnt(byte[] f) { return ProAnalysis.u16(f, 32); }
    private static List<byte[]> byCounter(List<byte[]> l) { List<byte[]> o = new ArrayList<>(l); java.util.Collections.sort(o, new java.util.Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { return Long.compare(ctr(a), ctr(b)); } }); return o; }

    /** Lines R16 and R17 up by index. From the reading's first R16 frame (fewer than 500 samples, 245 on every held pull; the chain starts from zero state as the firmware does)
     *  or, when that frame is missing, from the first full frame (fromStart false: the chain is primed and the first 10 s are not judged anyway; exact again after about 4 s). */
    static Aligned align(List<byte[]> f16, List<byte[]> f17, List<byte[]> stored16) {
        Aligned a = new Aligned();
        List<byte[]> s16 = byCounter(f16); int first = -1, last = -1;
        for (int i = 0; i < s16.size(); i++) { int n = cnt(s16.get(i)); if (n > 0) { if (first < 0) first = i; last = i; } }
        if (first < 0) { a.why = "no_r16_samples"; return a; }
        int n0 = Math.min(500, cnt(s16.get(first)));
        a.fromStart = n0 < 500 && n0 % 5 == 0;
        if (!a.fromStart) { while (first <= last && cnt(s16.get(first)) != 500) first++; if (first > last) { a.why = "no_full_frame"; return a; } n0 = 500; }
        a.c0 = ctr(s16.get(first)); a.nFirst = n0;
        long cL = ctr(s16.get(last)); if (cL - a.c0 > 7200) { a.why = "too_long"; return a; }
        java.util.HashMap<Long, byte[]> live = new java.util.HashMap<>(), st = new java.util.HashMap<>();
        for (byte[] f : s16) live.put(ctr(f), f);
        if (stored16 != null) for (byte[] f : stored16) if (f != null && f.length == 1584) st.put(ctr(f), f);
        int N = n0 + (int) (cL - a.c0) * 500; int[] c = new int[N]; boolean[] fl = new boolean[N]; int pos = 0, lastV = 0;
        for (long k = a.c0; k <= cL; k++) {
            int want = k == a.c0 ? n0 : 500; byte[] f = live.get(k);
            if ((f == null || cnt(f) != want) && st.containsKey(k) && cnt(st.get(k)) == want) { f = st.get(k); a.filledFrames++; }
            if (f == null) { a.gapFrames++; for (int i = 0; i < want; i++) { c[pos] = lastV; fl[pos] = true; pos++; } continue; }      // not received: hold the last value, flagged
            if (cnt(f) != want) { a.cutAt = pos; break; }                                                                                  // a short frame inside the reading: the index is lost from here
            for (int i = 0; i < want; i++) { int v = SpectrumBlock.counts(f, i); c[pos] = v; fl[pos] = !SpectrumBlock.sampleOk(f, i); lastV = v; pos++; }
        }
        if (pos < N) { c = java.util.Arrays.copyOf(c, pos); fl = java.util.Arrays.copyOf(fl, pos); }
        a.c = c; a.flag = fl;
        int n17 = pos == 0 ? 0 : (pos - 1 + StrapR17.OFFSET) / StrapR17.DECIM + 1; int[] r = new int[n17]; boolean[] ok = new boolean[n17]; int j0 = n0 / 5;
        for (byte[] f : f17) {
            long k = ctr(f); int n = Math.min(100, cnt(f)); if (n <= 0 || k < a.c0 || 34 + 2 * n > f.length - 4) continue;
            int base; if (k == a.c0) { if (n != j0) continue; base = 0; } else { if (n != 100) continue; base = j0 + (int) (k - a.c0 - 1) * 100; }
            for (int i = 0; i < n; i++) { int j = base + i; if (j < 0 || j >= n17) continue; r[j] = (short) ((f[34 + 2 * i] & 0xFF) | (f[35 + 2 * i] << 8)); ok[j] = true; }
        }
        a.r17 = r; a.r17ok = ok;
        return a;
    }

    /** Result of the exact comparison: model R17, the judged mask and the residuals. */
    static final class Exact { int[] model; boolean[] judged; int n, exact, maxAbs, badN, firstBad = -1; double rms = Double.NaN, gain = Double.NaN, corr = Double.NaN; }

    static Exact compare(Aligned a) {
        Exact e = new Exact();
        int[] m = StrapR17.run(a.c, !a.fromStart).r17; e.model = m;
        int n = Math.min(m.length, a.r17.length); boolean[] judged = new boolean[n]; e.judged = judged;
        int[] cum = new int[a.c.length + 1]; for (int i = 0; i < a.c.length; i++) cum[i + 1] = cum[i] + (a.flag[i] ? 1 : 0);
        boolean[] blank = new boolean[n];
        for (int j = 0; j < n; ) {      // real R17 blank runs (5+ zeros, the firmware's start / lead-off blanking) and missing R17, then 6 s
            boolean z = !a.r17ok[j] || a.r17[j] == 0; if (!z) { j++; continue; }
            int k = j; while (k < n && (!a.r17ok[k] || a.r17[k] == 0)) k++;
            boolean miss = false; for (int q = j; q < k; q++) if (!a.r17ok[q]) { miss = true; break; }
            if (k - j >= StrapR17.BLANK_RUN || miss) for (int q = j; q < Math.min(n, k + GUARD17); q++) blank[q] = true;
            j = k;
        }
        double sx = 0, sy = 0, sxx = 0, syy = 0, sxy = 0, ss = 0; int run = 0, runStart = -1;
        int[] d = new int[n];
        for (int j = Math.max(StrapR17.FIRST_INDEX, SKIP_START17); j < n; j++) {
            int hi = 5 * j - StrapR17.OFFSET; if (hi >= a.c.length || hi < 0) continue;
            int lo = Math.max(0, hi - (StrapR17.TAPS - 1) - GUARD16);
            if (blank[j] || !a.r17ok[j] || cum[hi + 1] - cum[lo] > 0) continue;
            judged[j] = true; d[j] = a.r17[j] - m[j];
            double x = m[j], y = a.r17[j]; sx += x; sy += y; sxx += x * x; syy += y * y; sxy += x * y; e.n++;
            int ad = Math.abs(d[j]); ss += (double) ad * ad; if (ad == 0) e.exact++; if (ad > e.maxAbs) e.maxAbs = ad;
        }
        // bad samples: |d| >= 4, or |d| >= 3 on BAD_RUN_N judged samples running
        boolean[] bad = new boolean[n];
        for (int j = 0; j < n; j++) {
            if (!judged[j]) { run = 0; continue; }
            int ad = Math.abs(d[j]);
            if (ad >= BAD_ABS) bad[j] = true;
            if (ad >= BAD_RUN_ABS) { if (run == 0) runStart = j; run++; if (run >= BAD_RUN_N) for (int q = runStart; q <= j; q++) bad[q] = true; } else run = 0;
        }
        for (int j = 0; j < n; j++) if (bad[j]) { e.badN++; if (e.firstBad < 0) e.firstBad = j; }
        if (e.n > 0) {
            e.rms = Math.sqrt(ss / e.n);
            double cxx = sxx - sx * sx / e.n, cyy = syy - sy * sy / e.n, cxy = sxy - sx * sy / e.n;
            if (cxx > 0) e.gain = cxy / cxx; if (cxx > 0 && cyy > 0) e.corr = cxy / Math.sqrt(cxx * cyy);
        }
        return e;
    }

    /** Notes of the exact comparison (old keys kept: r17_r16_gain, r17_r16_corr, r17_lag_ms, r17_r16_sec and the 6-30 Hz set). */
    static void exact(Map<String, String> m, Aligned a) {
        Exact e = compare(a);
        m.put("r17_method", a.fromStart ? "exact_chain" : "exact_chain_mid");      // mid: the reading's first R16 frame was not received; times count from the first full frame
        if (e.n < 20 * 100) { m.put("r17_r16_skipped", "exact_overlap_" + e.n / 100 + "_s"); if (e.n == 0) return; }
        else {
            m.put("r17_r16_gain", String.format(Locale.US, "%.4f", e.gain));
            m.put("r17_r16_corr", String.format(Locale.US, "%.4f", e.corr));
            m.put("r17_lag_ms", String.format(Locale.US, "%.0f", StrapR17.DELAY_S * 1000));      // the chain's own delay; alignment is by index
            m.put("r17_r16_sec", String.format(Locale.US, "%.0f", e.n / 100.0));
        }
        m.put("r17_exact_pct", String.format(Locale.US, "%.1f", 100.0 * e.exact / e.n));
        m.put("r17_res_rms", String.format(Locale.US, "%.3f", e.rms));
        m.put("r17_res_max", String.valueOf(e.maxAbs));
        m.put("r17_bad_n", String.valueOf(e.badN));
        m.put("r17_first_bad", e.firstBad < 0 ? "none" : String.format(Locale.US, "%.2f", e.firstBad / 100.0));      // seconds from the reading's first R16 sample (R17[j] <-> R16[5j])
        if (a.gapFrames > 0 || a.filledFrames > 0) m.put("r17_r16_gaps", a.gapFrames + "_missing_" + a.filledFrames + "_from_stored");
        if (e.n >= 20 * 100) try { freqGainAligned(m, e.model, a.r17, e.judged); } catch (Throwable ignored) { }
    }

    /** 6-30 Hz gain of real R17 over the model, Welch 10 s Hann windows (hop 5 s) over runs of judged samples, coherence-weighted (as freqGain, without its low-pass correction:
     *  the model holds the strap's own low-pass). r17_uV_per_count = gain x the firmware constant 1e6 / (2^17 x 120). */
    static void freqGainAligned(Map<String, String> m, int[] model, int[] real, boolean[] judged) {
        final int L = 1000, HOPW = 500, K0 = 60, K1 = 300;
        List<double[]> xs = new ArrayList<>(), ys = new ArrayList<>();
        int n = judged.length;
        for (int j = 0; j < n; ) {
            if (!judged[j]) { j++; continue; }
            int k = j; while (k < n && judged[k]) k++;
            if (k - j >= L) { double[] x = new double[k - j], y = new double[k - j]; for (int q = j; q < k; q++) { x[q - j] = model[q]; y[q - j] = real[q]; } xs.add(x); ys.add(y); }
            j = k;
        }
        int nb = K1 - K0 + 1; double[] sxr = new double[nb], sxi = new double[nb], sxx = new double[nb], syy = new double[nb]; int nw = 0;
        double[] w = new double[L]; for (int i = 0; i < L; i++) w[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / L);
        double[] cs = new double[L], sn = new double[L]; for (int i = 0; i < L; i++) { cs[i] = Math.cos(2 * Math.PI * i / L); sn[i] = Math.sin(2 * Math.PI * i / L); }
        for (int s = 0; s < xs.size(); s++) {
            double[] x = xs.get(s), y = ys.get(s);
            for (int a = 0; a + L <= x.length; a += HOPW) {
                double mx = 0, my = 0; for (int i = 0; i < L; i++) { mx += x[a + i]; my += y[a + i]; } mx /= L; my /= L;
                for (int k = K0; k <= K1; k++) {
                    double xr = 0, xi = 0, yr = 0, yi = 0; int idx = 0;
                    for (int i = 0; i < L; i++) { double u = (x[a + i] - mx) * w[i], v = (y[a + i] - my) * w[i]; xr += u * cs[idx]; xi -= u * sn[idx]; yr += v * cs[idx]; yi -= v * sn[idx]; idx += k; if (idx >= L) idx -= L; }
                    int b = k - K0; sxr[b] += xr * yr + xi * yi; sxi[b] += xr * yi - xi * yr; sxx[b] += xr * xr + xi * xi; syy[b] += yr * yr + yi * yi;
                }
                nw++;
            }
        }
        if (nw < 3) { m.put("r17_gain_f6_30", "skipped_" + nw + "_windows"); return; }
        double sw = 0, sg = 0, sc = 0; int nc = 0;
        for (int b = 0; b < nb; b++) {
            double mag = Math.hypot(sxr[b], sxi[b]), coh = mag * mag / (sxx[b] * syy[b]), gain = mag / sxx[b];
            sc += coh; nc++;
            if (coh < 0.98) continue; double wt = Math.min(1e6, coh / (1 - coh)); sg += wt * gain; sw += wt;
        }
        if (sw == 0) { m.put("r17_gain_f6_30", "low_coherence"); m.put("r17_coh_f6_30", String.format(Locale.US, "%.4f", sc / nc)); return; }
        double G = sg / sw;
        m.put("r17_gain_f6_30", String.format(Locale.US, "%.4f", G));
        m.put("r17_coh_f6_30", String.format(Locale.US, "%.4f", sc / nc));
        m.put("r17_uV_per_count", String.format(Locale.US, "%.5f", G * StrapR17.UV_PER_COUNT));
        m.put("r17_windows", String.valueOf(nw));
    }

    /**
     * 0.116.0 (N5): ONE integrity line for a reading's R16 (value of the note r16_integrity; no commas). bin = the live raw file (CRC count; may be null), live16 / live17 = its
     * frames with a good CRC, stored16 = the history copy (may be null). Fields: crc_fail=<R16 frames>/<all frames>, frames=<live R16 frames with samples>, gaps=<missing counters>,
     * short=<frames with n != 500 after the first>, stored=<stored frames matched by counter>, live_stored_diff=<samples that differ>/<samples compared>, stored_missing=<live frames
     * the stored copy lacks>, filled=<live gaps the stored copy fills>, r17_bad=<bad R17 samples on the exact chain>, r17_exact=<% exact>, ok=yes|no. Null when there is no R16.
     */
    static String integrity(byte[] bin, List<byte[]> live16, List<byte[]> live17, List<byte[]> stored16) {
        if (live16 == null || live16.isEmpty()) return null;
        int crc16 = 0, crcAll = 0;
        if (bin != null) for (byte[] f : ProAnalysis.frames(bin)) if (!ProAnalysis.crcOk(f)) { crcAll++; if (f.length == 1584) crc16++; }
        List<byte[]> s = byCounter(live16); int first = -1, last = -1, frames = 0;
        for (int i = 0; i < s.size(); i++) if (cnt(s.get(i)) > 0) { if (first < 0) first = i; last = i; frames++; }
        if (first < 0) return "crc_fail=" + crc16 + "/" + crcAll + " frames=0 ok=no";
        long gaps = 0; int shortN = 0; java.util.HashSet<Long> have = new java.util.HashSet<>();
        for (int i = first; i <= last; i++) { byte[] f = s.get(i); have.add(ctr(f)); if (i > first && cnt(f) != 500) shortN++; if (i > first) { long dc = ctr(f) - ctr(s.get(i - 1)); if (dc > 1) gaps += dc - 1; } }
        int stN = 0, cmp = 0, diff = 0, stMiss = 0, filled = 0;
        if (stored16 != null) {      // an empty list = the history copy has not arrived: every live frame counts as stored_missing
            java.util.HashMap<Long, byte[]> st = new java.util.HashMap<>(); for (byte[] f : stored16) if (f != null && f.length == 1584) st.put(ctr(f), f);
            for (int i = first; i <= last; i++) {
                byte[] f = s.get(i); byte[] g = st.get(ctr(f)); if (cnt(f) == 0) continue;
                if (g == null) { stMiss++; continue; }
                stN++; int n = Math.min(500, cnt(f)), ng = Math.min(500, cnt(g));
                if (n != ng) { diff += Math.abs(n - ng); }
                for (int k = 0; k < Math.min(n, ng); k++) { cmp++; int o = 34 + 3 * k; if (f[o] != g[o] || f[o + 1] != g[o + 1] || f[o + 2] != g[o + 2]) diff++; }
            }
            for (long c = ctr(s.get(first)); c <= ctr(s.get(last)); c++) if (!have.contains(c) && st.containsKey(c)) filled++;
        }
        String r17 = "r17_bad=na";
        try {
            if (live17 != null && !live17.isEmpty()) {
                Aligned a = align(live16, live17, stored16);
                if (a.why.isEmpty()) { Exact e = compare(a); r17 = e.n == 0 ? "r17_bad=na" : "r17_bad=" + e.badN + " r17_exact=" + String.format(Locale.US, "%.1f", 100.0 * e.exact / e.n); if (e.n > 0 && e.badN > 0) r17 += " r17_first_bad=" + String.format(Locale.US, "%.2f", e.firstBad / 100.0); }
                else r17 = "r17_bad=na_" + a.why;
            }
        } catch (Throwable t) { r17 = "r17_bad=na_error"; }
        boolean ok = crc16 == 0 && gaps - filled <= 0 && shortN == 0 && diff == 0 && !r17.matches(".*r17_bad=[1-9].*");
        return "crc_fail=" + crc16 + "/" + crcAll + " frames=" + frames + " gaps=" + gaps + " short=" + shortN
            + (stored16 == null ? " stored=none" : " stored=" + stN + " live_stored_diff=" + diff + "/" + cmp + " stored_missing=" + stMiss + " filled=" + filled)
            + " " + r17 + " ok=" + (ok ? "yes" : "no");
    }

    /** 0.116.0 (N4): the start-up decay of the reading's R16 (EcgR16Analyzer.startupDecay, the same fit the report uses), as notes; "none" when the fit is not accepted. */
    static Map<String, String> startupNotes(List<byte[]> f16) {
        Map<String, String> m = new LinkedHashMap<>();
        if (f16 == null || f16.isEmpty()) return m;
        double[] su = EcgR16Analyzer.startupDecay(byCounter(f16));
        if (su == null) { m.put("startup_tau_s", "none"); return m; }
        m.put("startup_tau_s", String.format(Locale.US, "%.3f", su[0]));
        m.put("startup_step_counts", String.format(Locale.US, "%.0f", su[1]));
        m.put("startup_resid", String.format(Locale.US, "%.3f", su[2]));
        return m;
    }

    /** R minus S of a mean beat (ProAnalysis meanFull, PRE samples before R): R = max within +-20 ms of the apex index, S = min from R to +60 ms. */
    static double p2p(double[] meanFull) {
        if (meanFull == null || meanFull.length < ProAnalysis.PRE + 40) return Double.NaN;
        int P = ProAnalysis.PRE; int ri = P; for (int k = P - 10; k <= P + 10; k++) if (meanFull[k] > meanFull[ri]) ri = k;
        double mn = meanFull[ri]; for (int k = ri; k <= Math.min(meanFull.length - 1, ri + 30); k++) mn = Math.min(mn, meanFull[k]);
        return meanFull[ri] - mn;
    }

    /** Notes from the 118 inner bytes (E u16 at 17) and our mean beat. */
    static Map<String, String> ev118(byte[] inner118, double[] meanFull) {
        Map<String, String> m = new LinkedHashMap<>();
        if (inner118 == null || inner118.length < 19 || (inner118[0] & 0xFF) != 2) { m.put("ev118_skipped", "no_event"); return m; }
        int E = (inner118[17] & 0xFF) | ((inner118[18] & 0xFF) << 8);
        int end147 = inner118.length >= 40 ? inner118[39] & 0xFF : 2; boolean skip147 = end147 != 2 || E == 0x7FFF || E == 0x8000 || E == 0xFFFF;      // 0.147.0 M3: b39 0 stopped / 3 failed, or a placeholder E (0x7FFF / 0x8000 / 0xFFFF)
        // was: m.put("ev118_E", String.valueOf(E));      // 0.147.0 M3 (was)
        if (skip147) m.put("ev118_skipped", end147 == 0 ? "stopped" : end147 == 3 ? "failed" : end147 != 2 ? "end_" + end147 : "placeholder_E"); else m.put("ev118_E", String.valueOf(E));      // 0.147.0 M3: the notes stop storing fill values (FIX-B NEEDS; Baseline ignores an older E >= 32767)
        double pp = p2p(meanFull);
        // was: if (Double.isNaN(pp)) { m.put("ev118_skipped", "no_mean_beat"); return m; }      // 0.147.0 FINALNIT2 (was)
        if (Double.isNaN(pp)) { m.put("ev118_skipped", skip147 ? m.get("ev118_skipped") + ";no_mean_beat" : "no_mean_beat"); return m; }      // 0.147.0 FINALNIT2 (REVIEW-CODE-2 NIT-2): a stopped / failed / placeholder window keeps its reason
        double pred = 1.326 * pp - 107;
        m.put("our_p2p_uV", String.format(Locale.US, "%.0f", pp));
        if (skip147) return m;      // 0.147.0 M3: our own p2p stays (Baseline P2P); no E prediction residual against a fill value
        m.put("E_pred", String.format(Locale.US, "%.0f", pred));
        m.put("E_resid_pct", String.format(Locale.US, "%.1f", 100.0 * (E - pred) / pred));
        return m;
    }
}
