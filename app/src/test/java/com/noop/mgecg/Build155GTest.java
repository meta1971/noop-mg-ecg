package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

/** 0.155.0 (LIGHTNIGHT): QT follows the rate, After an early beat, First and last sleep. The night here is made for the rules only (its answers are known: how fast T follows, how late it is after an early beat, how even it
 *  is); the pages were checked on real nights off the repository. */
public final class Build155GTest {
    static final TimeZone UK = TimeZone.getTimeZone("Europe/London"); static final String SRC = "app/src/main/java/com/noop/mgecg/", AS = "app/src/main/assets/light/"; static final String[] IDS = { "follow", "after", "asleep" }; static final long T0 = 1790000000L, NIGHT = 86400L;

    // LIGHTNEXT, LIGHTONE and the third review
    static void third() throws Exception {
        LightNight.Sum k1 = new LightNight.Sum(); k1.bed = 100000; k1.end = 130000; java.util.List<LightNight.Sum> kl = new java.util.ArrayList<LightNight.Sum>(); LightNightRead.put(kl, k1); LightNight.Sum k2 = new LightNight.Sum(); k2.bed = 105000; k2.end = 131000; LightNightRead.put(kl, k2); T.ok("a night whose bed time moved is kept once", kl.size() == 1 && kl.get(0) == k2); T.eq("the next night is another one", -1, LightNightRead.near(kl, 190000, 220000));
        java.util.TimeZone uk3 = java.util.TimeZone.getTimeZone("Europe/London"); T.eq("clocks go back in the night", "[9,-60]", LightBody.dst(1792890000L - 9 * LightBody.HEAT_STEP, 40, uk3)); T.eq("an ordinary night", null, LightBody.dst(1736600000L, 40, uk3));
        java.io.File nd = java.nio.file.Files.createTempDirectory("n3").toFile(); boolean[] dn = new boolean[LightPages.ALL.length]; T.eq("nothing asked: the first", 0, LightBuild.next(nd, dn)); LightNightRead.want(nd, LightPages.ALL[7].id); T.eq("the page he looks at goes next", 7, LightBuild.next(nd, dn)); dn[7] = true; T.eq("then the others", 0, LightBuild.next(nd, dn));
    }
    public static void main(String[] z) throws Exception { T.suite("Build155GTest"); TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(UK); try { night(); pooled(); words(); kept(); table(); third(); } finally { TimeZone.setDefault(old); } System.exit(T.done()); }

    // ---- a night that knows its answers: the T wave follows a memory of the gaps (KEEP of it stays each beat), 9 ms late and 12 % low once after an early beat, its rise 1.9 and later 1.5 times its fall
    static final double MEM = 0.03, LATE = 9, LOW = 0.12; static final int FILE = 1800; static LightNight.Sum made;
    static double half(double t, double c, double w, double a) { double u = (t - c) / w; return a * Math.exp(-u * u / 2); }
    static LightNight.Work make(int secs, boolean asleep, final long sleepAt) {
        java.util.Random r = new java.util.Random(11); int m = 0; double[] at = new double[2 * secs], mem = new double[at.length]; int[] ev = new int[at.length]; double t = 0.8, slow = 0, v = 0; boolean first = true;
        while (t < secs - 1) { if (m % 90 == 0) slow = 0.16 * (r.nextDouble() - 0.5); double gap = Math.exp(slow + 0.01 * Math.sin(m * 1.3) + 0.006 * r.nextGaussian()); if (m % 300 == 250) { gap *= 0.62; ev[m] = 1; } else if (m > 0 && ev[m - 1] == 1) { gap *= 1.35; ev[m] = 2; } t += gap; at[m] = t; v += MEM * (Math.log(ev[m] > 0 ? Math.exp(slow) : gap) - v); mem[m] = 130 * v; m++; }
        LightNight.Work w = new LightNight.Work(new LightNight.State() { @Override public int at(double x) { return x >= sleepAt ? 2 : 0; } }); int k = 0;
        for (int f = 0; f * FILE < secs; f++) {
            int s0 = f * FILE, n = (Math.min(secs, s0 + FILE) - s0) * 130; LightBody.Csv c = new LightBody.Csv(1); c.ph = new long[n]; c.sn = new long[n]; c.v = new int[1][n]; c.n = n; c.off = T0 + 1.6; k = 0; while (k < m && at[k] < s0 - 1) k++;
            for (int i = 0; i < n; i++) { double s = s0 + i / 130.0; while (k + 1 < m && at[k + 1] - s < 0.35) k++; double y = 0; for (int q = Math.max(0, k - 1); q <= k; q++) { double d = s - at[q], e = s / secs, left = 0.0385 * (1.9 - 0.4 * e), top = 0.29 + (mem[q] + (ev[q] == 2 ? LATE : 0)) / 1000; y += half(d, 0, 0.011, 1000) + half(d, -0.15, 0.02, 60) + half(d, top, d < top ? left : 0.0385, ev[q] == 2 ? 300 * (1 - LOW) : 300); }
                c.v[0][i] = (int) Math.round(y); c.sn[i] = Math.round(s * 1e9); c.ph[i] = T0 * 1000 + (long) ((i / 73 * 73 + 72) / 0.13) + s0 * 1000L; }
            // the belt's own high pass, so that undoing it is part of the test
            double a = 1 / (1 + 2 * Math.PI * LightNight.FC / 130), x0 = c.v[0][0], y0 = 0; for (int i = 0; i < n; i++) { double x = c.v[0][i]; y0 = a * (y0 + x - x0); x0 = x; c.v[0][i] = (int) Math.round(y0 + r.nextGaussian() * 6); } if (!w.add(c, null)) throw new IllegalStateException();
        }
        return w;
    }
    static void night() {
        LightNight.Work w = make(6 * FILE + 900, true, T0 + 900); LightNight.Sum s = made = w.finish(T0, T0 + 6 * FILE + 900); s.bytes = 1000; s.rows = 11000; T.ok("nearly every beat is found (" + s.beats + ")", Math.abs(s.beats - 11600) < 500); T.ok("the first quarter of an hour, awake, does not count (" + s.asleepH + ")", s.asleepH < 3.05 && s.asleepH > 2.7); T.ok("most count (" + s.good + ")", s.good > 9000);
        LightNight.Sum b = new LightNight.Sum(); LightNight.Follow f = LightNight.follow(Arrays.asList(s, s)); T.ok("T follows the gaps (" + f.r2 + ")", f.r2 > 0.9); T.near("half of the way: ln 2 / the memory", Math.log(2) / MEM, f.half, 6); T.near("90 %", Math.log(10) / MEM, f.most, 16); T.near("ms for a 10 % longer gap", 130 * Math.log(1.1), f.ms, 1.2);
        T.ok("early beats found (" + s.early + ")", s.early >= 25 && s.early <= 39); LightNight.After a = LightNight.after(Collections.singletonList(s)); LightNight.Sum day = copy(1); day.good = 2000; T.eq("a short sleep by day brings no early beats", 0, LightNight.after(Collections.singletonList(day)).n); T.near("the first T after it is late", LATE, a.te[0], 1.5); T.near("and low, in %", -100 * LOW, a.ta[0], 2.5); T.ok("back by the second beat (" + a.te[1] + ", " + a.ta[1] + ")", a.later && a.lower && a.backE == 2 && a.backA == 2);
        T.near("rise against fall, first 1.5 hours (1.78 made; the average of beats that move is a little rounder)", 1.64, s.bal[0], 0.1); T.near("last (1.59 made)", 1.48, s.bal[1], 0.1); T.ok("three hours, hour by hour", s.hour.length == 3 && s.hw[2].length == LightNight.GN && s.hour[0] > s.hour[2]); T.ok("an empty night", b.line().length() < 330 && !b.slept() && !b.night());
        LightBody.Csv c = new LightBody.Csv(1); T.ok("nothing in, nothing out", new LightNight.Work(null).add(c, null) && new LightNight.Work(null).finish(T0, T0 + 9).beats == 0); double[] flat = new double[LightNight.GN]; T.ok("a flat line has no T wave", LightNight.wave(flat) == null);
    }
    static LightNight.Sum copy(int i) { LightNight.Sum s = LightNight.Sum.of(made.line()); s.bed += i * NIGHT; s.end += i * NIGHT; s.asleepH = 3.2; s.good = 9500; s.n = 9000; return s; }
    static List<LightNight.Sum> many(int n) { List<LightNight.Sum> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(copy(i)); return l; }

    static void pooled() {
        String j = LightNight.followJson(many(5)); T.ok("five nights: the page", j != null && j.contains("5 belt nights, asleep") && j.contains("Your QT takes about ") && j.contains("of 5 nights together") && j.contains("90\u00a0% after about")); T.ok("four: none, and it says so", LightNight.followJson(many(4)) == null && LightNight.followWhy(many(4)).equals("You have 4 belt nights with enough sleep; this page needs 5, because one night alone gives no steady number.")); T.eq("none at all", LightNight.NO_FOLLOW, LightNight.followWhy(many(0)));
        List<LightNight.Sum> l = many(6); for (LightNight.Sum s : l) s.yy *= 9; T.ok("a loose link: no number", LightNight.followJson(l) == null && LightNight.followWhy(l).contains("not follow each other clearly")); l = many(6); for (LightNight.Sum s : l) for (int i = 0; i < 10; i++) s.fy[i] *= -1; T.ok("a T wave that goes the wrong way: none", LightNight.followJson(l) == null);
        l = many(5); for (LightNight.Sum s : l) s.good = 8000; T.ok("short nights do not count", LightNight.follow(l) == null); l = many(5); for (LightNight.Sum s : l) s.n = 5000; T.ok("too few beats in all", LightNight.followJson(l) == null && LightNight.followWhy(l).contains("25,000 clean beats"));
        T.near("reach: straight between the points", 48, LightNight.reach(new double[] { 0.3, 0.1, 0.2, 0.2, 0.3, 0.4, 0.6, 0.9, 1, 1 }, 0.5), 1e-9); T.near("a curve that goes over", 32, LightNight.reach(new double[] { 0, 0, 0, 0, 0, 1.2, 1.1, 1, 1, 1 }, 1.2), 1e-9); T.near("reached at once", 4, LightNight.reach(new double[] { 0.6, 0.7, 0.95, 1, 1, 1, 1, 1, 1, 1 }, 0.9), 1e-9);
        T.ok("early beats: three nights", LightNight.afterJson(many(3)) != null && LightNight.afterJson(many(2)) == null && LightNight.afterWhy(many(2)).contains("in 2 nights; this page needs 20 in 3 nights or more")); T.eq("no early beats", LightNight.NO_AFTER, LightNight.afterWhy(new ArrayList<LightNight.Sum>()));
    }
    static List<LightNight.Sum> after(double[] te, double[] ta) { List<LightNight.Sum> l = new ArrayList<>(); java.util.Random r = new java.util.Random(2); for (int i = 0; i < 4; i++) { LightNight.Sum s = new LightNight.Sum(); s.good = 9500; s.early = 10; s.te = new double[80]; s.ta = new double[80]; for (int k = 0; k < 80; k++) { s.te[k] = te[k % 8] + r.nextGaussian(); s.ta[k] = ta[k % 8] + r.nextGaussian(); } l.add(s); } return l; }
    static void words() {
        double[] no = new double[8]; String j = LightNight.afterJson(after(new double[] { 9, 0, 0, 0, 0, 0, 0, 0 }, new double[] { -12, -7, -5, 0, 0, 0, 0, 0 })); T.ok("late and low", j.contains("one T wave comes a little late") && j.contains("9\u00a0ms later and is about 12\u00a0% lower") && j.contains("by beat 2, its height by beat 4."));
        j = LightNight.afterJson(after(no, no)); T.ok("nothing to see: it says that", j.contains("the next beats look as usual") && !j.contains("back to usual by")); j = LightNight.afterJson(after(new double[] { -8, -6, -5, 0, 0, 0, 0, 0 }, no)); T.ok("early instead", j.contains("the T wave comes a little early") && j.contains("8\u00a0ms earlier.") && j.contains("by beat 4.")); j = LightNight.afterJson(after(no, new double[] { 9, 9, 9, 9, 9, 9, 9, 9 })); T.ok("higher, and never back", j.contains("the T wave is a little higher") && !j.contains("is back to usual"));
        T.ok("the doctor line is on the page and in its words", j.split("Speak to a doctor if you feel them often or feel unwell").length == 3 && j.contains("does not check your rhythm") && j.contains("cannot say that everything is fine"));
        T.eq("more even, less, the same", "1 -1 0 1", LightNight.turn(1.9, 1.6) + " " + LightNight.turn(1.6, 1.9) + " " + LightNight.turn(1.7, 1.68) + " " + LightNight.turn(0.6, 0.8)); T.eq("in words", "the rise takes 1.9 times as long as the fall|the rise takes as long as the fall|the fall takes 1.3 times as long as the rise", LightNight.balance(1.9) + "|" + LightNight.balance(1.02) + "|" + LightNight.balance(0.8));
        List<LightNight.Sum> l = many(3); j = LightNight.sleepJson(l, UK); T.ok("first and last sleep, newest night", j.contains("more even late in your sleep") && j.contains("All 3 belt nights went the same way") && j.contains(LightBody.nightOf(l.get(2).bed, l.get(2).end, UK))); l.get(0).bal = new double[] { 1.5, 1.9 }; T.ok("not all the same way", LightNight.sleepJson(l, UK).contains("2 of your 3 belt nights went this way")); T.ok("one night: no other is named", !LightNight.sleepJson(many(1), UK).contains("belt nights went")); l = many(1); l.get(0).asleepH = 2.9; T.ok("under three hours: none", LightNight.sleepJson(l, UK) == null);
        T.eq("times", "about 40 seconds|about a minute|about two minutes|about 4 minutes", LightNight.minutes(38) + "|" + LightNight.minutes(70) + "|" + LightNight.minutes(140) + "|" + LightNight.minutes(230)); T.eq("rounded", "7 35 200", LightNight.round(7.2) + " " + LightNight.round(33) + " " + LightNight.round(204));
        for (String s : new String[] { LightNight.followJson(many(5)), LightNight.afterJson(many(3)), LightNight.sleepJson(many(3), UK), LightNight.NO_FOLLOW, LightNight.NO_AFTER, LightNight.NO_SLEEP }) T.ok("no word of a diagnosis: " + s.substring(0, 40), !s.toLowerCase().matches("(?s).*(fibrillation|\\baf\\b|arrhythmia|disease|abnormal|healthy|harmless|nothing to worry|\u2014).*"));
    }

    // ---- what is kept, and the reading
    static LightMore.Src src(final String name, final String text) { return new LightMore.Src() { @Override public String name() { return name; } @Override public long bytes() { return text.length(); } @Override public InputStream open() throws IOException { if (text.isEmpty()) throw new IOException("gone"); return new ByteArrayInputStream(text.getBytes("US-ASCII")); } }; }
    static void kept() throws Exception {
        String l = made.line(); T.eq("a night as one line, the same after reading it", l, LightNight.Sum.of(l).line()); T.ok("small (" + l.length() + ")", l.length() < 40000); T.ok("a cut line is no night", LightNight.Sum.of(l.substring(0, l.length() / 2)) == null && LightNight.Sum.of("") == null && LightNight.Sum.of("a;b") == null); List<LightNight.Sum> k = LightNightRead.lines(LightNightRead.text(many(2)) + "x;y\n"); T.eq("two nights", 2, k.size()); T.eq("nothing kept", 0, LightNightRead.lines(null).size());
        LightNight.Follow a = LightNight.follow(many(5)), b = LightNight.follow(LightNightRead.lines(LightNightRead.text(many(5)))); T.near("the numbers survive it", a.most, b.most, 1e-6);
        T.ok("kept while nothing was added, also when the files are gone", LightNightRead.fresh(made, 1000, 11000) && LightNightRead.fresh(made, 0, 0) && LightNightRead.fresh(made, 900, 11500)); T.ok("read again with more belt or strap data", !LightNightRead.fresh(made, 1001, 11000) && !LightNightRead.fresh(made, 1000, 12000)); LightNight.Sum n = copy(0); n.bed += 1200; LightNightRead.put(k, n); T.ok("a night whose start moved takes its old place", k.size() == 2 && k.get(0).bed == n.bed); LightNightRead.put(k, copy(-3)); T.ok("in time order", k.size() == 3 && k.get(0).bed < k.get(1).bed);
        byte[] st = new byte[100]; Arrays.fill(st, (byte) -1); st[10] = 2; st[60] = 0; LightNight.State q = LightNightRead.near(st, T0); T.eq("the nearest second that has a state, half a minute at most", "2 2 0 -1", q.at(T0 + 10.2) + " " + q.at(T0 + 30) + " " + q.at(T0 + 45) + " " + q.at(T0 + 95)); T.eq("before the night", -1, q.at(T0 - 40));
        boolean[] bad = new boolean[1]; LightNight.Sum s = LightNightRead.one(Arrays.asList(src("h10_ecg_1790000000.csv", "phone_ms,sample_time_ns,uv\n1790000000000,1,5\n"), src("h10_ecg_1790001800.csv", "")), T0, T0 + 3600, q, null, null, "", bad); T.ok("a file that cannot be read is told, the rest is used", s != null && bad[0] && s.files == 1 && s.beats == 0);
        T.ok("stopped: nothing", LightNightRead.one(Collections.singletonList(src("h10_ecg_1790000000.csv", "h\n")), T0, T0 + 3600, q, new LightBody.Stop() { @Override public boolean stop() { return true; } }, null, "", bad) == null);
        File d = File.createTempFile("g155", ""); d.delete(); long now = System.currentTimeMillis(); LightNightRead.close(d); T.ok("no folder: nothing is made", !d.exists() && LightNightRead.progress(d, now, 1000) == null); d.mkdirs(); LightBuild.write(new File(d, "progress.txt"), LightNightRead.line(3, 9)); T.eq("what it is at", "Reading belt night 3 of 9. Nights already read are kept.", LightNightRead.progress(d, now, 45000)); T.ok("nothing heard for long", LightNightRead.progress(d, now + 60000, 45000) == null);
        LightBuild.write(new File(d, "progress.txt"), ""); T.ok("done: no line", LightNightRead.progress(d, now, 45000) == null); LightNightRead.close(d); T.ok("closed is told to the reader", new File(d, "closed").isFile()); for (File f : d.listFiles()) f.delete(); d.delete();
    }

    // ---- the pages and the wiring
    static void table() throws Exception {
        String x = T.text(AS + "x.js"), gl = T.text(AS + "glow.js"), kit = T.text(AS + "kit.js"), pages = T.text(SRC + "LightPages.java");
        for (String id : IDS) { String p = T.text(AS + id + ".html"), h = LightPages.html(p, x, gl, kit, "AAAA", "{\"ok\":false}", 1.6f); T.eq("a row for " + id, id, LightPages.ALL[LightPages.indexOf(id)].id); T.ok(id + ": whole and alone", !h.contains(" src=") && h.indexOf("const Kit=") < h.indexOf("Kit.page({say:'") && !h.matches("(?s).*(https?:|file:|@import|XMLHttpRequest|fetch\\(|<iframe|<img|localStorage).*"));
            T.ok(id + ": short, no month or newer script words", p.length() < 4200 && !p.substring(p.indexOf("<html")).matches("(?s).*(December|November|October|\\?\\.[a-zA-Z(]|\\?\\?|\\.at\\(|replaceAll).*")); T.ok(id + ": its builder", pages.contains("return LightNightRead." + id + "(s);")); }
        String a = T.text(SRC + "LightNight.java"), r = T.text(SRC + "LightNightRead.java"), act = T.text(SRC + "LightActivity.java"); T.ok("the maths knows no Android", !a.contains("import android")); T.ok("reads only", !(a + r).matches("(?s).*(SendGate|execSQL|INSERT|\\.edit\\(\\)|\\.delete\\(|renameTo|FileOutputStream|android.webkit|BluetoothGatt|sendBroadcast|startService).*")); T.ok("every day log read is bounded", r.split("rawQuery\\(").length == 3 && r.split("WHERE ts >= \\? AND ts < \\?").length == 3);
        T.ok("the page shows the line and tells when it is closed", act.contains("LightNightRead.progress(") && act.contains("if (isFinishing()) LightNightRead.close(")); T.ok("no sample is kept", !a.substring(a.indexOf("static final class Sum"), a.indexOf("String line()")).contains("float"));
    }
}
