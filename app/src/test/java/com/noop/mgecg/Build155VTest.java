package com.noop.mgecg;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** 0.155.0 (BELTLIVE): the engine, the file reader, the kept moments, the page's clock and layout. The heart here is made up (known answers); real recordings were run off the repository. */
public final class Build155VTest {
    static final String SRC = "app/src/main/java/com/noop/mgecg/"; static final double FS = 129.9;

    public static void main(String[] a) throws Exception { T.suite("Build155VTest"); steady(); run(); wide(); early(); gap(); moved(); hole(); restart(); mark(); tail(); clock(); page(); words(); source(); System.exit(T.done()); }

    /** A made heart: spikes at the given seconds (sign of the width: narrow or wide), small noise. */
    static final class Heart { final List<double[]> b = new ArrayList<>(); double t = 1; void go(int n, double gap) { for (int i = 0; i < n; i++) { t += gap; b.add(new double[] {t, 0}); } } void wide(int n, double gap) { for (int i = 0; i < n; i++) { t += gap; b.add(new double[] {t, 1}); } } }
    static double g(double x, double c, double w, double a) { double u = (x - c) / w; return a * Math.exp(-u * u / 2); }
    static int uv(Heart h, double t, Random r, int[] at) {
        while (at[0] < h.b.size() && h.b.get(at[0])[0] < t - 0.8) at[0]++; double v = r.nextGaussian() * 6;
        for (int i = at[0]; i < h.b.size() && h.b.get(i)[0] < t + 0.4; i++) { double d = t - h.b.get(i)[0]; v += h.b.get(i)[1] > 0 ? g(d, 0, 0.045, -1100) + g(d, 0.17, 0.05, 400) : g(d, 0, 0.011, 1000) + g(d, 0.03, 0.012, -250) + g(d, -0.15, 0.02, 60) + g(d, 0.26, 0.04, 180); } return (int) Math.round(v);
    }
    static final class Box implements BeltLive.Out { final List<BeltLive.Event> l = new ArrayList<>(); int hints, state; BeltLive g; BeltMoment m; public void hint(BeltLive.Event e) { hints++; } public void done(BeltLive.Event e) { l.add(e); m = BeltMoment.of(g, e); } }
    /** Frames of 73, arriving 0.3 s late; mv = mg of shaking from second mv0 on; skip = a second whose frame is lost. */
    static Box feed(Heart h, double until, double mv0, double skip) {
        BeltLive e = new BeltLive(); Box o = new Box(); o.g = e; e.out = o; Random r = new Random(4); int[] at = {0}; long k = 0; double acc = 0;
        while (k / FS < until) { int[] u = new int[73]; for (int i = 0; i < 73; i++) u[i] = uv(h, (k + i) / FS, r, at); k += 73; double t = (k - 1) / FS; if (skip > 0 && t > skip && t < skip + 0.6) continue;
            if (mv0 >= 0) while (acc + 1.44 < t) { int[] v = new int[108]; for (int i = 0; i < 36; i++) { double s = acc + i / 25.0; int q = s > mv0 ? (int) (200 * Math.sin(12 * s)) : (int) (3 * Math.sin(1.2 * s)); v[3 * i + 1] = q; v[3 * i + 2] = 1000; } acc += 1.44; e.acc(Math.round((1e6 + acc) * 1000), Math.round(acc * 1e9), v, 36); }
            e.frame(Math.round((1e6 + t + 0.3) * 1000), Math.round(t * 1e9), u, 73); }
        o.state = e.state(100); e.cut(); return o;
    }

    static void steady() {
        Heart h = new Heart(); h.go(200, 1.0); Box o = feed(h, 199, 1e9, 0); BeltLive e = o.g; T.near("beats", 197, e.beatN, 8); T.eq("no moment", 0, o.l.size()); T.eq("no early beat", 0L, e.allEarly); T.eq("rate", 60, e.rate()); T.eq("signal", BeltLive.GOOD, o.state); T.eq("no data after 4 s", BeltLive.NONE, e.state(9000));
        double w = 0; for (int i = 15; i < e.beatCount(); i++) w = Math.max(w, Math.abs(e.beat(i).gap - 1)); T.ok("gaps to 3 ms on the belt's own clock (" + w + ")", w < 0.003); int[] n = new int[1]; double[] a = e.average(60, n); T.eq("60 beats in the average", 60, n[0]); int[] p = BeltLive.parts(a); T.near("P", -0.15, (p[0] / 2.0 - BeltLive.AV_A) / FS, 0.02); T.near("spike", 0, (p[1] / 2.0 - BeltLive.AV_A) / FS, 0.01); T.near("T", 0.26, (p[2] / 2.0 - BeltLive.AV_A) / FS, 0.03);
        double[] v = e.hrv(); T.ok("HRV of a clockwork is small", v != null && v[0] < 4); T.ok("nothing yet", new BeltLive().hrv() == null && new BeltLive().average(60, null) == null && new BeltLive().rate() == 0);
        Heart q = new Heart(); q.go(60, 1.0); for (int i = 0; i < 40; i++) q.go(1, 1.0 - 0.0125 * i); q.go(60, 0.5); T.eq("speeding up slowly is not a sudden change", 0, feed(q, 140, 1e9, 0).l.size());
    }
    static void run() {
        Heart h = new Heart(); h.go(80, 1.0); double t0 = h.t; h.go(14, 0.44); h.go(1, 1.3); h.go(80, 1.0); Box o = feed(h, 160, 1e9, 0); T.eq("one", 1, o.l.size()); BeltLive.Event e = o.l.get(0); T.eq("kind", BeltLive.RUN, e.kind); T.eq("fast gaps", 14, e.beats); T.near("rate", 136.4, e.rate, 1); T.near("from the last usual beat", t0, e.from, 0.02); T.near("to", t0 + 14 * 0.44, e.to, 0.02); T.eq("still", 1, e.still); T.eq("told at once", 1, o.hints);
        T.eq("words", "Fast run, 6 s, about 135 a minute. Not a diagnosis.", o.m.line()); T.near("60 s before", 60, o.m.from, 0.02); T.near("60 s after", 60, o.m.t[o.m.t.length - 1] - o.m.to, 0.1); T.eq("phone time", 1000000L + Math.round(t0), Math.round(e.ms / 1000.0)); int f = 0; for (int q : o.m.bf) if (q == 2) f++; T.eq("its beats", 14, f);
        BeltMoment m = BeltMoment.load(o.m.save()); T.ok("kept and read back", m != null && m.v.length == o.m.v.length && m.line().equals(o.m.line()) && m.bt.length == o.m.bt.length); int d = 0; for (int i = 0; i < m.v.length; i++) if (Math.round(o.m.v[i]) != m.v[i] || Math.abs(o.m.t[i] - m.t[i]) > 0.001) d++; T.eq("sample for sample", 0, d); T.ok("small (" + o.m.save().length() + ")", o.m.save().length() < 150000);
        T.ok("a cut file is not read", BeltMoment.load(o.m.save().substring(0, 900)) == null && BeltMoment.load(null) == null && BeltMoment.load("x") == null);
        Heart l = new Heart(); l.go(80, 1.0); l.go(700, 0.45); l.go(80, 1.0); o = feed(l, 440, 1e9, 0); T.eq("a long one", 1, o.l.size()); T.ok("its file stays bounded", o.m.t[o.m.t.length - 1] <= BeltMoment.MAX_S + 1); T.eq("three are not four", 0, count(three(), BeltLive.RUN));
    }
    static int count(Box o, int kind) { int c = 0; for (BeltLive.Event e : o.l) if (e.kind == kind) c++; return c; }
    static Box three() { Heart h = new Heart(); h.go(80, 1.0); h.go(3, 0.55); h.go(80, 1.05); Box o = feed(h, 150, 1e9, 0); T.eq("three early beats in a row", 1, count(o, BeltLive.FEW)); T.eq("said so", "3 early beats in a row. Not a diagnosis.", o.m.line()); return o; }
    static void wide() { Heart h = new Heart(); h.go(80, 1.0); h.wide(12, 0.42); h.go(1, 1.1); h.go(80, 1.0); Box o = feed(h, 160, 1e9, 0); T.eq("a run of low wide beats after tall ones is found too", 1, count(o, BeltLive.RUN)); T.near("rate", 143, o.l.get(0).rate, 4); }
    static void early() { Heart h = new Heart(); h.go(60, 1.0); h.go(1, 0.6); h.go(1, 1.35); h.go(60, 1.0); Box o = feed(h, 118, 1e9, 0); T.eq("one early beat", 1L, o.g.allEarly); T.eq("in the last hour", 1, o.g.last(60)[1]); T.eq("not a moment", 0, o.l.size()); }
    static void gap() { Heart h = new Heart(); h.go(80, 1.0); h.go(1, 2.6); h.go(80, 1.0); Box o = feed(h, 155, 1e9, 0); T.eq("a long gap", 1, count(o, BeltLive.GAP)); T.eq("said so", "Long gap, 2.6 s between two beats. Not a diagnosis.", o.m.line()); T.eq("1.8 s is none", 0, feedGap(1.8)); }
    static int feedGap(double s) { Heart h = new Heart(); h.go(80, 1.0); h.go(1, s); h.go(80, 1.0); return feed(h, 155, 1e9, 0).l.size(); }
    static void moved() { Heart h = new Heart(); h.go(80, 1.0); h.go(14, 0.44); h.go(80, 1.0); Box o = feed(h, 160, 70, 0); T.eq("the body moves: not marked", 0, o.l.size()); o = feed(h, 160, -1, 0); T.eq("no movement data: marked, and said", 1, o.l.size()); T.eq("unknown", -1, o.l.get(0).still); T.eq("moving", 0, feed(h, 160, 70, 0).g.still(80, 90)); }
    static void hole() { Heart h = new Heart(); h.go(160, 1.0); Box o = feed(h, 155, 1e9, 80); T.eq("a hole is no gap", 0, o.l.size()); T.eq("counted", 1L, o.g.holes); boolean n = false; for (int i = 1; i < o.g.beatCount(); i++) if (Double.isNaN(o.g.beat(i).gap)) n = true; T.ok("the chain is cut", n); float[] v = new float[1000], t = new float[1000]; int c = o.g.window(77, 84, v, t); boolean nan = false; for (int i = 0; i < c; i++) nan |= Float.isNaN(v[i]); T.ok("and the trace is not joined over it", nan); }
    /** The belt's clock starts again when it was off the skin: two pieces of frames, the second 290 s back on the clock and 12 s later on the phone. */
    static void restart() {
        BeltLive e = new BeltLive(); Box o = new Box(); o.g = e; e.out = o; Random r = new Random(6); double first = 0; for (int piece = 0; piece < 2; piece++) {
            Heart h = new Heart(); h.go(400, piece == 0 ? 1.0 : 0.8); int[] at = {0}; int n = piece == 0 ? 520 : 40; double ph = piece == 0 ? 1e6 : 1e6 + 520 * 73 / FS + 12;
            for (int k = 1; k <= n; k++) { int[] u = new int[73]; double t = (k * 73 - 1) / FS; for (int i = 0; i < 73; i++) u[i] = uv(h, (k * 73 - 73 + i) / FS, r, at); int[] v = new int[108]; for (int i = 0; i < 36; i++) { v[3 * i] = 1000; v[3 * i + 1] = piece == 0 ? i % 2 * 100 : 0; } if (k % 5 == 0) for (int q = 0; q < 2; q++) e.acc(Math.round((ph + t) * 1000), Math.round((100000 + t - 1.4 + 1.4 * q) * 1e9), v, 36);
                e.frame(Math.round((ph + t + 0.3) * 1000), Math.round((100000 + t) * 1e9), u, 73); if (piece == 0 && k == 495) e.mark("before"); if (piece == 1 && k == 1) { T.eq("what waited is given out at once", 1, o.l.size()); first = e.wall(e.startT) / 1000.0; } }
        }
        T.eq("once", 1, o.l.size()); T.ok("with a mark there is a moment", o.m != null); if (o.m == null) return; double w = 0; for (int i = 1; i < o.m.bt.length; i++) w = Math.max(w, Math.abs(o.m.bt[i] - o.m.bt[i - 1] - 1.0)); T.ok("its own ECG, not the later one (" + w + ")", o.m.bt.length > 60 && w < 0.01); T.near("a minute before", 60, o.m.from, 0.05); T.ok("what there was after it", o.m.t[o.m.t.length - 1] - o.m.to < 16 && o.m.t[o.m.t.length - 1] - o.m.to > 12);
        T.near("the start stays where it was", 1e6 + 1.5, first, 2.5); T.near("and later", 1e6 + 1.5, e.wall(e.startT) / 1000.0, 2.5); int all = (int) e.allBeats; T.eq("last hour: both pieces, once", all, e.last(60)[0]); T.ok("beats", all > 300 && all < 335);
        float[] v = new float[1000], t = new float[1000]; double z = e.newest(); T.ok("the trace is there", e.window(z - 6, z, v, t) > 700); T.near("no older beat stands in it", 6.5, e.between(z - 6, z + 1).size(), 1.6); T.eq("rate of the new piece", 75, e.rate()); T.ok("nothing of the old clock before it", e.window(z - 60, z, v, t) <= 1000 && e.between(0, 1e9).size() < 40); T.near("movement of the new piece only", 0, e.moveAt((long) z - 3), 1);
    }
    static void mark() { Heart h = new Heart(); h.go(100, 1.0); BeltLive e = feed(h, 90, -1, 0).g; Box o = new Box(); o.g = e; e.out = o; BeltLive.Event q = e.mark("tea, hot"); T.eq("waits for its minute", 1, e.waiting()); e.cut(); T.eq("closed with the recording", 1, o.l.size()); T.eq("word", "Your mark: tea hot", o.m.line()); T.ok("none without data", new BeltLive().mark("") == null); T.eq("not counted as found", 0L, e.allEvents); }

    static void tail() throws Exception {
        File d = java.nio.file.Files.createTempDirectory("beltlive").toFile(), f = new File(d, "h10_ecg_1790000000.csv"), g = new File(d, "h10_acc_1790000000.csv"); Heart h = new Heart(); h.go(90, 1.0); Random r = new Random(2); int[] at = {0}; BeltLive a = new BeltLive(), b = new BeltLive(); BeltTail t = new BeltTail(f, false), u = new BeltTail(g, true); FileWriter w = new FileWriter(f); w.write("phone_ms,sample_time_ns,uV\n");
        for (int k = 0; k < 140; k++) { int[] v = new int[73]; for (int i = 0; i < 73; i++) v[i] = uv(h, (k * 73 + i) / FS, r, at); long ns = Math.round((k * 73 + 72) / FS * 1e9), ph = 1790000000000L + ns / 1000000 + (k % 5 == 0 ? 561 : 0); a.frame(ph, ns, v, 73);
            StringBuilder s = new StringBuilder(); for (int i = 0; i < 73; i++) s.append(ph).append(',').append(PolarPmd.sampleNs(ns, 73, i)).append(',').append(v[i]).append('\n'); w.write(s.toString()); if (k == 50) { w.write("17900"); w.flush(); t.pump(b, 0); w.write("x\n"); } w.flush(); if (k % 3 == 0) while (t.pump(b, 0)) { } }
        w.close(); while (t.pump(b, 0)) { } T.eq("the file gives the same samples", a.count(), b.count()); T.eq("the same beats", a.beatN, b.beatN); T.near("the same times", a.beat(a.beatCount() - 1).t, b.beat(b.beatCount() - 1).t, 1e-9); T.eq("no holes", 0L, b.holes);
        BeltLive c = new BeltLive(); BeltTail all = new BeltTail(f, false); while (all.pump(c, 0)) { } T.eq("in one go too", a.beatN, c.beatN);
        // half a frame written when we look: it waits, no hole
        File q0 = new File(d, "h10_ecg_1790000009.csv"); FileWriter w0 = new FileWriter(q0); BeltTail t0 = new BeltTail(q0, false); BeltLive h0 = new BeltLive(); w0.write("phone_ms,sample_time_ns,uV\n"); for (int k = 1; k <= 60; k++) { long ns = Math.round(k * 73 / FS * 1e9); for (int i = 0; i < 73; i++) { w0.write((1790000000000L + k * 562) + "," + PolarPmd.sampleNs(ns, 73, i) + "," + i + "\n"); if (i == 30) { w0.flush(); t0.pump(h0, 0); } } w0.flush(); t0.pump(h0, 0); }
        w0.write("1790000099999,1,"); w0.close(); t0.ended = true; t0.pump(h0, 0); T.eq("half a frame waits for its other half", 0L, h0.holes); T.eq("all samples, never the cut line", 60L * 73, h0.count()); BeltLive o = new BeltLive(); all = new BeltTail(f, false); while (all.pump(o, 1790000040000L)) { } T.ok("older rows left out", o.count() > 0 && o.count() < a.count());
        w = new FileWriter(g); w.write("phone_ms,sample_time_ns,x_mg,y_mg,z_mg\n"); for (int i = 0; i < 360; i++) w.write((1790000000000L + i / 36 * 1440) + "," + (long) (1e9 + i * 4e7) + ",1000," + (i % 2 == 0 ? 5 : -5) + ",0\n"); w.close(); u.ended = true; u.pump(b, 0); T.eq("acceleration frames", 10L, b.accFrames); T.near("mg", 5, b.moveAt(5), 0.6); T.near("lean", 1000, b.lean()[0], 1); for (File q : d.listFiles()) q.delete(); d.delete();
    }

    static void clock() {
        BeltLiveArt.Play p = new BeltLiveArt.Play(); Random r = new Random(3); double newest = Double.NaN, prev = Double.NaN, next = 0, wait = 0; int back = 0, hold = 0; double most = 0;
        for (double t = 100; t < 400; t += 0.035) { while (next + 100 + wait <= t) { newest = next; next += 0.562; wait = r.nextInt(12) == 0 ? 0.9 : 0.1 * r.nextDouble(); } double q = p.at(t, newest); if (t > 110) { if (q < prev) back++; if (q - prev < 0.001) hold++; most = Math.max(most, q - prev); } prev = q; }
        T.eq("never backwards", 0, back); T.eq("no stop while frames come at most 0.9 s late", 0, hold); T.ok("no jump (" + most + ")", most < 0.04); double q = p.at(401, newest); for (double t = 401; t < 410; t += 0.035) { double z = p.at(t, newest); T.ok("the link is gone: it stands still", z >= q && z <= newest); q = z; if (z == newest) break; }
    }

    static final class Pen implements BeltLiveArt.Pen { int n; float w, h; String out = "";
        public void path(float[] a, int c, float x, int k) { n++; } public void circle(float x, float y, float r, int c) { n++; } public void rect(float l, float t, float r, float b, float q, int c) { n++; }
        public void text(String s, float x, float y, float z, int g, int c, int a) { n++; float q = width(s, z, g), l = a < 0 ? x : a == 0 ? x - q / 2 : x - q; if (l < -1 || l + q > w + 1 || y - z * 0.8f < -2 || y > h + 1) out += "[" + s + "]"; } public float width(String s, float z, int g) { return s.length() * z * 0.55f; } }
    static void page() {
        for (float[] q : new float[][] {{393, 780, 1}, {360, 640, 1.6f}, {360, 640, 1}, {320, 568, 1.3f}}) { Pen p = new Pen(); p.w = q[0]; p.h = q[1]; BeltLiveArt.Page g = new BeltLiveArt.Page(p, q[0], q[1], q[2]); String at = Arrays.toString(q);
            T.ok("room for the trace " + at + " " + g.trace.h(), g.trace.h() > 120); T.ok("touch areas " + at, g.mark.h() >= 48 && g.tab[0].h() >= 44 && g.back.w() >= 48 && g.live.h() >= 48); T.ok("nothing over another " + at, g.trace.t >= g.tab[0].b && g.trace.b <= g.cntT && g.cntT < g.mark.t && g.mark.b <= g.warnT);
            BeltLiveArt.Data d = new BeltLiveArt.Data(); for (int k = 0; k < 2; k++) { BeltLiveArt.top(p, g, 0, BeltLiveArt.TITLE); BeltLiveArt.trace(p, g, d); BeltLiveArt.numbers(p, g, d); d.hr = 188; d.fast = true; d.state = BeltLive.DRY; d.early60 = 120; d.early = 1234; d.marked60 = 12; d.marked = 40; d.since = "22:10"; d.hrv = 123; d.hrvAge = 44; d.breath = 14; d.lie = "Lying, on your front"; } T.eq("all words on the page " + at, "", p.out); }
        BeltLiveArt.Data d = new BeltLiveArt.Data(); T.eq("states", "Listening|Signal good|Belt slipping|Pads dry or loose|No data", say(d, 1) + "|" + say(d, 2) + "|" + say(d, 3) + "|" + say(d, 4) + "|" + say(d, 0)); d.why = "The belt is off"; T.eq("why first", "The belt is off", BeltLiveArt.state(d)); T.eq("ago", "9 s ago|1 min 05 s ago", BeltLiveArt.ago(9) + "|" + BeltLiveArt.ago(65));
        Pen p = new Pen(); p.w = 393; p.h = 400; BeltLiveArt.Buf b = new BeltLiveArt.Buf(); for (int i = 0; i < 780; i++) { b.t[i] = i / 130f; b.v[i] = i % 130 == 0 ? 1000 : 0; } b.n = 780; List<float[]> l = new ArrayList<>(); l.add(new float[] {2, 1}); l.add(new float[] {3, 2}); BeltLiveArt.run(p, 393, 300, 1, b, l, 8.2e8, new BeltLiveArt.Scale(), 0, "x"); T.ok("a big clock does not hang the grid", p.n < 200);
    }
    static String say(BeltLiveArt.Data d, int s) { d.state = s; return BeltLiveArt.state(d); }

    static void words() { T.eq("the sentence", "This is not a heart alarm. With chest pain, fainting or trouble breathing call 999.", BeltMoment.ALARM); T.eq("name", "h10_events_moment_1790000000.csv", BeltMoment.name(1790000000123L)); T.eq("stamp", 1790000000L, BeltMoment.stamp("h10_events_moment_1790000000.csv")); T.eq("not another's", -1L, BeltMoment.stamp("h10_events_1790000000.csv")); T.eq("clean", "a b", BeltMoment.clean("a,\nb")); }
    static void source() throws Exception {
        String n = BeltMoment.name(1790000000000L); T.eq("the export of everything takes it", "h10", ExportAll.familyOf(n)); T.ok("the ECG export takes h10_ csv files", T.text(SRC + "EcgExport.java").contains("n.startsWith(\"h10_\") && (n.endsWith(\".csv\")")); T.ok("the nightly archive leaves it in the folder", !KeepRules.autoKind(n) && !KeepRules.archivable(n)); T.ok("no reader of the belt's ECG or beats takes it for one", H10Slice.stamp(n) < 0 && !n.startsWith("h10_rr_"));
        String all = ""; for (String f : new String[] {"BeltLive", "BeltMoment", "BeltTail", "BeltLiveArt", "BeltLiveRead", "BeltLiveActivity"}) { String s = T.text(SRC + f + ".java"); all += s; for (String bad : new String[] {".delete()", "BluetoothGatt", "writeCharacteristic", "SQLite", "PolarH10.start(", "PolarH10.stop("}) T.ok(f + " has no " + bad, !s.contains(bad)); }
        for (String bad : new String[] {"all clear", "nothing found", "looks fine", "healthy"}) T.ok("never says " + bad, !all.toLowerCase().contains(bad)); T.ok("says that it misses some", BeltLiveArt.EMPTY.contains("an empty list does not mean that nothing happened")); T.ok("says where the shared copy stays", BeltLiveArt.SAVED.contains("Download/" + ProReportMaker.FOLDER) && all.contains("rows.addView(text(BeltLiveArt.SAVED") && all.contains("wrap(p, SAVED")); T.ok("the screen may go off after 10 minutes", all.contains("> 600000L) getWindow().clearFlags(")); T.ok("a stopped belt is not looked for again", all.contains("sess == 0 || !on && closed) return;")); T.ok("buzz off until he asks", all.contains("getBoolean(\"buzz\", false)"));
        String s = T.text(SRC + "DayLogService.java"); int a = s.indexOf("hostTick = new Runnable()"), b = s.indexOf("BeltLiveRead.tick("); T.ok("the engine runs from the service's minute", a > 0 && b > a && b < s.indexOf("60L * 1000L", a)); T.ok("the row opens it", T.text(SRC + "H10Row.java").contains("BeltLiveActivity.open(a)"));
    }
}
