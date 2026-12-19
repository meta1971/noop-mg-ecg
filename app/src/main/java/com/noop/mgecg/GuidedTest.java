package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW, item B9: the guided-test frame. A test = ordered steps on a minute plan (cue text, an action, an optional mark), timed
//   from the test start, from the previous step (a tap), from the strap's SLEEP entry or from a predicted SpO2 window; then two closing pulls (+2 and +10 min after the last
//   step or the capture's end) and the scorer (TestScore) after each. Actions: CUE, CAPTURE (81 rev 2 [02][u32 ms] with the strap's own timer; MOTION adds 106), PROBE
//   (WindowProbe / OpcodeReadProbe plans by name), PULL (optionally waiting for its end), MARK, WAIT_STATE (strap state 2 entry from pulled R18), WAIT_WINDOW (window T from
//   the entry), WAIT_TAP (the owner's button), PULL_EVERY (test-mode pull interval), METRO (TestSheet's metronome), STOP_CAPTURE. SLOT GUARD: a capture never covers a
//   predicted window unless it starts at T+2..28 s (SPO2V 4, 8 / 8) or the step says so on purpose (A5, A6 variant C). Resumable (state in Hooks.save 'run'); log
//   test_<id>_<start>.csv (step, planned / actual time, action, result) + GTEST_ key lines. Everything that touches the strap, the pulls, the alarms or MainActivity goes through
//   Hooks (wave 2). Copies A / B / C only: copy H never starts or advances a test. No strap command is built here except the 81 body helper (body81) for the host and tests.
//   FIX146 (review B1 / R6): the scorer's history and database reads (framesBetween / eventsBetween, TestScore) and the 'SpO2 now' card's compute run on the host's worker
//   (setWorker; inline when none, as in the tests); only the state update is synchronized, the sheet reads it on its next tick. (R3 / R1) pullEveryUntilMs: the latest time a
//   PULL_EVERY override may stand (planned end + 30 min); decode() re-arms the alarm after a restart (alarmMs 0) and skips a corrupt field instead of dropping the run.
//   windowTestRunning(): a test with window steps runs its steps (the app's own catches stand aside). track(): a record-index restart (strap reboot) starts the tracking again.

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

final class GuidedTest {
    private GuidedTest() {}

    // ------------------------------------------------------------------ the host side (wave 2 implements)
    /**
     * Everything a test needs from the app. Return codes: 0 = sent / started / queued, any other value = refused (the frame logs it and may retry). Implemented in wave 2
     * (MainActivity + RawCapture + WindowProbe + DayLog + LoggerAlarm). All strap actions must refuse in copy H (the frame never calls them there anyway).
     */
    interface Hooks {
        /** Phone clock, ms (System.currentTimeMillis() in the app; a fake clock in tests). */
        long nowMs();
        /** Strap clock now in seconds (phone clock + ClockSet.strapMinusPhone of the last 11 / 147 reply); NaN when not known. */
        double nowStrapS();
        /** START_RAW_DATA 81 rev 2: body [02][u32 LE ms] (see body81) so the strap's own timer ends it (330 s = 330.3-330.4 s seen); kind MOTION also sends 106 [01 01]
         *  after it, OPTICAL sends no 106. label goes into the send's log name so the capture holds let it through ('[GTEST G2]', '[GTEST A6] [SPO2 CATCH]'). */
        int capture(int kind, long ms, String label);
        /** Ends a capture the frame started (the owner stopped the test): 106 [01 00] (MOTION only) then 82 [01]. */
        int stopCapture(String label);
        /** One read plan by name: P_WIN (WindowProbe WIN: 62 ch2 / ch4 / ch5 sets 13, 1, 9-12 + globals 21, 24), P_STATE (62 ch1-6 sets 1, 13 + 34), P_PACK (151 [01]),
         *  P_BATT (26), P_R84 (84 [01]). Reads only. */
        int probe(String kind);
        /** A history pull now (the PullNow / DayLog path); refused while busy (reading, pull running). */
        int pullNow(String why);
        /** Test-mode pull interval read where the logger plans its next pull (MA :11408): n > 0 = every n minutes, 0 = the normal plan, -1 = no automatic pull (the test
         *  pulls itself, so no pull lands next to a window catch). */
        void setPullEveryMin(int n);
        /** One exact alarm (LoggerAlarm, SCHEDULE_EXACT_ALARM held) at strap time strapS that calls GuidedTest.tick(hooks). A new call replaces the pending one. */
        void scheduleAt(double strapS, String why);
        /** The same mark as the main screen's mark row ('MARK <text>' in the reading / day data). */
        void mark(String text);
        /** A cue to the person: TestSheet's live line when open, else a notification; vibrate / beep as asked. */
        void cue(String text, boolean vibrate, boolean beep);
        /** One app-log line (GTEST_*, SPO2_*); the export carries them (LOG_TOKENS). */
        void log(String keyLine);
        /** Newest strap sleep state in pulled R18 (0 WAKE, 1 STILL, 2 SLEEP, 3 UP); -1 = not known. Display only. */
        int stateNow();
        /** Frames (full frames: R18 124 B, R20 2140 B, R21 1244 B ...) of the pull that just ended (MA historicalFragments). Empty when none. */
        List<byte[]> lastPullFrames();
        /** Stored frames with strap ts in [fromS, toS] (the history files; R18, R20, R21). For the scorer; the frame asks only for the test's own span. */
        List<byte[]> framesBetween(double fromS, double toS);
        /** Stored strap events with ts in [fromS, toS] (StrapEvents rows: id, ts, inner bytes). */
        List<TestScore.Ev> eventsBetween(double fromS, double toS);
        /** Predicted SpO2 window starts T (strap s, ascending; Spo2Catch.plan on the pulled R18). Empty when there is no state-2 run. */
        double[] spo2Plan();
        /** Folder for test_<id>_<start>.csv and _score.txt (the folder TestFiles.export copies). */
        File dir();
        /** Small persistent store (SharedPreferences 'guided_test'): keys 'run' (the running test) and 'card_<id>' (last result card). */
        void save(String key, String value);
        String load(String key);
    }

    // ------------------------------------------------------------------ constants
    static final int CUE = 0, CAPTURE = 1, PROBE = 2, PULL = 3, MARK = 4, WAIT_STATE = 5, WAIT_WINDOW = 6, WAIT_TAP = 7, PULL_EVERY = 8, METRO = 9, STOP_CAPTURE = 10;
    static final String[] ACTION = { "CUE", "CAPTURE", "PROBE", "PULL", "MARK", "WAIT_STATE", "WAIT_WINDOW", "WAIT_TAP", "PULL_EVERY", "METRO", "STOP_CAPTURE" };
    static final int AT_START = 0, AT_PREV = 1, AT_ENTRY = 2, AT_WIN = 3;
    static final int OPTICAL = 1, MOTION = 2;
    static final String P_WIN = "WIN", P_STATE = "STATE", P_PACK = "PACK", P_BATT = "BATT", P_R84 = "R84";
    static final int RUNNING = 1, CLOSING = 2, DONE = 3;
    static final int OK = 0, R_COPY_H = 1, R_BUSY = 2, R_UNKNOWN = 3, R_NO_HOOKS = 4;
    /** Window schedule (SPO2V 1-2): first window 1,173 s after the state-2 entry, then every 1,200 s, 30 s long; high-freq first window at entry + 573. */
    static final int WIN_FIRST_S = 1173, WIN_EVERY_S = 1200, WIN_LEN_S = 30, WIN_HF_S = 573;
    /** Slot rule: a capture starting 2-28 s into a window holds it; one running when a window is due skips it. */
    static final int HOLD_FROM_S = 2, HOLD_TO_S = 28;
    static final long CLOSE1_MS = 120_000L, CLOSE2_MS = 600_000L, CLOSE_LATE_MS = 1_200_000L, RETRY_MS = 15_000L;
    static final String KEY_RUN = "run", CARD = "card_";

    // ------------------------------------------------------------------ definitions
    static final class Step {
        final int anchor, atS, action; final String arg, cue, mark; final long ms;
        int lateS = -1, timeoutS;
        boolean spanOk, waitEnd, card, endOnTimeout = true, vibrate = true;
        String[] every;
        Step(int anchor, int atS, int action, String arg, long ms, String cue, String mark) { this.anchor = anchor; this.atS = atS; this.action = action; this.arg = arg; this.ms = ms; this.cue = cue; this.mark = mark; }
        Step late(int s) { lateS = s; return this; }
        Step timeout(int s) { timeoutS = s; return this; }
        Step spanOk() { spanOk = true; return this; }
        Step waitEnd() { waitEnd = true; return this; }
        Step card() { card = true; waitEnd = true; return this; }
        Step every(String... kp) { every = kp; return this; }
        Step goOnAfterTimeout() { endOnTimeout = false; return this; }
        Step quiet() { vibrate = false; return this; }
        /** How late (s) the step may still run: captures at a window 20 s (T+5 -> T+25 still holds), other captures 60 s, probes 30 s, pulls 300 s, cues 120 s. */
        int late() { if (lateS >= 0) return lateS; switch (action) { case CAPTURE: return anchor == AT_WIN ? 20 : 60; case PROBE: return 30; case PULL: return 300; default: return 120; } }
    }
    static final class Def {
        final String id, title, decodes, setup, needs; final int minutes; final Step[] steps;
        Def(String id, String title, int minutes, String decodes, String needs, String setup, Step... steps) { this.id = id; this.title = title; this.minutes = minutes; this.decodes = decodes; this.needs = needs; this.setup = setup; this.steps = steps; }
        int waitStateIndex() { for (int i = 0; i < steps.length; i++) if (steps[i].action == WAIT_STATE) return i; return -1; }
    }

    /** 81 rev 2 body: [02][u32 LE ms]. 900,000 -> 02 A0 BB 0D 00; 120,000 -> 02 C0 D4 01 00. */
    static byte[] body81(long ms) { return new byte[] { 2, (byte) ms, (byte) (ms >> 8), (byte) (ms >> 16), (byte) (ms >> 24) }; }

    // ------------------------------------------------------------------ the running test (resumable)
    static final class Mark { final String text; final double strapS; final long ms; Mark(String t, double s, long m) { text = t; strapS = s; ms = m; } }
    static final class Run {
        String id = "", stamp = "", liveCue = "", card = "", nowCard = "", endWhy = "";
        long startMs, prevMs, stepSinceMs, nextTryMs, endMs, capFromMs, capUntilMs, tapMs, pullReqMs, lastPullEndMs, alarmMs, liveMs;
        long close1Req, close2Req, closeNextTry;
        double startS = Double.NaN, offS, entryS = Double.NaN, winS = Double.NaN, lastTs = Double.NaN, pauseS;
        long entryIdx = -1, lastIdx = -1;
        int phase, step, lastState = -1, highFreq, metro, scored, winStepsDone, capKind, tries;
        boolean clockKnown, stopped;
        int scoring;      // FIX146: the pass on the worker now (not stored: a new process asks again)
        long[] everyNext = new long[0];
        final List<Mark> marks = new ArrayList<>();
        double strapAt(long ms) { return ms / 1000.0 + offS; }
        long msAt(double strapS) { return Math.round((strapS - offS) * 1000.0); }
        Mark mark(String t) { for (Mark m : marks) if (m.text.equals(t)) return m; return null; }
        List<Mark> marksStarting(String p) { List<Mark> o = new ArrayList<>(); for (Mark m : marks) if (m.text.startsWith(p)) o.add(m); return o; }
    }

    private static Run cur;
    private static boolean loaded;

    /** The current run (loaded from the store once), or null. */
    static synchronized Run current(Hooks h) {
        if (!loaded && h != null) { loaded = true; try { cur = decode(h.load(KEY_RUN)); } catch (Throwable t) { cur = null; } }
        return cur;
    }
    /** Tests only: forget the in-memory run (as a new process would). */
    static synchronized void forget() { cur = null; loaded = false; }
    static boolean active(Run r) { return r != null && r.phase != DONE && r.phase != 0; }

    // ------------------------------------------------------------------ FIX146: the worker, the pull-interval expiry, window tests
    private static volatile java.util.concurrent.Executor worker;
    /** The host's worker for the scorer's reads (history files, database) and the card's compute; null = inline (tests). */
    static void setWorker(java.util.concurrent.Executor w) { worker = w; }
    private static void work(Runnable job) {
        java.util.concurrent.Executor w = worker;
        if (w == null) { job.run(); return; }
        try { w.execute(job); } catch (Throwable t) { job.run(); }
    }
    /** The latest phone time a test's PULL_EVERY override may stand: its planned end (start + minutes + every SLEEP wait's timeout + the second closing pull) + 30 min; 0 = no run. */
    static long pullEveryUntilMs(Run r) {
        if (r == null) return 0L;
        Def d = GuidedTests.byId(r.id);
        if (d == null) return 0L;
        long t = r.startMs + d.minutes * 60_000L + CLOSE2_MS;
        for (Step s : d.steps) if (s.action == WAIT_STATE) t += s.timeoutS * 1000L;
        return t + PULL_EVERY_GRACE_MS;
    }
    static final long PULL_EVERY_GRACE_MS = 30 * 60_000L;
    /** A test with window steps (A5 / A6 / A6B / A6C) is running its steps: it makes its own window captures and probes. */
    static boolean windowTestRunning(Run r) {
        if (r == null || r.phase != RUNNING) return false;
        Def d = GuidedTests.byId(r.id);
        if (d == null) return false;
        for (Step s : d.steps) if (s.action == WAIT_WINDOW) return true;
        return false;
    }

    // ------------------------------------------------------------------ entry points
    static synchronized int start(Hooks h, String id) {
        if (BuildConfig.COPY_H) return R_COPY_H;
        if (h == null) return R_NO_HOOKS;
        Def d = GuidedTests.byId(id);
        if (d == null) return R_UNKNOWN;
        if (active(current(h))) return R_BUSY;
        Run r = new Run();
        long now = h.nowMs();
        r.id = d.id; r.startMs = now; r.prevMs = now; r.stepSinceMs = now; r.phase = RUNNING; r.stamp = stamp(now);
        refreshClock(h, r, true);
        r.startS = r.strapAt(now);
        cur = r; loaded = true;
        csv(h, r, "step,planned_s,actual_s,strap_s,action,arg,result,cue");
        h.log(String.format(Locale.UK, "GTEST_START id=%s steps=%d minutes=%d clock=%s", d.id, d.steps.length, d.minutes, r.clockKnown ? "strap" : "phone"));
        tick(h);
        return OK;
    }

    /** The owner's Stop. While running: a capture the test started is stopped, the steps end and the closing pulls still score what exists. While closing: ends at once, no score. */
    static synchronized void stop(Hooks h, String why) {
        if (BuildConfig.COPY_H || h == null) return;
        Run r = current(h);
        if (!active(r)) return;
        long now = h.nowMs();
        if (r.phase == RUNNING) {
            if (r.capUntilMs > now) { int rc = h.stopCapture(label(r, false)); h.log("GTEST_STOP id=" + r.id + " capture_stop=" + rc); r.capUntilMs = now; }
            r.stopped = true;
            row(h, r, r.step, "STOP", "", now, now, "STOPPED " + clean(why), "");
            finishSteps(h, r, now, "stopped: " + clean(why));
        } else {
            r.phase = DONE; r.endWhy = "closing skipped";
            h.log("GTEST_END id=" + r.id + " result=STOPPED_IN_CLOSING");
        }
        h.setPullEveryMin(0);
        persist(h, r);
    }

    /** The owner's button of a WAIT_TAP step ('Plugged in', 'Unplugged'). */
    static synchronized void tap(Hooks h) {
        if (BuildConfig.COPY_H || h == null) return;
        Run r = current(h);
        if (r == null || r.phase != RUNNING) return;
        Def d = GuidedTests.byId(r.id);
        if (d == null || r.step >= d.steps.length || d.steps[r.step].action != WAIT_TAP) return;
        r.tapMs = h.nowMs();
        tick(h);
    }

    /** Every pull end (MA.recordPullOutcomeAndSummarize, frames = historicalFragments): state tracking for WAIT_STATE / WAIT_WINDOW, pull-end waits, the scorer. */
    static synchronized void afterPull(Hooks h) {
        if (BuildConfig.COPY_H || h == null) return;
        Run r = current(h);
        if (!active(r)) return;
        r.lastPullEndMs = h.nowMs();
        List<byte[]> fr = h.lastPullFrames();
        boolean hadEntry = !Double.isNaN(r.entryS);
        track(r, fr);
        Def d = GuidedTests.byId(r.id);
        if (hadEntry && Double.isNaN(r.entryS) && d != null && r.phase == RUNNING) rewind(h, r, d);
        tick(h);
    }

    /** Advance the test: call every 1-5 s while TestSheet is open, at each scheduleAt alarm and after every pull (afterPull does). */
    static synchronized void tick(Hooks h) {
        if (BuildConfig.COPY_H || h == null) return;
        Run r = current(h);
        if (!active(r)) return;
        long now = h.nowMs();
        refreshClock(h, r, false);
        if (r.phase == RUNNING) advance(h, r, now);
        if (r.phase == CLOSING) closing(h, r, now);
        alarm(h, r, now);
        persist(h, r);
    }

    // ------------------------------------------------------------------ the engine
    private static void refreshClock(Hooks h, Run r, boolean first) {
        double s = h.nowStrapS();
        if (!Double.isNaN(s) && !Double.isInfinite(s)) { r.offS = s - h.nowMs() / 1000.0; r.clockKnown = true; }
        else if (first) { r.offS = 0; r.clockKnown = false; }
    }

    static final long UNKNOWN = Long.MIN_VALUE;
    /** Planned phone time of a step (UNKNOWN while its anchor is not known). */
    static long planned(Run r, Step s) {
        switch (s.anchor) {
            case AT_START: return r.startMs + s.atS * 1000L;
            case AT_PREV: return r.prevMs + s.atS * 1000L;
            case AT_ENTRY: return Double.isNaN(r.entryS) ? UNKNOWN : r.msAt(r.entryS + s.atS);
            case AT_WIN: return Double.isNaN(r.winS) ? UNKNOWN : r.msAt(r.winS + s.atS);
            default: return UNKNOWN;
        }
    }

    private static void advance(Hooks h, Run r, long now) {
        Def d = GuidedTests.byId(r.id);
        if (d == null) { finishSteps(h, r, now, "unknown test"); return; }
        for (int guard = 0; guard < 400 && r.phase == RUNNING; guard++) {
            if (r.step >= d.steps.length) { finishSteps(h, r, now, "all steps"); return; }
            Step s = d.steps[r.step];
            if (s.action == WAIT_STATE || s.action == WAIT_TAP || s.action == WAIT_WINDOW) { if (!waitStep(h, r, d, s, now)) return; continue; }
            long p = planned(r, s);
            if (p == UNKNOWN) { row(h, r, r.step, ACTION[s.action], s.arg, p, now, "SKIPPED no anchor", s.cue); next(r, now, now); continue; }
            if (now < p || now < r.nextTryMs) return;
            if (now > p + s.late() * 1000L && !(s.waitEnd && r.pullReqMs > 0)) { row(h, r, r.step, ACTION[s.action], s.arg, p, now, "MISSED late " + (now - p) / 1000 + " s", s.cue); next(r, p, now); continue; }
            if (!exec(h, r, d, s, p, now)) return;
            next(r, now, now);
        }
    }

    private static void next(Run r, long prev, long now) { r.prevMs = prev; r.step++; r.stepSinceMs = now; r.nextTryMs = 0; r.tries = 0; r.pullReqMs = 0; r.tapMs = 0; r.everyNext = new long[0]; }

    private static void cueMark(Hooks h, Run r, Step s, long now) {
        if (s.cue != null && !s.cue.isEmpty()) { r.liveCue = s.cue; r.liveMs = now; h.cue(s.cue, s.vibrate, s.vibrate); }
        if (s.mark != null && !s.mark.isEmpty()) addMark(h, r, s.mark, now);
    }
    private static void addMark(Hooks h, Run r, String text, long now) { h.mark("GTEST " + r.id + " " + text); r.marks.add(new Mark(text, r.strapAt(now), now)); }

    /** One timed step. False = not done yet (retry or waiting for a pull end). */
    private static boolean exec(Hooks h, Run r, Def d, Step s, long p, long now) {
        switch (s.action) {
            case CUE: case MARK:
                cueMark(h, r, s, now); row(h, r, r.step, ACTION[s.action], s.arg, p, now, "DONE", s.cue); return true;
            case METRO:
                r.metro = parse(s.arg, 0); cueMark(h, r, s, now); row(h, r, r.step, "METRO", s.arg, p, now, "DONE", s.cue); return true;
            case PULL_EVERY:
                h.setPullEveryMin(parse(s.arg, 0)); cueMark(h, r, s, now); row(h, r, r.step, "PULL_EVERY", s.arg, p, now, "DONE", s.cue); return true;
            case PROBE: {
                int rc = h.probe(s.arg);
                if (rc != 0) return retry(h, r, s, p, now, rc);
                cueMark(h, r, s, now); row(h, r, r.step, "PROBE", s.arg, p, now, "SENT", s.cue); return true;
            }
            case STOP_CAPTURE: {
                int rc = r.capUntilMs > now ? h.stopCapture(label(r, false)) : 0; r.capUntilMs = Math.min(r.capUntilMs, now);
                cueMark(h, r, s, now); row(h, r, r.step, "STOP_CAPTURE", s.arg, p, now, rc == 0 ? "SENT" : "REFUSED " + rc, s.cue); return true;
            }
            case CAPTURE: {
                long ms = s.ms;
                double startS = r.strapAt(now);
                long g = slotGuard(startS, ms, h.spo2Plan(), s.spanOk);
                if (g < 0) {
                    h.log(String.format(Locale.UK, "GTEST_SLOTGUARD id=%s n=%d start=%.0f ms=%d refused", r.id, r.step, startS, ms));
                    row(h, r, r.step, "CAPTURE", s.arg, p, now, "SLOT_GUARD skipped (a predicted window would be erased)", s.cue); cueMark(h, r, s, now); return true;
                }
                if (g > 0) { h.log(String.format(Locale.UK, "GTEST_SLOTGUARD id=%s n=%d start=%.0f ms=%d shortened=%d", r.id, r.step, startS, ms, g)); ms = g; }
                int kind = "MOTION".equals(s.arg) ? MOTION : OPTICAL;
                int rc = h.capture(kind, ms, label(r, s.anchor == AT_WIN));
                if (rc != 0) return retry(h, r, s, p, now, rc);
                r.capFromMs = now; r.capUntilMs = now + ms; r.capKind = kind;
                if (s.anchor == AT_WIN) r.winStepsDone++;
                r.marks.add(new Mark("CAPTURE_" + (kind == MOTION ? "MOTION" : "OPTICAL") + "_" + ms, startS, now));
                cueMark(h, r, s, now); row(h, r, r.step, "CAPTURE", s.arg + " " + ms + " ms" + (g > 0 ? " (shortened by the slot guard)" : ""), p, now, "SENT", s.cue); return true;
            }
            case PULL: {
                if (r.pullReqMs == 0) {
                    int rc = h.pullNow("GTEST " + r.id + " step " + r.step);
                    if (rc != 0) return retry(h, r, s, p, now, rc);
                    r.pullReqMs = now; cueMark(h, r, s, now);
                    if (s.anchor == AT_WIN) r.winStepsDone++;
                    if (!s.waitEnd) { row(h, r, r.step, "PULL", s.arg, p, now, "SENT", s.cue); return true; }
                    return false;
                }
                if (r.lastPullEndMs >= r.pullReqMs) {
                    if (s.card) nowCard(h, r);
                    row(h, r, r.step, "PULL", s.arg, p, now, "ENDED after " + (r.lastPullEndMs - r.pullReqMs) / 1000 + " s", s.cue); return true;
                }
                if (now - r.pullReqMs > 300_000L) { row(h, r, r.step, "PULL", s.arg, p, now, "NO_END in 300 s", s.cue); return true; }
                return false;
            }
            default:
                row(h, r, r.step, "?", s.arg, p, now, "SKIPPED unknown action", s.cue); return true;
        }
    }

    private static boolean retry(Hooks h, Run r, Step s, long p, long now, int rc) {
        r.tries++;
        if (now + RETRY_MS > p + s.late() * 1000L) { row(h, r, r.step, ACTION[s.action], s.arg, p, now, "REFUSED " + rc + " (gave up after " + r.tries + ")", s.cue); next(r, p, now); return false; }
        r.nextTryMs = now + RETRY_MS;
        if (r.tries == 1) h.log(String.format(Locale.UK, "GTEST_RETRY id=%s n=%d action=%s rc=%d", r.id, r.step, ACTION[s.action], rc));
        return false;
    }

    /** WAIT_TAP / WAIT_STATE / WAIT_WINDOW. True = done (moved on). */
    private static boolean waitStep(Hooks h, Run r, Def d, Step s, long now) {
        long since = r.stepSinceMs;
        if (s.action == WAIT_WINDOW) {
            if (Double.isNaN(r.entryS)) { row(h, r, r.step, "WAIT_WINDOW", s.arg, since, now, "SKIPPED no SLEEP entry", s.cue); finishSteps(h, r, now, "no SLEEP entry"); return false; }
            boolean k1 = "k1".equals(s.arg);
            int base = k1 ? WIN_FIRST_S + WIN_EVERY_S : (r.highFreq == 1 ? WIN_HF_S + WIN_EVERY_S : WIN_FIRST_S);
            // slot seconds since the entry = records since it + pause seconds (SPO2V 1: idx + pause 1,347 / 1,371): T = newest ts + (base - slot seconds so far)
            double own = Double.isNaN(r.lastTs) || r.lastIdx < r.entryIdx ? r.entryS + base : r.lastTs + base - (r.lastIdx - r.entryIdx) - r.pauseS, use = own;
            double[] plan = h.spo2Plan();
            String src = "own";
            if (plan != null) for (double t : plan) if (Math.abs(t - own) <= 60) { use = t; src = "plan"; break; }
            r.winS = use;
            addMarkAt(h, r, "WINDOW_T", use, r.msAt(use));
            h.log(String.format(Locale.UK, "GTEST_WAIT id=%s what=WINDOW t=%.0f entry=%.0f base=%d pause=%.0f high_freq=%d source=%s", r.id, use, r.entryS, base, r.pauseS, r.highFreq, src));
            cueMark(h, r, s, now);
            r.liveCue = String.format(Locale.UK, "Strap in SLEEP since %s. SpO2 window due at %s (test time); the app catches it by itself. Keep still.", clock(Math.max(0, r.msAt(r.entryS) - r.startMs) / 1000), clock(Math.max(0, r.msAt(use) - r.startMs) / 1000)); r.liveMs = now;
            row(h, r, r.step, "WAIT_WINDOW", s.arg, since, now, String.format(Locale.UK, "T=entry+%.0f s (%s)", use - r.entryS, src), s.cue);
            next(r, now, now);
            return true;
        }
        boolean met = false; long at = now;
        if (s.action == WAIT_TAP) { met = r.tapMs >= since && r.tapMs > 0; at = r.tapMs; }
        else if (s.action == WAIT_STATE) { met = !Double.isNaN(r.entryS); at = met ? Math.max(since, r.msAt(r.entryS)) : now; }
        if (met) {
            if (s.action == WAIT_STATE) {
                addMarkAt(h, r, "SLEEP_ENTRY", r.entryS, r.msAt(r.entryS)); h.log(String.format(Locale.UK, "GTEST_WAIT id=%s what=SLEEP_ENTRY entry=%.0f after=%.0f s", r.id, r.entryS, r.entryS - r.startS));
                r.liveCue = "Strap in SLEEP since " + clock(Math.max(0, r.msAt(r.entryS) - r.startMs) / 1000) + ". Keep still; the app plans the SpO2 windows."; r.liveMs = now;
            }
            if (s.action == WAIT_TAP && s.mark != null) { r.marks.add(new Mark(s.mark, r.strapAt(at), at)); h.mark("GTEST " + r.id + " " + s.mark); }
            row(h, r, r.step, ACTION[s.action], s.arg, since, at, "DONE", s.cue);
            next(r, at, now);
            return true;
        }
        if (r.liveMs < since) { r.liveCue = s.cue == null ? "" : s.cue; r.liveMs = now; if (s.cue != null) h.cue(s.cue, s.vibrate, s.vibrate); }
        if (s.every != null && s.every.length >= 2) {
            int k = s.every.length / 2;
            if (r.everyNext.length != k) { r.everyNext = new long[k]; for (int i = 0; i < k; i++) r.everyNext[i] = since; }
            for (int i = 0; i < k; i++) if (now >= r.everyNext[i]) { int rc = h.probe(s.every[2 * i]); r.everyNext[i] = now + parse(s.every[2 * i + 1], 600) * 1000L; if (rc != 0) h.log("GTEST_PROBE id=" + r.id + " kind=" + s.every[2 * i] + " rc=" + rc); }
        }
        if (s.timeoutS > 0 && now >= since + s.timeoutS * 1000L) {
            row(h, r, r.step, ACTION[s.action], s.arg, since, now, "TIMEOUT after " + s.timeoutS + " s", s.cue);
            h.log(String.format(Locale.UK, "GTEST_WAIT id=%s what=%s timeout=%d", r.id, ACTION[s.action], s.timeoutS));
            if (s.endOnTimeout) { finishSteps(h, r, now, ACTION[s.action] + " timeout"); return false; }
            next(r, now, now); return true;
        }
        return false;
    }
    private static void addMarkAt(Hooks h, Run r, String text, double strapS, long ms) { r.marks.add(new Mark(text, strapS, ms)); h.mark("GTEST " + r.id + " " + text); }

    /** The entry was reset (left state 2) before any window step ran: back to WAIT_STATE (and its pull interval). */
    private static void rewind(Hooks h, Run r, Def d) {
        int ws = d.waitStateIndex();
        if (ws < 0 || r.step <= ws || r.winStepsDone > 0) return;
        r.step = ws; r.stepSinceMs = h.nowMs(); r.winS = Double.NaN; r.highFreq = 0; r.nextTryMs = 0; r.pullReqMs = 0; r.everyNext = new long[0];
        for (int i = ws - 1; i >= 0; i--) if (d.steps[i].action == PULL_EVERY) { h.setPullEveryMin(parse(d.steps[i].arg, 0)); break; }
        h.log("GTEST_RESET id=" + r.id + " why=left_SLEEP_before_the_window");
        row(h, r, ws, "RESET", "", h.nowMs(), h.nowMs(), "left SLEEP before the window: waiting again", "");
    }

    /** FIX146: a record index that falls by more than this (records) while the strap time goes on is a restart (strap reboot). */
    static final long RESTART_REC = 600L;

    /** Pure: state tracking over pulled R18 (entry into 2 from 1 or 3; any exit from 2 resets; pause seconds after the entry; high-freq window at entry + 573). */
    static void track(Run r, List<byte[]> frames) {
        if (frames == null) return;
        List<byte[]> rs = new ArrayList<>();
        for (byte[] f : frames) if (R18Codec.isR18(f)) rs.add(f);
        Collections.sort(rs, new Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { return Long.compare(R18Codec.u32(a, 11), R18Codec.u32(b, 11)); } });
        for (byte[] f : rs) {
            long idx = R18Codec.u32(f, 11); double ts = R18Codec.ts(f);
            if (r.lastIdx >= 0 && idx + RESTART_REC < r.lastIdx && !Double.isNaN(r.lastTs) && ts > r.lastTs) { r.lastIdx = -1; r.lastState = -1; r.entryS = Double.NaN; r.entryIdx = -1; r.pauseS = 0; }      // FIX146: the record index restarted (strap reboot): tracking starts again
            if (!Double.isNaN(r.lastTs) && ts < r.lastTs - RESTART_REC) continue;      // FIX146: an older index run's record after a restart
            if (r.lastIdx >= 0 && idx <= r.lastIdx) continue;
            if (!Double.isNaN(r.startS) && ts < r.startS - 120) continue;
            int st = R18Codec.state(f);
            if (r.lastState >= 0 && !Double.isNaN(r.entryS) && r.lastIdx >= 0) {
                double dt = ts - r.lastTs; long di = idx - r.lastIdx;
                if (di >= 1 && dt - di >= 5) r.pauseS += dt - di;
            }
            if (r.lastState >= 0 && st == 2 && (r.lastState == 1 || r.lastState == 3)) { r.entryS = ts; r.entryIdx = idx; r.pauseS = 0; r.highFreq = 0; }
            else if (r.lastState == 2 && st != 2) { r.entryS = Double.NaN; r.entryIdx = -1; r.pauseS = 0; }
            if (st == 2 && !Double.isNaN(r.entryS) && R18Codec.u8(f, 82) != 0 && ts >= r.entryS + WIN_HF_S - 3 && ts <= r.entryS + WIN_HF_S + 40) r.highFreq = 1;
            r.lastState = st; r.lastIdx = idx; r.lastTs = ts;
        }
    }

    /** Pure SLOT GUARD: 0 = as asked; > 0 = shortened to this many ms (ends 10 s before the window); -1 = refused (a predicted window would be erased). */
    static long slotGuard(double startS, long ms, double[] windows, boolean spanOk) {
        if (spanOk || windows == null) return 0;
        double end = startS + ms / 1000.0, firstT = Double.NaN;
        for (double t : windows) {
            boolean hold = startS >= t + HOLD_FROM_S && startS <= t + HOLD_TO_S;
            boolean running = startS < t + HOLD_FROM_S && end > t - 1;
            if (running && !hold && (Double.isNaN(firstT) || t < firstT)) firstT = t;
        }
        if (Double.isNaN(firstT)) return 0;
        long cut = (long) Math.floor((firstT - 10 - startS) * 1000.0);
        return cut >= 60_000L ? cut : -1;
    }

    private static void finishSteps(Hooks h, Run r, long now, String why) {
        if (r.phase != RUNNING) return;
        r.phase = CLOSING; r.endMs = now; r.metro = 0; r.endWhy = why; r.closeNextTry = 0;
        h.setPullEveryMin(0);
        long base = Math.max(now, r.capUntilMs);
        r.liveCue = "Test steps done. Closing pulls at +2 and +10 min, then the result."; r.liveMs = now;
        h.log(String.format(Locale.UK, "GTEST_STEPS_END id=%s why=%s close1=+%d s close2=+%d s", r.id, clean(why), (base + CLOSE1_MS - now) / 1000, (base + CLOSE2_MS - now) / 1000));
        r.close1Req = 0; r.close2Req = 0;
        r.endMs = base;
    }

    private static void closing(Hooks h, Run r, long now) {
        long[] at = { r.endMs + CLOSE1_MS, r.endMs + CLOSE2_MS };
        for (int k = 1; k <= 2; k++) {
            long req = k == 1 ? r.close1Req : r.close2Req;
            boolean scored = r.scored >= k;
            if (scored) continue;
            if (req == 0 && now >= at[k - 1] && now >= r.closeNextTry) {
                int rc = h.pullNow("GTEST " + r.id + " closing " + k);
                h.log(String.format(Locale.UK, "GTEST_PULL id=%s closing=%d rc=%d", r.id, k, rc));
                if (rc == 0) { if (k == 1) r.close1Req = now; else r.close2Req = now; req = now; } else r.closeNextTry = now + 60_000L;
            }
            if (req > 0 && r.lastPullEndMs >= req) score(h, r, k, now, false);
            else if (now >= at[k - 1] + CLOSE_LATE_MS) score(h, r, k, now, true);
            if (r.scored < k) break;
        }
        finishIfScored(h, r, now);
    }

    /** Both passes scored: done, the result cue. Once (the worker and the tick both ask). */
    private static void finishIfScored(Hooks h, Run r, long now) {
        if (r.scored < 2 || r.phase == DONE) return;
        r.phase = DONE;
        h.log("GTEST_END id=" + r.id + " result=" + (r.stopped ? "STOPPED" : "DONE"));
        if (r.card != null && !r.card.isEmpty()) { r.liveCue = r.card; r.liveMs = now; h.cue(GuidedTests.byId(r.id) == null ? r.card : GuidedTests.byId(r.id).title + ": result ready", false, true); }
    }

    /** Pass k is due: the reads and the scorer go to the worker (FIX146: never on the main thread); its result comes back under the lock. Once per pass. */
    private static void score(final Hooks h, final Run r, final int pass, long now, final boolean late) {
        if (r.scoring >= pass) return;
        r.scoring = pass;
        final Def d = GuidedTests.byId(r.id);
        final double from = r.startS - 120, to = r.strapAt(now), evFrom = r.startS - 600;
        final Run snap = decode(encode(r));      // the scorer reads a copy of the run (marks, times), not the live one
        work(new Runnable() { @Override public void run() { scoreWork(h, r, snap == null ? r : snap, d, pass, from, to, evFrom, late); } });
    }

    private static void scoreWork(Hooks h, Run r, Run snap, Def d, int pass, double from, double to, double evFrom, boolean late) {
        List<byte[]> fr; List<TestScore.Ev> ev;
        try { fr = h.framesBetween(from, to); } catch (Throwable t) { fr = new ArrayList<>(); }
        try { ev = h.eventsBetween(evFrom, to); } catch (Throwable t) { ev = new ArrayList<>(); }
        TestScore.Score sc;
        try { sc = TestScore.score(d, snap, fr, ev, pass); } catch (Throwable t) { sc = new TestScore.Score(); sc.card = (d == null ? r.id : d.title) + " \u00b7 not enough data: scorer error " + t.getClass().getSimpleName(); }
        synchronized (GuidedTest.class) {
            if (r.scoring == pass) r.scoring = 0;
            if (cur != r || r.phase == DONE || r.scored >= pass) return;
            r.scored = pass; r.card = sc.card;
        }
        StringBuilder b = new StringBuilder();
        b.append(String.format(Locale.UK, "== pass %d (%s, %s)%n", pass, pass == 1 ? "+2 min pull" : "+10 min pull", late ? "no pull end seen: scored on what was stored" : "after the pull"));
        b.append(TestScore.fileText(sc));
        append(new File(h.dir(), base(r) + "_score.txt"), b.toString());
        h.save(CARD + r.id, sc.card);
        h.log(String.format(Locale.UK, "GTEST_SCORE id=%s pass=%d verdict=%s frames=%d events=%d%s", r.id, pass, sc.verdict, fr == null ? 0 : fr.size(), ev == null ? 0 : ev.size(), late ? " late=1" : ""));
        synchronized (GuidedTest.class) {
            if (cur != r) return;
            long now = h.nowMs();
            finishIfScored(h, r, now);
            if (worker != null) alarm(h, r, now);
            persist(h, r);
        }
    }

    /** A6: the 'SpO2 now' card from the pull at T+100 (R20 red / infrared of the held window + the strap's byte 82). The compute runs on the worker (FIX146). */
    private static void nowCard(final Hooks h, final Run r) {
        final List<byte[]> fr = h.lastPullFrames();
        work(new Runnable() { @Override public void run() {
            Spo2Calc.Result res = Spo2Calc.compute(fr);
            Spo2Calc.Agree g = Spo2Calc.agree(res, fr);
            int strap = Spo2Calc.strapNow(fr);
            String card = Spo2Calc.card(strap, res, g);
            synchronized (GuidedTest.class) { if (cur != r) return; r.nowCard = card; }
            h.save(CARD + "now", card);
            h.log(Spo2Calc.keyLine(res, g, strap));
            h.log(String.format(Locale.UK, "SPO2_NOW id=%s strap=%d phone=%d seconds=%d note=not_checked", r.id, strap, res.median, res.estimates()));
            StringBuilder rows = new StringBuilder(); for (String row : Spo2Calc.csvRows(res)) rows.append(row).append('\n');
            if (rows.length() > 0) append(new File(h.dir(), base(r) + "_spo2_calc.csv"), rows.toString());
            synchronized (GuidedTest.class) { if (cur != r) return; r.liveCue = card; r.liveMs = h.nowMs(); if (worker != null) persist(h, r); }
            h.cue(card, false, true);
        } });
    }

    private static void alarm(Hooks h, Run r, long now) {
        long nx = nextDue(r, now);
        if (nx == UNKNOWN || nx <= 0) return;
        if (Math.abs(nx - r.alarmMs) < 500) return;
        r.alarmMs = nx;
        h.scheduleAt(r.strapAt(nx), "GTEST " + r.id);
    }

    /** The next time the frame must run (phone ms), UNKNOWN if it waits for a pull / tap only. */
    static long nextDue(Run r, long now) {
        Def d = GuidedTests.byId(r.id);
        if (d == null) return UNKNOWN;
        long best = Long.MAX_VALUE;
        if (r.phase == RUNNING && r.step < d.steps.length) {
            Step s = d.steps[r.step];
            if (s.action == WAIT_STATE || s.action == WAIT_TAP) {
                if (s.timeoutS > 0) best = Math.min(best, r.stepSinceMs + s.timeoutS * 1000L);
                for (long e : r.everyNext) best = Math.min(best, e);
            } else {
                long p = planned(r, s);
                if (p != UNKNOWN) best = Math.min(best, Math.max(p, r.nextTryMs));
                if (r.pullReqMs > 0) best = Math.min(best, r.pullReqMs + 301_000L);
            }
        } else if (r.phase == CLOSING) {
            if (r.scored < 1) best = Math.min(best, r.close1Req == 0 ? Math.max(r.endMs + CLOSE1_MS, r.closeNextTry) : r.endMs + CLOSE1_MS + CLOSE_LATE_MS);
            else if (r.scored < 2) best = Math.min(best, r.close2Req == 0 ? Math.max(r.endMs + CLOSE2_MS, r.closeNextTry) : r.endMs + CLOSE2_MS + CLOSE_LATE_MS);
        }
        return best == Long.MAX_VALUE ? UNKNOWN : Math.max(best, now + 1000L);
    }

    // ------------------------------------------------------------------ live text for TestSheet
    /** {now line, next line, progress line}. */
    static String[] live(Run r, long now) {
        if (r == null) return new String[] { "", "", "" };
        Def d = GuidedTests.byId(r.id);
        if (d == null) return new String[] { "", "", "" };
        String el = clock((now - r.startMs) / 1000);
        if (r.phase == DONE) return new String[] { r.card.isEmpty() ? "Done." : r.card, "", d.title + " \u00b7 done" };
        if (r.phase == CLOSING) {
            long nx = r.scored < 1 ? r.endMs + CLOSE1_MS : r.endMs + CLOSE2_MS;
            return new String[] { r.scored >= 1 && !r.card.isEmpty() ? r.card : "Steps done. Keep the strap on.", "Closing pull " + (r.scored + 1) + " of 2 in " + clock(Math.max(0, (nx - now) / 1000)) + ", then the result.", d.title + " \u00b7 " + el };
        }
        String nowLine = r.liveCue == null || r.liveCue.isEmpty() ? "Starting..." : r.liveCue, nextLine = "";
        if (r.step < d.steps.length) {
            Step s = d.steps[r.step];
            if (s.action == WAIT_TAP) nextLine = "Tap '" + s.arg + "' when done.";
            else if (s.action == WAIT_STATE) nextLine = "Waiting for the strap's SLEEP state (pulls every few minutes) \u00b7 " + clock((now - r.stepSinceMs) / 1000) + " so far.";
            else for (int i = r.step; i < d.steps.length; i++) {
                Step q = d.steps[i]; if (q.cue == null || q.cue.isEmpty()) continue;
                long p = planned(r, q);
                nextLine = p == UNKNOWN ? "Next (after the SLEEP entry / window): " + q.cue : "Next in " + clock(Math.max(0, (p - now) / 1000)) + ": " + q.cue;
                break;
            }
        }
        return new String[] { nowLine, nextLine, d.title + " \u00b7 step " + Math.min(r.step + 1, d.steps.length) + " of " + d.steps.length + " \u00b7 " + el };
    }
    /** The WAIT_TAP button label of the current step, or null. */
    static String tapLabel(Run r) {
        if (r == null || r.phase != RUNNING) return null;
        Def d = GuidedTests.byId(r.id);
        if (d == null || r.step >= d.steps.length) return null;
        Step s = d.steps[r.step];
        return s.action == WAIT_TAP ? s.arg : null;
    }
    static String clock(long s) { return String.format(Locale.UK, "%d:%02d", s / 60, s % 60); }

    // ------------------------------------------------------------------ files, lines
    static String stamp(long ms) { return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(new Date(ms)); }
    static String base(Run r) { return "test_" + r.id + "_" + r.stamp; }
    static String label(Run r, boolean catchWin) { return "[GTEST " + r.id + "]" + (catchWin ? " [SPO2 CATCH]" : ""); }
    private static String clean(String s) { return s == null ? "" : s.replace(',', ';').replace('\n', ' ').replace('|', '/'); }

    private static void row(Hooks h, Run r, int n, String action, String arg, long planned, long actual, String result, String cue) {
        String pl = planned == UNKNOWN ? "" : String.format(Locale.UK, "%.1f", (planned - r.startMs) / 1000.0);
        csv(h, r, String.format(Locale.UK, "%d,%s,%.1f,%.1f,%s,%s,%s,%s", n, pl, (actual - r.startMs) / 1000.0, r.strapAt(actual), action, clean(arg), clean(result), clean(cue)));
        h.log(String.format(Locale.UK, "GTEST_STEP id=%s n=%d action=%s arg=%s planned=%s actual=+%.0f s result=%s", r.id, n, action, clean(arg).replace(' ', '_'), pl.isEmpty() ? "-" : "+" + pl + " s", (actual - r.startMs) / 1000.0, clean(result).replace(' ', '_')));
    }
    private static void csv(Hooks h, Run r, String line) { try { append(new File(h.dir(), base(r) + ".csv"), line + "\n"); } catch (Throwable ignored) { } }
    static void append(File f, String text) {
        try {
            File p = f.getParentFile(); if (p != null && !p.isDirectory()) p.mkdirs();
            try (FileWriter w = new FileWriter(f, true)) { w.write(text); }
        } catch (Throwable ignored) { }
    }
    private static void persist(Hooks h, Run r) { try { h.save(KEY_RUN, encode(r)); } catch (Throwable ignored) { } }
    static int parse(String s, int d) { try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return d; } }

    // ------------------------------------------------------------------ encode / decode (key=value lines)
    static String encode(Run r) {
        if (r == null) return "";
        StringBuilder b = new StringBuilder();
        kv(b, "id", r.id); kv(b, "stamp", r.stamp); kv(b, "live", r.liveCue); kv(b, "card", r.card); kv(b, "now_card", r.nowCard); kv(b, "end_why", r.endWhy);
        long[] L = { r.startMs, r.prevMs, r.stepSinceMs, r.nextTryMs, r.endMs, r.capFromMs, r.capUntilMs, r.tapMs, r.pullReqMs, r.lastPullEndMs, r.alarmMs, r.liveMs, r.close1Req, r.close2Req, r.closeNextTry, r.entryIdx, r.lastIdx };
        StringBuilder l = new StringBuilder(); for (long v : L) l.append(v).append(';'); kv(b, "L", l.toString());
        double[] D = { r.startS, r.offS, r.entryS, r.winS, r.lastTs, r.pauseS };
        StringBuilder dd = new StringBuilder(); for (double v : D) dd.append(Double.isNaN(v) ? "NaN" : Double.toString(v)).append(';'); kv(b, "D", dd.toString());
        int[] I = { r.phase, r.step, r.lastState, r.highFreq, r.metro, r.scored, r.winStepsDone, r.capKind, r.tries, r.clockKnown ? 1 : 0, r.stopped ? 1 : 0 };
        StringBuilder ii = new StringBuilder(); for (int v : I) ii.append(v).append(';'); kv(b, "I", ii.toString());
        StringBuilder e = new StringBuilder(); for (long v : r.everyNext) e.append(v).append(';'); kv(b, "E", e.toString());
        for (Mark m : r.marks) kv(b, "M", clean(m.text) + "|" + m.strapS + "|" + m.ms);
        return b.toString();
    }
    private static void kv(StringBuilder b, String k, String v) { b.append(k).append('=').append(v == null ? "" : v.replace('\n', ' ')).append('\n'); }

    static Run decode(String s) {
        if (s == null || s.isEmpty() || !s.startsWith("id=")) return null;
        Run r = new Run();
        for (String ln : s.split("\n")) {
            int eq = ln.indexOf('='); if (eq <= 0) continue;
            String k = ln.substring(0, eq), v = ln.substring(eq + 1);
            switch (k) {
                case "id": r.id = v; break; case "stamp": r.stamp = v; break; case "live": r.liveCue = v; break; case "card": r.card = v; break;
                case "now_card": r.nowCard = v; break; case "end_why": r.endWhy = v; break;
                case "L": { long[] a = longs(v, 17); r.startMs = a[0]; r.prevMs = a[1]; r.stepSinceMs = a[2]; r.nextTryMs = a[3]; r.endMs = a[4]; r.capFromMs = a[5]; r.capUntilMs = a[6]; r.tapMs = a[7]; r.pullReqMs = a[8];
                    r.lastPullEndMs = a[9]; r.alarmMs = a[10]; r.liveMs = a[11]; r.close1Req = a[12]; r.close2Req = a[13]; r.closeNextTry = a[14]; r.entryIdx = a[15]; r.lastIdx = a[16]; break; }
                case "D": { String[] p = v.split(";"); double[] a = new double[6]; for (int i = 0; i < 6; i++) a[i] = i < p.length ? dbl(p[i]) : Double.NaN; r.startS = a[0]; r.offS = Double.isNaN(a[1]) ? 0 : a[1]; r.entryS = a[2]; r.winS = a[3]; r.lastTs = a[4]; r.pauseS = Double.isNaN(a[5]) ? 0 : a[5]; break; }
                case "I": { long[] a = longs(v, 11); r.phase = (int) a[0]; r.step = (int) a[1]; r.lastState = (int) a[2]; r.highFreq = (int) a[3]; r.metro = (int) a[4]; r.scored = (int) a[5]; r.winStepsDone = (int) a[6]; r.capKind = (int) a[7]; r.tries = (int) a[8]; r.clockKnown = a[9] == 1; r.stopped = a[10] == 1; break; }
                case "E": { String[] p = v.isEmpty() ? new String[0] : v.split(";"); List<Long> q = new ArrayList<>(); for (String x : p) if (!x.isEmpty()) { try { q.add(Long.parseLong(x)); } catch (NumberFormatException ignored) { } } r.everyNext = new long[q.size()]; for (int i = 0; i < q.size(); i++) r.everyNext[i] = q.get(i); break; }
                case "M": { String[] p = v.split("\\|"); if (p.length == 3) { try { r.marks.add(new Mark(p[0], dbl(p[1]), Long.parseLong(p[2]))); } catch (NumberFormatException ignored) { } } break; }
                default: break;
            }
        }
        r.alarmMs = 0L;      // FIX146: a decoded run sets its alarm again at the next tick (an exact alarm does not survive a reboot)
        return GuidedTests.byId(r.id) == null ? null : r;
    }
    private static long[] longs(String v, int n) { String[] p = v.split(";"); long[] a = new long[n]; for (int i = 0; i < n && i < p.length; i++) { try { a[i] = Long.parseLong(p[i]); } catch (Throwable t) { a[i] = 0; } } return a; }
    private static double dbl(String s) { try { return "NaN".equals(s) ? Double.NaN : Double.parseDouble(s); } catch (Throwable t) { return Double.NaN; } }
}
