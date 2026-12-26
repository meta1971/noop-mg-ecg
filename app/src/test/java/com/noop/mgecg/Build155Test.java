package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** 0.155.0: the triple check: one check or more for every fix. */
public final class Build155Test {
    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static void put(File f, String s) throws Exception { f.getParentFile().mkdirs(); Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8)); }
    static String get(File f) throws Exception { return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : null; }
    static ByteArrayInputStream zip(String... nameText) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream(); ZipOutputStream z = new ZipOutputStream(b);
        for (int i = 0; i < nameText.length; i += 2) { z.putNextEntry(new ZipEntry(nameText[i])); z.write(nameText[i + 1].getBytes(StandardCharsets.UTF_8)); z.closeEntry(); } z.close(); return new ByteArrayInputStream(b.toByteArray());
    }
    static long at(int y, int mo, int d, int h, int mi) { java.util.GregorianCalendar c = new java.util.GregorianCalendar(y, mo - 1, d, h, mi, 0); return c.getTimeInMillis() / 1000L; }
    static String hm(long s) { java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm"); return f.format(new java.util.Date(s * 1000L)); }
    static int count(String t, String k) { int n = 0; for (int i = t.indexOf(k); i >= 0; i = t.indexOf(k, i + 1)) n++; return n; }

    public static void main(String[] a) throws Exception {
        T.suite("Build155Test");
        // ---- PRIVATEKEEP
        File base = Files.createTempDirectory("mg155").toFile(), in = new File(base, "in"), ext = new File(base, "ext/private"), fresh = new File(base, "fresh"); fresh.mkdirs();
        put(new File(in, "body_actions.json"), "taught"); put(new File(in, "body_marks_2025-03-01.jsonl"), "marks"); put(new File(in, "lead_packets/L1_A.pkt"), "packet"); put(new File(in, "lead_packets/strap_gains.txt"), "gains");
        put(new File(in, "lab_board/b.txt"), "board"); put(new File(in, "light_failed"), "no"); put(new File(in, "body_actions.json.new"), "half"); put(new File(in, "selfcheck/x"), "no");
        T.eq("private files copied out", 5, SafeKeep.privateCopy(in, ext, true)); T.eq("again: nothing to do", 0, SafeKeep.privateCopy(in, ext, true));
        T.eq("a packet's text", "packet", get(new File(ext, "lead_packets/L1_A.pkt"))); T.ok("other private files stay out", !new File(ext, "light_failed").exists() && !new File(ext, "selfcheck/x").exists() && !new File(ext, "body_actions.json.new").exists());
        put(new File(in, "body_actions.json"), "taught two"); T.eq("a changed file goes again", 1, SafeKeep.privateCopy(in, ext, true)); T.eq("its new text", "taught two", get(new File(ext, "body_actions.json")));
        put(new File(fresh, "body_actions.json"), "newer here"); T.eq("restore: the missing four", 4, SafeKeep.privateCopy(fresh, ext, false)); T.eq("restore never overwrites", "newer here", get(new File(fresh, "body_actions.json"))); T.eq("restore: the packet is back", "packet", get(new File(fresh, "lead_packets/L1_A.pkt")));
        T.ok("the mirror carries files/private", !Backup.skip("private/lead_packets/L1_A.pkt", 0L, 10000000L)); T.eq("no folder: nothing", 0, SafeKeep.privateCopy(new File(base, "none"), ext, true));
        String sk = T.text(SRC + "SafeKeep.java"), bk = T.text(SRC + "Backup.java"), ss = T.text(SRC + "StorageScreen.java");
        T.ok("called before the zip and the mirror, and after the files of a restore", sk.contains("privateCopy(c, true);      // 0.155.0") && bk.contains("SafeKeep.privateCopy(c, true);") && ss.indexOf("SafeKeep.privateCopy(a, false);") > ss.indexOf("r = readZip(in, root, dbIn, prefsIn)"));
        // ---- SPACECHECK
        T.ok("the daily copy asks for room before it writes", bk.indexOf("need155") > 0 && bk.indexOf("need155") < bk.indexOf("d.execSQL(\"VACUUM INTO")); T.ok("and clears a cut copy on every failure", bk.contains("if (!ok155) { SafeKeep.dropTemp(tmp);"));
        // ---- OTHERSTRAP
        T.eq("strap of a backup zip", "AA:BB", StorageScreen.zipStrap(zip("MANIFEST.txt", "x", "prefs/ux.xml", "<string name=\"addr\">no</string>", "prefs/" + DayLog.PREFS + ".xml", "<map><string name=\"addr\">AA:BB</string></map>", "files/a.bin", "z")));
        T.eq("no strap named", "", StorageScreen.zipStrap(zip("prefs/" + DayLog.PREFS + ".xml", "<map/>", "files/a.bin", "z"))); T.eq("files first: not searched", "", StorageScreen.zipStrap(zip("files/a.bin", "z")));
        T.ok("asked before a file is written", ss.indexOf("strapCheck155(a, uri);") < ss.indexOf("Restored r; try (InputStream in = a.getContentResolver()"));
        T.eq("copy of a pull", "B", HealthActivity.pullCopy155(zip("historical_bin_1.bin", "xx", "manifest.txt", "made_by=MG Heart 0.153.1-pro-B copy=B kind=full_pull\nreading ..."))); T.eq("an older pull names none", "", HealthActivity.pullCopy155(zip("manifest.txt", "reading start: 1"))); T.eq("a plain zip", "", HealthActivity.pullCopy155(zip("a.txt", "b")));
        // ---- ZIPMOVED
        TimeZone uk = TimeZone.getTimeZone("Europe/London"); KeepRules.Card k = new KeepRules.Card(); k.weeklyName = "MG_weekly_full_2025-03-02_0300.zip"; k.weeklyMs = 1L; k.weeklyBytes = 5L; k.nowMs = 2L;
        T.ok("still here: share it", KeepRules.shareText(k, uk).contains("is on this phone only")); k.weeklyGone = true; T.ok("moved: said so", KeepRules.shareText(k, uk).startsWith("MG_weekly_full_2025-03-02_0300.zip is no longer in Download/MGbackup/zip") && !KeepRules.shareText(k, uk).contains("on this phone only"));
        k.weeklyNeed = 1000L; T.ok("low space never names a zip that is gone", !KeepRules.lowSpaceText(k).contains("MG_weekly_full_2025")); k.copyName = "MG_backup_full_x.zip"; T.ok("a zip made by hand is still offered", KeepRules.shareText(k, uk).startsWith("MG_backup_full_x.zip"));
        // ---- BODYPROC, NOTEIDS
        T.ok("My body closed is no end of the app", SelfTestLogic.sideExit("com.noop.mgecg:body", 13) && !SelfTestLogic.sideExit("com.noop.mgecg:body", 4) && !SelfTestLogic.sideExit("com.noop.mgecg", 13)); T.ok("backup and alert have their own notes", BackupService.ID != KeepAlive.ID && BackupService.ID != IntakeNotifier.ID && !ss.contains("            nm.notify(4107,"));
        // ---- DSTDAY
        TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(uk);
        try {
            T.eq("spring night", "2027-03-27 04:00", hm(TodayModel.dayStartOf(at(2027, 3, 28, 2, 30)))); T.eq("autumn night", "2026-10-24 04:00", hm(TodayModel.dayStartOf(at(2026, 10, 25, 3, 0)))); T.eq("an ordinary night", "2026-12-24 04:00", hm(TodayModel.dayStartOf(at(2026, 12, 25, 1, 0)))); T.eq("after four", "2026-12-25 04:00", hm(TodayModel.dayStartOf(at(2026, 12, 25, 4, 0))));
            int bad = 0; for (long s = at(2026, 1, 1, 0, 0); s < at(2028, 1, 1, 0, 0); s += 900L) { long d = TodayModel.dayStartOf(s); if (d > s || s - d > 90001L || !hm(d).endsWith("04:00")) bad++; } T.eq("every quarter hour of two years", 0, bad);
            // ---- NIGHTAGE
            long bed = at(2025, 3, 3, 23, 0), up = at(2025, 3, 4, 6, 30); T.eq("this morning", "Last night", HealthActivity.nightWord155(bed, up, at(2025, 3, 4, 9, 0))); T.eq("same evening", "Last night", HealthActivity.nightWord155(bed, up, at(2025, 3, 4, 23, 0))); T.eq("two days on", "Night of Mon 3 Mar", HealthActivity.nightWord155(bed, up, at(2025, 3, 6, 20, 0)));
        } finally { TimeZone.setDefault(old); }
        // ---- PULLKEEP
        java.lang.reflect.Method own = LeadPull.class.getDeclaredMethod("own", long.class); own.setAccessible(true); Object first = own.invoke(null, 1L); for (long i = 2; i <= 14; i++) own.invoke(null, i); T.ok("14 runs on, run 1 is still known", own.invoke(null, 1L) == first);
        T.ok("a pull is kept per run", T.text(SRC + "LeadLink.java").contains("PULLS.put(l + \"|\" + p.triAt, p);") && T.text(SRC + "LeadLink.java").contains("PULLS.get(letter + \"|\" + triAt)"));
        // ---- PADWORDS
        T.ok("a pad is not a hand", LeadText.check("A", TriGo.role("PDV1", "A"), true, -1, 1).endsWith("check its lead and pad") && LeadText.check("A", TriGo.role("L1", "A"), true, -1, 1).endsWith("check which hand touches the clasp"));
        T.eq("no finger words in a gel-pad run", 2, count(T.text(SRC + "NewLookActivity.java"), "if (!LeadPads.is(LeadRun.runNow()) && live"));
        // ---- LABUNDO
        String ep = T.text(SRC + "EcgPage.java"); T.ok("a Lab start is checked, undone and put back", ep.contains("h.postDelayed(simCheck155, 1500L)") && ep.contains("simUndo155(true)") && ep.contains("if (!isRunning) { simLeftover155(); return; }")); T.ok("the battery keeps its own way", ep.contains("sim.mode != BatteryRunner.MODE) h.postDelayed(simCheck155"));
        // ---- SINCEKEEP, GOALHALF, FINDKEEP
        String ex = T.text(SRC + "ExportAll.java"); T.ok("the 'since' start moves only when every copy came", ex.contains("if (miss155.length() == 0) sp.edit().putLong(\"last_ok_t1_s\", t1).apply();") && count(ex, "putLong(\"last_ok_t1_s\"") == 2); T.ok("goal in half hours", T.text(SRC + "Daily.java").contains("goalH == Math.rint(goalH) ? \"%.0f\" : \"%.1f\""));
        T.eq("both redraws of You wait for the FIND box", 2, count(T.text(SRC + "HealthActivity.java"), "if (!findBusy155()) renderKeepScroll();"));
        // ---- the second review
        T.ok("room = the need itself, no 512 MB on top", bk.contains("free155 < need155") && bk.contains("fr155 - f.length() < 16L * KeepRules.MB") && !bk.contains("KeepRules.roomFor("));
        T.ok("no room for the database: settings and files still copied, no tidying", bk.indexOf("db155 = e;") > 0 && bk.indexOf("db155 = e;") < bk.indexOf("mirrorFiles(c, r, l);") && bk.indexOf("mirrorFiles(c, r, l);") < bk.indexOf("throw db155;") && bk.indexOf("throw db155;") < bk.indexOf("r.pruned = prune("));
        T.ok("a Lab start after a kill puts his own Auto-stop back first", ep.contains("else { simLeft155 = false; simLeftover155(); } simAutoBefore = "));
        long nowS = System.currentTimeMillis() / 1000L; java.util.List<TodayModel.NightStat> nl = new java.util.ArrayList<TodayModel.NightStat>(); T.ok("no nights: no optical HRV", Double.isNaN(HealthActivity.opt155(nl)));
        TodayModel.NightStat ns = new TodayModel.NightStat(); ns.bed = nowS - 9L * 3600L; ns.tstH = 7; ns.rmssd = 41; nl.add(ns); T.ok("last night's optical HRV", HealthActivity.opt155(nl) == 41.0); ns.bed -= 3L * 86400L; T.ok("three nights old: not shown as last night's", Double.isNaN(HealthActivity.opt155(nl)));
        // ---- third round: ECG reports, sleep, scores
        double[] bi = new double[60], mi = new double[60]; for (int i = 0; i < 60; i++) { bi[i] = i % 2 == 0 ? 450 : 1340; mi[i] = i == 20 || i == 45 ? 1700 : 850 + (i % 3) * 5; }
        T.ok("BIGEMINY: every second beat early: 67 bpm, not 133", Math.abs(EcgReport.meanRate(bi) - 60000.0 / 895) < 1.0); T.ok("a missed beat is still left out", Math.abs(EcgReport.meanRate(mi) - 60000.0 / 855) < 0.5);
        long ds = 1790049600L; TodayModel.Day dy = new TodayModel.Day(); dy.dayStart = ds; T.ok("LATEWAKE: day from 04:00", DailyData.sameDay155(dy, ds)); dy.dayStart = ds + 4 * 3600L; T.ok("woke 08:00: still today", DailyData.sameDay155(dy, ds)); dy.dayStart = ds - 20 * 3600L; T.ok("yesterday is not today", !DailyData.sameDay155(dy, ds));
        FatigueV2.Day fd = new FatigueV2.Day(); fd.start = ds; fd.loadHour[6] = 10; T.ok("a past day: half the hour", Math.abs(FatigueV2.loadTo(fd, ds + 23400L) - 5) < 1e-9); fd.asOf = ds + 23400L; T.ok("HOURCUT: today's hour is not cut twice", Math.abs(FatigueV2.loadTo(fd, ds + 23400L) - 10) < 1e-9);
        SleepRegularity.Result sr = new SleepRegularity.Result(); sr.sri = 70; SleepRegularity.Night n1 = new SleepRegularity.Night(); n1.bedMin = 1380; n1.wakeMin = 1800; n1.asleepMin = 400; sr.nights.add(n1); SleepRegularity.Night n2 = new SleepRegularity.Night(); n2.bedMin = 1370; n2.wakeMin = 1940; n2.asleepMin = 480;
        SleepRegularity.Result s2 = SleepRegularity.withNights(sr, java.util.Collections.singletonList(n2)); T.ok("RESTSAME: the Rest page's figures, the index kept", s2.sri == 70 && Math.abs(s2.meanSleepH - 8.0) < 1e-9 && s2.bedMean == 1370 && sr.nights.get(0) == n1); T.ok("no nights given: unchanged", SleepRegularity.withNights(sr, null) == sr);
        T.eq("NOTHEART: the tag says it in words", true, HrGuards.textOf("heart/-") != null && HrGuards.textOf("heart/-").startsWith("This record could not be read")); T.ok("other tags as before", HrGuards.textOf(null) == null && HrGuards.T_REST.equals(HrGuards.textOf("rest/130")));
        String l5 = T.text(SRC + "Live500.java"); int mb = l5.indexOf("static double meanBeatNoiseEstimate()"); String body = l5.substring(mb, l5.indexOf("\n    }", mb)).replaceAll("(?m)^\\s*// was: .*$", ""); T.ok("TWOLOCKS: LOCK is never asked for while NQ is held", body.indexOf("synchronized (LOCK)") > 0 && body.indexOf("synchronized (LOCK)") < body.indexOf("synchronized (NQ)") && body.lastIndexOf("synchronized (LOCK)") == body.indexOf("synchronized (LOCK)"));
        java.util.List<double[]> wp = new java.util.ArrayList<double[]>(); for (int i = 0; i < 30; i++) wp.add(new double[] { i, 60, 90, 420 }); T.eq("PARTWEEK: a half-logged night is left out, the 7 before it stand", 7, SleepArch.week(wp, Double.NaN, 40, 200).n); T.eq("a whole night counts itself and 6 before", 7, SleepArch.week(wp, 60, 90, 420).n);
        // LASTNIGHT: a night slept in pieces is added from the Rest page (invented times)
        TimeZone tz0 = TimeZone.getDefault(); TimeZone.setDefault(uk); try {
            RhythmData.Series se = new RhythmData.Series(); se.days = 3; long m0 = at(2025, 1, 10, 0, 0); se.baseLocalSec = m0; se.newest = at(2025, 1, 12, 7, 35);
            SleepRegularity.Night old1 = new SleepRegularity.Night(); old1.day = 0; old1.bedMin = 1300; old1.wakeMin = 1640; old1.asleepMin = 330; java.util.List<SleepRegularity.Night> ln = new java.util.ArrayList<SleepRegularity.Night>(java.util.Collections.singletonList(old1));
            java.util.List<long[]> rs = new java.util.ArrayList<long[]>(); rs.add(new long[] { at(2025, 1, 11, 22, 50), at(2025, 1, 12, 7, 30), 25200L });
            java.util.List<SleepRegularity.Night> got = RhythmData.withLast155(se, ln, rs); T.eq("LASTNIGHT: added", 2, got.size()); T.ok("with the Rest page's times", got.get(1).day == 1 && got.get(1).bedMin == 1370 && got.get(1).wakeMin == 1890 && got.get(1).asleepMin == 420); T.eq("the list given is not changed", 1, ln.size());
            T.eq("already there: not twice", 2, RhythmData.withLast155(se, got, rs).size()); rs.set(0, new long[] { at(2025, 1, 11, 13, 0), at(2025, 1, 11, 17, 0), 12600L }); T.eq("an afternoon sleep is no night", 1, RhythmData.withLast155(se, ln, rs).size());
            WellbeingModel.Out wo = new WellbeingModel.Out(); wo.enough = true; wo.evidence = "Your data: asleep 5 h 30 last night; x"; long bd = Math.floorDiv(m0, 86400L); T.ok("yesterday evening's night: words as they were", WellbeingActivity.dated155(wo, ln, bd, bd + 1).evidence.contains("last night;")); T.ok("an older night is named by its date", WellbeingActivity.dated155(wo, ln, bd, bd + 2).evidence.startsWith("Last night is not in the log yet. This is the night of Fri 10 Jan.") && !wo.evidence.contains("last night;"));
        } finally { TimeZone.setDefault(tz0); }
        // GELREPEAT: the gel-pad session turns the wrists and the belt itself: no repeat for that; a missing strap still asks
        RunCheck.Rec g1 = new RunCheck.Rec(), g2 = new RunCheck.Rec(); g1.h10 = g2.h10 = 1; g1.run = g2.run = LeadPads.CODES[1]; g1.triAt = 1000L; g2.triAt = 61000L; T.eq("GELREPEAT: a gel-pad run, straps on: no repeat", false, RunCheck.offer(g1, g2)); g2.h10 = 0; T.eq("belt lost: repeat", true, RunCheck.offer(g1, g2));
        System.exit(T.done());
    }
}
