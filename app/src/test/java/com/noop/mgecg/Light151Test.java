package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) the light pages: what LightData says is what the app's own screens say, the headline rules, thin and odd data, the page table, the assets. All data here is made
//   up. With -Dlight.out=<folder> it also writes the made-up pages as JSON, to be looked at in a browser.

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

public final class Light151Test {
    private Light151Test() {}

    static final TimeZone LON = TimeZone.getTimeZone("Europe/London");
    static final long BED = 1772316000L - 3600L;                    // 28 Feb 2026, 21:00 UTC
    static final String SRC = "app/src/main/java/com/noop/mgecg/", AS = "app/src/main/assets/light/";

    static TodayModel.NightStat stat(long bed, double h, double low, double rm, double skin, double br) { TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = bed; s.end = bed + (long) (h * 3900); s.tstH = h; s.hrLow5 = low; s.rmssd = rm; s.skin = skin; s.br = br; s.cover = 95; return s; }

    /** A made-up phone: nights nights before, a night of hours, then awakeH hours of day. */
    static HealthModel.Data phone(int nights, double hours, double awakeH, int seed) {
        Random r = new Random(seed); HealthModel.Data d = new HealthModel.Data(); d.day = new TodayModel.Day(); TodayModel.Day y = d.day; long end = BED + (long) (hours * 3600);
        for (int k = nights; k >= 1; k--) d.nights.add(stat(BED - k * 86400L + r.nextInt(3600), 7 + r.nextGaussian() * .5, 60 + r.nextGaussian() * 2, 30 + r.nextGaussian() * 4, 33.5 + r.nextGaussian() * .3, 14 + r.nextGaussian() * .5));
        SleepNight.Night n = new SleepNight.Night(); n.bedTs = BED; n.firstSleepTs = BED + 600; n.endTs = end; n.tstH = hours * .92; n.tibH = hours; n.hrMean = 63.4; n.hrLow5 = 60.2; n.rmssd = 31.4; n.skinMedian = 33.6; n.brMedian = 14.2; n.brWindows = 40; n.brCi = .2; n.rmFirst3 = 24; n.rmLast3 = 36; n.hrFirst3 = 64; n.hrLast3 = 62; y.night = n;
        d.nights.add(stat(BED, n.tstH, n.hrLow5, n.rmssd, n.skinMedian, n.brMedian));
        y.newestTs = end + (long) (awakeH * 3600); y.recovery = nights >= 5 ? 58.4 : Double.NaN; y.baselineNights = nights; long t0 = y.newestTs - 86400L; List<Long> t = new ArrayList<>(); List<Float> v = new ArrayList<>();
        for (int i = 0; i < 288; i++) { long x = t0 + i * 300L + 150L; if (x > BED + 7200 && x < BED + 8400) continue; t.add(x); v.add((float) (x < end ? 62 + 4 * Math.sin(i / 9.0) + r.nextDouble() * 2 : 74 + 14 * Math.sin(i / 5.0) + r.nextDouble() * 6)); }
        y.hrT = new long[t.size()]; y.hrV = new float[t.size()]; for (int i = 0; i < y.hrT.length; i++) { y.hrT[i] = t.get(i); y.hrV[i] = v.get(i); }
        d.stress3 = new StressV3.Result(); for (long m = BED / 60 * 60; m < y.newestTs; m += 60) { StressV3.Minute q = new StressV3.Minute(); q.t = m; q.steps = m > end && r.nextInt(3) == 0 ? r.nextInt(90) : 0; q.mot = (float) (r.nextInt(12) == 0 ? r.nextDouble() * .4 : 0); q.lostPct = m > end && r.nextInt(4) == 0 ? 60 : 0; d.stress3.all.add(q); }
        d.binStart = BED; d.binStage = new int[(int) ((end - BED + 299) / 300)]; d.binSure = new boolean[d.binStage.length]; for (int i = 0; i < d.binStage.length; i++) { int c = i % 18; d.binStage[i] = i < 2 ? 0 : c < 5 ? HealthModel.DEEP : c < 12 ? HealthModel.LIGHT : c < 16 ? HealthModel.REM : i > 40 && i < 70 ? HealthModel.WAKE : HealthModel.LIGHT; d.binSure[i] = true; }
        return d;
    }
    static SleepNight.Series series(HealthModel.Data d, double lost) {
        SleepNight.Series s = new SleepNight.Series(); SleepNight.Night n = d.day.night; Random r = new Random(3); s.t0 = (n.bedTs - 1200L) / 60L * 60L; s.n = (int) ((n.endTs + 1200L - s.t0) / 60L) + 1; s.night = n; s.hr = new float[s.n]; s.rmssd = new float[s.n]; float rm = 25;
        for (int i = 0; i < s.n; i++) { s.hr[i] = (float) (62 + 4 * Math.sin(i / 45.0) + r.nextDouble() * 2); if (i % 5 == 0) rm = r.nextDouble() < lost ? Float.NaN : (float) (24 + 12.0 * i / s.n + r.nextDouble() * 9); s.rmssd[i] = rm; }
        return s;
    }
    static DailySphere.In usual(int days) { DailySphere.In u = new DailySphere.In(); for (int h = 0; h < 24; h++) { u.usualHr[h] = h < 7 || h > 19 ? 64 : 72; u.usualHrDays[h] = h == 9 ? 2 : days; } return u; }

    static EcgR16Analyzer.Strip strip; static EcgR16Analyzer.Result res;
    /** beats R waves 900 ms apart; the ones in early come 350 ms sooner and are checked; the one in off is flagged but ruled out. */
    static void ecg(int beats, int[] early, int off) {
        double t = 700; List<Double> b = new ArrayList<>(); b.add(t); List<EarlyType.Beat> eb = new ArrayList<>(); EarlyType.Result er = new EarlyType.Result();
        for (int i = 1; i < beats; i++) { boolean e = false; for (int q : early) if (q == i) e = true; double g = 900 + 25 * Math.sin(i / 3.0); if (e || i == off) { g -= 350; } t += g; b.add(t); if (e || i == off) { EarlyType.Beat x = new EarlyType.Beat(); x.tS = t / 1000; x.p = g / 900; x.type = e ? EarlyType.UPPER : EarlyType.NOT_EARLY; eb.add(x); er.flagged++; if (e) er.upper++; else er.notEarly++; } }
        er.beats = eb.toArray(new EarlyType.Beat[0]); res = new EcgR16Analyzer.Result(); int n = beats - 1; res.rrMs = new double[n]; res.rrTimeS = new double[n]; res.rrBad = new boolean[n]; for (int i = 0; i < n; i++) { res.rrMs[i] = b.get(i + 1) - b.get(i); res.rrTimeS[i] = b.get(i + 1) / 1000; } res.early148 = er;
        strip = new EcgR16Analyzer.Strip(); strip.mv = new double[(int) ((t + 900) / 2)]; Random r = new Random(5);
        for (int i = 0; i < strip.mv.length; i++) { double v = r.nextGaussian() * .008, ms = i * 2; for (int k = Math.max(0, (int) (ms / 1000) - 2); k < b.size() && b.get(k) < ms + 800; k++) { double u = ms - b.get(k); if (Math.abs(u) > 600) continue; v += Math.exp(-Math.pow(u / 11, 2)) * .9 - .2 * Math.exp(-Math.pow((u - 26) / 11, 2)) + .1 * Math.exp(-Math.pow((u + 160) / 28, 2)) + .22 * Math.exp(-Math.pow((u - 260) / 55, 2)); } strip.mv[i] = v; }
    }
    static RhythmStatement.Statement st(int kind, String h) { RhythmStatement.Statement s = new RhythmStatement.Statement(); s.kind = kind; s.headline = h; s.sources = "Both checks."; return s; }
    static TrendSeries.Series line(String name, int n, double base, double sd, double jump, boolean ecg, double floor, long lastTs) {
        TrendSeries.Series s = new TrendSeries.Series(name, "u", ecg ? "ECG READINGS" : "NIGHTS", name.equals("Breathing") || name.equals("Skin temp") || name.equals("Sleep") ? 1 : 0, 0, 0, floor, 1, ecg); Random r = new Random(name.hashCode()); List<double[]> p = new ArrayList<>();
        for (int k = n - 1; k >= 0; k--) { if (r.nextInt(9) == 0 && k > 0) continue; if (ecg && k > 45 && k < 60) continue; p.add(new double[] { (lastTs - k * 86400L) / 86400.0, base + r.nextGaussian() * sd + (k < 7 ? jump : 0) }); }
        int m = p.size(); s.day = new double[m]; s.v = new double[m]; s.ts = new long[m]; s.bucket = new int[m]; s.pos = new int[m]; s.br = new Baseline.Reading[m]; for (int i = 0; i < m; i++) { s.day[i] = p.get(i)[0]; s.v[i] = p.get(i)[1]; s.ts[i] = Math.round(s.day[i] * 86400); s.bucket[i] = ecg ? 2 : -1; s.pos[i] = 0; } return s;
    }
    static List<TrendSeries.Series> lines(int n, double jump) { List<TrendSeries.Series> l = new ArrayList<>(); l.add(line("Resting HR", n, 60, 2, jump, false, 2.7, BED)); l.add(line("HRV", n, 30, 4, 0, false, 6, BED)); l.add(line("Sleep", n, 7, .6, 0, false, .4, BED)); l.add(line("Breathing", n, 14, .5, 0, false, .94, BED)); l.add(line("Skin temp", n, 33.5, .4, 0, false, .4, BED)); l.add(line("ECG heart rate", n, 72, 5, 0, true, 2.5, BED + 43200)); return l; }

    static String val(String j, String k) { int i = j.indexOf("\"" + k + "\":"); if (i < 0) return null; i += k.length() + 3; int e = i, dep = 0; boolean q = false; for (; e < j.length(); e++) { char c = j.charAt(e); if (c == '"' && j.charAt(e - 1) != '\\') q = !q; if (q) continue; if (c == '[' || c == '{') dep++; if (c == ']' || c == '}') { if (dep == 0) break; dep--; } if (c == ',' && dep == 0) break; } String v = j.substring(i, e); return v.startsWith("\"") ? v.substring(1, v.length() - 1) : v; }
    static double[] arr(String j, String k) { String v = val(j, k); if (v == null || v.length() < 3) return new double[0]; String[] p = v.substring(1, v.length() - 1).split(","); double[] o = new double[p.length]; for (int i = 0; i < o.length; i++) o[i] = p[i].equals("null") ? Double.NaN : Double.parseDouble(p[i]); return o; }
    static int n(String s, String x) { int c = 0, i = 0; while ((i = s.indexOf(x, i)) >= 0) { c++; i += x.length(); } return c; }
    static String dir;
    static String keep(String name, String j) throws Exception { T.ok(name + ": plain JSON, no tag can open in it", j.startsWith("{") && j.endsWith("}") && j.indexOf('<') < 0 && !j.contains("NaN") && !j.contains("Infinity")); T.ok(name + ": no long dash, no diagnosis word", !j.contains("\u2014") && !j.toLowerCase().matches("(?s).*(healthy|normal |risk|diagnos(ed|e )|blood pressure).*")); if (dir != null) LightBuild.write(new File(dir, name + ".json"), j); return j; }

    public static void main(String[] a) throws Exception {
        TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(LON);
        try { run(); } finally { TimeZone.setDefault(old); }
        System.exit(T.done());
    }
    static void run() throws Exception {
        T.suite("Light151Test"); dir = System.getProperty("light.out"); if (dir != null) new File(dir).mkdirs();
        // ---- the place in the pale band = UsualRule
        T.near("middle of the band", 0, LightData.place(55, 50, 60, 2.7, 9), 1e-9); T.near("its edges", 1, LightData.place(60, 50, 60, 2.7, 9), 1e-9); T.near("half a width out", 2, LightData.place(65, 50, 60, 2.7, 9), 1e-9); T.near("held at 2.6", -2.6, LightData.place(10, 50, 60, 2.7, 9), 1e-9);
        T.ok("no usual under 5 nights", Double.isNaN(LightData.place(55, 50, 60, 2.7, 4)));
        T.eq("tier words", "a little lower|clearly higher|within usual|no usual yet", LightData.tier(-1, true) + "|" + LightData.tier(2, true) + "|" + LightData.tier(0, true) + "|" + LightData.tier(2, false));

        // ---- TODAY
        HealthModel.Data d = phone(20, 7.6, 6, 1); float[] beat = new float[375]; for (int i = 0; i < 375; i++) beat[i] = (float) (Math.exp(-Math.pow((i - 125) / 5.0, 2)) + .2 * Math.exp(-Math.pow((i - 255) / 28.0, 2)));
        String j = keep("today", LightData.today(d, usual(9), beat, true, LON)); double[] hr = arr(j, "hr"), us = arr(j, "us"), few = arr(j, "few");
        T.eq("today ok", "true", val(j, "ok")); T.eq("recovery as the ring prints it", String.valueOf(Math.round(d.day.recovery)), val(j, "big"));
        int k0 = 0; while (d.day.hrT[k0] < BED - 150) k0++; T.near("slot 0 = the 24-hour graph's first 5 minutes of the night", UsualRule.round(d.day.hrV[k0], 1), hr[0], 1e-9); T.near("last slot = its last", UsualRule.round(d.day.hrV[d.day.hrV.length - 1], 1), hr[hr.length - 1], 1e-9);
        T.ok("a gap in the record stays a gap", Double.isNaN(hr[26])); T.near("usual by the clock hour", 64, us[0], 0); T.ok("few days marked", few[(int) ((12 * 60) / 5) + 3] == 1 && few[5] == 0);
        List<DailyViews.Metric> mon = DailyViews.monitor(d); String rows = val(j, "rows"); T.ok("the row prints KEY STATISTICS' figures", rows.contains("\"v\":\"" + String.format("%.0f", mon.get(0).now) + "\"") && rows.contains("\"v\":\"33.6\u00b0\"") && rows.contains("\"v\":\"31\"") && rows.contains(HealthModel.hm(d.day.night.tstH)));
        LightData.Fig[] f = LightData.figs(d); for (int i = 0; i < 4; i++) { DailyViews.Metric m = mon.get(new int[] { 0, 4, 1, 2 }[i]); T.eq("figure " + f[i].name + " is judged as KEY STATISTICS judges it", m.status(), Math.abs(f[i].level)); }
        T.eq("asleep is judged as the Rest page judges it", UxLogic.nightRange(d.nights, d.nights.size() - 1, 0, d.day.night.tstH).level, f[4].level);
        T.eq("label at the top is the bed time the app shows", "21:00", val(j, "aT")); T.eq("end label", DailySphere.hhmm(d.day.newestTs, LON), val(j, "bT")); T.ok("the usual names its nights", j.contains("middle half of your last 20 nights"));
        T.ok("sparks capped", arr(j, "st").length == hr.length && Double.parseDouble(val(j, "per")) >= 4);
        // headline rules
        LightData.Fig[] g = new LightData.Fig[5]; for (int i = 0; i < 5; i++) { g[i] = new LightData.Fig(); g[i].has = true; g[i].over = 0; }
        T.eq("all inside", "Last night within your usual", LightData.todayHead(g)); g[1].level = 1; g[1].over = .4; T.eq("a little is not named", "Last night close to your usual", LightData.todayHead(g)); g[0].level = -2; g[0].over = -1.4; T.eq("one clearly out", "Resting heart clearly below usual", LightData.todayHead(g)); g[2].level = 2; g[2].over = 2; T.eq("two", "2 of 5 clearly off your usual", LightData.todayHead(g));
        T.eq("no night", "Your day so far", LightData.todayHead(null)); for (LightData.Fig x : g) x.has = false; T.eq("no usual", "Your night and day so far", LightData.todayHead(g));
        // thin and odd
        T.eq("nothing logged", "false", val(keep("today_none", LightData.today(null, null, null, true, LON)), "ok"));
        HealthModel.Data e = phone(2, 4, .4, 2); j = keep("today_thin", LightData.today(e, null, null, true, LON)); T.ok("two nights: no usual drawn, none claimed", val(j, "ok").equals("true") && Double.isNaN(arr(j, "us")[0]) && !rows(j).contains("\"has\":1") && j.contains("Your usual needs 5 earlier nights") && val(j, "big").equals("\u2013"));
        e = phone(20, 7.6, 9, 4); e.day.night = null; j = keep("today_nonight", LightData.today(e, usual(9), beat, true, LON)); T.eq("no night: the day alone", "0", val(j, "wake")); T.eq("no night: no figures", "[]", val(j, "rows"));
        e = phone(20, 11, 13, 6); for (int i = 0; i < e.day.hrV.length; i++) if (i > 200 && i < 216) e.day.hrV[i] = 158; keep("today_long", LightData.today(e, usual(9), beat, true, LON));
        e = phone(20, 7, 6, 6); e.day.hrT = Arrays.copyOfRange(e.day.hrT, e.day.hrT.length - 5, e.day.hrT.length); T.eq("under an hour", "false", val(keep("today_hour", LightData.today(e, null, null, true, LON)), "ok")); e.stress3 = null; e.day = null; T.eq("no day", "false", val(LightData.today(e, null, null, true, LON), "ok"));

        // ---- NIGHT
        SleepNight.Series s = series(d, .08); long now = d.day.newestTs; j = keep("night", LightData.night(d, s, usual(9), now, LON)); double[] rv = arr(j, "rv"), nh = arr(j, "hr");
        T.near("HRV slot = the night chart's window", UsualRule.round(s.rmssd[20 + 5 * 7 + 2], 1), rv[7], .051); T.eq("slots", (int) Math.ceil(7.6 * 12), nh.length); T.eq("the big number is the night's HRV", "31", val(j, "big")); T.eq("bed", String.valueOf(21 * 60), val(j, "m0"));
        T.ok("usual named with its band", val(j, "bigSub").equals("HRV last night, usual " + Math.round(mon.get(1).lo) + " to " + Math.round(mon.get(1).hi))); T.ok("REM right, deep left, light straight", arr(j, "sway")[12] == 1 && arr(j, "sway")[20] == -1 && arr(j, "sway")[8] == 0 && val(j, "st").contains("\"REM\"")); T.ok("awake spells", !val(j, "up").equals("[]"));
        SleepNight.Night n = new SleepNight.Night(); T.eq("nothing known", "Your night, five minutes a line", LightData.nightHead(n)); n.rmFirst3 = 20; n.rmLast3 = 22; n.hrFirst3 = 60; n.hrLast3 = 61; T.eq("steady", "Steady from start to end", LightData.nightHead(n)); n.hrLast3 = 56; T.eq("slowed", "Heart slowed through the night", LightData.nightHead(n)); n.hrLast3 = 64; T.eq("quickened", "Heart quickened through the night", LightData.nightHead(n)); n.rmLast3 = 25; T.eq("a quarter up", "HRV rose through the night", LightData.nightHead(n)); n.rmLast3 = 16; T.eq("a fifth down and 3 ms", "HRV fell through the night", LightData.nightHead(n)); n.rmFirst3 = 8; n.rmLast3 = 10; n.hrLast3 = 60; T.eq("2 ms is nothing", "Steady from start to end", LightData.nightHead(n));
        T.eq("no night", "false", val(keep("night_none", LightData.night(new HealthModel.Data(), null, null, 0, LON)), "ok")); T.eq("no clear beats", "false", val(LightData.night(d, series(d, .9), usual(9), now, LON), "ok")); T.eq("no series", "false", val(LightData.night(d, null, usual(9), now, LON), "ok"));
        e = phone(2, 1.6, 2, 8); e.binStage = new int[0]; e.stress3 = null; j = keep("night_short", LightData.night(e, series(e, .3), null, now, LON)); T.ok("a short night without a usual, stages or movement still draws", val(j, "ok").equals("true") && val(j, "us").equals("null") && j.contains("Not drawn yet") && j.contains("runs straight") && j.contains("No movement record"));
        e = phone(20, 12.5, 1, 9); keep("night_long", LightData.night(e, series(e, .2), usual(9), now, LON)); keep("recovery_long", LightData.recovery(e, series(e, .2), usual(9), now, LON));
        // the clocks change inside (29 Mar 2026 01:00 UTC): the slot and the hour are told
        e = phone(6, 8, 1, 3); long sh = 1774735200L - e.day.night.bedTs; e.day.night.bedTs += sh; e.day.night.endTs += sh; e.day.night.firstSleepTs += sh; s = series(e, 0); s.night = e.day.night; T.eq("clock change", "[36,60]", val(LightData.night(e, s, null, now, LON), "dst"));

        // ---- RECOVERY
        j = keep("recovery", LightData.recovery(d, series(d, .08), usual(9), now, LON)); T.eq("score", "58", val(j, "big")); T.ok("the swing is the one Trends names", TrendChange.trust("Recovery")[1].contains("about " + LightData.SWING + " points") && val(j, "swing").equals("15")); T.ok("rows in the app's tiers", val(j, "rows").contains(LightData.tier(f[0].level, true)) && val(j, "rows").contains("\"bpm\"")); T.near("average rate", 63.4, Double.parseDouble(val(j, "bpm")), 1e-9);
        T.eq("not scored: said, not drawn", "false", val(keep("recovery_none", LightData.recovery(phone(2, 7, 2, 1), series(d, 0), usual(9), now, LON)), "ok"));
        LightData.Slots o = new LightData.Slots(); o.n = 20; o.hr = new double[20]; o.us = new double[20]; o.rv = new double[20]; Arrays.fill(o.hr, 54); Arrays.fill(o.us, 58); Arrays.fill(o.rv, 20); n = new SleepNight.Night();
        T.eq("slower, near", "Slower heart most of the night. HRV above usual.", LightData.recoveryHead(o, 15, n)); Arrays.fill(o.hr, 58); T.eq("close, below", "Heart close to your usual. HRV below usual.", LightData.recoveryHead(o, 25, n)); Arrays.fill(o.hr, 63); n.rmFirst3 = 20; n.rmLast3 = 30; T.eq("faster, climbed", "Faster heart most of the night. HRV climbed late.", LightData.recoveryHead(o, 25, n)); Arrays.fill(o.us, Double.NaN); T.eq("no usual by the hour: only the HRV", "HRV climbed late.", LightData.recoveryHead(o, 25, n));

        // ---- ECG
        ecg(90, new int[] { 40, 41 }, 60); RhythmStatement.Statement ok = st(RhythmStatement.REGULAR, "Regular rhythm"); j = keep("ecg", LightData.ecg(res, strip, ok, "Regular", "66", "2", BED, LON));
        T.eq("two checked beats lead", "Two beats came early", val(j, "head")); T.eq("every clean gap", 89, n(val(j, "rows"), "],[") + 1); T.eq("only checked early beats are blue, the one ruled out is not", 2, n(val(j, "rows"), ",1,")); T.eq("the report's rate", "66", val(j, "hr")); T.ok("the app's word", val(j, "word").equals("This app: Regular timing")); T.ok("the not-an-all-clear line", j.contains("It is not an all-clear"));
        T.near("how much sooner: against the beats around it", 350, Double.parseDouble(val(j, "rows").split("\\],\\[")[39].split(",")[3]), 30);
        T.eq("one", "One beat came early", LightData.ecgHead(ok, "Regular", 1)); T.eq("none: the app's own statement", "Regular rhythm", LightData.ecgHead(ok, "Regular", 0)); String af = "Irregular rhythm: a pattern like atrial fibrillation (AF)"; T.eq("an AF-like statement is never softened by a count", af, LightData.ecgHead(st(RhythmStatement.AF_LIKE, af), "AF-like", 3)); T.eq("nor not judged", "Rhythm not judged", LightData.ecgHead(st(RhythmStatement.NOT_JUDGED, "Rhythm not judged"), "-", 2)); T.eq("no statement, no word", "Rhythm not judged", LightData.ecgHead(null, null, 2)); T.eq("many", "14 beats came early", LightData.ecgHead(st(RhythmStatement.EARLY_BEATS, "x"), "Early beats", 14));
        j = keep("ecg_af", LightData.ecg(res, strip, st(RhythmStatement.AF_LIKE, af), "AF-like", "112", "2", BED, LON)); T.ok("anything but regular carries the app's safety line", j.contains("Chest pain, fainting"));
        ecg(4, new int[0], -1); T.eq("3 gaps draw", "true", val(keep("ecg_few", LightData.ecg(res, strip, st(RhythmStatement.NOT_JUDGED, "Rhythm not judged"), "-", "-", "-", BED, LON)), "ok")); ecg(3, new int[0], -1); T.eq("2 gaps do not", "false", val(LightData.ecg(res, strip, ok, "Regular", "66", "0", BED, LON), "ok"));
        int[] many = new int[24]; for (int i = 0; i < 24; i++) many[i] = 12 + i * 16; ecg(400, many, -1); keep("ecg_many", LightData.ecg(res, strip, st(RhythmStatement.EARLY_BEATS, "Mostly regular, with early beats"), "Early beats", "70", "24", BED, LON)); T.eq("no analysis", "false", val(keep("ecg_none", LightData.ecg(null, null, null, null, null, null, BED, LON)), "ok"));

        // ---- TRENDS
        List<TrendSeries.Series> l = lines(84, 0); double nd = (BED + 50000) / 86400.0; j = keep("trends", LightData.trends(l, nd, LON));
        for (TrendSeries.Series x : l) { TrendChange.Change c = TrendChange.of(x, nd, false); LightData.Week w = LightData.week(x, nd, 0); T.ok(x.name + ": the newest week is WHAT CHANGED's", w != null && w.c.z == c.z && w.c.recent == c.recent && w.c.dir == c.dir); T.ok(x.name + ": past the edge = TrendChange says changed", (Math.abs(w.y) >= w.lim - 1e-9) == c.changed()); String p = TrendChange.fmtA(c, c.recent).replace(" u", ""); T.ok(x.name + ": printed as there", j.contains("\"t\":\"" + p + "\"")); 
            for (int b = 1; b < 12; b++) { LightData.Week q = LightData.week(x, nd, b); if (q != null) T.ok(x.name + " week -" + b + ": edge and rule agree", (Math.abs(q.y) >= q.lim - 1e-9) == (q.c.dir != 0) && q.c.k <= 7 && q.base.length == q.c.n); } }
        T.ok("the first weeks have no 30 days before them: null, not a guess", LightData.week(l.get(0), nd, 11) == null && j.contains("\"wk\":[null")); 
        T.eq("one out", "Resting heart above its usual stream", val(LightData.trends(lines(84, 9).subList(0, 1), nd, LON), "head")); keep("trends_jump", LightData.trends(lines(84, 9), nd, LON));
        List<TrendChange.Change> cs = new ArrayList<>(); T.eq("nothing known", "Not enough this week to judge", LightData.trendsHead(cs)); TrendChange.Change c1 = new TrendChange.Change(); c1.known = true; c1.name = "HRV"; cs.add(c1); T.eq("steady", "Nothing has left its usual stream", LightData.trendsHead(cs)); c1.dir = -1; T.eq("below", "HRV below its usual stream", LightData.trendsHead(cs)); TrendChange.Change c2 = new TrendChange.Change(); c2.known = true; c2.dir = 1; cs.add(c2); T.eq("two", "Two streams outside their usual", LightData.trendsHead(cs));
        T.eq("8 nights: still learning", "false", val(keep("trends_none", LightData.trends(lines(8, 0), nd, LON)), "ok")); keep("trends_thin", LightData.trends(lines(26, 0), nd, LON)); T.eq("no series at all", "false", val(LightData.trends(new ArrayList<TrendSeries.Series>(), nd, LON), "ok"));

        pages();
    }
    /** The most different numbers in any plain list of 12 or more numbers (a matrix of 0 and 1 has two): a day of data would have many. */
    static int longest(String p) { int best = 0; java.util.regex.Matcher m = java.util.regex.Pattern.compile("(-?\\d*\\.?\\d+|null)(\\s*,\\s*(-?\\d*\\.?\\d+|null)){11,}").matcher(p); while (m.find()) best = Math.max(best, new java.util.HashSet<String>(Arrays.asList(m.group().split("\\s*,\\s*"))).size()); return best; }
    static String rows(String j) { return val(j, "rows"); }

    // ---- the table, the assets, the process
    static void pages() throws Exception {
        long size = 0; String x = T.text(AS + "x.js"), gl = T.text(AS + "glow.js"); File[] fs = T.repo(AS).listFiles(); for (File f : fs) size += f.length(); T.ok("light assets under 400 KB (" + size + ")", size < 400000);
        T.eq("five pages in the order of the tabs", "today night recovery ecg trends", LightPages.ALL[0].id + " " + LightPages.ALL[1].id + " " + LightPages.ALL[2].id + " " + LightPages.ALL[3].id + " " + LightPages.ALL[4].id);
        for (LightPages.Row r : LightPages.ALL) {
            String p = T.text(AS + r.id + ".html"); T.eq(r.id + ": one place for the data", 1, n(p, "<!--MG-->")); T.ok(r.id + ": waits for its data (MGX.run)", p.contains("MGX.run("));
            // was: String h = LightPages.html(p, x, gl, "AAAA", "{\"ok\":false}"); T.ok(r.id + ": nothing is asked for from outside the page", !h.contains(" src=") && !h.matches("(?s).*(https?:|file:|@import|XMLHttpRequest|fetch\\(|<iframe|<img|localStorage).*") && !h.replace("url(data:", "").contains("url(") && h.contains("window.MG={\"ok\":false}"));      // 0.155.0 LIGHT6 (was)
            String h = LightPages.html(p, x, gl, T.text(AS + "kit.js"), "AAAA", "{\"ok\":false}", 1f); T.ok(r.id + ": nothing is asked for from outside the page", !h.contains(" src=") && !h.matches("(?s).*(https?:|file:|@import|XMLHttpRequest|fetch\\(|<iframe|<img|localStorage).*") && !h.replace("url(data:", "").contains("url(") && h.contains("window.MG={\"ok\":false}"));      // 0.155.0 LIGHT6: the six new pages bring kit.js
            T.ok(r.id + ": none of anyone's numbers left in the page", longest(p) < 5 && !p.matches("(?s).*(23:05|07:03|16:10|22 Dec|54\\.1|34\\.26).*"));
            T.ok(r.id + ": no long dash in its words", !p.contains("\u2014"));
        }
        T.ok("30 frames a second at most, rests after 20 s without a touch", gl.contains("n-lt<30") && gl.contains("REST=20000")); T.ok("a lost picture and a missing WebGL 2 are told to the app", gl.contains("webglcontextlost") && gl.contains("MGX.fail('no WebGL 2')"));
        T.ok("the ECG page keeps its line", T.text(AS + "ecg.html").contains("<b>Not an all-clear</b>"));
        String q0 = LightPages.html("<style>@font-face{src:url(../font.woff)}</style><canvas id=c></canvas><script src=\"../glow.js\"></script><script>go()</script>", "XX", "GG", "FF", "{}"); T.eq("a page made with the engine one folder up and no place for the data", "<style>@font-face{src:url(data:font/woff;base64,FF)}</style><canvas id=c></canvas><script>window.MG={};</script><script>XX</script><script>GG</script><script>go()</script>", q0);
        // a builder without data
        LightPages.Row r = new LightPages.Row("onebeat", "One beat", null); String m = LightPages.text(r, LightPages.Out.none("Your ankle strap has no pulse in this reading.")); T.ok("null and a reason = the calm sentence", val(m, "ok").equals("false") && val(m, "miss").equals("Your ankle strap has no pulse in this reading.") && val(m, "title").equals("One beat")); T.ok("no reason given: still a sentence", val(LightPages.text(r, null), "miss").length() > 20); T.ok("a null object is a missing page", LightPages.Out.of(null, "why").json == null && LightPages.Out.of(null, "why").why.equals("why"));
        T.eq("text can not close the script tag", "{\"a\":\"\\u003c/script>\"}", LightPages.safe("{\"a\":\"</script>\"}")); T.eq("an unknown page opens the first", 0, LightPages.indexOf("nope"));
        // remembered failures
        T.ok("one hard failure or two slow ones hide the way in", LightGate.givenUp(LightGate.after(0, true)) && !LightGate.givenUp(LightGate.after(0, false)) && LightGate.givenUp(LightGate.after(1, false)));
        T.ok("only the phone's own answer is a hard failure, an error in one page is not", LightGate.hard("no WebGL 2") && LightGate.hard("context lost") && !LightGate.hard("frame buffer") && !LightGate.hard("x is undefined") && !LightGate.hard(null));
        T.ok("a picture dropped while the screen was off, told just after coming back, is drawn again; later it is a failure", LightGate.lostOnReturn("context lost", 300) && LightGate.lostOnReturn("renderer", 0) && !LightGate.lostOnReturn("context lost", 5000) && !LightGate.lostOnReturn("no WebGL 2", 10) && !LightGate.lostOnReturn("slow", 10));
        T.ok("nothing on the phone: no way in", !LightGate.has(null) && !LightGate.has(new HealthModel.Data()));
        // the process rule: only the :light and :report activities touch a WebView
        String act = T.text(SRC + "LightActivity.java"), man = T.text("app/src/main/AndroidManifest.xml"); T.ok("own process, own data folder, no file or address", man.contains("android:name=\".LightActivity\"") && man.contains("android:process=\":light\"") && act.contains("setDataDirectorySuffix(\"light\")") && act.contains("setAllowFileAccess(false)") && act.contains("setBlockNetworkLoads(true)") && act.contains("onRenderProcessGone") && act.contains("web.destroy()") | act.contains("w.destroy()"));
        for (String q : new String[] { "LightBuild", "LightData", "LightGate", "LightPages" }) T.ok(q + " never touches a WebView", !T.text(SRC + q + ".java").contains("android.webkit"));
        T.ok("no strap, no write, no store in the light classes", !(T.text(SRC + "LightBuild.java") + T.text(SRC + "LightData.java")).matches("(?s).*(SendGate|writeCharacteristic|execSQL|\\.edit\\(\\)|INSERT|DELETE FROM).*"));
    }
}
