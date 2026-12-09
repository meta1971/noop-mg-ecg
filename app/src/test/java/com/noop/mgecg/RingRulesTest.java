package com.noop.mgecg;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

/**
 * 0.126.0: the word and the number of a ring score never disagree. Every level, band and colour is judged on the whole number the screens print (RingRules.shown), not on the raw score.
 * Also: the Activity ring clamps to the 04:00 day (a finished day is the whole circle) and the Recovery ring carries its colour key.
 */
public final class RingRulesTest {
    private RingRulesTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("RingRulesTest");
        TimeZone utc = TimeZone.getTimeZone("UTC");

        // the printed number
        T.eq("shown 66.49", 66.0, RingRules.shown(66.49)); T.eq("shown 66.5", 67.0, RingRules.shown(66.5)); T.eq("shown 33.5", 34.0, RingRules.shown(33.5));
        T.ok("shown NaN stays NaN", Double.isNaN(RingRules.shown(Double.NaN)));
        T.eq("print and shown agree (66.55)", String.valueOf(Math.round(66.55)), String.valueOf((long) RingRules.shown(66.55)));
        T.eq("print and %.0f agree (66.5)", String.format(java.util.Locale.UK, "%.0f", 66.5), String.valueOf((long) RingRules.shown(66.5)));

        // Recovery bands: 67 / 34
        T.eq("rec 66.49 partly", 2, RecoveryV2.bandOf(66.49)); T.eq("rec 66.5 recovered", 3, RecoveryV2.bandOf(66.5)); T.eq("rec 66.55 recovered (prints 67)", 3, RecoveryV2.bandOf(66.55));
        T.eq("rec 33.49 not", 1, RecoveryV2.bandOf(33.49)); T.eq("rec 33.5 partly (prints 34)", 2, RecoveryV2.bandOf(33.5)); T.eq("rec 33.99 partly", 2, RecoveryV2.bandOf(33.99));
        T.eq("rec 0 not", 1, RecoveryV2.bandOf(0)); T.eq("rec 99 recovered", 3, RecoveryV2.bandOf(99)); T.eq("rec NaN not scored", 0, RecoveryV2.bandOf(Double.NaN));
        T.eq("rec band name 66.6", "Recovered", RecoveryV2.bandName(RecoveryV2.bandOf(66.6)));

        // Fatigue levels: 30 / 60
        for (Object[] c : new Object[][] { { 29.49, "low" }, { 29.5, "moderate" }, { 29.99, "moderate" }, { 30.0, "moderate" }, { 59.49, "moderate" }, { 59.5, "high" }, { 60.0, "high" }, { 0.0, "low" }, { Double.NaN, "" } }) {
            double s = (Double) c[0];
            T.eq("fatigue v2 level " + s, c[1], FatigueV2.levelOf(s)); T.eq("fatigue v1 level " + s, c[1], FatigueModel.levelOf(s));
        }
        T.eq("fatigue colour 29.4 calm", LaneRingLayout.CALM, LaneRingLayout.levelCol(29.4)); T.eq("fatigue colour 29.5 mid", LaneRingLayout.MID, LaneRingLayout.levelCol(29.5));
        T.eq("fatigue colour 59.4 mid", LaneRingLayout.MID, LaneRingLayout.levelCol(59.4)); T.eq("fatigue colour 59.5 hot", LaneRingLayout.HOT, LaneRingLayout.levelCol(59.5));
        T.eq("fatigue colour NaN pale", LaneRingLayout.PALE, LaneRingLayout.levelCol(Double.NaN));

        // the old dot rings and the screens' colours (RingUnits / DailyViews)
        T.eq("rec dot colour 66.5", RingUnits.OK, RingUnits.recoveryColor(66.5)); T.eq("rec dot colour 66.4", RingUnits.AMBER, RingUnits.recoveryColor(66.4));
        T.eq("rec dot colour 33.5", RingUnits.AMBER, RingUnits.recoveryColor(33.5)); T.eq("rec dot colour 33.4", RingUnits.RED, RingUnits.recoveryColor(33.4));
        T.eq("fat dot colour 29.5", RingUnits.AMBER, RingUnits.fatigueColor(29.5)); T.eq("fat dot colour 29.4", RingUnits.OK, RingUnits.fatigueColor(29.4));
        T.eq("fat dot colour 59.5", RingUnits.RED, RingUnits.fatigueColor(59.5));
        T.eq("plan 66.6 recovered", true, DailyViews.plan(66.6).startsWith("Recovered")); T.eq("plan 66.4 partly", true, DailyViews.plan(66.4).startsWith("Partly"));
        T.eq("plan 33.6 partly", true, DailyViews.plan(33.6).startsWith("Partly")); T.eq("plan 33.4 not", true, DailyViews.plan(33.4).startsWith("Not recovered"));
        T.eq("screen colour 66.6", DailyViews.OK, DailyViews.recoveryColor(66.6)); T.eq("screen colour 66.4", DailyViews.AMBER, DailyViews.recoveryColor(66.4));
        T.eq("screen colour 33.5", DailyViews.AMBER, DailyViews.recoveryColor(33.5)); T.eq("screen colour 33.4", DailyViews.RED, DailyViews.recoveryColor(33.4));

        // source guard: every comparison against a ring cut-off is made on a RingRules.shown value (same line or the line before)
        File dir = T.repo("app/src/main/java/com/noop/mgecg");
        File[] fs = dir.listFiles(); T.ok("sources found", fs != null && fs.length > 200);
        java.util.regex.Pattern cmp = java.util.regex.Pattern.compile("([\\w.]+(?:\\([^()]*\\))?)\\s*(<=|>=|<|>)\\s*(?:\\w+\\.)?(REC_HIGH_FROM|REC_LOW_FROM|FAT_LOW_BELOW|FAT_HIGH_FROM|LOW_BELOW|HIGH_FROM|LOW_FROM)\\b");
        int hits = 0; List<String> bad = new ArrayList<>();
        if (fs != null) { java.util.Arrays.sort(fs); for (File f : fs) {
            if (!f.getName().endsWith(".java")) continue;
            String[] ln = T.text("app/src/main/java/com/noop/mgecg/" + f.getName()).split("\n", -1);
            for (int i = 0; i < ln.length; i++) {
                String l = ln[i]; if (l.trim().startsWith("//") || l.trim().startsWith("*") || l.contains("static final double")) continue;
                java.util.regex.Matcher mt = cmp.matcher(l);
                while (mt.find()) {
                    if (f.getName().equals("DailySphereView.java") && l.contains("/ 100.0")) continue;      // the two guide lines are drawn at the cut-offs themselves
                    hits++; String left = mt.group(1);
                    boolean ok = left.matches("(?:\\w+\\.)*shown\\([^()]*\\)")                                            // RingRules.shown(x) < CUT
                            || (left.matches("\\w+") && l.contains(left + " = RingRules.shown(" + left + ")"));              // x = RingRules.shown(x); ... x < CUT on the same line
                    if (!ok) bad.add(f.getName() + ":" + (i + 1) + " [" + left + "]");
                }
            }
        } }
        T.ok("the guard sees the comparisons (" + hits + ")", hits >= 11);
        T.eq("every cut-off comparison is on the shown number " + bad, 0, bad.size());

        // the Activity ring: today is clamped to its own day, a finished day is the whole circle
        ActivityPlus.DayStats s = new ActivityPlus.DayStats(); s.dayStart = 1_790_049_600L;      // 04:00 UTC
        java.util.Arrays.fill(s.minState, (byte) 2); for (int i = 100; i < 160; i++) s.minState[i] = 3;
        LaneRingLayout.Model today = LaneRingLayout.active(s, s.dayStart + 5 * 3600L, 60, 90, utc);
        T.near("today a1 = now", s.dayStart + 5 * 3600L, today.a1, 0.5); T.eq("today t1 now", "now", today.t1); T.ok("today legend says to now", today.legend.contains("to now"));
        LaneRingLayout.Model past = LaneRingLayout.active(s, s.dayStart + 3 * 86400L, 60, 90, utc);
        T.near("past a1 = day end", s.dayStart + 86400L, past.a1, 0.5); T.eq("past t1 = 04:00", "04:00", past.t1); T.ok("past legend says whole day", past.legend.contains("round the whole day"));
        double blocked = 0; for (LaneRingLayout.Blk b : past.blocks) blocked += b.e - b.s;
        T.near("past day: the lanes hold all 1,440 minutes", 86400.0, blocked, 0.5);
        T.eq("past day desc names the day, not today", true, past.desc.contains("that day") && !past.desc.contains("today"));
        T.eq("today desc says today", true, today.desc.contains("today"));
        for (int px : new int[] { 300, 600, 900 }) {
            List<LaneRingLayout.Op> ops = LaneRingLayout.render(past, px, 2.6f, true, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886);
            boolean fin = !ops.isEmpty(); int t04 = 0;
            for (LaneRingLayout.Op o : ops) { if (Float.isNaN(o.x0) || Float.isNaN(o.y0) || Float.isNaN(o.r) || Float.isNaN(o.d0) || Float.isNaN(o.d1)) fin = false; if ("04:00".equals(o.text)) t04++; }
            T.ok("finished-day ring renders without NaN at " + px, fin); T.eq("both gap words read 04:00 at " + px, 2, t04);
        }
        LaneRingLayout.Model chg = LaneRingLayout.active(s, s.dayStart + 3 * 86400L, 60, 90, TimeZone.getTimeZone("Europe/London"));
        T.eq("finished-day end word = start word under a clock-change zone", chg.t0, chg.t1);
        LaneRingLayout.Model exact = LaneRingLayout.active(s, s.dayStart + 86400L, 60, 90, utc);
        T.near("exactly at the day end = whole day", s.dayStart + 86400L, exact.a1, 0.5); T.eq("exact t1", "04:00", exact.t1);
        LaneRingLayout.Model stale = LaneRingLayout.active(s, s.dayStart + 30L, 0, 90, utc);
        T.near("a first-minute model still has a minute", s.dayStart + 60L, stale.a1, 0.5);

        // the Recovery ring's colour key
        LaneRingLayout.Model rec = LaneRingLayout.recovery(new ArrayList<RecoveryV2.RingNight>(), 30, utc);
        T.ok("key present", rec.keyTxt != null && rec.keyCol != null && rec.keyTxt.length == rec.keyCol.length && rec.keyTxt.length == 10);
        T.eq("key swatches: band colours", java.util.Arrays.asList(LaneRingLayout.CALM, LaneRingLayout.MID, LaneRingLayout.HOT), java.util.Arrays.asList(rec.keyCol[1], rec.keyCol[2], rec.keyCol[3]));
        T.eq("key swatches: outer colours", java.util.Arrays.asList(LaneRingLayout.PALE, LaneRingLayout.CALM, LaneRingLayout.HOT, LaneRingLayout.SAND), java.util.Arrays.asList(rec.keyCol[5], rec.keyCol[6], rec.keyCol[7], rec.keyCol[8]));
        T.eq("key headings are colourless", java.util.Arrays.asList(0, 0, 0), java.util.Arrays.asList(rec.keyCol[0], rec.keyCol[4], rec.keyCol[9]));
        T.ok("key words carry the cut-offs", rec.keyTxt[1].contains("67") && rec.keyTxt[2].contains("34 to 66") && rec.keyTxt[3].contains("under 34"));
        T.ok("short legend names the geometry and the chips", rec.legendShort.contains("12 o'clock") && rec.legendShort.contains("Chips"));
        T.ok("the long legend is kept (description / export)", rec.legend.length() > rec.legendShort.length() && rec.legend.contains("green 67 and over"));
        T.ok("other rings carry no key", LaneRingLayout.active(s, s.dayStart + 3600L, 10, 90, utc).keyTxt == null);
        String act = T.text("app/src/main/java/com/noop/mgecg/ActivityActivity.java");
        T.ok("Activity ring fits the 18 dp column padding (width - 40 dp)", act.contains("widthPixels - dp(40), dp(340))") && !act.contains("widthPixels - dp(32)"));
        System.exit(T.done());
    }
}
