package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S2): replaceDb checks the copy's CRC32 and holds DayLog.class (the lock of DayLog.db / closeDb) from closing the
//   database to renaming the new one over it (R3); the restore notification says 'MG restore FAILED part way' when it failed after replacing something (R4).
// FILE VERSION 0.129.0 (10 Dec 2026, review fixes S): restore holds the safe-keeping lock, saves a checked copy of the database AND the settings first (none = nothing
//   replaced), replaces the database through a .restore.tmp renamed over it and each setting the same way, puts back packed raw the restored day log has not read,
//   and closes the app at once (result as a notification); an added archive zip must match the pick byte for byte; the card shows the Android < 10 text.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) nothing on this screen deletes data any more. 'Make a full backup zip now' makes MG_backup_full_* (never rotated); the
//   weekly job keeps only its newest MG_weekly_full_* zip (SafeKeep). REMOVED: 'Trim H10 ECG files (keep readings and the last 24 h)', 'Delete raw
//   history older than 14 days' (both deleted in the app folder AND in the backup copies), the 'Nightly H10 ECG trim' switch and autoTrim (the day log no longer calls it),
//   'Keep 3 database snapshots', 'Make a compact backup zip' (it left raw data out) and the 3 / 7 / 14-day archive buttons. NEW top cards (texts in KeepRules): SPACE ON THIS
//   PHONE (free, app data, archive, the backup folder; under 2 GB free a warning with the one safe step), COPY THIS WEEK'S BACKUP OFF THE PHONE (share sheet; the last copy
//   sent and to which app; the app cannot check it arrived), KEEPING YOUR DATA (the nightly archive and weekly zip of SafeKeep: last archive, last and next weekly backup;
//   Archive now, Put archived files back). The full backup zip is checked by reading it back. Restore keeps a checked copy of the current database first (Download/
//   MGbackup/db/daylog_before_restore_...), never overwrites a file that differs (the zip's version goes into files/restored), puts write times back, and also takes an
//   archive zip (MG_archive_*.zip: added to files/archive after it reads back whole). The pure rules moved to KeepRules; the archive engine is SafeKeep.
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) stamp(): the last 10- or 13-digit run of a name (else an 8-digit yyyyMMdd), 2023-2031 only (now KeepRules.stamp).
// FILE VERSION 0.39.0 (3 Nov 2026): ARCHIVE card. 0.36.0 (1 Nov 2026): Storage. What takes the space (the app's folder by kind, the database, the backup folder), one backup zip, Restore.

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static com.noop.mgecg.HealthViews.*;

final class StorageScreen {
    private StorageScreen() {}

    static final int REQ_RESTORE = 7410;
    static final String[] CAT = { "H10 ECG files (130 Hz)", "Raw history from the strap", "Live reading frames", "Reports and strips", "H10 R-R, logs and events", "Everything else" };

    static int category(String n) {
        if (n.startsWith("h10_ecg_")) return 0; if (n.startsWith("historical_bin_")) return 1; if (n.startsWith("realtime_ecg_bin_")) return 2;
        if (n.startsWith("ecg_report_") || n.startsWith("ecg_strip_")) return 3; if (n.startsWith("h10_")) return 4; return 5;
    }
    /** = KeepRules.stamp (0.122.0 rule, moved there in 0.129.0). */
    static long stamp(String name) { return KeepRules.stamp(name); }

    // ------------------------------------------------------------------ sizes
    static final class Sizes { final long[] app = new long[6]; final int[] appN = new int[6]; long db, mirrorDb, mirrorPrefs, mirrorZip, archBytes, outArch; final long[] mirrorFiles = new long[6]; final int[] mirrorN = new int[6];
        long free; int archZips, archFiles, outArchN, zipN; long archUnpacked; KeepRules.Card card; }

    static void walk(File d, Sizes s, int depth) {
        File[] fs = d.listFiles(); if (fs == null || depth > 3) return;
        for (File f : fs) {
            if (f.isDirectory()) { if (f.getName().equals(Backup.ROOT)) continue; if (depth == 0 && f.getName().equals(ArchiveRead.DIR)) { File[] as = f.listFiles(); if (as != null) for (File x : as) if (x.isFile()) s.archBytes += x.length(); continue; } walk(f, s, depth + 1); }
            else { int k = category(f.getName()); s.app[k] += f.length(); s.appN[k]++; }
        }
    }

    static Sizes measure(Context c) {
        Sizes s = new Sizes(); File root = c.getExternalFilesDir(null); if (root != null) { walk(root, s, 0); try { StatFs st = new StatFs(root.getAbsolutePath()); s.free = st.getAvailableBytes(); } catch (Throwable ignored) { s.free = -1; } }
        File db = c.getDatabasePath("daylog.db"); s.db = db.length() + new File(db.getPath() + "-wal").length() + new File(db.getPath() + "-shm").length();
        for (File z : ArchiveRead.zips(root)) { s.archZips++; try { for (ArchiveRead.Entry e : ArchiveRead.entries(z)) { s.archFiles++; s.archUnpacked += e.bytes; } } catch (Throwable ignored) { } }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                Cursor q = c.getContentResolver().query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] { MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE },
                    MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?", new String[] { "Download/" + Backup.ROOT + "/%" }, null);
                try { while (q != null && q.moveToNext()) { String rp = q.getString(0), n = q.getString(1); long sz = q.getLong(2);
                    if (rp.contains("/files/")) { int k = category(n); s.mirrorFiles[k] += sz; s.mirrorN[k]++; }
                    else if (rp.contains("/db/")) s.mirrorDb += sz; else if (rp.contains("/prefs/")) s.mirrorPrefs += sz; else if (rp.contains("/zip/")) { s.mirrorZip += sz; s.zipN++; }
                    else if (rp.contains("/archive/")) { s.outArch += sz; s.outArchN++; } } } finally { if (q != null) q.close(); }
            }
        } catch (Throwable ignored) { }
        KeepRules.Card k = SafeKeep.card(c); s.card = k;
        long files = 0; for (long v : s.app) files += v; long mirror = s.mirrorDb + s.mirrorPrefs; for (long v : s.mirrorFiles) mirror += v;
        k.free = s.free; k.filesBytes = files; k.dbBytes = s.db; k.archBytes = s.archBytes; k.archZips = s.archZips; k.archFiles = s.archFiles; k.archUnpacked = s.archUnpacked;
        k.mirrorBytes = mirror; k.outArchBytes = s.outArch; k.outArchZips = s.outArchN; k.zipBytes = s.mirrorZip; k.zipCount = s.zipN;
        return s;
    }

    // ------------------------------------------------------------------ one backup zip, and restore (pure parts)
    interface Say { void on(String s); }

    /** Writes the backup zip: MANIFEST.txt, db/daylog.db (a snapshot copy), prefs/<xml>, files/<relative path> (each with its write time). everything = false leaves out
     *  the H10 ECG and raw history files. Returns the number of files added. */
    static int writeZip(OutputStream out, File filesDir, File dbCopy, File prefsDir, boolean everything, String manifest, Say say) throws Exception { return writeZip(out, filesDir, dbCopy, prefsDir, everything, manifest, say, null); }
    /** 0.129.0: entriesOut[0] = every entry written (manifest, database, settings, files), for the read-back check. */
    static int writeZip(OutputStream out, File filesDir, File dbCopy, File prefsDir, boolean everything, String manifest, Say say, int[] entriesOut) throws Exception {
        ZipOutputStream z = new ZipOutputStream(out); int n = 0, all = 0;
        try {
            z.putNextEntry(new ZipEntry("MANIFEST.txt")); z.write(manifest.getBytes("UTF-8")); z.closeEntry(); all++;
            if (dbCopy != null && dbCopy.exists()) { z.putNextEntry(new ZipEntry("db/daylog.db")); pump(new FileInputStream(dbCopy), z); z.closeEntry(); all++; }
            File[] ps = prefsDir == null ? null : prefsDir.listFiles(); if (ps != null) for (File f : ps) if (f.isFile() && f.getName().endsWith(".xml")) { z.putNextEntry(new ZipEntry("prefs/" + f.getName())); pump(new FileInputStream(f), z); z.closeEntry(); all++; }
            List<File> files = new ArrayList<File>(); collect(filesDir, files, 0);
            for (File f : files) {
                String nm = f.getName(); if (!everything && (nm.startsWith("h10_ecg_") || nm.startsWith("historical_bin_"))) continue;
                if (nm.endsWith(".part")) continue;                                                        // 0.129.0: an unfinished temporary file is not data
                String rel = f.getAbsolutePath().substring(filesDir.getAbsolutePath().length() + 1).replace('\\', '/');
                ZipEntry e = new ZipEntry("files/" + rel); e.setTime(f.lastModified());
                z.putNextEntry(e); pump(new FileInputStream(f), z); z.closeEntry(); n++; all++; if (say != null && n % 40 == 0) say.on("Zipping files... " + n + " of " + files.size());
            }
        } finally { z.close(); }
        if (entriesOut != null && entriesOut.length > 0) entriesOut[0] = all;
        return n;
    }
    private static void collect(File d, List<File> out, int depth) { File[] fs = d.listFiles(); if (fs == null || depth > 3) return; for (File f : fs) { if (f.isDirectory()) { if (!f.getName().equals(Backup.ROOT)) collect(f, out, depth + 1); } else out.add(f); } }
    private static void pump(InputStream in, OutputStream out) throws Exception { try { byte[] b = new byte[65536]; int k; while ((k = in.read(b)) > 0) out.write(b, 0, k); } finally { in.close(); } }

    static final class Restored { int files, skipped, beside; boolean db; int prefs; String manifest = ""; }
    static final String RESTORED_DIR = "restored";

    /** Reads a backup zip: a file missing here is written (with its write time); one of the same size here is skipped; one that DIFFERS from the file here is written
     *  into filesDir/restored/ instead (0.129.0: before, the zip's copy replaced the file here, so a log or H10 file that had grown since lost its newer part).
     *  The database copy goes to dbOut; settings go to prefsOut. */
    static Restored readZip(InputStream in, File filesDir, File dbOut, File prefsOut) throws Exception {
        ZipInputStream z = new ZipInputStream(in); ZipEntry e; Restored r = new Restored(); byte[] b = new byte[65536];
        try {
            while ((e = z.getNextEntry()) != null) {
                String nm = e.getName(); if (e.isDirectory() || nm.contains("..")) continue;
                if (nm.equals("MANIFEST.txt")) { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); int k; while ((k = z.read(b)) > 0) bo.write(b, 0, k); r.manifest = bo.toString("UTF-8"); }
                else if (nm.equals("db/daylog.db")) { try (FileOutputStream fo = new FileOutputStream(dbOut)) { int k; while ((k = z.read(b)) > 0) fo.write(b, 0, k); } r.db = true; }
                else if (nm.startsWith("prefs/")) { prefsOut.mkdirs(); try (FileOutputStream fo = new FileOutputStream(new File(prefsOut, nm.substring(6)))) { int k; while ((k = z.read(b)) > 0) fo.write(b, 0, k); } r.prefs++; }
                else if (nm.startsWith("files/")) {
                    String rel = nm.substring(6); File t = new File(filesDir, rel); t.getParentFile().mkdirs();
                    File tmp = new File(t.getPath() + ".part"); long len = 0; try (FileOutputStream fo = new FileOutputStream(tmp)) { int k; while ((k = z.read(b)) > 0) { fo.write(b, 0, k); len += k; } }
                    File dest = t;
                    if (t.exists()) {
                        if (t.length() == len) { SafeKeep.dropTemp(tmp); r.skipped++; continue; }
                        dest = new File(new File(filesDir, RESTORED_DIR), rel); dest.getParentFile().mkdirs();
                        if (dest.exists() && dest.length() == len) { SafeKeep.dropTemp(tmp); r.skipped++; continue; }
                        if (dest.exists()) dest = new File(dest.getParentFile(), System.currentTimeMillis() + "_" + dest.getName());
                    }
                    if (!tmp.renameTo(dest)) { SafeKeep.dropTemp(tmp); throw new Exception("could not write " + nm); }
                    if (e.getTime() > 0) dest.setLastModified(e.getTime());
                    if (dest == t) r.files++; else r.beside++;
                }
            }
        } finally { z.close(); }
        return r;
    }

    // ------------------------------------------------------------------ the screen
    private static TextView text(Context a, String t, int sp, int color) { TextView x = HeartGraph.label(a, t, sp, color, 400); x.setLineSpacing(0, 1.25f); return x; }
    private static TextView mono(Context a, String t) { TextView x = text(a, t, 11, INK); x.setTypeface(android.graphics.Typeface.MONOSPACE); return x; }
    private static LinearLayout card(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 18)); int p = Math.round(dp(c, 16)); l.setPadding(p, p, p, p); return l; }

    static void show(final Activity a) {
        SafeKeep.migrate(a);
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen); dlg.requestWindowFeature(Window.FEATURE_NO_TITLE); dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG); int pad = Math.round(dp(a, 16)); root.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 14)));
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, "Storage", 22, INK, 300)); top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK); close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); top.addView(close); root.addView(top);
        final LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); ScrollView sv = new ScrollView(a); sv.addView(col); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        dlg.setContentView(root); dlg.show();
        final Handler ui = new Handler(Looper.getMainLooper()); final Runnable[] reload = new Runnable[1];
        reload[0] = new Runnable() { @Override public void run() {
            col.removeAllViews(); final TextView st = text(a, "Measuring...", 13, MUT); col.addView(st, HeartGraph.lp(a, -1, -2, 14));
            new Thread(new Runnable() { @Override public void run() { Sizes s0 = null; try { s0 = measure(a); } catch (Throwable ignored) { } final Sizes s = s0; ui.post(new Runnable() { @Override public void run() { try { col.removeView(st); fill(a, ui, col, s, reload[0]); } catch (Throwable ignored) { } } }); } }, "storage-measure").start(); } };
        reload[0].run();
    }

    private static void fill(final Activity a, final Handler ui, final LinearLayout col, Sizes s, final Runnable reload) {
        if (s == null) { col.addView(text(a, "Could not measure.", 13, ROSE)); return; }
        final KeepRules.Card k = s.card; final TimeZone tz = TimeZone.getDefault();
        { View dm = KeepDb.card(a, reload); if (dm != null) col.addView(dm, HeartGraph.lp(a, -1, -2, 12)); }      // 0.155.0 KEEPDB

        LinearLayout c0 = card(a); c0.addView(HeartGraph.label(a, KeepRules.T_SPACE, 11, MUT, 400));
        StringBuilder rows = new StringBuilder(); for (String r : KeepRules.spaceRows(k)) rows.append(r).append('\n');
        c0.addView(mono(a, rows.toString().trim()), HeartGraph.lp(a, -1, -2, 8));
        String low = KeepRules.lowSpaceText(k); if (!low.isEmpty()) c0.addView(text(a, low, 13, ROSE), HeartGraph.lp(a, -1, -2, 10));
        col.addView(c0, HeartGraph.lp(a, -1, -2, 12));

        LinearLayout c1 = card(a); c1.addView(HeartGraph.label(a, KeepRules.T_SHARE, 11, MUT, 400));
        c1.addView(text(a, KeepRules.shareText(k, tz), 13, KeepRules.shareDue(k.copyName.isEmpty() ? k.weeklyName : k.copyName, k.shareName) ? INK : MUT), HeartGraph.lp(a, -1, -2, 8));
        final Intent share = SafeKeep.shareIntent(a);
        TextView sh = HeartGraph.pill(a, "Share this week's backup", share != null ? BLUE : 0x1AFFFFFF, share != null ? 0xFF05131E : MUT);
        sh.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            // was: if (share == null) { Toast.makeText(a, k.weeklyName.isEmpty() && k.copyName.isEmpty() ? "No weekly backup zip yet: make one below, or wait for tonight." : "This Android version cannot share it from here: copy it with the Files app.", Toast.LENGTH_LONG).show(); return; }      // 0.155.0 ZIPMOVED (was)
            if (share == null) { Toast.makeText(a, k.weeklyName.isEmpty() && k.copyName.isEmpty() ? "No weekly backup zip yet: make one below, or wait for tonight." : k.weeklyGone ? "That zip was moved or deleted. The next one can be shared from here." : "This Android version cannot share it from here: copy it with the Files app.", Toast.LENGTH_LONG).show(); return; }      // 0.155.0 ZIPMOVED
            try { a.startActivity(share); } catch (Throwable t) { Toast.makeText(a, "Could not open the share sheet: " + t.getMessage(), Toast.LENGTH_LONG).show(); } } });
        c1.addView(sh, HeartGraph.lp(a, -2, -2, 12));
        col.addView(c1, HeartGraph.lp(a, -1, -2, 12));

        LinearLayout c2 = card(a); c2.addView(HeartGraph.label(a, KeepRules.T_AUTO, 11, MUT, 400));
        c2.addView(text(a, KeepRules.autoText(Backup.timeText(a), Backup.ROOT), 12, MUT), HeartGraph.lp(a, -1, -2, 6));
        if (k.noOutside) c2.addView(text(a, KeepRules.NO_OUTSIDE, 12, ROSE), HeartGraph.lp(a, -1, -2, 6));      // review S (12)
        String nx = KeepRules.nextWeeklyLine(k, tz);
        c2.addView(text(a, KeepRules.lastArchiveLine(k, tz) + "\n" + KeepRules.weeklyLine(k, tz) + (nx.isEmpty() ? "" : "\n" + nx), 12, INK), HeartGraph.lp(a, -1, -2, 8));
        TextView an = HeartGraph.pill(a, "Archive now", 0x1AFFFFFF, INK); an.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { confirmArchive(a, ui, reload); } }); c2.addView(an, HeartGraph.lp(a, -2, -2, 12));
        TextView ar = HeartGraph.pill(a, "Put archived files back", 0x1AFFFFFF, INK); ar.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { confirmUnarchive(a, ui, reload); } }); c2.addView(ar, HeartGraph.lp(a, -2, -2, 10));
        col.addView(c2, HeartGraph.lp(a, -1, -2, 12));

        LinearLayout c3 = card(a); c3.addView(HeartGraph.label(a, "ONE BACKUP FILE NOW", 11, MUT, 400));
        c3.addView(text(a, "Makes a full backup zip now, besides the weekly ones: the database, your settings and every file, the archive too. It can be several GB and takes minutes; keep the app open. Saved in Download/" + Backup.ROOT
            + "/zip as " + KeepRules.MANUAL_PREFIX + "... and read back to check it. It stays until you delete it in Files; only the newest weekly one is kept.", 12, MUT), HeartGraph.lp(a, -1, -2, 6));
        TextView z2 = HeartGraph.pill(a, "Make a full backup zip now", 0x1AFFFFFF, INK); z2.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { makeZip(a, ui, reload); } }); c3.addView(z2, HeartGraph.lp(a, -2, -2, 12));
        col.addView(c3, HeartGraph.lp(a, -1, -2, 12));

        LinearLayout c4 = card(a); c4.addView(HeartGraph.label(a, "RESTORE", 11, MUT, 400));
        c4.addView(text(a, "Pick a backup zip made here (Download/" + Backup.ROOT + "/zip) or an archive zip (Download/" + Backup.ROOT + "/archive). A backup zip puts back the files that are missing and replaces the database and the settings with the ones in the zip; "
            + "a copy of the database on this phone is kept first in Download/" + Backup.ROOT + "/db, and a file that differs from the one here goes into the restored folder, so nothing is lost. The app then closes; open it again. "
            + "An archive zip is added to the archive (checked first). Do this on a fresh install or to go back to a backup.", 12, MUT), HeartGraph.lp(a, -1, -2, 6));
        TextView r1 = HeartGraph.pill(a, "Restore from a backup zip", 0x1AFFFFFF, INK); r1.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*"); i.putExtra(Intent.EXTRA_MIME_TYPES, new String[] { "application/zip", "application/x-zip-compressed", "application/octet-stream" }); a.startActivityForResult(i, REQ_RESTORE); } });
        c4.addView(r1, HeartGraph.lp(a, -2, -2, 12)); col.addView(c4, HeartGraph.lp(a, -1, -2, 12));

        LinearLayout c5 = card(a); c5.addView(HeartGraph.label(a, "WHAT TAKES THE SPACE", 11, MUT, 400));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(String.format(Locale.UK, "%-28s %9s  (%d files)   backup copy %s%n", CAT[i], Backup.sizeText(s.app[i]), s.appN[i], Backup.sizeText(s.mirrorFiles[i])));
        sb.append(String.format(Locale.UK, "%-28s %9s  (%d zips)   copy outside %s%n", "Archive (packed files)", Backup.sizeText(s.archBytes), s.archZips, Backup.sizeText(s.outArch)));
        sb.append(String.format(Locale.UK, "%-28s %9s   snapshots %s%n", "Database", Backup.sizeText(s.db), Backup.sizeText(s.mirrorDb)));
        c5.addView(mono(a, sb.toString().trim()), HeartGraph.lp(a, -1, -2, 8));
        c5.addView(text(a, "Nothing on this screen deletes your data. The database keeps every second the strap recorded; old files are packed, never thrown away.", 11, MUT), HeartGraph.lp(a, -1, -2, 8));
        col.addView(c5, HeartGraph.lp(a, -1, -2, 12));
    }

    private static final String BUSY = "Safe keeping is running (tonight's job or another button). Try again in a few minutes.";

    private static void confirmArchive(final Activity a, final Handler ui, final Runnable reload) {
        new AlertDialog.Builder(a).setTitle("Archive now").setMessage("Packs files older than " + KeepRules.AUTO_DAYS + " days, as the night does. Each file is checked (size and CRC32) in its zip and in the copy in Download/"
                + Backup.ROOT + "/archive before the original is removed. A reading's H10 ECG file, the H10 R-R and H10 log files and the newest file of each kind stay. Nothing is lost: Put archived files back unpacks them.")
            .setPositiveButton("Archive", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface di, int w) { runLong(a, ui, "Archive", new Job() { @Override public String run(final Say say) {
                SafeKeep.ArchResult r = SafeKeep.archiveNow(a, new Backup.Listener() { @Override public void on(String s) { say.on(s); } });
                return r == null ? BUSY : "Archive: " + r.summary() + "."; } }, reload); } })
            .setNegativeButton("Cancel", null).show();
    }

    private static void confirmUnarchive(final Activity a, final Handler ui, final Runnable reload) {
        List<File> zs = ArchiveRead.zips(a.getExternalFilesDir(null)); long bytes = 0, unpacked = 0; int files = 0;
        for (File z : zs) { bytes += z.length(); try { for (ArchiveRead.Entry e : ArchiveRead.entries(z)) { files++; unpacked += e.bytes; } } catch (Throwable ignored) { } }
        if (zs.isEmpty()) { Toast.makeText(a, "No archive zips.", Toast.LENGTH_LONG).show(); return; }
        new AlertDialog.Builder(a).setTitle("Put archived files back").setMessage("Unpacks " + zs.size() + " archive zips (" + Backup.sizeText(bytes) + ", " + files + " files, about " + Backup.sizeText(unpacked) + " unpacked) into the app folder. "
                + "Each file is checked (size and CRC32) and gets its own time back; a file of the same name that differs is left as it is. A zip leaves the app folder once all its files are back; its copy in Download/"
                + Backup.ROOT + "/archive stays. Files put back are not packed again for 14 days. The app reads packed files itself, so this is only needed to see them as files.")
            .setPositiveButton("Put back", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface di, int w) { runLong(a, ui, "Put back", new Job() { @Override public String run(final Say say) {
                long[] r = SafeKeep.putBack(a, new Backup.Listener() { @Override public void on(String s) { say.on(s); } });
                if (r == null) return BUSY;
                if (r[4] > 0) return "Not enough free space: putting the files back needs about " + Backup.sizeText(r[4]) + " free and leaves " + Backup.sizeText(KeepRules.RESERVE) + " spare. Nothing was changed.";
                return "Put back " + r[0] + " files (" + r[1] + " were already there); " + r[2] + " zips done" + (r[3] > 0 ? "; " + r[3] + " files left as they were (a different file of the same name, or a check failed)" : "") + "."; } }, reload); } })
            .setNegativeButton("Cancel", null).show();
    }

    interface Job { String run(Say say) throws Exception; }
    // 0.155.0 LATEDIALOG begin
    /** The wait window goes; true = the page was rebuilt or closed meanwhile (dark theme, text size), so the result came as a short message: a window on a page that is gone ends the app. */
    static boolean late155(Activity a, AlertDialog d, String text) {
        boolean gone = a.isFinishing() || a.isDestroyed(); try { d.dismiss(); } catch (RuntimeException ignored) { }
        if (gone) try { Toast.makeText(a.getApplicationContext(), text, Toast.LENGTH_LONG).show(); } catch (RuntimeException ignored) { }
        return gone;
    }
    // 0.155.0 LATEDIALOG end
    private static void runLong(final Activity a, final Handler ui, String title, final Job job, final Runnable reload) {
        final AlertDialog[] dlg = new AlertDialog[1]; final TextView msg = new TextView(a); msg.setPadding(48, 32, 48, 8); msg.setText("Working... keep the app open."); msg.setTextSize(15);
        dlg[0] = new AlertDialog.Builder(a).setTitle(title).setView(msg).setCancelable(false).create(); dlg[0].show();
        new Thread(new Runnable() { @Override public void run() {
            String out; try { out = job.run(new Say() { @Override public void on(final String s) { ui.post(new Runnable() { @Override public void run() { msg.setText(s); } }); } }); } catch (Throwable t) { out = "Failed: " + t; }
            // was: final String o = out; ui.post(new Runnable() { @Override public void run() { dlg[0].dismiss(); new AlertDialog.Builder(a).setMessage(o).setPositiveButton("OK", null).show(); reload.run(); } }); } }, "storage-long").start();      // 0.155.0 LATEDIALOG (was)
            final String o = out; ui.post(new Runnable() { @Override public void run() { if (!late155(a, dlg[0], o)) { new AlertDialog.Builder(a).setMessage(o).setPositiveButton("OK", null).show(); reload.run(); } } }); } }, "storage-long").start();      // 0.155.0 LATEDIALOG
    }

    private static void makeZip(final Activity a, final Handler ui, final Runnable reload) {
        runLong(a, ui, "Full backup zip", new Job() { @Override public String run(final Say say) {
            String r = SafeKeep.manualNow(a, new Backup.Listener() { @Override public void on(String s) { say.on(s); } });
            if (r == null) return BUSY;
            if (!r.isEmpty()) return r;
            KeepRules.Card k = SafeKeep.card(a);
            return "Saved and checked: Download/" + Backup.ROOT + "/zip/" + k.copyName + " (" + Backup.sizeText(k.copyBytes) + "). Copy it off the phone with Share this week's backup. It stays until you delete it in Files; only the newest weekly one is kept.";
        } }, reload);
    }

    private static void copy(File from, File to) throws Exception { try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) { byte[] b = new byte[65536]; int k; while ((k = in.read(b)) > 0) out.write(b, 0, k); } }

    // ------------------------------------------------------------------ restore: called from HealthActivity.onActivityResult
    static void onPicked(final Activity a, int res, Intent data) {
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) return; final Uri uri = data.getData(); final Handler ui = new Handler(Looper.getMainLooper());
        final String name = displayName(a, uri); final boolean arch = KeepRules.dayOfZip(name) != null;
        String msg = arch ? "Adds " + name + " to the app's archive after reading it back whole. Its files are then read from it where needed, and Put archived files back unpacks them. Nothing on the phone is replaced."
                : "The database and settings in the zip REPLACE the ones on this phone, and missing files are put back. A copy of the database on this phone is saved first in Download/" + Backup.ROOT
                + "/db (daylog_before_restore_...), and a file that differs from the one here goes into the restored folder, so nothing is lost. The app then closes; open it again.";
        new AlertDialog.Builder(a).setTitle(arch ? "Add this archive zip?" : "Restore from this zip?").setMessage(msg)
            .setPositiveButton(arch ? "Add" : "Restore", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface di, int w) { if (arch) addArchive(a, ui, uri, name); else doRestore(a, ui, uri); } }).setNegativeButton("Cancel", null).show();
    }

    static String displayName(Context c, Uri u) {
        try { Cursor q = c.getContentResolver().query(u, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null); try { if (q != null && q.moveToFirst()) return q.getString(0); } finally { if (q != null) q.close(); } } catch (Throwable ignored) { }
        String s = u.getLastPathSegment(); return s == null ? "" : s.substring(s.lastIndexOf('/') + 1);
    }

    /** An archive zip picked by hand (after a reinstall, from Download/MGbackup/archive): copied into files/archive. Review S (3): the copy must hold exactly the bytes
     *  read from the pick (length and CRC32 of the whole file, and the size the picker reports when it reports one) and read back to its end with every entry whole. */
    private static void addArchive(final Activity a, final Handler ui, final Uri uri, final String name) {
        runLong(a, ui, "Add archive zip", new Job() { @Override public String run(Say say) throws Exception {
            File ad = new File(a.getExternalFilesDir(null), ArchiveRead.DIR); ad.mkdirs(); File t = new File(ad, name), tmp = new File(ad, name + ".part");
            java.util.zip.CRC32 src = new java.util.zip.CRC32(); long srcLen = 0;
            try (InputStream in = a.getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(tmp)) { byte[] b = new byte[65536]; int k; while ((k = in.read(b)) > 0) { out.write(b, 0, k); src.update(b, 0, k); srcLen += k; } }
            long told = pickedSize(a, uri);
            long[] w = ArchiveRead.wholeCheck(new FileInputStream(tmp));
            if (w[0] <= 0 || w[1] != srcLen || w[2] != src.getValue() || tmp.length() != srcLen || (told > 0 && told != srcLen)) { SafeKeep.dropTemp(tmp); return "That zip did not read back whole; nothing was added."; }
            if (t.exists() && t.length() == tmp.length() && ArchiveRead.crcOf(t) == src.getValue()) { SafeKeep.dropTemp(tmp); return name + " is already in the archive."; }
            if (t.exists()) t = new File(ad, KeepRules.ZIP_PREFIX + name.substring(KeepRules.ZIP_PREFIX.length(), KeepRules.ZIP_PREFIX.length() + 10) + "_added" + System.currentTimeMillis() + ".zip");
            if (t.exists() || !tmp.renameTo(t)) { SafeKeep.dropTemp(tmp); return "Could not add it."; }
            return "Added " + t.getName() + " (" + w[0] + " entries, checked byte for byte). Its files are read from it where needed.";
        } }, new Runnable() { @Override public void run() { } });
    }

    private static long pickedSize(Context c, Uri u) {
        try { Cursor q = c.getContentResolver().query(u, new String[] { OpenableColumns.SIZE }, null, null, null); try { if (q != null && q.moveToFirst() && !q.isNull(0)) return q.getLong(0); } finally { if (q != null) q.close(); } } catch (Throwable ignored) { }
        return -1L;
    }

    /** Review S (8): the restore holds the safe-keeping lock; nothing on the phone is replaced unless Backup.snapshotBefore saved a checked copy of the database AND the
     *  settings first (2); the database is replaced through a temporary file renamed over it; packed raw history the restored day log has not read is put back (5);
     *  the settings are written last and the app closes at once (the running app would otherwise write its own settings over them); the result is a notification. */
    private static void doRestore(final Activity a, final Handler ui, final Uri uri) {
        final AlertDialog[] dlg = new AlertDialog[1]; TextView msg = new TextView(a); msg.setPadding(48, 32, 48, 8); msg.setText("Restoring... do not close the app. It closes by itself when done."); msg.setTextSize(15);
        dlg[0] = new AlertDialog.Builder(a).setTitle("Restore").setView(msg).setCancelable(false).create(); dlg[0].show();
        new Thread(new Runnable() { @Override public void run() {
            String out; boolean replaced = false, failed = false;
            if (!SafeKeep.lockForRestore()) { out = "Safe keeping is running (tonight's job or another button). Nothing was changed; try again in a few minutes."; }
            else try {
                File root = a.getExternalFilesDir(null); File dbIn = new File(a.getCacheDir(), "restore_daylog.db"); File prefsIn = new File(a.getCacheDir(), "restore_prefs"); SafeKeep.dropTemp(dbIn);
                File[] stale = prefsIn.listFiles(); if (stale != null) for (File f : stale) SafeKeep.dropTemp(f);                  // settings left by an earlier restore
                strapCheck155(a, uri);      // 0.155.0 OTHERSTRAP
                Restored r; try (InputStream in = a.getContentResolver().openInputStream(uri)) { r = readZip(in, root, dbIn, prefsIn); }
                SafeKeep.privateCopy(a, false);      // 0.155.0 PRIVATEKEEP
                StringBuilder sb = new StringBuilder("Files put back: " + r.files + ", already there: " + r.skipped + (r.beside > 0 ? ", different from the one here (saved in the restored folder): " + r.beside : "") + ". ");
                if (r.db || r.prefs > 0) {
                    long n = 0;
                    // was: if (r.db) { SQLiteDatabase t = SQLiteDatabase.openDatabase(dbIn.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY); try { Cursor q = t.rawQuery("SELECT COUNT(*) FROM r18", null); try { if (q.moveToFirst()) n = q.getLong(0); } finally { q.close(); } } finally { t.close(); } }      // 0.155.0 KEEPDB (was)
                    if (r.db) { SQLiteDatabase t = SQLiteDatabase.openDatabase(dbIn.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY, KeepDb.CHECK); try { Cursor q = t.rawQuery("SELECT COUNT(*) FROM r18", null); try { if (q.moveToFirst()) n = q.getLong(0); } finally { q.close(); } } finally { t.close(); } }      // 0.155.0 KEEPDB
                    String kept = Backup.snapshotBefore(a);                                                       // the database AND the settings on this phone, checked
                    if (kept == null) { SafeKeep.dropTemp(dbIn); throw new Exception("a checked copy of the database and settings on this phone could not be saved first, so neither was replaced (" + sb.toString().trim() + ")"); }
                    if (r.db) {
                        // was: replaceDb(a, dbIn); replaced = true;      // 0.155.0 KEEPDB (was)
                        replaceDb(a, dbIn); replaced = true; KeepDb.hide(a);      // 0.155.0 KEEPDB
                        sb.append("Database restored (").append(n).append(" seconds of records); the one it replaced is in Download/").append(Backup.ROOT).append("/db/").append(kept).append(". ");
                        File dx = new File(prefsIn, DayLog.PREFS + ".xml");
                        if (dx.isFile()) { int back = SafeKeep.putBackUnread(a, KeepRules.ingMarks(new String(java.nio.file.Files.readAllBytes(dx.toPath()), "UTF-8")));
                            if (back > 0) sb.append(back).append(" packed history files the restored day log has not read were put back for it. "); else if (back < 0) sb.append("Packed history the restored day log has not read could not be put back (no room): use Put archived files back. "); }
                    }
                    if (r.prefs > 0) { replacePrefs(a, prefsIn); replaced = true; sb.append("Settings restored (").append(r.prefs).append(" files; the ones they replaced are in Download/").append(Backup.ROOT).append("/prefs). "); }
                }
                out = sb.append(replaced ? "The app has closed; open it again." : "").toString();
            } catch (Throwable t) { failed = true; out = "Restore failed: " + t + (replaced ? ". Part of it was already done: the database and settings that were on the phone are in Download/" + Backup.ROOT + "/db and /prefs (before_restore). The app has closed; open it again." : ""); }
            finally { SafeKeep.unlockRestore(); }
            if (replaced) {                                                                                      // at once: no live setting may be written over the restored ones
                // was: try { android.app.NotificationManager nm = (android.app.NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE); BackupService.channel(a); if (nm != null) nm.notify(4107, BackupService.build(a, failed ? "MG restore FAILED part way" : "MG restore done", out, false, true)); } catch (Throwable ignored) { }      // review S2 (R4): the title follows the outcome      // 0.155.0 NOTEIDS (was)
                try { android.app.NotificationManager nm = (android.app.NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE); BackupService.channel(a); if (nm != null) nm.notify(4131, BackupService.build(a, failed ? "MG restore FAILED part way" : "MG restore done", out, false, true)); } catch (Throwable ignored) { }      // review S2 (R4): the title follows the outcome      // 0.155.0 NOTEIDS
                android.os.Process.killProcess(android.os.Process.myPid());
                return;
            }
            final String o = out;
            // was: ui.post(new Runnable() { @Override public void run() { dlg[0].dismiss(); new AlertDialog.Builder(a).setMessage(o).setPositiveButton("OK", null).show(); } }); } }, "storage-restore").start();      // 0.155.0 LATEDIALOG (was)
            ui.post(new Runnable() { @Override public void run() { if (!late155(a, dlg[0], o)) new AlertDialog.Builder(a).setMessage(o).setPositiveButton("OK", null).show(); } }); } }, "storage-restore").start();      // 0.155.0 LATEDIALOG
    }

    // 0.155.0 OTHERSTRAP begin
    private static String again155 = ""; private static long againAt155;
    /** The strap address in a backup zip's day-log settings (they come before the files), "" when it holds none. */
    static String zipStrap(InputStream in) throws Exception {
        java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(in); java.util.zip.ZipEntry e;
        try { while ((e = z.getNextEntry()) != null) { if (e.getName().startsWith("files/")) break; if (!e.getName().equals("prefs/" + DayLog.PREFS + ".xml")) continue;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("name=\"addr\">([^<]+)<").matcher(new String(ArchiveRead.readAll(z), "UTF-8")); return m.find() ? m.group(1).trim() : ""; } } finally { z.close(); }
        return "";
    }
    /** A, B and C name their zips alike: a zip of another strap is not mixed into this copy's records. The same zip picked again within 10 minutes is taken as meant. */
    private static void strapCheck155(Context c, Uri uri) throws Exception {
        String theirs = zipStrap(c.getContentResolver().openInputStream(uri)), mine = DayLog.lastAddr(c); if (mine == null || theirs.isEmpty() || theirs.equalsIgnoreCase(mine)) return;
        long now = System.currentTimeMillis(); String k = uri.toString(); if (k.equals(again155) && now - againAt155 < 600000L) { again155 = ""; return; }
        again155 = k; againAt155 = now; throw new Exception("this zip is from another strap, so it probably belongs in another copy of the app. Nothing was changed. If you do mean this one, pick it again within 10 minutes");
    }
    // 0.155.0 OTHERSTRAP end
    /** Restore only, after Backup.snapshotBefore: the zip's database is copied next to the live one (.restore.tmp, same length checked), the live journal files go,
     *  and the copy is renamed over the database in one step (a stop half way leaves the old database or the new one, never half of one). */
    private static void replaceDb(Context a, File dbIn) throws Exception {
        File db = a.getDatabasePath("daylog.db"); File tmp = new File(db.getPath() + ".restore.tmp");
        copy(dbIn, tmp); if (tmp.length() != dbIn.length() || ArchiveRead.crcOf(tmp) != ArchiveRead.crcOf(dbIn)) { SafeKeep.dropTemp(tmp); throw new Exception("the database copy did not come out the same"); }
        synchronized (DayLog.class) {                         // review S2 (R3): DayLog.db() and closeDb() lock DayLog.class, so nothing reopens the database until the new one is in place
            DayLog.closeDb();
            new File(db.getPath() + "-wal").delete(); new File(db.getPath() + "-shm").delete(); new File(db.getPath() + "-journal").delete();
            if (!tmp.renameTo(db)) { SafeKeep.dropTemp(tmp); throw new Exception("the database could not be replaced"); }
        }
        SafeKeep.dropTemp(dbIn);
    }

    /** Restore only, after Backup.snapshotBefore: each settings file of the zip is written next to the live one (.tmp) and renamed over it. */
    private static void replacePrefs(Context a, File prefsIn) throws Exception {
        File sp = new File(a.getApplicationInfo().dataDir, "shared_prefs"); sp.mkdirs(); File[] fs = prefsIn.listFiles();
        if (fs != null) java.util.Arrays.sort(fs, new java.util.Comparator<File>() { @Override public int compare(File x, File y) { boolean p = x.getName().equals(DayLog.PREFS + ".xml"), q = y.getName().equals(DayLog.PREFS + ".xml"); return p == q ? x.getName().compareTo(y.getName()) : p ? 1 : -1; } });      // the day-log settings last: a live write has the least time to land over them      // 0.155.0 PREFSLAST
        if (fs != null) for (File f : fs) { if (!f.isFile() || !f.getName().endsWith(".xml")) continue; File tmp = new File(sp, f.getName() + ".restore.tmp"); copy(f, tmp);
            if (tmp.length() != f.length() || !tmp.renameTo(new File(sp, f.getName()))) { SafeKeep.dropTemp(tmp); throw new Exception("could not write the setting " + f.getName()); } }
    }
}
