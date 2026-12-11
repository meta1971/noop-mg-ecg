package com.noop.mgecg;

// FILE VERSION 0.130.0 (11 Dec 2026): two checks for the v1 Recovery page 'Missing for this night' SpO2 test (validWindows == 0).
// FILE VERSION 0.129.1 (10 Dec 2026): (SPO2MARK) SpO2 window seconds by the LED-step rule: the markers seen before and after 6 Dec all count; the idle value never does.

import java.util.ArrayList;
import java.util.List;

/** R18Codec.spo2Window: both SpO2 LED current steps active (low nibble of bytes 78 and 80 in 1-11); Spo2 finds windows on every marker; stored nights rebuild once. Pure, synthetic. */
public final class Spo2MarkTest {
    private Spo2MarkTest() {}

    /** A per-second record (layout 18): stamp, bytes 78-80, byte 82, pulse byte 108, still wrist (@41 = 0). */
    static byte[] rec(long ts, int b78, int b79, int b80, int b82) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        f[15] = (byte) ts; f[16] = (byte) (ts >> 8); f[17] = (byte) (ts >> 16); f[18] = (byte) (ts >> 24);
        f[78] = (byte) b78; f[79] = (byte) b79; f[80] = (byte) b80; f[82] = (byte) b82; f[108] = 50;
        return f;
    }

    static boolean w(int a, int b, int c) { return R18Codec.spo2Window(rec(1796500000L, a, b, c, 0)); }

    public static void main(String[] x) throws Exception {
        T.suite("Spo2MarkTest");
        // markers seen in the windows (A105.5 / R18Codec notes; 0627 export of 10 Dec: 11,114,7 to 4 Dec, then 11,178,7 / 7,178,7 / 7,178,23)
        T.ok("11,114,7 (to 4 Dec) is a window second", w(11, 114, 7));
        T.ok("11,178,7 (from 6 Dec) is a window second", w(11, 178, 7));
        T.ok("7,178,7 (from 6 Dec) is a window second", w(7, 178, 7));
        T.ok("7,178,23 (saturation flag set) is a window second", w(7, 178, 23));
        T.ok("11,98,6 (older note) is a window second", w(11, 98, 6));
        // never a window
        T.ok("12,2,12 (idle, every second outside the windows) is not", !w(12, 2, 12));
        T.ok("an all-zero record is not", !w(0, 0, 0));
        T.ok("red idle alone is not (12,114,7)", !w(12, 114, 7));
        T.ok("infrared idle alone is not (11,114,12)", !w(11, 114, 12));
        T.ok("step 13-15 is not (13,2,13)", !w(13, 2, 13) && !w(15, 2, 15));
        T.ok("only the low nibble of byte 78 counts (0x1B,178,7 is a window)", w(0x1B, 178, 7));
        T.ok("only the low nibble of byte 78 counts (0x1C,2,12 is not)", !w(0x1C, 2, 12));
        // a night with one window on each marker: Spo2 finds all three (0.129.0 found one)
        List<byte[]> recs = new ArrayList<byte[]>();
        long t0 = 1796500000L;
        int[][] marks = { {11, 114, 7}, {11, 178, 7}, {7, 178, 7} };
        for (int k = 0; k < 3; k++) {
            long ws = t0 + 1200L * k;
            for (long t = ws - 20; t < ws; t++) recs.add(rec(t, 12, 2, 12, 0));
            for (int s = 0; s < 30; s++) recs.add(rec(ws + s, marks[k][0], marks[k][1], marks[k][2], 95));
            for (long t = ws + 30; t < ws + 50; t++) recs.add(rec(t, 12, 2, 12, 0));
        }
        List<Spo2.Window> ws = Spo2.windows(recs);
        T.eq("three windows, one per marker", 3, ws.size());
        boolean allValid = ws.size() == 3;
        for (Spo2.Window v : ws) allValid &= v.seconds == 30 && v.valid == 26 && v.median == 95;
        T.ok("each window: 30 s, 26 counted (first 4 skipped), median 95", allValid);
        Spo2.Summary s = Spo2.summarize(ws);
        T.eq("night: three valid windows", 3, s.validWindows);
        T.eq("night median 95", 95, s.median);
        // source guards: no exact-marker test left in the code that finds windows; the stored nights rebuild once
        String codec = T.text("app/src/main/java/com/noop/mgecg/R18Codec.java");
        T.ok("R18Codec.spo2Window no longer tests 'u8(f, 79) == 114'", !codec.contains("u8(f, 79) == 114"));
        T.ok("DayLog.NIGHT_RULE is 12 or more (stored nights rebuilt with the new rule)", DayLog.NIGHT_RULE >= 12);
        String spo2 = T.text("app/src/main/java/com/noop/mgecg/Spo2.java"), night = T.text("app/src/main/java/com/noop/mgecg/SleepNight.java");
        T.ok("Spo2 and SleepNight find windows through R18Codec.spo2Window", spo2.contains("R18Codec.spo2Window(f)") && night.contains("R18Codec.spo2Window(f)"));
        // 0.129.1 audit fixes (display / text only)
        String hv = T.text("app/src/main/java/com/noop/mgecg/HealthViews.java");
        String ae = T.text("app/src/main/java/com/noop/mgecg/AlertEngine.java"), dl = T.text("app/src/main/java/com/noop/mgecg/DayLog.java");
        T.ok("Rest SpO2 chart scale follows a window below 90 (no clamp to 90)", hv.contains("lo = Math.min(lo, Math.max((float) Spo2.LO, x.median - 1f))"));
        T.ok("Heart Watch SpO2 change is printed in points", ae.contains("\"%+.0f points\", now - usual") && !ae.contains("default: return String.format(Locale.UK, \"%+.0f %%\", now - usual)"));
        T.ok("24-h summary counts windows with Spo2.windows and no longer says 'sleep-only'", dl.contains("SpO2 measurement windows (strap sleep state)") && !dl.contains("sleep-only byte-82 measurement windows"));
        // 0.130.0: 'Missing for this night' (v1 Recovery page) must test validWindows, Spo2.summarize never returns null
        Spo2.Summary none = Spo2.summarize(new java.util.ArrayList<Spo2.Window>());
        T.ok("Spo2.summarize of no windows is a Summary with validWindows 0, never null", none != null && none.validWindows == 0);
        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java");
        T.ok("'Missing for this night' lists SpO2 when validWindows == 0 (the null test alone never fired)",
            ha.contains("if (day.spo2 == null || day.spo2.validWindows == 0) miss.append(\"SpO2; \");") && !ha.contains("if (day.spo2 == null) miss.append(\"SpO2; \");"));
        System.exit(T.done());
    }
}
