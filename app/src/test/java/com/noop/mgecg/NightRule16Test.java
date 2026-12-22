package com.noop.mgecg;
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

import java.util.ArrayList;
import java.util.List;

/** 0.144.0 RULE16: night rule 16 (SleepNight.analyse, the 0.32.0 credit of a quiet non-SLEEP stretch inside the night). Synthetic R18 records only (no owner data in the repository).
 *  Fixtures and their before / after values come from agent deepsleep (17 Dec 2026, SynthCredit): SLEEP 23:00-07:00 at 55 bpm, awake 21:00-23:00 and 07:00-09:00 at 75 bpm,
 *  one UP (state 3) stretch from 03:00, byte 63 = 1 on its first w seconds. 'before' = the 0.143.0 classes (night rule 15), 'after' = rule 16. */
public final class NightRule16Test {
    private NightRule16Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** git 49b2ed3 (0.143.0): the three files rule 16 touches, byte for byte, once UpdateCheckTest.un144 has taken the 0.144.0 edits out. */
    static final String SLEEPNIGHT_0143 = "2bbd61654c82289b36bd4b719a4c64bb20685b25e4411e0278fcfa9a25c17882", DAYLOG_0143 = "42c45055329a4abb30fe3c7e87b65869d0c9ff6a5529fcd6088f5e9e44fba2e3",
            RHYTHMDATA_0143 = "4adfb1543b8124d513f5726df5bcb919085a670ae32e63f4a60f90fd0c79f973";

    static byte[] rec(long ts, int state, int hr, boolean walk) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        for (int k = 0; k < 4; k++) f[15 + k] = (byte) (ts >>> (8 * k));
        f[22] = (byte) hr; f[81] = (byte) ((state & 3) << 4); f[63] = (byte) (walk ? 1 : 0);
        f[73] = (byte) (-5000 & 255); f[74] = (byte) ((-5000 >> 8) & 255); f[78] = 12; f[80] = 12;
        return f;
    }

    static final long D0 = 1797112800L;   // 12 Dec 2026 21:00 UTC

    /** UP from 03:00 for len s at hr, the first walk seconds walking; SLEEP within +-fl s of the stretch at flankHr (else 55). */
    static List<byte[]> nightRecs(int len, int hr, int walk, int flankHr, int fl) {
        List<byte[]> r = new ArrayList<>();
        long s0 = D0 + 2 * 3600, s1 = D0 + 10 * 3600, r0 = D0 + 6 * 3600, r1 = r0 + len - 1;
        for (long t = D0; t <= D0 + 12 * 3600; t++) {
            if (t < s0 || t >= s1) r.add(rec(t, 0, 75, false));
            else if (t >= r0 && t <= r1) r.add(rec(t, 3, hr >= 0 ? hr : (int) ((t - r0) % 2) - hr / 2, t - r0 < walk));      // hr < 0: alternating -hr/2 and -hr/2 + 1 (a median halfway)
            else r.add(rec(t, 2, (t >= r0 - fl && t <= r1 + fl) ? flankHr : 55, false));
        }
        return r;
    }

    static SleepNight.Night night(int len, int hr, int walk, int flankHr, int fl) { return SleepNight.analyse(nightRecs(len, hr, walk, flankHr, fl)); }

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }

    public static void main(String[] args) throws Exception {
        T.suite("NightRule16Test");

        // ---- constants (the rule as registered 17 Dec)
        // was: T.eq("DayLog.NIGHT_RULE 16 (0.144.0 RULE16: stored nights rebuilt once)", 16, DayLog.NIGHT_RULE);      // 0.149.0 R (was)
        T.eq("DayLog.NIGHT_RULE 18 (0.150.0 M1 after 0.149.0 R and 0.144.0 RULE16: stored nights rebuilt once)", 18, DayLog.NIGHT_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("DayLog.NIGHT_RULE 17 (0.149.0 R after 0.144.0 RULE16: stored nights rebuilt once)", 17, DayLog.NIGHT_RULE);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        // was: T.eq("RhythmData.REST_RULE 6 (bumped with the night rule, as its own comment asks)", 6, RhythmData.REST_RULE);      // 0.149.0 R (was)
        T.eq("RhythmData.REST_RULE 8 (0.150.0 M1: bumped with night rule 18, as its own comment asks)", 8, RhythmData.REST_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("RhythmData.REST_RULE 7 (0.149.0 R: bumped with night rule 17, as its own comment asks)", 7, RhythmData.REST_RULE);      // 0.149.0 R: renewed on purpose: rest rule 7 with night rule 17 (coordinator's decision)      // 0.150.0 M1 (was)
        T.eq("CREDIT_MAX_S == NIGHT_JOIN_S (3 h)", SleepNight.NIGHT_JOIN_S, SleepNight.CREDIT_MAX_S);
        T.eq("CREDIT_MAX_S 10,800 s", 10800L, SleepNight.CREDIT_MAX_S);
        T.eq("CREDIT_HR_DELTA 3.0 bpm", 3.0, SleepNight.CREDIT_HR_DELTA);
        T.eq("CREDIT_LOCAL_S 1,800 s", 1800L, SleepNight.CREDIT_LOCAL_S);
        T.eq("CREDIT_LOCAL_MIN 300", 300, SleepNight.CREDIT_LOCAL_MIN);
        T.eq("CREDIT_MOVE_SHARE 5 %", 0.05, SleepNight.CREDIT_MOVE_SHARE);
        T.eq("CREDIT_MOVE_MAX_S 90", 90, SleepNight.CREDIT_MOVE_MAX_S);

        // ---- the deepsleep fixtures: asleepFrameS before (0.143.0) -> after (rule 16); bed +7200 s, end +35999 s on all
        Object[][] cases = {
            {"F1 UP 47 min at 54, 9 walking s (17 Dec 03:41 analogue): 25980 -> 28800 (no cap)", 2820, 54, 9, 55, 0, 28800L},
            {"F2 UP 47 min at 59 (local +4): 25980 -> 25980", 2820, 59, 0, 55, 0, 25980L},
            {"F3 UP 20 min at 58 (local +3, exactly the margin): 28800 -> 28800", 1200, 58, 0, 55, 0, 28800L},
            {"F4 UP 20 min at 59 (local +4, night +4: 26 Oct 07:23 analogue): 28800 -> 27600", 1200, 59, 0, 55, 0, 27600L},
            {"F5 UP 30 min at 72, SLEEP 70 within 30 min either side (25 Oct 01:29 analogue): 27000 -> 28800", 1800, 72, 0, 70, 1800, 28800L},
            {"F6 UP 60 min at 55, 91 walking s: 25200 -> 25200", 3600, 55, 91, 55, 0, 25200L},
            {"F7 UP 60 min at 55, 90 walking s: 25200 -> 28800", 3600, 55, 90, 55, 0, 28800L},
            {"F8 UP 30 min at 55, 91 walking s (5.06 %): 27000 -> 27000", 1800, 55, 91, 55, 0, 27000L},
            {"F9 UP 29 min at 61, night 55 (night +6, local +6): 28800 -> 27060", 1740, 61, 0, 55, 0, 27060L},
            {"F10 UP 2 h 50 min at 55, 0 walking s: 18600 -> 28800", 10200, 55, 0, 55, 0, 28800L},
        };
        for (Object[] c : cases) {
            SleepNight.Night n = night((Integer) c[1], (Integer) c[2], (Integer) c[3], (Integer) c[4], (Integer) c[5]);
            T.ok(c[0] + ": a night", n != null);
            if (n == null) continue;
            T.eq(c[0] + ": asleepFrameS", c[6], (long) n.asleepFrameS);
            T.eq(c[0] + ": bed +7200 s", 7200L, n.bedTs - D0);
            T.eq(c[0] + ": end +35999 s", 35999L, n.endTs - D0);
        }

        // ---- edges the mutations would move (cap back, radius 1,799, 299 values, +3 -> +3.5, 90 -> 91 walking)
        SleepNight.Night f11 = night(10740, 55, 0, 55, 0);      // span 10,739 s, under CREDIT_MAX_S (a longer stretch splits the night in clusters() first: the 3-h guard never bites)
        T.eq("UP 2 h 59 min at 55, no walking: credited (no 30-min cap)", 28800L, f11 == null ? -1L : (long) f11.asleepFrameS);
        SleepNight.Night a = night(2000, 55, 100, 55, 0), b = night(2000, 55, 101, 55, 0);      // 5 % of 2000 = 100 > 90: the 90-s ceiling decides
        T.eq("UP 2,000 s with 90 / 100 walking s: refused either way (min(5 %, 90) = 90)", true, a != null && b != null && a.asleepFrameS == b.asleepFrameS);
        SleepNight.Night w90 = night(2000, 55, 90, 55, 0), w91 = night(2000, 55, 91, 55, 0);
        T.ok("UP 2,000 s: 90 walking s credited, 91 refused", w90 != null && w91 != null && w90.asleepFrameS - w91.asleepFrameS == 2000);
        SleepNight.Night m1 = night(1200, 58, 0, 55, 0), m2 = night(1200, 59, 0, 55, 0);
        T.ok("UP 20 min: local +3 credited, local +4 refused (margin 3.0, not 3.5 or 4)", m1 != null && m2 != null && m1.asleepFrameS - m2.asleepFrameS == 1200);
        SleepNight.Night h1 = night(1200, -116, 0, 55, 0);      // 58 / 59 alternating: median 58.5 = local + 3.5
        T.ok("UP 20 min, median 58.5 (local + 3.5): refused (margin exactly 3.0)", h1 != null && m1 != null && m1.asleepFrameS - h1.asleepFrameS == 1200);
        SleepNight.Night l1 = night(1800, 72, 0, 70, 1800), l2 = night(1800, 74, 0, 70, 1800);
        T.ok("local reference 70 (night median 55): 72 credited, 74 refused", l1 != null && l2 != null && l1.asleepFrameS - l2.asleepFrameS == 1800);

        // ---- localSleepHr directly (records 1 s apart; SLEEP at 60 except where set)
        List<byte[]> r = new ArrayList<>(); int N = 9000; long[] ts = new long[N]; int[] st = new int[N];
        int k2 = 4000, j = 4999;
        for (int q = 0; q < N; q++) {
            ts[q] = D0 + q; st[q] = q >= k2 && q <= j ? 3 : 2;
            int hr = st[q] == 3 ? 90 : (q < k2 - 1800 || q > j + 1800 ? 40 : 60);      // inside 1,800 s either side: 60; farther: 40
            r.add(rec(ts[q], st[q], hr, false));
        }
        T.eq("localSleepHr: SLEEP within 1,800 s either side (60), not the run (90) or farther (40)", 60.0, SleepNight.localSleepHr(r, ts, st, k2, j, 50.0));
        // exactly 1,800 s before k2 counts, 1,801 does not: make the only local SLEEP records sit at the edges
        List<byte[]> r2 = new ArrayList<>(); int[] st2 = new int[N];
        for (int q = 0; q < N; q++) {
            boolean edgeIn = (q >= k2 - 1800 && q < k2 - 1650) || (q > j + 1650 && q <= j + 1800);      // 150 + 150 = 300 SLEEP records, all within 1,800 s
            st2[q] = q >= k2 && q <= j ? 3 : (edgeIn || q < k2 - 1800 || q > j + 1800 ? 2 : 1);
            r2.add(rec(ts[q], st2[q], q < k2 - 1800 || q > j + 1800 ? 40 : 62, false));
        }
        T.eq("localSleepHr: 300 SLEEP values at the 1,800-s edges -> their median", 62.0, SleepNight.localSleepHr(r2, ts, st2, k2, j, 50.0));
        st2[k2 - 1800] = 1;      // 299 left
        T.eq("localSleepHr: 299 values -> the night's median", 50.0, SleepNight.localSleepHr(r2, ts, st2, k2, j, 50.0));
        st2[k2 - 1800] = 2; st2[k2 - 1801] = 2; st2[k2 - 1651] = 1;      // the 1,801-s record is SLEEP but outside; one inside taken away
        T.eq("localSleepHr: a SLEEP record 1,801 s before does not count (299 within)", 50.0, SleepNight.localSleepHr(r2, ts, st2, k2, j, 50.0));
        List<byte[]> r3 = new ArrayList<>(); long[] ts3 = new long[N];
        for (int q = 0; q < N; q++) { ts3[q] = D0 + q + (q > j ? 1200 : 0); r3.add(rec(ts3[q], st[q], st[q] == 3 ? 90 : 60, false)); }      // a 20-min record hole after the run
        T.eq("localSleepHr: by time, not by record count (hole after the run)", 60.0, SleepNight.localSleepHr(r3, ts3, st, k2, j, 50.0));
        T.eq("localSleepHr: zero heart rates are not values", 50.0, SleepNight.localSleepHr(zeroHr(r), ts, st, k2, j, 50.0));
        int[] st4 = new int[N]; List<byte[]> r4 = new ArrayList<>();
        for (int q = 0; q < N; q++) { st4[q] = q < 1000 ? 3 : 2; r4.add(rec(ts[q], st4[q], q < 1000 ? 90 : (q <= 999 + 1800 ? 61 : 40), false)); }
        T.eq("localSleepHr: a stretch at the very start of the records (nothing before it): the 1,800 s after it", 61.0, SleepNight.localSleepHr(r4, ts, st4, 0, 999, 50.0));

        // ---- settling before the first SLEEP and the minutes after the last are never credited
        List<byte[]> s = new ArrayList<>();
        for (long t = D0; t <= D0 + 12 * 3600; t++) {
            int stt = t < D0 + 2 * 3600 ? 1 : (t < D0 + 10 * 3600 ? 2 : 1);
            s.add(rec(t, stt, 55, false));
        }
        SleepNight.Night sn = SleepNight.analyse(s);
        T.eq("STILL at the sleep heart rate before the first and after the last SLEEP second: not counted asleep", 28800L, sn == null ? -1L : (long) sn.asleepFrameS);

        // ---- source: the 0.144.0 edits strip back to 0.143.0 byte for byte; the RULE16 lines are where they should be
        String snSrc = T.text(SRC + "SleepNight.java"), dl = T.text(SRC + "DayLog.java"), rd = T.text(SRC + "RhythmData.java");
        T.eq("SleepNight.java without the 0.144.0 edits = 0.143.0 (SHA-256)", SLEEPNIGHT_0143, sha(UpdateCheckTest.un144(snSrc)));
        T.eq("DayLog.java without the 0.144.0 edits = 0.143.0 (SHA-256)", DAYLOG_0143, sha(UpdateCheckTest.un144(dl)));
        T.eq("RhythmData.java without the 0.144.0 edits = 0.143.0 (SHA-256)", RHYTHMDATA_0143, sha(UpdateCheckTest.un144(rd)));
        T.ok("SleepNight: the credit uses localSleepHr + CREDIT_HR_DELTA and the walking ceiling", snSrc.contains("mv <= Math.min(CREDIT_MOVE_SHARE * rl, CREDIT_MOVE_MAX_S) && median(hh, 0, nh) <= localSleepHr(recs, ts, st, k2, j, hrSleep) + CREDIT_HR_DELTA)"));
        T.ok("SleepNight: no 30-min cap in the credit", snSrc.contains("if (ts[j] - ts[k2] < CREDIT_MAX_S) {      // 0.144.0 RULE16") && !UpdateCheckTest.un144(snSrc).contains("CREDIT_MAX_S"));
        // was: T.ok("DayLog: NIGHT_RULE 16 line tagged, rule 15 kept as its was-line", dl.contains("    static final int NIGHT_RULE = 16;      // 0.144.0 RULE16: ") && dl.contains("    // was: static final int NIGHT_RULE = 15;      // 0.141.0 BREATHV2: "));      // 0.149.0 R (was)
        T.ok("DayLog with its 0.149.0 lines out: NIGHT_RULE 16 line tagged, rule 15 kept as its was-line", UpdateCheckTest.un149(dl).contains("    static final int NIGHT_RULE = 16;      // 0.144.0 RULE16: ") && UpdateCheckTest.un149(dl).contains("    // was: static final int NIGHT_RULE = 15;      // 0.141.0 BREATHV2: "));      // 0.149.0 R: renewed on purpose: DayLog's rule-16 line is a 0.149.0 was-line now, so it is looked for with the 0.149.0 lines out
        T.ok("night_stats layout unchanged (no stored-format change)", dl.contains("CREATE TABLE IF NOT EXISTS night_stats (bed INTEGER PRIMARY KEY, tst_h REAL, hr_low5 REAL, rmssd REAL, skin REAL, br REAL, spo2 INTEGER)"));
        System.exit(T.done());
    }

    static List<byte[]> zeroHr(List<byte[]> in) { List<byte[]> o = new ArrayList<>(); for (byte[] f : in) { byte[] g = f.clone(); if (R18Codec.state(g) == 2) g[22] = 0; o.add(g); } return o; }
}
