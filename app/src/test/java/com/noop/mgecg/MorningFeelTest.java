package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (E) NEW. MorningFeel (the optional morning 1-5 rating): the morning window and 'once a morning / Not now until tomorrow', parse and dots, mg_feel.csv
//   by period, the Trends lines beside recovery, and the hooks (one events row of kind 'feel' per tap, no table change, no notification, the summary export's mg_feel.csv, the Today card,
//   the Trends card read off the main thread). Synthetic times only.

public final class MorningFeelTest {
    private MorningFeelTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("MorningFeelTest");
        java.util.TimeZone L = java.util.TimeZone.getTimeZone("Europe/London");
        java.util.Calendar c = java.util.Calendar.getInstance(L); c.clear(); c.set(2026, java.util.Calendar.DECEMBER, 22, 7, 30, 0); long at730 = c.getTimeInMillis();
        long at0330 = at730 - 4L * 3600000L, at1159 = at730 + (4L * 60 + 29) * 60000L, at1200 = at730 + 270L * 60000L, yday = at730 - 86400000L;
        T.ok("due at 07:30 with nothing today", MorningFeel.due(at730, 0, 0, L));
        T.ok("not due before 04:00 or from 12:00", !MorningFeel.due(at0330, 0, 0, L) && MorningFeel.due(at1159, 0, 0, L) && !MorningFeel.due(at1200, 0, 0, L));
        T.ok("not due again once rated this morning; due again the next morning", !MorningFeel.due(at730 + 3600000L, at730, 0, L) && MorningFeel.due(at730 + 86400000L, at730, 0, L));
        T.ok("'Not now' hides it for the rest of the morning only", !MorningFeel.due(at730 + 600000L, 0, at730, L) && MorningFeel.due(at730 + 86400000L, 0, at730, L));
        T.ok("a rating yesterday does not count for today", MorningFeel.due(at730, yday, yday, L));
        T.ok("a 02:00 tap belongs to the day before (day start 04:00)", MorningFeel.dayStart(at730 - 5L * 3600000L - 30 * 60000L, L) == MorningFeel.dayStart(yday, L));
        T.ok("parse: 1..5 only", MorningFeel.parse("1") == 1 && MorningFeel.parse(" 5 ") == 5 && MorningFeel.parse("0") == 0 && MorningFeel.parse("6") == 0 && MorningFeel.parse("x") == 0 && MorningFeel.parse(null) == 0);
        T.eq("dots(3)", "\u25CF\u25CF\u25CF\u25CB\u25CB", MorningFeel.dots(3));
        long[] ms = { yday, at730, at730 + 60000L }; int[] v = { 2, 4, 5 };
        String csv = MorningFeel.csv(ms, v, at730 / 1000L - 3600, L);
        T.ok("mg_feel.csv: header, rows of the period only (2 of 3), local time", csv.startsWith("unix_ms,local_time,feel_1_to_5\n") && csv.split("\n").length == 3 && csv.contains(at730 + ",2026-12-22T07:30:00,4") && !csv.contains(String.valueOf(yday)));
        T.ok("mg_feel.csv with since 0: every row", MorningFeel.csv(ms, v, 0, L).split("\n").length == 4);
        long[] recTs = { yday / 1000L - 6 * 3600L, at730 / 1000L - 7 * 3600L }; double[] recV = { 61, 44 };
        java.util.List<String> tl = MorningFeel.trendLines(ms, v, recTs, recV, L, 14);
        T.eq("trend lines: one per morning (the newest of today, 5), newest first, with that night's recovery", "Tue 22 Dec  \u25CF\u25CF\u25CF\u25CF\u25CF very well  \u00b7  recovery 44|Mon 21 Dec  \u25CF\u25CF\u25CB\u25CB\u25CB not great  \u00b7  recovery 61",
                tl.size() == 2 ? tl.get(0) + "|" + tl.get(1) : "n " + tl.size());
        T.ok("no recovery point in the 20 h before: a dash; maxRows respected", MorningFeel.trendLines(new long[] { at730 }, new int[] { 3 }, new long[] { at730 / 1000L - 30 * 3600L }, new double[] { 50 }, L, 14).get(0).endsWith("recovery -")
                && MorningFeel.trendLines(ms, v, recTs, recV, L, 1).size() == 1 && MorningFeel.trendLines(new long[0], new int[0], null, null, L, 14).isEmpty());
        // hooks (source)
        String S = "app/src/main/java/com/noop/mgecg/", mf = T.text(S + "MorningFeel.java"), ha = T.text(S + "HealthActivity.java"), ts = T.text(S + "TrendsScreen.java"), se = T.text(S + "SummaryExport.java");
        T.ok("one events row per tap (kind 'feel') through DayLog.addEventAsync; no table created or altered; no notification", mf.contains("DayLog.addEventAsync(c, KIND, String.valueOf(v));") && "feel".equals(MorningFeel.KIND)
                && !H10FreezeTest.codeOf(mf).contains("execSQL") && !H10FreezeTest.codeOf(mf).contains("CREATE") && !H10FreezeTest.codeOf(mf).contains("Notification"));
        T.ok("Today: the card only when due (prefs only on the main thread), 1-5 and 'Not now'", ha.contains("if (MorningFeel.due(System.currentTimeMillis(), MorningFeel.lastNotedMs(this), MorningFeel.dismissedMs(this), java.util.TimeZone.getDefault())) col.addView(feelCard148(), lp(-1, -2, 12));")
                && ha.contains("MorningFeel.save(HealthActivity.this, v);") && ha.contains("MorningFeel.dismiss(HealthActivity.this);"));
        T.ok("Trends: rows read on the 'trends-feel' thread, the card right after the Recovery card", ts.contains("}, \"trends-feel\").start();") && ts.contains("if (!s.ecg && \"Recovery\".equals(s.name) && feel148[0] != null && !feel148[0].isEmpty())"));
        T.ok("export: mg_feel.csv beside mg_nights.csv, by the export's own period", se.contains("sink.put(\"mg_feel.csv\", MorningFeel.csv((long[]) fr148[0], (int[]) fr148[1], since, java.util.TimeZone.getDefault()));"));
        T.ok("no other file reads or writes kind 'feel' (the score and night code never see it)", users() == 0);
        String haN7 = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java");
        T.ok("FIX ROUND NIT-7 (REVIEW148C): after a rating the chips and 'Not now' are hidden", haN7.contains("MorningFeel.save(HealthActivity.this, v); row.setVisibility(View.GONE); later.setVisibility(View.GONE);")
                && haN7.indexOf("final TextView later = tv(\"Not now\"") < haN7.indexOf("MorningFeel.save(HealthActivity.this, v);"));
        System.exit(T.done());
    }
    static int users() throws Exception {
        java.io.File[] fs = T.repo("app/src/main/java/com/noop/mgecg/").listFiles(); int n = 0;
        if (fs != null) for (java.io.File x : fs) { String nm = x.getName(); if (!nm.endsWith(".java") || nm.equals("MorningFeel.java")) continue; StringBuilder cb = new StringBuilder(); for (String l : T.text("app/src/main/java/com/noop/mgecg/" + nm).split("\n")) { if (l.trim().startsWith("//") || l.trim().startsWith("*")) continue; int k = l.indexOf("      // "); cb.append(k >= 0 ? l.substring(0, k) : l).append('\n'); } String t = cb.toString(); if (t.contains("'feel'") || t.contains("\"feel\"")) n++; }
        return n;
    }
}
