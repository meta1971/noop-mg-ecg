package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) propose(.., wear): only the worn devices.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) the correction turns the right way (compose); it needs the same error after two set-ups; what can not be corrected is said (sideways, direction, the shin).
// FILE VERSION 0.153.0 (24 Dec 2026): (MOVETEST) NEW. Small corrections of how a device sits on the limb and where a forearm points, learned from known poses only, and proposed only when they help on poses they were not learned from. Pure Java.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A strap that sits a few degrees off shows the same small turn in EVERY pose; a person who does not hold a pose exactly shows a different error in each. So a correction needs two kinds of pose that show the same error, is worked out
 * on every second hold and tested on the others, and it must show in the same way after two separate set-ups: a strap that slipped once is put right by the next set-up, a correction for it would then be an error of its own. Repeated movements alone never tune anything; only the arms-hanging rests between them are used (a known pose).
 */
final class MoveTuner {
    private MoveTuner() {}
    /** Limits, fixed on the first real session and checked on the second: largest and smallest correction, least gain on the unseen half (degrees and share), how closely the two halves, and the two kinds of pose, must agree. */
    static final double MOST = 15, LEAST = 3.0, GAIN = 1.0, LEFT = 0.8, AGREE = 4, APART = 6, LEAST_AIM = 6, GAIN_AIM = 3, SIDE = 5;
    static final int EACH = 4;                                                    // holds of each kind of pose

    static final class Change {
        final int dev; boolean adopt; double turnDeg, aimDeg, before = Double.NaN, after = Double.NaN, aimBefore = Double.NaN, aimAfter = Double.NaN; double[] turn = { 1, 0, 0, 0 }; String why = "", side = "", aimWhy = "";
        Change(int dev) { this.dev = dev; }
    }
    /** What to change: per device (A, B, C, H) a turn and a heading. Use it: mount[i] = compose(mount[i], of[i].turn); headDeg[i] += of[i].aimDeg (+ = towards his left). */
    static final class Proposal { final Change[] of = new Change[4]; boolean any() { for (Change c : of) if (c.adopt) return true; return false; }
        String line() { StringBuilder b = new StringBuilder(); for (Change c : of) if (c.adopt) b.append(b.length() > 0 ? " " : "").append(cap(MoveScore.DEV[c.dev])).append(c.turnDeg != 0 ? ": turn it by " + MoveScore.deg(c.turnDeg) + ". On poses kept aside the error should go from " + MoveScore.deg(c.before) + " to " + MoveScore.deg(c.after) + "." : "").append(c.aimDeg != 0 ? (c.turnDeg != 0 ? " D" : ": d") + "irection moved by " + MoveScore.deg(Math.abs(c.aimDeg)) + "." : ""); return b.length() == 0 ? "No change: nothing would make the 3D body clearly better." : b.toString(); }
    }
    private static String cap(String s) { return s.substring(0, 1).toUpperCase(Locale.US) + s.substring(1); }

    /** results = finished tests made with the tune that is in use now (others are left out by their tune text); mount = the turns in use, heading = the direction offsets in use MINUS the start values, per device; null = none. */
    static Proposal propose(List<MoveScore.Result> results, String tune, double[][] mount, double[] heading) { return propose(results, tune, mount, heading, "ABCH"); }
    /** wear = the devices worn now: nothing is proposed or said for any other. */
    static Proposal propose(List<MoveScore.Result> results, String tune, double[][] mount, double[] heading, String wear) {
        List<List<MoveScore.Obs>> by = new ArrayList<>(); for (int d = 0; d < 4; d++) by.add(new ArrayList<MoveScore.Obs>());
        for (MoveScore.Result r : results) if (r.tune.equals(tune)) for (MoveScore.Obs o : r.obs) { o.setup = r.setup; by.get(o.dev).add(o); }
        Proposal p = new Proposal(); for (int d = 0; d < 4; d++) p.of[d] = wear.indexOf("ABCH".charAt(d)) < 0 ? new Change(d) : one(d, by.get(d), mount == null ? null : mount[d], heading == null ? 0 : heading[d]); return p;
    }

    /** "Arms straight up" is scored but never used here: few shoulders reach it, so its error says more about the shoulder than about the strap. */
    private static final String[][] KIND = { { "hang" }, { "level", "table" } };
    private static boolean is(MoveScore.Obs o, int k) { return o.pose.equals(KIND[k][0]) || o.pose.equals(KIND[k][KIND[k].length - 1]); }
    /** The holds of kind k; part 0 = every second one from the first (to learn), 1 = the others (to test), -1 = all; su 0 = any set-up. */
    private static List<MoveScore.Obs> of(List<MoveScore.Obs> s, int k, int part, long su) { List<MoveScore.Obs> l = new ArrayList<>(); int i = 0; for (MoveScore.Obs o : s) if (is(o, k) && (su == 0 || o.setup == su)) { if (part < 0 || i % 2 == part) l.add(o); i++; } return l; }

    static Change one(int dev, List<MoveScore.Obs> all, double[] now, double aimNow) {
        Change c = new Change(dev); List<MoveScore.Obs> s = new ArrayList<>(); for (MoveScore.Obs o : all) if (o.dev == dev && o.setup > 0) s.add(o); s.sort((x, y) -> Long.compare(x.ms, y.ms));
        if (dev == 2) { double m = 0; int n = 0; for (MoveScore.Obs o : s) if (is(o, 0)) { m += angle(o.up, UP); n++; } if (n >= EACH && m / n >= SIDE) c.why = "off by " + MoveScore.deg(m / n) + " when upright. The shin has no second known pose, so it is not corrected"; return c; }
        // the set-ups with both kinds of pose, the newest two of them count
        java.util.TreeSet<Long> ids = new java.util.TreeSet<>(); for (MoveScore.Obs o : s) ids.add(o.setup); List<Long> su = new ArrayList<>(); int most = 0;
        for (long i : ids) { int h = of(s, 0, -1, i).size(), v = of(s, 1, -1, i).size(); if (h >= EACH / 2 && v >= EACH / 2) su.add(i); most = Math.max(most, Math.min(h, v)); }
        if (dev == 3 && of(s, 1, -1, 0).isEmpty()) return c;      // he has not bent for it: nothing to say
        if (su.isEmpty() || su.size() == 1 && most < (dev == 3 ? 3 : EACH)) { c.why = dev == 3 ? "standing and bent until level are both needed, " + EACH + " holds each" : "arms level and arms hanging are both needed, " + EACH + " holds each"; return c; }
        while (su.size() > 2) su.remove(0); boolean two = su.size() == 2; List<MoveScore.Obs> u = new ArrayList<>(); for (MoveScore.Obs o : s) if (su.contains(o.setup)) u.add(o); s = u;
        aim(c, s, su, aimNow);
        // the side of the limb that faces up when it is level: only a tilt towards that side shows in both kinds of pose
        double ex = 0, ez = 0; List<MoveScore.Obs> lv = of(s, 1, -1, 0); for (MoveScore.Obs o : lv) { ex += o.up[0] / lv.size(); ez += o.up[2] / lv.size(); } double l = Math.hypot(ex, ez); if (l < 0.7) { c.why = keep(c, "no change: the hands were turned differently from hold to hold"); return c; }
        double[] e = { ex / l, 0, ez / l }, w = { ez / l, 0, -ex / l }; double sd = MoveScore.mean(tilt(of(s, 0, -1, 0), w, true)); if (Math.abs(sd) >= SIDE) c.side = MoveScore.deg(Math.abs(sd)) + " sideways when " + (dev == 3 ? "he stands" : "the arm hangs") + ". The other pose can not show that, so it is not corrected";
        double[] h = tilt(of(s, 0, 0, 0), e, true), v = tilt(of(s, 1, 0, 0), e, false), h2 = tilt(of(s, 0, 1, 0), e, true), v2 = tilt(of(s, 1, 1, 0), e, false); double mh = MoveScore.mean(h), mv = MoveScore.mean(v), th = (mh + mv) / 2, th2 = (MoveScore.mean(h2) + MoveScore.mean(v2)) / 2, size = Math.abs(th);
        double[] by = new double[su.size()]; double worst = 0; for (int i = 0; i < by.length; i++) { by[i] = (MoveScore.mean(tilt(of(s, 0, -1, su.get(i)), e, true)) + MoveScore.mean(tilt(of(s, 1, -1, su.get(i)), e, false))) / 2; worst = Math.max(worst, Math.abs(by[i])); }
        c.before = rms(h2, v2, 0); c.after = rms(h2, v2, th); double q = Math.toRadians(th); double[] turn = arc(new double[] { Math.sin(q) * e[0], Math.cos(q), Math.sin(q) * e[2] }, UP); double total = size(compose(now == null ? new double[] { 1, 0, 0, 0 } : now, turn));
        String no = null;
        if (worst < LEAST) no = c.side.isEmpty() && c.aimWhy.isEmpty() && c.aimDeg == 0 ? "no change: already within " + MoveScore.deg(Math.ceil(LEAST)) : "tilt within " + MoveScore.deg(Math.ceil(LEAST));
        else if (two && (Math.abs(by[0] - by[1]) > AGREE || by[0] * by[1] <= 0)) no = "no change: the last two set-ups do not show the same error (" + MoveScore.deg(by[0]) + " and " + MoveScore.deg(by[1]) + "), so it is how the device sat that time. A new set-up takes that out by itself";
        else if (size > MOST || Math.abs(th2) > MOST) no = "off by " + MoveScore.deg(size) + ", more than a correction may do: put the device on again and set up again";
        else if (size < LEAST) no = "no change: already within " + MoveScore.deg(Math.ceil(LEAST));
        else if (Math.abs(mh - mv) > Math.max(APART, 0.6 * size) || Math.min(mh * th, mv * th) < 0.5 * th * th) no = "no change: the two kinds of pose do not show the same error, so it is how " + (dev == 3 ? "he stood or bent" : "the arm was held") + ", not the device";
        else if (Math.abs(th - th2) > AGREE) no = "no change: the two halves of the holds do not agree";
        else if (!two) no = "off by " + MoveScore.deg(size) + " in this set-up" + AGAIN;
        else if (!(c.before - c.after >= GAIN && c.after <= LEFT * c.before)) no = "no change: the held-back poses do not get clearly better";
        else if (total > MOST) no = "no change: with the corrections before it, more than " + MoveScore.deg(MOST);
        if (no != null) { c.why = keep(c, no); return c; }
        c.turn = turn; c.turnDeg = size; c.adopt = true; c.why = "better on the poses it was not learned from"; return c;
    }
    private static String keep(Change c, String why) { return c.adopt ? c.why : why; }
    private static final String AGAIN = ". Set up again and hold both poses once more: only an error that comes back is corrected";

    /** Both arms straight out in front: the hands point where the chest points. */
    private static void aim(Change c, List<MoveScore.Obs> s, List<Long> su, double now) {
        if (c.dev > 1) return; double[] x = aims(of(s, 1, 0, 0)), y = aims(of(s, 1, 1, 0)); if (x.length < 2 || y.length < 2) return;
        double m = MoveScore.mean(x), m2 = MoveScore.mean(y), e0 = 0, e1 = 0; for (double v : y) { e0 += v * v / y.length; e1 += (v - m) * (v - m) / y.length; } e0 = Math.sqrt(e0); e1 = Math.sqrt(e1); c.aimBefore = e0; c.aimAfter = e1;
        double all = MoveScore.mean(aims(of(s, 1, -1, 0))); String off = "the hand points " + MoveScore.deg(Math.abs(all)) + " too far to the " + (all > 0 ? "left" : "right"); double[] by = new double[su.size()]; double worst = 0; for (int i = 0; i < by.length; i++) { double[] z = aims(of(s, 1, -1, su.get(i))); if (z.length == 0) return; by[i] = MoveScore.mean(z); worst = Math.max(worst, Math.abs(by[i])); }
        if (worst < LEAST_AIM) return;
        if (by.length == 2 && (Math.abs(by[0] - by[1]) > AGREE || by[0] * by[1] <= 0)) { c.aimWhy = "the hand's direction was not the same after the last two set-ups, so it is not corrected"; return; }
        if (Math.abs(m) > MOST || Math.abs(now - m) > MOST) { c.aimWhy = off + ", more than a correction may do"; return; }
        if (by.length < 2) { c.aimWhy = off + " in this set-up" + AGAIN; return; }
        if (Math.abs(m) < LEAST_AIM || Math.abs(m - m2) > AGREE || e0 - e1 < GAIN_AIM || e1 > 0.6 * e0) { c.aimWhy = off + ", not steadily enough to be corrected"; return; }
        c.aimDeg = -m; c.adopt = true; c.why = "better on the poses it was not learned from";
    }
    private static double[] aims(List<MoveScore.Obs> l) { double[] r = new double[l.size()]; int n = 0; for (MoveScore.Obs o : l) if (o.aim == o.aim) r[n++] = o.aim; return java.util.Arrays.copyOf(r, n); }

    // ------------------------------------------------------------------ the fit
    private static final double[] UP = { 0, 1, 0 };
    /** For each hold: by how many degrees the limb's real long axis leans towards side e of the limb frame in use. Hanging: the axis is along up. Level: it is square to up. */
    private static double[] tilt(List<MoveScore.Obs> l, double[] e, boolean hang) { double[] r = new double[l.size()]; int i = 0; for (MoveScore.Obs o : l) r[i++] = hang ? Math.toDegrees(Math.atan2(dot(o.up, e), o.up[1])) : -Math.toDegrees(Math.asin(clip(o.up[1]))); return r; }
    /** What is left (root mean square, degrees) after a correction by th; both kinds of pose count the same. */
    private static double rms(double[] h, double[] v, double th) { double a = 0, b = 0; for (double x : h) a += (x - th) * (x - th) / h.length; for (double x : v) b += (x - th) * (x - th) / v.length; return Math.sqrt((a + b) / 2); }
    private static double clip(double x) { return Math.max(-1, Math.min(1, x)); }
    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double angle(double[] a, double[] b) { return Math.toDegrees(Math.acos(clip(dot(a, b)))); }
    static double size(double[] q) { return 2 * Math.toDegrees(Math.acos(Math.min(1, Math.abs(q[0])))); }
    static double[] mul(double[] p, double[] q) { return new double[] { p[0] * q[0] - p[1] * q[1] - p[2] * q[2] - p[3] * q[3], p[0] * q[1] + p[1] * q[0] + p[2] * q[3] - p[3] * q[2], p[0] * q[2] - p[1] * q[3] + p[2] * q[0] + p[3] * q[1], p[0] * q[3] + p[1] * q[2] - p[2] * q[1] + p[3] * q[0] }; }
    /** The shortest turn from a to b, both in page limb axes (x left, y up, z forward), written in the solver's limb axes (x forward, y left, z up). */
    static double[] arc(double[] a, double[] b) {
        double cx = a[1] * b[2] - a[2] * b[1], cy = a[2] * b[0] - a[0] * b[2], cz = a[0] * b[1] - a[1] * b[0], w = 1 + dot(a, b), n = Math.sqrt(w * w + cx * cx + cy * cy + cz * cz);
        return new double[] { w / n, cz / n, cx / n, cy / n };
    }
    /** The new mount turn. BodySolver turns a limb by the INVERSE of its mount turn: a vector goes device, inverse of the turn in use, correction; so the new one is the turn in use times the inverse of the correction. */
    static double[] compose(double[] inUse, double[] correction) { double[] q = mul(inUse, new double[] { correction[0], -correction[1], -correction[2], -correction[3] }); double n = 0; for (double x : q) n += x * x; n = Math.sqrt(n) * (q[0] < 0 ? -1 : 1); for (int i = 0; i < 4; i++) q[i] /= n; return q; }

    // ------------------------------------------------------------------ every version is kept
    /** One tuning that was in use. Number 0 = the start values. Going back adds a new line, it never removes one. */
    static final class Version { int id; long ms; String tune = "", why = "";
        String json() { return "{\"v\":1,\"id\":" + id + ",\"ms\":" + ms + ",\"why\":" + MoveScore.quote(why) + ",\"tune\":" + MoveScore.quote(tune) + "}"; }
        static Version parse(String s) { try { java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{\"v\":1,\"id\":(\\d+),\"ms\":(\\d+),\"why\":\"([^\"\\\\]*)\",\"tune\":\"([^\"\\\\]*)\"\\}").matcher(s); if (!m.matches()) return null; Version v = new Version(); v.id = Integer.parseInt(m.group(1)); v.ms = Long.parseLong(m.group(2)); v.why = m.group(3); v.tune = m.group(4); return v; } catch (RuntimeException e) { return null; } }
    }
    static Version next(List<Version> old, long ms, String tune, String why) { Version v = new Version(); for (Version o : old) v.id = Math.max(v.id, o.id + 1); v.ms = ms; v.tune = tune.replace("\"", "").replace("\\", ""); v.why = why.replace("\"", "").replace("\\", ""); return v; }
}
