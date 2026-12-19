package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW: the guided-test frame (item B9) and its definitions (G1-G5, D2, A5, A6) on a fake Hooks: 81 bodies, the plans, a full G2
//   run (steps, closing pulls, scorer, files, key lines), resume after process death (no second capture), late steps, the slot guard, refused sends, G1 taps with periodic
//   reads, the A6 nap on synthetic pulls (SLEEP entry, window T1 = entry + 1,173, catch at T1 + 5, 'SpO2 now' card, second catch), the high-freq and pause rules, the rewind on
//   a SLEEP exit, Stop, the live line, and the source rules of the six new files.

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class GuidedTestTest {
    private GuidedTestTest() {}

    static final long T0 = 1_796_300_000_000L;
    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02X ", x & 255)); return s.toString().trim(); }
    static File only(File dir, String suffix) { File[] fs = dir.listFiles(); if (fs != null) for (File f : fs) if (f.getName().endsWith(suffix)) return f; return null; }
    static String read(File f) throws Exception { return f == null ? "" : new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        T.suite("GuidedTestTest");
        // 1 the 81 rev 2 bodies (SPEC / BRIEF)
        T.eq("900 s = 02 A0 BB 0D 00 (G2)", "02 A0 BB 0D 00", hex(GuidedTest.body81(900_000L)));
        T.eq("780 s = 02 E0 E6 0B 00 (G4)", "02 E0 E6 0B 00", hex(GuidedTest.body81(780_000L)));
        T.eq("120 s = 02 C0 D4 01 00 (A6 catch 1)", "02 C0 D4 01 00", hex(GuidedTest.body81(120_000L)));
        T.eq("600 s = 02 C0 27 09 00 (A6 catch 2)", "02 C0 27 09 00", hex(GuidedTest.body81(600_000L)));
        T.eq("60 s = 02 60 EA 00 00 (A6 gate)", "02 60 EA 00 00", hex(GuidedTest.body81(60_000L)));
        T.eq("1,800 s = 02 40 77 1B 00 (A5)", "02 40 77 1B 00", hex(GuidedTest.body81(1_800_000L)));

        // 2 the definitions
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (GuidedTest.Def d : GuidedTests.ALL) {
            T.ok(d.id + ": unique id", ids.add(d.id));
            T.ok(d.id + ": title, decodes, needs, set-up and steps", !d.title.isEmpty() && d.decodes.length() > 40 && !d.needs.isEmpty() && d.setup.length() > 40 && d.steps.length >= 3);
            int lastAt = -1; boolean ordered = true;
            for (GuidedTest.Step s : d.steps) if (s.anchor == GuidedTest.AT_START) { ordered &= s.atS >= lastAt; lastAt = s.atS; }
            T.ok(d.id + ": steps timed from the start are in order", ordered);
            T.ok(d.id + ": found by id", GuidedTests.byId(d.id) == d);
        }
        T.eq("10 tests", 10, GuidedTests.ALL.length);
        T.ok("G2: optical capture of 900 s at 0, 7 reads of 84, ~15 min", cap(GuidedTests.G2, 0).arg.equals("OPTICAL") && cap(GuidedTests.G2, 0).ms == 900_000L && count(GuidedTests.G2, GuidedTest.PROBE) == 7 && GuidedTests.G2.minutes == 15);
        T.ok("G3: motion capture 840 s, walking tight then loose (gait), rolls 5-45 deg twice, taps", cap(GuidedTests.G3, 0).arg.equals("MOTION") && hasMark(GuidedTests.G3, "TIGHT_WALK") && hasMark(GuidedTests.G3, "LOOSE_WALK") && hasMark(GuidedTests.G3, "ROLL_45_2") && hasMark(GuidedTests.G3, "TAPS_FIRM")
                && cue(GuidedTests.G3, "TIGHT_WALK").contains("walk in place"));
        T.ok("G4: motion capture 780 s; metronome 90 / 110 / 130 then off", cap(GuidedTests.G4, 0).ms == 780_000L && cap(GuidedTests.G4, 0).arg.equals("MOTION") && metro(GuidedTests.G4).equals("90 110 130 0 "));
        T.ok("G5: 30 min lying, 16 slow roll cues, a 60-s tap block", cap(GuidedTests.G5, 0).ms == 1_800_000L && GuidedTests.G5.minutes == 30 && marks(GuidedTests.G5, "ROLL_") == 16 && hasMark(GuidedTests.G5, "TAPS_START") && hasMark(GuidedTests.G5, "TAPS_END"));
        T.ok("D2: 15 x (60 s off, 90 s on), motion capture 40 min, 84 in each state", cap(GuidedTests.D2, 0).ms == 2_400_000L && marks(GuidedTests.D2, "OFF_") == 15 && marks(GuidedTests.D2, "ON_") == 15 && count(GuidedTests.D2, GuidedTest.PROBE) == 30
                && at(GuidedTests.D2, "ON_1") - at(GuidedTests.D2, "OFF_1") == 60 && at(GuidedTests.D2, "OFF_2") - at(GuidedTests.D2, "ON_1") == 90);
        T.ok("G1: two taps (plugged in / unplugged), battery reads every 60 s and pack reads every 600 s while charging", GuidedTests.G1.steps[0].action == GuidedTest.WAIT_TAP && GuidedTests.G1.steps[2].action == GuidedTest.WAIT_TAP
                && String.join(",", GuidedTests.G1.steps[2].every).equals("BATT,60,PACK,600"));
        {
            GuidedTest.Def n = GuidedTests.A6;
            T.ok("A6: 60-s optical capture at +60 s, pulls every 3 min from +10 min, then WAIT_STATE, test-driven pulls after the entry, high-freq check pull at entry + 615", n.steps[1].ms == 60_000L && n.steps[1].atS == 60 && n.steps[2].action == GuidedTest.PULL_EVERY && n.steps[2].arg.equals("3") && n.steps[2].atS == 600
                    && n.steps[3].action == GuidedTest.WAIT_STATE && n.steps[4].arg.equals("-1") && n.steps[5].action == GuidedTest.PULL && n.steps[5].atS == 615 && n.steps[5].waitEnd && n.steps[6].action == GuidedTest.WAIT_WINDOW);
            T.ok("A6: catch 120 s at T1 + 5, window probe at T1 + 15, card pull at T1 + 100, catch 600 s at T2 + 5", winStep(n, GuidedTest.CAPTURE, 5).ms == 120_000L && winStep(n, GuidedTest.PROBE, 15).arg.equals("WIN") && winStep(n, GuidedTest.PULL, 100).card
                    && winStep(n, GuidedTest.CAPTURE, 1205).ms == 600_000L && !winStep(n, GuidedTest.CAPTURE, 1205).spanOk);
            T.ok("A6B: palm up 60 s before T2", winStep(GuidedTests.A6B, GuidedTest.CUE, 1140) != null && hasMark(GuidedTests.A6B, "PALM_UP"));
            T.ok("A6C: the second capture starts at T2 - 30 on purpose (spanOk)", winStep(GuidedTests.A6C, GuidedTest.CAPTURE, 1170).spanOk && winStep(GuidedTests.A6C, GuidedTest.CAPTURE, 1205) == null);
            T.ok("A5: one 30-min capture from T - 300 at the first window k >= 1, on purpose", winStep(GuidedTests.A5, GuidedTest.CAPTURE, -300).ms == 1_800_000L && winStep(GuidedTests.A5, GuidedTest.CAPTURE, -300).spanOk && hasArg(GuidedTests.A5, GuidedTest.WAIT_WINDOW, "k1"));
            T.ok("night steps are quiet (no buzz while asleep)", !winStep(n, GuidedTest.CAPTURE, 5).vibrate && !n.steps[3].vibrate);
        }

        // 3 slot guard (pure)
        T.eq("capture across T: shortened to end 10 s before it", 90_000L, GuidedTest.slotGuard(900, 900_000L, new double[] { 1000 }, false));
        T.eq("capture across T with under 60 s left: refused", -1L, GuidedTest.slotGuard(970, 120_000L, new double[] { 1000 }, false));
        T.eq("capture starting at T + 5: holds the window, allowed", 0L, GuidedTest.slotGuard(1005, 120_000L, new double[] { 1000 }, false));
        T.eq("capture starting at T + 28: allowed", 0L, GuidedTest.slotGuard(1028, 600_000L, new double[] { 1000 }, false));
        T.eq("capture starting at T + 1: refused (not a hold)", -1L, GuidedTest.slotGuard(1001, 60_000L, new double[] { 1000 }, false));
        T.eq("capture between windows: allowed", 0L, GuidedTest.slotGuard(1040, 600_000L, new double[] { 1000, 2200 }, false));
        T.eq("capture ending 1 s before T: allowed", 0L, GuidedTest.slotGuard(800, 199_000L, new double[] { 1000 }, false));
        T.eq("on purpose (spanOk): allowed", 0L, GuidedTest.slotGuard(900, 900_000L, new double[] { 1000 }, true));
        T.eq("no plan: allowed", 0L, GuidedTest.slotGuard(900, 900_000L, null, false));

        // 4 a full G2 run
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
            int rc = GuidedTest.start(h, "G2");
            if (BuildConfig.COPY_H) { T.eq("copy H: no test starts", GuidedTest.R_COPY_H, rc); System.exit(T.done()); }
            T.eq("G2 starts", GuidedTest.OK, rc);
            T.eq("capture at 0: optical, 900 s", "0 1 900000", (h.captures.get(0)[0] - T0) + " " + h.captures.get(0)[1] + " " + h.captures.get(0)[2]);
            T.eq("capture label lets the hold through", "[GTEST G2]", h.captureLabels.get(0));
            T.ok("first cue shown", h.cues.get(0).startsWith("Strap on your wrist"));
            T.near("an alarm is asked for the next step (+60 s, strap time)", (T0 + 60_000L) / 1000.0 + h.strapMinusPhoneS, h.alarms.get(h.alarms.size() - 1), 1e-6);
            GuidedTest.Run r = GuidedTest.current(h);
            String[] lv = GuidedTest.live(r, T0 + 1000);
            T.eq("live: next cue with its count-down", "Next in 1:59: Take the strap off and lay it face UP on the table in room light.", lv[1]);
            T.eq("live: progress", "G2 Wear bench \u00b7 step 2 of 15 \u00b7 0:01", lv[2]);
            T.ok("no tap button", GuidedTest.tapLabel(r) == null);
            T.eq("busy: a second test is refused", GuidedTest.R_BUSY, GuidedTest.start(h, "G4"));
            T.eq("unknown id", GuidedTest.R_UNKNOWN, GuidedTest.start(h, "ZZ"));
            h.runTo(T0 + 900_000L, 1000);
            r = GuidedTest.current(h);
            T.eq("steps done at 15:00: closing", GuidedTest.CLOSING, r.phase);
            T.eq("7 reads of 84", 7, h.probes.size());
            T.eq("8 marks in the data", "[GTEST G2 ON_WRIST, GTEST G2 FACE_UP, GTEST G2 FACE_DOWN, GTEST G2 SOCK, GTEST G2 TORCH, GTEST G2 PALM, GTEST G2 BACK_ON, GTEST G2 END]", h.marks.toString());
            T.eq("pull interval back to normal at the end", Integer.valueOf(0), h.pullEvery.get(h.pullEvery.size() - 1));
            T.eq("one capture only", 1, h.captures.size());
            h.runTo(T0 + 1_019_000L, 1000);
            T.eq("no closing pull before +2 min", 0, h.pulls.size());
            h.runTo(T0 + 1_020_000L, 1000);
            T.ok("closing pull 1 at +2 min after the capture's end", h.pulls.size() == 1 && h.pulls.get(0).endsWith("GTEST G2 closing 1"));
            List<byte[]> fr = new ArrayList<>(); long s0 = (long) Math.ceil(r.startS);
            for (int s = 0; s < 1000; s++) fr.add(GuidedSynth.r18(70_000 + s, s0 + s, s >= 120 && s < 720 ? 3 : 0, 0));
            h.events.add(new TestScore.Ev(120, (long) Math.floor(r.startS + 134), new byte[] { 0, 2, 3, 17, 0, 0, 0, 0, 0, 0 }));
            h.events.add(new TestScore.Ev(10, s0 + 129, new byte[0]));
            h.pullEnds(fr);
            T.eq("scored after closing pull 1", 1, GuidedTest.current(h).scored);
            T.ok("card saved: " + h.kv.get("card_G2"), h.kv.get("card_G2") != null && h.kv.get("card_G2").startsWith("G2 Wear bench \u00b7 OBSERVED") && h.kv.get("card_G2").contains("first look"));
            h.runTo(T0 + 1_500_000L, 5000);
            T.ok("closing pull 2 at +10 min", h.pulls.size() == 2 && h.pulls.get(1).endsWith("closing 2"));
            h.pullEnds(new ArrayList<byte[]>());
            T.eq("done after pass 2", GuidedTest.DONE, GuidedTest.current(h).phase);
            T.ok("final card has no 'first look'", !h.kv.get("card_G2").contains("first look"));
            File csv = only(h.dir, GuidedTest.base(r) + ".csv"), sc = only(h.dir, "_score.txt");
            String c = read(csv), st = read(sc);
            T.ok("test_G2_<start>.csv: header + 15 step rows", c.startsWith("step,planned_s,actual_s,strap_s,action,arg,result,cue\n") && c.split("\n").length == 16);
            T.ok("csv: the capture row", c.contains("0,0.0,0.0,") && c.contains(",CAPTURE,OPTICAL 900000 ms,SENT,"));
            T.ok("score file: both passes, expected and observed: " + st.length(), st.contains("== pass 1") && st.contains("== pass 2") && st.contains("EXPECTED") && st.contains("WHAT HAPPENED") && st.contains("ev120 2->3 code 17 at +14 s"));
            T.ok("key lines: GTEST_START, 15 GTEST_STEP, GTEST_STEPS_END, 2 GTEST_PULL, 2 GTEST_SCORE, GTEST_END", h.logHas("GTEST_START id=G2") && h.logCount("GTEST_STEP ") == 15 && h.logHas("GTEST_STEPS_END id=G2") && h.logCount("GTEST_PULL ") == 2 && h.logCount("GTEST_SCORE ") == 2 && h.logHas("GTEST_END id=G2 result=DONE"));
            T.ok("done: live shows the card", GuidedTest.live(GuidedTest.current(h), h.now)[0].startsWith("G2 Wear bench"));
            T.eq("a new test may start after DONE", GuidedTest.OK, GuidedTest.start(h, "G1"));
        }

        // 5 resume after process death: no second capture
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
            GuidedTest.start(h, "G4");
            h.runTo(T0 + 200_000L, 1000);
            GuidedTest.Run r = GuidedTest.current(h);
            T.eq("G4 at 3:20: step 3, metronome 110", "3 110", r.step + " " + r.metro);
            GuidedTest.Run d = GuidedTest.decode(h.kv.get("run"));
            T.ok("encode / decode keeps the run", d != null && d.id.equals("G4") && d.step == 3 && d.metro == 110 && d.startMs == T0 && d.marks.size() == r.marks.size() && Math.abs(d.offS - r.offS) < 1e-9 && d.capUntilMs == r.capUntilMs && d.phase == GuidedTest.RUNNING);
            GuidedTest.forget();
            r = GuidedTest.current(h);
            T.eq("a new process loads it", "G4 3", r.id + " " + r.step);
            h.runTo(T0 + 800_000L, 1000);
            T.eq("finished after resume, one capture only", "2 1", GuidedTest.current(h).phase + " " + h.captures.size());
            T.ok("decode of rubbish is null", GuidedTest.decode("x=1") == null && GuidedTest.decode(null) == null && GuidedTest.decode("id=NOPE\n") == null);
        }

        // 6 late steps after a long gap (the phone slept, no alarm): missed, not run late
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
            GuidedTest.start(h, "G2");
            h.now = T0 + 400_000L; GuidedTest.tick(h);
            int missed = 0; for (String s : h.log) if (s.startsWith("GTEST_STEP") && s.contains("result=MISSED")) missed++;
            T.eq("5 steps past their lateness missed (reads 30 s, cues 120 s)", 5, missed);
            T.eq("the 6:00 cue still runs at 6:40 (within 120 s)", "Cover it with a black sock.", h.cues.get(h.cues.size() - 1));
            T.eq("no read was sent late", 0, h.probes.size());
        }

        // 7 the slot guard in the frame, and refused sends
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
            h.plan = new double[] { T0 / 1000.0 + h.strapMinusPhoneS + 30 };
            GuidedTest.start(h, "G2");
            T.ok("a window predicted 30 s ahead: the 900-s capture is refused", h.captures.isEmpty() && h.logHas("GTEST_SLOTGUARD id=G2 n=0") && h.log.toString().contains("refused"));
            GuidedTest.forget();
            h = new GuidedSynth.Hooks(T0); h.plan = new double[] { T0 / 1000.0 + h.strapMinusPhoneS + 300 };
            GuidedTest.start(h, "G2");
            T.eq("a window 300 s ahead: capture shortened to end 10 s before it", 290_000L, h.captures.get(0)[2]);
            GuidedTest.forget();
            h = new GuidedSynth.Hooks(T0); h.captureRc = 5;
            GuidedTest.start(h, "G2");
            T.ok("refused capture: retried later", h.captures.isEmpty() && h.logHas("GTEST_RETRY id=G2 n=0 action=CAPTURE rc=5"));
            h.captureRc = 0; h.runTo(T0 + 15_000L, 1000);
            T.eq("sent on the retry 15 s later", T0 + 15_000L, h.captures.get(0)[0]);
            GuidedTest.forget();
            h = new GuidedSynth.Hooks(T0); h.captureRc = 5;
            GuidedTest.start(h, "G2"); h.runTo(T0 + 61_000L, 1000);
            T.ok("still refused after its 60 s: given up, logged", h.captures.isEmpty() && h.log.toString().contains("result=REFUSED_5_(gave_up_after_5)"));
        }

        // 8 G1: two taps, periodic reads while charging
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
            GuidedTest.start(h, "G1");
            T.eq("tap button 'Plugged in'", "Plugged in", GuidedTest.tapLabel(GuidedTest.current(h)));
            h.runTo(T0 + 30_000L, 1000);
            T.eq("waits for the tap", 0, GuidedTest.current(h).step);
            GuidedTest.tap(h);
            T.eq("tap -> PLUG_IN", "GTEST G1 PLUG_IN", h.marks.get(0));
            h.runTo(T0 + 209_000L, 1000); T.eq("WORN not before tap + 180 s", 1, h.marks.size());
            h.runTo(T0 + 210_000L, 1000); T.eq("WORN at tap + 180 s", "GTEST G1 WORN", h.marks.get(1));
            h.runTo(T0 + 1_210_000L, 1000);
            int batt = 0, pack = 0; for (String p : h.probes) { if (p.endsWith(":BATT")) batt++; if (p.endsWith(":PACK")) pack++; }
            T.eq("battery reads every 60 s while waiting (1,000 s)", 17, batt);
            T.eq("pack reads every 600 s", 2, pack);
            T.eq("tap button 'Unplugged'", "Unplugged", GuidedTest.tapLabel(GuidedTest.current(h)));
            GuidedTest.tap(h); h.runTo(T0 + 1_216_000L, 1000);
            T.eq("UNPLUG, END, closing", "GTEST G1 UNPLUG GTEST G1 END 2", h.marks.get(2) + " " + h.marks.get(3) + " " + GuidedTest.current(h).phase);
        }

        // 9 the state tracking rules (pure): entry, exit, pauses, high-freq
        {
            GuidedTest.Run r = new GuidedTest.Run(); r.startS = 0;
            List<byte[]> f = new ArrayList<>();
            for (int i = 0; i < 100; i++) f.add(GuidedSynth.r18(i, i, 1, 0));
            for (int i = 100; i < 200; i++) f.add(GuidedSynth.r18(i, i, 2, 0));
            f.add(GuidedSynth.r18(200, 220, 2, 0));
            for (int i = 201; i <= 300; i++) f.add(GuidedSynth.r18(i, i + 20, 2, 0));
            GuidedTest.track(r, f);
            T.eq("entry into 2 from 1 at ts 100 (idx 100)", "100.0 100", r.entryS + " " + r.entryIdx);
            T.near("a ts jump of 21 s over 1 record = 20 pause seconds", 20.0, r.pauseS, 1e-9);
            T.eq("newest record", "320.0 300", r.lastTs + " " + r.lastIdx);
            List<byte[]> g = new ArrayList<>();
            for (int i = 301; i < 1000; i++) g.add(GuidedSynth.r18(i, i + 20, 2, (i + 20 >= 673 && i + 20 < 703) ? 96 : 0));
            GuidedTest.track(r, g);
            T.eq("a window at entry + 573: high-freq", 1, r.highFreq);
            GuidedTest.track(r, java.util.Collections.singletonList(GuidedSynth.r18(1000, 1020, 0, 0)));
            T.ok("any exit from 2 resets the entry", Double.isNaN(r.entryS) && r.entryIdx == -1);
            GuidedTest.track(r, java.util.Collections.singletonList(GuidedSynth.r18(999, 1019, 2, 0)));
            T.eq("older records are not read twice", 1000L, r.lastIdx);
        }

        // 10 A6 nap on synthetic pulls
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0); h.strapMinusPhoneS = 1000.0;
            final long S0 = T0 / 1000 + 1000; final int E = 1000;      // SLEEP entry at +1,000 s
            Nap nap = new Nap(S0, E);
            GuidedTest.start(h, "A6");
            T.ok("A6: lie-down cue", h.cues.get(0).startsWith("Lie down"));
            h.runTo(T0 + 60_000L, 1000);
            T.eq("60-s optical capture at +60 s", "60000 1 60000", (h.captures.get(0)[0] - T0) + " " + h.captures.get(0)[1] + " " + h.captures.get(0)[2]);
            h.runTo(T0 + 600_000L, 1000);
            T.eq("pulls every 3 min from +10 min", Integer.valueOf(3), h.pullEvery.get(h.pullEvery.size() - 1));
            h.runTo(T0 + 780_000L, 1000); h.pullEnds(nap.upTo(780, true));
            h.runTo(T0 + 960_000L, 1000); h.pullEnds(nap.upTo(960, false));
            T.eq("still waiting before the entry", GuidedTest.WAIT_STATE, GuidedTests.A6.steps[GuidedTest.current(h).step].action);
            h.runTo(T0 + 1_140_000L, 1000); h.pullEnds(nap.upTo(1140, false));
            GuidedTest.Run r = GuidedTest.current(h);
            T.near("SLEEP entry found (strap ts)", S0 + E, r.entryS, 1e-9);
            T.eq("after the entry: no automatic pulls (the test pulls)", Integer.valueOf(-1), h.pullEvery.get(h.pullEvery.size() - 1));
            int pullsBefore = h.pulls.size();
            h.runTo(T0 + 1_614_000L, 1000); T.eq("no pull before entry + 615", pullsBefore, h.pulls.size());
            h.runTo(T0 + 1_615_000L, 1000); T.eq("high-freq check pull at entry + 615", pullsBefore + 1, h.pulls.size());
            h.runTo(T0 + 1_625_000L, 1000); h.pullEnds(nap.upTo(1625, false));
            r = GuidedTest.current(h);
            T.near("window T1 = entry + 1,173 (strap s)", S0 + E + 1173, r.winS, 1e-9);
            T.ok("GTEST_WAIT what=WINDOW logged", h.logHas("GTEST_WAIT id=A6 what=WINDOW") && h.log.toString().contains("base=1173"));
            h.runTo(T0 + (E + 1177) * 1000L, 1000); T.eq("no catch before T1 + 5", 1, h.captures.size());
            h.runTo(T0 + (E + 1178) * 1000L, 1000);
            T.eq("catch at T1 + 5: optical 120 s", "1 120000", h.captures.get(1)[1] + " " + h.captures.get(1)[2]);
            T.near("catch time = T1 + 5 on the strap clock", S0 + E + 1178, h.captures.get(1)[0] / 1000.0 + 1000.0, 1e-9);
            T.eq("catch label", "[GTEST A6] [SPO2 CATCH]", h.captureLabels.get(1));
            h.runTo(T0 + (E + 1188) * 1000L, 1000);
            T.ok("window probe at T1 + 15", h.probes.get(h.probes.size() - 1).endsWith(":WIN"));
            h.runTo(T0 + (E + 1273) * 1000L, 1000);
            T.ok("card pull at T1 + 100", h.pulls.get(h.pulls.size() - 1).contains("GTEST A6 step 9"));
            h.runTo(T0 + (E + 1280) * 1000L, 1000); h.pullEnds(nap.upTo(E + 1280, false));
            String card = h.kv.get("card_now");
            T.ok("'SpO2 now' card: strap value first, phone beside it, labelled: " + card, card != null && card.startsWith("SpO2 now: strap 96 %") && card.contains("phone 96 % (formula not yet checked)"));
            T.ok("SPO2_CALC and SPO2_NOW lines", h.logHas("SPO2_CALC ") && h.logHas("SPO2_NOW id=A6 strap=96 phone=96"));
            T.ok("spo2_calc rows written", only(h.dir, "_spo2_calc.csv") != null);
            h.runTo(T0 + (E + 2378) * 1000L, 1000);
            T.eq("second catch at T2 + 5: 600 s", "600000", String.valueOf(h.captures.get(2)[2]));
            h.runTo(T0 + (E + 2988) * 1000L, 1000);
            h.runTo(T0 + (E + 2995) * 1000L, 1000); h.pullEnds(nap.upTo(E + 2995, false));
            h.runTo(T0 + (E + 3003) * 1000L, 1000);
            T.eq("steps done: closing", GuidedTest.CLOSING, GuidedTest.current(h).phase);
            h.runTo(T0 + (E + 3123) * 1000L, 1000); h.pullEnds(nap.upTo(E + 3123, false));
            h.runTo(T0 + (E + 3603) * 1000L, 5000); h.pullEnds(nap.upTo(E + 3603, false));
            T.eq("A6 done", GuidedTest.DONE, GuidedTest.current(h).phase);
            String st = read(only(h.dir, "_score.txt"));
            T.ok("A6 score: entry, window, held seconds PASS, phone vs strap, second hold: " + st.length(), st.contains("SLEEP entry 16:40 after lying down") && st.contains("seen at +0 s from the plan, 30 s long")
                    && st.contains("catch 1: 102 s of red / infrared held (pass at 60 s or more: PASS)") && st.contains("phone SpO2 96 % (formula not yet checked)") && st.contains("catch 2 held red / infrared for 600 s")
                    && st.contains("60-s capture at +60 s: 60 R20 frames stored, the last +59 s after the start (ends at 60 s: yes)"));
            T.ok("A6 card", h.kv.get("card_A6").startsWith("A6 Nap SpO2 \u00b7 OBSERVED: held 102 s of red / infrared; phone 96 % beside strap 96 % (formula not yet checked)"));
        }

        // 11 leaving SLEEP before the window: back to waiting
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0); h.strapMinusPhoneS = 1000.0;
            final long S0 = T0 / 1000 + 1000;
            Nap nap = new Nap(S0, 700); nap.exitAt = 850;
            GuidedTest.start(h, "A6");
            h.runTo(T0 + 780_000L, 1000); h.pullEnds(nap.upTo(780, false));
            T.ok("entry at +700 found", !Double.isNaN(GuidedTest.current(h).entryS) && GuidedTest.current(h).step > GuidedTests.A6.waitStateIndex());
            h.runTo(T0 + 900_000L, 1000); h.pullEnds(nap.upTo(900, false));
            T.eq("exit from SLEEP before the window: back to WAIT_STATE", GuidedTests.A6.waitStateIndex(), GuidedTest.current(h).step);
            T.eq("pulls every 3 min again", Integer.valueOf(3), h.pullEvery.get(h.pullEvery.size() - 1));
            T.ok("GTEST_RESET logged", h.logHas("GTEST_RESET id=A6"));
        }

        // 12 Stop
        {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
            GuidedTest.start(h, "G4"); h.runTo(T0 + 200_000L, 1000);
            GuidedTest.stop(h, "owner");
            GuidedTest.Run r = GuidedTest.current(h);
            T.ok("Stop: the test's capture is stopped with its label", h.stops.size() == 1 && h.stops.get(0).equals("[GTEST G4]"));
            T.eq("Stop: closing, metronome off, marked stopped", "2 0 true", r.phase + " " + r.metro + " " + r.stopped);
            T.ok("GTEST_STOP logged", h.logHas("GTEST_STOP id=G4"));
            GuidedTest.stop(h, "again");
            T.ok("Stop in closing: done, no score", GuidedTest.current(h).phase == GuidedTest.DONE && h.logHas("GTEST_END id=G4 result=STOPPED_IN_CLOSING") && h.logCount("GTEST_SCORE") == 0);
        }
        GuidedTest.forget();

        // 13 source rules of the six new files
        String[] files = { "GuidedTest.java", "GuidedTests.java", "TestScore.java", "TestSheet.java", "Spo2Calc.java", "Spo2Night.java" };
        for (String f : files) {
            String t = T.text("app/src/main/java/com/noop/mgecg/" + f), code = NoDeleteGuardTest.codeOf(t);
            T.ok(f + ": FILE VERSION 0.146.0 header", t.contains("// FILE VERSION 0.146.0 (18 Dec 2026): ("));
            for (String bad : new String[] { "BluetoothGatt", "writeCharacteristic", "PolarPmd", "android.bluetooth" }) T.ok(f + ": no '" + bad + "'", !t.contains(bad));
            T.ok(f + ": no Protocol. in code", !java.util.regex.Pattern.compile("(^|[^A-Za-z0-9_])Protocol\\.").matcher(code).find());
            T.ok(f + ": no .delete(", !code.contains(".delete("));
            T.ok(f + ": declares no strap send(int cmd", !java.util.regex.Pattern.compile("void\\s+send\\s*\\(\\s*int\\s+cmd").matcher(code).find());
            T.eq(f + ": every file writer appends", 0, NoDeleteGuardTest.writers(code));
        }
        T.ok("copy H guards: start / stop / tick / tap / afterPull return, the sheet does not open", T.text("app/src/main/java/com/noop/mgecg/GuidedTest.java").contains("if (BuildConfig.COPY_H) return R_COPY_H;")
                && T.text("app/src/main/java/com/noop/mgecg/TestSheet.java").contains("if (BuildConfig.COPY_H) return;"));
        System.exit(T.done());
    }

    /** Synthetic nap: R18 each second (WAKE to 120 s, STILL to the entry, SLEEP after), window seconds at T1 / T2, R20 for the gate, catch 1 (R 0.75) and catch 2. */
    static final class Nap {
        final long s0; final int e; int exitAt = -1; int done = -1;
        Nap(long s0, int e) { this.s0 = s0; this.e = e; }
        List<byte[]> upTo(int sec, boolean gate) {
            List<byte[]> o = new ArrayList<>();
            int t1 = e + 1173, t2 = t1 + 1200;
            for (int s = done + 1; s <= sec; s++) {
                int st = s < 120 ? 0 : s < e ? 1 : 2; if (exitAt > 0 && s >= exitAt) st = 1;
                int b82 = 0;
                if (st == 2 && ((s >= t1 && s < t1 + 30) || (s >= t2 && s < t2 + 30))) { int k = s >= t2 ? s - t2 : s - t1; b82 = k < 2 ? 32 : 96; }
                o.add(GuidedSynth.r18(50_000 + s, s0 + s, st, b82));
                if (gate && s >= 60 && s < 120) o.add(GuidedSynth.r20(90_000 + s, s0 + s, 0, 10, 0, 20, 0, 1.2, 0, 8, 0));
            }
            if (sec >= e + 1280 && done < e + 1280) o.addAll(GuidedSynth.r20Run(50_000 + e + 1178, s0 + e + 1178, 102, 0.75));
            if (sec >= e + 2995 && done < e + 2995) o.addAll(GuidedSynth.r20Run(50_000 + e + 2378, s0 + e + 2378, 600, 0.75));
            done = sec;
            return o;
        }
    }

    static GuidedTest.Step cap(GuidedTest.Def d, int at) { for (GuidedTest.Step s : d.steps) if (s.action == GuidedTest.CAPTURE && s.atS == at && s.anchor == GuidedTest.AT_START) return s; return null; }
    static GuidedTest.Step winStep(GuidedTest.Def d, int action, int at) { for (GuidedTest.Step s : d.steps) if (s.action == action && s.atS == at && s.anchor == GuidedTest.AT_WIN) return s; return null; }
    static int count(GuidedTest.Def d, int action) { int n = 0; for (GuidedTest.Step s : d.steps) if (s.action == action) n++; return n; }
    static boolean hasMark(GuidedTest.Def d, String m) { for (GuidedTest.Step s : d.steps) if (m.equals(s.mark)) return true; return false; }
    static boolean hasArg(GuidedTest.Def d, int action, String arg) { for (GuidedTest.Step s : d.steps) if (s.action == action && arg.equals(s.arg)) return true; return false; }
    static int marks(GuidedTest.Def d, String prefix) { int n = 0; for (GuidedTest.Step s : d.steps) if (s.mark != null && s.mark.startsWith(prefix)) n++; return n; }
    static int at(GuidedTest.Def d, String m) { for (GuidedTest.Step s : d.steps) if (m.equals(s.mark)) return s.atS; return -1; }
    static String cue(GuidedTest.Def d, String m) { for (GuidedTest.Step s : d.steps) if (m.equals(s.mark)) return s.cue; return ""; }
    static String metro(GuidedTest.Def d) { StringBuilder b = new StringBuilder(); for (GuidedTest.Step s : d.steps) if (s.action == GuidedTest.METRO) b.append(s.arg).append(' '); return b.toString(); }
}
