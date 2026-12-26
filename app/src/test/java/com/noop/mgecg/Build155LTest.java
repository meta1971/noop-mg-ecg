package com.noop.mgecg;

import java.io.BufferedReader;
import java.io.File;
import java.io.StringReader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/** 0.155.0 (LIGHT6): the six new light pages: which run, night and walk they take, the headline rules at their limits, the chest lights' arithmetic, holes in the belt's record, thin data, the assets, the wiring.
 *  The numbers here are made for the rules only; the pages were checked on real files off the repository . */
public final class Build155LTest {
    static final TimeZone UK = TimeZone.getTimeZone("Europe/London"); static final String SRC = "app/src/main/java/com/noop/mgecg/", AS = "app/src/main/assets/light/"; static final String[] IDS = { "twelve", "loop", "pwave", "breath", "walk", "sea" };
    static double g(double t, double c, double w, double a) { double u = (t - c) / w; return a * Math.exp(-u * u / 2); }
    /** A lead's beat (uV) at t ms from the spike. */
    static double I(double t) { return g(t, -120, 16, 60) + g(t, 0, 12, 700) + g(t, 260, 40, 150); }
    static double III(double t) { return g(t, -150, 16, 50) + g(t, 0, 12, 120) + g(t, 30, 12, -500) + g(t, 260, 40, -40); }
    interface F { double at(double t); }
    /** A packet: beats every rr s, the shape, noise (uV), and dip(i) added to the trough 30 ms after the spike of beat i. */
    static LeadPacket pack(String run, String letter, String role, long at, F f, double noise, F dip, int n) {
        LeadPacket p = new LeadPacket(); p.run = run; p.letter = letter; p.role = role; p.triAt = at; p.startMs = at + 1500; p.strapStart = at / 1000.0 + 1; p.uvPerCount = 0.06; java.util.Random r = new java.util.Random(letter.charAt(0) * 31 + n);
        p.beatS = new double[n]; List<double[]> w = new ArrayList<>(); double t = 1; int apex = 0; double top = 0; for (int i = -30; i <= 30; i++) if (Math.abs(f.at(2 * i)) > top) { top = Math.abs(f.at(2 * i)); apex = i; }
        for (int i = 0; i < n; i++) { p.beatS[i] = t + apex / 500.0; t += 0.93 + 0.05 * Math.sin(i * 0.7); double[] b = new double[576]; for (int k = 0; k < 576; k++) { double ms = (k - 200 + apex) * 2; b[k] = f.at(ms) + (dip == null ? 0 : g(ms, 30, 12, dip.at(p.beatS[i]))) + noise * r.nextGaussian(); } w.add(b); }
        p.avgUv = new float[576]; for (int k = 0; k < 576; k++) for (double[] b : w) p.avgUv[k] += b[k] / n; p.rSign = f.at(2 * apex) >= 0 ? 1 : -1; p.hr = 64; p.cleanBeats = n; p.noiseUv = noise; p.leadOnShare = 1; p.setWindows(w, 200, 200000); return p;
    }
    static List<LeadPacket> run(String code, long at, String a, String c, double noise) { List<LeadPacket> l = new ArrayList<>(); l.add(pack(code, a, TriGo.role(code, a), at, new F() { @Override public double at(double t) { return I(t); } }, noise, null, 90)); l.add(pack(code, c, TriGo.role(code, c), at, new F() { @Override public double at(double t) { return III(t); } }, noise, null, 90)); return l; }

    public static void main(String[] z) throws Exception { T.suite("Build155LTest"); TimeZone old = TimeZone.getDefault(); TimeZone.setDefault(UK); try { leads(); pwave(); breath(); walk(); sea(); table(); } finally { TimeZone.setDefault(old); } System.exit(T.done()); }

    // ---- the runs, the twelve lights, the loop
    static void leads() {
        long t0 = 1790000000000L; List<LeadPacket> all = new ArrayList<>(run("L1", t0, "A", "C", 10)); all.addAll(run("L1", t0 + 86400000L, "A", "C", 10));
        List<LeadPacket> half = run("L1", t0 + 2 * 86400000L, "A", "C", 10); all.add(half.get(0));                                   // a newer run with one strap only
        List<LightLeads.Run> rs = LightLeads.runs(all, 9); T.eq("two runs join, newest first; one strap alone is no run", 2, rs.size()); T.eq("the newest", t0 + 86400000L, rs.get(0).ms); T.eq("no run", 0, LightLeads.runs(new ArrayList<LeadPacket>(), 9).size());
        T.eq("heads", "Six lights are lit. Six are waiting.|Eleven lights are lit. One is waiting.|All twelve lights are lit", LightLeads.litHead(6) + "|" + LightLeads.litHead(11) + "|" + LightLeads.litHead(12));
        String j = LightLeads.twelve(all, rs, UK); T.ok("six lights", j.contains("Six lights are lit") && j.contains("\"when\":{}") && !j.contains("\"V1\":["));
        double[] b = LightLeads.beat(rs.get(0).r.leads.get("I"), rs.get(0).r.pre); T.ok("zero just before the main beat, spike at its place", Math.abs(b[(-68 - LightLeads.MS0) / 4]) < 8 && Math.abs(b[-LightLeads.MS0 / 4] - 700) < 40);
        // the chest light: B = V1 - RA; here it is 1.4 x lead I, whose main beat has its middle where lead I's has, so the join's timing assumption holds and the answer is known: B - (I + II) / 3
        List<LeadPacket> pd = run("PDV1", t0 + 3 * 86400000L, "A", "C", 0); SixLead.Result limb = SixLead.join(pd.toArray(new LeadPacket[0])); pd.add(pack("PDV1", "B", TriGo.role("PDV1", "B"), t0 + 3 * 86400000L, new F() { @Override public double at(double t) { return 1.4 * I(t); } }, 0, null, 90));
        Object[] c = LightLeads.chest(pd, "V1"); T.ok("a gel-pad run gives its chest light", c != null); float[] v = (float[]) c[0], l1 = limb.leads.get("I"), l2 = limb.leads.get("II"); int pre = (Integer) c[1]; double e = 0; for (int i = pre - 100; i < pre + 150; i++) { double w = 1.4 * l1[i] - (l1[i] + l2[i]) / 3; e = Math.max(e, Math.abs(v[i] - w)); }
        T.ok("and it is the chest against the middle of the three limbs (off by at most " + Math.round(e) + " uV)", e < 15);
        all.addAll(pd); rs = LightLeads.runs(all, 9); j = LightLeads.twelve(all, rs, UK); T.ok("V1 lit, five wait, by name", j.contains("Seven lights are lit. Five are waiting.") && j.contains("\"V1\":[") && j.contains("V2, V3, V4, V5 and V6 light up after their gel-pad run") && j.contains("\"when\":{\"V1\":\"" ));
        T.ok("no chest strap in the run: no light", LightLeads.chest(run("PDV2", t0, "A", "C", 0), "V2") == null);
        T.eq("directions", "to your left, almost level|down and to your left|straight down|up and to your left|to your right, almost level|down and to your right|straight up", LightLeads.dir(-5) + "|" + LightLeads.dir(45) + "|" + LightLeads.dir(90) + "|" + LightLeads.dir(-40) + "|" + LightLeads.dir(175) + "|" + LightLeads.dir(130) + "|" + LightLeads.dir(-95));
        String l = LightLeads.loop(rs, UK); T.ok("the loop: the result card's axis", l.contains("\"axis\":" + Math.round(LeadText.axisCard(rs.get(0).r)) + ",")); T.ok("nothing: no page", LightLeads.loop(new ArrayList<LightLeads.Run>(), UK) == null && LightLeads.twelve(new ArrayList<LeadPacket>(), new ArrayList<LightLeads.Run>(), UK) == null);
    }

    // ---- the P wave
    static List<LightLeads.Beats> two(double noise) { List<LeadPacket> l = run("L1", 1790000000000L, "A", "C", noise); return LightLeads.beatsOf(LightLeads.runs(l, 1).get(0)); }
    static void pwave() {
        List<LightLeads.Beats> q = two(8); T.eq("wrist and ankle", "Wrist Ankle", q.get(0).name + " " + q.get(1).name); T.ok("the P wave is found at its own time", Math.abs(LightLeads.P_MS0 + 6 * q.get(0).p + 120) <= 6 && Math.abs(LightLeads.P_MS0 + 6 * q.get(1).p + 150) <= 40);
        T.eq("quiet", "The P wave, clear even in single beats", LightLeads.pHead(q)); T.eq("some noise", "The P wave, faint in one beat, clear in many", LightLeads.pHead(two(20))); T.eq("more", "The P wave, hidden in one beat, clear in many", LightLeads.pHead(two(45)));
        LightLeads.Beats flat = new LightLeads.Beats(); flat.name = "Wrist"; flat.w = new double[90][55]; flat.size = 5; flat.noise = 60; List<LightLeads.Beats> f = new ArrayList<>(); f.add(flat); T.eq("nothing to see", "The P wave is too faint to be sure of here", LightLeads.pHead(f)); T.ok("and it says so", LightLeads.pLine(flat).contains("does not stand out")); f.add(q.get(1)); T.eq("ankle only", "The P wave, clear at the ankle, faint at the wrist", LightLeads.pHead(f));
        T.ok("too few beats: none", LightLeads.beatsOf("Wrist", pack("L1", "A", "I", 1L, new F() { @Override public double at(double t) { return I(t); } }, 5, null, 12), 0, false) == null);
        List<LightLeads.Run> rs = LightLeads.runs(run("L1", 1790000000000L, "A", "C", 10), 3); T.eq("a run of the last 30 days", 0, LightLeads.pRun(rs, 1790000000000L + 29L * 86400000L)); T.eq("an older one gives way to a new reading", -1, LightLeads.pRun(rs, 1790000000000L + 31L * 86400000L));
    }

    // ---- breath and beat
    static LightBelt.Acc belt(double from, double to, double holeAt, double hole) { LightBelt.Acc a = new LightBelt.Acc(); int n = (int) ((to - from) * 25); a.t = new double[n]; a.v = new double[3][n]; java.util.Random r = new java.util.Random(5); for (int i = 0; i < n; i++) { double t = from + i / 25.0; if (t > holeAt && t < holeAt + hole) continue; a.t[a.n] = t; a.v[2][a.n] = 900 + 12 * Math.sin(6.2832 * phase(t - from)) + 2 * r.nextGaussian(); a.v[0][a.n] = 2 * r.nextGaussian(); a.v[1][a.n++] = 2 * r.nextGaussian(); } return a; }
    /** Breath number at t: a rate that wanders, as a real one does. */
    static double phase(double t) { return 0.2 * t + 0.9 * Math.sin(t / 9.0) + 0.6 * Math.sin(t / 23.0); }
    static void breath() throws Exception {
        final long at = 1790000000000L; final double base = at / 1000.0 + 1, from = base - 60; LeadH10.Fit fit = new LeadH10.Fit(); fit.ok = true; F s3 = new F() { @Override public double at(double t) { return III(t); } };
        LeadPacket with = pack("L1", "C", "III", at, s3, 10, new F() { @Override public double at(double b) { return 60 * Math.sin(6.2832 * phase(base + b - from)); } }, 110), no = pack("L1", "C", "III", at, s3, 25, null, 110);
        LightBelt.Breath m = LightBelt.breath(at, with, 0, 0, false, fit, belt(from, base + 200, 0, 0)), n = LightBelt.breath(at, no, 0, 0, false, fit, belt(from, base + 200, 0, 0)), h = LightBelt.breath(at, with, 0, 0, false, fit, belt(from, base + 200, base + 50, 4.2));
        T.ok("a dip that follows the breath is seen (match " + String.format("%.2f, chance %.2f of %d", m.r, m.chance, m.offs) + ")", m.moves && m.r > 0.85 && m.offs > 40); T.ok("one that does not is not (match " + String.format("%.2f", n.r) + ")", !n.moves); T.ok("a hole of 4 s in the belt's record does not hide it", h != null && h.moves);
        T.eq("heads", "The S dip moves with your breathing|No clear link between breath and S dip this time", LightBelt.breathHead(m) + "|" + LightBelt.breathHead(n)); T.ok("a belt that stops in the run: none", LightBelt.breath(at, with, 0, 0, false, fit, belt(from, base + 40, 0, 0)) == null); T.ok("no clock fit: none", LightBelt.breath(at, with, 0, 0, false, new LeadH10.Fit(), belt(from, base + 200, 0, 0)) == null);
        List<LightBelt.Breath> l = new ArrayList<>(); l.add(n); l.add(m); String j = LightBelt.breathJson(l, UK); T.ok("each run its own words, and how many showed it", j.contains("\"head\":\"No clear link") && j.contains("The S dip moves with your breathing") && j.contains("It showed in 1 of your last 2 runs")); T.ok("none: no page", LightBelt.breathJson(new ArrayList<LightBelt.Breath>(), UK) == null);
        LightBelt.Acc a = new LightBelt.Acc(); LightBelt.acc(new BufferedReader(new StringReader("phone_ms,sample_time_ns,x_mg,y_mg,z_mg\n1000,5000000000,1,2,3\n1040,5040000000,4,5,6\nx\n1080,9000000000,7,8,9\n2000,6000000000,1,1,1\n")), 1000L, 5000000000L, 0L, 1500L, a); T.ok("rows on the belt's own clock; a jump, a bad line and later rows left out", a.n == 2 && a.t[1] == 1.04 && a.v[2][1] == 6);
        byte[] csv = "phone_ms,sample_time_ns,uV\n7,8,9.5\n".getBytes("US-ASCII"); T.ok("the slice's zero", LightMore.zero(csv, csv.length)[0] == 7 && LightMore.zero(csv, csv.length)[1] == 8 && LightMore.zero(new byte[0], 0) == null);
    }

    // ---- strap and belt
    static void walk() {
        List<StressV3.Minute> ms = new ArrayList<>(); long t = 1790000040L; for (int i = 0; i < 90; i++) { StressV3.Minute m = new StressV3.Minute(); m.t = t + 60 * i; m.steps = i < 8 ? 100 : i < 20 ? 0 : i < 50 ? (i == 30 || i == 31 ? 0 : 100) : i < 60 ? 0 : 90; ms.add(m); }
        List<long[]> w = LightBelt.walks(ms); T.eq("two walks: 8 minutes are too few, a pause of 2 is none", 2, w.size()); T.eq("newest first", t + 3600, w.get(0)[0]); T.eq("whole length", 1800L, w.get(1)[1] - w.get(1)[0]); T.eq("no minutes", 0, LightBelt.walks(null).size());
        double[] h = new double[180], a = new double[180], b = new double[180]; for (int i = 0; i < 180; i++) { h[i] = 80 + i % 5; a[i] = h[i] + 1; b[i] = h[i] + (i % 2 == 0 ? 25 : 2); }
        double[] g = LightBelt.gap(a, h), q = LightBelt.gap(b, h); T.eq("close", "Your strap stayed with the belt", LightBelt.walkHead(g[0], g[1])); T.eq("half lost", "Your strap was far from the belt for half of this walk or more", LightBelt.walkHead(q[0], q[1])); T.eq("a few slips", "Your strap stayed close to the belt, with some slips", LightBelt.walkHead(3.5, 0.05)); T.eq("many", "Your strap was often far from the belt on this walk", LightBelt.walkHead(8, 0.3));
        String j = LightBelt.walkJson(w.get(0)[0], b, h, "A", UK); T.ok("says which way it erred, and whose strap", j.contains("mostly too high") && j.contains("strap A") && j.contains("50 % of the walk")); T.ok("covered", LightBelt.covers(a, h)); for (int i = 0; i < 60; i++) h[i] = Double.NaN; T.ok("a third without the belt is not", !LightBelt.covers(a, h)); double[] bin = LightBelt.bins(new double[] { 100, 101, 102, 111 }, new double[] { 60, 62, 70, 80 }, 4, 100, 3, 3); T.ok("ten-second middles, a gap stays a gap", bin[0] == 62 && Double.isNaN(bin[1]) && Double.isNaN(bin[2]));
    }

    // ---- the sea
    static ChestAcc night(long bed, int hours, double f0, double f1, int moveMin) { ChestAcc c = new ChestAcc(); c.newFile(); long[] sn = new long[25]; int[] x = new int[25], y = new int[25], v = new int[25]; double ph = 0; for (int s = 0; s < hours * 3600; s++) { double f = f0 + (f1 - f0) * s / (hours * 3600.0); for (int i = 0; i < 25; i++) { ph += f / 25 / 60; sn[i] = (s * 25L + i) * 40000000L; x[i] = 20; y[i] = (s / 60 == moveMin ? (i * 137 + s * 91) % 400 : 0); v[i] = 950 + (int) Math.round(12 * Math.sin(6.2832 * ph)); } c.frame((bed + s) * 1000L + 960, sn, x, y, v, 25); } c.finish(); return c; }
    static void sea() {
        long bed = 1790000000L / 600 * 600; ChestAcc c = night(bed, 3, 14, 10, 20); List<LightBelt.Row> l = LightBelt.sea(c, bed, bed + 10800); T.ok("a row every ten minutes (" + l.size() + ")", l.size() >= 17 && l.size() <= 18 && l.get(1).t - l.get(0).t == 600); T.ok("the rate of the row (" + l.get(0).rate + ")", Math.abs(l.get(0).rate - 14) < 0.6); T.ok("the minute he moved", l.get(2).moved >= 10 && l.get(3).moved == 0); T.eq("a minute of 5 values a second", 300, l.get(0).y.length);
        double[] th = LightBelt.thirds(c, bed, bed + 10800); T.eq("slower", "Your breathing was slower late in the night", LightBelt.seaHead(th)); T.eq("quicker", "Your breathing was faster late in the night", LightBelt.seaHead(new double[] { 10, 11, 60, 60 })); T.eq("the same", "Your breathing rate was about the same early and late", LightBelt.seaHead(new double[] { 10, 10.9, 60, 60 })); T.eq("too few minutes to say", "Your breathing, one minute from every ten", LightBelt.seaHead(new double[] { 14, 10, 60, 19 }));
        String j = LightBelt.seaJson(l, th, bed, bed + 10800, UK); T.ok("text", j.contains("Gold rows: you moved") && j.contains("Typical rate: 13.") && j.length() < 60000); T.ok("a short stretch: no page", LightBelt.seaJson(l.subList(0, 5), th, bed, bed + 3000, UK) == null);
        java.util.GregorianCalendar g = new java.util.GregorianCalendar(UK); g.set(2026, 11, 31, 23, 0, 0); long e = g.getTimeInMillis() / 1000; T.ok("over the year's end", LightBelt.seaJson(l, th, e, e + 28800, UK).contains("Night of 31 December to 1 January, chest belt")); T.ok("inside a month", LightBelt.seaJson(l, th, e - 5 * 86400, e - 5 * 86400 + 28800, UK).contains("Night of 26 to 27 December")); T.ok("bed after midnight", LightBelt.seaJson(l, th, e + 7200, e + 28800, UK).contains("Night of 1 January, chest belt"));
    }

    // ---- the table, the assets, the wiring
    static void table() throws Exception {
        String x = T.text(AS + "x.js"), gl = T.text(AS + "glow.js"), kit = T.text(AS + "kit.js"); StringBuilder b = new StringBuilder(); for (int i = 7; i < 13; i++) b.append(LightPages.ALL[i].id).append(' '); T.eq("six pages after the seven", "twelve loop pwave breath walk sea", b.toString().trim());
        for (String id : IDS) { String p = T.text(AS + id + ".html"), h = LightPages.html(p, x, gl, kit, "AAAA", "{\"ok\":false}", 1.6f); T.ok(id + ": whole and alone", !h.contains(" src=") && h.contains("window.MGZ=1.3;") && h.indexOf("window.MG=") < h.indexOf("const MG=") && h.indexOf("const MGX") < h.indexOf("const Kit=") && h.indexOf("const Kit=") < h.indexOf("Kit.page({say:'") && !h.matches("(?s).*(https?:|file:|@import|XMLHttpRequest|fetch\\(|<iframe|<img|localStorage).*"));
            T.ok(id + ": short, and no date or number of his in it", p.length() < 3000 && !p.substring(p.indexOf("<html")).matches("(?s).*(December|November|\\d Dec|(?<!\\?)\\b[012]\\d:[0-5]\\d).*")); }
        T.ok("no newer script words than the old pages use", !(kit + T.text(AS + "sea.html") + T.text(AS + "breath.html")).matches("(?s).*(\\?\\.[a-zA-Z(]|\\?\\?|\\.at\\(|replaceAll|structuredClone|:has\\(|dvh|inset:|aspect-ratio).*")); T.ok("up and down scrolls the page, sideways turns the picture", kit.contains("touch-action:pan-y") && kit.contains("onpointercancel")); T.ok("no motion when he asked for none", kit.contains("prefers-reduced-motion"));
        T.eq("an old page is put together as before", LightPages.html(T.text(AS + "night.html"), x, gl, "AA", "{}"), LightPages.html(T.text(AS + "night.html"), x, gl, kit, "AA", "{}", 1.3f));
        T.ok("quiet tabs", LightPages.quiet(LightPages.text(LightPages.ALL[12], LightPages.Out.none(LightBelt.NO_SEA))) && !LightPages.quiet("{\"v\":1,\"title\":\"a\",\"ok\":true") && !LightPages.quiet(null) && !LightPages.quiet(""));
        for (String s : new String[] { LightLeads.NO_RUN, LightLeads.OTHER, LightBelt.NO_BREATH, LightBelt.NO_WALK, LightBelt.NO_SEA }) T.ok("says what makes it appear: " + s, s.length() < 170 && !s.contains("\u2014"));
        String more = T.text(SRC + "LightMore.java"), bu = T.text(SRC + "LightBuild.java"), ac = T.text(SRC + "LightActivity.java"); T.ok("reads only", !(more + T.text(SRC + "LightLeads.java") + T.text(SRC + "LightBelt.java")).matches("(?s).*(SendGate|execSQL|INSERT|\\.edit\\(\\)|\\.delete\\(|renameTo|FileOutputStream|android.webkit|BluetoothGatt).*"));
        T.ok("a new opening stops a long reading", bu.contains("s.g155 = g;") && more.contains("return s.stop()") && more.contains("if (!s.stop() && !bad) keep(")); T.ok("the page's process opens no database", !ac.contains("DayLog") && ac.contains("LightPages.quiet("));
        // files: plain ones in the time asked for, by the time in their name
        File d = Files.createTempDirectory("l155").toFile(); for (String n : new String[] { "h10_acc_1790000000.csv", "h10_acc_1790001800.csv", "h10_acc_1790009000.csv", "h10_ecg_1790000000.csv", "h10_acc_x.csv", "h10_acc_1790000001.txt" }) Files.write(new File(d, n).toPath(), new byte[] { 1 });
        List<LightMore.Src> fs = LightMore.files(d, "h10_acc_", 1790000000L, 1790002000L); T.eq("two files, oldest first", "h10_acc_1790000000.csv h10_acc_1790001800.csv", fs.get(0).name() + " " + fs.get(1).name()); T.eq("no more", 2, fs.size()); String k = LightMore.key(fs); Files.write(new File(d, "h10_acc_1790001800.csv").toPath(), new byte[] { 1, 2 }); T.ok("a grown file is another key", !k.equals(LightMore.key(LightMore.files(d, "h10_acc_", 1790000000L, 1790002000L)))); T.eq("no folder", 0, LightMore.files(null, "h10_acc_", 0, 9).size());
    }
}
