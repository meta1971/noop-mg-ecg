package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026, E1 task 3): the same coach after the reading. split() divides the noise between the beats of the stored 500 Hz ECG into muscle (EMG,
//   20-150 Hz, mains notched), slow baseline movement (wander: the PR level's change from beat to beat on the analysis' own 0.67 Hz high-pass), mains (50 / 100 / 150 Hz
//   lines above their own noise floor) and the rest (1-20 Hz), with their power shares, plus contact from the stored records (lead-off seconds between contact, fast-recovery
//   seconds, the lead-off trailer |I + jQ|). decide() / fixLine() give at most ONE line for the report, only where the measured share supports it (FIX_* below). On 17 held
//   readings (13 regress pulls + L1, LS of 6 Dec; thresholds set on these same readings): no line on the 3 lead-I readings whose PR passed its +-10 ms gate (p97, L1/A, LS/A:
//   EMG 29-36 uV); a line on all 7 lead-I readings whose PR failed it (forearm 5, hold still 1, jolts 1). Pure Java, display only.
// FILE VERSION 0.117.0 (6 Dec 2026): NEW (UX plan U2). The recording coach: ONE live hint for the ECG reading page, from values the page already reads once a second
//   (EcgPage.update): frames arriving, finger contact, the strap's fast-recovery and rail flags, the noise between the beats, arm movement, a buzzing phone, beats found,
//   the strap's best-signal seconds and the clean beats. Hysteresis so a hint does not flicker: each hint has an enter level and a looser stay level, must hold its enter
//   level for ONSET seconds before it shows and stay below its stay level for RELEASE seconds before it goes, and a shown hint keeps the screen for MIN_SHOW_S unless a more
//   urgent one comes. Pure Java (no Android, no clock of its own: the caller passes the reading time), tested on two held readings. Display only: nothing is stopped or sent.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class CoachRules {

    /** Hint kinds, most urgent first (a lower number wins). */
    static final int NONE = 0, NO_DATA = 1, NO_CONTACT = 2, RESETTING = 3, BUZZ = 4, MOVING = 5, NOISY = 6, NO_BEATS = 7, SETTLING = 8, FAIR = 9, ENOUGH = 10, GOOD = 11;
    static final int KINDS = 12;
    static final String[] NAME = { "none", "no_data", "no_contact", "resetting", "buzz", "moving", "noisy", "no_beats", "settling", "fair", "enough", "good" };
    static final String[] TEXT = {
        null,
        "No data from the strap. Keep the phone close; the reading carries on when it reconnects.",
        "Rest two fingertips lightly on the metal clasp.",
        "The strap is resetting after a jolt. Keep still for a few seconds.",
        "The phone is buzzing near the strap. Move it away or silence it.",
        "Your arm is moving. Rest the forearm on the table and keep still.",
        "Signal noisy. Let the hand go loose and rest the whole forearm on the table.",
        "No beats found yet. Press the fingertips flat on the clasp and keep still.",
        "Settling. Keep still for about 12 seconds.",
        "Signal fair. Relax the hand and keep still.",
        "Enough good signal for the report. You can stop now, or keep going.",
        "Good signal. Stay as you are.",
    };
    /** Seconds the enter level must hold before the hint shows. */
    static final double[] ONSET = { 0, 3, 1, 0, 0, 1, 3, 0, 0, 5, 0, 2 };
    /** Seconds the stay level must be lost before the hint goes. */
    static final double[] RELEASE = { 0, 2, 2, 3, 4, 3, 4, 3, 0, 3, 0, 3 };
    static final double MIN_SHOW_S = 3.0;
    /** A shown hint is cleared only after NO rule has been on for this long, so the hand-over from one hint to the next (onsets up to 5 s) never blanks the card. */
    static final double NONE_AFTER_S = 6.0;

    // the page's own levels (EcgPage.update / LiveScreenLogic.tip): 8-25 Hz noise good <= 27, fair <= 40; beat noise good <= 25, fair <= 38 while the band figure is not there
    static final double BAND_GOOD = 27, BAND_NOISY = 40, BEAT_GOOD = 25, BEAT_NOISY = 38;
    /** Stay levels: how far back across a level the signal must come before a hint goes (µV). */
    static final double STAY_NOISY_DROP = 8, STAY_FAIR_DROP = 3, STAY_GOOD_RISE = 3;
    static final double SETTLE_S = LiveScreenLogic.SETTLE_S;      // 12 s after the first contact
    static final double START_GRACE_S = 3.0;                      // the strap's own start-up recovery (fast-recovery and rail samples in the first frame) is not a jolt
    static final int JOLT_FR_MIN = 25, JOLT_RAIL_MIN = 10;        // samples in one second (of 500): 5 % with the recovery flag, or 2 % at the rail
    static final double JOLT_HOLD_S = 2.0;                        // a jolt keeps its hint this long after the last flagged second
    static final double NO_CONTACT_FIRST_S = 4.0;                 // no contact at all this long after the start
    static final double NO_BEATS_CONTACT_S = 15.0, NO_BEATS_GAP_S = 8.0, NO_BEATS_STAY_S = 4.0;
    /** Missed-beat gate: when the beats found in the last RATE_WIN_S are under MISSED_SHARE of the strap's own heart rate, the between-beat band noise contains
     *  the missed QRS complexes (held reading p97: 0.5 beats/s found against 66 bpm, band noise 88-94 µV against 15 µV in the report), so the coach judges the
     *  signal by the beat noise (Live500.recentNoise) instead. */
    static final double RATE_WIN_S = 20.0, MISSED_SHARE = 0.6;

    /** One second of the reading, as EcgPage.update reads it. Unknown values stay NaN / -1 and their rules stay silent. */
    static final class Snap {
        double tS = Double.NaN;           // seconds from the reading start
        boolean live = true;              // a live ECG frame arrived in the last 3 s (Live500.isLive)
        boolean everOn;                   // full contact seen at least once (Live500.everOn)
        int openRun;                      // seconds in a row with 90 % or more of the samples off (Live500.openRun)
        int samplesN = -1, fastRecN = -1, railN = -1;      // the newest frame: samples, with the fast-recovery bit, at the rail (needs Live500.lastFrameFlags, 0.117.0)
        double noiseUv = Double.NaN;      // 8-25 Hz noise between beats (LiveBands.rms()[1])
        double beatNoiseUv = Double.NaN;  // live noise of the last 3 clean seconds (Live500.recentNoise(3)), used while noiseUv is not there yet
        boolean moving;                   // LiveMotion.fresh(now) && LiveMotion.moving()
        boolean buzz;                     // RingGuard.active(now)
        int beats = -1;                   // beats found so far (Live500.beatsSeen(), the raw detector)
        int cleanBeats = -1;              // Live500.cleanBeats()
        int q3Sec = -1;                   // the strap's best-signal seconds (Live500.q3Sec())
        int strapHr;                      // the strap's own ECG heart rate (Live500.lastAvgHr, status byte 27; 0 until its check, about 41 s)
    }

    private final double[] enterSince = new double[KINDS], lostSince = new double[KINDS];
    private final boolean[] on = new boolean[KINDS];
    private int shown;
    private double shownAt, noneSince, firstContactT, contactSinceT, lastBeatT, lastJoltT;
    private int lastBeats, changes;
    private final boolean[] enter = new boolean[KINDS], stay = new boolean[KINDS];
    private final double[] histT = new double[64]; private final int[] histB = new int[64]; private int histN;
    private boolean missed;

    CoachRules() { reset(); }

    /** At the start of every reading. */
    void reset() {
        for (int k = 0; k < KINDS; k++) { enterSince[k] = Double.NaN; lostSince[k] = Double.NaN; on[k] = false; }
        shown = NONE; shownAt = Double.NaN; noneSince = Double.NaN; firstContactT = Double.NaN; contactSinceT = Double.NaN; lastBeatT = Double.NaN; lastJoltT = Double.NaN;
        lastBeats = Integer.MIN_VALUE; changes = 0; histN = 0; missed = false;
    }

    /** True while the missed-beat gate holds (the last tick). */
    boolean beatsMissed() { return missed; }

    /** Beats found per second over the last RATE_WIN_S (NaN when the window is not full yet). */
    private double beatRate(double t, int beats) {
        if (beats < 0) return Double.NaN;
        histT[histN % 64] = t; histB[histN % 64] = beats; histN++;
        for (int i = Math.max(0, histN - 64); i < histN; i++) { int j = i % 64; if (t - histT[j] <= RATE_WIN_S + 0.01) { double span = t - histT[j]; return span >= RATE_WIN_S - 1.01 ? (beats - histB[j]) / span : Double.NaN; } }
        return Double.NaN;
    }

    /** One tick (the page ticks once a second; any steady rate works). Returns the hint to show, or null for none. */
    String update(Snap s) { int k = step(s); return TEXT[k]; }

    int shown() { return shown; }
    /** How many times the shown hint changed since reset (the flicker count). */
    int changes() { return changes; }
    boolean isOn(int kind) { return kind > 0 && kind < KINDS && on[kind]; }
    static String text(int kind) { return kind > 0 && kind < KINDS ? TEXT[kind] : null; }
    static String name(int kind) { return kind >= 0 && kind < KINDS ? NAME[kind] : "?"; }

    int step(Snap s) {
        if (s == null || Double.isNaN(s.tS)) return shown;
        final double t = s.tS;
        final boolean contact = s.live && s.everOn && s.openRun < 1;      // the page's own contact test
        if (contact) { if (Double.isNaN(firstContactT)) firstContactT = t; if (Double.isNaN(contactSinceT)) contactSinceT = t; } else contactSinceT = Double.NaN;
        if (s.beats != lastBeats) { lastBeats = s.beats; lastBeatT = t; }
        boolean jolt = t >= START_GRACE_S && s.samplesN > 0 && (s.fastRecN >= JOLT_FR_MIN || s.railN >= JOLT_RAIL_MIN);
        if (jolt) lastJoltT = t;
        double rate = beatRate(t, s.beats);
        missed = contact && s.strapHr >= 30 && s.strapHr <= 220 && !Double.isNaN(rate) && rate < MISSED_SHARE * s.strapHr / 60.0;
        final boolean band = !Double.isNaN(s.noiseUv) && !(missed && !Double.isNaN(s.beatNoiseUv));
        final double v = band ? s.noiseUv : s.beatNoiseUv;
        final double good = band ? BAND_GOOD : BEAT_GOOD, noisy = band ? BAND_NOISY : BEAT_NOISY;
        final boolean haveV = !Double.isNaN(v);
        final double settled = Double.isNaN(firstContactT) ? 0.0 : t - firstContactT;

        java.util.Arrays.fill(enter, false); java.util.Arrays.fill(stay, false);
        enter[NO_DATA] = !s.live && t >= 3.0;                                       stay[NO_DATA] = !s.live;
        enter[NO_CONTACT] = s.live && (s.everOn ? s.openRun >= 1 : t >= NO_CONTACT_FIRST_S);
        stay[NO_CONTACT] = s.live && (!s.everOn || s.openRun >= 1);
        enter[RESETTING] = s.live && jolt;                                          stay[RESETTING] = s.live && !Double.isNaN(lastJoltT) && t - lastJoltT < JOLT_HOLD_S;
        enter[BUZZ] = s.live && s.buzz;                                             stay[BUZZ] = s.buzz;
        enter[MOVING] = contact && s.moving;                                        stay[MOVING] = s.moving;
        enter[NOISY] = contact && haveV && v > noisy;                               stay[NOISY] = contact && haveV && v > noisy - STAY_NOISY_DROP;
        enter[NO_BEATS] = contact && s.beats >= 0 && t - contactSinceT >= NO_BEATS_CONTACT_S && t - lastBeatT >= NO_BEATS_GAP_S;
        stay[NO_BEATS] = contact && s.beats >= 0 && t - lastBeatT >= NO_BEATS_STAY_S;
        enter[SETTLING] = contact && settled < SETTLE_S;                            stay[SETTLING] = enter[SETTLING];
        enter[FAIR] = contact && settled >= SETTLE_S && haveV && v > good;          stay[FAIR] = contact && haveV && v > good - STAY_FAIR_DROP;
        enter[ENOUGH] = contact && s.q3Sec >= ReadingEnd.Q3_SEC && s.cleanBeats >= ReadingEnd.CLEAN_BEATS;   stay[ENOUGH] = enter[ENOUGH];
        enter[GOOD] = contact && settled >= SETTLE_S && haveV && v <= good;         stay[GOOD] = contact && haveV && v <= good + STAY_GOOD_RISE;

        for (int k = 1; k < KINDS; k++) {
            if (on[k] && k >= NOISY && !contact) { on[k] = false; lostSince[k] = Double.NaN; enterSince[k] = Double.NaN; }      // a signal hint means nothing without contact: it goes at once
            if (on[k]) {
                if (stay[k]) lostSince[k] = Double.NaN;
                else { if (Double.isNaN(lostSince[k])) lostSince[k] = t; if (t - lostSince[k] >= RELEASE[k]) { on[k] = false; lostSince[k] = Double.NaN; enterSince[k] = Double.NaN; } }
            }
            if (!on[k]) {
                if (enter[k]) { if (Double.isNaN(enterSince[k])) enterSince[k] = t; if (t - enterSince[k] >= ONSET[k]) { on[k] = true; lostSince[k] = Double.NaN; } }
                else enterSince[k] = Double.NaN;
            }
        }
        int best = NONE;
        for (int k = 1; k < KINDS; k++) if (on[k]) { best = k; break; }
        if (best == NONE) { if (Double.isNaN(noneSince)) noneSince = t; } else noneSince = Double.NaN;
        if (best != shown) {
            boolean urgent = best != NONE && (shown == NONE || best < shown);
            boolean dwellOver = Double.isNaN(shownAt) || t - shownAt >= MIN_SHOW_S;
            boolean clearOk = best != NONE || t - noneSince >= NONE_AFTER_S;
            if (urgent || (dwellOver && clearOk)) { shown = best; shownAt = t; changes++; }
        }
        return shown;
    }

    // ================================================================== 0.119.0 (E1 task 3): after the reading
    /** Fix lines, most urgent first. Each names one thing to change next time; FIX_NONE = no line (a clean reading, or no source clearly ahead). */
    static final int FIX_NONE = 0, FIX_TWO_FINGERS = 1, FIX_DAMP = 2, FIX_JOLTS = 3, FIX_FOREARM = 4, FIX_STILL = 5;
    static final String[] FIX_NAME = { "none", "two_fingers", "damp_fingertip", "jolts", "forearm", "still" };
    /** Contact slipped: lead-off seconds (over half the samples off) with contact before AND after them (a finger lifted at the end to stop is not a slip). p97: 5 at the end, 0 slips. */
    static final int SLIP_S = 3;
    /** The lead-off trailer |I + jQ| (median over contact seconds) at or above this = a dry or light contact. 18 Oct ladder: 79 at 0 ohm, 86 at 1 kOhm, 120 at 10 kOhm; his 17 held readings 67-83. */
    static final double DAMP_MAG = 120;
    /** Fast-recovery seconds (the amplifier overloaded by a jolt) after the first 8 s (the start-up step has its own). l8/C 47, l7/C 25; clean readings 0. */
    static final int JOLT_S = 5;
    /** EMG (20-150 Hz between the beats, uV RMS) at or above this, and the largest share: lead-I readings that passed the PR gate 29-36 uV, that failed it 61-82 uV. */
    static final double EMG_FIX_UV = 45;
    /** Movement: wander (PR-level change beat to beat on the 0.67 Hz high-pass, uV RMS) at or above WANDER_FIX_UV, or the 1-20 Hz rest at or above OTHER_FIX_UV, with
     *  wander + rest the larger part of the noise. On the app's strip: PR-gate passes wander 13-47 uV, rest 15-17 uV; l7b/B 120 / 68, l7/A 77 / 107 (its 4-8 Hz band 26 uV, 4-10 elsewhere). */
    static final double WANDER_FIX_UV = 90, OTHER_FIX_UV = 60;

    /** The noise between the beats of one stored reading, by source (uV RMS; NaN = not measured), its power shares, and the contact counts. */
    static final class Split {
        double emgUv = Double.NaN, wanderUv = Double.NaN, otherUv = Double.NaN, mainsUv = Double.NaN;
        double shareEmg = Double.NaN, shareWander = Double.NaN, shareOther = Double.NaN, shareMains = Double.NaN;
        double mains50Uv = Double.NaN, mains100Uv = Double.NaN, mains150Uv = Double.NaN, mainsHz = Double.NaN;      // line amplitudes (peak uV, as recorded, floor not taken off) and the mains frequency found
        double contactMag = Double.NaN;      // median |I + jQ| of the lead-off trailer over the seconds with contact
        int slips, jolts, windows, beats;
        int fix = FIX_NONE;
        String fixText() { return fixLine(this); }
    }

    private static final double FS = 500.0;
    private static double[] zp(double[] x, double[][] c) { return EcgIntervals.zeroPhase(x, c[0], c[1]); }

    /** rawUv / flags / recCount / recOff / recImp as EcgR16Analyzer.Strip (one record = one second = 500 samples on the rawUv grid), beats = the strip's R peaks. Never throws. */
    static Split split(double[] rawUv, int[] beats, byte[] flags, int[] recCount, int[] recOff, double[] recImp) {
        Split s = new Split();
        try { contact(s, flags, recCount, recOff, recImp); } catch (RuntimeException ignored) { }
        try { noise(s, rawUv, beats); } catch (RuntimeException ignored) { }
        s.fix = decide(s);
        return s;
    }

    static Split split(EcgR16Analyzer.Strip st) {
        if (st == null) return new Split();
        return split(st.rawUv, st.beats, st.flags, st.recCount, st.recOff, st.recImp);
    }

    private static void contact(Split s, byte[] flags, int[] recCount, int[] recOff, double[] recImp) {
        int n = recCount == null || recOff == null ? 0 : Math.min(recCount.length, recOff.length);
        int first = -1, last = -1;
        for (int i = 0; i < n; i++) if (recCount[i] > 0 && recOff[i] * 2 <= recCount[i]) { if (first < 0) first = i; last = i; }
        if (first < 0) return;
        for (int i = first + 1; i < last; i++) if (recCount[i] > 0 && recOff[i] * 2 > recCount[i]) s.slips++;
        if (flags != null) for (int i = first + 8; i <= last; i++) {
            int a = i * 500, b = Math.min(flags.length, a + 500);
            for (int k = a; k < b; k++) if (flags[k] == 2) { s.jolts++; break; }
        }
        if (recImp != null) {
            double[] m = new double[n]; int c = 0;
            for (int i = first; i <= last && i < recImp.length; i++) if (recCount[i] > 0 && recOff[i] * 2 <= recCount[i] && recImp[i] > 0) m[c++] = recImp[i];
            if (c > 0) { Arrays.sort(m, 0, c); s.contactMag = c % 2 == 1 ? m[c / 2] : 0.5 * (m[c / 2 - 1] + m[c / 2]); }
        }
    }

    /** Hann-windowed amplitude (peak) of a sinusoid at f in x[a, a + len). */
    private static double[] hann;
    private static synchronized double[] hann(int len) {
        if (hann == null || hann.length != len) { double[] h = new double[len]; for (int k = 0; k < len; k++) h[k] = 0.5 - 0.5 * Math.cos(2 * Math.PI * k / (len - 1)); hann = h; }
        return hann;
    }
    private static double lineAmp(double[] x, int a, int len, double f) {
        double[] h = hann(len);
        double w = 2 * Math.PI * f / FS, cr = Math.cos(w), ci = -Math.sin(w), pr = 1, pi = 0, re = 0, im = 0, ws = 0;
        for (int k = 0; k < len; k++) {
            double v = x[a + k] * h[k]; ws += h[k];
            re += v * pr; im += v * pi; double t = pr * cr - pi * ci; pi = pr * ci + pi * cr; pr = t;
        }
        return 2 * Math.hypot(re, im) / ws;
    }
    private static double[] bestLine(double[] x, int a, int len, double fc, double span) {
        double bf = fc, ba = -1; for (double f = fc - span; f <= fc + span + 1e-9; f += 0.01) { double v = lineAmp(x, a, len, f); if (v > ba) { ba = v; bf = f; } }
        return new double[] { bf, ba };
    }
    private static double median(List<Double> v) { if (v.isEmpty()) return Double.NaN; double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); Arrays.sort(a); int m = a.length / 2; return a.length % 2 == 1 ? a[m] : 0.5 * (a[m - 1] + a[m]); }

    private static void noise(Split s, double[] raw, int[] beats) {
        if (raw == null || beats == null || beats.length < 10) return;
        final double[][] HP20 = EcgR16Analyzer.coeffs(false, 20.0), LP150 = EcgR16Analyzer.coeffs(true, 150.0), HP1 = EcgR16Analyzer.coeffs(false, 1.0), LP20 = EcgR16Analyzer.coeffs(true, 20.0),
                LP40 = EcgR16Analyzer.coeffs(true, 40.0), HP067 = EcgR16Analyzer.coeffs(false, 0.67);
        double sE = 0, sO = 0, sW = 0; long nE = 0; int nW = 0, nWin = 0, nB = 0;
        List<Double> a50 = new ArrayList<>(), a100 = new ArrayList<>(), a150 = new ArrayList<>(), f50 = new ArrayList<>(), l50 = new ArrayList<>(), l100 = new ArrayList<>(), l150 = new ArrayList<>();
        int n = raw.length, i = 0, bi = 0;
        while (i < n) {
            if (Double.isNaN(raw[i])) { i++; continue; }
            int j = i; while (j < n && !Double.isNaN(raw[j])) j++;
            if (j - i >= 10 * 500) {
                double[] x = Arrays.copyOfRange(raw, i, j);
                double[] emg = zp(zp(x, HP20), LP150);
                for (double h : new double[] { 50, 100, 150 }) emg = zp(emg, EcgIntervals.notch(h, 30.0));
                double[] mid = zp(zp(x, HP1), LP20), k67 = zp(zp(x, LP40), HP067), x1 = zp(x, HP1);
                List<Integer> pk = new ArrayList<>(); while (bi < beats.length && beats[bi] < i) bi++;
                for (int q = bi; q < beats.length && beats[q] < j; q++) pk.add(beats[q] - i);
                nB += pk.size();
                double prevKnot = Double.NaN; int prevP = -1;
                for (int q = 0; q < pk.size(); q++) {      // filters settle 1 s from the stretch ends
                    int p = pk.get(q); if (p < 500 || p > x.length - 500) { prevKnot = Double.NaN; continue; }
                    double[] kw = Arrays.copyOfRange(k67, p - 55, p - 37); Arrays.sort(kw); double knot = 0.5 * (kw[8] + kw[9]);
                    if (!Double.isNaN(prevKnot) && p - prevP <= 2 * FS) { double d = (knot - prevKnot) / Math.sqrt(2); sW += d * d; nW++; }
                    prevKnot = knot; prevP = p;
                    if (q + 1 < pk.size()) {
                        int r2 = pk.get(q + 1), rr = r2 - p; if (rr < 0.33 * FS || rr > 2 * FS || r2 > x.length - 500) continue;
                        int a = p + (int) Math.min(0.45 * FS, 0.5 * rr), z = r2 - (int) (0.2 * FS); if (z - a < 50) continue;
                        double m0 = mid[a], m1 = mid[z - 1];
                        for (int k = a; k < z; k++) { sE += emg[k] * emg[k]; double v = mid[k] - (m0 + (m1 - m0) * (k - a) / (double) (z - 1 - a)); sO += v * v; }
                        nE += z - a; nWin++;
                    }
                }
                for (int b0 = 500; b0 + 5000 <= x1.length - 500; b0 += 5000) {      // 10 s blocks: mains near 50 Hz (+-0.3 Hz), its 2nd and 3rd harmonics; floors 2.3 Hz either side, same search
                    double[] m = bestLine(x1, b0, 5000, 50.0, 0.3); double f = m[0]; f50.add(f); a50.add(m[1]);
                    a100.add(lineAmp(x1, b0, 5000, 2 * f)); a150.add(lineAmp(x1, b0, 5000, 3 * f));
                    l50.add(0.5 * (bestLine(x1, b0, 5000, 50.0 - 2.3, 0.3)[1] + bestLine(x1, b0, 5000, 50.0 + 2.3, 0.3)[1]));
                    l100.add(0.5 * (lineAmp(x1, b0, 5000, 2 * f - 2.3) + lineAmp(x1, b0, 5000, 2 * f + 2.3)));
                    l150.add(0.5 * (lineAmp(x1, b0, 5000, 3 * f - 2.3) + lineAmp(x1, b0, 5000, 3 * f + 2.3)));
                }
            }
            i = j;
        }
        s.windows = nWin; s.beats = nB;
        if (nE < 2000 || nWin < 10) return;
        s.emgUv = Math.sqrt(sE / nE); s.otherUv = Math.sqrt(sO / nE); s.wanderUv = nW >= 10 ? Math.sqrt(sW / nW) : Double.NaN;
        if (!a50.isEmpty()) {
            s.mains50Uv = median(a50); s.mains100Uv = median(a100); s.mains150Uv = median(a150); s.mainsHz = median(f50);
            double p = Math.max(0, s.mains50Uv * s.mains50Uv - Math.pow(median(l50), 2)) + Math.max(0, s.mains100Uv * s.mains100Uv - Math.pow(median(l100), 2)) + Math.max(0, s.mains150Uv * s.mains150Uv - Math.pow(median(l150), 2));
            s.mainsUv = Math.sqrt(p / 2);      // RMS of the lines above their floor
        }
        double pe = s.emgUv * s.emgUv, po = s.otherUv * s.otherUv, pw = Double.isNaN(s.wanderUv) ? 0 : s.wanderUv * s.wanderUv, pm = Double.isNaN(s.mainsUv) ? 0 : s.mainsUv * s.mainsUv, t = pe + po + pw + pm;
        if (t > 0) { s.shareEmg = pe / t; s.shareOther = po / t; s.shareWander = pw / t; s.shareMains = pm / t; }
    }

    /** One line, most urgent first: contact slipped, dry contact, jolts, then the largest noise share when it is clearly above his clean readings. */
    static int decide(Split s) {
        if (s.slips >= SLIP_S) return FIX_TWO_FINGERS;
        if (s.contactMag >= DAMP_MAG) return FIX_DAMP;
        if (s.jolts >= JOLT_S) return FIX_JOLTS;
        if (!(s.shareEmg >= 0)) return FIX_NONE;
        boolean emgTop = s.shareEmg >= s.shareWander && s.shareEmg >= s.shareOther && s.shareEmg >= s.shareMains;
        if (emgTop && s.emgUv >= EMG_FIX_UV) return FIX_FOREARM;
        boolean moveTop = moveShare(s) > s.shareEmg + s.shareMains;
        if (moveTop && (s.wanderUv >= WANDER_FIX_UV || s.otherUv >= OTHER_FIX_UV)) return FIX_STILL;
        return FIX_NONE;
    }

    static double moveShare(Split s) { return (Double.isNaN(s.shareWander) ? 0 : s.shareWander) + (Double.isNaN(s.shareOther) ? 0 : s.shareOther); }

    /** The report line (plain text, no HTML), or null for none. */
    static String fixLine(Split s) {
        if (s == null) return null;
        switch (s.fix) {
            case FIX_TWO_FINGERS: return String.format(java.util.Locale.UK, "Next time, rest two fingers on the clasp: contact slipped for %d s during this reading.", s.slips);
            case FIX_DAMP: return String.format(java.util.Locale.UK, "Next time, use a damp fingertip: the contact reading was %.0f (about 80 with good contact).", s.contactMag);
            case FIX_JOLTS: return String.format(java.util.Locale.UK, "Next time, hold still: the strap was jolted in %d seconds of this reading.", s.jolts);
            case FIX_FOREARM: return String.format(java.util.Locale.UK, "Next time, rest the forearm of the hand touching the clasp on the table: muscle noise was %.0f %% of the noise between beats (%.0f µV).", 100 * s.shareEmg, s.emgUv);
            case FIX_STILL: return String.format(java.util.Locale.UK, "Next time, hold still: movement (below 20 Hz) was %.0f %% of the noise between beats.", 100 * moveShare(s));
            default: return null;
        }
    }
}
