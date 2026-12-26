package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (KEEPDB) a damaged day log is put aside, never deleted. Android's own handler deletes a database with one unreadable page (on opening and on any
//   query). Here daylog.db with its journal files is renamed to daylog_damaged_<date_time>.db in the same folder, then the app goes on with a new log and reads the strap files that are
//   still on the phone again. At most PER_DAY files a day: a later one that day takes the second place when it is larger, else it goes, so a failing phone memory cannot fill the phone.
//   One line in the app log, one sentence on Today and Storage until he hides it; until then no older backup is tidied away (the next weekly zip would hold the new, short log and replace
//   the good one). The night's safe keeping makes one checked copy of a put-aside file in Download/MGbackup/damaged when there is room.
//   CHECK is for copies that are only opened to look at them (backup and restore checks): the file stays as it is and the caller gets the error.

import android.content.Context;
import android.content.SharedPreferences;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

final class KeepDb implements DatabaseErrorHandler {
    static final String PREFS = "db_damaged", PRE = "daylog_damaged_", DIR = "damaged";
    static final int PER_DAY = 2;
    static final DatabaseErrorHandler CHECK = new DatabaseErrorHandler() { @Override public void onCorruption(SQLiteDatabase d) { } };

    private final Context c;
    private static final Set<SQLiteDatabase> SEEN = Collections.newSetFromMap(new WeakHashMap<SQLiteDatabase, Boolean>());
    KeepDb(Context x) { c = x.getApplicationContext(); }

    /** Any thread. A handle that was already dealt with and is closed must not put the NEW file aside (two readers can meet the same damage). */
    @Override public void onCorruption(SQLiteDatabase d) {
        synchronized (KeepDb.class) {
            boolean open = d.isOpen(); if (!open && SEEN.contains(d)) return; SEEN.add(d);
            long now = DayLog.nowMs(); String kept = null; long bytes = 0;
            try { File f = new File(d.getPath()); bytes = f.length(); kept = putAside(f, now); } catch (Throwable ignored) { }
            try { if (open) d.close(); } catch (Throwable ignored) { }
            if (kept == null) return;      // not moved: it stays where it is
            try { SharedPreferences dl = c.getSharedPreferences(DayLog.PREFS, Context.MODE_PRIVATE); SharedPreferences.Editor e = dl.edit(); for (String k : dl.getAll().keySet()) if (k.startsWith("ing_")) e.remove(k); e.commit(); } catch (Throwable ignored) { }      // the new log reads the strap files again
            try { new Thread(new Runnable() { @Override public void run() { DayLog.recountSoon(); } }, "keepdb").start(); } catch (Throwable ignored) { }      // its own thread: it takes the lock of DayLog.db, which a thread waiting for this one may hold
            if (kept.isEmpty()) return;      // over the day's limit: nothing more is said, so an error while saying it cannot come round again
            try { SharedPreferences.Editor e = p(c).edit(); if (!open(c)) e.putString("weekly", SafeKeep.p(c).getString("weekly_name", "")); e.putLong("ms", now).putString("name", kept).putLong("bytes", bytes).putBoolean("show", true).commit(); } catch (Throwable ignored) { }
            try { android.util.Log.e("MGEcg", "day log damaged, kept as " + kept); DayLog.addEventAsync(c, "storage", logLine(kept, bytes)); } catch (Throwable ignored) { }
        }
    }

    /** Renames db and its journals beside it. The new name; "" when the day's places are taken and this one is smaller (it goes); null when it could not be moved (it stays). */
    static String putAside(File db, long now) {
        if (!db.isFile()) return null; File dir = db.getParentFile(); String day = PRE + new SimpleDateFormat("yyyyMMdd", Locale.UK).format(new Date(now));
        List<String> today = new ArrayList<String>(); String[] all = dir.list(); if (all != null) for (String n : all) if (n.startsWith(day) && n.endsWith(".db")) today.add(n); Collections.sort(today);
        String name = day + new SimpleDateFormat("_HHmmss", Locale.UK).format(new Date(now)) + ".db"; for (int i = 2; new File(dir, name).exists(); i++) name = day + new SimpleDateFormat("_HHmmss", Locale.UK).format(new Date(now)) + "_" + i + ".db";
        boolean full = today.size() >= PER_DAY; if (full) { name = today.get(today.size() - 1); if (db.length() <= new File(dir, name).length()) { drop(db); return ""; } drop(new File(dir, name)); }
        File to = new File(dir, name); boolean wal = move(db, to, "-wal"); move(db, to, "-shm");      // the journal first: left alone beside a new file it would be read into it
        if (db.renameTo(to)) return full ? "" : name;
        if (wal) move(to, db, "-wal"); return null;
    }
    private static boolean move(File a, File b, String x) { File f = new File(a.getPath() + x); return f.isFile() && f.renameTo(new File(b.getPath() + x)); }
    private static void drop(File f) { for (String x : new String[] { "-wal", "-shm", "" }) SafeKeep.dropTemp(new File(f.getPath() + x)); }

    static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    /** True until he hides the sentence: then no older backup is tidied away. */
    static boolean open(Context c) { try { return p(c).getBoolean("show", false); } catch (Throwable t) { return false; } }
    static void hide(Context c) { try { if (open(c)) p(c).edit().putBoolean("show", false).commit(); } catch (Throwable ignored) { } }

    static String logLine(String name, long bytes) { return "the day log could not be read and was put aside as " + name + " (" + KeepRules.size(bytes) + "); a new one was started and the strap files on the phone are read again"; }
    static String sentence(long ms, boolean weekly) { return "The day log was damaged on " + new SimpleDateFormat("d MMM", Locale.UK).format(new Date(ms)) + ". It is kept" + (weekly ? ", and the weekly backup can be restored: Storage > Restore." : ". A backup zip can be restored: Storage > Restore."); }
    static final String MORE = "A new log was started, and the strap files still on the phone are read in again. Until you hide this, no older backup is tidied away.";

    /** The card for Today (a tap opens Storage) or Storage (with its Hide button). Null = nothing to say. */
    static View card(final android.app.Activity a, final Runnable hidden) {
        if (!open(a)) return null; final boolean onStorage = hidden != null; SharedPreferences q = p(a); int m = Math.round(HealthViews.dp(a, 16));
        final LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(HealthViews.glass(a, 18)); l.setPadding(m, m, m, m);
        l.addView(text(a, sentence(q.getLong("ms", 0L), !q.getString("weekly", "").isEmpty()), 14, HealthViews.INK));
        if (!onStorage) { l.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StorageScreen.show(a); } }); l.setContentDescription("Day log damaged and kept. Opens Storage"); return l; }
        String wk = q.getString("weekly", "");
        l.addView(text(a, MORE + (wk.isEmpty() ? "" : " To go back, pick " + wk + ": it was made before the damage.") + " The kept file: " + q.getString("name", "") + ", " + KeepRules.size(q.getLong("bytes", 0L)) + ".", 12, HealthViews.MUT), HeartGraph.lp(a, -1, -2, 6));
        TextView b = HeartGraph.pill(a, "Hide this", 0x1AFFFFFF, HealthViews.INK); b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { hide(a); hidden.run(); } }); l.addView(b, HeartGraph.lp(a, -2, -2, 12));
        return l;
    }
    private static TextView text(Context a, String s, int sp, int col) { TextView t = HeartGraph.label(a, s, sp, col, 400); t.setLineSpacing(0, 1.25f); return t; }

    /** The night (SafeKeep holds its lock): one checked copy of every put-aside file in Download/MGbackup/damaged, when there is room. Returns how many were made. */
    static int copyOut(Context c) {
        int n = 0; File[] fs = c.getDatabasePath("daylog.db").getParentFile().listFiles(); if (fs == null) return 0; Arrays.sort(fs); SharedPreferences sp = p(c);
        for (File f : fs) {
            String nm = f.getName(), key = "out_" + nm; if (!nm.startsWith(PRE) || nm.endsWith("-shm") || f.length() == 0 || sp.getLong(key, -1L) == f.length()) continue;
            if (!KeepRules.roomFor(SafeKeep.free(c), f.length())) continue;
            Uri u = null; boolean ok = false;
            try {
                u = Backup.create(c, DIR, nm + ".gz", "application/gzip"); byte[] b = new byte[65536]; int k;
                OutputStream os = new java.util.zip.GZIPOutputStream(Backup.open(c, u, true), 65536); InputStream in = new FileInputStream(f);
                try { while ((k = in.read(b)) > 0) os.write(b, 0, k); } finally { in.close(); os.close(); }
                java.util.zip.CRC32 crc = new java.util.zip.CRC32(); long len = 0; InputStream back = new java.util.zip.GZIPInputStream(SafeKeep.openIn(c, u), 65536);
                try { while ((k = back.read(b)) > 0) { crc.update(b, 0, k); len += k; } } finally { back.close(); }
                ok = Backup.finish(c, u) && len == f.length() && crc.getValue() == SafeKeep.crcOf(f);
            } catch (Throwable ignored) { }
            if (ok) { sp.edit().putLong(key, f.length()).commit(); n++; } else if (u != null) SafeKeep.dropPending(c, u);
        }
        return n;
    }
}
