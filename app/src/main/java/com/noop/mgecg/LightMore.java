package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHT6) NEW. Reads the phone for the light pages 'Twelve lights', 'The loop', 'P wave', 'Breath and beat', 'Strap and belt' and 'The sea' (LightBuild's worker thread) and
//   gives the numbers to LightLeads and LightBelt. Read only: the lead packets (LeadStore), the recorder's h10_ecg / h10_acc / h10_rr files (plain or packed in the archive), r18 of the day log.
//   A page that takes long to work out (a night of the belt, the runs on the belt) is kept as text in the cache folder (cacheDir/light_keep/<name>.json, first line = what it was made from) and used again while
//   that is the same; Android may empty that folder at any time. Reading stops when the pages are opened anew.

import android.content.Context;
import android.database.Cursor;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.TimeZone;

final class LightMore {
    private LightMore() {}

    static final int BREATH_RUNS = 6, WALKS = 6, NIGHTS = 2;
    /** One recorder file, plain or packed. */
    interface Src { String name(); long bytes(); InputStream open() throws IOException; }

    // ------------------------------------------------------------------ runs
    static List<LeadPacket> packets(LightBuild.Src s) { if (s.packs155 == null) { List<LeadPacket> l = LeadStore.all(LeadLink.dir(s.c)); try { l = RunCheckLog.history(s.c, l); } catch (Throwable ignored) { } s.packs155 = l == null ? new ArrayList<LeadPacket>() : l; Lead12.kept = LeadPadsPage.plans(s.c); } return s.packs155; }
    static List<LightLeads.Run> runs(LightBuild.Src s) { if (s.runs155 == null) s.runs155 = LightLeads.runs(packets(s), 12); return s.runs155; }
    private static String none() { return CopyB.B || CopyB.H ? LightLeads.OTHER : LightLeads.NO_RUN; }
    private static LightPages.Out out(String json, String why) { return json == null ? LightPages.Out.none(why) : LightPages.Out.json(json); }

    static LightPages.Out twelve(LightBuild.Src s) { return out(LightLeads.twelve(packets(s), runs(s), s.tz), none()); }
    static LightPages.Out loop(LightBuild.Src s) { return out(LightLeads.loop(runs(s), s.tz), none()); }
    static LightPages.Out pwave(LightBuild.Src s) throws Exception {
        List<LightLeads.Run> l = runs(s); int k = LightLeads.pRun(l, System.currentTimeMillis()); if (k >= 0) return LightPages.Out.json(LightLeads.pwave(LightLeads.pBeats(l, k), l.get(k).ms, s.tz, true));
        for (LightBeats.Rec r : LightBeats.newest155(s.c, 3)) {      // the newest clear wrist readings at rest, rhythm Regular
            File bin = ProReportMaker.findBin(s.c.getExternalFilesDir(null), r.ts); if (bin == null || bin.length() > 40L << 20) continue;
            LeadPacket p = LeadBeat.build(LeadBeat.frames(java.nio.file.Files.readAllBytes(bin.toPath())), "", "A", "I", 0L, r.ts * 1000L); if (p == null || p.rSign < 0) continue;
            LightLeads.Beats b = LightLeads.beatsOf(r.place.startsWith("Ankle") ? "Ankle" : "Wrist", p, 0, false); if (b != null && b.name.equals("Wrist")) b.usual = 1; if (b != null) return LightPages.Out.json(LightLeads.pwave(Collections.singletonList(b), r.ts * 1000L, s.tz, false));
        }
        return LightPages.Out.none("This lights up after one clear ECG reading at rest with a regular rhythm, or a lead run with a strap on the wrist and one on the ankle.");
    }

    // ------------------------------------------------------------------ files
    /** The recorder's files with this prefix whose name-second lies in [fromS, toS], plain and packed, oldest first. */
    static List<Src> files(final File dir, final String prefix, final long fromS, final long toS) {
        List<Src> o = new ArrayList<>(); if (dir == null) return o; File[] fs = dir.listFiles();
        if (fs != null) for (final File f : fs) if (in(f.getName(), prefix, fromS, toS)) o.add(new Src() { @Override public String name() { return f.getName(); } @Override public long bytes() { return f.length(); } @Override public InputStream open() throws IOException { return new FileInputStream(f); } });
        String[] d = ArchiveRead.daySpan(fromS, toS, TimeZone.getDefault());
        for (final ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return in(n, prefix, fromS, toS) && !new File(dir, n).exists(); } }, d[0], d[1]))
            o.add(new Src() { @Override public String name() { return e.name; } @Override public long bytes() { return e.bytes; } @Override public InputStream open() throws IOException { return ArchiveRead.open(e); } });
        Collections.sort(o, new Comparator<Src>() { @Override public int compare(Src a, Src b) { return Long.compare(H10Hrv.stamp(a.name()), H10Hrv.stamp(b.name())); } });
        return o;
    }
    private static boolean in(String n, String prefix, long a, long z) { if (!n.startsWith(prefix) || !n.endsWith(".csv")) return false; String d = n.substring(prefix.length(), n.length() - 4); if (d.isEmpty() || d.length() > 12) return false; for (int i = 0; i < d.length(); i++) if (d.charAt(i) < '0' || d.charAt(i) > '9') return false; long t = Long.parseLong(d); return t >= a && t <= z; }
    static List<Src> among(List<Src> l, long a, long z) { List<Src> o = new ArrayList<>(); for (Src f : l) { long t = H10Hrv.stamp(f.name()); if (t >= a && t <= z) o.add(f); } return o; }
    static String key(List<Src> l) { StringBuilder b = new StringBuilder(); for (Src f : l) b.append('|').append(f.name()).append(':').append(f.bytes()); return Integer.toHexString(b.toString().hashCode()) + "-" + l.size(); }

    // ------------------------------------------------------------------ kept pages
    static String kept(Context c, String name, String key) {
        File f = new File(new File(c.getCacheDir(), "light_keep"), name + ".json"); if (!f.isFile() || f.length() > (4 << 20)) return null;
        try (InputStream in = new FileInputStream(f)) { String t = new String(ArchiveRead.readAll(in), StandardCharsets.UTF_8); int i = t.indexOf('\n'); return i > 0 && t.substring(0, i).equals(key) ? t.substring(i + 1) : null; } catch (Throwable e) { return null; }
    }
    static void keep(Context c, String name, String key, String json) { try { File d = new File(c.getCacheDir(), "light_keep"); d.mkdirs(); LightBuild.write(new File(d, name + ".json"), key + "\n" + json); } catch (Throwable ignored) { } }
    private static String base(LightBuild.Src s) { return LightBelt.RULE + "|" + s.tz.getID(); }

    // ------------------------------------------------------------------ breath and beat
    static final class Buf extends ByteArrayOutputStream { Buf(int n) { super(n); } byte[] raw() { return buf; } }
    /** Phone time and H10 time of the first row LeadH10.parse takes; null without one. */
    static long[] zero(byte[] b, int n) {
        int st = 0; while (st < n) { int e = st; while (e < n && b[e] != '\n') e++; String[] c = new String(b, st, e - st, StandardCharsets.US_ASCII).split(","); if (c.length >= 3) try { long ms = Long.parseLong(c[0].trim()), ns = Long.parseLong(c[1].trim()); Double.parseDouble(c[2]); return new long[] { ms, ns }; } catch (NumberFormatException ignored) { } st = e + 1; }
        return null;
    }
    /** One run laid on the belt, or null. */
    static LightBelt.Breath breathOf(File dir, LightLeads.Run q) throws IOException {
        int k = -1; for (int i = 0; i < q.ps.length; i++) if (SixLead.leadOf(q.ps[i].role).endsWith("III")) k = i; if (k < 0 || q.r.anchor < 0) return null;
        LeadPacket an = q.ps[q.r.anchor], p = q.ps[k]; if (an.beatS.length < LeadH10.MIN_PAIRS || p.winN < LightBelt.MIN_BEATS) return null;
        double[] at = new double[an.beatS.length]; double last = 0; for (int i = 0; i < at.length; i++) { at[i] = an.strapStart + an.beatS[i]; last = Math.max(last, an.beatS[i]); }
        long t0 = an.triAt > 0L ? an.triAt : an.startMs, t1 = Math.min(t0 + 600000L, Math.max(t0, an.startMs) + (long) (last * 1000) + 15000L);      // as the result card's H10 match
        List<Src> ecg = files(dir, "h10_ecg_", (H10Slice.lo(t0) - H10Slice.ROLL_MS) / 1000L, H10Slice.hi(t1) / 1000L); if (ecg.isEmpty()) return null;
        Buf bo = new Buf(H10Slice.bytesHint(t0, t1)); H10Slice.Result sr = H10Slice.begin(t0, t1, false); for (Src f : ecg) { InputStream in = f.open(); try { H10Slice.add(sr, f.name(), in, bo); } finally { in.close(); } } H10Slice.end(sr, bo);
        if (sr.rows <= 0L) return null; long[] z = zero(bo.raw(), bo.size()); LeadH10.Result h = LeadH10.of(bo.raw(), bo.size(), at, 200, 576); if (z == null || h == null || !h.fit.ok) return null;
        LightBelt.Acc a = new LightBelt.Acc(); long m = 480000L;
        for (Src f : files(dir, "h10_acc_", (t0 - m - H10Slice.ROLL_MS) / 1000L, (t1 + m) / 1000L)) { BufferedReader r = new BufferedReader(new InputStreamReader(f.open(), StandardCharsets.US_ASCII), 1 << 16); try { LightBelt.acc(r, z[0], z[1], t0 - m, t1 + m, a); } finally { r.close(); } }
        return LightBelt.breath(q.ms, p, q.r.offsetMs[k], q.r.apexShiftMs[k], SixLead.leadOf(p.role).startsWith("-"), h.fit, a);
    }
    static LightPages.Out breath(LightBuild.Src s) {
        List<LightLeads.Run> l = runs(s); if (l.isEmpty()) return LightPages.Out.none(CopyB.B || CopyB.H ? LightLeads.OTHER : LightBelt.NO_BREATH); File dir = s.c.getExternalFilesDir(null);
        long old = l.get(l.size() - 1).ms / 1000L - 3000L; List<Src> acc = files(dir, "h10_acc_", old, l.get(0).ms / 1000L + 1200L);
        StringBuilder kb = new StringBuilder(base(s)); for (LightLeads.Run q : l) kb.append('|').append(q.key).append(':').append(key(among(acc, (q.ms - H10Slice.ROLL_MS) / 1000L, q.ms / 1000L + 600L))); String key = kb.toString(), j = kept(s.c, "breath", key); if (j != null) return out(j.isEmpty() ? null : j, LightBelt.NO_BREATH);
        List<LightBelt.Breath> o = new ArrayList<>(); boolean bad = false; for (LightLeads.Run q : l) { if (s.stop() || o.size() >= BREATH_RUNS) break; if (among(acc, (q.ms - H10Slice.ROLL_MS) / 1000L, q.ms / 1000L + 120L).isEmpty()) continue; try { LightBelt.Breath b = breathOf(dir, q); if (b != null) o.add(b); } catch (Throwable e) { bad = true; } }      // a run that could not be read: shown without it, not kept
        j = LightBelt.breathJson(o, s.tz); if (!s.stop() && !bad) keep(s.c, "breath", key, j == null ? "" : j); return out(j, LightBelt.NO_BREATH);
    }

    // ------------------------------------------------------------------ strap and belt
    static LightPages.Out walk(LightBuild.Src s) {
        HealthModel.Data d = s.data(); if (d.stress3 == null) return LightPages.Out.none(LightBelt.NO_WALK); int k = 0; String me = ExportMark.copyLetter(s.c);
        for (long[] w : LightBelt.walks(d.stress3.all)) {
            if (k >= WALKS || s.stop()) break; int n = (int) Math.min(LightBelt.MAX_BINS, (w[1] - w[0]) / LightBelt.BIN); if (!belt(s.c.getExternalFilesDir(null), w[0], w[1])) continue; k++;
            List<double[]> b = H10Hrv.beatsBetween(s.c, w[0], w[1]); double[] t = new double[b.size()], v = new double[t.length]; for (int i = 0; i < t.length; i++) { t[i] = b.get(i)[0]; v[i] = 60000.0 / Math.max(200, b.get(i)[1]); }
            double[] h = LightBelt.bins(t, v, t.length, w[0], n, 3); int m = 0; double[] st, sv;
            Cursor q = DayLog.db(s.c).rawQuery("SELECT ts, hr FROM r18 WHERE ts >= ? AND ts < ? AND hr > 30 AND hr < 230 ORDER BY ts", new String[] { String.valueOf(w[0]), String.valueOf(w[1]) });
            try { st = new double[q.getCount()]; sv = new double[st.length]; while (m < st.length && q.moveToNext()) { st[m] = q.getLong(0); sv[m++] = q.getInt(1); } } finally { q.close(); }
            double[] g = LightBelt.bins(st, sv, m, w[0], n, 3); if (LightBelt.covers(g, h)) return LightPages.Out.json(LightBelt.walkJson(w[0], g, h, me, s.tz));
        }
        return LightPages.Out.none(LightBelt.NO_WALK);
    }
    /** A beat file that can hold the walk: begun before its end, written after its start. */
    private static boolean belt(File dir, long a, long z) { File[] fs = dir == null ? null : dir.listFiles(); if (fs != null) for (File f : fs) { String n = f.getName(); if (n.startsWith("h10_rr_") && n.endsWith(".csv") && H10Hrv.stamp(n) <= z && f.lastModified() / 1000L >= a) return true; } return false; }

    // ------------------------------------------------------------------ the sea
    static LightPages.Out sea(final LightBuild.Src s) {
        File dir = s.c.getExternalFilesDir(null); List<TodayModel.NightStat> all = Trends.allNights(s.data()); int k = 0; if (all.isEmpty()) return LightPages.Out.none(LightBelt.NO_SEA); int i0 = Math.max(0, all.size() - 60);
        List<Src> acc = files(dir, "h10_acc_", all.get(i0).bed - 7200L, System.currentTimeMillis() / 1000L);
        for (int i = all.size() - 1; i >= i0 && k < NIGHTS && !s.stop(); i--) {
            TodayModel.NightStat n = all.get(i); long bed = n.bed, end = n.end > bed ? n.end : Double.isNaN(n.tstH) ? 0 : bed + (long) (n.tstH * 3600); SleepNight.Night x = s.data().day == null ? null : s.data().day.night; if (x != null && Math.abs(x.bedTs - bed) < 3600L) { bed = x.bedTs; end = x.endTs; }
            if (end - bed < 3600L) continue; end = Math.min(end, bed + NightChest.MAX_NIGHT_S); List<Src> fs = among(acc, bed - H10Slice.ROLL_MS / 1000L, end); if (fs.isEmpty()) continue; k++;
            String key = base(s) + "|" + bed + "|" + end + "|" + key(fs), j = kept(s.c, "sea", key); boolean[] bad = new boolean[1]; if (j == null) j = seaOf(fs, bed, end, s.tz, new NightChest.Stop() { @Override public boolean stop() { return s.stop(); } }, bad);
            if (j != null) { if (!s.stop() && !bad[0]) keep(s.c, "sea", key, j); return LightPages.Out.json(j); }
        }
        return LightPages.Out.none(LightBelt.NO_SEA);
    }
    /** The page's text from the night's files; null when stopped or under SEA_MIN_ROWS rows. */
    static String seaOf(List<Src> fs, long bed, long end, TimeZone tz, NightChest.Stop stop) { return seaOf(fs, bed, end, tz, stop, new boolean[1]); }
    /** bad[0] = a file could not be read: the page is shown from the rest, but not kept. */
    static String seaOf(List<Src> fs, long bed, long end, TimeZone tz, NightChest.Stop stop, boolean[] bad) {
        ChestAcc c = new ChestAcc();
        for (Src f : fs) try { InputStream in = f.open(); try { if (!NightChest.feed(in, c, bed * 1000L, (end + 30L) * 1000L, stop)) return null; } finally { in.close(); } } catch (IOException e) { bad[0] = true; }
        if (c.seconds() < 600) return null; c.finish(); return LightBelt.seaJson(LightBelt.sea(c, bed, end), LightBelt.thirds(c, bed, end), bed, end, tz);
    }
}
