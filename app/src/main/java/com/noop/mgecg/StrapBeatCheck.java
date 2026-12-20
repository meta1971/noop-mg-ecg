package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL S-1, SMOKE-2, 20 Dec) an event-118 window that is complete with a real E (not 7FFF / 8000 / FFFF) shows E / C / D and C / E whatever N (ampReal147); with N = 0 the row adds 'not used for the window count: N = 0 (no early beat-gap median)' (nNote147); 'the strap sent placeholders' only when E is 7FFF / 8000 / FFFF (noAmp147). ampOk (N > 0 too) is kept for the window count.
// FILE VERSION 0.147.0 (19 Dec 2026): (C2, C3) 'your heart' (not 'his'); the N rule says 'likely' (INFERRED, ECGLAB 6).
// FILE VERSION 0.147.0 (19 Dec 2026): (S3, K7) the strap HRV row says where its value came from (StrapDecode.hrvPick: in the verdict record, or its first value after the verdict; on a result 2 not released, a later value named and not used) and, when one of our early beats lies inside its last 31 kept intervals, that it may be raised by it (INFERRED wording).
// FILE VERSION 0.147.0 (19 Dec 2026): (M3) event 118 end state decoded (ECGX D1, OBSERVED: b39 2 complete / 0 stopped / 3 failed, b3 = seconds of the window done, b1 = stopped early): parse118 keeps b1 / b3 / b39; a stopped or failed window and the placeholders E 0x7FFF / 0x8000 / 0xFFFF never show as microvolts, a C / E ratio or a misplaced-detection flag (rows only from a complete window with a real E); 'not received' says the strap sends 118 at every stop (AUDIT-DECODE S7).
// FILE VERSION 0.147.0 (19 Dec 2026): (T2) the strap HRV row adds '; agrees with a chest strap within about 1 ms on clean readings' (s146.1). (V1) VERDICT WINDOW (s146.6): progressReset (R16 progress fell before the verdict record; 41 of 477 held readings with a verdict): rows label the 118 / 119 numbers 'first 30-s window' and the verdict / HRV bytes 'last 30 s before the verdict', a 'Two windows' row says why, mixesWindows names the trust / decode rows that would mix them; measure() compares 118 with our beats only over the 118 window (B to B + 29.1 s, or the first 30 records from the first quality > 0 record when B is unknown). (T2 audit) HRV_RULE, the one strap-HRV text the report, StrapDecode, StrapTrust, MetricMeaning and the live card use. (V1 audit) the labels are always on (the 118 window and the verdict window differ even without a reset); our numbers over the 118 window [max(B, 6100), 30289) ms on the lead-on clock (S5; no B: 6.1-30.3 s).
// FILE VERSION 0.109.0 (3 Dec 2026, X7): compute() also measures our beats in the strap's window on its lead-on clock (StrapDecode.window, A604.5); the amplitude window and our n1 anchor on it (n1 = our beats from B to 30289 ms, was B + 5.49 s to 36.21 s); result names for 3 / 4 / 5 (seen in the corpus, A603.2); the N / n1 / n2, E / C / D and HRV rows say what is now decoded (A604.6, A605.1, A605.5) instead of OPEN.
// FILE VERSION 0.39.0 (3 Nov 2026): the strap's own beat analysis (events 118 / 119, R16 bytes 23 and 29-30) beside our numbers, and the verdict check
// (SNR, max-amplitude ratio, dominant-template share). Decode log sections 102.1-102.3. The maths is pure Java so it can be tested off the phone.

import android.content.Context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class StrapBeatCheck {
    private StrapBeatCheck() {}

    static final int FS = 500;
    /** The first live sample is 1.01 s after the stored-record start (decode log 50.4 / 102.1). */
    static final int ANCHOR_SAMPLES = 0;      // 0.40.0: B counts from the start of the first record with samples (4 Nov data); 0.39.0 added 505 (1.01 s) too much
    /** The strap's amplitude statistics stop about 29.1 s after B (N rule, 102.1). */
    static final double WINDOW_S = 29.1;

    // was: static final class Ev118 { long ts; long a, b; int c, d, e; long n, n1, n2; boolean noBeats; }      // 0.147.0 M3 (was)
    static final class Ev118 { long ts; long a, b; int c, d, e; long n, n1, n2; boolean noBeats;      // 0.147.0 M3
        int b1 = -1, secs = -1, end = -1;      // 0.147.0 M3: byte 1 (1 = stopped early), byte 3 (seconds of the 30-s window done), byte 39 (2 complete, 0 stopped, 3 failed; -1 = a payload without it)
        boolean done() { return end == 2 || end < 0; }      // 0.147.0 M3: a complete window (or an older short payload)
        boolean stopped() { return end == 0; }      // 0.147.0 M3
        boolean failed() { return end == 3; }      // 0.147.0 M3
        boolean sentinelE() { return e == 0x7FFF || e == 0x8000 || e == 0xFFFF; }      // 0.147.0 M3: placeholders, not microvolts (stopped 0x8000, failed / no beats 0x7FFF)
        boolean ampOk() { return done() && !noBeats && !sentinelE() && e > 0 && n > 0; }      // 0.147.0 M3: E / C / D and their ratios may be shown
        boolean ampReal147() { return done() && !noBeats && !sentinelE() && e > 0; }      // 0.147.0 M3: FINAL (SMOKE-2 S-1): a real E (not 7FFF / 8000 / FFFF) of a complete window, whatever N: C / D / E shown and used by the trust check (a window with N = 0 still sent real amplitudes: 4 / 4 held within 1 % of ours)
        String endText() { return stopped() ? "stopped after " + Math.max(0, secs) + " s of its 30-s window, before it finished (no beat count or amplitude)" : failed() ? "failed: no contact run long enough to start its window (no beat count or amplitude)" : ""; }      // 0.147.0 M3
    }      // 0.147.0 M3
    // 0.147.0 FINALS1 begin
    /** FINAL (SMOKE-2 S-1): the amplitude row's note for a real E from a window whose N is 0 ("" otherwise). N = 0 means no early beat-gap median, so the window count (N / n1 / n2) is not
     *  usable; its amplitudes are real (held: 4 / 4 with n2 = n1 - 1 within 1 % of ours; whether N = 0 amplitudes can always be trusted is OPEN). Pure. */
    static String nNote147(Ev118 e) { return e != null && e.n <= 0 ? "; not used for the window count: N = 0 (no early beat-gap median)" : ""; }
    /** FINAL S-1: the amplitude row without a real E: 'placeholders' only when E is 7FFF / 8000 / FFFF, else 'none' with the E sent. Pure. */
    static String noAmp147(Ev118 e) { return e == null ? "none" : e.sentinelE() ? "none: the strap sent placeholders, not amplitudes" : "none: no amplitude in this window (E " + e.e + ")"; }
    // 0.147.0 FINALS1 end
    static final class Ev119 { long ts; long n, n1, n2; double q0, q1, q2, q3; }

    static final class Result {
        Ev118 e118; Ev119 e119;
        int strapRmssd = -1, strapResult;
        boolean windowFromB;                      // true = our numbers use the strap's own window (B to B + 29.1 s)
        int beats;                                 // our beats used
        int ourN1 = -1;                            // 0.42.3: our beats in the strap's n1 window, B + 5.49 s to 36.21 s after the first sample (decode log 111.2, 113.5); -1 = reading too short
        double ourMedianUv = Double.NaN, ourMaxUv = Double.NaN, ourMinUv = Double.NaN;
        double maxRatio = Double.NaN;              // max per-beat amplitude / median
        double templateShare = Double.NaN;         // beats correlating > 0.9 with the median beat
        double snrDb = Double.NaN;                 // 5-25 Hz over 40-100 Hz, RMS ratio in dB
        /** 0.109.0 (X7-7): our beats and measures in the strap's own window, on its lead-on clock (StrapDecode); null before compute(). */
        StrapDecode.Win win;
        String hrvSrc = ""; boolean hrvEarly;      // 0.147.0 S3 / K7: where the shown strap HRV came from (StrapDecode.hrvSource), and an early beat of ours inside its window
        boolean progReset, windowFirst30, window118;      // 0.147.0 V1 (window118: our numbers over [max(B, 6100), 30289) ms on the strap's lead-on clock): R16 progress fell before the verdict (118 / 119 = the first 30-s window, the verdict / HR / HRV bytes = the last 30 s before it); our numbers over the first window from the first quality > 0 record (B unknown)
    }

    // ------------------------------------------------------------------ events (pure parse)

    static Ev118 parse118(long ts, byte[] in) {
        if (in == null || in.length < 31 || in[0] != 2) return null;
        Ev118 e = new Ev118(); e.ts = ts;
        e.a = StrapEvents.u32(in, 5); e.b = StrapEvents.u32(in, 9);
        e.c = StrapEvents.u16(in, 13); e.d = StrapEvents.u16(in, 15); e.e = StrapEvents.u16(in, 17);
        e.n = StrapEvents.u32(in, 19); e.n1 = StrapEvents.u32(in, 23); e.n2 = StrapEvents.u32(in, 27);
        e.noBeats = e.a == 0xFFFFFFFFL && e.b == 0xFFFFFFFFL;
        e.b1 = in[1] & 0xff; e.secs = in[3] & 0xff; if (in.length >= 40) e.end = in[39] & 0xff;      // 0.147.0 M3: end state (ECGX D1)
        return e;
    }

    static Ev119 parse119(long ts, byte[] in) {
        if (in == null || in.length < 37 || in[0] != 1) return null;
        Ev119 e = new Ev119(); e.ts = ts;
        e.n = StrapEvents.u32(in, 1); e.n1 = StrapEvents.u32(in, 5); e.n2 = StrapEvents.u32(in, 9);
        e.q0 = StrapEvents.f32(in, 21); e.q1 = StrapEvents.f32(in, 25); e.q2 = StrapEvents.f32(in, 29); e.q3 = StrapEvents.f32(in, 33);
        return e;
    }

    // ------------------------------------------------------------------ entry (reads the events; never throws)

    static Result compute(Context c, EcgR16Analyzer.Strip s) {
        EcgR16Analyzer.Result a = EcgR16Analyzer.lastResult;
        // was: return compute(c, s, a != null && a.inverted);      // 0.147.0 K7 (was)
        Result r = compute(c, s, a != null && a.inverted); try { r.hrvEarly = StrapDecode.earlyInHrvWindow(s, a); } catch (Throwable ignored) { } return r;      // 0.147.0 K7
    }

    /** 0.109.0 (X7-7): inverted = the lead's R points down (the strap's fiducial sits after the apex instead of before it). */
    static Result compute(Context c, EcgR16Analyzer.Strip s, boolean inverted) {
        Result r = new Result();
        if (s == null) return r;
        // was: r.strapRmssd = s.strapRmssd; r.strapResult = s.strapResult;      // 0.147.0 V1 (was)
        r.strapRmssd = s.strapRmssd; r.strapResult = s.strapResult; try { r.progReset = progressReset(s); } catch (Throwable ignored) { }      // 0.147.0 V1: progress reset before the verdict
        try { r.hrvSrc = StrapDecode.hrvSource(StrapDecode.hrvPick(s)); } catch (Throwable ignored) { }      // 0.147.0 S3
        try {
            if (c != null && s.startUnix > 0) {
                long secs = s.rawUv.length / FS;
                long from = s.startUnix, to = s.startUnix + secs + 120;
                for (StrapEvents.Raw e : StrapEvents.raw(c, 118, from, to, 20)) { Ev118 p = parse118(e.ts, e.in); if (p != null) { r.e118 = p; break; } }
                if (r.e118 != null) {
                    for (StrapEvents.Raw e : StrapEvents.raw(c, 119, r.e118.ts - 2, r.e118.ts + 2, 5)) { Ev119 p = parse119(e.ts, e.in); if (p != null) { r.e119 = p; break; } }
                } else {
                    for (StrapEvents.Raw e : StrapEvents.raw(c, 119, from, to, 20)) { Ev119 p = parse119(e.ts, e.in); if (p != null) { r.e119 = p; break; } }
                }
            }
        } catch (Throwable ignored) { }
        try { r.win = StrapDecode.window(s, r.e118, inverted); } catch (Throwable ignored) { }      // 0.109.0 (X7-7): before measure(), which anchors on it
        try { measure(r, s); } catch (Throwable ignored) { }
        return r;
    }

    // ------------------------------------------------------------------ our side (pure)

    static void measure(Result r, EcgR16Analyzer.Strip s) {
        double[] raw = s.rawUv;
        int n = raw.length;
        if (n < FS || s.beats.length == 0) return;
        int w0 = 0, w1 = n;
        if (r.e118 != null && !r.e118.noBeats && r.e118.b < 120000L) {
            int wb = r.win != null && r.win.c >= 1 ? StrapDecode.stripIdx(s, Math.round(StrapDecode.streamAt(r.e118.b, r.win.c))) : -1;      // 0.109.0 (X7-7): B on the strap's lead-on clock (A604.5)
            w0 = wb >= 0 ? wb : s.firstSampleIdx + ANCHOR_SAMPLES + (int) (r.e118.b / 2);
            w1 = Math.min(n, w0 + (int) Math.round(WINDOW_S * FS));
            if (r.win != null && r.win.c >= 1) { int a0 = StrapDecode.stripIdx(s, Math.round(StrapDecode.streamAt(Math.max(r.e118.b, StrapDecode.E_START_MS), r.win.c))), a1 = StrapDecode.stripIdx(s, Math.round(StrapDecode.streamAt(StrapDecode.n1EndMs(r.win.c), r.win.c))); if (a0 >= 0 && a1 > a0) { w0 = a0; w1 = Math.min(n, a1); r.window118 = true; } }      // 0.147.0 V1 (S5): the strap's 118 window [max(B, 6100), 30289) ms on its lead-on clock (was B to B + 29.1 s, which runs to about 36 s)
            r.windowFromB = true;
            if (r.win != null && r.win.ok) r.ourN1 = r.win.n1;      // 0.109.0: our beats in [B, 30289) on its clock (was B + 5.49 s to 36.21 s, decode log 111.2)
        }
        if (!r.windowFromB && r.e118 != null) { int a0 = r.win != null && r.win.c >= 1 ? StrapDecode.stripIdx(s, Math.round(StrapDecode.streamAt(StrapDecode.E_START_MS, r.win.c))) : -1, a1 = r.win != null && r.win.c >= 1 ? StrapDecode.stripIdx(s, Math.round(StrapDecode.streamAt(StrapDecode.n1EndMs(r.win.c), r.win.c))) : -1;      // 0.147.0 V1: no B: the 118 window 6.1-30.3 s on its lead-on clock
            if (a0 >= 0 && a1 > a0) { w0 = a0; w1 = Math.min(n, a1); r.window118 = true; } else { int[] fw = firstWindow(s.recQ, n); if (fw != null) { w0 = fw[0]; w1 = fw[1]; r.windowFirst30 = true; } } }      // 0.147.0 V1: else the first 30 records from the first quality > 0 record
        double[] wide = runs(raw, ProDsp.bandPass(0.5, 100, FS), null);
        double[] sig = runs(raw, ProDsp.bandPass(5, 25, FS), null);
        double[] hf = runs(raw, ProDsp.bandPass(40, 100, FS), new double[][] { ProDsp.notch(50, 30, FS) });

        List<Double> amps = new ArrayList<>();
        List<double[]> beats = new ArrayList<>();
        final int pre = 20, post = 15, tPre = 100, tPost = 200;             // -40..+30 ms; template -200..+400 ms
        for (int b : s.beats) {
            if (b < w0 - 10 || b >= w1) continue;
            if (b - tPre < 0 || b + tPost >= n) continue;
            double mx = -1e18, mn = 1e18; boolean ok = true;
            for (int k = b - pre; k <= b + post; k++) { double v = wide[k]; if (Double.isNaN(v)) { ok = false; break; } mx = Math.max(mx, v); mn = Math.min(mn, v); }
            if (!ok) continue;
            amps.add(mx - mn);
            double[] t = new double[tPre + tPost + 1]; boolean tok = true;
            for (int k = 0; k < t.length; k++) { t[k] = wide[b - tPre + k]; if (Double.isNaN(t[k])) { tok = false; break; } }
            if (tok) beats.add(t);
        }
        r.beats = amps.size();
        if (amps.size() >= 3) {
            double[] a = new double[amps.size()]; for (int i = 0; i < a.length; i++) a[i] = amps.get(i);
            double[] srt = a.clone(); Arrays.sort(srt);
            r.ourMedianUv = ProDsp.median(a); r.ourMaxUv = srt[srt.length - 1]; r.ourMinUv = srt[0];
            r.maxRatio = r.ourMaxUv / r.ourMedianUv;
        }
        if (beats.size() >= 3) {
            int len = beats.get(0).length; double[] med = new double[len]; double[] col = new double[beats.size()];
            for (int k = 0; k < len; k++) { for (int i = 0; i < col.length; i++) col[i] = beats.get(i)[k]; med[k] = ProDsp.median(col); }
            int good = 0; for (double[] t : beats) if (ProDsp.corr(t, med) > 0.9) good++;
            r.templateShare = good / (double) beats.size();
        }
        double ss = 0, sh = 0; int cnt = 0;
        for (int k = Math.max(0, w0); k < w1; k++) { if (Double.isNaN(sig[k]) || Double.isNaN(hf[k])) continue; ss += sig[k] * sig[k]; sh += hf[k] * hf[k]; cnt++; }
        if (cnt >= FS && sh > 0) r.snrDb = 10 * Math.log10(ss / sh);
    }

    /** Zero-phase filter over each unbroken run of at least one second; NaN elsewhere. */
    static double[] runs(double[] x, double[][] chain, double[][] extra) {
        int n = x.length; double[] y = new double[n]; Arrays.fill(y, Double.NaN);
        int i = 0;
        while (i < n) {
            if (Double.isNaN(x[i])) { i++; continue; }
            int j = i; while (j < n && !Double.isNaN(x[j])) j++;
            if (j - i >= FS) {
                double[] seg = Arrays.copyOfRange(x, i, j);
                double[] z = extra == null ? ProDsp.filtfilt(seg, chain) : ProDsp.filtfilt(seg, chain, extra);
                System.arraycopy(z, 0, y, i, z.length);
            }
            i = j;
        }
        return y;
    }

    // ------------------------------------------------------------------ text (pure)

    static String resultName(int code) {
        switch (code) {
            case 0: return "no verdict yet";
            case 1: return "1 sinus rhythm";
            case 2: return "2 unreadable";
            case 6: return "6 inconclusive";
            // was: case 3: return "3 low heart rate (under 50 bpm; never seen on his heart)";      // 0.147.0 C2 (was)
            case 3: return "3 low heart rate (under 50 bpm; never seen on your heart)";      // 0.147.0 C2: second person
            case 4: return "4 possible AFib (seen on AF replays and irregular runs)";
            // was: case 5: return "5 high heart rate, no AFib (100 bpm or more)";      // 0.147.0 TN (was)
            case 5: return "5 high heart rate (readable)";      // 0.147.0 TN: the one result-5 label
            default: return String.valueOf(code);
        }
    }

    static String templateWord(double share) {
        if (Double.isNaN(share)) return "";
        return share >= 0.85 ? "like readings the strap called sinus (about 0.9+)" : share >= 0.4 ? "like readings the strap called inconclusive (about 0.6)" : "like readings the strap called unreadable (about 0.2)";
    }

    // 0.147.0 V1 begin
    static final String FIRST_WIN = "first 30-s window", LAST_WIN = "last 30 s before the verdict";
    /** Labels of trust / decode rows that lay the strap's verdict-window numbers (heart-rate byte) beside its first-window ones (118 B to B + 29 s): left out after a progress reset. */
    static final String[] MIXED = { "Strap heart rate vs your pulse", "Your pulse at the wrist (optical)", "Heart rate its way" };
    static final String VERDICT_WINDOW = "the last 30 s before the verdict (events 118 / 119 cover its first 30-s window from first contact; the two differ in time)";      // 0.147.0 V1 (audit)
    /** The plain sentence for a reading whose progress reset before the verdict. */
    static final String TWO_WINDOWS = "the strap's progress reset during this reading, so events 118 / 119 describe its first 30-s window (from first contact; a reset does not restart it) and the verdict, heart-rate byte and HRV bytes the last 30 s before the verdict. The two are never compared in one line here.";

    /** 0.147.0 V1 (s146.6): true when the R16 progress byte FELL before the strap's verdict record (StrapTrust.verdictRun's j): records without samples (count <= 0) skipped, progress 255 (state 0)
     *  counted as 0, a fall from a progress above 0. Then events 118 / 119 are the FIRST 30-s window (it starts at the first record with quality > 0 and is not reset, ECGSESS 19 Dec) while the
     *  verdict, heart-rate byte and HRV bytes come from the LAST 30 s before the verdict. Held R16 history (626 readings): 41 of the 477 with a verdict. Pure. */
    static boolean progressReset(int[] prog, int[] res, int[] count) {
        int[] run = StrapTrust.verdictRun(prog, res);
        if (run == null || prog == null) return false;
        int prev = -1;
        for (int k = 0; k <= run[1] && k < prog.length; k++) {
            if (count != null && (k >= count.length || count[k] <= 0)) continue;
            int p = prog[k] == 255 ? 0 : prog[k];
            if (prev > 0 && p < prev) return true;
            prev = p;
        }
        return false;
    }
    static boolean progressReset(EcgR16Analyzer.Strip s) { return s != null && progressReset(s.recProg, s.recRes, s.recCount); }
    /** The 118 window as strip sample indices {w0, w1}: records [q0, q0 + 30) from the first record with quality > 0 (strip index = record x 500); null when none. */
    static int[] firstWindow(int[] recQ, int n) {
        if (recQ == null) return null;
        for (int k = 0; k < recQ.length; k++) if (recQ[k] > 0) { int w0 = k * FS, w1 = Math.min(n, (k + 30) * FS); return w0 < w1 ? new int[] { w0, w1 } : null; }
        return null;
    }
    /** A row label with its window (first = a 118 / 119 number, else the verdict / HR / HRV bytes): always (the 118 window is [B, 30289) ms, the verdict the last 30 frames before it). */
    static String lab(String label, Result r, boolean first) { return r != null ? label + ", " + (first ? FIRST_WIN : LAST_WIN) : label; }      // audit V1: the two windows differ even without a reset: every strap number is labelled by its window
    /** True for a trust / decode row that would mix the two windows on this reading (left out). */
    static boolean mixesWindows(Result r, String label) { if (r == null || !r.progReset || label == null) return false; for (String m : MIXED) if (label.startsWith(m)) return true; return false; }
    // 0.147.0 V1 end
    /** Rows {label, value} for the report. */
    static List<String[]> rows(Result r) { return rows(r, null); }

    /** 0.109.0 (X7b-6, B4 step 6b): tv = the reading's StrapTrust verdict (may be null): the strap HRV row says 'less reliable' when tv.showOurHrv. */
    static final boolean HRV_LESS_RELIABLE_NOTE = true;
    static final String HRV_CHEST_NOTE = "; agrees with a chest strap within about 1 ms on clean readings";      // 0.147.0 T2 (s146.1): on the strap HRV line
    /** 0.147.0 T2 (ECGH10B 1; the older adjacent-pair rule from B is superseded everywhere): the strap HRV in words. */      // 0.147.0 T2
    static final String HRV_RULE = "the RMSSD of the last 31 beat intervals the strap kept, rounded; a new value every 15 beats; the first after about 31 beats; it agrees with a chest strap within about 1 ms on clean readings";      // 0.147.0 T2

    static List<String[]> rows(Result r, StrapTrust.Verdict tv) {
        List<String[]> o = new ArrayList<>();
        Locale L = Locale.UK;
        if (r.progReset) o.add(new String[] { "Two windows", Character.toUpperCase(TWO_WINDOWS.charAt(0)) + TWO_WINDOWS.substring(1) });      // 0.147.0 V1
        // was: o.add(new String[] { "Strap result (byte 23)", resultName(r.strapResult) });      // 0.147.0 V1 (was)
        o.add(new String[] { lab("Strap result (byte 23)", r, false), resultName(r.strapResult) });      // 0.147.0 V1: the verdict window after a progress reset
        // was: if (r.e118 == null) o.add(new String[] { "Event 118", "not received (reading shorter than the strap's 30 s window, or the app was not connected when it arrived)" });      // 0.147.0 V1 (was)
        // was: if (r.e118 == null) o.add(new String[] { lab("Event 118", r, true), "not received (reading shorter than the strap's 30 s window, or the app was not connected when it arrived)" });      // 0.147.0 V1
        if (r.e118 == null) o.add(new String[] { lab("Event 118", r, true), "not received: the strap sends it at every stop, so the app was not connected then, or it is not pulled yet" });      // 0.147.0 M3 (AUDIT-DECODE S7)
        else if (!r.e118.done()) o.add(new String[] { lab("Event 118", r, true), r.e118.endText() });      // 0.147.0 M3: stopped / failed window (ECGX D1)
        // was: else if (r.e118.noBeats) o.add(new String[] { "Event 118", "strap found no beats (A = B = FFFFFFFF, N = " + r.e118.n + ")" });      // 0.147.0 V1 (was)
        else if (r.e118.noBeats) o.add(new String[] { lab("Event 118", r, true), "strap found no beats (A = B = FFFFFFFF, N = " + r.e118.n + ")" });      // 0.147.0 V1
        else {
            // was: o.add(new String[] { "Strap beats N / n1 / n2", r.e118.n + " / " + r.e118.n1 + " / " + r.e118.n2 + "  (N = 30000 / the median of about 15 early beat gaps, n1 = its beats from B to 30.3 s; n2 = the intervals it accepted, a drop rule)" });      // 0.147.0 V1 (was)
            o.add(new String[] { lab("Strap beats N / n1 / n2", r, true), r.e118.n + " / " + r.e118.n1 + " / " + r.e118.n2 + "  (N likely 30000 / the median of about 15 early beat gaps, n1 = its beats from B to 30.3 s; n2 = the intervals it accepted, a drop rule)" });      // 0.147.0 V1 / C3: N rule INFERRED (likely)
            // was: o.add(new String[] { "Strap amplitude E / C / D", r.e118.e + " / " + r.e118.c + " / " + r.e118.d + " uV  (mean / smallest / largest beat)" + (r.e118.e > 0 ? String.format(L, "  C / E = %.2f%s", r.e118.c / (double) r.e118.e, r.e118.c < StrapTrust.CE_EXTRA * r.e118.e ? ": C / E under 0.85 = extra or misplaced strap detections (23 of 30, false 2 of 19)" : "") : "") });      // 0.147.0 V1 (was)
            // was: o.add(new String[] { lab("Strap amplitude E / C / D", r, true), r.e118.e + " / " + r.e118.c + " / " + r.e118.d + " uV  (mean / smallest / largest beat)" + (r.e118.e > 0 ? String.format(L, "  C / E = %.2f%s", r.e118.c / (double) r.e118.e, r.e118.c < StrapTrust.CE_EXTRA * r.e118.e ? ": C / E under 0.85 = extra or misplaced strap detections (23 of 30, false 2 of 19)" : "") : "") });      // 0.147.0 V1
            if (r.e118.ampReal147()) o.add(new String[] { lab("Strap amplitude E / C / D", r, true), r.e118.e + " / " + r.e118.c + " / " + r.e118.d + " uV  (typical / smallest / largest beat; E is the median in the settled decode)" + String.format(L, "  C / E = %.2f%s", r.e118.c / (double) r.e118.e, r.e118.c < StrapTrust.CE_EXTRA * r.e118.e ? ": C / E under 0.85 = extra or misplaced strap detections (23 of 30, false 2 of 19)" : "") + nNote147(r.e118) });      // 0.147.0 M3: only from a complete window with a real E (S4: typical = median); FINAL S-1: whatever N
            else o.add(new String[] { lab("Strap amplitude E / C / D", r, true), noAmp147(r.e118) });      // 0.147.0 M3; FINAL S-1: 'placeholders' only for E 7FFF / 8000 / FFFF
        }
        if (!Double.isNaN(r.ourMedianUv))
            o.add(new String[] { "Ours, 0.5-100 Hz, -40..+30 ms", String.format(L, "median %.0f uV, min %.0f, max %.0f (%d beats, %s)%s", r.ourMedianUv, r.ourMinUv, r.ourMaxUv, r.beats,
                    // was: r.windowFromB ? "B to B + 29.1 s" : "whole reading",      // 0.147.0 V1 (was)
                    r.window118 ? "the strap's 118 window, 6.1-30.3 s of its clock" : r.windowFromB ? "B to B + 29.1 s" : r.windowFirst30 ? "the strap's first 30-s window" : "whole reading",      // 0.147.0 V1
                    // was: r.e118 != null && !r.e118.noBeats && r.e118.e > 0 ? String.format(L, "; E / ours = %.2f (1.02-1.03 on 34 readings)", r.e118.e / r.ourMedianUv) : "") });      // 0.147.0 M3 (was)
                    r.e118 != null && r.e118.ampReal147() ? String.format(L, "; E / ours = %.2f (about 1.03 on 96 readings)", r.e118.e / r.ourMedianUv) : "") });      // 0.147.0 M3: no ratio on a placeholder E (C9: count updated, ECGH10 2); FINAL S-1: a real E whatever N
        // was: o.add(new String[] { "Strap HRV (bytes 29-30, RMSSD)", r.strapRmssd > 0 ? r.strapRmssd + " ms" + (HRV_LESS_RELIABLE_NOTE && tv != null && tv.showOurHrv ? " (less reliable on this reading: see the trust check)" : "") : "not released (65535; why: see below)" });      // 0.147.0 T2 (was)
        // was: o.add(new String[] { lab("Strap HRV (bytes 29-30, RMSSD)", r, false), r.strapRmssd > 0 ? r.strapRmssd + " ms" + HRV_CHEST_NOTE + (HRV_LESS_RELIABLE_NOTE && tv != null && tv.showOurHrv ? " (less reliable on this reading: see the trust check)" : "") : "not released (65535; why: see below)" });      // 0.147.0 T2
        o.add(new String[] { lab("Strap HRV (bytes 29-30, RMSSD)", r, false), r.strapRmssd > 0 ? r.strapRmssd + " ms" + HRV_CHEST_NOTE + (r.hrvSrc.isEmpty() ? "" : "; " + r.hrvSrc) + (r.hrvEarly ? "; " + StrapDecode.K7_NOTE : "") + (HRV_LESS_RELIABLE_NOTE && tv != null && tv.showOurHrv ? " (less reliable on this reading: see the trust check)" : "") : r.hrvSrc.isEmpty() ? "not released (65535; why: see below)" : r.hrvSrc });      // 0.147.0 S3 / K7: its source; one story on a result 2
        // was: if (r.e119 != null) o.add(new String[] { "Event 119 quality 3 share", String.format(L, "%.1f %% of the first 30 s (normal about 67-73 %%)", r.e119.q3) });      // 0.147.0 V1 (was)
        if (r.e119 != null) o.add(new String[] { lab("Event 119 quality 3 share", r, true), String.format(L, "%.1f %% of the first 30 s (normal about 67-73 %%)", r.e119.q3) });      // 0.147.0 V1
        return o;
    }

    /** Rows {label, value} for the verdict check. */
    static List<String[]> checkRows(Result r) {
        List<String[]> o = new ArrayList<>();
        Locale L = Locale.UK;
        if (!Double.isNaN(r.snrDb)) o.add(new String[] { "Our SNR", String.format(L, "%.1f dB (5-25 Hz over 40-100 Hz, 50 Hz notched); lower = noisier", r.snrDb) });
        if (!Double.isNaN(r.maxRatio)) o.add(new String[] { "Max-amplitude ratio", String.format(L, "%.2f%s", r.maxRatio, r.maxRatio >= 1.25 ? "  FLAG: at or above about 1.25, where the strap tends to say inconclusive (6)" : "  (below the 1.25 flag)") });
        if (!Double.isNaN(r.templateShare)) o.add(new String[] { "Dominant-template share", String.format(L, "%.2f, %s", r.templateShare, templateWord(r.templateShare)) });
        if (o.isEmpty()) o.add(new String[] { "Verdict check", "too few clean beats to check" });
        return o;
    }
}
