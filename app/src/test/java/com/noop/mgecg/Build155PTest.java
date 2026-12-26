package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

/** 0.155.0 (STRESSWHY): the line that says what drives a medium or high stretch. The minutes here are made for the rules only (known answers); the line was checked on real days off the repository. */
public final class Build155PTest {
    static final TimeZone UK = TimeZone.getTimeZone("Europe/London"); static final String SRC = "app/src/main/java/com/noop/mgecg/"; static final long DAY = 1790564400L;      // 04:00 in London

    public static void main(String[] z) throws Exception { T.suite("Build155PTest"); TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(UK); try { stretch(); number(); reasons(); words(); source(); } finally { TimeZone.setDefault(old); } System.exit(T.done()); }

    static StressV3.Minute min(long t, double hr, int score) { StressV3.Minute m = new StressV3.Minute(); m.t = t; m.hrN = 60; m.hr = m.hrS = (float) hr; m.score = score; m.hrPts = Math.max(0, score); return m; }
    /** 6 days of the same evening at 60 a minute, then today: 18:00 to 23:00 at 60, but 'up' a minute more from a to b (minutes after 18:00), scored 60. */
    static StressV3.Result made(int a, int b, double up) {
        StressV3.Result r = new StressV3.Result(); r.dayStart = DAY; r.nowT = DAY + 19 * 3600 - 60; long six = DAY + 14 * 3600;
        for (int d = 6; d >= 0; d--) for (int i = 0; i < 300; i++) { boolean in = d == 0 && i >= a && i < b; r.all.add(min(six - d * 86400L + 60L * i, 60 + (in ? up : 0), in ? 60 : 5)); } return r;
    }
    static StressWhy.Mark mark(int minAfter18, String k) { return new StressWhy.Mark(DAY + 14 * 3600 + 60L * minAfter18, k); }

    static void stretch() {
        T.ok("nothing without a result", StressWhy.find(null, UK) == null); T.ok("29 minutes: none", StressWhy.find(made(100, 129, 9), UK) == null); StressWhy.Stretch s = StressWhy.find(made(100, 130, 9), UK); T.ok("30 minutes: one", s != null && s.min == 30 && s.high == 30); T.eq("its times", "19:40 to 20:10, high", StressWhy.when(s, UK));
        T.eq("still going on", "Since 21:40, high", StressWhy.when(StressWhy.find(made(220, 300, 9), UK), UK));
        StressV3.Result r = made(100, 120, 9); for (StressV3.Minute m : r.all) { int i = (int) ((m.t - DAY - 14 * 3600) / 60); if (i >= 124 && i < 140) m.score = 30; } s = StressWhy.find(r, UK); T.ok("a pause of 4 minutes is bridged and not counted", s != null && s.min == 36 && s.high == 20); T.eq("half high or more", "19:40 to 20:20, high", StressWhy.when(s, UK));
        r = made(100, 120, 9); for (StressV3.Minute m : r.all) { int i = (int) ((m.t - DAY - 14 * 3600) / 60); if (i >= 128 && i < 148) m.score = 30; } T.ok("a pause of 8 minutes is not", StressWhy.find(r, UK) == null);
        r = made(100, 140, 9); r.nowT = DAY + 14 * 3600 + 60 * 140 + 6 * 3600 + 60; T.ok("over 6 hours ago: no more", StressWhy.find(r, UK) == null);
        r = made(100, 140, 9); r.dayStart = r.nowT; T.ok("only today's", StressWhy.find(r, UK) == null);
    }

    static void number() {
        StressWhy.Stretch s = StressWhy.find(made(100, 150, 11), UK); T.near("11 above the same hours of the days before", 11, s.above, 1e-6); T.eq("heart rate", 0, StressWhy.sign(s)); T.eq("the words", "Mostly your heart rate: 11 a minute above your usual for this hour.", StressWhy.drives(s));
        StressV3.Result r = made(100, 150, 11); double[] u = StressWhy.usual(r, 20, 0, DAY + 16 * 3600, UK); T.near("usual", 60, u[0], 1e-6); T.near("six days, three hours", 6 * 180, u[1], 0.1); T.ok("today is never part of the usual", StressWhy.usual(r, 20, 0, DAY - 5 * 86400L + 16 * 3600, UK)[1] < 200);
        for (StressV3.Minute m : r.all) if (m.t < DAY) m.load = 2; s = StressWhy.find(r, UK); T.ok("other movement is not compared: no number", Double.isNaN(s.above) && StressWhy.drives(s).contains("not known yet") && !StressWhy.above(s));
        r = made(100, 150, 11); for (StressV3.Minute m : r.all) if (m.t < DAY - 2 * 86400L) m.awake = false; T.ok("two days are too few", Double.isNaN(StressWhy.find(r, UK).above));
        r = made(100, 150, 11); for (StressV3.Minute m : r.all) m.load = 2; s = StressWhy.find(r, UK); T.ok("on the move is said", s.busy && StressWhy.line(s, null, UK).contains(StressWhy.BUSY));
        int[] was = new int[r.all.size()]; for (int i = 0; i < was.length; i++) was[i] = r.all.get(i).score; StressWhy.line(StressWhy.find(r, UK), null, UK); for (int i = 0; i < was.length; i++) if (was[i] != r.all.get(i).score) T.ok("no score changes", false);
        r = made(100, 150, 11); for (StressV3.Minute m : r.all) { m.hrPts = 5; m.hrvPts = 15; } s = StressWhy.find(r, UK); T.ok("HRV can be the sign", StressWhy.sign(s) == 1 && StressWhy.drives(s).startsWith("Mostly your heartbeat") && !StressWhy.above(s));
    }

    static List<StressWhy.Mark> l(StressWhy.Mark... m) { return new ArrayList<>(Arrays.asList(m)); }
    static void reasons() {
        StressWhy.Stretch s = StressWhy.find(made(120, 180, 9), UK); int st = 120; long now = DAY + 19 * 3600;      // 20:00 to 21:00
        T.eq("a meal 4 hours before", 1, StressWhy.reasons(s, l(mark(st - 240, "meal"))).size()); T.eq("one minute more: no", 0, StressWhy.reasons(s, l(mark(st - 241, "meal"))).size()); T.eq("a drink 6 hours", 1, StressWhy.reasons(s, l(mark(st - 360, "alcohol"))).size());
        T.eq("caffeine 3 hours, a workout 2", "1010", "" + StressWhy.reasons(s, l(mark(st - 180, "caffeine"))).size() + StressWhy.reasons(s, l(mark(st - 181, "caffeine"))).size() + StressWhy.reasons(s, l(mark(st - 120, "workout_end"))).size() + StressWhy.reasons(s, l(mark(st - 121, "workout_end"))).size());
        T.eq("inside, half of it or more after", 1, StressWhy.reasons(s, l(mark(st + 30, "meal"))).size()); T.eq("later: it cannot be the reason", 0, StressWhy.reasons(s, l(mark(st + 31, "meal"))).size()); T.eq("other marks are no reason", 0, StressWhy.reasons(s, l(mark(st, "stress"), mark(st, "bed"), mark(st, "symptom"), mark(st, "h10 lying"), mark(st, "workout_start"))).size());
        List<StressWhy.Mark> two = StressWhy.reasons(s, l(mark(st - 100, "carb_meal"), mark(st - 60, "meal"), mark(st - 30, "alcohol"))); T.ok("one of each sort, in time order", two.size() == 2 && two.get(0).kind.equals("meal") && two.get(1).kind.equals("alcohol")); T.eq("two at most", 2, StressWhy.reasons(s, l(mark(st - 60, "meal"), mark(st - 50, "caffeine"), mark(st - 30, "alcohol"))).size());
        StressWhy.Stretch c = StressWhy.find(made(120, 180, 2), UK); T.eq("close to the usual: no reason is looked for", 0, StressWhy.reasons(c, l(mark(st - 60, "meal"))).size());
        T.ok("I ate: when no reason is known", StressWhy.ask(s, l(), now) && StressWhy.ask(s, null, now)); T.ok("not when one is", !StressWhy.ask(s, l(mark(st - 60, "alcohol")), now)); T.ok("not when a meal of the last 4 hours is there", !StressWhy.ask(s, l(mark(st + 50, "carb_meal")), now)); T.ok("not when the rate is close to the usual", !StressWhy.ask(c, l(), now));
    }

    static void words() {
        StressWhy.Stretch s = StressWhy.find(made(140, 200, 11), UK); String a = StressWhy.line(s, l(mark(130, "meal")), UK), b = StressWhy.line(s, l(), UK), d = StressWhy.line(s, l(mark(130, "meal"), mark(135, "alcohol")), UK);
        T.eq("with a meal", "Mostly your heart rate: 11 a minute above your usual for this hour. You logged a meal at 20:10. A big meal can raise the heart rate for some hours. If you feel unwell, do not put it down to this.", a);
        T.eq("without a mark", "Mostly your heart rate: 11 a minute above your usual for this hour. A meal, a drink, heat or a cold can do this too. It does not mean that you feel stressed.", b);
        T.ok("two", d.contains("You logged a meal at 20:10 and a drink at 20:15. Both can raise the heart rate for some hours. " + StressWhy.UNWELL)); T.ok("the warning only where a cause is named", !b.contains(StressWhy.UNWELL));
        String c = StressWhy.line(StressWhy.find(made(140, 200, 1), UK), l(mark(130, "meal")), UK); T.ok("close to the usual: said, no cause", c.contains("close to your usual") && !c.contains("logged") && c.endsWith(StressWhy.NOT_FELT)); T.ok("below it: not above", StressWhy.drives(StressWhy.find(made(140, 200, -6), UK)).contains("not above your usual"));
        T.eq("summer time", "20:10", StressWhy.at(DAY + 14 * 3600 + 130 * 60, UK));
    }

    static void source() throws Exception {
        String h = T.text(SRC + "HealthActivity.java"), f = T.text(SRC + "StressFullActivity.java"), w = T.text(SRC + "StressWhyRow.java"), j = T.text(SRC + "StressWhy.java");
        T.ok("on the ring's page and full screen", h.contains("StressWhyRow.build(this, v, false)") && f.contains("StressWhyRow.build(this, v, true)")); T.ok("the reading is off the main thread", w.indexOf("new Thread(") > 0 && w.indexOf("new Thread(") < w.indexOf("StressWhy.find(") && w.indexOf("marks(app") > w.indexOf("DayLog.bg(")); T.ok("a second meal within half an hour is not written", w.indexOf("ms / 1000L - 1800L") > 0 && w.indexOf("ms / 1000L - 1800L") < w.indexOf("DayLog.addEventAt(")); T.ok("writes the journal's own kind only", h.contains("{\"Meal\", \"meal\"}") && StressWhy.MEAL.equals("meal") && w.contains("addEventAt(app, ms, \"marker\", StressWhy.MEAL)") && !w.contains("execSQL"));
        for (String k : new String[] { "caffeine", "alcohol", "workout_end" }) T.ok("the journal has " + k, h.contains("\"" + k + "\"")); T.ok("the notification's meal too", T.text(SRC + "IntakeNotifier.java").contains("\"carb_meal\"")); T.ok("no score is written", !j.contains(".score =") && !w.contains(".score"));
        T.eq("as many hours as kinds", StressWhy.KIND.length, StressWhy.HOURS.length); T.eq("four times to pick", 4, StressWhy.WHEN.length);
    }
}
