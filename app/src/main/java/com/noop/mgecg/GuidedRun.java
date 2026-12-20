package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (TS) run G (lying to standing, offered in the morning) carries the safety line 'If you feel dizzy or faint when you stand, sit or lie down at once.'; SETUP uses the one contact phrase (steady, even contact; not 'firmly').
// FILE VERSION 0.147.0 (19 Dec 2026): (B1, X1) runs H (breath hold, breathe out), I (breathe in) and X (exercise) with tap-ended steps ('Breathing again' at most 0:30, 'Stopped' at most 1:30) and a safety line on every status; the step logic in the pure Runner (the Handler only schedules it); A-G unchanged.
// FILE VERSION 0.41.0 (5 Nov 2026): guided timed runs (decode log 50.6 items 1 to 4): a cue at each step (text, buzz, beep), the run stops itself at 45 s.
// The cue times are noted with the reading so the analysis needs no stopwatch. Android-free apart from Handler.

import android.os.Handler;
import android.os.Looper;

final class GuidedRun {
    // was: static final class Step { final int sec; final String cue, mark; Step(int s, String c, String m) { sec = s; cue = c; mark = m; } }      // 0.147.0 B1 (was)
    static final class Step { final int sec; final String cue, mark; String tapLabel = "", endCue = "", endMark = null; int tapMaxS = 0; Step(int s, String c, String m) { sec = s; cue = c; mark = m; }      // 0.147.0 B1: a step can be tap-ended
        /** 0.147.0 B1 / X1: a tap-ended step: its cue at sec, then it waits for the tap 'label' or tapMaxS seconds, then endCue (mark endMark). */      // 0.147.0 B1
        Step(int s, String c, String m, String label, int maxS, String endC, String endM) { this(s, c, m); tapLabel = label; tapMaxS = maxS; endCue = endC; endMark = endM; } }      // 0.147.0 B1
    static final class Def {
        final String id, title, setup; final int stopSec; final Step[] steps;
        String safety = "";      // 0.147.0 B1: a safety line shown with every status of the run (empty for A-G)
        Def(String id, String title, String setup, int stopSec, Step... steps) { this.id = id; this.title = title; this.setup = setup; this.stopSec = stopSec; this.steps = steps; }
        Def safety(String s) { safety = s == null ? "" : s; return this; }      // 0.147.0 B1
    }
    // was: static final String SETUP = "Forearms on a table, left wrist with the MG facing up, two right-hand fingers firmly on the clasp. Tag Table.";      // 0.147.0 TS (was)
    static final String SETUP = "Forearms on a table, left wrist with the MG facing up, two right-hand fingers still on the clasp with steady, even contact. Tag Table.";      // 0.147.0 TS: one contact phrase (audit text S10; pressing harder does not help)
    static final String SAFETY_STAND = "If you feel dizzy or faint when you stand, sit or lie down at once.";      // 0.147.0 TS: lying-to-standing test (morning)
    static final Def[] ALL = {
        new Def("", "Free reading", "", 0),
        new Def("A", "A: left fist clench", SETUP, 45, new Step(15, "Clench your LEFT fist hard", null), new Step(20, "Release and relax", null)),
        new Def("B", "B: finger slip", SETUP, 45, new Step(15, "Slide both fingers about 3 mm sideways", null), new Step(18, "Slide back", null), new Step(24, "Slide sideways again", null), new Step(27, "Slide back", null)),
        new Def("C", "C: light touch", SETUP, 45, new Step(15, "Ease off to a very light touch (no lifting)", "LIGHT"), new Step(25, "Press firmly again", "FIRM")),
        new Def("D", "D: forearm rotate", SETUP, 45, new Step(15, "Rotate the left forearm 45 degrees outward over 2 s", null), new Step(17, "Hold", null), new Step(20, "Rotate back over 2 s", null)),
        new Def("E", "E: still (morning or evening)", "Same chair, same fingers each time: once 08:00-10:00 and once 19:00-21:00. " + SETUP, 45),
        new Def("F", "F: still (after work)", "Straight after work, before washing your hands, and once before work. " + SETUP, 45),
        new Def("G", "G: lying to standing (morning)", "Lie flat and still with the strap on, two right-hand fingers on the clasp. At the cue, stand up and stand still. 3 minutes in all.", 180, new Step(90, "Stand up now", null)).safety(SAFETY_STAND),      // 0.147.0 B1 (the comma for H / I / X); TS: the stand test's safety line
        // was: new Def("G", "G: lying to standing (morning)", "Lie flat and still with the strap on, two right-hand fingers on the clasp. At the cue, stand up and stand still. 3 minutes in all.", 180, new Step(90, "Stand up now", null))      // 0.147.0 B1 (was)
        // 0.147.0 B1 begin
        // B1 breath hold (out / in) and X1 exercise (his 15:59 and 18:11, 19 Dec): ids H / I / X (never S, never A-G: Baseline.PROVOKED_RUNS and ReadingsIndex know them; the exercise
        // type goes in its own note EX_TYPE, never in 'run'); tap-ended steps with a maximum; the reading stops itself at 2:00 / 3:00; the cuff before / after offer stays (startRun).
        new Def("H", "H: breath hold, breathe out", "Sit down, forearms on a table, two right-hand fingers on the clasp. Breathe normally; at 0:45 breathe out gently and hold until you tap 'Breathing again' (30 s at most). 2 minutes in all.", GuidedEcg.BH_END_S,
                new Step(0, "Breathe normally", null), new Step(GuidedEcg.BH_HOLD_AT, "Breathe out gently and hold", "BH_START", GuidedEcg.TAP_BH, GuidedEcg.BH_HOLD_MAX, "Breathe normally", "BH_END")).safety(GuidedEcg.SAFETY_BH),
        new Def("I", "I: breath hold, breathe in", "Sit down, forearms on a table, two right-hand fingers on the clasp. Breathe normally; at 0:45 breathe in gently and hold until you tap 'Breathing again' (30 s at most). 2 minutes in all.", GuidedEcg.BH_END_S,
                new Step(0, "Breathe normally", null), new Step(GuidedEcg.BH_HOLD_AT, "Breathe in gently and hold", "BH_START", GuidedEcg.TAP_BH, GuidedEcg.BH_HOLD_MAX, "Breathe normally", "BH_END")).safety(GuidedEcg.SAFETY_BH),
        new Def("X", "X: exercise ECG", "Two right-hand fingers on the clasp (or the wired pads). Sit still; at 0:30 start the exercise you chose and tap 'Stopped' when you stop (1:30 at most); then recover, keep still. 3 minutes in all.", GuidedEcg.EX_END_S,
                new Step(0, "Sit still", null), new Step(GuidedEcg.EX_MOVE_AT, "Start now", "EX_START", GuidedEcg.TAP_EX, GuidedEcg.EX_MOVE_MAX, "Recover, keep still", "EX_END")).safety(GuidedEcg.SAFETY_EX)
        // 0.147.0 B1 end
    };

    static Def byId(String id) { for (Def d : ALL) if (d.id.equals(id == null ? "" : id)) return d; return ALL[0]; }

    // was: interface Sink { void cue(String text, String mark, int sec); void tick(String status); void stop(); }      // 0.147.0 B1 (was)
    interface Sink { void cue(String text, String mark, int sec); void tick(String status); void stop(); default void tapStep(String label, boolean on) { } }      // 0.147.0 B1: the tap button of a tap-ended step

    private final Handler h = new Handler(Looper.getMainLooper());
    private Def def; private Sink sink; private long t0; private boolean active; private int fired;
    private Runner runner;      // 0.147.0 B1: the step logic (pure, tested off the phone)
    /** 0.147.0 B1 / X1: the user's tap for the running tap-ended step; true when it ended the step. Main thread. */      // 0.147.0 B1
    boolean tap() { return active && runner != null && runner.tap((System.currentTimeMillis() - t0) / 1000.0); }      // 0.147.0 B1

    boolean active() { return active; }

    void start(Def d, long startMs, Sink s) {
        cancel(); if (d == null || d.id.isEmpty()) return;
        def = d; sink = s; t0 = startMs; active = true; fired = 0; runner = new Runner(d, s); h.post(loop);      // 0.147.0 B1: runner
        // was: def = d; sink = s; t0 = startMs; active = true; fired = 0; h.post(loop);      // 0.147.0 B1 (was)
    }
    void cancel() { active = false; h.removeCallbacks(loop); }

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            // was: if (!active || def == null) return;      // 0.147.0 B1 (was)
            // was: double el = (System.currentTimeMillis() - t0) / 1000.0;      // 0.147.0 B1 (was)
            // was: while (fired < def.steps.length && el >= def.steps[fired].sec) { Step st = def.steps[fired++]; if (sink != null) sink.cue(st.cue, st.mark, st.sec); }      // 0.147.0 B1 (was)
            // was: String next = null; for (Step st : def.steps) if (st.sec > el) { next = String.format(java.util.Locale.UK, "Next in %.0f s: %s", st.sec - el, st.cue); break; }      // 0.147.0 B1 (was)
            // was: if (sink != null) sink.tick(fired == 0 && next != null ? "Keep still and relaxed. " + next : (next != null ? next : String.format(java.util.Locale.UK, "Keep still. The run stops by itself at %d s", def.stopSec)));      // 0.147.0 B1 (was)
            // was: if (def.stopSec > 0 && el >= def.stopSec) { active = false; if (sink != null) sink.stop(); return; }      // 0.147.0 B1 (was)
            // was: h.postDelayed(this, 200);      // 0.147.0 B1 (was)
            if (!active || def == null || runner == null) return;      // 0.147.0 B1
            if (!runner.tick((System.currentTimeMillis() - t0) / 1000.0)) { active = false; return; }      // 0.147.0 B1: the same steps through Runner, plus tap-ended steps
            h.postDelayed(this, 200);      // 0.147.0 B1
        }
    };
    // 0.147.0 B1 begin
    /** 0.147.0 B1 / X1: one run's step logic without Android (GuidedRun's Handler only schedules it). Fixed-time steps exactly as the 0.41.0 loop (cue at sec, the 'Next in' status,
     *  the stop at stopSec); a tap-ended step (tapMaxS > 0) shows its tap button (Sink.tapStep) after its cue and waits for tap() or tapMaxS seconds, then gives its end cue (endMark);
     *  the def's safety line follows every status. */
    static final class Runner {
        final Def def; final Sink sink; int fired; Step open; double openAt; boolean stopped; double endedAt = Double.NaN;
        Runner(Def d, Sink s) { def = d; sink = s; }
        /** One tick at el seconds from the start; false once the run has stopped. */
        boolean tick(double el) {
            if (stopped) return false;
            if (open != null && el >= openAt + open.tapMaxS) close(open.sec + open.tapMaxS);
            while (open == null && fired < def.steps.length && el >= def.steps[fired].sec) {
                Step st = def.steps[fired++]; if (sink != null) sink.cue(st.cue, st.mark, st.sec);
                if (st.tapMaxS > 0) { open = st; openAt = st.sec; if (sink != null) sink.tapStep(st.tapLabel, true); if (el >= openAt + st.tapMaxS) close(st.sec + st.tapMaxS); }
            }
            String status;
            if (open != null) status = String.format(java.util.Locale.UK, "%s. Tap '%s' when done (at most %.0f s more).", open.cue, open.tapLabel, Math.max(0, openAt + open.tapMaxS - el));
            else {
                String next = null; for (Step st : def.steps) if (st.sec > el) { next = String.format(java.util.Locale.UK, "Next in %.0f s: %s", st.sec - el, st.cue); break; }
                status = fired == 0 && next != null ? "Keep still and relaxed. " + next : (next != null ? next : String.format(java.util.Locale.UK, "Keep still. The run stops by itself at %d s", def.stopSec));
            }
            if (sink != null) sink.tick(def.safety.isEmpty() ? status : status + "  " + def.safety);
            if (def.stopSec > 0 && el >= def.stopSec) { stopped = true; if (open != null) close((int) Math.round(el)); if (sink != null) sink.stop(); return false; }
            return true;
        }
        /** The tap for the open tap-ended step: true when it ended it. */
        boolean tap(double el) { if (open == null || stopped) return false; close((int) Math.round(el)); return true; }
        private void close(int sec) { Step st = open; open = null; endedAt = sec; if (sink != null) { sink.tapStep(st.tapLabel, false); if (st.endCue != null && !st.endCue.isEmpty()) sink.cue(st.endCue, st.endMark, sec); } }
    }
    // 0.147.0 B1 end
}
