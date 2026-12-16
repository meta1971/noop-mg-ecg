package com.noop.mgecg;

import java.util.Locale;

// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141 F1 / F2 / N1 / N7 (this file was never released, so it is edited directly; the 0.141.0 BREATHV2 file is git ee6a34c).
//   F1, KNOWN LIMIT, NOT A GATE: live breathing has NO stillness or quality test. The live type-40 R-R words carry no b33 / b108 (so no SleepNight.rrGateOk as by day and night), and
//   nothing here knows whether you move, talk or work; MainActivity turns the realtime heart rate on once per link (again after 10 min with nothing live), so the ring is fed all day. A live
//   number can therefore show while you move. MEASURED on noise-only beats (no breathing in them: heart rate a random walk between 67 and 133 bpm in 15-ms steps plus 25-ms beat
//   noise; 40 runs x 20 min, 4800 ticks; the review's probe P2, re-created as LiveBreathRollingTest 10 and pinned there): the fusion was valid in 9.0 % of the 10-s ticks and a value
//   was SHOWN (smoothed) in 18.1 %, at plausible rates (11.7-23.3 a minute). The words say so instead of claiming a gate: NEEDS / reason() 'needs 1 minute of steady beats; only
//   meaningful while you keep still', and DayBreath.HOW 'Live cannot tell whether you are moving: a live number while you move, talk or work is not your breathing.' A stillness
//   proxy for live would be a later choice (not validated; to be checked on MG_breath164 first).
//   F2: kvText (the HEART RATE NOW row) says '13 a minute (estimate; not yet checked on you)' (UNCHECKED). N1: a phone clock that goes back (over 5 s behind the newest beat, or
//   behind the last tick, which also covers an empty ring) now also clears the throttle and the kept result (lastTryMs / estAtMs = Long.MIN_VALUE / 4, have = false, est = null), so
//   values come back at once instead of after the jump's length. N7: BreathEst.liveWindow (the 0.141.0 DAYLIVE helper) is not used by the app since BREATHV2; it stays in BreathEst,
//   which is SHA-pinned (SleepPolishTest, NightBreathFuseTest) and not touched here.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) the live value by the B164 PhysioNet benchmark's winner for live use (bench report 7c; real respiration reference):
// BreathEst.liveFusion = fusionB on the trailing WINDOW_S = 60 s of beats (median of specF2, AR pole and count; valid only when all three are present and within 2 a minute),
// worked out every STEP_S = 10 s. CADENCE AND ITS SOURCE: 10 s is the cadence the benchmark scored (summarize.py T4: one 60-s window every 10 s, pandas rolling(3) median);
// est2 found BreathEst.LiveSmoother equal to that rolling median bit for bit at 10 s, while a 5-s cadence was never scored (coordinator, 16 Dec). The SHOWN value = BreathEst.LiveSmoother:
// the median of the last 3 valid values, each held at most 30 s (SMOOTH_HOLD_S); no value -> a dash. The 0.2 / 0.8 smoothing and the peak-ratio > 8 rule of 0.141.0 DAYLIVE are
// gone (the fusion's own gate replaces them). On PhysioNet at rest (ECG beats, est2_report.md, Java = benchmark): each 60-s value within 1 a minute of the breathing sensor in
// 87.0 % of the windows it shows (coverage 57.2 %); the SMOOTHED value, which is what the screen shows, in 82.8 % (coverage 69.5 %): LIVE_CHECK gives the shown value's 83 %.
// NOT YET CHECKED against a chest breathing sensor on him. The live filter is one-sided (no future beats: the newest beats' 11-beat filter sees only earlier ones; the benchmark's
// live numbers used two-sided filtering, INFERRED small). window4 needs time-ordered beats: the ring keeps them in order. Replaces the 0.141.0 DAYLIVE 300-s optical window (git 4e9b826).
// FILE VERSION 0.141.0 (15 Dec 2026): NEW (DAYLIVE). LIVE breathing rate from the strap's realtime beat intervals (his word 21:19 'Why isn't breathing rate calculated during the day or live?').
// LiveHr.onRealtimeFrame (type-40 frames, R-R words in ms; live R-R = stored R-R in 99.98 %) hands each frame's intervals here: a bounded, thread-safe ring of {phone time s, rr ms}
// over the last KEEP_MS (WINDOW_S + 60 s), at most CAP beats. Beat time = the frame's phone time + slot index x 0.01 s (SleepNight's convention for the stored records, so live and
// day / night agree); 300-2000 ms only, as SleepNight. Never writes to the strap, adds no BLE traffic, stores nothing (memory only, gone when the app stops). Pure Java (no Android);
// tested off the phone (LiveBreathRollingTest).
final class LiveBreathRolling {
    static final int WINDOW_S = BreathEst.LIVE_W;         // 60 s: the window liveFusion works on (bench report 7c)
    static final int STEP_S = 10;                         // one estimate every 10 s: the benchmark's scored cadence (see the header)
    static final long KEEP_MS = (WINDOW_S + 60) * 1000L;  // the ring keeps the window plus a minute (the 11-beat filter and the 6-s gap rule look a little before the window)
    static final int CAP = 4096;                          // and never more than this many beats (120 s at 250 bpm is 500)
    /** What the live value was checked against (screens; est2_report: live fusionB 60 s through LiveSmoother, PhysioNet awake at rest, 82.8 % within 1 a minute when shown). */
    static final String LIVE_CHECK = "not yet checked against a chest breathing sensor on you; on public recordings at rest 83 % within 1 a minute when shown";
    static final long EVERY_MS = STEP_S * 1000L;

    /** The one ring the app uses (fed by LiveHr.onRealtimeFrame), with WINDOW_S and STEP_S. */
    static final LiveBreathRolling LIVE = new LiveBreathRolling();

    final int windowS, stepS;                             // this ring's window and step (LIVE: WINDOW_S, STEP_S; other values only in tests)
    final long keepMs, everyMs;

    LiveBreathRolling() { this(WINDOW_S, STEP_S); }
    LiveBreathRolling(int windowS, int stepS) {
        this.windowS = Math.max(10, windowS); this.stepS = Math.max(1, stepS);
        this.keepMs = (this.windowS + 60) * 1000L; this.everyMs = this.stepS * 1000L;
    }

    private final double[] bt = new double[CAP];         // beat time, phone seconds
    private final short[] bv = new short[CAP];           // interval, ms
    private int head, size;                               // ring: oldest at head
    private long lastTryMs = Long.MIN_VALUE / 4;
    private BreathEst.Fusion est;                         // the latest fusion (null = the last window did not qualify)
    private long estAtMs = Long.MIN_VALUE / 4;            // when it was worked out (phone ms)
    private boolean have;                                 // a result has been kept at least once
    private final BreathEst.LiveSmoother smoother = new BreathEst.LiveSmoother();      // the shown value: median of the last 3 valid values, each held <= 30 s

    private double newestT() { return bt[(head + size - 1) % CAP]; }

    private void dropOld(long nowMs) {
        double lim = nowMs / 1000.0 - keepMs / 1000.0;
        while (size > 0 && bt[head] < lim) { head = (head + 1) % CAP; size--; }
    }

    /** Start again: the ring, the smoother, the throttle and the kept result (a phone clock that went back). */
    private void restart() {
        head = 0; size = 0; smoother.reset();
        lastTryMs = Long.MIN_VALUE / 4; estAtMs = Long.MIN_VALUE / 4; have = false; est = null;
    }

    /** One frame's intervals (ms, in frame order) received at phoneMs. Values outside 300-2000 ms are left out. Never throws. */
    synchronized void add(long phoneMs, int[] rr) {
        if (rr == null) return;
        double t0 = phoneMs / 1000.0;
        if ((size > 0 && t0 < newestT() - 5.0) || phoneMs < lastTryMs - 5000L) restart();      // the phone's clock went back (behind the newest beat, or behind the last tick when the ring is empty): start again
        for (int k = 0; k < rr.length; k++) {
            int v = rr[k];
            if (!(v > 300 && v < 2000)) continue;
            double t = t0 + k * 0.01;
            if (size > 0 && t <= newestT()) t = newestT() + 0.001;          // keep time order (window4 needs it)
            if (size == CAP) { head = (head + 1) % CAP; size--; }
            int i = (head + size) % CAP;
            bt[i] = t; bv[i] = (short) v; size++;
        }
        dropOld(phoneMs);
    }

    /** At most every STEP_S: BreathEst.liveFusion over the WINDOW_S seconds before this second (end = the whole second), kept with its time and pushed into the smoother.
     *  Returns true when it ran. The estimator runs outside the lock. */
    boolean tick(long nowMs) {
        double[] t, v; int n; double end;
        synchronized (this) {
            if (nowMs - lastTryMs < everyMs) return false;
            lastTryMs = nowMs;
            dropOld(nowMs);
            end = Math.floorDiv(nowMs, 1000L);
            t = new double[size]; v = new double[size]; n = 0;
            for (int k = 0; k < size; k++) { int i = (head + k) % CAP; t[n] = bt[i]; v[n] = bv[i]; n++; }      // every kept beat, time order (window4 picks the window's)
        }
        BreathEst.Fusion f;
        try { f = windowS == BreathEst.LIVE_W ? BreathEst.liveFusion(t, v, n, end) : BreathEst.fusionWindow(t, v, n, end, windowS); } catch (Throwable ignored) { f = null; }
        keepResult(f, nowMs);
        return true;
    }

    /** add() and then tick(): what LiveHr calls for every realtime frame. */
    void onBeats(long phoneMs, int[] rr) { add(phoneMs, rr); tick(phoneMs); }

    /** Keeps a fusion (null = the window did not qualify) worked out at atMs, unless a newer one is kept already, and pushes it into the smoother (an invalid one adds nothing). */
    synchronized void keepResult(BreathEst.Fusion f, long atMs) {
        if (have && atMs < estAtMs) return;
        est = f; estAtMs = atMs; have = true;
        smoother.push(atMs / 1000.0, f);
    }

    /** The value to show now (the smoother's median of the last 3 valid values younger than 30 s), NaN for none. Reading it adds nothing to the smoother. */
    synchronized double shownValue(long nowMs) {
        if (!have || nowMs < estAtMs - 30_000L) return Double.NaN;
        return smoother.push(Math.max(nowMs, estAtMs) / 1000.0, Double.NaN);
    }

    /** The value to show as an estimate (perMin = shownValue; start = the window's start), or null: none yet, or none valid in the last 30 s. */
    synchronized BreathEst.Est shown(long nowMs) {
        double v = shownValue(nowMs);
        if (Double.isNaN(v)) return null;
        BreathEst.Est o = new BreathEst.Est();
        o.start = Math.floorDiv(estAtMs, 1000L) - windowS; o.perMin = v; o.ratio = Double.NaN; o.clear = true; o.src = BreathEst.SRC_OPTICAL;
        return o;
    }

    /** The latest fusion whatever it is (null = none or the window did not qualify), unsmoothed. */
    synchronized BreathEst.Fusion latest() { return est; }
    synchronized long latestAtMs() { return estAtMs; }
    synchronized int size() { return size; }
    /** True when the ring's beat times rise strictly from oldest to newest (tests). */
    synchronized boolean ordered() { for (int k = 1; k < size; k++) if (!(bt[(head + k) % CAP] > bt[(head + k - 1) % CAP])) return false; return true; }
    /** The oldest beat time in the ring (phone s), NaN when empty (tests). */
    synchronized double oldestT() { return size == 0 ? Double.NaN : bt[head]; }

    /** Seconds of beats in the ring up to nowMs (newest - oldest), 0 when it is empty or the newest beat is over 30 s old. */
    synchronized double spanS(long nowMs) {
        if (size == 0 || nowMs / 1000.0 - newestT() > 30.0) return 0;
        return newestT() - bt[head];
    }

    static String length(int s) { if (s % 60 != 0) return s + " seconds"; int m = s / 60; return m == 1 ? "1 minute" : m + " minutes"; }
    /** What a window of windowS seconds needs, and when the number means anything (there is no stillness test live: see the header). */
    static String needs(int windowS) { return "needs " + length(windowS) + " of steady beats; " + STILL_ONLY; }
    static final String STILL_ONLY = "only meaningful while you keep still";
    /** 'needs 1 minute of steady beats; only meaningful while you keep still' (the window's length). */
    static final String NEEDS = needs(WINDOW_S);
    /** After a shown live number (the HEART RATE NOW row): it is an estimate, not checked on him (review 141 F2; LIVE_CHECK has the public-recordings figure). */
    static final String UNCHECKED = "(estimate; not yet checked on you)";
    /** The Now card's row label: 'Breathing (live, last minute)'. */
    static final String LABEL = "Breathing (live, last " + (WINDOW_S == 60 ? "minute" : length(WINDOW_S)) + ")";
    /** The detail view's label: 'Live (last minute)'. */
    static final String DETAIL_LABEL = "Live (last " + (WINDOW_S == 60 ? "minute" : length(WINDOW_S)) + ")";

    /** Why there is no value: 'needs 1 minute of steady beats; only meaningful while you keep still' (this ring's window), with the seconds gathered so far while beats are
     *  arriving: 'needs 1 minute of steady beats (42 s so far); only meaningful while you keep still'. */
    String reason(long nowMs) {
        double sp = spanS(nowMs);
        if (sp > 0 && sp < windowS) return "needs " + length(windowS) + " of steady beats (" + (int) Math.floor(sp) + " s so far); " + STILL_ONLY;
        return needs(windowS);
    }

    /** The value side of the Now card's LABEL row: '13 a minute (estimate; not yet checked on you)', or a dash with the reason. */
    String kvText(long nowMs) {
        double v = shownValue(nowMs);
        return !Double.isNaN(v) ? String.format(Locale.UK, "%.0f a minute ", v) + UNCHECKED : "\u2014  (" + reason(nowMs) + ")";
    }
}
