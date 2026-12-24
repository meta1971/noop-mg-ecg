package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) what() describes mg_body_marks_YYYYMMDD.jsonl.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) what() describes mg_body_tests_YYYYMMDD.jsonl.
// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) what() / timeCols() describe mg_night_chest.csv.
// FILE VERSION 0.148.0 (21 Dec 2026): (E) what() describes mg_feel.csv (the morning feel ratings).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL CAT, TESTS-2 note, 20 Dec) what() / timeCols() describe mg_rhythm_screen.csv (its columns as IrregularWatch.csv writes them: start_unix, n, nr_x1000, hr, flags, snr, mot_x1000, lost_x1000, sleep_x1000), the one Send-set file without a catalogue line.
// FILE VERSION 0.147.0 (19 Dec 2026): (BAT63) the strap_events.csv index line names event 63 bytes 1-2 the current now and 3-4 the smoothed one, and event 3 / 29 byte 9 the battery pack (the old stored text had them reversed / as charging).
// FILE VERSION 0.140.0 (15 Dec 2026): the index lines of r18_minutes.csv (the three new end columns: heart rate re-timed 7 s, pulse lock held, cadence) and strap_events.csv (every event id;
//   then the events kept only in the day database, src db). Nothing else changed.
// FILE VERSION 0.123.0 (8 Dec 2026): (EXPORTFIX) an export is listed from its start: begin() saves its row as 'making' (with the part it is on), finish() as 'done', fail() as
//   'failed' (its half-written files are deleted); the zip and every folder file stay pending (MediaStore IS_PENDING = 1) until each is complete. The files are streamed
//   through ExportSink (no texts in memory, no zip in memory). The index can carry notes (the raw-heavy 7-day limit of All data, the 'For analysis' preset);
//   names mg_day_load.csv; id tag 'analysis' for the preset.
// FILE VERSION 0.119.0 (6 Dec 2026): (SL13) names mg_pulse_wave.csv (what / time column) in the export index.
// FILE VERSION 0.108.0 (2 Dec 2026): <id>_00_INDEX.txt starts with "made_by=MG Heart <versionName> copy=<A|B|C> kind=export_<24h|7d|all>" (ExportMark); the raw-history zip gets a first entry
//   <id>_raw_00_MANIFEST.txt with the same line (kind=export_<tag>_raw_history) and the list of the history files. No file or folder renamed.
// FILE VERSION 0.14.0 (26 Oct): dated, catalogued exports: one folder and one zip per export, every file named with the date and time. Research only.

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Every export gets an id such as MG_2026-10-26_1052_24h (local date and time of the export, then the period). Download/MGexports/<id>/ holds each
 * file as <id>_<name> plus <id>_00_INDEX.txt (what each file is, how many rows, the time span of its data, size, md5) and <id>.zip with all of it, so one
 * file is enough to send. The app remembers its exports in the day-log database and shows them on the Export screen with Send and Delete.
 * Pure parts (names, row counts and time spans, index text, zip) are tested off the phone.
 */
final class ExportCatalog {
    private ExportCatalog() {}

    static final String ROOT = "MGexports" + CopyB.SFX;

    static final class Entry {
        String id, scope, zipUri, indexUri, rawUri;
        long madeMs, dataFrom, dataTo, bytes;
        int files;
        String state = DONE, note = "";                 // 0.123.0: making / done / failed, and the part a making export is on (or why it failed)
    }

    /** 0.123.0: the states of a catalogue row (rows written before 0.123.0 have none: done). */
    static final String MAKING = "making", DONE = "done", FAILED = "failed";

    // ------------------------------------------------------------------ names (pure)
    static String stamp(long ms) { return new SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(new Date(ms)); }
    static String scopeTag(int days) { return days <= 0 ? "all" : days == 1 ? "24h" : days + "d"; }
    static String scopeText(int days) { return days <= 0 ? "all data" : days == 1 ? "last 24 hours" : "last " + days + " days"; }
    /** 0.123.0: the preset 'For analysis' has its own tag and words. */
    static String scopeTag(int days, boolean analysis) { return analysis ? "analysis" : scopeTag(days); }
    static String scopeText(int days, boolean analysis) { return analysis ? "for analysis (all days, small)" : scopeText(days); }
    static String id(long ms, int days) { return "MG_" + stamp(ms) + "_" + scopeTag(days); }
    static String shortName(String fileKey) { return fileKey.startsWith("mg_") ? fileKey.substring(3) : fileKey; }

    static String what(String shortName) {
        if (shortName.startsWith("v26_p")) shortName = "v26.csv";      // 0.53.3: the pulse packets come in parts of 20,000 rows
        if (shortName.startsWith("body_marks_")) return "Your own marks of what you did, one JSON line each: when it happened (t, phone ms), its name, once / start / end / undo (ref = the mark it belongs to), and which devices recorded movement then";      // 0.153.0 BODYREC
        if (shortName.equals("body_actions.json")) return "The actions taught to the live 3D body: their names, examples (numbers taken from the straps' and the belt's movement) and with which devices each was taught";      // 0.153.0 BODYTEACH
        if (shortName.startsWith("body_tests_")) return "Movement tests of the live 3D body, one JSON line per finished test: what was asked, the repeats found, the scores and the raw angles 25 a second (degrees, worked out from the straps and the H10; not a medical measure)";      // 0.153.0 BODYVIEW
        switch (shortName) {
            case "ecg_readings.csv": return "ECG readings saved by the app: time, heart rate, HRV, rhythm, grade";
            case "nights.csv": return "One row per night: sleep, resting heart rate, optical HRV, skin, breathing, SpO2";
            case "r18_minutes.csv": return "Per minute from the strap's per-second records: heart rate, beat intervals, skin, steps, state, SpO2 byte, pulse lock, quality, motion; at the end hr_lead7_mean (heart rate byte 22 taken 7 s later: re-timed by the 7-s lag), lock_held_s (seconds with byte 108 not -128), cadence_b59 (median 60 / (byte 59 x 0.00502) over the seconds the step counter rose, byte 59 from 1 to 254: 255 = cap, left out; empty if none)";      // 0.140.0
            case "ecg_status.csv": return "Stored ECG, one row per second: quality, verdict, progress, HRV field, lead-off";
            case "v26.csv": return "Optical pulse packets (layout 26) summarised per second";
            case "pulse_wave.csv": return "Pulse-wave snapshots (layout 26, kept 30 days): one row per snapshot, pulse rate, amplitude, rise, width, breathing, quality";      // 0.119.0
            // was: case "strap_events.csv": return "Strap events with their raw payload, every event id (3, 29, 63 and 124 too): the app log's rows, then the events kept only in the day database (src db: payload rebuilt from the stored body, sub-second unknown)";      // 0.140.0      // 0.147.0 BAT63 (was)
            case "strap_events.csv": return "Strap events with their raw payload, every event id (3, 29, 63 and 124 too): the app log's rows, then the events kept only in the day database (src db: payload rebuilt from the stored body, sub-second unknown). Event 63 body bytes 1-2 = the current now (instant), 3-4 = the same current smoothed over about 16 s (the app's stored text before 0.147.0 called them average / now the wrong way round); event 3 / 29 byte 9 = the battery pack on, not charging";      // 0.140.0      // 0.147.0 BAT63: BAT63 (AUDIT-TEXT M1): the event 63 / 3 / 29 bytes named as settled (s145.4)
            case "idx_runs.csv": return "Record counter against the strap clock: runs and gaps";
            case "rhythm_screen.csv": return "One row per 5-minute pulse-regularity window (the irregular-rhythm screen, IrregularWatch): start_unix, n = beat intervals used, nr_x1000 = their successive-difference spread / mean interval x 1000, hr = median heart rate, flags (1 at rest, 2 irregular, 4 every quality gate passed, 8 asleep, 16 isolated early beats), snr = median pulse SNR (byte 108; -999 none), mot / lost / sleep = shares of the window moving, with the pulse lock lost and asleep x 1000";      // 0.147.0 FINALCAT: the one Send-set file without a line (TESTS-2)
            case "feel.csv": return "Your optional morning rating, one row per tap on the Today page: unix_ms, local time, feel 1-5 (1 = poorly, 5 = very well); your own rating, not a measurement";      // 0.148.0 E
            case "night_chest.csv": return "Chest belt (H10 acceleration), one row per night opened on the Rest page: minutes with the belt, clear minutes, breaths a minute (median of the clear minutes), minutes on the back, left side, right side, front, up and not sure, turns in bed, and whether the belt's fit was learnt that night (position_from); the strap's own breathing number stays in nights.csv";      // 0.151.0 CHEST
            case "export_info.csv": return "Counts and settings of this export";
            case "r16_fixture.json": return "Real, unedited stored-ECG frames with every decoded field (for decoder tests)";
            case "r16_fixture_hex.txt": return "The same frames, one hex line each";
            case "app_log_key_lines.txt": return "Link-related lines of the app log (connect, disconnect, screen destroyed, watchdogs, errors)";
            case "day_load.csv": return "One row per 04:00 day: steps, walk / run minutes, effort minutes in heart-rate zones, trimp, effort (TodayModel rules)";      // 0.123.0
            default: return "";
        }
    }

    /** {first time column, last time column, unit: 0 none, 1 seconds, 2 milliseconds} for the time span shown in the index. */
    static int[] timeCols(String shortName) {
        if (shortName.startsWith("v26_p")) shortName = "v26.csv";
        switch (shortName) {
            case "ecg_readings.csv": return new int[] {1, 1, 1};
            case "nights.csv": return new int[] {3, 4, 1};
            case "r18_minutes.csv": return new int[] {0, 0, 1};
            case "ecg_status.csv": return new int[] {0, 0, 1};
            case "v26.csv": return new int[] {0, 0, 1};
            case "pulse_wave.csv": return new int[] {0, 0, 1};      // 0.119.0
            case "night_chest.csv": return new int[] {1, 2, 1};      // 0.151.0 CHEST
            case "strap_events.csv": return new int[] {0, 0, 2};
            case "idx_runs.csv": return new int[] {0, 1, 1};
            case "rhythm_screen.csv": return new int[] {0, 0, 1};      // 0.147.0 FINALCAT: start_unix
            case "day_load.csv": return new int[] {2, 4, 1};           // 0.123.0
            default: return new int[] {0, 0, 0};
        }
    }

    // ------------------------------------------------------------------ csv helpers (pure)
    static List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (q) { if (ch == '"') { if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; } else q = false; } else cur.append(ch); }
            else if (ch == '"') q = true;
            else if (ch == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(ch);
        }
        out.add(cur.toString());
        return out;
    }

    private static long num(List<String> cols, int i, int unit) {
        if (i < 0 || i >= cols.size()) return -1L;
        try { long v = Long.parseLong(cols.get(i).trim()); return unit == 2 ? v / 1000L : v; } catch (Exception e) { return -1L; }
    }

    /** {data rows, first time (s), last time (s)}; times are 0 when the file has no time columns or no rows. */
    static long[] csvWindow(String csv, int firstCol, int lastCol, int unit) {
        long rows = 0, first = 0, last = 0;
        boolean head = true;
        for (String line : csv.split("\n")) {
            if (line.isEmpty()) continue;
            if (head) { head = false; continue; }
            rows++;
            if (unit == 0) continue;
            List<String> c = splitCsv(line);
            long a = num(c, firstCol, unit), b = num(c, lastCol, unit);
            if (a > 0 && (first == 0 || a < first)) first = a;
            if (b > 0 && b > last) last = b;
            if (a > 0 && b <= 0 && a > last) last = a;
        }
        return new long[] {rows, first, last};
    }

    /** Keeps the header and every row whose time (column col) is at or after sinceSec; rows with no readable time are kept. */
    static String filterSince(String csv, int col, int unit, long sinceSec) {
        if (sinceSec <= 0 || unit == 0) return csv;
        StringBuilder out = new StringBuilder();
        boolean head = true;
        for (String line : csv.split("\n")) {
            if (line.isEmpty()) continue;
            if (head) { out.append(line).append('\n'); head = false; continue; }
            long t = num(splitCsv(line), col, unit);
            if (t < 0 || t >= sinceSec) out.append(line).append('\n');
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ index text (pure)
    static final class Row { String name, what, md5; long rows, from, to, bytes; }

    static String local(long sec) { return sec <= 0 ? "-" : new SimpleDateFormat("EEE d MMM yyyy HH:mm:ss", Locale.UK).format(new Date(sec * 1000L)); }
    static String utc(long sec) {
        if (sec <= 0) return "-";
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new Date(sec * 1000L)) + " UTC";
    }

    /** 0.108.0: the kind written into the made_by line: export_24h, export_7d, export_all. Pure. */
    static String kind(int days) { return "export_" + scopeTag(days); }

    static String buildIndex(String id, long madeMs, int days, long sinceSec, String appVersion, String phone, long newestStrapSec, boolean raw, List<Row> rows) {
        return buildIndex(id, madeMs, days, sinceSec, appVersion, phone, newestStrapSec, raw, rows, ExportMark.copyLetter());
    }

    static String buildIndex(String id, long madeMs, int days, long sinceSec, String appVersion, String phone, long newestStrapSec, boolean raw, List<Row> rows, String copy) {
        return buildIndex(id, madeMs, days, sinceSec, appVersion, phone, newestStrapSec, raw, rows, copy, kind(days), scopeText(days), "");
    }

    /** 0.123.0: with the made_by kind, the period words and notes (a NOTES section after the files; "" = none, the index as before). */
    static String buildIndex(String id, long madeMs, int days, long sinceSec, String appVersion, String phone, long newestStrapSec, boolean raw, List<Row> rows, String copy,
                             String kind, String scope, String notes) {
        SimpleDateFormat tz = new SimpleDateFormat("EEE d MMM yyyy HH:mm:ss z (Z)", Locale.UK);
        StringBuilder s = new StringBuilder();
        try { s.append(ExportMark.line(appVersion, copy, kind)).append('\n'); } catch (Throwable ignored) { }      // 0.108.0
        s.append("MG strap data export\n");
        s.append("====================\n");
        s.append("Name:     ").append(id).append('\n');
        s.append("Made:     ").append(tz.format(new Date(madeMs))).append("   [").append(utc(madeMs / 1000L)).append("]\n");
        s.append("Period:   ").append(scope);
        if (sinceSec > 0) s.append(", from ").append(local(sinceSec)).append(" to ").append(local(madeMs / 1000L));
        s.append('\n');
        s.append("Newest strap record: ").append(local(newestStrapSec)).append('\n');
        s.append("App:      ").append(appVersion).append("   Phone: ").append(phone).append('\n');
        s.append("Times in the files are unix seconds (UTC) unless a column says local.\n");
        s.append("To send this data: send the ").append(id).append(".zip file; it holds everything listed here.\n\n");
        s.append("FILES\n");
        for (Row r : rows) {
            s.append("- ").append(r.name).append('\n');
            s.append("    ").append(r.what.isEmpty() ? "" : r.what).append('\n');
            s.append("    ").append(r.rows >= 0 ? (r.name.endsWith("_hex.txt") ? "frames " : "rows ") + r.rows + ", " : "").append(r.bytes < 1024 ? r.bytes + " B" : (r.bytes / 1024) + " KB");
            if (r.from > 0) s.append(", data ").append(local(r.from)).append(" to ").append(local(r.to));
            s.append(", md5 ").append(r.md5).append('\n');
        }
        if (raw) s.append("\n- ").append(id).append("_raw_history.zip   (a separate file, NOT inside this zip: send it with the Raw button)\n    The raw history files (historical_bin_*.bin) of this period, as the strap sent them; its first entry " + id + "_raw_00_MANIFEST.txt (from app 0.108.0) holds the made_by line and the list of those files.\n");
        if (notes != null && !notes.isEmpty()) s.append("\nNOTES\n").append(notes);      // 0.123.0
        return s.toString();
    }

    // ------------------------------------------------------------------ zip (pure)
    static byte[] zip(Map<String, byte[]> files) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        ZipOutputStream z = new ZipOutputStream(bo);
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            ZipEntry ze = new ZipEntry(e.getKey());
            z.putNextEntry(ze);
            z.write(e.getValue());
            z.closeEntry();
        }
        z.close();
        return bo.toByteArray();
    }

    static String md5(byte[] b) {
        try {
            MessageDigest m = MessageDigest.getInstance("MD5");
            StringBuilder s = new StringBuilder();
            for (byte x : m.digest(b)) s.append(String.format("%02x", x & 0xff));
            return s.toString();
        } catch (Exception e) { return "?"; }
    }

    // ------------------------------------------------------------------ writing (Android)
    static Uri write(Context c, String sub, String name, String mime, byte[] bytes) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ROOT + "/" + sub + "/");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (u == null) throw new Exception("could not create " + name);
            OutputStream os = cr.openOutputStream(u);
            if (os == null) throw new Exception("could not open " + name);
            try { os.write(bytes); } finally { os.close(); }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            cr.update(u, done, null, null);
            return u;
        }
        File dir = new File(c.getExternalFilesDir(null), ROOT + "/" + sub);
        dir.mkdirs();
        File f = new File(dir, name);
        java.io.FileOutputStream fo = new java.io.FileOutputStream(f);
        try { fo.write(bytes); } finally { fo.close(); }
        return Uri.fromFile(f);
    }

    /** 0.53.4: zips [files] straight into [out] (64 KB at a time, nothing held in memory). The raw history of an All-data export is about 310 MB: the old code built the zip in a ByteArrayOutputStream and died with
     *  "Failed to allocate a 149684240 byte allocation" on 12 Nov (decode log 166). Returns the number of input bytes read. */
    static long zipFiles(OutputStream out, List<File> files) throws Exception { return zipFiles(out, files, null, null); }

    /** 0.108.0: as zipFiles(out, files), with a small text entry [firstName] written first when it is not null (the made_by manifest of the raw-history zip). */
    static long zipFiles(OutputStream out, List<File> files, String firstName, byte[] first) throws Exception {
        ZipOutputStream z = new ZipOutputStream(new java.io.BufferedOutputStream(out, 1 << 16));
        z.setLevel(java.util.zip.Deflater.BEST_SPEED);                         // the history compresses well even at the fastest level; the phone stays responsive
        if (firstName != null && first != null) { z.putNextEntry(new ZipEntry(firstName)); z.write(first); z.closeEntry(); }
        byte[] buf = new byte[65536]; long read = 0;
        for (File f : files) {
            z.putNextEntry(new ZipEntry(f.getName()));
            FileInputStream in = new FileInputStream(f);
            try { int n; while ((n = in.read(buf)) > 0) { z.write(buf, 0, n); read += n; } } finally { in.close(); }
            z.closeEntry();
        }
        z.finish(); z.flush();
        return read;
    }

    /** 0.108.0: the first entry of the raw-history zip: the made_by line, then one line per history file (name and bytes). Pure. */
    static String rawManifest(String markLine, String id, List<File> files) {
        StringBuilder s = new StringBuilder();
        if (markLine != null && !markLine.isEmpty()) s.append(markLine).append('\n');
        s.append("Raw history files (historical_bin_*.bin, as the strap sent them) of export ").append(id).append(": ").append(files == null ? 0 : files.size()).append(" files\n");
        if (files != null) for (File f : files) s.append(f.getName()).append(',').append(f.length()).append('\n');
        return s.toString();
    }

    /** Streams the raw-history zip to the Download folder (size[0] = bytes written). */
    static Uri writeRawZip(Context c, String sub, String name, List<File> files, final long[] size) throws Exception { return writeRawZip(c, sub, name, files, size, null, null); }

    /** 0.108.0: as above, with a first text entry (null = none). */
    static Uri writeRawZip(Context c, String sub, String name, List<File> files, final long[] size, String firstName, byte[] first) throws Exception {
        final long[] cnt = {0};
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ROOT + "/" + sub + "/");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (u == null) throw new Exception("could not create " + name);
            OutputStream os = cr.openOutputStream(u);
            if (os == null) { try { cr.delete(u, null, null); } catch (Throwable ignored) { } throw new Exception("could not open " + name); }
            try { zipFiles(new CountingOut(os, cnt), files, firstName, first); }
            catch (Exception e) { try { os.close(); } catch (Throwable ignored) { } try { cr.delete(u, null, null); } catch (Throwable ignored) { } throw e; }      // 0.123.0: no half-written pending zip left
            finally { try { os.close(); } catch (Throwable ignored) { } }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            cr.update(u, done, null, null);
            size[0] = cnt[0];
            return u;
        }
        File dir = new File(c.getExternalFilesDir(null), ROOT + "/" + sub);
        dir.mkdirs();
        File f = new File(dir, name);
        java.io.FileOutputStream fo = new java.io.FileOutputStream(f);
        try { zipFiles(new CountingOut(fo, cnt), files, firstName, first); } finally { fo.close(); }
        size[0] = cnt[0];
        return Uri.fromFile(f);
    }

    /** Counts the bytes that pass through. */
    private static final class CountingOut extends java.io.FilterOutputStream {
        private final long[] n;
        CountingOut(OutputStream o, long[] n) { super(o); this.n = n; }
        @Override public void write(int b) throws java.io.IOException { out.write(b); n[0]++; }
        @Override public void write(byte[] b, int off, int len) throws java.io.IOException { out.write(b, off, len); n[0] += len; }
    }

    private static boolean idTaken(Context c, String id) {
        try {
            Cursor q = table(c).rawQuery("SELECT 1 FROM export_catalog WHERE id = ?", new String[] {id});
            try { return q.moveToFirst(); } finally { q.close(); }
        } catch (Throwable t) { return false; }
    }

    private static volatile boolean tableOk;

    static SQLiteDatabase table(Context c) {
        SQLiteDatabase d = DayLog.db(c);
        if (tableOk) return d;
        d.execSQL("CREATE TABLE IF NOT EXISTS export_catalog (id TEXT PRIMARY KEY, made_ms INTEGER, scope TEXT, data_from INTEGER, data_to INTEGER, files INTEGER, bytes INTEGER, zip_uri TEXT, index_uri TEXT, raw_uri TEXT)");
        boolean st = false, nt = false;                                          // 0.123.0: state and note (an older build ignores them)
        Cursor q = d.rawQuery("PRAGMA table_info(export_catalog)", null);
        try { while (q.moveToNext()) { String n = q.getString(1); if ("state".equals(n)) st = true; else if ("note".equals(n)) nt = true; } } finally { q.close(); }
        if (!st) d.execSQL("ALTER TABLE export_catalog ADD COLUMN state TEXT");
        if (!nt) d.execSQL("ALTER TABLE export_catalog ADD COLUMN note TEXT");
        tableOk = true;
        return d;
    }

    /**
     * Writes one export: the files, the index and the zip (and a raw-history zip when rawFiles is not empty), and remembers it.
     * @param files file key (mg_nights.csv ...) to text
     */
    static SummaryExport.Result commit(Context app, Map<String, String> files, long madeMs, int days, long sinceSec, String appVersion, String phone, long newestStrapSec, List<File> rawFiles) {
        SummaryExport.Result res = new SummaryExport.Result();
        String id = id(madeMs, days);
        for (int n = 2; idTaken(app, id); n++) id = id(madeMs, days) + "-" + n;
        List<Row> rows = new ArrayList<>();
        Map<String, byte[]> blobs = new LinkedHashMap<>();
        long total = 0;
        for (Map.Entry<String, String> e : files.entrySet()) {
            String sn = shortName(e.getKey());
            byte[] b = e.getValue().getBytes(StandardCharsets.UTF_8);
            int[] tc = timeCols(sn);
            long[] w = sn.endsWith(".csv") ? csvWindow(e.getValue(), tc[0], tc[1], tc[2]) : new long[] {-1, 0, 0};
            if (sn.endsWith("_hex.txt")) { long fr = 0; for (String ln : e.getValue().split("\n")) if (!ln.isEmpty() && !ln.startsWith("#")) fr++; w = new long[] {fr, 0, 0}; }
            Row r = new Row();
            r.name = id + "_" + sn; r.what = what(sn); r.md5 = md5(b); r.bytes = b.length; r.rows = w[0]; r.from = w[1]; r.to = w[2];
            rows.add(r);
            blobs.put(r.name, b);
            total += b.length;
        }
        boolean raw = rawFiles != null && !rawFiles.isEmpty();
        String copy = ExportMark.copyLetter(app);      // 0.108.0: for the made_by line
        String index = buildIndex(id, madeMs, days, sinceSec, appVersion, phone, newestStrapSec, raw, rows, copy);
        byte[] ib = index.getBytes(StandardCharsets.UTF_8);
        String indexName = id + "_00_INDEX.txt";
        blobs.put(indexName, ib);
        long dataFrom = 0, dataTo = 0;
        for (Row r : rows) { if (r.from > 0 && (dataFrom == 0 || r.from < dataFrom)) dataFrom = r.from; if (r.to > dataTo) dataTo = r.to; }
        Entry en = new Entry();
        en.id = id; en.madeMs = madeMs; en.scope = scopeText(days); en.dataFrom = dataFrom; en.dataTo = dataTo; en.files = blobs.size();
        StringBuilder err = new StringBuilder();
        try {
            for (Map.Entry<String, byte[]> b : blobs.entrySet()) {
                String mime = b.getKey().endsWith(".csv") ? "text/csv" : b.getKey().endsWith(".json") ? "application/json" : "text/plain";
                Uri u = write(app, id, b.getKey(), mime, b.getValue());
                if (b.getKey().equals(indexName) && u != null) en.indexUri = u.toString();
            }
            byte[] zb = zip(blobs);
            Uri zu = write(app, id, id + ".zip", "application/zip", zb);
            en.zipUri = zu == null ? null : zu.toString();
            en.bytes = zb.length;
            if (zu != null) res.uris.add(zu);
            if (raw) {
                long[] rawSize = new long[1];                                   // 0.53.4: streamed to the file, not built in memory
                byte[] rm = null;
                try { rm = rawManifest(ExportMark.line(appVersion, copy, kind(days) + "_raw_history"), id, rawFiles).getBytes(StandardCharsets.UTF_8); } catch (Throwable ignored) { }      // 0.108.0
                Uri ru = writeRawZip(app, id, id + "_raw_history.zip", rawFiles, rawSize, rm == null ? null : id + "_raw_00_MANIFEST.txt", rm);
                en.rawUri = ru == null ? null : ru.toString();
                en.bytes += rawSize[0];
            }
        } catch (Throwable t) { err.append(" FAILED: ").append(t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()); }
        if (en.zipUri != null) save(app, en);
        res.note = (en.zipUri == null ? "Export failed" : "Saved " + id + " (" + en.files + " files, " + sizeText(en.bytes) + ") in Download/" + ROOT + "/" + id) + err;
        return res;
    }

    // ------------------------------------------------------------------ 0.123.0 (EXPORTFIX): one export streamed, listed from its start
    /** An export being written: its row ('making'), the zip being written (pending until complete) and the sink that streams the files into it and the folder. */
    static final class Open {
        Context app; String id, tag, scope, indexName; Entry en; ExportSink sink; long madeMs, sinceSec; int days; boolean analysis;
        OutputStream zipOs; Uri zipUri; File zipFile; final long[] zipBytes = {0}; Folder folder;
        volatile String lastNote = "";
    }

    /** The folder copies: MediaStore Downloads (Android 10+, pending until each file is complete) or the app's own folder before. Remembers each file's Uri. */
    static final class Folder implements ExportSink.Folder {
        final Context c; final String sub; final java.util.LinkedHashMap<String, Uri> uris = new java.util.LinkedHashMap<>();
        Folder(Context c, String sub) { this.c = c; this.sub = sub; }
        @Override public OutputStream open(String name, String mime) throws Exception {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ROOT + "/" + sub + "/");
                v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) throw new Exception("could not create " + name);
                uris.put(name, u);
                OutputStream os = cr.openOutputStream(u);
                if (os == null) throw new Exception("could not open " + name);
                return new java.io.BufferedOutputStream(os, 1 << 16);
            }
            File dir = new File(c.getExternalFilesDir(null), ROOT + "/" + sub);
            dir.mkdirs();
            File f = new File(dir, name);
            uris.put(name, Uri.fromFile(f));
            return new java.io.BufferedOutputStream(new java.io.FileOutputStream(f), 1 << 16);
        }
        @Override public void close(String name, OutputStream os, boolean ok) throws Exception {
            try { os.close(); } finally {
                Uri u = uris.get(name);
                if (Build.VERSION.SDK_INT >= 29 && u != null) {
                    ContentResolver cr = c.getContentResolver();
                    if (ok) { ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(u, done, null, null); }
                    else { try { cr.delete(u, null, null); } catch (Throwable ignored) { } uris.remove(name); }
                } else if (!ok && u != null) { try { new File(u.getPath()).delete(); } catch (Throwable ignored) { } uris.remove(name); }
            }
        }
    }

    /** Picks the id, saves the row as 'making' (the list shows it at once, with its part), opens the zip (pending: not visible in Download until complete). */
    static Open begin(Context app, long madeMs, int days, boolean analysis) throws Exception {
        Open o = new Open();
        o.app = app; o.madeMs = madeMs; o.days = days; o.analysis = analysis; o.tag = scopeTag(days, analysis); o.scope = scopeText(days, analysis);
        String base = "MG_" + stamp(madeMs) + "_" + o.tag, id = base;
        for (int n = 2; idTaken(app, id); n++) id = base + "-" + n;
        o.id = id; o.indexName = id + "_00_INDEX.txt";
        ExportJob.named(id);
        Entry en = new Entry();
        en.id = id; en.madeMs = madeMs; en.scope = o.scope; en.state = MAKING; en.note = "starting";
        o.en = en;
        save(app, en);
        try { openZip(app, o); } catch (Exception ex) { fail(o, ex); throw ex; }      // the row says why, nothing half-made is left
        return o;
    }

    private static void openZip(Context app, Open o) throws Exception {
        String id = o.id, zipName = id + ".zip";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = app.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, zipName);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ROOT + "/" + id + "/");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            o.zipUri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (o.zipUri == null) throw new Exception("could not create " + zipName);
            OutputStream os = cr.openOutputStream(o.zipUri);
            if (os == null) throw new Exception("could not open " + zipName);
            o.zipOs = os;
        } else {
            File dir = new File(app.getExternalFilesDir(null), ROOT + "/" + id);
            dir.mkdirs();
            o.zipFile = new File(dir, zipName);
            o.zipUri = Uri.fromFile(o.zipFile);
            o.zipOs = new java.io.FileOutputStream(o.zipFile);
        }
        o.folder = new Folder(app, id);
        o.sink = new ExportSink(id, new CountingOut(o.zipOs, o.zipBytes), o.folder, java.util.zip.Deflater.DEFAULT_COMPRESSION);
    }

    /** The part a making export is on, into its row (once per part: a few small writes an export). */
    static void progress(Open o, String note) {
        if (o == null || note == null || note.equals(o.lastNote)) return;
        o.lastNote = note;
        try { table(o.app).execSQL("UPDATE export_catalog SET note = ? WHERE id = ?", new Object[] {note, o.id}); } catch (Throwable ignored) { }
    }

    /** The index, the zip made visible, the raw-history zip (when asked), the row 'done'. */
    static SummaryExport.Result finish(Open o, long sinceSec, String appVersion, String phone, long newestStrapSec, List<File> rawFiles, String notes, SummaryExport.Progress pg) throws Exception {
        SummaryExport.Result res = new SummaryExport.Result();
        boolean raw = rawFiles != null && !rawFiles.isEmpty();
        String copy = ExportMark.copyLetter(o.app);
        String kind = o.analysis ? "export_analysis" : kind(o.days);
        String index = buildIndex(o.id, o.madeMs, o.days, sinceSec, appVersion, phone, newestStrapSec, raw, o.sink.rows, copy, kind, o.scope, notes);
        long dataFrom = 0, dataTo = 0;
        for (Row r : o.sink.rows) { if (r.from > 0 && (dataFrom == 0 || r.from < dataFrom)) dataFrom = r.from; if (r.to > dataTo) dataTo = r.to; }
        int files = o.sink.rows.size() + 1;
        o.sink.finish(o.indexName, index);
        o.zipOs.close();
        if (Build.VERSION.SDK_INT >= 29) { ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); o.app.getContentResolver().update(o.zipUri, done, null, null); }
        Entry en = o.en;
        en.dataFrom = dataFrom; en.dataTo = dataTo; en.files = files; en.zipUri = o.zipUri.toString(); en.bytes = o.zipBytes[0];
        Uri iu = o.folder.uris.get(o.indexName);
        en.indexUri = iu == null ? null : iu.toString();
        res.uris.add(o.zipUri);
        StringBuilder err = new StringBuilder();
        if (raw) {
            try {
                if (pg != null) pg.pct(50);
                long[] rawSize = new long[1];                                   // 0.53.4: streamed to the file, not built in memory
                byte[] rm = null;
                try { rm = rawManifest(ExportMark.line(appVersion, copy, kind + "_raw_history"), o.id, rawFiles).getBytes(StandardCharsets.UTF_8); } catch (Throwable ignored) { }      // 0.108.0
                Uri ru = writeRawZip(o.app, o.id, o.id + "_raw_history.zip", rawFiles, rawSize, rm == null ? null : o.id + "_raw_00_MANIFEST.txt", rm);
                en.rawUri = ru == null ? null : ru.toString();
                en.bytes += rawSize[0];
            } catch (Throwable t) { err.append(" RAW HISTORY FAILED: ").append(t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()); }
        }
        en.state = DONE; en.note = "";
        save(o.app, en);
        res.note = "Saved " + o.id + " (" + en.files + " files, " + sizeText(en.bytes) + ") in Download/" + ROOT + "/" + o.id + err;
        return res;
    }

    /** A failed export: its streams closed, its half-written files deleted, its row 'failed' with the reason (the list shows it until deleted). */
    static void fail(Open o, Throwable why) {
        if (o == null) return;
        try { if (o.sink != null) o.sink.abort(); } catch (Throwable ignored) { }
        try { if (o.zipOs != null) o.zipOs.close(); } catch (Throwable ignored) { }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = o.app.getContentResolver();
                if (o.zipUri != null) try { cr.delete(o.zipUri, null, null); } catch (Throwable ignored) { }
                for (Uri u : o.folder == null ? new ArrayList<Uri>() : new ArrayList<Uri>(o.folder.uris.values())) try { cr.delete(u, null, null); } catch (Throwable ignored) { }
            } else {
                File dir = new File(o.app.getExternalFilesDir(null), ROOT + "/" + o.id);
                File[] fs = dir.listFiles();
                if (fs != null) for (File f : fs) f.delete();
                dir.delete();
            }
        } catch (Throwable ignored) { }
        if (o.en != null) {
            o.en.state = FAILED;
            o.en.note = why == null ? "stopped" : (why.getMessage() == null ? why.getClass().getSimpleName() : why.getMessage());
            o.en.zipUri = null; o.en.indexUri = null; o.en.bytes = 0;
            save(o.app, o.en);
        }
    }

    static String sizeText(long b) { return b >= 1048576L ? String.format(Locale.UK, "%.1f MB", b / 1048576.0) : Math.max(1, b / 1024) + " KB"; }

    // ------------------------------------------------------------------ catalog
    static void save(Context c, Entry e) {
        try {
            table(c).execSQL("INSERT OR REPLACE INTO export_catalog (id, made_ms, scope, data_from, data_to, files, bytes, zip_uri, index_uri, raw_uri, state, note) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    new Object[] {e.id, e.madeMs, e.scope, e.dataFrom, e.dataTo, e.files, e.bytes, e.zipUri, e.indexUri, e.rawUri, e.state, e.note});
        } catch (Throwable ignored) { }
    }

    private static boolean exists(Context c, String uri) {
        if (uri == null) return false;
        try {
            Uri u = Uri.parse(uri);
            if ("file".equals(u.getScheme())) return new File(u.getPath()).exists();
            Cursor q = c.getContentResolver().query(u, new String[] {MediaStore.MediaColumns.SIZE}, null, null, null);
            if (q == null) return false;
            try { return q.moveToFirst(); } finally { q.close(); }
        } catch (Throwable t) { return false; }
    }

    /** Newest first. Exports whose zip was deleted in the Files app drop off the list. 0.123.0: a making export is listed with its part; one that is no longer
     *  being made (the app was closed half way) is marked failed; failed ones stay until deleted. Call off the main thread (database and MediaStore). */
    static List<Entry> list(Context c) {
        List<Entry> out = new ArrayList<>();
        try {
            SQLiteDatabase d = table(c);
            Cursor q = d.rawQuery("SELECT id, made_ms, scope, data_from, data_to, files, bytes, zip_uri, index_uri, raw_uri, state, note FROM export_catalog ORDER BY made_ms DESC", null);
            List<String> gone = new ArrayList<>(); List<Entry> stale = new ArrayList<>();
            try {
                while (q.moveToNext()) {
                    Entry e = new Entry();
                    e.id = q.getString(0); e.madeMs = q.getLong(1); e.scope = q.getString(2); e.dataFrom = q.getLong(3); e.dataTo = q.getLong(4);
                    e.files = q.getInt(5); e.bytes = q.getLong(6); e.zipUri = q.getString(7); e.indexUri = q.getString(8); e.rawUri = q.getString(9);
                    e.state = q.isNull(10) ? DONE : q.getString(10); e.note = q.isNull(11) ? "" : q.getString(11);
                    if (MAKING.equals(e.state)) { if (!ExportJob.makes(e.id)) { e.state = FAILED; e.note = "stopped before it was finished (the app was closed)"; stale.add(e); } out.add(e); }
                    else if (FAILED.equals(e.state)) out.add(e);
                    else if (exists(c, e.zipUri)) out.add(e); else gone.add(e.id);
                }
            } finally { q.close(); }
            for (String g : gone) d.execSQL("DELETE FROM export_catalog WHERE id = ?", new Object[] {g});
            for (Entry e : stale) save(c, e);
        } catch (Throwable ignored) { }
        return out;
    }

    static void delete(Context c, Entry e) {
        try {
            if (Build.VERSION.SDK_INT >= 29)
                c.getContentResolver().delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, MediaStore.MediaColumns.RELATIVE_PATH + "=?", new String[] {"Download/" + ROOT + "/" + e.id + "/"});
            else {
                File dir = new File(c.getExternalFilesDir(null), ROOT + "/" + e.id);
                File[] fs = dir.listFiles();
                if (fs != null) for (File f : fs) f.delete();
                dir.delete();
            }
            table(c).execSQL("DELETE FROM export_catalog WHERE id = ?", new Object[] {e.id});
        } catch (Throwable ignored) { }
    }

    static void send(Activity a, String uri, String mime, String subject) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_STREAM, Uri.parse(uri));
            i.putExtra(Intent.EXTRA_SUBJECT, subject);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "Send " + subject));
        } catch (Throwable t) { android.widget.Toast.makeText(a, "Could not open the share sheet", android.widget.Toast.LENGTH_SHORT).show(); }
    }
}
