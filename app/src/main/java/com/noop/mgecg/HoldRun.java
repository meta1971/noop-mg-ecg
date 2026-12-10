package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2): (M1) NO VERDICT unless every typed read has its hold's sign (against Z0) and lies within 10 % of the median of
//   its level (10 or 15 mV), and the meter fit is 0.5 mV rms or less: the slip is named on the card (formWarnings() warns in the form before Analyse); (M2) the strap
//   pole band per copy (Pole): copy A strap A's measured 0.382-0.416 s, copies B and C their own cell step's ts +-2 % when one is in the notes, else a wide 0.30-0.52 s
//   and the result PROVISIONAL; (M3) the live lead-in lock puts each live sample back on the strap's clock (Live500's display delay subtracted) and takes the
//   half-height of the 10 Hz edge from 1 s lock-ins every 0.1 s; the late read of each +-15 mV hold moved from hold start + 6 s to + 5 s, so a cue up to 1 s late is
//   still 2 s inside its hold; (m4) every hold_* key is written on every score (a re-score clears a stale hold_why / hold_break); (m5) one missing record (up to
//   1.1 s) is bridged instead of breaking the rebuild for every later hold (K moves under 0.35 % on synthetic runs; the step test is not scored when the gap lies
//   between S1 and F2, where a line across a swing moved it by up to 1.5 %). Also: the fast group's M_F had the wrong sign (F2 - F1; F1 is the + hold), so the
//   card's "+-15 mV fast swing" strap counts and K were negative; display only (K uses the slow groups).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW. The HELD-LEVEL RUN of the Scale lab (owner's route: cable tip T on the clasp, sleeve S on the finger foil, the OLD phone plays
//   LabQ_HOLD.wav, the DC meter on 200 mV across T-S). Pure Java (no Android): the programme, the WAV samples, the cue, the live lead-in finder, the analysis and the
//   gain verdict, tested off the phone (HoldRunTest, synthetic pulls of the chain H = G P s^2 / ((1 + tau1 s)(1 + ts s))). Nothing here is applied to the app.
//
// THE FILE (file seconds; the lead = the voltage across T-S, design millivolts at the design full scale VFS_MV 514.4 mV, as LabG.wav of 5 Dec):
//    0-5 silence, 5-11 10 Hz lead-in at -54 dBFS (the analysis finds the start by it), 11-13 silence, then the PROGRAMME (raised-cosine transitions):
//    13-19 down to -10, 19-20 -10, 20-26 to +10, B1 +10 (26-34), B2 -10 (40-48), B3 +10 (54-62), B4 -10 (68-80, 12 s), 6 s transitions between them;
//    80-86 to +15, S1 +15 (86-94), 94-102 SLOW swing to -15 (8 s), S2 -15 (102-110); 110-114 FAST swing to +15 (4 s), F1 +15 (114-122), 122-126 FAST to -15, F2 -15 (126-134);
//    134-138 to +15, +15 for 1.33 s (its length makes the running integral end at zero), 139.3-145.3 back to 0, silence to 150.
//    The old phone's output high-pass (one pole, tau_d 0.338 s ASSUMED, as LabG) is pre-compensated: WAV = (lead + (1 / tau_d) x integral of lead) / VFS_MV, so the
//    lead holds flat levels and a DC meter can read them. The WAV peaks at 0.56 of full scale (capped at 0.6); the lead is at most 15 mV. Only for a phone whose output
//    blocks DC (the old phone: tau1 about 0.34 s).
//    Expected strap peaks (strap A, 16,288 counts per design mV as LabG run 1, no heartbeat): transitions before F2 at most 42,000 counts (56,000 at gain 160: under the
//    +3 % step at ~58,000 either way), fast swings 73,000 (98,000 at gain 160), above 58,000 for about 1.7 s each.
// READS (file time; the cue shows the read number, a countdown and the WAV time): 1 B1 0:30, 2 B2 0:44, 3 B3 0:58, 4 B4 1:12, 5-6 S1 1:28 1:31, 7-8 S2 1:44 1:47,
//    9-10 F1 1:56 1:59, 11-12 F2 2:08 2:11 (+-10 mV holds read 4 s in; the +-15 mV holds 2 s and 5 s in, so a read up to 1 s late stays 2 s inside its 8 s hold);
//    Z0 = meter with the old phone silent before Start, Z1 at 2:27 (2 s after the programme, silent). The score takes every read at its PLANNED file time, placed on
//    the record by the lead-in found in the record (never the time the cue showed).
//
// THE SCORE (record at 500 Hz; s0 = lead-in start found in the record; file time f sits at record second s0 + f - 5):
//  1 s0 = LabParts.onsetEdge (the half-height of the lead-in, 0.127.0). b = mean of the counts from file 12.0 s to 2 s after the programme (the lead starts and ends at 0).
//    x = rebuilt lead in counts, the strap pole undone: x[i] = (c[i] - b) + (1 / (ts 500)) sum_{j <= i} (c[j] - b) from file 12.0 s (the exact inverse of a one-pole
//    high-pass y[n] = a (y[n-1] + u[n] - u[n-1]), a = ts / (ts + 1/500)). A gap of 1-2 samples is filled by a straight line from its neighbours; ONE gap of 3 to 550
//    samples (a lost 1 s record) is bridged by a straight line between the medians of the 50 samples either side; any further gap over 2 samples, a rail sample
//    (|c| >= 126,900), fast recovery or lead off from 12.0 s on breaks the sum: every hold that ends after it is not used.
//  2 each hold: window [start + 1.0 s, end - 0.5 s]; 0.1 s block medians of x; level = their mean, slope = their least-squares line (counts per s). The level at a read =
//    the mean of the block medians within +-1 s of the read time (inside the window).
//  3 fit over the usable SLOW holds B1-B4, S1, S2: level_k = a + d (t_k - 68) / 60 + sign_k M_g (g = B, S; a group without both signs is left out); M_g = held lead in
//    counts, se from the residual (n - p degrees of freedom). The fast group: M_F = (level F1 - level F2 - d (t_F1 - t_F2) / 60) / 2 (across the second fast swing; a +3 %
//    step after the high-pass would shift every level after a fast swing, so the fast holds stay out of the fit).
//  4 meter: M_half_g = (mean read of the + holds - mean read of the - holds) / 2 (a hold's read = the mean of its reads; holds not usable are left out on both sides);
//    K_g = 1000 M_half_g / M_g (uV per count); K = 1000 (M_half_B + M_half_S) / (M_B + M_S) over the slow groups present.
//  5 K at each ts of the strap pole band (Pole): copy A strap A's measured band 0.382, 0.396, 0.400, 0.416 s (start-ups and level-step releases, decode log); copies B
//    and C their latest scored cell step's cellstep_ts x 0.98, 1, 1.02 (no rail rung), else 0.30, 0.40, 0.52 s and PROVISIONAL. u = sqrt(u_meter^2 + u_stat^2),
//    u_meter = 0.05 mV sqrt(groups) / sum M_half, u_stat = sqrt(sum se_g^2) / sum M_g; K range = [min K (1 - u), max K (1 + u)] over the band.
//  6 VERDICT: GAIN 120 when the K range lies inside 0.057-0.070 (then it also excludes 0.0477 +-10 %); GAIN 160 when it lies inside 0.0477 +-10 % (0.0429-0.0525, which
//    excludes 0.057-0.070); else NO VERDICT. Also NO VERDICT when the lead-in is not found, no slow group has a + and a - hold that is usable and read, K is not
//    finite, a typed read has not its hold's sign against Z0 (else Z1, else 0) or lies more than 10 % from the median of its level's reads, or the meter fit is not
//    0.5 mV rms or less (under 4 reads: not checkable). K moves with the assumed pole (K = ts / R), so the wide band of an unmeasured strap gives no verdict in practice:
//    the card then says which pole gain 120 and gain 160 would need; 'H2 > Save and score again' after the strap's cell step scores it with that pole.
//  7 STEP TEST: gain of a swing = (level after - level before - drift) / (meter after - meter before); the two fast swings (S2 to F1, F1 to F2) against the slow swing
//    (S1 to S2), all 30 mV: percent, with its error (0.05 mV x sqrt 2 per meter difference, the fit residual x sqrt 2 per level difference); meter-free: the level
//    differences alone. CREEP: per S and F hold, meter late - early and the rebuilt lead late - early (mV at K), sign-folded; the alternating mean of the hold slopes.
//    METER FIT: every read of a usable hold, m = b0 + k x + c (t - t_mid) / 60: rms (mV), K_fit = 1000 k, b0 against Z0 / Z1.
//  This run separates gain 120 from gain 160; it cannot pin K to 1 % because K moves with the strap pole (K = ts / R): the cell step does that.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class HoldRun {
    private HoldRun() {}

    static final String VERSION = "HoldRun 0.127.0 L2";
    static final char MODE = 'Y';
    static final String FILE = "LabQ_HOLD.wav", STORE = "labq_HOLD";
    static final int FS = 500, SR = SimDirect.SR;
    /** Design full scale (mV peak at the old phone's output) and the phone's output pole assumed by the pre-compensation (LabG.wav, 5 Dec). */
    static final double VFS_MV = 514.4, TAU_D = 0.338;
    static final double LEAD_AT = LabParts.LEAD_S, LEAD_LEN = 6.0, LEAD_DB = -54.0, P0 = 13.0, TAIL = 4.0, WAV_CAP = 0.6;
    /** The reading: PLAY on the old phone at PLAY_AT_S (the cue counts down to it); the reading stops EXTRA_S after the file. */
    static final double PLAY_AT_S = 10.0, EXTRA_S = 8.0;
    static final double TS_LO = 0.382, TS_H1 = 0.396, TS_MID = 0.400, TS_HI = 0.416;
    static final double[] TS_SET = { TS_LO, TS_H1, TS_MID, TS_HI };
    static final double WIDE_LO = 0.30, WIDE_HI = 0.52, CELL_BAND = 0.02;
    static final double K120 = CellStepFit.K120, K160 = CellStepFit.K160;
    static final double BAND120_LO = 0.057, BAND120_HI = 0.070, BAND160_LO = K160 * 0.9, BAND160_HI = K160 * 1.1;
    static final double STEP_COUNTS = 58000.0, RAIL = 126900.0, METER_HALF_DIGIT = 0.05, WIN_A = 1.0, WIN_B = 0.5, READ_HALF = 1.0;
    /** M1: a typed read more than READ_TOL from its level's median, or a meter fit over FIT_MAX mV rms, gives no verdict. */
    static final double READ_TOL = 0.10, FIT_MAX = 0.5;
    /** m5: the one gap bridged (a lost 1 s record), samples, and the samples either side whose medians it is bridged between. */
    static final int GAP_MAX = 550, GAP_SIDE = 50;
    static final double EARLY_S = 2.0, LATE_S = 5.0, MID_S = 4.0;
    static final double REB_FROM = 12.0;
    static final int GB = 0, GS = 1, GF = 2;
    /** Centre of the drift term (file s): the middle of the six slow holds B1 to S2. */
    static final double TM = 0.5 * (26.0 + 110.0);
    static final String[] GROUP = { "B", "S", "F" };
    static final String[] GROUP_WORD = { "+-10 mV (slow)", "+-15 mV slow swing", "+-15 mV fast swing" };

    // ------------------------------------------------------------------ the programme
    /** One part of the lead programme: kind 't' (raised-cosine transition from a to b) or 'h' (hold at a); group B / S / F for the read holds, -1 else. */
    static final class Seg {
        final String name; final char kind; final double a, b, start, len, i0; final int group;
        Seg(String n, char k, double a, double b, double s, double l, double i0, int g) { name = n; kind = k; this.a = a; this.b = b; start = s; len = l; this.i0 = i0; group = g; }
        double end() { return start + len; }
        int sign() { return a > 0 ? 1 : a < 0 ? -1 : 0; }
        /** lead (design mV) at u seconds into the part */
        double lead(double u) { return kind == 'h' ? a : a + (b - a) * 0.5 * (1 - Math.cos(Math.PI * u / len)); }
        /** integral of the lead (design mV s) from the part's start to u */
        double area(double u) { return kind == 'h' ? a * u : a * u + 0.5 * (b - a) * (u - len / Math.PI * Math.sin(Math.PI * u / len)); }
    }
    private static final List<Seg> PLAN = build();
    private static final List<Seg> HOLDS = new ArrayList<>();
    static { for (Seg s : PLAN) if (s.group >= 0) HOLDS.add(s); }
    static List<Seg> plan() { return PLAN; }
    static List<Seg> holds() { return HOLDS; }

    private static List<Seg> build() {
        // name, kind, from, to, length, group; the "post" hold's length is solved so that the integral of the lead ends at zero
        Object[][] d = {
            { "in", 't', 0.0, -10.0, 6.0, -1 }, { "pre", 'h', -10.0, -10.0, 1.0, -1 }, { "t1", 't', -10.0, 10.0, 6.0, -1 },
            { "B1", 'h', 10.0, 10.0, 8.0, GB }, { "t2", 't', 10.0, -10.0, 6.0, -1 }, { "B2", 'h', -10.0, -10.0, 8.0, GB }, { "t3", 't', -10.0, 10.0, 6.0, -1 },
            { "B3", 'h', 10.0, 10.0, 8.0, GB }, { "t4", 't', 10.0, -10.0, 6.0, -1 }, { "B4", 'h', -10.0, -10.0, 12.0, GB },
            { "t5", 't', -10.0, 15.0, 6.0, -1 }, { "S1", 'h', 15.0, 15.0, 8.0, GS }, { "slow", 't', 15.0, -15.0, 8.0, -1 }, { "S2", 'h', -15.0, -15.0, 8.0, GS },
            { "fast1", 't', -15.0, 15.0, 4.0, -1 }, { "F1", 'h', 15.0, 15.0, 8.0, GF }, { "fast2", 't', 15.0, -15.0, 4.0, -1 }, { "F2", 'h', -15.0, -15.0, 8.0, GF },
            { "t6", 't', -15.0, 15.0, 4.0, -1 }, { "post", 'h', 15.0, 15.0, Double.NaN, -1 }, { "out", 't', 15.0, 0.0, 6.0, -1 } };
        double other = 0, postLv = 0;
        for (Object[] r : d) { double a = (Double) r[2], b = (Double) r[3], l = (Double) r[4]; if (Double.isNaN(l)) { postLv = a; continue; } other += (Character) r[1] == 'h' ? a * l : 0.5 * (a + b) * l; }
        double post = -other / postLv;
        List<Seg> l = new ArrayList<>(); double t = P0, I = 0;
        for (Object[] r : d) {
            double len = Double.isNaN((Double) r[4]) ? post : (Double) r[4];
            Seg s = new Seg((String) r[0], (Character) r[1], (Double) r[2], (Double) r[3], t, len, I, (Integer) r[5]);
            l.add(s); I += s.area(len); t += len;
        }
        return l;
    }
    static double programmeEnd() { Seg z = PLAN.get(PLAN.size() - 1); return z.end(); }
    /** Length of the WAV file (s). */
    static double seconds() { return Math.ceil(programmeEnd() + TAIL); }
    /** Planned reading length (ms): PLAY at PLAY_AT_S, the file, EXTRA_S for a late press. */
    static long planMs() { return (long) Math.round((PLAY_AT_S + seconds() + EXTRA_S) * 1000.0); }

    /** The part at file time t (null outside the programme). */
    static Seg segAt(double t) { for (Seg s : PLAN) if (t >= s.start && t < s.end()) return s; return null; }
    /** Target lead (design mV) at file time t. */
    static double lead(double t) { Seg s = segAt(t); return s == null ? 0 : s.lead(t - s.start); }
    /** Integral of the target lead from the programme start to t (design mV s). */
    static double integral(double t) { if (t < P0) return 0; Seg s = segAt(t); if (s == null) return 0; return s.i0 + s.area(t - s.start); }
    /** The WAV value (full scale) at file time t: lead-in tone + the pre-compensated programme; capped at WAV_CAP. */
    static double value(double t) {
        double v = 0;
        if (t >= LEAD_AT && t < LEAD_AT + LEAD_LEN) { double u = t - LEAD_AT, e = LabParts.EDGE_S; double env = u < e ? 0.5 * (1 - Math.cos(Math.PI * u / e)) : LEAD_LEN - u < e ? 0.5 * (1 - Math.cos(Math.PI * (LEAD_LEN - u) / e)) : 1; v = Math.pow(10.0, LEAD_DB / 20.0) * env * Math.sin(2 * Math.PI * 10.0 * u); }
        else if (t >= P0) v = (lead(t) + integral(t) / TAU_D) / VFS_MV;
        return Math.max(-WAV_CAP, Math.min(WAV_CAP, v));
    }
    /** 16-bit little-endian PCM of n samples from sample index pos (48 kHz), with the triangular dither of the other lab files. */
    static void pcm(byte[] out, int n, long pos, java.util.Random rng) {
        for (int i = 0; i < n; i++) {
            double v = value((pos + i) / (double) SR) + (rng.nextDouble() - rng.nextDouble()) / 32768.0;
            int q = (int) Math.round(Math.max(-1.0, Math.min(1.0, v)) * 32767.0); out[2 * i] = (byte) q; out[2 * i + 1] = (byte) (q >> 8);
        }
    }
    static long samples() { return Math.round(seconds() * SR); }

    // ------------------------------------------------------------------ the strap pole band (M2)
    /** The strap pole band the K range is worked out over: ts values ascending, the index of the middle one, the card's words, PROVISIONAL when not measured. */
    static final class Pole {
        final double[] ts; final int mid; final String word; final boolean provisional;
        Pole(double[] ts, int mid, String word, boolean provisional) { this.ts = ts; this.mid = mid; this.word = word; this.provisional = provisional; }
        double lo() { return ts[0]; }
        double hi() { return ts[ts.length - 1]; }
        double at() { return ts[mid]; }
    }
    /** Copy A: strap A's pole, measured (decode log: start-ups 0.396-0.406 s, level-step releases 0.404 +- 0.022 s). */
    static Pole poleA() { return new Pole(TS_SET.clone(), 2, "strap A's own pole, measured: 0.382-0.416 s (start-ups and level-step releases)", false); }
    /** A copy whose strap has a scored cell step: its ts +-2 %. */
    static Pole poleCell(double ts, String when) {
        return new Pole(new double[] { ts * (1 - CELL_BAND), ts, ts * (1 + CELL_BAND) }, 1, String.format(Locale.UK, "this strap's own pole from its cell step%s: %.4f s +-2 %% (%.4f-%.4f s)", when == null || when.isEmpty() ? "" : " of " + when, ts, ts * (1 - CELL_BAND), ts * (1 + CELL_BAND)), false);
    }
    /** A copy whose strap's pole is not measured yet: the wide band, PROVISIONAL. */
    static Pole poleWide() { return new Pole(new double[] { WIDE_LO, TS_MID, WIDE_HI }, 1, "this strap's pole is not measured yet (no cell step in this copy): a wide band 0.30-0.52 s is assumed", true); }
    /**
     * The band for this copy's strap. copy "A": poleA(). Else the LATEST reading whose notes hold a scored cell step (cellstep_ts 0.2-0.8 s, cellstep_n 4 or more,
     * no cellstep_rung: a rail rung is evidence for the gain only): poleCell; none: poleWide. stamp formats a reading start (null: the unix seconds).
     */
    static Pole pole(String copy, Map<Long, Map<String, String>> all, java.util.function.LongFunction<String> stamp) {
        if (copy == null || copy.isEmpty() || "A".equals(copy)) return poleA();
        long best = Long.MIN_VALUE; double ts = Double.NaN;
        if (all != null) for (Map.Entry<Long, Map<String, String>> e : all.entrySet()) {
            Map<String, String> m = e.getValue(); if (m == null || m.containsKey("cellstep_rung")) continue;
            double t = num(m.get("cellstep_ts")); int n = (int) num(m.get("cellstep_n"));
            if (!(t >= 0.2 && t <= 0.8) || !(n >= 4)) continue;
            if (e.getKey() > best) { best = e.getKey(); ts = t; }
        }
        if (Double.isNaN(ts)) return poleWide();
        return poleCell(ts, stamp == null ? "reading " + best : stamp.apply(best));
    }
    private static double num(String s) { if (s == null) return Double.NaN; try { return Double.parseDouble(s.trim()); } catch (Throwable e) { return Double.NaN; } }

    // ------------------------------------------------------------------ reads and the cue
    /** The twelve reads: hold index (0-7 in holds()), file time (s), plus Z1 at READ_Z1. Meter array: [0] Z0, [1..12] the reads, [13] Z1. */
    static final int[] READ_HOLD = { 0, 1, 2, 3, 4, 4, 5, 5, 6, 6, 7, 7 };
    static final double[] READ_T = new double[12];
    static { for (int r = 0; r < 12; r++) { Seg h = HOLDS.get(READ_HOLD[r]); boolean pair = h.group != GB; boolean late = pair && r > 0 && READ_HOLD[r - 1] == READ_HOLD[r]; READ_T[r] = h.start + (pair ? (late ? LATE_S : EARLY_S) : MID_S); } }
    static final double READ_Z1 = programmeEnd() + 2.0;
    static final int N_METER = 14;
    static String mmss(double s) { int v = (int) Math.round(s); return (v / 60) + ":" + String.format(Locale.UK, "%02d", v % 60); }
    /** "B1 -10 mV" for read r (0-11). */
    static String readWhat(int r) { Seg h = HOLDS.get(READ_HOLD[r]); return h.name + " " + (h.a > 0 ? "+" : "") + (int) h.a + " mV" + (h.group == GB ? "" : READ_HOLD[r] == (r > 0 ? READ_HOLD[r - 1] : -1) ? ", late" : ", early"); }
    /** The label of meter field i (0 Z0, 1-12 reads, 13 Z1) for the form and the run sheet. */
    static String meterLabel(int i) { return i == 0 ? "Z0  old phone silent, before Start" : i == 13 ? "Z1  at WAV " + mmss(READ_Z1) + " (silent tail)" : "Read " + i + "  " + readWhat(i - 1) + "  (WAV " + mmss(READ_T[i - 1]) + ")"; }

    // ------------------------------------------------------------------ the meter numbers as typed (M1)
    /** The meter's zero for the sign test: Z0, else Z1, else 0. */
    static double zero(double[] m) { return m != null && m.length > 0 && fin(m[0]) ? m[0] : m != null && m.length > 13 && fin(m[13]) ? m[13] : 0.0; }
    /**
     * Every slip in the typed numbers, one line each (empty: none): a read under a tenth of its level (volts typed instead of mV?), a read without its hold's sign
     * against the zero, a read more than 10 % from the median of its level's reads (10 or 15 mV), Z0 / Z1 over 2 mV. The form shows them before Analyse; the score
     * gives no verdict on any of the first three (zeroWarnings excluded).
     */
    static List<String> formWarnings(double[] m) {
        List<String> w = new ArrayList<>(); if (m == null) return w; double z = zero(m);
        double[][] lv = new double[2][12]; int[] nl = new int[2];
        for (int r = 0; r < 12 && r + 1 < m.length; r++) { if (!fin(m[r + 1])) continue; int L = level(r); lv[L][nl[L]++] = Math.abs(m[r + 1] - z); }
        double[] med = { med(lv[0], nl[0]), med(lv[1], nl[1]) };
        for (int r = 0; r < 12 && r + 1 < m.length; r++) {
            double v = m[r + 1]; if (!fin(v)) continue; Seg h = HOLDS.get(READ_HOLD[r]); double d = v - z, lev = Math.abs(h.a); String who = "Read " + (r + 1) + " (" + readWhat(r) + ")";
            if (Math.abs(v) < 0.1 * lev) w.add(String.format(Locale.UK, "%s is %s mV: under a tenth of %.0f mV. Volts typed instead of millivolts? Type the meter's mV.", who, f(v, 3), lev));
            else if (d == 0 || (d > 0 ? 1 : -1) != h.sign()) w.add(String.format(Locale.UK, "%s is %s mV: the wrong sign (a %s hold reads %s Z0 %s).", who, sp(v, 2), h.sign() > 0 ? "+" : "-", h.sign() > 0 ? "above" : "below", f(z, 2)));
            else { double mm = med[level(r)]; if (fin(mm) && mm > 0 && Math.abs(Math.abs(d) / mm - 1) > READ_TOL) w.add(String.format(Locale.UK, "%s is %s mV: %.0f %% from the median of the +-%.0f mV reads (%s mV from the zero). A slip?", who, sp(v, 2), 100 * Math.abs(Math.abs(d) / mm - 1), lev, f(mm, 2))); }
        }
        return w;
    }
    /** Z0 / Z1 far from zero (form only; not a verdict rule). */
    static List<String> zeroWarnings(double[] m) {
        List<String> w = new ArrayList<>(); if (m == null) return w;
        if (m.length > 0 && fin(m[0]) && Math.abs(m[0]) > 2) w.add("Z0 is " + f(m[0], 2) + " mV: with the old phone silent the meter should show about 0.");
        if (m.length > 13 && fin(m[13]) && Math.abs(m[13]) > 2) w.add("Z1 is " + f(m[13], 2) + " mV: with the old phone silent the meter should show about 0.");
        return w;
    }
    private static int level(int r) { return Math.abs(HOLDS.get(READ_HOLD[r]).a) > 12 ? 1 : 0; }
    private static double med(double[] a, int n) { if (n <= 0) return Double.NaN; double[] s = Arrays.copyOf(a, n); Arrays.sort(s); return n % 2 == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]); }

    /**
     * The cue: {big line, small line}. el = seconds since the reading started; zero = reading second at which the file's 0:00 plays (NaN: not known yet, the planned
     * PLAY time is used); locked = the lead-in was heard live.
     */
    static String[] cue(double el, double zero, boolean locked) {
        if (el < PLAY_AT_S - 5) return new String[] { "Get ready", "Old phone: LabQ_HOLD.wav at 0:00, paused, volume MAX. Press PLAY when this says PLAY." };
        if (el < PLAY_AT_S) return new String[] { "PLAY in " + (int) Math.ceil(PLAY_AT_S - el), "Finger on the old phone's PLAY. Then hands off, keep still." };
        double z = Double.isNaN(zero) ? PLAY_AT_S : zero, f = el - z;
        String src = locked ? "times locked to the lead-in" : "times from the planned PLAY: check the old phone's player clock";
        if (f < 2.0 && !locked) return new String[] { "PRESS PLAY NOW", "Then hands off, keep still. The first read is at WAV " + mmss(READ_T[0]) + "." };
        for (int r = 0; r < 12; r++) {
            double d = READ_T[r] - f;
            if (d > -1.5 && d <= 0.5) return new String[] { "READ " + (r + 1) + " NOW", readWhat(r) + "  ·  WAV " + mmss(READ_T[r]) + "  ·  " + src };
            if (d > 0.5 && d <= 6.0) return new String[] { "READ " + (r + 1) + " in " + (int) Math.ceil(d - 0.5) + " s", readWhat(r) + "  ·  WAV " + mmss(READ_T[r]) + "  ·  write each number down" };
        }
        double dz = READ_Z1 - f;
        if (dz > -1.5 && dz <= 0.5) return new String[] { "Z1 NOW", "Meter with the old phone silent  ·  WAV " + mmss(READ_Z1) };
        if (dz > 0.5 && dz <= 6.0) return new String[] { "Z1 in " + (int) Math.ceil(dz - 0.5) + " s", "The file is ending: read the meter once more when it says NOW" };
        int next = -1; for (int r = 0; r < 12; r++) if (READ_T[r] - f > 6.0) { next = r; break; }
        if (f < 0) return new String[] { "Keep still", "The lead-in plays first  ·  " + src };
        if (next >= 0) return new String[] { "Keep still", "WAV " + mmss(Math.max(0, f)) + "  ·  next: read " + (next + 1) + " at " + mmss(READ_T[next]) + "  ·  " + src };
        if (f < READ_Z1) return new String[] { "Keep still", "WAV " + mmss(Math.max(0, f)) + "  ·  Z1 at " + mmss(READ_Z1) };
        return new String[] { "Done", "Stopping by itself. The meter numbers are asked for next." };
    }

    /** 10 Hz amplitude (lock-in over the given samples at 500 Hz, mean removed), in the samples' unit. */
    static double amp10(float[] v, int n) {
        if (n < 100) return Double.NaN; double m = 0; for (int i = 0; i < n; i++) m += v[i]; m /= n; double si = 0, sq = 0;
        for (int i = 0; i < n; i++) { double ph = 2 * Math.PI * 10.0 * i / FS; si += (v[i] - m) * Math.cos(ph); sq += (v[i] - m) * Math.sin(ph); }
        return 2.0 * Math.hypot(si / n, sq / n);
    }

    /**
     * The lead-in heard live (M3). Each fed live sample is put back on the reading's clock AT THE STRAP: el - (now - its display time) / 1000 - delayS, delayS =
     * Live500.delaySeconds() (the record's 1.01 s, the delivery offset and the display buffer). On that clock, as LabParts.onsetEdge: 1 s lock-ins at 10 Hz every 0.1 s
     * (a window counts when 90 % of its samples are there); the tone = the first window at or over max(400 uV, 4 x the median of the windows centred 2 s to 9 s) with
     * 9 of the next 10 over it; its start = the half-height crossing of the rising edge (half the median of the windows 0.5-1.5 s later), searched back at most 0.8 s and
     * interpolated. The file's 0:00 = that start - 5 s, kept when it lies 6-35 s into the reading. The score never uses this: it finds the lead-in in the record.
     */
    static final class LiveOnset {
        static final double MIN_UV = 400, TIMES = 4, SPAN_S = 50.0, STEP_S = 0.1, FULL = 0.9;
        private static final int N = (int) (SPAN_S * FS);
        private static final double[] COS = new double[50], SIN = new double[50];
        static { for (int i = 0; i < 50; i++) { COS[i] = Math.cos(2 * Math.PI * i / 50.0); SIN[i] = Math.sin(2 * Math.PI * i / 50.0); } }
        private final float[] g = new float[N]; private final boolean[] h = new boolean[N];
        private double zero = Double.NaN, onset = Double.NaN, delay = Double.NaN, last = Double.NEGATIVE_INFINITY; private int from; private boolean gaveUp;
        /** el = reading seconds now (nowMs on the phone's clock); v, dueMs = Live500.snapshot of the last 1.5 s (display time, ms); delayS = Live500.delaySeconds(). */
        void feed(double el, float[] v, double[] dueMs, int n, double nowMs, double delayS) {
            if (!Double.isNaN(zero) || gaveUp || v == null || dueMs == null) return;
            double d = fin(delayS) && delayS > 0 ? delayS : 0.0; delay = d;
            for (int k = 0; k < n; k++) { double t = el - (nowMs - dueMs[k]) / 1000.0 - d; int i = (int) Math.round(t * FS); if (i >= 0 && i < N && !Float.isNaN(v[k])) { g[i] = v[k]; h[i] = true; last = Math.max(last, t); } }
            search();
            if (Double.isNaN(zero) && el > SPAN_S - 1.0) gaveUp = true;
        }
        /** The 10 Hz amplitude of the 1 s window centred at c (strap clock, reading s); NaN when under 90 % of its samples are there. */
        double amp(double c) {
            int a = (int) Math.round((c - 0.5) * FS), b = a + FS; if (a < 0 || b > N) return Double.NaN;
            int m = 0; double s = 0; for (int i = a; i < b; i++) if (h[i]) { m++; s += g[i]; } if (m < FULL * FS) return Double.NaN;
            double mu = s / m, si = 0, sq = 0; for (int i = a; i < b; i++) if (h[i]) { double x = g[i] - mu; si += x * COS[i % 50]; sq += x * SIN[i % 50]; }
            return 2.0 * Math.hypot(si / m, sq / m);
        }
        private void search() {
            int nq = (int) Math.round((SPAN_S - 1.5) / STEP_S); double[] A = new double[nq]; for (int q = 0; q < nq; q++) A[q] = amp(1.0 + STEP_S * q);
            double[] bl = new double[nq]; int nb = 0; for (int q = 0; q < nq; q++) { double c = 1.0 + STEP_S * q; if (c >= 2.0 - 1e-9 && c <= PLAY_AT_S - 1.0 + 1e-9 && fin(A[q])) bl[nb++] = A[q]; }
            double base = nb > 0 ? med(bl, nb) : 0.0, lim = Math.max(MIN_UV, TIMES * base);
            int q0 = Math.max(from, (int) Math.round((PLAY_AT_S - 1.0 - 1.0) / STEP_S) + 1);
            for (int q = q0; q + 15 < nq; q++) {
                if (!(A[q] >= lim)) continue;
                if (1.0 + STEP_S * (q + 15) + 0.5 > last) return;      // the plateau's windows are not all in yet: wait for the next feed
                int ok = 0; for (int k = 1; k <= 10; k++) if (A[q + k] >= lim) ok++;
                if (ok < 9) continue;
                double[] pl = new double[11]; int np = 0; for (int k = 5; k <= 15; k++) if (fin(A[q + k])) pl[np++] = A[q + k];
                if (np < 6) continue;
                double half = 0.5 * med(pl, np);
                int j = q; while (j < nq - 1 && fin(A[j]) && A[j] < half) j++;
                int lim2 = Math.max(1, q - 8); while (j > lim2 && fin(A[j - 1]) && A[j - 1] >= half) j--;
                double t = 1.0 + STEP_S * j;
                if (j > 0 && fin(A[j - 1]) && A[j] > A[j - 1] && A[j - 1] < half) t -= STEP_S * (A[j] - half) / (A[j] - A[j - 1]);
                double z = t - LEAD_AT;
                if (z >= PLAY_AT_S - 4 && z <= PLAY_AT_S + 25) { onset = t; zero = z; return; }
                from = q + 11;
            }
        }
        double zero() { return zero; }
        double onset() { return onset; }
        double delayUsed() { return delay; }
        boolean locked() { return !Double.isNaN(zero); }
    }

    // ------------------------------------------------------------------ the record
    /** Counts at 500 Hz from the record's start, which samples are there, and which are bad (lead off, fast recovery or rail). */
    static final class Data { double[] c; boolean[] have, bad; }
    static Data fromRec(LabQuick.Rec R) {
        if (R == null) return null; Data D = new Data(); int n = R.c.length; D.c = R.c; D.have = R.have; D.bad = new boolean[n];
        for (int i = 0; i < n; i++) D.bad[i] = R.have[i] && (!R.contact(i) || R.fr(i) || Math.abs(R.c[i]) >= RAIL);
        return D;
    }
    static Data fromPull(CellStepFit.Pull P) {
        if (P == null) return null; Data D = new Data(); int n = P.n; D.c = new double[n]; D.have = new boolean[n]; D.bad = new boolean[n];
        for (int i = 0; i < n; i++) { boolean h = !Double.isNaN(P.y[i]); D.have[i] = h; D.c[i] = h ? P.y[i] : 0; D.bad[i] = h && (P.lo[i] || P.fr[i] || P.rail[i] || Math.abs(P.y[i]) >= RAIL); }
        return D;
    }

    // ------------------------------------------------------------------ the analysis
    static final class At {
        double ts; final double[] lvl = new double[8], slope = new double[8], xRead = new double[12], M = new double[3], se = new double[3];
        double a = Double.NaN, d = Double.NaN, resRms = Double.NaN; int dof;
        At() { Arrays.fill(lvl, Double.NaN); Arrays.fill(slope, Double.NaN); Arrays.fill(xRead, Double.NaN); Arrays.fill(M, Double.NaN); Arrays.fill(se, Double.NaN); }
    }
    static final class Out {
        double s0 = Double.NaN, base = Double.NaN, breakAt = Double.NaN, gapAt = Double.NaN, gapS = Double.NaN; String breakWhy = ""; final boolean[] usable = new boolean[8]; final String[] holdWhy = new String[8];
        Pole pole = poleA(); At[] at = new At[TS_SET.length]; At mid;
        final double[] Mh = { Double.NaN, Double.NaN, Double.NaN }, Kg = { Double.NaN, Double.NaN, Double.NaN }; double[] Kts = new double[TS_SET.length]; final double[] meter = new double[N_METER];
        double K = Double.NaN, Klo = Double.NaN, Khi = Double.NaN, uMeter = Double.NaN, uStat = Double.NaN, K396 = Double.NaN;
        double step = Double.NaN, stepSe = Double.NaN, stepDesign = Double.NaN;
        double creepMeter = Double.NaN, creepLead = Double.NaN, creepAltPct = Double.NaN; int creepN;
        double fitRms = Double.NaN, fitK = Double.NaN, fitB0 = Double.NaN; int fitN;
        final double[] fastPeak = { Double.NaN, Double.NaN }, fastAbove = { Double.NaN, Double.NaN }; double slowPeak = Double.NaN;
        String verdict = "NO VERDICT", why = "", slip = "", stepWhy = ""; boolean found; int nUsable;
        final List<String> card = new ArrayList<>(); final Map<String, String> notes = new LinkedHashMap<>();
        boolean provisional() { return pole != null && pole.provisional; }
    }

    /** Record second of file time f. */
    private static double rs(double s0, double f) { return s0 + f - LEAD_AT; }
    private static int ri(double s0, double f) { return (int) Math.round(rs(s0, f) * FS); }

    /** meter: 14 numbers in mV (NaN = not typed): [0] Z0, [1..12] reads, [13] Z1. Copy A's pole band. */
    static Out analyse(Data D, double[] meter) { return analyse(D, meter, Double.NaN, poleA()); }
    static Out analyse(Data D, double[] meter, double s0Given) { return analyse(D, meter, s0Given, poleA()); }

    /** s0Given: the lead-in start (record s) when already known (NaN: found here by LabParts.onsetEdge); pole = this copy's strap pole band (null: copy A's). */
    static Out analyse(Data D, double[] meter, double s0Given, Pole pole) {
        Out O = new Out(); O.pole = pole == null ? poleA() : pole; O.at = new At[O.pole.ts.length]; O.Kts = new double[O.pole.ts.length]; Arrays.fill(O.Kts, Double.NaN); Arrays.fill(O.meter, Double.NaN);
        if (meter != null) for (int i = 0; i < Math.min(N_METER, meter.length); i++) O.meter[i] = meter[i];
        O.notes.put("hold_method", VERSION);
        if (D == null || D.c.length < 60 * FS) { O.why = "the record is shorter than 60 s"; finish(O); return O; }
        double[] cz = D.c.clone(); for (int i = 0; i < cz.length; i++) if (!D.have[i]) cz[i] = 0;
        O.s0 = Double.isNaN(s0Given) ? LabParts.onsetEdge(cz) : s0Given;
        if (Double.isNaN(O.s0)) { O.why = "no 10 Hz lead-in was found (volume at maximum, cable on the strap, PLAY pressed?)"; finish(O); return O; }
        O.found = true;
        int n = D.c.length, ia = ri(O.s0, REB_FROM), ie = Math.min(n, ri(O.s0, programmeEnd()) + 1);
        if (ia < 0 || ri(O.s0, HOLDS.get(3).end()) > n) { O.why = "the record ends before the +-10 mV holds are over (PLAY late, or the reading stopped early)"; finish(O); return O; }
        // zero line: the mean of the counts from file 12.0 s to 2 s after the programme (the lead starts and ends at 0, so the strap's high-passed output averages to its offset)
        int bb = Math.min(n, ri(O.s0, programmeEnd() + 2.0)); double bs = 0; int nb = 0;
        for (int i = ia; i < bb; i++) if (D.have[i] && !D.bad[i]) { bs += D.c[i]; nb++; }
        O.base = nb > 50 ? bs / nb : 0.0;
        // filled copy, and the first break (a second gap over 2 samples or one over GAP_MAX, rail, fast recovery, lead off); ONE gap of 3..GAP_MAX samples is bridged
        double[] y = new double[ie - ia]; int brk = -1, bridged = 0; double[] w = new double[GAP_SIDE];
        for (int i = ia; i < ie; i++) {
            if (D.have[i]) { y[i - ia] = D.c[i] - O.base; if (D.bad[i] && brk < 0) { brk = i; O.breakWhy = Math.abs(D.c[i]) >= RAIL ? "the strap hit its limit" : "contact or fast recovery flag"; } continue; }
            int j = i; while (j < ie && !D.have[j]) j++;
            int L = j - i; boolean done = false;
            if (L > 2 && L <= GAP_MAX && bridged == 0 && brk < 0 && i - GAP_SIDE >= ia && j + GAP_SIDE <= ie) {
                int m = 0; for (int k = j; k < j + GAP_SIDE; k++) if (D.have[k] && !D.bad[k]) w[m++] = D.c[k] - O.base;
                if (m >= GAP_SIDE * 4 / 5) {
                    double vr = med(w, m), vl = med(Arrays.copyOfRange(y, i - ia - GAP_SIDE, i - ia), GAP_SIDE), cl = i - 0.5 * (GAP_SIDE + 1), cr = j + 0.5 * (GAP_SIDE - 1);
                    for (int k = i; k < j; k++) y[k - ia] = vl + (vr - vl) * (k - cl) / (cr - cl);
                    bridged++; O.gapAt = i / (double) FS - O.s0 + LEAD_AT; O.gapS = L / (double) FS; done = true;
                }
            }
            if (!done) {
                if (L > 2 && brk < 0) { brk = i; O.breakWhy = "samples missing"; }
                double l = i > ia ? y[i - ia - 1] : 0, r = j < ie && D.have[j] ? D.c[j] - O.base : l;
                for (int k = i; k < j; k++) y[k - ia] = l + (r - l) * (k - i + 1) / (double) (j - i + 1);
            }
            i = j - 1;
        }
        if (brk >= 0) O.breakAt = brk / (double) FS - O.s0 + LEAD_AT;
        for (int k = 0; k < 8; k++) {
            Seg h = HOLDS.get(k); int he = ri(O.s0, h.end());
            if (he > n) O.holdWhy[k] = "the record ended";
            else if (brk >= 0 && brk < he) O.holdWhy[k] = O.breakWhy + " at WAV " + mmss(O.breakAt);
            else O.holdWhy[k] = "";
            O.usable[k] = O.holdWhy[k].isEmpty(); if (O.usable[k]) O.nUsable++;
        }
        for (int q = 0; q < O.pole.ts.length; q++) O.at[q] = scoreAt(y, ia, O, O.pole.ts[q]);
        O.mid = O.at[O.pole.mid];
        // the meter
        double[] holdRead = new double[8]; Arrays.fill(holdRead, Double.NaN);
        for (int k = 0; k < 8; k++) { double s = 0; int c = 0; for (int r = 0; r < 12; r++) if (READ_HOLD[r] == k && !Double.isNaN(O.meter[r + 1])) { s += O.meter[r + 1]; c++; } if (c > 0) holdRead[k] = s / c; }
        for (int g = 0; g < 3; g++) {
            double sp = 0, sm = 0; int np = 0, nm = 0;
            for (int k = 0; k < 8; k++) { Seg h = HOLDS.get(k); if (h.group != g || !O.usable[k] || Double.isNaN(holdRead[k])) continue; if (h.a > 0) { sp += holdRead[k]; np++; } else { sm += holdRead[k]; nm++; } }
            if (np > 0 && nm > 0) O.Mh[g] = 0.5 * (sp / np - sm / nm);
        }
        // K over the pole band
        for (int q = 0; q < O.pole.ts.length; q++) O.Kts[q] = kSlow(O.Mh, O.at[q].M);
        for (int g = 0; g < 3; g++) O.Kg[g] = 1000.0 * O.Mh[g] / O.mid.M[g];
        O.K = O.Kts[O.pole.mid]; for (int q = 0; q < O.pole.ts.length; q++) if (Math.abs(O.pole.ts[q] - TS_H1) < 1e-12) O.K396 = O.Kts[q];
        double sMh = 0, sMc = 0, sSe = 0; int ng = 0;
        for (int g = 0; g < 2; g++) if (fin(O.Mh[g]) && fin(O.mid.M[g])) { sMh += O.Mh[g]; sMc += O.mid.M[g]; sSe += fin(O.mid.se[g]) ? O.mid.se[g] * O.mid.se[g] : 0; ng++; }
        if (ng > 0) { O.uMeter = METER_HALF_DIGIT * Math.sqrt(ng) / sMh; O.uStat = Math.sqrt(sSe) / sMc; double u = Math.hypot(O.uMeter, O.uStat); double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE; for (double k : O.Kts) if (fin(k)) { lo = Math.min(lo, k * (1 - u)); hi = Math.max(hi, k * (1 + u)); } if (lo <= hi) { O.Klo = lo; O.Khi = hi; } }
        // meter fit (before the verdict: it is one of its checks)
        List<double[]> pts = new ArrayList<>(); double tm = 0.5 * (READ_T[0] + READ_T[11]);
        for (int r = 0; r < 12; r++) if (O.usable[READ_HOLD[r]] && fin(O.meter[r + 1]) && fin(O.mid.xRead[r])) pts.add(new double[] { 1, O.mid.xRead[r], (READ_T[r] - tm) / 60.0, O.meter[r + 1] });
        if (pts.size() >= 4) {
            double[][] X = new double[pts.size()][3]; double[] Y = new double[pts.size()]; for (int i = 0; i < X.length; i++) { System.arraycopy(pts.get(i), 0, X[i], 0, 3); Y[i] = pts.get(i)[3]; }
            double[][] inv = new double[3][3]; double[] bt = lsq(X, Y, inv);
            if (bt != null) { double ss = 0; for (int i = 0; i < Y.length; i++) { double r = Y[i] - (bt[0] + bt[1] * X[i][1] + bt[2] * X[i][2]); ss += r * r; } O.fitRms = Math.sqrt(ss / Y.length); O.fitK = 1000.0 * bt[1]; O.fitB0 = bt[0]; O.fitN = Y.length; }
        }
        // the verdict
        List<String> slips = formWarnings(O.meter); O.slip = slips.isEmpty() ? "" : slips.get(0) + (slips.size() > 1 ? " (and " + (slips.size() - 1) + " more)" : "");
        if (!fin(O.K) || !fin(O.Klo)) O.why = ng == 0 ? "no slow group (+-10 or slow +-15 mV) has a + and a - hold that is usable and read" : "K is not worked out";
        else if (!O.slip.isEmpty()) O.why = "a typed meter number looks wrong: " + O.slip + " Fix it under H2 > Type > Save and score again";
        else if (!fin(O.fitRms)) O.why = "under 4 reads of usable holds are typed: the meter fit cannot check them";
        else if (O.fitRms > FIT_MAX) O.why = String.format(Locale.UK, "the meter fit is %.2f mV rms, over %.1f mV: a read typed or taken wrong (check them under H2)", O.fitRms, FIT_MAX);
        else if (band(O.Klo, O.Khi) != null) O.verdict = band(O.Klo, O.Khi);
        else O.why = String.format(Locale.UK, "the K range %.4f-%.4f lies in neither band (gain 120: 0.057-0.070; gain 160: %.4f-%.4f)", O.Klo, O.Khi, BAND160_LO, BAND160_HI);
        // step test: the gain of each swing between the +-15 mV holds, level difference less the fitted drift over meter difference (counts per mV): the slow swing S1 to S2
        // against the two fast swings S2 to F1 and F1 to F2; percent; meter-free: the level differences alone (all three are 30 mV by design)
        {
            At A = O.mid; double d = fin(A.d) ? A.d : 0; int[][] sw = { { 4, 5 }, { 5, 6 }, { 6, 7 } }; double[] dx = new double[3], dm = new double[3];
            for (int j = 0; j < 3; j++) { int h0 = sw[j][0], h1 = sw[j][1]; dx[j] = O.usable[h1] ? A.lvl[h1] - A.lvl[h0] - d * (mid(h1) - mid(h0)) / 60.0 : Double.NaN; dm[j] = holdRead[h1] - holdRead[h0]; }
            if (fin(O.gapAt) && O.gapAt + O.gapS > HOLDS.get(4).start && O.gapAt < HOLDS.get(7).end()) O.stepWhy = "not scored: the bridged gap lies between S1 and F2 (a line across a swing can fake a step)";
            else if (fin(dx[0]) && fin(dx[1]) && fin(dx[2])) {
                O.stepDesign = 100.0 * (0.5 * (Math.abs(dx[1]) + Math.abs(dx[2])) / Math.abs(dx[0]) - 1.0);
                if (fin(dm[0]) && fin(dm[1]) && fin(dm[2]) && Math.abs(dm[0]) > 1 && Math.abs(dm[1]) > 1 && Math.abs(dm[2]) > 1) {
                    double gs = dx[0] / dm[0], gf = 0.5 * (dx[1] / dm[1] + dx[2] / dm[2]); O.step = 100.0 * (gf / gs - 1.0);
                    double mdig = METER_HALF_DIGIT * Math.sqrt(2), lv = fin(A.resRms) ? A.resRms * Math.sqrt(2) : 0;
                    double e = sq(mdig / dm[0]) + sq(lv / dx[0]) + 0.25 * (sq(mdig / dm[1]) + sq(lv / dx[1]) + sq(mdig / dm[2]) + sq(lv / dx[2]));
                    O.stepSe = 100.0 * Math.sqrt(e);
                }
            }
        }
        // creep
        double cm = 0, cl = 0, alt = 0, mm = 0; int nc = 0, na = 0;
        for (int k = 0; k < 8; k++) {
            if (!O.usable[k]) continue; Seg h = HOLDS.get(k); int sg = h.sign();
            if (fin(O.mid.slope[k])) { alt += sg * O.mid.slope[k]; na++; }
            if (h.group == GB) continue;
            int r0 = -1; for (int r = 0; r < 12; r++) if (READ_HOLD[r] == k) { r0 = r; break; }
            if (r0 < 0) continue; double e1 = O.meter[r0 + 1], e2 = O.meter[r0 + 2], x1 = O.mid.xRead[r0], x2 = O.mid.xRead[r0 + 1];
            if (!fin(e1) || !fin(e2) || !fin(x1) || !fin(x2) || !fin(O.K)) continue;
            cm += sg * (e2 - e1); cl += sg * (x2 - x1) * O.K / 1000.0; nc++;
        }
        for (int g = 0; g < 3; g++) if (fin(O.mid.M[g])) mm = Math.max(mm, O.mid.M[g]);
        if (nc > 0) { O.creepMeter = cm / nc; O.creepLead = cl / nc; } O.creepN = nc;
        if (na > 0 && mm > 0) O.creepAltPct = 100.0 * 4.0 * (alt / na) / mm;
        // peaks
        for (Seg s : PLAN) {
            if (s.kind != 't') continue; int a = Math.max(0, ri(O.s0, s.start - 0.2)), b = Math.min(n, ri(O.s0, s.end() + 1.5)); if (a >= b) continue;
            double pk = 0; int above = 0; for (int i = a; i < b; i++) if (D.have[i]) { double v = Math.abs(D.c[i] - O.base); pk = Math.max(pk, v); if (v > STEP_COUNTS) above++; }
            if (s.name.startsWith("fast")) { int j = s.name.equals("fast1") ? 0 : 1; O.fastPeak[j] = pk; O.fastAbove[j] = above / (double) FS; }
            else if (!s.name.equals("in") && !s.name.equals("out") && !s.name.equals("t6")) O.slowPeak = fin(O.slowPeak) ? Math.max(O.slowPeak, pk) : pk;
        }
        finish(O);
        return O;
    }

    /** The band rule (step 6): "GAIN 120" when [lo, hi] lies inside 0.057-0.070, "GAIN 160" when inside 0.0477 +-10 %, else null. */
    static String band(double lo, double hi) {
        if (!fin(lo) || !fin(hi) || lo > hi) return null;
        if (lo >= BAND120_LO && hi <= BAND120_HI) return "GAIN 120";
        if (lo >= BAND160_LO && hi <= BAND160_HI) return "GAIN 160";
        return null;
    }

    private static double kSlow(double[] Mh, double[] M) {
        double a = 0, b = 0; int c = 0; for (int g = 0; g < 2; g++) if (fin(Mh[g]) && fin(M[g]) && M[g] > 0) { a += Mh[g]; b += M[g]; c++; }
        return c == 0 || b <= 0 ? Double.NaN : 1000.0 * a / b;
    }

    /** Rebuild at one ts and the hold levels, slopes, read levels and the fit. y = counts less the zero line from record sample ia. */
    static At scoreAt(double[] y, int ia, Out O, double ts) {
        At A = new At(); A.ts = ts; int n = y.length; double[] x = new double[n]; double k = 1.0 / (ts * FS), s = 0;
        for (int i = 0; i < n; i++) { s += y[i]; x[i] = y[i] + k * s; }
        for (int h = 0; h < 8; h++) {
            if (!O.usable[h]) continue; Seg g = HOLDS.get(h);
            double[] lm = blockLine(x, ia, ri(O.s0, g.start + WIN_A), ri(O.s0, g.end() - WIN_B)); A.lvl[h] = lm[0]; A.slope[h] = lm[1];
        }
        for (int r = 0; r < 12; r++) {
            int h = READ_HOLD[r]; if (!O.usable[h]) continue; Seg g = HOLDS.get(h);
            double a = Math.max(g.start + WIN_A, READ_T[r] - READ_HALF), b = Math.min(g.end() - WIN_B, READ_T[r] + READ_HALF);
            A.xRead[r] = blockLine(x, ia, ri(O.s0, a), ri(O.s0, b))[0];
        }
        // fit: level = a + d (t - tmid) / 60 + sign M_g
        boolean[] gOn = new boolean[3];
        for (int g = 0; g < 2; g++) { boolean p = false, m = false; for (int h = 0; h < 8; h++) if (O.usable[h] && fin(A.lvl[h]) && HOLDS.get(h).group == g) { if (HOLDS.get(h).a > 0) p = true; else m = true; } gOn[g] = p && m; }
        int[] col = new int[3]; int p = 2; for (int g = 0; g < 3; g++) col[g] = gOn[g] ? p++ : -1;
        List<double[]> rows = new ArrayList<>(); List<Double> ys = new ArrayList<>(); double tm = TM;
        for (int h = 0; h < 6; h++) {
            if (!O.usable[h] || !fin(A.lvl[h])) continue; Seg g = HOLDS.get(h); if (col[g.group] < 0) continue;
            double[] r = new double[p]; r[0] = 1; r[1] = (mid(h) - tm) / 60.0; r[col[g.group]] = g.sign(); rows.add(r); ys.add(A.lvl[h]);
        }
        if (p > 2 && rows.size() >= p) {
            double[][] X = rows.toArray(new double[0][]); double[] Y = new double[ys.size()]; for (int i = 0; i < Y.length; i++) Y[i] = ys.get(i);
            double[][] inv = new double[p][p]; double[] b = lsq(X, Y, inv);
            if (b != null) {
                double ss = 0; for (int i = 0; i < Y.length; i++) { double e = Y[i]; for (int j = 0; j < p; j++) e -= b[j] * X[i][j]; ss += e * e; }
                A.dof = Y.length - p; A.a = b[0]; A.d = b[1]; A.resRms = Math.sqrt(ss / Y.length); double s2 = A.dof > 0 ? ss / A.dof : Double.NaN;
                for (int g = 0; g < 2; g++) if (col[g] >= 0) { A.M[g] = b[col[g]]; A.se[g] = Math.sqrt(s2 * inv[col[g]][col[g]]); }
            }
        }
        // the fast group: half the level difference across the second fast swing (F1 to F2), less the fitted drift; its scatter from the fit's residual
        if (fin(A.lvl[6]) && fin(A.lvl[7])) { A.M[GF] = 0.5 * (A.lvl[6] - A.lvl[7] - (fin(A.d) ? A.d * (mid(6) - mid(7)) / 60.0 : 0)); A.se[GF] = fin(A.resRms) ? A.resRms / Math.sqrt(2) : Double.NaN; }      // L2: F1 is the + hold (was F2 - F1: M_F and K_F came out negative)
        return A;
    }

    static double mid(int h) { Seg g = HOLDS.get(h); return 0.5 * (g.start + g.end()); }

    /** {mean, least-squares slope per s} of the 0.1 s block medians of x over record samples [a, b) (x starts at record sample ia). NaN when under one block. */
    static double[] blockLine(double[] x, int ia, int a, int b) {
        int lo = a - ia, hi = b - ia; if (lo < 0) lo = 0; if (hi > x.length) hi = x.length; int nb = (hi - lo) / 50;
        if (nb < 1) return new double[] { Double.NaN, Double.NaN };
        double[] w = new double[50], m = new double[nb], t = new double[nb]; double sm = 0, st = 0;
        for (int q = 0; q < nb; q++) { System.arraycopy(x, lo + 50 * q, w, 0, 50); Arrays.sort(w); m[q] = 0.5 * (w[24] + w[25]); t[q] = (lo + 50 * q + 24.5) / FS; sm += m[q]; st += t[q]; }
        double mm = sm / nb, mt = st / nb, sxy = 0, sxx = 0; for (int q = 0; q < nb; q++) { sxy += (t[q] - mt) * (m[q] - mm); sxx += (t[q] - mt) * (t[q] - mt); }
        return new double[] { mm, sxx > 0 ? sxy / sxx : Double.NaN };
    }

    /** Least squares by the normal equations (Gauss-Jordan with pivoting); inv gets (X'X)^-1. null when singular. */
    static double[] lsq(double[][] X, double[] Y, double[][] inv) {
        int p = X[0].length; double[][] M = new double[p][2 * p + 1];
        for (int i = 0; i < X.length; i++) for (int r = 0; r < p; r++) { for (int c = 0; c < p; c++) M[r][c] += X[i][r] * X[i][c]; M[r][2 * p] += X[i][r] * Y[i]; }
        for (int r = 0; r < p; r++) M[r][p + r] = 1;
        for (int c = 0; c < p; c++) {
            int pv = c; for (int r = c + 1; r < p; r++) if (Math.abs(M[r][c]) > Math.abs(M[pv][c])) pv = r;
            double[] tmp = M[c]; M[c] = M[pv]; M[pv] = tmp; double dd = M[c][c]; if (Math.abs(dd) < 1e-12) return null;
            for (int k = 0; k <= 2 * p; k++) M[c][k] /= dd;
            for (int r = 0; r < p; r++) if (r != c) { double f = M[r][c]; if (f != 0) for (int k = 0; k <= 2 * p; k++) M[r][k] -= f * M[c][k]; }
        }
        double[] b = new double[p]; for (int r = 0; r < p; r++) { b[r] = M[r][2 * p]; if (inv != null) for (int c = 0; c < p; c++) inv[r][c] = M[r][p + c]; }
        return b;
    }

    // ------------------------------------------------------------------ card and notes
    static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    private static double sq(double v) { return v * v; }
    static String f(double v, int d) { return fin(v) ? String.format(Locale.US, "%." + d + "f", v) : "n/a"; }
    private static String sp(double v, int d) { return fin(v) ? String.format(Locale.US, "%+." + d + "f", v) : "n/a"; }
    private static String cnt(double v) { return fin(v) ? String.format(Locale.UK, "%,.0f", v) : "n/a"; }

    /** H2 of LabH10 (registered 5 Dec): fast-swing gain minus slow-swing gain +1.5 to +3.5 %, falsified under +0.5 %. */
    static String h2(double step) { return !fin(step) ? "not scored" : step < 0.5 ? "falsified (under +0.5 %)" : step >= 1.5 && step <= 3.5 ? "inside +1.5 to +3.5 %" : "outside +1.5 to +3.5 %, not falsified"; }
    /** H1 for gain 120: K at ts 0.396 inside 0.0605-0.0668; falsified below 0.057. Strap A's band only (K396 NaN otherwise). */
    static String h1(double k396) { return !fin(k396) ? "not scored" : k396 < 0.057 ? "falsified (K at ts 0.396 under 0.057)" : k396 >= 0.0605 && k396 <= 0.0668 ? "inside 0.0605-0.0668" : "outside 0.0605-0.0668, not falsified"; }
    static String h3(Out O) { return !fin(O.fitRms) ? "not scored" : (O.nUsable == 8 && O.fitRms <= 0.3) ? "holds (no flag, meter fit " + f(O.fitRms, 2) + " mV)" : "does not hold (" + (O.nUsable < 8 ? (8 - O.nUsable) + " holds after a flag" : "meter fit " + f(O.fitRms, 2) + " mV over 0.3") + ")"; }
    static String h4(Out O) { if (!fin(O.creepLead)) return "not scored"; boolean mf = Math.abs(O.creepMeter) <= 0.1, lc = Math.abs(O.creepLead) >= 0.15; return lc && mf ? "holds: the meter is flat (" + sp(O.creepMeter, 2) + " mV) while the rebuilt lead creeps " + sp(O.creepLead, 2) + " mV" : !lc ? "no creep to place (lead " + sp(O.creepLead, 2) + " mV, meter " + sp(O.creepMeter, 2) + " mV over 3 s)" : "does not hold: the meter moves too (" + sp(O.creepMeter, 2) + " mV; lead " + sp(O.creepLead, 2) + " mV)"; }

    /** Every hold_* key, written on every score (m4): a re-score leaves no stale value behind. */
    static final String[] KEYS = { "hold_method", "hold_onset_s", "hold_verdict", "hold_provisional", "hold_pole", "hold_why", "hold_slip", "hold_meter", "hold_base", "hold_usable",
        "hold_break", "hold_gap", "hold_levels", "hold_Mc", "hold_Mc_se", "hold_drift", "hold_Mhalf_mV", "hold_K", "hold_K_groups", "hold_K_ts", "hold_K_range", "hold_u",
        "hold_step_pct", "hold_creep", "hold_fit", "hold_peaks", "hold_h" };

    private static void finish(Out O) {
        Map<String, String> N = O.notes; List<String> C = O.card;
        N.put("hold_onset_s", f(O.s0, 2)); N.put("hold_verdict", O.verdict); N.put("hold_why", O.why.isEmpty() ? "none" : O.why.replace(',', ';'));
        N.put("hold_provisional", O.provisional() ? "yes: this strap's pole is not measured yet" : "no"); N.put("hold_pole", f(O.pole.lo(), 4) + "-" + f(O.pole.hi(), 4) + " s at " + f(O.pole.at(), 4) + "; " + O.pole.word.replace(',', ';'));
        N.put("hold_slip", O.slip.isEmpty() ? "none" : O.slip.replace(',', ';'));
        StringBuilder mt = new StringBuilder(); for (double v : O.meter) mt.append(mt.length() > 0 ? " " : "").append(fin(v) ? f(v, 2) : "-"); N.put("hold_meter", mt.toString());
        N.put("hold_base", f(O.base, 0)); N.put("hold_usable", O.found ? O.nUsable + "/8" : "n/a"); N.put("hold_break", fin(O.breakAt) ? mmss(O.breakAt) + " " + O.breakWhy : "none");
        N.put("hold_gap", fin(O.gapAt) ? "bridged " + f(O.gapS, 2) + " s at WAV " + mmss(O.gapAt) : "none");
        if (O.mid != null) {
            StringBuilder hl = new StringBuilder(); for (int k = 0; k < 8; k++) hl.append(k > 0 ? " " : "").append(HOLDS.get(k).name).append(':').append(O.usable[k] ? f(O.mid.lvl[k], 0) + "/" + f(O.mid.slope[k], 1) : "x");
            N.put("hold_levels", hl.toString());
            N.put("hold_Mc", f(O.mid.M[0], 0) + " " + f(O.mid.M[1], 0) + " " + f(O.mid.M[2], 0)); N.put("hold_Mc_se", f(O.mid.se[0], 0) + " " + f(O.mid.se[1], 0) + " " + f(O.mid.se[2], 0));
            N.put("hold_drift", f(O.mid.d, 1) + " counts/min, residual " + f(O.mid.resRms, 0));
        } else { N.put("hold_levels", "n/a"); N.put("hold_Mc", "n/a"); N.put("hold_Mc_se", "n/a"); N.put("hold_drift", "n/a"); }
        N.put("hold_Mhalf_mV", f(O.Mh[0], 3) + " " + f(O.Mh[1], 3) + " " + f(O.Mh[2], 3)); N.put("hold_K", f(O.K, 6)); N.put("hold_K_groups", f(O.Kg[0], 6) + " " + f(O.Kg[1], 6) + " " + f(O.Kg[2], 6));
        StringBuilder kt = new StringBuilder(); for (int q = 0; q < O.pole.ts.length; q++) kt.append(q > 0 ? " " : "").append(f(O.pole.ts[q], 4)).append(':').append(f(O.Kts[q], 6)); N.put("hold_K_ts", kt.toString());
        N.put("hold_K_range", f(O.Klo, 6) + "-" + f(O.Khi, 6)); N.put("hold_u", f(O.uMeter, 4) + " " + f(O.uStat, 4));
        N.put("hold_step_pct", f(O.step, 2) + " se " + f(O.stepSe, 2) + " design " + f(O.stepDesign, 2) + (O.stepWhy.isEmpty() ? "" : " " + O.stepWhy.replace(',', ';')));
        N.put("hold_creep", "meter " + f(O.creepMeter, 3) + " lead " + f(O.creepLead, 3) + " mV n " + O.creepN + " alt " + f(O.creepAltPct, 3) + " %/4s");
        N.put("hold_fit", "rms " + f(O.fitRms, 3) + " mV K " + f(O.fitK, 6) + " b0 " + f(O.fitB0, 3) + " n " + O.fitN);
        N.put("hold_peaks", "fast " + f(O.fastPeak[0], 0) + " " + f(O.fastPeak[1], 0) + " above58k_s " + f(O.fastAbove[0], 2) + " " + f(O.fastAbove[1], 2) + " slowmax " + f(O.slowPeak, 0));
        N.put("hold_h", "H1 " + h1(O.K396).split(" ")[0] + "; H2 " + h2(O.step).split(" ")[0] + "; H3 " + h3(O).split(" ")[0] + "; H4 " + h4(O).split(" ")[0]);
        String prov = O.provisional() ? " PROVISIONAL: this strap's pole is not measured yet" : "";
        if (!O.found) { C.add("HELD-LEVEL RUN: no result: " + O.why + "."); C.add("Nothing is applied to the app. The meter numbers are kept: type them again under H2 only if they were wrong."); return; }

        C.add("HELD-LEVEL RUN, start found " + f(O.s0, 1) + " s into the reading; " + O.nUsable + " of 8 holds usable" + (O.nUsable < 8 ? " (" + firstWhy(O) + ")" : "") + "."
            + (fin(O.gapAt) ? " One lost record (" + f(O.gapS, 2) + " s at WAV " + mmss(O.gapAt) + ") was bridged by a straight line." : ""));
        C.add("GAIN VERDICT: " + O.verdict + (O.verdict.startsWith("GAIN") ? String.format(Locale.UK, " (K range %.4f-%.4f µV per count, inside %s)%s.", O.Klo, O.Khi, O.verdict.equals("GAIN 120") ? "0.057-0.070" : f(BAND160_LO, 4) + "-" + f(BAND160_HI, 4), prov.isEmpty() ? "" : ";" + prov) : " (" + O.why + ")" + (prov.isEmpty() ? "" : ";" + prov) + "."));
        C.add("Strap pole assumed: " + O.pole.word + ". K moves with it (K = ts / R).");
        if (fin(O.K)) C.add("K in this run (estimate): " + f(O.K, 4) + " µV per count with the strap pole at " + f(O.pole.at(), 3) + " s; " + f(O.Kts[0], 4) + " at " + f(O.pole.lo(), 3) + " s and " + f(O.Kts[O.Kts.length - 1], 4) + " at " + f(O.pole.hi(), 3) + " s. With the meter digit (±" + f(100 * O.uMeter, 1) + " %) and the hold scatter (±" + f(100 * O.uStat, 1) + " %) the range is " + f(O.Klo, 4) + "-" + f(O.Khi, 4) + ". Gain 120 is K " + f(K120, 4) + ", gain 160 is " + f(K160, 4) + ".");
        if (O.provisional() && fin(O.K) && O.K > 0) C.add(String.format(Locale.UK, "PROVISIONAL: gain 120 would mean this strap's pole is about %.3f s, gain 160 about %.3f s. Its cell step ('B   Cell steps' in this copy) measures the pole; then H2 > Save and score again scores this run with it.", O.pole.at() * K120 / O.K, O.pole.at() * K160 / O.K));
        StringBuilder g = new StringBuilder("By level: ");
        for (int q = 0; q < 3; q++) g.append(q > 0 ? "; " : "").append(GROUP_WORD[q]).append(": meter ").append(f(O.Mh[q], 2)).append(" mV (half the + to - difference), strap ").append(O.mid == null ? "n/a" : cnt(O.mid.M[q])).append(" counts, K ").append(f(O.Kg[q], 4));
        C.add(g.append('.').toString());
        C.add("Step test (fast swings against the slow swing, both ±15 mV): " + (O.stepWhy.isEmpty() ? "" : O.stepWhy + "; ") + "fast gain " + sp(O.step, 1) + " % (±" + f(O.stepSe, 1) + " %); without the meter " + sp(O.stepDesign, 1) + " %. Fast swings peaked at " + cnt(O.fastPeak[0]) + " and " + cnt(O.fastPeak[1]) + " counts, over 58,000 for " + f(O.fastAbove[0], 1) + " and " + f(O.fastAbove[1], 1) + " s; slow transitions at most " + cnt(O.slowPeak) + ".");
        C.add("Creep over the 3 s between the two reads of a hold (S and F, " + O.creepN + " holds): meter " + sp(O.creepMeter, 2) + " mV, rebuilt lead " + sp(O.creepLead, 2) + " mV; hold slopes (alternating mean) " + sp(O.creepAltPct, 2) + " % of the level per 4 s.");
        C.add("Meter fit over " + O.fitN + " reads: rms " + f(O.fitRms, 2) + " mV (a verdict needs 0.5 mV or less), K from the fit " + f(O.fitK, 4) + ", meter zero " + f(O.fitB0, 2) + " mV (Z0 " + f(O.meter[0], 1) + ", Z1 " + f(O.meter[13], 1) + ")." + (O.slip.isEmpty() ? "" : " Check: " + O.slip));
        C.add("Registered for LabH10 (5 Dec), read against this run (same levels; H1 needs strap A's band): H1 " + h1(O.K396) + "; H2 " + h2(O.step) + "; H3 " + h3(O) + "; H4 " + h4(O) + ".");
        C.add("This run separates gain 120 from gain 160. It cannot pin K to 1 %: a meter on the phone's held levels gives K only together with the strap's own pole (K moves with ts). The cell step pins K to about 1 % and ts per strap. Nothing is applied to the app.");
    }
    private static String firstWhy(Out O) { for (int k = 0; k < 8; k++) if (!O.usable[k]) return HOLDS.get(k).name + " on: " + O.holdWhy[k]; return ""; }

    /** The short line of the last run for the row (from the notes). */
    static String shortLine(Map<String, String> notes) {
        if (notes == null || notes.isEmpty()) return "Not done yet.";
        String v = notes.get("hold_verdict"), k = notes.get("hold_K"), r = notes.get("hold_K_range"), pv = notes.get("hold_provisional");
        return (v == null ? "?" : v) + (pv != null && pv.startsWith("yes") ? " (PROVISIONAL)" : "") + (k == null || k.equals("n/a") ? "" : ", K " + k.substring(0, Math.min(6, k.length())) + " (range " + (r == null ? "?" : r.replace("-", " to ")) + ")");
    }
}
