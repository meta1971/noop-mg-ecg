package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTBODY) NEW. Reads the phone for the light pages 'Your stride', 'Where the heat went', 'Work and rest', 'The thump' and 'Which side' (LightBuild's worker thread) and gives
//   the numbers to LightBody. Read only: live_imu files, the h10 files (plain or packed in the archive), r18 of the day log, and, in copy A, the zip that 'Export everything' made last: copies B and C keep their
//   records in their own folders, which copy A cannot open, but their files are in that zip and the zip is copy A's own. Only the wanted entries are read, from the zip's directory (Zip); no request is sent.
//   Pages that take long are kept as text in the cache folder as LightMore does; 'Work and rest' keeps the seconds at each heart rate of every day there (light_keep/work_days.txt) and reads at most WORK_MS an opening, newest days first.
//   The night of the belt is read once for both of its pages. Every loop stops when the pages are opened anew.

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

final class LightBodyRead {
    private LightBodyRead() {}

    static final long WORK_MS = 20000L; static final int STRIDE_DAYS = 3;
    static final String[] WHERE = { "left wrist", "right wrist", "left ankle" };
    static String where(String letter) { int k = "ABC".indexOf(letter); return k < 0 || letter.length() != 1 ? "strap" : WHERE[k]; }
    private static LightPages.Out out(String json, String why) { return json == null || json.isEmpty() ? LightPages.Out.none(why) : LightPages.Out.json(json); }
    private static String base(LightBuild.Src s) { return LightBody.RULE + "|" + LightBelt.RULE + "|" + s.tz.getID(); }
    private static LightBody.Stop stop(final LightBuild.Src s) { return new LightBody.Stop() { @Override public boolean stop() { return s.stop(); } }; }

    // ------------------------------------------------------------------ the zip of 'Export everything'
    /** A zip read by its directory, entry by entry, from an open file. */
    static final class Zip {
        static final class Ent { String name; int method; long packed, bytes, at; }
        final FileChannel ch; final List<Ent> all = new ArrayList<>();
        Zip(FileChannel ch) throws IOException {
            this.ch = ch; long len = ch.size(); int n = (int) Math.min(len, 65557L); if (n < 22) return; byte[] b = part(len - n, n); int e = n - 22; while (e >= 0 && u4(b, e) != 0x06054b50L) e--; if (e < 0) return;
            long size = u4(b, e + 12), at = u4(b, e + 16); if (size > (16 << 20) || at + size > len) return; byte[] d = part(at, (int) size);
            for (int i = 0; i + 46 <= d.length && u4(d, i) == 0x02014b50L; ) { int nl = u2(d, i + 28), skip = nl + u2(d, i + 30) + u2(d, i + 32); if (i + 46 + nl > d.length) break; Ent x = new Ent(); x.name = new String(d, i + 46, nl, StandardCharsets.UTF_8); x.method = u2(d, i + 10); x.packed = u4(d, i + 20); x.bytes = u4(d, i + 24); x.at = u4(d, i + 42); all.add(x); i += 46 + skip; }
        }
        private static int u2(byte[] b, int o) { return (b[o] & 0xFF) | (b[o + 1] & 0xFF) << 8; }
        private static long u4(byte[] b, int o) { return u2(b, o) | (long) u2(b, o + 2) << 16; }
        private byte[] part(long at, int n) throws IOException { ByteBuffer q = ByteBuffer.allocate(n); while (q.hasRemaining()) { int k = ch.read(q, at + q.position()); if (k <= 0) throw new IOException("short zip"); } return q.array(); }
        InputStream open(final Ent e) throws IOException {
            byte[] h = part(e.at, 30); if (u4(h, 0) != 0x04034b50L || e.method != 0 && e.method != 8) throw new IOException("entry " + e.name); final long from = e.at + 30 + u2(h, 26) + u2(h, 28), end = from + e.packed;
            InputStream raw = new InputStream() { long p = from; @Override public int read() throws IOException { byte[] o = new byte[1]; return read(o, 0, 1) < 1 ? -1 : o[0] & 0xFF; } @Override public int read(byte[] b, int o, int n) throws IOException { if (n == 0) return 0; int m = (int) Math.min(n, end - p); if (m <= 0) return -1; int k = ch.read(ByteBuffer.wrap(b, o, m), p); if (k > 0) p += k; return k; } };
            if (e.method == 0) return raw; final Inflater inf = new Inflater(true); return new InflaterInputStream(new java.io.SequenceInputStream(raw, new ByteArrayInputStream(new byte[1])), inf, 1 << 15) { @Override public void close() throws IOException { super.close(); inf.end(); } };
        }
    }
    /** Copy A's last export, open; null without one (never made, removed, moved). Close with shut(). */
    private static final class Last { android.os.ParcelFileDescriptor fd; FileInputStream in; Zip zip; void shut() { try { in.close(); } catch (Throwable ignored) { } try { fd.close(); } catch (Throwable ignored) { } } }
    private static Last last(Context c) {
        if (!"A".equals(ExportMark.copyLetter(c)) || BuildConfig.COPY_H) return null; String u = ExportAll.lastUri(c); if (u == null || u.isEmpty()) return null; Last l = new Last();
        try { l.fd = c.getContentResolver().openFileDescriptor(android.net.Uri.parse(u), "r"); if (l.fd == null) return null; l.in = new FileInputStream(l.fd.getFileDescriptor()); l.zip = new Zip(l.in.getChannel()); return l; } catch (Throwable t) { if (l.in != null || l.fd != null) l.shut(); return null; }
    }
    /** The entries <folder><prefix><unix s>.bin of the zip, oldest first. */
    static List<LightMore.Src> entries(final Zip z, String folder, String prefix) {
        List<LightMore.Src> o = new ArrayList<>(); if (z == null) return o;
        for (final Zip.Ent e : z.all) { if (!e.name.startsWith(folder + prefix) || !e.name.endsWith(".bin") || KeepRules.stamp(e.name.substring(folder.length())) <= 0L) continue; final String n = e.name.substring(folder.length()); o.add(new LightMore.Src() { @Override public String name() { return n; } @Override public long bytes() { return e.bytes; } @Override public InputStream open() throws IOException { return z.open(e); } }); }
        return order(o);
    }
    private static List<LightMore.Src> order(List<LightMore.Src> o) { Collections.sort(o, new Comparator<LightMore.Src>() { @Override public int compare(LightMore.Src a, LightMore.Src b) { return Long.compare(KeepRules.stamp(a.name()), KeepRules.stamp(b.name())); } }); return o; }
    /** Every whole frame of one file (4 MB at most is held at once). */
    static void frames(LightMore.Src f, R18Codec.Visitor v) throws IOException { if (f.bytes() > (16 << 20)) return; InputStream in = f.open(); try { R18Codec.scan(ArchiveRead.readAll(in), v); } finally { in.close(); } }

    // ------------------------------------------------------------------ your stride
    /** This copy's own motion files, plain and packed. */
    private static List<LightMore.Src> own(final File dir) {
        List<LightMore.Src> o = new ArrayList<>(); if (dir == null) return o; File[] fs = dir.listFiles();
        if (fs != null) for (final File f : fs) if (motion(f.getName())) o.add(new LightMore.Src() { @Override public String name() { return f.getName(); } @Override public long bytes() { return f.length(); } @Override public InputStream open() throws IOException { return new FileInputStream(f); } });
        for (final ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return motion(n) && !new File(dir, n).exists(); } }, null, null)) o.add(new LightMore.Src() { @Override public String name() { return e.name; } @Override public long bytes() { return e.bytes; } @Override public InputStream open() throws IOException { return ArchiveRead.open(e); } });
        return order(o);
    }
    private static boolean motion(String n) { return ExportAll.LIVE_IMU.equals(n.length() < 9 ? "" : n.substring(0, 9)) && n.endsWith(".bin") && KeepRules.stamp(n) > 0L; }
    /** The files of the newest days, newest day first. */
    static List<List<LightMore.Src>> days(List<LightMore.Src> l, TimeZone tz, int max) {
        List<List<LightMore.Src>> o = new ArrayList<>(); String was = ""; for (int i = l.size() - 1; i >= 0; i--) { String d = LightLeads.fmt(KeepRules.stamp(l.get(i).name()) * 1000L, tz, "yyyy-MM-dd"); if (!d.equals(was)) { if (o.size() == max) break; o.add(new ArrayList<LightMore.Src>()); was = d; } o.get(o.size() - 1).add(0, l.get(i)); } return o;
    }
    static LightBody.Motion motion(List<LightMore.Src> day, LightBody.Stop stop) {
        final LightBody.Motion m = new LightBody.Motion(); for (LightMore.Src f : day) { if (stop != null && stop.stop()) return null; try { frames(f, new R18Codec.Visitor() { @Override public void frame(byte[] q) { m.add(q); } }); } catch (IOException ignored) { } } return m;
    }
    /** The longest walk of a day, two hours or so held at a time. */
    static LightBody.Walk walk(List<LightMore.Src> day, boolean ankle, LightBody.Stop stop) {
        LightBody.Walk best = null; List<LightMore.Src> part = new ArrayList<>(); long b = 0;
        for (int i = 0; i < day.size(); i++) { part.add(day.get(i)); b += day.get(i).bytes(); if (i + 1 < day.size() && b + day.get(i + 1).bytes() <= LightBody.MAX_FRAMES * 1244L) continue; LightBody.Motion m = motion(part, stop); if (m == null) return null; best = LightBody.longer(best, LightBody.walk(m, ankle)); part.clear(); b = 0; }
        return best;
    }
    /** Steps were counted in half or more of the walk's minutes. */
    static boolean stepped(List<StressV3.Minute> l, double a, double z) { if (l == null) return false; int n = 0, k = 0; for (StressV3.Minute m : l) if (m.t + 60 > a && m.t < z) { n++; if (m.steps >= 30) k++; } return n > 0 && 2 * k >= n; }
    static LightPages.Out stride(LightBuild.Src s) {
        Last x = last(s.c); String me = ExportMark.copyLetter(s.c); Zip z = x == null ? null : x.zip;
        try {
            List<LightMore.Src> own = own(s.c.getExternalFilesDir(null)), foot = "C".equals(me) ? own : entries(z, "C/live/", ExportAll.LIVE_IMU), hand = "C".equals(me) ? new ArrayList<LightMore.Src>() : own, right = "A".equals(me) ? entries(z, "B/live/", ExportAll.LIVE_IMU) : new ArrayList<LightMore.Src>();
            String key = base(s) + "|" + LightMore.key(foot) + "|" + LightMore.key(hand) + "|" + LightMore.key(right), j = LightMore.kept(s.c, "stride", key); if (j != null) return out(j, LightBody.NO_STRIDE);
            String[] who = { "C", me, "B" }; List<List<LightMore.Src>> all = new ArrayList<>(); all.add(foot); all.add(hand); all.add(right); j = null; boolean unsure = false;
            for (int i = 0; i < 3 && j == null; i++) for (List<LightMore.Src> d : days(all.get(i), s.tz, STRIDE_DAYS)) {
                LightBody.Walk w = walk(d, i == 0, stop(s)); if (s.stop()) break; if (w == null) continue;
                if (i > 0 && !stepped(s.data().stress3 == null ? null : s.data().stress3.all, w.from, w.to)) { unsure = true; continue; }      // an arm also swings without a walk: this copy's strap must have counted steps
                j = LightBody.strideJson(w, where(who[i]), s.tz); break;
            }
            if (!s.stop() && (j != null || !unsure)) LightMore.keep(s.c, "stride", key, j == null ? "" : j); return out(j, LightBody.NO_STRIDE);
        } finally { if (x != null) x.shut(); }
    }

    // ------------------------------------------------------------------ where the heat went
    /** The strap's night from the history files of its copy: files named from bed on (a file is named by the second it was fetched). */
    static LightBody.Heat heatOf(List<LightMore.Src> raw, String letter, final long bed, final long end, LightBody.Stop stop) {
        final LightBody.Heat h = new LightBody.Heat(letter, where(letter), bed, end); final java.util.BitSet seen = new java.util.BitSet();
        for (LightMore.Src f : raw) { if (KeepRules.stamp(f.name()) < bed) continue; if (stop != null && stop.stop()) break; try { frames(f, new R18Codec.Visitor() { @Override public void frame(byte[] q) { if (!R18Codec.isR18(q) || !R18Codec.skinOk(q)) return; long t = R18Codec.ts(q); if (t < bed || t >= end || seen.get((int) (t - bed))) return; seen.set((int) (t - bed)); h.add(t, R18Codec.skinC(q)); } }); } catch (IOException ignored) { } }
        return h;
    }
    static LightPages.Out heat(LightBuild.Src s) {
        List<TodayModel.NightStat> all = Trends.allNights(s.data()); String me = ExportMark.copyLetter(s.c); Last x = null;
        for (int i = all.size() - 1, k = 0; i >= 0 && k < 3 && !s.stop(); i--, k++) {
            long[] q = night(s, all.get(i)); if (q == null) continue; LightBody.Heat own = new LightBody.Heat(me, where(me), q[0], q[1]);
            Cursor c = DayLog.db(s.c).rawQuery("SELECT ts, skin FROM r18 WHERE ts >= ? AND ts < ? AND skin > 28", new String[] { String.valueOf(q[0]), String.valueOf(q[1]) }); try { while (c.moveToNext()) own.add(c.getLong(0), c.getDouble(1)); } finally { c.close(); }
            if (!LightBody.enough(own)) continue; List<LightBody.Heat> l = new ArrayList<>(); l.add(own); x = last(s.c);
            if (x != null) try { for (String b : new String[] { "B", "C" }) { LightBody.Heat h = heatOf(entries(x.zip, b + "/raw/", "historical_bin_"), b, q[0], q[1], stop(s)); if (LightBody.enough(h)) l.add(h); } } finally { x.shut(); }
            return out(LightBody.heatJson(l, q[0], q[1], "A".equals(me) && !BuildConfig.COPY_H, s.tz), LightBody.NO_HEAT);
        }
        return LightPages.Out.none(LightBody.NO_HEAT);
    }
    /** {bed, end} of a night as The sea takes it; null under an hour. */
    static long[] night(LightBuild.Src s, TodayModel.NightStat n) {
        long bed = n.bed, end = n.end > bed ? n.end : Double.isNaN(n.tstH) ? 0 : bed + (long) (n.tstH * 3600); SleepNight.Night x = s.data().day == null ? null : s.data().day.night; if (x != null && Math.abs(x.bedTs - bed) < 3600L) { bed = x.bedTs; end = x.endTs; }
        return end - bed < 3600L ? null : new long[] { bed, Math.min(end, bed + NightChest.MAX_NIGHT_S) };
    }

    // ------------------------------------------------------------------ work and rest
    /** One day a line: day, length, 1 = counted three days or more after its end (then it stays), the seconds at HR_LO, HR_LO + 1 ... No rule is in it, so a new QT rule needs no new count. */
    static String line(LightBody.Day d, boolean fixed) { StringBuilder b = new StringBuilder().append(d.day).append(',').append(d.len).append(',').append(fixed ? 1 : 0); for (int h = LightBody.HR_LO; h <= LightBody.HR_HI; h++) b.append(',').append(d.hist[h]); return b.toString(); }
    static Map<Long, LightBody.Day> lines(String t, LightQt.Rule q) {
        Map<Long, LightBody.Day> m = new HashMap<>(); if (t != null) for (String l : t.split("\n")) try { String[] a = l.split(","); if (a.length != 4 + LightBody.HR_HI - LightBody.HR_LO || !a[2].equals("1")) continue; int[] h = new int[256]; for (int i = 3; i < a.length; i++) h[LightBody.HR_LO + i - 3] = Integer.parseInt(a[i]); LightBody.Day d = LightBody.day(Long.parseLong(a[0]), Integer.parseInt(a[1]), h, q); m.put(d.day, d); } catch (NumberFormatException ignored) { }
        return m;
    }
    /** The QT rule of this copy's own readings (LightQt), worked out again when a report is added: the readings the other light pages use, those of the most common lead and QT method. Worker thread. */
    static LightQt.Rule qtRule(LightBuild.Src s) {
        File dir = s.c.getExternalFilesDir(null); int n = 0; long last = 0; File[] fs = dir == null ? null : dir.listFiles(); if (fs != null) for (File f : fs) { long t = BaselineStore.tsOf(f.getName()); if (t > 0) { n++; last = Math.max(last, f.lastModified()); } }
        String key = base(s) + "|" + n + "|" + last, k = LightMore.kept(s.c, "qt_rule", key); LightQt.Rule r = k == null ? null : LightQt.of(k); if (r != null) return r;
        try {
            Map<Long, Boolean> ok = new HashMap<>(); ReadingsData.Snap q = ReadingsData.load(s.c); if (q != null) for (ReadingsIndex.Item it : q.items) if (LightBeats.takes(it)) ok.put(it.ts, true);
            List<Baseline.Reading> l = new ArrayList<>(); for (Baseline.Reading b : BaselineStore.load(s.c, dir)) if (ok.containsKey(b.ts)) l.add(b); r = qtOf(l); LightMore.keep(s.c, "qt_rule", key, r.text());
        } catch (Throwable t) { r = null; }
        return r == null ? LightQt.fit(new double[0], new double[0]) : r;
    }
    /** R-R comes back from QT and QTc (Fridericia: QTc = QT / cube root of R-R). */
    static LightQt.Rule qtOf(List<Baseline.Reading> all) {
        Map<String, List<double[]>> by = new HashMap<>(); List<double[]> m = new ArrayList<>();
        for (Baseline.Reading b : all) { double qt = b.val(Baseline.QT), c = b.val(Baseline.QTC); if (!(qt > 0) || !(c > 0)) continue; String g = b.lead + "|" + b.tag(Baseline.M_QT); List<double[]> l = by.get(g); if (l == null) { l = new ArrayList<>(); by.put(g, l); } l.add(new double[] { Math.pow(qt / c, 3), qt }); if (l.size() > m.size()) m = l; }
        double[] rr = new double[m.size()], qt = new double[rr.length]; for (int i = 0; i < rr.length; i++) { rr[i] = m.get(i)[0]; qt[i] = m.get(i)[1]; } return LightQt.fit(rr, qt);
    }
    static LightPages.Out work(LightBuild.Src s) {
        long t0 = android.os.SystemClock.elapsedRealtime(), now = s.now(); SQLiteDatabase db = DayLog.db(s.c); String key = base(s) + "|seconds"; LightQt.Rule qt = qtRule(s); Map<Long, LightBody.Day> have = lines(LightMore.kept(s.c, "work_days", key), qt); long first = Long.MAX_VALUE;
        Cursor c = db.rawQuery("SELECT MIN(ts) FROM r18 WHERE ts > 1600000000", null); try { if (c.moveToNext() && !c.isNull(0)) first = c.getLong(0); } finally { c.close(); }
        GregorianCalendar g = new GregorianCalendar(s.tz); g.setTimeInMillis(now * 1000L); g.set(Calendar.HOUR_OF_DAY, 0); g.set(Calendar.MINUTE, 0); g.set(Calendar.SECOND, 0); g.set(Calendar.MILLISECOND, 0); List<LightBody.Day> all = new ArrayList<>(); StringBuilder b = new StringBuilder(); boolean more = false;
        for (int i = 0; i < LightBody.WORK_DAYS; i++) {
            long z = g.getTimeInMillis() / 1000L; g.add(Calendar.DAY_OF_MONTH, -1); long a = g.getTimeInMillis() / 1000L; if (z <= first) break; LightBody.Day d = have.get(a);
            if (d == null) {
                if (s.stop()) { for (LightBody.Day x : have.values()) if (x.day < a) b.append(line(x, true)).append('\n'); LightMore.keep(s.c, "work_days", key, b.toString()); return LightPages.Out.none(LightBody.NO_WORK); } if (android.os.SystemClock.elapsedRealtime() - t0 > WORK_MS) { more = true; continue; } int[] h = new int[256];      // days already worked out are still taken
                Cursor q = db.rawQuery("SELECT hr, COUNT(*) FROM r18 WHERE ts >= ? AND ts < ? AND hr >= " + LightBody.HR_LO + " AND hr <= " + LightBody.HR_HI + " GROUP BY hr", new String[] { String.valueOf(a), String.valueOf(z) }); try { while (q.moveToNext()) h[q.getInt(0) & 0xFF] = q.getInt(1); } finally { q.close(); }
                d = LightBody.day(a, (int) (z - a), h, qt);
            }
            all.add(d); b.append(line(d, now - z > (d.whole() ? 3 : 21) * 86400L)).append('\n');
        }
        LightMore.keep(s.c, "work_days", key, b.toString()); return out(LightBody.workJson(all, qt, more, s.tz), more ? "The days are still being added up. Open this page again in a moment." : LightBody.NO_WORK);
    }

    // ------------------------------------------------------------------ the belt's night
    /** One night on the beat. acc and ecg = the recorder's files, oldest first; kept = the belt's fit of an earlier night. Null when stopped or without data. */
    static LightBody.Fold fold(List<LightMore.Src> acc, List<LightMore.Src> ecg, long bed, long end, NightChest.Night kept, final LightBody.Stop stop) {
        List<NightChest.Src> l = new ArrayList<>(); for (final LightMore.Src f : acc) l.add(new NightChest.Src() { @Override public String name() { return f.name(); } @Override public long bytes() { return f.bytes(); } @Override public long mtimeS() { return 0L; } @Override public InputStream open() throws IOException { return f.open(); } });
        NightChest.Night q = NightChest.work(l, bed, end, kept == null ? null : kept.up, kept == null ? 0L : kept.bed, new NightChest.Stop() { @Override public boolean stop() { return stop != null && stop.stop(); } }); if (q == null || !q.shown()) return null;
        LightBody.Fold o = new LightBody.Fold(q); long a = (bed - 60L) * 1000L, z = (end + 60L) * 1000L; List<List<LightBody.Beats>> held = new ArrayList<>(); List<long[]> span = new ArrayList<>(); int e = 0;
        for (LightMore.Src f : acc) {
            LightBody.Csv m = csv(f, 3, a, z, stop); if (stop != null && stop.stop()) return null; if (m == null || m.n < 500) continue; long m0 = m.ph[0], m1 = m.ph[m.n - 1];
            while (!held.isEmpty() && span.get(0)[1] < m0) { held.remove(0); span.remove(0); }
            for (; e < ecg.size() && KeepRules.stamp(ecg.get(e).name()) * 1000L <= m1; e++) {      // the ECG files that begin before this movement file ends; half an hour of samples is held at a time
                if (KeepRules.stamp(ecg.get(e).name()) * 1000L < m0 - 2 * H10Slice.ROLL_MS) continue; LightBody.Csv k = csv(ecg.get(e), 1, a, z, stop); if (stop != null && stop.stop()) return null; if (k == null || k.n < 4000) continue; held.add(LightBody.Fold.ecg(k)); span.add(new long[] { k.ph[0], k.ph[k.n - 1] });
            }
            List<LightBody.Beats> b = new ArrayList<>(); for (List<LightBody.Beats> h : held) b.addAll(h); o.add(m, b);
        }
        return o;
    }
    private static LightBody.Csv csv(LightMore.Src f, int w, long a, long z, LightBody.Stop stop) { try { InputStream in = f.open(); try { return LightBody.csv(in, w, a, z, stop); } finally { in.close(); } } catch (IOException e) { return null; } }

    static LightPages.Out thump(LightBuild.Src s) { return belt(s, "thump", LightBody.NO_THUMP); }
    static LightPages.Out side(LightBuild.Src s) { return belt(s, "side", LightBody.NO_SIDE); }
    /** The page from the newest night with the belt that can fill it (LightMore.NIGHTS tried); a night fills both pages and both are kept. */
    private static LightPages.Out belt(LightBuild.Src s, String page, String why) {
        File dir = s.c.getExternalFilesDir(null); List<TodayModel.NightStat> all = Trends.allNights(s.data()); if (all.isEmpty()) return LightPages.Out.none(why); int i0 = Math.max(0, all.size() - 60), k = 0; long from = all.get(i0).bed - NightChest.BEFORE_S - 7200L, now = s.now();
        List<LightMore.Src> acc = LightMore.files(dir, "h10_acc_", from, now), ecg = acc.isEmpty() ? acc : LightMore.files(dir, "h10_ecg_", from, now);
        for (int i = all.size() - 1; i >= i0 && k < LightMore.NIGHTS && !s.stop(); i--) {
            long[] q = night(s, all.get(i)); if (q == null || LightMore.among(acc, q[0] - H10Slice.ROLL_MS / 1000L, q[1]).isEmpty()) continue; List<LightMore.Src> a = LightMore.among(acc, q[0] - NightChest.BEFORE_S, q[1]), e = LightMore.among(ecg, q[0] - H10Slice.ROLL_MS / 1000L, q[1]); if (e.isEmpty()) continue;
            NightChest.Night kept = NightChest.keptFor(NightChestCard.cached(s.c), q[0]); String key = base(s) + "|" + q[0] + "|" + q[1] + "|" + LightMore.key(a) + "|" + LightMore.key(e) + "|" + (kept == null ? 0 : kept.bed), j = LightMore.kept(s.c, page + k, key);
            if (j == null) {
                LightBody.Fold f = fold(a, e, q[0], q[1], kept, stop(s)); if (s.stop()) break; String t = f == null ? null : LightBody.thumpJson(f, s.tz), d = f == null ? null : LightBody.sideJson(f, s.tz); LightMore.keep(s.c, "thump" + k, key, t == null ? "" : t); LightMore.keep(s.c, "side" + k, key, d == null ? "" : d); j = page.equals("thump") ? t : d;
            }
            k++; if (j != null && !j.isEmpty()) return LightPages.Out.json(j);
        }
        return LightPages.Out.none(why);
    }
}
