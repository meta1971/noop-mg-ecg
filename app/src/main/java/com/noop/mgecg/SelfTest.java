package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) the ring-data row expects a day-load row only for a closed day that has records.
// FILE VERSION 0.151.0 (23 Dec 2026): (SIDEPROC) the process-exit row leaves out Android closing the light pages' or the self-check's own process.
// FILE VERSION 0.151.0 (23 Dec 2026): (REBUILDFLAG) the update self-test finishes a night rebuild that a restart cut off instead of waiting 15 minutes for a done line that never comes.
// FILE VERSION 0.149.0 (21 Dec 2026): (X) X1 (STABLE21 P5): the automatic update self-test does not run while a night rebuild is under way or still due: it waits for the rebuild's done line (polls every 15 s, at most 15 min), then 30 s more and any test already running, and logs why (SELFTEST_AUTO_DEFER wait / resume / gave_up).
// FILE VERSION 0.146.0 (18 Dec 2026): (F2A, F2C) autoAfterRebuild: after a night rebuild finished (DayLog's NIGHT_REBUILD done line) the self-test runs once by itself on its own daemon thread, 5 s later (log: SELFTEST_AUTO why=rebuild, the SELFTEST line, SELFTEST_ROW lines); the process-exit row passes the app's install / update time (PackageInfo.lastUpdateTime), so exits caused by an update are skipped (SelfTestLogic.exits).
// FILE VERSION 0.142.0 (16 Dec 2026): (AUTOTEST) autoRunIfDue: the first process of each new versionCode runs the test by itself on its own daemon thread, 60 s after the start, once; the result is kept as after a tap (the You tab shows it) and the log gets SELFTEST_AUTO, the SELFTEST line and a SELFTEST_ROW line for each row that warned or failed.
// FILE VERSION 0.124.0 (8 Dec 2026): NEW (stability item 3). The phone side of the one-tap self-test: reads the database, the storage, the strap link, the stored seconds of the last 24 h, Android's
//   exit history, CrashLog, the migration state and the ring data, and hands the plain values to SelfTestLogic. READ-ONLY: no strap command, no write to the day log, no export is made, no setting changes.
//   Run it on a worker thread (the queries read up to 86,400 stored seconds). It writes one line to the app log (SELFTEST PASS / WARN / FAIL ...; the log FILE exists only while the strap-link screen runs, otherwise Android's log holds it) and keeps the last result in preferences.
//   A check that throws becomes a FAIL row ("check could not run"), so a broken check is seen.

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.StatFs;

import java.io.File;
import java.util.List;

final class SelfTest {
    private SelfTest() {}

    static final String PREFS = "selftest";
    /** True while a run is going (the You tab is rebuilt at every load: the card reads this to keep one run at a time). */
    static volatile boolean running = false;

    static String version() { try { return BuildConfig.VERSION_NAME; } catch (Throwable t) { return "?"; } }
    static String copy() { try { return BaselineStore.appCopy(); } catch (Throwable t) { return "?"; } }

    private static SelfTestLogic.Row broke(String id, String label, Throwable t) {
        return new SelfTestLogic.Row(id, label, SelfTestLogic.FAIL, "check could not run: " + t.getClass().getSimpleName() + (t.getMessage() == null ? "" : " " + t.getMessage().replace('\n', ' ')));
    }

    private static long scalar(SQLiteDatabase d, String sql, String[] args, long dflt) {
        Cursor q = d.rawQuery(sql, args);
        try { return q.moveToFirst() && !q.isNull(0) ? q.getLong(0) : dflt; } finally { q.close(); }
    }

    /** The whole test. Worker thread only. */
    static List<SelfTestLogic.Row> run(Context ctx) {
        final Context c = ctx.getApplicationContext();
        List<SelfTestLogic.Row> rows = SelfTestLogic.newList();
        long nowMs = System.currentTimeMillis(), nowS = nowMs / 1000L;
        boolean loggerOn = false;
        try { loggerOn = DayLog.enabled(c); } catch (Throwable ignored) { }
        long first = 0L, last = 0L; boolean haveRecords = false; SQLiteDatabase d = null;

        // 1 database
        try {
            d = DayLog.db(c);
            first = scalar(d, "SELECT MIN(ts) FROM r18", null, 0L);
            last = scalar(d, "SELECT MAX(ts) FROM r18", null, 0L);
            haveRecords = last > 0L;
            rows.add(SelfTestLogic.database(null, first, last, nowS));
        } catch (Throwable t) { rows.add(SelfTestLogic.database(t.getClass().getSimpleName() + (t.getMessage() == null ? "" : " " + t.getMessage().replace('\n', ' ')), 0L, 0L, nowS)); }

        // 2 storage
        try {
            long free = new StatFs(c.getFilesDir().getAbsolutePath()).getAvailableBytes();
            long dbBytes = 0L; try { File f = c.getDatabasePath("daylog.db"); if (f != null && f.exists()) dbBytes = f.length(); } catch (Throwable ignored) { }
            rows.add(SelfTestLogic.storage(free, dbBytes));
        } catch (Throwable t) { rows.add(broke("space", "Storage", t)); }

        // 3 strap link
        try {
            LinkState.Info li = MainActivity.linkState(c);
            rows.add(SelfTestLogic.link(loggerOn, li == null ? 2 : li.level, li == null ? "no link state" : li.title, li == null ? "" : li.detail));
        } catch (Throwable t) { rows.add(broke("link", "Strap link", t)); }

        // 4 logger survival (the stored seconds of the last 24 h) and 5 battery
        try {
            long[] ts = new long[0]; int n = 0;
            if (d != null && haveRecords) {
                long since = nowS - SelfTestLogic.DAY_S;
                Cursor q = d.rawQuery("SELECT ts FROM r18 WHERE ts >= ? ORDER BY ts", new String[] { String.valueOf(since) });
                try {
                    ts = new long[Math.max(16, q.getCount())];
                    while (q.moveToNext() && n < ts.length) ts[n++] = q.getLong(0);
                } finally { q.close(); }
            }
            rows.add(SelfTestLogic.logger(loggerOn, ts, n, nowS));
        } catch (Throwable t) { rows.add(broke("logger", "Logger survival", t)); }
        try { rows.add(SelfTestLogic.battery(KeepAlive.batteryExempt(c))); } catch (Throwable t) { rows.add(broke("batt", "Battery optimisation", t)); }

        // 6 process exits (read only: ProcExit.check would move its own seen marker)
        try {
            int api = Build.VERSION.SDK_INT; int[] rs = new int[0]; long[] tm = new long[0]; int n = 0;
            if (api >= 30) {
                ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
                List<ApplicationExitInfo> l = am == null ? null : am.getHistoricalProcessExitReasons(c.getPackageName(), 0, 30);
                // was: if (l != null) { rs = new int[l.size()]; tm = new long[l.size()]; for (ApplicationExitInfo e : l) { rs[n] = e.getReason(); tm[n] = e.getTimestamp(); n++; } }      // 0.151.0 SIDEPROC (was)
                if (l != null) { rs = new int[l.size()]; tm = new long[l.size()]; for (ApplicationExitInfo e : l) { if (SelfTestLogic.sideExit(e.getProcessName(), e.getReason())) continue; rs[n] = e.getReason(); tm[n] = e.getTimestamp(); n++; } }      // 0.151.0 SIDEPROC
            }
            // was: rows.add(SelfTestLogic.exits(api, rs, tm, n, nowMs));      // 0.146.0 F2C (was)
            long inst = 0L; try { inst = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime; } catch (Throwable ignored) { }      // 0.146.0 F2C: the install / update time (0 = unknown)
            rows.add(SelfTestLogic.exits(api, rs, tm, n, nowMs, inst));      // 0.146.0 F2C: exits within 120 s of it, or reason 15 / 16, are not counted
        } catch (Throwable t) { rows.add(broke("exits", "Process exits", t)); }

        // 7 last crash
        try {
            SharedPreferences cp = c.getSharedPreferences("crashlog", Context.MODE_PRIVATE);
            rows.add(SelfTestLogic.crash(CrashLog.last(c), cp.getLong("at_ms", 0L), nowMs));
        } catch (Throwable t) { rows.add(broke("crash", "Last crash", t)); }

        // 8 migrations
        try {
            int stored = c.getSharedPreferences("daylog_meta", Context.MODE_PRIVATE).getInt("night_rule", 0);
            int miss = -1; long stress = -1L;
            if (d != null && haveRecords) {
                try { if (scalar(d, "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'day_load'", null, 0L) > 0L) miss = DayLoad.missing(d, last); } catch (Throwable ignored) { }      // only when the table exists: DayLoad.missing() begins with its own CREATE TABLE IF NOT EXISTS, which this test must not run on a phone that lacks the table
                try { stress = scalar(d, "SELECT COUNT(*) FROM stress_min WHERE t >= ?", new String[] { String.valueOf(last - 14L * SelfTestLogic.DAY_S) }, 0L); } catch (Throwable ignored) { }
            }
            rows.add(SelfTestLogic.migrations(stored, DayLog.NIGHT_RULE, miss, stress, haveRecords));
        } catch (Throwable t) { rows.add(broke("migr", "Migrations", t)); }

        // 9 ring data: last night's row and the day-load rows of the last two closed days
        try {
            boolean night = false; int dl = 0; int wanted = 2;
            if (d != null && haveRecords) {
                long today = TodayModel.dayStartOf(last), y1 = DayLoad.shift(today, -1), y2 = DayLoad.shift(today, -2);
                night = scalar(d, "SELECT MAX(bed) FROM night_stats", null, 0L) >= today - 3L * SelfTestLogic.DAY_S;      // night_stats keeps only EARLIER nights (the newest cluster is the night being scored): an earlier night stored within 3 days
                try {
                    dl += scalar(d, "SELECT COUNT(*) FROM day_load WHERE day = ?", new String[] { String.valueOf(y1) }, 0L) > 0L ? 1 : 0;
                    dl += scalar(d, "SELECT COUNT(*) FROM day_load WHERE day = ?", new String[] { String.valueOf(y2) }, 0L) > 0L ? 1 : 0;
                    wanted = (DayLoad.any(d, y1, today) ? 1 : 0) + (DayLoad.any(d, y2, y1) ? 1 : 0);      // 0.151.1 DATAFIX
                } catch (Throwable ignored) { }
            }
            rows.add(SelfTestLogic.ringsData(haveRecords, night, dl, wanted));
        } catch (Throwable t) { rows.add(broke("rings", "Ring data", t)); }

        // 10 export (the newest of this run of the app; no export is made here)
        try {
            ExportJob.Snap s = ExportJob.snapshot();
            boolean have = s != null && (s.running || s.updatedMs > 0L);
            rows.add(SelfTestLogic.export(have, s != null && s.running, s != null && s.ok, s == null ? "" : s.result, s == null ? 0L : s.updatedMs, nowMs));
        } catch (Throwable t) { rows.add(broke("export", "Data export", t)); }

        return rows;
    }

    /** Runs the test, writes the log line and keeps the result; returns the rows. Worker thread only. */
    static List<SelfTestLogic.Row> runAndRecord(Context ctx) {
        if (running) return SelfTestLogic.newList();
        running = true;
        try {
            List<SelfTestLogic.Row> rows = run(ctx);
            long nowS = System.currentTimeMillis() / 1000L;
            String line = SelfTestLogic.line(version(), copy(), rows);
            try { MainActivity.appLog(line); } catch (Throwable ignored) { }
            try { ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("at_s", nowS).putString("line", line).putString("text", SelfTestLogic.text(version(), copy(), nowS, rows)).apply(); } catch (Throwable ignored) { }
            return rows;
        } finally { running = false; }
    }

    private static final java.util.concurrent.atomic.AtomicBoolean AUTO_STARTED = new java.util.concurrent.atomic.AtomicBoolean(false);
    /** 0.142.0 (AUTOTEST): wait this long after the process starts, so the first screen and the first night rebuild are not slowed by it. */
    static final long AUTO_DELAY_MS = 60_000L;
    // 0.149.0 X begin
    /** 0.149.0 (X1, STABLE21 P5): while a night rebuild is under way or due, the automatic run polls every AUTO_REBUILD_POLL_MS, at most AUTO_REBUILD_MAX_MS (a phone rebuild of
     *  79 nights at rule 16 took about 1.4 s a night), then waits AUTO_AFTER_REBUILD_MS more (the rebuild's own test, autoAfterRebuild, starts 5 s after the done line). */
    static final long AUTO_REBUILD_POLL_MS = 15_000L, AUTO_REBUILD_MAX_MS = 15L * 60_000L, AUTO_AFTER_REBUILD_MS = 30_000L;
    // 0.149.0 X end

    /** The first process of each new versionCode runs the self-test by itself (once per process, once per version; read-only like the tap). Returns at once: the work is on its own daemon thread
     *  (application context only, so no screen is held for the 60 s wait) that sleeps AUTO_DELAY_MS first. A run that is cut short (the process ends) is not marked done, so the next start runs it.
     *  Like a tap it rewrites this class's own preferences (at_s, line, text); the log lines go to the app log only while a screen's log file exists in the process (the result is also on the You tab). Never throws. */
    static void autoRunIfDue(Context ctx) {
        try {
            final Context c = ctx.getApplicationContext();
            final int code = BuildConfig.VERSION_CODE;
            final SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            final int ran = p.getInt("auto_code", 0);
            if (!SelfTestLogic.autoDue(ran, code)) return;
            if (!AUTO_STARTED.compareAndSet(false, true)) return;
            Thread t = new Thread(new Runnable() { @Override public void run() {
                try {
                    try { Thread.sleep(AUTO_DELAY_MS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                    SharedPreferences dm = c.getSharedPreferences("daylog_meta", Context.MODE_PRIVATE);
                    // 0.149.0 X begin
                    if (SelfTestLogic.rebuildBusy(dm.getInt("night_rule", 0), DayLog.NIGHT_RULE, dm.getString("rebuild_last", ""))) {      // X1 (STABLE21 P5): not during a night rebuild
                        final SharedPreferences dmx = dm;
                        try { MainActivity.appLog(SelfTestLogic.deferLine("wait", dm.getInt("night_rule", 0), DayLog.NIGHT_RULE, dm.getString("rebuild_last", ""), AUTO_DELAY_MS / 1000L)); } catch (Throwable ignored) { }
                        if (SelfTestLogic.cutRebuild(dm.getString("rebuild_last", "")) >= 0) DayLog.nightStats(c);      // 0.151.0 REBUILDFLAG: a rebuild cut off by a restart is finished here (this thread, before the wait); one that is running is only waited for (its lock)
                        SelfTestLogic.Nap nap = new SelfTestLogic.Nap() { @Override public boolean nap(long ms) { try { Thread.sleep(ms); return true; } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; } } };
                        long w = SelfTestLogic.waitRebuild(new SelfTestLogic.Busy() { @Override public boolean busy() { return SelfTestLogic.rebuildBusy(dmx.getInt("night_rule", 0), DayLog.NIGHT_RULE, dmx.getString("rebuild_last", "")); } }, nap, AUTO_REBUILD_POLL_MS, AUTO_REBUILD_MAX_MS);
                        if (w < 0) return;      // interrupted: not marked done, the next start runs it
                        boolean still = SelfTestLogic.rebuildBusy(dm.getInt("night_rule", 0), DayLog.NIGHT_RULE, dm.getString("rebuild_last", ""));
                        if (!still) { if (!nap.nap(AUTO_AFTER_REBUILD_MS)) return; w += AUTO_AFTER_REBUILD_MS; for (int i = 0; i < 6 && running; i++) { if (!nap.nap(10_000L)) return; w += 10_000L; } }
                        try { MainActivity.appLog(SelfTestLogic.deferLine(still ? "gave_up" : "resume", dm.getInt("night_rule", 0), DayLog.NIGHT_RULE, dm.getString("rebuild_last", ""), (AUTO_DELAY_MS + w) / 1000L)); } catch (Throwable ignored) { }
                    }
                    // 0.149.0 X end
                    String why = SelfTestLogic.autoLine(ran, code, dm.getInt("night_rule", 0), DayLog.NIGHT_RULE, dm.getString("rebuild_last", ""));
                    try { MainActivity.appLog(why); } catch (Throwable ignored) { }
                    List<SelfTestLogic.Row> rows = runAndRecord(c);
                    if (rows.isEmpty()) return;      // another run was going: try again at the next start
                    for (String l : SelfTestLogic.detailLines(rows)) { try { MainActivity.appLog(l); } catch (Throwable ignored) { } }
                    p.edit().putInt("auto_code", code).apply();
                } catch (Throwable ignored) { }
            } }, "selftest-auto");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) { }
    }

    // 0.146.0 F2A begin
    /** 0.146.0 (F2a): the done line of the last rebuild run here (once per rebuild in this process; the rebuild itself happens once per night-rule change). */
    private static String rebuildTested = null;
    /** 0.146.0 (F2a): wait this long after the rebuild, so the screen that asked for the nights gets them first. */
    static final long REBUILD_DELAY_MS = 5_000L;

    /** 0.146.0 (F2a): DayLog calls this right after its 'NIGHT_REBUILD done' line. Runs the self-test once for that rebuild (read-only, like a tap) on its own daemon thread,
     *  REBUILD_DELAY_MS later, waiting up to 60 s for a run already going; log: SELFTEST_AUTO why=rebuild, the SELFTEST line, a SELFTEST_ROW line per warned or failed row.
     *  Application context only. Returns at once; never throws. Not reached while NIGHT_RULE stays 16 (no rebuild), except on a phone whose stored rule is behind. */
    static void autoAfterRebuild(Context cx) {
        try {
            final Context c = cx.getApplicationContext();
            final SharedPreferences dm = c.getSharedPreferences("daylog_meta", Context.MODE_PRIVATE);
            final String done = dm.getString("rebuild_last", "");
            synchronized (SelfTest.class) { if (!SelfTestLogic.rebuildTestDue(done, rebuildTested)) return; rebuildTested = done; }
            Thread t = new Thread(new Runnable() { @Override public void run() {
                try {
                    try { Thread.sleep(REBUILD_DELAY_MS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                    for (int i = 0; i < 6 && running; i++) { try { Thread.sleep(10_000L); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; } }
                    try { MainActivity.appLog(SelfTestLogic.rebuildAutoLine(dm.getInt("night_rule", 0), DayLog.NIGHT_RULE, done)); } catch (Throwable ignored) { }
                    List<SelfTestLogic.Row> rows = runAndRecord(c);
                    for (String l : SelfTestLogic.detailLines(rows)) { try { MainActivity.appLog(l); } catch (Throwable ignored) { } }
                } catch (Throwable ignored) { }
            } }, "selftest-rebuild");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) { }
    }

    // 0.146.0 F2A end
    /** "Last run 21:40 (3 min ago): PASS" or "Not run yet in this copy." */
    static String lastSummary(Context c) {
        try {
            SharedPreferences p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long at = p.getLong("at_s", 0L); String line = p.getString("line", "");
            if (at <= 0L || line.isEmpty()) return "Not run yet in this copy.";
            String[] w = line.split(" ");
            return "Last run " + SelfTestLogic.clock(at) + " (" + SelfTestLogic.ageWords(System.currentTimeMillis() / 1000L - at) + " ago): " + (w.length > 1 ? w[1] : "?");
        } catch (Throwable t) { return "Not run yet in this copy."; }
    }

    static String lastText(Context c) {
        try { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("text", ""); } catch (Throwable t) { return ""; }
    }
}
