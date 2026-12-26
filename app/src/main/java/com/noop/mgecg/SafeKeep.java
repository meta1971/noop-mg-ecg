package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S2): (R5) the weekly zip's size is the file's own (openFileDescriptor(u, "r").getStatSize()), not MediaStore's
//   SIZE column, which can lag (the weekly zip then failed every week).
// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S): (3) every copy outside the app must be finished by MediaStore (update() == 1) and equal the app's zip byte for byte
//   before anything is removed; the weekly and hand-made zips pass KeepRules.weeklyChecked (bytes read to the end = written = size, every entry whole); (4) an
//   export unpacks at most a third of the free space above 512 MB; (5) raw the day log has not read is never packed (no expiry), and a restore puts back packed raw
//   its day log has not read (putBackUnread); (8) a restore holds the safe-keeping lock (lockForRestore); (9) the newest ONE weekly zip is kept; an honest card when
//   the weekly zip cannot be made (weekly_need); (12) Android < 10 flagged on the card, and a remembered outside copy is looked for again each night.
// FILE VERSION 0.129.0 (10 Dec 2026): NEW (SAFEKEEP). Keeps every file the app ever wrote and makes room without losing any of it, every night from the daily backup
//   (Backup.run, in its foreground service): (1) files older than 3 days (KeepRules.select: never a file a reading or a night needs, never the newest or an open one)
//   are packed into date zips in files/archive; each zip is read back (size and CRC32 of every file), copied to Download/MGbackup/archive (outside the app, so an
//   uninstall cannot take it) and that copy is read back too; only then is the original removed (and its loose copy in Download/MGbackup/files, which the same check
//   covers). (2) Every archive zip gets a checked copy outside the app (zips made before 0.129.0 count when the daily mirror's copy in Download/MGbackup/files/archive
//   reads back the same). (3) Once a week a full backup zip (database, settings, every file) is made in Download/MGbackup/zip, read back, and a notification offers
//   the share sheet; the target he picks is noted (the app cannot see whether the copy arrived). The newest weekly zip is kept (review S 9): once a new one has read back
//   byte for byte, the older weekly zips are removed (KeepRules.weeklyToDrop: a newer full zip holds everything an older one does); zips made with 'Make a
//   full backup zip now' (MG_backup_full_*) are never touched. Put back unpacks every zip (each file checked) and removes only the app's zip once all its files are
//   back; the copy outside stays. Every delete of this class is in the six drop* methods (NoDeleteGuardTest).

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.StatFs;
import android.provider.MediaStore;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.locks.ReentrantLock;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class SafeKeep {
    private SafeKeep() {}

    static final String PREFS = "safekeep";
    static final String CHANNEL = "keep";
    static final int NOTE_ID = 4104, REQ_SHARE = 4105, REQ_NOTE = 4106;
    private static final ReentrantLock LOCK = new ReentrantLock();

    static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static File root(Context c) { return c.getExternalFilesDir(null); }
    static long free(Context c) { try { File r = root(c); return new StatFs((r != null ? r : c.getFilesDir()).getAbsolutePath()).getAvailableBytes(); } catch (Throwable t) { return -1L; } }
    static boolean busy() { return LOCK.isLocked(); }
    private static void say(Backup.Listener l, String s) { if (l != null) { try { l.on(s); } catch (Throwable ignored) { } } }
    static String size(long b) { return KeepRules.size(b); }

    // ================================================================ upgrade: the removed options leave nothing behind

    /** Once: the settings of the removed compaction and trims are reset (compaction on, its kept days, the nightly H10 ECG trim). Nothing reads them any more. */
    static void migrate(Context c) {
        try {
            SharedPreferences sp = p(c); if (sp.getInt("migrated", 0) >= 129) return;
            Context a = c.getApplicationContext();
            a.getSharedPreferences(ActivityStore.PREFS, Context.MODE_PRIVATE).edit().remove("auto_compact").remove("keep_days").remove("last_compact").apply();
            a.getSharedPreferences("storage", Context.MODE_PRIVATE).edit().remove("auto").remove("auto_last").remove("auto_note").apply();
            sp.edit().putInt("migrated", 129).apply();
            try { DayLog.addEvent(a, "storage", "0.129.0: compaction and the trims are gone (nothing is deleted any more); their settings were reset"); } catch (Throwable ignored) { }
        } catch (Throwable ignored) { }
    }

    // ================================================================ the night (from Backup.run)

    /** The nightly safe keeping: archive, outside copies, weekly zip. Returns one line for the backup's result. */
    static String nightly(Context c, Backup.Listener l) {
        migrate(c);
        if (!LOCK.tryLock()) return "safe keeping already running";
        StringBuilder s = new StringBuilder();
        try {
            ArchResult a = archiveLocked(c, KeepRules.AUTO_DAYS, KeepRules.RUN_BYTES, l);
            s.append("archive: ").append(a.summary());
            int copied = ensureOutsideLocked(c, l);
            if (copied > 0) s.append("; outside copies made: ").append(copied);
            int kept155 = KeepDb.copyOut(c); if (kept155 > 0) s.append("; copies of a damaged day log: ").append(kept155);      // 0.155.0 KEEPDB
            String w = weeklyLocked(c, l, false);
            if (!w.isEmpty()) s.append("; weekly: ").append(w);
        } catch (Throwable t) {
            s.append("safe keeping stopped: ").append(t);
        } finally { LOCK.unlock(); }
        return s.toString();
    }

    // ================================================================ (1) archive

    static final class ArchResult {
        int picked, moved, failed, zips, waiting; long inBytes, outBytes; String note = "";
        String summary() {
            if (picked == 0 && note.isEmpty()) return "nothing old enough to pack";
            String s = moved + " files, " + size(inBytes) + " packed into " + size(outBytes) + " (" + zips + (zips == 1 ? " zip" : " zips") + "), each checked twice";
            if (failed > 0) s += "; " + failed + " left in place";
            if (waiting > 0) s += "; " + waiting + " wait for the next night";
            return s + (note.isEmpty() ? "" : "; " + note);
        }
    }

    /** The same as the night's archive, now (Storage > Archive now). Null when safe keeping is already running. */
    static ArchResult archiveNow(Context c, Backup.Listener l) {
        if (!LOCK.tryLock()) return null;
        try { ArchResult r = archiveLocked(c, KeepRules.AUTO_DAYS, KeepRules.RUN_BYTES, l); ensureOutsideLocked(c, l); return r; } finally { LOCK.unlock(); }
    }

    private static ArchResult archiveLocked(Context c, int days, long runBytes, Backup.Listener l) {
        ArchResult res = new ArchResult();
        File root = root(c); if (root == null) { res.note = "no app folder"; return res; }
        File ad = new File(root, ArchiveRead.DIR); ad.mkdirs();
        File[] stale = ad.listFiles(); if (stale != null) for (File f : stale) if (f.isFile() && f.getName().startsWith(KeepRules.ZIP_PREFIX) && f.getName().endsWith(".zip.part")) dropTemp(f);      // a zip a stopped run left unfinished
        long nowMs = System.currentTimeMillis(); TimeZone tz = TimeZone.getDefault();
        File[] fs = root.listFiles(); if (fs == null) return res;
        List<KeepRules.FileInfo> all = new ArrayList<KeepRules.FileInfo>(); Map<String, File> byName = new HashMap<String, File>();
        for (File f : fs) if (f.isFile()) { all.add(new KeepRules.FileInfo(f.getName(), f.length(), f.lastModified())); byName.put(f.getName(), f); }
        SharedPreferences sp = p(c);
        Map<String, Long> hold = KeepRules.parseHold(sp.getString("held", ""), nowMs);
        Set<String> notReady = new HashSet<String>();                    // raw history the day log has not read yet (DayLog's ing_<name> = its size once read); review S (5): no expiry
        try { SharedPreferences dl = c.getApplicationContext().getSharedPreferences(DayLog.PREFS, Context.MODE_PRIVATE);
            for (KeepRules.FileInfo f : all) if (f.name.startsWith("historical_bin_") && f.name.endsWith(".bin") && dl.getLong("ing_" + f.name, -1L) != f.bytes) notReady.add(f.name);
        } catch (Throwable ignored) { }
        List<KeepRules.FileInfo> picked = KeepRules.select(all, nowMs, days, KeepRules.readingTimes(root), hold.keySet(), notReady, tz);
        res.picked = picked.size();
        List<KeepRules.Part> parts = KeepRules.parts(picked, KeepRules.PART_BYTES, runBytes, tz);
        res.waiting = picked.size(); for (KeepRules.Part pt : parts) res.waiting -= pt.files.size();
        String run = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(new Date(nowMs));
        Set<String> outOk = new HashSet<String>(sp.getStringSet("out_ok", new HashSet<String>()));
        List<String> gone = new ArrayList<String>();
        int done = 0;
        for (KeepRules.Part pt : parts) {
            long need = KeepRules.archiveNeed(pt.bytes);
            if (!KeepRules.roomFor(free(c), need)) { res.note = "stopped: the next zip needs about " + size(need) + " free and " + size(Math.max(0L, free(c))) + " is free"; res.waiting += countFrom(parts, done); break; }
            done++;
            File zf = new File(ad, KeepRules.zipName(pt.day, run, pt.k));
            say(l, "Packing " + pt.day + ": " + pt.files.size() + " files, " + size(pt.bytes) + "\u2026");
            final Uri[] made = new Uri[1];
            ArchiveRead.Packed pk = ArchiveRead.packChecked(zf, pt.files, byName, new ArchiveRead.Outside() {
                @Override public void copy(File z) throws IOException {
                    say(l, "Copying " + z.getName() + " to Download/" + Backup.ROOT + "/archive and reading it back\u2026");
                    made[0] = outsideCopy(c, z); if (made[0] == null) throw new IOException("no finished copy"); }
                @Override public InputStream open() throws IOException { InputStream in = made[0] == null ? null : openIn(c, made[0]); if (in == null) throw new IOException("cannot read the copy"); return in; } });
            if (!pk.zipKept) {                                                              // every original stays; an outside copy that failed its check goes
                if (made[0] != null) dropPending(c, made[0]);
                res.failed += pt.files.size(); res.note = pk.why + "; nothing was removed"; continue;
            }
            if (pk.removable.size() == pk.want.size()) outOk.add(zf.getName() + "|" + zf.length());      // else the next night makes a new outside copy
            for (String n : pk.removable) { File f = byName.get(n); if (f != null && dropVerified(f)) { res.moved++; gone.add(n); res.inBytes += pk.want.get(n)[0]; } else res.failed++; }
            res.failed += pt.files.size() - pk.removable.size();
            res.zips++; res.outBytes += zf.length();
        }
        sp.edit().putStringSet("out_ok", outOk).apply();
        dropMirrorCopies(c, gone);
        if (res.picked > 0 || !res.note.isEmpty()) sp.edit().putLong("arch_ms", nowMs).putString("arch_note", res.summary()).apply();
        try { if (res.picked > 0) DayLog.addEvent(c, "storage", "archive: " + res.summary()); } catch (Throwable ignored) { }
        return res;
    }

    private static int countFrom(List<KeepRules.Part> parts, int from) { int n = 0; for (int i = from; i < parts.size(); i++) n += parts.get(i).files.size(); return n; }

    /** = ArchiveRead.readBack. */
    static Map<String, long[]> readBack(InputStream raw) { return ArchiveRead.readBack(raw); }

    private static InputStream openFile(File f) { try { return new FileInputStream(f); } catch (Throwable t) { return null; } }
    static InputStream openIn(Context c, Uri u) { try { if ("file".equals(u.getScheme())) return new FileInputStream(new File(u.getPath())); return c.getContentResolver().openInputStream(u); } catch (Throwable t) { return null; } }

    /** A copy of the zip in Download/MGbackup/archive (through MediaStore; survives an uninstall). Null when it could not be written (an unfinished copy is dropped). */
    private static Uri outsideCopy(Context c, File zf) {
        Uri u = null;
        try {
            u = Backup.create(c, "archive", zf.getName(), "application/zip");
            OutputStream os = Backup.open(c, u, true); InputStream in = new FileInputStream(zf);
            try { byte[] b = new byte[65536]; int k; while ((k = in.read(b)) > 0) os.write(b, 0, k); } finally { in.close(); os.close(); }
            if (!Backup.finish(c, u)) throw new IOException("MediaStore did not finish the copy");      // review S (3): a pending copy is purged after 7 days
            return u;
        } catch (Throwable t) { if (u != null) dropPending(c, u); return null; }
    }

    // ================================================================ (2) every archive zip has a checked copy outside the app

    /** Outside copies by zip name: {uri, size}. Download/MGbackup/archive first; the daily mirror's Download/MGbackup/files/archive (zips made before 0.129.0) next. */
    static Map<String, Object[]> outsideList(Context c) {
        Map<String, Object[]> m = new HashMap<String, Object[]>();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                String a = "Download/" + Backup.ROOT + "/archive/", b = "Download/" + Backup.ROOT + "/files/archive/";
                Cursor q = c.getContentResolver().query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] { MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.RELATIVE_PATH },
                        MediaStore.MediaColumns.RELATIVE_PATH + " = ? OR " + MediaStore.MediaColumns.RELATIVE_PATH + " = ?", new String[] { a, b }, null);
                try { while (q != null && q.moveToNext()) { String n = q.getString(1); boolean main = a.equals(q.getString(3)); Object[] o = m.get(n);
                        if (o == null || (main && !Boolean.TRUE.equals(o[2]))) m.put(n, new Object[] { ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, q.getLong(0)), q.getLong(2), main }); } }
                finally { if (q != null) q.close(); }
            } else {
                for (String sub : new String[] { "files/archive", "archive" }) { File[] fs = new File(c.getExternalFilesDir(null), Backup.ROOT + "/" + sub).listFiles();
                    if (fs != null) for (File f : fs) m.put(f.getName(), new Object[] { Uri.fromFile(f), f.length(), sub.equals("archive") }); }
            }
        } catch (Throwable ignored) { }
        return m;
    }

    private static int ensureOutsideLocked(Context c, Backup.Listener l) {
        File root = root(c); if (root == null) return 0;
        List<File> zs = ArchiveRead.zips(root); if (zs.isEmpty()) return 0;
        SharedPreferences sp = p(c); Set<String> ok = new HashSet<String>(sp.getStringSet("out_ok", new HashSet<String>()));
        Map<String, Object[]> outside = outsideList(c); int made = 0;
        for (File z : zs) {
            String key = z.getName() + "|" + z.length(); Object[] o = outside.get(z.getName());
            boolean there = o != null && ((Long) o[1]) == z.length();
            if (ok.contains(key) && there) continue;                                                           // review S (12): only while the copy is still there
            ok.remove(key);
            boolean good = there && ArchiveRead.sameBytes(z, openIn(c, (Uri) o[0]));                          // review S (3): byte for byte
            if (!good) {
                if (!KeepRules.roomFor(free(c), z.length())) break;
                say(l, "Copying " + z.getName() + " to Download/" + Backup.ROOT + "/archive\u2026");
                Uri u = outsideCopy(c, z);
                if (u != null) { good = ArchiveRead.sameBytes(z, openIn(c, u)); if (good) made++; else dropPending(c, u); }
            }
            if (good) ok.add(key);
        }
        sp.edit().putStringSet("out_ok", ok).apply();
        return made;
    }

    // ================================================================ put back

    /** {put back, already there, app zips removed, problems, needed bytes when refused for space (else 0)}; null when safe keeping is running. Every file is checked after
     *  it is back (size and CRC32) and gets its own write time again; a file of the same name that differs is left as it is (both kept). A zip is removed from the app
     *  folder only when all its files are back; its copy in Download/MGbackup/archive stays. Files put back are not packed again for 14 days. */
    static long[] putBack(Context c, Backup.Listener say) {
        if (!LOCK.tryLock()) return null;
        try {
            File root = root(c); if (root == null) return new long[5];
            List<File> zs = ArchiveRead.zips(root); long need = 0;
            for (File z : zs) { try { for (ArchiveRead.Entry e : ArchiveRead.entries(z)) if (!new File(root, e.name).exists()) need += e.bytes; } catch (Throwable ignored) { } }
            if (!KeepRules.roomFor(free(c), KeepRules.putBackNeed(need))) return new long[] { 0, 0, 0, 0, KeepRules.putBackNeed(need) };
            long now = System.currentTimeMillis(); SharedPreferences sp = p(c);
            Map<String, Long> hold = KeepRules.parseHold(sp.getString("held", ""), now);
            long back = 0, already = 0, gone = 0, problems = 0;
            for (File z : zs) {
                boolean all = true;
                try {
                    for (ArchiveRead.Entry e : ArchiveRead.entries(z)) {
                        File t = new File(root, e.name);
                        if (t.exists()) { if (t.length() == e.bytes && crcOf(t) == e.crc) already++; else { problems++; all = false; } continue; }
                        if (ArchiveRead.extract(e, t) && t.length() == e.bytes && crcOf(t) == e.crc) { back++; hold.put(e.name, now); }
                        else { problems++; all = false; }
                    }
                } catch (Throwable t) { all = false; problems++; }
                if (all && dropRestoredZip(z)) gone++;
                say(say, "Put back " + back + " files…");
            }
            sp.edit().putString("held", KeepRules.formatHold(hold)).apply();
            try { DayLog.addEvent(c, "storage", "put back: " + back + " files, " + already + " already there, " + gone + " zips done, " + problems + " problems"); } catch (Throwable ignored) { }
            return new long[] { back, already, gone, problems, 0 };
        } finally { LOCK.unlock(); }
    }

    static long crcOf(File f) { return ArchiveRead.crcOf(f); }

    /** Review S (8): a restore holds the safe-keeping lock (no archive, put back or zip runs meanwhile). False when it is busy. */
    static boolean lockForRestore() { return LOCK.tryLock(); }
    static void unlockRestore() { try { if (LOCK.isHeldByCurrentThread()) LOCK.unlock(); } catch (Throwable ignored) { } }

    /** Review S (5): during a restore (lock held): packed raw history whose mark in the restored day log (marks, from the zip's daylog.xml) is missing or another size is
     *  put back (checked), so the restored day log reads it. Returns how many; the files stay unpacked until the day log has read them (notReady). */
    static int putBackUnread(Context c, Map<String, Long> marks) {
        File root = root(c); if (root == null || marks == null) return 0;
        Map<String, ArchiveRead.Entry> packed = new java.util.TreeMap<String, ArchiveRead.Entry>(); Map<String, Long> sizes = new java.util.TreeMap<String, Long>();
        for (File z : ArchiveRead.zips(root)) { try { for (ArchiveRead.Entry e : ArchiveRead.entries(z)) if (!new File(root, e.name).exists()) { packed.put(e.name, e); sizes.put(e.name, e.bytes); } } catch (Throwable ignored) { } }
        List<String> want = KeepRules.unreadRaw(sizes, marks); long need = 0; for (String n : want) need += packed.get(n).bytes;
        if (!KeepRules.roomFor(free(c), KeepRules.putBackNeed(need))) return -1;
        int n = 0; for (String name : want) { ArchiveRead.Entry e = packed.get(name); File t = new File(root, name); if (!t.exists() && ArchiveRead.extract(e, t) && t.length() == e.bytes && crcOf(t) == e.crc) n++; }
        return n;
    }

    // ================================================================ (3) weekly full backup zip

    static final class ZipResult { String name = "", error; Uri uri; int files, entries; long bytes; boolean checked; }

    /** 'Make a full backup zip now': MG_backup_full_<stamp>.zip, checked, NOT one of the weekly zips (never rotated; he deletes it). "" when made, else why not;
     *  null when safe keeping is running. */
    static String manualNow(Context c, Backup.Listener l) {
        if (!LOCK.tryLock()) return null;
        try {
            SharedPreferences sp = p(c); long now = System.currentTimeMillis();
            File root = root(c); long need = KeepRules.weeklyNeed(folderBytes(root, 0), ActivityStore.dbBytes(c)), fr = free(c);
            if (!KeepRules.roomFor(fr, need)) return "Not made: it needs about " + size(need) + " and " + size(Math.max(0L, fr)) + " is free (" + size(KeepRules.RESERVE) + " is always left free).";
            ZipResult r = makeFullZip(c, l, KeepRules.MANUAL_PREFIX);
            if (r.error != null || !r.checked) return "The zip failed: " + (r.error != null ? r.error : "it did not read back whole, so it was not kept") + ".";
            sp.edit().putLong("manual_ms", now).putString("manual_name", r.name).putString("manual_uri", r.uri.toString()).putLong("manual_bytes", r.bytes).apply();
            try { DayLog.addEvent(c, "storage", "full backup zip (by hand) " + r.name + ", " + size(r.bytes) + ", " + r.entries + " entries read back"); } catch (Throwable ignored) { }
            return "";
        } finally { LOCK.unlock(); }
    }

    private static String weeklyLocked(Context c, Backup.Listener l, boolean force) {
        SharedPreferences sp = p(c); long now = System.currentTimeMillis(); TimeZone tz = TimeZone.getDefault();
        if (!force && !KeepRules.weeklyDue(now, sp.getLong("weekly_ok_ms", 0L), sp.getLong("weekly_try_ms", 0L))) return "";
        sp.edit().putLong("weekly_try_ms", now).apply();
        File root = root(c); long files = folderBytes(root, 0), db = ActivityStore.dbBytes(c), need = KeepRules.weeklyNeed(files, db), fr = free(c);
        if (!KeepRules.roomFor(fr, need)) {
            long want = need + KeepRules.RESERVE;                                                     // the zip and the 512 MB always left free
            String note = "Weekly backup not made on " + KeepRules.when(now, tz) + ": it needs about " + size(want) + " free and " + size(Math.max(0L, fr)) + " is free.";
            sp.edit().putString("weekly_note", note).putLong("weekly_need", want).apply(); return note;
        }
        ZipResult r = makeFullZip(c, l, KeepRules.WEEKLY_PREFIX);
        if (r.error != null || !r.checked) {                                            // nothing older is removed: the zips there stay as they are
            String note = "Weekly backup failed on " + KeepRules.when(now, tz) + ": " + (r.error != null ? r.error : "the zip did not read back whole, so it was not kept") + ". It is tried again the next night.";
            sp.edit().putString("weekly_note", note).apply(); return note;
        }
        sp.edit().putLong("weekly_ok_ms", now).putString("weekly_name", r.name).putString("weekly_uri", r.uri.toString()).putLong("weekly_bytes", r.bytes)
                .putBoolean("weekly_checked", true).putString("weekly_note", "").putLong("weekly_need", 0L).apply();
        // was: int dropped = dropOlderWeekly(c, r.name, r.checked);                            // only the newest weekly zip stays (KeepRules.weeklyToDrop)      // 0.155.0 KEEPDB (was)
        int dropped = KeepDb.open(c) ? 0 : dropOlderWeekly(c, r.name, r.checked);                            // only the newest weekly zip stays (KeepRules.weeklyToDrop)      // 0.155.0 KEEPDB
        try { DayLog.addEvent(c, "storage", "weekly backup " + r.name + ", " + size(r.bytes) + ", " + r.entries + " entries read back; older weekly zips replaced: " + dropped); } catch (Throwable ignored) { }
        notifyWeekly(c, r);
        return "";
    }

    static long folderBytes(File d, int depth) { long n = 0; File[] fs = d == null || depth > 4 ? null : d.listFiles(); if (fs != null) for (File f : fs) n += f.isDirectory() ? (f.getName().equals(Backup.ROOT) ? 0 : folderBytes(f, depth + 1)) : f.length(); return n; }
    // 0.155.0 PRIVATEKEEP begin
    /** What he taught, marked and tested, the lead packets and the strap gains live in the app's private folder, which neither the daily mirror nor the zips read: a copy of them is kept in
     *  files/private, so both carry it. After a restore they go back (only what is missing). */
    static final String PRIV = "private";
    static boolean privKeep(String rel) { return (rel.startsWith("body_") || rel.startsWith("lead_packets/") || rel.startsWith("lab_board/") || rel.equals("lead_link_log.txt")) && !rel.endsWith(".new") && !rel.endsWith(".tmp") && !rel.endsWith(".part"); }
    static void privateCopy(Context c, boolean out) { try { File ext = root(c); if (ext != null) privateCopy(c.getFilesDir(), new File(ext, PRIV), out); } catch (Throwable ignored) { } }
    /** out true: in -> ext, new or changed files; false: ext -> in, only files that are not there. Written beside and renamed; returns how many were copied. */
    static int privateCopy(File in, File ext, boolean out) {
        File from = out ? in : ext, to = out ? ext : in; List<File> fs = new ArrayList<File>(); int n = 0; File[] top = from.listFiles(); if (top == null) return 0;
        for (File f : top) { if (f.isFile()) fs.add(f); else { File[] s = f.listFiles(); if (s != null) for (File x : s) if (x.isFile()) fs.add(x); } }
        for (File f : fs) try {
            String rel = f.getPath().substring(from.getPath().length() + 1).replace('\\', '/'); if (!privKeep(rel)) continue;
            File t = new File(to, rel); long len = f.length(), mt = f.lastModified(); if (t.exists() && (!out || (t.length() == len && t.lastModified() == mt))) continue;
            t.getParentFile().mkdirs(); File p = new File(t.getPath() + ".part");
            java.nio.file.Files.copy(f.toPath(), p.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            if (p.length() >= len && p.renameTo(t)) { t.setLastModified(mt); n++; }
        } catch (Throwable ignored) { }
        return n;
    }
    // 0.155.0 PRIVATEKEEP end

    /** Database (a consistent copy), settings and every file of the app folder in Download/MGbackup/zip/MG_backup_full_<stamp>.zip, then read back from there entry by
     *  entry (ZipInputStream checks every CRC). A zip that does not read back whole is dropped (unfinished output; everything it held is still in the app). */
    static ZipResult makeFullZip(Context c, final Backup.Listener l, String prefix) {
        ZipResult r = new ZipResult(); Uri u = null; File tmp = new File(c.getCacheDir(), "zip_daylog.db");
        try {
            File root = root(c); dropTemp(tmp);
            privateCopy(c, true);      // 0.155.0 PRIVATEKEEP
            say(l, "Copying the database for the backup zip…");
            SQLiteDatabase d = DayLog.db(c);
            try { d.execSQL("VACUUM INTO '" + tmp.getAbsolutePath().replace("'", "''") + "'"); }
            catch (Throwable t) { Backup.copyLiveDb(c, d, tmp); }      // 0.135.0 (STABILITY): older SQLite: the checkpoint, then daylog.db AND a non-empty daylog.db-wal, folded into one file (Backup.copyLiveDb)
            r.name = prefix + Backup.stamp(System.currentTimeMillis()) + ".zip";
            u = Backup.create(c, "zip", r.name, "application/zip"); OutputStream os = Backup.open(c, u, true);
            String manifest = "MG Heart backup zip\napp " + versionName(c) + "\ncreated " + new Date() + "\nfull: the database, the settings and every file of the app folder (the archive zips too)\n"
                    + "contents: db/daylog.db, prefs/*.xml, files/*\nrestore: Storage > Restore from a backup zip\n";
            int[] entries = new int[1]; final long[] written = new long[1];
            OutputStream counted = new java.io.FilterOutputStream(os) {
                @Override public void write(int b) throws IOException { out.write(b); written[0]++; }
                @Override public void write(byte[] b, int o, int n) throws IOException { out.write(b, o, n); written[0] += n; } };
            r.files = StorageScreen.writeZip(counted, root, tmp, new File(c.getApplicationInfo().dataDir, "shared_prefs"), true, manifest, new StorageScreen.Say() { @Override public void on(String s) { say(l, s); } }, entries);
            boolean finished = Backup.finish(c, u); dropTemp(tmp);
            r.uri = u; r.entries = entries[0];
            say(l, "Reading the backup zip back to its end to check it\u2026");
            long[] w = ArchiveRead.wholeCheck(openIn(c, u));                                   // review S (3): entries whole, bytes to the end
            long reported = statSize(c, u);                                                    // review S2 (R5): the file's own size, not MediaStore's SIZE column (which can lag)
            r.bytes = written[0];
            r.checked = KeepRules.weeklyChecked(finished, entries[0], (int) w[0], written[0], w[1], reported);
            if (!r.checked) { dropPending(c, u); r.uri = null; }
        } catch (Throwable t) {
            r.error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            dropTemp(tmp); if (u != null) dropPending(c, u); r.uri = null;
        }
        return r;
    }

    static int countWhole(InputStream raw) { return ArchiveRead.countWhole(raw); }

    /** The size of the file behind u as the file system has it (openFileDescriptor(u, "r").getStatSize(); a file address: its length); -1 when it cannot be read. */
    static long statSize(Context c, Uri u) {
        try {
            if ("file".equals(u.getScheme())) return new File(u.getPath()).length();
            android.os.ParcelFileDescriptor pfd = c.getContentResolver().openFileDescriptor(u, "r");
            if (pfd == null) return -1L;
            try { return pfd.getStatSize(); } finally { pfd.close(); }
        } catch (Throwable t) { return -1L; }
    }

    private static String versionName(Context c) { try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Throwable t) { return "?"; } }
    // 0.135.0 (STABILITY): copy(File, File) is gone: its one caller, the database copy where VACUUM INTO fails, now uses Backup.copyLiveDb (which also copies daylog.db-wal)

    // ================================================================ share: the Android share sheet, and what he picked

    // 0.155.0 ZIPMOVED begin
    /** The file behind a kept address is still there: he may have moved the zip to the SD card or deleted it. */
    static boolean there155(Context c, String uri) { return uri != null && !uri.isEmpty() && statSize(c, Uri.parse(uri)) > 0L; }
    // 0.155.0 ZIPMOVED end
    /** The share sheet for the newest checked full zip (this week's, or a newer one made by hand), or null when there is none (or before Android 10, where the zip has
     *  no shareable address). */
    static Intent shareIntent(Context c) {
        // was: SharedPreferences sp = p(c); boolean man = sp.getLong("manual_ms", 0L) > sp.getLong("weekly_ok_ms", 0L);      // 0.155.0 ZIPMOVED (was)
        SharedPreferences sp = p(c); boolean man = sp.getLong("manual_ms", 0L) > sp.getLong("weekly_ok_ms", 0L) && there155(c, sp.getString("manual_uri", ""));      // 0.155.0 ZIPMOVED
        String us = sp.getString(man ? "manual_uri" : "weekly_uri", ""), name = sp.getString(man ? "manual_name" : "weekly_name", "");
        // was: if (us.isEmpty()) return null;      // 0.155.0 ZIPMOVED (was)
        if (!there155(c, us)) return null;      // 0.155.0 ZIPMOVED
        Uri u = Uri.parse(us); if (!"content".equals(u.getScheme())) return null;
        Intent send = new Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_SUBJECT, name).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(name, u));
        Intent cb = new Intent(c.getApplicationContext(), BackupShareReceiver.class).putExtra("name", name);
        PendingIntent pi = PendingIntent.getBroadcast(c.getApplicationContext(), REQ_SHARE, cb, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
        Intent ch = Intent.createChooser(send, "Copy this week's backup to", pi.getIntentSender());
        ch.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return ch;
    }

    /** From the share sheet: he picked a target for this zip. The app cannot see whether the copy arrived. */
    static void onShared(Context c, String name, ComponentName cn) {
        String app = cn == null ? "" : appName(c, cn.getPackageName());
        p(c).edit().putLong("share_ms", System.currentTimeMillis()).putString("share_name", name == null ? "" : name).putString("share_app", app).apply();
        try { NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE); if (nm != null) nm.cancel(NOTE_ID); } catch (Throwable ignored) { }
        try { DayLog.addEvent(c, "storage", "backup zip " + name + " sent to " + (app.isEmpty() ? "?" : app) + " (arrival not checked)"); } catch (Throwable ignored) { }
    }

    static String appName(Context c, String pkg) {
        if ("com.google.android.apps.docs".equals(pkg)) return "Google Drive";
        if ("com.google.android.gm".equals(pkg)) return "Gmail";
        if ("com.android.bluetooth".equals(pkg)) return "Bluetooth";
        try { android.content.pm.PackageManager pm = c.getPackageManager(); CharSequence s = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)); if (s != null && s.length() > 0) return s.toString(); } catch (Throwable ignored) { }
        return pkg;
    }

    static void notifyWeekly(Context c, ZipResult r) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE); if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Weekly backup to copy off the phone", NotificationManager.IMPORTANCE_DEFAULT));
            Intent share = shareIntent(c);
            PendingIntent pi = share == null ? null : PendingIntent.getActivity(c, REQ_NOTE, share, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
            String text = KeepRules.notifyText(r.name, r.bytes);
            b.setSmallIcon(android.R.drawable.stat_sys_upload_done).setContentTitle(KeepRules.N_TITLE).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true);
            if (pi != null) b.setContentIntent(pi);
            nm.notify(NOTE_ID, b.build());
        } catch (Throwable ignored) { }
    }

    // ================================================================ what the Storage card shows

    /** The card's numbers from the settings of safe keeping; sizes are filled in by StorageScreen.measure. */
    static KeepRules.Card card(Context c) {
        SharedPreferences sp = p(c); KeepRules.Card k = new KeepRules.Card();
        k.nowMs = System.currentTimeMillis(); k.root = Backup.ROOT;
        k.archMs = sp.getLong("arch_ms", 0L); k.archNote = sp.getString("arch_note", "");
        k.weeklyMs = sp.getLong("weekly_ok_ms", 0L); k.weeklyName = sp.getString("weekly_name", ""); k.weeklyBytes = sp.getLong("weekly_bytes", 0L);
        k.weeklyChecked = sp.getBoolean("weekly_checked", false); k.weeklyNote = sp.getString("weekly_note", ""); k.weeklyTryMs = sp.getLong("weekly_try_ms", 0L);
        k.shareMs = sp.getLong("share_ms", 0L); k.shareName = sp.getString("share_name", ""); k.shareApp = sp.getString("share_app", "");
        // was: if (sp.getLong("manual_ms", 0L) > k.weeklyMs) { k.copyName = sp.getString("manual_name", ""); k.copyBytes = sp.getLong("manual_bytes", 0L); }      // 0.155.0 ZIPMOVED (was)
        if (sp.getLong("manual_ms", 0L) > k.weeklyMs && there155(c, sp.getString("manual_uri", ""))) { k.copyName = sp.getString("manual_name", ""); k.copyBytes = sp.getLong("manual_bytes", 0L); }      // 0.155.0 ZIPMOVED
        k.weeklyGone = !k.weeklyName.isEmpty() && !there155(c, sp.getString("weekly_uri", ""));      // 0.155.0 ZIPMOVED
        k.weeklyNeed = sp.getLong("weekly_need", 0L); k.noOutside = Build.VERSION.SDK_INT < 29;
        try { k.runHour = Backup.hour(c); k.runMinute = Backup.minute(c); k.nextNightMs = Backup.nextRun(k.nowMs, k.runHour, k.runMinute, TimeZone.getDefault()); } catch (Throwable ignored) { }
        return k;
    }

    // ================================================================ exports read packed files

    /** For one export (SummaryExport): the packed history files whose name time is fromSec or later and the packed app logs written at fromSec or later (all of them when
     *  fromSec <= 0), not also in the folder, unpacked (each checked) into the cache within KeepRules.exportBudget; the rest are counted as left out.
     *  ArchiveRead.release() after the export removes the copies. */
    static ArchiveRead.Unpacked unpackForExport(Context c, final long fromSec) {
        File root = root(c); File tmp = new File(c.getCacheDir(), "arch_read");
        ArchiveRead.Unpacked stale = new ArchiveRead.Unpacked(); stale.dir = tmp; ArchiveRead.release(stale);      // copies left by an export that stopped
        final Set<String> flat = new HashSet<String>(); File[] fs = root == null ? null : root.listFiles(); if (fs != null) for (File f : fs) flat.add(f.getName());
        List<ArchiveRead.Entry> want = ArchiveRead.find(root, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) {
            if (flat.contains(n)) return false;
            if (n.startsWith("historical_bin_") && n.endsWith(".bin")) return fromSec <= 0 || st <= 0 || st >= fromSec;
            if (n.startsWith("labrador_log_") && n.endsWith(".txt")) return fromSec <= 0 || mt >= fromSec * 1000L;
            return false; } }, null, null);
        return ArchiveRead.unpack(want, tmp, KeepRules.exportBudget(free(c)));      // review S (4): a third of the free space above 512 MB
    }

    // ================================================================ a report taken off the list is kept, never deleted

    /** Moves a file the user takes off a list (a report) into files/removed: kept, mirrored by the daily backup and in the weekly zip. False when it could not be moved. */
    static boolean setAside(Context c, File f) {
        try { File root = root(c); return root != null && ArchiveRead.moveAside(new File(root, "removed"), f, System.currentTimeMillis()); } catch (Throwable t) { return false; }      // review S (M25): never onto a file that is there
    }

    // ================================================================ the only deletes (NoDeleteGuardTest lists them)

    /** (a) An original, after its packed copy was read back and checked in the app's zip AND in Download/MGbackup/archive, and it did not change since (KeepRules.verifiedBoth). */
    private static boolean dropVerified(File original) { return original.delete(); }

    /** (b) The loose copies in Download/MGbackup/files of originals removed by (a), and their rows in backup_files: the same two checked zips hold them. */
    private static void dropMirrorCopies(Context c, List<String> names) {
        if (names.isEmpty()) return; Set<String> set = new HashSet<String>(names);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver(); List<Long> ids = new ArrayList<Long>();
                Cursor q = cr.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] { MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME },
                        MediaStore.MediaColumns.RELATIVE_PATH + " = ?", new String[] { "Download/" + Backup.ROOT + "/files/" }, null);
                try { while (q != null && q.moveToNext()) if (set.contains(q.getString(1))) ids.add(q.getLong(0)); } finally { if (q != null) q.close(); }
                for (long id : ids) { try { cr.delete(ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id), null, null); } catch (Throwable ignored) { } }
            }
        } catch (Throwable ignored) { }
        try { SQLiteDatabase d = DayLog.db(c); d.execSQL("CREATE TABLE IF NOT EXISTS backup_files (path TEXT PRIMARY KEY, size INTEGER, mtime INTEGER, uri TEXT)"); for (String nm : names) d.execSQL("DELETE FROM backup_files WHERE path = ?", new Object[] { nm }); } catch (Throwable ignored) { }
    }

    /** (c) An archive zip in the app folder, after every file in it is back in the folder and checked (put back). Its copy outside the app stays. */
    private static boolean dropRestoredZip(File zip) { return zip.delete(); }

    /** (d) Our own temporary or unfinished file: a .part, the database copy for a zip, a zip that failed its check while every original is still in place. */
    static boolean dropTemp(File f) { return f != null && f.delete(); }

    /** (f) Weekly zips older than the previous one, only after `newest` (just made by the weekly job) was read back entry by entry; only names the weekly job gives
     *  (KeepRules.weeklyToDrop / isWeekly), never a 'Make a full backup zip now' zip. A newer full zip holds everything an older one does. Returns how many went. */
    private static int dropOlderWeekly(Context c, String newest, boolean checked) {
        int n = 0;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver(); Map<String, Long> ids = new HashMap<String, Long>();
                Cursor q = cr.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] { MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME },
                        MediaStore.MediaColumns.RELATIVE_PATH + " = ?", new String[] { "Download/" + Backup.ROOT + "/zip/" }, null);
                try { while (q != null && q.moveToNext()) ids.put(q.getString(1), q.getLong(0)); } finally { if (q != null) q.close(); }
                for (String name : KeepRules.weeklyToDrop(new ArrayList<String>(ids.keySet()), newest, checked)) {
                    try { n += cr.delete(ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ids.get(name)), null, null); } catch (Throwable ignored) { } }
            } else {
                File d = new File(c.getExternalFilesDir(null), Backup.ROOT + "/zip"); String[] names = d.list();
                if (names != null) for (String name : KeepRules.weeklyToDrop(java.util.Arrays.asList(names), newest, checked)) if (new File(d, name).delete()) n++;
            }
        } catch (Throwable ignored) { }
        return n;
    }

    /** (e) Our own unfinished copy outside the app (a pending MediaStore item, or a copy that did not read back); never a finished, checked one. */
    // was: private static void dropPending(Context c, Uri u) {      // 0.155.0 SPACECHECK (was)
    static void dropPending(Context c, Uri u) {      // 0.155.0 SPACECHECK
        try { if ("file".equals(u.getScheme())) new File(u.getPath()).delete(); else c.getContentResolver().delete(u, null, null); } catch (Throwable ignored) { }
    }
}
