package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW, items G1-G5, D2, A5, A6: the guided-test definitions for GuidedTest (mgapp T1-T7 as corrected by MGV and the 0.146.0 brief).
//   G1 charge = two taps (plugged in / unplugged); scores time-to-full and event timing only (MGV 8: the time-left factor changes only while discharging). G2 wear bench
//   ~15 min, optical capture 900 s (81 [02 A0 BB 0D 00]). G3 desk fit WITH gait (walk in place tight vs loose: the fit bits never start without gait, MGV 5), graded rolls, taps;
//   motion capture 840 s. G4 metronome walk 90 / 110 / 130 steps a minute + stairs, motion capture 780 s (81 [02 E0 E6 0B 00] + 106). G5 forearm rolls vs taps, 30 min lying
//   (SLEEP comes >= ~13.5 min after the last movement, MGV 7). D2 wrist cycles 15 x (60 s off, 90 s on), motion capture 40 min, 84 in each state. A6 nap SpO2 (60-70 min):
//   60-s optical capture at +60 s, pulls every 3 min from +10 min to the SLEEP entry, window T1 = entry + 1,173 (+ 573 + 1,200 when a high-freq window shows at entry + 573),
//   120-s catch at T1 + 5, window probe at T1 + 15, pull at T1 + 100 -> 'SpO2 now' card, 600-s catch at T2 + 5 (hold length); variants palm up (A6B) and one deliberate early
//   start at T2 - 30 (A6C). A5 slot rule: one 30-min capture from T - 300 at the first window k >= 1 (expect it skipped). Pure Java.
//   FIX146 (SMOKE146 S9): A6B's PALM_DOWN cue comes after CATCH2 (T2 + 40 after T2 + 5): steps stay in time order, so the 600-s capture is never 'MISSED late'.

final class GuidedTests {
    private GuidedTests() {}

    private static GuidedTest.Step at(int s, int action, String arg, long ms, String cue, String mark) { return new GuidedTest.Step(GuidedTest.AT_START, s, action, arg, ms, cue, mark); }
    private static GuidedTest.Step cue(int s, String cue, String mark) { return at(s, GuidedTest.CUE, "", 0, cue, mark); }
    private static GuidedTest.Step cap(int s, String kind, long ms, String cue, String mark) { return at(s, GuidedTest.CAPTURE, kind, ms, cue, mark); }
    private static GuidedTest.Step probe(int s, String kind) { return at(s, GuidedTest.PROBE, kind, 0, null, null).quiet(); }
    private static GuidedTest.Step metro(int s, int spm, String cue, String mark) { return at(s, GuidedTest.METRO, String.valueOf(spm), 0, cue, mark); }
    private static GuidedTest.Step pullEvery(int anchor, int s, int min) { return new GuidedTest.Step(anchor, s, GuidedTest.PULL_EVERY, String.valueOf(min), 0, null, null).quiet(); }
    private static GuidedTest.Step win(int s, int action, String arg, long ms, String cue, String mark) { return new GuidedTest.Step(GuidedTest.AT_WIN, s, action, arg, ms, cue, mark); }
    private static GuidedTest.Step prev(int s, int action, String arg, String cue, String mark) { return new GuidedTest.Step(GuidedTest.AT_PREV, s, action, arg, 0, cue, mark); }
    private static GuidedTest.Step waitTap(String button, String cue, String mark, int timeoutS) { return new GuidedTest.Step(GuidedTest.AT_PREV, 0, GuidedTest.WAIT_TAP, button, 0, cue, mark).timeout(timeoutS); }
    private static GuidedTest.Step waitSleep(String cue, int timeoutS) { return new GuidedTest.Step(GuidedTest.AT_PREV, 0, GuidedTest.WAIT_STATE, "2", 0, cue, null).timeout(timeoutS).quiet(); }
    private static GuidedTest.Step waitWindow(String which) { return new GuidedTest.Step(GuidedTest.AT_PREV, 0, GuidedTest.WAIT_WINDOW, which, 0, null, null).quiet(); }

    static final GuidedTest.Def G1 = new GuidedTest.Def("G1", "G1 Charge", 50,
            "Time-to-full against battery % while charging (event 3) and when the charger events (7 / 117) come against your taps. It cannot set the time-left factor: that changes only while discharging.",
            "Charger or battery pack; strap at 60 % or less; two taps.",
            "Strap at 60 % or less. Have the charger or battery pack ready. After Start: put the strap on charge (off your wrist, on the table) and tap 'Plugged in'.",
            waitTap("Plugged in", "Put the strap on charge now (off your wrist, on the table), then tap 'Plugged in'.", "PLUG_IN", 900),
            prev(180, GuidedTest.CUE, "", "Put the strap back on your wrist (still charging).", "WORN"),
            waitTap("Unplugged", "Leave it charging. Take it off charge at 100 % or after 45 minutes, then tap 'Unplugged'.", "UNPLUG", 3600).every(GuidedTest.P_BATT, "60", GuidedTest.P_PACK, "600"),
            prev(5, GuidedTest.CUE, "", "Done. Keep the strap on; two closing pulls follow.", "END"));

    static final GuidedTest.Def G2 = new GuidedTest.Def("G2", "G2 Wear bench", 15,
            "The wear detector's debug codes at each change (event 120), the on / off thresholds of the ambient and IR-near optical levels (R20 each second), byte 7 and byte 30, R20 off the body.",
            "A table, a black sock, a torch; 15 min sitting.",
            "Sit at a table with a black sock and a torch (the phone's or another) at hand. Each step lasts 2 minutes; the app says what to do.",
            cap(0, "OPTICAL", 900_000L, "Strap on your wrist as usual. Sit still.", "ON_WRIST"),
            probe(60, GuidedTest.P_R84),
            cue(120, "Take the strap off and lay it face UP on the table in room light.", "FACE_UP"), probe(180, GuidedTest.P_R84),
            cue(240, "Turn it face DOWN on the table.", "FACE_DOWN"), probe(300, GuidedTest.P_R84),
            cue(360, "Cover it with a black sock.", "SOCK"), probe(420, GuidedTest.P_R84),
            cue(480, "Sock off. Shine a torch at the sensor from about 30 cm.", "TORCH"), probe(540, GuidedTest.P_R84),
            cue(600, "Torch off. Hold the strap sensor-down on your other palm.", "PALM"), probe(660, GuidedTest.P_R84),
            cue(720, "Put it back on your wrist as usual and sit still for 3 minutes.", "BACK_ON"), probe(810, GuidedTest.P_R84),
            cue(900, "Done. Keep the strap on.", "END"));

    static final int[] ROLL_DEG = { 5, 10, 15, 20, 30, 45 };
    static final GuidedTest.Def G3 = buildG3();
    private static GuidedTest.Def buildG3() {
        java.util.List<GuidedTest.Step> s = new java.util.ArrayList<>();
        s.add(cap(0, "MOTION", 840_000L, "Strap ONE hole tighter than usual. Stand and walk in place at an easy pace.", "TIGHT_WALK"));
        s.add(cue(180, "Stop. Loosen the strap TWO holes from usual. Walk in place again, same pace.", "LOOSE_WALK"));
        s.add(cue(360, "Stop. Strap back to usual. Sit, forearm flat on the table, palm down, still.", "SIT"));
        int t = 390;
        for (int rep = 1; rep <= 2; rep++) for (int deg : ROLL_DEG) {
            s.add(cue(t, "Roll the forearm " + deg + " degrees outward over 2 s and hold.", "ROLL_" + deg + "_" + rep));
            s.add(cue(t + 12, "Roll back flat over 2 s and hold still.", "BACK_" + deg + "_" + rep));
            t += 27;
        }
        s.add(cue(720, "Tap the strap housing 5 times, lightly.", "TAPS_LIGHT"));
        s.add(cue(735, "Now 5 medium taps.", "TAPS_MEDIUM"));
        s.add(cue(750, "Now 5 firm taps (not hard enough to hurt).", "TAPS_FIRM"));
        s.add(cue(765, "Stop. Keep still.", "STILL"));
        s.add(cue(840, "Done.", "END"));
        return new GuidedTest.Def("G3", "G3 Desk fit with walking", 14,
                "Strap-fit bits (byte 81 bits 2-3) tight vs loose WITH walking (the fit classifier never starts without gait), bytes 76 / 40 / 108 against fit, the byte-36 step onset from graded rolls, dyn_g against roll speed, the double-tap threshold (event 14).",
                "Room to walk in place, a table; 14 min.",
                "Stand with room to walk in place, a table and chair beside you. The app tells you when to tighten, loosen, roll and tap.",
                s.toArray(new GuidedTest.Step[0]));
    }

    static final int[] SPM = { 90, 110, 130 };
    static final GuidedTest.Def G4 = new GuidedTest.Def("G4", "G4 Metronome walk", 13,
            "The byte-105 law (arm-swing frequency = half the cadence: bins, rounding), byte 81 bits 2-3 onset, step counter / byte 59 / byte 63 against a known cadence, byte 34 against the R20 spectrum, f113, byte-76 rails, byte 36 bit 5.",
            "Room to walk (in place is fine), sound on for the beat; 13 min.",
            "Sound on (the beat plays here; the screen flashes too). Walk in time with the beat: 3 minutes each at 90, 110 and 130 steps a minute, then 1 minute of stairs.",
            cap(0, "MOTION", 780_000L, null, null),
            metro(0, 90, "Walk in time with the beat (in place or around the room): 90 steps a minute.", "SPM90"),
            metro(180, 110, "Faster: 110 steps a minute.", "SPM110"),
            metro(360, 130, "Faster: 130 steps a minute.", "SPM130"),
            metro(540, 0, "Stairs: up and down a flight at your own pace for 1 minute (or keep walking if there are none).", "STAIRS"),
            cue(600, "Stop and stand still.", "STAND"),
            cue(660, "Sit and rest.", "SIT"),
            cue(780, "Done.", "END"));

    static final GuidedTest.Def G5 = buildG5();
    private static GuidedTest.Def buildG5() {
        java.util.List<GuidedTest.Step> s = new java.util.ArrayList<>();
        s.add(cap(0, "MOTION", 1_800_000L, "Lie on your back, arm by your side, palm down. Keep still.", "LIE"));
        int[] ups = { 300, 360, 420, 480, 540, 1200, 1260, 1320 };
        for (int i = 0; i < ups.length; i++) {
            s.add(cue(ups[i], "Slowly roll the forearm palm-UP over 6-8 seconds, then keep still.", "ROLL_UP_" + (i + 1)));
            s.add(cue(ups[i] + 30, "Slowly roll it back palm-DOWN over 6-8 seconds, keep still.", "ROLL_DOWN_" + (i + 1)));
        }
        s.add(cue(1440, "Tap the strap housing lightly about once a second for 1 minute.", "TAPS_START"));
        s.add(cue(1500, "Stop tapping. Keep still.", "TAPS_END"));
        s.add(cue(1800, "Done. You can get up.", "END"));
        return new GuidedTest.Def("G5", "G5 Forearm rolls vs taps (lying)", 30,
                "Whether a slow 90-degree roll (|a| stays 1 g, dyn_g at most .030) counts as movement for the strap's sleep states, against light taps that do: the hidden gate on WAKE / STILL / SLEEP, its windows and thresholds.",
                "30 min lying still on your back.",
                "Lie on your back, arm by your side, palm down, for 30 minutes. Rolls must be SLOW (6-8 s). Sleep is not needed, stillness is.",
                s.toArray(new GuidedTest.Step[0]));
    }

    static final String[] PLACES = { "face up on the table", "face down on the table", "on a cushion", "on its side on the table", "face up on the table" };
    static final GuidedTest.Def D2 = buildD2();
    private static GuidedTest.Def buildD2() {
        java.util.List<GuidedTest.Step> s = new java.util.ArrayList<>();
        s.add(cap(0, "MOTION", 2_400_000L, "Strap on, sit. 15 cycles of 60 s off and 90 s on follow.", "START"));
        for (int i = 0; i < 15; i++) {
            int t0 = 60 + 150 * i;
            s.add(cue(t0, "Cycle " + (i + 1) + " of 15: take the strap off and lay it " + PLACES[i % PLACES.length] + ".", "OFF_" + (i + 1)));
            s.add(probe(t0 + 10, GuidedTest.P_R84));
            s.add(cue(t0 + 60, "Put it back on your wrist.", "ON_" + (i + 1)));
            s.add(probe(t0 + 75, GuidedTest.P_R84));
        }
        s.add(cue(60 + 150 * 15, "Done. Keep the strap on.", "END"));
        return new GuidedTest.Def("D2", "D2 Wrist cycles", 40,
                "The orientation rule (onset, tick, threshold, axes), byte 15, byte 30, byte-36 onset and R21 off the body, from about 45 change instants (on / off / on-wrist again).",
                "A table; 40 min sitting.",
                "Sit at a table. 15 times: strap off for 60 s (a different place each time), back on for 90 s.",
                s.toArray(new GuidedTest.Step[0]));
    }

    /** A6 and its variants: palm = A6B (palm up 60 s before T2), early = A6C (the second capture deliberately starts at T2 - 30: the window should be skipped). */
    private static GuidedTest.Def nap(String id, String title, boolean palm, boolean early) {
        java.util.List<GuidedTest.Step> s = new java.util.ArrayList<>();
        s.add(cue(0, "Lie down (or sit with the arm supported). Keep still; sleeping is fine.", "LIE"));
        s.add(cap(60, "OPTICAL", 60_000L, null, "GATE60").quiet());
        s.add(pullEvery(GuidedTest.AT_START, 600, 3));
        s.add(waitSleep("Keep still. Waiting for the strap's SLEEP state.", 3000));
        s.add(pullEvery(GuidedTest.AT_ENTRY, 0, -1).late(3600));
        s.add(new GuidedTest.Step(GuidedTest.AT_ENTRY, GuidedTest.WIN_HF_S + 42, GuidedTest.PULL, "high-freq check", 0, null, null).waitEnd().late(900).quiet());
        s.add(waitWindow("first"));
        s.add(win(5, GuidedTest.CAPTURE, "OPTICAL", 120_000L, null, "CATCH1").quiet());
        s.add(win(15, GuidedTest.PROBE, GuidedTest.P_WIN, 0, null, "PROBE_WIN").quiet());
        s.add(win(100, GuidedTest.PULL, "SpO2 now", 0, null, null).card().quiet());
        if (palm) s.add(win(GuidedTest.WIN_EVERY_S - 60, GuidedTest.CUE, "", 0, "If you are awake: slowly turn your palm UP and keep it there.", "PALM_UP"));
        if (early) s.add(win(GuidedTest.WIN_EVERY_S - 30, GuidedTest.CAPTURE, "OPTICAL", 600_000L, null, "EARLY_CAPTURE").spanOk().quiet());
        else s.add(win(GuidedTest.WIN_EVERY_S + 5, GuidedTest.CAPTURE, "OPTICAL", 600_000L, null, "CATCH2").quiet());
        if (palm) s.add(win(GuidedTest.WIN_EVERY_S + 40, GuidedTest.CUE, "", 0, "Slowly turn your palm back down.", "PALM_DOWN"));      // FIX146 (SMOKE146 S9): after CATCH2 (T2 + 5), so the steps stay in time order and the 600-s capture goes
        int endAt = (early ? GuidedTest.WIN_EVERY_S - 30 : GuidedTest.WIN_EVERY_S + 5) + 610;
        s.add(win(endAt, GuidedTest.PULL, "after the second capture", 0, null, null).waitEnd().late(900).quiet());
        s.add(win(endAt + 15, GuidedTest.CUE, "", 0, "Done. You can get up.", "END").late(3600));
        String what = "The SpO2 line f(R) on held red / infrared, the hold length, flags 0x10 / 0x20 / 0x80, code 3, the 4-s averaging, 0x04 timing, the red / IR LED table, window settings, high-freq by day.";
        if (palm) what = "As A6, plus palm up before the second window: code 3 and R against posture.";
        if (early) what = "As A6, plus one capture started 30 s BEFORE the second window: the slot rule says that window is skipped.";
        return new GuidedTest.Def(id, title, 70, what, "60-70 min lying (a nap); phone on Do Not Disturb.",
                "Lie down, or sit with the arm supported. Phone on Do Not Disturb. Keep still; sleeping is fine. The app finds the strap's SLEEP state (about 13-30 min), then catches its SpO2 windows at about +34 and +54 min.",
                s.toArray(new GuidedTest.Step[0]));
    }
    static final GuidedTest.Def A6 = nap("A6", "A6 Nap SpO2", false, false);
    static final GuidedTest.Def A6B = nap("A6B", "A6B Nap SpO2, palm up", true, false);
    static final GuidedTest.Def A6C = nap("A6C", "A6C Nap SpO2, early start", false, true);

    static final GuidedTest.Def A5 = new GuidedTest.Def("A5", "A5 Slot rule (night)", 120,
            "The slot rule at night: a capture running when a window is due skips it (8 of 8 by day so far). One 30-min capture from 5 min before the first window k >= 1.",
            "A night or a nap of 2 h with the strap on.",
            "Start at bedtime with the strap on. The test runs by itself: it finds the SLEEP entry, then covers one predicted window with a capture.",
            cue(0, "Sleep as usual with the strap on. The test runs by itself.", "START").quiet(),
            pullEvery(GuidedTest.AT_START, 0, 5),
            waitSleep("Waiting for the strap's SLEEP state.", 4 * 3600),
            pullEvery(GuidedTest.AT_ENTRY, 0, -1).late(4 * 3600),
            waitWindow("k1"),
            win(-300, GuidedTest.CAPTURE, "OPTICAL", 1_800_000L, null, "SLOT_CAPTURE").spanOk().quiet(),
            win(1560, GuidedTest.PULL, "after the capture", 0, null, null).waitEnd().late(900).quiet(),
            win(1575, GuidedTest.CUE, "", 0, "Slot test done.", "END").quiet().late(3600));

    static final GuidedTest.Def[] ALL = { G1, G2, G3, G4, G5, D2, A6, A6B, A6C, A5 };

    static GuidedTest.Def byId(String id) { if (id == null) return null; for (GuidedTest.Def d : ALL) if (d.id.equals(id)) return d; return null; }
}
