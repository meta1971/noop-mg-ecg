package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (MOVETEST) NEW. Finished movement tests, one line each, in the app's private files: body_tests_YYYYMMDD.jsonl; every tuning ever used: body_tunes.jsonl. Only ever added to. Nothing leaves the phone except through the export list.

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** dir = context.getFilesDir(). Call it off the screen's thread: a test's line is some 150 KB. */
final class MoveStore {
    private MoveStore() {}
    static final String TUNES = "body_tunes.jsonl";

    static File file(File dir, long ms) { return new File(dir, "body_tests_" + new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(ms)) + ".jsonl"); }

    static synchronized void add(File dir, MoveScore.Result r, MoveScore.Rec rec) throws IOException { append(file(dir, r.startMs), MoveScore.json(r, rec)); }

    /** One whole line at the end. After a line that was cut off (the phone went off) it starts on a new one. */
    private static void append(File f, String line) throws IOException {
        boolean cut = false; long n = f.length(); if (n > 0) try (RandomAccessFile r = new RandomAccessFile(f, "r")) { r.seek(n - 1); cut = r.read() != '\n'; }
        try (FileOutputStream o = new FileOutputStream(f, true)) { o.write(((cut ? "\n" : "") + line + "\n").getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); }
    }
    static File[] files(File dir) { File[] f = dir.listFiles((d, n) -> n.startsWith("body_tests_") && n.endsWith(".jsonl")); if (f == null) return new File[0]; Arrays.sort(f); return f; }

    /** Every stored result, oldest first, without the recordings. test = null: all tests. Lines that are not whole are passed over. */
    static synchronized List<MoveScore.Result> all(File dir, String test) throws IOException {
        List<MoveScore.Result> l = new ArrayList<>(); for (File f : files(dir)) for (String s : lines(f)) { MoveScore.Result r = MoveScore.parse(s); if (r != null && (test == null || test.equals(r.test))) l.add(r); }
        l.sort((a, b) -> Long.compare(a.startMs, b.startMs)); return l;
    }
    private static List<String> lines(File f) throws IOException { List<String> l = new ArrayList<>(); if (!f.exists()) return l; try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8), 65536)) { String s; while ((s = r.readLine()) != null) { int raw = s.indexOf(",\"raw\":{"); l.add(raw > 0 && s.endsWith("}}") ? s.substring(0, raw) + "}" : s); } } return l; }

    static synchronized List<MoveTuner.Version> tunes(File dir) throws IOException { List<MoveTuner.Version> l = new ArrayList<>(); for (String s : lines(new File(dir, TUNES))) { MoveTuner.Version v = MoveTuner.Version.parse(s); if (v != null) l.add(v); } return l; }
    /** Notes the tuning that is in use from now on. The first call must be the start values. */
    static synchronized MoveTuner.Version tune(File dir, long ms, String tune, String why) throws IOException { MoveTuner.Version v = MoveTuner.next(tunes(dir), ms, tune, why); append(new File(dir, TUNES), v.json()); return v; }
}
