package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (E1REM, E2DEEP) NEW. SleepArch's 0.146.0 display rows on synthetic nights only: REM / deep as estimates, your usual REM, the 7-night median / mean,
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
//   the age check on the 7-night mean only, front-loading words, 'REM periods', the 14-night REM latency (pick, dedupe, text), the reworded confident-REM row (one, no duplicate);
//   plus the strip-back of the six P2 files (the 0.146.0 lines out = git e83c46c, SHA-256) and the night rule.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SleepArchTest {
    private SleepArchTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long BED = 1_797_300_000L, D = 86400L;

    /** The 0.146.0 edits out of a file: the canonical UpdateCheckTest.un146 (wave 3; same rules as un145 with the 0.146.0 tag: headers, begin..end blocks, was-lines restored, tagged lines dropped). */
    static String un146(String t) { return UpdateCheckTest.un146(t); }
    /** The six files P2 edits, with their SHA-256 at git e83c46c (0.145.0). */
    static final String[][] BASE_0145 = {
        { "SleepArch.java", "953df28d3a8d87a1ea80e8082b2d2c8721c72e341852fab9fa8677354b1681c1" },
        { "SelfTest.java", "1b73d4d4f376939b3c593b3f7bf910b347ccec13e68da9b8af0fd5fa58c6edfe" },
        { "SelfTestLogic.java", "7d1eb288d979e0bdcbdcb537d16fab4f4fc0bb80daa5c5a3989b6ed55ada5b3e" },
        { "DayLog.java", "234bac602c3cf52f3df94dfb5b7869818acdb3eedddb45b2bd9da5d5d710599d" },
        { "SummaryExport.java", "1a5d74c796acd807c85ca9ad951c3c45d271410c8f15471a406caf4caef97c17" },
        { "ReadingPull.java", "2d722f1540b40cd7e21297fb30c619cb9ff0364793a6ecb527b9b15483678fb1" },
    };

    static TodayModel.NightStat night(long bed, double deep, double rem, double light) {
        TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = bed; s.deepMin = deep; s.remMin = rem; s.lightMin = light; s.wakeMin = 20; return s;
    }
    /** A V3 night for the card: deep / REM / light minutes, all bins 'sure' or none. */
    static HealthModel.Data data(double deep, double rem, double light, boolean sure, List<TodayModel.NightStat> nights) {
        HealthModel.Data d = new HealthModel.Data();
        d.stagesFromV3 = true; d.stagesV3 = null; d.binStart = BED;
        d.stageSecs = new long[] { 1200, (long) (light * 60), (long) (deep * 60), (long) (rem * 60) };
        int nb = (int) Math.round((20 + deep + rem + light) / 5.0); d.binStage = new int[nb]; d.binSure = new boolean[nb];
        int k = 0; for (int i = 0; i < 4 && k < nb; i++, k++) d.binStage[k] = SleepArch.WAKE;
        for (int i = 0; i < (int) Math.round(deep / 5) && k < nb; i++, k++) d.binStage[k] = SleepArch.DEEP;
        for (int i = 0; i < (int) Math.round(rem / 5) && k < nb; i++, k++) d.binStage[k] = SleepArch.REM;
        while (k < nb) d.binStage[k++] = SleepArch.LIGHT;
        Arrays.fill(d.binSure, sure);
        if (nights != null) d.nights = nights;
        return d;
    }
    static String val(List<String[]> rows, String label) { for (String[] r : rows) if (r[0].equals(label)) return r[1]; return null; }
    static int labels(List<String[]> rows, String prefix) { int n = 0; for (String[] r : rows) if (r[0].startsWith(prefix)) n++; return n; }
    static int count(List<String[]> rows, String part) { int n = 0; for (String[] r : rows) if ((r[0] + " | " + r[1]).contains(part)) n++; return n; }
    static List<TodayModel.NightStat> prior(int n, double deep, double rem, double light) {
        List<TodayModel.NightStat> l = new ArrayList<>(); for (int i = n; i >= 1; i--) l.add(night(BED - i * D, deep, rem, light)); return l;
    }
    static SleepStager.Segment seg(long a, long b, String st) { return new SleepStager.Segment(a, b, st); }

    public static void main(String[] args) throws Exception {
        T.suite("SleepArchTest");

        // ---- the reworded confident-REM row: the same row, one line
        String[] cr = SleepArch.confidentRemRow(64.6, 44.4);
        T.eq("confident REM row: label as the other stage rows", "REM, total (confidence 60 % or more)", cr[0]);
        T.eq("confident REM row: 'N min confident REM - about 3 in 4 confirmed in lab tests'", "65 min  (44 min confident REM - about 3 in 4 confirmed in lab tests)", cr[1]);
        T.eq("confident minutes never above the total", "30 min  (30 min confident REM - about 3 in 4 confirmed in lab tests)", SleepArch.confidentRemRow(30, 45)[1]);
        HealthModel.Data d1 = data(75, 65, 225, true, prior(6, 70, 60, 230));
        List<String[]> c1 = SleepArch.confidenceRows(d1, 53, d1.binSure, Boolean.TRUE);
        T.eq("one row says 'confident REM' (no duplicate line)", 1, count(c1, "confident REM"));
        T.ok("it is the REM stage row", val(c1, "REM, total (confidence 60 % or more)") != null && val(c1, "REM, total (confidence 60 % or more)").endsWith("min confident REM - about 3 in 4 confirmed in lab tests)"));
        T.ok("the other stage rows unchanged", val(c1, "Deep, total (confidence 60 % or more)") != null && val(c1, "Deep, total (confidence 60 % or more)").matches("\\d+ min  \\(\\d+ min\\)") && val(c1, "Light, total (confidence 60 % or more)") != null);
        T.ok("'Share of sleep: deep / REM' replaced", val(c1, "Share of sleep: deep / REM") == null);
        for (String lb : new String[] { "REM (estimate)", "REM, 7-night median", "Deep (estimate)", "Deep, 7-night mean", "Usual at your age: deep / REM", "Reading", "Confidence 60 % or more" })
            T.ok("row present: " + lb, val(c1, lb) != null);
        T.ok("the agreed path (no V3) keeps its rows and has no 'confident REM'", count(SleepArch.confidenceRows(noV3(d1), 53, d1.binSure, Boolean.TRUE), "confident REM") == 0 && val(SleepArch.confidenceRows(noV3(d1), 53, d1.binSure, Boolean.TRUE), "REM, total (agreed)") != null);

        // ---- REM / deep as estimates, the 7-night median / mean
        T.eq("REM estimate with fewer than 7 stored nights: the usual waits", "18 % of sleep; your usual range shows after 7 stored nights with stages (6 so far)", val(c1, "REM (estimate)"));
        double sleep1 = 75 + 65 + 225;
        T.eq("REM 7-night median: this night + 6 stored", String.format(java.util.Locale.UK, "about %d min (%.0f %% of sleep)", SleepArch.r5(60), 100.0 * 60 / 360), val(c1, "REM, 7-night median"));
        double deepMean = (6 * 70 + 75) / 7.0, deepPct = (6 * 100.0 * 70 / 360 + 100.0 * 75 / sleep1) / 7.0;
        T.eq("deep 7-night mean (minutes to 5, whole %)", String.format(java.util.Locale.UK, "about %d min (%.0f %% of sleep)", SleepArch.r5(deepMean), deepPct), val(c1, "Deep, 7-night mean"));
        T.eq("deep estimate = this night's %", String.format(java.util.Locale.UK, "%.0f %% of sleep", 100.0 * 75 / sleep1), val(c1, "Deep (estimate)"));
        HealthModel.Data d2 = data(75, 65, 225, true, prior(3, 70, 60, 230));
        List<String[]> c2 = SleepArch.confidenceRows(d2, 53, d2.binSure, Boolean.TRUE);
        T.eq("7-night median waits for 7 nights", "after 7 nights with stages (4 so far)", val(c2, "REM, 7-night median"));
        T.eq("7-night mean waits for 7 nights", "after 7 nights with stages (4 so far)", val(c2, "Deep, 7-night mean"));

        // ---- the age check: the 7-night mean only, never one night
        HealthModel.Data d3 = data(130, 70, 170, true, prior(6, 50, 75, 235));      // this night deep 35 % (above 25 %), the 6 before 14 %: mean ~17 %
        String r3 = val(SleepArch.confidenceRows(d3, 53, d3.binSure, Boolean.TRUE), "Reading");
        T.ok("one night far above the range does not make the verdict: " + r3, r3.startsWith("Mean of your last 7 nights: deep ") && r3.endsWith("Within the usual ranges.") && !r3.contains("above"));
        String r2 = val(c2, "Reading");
        T.ok("fewer than 7 nights: no verdict, says why", r2.contains("(4 so far)") && r2.contains("too uncertain") && !r2.contains("above") && !r2.contains("below") && !r2.contains("Within"));
        HealthModel.Data d4 = data(110, 70, 190, true, prior(6, 110, 70, 190));      // every night deep ~30 %
        String r4 = val(SleepArch.confidenceRows(d4, 53, d4.binSure, Boolean.TRUE), "Reading");
        T.ok("a 7-night mean above the range is said: " + r4, r4.contains("Deep is above the usual range.") && !r4.contains("Within"));
        HealthModel.Data d5 = data(60, 30, 290, true, prior(6, 60, 30, 290));      // REM ~8 %
        T.ok("REM below 12 % over 7 nights", val(SleepArch.confidenceRows(d5, 53, d5.binSure, Boolean.TRUE), "Reading").contains("REM is below the usual range."));
        SleepArch.Week w0 = new SleepArch.Week(); w0.n = 7; w0.deepMeanPct = 20; w0.remMeanPct = 24;
        T.eq("ageReading text", "Mean of your last 7 nights: deep 20 %, REM 24 % of sleep. Within the usual ranges.", SleepArch.ageReading(w0, 3, 25));
        T.eq("ageReading: null week", "The age check uses the mean of your last 7 nights with stages (0 so far): one night's deep and REM are too uncertain to compare with these ranges.", SleepArch.ageReading(null, 3, 25));

        // ---- your usual REM: the newest 30 stored nights before this one, from 7
        List<TodayModel.NightStat> many = new ArrayList<>();
        for (int i = 40; i >= 31; i--) many.add(night(BED - i * D, 70, 200, 100));      // 10 old nights with REM ~54 %: older than the newest 30, left out
        double[] pcts = new double[30];
        for (int i = 30; i >= 1; i--) { double rem = 60 + (i * 7) % 31; many.add(night(BED - i * D, 70, rem, 230)); pcts[30 - i] = 100.0 * rem / (300 + rem); }
        List<double[]> pr = SleepArch.priorNights(many, BED);
        T.eq("priorNights: every stored night before", 40, pr.size());
        SleepArch.Usual u = SleepArch.remUsual(pr);
        double[] s = pcts.clone(); Arrays.sort(s);
        T.eq("usual: 30 nights", 30, u.n);
        T.near("usual median = UsualRule.pct 0.5 of the newest 30", UsualRule.pct(s, 30, 0.5), u.med, 1e-9);
        T.near("usual p25", UsualRule.pct(s, 30, 0.25), u.p25, 1e-9);
        T.near("usual p75", UsualRule.pct(s, 30, 0.75), u.p75, 1e-9);
        HealthModel.Data d6 = data(75, 65, 225, true, many);
        T.eq("REM estimate against your usual", String.format(java.util.Locale.UK, "18 %% of sleep; your usual %.0f to %.0f %% (median %.0f %%, middle half of your last 30 nights)", u.p25, u.p75, u.med), val(SleepArch.confidenceRows(d6, 53, d6.binSure, Boolean.TRUE), "REM (estimate)"));

        // ---- priorNights: partial, no stages, the same night and later nights left out; oldest first
        List<TodayModel.NightStat> mix = new ArrayList<>();
        mix.add(night(BED - 2 * D, 70, 60, 230)); mix.add(night(BED - 5 * D, 70, 60, 230));
        TodayModel.NightStat pa = night(BED - 3 * D, 70, 60, 230); pa.partial = true; mix.add(pa);
        mix.add(night(BED - 4 * D, Double.NaN, Double.NaN, Double.NaN));
        mix.add(night(BED - 1800, 70, 60, 230)); mix.add(night(BED + D, 70, 60, 230)); mix.add(night(BED - 6 * D, 10, 10, 30));      // same night, later night, 50 min asleep
        List<double[]> pm = SleepArch.priorNights(mix, BED);
        T.eq("priorNights keeps 2", 2, pm.size());
        T.ok("priorNights oldest first", pm.size() == 2 && pm.get(0)[0] == BED - 5 * D && pm.get(1)[0] == BED - 2 * D);
        T.ok("priorNights: null list", SleepArch.priorNights(null, BED).isEmpty());
        T.eq("shownBed: the bins' start without a night", BED, SleepArch.shownBed(d1));

        // ---- week(): median REM minutes and %, deep mean
        List<double[]> six = new ArrayList<>(); double[] rems = { 50, 80, 60, 90, 55, 70 };
        for (int i = 0; i < 6; i++) six.add(new double[] { BED - (6 - i) * D, 70, rems[i], 360 });
        SleepArch.Week wk = SleepArch.week(six, 80, 65, 360);
        T.eq("week: 7 nights", 7, wk.n);
        T.near("week: REM median minutes", 65, wk.remMedMin, 1e-9);
        T.near("week: deep mean minutes", (6 * 70 + 80) / 7.0, wk.deepMeanMin, 1e-9);
        T.ok("week: 6 nights only = no figures", Double.isNaN(SleepArch.week(six.subList(1, 6), 80, 65, 360).remMedMin) && SleepArch.week(six.subList(1, 6), 80, 65, 360).n == 6);
        T.eq("week: the newest 6 of more", 7, SleepArch.week(pr, 80, 65, 360).n);

        // ---- Arch: the first third of the night, front-loading words, the REM rules unchanged
        long b = BED, e = BED + 9 * 3600L;
        List<SleepStager.Segment> sg = new ArrayList<>(Arrays.asList(seg(b, b + 1800, "light"), seg(b + 1800, b + 5400, "deep"), seg(b + 5400, b + 6000, "rem"), seg(b + 6000, b + 6 * 3600, "light"),
                seg(b + 6 * 3600, b + 6 * 3600 + 1800, "deep"), seg(b + 6 * 3600 + 1800, b + 7 * 3600, "rem"), seg(b + 7 * 3600, e, "light")));
        SleepArch.Arch a = SleepArch.of(sg, b, e);
        T.near("deep in the first third (onset to end)", 60, a.deepT1, 1e-9);
        T.near("deep total", 90, a.mins[SleepArch.DEEP], 1e-9);
        T.eq("front-loading words (FIX146: 'about', a stager estimate)", "Mostly early: about 67 % of the night's deep came in the first third (stager estimate)", SleepArch.frontText(a));
        T.near("REM latency rule unchanged (first REM of 3 min or more from onset)", 90, a.remLatency, 1e-9);
        T.eq("REM stretches of 3 min or more counted as before", 2, a.remEpisodes);
        SleepArch.Arch f = new SleepArch.Arch(); f.mins[SleepArch.DEEP] = 100; f.deepT1 = 50;
        T.eq("40-59 %: partly early", "Partly early: about 50 % of the night's deep came in the first third (stager estimate)", SleepArch.frontText(f));
        f.deepT1 = 20; T.eq("under 40 %: spread", "Spread through the night: about 20 % of the night's deep came in the first third (stager estimate)", SleepArch.frontText(f));
        f.mins[SleepArch.DEEP] = 4; T.eq("under 5 min of deep", "Too little deep to say", SleepArch.frontText(f));

        // ---- the 14-night REM latency: pick, dedupe, text
        long[] beds = new long[20]; double[] lat = new double[20];
        for (int i = 0; i < 20; i++) { beds[i] = BED - (19 - i) * D; lat[i] = 60 + 3 * i; }
        double[] pk = SleepArch.latencyPick(beds, lat, BED);
        T.eq("pick: the newest 14", 14, pk.length);
        T.near("pick: oldest first, the 14 newest", 60 + 3 * 6, pk[0], 1e-9);
        T.near("pick: newest last", 60 + 3 * 19, pk[13], 1e-9);
        double[] pk2 = SleepArch.latencyPick(new long[] { BED - 2 * D, BED - 2 * D + 1800, BED - 29 * D, BED + 3 * 3600, BED }, new double[] { 70, 75, 10, 999, 80 }, BED);
        T.eq("pick: one per night (the later of two within an hour), not older than 28 days, not after the night", "[75.0, 80.0]", Arrays.toString(pk2));
        T.eq("pick: nothing", 0, SleepArch.latencyPick(new long[0], new double[0], BED).length);
        double[] l14 = { 60, 70, 75, 80, 81, 82, 85, 90, 95, 100, 110, 50, 40, 120 };
        double[] so = l14.clone(); Arrays.sort(so);
        T.eq("latency text: 'about N min, median of 14 nights' (N to 5 min)", "about " + SleepArch.r5((so[6] + so[7]) / 2) + " min, median of 14 nights", SleepArch.latencyText(l14));
        T.eq("latency text: fewer than 7 nights with REM", "shown as the median of your last 14 nights, from 7 nights with REM (6 so far)", SleepArch.latencyText(new double[] { 60, 70, 80, Double.NaN, 90, 100, 110 }));
        T.eq("latency text: 7 with REM of 8 (a night without REM does not count)", "about 85 min, median of 7 nights", SleepArch.latencyText(new double[] { 60, 70, 80, Double.NaN, 90, 100, 110, 85 }));
        T.eq("latency text: none", "shown as the median of your last 14 nights, from 7 nights with REM (0 so far)", SleepArch.latencyText(null));

        // ---- architecture rows
        HealthModel.Data da = data(90, 70, 300, true, null); da.stages = sg;
        List<String[]> ar = SleepArch.architectureRows(da, b, e, l14);
        T.eq("REM latency row: the 14-night median only", SleepArch.latencyText(l14), val(ar, "REM latency"));
        T.ok("no per-night REM latency row (this night's 90 min is not shown)", val(ar, "REM latency (stager's estimate)") == null && !val(ar, "REM latency").contains("90") && labels(ar, "REM latency") == 1);
        T.eq("'REM periods' = the 15-min-merged count (FIX146 review R4; here 2, the bouts are hours apart)", "2", val(ar, "REM periods"));
        T.ok("'REM episodes of 3 min or more' gone", val(ar, "REM episodes of 3 min or more") == null);
        T.eq("deep front-loading row", "Mostly early: about 67 % of the night's deep came in the first third (stager estimate)", val(ar, "Deep in the first third of the night"));
        T.ok("the halves rows stay", val(ar, "Deep: first half / second half of the night") != null && val(ar, "REM: first half / second half") != null);
        T.ok("read with care: the latency is a 14-night median", val(ar, "Read with care").contains("shown only as the median of your last 14 nights"));
        T.ok("the 0.145.0 signature: the latency waits for nights", SleepArch.architectureRows(da, b, e).size() == ar.size() && val(SleepArch.architectureRows(da, b, e), "REM latency").endsWith("(0 so far)"));
        T.ok("no stages: no rows", SleepArch.architectureRows(new HealthModel.Data(), b, e, l14).isEmpty() && SleepArch.architectureRows(null, b, e).isEmpty());
        T.ok("the Context form with no Context: the rows, the latency waiting", val(SleepArch.architectureRows(null, da, b, e), "REM latency").endsWith("(0 so far)"));

        // ---- sources: the strip-back and the frozen rules
        for (String[] fb : BASE_0145) {
            String cur = T.text(SRC + fb[0]);
            T.ok(fb[0] + ": carries a FILE VERSION 0.146.0 line", cur.contains("\n// FILE VERSION 0.146.0 (18 Dec 2026): ("));
            T.eq(fb[0] + " with the 0.146.0 lines out = git e83c46c (SHA-256)", fb[1], UpdateCheckTest.sha(un146(cur).getBytes(StandardCharsets.UTF_8)));
        }
        // was: T.eq("night rule still 16", 16, DayLog.NIGHT_RULE);      // 0.149.0 R (was)
        T.eq("night rule 18 (0.150.0 M1)", 18, DayLog.NIGHT_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("night rule 17 (0.149.0 R)", 17, DayLog.NIGHT_RULE);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        String dl = T.text(SRC + "DayLog.java"); int n146 = 0; StringBuilder code = new StringBuilder();
        for (String ln : dl.split("\n")) if (ln.contains("// 0.146.0 ") && !ln.startsWith("// FILE VERSION")) { n146++; code.append(ln.substring(0, ln.indexOf("      // 0.146.0 "))).append('\n'); }
        T.eq("DayLog: two 0.146.0 lines", 2, n146);
        T.eq("DayLog: they only call the latency cache and the rebuild self-test", "                    SleepArch.noteRemLatency(c, n, v3);\n            if (rebuildFrom >= 0) SelfTest.autoAfterRebuild(c);\n", code.toString());
        String sa = NoDeleteGuardTest.codeOf(T.text(SRC + "SleepArch.java"));
        T.ok("SleepArch writes no table (preferences only)", !sa.contains("execSQL") && !sa.contains("insertWith") && !sa.contains("ContentValues") && !sa.contains("night_stats"));
        System.exit(T.done());
    }

    static HealthModel.Data noV3(HealthModel.Data d) { HealthModel.Data x = data(d.stageSecs[2] / 60.0, d.stageSecs[3] / 60.0, d.stageSecs[1] / 60.0, true, d.nights); x.stagesFromV3 = false; return x; }
}
