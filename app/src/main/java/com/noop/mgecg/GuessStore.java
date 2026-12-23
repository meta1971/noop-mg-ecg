package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) NEW. The sealed guess on the phone: one small text file, sealed_guess.tsv, in the app's own files folder (the one the normal backup mirrors), only ever added to
//   (GuessModel says what to add). tick() runs on Daily's thread (at most every ten minutes, while the logger's process runs), onLoad() on Today's load thread with the nights just worked out. No new alarm or
//   service, no database write, nothing to the strap. The nights are read (DayLog.nightStats, DayLog.today) only when a seal or an opening is due.

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

final class GuessStore {
    private GuessStore() {}

    static final String FILE = "sealed_guess.tsv", PREFS = "sealedguess";
    static final long RETRY_MS = 30L * 60000L;
    /** The file as last read (null before the first read in this process); the screens draw from this, never from the disk. */
    static volatile GuessModel.Book book;
    private static long triedSleep = -1L, triedMs = 0L;

    static File file(File dir) { return new File(dir, FILE); }
    private static File dir(Context c) { File d = c.getExternalFilesDir(null); return d != null ? d : c.getFilesDir(); }

    static String read(File f) throws java.io.IOException {
        if (!f.exists()) return "";
        InputStream in = new FileInputStream(f);
        try { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); return new String(o.toByteArray(), StandardCharsets.UTF_8); } finally { in.close(); }
    }
    /** Adds whole lines at the end; a cut-off last line (power lost while writing) is closed first, so it never runs into a new one. */
    static void append(File f, String before, List<String> lines) throws java.io.IOException {
        if (lines.isEmpty()) return;
        StringBuilder b = new StringBuilder(); if (before.isEmpty()) b.append(GuessModel.HEAD).append('\n'); else if (!before.endsWith("\n")) b.append('\n');
        for (String l : lines) b.append(l).append('\n');
        FileOutputStream o = new FileOutputStream(f, true);
        try { o.write(b.toString().getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); } finally { o.close(); }
    }

    /** Reads the file, adds what is due from these nights, and keeps the result for the screens. A file that cannot be read is left alone (nothing is written). */
    static synchronized void update(File f, List<GuessModel.Night> nights, long nowMs, long newestTs, long lastSleepTs, TimeZone tz) throws java.io.IOException {
        String t = read(f); GuessModel.Book b = GuessModel.parse(t);
        List<String> add = nights == null ? new ArrayList<String>() : GuessModel.due(b, nights, nowMs, newestTs, lastSleepTs, tz);
        if (!add.isEmpty()) { append(f, t, add); b = GuessModel.parse(read(f)); }
        book = b;
    }

    private static long max(Context c, String where) { Cursor q = DayLog.db(c).rawQuery("SELECT MAX(ts) FROM r18" + where, null); try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); } }
    private static GuessModel.Night of(TodayModel.NightStat s) { return new GuessModel.Night(s.bed, s.end, s.rmssd, s.tstH, s.partial); }

    /** From Daily's worker thread. Never throws. */
    static void tick(Context c) {
        try {
            File f = file(dir(c)); TimeZone tz = TimeZone.getDefault(); long now = System.currentTimeMillis();
            update(f, null, now, 0L, 0L, tz);
            long newest = max(c, ""), sleep = max(c, " WHERE state = 2");
            if (newest <= 0 || !GuessModel.needNights(book, now, newest, sleep, tz)) return;
            synchronized (GuessStore.class) { if (sleep == triedSleep && now - triedMs < RETRY_MS) return; triedSleep = sleep; triedMs = now; }
            SharedPreferences p = c.getSharedPreferences(Daily.PREFS, Context.MODE_PRIVATE); List<GuessModel.Night> ns = new ArrayList<>();
            for (TodayModel.NightStat s : DayLog.nightStats(c)) ns.add(of(s));
            TodayModel.Day d = DayLog.today(c, p.getInt("maxhr", 167), p.getFloat("goal", 8.0f));
            if (d != null && d.night != null) ns.add(of(TodayModel.statOf(d.night, d.spo2)));
            update(f, ns, System.currentTimeMillis(), newest, sleep, tz);
        } catch (Throwable ignored) { }
    }

    /** From Today's load thread, with the nights it just worked out (the latest night included). Never throws. */
    static void onLoad(Context c, HealthModel.Data d) {
        try {
            List<GuessModel.Night> ns = null; long sleep = 0L;
            if (d != null && d.nights != null && d.nowTs > 0) { ns = new ArrayList<>(); for (TodayModel.NightStat s : new ArrayList<>(d.nights)) ns.add(of(s)); sleep = max(c, " WHERE state = 2"); }
            update(file(dir(c)), ns, System.currentTimeMillis(), d == null ? 0L : d.nowTs, sleep, TimeZone.getDefault());
        } catch (Throwable ignored) { }
    }

    static String seen(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("seen", ""); }
    static void markSeen(Context c, String eve) { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("seen", eve).apply(); }
}
