package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW: TestScore (item B9) on synthetic spans: G1 time-to-full and charger timing, G3 fit with gait, G4 cadence from byte 105,
//   G5 rolls vs taps, D2 cycles, A6C slot skip, A5 slot rule; honest 'not enough data'; card and file text.

import java.util.ArrayList;
import java.util.List;

public final class TestScoreTest {
    private TestScoreTest() {}

    static final long S = 1_796_000_000L;
    static GuidedTest.Run run(String id, double endS, String... marksAt) {
        GuidedTest.Run r = new GuidedTest.Run(); r.id = id; r.offS = 0; r.startMs = S * 1000L; r.startS = S; r.endMs = (long) (endS * 1000); r.phase = GuidedTest.CLOSING;
        for (int i = 0; i + 1 < marksAt.length; i += 2) { double t = Double.parseDouble(marksAt[i + 1]); r.marks.add(new GuidedTest.Mark(marksAt[i], t, (long) (t * 1000))); }
        return r;
    }
    static void mark(GuidedTest.Run r, String m, double t) { r.marks.add(new GuidedTest.Mark(m, t, (long) (t * 1000))); }
    static boolean has(TestScore.Score s, String part) { for (String o : s.observed) if (o.contains(part)) return true; System.out.println("  observed: " + s.observed); return false; }
    static byte[] ev3(int pct10, int ttfMin) { byte[] b = new byte[18]; GuidedSynth.u32(b, 1, pct10); b[15] = (byte) (ttfMin % 60); b[16] = (byte) (ttfMin / 60); return b; }

    public static void main(String[] a) {
        T.suite("TestScoreTest");
        // G1
        {
            double plug = S + 100, unplug = plug + 3600;
            GuidedTest.Run r = run("G1", unplug + 5, "PLUG_IN", String.valueOf(plug), "WORN", String.valueOf(plug + 180), "UNPLUG", String.valueOf(unplug));
            List<TestScore.Ev> ev = new ArrayList<>();
            ev.add(new TestScore.Ev(7, (long) plug + 8, new byte[0])); ev.add(new TestScore.Ev(117, (long) plug + 9, new byte[] { 0, 2 })); ev.add(new TestScore.Ev(8, (long) unplug + 5, new byte[0]));
            for (int k = 0; k <= 10; k++) ev.add(new TestScore.Ev(3, (long) plug + 60 + 300 * k, ev3(Math.min(1000, 600 + 50 * k), Math.max(0, 42 - 5 * k))));
            TestScore.Score s = TestScore.score(GuidedTests.G1, r, new ArrayList<byte[]>(), ev, 2);
            T.ok("G1: charger events against the taps", has(s, "plug-in: event 7 +8 s, event 117 +9 s after the tap") && has(s, "unplug: event 8 +5 s"));
            T.ok("G1: % -> time-to-full pairs", has(s, "60.0 % -> 42 min, 65.0 % -> 37 min"));
            T.ok("G1: full 2 min before the strap's own time-to-full", has(s, "100 % came at +41 min (-2.0 min)"));
            T.eq("G1 card", "G1 Charge \u00b7 OBSERVED: full -2 min against the strap's own time-to-full", s.card);
            T.ok("G1: expected says it cannot set the time-left factor", s.expected.get(1).contains("cannot set it"));
            TestScore.Score n = TestScore.score(GuidedTests.G1, run("G1", S + 10), new ArrayList<byte[]>(), ev, 1);
            T.ok("G1 without a tap: not enough data, said plainly", !n.enough && n.verdict.equals("NOT_ENOUGH_DATA") && n.card.startsWith("G1 Charge \u00b7 not enough data: no 'Plugged in' tap") && n.card.contains("first look"));
        }
        // G3
        {
            GuidedTest.Run r = run("G3", S + 840, "TIGHT_WALK", String.valueOf(S), "LOOSE_WALK", String.valueOf(S + 180), "SIT", String.valueOf(S + 360));
            int t = 390; for (int rep = 1; rep <= 2; rep++) for (int deg : GuidedTests.ROLL_DEG) { mark(r, "ROLL_" + deg + "_" + rep, S + t); mark(r, "BACK_" + deg + "_" + rep, S + t + 12); t += 27; }
            mark(r, "TAPS_LIGHT", S + 720); mark(r, "TAPS_MEDIUM", S + 735); mark(r, "TAPS_FIRM", S + 750); mark(r, "STILL", S + 765);
            List<byte[]> f = new ArrayList<>();
            for (int s = 0; s < 840; s++) {
                boolean walk = s < 360; int fit = s >= 30 && s <= 170 ? 2 : (s >= 200 && s <= 350 ? 1 : 0); int b105 = walk && s != 100 ? 60 : 0;
                double dyn = s >= 390 && s < 714 ? 0.01 + 0.001 * ((s - 390) / 27 % 6) : 0.005; int move = s >= 750 && s < 760 ? 1 : 0;
                f.add(GuidedSynth.r18(s, S + s, 0, 0, move, fit, b105, 0, 0, dyn));
            }
            List<TestScore.Ev> ev = new ArrayList<>(); ev.add(new TestScore.Ev(14, S + 752, new byte[0])); ev.add(new TestScore.Ev(14, S + 756, new byte[0]));
            TestScore.Score s = TestScore.score(GuidedTests.G3, r, f, ev, 2);
            T.ok("G3: tight walk with gait and fit class 2", has(s, "TIGHT_WALK: 165 s, gait (byte 105 not 0) 164 s, fit bits set 141 s (class 1 / 2 / 3: 0 / 141 / 0)"));
            T.ok("G3: loose walk class 1", has(s, "LOOSE_WALK: 165 s, gait (byte 105 not 0) 165 s, fit bits set 151 s (class 1 / 2 / 3: 151 / 0 / 0)"));
            T.ok("G3: fit without gait counted", has(s, "fit bits set with byte 105 = 0 while walking: 1 s (expected 0)"));
            T.ok("G3: rolls per angle", has(s, "rolls (both repeats): 5 deg max dyn_g 0.010 g, 0 movement s; 10 deg max dyn_g 0.011 g"));
            T.ok("G3: taps", has(s, "TAPS_FIRM: event 14 x2, 10 movement s"));
            T.ok("G3: enough", s.enough && s.card.contains("fit bits without gait 1 s"));
        }
        // G4
        {
            GuidedTest.Run r = run("G4", S + 780, "SPM90", String.valueOf(S), "SPM110", String.valueOf(S + 180), "SPM130", String.valueOf(S + 360), "STAIRS", String.valueOf(S + 540));
            List<byte[]> f = new ArrayList<>(); double steps = 0;
            for (int s = 0; s < 600; s++) {
                int spm = s < 180 ? 90 : s < 360 ? 110 : s < 540 ? 130 : 0;
                int b105 = spm == 0 ? 0 : (int) Math.round(spm / 2.0 / 0.7324), b59 = spm == 0 ? 0 : (int) Math.round(60000.0 / spm / 5.02);
                steps += spm / 60.0;
                f.add(GuidedSynth.r18(s, S + s, 0, 0, 1, 0, b105, (int) steps, b59, 0.1));
            }
            TestScore.Score s = TestScore.score(GuidedTests.G4, r, f, new ArrayList<TestScore.Ev>(), 2);
            T.ok("G4: 90 steps/min from byte 105 (ratio 0.993), counter, byte 59", has(s, "90 steps/min: 160 s with byte 105, median 61.0 -> 2 x 0.7324 x b105 = 89.4 steps/min (ratio 0.993); counter 90.") && has(s, "byte 59 median 133.0 (x 5.02 ms = 89.9 steps/min)"));
            T.ok("G4: 130 steps/min ratio 1.003", has(s, "130 steps/min: 160 s with byte 105, median 89.0 -> 2 x 0.7324 x b105 = 130.4 steps/min (ratio 1.003)"));
            T.eq("G4 card", "G4 Metronome walk \u00b7 OBSERVED: cadence from byte 105 / beat = 0.99 / 1.00 / 1.00 at 90 / 110 / 130", s.card);
        }
        // G5
        {
            GuidedTest.Run r = run("G5", S + 1800, "LIE", String.valueOf(S));
            int[] ups = { 300, 360, 420, 480, 540, 1200, 1260, 1320 };
            for (int i = 0; i < ups.length; i++) { mark(r, "ROLL_UP_" + (i + 1), S + ups[i]); mark(r, "ROLL_DOWN_" + (i + 1), S + ups[i] + 30); }
            mark(r, "TAPS_START", S + 1440); mark(r, "TAPS_END", S + 1500);
            List<byte[]> f = new ArrayList<>();
            for (int s = 0; s < 1800; s++) {
                int st = s < 60 ? 0 : s < 900 ? 1 : s < 1450 ? 2 : 0; int mv = s == 30 || (s >= 1445 && s < 1495) ? 1 : 0;
                f.add(GuidedSynth.r18(s, S + s, st, 0, mv, 0, 0, 0, 0, mv == 1 ? 0.2 : 0.01));
            }
            TestScore.Score s = TestScore.score(GuidedTests.G5, r, f, new ArrayList<TestScore.Ev>(), 2);
            T.ok("G5: state timeline", has(s, "states after lying down: WAKE at 0:00, STILL at 1:00, SLEEP at 15:00, WAKE at 24:10"));
            T.ok("G5: rolls without movement", has(s, "rolls: 0 of 16 had movement seconds (byte 81 bit 0); largest dyn_g in a roll 0.010 g"));
            T.ok("G5: SLEEP and the last movement before it", has(s, "SLEEP at 15:00 after lying; last movement second before it 0:30 (not a roll)"));
            T.ok("G5: taps", has(s, "taps: 50 movement s in 60 s (expected 46+); state SLEEP before, lowest WAKE during / after"));
            T.eq("G5 card", "G5 Forearm rolls vs taps (lying) \u00b7 OBSERVED: 0 of 16 slow rolls counted as movement; SLEEP at 15:00", s.card);
            TestScore.Score n = TestScore.score(GuidedTests.G5, r, f.subList(0, 300), new ArrayList<TestScore.Ev>(), 2);
            T.ok("G5 with 5 min of data: not enough", !n.enough && n.card.contains("not enough data"));
        }
        // D2
        {
            GuidedTest.Run r = run("D2", S + 2400, "START", String.valueOf(S));
            List<TestScore.Ev> ev = new ArrayList<>(); int[] st = new int[2400]; java.util.Arrays.fill(st, 1);
            for (int i = 1; i <= 15; i++) {
                int off = 60 + 150 * (i - 1), on = off + 60; mark(r, "OFF_" + i, S + off); mark(r, "ON_" + i, S + on);
                ev.add(new TestScore.Ev(10, S + off + 3, new byte[0])); ev.add(new TestScore.Ev(9, S + on + 2, new byte[0]));
                ev.add(new TestScore.Ev(120, S + off + 3, new byte[] { 0, 1, 3, 17 })); ev.add(new TestScore.Ev(120, S + on + 2, new byte[] { 0, 3, 1, 20 }));
                for (int s = off + 3; s < on + 2; s++) st[s] = 3;
            }
            mark(r, "END", S + 2310);
            List<byte[]> f = new ArrayList<>(); for (int s = 0; s < 2400; s++) f.add(GuidedSynth.r18(s, S + s, st[s], 0));
            TestScore.Score s = TestScore.score(GuidedTests.D2, r, f, ev, 2);
            T.ok("D2: off cues", has(s, "OFF cues 15: wrist-off event in 15 (median 3.0 s after the cue), state UP within 60 s in 15"));
            T.ok("D2: on cues", has(s, "ON cues 15: wrist-on event in 15 (median 2.0 s after the cue), 3->1 within 90 s in 15"));
            T.ok("D2: event 120 codes", has(s, "event 120 rows 30, debug codes [17, 20]"));
            T.eq("D2 card", "D2 Wrist cycles \u00b7 OBSERVED: 15 / 15 off and 15 / 15 on events logged", s.card);
        }
        // A6C: the early capture skips window 2
        {
            double w1 = S + 2073, w2 = w1 + 1200;
            GuidedTest.Run r = run("A6C", w2 + 700, "LIE", String.valueOf(S), "SLEEP_ENTRY", String.valueOf(S + 900), "WINDOW_T", String.valueOf(w1), "EARLY_CAPTURE", String.valueOf(w2 - 30));
            for (int withW2 = 0; withW2 < 2; withW2++) {
                List<byte[]> f = new ArrayList<>();
                for (int s = 0; s < 4000; s++) { long ts = S + s; boolean in1 = ts >= w1 && ts < w1 + 30, in2 = withW2 == 1 && ts >= w2 && ts < w2 + 30; f.add(GuidedSynth.r18(s, ts, s < 900 ? 1 : 2, in1 || in2 ? 95 : 0)); }
                TestScore.Score s = TestScore.score(GuidedTests.A6C, r, f, new ArrayList<TestScore.Ev>(), 2);
                if (withW2 == 0) T.ok("A6C: window 2 skipped", has(s, "window 2 (capture started 30.0 s before it): SKIPPED (no byte-82 window), as the slot rule says"));
                else T.ok("A6C: window 2 present, against the rule", has(s, "PRESENT, against the slot rule (30 s)"));
                T.ok("A6C: no capture of the test at window 1 (no CAPTURE_ mark): 'did not run', no hold counted (FIX146)", has(s, "catch 1 did not run (the test's own capture at window 1 was refused or skipped)") && has(s, "no red / infrared seconds for the phone estimate"));
            }
        }
        // A5
        {
            double w = S + 3000;
            GuidedTest.Run r = run("A5", w + 1560, "WINDOW_T", String.valueOf(w), "SLOT_CAPTURE", String.valueOf(w - 300));
            for (int present = 0; present < 2; present++) {
                List<byte[]> f = new ArrayList<>();
                for (int s = 2900; s < 5500; s++) { long ts = S + s; boolean win = (ts >= w + 2400 && ts < w + 2430) || (present == 1 && ts >= w && ts < w + 30); f.add(GuidedSynth.r18(s, ts, 2, win ? 96 : 0)); }
                TestScore.Score s = TestScore.score(GuidedTests.A5, r, f, new ArrayList<TestScore.Ev>(), 2);
                if (present == 0) {
                    T.ok("A5: T skipped, T + 1,200 skipped, T + 2,400 back", has(s, "capture started 300.0 s before T; window at T: SKIPPED") && has(s, "window at T + 1,200 (still under the capture): SKIPPED") && has(s, "window at T + 2,400 (after the capture): present (30 s)"));
                    T.eq("A5 card", "A5 Slot rule (night) \u00b7 OBSERVED: window at T skipped, as the slot rule says", s.card);
                } else T.ok("A5: a window at T is reported against the rule", s.card.endsWith("window at T PRESENT, against the slot rule"));
            }
            TestScore.Score n = TestScore.score(GuidedTests.A5, run("A5", w), new ArrayList<byte[]>(), new ArrayList<TestScore.Ev>(), 2);
            T.ok("A5 with no window planned: not enough data", !n.enough && n.card.contains("no window planned"));
        }
        // file text
        {
            TestScore.Score s = TestScore.score(GuidedTests.G1, run("G1", S + 10), new ArrayList<byte[]>(), new ArrayList<TestScore.Ev>(), 1);
            String ft = TestScore.fileText(s);
            T.ok("file text: test, verdict, expected, what happened, card", ft.startsWith("test G1 (G1 Charge) pass 1\nverdict NOT_ENOUGH_DATA\nEXPECTED (design, earlier checks):\n") && ft.contains("WHAT HAPPENED:\n  OBSERVED: data in the span: 0 R18 s") && ft.contains("  not enough data: no 'Plugged in' tap") && ft.endsWith("card: " + s.card + "\n"));
            T.ok("a null run: not enough data", !TestScore.score(GuidedTests.G2, null, null, null, 2).enough);
        }
        System.exit(T.done());
    }
}
