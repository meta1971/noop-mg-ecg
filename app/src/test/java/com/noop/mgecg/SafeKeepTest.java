package com.noop.mgecg;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.zip.CRC32;

/**
 * 0.129.0 (SAFEKEEP): the pure parts of safe keeping. KeepRules: which files the nightly archive packs (kinds, age by name and by write time, never the newest or an
 * open file, never a reading's files, put-back hold, raw history not read yet), zips per day and size, names, index, the read-back check, space, weekly and share
 * bookkeeping, card texts. ArchiveRead: pack with both checks (a broken outside copy or a changed original keeps every original), entries from the index, find by day,
 * read / copy / extract with the CRC check, unpack and release for an export. ReadingFrames finds the same frames before and after its history files are packed.
 * StorageScreen's zip writer and reader: entry count, a differing file is never overwritten, write times come back.
 */
public final class SafeKeepTest {
    private SafeKeepTest() {}

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long NOW_S = 1796880000L;                 // 2026-12-10 ~ (UTC)
    static final long NOW = NOW_S * 1000L, D = 86400L;

    static KeepRules.FileInfo fi(String n, long bytes, long mtimeS) { return new KeepRules.FileInfo(n, bytes, mtimeS * 1000L); }
    static Set<String> names(List<KeepRules.FileInfo> l) { Set<String> s = new HashSet<>(); for (KeepRules.FileInfo f : l) s.add(f.name); return s; }

    public static void main(String[] a) throws Exception {
        T.suite("SafeKeepTest");
        TimeZone.setDefault(UTC);
        stamps();
        selection();
        partsAndNames();
        indexAndChecks();
        spaceWeeklyShare();
        texts();
        File tmp = Files.createTempDirectory("safekeep").toFile();
        try {
            packing(new File(tmp, "p"));
            corruptOutside(new File(tmp, "c"));
            readingFrames(new File(tmp, "r"));
            backupZip(new File(tmp, "z"));
            aside(new File(tmp, "a"));
            h10Packed(new File(tmp, "h"));
        } finally { rm(tmp); }
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ KeepRules
    static void stamps() {
        T.eq("stamp of an H10 ECG name", 1796852471L, KeepRules.stamp("h10_ecg_1796852471.csv"));
        T.eq("stamp of a reconstructed_waveform188_ name (not the 188)", 1796852471L, KeepRules.stamp("reconstructed_waveform188_1796852471.csv"));
        T.eq("stamp of a 13-digit name", 1796852471L, KeepRules.stamp("labrador_log_1796852471123.txt"));
        T.eq("stamp of a day name = its midnight", KeepRules.dayStamp("20261205"), KeepRules.stamp("unknown_frames_20261205.hex"));
        T.eq("no stamp", 0L, KeepRules.stamp("ecg_history.json"));
        T.eq("StorageScreen.stamp is the same rule", KeepRules.stamp("h10_rr_1796852467.csv"), StorageScreen.stamp("h10_rr_1796852467.csv"));
        T.ok("h10_rr_ and h10_log_ are not packed by the night", !KeepRules.autoKind("h10_rr_1.csv") && !KeepRules.autoKind("h10_log_1.txt"));
        T.ok("but an older zip may hold them", KeepRules.archivable("h10_rr_1.csv") && KeepRules.archivable("h10_log_1.txt"));
        T.ok("reports, strips, live frames are never packed", !KeepRules.archivable("ecg_report_1796852471.html") && !KeepRules.archivable("ecg_strip_1796852471.png") && !KeepRules.archivable("realtime_ecg_bin_1796852471.bin"));
    }

    static void selection() {
        long r = NOW_S - 9 * D + 100;                                         // a reading 9 days ago
        long[] readings = { r };
        List<KeepRules.FileInfo> fs = new ArrayList<>();
        fs.add(fi("h10_ecg_" + (NOW_S - 5 * D) + ".csv", 100, NOW_S - 5 * D + 1700));               // old, closed: packed
        fs.add(fi("h10_ecg_" + (NOW_S - 2 * D) + ".csv", 100, NOW_S - 2 * D + 1700));               // young name
        fs.add(fi("h10_ecg_" + (NOW_S - 5 * D + 3600) + ".csv", 100, NOW_S - D));                    // old name, written yesterday (open)
        fs.add(fi("h10_ecg_" + (r - 600) + ".csv", 100, r + 1200));                                  // overlaps the reading
        fs.add(fi("h10_ecg_" + (NOW_S - 3600) + ".csv", 100, NOW_S - 60));                           // newest H10 ECG
        fs.add(fi("h10_rr_" + (NOW_S - 6 * D) + ".csv", 100, NOW_S - 6 * D + 9000));                // nights read these: never
        fs.add(fi("h10_log_" + (NOW_S - 6 * D) + ".txt", 100, NOW_S - 6 * D + 9000));
        fs.add(fi("historical_bin_" + (NOW_S - 6 * D) + ".bin", 100, NOW_S - 6 * D));               // packed
        fs.add(fi("historical_bin_" + (NOW_S - 6 * D + 100) + ".bin", 100, NOW_S - 6 * D + 100));   // not read by the day log yet
        fs.add(fi("historical_bin_" + (r + 1800) + ".bin", 100, r + 1800));                          // the pull after the reading: packed (ReadingFrames reads it there)
        fs.add(fi("historical_bin_" + (NOW_S - 7 * D) + ".bin", 100, NOW_S - 7 * D));               // put back 2 days ago (hold)
        fs.add(fi("historical_bin_" + (NOW_S - 60) + ".bin", 100, NOW_S - 60));                      // newest
        fs.add(fi("labrador_log_" + (NOW_S - 10 * D) + ".txt", 100, NOW_S - 8 * D - 10));           // holds the reading at r: packed (ReadingPull reads it there)
        fs.add(fi("labrador_log_" + (NOW_S - 8 * D) + ".txt", 100, NOW_S - 4 * D - 10));            // packed
        fs.add(fi("labrador_log_" + (NOW_S - 4 * D) + ".txt", 100, NOW_S - 4 * D + 50));            // newest log: may be open
        java.text.SimpleDateFormat d8 = new java.text.SimpleDateFormat("yyyyMMdd"); d8.setTimeZone(UTC);
        String rDay = d8.format(new java.util.Date(r * 1000L)), oldDay = d8.format(new java.util.Date((NOW_S - 7 * D) * 1000L)), newDay = d8.format(new java.util.Date((NOW_S - 5 * D) * 1000L));
        fs.add(fi("unknown_frames_" + rDay + ".hex", 100, r + 9 * 3600));                            // the reading's day
        fs.add(fi("unknown_frames_" + oldDay + ".hex", 100, NOW_S - 6 * D - 3600));                  // packed
        fs.add(fi("unknown_frames_" + newDay + ".hex", 100, NOW_S - 4 * D - 3600));                  // newest day file
        fs.add(fi("reconstructed_waveform_" + (NOW_S - 6 * D) + ".csv", 100, NOW_S - 6 * D));       // packed
        fs.add(fi("reconstructed_waveform_" + (NOW_S - D) + ".csv", 100, NOW_S - D));               // the newest of its kind stays
        fs.add(fi("realtime_ecg_bin_" + (NOW_S - 6 * D) + ".bin", 100, NOW_S - 6 * D));             // a reading's live frames: never
        fs.add(fi("ecg_report_" + r + ".html", 100, r));
        fs.add(fi("h10_ecg_" + (NOW_S - 6 * D) + ".csv.part", 100, NOW_S - 6 * D));
        fs.add(fi("h10_ecg_" + (NOW_S - 6 * D + 7) + ".csv", 100, 0));                              // unknown write time
        Set<String> hold = new HashSet<>(); hold.add("historical_bin_" + (NOW_S - 7 * D) + ".bin");
        Set<String> notReady = new HashSet<>(); notReady.add("historical_bin_" + (NOW_S - 6 * D + 100) + ".bin");
        List<KeepRules.FileInfo> got = KeepRules.select(fs, NOW, 3, readings, hold, notReady, UTC);
        Set<String> want = new HashSet<>(Arrays.asList("h10_ecg_" + (NOW_S - 5 * D) + ".csv", "historical_bin_" + (NOW_S - 6 * D) + ".bin", "labrador_log_" + (NOW_S - 8 * D) + ".txt",
                "historical_bin_" + (r + 1800) + ".bin", "labrador_log_" + (NOW_S - 10 * D) + ".txt",
                "unknown_frames_" + oldDay + ".hex", "reconstructed_waveform_" + (NOW_S - 6 * D) + ".csv"));
        T.eq("the night packs exactly these", want, names(got));
        boolean sorted = true; for (int i = 1; i < got.size(); i++) if (KeepRules.stamp(got.get(i).name) < KeepRules.stamp(got.get(i - 1).name)) sorted = false;
        T.ok("oldest first", sorted);
        Set<String> noReading = names(KeepRules.select(fs, NOW, 3, new long[0], hold, notReady, UTC));
        T.ok("with no reading its H10 file and its day's frames file are packed too", noReading.contains("h10_ecg_" + (r - 600) + ".csv") && noReading.contains("unknown_frames_" + rDay + ".hex"));
        T.ok("nothing at all when every file is young", KeepRules.select(fs, NOW - 20 * D * 1000L, 3, readings, hold, notReady, UTC).isEmpty());
        T.ok("hold null and notReady null are allowed", KeepRules.select(fs, NOW, 3, readings, null, null, UTC).size() > got.size());
        T.ok("frames day kept for a reading ending after midnight", KeepRules.keepFramesDay("unknown_frames_" + d8.format(new java.util.Date((r + 1800) * 1000L)) + ".hex", readings, UTC));
    }

    static void partsAndNames() {
        List<KeepRules.FileInfo> p = new ArrayList<>();
        long d1 = NOW_S - 6 * D, d2 = NOW_S - 5 * D;
        p.add(fi("historical_bin_" + d1 + ".bin", 100, d1)); p.add(fi("historical_bin_" + (d1 + 10) + ".bin", 100, d1)); p.add(fi("historical_bin_" + (d1 + 20) + ".bin", 100, d1));
        p.add(fi("h10_ecg_" + d2 + ".csv", 500, d2)); p.add(fi("h10_ecg_" + (d2 + 10) + ".csv", 50, d2));
        List<KeepRules.Part> parts = KeepRules.parts(p, 250, 10000, UTC);
        T.eq("day 1 split at 250 bytes into 2 zips, day 2 into 2 (a 500-byte file alone)", 4, parts.size());
        T.eq("first zip holds two files", 2, parts.get(0).files.size());
        T.eq("second zip of a day has k = 1", 1, parts.get(1).k);
        T.eq("a big file gets its own zip", 500L, parts.get(2).bytes);
        T.ok("days in order", parts.get(0).day.compareTo(parts.get(2).day) < 0);
        List<KeepRules.Part> cap = KeepRules.parts(p, 250, 150, UTC);
        T.eq("the night's cap: after 200 bytes no new zip starts", 1, cap.size());
        T.eq("the first zip always goes, however big", 1, KeepRules.parts(p.subList(3, 4), 250, 1, UTC).size());
        String z = KeepRules.zipName("2026-12-05", "20261210_033012", 0), z2 = KeepRules.zipName("2026-12-05", "20261210_033012", 2);
        T.eq("zip name", "MG_archive_2026-12-05_20261210_033012.zip", z);
        T.eq("its day", "2026-12-05", KeepRules.dayOfZip(z));
        T.eq("day of a second zip", "2026-12-05", KeepRules.dayOfZip(z2));
        T.eq("0.39.0 zip names read the same", "2026-11-02", KeepRules.dayOfZip("MG_archive_2026-11-02_20261103_101500.zip"));
        T.eq("not an archive", null, KeepRules.dayOfZip("MG_backup_full_2026-12-07_0352.zip"));
    }

    static void indexAndChecks() {
        String ln = KeepRules.indexLine("h10_ecg_1796852471.csv", 8694419L, 0xF1E2D3C4L, 1796852471123L);
        Map<String, long[]> ix = KeepRules.parseIndex(KeepRules.INDEX_HEAD + "\n" + ln + "\nbad line\n\n");
        T.eq("index: one good line", 1, ix.size());
        long[] v = ix.get("h10_ecg_1796852471.csv");
        T.ok("index round trip (CRC above 2^31)", v != null && v[0] == 8694419L && v[1] == 0xF1E2D3C4L && v[2] == 1796852471123L);
        Map<String, long[]> want = new HashMap<>(), app = new HashMap<>(), out = new HashMap<>(), now = new HashMap<>();
        for (String n : new String[] { "a", "b", "c", "d", "e" }) { want.put(n, new long[] { 10, 99, 5000 }); app.put(n, new long[] { 10, 99 }); out.put(n, new long[] { 10, 99 }); now.put(n, new long[] { 10, 5000 }); }
        out.put("b", new long[] { 10, 98 });                 // outside copy differs
        app.remove("c");                                     // missing in the app's zip
        now.put("d", new long[] { 11, 5000 });               // original grew after packing
        now.put("e", new long[] { 10, 5001 });               // original rewritten after packing
        T.eq("only a file checked in both zips and unchanged may go", Arrays.asList("a"), KeepRules.verifiedBoth(want, app, out, now));
        T.ok("sameAll: equal", KeepRules.sameAll(app, new HashMap<>(app)));
        T.ok("sameAll: one CRC off", !KeepRules.sameAll(out, app));
        T.ok("sameAll: empty is never the same", !KeepRules.sameAll(new HashMap<String, long[]>(), new HashMap<String, long[]>()));
    }

    static void spaceWeeklyShare() {
        long GB = KeepRules.GB, MB = KeepRules.MB;
        T.ok("1.99 GB free is low", KeepRules.lowSpace(2 * GB - 1));
        T.ok("2 GB free is not low", !KeepRules.lowSpace(2 * GB));
        T.ok("unknown free space is not called low", !KeepRules.lowSpace(-1));
        T.ok("room: 1 GB free for 400 MB", KeepRules.roomFor(GB, 400 * MB));
        T.ok("no room: 800 MB free for 400 MB (keeps 512 MB spare)", !KeepRules.roomFor(800 * MB, 400 * MB));
        T.ok("no room when free is unknown", !KeepRules.roomFor(-1, 1));
        T.eq("a zip needs twice its input (app zip + outside copy)", 2 * 100 * MB + MB, KeepRules.archiveNeed(100 * MB));
        long H = 3600000L;
        T.ok("weekly: never made = due", KeepRules.weeklyDue(NOW, 0, 0));
        T.ok("weekly: 6.5 days ago = due (stays on its night)", KeepRules.weeklyDue(NOW, NOW - 156 * H, 0));
        T.ok("weekly: 6 days ago = not due", !KeepRules.weeklyDue(NOW, NOW - 144 * H, 0));
        T.ok("weekly: tried 10 h ago = not again", !KeepRules.weeklyDue(NOW, 0, NOW - 10 * H));
        T.ok("share due for a new zip", KeepRules.shareDue("MG_backup_full_2026-12-07_0352.zip", "MG_backup_full_2026-11-30_0350.zip"));
        T.ok("share not due once sent", !KeepRules.shareDue("MG_backup_full_2026-12-07_0352.zip", "MG_backup_full_2026-12-07_0352.zip"));
        T.ok("share not due with no zip", !KeepRules.shareDue("", ""));
        // the weekly zips kept: the newest two
        List<String> zips = Arrays.asList("MG_weekly_full_2026-11-16_0331.zip", "MG_weekly_full_2026-11-30_0333.zip", "MG_weekly_full_2026-11-23_0332.zip", "MG_weekly_full_2026-12-07_0352.zip",
                "MG_backup_full_2026-11-01_1200.zip", "MG_backup_full_2026-12-08_2010.zip", "MG_weekly_full_2026-11-09_0330 (1).zip", "MG_weekly_full_2026-11-02.zip", "notes.txt");
        T.eq("rotation: every weekly zip older than the one just checked, by name = date", Arrays.asList("MG_weekly_full_2026-11-30_0333.zip", "MG_weekly_full_2026-11-23_0332.zip", "MG_weekly_full_2026-11-16_0331.zip"),
                KeepRules.weeklyToDrop(zips, "MG_weekly_full_2026-12-07_0352.zip", true));
        T.ok("rotation: a failed check keeps every zip", KeepRules.weeklyToDrop(zips, "MG_weekly_full_2026-12-07_0352.zip", false).isEmpty());
        boolean manual = false; for (String n : KeepRules.weeklyToDrop(zips, "MG_weekly_full_2026-12-07_0352.zip", true)) if (!n.startsWith("MG_weekly_full_") || n.contains("(") || !KeepRules.isWeekly(n)) manual = true;
        T.ok("rotation: hand-made zips, renamed copies and other names are never chosen", !manual && !KeepRules.isWeekly("MG_backup_full_2026-12-08_2010.zip") && !KeepRules.isWeekly("MG_weekly_full_2026-11-09_0330 (1).zip"));
        T.ok("rotation: a hand-made zip as 'newest' changes nothing", KeepRules.weeklyToDrop(zips, "MG_backup_full_2026-12-08_2010.zip", true).isEmpty());
        T.ok("rotation: the zip just checked is not the newest by name (clock moved): nothing goes", KeepRules.weeklyToDrop(zips, "MG_weekly_full_2026-11-30_0333.zip", true).isEmpty());
        T.ok("rotation: the zip just checked is not there: nothing goes", KeepRules.weeklyToDrop(zips, "MG_weekly_full_2026-12-14_0330.zip", true).isEmpty());
        T.eq("rotation: two weekly zips: the older goes once the new one is checked", Arrays.asList("MG_weekly_full_2026-11-30_0333.zip"), KeepRules.weeklyToDrop(Arrays.asList("MG_weekly_full_2026-11-30_0333.zip", "MG_weekly_full_2026-12-07_0352.zip"), "MG_weekly_full_2026-12-07_0352.zip", true));
        T.ok("rotation: only the new one: it stays", KeepRules.weeklyToDrop(Arrays.asList("MG_weekly_full_2026-12-07_0352.zip"), "MG_weekly_full_2026-12-07_0352.zip", true).isEmpty());
        // review S (3, 7, M17): the weekly check
        T.ok("weekly check: all equal", KeepRules.weeklyChecked(true, 120, 120, 5000000L, 5000000L, 5000000L));
        T.ok("weekly check: MediaStore did not finish it", !KeepRules.weeklyChecked(false, 120, 120, 5000000L, 5000000L, 5000000L));
        T.ok("weekly check: an entry failed (-1)", !KeepRules.weeklyChecked(true, 120, -1, 5000000L, 5000000L, 5000000L));
        T.ok("weekly check: an entry missing", !KeepRules.weeklyChecked(true, 120, 119, 5000000L, 5000000L, 5000000L));
        T.ok("weekly check: 0 entries read of 0 written", !KeepRules.weeklyChecked(true, 0, 0, 5000000L, 5000000L, 5000000L));
        T.ok("weekly check: the copy is shorter than written", !KeepRules.weeklyChecked(true, 120, 120, 5000000L, 4999940L, 5000000L));
        T.ok("weekly check: MediaStore reports another size", !KeepRules.weeklyChecked(true, 120, 120, 5000000L, 5000000L, 4999940L));
        T.ok("weekly check: nothing written", !KeepRules.weeklyChecked(true, 120, 120, 0L, 0L, 0L));
        // review S (4): an export unpacks at most a third of the free space above 512 MB
        T.eq("export budget at 3.5 GB free", KeepRules.GB, KeepRules.exportBudget(3L * KeepRules.GB + 512L * KeepRules.MB));
        T.eq("export budget under 512 MB", 0L, KeepRules.exportBudget(400L * KeepRules.MB));
        T.eq("export budget unknown free", 0L, KeepRules.exportBudget(-1L));
        // review S (5): the restored day log's marks
        Map<String, Long> marks = KeepRules.ingMarks("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <long name=\"ing_historical_bin_1796000000.bin\" value=\"4096\" />\n    <long name=\"ing_historical_bin_1796000600.bin\" value=\"100\" />\n    <int name=\"r18_future_clean\" value=\"1\" />\n    <long name=\"last_ms\" value=\"5\" />\n</map>");
        T.eq("ingest marks read from daylog.xml", 2, marks.size());
        Map<String, Long> packedRaw = new java.util.TreeMap<>(); packedRaw.put("historical_bin_1796000000.bin", 4096L); packedRaw.put("historical_bin_1796000600.bin", 200L); packedRaw.put("historical_bin_1796001200.bin", 50L); packedRaw.put("labrador_log_1796000000.txt", 9L);
        T.eq("unread raw: grown since its mark, and never marked; never a log", Arrays.asList("historical_bin_1796000600.bin", "historical_bin_1796001200.bin"), KeepRules.unreadRaw(packedRaw, marks));
        long need = KeepRules.weeklyNeed(3 * GB, GB);
        T.ok("weekly zip guard: made when 512 MB stay free after it", KeepRules.roomFor(need + 512 * MB, need));
        T.ok("weekly zip guard: not made when less than 512 MB would stay", !KeepRules.roomFor(need + 511 * MB, need));
        Map<String, Long> h = KeepRules.parseHold("a\t" + (NOW - 2 * D * 1000L) + "\nb\t" + (NOW - 20 * D * 1000L) + "\nbroken\nc\tx\n", NOW);
        T.eq("hold keeps the 2-day entry only", 1, h.size());
        T.eq("hold round trip", h, KeepRules.parseHold(KeepRules.formatHold(h), NOW));
    }

    static void texts() {
        KeepRules.Card c = new KeepRules.Card();
        c.free = 1500L * KeepRules.MB; c.root = "MGbackup"; c.weeklyName = "MG_backup_full_2026-12-07_0352.zip"; c.weeklyBytes = 2 * KeepRules.GB; c.shareName = "MG_backup_full_2026-11-30_0350.zip"; c.shareApp = "Google Drive"; c.shareMs = NOW - 9 * D * 1000L;
        String low = KeepRules.lowSpaceText(c);
        T.ok("low-space warning under 2 GB names the one safe step", low.contains("1.46 GB free") && low.contains("share this week's backup off the phone") && low.contains("MG_backup_full_...") && low.contains("Files > Download > MGbackup > zip") && low.contains("never deletes"));
        c.free = 3 * KeepRules.GB; T.eq("no warning with room", "", KeepRules.lowSpaceText(c));
        c.weeklyNeed = 5 * KeepRules.GB; c.free = 3 * KeepRules.GB; c.weeklyName = "MG_weekly_full_2026-12-07_0352.zip";
        String stuck = KeepRules.lowSpaceText(c);
        T.ok("weekly zip could not be made: honest text, even with room above 2 GB", stuck.startsWith("This week's backup could not be made: it needs about 5.00 GB free and 3.00 GB is free.") && stuck.contains("share it off the phone") && stuck.contains("then delete it yourself") && !stuck.contains("Nothing else needs deleting"));
        c.weeklyName = ""; T.ok("no weekly zip yet and no room: honest text", KeepRules.lowSpaceText(c).startsWith("No weekly backup could be made yet"));
        c.weeklyNeed = 0; c.weeklyName = "MG_backup_full_2026-12-07_0352.zip";
        String sh = KeepRules.shareText(c, UTC);
        T.ok("share text: this week's zip is on the phone only", sh.startsWith("MG_backup_full_2026-12-07_0352.zip (2.00 GB) is on this phone only"));
        T.ok("share text: the last copy and the honest limit", sh.contains("sent to Google Drive on") && sh.contains("cannot check that a copy arrived"));
        T.ok("share, auto and low-space texts say the newest weekly zip is kept", KeepRules.WEEKLY_WHY.startsWith("The phone keeps the newest weekly backup; the previous one is replaced only after the new one is checked") && sh.contains(KeepRules.WEEKLY_WHY) && KeepRules.autoText("03:30", "MGbackup").contains(KeepRules.WEEKLY_WHY) && low.contains(KeepRules.WEEKLY_WHY));
        c.copyName = "MG_backup_full_2026-12-08_2010.zip"; c.copyBytes = 3 * KeepRules.GB;
        T.ok("share text: a newer hand-made zip is the one to copy", KeepRules.shareText(c, UTC).startsWith("MG_backup_full_2026-12-08_2010.zip (3.00 GB) is on this phone only"));
        c.copyName = "";
        String auto = KeepRules.autoText("03:30", "MGbackup");
        T.ok("auto text: 3 days, both checks, both folders, never trimmed", auto.contains("older than 3 days") && auto.contains("Download/MGbackup/archive") && auto.contains("Download/MGbackup/zip") && auto.contains("never trimmed"));
        T.eq("space rows", 4, KeepRules.spaceRows(c).length);
        c.nextNightMs = NOW + 3600000L; c.weeklyMs = NOW - 2 * D * 1000L; c.runHour = 3; c.runMinute = 30;
        long nx = KeepRules.runAtOrAfter(c.weeklyMs + KeepRules.WEEK_MS - 12L * 3600000L, 3, 30, UTC);
        T.ok("next weekly: the first 03:30 run at or after 6.5 days", nx >= c.weeklyMs + KeepRules.WEEK_MS - 12L * 3600000L && nx - (c.weeklyMs + KeepRules.WEEK_MS - 12L * 3600000L) < D * 1000L && KeepRules.nextWeeklyLine(c, UTC).endsWith("03:30 (with the night's run)"));
        T.ok("notify text", KeepRules.notifyText("x.zip", KeepRules.GB).equals("x.zip (1.00 GB) is ready and checked. Tap to copy it off the phone: pick Google Drive, a computer or another place you trust."));
    }

    // ------------------------------------------------------------------ ArchiveRead and the two checks
    static File write(File d, String name, byte[] b, long mtimeMs) throws IOException { d.mkdirs(); File f = new File(d, name); try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); } f.setLastModified(mtimeMs); return f; }
    static byte[] bytes(int n, int seed) { byte[] b = new byte[n]; java.util.Random r = new java.util.Random(seed); for (int i = 0; i < n; i++) b[i] = (byte) (i % 7 == 0 ? r.nextInt(256) : 'a' + (i % 13)); return b; }
    static long crc(byte[] b) { CRC32 c = new CRC32(); c.update(b); return c.getValue(); }

    /** An outside copy into dir; hurt (may be null) changes the copy after it is written (a copy cut short, a flipped byte). */
    interface Hurt { void on(File copy) throws IOException; }
    static ArchiveRead.Outside copyTo(final File dir) { return copyTo(dir, null); }
    static ArchiveRead.Outside copyTo(final File dir, final Hurt hurt) {
        return new ArchiveRead.Outside() { File t;
            @Override public void copy(File z) throws IOException { dir.mkdirs(); t = new File(dir, z.getName()); Files.copy(z.toPath(), t.toPath()); if (hurt != null) hurt.on(t); }
            @Override public InputStream open() throws IOException { return new FileInputStream(t); } };
    }

    static void packing(File root) throws Exception {
        long t1 = (NOW_S - 6 * D) * 1000L + 1234, t2 = (NOW_S - 6 * D + 50) * 1000L + 777;
        byte[] b1 = bytes(300000, 1), b2 = bytes(1000, 2);
        File f1 = write(root, "historical_bin_" + (NOW_S - 6 * D) + ".bin", b1, t1), f2 = write(root, "labrador_log_" + (NOW_S - 6 * D + 50) + ".txt", b2, t2);
        Map<String, File> by = new HashMap<>(); by.put(f1.getName(), f1); by.put(f2.getName(), f2);
        List<KeepRules.FileInfo> files = Arrays.asList(new KeepRules.FileInfo(f1.getName(), f1.length(), f1.lastModified()), new KeepRules.FileInfo(f2.getName(), f2.length(), f2.lastModified()));
        String day = KeepRules.dayKey(f1.getName(), UTC);
        File zf = new File(new File(root, "archive"), KeepRules.zipName(day, "20261210_033000", 0)); zf.getParentFile().mkdirs();
        ArchiveRead.Packed pk = ArchiveRead.packChecked(zf, files, by, copyTo(new File(root, "outside")));
        T.ok("pack: zip kept", pk.zipKept && zf.exists() && !new File(zf.getPath() + ".part").exists());
        T.eq("pack: both originals may go", new HashSet<>(Arrays.asList(f1.getName(), f2.getName())), new HashSet<>(pk.removable));
        T.eq("pack: read back from the app's zip", 2, pk.inApp.size());
        T.eq("pack: read back from the outside copy", 2, pk.outside.size());
        T.eq("pack: whole zip reads back (2 files + index)", 3, ArchiveRead.countWhole(new FileInputStream(zf)));
        List<ArchiveRead.Entry> es = ArchiveRead.entries(zf);
        T.eq("entries: the index is not a file", 2, es.size());
        ArchiveRead.Entry e1 = null; for (ArchiveRead.Entry e : es) if (e.name.equals(f1.getName())) e1 = e;
        T.ok("entries: exact write time from the index", e1 != null && e1.mtimeMs == t1);
        T.ok("entries: size and CRC", e1 != null && e1.bytes == b1.length && e1.crc == crc(b1));
        T.ok("read: the same bytes", Arrays.equals(b1, ArchiveRead.read(e1)));
        boolean threw = false; try { ArchiveRead.read(new ArchiveRead.Entry(zf, e1.name, e1.bytes, e1.crc ^ 1L, e1.mtimeMs)); } catch (IOException x) { threw = true; }
        T.ok("read: a CRC that does not match throws", threw);
        // the originals go (SafeKeep.dropVerified does this on the phone)
        T.ok("originals removed for the test", f1.delete() && f2.delete());
        final long from = NOW_S - 6 * D - 10, to = NOW_S - 6 * D + 10;
        String[] span = ArchiveRead.daySpan(from, to, UTC);
        List<ArchiveRead.Entry> hit = ArchiveRead.find(root, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return n.startsWith("historical_bin_") && st >= from && st <= to; } }, span[0], span[1]);
        T.eq("find: the history file by its name time", 1, hit.size());
        T.eq("find: zips of other days are not opened", 0, ArchiveRead.find(root, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return true; } }, "2027-01-01", "2027-01-02").size());
        File back = new File(root, "back"); back.mkdirs(); File x1 = new File(back, e1.name);
        T.ok("extract: written and checked", ArchiveRead.extract(e1, x1) && Arrays.equals(b1, Files.readAllBytes(x1.toPath())));
        T.eq("extract: its own write time again", t1 / 1000L, x1.lastModified() / 1000L);
        T.ok("extract: will not overwrite", !ArchiveRead.extract(e1, x1));
        List<ArchiveRead.Entry> all = ArchiveRead.find(root, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return true; } }, null, null);
        ArchiveRead.Unpacked u = ArchiveRead.unpack(all, new File(root, "tmp"), 200000);
        T.eq("unpack within the room: the small file", 1, u.files.size());
        T.eq("unpack: the big one is left out", 1, u.leftOut);
        T.ok("unpack: the copy keeps the write time", u.files.get(0).lastModified() / 1000L == t2 / 1000L);
        ArchiveRead.release(u);
        T.eq("release: the temporary copies are gone", 0, new File(root, "tmp").listFiles().length);
        T.ok("release: the zip stays", zf.exists());
        // the original changed after it was packed: it stays
        byte[] b3 = bytes(5000, 3); final File f3 = write(root, "h10_ecg_" + (NOW_S - 5 * D) + ".csv", b3, (NOW_S - 5 * D) * 1000L);
        Map<String, File> by3 = new HashMap<>(); by3.put(f3.getName(), f3);
        File z3 = new File(new File(root, "archive"), KeepRules.zipName("2026-12-05", "20261210_033001", 0));
        final ArchiveRead.Outside o = copyTo(new File(root, "outside"));
        ArchiveRead.Packed p3 = ArchiveRead.packChecked(z3, Arrays.asList(new KeepRules.FileInfo(f3.getName(), f3.length(), f3.lastModified())), by3, new ArchiveRead.Outside() {
            @Override public void copy(File z) throws IOException { try (FileOutputStream w = new FileOutputStream(f3, true)) { w.write(1); } o.copy(z); }
            @Override public InputStream open() throws IOException { return o.open(); } });
        T.ok("a file written to while it was packed stays, and the zip is dropped", p3.removable.isEmpty() && !p3.zipKept && !z3.exists() && f3.exists());
        ArchiveRead.Packed p4 = ArchiveRead.packChecked(z3, Arrays.asList(new KeepRules.FileInfo(f3.getName(), f3.length(), f3.lastModified())), by3, new ArchiveRead.Outside() {
            @Override public void copy(File z) throws IOException { throw new IOException("no room"); }
            @Override public InputStream open() throws IOException { throw new IOException("none"); } });
        T.ok("no outside copy: every original stays, the zip is dropped", p4.removable.isEmpty() && !p4.zipKept && !z3.exists() && p4.why.length() > 0);
    }

    static void corruptOutside(File root) throws Exception {
        Map<String, File> by = new HashMap<>(); List<KeepRules.FileInfo> files = new ArrayList<>();
        for (int i = 0; i < 3; i++) { File f = write(root, "h10_ecg_" + (NOW_S - 6 * D + i) + ".csv", bytes(200000, 10 + i), (NOW_S - 6 * D + i) * 1000L); by.put(f.getName(), f); files.add(new KeepRules.FileInfo(f.getName(), f.length(), f.lastModified())); }
        File zf = new File(new File(root, "archive"), KeepRules.zipName("2026-12-04", "20261210_033000", 0)); zf.getParentFile().mkdirs();
        final File od = new File(root, "outside");
        ArchiveRead.Packed pk = ArchiveRead.packChecked(zf, files, by, copyTo(od, new Hurt() { @Override public void on(File t) throws IOException {
            try (RandomAccessFile raf = new RandomAccessFile(t, "rw")) { raf.seek(400); int b = raf.read(); raf.seek(400); raf.write(b ^ 0x55); } } }));     // one byte flipped inside the first file
        T.ok("a broken outside copy: nothing may go", pk.removable.isEmpty());
        T.ok("a broken outside copy: the app's zip is dropped, the originals stay", !pk.zipKept && !zf.exists() && by.values().iterator().next().exists());
        T.ok("the app's own zip had read back whole", pk.inApp.size() == 3);
        T.eq("countWhole on a broken zip", -1, ArchiveRead.countWhole(new FileInputStream(new File(od, zf.getName()))));
        // review S (3) probe: the outside copy cut 60 bytes short (its entries all read back, only the end record is gone): nothing may go
        File zf2 = new File(new File(root, "archive"), KeepRules.zipName("2026-12-04", "20261210_033002", 0));
        ArchiveRead.Packed cut = ArchiveRead.packChecked(zf2, files, by, copyTo(new File(root, "outside2"), new Hurt() { @Override public void on(File t) throws IOException {
            try (RandomAccessFile raf = new RandomAccessFile(t, "rw")) { raf.setLength(raf.length() - 60); } } }));
        T.ok("a copy cut 60 bytes short: nothing may go, the zip is dropped", cut.removable.isEmpty() && !cut.zipKept && !zf2.exists() && cut.why.contains("byte for byte"));
        // a good one, then wholeCheck reads to the end
        File zf3 = new File(new File(root, "archive"), KeepRules.zipName("2026-12-04", "20261210_033003", 0));
        ArchiveRead.Packed good = ArchiveRead.packChecked(zf3, files, by, copyTo(new File(root, "outside3")));
        long[] w = ArchiveRead.wholeCheck(new FileInputStream(zf3));
        T.ok("a good copy: all may go", good.zipKept && good.removable.size() == 3);
        T.ok("wholeCheck: 3 files + index, every byte to the end, CRC of the file", w[0] == 4 && w[1] == zf3.length() && w[2] == ArchiveRead.crcOf(zf3));
        File flip = new File(root, "flip.zip"); Files.copy(zf3.toPath(), flip.toPath());
        try (RandomAccessFile raf = new RandomAccessFile(flip, "rw")) { raf.seek(flip.length() / 2); int fb = raf.read(); raf.seek(flip.length() / 2); raf.write(fb ^ 0x01); }
        T.ok("sameBytes: same length, one bit flipped: not the same (review S2, N02)", flip.length() == zf3.length() && !ArchiveRead.sameBytes(zf3, new FileInputStream(flip)));
        T.ok("sameBytes: the copy equals the zip; a cut copy does not", ArchiveRead.sameBytes(zf3, new FileInputStream(new File(new File(root, "outside3"), zf3.getName())))
                && !ArchiveRead.sameBytes(zf3, new FileInputStream(new File(new File(root, "outside2"), zf2.getName()))) && !ArchiveRead.sameBytes(zf3, null));
    }

    // ------------------------------------------------------------------ ReadingFrames before and after packing
    static byte[] frame(int layout, long time, int sub, long counter) {
        int len = layout == 18 ? 124 : 88; byte[] f = new byte[len];
        f[0] = (byte) 0xAA; f[1] = 1; int ln = len - 8; f[2] = (byte) ln; f[3] = (byte) (ln >> 8);
        f[8] = 47; f[9] = (byte) layout;
        for (int i = 0; i < 4; i++) { f[11 + i] = (byte) (counter >> (8 * i)); f[15 + i] = (byte) (time >> (8 * i)); }
        f[19] = (byte) sub; f[20] = (byte) (sub >> 8);
        for (int i = 21; i < len - 4; i++) f[i] = (byte) (time * 31 + i);
        CRC32 c = new CRC32(); c.update(f, 8, len - 12); long v = c.getValue();
        for (int i = 0; i < 4; i++) f[len - 4 + i] = (byte) (v >> (8 * i));
        return f;
    }
    static byte[] pull(long from, long to, long counter0) throws IOException { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); long k = counter0; for (long t = from; t <= to; t++) { o.write(frame(18, t, 0, k++)); if (t % 5 == 0) o.write(frame(26, t, (int) (t % 3), k++)); } return o.toByteArray(); }
    static String sig(ReadingFrames.Sets s) { StringBuilder b = new StringBuilder(); b.append(s.files).append('|'); for (List<byte[]> l : Arrays.asList(s.r16, s.r17, s.r18, s.r20, s.r21, s.r26)) { b.append(l.size()).append(':'); CRC32 c = new CRC32(); for (byte[] f : l) c.update(f); b.append(Long.toHexString(c.getValue())).append('|'); } return b.toString(); }

    static void readingFrames(File root) throws Exception {
        long t0 = NOW_S - 6 * D, t1 = t0 + 60;
        File p1 = write(root, "historical_bin_" + (t0 + 900) + ".bin", pull(t0 - 300, t0 + 30, 1000), (t0 + 900) * 1000L);
        File p2 = write(root, "historical_bin_" + (t0 + 4000) + ".bin", pull(t0 + 20, t0 + 400, 5000), (t0 + 4000) * 1000L);       // overlaps p1 (duplicate frames)
        File p3 = write(root, "historical_bin_" + (t0 + 9 * 3600) + ".bin", pull(t0 + 30, t0 + 50, 9000), (t0 + 9 * 3600) * 1000L);  // outside 6 h: not read
        ReadingFrames.Sets before = ReadingFrames.collect(root, t0, t1);
        T.ok("frames found before packing", before.r18.size() > 60 && before.r26.size() > 10 && before.files == 2);
        Map<String, File> by = new HashMap<>(); by.put(p1.getName(), p1); by.put(p2.getName(), p2); by.put(p3.getName(), p3);
        List<KeepRules.FileInfo> fl = new ArrayList<>(); for (File f : new File[] { p1, p2, p3 }) fl.add(new KeepRules.FileInfo(f.getName(), f.length(), f.lastModified()));
        File zf = new File(new File(root, "archive"), KeepRules.zipName(KeepRules.dayKey(p1.getName(), UTC), "20261210_033000", 0)); zf.getParentFile().mkdirs();
        ArchiveRead.Packed pk = ArchiveRead.packChecked(zf, fl.subList(0, 1), by, copyTo(new File(root.getParentFile(), "rf_out")));
        T.ok("one history file packed", pk.zipKept && pk.removable.size() == 1 && p1.delete());
        T.eq("one packed, one in the folder: the same frames", sig(before), sig(ReadingFrames.collect(root, t0, t1)));
        File zf2 = new File(new File(root, "archive"), KeepRules.zipName(KeepRules.dayKey(p2.getName(), UTC), "20261210_033000", 1));
        ArchiveRead.Packed pk2 = ArchiveRead.packChecked(zf2, fl.subList(1, 3), by, copyTo(new File(root.getParentFile(), "rf_out")));
        T.ok("the rest packed", pk2.zipKept && pk2.removable.size() == 2 && p2.delete() && p3.delete());
        T.eq("all packed: the same frames, in the same order", sig(before), sig(ReadingFrames.collect(root, t0, t1)));
        T.eq("a reading far from them still finds none", 0, ReadingFrames.collect(root, t0 + 30 * D, t1 + 30 * D).r18.size());
    }

    // ------------------------------------------------------------------ the backup zip: entry count, never overwrite a differing file, times back
    static void backupZip(File root) throws Exception {
        File src = new File(root, "src"), prefs = new File(root, "prefs"); src.mkdirs(); prefs.mkdirs();
        write(prefs, "a.xml", "<map/>".getBytes("UTF-8"), NOW);
        File g = write(src, "labrador_log_1796000000.txt", bytes(5000, 5), 1796000000000L);
        write(src, "ecg_report_1796000100.html", bytes(800, 6), 1796000100000L);
        write(new File(src, "archive"), "MG_archive_2026-11-30_20261203_033000.zip", bytes(300, 7), 1796100000000L);
        write(src, "x.csv.part", bytes(10, 8), NOW);
        File db = write(root, "db.copy", bytes(4000, 9), NOW);
        File zip = new File(root, "full.zip"); int[] ent = new int[1];
        int n;
        try (FileOutputStream o = new FileOutputStream(zip)) { n = StorageScreen.writeZip(o, src, db, prefs, true, "m", null, ent); }
        T.eq("backup zip: files (a .part is left out)", 3, n);
        T.eq("backup zip: entries = manifest + db + 1 setting + 3 files", 6, ent[0]);
        T.eq("backup zip reads back whole", ent[0], ArchiveRead.countWhole(new FileInputStream(zip)));
        File dst = new File(root, "dst"); dst.mkdirs();
        byte[] grown = bytes(9000, 5); write(dst, g.getName(), grown, NOW);                 // the log here has grown since the backup
        StorageScreen.Restored r;
        try (InputStream in = new FileInputStream(zip)) { r = StorageScreen.readZip(in, dst, new File(root, "db.out"), new File(root, "prefs.out")); }
        T.ok("restore: the grown log here is not overwritten", Arrays.equals(grown, Files.readAllBytes(new File(dst, g.getName()).toPath())));
        File side = new File(new File(dst, StorageScreen.RESTORED_DIR), g.getName());
        T.ok("restore: the zip's version goes into restored/", side.exists() && side.length() == 5000 && r.beside == 1);
        File rep = new File(dst, "ecg_report_1796000100.html");
        T.ok("restore: a missing file is put back with its write time", rep.exists() && Math.abs(rep.lastModified() - 1796000100000L) <= 2000 && r.files == 2);
        T.ok("restore: the archive zip comes back into archive/", new File(new File(dst, "archive"), "MG_archive_2026-11-30_20261203_033000.zip").exists());
        StorageScreen.Restored r2;
        try (InputStream in = new FileInputStream(zip)) { r2 = StorageScreen.readZip(in, dst, new File(root, "db.out"), new File(root, "prefs.out")); }
        T.ok("restore again: everything already there", r2.files == 0 && r2.beside == 0 && r2.skipped == 3);
    }

    // ------------------------------------------------------------------ review S (M25): a report taken off a list never overwrites one there
    static void aside(File root) throws Exception {
        File rem = new File(root, "removed");
        byte[] first = bytes(500, 21), second = bytes(700, 22), third = bytes(900, 23);
        File a1 = write(root, "ecg_report_1796000100.html", first, NOW);
        T.ok("aside: moved into removed", ArchiveRead.moveAside(rem, a1, NOW) && !a1.exists() && Arrays.equals(first, Files.readAllBytes(new File(rem, "ecg_report_1796000100.html").toPath())));
        File a2 = write(root, "ecg_report_1796000100.html", second, NOW);
        T.ok("aside: the same name again goes beside, the first stays", ArchiveRead.moveAside(rem, a2, NOW) && Arrays.equals(first, Files.readAllBytes(new File(rem, "ecg_report_1796000100.html").toPath()))
                && Arrays.equals(second, Files.readAllBytes(new File(rem, NOW + "_ecg_report_1796000100.html").toPath())));
        File a3 = write(root, "ecg_report_1796000100.html", third, NOW);
        T.ok("aside: a third time in the same millisecond: a third name", ArchiveRead.moveAside(rem, a3, NOW) && Arrays.equals(third, Files.readAllBytes(new File(rem, NOW + "_2_ecg_report_1796000100.html").toPath())));
        T.eq("aside: all three kept", 3, rem.listFiles().length);
        T.ok("aside target is never a file that is there", !KeepRules.asideTarget(rem, "ecg_report_1796000100.html", NOW).exists());
        T.ok("aside: a missing file is not moved", !ArchiveRead.moveAside(rem, new File(root, "nothing.html"), NOW));
    }

    // ------------------------------------------------------------------ review S (6): the H10 finders read a packed H10 ECG file
    static void h10Packed(File root) throws Exception {
        long st = NOW_S - 6 * D; byte[] b = bytes(30000, 31);
        File h = write(root, "h10_ecg_" + st + ".csv", b, st * 1000L + 1800000L);
        Map<String, File> by = new HashMap<>(); by.put(h.getName(), h);
        File zf = new File(new File(root, "archive"), KeepRules.zipName(KeepRules.dayKey(h.getName(), UTC), "20261210_033000", 0)); zf.getParentFile().mkdirs();
        ArchiveRead.Packed pk = ArchiveRead.packChecked(zf, Arrays.asList(new KeepRules.FileInfo(h.getName(), h.length(), h.lastModified())), by, copyTo(new File(root.getParentFile(), "h_out")));
        T.ok("H10 file packed and removed", pk.zipKept && pk.removable.size() == 1 && h.delete());
        File f = H10Validation.findH10(root, st + 600, 60);
        T.ok("findH10 finds the packed H10 file (unpacked into the cache, same bytes, own time)", f != null && f.getName().equals(h.getName()) && !f.getParentFile().equals(root)
                && Arrays.equals(b, Files.readAllBytes(f.toPath())) && Math.abs(f.lastModified() - (st * 1000L + 1800000L)) < 2000L);
        T.ok("findH10: none outside the window", H10Validation.findH10(root, st + 4000, 60) == null);
        File again = ArchiveRead.unpackOne(ArchiveRead.entries(zf).get(0), f.getParentFile(), 8);
        T.ok("unpackOne uses its copy again", again != null && again.equals(f));
        // review S2 (R2): copies of one call are never let go by the next unpack; a copy from before this process goes first
        Map<String, File> by2 = new HashMap<>(); List<KeepRules.FileInfo> fl2 = new ArrayList<>();
        for (int i = 0; i < 3; i++) { long s2 = st + 3600 + i * 1800; File x = write(root, "h10_ecg_" + s2 + ".csv", bytes(4000 + i, 40 + i), (s2 + 1800 - i * 7200) * 1000L); by2.put(x.getName(), x); fl2.add(new KeepRules.FileInfo(x.getName(), x.length(), x.lastModified())); }
        File zf4 = new File(new File(root, "archive"), KeepRules.zipName(KeepRules.dayKey(h.getName(), UTC), "20261210_033001", 0));
        ArchiveRead.Packed pk4 = ArchiveRead.packChecked(zf4, fl2, by2, copyTo(new File(root.getParentFile(), "h_out")));
        for (File x : by2.values()) x.delete();
        File od = new File(root.getParentFile(), "one"); od.mkdirs(); File stray = write(od, "old_copy.csv", bytes(10, 1), NOW + 99999999L);
        List<File> got = new ArrayList<>(); for (ArchiveRead.Entry e : ArchiveRead.entries(zf4)) got.add(ArchiveRead.unpackOne(e, od, 2));
        boolean allThere = pk4.zipKept; for (File x : got) allThere &= x != null && x.isFile();
        T.ok("unpackOne: all three copies of one call stay (newest original time first or not), the copy from before goes", allThere && !stray.exists() && od.listFiles().length == 3);
        T.ok("unpackOne: a copy it made is marked as just used", ArchiveRead.usedAt(got.get(0)) > 0 && ArchiveRead.usedAt(stray) == 0);
        // review S2 (R1): the checked stream the Termux hand-off uses
        ArchiveRead.Entry e0 = ArchiveRead.entries(zf4).get(0);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); try (InputStream in = ArchiveRead.openChecked(e0)) { byte[] bb = new byte[1000]; int k; while ((k = in.read(bb)) > 0) bo.write(bb, 0, k); }
        T.eq("openChecked: the whole file", e0.bytes, (long) bo.size());
        boolean threw = false; try (InputStream in = ArchiveRead.openChecked(new ArchiveRead.Entry(zf4, e0.name, e0.bytes, e0.crc ^ 4L, e0.mtimeMs))) { byte[] bb = new byte[1000]; while (in.read(bb) > 0) { } } catch (IOException x) { threw = true; }
        T.ok("openChecked: a CRC that does not match fails at the end", threw);
        File tp = new TermuxBridge.Packed(root, e0);
        T.ok("Termux pending lists a packed file by its zip's size and write time, without unpacking it", tp.length() == e0.bytes && tp.lastModified() == e0.mtimeMs && !tp.exists());
        T.ok("nothing was unpacked into the app folder", !new File(root, h.getName()).exists());
    }

    static void rm(File f) { File[] fs = f.listFiles(); if (fs != null) for (File x : fs) rm(x); f.delete(); }
}
