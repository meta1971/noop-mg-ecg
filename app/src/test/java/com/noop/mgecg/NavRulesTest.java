package com.noop.mgecg;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 0.128.0 bug fixes, pure rules and source checks (nothing here runs on a phone):
 * (1) Back: Heart / ECG / Rest / You go to Today, Today leaves, a ring page returns to the tab it was opened from (NavRules + HealthActivity's use of it);
 * (2) notifications: the extra -> ring page mapping, request codes unique and FLAG_IMMUTABLE;
 * (3) words: Stress's '7-day average' (not 'usual'), Fatigue lane chips with one decimal.
 */
public final class NavRulesTest {
    private NavRulesTest() {}

    static String strip(String s) { return s.replaceAll("\\s+", " "); }

    public static void main(String[] a) throws Exception {
        T.suite("NavRulesTest");

        // ---- (1) Back
        T.eq("Back on Today, no ring page: leave the app (as before)", NavRules.BACK_LEAVE, NavRules.backAction(NavRules.TODAY, -1));
        for (int r = 0; r < NavRules.RINGS; r++) T.eq("Back on ring page " + r + ": close it", NavRules.BACK_CLOSE_RING, NavRules.backAction(NavRules.TODAY, r));
        for (int t = NavRules.HEART; t <= NavRules.YOU; t++) {
            T.eq("Back on " + NavRules.TAB_NAME[t] + ": Today", NavRules.BACK_TODAY, NavRules.backAction(t, -1));
            T.eq("Back on " + NavRules.TAB_NAME[t] + " (a stale ring number): still Today", NavRules.BACK_TODAY, NavRules.backAction(t, 3));
        }
        T.eq("Back on a bad tab number: Today, never leave", NavRules.BACK_TODAY, NavRules.backAction(9, -1));
        T.eq("ring page opened on Today returns to Today", NavRules.TODAY, NavRules.afterRingClose(NavRules.ringSource(NavRules.TODAY)));
        T.eq("ring page opened from You (Find) returns to You", NavRules.YOU, NavRules.afterRingClose(NavRules.ringSource(NavRules.YOU)));
        for (int t = NavRules.HEART; t <= NavRules.YOU; t++) T.eq("ring page opened from " + NavRules.TAB_NAME[t] + " returns there", t, NavRules.afterRingClose(NavRules.ringSource(t)));
        T.eq("a bad source tab (-1) = Today", NavRules.TODAY, NavRules.ringSource(-1)); T.eq("a bad source tab (5) = Today", NavRules.TODAY, NavRules.ringSource(5));
        T.eq("back word from Today", "Today", NavRules.backWord(NavRules.TODAY)); T.eq("back word from You", "You", NavRules.backWord(NavRules.YOU));
        T.eq("back word from a bad tab", "Today", NavRules.backWord(42));
        // a walk through the screen's own steps: You > Find > Heart Watch, then Back twice
        int tab = NavRules.YOU, ring = -1, from;
        from = NavRules.ringSource(tab); tab = NavRules.TODAY; ring = NavRules.RING_HEART_WATCH;              // showRing(6) from You
        T.eq("walk: Back on the Heart Watch page closes it", NavRules.BACK_CLOSE_RING, NavRules.backAction(tab, ring));
        ring = -1; tab = NavRules.afterRingClose(from);                                                         // closeRingPage
        T.eq("walk: and lands on You", NavRules.YOU, tab);
        T.eq("walk: Back on You goes to Today", NavRules.BACK_TODAY, NavRules.backAction(tab, ring)); tab = NavRules.TODAY;
        T.eq("walk: Back on Today leaves", NavRules.BACK_LEAVE, NavRules.backAction(tab, ring));

        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java"), has = strip(ha);
        T.ok("HealthActivity.onBackPressed uses NavRules.backAction", has.contains("int act = NavRules.backAction(tab, ringPage);") && has.contains("if (act == NavRules.BACK_TODAY) { go(NavRules.TODAY); return; }"));
        T.ok("HealthActivity: no bare moveTaskToBack on every tab any more", !has.contains("@Override public void onBackPressed() { if (tab == 0 && ringPage >= 0) { closeRingPage(); return; } moveTaskToBack(true); }"));
        T.ok("showRing remembers the source tab", has.contains("ringFrom = NavRules.ringSource(tab);"));
        T.ok("a ring tapped on Today remembers Today", has.contains("ringFrom = NavRules.TODAY; // 0.128.0: a ring tapped on Today goes back to Today"));
        T.ok("closeRingPage returns to the source tab", has.contains("int back = NavRules.afterRingClose(ringFrom);") && has.contains("if (back != tab) { tab = back; if (nav != null) nav.setActive(back); }"));
        T.ok("a page opened from a notification clears an older hand-back (pendingTab)", has.contains("private void openRingFromOutside(int i) { pendingTab = -1;"));
        T.ok("the ring page's link and pill name that tab", has.contains("tv(\"\\u2039 \" + NavRules.backWord(ringFrom)") && has.contains("pillButton(\"Back to \" + NavRules.backWord(ringFrom)"));
        T.ok("no ring page link says Today for a page opened elsewhere", !has.contains("tv(\"\\u2039 Today\"") && !has.contains("pillButton(\"Back to Today\""));

        // review 0.128.0: NavRules' names and numbers are the bottom bar's and the ring pages' own (source check: HealthViews.NavBar.NAMES, HealthActivity.RING_NAMES)
        String hv = strip(T.text("app/src/main/java/com/noop/mgecg/HealthViews.java"));
        Matcher nb = Pattern.compile("static final String\\[\\] NAMES = \\{([^}]*)\\};").matcher(hv);
        T.ok("NavBar.NAMES found", nb.find());
        List<String> navNames = new ArrayList<>(); Matcher q = Pattern.compile("\"([^\"]*)\"").matcher(nb.find(0) ? nb.group(1) : ""); while (q.find()) navNames.add(q.group(1));
        T.eq("NavRules.TAB_NAME = NavBar.NAMES (tab numbers and words)", java.util.Arrays.asList(NavRules.TAB_NAME), navNames);
        T.eq("NavRules.TABS = the bar's tab count", navNames.size(), NavRules.TABS);
        T.ok("NavRules.ECG = NavBar.ECG", hv.contains("static final int ECG = " + NavRules.ECG + ";"));
        Matcher rn = Pattern.compile("private static final String\\[\\] RING_NAMES = \\{([^}]*)\\};").matcher(has);
        T.ok("HealthActivity.RING_NAMES found", rn.find());
        List<String> ringNames = new ArrayList<>(); q = Pattern.compile("\"([^\"]*)\"").matcher(rn.find(0) ? rn.group(1) : ""); while (q.find()) ringNames.add(q.group(1));
        T.eq("NavRules.RINGS = the ring pages", ringNames.size(), NavRules.RINGS);
        T.eq("NavRules.RING_RECOVERY is the Recovery page", "Recovery", ringNames.size() > NavRules.RING_RECOVERY ? ringNames.get(NavRules.RING_RECOVERY) : "");
        T.eq("NavRules.RING_HEART_WATCH is the Heart Watch page", "Heart Watch", ringNames.size() > NavRules.RING_HEART_WATCH ? ringNames.get(NavRules.RING_HEART_WATCH) : "");
        T.ok("the ring page number is clamped to the same 0..6 everywhere", has.contains("ringPage = Math.max(0, Math.min(6, i));") && NavRules.RINGS - 1 == 6);

        // review 0.128.0: the Heart Watch page's 'Start an ECG now' also after an irregular note (rule + its use)
        long nowS = 1_790_060_000L, h12 = 12L * 3600L;
        T.ok("ECG button: rhythm at WATCH or CHECK", NavRules.ecgPill(true, 0L, nowS));
        T.ok("ECG button: nothing flagged, no note = none", !NavRules.ecgPill(false, 0L, nowS));
        T.ok("ECG button: irregular run ended 3 h ago (rhythm tier below WATCH) = shown", NavRules.ecgPill(false, nowS - 3 * 3600L, nowS));
        T.ok("ECG button: exactly 12 h ago = shown", NavRules.ecgPill(false, nowS - h12, nowS));
        T.ok("ECG button: 12 h and 1 s ago = not shown", !NavRules.ecgPill(false, nowS - h12 - 1, nowS));
        T.ok("ECG button: a run end 10 min ahead of the clock = shown", NavRules.ecgPill(false, nowS + 600L, nowS));
        T.ok("ECG button: a run end 13 h ahead (clock stepped back) = not shown", !NavRules.ecgPill(false, nowS + 13 * 3600L, nowS));
        T.ok("ECG button: covers the note's longest wait (9 h asleep) plus 3 h", NavRules.ECG_PILL_S == 12L * 3600L);
        T.ok("Heart Watch page uses the rule", has.contains("if (NavRules.ecgPill(r.rhythm.tier >= AlertEngine.WATCH, IrregularWatch.lastAlertEnd(this), System.currentTimeMillis() / 1000L)) c.addView(pillButton(\"Start an ECG now\"")
                && !has.contains("if (r.rhythm.tier >= AlertEngine.WATCH) c.addView(pillButton(\"Start an ECG now\""));

        // ---- (2) notifications -> page
        T.eq("morning summary -> Recovery page", NavRules.RING_RECOVERY, NavRules.ringForNotice(NavRules.NOTE_MORNING));
        T.eq("Heart Watch CHECK, heart rate at rest -> Heart Watch page", NavRules.RING_HEART_WATCH, NavRules.ringForNotice(NavRules.NOTE_HW_HR));
        T.eq("Heart Watch CHECK, night signs -> Heart Watch page", NavRules.RING_HEART_WATCH, NavRules.ringForNotice(NavRules.NOTE_HW_DRIFT));
        T.eq("irregular pulse pattern -> Heart Watch page", NavRules.RING_HEART_WATCH, NavRules.ringForNotice(NavRules.NOTE_IRREGULAR));
        T.eq("strap battery -> Today (no ring)", -1, NavRules.ringForNotice(NavRules.NOTE_BATTERY));
        T.eq("anything else -> no ring", -1, NavRules.ringForNotice(7));
        T.eq("the ids agree: Daily.ID_MORNING", Daily.ID_MORNING, NavRules.NOTE_MORNING); T.eq("the ids agree: Daily.ID_BATTERY", Daily.ID_BATTERY, NavRules.NOTE_BATTERY);
        T.eq("the ids agree: AlertWatch.ID_HR", AlertWatch.ID_HR, NavRules.NOTE_HW_HR); T.eq("the ids agree: AlertWatch.ID_DRIFT", AlertWatch.ID_DRIFT, NavRules.NOTE_HW_DRIFT);
        T.eq("the irregular note's id is 4402 as before", 4402, NavRules.NOTE_IRREGULAR);
        T.eq("extra -1 = none", -1, NavRules.ringFromExtra(-1)); T.eq("extra 0 = Recovery", 0, NavRules.ringFromExtra(0)); T.eq("extra 6 = Heart Watch", 6, NavRules.ringFromExtra(6));
        T.eq("extra 7 (Trends, not a ring page) = none", -1, NavRules.ringFromExtra(7)); T.eq("extra 99 = none", -1, NavRules.ringFromExtra(99));
        T.eq("0x04000000 is FLAG_IMMUTABLE", android.app.PendingIntent.FLAG_IMMUTABLE, 0x04000000);

        String aw = strip(T.text("app/src/main/java/com/noop/mgecg/AlertWatch.java")), dl = strip(T.text("app/src/main/java/com/noop/mgecg/Daily.java")), iw = strip(T.text("app/src/main/java/com/noop/mgecg/IrregularWatch.java"));
        for (String[] f : new String[][] { { "AlertWatch", aw }, { "Daily", dl } }) {
            T.ok(f[0] + ": the extra is put from the note's id", f[1].contains("int ring = NavRules.ringForNotice(id); if (ring >= 0) open.putExtra(NavRules.EXTRA_RING, ring);"));
            T.ok(f[0] + ": request code = the note's id, FLAG_IMMUTABLE kept", f[1].contains("PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)"));
        }
        T.ok("IrregularWatch: the extra asks for the Heart Watch page", iw.contains("putExtra(NavRules.EXTRA_RING, NavRules.ringForNotice(NavRules.NOTE_IRREGULAR))"));
        T.ok("IrregularWatch: request code 4402 and FLAG_IMMUTABLE kept", iw.contains("PendingIntent.getActivity(c, NavRules.NOTE_IRREGULAR, open, PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000)") && iw.contains("nm.notify(4402,"));
        T.ok("IrregularWatch: no longer moves the next resume to the ECG tab when it is posted", !iw.contains("pendingTab =") && !iw.contains("putExtra(\"tab\", 2)"));
        T.ok("IrregularWatch.lastAlertEnd reads the key evaluate() writes (no new key)", iw.contains("static long lastAlertEnd(Context c) { try { return sp(c).getLong(\"lastAlertEnd\", 0L); }") && iw.contains("putLong(\"lastAlertEnd\", alertEnd)"));
        T.ok("HealthActivity.onCreate reads the extra once (not when recreated or from Recents)", has.contains("b == null && (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0 ? NavRules.ringFromExtra(getIntent().getIntExtra(NavRules.EXTRA_RING, -1)) : -1")
                && has.contains("getIntent().removeExtra(NavRules.EXTRA_RING); pendingTab = -1;"));
        T.ok("HealthActivity.onNewIntent opens the page", has.contains("int askRing = NavRules.ringFromExtra(i.getIntExtra(NavRules.EXTRA_RING, -1));") && has.contains("if (askRing >= 0) { i.removeExtra(NavRules.EXTRA_RING); openRingFromOutside(askRing); return; }"));
        // every PendingIntent.getActivity in the app: a literal request code never equals a note id that now carries an extra, and every one is immutable
        File dir = T.repo("app/src/main/java/com/noop/mgecg");
        Pattern gp = Pattern.compile("PendingIntent\\.getActivity\\(\\s*[^,]+,\\s*([^,]+),[^;]*?;");
        List<String> codes = new ArrayList<>(); int calls = 0, immutable = 0;
        File[] files = dir.listFiles(); java.util.Arrays.sort(files);
        for (File f : files) {
            if (!f.getName().endsWith(".java")) continue;
            String src = T.text("app/src/main/java/com/noop/mgecg/" + f.getName());
            Matcher m = gp.matcher(src);
            while (m.find()) { calls++; codes.add(f.getName() + ":" + m.group(1).trim()); if (m.group(0).contains("FLAG_IMMUTABLE") || m.group(0).contains("0x04000000")) immutable++; }
        }
        T.ok("found the app's PendingIntent.getActivity calls (" + calls + ")", calls >= 15);
        T.eq("every PendingIntent.getActivity is FLAG_IMMUTABLE (Android 12+ needs it)", calls, immutable);
        int[] ours = { NavRules.NOTE_MORNING, NavRules.NOTE_BATTERY, NavRules.NOTE_IRREGULAR, NavRules.NOTE_HW_HR, NavRules.NOTE_HW_DRIFT };
        boolean clash = false; String clashAt = "";
        for (String c : codes) { String lit = c.substring(c.indexOf(':') + 1); if (!lit.matches("\\d+")) continue; for (int o : ours) if (Integer.parseInt(lit) == o) { clash = true; clashAt = c; } }
        T.ok("no other getActivity uses a note id as its literal request code " + clashAt, !clash);
        java.util.HashSet<Integer> u = new java.util.HashSet<>(); for (int o : ours) u.add(o);
        T.eq("the five note ids are distinct", 5, u.size());

        // ---- (3) words: Stress's '7-day average', Fatigue's points
        T.eq("stress ring: '7-day average N' (was 'usual N')", "7-day average 23", LaneRingLayout.stressSub(18, 23.4, "low"));
        T.eq("stress ring: no average yet", "low today", LaneRingLayout.stressSub(18, Double.NaN, "low"));
        T.eq("stress ring: not scored", "not scored", LaneRingLayout.stressSub(-1, 23.4, "low"));
        T.eq("stress page: within 3", "about your 7-day average", LaneRingLayout.stressVsWeek(3));
        T.eq("stress page: above", "5 above your 7-day average", LaneRingLayout.stressVsWeek(5));
        T.eq("stress page: below", "4 below your 7-day average", LaneRingLayout.stressVsWeek(-4));
        StressV3.Result sr = new StressV3.Result(); sr.today = 18; sr.week = 23.4; sr.dayStart = 1_790_049_600L; sr.nowT = sr.dayStart + 6 * 3600L;
        LaneRingLayout.Model sm = LaneRingLayout.stress(new StressSource.V3(sr), TimeZone.getTimeZone("UTC"));
        T.eq("stress ring model carries the words (number unchanged: 23 = round(23.4))", "7-day average 23", sm.sub);
        String lrl = strip(T.text("app/src/main/java/com/noop/mgecg/LaneRingLayout.java"));
        T.ok("no stress 'usual N' left in the ring, Today's caption or the v2 page",
                !lrl.contains("\"usual \" + Math.round(src.week())") && !has.contains("\"usual \" + Math.round(stx.week)") && !has.contains("\"about your usual\" : df > 0 ? df + \" above your usual\""));
        T.ok("review: both stress pages name the week number '7-day average' (no 'your last week')", !has.contains("your last week") && has.contains("cmp.append(LaneRingLayout.STRESS_WEEK).append(' ').append(Math.round(r.week));") && has.contains("cmp.append(LaneRingLayout.STRESS_WEEK).append(' ').append(Math.round(v.week));"));
        DailySphere.In li = new DailySphere.In(); li.loadSoFar = 45.04;
        T.ok("review: the Effort page's 'Load points' with one decimal, as the sphere chip", has.contains("kv(c, \"Load points (minutes x zone weight)\", String.format(Locale.UK, \"%.1f\", day.trimp));")
                && DailySphere.chips(li)[DailySphere.LOAD].startsWith(String.format(java.util.Locale.UK, "%.1f", 45.04) + " load points"));
        T.eq("fatigue chip: points with one decimal", "63 · 12.4 pts", LaneRingLayout.fatChip(63.4, 12.44, true));
        T.eq("fatigue chip: not scored = lane score only", "63", LaneRingLayout.fatChip(63.4, 12.44, false));
        T.eq("fatigue chip: no points = lane score only (was '0 pts')", "63", LaneRingLayout.fatChip(63.4, Double.NaN, true));
        T.eq("fatigue chip: no lane", "not worked out", LaneRingLayout.fatChip(Double.NaN, 1.0, true));
        T.eq("fatigue chip agrees with Z's row", DailySphere.fatLanes(new String[] { "Sleep" }, new double[] { 63.4 }, new double[] { 12.44 }).get(0)[1].replace("  ", " "), LaneRingLayout.fatChip(63.4, 12.44, true));
        T.ok("Fatigue page 'Added today' with one decimal", has.contains("String.format(Locale.UK, \"%.1f points\", f.addedToday)"));

        System.exit(T.done());
    }
}
