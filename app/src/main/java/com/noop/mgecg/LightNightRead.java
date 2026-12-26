package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTNIGHT) NEW. Reads the phone for the light pages 'QT follows the rate', 'After an early beat' and 'First and last sleep' (LightBuild's worker thread) and gives the numbers to
//   LightNight. Read only: the recorder's h10_ecg files (plain or packed in the archive), ts and state of r18, the list of nights.
//   Each night with the belt is read once, newest first, one file at a time; its small result (LightNight.Sum, sums and no samples) is kept as one line in cacheDir/light_keep/belt_nights.json and used again, also when the
//   belt files of that night are gone. A night is read again only when it has more belt data or more strap records than before. A night with a file that could not be read is shown but not kept.
//   While it reads, the page says which night (progress.txt in the opening's own folder); it stops when the pages are closed or opened anew, and the nights done stay.

import android.database.Cursor;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

final class LightNightRead {
    private LightNightRead() {}

    static final int LOOK = 60; static final long MORE_ROWS = 600L;
    private static final String KEPT = "belt_nights", PROGRESS = "progress.txt"; static final String CLOSED = "closed", WANT = "want";

    static LightPages.Out follow(LightBuild.Src s) { List<LightNight.Sum> l = nights(s); return out(LightNight.followJson(l), LightNight.followWhy(l)); }
    static LightPages.Out after(LightBuild.Src s) { List<LightNight.Sum> l = nights(s); return out(LightNight.afterJson(l), LightNight.afterWhy(l)); }
    static LightPages.Out asleep(LightBuild.Src s) { return out(LightNight.sleepJson(nights(s), s.tz), LightNight.NO_SLEEP); }
    private static LightPages.Out out(String json, String why) { return json == null ? LightPages.Out.none(why) : LightPages.Out.json(json); }

    // ------------------------------------------------------------------ between the page and the reading
    /** The page was closed: the reading stops after the piece it is at. */
    static void close(File dir) { try { if (dir.isDirectory()) LightBuild.write(new File(dir, CLOSED), "1"); } catch (Throwable ignored) { } }
    /** The page he looks at now: LightBuild takes it next. */
    static void want(File dir, String id) { try { if (dir.isDirectory()) LightBuild.write(new File(dir, WANT), id); } catch (Throwable ignored) { } }
    /** What the reading is at, one line; null when nothing was heard of it for so long. */
    static String progress(File dir, long nowMs, long longMs) { File f = new File(dir, PROGRESS); if (f.length() < 1 || f.length() > 400 || nowMs - f.lastModified() > longMs) return null; try (InputStream in = new java.io.FileInputStream(f)) { return new String(ArchiveRead.readAll(in), "UTF-8"); } catch (IOException e) { return null; } }
    private static void say(File dir, String t) { try { if (dir != null && dir.isDirectory()) LightBuild.write(new File(dir, PROGRESS), t); } catch (Throwable ignored) { } }
    static String line(int k, int n) { return n == 1 ? "Reading a belt night. It is kept, so this happens once." : "Reading belt night " + k + " of " + n + ". Nights already read are kept."; }
    private static LightBody.Stop stop(final LightBuild.Src s) { final File f = s.dir155 == null ? null : new File(s.dir155, CLOSED); return new LightBody.Stop() { private long at; private boolean shut; @Override public boolean stop() { if (shut || s.stop()) return true; long n = System.currentTimeMillis(); if (f != null && n - at > 300L) { at = n; shut = f.isFile(); } return shut; } }; }

    // ------------------------------------------------------------------ the nights
    static List<LightNight.Sum> lines(String t) { List<LightNight.Sum> o = new ArrayList<>(); if (t != null) for (String l : t.split("\n")) { LightNight.Sum s = LightNight.Sum.of(l); if (s != null) o.add(s); } return o; }
    static String text(List<LightNight.Sum> l) { StringBuilder b = new StringBuilder(); for (LightNight.Sum s : l) b.append(s.line()).append('\n'); return b.toString(); }
    /** The place of the kept night that began within an hour of this one; -1 without. */
    static int near(List<LightNight.Sum> l, long bed, long end) { for (int i = 0; i < l.size(); i++) if (l.get(i).bed < end && l.get(i).end > bed) return i; return -1; }
    /** A kept night is good enough: no more belt bytes and hardly more strap records are there now. */
    static boolean fresh(LightNight.Sum k, long bytes, long rows) { return k.bytes >= bytes && rows <= k.rows + MORE_ROWS; }

    /** Every night with the belt, oldest first; read once an opening. Never null. */
    static List<LightNight.Sum> nights(LightBuild.Src s) {
        if (s.nights155 != null) return s.nights155; String key = "night" + LightNight.RULE; List<LightNight.Sum> have = lines(LightMore.kept(s.c, KEPT, key)), show = new ArrayList<>(have); LightBody.Stop stop = stop(s); if (stop.stop()) return show;
        List<TodayModel.NightStat> all = Trends.allNights(s.data()); int i0 = Math.max(0, all.size() - LOOK); if (all.isEmpty()) return s.nights155 = show;
        List<LightMore.Src> ecg = LightMore.files(s.c.getExternalFilesDir(null), "h10_ecg_", all.get(i0).bed - H10Slice.ROLL_MS / 1000L - 3600L, s.now()); List<long[]> todo = new ArrayList<>();
        for (int i = all.size() - 1; i >= i0; i--) {
            long[] q = LightBodyRead.night(s, all.get(i)); if (q == null) continue; List<LightMore.Src> f = LightMore.among(ecg, q[0] - H10Slice.ROLL_MS / 1000L, q[1]); if (f.isEmpty()) continue; long bytes = 0; for (LightMore.Src x : f) bytes += x.bytes();
            long rows = 0; Cursor c = DayLog.db(s.c).rawQuery("SELECT COUNT(*) FROM r18 WHERE ts >= ? AND ts < ?", new String[] { String.valueOf(q[0]), String.valueOf(q[1]) }); try { if (c.moveToNext()) rows = c.getLong(0); } finally { c.close(); }
            int k = near(have, q[0], q[1]); if (k < 0 || !fresh(have.get(k), bytes, rows)) todo.add(new long[] { q[0], q[1], bytes, rows });
        }
        try {
            for (int i = 0; i < todo.size(); i++) {
                long[] q = todo.get(i); String said = line(i + 1, todo.size()); boolean[] bad = new boolean[1]; LightNight.Sum x = one(LightMore.among(ecg, q[0] - H10Slice.ROLL_MS / 1000L, q[1]), q[0], q[1], states(s, q[0], q[1]), stop, s.dir155, said, bad); if (x == null) return show;
                x.bytes = q[2]; x.rows = q[3]; put(show, x); if (bad[0]) continue; put(have, x); while (have.size() > 2 * LOOK) have.remove(0); LightMore.keep(s.c, KEPT, key, text(have));
            }
        } finally { say(s.dir155, ""); }
        return s.nights155 = show;
    }
    static void put(List<LightNight.Sum> l, LightNight.Sum x) { for (int k; (k = near(l, x.bed, x.end)) >= 0; ) l.remove(k); l.add(x); Collections.sort(l, new Comparator<LightNight.Sum>() { @Override public int compare(LightNight.Sum a, LightNight.Sum b) { return Long.compare(a.bed, b.bed); } }); }

    /** The strap's state of every second of the night. */
    private static LightNight.State states(LightBuild.Src s, long bed, long end) {
        byte[] b = new byte[(int) (end - bed)]; Arrays.fill(b, (byte) -1); Cursor c = DayLog.db(s.c).rawQuery("SELECT ts, state FROM r18 WHERE ts >= ? AND ts < ?", new String[] { String.valueOf(bed), String.valueOf(end) }); try { while (c.moveToNext()) if (!c.isNull(1)) b[(int) (c.getLong(0) - bed)] = (byte) c.getInt(1); } finally { c.close(); } return near(b, bed);
    }
    /** The state of the nearest second that has one, half a minute away at most. */
    static LightNight.State near(final byte[] b, final long bed) { return new LightNight.State() { @Override public int at(double t) { int k = (int) Math.round(t - bed); for (int d = 0; d < 30; d++) { if (k - d >= 0 && k - d < b.length && b[k - d] >= 0) return b[k - d]; if (k + d >= 0 && k + d < b.length && b[k + d] >= 0) return b[k + d]; } return -1; } }; }

    /** One night, file by file; null when stopped. bad[0] = a file could not be read. */
    static LightNight.Sum one(List<LightMore.Src> ecg, long bed, long end, LightNight.State st, LightBody.Stop stop, File dir, String said, boolean[] bad) {
        LightNight.Work w = new LightNight.Work(st); int k = 0;
        for (LightMore.Src f : ecg) {
            if (stop != null && stop.stop()) return null; say(dir, said); LightBody.Csv c; try { InputStream in = f.open(); try { c = LightBody.csv(in, 1, bed * 1000L, end * 1000L, stop); } finally { in.close(); } } catch (IOException e) { bad[0] = true; continue; }
            if (c == null || !w.add(c, stop)) return null; k++;
        }
        if (stop != null && stop.stop()) return null; LightNight.Sum s = w.finish(bed, end); s.files = k; return s;
    }
}
