package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) the source guard reads each file through UpdateCheckTest.un145 (the 0.145.0 lines out, as every other strip chain), so its 0.128.0 pins stand: fillStressV3 (STILLDAY rows), fillEffort / todayTab / LaneRingLayout.effort (EFFORT, BURSTS, COPYH lines) changed only by tagged lines.
// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) the fillSleep guard hash renewed on purpose (ae6b02c1b9a01036 -> 507f9af36d4efa34, after the review's walking-limit wording): the Sleep page's rule-16 sentence, movement-alone note, nap note and placement note (tagged lines only; Build144Test pins their text). Nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): (SLEEPPOLISH) renewed on purpose: the sphere's Recovery weights text (HR settling 0, shown, not counted; the five others / 0.95) and the guard hashes of fillRecovery (settle label + note, breathing label), fillRecoveryV2 (weight-0 parts under SHOWN, NOT COUNTED, breathing source tail, quality words) and fillSleep (settle label + note, breathing label); SleepPolishTest checks the new lines and strips HealthActivity.java back to its earlier SHA-256.
// FILE VERSION 0.141.0 (15 Dec 2026): (DAYLIVE) the todayTab() guard hash renewed on purpose: Today's Breathing row (one added line, see GUARD). Nothing else changed.

// FILE VERSION 0.130.0 (11 Dec 2026): the TrendsScreen.show(.., ring) guard hash renewed on purpose (TRENDSSTALL: the rhythm call left the main thread).
// FILE VERSION 0.130.0 (11 Dec 2026): the HealthActivity.fillRecovery guard hash renewed on purpose (one line: 'Missing for this night' lists SpO2 on validWindows == 0).
// FILE VERSION 0.129.0 (10 Dec 2026): NEW (builder M). WHAT THE NUMBERS MEAN: every page's rows for typical, missing, zero and large values against the strings the ring models print
//   (the same formatter calls), cut-off words at the band edges, the hook in every ring page (once), and a source guard: the ring, chip, Z and 'how it is worked out' methods hash as in 0.128.0.

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

/**
 * RingMeaning (pure) checked off the phone. Values: each row's value and sub put back together give the chip / sphere words the page draws (LaneRingLayout, DailySphere.chips,
 * StageRingLayout.chipLine, TrendsRing.big / cap). Source: one card per ring page, one hook for builder X, and the drawing methods unchanged against 0.128.0 (base2): SHA-256 of each
 * method's text, with the lines marked 'MEANING 0.129.0' taken out of the two methods that host the card. Refresh the table only for a deliberate change:
 *   java -Drepo=. -Dmeaning.base=/path/to/0.128.0/tree -Dmeaning.print=1 -cp ... com.noop.mgecg.RingMeaningTest
 * (with meaning.base set, the methods are also compared with that tree's text directly).
 */
public final class RingMeaningTest {
    private RingMeaningTest() {}

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long DS = 1_790_049_600L;                     // 04:00 UTC
    static final String D = RingMeaning.DASH;
    static final List<List<RingMeaning.Row>> ALL = new ArrayList<>();      // every list made here (words checks)

    static List<RingMeaning.Row> keep(List<RingMeaning.Row> r) { ALL.add(r); return r; }
    static String chipOf(RingMeaning.Row r, String drop) { return r.value + " · " + r.sub.replace(drop, ""); }
    static RingMeaning.Row last(List<RingMeaning.Row> r) { return r.get(r.size() - 1); }

    public static void main(String[] a) throws Exception {
        T.suite("RingMeaningTest");
        sphere(); recovery30(); effort(); active(); sleep(); stress(); fatigue(); heartWatch(); trends(); plain(); words(); source(); guard(); fit();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ the daily sphere
    static DailySphere.In in() {
        DailySphere.In in = new DailySphere.In(); in.tz = UTC; in.a0 = DS - 86400L; in.now = DS + 7 * 3600L;
        in.recScored = true; in.recBig = "57%"; in.recSub = "partly recovered"; in.recCol = DailyViews.RING_RECOVERY;
        in.fatScored = true; in.fatBig = "11"; in.fatSub = "low"; in.fatCol = DailyViews.RING_FATIGUE;
        in.asleepMin = 375; in.usualAsleepMin = 412; in.heartNow = 55.4; in.heartUsualNow = 58.2; in.loadSoFar = 9.0; in.loadUsualSoFar = 13.5; in.stressHighMin = 5; in.stressHighUsual = 6;
        return in;
    }
    static void sphereChips(String what, DailySphere.In in) {
        List<RingMeaning.Row> r = keep(RingMeaning.sphere(in)); String[] c = DailySphere.chips(in);
        T.eq(what + ": 7 rows", 7, r.size());
        RingMeaning.Row as = r.get(2), he = r.get(3), lo = r.get(4), st = r.get(5);
        T.eq(what + ": asleep = chip", c[DailySphere.ASLEEP], Double.isNaN(in.asleepMin) ? "no sleep seen in this window" : as.value + " asleep" + (Double.isNaN(in.usualAsleepMin) ? "" : " · " + as.sub));
        T.eq(what + ": heart = chip", c[DailySphere.HEART], Double.isNaN(in.heartNow) ? "not enough still minutes this hour" : he.value + " bpm still" + he.sub.substring(3));
        T.eq(what + ": load = chip", c[DailySphere.LOAD], Double.isNaN(in.loadSoFar) ? "no load yet today" : lo.value + " load points so far" + (Double.isNaN(in.loadUsualSoFar) ? "" : " · " + lo.sub));
        T.eq(what + ": stress = chip", c[DailySphere.STRESS], in.stressHighMin < 0 ? "not scored yet today" : st.value + " high" + (Double.isNaN(in.stressHighUsual) ? "" : " · " + st.sub));
        T.eq(what + ": recovery = sphere words", in.recBig, r.get(0).value); T.eq(what + ": fatigue = sphere words", in.fatBig, r.get(1).value);
        T.ok(what + ": last row is THE RING", last(r).ring && !r.get(5).ring);
        for (int k = 2; k < 6; k++) { T.eq(what + ": lane colour " + k, DailySphere.COL[k - 2], r.get(k).col); T.ok(what + ": lane swatch " + k, r.get(k).dot); T.eq(what + ": lane name " + k, DailySphere.NAME[k - 2], r.get(k).label); }
    }
    static void sphere() {
        DailySphere.In in = in();
        List<RingMeaning.Row> r = keep(RingMeaning.sphere(in));
        T.eq("sphere: Recovery 57%", "57%", r.get(0).value); T.eq("sphere: partly recovered", "partly recovered", r.get(0).sub); T.eq("sphere: recovery colour = sphere's", DailyViews.RING_RECOVERY, r.get(0).col);
        T.eq("sphere: Fatigue 11", "11", r.get(1).value); T.eq("sphere: low", "low", r.get(1).sub);
        T.eq("sphere: asleep (mock 6 h 15)", "6 h 15", r.get(2).value); T.eq("sphere: usual 6 h 52", "usual 6 h 52", r.get(2).sub);
        T.eq("sphere: heart 55", "55", r.get(3).value); T.eq("sphere: bpm · usual 58", "bpm · usual 58", r.get(3).sub);
        T.eq("sphere: load 9.0", "9.0", r.get(4).value); T.eq("sphere: usual 13.5", "usual 13.5", r.get(4).sub);
        T.ok("sphere: load = effort (21 x (1 - e^(-9/150)) = 1.2)", r.get(4).text.contains("9.0 load points = Effort 1.2.") && r.get(4).text.contains("Effort = 21 x (1 - e^(-load / 150))"));
        T.eq("sphere: stress 5 min", "5 min", r.get(5).value); T.eq("sphere: usual 6", "usual 6", r.get(5).sub);
        T.ok("sphere: recovery cut-offs from RingRules", r.get(0).text.contains("67 and over recovered, 34 to 66 partly, under 34 not"));
        T.ok("sphere: Recovery v2 weights .35/.25/.15/.10/.10 over 0.95, settling 0 (0.141.0 SLEEPPOLISH, renewed on purpose)", r.get(0).text.contains("HRV 37 %, sleeping heart rate 26 %, time asleep 16 %, breathing 11 %, skin temperature 11 %; settling shown, not counted"));      // was: "HRV 35 %, sleeping heart rate 25 %, time asleep 15 %, breathing 10 %, skin temperature 10 %, settling 5 %"
        T.ok("sphere: fatigue bands and lanes", r.get(1).text.contains("Low under 30, moderate 30 to 59, high 60 and over") && r.get(1).text.contains("sleep up to 35 points, work load 25, body signs 25, day stress 15"));
        T.ok("sphere: asleep usual = newest 14 nights in 30 days (0.128.0)", r.get(2).text.contains("newest 14 nights in the 30 days before it (needs 3)"));
        T.ok("sphere: heart rule 10 still minutes, full at 12 bpm", r.get(3).text.contains("10 or more still") && r.get(3).text.contains("full at 12 bpm above"));
        T.ok("sphere: ring row names its live start", last(r).text.startsWith("From " + DailySphere.startWord(in.a0, UTC) + " (just right of 12 o'clock)") && last(r).text.contains("A asleep, H heart, L load, S stress"));
        T.ok("sphere: ring row: lanes, brightness, stripes, dotted line, dots", last(r).text.contains("Brighter") && last(r).text.contains("striped") && last(r).text.contains("dotted line") && last(r).text.contains("dots on the rim"));
        sphereChips("typical", in);
        // missing
        DailySphere.In mi = new DailySphere.In(); mi.tz = UTC;
        List<RingMeaning.Row> m = keep(RingMeaning.sphere(mi));
        T.eq("missing: recovery dash", D, m.get(0).value); T.eq("missing: recovery not scored", "not scored", m.get(0).sub); T.ok("missing: recovery says what it needs", m.get(0).text.contains("needs") && m.get(0).text.contains("5 earlier nights"));
        T.eq("missing: fatigue dash", D, m.get(1).value);
        for (int k = 2; k < 6; k++) T.eq("missing: lane " + k + " dash", D, m.get(k).value);
        T.eq("missing: asleep words", "no sleep seen", m.get(2).sub); T.eq("missing: load words", "no load yet today", m.get(4).sub); T.eq("missing: stress words", "not scored yet today", m.get(5).sub);
        T.ok("missing: no effort sum without load", !m.get(4).text.contains("load points = Effort"));
        sphereChips("missing", mi);
        T.eq("null In = missing", RingMeaning.all(m), RingMeaning.all(keep(RingMeaning.sphere(null))));
        T.ok("missing: no start time = yesterday 04:00", last(m).text.startsWith("From yesterday 04:00 (just right"));
        // usual missing only
        DailySphere.In nu = in(); nu.usualAsleepMin = Double.NaN; nu.heartUsualNow = Double.NaN; nu.loadUsualSoFar = Double.NaN; nu.stressHighUsual = Double.NaN;
        List<RingMeaning.Row> u = keep(RingMeaning.sphere(nu));
        T.eq("no usual: asleep", "usual " + D, u.get(2).sub); T.eq("no usual: heart", "bpm", u.get(3).sub); T.eq("no usual: load", "usual " + D, u.get(4).sub); T.eq("no usual: stress", "usual " + D, u.get(5).sub);
        sphereChips("no usual", nu);
        // zero
        DailySphere.In z = in(); z.asleepMin = 0; z.usualAsleepMin = 0; z.heartNow = 0; z.heartUsualNow = 0; z.loadSoFar = 0; z.loadUsualSoFar = 0; z.stressHighMin = 0; z.stressHighUsual = 0;
        List<RingMeaning.Row> zr = keep(RingMeaning.sphere(z));
        T.eq("zero: asleep", "0 min", zr.get(2).value); T.eq("zero: heart", "0", zr.get(3).value); T.eq("zero: load", "0.0", zr.get(4).value); T.eq("zero: stress", "0 min", zr.get(5).value);
        T.ok("zero: load 0.0 = Effort 0.0", zr.get(4).text.contains("0.0 load points = Effort 0.0."));
        sphereChips("zero", z);
        // large
        DailySphere.In g = in(); g.asleepMin = 900; g.usualAsleepMin = 61; g.heartNow = 199.6; g.heartUsualNow = 180.4; g.loadSoFar = 1234.56; g.loadUsualSoFar = 999.95; g.stressHighMin = 600; g.stressHighUsual = 451.5;
        List<RingMeaning.Row> gr = keep(RingMeaning.sphere(g));
        T.eq("large: asleep", "15 h 00", gr.get(2).value); T.eq("large: usual 1 h 01", "usual 1 h 01", gr.get(2).sub); T.eq("large: heart", "200", gr.get(3).value);
        T.eq("large: load 1 dp", "1234.6", gr.get(4).value); T.eq("large: usual 1 dp", "usual 1000.0", gr.get(4).sub); T.ok("large: Effort tops out at 21.0", gr.get(4).text.contains("= Effort 21.0."));
        T.eq("large: stress", "600 min", gr.get(5).value); T.eq("large: stress usual rounds half up", "usual 452", gr.get(5).sub);
        sphereChips("large", g);
        // the Effort sum is TodayModel's: 45.04 load points = Effort 5.4 (NUMBERS.txt section 2)
        DailySphere.In e = in(); e.loadSoFar = 45.04;
        T.ok("load 45.0 = Effort 5.4", keep(RingMeaning.sphere(e)).get(4).text.contains("45.0 load points = Effort " + String.format(Locale.UK, "%.1f", TodayModel.effortOf(45.04)) + ".") && String.format(Locale.UK, "%.1f", TodayModel.effortOf(45.04)).equals("5.4"));
        // the band words at the edges, through the ring model the sphere takes them from (LaneRingLayout.recovery -> DailyData.sphere)
        double[] sc = { 66.4, 66.5, 67, 33.4, 33.5, 34, 99, 1 };
        String[] big = { "66%", "67%", "67%", "33%", "34%", "34%", "99%", "1%" };
        String[] word = { "partly recovered", "recovered", "recovered", "not recovered", "partly recovered", "partly recovered", "recovered", "not recovered" };
        for (int k = 0; k < sc.length; k++) {
            List<RecoveryV2.RingNight> ns = nights(new double[] { 50, sc[k] });
            LaneRingLayout.Model rm = LaneRingLayout.recovery(ns, 30, UTC);
            DailySphere.In bi = new DailySphere.In(); bi.tz = UTC;
            if (!"—".equals(rm.big)) { bi.recScored = true; bi.recBig = rm.big; bi.recSub = rm.sub; bi.recCol = rm.col; }      // = DailyData.sphere
            RingMeaning.Row s0 = keep(RingMeaning.sphere(bi)).get(0), t0 = keep(RingMeaning.recovery30(ns, 30)).get(0);
            T.eq("edge " + sc[k] + ": sphere value", big[k], s0.value); T.eq("edge " + sc[k] + ": sphere word", word[k], s0.sub);
            T.eq("edge " + sc[k] + ": 30-night value", big[k], t0.value); T.eq("edge " + sc[k] + ": 30-night word", word[k], t0.sub);
        }
    }

    // ------------------------------------------------------------------ the 30-night ring
    static RecoveryV2.RingNight night(int k, double score) {
        RecoveryV2.RingNight rn = new RecoveryV2.RingNight();
        rn.night = new RecoveryV2.Night(); rn.night.bed = DS - (40 - k) * 86400L + 18 * 3600L; rn.night.end = rn.night.bed + 7 * 3600L;
        rn.res = new RecoveryV2.Result(); rn.res.score = score; rn.band = RecoveryV2.bandOf(score);
        return rn;
    }
    static List<RecoveryV2.RingNight> nights(double[] scores) { List<RecoveryV2.RingNight> l = new ArrayList<>(); for (int i = 0; i < scores.length; i++) l.add(night(i, scores[i])); return l; }
    static void part(RecoveryV2.RingNight rn, int id, double v, int level, boolean usual, int cat) {
        RecoveryV2.Part P = rn.res.parts[id]; P.value = v; P.level = level;
        if (usual) { P.band = new UsualRule.Band(); P.band.enough = true; P.band.n = 9; }
        for (int q = 0; q < RecoveryV2.LANE_PART.length; q++) if (RecoveryV2.LANE_PART[q] == id) rn.cat[q] = cat;
    }
    static String recChip(RingMeaning.Row r, int id) {
        if ("no value".equals(r.sub)) return "no value";
        return id == RecoveryV2.SLEEP ? r.value + (r.sub.isEmpty() ? "" : " · " + r.sub) : r.value + " " + r.sub;
    }
    static void recovery30() {
        List<RecoveryV2.RingNight> ns = nights(new double[] { 72, 50, 20, 57.2 });
        RecoveryV2.RingNight ln = ns.get(3);
        part(ln, RecoveryV2.HRV, 14.2, 1, true, RecoveryV2.CAT_BETTER);
        part(ln, RecoveryV2.RHR, 58, 0, false, RecoveryV2.CAT_NONE);
        part(ln, RecoveryV2.SLEEP, 375, 0, true, RecoveryV2.CAT_WITHIN);
        part(ln, RecoveryV2.SKIN, 34.12, -2, true, RecoveryV2.CAT_OTHER2);
        LaneRingLayout.Model m = LaneRingLayout.recovery(ns, 30, UTC);
        List<RingMeaning.Row> r = keep(RingMeaning.recovery30(ns, 30));
        T.eq("30: rows", 8, r.size());
        T.eq("30: big = model", m.big, r.get(0).value); T.eq("30: sub = model", m.sub, r.get(0).sub); T.eq("30: 57%", "57%", r.get(0).value);
        T.eq("30: R chip = model", m.chip[0], r.get(1).value + " " + r.get(1).sub); T.eq("30: R counts (72 / 50 and 57 / 20)", "1 / 2 / 1", r.get(1).value);
        for (int q = 0; q < RecoveryV2.LANE_PART.length; q++) {
            int id = RecoveryV2.LANE_PART[q]; RingMeaning.Row x = r.get(q + 2);
            T.eq("30: part " + id + " chip = model", m.chip[q + 1], recChip(x, id));
            T.eq("30: part " + id + " label = lane", m.lanes[q + 1].name, x.label);
            T.eq("30: part " + id + " colour = last night's block", LaneRingLayout.catCol(ln.cat[q]), x.col);
            T.ok("30: part " + id + " weight", x.text.endsWith(Math.round(100 * RecoveryV2.WEIGHT[id]) + " % of the score."));
        }
        T.eq("30: HRV value", "14", r.get(2).value); T.eq("30: HRV sub", "ms · a little higher", r.get(2).sub);
        T.eq("30: RHR no usual", "bpm", r.get(3).sub); T.eq("30: sleep h mm", "6 h 15", r.get(4).value); T.eq("30: sleep tier only", "usual", r.get(4).sub);
        T.eq("30: breathing none", D, r.get(5).value); T.eq("30: skin 1 dp", "34.1", r.get(6).value); T.eq("30: skin tier", "°C · clearly lower", r.get(6).sub);
        T.ok("30: ring row", last(r).ring && last(r).text.startsWith("The last 30 nights") && last(r).text.contains("Striped") && last(r).text.contains("brighter") && last(r).text.contains("70 %"));
        // missing (no nights)
        List<RecoveryV2.RingNight> none = new ArrayList<>();
        LaneRingLayout.Model m0 = LaneRingLayout.recovery(none, 30, UTC);
        List<RingMeaning.Row> r0 = keep(RingMeaning.recovery30(none, 30));
        T.eq("30 none: big", m0.big, r0.get(0).value); T.eq("30 none: sub", m0.sub, r0.get(0).sub); T.eq("30 none: R", m0.chip[0], r0.get(1).value + " " + r0.get(1).sub);
        for (int q = 0; q < 5; q++) T.eq("30 none: part " + q, m0.chip[q + 1], recChip(r0.get(q + 2), RecoveryV2.LANE_PART[q]));
        T.eq("30 null = none", RingMeaning.all(r0), RingMeaning.all(keep(RingMeaning.recovery30(null, 30))));
        // zero and large values
        List<RecoveryV2.RingNight> zl = nights(new double[] { 0.4, 99.6 });
        RecoveryV2.RingNight zn = zl.get(1);
        part(zn, RecoveryV2.HRV, 0, -2, true, RecoveryV2.CAT_WORSE2); part(zn, RecoveryV2.RHR, 0, 0, true, RecoveryV2.CAT_WITHIN); part(zn, RecoveryV2.SLEEP, 0, -2, true, RecoveryV2.CAT_WORSE2);
        part(zn, RecoveryV2.BREATH, 0, 0, false, RecoveryV2.CAT_NONE); part(zn, RecoveryV2.SKIN, 0, 0, false, RecoveryV2.CAT_NONE);
        LaneRingLayout.Model mz = LaneRingLayout.recovery(zl, 30, UTC); List<RingMeaning.Row> rz = keep(RingMeaning.recovery30(zl, 30));
        T.eq("30 zero: big 100%", mz.big, rz.get(0).value);
        for (int q = 0; q < 5; q++) T.eq("30 zero: part " + q, mz.chip[q + 1], recChip(rz.get(q + 2), RecoveryV2.LANE_PART[q]));
        List<RecoveryV2.RingNight> big = new ArrayList<>(); for (int i = 0; i < 30; i++) big.add(night(i, i % 3 == 0 ? 80 : i % 3 == 1 ? 40 : 10));
        part(big.get(29), RecoveryV2.HRV, 182.6, 2, true, RecoveryV2.CAT_BETTER2); part(big.get(29), RecoveryV2.SLEEP, 840, 2, true, RecoveryV2.CAT_BETTER2); part(big.get(29), RecoveryV2.BREATH, 24.04, 2, true, RecoveryV2.CAT_WORSE2);
        LaneRingLayout.Model mb = LaneRingLayout.recovery(big, 30, UTC); List<RingMeaning.Row> rb = keep(RingMeaning.recovery30(big, 30));
        T.eq("30 large: R", mb.chip[0], rb.get(1).value + " " + rb.get(1).sub); T.eq("30 large: 10 / 10 / 10", "10 / 10 / 10", rb.get(1).value);
        List<RecoveryV2.RingNight> asym = nights(new double[] { 80, 75, 70, 50, 20 });
        LaneRingLayout.Model ma = LaneRingLayout.recovery(asym, 30, UTC); List<RingMeaning.Row> ra = keep(RingMeaning.recovery30(asym, 30));
        T.eq("30: counts in order recovered / partly / not (3 / 1 / 1)", "3 / 1 / 1", ra.get(1).value); T.eq("30: asymmetric R chip = model", ma.chip[0], ra.get(1).value + " " + ra.get(1).sub);
        T.eq("30: counts the other way (1 / 1 / 3)", "1 / 1 / 3", keep(RingMeaning.recovery30(nights(new double[] { 80, 50, 20, 10, 5 }), 30)).get(1).value);
        for (int q = 0; q < 5; q++) T.eq("30 large: part " + q, mb.chip[q + 1], recChip(rb.get(q + 2), RecoveryV2.LANE_PART[q]));
        T.eq("30 large: sleep 14 h 00", "14 h 00", rb.get(4).value); T.eq("30 large: HRV 183", "183", rb.get(2).value);
        // version 1 (Research switch): the dot ring's own words passed through
        List<RingMeaning.Row> v1 = keep(RingMeaning.recoveryV1("71%", "vs 9 nights"));
        T.eq("v1: one row", 1, v1.size()); T.eq("v1 value", "71%", v1.get(0).value); T.eq("v1 sub", "vs 9 nights", v1.get(0).sub); T.ok("v1 words", v1.get(0).text.contains("4 to 14 earlier nights"));
    }

    // ------------------------------------------------------------------ effort
    static TodayModel.Day day(int minutes, int maxHr) {
        TodayModel.Day d = new TodayModel.Day(); d.maxHr = maxHr; d.dayStart = DS + 2 * 3600L + 12 * 60L; d.newestTs = d.dayStart + minutes * 60L;
        d.zoneByMin = new byte[minutes + 1]; d.walkByMin = new boolean[minutes + 1]; Arrays.fill(d.zoneByMin, (byte) -1);
        return d;
    }
    static void finish(TodayModel.Day d) { double t = 0; if (d.zoneByMin != null) for (byte z : d.zoneByMin) if (z > 0) t += z; d.trimp = t; d.effort = TodayModel.effortOf(t); }
    static void effortCheck(String what, TodayModel.Day d) {
        LaneRingLayout.Model m = LaneRingLayout.effort(d, UTC);
        List<RingMeaning.Row> r = keep(RingMeaning.effort(d, UTC));
        T.eq(what + ": 6 rows", 6, r.size());
        T.eq(what + ": big = ring", m.big, r.get(0).value); T.eq(what + ": sub = ring", m.sub, r.get(0).sub); T.eq(what + ": one decimal", String.format(Locale.UK, "%.1f", d.effort), r.get(0).value);
        for (int k = 0; k < 4; k++) {
            T.eq(what + ": zone chip " + k, m.chip[k], chipOf(r.get(k + 1), " of the load"));
            T.eq(what + ": zone name " + k, m.lanes[k].name, r.get(k + 1).label); T.eq(what + ": zone colour " + k, m.lanes[k].col, r.get(k + 1).col);
        }
        T.ok(what + ": load points 1 dp", r.get(0).text.contains("Today: " + String.format(Locale.UK, "%.1f", d.trimp) + " load points"));
        T.ok(what + ": start word = ring's", r.get(0).text.contains("since " + m.t0 + " (waking, or 04:00)") && last(r).text.startsWith("From " + m.t0));
        T.ok(what + ": ring row", last(r).ring && last(r).text.contains("Striped = walking minutes (100 or more steps)"));
    }
    static void effort() {
        TodayModel.Day d = day(480, 171);
        for (int i = 0; i < 480; i++) d.zoneByMin[i] = (byte) (i < 60 ? -1 : i < 120 ? 0 : i < 260 ? 1 : i < 340 ? 2 : i < 400 ? 3 : i < 450 ? 4 : 5);
        for (int i = 150; i < 200; i++) d.walkByMin[i] = true;
        finish(d);
        effortCheck("effort typical", d);
        List<RingMeaning.Row> r = keep(RingMeaning.effort(d, UTC));
        T.ok("effort: zone 3 bpm as the Effort page (70-79 % of 171 = 120 to 136)", r.get(2).text.contains("70 to 79 % of your maximum heart rate (120 to 136 bpm)"));
        T.ok("effort: zone 4-5 (80 % of 171 = 137 and over)", r.get(1).text.contains("80 % of your maximum heart rate or more (137 bpm and over)") && r.get(1).text.contains("4 or 5 load points"));
        T.ok("effort: zone 1 (50-59 % = 86 to 102)", r.get(4).text.contains("50 to 59 % of your maximum heart rate (86 to 102 bpm)") && r.get(4).text.contains("1 load point."));
        T.ok("effort: zone 0 under 86 bpm", last(r).text.contains("under 86 bpm"));
        T.ok("effort: curve", r.get(0).text.contains("Effort = 21 x (1 - e^(-load / 150))"));
        TodayModel.Day z = day(300, 180); finish(z); effortCheck("effort zero", z);
        T.eq("effort zero: 0.0", "0.0", keep(RingMeaning.effort(z, UTC)).get(0).value);
        TodayModel.Day g = day(1440, 200); Arrays.fill(g.zoneByMin, (byte) 5); finish(g); effortCheck("effort large", g);
        T.eq("effort large: 21.0", "21.0", keep(RingMeaning.effort(g, UTC)).get(0).value); T.eq("effort large: 24:01 in zones 4-5", "24:01 · 100 % of the load", keep(RingMeaning.effort(g, UTC)).get(1).value + " · " + keep(RingMeaning.effort(g, UTC)).get(1).sub);
        TodayModel.Day nz = day(10, 171); nz.zoneByMin = null; finish(nz); effortCheck("effort no minutes", nz);
        TodayModel.Day nm = day(60, 0); finish(nm); List<RingMeaning.Row> nr = keep(RingMeaning.effort(nm, UTC));
        T.ok("effort: no maximum heart rate = no bpm words", !RingMeaning.all(nr).contains("bpm") && last(nr).text.contains("zone 0 adds nothing"));
        List<RingMeaning.Row> pn = keep(RingMeaning.effort(null, UTC)); T.eq("effort null: number only", 1, pn.size()); T.eq("effort null: dash", D, pn.get(0).value);
    }

    // ------------------------------------------------------------------ active
    static void activeCheck(String what, LaneRingLayout.Model m) {
        List<RingMeaning.Row> r = keep(RingMeaning.active(m));
        T.eq(what + ": 5 rows", 5, r.size());
        T.eq(what + ": big", m.big, r.get(0).value); T.eq(what + ": goal", m.sub, r.get(0).sub);
        for (int k = 0; k < 3; k++) { T.eq(what + ": chip " + k, m.chip[k], chipOf(r.get(k + 1), " of logged")); T.eq(what + ": lane " + k, m.lanes[k].name, r.get(k + 1).label); T.eq(what + ": colour " + k, m.lanes[k].col, r.get(k + 1).col); }
        T.ok(what + ": ring row", last(r).ring && last(r).text.contains("No stripes"));
    }
    static void active() {
        ActivityPlus.DayStats s = new ActivityPlus.DayStats(); s.dayStart = DS;
        for (int i = 0; i < 1440; i++) s.minState[i] = (byte) (i < 180 ? 1 : i < 200 ? 0 : i % 7 == 0 ? 3 : 2);
        LaneRingLayout.Model m = LaneRingLayout.active(s, DS + 10 * 3600L + 30, 72, 240, UTC);
        activeCheck("active typical", m);
        T.eq("active: 1:12", "1:12", m.big); T.eq("active: goal 4 h", "goal 4 h", keep(RingMeaning.active(m)).get(0).sub);
        activeCheck("active zero", LaneRingLayout.active(new ActivityPlus.DayStats(), DS + 3600L, 0, 90, UTC));
        ActivityPlus.DayStats w = new ActivityPlus.DayStats(); w.dayStart = DS; Arrays.fill(w.minState, (byte) 3);
        LaneRingLayout.Model wm = LaneRingLayout.active(w, DS + 3 * 86400L, 1440, 600, UTC);
        activeCheck("active whole day", wm);
        T.eq("active whole day: 24:00", "24:00", keep(RingMeaning.active(wm)).get(1).value);
        T.eq("active null: number only", 1, keep(RingMeaning.active(null)).size());
    }

    // ------------------------------------------------------------------ sleep
    static void sleepCheck(String what, long[] secs) {
        List<RingMeaning.Row> r = keep(RingMeaning.sleep("92%", "7:20 of 8.0 h", secs, 8.0));
        T.eq(what + ": 6 rows", 6, r.size()); T.eq(what + ": big", "92%", r.get(0).value); T.eq(what + ": cap", "7:20 of 8.0 h", r.get(0).sub);
        long[] s = secs == null ? new long[4] : secs; int[] p = StageRingLayout.percents(s);
        for (int k = 0; k < 4; k++) {
            int st = StageRingLayout.LANE_STAGE[k]; RingMeaning.Row x = r.get(k + 1);
            T.eq(what + ": chip " + k, StageRingLayout.chipLine(s[st], p[st]), x.value + " · " + x.sub.replace(" of the night", ""));
            T.eq(what + ": stage " + k, StageRingLayout.NAME[st], x.label); T.eq(what + ": colour " + k, StageRingLayout.COL[st], x.col);
        }
        T.ok(what + ": ring", last(r).ring && last(r).text.contains("under 60 %"));
    }
    static void sleep() {
        sleepCheck("sleep typical", new long[] { 1800, 12000, 4500, 5400 });
        sleepCheck("sleep zero", new long[4]);
        sleepCheck("sleep null", null);
        sleepCheck("sleep large", new long[] { 0, 14 * 3600L, 0, 0 });
        T.ok("sleep: goal in words", keep(RingMeaning.sleep("92%", "x", null, 7.5)).get(0).text.contains("sleep goal of 7.5 h"));
        T.eq("sleep: deep first (nearest the sphere)", "Deep", keep(RingMeaning.sleep(D, "", null, 0)).get(1).label);
    }

    // ------------------------------------------------------------------ stress
    static StressSource src(final int today, final double week, final String level, final int version, final List<long[]> runs) {
        return new StressSource() {
            @Override public int version() { return version; }
            @Override public int today() { return today; }
            @Override public String level() { return level; }
            @Override public double week() { return week; }
            @Override public long dayStart() { return DS; }
            @Override public long now() { return DS + 9 * 3600L; }
            @Override public List<long[]> runs(long from, long to) { return runs; }
            @Override public int[] minutes() { return new int[3]; }
            @Override public int cappedMin() { return 0; }
            @Override public double mean(long dayStart) { return Double.NaN; }
            @Override public double floor() { return 3.0; }
        };
    }
    static void stressCheck(String what, StressSource s) {
        LaneRingLayout.Model m = LaneRingLayout.stress(s, UTC);
        List<RingMeaning.Row> r = keep(RingMeaning.stress(s));
        T.eq(what + ": 5 rows", 5, r.size()); T.eq(what + ": big", m.big, r.get(0).value); T.eq(what + ": sub", m.sub, r.get(0).sub);
        for (int k = 0; k < 3; k++) { T.eq(what + ": chip " + k, m.chip[k], chipOf(r.get(k + 1), " of the ring")); T.eq(what + ": lane " + k, m.lanes[k].name, r.get(k + 1).label); T.eq(what + ": colour " + k, m.lanes[k].col, r.get(k + 1).col); }
        T.ok(what + ": 7-day average named", r.get(0).text.contains("The 7-day average is the plain average of the 7 days before yesterday"));
        T.ok(what + ": ring", last(r).ring && last(r).text.contains("Faint track only = not scored"));
    }
    static void stress() {
        List<long[]> runs = new ArrayList<>();
        runs.add(new long[] { DS + 3600L, DS + 3600L + 900L, 0, 1 }); runs.add(new long[] { DS + 5400L, DS + 9000L, 1, 0 }); runs.add(new long[] { DS + 9000L, DS + 20000L, 2, 1 });
        runs.add(new long[] { DS + 30000L, DS + 40000L, 2, 1 }); runs.add(new long[] { DS + 40000L, DS + 9 * 3600L + 600L, 0, 1 });      // the last run past now: cut at now, as the ring
        stressCheck("stress typical", src(18, 23.4, "low", 3, runs));
        T.eq("stress: 7-day average 23", "7-day average 23", keep(RingMeaning.stress(src(18, 23.4, "low", 3, runs))).get(0).sub);
        stressCheck("stress not scored", src(-1, 23.4, "", 3, new ArrayList<long[]>()));
        T.eq("stress not scored: dash", D, keep(RingMeaning.stress(src(-1, 23.4, "", 3, new ArrayList<long[]>()))).get(0).value);
        stressCheck("stress zero", src(0, 0, "low", 3, new ArrayList<long[]>()));
        List<long[]> all = new ArrayList<>(); all.add(new long[] { DS, DS + 9 * 3600L, 0, 1 });
        stressCheck("stress large", src(100, 99.6, "high", 3, all));
        stressCheck("stress v2", src(40, Double.NaN, "medium", 2, runs));
        T.ok("stress v2: per 5 minutes", last(keep(RingMeaning.stress(src(40, Double.NaN, "medium", 2, runs)))).text.contains("per 5 minutes"));
        // the level words at the edges (StressV3 -> StressModel.levelOf, no 7-day average yet: '<level> today')
        int[] e = { 19, 20, 49, 50, 0, 100 }; String[] w = { "low today", "medium today", "medium today", "high today", "low today", "high today" };
        for (int k = 0; k < e.length; k++) {
            StressV3.Result sr = new StressV3.Result(); sr.today = e[k]; sr.week = Double.NaN; sr.dayStart = DS; sr.nowT = DS + 6 * 3600L;
            StressSource v3 = new StressSource.V3(sr); stressCheck("stress edge " + e[k], v3);
            T.eq("stress edge " + e[k] + " word", w[k], keep(RingMeaning.stress(v3)).get(0).sub);
        }
        T.eq("stress null: number only", 1, keep(RingMeaning.stress(null)).size());
    }

    // ------------------------------------------------------------------ fatigue
    static FatigueV2.Result fr(int j, double score, double[] lane, double[] pts) {
        FatigueV2.Result r = new FatigueV2.Result(); r.score = score; r.at = DS - (13 - j) * 86400L + 6 * 3600L;
        for (int g = 0; g < 4; g++) { r.lane[g] = lane[g]; r.lanePts[g] = pts[g]; r.laneFull[g] = g != 2; }
        return r;
    }
    static String fatChipOf(RingMeaning.Row r) { return D.equals(r.value) ? r.sub : r.value + (r.sub.isEmpty() ? "" : " · " + r.sub); }
    static void fatigueCheck(String what, FatigueV2.Result[] days) {
        LaneRingLayout.Model m = LaneRingLayout.fatigue(days, DS + 6 * 3600L, UTC);
        List<RingMeaning.Row> r = keep(RingMeaning.fatigue(days));
        T.eq(what + ": 6 rows", 6, r.size()); T.eq(what + ": big", m.big, r.get(0).value); T.eq(what + ": sub", m.sub, r.get(0).sub);
        for (int k = 0; k < 4; k++) { T.eq(what + ": chip " + k, m.chip[k], fatChipOf(r.get(k + 1))); T.eq(what + ": lane " + k, m.lanes[k].name, r.get(k + 1).label); T.eq(what + ": colour " + k, m.lanes[k].col, r.get(k + 1).col); }
        T.ok(what + ": ring: days and dot levels", last(r).ring && last(r).text.startsWith(days == null || days.length == 0 ? "Up to the last 14 days" : "The last " + days.length + " days") && last(r).text.contains("teal under 30, olive 30 to 59, magenta 60 and over"));
    }
    static FatigueV2.Result[] fdays(double score, double[] lane, double[] pts) {
        FatigueV2.Result[] d = new FatigueV2.Result[14];
        for (int j = 0; j < 14; j++) d[j] = fr(j, j == 13 ? score : 20 + j, j == 13 ? lane : new double[] { 10, 20, 30, 40 }, j == 13 ? pts : new double[] { 1, 2, 3, 4 });
        return d;
    }
    static void fatigue() {
        FatigueV2.Result[] d = fdays(24.4, new double[] { 63.4, 12.6, Double.NaN, 0 }, new double[] { 12.44, 3.15, Double.NaN, 0 });
        d[13].addedToday = 7.44;
        fatigueCheck("fatigue typical", d);
        List<RingMeaning.Row> r = keep(RingMeaning.fatigue(d));
        T.eq("fatigue: 24", "24", r.get(0).value); T.eq("fatigue: low", "low", r.get(0).sub);
        T.eq("fatigue: sleep lane 63 · 12.4 pts", "63", r.get(1).value); T.eq("fatigue: points 1 dp", "12.4 pts", r.get(1).sub);
        T.eq("fatigue: body signs not worked out", "not worked out", r.get(3).sub); T.eq("fatigue: zero lane", "0.0 pts", r.get(4).sub);
        T.ok("fatigue: added today 1 dp", r.get(0).text.contains("Today alone has added 7.4 points"));
        String every = " points when every part is there (more when a part has no value";
        T.ok("fatigue: group points from FatigueV2.WEIGHT, 'when every part is there'", r.get(1).text.startsWith("up to 35" + every) && r.get(2).text.startsWith("up to 25" + every) && r.get(3).text.startsWith("up to 25" + every) && r.get(4).text.startsWith("up to 15" + every));
        T.ok("fatigue: the page text says a missing part's weight moves", r.get(0).text.contains("day stress 15 when every part is there (a part with no value hands its weight to the parts present"));
        // level words at the edges
        double[] e = { 29.4, 29.5, 30, 59.4, 59.5, 60, 0, 100 }; String[] big = { "29", "30", "30", "59", "60", "60", "0", "100" };
        String[] w = { "low", "moderate", "moderate", "moderate", "high", "high", "low", "high" };
        for (int k = 0; k < e.length; k++) {
            FatigueV2.Result[] q = fdays(e[k], new double[] { 0, 0, 0, 0 }, new double[] { 0, 0, 0, 0 });
            fatigueCheck("fatigue edge " + e[k], q);
            List<RingMeaning.Row> x = keep(RingMeaning.fatigue(q)); T.eq("fatigue edge " + e[k] + " value", big[k], x.get(0).value); T.eq("fatigue edge " + e[k] + " word", w[k], x.get(0).sub);
        }
        FatigueV2.Result[] ns = fdays(Double.NaN, new double[] { 63.4, 12.6, 5, 1 }, new double[] { 12.44, 3.15, 1, 0.2 });
        fatigueCheck("fatigue not scored", ns);
        T.eq("fatigue not scored: dash", D, keep(RingMeaning.fatigue(ns)).get(0).value); T.eq("fatigue not scored: lane score only", "", keep(RingMeaning.fatigue(ns)).get(1).sub);
        fatigueCheck("fatigue none", new FatigueV2.Result[0]);
        T.eq("fatigue null = none", RingMeaning.all(keep(RingMeaning.fatigue(new FatigueV2.Result[0]))), RingMeaning.all(keep(RingMeaning.fatigue(null))));
        FatigueV2.Result[] lg = fdays(100, new double[] { 100, 100, 100, 100 }, new double[] { 35, 25, 25, 15 }); lg[13].addedToday = 20;
        fatigueCheck("fatigue large", lg);
    }

    // ------------------------------------------------------------------ heart watch
    static AlertEngine.Result hw(int tier, int irr, int early, int reg, int unjudged) {
        AlertEngine.Result a = new AlertEngine.Result(); a.tier = tier; a.winNow = DS + 10 * 3600L; a.score = tier == AlertEngine.NONE ? Double.NaN : 20 + 25 * tier;
        long t = a.winNow - 86400L + 600L;
        for (int i = 0; i < irr; i++, t += 300L) a.win24.add(new long[] { t, 60, 60, 70, 2 | 4 });
        for (int i = 0; i < early; i++, t += 300L) a.win24.add(new long[] { t, 60, 60, 70, 16 | 4 });
        for (int i = 0; i < reg; i++, t += 300L) a.win24.add(new long[] { t, 60, 60, 70, 4 });
        for (int i = 0; i < unjudged; i++, t += 300L) a.win24.add(new long[] { t, 60, 60, 70, 0 });
        return a;
    }
    static void hwCheck(String what, AlertEngine.Result a) {
        LaneRingLayout.Model m = LaneRingLayout.heartWatch(a, DS + 10 * 3600L, UTC);
        List<RingMeaning.Row> r = keep(RingMeaning.heartWatch(a));
        T.eq(what + ": 5 rows", 5, r.size()); T.eq(what + ": big", m.big, r.get(0).value); T.eq(what + ": sub", m.sub, r.get(0).sub); T.eq(what + ": colour = sphere's", m.col, r.get(0).col);
        for (int k = 0; k < 3; k++) { T.eq(what + ": chip " + k, m.chip[k], r.get(k + 1).value + " " + r.get(k + 1).sub); T.eq(what + ": lane " + k, m.lanes[k].name, r.get(k + 1).label); }
        T.ok(what + ": ring", last(r).ring && last(r).text.contains("not an ECG"));
    }
    static void heartWatch() {
        AlertEngine.Result a = hw(AlertEngine.GREEN, 3, 1, 10, 2);
        hwCheck("hw typical", a);
        List<RingMeaning.Row> r = keep(RingMeaning.heartWatch(a));
        T.eq("hw: OK", "OK", r.get(0).value); T.eq("hw: all usual", "all usual", r.get(0).sub); T.eq("hw: 3 windows", "3", r.get(1).value); T.eq("hw: 0:15", "windows · 0:15", r.get(1).sub);
        T.eq("hw: one window", "window · 0:05", r.get(2).sub);
        T.ok("hw: the three checks now", r.get(0).text.contains("Now: pulse rhythm not enough data, heart rate at rest not enough data, night signs not enough data."));
        a.rhythm.tier = AlertEngine.WATCH; a.rest.tier = AlertEngine.GREEN; a.drift.tier = AlertEngine.CHECK;
        T.ok("hw: tiers in words", keep(RingMeaning.heartWatch(a)).get(0).text.contains("Now: pulse rhythm WATCH, heart rate at rest usual, night signs CHECK."));
        T.ok("hw: irregular rule from AlertEngine", r.get(1).text.contains("2 or more = WATCH; 3 in a row or 6 or more = CHECK"));
        hwCheck("hw watch", hw(AlertEngine.WATCH, 2, 0, 0, 0)); hwCheck("hw check", hw(AlertEngine.CHECK, 6, 0, 1, 0));
        hwCheck("hw learning", hw(AlertEngine.NONE, 0, 0, 0, 0)); hwCheck("hw null", null);
        T.eq("hw null: dash", D, keep(RingMeaning.heartWatch(null)).get(0).value);
        hwCheck("hw large", hw(AlertEngine.GREEN, 0, 0, 288, 0));
    }

    // ------------------------------------------------------------------ trends
    static void trends() {
        TrendsRing.Model m = new TrendsRing.Model(); m.clear = 2; m.slight = 1; m.judged = 14; m.learning = 3; m.old = 2; m.none = 2;
        List<RingMeaning.Row> r = keep(RingMeaning.trends(m));
        T.eq("trends: 5 rows", 5, r.size()); T.eq("trends: big", TrendsRing.big(m), r.get(0).value); T.eq("trends: cap", TrendsRing.cap(m), r.get(0).sub); T.eq("trends: colour", TrendsRing.COLOR, r.get(0).col);
        T.eq("trends: inside", "11", r.get(1).value); T.eq("trends: slight", "1", r.get(2).value); T.eq("trends: hollow", "7", r.get(3).value);
        T.ok("trends: ring", last(r).ring && last(r).text.contains("up to 2 band widths"));
        List<RingMeaning.Row> n = keep(RingMeaning.trends(null));
        T.eq("trends null: big", TrendsRing.big(null), n.get(0).value); T.eq("trends null: cap", TrendsRing.cap(null), n.get(0).sub); T.eq("trends null: dash", D, n.get(1).value);
        TrendsRing.Model l = new TrendsRing.Model(); l.learning = 21;
        List<RingMeaning.Row> lr = keep(RingMeaning.trends(l)); T.eq("trends learning: dash", D, lr.get(0).value); T.eq("trends learning: word", "learning", lr.get(0).sub); T.eq("trends learning: 21 hollow", "21", lr.get(3).value);
        TrendsRing.Model z = new TrendsRing.Model(); z.judged = 21; List<RingMeaning.Row> zr = keep(RingMeaning.trends(z));
        T.eq("trends none outside: 0", "0", zr.get(0).value); T.eq("trends: of 21", "of 21 clearly outside", zr.get(0).sub); T.eq("trends: 21 inside", "21", zr.get(1).value);
    }

    // ------------------------------------------------------------------ the dot ring (no lane model): its number and caption only
    static void plain() {
        String[] name = { "Recovery", "Effort", "Active", "Sleep", "Stress", "Fatigue", "Heart Watch" };
        for (int i = 0; i < 7; i++) {
            List<RingMeaning.Row> r = keep(RingMeaning.plain(i, "12", "cap " + i));
            T.eq("plain " + i + ": one row", 1, r.size()); T.eq("plain " + i + ": value as given", "12", r.get(0).value); T.eq("plain " + i + ": caption as given", "cap " + i, r.get(0).sub);
            T.eq("plain " + i + ": name", name[i], r.get(0).label); T.ok("plain " + i + ": says something", r.get(0).text.length() > 40); T.ok("plain " + i + ": no ring row", !r.get(0).ring);
            T.eq("plain " + i + ": null = dash", D, keep(RingMeaning.plain(i, null, null)).get(0).value);
        }
    }

    // ------------------------------------------------------------------ words: no NaN / null / format codes, plain, short, no population figures or medical claims
    /** review 8: the value column (78 dp) keeps one line at any font size, 9-17 sp. A fake font: width = characters x sp x 0.55 x density x font scale. */
    static void fit() {
        final float dens = 2.625f, col = 78f * dens;
        final float[] scale = { 1f };
        RingMeaningView.Measure m = new RingMeaningView.Measure() { @Override public float width(String s, float sp) { return s.length() * sp * 0.55f * dens * scale[0]; } };
        T.near("fit: '57%' stays 17 sp", 17f, RingMeaningView.fitSp("57%", RingMeaningView.valueSp("57%"), col, m), 0);
        T.near("fit: '12 / 10 / 3' 13 -> 12.5 sp to fit", 12.5f, RingMeaningView.fitSp("12 / 10 / 3", RingMeaningView.valueSp("12 / 10 / 3"), col, m), 0);
        scale[0] = 2f;
        float sp = RingMeaningView.fitSp("6 h 15", RingMeaningView.valueSp("6 h 15"), col, m);
        T.ok("fit: '6 h 15' at 2 x font shrinks until it fits on one line (" + sp + " sp)", sp == 11.5f && m.width("6 h 15", sp) <= col && m.width("6 h 15", sp + 0.5f) > col);
        T.near("fit: never under 9 sp", 9f, RingMeaningView.fitSp("123456789012345678", 17f, col, m), 0);
        T.near("fit: never over 17 sp", 17f, RingMeaningView.fitSp("1", 30f, col, m), 0);
        T.near("fit: no measure = the start size", 14.5f, RingMeaningView.fitSp("15 h 00", 14.5f, col, null), 0);
        String src = "";
        try { src = T.text("app/src/main/java/com/noop/mgecg/RingMeaningView.java"); } catch (Exception e) { }
        T.ok("fit: the value TextView is one line (setMaxLines(1), setSingleLine(true)) and sized by fitSp", src.contains("val.setMaxLines(1); val.setSingleLine(true);") && src.contains("val.setTextSize(fitSp("));
    }

    static void words() {
        Pattern bad = Pattern.compile("NaN|null|Infinity|%(\\.\\d)?[dsf]\\b|%%|\\{\\}");
        Pattern norm = Pattern.compile("(?i)\\bnormal\\b|healthy|adult|\\bshould\\b|diagnos|disease|atrial|fibrillation|population|other people's numbers|average person|guideline");
        int rows = 0, ringLists = 0, bad1 = 0, norm1 = 0, longT = 0, ringWrong = 0; String eg = "";
        for (List<RingMeaning.Row> l : ALL) {
            int rr = 0; for (int k = 0; k < l.size(); k++) { RingMeaning.Row x = l.get(k); if (x.ring) { rr++; if (k != l.size() - 1) ringWrong++; } }
            if (rr > 1) ringWrong++; if (rr == 1) ringLists++;
            for (RingMeaning.Row x : l) {
                rows++;
                String s = x.value + "|" + x.sub + "|" + x.label + "|" + x.text;
                if (bad.matcher(s).find()) { bad1++; eg = s; }
                if (norm.matcher(x.text).find()) { norm1++; eg = x.text; }
                if (x.text.length() > 460) { longT++; eg = x.text.length() + ": " + x.text; }
                if (System.getProperty("meaning.words") != null) System.out.println(x.text.length() + "  " + x.label + ": " + x.text);
                if (!x.ring && (x.label.isEmpty() || x.text.isEmpty() || x.value.isEmpty())) { bad1++; eg = "empty: " + s; }
                if (x.ring && !x.value.isEmpty()) { bad1++; eg = "ring with a value"; }
            }
        }
        T.ok("words: rows checked " + rows, rows > 300);
        T.eq("words: no NaN / null / format code / empty field " + eg, 0, bad1);
        T.eq("words: no population figures or medical claims " + eg, 0, norm1);
        T.eq("words: short (460 characters a row at most) " + eg, 0, longT);
        T.eq("words: at most one THE RING row, always last", 0, ringWrong);
        T.ok("words: lane pages end with THE RING (" + ringLists + ")", ringLists > 40);
        T.eq("title", "WHAT THE NUMBERS MEAN", RingMeaning.TITLE);
        T.eq("ring word", "THE RING", RingMeaning.RING);
        RingMeaning.Row x = RingMeaning.lane("5 min", "usual 6", "Stress", "minutes.", 1);
        T.eq("spoken row", "5 min, usual 6. Stress: minutes.", x.spoken());
    }

    // ------------------------------------------------------------------ source: purity, one card per page, one hook
    static int count(String s, String what) { int n = 0, i = 0; while ((i = s.indexOf(what, i)) >= 0) { n++; i += what.length(); } return n; }
    static void source() throws Exception {
        String rm = T.text("app/src/main/java/com/noop/mgecg/RingMeaning.java");
        T.ok("RingMeaning has no android. reference", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(rm).find());
        T.ok("RingMeaning reads no data (no Cursor, query, db, prefs, File)", !Pattern.compile("Cursor|rawQuery|SQLiteDatabase|getSharedPreferences|new File|DayLog\\.|ActivityStore\\.").matcher(rm).find());
        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java");
        String page = method(ha, "private View ringPageView(final int i)");
        T.ok("ringPageView found", page.length() > 1000);
        T.eq("ring pages: the card is added once (pages 0-6 share ringPageView)", 1, count(page, "addMeaning("));
        int top = page.indexOf("col.addView(top, lp(-1, -2, 14));"), am = page.indexOf("addMeaning(col, i, d, lm, daily, nightB);"), xr = page.indexOf("XrefCard.addTo(this, col)"), cc = page.indexOf("LinearLayout c = card(16);");
        T.ok("card sits right under the ring card (its chips), before 'how it is worked out'", top > 0 && am > top && xr > am && cc > xr);
        T.ok("nothing but the card and the hook between the ring card and 'how it is worked out'", page.substring(top, cc).split("\n").length == 4);
        T.eq("one hook for builder X in the app", 1, count(ha, "XrefCard.addTo("));
        String hookLine = page.substring(page.lastIndexOf('\n', xr) + 1, page.indexOf('\n', xr));
        T.ok("hook: Recovery page only, guarded, marked", hookLine.contains("if (i == 0)") && hookLine.contains("catch (Throwable") && hookLine.contains("MEANING 0.129.0") && hookLine.contains("HOOK"));
        String add = method(ha, "private void addMeaning(");
        for (String f : new String[] { "RingMeaning.sphere(", "RingMeaning.recovery30(", "RingMeaning.recoveryV1(", "RingMeaning.plain(0", "RingMeaning.sleep(", "RingMeaning.plain(3", "RingMeaning.plain(i",
                "RingMeaning.effort(", "RingMeaning.active(", "RingMeaning.stress(", "RingMeaning.fatigue(", "RingMeaning.heartWatch(" })
            T.eq("addMeaning calls " + f + " once", 1, count(add, f));
        T.eq("addMeaning adds one card", 1, count(add, "RingMeaningView.card("));
        T.ok("addMeaning reads nothing new", !Pattern.compile("rawQuery|DayLog\\.|DailyData\\.load|getSharedPreferences|new Thread").matcher(add).find());
        String ts = T.text("app/src/main/java/com/noop/mgecg/TrendsScreen.java");
        String show = method(ts, "static void show(final Activity a, final HealthModel.Data d, boolean ring)");
        T.eq("Trends ring page: one card", 1, count(show, "RingMeaningView.box("));
        T.eq("Trends ring page: filled from the ring's model", 1, count(show, "RingMeaningView.fill(meanV[0], RingMeaning.trends(rm))"));
        int rc = show.indexOf("col.addView(rc, HeartGraph.lp(a, -1, -2, 16));"), bx = show.indexOf("RingMeaningView.box("), sg = show.indexOf("final LinearLayout seg");
        T.ok("Trends card right under the ring card, only with the ring", rc > 0 && bx > rc && sg > bx && show.lastIndexOf("if (ring) {", bx) > 0);
        String xc = T.text("app/src/main/java/com/noop/mgecg/XrefCard.java");
        T.ok("XrefCard: static addTo(Activity, ViewGroup) (integrated: builder X card)", java.util.regex.Pattern.compile("static void addTo\\(Activity \\w+, ViewGroup \\w+\\)").matcher(xc).find());
        T.ok("XrefCard / hook: no reflection", !xc.contains("Class.forName") && !xc.contains("java.lang.reflect") && !hookLine.contains("forName"));
        String rv = T.text("app/src/main/java/com/noop/mgecg/RingMeaningView.java");
        T.ok("card heading from RingMeaning.TITLE, app look (glass, font, muted)", rv.contains("RingMeaning.TITLE") && rv.contains("glass(c, 22)") && rv.contains("font(c, weight)") && rv.contains("UxKit.muted"));
        for (String f : new String[] { "RingMeaning.java", "RingMeaningView.java", "XrefCard.java", "HealthActivity.java", "TrendsScreen.java" })
            T.ok(f + ": FILE VERSION 0.129.0 header", T.text("app/src/main/java/com/noop/mgecg/" + f).contains("// FILE VERSION 0.129.0 (10 Dec 2026"));
    }

    // ------------------------------------------------------------------ guard: the ring / chip / Z / page methods as in 0.128.0
    /** The text of the member whose declaration contains sig: from the start of that line to its matching closing brace (strings, chars and comments skipped); "" when not found. */
    static String method(String src, String sig) {
        int at = src.indexOf(sig); if (at < 0) return "";
        int ls = src.lastIndexOf('\n', at) + 1, i = src.indexOf('{', at), depth = 0;
        if (i < 0) return "";
        for (int k = i; k < src.length(); k++) {
            char ch = src.charAt(k);
            if (ch == '"' || ch == '\'') { char q = ch; for (k++; k < src.length() && src.charAt(k) != q; k++) if (src.charAt(k) == '\\') k++; continue; }
            if (ch == '/' && k + 1 < src.length() && src.charAt(k + 1) == '/') { k = src.indexOf('\n', k); if (k < 0) return ""; continue; }
            if (ch == '/' && k + 1 < src.length() && src.charAt(k + 1) == '*') { k = src.indexOf("*/", k + 2); if (k < 0) return ""; k++; continue; }
            if (ch == '{') depth++;
            else if (ch == '}' && --depth == 0) return src.substring(ls, k + 1);
        }
        return "";
    }
    /** The text without this build's lines: every line marked 'MEANING 0.129.0' and every block between '>>> MEANING 0.129.0' and '<<< MEANING 0.129.0'. */
    static String strip(String s) {
        List<String> keep = new ArrayList<>(); boolean in = false;
        for (String l : s.split("\n", -1)) {
            if (l.contains(">>> MEANING 0.129.0")) { in = true; continue; }
            if (l.contains("<<< MEANING 0.129.0")) { in = false; continue; }
            if (in || l.contains("MEANING 0.129.0")) continue;
            keep.add(l);
        }
        return String.join("\n", keep);
    }
    /** How many lines strip() takes out. */
    static int stripped(String s) { return s.split("\n", -1).length - strip(s).split("\n", -1).length; }
    static String sha(String s) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)); StringBuilder b = new StringBuilder();
        for (int i = 0; i < 8; i++) b.append(String.format("%02x", d[i] & 255)); return b.toString();
    }
    /** {file, member declaration ('*' = the whole file), SHA-256 (first 8 bytes) of its text in 0.128.0 (b128/base2), strip first (1) or not (0)}. */
    static final String[][] GUARD = {
            { "HealthActivity.java", "private View ringPageView(final int i)", "ecabf1fc426ffa31", "1" },      // 0.131.0 (RINGSIZE): hash renewed on purpose: card padding 18 -> 12 and ring box (w - 60, 352) in place of (w - 72, 340), and lm.page = true before the lane / daily ring view is built (thicker bands on the page ring); the addMeaning call and every drawing step are unchanged (git diff 2b2cce5)
            { "HealthActivity.java", "private RingUnits.Units ringUnits(int i, HealthModel.Data d)", "ab07c56946a432c9", "0" },
            { "HealthActivity.java", "private View colourKey(LaneRingLayout.Model lm)", "723c23fd51035a3f", "0" },
            { "HealthActivity.java", "private LaneRingLayout.Model laneModel(int i, HealthModel.Data d)", "9bf3921760e2ffea", "0" },
            { "HealthActivity.java", "private LaneRingLayout.Model[] gridModels(HealthModel.Data d, String sleepBig)", "bd1f2f3381945cab", "0" },
            { "HealthActivity.java", "private View laneChips(LaneRingLayout.Model m)", "965028ff24704ab2", "0" },
            { "HealthActivity.java", "private void dailyLoadIfStale()", "e5e6a1e3895685c6", "0" },
            { "HealthActivity.java", "private void buildZ(LinearLayout box, DailySphere.In in, HealthModel.Data d)", "23d194b82d8ba080", "0" },
            { "HealthActivity.java", "private View stageChips(long[] secs, List<StageRingLayout.Block> bl, int mode)", "60141b0e44b4d23b", "0" },
            { "HealthActivity.java", "private List<StageRingLayout.Block> nightBlocks(HealthModel.Data d)", "e54f900e5bcde838", "0" },
            { "HealthActivity.java", "private void fillRecovery(LinearLayout c, TodayModel.Day day)", "b3a2f3588699d209", "0" },      // 0.141.0 (SLEEPPOLISH): hash renewed on purpose (was a08c130a4b9aa1e2): two lines, the settle row reads SleepNight.SETTLE_LABEL with SETTLE_NOTE and the breathing row SleepNight.brLabel (each old line kept as a was-comment); 0.130.0: hash renewed on purpose: one line, 'Missing for this night' lists SpO2 on validWindows == 0 (git diff 2b2cce5: that line only)
            { "HealthActivity.java", "private void fillRecoveryV2(LinearLayout c,", "42f746f8c94bb60b", "0" },      // 0.141.0 (SLEEPPOLISH): hash renewed on purpose (was 048ef843ecc28b53): part by part skips weight-0 parts (RecoveryV2.counts), the breathing line gets SleepNight.brSourceTail, SHOWN, NOT COUNTED loops over every part with no weight (HR settling first, with RecoveryV2.SETTLE_WHY), the closing note = RecoveryV2.notCountedText + qualityText
            { "HealthActivity.java", "private void fillEffort(LinearLayout c,", "01ab0bdd4bf1c6cb", "0" },
            { "HealthActivity.java", "private void fillActiveRing(LinearLayout c)", "30a4663c6fb82e2a", "0" },
            { "HealthActivity.java", "private void fillStress(LinearLayout c,", "1cc0acb0b204d526", "0" },
            { "HealthActivity.java", "private void fillStressV3(LinearLayout c,", "f2a6e69870d7d9f1", "0" },
            { "HealthActivity.java", "private void fillFatigue(LinearLayout c,", "db3e9463ced619f4", "0" },
            { "HealthActivity.java", "private void fillFatigueV2(LinearLayout c,", "7d0de1d8b6b3b3ad", "0" },
            { "HealthActivity.java", "private void fillHeartWatch(LinearLayout c,", "d8b082fc222dae30", "0" },
            { "HealthActivity.java", "private void fillSleep(LinearLayout c,", "507f9af36d4efa34", "0" },      // 0.144.0 REVIEWFIX: hash renewed on purpose (was 86381c9e9b7ea575): the rule-16 sentence says the walking limit as min(5 %, 90 s). 0.144.0 TEXTS: hash renewed on purpose (was ae6b02c1b9a01036): the rule-16 sentence, the movement-alone note, the nap note's up-state length and the placement note (four tagged lines, three was-lines; nothing else). 0.141.0 (SLEEPPOLISH): hash renewed on purpose (was f0adbe72ae79eb5d): three lines, the settle row and the no-mask awake row read SleepNight.SETTLE_LABEL / settleText with SETTLE_NOTE, the breathing row SleepNight.brLabel (each old line kept as a was-comment)
            { "HealthActivity.java", "private View todayTab()", "8694197d50bb8522", "0" },      // 0.141.0 (DAYLIVE): hash renewed on purpose: one line added after the 'Last night' row block, col.addView(breathRow(d), lp(-1, -2, 10)) (Today's Breathing row; DayBreathTest checks its place); nothing else in the member changed (git diff 2523a39). Before: 0.131.0 (HOMEORDER): hash renewed on purpose: the quickRow() (Start ECG + last reading) line moved from under the greeting to under the You slept card; nothing else in the member changed (git diff 2b2cce5)
            { "TrendsScreen.java", "static void show(final Activity a, final HealthModel.Data d, boolean ring)", "ac8ff9c76323af3b", "1" },      // 0.130.0 (TRENDSSTALL): hash renewed on purpose: the rhythm call left the main thread (one line out before the first render, one background-thread block in after it); nothing else in the member changed (git diff 2b2cce5)
            { "LaneRingLayout.java", "static List<Op> render(Model m,", "dd4aa5ed06709c81", "0" },      // 0.131.0 (RINGSIZE): hash renewed on purpose: the one geom( call takes m.page && labels (thicker bands on a ring page's big ring; false for every other ring, so RingOpsTest's frozen draw steps are unchanged); nothing else in the member changed (git diff 2b2cce5)
            { "LaneRingLayout.java", "static Model rest(", "5884baec97883e33", "0" },
            { "LaneRingLayout.java", "static Model recovery(", "7e26b3fae68e6d95", "0" },
            { "LaneRingLayout.java", "static Model effort(", "ed56a938987faea7", "0" },
            { "LaneRingLayout.java", "static Model active(", "1509030f1e77bfb5", "0" },
            { "LaneRingLayout.java", "static Model stress(", "4e203878ce579029", "0" },
            { "LaneRingLayout.java", "static Model fatigue(", "2a28ce0624338778", "0" },
            { "LaneRingLayout.java", "static Model heartWatch(", "c01bdf5a8ab9a817", "0" },
            { "LaneRingLayout.java", "static Model gridOf(", "14e9d207573868a3", "0" },
            { "LaneRingLayout.java", "static String stressSub(", "a487c4c2fa11f685", "0" },
            { "LaneRingLayout.java", "static String fatChip(", "f129db943b9d8524", "0" },
            { "DailySphere.java", "static LaneRingLayout.Model model(In in)", "304d4147cbe9b9c9", "0" },
            { "DailySphere.java", "static String[] chips(In in)", "49e6eeb97ba01b16", "0" },
            { "DailySphere.java", "static String legend()", "58bbfe3acd3cd247", "0" },
            { "DailySphere.java", "static List<String[]> twoDays(", "cd622699f907649c", "0" },
            { "DailySphere.java", "static List<String[]> fatLanes(", "51fda38c1c245d13", "0" },
            { "TrendsRing.java", "static String big(Model m)", "20cadb9df1dc2c1f", "0" },
            { "TrendsRing.java", "static String cap(Model m)", "ad7bd32b2bfe2140", "0" },
            { "TrendsRing.java", "static String outsideLine(Model m)", "d051653f9459b013", "0" },
            { "TrendsRing.java", "static Model build(", "8e9de98f76a08351", "0" },
            { "StageRingLayout.java", "static String chipLine(long secs, int pct)", "9bc30ab5c4c4667a", "0" },
            { "StageRingLayout.java", "static int[] percents(long[] secs)", "133033e64f2d9ba0", "0" },
            { "LaneRingView.java", "*", "9fa50872c7e0339b", "0" },
            { "DailySphereView.java", "*", "5eb799a3b5e0d558", "0" },
            { "NightRingView.java", "*", "51f6f7c3b31d6e24", "0" },
    };
    static void guard() throws Exception {
        String base = System.getProperty("meaning.base", ""); boolean print = "1".equals(System.getProperty("meaning.print"));
        int checked = 0;
        for (String[] g : GUARD) {
            // was: String cur = T.text("app/src/main/java/com/noop/mgecg/" + g[0]).replace("\r\n", "\n");      // 0.145.0 STILLDAY (was)
            String cur = UpdateCheckTest.un145(T.text("app/src/main/java/com/noop/mgecg/" + g[0]).replace("\r\n", "\n"));      // 0.145.0 STILLDAY: the 0.145.0 lines out first
            String now = "*".equals(g[1]) ? cur : method(cur, g[1]);
            if ("1".equals(g[3])) {
                int want = g[1].startsWith("private View ringPageView") ? 2 : g[1].startsWith("static void show(") ? 3 : -1;
                T.eq("guard: lines of this build stripped from " + g[0] + " " + g[1] + " (2 in ringPageView, 3 in TrendsScreen.show; more = a change hidden from the guard)", want, stripped(now));
                now = strip(now);
            }
            T.ok("guard: found " + g[0] + " " + g[1], now.length() > 20);
            if (!base.isEmpty()) {
                String bs = new String(java.nio.file.Files.readAllBytes(new java.io.File(base, "app/src/main/java/com/noop/mgecg/" + g[0]).toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
                String was = "*".equals(g[1]) ? bs : method(bs, g[1]);
                T.eq("guard (live diff against " + base + "): " + g[0] + " " + g[1], was, now);
                if (print) System.out.println("            { \"" + g[0] + "\", \"" + g[1] + "\", \"" + sha(was) + "\", \"" + g[3] + "\" },");
            }
            T.eq("guard: " + g[0] + " " + g[1] + " as in 0.128.0", g[2], sha(now));
            checked++;
        }
        T.eq("guard: members checked", GUARD.length, checked);
    }
}
