package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the lying-down card is now the gel-pad session.
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the wanted number of runs in the words of two cards; the form after a step-test run asks for the rung first. The order of the cards is RunsAsk.ORDER.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST) the pure part of the page 'Runs to do' (RunsToDoPage): the four cards in their order with their exact words, the step ids their Start buttons use, the plain
//   tag a run gets from the button that started it (right ankle, breath-hold), the ten-minute line between the two runs of a pair, and which card is open. No Android classes; tested off the phone (Runs151Test).

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class RunsToDo {
    private RunsToDo() { }

    static final String TITLE = "Runs to do", PREFS = "runs_to_do", K_DONE = "done_";
    /** How he gets back for the next run (each Start leaves this page). */
    static final String BACK = "The buttons are under the steps. To come back here after a run: ECG tab, the Lead runs card, Runs to do.";
    static final long PAIR_MS = 10L * 60L * 1000L;
    /** The step ids of the lead runs started from the page (they travel with the start: LeadPage.Flight.procStep). */
    static final String RA1 = "td_ra1", RA2 = "td_ra2", RA3 = "td_ra3", BOUT = "td_bout", BIN = "td_bin";

    static final class Card {
        final String id, title, why, time, need; final String[] steps;
        Card(String id, String title, String why, String time, String need, String... steps) { this.id = id; this.title = title; this.why = why; this.time = time; this.need = need; this.steps = steps; }
    }

    static final Card[] CARDS = {
        new Card("ankle", "Right ankle", "Does the ankle strap read the same lead from either leg?", "2 or 3 runs, about 15 minutes", "Straps A and C, the H10, a firm chair, a dry cloth",
            "Strap A on the left wrist. H10 on. Sit back on a firm chair.",
            "Run 1 is L1 as usual. Strap C on the LEFT ankle, that ankle across the right knee, a dry cloth between the left wrist and the leg.",
            "Tap Start run 1 first. A cuff question may come. Then you have 30 seconds: RIGHT fingertip on A, LEFT fingertip on C. Hold still until it ends.",
            "Now move only strap C, to the RIGHT ankle, with the pod on the outer side as it was on the left. Do not move strap A.",
            "Right ankle across the LEFT knee. Cloth between the left wrist and the leg again.",
            "Within 10 minutes of run 1, tap Start run 2. Then the same fingers: RIGHT on A, LEFT on C. The screen still says left ankle. Ignore that.",
            "Run 3 is optional. Stay as you are. Tap Start run 3, then use the right hand only: index finger on A, middle finger on C. The app may say a lead looks wrong. Ignore that for run 3."),
        // was: new Card("step", "Step test, KIT 1", "A known voltage gives the true size of the ECG on each strap.", "7 runs of 7 minutes plus setting up, one sitting", "The run sheet PDF of 21 Dec, the kit, two AA cells, the meter, straps A, B and C",      // 0.151.1 ASK (was)
        new Card("step", "Step test, KIT 1", "A known voltage gives the true size of the ECG on each strap.", "6 runs of 7 minutes plus setting up, one sitting", "The run sheet PDF of 21 Dec, the kit, two AA cells, the meter, straps A, B and C",      // 0.151.1 ASK
            "Wire the kit as the run sheet of 21 Dec shows.",
            "Before run 1: meter on the 2000m range. Measure each AA cell and write both numbers down.",
            "Meter on 200m, across X and the - rail. Switch ON must show 1.5 to 1.6. Switch OFF must show 0.0.",
            "For each strap, tap Start wire check first. You want GOOD.",
            "Runs 1 to 4: strap A at 100, 200, 300 and 400 ohm. Only the jumper moves.",
            "Runs 5 and 6: 100 ohm on strap B, then 100 ohm on strap C, each in its own copy. The way there is below.",
            "Run 7 is optional: strap A at 100 ohm, dry.",
            "In every run start with the switch OFF. ON at 1:00, 3:00 and 5:00. OFF at 2:00, 4:00 and 6:00. A big timer shows the next switch, with a buzz, a beep and a voice 5 seconds before it and at it. The run ends by itself at 7:05.",
            // was: "A form then asks for meter numbers. Skip it with Done. Then Today > Full pull, in the copy that made the run."),      // 0.151.1 ASK (was)
            "Then tap which rung it was. Skip the meter numbers under it with Done. Then Today > Full pull, in the copy that made the run."),      // 0.151.1 ASK
        new Card("breath", "Breath-hold", "How much does holding your breath move the leads?", "2 runs of 2 minutes", "Straps A and C as in L1, the H10. Rest for 5 minutes first",
            "Sit as for L1: strap A on the left wrist, strap C on the LEFT ankle, that ankle across the right knee, a dry cloth between the left wrist and the leg.",
            "Tap Start first. A cuff question may come. Then you have 30 seconds: RIGHT fingertip on A, LEFT fingertip on C.",
            "Run 1: breathe normally to 0:45. Breathe OUT normally and hold to 1:05. Breathe normally to the end.",
            "Run 2, within 10 minutes: the same, but hold after a normal breath IN.",
            "The screen and the voice tell you when. The page's 'no breath hold' line is for the other runs.",
            "Hold only as long as it is comfortable. Stop at once if dizzy."),
        // was: new Card("evening", "4-device evening", "All three straps and the H10 on one heartbeat, lying down.", "4 runs", "Straps A, B and C, the H10, tape, two towels, a cloth, a bed",      // 0.151.1 ASK (was)
        // was: new Card("evening", "4-device evening", "All three straps and the H10 on one heartbeat, lying down.", "3 runs, a 4th is optional", "Straps A, B and C, the H10, tape, two towels, a cloth, a bed",      // 0.151.1 ASK      // 0.154.0 PADS (was)
            // was: "The procedure has its own screen with every step. Tap Open the 4-device evening."),      // 0.154.0 PADS (was)
        // was: new Card("evening", "Gel-pad session", "The P wave at V1 and the Lewis lead, the S dip and U wave at V2, then a 12-lead. Hands off, lying down.", "6 main runs of 2 minutes, then 7 more for a 12-lead", "Straps A, B and C, the H10, gel pads, croc leads, foil, tape, a bed",      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
        new Card("evening", "Gel-pad session", "The P wave at V1 and the Lewis lead, the S dip and U wave at V2, then a 12-lead. Hands off, lying down.", "A test of one minute, then 1 recording of about 10 minutes", "Straps A, B and C, the H10, gel pads, croc leads, foil, tape, a bed",      // 0.154.0 PADS      // 0.155.0 CHEST3
            "The session has its own screen with every step. Tap Open the gel-pad session."),      // 0.154.0 PADS
    };

    static final String STEP_BC = "In MG Heart B, then in MG Heart C: ECG tab > Start ECG reading. Tap the countdown to cancel it. Then READING SETUP > Lab: tests A to F > S   Simulator and scale lab > Open. First 3   Wire check > Start, then B   Cell steps > Start.";
    static final String STEP_SWITCH = "If row S is missing: You > Research and tests > RESEARCH > Open > Scale lab (S) in the ECG Lab.";
    static final String ONLY_A = "The list runs in copy A (MG Heart). This copy starts and stops by itself in a lead run.\n\nFor its part of the step test: ECG tab > Start ECG reading. Tap the countdown to cancel it. Then READING SETUP > Lab: tests A to F > S   Simulator and scale lab > Open. First 3   Wire check > Start, then B   Cell steps > Start.\n\n" + STEP_SWITCH;
    static final String ONLY_H = "The list runs in copy A (MG Heart). This copy records the Polar H10 only.";

    static Card card(String id) { for (Card c : CARDS) if (c.id.equals(id)) return c; return null; }

    /** The plain tag of a run started with this step id; "" = an ordinary run (run 1 of the ankle pair is an ordinary L1). */
    static String tagOf(String stepId) {
        // was: if (LeadPads.S_HOLD.equals(stepId)) return "V2 breath held out"; if (LeadPads.S_SIT.equals(stepId)) return "V2 sitting up"; if (LeadPads.S_V2B.equals(stepId)) return "V2 again";      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
        if (LeadPads.missingStep(stepId)) return "missing places"; if (LeadPads.X3.equals(stepId) || LeadPads.O3.equals(stepId)) return "same pads again"; if (LeadPads.S_HOLD.equals(stepId)) return "V2 breath held out"; if (LeadPads.S_SIT.equals(stepId)) return "V2 sitting up"; if (LeadPads.S_V2B.equals(stepId)) return "V2 again";      // 0.154.0 PADS      // 0.155.0 CHEST3
        if (RA2.equals(stepId)) return "right ankle";
        if (RA3.equals(stepId)) return "right ankle, right hand only";
        if (BOUT.equals(stepId)) return "breath held out";
        if (BIN.equals(stepId)) return "breath held in";
        return "";
    }
    /** Run 3 of the ankle pair: the right hand touches both clasps, so strap C reads lead II (right leg minus right arm), not the III its role in L1 says. The packet in memory gets its true lead; the file stays. */
    static final String ROLE_RA3_C = "II: right ankle, right middle finger on the clasp";
    static boolean trueLead(LeadPacket p, String stepId) { if (p == null || !RA3.equals(stepId) || !"C".equals(p.letter)) return false; p.role = ROLE_RA3_C; return true; }
    static boolean rightAnkle(String tag) { return tag != null && tag.startsWith("right ankle"); }

    /** The open card: the first that is not done; -1 = all done. */
    static int nextOpen(boolean[] done) { for (int i = 0; i < CARDS.length; i++) if (done == null || i >= done.length || !done[i]) return i; return -1; }

    static String progress(boolean[] done) {
        int n = 0; if (done != null) for (boolean b : done) if (b) n++;
        int i = nextOpen(done);
        return i < 0 ? "All " + CARDS.length + " done. Send them at the bottom." : n + " of " + CARDS.length + " done. Next: " + CARDS[i].title;
    }

    /** The line over the second run of a pair: firstAt / secondAt = the shared starts (0 = not started from this page). */
    static String pairLine(long firstAt, long secondAt, long now) {
        if (firstAt <= 0L || now < firstAt) return "";
        if (secondAt > firstAt) { long g = (secondAt - firstAt) / 60000L; return "Run 2 came " + g + " min after run 1" + (secondAt - firstAt <= PAIR_MS ? ": good." : ": past 10 minutes. Say so when you send."); }
        long m = (now - firstAt) / 60000L;
        if (now - firstAt > 6L * 3600000L) return "";
        return now + TriGo.LEAD_MS - firstAt <= PAIR_MS ? "Run 1 started " + m + " min ago. Start run 2 before 10 minutes are up." : "Run 1 started " + m + " min ago, past 10 minutes. Repeat run 1 first.";
    }

    // ------------------------------------------------------------------ the breath-hold cues (seconds of the run since its shared start)
    static final int HOLD_FROM = 45, HOLD_TO = 65, WARN_S = 5;

    /** The line on the screen for second s of a breath-hold run ("" for any other step). */
    static String breathLine(String stepId, int s) {
        boolean out = BOUT.equals(stepId);
        if (!out && !BIN.equals(stepId) || s < 0) return "";
        String way = out ? "OUT" : "IN";
        if (s < HOLD_FROM - WARN_S) return "Breathe normally. Hold in " + (HOLD_FROM - s) + " s.";
        if (s < HOLD_FROM) return "Get ready: a normal breath " + way + ", then hold. " + (HOLD_FROM - s) + " s.";
        if (s < HOLD_TO) return "HOLD after breathing " + way + ". " + (HOLD_TO - s) + " s left. Stop if it is not comfortable.";
        return "Breathe normally to the end.";
    }

    /** What the voice says when the run goes from second prev to second s ("" = nothing). A cue missed by more than 2 s is not said late. */
    static String breathSay(String stepId, int prev, int s) {
        boolean out = BOUT.equals(stepId);
        if (!out && !BIN.equals(stepId)) return "";
        String way = out ? "out" : "in";
        if (hit(HOLD_FROM - WARN_S, prev, s)) return "In five seconds, breathe " + way + " normally, and hold.";
        if (hit(HOLD_FROM, prev, s)) return "Breathe " + way + ", and hold.";
        if (hit(HOLD_TO, prev, s)) return "Breathe normally.";
        return "";
    }
    static boolean hit(int at, int prev, int s) { return prev < at && s >= at && s - at <= 2; }

    // ------------------------------------------------------------------ tilt words (TILTWORD)
    /** "Recorded fine. Ankle was tilted 31 degrees: compare with care." */
    static String tiltDone(String site, double tilt) {
        String part = PostureCheck.THIGH_L.equals(site) ? "Thigh strap" : "Ankle";
        return "Recorded fine. " + part + " was tilted" + (Double.isNaN(tilt) ? "" : String.format(Locale.UK, " %d degrees", Math.round(tilt))) + ": compare with care.";
    }
    /** True when every strap of the run is done with at least 90 % of the run's length in contact. */
    static boolean recordedWell(int[] states, int[] contactS, int targetS) {
        if (states == null || contactS == null || states.length == 0) return false;
        for (int i = 0; i < states.length; i++) if (states[i] != LeadLive.DONE || contactS[i] < 0.9 * targetS) return false;
        return true;
    }
    /** A Bridge card's posture word for the screen: a check outside its limit is not a failed run. The notes keep posture_check passed / failed / not_checked. */
    static String postureShown(String w) { return w == null ? null : w.replace("posture failed", "strap moved or tilted: compare with care"); }

    static List<String> stepIds() { List<String> l = new ArrayList<>(); for (String s : new String[] { RA1, RA2, RA3, BOUT, BIN }) l.add(s); return l; }
}
