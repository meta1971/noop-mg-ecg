package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) NEW. The gel-pad session: straps A, B and C with their clasps wired to gel pads (croc leads), nothing in the hands, lying down, the Polar H10 on. The run codes with
//   their words (PDL1 wire check, PDV1 .. PDV6 chest sites, PDLW the Lewis lead for the P wave), the steps of the session, what the voice says at 8 s and 12 s (the clock marks), the wire check's verdict, how many
//   of the session's runs are held, and the P wave and S dip of an averaged beat. The older runs are not changed. No Android classes, no strap command; tested off the phone (LeadPadsTest).
// 0.155.0 CHEST3 (26 Dec 2026): the guided session comes first (LeadClip, result Lead12): a test (run PDT), then one recording of nine places with one clip (PDX); when the test fails, own clip (PDY); STEPS (one strap at a time, 13 runs) stays as it was. ONE_STEPS and OWN_STEPS are their steps.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class LeadPads {
    private LeadPads() { }

    static final String TITLE = "Gel-pad session: P wave, S dip, 12-lead";
    static final String WHY = "Pads and leads in place of fingers, so your hands rest. V1 and the Lewis lead for the P wave, V2 for the S dip and the U wave, V3 to V6 for a 12-lead.";
    static final String ONLY_A = "The gel-pad session runs in copy A (MG Heart): ECG tab, Lead runs. This copy starts and stops by itself when copy A starts a run.";
    // was: static final String NEW_RUN_NOTE = "Gel-pad runs need MG Heart 0.154.0 in every copy (A, B and C). Update every copy, then run it again.";      // 0.155.0 GELVER (was)
    static final String NEW_RUN_NOTE = "Gel-pad runs need MG Heart 0.155.0 in every copy (A, B and C). Update every copy, then run it again."; // 0.155.0 GELVER
    /** The chips of the Lead runs page. */
    // was: static final String[] CODES = { "PDL1", "PDV1", "PDLW", "PDV2", "PDV3", "PDV4", "PDV5", "PDV6" };      // 0.155.0 CHEST3 (was)
    static final String[] CODES = { "PDL1", "PDV1", "PDLW", "PDV2", "PDV3", "PDV4", "PDV5", "PDV6", "PDT", "PDX", "PDY" };      // 0.155.0 CHEST3
    static final String WIRED = "clasp wired to a gel pad on ";

    // ------------------------------------------------------------------ the codes
    // was: static boolean is(String r) { if (r != null) for (String c : CODES) if (c.equals(r)) return true; return false; }      // 0.155.0 CHEST3 (was)
    static boolean is(String r) { if (LeadClip.is(r)) return true; if (r != null) for (String c : CODES) if (c.equals(r)) return true; return false; }      // 0.155.0 CHEST3
    static boolean lewis(String r) { return "PDLW".equals(r); }
    // 0.155.0 CHEST3 begin
    /** Lying down with nothing in the hands: every gel-pad run but the seated wire check. */
    static boolean handsOff(String r) { return is(r) && !"PDL1".equals(r); }
    // 0.155.0 CHEST3 end
    /** The runs lying down with strap B on the chest (all but the seated wire check). */
    // was: static boolean chest(String r) { return is(r) && !"PDL1".equals(r); }      // 0.155.0 CHEST3 (was)
    static boolean chest(String r) { return is(r) && !"PDL1".equals(r) && !LeadClip.TEST.equals(r); }      // 0.155.0 CHEST3
    /** Where strap B's pod is taped: V1 .. V6 (V1 in the Lewis run too); "" for every other run. */
    // was: static String site(String r) { return !chest(r) ? "" : lewis(r) ? "V1" : r.substring(2); }      // 0.155.0 CHEST3 (was)
    static String site(String r) { return !chest(r) || LeadClip.is(r) ? "" : lewis(r) ? "V1" : r.substring(2); }      // 0.155.0 CHEST3
    /** What strap B records: "V1 minus RA" / "the Lewis lead". */
    // was: static String lead(String r) { return lewis(r) ? "the Lewis lead" : site(r) + " minus RA"; }      // 0.155.0 CHEST3 (was)
    static String lead(String r) { return LeadClip.is(r) ? "every chest lead" : lewis(r) ? "the Lewis lead" : site(r) + " minus RA"; }      // 0.155.0 CHEST3
    static String rawName(String r) { return lewis(r) ? "Lewis" : site(r) + "-RA raw"; }

    static String title(String r) {
        if ("PDL1".equals(r)) return "Wire check: L1 with one gel pad";
        if (lewis(r)) return "Gel pads, Lewis lead: the P wave";
        if (LeadClip.is(r)) return LeadClip.TEST.equals(r) ? "The test: three straps on one arm pad" : LeadClip.own(r) ? "Own clip: 12 leads in one recording" : "One clip: 12 leads in one recording";      // 0.155.0 CHEST3
        return !chest(r) ? "" : "Gel pads, chest " + site(r) + ("V1".equals(site(r)) ? ": P wave" : "V2".equals(site(r)) ? ": S dip" : "");
    }
    static String why(String r) {
        if ("PDL1".equals(r)) return "The same two leads as L1, with a pad and a lead in place of the left fingertip. If it agrees with L1, the pads can be trusted.";
        if (lewis(r)) return "Strap B reads along the right side of the breastbone, over the upper chambers. The P wave should stand out against a smaller main beat.";
        if (LeadClip.is(r)) return LeadClip.TEST.equals(r) ? "One minute with the clip on the arm pad, lifted once for 5 seconds. Strap A must show lead I, strap C lead II and strap B almost nothing. Then the three straps work together." : "The straps stay on both wrists and the ankle. One clip goes from pad to pad, a minute each. " + (LeadClip.own(r) ? "Only strap B reads the chest; A and C give leads I and III all the time." : "Every lead comes from the same beats, so nothing is borrowed from another run.");      // 0.155.0 CHEST3
        if (!chest(r)) return "";
        String v = site(r);
        return ("V1".equals(v) ? "V1 looks at the upper chambers from the right. " : "V2".equals(v) ? "V2 is where the S dip should be deepest and a U wave easiest to see. " : "") + "A gives lead I, C lead III, B the chest at " + v + " against the right arm, all on the same beats.";
    }
    /** The chest sites in plain words, always from HIS side. */
    static String where(String v) {
        if ("V1".equals(v)) return "V1: the 4th gap between the ribs, YOUR RIGHT edge of the breastbone";
        if ("V2".equals(v)) return "V2: the 4th gap between the ribs, YOUR LEFT edge of the breastbone";
        if ("V3".equals(v)) return "V3: on your left, halfway between V2 and V4";
        if ("V4".equals(v)) return "V4: the 5th gap between the ribs, below the middle of your LEFT collarbone";
        if ("V5".equals(v)) return "V5: level with V4, in line with the front of your LEFT armpit";
        if ("V6".equals(v)) return "V6: level with V4, in line with the middle of your LEFT armpit";
        return "";
    }
    static final String BELT = "If the belt is in the way, slide the belt down, not B up. Keep B 1 cm clear of it.";
    static final String CLASPS = "On each wired clasp: foil folded twice over it, a croc on the foil, tape round it, two layers of tape or cloth under it so it can not touch skin. Metal, foil, gel and water stay 1 cm from every sensor.";
    static final String HANDS_OFF = "Hands relaxed, touching nothing";
    static String how(String r) {
        if (LeadClip.is(r)) return "Lie on your back, one pillow, legs straight, arms beside you. Strap A on the left wrist, B on the right wrist, C on the left ankle, sensors on the skin, the three clasps kept off the skin. " + (LeadClip.own(r) ? "A's lead goes to the arm pad, C's lead to a pad on the left forearm, B's lead is the clip. It starts on V1; the voice says when it goes to V2, V3, V4, V5, V6, V2 again and the top pad. " : "Their three leads are joined to one clip. " + (LeadClip.TEST.equals(r) ? "The clip is on the arm pad; after 25 seconds the voice says lift it, 5 seconds later put it back. " : "It starts on the arm pad; the voice says when it goes to V1, V2, V3, V4, V5, V6, V2 again and the top pad. ")) + CLASPS + " H10 on, belt low. " + (LeadClip.TEST.equals(r) ? "It stops by itself after about a minute." : "One recording of about 10 minutes; it stops by itself.");      // 0.155.0 CHEST3
        if ("PDL1".equals(r)) return "Sit as for L1: strap A on the left wrist, strap C on the left ankle, left ankle resting on the right knee, a dry cloth between the left wrist and the ankle. RIGHT fingertip on A's clasp. C's clasp goes by a croc lead to a gel pad on the back of the left forearm, 3 cm or more from A's band; the left hand stays off every clasp. " + CLASPS + " " + TriGo.STILL + " A records lead I, C lead III.";
        if (!chest(r)) return "";
        return "Lie on your back, one pillow, legs straight. Strap A on the left wrist, its clasp wired to a pad on the back of the right forearm. Strap C taped skin side down on the front of the left thigh, its clasp wired to a pad on the back of the left forearm. "
                + "Strap B taped at " + where(site(r)) + "; its clasp wired to a pad " + (lewis(r) ? "at the top of the breastbone, right side" : "on the inside of the right upper arm") + ". H10 on, belt low. " + CLASPS + " " + HANDS_OFF + ". The voice says when: left fist 2 seconds at 0:08, right fist 2 seconds at 0:12. " + TriGo.STILL
                + " A records lead I, C lead III, B " + (lewis(r) ? "the Lewis lead" : "the chest at " + site(r) + " against the right arm") + ".";
    }
    static String role(String r, String letter) {
        if (!is(r) || letter == null) return "";
        if ("PDL1".equals(r)) return "A".equals(letter) ? "I: left wrist, right fingertip on the clasp" : "C".equals(letter) ? "III: left ankle, " + WIRED + "the back of the left forearm" : "not used";
        if (LeadClip.is(r)) return LeadClip.role(r, letter);      // 0.155.0 CHEST3
        if ("A".equals(letter)) return "I: left wrist, " + WIRED + "the back of the right forearm";
        if ("C".equals(letter)) return "III: pod skin side DOWN, taped on the bare front of the left thigh, " + WIRED + "the back of the left forearm";
        if ("B".equals(letter)) return (lewis(r) ? "Lewis" : site(r) + " minus RA") + ": pod taped at " + site(r) + ", " + WIRED + (lewis(r) ? "the top of the breastbone, right side" : "the inside of the right upper arm");
        return "not used";
    }
    /** Where the pad of this role sits ("the back of the right forearm"); "" when the role has no pad. */
    static String pad(String role) { int k = role == null ? -1 : role.indexOf(WIRED); return k < 0 ? "" : role.substring(k + WIRED.length()); }
    /** The same, short enough for a row: "pad, right forearm". */
    static String padShort(String role) { String p = pad(role).replace("the back of the ", "").replace("the inside of the ", "").replace("the top of the breastbone, right side", "top of breastbone"); return p.isEmpty() ? "" : "pad, " + p; }

    static String need(String r) {
        if (LeadClip.is(r)) return "straps A, B and C, the H10, " + (LeadClip.TEST.equals(r) ? "1 gel pad" : LeadClip.own(r) ? "9 gel pads" : "8 gel pads") + ", croc leads, foil, tape, water, a pen, a bed";      // 0.155.0 CHEST3
        return "PDL1".equals(r) ? "straps A and C, one gel pad, one croc lead, foil, tape, a dry cloth" : "straps A, B and C, the H10, 4 gel pads, three croc leads, foil, tape, water, a pen, a bed";
    }
    static List<String> checklist(String r) {
        List<String> o = new ArrayList<>(); if (!is(r)) return o;
        o.add("Phone unplugged, no strap charging, 1 m from mains leads");
        if (LeadClip.is(r)) { o.add(SAFE); o.add("On your back, one pillow, legs straight, arms beside you; H10 belt low"); o.add("A left wrist, B right wrist, C left ankle, sensors wet"); o.add(LeadClip.TEST.equals(r) ? "The arm pad on, the clip on it" : "V1 to V6 and the top pad on, the arm pad on" + (LeadClip.own(r) ? ", one pad on the left forearm" : "")); o.add(CLASPS); o.add(LeadClip.own(r) ? "A's lead on the arm pad, C's on the left forearm, B's clip on V1" : "The three leads joined, the join on a dry cloth, the clip on the arm pad"); o.add("Keep still; quiet breathing, no talking"); return o; }      // 0.155.0 CHEST3
        if ("PDL1".equals(r)) {
            o.add("Sit exactly as in the L1 just before: do not move A or C"); o.add("C's clasp to the pad on the back of the left forearm, 3 cm or more from A's band"); o.add("RIGHT fingertip on A's clasp; left hand off every clasp"); o.add(CLASPS);
        } else {
            o.add("On your back, one pillow, legs straight; H10 belt low"); o.add("A on the left wrist, clasp to the pad on the back of the right forearm"); o.add("C taped skin side down on the front of the left thigh, clasp to the pad on the back of the left forearm");
            o.add("B taped at " + where(site(r)) + ". Wet the sensor, dry the skin round it"); o.add(lewis(r) ? "B's clasp to the pad at the top of the breastbone, right side" : "B's clasp to the pad on the inside of the right upper arm");
            o.add(CLASPS); o.add(HANDS_OFF);
        }
        o.add("Keep still; quiet breathing, no talking");
        return o;
    }

    // ------------------------------------------------------------------ the clock marks
    static final int LEFT_S = 8, RIGHT_S = 12, HOLD_S = 2;
    /** What the voice says when a lying run goes from second prev to second s ("" = nothing). */
    // was: static String say(String run, String step, int prev, int s) {      // 0.155.0 CHEST3 (was)
    static String say(String run, String step, int prev, int s) { if (LeadClip.is(run)) return "";      // 0.155.0 CHEST3
        if (!chest(run)) return "";
        if (S_HOLD.equals(step)) { String b = RunsToDo.breathSay(RunsToDo.BOUT, prev, s); if (!b.isEmpty()) return b; }
        if (RunsToDo.hit(LEFT_S, prev, s)) return "Left fist.";
        if (RunsToDo.hit(LEFT_S + HOLD_S, prev, s)) return "Relax.";
        if (RunsToDo.hit(RIGHT_S, prev, s)) return "Right fist.";
        if (RunsToDo.hit(RIGHT_S + HOLD_S, prev, s)) return "Relax. Keep still.";
        return "";
    }
    // was: static String line(String run, String step, int s) {      // 0.155.0 CHEST3 (was)
    static String line(String run, String step, int s) { if (LeadClip.is(run)) return "";      // 0.155.0 CHEST3
        if (!chest(run) || s < 0) return "";
        if (S_HOLD.equals(step) && s >= RIGHT_S + HOLD_S) return RunsToDo.breathLine(RunsToDo.BOUT, s);
        if (s < LEFT_S) return "Keep still. Left fist in " + (LEFT_S - s) + " s.";
        if (s < LEFT_S + HOLD_S) return "LEFT FIST: squeeze hard.";
        if (s < RIGHT_S) return "Relax. Right fist in " + (RIGHT_S - s) + " s.";
        if (s < RIGHT_S + HOLD_S) return "RIGHT FIST: squeeze hard.";
        return "Relax. Keep still to the end.";
    }

    // ------------------------------------------------------------------ the session
    static final String S_L1 = "pd_l1", S_WIRE = "pd_w", S_V1 = "pd_v1", S_LEWIS = "pd_lw", S_V1B = "pd_v1b", S_V2 = "pd_v2", S_V3 = "pd_v3", S_V4 = "pd_v4", S_V5 = "pd_v5", S_V6 = "pd_v6", S_V2B = "pd_v2b", S_HOLD = "pd_hold", S_SIT = "pd_sit";
    static final long SESSION_MS = 6L * 3600000L, WAIT_MS = 4L * 60000L; static final int WANT = 6;
    static final class Step {
        final String id, title, run; final String[] text; final boolean more;      // more = after the six main runs
        Step(String id, String title, String run, boolean more, String... text) { this.id = id; this.title = title; this.run = run; this.more = more; this.text = text; }
    }
    static final Step[] STEPS = {
        // was: new Step("ready", "Get ready", "", false, "MG Heart 0.154.0 in all three copies.", "Unplug the phone. No strap on its charger. Stay 1 m from mains leads.", "H10 on, belt low. Start it here:"),      // 0.155.0 GELVER (was)
        new Step("ready", "Get ready", "", false, "MG Heart 0.155.0 in all three copies.", "Unplug the phone. No strap on its charger. Stay 1 m from mains leads.", "H10 on, belt low. Start it here:"), // 0.155.0 GELVER
        new Step(S_L1, "Run 1: L1 as usual", "L1", false, "Seated, as always: ankle across the knee, right fingertip on A, left fingertip on C.", "Then keep sitting. Do not move A or C."),
        new Step(S_WIRE, "Run 2: the same with one pad", "PDL1", false, "Wipe the back of your left forearm with water and dry it. Press a gel pad on for 10 seconds, 3 cm or more from A's band.", "Fold foil twice over C's clasp and put a croc on it, with tape under the clasp so it can not touch skin. The other end goes on the pad.", "Right fingertip on A. Left hand off. Start within 15 minutes of run 1."),
        new Step("setup", "Lie down and connect", "", false, "Clip any hair where a strap or a pad goes. Wipe the pad places with water, dry them, press each pad on for 10 seconds.",
                "A: left wrist. Its clasp goes to a pad on the back of the right forearm.", "C: off the ankle, sensor wet, taped skin side down on the front of the left thigh. Its clasp goes to the pad on the back of the left forearm.",
                "B: wet the sensor and tape it at V1. Find the bump near the top of the breastbone. The gap just below it is the 2nd. Count down to the 4th, YOUR right edge of the bone. Its clasp goes to a pad on the inside of the right upper arm.",
                // was: "A and B get foil, croc and tape like C. Metal and gel stay 1 cm from every sensor. Tape the leads flat.", "Lie on your back and wait 4 minutes."),      // 0.155.0 SPARESTRAP (was)
                "A and B get foil, croc and tape like C. Metal and gel stay 1 cm from every sensor. Tape the leads flat.", "A spare chest strap can hold B down, over the tape: inside out and dry, its snaps off the sensor, clear of the belt. Use it for all chest runs or for none.", "Lie on your back and wait 4 minutes."), // 0.155.0 SPARESTRAP
        new Step(S_V1, "Run 3: V1", "PDV1", false, "Hands relaxed, touching nothing. The voice says when to squeeze each fist.", "Afterwards look below: A, B and C must all be there. If one is missing, stop and send."),
        new Step(S_LEWIS, "Run 4: Lewis lead, for the P wave", "PDLW", false, "Press a NEW pad at the top of the breastbone, your right side, 2 cm or more from B. Leave the arm pad on.", "B stays at V1. Move only B's croc, from the arm pad to the new pad."),
        new Step(S_V1B, "Run 5: V1 again", "PDV1", false, "Put B's croc back on the pad on the right upper arm. Nothing else moves."),
        new Step(S_V2, "Run 6: V2, for the S dip", "PDV2", false, "Move B to YOUR left edge of the breastbone, same gap. Wet it, tape it, wait 1 minute. Its croc stays on the arm pad.", "Draw round B with a pen: run 11 comes back to this spot."),
        new Step(S_V3, "Run 7: V3", "PDV3", true, "You now have the P wave and the S dip. Runs 7 to 10 finish a 12-lead. Stop whenever you like.", "First find V4: the 5th gap, below the middle of your LEFT collarbone. Mark it with the pen.", "B goes halfway between V2 and that mark. Wet it, tape it, wait 1 minute. Its croc stays on the arm pad."),
        new Step(S_V4, "Run 8: V4", "PDV4", true, "Move B to your V4 mark. Wet it, tape it, wait 1 minute.", BELT),
        new Step(S_V5, "Run 9: V5", "PDV5", true, "Move B level with V4, in line with the front of your LEFT armpit. Wet it, tape it, wait 1 minute.", BELT),
        new Step(S_V6, "Run 10: V6", "PDV6", true, "Move B level with V4, in line with the middle of your LEFT armpit. Wet it, tape it, wait 1 minute.", BELT),
        new Step(S_V2B, "Run 11: V2 again", "PDV2", true, "Move B back inside the pen line of run 6. Wet it, tape it, wait 1 minute. This shows how well the whole session repeats."),
        // was: new Step(S_HOLD, "Run 12: V2, breath held", "PDV2", true, "Nothing moves. After the two fists, breathe normally to 0:45. Breathe out, hold to 1:05, then breathe normally. The voice says when. Let go early if it is not comfortable."),      // 0.155.0 WORDS (was)
        new Step(S_HOLD, "Run 12: V2, breath held", "PDV2", true, "Nothing moves. After the two fists, breathe normally to 0:45. Breathe out, hold to 1:05, then breathe normally. The voice says when. Hold only as long as it is comfortable. Stop at once if dizzy."),      // 0.155.0 WORDS
        new Step(S_SIT, "Run 13: V2, sitting up", "PDV2", true, "Sit up slowly with your legs still straight and every lead still on. If you feel dizzy, lie back down and leave this run out.", "Check that B, C and the pads have not slipped. Rest 1 minute, then start. Ignore the words about lying down. This shows what lying down changes."),
        new Step("send", "Send", "", false, "Copy A: Export everything, Last 24 hours. Then run MG_send1.py and say sent."),
    };
    // 0.155.0 CHEST3 begin
    /** The guided session. Its runs: the test, the recording, the missing places (only when there are some), the same again. */
    static final String XT = "pd_xt", X1 = "pd_x1", X2 = "pd_x2", X3 = "pd_x3", O1 = "pd_o1", O2 = "pd_o2", O3 = "pd_o3";
    static final String SAFE = "Nothing on your body is ever joined to a battery box, a power supply, a meter, a computer, a charger or anything on the mains. Phone and straps come off the charger before the first lead goes on and stay off until the last lead is off.";
    private static final String[] MARKS = { "Do this standing at a mirror, before any strap or lead is on. In the mirror YOUR left side is on the left. Take your time: a pad 1 cm off changes the picture more than anything else here. Clip any hair where a pad goes.",
        "Find the bump near the top of the breastbone. Beside it is a rib; the gap just below that rib is the 2nd. Count down to the 4th gap.",
        "V1: 4th gap, YOUR RIGHT edge of the breastbone. V2: the same gap, YOUR LEFT edge.",
        "V4 comes before V3. V4: the 5th gap (one lower), straight below the middle of YOUR LEFT collarbone. V3: halfway between V2 and V4.",
        "V5: level with V4, below the front fold of YOUR LEFT armpit. V6: level with V4, below the middle of YOUR LEFT armpit.",
        "The top pad: the very top of the breastbone, YOUR right side.",
        "Draw a small cross at each. Wipe with water, dry, press each pad on for 10 seconds, its middle on the cross, its tab towards your feet. No pad may touch another: V1, V2 and V3 lie close. Write the name beside each pad (V1 to V6, TOP): lying down you will not see them well.",
        "H10 belt on now: its top edge 5 cm below the V4 pad. Then start it on the first card of this page." };
    static final Step[] ONE_STEPS = {
        new Step("x_ready", "Lay these out first", "", false, SAFE,
                "9 gel pads: 8 are used, 1 is spare.",
                "6 croc leads of 50 cm: 1 for strap A, 1 for B, 3 in a row for C, 1 for the clip.",
                "4 croc-to-pin leads and the breadboard, bare: no battery box, no resistor, nothing else on it.",
                "3 strips of kitchen foil, 10 by 4 cm, one for each clasp. Skin tape, 25 strips cut now. Scissors or a trimmer, a pen, water, two dry cloths, a pillow, a bed.",
                "Phone: aeroplane mode ON, then Bluetooth ON again, so no call can come. Alarm volume up: the voice uses it. Battery over 40 %. Do not use total silence.",
                "Electric blanket unplugged. Stay 1 m from mains leads. MG Heart 0.155.0 in all three copies, all three straps connected.",
                "About 25 minutes to get ready, then 10 minutes lying still. The belt goes on in the next step; then come back and start the H10 here:"),
        new Step("x_pads", "Mark the chest, press on 7 pads", "", false, MARKS),
        new Step("x_wire", "Straps, leads and the arm pad", "", false, "Sit on the bed. A on the LEFT wrist, B on the RIGHT wrist, C on the LEFT ankle: read the letter on each strap. Sensors wet, bands snug.",
                CLASPS,
                "Join 3 croc leads end to end for C. Tape round every place where two crocs meet, here and below: no bare metal.",
                "Take a croc-to-pin lead for each strap: its croc on the free end of that strap's lead. Put the three pins side by side in ONE row of 5 holes of the board, on the same side of the middle gap. That joins the three clasps.",
                "The 4th croc-to-pin lead: its pin in the same row, its croc on the last croc lead. The free end of that lead is THE CLIP. Hold it by its cover only: a finger on its metal spoils the place.",
                "The arm pad: the inside of YOUR RIGHT forearm, a hand's width above strap B. Wipe, dry, press on for 10 seconds. The clip goes on it.",
                "Lie on your back, one pillow, legs straight. Bare chest. Dry cloth on your belly, a hand's width above the navel, the board taped on it. No metal on skin. Tape the three strap leads flat; leave the whole clip lead loose.",
                "Phone beside your right hip, screen up, not on a lead. Arms beside you, not touching your body.",
                "No board? Clip the ends of A, B, C and the clip lead side by side on one thick tab of folded foil and tape it to the dry cloth."),
        new Step(XT, "Run 1: the test, one minute", "PDT", false, "The clip is on the arm pad. Press Start, put the phone down, arms down, lie still. It starts 30 seconds later.",
                "After 25 seconds the voice says lift the clip. LEFT hand: take it off the arm pad by its cover and hold it in the air, touching nothing. 5 seconds later the voice says put it back. Put it on the arm pad, arm down, lie still.",
                "A result opens when it ends. Its first line, also shown below, is the answer. GO: next step.",
                "Not GO: do what the line says and run it once more. Not GO twice: choose Own clip at the top of this page. The chest pads stay on."),
        new Step("x_lie", "Try the moves, then rest", "", false, "Try once, without a recording: LEFT hand takes the clip off the arm pad and puts it on V1. RIGHT hand does all the others: V2, V3, V4, V5, V6, V2, TOP. If the lead is too short for one, move the board a little towards your chest.",
                "LEFT hand puts the clip back on the arm pad.",
                "Wait 4 minutes."),
        new Step(X1, "Run 2: one recording, nine places", "PDX", false, "Press Start, put the phone down with its screen up. It starts 30 seconds later. After half a minute the voice says whether all three straps are there. If one is missing: close the large words, press STOP, look at that strap, start again.",
                "A minute each: the arm pad, V1, V2, V3, V4, V5, V6, V2 again, the top pad. LEFT hand for the first move, RIGHT hand for the rest.",
                "The voice says 5 seconds before, then now. Open the clip by its cover, put it on the metal of the next tab, arm back down beside you, lie still, breathe quietly.",
                "Missed the voice? Look at the phone: the large words say where the clip belongs now. Put it there. Never go back to an earlier pad. A late or missed move only spoils that one place.",
                "It stops by itself after about 10 minutes. Then come back to this page and look below: a place that failed can be recorded on its own."),
        new Step(X2, "Run 3: the missing places", "PDX", true, "Only when a place is missing. LEFT hand puts the clip on the arm pad again. The voice then names only the places that are missing."),
        new Step(X3, "Run 4: the same again, if you like", "PDX", true, "The same pads, the clip on the arm pad again, once more. Both recordings are put together: it takes off about a third of the error."),
        new Step("x_look", "See your 12 leads", "", false, "One average beat in 12 leads, the P wave in the Lewis lead, the S dip and the U wave. Read KEEP IN MIND first."),
        new Step("x_send", "Take it off and send", "", false, "Take off the clip first, then the leads, then the pads (peel slowly), then the straps. Only then use a charger. Aeroplane mode off.",
                "Copy A: Export everything, Last 24 hours. Then run MG_send1.py and say sent."),
    };
    static final Step[] OWN_STEPS = {
        new Step("o_ready", "Lay these out first", "", false, SAFE,
                "Use this when the test of One clip did not say GO. Straps, chest pads and arm pad stay where they are. No clasps are joined and the board goes away.",
                "10 gel pads in all: 9 are used (6 chest, top, two forearms), 1 is spare.",
                "7 croc leads of 50 cm: 2 in a row for strap A, 3 for C, 2 for B. Tape round every place where two crocs meet.",
                "3 strips of kitchen foil, one for each clasp. Skin tape, scissors or a trimmer, a pen, water, a cloth, a pillow, a bed.",
                "Phone: aeroplane mode ON, then Bluetooth ON again, so no call can come. Alarm volume up: the voice uses it. Battery over 40 %. Do not use total silence.",
                "Electric blanket unplugged. Stay 1 m from mains leads. MG Heart 0.155.0 in all three copies, all three straps connected.",
                "If the H10 has stopped, start it here:"),
        new Step("o_pads", "Mark the chest, press on 7 pads", "", false, MARKS),
        new Step("o_wire", "Straps, leads and two arm pads", "", false, "A on the LEFT wrist, B on the RIGHT wrist, C on the LEFT ankle: read the letter on each strap. Sensors wet, bands snug.",
                CLASPS,
                "A's lead goes across to a pad on the inside of YOUR RIGHT forearm, a hand's width above B. C's lead goes to a pad on the inside of YOUR LEFT forearm, a hand's width above A. Check both twice: the app can not see every mix-up.",
                "B's lead is THE CLIP. Hold it by its cover only. Tape A's and C's leads flat; leave B's lead loose. No metal on skin."),
        new Step("o_lie", "Lie down and try the moves", "", false, "On your back, one pillow, legs straight, bare chest, phone beside your right hip, screen up. Arms beside you, not touching your body.",
                "Try once with the RIGHT hand: V1, V2, V3, V4, V5, V6, V2, TOP. Then the clip on V1.",
                "Wait 4 minutes."),
        new Step(O1, "Run 1: one recording, eight places", "PDY", false, "The clip on V1. Press Start, put the phone down with its screen up. It starts 30 seconds later. After half a minute the voice says whether all three straps are there. If one is missing: close the large words, press STOP, look at that strap, start again.",
                "A minute each: V1, V2, V3, V4, V5, V6, V2 again, the top pad.",
                "The voice says 5 seconds before, then now. RIGHT hand: open the clip by its cover, put it on the metal of the next tab, arm back down beside you, lie still, breathe quietly.",
                "Missed the voice? Look at the phone: the large words say where the clip belongs now. Put it there. Never go back to an earlier pad. A late or missed move only spoils that one place.",
                "It stops by itself after about 10 minutes. Then come back to this page and look below: a place that failed can be recorded on its own."),
        new Step(O2, "Run 2: the missing places", "PDY", true, "Only when a place is missing. Put the clip on the FIRST place named on the button, then start. The voice names the others."),
        new Step(O3, "Run 3: the same again, if you like", "PDY", true, "The same pads, the clip on V1, once more. Both recordings are put together."),
        new Step("o_look", "See your 12 leads", "", false, "One average beat in 12 leads, the P wave in the Lewis lead, the S dip and the U wave. Read KEEP IN MIND first."),
        new Step("o_send", "Take it off and send", "", false, "Take off the clip first, then the leads, then the pads (peel slowly), then the straps. Only then use a charger. Aeroplane mode off.",
                "Copy A: Export everything, Last 24 hours. Then run MG_send1.py and say sent."),
    };
    /** The three ways, in the order they are tried. */
    static final int M_ONE = 0, M_OWN = 1, M_LONG = 2;
    static final String[] MODES = { "One clip: 1 recording", "Own clip: when the test fails", "One strap at a time: 13 runs" };
    static final String[] MODE_WHY = { "All 12 leads and the Lewis lead for the P wave from one recording of 10 minutes. No strap moves: you move one clip over pads that are on before you start. Three straps on one pad is new, so a test of one minute comes first.",
        "The same, without joining the straps: strap B's clip reads the chest, A and C give leads I and III. One recording of 10 minutes.", WHY };
    static Step[] steps(int mode) { return mode == M_ONE ? ONE_STEPS : mode == M_OWN ? OWN_STEPS : STEPS; }
    static boolean missingStep(String id) { return X2.equals(id) || O2.equals(id); }
    static int next(boolean[] d, Step[] s) { for (int i = 0; i < s.length; i++) if ((d == null || i >= d.length || !d[i]) && !(s != STEPS && s[i].more)) return i; return -1; }      // the missing places and the second recording are never the next step
    static String progress(boolean[] d, Step[] s) { int i = next(d, s); return i < 0 ? "All done. Send it." : "Next: " + s[i].title; }
    /** Getting ready is behind him once a later run is finished. */
    static boolean[] fill(boolean[] d, Step[] s) { if (s == STEPS) return fill(d); for (int i = 0; i < s.length - 2; i++) if (s[i].run.isEmpty()) for (int k = i + 1; k < s.length; k++) if (d[k] && !s[k].run.isEmpty()) d[i] = true; return d; }
    static boolean guided(List<RunsAsk.Run> runs, long from) { if (runs != null) for (RunsAsk.Run r : runs) if (r.ms > from && LeadClip.guided(r.code)) return true; return false; }
    /** { held, wanted } for the card of Runs to do: one guided recording, unless the old list has been started and there is no recording. */
    static int[] heldWant(List<RunsAsk.Run> runs, long from, long now) { if (guided(runs, from)) return new int[] { 1, 1 }; int l = held(runs, from, now); return l > 0 ? new int[] { l, WANT } : new int[] { 0, 1 }; }
    // 0.155.0 CHEST3 end
    // was: static Step step(String id) { for (Step s : STEPS) if (s.id.equals(id)) return s; return null; }      // 0.155.0 CHEST3 (was)
    static Step step(String id) { for (Step s : STEPS) if (s.id.equals(id)) return s; for (Step[] m : new Step[][] { ONE_STEPS, OWN_STEPS }) for (Step s : m) if (s.id.equals(id)) return s; return null; }      // 0.155.0 CHEST3
    static boolean runStep(String id) { Step s = step(id); return s != null && !s.run.isEmpty(); }

    /** The steps whose run is finished in this session: started from its own button (step id), in the last six hours, with its start. */
    static Map<String, Long> ran(List<RunsAsk.Run> runs, long now) {
        Map<String, Long> o = new HashMap<>(); if (runs == null) return o;
        for (RunsAsk.Run r : runs) if (r.ms <= now + 60000L && now - r.ms <= SESSION_MS && runStep(r.step) && step(r.step).run.equals(r.code) && (!o.containsKey(r.step) || o.get(r.step) < r.ms)) o.put(r.step, r.ms);
        return o;
    }
    /** A step is done by his tick (counts six hours) or by its finished run; an undo (tick < 0 = minus its time) holds until a newer run. */
    static boolean stepDone(long tick, Long run, long now) { return tick < 0L ? run != null && run > -tick : tick > 0L && now - tick < SESSION_MS || run != null; }
    /** "7" of "Run 7: V3"; "" for a step without a run. */
    static String number(Step s) { return s.run.isEmpty() ? "" : s.title.substring(4, s.title.indexOf(':')); }
    /** Getting ready and lying down are behind him once a later run is finished. */
    static boolean[] fill(boolean[] d) { for (int i = STEPS.length - 2; i >= 0; i--) if (STEPS[i].run.isEmpty()) for (int k = i + 1; k < STEPS.length; k++) if (d[k] && !STEPS[k].run.isEmpty()) d[i] = true; return d; }
    /** The preference name of a card of Runs to do: the session's own, so a tick of the old fingertip evening does not count for it. */
    static String cardKey(String id) { return "evening".equals(id) ? "pads" : id; }
    /** The first step that is not done; -1 = all done. */
    static int next(boolean[] done) { for (int i = 0; i < STEPS.length; i++) if ((done == null || i >= done.length || !done[i])) return i; return -1; }
    static String progress(boolean[] done) { int i = next(done); return i < 0 ? "All runs done. Send them." : "Next: " + STEPS[i].title; }

    /** 0 to 6 of the session's runs held after from: one whole session at any time, else the runs of the last six hours. */
    static int held(List<RunsAsk.Run> runs, long from, long now) {
        int best = 0; if (runs == null) return 0;
        for (RunsAsk.Run y : runs) if (y.ms > from) { int n = count(runs, Math.max(from, y.ms - SESSION_MS), y.ms); if (n >= WANT) return WANT; if (now - y.ms <= SESSION_MS) best = Math.max(best, count(runs, Math.max(from, now - SESSION_MS), now)); }
        return best;
    }
    private static int count(List<RunsAsk.Run> runs, long from, long to) {
        int l1 = 0, w = 0, v1 = 0, lw = 0, v2 = 0; List<Long> seen = new ArrayList<>();
        for (RunsAsk.Run r : runs) { if (r.ms <= from || r.ms > to || seen.contains(r.ms)) continue; seen.add(r.ms); if ("L1".equals(r.code) && S_L1.equals(r.step)) l1 = 1; else if ("PDL1".equals(r.code)) w = 1; else if ("PDV1".equals(r.code)) v1 = Math.min(2, v1 + 1); else if ("PDLW".equals(r.code)) lw = 1; else if ("PDV2".equals(r.code)) v2 = 1; }
        return l1 + w + v1 + lw + v2;
    }

    // ------------------------------------------------------------------ the wire check
    static final double GOOD_DEG = 4.0, STOP_DEG = 8.0;
    /** The line under run 2: the axis of L1 and of the wire check (NaN = not known). */
    static String wire(double l1, double wired) {
        if (Double.isNaN(l1) || Double.isNaN(wired)) return "";
        double d = Math.abs(wired - l1) % 360.0; if (d > 180.0) d = 360.0 - d;
        String s = String.format(Locale.UK, "Axis %.0f\u00b0 with the finger, %.0f\u00b0 with the pad: %.0f\u00b0 apart. ", l1, wired, d);
        return s + (d <= GOOD_DEG ? "Good, go on." : d <= STOP_DEG ? "Close enough, go on." : "Too far apart. Check the foil and the croc and repeat run 2. If it stays, stop and send.");
    }
    static boolean wireBad(double l1, double wired) { return wire(l1, wired).contains("Too far"); }
    /** "Run 3 holds A \u2713 112 beats, B missing, C \u2713 109 beats"; beats -1 = no packet. */
    static String straps(int a, int b, int c) {
        int[] n = { a, b, c }; StringBuilder sb = new StringBuilder(); boolean ok = true;
        for (int i = 0; i < 3; i++) { sb.append(i == 0 ? "" : ",  ").append("ABC".charAt(i)).append(n[i] < 0 ? " missing" : n[i] < 80 ? " only " + n[i] + " clean beats" : " \u2713 " + n[i] + " beats"); if (n[i] < 80) ok = false; }
        return sb + (ok ? ". Go on." : ". Check that strap's tape, lead and pad before the next run.");
    }

    // ------------------------------------------------------------------ the P wave and the S dip of an averaged beat
    static final class Waves { double p = Double.NaN, r = Double.NaN, s = Double.NaN, ratio = Double.NaN, u = 0, uMs = Double.NaN; }
    /** v = an averaged beat, 500 Hz, its mark at pre. P = highest to lowest point in the 200 ms before the main beat starts, the slope between its ends taken off; S = the lowest point after R, against the level just
     *  before the main beat (0 when it does not go under). Microvolts, not flipped. Null when the beat is too short or flat. */
    static Waves waves(float[] v, int pre, double hr) {
        if (v == null || pre < 170 || v.length < pre + 60) return null;
        double[] x = new double[v.length]; for (int i = 0; i < x.length; i++) { double s = 0; int n = 0; for (int k = Math.max(0, i - 2); k <= Math.min(x.length - 1, i + 2); k++) { s += v[k]; n++; } x[i] = s / n; if (Double.isNaN(x[i])) return null; }
        int lo = pre - 45, hi = pre + 40, m = lo; double top = 0; for (int i = lo; i < hi; i++) { double d = Math.abs(x[i + 1] - x[i - 1]); if (d > top) { top = d; m = i; } }
        if (!(top > 0)) return null;
        int on = m; for (int quiet = 0; on > pre - 60 && quiet < 4; on--) quiet = Math.abs(x[on + 1] - x[on - 1]) < 0.06 * top ? quiet + 1 : 0;
        int a = on - 100, b = on - 2; if (a < 0) a = 0; if (b - a < 60) return null;
        double base = med(v, on - 10, on - 3), l = mean(x, a, a + 6), r = mean(x, b - 6, b), pmin = 1e9, pmax = -1e9;
        for (int i = a; i < b; i++) { double y = x[i] - (l + (r - l) * (i - a) / (double) (b - a)); pmin = Math.min(pmin, y); pmax = Math.max(pmax, y); }
        int ix = on; for (int i = on; i < pre + 45; i++) if (Math.abs(v[i] - base) > Math.abs(v[ix] - base)) ix = i;      // the main turn: R, or a deep S; R is then the highest point before it
        int ir = ix; if (v[ix] < base) { ir = on; for (int i = on; i <= ix; i++) if (v[i] > v[ir]) ir = i; }
        double low = 0; for (int i = ir; i < Math.min(v.length, ir + 40); i++) low = Math.min(low, v[i] - base);
        double qmin = 1e9, qmax = -1e9; for (int i = on; i < pre + 50; i++) { qmin = Math.min(qmin, v[i]); qmax = Math.max(qmax, v[i]); }
        Waves w = new Waves(); w.p = pmax - pmin; w.r = v[ir] - base; w.s = low; w.ratio = qmax > qmin ? w.p / (qmax - qmin) : Double.NaN; if (hr > U_MAX_HR || !(hr > 0)) w.uMs = -1; else uWave(x, pre, w); return w;
    }
    /** A small bump after the T wave: T = the largest turn 180 to 380 ms after the mark, its end where the steepest fall reaches the flat part; the bump stands at least U_MIN over the line between the ends of the 200 ms after it
     *  and is under 0.6 of T. One averaged beat can not prove a U wave: the words say 'possible'. */
    static final double U_MIN = 8.0, U_MAX_HR = 75.0;      // faster than this the next P wave comes into the place of the U wave
    private static void uWave(double[] x, int pre, Waves w) {
        int n = x.length; if (n < pre + 330) return; double z0 = mean(x, pre + 200, pre + 260); int tp = pre + 90; for (int i = pre + 90; i < pre + 190; i++) if (Math.abs(x[i] - z0) > Math.abs(x[tp] - z0)) tp = i;
        double g = Math.signum(x[tp] - z0), tall = Math.abs(x[tp] - z0); if (tall < 30) return;
        int st = tp; double fall = 0; for (int i = tp; i < tp + 50; i++) { double d = g * (x[i + 2] - x[i - 2]) / 4; if (d < fall) { fall = d; st = i; } } if (!(fall < 0)) return;
        double low = 1e9; for (int i = st; i < st + 60 && i < n; i++) low = Math.min(low, g * x[i]); int te = st + (int) Math.min(40, (g * x[st] - low) / -fall), a = te + 8, b = Math.min(n - 3, te + 108); if (b - a < 60) return;
        double l = mean(x, a, a + 6) * g, r = mean(x, b - 6, b) * g, best = 0; int at = a; for (int i = a; i < b; i++) { double y = (mean(x, Math.max(0, i - 4), Math.min(n, i + 5)) * g) - (l + (r - l) * (i - a) / (double) (b - a)); if (y > best) { best = y; at = i; } }
        if (best >= U_MIN && best < 0.6 * tall && at > a + 6 && at < b - 6) { w.u = g * best; w.uMs = (at - te) * 2.0; }
    }
    private static double mean(double[] x, int a, int b) { double s = 0; for (int i = a; i < b; i++) s += x[i]; return s / Math.max(1, b - a); }
    private static double med(float[] v, int a, int b) { float[] w = Arrays.copyOfRange(v, Math.max(0, a), Math.max(1, b)); Arrays.sort(w); return w[w.length / 2]; }
    static String waveLine(String name, Waves w, String tag) {
        if (w == null) return "";
        return String.format(Locale.UK, "%s  \u00b7  P %.0f \u00b5V (%.0f %% of the main beat)  \u00b7  S dip %s  \u00b7  U %s%s", name, w.p, 100 * w.ratio, w.s > -30 ? "almost none" : String.format(Locale.UK, "%.0f \u00b5V", w.s), w.uMs < 0 ? "not judged (heart rate above 75)" : w.u == 0 ? "not seen" : String.format(Locale.UK, "possible, %.0f \u00b5V, %.0f ms after T", w.u, w.uMs), tag == null ? "" : tag);
    }
    static final String WAVE_LIMB = "From the averaged beats. The wrist (lead I) shows little S; the ankle (lead III) shows it best. A U wave is small and often not there.";
    static final String WAVE_NOTE = "From the averaged beats. The chest lead here is against the right arm; the true V lead, which should show the S dip deeper, is worked out from what you send.";
}
