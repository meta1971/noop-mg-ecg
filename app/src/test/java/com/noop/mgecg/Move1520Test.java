package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) two set-ups for a correction; a result carries its set-up; the size limit in the solver's direction.
// FILE VERSION 0.153.0 (24 Dec 2026): (MOVETEST) NEW. The movement tests of the live 3D body: what is said when, repeats found, no score without data, days compared, the tuner's limits, the store. Made-up movements only.

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public final class Move1520Test {
    private Move1520Test() {}
    static final long T0 = 1_800_000_000_000L; static final double N = Double.NaN;

    /** A made-up body, 25 a second: v = angles, m = movement; every angle has a little noise. */
    static final class Sim {
        final MoveScore.Rec r = new MoveScore.Rec(); final double[] a = { 0, 0, 5, 5, 3, 0, 0, 0, 0 }; double mv = 0.008; long t = T0; int seed = 1; boolean[] have = { true, true, true, true }; boolean page; double[] tiltL = { 1, 0, 0, 0 }; double face = 170;
        double n(double s) { seed = seed * 1103515245 + 12345; return s * (((seed >> 16) & 0x7fff) / 16384.0 - 1); }
        void step() {
            double[] x = a.clone(); for (int i = 0; i < 9; i++) x[i] += n(0.3); for (int i = 5; i < 9; i++) x[i] = MoveScore.wrap(x[i]);
            String p = null; if (page) { double h = Math.toRadians(-a[2] / 2 + n(0.4)); double[] q = MoveTuner.mul(new double[] { Math.cos(h), Math.sin(h), 0, 0 }, tiltL); p = "{\"joints\":{\"chest\":[1,0,0,0],\"forearm_L\":[" + q[0] + "," + q[1] + "," + q[2] + "," + q[3] + "],\"shin_L\":[" + Math.cos(Math.toRadians(face / 2)) + ",0," + Math.sin(Math.toRadians(face / 2)) + ",0]},\"root\":[0,1,0]}"; }
            r.add(t, x, new double[] { mv + Math.abs(n(0.002)), mv, mv, mv }, have, p); t += 40;
        }
        void rest(double s) { double k = mv; mv = 0.008; for (int i = 0; i < s * 25; i++) step(); mv = k; }
        /** Angle k up to peak and back in s seconds. */
        void bump(int k, double peak, double s, double move) { double b = a[k], o = mv; mv = move; int n = (int) (s * 25); for (int i = 0; i < n; i++) { a[k] = b + (peak - b) * Math.pow(Math.sin(Math.PI * i / n), 0.7); step(); } a[k] = b; mv = o; }
        void to(int k, double v, double s, double move) { double b = a[k], o = mv; mv = move; int n = (int) (s * 25); for (int i = 1; i <= n; i++) { a[k] = b + (v - b) * i / n; step(); } mv = o; }
    }
    static MoveScore.Result repeats(String id, int asked, int done, double peak, double spread) {
        MoveTest t = MoveTest.of(id); Sim s = new Sim(); s.page = true; s.rest(4);
        for (int i = 1; i <= asked; i++) { s.rest(2.5); s.r.go(i, s.t); s.rest(0.5); double p = peak + spread * (i % 2 == 0 ? 1 : -1);
            if (i > done) s.rest(3);
            else if (t.rule == MoveTest.SIT) { s.bump(0, p, 1.2, 0.15); s.to(4, 18, 0.4, 0.03); s.rest(1); s.bump(0, p, 1.2, 0.03); s.to(4, 3, 0.4, 0.03); }
            else if (t.rule == MoveTest.STEP) { s.bump(4, p, 0.7, 0.5); s.rest(1); s.bump(4, p * 0.8, 0.7, 0.5); }
            else if (t.rule == MoveTest.TURN) { double o = s.mv; s.mv = 0.2; for (int k = 1; k <= 100; k++) { s.face += p / 100; s.step(); } s.mv = o; }
            else if (t.rule == MoveTest.TWIST) s.bump(6, p, 2, 0.15);
            else s.bump(t.key, p, 3, 0.2);
            s.rest(3); }
        s.rest(5); return MoveScore.score(t, s.r, asked, "tune1");
    }
    static MoveScore.Obs ob(String pose, double deg, double tilt, double aim, long t) {      // tilt = the strap's error towards the side that faces up when level
        MoveScore.Obs o = new MoveScore.Obs(); o.dev = 0; o.pose = pose; o.ms = t; o.aim = aim; double q = Math.toRadians(pose.equals("hang") ? tilt + deg : tilt + deg); o.up = pose.equals("hang") ? new double[] { 0, Math.cos(q), Math.sin(q) } : new double[] { 0, -Math.sin(q), Math.cos(q) }; return o;
    }
    static List<MoveScore.Obs> held(double tilt, double hang, double level, double aim) { List<MoveScore.Obs> l = new ArrayList<>(); double[] j = { 0.8, -0.6, -0.9, 0.7, 0.3, -0.2, 0.5, -0.4 }; for (int i = 0; i < 8; i++) { l.add(ob("hang", hang + j[i], tilt, N, 2 * i)); l.add(ob("level", level + 2 * j[7 - i], tilt, aim + 2 * j[i], 2 * i + 1)); } for (int i = 0; i < l.size(); i++) l.get(i).setup = i < 8 ? 1 : 2; return l; }
    static MoveScore.Result day(int d, double sd) { MoveScore.Result r = new MoveScore.Result(); r.test = "door"; r.startMs = T0 + d * 86400000L; r.peakSd = sd; r.tune = "a"; return r; }

    public static void main(String[] x) throws Exception {
        T.suite("Move1520Test"); TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"));

        // the list and the words
        int known = 0, rep = 0; Set<String> ids = new HashSet<>();
        for (MoveTest t : MoveTest.all()) {
            if (t.kind == MoveTest.KNOWN) known++; else rep++; T.ok(t.id + ": its name once", ids.add(t.id));
            for (int n : t.choices()) { List<MoveTest.Cue> p = t.plan(n); T.ok(t.id + " x" + n + ": under two minutes (" + MoveTest.totalS(p) + ")", MoveTest.totalS(p) <= 120); int go = 0; double words = 0, last = -1;
                for (MoveTest.Cue c : p) { T.ok(t.id + ": in order", c.at >= last); last = c.at; if (c.type == MoveTest.SAY) { T.ok(t.id + ": short: " + c.say, c.say.split("\\s+").length <= 14); words = c.at + MoveTest.speakS(c.say); } if (c.type == MoveTest.GO) { go++; T.ok(t.id + ": 3 s of quiet before the beep", c.at - words >= 2.999); } T.ok(t.id + ": no long dash", !c.show.contains("\u2014") && !c.show.contains("\u2013")); }
                T.eq(t.id + ": one beep for each", n, go); }
            T.ok(t.id + ": the time is shown beforehand: " + t.about(5), t.about(5).contains(t.kind == MoveTest.KNOWN ? "holds" : "5 times"));
        }
        T.eq("known poses", 6, known); T.eq("repeats", 10, rep); T.eq("door: 5 or 10", 2, MoveTest.of("door").choices().length); T.eq("no such test", null, MoveTest.of("burpee"));
        // repeats
        Object[][] c = { { "door", 80.0 }, { "cupboard", 90.0 }, { "bend", 80.0 }, { "sitstand", 30.0 }, { "shelf", 140.0 }, { "key", 70.0 }, { "kettle", 60.0 }, { "drink", 115.0 }, { "step", 40.0 }, { "turn", 360.0 } };
        for (Object[] o : c) { String id = (String) o[0]; double pk = (Double) o[1]; MoveScore.Result r = repeats(id, 5, 5, pk, 2);
            T.eq(id + ": 5 of 5", 5, r.found); T.ok(id + ": scored: " + r.line, r.scored() && r.line.startsWith("Every repeat was seen")); T.ok(id + ": three numbers at most, none in the sentence " + r.nums, r.nums.size() <= 3 && !r.line.matches(".*[0-9].*")); T.ok(id + ": spread about 2 (" + r.peakSd + ")", r.peakSd > 1 && r.peakSd < 3.6); T.ok(id + ": alike " + r.alike, r.alike > 85); T.ok(id + ": back at the start " + r.back, r.back < 5);
            T.eq(id + ": 3 of 5 done, 3 found", 3, repeats(id, 5, 3, pk, 2).found); r = repeats(id, 5, 0, pk, 2); T.ok(id + ": standing still = nothing found, no score", r.found == 0 && !r.scored() && r.metric() != r.metric()); }
        T.ok("uneven repeats say so: " + repeats("bend", 5, 5, 70, 22).line, repeats("bend", 5, 5, 70, 22).alike < repeats("bend", 5, 5, 70, 2).alike - 10);
        T.eq("half a turn is no turn", 0, repeats("turn", 5, 5, 180, 0).found);
        // a turn that ends 20 degrees short is measured against 360
        T.near("a turn's error is against 360", 20, repeats("turn", 5, 5, 340, 0).back, 4);
        // missing data
        MoveTest door = MoveTest.of("door"); Sim s = new Sim(); s.rest(4); for (int i = 1; i <= 5; i++) { s.r.go(i, s.t); s.bump(3, 80, 3, 0.2); if (i == 3) s.have = new boolean[] { true, false, true, true }; s.rest(4); if (i == 3) s.have = new boolean[] { true, true, true, true }; } s.rest(5);
        MoveScore.Result r = MoveScore.score(door, s.r, 5, ""); T.ok("4 s without the right wrist: " + r.line, !r.scored() && r.line.contains("right wrist was silent for 4 s") && r.nums.isEmpty() && r.found == 0);
        s = new Sim(); s.have = new boolean[] { true, false, true, true }; s.rest(4); for (int i = 1; i <= 5; i++) { s.r.go(i, s.t); s.rest(7); } T.ok("no right wrist at all", MoveScore.score(door, s.r, 5, "").line.startsWith("No data from the right wrist"));
        s = new Sim(); s.rest(4); s.r.go(1, s.t); s.bump(3, 80, 3, 0.2); T.ok("stopped early", MoveScore.score(door, s.r, 5, "").line.startsWith("Stopped early")); T.ok("stopped before the beep", !MoveScore.score(door, new MoveScore.Rec(), 5, "").scored());
        s = new Sim(); s.rest(1); int n = s.r.n; s.r.add(s.t - 40, s.a, null, null); s.r.add(T0, s.a, null, null); T.eq("repeated and late frames are left out", n, s.r.n);
        // known poses, with an error of the strap
        for (double off : new double[] { 0, 11.5 }) { s = new Sim(); s.page = true; double q = Math.toRadians(-off / 2); s.tiltL = new double[] { Math.cos(q), Math.sin(q), 0, 0 }; s.rest(4); s.a[3] = 5; double base = s.a[2] = 3;
            for (int i = 1; i <= 4; i++) { s.r.go(i, s.t); s.to(2, 90, 1, 0.2); s.a[3] = 90; s.a[2] = 90 + 0; s.rest(6); s.r.end(i, s.t); s.a[3] = 5; s.to(2, base, 1, 0.2); s.rest(5); } if (off > 0) for (int i = 0; i < s.r.n; i++) if (s.r.ang[i][2] > 80) s.r.ang[i][2] += off;
            r = MoveScore.score(MoveTest.of("level"), s.r, 5, ""); T.eq("4 holds", 4, r.found); T.near("left forearm", 90 + off, r.pose[0], 1); T.ok("said so: " + r.line, off == 0 ? r.line.equals("The 3D body agrees with this pose.") : r.line.contains("left forearm too high")); T.eq("three numbers", 3, r.nums.size());
            int lev = 0, hang = 0; for (MoveScore.Obs o : r.obs) { if (o.dev == 0 && o.pose.equals("level")) { lev++; T.near("the hand points forward", 0, o.aim, 1.5); } if (o.dev == 0 && o.pose.equals("hang")) hang++; } T.ok("poses for the tuner: " + lev + " level, " + hang + " hanging", lev == 4 && hang >= 4); T.eq("the right forearm had no page joint: no pose for the tuner", false, has(r, 1));
            for (MoveScore.Obs o : r.obs) o.setup = 1; MoveTuner.Change m = MoveTuner.one(0, r.obs, null, 0); T.ok("one set-up is not enough: " + m.why, !m.adopt && (off == 0 || m.why.contains("Set up again"))); int no = 0; for (MoveScore.Obs o : r.obs) o.setup = o.pose.equals("hang") ? 1 + no++ % 2 : o.setup; no = 0; for (MoveScore.Obs o : r.obs) if (o.pose.equals("level")) o.setup = 1 + no++ % 2; m = MoveTuner.one(0, r.obs, null, 0); T.ok("from the page's frames, two set-ups: " + m.why + " " + m.turnDeg, off == 0 ? !m.adopt : m.adopt && Math.abs(m.turnDeg - off) < 3.5); }
        // the text of one result
        s = new Sim(); s.page = true; s.rest(4); for (int i = 1; i <= 5; i++) { s.r.go(i, s.t); s.bump(3, 80, 3, 0.2); s.rest(4); } r = MoveScore.score(door, s.r, 5, "body1;A \"x\""); String j = MoveScore.json(r, s.r); MoveScore.Result b = MoveScore.parse(j);
        T.ok("one line", !j.contains("\n") && j.contains("\"raw\":{\"go\":[[1,")); T.ok("read back the same", b != null && b.found == r.found && b.line.equals(r.line) && b.tune.equals(r.tune) && Math.abs(b.peakSd - r.peakSd) < 0.01 && b.obs.size() == r.obs.size() && b.startMs == r.startMs); T.eq("a cut line is no result", null, MoveScore.parse(j.substring(0, j.length() - 5))); T.ok("numbers only: no NaN in the text", !j.contains("NaN"));
        // days
        TimeZone z = TimeZone.getDefault(); List<MoveScore.Result> old = new ArrayList<>(); T.eq("first run", "First run of this test.", MoveScore.compare(day(9, 5), old, z)); old.add(day(1, 5)); T.ok("one day", MoveScore.compare(day(9, 5), old, z).startsWith("Too early to compare")); old.add(day(2, 6)); old.add(day(3, 7));
        T.ok("inside the spread", MoveScore.compare(day(9, 8), old, z).startsWith("The same")); T.ok("beyond it: worse", MoveScore.compare(day(9, 12), old, z).startsWith("Worse")); T.ok("beyond it: better", MoveScore.compare(day(9, 1), old, z).startsWith("Better")); MoveScore.Result tn = day(9, 1); tn.tune = "b"; T.ok("after new tuning nothing is compared", MoveScore.compare(tn, old, z).contains("tuning changed"));
        // the tuner: planted errors of the strap
        for (double e : new double[] { 5, 10, -10 }) { MoveTuner.Change m = MoveTuner.one(0, held(e, 1, -1, 0), null, 0); double[] t = m.turn, page = { t[0], t[2], t[3], t[1] }, v = MoveScore.turn(page, new double[] { 0, Math.cos(Math.toRadians(e)), Math.sin(Math.toRadians(e)) }); T.ok(e + " degrees found: " + m.turnDeg + " " + m.why, m.adopt && Math.abs(m.turnDeg - Math.abs(e)) < 1.5); T.ok("turned the right way: left over " + MoveTuner.angle(v, new double[] { 0, 1, 0 }), MoveTuner.angle(v, new double[] { 0, 1, 0 }) < 1.5); T.ok("better on the unseen half", m.after < 0.6 * m.before); }
        MoveTuner.Change m = MoveTuner.one(0, held(20, 1, -1, 0), null, 0); T.ok("20 degrees refused: " + m.why, !m.adopt && m.why.contains("put the device on again") && m.turnDeg == 0);
        List<MoveScore.Obs> h0 = held(10, 0, 0, 0); for (int i = 0; i < 8; i++) { MoveScore.Obs o = ob("hang", 0, 0, N, 5 * i); o.dev = 3; o.setup = 1 + i % 2; h0.add(o); } T.near("another device's poses do not mix in", 10, MoveTuner.one(0, h0, null, 0).turnDeg, 1);
        T.ok("nothing planted: no change", !MoveTuner.one(0, held(0, 1, -1, 0), null, 0).adopt); T.ok("arms held 9 too low, but hanging right: the arm, not the strap", !MoveTuner.one(0, held(0, 0, 9, 0), null, 0).adopt);
        List<MoveScore.Obs> h = held(10, 0, 0, 0); h.removeIf(o -> !o.pose.equals("hang")); T.ok("hanging alone never tunes", !MoveTuner.one(0, h, null, 0).adopt);
        double a = Math.toRadians(4); T.ok("10 on top of 8 is over the limit", !MoveTuner.one(0, held(10, 0, 0, 0), new double[] { Math.cos(a), 0, Math.sin(a), 0 }, 0).adopt);
        m = MoveTuner.one(0, held(0, 0, 0, 10), null, 0); T.ok("direction 10 off: moved back " + m.aimDeg + " " + m.why, m.adopt && Math.abs(m.aimDeg + 10) < 1.5 && m.turnDeg == 0); T.ok("direction 25 off: refused", !MoveTuner.one(0, held(0, 0, 0, 25), null, 0).adopt); T.ok("direction 10 off after 9 before", !MoveTuner.one(0, held(0, 0, 0, 10), null, -9).adopt);
        r = new MoveScore.Result(); r.tune = "a"; r.setup = 1; MoveScore.Result r2 = new MoveScore.Result(); r2.tune = "a"; r2.setup = 2; for (MoveScore.Obs o : held(10, 0, 0, 0)) (o.setup == 1 ? r : r2).obs.add(o); T.ok("one set-up: no offer", !MoveTuner.propose(Arrays.asList(r), "a", null, null).any()); T.ok("only tests made with the tuning in use count", MoveTuner.propose(Arrays.asList(r, r2), "a", null, null).any() && !MoveTuner.propose(Arrays.asList(r, r2), "b", null, null).any()); T.ok("words: " + MoveTuner.propose(Arrays.asList(r, r2), "a", null, null).line(), MoveTuner.propose(Arrays.asList(r, r2), "a", null, null).line().startsWith("Left wrist: turn it by 10"));
        double[] k = MoveTuner.compose(new double[] { 1, 0, 0, 0 }, m.turn); T.near("compose keeps a unit turn", 1, k[0] * k[0] + k[1] * k[1] + k[2] * k[2] + k[3] * k[3], 1e-9);
        // the store
        File dir = Files.createTempDirectory("move").toFile(); MoveStore.add(dir, b, s.r); File f = MoveStore.file(dir, b.startMs); T.ok("its name: " + f.getName(), f.getName().matches("body_tests_\\d{8}\\.jsonl"));
        try (FileOutputStream o = new FileOutputStream(f, true)) { o.write("{\"v\":1,\"test\":\"do".getBytes(StandardCharsets.UTF_8)); } b.startMs += 60000; MoveStore.add(dir, b, s.r); T.eq("a cut line costs only itself", 2, MoveStore.all(dir, "door").size()); T.eq("another test", 0, MoveStore.all(dir, "bend").size());
        MoveStore.tune(dir, 1, "start", "start values"); MoveStore.tune(dir, 2, "new", "left wrist"); MoveStore.tune(dir, 3, MoveStore.tunes(dir).get(0).tune, "back to the start"); List<MoveTuner.Version> v = MoveStore.tunes(dir); T.ok("every version kept, going back adds one", v.size() == 3 && v.get(0).id == 0 && v.get(2).id == 2 && v.get(2).tune.equals("start") && v.get(1).tune.equals("new"));
        String st = T.text("app/src/main/java/com/noop/mgecg/MoveStore.java"); T.ok("the store only adds", st.contains("new FileOutputStream(f, true)") && st.split("new FileOutputStream\\(", -1).length == 2 && !st.contains(".delete(") && !st.contains("renameTo"));
        for (String q : new String[] { "MoveTest", "MoveScore", "MoveTuner", "MoveStore" }) T.ok(q + ": no Android class", !T.text("app/src/main/java/com/noop/mgecg/" + q + ".java").contains("import android"));
        for (File g : dir.listFiles()) g.delete(); dir.delete(); System.exit(T.done());
    }
    static boolean has(MoveScore.Result r, int dev) { for (MoveScore.Obs o : r.obs) if (o.dev == dev) return true; return false; }
}
