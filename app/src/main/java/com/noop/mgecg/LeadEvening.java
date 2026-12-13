package com.noop.mgecg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

// FILE VERSION 0.136.0 (12 Dec 2026, part L): NEW. The 4-device evening, his request of 12 Dec ("Give me best combination using all 4. And include procedure into the app"): straps A, B, C and the Polar H10,
// one guided evening (leadmatrix/recommendation.md as decided: R1 = L1 seated, R2 = LBV1, R3 = LBV2 with only B moved, R4 = LBV1 again within 30 minutes of R2, then bundle and send for lbscore.py; LBV3 .. LBV6
// optional for the stitched 12-lead with the H10 untouched). This class holds the steps, their exact words and the arithmetic of the screen (the 4-minute wait, the minutes since R2, the progress, tonight's
// zip names); LeadEveningPage draws it in copy A. Progress lives in SharedPreferences "lead_evening" (keys below); nothing else is stored and no data is touched. Pure Java (tested off the phone).
// Review L: step 1 says all three copies need 0.136.0 (M-a); fresh() (a stored tick / time counts for 6 hours, M-c); sinceR2 checks the 30 minutes against R4's start (actual once armed, else a tap now +
// TriGo.LEAD_MS) and gives the time left to tap; startKey (the step whose armed start is kept).
// PLACEMENT OF 13 DEC (decided, ergo2/solution.md section 3: the clasp sits on the pod, the wire-free "drawn-in bridge"): R1 = L1 seated with the H10 module at the front edge of the left armpit; then the
// H10 belt is turned so its module sits at the back (or taken off); R2 = LBV3, R3 = LBV2 (a stretch: skip it if it strains), R4 = LBV3 again within 30 minutes of R2 (the anchor stays on step 'r2'); the
// optional step only says that V1 and V4 to V6 wait for the wired layout (no button).
// Integration fix M6 (13 Dec): step 7 names the scorer as lbscore12.py / any lbscore*.py (the newest is run); the line under it is LeadBridge.TERMUX (LeadEveningPage shows and copies it).
final class LeadEvening {
    private LeadEvening() { }

    static final String TITLE = "4-device evening (procedure)";
    static final String WHY = "Straps A, B, C and the Polar H10 in one evening: L1 seated, then the Bridge lying down at V3, V2 (skip it if it strains) and V3 again, then bundle and send for lbscore.py. One card a step, each with its Done tick.";
    static final String ONLY_A = "The procedure runs in copy A (MG Heart): its Lead runs page, 4-device evening. This copy starts and stops by itself when copy A starts a run.";

    /** SharedPreferences of the procedure (progress only). */
    static final String PREFS = "lead_evening";
    static final String K_DONE = "done_", K_DONE_MS = "done_ms_", K_WAIT = "wait_ms", K_R2 = "r2_ms", K_R4 = "r4_ms";
    static final long WAIT_MS = 4L * 60L * 1000L, REPEAT_MS = 30L * 60L * 1000L, TONIGHT_MS = 6L * 3600L * 1000L;
    static final String MORE_SITES = TriGo.LB_WIRED;      // 13 Dec: the other chest sites wait for the wired layout

    /** One step: its id (the prefs key), number, title, exact text, the run its button starts ("" = none) and whether it is optional. */
    static final class Step {
        final String id, title, text, run; final boolean optional;
        Step(String id, String title, String text, String run, boolean optional) { this.id = id; this.title = title; this.text = text; this.run = run; this.optional = optional; }
    }

    static final Step[] STEPS = {
        new Step("h10", "H10 on",
                "All three copies (A, B and C) need MG Heart 0.136.0 for the LB runs: install all three 0.136.0 APKs first. Wet the H10 pads. Belt just under the nipples; module at the front edge of the LEFT armpit (on the vertical line down from the front fold of the armpit). Start it on the card below and wait until it says recording. Worn like this for R1; before the Bridge set-up its belt is turned so the module sits at the back (step 3). It keeps recording all evening.", "", false),
        new Step("r1", "R1 = L1, seated as usual",
                "Run L1 exactly as usual: its words and checklist are below, the button starts it as the Lead runs page does. Put a folded sock between the left upper arm and the H10 module.", "L1", false),
        new Step("setup", "Bridge set-up",
                "• Shorts on; a dry towel with a hole for B's clasp, a cloth, a second towel, water and tape (plaster or micropore) to hand.\n"
                + "• H10: turn its belt so the module sits at the BACK just left of the spine (or take it off). Copy A keeps recording.\n"
                + "• Strap A: from the left wrist to the left upper arm, band level with your nipple, pod turned toward your breastbone.\n"
                + "• Strap C: off the ankle, band closed; pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up.\n"
                + "• Strap B at " + TriGo.lbWhere("V3") + ". Wet the skin, clip the hair, tape the pod (plaster or micropore); clasp up through the hole of the towel over the chest.\n"
                + "• Lie on your back, one pillow, legs straight.\n"
                + "• Wait 4 minutes after taping: start the timer below.", "", false),
        new Step("r2", "R2 = LBV3",
                TriGo.LB_POSTURE + " In the first 10 s press all fingertips firmly for 2 s (the clock marker), then relax. Keep still: the run stops after 2 minutes of contact.", "LBV3", false),
        new Step("r3", "R3 = LBV2 (skip it if it strains)",
                TriGo.LB_V2 + " V2: the 4th intercostal space at the LEFT edge of the breastbone. Re-wet the skin and re-tape; C and the H10 stay where they are. Same posture otherwise, same 2 s press. Skipped: tick Done and go on to R4.", "LBV2", false),
        new Step("r4", "R4 = LBV3 again",
                "Move strap B back to V3 (the same skin spot) and A's band back down level with your nipple (right index on A's clasp again), within 30 minutes of R2. C and the H10 untouched. Same posture, same 2 s press.", "LBV3", false),
        new Step("send", "Bundle and send",
                "The Full pull of each copy goes into one zip by itself once every copy of the run has pulled: Download/MGpull/MG_run_<run>_<date>_<time>.zip (the ECG page's pill says 'One zip for the run'). If a copy's pull failed, open that copy and tap Send on its reading. Send tonight's zips in the chat. Then, with the scorer in Downloads (lbscore12.py; any lbscore*.py, the newest is run), in Termux:", "", false),
        new Step("more", "Optional: the other chest sites",
                MORE_SITES + ". They need no button tonight: the drawn-in bridge is set up for V3 and V2.", "", true),
    };

    /** The step ids in their order. */
    static List<String> order() { List<String> o = new ArrayList<>(); for (Step s : STEPS) o.add(s.id); return o; }
    static int indexOf(String id) { for (int i = 0; i < STEPS.length; i++) if (STEPS[i].id.equals(id)) return i; return -1; }
    /** The optional step's runs (one button each). 13 Dec: none (V1 and V4 to V6 wait for the wired layout). */
    static final String[] MORE_RUNS = { };

    /** "4:00 to wait" (not started), "3:12 left", "4 minutes are up: lie still and go to step 4". */
    static String waitText(long startMs, long now) {
        if (startMs <= 0L) return "4:00 to wait after taping";
        long left = startMs + WAIT_MS - now;
        if (left <= 0L) return "4 minutes are up: lie still and go to step 4";
        long s = (left + 999L) / 1000L;
        return String.format(Locale.UK, "%d:%02d left", s / 60, s % 60);
    }
    static boolean waitOver(long startMs, long now) { return startMs > 0L && now >= startMs + WAIT_MS; }

    /** The line of step 6. r2Ms = R2's shared start, r4Ms = R4's (0 = none): each is stamped when its start from this screen is ARMED (LeadPage's flight takes the shared start; review L,
     *  low L1: a refused start stamps nothing; a start cancelled during its countdown keeps its time until that step is armed again). The 30-minute check is against R4's start: its actual shared start once R4 has started after R2, before that a Start tapped now
     *  (now + TriGo.LEAD_MS, the start delay of every run). The time left is the time left to TAP Start, rounded down ("under a minute" below 60 s). */
    static String sinceR2(long r2Ms, long r4Ms, long now) {
        if (r2Ms <= 0L) return "R2 has not been started from this screen yet.";
        if (r4Ms > r2Ms) {
            long g = (r4Ms - r2Ms) / 60000L;
            return repeatLate(r2Ms, r4Ms) ? "R4 started " + g + " min after R2: past the 30-minute limit. The repeat did not test the same set-up; say so when you send." : "R4 started " + g + " min after R2: within the 30-minute limit.";
        }
        if (now < r2Ms) return "R2 starts in under a minute.";
        long m = (now - r2Ms) / 60000L, at = now + TriGo.LEAD_MS;
        if (repeatLate(r2Ms, at)) return "R2 started " + m + " min ago: a Start now begins R4 past the 30-minute limit. The repeat no longer tests the same set-up; run it now and say so when you send.";
        long left = r2Ms + REPEAT_MS - at;
        return "R2 started " + m + " min ago: tap Start within " + (left < 60000L ? "under a minute" : (left / 60000L) + " min") + " (R4 starts " + (TriGo.LEAD_MS / 1000L) + " s after the tap, within 30 minutes of R2).";
    }
    /** True when R4's start (actual, or a tap now + TriGo.LEAD_MS) is more than 30 minutes after R2's. */
    static boolean repeatLate(long r2Ms, long r4StartMs) { return r2Ms > 0L && r4StartMs - r2Ms > REPEAT_MS; }
    /** The prefs key a step's armed shared start is kept under ("" = none): R2 and R4 only. */
    static String startKey(String stepId) { return "r2".equals(stepId) ? K_R2 : "r4".equals(stepId) ? K_R4 : ""; }

    /** Review L (M-c): a stored tick, timer or start time counts only within 6 hours of the moment it was set (TONIGHT_MS); older, the screen shows that step fresh (the prefs stay until Reset). */
    static boolean fresh(long ms, long now) { return ms > 0L && now - ms >= -60000L && now - ms < TONIGHT_MS; }

    /** The first step that is not ticked and not optional (-1 = all done). */
    static int nextStep(boolean[] done) {
        for (int i = 0; i < STEPS.length; i++) if (!STEPS[i].optional && (done == null || i >= done.length || !done[i])) return i;
        return -1;
    }
    /** "Next: step 3 of 7, Bridge set-up" / "All 7 steps done (step 8 is optional)". */
    static String progressLine(boolean[] done) {
        int n = 0; for (Step s : STEPS) if (!s.optional) n++;
        int i = nextStep(done);
        if (i < 0) return "All " + n + " steps done (step " + STEPS.length + " is optional)";
        return "Next: step " + (i + 1) + " of " + n + ", " + STEPS[i].title;
    }

    /** The zip names the home copy makes for tonight's runs (L1 and the Bridge runs of the last 6 hours, from the packets this copy holds), in time order: LeadCue.bundleName of each run's shared start. */
    static List<String> zipNames(List<LeadPacket> all, long now, TimeZone tz) {
        Map<String, Long> at = new LinkedHashMap<>(); Map<String, String> run = new LinkedHashMap<>();
        if (all != null) for (LeadPacket p : all) {
            if (p == null || p.triAt <= 0L || !("L1".equals(p.run) || TriGo.isBridgeRun(p.run))) continue;
            if (p.triAt > now + 60000L || now - p.triAt > TONIGHT_MS) continue;
            at.put(p.key(), p.triAt); run.put(p.key(), p.run);
        }
        List<Map.Entry<String, Long>> l = new ArrayList<>(at.entrySet());
        java.util.Collections.sort(l, new java.util.Comparator<Map.Entry<String, Long>>() { @Override public int compare(Map.Entry<String, Long> a, Map.Entry<String, Long> b) { return Long.compare(a.getValue(), b.getValue()); } });
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Long> e : l) out.add(LeadCue.bundleName(run.get(e.getKey()), e.getValue(), tz));
        return out;
    }

    /** "Tonight: L1 21:05 · LBV1 21:20 · LBV2 21:31" from the runs of the last 6 hours (time order); "No run of tonight in this copy yet." when none. */
    static String tonightLine(List<LeadPacket> all, long now, TimeZone tz) {
        Map<String, Long> at = new LinkedHashMap<>(); Map<String, String> run = new LinkedHashMap<>();
        if (all != null) for (LeadPacket p : all) {
            if (p == null || !("L1".equals(p.run) || TriGo.isBridgeRun(p.run))) continue;
            long ms = p.triAt > 0L ? p.triAt : p.startMs;
            if (ms <= 0L || ms > now + 60000L || now - ms > TONIGHT_MS) continue;
            Long was = at.get(p.key()); if (was == null || ms < was) at.put(p.key(), ms); run.put(p.key(), p.run);
        }
        if (at.isEmpty()) return "No run of tonight in this copy yet.";
        List<Map.Entry<String, Long>> l = new ArrayList<>(at.entrySet());
        java.util.Collections.sort(l, new java.util.Comparator<Map.Entry<String, Long>>() { @Override public int compare(Map.Entry<String, Long> a, Map.Entry<String, Long> b) { return Long.compare(a.getValue(), b.getValue()); } });
        StringBuilder sb = new StringBuilder("Tonight: ");
        for (int i = 0; i < l.size(); i++) sb.append(i == 0 ? "" : "  ·  ").append(run.get(l.get(i).getKey())).append(' ').append(TriGo.clock(l.get(i).getValue(), tz == null ? TimeZone.getDefault() : tz).substring(0, 5));
        return sb.toString();
    }
}
