package com.noop.mgecg;
// FILE VERSION 0.151.0 (23 Dec 2026): (REBUILDFLAG) a night rebuild that was cut off when the app was closed is finished by the next nights call and gets its done line. No night value, rule or table changes (NIGHT_RULE 18).
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) NIGHT_RULE 18 (night rule 17 + M1 the sleep-start credit shown as light sleep, N the placement in the stager cache key without lead-run / lab readings): stored nights (night_stats) are rebuilt once by the existing path; RhythmData.REST_RULE 8 with it. Nothing else in the file changes.
// FILE VERSION 0.149.0 (21 Dec 2026): (R) NIGHT_RULE 17 (STAGER2 on strap-only nights + the sleep-onset frame): stored nights (night_stats) are rebuilt once by the existing path (delete on a higher rule, then nightStatsLocked works each night out again; the NIGHT_REBUILD lines log it). RhythmData.REST_RULE unchanged (SPEC 0.149.0). Nothing else in the file changes.
// FILE VERSION 0.146.0 (18 Dec 2026): (E1REM, F2A) two calls only: a night staged by the night_stats rebuild also keeps its REM latency in SleepArch's display cache (preferences rem_lat; the table and its values are unchanged), and after the NIGHT_REBUILD done line the self-test runs once by itself (SelfTest.autoAfterRebuild). NIGHT_RULE stays 16.
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) in copy H the strap day logger is never on: enabled() is false and setEnabled() does nothing, so no MG logger service, alarm or boot restart (copyhaudit fix); the Polar H10 recorder runs DayLogService on its own (PolarH10.wanted), whose notification still carries a 'Pull now' action that does nothing in copy H (MainActivity.requestPull returns; DayLogService untouched, review 145 NIT 7). A no-op in A, B and C.
// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) words only: the night report says the strap's states come from movement alone, the 10.5-min stillness wait, what the up state is and how long it lasts, and night rule 16's credit in plain words (replacing the old arm wording and 'quiet still stretches').
// FILE VERSION 0.144.0 (17 Dec 2026): (RULE16) NIGHT_RULE 16: stored nights are rebuilt once with SleepNight night rule 16 (the in-night credit of a quiet non-SLEEP stretch: no 30-min cap, under 3 h, walking <= min(5 %, 90 s), heart rate within 3 bpm of the local sleep heart rate); the NIGHT_REBUILD start / done lines of 0.142.0 log it. Nothing else in the rebuild path changes.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) NIGHT_RULE 15: stored nights are rebuilt once with SleepNight night rule 15 (night breathing: per 5-min window the optical f^2 estimate when clear, else the wrist estimate when clear; the night value = the median of the hourly medians; NIGHTBR167 ADOPT M1). night_stats unchanged (br holds the new value).
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 BREATHFUSE) NIGHT_RULE 14: stored nights are rebuilt once with SleepNight night rule 14 (night breathing = optical clear windows plus wrist-gravity clear windows where optical is not clear). night_stats unchanged (br holds the new value; the window counts are not stored).
// FILE VERSION 0.138.0 (14 Dec 2026): (0.138.0 SPLITFIX) NIGHT_RULE 13: stored nights are rebuilt once with SleepNight night rule 13 (the night split fix, SleepNight.splitFix: a kept night takes in a close sleep block before / after it).
// FILE VERSION 0.129.1 (10 Dec 2026): (SPO2MARK) NIGHT_RULE 12: stored nights are rebuilt once with the corrected SpO2 window rule (R18Codec.spo2Window). The 24-h summary counts SpO2 windows with Spo2.windows (one count; the edge count had no gap test) and drops 'sleep-only'.

// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) the history ingest no longer calls StorageScreen.autoTrim (removed): nothing deletes H10 ECG files after a pull. Nothing else changed.
// FILE VERSION 0.123.0 (8 Dec 2026): (EXPORTFIX) the two night texts ask MIN(ts) and MAX(ts) of r18 as two sub-queries: "SELECT MIN(ts), MAX(ts)" in one select is a full table scan in SQLite (0.5 s desktop on 3.96 M rows, seconds on a phone, holding the database), each alone is a primary-key lookup. Same values.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): NIGHT_RULE 11: night_stats gains end_ts, first_sleep, low_ts, cover (beat coverage %), deep_min, rem_min, light_min, wake_min (Recovery v2,
//   Fatigue v2); the stored nights are rebuilt ONCE on the worker thread that first calls nightStats (as 0.122.0's rule 10; no other night number changes). The day-load history
//   (table day_load, DayLoad) is opened, back-filled and closed by DayLoad on the same worker threads; nothing here runs on the UI thread.
// FILE VERSION 0.142.0 (16 Dec 2026): (REBUILDLOG) the call that finds the stored night rule behind NIGHT_RULE writes a NIGHT_REBUILD start line, and a done (or error) line with the nights worked out and the milliseconds, to the app log and to daylog_meta rebuild_last (SelfTestLogic.nightRebuildLine). Insertions tagged '// 0.142.0 REBUILDLOG' only (UpdateCheckTest.un142 strips them: the 0.141.0 file byte for byte). No rule, stored value or query changes.
// FILE VERSION 0.122.0 (7 Dec 2026): (INT122) NIGHT_RULE 10 = B122-N1's and B122-N2's night_rule 9 together (each part alone bumped 8 -> 9); stored nights are rebuilt once.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N1, AUD-TRENDS F4 F5 F7) night_rule 9 (SleepNight night rule 9: frame bridge, main cluster, gap bridge, doze share, strap-off join).
//   ingest() drops records stamped before 2024 or more than 10 min after the phone's clock (as StrapEvents and Export summary do) and notes the new r18 seconds' range;
//   scanNewFiles() ingests the history files oldest first and once removes r18 rows already stored with a future stamp (logged). night_stats gains n_rec (the records of
//   the night's window when it was stored) and partial: a stored night whose window gained records since (that range) is worked out again.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) night_rule 9: stored nights are rebuilt once (resting rate, breathing, skin and SpO2 now come from the night's asleep seconds, SleepNight
//   vitals; SpO2 by Spo2's gated rule: nightStats stores the night's own Spo2 summary). today(): TodayModel.refreshNight after the p60 rule (the vitals follow the mask). summary():
//   the 24-h SpO2 line is Spo2's alone (the ungated 'median value' of byte 82 70-100 is gone), skin needs skinOk.
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) night_rule 8 (NIGHT_RULE): stored nights are rebuilt once with the p60 rule (HealthModel.stagerWake: asleep minus sleep stager
//   V3's sure wake after first sleep; one V3 run per stored night, on the caller's worker thread, cached), one rebuild at a time (NIGHTS_LOCK). today(), sleepReport() and
//   sleepSeries() apply the same rule to their nights, so every screen and the morning note read one asleep figure. Table layout unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): (SL13) table r26 keeps the strap's pulse-wave snapshots (layout 26, 88 B, 25 Hz green; before, other_rec kept only ts / ver / len
//   and the waveform was lost): created IF NOT EXISTS in Helper.onOpen (new, old and restored files alike; the database version stays 4), written in ingest() in the
//   same transaction as other_rec (EXEC thread), rows older than 30 days deleted after an ingest at most every 6 hours (as live_hr), read by r26Rows / r26Count /
//   pulseSnapshots (PulseWave). The backup copies the whole file, so r26 travels with it. other_rec, r18 and aux_sec are written exactly as before.

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * All-day logger store. The strap already records one summary record per second (R18) in its own flash; the logger
 * pulls that history on a schedule, keeps every raw capture file, decodes the per-second records into a small SQLite
 * database, and adds what the strap cannot know: markers (caffeine, meals, workouts, symptoms), cuff readings, the
 * strap battery, and the phone's own light and air pressure, so everything can be lined up by time later.
 * RESEARCH ONLY, not a medical record.
 */
final class DayLog {
    private DayLog() {}

    static final String PREFS = "daylog";
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    /** 0.113.0: small database jobs moved off the main thread (the notification text, Today's journal insert and list, the phone light / pressure insert).
     *  One thread, so an insert queued before a read is seen by that read. Never used for long scans. */
    private static final ExecutorService BG = Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
        @Override public Thread newThread(Runnable r) { Thread t = new Thread(r, "daylog-bg"); t.setDaemon(true); return t; }
    });
    private static Helper helper;
    private static volatile String lastIngestNote = "";

    /** 0.113.0: runs r on the "daylog-bg" thread (exceptions are swallowed, as the callers did before). */
    static void bg(final Runnable r) {
        try { BG.execute(new Runnable() { @Override public void run() { try { r.run(); } catch (Throwable ignored) { } } }); } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ settings
    private static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    // was: static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }      // 0.145.0 COPYH (was)
    static boolean enabled(Context c) { return !BuildConfig.COPY_H && p(c).getBoolean("enabled", false); }      // 0.145.0 COPYH: copy H: the strap logger is never on
    // was: static void setEnabled(Context c, boolean on) { p(c).edit().putBoolean("enabled", on).apply(); }      // 0.145.0 COPYH (was)
    static void setEnabled(Context c, boolean on) { if (BuildConfig.COPY_H) return; p(c).edit().putBoolean("enabled", on).apply(); }      // 0.145.0 COPYH
    static int intervalMin(Context c) { return p(c).getInt("interval", 30); }
    static void setIntervalMin(Context c, int m) { p(c).edit().putInt("interval", m).apply(); }
    static String lastAddr(Context c) { return p(c).getString("addr", null); }
    static void setLastAddr(Context c, String a) { if (a != null) p(c).edit().putString("addr", a).apply(); }
    static long lastPullMs(Context c) { return p(c).getLong("lastPull", 0L); }
    static void setLastPullMs(Context c, long ms) { p(c).edit().putLong("lastPull", ms).apply(); }

    // ------------------------------------------------------------------ database
    /** 0.119.0: pulse-wave snapshots (layout 26): strap second, record counter, run number, the whole 88-byte record. */
    static final String SQL_CREATE_R26 = "CREATE TABLE IF NOT EXISTS r26 (ts INTEGER, idx INTEGER, run INTEGER, rec BLOB, PRIMARY KEY (ts, idx))";
    static final long R26_KEEP_S = 30L * 86400L, R26_PRUNE_MS = 6L * 3600L * 1000L;
    private static long lastR26PruneMs = 0L;

    private static final class Helper extends SQLiteOpenHelper {
        Helper(Context c) {
            // was: super(c.getApplicationContext(), "daylog.db", null, 4);      // 0.155.0 KEEPDB (was)
            super(c.getApplicationContext(), "daylog.db", null, 4, new KeepDb(c));      // 0.155.0 KEEPDB
            // 0.135.0 (STABILITY): write-ahead logging, set before the first getWritableDatabase: readers get their own connections (pool of up to about 4) and no longer
            // queue behind an ingest, a backup copy or another reader (the 7 Dec stall: the main thread in SQLiteConnectionPool.waitForConnection behind the one connection).
            // Writes still go one at a time through the primary connection. Adds the files daylog.db-wal / daylog.db-shm next to daylog.db; tables and rows are unchanged.
            setWriteAheadLoggingEnabled(true);
        }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE r18 (ts INTEGER PRIMARY KEY, hr INTEGER, state INTEGER, skin REAL, b82 INTEGER, steps INTEGER, act INTEGER, rec BLOB)");
            db.execSQL("CREATE TABLE other_rec (ts INTEGER, ver INTEGER, len INTEGER, PRIMARY KEY (ts, ver))");
            db.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY AUTOINCREMENT, ms INTEGER, kind TEXT, text TEXT)");
            db.execSQL("CREATE INDEX events_ms ON events (ms)");
            createV2(db);
            createV3(db);
        }
        @Override public void onUpgrade(SQLiteDatabase db, int o, int n) { if (o < 2) createV2(db); if (o < 3) createV3(db); if (o < 4) db.execSQL("DELETE FROM night_stats"); }   // 0.11.1: R-R words are milliseconds, so cached nightly RMSSD must be recomputed
        /** 0.119.0: every open (new file, old file, a file put back by a restore) gets table r26 if it lacks it. The version number stays 4, so an older
         *  build can still open the file (it ignores the extra table; a higher version would make an older build refuse it). */
        @Override public void onOpen(SQLiteDatabase db) { try { db.execSQL(SQL_CREATE_R26); } catch (Throwable ignored) { } nightCols(db); }
        /** v3 (0.11.0): every notification from the strap's standard Heart Rate service, beat-interval words kept raw. */
        private void createV3(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS live_hr (ms INTEGER PRIMARY KEY, hr INTEGER, flags INTEGER, rr TEXT)");
        }
        /** v2: one row per second of the stored-ECG companions (R21 motion, R20 optical), and cached per-night numbers. */
        private void createV2(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS aux_sec (ts INTEGER PRIMARY KEY, acc_sd REAL, acc_mean REAL, gyro_dps REAL, green_ma REAL, green_dc REAL, green_sd REAL, amb_dc REAL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS night_stats (bed INTEGER PRIMARY KEY, tst_h REAL, hr_low5 REAL, rmssd REAL, skin REAL, br REAL, spo2 INTEGER)");
        }
    }

    /** 0.122.0 (F5, F7): night_stats gets n_rec (records of the night's window when stored) and partial (1 = records cover under 90 % of the night) on every open if it lacks
     *  them (new, old and restored files; the version stays 4, an older build ignores the columns). */
    static void nightCols(SQLiteDatabase db) {
        boolean ok = false;
        try {
            boolean nRec = false, part = false;
            Cursor q = db.rawQuery("PRAGMA table_info(night_stats)", null);
            try { while (q.moveToNext()) { String c = q.getString(1); if ("n_rec".equals(c)) nRec = true; else if ("partial".equals(c)) part = true; } } finally { q.close(); }
            if (!nRec) db.execSQL("ALTER TABLE night_stats ADD COLUMN n_rec INTEGER");
            if (!part) db.execSQL("ALTER TABLE night_stats ADD COLUMN partial INTEGER");
            ok = true;
        } catch (Throwable ignored) { }
        nightColsOk = ok;
        boolean ok2 = false;                                              // 0.123.0 (NIGHT_RULE 11): the night's end, first sleep, low time, beat coverage, V3's stage minutes
        try {
            java.util.HashSet<String> have = new java.util.HashSet<String>();
            Cursor q = db.rawQuery("PRAGMA table_info(night_stats)", null);
            try { while (q.moveToNext()) have.add(q.getString(1)); } finally { q.close(); }
            for (String[] col : COLS_123) if (!have.contains(col[0])) db.execSQL("ALTER TABLE night_stats ADD COLUMN " + col[0] + " " + col[1]);
            ok2 = true;
        } catch (Throwable ignored) { }
        nightCols123 = ok2;
        try { DayLoad.create(db); } catch (Throwable ignored) { }       // 0.123.0: the day-load history table (empty until DayLoad back-fills it on a worker thread)
    }

    /** 0.123.0: the columns NIGHT_RULE 11 adds to night_stats. */
    static final String[][] COLS_123 = { {"end_ts", "INTEGER"}, {"first_sleep", "INTEGER"}, {"low_ts", "INTEGER"}, {"cover", "REAL"}, {"deep_min", "REAL"}, {"rem_min", "REAL"}, {"light_min", "REAL"}, {"wake_min", "REAL"} };
    private static volatile boolean nightCols123 = false;

    /** False when the two columns could not be added: nightStats then reads and writes the 0.121.0 columns only (no refresh, no partial). */
    private static volatile boolean nightColsOk = false;

    // ------------------------------------------------------------------ 0.122.0 (F4, F7): the clock gate and the range of new records
    /** 0.122.0 (F4): records stamped before 1 Jan 2024 00:00 UTC or more than FUTURE_S after the phone's clock are dropped at ingest (the strap clock jumped to 2067 nine
     *  times in September; StrapEvents and Export summary already drop such stamps). */
    static final long TS_MIN = 1704067200L, FUTURE_S = 600L;

    /** The phone's clock (ms). Tests on fixtures dated after the test machine's clock set -Dmg.now_ms; on the phone the property is never set. */
    static long nowMs() { long o = Long.getLong("mg.now_ms", 0L); return o > 0 ? o : System.currentTimeMillis(); }

    static boolean tsOk(long ts, long nowMs) { return ts >= TS_MIN && ts <= nowMs / 1000L + FUTURE_S; }

    /** 0.122.0 (F4): records the last ingest() dropped by the clock gate (ingest runs on one thread, EXEC). */
    static volatile int lastDropped;

    /** 0.122.0 (F7): the strap seconds of r18 rows added since nightStats last looked: {lo, hi}, {0, 0} when none. Kept in prefs (a restart keeps it). */
    static synchronized long[] newRange(Context c) { SharedPreferences p = p(c); return new long[] {p.getLong("ns_new_lo", 0L), p.getLong("ns_new_hi", 0L)}; }

    static synchronized void addNewRange(Context c, long lo, long hi) {
        if (lo <= 0 || hi < lo) return;
        long[] r = newRange(c);
        p(c).edit().putLong("ns_new_lo", r[0] > 0 ? Math.min(r[0], lo) : lo).putLong("ns_new_hi", Math.max(r[1], hi)).commit();
    }

    /** Clears the range nightStats has dealt with; a range that grew meanwhile (an ingest on the other thread) is kept for the next look. */
    static synchronized void clearNewRange(Context c, long[] seen) {
        long[] r = newRange(c);
        if (r[0] == seen[0] && r[1] == seen[1]) p(c).edit().remove("ns_new_lo").remove("ns_new_hi").commit();
    }

    /** 0.122.0 (F4): deletes r18 rows stamped more than FUTURE_S after the phone's clock (once per install: prefs r18_future_clean). Returns the rows deleted, -1 on error. */
    static int cleanFuture(Context c) {
        try {
            int n = db(c).delete("r18", "ts > ?", new String[] {String.valueOf(nowMs() / 1000L + FUTURE_S)});
            if (n > 0) recountSoon();
            return n;
        } catch (Throwable t) { return -1; }
    }

    /** 0.36.0: closes the database handle (used before a restore replaces the file). */
    static synchronized void closeDb() { try { if (helper != null) helper.close(); } catch (Throwable ignored) { } helper = null; cntN = -1; cntGen++; }      // 0.113.0: a restored file is counted again

    static synchronized SQLiteDatabase db(Context c) {
        if (helper == null) helper = new Helper(c);
        SQLiteDatabase d = helper.getWritableDatabase();
        if (!sleepIndexAsked) ensureSleepIndex(c);                         // 0.135.0 (STABILITY): only queues the one-time index build on EXEC (never builds here)
        return d;
    }

    // ------------------------------------------------------------------ 0.135.0 (STABILITY): the sleep-seconds index
    /** 0.135.0 (STABILITY): a partial index over the SLEEP seconds of r18 (an index, not a column: the r18 table and its rows are unchanged). nightStats, sleepReport,
     *  sleepSeries ('SELECT ts FROM r18 WHERE state = 2 ORDER BY ts'), Daily and AlertWatch ('SELECT MAX(ts) FROM r18 WHERE state = 2') and the other 'state = 2'
     *  queries then read the index instead of every row of r18 (a full scan of about 4 M rows every minute while Today is open). SQLite uses a partial index only
     *  when the query's WHERE has the same term written as a literal ('state = 2', not 'state = ?'); every such query does. Same rows, same order, same MAX. */
    static final String SQL_SLEEP_INDEX = "CREATE INDEX IF NOT EXISTS r18_sleep ON r18(ts) WHERE state = 2";
    static final String SLEEP_INDEX_PREF = "r18_sleep_idx";
    /** One attempt per process (set when the build is queued); the prefs flag (SLEEP_INDEX_PREF) makes it once per install: a failed build leaves the flag unset and
     *  is tried again at the next start. */
    private static volatile boolean sleepIndexAsked = false;

    /** 0.135.0 (STABILITY): queues the one-time build of r18_sleep on the EXEC worker (the ingest thread), never on the calling thread, never in onCreate / onOpen. */
    static void ensureSleepIndex(Context c) {
        if (sleepIndexAsked) return;
        sleepIndexAsked = true;
        final Context app = c.getApplicationContext();
        try { EXEC.execute(new Runnable() { @Override public void run() { buildSleepIndex(app); } }); } catch (Throwable t) { sleepIndexAsked = false; }
    }

    /** 0.135.0 (STABILITY): EXEC worker only. Builds the index unless the prefs flag says it was built and the index is there (a restored older file gets it again). */
    private static void buildSleepIndex(Context app) {
        SharedPreferences pr = p(app);
        try {
            SQLiteDatabase d = db(app);
            if (pr.getInt(SLEEP_INDEX_PREF, 0) >= 1 && hasIndex(d, "r18_sleep")) return;
            long t0 = System.currentTimeMillis();
            d.execSQL(SQL_SLEEP_INDEX);
            long ms = System.currentTimeMillis() - t0;
            pr.edit().putInt(SLEEP_INDEX_PREF, 1).apply();
            addEvent(app, "logger", "sleep-seconds index r18_sleep ready (" + ms + " ms)");
        } catch (Throwable t) {
            try { addEvent(app, "logger", "sleep-seconds index r18_sleep not built (tried again at the next start): " + t); } catch (Throwable ignored) { }
        }
    }

    private static boolean hasIndex(SQLiteDatabase d, String name) {
        Cursor q = d.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'index' AND name = ?", new String[] {name});
        try { return q.moveToFirst(); } finally { q.close(); }
    }

    // ------------------------------------------------------------------ events
    static void addEvent(Context c, String kind, String text) { addEventAt(c, System.currentTimeMillis(), kind, text); }

    /** 0.113.0: addEvent for main-thread callers (a tap, a main-looper callback): the time is taken now, the insert runs on the "daylog-bg" thread. */
    static void addEventAsync(Context c, final String kind, final String text) {
        final Context app = c.getApplicationContext();
        final long ms = System.currentTimeMillis();
        bg(new Runnable() { @Override public void run() { addEventAt(app, ms, kind, text); } });
    }

    /** 0.113.0: addEvent with the time given (a receiver or a tap takes the time first, the insert runs later on the daylog-bg thread). Call off the main thread. */
    static void addEventAt(Context c, long ms, String kind, String text) {
        try {
            ContentValues v = new ContentValues();
            v.put("ms", ms);
            v.put("kind", kind);
            v.put("text", text == null ? "" : text);
            db(c).insert("events", null, v);
        } catch (Throwable ignored) { }
    }

    private static long lastBatteryMs = 0L;
    private static int lastBatteryPct = -2;
    static void addBattery(Context c, int pct) {
        long now = System.currentTimeMillis();
        if (pct == lastBatteryPct && now - lastBatteryMs < 600000L) return;
        lastBatteryPct = pct;
        lastBatteryMs = now;
        addEventAsync(c, "battery", String.valueOf(pct));      // 0.135.0 (STABILITY): called on the GATT binder thread (MainActivity.noteBattery): the insert goes to daylog-bg, so a held database never blocks the GATT callbacks (the time is still taken now)
    }

    // ------------------------------------------------------------------ phone sensors (light, pressure)
    private static boolean sampling = false;
    static void sampleSensors(final Context c) {
        if (sampling) return;
        final Context app = c.getApplicationContext();
        final SensorManager sm = (SensorManager) app.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) return;
        final Sensor light = sm.getDefaultSensor(Sensor.TYPE_LIGHT);
        final Sensor press = sm.getDefaultSensor(Sensor.TYPE_PRESSURE);
        if (light == null && press == null) return;
        sampling = true;
        final float[] lux = {Float.NaN}, hpa = {Float.NaN};
        final SensorEventListener l = new SensorEventListener() {
            @Override public void onSensorChanged(SensorEvent e) {
                if (e.sensor.getType() == Sensor.TYPE_LIGHT) lux[0] = e.values[0];
                else if (e.sensor.getType() == Sensor.TYPE_PRESSURE) hpa[0] = e.values[0];
            }
            @Override public void onAccuracyChanged(Sensor s, int a) { }
        };
        Handler h = new Handler(Looper.getMainLooper());
        if (light != null) sm.registerListener(l, light, SensorManager.SENSOR_DELAY_NORMAL, h);
        if (press != null) sm.registerListener(l, press, SensorManager.SENSOR_DELAY_NORMAL, h);
        h.postDelayed(new Runnable() {
            @Override public void run() {
                try { sm.unregisterListener(l); } catch (Throwable ignored) { }
                sampling = false;
                // 0.113.0: this runs on the main looper, so the insert goes to the daylog-bg thread (ANR audit item c)
                if (!Float.isNaN(lux[0]) || !Float.isNaN(hpa[0])) {
                    addEventAsync(app, "phone", String.format(Locale.US, "lux=%.1f;hpa=%.2f", Float.isNaN(lux[0]) ? -1f : lux[0], Float.isNaN(hpa[0]) ? -1f : hpa[0]));
                }
            }
        }, 4000L);
    }

    // ------------------------------------------------------------------ history ingestion
    /** Decodes any history capture that has stopped growing and was not ingested at its current size. */
    static void scanNewFiles(final Context c) {
        final Context app = c.getApplicationContext();
        EXEC.execute(new Runnable() {
            @Override public void run() {
                try {
                    File dir = app.getExternalFilesDir(null);
                    if (dir == null) return;
                    File[] fs = dir.listFiles();
                    if (fs == null) return;
                    SharedPreferences pr = p(app);
                    long now = System.currentTimeMillis();
                    if (pr.getInt("r18_future_clean", 0) < 1) {                // 0.122.0 (F4): once, rows stored with a future stamp before the clock gate existed
                        int gone = cleanFuture(app);
                        if (gone >= 0) { pr.edit().putInt("r18_future_clean", 1).apply(); addEvent(app, "ingest", "clock check: removed " + gone + " stored per-second records stamped more than 10 min after the phone's clock"); }
                    }
                    Arrays.sort(fs, new java.util.Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });      // 0.122.0 (F7): oldest pull first (listFiles has no order)
                    for (File f : fs) {
                        String n = f.getName();
                        if (!n.startsWith("historical_bin_") || !n.endsWith(".bin")) continue;
                        if (now - f.lastModified() < 90000L) continue;       // still being written
                        String key = "ing_" + n;
                        if (pr.getLong(key, -1L) == f.length()) continue;
                        int[] r = ingest(app, f);
                        pr.edit().putLong(key, f.length()).apply();
                        int drop = lastDropped;
                        lastIngestNote = n + ": " + r[0] + " new per-second records, " + r[1] + " other records" + (drop > 0 ? ", " + drop + " dropped (stamped before 2024 or after the phone's clock)" : "");
                        addEvent(app, "ingest", lastIngestNote);
                    }
                    try { IrregularWatch.evaluate(app); } catch (Throwable ignored) { }      // 0.28.0: irregular rhythm watch after every ingest
                    try { PolarH10.ensureAlive("strap history ingest"); } catch (Throwable ignored) { }
                    // 0.129.0 (SAFEKEEP): the optional nightly trim of old H10 ECG files (StorageScreen.autoTrim, 0.36.0) is gone: old files are packed by SafeKeep, never deleted
                } catch (Throwable t) { lastIngestNote = "ingest error: " + t; }
            }
        });
    }

    /** 0.135.0 (STABILITY): ingest() lets a waiting writer in (yieldIfContendedSafely) every this many frames instead of holding the database for the whole file.
     *  A partial commit is safe, checked in this file: (1) every insert is keyed and ignores a row that is there (r18 by ts, other_rec by (ts, ver), r26 by (ts, idx),
     *  CONFLICT_IGNORE; aux_sec insert-or-ignore then an update with the same values), so ingesting the same frames again adds nothing twice; (2) scanNewFiles writes
     *  the file's 'ing_' mark only after ingest() returned, so a file whose ingest stopped (an error, the process ended) is ingested again whole at the next scan;
     *  (3) the F7 new-rows range is noted right after each partial commit (a re-ingest would find those rows there and not count them). */
    static final int YIELD_FRAMES = 2000;

    static int[] ingest(Context c, File f) throws Exception {
        final SQLiteDatabase db = db(c);
        byte[] data = Files.readAllBytes(f.toPath());
        final int[] cnt = {0, 0, 0};          // new r18 rows, new other_rec rows, new r26 rows (0.119.0)
        final int[] dropped = {0};            // 0.122.0 (F4): records dropped by the clock gate (lastDropped; the returned array keeps its 3 counts)
        final long nowMs = nowMs();
        final long[] rng = {0L, 0L};          // 0.122.0 (F7): strap seconds of the new r18 rows
        final int[] seen = {0};               // 0.135.0 (STABILITY): frames looked at, for the yield every YIELD_FRAMES
        final boolean[] part = {false};       // 0.135.0 (STABILITY): a partial commit happened (the cached row count is taken again if the rest then fails)
        db.beginTransaction();
        try {
            R18Codec.scan(data, new R18Codec.Visitor() {
                @Override public void frame(byte[] fr) {
                    // 0.135.0 (STABILITY): every YIELD_FRAMES frames a writer waiting for the database gets it (the rows so far are committed, a new transaction
                    // goes on). Safe: see YIELD_FRAMES. The new-rows range is noted at once after such a commit, so nightStats (F7) still sees those rows as new.
                    if (++seen[0] % YIELD_FRAMES == 0 && db.yieldIfContendedSafely()) { part[0] = true; if (cnt[0] > 0) addNewRange(c, rng[0], rng[1]); }
                    if (R18Codec.u8(fr, 8) != 47) return;
                    long ts = R18Codec.ts(fr);
                    if (!tsOk(ts, nowMs)) { dropped[0]++; return; }           // 0.122.0 (F4): the clock gate
                    if (R18Codec.isR18(fr)) {
                        ContentValues v = new ContentValues();
                        v.put("ts", ts);
                        v.put("hr", R18Codec.hr(fr));
                        v.put("state", R18Codec.state(fr));
                        v.put("skin", R18Codec.skinC(fr));
                        v.put("b82", R18Codec.u8(fr, 82));
                        v.put("steps", R18Codec.steps(fr));
                        v.put("act", R18Codec.u8(fr, 63));
                        v.put("rec", fr);
                        if (db.insertWithOnConflict("r18", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1) { cnt[0]++; if (rng[0] == 0 || ts < rng[0]) rng[0] = ts; if (ts > rng[1]) rng[1] = ts; }
                    } else {
                        ContentValues v = new ContentValues();
                        v.put("ts", ts);
                        v.put("ver", R18Codec.u8(fr, 9));
                        v.put("len", fr.length);
                        if (db.insertWithOnConflict("other_rec", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1) cnt[1]++;
                        upsertAux(db, ts, fr);
                        if (PulseWave.isR26(fr) && insertR26(db, fr)) cnt[2]++;      // 0.119.0: the waveform itself, same transaction
                    }
                }
            });
            db.setTransactionSuccessful();
        } catch (Throwable e) { if (part[0]) recountSoon(); throw e; }       // 0.135.0 (STABILITY): rows committed before the failure are in r18: count again
        finally { db.endTransaction(); }
        synchronized (DayLog.class) { if (cntN >= 0) cntN += cnt[0]; }          // 0.113.0: the cached row count follows ingest (same EXEC thread as the count, so nothing is counted twice)
        if (cnt[0] > 0) addNewRange(c, rng[0], rng[1]);                       // 0.122.0 (F7): nightStats re-derives stored nights whose window gained records
        lastDropped = dropped[0];
        long now = System.currentTimeMillis();
        if (now - lastR26PruneMs > R26_PRUNE_MS) { lastR26PruneMs = now; pruneR26(db, now / 1000L); }      // 0.119.0: 30 days, as live_hr
        return cnt;
    }

    /** 0.119.0: one pulse-wave record into r26 (an existing (ts, idx) is left alone). True when a row was added. */
    static boolean insertR26(SQLiteDatabase db, byte[] fr) {
        try {
            ContentValues v = new ContentValues();
            v.put("ts", PulseWave.ts(fr));
            v.put("idx", PulseWave.idx(fr));
            v.put("run", PulseWave.run(fr));
            v.put("rec", fr);
            return db.insertWithOnConflict("r26", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
        } catch (Throwable t) { return false; }
    }

    /** 0.119.0: deletes r26 rows older than 30 days before nowSec (strap seconds are unix seconds). Returns the rows deleted, -1 on error. */
    static int pruneR26(SQLiteDatabase db, long nowSec) {
        try { return db.delete("r26", "ts < ?", new String[] {String.valueOf(nowSec - R26_KEEP_S)}); } catch (Throwable t) { return -1; }
    }

    /** 0.119.0: stored pulse-wave records with fromTs <= ts < toTs, oldest first. Call off the main thread. */
    static List<byte[]> r26Rows(Context c, long fromTs, long toTs) {
        List<byte[]> out = new ArrayList<>();
        try {
            Cursor q = db(c).rawQuery("SELECT rec FROM r26 WHERE ts >= ? AND ts < ? ORDER BY ts, idx", new String[] {String.valueOf(fromTs), String.valueOf(toTs)});
            try { while (q.moveToNext()) { byte[] b = q.getBlob(0); if (b != null) out.add(b); } } finally { q.close(); }
        } catch (Throwable ignored) { }
        return out;
    }

    /** 0.119.0: {snapshots (runs) kept, newest strap second (0 when none), rows kept}. Call off the main thread (reads ts and run of every row, about 30 days). */
    static long[] r26Count(Context c) {
        try {
            Cursor q = db(c).rawQuery("SELECT ts, run FROM r26 ORDER BY ts, idx", null);
            try {
                int n = q.getCount();
                long[] ts = new long[n]; int[] run = new int[n]; int i = 0;
                while (q.moveToNext() && i < n) { ts[i] = q.getLong(0); run[i] = q.getInt(1); i++; }
                return new long[] {PulseWave.countRuns(ts, run, i), i > 0 ? ts[i - 1] : 0L, i};
            } finally { q.close(); }
        } catch (Throwable t) { return new long[] {0L, 0L, 0L}; }
    }

    /** 0.119.0: the R18 records of fromTs <= ts < toTs from table r18 (the DC cross-check of PulseWave: byte 107). One primary-key range per run. */
    static PulseWave.R18Source r18Source(Context c) {
        final Context app = c.getApplicationContext();
        return new PulseWave.R18Source() {
            @Override public List<byte[]> between(long fromTs, long toTs) {
                List<byte[]> out = new ArrayList<>();
                try {
                    Cursor q = db(app).rawQuery("SELECT rec FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] {String.valueOf(fromTs), String.valueOf(toTs)});
                    try { while (q.moveToNext()) { byte[] f = q.getBlob(0); if (f != null) out.add(f); } } finally { q.close(); }
                } catch (Throwable ignored) { }
                return out;
            }
        };
    }

    /** 0.119.0: the night list for the sleep screen (PulseWave.night) of the runs stored between two strap seconds. Call off the main thread. */
    static List<PulseWave.Snapshot> pulseSnapshots(Context c, long fromTs, long toTs) {
        return PulseWave.night(PulseWave.analyseAll(r26Rows(c, fromTs, toTs), r18Source(c)));
    }

    /** Keeps a few numbers per second from the R21 motion and R20 optical records (the samples stay in the raw files). */
    private static void upsertAux(SQLiteDatabase db, long ts, byte[] fr) {
        try {
            int ver = R18Codec.u8(fr, 9);
            ContentValues v = new ContentValues();
            if (ver == 21 && fr.length == AuxSummary.R21_LEN) {
                AuxSummary.Motion m = AuxSummary.motion(fr);
                v.put("acc_sd", m.accSdG); v.put("acc_mean", m.accMeanG); v.put("gyro_dps", m.gyroDps);
            } else if (ver == 20 && fr.length == AuxSummary.R20_LEN) {
                AuxSummary.Optical o = AuxSummary.optical(fr);
                if (o.greenN < 50) return;                          // the first record of a run is partial
                v.put("green_ma", o.greenMa); v.put("green_dc", o.greenDc); v.put("green_sd", o.greenSd); v.put("amb_dc", o.ambientDc);
            } else return;
            ContentValues k = new ContentValues();
            k.put("ts", ts);
            db.insertWithOnConflict("aux_sec", null, k, SQLiteDatabase.CONFLICT_IGNORE);
            db.update("aux_sec", v, "ts = ?", new String[] {String.valueOf(ts)});
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ nights and today
    /**
     * 0.105.1: the band states inside a gap of the night, straight from the r18 table (its state column), for SleepNight.clusters(sleepTs, gaps): the number of records with
     * afterTs < ts < beforeTs in state 0 (awake), 1 (still), 2 (sleep) and 3 (up). One small query per gap that the older rules would not join; null when the query fails.
     */
    static SleepNight.GapStates gapStates(final SQLiteDatabase d) {
        return new SleepNight.GapStates() {
            @Override public long[] counts(long afterTs, long beforeTs) {
                Cursor g = null;
                try {
                    long[] n = new long[4];
                    g = d.rawQuery("SELECT state, COUNT(*) FROM r18 WHERE ts > ? AND ts < ? GROUP BY state", new String[] {String.valueOf(afterTs), String.valueOf(beforeTs)});
                    while (g.moveToNext()) { int st = g.getInt(0); if (st >= 0 && st < 4) n[st] += g.getLong(1); }
                    return n;
                } catch (Throwable t) { return null; }
                finally { try { if (g != null) g.close(); } catch (Throwable ignored) { } }
            }
        };
    }

    /** 0.121.0: the rule the stored nights (night_stats) were made with; bump (and RhythmData.REST_RULE) whenever a night's numbers change. 8 = the p60 rule (SLP60).
     *  9 (0.122.0, B122-N1) = SleepNight night rule 9 (frame bridge, main cluster, gap bridge, doze share, strap-off join) and the n_rec / partial columns.
     *  9 (0.122.0, B122-N2) = the vitals over asleep seconds (SleepNight.vitals) and SpO2 by Spo2's gated rule.
     *  10 (0.122.0, INT122) = both parts together (each part alone bumped 8 -> 9; 10 so a test build of either part also rebuilds its stored nights once). */
    static final int NIGHT_RULE = 18;      // 0.150.0 M1: 18 = night rule 17 with (M1) the sleep-start credit shown as light sleep (SleepNight.staged) and (N) the night's strap position in the stager cache key, lead-run / lab readings left out of it (Stager2Night.placement); one bump for both; stored nights rebuilt once by the path below
    // was: static final int NIGHT_RULE = 17;      // 0.149.0 R: 17 = sleep stages on nights without the chest strap from STAGER2 (Stager2Night, via HealthModel.v3Cached; V3 + H10 beats on H10 nights) and the sleep-onset frame (SleepNight.onsetCredit: the quiet minutes before the strap's first SLEEP that the stager calls asleep at 60 % or more); stored nights rebuilt once by the path below      // 0.150.0 M1 (was)
    // was: static final int NIGHT_RULE = 16;      // 0.144.0 RULE16: 16 = SleepNight night rule 16 (credit of a quiet non-SLEEP stretch inside the night: no 30-min cap, under 3 h, walking <= min(5 %, 90 s), heart rate <= the local sleep heart rate + 3 bpm); stored nights rebuilt once      // 0.149.0 R (was)
    // was: static final int NIGHT_RULE = 15;      // 0.141.0 BREATHV2: 15 = night breathing by NIGHTBR167 M1 (optical f^2 window clear > 8, else wrist clear > 4; the median of the hourly medians); stored nights rebuilt once      // 0.144.0 RULE16 (was)
    // was: NIGHT_RULE = 14;      // 0.141.0 BREATHFUSE: 14 = night breathing = optical clear windows plus wrist-gravity clear windows where optical is not clear; stored nights rebuilt once      // 0.141.0 BREATHV2 (was)
    // was: NIGHT_RULE = 13;      // 0.138.0 SPLITFIX: 13 = SleepNight night rule 13 (splitFix: a kept night takes in the nearest sleep block before it, <= 45 min, >= 60 min asleep, from 20:00, and after it, <= 45 min, >= 90 min asleep); stored nights rebuilt once      // 0.141.0 BREATHFUSE (was)
    // was: NIGHT_RULE = 12;      // 0.129.1 (SPO2MARK): 12 = SpO2 windows by the LED-step rule (R18Codec.spo2Window); stored nights rebuilt once so 6 Dec on get their SpO2      // 0.138.0 SPLITFIX (was)
    // was: NIGHT_RULE = 11;      // 0.123.0 (RINGBUILD): 11 = the night's end, first sleep, low time, beat coverage and V3's stage minutes stored (COLS_123); one rebuild
    /** 0.121.0: one nightStats at a time: a rebuild now runs V3 once per stored night (about a second each), and two threads (Today's load, the daily thread, the ring
     *  pages) must not do it twice; a second caller waits, then reads the stored rows. */
    private static final Object NIGHTS_LOCK = new Object();

    /** Stats of earlier complete nights (cached), for the recovery baseline. Skips the newest night. Slow the first time (0.121.0: after an update to rule 8, about a second a
     *  stored night for V3). Worker threads only: HealthModel.load, AlertWatch / Daily ('daily'), RingDetail and StressFullActivity (their own threads), Pair64 (Wellbeing threads). */
    static List<TodayModel.NightStat> nightStats(Context c) {
        synchronized (NIGHTS_LOCK) { return nightStatsLocked(c); }
    }

    private static List<TodayModel.NightStat> nightStatsLocked(Context c) {
        List<TodayModel.NightStat> out = new ArrayList<>();
        int rebuildFrom = -1, rebuilt = 0; long rebuildT0 = 0L;      // 0.142.0 REBUILDLOG: set only on the call that finds the stored rule behind NIGHT_RULE
        try {
            SQLiteDatabase d = db(c);
            try { int r0 = c.getApplicationContext().getSharedPreferences("daylog_meta", Context.MODE_PRIVATE).getInt("night_rule", 0); if (r0 < NIGHT_RULE) { rebuildFrom = r0; rebuildT0 = System.nanoTime(); } } catch (Throwable ignored) { }      // 0.142.0 REBUILDLOG: note the rule behind (the line below deletes and bumps it)
            try { android.content.SharedPreferences mp = c.getApplicationContext().getSharedPreferences("daylog_meta", Context.MODE_PRIVATE); if (mp.getInt("night_rule", 0) < NIGHT_RULE) { d.execSQL("DELETE FROM night_stats"); mp.edit().putInt("night_rule", NIGHT_RULE).apply(); } } catch (Throwable ignored) { }     // 0.122.0 (rule 10): SleepNight night rule 9 (B122-N1) and resting rate, breathing, skin and SpO2 over asleep seconds (SleepNight.vitals), SpO2 by Spo2's gated rule (B122-N2)     // 0.121.0 (rule 8): asleep = the frame minus sleep stager V3's sure wake after first sleep (the p60 rule, SleepNight.applyStagerWake)     // 0.105.1 (rule 7): getting up during the night does not end it (SleepNight.upBridge), so a night's sleep time can change     // 0.33.0: cached nights are rebuilt once with the new sleep-time rule; 0.44.0 (rule 3): naps no longer merge into the night; 0.54.1 (rule 4): the nightly RMSSD skips seconds the strap marks as degraded (SleepNight.rrGateOk); 0.54.2 (rule 5): a night broken by a 30-60 minute wake is one night (SleepNight.clusters); 0.54.3 (rule 6): the RMSSD keep share is 0.05 instead of 0.12 (SleepNight.RMSSD_KEEP_SHARE)
            try { if (rebuildFrom >= 0) { if (c.getApplicationContext().getSharedPreferences("daylog_meta", Context.MODE_PRIVATE).getInt("night_rule", 0) >= NIGHT_RULE) rebuildLog(c, SelfTestLogic.nightRebuildLine("start", rebuildFrom, NIGHT_RULE, 0, 0L)); else rebuildFrom = -1; } } catch (Throwable ignored) { rebuildFrom = -1; }      // 0.142.0 REBUILDLOG: the start line only when the delete and the bump went through (a failed delete would repeat on every call)
            // 0.151.0 REBUILDFLAG begin
            // the app was closed during a rebuild (its last line is 'start'; no other rebuild can run while this holds NIGHTS_LOCK): the nights still missing are worked out below as on any
            // call, by the same rule; this call then writes the done line, so the status is right again. The nights already stored are not touched.
            if (rebuildFrom < 0) try {
                int cut = SelfTestLogic.cutRebuild(c.getApplicationContext().getSharedPreferences("daylog_meta", Context.MODE_PRIVATE).getString("rebuild_last", ""));
                if (cut >= 0) { rebuildFrom = cut; rebuildT0 = System.nanoTime(); MainActivity.appLog(SelfTestLogic.nightRebuildLine("resume", cut, NIGHT_RULE, 0, 0L)); }
            } catch (Throwable ignored) { }
            // 0.151.0 REBUILDFLAG end
            Cursor q = d.rawQuery("SELECT ts FROM r18 WHERE state = 2 ORDER BY ts", null);
            List<Long> tl = new ArrayList<>();
            while (q.moveToNext()) tl.add(q.getLong(0));
            q.close();
            long[] st = new long[tl.size()];
            for (int i = 0; i < st.length; i++) st[i] = tl.get(i);
            List<long[]> cl = SleepNight.clusters(st, gapStates(d));      // 0.105.1: with the band states inside the gaps
            long[] fresh = newRange(c);                                   // 0.122.0 (F7): r18 seconds ingested since the last look
            for (int k = 0; k < cl.size() - 1; k++) {            // the newest cluster is the night being scored
                long[] cc = cl.get(k);
                final boolean cols = nightColsOk, cols2 = cols && nightCols123;
                Cursor cs = d.rawQuery("SELECT tst_h, hr_low5, rmssd, skin, br, spo2" + (cols ? ", n_rec, partial" : "") + (cols2 ? ", end_ts, first_sleep, low_ts, cover, deep_min, rem_min, light_min, wake_min" : "") + " FROM night_stats WHERE bed = ?", new String[] {String.valueOf(cc[0])});
                TodayModel.NightStat s = new TodayModel.NightStat();
                s.bed = cc[0];
                boolean have = false;
                if (cs.moveToFirst()) {
                    s.tstH = cs.isNull(0) ? Double.NaN : cs.getDouble(0);
                    s.hrLow5 = cs.isNull(1) ? Double.NaN : cs.getDouble(1);
                    s.rmssd = cs.isNull(2) ? Double.NaN : cs.getDouble(2);
                    s.skin = cs.isNull(3) ? Double.NaN : cs.getDouble(3);
                    s.br = cs.isNull(4) ? Double.NaN : cs.getDouble(4);
                    s.spo2Median = cs.isNull(5) ? -1 : cs.getInt(5);
                    s.partial = cols && !cs.isNull(7) && cs.getInt(7) != 0;
                    if (cols2) {                                                  // 0.123.0 (NIGHT_RULE 11)
                        s.end = cs.isNull(8) ? 0L : cs.getLong(8); s.firstSleep = cs.isNull(9) ? 0L : cs.getLong(9); s.lowTs = cs.isNull(10) ? 0L : cs.getLong(10);
                        s.cover = cs.isNull(11) ? Double.NaN : cs.getDouble(11); s.deepMin = cs.isNull(12) ? Double.NaN : cs.getDouble(12); s.remMin = cs.isNull(13) ? Double.NaN : cs.getDouble(13);
                        s.lightMin = cs.isNull(14) ? Double.NaN : cs.getDouble(14); s.wakeMin = cs.isNull(15) ? Double.NaN : cs.getDouble(15);
                    }
                    have = true;
                    // 0.122.0 (F7): records arrived inside this night's window since it was stored (a late or out-of-order pull): the stored row is worked out again when
                    // the window's record count differs from the one it was made with (a primary-key range count, only for windows the new records touch)
                    if (cols && fresh[0] > 0 && fresh[0] <= cc[1] + 600L && fresh[1] >= cc[0] - 7200L) {
                        long nRec = cs.isNull(6) ? -1L : cs.getLong(6);
                        Cursor nq = d.rawQuery("SELECT COUNT(*) FROM r18 WHERE ts BETWEEN ? AND ?", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 600L)});
                        try { if (nq.moveToFirst() && nq.getLong(0) != nRec) have = false; } finally { nq.close(); }
                    }
                }
                cs.close();
                if (!have) {
                    Cursor r = d.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 600L)});
                    List<byte[]> recs = new ArrayList<>();
                    while (r.moveToNext()) recs.add(r.getBlob(0));
                    r.close();
                    SleepNight.Night n = SleepNight.analyse(recs);
                    if (n == null) continue;
                    SleepStagerV3.Result v3 = HealthModel.stagerWake(c, d, n);      // 0.121.0 (rule 8): the p60 rule, staged as the Rest page stages this night (frame totals without V3's trees)
                    s = TodayModel.statOf(n, n.spo2);                         // 0.122.0 (rule 9): the night's own SpO2 (Spo2's rule over its asleep seconds; the vitals follow the p60 mask)
                    s.bed = cc[0];
                    TodayModel.stagesInto(s, n, v3);                          // 0.123.0 (rule 11): V3's stage minutes under the p60 rule
                    SleepArch.noteRemLatency(c, n, v3);      // 0.146.0 E1REM: the night's REM latency (the Rest page's rule) into the display cache for the 14-night median; night_stats unchanged
                    ContentValues v = new ContentValues();
                    v.put("bed", s.bed);
                    if (!Double.isNaN(s.tstH)) v.put("tst_h", s.tstH);
                    if (!Double.isNaN(s.hrLow5)) v.put("hr_low5", s.hrLow5);
                    if (!Double.isNaN(s.rmssd)) v.put("rmssd", s.rmssd);
                    if (!Double.isNaN(s.skin)) v.put("skin", s.skin);
                    if (!Double.isNaN(s.br)) v.put("br", s.br);
                    if (s.spo2Median >= 0) v.put("spo2", s.spo2Median);
                    if (cols) { v.put("n_rec", recs.size()); v.put("partial", s.partial ? 1 : 0); }      // 0.122.0 (F5, F7)
                    if (cols2) {                                                  // 0.123.0 (NIGHT_RULE 11)
                        if (s.end > 0) v.put("end_ts", s.end); if (s.firstSleep > 0) v.put("first_sleep", s.firstSleep); if (s.lowTs > 0) v.put("low_ts", s.lowTs);
                        if (!Double.isNaN(s.cover)) v.put("cover", s.cover); if (!Double.isNaN(s.deepMin)) v.put("deep_min", s.deepMin); if (!Double.isNaN(s.remMin)) v.put("rem_min", s.remMin);
                        if (!Double.isNaN(s.lightMin)) v.put("light_min", s.lightMin); if (!Double.isNaN(s.wakeMin)) v.put("wake_min", s.wakeMin);
                    }
                    d.insertWithOnConflict("night_stats", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                    rebuilt++;      // 0.142.0 REBUILDLOG
                }
                out.add(s);
            }
            clearNewRange(c, fresh);                                      // 0.122.0 (F7)
            if (rebuildFrom >= 0) rebuildLog(c, SelfTestLogic.nightRebuildLine("done", rebuildFrom, NIGHT_RULE, rebuilt, (System.nanoTime() - rebuildT0) / 1000000L));      // 0.142.0 REBUILDLOG
            if (rebuildFrom >= 0) SelfTest.autoAfterRebuild(c);      // 0.146.0 F2A: once per rebuild, after its done line (own daemon thread, 5 s later)
        // was142: } catch (Throwable ignored) { }
        } catch (Throwable t) { if (rebuildFrom >= 0) { try { rebuildLog(c, SelfTestLogic.nightRebuildLine("error " + t.getClass().getSimpleName(), rebuildFrom, NIGHT_RULE, rebuilt, (System.nanoTime() - rebuildT0) / 1000000L)); } catch (Throwable ignored) { } } }      // 0.142.0 REBUILDLOG
        return out;
    }
    /** 0.142.0 REBUILDLOG: one NIGHT_REBUILD line to the app log (when a log file exists in this process) and the last one kept in daylog_meta, so the update self-test can read it. Never throws. */      // 0.142.0 REBUILDLOG
    private static void rebuildLog(Context c, String line) {      // 0.142.0 REBUILDLOG
        try { MainActivity.appLog(line); } catch (Throwable ignored) { }      // 0.142.0 REBUILDLOG
        try { c.getApplicationContext().getSharedPreferences("daylog_meta", Context.MODE_PRIVATE).edit().putString("rebuild_last", line).apply(); } catch (Throwable ignored) { }      // 0.142.0 REBUILDLOG
    }      // 0.142.0 REBUILDLOG

    /** Everything the Today screen needs. Runs queries: call off the main thread. */
    static TodayModel.Day today(Context c, int maxHr, double sleepGoalH) { return today(c, maxHr, sleepGoalH, null); }

    /** 0.113.0: as today(c, maxHr, sleepGoalH) with the earlier nights already worked out by the caller (HealthModel.load runs nightStats once per refresh
     *  and passes a copy here; it was run twice). null = run nightStats here, as before. */
    static TodayModel.Day today(Context c, int maxHr, double sleepGoalH, List<TodayModel.NightStat> earlier) {
        RingRules.read(c);                                                 // 0.123.0: the Research switch (Recovery v1) for every caller (Today, the morning note, Heart Watch)
        try {
            SQLiteDatabase d = db(c);
            long newest = 0;
            Cursor q = d.rawQuery("SELECT MAX(ts) FROM r18", null);
            if (q.moveToFirst()) newest = q.getLong(0);
            q.close();
            if (newest <= 0) return new TodayModel.Day();
            q = d.rawQuery("SELECT ts FROM r18 WHERE state = 2 AND ts >= ? ORDER BY ts", new String[] {String.valueOf(newest - 5 * 86400L)});
            List<Long> tl = new ArrayList<>();
            while (q.moveToNext()) tl.add(q.getLong(0));
            q.close();
            long[] st = new long[tl.size()];
            for (int i = 0; i < st.length; i++) st[i] = tl.get(i);
            List<long[]> cl = SleepNight.clusters(st, gapStates(d));      // 0.105.1: with the band states inside the gaps
            long from = newest - 86400L;
            if (!cl.isEmpty()) from = Math.min(from, cl.get(cl.size() - 1)[0] - 7200L);
            q = d.rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] {String.valueOf(from)});
            List<byte[]> recs = new ArrayList<>();
            while (q.moveToNext()) recs.add(q.getBlob(0));
            q.close();
            TodayModel.Day day = TodayModel.compute(recs, earlier != null ? earlier : nightStats(c), newest, maxHr, sleepGoalH);
            if (day.night != null) {                                       // 0.121.0: the p60 rule on the latest night (Today, Rest, the morning note, Heart Watch read the same asleep)
                SleepStagerV3.Result v3 = null;
                try { v3 = HealthModel.stagerWake(c, d, day.night); } catch (Throwable ignored) { }
                day.sleepPct = 100.0 * (day.night.tstH + day.napH) / sleepGoalH;
                if (day.nowStat != null) TodayModel.stagesInto(day.nowStat, day.night, v3);      // 0.123.0: V3's stage minutes (Fatigue v2's deep + REM share), kept by refreshNight
                TodayModel.refreshNight(day);                                  // 0.122.0: the vitals followed the p60 mask: the night's stat, SpO2, resting rate and recovery again
            }
            return day;
        } catch (Throwable t) {
            return new TodayModel.Day();
        }
    }

    // ------------------------------------------------------------------ status and summary
    private static String ago(long ms) {
        if (ms <= 0) return "never";
        long s = (System.currentTimeMillis() - ms) / 1000L;
        if (s < 90) return s + " s ago";
        if (s < 5400) return (s / 60) + " min ago";
        return String.format(Locale.US, "%.1f h ago", s / 3600.0);
    }

    // 0.67.0: COUNT(*) over the whole r18 table reads every page of a 100 MB file. statusLine() is called at start-up, every 5 s by the hidden old home
    // screen and every minute by the logger notification, all on the main thread. The full count now runs on a thread (at most every 10 minutes);
    // between full counts the number is the last full count plus the rows newer than the newest row it saw (a primary-key range, cheap).
    // 0.113.0 (ANR audit, 5 Dec): the full COUNT(*) held the ONE database connection for a whole-table scan every 10 minutes, and statusLine() ran on the main
    // thread right after starting it. Now the count is kept: it is taken in 6-hour slices of the primary key (each slice is its own short query, so the
    // connection is free between slices) on the ingest thread (EXEC), then ingest() adds the rows it inserts. It is taken again every 6 hours (catches rows
    // deleted by the Activity compaction) and after closeDb() (restore). statusLine() itself now runs on the daylog-bg thread (DayLogService.refresh).
    private static volatile long cntN = -1, cntAt = 0;
    private static volatile int cntGen = 0;
    private static volatile boolean cntBusy = false;
    static final long COUNT_SLICE_S = 6L * 3600L, RECOUNT_MS = 6L * 3600L * 1000L;

    /** 0.113.0: COUNT(*) of r18 in slices of sliceS seconds of ts (the primary key), jumping over empty stretches. Each query reads one slice only. */
    static long countSliced(SQLiteDatabase d, long sliceS) {
        long total = 0, a = minTsFrom(d, Long.MIN_VALUE);
        while (a >= 0) {
            long b = a + sliceS;
            Cursor q = d.rawQuery("SELECT COUNT(*) FROM r18 WHERE ts >= ? AND ts < ?", new String[] {String.valueOf(a), String.valueOf(b)});
            try { if (q.moveToFirst()) total += q.getLong(0); } finally { q.close(); }
            a = minTsFrom(d, b);
        }
        return total;
    }

    /** Smallest ts >= from, or -1 when there is none (ts is the unsigned strap clock, never negative). */
    private static long minTsFrom(SQLiteDatabase d, long from) {
        Cursor q = from == Long.MIN_VALUE ? d.rawQuery("SELECT IFNULL(MIN(ts), -1) FROM r18", null)
                : d.rawQuery("SELECT IFNULL(MIN(ts), -1) FROM r18 WHERE ts >= ?", new String[] {String.valueOf(from)});
        try { return q.moveToFirst() ? q.getLong(0) : -1L; } finally { q.close(); }
    }

    /** 0.113.0 review: rows were deleted (Activity compaction): the next statusLine starts a new sliced count; a count already running is not used. The old
     *  number stays on show until the new one is ready. */
    static synchronized void recountSoon() { cntGen++; cntAt = 0L; }

    /** {rows in r18 or -1 while the first count is still running, newest ts}. Never runs a count on the calling thread: only MAX(ts) (an index lookup). */
    static long[] countFast(final Context c) {
        final long now = System.currentTimeMillis();
        if ((cntN < 0 || now - cntAt > RECOUNT_MS) && !cntBusy) {
            cntBusy = true;
            final Context app = c.getApplicationContext();
            final int gen = cntGen;
            try {
                EXEC.execute(new Runnable() { @Override public void run() {
                    try {
                        long n = countSliced(db(app), COUNT_SLICE_S);
                        synchronized (DayLog.class) { if (gen == cntGen) { cntN = n; cntAt = System.currentTimeMillis(); } }
                    } catch (Throwable ignored) { }
                    cntBusy = false;
                } });
            } catch (Throwable t) { cntBusy = false; }
        }
        long n = cntN, mx = 0;
        try {
            Cursor q = db(c).rawQuery("SELECT IFNULL(MAX(ts), 0) FROM r18", null);
            if (q.moveToFirst()) mx = q.getLong(0);
            q.close();
        } catch (Throwable ignored) { }
        return new long[] {n, mx};
    }

    static String statusLine(Context c) {
        try {
            SQLiteDatabase d = db(c);
            long[] cm = countFast(c);
            long n = cm[0], mx = cm[1];
            String bat = "?";
            Cursor b = d.rawQuery("SELECT text FROM events WHERE kind='battery' ORDER BY id DESC LIMIT 1", null);
            if (b.moveToFirst()) bat = b.getString(0) + "%";
            b.close();
            return "pulled " + ago(lastPullMs(c)) + " | " + (n < 0 ? "counting" : String.valueOf(n)) + " s logged" + (mx > 0 ? ", newest " + ago(mx * 1000L) : "") + " | strap " + bat;
        } catch (Throwable t) { return "starting"; }
    }

    static String summary(Context c) {
        StringBuilder s = new StringBuilder();
        try {
            SQLiteDatabase d = db(c);
            long since = System.currentTimeMillis() / 1000L - 86400L;
            Cursor q = d.rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] {String.valueOf(since)});
            List<byte[]> recs = new ArrayList<>();
            while (q.moveToNext()) recs.add(q.getBlob(0));
            q.close();
            s.append("LAST 24 HOURS\n");
            if (recs.isEmpty()) { s.append("no per-second records yet. Connect the strap in the main app, then tap PULL NOW.\n"); }
            else {
                int n = recs.size(), sleep = 0, still = 0, walk = 0, run = 0, raw = 0, win = 0;
                List<Integer> hr = new ArrayList<>();
                List<Double> skin = new ArrayList<>();
                int steps0 = -1, stepsSum = 0, prevSteps = -1;
                int prevWin = 0, bursts = 0;
                for (byte[] f : recs) {
                    int st = R18Codec.state(f);
                    if (st == 2) sleep++;
                    int act = R18Codec.u8(f, 63);
                    if (act == 0) still++; else if (act == 1) walk++; else if (act == 2) run++;
                    if (R18Codec.rawActive(f)) raw++;
                    int h = R18Codec.hr(f); if (h > 0) hr.add(h);
                    if (R18Codec.skinOk(f)) skin.add(R18Codec.skinC(f));      // 0.122.0: skinOk (an unavailable reading is -50.0)
                    boolean w = R18Codec.spo2Window(f);
                    if (w) win++;
                    if (w && prevWin == 0) bursts++;
                    prevWin = w ? 1 : 0;
                    int sc = R18Codec.steps(f);
                    if (prevSteps >= 0) { int dlt = sc - prevSteps; if (dlt < 0) dlt += 65536; if (dlt >= 0 && dlt <= 2000) stepsSum += dlt; }
                    prevSteps = sc;
                }
                s.append(String.format(Locale.US, "logged %.1f h of the last 24 h (%d records)\n", n / 3600.0, n));
                if (!hr.isEmpty()) {
                    Integer[] a = hr.toArray(new Integer[0]); Arrays.sort(a);
                    int resting = Integer.MAX_VALUE;
                    for (int i = 0; i + 300 <= hr.size(); i += 60) {
                        Integer[] w5 = hr.subList(i, i + 300).toArray(new Integer[0]); Arrays.sort(w5); resting = Math.min(resting, w5[150]);
                    }
                    s.append(String.format(Locale.US, "heart rate median %d, range %d-%d, lowest 5-min median %s bpm\n", a[a.length / 2], a[0], a[a.length - 1], resting == Integer.MAX_VALUE ? "n/a" : String.valueOf(resting)));
                }
                if (!skin.isEmpty()) { Double[] a = skin.toArray(new Double[0]); Arrays.sort(a); s.append(String.format(Locale.US, "skin temperature median %.2f C (%.1f-%.1f)\n", a[a.length / 2], a[0], a[a.length - 1])); }
                s.append(String.format(Locale.US, "band state SLEEP %.1f h | activity: still %.1f h, walk %d min, run %d min\n", sleep / 3600.0, still / 3600.0, walk / 60, run / 60));
                s.append("step counter rose by ").append(stepsSum).append(" (partial coverage counts only what was pulled)\n");
                List<Spo2.Window> spw = Spo2.windows(recs);      // 0.129.1: one count, by Spo2's own window split (the edge count 'bursts' had no gap test)
                s.append("SpO2 measurement windows (strap sleep state): ").append(spw.size()).append('\n');
                s.append(Spo2.describe(Spo2.summarize(spw))).append('\n');
                s.append(String.format(Locale.US, "raw ECG/optical collection was active for %d s\n", raw));
            }
            Cursor e = d.rawQuery("SELECT kind, COUNT(*) FROM events WHERE ms >= ? GROUP BY kind", new String[] {String.valueOf(since * 1000L)});
            s.append("\nEVENTS IN THE LAST 24 H: ");
            boolean any = false;
            while (e.moveToNext()) { s.append(e.getString(0)).append(' ').append(e.getInt(1)).append("  "); any = true; }
            e.close();
            if (!any) s.append("none");
            s.append("\n\nlast ingest: ").append(lastIngestNote.isEmpty() ? "none yet" : lastIngestNote).append('\n');
            s.append("last history pull: ").append(ago(lastPullMs(c))).append(" | pull every ").append(intervalMin(c)).append(" min | logger ").append(enabled(c) ? "ON" : "OFF").append('\n');
        } catch (Throwable t) { s.append("summary error: ").append(t); }
        return s.toString();
    }

    // ------------------------------------------------------------------ sleep report
    private static String f0(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.US, "%.0f", v); }
    private static String f1(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.US, "%.1f", v); }

    /** One block per night found in the log, newest first. Heart rate, RMSSD, skin temperature and the byte-82 windows are
     *  as measured; the sleep window comes from the band's own state. Restless spells are the strap's up state (after a whole-body movement).      // 0.144.0 TEXTS
     // was: *  as measured; the sleep window comes from the band's own state. Restless spells are arm movement while lying down. */      // 0.144.0 TEXTS (was)
    static String sleepReport(Context c, int maxNights) {
        StringBuilder s = new StringBuilder();
        try {
            SQLiteDatabase d = db(c);
            Cursor q = d.rawQuery("SELECT ts FROM r18 WHERE state = 2 ORDER BY ts", null);
            List<Long> tl = new ArrayList<>();
            while (q.moveToNext()) tl.add(q.getLong(0));
            q.close();
            long[] st = new long[tl.size()];
            for (int i = 0; i < st.length; i++) st[i] = tl.get(i);
            long logFirst = 0L, logLast = 0L;
            Cursor lq = d.rawQuery("SELECT (SELECT MIN(ts) FROM r18), (SELECT MAX(ts) FROM r18)", null);
            if (lq.moveToFirst()) { logFirst = lq.getLong(0); logLast = lq.getLong(1); }
            lq.close();
            List<long[]> cl = SleepNight.clusters(st, gapStates(d));      // 0.105.1: with the band states inside the gaps
            if (cl.isEmpty()) return "No complete night in the log yet (it needs about 3 hours of SLEEP state). Pull the strap's history in the morning.\n";
            SimpleDateFormat day = new SimpleDateFormat("EEE d MMM HH:mm", Locale.getDefault());
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.getDefault());
            int from = Math.max(0, cl.size() - maxNights);
            for (int k = cl.size() - 1; k >= from; k--) {
                long[] cc = cl.get(k);
                Cursor r = d.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 600L)});
                List<byte[]> recs = new ArrayList<>();
                while (r.moveToNext()) recs.add(r.getBlob(0));
                r.close();
                SleepNight.Night n = SleepNight.analyse(recs, logFirst, logLast);
                if (n == null) continue;
                try { HealthModel.stagerWake(c, d, n); } catch (Throwable ignored) { }      // 0.121.0: the p60 rule, as on the Rest page
                s.append(SleepNight.describe(n, day, hm));
            }
            // was: s.append("Sleep window and restless spells come from the band's own state. Restless means arm movement while lying down, not getting up. Breathing is estimated from the beat-to-beat timing in clear 5-minute windows; it matched a WHOOP 5 at 9.4 per minute on the one 3.5 h stretch checked. RMSSD is the wrist strap's own figure and read lower than a WHOOP 5's on the same hours, so compare it with your own nights, not with other devices. No sleep stages are shown here. Asleep (0.121.0) is the band's SLEEP state with quiet still stretches credited, less the wake that sleep stager V3 gives 60 % confidence or more after you first fell asleep. 'After first sleep: awake' counts every second from then to the end that is not asleep (a second with no record counts as awake); 'woke' counts wakings of 5 minutes or more. Research only.\n");      // review: 'confidence', not 'sure'; the two counts said plainly      // 0.144.0 TEXTS (was)
            s.append("Sleep window and restless spells come from the band's own state. The strap's states come from movement alone, not heart rate: it calls sleep after at least 10.5 minutes of stillness, and restless is its up state, which starts after a whole-body movement and lasts at least 13.5 minutes when sleep resumes after it (at least 10.5 when it ends in awake, that is when you got up). Breathing is estimated from the beat-to-beat timing in clear 5-minute windows; it matched a WHOOP 5 at 9.4 per minute on the one 3.5 h stretch checked. RMSSD is the wrist strap's own figure and read lower than a WHOOP 5's on the same hours, so compare it with your own nights, not with other devices. No sleep stages are shown here. Asleep (0.121.0) is the band's SLEEP state with quiet still or up stretches of under 3 hours credited (wrist still, little walking, heart rate within 3 bpm of the sleep heart rate around them), less the wake that sleep stager V3 gives 60 % confidence or more after you first fell asleep. 'After first sleep: awake' counts every second from then to the end that is not asleep (a second with no record counts as awake); 'woke' counts wakings of 5 minutes or more. Research only.\n");      // review: 'confidence', not 'sure'; the two counts said plainly      // 0.144.0 TEXTS: the up state and night rule 16 in plain words
        } catch (Throwable t) { s.append("sleep report error: ").append(t); }
        return s.toString();
    }

    /** One night as chart series. back = 0 for the latest night, 1 for the one before, and so on. Null when there is no such night. */
    static SleepNight.Series sleepSeries(Context c, int back) {
        try {
            SQLiteDatabase d = db(c);
            Cursor q = d.rawQuery("SELECT ts FROM r18 WHERE state = 2 ORDER BY ts", null);
            List<Long> tl = new ArrayList<>();
            while (q.moveToNext()) tl.add(q.getLong(0));
            q.close();
            long[] st = new long[tl.size()];
            for (int i = 0; i < st.length; i++) st[i] = tl.get(i);
            long logFirst = 0L, logLast = 0L;
            Cursor lq = d.rawQuery("SELECT (SELECT MIN(ts) FROM r18), (SELECT MAX(ts) FROM r18)", null);
            if (lq.moveToFirst()) { logFirst = lq.getLong(0); logLast = lq.getLong(1); }
            lq.close();
            List<long[]> cl = SleepNight.clusters(st, gapStates(d));      // 0.105.1: with the band states inside the gaps
            int k = cl.size() - 1 - back;
            if (k < 0) return null;
            long[] cc = cl.get(k);
            Cursor r = d.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 1800L)});
            List<byte[]> recs = new ArrayList<>();
            while (r.moveToNext()) recs.add(r.getBlob(0));
            r.close();
            SleepNight.Night n = SleepNight.analyse(recs, logFirst, logLast);
            if (n == null) return null;
            try { HealthModel.stagerWake(c, d, n); } catch (Throwable ignored) { }          // 0.121.0: the p60 rule, as on the Rest page
            SleepNight.Series s = SleepNight.series(recs, n);
            if (s == null) return null;
            SimpleDateFormat day = new SimpleDateFormat("EEE d MMM HH:mm", Locale.getDefault());
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.getDefault());
            s.index = k; s.count = cl.size();
            s.title = day.format(new Date(n.bedTs * 1000L)) + " to " + hm.format(new Date(n.endTs * 1000L))
                    + (n.partialStart || n.partialEnd || n.partial ? "  (partial night)" : "");      // 0.122.0 (F5): or records cover under 90 %
            s.report = SleepNight.describe(n, day, hm);
            return s;
        } catch (Throwable t) { return null; }
    }

    // ------------------------------------------------------------------ export
    static String exportCsv(Context c) {
        try {
            File dir = c.getExternalFilesDir(null);
            if (dir == null) return "external files folder unavailable";
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
            File f1 = new File(dir, "daylog_r18_" + stamp + ".csv");
            File f2 = new File(dir, "daylog_events_" + stamp + ".csv");
            SQLiteDatabase d = db(c);
            int rows = 0;
            Writer w = new OutputStreamWriter(new FileOutputStream(f1), "UTF-8");
            try {
                w.write(R18Codec.HEADER + "\n");
                Cursor q = d.rawQuery("SELECT rec FROM r18 ORDER BY ts", null);
                while (q.moveToNext()) { w.write(R18Codec.csv(q.getBlob(0)) + "\n"); rows++; }
                q.close();
            } finally { w.close(); }
            int ev = 0;
            Writer w2 = new OutputStreamWriter(new FileOutputStream(f2), "UTF-8");
            try {
                w2.write("unix_ms,iso_local,kind,text\n");
                SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                Cursor q = d.rawQuery("SELECT ms, kind, text FROM events ORDER BY ms", null);
                while (q.moveToNext()) {
                    String t = q.getString(2).replace("\"", "'");
                    w2.write(q.getLong(0) + "," + iso.format(new Date(q.getLong(0))) + "," + q.getString(1) + ",\"" + t + "\"\n");
                    ev++;
                }
                q.close();
            } finally { w2.close(); }
            return "wrote " + f1.getName() + " (" + rows + " rows) and " + f2.getName() + " (" + ev + " events) in the app's files folder";
        } catch (Throwable t) { return "export failed: " + t; }
    }
}
