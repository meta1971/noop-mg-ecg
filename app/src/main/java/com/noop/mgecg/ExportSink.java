package com.noop.mgecg;

// FILE VERSION 0.123.0 (8 Dec 2026): NEW (EXPORTFIX). The export's files are streamed: each file is written ONCE, straight into the export zip and into its own file
//   in the export folder at the same time, while its md5, size, rows and time span (the index's numbers, ExportCatalog.csvWindow's rules) are counted on the way.
//   Until 0.122.0 every file was first built as one String (the minutes, pulse packets, ECG status and events of All data: tens of MB of chars), copied to bytes,
//   split into lines for the index, kept in a map, and zipped in memory: the All-data export ran for minutes and the garbage collector paused the screen.

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** One export being written: a zip and (optionally) a folder copy of each file. Pure Java (the folder files come through {@link Folder}); tested off the phone. */
final class ExportSink {
    /** Where the folder copy of a file goes (MediaStore on Android 10+, the app folder before): open it, then close it as complete (ok) or not. */
    interface Folder {
        OutputStream open(String name, String mime) throws Exception;
        void close(String name, OutputStream os, boolean ok) throws Exception;
    }

    final String id;
    private final ZipOutputStream zip;
    private final Folder folder;
    /** The index rows, in the order the files were written. */
    final List<ExportCatalog.Row> rows = new ArrayList<>();
    long bytes;
    private Part open;

    ExportSink(String id, OutputStream zipOut, Folder folder, int level) {
        this.id = id;
        this.zip = new ZipOutputStream(new java.io.BufferedOutputStream(zipOut, 1 << 16));
        this.zip.setLevel(level);
        this.folder = folder;
    }

    static String mime(String name) { return name.endsWith(".csv") ? "text/csv" : name.endsWith(".json") ? "application/json" : "text/plain"; }

    /** Starts the file key (mg_nights.csv ...): its zip entry and folder file are <id>_<short name>. Only one file is open at a time. */
    Part part(String key) throws Exception {
        if (open != null) throw new IllegalStateException("part " + open.name + " still open");
        String sn = ExportCatalog.shortName(key);
        Part p = new Part(id + "_" + sn, sn);
        zip.putNextEntry(new ZipEntry(p.name));
        if (folder != null) p.fo = folder.open(p.name, mime(p.name));
        open = p;
        return p;
    }

    /** A whole small text as one file. */
    void put(String key, String text) throws Exception { Part p = part(key); p.write(text); p.close(); }

    /** The index last: into the zip and the folder; the zip is finished (not closed: the caller closes the stream it gave). Returns the index row. */
    ExportCatalog.Row finish(String indexName, String index) throws Exception {
        if (open != null) open.close();
        byte[] b = index.getBytes(StandardCharsets.UTF_8);
        zip.putNextEntry(new ZipEntry(indexName));
        zip.write(b);
        zip.closeEntry();
        if (folder != null) { OutputStream fo = folder.open(indexName, "text/plain"); boolean ok = false; try { fo.write(b); ok = true; } finally { folder.close(indexName, fo, ok); } }
        zip.finish();
        zip.flush();
        bytes += b.length;
        ExportCatalog.Row r = new ExportCatalog.Row();
        r.name = indexName; r.what = ""; r.md5 = ExportCatalog.md5(b); r.bytes = b.length; r.rows = -1;
        return r;
    }

    /** Closes a file that failed half way (its folder copy is dropped). */
    void abort() {
        Part p = open; open = null;
        if (p != null && p.fo != null) { try { folder.close(p.name, p.fo, false); } catch (Throwable ignored) { } }
    }

    /**
     * One file. Text goes out as UTF-8 to the zip entry and the folder file; the md5, bytes and the rows / first / last time (ExportCatalog.csvWindow: blank lines skipped,
     * the first line is the header; the time columns of ExportCatalog.timeCols) are counted on the way, line by line, so nothing holds the whole file.
     */
    final class Part extends Writer {
        final String name, shortName;
        OutputStream fo;
        private final MessageDigest md;
        private final char[] cb = new char[8192];
        private int cn;
        private final StringBuilder line = new StringBuilder(256);
        private final boolean csv, hex;
        private final int c0, c1, unit;
        private boolean head = true, closed;
        long rows, first, last, n;

        Part(String name, String shortName) {
            this.name = name; this.shortName = shortName;
            MessageDigest m; try { m = MessageDigest.getInstance("MD5"); } catch (Exception e) { m = null; }
            md = m;
            csv = shortName.endsWith(".csv"); hex = shortName.endsWith("_hex.txt");
            int[] tc = ExportCatalog.timeCols(shortName); c0 = tc[0]; c1 = tc[1]; unit = tc[2];
        }

        @Override public void write(char[] s, int off, int len) throws IOException {
            for (int i = off; i < off + len; i++) {
                char ch = s[i];
                if (cn == cb.length) flushChars();
                cb[cn++] = ch;
                if (ch == '\n') endLine(); else if (csv || hex) line.append(ch);
            }
        }
        @Override public void write(String s) throws IOException { write(s.toCharArray(), 0, s.length()); }
        @Override public void write(String s, int off, int len) throws IOException { write(s.substring(off, off + len)); }
        @Override public void write(int c) throws IOException { write(new char[] {(char) c}, 0, 1); }
        @Override public Writer append(CharSequence s) throws IOException { write(String.valueOf(s)); return this; }
        @Override public Writer append(char c) throws IOException { write(c); return this; }
        @Override public void flush() throws IOException { flushChars(); }

        private void endLine() {
            if (!csv && !hex) return;
            if (line.length() > 0) {
                if (hex) { if (line.charAt(0) != '#') rows++; }
                else if (head) head = false;
                else {
                    rows++;
                    if (unit != 0) {
                        List<String> c = ExportCatalog.splitCsv(line.toString());
                        long a = num(c, c0), b = num(c, c1);
                        if (a > 0 && (first == 0 || a < first)) first = a;
                        if (b > 0 && b > last) last = b;
                        if (a > 0 && b <= 0 && a > last) last = a;
                    }
                }
            }
            line.setLength(0);
        }
        private long num(List<String> c, int i) {
            if (i < 0 || i >= c.size()) return -1L;
            try { long v = Long.parseLong(c.get(i).trim()); return unit == 2 ? v / 1000L : v; } catch (Exception e) { return -1L; }
        }

        private void flushChars() throws IOException { flushChars(false); }
        private void flushChars(boolean all) throws IOException {
            if (cn == 0) return;
            int m = cn;
            if (!all && Character.isHighSurrogate(cb[m - 1])) m--;                 // a surrogate pair cut at the buffer edge is encoded with its second half
            out(new String(cb, 0, m).getBytes(StandardCharsets.UTF_8));
            if (m < cn) { cb[0] = cb[m]; cn = 1; } else cn = 0;
        }
        private void out(byte[] b) throws IOException {
            if (b.length == 0) return;
            zip.write(b);
            if (fo != null) fo.write(b);
            if (md != null) md.update(b);
            n += b.length;
        }

        /** Ends the file: the zip entry, the folder file (complete), and its index row. */
        @Override public void close() throws IOException {
            if (closed) return;
            closed = true;
            flushChars(true);
            if (line.length() > 0) endLine();
            zip.closeEntry();
            if (fo != null) { try { folder.close(name, fo, true); } catch (Exception e) { throw new IOException(e.toString()); } }
            open = null;
            ExportCatalog.Row r = new ExportCatalog.Row();
            r.name = name; r.what = ExportCatalog.what(shortName); r.bytes = n;
            StringBuilder h = new StringBuilder();
            if (md != null) for (byte x : md.digest()) h.append(String.format("%02x", x & 0xff));
            r.md5 = md == null ? "?" : h.toString();
            if (csv || hex) { r.rows = rows; r.from = first; r.to = last; } else { r.rows = -1; }
            rows().add(r);
            bytes += n;
        }
    }

    private List<ExportCatalog.Row> rows() { return rows; }
}
