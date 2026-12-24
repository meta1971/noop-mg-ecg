package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) the actions he taught (body_actions.json) go out with the export too.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) the files of the movement tests (body_tests_YYYYMMDD.jsonl, written by MoveStore in this app's private files) for the existing export. Read only.

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class BodyTests {
    private BodyTests() { }

    static boolean named(String n) { return n != null && n.matches("body_tests_\\d{8}\\.jsonl"); }
    /** The files of the days on or after sinceSec (0 = all), oldest first. */
    static List<File> files(File dir, long sinceSec) {
        List<File> out = new ArrayList<>(); File[] l = dir == null ? null : dir.listFiles(); if (l == null) return out;
        String from = sinceSec <= 0 ? "" : "body_tests_" + new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date(sinceSec * 1000L)) + ".jsonl";
        for (File f : l) if (f.isFile() && named(f.getName()) && f.getName().compareTo(from) >= 0) out.add(f);
        Collections.sort(out); return out;
    }
    /** Each file as one part of the export (a test holds its angles 25 a second, so it is streamed). Never throws. */
    static void export(Context c, ExportSink sink, long sinceSec) {
        try { for (File f : files(c.getFilesDir(), sinceSec)) { try { put(sink, f); } catch (Throwable t) { sink.abort(); } } } catch (Throwable ignored) { }
        try { File a = new File(c.getFilesDir(), TeachDesk.FILE); if (a.isFile() && a.length() > 0) try { put(sink, a); } catch (Throwable t) { sink.abort(); } } catch (Throwable ignored) { }      // what he taught, whole: it has no days
    }
    static void put(ExportSink sink, File f) throws Exception {
        Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8);
        try { ExportSink.Part p = sink.part("mg_" + f.getName()); try { char[] b = new char[16384]; int n; while ((n = r.read(b)) > 0) p.write(b, 0, n); } finally { p.close(); } } finally { r.close(); }
    }
}
