package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) renewed on purpose: 5 (byte 108 = 0x80 in every 6th second, not every 3rd: R5 now drops a window whose lock is lost in more than 20 % of its seconds; new 5b checks that drop), 13 and 15 (the sub-line says ', N still min' after the stretches; under 5 valued still minutes 'too few still minutes (N; needs 5)' instead of today's number; the detail's today's value says what it is based on).
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141. Pins renewed on purpose: 9 and 10 (N2: a still stretch is today's when it ENDS after London midnight, and today's
// value takes the readings of today's stretches: the 26-h still day's one stretch gives 1439 of today's readings, not 479; 23:00-01:00 is 1 of today's stretches with 119, not 0 with
// 59); 13's sub-lines (F2: 'Now 14 a minute (live, not checked)', 'Latest ... (still 2 min to 10:00, not checked)', 'today 15.0 (not checked) from ...'; last night unlabelled), the
// live reason (F1: 'needs 1 minute of steady beats; only meaningful while you keep still'), HOW's night line (N3) and its day / live lines (F1). NEW 15 (N2): 23:50-00:20 with now
// 00:30, a stretch whose last window alone crosses midnight, and one that ends at midnight; 16 (N5): 'yesterday' is the calendar day before on the 25-h and 23-h London days;
// 14: Today's row and the dialog pass DayBreath.LONDON.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) rewritten with DayBreath: the value = BreathEst.dayFusion on 120 s of gate-ok beats (valid only when specF2, AR pole and count are
// all present and within 2 a minute), still-awake rules R1-R4 evaluated per 2-minute window on a 60-s grid (edges at 108 still / 96 awake of 120 seconds, median dyn_g 0.015 g,
// 10 degrees), still stretches (runs of windows one minute apart), the wrist's 'agrees' flag on stretches of 5 minutes or more (unchanged guards: ratio > 20, heartbeat alias, a heart
// rate; within 1.5 a minute), today's value = the median of today's 2-minute values, the 60-s grid over the last 24 h, Europe/London days, order and repeats, a full still day's
// speed, the kept result, the words (the brief's day and live checks) and the hooks. Pure, synthetic.
// FILE VERSION 0.141.0 (15 Dec 2026): NEW (DAYLIVE). DayBreath: daytime breathing from the stored per-second records (5-minute optical windows; replaced by BREATHV2 above).

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

public final class DayBreathTest {
    private DayBreathTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final ZoneId LON = ZoneId.of("Europe/London");
    static final TimeZone TZ = TimeZone.getTimeZone("Europe/London");
    static long t(int y, int mo, int d, int h, int mi) { return ZonedDateTime.of(y, mo, d, h, mi, 0, 0, LON).toEpochSecond(); }

    // ------------------------------------------------------------------ synthetic records
    static void put32(byte[] f, int o, long v) { for (int k = 0; k < 4; k++) f[o + k] = (byte) (v >>> (8 * k)); }
    static void putF(byte[] f, int o, float v) { put32(f, o, Float.floatToIntBits(v) & 0xffffffffL); }

    /** An R18 record: still (byte 63 = 0), awake (state 0), dyn_g 0.005 g, gate-ok (byte 33 = 0, byte 108 = 20), gravity (0, 0, -1) g, heart rate 65, the given intervals (ms, at most 4). */
    static byte[] rec(long ts, int[] rr) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        put32(f, 15, ts);
        f[22] = 65;
        int c = rr == null ? 0 : Math.min(rr.length, 4);
        f[23] = (byte) c;
        for (int k = 0; k < c; k++) { f[24 + 2 * k] = (byte) rr[k]; f[25 + 2 * k] = (byte) (rr[k] >> 8); }
        f[33] = 0; f[108] = 20;
        putF(f, 41, 0.005f); putF(f, 45, 0f); putF(f, 49, 0f); putF(f, 53, -1f);
        f[63] = 0; f[81] = 0;
        f[73] = (byte) (-5000 & 255); f[74] = (byte) ((-5000 >> 8) & 255); f[78] = 12; f[80] = 12;
        return f;
    }
    static long tsOf(byte[] f) { return R18Codec.ts(f); }

    /** Beats from 'from' to 'to' (s): interval = mean + amp sin(2 pi hz t) ms, each beat in the record second it ends in (slot order, at most 4 a second). */
    static int[][] beats(long from, long to, double mean, double amp, double hz) {
        int n = (int) (to - from);
        List<List<Integer>> per = new ArrayList<>();
        for (int i = 0; i < n; i++) per.add(new ArrayList<Integer>());
        double tb = from;
        while (true) {
            double rr = mean + amp * Math.sin(2 * Math.PI * hz * tb);
            tb += rr / 1000.0;
            int i = (int) Math.floor(tb - from);
            if (i >= n) break;
            if (per.get(i).size() < 4) per.get(i).add((int) Math.round(rr));
        }
        int[][] o = new int[n][];
        for (int i = 0; i < n; i++) { o[i] = new int[per.get(i).size()]; for (int k = 0; k < o[i].length; k++) o[i][k] = per.get(i).get(k); }
        return o;
    }

    /** Records every second of [from, to) with the 15-a-minute beats (923 ms +- 40 ms at 0.25 Hz). */
    static List<byte[]> still15(long from, long to) {
        int[][] b = beats(from, to, 923, 40, 0.25);
        List<byte[]> r = new ArrayList<>();
        for (long s = from; s < to; s++) r.add(rec(s, b[(int) (s - from)]));
        return r;
    }

    /** Wrist gravity x = amp sin(2 pi hz (t + 0.5)) g on every record (y 0, z -1). */
    static void gravity(List<byte[]> r, double amp, double hz) {
        for (byte[] f : r) putF(f, 45, (float) (amp * Math.sin(2 * Math.PI * hz * (tsOf(f) + 0.5))));
    }

    /** Records of [from, to) with beats at bpm a minute (amp 40 ms) when bpm > 0, none otherwise; wrist gravity at gpm a minute (amp g) when gpm > 0. */
    static List<byte[]> seg(long from, long to, double bpm, double gpm, double amp) {
        int[][] b = bpm > 0 ? beats(from, to, 923, 40, bpm / 60.0) : null;
        List<byte[]> r = new ArrayList<>();
        for (long s = from; s < to; s++) r.add(rec(s, b == null ? null : b[(int) (s - from)]));
        if (gpm > 0) gravity(r, amp, gpm / 60.0);
        return r;
    }
    /** Records of [from, to): walking (byte 63 = 1), no beats. */
    static List<byte[]> moving(long from, long to) { List<byte[]> r = new ArrayList<>(); for (long s = from; s < to; s++) { byte[] f = rec(s, null); f[63] = 1; r.add(f); } return r; }
    static void hr(List<byte[]> r, int h) { for (byte[] f : r) f[22] = (byte) h; }
    static int valued(DayBreath.Result d) { int k = 0; for (DayBreath.Win w : d.windows) if (w.hasValue()) k++; return k; }
    /** Every window has a value within tol of want. */
    static boolean allNear(DayBreath.Result d, double want, double tol) { for (DayBreath.Win w : d.windows) if (!w.hasValue() || Math.abs(w.value - want) > tol) return false; return !d.windows.isEmpty(); }
    static int kind(DayBreath.Result d) { return d.stretches.size() == 1 ? d.stretches.get(0).kind : -1; }

    static DayBreath.Result run(List<byte[]> r, long nowSec) { long end = 0; for (byte[] f : r) end = Math.max(end, tsOf(f)); return DayBreath.compute(r, end, nowSec, TZ); }

    public static void main(String[] a) throws Exception {
        T.suite("DayBreathTest");
        final long T0 = t(2026, 12, 15, 8, 0), NOW = t(2026, 12, 15, 10, 0);
        final int O = DayBreath.K_OPTICAL, AG = DayBreath.K_AGREE, NO = DayBreath.K_NONE;
        T.ok("0: the constants: 120-s windows on a 60-s grid, the wrist's 300-s windows", DayBreath.WIN == 120 && DayBreath.WIN == BreathEst.DAY_W && DayBreath.STEP_S == 60 && DayBreath.WRIST_WIN == 300);

        // 1. still and awake, beats at 15 a minute, flat wrist: a window every minute, one stretch, 15
        List<byte[]> r1 = still15(T0, T0 + 7200);
        DayBreath.Result d1 = run(r1, NOW);
        T.eq("1: 119 still 2-minute windows in 2 h (a window every minute)", 119, d1.windows.size());
        T.ok("1: every window valued, within 0.3 of 15", allNear(d1, 15.0, 0.3));
        boolean grid = true, fus = true;
        for (DayBreath.Win w : d1.windows) { grid &= w.start % 60 == 0; fus &= w.fusion != null && w.fusion.valid && w.value == w.fusion.perMin && w.fusion.spread <= BreathEst.FUSION_SPREAD; }
        T.ok("1: windows on the minute grid", grid);
        T.ok("1: the value is the valid fusion's median", fus);
        T.eq("1: one still stretch of 120 minutes", "1 / 120", d1.stretches.size() + " / " + d1.stretches.get(0).minutes());
        DayBreath.Stretch s1 = d1.stretches.get(0);
        T.ok("1: the stretch: 119 values, its middle 15, 24 flat wrist windows (not clear), no flag", s1.valued == 119 && Math.abs(s1.value - 15) < 0.3 && s1.wrist.size() == 24 && s1.wristCounted == 0 && !s1.agree && s1.kind == O);
        T.eq("1: the latest window starts 09:58", T0 + 7200 - 120, d1.latest.start);
        T.ok("1: today's value: 119 windows, 15, no stretch agreeing (flat wrist)", d1.todayCount == 119 && d1.todayAgree == 0 && Math.abs(d1.todayMedian - 15) < 0.3);
        T.eq("1: today's still stretches", 1, d1.stillToday());
        T.near("1: mean heart rate of a window (byte 22)", 65.0, d1.windows.get(0).meanHr, 1e-9);

        // 1b. the window's value = BreathEst.dayFusion on the gate-ok beats (time = second + slot x 0.01), the same numbers
        List<double[]> bl = new ArrayList<>();
        for (byte[] f : r1) { int c = Math.min(R18Codec.u8(f, 23), 4); for (int w = 0; w < c; w++) { double v = R18Codec.rr(f, w); if (v > 300 && v < 2000) bl.add(new double[] {tsOf(f) + w * 0.01, v}); } }
        double[] bt = new double[bl.size()], bv = new double[bl.size()]; for (int i = 0; i < bt.length; i++) { bt[i] = bl.get(i)[0]; bv[i] = bl.get(i)[1]; }
        DayBreath.Win w9 = null; for (DayBreath.Win w : d1.windows) if (w.start == T0 + 3600) w9 = w;
        BreathEst.Fusion f9 = BreathEst.dayFusion(bt, bv, bt.length, T0 + 3600 + 120);
        T.ok("1b: the 09:00 window = BreathEst.dayFusion(beats, end 09:02) bit for bit", w9 != null && f9 != null && f9.valid && Double.doubleToLongBits(w9.value) == Double.doubleToLongBits(f9.perMin));
        T.ok("1b: its three estimates near 15 (specF2 / AR pole / count)", f9 != null && Math.abs(f9.spec.perMin - 15) < 0.5 && Math.abs(f9.ar.perMin - 15) < 0.5 && Math.abs(f9.count.perMin - 15) < 0.5);

        // 2. R1 moving: byte 63 != 0 -> no window; the 90 % edge over the window's 120 seconds (108)
        List<byte[]> r2 = still15(T0, T0 + 1800); for (byte[] f : r2) f[63] = 1;
        T.eq("2: walking all the time: no still window", 0, run(r2, NOW).windows.size());
        List<byte[]> r2a = still15(T0, T0 + 120); for (int i = 0; i < 12; i++) r2a.get(i * 10)[63] = 2;
        List<byte[]> r2b = still15(T0, T0 + 120); for (int i = 0; i < 13; i++) r2b.get(i * 9)[63] = 1;
        T.ok("2: 108 still seconds of 120 qualify, 107 do not", run(r2a, NOW).windows.size() == 1 && run(r2b, NOW).windows.isEmpty());
        List<byte[]> r2c = new ArrayList<>(); r2c.addAll(moving(T0, T0 + 120)); r2c.addAll(still15(T0 + 120, T0 + 180)); r2c.addAll(moving(T0 + 180, T0 + 300));
        T.ok("2: one still minute between moving ones: no window (two still minutes needed)", run(r2c, NOW).windows.isEmpty());

        // 3. R2 dyn_g: high -> no window; the median edge
        List<byte[]> r3 = still15(T0, T0 + 1800); for (byte[] f : r3) putF(f, 41, 0.05f);
        T.eq("3: dyn_g 0.05 g (working hands): no still window", 0, run(r3, NOW).windows.size());
        List<byte[]> r3a = still15(T0, T0 + 120), r3b = still15(T0, T0 + 120);
        for (int i = 0; i < 120; i++) { putF(r3a.get(i), 41, i < 61 ? 0.014f : 0.05f); putF(r3b.get(i), 41, i < 61 ? 0.016f : 0.005f); }
        T.ok("3: median dyn_g 0.014 qualifies, 0.016 does not", run(r3a, NOW).windows.size() == 1 && run(r3b, NOW).windows.isEmpty());

        // 4. R3 sleep state: asleep -> no window; settling counts as awake; the 80 % edge (96 of 120); missing seconds count against
        List<byte[]> r4 = still15(T0, T0 + 1800); for (byte[] f : r4) f[81] = (byte) (2 << 4);
        T.eq("4: asleep: no still-awake window", 0, run(r4, NOW).windows.size());
        List<byte[]> r4b = still15(T0, T0 + 1800); for (byte[] f : r4b) f[81] = (byte) (1 << 4);
        T.eq("4: settling (state 1) counts as awake", 29, run(r4b, NOW).windows.size());
        List<byte[]> r4c = still15(T0, T0 + 120), r4d = still15(T0, T0 + 120);
        for (int i = 0; i < 24; i++) r4c.get(i)[81] = (byte) (2 << 4);
        for (int i = 0; i < 25; i++) r4d.get(i)[81] = (byte) (3 << 4);
        T.ok("4c: 96 awake seconds qualify, 95 do not", run(r4c, NOW).windows.size() == 1 && run(r4d, NOW).windows.isEmpty());
        List<byte[]> r4e = still15(T0, T0 + 120), k4e = new ArrayList<>(), k4f = new ArrayList<>();
        for (int i = 0; i < 120; i++) { if (i % 10 != 3) k4e.add(r4e.get(i)); if (i % 9 != 3) k4f.add(r4e.get(i)); }
        T.ok("4d: missing seconds count against: 108 records qualify (" + k4e.size() + "), 107 do not (" + k4f.size() + ")", k4e.size() == 108 && k4f.size() == 107 && run(k4e, NOW).windows.size() == 1 && run(k4f, NOW).windows.isEmpty());

        // 4e. R4 wrist angle: the gravity direction turns 11 degrees half-way (rejected) or 9 degrees (kept); the last 10 s at 10.5 degrees
        List<byte[]> r4g = still15(T0, T0 + 120), r4h = still15(T0, T0 + 120), r4i = still15(T0, T0 + 120);
        for (int i = 60; i < 120; i++) { double th = Math.toRadians(11); putF(r4g.get(i), 45, (float) Math.sin(th)); putF(r4g.get(i), 53, (float) -Math.cos(th)); }
        for (int i = 60; i < 120; i++) { double th = Math.toRadians(9); putF(r4h.get(i), 45, (float) Math.sin(th)); putF(r4h.get(i), 53, (float) -Math.cos(th)); }
        for (int i = 0; i < 120; i++) { double th = Math.toRadians(i < 10 ? 0 : i < 110 ? 5 : 10.5); putF(r4i.get(i), 49, (float) Math.sin(th)); putF(r4i.get(i), 53, (float) -Math.cos(th)); }
        DayBreath.Result d4g = run(r4g, NOW);
        T.ok("4e: wrist turned 11 degrees: rejected (counted); 9 degrees: kept", d4g.windows.isEmpty() && d4g.angleRejected == 1 && run(r4h, NOW).windows.size() == 1);
        T.ok("4f: the last 10 s at 10.5 degrees from the first 10 s: rejected", run(r4i, NOW).windows.isEmpty());
        T.near("4g: angle helper: 90 degrees", 90.0, DayBreath.angleDeg(1, 0, 0, 0, 1, 0), 1e-9);
        T.near("4g: angle helper: zero vector = 0", 0.0, DayBreath.angleDeg(0, 0, 0, 0, 1, 0), 1e-9);

        // 5. gate-fail seconds are left out: their intervals carry a stronger 9-a-minute rhythm that would win if they were used
        int[][] b15 = beats(T0, T0 + 1800, 923, 40, 0.25), b9 = beats(T0, T0 + 1800, 923, 120, 0.15);
        // was: List<byte[]> r5 = new ArrayList<>(), r5x = new ArrayList<>(), r5c = new ArrayList<>();      // 0.145.0 STILLDAY (was)
        List<byte[]> r5 = new ArrayList<>(), r5x = new ArrayList<>(), r5c = new ArrayList<>(), r5y = new ArrayList<>();      // 0.145.0 STILLDAY
        for (long s = T0; s < T0 + 1800; s++) {
            int i = (int) (s - T0); boolean fail = i % 3 == 0;
            byte[] f = rec(s, fail ? b9[i] : b15[i]); if (fail) f[33] = (byte) 0x30; r5.add(f);
            // was: byte[] g = rec(s, fail ? b9[i] : b15[i]); if (fail) g[108] = (byte) 0x80; r5x.add(g);      // 0.145.0 STILLDAY (was)
            boolean fail6 = i % 6 == 0; byte[] g = rec(s, fail6 ? b9[i] : b15[i]); if (fail6) g[108] = (byte) 0x80; r5x.add(g);      // 0.145.0 STILLDAY: renewed on purpose: lock lost in 1 of 6 seconds (17 %, R5 keeps the window); every 3rd second (33 %) goes to r5y
            byte[] g3 = rec(s, fail ? b9[i] : b15[i]); if (fail) { g3[108] = (byte) 0x80; g3[109] = (byte) 0x80; } r5y.add(g3);      // 0.145.0 STILLDAY
            r5c.add(rec(s, b9[i]));
        }
        DayBreath.Result d5 = run(r5, NOW), d5x = run(r5x, NOW), d5c = run(r5c, NOW);
        T.ok("5: byte 33 high nibble set: those seconds left out (15, not 9; " + valued(d5) + " of " + d5.windows.size() + " valued)", valued(d5) > 20 && allValuedNear(d5, 15, 0.5));
        T.ok("5: byte 108 = 0x80: those seconds left out (15, not 9)", valued(d5x) > 20 && allValuedNear(d5x, 15, 0.5));
        DayBreath.Result d5y = run(r5y, NOW); T.ok("5b: R5: pulse lock lost in 1 of 3 seconds: no still window (" + d5y.windows.size() + ", dropped " + d5y.lockRejected + ")", d5y.windows.isEmpty() && d5y.lockRejected > 20);      // 0.145.0 STILLDAY
        T.eq("5b: R5 needs 96 of 120 seconds locked", 96, StillGate.need(StillGate.LOCK_SHARE, DayBreath.WIN));      // 0.145.0 STILLDAY
        T.ok("5: control: the same 9-a-minute beats gate-ok give 9", allNear(d5c, 9, 0.5));
        List<byte[]> r5b = still15(T0, T0 + 1800); for (byte[] f : r5b) f[33] = (byte) 0x10;
        DayBreath.Result d5b = run(r5b, NOW);
        T.ok("5b: no gate-ok beats: 29 still windows, none with a value, no fusion", d5b.windows.size() == 29 && valued(d5b) == 0 && d5b.windows.get(0).fusion == null && d5b.latest == null && Double.isNaN(d5b.todayMedian) && d5b.todayCount == 0 && kind(d5b) == NO);
        List<byte[]> r5g = still15(T0, T0 + 600); for (int i = 200; i < 207; i++) { r5g.get(i)[23] = 0; }
        DayBreath.Result d5g = run(r5g, NOW); int gapNull = 0; for (DayBreath.Win w : d5g.windows) if (w.start + 120 > T0 + 200 && w.start < T0 + 207 + 6 && w.fusion == null) gapNull++;
        T.ok("5c: 7 s without a beat (window4's 6-s gap rule): the windows over it have no fusion (" + gapNull + ")", gapNull >= 2);

        // 6. BY DAY the value comes from the beats only; the wrist sets the AGREE flag of a still stretch of 5 minutes or more
        DayBreath.Result d6w = run(seg(T0, T0 + 1800, 0, 15, 0.004), NOW);
        T.ok("6: wrist alone at 15 (clear, ratio > 20): NO value by day", valued(d6w) == 0 && d6w.latest == null && d6w.todayCount == 0 && kind(d6w) == NO);
        DayBreath.Result d6a = run(seg(T0, T0 + 1800, 15, 15, 0.004), NOW);
        DayBreath.Stretch s6 = d6a.stretches.get(0);
        T.ok("6: beats and wrist at 15: one stretch, AGREE, the value from the beats", kind(d6a) == AG && s6.agree && allNear(d6a, 15, 0.5) && Math.abs(s6.value - 15) < 0.5);
        T.ok("6: its six 5-minute wrist windows clear, ratio over 20, all counted, their median near 15", s6.wrist.size() == 6 && s6.wristCounted == 6 && s6.wrist.get(0).ratio > DayBreath.WRIST_DAY_RATIO && Math.abs(s6.wristValue - 15) < 0.5);
        DayBreath.Result d6d = run(seg(T0, T0 + 1800, 15, 12, 0.004), NOW);
        T.ok("6: beats at 15, wrist at 12: the beats' 15 shown, no flag", kind(d6d) == O && allNear(d6d, 15, 0.5) && !d6d.stretches.get(0).agree && Math.abs(d6d.stretches.get(0).wristValue - 12) < 0.5);
        T.eq("6: beats 15, wrist 16.2 (within 1.5): AGREE", AG, kind(run(seg(T0, T0 + 1800, 15, 16.2, 0.004), NOW)));
        T.eq("6: beats 15, wrist 16.8 (more than 1.5 apart): beats only", O, kind(run(seg(T0, T0 + 1800, 15, 16.8, 0.004), NOW)));
        DayBreath.Result d6s = run(seg(T0, T0 + 240, 15, 15, 0.004), NOW);
        T.ok("6: a 4-minute stretch: no 5-minute wrist window, so no flag (beats only)", kind(d6s) == O && d6s.stretches.get(0).wrist.isEmpty() && d6s.stretches.get(0).minutes() == 4);
        T.ok("6: the words never give the wrist as the source", DayBreath.kindWords(s6).endsWith("a minute  beats, agrees with wrist movement") && DayBreath.kindWords(d6d.stretches.get(0)).endsWith("a minute  beats"));

        // 7. the wrist's guards (the flag only): peak ratio > 20; the heartbeat alias |HR - 60| +- 1.0; no heart rate
        List<byte[]> r7a = seg(T0, T0 + 1800, 15, 15, 0.004); hr(r7a, 75);         // alias 15
        DayBreath.Result d7a = run(r7a, NOW);
        T.ok("7: HR 75: the wrist peak at 15 is the heartbeat's alias: no flag, the beats' value stays", kind(d7a) == O && d7a.stretches.get(0).wristCounted == 0 && allNear(d7a, 15, 0.5));
        List<byte[]> r7b = seg(T0, T0 + 1800, 15, 15, 0.004); hr(r7b, 45);
        T.eq("7: HR 45: |45 - 60| = 15: no flag either", O, kind(run(r7b, NOW)));
        List<byte[]> r7c = seg(T0, T0 + 1800, 15, 15, 0.004); hr(r7c, 77);         // alias 17
        T.eq("7: HR 77 (alias 17): the wrist at 15 agrees", AG, kind(run(r7c, NOW)));
        List<byte[]> r7d = seg(T0, T0 + 1800, 15, 15, 0.004); hr(r7d, 0);
        DayBreath.Result d7d = run(r7d, NOW);
        T.ok("7: no heart rate at all: no flag", kind(d7d) == O && Double.isNaN(d7d.windows.get(0).meanHr));
        T.near("7: alias helper", 15.0, DayBreath.aliasOf(75), 1e-12);
        BreathEst.Est e7 = new BreathEst.Est(); e7.clear = true; e7.perMin = 15; e7.ratio = 20.0;
        T.ok("7: wristCounts: ratio 20.0 does not count, 20.01 does; alias at +-1.0 does not, 1.01 does; no heart rate does not", !DayBreath.wristCounts(e7, 70)
                && wc(15, 20.01, 70) && !wc(15, 25, 76) && !wc(15, 25, 74) && wc(15, 25, 76.01) && !wc(15, 25, Double.NaN) && !DayBreath.wristCounts(null, 70));
        boolean foundLow = false, lowOk = true;
        for (int k = 0; k < 40 && !foundLow; k++) {
            List<byte[]> rn = seg(T0, T0 + 300, 15, 15, 0.004); Random rnd = new Random(141 + k); double na = 0.002 + 0.0015 * k;
            for (byte[] f : rn) putF(f, 45, (float) (R18Codec.f32(f, 45) + na * rnd.nextGaussian()));
            DayBreath.Result dn = run(rn, NOW);
            if (dn.stretches.size() == 1 && dn.stretches.get(0).wrist.size() == 1 && dn.stretches.get(0).wrist.get(0).clear && dn.stretches.get(0).wrist.get(0).ratio <= DayBreath.WRIST_DAY_RATIO) {
                foundLow = true; DayBreath.Stretch st = dn.stretches.get(0);
                lowOk = st.wristCounted == 0 && !st.agree && st.kind == O;
                System.out.println("  wrist ratio " + String.format("%.1f", st.wrist.get(0).ratio) + " (noise " + String.format("%.4f", na) + " g): no flag");
            }
        }
        T.ok("7: a clear wrist window with peak ratio 4-20 found", foundLow);
        T.ok("7: it sets no flag (ratio > 20 needed); the beats' value stays", lowOk);

        // 8. today's value = the median of today's 2-minute values; stretches apart (moving between); wrist-only stretches give nothing
        List<byte[]> r8 = new ArrayList<>();
        r8.addAll(seg(T0, T0 + 600, 15, 15, 0.004));             // 10 min: 9 windows at 15, the stretch agrees
        r8.addAll(moving(T0 + 600, T0 + 780));
        r8.addAll(seg(T0 + 780, T0 + 1980, 12, 0, 0));           // 20 min: 19 windows at 12, beats only
        r8.addAll(moving(T0 + 1980, T0 + 2160));
        r8.addAll(seg(T0 + 2160, T0 + 2760, 0, 18, 0.004));      // 10 min wrist only: no value
        DayBreath.Result d8 = run(r8, NOW);
        T.eq("8: three stretches: agree, beats only, no clear rhythm", AG + "," + O + "," + NO, d8.stretches.get(0).kind + "," + d8.stretches.get(1).kind + "," + d8.stretches.get(2).kind);
        T.ok("8: 8 + 18 windows with a value (" + valued(d8) + ")", valued(d8) == 26 && d8.todayCount == 26);
        DayBreath.Win wl = null, wf = null; for (DayBreath.Win w : d8.windows) { if (w.start == T0 + 480) wl = w; if (w.start == T0 + 780) wf = w; }
        T.ok("8: the window just before a beat gap and the first after it have no fusion: window4's 6-s rule (the whole day's beats are given, as the benchmark used the whole record)", wl != null && wl.fusion == null && wf != null && wf.fusion == null);
        T.ok("8: today's value = the median of the 26 window values (12), 1 stretch agreeing", Math.abs(d8.todayMedian - 12) < 0.5 && d8.todayAgree == 1);
        T.ok("8: each stretch shows the middle of its own values", Math.abs(d8.stretches.get(0).value - 15) < 0.5 && Math.abs(d8.stretches.get(1).value - 12) < 0.5 && Double.isNaN(d8.stretches.get(2).value));
        T.eq("8: the latest window with a value is the last beats one", T0 + 1980 - 120, d8.latest.start);

        // 9. the 60-s grid over the last 24 h, a full still day, and its speed (the fusion in every window, the wrist in every 5-minute window)
        long D0 = t(2026, 12, 14, 6, 0), DEND = D0 + 26 * 3600;
        List<byte[]> r9 = still15(D0, DEND);
        DayBreath.compute(r9.subList(0, 7200), D0 + 7199, D0 + 7199, TZ);                     // warm-up
        long c0 = System.nanoTime();
        DayBreath.Result d9 = DayBreath.compute(r9, DEND - 1, t(2026, 12, 15, 8, 0), TZ);
        double ms9 = (System.nanoTime() - c0) / 1e6;
        T.eq("9: 1439 windows in the last 24 h (a start every minute, each ending by the newest record)", 1439, d9.windows.size());
        T.eq("9: first window = 24 h before the end", DEND - 86400, d9.windows.get(0).start);
        T.eq("9: last window ends at the newest record", DEND - 120, d9.latest.start);
        T.ok("9: today: the one still stretch ends today (08:00), so all of its 1439 readings are today's (0.141.0 REVIEWFIX N2: renewed on purpose; was the 479 windows starting after London midnight)", d9.todayCount == 1439 && d9.stillToday() == 1 && d9.todayValued() == 1);
        T.ok("9: a full still day in under 20 s on this computer (" + Math.round(ms9) + " ms)", ms9 < 20000);
        System.out.println("  full still day: 1439 fused 2-minute windows + " + d9.stretches.get(0).wrist.size() + " wrist windows: " + Math.round(ms9) + " ms (desktop; a phone is several times slower; worker thread)");
        List<byte[]> r9m = new ArrayList<>(r9); for (byte[] f : r9m) f[63] = 1;
        c0 = System.nanoTime();
        DayBreath.Result d9m = DayBreath.compute(r9m, DEND - 1, t(2026, 12, 15, 8, 0), TZ);
        double ms9m = (System.nanoTime() - c0) / 1e6;
        T.ok("9: a moving day: nothing worked out, fast (" + Math.round(ms9m) + " ms)", d9m.windows.isEmpty() && ms9m < 5000);
        for (byte[] f : r9m) f[63] = 0;
        DayBreath.Result d9o = run(still15(T0, T0 + 1919), NOW);
        T.ok("9: end at 08:31:58: last window 08:29-08:31", d9o.latest.start == T0 + 1740 && d9o.windows.size() == 30);

        // 10. today = Europe/London: 23:00-01:00 GMT; and a BST midnight; stale data
        List<byte[]> r10 = still15(t(2026, 12, 14, 23, 0), t(2026, 12, 15, 1, 0));
        DayBreath.Result d10 = run(r10, t(2026, 12, 15, 1, 0));
        T.ok("10: one stretch across midnight ends today: 1 of today's stretches, its 119 readings today's (0.141.0 REVIEWFIX N2: renewed on purpose; was none today and 59 windows)", d10.windows.size() == 119 && d10.stillToday() == 1 && d10.todayValued() == 1 && d10.todayCount == 119);
        T.eq("10: dayStart = 15 Dec 00:00 London", t(2026, 12, 15, 0, 0), d10.dayStart);
        T.eq("10: BST: 1 Jul 00:30 London -> day from 30 Jun 23:00 UTC", ZonedDateTime.of(2026, 6, 30, 23, 0, 0, 0, ZoneId.of("UTC")).toEpochSecond(), DayBreath.dayStartOf(t(2026, 7, 1, 0, 30), TZ));
        T.eq("10: BST: 1 Jul 23:59 London -> the same day", t(2026, 7, 1, 0, 0), DayBreath.dayStartOf(t(2026, 7, 1, 23, 59), TZ));
        DayBreath.Result d10s = run(r10, t(2026, 12, 16, 9, 0));
        T.ok("10: stale data (the phone is a day on): nothing today", d10s.todayCount == 0 && d10s.stillToday() == 0 && Double.isNaN(d10s.todayMedian) && d10s.windows.size() == 119);

        // 11. order and repeats; empty input
        List<byte[]> r11 = still15(T0, T0 + 1800);
        List<byte[]> r11s = new ArrayList<>(r11); for (int i = 0; i < 200; i++) r11s.add(r11.get(i * 7).clone());
        Collections.shuffle(r11s, new Random(141));
        DayBreath.Result d11 = run(r11, NOW), d11s = run(r11s, NOW);
        boolean same = d11.windows.size() == d11s.windows.size();
        for (int i = 0; same && i < d11.windows.size(); i++) same = d11.windows.get(i).start == d11s.windows.get(i).start && Double.doubleToLongBits(d11.windows.get(i).value) == Double.doubleToLongBits(d11s.windows.get(i).value);
        T.ok("11: shuffled with repeats = in order", same);
        T.ok("11: empty and null input", run(new ArrayList<byte[]>(), NOW).windows.isEmpty() && DayBreath.compute(null, NOW, NOW, TZ).windows.isEmpty());

        // 12. the kept result
        DayBreath.keep(d1);
        T.ok("12: kept for the same newest record and day", DayBreath.cached(d1.endTs, NOW + 3600, TZ) == d1);
        T.ok("12: a newer record: worked out again", DayBreath.cached(d1.endTs + 1, NOW, TZ) == null);
        T.ok("12: a new day: worked out again", DayBreath.cached(d1.endTs, t(2026, 12, 16, 0, 1), TZ) == null);

        // 13. the words: coverage in words, no number without one to trust; the checks as the brief words them
        BreathEst.Est live = new BreathEst.Est(); live.perMin = 13.6; live.clear = true;
        // was: T.eq("13: sub-line, live (0.141.0 REVIEWFIX F2: renewed on purpose, the unchecked numbers labelled, last night's not)", "Now 14 a minute (live, not checked) · today 15.0 (not checked) from 1 still stretch · last night 10.3", DayBreath.subLine(d1, live, "10.3", TZ));      // 0.145.0 STILLDAY (was)
        T.eq("13: sub-line, live (0.145.0 STILLDAY: renewed on purpose, the still minutes after the stretches)", "Now 14 a minute (live, not checked) · today 15.0 (not checked) from 1 still stretch, 120 still min · last night 10.3", DayBreath.subLine(d1, live, "10.3", TZ));      // 0.145.0 STILLDAY
        // was: T.eq("13: sub-line, no live: the latest 2-minute value with its end time (F2: renewed on purpose)", "Latest 15 a minute (still 2 min to 10:00, not checked) · today 15.0 (not checked) from 1 still stretch · last night 10", DayBreath.subLine(d1, null, "10", TZ));      // 0.145.0 STILLDAY (was)
        T.eq("13: sub-line, no live: the latest 2-minute value with its end time (0.145.0 STILLDAY: renewed on purpose)", "Latest 15 a minute (still 2 min to 10:00, not checked) · today 15.0 (not checked) from 1 still stretch, 120 still min · last night 10", DayBreath.subLine(d1, null, "10", TZ));      // 0.145.0 STILLDAY
        // was: T.eq("13: sub-line, only wrist stretches: no number, the coverage in words", "today 1 still stretch, no clear rhythm yet", DayBreath.subLine(d6w, null, "—", TZ));      // 0.145.0 STILLDAY (was)
        T.eq("13: sub-line, only wrist stretches: no number, the coverage in words (0.145.0 STILLDAY: renewed on purpose, its still minutes)", "today 1 still stretch, 30 still min, no clear rhythm yet", DayBreath.subLine(d6w, null, "—", TZ));      // 0.145.0 STILLDAY
        T.eq("13: sub-line, the latest from yesterday (F2: renewed on purpose)", "Latest 15 a minute (still 2 min to 01:00 yesterday, not checked) · last night 11", DayBreath.subLine(d10s, null, "11", TZ));
        // was: T.ok("13: sub-line, two values: whole number (F2: renewed on purpose)", DayBreath.subLine(run(seg(T0, T0 + 180), NOW), null, "—", TZ).endsWith("today 15 (not checked) from 1 still stretch"));      // 0.145.0 STILLDAY (was)
        T.ok("13: sub-line, two values in 3 still minutes: too few, no number (0.145.0 STILLDAY: renewed on purpose; was a whole number)", DayBreath.subLine(run(seg(T0, T0 + 180), NOW), null, "—", TZ).endsWith("today too few still minutes (3; needs 5)") && DayBreath.todayText(run(seg(T0, T0 + 180), NOW)).equals("—"));      // 0.145.0 STILLDAY
        // was: T.ok("13: sub-line, many values: one decimal, stretches counted (F2: renewed on purpose)", DayBreath.subLine(d8, null, "—", TZ).endsWith("today 12.0 (not checked) from 2 still stretches"));      // 0.145.0 STILLDAY (was)
        T.ok("13: sub-line, many values: one decimal, stretches and their still minutes counted (0.145.0 STILLDAY: renewed on purpose)", DayBreath.subLine(d8, null, "—", TZ).endsWith("today 12.0 (not checked) from 2 still stretches, 30 still min"));      // 0.145.0 STILLDAY
        T.eq("13: nothing at all", "No value yet: it needs you to keep still, awake, for 2 minutes. Tap for how it works", DayBreath.subLine(null, null, "—", TZ));
        String det = DayBreath.detail(d8, null, LiveBreathRolling.DETAIL_LABEL, LiveBreathRolling.NEEDS, "10.3", TZ);
        T.ok("13: detail lists each stretch with its times: beats and the wrist flag, beats, no rhythm", det.contains("08:00-08:10  15 a minute  beats, agrees with wrist movement\n") && det.contains("08:13-08:33  12 a minute  beats\n")
                && det.contains("08:36-08:46  —  no clear rhythm from your beats\n") && !det.contains("a minute  wrist movement"));
        T.ok("13: detail: coverage", det.contains("Today: 3 still stretches (40 min), 2 with a value from your beats (1 of them agree with wrist movement), 1 with no clear rhythm."));
        // was: T.ok("13: detail: today's value", det.contains("Today's value: 12.0 a minute, the middle of 26 2-minute readings."));      // 0.145.0 STILLDAY (was)
        T.ok("13: detail: today's value (0.145.0 STILLDAY: renewed on purpose, what it is based on)", det.contains("Today's value: 12.0 a minute, the middle of 26 2-minute readings, based on 30 still minutes today."));      // 0.145.0 STILLDAY
        T.ok("13: detail: live dash with the reason (0.141.0 REVIEWFIX F1: renewed on purpose)", det.startsWith("Live (last minute): — needs 1 minute of steady beats; only meaningful while you keep still\n"));
        T.ok("13: detail: last night", det.contains("Last night (asleep): 10.3 a minute"));
        String dd = DayBreath.detail(d6w, live, LiveBreathRolling.DETAIL_LABEL, "", "—", TZ);
        T.ok("13: detail: wrist-only stretches without a number", dd.contains("08:00-08:30  —  no clear rhythm from your beats") && dd.contains("Today: 1 still stretch (30 min), 0 with a value from your beats") && dd.contains("No value today yet."));
        T.ok("13: detail: live value", dd.startsWith("Live (last minute): 14 a minute\n"));
        T.ok("13: nothing today but earlier: the last 24 hours are listed", DayBreath.detail(d10s, null, LiveBreathRolling.DETAIL_LABEL, "", "—", TZ).contains("STILL STRETCHES IN THE LAST 24 HOURS (none yet today)"));
        T.eq("13: the day check, as the brief words it", "not yet checked against a chest breathing sensor on you; on public recordings at rest 90 % within 1 a minute when shown", DayBreath.DAY_CHECK);
        T.ok("13: how it works: three ways and 2 a minute; the day and live checks; the wrist never alone; the night checks (rule 15); what stops it; not medical",
                det.contains("a number shows only when all three agree within 2 a minute. It is " + DayBreath.DAY_CHECK + ".") && det.contains("It is " + LiveBreathRolling.LIVE_CHECK + ".")
                && det.contains("By day it is never used on its own") && det.contains("At night (asleep) the value comes from your beats, and " + SleepNight.BR_NIGHT_CHECK + ".")      // 0.141.0 REVIEWFIX N3: renewed on purpose
                && det.contains("(" + SleepNight.BR_WRIST_CHECK + ")") && det.contains("By day it only shows after 2 still minutes. Moving, turning your wrist and working with your hands stop it.\n" + DayBreath.LIVE_MOVING + "\n")      // F1: renewed on purpose
                && !det.contains("It only shows when you have been still") && !det.contains("talking, turning") && det.contains("not a medical measurement")
                && !det.contains("95 %") && !det.contains("83 % of stretches") && !det.contains("5 still minutes"));

        // 14. the hooks (source); every estimator call through BreathEst
        String hm = T.text(SRC + "HealthModel.java"), ha = T.text(SRC + "HealthActivity.java"), db = T.text(SRC + "DayBreath.java");
        String dbm = RingMeaningTest.method(hm, "static DayBreath.Result dayBreath(SQLiteDatabase db, long newest, long nowSec) {");
        T.ok("14: HealthModel.dayBreath reads the last 24 h of records, read-only", dbm.contains("db.rawQuery(\"SELECT rec FROM r18 WHERE ts >= ? AND ts <= ? ORDER BY ts\"")
                && !dbm.contains("insert") && !dbm.contains("update(") && !dbm.contains("delete(") && !dbm.contains("execSQL"));
        T.ok("14: HealthModel.load fills Data.breath; a night's copy shares it", hm.contains("d.breath = dayBreath(db, newest, DayLog.nowMs() / 1000L);") && hm.contains("d.breath = base.breath;"));
        String dbc = LiveCalcTest.stripComments(db);
        T.ok("14: DayBreath is pure Java", !dbc.contains("android"));
        T.ok("14: DayBreath's estimates come from BreathEst only (no spectral code of its own)", dbc.contains("BreathEst.dayFusion(bt, bv, nb, s + WIN)") && dbc.contains("BreathEst.gravityWindow(ts, g, null, n, s)")
                && !dbc.contains("Math.cos(") && !dbc.contains("Math.sin(") && !dbc.contains("BreathEst.spectral(") && !dbc.contains("opticalWindow"));
        T.eq("14: the value is assigned in one place only (the valid fusion, never the wrist)", 1, dbc.split("w\\.value = ", -1).length - 1);
        T.ok("14: ... and it is the fusion's", dbc.contains("if (w.fusion != null && w.fusion.valid) w.value = w.fusion.perMin;"));
        String tt = RingMeaningTest.method(ha, "private View todayTab()");
        int ln = tt.indexOf("col.addView(rowCard(\"Last night \\u00b7 \""), br = tt.indexOf("col.addView(breathRow(d), lp(-1, -2, 10));"), l24 = tt.indexOf("h.addView(caps(\"THE LAST 24 HOURS\"));");
        T.ok("14: Today: the Breathing row right after the Last night row", ln > 0 && br > ln && l24 > br);
        String brow = RingMeaningTest.method(ha, "private View breathRow(HealthModel.Data d) {"), sb = RingMeaningTest.method(ha, "private void showBreath() {");
        T.ok("14: the row card is 'Breathing' and opens showBreath", brow.contains("rowCard(\"Breathing\", sub,") && brow.contains("showBreath();") && brow.contains("DayBreath.subLine("));
        T.ok("14: showBreath: a plain dialog with DayBreath.detail", sb.contains("new AlertDialog.Builder(HealthActivity.this).setTitle(\"Breathing\").setMessage(msg)") && sb.contains("DayBreath.detail("));
        String browNow = NightBreathFuseTest.rfNow(SleepPolishTest.current(brow)), sbNow = NightBreathFuseTest.rfNow(SleepPolishTest.current(sb));      // 0.141.0 REVIEWFIX: the code as it runs (the REVIEWFIX and SLEEPPOLISH was-lines out)
        T.ok("14: Today's row and the dialog give their clock times in DayBreath.LONDON, the zone of the day boundary (0.141.0 REVIEWFIX N5)", browNow.contains("SleepNight.brText(n), DayBreath.LONDON);") && sbNow.contains("SleepNight.brSource(n), DayBreath.LONDON);")
                && !browNow.contains("TimeZone.getDefault()") && !sbNow.contains("TimeZone.getDefault()"));

        // 15. 0.141.0 REVIEWFIX N2: a still stretch is today's when it ENDS after London midnight; today's stretches, their count with a value and today's value agree
        long m0 = t(2026, 12, 15, 23, 50), m1 = t(2026, 12, 16, 0, 20);
        DayBreath.Result dm = DayBreath.compute(seg(m0, m1), m1 - 1, m1 + 600, TZ);
        T.ok("15: 23:50-00:20, now 00:30: one stretch, today's, 29 readings, all today's (" + dm.stretches.size() + " / " + dm.stillToday() + " / " + dm.todayValued() + " / " + dm.todayCount + ")", dm.stretches.size() == 1 && dm.stillToday() == 1 && dm.todayValued() == 1 && dm.todayCount == 29 && dm.windows.size() == 29);
        // was: T.eq("15: its sub-line: the stretch counted, no '0 still stretches'", "Latest 15 a minute (still 2 min to 00:20, not checked) · today 15.0 (not checked) from 1 still stretch", DayBreath.subLine(dm, null, "—", TZ));      // 0.145.0 STILLDAY (was)
        T.eq("15: its sub-line: the stretch counted, no '0 still stretches' (0.145.0 STILLDAY: renewed on purpose)", "Latest 15 a minute (still 2 min to 00:20, not checked) · today 15.0 (not checked) from 1 still stretch, 30 still min", DayBreath.subLine(dm, null, "—", TZ));      // 0.145.0 STILLDAY
        String dmd = DayBreath.detail(dm, null, LiveBreathRolling.DETAIL_LABEL, "", "—", TZ);
        T.ok("15: its detail: listed under today, with today's value", dmd.contains("TODAY'S STILL STRETCHES (2 minutes or more)\n23:50-00:20  15 a minute  beats\n") && dmd.contains("Today: 1 still stretch (30 min), 1 with a value from your beats (0 of them agree with wrist movement).")
                // was: && dmd.contains("Today's value: 15.0 a minute, the middle of 29 2-minute readings.") && !dmd.contains("none yet today"));      // 0.145.0 STILLDAY (was)
                && dmd.contains("Today's value: 15.0 a minute, the middle of 29 2-minute readings, based on 30 still minutes today.") && !dmd.contains("none yet today"));      // 0.145.0 STILLDAY
        DayBreath.Result dl = DayBreath.compute(seg(t(2026, 12, 15, 23, 31), t(2026, 12, 16, 0, 1)), t(2026, 12, 16, 0, 1) - 1, t(2026, 12, 16, 0, 5), TZ);
        T.ok("15: 23:31-00:01 (only its last window, 23:59-00:01, crosses midnight): today's, all 29 readings (the start rule gave none, so a value with '0 still stretches' or a stretch with 'no value today')",
                // was: dl.stillToday() == 1 && dl.todayValued() == 1 && dl.todayCount == 29 && DayBreath.subLine(dl, null, "—", TZ).equals("Latest 15 a minute (still 2 min to 00:01, not checked) · today 15.0 (not checked) from 1 still stretch"));      // 0.145.0 STILLDAY (was)
                dl.stillToday() == 1 && dl.todayValued() == 1 && dl.todayCount == 29 && DayBreath.subLine(dl, null, "—", TZ).equals("Latest 15 a minute (still 2 min to 00:01, not checked) · today 15.0 (not checked) from 1 still stretch, 30 still min"));      // 0.145.0 STILLDAY
        DayBreath.Result de = DayBreath.compute(seg(t(2026, 12, 15, 23, 30), t(2026, 12, 16, 0, 0)), t(2026, 12, 16, 0, 0) - 1, t(2026, 12, 16, 0, 10), TZ);
        T.ok("15: 23:30-00:00 (ends at midnight: no second after it): yesterday's, nothing today", de.stretches.size() == 1 && de.stillToday() == 0 && de.todayValued() == 0 && de.todayCount == 0 && Double.isNaN(de.todayMedian)
                && DayBreath.subLine(de, null, "—", TZ).equals("Latest 15 a minute (still 2 min to 00:00 yesterday, not checked)") && DayBreath.detail(de, null, LiveBreathRolling.DETAIL_LABEL, "", "—", TZ).contains("STILL STRETCHES IN THE LAST 24 HOURS (none yet today)"));

        // 16. 0.141.0 REVIEWFIX N5: 'yesterday' = the calendar day before (London), not dayStart - 24 h: the 25-h day (Sun 25 Oct 2026) and the 23-h day (Sun 29 Mar 2026)
        long y0 = t(2026, 10, 25, 0, 20), y1 = t(2026, 10, 25, 0, 32);
        DayBreath.Result dy = DayBreath.compute(seg(y0, y1), y1 - 1, t(2026, 10, 26, 0, 30), TZ);
        T.ok("16: 26 Oct 00:30: yesterday began 25 h before today (" + (dy.dayStart - dy.yesterdayStart) / 3600 + " h)", dy.dayStart == t(2026, 10, 26, 0, 0) && dy.yesterdayStart == t(2026, 10, 25, 0, 0) && dy.dayStart - dy.yesterdayStart == 25 * 3600L);
        T.ok("16: a still 2 minutes ending 25 Oct 00:32 is yesterday's (dayStart - 24 h would call it 'earlier')", y1 < dy.dayStart - 86400L && DayBreath.subLine(dy, null, "—", TZ).equals("Latest 15 a minute (still 2 min to 00:32 yesterday, not checked)"));
        long z0 = t(2026, 3, 28, 23, 0), z1 = t(2026, 3, 28, 23, 30);
        DayBreath.Result dz = DayBreath.compute(seg(z0, z1), z1 - 1, t(2026, 3, 30, 0, 30), TZ);
        T.ok("16: 30 Mar 00:30: yesterday began 23 h before today", dz.dayStart == t(2026, 3, 30, 0, 0) && dz.yesterdayStart == t(2026, 3, 29, 0, 0) && dz.dayStart - dz.yesterdayStart == 23 * 3600L);
        T.ok("16: a still 2 minutes ending 28 Mar 23:30 is 'earlier', two days back (dayStart - 24 h would call it 'yesterday')", z1 >= dz.dayStart - 86400L && DayBreath.subLine(dz, null, "—", TZ).equals("Latest 15 a minute (still 2 min to 23:30 earlier, not checked)"));
        T.ok("16: an ordinary day: yesterday = dayStart - 24 h", d1.dayStart - d1.yesterdayStart == 86400L);
        System.exit(T.done());
    }

    static boolean wc(double perMin, double ratio, double hr) { BreathEst.Est e = new BreathEst.Est(); e.clear = true; e.perMin = perMin; e.ratio = ratio; return DayBreath.wristCounts(e, hr); }
    static boolean allValuedNear(DayBreath.Result d, double want, double tol) { for (DayBreath.Win w : d.windows) if (w.hasValue() && Math.abs(w.value - want) > tol) return false; return true; }
    static List<byte[]> seg(long from, long to) { return seg(from, to, 15, 0, 0); }
}
