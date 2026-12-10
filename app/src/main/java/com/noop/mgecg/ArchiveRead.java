package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S): the outside copy must equal the app's zip byte for byte (length and whole-file CRC32) before its entries are
//   read back (a copy cut short no longer passes); wholeCheck reads a zip to its end (entries whole, bytes, CRC32); unpackOne (one packed file into the cache for a
//   reader that needs a File: H10 finders, the strap's data range); moveAside never renames onto a file that is there. Review S2 (R2): unpackOne lets copies go by
//   when they were last used, never one of the running call, and only unpacks while 512 MB stay free. openChecked: a stream that fails at its end unless the size
//   and CRC32 match (the Termux hand-off streams packed raw without unpacking it).
// FILE VERSION 0.129.0 (10 Dec 2026): NEW (SAFEKEEP). Reads the files the archive packed (files/archive/MG_archive_*.zip) as if they were still in the folder: the list of
//   packed files (from a zip's index when it has one: the exact write times; else from its directory), one file's bytes or stream with its size and CRC32 checked, and
//   a checked copy unpacked into a temporary folder for the export. Used by ReadingFrames (Full pull, Pro report, stored readings), the two exports and StoredReading.
//   Pure Java (java.io and java.util.zip only), tested in SafeKeepTest. It deletes only its own temporary copies (release, and a failed unpack's .part file).

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class ArchiveRead {
    private ArchiveRead() {}

    static final String DIR = "archive";

    /** One packed file. bytes and crc are the original's (the zip's directory and index say so); mtimeMs is its write time (index) or the zip's time for it. */
    static final class Entry {
        final File zip; final String name; final long bytes, crc, mtimeMs;
        Entry(File zip, String name, long bytes, long crc, long mtimeMs) { this.zip = zip; this.name = name; this.bytes = bytes; this.crc = crc; this.mtimeMs = mtimeMs; }
    }

    /** Which packed files a reader wants: its name, the time in its name (KeepRules.stamp) and its write time. */
    interface Want { boolean take(String name, long stamp, long mtimeMs); }

    /** The archive zips of an app folder (files/archive/MG_archive_*.zip), name order. */
    static List<File> zips(File filesDir) {
        List<File> out = new ArrayList<File>();
        File[] fs = filesDir == null ? null : new File(filesDir, DIR).listFiles();
        if (fs != null) for (File f : fs) { String n = f.getName(); if (f.isFile() && n.startsWith(KeepRules.ZIP_PREFIX) && n.endsWith(".zip")) out.add(f); }
        Collections.sort(out);
        return out;
    }

    private static final Map<String, List<Entry>> CACHE = new LinkedHashMap<String, List<Entry>>(64, 0.75f, true) {
        // ArchiveRead.Entry spelled out: inside a LinkedHashMap subclass a bare 'Entry' is java.util.Map.Entry when compiled against android.jar (0.129.0 CI fix)
        @Override protected boolean removeEldestEntry(Map.Entry<String, List<ArchiveRead.Entry>> e) { return size() > 600; } };

    /** The files packed in one zip, name order (never the index itself, a folder or a name with a path). Cached by path, size and write time of the zip. */
    static List<Entry> entries(File zip) throws IOException {
        String key = zip.getPath() + "|" + zip.length() + "|" + zip.lastModified();
        synchronized (CACHE) { List<Entry> hit = CACHE.get(key); if (hit != null) return hit; }
        List<Entry> out = new ArrayList<Entry>();
        ZipFile zf = new ZipFile(zip);
        try {
            Map<String, long[]> ix = null;
            ZipEntry ie = zf.getEntry(KeepRules.INDEX);
            if (ie != null) { InputStream in = zf.getInputStream(ie); try { ix = KeepRules.parseIndex(new String(readAll(in), StandardCharsets.UTF_8)); } finally { in.close(); } }
            for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements(); ) {
                ZipEntry z = en.nextElement(); String n = z.getName();
                if (z.isDirectory() || n.equals(KeepRules.INDEX) || n.contains("/") || n.contains("\\") || n.contains("..")) continue;
                long[] w = ix == null ? null : ix.get(n);
                out.add(new Entry(zip, n, z.getSize(), z.getCrc(), w != null ? w[2] : z.getTime()));
            }
        } finally { zf.close(); }
        Collections.sort(out, new java.util.Comparator<Entry>() { @Override public int compare(Entry a, Entry b) { return a.name.compareTo(b.name); } });
        List<Entry> ro = Collections.unmodifiableList(out);
        synchronized (CACHE) { CACHE.put(key, ro); }
        return ro;
    }

    /** Packed files the reader wants, name order; a name packed in two zips counts once (the later zip by name). dayFrom / dayTo (yyyy-MM-dd, may be null) limit the
     *  zips opened to those whose day lies in that span; a zip that cannot be read is skipped. */
    static List<Entry> find(File filesDir, Want w, String dayFrom, String dayTo) {
        TreeMap<String, Entry> m = new TreeMap<String, Entry>();
        for (File z : zips(filesDir)) {
            String d = KeepRules.dayOfZip(z.getName());
            if (d != null && ((dayFrom != null && d.compareTo(dayFrom) < 0) || (dayTo != null && d.compareTo(dayTo) > 0))) continue;
            try { for (Entry e : entries(z)) if (w.take(e.name, KeepRules.stamp(e.name), e.mtimeMs)) m.put(e.name, e); } catch (Throwable ignored) { }
        }
        return new ArrayList<Entry>(m.values());
    }

    /** The day keys (yyyy-MM-dd) a day before fromSec and a day after toSec, in the zone the zips were named in (the phone's), for find(). */
    static String[] daySpan(long fromSec, long toSec, TimeZone tz) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.UK); f.setTimeZone(tz);
        return new String[] { f.format(new Date((fromSec - 86400L) * 1000L)), f.format(new Date((toSec + 86400L) * 1000L)) };
    }

    /** A stream of one packed file (closing it closes the zip). */
    static InputStream open(Entry e) throws IOException {
        final ZipFile zf = new ZipFile(e.zip);
        ZipEntry z = zf.getEntry(e.name);
        if (z == null) { zf.close(); throw new IOException("not in " + e.zip.getName() + ": " + e.name); }
        return new FilterInputStream(zf.getInputStream(z)) { @Override public void close() throws IOException { try { super.close(); } finally { zf.close(); } } };
    }

    /** Review S2 (R1): a stream of one packed file that throws at its end when the bytes read do not have the zip's size and CRC32 (closing it closes the zip). */
    static InputStream openChecked(final Entry e) throws IOException {
        final CRC32 c = new CRC32(); final long[] n = new long[1];
        return new FilterInputStream(open(e)) {
            boolean done;
            private int seen(int k, byte[] b, int o) throws IOException {
                if (k > 0) { c.update(b, o, k); n[0] += k; }
                else if (k < 0 && !done) { done = true; if (n[0] != e.bytes || c.getValue() != e.crc) throw new IOException("archive check failed: " + e.name); }
                return k;
            }
            @Override public int read() throws IOException { byte[] one = new byte[1]; int k = read(one, 0, 1); return k <= 0 ? -1 : one[0] & 0xFF; }
            @Override public int read(byte[] b, int o, int l) throws IOException { return seen(super.read(b, o, l), b, o); }
            @Override public long skip(long k) throws IOException { throw new IOException("no skip on a checked stream"); }
        };
    }

    /** Copies one packed file to out and checks its size and CRC32 against the zip's; IOException when they differ (what was written stays written). Returns its size. */
    static long copy(Entry e, OutputStream out) throws IOException {
        CRC32 c = new CRC32(); long n = 0; byte[] b = new byte[65536]; int k;
        InputStream in = open(e);
        try { while ((k = in.read(b)) > 0) { out.write(b, 0, k); c.update(b, 0, k); n += k; } } finally { in.close(); }
        if (n != e.bytes || c.getValue() != e.crc) throw new IOException("archive check failed: " + e.name + " (" + n + " bytes, CRC " + Long.toHexString(c.getValue()) + ")");
        return n;
    }

    /** One packed file's bytes, checked. */
    static byte[] read(Entry e) throws IOException { ByteArrayOutputStream bo = new ByteArrayOutputStream((int) Math.min(Math.max(e.bytes, 0L), 64L << 20)); copy(e, bo); return bo.toByteArray(); }

    /** A reader over one packed text file (UTF-8). Not checked against the CRC: for line readers that do not need every byte. */
    static BufferedReader lines(Entry e) throws IOException { return new BufferedReader(new InputStreamReader(open(e), StandardCharsets.UTF_8), 1 << 16); }

    /** Unpacks one file to out (via out.part): size and CRC32 checked, then renamed, then given its original write time. False when it could not be (no out is left). */
    static boolean extract(Entry e, File out) {
        File part = new File(out.getPath() + ".part");
        try {
            OutputStream o = new FileOutputStream(part);
            try { copy(e, o); } finally { o.close(); }
            if (part.length() != e.bytes) throw new IOException("short");
            if (out.exists() || !part.renameTo(out)) throw new IOException("rename");
            if (e.mtimeMs > 0) out.setLastModified(e.mtimeMs);
            return true;
        } catch (Throwable t) { dropTemp(part); return false; }
    }

    /** Copies unpacked into a temporary folder for one export. */
    static final class Unpacked { final List<File> files = new ArrayList<File>(); int wanted, leftOut; long bytes; File dir; }

    /** Unpacks the entries into tmpDir (created) while the total stays within maxBytes; the rest are counted as left out. */
    static Unpacked unpack(List<Entry> want, File tmpDir, long maxBytes) {
        Unpacked u = new Unpacked(); u.dir = tmpDir; u.wanted = want.size();
        if (want.isEmpty()) return u;
        tmpDir.mkdirs();
        for (Entry e : want) {
            if (u.bytes + e.bytes > maxBytes) { u.leftOut++; continue; }
            File f = new File(tmpDir, e.name);
            if (f.exists()) dropTemp(f);                                            // a copy left by an export that stopped
            if (extract(e, f)) { u.files.add(f); u.bytes += e.bytes; } else u.leftOut++;
        }
        return u;
    }

    /** Removes the temporary copies of an export (copies of packed files; the zips keep them). */
    static void release(Unpacked u) {
        if (u == null || u.dir == null) return;
        File[] fs = u.dir.listFiles(); if (fs != null) for (File f : fs) if (f.isFile()) dropTemp(f);
    }

    // ------------------------------------------------------------------ packing with the two checks (the nightly archive's core; SafeKeep supplies the outside copy)

    /** The copy of a new zip outside the app: copy() writes it (and must see it finished) or throws; open() reads that copy as written, from its start. */
    interface Outside { void copy(File zip) throws IOException; InputStream open() throws IOException; }

    static final class Packed {
        Map<String, long[]> want = new LinkedHashMap<String, long[]>(), inApp = new java.util.HashMap<String, long[]>(), outside = new java.util.HashMap<String, long[]>();
        final List<String> removable = new ArrayList<String>(); boolean zipKept; String why = "";
    }

    /**
     * Packs the files into zf (via zf.part: each with its write time, then the index), reads zf back, has `out` copy it outside the app and reads that copy back.
     * removable = the originals whose size and CRC32 match in BOTH read-backs and that did not change since they were packed (KeepRules.verifiedBoth); only those may be
     * removed. When none is (the zip or its outside copy failed), zf is dropped again and every original stays (zipKept false).
     */
    static Packed packChecked(File zf, List<KeepRules.FileInfo> files, Map<String, File> byName, Outside out) {
        Packed r = new Packed();
        Map<String, long[]> want = pack(zf, files, byName);
        if (want == null) { r.why = "the zip could not be written"; return r; }
        r.want = want;
        InputStream in = null; try { in = new java.io.FileInputStream(zf); } catch (Throwable ignored) { }
        r.inApp = readBack(in);
        for (Map.Entry<String, long[]> e : want.entrySet()) if (!KeepRules.same(e.getValue(), r.inApp.get(e.getKey()))) { dropTemp(zf); r.why = "the zip failed its check"; return r; }
        boolean copied = false;
        try { out.copy(zf); copied = true; } catch (Throwable t) { r.why = "the copy outside the app could not be written"; }
        if (copied) {
            InputStream w = null; try { w = out.open(); } catch (Throwable ignored) { }
            if (sameBytes(zf, w)) { InputStream b = null; try { b = out.open(); } catch (Throwable ignored) { } r.outside = readBack(b); }
            else r.why = "the copy outside the app is not byte for byte the zip";
        }
        Map<String, long[]> now = new java.util.HashMap<String, long[]>();
        for (KeepRules.FileInfo fi : files) { File f = byName.get(fi.name); if (f != null && f.exists()) now.put(fi.name, new long[] { f.length(), f.lastModified() }); }
        r.removable.addAll(KeepRules.verifiedBoth(want, r.inApp, r.outside, now));
        if (r.removable.isEmpty()) { dropTemp(zf); if (r.why.isEmpty()) r.why = "the copy outside the app failed its check"; return r; }
        r.zipKept = true;
        return r;
    }

    /** Writes the zip (via zf.part, renamed when whole): every file with its write time, then the index. {bytes, crc, mtimeMs} by name, or null when it could not be made. */
    static Map<String, long[]> pack(File zf, List<KeepRules.FileInfo> files, Map<String, File> byName) {
        File tmp = new File(zf.getPath() + ".part");
        Map<String, long[]> want = new LinkedHashMap<String, long[]>(); StringBuilder ix = new StringBuilder(KeepRules.INDEX_HEAD).append('\n');
        try {
            java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new FileOutputStream(tmp), 1 << 16));
            try {
                byte[] b = new byte[65536];
                for (KeepRules.FileInfo fi : files) {
                    File f = byName.get(fi.name); if (f == null) continue;
                    long mt = f.lastModified(); ZipEntry e = new ZipEntry(fi.name); e.setTime(mt); z.putNextEntry(e);
                    CRC32 crc = new CRC32(); long n = 0; int k; InputStream in = new java.io.FileInputStream(f);
                    try { while ((k = in.read(b)) > 0) { z.write(b, 0, k); crc.update(b, 0, k); n += k; } } finally { in.close(); }
                    z.closeEntry();
                    want.put(fi.name, new long[] { n, crc.getValue(), mt });
                    ix.append(KeepRules.indexLine(fi.name, n, crc.getValue(), mt)).append('\n');
                }
                z.putNextEntry(new ZipEntry(KeepRules.INDEX)); z.write(ix.toString().getBytes(StandardCharsets.UTF_8)); z.closeEntry();
            } finally { z.close(); }
            if (zf.exists() || !tmp.renameTo(zf)) throw new IOException("could not name " + zf.getName());
            return want;
        } catch (Throwable t) { dropTemp(tmp); return null; }
    }

    /** Reads a zip from start to end: {bytes, crc} of every file in it (not the index), computed from what was read (ZipInputStream also checks each CRC). What was read
     *  before an error is returned; the file that failed and any after it are missing. A null stream gives an empty map. */
    static Map<String, long[]> readBack(InputStream raw) {
        Map<String, long[]> got = new java.util.HashMap<String, long[]>(); if (raw == null) return got;
        try {
            java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(new java.io.BufferedInputStream(raw, 1 << 16)); ZipEntry ze; byte[] b = new byte[65536];
            try { while ((ze = zi.getNextEntry()) != null) { if (ze.isDirectory()) continue; CRC32 cr = new CRC32(); long len = 0; int k; while ((k = zi.read(b)) > 0) { cr.update(b, 0, k); len += k; }
                    if (!ze.getName().equals(KeepRules.INDEX)) got.put(ze.getName(), new long[] { len, cr.getValue() }); } }
            finally { zi.close(); }
        } catch (Throwable ignored) { }
        return got;
    }

    /** Review S (3): {entries read whole (every CRC checked by ZipInputStream; -1 when one failed), bytes read to the very end, CRC32 of all those bytes}. The
     *  stream is read to its end even after the zip's last entry. A null stream gives {-1, -1, 0}. */
    static long[] wholeCheck(InputStream raw) {
        if (raw == null) return new long[] { -1, -1, 0 };
        final CRC32 all = new CRC32(); final long[] n = new long[1];
        InputStream cin = new FilterInputStream(raw) {
            @Override public int read() throws IOException { int b = super.read(); if (b >= 0) { all.update(b); n[0]++; } return b; }
            @Override public int read(byte[] b, int o, int l) throws IOException { int k = super.read(b, o, l); if (k > 0) { all.update(b, o, k); n[0] += k; } return k; } };
        long entries = 0; byte[] b = new byte[65536];
        try {
            java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(new java.io.BufferedInputStream(cin, 1 << 16)); ZipEntry ze;
            try { while ((ze = zi.getNextEntry()) != null) { if (ze.isDirectory()) continue; while (zi.read(b) > 0) { } entries++; } } catch (Throwable t) { entries = -1; }
            try { while (cin.read(b) > 0) { } } catch (Throwable t) { entries = -1; }
            try { zi.close(); } catch (Throwable ignored) { }
        } catch (Throwable t) { entries = -1; }
        return new long[] { entries, n[0], all.getValue() };
    }

    /** The stream holds exactly the bytes of f: same length and same CRC32 of the whole file. False for a null stream or any read error. */
    static boolean sameBytes(File f, InputStream other) {
        if (other == null || f == null || !f.isFile()) return false;
        long[] w = wholeCheck(other);
        return w[1] == f.length() && w[2] == crcOf(f);
    }

    /** Entries read whole (every CRC checked by ZipInputStream); -1 when the zip could not be read to its end. */
    static int countWhole(InputStream raw) {
        if (raw == null) return -1; int n = 0;
        try { java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(new java.io.BufferedInputStream(raw, 1 << 16)); ZipEntry ze; byte[] b = new byte[65536];
            try { while ((ze = zi.getNextEntry()) != null) { if (ze.isDirectory()) continue; while (zi.read(b) > 0) { } n++; } } finally { zi.close(); } }
        catch (Throwable t) { return -1; }
        return n;
    }

    static long crcOf(File f) { try { CRC32 c = new CRC32(); InputStream in = new java.io.FileInputStream(f); try { byte[] b = new byte[65536]; int k; while ((k = in.read(b)) > 0) c.update(b, 0, k); } finally { in.close(); } return c.getValue(); } catch (Throwable t) { return -1L; } }

    /** One packed file unpacked (checked, its write time back) into dir, for a reader that needs a File (the H10 finders, the strap's data range); a copy already
     *  there with the same size and time is used again. Review S2 (R2): copies are let go by the time they were last unpacked or used (this process), never one used in
     *  the last PIN_MS (so every file of one call stays), at most keepMax otherwise; and only when the phone keeps KeepRules.RESERVE free after it. Null when it cannot be. */
    static File unpackOne(Entry e, File dir, int keepMax) {
        if (e == null || dir == null) return null;
        dir.mkdirs(); File f = new File(dir, e.name);
        long now = System.currentTimeMillis();
        if (f.isFile() && f.length() == e.bytes && (e.mtimeMs <= 0 || Math.abs(f.lastModified() - e.mtimeMs) < 2000L)) { touch(f, now); return f; }
        if (f.exists()) dropTemp(f);
        File[] old = dir.listFiles();
        if (old != null && old.length >= keepMax) {
            final Map<String, Long> at = new java.util.HashMap<String, Long>(); for (File o : old) at.put(o.getPath(), usedAt(o));
            java.util.Arrays.sort(old, new java.util.Comparator<File>() { @Override public int compare(File a, File b) { return Long.compare(at.get(a.getPath()), at.get(b.getPath())); } });
            int over = old.length - keepMax + 1;
            for (int i = 0; i < old.length && over > 0; i++) if (old[i].isFile() && now - at.get(old[i].getPath()) >= PIN_MS) { dropTemp(old[i]); over--; }
        }
        if (!KeepRules.roomFor(dir.getUsableSpace(), e.bytes)) return null;
        if (!extract(e, f)) return null;
        touch(f, now); return f;
    }
    /** A copy used in the last PIN_MS is never let go (it belongs to the call that is running). */
    static final long PIN_MS = 10L * 60L * 1000L;
    private static final Map<String, Long> USED = new java.util.HashMap<String, Long>();
    private static void touch(File f, long ms) { synchronized (USED) { USED.put(f.getPath(), ms); } }
    /** When this process last unpacked or used the copy (0 = before this process: let go first). */
    static long usedAt(File f) { synchronized (USED) { Long v = USED.get(f.getPath()); return v == null ? 0L : v; } }

    /** The folder for unpackOne's copies: the cache (java.io.tmpdir is the app's cache folder on Android), never the app folder (the backup would copy it). */
    static File oneDir(String sub) { String t = System.getProperty("java.io.tmpdir"); return t == null ? null : new File(t, sub); }

    /** Review S (7, M25): moves f into dir under KeepRules.asideTarget (never onto a file that is there). False when it could not. */
    static boolean moveAside(File dir, File f, long nowMs) {
        if (f == null || !f.isFile() || dir == null) return false;
        dir.mkdirs(); File t = KeepRules.asideTarget(dir, f.getName(), nowMs);
        return !t.exists() && f.renameTo(t);
    }

    /** The only delete here: a temporary copy this class made (an unpacked copy or an unfinished .part), or a new zip that failed its check while every original is still in place. */
    private static boolean dropTemp(File f) { return f.delete(); }

    static byte[] readAll(InputStream in) throws IOException { ByteArrayOutputStream bo = new ByteArrayOutputStream(); byte[] b = new byte[65536]; int k; while ((k = in.read(b)) > 0) bo.write(b, 0, k); return bo.toByteArray(); }
}
