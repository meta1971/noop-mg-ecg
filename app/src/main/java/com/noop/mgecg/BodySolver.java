package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) works with any set of devices (wear): without the ankle strap no walk is asked for, a wrist strap is taken as remembered or as normally worn and his next walk checks it; labels say only what the worn devices know.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) tune(): new numbers while it runs; 'On your feet' unless the ankle has been still for 0.8 s (it said 'Standing' on the stairs).
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYCORE) NEW. The live 3D body: the straps' motion frames (left wrist A, right wrist B, left ankle C) and the chest belt's acceleration (H) in, one picture of the body out.
// Pure Java, no Android classes, sends nothing. MEASURED: chest lean, both forearms, left shin. WORKED OUT from body rules: pelvis, thighs, right leg, the path on the floor. There is no compass: directions drift,
// and are pulled back only by what a body can do (arms swing the way he walks, a forearm cannot point behind him).
// The picture runs behind him (BodyPose.delay): every device's data must have arrived before a moment is drawn. A device that sends nothing for 3 s is no longer live: its limb goes to a resting pose and says so.
// Inside: x forward, y left, z up. The page gets x left, y up, z forward (the same turn of the axes for every quaternion). Not safe for several threads: every public method is synchronized.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class BodySolver {
    static final int A = 0, B = 1, C = 2, H = 3;
    static final double LIVE_S = 3.0, HOLE_S = 0.3, BLEND_S = 0.5, STAND_S = 3.0, WALK_S = 10.0, TAU_FEW = 1.5, SHANK = 0.42, THIGH = 0.42, FOOT = 0.08;
    private static final int CAP = 400; private static final double STEP = 0.02;      // 8 s of orientations, 50 a second

    /** The same moment as numbers. angles (degrees): 0 chest forward lean, 1 chest lean to his left, 2 left / 3 right forearm from hanging, 4 left shin from upright, 5 left / 6 right forearm twist about its own length
     *  since the calibration, 7 left / 8 right forearm heading against the body's front (+ = to his left; only from 30 to 150 degrees up). move: how much each device moves (g). NaN = not known. */
    static final class Snap { long tMs; final double[] angles = new double[9]; final double[] move = new double[4]; final boolean[] have = new boolean[4]; }

    // ------------------------------------------------------------------ one strap
    private static final class Dev {
        final BodyPose.Filter f = new BodyPose.Filter(); final BodyPose.Clock clock = new BodyPose.Clock();
        final double[] t = new double[CAP]; final double[][] q = new double[CAP][], g = new double[CAP][3]; final double[] mv = new double[CAP]; int head, size;
        double shift, lastStamp = Double.NaN, lastRx = Double.NaN, lastT = Double.NaN, mvLp; BodyPose.Mount m; double[] mq;      // mq = sensor to limb, tuned
        double delta, twist = Double.NaN, off = Double.NaN;      // delta = the drifting direction of this strap's own earth frame
        // calibration, 50 a second: time, acceleration, rate without offset, orientation
        final List<double[]> cal = new ArrayList<double[]>();

        void frame(byte[] b, double rx, boolean calib) {
            BodyPose.Frame r = BodyPose.parse(b); if (r == null) return;
            if (lastStamp != lastStamp) shift = 0;
            else {
                double ds = r.stamp - lastStamp, dr = rx - lastRx;
                if (Math.abs(ds) < 0.02) return;                                      // the same frame again
                if ((ds < -2.5 || ds > 2.5) && Math.abs(ds - dr) > 2.0) { shift += dr - ds; clock.clear(); }      // the strap's clock was set: go on without a jump
                else if (ds < 0) return;                                             // an old frame, late
            }
            lastStamp = r.stamp; lastRx = rx;
            for (int i = 0; i < r.n; i++) {
                double x = r.t[i] + shift; if (!f.add(x, r.a[i], r.g[i], r.gOk[i])) continue;
                mvLp += 0.05 * (Math.abs(BodyPose.norm(r.a[i]) - 1) - mvLp);
                if (size > 0 && x - lastT < STEP - 0.004) continue;
                double[] w = new double[3]; if (r.gOk[i]) for (int c = 0; c < 3; c++) w[c] = r.g[i][c] - f.bias[c];
                t[head] = x; q[head] = f.quat(); g[head] = w; mv[head] = mvLp; lastT = x;
                if (calib) { cal.add(new double[] { x, r.a[i][0], r.a[i][1], r.a[i][2], r.g[i][0], r.g[i][1], r.g[i][2], q[head][0], q[head][1], q[head][2], q[head][3], r.gOk[i] ? 1 : 0 }); if (cal.size() > 4500) cal.subList(0, 1000).clear(); }
                head = (head + 1) % CAP; if (size < CAP) size++;
            }
            clock.add(rx, r.stamp + shift);
        }
        int idx(int i) { return (head - size + i + 2 * CAP) % CAP; }
        /** The newest stored sample at or before own second x, -1 = none. */
        int find(double x) { int lo = 0, hi = size; while (lo < hi) { int m = (lo + hi) >>> 1; if (t[idx(m)] <= x) lo = m + 1; else hi = m; } return lo - 1; }
        /** Orientation at own second x; hole[0] = seconds without data around it (the newest one is held). null = nothing yet. */
        double[] at(double x, double[] hole) {
            if (size == 0) return null; int i = find(x);
            if (i < 0) { hole[0] = t[idx(0)] - x; return q[idx(0)]; }
            if (i == size - 1) { hole[0] = x - t[idx(i)]; return q[idx(i)]; }
            double a = t[idx(i)], b = t[idx(i + 1)]; hole[0] = b - a;
            return b - a > HOLE_S ? q[idx(i)] : BodyPose.slerp(q[idx(i)], q[idx(i + 1)], (x - a) / (b - a));
        }
        double offset(double dt) { double o = clock.offset(); if (off != off || Math.abs(o - off) > 1.0) off = o; else off += Math.max(-0.05 * dt, Math.min(0.05 * dt, o - off)); return off; }
    }

    private BodyTune tune; private final Dev[] d = { new Dev(), new Dev(), new Dev() }; private final BodyChest chest = new BodyChest();
    private int hr; private double hrAt = -1e9;

    // calibration
    private static final int NONE = 0, STAND = 1, WALK = 2, READY = 3; private int phase = NONE; private boolean everReady; private double calChecked, standAgain; private String why = "";
    private final double[][] ups = new double[3][]; private double[][] chestFrame;

    // picture state
    private double lastTp = Double.NaN, lastNow = Double.NaN, delay = 1.5, chestOff = Double.NaN, psi, sit, lie, plank, act, still, stepT = 1.1, lastPeak = Double.NaN, floor, lieFor, sitFor, upFor;
    private double[] rc = { 1, 0, 0, 0 }, lieDir = { -1, 0, 0 }; private final double[][] shown = new double[4][]; private final double[] mix = { 1, 1, 1, 1 }; private final boolean[] was = new boolean[4]; private final double[] holeWas = new double[4], glide = { BLEND_S, BLEND_S, BLEND_S, BLEND_S };
    private final double[] shin = new double[64]; private int shinN; private final double[] rootXY = new double[2]; private double rootZ = 0.94; private double[] footWas; private int stance; private boolean sideKnown;
    private String json; private Snap snap; private boolean prevC;

    BodySolver(BodyTune t) { tune = t == null ? new BodyTune() : t; for (int i = 0; i < 4; i++) shown[i] = new double[] { 1, 0, 0, 0 }; }

    // ------------------------------------------------------------------ what comes in
    private static int dev(String l) { return l == null || l.length() != 1 ? -1 : "ABC".indexOf(l); }
    private final boolean[] worn = { true, true, true, true };
    /** The devices he wears, e.g. "A", "AH"; before startCalib. Frames of any other device are not used at all: its part rests. Nothing readable = all four. */
    synchronized void wear(String letters) { boolean any = false; for (int i = 0; i < 4; i++) any |= letters != null && letters.indexOf("ABCH".charAt(i)) >= 0; for (int i = 0; i < 4; i++) worn[i] = !any || letters.indexOf("ABCH".charAt(i)) >= 0; }
    synchronized void strap(String letter, byte[] r21, long rxMs) { int i = dev(letter); if (i >= 0 && worn[i] && r21 != null) d[i].frame(r21, rxMs / 1000.0, phase == STAND || phase == WALK || phase == READY && (open(A) || open(B) || open(C))); }
    synchronized void chest(byte[] acc, long rxMs) { if (acc != null && worn[H]) chest.add(acc, rxMs / 1000.0); }
    synchronized void hr(int bpm) { if (bpm >= 25 && bpm <= 240) { hr = bpm; hrAt = lastNow == lastNow ? lastNow : 0; } }

    // ------------------------------------------------------------------ calibration: stand still 3 s; then walk 10 s, but only for a strap that is not remembered or sits differently
    synchronized void startCalib(long nowMs) { startCalib(nowMs, false); }
    /** fresh = nothing remembered is used: every strap is learned from the walk. */
    synchronized void startCalib(long nowMs, boolean fresh) { phase = STAND; calChecked = 0; standAgain = 0; why = ""; for (int i = 0; i < 3; i++) { d[i].cal.clear(); again[i] = fresh; } }

    /** The straps' mountings learned from real walks, one line of text ("" = none), and back. A line that cannot be read counts as none. */
    synchronized String mounts() { return BodySetup.line(rem); }
    synchronized void remember(String line) { BodyPose.Mount[] m = BodySetup.parse(line); System.arraycopy(m, 0, rem, 0, 3); }
    /** Goes up by one each time a walk has taught a strap: mounts() is worth keeping again. */
    synchronized int learned() { return taught; }
    /** True while the set-up in use came from the remembered one (no walk). */
    synchronized boolean fromMemory() { return fromMem; }

    /** "stand: ...", "walk: ..." or "ready"; after the colon: what is still missing, in plain words; after "ready: " what a later walk has shown. A calibration that fails keeps the last good one of this session. */
    synchronized String calib() {
        if (phase == READY) return why.isEmpty() ? "ready" : "ready: " + why; if (phase == NONE) return "stand: not started";
        return (phase == STAND ? "stand: " : "walk: ") + why;
    }
    /** True once a calibration of this session was good (it stays in use while a new one runs). */
    synchronized boolean calibrated() { return everReady; }

    private boolean live(int i, double now) { double rx = i == H ? chest.lastRx() : d[i].lastRx; return rx == rx && now - rx < LIVE_S; }
    private static final String[] NAME = { "left wrist", "right wrist", "left ankle", "chest belt" };
    private final BodyPose.Mount[] rem = new BodyPose.Mount[3], cand = new BodyPose.Mount[3]; private final boolean[] again = new boolean[3], need = new boolean[3]; private final int[] checked = new int[3]; private boolean fromMem; private double walkSeen, noteTill; private int tries, taught; private String ask = "";

    private void calibStep(double now) {
        if (now - calChecked < 0.25) return; calChecked = now;
        if (phase == READY) { if (noteTill > 0 && now > noteTill) { noteTill = 0; why = ""; } later(now); return; } if (phase == NONE) return;
        if (phase == STAND) {
            if (now < standAgain) return;      // time to read why
            StringBuilder mv = new StringBuilder(); double[][] u = new double[3][]; double[] sp = new double[1], c = null; int n = 0; boolean ok = true;
            for (int i = 0; i < 3; i++) {
                if (!live(i, now)) continue; n++; Dev x = d[i]; double e = x.lastT; int k = 0; double[] s = new double[6], s2 = new double[6];
                for (int j = x.cal.size() - 1; j >= 0 && x.cal.get(j)[0] > e - STAND_S; j--) { double[] r = x.cal.get(j); if (r[11] == 0) continue; k++; for (int q = 0; q < 6; q++) { s[q] += r[1 + q]; s2[q] += r[1 + q] * r[1 + q]; } }
                if (k < 140 || !x.f.biasKnown) { ok = false; continue; }
                double va = 0, vg = 0; for (int q = 0; q < 3; q++) { va += Math.max(0, s2[q] / k - s[q] * s[q] / k / k); vg += Math.max(0, s2[3 + q] / k - s[3 + q] * s[3 + q] / k / k); }
                if (Math.sqrt(va) > 0.05 || Math.sqrt(vg) > 8) { ok = false; mv.append(mv.length() > 0 ? ", " : "").append(NAME[i]); continue; }
                u[i] = new double[] { s[0] / k, s[1] / k, s[2] / k };
            }
            if (live(H, now)) { n++; c = chest.at(chest.newest() - 1.5, 1.5, sp); if (c == null || sp[0] > 0.04) { if (c != null) mv.append(mv.length() > 0 ? ", " : "").append(NAME[H]); ok = false; } else if (BodyChest.frameOf(c) == null) { why = "stand upright: the chest belt is lying over or turned"; return; } }
            if (n == 0) { why = "no device is sending yet"; return; }
            if (!ok) { why = mv.length() > 0 ? "keep still (moving: " + mv + ")" : "keep still for 3 seconds"; return; }
            for (int i = 0; i < 3; i++) if (u[i] != null && !BodySetup.hangs(i, u[i])) mv.append(mv.length() > 0 ? " and " : "").append(i == C ? "left leg" : i == A ? "left arm" : "right arm");
            if (mv.length() > 0) { why = "arms straight down, legs straight (not yet: " + mv + ")"; return; }
            chestFrame = c == null ? null : BodyChest.frameOf(c); boolean walk = false; StringBuilder df = new StringBuilder();
            for (int i = 0; i < 3; i++) {      // as remembered? Gravity shows a strap that is upside down or tipped (and an arm that does not hang)
                ups[i] = u[i]; cand[i] = null; need[i] = false; if (u[i] == null) continue;
                if (!again[i] && rem[i] != null && BodySetup.deg(u[i], BodySetup.upOf(rem[i])) <= BodySetup.STAND_DEG[i]) cand[i] = BodySetup.tilted(rem[i], u[i]);
                else { need[i] = walk = true; if (!again[i] && rem[i] != null) df.append(df.length() > 0 ? " and " : "").append(NAME[i]); }
            }
            if (!walk) { fromMem = u[A] != null || u[B] != null || u[C] != null; take(null, 0); return; }      // all as last time (or the belt alone): no walk
            if (u[C] == null) {      // no ankle strap: no walk is asked for. A wrist strap is taken as remembered, or as it normally sits; his next walk checks it by itself (later)
                StringBuilder us = new StringBuilder(); for (int i = 0; i < 2; i++) if (need[i]) { cand[i] = BodySetup.usual(i, u[i]); need[i] = false; again[i] = false; us.append(us.length() > 0 ? " and " : "").append(NAME[i]); }
                fromMem = false; take(null, 0); why = (ask(df) + " The " + us + (us.indexOf(" and ") > 0 ? " straps are" : " strap is") + " taken as normally worn. A walk with loose arms makes the direction surer.").trim(); noteTill = now + 20; return;
            }
            ask = ask(df); walkSeen = 0; tries = 0;
            phase = WALK; for (Dev x : d) x.cal.clear(); why = "10 more seconds, arms loose" + (ask.isEmpty() ? "" : ". " + ask); return;
        }
        // the walk: whole seconds in which the ankle swings (without an ankle strap: a wrist), pieces within the last minute added together
        if (!live(C, now)) { phase = STAND; for (Dev x : d) x.cal.clear(); why = "the ankle strap does not send any more: stand still again"; standAgain = now + 3; return; }
        final int lead = C; if (ups[lead] == null) { phase = STAND; why = "a device came back: stand still again"; return; }
        List<double[]> l = d[lead].cal; if (l.size() < 50) return; List<double[]> sec = BodySetup.walking(l, d[lead].f.bias, lead == C ? 60 : 25, d[lead].lastT - BodySetup.KEEP_S); int w = sec.size();
        if (w < WALK_S) { int m = (int) WALK_S - w; why = m + (m == 1 ? " more second" : " more seconds") + ", arms loose" + (ask.isEmpty() ? "" : ". " + ask); return; }
        if (sec.get(w - 1)[1] <= walkSeen) return; walkSeen = sec.get(w - 1)[1];      // nothing new
        double shiftL = d[lead].clock.offset(); String[] bad = { null }; List<double[]> leg = lead == C ? BodySetup.swing(d[C].cal) : null;
        for (int o = 0; o < 3; o++) {      // the ankle first: the arms are read against it. A strap that is good stays good while the others go on
            int i = o == 0 ? C : o == 1 ? A : B; if (!need[i] || cand[i] != null || !live(i, now)) continue; if (i != C && lead == C && cand[C] == null) break; double sh = shiftL - d[i].clock.offset();
            BodyPose.Mount m = BodySetup.learn(i, ups[i], d[i].cal, i == C ? leg : BodySetup.swing(d[i].cal), sec, sh, leg == null ? null : d[C].cal, leg, leg == null ? null : cand[C], bad); if (m == null) continue;
            if (i != C && BodySetup.deg(BodySetup.mean(d[i].cal, sec, sh), ups[i]) > 32) { phase = STAND; for (Dev x : d) x.cal.clear(); why = "the " + (i == A ? "left" : "right") + " arm did not hang down while you stood: stand still again, both arms down"; standAgain = now + 6; return; }      // it would tilt every later picture
            cand[i] = m; if (i == C || m.corr > 0) { rem[i] = m; again[i] = false; taught++; }      // kept at once: a stand that has to be done again does not ask for it twice
        }
        StringBuilder g = new StringBuilder(); boolean wait = false; if (cand[C] != null && leg != null) { List<double[]> t = sec.subList(w - (int) WALK_S, w); double[][] p = BodySetup.pick(leg, t, 0); if (p != null && BodySetup.forward(p, d[C].cal, t, BodySetup.upOf(cand[C]), cand[C].left)) tries++; }
        for (int i = 2; i >= 0; i--) if (need[i] && cand[i] == null && live(i, now)) { if (i == C || lead != C || cand[C] == null || tries < 5) wait = true; else { cand[i] = BodySetup.usual(i, ups[i]); g.insert(0, (i == A ? "left" : "right") + (g.length() > 0 ? " and " : "")); } }      // short steps indoors: some arms hardly swing. After 4 more seconds the strap is taken as it normally sits; the next good walk puts it right
        if (wait) { for (int i = 0; i < 2; i++) if (cand[i] != null && cand[i].corr == 0.01) cand[i] = null; why = (bad[0] == null ? "arms loose" : bad[0]) + " (keep walking)"; return; }
        fromMem = false; take(sec, shiftL); if (g.length() > 0) { why = "The " + g + (g.indexOf(" and ") > 0 ? " arms" : " arm") + " did not swing much: taken as a strap normally sits. The next longer walk checks it."; noteTill = now + 20; }
    }
    /** Good: into use, and find the direction each strap calls 'forward': from the walk (sec), or from the stand when there was none. */
    private void take(List<double[]> sec, double shiftL) {
        for (int i = 0; i < 3; i++) if (cand[i] != null) { d[i].m = cand[i]; mount(i); checked[i] = sec != null && need[i] && cand[i].clean ? 2 : 0; }
        if (chestFrame != null) chest.frame = chestFrame;
        if (sec == null) { for (int i = 0; i < 3; i++) if (cand[i] != null) d[i].delta = meanYaw(d[i], d[i].lastT - STAND_S, d[i].lastT, null, 0); }
        else { double[] last = sec.get(sec.size() - 1); if (cand[C] != null) {
            d[C].delta = meanYaw(d[C], last[0] - 1, last[1], null, 0); for (int i = 0; i < 2; i++) if (cand[i] != null) d[i].delta = d[C].delta + meanYaw(d[i], sec.get(0)[0] + shiftL - d[i].clock.offset(), last[1] + shiftL - d[i].clock.offset(), d[C], d[i].clock.offset() - shiftL);
        } else for (int i = 0; i < 2; i++) if (cand[i] != null) d[i].delta = meanYaw(d[i], last[0] - 5, last[1], null, 0); }
        psi = 0; rc = new double[] { 1, 0, 0, 0 }; rootXY[0] = rootXY[1] = 0; footWas = null; behind[0] = behind[1] = 0; done();
    }
    private void done() { phase = READY; everReady = true; why = ""; noteTill = 0; walkSeen = 0; walkOf[0] = walkOf[1] = 0; for (int i = 0; i < 4; i++) mix[i] = 0; for (Dev x : d) { x.cal.clear(); x.twist = Double.NaN; } }
    /** Other numbers while it runs: the learned mountings, the directions and the set-up stay; the limbs glide to the new place. The remembered mountings never hold a tuning, so nothing is counted twice at the next set-up. */
    synchronized void tune(BodyTune t) {
        if (t == null) return; tune = t;
        for (int i = 0; i < 4; i++) { mix[i] = 0; if (i == H || d[i].m == null) continue; Dev x = d[i]; double[] was = x.mq; mount(i); if (x.size == 0) continue; double[] q = x.q[x.idx(x.size - 1)], a = BodyPose.mul(q, BodyPose.conj(was)), b = BodyPose.mul(q, BodyPose.conj(x.mq)); if (Math.abs(ax(a, 1)[2]) < 0.7 && Math.abs(ax(b, 1)[2]) < 0.7) x.delta += BodyPose.wrap(yaw(b) - yaw(a)); }
    }
    private void mount(int i) { d[i].mq = BodyPose.unit(BodyPose.mul(BodyPose.conj(tune.mount[i]), d[i].m.q)); }

    /** After the set-up, quietly: a strap turned about the limb looks the same at a stand, but its swing axis in the first good walk is another one. Then it is learned again from that walk, without a jump, and he is told. */
    private void later(double now) {
        if (!live(C, now) || d[C].m == null) { if (!live(C, now)) alone(now); return; } boolean open = false; for (int i = 0; i < 3; i++) open |= open(i); if (!open) return;
        if (d[C].cal.size() < 500) return; List<double[]> sec = BodySetup.walking(d[C].cal, d[C].f.bias, 60, d[C].lastT - BodySetup.KEEP_S); int w = sec.size(); if (w < WALK_S || sec.get(w - 1)[1] <= walkSeen) return; walkSeen = sec.get(w - 1)[1];
        List<double[]> leg = BodySetup.swing(d[C].cal); String[] no = { null }; StringBuilder b = new StringBuilder(); double off = d[C].clock.offset();
        for (int o = 0; o < 3; o++) {
            int i = o == 0 ? C : o == 1 ? A : B; if (!open(i) || !live(i, now)) continue; Dev x = d[i];
            BodyPose.Mount m = BodySetup.learn(i, BodySetup.upOf(x.m), x.cal, i == C ? leg : BodySetup.swing(x.cal), sec, off - x.clock.offset(), d[C].cal, leg, d[C].m, no); if (m == null || !m.clean && checked[i] == 1) continue;
            if (x.m.corr == 0.01 || BodySetup.deg(m.left, x.m.left) > BodySetup.TURN_DEG[m.clean ? 0 : 1][i]) {
                boolean guess = x.m.corr == 0.01; swap(i, m); if (!guess) b.append(b.length() > 0 ? " and " : "").append(NAME[i]);
            }
            if (d[i].m == m) { rem[i] = m; taught++; } checked[i] = m.clean ? 2 : 1;
        }
        if (b.length() > 0) { why = "The " + b + (b.indexOf(" and ") > 0 ? " straps were" : " strap was") + " turned since the last set-up. Learned again from your walk."; noteTill = now + 20; }
    }
    /** The same without an ankle strap: the axis a loose arm swings about in a walk. Which of its two ends is his left it can not tell: the end nearer to the one in use is taken (raised() finds a strap worn the other way round). */
    private void alone(double now) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 2; i++) {
            if (!open(i) || !live(i, now) || d[i].cal.size() < 500) continue; Dev x = d[i]; double end = x.cal.get(x.cal.size() - 1)[0]; if (end - walkOf[i] < 1) continue; walkOf[i] = end;
            BodyPose.Mount m = BodySetup.alone(i, x.m, x.cal, x.f.bias); if (m == null || !m.clean && checked[i] == 1) continue;
            boolean guess = x.m.corr == 0.01; if (BodySetup.deg(m.left, x.m.left) > ALONE_DEG[m.clean ? 0 : 1]) { swap(i, m); if (!guess) b.append(b.length() > 0 ? " and " : "").append(NAME[i]); rem[i] = m; taught++; } checked[i] = m.clean ? 2 : 1;
        }
        if (b.length() > 0) { why = "The " + b + (b.indexOf(" and ") > 0 ? " straps sit" : " strap sits") + " differently than it was taken. Learned again from your walk."; noteTill = now + 20; }
    }
    /** Such a walk finds the axis to about 6 degrees (his two sessions), the usual way of wearing was within 1: only a clearly other axis is taken over. */
    private static final double[] ALONE_DEG = { 14, 28 };
    private final double[] walkOf = new double[2]; private final int[] behind = new int[2]; private final double[] hung = { -1e9, -1e9 }; private final boolean[] up = new boolean[2];
    /** Another mounting for a strap that runs, without a jump: the limb glides, the direction it had stays. */
    private void swap(int i, BodyPose.Mount m) {
        Dev x = d[i]; double s = 0, c = 0; double[] was = x.mq; x.m = m; mount(i);
        for (int j = x.cal.size() - 1; j >= 0 && j > x.cal.size() - 500; j--) { double[] r = x.cal.get(j), q = { r[7], r[8], r[9], r[10] }; double y = yaw(BodyPose.mul(q, BodyPose.conj(x.mq))) - yaw(BodyPose.mul(q, BodyPose.conj(was))); s += Math.sin(y); c += Math.cos(y); }
        x.delta += Math.atan2(s, c); x.twist = Double.NaN; mix[i] = 0;
    }
    /** Without an ankle strap: an arm that goes up straight from hanging goes up in front of him. Three times behind him = the strap sits the other way round. az = where the hand points, 0 = ahead. */
    private void raised(int i, double t, double az, double tp) {
        if (t < 35) { hung[i] = tp; up[i] = false; return; } if (t < 60 || up[i]) return; up[i] = true; if (tp - hung[i] > 1.5) return;
        double g = Math.abs(az); if (g > Math.toRadians(120)) behind[i]++; else if (g < Math.toRadians(80)) behind[i] = Math.max(-3, behind[i] - 1);
        if (behind[i] < 3) return; behind[i] = 0; BodyPose.flip(d[i].m); mount(i); d[i].delta += Math.PI; d[i].twist = Double.NaN; mix[i] = 0; checked[i] = 0; rem[i] = d[i].m; taught++; why = "The " + NAME[i] + " strap sits the other way round: turned in the picture."; noteTill = lastNow + 20;
    }
    private static String ask(StringBuilder df) { return df.length() == 0 ? "" : "The " + df + (df.indexOf(" and ") > 0 ? " sit" : " sits") + " differently than last time."; }
    /** Not yet compared with long even steps */
    private boolean open(int i) { return worn[i] && d[i].m != null && checked[i] < 2; }
    private static double[] near(List<double[]> l, double t) { return BodySetup.near(l, t); }
    /** The mean direction of a limb's left axis over [a, b] (own seconds), against another strap's when given (its own second = ours + sh). */
    private double meanYaw(Dev x, double a, double b, Dev against, double sh) {
        double s = 0, c = 0;
        for (double[] r : x.cal) { if (r[0] < a || r[0] > b) continue; double y = yaw(BodyPose.mul(new double[] { r[7], r[8], r[9], r[10] }, BodyPose.conj(x.mq))); if (against != null) { double[] o = near(against.cal, r[0] + sh); if (o == null) continue; y -= yaw(BodyPose.mul(new double[] { o[7], o[8], o[9], o[10] }, BodyPose.conj(against.mq))); } s += Math.sin(y); c += Math.cos(y); }
        return Math.atan2(s, c);
    }

    // ------------------------------------------------------------------ helpers on limb-to-earth quaternions
    private static double[] ax(double[] q, int i) { double w = q[0], x = q[1], y = q[2], z = q[3]; return i == 0 ? new double[] { 1 - 2 * (y * y + z * z), 2 * (x * y + w * z), 2 * (x * z - w * y) } : i == 1 ? new double[] { 2 * (x * y - w * z), 1 - 2 * (x * x + z * z), 2 * (y * z + w * x) } : new double[] { 2 * (x * z + w * y), 2 * (y * z - w * x), 1 - 2 * (x * x + y * y) }; }
    /** The direction round the vertical, read from the left axis (it stays level when a limb swings forward). */
    private static double yaw(double[] q) { double[] l = ax(q, 1); return Math.atan2(-l[0], l[1]); }
    private static double[] rz(double a) { return new double[] { Math.cos(a / 2), 0, 0, Math.sin(a / 2) }; }
    /** A turn about the left axis that brings the lower end of a hanging limb forward by a. */
    private static double[] fwd(double a) { return new double[] { Math.cos(a / 2), 0, -Math.sin(a / 2), 0 }; }
    private static double ss(double a, double b, double x) { double k = Math.max(0, Math.min(1, (x - a) / (b - a))); return k * k * (3 - 2 * k); }
    private static double ease(double x, double to, double tau, double dt) { return x + (to - x) * (1 - Math.exp(-dt / tau)); }
    private static double clip(double x, double a, double b) { return Math.max(a, Math.min(b, x)); }
    /** A limb whose upper end looks along up, its left side as near to left as it can. */
    private static double[] along(double[] up, double[] left) {
        double[] z = BodyPose.unit(up); double k = BodyPose.dot(left, z); double[] y = { left[0] - k * z[0], left[1] - k * z[1], left[2] - k * z[2] }; if (BodyPose.norm(y) < 1e-3) y = BodyPose.cross(z, new double[] { 1, 0.01, 0 }); y = BodyPose.unit(y);
        return BodyPose.conj(BodyPose.fromRows(BodyPose.cross(y, z), y, z));
    }

    // ------------------------------------------------------------------ one step of the picture
    /** From a towards b, at most rad (the short way). */
    private static double[] near(double[] a, double[] b, double rad) { if (a == null) return BodyPose.unit(b); double c = Math.abs(a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3]), an = 2 * Math.acos(Math.min(1, c)); return an <= rad ? BodyPose.unit(b) : BodyPose.slerp(a, b, rad / an); }
    private double[] pel, thL, thR, shR; private String label = "", status = "";

    private void step(long nowMs) {
        double now = nowMs / 1000.0; if (lastNow == now && snap != null) return;
        double dtN = lastNow == lastNow ? clip(now - lastNow, 0, 0.5) : 0; lastNow = now; calibStep(now);
        double need = 0; boolean any = false;
        for (int i = 0; i < 3; i++) if (live(i, now)) { need = Math.max(need, 1.17 - tune.lagS[i] + d[i].clock.late(1)); any = true; } if (live(H, now)) { need = Math.max(need, 1.44 + 0.25 - tune.lagS[H] + chest.clock.late(0.8)); any = true; }
        if (!any) need = delay; double wd = BodyPose.delay(delay, need, dtN); delay = lastTp != lastTp ? wd : Math.min(wd, delay + 0.5 * dtN);      // while it grows the picture runs at half speed, it never goes back
        double tp = now - delay; if (lastTp == lastTp && tp < lastTp) tp = lastTp; double dt = lastTp == lastTp ? clip(tp - lastTp, 0, 0.2) : 0.04; lastTp = tp;

        double[][] q = new double[3][]; double[] own = new double[3]; boolean[] have = new boolean[4]; double[] hole = new double[1]; Snap s = new Snap(); s.tMs = Math.round(tp * 1000); java.util.Arrays.fill(s.move, Double.NaN);
        for (int i = 0; i < 3; i++) {
            Dev x = d[i]; if (x.size == 0) continue; own[i] = tp - tune.lagS[i] - x.offset(dtN); double[] v = x.at(own[i], hole);
            have[i] = x.mq != null && hole[0] < LIVE_S && now - x.lastRx < LIVE_S + 1; int k = Math.max(0, x.find(own[i])); s.move[i] = have[i] ? x.mv[x.idx(k)] : Double.NaN;
            if (have[i]) q[i] = BodyPose.unit(BodyPose.mul(v, BodyPose.conj(x.mq))); if (!have[i]) s.move[i] = Double.NaN;
            if (have[i] && (!was[i] || holeWas[i] > HOLE_S && hole[0] <= HOLE_S)) { mix[i] = 0; glide[i] = BLEND_S; } else if (have[i] && holeWas[i] > 0.05 && hole[0] < holeWas[i] - 0.04 && mix[i] >= 1) { mix[i] = 0; glide[i] = 0.25; } holeWas[i] = hole[0];      // a frame came late and the limb stood still for a moment: it catches up smoothly
        }
        double[] w = null; double[] sp = new double[1]; s.move[H] = Double.NaN;
        if (chest.newest() == chest.newest()) {
            double o = chest.clock.offset(); chestOff = chestOff != chestOff || Math.abs(o - chestOff) > 1 ? o : chestOff + clip(o - chestOff, -0.05 * dtN, 0.05 * dtN); double e = tp - tune.lagS[H] - chestOff, h = Math.max(0, e - chest.newest());
            have[H] = chest.frame != null && h < LIVE_S && now - chest.lastRx() < LIVE_S + 1; if (have[H]) { e = Math.min(e, chest.newest() - 0.02); w = chest.up(e); if (w == null) { w = lastW; if (w == null) have[H] = false; } chest.at(e, 0.3, sp); s.move[H] = sp[0]; double[] tm = tune.mount[H]; if (have[H] && tm[0] < 0.9999999) w = BodyPose.rot(BodyPose.conj(tm), w); }
            if (have[H] && (!was[H] || holeWas[H] > HOLE_S && h <= HOLE_S)) mix[H] = 0; holeWas[H] = h;
        }
        lastW = w != null ? w : lastW; if (w == null) w = new double[] { 0, 0, 1 };

        // the ankle: walking, still, which way he faces
        double tilt = 0, sh = 0, turn = 0, up2 = 0; int nn = 0;
        if (have[C]) {
            Dev x = d[C]; double pk = 0, pt = 0;
            for (int i = Math.max(0, x.find(own[C] - 0.6)); i < x.size; i++) { int j = x.idx(i); if (x.t[j] > own[C] + 0.6) break; double r = BodyPose.dot(x.g[j], x.m.left); turn += r * r; up2 += BodyPose.dot(x.g[j], x.g[j]); nn++; if (-r > pk && Math.abs(x.t[j] - own[C]) < 0.35) { pk = -r; pt = x.t[j]; } }
            turn = Math.sqrt(turn / Math.max(1, nn)); up2 = Math.sqrt(up2 / Math.max(1, nn)); act = ease(act, floor == 0 && w[2] > 0.4 && turn > 45 && turn > 0.75 * up2 ? 1 : 0, 0.25, dt); still = up2 < 12 ? still + dt : 0;
            if (pk > 90 && Math.abs(pt - own[C]) < 0.03 && !(pt - lastPeak < 0.6)) { double p = pt - lastPeak; if (p < 2.0) stepT = ease(stepT, clip(p, 0.7, 1.8), 1, 0.7); lastPeak = pt; }
            tilt = Math.toDegrees(Math.acos(clip(ax(q[C], 2)[2], -1, 1)));
        } else { act = ease(act, 0, 0.25, dt); still += dt; }
        boolean level = have[C] && Math.abs(ax(q[C], 1)[2]) < 0.5;

        // lying, face down, seated
        double lean = Math.toDegrees(Math.atan2(-w[0], w[2])); boolean back = w[0] > 0.6, side = Math.abs(w[1]) > 0.62, front = w[0] < -0.62 && have[C] && tilt > 50 && act < 0.5;
        lieFor = (back || side) && have[H] ? lieFor + dt : 0; double lt = lieFor > 0.25 ? 1 : 0; lie = ease(lie, lt, 0.3, dt); plank = ease(plank, front && lt == 0 ? 1 : 0, 0.25, dt); if (lt > 0 || front) floor = 1;
        double fa = have[A] ? tiltOf(q[A]) : Double.NaN, fb = have[B] ? tiltOf(q[B]) : Double.NaN; boolean upr = w[2] > 0.6;
        boolean lap = fa > 50 && fb > 50 && tilt > 9, legs = tilt > 28; sitFor = have[C] && upr && still > 0.6 && (legs || lap) ? sitFor + dt : 0;
        if (sitFor > 0.4) sitOn = true; if (act > 0.6 || !have[C] || tilt < 14 && !(fa > 45 && fb > 45) && upr || lt > 0 || front) sitOn = false; upFor = floor > 0 && upr && lt == 0 && !front && tilt < 22 ? upFor + dt : 0; if (upFor > 0.4) floor = 0;      // up from the floor: the shin upright under him
        if (floor > 0 && upr && lt == 0 && tilt > 28) sitOn = true;
        sit = ease(sit, sitOn ? 1 : 0, 0.3, dt);
        if (level && lt == 0 && !front) { double y = BodyPose.wrap(yaw(q[C]) - d[C].delta); if (sitOn || floor > 0 || tilt > 50 && act < 0.5) d[C].delta += BodyPose.wrap(y - psi) * (1 - Math.exp(-dt / 6)); else psi = BodyPose.wrap(psi + BodyPose.wrap(y - psi) * (1 - Math.exp(-dt / 0.25))); }

        if (have[C] && (lie > 0.7 || plank > 0.7) && tilt > 65) {      // flat on the floor: the shin points from the head to the feet
            double[] v = ax(BodyPose.mul(rz(-d[C].delta), q[C]), 2), h = ax(rc, 2); double hn = Math.hypot(h[0], h[1]); if (hn > 0.6) d[C].delta += BodyPose.wrap(Math.atan2(v[1], v[0]) - Math.atan2(h[1], h[0])) * (1 - Math.exp(-dt / 0.7)); }
        // chest: up is measured, the direction is the body's; lying down it keeps the direction it had, so rolling over does not spin him
        double[] ue = BodyPose.rot(rc, w); rc = BodyPose.unit(BodyPose.mul(BodyPose.arc(BodyPose.unit(ue), new double[] { 0, 0, 1 }), rc));
        if (lt == 0 && Math.abs(ax(rc, 1)[2]) < 0.7) rc = BodyPose.unit(BodyPose.mul(rz(BodyPose.wrap(psi - yaw(rc)) * (1 - Math.exp(-dt / 0.15))), rc));
        double[][] tgt = new double[4][]; tgt[H] = have[H] ? BodyPose.mul(rz(Math.toRadians(tune.headDeg[H])), rc) : rz(psi);
        double[] body = rz(psi), cf = ax(rc, 0), cl = ax(rc, 1), cu = ax(rc, 2);

        // forearms: hanging or swinging arms point where he walks; a forearm half way up cannot point behind him
        for (int i = 0; i < 2; i++) {
            if (!have[i]) { tgt[i] = BodyPose.mul(lie > 0.5 || plank > 0.5 ? rc : body, fwd(sit > 0.5 && have[C] && have[H] ? 1.2 : 0.15)); continue; }
            Dev x = d[i]; double t = i == A ? fa : fb, head = Math.toRadians(tune.headDeg[i]);
            if (upr && lt == 0 && t < 40 && tilt < 40) x.delta += BodyPose.wrap(yaw(q[i]) - x.delta - psi) * (1 - Math.exp(-dt / (act > 0.5 ? 5 : have[C] ? 10 : TAU_FEW)));
            // without the ankle nobody says which way he faces: a hanging arm does, and quickly (he turns round more often than his arm twists). The twist itself is read against a slow reference
            if (have[C] || x.twist != x.twist) x.twist = x.delta; else if (t < 40) x.twist += BodyPose.wrap(yaw(q[i]) - x.twist) * (1 - Math.exp(-dt / 10));
            double[] r = BodyPose.mul(rz(head - x.delta), q[i]);
            if (!have[C] && lt == 0) { double[] u = ax(r, 2); double was = x.delta; raised(i, t, BodyPose.wrap(Math.atan2(-u[1], -u[0]) - psi), lastTp); if (x.delta != was) { q[i] = BodyPose.unit(BodyPose.mul(x.at(own[i], hole), BodyPose.conj(x.mq))); r = BodyPose.mul(rz(head - x.delta), q[i]); } }
            if (upr && lt == 0 && t > 55 && t < 140) {
                double[] u = ax(r, 2); double az = BodyPose.wrap(Math.atan2(-u[1], -u[0]) - psi), in = i == A ? -1 : 1, lo = in < 0 ? -Math.toRadians(110) : -Math.toRadians(75), hi = in < 0 ? Math.toRadians(75) : Math.toRadians(110), over = az > hi ? az - hi : az < lo ? az - lo : 0;
                if (over != 0) { x.delta += over * (1 - Math.exp(-dt / 0.4)); r = BodyPose.mul(rz(head - x.delta), q[i]); }
            }
            tgt[i] = r;
        }
        // left shin
        tgt[C] = have[C] ? BodyPose.mul(rz(Math.toRadians(tune.headDeg[C]) - d[C].delta), q[C]) : lie > 0.5 || plank > 0.5 ? rc : body;
        for (int i = 0; i < 4; i++) { mix[i] = Math.min(1, mix[i] + dt / glide[i]); if (was[i] != have[i] && !have[i]) { mix[i] = 0; glide[i] = BLEND_S; } double[] to = mix[i] >= 1 ? BodyPose.unit(tgt[i]) : BodyPose.slerp(shown[i], tgt[i], ss(0, 1, mix[i])); shown[i] = i == H || !have[i] ? near(shown[i], to, (i == H ? 9 : 5) * dt + 1e-4) : to; was[i] = have[i]; }

        // the legs, from the left shin and what a body can do. sh = the foot in front of the knee (rad, + = forward)
        double[] u = ax(shown[C], 2); sh = have[C] ? Math.atan2(-(u[0] * Math.cos(psi) + u[1] * Math.sin(psi)), u[2]) : 0; double lead = sh;
        if (have[C]) { double[] v = d[C].at(Math.min(own[C] + 0.12, d[C].lastT), hole), a = ax(BodyPose.mul(rz(-d[C].delta), BodyPose.mul(v, BodyPose.conj(d[C].mq))), 2); lead = Math.atan2(-(a[0] * Math.cos(psi) + a[1] * Math.sin(psi)), a[2]); }
        if (dt > 0) shin[shinN++ & 63] = sh; double fs = dt > 0 ? 1 / Math.max(0.02, avg = ease(avg, dt, 1, 0.1)) : 25; int half = (int) clip(Math.round(stepT / 2 * fs), 1, 60); double shB = shinN > 63 ? shin[(shinN - 1 - half) & 63] : 0, shBl = shinN > 63 ? shin[(shinN - 1 - Math.max(0, half - (int) (0.12 * fs))) & 63] : 0;
        double s0 = -sh, bend = Math.asin(clip((SHANK * Math.sin(clip(s0, -1.2, 1.4)) + 0.25 * Math.sin(Math.toRadians(clip(lean, 0, 100))) - 0.02) / THIGH, 0, 0.985)), both = ss(18, 38, lean);
        double tL = act * Math.max(0.5 * lead + 0.1, sh + 0.03) + (1 - act) * Math.max(bend, sh + 0.03), sR = act * shB + (1 - act) * both * sh, tR = act * Math.max(0.5 * shBl + 0.1, shB + 0.03) + (1 - act) * Math.max(both * bend, sR + 0.03);
        double seat = floor > 0 ? 1.35 : 1.45; double[] qL = BodyPose.mul(body, fwd(tL * (1 - sit) + seat * sit)), qR = BodyPose.mul(body, fwd(tR * (1 - sit) + seat * sit)), qS = BodyPose.slerp(BodyPose.mul(body, fwd(sR)), shown[C], Math.max(sit, Math.max(lie, plank)));
        double lp = Math.max(lie, floor > 0 && sit > 0.5 ? sit : 0);
        if (lp > 0.01) {      // on the floor or a bed: the knee is as high above the hip as above the foot
            double hx = -cu[0], hy = -cu[1], hn = Math.hypot(hx, hy); if (hn > 0.6 && lie > 0.5) lieDir = new double[] { hx / hn, hy / hn, 0 }; else if (lie < 0.5) lieDir = new double[] { Math.cos(psi), Math.sin(psi), 0 };
            double e = clip(u[2], 0, 0.95), h = Math.sqrt(1 - e * e); double[] th = along(new double[] { -lieDir[0] * h, -lieDir[1] * h, -e }, lie > 0.5 ? cl : ax(body, 1)); qL = BodyPose.slerp(qL, th, lp); qR = BodyPose.slerp(qR, th, lp);
        }
        if (plank > 0.01) { double[] p = BodyPose.slerp(rc, shown[C], 0.5); qL = BodyPose.slerp(qL, p, plank); qR = BodyPose.slerp(qR, p, plank); }
        double[] pv = BodyPose.slerp(body, rc, 0.55 + 0.45 * sit); pv = BodyPose.slerp(pv, rc, Math.max(lie, plank));
        double most = 7 * dt + 1e-4; thL = near(thL, qL, most); thR = near(thR, qR, most); shR = near(shR, qS, most * 1.5); pel = near(pel, pv, most);      // a worked-out part turns at most 400 degrees a second: no flips

        // height and path: the lower foot stands on the floor and does not slide
        double[] fl = foot(thL, shown[C], 1), fr = foot(thR, shR, -1); double low = Math.min(fl[2], fr[2]); int st = fl[2] < fr[2] - 0.01 ? 1 : fr[2] < fl[2] - 0.01 ? -1 : stance; double[] now2 = st == 1 ? fl : fr;
        if (footWas != null && st == stance && sit < 0.3 && lie < 0.3 && plank < 0.3) { double k = Math.min(1, act * 1.5); rootXY[0] -= k * clip(now2[0] - footWas[0], -0.12, 0.12); rootXY[1] -= k * clip(now2[1] - footWas[1], -0.12, 0.12); } stance = st; footWas = now2;
        double z = (FOOT - low) * (1 - sit) + (floor > 0 ? 0.13 : 0.5) * sit; z = z * (1 - lie) + (0.13 + 0.08 * w[1] * w[1]) * lie; z = z * (1 - plank) + (0.12 + 0.9 * Math.max(0, w[2])) * plank; if (lie < 0.5 && sit < 0.5) z = Math.max(z, 0.04 - low); rootZ = ease(rootZ, z, 0.08, dt);

        // numbers
        java.util.Arrays.fill(s.angles, Double.NaN); for (int i = 0; i < 4; i++) s.have[i] = have[i];
        if (have[H]) { s.angles[0] = lean; s.angles[1] = Math.toDegrees(Math.asin(clip(-w[1], -1, 1))); }
        for (int i = 0; i < 2; i++) if (have[i]) {
            double t = i == A ? fa : fb; s.angles[2 + i] = t; double[] r = BodyPose.mul(rz(Math.toRadians(tune.headDeg[i]) - d[i].delta - psi), q[i]); double[] tw = BodyPose.mul(rz(d[i].delta - (have[C] ? d[i].delta : d[i].twist)), r); s.angles[5 + i] = Math.toDegrees(BodyPose.wrap(2 * Math.atan2(tw[3], tw[0]))); if (t >= 150) s.angles[5 + i] = Double.NaN;
            double[] a = ax(r, 2); if (t > 30 && t < 150) s.angles[7 + i] = Math.toDegrees(Math.atan2(-a[1], -a[0]));
        }
        if (have[C]) s.angles[4] = tilt;
        boolean mv = false; for (int i = 0; i < 3; i++) if (have[i]) { Dev x = d[i]; double r2 = 0; int k = 0; for (int j = Math.max(0, x.find(own[i] - 0.4)); j < x.size; j++) { int y = x.idx(j); if (x.t[y] > own[i] + 0.4) break; r2 += BodyPose.dot(x.g[y], x.g[y]); k++; } mv |= k > 0 && Math.sqrt(r2 / k) > 15; } if (have[H] && s.move[H] > 0.04) mv = true; quiet = mv ? 0 : quiet + dt;
        label = !everReady ? "Not set up yet" : have[C] && have[H] ? full(w, lt, back, side, lean) : few(have, w, lt, back, side, lean, tilt);
        StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if (worn[i] && !have[i]) b.append(b.length() == 0 ? "Not live: " : ", ").append(NAME[i]); if (b.length() == 0) b.append(String.format(Locale.UK, "Live, about %.0f seconds behind you", Math.max(2, delay))); status = b.toString(); snap = s; json = null; liveNow = have;
    }
    private double quiet;
    /** Chest and ankle are there: the posture is known. */
    private String full(double[] w, double lt, boolean back, boolean side, double lean) { return lt > 0 && lie > 0.5 ? lying(w, back, side) : plank > 0.5 ? "Face down" : act > 0.6 ? "Walking" : sit > 0.5 ? "Sitting" : floor > 0 ? "On the floor" : lean > 35 ? "Bending forward" : still > 0.8 ? "Standing" : "On your feet"; }
    private static String lying(double[] w, boolean back, boolean side) { return back && !side ? "Lying on your back" : w[1] < 0 ? "Lying on your left side" : "Lying on your right side"; }
    /** Fewer devices: only what they can know. The chest knows lying and bending, the ankle walking; a wrist alone only whether it moves. */
    private String few(boolean[] have, double[] w, double lt, boolean back, boolean side, double lean, double tilt) {
        String m = quiet > 0.6 ? "Still" : "Moving"; if (!have[A] && !have[B] && !have[C] && !have[H]) return "";
        if (have[H]) return lt > 0 && lie > 0.5 ? lying(w, back, side) : lean > 70 ? "Chest down" : lean > 35 ? "Bending forward" : lean < -20 ? "Leaning back" : m;
        if (have[C]) return act > 0.6 ? "Walking" : tilt > 28 && quiet > 0.6 ? "Leg resting" : m;
        return m;
    }
    private boolean sitOn; private double avg = 0.04; private double[] lastW; private boolean[] liveNow = new boolean[4];
    private static double tiltOf(double[] q) { return Math.toDegrees(Math.acos(clip(ax(q, 2)[2], -1, 1))); }
    /** The ankle against the middle of the pelvis (side: 1 = left, -1 = right). */
    private double[] foot(double[] th, double[] shin, int side) { double[] l = ax(pel, 1), a = ax(th, 2), b = ax(shin, 2), r = new double[3]; for (int i = 0; i < 3; i++) r[i] = 0.092 * side * l[i] - THIGH * a[i] - SHANK * b[i]; return r; }

    // ------------------------------------------------------------------ what goes out
    /** One page frame, null before the first calibration of the session. Extra key 'live': the letters of the devices that are live now. */
    synchronized String frameJson(long nowMs) {
        step(nowMs); if (!everReady) return null; if (json != null) return json;
        StringBuilder b = new StringBuilder(700).append("{\"joints\":{"); put(b, "chest", shown[H]); b.append(','); put(b, "pelvis", pel); b.append(','); put(b, "forearm_L", shown[A]); b.append(','); put(b, "forearm_R", shown[B]); b.append(','); put(b, "shin_L", shown[C]);
        b.append(','); put(b, "thigh_L", thL); b.append(','); put(b, "thigh_R", thR); b.append(','); put(b, "shin_R", shR); b.append("},\"root\":["); num(b, rootXY[1]); b.append(','); num(b, rootZ); b.append(','); num(b, rootXY[0]); b.append("],\"contacts\":{");
        if (lie < 0.3 && plank < 0.3 && sit < 0.3) { boolean two = act < 0.5; b.append("\"foot_L\":").append(two && !(fwdFoot()) || stance == 1).append(",\"foot_R\":").append(two || stance == -1); }
        b.append("},\"hr\":").append(lastNow - hrAt < 15 && hr > 0 ? String.valueOf(hr) : "null").append(",\"label\":\"").append(label).append("\",\"status\":\"").append(status).append("\",\"live\":\""); for (int i = 0; i < 4; i++) if (liveNow[i]) b.append("ABCH".charAt(i)); return json = b.append("\"}").toString();
    }
    /** The left foot is off the floor (its ankle is well above the right one). */
    private boolean fwdFoot() { return foot(thL, shown[C], 1)[2] > foot(thR, shR, -1)[2] + 0.05; }
    /** The same moment as numbers for the tests; never null after the first device sent something. */
    synchronized Snap snap(long nowMs) { step(nowMs); return snap; }
    synchronized double delayS() { return delay; }

    private static void put(StringBuilder b, String k, double[] q) { b.append('"').append(k).append("\":["); num(b, q[0]); b.append(','); num(b, q[2]); b.append(','); num(b, q[3]); b.append(','); num(b, q[1]); b.append(']'); }      // x forward, y left, z up -> x left, y up, z forward
    /** Four decimals without String.format (25 frames a second). */
    private static void num(StringBuilder b, double v) { long n = Math.round((v == v ? v : 0) * 10000); if (n < 0) { b.append('-'); n = -n; } b.append(n / 10000).append('.'); long f = n % 10000; if (f < 1000) b.append('0'); if (f < 100) b.append('0'); if (f < 10) b.append('0'); b.append(f); }
}
