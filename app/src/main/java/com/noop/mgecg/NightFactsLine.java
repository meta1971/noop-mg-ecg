package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) NEW. Puts NightFacts' lines on the HRV page and the sleep research page. Reads the stored nights (night_stats) and, once per night, its records from the day log
//   on a worker thread; what a night gave is kept in the preferences 'night_facts' under its bed time with the rule, the stored row's record count and its newest record, so late data works it out again.
//   Reads only: nothing in the day log changes. On copy C (ankle) no line is shown: there the strap calls sleep too early.

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

final class NightFactsLine {
    private NightFactsLine() {}

    static final String PREFS = "night_facts";
    static final String WAIT = "Reading your nights...";
    static final String NONE = "Nothing to show yet: each line needs " + NightFacts.MIN_NIGHTS + " whole nights and must hold on 7 of 10.";
    static final String ANKLE = "Left out on this copy: on the ankle the strap often calls sleep hours too early.";
    static final String FAIL = "The stored nights could not be read just now.";
    interface Say { void line(String t); }

    private static final Object LOCK = new Object();      // one reader at a time: a second page waits, then finds the nights kept
    private static volatile String last = "";             // the last text, shown while the nights are read again

    private static boolean gone(Activity a) { return a.isFinishing() || a.isDestroyed(); }
    private static void say(final Activity a, final Say s, final String t) {
        a.runOnUiThread(new Runnable() { @Override public void run() { if (!gone(a)) try { s.line(t); } catch (Throwable ignored) { } } });
    }

    /** The pulse and HRV lines into view (call on the UI thread; the work runs on its own thread). */
    static void nights(final Activity a, final TextView view) {
        if (CopyB.C) { view.setText(ANKLE); return; }
        if (!last.isEmpty()) view.setText(last);
        final Say s = new Say() { @Override public void line(String t) { view.setText(t); } };
        Thread th = new Thread(new Runnable() { @Override public void run() {
            String t;
            try { List<NightFacts.Vals> v = vals(a, s); if (v == null) return; t = join(NightFacts.pulse(v), NightFacts.hrv(v)); last = t; } catch (Throwable e) { t = last.isEmpty() ? FAIL : last; }
            say(a, s, t);
        } }, "night-facts");
        th.setPriority(Thread.MIN_PRIORITY); th.start();
    }

    /** The wake line to say, only when there is one (call on the UI thread). */
    static void wake(final Activity a, final Say s) {
        if (CopyB.C) return;
        new Thread(new Runnable() { @Override public void run() {
            try { String t = NightFacts.wakeText(NightFacts.wake(NightFacts.usable(stored(DayLog.db(a.getApplicationContext()))), TimeZone.getDefault())); if (t != null) say(a, s, t); } catch (Throwable ignored) { }
        } }, "night-facts-wake").start();
    }

    static String join(String p, String h) { return p == null && h == null ? NONE : p == null ? h : h == null ? p : p + "\n\n" + h; }

    private static List<NightFacts.Night> stored(SQLiteDatabase d) {
        List<NightFacts.Night> out = new ArrayList<NightFacts.Night>();
        Cursor q = d.rawQuery("SELECT bed, first_sleep, end_ts, partial, n_rec FROM night_stats WHERE end_ts IS NOT NULL AND first_sleep IS NOT NULL ORDER BY bed", null);
        try { while (q.moveToNext()) out.add(new NightFacts.Night(q.getLong(0), q.getLong(1), q.getLong(2), !q.isNull(3) && q.getInt(3) != 0, q.isNull(4) ? -1L : q.getLong(4))); } finally { q.close(); }
        return out;
    }

    /** Every night's values, from the kept ones or its records; null when the page went away first (what was worked out is kept). */
    private static List<NightFacts.Vals> vals(Activity a, Say s) {
        synchronized (LOCK) {
            Context c = a.getApplicationContext(); SQLiteDatabase d = DayLog.db(c); SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            List<NightFacts.Night> ns = NightFacts.usable(stored(d)); List<NightFacts.Vals> out = new ArrayList<NightFacts.Vals>(); Set<String> keys = new HashSet<String>();
            SharedPreferences.Editor e = sp.edit(); int made = 0;
            for (int i = 0; i < ns.size(); i++) {
                if (gone(a)) { e.apply(); return null; }
                NightFacts.Night n = ns.get(i); String key = String.valueOf(n.bed), sign = NightFacts.sign(n, newest(d, n)); keys.add(key);
                NightFacts.Vals v = NightFacts.kept(sp.getString(key, null), sign);
                if (v == null) {
                    if (made % 5 == 0 && last.isEmpty()) say(a, s, "Reading your nights: " + (i + 1) + " of " + ns.size() + " (once only)");
                    v = NightFacts.measure(records(d, n), n.first, n.end); e.putString(key, NightFacts.keep(sign, v));
                    if (++made % 5 == 0) { e.apply(); e = sp.edit(); }
                }
                out.add(v);
            }
            for (String k : sp.getAll().keySet()) if (!keys.contains(k)) e.remove(k);
            e.apply();
            return out;
        }
    }

    /** The newest record in the stored night's own window (a step on the primary key). */
    private static long newest(SQLiteDatabase d, NightFacts.Night n) {
        Cursor q = d.rawQuery("SELECT ts FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts DESC LIMIT 1", new String[] {String.valueOf(n.first), String.valueOf(n.end + 600L)});
        try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    private static List<byte[]> records(SQLiteDatabase d, NightFacts.Night n) {
        List<byte[]> out = new ArrayList<byte[]>();
        Cursor q = d.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(n.first), String.valueOf(n.end)});
        try { while (q.moveToNext()) { byte[] b = q.getBlob(0); if (b != null) out.add(b); } } finally { q.close(); }
        return out;
    }
}
