package com.noop.mgecg;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** 0.155.0, builder H: KEEPDB (a damaged day log is put aside, never lost) and SCREENS. Invented files; the real database was tried outside the repository. */
public final class Build155HTest {
    static File write(File f, String s) throws Exception { Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8)); return f; }
    static String read(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
    static String list(File d) { String[] l = d.list(); Arrays.sort(l); return String.join(",", l); }
    static String src(String n) throws Exception { return read(new File("app/src/main/java/com/noop/mgecg/" + n)); }

    public static void main(String[] a) throws Exception {
        T.suite("Build155HTest");
        File d = Files.createTempDirectory("keepdb").toFile(), db = new File(d, "daylog.db"); java.util.TimeZone was = java.util.TimeZone.getDefault(); java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"));
        long t = 1798243200000L;      // 26 Dec 2026 00:00 UTC
        T.ok("KEEPDB no file: nothing to put aside", KeepDb.putAside(db, t) == null);
        write(db, "first and long"); write(new File(d, "daylog.db-wal"), "w1"); write(new File(d, "daylog.db-shm"), "s1"); String n1 = KeepDb.putAside(db, t);
        T.ok("KEEPDB name and journals go together", "daylog_damaged_20261226_000000.db".equals(n1) && list(d).equals(n1 + "," + n1 + "-shm," + n1 + "-wal") && read(new File(d, n1)).equals("first and long") && read(new File(d, n1 + "-wal")).equals("w1"));
        write(db, "second"); String n2 = KeepDb.putAside(db, t);
        T.ok("KEEPDB the same second gets its own name", "daylog_damaged_20261226_000000_2.db".equals(n2) && read(new File(d, n1)).equals("first and long") && !db.exists());
        write(db, "third"); String n3 = KeepDb.putAside(db, t + 1000);
        T.ok("KEEPDB a third, smaller one that day is not kept", "".equals(n3) && !db.exists() && read(new File(d, n2)).equals("second"));
        write(db, "fourth, larger"); T.ok("KEEPDB a larger one takes the second place", "".equals(KeepDb.putAside(db, t + 2000)) && read(new File(d, n2)).equals("fourth, larger") && read(new File(d, n1)).equals("first and long"));
        for (int i = 0; i < 50; i++) { write(db, "x"); write(new File(d, "daylog.db-wal"), "y"); KeepDb.putAside(db, t + 3000 + i); }
        int dbs = 0; for (String s : d.list()) if (s.endsWith(".db")) dbs++; T.eq("KEEPDB fifty errors in one start leave two files", 2, dbs); T.ok("KEEPDB no journal is left beside a new log", !new File(d, "daylog.db-wal").exists());
        write(db, "next day"); String n5 = KeepDb.putAside(db, t + 86400000L); T.ok("KEEPDB the next day has places of its own, older ones stay", "daylog_damaged_20261227_000000.db".equals(n5) && read(new File(d, n1)).equals("first and long"));
        String s = KeepDb.sentence(t, true); T.ok("KEEPDB sentence", s.equals("The day log was damaged on 26 Dec. It is kept, and the weekly backup can be restored: Storage > Restore."));
        T.ok("KEEPDB no weekly backup: none is promised", !KeepDb.sentence(t, false).contains("weekly")); T.ok("KEEPDB log line", KeepDb.logLine("n.db", 5L << 20).contains("n.db"));
        // every way into a database: none with Android's own handler, which deletes the file
        int opens = 0; StringBuilder bad = new StringBuilder(); for (File f : new File("app/src/main/java/com/noop/mgecg").listFiles()) { if (!f.getName().endsWith(".java")) continue;
            for (String l : read(f).split("\n")) { String x = l.trim(); if (x.startsWith("//") || x.startsWith("*") || x.startsWith("/*")) continue; if (x.contains("DefaultDatabaseErrorHandler") || x.contains("openOrCreateDatabase(") || x.contains("deleteDatabase(")) bad.append(f.getName()).append(": ").append(x).append('\n');
                if (x.contains("SQLiteDatabase.openDatabase(") || x.contains(", null, 4")) { opens++; if (!x.contains("KeepDb") && !f.getName().equals("ActivityBefore151.java")) bad.append(f.getName()).append(": ").append(x).append('\n'); } } }
        T.eq("KEEPDB no open with the deleting handler", "", bad.toString()); T.ok("KEEPDB the opens were found (" + opens + ")", opens >= 4);
        T.ok("KEEPDB older backups wait until he hides the sentence", src("Backup.java").contains("KeepDb.open(c) ? 0 : prune(") && src("SafeKeep.java").contains("KeepDb.open(c) ? 0 : dropOlderWeekly("));
        T.ok("SCREENS stress page without data", src("StressFullActivity.java").contains("if (res == null || timeView == null) return;"));
        java.util.TimeZone.setDefault(was); for (File f : d.listFiles()) f.delete(); d.delete(); System.exit(T.done());
    }
}
