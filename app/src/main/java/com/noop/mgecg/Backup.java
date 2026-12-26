package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S): finish() says whether MediaStore finished the item (update() == 1); snapshotBefore() also snapshots the
//   settings (prefs_before_restore_<stamp>.zip, kept for good like the database one) and reads both back (the database gz unpacked: same length and CRC32 as the
//   copy it came from; the settings zip: every entry whole); either failing = null = no restore.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) every night's run ends with SafeKeep.nightly (pack files older than 3 days into checked date zips with a checked copy in
//   Download/MGbackup/archive; once a week a checked full backup zip in Download/MGbackup/zip). The alarm is set and the run starts even when the daily backup is switched
//   off (then only the safe keeping runs). The files mirror leaves out files/archive/MG_archive_*.zip (each has its own checked copy in Download/MGbackup/archive).
//   snapshotBefore(): a checked database snapshot taken right before a restore replaces the database. The snapshot rotation (newest N kept) is unchanged.
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): the copy check counts r18 and reads its first and last second as three sub-queries, as EXPORTFIX did elsewhere (same values;
//   the one select decoded every row: 283 ms against 102 ms on the 3.95 M-row bench file). It reads the temporary copy, never the live database. Nothing else changed.
// FILE VERSION 0.16.0 (27 Oct): the daily backup of all app data. Research only.

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Every day at the time you choose (03:30 unless changed) the app copies ALL its data into Download/MGbackup, which survives an uninstall:
 *   db/daylog_<date>_<time>.db.gz   a consistent snapshot of the day-log database (every second, event, night and export record), compressed
 *   prefs/prefs_<date>_<time>.zip   the app's settings (including the ECG history list)
 *   files/                          a mirror of every file in the app's own folder (history captures, ECG reports and strips, logs, H10 files),
 *                                   only what is new or changed since the last backup; nothing is ever deleted from the mirror
 * Database and settings snapshots are kept for the chosen number of days; the mirror is kept for good.
 * The alarm is exact (Android 11 needs no permission), survives a restart and an app update, and a backup missed because the phone was off
 * runs as soon as the app is opened or the phone is back. The copy itself runs in a foreground service so Android does not end it half way.
 * The pure parts (times, what to copy, what to prune) are tested off the phone.
 */
final class Backup {
    private Backup() {}

    static final String ROOT = "MGbackup" + CopyB.SFX;      // 0.70.0: copy B writes MGbackupB
    static final String ACTION_RUN = "com.noop.mgecg.BACKUP_RUN";
    static final int[] KEEP_CHOICES = {3, 7, 14, 30};
    private static final String PREFS = "backup";
    private static final int REQ = 7301;
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

    interface Listener { void on(String s); }

    static final class Result {
        boolean ok;
        String message = "";
        long dbBytes, dbSeconds, dbFirst, dbLast;
        int filesNew, filesUpdated, filesSkipped, fileErrors;
        long bytesCopied;
        int pruned;
        double secs;
        String keep = "";      // 0.129.0: SafeKeep.nightly's line
    }

    // ================================================================ pure parts

    /** The next run strictly after now (at least 30 s ahead) at hour:minute local time. DST safe: the calendar does the arithmetic. */
    static long nextRun(long nowMs, int hour, int minute, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(nowMs);
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, minute); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= nowMs + 30000L) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** The most recent scheduled moment at or before now. */
    static long lastScheduled(long nowMs, int hour, int minute, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(nowMs);
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, minute); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() > nowMs) c.add(Calendar.DAY_OF_MONTH, -1);
        return c.getTimeInMillis();
    }

    /** A scheduled backup was missed: the last scheduled moment is 10 minutes or more ago, nothing succeeded since, and the last try was 3 hours or more ago. */
    static boolean due(long nowMs, long lastOkMs, long lastTryMs, int hour, int minute, TimeZone tz) {
        long prev = lastScheduled(nowMs, hour, minute, tz);
        return lastOkMs < prev && nowMs >= prev + 10L * 60L * 1000L && nowMs - lastTryMs >= 3L * 3600L * 1000L;
    }

    /** Copy a file when it is not in the mirror yet or its size or modified time changed. */
    static boolean needsCopy(boolean known, long oldSize, long oldMtime, long size, long mtime) {
        return !known || size != oldSize || mtime != oldMtime;
    }

    /** Files that must not be mirrored: the app's own export and backup folders, temporary files, and anything touched in the last minute (still being written). */
    static boolean skip(String rel, long mtime, long nowMs) {
        String top = rel.indexOf('/') > 0 ? rel.substring(0, rel.indexOf('/')) : "";
        if (top.equals(ExportCatalog.ROOT) || top.equals(ROOT) || top.equals("export") || top.equals("cache")) return true;
        if (top.equals(ArchiveRead.DIR) && rel.startsWith(ArchiveRead.DIR + "/" + KeepRules.ZIP_PREFIX) && rel.endsWith(".zip")) return true;      // 0.129.0: own checked copy in <ROOT>/archive (SafeKeep)
        String l = rel.toLowerCase(Locale.UK);
        if (l.endsWith(".tmp") || l.endsWith(".part") || l.endsWith("-journal") || l.endsWith("-wal") || l.endsWith("-shm")) return true;
        return nowMs - mtime < 60000L;
    }

    /** Names carry a sortable date; keep the newest `keep`, return the rest. */
    static List<String> toDelete(List<String> names, int keep) {
        List<String> s = new ArrayList<String>(names);
        Collections.sort(s, Collections.reverseOrder());
        if (keep < 1) keep = 1;
        return s.size() <= keep ? new ArrayList<String>() : new ArrayList<String>(s.subList(keep, s.size()));
    }

    static String stamp(long ms) { return new SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.UK).format(new Date(ms)); }

    static String mime(String name) {
        String n = name.toLowerCase(Locale.UK);
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".txt") || n.endsWith(".log")) return "text/plain";
        if (n.endsWith(".csv")) return "text/csv";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".zip")) return "application/zip";
        if (n.endsWith(".gz")) return "application/gzip";
        return "application/octet-stream";
    }

    static String sizeText(long b) {
        if (b < 1024) return b + " B";
        if (b < 1048576L) return String.format(Locale.UK, "%.0f KB", b / 1024.0);
        if (b < 1073741824L) return String.format(Locale.UK, "%.1f MB", b / 1048576.0);
        return String.format(Locale.UK, "%.2f GB", b / 1073741824.0);
    }

    // ================================================================ settings

    static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static boolean enabled(Context c) { return p(c).getBoolean("on", true); }
    static int hour(Context c) { return p(c).getInt("hour", 3); }
    static int minute(Context c) { return p(c).getInt("minute", 30); }
    static int keep(Context c) { return p(c).getInt("keep", 7); }
    static boolean running() { return RUNNING.get(); }

    static void setEnabled(Context c, boolean on) { p(c).edit().putBoolean("on", on).apply(); schedule(c); }
    static void setTime(Context c, int h, int m) { p(c).edit().putInt("hour", h).putInt("minute", m).apply(); schedule(c); }
    static void setKeep(Context c, int days) { p(c).edit().putInt("keep", days).apply(); }

    static String timeText(Context c) { return String.format(Locale.UK, "%02d:%02d", hour(c), minute(c)); }

    // ================================================================ scheduling

    private static PendingIntent pending(Context c, int flags) {
        Intent i = new Intent(c.getApplicationContext(), BackupReceiver.class).setAction(ACTION_RUN);
        return PendingIntent.getBroadcast(c.getApplicationContext(), REQ, i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Sets (or cancels) the one alarm for the next run. Safe to call as often as you like. */
    static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getApplicationContext().getSystemService(Context.ALARM_SERVICE);
            PendingIntent pi = pending(c, PendingIntent.FLAG_UPDATE_CURRENT);
            if (am == null || pi == null) return;
            // 0.129.0: the alarm stays set when the daily backup is off: the night's safe keeping (archive, weekly zip) runs from it
            long at = nextRun(System.currentTimeMillis(), hour(c), minute(c), TimeZone.getDefault());
            try {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } catch (SecurityException se) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
            p(c).edit().putLong("next_ms", at).apply();
        } catch (Throwable t) {
            try { DayLog.addEventAsync(c, "backup", "schedule failed: " + t); } catch (Throwable ignored) { }      // 0.135.0 (STABILITY): reachable from the main thread (onResume > DayLogService > Backup.ensure, receivers): the insert goes to daylog-bg
        }
    }

    /** Called whenever the app opens, restarts or is updated: make sure the alarm exists, and run a missed backup. */
    static void ensure(Context c) {
        try {
            SafeKeep.migrate(c);                                                                     // 0.129.0: the removed options' settings are reset once
            SharedPreferences pr = p(c);
            if (pending(c, PendingIntent.FLAG_NO_CREATE) == null || pr.getLong("next_ms", 0L) < System.currentTimeMillis()) schedule(c);
            if (!running() && due(System.currentTimeMillis(), pr.getLong("ok_ms", 0L), pr.getLong("try_ms", 0L), hour(c), minute(c), TimeZone.getDefault())) startNow(c, "catch-up");
        } catch (Throwable ignored) { }
    }

    /** Starts a backup in the foreground service (the screen, the alarm and the catch-up all use this). */
    static void startNow(Context c, String why) {
        try {
            Context a = c.getApplicationContext();
            if (running()) return;
            p(a).edit().putLong("try_ms", System.currentTimeMillis()).apply();
            Intent i = new Intent(a, BackupService.class).putExtra("why", why);
            if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(i); else a.startService(i);
        } catch (Throwable t) {
            try { DayLog.addEventAsync(c, "backup", "could not start: " + t); } catch (Throwable ignored) { }      // 0.135.0 (STABILITY): reachable from the main thread (catch-up start from onResume, receivers): the insert goes to daylog-bg
        }
    }

    // ================================================================ the backup

    private static void say(Listener l, String s) { if (l != null) { try { l.on(s); } catch (Throwable ignored) { } } }

    static Result run(Context ctx, String why, Listener l) {
        final Context c = ctx.getApplicationContext();
        Result r = new Result();
        if (!RUNNING.compareAndSet(false, true)) { r.message = "A backup is already running."; return r; }
        long t0 = System.currentTimeMillis();
        p(c).edit().putLong("try_ms", t0).putBoolean("running", true).apply();
        boolean full = enabled(c) || "manual".equals(why);                                          // 0.129.0: off = only the safe keeping below
        try {
          try {
            if (full) {
            String stamp = stamp(t0);
            say(l, "Copying the database\u2026");
            // was: snapshotDb(c, stamp, r);      // 0.155.0 SPACECHECK (was)
            Exception db155 = null; try { snapshotDb(c, stamp, r); } catch (Exception e) { db155 = e; }      // no room for the database copy: the settings and the new files are still copied, then it is said      // 0.155.0 SPACECHECK
            say(l, "Copying the settings\u2026");
            snapshotPrefs(c, stamp);
            say(l, "Copying new files\u2026");
            mirrorFiles(c, r, l);
            if (db155 != null) throw db155;      // before the tidying: no old copy goes when the new one was not made      // 0.155.0 SPACECHECK
            say(l, "Tidying old snapshots\u2026");
            // was: r.pruned = prune(c, keep(c));      // 0.155.0 KEEPDB (was)
            r.pruned = KeepDb.open(c) ? 0 : prune(c, keep(c));      // 0.155.0 KEEPDB
            }
            r.ok = true;
          } catch (Throwable t) {
            r.ok = false;
            r.message = "Backup stopped: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
          }
            say(l, "Safe keeping: packing old files and the weekly zip\u2026");                       // 0.129.0: runs whether the copy above worked or not
            try { r.keep = SafeKeep.nightly(c, l); } catch (Throwable t) { r.keep = "safe keeping stopped: " + t; }
            if (!r.ok && r.keep.length() > 0) r.message += "; " + r.keep;
        } finally {
            r.secs = (System.currentTimeMillis() - t0) / 1000.0;
            if (r.ok && !full) r.message = "Daily backup is off; " + r.keep;
            else if (r.ok) {
                StringBuilder s = new StringBuilder();
                s.append("Database ").append(sizeText(r.dbBytes)).append(" (").append(String.format(Locale.UK, "%,d", r.dbSeconds)).append(" seconds of data");
                if (r.dbFirst > 0) s.append(", ").append(new SimpleDateFormat("d MMM", Locale.UK).format(new Date(r.dbFirst * 1000L))).append(" to ").append(new SimpleDateFormat("d MMM", Locale.UK).format(new Date(r.dbLast * 1000L)));
                s.append("), ");
                s.append(r.filesNew + r.filesUpdated).append(" new or changed files (").append(sizeText(r.bytesCopied)).append("), ").append(r.filesSkipped).append(" already backed up");
                if (r.fileErrors > 0) s.append(", ").append(r.fileErrors).append(" files could not be copied");
                s.append(", ").append(String.format(Locale.UK, "%.0f", r.secs)).append(" s");
                if (r.keep.length() > 0) s.append("; ").append(r.keep);
                r.message = s.toString();
            }
            SharedPreferences.Editor ed = p(c).edit().putBoolean("running", false).putString("msg", r.message).putBoolean("last_ok", r.ok);
            if (r.ok) ed.putLong("ok_ms", System.currentTimeMillis());
            ed.apply();
            try { DayLog.addEvent(c, "backup", (r.ok ? "ok (" + why + "): " : "FAILED (" + why + "): ") + r.message); } catch (Throwable ignored) { }
            RUNNING.set(false);
        }
        return r;
    }

    private static void snapshotDb(Context c, String stamp, Result r) throws Exception { snapshotDb(c, stamp, r, false); }
    /** check: the gz is read back from MediaStore, unpacked, and must give the same length and CRC32 as the database copy; MediaStore must have finished it. */
    private static void snapshotDb(Context c, String stamp, Result r, boolean check) throws Exception {
        File tmp = new File(c.getCacheDir(), "bk_daylog.db");
        tmp.delete();
        // 0.155.0 SPACECHECK begin
        long need155 = 2L * ActivityStore.dbBytes(c) + 16L * KeepRules.MB, free155 = SafeKeep.free(c);
        if (free155 >= 0 && free155 < need155) throw new Exception("not enough free space for the database copy: it needs about " + (need155 >> 20) + " MB and " + (free155 >> 20) + " MB is free");
        boolean ok155 = false; Uri[] made155 = { null };
        try {
        // 0.155.0 SPACECHECK end
        SQLiteDatabase d = DayLog.db(c);
        try {
            d.execSQL("VACUUM INTO '" + tmp.getAbsolutePath().replace("'", "''") + "'");
        } catch (Throwable t) {                                          // older SQLite: fold the journal in and copy the file
            copyLiveDb(c, d, tmp);                                       // 0.135.0 (STABILITY): the checkpoint, then daylog.db AND a non-empty daylog.db-wal, folded into one file
        }
        try {                                                            // prove the copy opens, and say what is in it
            // was: SQLiteDatabase s = SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);      // 0.155.0 KEEPDB (was)
            SQLiteDatabase s = SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY, KeepDb.CHECK);      // 0.155.0 KEEPDB
            try {
                Cursor q = s.rawQuery("SELECT (SELECT COUNT(*) FROM r18), (SELECT IFNULL(MIN(ts), 0) FROM r18), (SELECT IFNULL(MAX(ts), 0) FROM r18)", null);      // REV123: three sub-queries (one select with all three decodes every row)
                try { if (q.moveToFirst()) { r.dbSeconds = q.getLong(0); r.dbFirst = q.getLong(1); r.dbLast = q.getLong(2); } } finally { q.close(); }
            } finally { s.close(); }
        } catch (Throwable t) {
            tmp.delete();
            throw new Exception("the database copy did not open: " + t.getMessage());
        }
        Uri u = create(c, "db", "daylog_" + stamp + ".db.gz", "application/gzip");
        made155[0] = u;      // 0.155.0 SPACECHECK
        OutputStream os = new GZIPOutputStream(open(c, u, true), 65536);
        InputStream in = new FileInputStream(tmp);
        try { pump(in, os); } finally { in.close(); os.close(); }
        boolean done = finish(c, u);
        r.dbBytes = sizeOf(c, u);
        if (check) {
            long want = ArchiveRead.crcOf(tmp), wantLen = tmp.length(), got = -1, gotLen = 0;
            try { InputStream back = new java.util.zip.GZIPInputStream(SafeKeep.openIn(c, u), 65536); java.util.zip.CRC32 k = new java.util.zip.CRC32(); byte[] b = new byte[65536]; int n;
                try { while ((n = back.read(b)) > 0) { k.update(b, 0, n); gotLen += n; } } finally { back.close(); } got = k.getValue(); } catch (Throwable ignored) { }
            if (!done || got != want || gotLen != wantLen) { tmp.delete(); throw new Exception("the database snapshot did not read back the same"); }
        }
        tmp.delete();
        // 0.155.0 SPACECHECK begin
        ok155 = true;
        } finally { if (!ok155) { SafeKeep.dropTemp(tmp); if (made155[0] != null) SafeKeep.dropPending(c, made155[0]); } }      // a copy cut off by a full phone goes at once: before, it kept the phone full until the next night
        // 0.155.0 SPACECHECK end
    }

    /** 0.129.0: right before a restore replaces the database: a snapshot of the database on this phone, checked (it opens and counts its seconds), in
     *  <ROOT>/db/daylog_before_restore_<stamp>.db.gz. Its name, or null when it could not be made (then the restore does not replace the database). */
    static String snapshotBefore(Context c) {
        try {
            String st = "before_restore_" + stamp(System.currentTimeMillis());
            snapshotDb(c, st, new Result(), true);
            int[] n = new int[1]; Uri pu = snapshotPrefs(c, st, n);                                        // review S (2): the settings too
            if (pu != null && !(n[0] > 0 && SafeKeep.countWhole(SafeKeep.openIn(c, pu)) == n[0])) return null;
            return "daylog_" + st + ".db.gz";
        } catch (Throwable t) { return null; }
    }

    private static void snapshotPrefs(Context c, String stamp) throws Exception { snapshotPrefs(c, stamp, null); }
    /** written[0] = settings files written; returns the zip's address (null when there are no settings), or throws when MediaStore did not finish it. */
    private static Uri snapshotPrefs(Context c, String stamp, int[] written) throws Exception {
        File dir = new File(c.getApplicationInfo().dataDir, "shared_prefs");
        File[] fs = dir.listFiles();
        if (fs == null || fs.length == 0) return null;
        Uri u = create(c, "prefs", "prefs_" + stamp + ".zip", "application/zip");
        ZipOutputStream z = new ZipOutputStream(open(c, u, true));
        try {
            for (File f : fs) {
                if (!f.isFile() || !f.getName().endsWith(".xml")) continue;
                z.putNextEntry(new ZipEntry(f.getName()));
                InputStream in = new FileInputStream(f);
                try { pump(in, z); } finally { in.close(); }
                z.closeEntry();
                if (written != null) written[0]++;
            }
        } finally { z.close(); }
        if (!finish(c, u) && written != null) throw new Exception("MediaStore did not finish the settings snapshot");
        return u;
    }

    private static void mirrorFiles(Context c, Result r, Listener l) {
        File root = c.getExternalFilesDir(null);
        if (root == null) return;
        SQLiteDatabase d = DayLog.db(c);
        d.execSQL("CREATE TABLE IF NOT EXISTS backup_files (path TEXT PRIMARY KEY, size INTEGER, mtime INTEGER, uri TEXT)");
        Map<String, String[]> idx = new HashMap<String, String[]>();
        SafeKeep.privateCopy(c, true);      // 0.155.0 PRIVATEKEEP
        Cursor q = d.rawQuery("SELECT path, size, mtime, uri FROM backup_files", null);
        try { while (q.moveToNext()) idx.put(q.getString(0), new String[] {String.valueOf(q.getLong(1)), String.valueOf(q.getLong(2)), q.getString(3)}); } finally { q.close(); }
        List<File> all = new ArrayList<File>();
        walk(root, all, 0);
        long now = System.currentTimeMillis();
        int n = 0;
        for (File f : all) {
            n++;
            String rel = rel(root, f);
            if (skip(rel, f.lastModified(), now)) continue;
            String[] old = idx.get(rel);
            boolean known = old != null;
            if (!needsCopy(known, known ? Long.parseLong(old[0]) : 0L, known ? Long.parseLong(old[1]) : 0L, f.length(), f.lastModified())) { r.filesSkipped++; continue; }
            { long fr155 = SafeKeep.free(c); if (fr155 >= 0 && fr155 - f.length() < 16L * KeepRules.MB) { r.fileErrors++; continue; } }      // a good copy is not opened for writing when the new one cannot fit      // 0.155.0 SPACECHECK
            if (n % 25 == 0) say(l, "Copying files\u2026 " + n + " of " + all.size());
            try {
                Uri u = null;
                if (known && old[2] != null) {
                    try { u = Uri.parse(old[2]); OutputStream t = open(c, u, true); InputStream in = new FileInputStream(f); try { pump(in, t); } finally { in.close(); t.close(); } finish(c, u); }
                    catch (Throwable gone) { u = null; }                 // the copy was deleted by hand: make it again
                }
                if (u == null) {
                    String sub = "files" + (rel.indexOf('/') > 0 ? "/" + rel.substring(0, rel.lastIndexOf('/')) : "");
                    u = create(c, sub, f.getName(), mime(f.getName()));
                    OutputStream t = open(c, u, true);
                    InputStream in = new FileInputStream(f);
                    try { pump(in, t); } finally { in.close(); t.close(); }
                    finish(c, u);
                }
                ContentValues v = new ContentValues();
                v.put("path", rel); v.put("size", f.length()); v.put("mtime", f.lastModified()); v.put("uri", u.toString());
                d.insertWithOnConflict("backup_files", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                if (known) r.filesUpdated++; else r.filesNew++;
                r.bytesCopied += f.length();
            } catch (Throwable t) {
                r.fileErrors++;
            }
        }
    }

    private static void walk(File dir, List<File> out, int depth) {
        File[] fs = dir.listFiles();
        if (fs == null || depth > 4) return;
        for (File f : fs) { if (f.isDirectory()) walk(f, out, depth + 1); else out.add(f); }
    }

    private static String rel(File root, File f) {
        String a = root.getAbsolutePath(), b = f.getAbsolutePath();
        return b.startsWith(a) ? b.substring(a.length()).replaceFirst("^/", "") : f.getName();
    }

    /** Keeps the newest `keep` database and settings snapshots. */
    /** 0.36.0: prune the database and settings snapshots to the chosen number now. */
    static int pruneNow(Context c) { return prune(c, keep(c)); }

    private static int prune(Context c, int keep) {
        int n = 0;
        n += pruneSub(c, "db", keep);
        n += pruneSub(c, "prefs", keep);
        return n;
    }

    private static int pruneSub(Context c, String sub, int keep) {
        int deleted = 0;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver();
                Map<String, Long> ids = new HashMap<String, Long>();
                Cursor q = cr.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME},
                        MediaStore.MediaColumns.RELATIVE_PATH + "=?", new String[] {"Download/" + ROOT + "/" + sub + "/"}, null);
                try { while (q != null && q.moveToNext()) ids.put(q.getString(1), q.getLong(0)); } finally { if (q != null) q.close(); }
                List<String> rotating = new ArrayList<String>(); for (String nm : ids.keySet()) if (!nm.contains("before_restore")) rotating.add(nm);      // 0.129.0: a snapshot taken before a restore is kept for good
                for (String name : toDelete(rotating, keep)) {
                    deleted += cr.delete(ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ids.get(name)), null, null);
                }
            } else {
                File dir = new File(c.getExternalFilesDir(null), ROOT + "/" + sub);
                String[] names = dir.list();
                List<String> rotating = new ArrayList<String>(); if (names != null) for (String nm : names) if (!nm.contains("before_restore")) rotating.add(nm);
                for (String name : toDelete(rotating, keep)) if (new File(dir, name).delete()) deleted++;
            }
        } catch (Throwable ignored) { }
        return deleted;
    }

    // ================================================================ files (Android)

    /** Download/MGbackup/<sub>/<name> through MediaStore (survives an uninstall); the app's own folder before Android 10. */
    static Uri create(Context c, String sub, String name, String mime) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ROOT + "/" + sub + "/");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (u == null) throw new Exception("could not create " + name);
            return u;
        }
        File dir = new File(c.getExternalFilesDir(null), ROOT + "/" + sub);
        dir.mkdirs();
        return Uri.fromFile(new File(dir, name));
    }

    static OutputStream open(Context c, Uri u, boolean truncate) throws Exception {
        if ("file".equals(u.getScheme())) return new FileOutputStream(new File(u.getPath()), false);
        OutputStream os = c.getContentResolver().openOutputStream(u, truncate ? "wt" : "w");
        if (os == null) throw new Exception("could not open " + u);
        return os;
    }

    /** Clears IS_PENDING. 0.129.0 (review S 3): true only when MediaStore says it did (update() == 1; a file address needs nothing); a pending item is purged after 7 days. */
    static boolean finish(Context c, Uri u) {
        if (!"content".equals(u.getScheme()) || Build.VERSION.SDK_INT < 29) return true;
        ContentValues done = new ContentValues();
        done.put(MediaStore.MediaColumns.IS_PENDING, 0);
        try { return c.getContentResolver().update(u, done, null, null) == 1; } catch (Throwable ignored) { return false; }
    }

    static long sizeOf(Context c, Uri u) {
        try {
            if ("file".equals(u.getScheme())) return new File(u.getPath()).length();
            Cursor q = c.getContentResolver().query(u, new String[] {MediaStore.MediaColumns.SIZE}, null, null, null);
            try { if (q != null && q.moveToFirst()) return q.getLong(0); } finally { if (q != null) q.close(); }
        } catch (Throwable ignored) { }
        return 0L;
    }

    /** 0.135.0 (STABILITY): the copy of the live database where VACUUM INTO fails (SQLite older than 3.27: Android 10 and older; used by snapshotDb here and by
     *  SafeKeep.makeFullZip). The database is in WAL mode now, so a checkpoint that could not finish (a reader still open) leaves commits in daylog.db-wal that a copy
     *  of daylog.db alone would miss. Steps: (1) PRAGMA wal_checkpoint(TRUNCATE), as before; (2) a stale tmp + "-wal" / "-shm" of a stopped earlier run is removed
     *  (SQLite would read it as the copy's journal); (3) holding the primary connection (BEGIN IMMEDIATE: every commit and checkpoint of the app runs on it, so neither
     *  file can change while the two are copied; readers go on), daylog.db is copied to tmp and, when daylog.db-wal is there and not empty, it is copied next to it
     *  as tmp + "-wal"; (4) the copy is opened alone and checkpointed, so tmp is one complete file (what the gz / zip carries); its journal must come out empty,
     *  else this throws (no incomplete snapshot is kept). The live database is only read. */
    static void copyLiveDb(Context c, SQLiteDatabase d, File tmp) throws Exception {
        try { Cursor q = d.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null); q.moveToFirst(); q.close(); } catch (Throwable ignored) { }
        File live = c.getDatabasePath("daylog.db"), wal = new File(live.getPath() + "-wal");
        File tmpWal = new File(tmp.getPath() + "-wal"), tmpShm = new File(tmp.getPath() + "-shm");
        SafeKeep.dropTemp(tmpWal); SafeKeep.dropTemp(tmpShm);
        d.beginTransactionNonExclusive();
        try {
            copy(live, tmp);
            if (wal.isFile() && wal.length() > 0) copy(wal, tmpWal);
        } finally { d.endTransaction(); }
        // was: SQLiteDatabase s = SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READWRITE);      // the copy alone: nothing else has it open      // 0.155.0 KEEPDB (was)
        SQLiteDatabase s = SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READWRITE, KeepDb.CHECK);      // the copy alone: nothing else has it open      // 0.155.0 KEEPDB
        try { Cursor q = s.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null); try { q.moveToFirst(); } finally { q.close(); } } finally { s.close(); }
        if (tmpWal.isFile() && tmpWal.length() > 0) throw new Exception("the database copy's journal could not be folded in");
        SafeKeep.dropTemp(tmpWal); SafeKeep.dropTemp(tmpShm);
    }

    private static void copy(File from, File to) throws Exception {
        InputStream in = new FileInputStream(from);
        OutputStream out = new FileOutputStream(to);
        try { pump(in, out); } finally { in.close(); out.close(); }
    }

    private static void pump(InputStream in, OutputStream out) throws Exception {
        byte[] b = new byte[65536];
        int k;
        while ((k = in.read(b)) > 0) out.write(b, 0, k);
    }

    // ================================================================ what the screens show

    static String statusText(Context c) {
        SharedPreferences pr = p(c);
        SimpleDateFormat f = new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK);
        StringBuilder s = new StringBuilder();
        if (running()) s.append("Backing up now\u2026\n");
        long ok = pr.getLong("ok_ms", 0L);
        if (ok > 0) s.append("Last good backup: ").append(f.format(new Date(ok))).append('\n');
        else s.append("No backup has finished yet.\n");
        String msg = pr.getString("msg", "");
        if (msg.length() > 0) s.append(pr.getBoolean("last_ok", true) ? "" : "Last try FAILED: ").append(msg).append('\n');
        long next = pr.getLong("next_ms", 0L);
        if (enabled(c) && next > 0) s.append("Next backup: ").append(f.format(new Date(next))).append('\n');
        else if (!enabled(c)) s.append("Daily backup is switched off. The night's safe keeping (old files packed into checked zips, the weekly backup zip) still runs at this time.\n");
        s.append("Folder: Download/").append(ROOT);
        return s.toString();
    }

    /** One line for the Strap data page. */
    static String shortStatus(Context c) {
        SharedPreferences pr = p(c);
        if (!enabled(c)) return "off";
        long ok = pr.getLong("ok_ms", 0L);
        if (running()) return "running";
        if (ok <= 0) return "none yet, next " + timeText(c);
        long ageH = (System.currentTimeMillis() - ok) / 3600000L;
        return (ageH < 1 ? "under 1 h ago" : ageH + " h ago") + ", next " + timeText(c);
    }
}
