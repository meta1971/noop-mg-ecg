package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) the same chain with A alone, A and the belt, the belt alone.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) NEW. The tuner from end to end: a made-up man does what the voice says, his straps' frames go through BodySolver, BodyFlow, MoveDesk, MoveScore and MoveTuner, 'Use it' is tapped and he does it
// again: a planted error must get SMALLER, stay small at the next set-up, and 'Back to the start' must restore exactly. A strap that slipped once is never offered. All frames are made up.

import java.io.File;
import java.nio.file.Files;
import java.util.*;

public final class BodyTune1520Test {
    private BodyTune1520Test() { }
    static double[] ax(double d, double x, double y, double z) { return BodyPose.axis(Math.toRadians(d), x, y, z); }
    static double mix(double t, double a, double b) { double k = Math.max(0, Math.min(1, (t - a) / (b - a))); return k * k * (3 - 2 * k); }

    static final class Man implements BodyFlow.Out {
        long now = 1_800_000_000_000L, frameT, spokeAt; final File dir; final MoveDesk desk; final BodyFlow flow; BodySolver solver; String line, mounts = ""; int taught; final Random rnd = new Random(4);
        final List<double[]> tl = new ArrayList<>(), walks = new ArrayList<>(); final double[] slip = new double[4]; double swingOut = -30;      // { left arm, right arm, chest lean } from second t[0] on; walks { from, to }; how far a device has slipped since its set-up
        final double[][] wear = { BodyPose.mul(ax(-80, 0, 0, 1), ax(-90, 0, 1, 0)), BodyPose.mul(ax(80, 0, 0, 1), ax(-90, 0, 1, 0)), BodyPose.mul(ax(-85, 0, 0, 1), ax(-90, 0, 1, 0)) };
        double twist; final List<double[]> twistAt = new ArrayList<>();      // the right forearm turned about its own length, one value every 40 ms
        String worn = "ABCH"; Man(String start, String worn) throws Exception { this(start); this.worn = worn; solver = fresh(); sits(-135, 135); }
        /** Straps as normally worn for an arm that swings 30 degrees across the body. */
        void sits(double a, double b) { wear[0] = BodyPose.mul(ax(a, 0, 0, 1), ax(-90, 0, 1, 0)); wear[1] = BodyPose.mul(ax(b, 0, 0, 1), ax(-90, 0, 1, 0)); }
        Man(String start) throws Exception { dir = Files.createTempDirectory("bodytune").toFile(); line = start; desk = new MoveDesk(dir, start); flow = new BodyFlow(this, desk); solver = fresh(); tl.add(new double[] { 0, 0, 0, 0 }); }
        BodySolver fresh() { BodySolver s = new BodySolver(BodyTune.parse(line)); s.wear(worn == null ? "ABCH" : worn); s.remember(mounts); taught = 0; return s; }

        double[] pose(double t) { double[] r = new double[3]; for (double[] p : tl) if (t > p[0]) { double k = mix(t, p[0], p[0] + 1); for (int i = 0; i < 3; i++) r[i] += (p[1 + i] - r[i]) * k; } return r; }
        double[] limb(int i, double t) {
            double w = 0; for (double[] k : walks) if (t > k[0]) w = Math.max(w, Math.min(mix(t, k[0], k[0] + 1), 1 - mix(t, k[1], k[1] + 1))); double ph = 2 * Math.PI * t / 1.1, a = i == 0 ? 8 - 18 * Math.sin(ph + .55) : i == 1 ? 8 + 18 * Math.sin(ph + .55) : -14 + 26 * Math.sin(ph) + 9 * Math.sin(2 * ph + .4), z = i == 0 ? swingOut : i == 1 ? -swingOut : 0;
            double[] s = BodyPose.mul(BodyPose.mul(ax(z, 0, 0, 1), ax(-a * w, 0, 1, 0)), ax(-z, 0, 0, 1)); double tw = 0; if (i == 1 && !twistAt.isEmpty()) { int k = (int) Math.round((t - twistAt.get(0)[0]) / .04); if (k >= 0) { double u = (t - twistAt.get(0)[0]) / .04; int j = (int) u; if (j + 1 < twistAt.size()) tw = twistAt.get(j)[1] + (twistAt.get(j + 1)[1] - twistAt.get(j)[1]) * (u - j); } }
            return i == 2 ? s : BodyPose.mul(BodyPose.mul(s, ax(-pose(t)[i], 0, 1, 0)), ax(tw, 0, 0, 1));
        }
        static void put(byte[] f, int o, double v) { int x = (int) Math.round(Math.max(-32768, Math.min(32767, v))); f[o] = (byte) x; f[o + 1] = (byte) (x >> 8); }
        byte[] r21(int d, double end) {
            byte[] f = new byte[1244]; f[8] = 43; f[9] = 21; long s = (long) end; for (int i = 0; i < 4; i++) f[15 + i] = (byte) (s >> (8 * i)); double[] w = BodyPose.mul(ax(slip[d], 0, 1, 0), wear[d]);
            for (int k = 0; k < 100; k++) { double t = end - 1 + (k + 1) / 100.0; double[] a = BodyPose.mul(limb(d, t), w), b = BodyPose.mul(limb(d, t + .005), w), c = BodyPose.mul(limb(d, t - .005), w), up = BodyPose.rot(BodyPose.conj(a), new double[] { 0, 0, 1 }), q = BodyPose.mul(BodyPose.conj(c), b); double g = q[0] < 0 ? -2 : 2;
                for (int j = 0; j < 3; j++) { put(f, 28 + 200 * j + 2 * k, up[j] * 4096 + rnd.nextGaussian() * 8); put(f, 640 + 200 * j + 2 * k, (Math.toDegrees(g * q[1 + j] / .01) + 1.1 * (j - 1) + .4) * 16.384 + rnd.nextGaussian() * 2); } }
            return f;
        }
        byte[] acc(double end) {
            byte[] v = new byte[226]; v[0] = 2; long ns = Math.round(end * 1e9); for (int i = 0; i < 8; i++) v[1 + i] = (byte) (ns >> (8 * i)); v[9] = 1;
            for (int i = 0; i < 36; i++) { double[] u = BodyPose.rot(BodyPose.conj(ax(pose(end - (35 - i) / 25.0)[2] + slip[3], 0, 1, 0)), new double[] { 0, 0, 1 }); put(v, 10 + 6 * i, -1000 * u[2]); put(v, 12 + 6 * i, -1000 * u[1]); put(v, 14 + 6 * i, 1000 * u[0]); }
            return v;
        }
        /** 40 ms: what BodyActivity's round does. */
        void tick() {
            now += 40; for (int d = 0; d < 3; d++) if (now % 1000 == 200 + 40 * d) { solver.strap("ABC".substring(d, d + 1), r21(d, now / 1000), now); flow.frame("ABC".substring(d, d + 1), now); } if (now % 1440 == 0) { solver.chest(acc(now / 1000.0 - .08), now); flow.frame("H", now); }
            if (spokeAt > 0 && now >= spokeAt) { spokeAt = 0; flow.spoke(now); }
            flow.delayS = solver.delayS(); flow.memory = solver.fromMemory(); flow.tick(now, flow.on() ? solver.calib() : ""); if (solver.learned() != taught) { taught = solver.learned(); mounts = solver.mounts(); }
            if (flow.on()) { String j = solver.frameJson(now); if (flow.at == BodyFlow.RUN) { BodySolver.Snap s = solver.snap(now); if (s != null) desk.snap(s.tMs, s.angles, s.move, s.have, j); } }
        }
        void run(double s) { long e = now + (long) (s * 1000); while (now < e) tick(); }
        void tap(String id) { flow.tap(id, now); }
        void to(double l, double r, double c) { tl.add(new double[] { now / 1000.0 + .6, l, r, c }); }

        @Override public void ctrl(String op, long s) { if (op.equals("start")) solver = fresh(); }
        @Override public void calib(long t, boolean fresh) { solver.startCalib(t, fresh); }
        @Override public void picture(String w) { }
        @Override public void tuned(String l) { line = l; solver.tune(BodyTune.parse(l)); }
        @Override public boolean say(String s) { spokeAt = now + (long) (1000 * MoveTest.speakS(s)); if (s.startsWith("Now walk")) walks.add(new double[] { now / 1000.0 + 3, 1e18 }); if (s.startsWith("Ready.") && !walks.isEmpty()) { double[] w = walks.get(walks.size() - 1); w[1] = Math.min(w[1], now / 1000.0 + .5); } return true; }
        @Override public void beep(boolean end) {
            if (flow.at != BodyFlow.RUN) return; String id = MoveTest.of(flow.plan.id).base(); double j = rnd.nextGaussian() * 1.5; if (end) to(0, 0, 0); else if (id.equals("level")) to(90 + j, 90 + j, 0); else if (id.equals("bendlevel")) to(0, 0, 90 + j);
        }

        /** START, or 'Set up again': stands, walks when asked; a slip is gone with it, as the strap is then taken as it sits. */
        void setup(boolean start) { if (start) { if (flow.on()) tap("stop"); run(8); tap("start"); run(4); tap("go"); } else tap("setup"); tap("standing"); for (int i = 0; i < 3000 && flow.at != BodyFlow.LIVE; i++) tick(); T.ok("set up: " + solver.calib(), flow.at == BodyFlow.LIVE); run(4); }
        /** The poses for this device; the worst error of its angle, from the stored results. */
        double hold(int dev) throws Exception {
            double worst = 0; for (String id : dev == 3 ? new String[] { "bendlevel" } : worn.contains("AB") ? new String[] { "hang", "level" } : new String[] { "hang_left", "level_left" }) {
                tap("tests"); tap("t:" + id); tap("run"); for (int i = 0; i < 5000 && flow.at == BodyFlow.RUN; i++) tick(); T.ok(id + " scored: " + flow.result.head, !flow.result.nums.isEmpty()); tap("tests"); tap("live");
                List<MoveScore.Result> r = MoveStore.all(dir, id); worst = Math.max(worst, Math.abs(r.get(r.size() - 1).err[dev == 1 ? 1 : 0])); }
            return worst;
        }
        double aim(int dev) throws Exception { List<MoveScore.Result> r = MoveStore.all(dir, "level"); double s = 0; int n = 0; for (MoveScore.Obs o : r.get(r.size() - 1).obs) if (o.dev == dev && o.aim == o.aim) { s += o.aim; n++; } return s / n; }
        BodyDesk.Tune tune() { tap("tune"); BodyDesk.Tune t = flow.tune; return t; }
    }
    static String planted(int dev, double deg, String about) { BodyTune t = new BodyTune(); if (about.equals("dir")) t.headDeg[dev] += deg; else t.mount[dev] = ax(deg, about.equals("x") ? 1 : 0, about.equals("y") ? 1 : 0, 0); return t.toString(); }

    static void planted(int dev, double deg) throws Exception { chain(dev, deg, "ABCH"); }
    static void chain(int dev, double deg, String wear) throws Exception {
        String n = (wear.length() == 4 ? "" : wear + " worn, ") + "ABCH".charAt(dev) + " " + deg + ": "; Man m = wear.length() == 4 ? new Man(planted(dev, deg, "y")) : new Man(planted(dev, deg, "y"), wear); m.setup(true); double e0 = m.hold(dev); BodyDesk.Tune t = m.tune(); T.ok(n + "one set-up is no offer, and it says what to do: " + t.text, !t.offer && (dev == 3 || t.text.contains("Set up again and hold both poses once more"))); m.tap("live");
        m.setup(false); if (wear.length() == 4) T.ok(n + "the second set-up came from memory", m.solver.fromMemory()); else T.ok(n + "no walk was asked for", m.walks.isEmpty()); e0 = Math.max(e0, m.hold(dev)); t = m.tune(); T.ok(n + "offered: " + t.text, t.offer && t.text.contains("should go from")); String old = m.line; m.tap("use"); T.ok(n + "in use at once, no new set-up", m.flow.at == BodyFlow.LIVE && !m.line.equals(old)); m.run(4);
        double e1 = m.hold(dev); T.ok(n + "smaller after 'Use it': " + e0 + " -> " + e1, e1 < 0.65 * e0); m.setup(false); double e2 = m.hold(dev); T.ok(n + "and after another set-up (remembered), not counted twice: " + e2, e2 < 0.65 * e0);
        m.setup(true); double e3 = m.hold(dev); T.ok(n + "and in a new session: " + e3, e3 < 0.65 * e0); t = m.tune(); T.ok(n + "it does not go on tuning: " + t.text, !t.offer && t.changed); System.out.printf(Locale.US, "  %s before %.1f, after %.1f, next set-up %.1f, next session %.1f%n", n, e0, e1, e2, e3);
        m.tap("first"); T.eq(n + "back to the start is exact", new BodyTune().toString(), m.line);
    }

    public static void main(String[] a) throws Exception {
        T.suite("BodyTune1520Test");
        for (int dev : new int[] { 0, 1, 3 }) for (double deg : new double[] { 5, 10 }) planted(dev, deg); planted(0, -5); planted(3, -10); chain(0, 5, "A"); chain(0, 10, "A"); chain(0, -10, "A"); chain(0, 10, "AH"); chain(3, 10, "AH"); chain(3, 5, "H");

        // about the forward axis: the part that both poses show is corrected, the rest is said
        for (int dev = 0; dev < 2; dev++) { Man m = new Man(planted(dev, 10, "x")); m.setup(true); double e0 = m.hold(dev); m.setup(false); e0 = Math.max(e0, m.hold(dev)); BodyDesk.Tune t = m.tune(); T.ok("sideways is said: " + t.text, t.text.contains("sideways when the arm hangs") && t.text.contains("not corrected")); if (t.offer) { m.tap("use"); m.run(4); double e1 = m.hold(dev); T.ok("never larger: " + e0 + " -> " + e1, e1 < e0); System.out.printf(Locale.US, "  %s 10 about x: %.1f -> %.1f%n", "AB".charAt(dev), e0, e1); } }
        { Man m = new Man(planted(3, 10, "x")); m.setup(true); m.hold(3); m.setup(false); m.hold(3); BodyDesk.Tune t = m.tune(); T.ok("the belt sideways: " + t.text, !t.offer && t.text.contains("sideways when he stands")); }
        { Man m = new Man(planted(2, 10, "y")); m.setup(true); m.hold(0); BodyDesk.Tune t = m.tune(); T.ok("the shin: " + t.text, !t.offer && t.text.contains("Left ankle: off by 10") && t.text.contains("not corrected")); }

        // where the hand points
        { Man m = new Man(planted(0, 10, "dir")); m.setup(true); m.hold(0); double d0 = m.aim(0); m.setup(false); m.hold(0); BodyDesk.Tune t = m.tune(); T.ok("direction offered: " + t.text, t.offer); m.tap("use"); m.run(4); m.hold(0); double d1 = m.aim(0); T.ok("direction " + d0 + " -> " + d1, Math.abs(d0) > 7 && Math.abs(d1) < 3); m.setup(true); m.hold(0); T.ok("and in a new session: " + m.aim(0), Math.abs(m.aim(0)) < 3); }
        { Man m = new Man(""); m.swingOut = 0; m.setup(true); m.hold(0); m.setup(false); m.hold(0); BodyDesk.Tune t = m.tune(); T.ok("30 off is named, not 'within 3': " + t.text, !t.offer && t.text.contains("the hand points 30\u00b0 too far to the right, more than a correction may do") && !t.text.contains("Left wrist: no change: already within")); }

        // a strap that slips after the set-up
        for (int dev : new int[] { 0, 1, 3 }) {
            String n = "ABCH".charAt(dev) + " slipped: "; Man m = new Man(""); m.setup(true); m.slip[dev] = 10; m.run(8); double e0 = m.hold(dev); if (dev == 3) m.hold(dev); T.ok(n + "it shows: " + e0, e0 > 7); BodyDesk.Tune t = m.tune(); T.ok(n + "no offer from one set-up: " + t.text, !t.offer && t.text.contains("Set up again")); m.tap("live"); m.setup(false); double e1 = m.hold(dev); if (dev == 3) m.hold(dev); T.ok(n + "the set-up alone puts it right: " + e1, e1 < 3.5);
            t = m.tune(); T.ok(n + "still no offer: " + t.text, !t.offer && t.text.contains("do not show the same error")); T.eq(n + "nothing was changed", "", m.line);
        }
        { Man m = new Man(""); m.setup(true); m.hold(0); m.setup(false); m.hold(0); BodyDesk.Tune t = m.tune(); T.ok("nothing planted, nothing offered: " + t.text, !t.offer && t.text.contains("already within 3")); }
        System.exit(T.done());
    }
}
