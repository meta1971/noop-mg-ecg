package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (SDROWS) comments only: bytes 14-17 = the oldest page pointer (not the write pointer a moment earlier), 38-41 records not yet sent (probably), 42-45 = 15 x (ring - behind) exactly (AUDIT-DECODE S23; LIVEAPP 3, EVENTS 4). No code change.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP, review fix S 6) fromLogs also reads app logs the nightly archive packed (newest maxFiles by name among the folder's and the packed ones).
// FILE VERSION 0.108.0 (2 Dec 2026): NEW. The strap's answer to GET_DATA_RANGE (command 34): a 20 B PENDING reply (result 2), then an 84 B result-1 reply that
// MainActivity.noteDataRange already reads for the pointers (prefs "backlog": write, read, ring, behind, at_ms) but whose record times it does not keep.
// This class parses the whole 84 B reply (pure parse), keeps the newest one (static holder + prefs "datarange", filled by the one-line hook in
// MainActivity.noteDataRange, see CHANGES_f2.md) and, until that hook exists, finds the newest answer in the app's own log line
// "GENERIC_COMMAND_RESPONSE cmd=34 resultByte=1 raw=..." (labrador_log_*.txt). It NEVER sends a command.
// Layout (frame offsets, byte 0 = 0xAA; checked on 9 logged answers of 2 Dec from two straps, CRC32 over bytes 8-79 = u32 at 80 in all 9):
// was: //   12 result (1) | 13 = 1 (undecoded) | 14 / 18 write and read pointer a moment earlier | 22 write pointer (pages) | 26 read (trim) pointer | 30 ring-cycle value (17 / 18 / 19)      // 0.147.0 SDROWS (was)
//   12 result (1) | 13 = 1 (undecoded) | 14 oldest page pointer (EVENTS 4: above the write pointer after a wrap; console FLASH INIT "Oldest") | 18 read pointer (= 26 in 96 %) | 22 write pointer (pages) | 26 read (trim) pointer | 30 ring-cycle value (17 / 18 / 19)      // 0.147.0 SDROWS: SDROWS (S23): 14 is not "the write pointer a moment earlier" (19 Dec 11:50: u32@14 74,752 > write 74,706)
// was: //   34 ring size (131,072 pages) | 38-45 undecoded | four time pairs on an 8-byte stride: u32 unix + u16 sub-second (1/32768 s) + 2 zero bytes at 46 (first stored record),      // 0.147.0 SDROWS (was)
//   34 ring size (131,072 pages) | 38 records not yet sent (probably: 348 / 366) | 42 = 15 x (ring - behind), exact 4,226 / 4,226 (LIVEAPP 3) | four time pairs on an 8-byte stride: u32 unix + u16 sub-second (1/32768 s) + 2 zero bytes at 46 (first stored record),      // 0.147.0 SDROWS: SDROWS (S23): 38-45 decoded; the field names writePrev / readPrev stay (StrapData shows them as oldest / read)
//   54 and 62 (equal in 9 of 9; INFERRED: the time at the read pointer), 70 (newest record, 0 to 4 s before the answer in 9 of 9) | 76-79 zero | 80 CRC32.
//   NOTE: the layout audit put the four pairs at 46-69 on a 6-byte stride; the logged answers put the newest pair at 70-75 (OBSERVED).

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.zip.CRC32;

final class DataRange {
    private DataRange() {}

    static final String PREFS = "datarange";
    /** The app log line MainActivity writes for every type-36 answer it has no named branch for (command 34 included). */
    static final String LOG_MARK = "GENERIC_COMMAND_RESPONSE cmd=34 resultByte=1 raw=";

    static final class Info {
        long answeredMs;                   // phone time of the answer (0 = unknown)
        String source = "";                // "app" (kept by the hook) or "log" (found in the app log)
        int b13;
        long writePrev, readPrev, write, read, cycle, ring, behind;
        long firstUnix, readPtrUnix, readPtr2Unix, newestUnix;
        int firstSub, readPtrSub, readPtr2Sub, newestSub;
        byte[] raw;
    }

    static int u16(byte[] f, int o) { return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8); }
    static long u32(byte[] f, int o) { return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24); }

    /** Pages written but not pulled yet; the same relation as MainActivity.noteDataRange (write - read, or (ring - read) + write after a wrap). Pure. */
    static long behind(long write, long read, long ring) { return write >= read ? write - read : (ring - read) + write; }

    /** The 84 B result-1 answer to command 34 (whole frame, byte 0 = 0xAA); null for any other frame, a bad CRC or an implausible ring size. Pure. */
    static Info parse(byte[] v) {
        if (v == null || v.length != 84) return null;
        if ((v[0] & 0xff) != 0xAA || (v[8] & 0xff) != 0x24 || (v[10] & 0xff) != 34 || (v[12] & 0xff) != 1) return null;
        CRC32 c = new CRC32();
        c.update(v, 8, 72);
        if (c.getValue() != u32(v, 80)) return null;
        Info d = new Info();
        d.raw = v.clone();
        d.b13 = v[13] & 0xff;
        d.writePrev = u32(v, 14); d.readPrev = u32(v, 18); d.write = u32(v, 22); d.read = u32(v, 26); d.cycle = u32(v, 30); d.ring = u32(v, 34);
        if (d.ring < 1024 || d.ring > 4000000L) return null;            // the same limits as MainActivity.noteDataRange
        d.firstUnix = u32(v, 46); d.firstSub = u16(v, 50);
        d.readPtrUnix = u32(v, 54); d.readPtrSub = u16(v, 58);
        d.readPtr2Unix = u32(v, 62); d.readPtr2Sub = u16(v, 66);
        d.newestUnix = u32(v, 70); d.newestSub = u16(v, 74);
        d.behind = behind(d.write, d.read, d.ring);
        return d;
    }

    /** "AA 01 4C ..." (spaces optional) to bytes; null when it is not whole hex bytes. Pure. */
    static byte[] hexBytes(String s) {
        if (s == null) return null;
        String h = s.replaceAll("[^0-9A-Fa-f]", "");
        if (h.isEmpty() || (h.length() & 1) != 0) return null;
        byte[] b = new byte[h.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder(b.length * 3);
        for (int i = 0; i < b.length; i++) { if (i > 0) s.append(' '); s.append(String.format("%02X", b[i] & 0xff)); }
        return s.toString();
    }

    /** One app log line "yyyy-MM-dd HH:mm:ss.SSS TAB ms TAB GENERIC_COMMAND_RESPONSE cmd=34 resultByte=1 raw=AA 01 ..." to an Info (answeredMs from the ms column); null otherwise. Pure. */
    static Info fromLogLine(String line) {
        if (line == null) return null;
        int i = line.indexOf(LOG_MARK);
        if (i < 0) return null;
        String rest = line.substring(i + LOG_MARK.length()).trim();
        int sp = rest.indexOf('\t'); if (sp >= 0) rest = rest.substring(0, sp);
        Info d = parse(hexBytes(rest));
        if (d == null) return null;
        String[] c = line.split("\t", 3);
        if (c.length >= 3) { try { d.answeredMs = Long.parseLong(c[1].trim()); } catch (NumberFormatException ignored) { } }
        d.source = "log";
        return d;
    }

    /** The newest answer seen by this process (set by note()). */
    static volatile Info latest;

    /** HOOK TARGET, called by MainActivity.noteDataRange(v) with the 84 B answer: keeps it in memory and in prefs "datarange" (hex, at_ms). Sends nothing. */
    static void note(Context c, byte[] v) {
        try {
            Info d = parse(v);
            if (d == null) return;
            d.answeredMs = System.currentTimeMillis(); d.source = "app";
            latest = d;
            if (c != null) c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("hex", hex(v)).putLong("at_ms", d.answeredMs).apply();
        } catch (Throwable ignored) { }
    }

    /** The newest answer the app can read: the one the hook kept (memory, then prefs), else the newest log line of the 4 newest app logs (last 16 MB of each). null = none.
     *  Reads files: call off the main thread. */
    static Info newest(Context c) {
        Info best = latest;
        try {
            if (best == null && c != null) {
                SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                String h = p.getString("hex", null);
                if (h != null) { Info d = parse(hexBytes(h)); if (d != null) { d.answeredMs = p.getLong("at_ms", 0L); d.source = "app"; best = d; } }
            }
        } catch (Throwable ignored) { }
        if (best != null) return best;                                     // the hook keeps every answer, so the log holds nothing newer
        try { if (c != null) return fromLogs(c.getExternalFilesDir(null), 4, 16L << 20); } catch (Throwable ignored) { }
        return null;
    }

    /** Newest valid answer in the newest [maxFiles] labrador_log_*.txt files of [dir], searching at most the last [maxBytes] of each, from the end backwards. */
    static Info fromLogs(File dir, int maxFiles, long maxBytes) {
        File[] fs = dir == null ? null : dir.listFiles();
        if (fs == null) return null;
        List<File> logs = new ArrayList<>();
        for (File f : fs) { String n = f.getName(); if (n.startsWith("labrador_log_") && n.endsWith(".txt") && stampOf(n) > 0) logs.add(f); }
        // 0.129.0 (SAFEKEEP): app logs the nightly archive packed count too (by the same name order); one is unpacked (checked) into the cache only when it is read
        final java.util.Set<String> flat = new java.util.HashSet<>(); for (File f : logs) flat.add(f.getName());
        final java.util.Map<String, ArchiveRead.Entry> packed = new java.util.HashMap<>();
        for (ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return n.startsWith("labrador_log_") && n.endsWith(".txt") && !flat.contains(n) && stampOf(n) > 0; } }, null, null)) {
            packed.put(e.name, e); logs.add(new File(dir, e.name)); }
        Collections.sort(logs, new Comparator<File>() { @Override public int compare(File a, File b) { return Long.compare(stampOf(b.getName()), stampOf(a.getName())); } });      // newest first
        for (int k = 0; k < logs.size() && k < maxFiles; k++) {
            try { File f = logs.get(k); ArchiveRead.Entry e = packed.get(f.getName()); if (e != null) f = ArchiveRead.unpackOne(e, ArchiveRead.oneDir("mg_arch_one"), 8); if (f == null) continue;
                Info d = lastInFile(f, maxBytes); if (d != null) return d; } catch (Throwable ignored) { }
        }
        return null;
    }

    private static long stampOf(String n) { try { return Long.parseLong(n.substring(13, n.length() - 4)); } catch (Throwable t) { return -1L; } }

    /** Reads the file backwards in 1 MB windows (each with 1 KB extra on both sides, so a line that crosses a window edge is whole) and returns the last line that parses. */
    static Info lastInFile(File f, long maxBytes) throws Exception {
        final int CH = 1 << 20, OV = 1024;
        try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
            long len = raf.length(), stop = Math.max(0L, len - maxBytes), end = len;
            while (end > stop) {
                long start = Math.max(stop, end - CH), rs = Math.max(0L, start - OV), re = Math.min(len, end + OV);
                byte[] b = new byte[(int) (re - rs)];
                raf.seek(rs); raf.readFully(b);
                String s = new String(b, StandardCharsets.ISO_8859_1);
                int lo = (int) (start - rs), hi = (int) (end - rs);
                int i = s.lastIndexOf(LOG_MARK, hi - 1);
                while (i >= lo) {                                          // a mark before lo belongs to the next (earlier) window
                    int a = s.lastIndexOf('\n', i) + 1, e = s.indexOf('\n', i);
                    Info d = fromLogLine(s.substring(a, e < 0 ? s.length() : e));
                    if (d != null) return d;
                    i = i == 0 ? -1 : s.lastIndexOf(LOG_MARK, i - 1);
                }
                end = start;
            }
        }
        return null;
    }
}
