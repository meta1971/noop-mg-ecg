package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (G) NEW. IrregularWatch 0.148.0 (agent IRW2 options 1-4): the rest heart-rate cap 150 (a still, clean, regular window at 140 bpm is now at rest and
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
//   usable; at 155 it is not); every other gate unchanged (a gate-failed window stays out); awake checks on by default (pref default only); the strap-B text; the 7-day confirmation rule
//   (periods148 / confirm148: >= 2 irregular 25-min periods within 7 days, the later starting >= 2 h after the earlier ends; a new period each time) and its hooks. Synthetic R18 frames only.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

public final class IrwConfirm148Test {
    private IrwConfirm148Test() {}

    /** One synthetic R18 frame: second t, strap state, HR byte, beat intervals (ms), b33, b108. */
    static byte[] frame(long t, int state, int hr, int[] rr, int b33, int b108) {
        byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[8] = 47; f[9] = 18;
        f[15] = (byte) t; f[16] = (byte) (t >> 8); f[17] = (byte) (t >> 16); f[18] = (byte) (t >> 24);
        f[22] = (byte) hr; f[23] = (byte) rr.length; for (int k = 0; k < rr.length && k < 4; k++) { f[24 + 2 * k] = (byte) rr[k]; f[25 + 2 * k] = (byte) (rr[k] >> 8); }
        f[33] = (byte) b33; f[81] = (byte) (state << 4); f[108] = (byte) b108;
        return f;
    }
    /** A 5-minute block of still seconds at a regular rate (bpm), starting at t0. */
    static java.util.List<byte[]> block(long t0, int bpm, int state, int b33) {
        java.util.List<byte[]> o = new java.util.ArrayList<>(); double acc = 0; int iv = (int) Math.round(60000.0 / bpm);
        for (int s = 0; s < 300; s++) { java.util.List<Integer> rr = new java.util.ArrayList<>(); acc += 1000; while (acc >= iv) { rr.add(iv + (s % 3) - 1); acc -= iv; } int[] a = new int[rr.size()]; for (int k = 0; k < a.length; k++) a[k] = rr.get(k); o.add(frame(t0 + s, state, bpm, a, b33, 40)); }
        return o;
    }

    public static void main(String[] x) throws Exception {
        T.suite("IrwConfirm148Test");
        T.eq("MAX_REST_HR 150 (was 130)", 150, IrregularWatch.MAX_REST_HR);
        T.ok("every other gate constant unchanged (THR 0.12, ROB_MIN 0.09, GOK_MIN 0.80, MIN_STILL 0.80, MOT_MAX / LOST_MAX 0.10, MIN_RECS 270, NEED 3)", IrregularWatch.THR == 0.12 && IrregularWatch.ROB_MIN == 0.09 && IrregularWatch.GOK_MIN == 0.80
                && IrregularWatch.MIN_STILL == 0.80 && IrregularWatch.MOT_MAX == 0.10 && IrregularWatch.LOST_MAX == 0.10 && IrregularWatch.MIN_RECS == 270 && IrregularWatch.NEED == 3);
        long t0 = 1_800_000_100L - 1_800_000_100L % 300;
        IrregularWatch.Win w140 = IrregularWatch.windows(block(t0, 140, 2, 0)).get(0), w155 = IrregularWatch.windows(block(t0, 155, 2, 0)).get(0), w70 = IrregularWatch.windows(block(t0, 70, 2, 0)).get(0);
        T.ok("a still, clean window at 140 bpm: at rest and usable now (was out at 130)", w140.rest && w140.gate);
        T.ok("at 155 bpm: not at rest (over 150)", !w155.rest && !w155.gate);
        T.ok("at 70 bpm: at rest, usable, not irregular (regular beats)", w70.rest && w70.gate && !w70.flag);
        IrregularWatch.Win wBad = IrregularWatch.windows(block(t0, 140, 2, 0x10)).isEmpty() ? null : IrregularWatch.windows(block(t0, 140, 2, 0x10)).get(0);
        T.ok("the per-second gate kept: every second with byte 33 high nibble set -> no window at all", wBad == null);
        // the confirmation rule
        long D0 = 1_800_000_000L - 1_800_000_000L % 300; int n = 0; long[] st = new long[400]; int[] fl = new int[400];
        for (int i = 0; i < 5; i++) { st[n] = D0 + i * 300; fl[n] = 2 | 4; n++; }                    // a 25-min period ending D0 + 1500
        for (int i = 0; i < 4; i++) { st[n] = D0 + 3600 + i * 300; fl[n] = 2 | 4; n++; }            // only 4 in a row: no period
        for (int i = 0; i < 5; i++) { st[n] = D0 + 3 * 3600 + i * 300; fl[n] = 2 | 4; n++; }        // a period ending 3 h + 1500 (>= 2 h after the first)
        for (int i = 0; i < 10; i++) { st[n] = D0 + 4 * 3600 + i * 300; fl[n] = 2; n++; }           // 10 in a row: two periods (non-overlapping)
        long[] p = IrregularWatch.periods148(st, fl, n);
        T.eq("periods148: ends of 25-min periods (5 consecutive irregular windows), 4-in-a-row ignored, 10 in a row = 2", (D0 + 1500) + "," + (D0 + 3 * 3600 + 1500) + "," + (D0 + 4 * 3600 + 1500) + "," + (D0 + 4 * 3600 + 3000),
                p.length == 4 ? p[0] + "," + p[1] + "," + p[2] + "," + p[3] : "len " + p.length);
        long[] gap = { 0, 1, 1, 0, 1 }; long[] stg = new long[5]; int[] flg = new int[5]; for (int i = 0; i < 5; i++) { stg[i] = D0 + i * 300 + (i == 3 ? 300 : 0); flg[i] = 2; }
        T.eq("a missing window breaks a period", 0, IrregularWatch.periods148(stg, flg, 5).length);
        long now = D0 + 5 * 3600;
        long[] c = IrregularWatch.confirm148(p, now);
        T.ok("confirm148: 2 or more periods >= 2 h apart within 7 days -> confirmed (count of ends kept 2 h apart, newest)", c != null && c[0] == 2 && c[1] == D0 + 3 * 3600 + 1500);
        T.ok("two periods only 1 h apart: not confirmed", IrregularWatch.confirm148(new long[] { D0, D0 + 3600 }, D0 + 7200) == null);
        // FIX ROUND S9 (REVIEW148C SHOULD-9): IRW2's rule, the later period STARTS >= 2 h after the earlier ENDS (ends >= 2 h 25 min apart)
        T.ok("S9: ends exactly 2 h apart (the later started 1 h 35 min after the earlier ended): not confirmed", IrregularWatch.confirm148(new long[] { D0, D0 + 7200 }, D0 + 7300) == null);
        T.ok("S9: ends 2 h 25 min apart (the later starts exactly 2 h after): confirmed; 1 s less: not", IrregularWatch.confirm148(new long[] { D0, D0 + 7200 + 1500 }, D0 + 9000) != null && IrregularWatch.confirm148(new long[] { D0, D0 + 7200 + 1499 }, D0 + 9000) == null);
        // FIX ROUND S2 (REVIEW148C SHOULD-2): one pair of periods gives one confirmation, not one a day for 7 days
        long[] cfa = IrregularWatch.confirm148(p, now);
        T.ok("S2: due the first time; the same pair 25 h later: not due; a newer period later: due; never within 24 h", IrregularWatch.confirmDue148(cfa, now, 0, 0) && !IrregularWatch.confirmDue148(cfa, now + 25 * 3600, now, cfa[1])
                && IrregularWatch.confirmDue148(new long[] { 2, cfa[1] + 3 * 3600 }, now + 25 * 3600, now, cfa[1]) && !IrregularWatch.confirmDue148(new long[] { 2, cfa[1] + 3 * 3600 }, now + 23 * 3600, now, cfa[1]) && !IrregularWatch.confirmDue148(null, now, 0, 0));
        String iwS2 = T.text("app/src/main/java/com/noop/mgecg/IrregularWatch.java");
        T.ok("S2: confirmStep148 asks confirmDue148 with the stored confirm148At / confirm148End", iwS2.contains("if (!confirmDue148(cf, now, p.getLong(\"confirm148At\", 0L), p.getLong(\"confirm148End\", 0L))) return;"));
        T.ok("the first period older than 7 days: not counted", IrregularWatch.confirm148(new long[] { D0 - 7 * 86400 - 1, D0 }, D0 + 10) == null);
        T.ok("one period: never", IrregularWatch.confirm148(new long[] { D0 }, D0 + 10) == null && IrregularWatch.confirm148(new long[0], D0) == null);
        T.ok("at most one a day; read from rhythm_win (one SELECT), logged IRW_CONFIRM; a key-line token", IrregularWatch.CONFIRM_EVERY_S == 86400 && IrregularWatch.CONFIRM_RUN == 5 && IrregularWatch.CONFIRM_MIN == 2 && IrregularWatch.CONFIRM_GAP_S == 7200
                && java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains("IRW_CONFIRM"));
        String iw = T.text("app/src/main/java/com/noop/mgecg/IrregularWatch.java"), code = Build148Util.tagged(iw, "G");
        T.ok("the confirmation reads rhythm_win (SELECT start, flags) and writes no table (no INSERT / execSQL in its lines)", code.contains("rawQuery(\"SELECT start, flags FROM rhythm_win WHERE start >= ? ORDER BY start\"") && !code.contains("execSQL") && !code.contains("INSERT") && !code.contains("insert("));
        T.ok("awake checks: the pref default is on in evaluate and on the page (the static field keeps its old initial value)", iw.contains("awakeToo = p.getBoolean(\"awakeToo\", true);      // 0.148.0 G") && iw.contains("!sp(app).getBoolean(\"awakeToo\", true)") && iw.contains("static volatile boolean awakeToo = false;"));
        T.ok("the text: cap 150, awake checks on by default, strap B 98.6 %; the stale '20 %' sentence only in a was-line", iw.contains("heart rate 150 or less") && iw.contains("since 0.148.0 it is on unless you turned it off") && iw.contains("the clean share is a median 98.6 %")
                && !noWas(iw).contains("strap B gave only about 20 % of its beat intervals from clean seconds (61 still seconds), so on strap B"));
        T.ok("FIX ROUND R-MUST1 (REVIEW148C MUST-1): the public-data sentence says a quarter of AF periods fell at night and 51 of 64 vs 64 of 67; 'missed about a quarter' nowhere", iw.contains("only about a quarter of atrial fibrillation periods fell between midnight and 6 am, and a sleep-only check alerted on 51 of 64 recordings with atrial fibrillation against 64 of 67 with awake checks")
                && !iw.contains("missed about a quarter") && !iw.contains("missed 23 %"));
        T.ok("the status line carries the confirmation words (confirmText148)", iw.contains("String conf148 = confirmText148(c);") && iw.contains("\" irregular\" + conf148"));
        // was: T.ok("night rule 16 / rest rule 6 unchanged", DayLog.NIGHT_RULE == 16 && RhythmData.REST_RULE == 6);      // 0.149.0 R (was)
        T.ok("night rule 18 / rest rule 8 (0.150.0 M1)", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.ok("night rule 17 / rest rule 7 (0.149.0 R)", DayLog.NIGHT_RULE == 17 && RhythmData.REST_RULE == 7);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        System.exit(T.done());
    }
    static String noWas(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (!l.contains("// was: ")) b.append(l).append('\n'); return b.toString(); }
}
