package com.noop.mgecg;

// FILE VERSION 0.137.0 (13 Dec 2026, H10 accelerometer): h10_acc_ (the H10's accelerometer, written beside each h10_ecg_ file of the same second) is a kind of the nightly archive and of
//   the archive zips, exactly as h10_ecg_: packed when older than 3 days by name and by write time, never the newest of its kind, kept unpacked while it can overlap a reading (readingKeep:
//   every h10_ file goes through keepH10). The two texts that list the packed kinds name it. Nothing else changed.
// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S): the newest ONE weekly zip is kept (peak two while a new one is made), weeklyChecked (bytes to the end = written
//   = size, every entry read whole, MediaStore copy finished), exportBudget ((free - 512 MB) / 3), ingMarks / unreadRaw (raw the restored day log has not read is
//   put back), asideTarget (never onto a file that is there), an honest low-space text when the weekly zip cannot be made, the Android < 10 text.
// FILE VERSION 0.129.0 (10 Dec 2026): NEW (SAFEKEEP). The rules of safe keeping as plain Java (no Android), tested in SafeKeepTest: which files the nightly archive packs
//   (kind; old by name AND by write time; never the newest of a kind; never an H10 ECG file a reading can overlap (keepH10, 0.39.0) or the unknown_frames_ file of a
//   reading's day, whose readers look in the folder only; raw history and app logs of a reading ARE packed: their readers (ReadingFrames, ReadingPull, StoredReading,
//   the exports) read packed copies; never a file put back in the last 14 days; never raw history the day log has not read yet), how the packed files are grouped
//   into date zips, the archive index line, the read-back check (size and CRC32 in the app's zip AND in its copy in Download/MGbackup/archive), the free-space rules, the
//   weekly backup and share bookkeeping (the newest weekly zip is kept: weeklyToDrop), and every text of the Storage screen's top cards. Nothing here deletes anything.

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeMap;

final class KeepRules {
    private KeepRules() {}

    /** Files whose name and write time are both older than this many days are packed each night. */
    static final int AUTO_DAYS = 3;
    static final long DAY_S = 86400L, DAY_MS = 86400000L;
    /** The kinds the nightly archive packs. h10_rr_ and h10_log_ stay unpacked: the nights (sleep stager V3, the night HRV check, the export's night rows) find them by write time. */
    static final String[] AUTO_PREFIX = { "h10_ecg_", "h10_acc_", "historical_bin_", "labrador_log_", "reconstructed_waveform", "unknown_frames_" };
    /** Every kind an archive zip may hold (the manual archive of 0.39.0 to 0.128.0 also packed h10_rr_ and h10_log_). */
    static final String[] ARCH_PREFIX = { "h10_ecg_", "h10_acc_", "h10_rr_", "h10_log_", "historical_bin_", "labrador_log_", "reconstructed_waveform", "unknown_frames_" };
    static final String ZIP_PREFIX = "MG_archive_", INDEX = "MG_archive_index.txt";
    static final long HOLD_MS = 14L * DAY_MS;                    // a file put back is not packed again for 14 days
    static final long GB = 1073741824L, MB = 1048576L;
    static final long LOW_SPACE = 2L * GB;                       // the card warns under 2 GB free
    static final long RESERVE = 512L * MB;                       // an automatic job never leaves less than this free
    static final long PART_BYTES = 128L * MB;                    // at most this much input per zip (so a zip needs little room while it is made)
    static final long RUN_BYTES = 4L * GB;                       // at most this much input per night; the rest waits for the next night
    static final long WEEK_MS = 7L * DAY_MS;

    // ------------------------------------------------------------------ times in file names (moved from StorageScreen 0.122.0, unchanged)
    /** The time in a file name, unix seconds: the LAST run of exactly 10 digits (seconds) or 13 digits (milliseconds, / 1000); without one, the last run of exactly 8 digits
     *  read as yyyyMMdd (local midnight); otherwise 0. Only STAMP_MIN to STAMP_MAX (2023 to 2031) counts, else 0. */
    static long stamp(String name) {
        if (name == null) return 0L;
        long sec = -1L, day = -1L; int i = 0, n = name.length();
        while (i < n) {
            char ch = name.charAt(i); if (ch < '0' || ch > '9') { i++; continue; }
            int j = i; while (j < n && name.charAt(j) >= '0' && name.charAt(j) <= '9') j++;
            int len = j - i;
            try { if (len == 10) sec = Long.parseLong(name.substring(i, j)); else if (len == 13) sec = Long.parseLong(name.substring(i, j)) / 1000L; else if (len == 8) day = dayStamp(name.substring(i, j)); } catch (Exception ignored) { }
            i = j;
        }
        long v = sec >= 0L ? sec : day;
        return v >= STAMP_MIN && v <= STAMP_MAX ? v : 0L;
    }
    static final long STAMP_MIN = 1672531200L, STAMP_MAX = 1924992000L;
    /** yyyyMMdd (strict) to local midnight in unix seconds; -1 when it is not a date. */
    static long dayStamp(String d8) {
        try { SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.UK); f.setLenient(false); java.text.ParsePosition pp = new java.text.ParsePosition(0); Date t = f.parse(d8, pp); return t == null || pp.getIndex() != d8.length() ? -1L : t.getTime() / 1000L; }
        catch (Exception e) { return -1L; }
    }

    // ------------------------------------------------------------------ what a reading needs in the folder
    /** H10 ECG file (0.39.0 rule, moved from StorageScreen unchanged): keep when younger than 24 h or when it can overlap a reading (a file runs at most 30 minutes from
     *  its stamp). ProReportMaker / H10Validation / the Full pull find a reading's H10 file in the folder only. */
    static boolean keepH10(long stampSec, long nowSec, long[] readings) {
        if (stampSec >= nowSec - 86400L) return true;
        for (long r : readings) if (stampSec <= r + 900 && stampSec + 1800 >= r - 120) return true;
        return false;
    }
    static boolean archivable(String n) { for (String p : ARCH_PREFIX) if (n.startsWith(p)) return true; return false; }
    static boolean autoKind(String n) { for (String p : AUTO_PREFIX) if (n.startsWith(p)) return true; return false; }
    static String kindOf(String n) { for (String p : ARCH_PREFIX) if (n.startsWith(p)) return p; return ""; }

    /** Should this old file stay in the folder for a reading? H10 ECG files that can overlap a reading, and the unknown_frames_ file of a reading's day. Raw history and
     *  app logs go into the archive with the rest (0.39.0 kept those of readings: their readers now read the packed copies). */
    static boolean readingKeep(String n, long st, long nowSec, long[] readings, TimeZone tz) {
        if (n.startsWith("h10_")) return keepH10(st, nowSec, readings);
        if (n.startsWith("unknown_frames_")) return keepFramesDay(n, readings, tz);
        return false;
    }

    /** unknown_frames_<yyyyMMdd>.hex: kept while a reading starts on that day or ends on it (the Full pull reads the day of the reading's start and of 10 min after its end). */
    static boolean keepFramesDay(String name, long[] readings, TimeZone tz) {
        if (!name.startsWith("unknown_frames_")) return false;
        String d = name.substring("unknown_frames_".length()).replaceAll("[^0-9]", "");
        if (d.length() != 8) return true;                                    // not a day file: leave it
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.UK); f.setTimeZone(tz);
        for (long r : readings) if (d.equals(f.format(new Date(r * 1000L))) || d.equals(f.format(new Date((r + 1800L) * 1000L)))) return true;
        return false;
    }

    /** The reading times (ecg_report_<unix>.html stamps) in a folder. */
    static long[] readingTimes(File dir) {
        List<Long> v = new ArrayList<Long>(); File[] fs = dir == null ? null : dir.listFiles();
        if (fs != null) for (File f : fs) { String n = f.getName(); if (n.startsWith("ecg_report_") && n.endsWith(".html")) { long s = stamp(n); if (s > 0) v.add(s); } }
        long[] o = new long[v.size()]; for (int i = 0; i < o.length; i++) o[i] = v.get(i); return o;
    }

    // ------------------------------------------------------------------ the nightly choice
    static final class FileInfo {
        final String name; final long bytes, mtimeMs;
        FileInfo(String name, long bytes, long mtimeMs) { this.name = name; this.bytes = bytes; this.mtimeMs = mtimeMs; }
    }

    /**
     * The files the nightly archive packs, oldest name first. A file is packed only when ALL hold: an AUTO_PREFIX kind; a time in its name older than `days`; written
     * (modified) more than `days` ago, so it is closed; not the newest file of its kind (it may still be open); not kept by readingKeep; not put back in the last
     * 14 days (hold); not raw history the day log has not read yet (notReady).
     */
    static List<FileInfo> select(List<FileInfo> files, long nowMs, int days, long[] readings, Set<String> hold, Set<String> notReady, TimeZone tz) {
        long nowSec = nowMs / 1000L, cutMs = nowMs - days * DAY_MS;
        Map<String, Long> newest = new HashMap<String, Long>();
        for (FileInfo f : files) {
            String k = autoKind(f.name) ? kindOf(f.name) : null; if (k == null) continue; long st = stamp(f.name); if (st <= 0) continue;
            Long b = newest.get(k); if (b == null || st > b) newest.put(k, st);
        }
        List<FileInfo> out = new ArrayList<FileInfo>();
        for (FileInfo f : files) {
            String n = f.name;
            if (!autoKind(n) || n.endsWith(".part") || n.endsWith(".tmp")) continue;
            long st = stamp(n); if (st <= 0) continue;
            if (st >= nowSec - days * DAY_S) continue;                                  // young by name
            if (f.mtimeMs <= 0 || f.mtimeMs > cutMs) continue;                         // written in the last `days` days: may still be open
            Long nw = newest.get(kindOf(n)); if (nw != null && st >= nw) continue;      // the newest of its kind stays
            if (hold != null && hold.contains(n)) continue;
            if (notReady != null && notReady.contains(n)) continue;
            if (readingKeep(n, st, nowSec, readings, tz)) continue;
            out.add(f);
        }
        Collections.sort(out, new java.util.Comparator<FileInfo>() { @Override public int compare(FileInfo a, FileInfo b) { int c = Long.compare(stamp(a.name), stamp(b.name)); return c != 0 ? c : a.name.compareTo(b.name); } });
        return out;
    }

    static final class Part {
        final String day; final int k; final List<FileInfo> files = new ArrayList<FileInfo>(); long bytes;
        Part(String day, int k) { this.day = day; this.k = k; }
    }

    /** The day key (yyyy-MM-dd, phone zone) of a file: the day of the time in its name. */
    static String dayKey(String name, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.UK); f.setTimeZone(tz); return f.format(new Date(stamp(name) * 1000L)); }

    /** Groups the chosen files into zips: one day per zip (oldest day first), at most partBytes of input per zip (a bigger single file gets a zip of its own), and at most
     *  runBytes of input in all (the first zip always goes; what is left waits for the next night). */
    static List<Part> parts(List<FileInfo> picked, long partBytes, long runBytes, TimeZone tz) {
        TreeMap<String, List<FileInfo>> byDay = new TreeMap<String, List<FileInfo>>();
        for (FileInfo f : picked) { String d = dayKey(f.name, tz); List<FileInfo> l = byDay.get(d); if (l == null) { l = new ArrayList<FileInfo>(); byDay.put(d, l); } l.add(f); }
        List<Part> out = new ArrayList<Part>(); long total = 0;
        for (Map.Entry<String, List<FileInfo>> e : byDay.entrySet()) {
            Part cur = null; int k = 0;
            for (FileInfo f : e.getValue()) {
                if (cur != null && cur.bytes > 0 && cur.bytes + f.bytes > partBytes) cur = null;
                if (cur == null) { if (!out.isEmpty() && total >= runBytes) return out; cur = new Part(e.getKey(), k++); out.add(cur); }
                cur.files.add(f); cur.bytes += f.bytes; total += f.bytes;
            }
        }
        return out;
    }

    /** MG_archive_<yyyy-MM-dd>_<run>.zip, and _<k> for the second and later zip of a day in one run (run = yyyyMMdd_HHmmss). */
    static String zipName(String day, String run, int k) { return ZIP_PREFIX + day + "_" + run + (k > 0 ? "_" + k : "") + ".zip"; }
    /** The day key of an archive zip's name, or null when it is not one. */
    static String dayOfZip(String zipName) {
        if (zipName == null || !zipName.startsWith(ZIP_PREFIX) || !zipName.endsWith(".zip") || zipName.length() < ZIP_PREFIX.length() + 10) return null;
        String d = zipName.substring(ZIP_PREFIX.length(), ZIP_PREFIX.length() + 10);
        return d.matches("\\d{4}-\\d{2}-\\d{2}") ? d : null;
    }

    // ------------------------------------------------------------------ the archive index (last entry of every zip from 0.129.0)
    static final String INDEX_HEAD = "# MG archive index 1: name, bytes, CRC32 (hex), modified (ms since 1970, UTC)";
    static String indexLine(String name, long bytes, long crc, long mtimeMs) { return name + "\t" + bytes + "\t" + Long.toHexString(crc) + "\t" + mtimeMs; }
    /** {bytes, crc, mtimeMs} by name; bad lines are skipped. */
    static Map<String, long[]> parseIndex(String text) {
        Map<String, long[]> m = new LinkedHashMap<String, long[]>(); if (text == null) return m;
        for (String ln : text.split("\n")) {
            if (ln.startsWith("#") || ln.trim().isEmpty()) continue; String[] p = ln.split("\t");
            if (p.length < 4) continue;
            try { m.put(p[0], new long[] { Long.parseLong(p[1].trim()), Long.parseLong(p[2].trim(), 16), Long.parseLong(p[3].trim()) }); } catch (Exception ignored) { }
        }
        return m;
    }

    // ------------------------------------------------------------------ the read-back check
    /** Same size and same CRC32 ({bytes, crc}). */
    static boolean same(long[] want, long[] got) { return want != null && got != null && want.length >= 2 && got.length >= 2 && want[0] == got[0] && want[1] == got[1]; }
    /** Two read-backs hold the same files with the same sizes and CRC32s (and neither is empty). */
    static boolean sameAll(Map<String, long[]> a, Map<String, long[]> b) {
        if (a == null || b == null || a.isEmpty() || a.size() != b.size()) return false;
        for (Map.Entry<String, long[]> e : a.entrySet()) if (!same(e.getValue(), b.get(e.getKey()))) return false;
        return true;
    }
    /** The files whose packed copy was read back with the original's size and CRC32 in the app's zip AND in the copy outside the app, and whose original is unchanged
     *  since it was packed (nowNow: {bytes, mtimeMs} of the original now; want: {bytes, crc, mtimeMs} when packed). Only these originals may be removed. */
    static List<String> verifiedBoth(Map<String, long[]> want, Map<String, long[]> inApp, Map<String, long[]> outside, Map<String, long[]> nowNow) {
        List<String> ok = new ArrayList<String>();
        for (Map.Entry<String, long[]> e : want.entrySet()) {
            String n = e.getKey(); long[] w = e.getValue(), now = nowNow == null ? null : nowNow.get(n);
            if (!same(w, inApp.get(n)) || !same(w, outside.get(n))) continue;
            if (now == null || now[0] != w[0] || (w.length > 2 && now.length > 1 && now[1] != w[2])) continue;
            ok.add(n);
        }
        return ok;
    }

    // ------------------------------------------------------------------ space
    static boolean lowSpace(long free) { return free >= 0 && free < LOW_SPACE; }
    /** An automatic job may start when it leaves at least RESERVE free after taking `need`. */
    static boolean roomFor(long free, long need) { return free >= 0 && need >= 0 && free - need >= RESERVE; }
    /** Room an archive zip needs while it is made: the zip in the app and its copy outside, each at most about the size of its input. */
    static long archiveNeed(long inBytes) { return 2L * inBytes + MB; }
    /** Room the weekly zip needs: a copy of the database while it is zipped, and a zip at most about the size of everything. */
    static long weeklyNeed(long filesBytes, long dbBytes) { return filesBytes + 2L * dbBytes + 16L * MB; }
    /** Room putting files back needs: their unpacked size. */
    static long putBackNeed(long unpacked) { return unpacked + MB; }

    // ------------------------------------------------------------------ weekly backup and share bookkeeping
    /** The weekly zip is due when none was made in the last 7 days (12 h early is fine, so it stays on its night), and the last try is 20 h or more ago. */
    static boolean weeklyDue(long nowMs, long lastOkMs, long lastTryMs) { return nowMs - lastOkMs >= WEEK_MS - 12L * 3600000L && nowMs - lastTryMs >= 20L * 3600000L; }
    // ------------------------------------------------------------------ the weekly zips kept on the phone: the newest one
    /** Names: the weekly job's zips (rotated, two kept) and 'Make a full backup zip now' zips (never rotated: he deletes them). */
    static final String WEEKLY_PREFIX = "MG_weekly_full_", MANUAL_PREFIX = "MG_backup_full_";
    static final java.util.regex.Pattern WEEKLY_NAME = java.util.regex.Pattern.compile("MG_weekly_full_\\d{4}-\\d{2}-\\d{2}_\\d{4}\\.zip");
    static final int WEEKLY_KEEP = 1;      // review S (9): the newest one; while a new one is made there are two, then the older goes
    /** Exactly a name the weekly job gives (MG_weekly_full_yyyy-MM-dd_HHmm.zip); a manual zip, a renamed copy ("... (1).zip") or anything else is not. */
    static boolean isWeekly(String name) { return name != null && WEEKLY_NAME.matcher(name).matches(); }
    static final String WEEKLY_WHY = "The phone keeps the newest weekly backup; the previous one is replaced only after the new one is checked; it holds nothing the newer one lacks.";
    /**
     * The weekly zips to remove after a new one was made: only when newestChecked passed weeklyChecked (checked) and is, by name (= date), the newest weekly zip
     * there; then every older weekly zip (WEEKLY_KEEP = 1). Why nothing is lost: a newer full zip is a superset of an older one. The database keeps every row
     * (compaction and the trims are gone), files are only ever added or packed (never deleted), and the archive zips are inside it and also in Download/MGbackup/archive.
     * Never a zip not named by the weekly job (isWeekly): 'Make a full backup zip now' zips and anything else stay.
     */
    static List<String> weeklyToDrop(List<String> names, String newestChecked, boolean checked) {
        List<String> out = new ArrayList<String>();
        if (!checked || !isWeekly(newestChecked) || names == null) return out;
        List<String> w = new ArrayList<String>(); for (String n : names) if (isWeekly(n) && !w.contains(n)) w.add(n);
        Collections.sort(w, Collections.reverseOrder());
        if (w.isEmpty() || !w.get(0).equals(newestChecked)) return out;                // a newer-named zip than the one just checked (clock moved): change nothing
        for (int i = WEEKLY_KEEP; i < w.size(); i++) out.add(w.get(i));
        return out;
    }

    /**
     * Review S (3, 7): a new full zip counts as checked only when ALL hold: MediaStore finished it (IS_PENDING cleared, update() == 1); it was read from its start to
     * its end and every entry came out whole with its CRC (entriesRead = entriesWritten > 0, never -1); the bytes read to the end = the bytes written > 0; and the size
     * MediaStore (or the file) reports = the bytes written.
     */
    static boolean weeklyChecked(boolean finished, int entriesWritten, int entriesRead, long bytesWritten, long bytesRead, long sizeReported) {
        return finished && entriesWritten > 0 && entriesRead == entriesWritten && bytesWritten > 0 && bytesRead == bytesWritten && sizeReported == bytesWritten;
    }

    /** Review S (4): what one export may unpack into the cache: a third of what is free above RESERVE (the export then writes its zip and its folder copy). */
    static long exportBudget(long free) { return free <= RESERVE ? 0L : (free - RESERVE) / 3L; }

    /** The day log's read marks ing_<file> = size from a SharedPreferences xml (daylog.xml), e.g. <long name="ing_historical_bin_1796852471.bin" value="123456" />. */
    static Map<String, Long> ingMarks(String xml) {
        Map<String, Long> m = new TreeMap<String, Long>(); if (xml == null) return m;
        java.util.regex.Matcher k = java.util.regex.Pattern.compile("<long\\s+name=\"ing_([^\"]+)\"\\s+value=\"(-?\\d+)\"").matcher(xml);
        while (k.find()) { try { m.put(k.group(1).replace("&amp;", "&"), Long.parseLong(k.group(2))); } catch (Exception ignored) { } }
        return m;
    }
    /** Packed raw history (name -> size) whose day-log mark is missing or another size: the day log has not read it, so it is put back for the day log. */
    static List<String> unreadRaw(Map<String, Long> packedRaw, Map<String, Long> marks) {
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, Long> e : packedRaw.entrySet()) { if (!e.getKey().startsWith("historical_bin_") || !e.getKey().endsWith(".bin")) continue; Long m = marks.get(e.getKey()); if (m == null || m.longValue() != e.getValue().longValue()) out.add(e.getKey()); }
        Collections.sort(out);
        return out;
    }

    /** Review S (7, M25): where a file taken off a list goes in the removed folder: its own name, else <ms>_<name>, else <ms>_<k>_<name>; never a name that is there. */
    static File asideTarget(File dir, String name, long nowMs) {
        File t = new File(dir, name); if (!t.exists()) return t;
        t = new File(dir, nowMs + "_" + name); for (int k = 2; t.exists(); k++) t = new File(dir, nowMs + "_" + k + "_" + name);
        return t;
    }

    /** This week's zip has not been shared yet (the share sheet was not used for it). */
    static boolean shareDue(String weeklyName, String sharedName) { return weeklyName != null && !weeklyName.isEmpty() && !weeklyName.equals(sharedName); }

    /** Put-back hold: "name\tms" lines; entries older than HOLD_MS are dropped. */
    static Map<String, Long> parseHold(String text, long nowMs) {
        Map<String, Long> m = new TreeMap<String, Long>(); if (text == null) return m;
        for (String ln : text.split("\n")) { int t = ln.lastIndexOf('\t'); if (t <= 0) continue;
            try { long ms = Long.parseLong(ln.substring(t + 1).trim()); if (nowMs - ms < HOLD_MS && ms <= nowMs + DAY_MS) m.put(ln.substring(0, t), ms); } catch (Exception ignored) { } }
        return m;
    }
    static String formatHold(Map<String, Long> m) { StringBuilder s = new StringBuilder(); for (Map.Entry<String, Long> e : m.entrySet()) s.append(e.getKey()).append('\t').append(e.getValue()).append('\n'); return s.toString(); }

    // ------------------------------------------------------------------ texts (the Storage screen's top cards; S_storage_card.txt is made from these)
    static String size(long b) {
        if (b < 1024) return b + " B";
        if (b < MB) return String.format(Locale.UK, "%.0f KB", b / 1024.0);
        if (b < GB) return String.format(Locale.UK, "%.1f MB", b / (double) MB);
        return String.format(Locale.UK, "%.2f GB", b / (double) GB);
    }
    static String when(long ms, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK); f.setTimeZone(tz); return f.format(new Date(ms)); }
    static String dayText(long ms, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("EEE d MMM", Locale.UK); f.setTimeZone(tz); return f.format(new Date(ms)); }

    /** What the top cards show. Sizes in bytes, times in ms (0 = never). */
    static final class Card {
        long free = -1, filesBytes, dbBytes, archBytes, archUnpacked, outArchBytes, mirrorBytes, zipBytes;
        int archZips, archFiles, outArchZips, zipCount;
        long archMs, weeklyMs, weeklyBytes, weeklyTryMs, shareMs, nowMs, nextNightMs; int runHour = 3, runMinute = 30;
        String archNote = "", weeklyName = "", weeklyNote = "", shareName = "", shareApp = "", root = "MGbackup";
        String copyName = ""; long copyBytes;      // the newest checked full zip to copy off the phone (weekly or made by hand); "" = the weekly one
        boolean weeklyGone;                        // the weekly zip is no longer where the app made it: moved off the phone or deleted by him      // 0.155.0 ZIPMOVED
        long weeklyNeed;                           // > 0: the last weekly zip could not be made for room; this much was needed
        boolean noOutside;                         // Android 9 or older: nothing can be written outside the app folder
        boolean weeklyChecked;
    }

    static final String T_SPACE = "SPACE ON THIS PHONE";
    static String[] spaceRows(Card c) {
        List<String> r = new ArrayList<String>();
        r.add(String.format(Locale.UK, "%-13s %9s", "Free", c.free < 0 ? "-" : size(c.free)));
        r.add(String.format(Locale.UK, "%-13s %9s   files %s, archive %s, database %s", "App data", size(c.filesBytes + c.archBytes + c.dbBytes), size(c.filesBytes), size(c.archBytes), size(c.dbBytes)));
        r.add(String.format(Locale.UK, "%-13s %9s   %d files in %d zips, %s unpacked", "Archive", size(c.archBytes), c.archFiles, c.archZips, size(c.archUnpacked)));
        r.add(String.format(Locale.UK, "%-13s %9s   Download/%s: copies %s, archive copies %s (%d zips), backup zips %s (%d)", "Backup folder", size(c.mirrorBytes + c.outArchBytes + c.zipBytes), c.root,
                size(c.mirrorBytes), size(c.outArchBytes), c.outArchZips, size(c.zipBytes), c.zipCount));
        return r.toArray(new String[0]);
    }
    /** The low-space warning, or "" when there is room. */
    static String lowSpaceText(Card c) {
        // was: if (c.weeklyNeed > 0 && !c.weeklyName.isEmpty())      // 0.155.0 ZIPMOVED (was)
        if (c.weeklyNeed > 0 && !c.weeklyName.isEmpty() && !c.weeklyGone)      // 0.155.0 ZIPMOVED
            return "This week's backup could not be made: it needs about " + size(c.weeklyNeed) + " free and " + size(Math.max(0L, c.free)) + " is free. The newest backup on the phone is "
                    + c.weeklyName + ". Safe steps, in this order: share it off the phone (Share this week's backup) and check it arrived; then delete it yourself in Files > Download > " + c.root
                    + " > zip, with any full zips you made by hand (" + MANUAL_PREFIX + "...). The next weekly backup is made the first night there is room. The app never deletes your data.";
        if (c.weeklyNeed > 0)
            return "No weekly backup could be made yet: it needs about " + size(c.weeklyNeed) + " free and " + size(Math.max(0L, c.free)) + " is free. Delete any full zips you made by hand ("
                    + MANUAL_PREFIX + "...) in Files > Download > " + c.root + " > zip after copying them off the phone, or free space on the phone outside this app. The app never deletes your data.";
        if (!lowSpace(c.free)) return "";
        return "Space is low: " + size(c.free) + " free. " + WEEKLY_WHY + " The one safe step: share this week's backup off the phone (Share this week's backup), check it arrived, "
                + "then delete the full zips you made by hand (" + MANUAL_PREFIX + "...) yourself in Files > Download > " + c.root + " > zip. The app never deletes your data; it packs old files every night.";
    }
    /** Android 9 or older (review S 12). */
    static final String NO_OUTSIDE = "On this phone (Android 9 or older) the app cannot write outside its own folder: the archive copies and the backup zips stay inside it, so removing the app removes them. Copy the weekly backup off the phone.";
    static final String T_AUTO = "KEEPING YOUR DATA (AUTOMATIC)";
    static String autoText(String time, String root) {
        return "Every night at " + time + ", with the daily backup:\n"
                + "· files older than " + AUTO_DAYS + " days (H10 ECG and accelerometer, raw history, app logs, reconstructed waveforms, unknown frames) are packed into date zips. "
                + "Each file is read back and checked (size and CRC32) in the zip and in its copy in Download/" + root + "/archive before the original is removed. Nothing is lost: Put archived files back unpacks them.\n"
                + "· once a week a full backup zip (database, settings and every file, the archive too) is made in Download/" + root + "/zip and checked. " + WEEKLY_WHY + "\n"
                + "A reading's H10 ECG and accelerometer files and its day's unknown-frames file stay unpacked, and so do the H10 R-R and H10 log files (the nights read them). The Full pull, the Pro report, stored readings and the exports read packed files themselves. "
                + "The database is never trimmed: every second the strap recorded stays.";
    }
    static String lastArchiveLine(Card c, TimeZone tz) {
        if (c.archMs <= 0) return "Last automatic archive:  none yet";
        return "Last automatic archive:  " + when(c.archMs, tz) + (c.archNote.isEmpty() ? "" : "  ·  " + c.archNote);
    }
    static String weeklyLine(Card c, TimeZone tz) {
        String s = c.weeklyMs <= 0 ? "Last weekly backup:  none yet" : "Last weekly backup:  " + when(c.weeklyMs, tz) + "  ·  " + c.weeklyName + ", " + size(c.weeklyBytes) + (c.weeklyChecked ? ", checked" : ", NOT checked");
        if (!c.weeklyNote.isEmpty()) s += "\n" + c.weeklyNote;
        return s;
    }
    static String nextWeeklyLine(Card c, TimeZone tz) {
        if (c.nextNightMs <= 0) return "";
        long due = c.weeklyMs <= 0 ? c.nextNightMs : runAtOrAfter(Math.max(c.nextNightMs, c.weeklyMs + WEEK_MS - 12L * 3600000L), c.runHour, c.runMinute, tz);
        return "Next weekly backup:  " + when(due, tz) + " (with the night's run)";
    }
    /** The first daily run (hour:minute, phone zone) at or after ms. */
    static long runAtOrAfter(long ms, int hour, int minute, TimeZone tz) {
        java.util.Calendar k = java.util.Calendar.getInstance(tz, Locale.UK); k.setTimeInMillis(ms);
        k.set(java.util.Calendar.HOUR_OF_DAY, hour); k.set(java.util.Calendar.MINUTE, minute); k.set(java.util.Calendar.SECOND, 0); k.set(java.util.Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() < ms) k.add(java.util.Calendar.DAY_OF_MONTH, 1);
        return k.getTimeInMillis();
    }
    static final String T_SHARE = "COPY THIS WEEK'S BACKUP OFF THE PHONE";
    static String shareText(Card c, TimeZone tz) {
        if (c.weeklyGone && c.copyName.isEmpty()) return c.weeklyName + " is no longer in Download/" + c.root + "/zip: it was moved or deleted. If you moved it, keep that copy. The next weekly backup is made as usual.\n" + WEEKLY_WHY;      // 0.155.0 ZIPMOVED
        String name = c.copyName.isEmpty() ? c.weeklyName : c.copyName; long bytes = c.copyName.isEmpty() ? c.weeklyBytes : c.copyBytes;
        StringBuilder s = new StringBuilder();
        if (name.isEmpty()) s.append("No weekly backup zip yet. The first one is made tonight; then copy it to Google Drive, a computer or another place you trust.");
        else if (shareDue(name, c.shareName)) s.append(name).append(" (").append(size(bytes)).append(") is on this phone only. Copy it to Google Drive, a computer or another place you trust: Share, then pick where it goes.");
        else s.append(name).append(" (").append(size(bytes)).append(") was sent with the share sheet. Next week's zip will ask again.");
        s.append('\n').append(WEEKLY_WHY).append('\n');
        if (c.shareMs <= 0) s.append("Last copy:  none yet.");
        else s.append("Last copy:  ").append(c.shareName).append(" sent to ").append(c.shareApp.isEmpty() ? "the app you picked" : c.shareApp).append(" on ").append(when(c.shareMs, tz)).append('.');
        s.append(" The app cannot check that a copy arrived: look for it there (Drive, the computer) before you delete anything.");
        return s.toString();
    }
    /** The weekly notification's text. */
    static String notifyText(String name, long bytes) { return name + " (" + size(bytes) + ") is ready and checked. Tap to copy it off the phone: pick Google Drive, a computer or another place you trust."; }
    static final String N_TITLE = "Copy this week's backup off the phone";
}
