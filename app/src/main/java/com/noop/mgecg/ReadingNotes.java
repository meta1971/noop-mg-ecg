package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026): (S2, review N2) a notes file over 4 MB (about 1,200 readings) is no longer read as empty: all(), forReading() and linesFor() read its newest
//   4 MB (TAIL), from the first whole line, so the Lab S / guided-run, lead and sensor-chip classes of "your usual" and the newest reading's own notes keep working; a file up to
//   4 MB is read whole as before. Readings older than the tail lose their notes (as every reading did before). Callers stay on their worker threads; nothing is written or trimmed.
// FILE VERSION 0.41.0 (5 Nov 2026): what the ECG page knows about a reading that the strap files do not: where, which run, why noisy, noise by band, verdict timing.
// One line per fact in reading_notes.csv (unix seconds of the reading start, key, value). Read by the readings table CSV. Pure Java.

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

final class ReadingNotes {
    private ReadingNotes() {}

    /** 0.119.0 (S2): the most of reading_notes.csv that is read (the newest part of a longer file); the old cap, so a read takes no more time or memory than before. */
    static final long TAIL = 4000000L;

    /**
     * 0.119.0 (S2): a reader over the whole file when it is at most TAIL bytes, else over its newest TAIL bytes starting at the first whole line (the byte before the cut is a
     * line end, or the part line is skipped). Same character decoding as FileReader (the platform default).
     */
    static BufferedReader open(File f) throws IOException {
        long len = f.length(); InputStream in = new FileInputStream(f);
        try {
            boolean lineStart = true;
            if (len > TAIL) {
                long skip = len - TAIL - 1;      // land on the byte before the tail: it says whether the tail starts a line
                while (skip > 0) { long n = in.skip(skip); if (n <= 0) { if (in.read() < 0) break; n = 1; } skip -= n; }
                int b = in.read(); lineStart = b == '\n';
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(in));
            if (!lineStart) br.readLine();      // the cut line (and any half character at the cut) is not a note
            return br;
        } catch (IOException | RuntimeException e) { try { in.close(); } catch (IOException ignored) { } throw e; }
    }

    static void put(File dir, long startSec, String key, String value) {
        if (dir == null || key == null) return;
        try (FileWriter w = new FileWriter(new File(dir, "reading_notes.csv"), true)) {
            w.write(startSec + "," + key.replace(',', ' ') + "," + (value == null ? "" : value.replace(',', ';').replace('\n', ' ')) + "\n");
        } catch (Exception ignored) { }
    }

    /** 0.42.3: the raw lines (start second, key, value) of the reading that started within 30 s of tsSec, for the Full pull. */
    static String linesFor(File dir, long tsSec) {
        StringBuilder sb = new StringBuilder("start_unix_phone,key,value\n");
        if (dir == null) return sb.toString();
        File f = new File(dir, "reading_notes.csv"); if (!f.exists()) return sb.toString();      // 0.119.0 (S2): over 4 MB, the newest 4 MB (was nothing)
        try (BufferedReader br = open(f)) {
            String ln; while ((ln = br.readLine()) != null) { int a = ln.indexOf(','); if (a < 1) continue; try { long s = Long.parseLong(ln.substring(0, a)); if (Math.abs(s - tsSec) <= 30) sb.append(ln).append('\n'); } catch (NumberFormatException ignored) { } }
        } catch (Exception ignored) { }
        return sb.toString();
    }

    /** 0.49.0: every reading's notes in one pass (start second -> latest value of each key), for the Trends screen. Empty when there is no file.
     *  0.119.0 (S2): a file over 4 MB gives the readings of its newest 4 MB (was empty). Worker threads only (it reads up to 4 MB). */
    static Map<Long, Map<String, String>> all(File dir) {
        Map<Long, Map<String, String>> by = new HashMap<>();
        if (dir == null) return by;
        File f = new File(dir, "reading_notes.csv"); if (!f.exists()) return by;
        try (BufferedReader br = open(f)) {
            String ln; while ((ln = br.readLine()) != null) {
                int a = ln.indexOf(','), b = ln.indexOf(',', a + 1); if (a < 1 || b < 0) continue;
                long s; try { s = Long.parseLong(ln.substring(0, a)); } catch (NumberFormatException e) { continue; }
                Map<String, String> m = by.get(s); if (m == null) { m = new HashMap<>(); by.put(s, m); }
                m.put(ln.substring(a + 1, b), ln.substring(b + 1).trim());
            }
        } catch (Exception ignored) { }
        return by;
    }

    /** The latest value of every key noted for a reading that started within 30 s of tsSec (empty map when none). */
    static Map<String, String> forReading(File dir, long tsSec) {
        Map<String, String> out = new HashMap<>();
        if (dir == null) return out;
        File f = new File(dir, "reading_notes.csv"); if (!f.exists()) return out;      // 0.119.0 (S2): over 4 MB, the newest 4 MB (was nothing)
        long bestStart = Long.MIN_VALUE; Map<Long, Map<String, String>> by = new HashMap<>();
        try (BufferedReader br = open(f)) {
            String ln; while ((ln = br.readLine()) != null) {
                int a = ln.indexOf(','), b = ln.indexOf(',', a + 1); if (a < 1 || b < 0) continue;
                long s; try { s = Long.parseLong(ln.substring(0, a)); } catch (NumberFormatException e) { continue; }
                if (Math.abs(s - tsSec) > 30) continue;
                Map<String, String> m = by.get(s); if (m == null) { m = new HashMap<>(); by.put(s, m); }
                m.put(ln.substring(a + 1, b), ln.substring(b + 1).trim());
            }
        } catch (Exception ignored) { }
        long bd = Long.MAX_VALUE; for (Map.Entry<Long, Map<String, String>> e : by.entrySet()) { long d = Math.abs(e.getKey() - tsSec); if (d < bd) { bd = d; out = e.getValue(); } }
        return out;
    }
}
