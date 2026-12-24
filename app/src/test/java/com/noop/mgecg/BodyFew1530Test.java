package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) NEW. The live 3D body with every set of devices (15) on the made-up man of BodyTune1520Test: it gets ready, asks only for what it needs, draws what is worn, lets the rest hang, says only what it
// can know. All four devices always send: what is not worn must not count. Then a wrist strap alone: worn the other way round, turned, and the tests for one arm.

import java.util.*;

public final class BodyFew1530Test {
    private BodyFew1530Test() { }
    static final String[] JOINT = { "forearm_L", "forearm_R", "shin_L", "chest" }, NAME = { "left wrist", "right wrist", "ankle", "chest belt" };

    static final class Few {
        final BodyTune1520Test.Man m; final BodySolver s = new BodySolver(new BodyTune()); long now = 1_800_000_000_000L; final String wear; final Set<String> said = new TreeSet<>(), labels = new TreeSet<>(); final double[] step = new double[4]; final double[][] was = new double[4][]; double rest; String json; String stop = "";
        Few(String wear) throws Exception { m = new BodyTune1520Test.Man("", wear); this.wear = wear; s.wear(wear); }
        void tick() {
            now += 40; for (int d = 0; d < 3; d++) if (now % 1000 == 200 + 40 * d && stop.indexOf("ABC".charAt(d)) < 0) s.strap("ABC".substring(d, d + 1), m.r21(d, now / 1000), now); if (now % 1440 == 0) s.chest(m.acc(now / 1000.0 - .08), now);
            json = s.frameJson(now); said.add(s.calib()); if (json == null) return; String l = json.replaceAll(".*\"label\":\"([^\"]*)\".*", "$1"); labels.add(l);
            for (int i = 0; i < 4; i++) { double[] q = BodySolver1520Test.nums(json, JOINT[i]); if (was[i] != null) step[i] = Math.max(step[i], 2 * Math.toDegrees(Math.acos(Math.min(1, Math.abs(q[0] * was[i][0] + q[1] * was[i][1] + q[2] * was[i][2] + q[3] * was[i][3]))))); was[i] = q; if (wear.indexOf("ABCH".charAt(i)) < 0) rest = Math.max(rest, Math.toDegrees(Math.acos(Math.min(1, BodyPose.rot(q, new double[] { 0, 1, 0 })[1])))); }
        }
        void run(double sec) { long e = now + Math.round(sec * 1000); while (now < e) tick(); }
        void pose(double l, double r, double c) { m.tl.add(new double[] { now / 1000.0, l, r, c }); }
        void walk(double sec) { m.walks.add(new double[] { now / 1000.0 + 1, now / 1000.0 + 1 + sec }); }
        double at(int i) { return s.snap(now).angles[i]; }
        /** Stands; walks when it is asked. Seconds until ready, -1 = never. */
        double setup() { run(4); long t = now; s.startCalib(now); boolean w = false; for (int i = 0; i < 1500; i++) { tick(); if (s.calib().startsWith("ready")) { for (double[] k : m.walks) k[1] = Math.min(k[1], now / 1000.0 + .5); return (now - t) / 1000.0; } if (!w && s.calib().startsWith("walk")) { w = true; walk(1000); } } return -1; }
    }

    static void sets() throws Exception {
        for (int b = 1; b < 16; b++) {
            StringBuilder w = new StringBuilder(); for (int i = 0; i < 4; i++) if ((b >> i & 1) != 0) w.append("ABCH".charAt(i)); String n = w + ": "; Few f = new Few(w.toString()); double t = f.setup(); boolean c = n.indexOf('C') >= 0;
            T.ok(n + "ready after " + t + " s", t >= 0 && t <= (c ? 22 : 5)); T.ok(n + "a walk is asked for only with the ankle strap", c != f.m.walks.isEmpty()); String said = f.said.toString(); for (int i = 0; i < 4; i++) if (n.indexOf("ABCH".charAt(i)) < 0) T.ok(n + "nothing is said of the " + NAME[i] + ": " + said, !said.contains(NAME[i]) && !(i == 0 && said.contains("left arm")) && !(i == 1 && said.contains("right arm")));
            f.run(5); f.pose(90, 90, 0); f.run(6); BodySolver.Snap s = f.s.snap(f.now); T.ok(n + "drawn, in one piece", f.json != null && BodyView1520Test.json(f.json) && !f.json.contains("NaN")); T.ok(n + "live are the worn ones", f.json.contains("\"live\":\"" + w + "\"")); T.ok(n + "none is called missing", !f.json.contains("Not live"));
            for (int i = 0; i < 2; i++) if (n.indexOf("AB".charAt(i)) >= 0) T.near(n + NAME[i] + " level", 90, s.angles[2 + i], 3); else T.ok(n + NAME[i] + ": no number", Double.isNaN(s.angles[2 + i]) && Double.isNaN(s.move[i]) && !s.have[i]);
            if (n.indexOf('A') >= 0) T.ok(n + "the left hand is in front", BodySolver1520Test.down(BodySolver1520Test.nums(f.json, "forearm_L"))[2] > .8); if (n.indexOf('B') >= 0) T.ok(n + "the right hand is in front", BodySolver1520Test.down(BodySolver1520Test.nums(f.json, "forearm_R"))[2] > .8);
            f.pose(0, 0, 0); f.run(4); f.pose(0, 0, 70); f.run(5); s = f.s.snap(f.now); if (n.indexOf('H') >= 0) T.near(n + "chest", 70, s.angles[0], 3); else T.ok(n + "no chest number", Double.isNaN(s.angles[0])); f.pose(0, 0, 0); f.run(5);
            T.ok(n + "what is not worn hangs: " + f.rest, f.rest < 10); for (int i = 0; i < 4; i++) T.ok(n + JOINT[i] + " does not jump: " + f.step[i], f.step[i] < 20); T.ok(n + "posture is named only with ankle and belt: " + f.labels, c && n.indexOf('H') >= 0 || !f.labels.toString().matches(".*(Standing|Sitting|On your feet).*")); if (!c) T.ok(n + "walking is not named without the ankle", !f.labels.contains("Walking"));
            if (w.length() == 1 && b < 3) T.ok(n + "a wrist alone says only this: " + f.labels, new TreeSet<>(Arrays.asList("Still", "Moving")).containsAll(f.labels));
        }
        Few f = new Few("ABCH"); f.s.wear(""); T.ok("nothing chosen = all four", f.setup() > 0 && f.json.contains("\"live\":\"ABCH\"")); f = new Few("ABCH"); f.s.wear(null); T.ok("null = all four", f.setup() > 0);
    }

    static void alone() throws Exception {
        // the strap sits the other way round on the arm
        Few f = new Few("A"); f.m.sits(45, -45); T.ok("ready", f.setup() > 0); f.run(4); int n = 0; for (; n < 6 && !f.said.toString().contains("other way round"); n++) { f.pose(90, 0, 0); f.run(5); f.pose(0, 0, 0); f.run(5); } T.eq("three raises show it", 3, n); f.pose(90, 0, 0); f.run(6); T.ok("then the hand is in front", BodySolver1520Test.down(BodySolver1520Test.nums(f.json, "forearm_L"))[2] > .8);
        T.ok("remembered", f.s.learned() > 0 && f.s.mounts().contains(";A,")); BodySolver g = f.s; Few h = new Few("A"); h.m.sits(45, -45); h.s.remember(g.mounts()); h.setup(); T.ok("the next session starts right", h.s.fromMemory()); h.run(4); h.pose(90, 0, 0); h.run(6); T.ok("at once in front", BodySolver1520Test.down(BodySolver1520Test.nums(h.json, "forearm_L"))[2] > .8);
        f = new Few("A"); f.setup(); f.run(4); for (n = 0; n < 6; n++) { f.pose(90, 0, 0); f.run(4); f.pose(0, 0, 0); f.run(4); } T.ok("worn as usual it is never turned", f.s.learned() == 0);
        // a strap turned by 40 degrees: a walk with loose arms finds it
        f = new Few("A"); f.m.sits(-95, 135); f.setup(); f.run(4); double e0 = aim(f); f.pose(0, 0, 0); f.run(4); f.walk(20); f.run(26); double e1 = aim(f); T.ok("a walk puts the direction right: " + e0 + " -> " + e1 + " " + f.said, e0 > 25 && e1 < 10 && f.s.learned() == 1);
        // the ankle strap goes off in the walk: no waiting for ever
        f = new Few("ABC"); f.run(4); f.s.startCalib(f.now); for (int i = 0; i < 300 && !f.s.calib().startsWith("walk"); i++) f.tick(); f.stop = "C"; f.run(14); T.ok("the ankle strap stopped sending: a stand is enough: " + f.s.calib(), f.s.calib().startsWith("ready"));
    }
    /** Where the left hand points when he holds it straight ahead, degrees off. */
    static double aim(Few f) { f.pose(90, 0, 0); f.run(5); double[] d = BodySolver1520Test.down(BodySolver1520Test.nums(f.json, "forearm_L")); return Math.toDegrees(Math.abs(Math.atan2(d[0], d[2]))); }

    static String ids(String wear) { StringBuilder b = new StringBuilder(); for (MoveTest t : MoveTest.all(wear)) b.append(b.length() > 0 ? " " : "").append(t.id); return b.toString(); }
    static void tests() {
        T.eq("all four: all tests as they were", MoveTest.all(), MoveTest.all("ABCH")); T.eq("A alone", "hang_left level_left up_left table_left door_left cupboard_left shelf_left key_left kettle_left drink_left", ids("A")); T.eq("B alone", "hang_right level_right up_right table_right door cupboard shelf key kettle drink", ids("B"));
        T.eq("the belt alone", "bendlevel bend", ids("H")); T.eq("the ankle alone", "sit step turn", ids("C")); T.eq("belt and ankle", "bendlevel sit bend sitstand step turn", ids("CH")); T.ok("A and the belt", ids("AH").contains("door_left") && ids("AH").contains("bendlevel") && !ids("AH").contains("sit")); T.eq("nothing", "", ids(""));
        for (String w : new String[] { "A", "B", "AH", "BC" }) for (MoveTest t : MoveTest.all(w)) { MoveTest o = MoveTest.of(t.id); T.ok(t.id + " is found by its id", o != null && o.id.equals(t.id) && o.say.equals(t.say)); T.ok(t.id + ": " + t.by(), t.by().startsWith("Scored by the ")); for (char c : t.devices.toCharArray()) T.ok(t.id + " needs only what is worn", w.indexOf(c) >= 0); if (w.startsWith("A")) T.ok(t.id + ": the left hand in every word: " + t.say, !(t.name + t.say).toLowerCase(Locale.UK).contains("right")); T.ok(t.id + ": under two minutes", MoveTest.totalS(t.plan(5)) <= 120); }
        T.eq("a made-up id", null, MoveTest.of("door_right")); T.eq("no such test", null, MoveTest.of("nothing_left")); T.eq("its kind", "table", MoveTest.of("table_left").base());
        // the left-hand kinds are scored, the right wrist is not asked for
        for (String id : new String[] { "door_left", "key_left" }) { MoveTest t = MoveTest.of(id); Move1520Test.Sim s = new Move1520Test.Sim(); s.have = new boolean[] { true, false, false, false }; s.rest(4); for (int i = 1; i <= 5; i++) { s.rest(2.5); s.r.go(i, s.t); s.rest(.5); s.bump(t.key, 75, 3, .2); s.rest(3); } s.rest(5); MoveScore.Result r = MoveScore.score(t, s.r, 5, ""); T.ok(id + ": " + r.line, r.scored() && r.found == 5); }
    }
    /** The twist test with one strap: a palm turned 70 degrees and back must stay readable though the picture's direction follows the hanging arm quickly. */
    static void twist() throws Exception {
        Few f = new Few("B"); f.setup(); f.run(4); MoveTest t = MoveTest.of("key"); MoveScore.Rec r = new MoveScore.Rec();
        for (int i = 1; i <= 5; i++) { for (int k = 0; k < 200; k++) { if (k == 50) r.go(i, f.now); double x = (k - 60) / 50.0; f.m.twist = x > 0 && x < 1 ? 70 * Math.pow(Math.sin(Math.PI * x), 2) : 0; f.m.twistAt.add(new double[] { f.now / 1000.0, f.m.twist }); f.tick(); BodySolver.Snap s = f.s.snap(f.now); r.add(s.tMs, s.angles, s.move, s.have, f.json); } }
        for (int k = 0; k < 150; k++) { f.m.twistAt.add(new double[] { f.now / 1000.0, 0 }); f.tick(); BodySolver.Snap s = f.s.snap(f.now); r.add(s.tMs, s.angles, s.move, s.have, f.json); }
        MoveScore.Result q = MoveScore.score(t, r, 5, ""); T.ok("five twists of a hanging arm, one strap: " + q.line + " " + q.nums + " peak " + q.peak, q.found == 5 && q.peak > 50 && q.peak < 85);
    }
    public static void main(String[] x) throws Exception { T.suite("BodyFew1530Test"); sets(); alone(); tests(); twist(); System.exit(T.done()); }
}
