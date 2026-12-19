package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (SPO2NIGHT) NEW: Spo2Night (item A8) on synthetic nights: window levels (70-100 at seconds 4+, 8 needed), codes 1 / 2 / 3 as whole values,
//   0x10 at seconds 0 and 1, 0x20 / 0x80, night median and p10-p90, the plain words (no single window as a fact), fromR18.

import java.util.ArrayList;
import java.util.List;

public final class Spo2NightTest {
    private Spo2NightTest() {}

    static final class Night { final List<Long> ts = new ArrayList<>(); final List<Integer> b = new ArrayList<>(), st = new ArrayList<>(); }
    /** One 30-s window at t0: seconds 0-3 = head, then the level, with overrides {second, value}. */
    static void window(Night n, long t0, int level, int[] head, int[][] set, int state) {
        for (int s = 0; s < 30; s++) {
            int v = s < 4 ? head[s] : level;
            for (int[] o : set) if (o[0] == s) v = o[1];
            n.ts.add(t0 + s); n.b.add(v); n.st.add(state);
        }
        for (int s = 30; s < 60; s++) { n.ts.add(t0 + s); n.b.add(0); n.st.add(state); }
    }
    static Spo2Night.Night run(Night n) {
        long[] ts = new long[n.ts.size()]; int[] b = new int[ts.length], st = new int[ts.length];
        for (int i = 0; i < ts.length; i++) { ts[i] = n.ts.get(i); b[i] = n.b.get(i); st[i] = n.st.get(i); }
        return Spo2Night.lines(ts, b, st);
    }

    public static void main(String[] a) {
        T.suite("Spo2NightTest");
        // 1 what byte 82 holds
        T.eq("0 = no window", 0, Spo2Night.kind(0));
        T.eq("70 and 100 are values", "1 1", Spo2Night.kind(70) + " " + Spo2Night.kind(100));
        T.eq("1, 2, 3 are codes", "2 2 2", Spo2Night.kind(1) + " " + Spo2Night.kind(2) + " " + Spo2Night.kind(3));
        T.eq("56 (0x38) and 52 (0x34) are flag words, not %", "3 3", Spo2Night.kind(56) + " " + Spo2Night.kind(52));
        T.eq("0x10 / 0x20 / 0x80 / 0x84 flag words", "3 3 3 3", Spo2Night.kind(0x10) + " " + Spo2Night.kind(0x20) + " " + Spo2Night.kind(0x80) + " " + Spo2Night.kind(0x84));
        T.eq("69 and 101 are neither (not a 0xBC subset)", "-1 -1", Spo2Night.kind(69) + " " + Spo2Night.kind(101));

        // 2 a night of 7 windows
        Night n = new Night(); long t = 1_796_000_000L; int[] still = { 32, 32, 97, 96 };
        window(n, t, 95, new int[] { 0x10, 0x10, 96, 95 }, new int[0][], 2);                                        // first after a wear break
        window(n, t + 1200, 96, still, new int[0][], 2);
        window(n, t + 2400, 94, still, new int[][] { { 10, 0x20 }, { 11, 0x80 } }, 2);                              // movement marked
        window(n, t + 3600, 95, still, new int[][] { { 20, 3 }, { 21, 3 } }, 2);                                     // code 3 seconds
        window(n, t + 4800, 97, still, new int[][] { { 5, 1 } }, 2);                                                 // code 1
        window(n, t + 6000, 95, still, new int[0][], 3);                                                             // in UP (a window running at SLEEP exit)
        // a window with only 7 % seconds after second 4: no level
        int[][] few = new int[19][]; for (int i = 0; i < 19; i++) few[i] = new int[] { 11 + i, 0x80 };
        window(n, t + 7200, 92, still, few, 2);
        Spo2Night.Night r = run(n);
        T.eq("7 windows", 7, r.windows.size());
        T.eq("6 counted (the last has 7 values after second 4)", 6, r.counted);
        T.ok("the short window has no level", !r.windows.get(6).hasLevel() && r.windows.get(6).counted == 7);
        T.near("window levels: median of 70-100 at seconds 4+", 95.0, r.windows.get(0).level, 1e-9);
        T.near("night median of 95, 96, 94, 95, 97, 95", 95.0, r.median, 1e-9);
        T.near("p10 = 94.5 (linear)", 94.5, r.p10, 1e-9);
        T.near("p90 = 96.5 (linear)", 96.5, r.p90, 1e-9);
        T.eq("0x10 at seconds 0 and 1 = after a break: 1 window", 1, r.afterBreak);
        T.ok("only the first window is marked after a break", r.windows.get(0).afterBreak && !r.windows.get(1).afterBreak);
        T.eq("movement windows: the 0x20 / 0x80 one and the short one (the 0x20 heads at seconds 0-1 do not count)", 2, r.moveWindows);
        T.eq("code 3 seconds counted as whole values", 2, r.windows.get(3).code3);
        T.eq("windows with codes 2 / 3", 1, r.code23Windows);
        T.eq("windows with code 1", 1, r.code1Windows);
        T.eq("windows begun asleep (state 2)", 6, r.asleepWindows);
        T.eq("flag words counted per window (0x20, 0x80 and the head 32s)", 4, r.windows.get(2).flagSeconds);
        String tx = r.text;
        T.ok("text: night level and spread: " + tx, tx.startsWith("SpO2 windows (strap): 6 of 7 gave a steady reading. Night level 95 % (most windows 95-97 %)."));
        T.ok("text: read the night, not single windows", tx.contains("read the night level, not single windows"));
        T.ok("text: the break, movement, codes and the honest code-1 words", tx.contains("1 window started right after the strap was off") && tx.contains("Movement marked in 2 windows") && tx.contains("codes 2 / 3") && tx.contains("code 1") && tx.contains("the cause is not known") && !tx.contains("blood flow") && !tx.contains("common cause"));      // FIX146 (review NIT 2): no unmeasured cause
        T.ok("text: no single window's time or value as a fact", !tx.contains("window at") && !tx.contains("92 %") && !tx.contains("94 %"));
        T.ok("text: strap estimate, not checked", tx.endsWith("Strap estimate, not checked against an oximeter."));
        T.eq("key line", "SPO2_NIGHT windows=7 counted=6 median=95 p10=95 p90=97 after_break=1 move=2 code1=1 code23=1 asleep=6", Spo2Night.keyLine(r));
        // 0x10 later in a window is not a break
        { Night m = new Night(); window(m, t, 95, still, new int[][] { { 5, 0x10 } }, 2); T.eq("0x10 at second 5 only: not after a break", 0, run(m).afterBreak); }
        // 3 too few windows
        { Night m = new Night(); window(m, t, 95, still, new int[0][], 2); window(m, t + 1200, 96, still, new int[0][], 2);
          Spo2Night.Night q = run(m);
          T.ok("2 windows: no night level: " + q.text, q.text.contains("2 of 2 gave a steady reading - not enough for a night level (3 needed)") && Double.isNaN(q.median) == false && !q.text.contains("Night level")); }
        T.eq("no windows", "SpO2 windows (strap): none this night.", Spo2Night.lines(new long[0], new int[0], null).text);
        // 4 a gap of more than 3 s splits a window
        { long[] ts = { 10, 11, 12, 16, 17 }; int[] b = { 95, 95, 95, 95, 95 }; T.eq("gap of 4 s: 2 windows", 2, Spo2Night.lines(ts, b, null).windows.size()); }
        // 5 from R18 records (duplicates by second dropped, state kept)
        {
            List<byte[]> recs = new ArrayList<>(); long idx = 100;
            for (int s = 0; s < 40; s++) { int v = s < 30 ? (s < 4 ? 32 : 96) : 0; recs.add(GuidedSynth.r18(idx++, t + s, 2, v)); }
            recs.add(GuidedSynth.r18(idx++, t + 5, 2, 96)); recs.add(new byte[10]);
            Spo2Night.Night q = Spo2Night.fromR18(recs);
            T.eq("fromR18: one window, level 96, begun asleep", "1 96 2", q.windows.size() + " " + (int) q.windows.get(0).level + " " + q.windows.get(0).stateAtStart);
            T.eq("fromR18: 30 window seconds (duplicate second dropped)", 30, q.windows.get(0).seconds);
        }
        System.exit(T.done());
    }
}
