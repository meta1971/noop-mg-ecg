package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** 0.155.0 (LIGHTBODY): Your stride, Where the heat went, Work and rest, The thump, Which side. The numbers here are made for the rules only (known answers); the pages were checked on real files off the repository.
 *  bench(): the same on a real belt night when -Dbench=<folder of h10 files> -Dbed -Dend are given; without them it is skipped. */
public final class Build155NTest {
    static final TimeZone UK = TimeZone.getTimeZone("Europe/London"); static final String SRC = "app/src/main/java/com/noop/mgecg/", AS = "app/src/main/assets/light/"; static final String[] IDS = { "stride", "heat", "work", "thump", "side" };
    static final long T0 = 1790000000L;

    public static void main(String[] z) throws Exception { T.suite("Build155NTest"); TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(UK); try { stride(); heat(); work(); times(); fold(); zip(); table(); bench(); } finally { TimeZone.setDefault(old); } System.exit(T.done()); }

    // ---- your stride
    static void p16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }
    static byte[] r21(long ts, double[][] dps) { byte[] f = new byte[1244]; f[0] = (byte) 0xAA; f[1] = 1; p16(f, 2, 1236); f[8] = 43; f[9] = 21; for (int k = 0; k < 4; k++) f[15 + k] = (byte) (ts >> 8 * k); for (int c = 0; c < 3; c++) for (int k = 0; k < 100; k++) p16(f, 640 + 200 * c + 2 * k, (int) Math.round(dps[c][k] * 16.384)); java.util.zip.CRC32 q = new java.util.zip.CRC32(); q.update(f, 8, 1232); long v = q.getValue(); for (int k = 0; k < 4; k++) f[1240 + k] = (byte) (v >> 8 * k); return f; }
    /** secs seconds: standing still, but walking (one swing every per seconds) from a to z; arm = a swing both ways. */
    static LightBody.Motion motion(int secs, double a, double z, double per, boolean arm, int hole) {
        LightBody.Motion m = new LightBody.Motion(); java.util.Random r = new java.util.Random(5); for (int s = 0; s < secs; s++) { double[][] v = new double[3][100]; for (int k = 0; k < 100; k++) { double t = s + k / 100.0, u = t < a || t >= z ? -1 : (t - a) % per / per; double w = u < 0 ? 0 : arm ? 150 * Math.sin(6.2832 * u) : 380 * Math.exp(-Math.pow((u - 0.3) / 0.09, 2)) - 90 * Math.exp(-Math.pow((u - 0.7) / 0.15, 2)); v[0][k] = r.nextGaussian() * 2; v[1][k] = -w + r.nextGaussian() * 3; v[2][k] = 0.2 * w; } if (s != hole) m.add(r21(T0 + s + 1, v)); } return m;
    }
    static void stride() {
        LightBody.Walk w = LightBody.walk(motion(200, 30, 170, 1.1, false, -1), true); T.ok("the walk is found", w != null); T.near("steps a minute: two a stride", 120 / 1.1, w.cadence, 1); T.ok("all its strides (" + w.strides + ")", w.strides >= 125 && w.strides <= 128); T.near("it begins where he began", T0 + 30, w.from, 1.5); T.ok("alike (" + w.likeness + ")", w.likeness > 0.98 && w.strideS > 1.08 && w.strideS < 1.12);
        T.ok("the swing points up whatever the strap's axis", w.top > 300); String j = LightBody.strideJson(w, "left ankle", UK); T.ok("the page", j.contains("almost all alike") && j.contains("\"cad\":109") && j.contains("The first 60 are drawn") && !j.contains("arm"));
        LightBody.Walk h = LightBody.walk(motion(200, 30, 170, 1.1, true, -1), false); T.ok("an arm: one swing a stride, not two", h != null && Math.abs(h.cadence - 109) < 2); T.ok("and it says so", LightBody.strideJson(h, "left wrist", UK).contains("arm swings"));
        LightBody.Walk q = LightBody.walk(motion(200, 30, 170, 1.1, false, 90), true); T.ok("a hole of a second in the record splits the walk or is stepped over, never invented", q != null && q.strides <= 127); T.ok("standing still: none", LightBody.walk(motion(120, 0, 0, 1, false, -1), true) == null); T.ok("a short one: none", LightBody.walk(motion(120, 30, 50, 1.1, false, -1), true) == null); T.ok("slow turning is no walk", LightBody.walk(motion(300, 10, 290, 4, false, -1), true) == null);
        T.ok("no walk, no page", LightBody.strideJson(null, "x", UK) == null); T.eq("heads", "40 strides, almost all alike|40 strides, much alike|40 arm swings, each a little different", LightBody.strideHead(40, 0.98, true) + "|" + LightBody.strideHead(40, 0.92, true) + "|" + LightBody.strideHead(40, 0.85, false));
        List<StressV3.Minute> l = new ArrayList<>(); T.ok("a wrist needs counted steps", !LightBodyRead.stepped(l, T0, T0 + 120) && !LightBodyRead.stepped(null, T0, T0 + 120));
    }

    // ---- where the heat went
    static LightBody.Heat strap(String l, double a, double b, long secs) { LightBody.Heat h = new LightBody.Heat(l, LightBodyRead.where(l), T0, T0 + 28800); for (long t = 0; t < secs; t++) h.add(T0 + t, t < 5400 ? a : b); return h; }
    static List<LightBody.Heat> l(LightBody.Heat... h) { return new ArrayList<>(Arrays.asList(h)); }
    static void heat() {
        LightBody.Heat a = strap("A", 32, 35, 28800), b = strap("B", 33, 35, 28800), c = strap("C", 34, 34.2, 28800), d = strap("B", 35, 33, 28800); T.near("change", 3, a.change(), 1e-9); T.eq("bins", 96, a.bins());
        T.eq("heads", "Early in the night your left wrist warmed up|Early in the night your wrists warmed up|Early in the night the straps did not warm alike|Early in the night your right wrist cooled down|Early in the night your left ankle stayed about as warm", LightBody.heatHead(l(a)) + "|" + LightBody.heatHead(l(a, b)) + "|" + LightBody.heatHead(l(a, c)) + "|" + LightBody.heatHead(l(d)) + "|" + LightBody.heatHead(l(c)));
        T.eq("three alike", "Early in the night your wrists and left ankle warmed up", LightBody.heatHead(l(a, b, strap("C", 33, 35, 28800)))); T.eq("under two hours: no claim", "Your skin temperature through the night", LightBody.heatHead(l(strap("A", 32, 32, 4000))));
        String j = LightBody.heatJson(l(a), T0, T0 + 28800, true, UK); T.ok("one strap: says which are not here", j.contains("Straps B and C are not here") && !j.contains("\"n\":\"B\"")); j = LightBody.heatJson(l(a, b), T0, T0 + 28800, true, UK); T.ok("two", j.contains("Strap C is not here") && j.contains("\"n\":\"B\"")); T.ok("in another copy: only its own", !LightBody.heatJson(l(b), T0, T0 + 28800, false, UK).contains("not here"));
        LightBody.Heat o = strap("A", 22, 24, 28800); T.ok("a strap off the skin is no temperature", o.bins() == 0 && !LightBody.enough(o)); T.ok("outside the night: nothing", LightBody.heatHead(l(o)).startsWith("Your skin")); o.add(T0 - 1, 33); o.add(T0 + 28800, 33); T.eq("edges", 0, o.c[0] + o.c[95]);
    }

    // ---- work and rest
    static void work() {
        int[] h = new int[256]; LightQt.Rule rule = new LightQt.Rule(400, 0.35, true, 60), gen = new LightQt.Rule(400, 1 / 3.0, false, 10); h[60] = 86400; LightBody.Day d = LightBody.day(T0, 86400, h, rule); T.near("60 a minute: QT is " + 0.4 + " of each second", 24 * 0.4, d.busy, 1e-9); T.near("beats", 86400, d.beats, 1e-6); T.ok("whole", d.whole());
        h[60] = 82079; T.ok("94.9 % is not", !LightBody.day(T0, 86400, h, rule).whole()); h[60] = 78660; T.ok("the short day of the clock change is", LightBody.day(T0, 82800, h, rule).whole()); h[37] = 9000; h[191] = 9000; T.eq("rates out of range do not count", 78660, LightBody.day(T0, 82800, h, rule).n); T.ok("share grows with the rate, at most 1", LightBody.share(100, rule) > LightBody.share(60, rule) && LightBody.share(190, rule) <= 1);
        T.eq("heads", "Your heart rests more than it works|Your heart rests about as long as it works|Your heart works more than it rests", LightBody.workHead(10) + "|" + LightBody.workHead(12) + "|" + LightBody.workHead(13));
        List<LightBody.Day> l = new ArrayList<>(); for (int i = 0; i < 4; i++) { int[] q = new int[256]; q[60 + i] = i == 3 ? 40000 : 86400; l.add(LightBody.day(T0 + 86400L * (4 - i), 86400, q, rule)); } T.ok("three whole days of four", LightBody.workJson(l, rule, false, UK).contains("3 of the last 4 days count")); T.ok("two: no page", LightBody.workJson(l.subList(1, 4), rule, false, UK) == null); T.ok("oldest first", LightBody.workJson(l, rule, true, UK).contains("Older days join")); T.ok("empty", LightBody.workJson(new ArrayList<LightBody.Day>(), rule, false, UK) == null);
        String t = LightBodyRead.line(l.get(0), true) + "\n" + LightBodyRead.line(l.get(1), false) + "\nx,y\n"; T.eq("kept: only days that no longer change", 1, LightBodyRead.lines(t, rule).size()); T.near("as it was", l.get(0).busy, LightBodyRead.lines(t, rule).get(l.get(0).day).busy, 1e-12); T.ok("a new rule needs no new count", LightBodyRead.lines(t, gen).get(l.get(0).day).beats == l.get(0).beats); T.ok("the page says whose rule it is", LightBody.workJson(l, gen, false, UK).contains("comes from a general rule, not yet from your own readings") && !LightBody.workJson(l, rule, false, UK).contains("general rule")); T.eq("nothing kept", 0, LightBodyRead.lines(null, rule).size());
    }

    // ---- the belt's files
    static LightBody.Csv csv(String s, int w) throws Exception { return LightBody.csv(new ByteArrayInputStream(s.getBytes("US-ASCII")), w, 0, Long.MAX_VALUE, null); }
    static void times() throws Exception {
        LightBody.Csv c = csv("phone_ms,sample_time_ns,x_mg,y_mg,z_mg\n1000,40000000,1,-2,3\n1000,80000000,4,5,6\nx,1\n2000,120000000,7,8\n2000,160000000,7,8,9\n3000,16", 3); T.eq("whole rows only", 3, c.n); T.eq("minus", -2, c.v[1][0]);
        // frames of 36 samples at 25.6 a second; the old files stepped 40 ms back from each frame's stamp, the new ones the true step: both give the true times
        for (int old = 0; old < 2; old++) { StringBuilder b = new StringBuilder("h\n"); double st = 1000 / 25.6; for (int f = 1; f <= 20; f++) for (int i = 0; i < 36; i++) b.append(1000000 + 1400 * f).append(',').append(Math.round((f * 36 * st - (35 - i) * (old == 1 ? 40 : st)) * 1e6)).append(",0,0,0\n"); LightBody.Csv q = csv(b.toString(), 3); List<Integer> br = new ArrayList<>(); double[] t = LightBody.times(q, 40, br); double e = 0; for (int i = 36; i < t.length; i++) e = Math.max(e, Math.abs(t[i] - (i + 1) * st / 1000)); T.ok((old == 1 ? "old" : "new") + " file: true times (off by " + e + " s)", e < 1e-6); T.eq("one stretch", 2, br.size()); }
        LightBody.Csv g = csv("1,40000000,0,0,0\n1,80000000,0,0,0\n9,9000000000,0,0,0\n9,9040000000,0,0,0\n", 3); List<Integer> br = new ArrayList<>(); LightBody.times(g, 40, br); T.eq("a hole starts a new stretch", "[0, 2, 4]", br.toString()); T.ok("stopped", LightBody.csv(new ByteArrayInputStream(new byte[] { 49 }), 3, 0, 9, new LightBody.Stop() { @Override public boolean stop() { return true; } }) == null);
    }

    // ---- the fold: a belt that knows the answer: thumps 80 and 460 ms after the spike, the spike smaller on the left side
    static double g(double t, double c, double w, double a) { double u = (t - c) / w; return a * Math.exp(-u * u / 2); }
    static LightBody.Fold made(double secs, final double size, int frame) {
        double[] r = new double[(int) (secs / 0.9) + 4]; double t = 0.7; int n = 0; while (t < secs) { r[n++] = t; t += 1.0 + 0.04 * Math.sin(n * 0.37); } java.util.Random q = new java.util.Random(3);
        LightBody.Csv e = new LightBody.Csv(1), a = new LightBody.Csv(3); int ne = (int) (secs * 130), na = (int) (secs * 25.58); e.ph = new long[ne]; e.sn = new long[ne]; e.v = new int[1][ne]; e.n = ne; a.ph = new long[na]; a.sn = new long[na]; a.v = new int[3][na]; a.n = na; e.off = a.off = T0;
        for (int i = 0, k = 0; i < ne; i++) { double s = i / 130.0; while (k + 1 < n && r[k + 1] - s < 0.5) k++; double d = s - r[k], v = g(d, 0, 0.012, s > secs / 2 ? 1000 * size : 1000) + g(d, 0.28, 0.04, 200); e.v[0][i] = (int) Math.round(v + 40 + q.nextGaussian() * 8); e.sn[i] = Math.round(s * 1e9); e.ph[i] = T0 * 1000 + (long) ((i / 73 * 73 + 72) / 0.13); }
        for (int i = 0, k = 0; i < na; i++) { double s = i / 25.58; while (k + 1 < n && r[k + 1] - s < 0.3) k++; double d = s - r[k]; a.v[2][i] = (int) Math.round(1000 + g(d, 0.08, 0.018, 9) - g(d, 0.04, 0.016, 7) + q.nextGaussian()); a.v[0][i] = (int) Math.round(g(d, 0.46, 0.022, 5) - g(d, 0.385, 0.02, 4) + q.nextGaussian()); a.v[1][i] = 0; a.sn[i] = Math.round(s * 1e9); a.ph[i] = T0 * 1000 + (long) ((i / 36 * 36 + 35) / 0.02558); }
        NightChest.Night w = new NightChest.Night(); w.bed = w.start = T0; w.end = T0 + (long) secs; int m = (int) (secs / 60); w.pos = new int[m]; w.belt = new boolean[m]; w.rate = new double[m]; for (int i = 0; i < m; i++) { w.belt[i] = true; w.pos[i] = i < m / 2 ? ChestAcc.BACK : ChestAcc.LEFT; } w.frame = frame;
        LightBody.Fold f = new LightBody.Fold(w); f.add(a, LightBody.Fold.ecg(e)); return f;
    }
    static void fold() {
        LightBody.Fold f = made(1200, 0.5, NightChest.FRAME_OWN); LightBody.Pos b = f.pos[ChestAcc.BACK]; T.ok("most beats count (" + f.beats + ")", f.beats > 1050 && b.n > 520 && f.n(ChestAcc.LEFT) > 500); double[] one = LightBody.top(b.move(2, 2), 0.04, 0.16, b.noise(2)), two = LightBody.top(b.move(0, 2), 0.33, 0.56, b.noise(0));
        T.near("first thump, from 25 samples a second", 80, one[0], 5); T.near("second", 460, two[0], 6); double top = 0; for (double v : b.ecg()) top = Math.max(top, v); T.near("the spike's height", 1000, top, 60); T.ok("a flat line has no thump", LightBody.top(new double[LightBody.GN], 0.04, 0.16, 0) == null);
        String j = LightBody.thumpJson(f, UK), s = LightBody.sideJson(f, UK); T.ok("the thump page: on the back, no valve names", j.contains("on your back") && j.contains("Two small thumps") && j.contains("small fixed sensor delay") && !j.toLowerCase().contains("valve")); T.ok("two sides, minutes said", s.contains("Your beat looks different when you turn") && s.contains("10 min on your back and 10 min on your left side") && s.contains("not to which side"));
        T.ok("the same size: no difference said", LightBody.sideJson(made(1200, 0.97, NightChest.FRAME_OWN), UK).contains("much the same")); LightBody.Fold k = made(480, 0.5, NightChest.FRAME_OWN); T.ok("4 minutes a side: none", LightBody.sideJson(k, UK) == null); T.ok("the way up not known: no side page", LightBody.sideJson(made(1200, 0.5, NightChest.FRAME_NONE), UK) == null); T.ok("under 60 beats: no thump", LightBody.thumpJson(made(100, 1, 1), UK) == null);
        LightBody.Pos p = new LightBody.Pos(); for (int i = 0; i < 5000; i++) p.beat(new double[0], new double[3][0], 0, 0, 0, 1, new float[LightBody.WN]); T.ok("at most " + LightBody.KEEP + " beats are held (" + p.kept + ")", p.n == 5000 && p.kept <= LightBody.KEEP && p.kept >= LightBody.KEEP / 2);
    }

    // ---- the zip of the last export
    static void zip() throws Exception {
        File f = File.createTempFile("n155", ".zip"); final LightBody.Motion walk = motion(60, 0, 60, 1.1, false, -1); ByteArrayOutputStream raw = new ByteArrayOutputStream(); for (int s = 0; s < 50; s++) raw.write(r21(T0 + s, new double[3][100]));
        OutputStream o = Files.newOutputStream(f.toPath()); ZipOutputStream z = new ZipOutputStream(o); z.setLevel(1); for (String n : new String[] { "A/live/live_imu_1790000000.bin", "C/live/live_imu_1790090000.bin", "C/live/live_imu_1790000000.bin", "C/live/realtime_ecg_bin_1790000000.bin", "C/raw/historical_bin_1790000000.bin" }) { z.putNextEntry(new ZipEntry(n)); z.write(raw.toByteArray()); z.closeEntry(); } z.close();
        FileInputStream in = new FileInputStream(f); LightBodyRead.Zip q = new LightBodyRead.Zip(in.getChannel()); T.eq("its directory", 5, q.all.size()); List<LightMore.Src> l = LightBodyRead.entries(q, "C/live/", ExportAll.LIVE_IMU); T.eq("only the ankle's motion files, oldest first", "live_imu_1790000000.bin live_imu_1790090000.bin", l.get(0).name() + " " + l.get(l.size() - 1).name()); T.eq("bytes as they were", raw.size(), ArchiveRead.readAll(l.get(0).open()).length); T.eq("its frames", 50, LightBodyRead.motion(l.subList(0, 1), null).n); T.eq("days, newest first", "live_imu_1790090000.bin", LightBodyRead.days(l, UK, 3).get(0).get(0).name()); in.close();
        Files.write(f.toPath(), new byte[] { 1, 2, 3 }); in = new FileInputStream(f); T.eq("not a zip: nothing", 0, new LightBodyRead.Zip(in.getChannel()).all.size()); in.close(); f.delete(); T.eq("no zip: nothing", 0, LightBodyRead.entries(null, "C/live/", "x").size()); T.eq("a day is read three hours long at most", LightBody.MAX_FRAMES, 10800); T.ok("in time order", walk.n == 60);
    }

    // ---- the pages and the wiring
    static void table() throws Exception {
        String x = T.text(AS + "x.js"), gl = T.text(AS + "glow.js"), kit = T.text(AS + "kit.js"), pages = T.text(SRC + "LightPages.java");
        for (String id : IDS) { String p = T.text(AS + id + ".html"), h = LightPages.html(p, x, gl, kit, "AAAA", "{\"ok\":false}", 1.6f); T.eq("a row for " + id, id, LightPages.ALL[LightPages.indexOf(id)].id); T.ok(id + ": whole and alone", !h.contains(" src=") && h.indexOf("const Kit=") < h.indexOf("Kit.page({say:'") && !h.matches("(?s).*(https?:|file:|@import|XMLHttpRequest|fetch\\(|<iframe|<img|localStorage).*"));
            T.ok(id + ": short, no date or number of his, no newer script words", p.length() < 3000 && !p.substring(p.indexOf("<html")).matches("(?s).*(December|November|October|\\?\\.[a-zA-Z(]|\\?\\?|\\.at\\(|replaceAll).*")); T.ok(id + ": its builder", pages.contains("return LightBodyRead." + id + "(s);")); }
        for (String s : new String[] { LightBody.NO_STRIDE, LightBody.NO_HEAT, LightBody.NO_WORK, LightBody.NO_THUMP, LightBody.NO_SIDE }) T.ok("says what makes it appear: " + s, s.length() < 170 && !s.contains("\u2014"));
        String a = T.text(SRC + "LightBody.java"), r = T.text(SRC + "LightBodyRead.java"); T.ok("reads only", !(a + r).matches("(?s).*(SendGate|execSQL|INSERT|\\.edit\\(\\)|\\.delete\\(|renameTo|FileOutputStream|android.webkit|BluetoothGatt|sendBroadcast|startService).*")); T.ok("the maths knows no Android", !a.contains("import android")); T.ok("every day log read is bounded", r.split("rawQuery\\(").length == 4 && r.split("WHERE ts >").length == 4);
        T.eq("night words", "Night of 21 to 22 September", LightBody.nightOf(T0 + 24000, T0 + 60000, UK));
    }

    static void bench() {
        String dir = System.getProperty("bench"); if (dir == null || !new File(dir).isDirectory()) { System.out.println("  (no bench: real files skipped)"); return; } long bed = Long.getLong("bed"), end = Long.getLong("end");
        LightBody.Fold f = LightBodyRead.fold(LightMore.files(new File(dir), "h10_acc_", bed - NightChest.BEFORE_S, end), LightMore.files(new File(dir), "h10_ecg_", bed - 1920, end), bed, end, null, null); T.ok("a real night folds", f != null && f.beats > 1000); T.ok("and fills a page", LightBody.thumpJson(f, UK) != null);
    }
}
