package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026): the two A624 defects. (1) labq_one_r2 was written twice: the upper fitted root, then overwritten by the two slow-block R squared values,
//   so the stored line lost the root (remeter's secondary K of the upper root was NaN). The R squared values now go to labq_one_slowr2. (2) The start was found up to 0.5 s
//   late when a heartbeat's 10 Hz content set the lead-in limit above half the lead-in (LabParts.onset walked only forward): now LabParts.onsetEdge (the half-height
//   crossing). Nothing else changes.
// FILE VERSION 0.105.0 (1 Dec 2026): NEW. The METER RUN: gain, corner and ladder from ONE reading of about five minutes (file LabQ_ONE.wav, mode LabQuick.ONE = 'o').
// Pure Java (no Android): the plan, the analysis and the lines of the result card, tested off the phone (tools/LabOneTest.java). Nothing here is applied to the app.
//
// THE FILE (times from the start of the file; every block is a whole number of cycles, starts and ends at the sine zero)
//    0-5 s      silence
//    5-11 s     10 Hz lead-in, -54 dBFS: the analysis finds the start by it (LabParts.onset), as in every LabQ file
//   13-53 s     SLOW BLOCK 1: 0.10 Hz, 30.30 mV at the source (-28.6 dBFS, the level of the FRQ2 0.2 Hz block)   } the DC meter across the two lead ends
//   55-95 s     SLOW BLOCK 2: 0.05 Hz, same level                                                                 } swings: note its highest and lowest reading
//   98-230 s    FREQUENCY LADDER: 0.2 0.3 0.4 0.5 0.7 1 2 5 10 Hz, 30 20 15 12 10 8 7 7 7 s, 2 s apart, at HALF the FRQ2 amplitudes
//               (15.15 8.33 5.94 4.83 3.86 3.34 2.98 2.87 2.85 mV): the strap sees about the same size at every frequency, and half size keeps clear of the
//               amplitude effect that FRQ2 / AMP found at 4 to 5 Hz at full size
//  232-278 s    LEVEL LADDER: 10 Hz at -48, -60, -72, -84 dBFS (12 dB apart), 8 8 12 12 s
//  278-282 s    silence. The reading is planned 12 s longer (294 s) for pressing PLAY.
//
// THE MODEL (given, decode log 527): the signal passes two high-pass stages, the old phone's output blocker (tau1 about 0.342 s) and the strap's own input pole
// (tau2 0.396 s = 0.402 Hz, measured phone-free), which load each other a little (coupling term tau12 about 0.0205 s):
//    H(s) = P s^2 / (1 + S s + P s^2),  S = tau1 + tau2 + tau12 (0.7586),  P = tau1 tau2 (0.13549).
// S and P are what the tones can give. The ROOTS of 1 + S s + P s^2 (0.471 s and 0.288 s = 0.338 and 0.553 Hz) are NOT the two stages when the stages interact:
// neither root is the strap's pole, and tau2 = S - tau1 - tau12 cannot be worked out without tau1.
//
// 0.105.0 (1 Dec 2026, review): the primary K is the one with the strap corner THE APP HOLDS (it was the K with the fitted root nearer 0.40 Hz, +17 % wrong on the
// given chain); the roots give a secondary line only; the CORNER line compares S and P with the stored reference and adds the strap corner from the meter (two slow blocks).
//
// THE THREE NUMBERS
//  CORNER   least squares (in the logarithm) of S and P to the gains of the ladder blocks 0.2 to 5 Hz against the 10 Hz block of the same ladder; grid, then seven refinements.
//           The two slow blocks are NOT in the fit (they reach the strap much smaller; an amplitude effect would bend the fit): they are shown against the fitted curve as a check.
//           Shown: S, P, their percent difference to the reference (S_REF, P_REF), the single-pole equivalent (-3 dB point of both stages together), and
//           STRAP CORNER FROM THE METER (TWO SLOW BLOCKS): r(f) = strap amplitude (counts) / meter swing (mV) is proportional to f / sqrt(f^2 + fc^2), so with
//               rho = r(f1) / r(f2), f1 = 0.10 Hz, f2 = 0.05 Hz:   fc = f1 f2 sqrt((rho^2 - 1) / (f1^2 - rho^2 f2^2)),  1 < rho < f1 / f2.
//           Its uncertainty: sigma(rho)/rho = sqrt((0.1 mV / swing1)^2 + (0.1 mV / swing2)^2 + (noise1 / amp1)^2 + (noise2 / amp2)^2), carried through the closed form at
//           rho (1 - sigma) and rho (1 + sigma); the larger side, in percent of fc. Both slow frequencies lie far under the corner, so rho moves little with fc
//           (at 0.40 Hz: 1 % in rho is about 23 % in fc): with a meter that steps by 0.1 mV on a 13 mV swing this estimate is coarse, and the card says so.
//  LADDER   counts per played unit at each 10 Hz level against the -60 dBFS level, percent; the largest deviation over the usable levels.
//  GAIN     the meter sits AFTER the phone's blocker and BEFORE the strap's pole. For a slow block of frequency f:
//               K (uV per count) = meter swing (highest - lowest = peak to peak, mV) x 1000 x Hs(f) / (2 x strap amplitude (peak) in counts),   Hs(f) = f / sqrt(f^2 + fs^2)
//           fs = the strap's own corner AS THE APP HOLDS IT (EcgIntervals.STRAP_HP_FC_HZ, set by EcgScenario; 0.40 Hz by default, from phone-free step decays).
//           The K a fitted root would give is a secondary line ("not expected"), never offered for Apply.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class LabOne {
    private LabOne() {}

    static final int FS = SimDirect.FS;
    static final double LEAD_DB = -54.0;
    /** Source amplitude of the two slow blocks, mV at the phone's output (the FRQ2 0.2 Hz level, played on this rig in decode log 524 to 527). */
    static final double SLOW_MV = 30.30, SLOW_S = 40.0, SLOW_SKIP_S = 4.0;
    static final double[] SLOW_F = { 0.10, 0.05 };
    /** f Hz, source mV, seconds: half the amplitudes of LabQuick.FRQ2_BLOCKS (and its 5 Hz half block), continued to 10 Hz. */
    static final double[][] FREQ = { { 0.2, 15.15, 30 }, { 0.3, 8.33, 20 }, { 0.4, 5.94, 15 }, { 0.5, 4.83, 12 }, { 0.7, 3.86, 10 }, { 1.0, 3.34, 8 }, { 2.0, 2.98, 7 }, { 5.0, 2.87, 7 }, { 10.0, 2.85, 7 } };
    static final double[] LEVEL_DB = { -48, -60, -72, -84 }, LEVEL_S = { 8, 8, 12, 12 };
    static final int LEVEL_REF = 1;
    /** Part indices in plan(): 0 lead, 1-2 slow, 3-11 frequency ladder (11 = 10 Hz, the reference), 12-15 levels. */
    static final int I_SLOW = 1, I_FREQ = 3, I_REF10 = 11, I_LEVEL = 12, N_PARTS = 16;

    /** The limits of the plain-language checks. */
    static final double LEAD_MIN_COUNTS = 12000, LEAD_DROP = 0.85, SLOW_MIN_COUNTS = 1000, SLOW_R2_MIN = 0.90, METER_MIN_PP_MV = 3.0, METER_FULL_PP_MV = 13.0, METER_STEP_MV = 0.1,
        BEAT_MIN_COUNTS = 1500, K_SPREAD_MAX = 3.0, FIT_RES_MAX = 2.0, LADDER_MAX = 1.5, REF_DRIFT_MAX = 3.0;

    static final int BEATS_MIN = 30, BEATS_USED_MIN = 20;
    /** The stored reference of this rig (decode log 527): S and P of the chain, and the strap's own time constant from the phone-free step (0.396 s = 0.402 Hz). */
    static final double S_REF = 0.7586, P_REF = 0.13549, TAU2_REF = 0.396, FC_REF = 1.0 / (2 * Math.PI * TAU2_REF);
    /** S and P "agree" with the reference within REF_TOL percent; the app's corner is flagged when it is more than APP_FC_TOL percent off the phone-free reference; the corner from the meter is applied only under F2_UNC_MAX percent. */
    static final double REF_TOL = 3.0, APP_FC_TOL = 5.0, F2_UNC_MAX = 15.0;

    private static double db(double d) { return Math.pow(10.0, d / 20.0); }
    private static double mvDb(double mv) { return 20.0 * Math.log10(mv / LabQuick.VFS_MV); }

    // ------------------------------------------------------------------ plan
    static List<LabParts.Part> plan() {
        List<LabParts.Part> l = new ArrayList<>(); double t = LabParts.LEAD_S;
        l.add(new LabParts.Part("lead", 10, LEAD_DB, t, 6)); t += 8;
        for (int i = 0; i < SLOW_F.length; i++) { l.add(new LabParts.Part("s" + i, SLOW_F[i], mvDb(SLOW_MV), t, SLOW_S)); t += SLOW_S + (i == SLOW_F.length - 1 ? 3 : 2); }
        for (int i = 0; i < FREQ.length; i++) { double len = Math.max(1L, Math.round(FREQ[i][2] * FREQ[i][0])) / FREQ[i][0]; l.add(new LabParts.Part("q" + i, FREQ[i][0], mvDb(FREQ[i][1]), t, len)); t += len + 2; }
        for (int i = 0; i < LEVEL_DB.length; i++) { l.add(new LabParts.Part("l" + i, 10, LEVEL_DB[i], t, LEVEL_S[i])); t += LEVEL_S[i] + 2; }
        return l;
    }

    /**
     * The cue while the reading runs. The phone cannot know when PLAY was pressed (0 to 8 s after Start), so the meter is only asked for in the seconds that lie inside
     * the block for EVERY press time: block 1 is at 13+d to 53+d s, block 2 at 55+d to 95+d s (d = 0 to 8), so 21 to 53 s and 63 to 95 s (32 s each: 3.2 and 1.6 swings,
     * each holds a highest and a lowest). 0.105.0 (review): the windows were 16-60 s and 60-104 s; they reached into the end of block 1 (twice the swing of block 2) and into
     * the 0.2 Hz corner tone (1.8 times the swing of block 2), so a reading noted there made block 2 too large.
     */
    static final int CUE_B1_FROM = 21, CUE_B1_TO = 53, CUE_B2_FROM = 63, CUE_B2_TO = 95;
    static String cue(int s, long planMs) {
        int left = (int) Math.max(0, planMs / 1000 - s); String lf = String.format(Locale.UK, "%d:%02d left", left / 60, left % 60);
        if (s < 2) return "Get ready. Press PLAY on the old phone within 8 s of Start, then hands off.";
        if (s < 9) return "PRESS PLAY on the old phone now (" + (9 - s) + " s left to press it), then hands off.";
        if (s < CUE_B1_FROM) return "Lead-in tone, then the meter starts to swing slowly. Watch it; do not note yet (" + (CUE_B1_FROM - s) + " s).";
        if (s < CUE_B1_TO) return "SLOW BLOCK 1 (one swing every 10 s): note the meter's HIGHEST and LOWEST reading NOW  \u00b7  " + (CUE_B1_TO - s) + " s";
        if (s < CUE_B2_FROM) return "Write the two numbers of block 1 down. Do NOT note readings now: block 2 starts (" + (CUE_B2_FROM - s) + " s).";
        if (s < CUE_B2_TO) return "SLOW BLOCK 2 (one swing every 20 s): note HIGHEST and LOWEST NOW  \u00b7  " + (CUE_B2_TO - s) + " s";
        if (s < 106) return "Write the two numbers of block 2 down. STOP reading the meter: the next tones swing it more.";
        if (s < 240) return "Corner tones 0.2 to 10 Hz: keep still, no meter reading needed  \u00b7  " + lf;
        return "Ladder tones (four levels): keep still  \u00b7  " + lf;
    }

    // ------------------------------------------------------------------ the model
    /** |H| of the two-pole high-pass at f Hz, with the strap's own roll-off exp(-(f/213)^2) as in LabQuick.hnom. */
    static double h2(double f, double S, double P) { double w = 2 * Math.PI * f, dr = 1 - P * w * w, di = S * w; return P * w * w / Math.hypot(dr, di) * Math.exp(-(f / 213.0) * (f / 213.0)); }
    /** |H| of one high-pass pole fc at f Hz. */
    static double h1(double f, double fc) { return f / Math.sqrt(f * f + fc * fc); }
    /** The two pole frequencies of 1 + S s + P s^2 in Hz, lower first; NaN, NaN when the poles are not real (S^2 < 4 P). */
    static double[] poles(double S, double P) {
        double d = S * S - 4 * P; if (!(d >= 0) || !(P > 0)) return new double[] { Double.NaN, Double.NaN };
        double t1 = (S + Math.sqrt(d)) / 2, t2 = (S - Math.sqrt(d)) / 2; return new double[] { 1 / (2 * Math.PI * t1), 1 / (2 * Math.PI * t2) };
    }
    /** The frequency at which the fitted two-pole response is 0.7071 (what ONE high-pass pole with the same -3 dB point would be). */
    static double single(double S, double P) {
        double lo = 0.01, hi = 20; if (!(h2(lo, S, P) < Math.sqrt(0.5)) || !(h2(hi, S, P) > Math.sqrt(0.5))) return Double.NaN;
        for (int i = 0; i < 60; i++) { double m = Math.sqrt(lo * hi); if (h2(m, S, P) < Math.sqrt(0.5)) lo = m; else hi = m; }
        return Math.sqrt(lo * hi);
    }
    private static double sse(double[] f, double[] g, int n, double fRef, double S, double P) {
        double hr = h2(fRef, S, P), s = 0; for (int i = 0; i < n; i++) { double e = Math.log(g[i]) - Math.log(h2(f[i], S, P) / hr); s += e * e; } return s;
    }
    /** Least squares of S and P to gains g at frequencies f, each a ratio to the block at fRef: a 60 x 60 logarithmic grid (S 0.1 to 4, P 0.004 to 2), then seven refinements. Returns {S, P, residual rms in percent}. */
    static double[] fitSP(double[] f, double[] g, int n, double fRef) {
        if (n < 4) return new double[] { Double.NaN, Double.NaN, Double.NaN };
        double sLo = Math.log(0.1), sHi = Math.log(4.0), pLo = Math.log(0.004), pHi = Math.log(2.0), bs = 0, bp = 0, best = Double.MAX_VALUE; final int NG = 60;
        for (int pass = 0; pass < 8; pass++) {
            for (int i = 0; i < NG; i++) for (int j = 0; j < NG; j++) {
                double ls = sLo + (sHi - sLo) * i / (NG - 1), lp = pLo + (pHi - pLo) * j / (NG - 1), e = sse(f, g, n, fRef, Math.exp(ls), Math.exp(lp));
                if (e < best) { best = e; bs = ls; bp = lp; }
            }
            double ws = (sHi - sLo) * 0.1, wp = (pHi - pLo) * 0.1; sLo = bs - ws; sHi = bs + ws; pLo = bp - wp; pHi = bp + wp;
        }
        return new double[] { Math.exp(bs), Math.exp(bp), 100.0 * Math.sqrt(best / n) };
    }

    // ------------------------------------------------------------------ a slow block
    static final class Slow { double f, amp = Double.NaN, r2 = Double.NaN, noise = Double.NaN; boolean ok; String why = ""; }
    /** Sine + cosine + level + slope fitted to the 0.1 s medians of a slow block, from SLOW_SKIP_S after its start to its end (the medians take out the mains and most of the heartbeat, as SlowTone does). */
    static Slow slow(LabQuick.Rec R, double s0, LabParts.Part p) {
        Slow z = new Slow(); z.f = p.f;
        int ia = (int) Math.round((s0 + (p.start - LabParts.LEAD_S) + SLOW_SKIP_S) * FS), ib = (int) Math.round((s0 + (p.start - LabParts.LEAD_S) + p.len) * FS);
        if (ia < 0 || ib > R.c.length) { z.why = "the record ends before this block"; return z; }
        int nb = (ib - ia) / 50; double[] y = new double[nb]; double[] w = new double[50]; int miss = 0, off = 0, frs = 0; double mx = 0;
        for (int b = 0; b < nb; b++) {
            for (int k = 0; k < 50; k++) { int i = ia + b * 50 + k; if (!R.have[i]) miss++; else { if (!R.contact(i)) off++; if (R.fr(i)) frs++; mx = Math.max(mx, Math.abs(R.c[i])); } w[k] = R.c[i]; }
            Arrays.sort(w); y[b] = (w[24] + w[25]) / 2;
        }
        double[][] m = new double[4][5]; double mid = (nb - 1) / 2.0;
        for (int b = 0; b < nb; b++) { double t = (b - mid) / 10.0, ph = 2 * Math.PI * p.f * t; double[] v = { Math.sin(ph), Math.cos(ph), 1, t }; for (int r = 0; r < 4; r++) { for (int c = 0; c < 4; c++) m[r][c] += v[r] * v[c]; m[r][4] += v[r] * y[b]; } }
        double[] c = solve(m); if (c == null) { z.why = "no fit"; return z; }
        double sy = 0, st = 0, stt = 0, sty = 0; for (int b = 0; b < nb; b++) { double t = (b - mid) / 10.0; sy += y[b]; st += t; stt += t * t; sty += t * y[b]; }
        double sl = (nb * sty - st * sy) / (nb * stt - st * st), ic = (sy - sl * st) / nb, ssRes = 0, ssSlow = 0;
        double[] res = new double[nb];
        for (int b = 0; b < nb; b++) { double t = (b - mid) / 10.0, ph = 2 * Math.PI * p.f * t; double d = y[b] - (c[0] * Math.sin(ph) + c[1] * Math.cos(ph) + c[2] + c[3] * t), e = y[b] - (ic + sl * t); res[b] = d; ssRes += d * d; ssSlow += e * e; }
        z.amp = Math.hypot(c[0], c[1]); z.r2 = ssSlow > 0 ? 1 - ssRes / ssSlow : 0;
        // 0.105.0 (review): the noise of the amplitude, as LabQuick.tone does it: what is left after the fit, measured at neighbouring frequencies that are orthogonal over the same window (rms of their amplitudes, counts; the nearest ones only, j = 2 to 4 each side: farther up lies the breathing wander, which does not reach the block's own frequency. Baseline wander grows toward low frequencies, so a neighbour ABOVE the block counts with fj / f: the allowance for that)
        double T = nb / 10.0, s2 = 0; int nn = 0;
        for (int j = -4; j <= 4 && T > 0; j++) { if (j > -2 && j < 2) continue; double fj = p.f + j / T; if (fj < 0.5 / T) continue; double si = 0, sq = 0; for (int b = 0; b < nb; b++) { double ph = 2 * Math.PI * fj * (b - mid) / 10.0; si += res[b] * Math.cos(ph); sq += res[b] * Math.sin(ph); } double aj = 2.0 * Math.hypot(si, sq) / nb * Math.max(1.0, fj / p.f); s2 += aj * aj; nn++; }
        if (nn >= 3) z.noise = Math.sqrt(s2 / nn);
        if (miss > 0) z.why = "samples missing (" + miss + ")"; else if (off > 0.02 * (ib - ia)) z.why = "contact lost"; else if (frs > 0) z.why = "fast recovery in the block (the signal hit the rail?)"; else if (mx >= LabQuick.SAT_COUNTS) z.why = "saturated"; else if (z.r2 < SLOW_R2_MIN) z.why = "the slow sine explains only " + f(100 * z.r2, 0) + " % of the block (movement or wander; needs 90 %)"; else if (z.amp < SLOW_MIN_COUNTS) z.why = "only " + f(z.amp, 0) + " counts (needs " + f(SLOW_MIN_COUNTS, 0) + "): the volume was low";
        z.ok = z.why.isEmpty(); return z;
    }
    private static double[] solve(double[][] m) {
        int n = m.length;
        for (int i = 0; i < n; i++) {
            int p = i; for (int r = i + 1; r < n; r++) if (Math.abs(m[r][i]) > Math.abs(m[p][i])) p = r;
            if (Math.abs(m[p][i]) < 1e-9) return null;
            double[] t = m[i]; m[i] = m[p]; m[p] = t;
            for (int r = 0; r < n; r++) { if (r == i) continue; double g = m[r][i] / m[i][i]; for (int q = i; q <= n; q++) m[r][q] -= g * m[i][q]; }
        }
        double[] c = new double[n]; for (int i = 0; i < n; i++) c[i] = m[i][n] / m[i][i]; return c;
    }

    // ------------------------------------------------------------------ the wearer's own heartbeat
    static final class Clean { LabQuick.Rec R; int beats, used; double rCounts = Double.NaN; boolean done; }
    /**
     * The heartbeat is in the record with the tones (R about 1 mV in the rig wiring, against a -72 dBFS tone of 0.2 mV), and its 10 Hz content lands in the lock-in.
     * So: 1. every tone is fitted over the steady part of its block (sine, cosine, level, slope) and subtracted; 2. the beats are found in what is left (ProAnalysis.detectR);
     * 3. the median beat is built from the beats that lie wholly inside a steady part, each with the straight line through its two ends taken off; 4. that median beat is
     * subtracted from the ORIGINAL record at every beat. The tones are then measured on the result. Not done (the record stays as it is) with fewer than 30 beats found or 20 usable,
     * or when the median beat is under 1,500 counts at its largest point (about 0.1 mV: noise, not a heartbeat).
     */
    static Clean clean(LabQuick.Rec R, double s0, List<LabParts.Part> ps) {
        Clean C = new Clean(); C.R = R; int n = R.c.length; double[] e = R.c.clone(); boolean[] steady = new boolean[n];
        try {
            for (LabParts.Part p : ps) {
                double bs = s0 + (p.start - LabParts.LEAD_S), be = bs + p.len; int ia = (int) Math.round((bs + (p.f < 0.15 ? SLOW_SKIP_S : 2.0)) * FS), ib = (int) Math.round((be - 0.3) * FS), ja = Math.max(0, (int) Math.round(bs * FS)), jb = Math.min(n, (int) Math.round(be * FS));
                if (ia < 0 || ib > n || ib - ia < FS) continue;
                double[][] m = new double[4][5]; double mid = (ia + ib - 1) / 2.0; int step = p.f < 2 ? 5 : 1;
                for (int i = ia; i < ib; i += step) { double t = (i - mid) / FS, ph = 2 * Math.PI * p.f * t; double[] v = { Math.sin(ph), Math.cos(ph), 1, t }; for (int r = 0; r < 4; r++) { for (int c = 0; c < 4; c++) m[r][c] += v[r] * v[c]; m[r][4] += v[r] * R.c[i]; } }
                double[] c = solve(m); if (c == null) continue;
                for (int i = ja; i < jb; i++) { double ph = 2 * Math.PI * p.f * (i - mid) / FS; e[i] -= c[0] * Math.sin(ph) + c[1] * Math.cos(ph); }
                for (int i = ia; i < ib; i++) steady[i] = R.have[i];
            }
            int[] pk = ProAnalysis.detectR(e); C.beats = pk.length; if (pk.length < BEATS_MIN) return C;
            double[] rr = new double[pk.length - 1]; int nr = 0; for (int i = 1; i < pk.length; i++) { double d = (pk[i] - pk[i - 1]) / (double) FS; if (d > 0.3 && d < 2.0) rr[nr++] = d; }
            if (nr < 20) return C; Arrays.sort(rr, 0, nr); double rrMed = rr[nr / 2];
            int pre = (int) Math.min(0.30 * FS, 0.30 * rrMed * FS), post = (int) Math.min(0.60 * FS, 0.62 * rrMed * FS), L = pre + post + 1; List<double[]> bt = new ArrayList<>();
            for (int q : pk) {
                int a = q - pre, b = q + post; if (a < 0 || b >= n) continue; boolean in = true; for (int i = a; i <= b; i += 4) if (!steady[i]) { in = false; break; } if (!in) continue;
                double[] w = Arrays.copyOfRange(e, a, b + 1), h = Arrays.copyOfRange(w, 0, 20), t = Arrays.copyOfRange(w, L - 20, L); Arrays.sort(h); Arrays.sort(t); double y0 = h[10], y1 = t[10];
                for (int i = 0; i < L; i++) w[i] -= y0 + (y1 - y0) * (i - 10.0) / (L - 21.0); bt.add(w);
            }
            C.used = bt.size(); if (bt.size() < BEATS_USED_MIN) return C;
            double[] tp = new double[L], col = new double[bt.size()]; double mx = 0;
            for (int i = 0; i < L; i++) { for (int k = 0; k < col.length; k++) col[k] = bt.get(k)[i]; Arrays.sort(col); tp[i] = col.length % 2 == 1 ? col[col.length / 2] : 0.5 * (col[col.length / 2 - 1] + col[col.length / 2]); mx = Math.max(mx, Math.abs(tp[i])); }
            C.rCounts = mx; if (mx < BEAT_MIN_COUNTS) return C;      // what was found is noise, not a heartbeat: nothing is subtracted
            for (int i = 0; i < 10; i++) { double g = i / 10.0; tp[i] *= g; tp[L - 1 - i] *= g; }
            LabQuick.Rec N = new LabQuick.Rec(); N.c = R.c.clone(); N.fl = R.fl; N.have = R.have; N.secs = R.secs; N.lo = R.lo; N.q = R.q; N.res = R.res; N.prog = R.prog; N.hr = R.hr; N.state = R.state; N.I = R.I;
            for (int q : pk) for (int i = 0; i < L; i++) { int k = q - pre + i; if (k >= 0 && k < n) N.c[k] -= tp[i]; }
            C.R = N; C.done = true;
        } catch (Throwable ignored) { C.R = R; C.done = false; }
        return C;
    }

    // ------------------------------------------------------------------ gain from the meter numbers (also used alone, when the numbers are typed or changed later)
    static final class Gain {
        /** pp = meter swing (peak to peak, mV); k = K of each block with the app's corner; sensBlock = percent change of that block's K for 0.1 mV on its swing; sensK = percent change of the weighted K for 0.1 mV on that block's swing. */
        final double[] pp = { Double.NaN, Double.NaN }, k = { Double.NaN, Double.NaN }, sensBlock = { Double.NaN, Double.NaN }, sensK = { Double.NaN, Double.NaN }, KRoot = { Double.NaN, Double.NaN };
        /** K = the primary K (strap corner as the app holds it, fc); KRef = with the phone-free reference corner FC_REF; KRoot = if a fitted root were the strap's pole (secondary, never applied). */
        double K = Double.NaN, KRef = Double.NaN, fc = Double.NaN, spread = Double.NaN; int n, state; String why = ""; boolean meterLow;
    }
    /** One block: K (uV per count) = meter swing (peak to peak, mV) x 1000 x Hs(f) / (2 x strap amplitude (peak) in counts), Hs(f) = f / sqrt(f^2 + fs^2). */
    static double k(double ppMv, double f, double ampCounts, double fs) { return ppMv * 1000.0 * h1(f, fs) / (2.0 * ampCounts); }
    /** The blocks weighted by swing squared (the meter's 0.1 mV step is the same in both blocks). use[b] = block b counts. NaN when none. */
    private static double wk(double[] pp, double[] amp, boolean[] use, double fs) { double sk = 0, sw = 0; for (int b = 0; b < 2; b++) if (use[b]) { double w = pp[b] * pp[b]; sw += w; sk += w * k(pp[b], SLOW_F[b], amp[b], fs); } return sw > 0 ? sk / sw : Double.NaN; }
    /**
     * meter = { highest 1, lowest 1, highest 2, lowest 2 } in mV (DC range), NaN where nothing was typed; amp = strap amplitude (peak) of the two slow blocks in counts (NaN = block not usable);
     * fcApp = the strap corner the app holds (Hz): the PRIMARY K uses it; roots = the two roots of the fit in Hz (null or NaN: none), for the secondary line only. state 0 none, 1 partly, 2 complete.
     */
    static Gain gain(double[] meter, double[] amp, double fcApp, double[] roots) {
        Gain G = new Gain(); boolean any = false; boolean[] use = new boolean[2]; if (!(fcApp > 0)) fcApp = 0.40; G.fc = fcApp;
        for (int b = 0; b < 2; b++) {
            double hi = meter == null || meter.length < 4 ? Double.NaN : meter[2 * b], lo = meter == null || meter.length < 4 ? Double.NaN : meter[2 * b + 1];
            if (Double.isNaN(hi) || Double.isNaN(lo) || Double.isInfinite(hi) || Double.isInfinite(lo)) continue; any = true;
            double pp = hi - lo; G.pp[b] = pp;
            if (!(pp > 0)) { G.why = "block " + (b + 1) + ": the highest reading must be above the lowest"; continue; }
            if (pp < METER_MIN_PP_MV) { G.meterLow = true; G.why = "block " + (b + 1) + ": a swing of " + f(pp, 1) + " mV is too small to read on a meter that steps by 0.1 mV (needs " + f(METER_MIN_PP_MV, 0) + " mV; full volume gave about " + f(METER_FULL_PP_MV, 0) + " mV in block 1)"; continue; }
            if (amp == null || amp.length < 2 || Double.isNaN(amp[b]) || !(amp[b] > 0)) continue;
            use[b] = true; G.k[b] = k(pp, SLOW_F[b], amp[b], fcApp); G.sensBlock[b] = 100.0 * METER_STEP_MV / pp; G.n++;
        }
        if (!any) { G.why = "no meter numbers typed"; return G; }
        if (G.n == 0) { if (G.why.isEmpty()) G.why = "no slow block is usable"; return G; }
        G.K = wk(G.pp, amp, use, fcApp); G.KRef = wk(G.pp, amp, use, FC_REF);
        for (int i = 0; i < 2; i++) if (roots != null && roots.length > i && roots[i] > 0) G.KRoot[i] = wk(G.pp, amp, use, roots[i]);
        for (int b = 0; b < 2; b++) if (use[b]) { double[] q = G.pp.clone(); q[b] += METER_STEP_MV; G.sensK[b] = 100.0 * (wk(q, amp, use, fcApp) / G.K - 1.0); }
        if (G.n == 2) G.spread = 100.0 * Math.abs(G.k[0] - G.k[1]) / G.K;
        if (!G.meterLow && G.pp[0] > 0 && G.pp[0] < 0.5 * METER_FULL_PP_MV) G.meterLow = true;
        G.state = G.n == 2 && G.spread <= K_SPREAD_MAX && !G.meterLow ? 2 : 1;
        return G;
    }

    // ------------------------------------------------------------------ 0.105.0 (review): the strap corner from the meter (two slow blocks)
    static final class Corner2 {
        /** fc Hz; unc = its uncertainty in percent (infinite when the upper side is open); rho = r(f1) / r(f2); sig = sigma of rho in percent; lo, hi = fc at rho -+ sigma (hi infinite when open). */
        double fc = Double.NaN, unc = Double.NaN, rho = Double.NaN, sig = Double.NaN, lo = Double.NaN, hi = Double.NaN; String why = "";
        boolean applicable() { return fc > 0.005 && fc <= 3.0 && unc < F2_UNC_MAX; }
    }
    /** The single high-pass pole fc for which r(f1) / r(f2) = rho, r(f) = f / sqrt(f^2 + fc^2) (closed form); NaN outside 1 < rho < f1 / f2. */
    static double fcOf(double rho, double f1, double f2) {
        double num = rho * rho - 1.0, den = f1 * f1 - rho * rho * f2 * f2; if (!(num > 0) || !(den > 0)) return Double.NaN;
        return f1 * f2 * Math.sqrt(num / den);
    }
    /**
     * pp = meter swing of the two slow blocks (mV, peak to peak), amp = strap amplitude (counts), noise = noise of that amplitude (counts; NaN is taken as 0).
     * r = amp / pp at 0.10 and 0.05 Hz; the meter's scale, K and the volume cancel in the ratio. The meter is taken to read both frequencies alike (a DC meter that averages
     * over a few tenths of a second reads the faster block a little low, which makes fc read low).
     */
    static Corner2 corner2(double[] pp, double[] amp, double[] noise) {
        Corner2 C = new Corner2(); double f1 = SLOW_F[0], f2 = SLOW_F[1];
        if (pp == null || amp == null || !(pp[0] > 0) || !(pp[1] > 0) || !(amp[0] > 0) || !(amp[1] > 0)) { C.why = "it needs both slow blocks usable and the meter's highest and lowest reading in each"; return C; }
        if (pp[0] < METER_MIN_PP_MV || pp[1] < METER_MIN_PP_MV) { C.why = "a meter swing is under " + f(METER_MIN_PP_MV, 0) + " mV"; return C; }
        C.rho = (amp[0] / pp[0]) / (amp[1] / pp[1]);
        double n0 = noise == null || !(noise[0] > 0) ? 0 : noise[0] / amp[0], n1 = noise == null || !(noise[1] > 0) ? 0 : noise[1] / amp[1], m0 = METER_STEP_MV / pp[0], m1 = METER_STEP_MV / pp[1];
        double sg = Math.sqrt(m0 * m0 + m1 * m1 + n0 * n0 + n1 * n1); C.sig = 100.0 * sg;
        C.fc = fcOf(C.rho, f1, f2);
        if (Double.isNaN(C.fc)) { C.why = "the ratio of the two blocks is " + f(C.rho, 3) + (C.rho >= f1 / f2 ? ", at or over " + f(f1 / f2, 0) + ": no single pole gives that (a pole far above 1 Hz, or a reading error)" : ", at or under 1: no high-pass pole gives that (a reading error)"); return C; }
        double l = fcOf(C.rho * (1 - sg), f1, f2), h = fcOf(C.rho * (1 + sg), f1, f2);
        C.lo = Double.isNaN(l) ? 0 : l; C.hi = Double.isNaN(h) ? Double.POSITIVE_INFINITY : h;
        C.unc = Double.isInfinite(C.hi) ? Double.POSITIVE_INFINITY : 100.0 * Math.max(C.hi - C.fc, C.fc - C.lo) / C.fc;
        return C;
    }
    /** "" when "Apply measured corner" may be used, else the reason it is off (one sentence). */
    static String cornerApplyReason(Corner2 C) {
        if (C == null || Double.isNaN(C.fc)) return "Apply measured corner is off: the strap corner from the meter is not worked out" + (C == null || C.why.isEmpty() ? "" : " (" + C.why + ")") + ".";
        if (!(C.unc < F2_UNC_MAX)) return "Apply measured corner is off: the strap corner from the meter is uncertain by " + (Double.isInfinite(C.unc) ? "more than 100" : f(C.unc, 0)) + " % (limit " + f(F2_UNC_MAX, 0) + " %). A meter that steps by 0.1 mV cannot do better on these swings; the phone-free step is the better measurement of the strap's corner.";
        if (!(C.fc > 0.005 && C.fc <= 3.0)) return "Apply measured corner is off: " + f(C.fc, 3) + " Hz is outside 0.005 to 3 Hz.";
        return "";
    }
    /** The sentence of the CORNER line about the strap corner from the meter. */
    static String corner2Line(Corner2 C) {
        if (C == null || Double.isNaN(C.fc)) return "Strap corner from the meter (two slow blocks): not worked out" + (C == null || C.why.isEmpty() ? "" : ": " + C.why) + ".";
        return "Strap corner from the meter (two slow blocks): " + f(C.fc, 3) + " Hz \u00b1 " + (Double.isInfinite(C.unc) ? "more than 100" : f(C.unc, 0)) + " % (" + f(C.lo, 2) + " to " + (Double.isInfinite(C.hi) ? "no upper limit" : f(C.hi, 2) + " Hz") + "; ratio of the blocks " + f(C.rho, 4) + " \u00b1 " + f(C.sig, 2) + " %, from 0.1 mV on each meter swing and the noise of the strap amplitudes).";
    }
    /** The app's corner against the reference and against this run's S and P: "" when nothing is wrong, else the flag sentence. S, P may be NaN (no fit). */
    static String appCornerFlag(double fcApp, double S, double P, Corner2 C) {
        StringBuilder b = new StringBuilder();
        if (Math.abs(100.0 * (fcApp / FC_REF - 1.0)) > APP_FC_TOL) b.append("THE APP'S STRAP CORNER ").append(f(fcApp, 3)).append(" Hz IS NOT THE PHONE-FREE REFERENCE ").append(f(FC_REF, 3)).append(" Hz (").append(sp(100.0 * (fcApp / FC_REF - 1.0))).append("): K above is worked out with the app's corner and moves with it. ");
        if (S > 0 && P > 0) { double t2 = 1.0 / (2 * Math.PI * fcApp), t12 = S - t2 - P / t2; if (t12 < -0.02 * S) b.append("With ").append(f(fcApp, 3)).append(" Hz as the strap's corner, this run's S and P would need a NEGATIVE coupling term (").append(f(t12, 3)).append(" s): that corner does not fit this run. "); }
        if (C != null && C.applicable() && Math.abs(100.0 * (C.fc / fcApp - 1.0)) > C.unc) b.append("The strap corner from the meter (").append(f(C.fc, 3)).append(" Hz) differs from the app's by ").append(sp(100.0 * (C.fc / fcApp - 1.0))).append(", more than its uncertainty. ");
        return b.toString().trim();
    }

    // ------------------------------------------------------------------ the whole run
    static final class Out {
        double s0 = Double.NaN, hum = Double.NaN, S = Double.NaN, P = Double.NaN, res = Double.NaN, dS = Double.NaN, dP = Double.NaN, fEq = Double.NaN, ladMax = Double.NaN, ladSpan = Double.NaN, refDrift = Double.NaN;
        int nFit, nLev, stGain, stCorner, stLadder, cBase; boolean volLow, found;
        LabQuick.Seg lead; Clean clean; final Slow[] slow = new Slow[2]; final LabQuick.Seg[] fq = new LabQuick.Seg[FREQ.length], lv = new LabQuick.Seg[LEVEL_DB.length];
        final double[] gainF = new double[FREQ.length + 2], dev = new double[LEVEL_DB.length], slowVsFit = { Double.NaN, Double.NaN }, roots = { Double.NaN, Double.NaN }; Gain G; Corner2 C2; boolean refAgree; String appFlag = "", applyCornerWhy = "";
        String lineGain = "", lineCorner = "", lineLadder = ""; final List<String> checks = new ArrayList<>();
        final SimDirect.Result Z = new SimDirect.Result();
    }
    private static String f(double v, int d) { return Double.isNaN(v) || Double.isInfinite(v) ? "n/a" : String.format(Locale.US, "%." + d + "f", v); }
    private static String sp(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.US, "%+.1f %%", v); }
    static String mark(int state) { return state == 2 ? "\u25cf " : state == 1 ? "\u25d0 " : "\u25cb "; }

    /** From the R16 frames of the reading. */
    static Out analyse(List<byte[]> fr, double[] meter, double appUv, double appFc, double refLead, boolean gated) { return analyse(LabQuick.decode(fr), meter, appUv, appFc, refLead, gated); }

    /**
     * meter = the four DC readings in mV (null or NaN: none typed); appUv = the scale the app uses; appFc = the strap corner the app holds, in Hz (0.40 by default; not above 0 is taken as 0.40);
     * refLead = lead-in counts of an earlier run at the same -54 dBFS (NaN: none), for the volume check; gated = the rig gate passed in the last 4 hours (false: every box stays at "partly").
     */
    static Out analyse(LabQuick.Rec R, double[] meter, double appUv, double appFc, double refLead, boolean gated) {
        Out O = new Out(); SimDirect.Result Z = O.Z; Z.notes.put("labq_mode", "ONE"); if (!(appFc > 0)) appFc = 0.40;
        List<LabParts.Part> ps = plan();
        if (R == null || R.c.length < 60 * FS) { Z.card.add("The record is shorter than 60 s: no result. Start the reading, then press PLAY on the old phone within the first 8 seconds."); return O; }
        O.s0 = LabParts.onsetEdge(R.c);      // 0.127.0 (A624): the half-height crossing; onset() could be 0.5 s late
        if (Double.isNaN(O.s0)) { Z.card.add("No 10 Hz lead-in was found: nothing can be measured from this reading. Was the old phone's media volume at MAXIMUM, the cable plugged in and on the strap (clip on the clasp, foil on the finger), effects off, and PLAY pressed in the first 8 seconds?"); return O; }
        O.found = true; double s0 = O.s0; Z.notes.put("labq_onset_s", f(s0, 2));
        O.clean = clean(R, s0, ps); R = O.clean.R;      // the tones are measured with the wearer's heartbeat taken out (the rail and contact checks read the same flags)
        LabQuick.Seg lead = LabQuick.tone(R, s0, ps.get(0), Double.NaN, appUv); O.lead = lead; Z.notes.put("labq_lead_counts", f(lead.amp, 0)); Z.notes.put("labq_lead_db", f(LEAD_DB, 0));
        double end = s0 + (ps.get(N_PARTS - 1).start + ps.get(N_PARTS - 1).len - LabParts.LEAD_S);
        if (end * FS > R.c.length) O.checks.add("The reading ended " + f(end - R.c.length / (double) FS, 0) + " s before the file did: the last blocks are missing.");
        // volume
        if (!(lead.amp >= LEAD_MIN_COUNTS)) { O.volLow = true; O.checks.add("VOLUME LOW: the lead-in is " + f(lead.amp, 0) + " counts (under " + f(LEAD_MIN_COUNTS, 0) + "). The old phone's media volume was not at MAXIMUM, or the contact is poor. Nothing ticks from this run: set the volume to maximum and repeat."); }
        else if (refLead > 0 && lead.amp < LEAD_DROP * refLead) { O.volLow = true; O.checks.add("VOLUME LOWER THAN BEFORE: the lead-in is " + f(lead.amp, 0) + " counts, " + f(100 * (1 - lead.amp / refLead), 0) + " % under the " + f(refLead, 0) + " of the earlier run. The old phone's media volume was probably not at MAXIMUM. Nothing ticks from this run."); }
        if (!lead.ok) O.checks.add("The 10 Hz lead-in is not clean (" + lead.why + ").");
        // hum
        int hf = (int) (Math.max(0, s0) * FS), ht = (int) Math.min(R.c.length, end * FS); O.hum = LabQuick.mains(R, hf, ht, appUv);
        if (!Double.isNaN(O.hum) && O.hum > LabQuick.MAINS_MAX_UV) O.checks.add("50 Hz pick-up " + f(O.hum, 1) + " uV (limit " + f(LabQuick.MAINS_MAX_UV, 0) + "): the old phone on its charger, or a loose lead? The numbers stand, but repeat with less hum if a box does not tick.");
        Z.notes.put("labq_one_hum", f(O.hum, 1));

        // every block
        for (int i = 0; i < 2; i++) { O.slow[i] = slow(R, s0, ps.get(I_SLOW + i)); if (!O.slow[i].ok) O.checks.add("Slow block " + (i + 1) + " (" + f(SLOW_F[i], 2) + " Hz) is not usable: " + O.slow[i].why + "."); }
        StringBuilder bad = new StringBuilder(); boolean rail = false;
        for (int i = 0; i < FREQ.length; i++) { LabQuick.Seg s = LabQuick.tone(R, s0, ps.get(I_FREQ + i), Double.NaN, appUv); O.fq[i] = s; if (!s.ok) { bad.append(bad.length() > 0 ? "; " : "").append(f(s.f, 1)).append(" Hz: ").append(s.why); if (s.why.startsWith("saturated") || s.why.startsWith("fast")) rail = true; } }
        for (int i = 0; i < LEVEL_DB.length; i++) { LabQuick.Seg s = LabQuick.tone(R, s0, ps.get(I_LEVEL + i), Double.NaN, appUv); O.lv[i] = s; if (s.why.startsWith("saturated") || s.why.startsWith("fast")) rail = true; }
        if (bad.length() > 0) O.checks.add("Corner tones not usable: " + bad + ".");
        if (rail) O.checks.add("The signal reached the amplifier's limit in a block: the contact jumped or the level is too high for this strap. Those blocks are left out.");

        // CORNER: gains per played unit against the 10 Hz block of the frequency ladder (the lead-in when that block is not usable)
        LabQuick.Seg ref = O.fq[FREQ.length - 1]; double refU = ref.ok ? ref.amp / db(ref.dbfs) : lead.ok ? lead.amp / db(LEAD_DB) : Double.NaN;
        if (ref.ok && lead.amp > 0) { O.refDrift = 100.0 * ((ref.amp / db(ref.dbfs)) / (lead.amp / db(LEAD_DB)) - 1.0); if (Math.abs(O.refDrift) > REF_DRIFT_MAX) O.checks.add("The 10 Hz block of the corner tones is " + sp(O.refDrift) + " against the lead-in per played unit (limit 3 %): the volume or the contact changed during the run."); }
        double[] ff = new double[FREQ.length + 2], gg = new double[FREQ.length + 2]; int n = 0; StringBuilder gl = new StringBuilder(); Arrays.fill(O.gainF, Double.NaN); int nLow = 0;
        for (int i = 0; i < 2; i++) { int j = 1 - i; if (O.slow[j].ok && refU > 0) O.gainF[i] = O.slow[j].amp / db(mvDb(SLOW_MV)) / refU; }      // 0.05 Hz first. NOT in the fit: the slow blocks reach the strap two to seven times smaller than the ladder blocks, so any amplitude effect of the strap (FRQ2 / AMP found one) would bend S and P; they are a check of the fitted curve instead
        for (int i = 0; i < FREQ.length - 1; i++) { LabQuick.Seg s = O.fq[i]; if (s.ok && refU > 0) { O.gainF[i + 2] = s.amp / db(s.dbfs) / refU; ff[n] = s.f; gg[n++] = O.gainF[i + 2]; if (s.f < 0.6) nLow++; } }
        for (int i = 0; i < n; i++) gl.append(i > 0 ? ", " : "").append(f(ff[i], ff[i] < 0.1 ? 2 : 1)).append(" Hz ").append(f(gg[i], 4));
        O.nFit = n;
        // GAIN first (the CORNER line needs the meter swings): the primary K uses the corner the app holds
        double[] amp = { O.slow[0].ok ? O.slow[0].amp : Double.NaN, O.slow[1].ok ? O.slow[1].amp : Double.NaN }, noise = { O.slow[0].noise, O.slow[1].noise };
        boolean fit = n >= 5 && nLow >= 3;
        if (fit) { double[] sp = fitSP(ff, gg, n, 10.0); O.S = sp[0]; O.P = sp[1]; O.res = sp[2]; double[] pl = poles(O.S, O.P); O.roots[0] = pl[0]; O.roots[1] = pl[1]; O.fEq = single(O.S, O.P); O.dS = 100.0 * (O.S / S_REF - 1.0); O.dP = 100.0 * (O.P / P_REF - 1.0); O.refAgree = Math.abs(O.dS) <= REF_TOL && Math.abs(O.dP) <= REF_TOL; }
        O.G = gain(meter, amp, appFc, O.roots);
        O.C2 = corner2(O.G.pp, amp, noise); O.applyCornerWhy = cornerApplyReason(O.C2); O.appFlag = appCornerFlag(appFc, O.S, O.P, O.C2);
        if (fit) {
            boolean real = !Double.isNaN(O.roots[0]);
            StringBuilder sc = new StringBuilder(); for (int i = 0; i < 2; i++) if (!Double.isNaN(O.gainF[i])) { O.slowVsFit[i] = 100.0 * (O.gainF[i] / (h2(SLOW_F[1 - i], O.S, O.P) / h2(10.0, O.S, O.P)) - 1.0); sc.append(sc.length() > 0 ? ", " : "").append(f(SLOW_F[1 - i], 2)).append(" Hz ").append(sp(O.slowVsFit[i])); }
            O.cBase = n >= 7 && O.res <= FIT_RES_MAX && Math.abs(nz(O.refDrift)) <= REF_DRIFT_MAX && O.refAgree ? 2 : 1; O.stCorner = O.appFlag.isEmpty() ? O.cBase : 1;
            double t2 = 1.0 / (2 * Math.PI * appFc);
            O.lineCorner = "S " + f(O.S, 4) + " s, P " + f(O.P, 5) + " s\u00b2 (" + n + " blocks, fit residual " + f(O.res, 2) + " % rms" + (O.res > FIT_RES_MAX ? ", over " + f(FIT_RES_MAX, 0) + " %: the two-stage model does not describe this run well" : "") + "). "
                + "Against the stored reference (S " + f(S_REF, 4) + ", P " + f(P_REF, 5) + "): S " + sp(O.dS) + ", P " + sp(O.dP) + ": " + (O.refAgree ? "they agree (limit " + f(REF_TOL, 0) + " %)" : "THEY DIFFER (limit " + f(REF_TOL, 0) + " %): another phone, another strap, or the contact changed") + ". "
                + "As ONE pole the chain would be " + f(O.fEq, 3) + " Hz (-3 dB point of both stages together). "
                + "S and P describe the old phone's blocker and the strap TOGETHER; they do not give the strap's own corner" + (real ? " (the roots of the fit, " + f(O.roots[0], 3) + " and " + f(O.roots[1], 3) + " Hz, are not the two stages, because the stages load each other)" : "") + ". That corner needs the phone-free step, or the meter at two slow frequencies: "
                + corner2Line(O.C2) + " "
                + "The app holds " + f(appFc, 3) + " Hz (" + f(t2, 3) + " s): with it, S and P leave " + f(O.P / t2, 3) + " s for the phone's blocker and " + f(O.S - t2 - O.P / t2, 3) + " s of coupling (reference " + f(P_REF / TAU2_REF, 3) + " and " + f(S_REF - TAU2_REF - P_REF / TAU2_REF, 3) + " s)."
                + (O.appFlag.isEmpty() ? "" : " " + O.appFlag)
                + (sc.length() > 0 ? " Slow blocks against the fitted curve (not in the fit, a check): " + sc + "." : "");
        } else { O.stCorner = O.cBase = n > 0 ? 1 : 0; O.lineCorner = "No fit of S and P: " + n + " usable blocks, " + nLow + " of them under 0.6 Hz (needs 5 and 3). Repeat the run, arm on the table, still. " + corner2Line(O.C2) + (O.appFlag.isEmpty() ? "" : " " + O.appFlag); }
        if (n > 0) O.lineCorner += " Gain against 10 Hz: " + gl + ".";

        // LADDER: counts per played unit against the -60 dBFS level
        LabQuick.Seg lr = O.lv[LEVEL_REF]; Arrays.fill(O.dev, Double.NaN); StringBuilder ll = new StringBuilder(); double lo = Double.NaN, hi = Double.NaN, worst = 0; int nl = 0;
        for (int i = 0; i < LEVEL_DB.length; i++) {
            LabQuick.Seg s = O.lv[i]; ll.append(i > 0 ? ", " : "").append(f(LEVEL_DB[i], 0)).append(" dBFS ");
            if (!s.ok || !lr.ok) { ll.append("not usable (").append(!lr.ok && i != LEVEL_REF ? "the -60 dBFS reference is not usable" : s.why).append(")"); continue; }
            O.dev[i] = 100.0 * ((s.amp / db(LEVEL_DB[i])) / (lr.amp / db(LEVEL_DB[LEVEL_REF])) - 1.0); nl++; worst = Math.max(worst, Math.abs(O.dev[i]));
            lo = Double.isNaN(lo) ? LEVEL_DB[i] : Math.min(lo, LEVEL_DB[i]); hi = Double.isNaN(hi) ? LEVEL_DB[i] : Math.max(hi, LEVEL_DB[i]);
            ll.append(i == LEVEL_REF ? "reference" : sp(O.dev[i])).append(" (noise ").append(f(100 * s.rel, 1)).append(" %)");
        }
        O.nLev = nl;
        if (nl >= 2) {
            O.ladMax = worst; O.ladSpan = hi - lo; O.stLadder = nl >= 3 && O.ladSpan >= 24 && worst <= LADDER_MAX ? 2 : 1;
            O.lineLadder = "Largest deviation " + f(worst, 1) + " % over " + f(O.ladSpan, 0) + " dB (" + nl + " of 4 levels, against the -60 dBFS level)" + (worst > LADDER_MAX ? ", over the " + f(LADDER_MAX, 1) + " % limit" : "") + (nl < 4 ? ". A level too noisy to measure is left out, not guessed" : "") + ". By level: " + ll + ".";
        } else { O.stLadder = 0; O.lineLadder = "Not measured: " + nl + " usable level" + (nl == 1 ? "" : "s") + ". By level: " + ll + "."; }

        // GAIN: the box does not fill while the app's corner is flagged (K moves with it)
        O.stGain = O.appFlag.isEmpty() ? O.G.state : Math.min(1, O.G.state); O.lineGain = gainLine(O.G, amp, appUv);

        if (O.volLow || !gated) { O.stGain = Math.min(1, O.stGain); O.stCorner = Math.min(1, O.stCorner); O.stLadder = Math.min(1, O.stLadder); }
        if (!gated) O.checks.add("No passed rig gate in the last 4 hours: the numbers are shown, but no box is ticked from this run.");

        // card
        Z.card.add("METER RUN, start found " + f(s0, 1) + " s into the reading, lead-in " + f(lead.amp, 0) + " counts, 50 Hz " + f(O.hum, 1) + " uV, slow blocks " + f(amp[0], 0) + " and " + f(amp[1], 0) + " counts.");
        Z.card.add(O.clean != null && O.clean.done ? "Your own heartbeat was taken out before the tones were measured: " + O.clean.beats + " beats found, the median beat of " + O.clean.used + " (largest point " + f(O.clean.rCounts, 0) + " counts) subtracted at each." : "No heartbeat was taken out (" + (O.clean == null ? 0 : O.clean.beats) + " candidate beats, " + (O.clean == null ? 0 : O.clean.used) + " usable, median beat " + f(O.clean == null ? Double.NaN : O.clean.rCounts, 0) + " counts at its largest point; needs 30, 20 and 1,500). If a heartbeat is in the record, the low levels of the ladder carry its 10 Hz content.");
        for (String c : O.checks) Z.card.add("\u2022 " + c);
        if (O.checks.isEmpty()) Z.card.add("Checks passed: start found, volume as expected, no rail, hum under the limit, every block in range.");
        Z.card.add(mark(O.stGain) + "GAIN: " + O.lineGain);
        Z.card.add(mark(O.stCorner) + "CORNER: " + O.lineCorner);
        Z.card.add(mark(O.stLadder) + "LADDER: " + O.lineLadder);
        Z.card.add("How K is worked out: the meter sits after the old phone's blocker and before the strap's own high-pass, so between the meter and the strap's record there is only the strap's corner fs, taken as the app holds it (" + f(appFc, 3) + " Hz). K (\u00b5V per count) = meter swing (highest - lowest = peak to peak, mV) x 1000 x f / sqrt(f\u00b2 + fs\u00b2) / (2 x strap amplitude (peak) in counts), once per slow block (f 0.10 and 0.05 Hz). Nothing is applied until you press an Apply button and confirm.");
        if (!O.applyCornerWhy.isEmpty()) Z.card.add(O.applyCornerWhy);
        // notes (one stored line)
        Z.notes.put("labq_one_S", f(O.S, 4)); Z.notes.put("labq_one_P", f(O.P, 5)); Z.notes.put("labq_one_res", f(O.res, 2)); Z.notes.put("labq_one_r1", f(O.roots[0], 4)); Z.notes.put("labq_one_r2", f(O.roots[1], 4)); Z.notes.put("labq_one_feq", f(O.fEq, 4)); Z.notes.put("labq_one_dS", f(O.dS, 2)); Z.notes.put("labq_one_dP", f(O.dP, 2)); Z.notes.put("labq_one_nfit", String.valueOf(n));
        Z.notes.put("labq_one_a1", f(amp[0], 1)); Z.notes.put("labq_one_a2", f(amp[1], 1)); Z.notes.put("labq_one_n1", f(noise[0], 1)); Z.notes.put("labq_one_n2", f(noise[1], 1)); Z.notes.put("labq_one_slowr2", f(O.slow[0].r2, 3) + " " + f(O.slow[1].r2, 3));      // 0.127.0 (A624): was a second labq_one_r2, which overwrote the upper root
        Z.notes.put("labq_one_lad", f(O.ladMax, 2)); Z.notes.put("labq_one_span", f(O.ladSpan, 0)); Z.notes.put("labq_one_dev", f(O.dev[0], 2) + " " + f(O.dev[1], 2) + " " + f(O.dev[2], 2) + " " + f(O.dev[3], 2));
        StringBuilder gs = new StringBuilder(); for (double v : O.gainF) gs.append(gs.length() > 0 ? " " : "").append(f(v, 4)); Z.notes.put("labq_one_gains", gs.toString());
        Z.notes.put("labq_one_beats", O.clean == null ? "" : O.clean.beats + " " + O.clean.used + " " + (O.clean.done ? 1 : 0)); Z.notes.put("labq_one_slowfit", f(O.slowVsFit[0], 2) + " " + f(O.slowVsFit[1], 2));
        Z.notes.put("labq_one_cst", String.valueOf(O.cBase)); Z.notes.put("labq_one_vol", O.volLow ? "LOW" : "OK"); Z.notes.put("labq_one_st", O.stGain + " " + O.stCorner + " " + O.stLadder);
        gainNotes(Z.notes, O.G, O.C2, meter);
        Z.notes.put("labq_valid", String.valueOf((O.stCorner > 0 ? 1 : 0) + (O.stLadder > 0 ? 1 : 0) + (O.stGain > 0 ? 1 : 0))); Z.ok = true;
        return O;
    }
    private static double nz(double v) { return Double.isNaN(v) ? 0 : v; }

    static void gainNotes(Map<String, String> notes, Gain G, Corner2 C, double[] meter) {
        notes.put("labq_one_K", f(G.K, 5)); notes.put("labq_one_fapp", f(G.fc, 3)); notes.put("labq_one_Kref", f(G.KRef, 5)); notes.put("labq_one_Kr1", f(G.KRoot[0], 5)); notes.put("labq_one_Kr2", f(G.KRoot[1], 5));
        notes.put("labq_one_spread", f(G.spread, 2)); notes.put("labq_one_kn", String.valueOf(G.n)); notes.put("labq_one_kst", String.valueOf(G.state));
        notes.put("labq_one_sens", f(G.sensBlock[0], 2) + " " + f(G.sensBlock[1], 2) + " " + f(G.sensK[0], 2) + " " + f(G.sensK[1], 2));
        notes.put("labq_one_f2", f(C == null ? Double.NaN : C.fc, 4)); notes.put("labq_one_f2u", C == null || Double.isNaN(C.unc) ? "n/a" : Double.isInfinite(C.unc) ? "999" : f(C.unc, 1)); notes.put("labq_one_rho", f(C == null ? Double.NaN : C.rho, 4));
        notes.put("labq_one_meter", meter == null || meter.length < 4 ? "" : f(meter[0], 2) + " " + f(meter[1], 2) + " " + f(meter[2], 2) + " " + f(meter[3], 2));
    }

    static String gainLine(Gain G, double[] amp, double appUv) {
        if (G.n == 0) return (G.why.equals("no meter numbers typed") ? "NO METER NUMBERS: K is not worked out. The strap side is stored (" + f(amp[0], 0) + " and " + f(amp[1], 0) + " counts): type the four meter readings under \"Meter numbers\" and K follows without a new run." : "K is not worked out: " + G.why + ".") + " CORNER and LADDER do not need the meter.";
        StringBuilder b = new StringBuilder();
        b.append("K ").append(f(G.K, 5)).append(" \u00b5V per count, with the strap corner the app holds (").append(f(G.fc, 3)).append(" Hz)");
        if (appUv > 0) b.append(": ").append(sp(100 * (G.K / appUv - 1))).append(" against the app's ").append(f(appUv, 5));
        b.append(". ");
        if (G.n == 2) b.append("By block: ").append(f(G.k[0], 5)).append(" (0.10 Hz, swing ").append(f(G.pp[0], 1)).append(" mV) and ").append(f(G.k[1], 5)).append(" (0.05 Hz, swing ").append(f(G.pp[1], 1)).append(" mV); they differ by ").append(f(G.spread, 1)).append(" %").append(G.spread > K_SPREAD_MAX ? " (over " + f(K_SPREAD_MAX, 0) + " %: read the meter again, or the hand moved)" : "").append(". K is their mean weighted by swing squared. ");
        else b.append("One slow block only (").append(G.why.isEmpty() ? "the other is not usable" : G.why).append("). ");
        b.append("Meter reading error: 0.1 mV on the swing");
        for (int i = 0, c = 0; i < 2; i++) if (!Double.isNaN(G.sensBlock[i])) b.append(c++ > 0 ? ";" : "").append(" of block ").append(i + 1).append(" moves that block's K by \u00b1").append(f(G.sensBlock[i], 1)).append(" % and the K above by \u00b1").append(f(Math.abs(G.sensK[i]), 1)).append(" %");
        b.append(". ");
        if (G.meterLow) b.append("The swing in block 1 is under half of the ").append(f(METER_FULL_PP_MV, 0)).append(" mV that full volume gave: was the volume at MAXIMUM? ");
        if (Math.abs(100.0 * (G.fc / FC_REF - 1.0)) > APP_FC_TOL) b.append("With the phone-free reference corner ").append(f(FC_REF, 3)).append(" Hz K would be ").append(f(G.KRef, 5)).append(" (").append(sp(100 * (G.KRef / G.K - 1))).append(" against the K above). ");
        if (G.KRoot[0] > 0 || G.KRoot[1] > 0) b.append("Secondary, not offered for Apply: if the fitted root were the strap's pole (not expected), K would be ").append(f(G.KRoot[0], 5)).append(" (lower root) or ").append(f(G.KRoot[1], 5)).append(" (upper root).");
        return b.toString().trim();
    }

    // ------------------------------------------------------------------ the stored line (prefs labq_ONE) and the per-strap board
    static double num(Map<String, String> m, String k) { try { return Double.parseDouble(m.get(k).trim()); } catch (Throwable e) { return Double.NaN; } }
    static String join(Map<String, String> m) { StringBuilder sb = new StringBuilder(); for (Map.Entry<String, String> e : m.entrySet()) { if (sb.length() > 0) sb.append(';'); sb.append(e.getKey()).append('=').append(e.getValue().replace(';', ' ').replace('=', ' ')); } return sb.toString(); }
    private static double[] pair(Map<String, String> m, String a, String b) { return new double[] { num(m, a), num(m, b) }; }
    /** The four meter numbers a stored run was worked out with (NaN where none). */
    static double[] storedMeter(String stored) { double[] v = { Double.NaN, Double.NaN, Double.NaN, Double.NaN }; String t = LabQuick.decodeStore(stored).get("one_meter"); if (t == null) return v; String[] q = t.trim().split(" "); for (int i = 0; i < 4 && i < q.length; i++) try { v[i] = Double.parseDouble(q[i]); } catch (Throwable ignored) { } return v; }
    /** The corner from the meter as the stored line holds it (fc and uncertainty only), for the Apply button. */
    static Corner2 storedCorner2(String stored) { Map<String, String> m = LabQuick.decodeStore(stored); Corner2 C = new Corner2(); C.fc = num(m, "one_f2"); double u = num(m, "one_f2u"); C.unc = u >= 999 ? Double.POSITIVE_INFINITY : u; return C; }
    /**
     * New meter numbers (or a new app corner) on a stored run: K and the corner from the meter again from the stored strap amplitudes, no new reading.
     * fcApp = the strap corner the app holds NOW. Returns the new stored line (the old one when it holds no run).
     */
    static String remeter(String stored, double[] meter, double fcApp) {
        Map<String, String> m = new LinkedHashMap<>(LabQuick.decodeStore(stored)); if (m.isEmpty() || Double.isNaN(num(m, "one_a1")) && Double.isNaN(num(m, "one_a2"))) return stored;
        if (!(fcApp > 0)) fcApp = 0.40; double[] amp = pair(m, "one_a1", "one_a2");
        Gain G = gain(meter, amp, fcApp, pair(m, "one_r1", "one_r2")); Corner2 C = corner2(G.pp, amp, pair(m, "one_n1", "one_n2")); String flag = appCornerFlag(fcApp, num(m, "one_S"), num(m, "one_P"), C);
        Map<String, String> nn = new LinkedHashMap<>(); gainNotes(nn, G, C, meter); for (Map.Entry<String, String> e : nn.entrySet()) m.put(e.getKey().substring(5), e.getValue());
        String st = m.get("one_st"); String[] p = st == null ? new String[0] : st.split(" "); boolean cap = "LOW".equals(m.get("one_vol")) || !LabQuick.gatedOk(m);
        if (p.length == 3) { int g = cap || !flag.isEmpty() ? Math.min(1, G.state) : G.state, c = 0; try { c = Integer.parseInt(m.get("one_cst").trim()); } catch (Throwable ignored) { } if (cap || !flag.isEmpty()) c = Math.min(1, c); m.put("one_st", g + " " + c + " " + p[2]); }
        return join(m);
    }
    /** The gain line and the corner-from-the-meter sentences of a stored run (for the sheet, after the numbers were changed). */
    static String storedGainLine(String stored, double[] meter, double fcApp, double appUv) {
        Map<String, String> m = LabQuick.decodeStore(stored); if (!(fcApp > 0)) fcApp = 0.40; double[] amp = pair(m, "one_a1", "one_a2");
        Gain G = gain(meter, amp, fcApp, pair(m, "one_r1", "one_r2")); Corner2 C = corner2(G.pp, amp, pair(m, "one_n1", "one_n2")); String flag = appCornerFlag(fcApp, num(m, "one_S"), num(m, "one_P"), C), why = cornerApplyReason(C);
        return gainLine(G, amp, appUv) + "\n\n" + corner2Line(C) + (flag.isEmpty() ? "" : " " + flag) + (why.isEmpty() ? "" : "\n\n" + why);
    }
    /** One line of the board for a stored (or received) result; "" when there is none. */
    static String board(String stored, double appUv) {
        Map<String, String> m = LabQuick.decodeStore(stored); if (m.isEmpty() || m.get("one_st") == null) return "";
        String[] st = m.get("one_st").split(" "); int g = 0, c = 0, l = 0; try { g = Integer.parseInt(st[0]); c = Integer.parseInt(st[1]); l = Integer.parseInt(st[2]); } catch (Throwable ignored) { }
        double K = num(m, "one_K"), fa = num(m, "one_fapp"), S = num(m, "one_S"), P = num(m, "one_P"), f2 = num(m, "one_f2"), f2u = num(m, "one_f2u"), lad = num(m, "one_lad");
        return mark(g) + "gain " + (Double.isNaN(K) ? "no meter numbers" : f(K, 4) + " \u00b5V per count (strap corner " + f(fa, 2) + " Hz, the app's)" + (appUv > 0 ? ", " + sp(100 * (K / appUv - 1)) + " against " + f(appUv, 4) : ""))
            + "\n" + mark(c) + "corner " + (Double.isNaN(S) ? "no fit" : "S " + f(S, 3) + ", P " + f(P, 4) + " (" + sp(num(m, "one_dS")) + ", " + sp(num(m, "one_dP")) + " against the reference)") + (Double.isNaN(f2) ? "" : "; strap corner from the meter " + f(f2, 2) + " Hz \u00b1 " + (f2u >= 999 ? "more than 100" : f(f2u, 0)) + " %")
            + "\n" + mark(l) + "ladder " + (Double.isNaN(lad) ? "not measured" : f(lad, 1) + " % over " + m.get("one_span") + " dB")
            + ("LOW".equals(m.get("one_vol")) ? "\nvolume was low in this run" : "") + (LabQuick.gatedOk(m) ? "" : "\nno passed gate: not counted");
    }
}
