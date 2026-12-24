package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYCORE) NEW. The live 3D body on a made-up walker: calibration and its refusals, known poses, directions, late / repeated / missing frames, clock jumps, silent devices, the page's JSON. Synthetic only.

import java.util.*;

public final class BodySolver1520Test {
    private BodySolver1520Test() {}
    static final int HZ = 100;

    /** A made-up person: for each moment the forward swing (degrees) of the left forearm, right forearm and left shin, the chest's lean forward and to the left, and a turn of the whole body. */
    interface Move { double[] at(double t); }      // { armL, armR, shin, leanF, leanL, turn }

    static double[] ax(double deg, double x, double y, double z) { return BodyPose.axis(Math.toRadians(deg), x, y, z); }
    /** How each strap sits on its limb (sensor to limb), any odd way round. */
    static final double[][] WEAR = { wear(.88, .45, .12, .05, -.35, 1), wear(-.9, .42, .1, .1, .1, -1), wear(.99, .1, .05, .1, -.4, -.9) };      // made-up numbers: x along the limb, the wrists' cases outward
    static double[] wear(double ux, double uy, double uz, double lx, double ly, double lz) { double[] u = BodyPose.unit(new double[] { ux, uy, uz }), l = { lx, ly, lz }; double k = BodyPose.dot(l, u); for (int i = 0; i < 3; i++) l[i] -= k * u[i]; l = BodyPose.unit(l); return BodyPose.fromRows(BodyPose.cross(l, u), l, u); }
    static final double[][] BIAS = { { 2.1, -3.0, .6 }, { -.4, .3, .8 }, { .5, -1.2, .1 } };
    static double[] limb(int i, double[] m) { return BodyPose.mul(ax(m[5], 0, 0, 1), ax(-m[i], 0, 1, 0)); }      // forward swing = a negative turn about his left

    static byte[] frame(int dev, Move mv, double end, double stamp) {
        byte[] f = new byte[1244]; f[8] = 43; f[9] = 21; long s = (long) Math.floor(stamp); int sub = (int) Math.round((stamp - s) * 32768); if (sub > 32767) sub = 32767;
        for (int i = 0; i < 4; i++) f[15 + i] = (byte) (s >> (8 * i)); f[19] = (byte) sub; f[20] = (byte) (sub >> 8);
        for (int k = 0; k < 100; k++) {
            double t = end - 1 + (k + 1) / 100.0; double[] a = BodyPose.mul(limb(dev, mv.at(t)), WEAR[dev]), b = BodyPose.mul(limb(dev, mv.at(t + .005)), WEAR[dev]), c = BodyPose.mul(limb(dev, mv.at(t - .005)), WEAR[dev]);
            double[] up = BodyPose.rot(BodyPose.conj(a), new double[] { 0, 0, 1 }), d = BodyPose.mul(BodyPose.conj(c), b); double sg = d[0] < 0 ? -2 : 2;
            for (int q = 0; q < 3; q++) { put(f, 28 + 200 * q + 2 * k, up[q] * 4096); put(f, 640 + 200 * q + 2 * k, (Math.toDegrees(sg * d[1 + q] / .01) + BIAS[dev][q]) * 16.384); }
        }
        return f;
    }
    static void put(byte[] f, int o, double v) { int x = (int) Math.round(Math.max(-32768, Math.min(32767, v))); f[o] = (byte) x; f[o + 1] = (byte) (x >> 8); }
    /** A chest frame: 36 samples at 25 Hz, x down, y to his right, z forward. */
    static byte[] chest(Move mv, double end) {
        byte[] v = new byte[10 + 36 * 6]; v[0] = 2; long ns = Math.round(end * 1e9); for (int i = 0; i < 8; i++) v[1 + i] = (byte) (ns >> (8 * i)); v[9] = 1;
        for (int i = 0; i < 36; i++) { double[] m = mv.at(end - (35 - i) / 25.0), q = BodyPose.mul(ax(m[3], 0, 1, 0), ax(-m[4], 1, 0, 0)), u = BodyPose.rot(BodyPose.conj(q), new double[] { 0, 0, 1 }); put(v, 10 + 6 * i, -1000 * u[2]); put(v, 12 + 6 * i, -1000 * u[1]); put(v, 14 + 6 * i, 1000 * u[0]); }
        return v;
    }

    /** The walker: stands to 6, walks to 21, then stands; poses after that. The arm swing leads the leg a little; the shin swings forward faster than back. */
    static double[] walk(double t) { double p = 2 * Math.PI * t / 1.1; double shin = -14 + 26 * Math.sin(p) + 9 * Math.sin(2 * p + .4), a = 8 + 18 * Math.sin(p + .55); return new double[] { 8 - 18 * Math.sin(p + .55), a, shin, 4, 0, 0 }; }
    static double mix(double t, double a, double b) { double k = Math.max(0, Math.min(1, (t - a) / (b - a))); return k * k * (3 - 2 * k); }
    static final double[] STAND = { 0, 0, 0, 0, 0, 0 };
    static double[] blend(double[] a, double[] b, double k) { double[] r = new double[6]; for (int i = 0; i < 6; i++) r[i] = a[i] + (b[i] - a[i]) * k; return r; }
    static Move person(final double[][] poses) {      // { from second, six numbers } each reached in 1 s
        return new Move() { @Override public double[] at(double t) {
            double[] r = blend(STAND, walk(t), Math.min(mix(t, 6, 7), 1 - mix(t, 21, 22)));
            for (double[] p : poses) if (t > p[0]) r = blend(r, Arrays.copyOfRange(p, 1, 7), mix(t, p[0], p[0] + 1)); return r;
        } };
    }

    /** Runs a session; hooks: which devices send at t, clock error of a strap at t. */
    static class Run {
        final BodySolver s; final Move mv; double now = 1000, jumpAt = 1e9, jump = 0; String off = ""; double offFrom = 1e9, offTo = 1e9; int next = 0; final List<String> said = new ArrayList<>(); double maxStep; double[] prev; boolean messy; int turnDev = -1; double[] turn; final Random q = new Random(5); final List<Object[]> late = new ArrayList<>();
        Run(Move m, BodyTune t) { s = new BodySolver(t); mv = m; }
        /** t = the person's own time; the phone clock is t + 1000. */
        void to(double t) {
            while (now < 1000 + t - 1e-9) {
                double x = now - 1000; int c = (int) Math.round(x * 25);
                if (x >= 1) for (int d = 0; d < 3; d++) if (c % 25 == 5 + d) send(d, Math.floor(x + 1e-6), x);
                if (c % 36 == 9 && x > 1.6 && !(off.contains("H") && x > offFrom && x < offTo)) s.chest(chest(mv, x - .06), Math.round(now * 1000));
                for (Iterator<Object[]> i = late.iterator(); i.hasNext();) { Object[] o = i.next(); if ((Double) o[0] <= x) { s.strap((String) o[1], (byte[]) o[2], Math.round(now * 1000)); i.remove(); } }
                String j = s.frameJson(Math.round(now * 1000)); String k = s.calib(); if (said.isEmpty() || !said.get(said.size() - 1).equals(k)) said.add(k);
                if (j != null) { double[] v = nums(j, "forearm_R"); if (prev != null) maxStep = Math.max(maxStep, 2 * Math.toDegrees(Math.acos(Math.min(1, Math.abs(v[0] * prev[0] + v[1] * prev[1] + v[2] * prev[2] + v[3] * prev[3]))))); prev = v; }
                now += .04;
            }
        }
        void send(int d, double end, double x) {
            String l = "ABC".substring(d, d + 1); if (off.contains(l) && x > offFrom && x < offTo) return; double[] wear = WEAR[d]; if (d == turnDev) WEAR[d] = BodyPose.mul(turn, wear); byte[] f = frame(d, mv, end, end + 5000 + 300 * d + (d == 1 && end > jumpAt ? jump : 0)); WEAR[d] = wear;
            if (messy) { double r = q.nextDouble(); if (r < .1) { late.add(new Object[] { x + .5, l, f }); return; } if (r < .2) late.add(new Object[] { x + .3, l, f }); if (r > .97) late.add(new Object[] { x + 2.4, l, f }); }
            s.strap(l, f, Math.round(now * 1000));
        }
        BodySolver.Snap snap() { return s.snap(Math.round(now * 1000)); }
        String json() { return s.frameJson(Math.round(now * 1000)); }
        Run calibrated() { to(2.6); s.startCalib(Math.round(now * 1000)); to(24); return this; }
    }
    /** A session that starts with a remembered set-up, one strap turned about its limb (deg; -1 = upside down); its set-up begins at 2.6. */
    static Run memory(String kept, int dev, double deg, double[][] poses) { Run r = new Run(person(poses), null); r.turnDev = dev; if (dev >= 0) r.turn = deg < 0 ? ax(180, 0, 1, 0) : ax(deg, 0, 0, 1); r.s.remember(kept); r.to(2.6); r.s.startCalib(Math.round(r.now * 1000)); return r; }
    static double[] nums(String j, String key) { int i = j.indexOf("\"" + key + "\":[") + key.length() + 4; String[] p = j.substring(i, j.indexOf(']', i)).split(","); double[] r = new double[p.length]; for (int k = 0; k < r.length; k++) r[k] = Double.parseDouble(p[k]); return r; }
    /** Where the lower end of a part points on the page: { left, up, forward }. */
    static double[] down(double[] q) { return BodyPose.rot(q, new double[] { 0, -1, 0 }); }

    public static void main(String[] x) throws Exception {
        T.suite("BodySolver1520Test");
        Run r = new Run(person(new double[][] { { 26, 90, 90, 0, 0, 0, 0 }, { 32, 170, 0, 0, 0, 0, 0 }, { 38, 0, 0, 0, 0, 0, 0 }, { 44, 10, 20, 5, 80, 0, 0 }, { 50, 0, 0, 0, 0, 25, 0 }, { 56, 60, 60, 40, 5, 0, 0 }, { 66, 0, 0, 0, 0, 0, 0 }, { 72, 20, 20, 88, -88, 0, 0 } }), null);
        T.ok("nothing before the first device", r.json() == null && r.s.calib().startsWith("stand"));
        r.calibrated();
        T.ok("ready after a stand and a walk: " + r.said, r.s.calib().equals("ready") && r.s.calibrated()); T.ok("it said what to do", r.said.toString().contains("keep still") && r.said.toString().contains("walk"));
        BodySolver.Snap s = r.snap(); T.ok("all four live", s.have[0] && s.have[1] && s.have[2] && s.have[3]); T.near("the picture's moment is behind now", r.s.delayS(), r.now - s.tMs / 1000.0, .01); T.ok("delay in its range: " + r.s.delayS(), r.s.delayS() >= 1.5 && r.s.delayS() <= 2.7);
        T.near("standing: left forearm hangs", 0, s.angles[2], 2.5); T.near("right forearm hangs", 0, s.angles[3], 2.5); T.near("shin upright", 0, s.angles[4], 2.5); T.near("chest upright", 0, s.angles[0], 1.5);
        r.to(31); s = r.snap(); T.near("left forearm level", 90, s.angles[2], 3); T.near("right forearm level", 90, s.angles[3], 3); T.near("it points ahead, a little inward (left)", -30, s.angles[7], 12); T.near("and right", 30, s.angles[8], 12);
        String j = r.json(); double[] h = down(nums(j, "forearm_L")); T.ok("page: the left hand is in front of the elbow, level", h[2] > .7 && Math.abs(h[1]) < .08); T.ok("arms up is not sitting", j.contains("\"label\":\"Standing\""));
        r.to(37); s = r.snap(); T.near("left arm up", 170, s.angles[2], 4); T.near("right arm down again", 0, s.angles[3], 3); r.to(43); s = r.snap(); T.near("return to the start", 0, s.angles[2], 2.5);
        r.to(49); s = r.snap(); T.near("bent forward", 80, s.angles[0], 2); j = r.json(); h = BodyPose.rot(nums(j, "chest"), new double[] { 0, 1, 0 }); T.ok("page: the head goes forward and down", h[2] > .9 && h[1] < .3); T.ok("label", j.contains("Bending forward")); T.ok("the knees never bend backwards", kneeOk(j));
        r.to(55); s = r.snap(); T.near("leaning to his left", 25, s.angles[1], 2); h = BodyPose.rot(nums(r.json(), "chest"), new double[] { 0, 1, 0 }); T.ok("page: the head goes to his left (x)", h[0] > .3);
        r.to(65); j = r.json(); T.ok("sitting", j.contains("\"label\":\"Sitting\"")); T.near("seat height", .5, nums(j, "root")[1], .06); T.ok("thigh level", Math.abs(down(nums(j, "thigh_L"))[1]) < .25);
        r.to(71); T.ok("standing again", r.json().contains("\"label\":\"Standing\"")); T.near("full height", .92, nums(r.json(), "root")[1], .04);
        r.to(78); s = r.snap(); j = r.json(); T.near("on his back", -88, s.angles[0], 3); T.ok("label", j.contains("Lying on your back")); T.ok("page: chest and shin flat, low down", Math.abs(BodyPose.rot(nums(j, "chest"), new double[] { 0, 1, 0 })[1]) < .15 && Math.abs(down(nums(j, "shin_L"))[1]) < .2 && nums(j, "root")[1] < .25);
        h = BodyPose.rot(nums(j, "chest"), new double[] { 0, 1, 0 }); double[] sh = down(nums(j, "shin_L")); T.ok("head one way, feet the other", h[0] * sh[0] + h[2] * sh[2] < -.7);
        T.ok("no jumps in the drawn arm: " + r.maxStep, r.maxStep < 20);
        for (String k : new String[] { "chest", "pelvis", "forearm_L", "forearm_R", "shin_L", "thigh_L", "thigh_R", "shin_R" }) { double[] q = nums(j, k); T.near(k + " is a unit quaternion", 1, Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]), .001); }
        T.ok("one object, no NaN", j.startsWith("{\"joints\":{") && j.endsWith("\"}") && !j.contains("NaN") && j.contains("\"hr\":null")); r.s.hr(61); T.ok("heart rate", new Run(r.mv, null).json() == null); r.now += .04; T.ok("heart rate shown", r.json().contains("\"hr\":61"));

        // refusals
        r = new Run(new Move() { @Override public double[] at(double t) { double[] w = walk(t); double k = mix(t, 6, 7); w[2] = 25 * Math.sin(2 * Math.PI * t / 1.1) - 25; return blend(STAND, w, k); } }, null); r.calibrated(); r.to(30); T.ok("marching on the spot is refused: " + r.s.calib(), !r.s.calibrated() && r.said.toString().contains("marching"));
        r = new Run(new Move() { @Override public double[] at(double t) { double[] w = walk(t); double k = mix(t, 6, 7), u = 1 - mix(t, 5.7, 6.6); double[] o = blend(STAND, w, k); o[1] += 60 * u; return o; } }, null); r.calibrated(); T.ok("a bent arm during the stand is refused: " + r.said, !r.s.calibrated() && r.said.toString().contains("not yet: right arm"));
        r = new Run(new Move() { @Override public double[] at(double t) { double[] w = walk(t); w[0] = 0; return blend(STAND, w, mix(t, 6, 7)); } }, null); r.calibrated(); r.to(29); T.ok("a still arm: asked for, then taken as a strap normally sits, and said so: " + r.said, r.s.calibrated() && r.said.toString().contains("let the left arm swing") && r.said.toString().contains("The left arm did not swing much") && !r.s.mounts().contains("A,") && r.s.mounts().contains("B,"));
        r = new Run(new Move() { @Override public double[] at(double t) { return walk(t); } }, null); r.calibrated(); T.ok("never still: it asks and names the devices", r.s.calib().startsWith("stand: keep still"));

        // a messy link, a clock jump, a silent strap
        double[][] later = { { 26, 0, 90, 0, 0, 0, 0 }, { 50, 0, 20, 0, 0, 0, 0 } };
        r = new Run(person(later), null); r.messy = true; r.calibrated(); T.ok("ready with late, repeated and lost frames: " + r.said, r.s.calib().equals("ready")); r.to(33); T.near("the pose is right all the same", 90, r.snap().angles[3], 5); T.ok("no jump: " + r.maxStep, r.maxStep < 25);
        r = new Run(person(later), null); r.jumpAt = 30; r.jump = 3600; r.calibrated(); r.to(37); T.near("the strap's clock was set an hour on: the pose goes on", 90, r.snap().angles[3], 4); T.ok("no jump: " + r.maxStep, r.maxStep < 20); T.ok("still live", r.snap().have[1]);
        r = new Run(person(later), null); r.jumpAt = 30; r.jump = -40; r.calibrated(); r.to(37); T.ok("and back: still live", r.snap().have[1]); T.near("pose", 90, r.snap().angles[3], 4);
        r = new Run(person(later), null); r.off = "B"; r.offFrom = 30; r.offTo = 42; r.calibrated(); r.to(29); T.ok("live", r.snap().have[1]); r.to(38); s = r.snap(); j = r.json();
        T.ok("silent: not live, no number", !s.have[1] && Double.isNaN(s.angles[3]) && Double.isNaN(s.move[1])); T.ok("the page is told", j.contains("Not live: right wrist") && j.contains("\"live\":\"ACH\"")); T.ok("the arm rests, it does not stay in the air as if live", down(nums(j, "forearm_R"))[1] < -.8);
        r.to(48); s = r.snap(); T.ok("back again without a new calibration", s.have[1]); T.near("right pose", 90, s.angles[3], 5); T.ok("no jump: " + r.maxStep, r.maxStep < 20);
        r = new Run(person(later), null); r.off = "H"; r.offFrom = 0; r.offTo = 1e9; r.calibrated(); T.ok("without the belt it works too", r.s.calib().equals("ready") && !r.snap().have[3] && Double.isNaN(r.snap().angles[0]));
        r = new Run(person(later), null); r.off = "C"; r.offFrom = 0; r.offTo = 1e9; r.calibrated(); r.to(33); T.ok("without the ankle strap: " + r.said, r.s.calib().equals("ready") && !r.snap().have[2]); T.near("the tilt of the arm is still right", 90, r.snap().angles[3], 4);
        r = new Run(person(later), null); r.calibrated(); r.s.startCalib(Math.round(r.now * 1000)); r.to(25); T.ok("a new calibration keeps the old one meanwhile", r.s.calibrated() && r.json() != null && r.s.calib().startsWith("stand"));
        T.ok("nonsense in: nothing happens", quiet());

        // the remembered set-up
        r = new Run(person(later), null); T.eq("nothing learned, nothing to keep", "", r.s.mounts()); r.calibrated(); String kept = r.s.mounts(); T.ok("a walk is kept: " + kept, kept.matches("mount1;A(,-?[01]\\.\\d{6}){4};B(,-?[01]\\.\\d{6}){4};C(,-?[01]\\.\\d{6}){4}") && r.s.learned() > 0 && !r.s.fromMemory());
        BodySolver k = new BodySolver(null); k.remember(kept); T.eq("and read back", kept, k.mounts()); for (String bad : new String[] { null, "", "mount1;", "mount1", "mount2" + kept.substring(6), kept + ";", kept + ";C,1,0,0,0", kept.replace(";B,", ";Q,"), kept.replace(";B,", ";A,"), kept.replace(";B,", ";B,1"), kept.replace(";B,", ";B,NaN,"), kept.substring(0, kept.length() - 9), kept.replaceFirst("A,[^;]*", "A,1.000000,1.000000,0.000000,0.000000") }) { k.remember(kept); k.remember(bad); T.eq("bad text = none: " + bad, "", k.mounts()); }
        r = memory(kept, -1, 0, later); r.to(2.6 + 4.5); T.ok("ready after the stand, no walk: " + r.said, r.s.calib().equals("ready") && r.s.fromMemory() && r.now - 1000 < 7.7); r.to(33); s = r.snap(); T.near("the right pose", 90, s.angles[3], 4); T.near("pointing ahead", 30, s.angles[8], 15); T.eq("the walk later agrees: nothing said", "ready", r.said.get(r.said.size() - 1)); T.eq("nor learned", 0, r.s.learned());
        r = memory(kept, -1, 0, later); r.s.startCalib(Math.round(r.now * 1000), true); r.to(6); T.ok("set up from new asks for the walk: " + r.said, r.s.calib().startsWith("walk: ") && r.s.calib().contains("more seconds, arms loose")); r.to(24); T.ok("and is a walked one", r.s.calib().equals("ready") && !r.s.fromMemory());
        for (int dv = 0; dv < 3; dv++) {      // turned about the limb: the stand cannot see it, the first walk does
            r = memory(kept, dv, 60, later); r.to(8); T.ok("turned by 60 about the limb: ready at the stand", r.s.fromMemory()); r.maxStep = 0; r.to(24); T.ok("the walk shows it: " + r.said.get(r.said.size() - 1), r.said.toString().contains("ready: The " + (dv == 0 ? "left wrist" : dv == 1 ? "right wrist" : "left ankle") + " strap was turned")); T.ok("no jump: " + r.maxStep, r.maxStep < 20); T.ok("kept anew", !kept.equals(r.s.mounts()) && r.s.learned() == 1); r.to(33); T.near("the pose is right", 90, r.snap().angles[3], 5);
        }
        r = memory(kept, 0, 10, later); r.to(24); T.eq("10 degrees: left as it is", 0, r.s.learned());
        r = memory(kept, 1, -1, later); r.to(6); T.ok("upside down: refused at the stand and named: " + r.s.calib(), r.s.calib().startsWith("walk: ") && r.s.calib().contains("The right wrist sits differently than last time.")); r.to(24); T.ok("only that one is learned", r.s.calib().equals("ready") && r.s.learned() == 1 && !r.s.fromMemory()); T.eq("the others stay", kept.substring(0, kept.indexOf(";B")), r.s.mounts().substring(0, kept.indexOf(";B"))); r.to(33); T.near("pose", 90, r.snap().angles[3], 5);
        r = new Run(new Move() { @Override public double[] at(double t) { return blend(STAND, walk(t), t < 6 ? 0 : t % 9 < 5 ? 1 : 0); } }, null); r.calibrated(); T.ok("walking in pieces of 5 s: " + r.said, r.s.calib().startsWith("ready") || r.s.calib().contains("more second")); r.to(34); T.ok("is enough", r.s.calibrated());

        // the numbers to tune
        BodyTune t = new BodyTune(); T.eq("defaults read back", t.toString(), BodyTune.parse(t.toString()).toString()); t.headDeg[1] = 12.5; t.lagS[2] = .05; t.mount[0] = ax(5, 1, 0, 0); BodyTune u = BodyTune.parse(t.toString()); T.near("heading", 12.5, u.headDeg[1], 1e-9); T.near("lag", .05, u.lagS[2], 1e-9); T.near("turn", t.mount[0][1], u.mount[0][1], 1e-5);
        T.eq("nonsense = defaults", new BodyTune().toString(), BodyTune.parse("body1;A,9,1,0,0,0,0;B,0,0,1,0,0,0;Q;C,0,1,0,0,0,200").toString()); T.eq("null = defaults", new BodyTune().toString(), BodyTune.parse(null).toString());
        t = new BodyTune(); t.mount[1] = ax(-8, 0, 1, 0); r = new Run(person(later), t); r.calibrated(); r.to(33); T.near("a tuned turn of 8 degrees moves the arm by 8", 98, r.snap().angles[3], 3.5);
        String src = T.text("app/src/main/java/com/noop/mgecg/BodySolver.java") + T.text("app/src/main/java/com/noop/mgecg/BodyPose.java") + T.text("app/src/main/java/com/noop/mgecg/BodySetup.java") + T.text("app/src/main/java/com/noop/mgecg/BodyChest.java"); T.ok("pure Java: no Android in it", !src.contains("import android"));
        System.exit(T.done());
    }
    static boolean kneeOk(String j) { for (String s : new String[] { "L", "R" }) { double[] a = down(nums(j, "thigh_" + s)), b = down(nums(j, "shin_" + s)); if (Math.atan2(a[2], -a[1]) < Math.atan2(b[2], -b[1]) - .02) return false; } return true; }
    static boolean quiet() { BodySolver s = new BodySolver(new BodyTune()); s.strap("A", new byte[3], 1); s.strap("Z", new byte[1244], 1); s.strap(null, null, 1); s.chest(new byte[] { 2 }, 1); s.chest(null, 1); s.strap("A", new byte[1244], 5000); s.startCalib(6000); for (int i = 0; i < 100; i++) if (s.frameJson(6000 + 40 * i) != null) return false; return s.snap(11000) != null; }
}
