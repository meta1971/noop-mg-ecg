package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (B9EXPORT, C1, TOKENS) NEW. TestFiles on temporary folders (which files, joined files, the index, the size limits, the period, the Full pull's
//   battery files), ReadingPull's events_db.csv (window, columns = mg_strap_events.csv), and the export's key-line tokens (the 0.146.0 lines in, the strap battery lines still out).

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class TestFilesTest {
    private TestFilesTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long NOW_MS = 1_797_400_000_000L;

    static File put(File dir, String name, String text, long mtMs) throws Exception {
        File f = new File(dir, name); Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8)); f.setLastModified(mtMs); return f;
    }
    /** Runs exportFrom into an in-memory zip; returns entry name (without the id prefix) -> text. */
    static Map<String, String> run(File[] dirs, long sinceMs, StringBuilder info, long maxFile, long maxTotal, int[] carried) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        ExportSink sink = new ExportSink("X", bo, null, 6);
        carried[0] = TestFiles.exportFrom(dirs, sinceMs, sink, info, maxFile, maxTotal);
        sink.finish("X_00_INDEX.txt", "index");
        Map<String, String> out = new TreeMap<>();
        try (ZipInputStream z = new ZipInputStream(new java.io.ByteArrayInputStream(bo.toByteArray()))) {
            ZipEntry e; while ((e = z.getNextEntry()) != null) { ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int k; while ((k = z.read(buf)) > 0) b.write(buf, 0, k); String n = e.getName(); if (!n.equals("X_00_INDEX.txt")) out.put(n.substring(2), new String(b.toByteArray(), StandardCharsets.UTF_8)); }
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        T.suite("TestFilesTest");

        // ---- names
        T.eq("spo2_catch.csv joins mg_spo2_catch.csv", 0, TestFiles.mergedOf("spo2_catch.csv"));
        T.eq("a dated catch file too", 0, TestFiles.mergedOf("spo2_catch_20261218.csv"));
        T.eq("the export name itself", 0, TestFiles.mergedOf("mg_spo2_catch.csv"));
        T.eq("spo2_calc", 1, TestFiles.mergedOf("spo2_calc.csv"));
        T.eq("probe62_<date>.csv", 2, TestFiles.mergedOf("probe62_20261218.csv"));
        T.eq("decode_check.csv", 3, TestFiles.mergedOf("decode_check.csv"));
        T.eq("not a research file", -1, TestFiles.mergedOf("spo2_catchy.csv"));
        T.eq("a .txt is not joined", -1, TestFiles.mergedOf("probe62.txt"));
        T.ok("test files", TestFiles.isTest("test_G1_1797400000.csv") && TestFiles.isTest("test_G1_1797400000_score.txt") && TestFiles.isTest("nap_score.txt"));
        T.ok("not test files", !TestFiles.isTest("test_G1.bin") && !TestFiles.isTest("labrador_log_1.txt") && !TestFiles.isTest("contest.csv") && !TestFiles.isTest("tests.csv") && !TestFiles.isTest(null));
        T.ok("battery files", TestFiles.isBattery("battery_truth_1797400000.csv") && TestFiles.isBattery("battery_bank.csv") && !TestFiles.isBattery("battery_x.txt") && !TestFiles.isBattery("daylog_battery.csv"));

        // ---- the export part
        File root = Files.createTempDirectory("tfiles").toFile(), ext = new File(root, "ext"), prv = new File(root, "prv"); ext.mkdirs(); prv.mkdirs();
        long t = NOW_MS - 3600_000L;
        put(ext, "spo2_catch.csv", "ms,entry_ts,k\n1,2,3\n", t);
        put(ext, "probe62_20261217.csv", "ms,strap_s,trigger,ch,set,result,value\n10,11,WIN,2,13,1,7\n", t);
        put(ext, "probe62_20261218.csv", "ms,strap_s,trigger,ch,set,result,value\n20,21,WIN,4,1,1,9", t);      // no newline at the end
        put(ext, "probe62_x.csv", "other,header\n5,6\n", t);
        put(prv, "decode_check.csv", "id,n,bad\n18,100,0\n", t);
        put(prv, "spo2_catch.csv", "this one is in the second folder: not used\n", t);
        put(ext, "test_G1_1797396400.csv", "min,cue\n0,start\n", t);
        put(ext, "test_G1_1797396400_score.txt", "score 3/4\n", t);
        put(ext, "battery_truth_1797396400.csv", "s,rr\n0,845\n", t);
        put(ext, "labrador_log_1797396400.txt", "x\n", t);
        put(ext, "old_probe.csv", "x\n", t);
        put(ext, "tests.csv", "a source named like the index: not carried\n", t);
        put(ext, "test_old_1700000000.csv", "old\n", NOW_MS - 30L * 86400_000L);
        StringBuilder info = new StringBuilder(); int[] n = new int[1];
        Map<String, String> z = run(new File[] { ext, prv, null }, NOW_MS - 7L * 86400_000L, info, 1L << 20, 4L << 20, n);
        T.eq("export: the files written", "[battery_truth_1797396400.csv, decode_check.csv, probe62.csv, spo2_catch.csv, test_G1_1797396400.csv, test_G1_1797396400_score.txt, tests.csv]", z.keySet().toString());
        T.eq("mg_spo2_catch.csv = the first folder's file", "ms,entry_ts,k\n1,2,3\n", z.get("spo2_catch.csv"));
        T.eq("mg_probe62.csv: joined in name order, header once, another header after an empty line, a newline at the end", "ms,strap_s,trigger,ch,set,result,value\n10,11,WIN,2,13,1,7\n20,21,WIN,4,1,1,9\n\nother,header\n5,6\n", z.get("probe62.csv"));
        T.eq("mg_decode_check.csv from the private folder", "id,n,bad\n18,100,0\n", z.get("decode_check.csv"));
        T.eq("a test file as it is", "min,cue\n0,start\n", z.get("test_G1_1797396400.csv"));
        T.eq("its score file", "score 3/4\n", z.get("test_G1_1797396400_score.txt"));
        T.eq("a battery file", "s,rr\n0,845\n", z.get("battery_truth_1797396400.csv"));
        String idx = z.get("tests.csv");
        T.ok("mg_tests.csv: header", idx != null && idx.startsWith(TestFiles.INDEX_HEADER + "\n"));
        T.eq("mg_tests.csv: one row per file carried", 8, idx == null ? -1 : idx.split("\n").length - 1);
        T.ok("mg_tests.csv: a joined source names its export file", idx != null && idx.contains("probe62_x.csv,probe62,17,") && idx.contains(",mg_probe62.csv\n"));
        T.ok("the period: a file written before it is left out", idx != null && !idx.contains("test_old_1700000000.csv"));
        T.eq("export_info line", "research_files,8\n", info.toString());
        T.eq("export: how many carried", 8, n[0]);

        // ---- size limits: one file over the file limit, and the total
        StringBuilder i2 = new StringBuilder();
        Map<String, String> z2 = run(new File[] { ext }, 0L, i2, 30L, 60L, n);
        String idx2 = z2.get("tests.csv");
        T.ok("a file over the limit is left out and named", idx2 != null && idx2.contains("probe62_20261217.csv,probe62,") && idx2.contains("," + TestFiles.LEFT_OUT + "\n"));
        T.ok("export_info: left out", i2.toString().contains("research_files_left_out,"));
        long carriedBytes = 0; for (String line : idx2.split("\n")) { String[] c = line.split(","); if (c.length == 5 && !c[4].equals(TestFiles.LEFT_OUT) && !c[0].equals("file")) carriedBytes += Long.parseLong(c[2]); }
        T.ok("the total stays under its limit: " + carriedBytes, carriedBytes <= 60L);

        // ---- nothing to carry: nothing written
        File empty = new File(root, "empty"); empty.mkdirs(); put(empty, "labrador_log_1.txt", "x\n", t);
        StringBuilder i3 = new StringBuilder(); Map<String, String> z3 = run(new File[] { empty }, 0L, i3, 1L << 20, 4L << 20, n);
        T.ok("no research file: no file, no info line", z3.isEmpty() && i3.length() == 0 && n[0] == 0);

        // ---- the Full pull's battery files
        long r0 = NOW_MS / 1000L - 7200L, r1 = r0 + 330L;
        File pd = new File(root, "pull"); pd.mkdirs();
        put(pd, "battery_truth_A.csv", "a\n", (r0 + 100) * 1000L);
        put(pd, "battery_bank.csv", "bank\n", (r1 + 3600) * 1000L);
        put(pd, "battery_frames_old.csv", "old\n", (r0 - 7200) * 1000L);
        put(pd, "battery_score_late.csv", "late\n", (r1 + 2 * 86400) * 1000L);
        put(pd, "battery_note.txt", "no\n", (r0 + 100) * 1000L);
        put(pd, "battery_big.csv", "0123456789012345678901234567890123456789\n", (r0 + 100) * 1000L);
        LinkedHashMap<String, byte[]> pm = TestFiles.pullMembers(pd, r0, r1, 20L, 100L);
        T.eq("pull: battery_*.csv from the reading's start to a day after its end, under the limits, name order", "[battery_bank.csv, battery_truth_A.csv]", pm.keySet().toString());
        T.eq("pull: the bytes", "a\n", new String(pm.get("battery_truth_A.csv"), StandardCharsets.UTF_8));
        T.ok("pull: no folder", TestFiles.pullMembers(new File(root, "none"), r0, r1).isEmpty());

        // ---- C1: events_db.csv
        String man = "made_by=x\nFull pull of one ECG reading (WHOOP MG, MG Heart app 0.146.0)\nreading start (strap time, unix): 1797396400\nreading end: 1797396730\nposition or activity tag: none\n";
        long[] w = ReadingPull.eventWindow(man);
        T.ok("events window: 60 s before the start to 900 s after it", w != null && w[0] == 1797396400L - 60L && w[1] == 1797396400L + 900L);
        long[] wl = ReadingPull.eventWindow(man.replace("reading end: 1797396730", "reading end: 1797397600"));
        T.ok("a reading longer than 900 s: to 60 s after its end", wl != null && wl[1] == 1797397600L + 60L);
        T.ok("no start: no window", ReadingPull.eventWindow("made_by=x\n") == null && ReadingPull.eventWindow(null) == null);
        long[] ts = { 1797396500L, 1797396600L, 1797396420L }; int[] id = { 118, 119, 16 }; long[] ms = { 1797396501000L, 1797396601000L, 1797396420500L };
        String[] in = { "0200641E00", "01AABB", "00" }, dec = { "window 30 s", "N=1", "x; strap clock 1000 not plausible, stored at phone time" };
        String csv = ReadingPull.eventsDbCsv(ts, id, ms, in, dec, 3);
        String[] lines = csv.split("\n");
        T.eq("events_db.csv header = mg_strap_events.csv's", SummaryExport.Rows.EVENT_HEADER, lines[0]);
        T.eq("events_db.csv: one row per stored event", 4, lines.length);
        T.eq("row = Rows.dbEventRow (118)", SummaryExport.Rows.dbEventRow(ms[0], ts[0], 118, StrapEvents.name(118), in[0], dec[0]), lines[1]);
        T.ok("row: the strap's own clock for a phone-time row", lines[3].split(",", -1)[5].equals("1000"));
        T.eq("events_db.csv: none", SummaryExport.Rows.EVENT_HEADER + "\n", ReadingPull.eventsDbCsv(new long[0], new int[0], new long[0], new String[0], new String[0], 0));
        String rp = T.text(SRC + "ReadingPull.java");
        T.ok("Full pull, lead-run pull (make) and Send all new (makeBatch) add events_db.csv", rp.split("addEventsDb\\(a, files\\);", -1).length == 3);
        T.ok("the events read is a SELECT of strap_events by strap time, every id", rp.contains("\"SELECT ts, id, ms, inner, dec FROM strap_events WHERE ts BETWEEN ? AND ? ORDER BY ts, id LIMIT \"") && !rp.toUpperCase(Locale.US).contains("INTO STRAP_EVENTS"));
        T.ok("build() adds the battery files once, the session's own (FIX146 review R3: BatteryRunner.pullMembers; the date-window TestFiles.pullMembers is not called)", rp.contains("BatteryRunner.pullMembers(dir, (long) t0)") && !NoDeleteGuardTest.codeOf(rp).contains("TestFiles.pullMembers(") && rp.contains("TestFiles.PULL_README"));

        // ---- the key-line tokens (F2b)
        java.util.List<String> tok = java.util.Arrays.asList(SummaryExport.LOG_TOKENS);
        for (String k : new String[] { "TODAY_LOAD_STUCK", "TODAY_LOAD", "CATCH_", "SPO2_", "PROBE62", "UNKNOWN_FRAME", "DECODE_", "GTEST_", "SENDGATE", "BATTERY_" }) T.ok("key lines take " + k, tok.contains(k));
        T.ok("the old tokens kept", tok.containsAll(java.util.Arrays.asList("HEADLESS", "DAYLOG_", "EVENT id=124", "PROCESS_EXIT", "CAPTURE_", "SELFTEST", "NIGHT_REBUILD")));
        String p = "2026-12-18 21:00:00.000\t1797400000000\t";
        for (String l : new String[] { "TODAY_LOAD_STUCK 95 s: a new load is started", "CATCH_STOP_FORCED k=2", "SPO2_CALC r=0.61", "PROBE62 ch=2 set=13 v=7", "UNKNOWN_FRAME type=51 len=20 head=AA", "DECODE_MISMATCH id=26 n=10 bad=1", "GTEST_START G1", "SENDGATE op=14 refused", "BATTERY_RUN start s=3" })
            T.ok("key line: " + l, SummaryExport.isLinkLine(p + l));
        for (String l : new String[] { "EVENT id=3 name=BATTERY_LEVEL seq=12 ch=x src=pull frameLen=30 payloadLen=19 ts=1797400000 payload=00", "BATTERY_LEVEL pct=81 src=live", "EVENT id=63 name=EXTENDED_BATTERY_INFORMATION seq=1 src=pull payload=00", "TX GET_BATTERY_LEVEL", "R18_DECODE ts=1797281300 hr=61" })
            T.ok("still not a key line: " + l, !SummaryExport.isLinkLine(p + l));
        T.ok("a strap battery name beside a test-battery line is a key line", SummaryExport.isLinkLine(p + "BATTERY_RUN after GET_BATTERY_LEVEL"));
        T.ok("strapBatteryOnly", SummaryExport.strapBatteryOnly("BATTERY_LEVEL pct=1") && !SummaryExport.strapBatteryOnly("BATTERY_SCORE s=1"));
        String se = T.text(SRC + "SummaryExport.java");
        int hook = se.indexOf("try { TestFiles.export(app, rs, sink, info); }"), ev = se.indexOf("try { events(app, rs, sink, info, PP); }"), inf = se.indexOf("sink.put(\"mg_export_info.csv\", info.toString());");
        T.ok("the hook: after the events part, before export_info, once", hook > ev && hook < inf && se.split("TestFiles\\.export\\(", -1).length == 2);
        String tf = NoDeleteGuardTest.codeOf(T.text(SRC + "TestFiles.java"));
        T.ok("TestFiles writes, renames and removes no file", !tf.contains(".delete(") && !tf.contains("renameTo") && !tf.contains("FileOutputStream") && !tf.contains("FileWriter") && !tf.contains("Files.write") && !tf.contains("Protocol.") && !tf.contains("void send(int cmd"));
        System.exit(T.done());
    }
}
