package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (ACTIVE) the phone's side of ActiveRule151: reads the day log, the live heart rate, the reading's tag and the notes when HrGuards asks. Reads only.

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;

final class ActivityBefore151 {
    private ActivityBefore151() { }

    /** Called where the app sets EcgReport.appCtx. Asked on the analysis thread only, and only for an even rhythm of 120 or more. */
    static void install(Context c) {
        final Context app = c == null ? null : c.getApplicationContext();
        if (app == null) return;
        HrGuards.activity = new HrGuards.Active() { @Override public boolean before(long t) { return ask(app, t); } };
    }

    static boolean ask(Context c, long t) {
        if (BaselineStore.onMainThread()) return false;      // never a file or database read there; not known = at rest
        try {
            File dir = c.getExternalFilesDir(null);
            if (dir != null && (ActiveRule151.said(ReadingTag.forReading(dir, t)) || ActiveRule151.exerciseRun(t, ReadingNotes.all(dir)))) return true;
        } catch (Throwable ignored) { }
        // A read-only connection of its own, closed again: this also runs in the report viewer's process, which must not open the logger's file for writing (DayLog.db sets tables and an
        // index up) and must never act on a damaged one (Android's own error handler deletes the file; this one does nothing). No file: not known = at rest.
        File f = c.getDatabasePath("daylog.db"); if (f == null || !f.isFile()) return false;
        SQLiteDatabase d;
        try { d = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS, new android.database.DatabaseErrorHandler() { @Override public void onCorruption(SQLiteDatabase x) { } }); } catch (Throwable e) { return false; }
        try { return rows(d, t); } finally { try { d.close(); } catch (Throwable ignored) { } }
    }

    private static boolean rows(SQLiteDatabase d, long t) {
        String[] w = { String.valueOf(t - ActiveRule151.WINDOW_S), String.valueOf(t) };
        try (Cursor q = d.rawQuery("SELECT ts, hr, steps, act, substr(rec,42,4) FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", w)) {
            int n = 0, m = q.getCount(); long[] ts = new long[m]; int[] hr = new int[m], st = new int[m], ac = new int[m]; float[] dy = new float[m];
            while (n < m && q.moveToNext()) { ts[n] = q.getLong(0); hr[n] = q.getInt(1); st[n] = q.getInt(2); ac[n] = q.getInt(3); byte[] b = q.getBlob(4); dy[n] = b != null && b.length == 4 ? R18Codec.f32(b, 0) : Float.NaN; n++; }
            if (ActiveRule151.moved(ts, st, ac, dy, n) || ActiveRule151.falling(t, ts, hr, n)) return true;
        } catch (Throwable ignored) { }      // no such table or a locked database: not known from here
        try (Cursor q = d.rawQuery("SELECT ms, hr FROM live_hr WHERE ms >= ? AND ms < ? ORDER BY ms", new String[] { w[0] + "000", w[1] + "000" })) {
            int n = 0, m = q.getCount(); long[] ts = new long[m]; int[] hr = new int[m];
            while (n < m && q.moveToNext()) { ts[n] = q.getLong(0) / 1000L; hr[n] = q.getInt(1); n++; }
            return ActiveRule151.falling(t, ts, hr, n);
        } catch (Throwable ignored) { return false; }
    }
}
