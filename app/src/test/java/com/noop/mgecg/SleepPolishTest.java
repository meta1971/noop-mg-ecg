package com.noop.mgecg;

// FILE VERSION 0.144.0 (17 Dec 2026): (RULE16, TEXTS, REVIEWFIX) pins renewed on purpose: DayLog.NIGHT_RULE 16 (RULE16); SETTLE_NOTE 'at least 10.5 minutes' (TEXTS) and describe()'s 'at least 10.5 min' (REVIEWFIX); DayLog is read through UpdateCheckTest.un144 for the rule-14 check. Every SHA pin stands (un142 calls un144 first).
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141: sources() takes the REVIEWFIX lines out first (NightBreathFuseTest.unrf, then unv2, then unpolish), so every
// before-hash stands except DayBreath.java's, renewed on purpose (d4660d22... -> cf2ce196...): DayBreath was edited directly by REVIEWFIX (never released: F1 HOW day / live
// lines, F2 sub-line labels, N2 today = stretches that end after midnight, N3 night line, N5 calendar 'yesterday'). (C) also pins N10: SETTLE_WHY says 'mostly very early or very
// late', not 'nearly always'. (E) the Breathing dialog check reads the code as it runs (REVIEWFIX was-lines out) and wants DayBreath.LONDON (N5; was java.util.TimeZone.getDefault()).
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) pins renewed on purpose: BreathEst.java (est2's additions, copied in by the lead: 8f6877ec... -> 10e71a1d...), DayLog.java
// (NIGHT_RULE 15: 915464655d... -> d0eaaa4cecaef1bbd4041fe33387cf2d751cd88973e1e14626a82fed6caf04e9; NightBreathFuseTest.unv2 strips it back to 915464655d...), DayBreath.java's before-SLEEPPOLISH hash (DayBreath rewritten by BREATHV2:
// e81bef76... -> d4660d224e90cced2fe064340e62c9b7f4b000a126f5998548bc7b59eb644f4c = the BREATHV2 file without its BREATHV2 FILE VERSION line and the SLEEPPOLISH lines), DayLog.NIGHT_RULE 14 -> 15; sources() strips the BREATHV2 lines first (NightBreathFuseTest.unv2) so
// every other before-hash stands; (E) the Breathing dialog's night wrist line and Recovery's WATCH carry rule 15's checks (SleepNight.BR_WRIST_CHECK / BR_NIGHT_CHECK) in place of
// 83 % / 95 %; (F) the chart is checked against rule 15's optical f^2 windows (written here) in place of 0.140.0's breathing(). Nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): NEW. The 0.141.0 SLEEPPOLISH items of the 15 Dec sleep audit (owner: 'Sleep analysis is so important in our apk'): (A) the settle wording,
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
// (B) Rest's first / last 3 h HRV by the night value's rule, (C) Recovery v2's HR settling at weight 0, (D) breathing's own quality rule, (E) the night breathing source words,
// (F) the chart's breathing from asleep seconds only, (G) the candidate night-HRV line on the Night HRV check card; and the sources (every change tagged: stripping the tagged lines
// and blocks and restoring the was-lines gives each file as it was before this build, byte for byte).
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

/** SLEEPPOLISH (0.141.0). Synthetic nights and hand-made inputs only (rule checks, not measurements). unpolish() is the strip-back the other suites call first
 *  (NightBreathFuseTest, SleepNightSplitTest), as SleepNightSplitTest calls NightBreathFuseTest.unfuse. */
public final class SleepPolishTest {
    private SleepPolishTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final String TAG = "0.141.0 SLEEPPOLISH";
    static final String WAS = "      // " + TAG + " (was)";
    static final long BED = 1797030000L;      // a December 2026 night; nothing here reads a clock or a zone

    /** SHA-256 of each file this build changes, as it was before (the merged 0.141.0 tree: BreathEst, night fusion, day and live breathing; BreathEstTest; 50 suites). */
    static final String[][] BEFORE = {
        { "SleepNight.java", "c64d0cd8b688f21db19d283e57f60acc516fc909080ca13c17c96c2ea7f24035" },
        { "HealthActivity.java", "16274d5c564257944312fd22e42e7e793c56d565a72a1bcb08b43441799e69dd" },
        { "RecoveryV2.java", "57ddd488c3f54d23e19c512a5f3a38cdff824399d658e44abece197ec00c985d" },
        { "NightHrvCheck.java", "0f6a6635c65c59b02ae90d6d0d70981943ae0136f1f665207f20f8b51ffcb41e" },
        { "TodayModel.java", "eec45dad84ad94418f1e15b12d9e6c2e20b63bcd87a65f944001667fb5041aba" },
        { "HealthModel.java", "643cc5fe634368464cd2d88255909fca4221c601f013655f9d8ec58631110950" },
        { "TodayActivity.java", "a632939a220e44e5b45435a5e3864f811aa0171a7a01631929760fbe55c41b8c" },
        { "SleepArch.java", "820fe1b017ec4746122031cecd8b8ffbffbfa5932ec91b275b71da2d3ab0bd08" },
        { "Explain.java", "0b6fe1578cafdc4cd5ae04d74b3b227983f0679320da58dd21bfbe8e71802ab7" },
        { "RingMeaning.java", "8ee938653fa7d0a253b718eddf92017f2194146eef1a2f98a596b8dcd6e38bcc" },
        { "DayBreath.java", "cf2ce196f3b4aea0f4f9631192680a8cc299269b4993741bcb45fcd8834fce25" },      // 0.141.0 REVIEWFIX: renewed on purpose (was d4660d224e90cced2fe064340e62c9b7f4b000a126f5998548bc7b59eb644f4c): DayBreath edited directly by REVIEWFIX (F1, F2, N2, N3, N5; never released); this = the file without its REVIEWFIX FILE VERSION lines (unrf), its BREATHV2 FILE VERSION line (unv2) and the SLEEPPOLISH lines. Before: 0.141.0 BREATHV2: renewed on purpose (was e81bef76...): DayBreath rewritten (2-minute fusion windows); this = the BREATHV2 file without its BREATHV2 FILE VERSION line (unv2) and the SLEEPPOLISH lines
        { "Trends.java", "327af1ae5dea06796d1e69ec736ca7d83e936ad6aa4a0b7a8d09ae426705da59" },
    };
    /** Files this build must not change (stored formats, exports, the estimator, the chart view), SHA-256 as before it. */
    static final String[][] UNTOUCHED = {
        { "DayLog.java", "d0eaaa4cecaef1bbd4041fe33387cf2d751cd88973e1e14626a82fed6caf04e9" },      // 0.141.0 BREATHV2: renewed on purpose (was 915464655d...): NIGHT_RULE 15 only (NightBreathFuseTest.unv2 strips it back to 915464655d...)
        { "SummaryExport.java", "eacecf4f56c1fcf9da94fa41500409a228e989a9cb09dd0bc314b4f8aa001cf9" },
        { "ExportCatalog.java", "3fe691edcb747ad849f5bab4844431d4c21ad67a197581dc0a01ac31d1d3a220" },
        { "BreathEst.java", "10e71a1dd4ba867ed8fed17143b2d96cbbbe7f40df3a988c343e243e813c99f2" },      // 0.141.0 BREATHV2: renewed on purpose (was 8f6877ec...): est2's additions only (0 lines removed), copied in by the lead
        { "SleepChartView.java", "3886117229bdd61c3d9670abcf08b1423e6671b26e1f2bf3e6a1a636aff6903d" },
        { "NightHrvCard.java", "863d913d3ca216795223a40c92a3395355b7b13e2c636f3bb5f0813e578e5619" },
        { "AlertWatch.java", "ad3a78497d4b67a12b4c5fc39dd3c594c754ccd78832af3f6aca0c29a42e0b50" },
    };

    public static void main(String[] args) throws Exception {
        T.suite("SleepPolishTest");
        settleWords();
        hrv3h();
        weights();
        breathQuality();
        brShareRule();
        sourceWords();
        chartAsleepOnly();
        candidate();
        sources();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ the strip-back
    /** The file with every line tagged TAG and every TAG begin..end block taken out, and each was-line ('<indent>// was: <old line>      // TAG (was)') turned back into the old line. */
    static String unpolish(String src) {
        String[] ln = src.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        for (String s : ln) {
            String keep = null;
            if (s.contains("// " + TAG + " begin")) in = true;
            else if (s.contains("// " + TAG + " end")) in = false;
            else if (in) { }
            else if (s.endsWith(WAS) && s.contains("// was: ")) { int w = s.indexOf("// was: "); keep = s.substring(0, w) + s.substring(w + 8, s.length() - WAS.length()); }
            else if (!s.contains(TAG)) keep = s;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }

    /** The file as it runs now: the was-lines (comments) left out. */
    static String current(String src) {
        StringBuilder o = new StringBuilder();
        for (String s : src.split("\n", -1)) if (!(s.endsWith(WAS) && s.contains("// was: "))) o.append(s).append('\n');
        return o.toString();
    }

    static String sha(String s) throws Exception {
        StringBuilder b = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))) b.append(String.format("%02x", x & 255)); return b.toString();
    }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    // ------------------------------------------------------------------ synthetic R18 nights
    /** One beat list into records: beat i ends at t (first at 0.37 s), value v[i] ms; record second k carries the beats ending in it (at most 4), state st[k], gate-ok gate[k],
     *  heart rate hr[k], byte 63 b63[k]; gravity NaN (no wrist estimate) unless grav. Records start at t0. */
    static List<byte[]> records(long t0, int secs, int[] st, boolean[] gate, int[] hr, int[] b63, double[] v, int nb) {
        List<List<Integer>> per = new ArrayList<>(); for (int i = 0; i < secs; i++) per.add(new ArrayList<Integer>());
        double t = 0.37;
        for (int i = 0; i < nb; i++) { t += v[i] / 1000.0; if (t >= secs) break; int k = (int) t; if (per.get(k).size() < 4) per.get(k).add((int) Math.round(v[i])); }
        List<byte[]> recs = new ArrayList<>();
        for (int k = 0; k < secs; k++) recs.add(NightBreathFuseTest.rec(t0 + k, st[k], hr[k], b63[k], gate[k], per.get(k), Float.NaN, Float.NaN, Float.NaN));
        return recs;
    }

    static long[] tsOf(List<byte[]> recs) { long[] ts = new long[recs.size()]; for (int i = 0; i < ts.length; i++) ts[i] = R18Codec.ts(recs.get(i)); return ts; }

    // ------------------------------------------------------------------ (A) the settle wording
    static void settleWords() throws Exception {
        T.eq("A: label", "Still before sleep was called", SleepNight.SETTLE_LABEL);
        T.eq("A: short label (tight rows)", "Still before sleep", SleepNight.SETTLE_SHORT);
        T.eq("A: the one-line note (0.144.0 TEXTS: renewed on purpose, 'about 10' -> 'at least 10.5' minutes: the strap's 21-tick wait)", "The strap waits at least 10.5 minutes of stillness before it calls sleep, so this is not how fast you fell asleep.", SleepNight.SETTLE_NOTE);
        SleepNight.Night m = new SleepNight.Night(); m.settleMin = 10.5;
        T.eq("A: settleText 10.5 min -> '11 min' (value unchanged, rounded as before)", "11 min", SleepNight.settleText(m));
        T.eq("A: settleText without a night", "—", SleepNight.settleText(null));
        // analyse(): state 1 for 630 s (the strap's wait), then 3 h of state 2: settleMin = 10.5, the SLEEP REPORT words it
        int pre = 600, wait = 630, sleep = 10800, post = 600, all = pre + wait + sleep + post;
        int[] st = new int[all], hr = new int[all], b63 = new int[all]; boolean[] gate = new boolean[all];
        for (int k = 0; k < all; k++) { boolean a = k >= pre + wait && k < pre + wait + sleep; st[k] = a ? 2 : k >= pre && k < pre + wait ? 1 : 0; hr[k] = a ? 55 : 70; b63[k] = st[k] == 0 ? 1 : 0; gate[k] = true; }
        double[] v = new double[all + 10]; for (int i = 0; i < v.length; i++) v[i] = i % 2 == 0 ? 1010 : 990;
        SleepNight.Night n = SleepNight.analyse(records(BED - pre, all, st, gate, hr, b63, v, v.length));
        T.ok("A: a night", n != null);
        if (n == null) return;
        T.near("A: settleMin = the state-1 wait (630 s)", 10.5, n.settleMin, 1e-9);
        String d = SleepNight.describe(n, NightBreathFuseTest.fmt("EEE d MMM HH:mm"), NightBreathFuseTest.fmt("HH:mm"));
        T.ok("A: SLEEP REPORT: 'still 11 min before the strap called sleep (it waits at least 10.5 min of stillness; not how fast you fell asleep)' (0.144.0 REVIEWFIX: renewed on purpose, 'about 10' -> 'at least 10.5', as SETTLE_NOTE)",
                d.contains("still 11 min before the strap called sleep (it waits at least 10.5 min of stillness; not how fast you fell asleep)"));      // 0.144.0 REVIEWFIX: renewed on purpose
        T.ok("A: SLEEP REPORT: no 'settled in'", !d.contains("settled in") && !d.contains("settle-in"));
        SleepNight.Night p = new SleepNight.Night(); p.bedTs = BED; p.endTs = BED + 3600; p.tibH = 1; p.tstH = 1; p.effPct = 100; p.settleMin = 4; p.partialStart = true;
        String dp = SleepNight.describe(p, NightBreathFuseTest.fmt("EEE d MMM HH:mm"), NightBreathFuseTest.fmt("HH:mm"));
        T.ok("A: SLEEP REPORT, log starting in sleep: 'time still before sleep not known'", dp.contains("time still before sleep not known"));
        // every screen that named it
        String ha = current(T.text(SRC + "HealthActivity.java")), ta = current(T.text(SRC + "TodayActivity.java")), sa = current(T.text(SRC + "SleepArch.java")), sn = current(T.text(SRC + "SleepNight.java"));
        T.ok("A: no 'Time to settle' / 'Settled after' / '(settling N min)' left on a screen", !ha.contains("\"Time to settle\"") && !ha.contains("\"Settled after\"") && !ha.contains("\"  (settling \""));
        String fs = RingMeaningTest.method(ha, "private void fillSleep(LinearLayout c,"), fr = RingMeaningTest.method(ha, "private void fillRecovery(LinearLayout c, TodayModel.Day day)");
        T.ok("A: Sleep ring page: the label and the note", fs.contains("kv(c, SleepNight.SETTLE_LABEL, SleepNight.settleText(n)); note(c, SleepNight.SETTLE_NOTE);"));
        T.ok("A: Sleep ring page, no mask: '(12 min of it still before sleep was called)'", fs.contains("\"  (\" + SleepNight.settleText(n) + \" of it still before sleep was called)\""));
        T.ok("A: Recovery v1 page: the label and the note", fr.contains("{ kv(c, SleepNight.SETTLE_LABEL, SleepNight.settleText(n)); note(c, SleepNight.SETTLE_NOTE); }"));
        T.ok("A: the old Today screen: tile 'STILL BEFORE SLEEP' and the note", !ta.contains("\"SETTLED IN\"") && ta.contains("SleepNight.SETTLE_SHORT.toUpperCase(Locale.UK)") && ta.contains("c.addView(tv(SleepNight.SETTLE_NOTE, 11, DIM, false)"));
        T.ok("A: sleep architecture screen: 'still before sleep min' and the alcohol note", !sa.contains("| settle min |") && sa.contains("| still before sleep min |") && sa.contains("still before sleep %s min")
                && sa.contains("not how fast you fell asleep, so it cannot show the shorter time to fall asleep"));
        T.ok("A: SleepNight's report: no old words", !sn.contains("\"settled in %.0f min\"") && !sn.contains("\"settle-in not known\""));
        T.eq("A: the export's night columns unchanged (no settle column)", "night_ending,bed_local,wake_local,bed_unix,wake_unix,asleep_h,in_bed_h,efficiency_pct,lowest5_hr,mean_hr,"
                + "rmssd_optical_ms,skin_c,breathing_per_min,restless_spells,spo2_windows,spo2_median,spo2_min,spo2_max,stage_wake_min,"
                + "stage_light_min,stage_deep_min,stage_rem_min,solid_bins,bins_total,logged_h,source_pull,waso_min,woke_5min,sure_wake_min," + SummaryExport.Rows.OLD_RHR_COL, SummaryExport.Rows.NIGHTS_HEADER);
    }

    // ------------------------------------------------------------------ (B) Rest's first / last 3 h HRV = the night value's rule
    static void hrv3h() throws Exception {
        // a short night (in bed under 3 h): both 3-h spans cover the whole night, so both figures must equal the night value exactly
        int pre = 600, sleep = 7200, post = 600, all = pre + sleep + post;
        int[] st = new int[all], hr = new int[all], b63 = new int[all]; boolean[] gate = new boolean[all];
        for (int k = 0; k < all; k++) { boolean a = k >= pre && k < pre + sleep; st[k] = a ? 2 : 0; hr[k] = a ? 55 : 70; b63[k] = a ? 0 : 1; gate[k] = true; }
        Random r = new Random(166);
        double[] v = new double[all + 10]; for (int i = 0; i < v.length; i++) v[i] = 1000 + 25 * r.nextGaussian();
        SleepNight.Night s = SleepNight.analyse(records(BED - pre, all, st, gate, hr, b63, v, v.length));
        T.ok("B: short night analysed (in bed under 3 h)", s != null && s.tibH < 3);
        if (s != null) {
            T.ok("B: short night: night value present", !Double.isNaN(s.rmssd));
            T.eq("B: short night: first 3 h = the night value, exactly (one rule)", s.rmssd, s.rmFirst3);
            T.eq("B: short night: last 3 h = the night value, exactly", s.rmssd, s.rmLast3);
        }
        // a 7-h night: successive differences of 20 ms in the first 3.5 h, 40 ms after; the first 3 h read 20, the last 3 h 40, both by SleepNight.rmssd on the gated intervals
        sleep = 25200; all = pre + sleep + post;
        st = new int[all]; hr = new int[all]; b63 = new int[all]; gate = new boolean[all];
        for (int k = 0; k < all; k++) { boolean a = k >= pre && k < pre + sleep; st[k] = a ? 2 : 0; hr[k] = a ? 55 : 70; b63[k] = a ? 0 : 1; gate[k] = true; }
        v = new double[all + 10];
        double t = 0.37; for (int i = 0; i < v.length; i++) { boolean late = t >= pre + 12600; v[i] = i % 2 == 0 ? (late ? 1020 : 1010) : (late ? 980 : 990); t += v[i] / 1000.0; }
        List<byte[]> recs = records(BED - pre, all, st, gate, hr, b63, v, v.length);
        SleepNight.Night n = SleepNight.analyse(recs);
        T.ok("B: 7-h night analysed", n != null && n.tibH > 6.9);
        if (n == null) return;
        T.near("B: first 3 h = the planted 20 ms (night rule)", 20.0, n.rmFirst3, 1e-9);
        T.near("B: last 3 h = the planted 40 ms (night rule)", 40.0, n.rmLast3, 1e-9);
        long[] ts = tsOf(recs); int bed = -1, end = -1; for (int i = 0; i < ts.length; i++) { if (ts[i] == n.bedTs) bed = i; if (ts[i] == n.endTs) end = i; }
        List<double[]> g = SleepNight.rrWords(recs, ts, bed, end, true), a3 = new ArrayList<>(), z3 = new ArrayList<>();
        for (double[] e : g) { if (e[0] < n.bedTs + 10800) a3.add(e); if (e[0] >= n.endTs - 10800) z3.add(e); }
        T.eq("B: first 3 h = SleepNight.rmssd(gated intervals of [bed, bed + 3 h), 100)", SleepNight.rmssd(a3, 0, a3.size(), 100), n.rmFirst3);
        T.eq("B: last 3 h = SleepNight.rmssd(gated intervals of [end - 3 h, end], 100)", SleepNight.rmssd(z3, 0, z3.size(), 100), n.rmLast3);
        T.eq("B: rmssdSpan over the whole night = the night value", n.rmssd, SleepNight.rmssdSpan(g, n.bedTs, n.endTs + 1));
        T.ok("B: the night value sits between the two halves (one scale)", n.rmssd > n.rmFirst3 && n.rmssd < n.rmLast3);
        T.ok("B: rmssdSpan: too few intervals -> NaN", Double.isNaN(SleepNight.rmssdSpan(g, n.bedTs, n.bedTs + 60)));
        for (String f : new String[] {"DayLog.java", "SummaryExport.java", "ExportCatalog.java", "TodayModel.java"})
            T.ok("B: " + f + " neither stores nor exports the 3-h HRV", !T.text(SRC + f).contains("rmFirst3") && !T.text(SRC + f).contains("rmLast3"));
    }

    // ------------------------------------------------------------------ (C) Recovery v2: HR settling at weight 0
    static void weights() throws Exception {
        double[] old = { 0.35, 0.25, 0.15, 0.10, 0.10 };
        double w = 0; for (int p = 0; p < RecoveryV2.N_COUNTED; p++) w += RecoveryV2.WEIGHT[p];
        T.near("C: the counted weights sum to 1", 1.0, w, 1e-12);
        T.eq("C: HR settling weight 0", 0.0, RecoveryV2.WEIGHT[RecoveryV2.SETTLE]);
        for (int p = 0; p < 5; p++) T.near("C: part " + p + " = its 0.123.0 weight / 0.95 (same proportions)", old[p] / 0.95, RecoveryV2.WEIGHT[p], 1e-15);
        for (int p = 1; p < 5; p++) T.near("C: part " + p + " against HRV, the 0.123.0 ratio", old[p] / old[0], RecoveryV2.WEIGHT[p] / RecoveryV2.WEIGHT[RecoveryV2.HRV], 1e-12);
        T.ok("C: counts(): the five carry weight, HR settling and the context parts do not", RecoveryV2.counts(RecoveryV2.HRV) && RecoveryV2.counts(RecoveryV2.SKIN) && !RecoveryV2.counts(RecoveryV2.SETTLE)
                && !RecoveryV2.counts(RecoveryV2.SPO2) && !RecoveryV2.counts(-1) && !RecoveryV2.counts(RecoveryV2.N_PARTS));
        List<RecoveryV2.Night> base = RecoveryV2Test.earlier(30, 7);
        RecoveryV2.Result mid = RecoveryV2.compute(RecoveryV2Test.typical(), base);
        RecoveryV2.Part se = mid.parts[RecoveryV2.SETTLE];
        T.ok("C: HR settling is worked out (shown) but not counted", mid.scored() && !Double.isNaN(se.score) && !se.counted && se.weight == 0 && se.contrib == 0);
        double num = 0, den = 0; int counted = 0;
        for (int p = 0; p < 5; p++) { RecoveryV2.Part P = mid.parts[p]; if (P.ok()) { num += old[p] * P.score; den += old[p]; } if (P.counted) counted++; }
        T.eq("C: five parts counted", 5, counted);
        T.near("C: score = the 0.123.0 weights over the five, HR settling left out (written a second way)", Math.max(1, Math.min(99, num / den)), mid.score, 1e-9);
        RecoveryV2.Night early = RecoveryV2Test.typical(), late = RecoveryV2Test.typical(); early.settle = 5; late.settle = 95;
        RecoveryV2.Result re = RecoveryV2.compute(early, base), rl = RecoveryV2.compute(late, base);
        T.ok("C: the settling part itself flips (" + Math.round(re.parts[RecoveryV2.SETTLE].score) + " vs " + Math.round(rl.parts[RecoveryV2.SETTLE].score) + ")", re.parts[RecoveryV2.SETTLE].score > 85 && rl.parts[RecoveryV2.SETTLE].score < 15);
        T.eq("C: ... and the score does not move", re.score, rl.score);
        T.ok("C: its line says 'not counted', no points", RecoveryV2.line(se).contains(", not counted") && !RecoveryV2.line(se).contains("points"));
        T.eq("C: the meaning card's weights", "HRV 37 %, sleeping heart rate 26 %, time asleep 16 %, breathing 11 %, skin temperature 11 %; settling shown, not counted", RingMeaning.recWeights());
        String[][] ex = Explain.recoveryV2(); String parts = "", shown = "", what = "";
        for (String[] row : ex) { if (row[0].equals("THE PARTS")) parts = row[1]; if (row[0].equals("SHOWN, NOT COUNTED")) shown = row[1]; if (row[0].equals(ex[0][0])) what = row[1]; }
        T.ok("C: Explain: THE PARTS from the weights, settling shown with no weight",
                parts.startsWith("Heart rate variability 37 %, sleeping heart rate (the lowest 5 minutes asleep) 26 %, time asleep 16 %, breathing 11 %, skin temperature 11 % (rounded;") && parts.contains("shown with no weight since 0.141.0"));
        T.ok("C: Explain: SHOWN, NOT COUNTED starts with the settling", shown.startsWith("How early in the night the heart rate settled, blood oxygen") && shown.contains("1 to 2 bpm"));
        T.ok("C: Explain: five counted things", what.contains("five things the strap measures") && !what.contains("six things"));
        for (String[] row : ex) T.ok("C: Explain: no 'THE SIX PARTS' row", !row[0].equals("THE SIX PARTS"));
        T.ok("C: the 'why' sentence says 'mostly' very early or very late (0.141.0 REVIEWFIX N10: 85 % of the 74 nights at the ends, not 'nearly always')", RecoveryV2.SETTLE_WHY.contains("on 74 nights it was mostly very early or very late, and a 1 to 2 bpm difference") && !RecoveryV2.SETTLE_WHY.contains("nearly always"));
        T.ok("C: the page's 'why' sentence", RecoveryV2.SETTLE_WHY.contains("1 to 2 bpm") && RecoveryV2.SETTLE_WHY.contains("Shown, not counted since 0.141.0") && RecoveryV2.notCountedText().startsWith("Shown for context with no weight: how early in the night the heart rate settled"));
        String ha = T.text(SRC + "HealthActivity.java"), v2 = current(RingMeaningTest.method(ha, "private void fillRecoveryV2(LinearLayout c,"));
        T.ok("C: Recovery page: part by part skips weight-0 parts; SHOWN, NOT COUNTED lists every part with no weight, settling first with its why",
                v2.contains("if (!RecoveryV2.counts(p)) continue;") && v2.contains("for (int p = 0; p < RecoveryV2.N_PARTS; p++) {") && v2.contains("if (RecoveryV2.counts(p)) continue;")
                && v2.contains("if (p == RecoveryV2.SETTLE) note(c, RecoveryV2.SETTLE_WHY);") && v2.contains("note(c, RecoveryV2.notCountedText() + \" Quality: \" + RecoveryV2.qualityText());"));
        T.ok("C: no screen lists 'how early the heart rate settled' as counted", !current(T.text(SRC + "TodayActivity.java")).contains("skin temperature and how early the heart rate settled")
                && !current(ha).contains("skin temperature and how early the heart rate settles, each against"));
    }

    // ------------------------------------------------------------------ (D) breathing's quality rule
    static RecoveryV2.Result withShare(double share, double cover) {
        RecoveryV2.Night n = RecoveryV2Test.typical(); n.brShare = share; n.cover = cover;
        return RecoveryV2.compute(n, RecoveryV2Test.earlier(30, 7));
    }
    static double wFull() { return RecoveryV2.WEIGHT[RecoveryV2.BREATH]; }
    static double wHalf() { double h = 0.5 * RecoveryV2.WEIGHT[RecoveryV2.BREATH]; return h / (1.0 - RecoveryV2.WEIGHT[RecoveryV2.BREATH] + h); }

    static void breathQuality() throws Exception {
        T.eq("D: full weight from 0.50", 0.50, RecoveryV2.BR_SHARE_FULL);
        T.eq("D: left out under 0.30", 0.30, RecoveryV2.BR_SHARE_HALF);
        RecoveryV2.Result r;
        r = withShare(1.0, 90); T.ok("D: share 1.00: full weight, sure", r.parts[RecoveryV2.BREATH].counted && r.parts[RecoveryV2.BREATH].sure); T.near("D: share 1.00 weight", wFull(), r.parts[RecoveryV2.BREATH].weight, 1e-12);
        r = withShare(0.50, 90); T.ok("D: share 0.50 (edge): full weight, sure", r.parts[RecoveryV2.BREATH].counted && r.parts[RecoveryV2.BREATH].sure); T.near("D: share 0.50 weight", wFull(), r.parts[RecoveryV2.BREATH].weight, 1e-12);
        r = withShare(0.4999, 90); RecoveryV2.Part b = r.parts[RecoveryV2.BREATH];
        T.ok("D: share 0.4999: half, striped", b.counted && !b.sure); T.near("D: share 0.4999 weight = half", wHalf(), b.weight, 1e-12);
        T.eq("D: share 0.4999: note", "counts half: a breathing value in 49 % of the 5-minute stretches asleep (under 50 %)", b.note);
        r = withShare(0.30, 90); b = r.parts[RecoveryV2.BREATH]; T.ok("D: share 0.30 (edge): half, striped", b.counted && !b.sure); T.near("D: share 0.30 weight = half", wHalf(), b.weight, 1e-12);
        r = withShare(0.2999, 90); b = r.parts[RecoveryV2.BREATH];
        T.ok("D: share 0.2999: left out, still scored", r.scored() && !b.counted && Double.isNaN(b.value));
        T.eq("D: share 0.2999: note", "left out: a breathing value in 29 % of the 5-minute stretches asleep (under 30 %)", b.note);
        r = withShare(0.0, 90); T.ok("D: share 0: left out", !r.parts[RecoveryV2.BREATH].counted && r.scored());
        // breathing's rule and HRV's are separate now
        r = withShare(0.8, 60); T.ok("D: beats on 60 %, share 0.8: HRV half and striped, breathing full and sure", !r.parts[RecoveryV2.HRV].sure && r.parts[RecoveryV2.BREATH].sure && r.parts[RecoveryV2.BREATH].counted);
        T.ok("D: ... the HRV note is the beat rule's", r.parts[RecoveryV2.HRV].note.equals("counts half: beats on 60 % of the night"));
        r = withShare(0.4, 95); T.ok("D: beats on 95 %, share 0.4: HRV full, breathing half", r.parts[RecoveryV2.HRV].sure && !r.parts[RecoveryV2.BREATH].sure && r.parts[RecoveryV2.BREATH].counted);
        r = withShare(0.1, 95); T.ok("D: beats on 95 %, share 0.1: breathing left out, scored on the rest", r.scored() && !r.parts[RecoveryV2.BREATH].counted && r.parts[RecoveryV2.HRV].counted);
        // a night without the share (read back from storage): the 0.123.0 beat rule, as before
        r = withShare(Double.NaN, 90); T.ok("D: no share, beats 90 %: full", r.parts[RecoveryV2.BREATH].sure && r.parts[RecoveryV2.BREATH].counted); T.near("D: no share, beats 90 % weight", wFull(), r.parts[RecoveryV2.BREATH].weight, 1e-12);
        r = withShare(Double.NaN, 60); b = r.parts[RecoveryV2.BREATH];
        T.ok("D: no share, beats 60 %: breathing half (the beat rule)", b.counted && !b.sure && b.note.equals("counts half: beats on 60 % of the night"));
        r = withShare(Double.NaN, 40);
        T.ok("D: no share, beats 40 %: HRV and breathing left out (no score), the beat rule's note", !r.scored() && r.parts[RecoveryV2.BREATH].note.equals("left out: beats on 40 % of the night (under 50 %)"));
        r = withShare(Double.NaN, Double.NaN); T.ok("D: nothing known: no quality rule (as before)", r.parts[RecoveryV2.BREATH].sure && r.parts[RecoveryV2.BREATH].counted);
        // the usual band: which earlier nights may stand in breathing's usual
        RecoveryV2.Night e = RecoveryV2Test.typical();
        e.brShare = 0.2; e.cover = 95; T.ok("D: usual: share 0.2 -> not in breathing's usual", !RecoveryV2.usable(RecoveryV2.BREATH, e) && RecoveryV2.usable(RecoveryV2.HRV, e));
        e.brShare = 0.3; T.ok("D: usual: share 0.3 -> in", RecoveryV2.usable(RecoveryV2.BREATH, e));
        e.brShare = 0.8; e.cover = 40; T.ok("D: usual: share 0.8, beats 40 % -> breathing in, HRV out", RecoveryV2.usable(RecoveryV2.BREATH, e) && !RecoveryV2.usable(RecoveryV2.HRV, e) && !RecoveryV2.usable(RecoveryV2.HRV7, e));
        e.brShare = Double.NaN; e.cover = 40; T.ok("D: usual: no share, beats 40 % -> out (the beat rule)", !RecoveryV2.usable(RecoveryV2.BREATH, e));
        e.cover = 50; T.ok("D: usual: no share, beats 50 % -> in", RecoveryV2.usable(RecoveryV2.BREATH, e));
        T.ok("D: the words", RecoveryV2.qualityText().contains("under 50 % it counts half, under 30 % it is left out (limits chosen for 0.141.0, not measured)") && RecoveryV2.qualityText().contains("under 70 %")
                && RecoveryV2.qualityText().contains("follows the beat rule"));
        String q = ""; for (String[] row : Explain.recoveryV2()) if (row[0].equals("QUALITY")) q = row[1];
        T.ok("D: Explain QUALITY carries the rule", q.contains(RecoveryV2.qualityText()) && q.contains("your nights 82 to 88 %"));
        T.ok("D: the ring card's stripe words", RingMeaning.recovery30(new ArrayList<RecoveryV2.RingNight>(), 30).get(7).text.contains("Striped = less certain (part of the night missing, beats on under 70 % of it, or B with breathing found in under 50 % of it)."));
        T.ok("D: RecoveryV2.of carries the share", RecoveryV2.of(statWithShare(0.62)).brShare == 0.62 && Double.isNaN(RecoveryV2.of(new TodayModel.NightStat()).brShare));
    }
    static TodayModel.NightStat statWithShare(double s) { TodayModel.NightStat t = new TodayModel.NightStat(); t.brShare = s; return t; }

    // ------------------------------------------------------------------ (D) the share itself (SleepNight.brShare)
    static BreathEst.Est est(long s, int src, boolean clear, double perMin) { BreathEst.Est e = new BreathEst.Est(); e.start = s; e.src = src; e.clear = clear; e.perMin = perMin; e.ratio = clear ? 9 : 2; return e; }

    static void brShareRule() throws Exception {
        T.eq("D: an asleep window has at least 240 asleep seconds (80 %)", 240, SleepNight.BR_ASLEEP_S);
        SleepNight.Night n = new SleepNight.Night();
        n.bedTs = BED; n.endTs = BED + 10 * 300 - 1;
        n.mark = new byte[10 * 300 + SleepNight.TAIL_S];
        Arrays.fill(n.mark, 0, 10 * 300, SleepNight.M_ASLEEP);
        for (int o = 9 * 300; o < 9 * 300 + 100; o++) n.mark[o] = SleepNight.M_AWAKE;          // window 9: 200 asleep seconds, not an asleep window
        for (int o = 8 * 300; o < 8 * 300 + 60; o++) n.mark[o] = SleepNight.M_SURE_WAKE;       // window 8: exactly 240 asleep seconds, an asleep window
        for (int o = 7 * 300; o < 7 * 300 + 61; o++) n.mark[o] = SleepNight.M_NONE;            // window 7: 239, not one
        long s = BED;
        n.brAll.add(est(s, 0, true, 12)); n.brAll.add(est(s + 300, 0, true, 12)); n.brAll.add(est(s + 600, 0, true, 12));
        n.brAll.add(est(s + 900, 1, true, 11)); n.brAll.add(est(s + 1200, 1, true, 11));
        n.brAll.add(est(s + 1500, 0, false, 15)); n.brAll.add(est(s + 1500, 1, true, 11));       // optical not clear, wrist clear: counts (wrist)
        n.brAll.add(est(s + 1800, 0, false, 15)); n.brAll.add(est(s + 1800, 1, false, 9));       // neither clear: no value
        n.brAll.add(est(s + 2100, 0, true, 12));                                                 // window 7: a value, but not an asleep window
        n.brAll.add(est(s + 2400, 1, true, 11));                                                 // window 8: a value in an asleep window (240 s)
        n.brAll.add(est(s + 2700, 0, true, 12));                                                 // window 9: a value, not an asleep window
        T.eq("D: asleep windows (0-6 and 8; 7 has 239 asleep seconds, 9 has 200)", 8, SleepNight.brAsleepWindows(n));
        T.eq("D: share = 7 counted asleep windows of 8", 7.0 / 8.0, SleepNight.brShare(n));
        n.mark = new byte[0];
        T.ok("D: no mask: no share", Double.isNaN(SleepNight.brShare(n)) && SleepNight.brAsleepWindows(n) == 0);
        T.ok("D: no night: no share", Double.isNaN(SleepNight.brShare(null)));
        // on a night from analyse(): latestStat carries it, statOf (the stored nights' path) never does
        int pre = 600, sleep = 10800, post = 600, all = pre + sleep + post;
        int[] st = new int[all], hr = new int[all], b63 = new int[all]; boolean[] gate = new boolean[all];
        for (int k = 0; k < all; k++) { boolean a = k >= pre && k < pre + sleep; st[k] = a ? 2 : 0; hr[k] = a ? 55 : 70; b63[k] = a ? 0 : 1; gate[k] = a && k < pre + sleep / 2; }
        double[] v = new double[all + 10]; double t = 0.37; for (int i = 0; i < v.length; i++) { v[i] = 1000 + 60 * Math.sin(2 * Math.PI * 0.2 * t); t += v[i] / 1000.0; }
        SleepNight.Night m = SleepNight.analyse(records(BED - pre, all, st, gate, hr, b63, v, v.length));
        T.ok("D: e2e night", m != null);
        if (m == null) return;
        double sh = SleepNight.brShare(m);
        T.ok("D: e2e: beats in the first half only, no wrist: share about one half (" + sh + ")", sh > 0.45 && sh < 0.55);
        T.eq("D: e2e: share = counted optical windows (asleep) / asleep windows", (double) m.brOpticalWindows / SleepNight.brAsleepWindows(m), sh);
        T.eq("D: latestStat carries the share", sh, TodayModel.latestStat(m, m.spo2).brShare);
        System.out.println(String.format(java.util.Locale.UK, "  breathing share: %d optical windows of %d asleep windows = %.3f (beats in the first half of the night only)", m.brOpticalWindows, SleepNight.brAsleepWindows(m), sh));
        T.ok("D: statOf (stored nights) leaves it unknown", Double.isNaN(TodayModel.statOf(m, m.spo2).brShare));
        for (String f : new String[] {"DayLog.java", "SummaryExport.java", "ExportCatalog.java"}) T.ok("D: " + f + " neither stores nor exports the share", !T.text(SRC + f).contains("brShare") && !T.text(SRC + f).contains("latestStat"));
        String tm = current(T.text(SRC + "TodayModel.java")), hm = current(T.text(SRC + "HealthModel.java")), tr = current(T.text(SRC + "Trends.java"));
        T.eq("D: TodayModel: the latest night through latestStat (compute, refreshNight), statOf kept for stored nights", 2, count(tm, "NightStat now = latestStat(d.night, d.spo2);"));
        T.ok("D: HealthModel's ring night and Trends' missing latest night through latestStat", hm.contains("TodayModel.NightStat cur = TodayModel.latestStat(d.day.night, d.day.spo2);") && tr.contains("if (!have) all.add(TodayModel.latestStat(d.day.night, d.day.spo2));"));
    }

    // ------------------------------------------------------------------ (E) where the night breathing value came from
    static void sourceWords() throws Exception {
        SleepNight.Night n = new SleepNight.Night();
        T.eq("E: no value: no words", "", SleepNight.brSource(n));
        T.eq("E: no value: plain label", "Breathing", SleepNight.brLabel(n));
        T.eq("E: no value: no tail", "", SleepNight.brSourceTail(n));
        n.brMedian = 12.3; n.brWindows = 20; n.brOpticalWindows = 20; n.brWristWindows = 0;
        T.eq("E: beats only", "from beats", SleepNight.brSource(n));
        n.brOpticalWindows = 0; n.brWristWindows = 20;
        T.eq("E: wrist only", "from wrist movement", SleepNight.brSource(n));
        n.brOpticalWindows = 12; n.brWristWindows = 8;
        T.eq("E: both", "from beats and wrist movement", SleepNight.brSource(n));
        T.eq("E: the row label", "Breathing (from beats and wrist movement)", SleepNight.brLabel(n));
        T.eq("E: Recovery's tail", "; from beats and wrist movement", SleepNight.brSourceTail(n));
        T.eq("E: null night", "", SleepNight.brSource(null));
        DayBreath.Result none = null;
        String plain = DayBreath.detail(none, null, LiveBreathRolling.DETAIL_LABEL, "", "10.3", TimeZone.getTimeZone("UTC"));
        String src = DayBreath.detail(none, null, LiveBreathRolling.DETAIL_LABEL, "", "10.3", "from beats and wrist movement", TimeZone.getTimeZone("UTC"));
        T.ok("E: Breathing dialog: 'Last night (asleep): 10.3 a minute, from beats and wrist movement'", src.contains("Last night (asleep): 10.3 a minute, from beats and wrist movement\n"));
        T.eq("E: Breathing dialog: the rest as before", plain, src.replace(", from beats and wrist movement", ""));
        T.eq("E: Breathing dialog: no source -> as before", plain, DayBreath.detail(none, null, LiveBreathRolling.DETAIL_LABEL, "", "10.3", "", TimeZone.getTimeZone("UTC")));
        T.eq("E: Breathing dialog: no night -> as before", DayBreath.detail(none, null, LiveBreathRolling.DETAIL_LABEL, "", "—", TimeZone.getTimeZone("UTC")),
                DayBreath.detail(none, null, LiveBreathRolling.DETAIL_LABEL, "", "—", "from beats", TimeZone.getTimeZone("UTC")));
        T.ok("E: Breathing dialog: HOW names the wrist movement at night (0.141.0 BREATHV2: rule 15's check)", plain.contains("Where the beats are unclear at night, last night's value also uses the wrist movement of breathing (" + SleepNight.BR_WRIST_CHECK + ")."));
        T.ok("E: Trends breathing card", Explain.trend("Breathing").contains("from the rhythm of the heartbeat intervals and, in 5-minute stretches where those are unclear, from the small wrist movements of breathing"));
        T.ok("E: Recovery ring card's breathing lane", RingMeaning.REC_PART_TEXT[3].contains("from your beats and, where those are unclear, from wrist movement"));
        String ex = ""; for (String[] row : Explain.recoveryV2()) if (row[0].equals(Explain.recoveryV2()[Explain.recoveryV2().length - 1][0])) ex = row[1];
        T.ok("E: Recovery's WATCH: the night breathing checks (0.141.0 BREATHV2: rule 15's), no 'not been checked on a real night'", ex.contains(SleepNight.BR_NIGHT_CHECK) && ex.contains(SleepNight.BR_WRIST_CHECK) && !ex.contains("Breathing and skin have not been checked"));
        String ha = T.text(SRC + "HealthActivity.java");
        String fs = RingMeaningTest.method(ha, "private void fillSleep(LinearLayout c,"), fr = RingMeaningTest.method(ha, "private void fillRecovery(LinearLayout c, TodayModel.Day day)"), v2 = RingMeaningTest.method(ha, "private void fillRecoveryV2(LinearLayout c,");
        T.ok("E: Sleep ring page and Recovery v1: the labelled row", current(fs).contains("kv(c, SleepNight.brLabel(n), SleepNight.brText(n) + \" a minute\");") && current(fr).contains("kv(c, SleepNight.brLabel(n), SleepNight.brText(n) + \" a minute\");"));
        T.ok("E: Recovery v2: the breathing line's tail", current(v2).contains("note(c, RecoveryV2.line(P) + (p == RecoveryV2.BREATH ? SleepNight.brSourceTail(day.night) : \"\"));"));
        String sbNow = NightBreathFuseTest.rfNow(current(RingMeaningTest.method(ha, "private void showBreath() {")));      // 0.141.0 REVIEWFIX: the code as it runs (its was-lines out too)
        T.ok("E: Breathing dialog gets the source (0.141.0 REVIEWFIX N5: renewed on purpose, clock times in DayBreath.LONDON)", sbNow.contains("SleepNight.brText(n), SleepNight.brSource(n), DayBreath.LONDON);") && !sbNow.contains("TimeZone.getDefault()"));
        String tt = RingMeaningTest.method(ha, "private View todayTab()");
        T.ok("E: Today's 'Last night' row is a tight one-line row: unchanged", tt.contains("\"Breathing \" + SleepNight.brText(n) + \" a minute\"") && !tt.contains("brSource") && !tt.contains(TAG));
    }

    // ------------------------------------------------------------------ (F) the chart's breathing from asleep seconds only
    static void chartAsleepOnly() throws Exception {
        int pre = 1500, a1 = 5400, wake = 1200, a2 = 5400, post = 1500, all = pre + a1 + wake + a2 + post;
        int[] st = new int[all], hr = new int[all], b63 = new int[all]; boolean[] gate = new boolean[all]; boolean[] asl = new boolean[all];
        for (int k = 0; k < all; k++) {
            asl[k] = (k >= pre && k < pre + a1) || (k >= pre + a1 + wake && k < pre + a1 + wake + a2);
            st[k] = asl[k] ? 2 : 0; hr[k] = asl[k] ? 55 : 75; b63[k] = asl[k] ? 0 : 1; gate[k] = true;      // awake seconds: moving, gate-ok beats breathing at 18 a minute
        }
        double[] v = new double[all + 10]; double t = 0.37; Random r = new Random(1661);
        for (int i = 0; i < v.length; i++) { int k = Math.min(all - 1, (int) t); double f = asl[k] ? 0.2 : 0.3; v[i] = 1000 + 60 * Math.sin(2 * Math.PI * f * t) + 3 * r.nextGaussian(); t += v[i] / 1000.0; }
        List<byte[]> recs = records(BED - pre, all, st, gate, hr, b63, v, v.length);
        SleepNight.Night n = SleepNight.analyse(recs);
        T.ok("F: one night across the 20-min awake stretch", n != null && n.bedTs == BED && n.endTs == BED + a1 + wake + a2 - 1);
        if (n == null) return;
        T.ok("F: the awake stretch is not asleep in the mask", n.mark[a1 + 600] == SleepNight.M_AWAKE);
        SleepNight.Series se = SleepNight.series(recs, n);
        T.ok("F: a chart", se != null);
        if (se == null) return;
        long t0 = (n.bedTs - 1200L) / 60L * 60L, t1 = n.endTs + 1200L;
        T.ok("F: the chart's grid unchanged (bed - 20 min to the minute, to end + 20 min)", se.t0 == t0 && se.n == (int) ((t1 - t0) / 60L) + 1);
        List<double[]> rrG = new ArrayList<>();
        for (byte[] f : recs) { long ts = R18Codec.ts(f); if (ts < t0 || ts > t1 || !SleepNight.rrGateOk(f)) continue; int c = Math.min(R18Codec.u8(f, 23), 4); for (int w = 0; w < c; w++) { double x = R18Codec.rr(f, w); if (x > 300 && x < 2000) rrG.add(new double[] {ts + w * 0.01, x}); } }
        float[] want = new float[se.n]; Arrays.fill(want, Float.NaN);
        List<double[]> rfA = BreathEst.localFilter(SleepNight.asleepOnly(n, rrG));      // 0.141.0 BREATHV2: rule 15's optical f^2 estimate (written here: 60000 / median of the window's filtered intervals, clear > 8, peak above bin 10); no gravity on this night
        for (long s = t0; s + 300 <= t1; s += 300) {
            List<Double> in = new ArrayList<>(); for (double[] x : rfA) if (x[0] >= s && x[0] < s + 300) in.add(x[1]);
            if (in.isEmpty()) continue;
            double[] iv = new double[in.size()]; for (int k = 0; k < iv.length; k++) iv[k] = in.get(k); Arrays.sort(iv);
            double md = iv.length % 2 == 1 ? iv[iv.length / 2] : (iv[iv.length / 2 - 1] + iv[iv.length / 2]) / 2.0;
            BreathEst.Est w = BreathEst.opticalWindowF2(rfA, s, 60000.0 / md);
            if (w == null || !(w.ratio > 8.0 && w.peak > 10)) continue;
            int m = (int) ((s - t0) / 60L); for (int q = m; q < m + 5 && q < se.n; q++) want[q] = (float) w.perMin;
        }
        int same = 0, drawn = 0, fast = 0;
        for (int m = 0; m < se.n; m++) {
            boolean eq = Float.isNaN(want[m]) ? Float.isNaN(se.br[m]) : se.br[m] == want[m];
            if (eq) same++;
            if (!Float.isNaN(se.br[m])) { drawn++; if (se.br[m] > 16) fast++; }
        }
        T.eq("F: every chart minute = rule 15's optical f^2 windows on the asleep intervals only, on the chart's grid (0.141.0 BREATHV2)", se.n, same);
        T.ok("F: breathing drawn (" + drawn + " minutes)", drawn >= 150);
        T.eq("F: no minute shows the awake 18 a minute", 0, fast);
        int oldFast = 0; for (double[] w : SleepNight.breathing(rrG, t0, t1)) if (w[1] > 16) oldFast++;
        T.ok("F: with the awake intervals (the 0.141.0 merge's chart) windows read the awake rate (" + oldFast + ")", oldFast >= 3);
        System.out.println("  chart: " + drawn + " minutes drawn from asleep beats, none at the awake 18 a minute; with awake beats " + oldFast + " windows read over 16");
        List<double[]> rrA = SleepNight.asleepOnly(n, rrG);
        int bad = 0; for (double[] e : rrA) { long o = (long) Math.floor(e[0]) - n.bedTs; if (o < 0 || o >= n.mark.length || n.mark[(int) o] != SleepNight.M_ASLEEP) bad++; }
        T.ok("F: asleepOnly keeps asleep seconds only and drops the awake ones", bad == 0 && rrA.size() < rrG.size() && !rrA.isEmpty());
        T.ok("F: asleepOnly without a night: nothing", SleepNight.asleepOnly(null, rrG).isEmpty());
        T.ok("F: the night value unchanged by the chart change (the vitals read the asleep intervals already)", !Double.isNaN(n.brMedian) && n.brMedian > 11 && n.brMedian < 13);
    }

    // ------------------------------------------------------------------ (G) the candidate night-HRV line
    /** A night of secs seconds from BED, all asleep unless awake[k], gate-ok unless gateFail[k], ONE interval a second (slot 0, value v[k] ms): exact placement. */
    static List<byte[]> hrvNight(int secs, boolean[] awake, boolean[] gateFail, double[] v) {
        List<byte[]> recs = new ArrayList<>();
        for (int k = 0; k < secs; k++) recs.add(NightBreathFuseTest.rec(BED + k, awake[k] ? 0 : 2, 60, 0, !gateFail[k], java.util.Collections.singletonList((int) Math.round(v[k])), Float.NaN, Float.NaN, Float.NaN));
        return recs;
    }

    static void candidate() throws Exception {
        T.eq("G: floor 9 ms", 9.0, NightHrvCheck.CAND_FLOOR_MS);
        T.eq("G: local median share 20 %", 0.20, NightHrvCheck.CAND_SHARE);
        T.eq("G: 11 intervals (5 either side)", 5, NightHrvCheck.CAND_HALF);
        T.near("G: candFloor(15) = 12", 12.0, NightHrvCheck.candFloor(15), 1e-12);
        T.near("G: candFloor(41) = 40", 40.0, NightHrvCheck.candFloor(41), 1e-12);
        T.eq("G: candFloor(9) = 0", 0.0, NightHrvCheck.candFloor(9));
        T.eq("G: candFloor(8) = 0 (never negative)", 0.0, NightHrvCheck.candFloor(8));
        // the local filter = BreathEst.localFilter on the gate-ok intervals, at its 20 % edge
        double[] ed = new double[11]; Arrays.fill(ed, 1000); boolean[] gg = new boolean[11]; Arrays.fill(gg, true);
        ed[5] = 1200; T.ok("G: filter: exactly 20 % off the median of 11 -> kept", NightHrvCheck.candKeep(ed, gg, 11)[5]);
        ed[5] = 1201; T.ok("G: filter: 20.1 % off -> dropped", !NightHrvCheck.candKeep(ed, gg, 11)[5]);
        Random r = new Random(1662); int n = 4000; double[] rv = new double[n]; boolean[] rg = new boolean[n]; List<double[]> gl = new ArrayList<>();
        for (int i = 0; i < n; i++) { rv[i] = 1000 + (r.nextDouble() - 0.5) * 520; rg[i] = r.nextDouble() > 0.1; if (rg[i]) gl.add(new double[] {i, rv[i]}); }
        boolean[] kp = NightHrvCheck.candKeep(rv, rg, n); List<double[]> lf = BreathEst.localFilter(gl); int kept = 0, mism = 0, li = 0;
        for (int i = 0; i < n; i++) { if (!rg[i]) { if (kp[i]) mism++; continue; } boolean inLf = li < lf.size() && lf.get(li)[0] == i; if (inLf) li++; if (inLf != kp[i]) mism++; if (kp[i]) kept++; }
        T.eq("G: filter = BreathEst.localFilter on the gate-ok intervals (4000 random, 10 % gate-fail; " + kept + " kept)", 0, mism);
        T.ok("G: ... the random set sits around the edge (some dropped, most kept)", kept > n / 2 && kept < (int) (0.85 * n));
        // a planted night: 4 h, successive differences +-15 ms -> raw RMSSD 15 -> 12 after the 9 ms floor; outliers, gate-fail seconds and an awake hour that must not count
        int secs = 4 * 3600; boolean[] awake = new boolean[secs], fail = new boolean[secs];
        for (int k = 0; k < 3600; k++) awake[k] = true;                                      // the first hour awake (windows under 80 % asleep)
        for (int k = 5000; k < secs; k += 97) fail[k] = true;                                // gate-fail seconds sprinkled through the night
        double[] v = new double[secs];
        for (int k = 0; k < secs; k++) {
            v[k] = awake[k] ? (k % 2 == 0 ? 1030 : 970) : (k % 2 == 0 ? 1010 : 995);       // awake: +-60 ms (would read 59.3)
            if (!awake[k] && k % 37 == 0) v[k] = 1450;                                      // 45 % outliers, dropped by the filter
            if (fail[k]) v[k] = k % 2 == 0 ? 1150 : 860;                                    // gate-fail seconds: wild but inside 20 %; never used
        }
        v[3599] = 995;                                                                       // the pair across the wake-up edge (into the first asleep window) is +15 too
        List<byte[]> recs = hrvNight(secs, awake, fail, v); long[] ts = tsOf(recs);
        List<double[]> wins = new ArrayList<>();
        double c = NightHrvCheck.candidate(recs, ts, 0, recs.size() - 1, wins);
        T.near("G: planted 15 ms with the 9 ms floor -> 12.0", 12.0, c, 1e-9);
        int awakeWins = 0; for (double[] w : wins) if (w[0] < BED + 3600) awakeWins++;
        T.ok("G: only windows of the asleep 3 h (" + wins.size() + ")", wins.size() >= 30 && awakeWins == 0);
        boolean allTwelve = true; for (double[] w : wins) if (Math.abs(w[1] - 12.0) > 1e-9) allTwelve = false;
        T.ok("G: every window 12.0 (outliers, their pairs and gate-fail seconds left out)", allTwelve);
        double[] lo = new double[secs]; for (int i = 0; i < lo.length; i++) lo[i] = i % 2 == 0 ? 1004 : 996;
        boolean[] none = new boolean[secs];
        List<byte[]> low = hrvNight(secs, none, none, lo);
        T.eq("G: planted 8 ms (under the floor) -> 0", 0.0, NightHrvCheck.candidate(low, tsOf(low), 0, secs - 1, null));
        List<byte[]> shortN = hrvNight(899, new boolean[899], new boolean[899], lo);
        T.ok("G: under 3 windows -> NaN", Double.isNaN(NightHrvCheck.candidate(shortN, tsOf(shortN), 0, 898, null)));
        // on the card, with an H10 night (the same beats as the chest strap's)
        List<double[]> h10 = new ArrayList<>(); for (int k = 0; k < secs; k++) h10.add(new double[] {BED + k + 0.5, k % 2 == 0 ? 1010 : 995});
        NightHrvCheck.Night nt = NightHrvCheck.compute(recs, 0, recs.size() - 1, h10);
        T.near("G: compute(): the candidate on the night", 12.0, nt.cand, 1e-9);
        T.eq("G: compute(): its windows", wins.size(), nt.candWindows);
        T.ok("G: compute(): an H10 night at 15.0", nt.h10Ok() && Math.abs(nt.h10 - 15.0) < 1e-9);
        String card = NightHrvCheck.cardText(java.util.Collections.singletonList(nt), TimeZone.getTimeZone("UTC"));
        String line = "  candidate (not used) 12.0 (" + nt.candWindows + " windows) · app " + NightHrvCheck.num(nt.app, 1) + " · H10 15.0 · error -3.0 (-20 %)";
        T.ok("G: card: one line beside the app's value and the H10's: '" + line.trim() + "'", card.contains(line + "\n"));
        System.out.println("  card:" + line.substring(1).replace("\u00b7", "|"));
        T.eq("G: card: one candidate line a night", 1, count(card, "candidate (not used) "));
        T.ok("G: card: the candidate's how-it-works", card.contains(NightHrvCheck.CAND_HOW) && NightHrvCheck.CAND_HOW.startsWith("Candidate (not used):") && NightHrvCheck.CAND_HOW.contains("9 ms timing floor"));
        NightHrvCheck.Night nh = NightHrvCheck.compute(recs, 0, recs.size() - 1, null);
        String cardNo = NightHrvCheck.cardText(java.util.Collections.singletonList(nh), TimeZone.getTimeZone("UTC"));
        T.ok("G: card without an H10 night: the candidate alone", cardNo.contains("  candidate (not used) 12.0 (" + nh.candWindows + " windows)\n") && !cardNo.contains("windows) · app"));
        // the card's cache line (not the database, not an export): RULE 2, 21 fields, the candidate round-trips; a RULE 1 line is worked out again
        T.eq("G: RULE 2", 2, NightHrvCheck.RULE);
        String ln = NightHrvCheck.line(new long[] {1, 2, 3, 4}, 99L, nt); long[] k = new long[8];
        T.eq("G: cache line: 21 fields", 21, ln.split("\t", -1).length);
        NightHrvCheck.Night back = NightHrvCheck.parse(ln, k);
        T.ok("G: cache line round trip", back != null && back.cand == nt.cand && back.candWindows == nt.candWindows && back.app == nt.app && back.h10 == nt.h10 && k[7] == 99L);
        String old = "1\t1\t2\t3\t4\t5\t6\t7\t8\t14.7\t12.9\t40.0\t11.6\t40.0\t9000.0\t0.95\t40.0\t12.0\t11.6";
        T.ok("G: a 0.140 cache line (RULE 1, 19 fields) is not read", NightHrvCheck.parse(old, k) == null);
        T.eq("G: the export's four columns unchanged", "rmssd_app,rmssd_hrv1,rmssd_h10,h10_cover", NightHrvCheck.EXPORT_HEADER);
        T.eq("G: cols(): four fields, no candidate", 4, NightHrvCheck.cols(nt).split(",", -1).length);
        String nc = T.text(SRC + "NightHrvCheck.java"); int b0 = nc.indexOf("// " + TAG + " begin"), b1 = nc.indexOf("// " + TAG + " end");
        String blk = b0 < 0 || b1 < 0 ? "" : nc.substring(b0, b1);
        String code = LiveCalcTest.stripComments(blk);
        T.ok("G: the candidate is written in NightHrvCheck (not in BreathEst: no call into it) and reads no database, file or clock", code.contains("static double candidate(") && !code.contains("BreathEst.") && !code.contains("SQLite") && !code.contains("File") && !code.contains("currentTimeMillis"));
    }

    // ------------------------------------------------------------------ sources
    static void sources() throws Exception {
        for (String[] f : BEFORE) {
            String s = UpdateCheckTest.un142(T.text(SRC + f[0]));      // 0.142.0: its lines out first (HealthActivity)
            T.eq(f[0] + " with the REVIEWFIX lines out (NightBreathFuseTest.unrf), then the BREATHV2 lines (NightBreathFuseTest.unv2), then the SLEEPPOLISH lines and blocks taken out and the was-lines restored = before this build (SHA-256)", f[1], sha(unpolish(NightBreathFuseTest.unv2(NightBreathFuseTest.unrf(s)))));      // 0.141.0 REVIEWFIX: unrf first
            T.ok(f[0] + ": a FILE VERSION 0.141.0 SLEEPPOLISH line", s.contains("// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH)"));
            T.ok(f[0] + ": tagged", count(s, TAG) > 0);
        }
        for (String[] f : UNTOUCHED) {
            String s = UpdateCheckTest.un142(T.text(SRC + f[0]));      // 0.142.0: its lines out first (DayLog, SummaryExport)
            T.eq(f[0] + " unchanged by this build (SHA-256)", f[1], sha(s));
            T.ok(f[0] + ": no SLEEPPOLISH line", !s.contains(TAG));
        }
        // was: T.eq("DayLog.NIGHT_RULE 16 (0.144.0 RULE16: renewed on purpose; SLEEPPOLISH itself changed no night rule)", 16, DayLog.NIGHT_RULE);      // 0.144.0 RULE16: renewed on purpose      // 0.149.0 R (was)
        T.eq("DayLog.NIGHT_RULE 18 (0.150.0 M1: renewed on purpose; SLEEPPOLISH itself changed no night rule)", 18, DayLog.NIGHT_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("DayLog.NIGHT_RULE 17 (0.149.0 R: renewed on purpose; SLEEPPOLISH itself changed no night rule)", 17, DayLog.NIGHT_RULE);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        T.ok("DayLog without the BREATHV2 lines: NIGHT_RULE 14, as SLEEPPOLISH left it", NightBreathFuseTest.unv2(UpdateCheckTest.un144(T.text(SRC + "DayLog.java"))).contains("    static final int NIGHT_RULE = 14;      // 0.141.0 BREATHFUSE:"));
        String dl = T.text(SRC + "DayLog.java");
        T.ok("night_stats layout unchanged", dl.contains("CREATE TABLE IF NOT EXISTS night_stats (bed INTEGER PRIMARY KEY, tst_h REAL, hr_low5 REAL, rmssd REAL, skin REAL, br REAL, spo2 INTEGER)"));
        String sn = T.text(SRC + "SleepNight.java"); int b0 = sn.indexOf("// " + TAG + " begin"), b1 = sn.indexOf("// " + TAG + " end");
        String blk = b0 < 0 || b1 < 0 ? "" : sn.substring(b0, b1);
        T.ok("SleepNight's SLEEPPOLISH block reads no database, file, clock or phone setting", blk.length() > 500 && !blk.contains("System.currentTimeMillis") && !blk.contains("TimeZone") && !blk.contains("SQLite") && !blk.contains("File") && !blk.contains("Context"));
        T.eq("SleepNight: series() calls asleepOnly once", 1, count(current(sn), "breathAll(nt, asleepOnly(nt, rrG), t0, t1)"));
        T.eq("SleepNight: one SLEEPPOLISH block", 1, count(sn, "// " + TAG + " begin"));
        T.ok("RecoveryV2 stays pure Java", !LiveCalcTest.stripComments(T.text(SRC + "RecoveryV2.java")).contains("android"));
        T.ok("no INTERNET permission", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET"));
    }
}
