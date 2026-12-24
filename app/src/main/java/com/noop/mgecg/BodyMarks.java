package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) NEW. His own marks of what he did ('door', 'stairs up', ...), one JSON line each in this app's private files, body_marks_YYYYMMDD.jsonl, only ever added to (taking one
//   back is a line too). Exported as mg_body_marks_YYYYMMDD.jsonl; each line also goes to the app log as CAPTURE_MARK, so the key log lines of the export carry it (his send script takes that table already).

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BodyMarks {
    private BodyMarks() { }

    static final String[] NAMES = { "Door", "Cupboard", "Fridge", "Stairs up", "Stairs down", "Sat down to eat", "Washed up", "Cooking", "Carried something", "Sofa", "Lying down", "Walk outside", "Playing with a pet or child" };
    static final String ONCE = "once", START = "start", END = "end", UNDO = "undo";

    static boolean named(String n) { return n != null && n.matches("body_marks_\\d{8}\\.jsonl"); }
    static String day(long ms) { return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(ms)); }
    static File file(File dir, long ms) { return new File(dir, "body_marks_" + day(ms) + ".jsonl"); }

    static String clean(String s) { String x = s == null ? "" : s.replaceAll("[\\p{Cntrl}\"\\\\]", " ").trim(); return x.length() > 60 ? x.substring(0, 60).trim() : x; }
    /** id = when he said it (ms, unique), t = when it happened; ref = the mark an 'end' or 'undo' belongs to; rec = the devices that recorded then, "" = none. */
    static String line(long id, long t, String name, String kind, long ref, int agoMin, String rec) {
        return "{\"id\":" + id + ",\"t\":" + t + ",\"time\":\"" + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.UK).format(new Date(t)) + "\",\"name\":\"" + clean(name) + "\",\"kind\":\"" + kind + "\"" + (ref > 0L ? ",\"ref\":" + ref : "") + ",\"ago_min\":" + agoMin + ",\"rec\":\"" + rec + "\"}";
    }

    static final class Mark { long id, t, ref; String name = "", kind = ""; }
    private static final Pattern P = Pattern.compile("^\\{\"id\":(\\d+),\"t\":(\\d+),\"time\":\"[^\"]*\",\"name\":\"([^\"]*)\",\"kind\":\"(\\w+)\"(?:,\"ref\":(\\d+))?");
    static Mark parse(String l) { Matcher m = P.matcher(l); if (!m.find()) return null; Mark k = new Mark(); k.id = Long.parseLong(m.group(1)); k.t = Long.parseLong(m.group(2)); k.name = m.group(3); k.kind = m.group(4); k.ref = m.group(5) == null ? 0L : Long.parseLong(m.group(5)); return k; }

    /** The marks that stand (the ones taken back left out), oldest first. */
    static List<Mark> standing(List<String> lines) {
        List<Mark> all = new ArrayList<Mark>(); Set<Long> gone = new HashSet<Long>();
        for (String l : lines) { Mark k = parse(l); if (k == null) continue; if (UNDO.equals(k.kind)) gone.add(k.ref); else all.add(k); }
        List<Mark> o = new ArrayList<Mark>(); for (Mark k : all) if (!gone.contains(k.id)) o.add(k); return o;
    }
    static Mark last(List<Mark> m) { return m.isEmpty() ? null : m.get(m.size() - 1); }
    /** The newest 'started' whose 'ended' has not come, null = none. */
    static Mark open(List<Mark> m) { Set<Long> done = new HashSet<Long>(); for (Mark k : m) if (END.equals(k.kind)) done.add(k.ref); for (int i = m.size() - 1; i >= 0; i--) if (START.equals(m.get(i).kind) && !done.contains(m.get(i).id)) return m.get(i); return null; }

    /** The lines of the two days a mark can still belong to (yesterday and today). */
    static List<String> read(File dir, long now) {
        List<String> o = new ArrayList<String>();
        for (File f : new File[] { file(dir, now - 86400000L), file(dir, now) }) try { if (f.isFile()) o.addAll(Arrays.asList(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n"))); } catch (Throwable ignored) { }
        return o;
    }
    /** One line added; a line cut off by a kill does not take this one with it. False = not saved. */
    static boolean add(File dir, long now, String line) {
        File f = file(dir, now);
        try {
            boolean cut = false; if (f.length() > 0L) try (java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r")) { r.seek(f.length() - 1L); cut = r.read() != '\n'; }
            try (FileOutputStream o = new FileOutputStream(f, true)) { o.write(((cut ? "\n" : "") + line + "\n").getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); }
            return true;
        } catch (Throwable t) { return false; }
    }

    static List<File> files(File dir, long sinceSec) {
        List<File> o = new ArrayList<File>(); File[] l = dir == null ? null : dir.listFiles(); if (l == null) return o; String from = sinceSec <= 0L ? "" : file(dir, sinceSec * 1000L).getName();
        for (File f : l) if (f.isFile() && named(f.getName()) && f.getName().compareTo(from) >= 0) o.add(f);
        Collections.sort(o); return o;
    }
    static void export(Context c, ExportSink sink, long sinceSec) { try { for (File f : files(c.getFilesDir(), sinceSec)) { try { BodyTests.put(sink, f); } catch (Throwable t) { sink.abort(); } } } catch (Throwable ignored) { } }
}
