package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (E1) NEW. ExportAll (export everything, all straps + H10) on SYNTHETIC files only: the window (three choices, the 7-day cap, no last export),
//   the stream rule (a straddling bin in, an old bin out), readings by the time in the NAME (a rebuilt report out), the family table (the same in every copy), the strict zip name and
//   LeadPull.servable, the plan of a synthetic folder (each family, whole small files, lead packets, a packed name losing to a folder one), md5 de-dup (equal bytes once with an
//   '=' row, equal size with other bytes both), the bin span on synthetic CRC-valid R18 frames with a repeated strap second, the waits (no ack in 180 s, an acked copy, final
//   states), the index body, a copy's zip read back entry for entry, and source guards (one dispatch line, one deflate level per zip before its first entry, copies only, no strap
//   or table text, the button only in copy A, B / C refuse a request not from A, ExportMark copy H). No health data.

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class ExportAllTest {
    private ExportAllTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long NOW_S = 1800000000L, D = 86400L;

    public static void main(String[] a) throws Exception {
        T.suite("ExportAllTest");
        window();
        rules();
        families();
        names();
        File tmp = Files.createTempDirectory("mg_exall").toFile();
        try { plan(tmp); dedup(tmp); span(tmp); } finally { wipe(tmp); }
        waits();
        source();
        System.exit(T.done());
    }

    static void window() {
        long now = NOW_S * 1000L;
        long[] w = ExportAll.window(0, now, 0L);
        T.eq("window 24 h: t0 = now - 1 day", NOW_S - D, w[0]); T.eq("window 24 h: t1 = now", NOW_S, w[1]); T.eq("window 24 h: Send set 1 day", 1L, w[2]); T.eq("window 24 h: not capped", 0L, w[3]);
        w = ExportAll.window(1, now, 0L);
        T.eq("since last export, none yet: the last 24 h", NOW_S - D, w[0]); T.eq("since last export, none yet: 1 day", 1L, w[2]);
        w = ExportAll.window(1, now, NOW_S - 3 * D + 100);
        T.eq("since last export 3 days ago: from its end", NOW_S - 3 * D + 100, w[0]); T.eq("since last export 3 days ago: Send set 3 days", 3L, w[2]); T.eq("since last export 3 days ago: not capped", 0L, w[3]);
        w = ExportAll.window(1, now, NOW_S - 10 * D);
        T.eq("since last export 10 days ago: capped at 7 days", NOW_S - 7 * D, w[0]); T.eq("since last export 10 days ago: capped flag", 1L, w[3]); T.eq("since last export 10 days ago: 7 days", 7L, w[2]);
        w = ExportAll.window(1, now, NOW_S + 50);
        T.eq("a last export in the future (clock change): the last 24 h", NOW_S - D, w[0]);
        w = ExportAll.window(2, now, NOW_S - D);
        T.eq("last 7 days: t0", NOW_S - 7 * D, w[0]); T.eq("last 7 days: 7 days", 7L, w[2]);
        T.eq("three choices, in the chooser's order", "Last 24 hours|Since last export|Last 7 days", String.join("|", ExportAll.CHOICES));
    }

    static void rules() {
        long t0 = NOW_S - D, t1 = NOW_S;
        T.ok("a bin begun before t0 and written after it is in (straddling)", ExportAll.touches((t0 + 600) * 1000L, t0 - 3600, t0, t1));
        T.ok("an old bin (last written before t0) is out", !ExportAll.touches((t0 - 60) * 1000L, t0 - 7200, t0, t1));
        T.ok("a file named after t1 is out", !ExportAll.touches((t1 - 10) * 1000L, t1 + 100, t0, t1));
        T.ok("a file without a time in its name: by write time", ExportAll.touches((t0 + 1) * 1000L, 0L, t0, t1));
        T.ok("M4: a report rebuilt now with a reading 3 days old is out", !ExportAll.readingInWindow(t1 - 3 * D, t0, t1));
        T.ok("M4: a reading at t0 + 1 s is in", ExportAll.readingInWindow(t0 + 1, t0, t1));
        T.ok("M4: a reading after t1 is out", !ExportAll.readingInWindow(t1 + 1, t0, t1));
        T.ok("M4: a reading without a time in its name is out", !ExportAll.readingInWindow(0L, t0, t1));
        T.ok("a packed report is picked by its name too", ExportAll.wantPacked("ecg_report_" + (t0 + 5) + ".html", t0 + 5, (t0 - 5 * D) * 1000L, t0, t1) && !ExportAll.wantPacked("ecg_report_" + (t0 - 5) + ".html", t0 - 5, t1 * 1000L, t0, t1));
        T.ok("whole small files are never taken from the archive (the folder copy is the live one)", !ExportAll.wantPacked("reading_notes.csv", 0L, t1 * 1000L, t0, t1));
    }

    static final String[][] FAM = {
        { "historical_bin_1799990000.bin", "raw" }, { "labrador_log_1799990000.txt", "logs" }, { "labrador_bin_1799990000.bin", "logs" }, { "labrador_analysis_1799990000.txt", "logs" },
        { "labrador_snapshot_1799990000.txt", "logs" }, { "lead_link_log.txt", "logs" }, { "unknown_frames_20270115.hex", "frames" }, { "realtime_ecg_bin_1799990000.bin", "live" },
        { "live_imu_1799990000.bin", "live" }, { "reading_notes.csv", "notes" }, { "reading_tags.csv", "notes" }, { "bp_captures.csv", "notes" }, { "lead_packet_B_1799990000.bin", "lead" },
        { "h10_ecg_1799990000.csv", "h10" }, { "h10_acc_1799990000.csv", "h10" }, { "h10_rr_1799990000.csv", "h10" }, { "h10_rr_rec_1799990000.csv", "h10" }, { "h10_events_1799990000.csv", "h10" },
        { "h10_log_1799990000.txt", "h10" }, { "h10_validation.csv", "h10" }, { "ecg_report_1799990000.html", "readings" }, { "ecg_strip_1799990000.png", "readings" },
        { "ecg_strip_1799990000_2.png", "readings" }, { "ecg_psd_1799990000.csv", "readings" }, { "console_new_1799990000.txt", "readings" },
        { "MG_2027-01-15_1402_24h.zip", null }, { "ecg_history.json", null }, { "historical_bin_1799990000.csv", null }, { "notes.txt", null }, { "", null }, { null, null },
    };
    static void families() {
        for (String[] r : FAM) T.eq("familyOf(" + r[0] + ") (the same table in every copy, audit M1)", r[1], ExportAll.familyOf(r[0]));
        T.ok("whole small files: notes and the link log", ExportAll.whole("reading_notes.csv") && ExportAll.whole("bp_captures.csv") && ExportAll.whole("lead_link_log.txt") && !ExportAll.whole("labrador_log_1799990000.txt"));
        T.ok("readings go by their name's time, streams by write time", ExportAll.byName("ecg_report_1799990000.html") && !ExportAll.byName("historical_bin_1799990000.bin"));
        ExportAll.Item h = new ExportAll.Item("h10", "h10_ecg_1.csv", 1, 1, null, null), r = new ExportAll.Item("readings", "ecg_report_1.html", 1, 1, null, null), b = new ExportAll.Item("raw", "historical_bin_1.bin", 1, 1, null, null);
        T.eq("copy A: H10 files at H10/", "H10/h10_ecg_1.csv", ExportAll.pathOf("A", h));
        T.eq("copy A: readings at H10/readings/", "H10/readings/ecg_report_1.html", ExportAll.pathOf("A", r));
        T.eq("copy A: its streams under their folder (A/ added by the writer)", "raw/historical_bin_1.bin", ExportAll.pathOf("A", b));
        T.eq("copy B: its H10 folder keeps its name", "h10/h10_ecg_1.csv", ExportAll.pathOf("B", h));
    }

    static void names() {
        T.ok("isZipName: B part", ExportAll.isZipName("MG_exall_B_1800000000123.zip"));
        T.ok("isZipName: C part", ExportAll.isZipName("MG_exall_C_1800000000123.zip"));
        for (String n : new String[] { "MG_exall_A_1800000000123.zip", "MG_exall_D_1.zip", "MG_exall_B_180000000012.zip", "../MG_exall_B_1800000000123.zip", "MG_exall_B_1800000000123.zip.x", "x.zip", "", null })
            T.ok("isZipName refuses " + n, !ExportAll.isZipName(n));
        T.eq("zipName", "MG_exall_B_1800000000123.zip", ExportAll.zipName("B", 1800000000123L));
        T.ok("LeadPull.servable: a Full pull name, as before", LeadPull.servable("MG_full_pull_1799990000.zip"));
        T.ok("LeadPull.servable: an export-everything part (audit M3)", LeadPull.servable("MG_exall_C_1800000000123.zip"));
        for (String n : new String[] { "../x", "MG_exall_D_1.zip", "x.zip", "MG_everything_20270115_1400_24h.zip", null }) T.ok("LeadPull.servable refuses " + n, !LeadPull.servable(n));
        for (String n : new String[] { "../a", "a/../b", "a\\b", "/abs", "c:x", "", null }) T.ok("safeEntry refuses " + n, ExportAll.safeEntry(n) == null);
        T.eq("safeEntry keeps a plain folder path", "raw/historical_bin_1.bin", ExportAll.safeEntry("raw/historical_bin_1.bin"));
    }

    static File put(File dir, String name, byte[] b, long mtimeS) throws Exception {
        File f = new File(dir, name); try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); } f.setLastModified(mtimeS * 1000L); return f;
    }
    static byte[] bytes(int n, int seed) { byte[] b = new byte[n]; for (int i = 0; i < n; i++) b[i] = (byte) (i * 31 + seed); return b; }

    static void plan(File tmp) throws Exception {
        File dir = new File(tmp, "ext"), fd = new File(tmp, "files"), lead = new File(fd, "lead_packets"); dir.mkdirs(); lead.mkdirs();
        long t0 = NOW_S - D, t1 = NOW_S;
        put(dir, "historical_bin_" + (t0 - 3600) + ".bin", bytes(100, 1), t0 + 600);      // straddling: in
        put(dir, "historical_bin_" + (t0 - 9000) + ".bin", bytes(100, 2), t0 - 60);       // old: out
        put(dir, "labrador_log_" + (t0 + 10) + ".txt", bytes(50, 3), t0 + 20);
        put(dir, "unknown_frames_20270115.hex", bytes(40, 4), t0 + 30);
        put(dir, "live_imu_" + (t0 + 40) + ".bin", bytes(30, 5), t0 + 40);
        put(dir, "reading_notes.csv", bytes(20, 6), t0 - 30 * D);                           // whole, whatever its write time
        put(dir, "h10_ecg_" + (t0 + 50) + ".csv", bytes(60, 7), t0 + 60);
        put(dir, "ecg_report_" + (t1 - 3 * D) + ".html", bytes(70, 8), t1 - 100);           // rebuilt now, reading 3 days old: out
        put(dir, "ecg_report_" + (t0 + 70) + ".html", bytes(70, 9), t0 + 80);               // reading in the window: in
        put(dir, "ecg_history.json", bytes(10, 10), t1 - 10);                                // not a folder family: out
        put(fd, "lead_link_log.txt", bytes(15, 11), t0 - 2 * D);                             // whole
        put(lead, "lead_packet_B_" + (t0 + 90) + ".bin", bytes(25, 12), t0 + 90);
        put(lead, "lead_packet_C_" + (t0 - 90) + ".bin", bytes(25, 13), t0 - 90);           // before the window: out
        List<ArchiveRead.Entry> packed = new ArrayList<ArchiveRead.Entry>();
        packed.add(new ArchiveRead.Entry(new File(tmp, "MG_archive_x.zip"), "labrador_log_" + (t0 + 10) + ".txt", 50, 0, (t0 + 20) * 1000L));      // same name as a folder file: the folder wins
        packed.add(new ArchiveRead.Entry(new File(tmp, "MG_archive_x.zip"), "historical_bin_" + (t0 - 7000) + ".bin", 80, 0, (t0 + 5) * 1000L));    // packed, in
        List<ExportAll.Item> p = ExportAll.plan(dir, lead, fd, packed, t0, t1);
        Map<String, ExportAll.Item> m = new HashMap<String, ExportAll.Item>(); for (ExportAll.Item it : p) m.put(it.folder + "/" + it.name, it);
        T.ok("plan: the straddling bin is in", m.containsKey("raw/historical_bin_" + (t0 - 3600) + ".bin"));
        T.ok("plan: the old bin is out", !m.containsKey("raw/historical_bin_" + (t0 - 9000) + ".bin"));
        T.ok("plan: logs, frames, live, H10 in", m.containsKey("logs/labrador_log_" + (t0 + 10) + ".txt") && m.containsKey("frames/unknown_frames_20270115.hex") && m.containsKey("live/live_imu_" + (t0 + 40) + ".bin") && m.containsKey("h10/h10_ecg_" + (t0 + 50) + ".csv"));
        T.ok("plan: reading_notes.csv whole although written 30 days ago (audit M2)", m.containsKey("notes/reading_notes.csv"));
        T.ok("plan: the link log from the app's inner folder, whole", m.containsKey("logs/lead_link_log.txt") && m.get("logs/lead_link_log.txt").file.getParentFile().getName().equals("files"));
        T.ok("plan: lead packets of the window only", m.containsKey("lead/lead_packet_B_" + (t0 + 90) + ".bin") && !m.containsKey("lead/lead_packet_C_" + (t0 - 90) + ".bin"));
        T.ok("plan: the rebuilt report of an old reading is out (M4), the window's reading in", !m.containsKey("readings/ecg_report_" + (t1 - 3 * D) + ".html") && m.containsKey("readings/ecg_report_" + (t0 + 70) + ".html"));
        T.ok("plan: a file of no family is out", !m.containsKey("null/ecg_history.json"));
        T.ok("plan: a name in the folder wins over its packed copy", m.get("logs/labrador_log_" + (t0 + 10) + ".txt").packed == null);
        T.ok("plan: a packed bin of the window is in, read from its archive", m.containsKey("raw/historical_bin_" + (t0 - 7000) + ".bin") && m.get("raw/historical_bin_" + (t0 - 7000) + ".bin").source().startsWith("archive MG_archive_x.zip"));
        T.eq("plan: 10 files", 10, p.size());
        T.eq("plan: a file's length is fixed when the plan is made", 100L, m.get("raw/historical_bin_" + (t0 - 3600) + ".bin").bytes);
        T.eq("planBytes: the sum of the planned lengths (the free-space estimate's base)", 100L + 50 + 40 + 30 + 20 + 60 + 70 + 15 + 25 + 80, ExportAll.planBytes(p));
    }

    static void dedup(File tmp) throws Exception {
        File dir = new File(tmp, "dd"); dir.mkdirs();
        long t0 = NOW_S - D, t1 = NOW_S;
        put(dir, "historical_bin_" + (t0 + 1) + ".bin", bytes(64, 21), t0 + 10);
        put(dir, "historical_bin_" + (t0 + 2) + ".bin", bytes(64, 21), t0 + 20);      // the same bytes: once
        put(dir, "historical_bin_" + (t0 + 3) + ".bin", bytes(64, 22), t0 + 30);      // the same size, other bytes: written
        File grow = put(dir, "labrador_log_" + (t0 + 4) + ".txt", bytes(40, 23), t0 + 40);
        List<ExportAll.Item> p = ExportAll.plan(dir, null, null, null, t0, t1);
        try (FileOutputStream o = new FileOutputStream(grow, true)) { o.write(bytes(30, 24)); }      // the log grows after the plan
        ByteArrayOutputStream bo = new ByteArrayOutputStream(); ExportAll.Index ix = new ExportAll.Index();
        try (ZipOutputStream z = new ZipOutputStream(bo)) { z.setLevel(java.util.zip.Deflater.BEST_SPEED); ExportAll.writePlan(z, "B", "", p, ix); }
        Map<String, byte[]> got = unzip(bo.toByteArray());
        T.eq("de-dup: 3 entries written (two equal files once)", 3, got.size());
        T.ok("de-dup: the first of the equal pair is written, the second has an '=' row", got.containsKey("raw/historical_bin_" + (t0 + 1) + ".bin") && !got.containsKey("raw/historical_bin_" + (t0 + 2) + ".bin")
                && ix.dups.size() == 1 && ix.dups.get(0).equals("raw/historical_bin_" + (t0 + 2) + ".bin = raw/historical_bin_" + (t0 + 1) + ".bin"));
        T.ok("de-dup: equal size with other bytes is written", got.containsKey("raw/historical_bin_" + (t0 + 3) + ".bin"));
        T.eq("a growing file is copied up to its planned length", 40, got.get("logs/labrador_log_" + (t0 + 4) + ".txt").length);
        boolean row = false; for (String r : ix.rows) if (r.startsWith("raw/historical_bin_" + (t0 + 3) + ".bin,64," + md5(bytes(64, 22)) + ",folder,frames 0")) row = true;
        T.ok("index rows: path, bytes, md5 of the written bytes, source, span", row);
        T.eq("index: 3 files", 3, ix.files);
        String body = ExportAll.body(ix);
        T.ok("index body: files, duplicates, left out, totals", body.startsWith("FILES (path,bytes,md5,source,span)\n") && body.contains("\nDUPLICATES") && body.contains("\nLEFT OUT\n") && body.contains("3 files, " + (64 + 64 + 40) + " bytes before zipping"));
        // a packed entry that fails its size / CRC check is LEFT OUT and the zip goes on
        File az = new File(tmp, "MG_archive_t.zip"); try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(az))) { z.putNextEntry(new ZipEntry("historical_bin_" + (t0 + 9) + ".bin")); z.write(bytes(33, 25)); z.closeEntry(); }
        CRC32 c = new CRC32(); c.update(bytes(33, 25));
        List<ExportAll.Item> q = new ArrayList<ExportAll.Item>();
        q.add(new ExportAll.Item("raw", "historical_bin_" + (t0 + 9) + ".bin", 33, (t0 + 9) * 1000L, null, new ArchiveRead.Entry(az, "historical_bin_" + (t0 + 9) + ".bin", 33, c.getValue(), (t0 + 9) * 1000L)));
        q.add(new ExportAll.Item("raw", "historical_bin_" + (t0 + 8) + ".bin", 34, (t0 + 8) * 1000L, null, new ArchiveRead.Entry(az, "historical_bin_" + (t0 + 9) + ".bin", 34, c.getValue(), (t0 + 8) * 1000L)));
        ByteArrayOutputStream b2 = new ByteArrayOutputStream(); ExportAll.Index i2 = new ExportAll.Index();
        try (ZipOutputStream z = new ZipOutputStream(b2)) { ExportAll.writePlan(z, "A", "A/", q, i2); }
        T.ok("a packed entry: written with its checked bytes", unzip(b2.toByteArray()).containsKey("A/raw/historical_bin_" + (t0 + 9) + ".bin") && i2.rows.get(0).contains(",archive MG_archive_t.zip,"));
        T.ok("a packed entry failing its check: LEFT OUT, and the zip still reads", i2.leftOut.size() == 1 && i2.leftOut.get(0).startsWith("A/raw/historical_bin_" + (t0 + 8) + ".bin: LEFT OUT archive check failed"));
        T.ok("FIX-A (REVIEW F2 / RISK-2): the entry that failed its check is NOT in the zip (checked before the entry is opened)", !unzip(b2.toByteArray()).containsKey("A/raw/historical_bin_" + (t0 + 8) + ".bin") && i2.rows.size() == 1);
        List<ExportAll.Item> gone = new ArrayList<ExportAll.Item>(); File vanished = new File(tmp, "historical_bin_" + (t0 + 7) + ".bin");
        gone.add(new ExportAll.Item("raw", vanished.getName(), 40, (t0 + 7) * 1000L, vanished, null));
        ByteArrayOutputStream b4 = new ByteArrayOutputStream(); ExportAll.Index i4 = new ExportAll.Index();
        try (ZipOutputStream z = new ZipOutputStream(b4)) { ExportAll.writePlan(z, "A", "A/", gone, i4); }
        T.ok("FIX-A (REVIEW RISK-2): a planned file deleted before the write: no (empty) entry, a LEFT OUT row", !unzip(b4.toByteArray()).containsKey("A/raw/" + vanished.getName()) && i4.leftOut.size() == 1 && i4.leftOut.get(0).contains("LEFT OUT") && i4.rows.isEmpty());
        // a copy's zip read back the way copy A copies it: every entry under its letter
        ByteArrayOutputStream b3 = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b3)) { for (String n : new String[] { "send/MG_x.zip", "raw/historical_bin_1.bin", "../evil", "00_INDEX_B.txt" }) { z.putNextEntry(new ZipEntry(n)); z.write(n.getBytes("UTF-8")); z.closeEntry(); } }
        int kept = 0, refused = 0;
        try (ZipInputStream zi = new ZipInputStream(new ByteArrayInputStream(b3.toByteArray()))) { ZipEntry e; while ((e = zi.getNextEntry()) != null) { if (ExportAll.safeEntry(e.getName()) == null) refused++; else kept++; } }
        T.ok("a copy's zip: plain entries kept under its letter, a '..' entry refused", kept == 3 && refused == 1);
    }

    static String md5(byte[] b) throws Exception { java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5"); md.update(b); return ExportAll.hex(md.digest()); }
    static Map<String, byte[]> unzip(byte[] z) throws Exception {
        Map<String, byte[]> m = new HashMap<String, byte[]>();
        try (ZipInputStream zi = new ZipInputStream(new ByteArrayInputStream(z))) { ZipEntry e; while ((e = zi.getNextEntry()) != null) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; int k; while ((k = zi.read(b)) > 0) o.write(b, 0, k); m.put(e.getName(), o.toByteArray()); } }
        return m;
    }

    /** A synthetic CRC-valid R18 frame (124 bytes: AA 01, length 116, type 47 / 18 at bytes 8 / 9, strap seconds at byte 15, CRC32 of bytes 8 .. 119 at 120). */
    static byte[] r18(long ts, int idx) {
        byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[2] = 116; f[3] = 0; f[8] = 47; f[9] = 18;
        for (int k = 0; k < 4; k++) { f[11 + k] = (byte) (idx >> (8 * k)); f[15 + k] = (byte) (ts >> (8 * k)); }
        CRC32 c = new CRC32(); c.update(f, 8, 112); long v = c.getValue(); for (int k = 0; k < 4; k++) f[120 + k] = (byte) (v >> (8 * k));
        return f;
    }
    static void span(File tmp) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(r18(1799990000L, 1)); o.write(new byte[] { 1, 2, 3 }); o.write(r18(1799990001L, 2)); o.write(r18(1799990001L, 2)); o.write(r18(1799990005L, 3));      // one re-sent record, junk between
        byte[] bad = r18(1799990009L, 4); bad[50] ^= 1; o.write(bad);                                                                                                // a CRC failure: not counted
        File f = new File(tmp, "historical_bin_1799990000.bin"); try (FileOutputStream w = new FileOutputStream(f)) { w.write(o.toByteArray()); }
        T.eq("bin span: strap seconds first..last, a repeated second counted once, CRC-valid frames", "strap_ts 1799990000..1799990005 r18 3 unique seconds; frames 4", ExportAll.binSpan(f));
        ExportAll.Index ix = new ExportAll.Index(); ix.strap(ExportAll.binSpan(f));
        T.eq("the newest strap record from the bin spans (audit S6)", 1799990005L, ix.newest);
        File lg = new File(tmp, "labrador_log_1.txt"); try (FileOutputStream w = new FileOutputStream(lg)) { w.write("2027-01-15 10:00:00.000\t1799990000123\tLOG_FILE_OPENED\nx\n2027-01-15 10:00:09.000\t1799990009123\tEVENT 3\n".getBytes("UTF-8")); }
        T.eq("phone span of a link log (the 13-digit column)", "phone_ms 1799990000123..1799990009123", ExportAll.phoneSpan(lg));
        File hc = new File(tmp, "h10_rr_1.csv"); try (FileOutputStream w = new FileOutputStream(hc)) { w.write("phone_ms,bpm,rr_ms\n1799990000500,60,1000\n1799990001500,61,990\n".getBytes("UTF-8")); }
        T.eq("phone span of an H10 csv (column 0, header skipped)", "phone_ms 1799990000500..1799990001500", ExportAll.phoneSpan(hc));
        T.eq("spanOf: a packed bin says packed", "packed", ExportAll.spanOf(new ExportAll.Item("raw", "historical_bin_1.bin", 1, 1, null, new ArchiveRead.Entry(f, "x", 1, 0, 0))));
        T.eq("spanOf: a report has none", "", ExportAll.spanOf(new ExportAll.Item("readings", "ecg_report_1.html", 1, 1, f, null)));
    }

    static void waits() {
        long req = 1800000000000L;
        T.eq("no ack in 180 s: no answer", "no answer in 180 s", ExportAll.afterWait(ExportAll.SENT, 0L, req));
        T.eq("acked at +4 s, not ready: no answer with when it acked", "no answer (accepted at +4 s, not ready in 15 min)", ExportAll.afterWait(ExportAll.ACCEPTED, req + 4000L, req));
        T.eq("busy stays busy", "busy", ExportAll.afterWait(ExportAll.BUSY, 0L, req));
        T.eq("not installed stays", "not installed", ExportAll.afterWait(ExportAll.NOT_INSTALLED, 0L, req));
        T.eq("ready stays", "ready", ExportAll.afterWait(ExportAll.READY, req + 1000L, req));
        T.ok("wait for an ack up to 180 s only", ExportAll.stillWaiting(ExportAll.SENT, 179999L) && !ExportAll.stillWaiting(ExportAll.SENT, 180000L));
        T.ok("an acked copy gets longer (15 min) (audit_stable S2: only a missing ack is 'no answer' at 180 s)", ExportAll.stillWaiting(ExportAll.ACCEPTED, 600000L) && !ExportAll.stillWaiting(ExportAll.ACCEPTED, 900000L));
        T.ok("final states end the wait at once", !ExportAll.stillWaiting(ExportAll.READY, 1L) && !ExportAll.stillWaiting(ExportAll.FAILED, 1L) && !ExportAll.stillWaiting(ExportAll.REFUSED, 1L) && !ExportAll.stillWaiting(ExportAll.BUSY, 1L) && !ExportAll.stillWaiting(ExportAll.NOT_INSTALLED, 1L));
        T.eq("clean(): a why kept short and plain", 80, ExportAll.clean(new String(new char[200]).replace('\0', 'x')).length());
        T.eq("bare(): the name without .zip (the notification adds it)", "MG_everything_20270115_1400_24h", ExportAll.bare("MG_everything_20270115_1400_24h.zip"));
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
    static String code(String src) { StringBuilder b = new StringBuilder(); for (String l : src.split("\n")) { String t = l.trim(); if (t.startsWith("//") || t.startsWith("*") || t.startsWith("/**")) continue; b.append(l).append('\n'); } return b.toString(); }

    static void source() throws Exception {
        String ea = T.text(SRC + "ExportAll.java"), ec = code(ea);
        String rx = T.text(SRC + "LeadLinkReceiver.java");
        T.ok("LeadLinkReceiver: one added dispatch line in its own try / catch (audit M5)", count(rx, "ExportAll.receive(c, in)") == 1 && rx.contains("try { ExportAll.receive(c, in); } catch (Throwable t) {"));
        T.ok("ExportAll.receive takes only its two actions", ec.contains("if (ACTION_REQ.equals(a)) onRequest(c, in);") && ec.contains("else if (ACTION_REPLY.equals(a)) onReply(c, in);"));
        T.eq("M6: two setLevel calls, one per zip stream", 2, count(ec, "setLevel("));
        int from = 0, ok = 0;
        while ((from = ec.indexOf("new ZipOutputStream(os)", from)) >= 0) { int lv = ec.indexOf("z.setLevel(Deflater.BEST_SPEED);", from), first = ec.indexOf("sendSet(", from); if (lv > from && lv < first) ok++; from += 10; }
        T.eq("M6: each zip's level is set once, before its first entry", 2, ok);
        T.eq("copies only: one delete (its own failed zip, NoDeleteGuardTest)", 1, count(ec, ".delete("));
        T.ok("copies only: no rename, no file writer, no move", !ec.contains("renameTo(") && !ec.contains("FileOutputStream") && !ec.contains("FileWriter"));
        for (String bad : new String[] { "Protocol.", "sendZeroArg", "writeCharacteristic", "CREATE TABLE", "ALTER TABLE", "INTERNET", "execSQL", "getWritableDatabase", "BluetoothGatt" }) T.ok("ExportAll: no '" + bad + "'", !ea.contains(bad));
        T.ok("B / C refuse a request not from A, from copy H, a bad protocol, a repeat", ec.contains("BuildConfig.COPY_H ? \"copy H\"") && ec.contains("!\"A\".equals(in.getStringExtra(\"from\")) ? \"not from A\"") && ec.contains("in.getIntExtra(\"proto\", 0) != PROTO ? \"protocol\"") && ec.contains("!SEEN.add(req) ? \"repeat\""));
        T.ok("B / C ack before the work (audit_stable S2)", ec.indexOf("reply(c, req, ACCEPTED,") > 0 && ec.indexOf("reply(c, req, ACCEPTED,") < ec.indexOf("new Intent(c, ExportService.class)"));
        T.ok("B / C start ExportService only from the request (audit_stable M2)", count(ec, "new Intent(c, ExportService.class)") == 1);
        T.ok("the 180-s clock runs on elapsedRealtime", ec.contains("long reqEl = android.os.SystemClock.elapsedRealtime();") && ec.contains("long el = android.os.SystemClock.elapsedRealtime() - reqEl;"));
        T.ok("free space checked before the zip (audit_stable M3)", ec.indexOf("SafeKeep.free(c)") > 0 && ec.indexOf("SafeKeep.free(c)") < ec.indexOf("pending(c, EcgExport.FOLDER, name)"));
        T.ok("a killed run's pending zip is dropped at the next start", ec.contains("String left = sp.getString(\"pending_uri\", \"\"); if (!left.isEmpty()) { dropPending(c, Uri.parse(left));"));
        T.ok("the master index is the last entry", ec.lastIndexOf("new ZipEntry(\"00_INDEX.txt\")") > ec.lastIndexOf("transfer(c, z, l, r, ix)"));
        T.ok("requests go out before copy A's own part", ec.indexOf("c.sendBroadcast(it, LeadLink.PERM); LeadLink.log(c, \"EXPORT_ALL_SENT") < ec.indexOf("writePlan(z, \"A\", \"A/\", p, ix);"));
        // FINAL F4 (REVIEW-FREEZE-2) renewed on purpose (diff read): a reply also needs the letter B or C (was "if (req != REQ || l == null) { LeadLink.log(c, \"EXPORT_ALL_LATE")
        T.ok("replies of another request, or from a letter other than B / C, are ignored and logged", ec.contains("if (req != REQ || !replyLetter(l)) { LeadLink.log(c, \"EXPORT_ALL_LATE"));
        String lp = T.text(SRC + "LeadPull.java");
        T.ok("LeadPull: register() and openFile() go through servable() (audit M3)", lp.contains("if (!servable(name) || media == null) return;") && lp.contains("!TriGo.isCopy(caller) ? \"caller\" : !servable(name) ? \"name\""));
        T.ok("LeadPull: LeadCue.pullName itself unchanged", T.text(SRC + "LeadCue.java").contains("static boolean pullName(String n) { return n != null && n.matches(\"MG_full_pull_[0-9]{1,12}\\\\.zip\"); }"));
        String ha = T.text(SRC + "HealthActivity.java");
        int bt = ha.indexOf("pillButton(\"Export everything (all straps + H10)\"");
        T.ok("the button only in copy A (not B, C or H)", bt > 0 && ha.lastIndexOf("if (!CopyB.B && !CopyB.H) {", bt) > bt - 200);
        String es = T.text(SRC + "ExportService.java");
        // FINAL RISK-1 (REVIEW-CODE-2) renewed on purpose (diff read): the E1 start counts its job with its start id and stops only through end147's stopSelfResult(newest start id) (was "its own stopSelf(startId)")
        T.ok("ExportService: the two E1 modes ahead of the usual export; its job counted with its start id, the stop by the newest start id", es.contains("if (in != null && (in.hasExtra(ExportAll.X_CHOICE) || in.hasExtra(ExportAll.X_REQ))) return exportAll147(c, in, startId);") && es.contains("begin147(true, startId);") && es.contains("stopSelfResult(lastStartId147);"));
        T.ok("ExportService: a timed wake lock, released at the end", es.contains("wl.acquire(WAKE_MS147);") && es.contains("if (wl != null && wl.isHeld()) wl.release();"));
        T.eq("ExportMark: copy H says H (audit S4); A / B / C as before", CopyB.H ? "H" : CopyB.C ? "C" : CopyB.B ? "B" : "A", ExportMark.copyLetter());
        T.ok("manifest: no INTERNET, no 0.147.0 line", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET") && !T.text("app/src/main/AndroidManifest.xml").contains("0.147.0"));
    }

    static void wipe(File f) { File[] fs = f.listFiles(); if (fs != null) for (File x : fs) wipe(x); f.delete(); }
}
