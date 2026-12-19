package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (B9EXPORT) NEW. The research test files of 0.146.0 go into the export and the Full pull. SummaryExport calls export() once, just before
//   mg_export_info.csv: from the app's files folders (the external app folder first, then the private one; one file per name) it adds, when present and written in the export's
//   raw period: mg_spo2_catch.csv (spo2_catch*.csv), mg_spo2_calc.csv (spo2_calc*.csv), mg_probe62.csv (probe62*.csv, the dated files joined, header once), mg_decode_check.csv
//   (decode_check*.csv), every test_*.csv / .txt and *_score.txt file and every battery_*.csv under its own name, and mg_tests.csv = one row per file carried
//   (file, kind, bytes, modified_ms, export_file). ReadingPull.build adds the battery_*.csv files of a reading (pullMembers). READ ONLY: nothing here writes, renames or removes
//   a file in the app folders; a file over 20 MB, or past 60 MB in all, is left out (named in mg_tests.csv). No strap command.

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

final class TestFiles {
    private TestFiles() {}

    /** Size limits: one file, and all the files of one export (or one Full pull) together. */
    static final long MAX_FILE_B = 20L << 20, MAX_TOTAL_B = 60L << 20;
    /** Joined files: {export name, source prefix, kind}. A source is prefix.csv, prefix_<anything>.csv or the export name itself; joined in name order, the header once. */
    static final String[][] MERGED = {
        { "mg_spo2_catch.csv", "spo2_catch", "spo2_catch" },
        { "mg_spo2_calc.csv", "spo2_calc", "spo2_calc" },
        { "mg_probe62.csv", "probe62", "probe62" },
        { "mg_decode_check.csv", "decode_check", "decode_check" },
    };
    static final String INDEX = "mg_tests.csv";
    static final String INDEX_HEADER = "file,kind,bytes,modified_ms,export_file";
    static final String LEFT_OUT = "left out (size)";
    static final String PULL_README = "battery_*.csv (from app 0.146.0): the ECG test battery's files written around this reading (the played signal's truth, the strap's frames and scores, the hypothesis bank), as the app saved them.\n";

    /** Pure: the MERGED row a file name belongs to, or -1. */
    static int mergedOf(String n) {
        if (n == null) return -1;
        for (int i = 0; i < MERGED.length; i++) {
            String pre = MERGED[i][1];
            if (n.equals(pre + ".csv") || n.equals(MERGED[i][0]) || (n.startsWith(pre + "_") && n.endsWith(".csv"))) return i;
        }
        return -1;
    }
    /** Pure: a guided-test file (test_<id>_<start>.csv, its _score.txt, any test_*.txt or *_score.txt). Not 'tests.csv': its export name would be mg_tests.csv's (the index). */
    static boolean isTest(String n) { return n != null && ((n.startsWith("test_") && (n.endsWith(".csv") || n.endsWith(".txt"))) || n.endsWith("_score.txt")); }
    /** Pure: an ECG test battery file (battery_truth_ / _frames_ / _score_<s>.csv, battery_bank.csv, ...). */
    static boolean isBattery(String n) { return n != null && n.startsWith("battery_") && n.endsWith(".csv"); }

    /** One export file: its name, kind and source files (in order); left = sources left out by size. */
    static final class Item {
        final String target, kind; final List<File> src = new ArrayList<File>();
        Item(String target, String kind) { this.target = target; this.kind = kind; }
    }
    static final class Plan { final List<Item> items = new ArrayList<Item>(); final List<String[]> index = new ArrayList<String[]>(); int carried, leftOut; long bytes; }

    /** The files of the folders (the first folder wins a name), oldest name first; only regular files written at or after sinceMs (0 = all). */
    static List<File> listed(File[] dirs, long sinceMs) {
        LinkedHashMap<String, File> by = new LinkedHashMap<String, File>();
        if (dirs != null) for (File d : dirs) {
            File[] fs = d == null ? null : d.listFiles(); if (fs == null) continue;
            for (File f : fs) { String n = f.getName(); if (by.containsKey(n) || !f.isFile()) continue; if (sinceMs > 0L && f.lastModified() < sinceMs) continue; by.put(n, f); }
        }
        List<File> o = new ArrayList<File>(by.values());
        java.util.Collections.sort(o, new Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });
        return o;
    }

    /** Which files go where (pure: java.io only). maxFile / maxTotal = the size limits (bytes). */
    static Plan plan(File[] dirs, long sinceMs, long maxFile, long maxTotal) {
        Plan p = new Plan(); List<File> fs = listed(dirs, sinceMs);
        Item[] merged = new Item[MERGED.length]; List<Item> single = new ArrayList<Item>();
        for (File f : fs) {
            String n = f.getName(); int m = mergedOf(n); String kind = m >= 0 ? MERGED[m][2] : isTest(n) ? "test" : isBattery(n) ? "battery" : null;
            if (kind == null || n.equals(INDEX)) continue;
            long len = f.length();
            if (len > maxFile || p.bytes + len > maxTotal) { p.leftOut++; p.index.add(new String[] { n, kind, String.valueOf(len), String.valueOf(f.lastModified()), LEFT_OUT }); continue; }
            p.bytes += len; p.carried++;
            Item it;
            if (m >= 0) { if (merged[m] == null) merged[m] = new Item(MERGED[m][0], kind); it = merged[m]; }
            else { it = new Item(n, kind); single.add(it); }
            it.src.add(f);
            p.index.add(new String[] { n, kind, String.valueOf(len), String.valueOf(f.lastModified()), it.target });
        }
        for (Item it : merged) if (it != null) p.items.add(it);
        p.items.addAll(single);
        return p;
    }

    /** mg_tests.csv: the header and one row per research file found (carried or left out). */
    static String indexCsv(Plan p) {
        StringBuilder b = new StringBuilder(INDEX_HEADER).append('\n');
        for (String[] r : p.index) { for (int i = 0; i < r.length; i++) { if (i > 0) b.append(','); b.append(csv(r[i])); } b.append('\n'); }
        return b.toString();
    }
    private static String csv(String s) { return s.indexOf(',') >= 0 || s.indexOf('"') >= 0 ? "\"" + s.replace("\"", "\"\"") + "\"" : s; }

    /** The export's part (SummaryExport): the folders of this copy, files written since rs (unix s; 0 = all). Returns how many files were carried. */
    static int export(Context app, long rs, ExportSink sink, StringBuilder info) throws Exception {
        File[] dirs = { app.getExternalFilesDir(null), app.getFilesDir() };
        return exportFrom(dirs, rs > 0L ? rs * 1000L : 0L, sink, info, MAX_FILE_B, MAX_TOTAL_B);
    }

    /** As export, from the given folders (pure: java.io and ExportSink). Nothing is written when no research file is found. */
    static int exportFrom(File[] dirs, long sinceMs, ExportSink sink, StringBuilder info, long maxFile, long maxTotal) throws Exception {
        Plan p = plan(dirs, sinceMs, maxFile, maxTotal);
        if (p.index.isEmpty()) return 0;
        for (Item it : p.items) {
            ExportSink.Part part = sink.part(it.target);
            try {
                if (it.src.size() == 1 && mergedOf(it.target) < 0) copy(it.src.get(0), part);
                else join(it.src, part);
            } finally { part.close(); }
        }
        sink.put(INDEX, indexCsv(p));
        info.append("research_files,").append(p.carried).append('\n');
        if (p.leftOut > 0) info.append("research_files_left_out,").append(p.leftOut).append('\n');
        return p.carried;
    }

    /** One file as it is. */
    static void copy(File f, java.io.Writer w) throws Exception {
        Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8);
        try { char[] b = new char[1 << 14]; int k; while ((k = r.read(b)) > 0) w.write(b, 0, k); } finally { r.close(); }
    }

    /** CSV files joined: the first file's header once; a later file whose first line is that header goes on without it, one with another header after an empty line. */
    static void join(List<File> fs, java.io.Writer w) throws Exception {
        String head = null; boolean nl = true;
        for (File f : fs) {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8), 1 << 16);
            try {
                String first = r.readLine(); if (first == null) continue;
                if (!nl) w.write("\n");
                if (head == null) { head = first; w.write(first); w.write("\n"); }
                else if (!first.equals(head)) { w.write("\n"); w.write(first); w.write("\n"); }
                nl = true; char[] b = new char[1 << 14]; int k;
                while ((k = r.read(b)) > 0) { w.write(b, 0, k); nl = b[k - 1] == '\n'; }
            } finally { r.close(); }
        }
        if (!nl) w.write("\n");
    }

    /** ReadingPull: the battery_*.csv files of dir written from 60 s before t0 to a day after t1 (strap / unix s), each and together under the size limits, name order. */
    static LinkedHashMap<String, byte[]> pullMembers(File dir, double t0, double t1) throws Exception { return pullMembers(dir, t0, t1, MAX_FILE_B, MAX_TOTAL_B); }

    static LinkedHashMap<String, byte[]> pullMembers(File dir, double t0, double t1, long maxFile, long maxTotal) throws Exception {
        LinkedHashMap<String, byte[]> out = new LinkedHashMap<String, byte[]>();
        File[] fs = dir == null ? null : dir.listFiles(); if (fs == null) return out;
        Arrays.sort(fs, new Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });
        long total = 0L;
        for (File f : fs) {
            if (!f.isFile() || !isBattery(f.getName())) continue;
            long mt = f.lastModified() / 1000L, len = f.length();
            if (mt < t0 - 60 || mt - 86400 > t1) continue;
            if (len > maxFile || total + len > maxTotal) continue;
            out.put(f.getName(), Files.readAllBytes(f.toPath())); total += len;
        }
        return out;
    }
}
