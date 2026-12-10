package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, XREF review): a cached day is worked out again when its count of stored per-second rows changed (an imported pull or a restore added
//   rows: COUNT(*) over the day's primary-key range, the days of the trend on every load, older kept days once per app start; cache version 2 keeps that count). The pulse
//   arrival takes ordinary readings only (lead runs: other body places and postures; Lab runs) and leaves out a reading whose report was set aside (files/removed, SafeKeep).
// FILE VERSION 0.129.0 (10 Dec 2026, XREF): NEW (builder X). Reads what the 'More from your data' card (XrefCard, XrefDetail) needs, READ-ONLY, on its own worker thread ("xref";
//   never the main thread): the strap's per-second records already in the day log (table r18, SELECT only, bytes 22-108 of each stored record) and, for the pulse arrival, the files the
//   Full pull already reads for a reading (its live ECG frames realtime_ecg_bin_*, the stored green-light records R20 from historical_bin_* through ReadingFrames.collect, its reading notes,
//   the cuff log bp_captures.csv). No table, column, capture, export or strap command is added or changed. One small cache file in the app's private files folder (xref_cache.bin):
//   the numbers of finished days (a day is final 2 h after its night's end has been recorded) and of finished readings, so only the newest day and new readings are worked out again.
//   A 'unit' = one local day D: its day 07:00-23:00 (settling uses 07:00-21:00) and the night after it, 23:00 D to 07:00 D+1 (records read 07:00 D to 07:10 D+1). The local clock
//   (TimeZone.getDefault()) sets the hours, so a clock-change night is 7 or 9 hours long.

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;

final class XrefData {
    private XrefData() {}

    static final int VERSION = 2;                     // cache format and method: another number drops the cache (2: rows = the stored row count of the unit)
    static final String CACHE = "xref_cache.bin";
    static final int FIRST_DAYS = 14;                 // units worked out at most per load (the 7-night trend and 7 more nights for 'your usual')
    static final int KEEP_DAYS = 40;                  // units kept in the cache (30 days of 'usual' before the trend)
    static final long FINAL_AFTER_S = 2 * 3600L;      // a unit is final once the newest record is this far past its end
    static final int READINGS = 14, READINGS_SHOWN = 7;
    static final long READING_GIVE_UP_S = 3 * 86400L; // a reading still without stored pulse records after this long is left as it is
    static final long RELOAD_MS = 10 * 60000L;
    static final String NO_R20 = "The strap sends a reading's pulse-light record (R20) with a later history pull; it is not on this phone yet.";

    // ------------------------------------------------------------------ what the card shows
    static final class Unit {
        String key = ""; long d0, s1, n0, n1, end, seen; int rows; boolean fin;
        XrefMetrics.Dip dip; XrefMetrics.Arousal ar; XrefMetrics.Rsa rsa; XrefMetrics.Settle se; String tl = ""; long tl0;
    }
    static final class Reading {
        long unix, binLen, noteStart, hist; String file = "", why = ""; boolean fin, needHist; int sys, dia; long cuffAt;
        XrefMetrics.Pat pat;
    }
    static final class Snap {
        final List<Unit> units = new ArrayList<>(); final List<Reading> readings = new ArrayList<>();
        long newest, builtMs; boolean partial; String why = ""; TimeZone tz = TimeZone.getDefault();
        /** The newest unit whose night is worked out (null = none). */
        Unit lastNight() { for (int i = units.size() - 1; i >= 0; i--) if (units.get(i).dip != null) return units.get(i); return null; }
        /** The newest unit with a settling number, else the newest with any settling result. */
        Unit lastSettle() { for (int i = units.size() - 1; i >= 0; i--) { Unit u = units.get(i); if (u.se != null && u.se.enough) return u; } for (int i = units.size() - 1; i >= 0; i--) if (units.get(i).se != null) return units.get(i); return null; }
        /** The newest reading with a pulse arrival number (null = none). */
        Reading lastPat() { for (int i = readings.size() - 1; i >= 0; i--) { Reading r = readings.get(i); if (r.pat != null && r.pat.enough) return r; } return null; }
    }

    interface Listener { void loaded(Snap s); }

    private static volatile Snap last;
    private static volatile long startedMs;
    private static final AtomicBoolean BUSY = new AtomicBoolean(false);
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override public Thread newThread(Runnable r) { Thread t = new Thread(r, "xref"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; }
    });

    /** The last snapshot built (any thread; never reads a file). Null before the first load. */
    static Snap held() { return last; }

    /** Starts a load on the "xref" thread unless one runs or the last one started under RELOAD_MS ago (force: the age is ignored). The listener runs on that thread. */
    static boolean loadIfStale(Context c, final Listener l, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && last != null && now - startedMs < RELOAD_MS) return false;
        if (!BUSY.compareAndSet(false, true)) return false;
        startedMs = now;
        final Context app = c.getApplicationContext();
        try {
            EXEC.execute(new Runnable() { @Override public void run() {
                try { build(app, l); } catch (Throwable ignored) { } finally { BUSY.set(false); }
                Snap s = last; if (l != null && s != null) try { l.loaded(s); } catch (Throwable ignored) { }
            } });
        } catch (Throwable t) { BUSY.set(false); return false; }
        return true;
    }

    static boolean busy() { return BUSY.get(); }

    // ------------------------------------------------------------------ the load (worker thread only)
    private static void build(Context c, Listener l) throws Exception {
        TimeZone tz = TimeZone.getDefault();
        File cache = new File(c.getFilesDir(), CACHE);
        Cached old = readCache(cache, tz);
        Snap s = new Snap(); s.tz = tz;
        SQLiteDatabase db = DayLog.db(c);
        long newest = scalar(db, "SELECT IFNULL(MAX(ts), 0) FROM r18"), oldest = scalar(db, "SELECT IFNULL(MIN(ts), 0) FROM r18");
        s.newest = newest;
        if (newest <= 0) s.why = "No strap records yet: the day logger keeps them.";
        else {
            String[] keys = unitKeys(newest, tz, FIRST_DAYS);
            Map<String, Unit> have = new HashMap<>(); for (Unit u : old.units) have.put(u.key, u);
            Set<String> window = new HashSet<>(); for (String k : keys) window.add(k);
            List<Unit> out = new ArrayList<>();
            long cut = newest - KEEP_DAYS * 86400L;
            boolean checkOld = !olderChecked;
            for (Unit u : old.units) {                                          // older finished units (for 'your usual'); their row counts checked once per app start
                if (!u.fin || u.end < cut || window.contains(u.key)) continue;
                if (checkOld && redo(u, count(db, u), newest)) { Unit nu = bounds(u.key, tz); if (nu != null) { compute(db, nu, newest); out.add(nu); continue; } }
                out.add(u);
            }
            olderChecked = true;
            int done = 0;
            for (int i = keys.length - 1; i >= 0; i--) {                       // newest first, so the card fills quickly
                Unit u = have.get(keys[i]);
                if (u != null && !redo(u, u.fin ? count(db, u) : u.rows, newest)) { out.add(u); continue; }
                Unit nu = bounds(keys[i], tz);
                if (nu == null) continue;
                if (oldest <= 0 || oldest > nu.end) { nu.seen = newest; nu.fin = newest >= nu.end + FINAL_AFTER_S; out.add(nu); continue; }      // no records in this unit
                compute(db, nu, newest);
                out.add(nu);
                if (++done <= 2 && l != null) { Snap p = assemble(out, old.readings, newest, tz, true); last = p; try { l.loaded(p); } catch (Throwable ignored) { } }
            }
            s.units.addAll(dedupe(out));
        }
        List<Reading> rd = readings(c, old.readings, tz);
        s.readings.addAll(rd);
        s.builtMs = System.currentTimeMillis();
        last = assemble(s.units, s.readings, newest, tz, false); last.why = s.why;
        writeCache(cache, tz, last);
    }

    private static List<Unit> dedupe(List<Unit> in) {
        Map<String, Unit> m = new HashMap<>(); for (Unit u : in) m.put(u.key, u);
        List<Unit> o = new ArrayList<>(m.values());
        Collections.sort(o, new Comparator<Unit>() { @Override public int compare(Unit a, Unit b) { return Long.compare(a.d0, b.d0); } });
        return o;
    }

    private static Snap assemble(List<Unit> units, List<Reading> readings, long newest, TimeZone tz, boolean partial) {
        Snap p = new Snap(); p.tz = tz; p.newest = newest; p.partial = partial; p.builtMs = System.currentTimeMillis();
        p.units.addAll(dedupe(units));
        List<Reading> r = new ArrayList<>(readings);
        Collections.sort(r, new Comparator<Reading>() { @Override public int compare(Reading a, Reading b) { return Long.compare(a.unix, b.unix); } });
        p.readings.addAll(r);
        return p;
    }

    private static long scalar(SQLiteDatabase db, String sql) {
        Cursor q = db.rawQuery(sql, null);
        try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    /** The unit keys (local yyyy-MM-dd) from the unit holding newest back n units, oldest first. A record before 07:00 belongs to the unit of the day before. Pure. */
    static String[] unitKeys(long newest, TimeZone tz, int n) {
        Calendar c = new GregorianCalendar(tz, Locale.UK); c.setTimeInMillis(newest * 1000L);
        if (c.get(Calendar.HOUR_OF_DAY) < 7) c.add(Calendar.DAY_OF_MONTH, -1);
        String[] k = new String[n + 1];
        for (int i = n; i >= 0; i--) { k[i] = String.format(Locale.UK, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)); c.add(Calendar.DAY_OF_MONTH, -1); }
        return k;
    }

    /** The unit of local day key: d0 07:00, s1 21:00, n0 23:00 of that day, n1 07:00 the next day, end = n1 + 600 s. Pure. */
    static Unit bounds(String key, TimeZone tz) {
        try {
            String[] p = key.split("-"); int y = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]) - 1, d = Integer.parseInt(p[2]);
            Unit u = new Unit(); u.key = key;
            u.d0 = at(tz, y, m, d, 0, 7); u.s1 = at(tz, y, m, d, 0, 21); u.n0 = at(tz, y, m, d, 0, 23); u.n1 = at(tz, y, m, d, 1, 7); u.end = u.n1 + 600L;
            return u;
        } catch (Exception e) { return null; }
    }

    private static long at(TimeZone tz, int y, int m, int d, int plusDays, int hour) {
        Calendar c = new GregorianCalendar(tz, Locale.UK); c.clear(); c.set(y, m, d, 0, 0, 0); c.add(Calendar.DAY_OF_MONTH, plusDays); c.set(Calendar.HOUR_OF_DAY, hour);
        return c.getTimeInMillis() / 1000L;
    }

    /** Reads the unit's records (07:00 to 07:10 next day) and works out what is due: the night numbers once the night's records reach its end, settling always. */
    static void compute(SQLiteDatabase db, Unit u, long newest) {
        XrefMetrics.Grid g = new XrefMetrics.Grid(u.d0, (int) (u.end - u.d0 + 1));
        Cursor q = db.rawQuery("SELECT ts, substr(rec, 23, 87) FROM r18 WHERE ts >= ? AND ts <= ? ORDER BY ts", new String[] { String.valueOf(u.d0), String.valueOf(u.end) });
        int rows = 0;
        try { while (q.moveToNext()) { rows++; byte[] b = q.isNull(1) ? null : q.getBlob(1); if (b != null) XrefMetrics.put(g, q.getLong(0), b, 22); } } finally { q.close(); }
        work(g, u, newest);
        u.rows = rows;                                                          // the stored row count (redo compares it with COUNT(*) later)
    }

    private static volatile boolean olderChecked;

    /** COUNT(*) of r18 over the unit's range (a primary-key range: reads that range only). */
    static long count(SQLiteDatabase db, Unit u) {
        Cursor q = db.rawQuery("SELECT COUNT(*) FROM r18 WHERE ts >= ? AND ts <= ?", new String[] { String.valueOf(u.d0), String.valueOf(u.end) });
        try { return q.moveToFirst() ? q.getLong(0) : -1L; } finally { q.close(); }
    }

    /** Whether a cached unit is worked out again: a final unit when its stored row count changed (an imported pull, a restore), an unfinished one when newer records came. Pure. */
    static boolean redo(Unit u, long count, long newest) { return u == null || (u.fin ? count != u.rows : u.seen != newest); }

    /** The numbers of one unit from its grid (pure; the test feeds synthetic grids). */
    static void work(XrefMetrics.Grid g, Unit u, long newest) {
        u.rows = g.records(); u.seen = newest; u.fin = newest >= u.end + FINAL_AFTER_S;
        u.se = XrefMetrics.settling(g, u.d0, Math.min(u.s1, newest + 1));
        if (newest >= u.end) {
            u.dip = XrefMetrics.dip(g, u.n0, u.n1, u.d0, u.n0);
            u.ar = XrefMetrics.arousal(g, u.n0, u.n1);
            u.rsa = XrefMetrics.rsa(g, u.n0, u.n1);
            u.tl0 = u.n0 - 3600L; u.tl = XrefMetrics.timeline(g, u.tl0, u.n1);
        }
    }

    // ------------------------------------------------------------------ pulse arrival: the ECG readings
    private static String notesKey = ""; private static Map<Long, Map<String, String>> notesHeld = new HashMap<>();

    private static Map<Long, Map<String, String>> notes(File dir) {
        File f = new File(dir, "reading_notes.csv"); String k = f.exists() ? f.length() + ":" + f.lastModified() : "none";
        if (!k.equals(notesKey)) { notesHeld = ReadingNotes.all(dir); notesKey = k; }
        return notesHeld;
    }

    /** The notes of the reading started within 30 s of sec (nearest), and that start second in out[0]; empty map when none. */
    static Map<String, String> noteOf(Map<Long, Map<String, String>> all, long sec, long[] out) {
        Map<String, String> best = new HashMap<>(); long bd = Long.MAX_VALUE;
        for (Map.Entry<Long, Map<String, String>> e : all.entrySet()) { long d = Math.abs(e.getKey() - sec); if (d <= 30 && d < bd) { bd = d; best = e.getValue(); if (out != null) out[0] = e.getKey(); } }
        return best;
    }

    private static List<Reading> readings(Context c, List<Reading> old, TimeZone tz) {
        File dir = c.getExternalFilesDir(null);
        List<Reading> out = new ArrayList<>();
        if (dir == null) return out;
        File[] fs = dir.listFiles(); if (fs == null) return out;
        List<long[]> bins = new ArrayList<>(); Map<Long, File> byStart = new HashMap<>(); long hist = 0;
        for (File f : fs) {
            String n = f.getName();
            if (n.startsWith("historical_bin_") && n.endsWith(".bin")) { try { hist = Math.max(hist, Long.parseLong(n.substring(15, n.length() - 4))); } catch (NumberFormatException ignored) { } continue; }
            if (!n.startsWith("realtime_ecg_bin_") || !n.endsWith(".bin") || f.length() < 60000) continue;
            try { long st = Long.parseLong(n.substring(17, n.length() - 4)); if (!byStart.containsKey(st) || f.length() > byStart.get(st).length()) byStart.put(st, f); } catch (NumberFormatException ignored) { }
        }
        for (long st : byStart.keySet()) bins.add(new long[] { st });
        Collections.sort(bins, new Comparator<long[]>() { @Override public int compare(long[] a, long[] b) { return Long.compare(b[0], a[0]); } });
        Map<String, Reading> have = new HashMap<>(); for (Reading r : old) have.put(r.file, r);
        Map<Long, Map<String, String>> nts = notes(dir);
        Set<Long> listed = reportStamps(fs), removed = reportStamps(new File(dir, "removed").listFiles());
        List<BpCapture.Cap> caps = null;
        long nowS = System.currentTimeMillis() / 1000L;
        for (long[] b : bins) {
            if (out.size() >= READINGS) break;
            File f = byStart.get(b[0]);
            Reading r = have.get(f.getName());
            long[] ns = { 0L }; Map<String, String> note = noteOf(nts, b[0], ns);
            if (!use(ReadingsIndex.kindOf(note.get("lead_run"), note.get("run")), aside(listed, removed, b[0]))) continue;
            boolean redo = r == null || r.binLen != f.length() || (!r.fin && hist > r.hist);
            if (redo) {
                r = new Reading(); r.unix = b[0]; r.file = f.getName(); r.binLen = f.length(); r.hist = hist; r.noteStart = ns[0];
                try { patOf(dir, f, note, ns[0], r); } catch (Throwable t) { r.pat = null; r.why = "This reading could not be read."; }
                r.fin = !r.needHist || nowS - r.unix > READING_GIVE_UP_S;      // only a missing pulse record is looked for again (after a newer history file)
            }
            r.sys = 0; r.dia = 0; r.cuffAt = 0;                            // the cuff: typed at any time, so looked up on every load
            long[] cf = BpLog.parseNote(note.get("bp_before")); if (cf == null) cf = BpLog.parseNote(note.get("bp_after"));
            if (cf != null) { r.sys = (int) cf[0]; r.dia = (int) cf[1]; r.cuffAt = cf[3]; }
            else {
                if (caps == null) caps = BpCapture.load(dir);
                BpCapture.Cap k = cuffNear(caps, r.unix);
                if (k != null) { r.sys = k.sys; r.dia = k.dia; r.cuffAt = k.ms / 1000L; }
            }
            out.add(r);
        }
        return out;
    }

    /** Whether a reading feeds the pulse arrival: ordinary readings only (a lead run sits elsewhere on the body, a Lab run is a test signal), and not one set aside. Pure. */
    static boolean use(int kind, boolean setAside) { return kind == ReadingsIndex.ORDINARY && !setAside; }

    /** A reading is set aside when its report is in files/removed (SafeKeep.setAside) and no report of it is left on the list (both within 30 s of its start). Pure. */
    static boolean aside(Set<Long> listed, Set<Long> removed, long start) { return near(removed, start) && !near(listed, start); }
    private static boolean near(Set<Long> s, long t) { if (s != null) for (long x : s) if (Math.abs(x - t) <= 30) return true; return false; }

    /** The start seconds of the ECG reports among these files (ecg_report_<s>.html, also with the "<ms>_" prefix setAside gives a second copy of a name). Pure. */
    static Set<Long> reportStamps(File[] fs) {
        Set<Long> s = new HashSet<>(); if (fs == null) return s;
        for (File f : fs) { long u = reportStamp(f.getName()); if (u > 0) s.add(u); }
        return s;
    }
    static long reportStamp(String name) {
        int i = name == null ? -1 : name.indexOf("ecg_report_"); if (i < 0 || !name.endsWith(".html")) return 0L;
        int a = i + 11, b = a; while (b < name.length() && b - a < 10 && Character.isDigit(name.charAt(b))) b++;
        try { return b - a == 10 ? Long.parseLong(name.substring(a, b)) : 0L; } catch (NumberFormatException e) { return 0L; }
    }

    /** The cuff reading for an ECG that started at startSec: the newest from 10 minutes before to 20 minutes after the start (BpLog's before / after windows), or null. Pure. */
    static BpCapture.Cap cuffNear(List<BpCapture.Cap> caps, long startSec) {
        BpCapture.Cap best = null; if (caps == null) return null;
        long a = startSec * 1000L - BpLog.PROMPT_BEFORE_MS, b = startSec * 1000L + BpLog.AFTER_MAX_MS;
        for (BpCapture.Cap k : caps) if (k.ms >= a && k.ms <= b && k.sys > 0 && k.dia > 0) { if (best == null || Math.abs(k.ms - startSec * 1000L) < Math.abs(best.ms - startSec * 1000L)) best = k; }
        return best;
    }

    /** The pulse arrival of one reading from its files (no Android: the off-phone check runs this on an export). */
    static void patOf(File dir, File bin, Map<String, String> note, long noteStart, Reading r) throws IOException {
        if (bin.length() > 80L * 1024 * 1024) { r.why = "This reading's file is too large to read here."; return; }
        byte[] all = Files.readAllBytes(bin.toPath());
        List<byte[]> live16 = new ArrayList<>();
        for (byte[] f : ProAnalysis.frames(all)) if (f.length == 1584 && ProAnalysis.crcOk(f)) live16.add(f);
        if (live16.size() < 10) { r.why = "Too little ECG in this reading."; return; }
        Ecg e = ecg(live16, ReadingPull.sampleClock(live16));
        double t0 = ProAnalysis.u32(live16.get(0), 15), t1 = ProAnalysis.u32(live16.get(live16.size() - 1), 15);
        ReadingFrames.Sets S = ReadingFrames.collect(dir, t0, t1);
        double[][] gr = green(S.r20);
        if (gr[0].length < 150) { r.why = NO_R20; r.needHist = true; return; }
        Set<Integer> mov = new HashSet<>(); double ref;
        String mt = note.get("motion_moving_times_s");
        if (mt != null && noteStart > 0) { ref = noteStart; mov = movingSet(mt); }
        else { ref = (long) t0; for (byte[] f : S.r18) { double a = R18Codec.f32(f, 41); if (a > XrefMetrics.MOVE_G) mov.add((int) (R18Codec.ts(f) - (long) t0)); } }
        r.pat = XrefMetrics.pat(e.t, e.x, e.bad, gr[0], gr[1], ref, mov);
        if (r.pat.rPeaks < 3) r.why = "No clear ECG beats in this reading.";
    }

    /** "34;35;42" -> {34, 35, 42}. Pure. */
    static Set<Integer> movingSet(String v) {
        Set<Integer> s = new HashSet<>(); if (v == null) return s;
        for (String p : v.split("[;\\s]+")) { try { if (!p.trim().isEmpty()) s.add((int) Math.round(Double.parseDouble(p.trim()))); } catch (NumberFormatException ignored) { } }
        return s;
    }

    // ------------------------------------------------------------------ frames to samples (pure; the same reading of the frames as the Full pull, ReadingPull.build)
    static final class Ecg { double[] t = new double[0], x = new double[0]; boolean[] bad = new boolean[0]; }

    /** Layout-16 frames in order with their sample-clock start times (ReadingPull.sampleClock): every sample's time, the strap's signed count, bad = lead off or at the rail. */
    static Ecg ecg(List<byte[]> fr, double[] clk) {
        int n = 0; for (byte[] f : fr) n += Math.min(500, ProAnalysis.u16(f, 32));
        Ecg e = new Ecg(); e.t = new double[n]; e.x = new double[n]; e.bad = new boolean[n];
        int p = 0;
        for (int i = 0; i < fr.size(); i++) {
            byte[] f = fr.get(i); int m = Math.min(500, ProAnalysis.u16(f, 32));
            for (int k = 0; k < m; k++) {
                int b0 = f[34 + 3 * k] & 0xFF; int r = ((b0 & 3) << 16) | ((f[35 + 3 * k] & 0xFF) << 8) | (f[36 + 3 * k] & 0xFF); if ((r & 0x20000) != 0) r -= 0x40000;
                e.t[p] = clk[i] + k / 500.0; e.x[p] = r; e.bad[p] = (b0 & 0x80) == 0 || Math.abs(r) >= 126900; p++;
            }
        }
        return e;
    }

    /** Layout-20 frames: block 0 (green LED), photodiode slot A, 50 Hz frames only (u16 at byte 23), on the strap's SAMPLE clock as ReadingPull.sampleClock puts the ECG (agent T,
     *  10 Dec: R16 and R20 records with the same counter carry the same stamp and both streams run on across records; the raw stamp alone dithers by 10 ms in about 3 % of records):
     *  inside a run of consecutive record counters (u32 at byte 11) sample k of a record is at anchor + (samples before it in the run + k) / 50, the anchor = the median of
     *  (stamp - samples before / 50) over the run. The first record of a run when it holds fewer than 50 samples (the 25-sample start record) is left out: neither its start nor its
     *  end joins the next record. Returns {t, raw count} by time. */
    static double[][] green(List<byte[]> r20) {
        List<byte[]> fr = new ArrayList<>();
        if (r20 != null) for (byte[] f : r20) {
            if (f == null || f.length < 26 + 21 + 200 || ProAnalysis.u16(f, 23) != 50) continue;
            int n = f[26] & 0xFF; if (n < 1 || n > 50) continue;
            fr.add(f);
        }
        Collections.sort(fr, new Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { int c = Long.compare(ProAnalysis.u32(a, 11), ProAnalysis.u32(b, 11)); return c != 0 ? c : Double.compare(stamp(a), stamp(b)); } });
        List<double[]> v = new ArrayList<>();
        int i = 0, m = fr.size();
        while (i < m) {
            int j = i; while (j + 1 < m && ProAnalysis.u32(fr.get(j + 1), 11) == ProAnalysis.u32(fr.get(j), 11) + 1) j++;
            int a = i; if ((fr.get(a)[26] & 0xFF) < 50) a++;                                     // the short start record of a run
            if (a <= j) {
                int len = j - a + 1; double[] off = new double[len]; long c = 0; long[] cum = new long[len];
                for (int k = 0; k < len; k++) { byte[] f = fr.get(a + k); cum[k] = c; off[k] = stamp(f) - c / 50.0; c += f[26] & 0xFF; }
                double anchor = XrefMetrics.median(off, len);
                for (int k = 0; k < len; k++) {
                    byte[] f = fr.get(a + k); int n = f[26] & 0xFF;
                    for (int q = 0; q < n; q++) { int o = 26 + 21 + 4 * q; int r = (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8) | ((f[o + 2] & 0xFF) << 16); if ((r & 0x800000) != 0) r -= 0x1000000; v.add(new double[] { anchor + (cum[k] + q) / 50.0, r }); }
                }
            }
            i = j + 1;
        }
        Collections.sort(v, new Comparator<double[]>() { @Override public int compare(double[] a, double[] b) { return Double.compare(a[0], b[0]); } });
        double[][] o = { new double[v.size()], new double[v.size()] };
        for (int k = 0; k < v.size(); k++) { o[0][k] = v.get(k)[0]; o[1][k] = v.get(k)[1]; }
        return o;
    }

    private static double stamp(byte[] f) { return ProAnalysis.u32(f, 15) + ProAnalysis.u16(f, 19) / 32768.0; }

    // ------------------------------------------------------------------ the cache file (pure streams; a failed read is an empty cache)
    static final class Cached { final List<Unit> units = new ArrayList<>(); final List<Reading> readings = new ArrayList<>(); }

    static Cached readCache(File f, TimeZone tz) {
        Cached c = new Cached();
        if (f == null || !f.exists()) return c;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) { read(in, tz, c); }
        catch (Throwable t) { return new Cached(); }
        return c;
    }

    static void read(DataInputStream in, TimeZone tz, Cached c) throws IOException {
        if (in.readInt() != VERSION) return;
        boolean sameTz = in.readUTF().equals(tz.getID());
        int nu = in.readInt();
        for (int i = 0; i < nu; i++) { Unit u = readUnit(in); if (sameTz) c.units.add(u); }
        int nr = in.readInt();
        for (int i = 0; i < nr; i++) c.readings.add(readReading(in));
    }

    static void writeCache(File f, TimeZone tz, Snap s) {
        File tmp = new File(f.getPath() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))) { write(out, tz, s); }
        catch (Throwable t) { tmp.delete(); return; }
        if (!tmp.renameTo(f)) tmp.delete();
    }

    static void write(DataOutputStream out, TimeZone tz, Snap s) throws IOException {
        out.writeInt(VERSION); out.writeUTF(tz.getID());
        out.writeInt(s.units.size()); for (Unit u : s.units) writeUnit(out, u);
        out.writeInt(s.readings.size()); for (Reading r : s.readings) writeReading(out, r);
    }

    private static void wd(DataOutputStream o, double v) throws IOException { o.writeDouble(v); }
    private static void wa(DataOutputStream o, int[] a) throws IOException { o.writeInt(a.length); for (int v : a) o.writeInt(v); }
    private static int[] ra(DataInputStream in) throws IOException { int n = in.readInt(); if (n < 0 || n > 100) throw new IOException("len"); int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = in.readInt(); return a; }
    private static int cnt(DataInputStream in, int max) throws IOException { int n = in.readInt(); if (n < 0 || n > max) throw new IOException("len"); return n; }

    static void writeUnit(DataOutputStream o, Unit u) throws IOException {
        o.writeUTF(u.key); o.writeLong(u.d0); o.writeLong(u.s1); o.writeLong(u.n0); o.writeLong(u.n1); o.writeLong(u.end); o.writeLong(u.seen); o.writeInt(u.rows); o.writeBoolean(u.fin);
        o.writeBoolean(u.dip != null);
        if (u.dip != null) { wd(o, u.dip.value); wd(o, u.dip.night); wd(o, u.dip.day); o.writeInt(u.dip.nWin); o.writeInt(u.dip.nStill); o.writeBoolean(u.dip.enough); }
        o.writeBoolean(u.ar != null);
        if (u.ar != null) {
            XrefMetrics.Arousal a = u.ar;
            wd(o, a.perHour); wd(o, a.hoursAsleep); wd(o, a.chancePct); wd(o, a.riseMed); o.writeBoolean(a.enough);
            o.writeInt(a.surges); o.writeInt(a.with); o.writeInt(a.both); o.writeInt(a.moveOnly); o.writeInt(a.weakOnly); o.writeInt(a.neither); o.writeLong(a.a0); o.writeLong(a.a1);
            o.writeInt(a.list.size()); for (XrefMetrics.Surge x : a.list) { o.writeLong(x.t); o.writeBoolean(x.move); o.writeBoolean(x.weak); wd(o, x.rise); }
            wa(o, a.hAll); wa(o, a.hBoth); wa(o, a.hOne); wa(o, a.hNone); wa(o, a.hAsleepMin);
        }
        o.writeBoolean(u.rsa != null);
        if (u.rsa != null) { wd(o, u.rsa.value); wd(o, u.rsa.breathsPerMin); wd(o, u.rsa.q25); wd(o, u.rsa.q75); o.writeInt(u.rsa.windows); o.writeBoolean(u.rsa.enough); }
        o.writeBoolean(u.se != null);
        if (u.se != null) {
            wd(o, u.se.value); wd(o, u.se.q25); wd(o, u.se.q75); o.writeInt(u.se.bursts); o.writeInt(u.se.timed); o.writeBoolean(u.se.enough);
            o.writeInt(u.se.list.size()); for (XrefMetrics.Burst b : u.se.list) { o.writeLong(b.t); o.writeInt(b.dur); wd(o, b.base); wd(o, b.peak); wd(o, b.lat); }
        }
        o.writeUTF(u.tl == null ? "" : u.tl); o.writeLong(u.tl0);
    }

    static Unit readUnit(DataInputStream in) throws IOException {
        Unit u = new Unit();
        u.key = in.readUTF(); u.d0 = in.readLong(); u.s1 = in.readLong(); u.n0 = in.readLong(); u.n1 = in.readLong(); u.end = in.readLong(); u.seen = in.readLong(); u.rows = in.readInt(); u.fin = in.readBoolean();
        if (in.readBoolean()) { XrefMetrics.Dip d = new XrefMetrics.Dip(); d.value = in.readDouble(); d.night = in.readDouble(); d.day = in.readDouble(); d.nWin = in.readInt(); d.nStill = in.readInt(); d.enough = in.readBoolean(); u.dip = d; }
        if (in.readBoolean()) {
            XrefMetrics.Arousal a = new XrefMetrics.Arousal();
            a.perHour = in.readDouble(); a.hoursAsleep = in.readDouble(); a.chancePct = in.readDouble(); a.riseMed = in.readDouble(); a.enough = in.readBoolean();
            a.surges = in.readInt(); a.with = in.readInt(); a.both = in.readInt(); a.moveOnly = in.readInt(); a.weakOnly = in.readInt(); a.neither = in.readInt(); a.a0 = in.readLong(); a.a1 = in.readLong();
            int n = cnt(in, 5000); for (int i = 0; i < n; i++) { XrefMetrics.Surge x = new XrefMetrics.Surge(); x.t = in.readLong(); x.move = in.readBoolean(); x.weak = in.readBoolean(); x.rise = in.readDouble(); a.list.add(x); }
            a.hAll = ra(in); a.hBoth = ra(in); a.hOne = ra(in); a.hNone = ra(in); a.hAsleepMin = ra(in);
            u.ar = a;
        }
        if (in.readBoolean()) { XrefMetrics.Rsa r = new XrefMetrics.Rsa(); r.value = in.readDouble(); r.breathsPerMin = in.readDouble(); r.q25 = in.readDouble(); r.q75 = in.readDouble(); r.windows = in.readInt(); r.enough = in.readBoolean(); u.rsa = r; }
        if (in.readBoolean()) {
            XrefMetrics.Settle s = new XrefMetrics.Settle(); s.value = in.readDouble(); s.q25 = in.readDouble(); s.q75 = in.readDouble(); s.bursts = in.readInt(); s.timed = in.readInt(); s.enough = in.readBoolean();
            int n = cnt(in, 5000); for (int i = 0; i < n; i++) { XrefMetrics.Burst b = new XrefMetrics.Burst(); b.t = in.readLong(); b.dur = in.readInt(); b.base = in.readDouble(); b.peak = in.readDouble(); b.lat = in.readDouble(); s.list.add(b); }
            u.se = s;
        }
        u.tl = in.readUTF(); u.tl0 = in.readLong();
        return u;
    }

    static void writeReading(DataOutputStream o, Reading r) throws IOException {
        o.writeLong(r.unix); o.writeLong(r.binLen); o.writeLong(r.noteStart); o.writeLong(r.hist); o.writeUTF(r.file); o.writeUTF(r.why); o.writeBoolean(r.fin); o.writeBoolean(r.needHist);
        o.writeBoolean(r.pat != null);
        if (r.pat != null) { wd(o, r.pat.value); wd(o, r.pat.q25); wd(o, r.pat.q75); o.writeInt(r.pat.beats); o.writeInt(r.pat.rPeaks); o.writeBoolean(r.pat.enough); }
    }

    static Reading readReading(DataInputStream in) throws IOException {
        Reading r = new Reading();
        r.unix = in.readLong(); r.binLen = in.readLong(); r.noteStart = in.readLong(); r.hist = in.readLong(); r.file = in.readUTF(); r.why = in.readUTF(); r.fin = in.readBoolean(); r.needHist = in.readBoolean();
        if (in.readBoolean()) { XrefMetrics.Pat p = new XrefMetrics.Pat(); p.value = in.readDouble(); p.q25 = in.readDouble(); p.q75 = in.readDouble(); p.beats = in.readInt(); p.rPeaks = in.readInt(); p.enough = in.readBoolean(); r.pat = p; }
        return r;
    }
}
