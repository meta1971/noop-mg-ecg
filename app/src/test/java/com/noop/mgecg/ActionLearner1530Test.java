package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) one action taught with one hand and then with the other.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLEARN) NEW. The action learner on made-up movement only: teaching, naming, saying nothing, changing sets of devices, a strap that goes silent, 'No' and 'it was the other one', marks from memory, the saved text.

import java.util.*;

public final class ActionLearner1530Test {
    private ActionLearner1530Test() {}
    static final long T0 = 1_800_000_000_000L;

    /** A made-up wearer. Each device has a tilt and a twist; frames go out once a second like the straps', the belt's every 1.44 s. */
    static final class Sim {
        final ActionLearner l; final List<ActionLearner.Guess> g = new ArrayList<>(); final double[] tilt = new double[4], twist = new double[4]; double face; long k, seen; String wear, silent = ""; final double[][][] buf = new double[3][100][6]; final int[][] h = new int[36][]; int hn; double[][] was = new double[4][]; final Random r;
        Sim(ActionLearner l, String wear, long seed) { this.l = l; this.wear = wear; r = new Random(seed); l.wear(wear); }
        double t() { return T0 / 1000.0 + k / 100.0; }
        void tick() {
            for (int i = 0; i < 4; i++) { double[] q = BodyPose.mul(BodyPose.axis(Math.toRadians(face), 1, 0, 0), BodyPose.mul(BodyPose.axis(Math.toRadians(tilt[i]), 0, 1, 0), BodyPose.axis(Math.toRadians(twist[i]), 1, 0, 0))), a = BodyPose.rot(BodyPose.conj(q), new double[] { 1, 0, 0 }), w = { 0, 0, 0 };
                if (was[i] != null) { double[] d = BodyPose.mul(BodyPose.conj(was[i]), q); double s = d[0] < 0 ? -200 : 200; for (int c = 0; c < 3; c++) w[c] = Math.toDegrees(s * d[1 + c]); } was[i] = q;
                if (i < 3) { double[] b = buf[i][(int) (k % 100)]; for (int c = 0; c < 3; c++) { b[c] = a[c] + 0.01 * r.nextGaussian(); b[3 + c] = w[c] + 0.4 + 0.5 * r.nextGaussian(); } } else if (k % 4 == 0) h[hn++] = new int[] { (int) (1000 * a[0]), (int) (1000 * a[1]), (int) (1000 * a[2]) }; }
            k++; long now = T0 + 10 * k + 300;
            if (k % 100 == 0) for (int i = 0; i < 3; i++) if (wear.indexOf("ABC".charAt(i)) >= 0 && silent.indexOf("ABC".charAt(i)) < 0) l.strap("" + "ABC".charAt(i), frame(T0 / 1000 + k / 100, buf[i]), now);
            if (hn == 36) { if (wear.contains("H") && !silent.contains("H")) l.chest(belt(h, 10_000_000L * k), 10_000_000L * k, now); hn = 0; }
            if (k % 20 == 0) { ActionLearner.Guess q = l.guess(now); if (q.name != null && q.fromMs != seen) { seen = q.fromMs; g.add(q); } }
        }
        void still(double s) { for (int i = 0; i < 100 * s; i++) tick(); }
        /** One movement of one arm: up by 'up' degrees, a twist by 'tw' on top, back; the other devices move a little. */
        long[] move(int arm, double up, double tw, double s, double lean) { long a = T0 + 10 * k; int n = (int) (100 * s); double b = tilt[arm], c = twist[arm]; for (int i = 0; i <= n; i++) { double x = (double) i / n, e = Math.min(1, Math.min(x, 1 - x) * 3), f = 0.5 - 0.5 * Math.cos(Math.PI * e); tilt[arm] = b + up * f; twist[arm] = c + tw * Math.sin(2 * Math.PI * x) * f; tilt[3] = lean * f; tilt[2] = 0.1 * lean * f; tick(); } tilt[arm] = b; twist[arm] = c; tilt[3] = tilt[2] = 0; return new long[] { a, T0 + 10 * k }; }
        void walk(double s, double turn) { double f0 = face; for (int i = 0; i < 100 * s; i++) { double w = Math.sin(2 * Math.PI * 0.9 * i / 100.0) * Math.min(1, Math.min(i, 100 * s - i) / 50.0); tilt[0] = 18 * w; tilt[1] = -18 * w; tilt[2] = -25 * w; face = f0 + turn * i / (100 * s); tick(); } tilt[0] = tilt[1] = tilt[2] = 0; }
        double j(double v) { return v * (0.93 + 0.14 * r.nextDouble()); }
        void cup(int arm) { move(arm, j(110), 0, j(4), 0); } void key(int arm) { move(arm, j(60), j(70), j(3), 0); } void bend(int arm) { move(arm, j(35), 0, j(3.5), j(75)); }
        void one(String n, int arm) { if (n.equals("cup")) cup(arm); else if (n.equals("key")) key(arm); else if (n.equals("bend")) bend(arm); else if (n.equals("turn")) walk(j(4), 180); }
        ActionLearner.Taught teach(String n, int arm, int reps) { l.teachStart(n); for (int i = 0; i < reps; i++) { long a = T0 + 10 * k; still(0.6); one(n, arm); still(1); l.rep(a, T0 + 10 * k); still(2); } still(4); return l.teachEnd(); }
        int count(String n) { int c = 0; for (ActionLearner.Guess q : g) if (q.name.equals(n)) c++; return c; }
        void show(String n, int arm, int times) { g.clear(); for (int i = 0; i < times; i++) { still(3); one(n, arm); } still(6); }
    }
    static byte[] frame(long stamp, double[][] v) { byte[] f = new byte[1244]; f[9] = 21; for (int i = 0; i < 4; i++) f[15 + i] = (byte) (stamp >> 8 * i); for (int i = 0; i < 100; i++) for (int c = 0; c < 6; c++) { int x = (int) Math.max(-32000, Math.min(32000, Math.round(v[i][c] * (c < 3 ? 4096 : 16.384)))), o = c < 3 ? 28 + 200 * c + 2 * i : 640 + 200 * (c - 3) + 2 * i; f[o] = (byte) x; f[o + 1] = (byte) (x >> 8); } return f; }
    static byte[] belt(int[][] h, long ns) { byte[] f = new byte[10 + 6 * h.length]; f[0] = 2; for (int i = 0; i < 8; i++) f[1 + i] = (byte) (ns >> 8 * i); f[9] = 1; for (int i = 0; i < h.length; i++) for (int c = 0; c < 3; c++) { f[10 + 6 * i + 2 * c] = (byte) h[i][c]; f[11 + 6 * i + 2 * c] = (byte) (h[i][c] >> 8); } return f; }
    static String q(ActionLearner l, String n) { for (ActionLearner.Action a : l.actions()) if (a.name.equals(n)) return a.quality; return "?"; }
    static int ex(ActionLearner l, String n) { for (ActionLearner.Action a : l.actions()) if (a.name.equals(n)) return a.examples; return -1; }

    public static void main(String[] z) throws Exception {
        T.suite("ActionLearner1530Test"); TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"));
        String memA = "", memABC = "";
        // every set of devices: taught, named, other things not named
        for (int m = 1; m < 16; m++) { String w = ActionLearner.letters(m); ActionLearner l = new ActionLearner(); Sim s = new Sim(l, w, m); s.still(4); int arm = w.contains("A") ? 0 : 1; boolean hand = (m & 3) != 0; String n = hand ? "cup" : "bend"; ActionLearner.Taught t = s.teach(n, arm, 8);
            if (w.equals("C")) { T.ok("the ankle alone can not tell a bend: " + t.text, !t.ok && s.count(n) == 0); continue; }
            T.ok(w + ": " + t.text, t.ok && t.kept >= 7 && t.text.endsWith("Clear.")); s.show(n, arm, 4); T.eq(w + ": named each time", 4, s.count(n)); T.eq(w + ": and nothing else", 4, s.g.size()); ActionLearner.Guess g = s.g.get(0); T.ok(w + ": when, how sure and in words: " + g.text + " " + g.sure, g.sure >= 60 && g.sure <= 100 && g.toMs - g.fromMs > 1500 && g.toMs - g.fromMs < 7000 && g.text.contains("time") && g.toMs < T0 + 10 * s.k);
            s.g.clear(); s.walk(20, 0); s.still(2); s.walk(5, 180); s.walk(4, -90); s.still(10); if (hand) { s.show("key", arm, 2); } T.eq(w + ": walking, turning, standing and an action never taught have no name", 0, s.g.size()); T.eq(w + ": not known now", null, l.guess(T0 + 10 * s.k + 20000).name);
            if (w.equals("A")) memA = l.save(); }
        // the wrong hand, a movement like walking, no movement, no data
        ActionLearner l = new ActionLearner(); Sim s = new Sim(l, "A", 50); s.still(4); ActionLearner.Taught t = s.teach("cup", 1, 8); T.ok("the other hand: " + t.text, !t.ok && t.kept == 0 && t.text.contains("left wrist does not move") && t.text.contains("put B on")); T.eq("nothing kept", 0, l.actions().size());
        t = s.teach("turn", 0, 8); T.ok("a turn while walking: " + t.text, !t.ok && t.text.contains("looks like walking")); s.show("turn", 0, 3); T.eq("so it is never named", 0, s.g.size()); T.eq("quality says so", "not with A", q(l, "turn"));
        l = new ActionLearner(); s = new Sim(l, "A", 51); s.still(4); s.silent = "A"; t = s.teach("cup", 0, 4); T.ok("no data: " + t.text, !t.ok && t.text.contains("data was missing")); l.teachStart("x"); T.ok("no examples", !l.teachEnd().ok); T.ok("no start", !l.teachEnd().ok);
        // one odd example goes, too few are said
        l = new ActionLearner(); s = new Sim(l, "AB", 52); s.still(4); l.teachStart("cup"); for (int i = 0; i < 8; i++) { long a = T0 + 10 * s.k; if (i == 3) s.move(0, 40, 90, 2, 0); else s.cup(0); s.still(1); l.rep(a, T0 + 10 * s.k); s.still(2); } s.still(4); t = l.teachEnd(); T.ok("the odd one: " + t.text, t.ok && t.kept == 7 && t.text.contains("One was different")); 
        t = s.teach("key", 0, 3); T.ok("three are too few: " + t.text, !t.ok && t.text.contains("more examples")); t = s.teach("key", 0, 5); T.ok("five more: " + t.text, t.ok && ex(l, "key") == 8); s.show("key", 0, 3); T.eq("then it is named", 3, s.count("key")); s.show("cup", 0, 3); T.eq("and the cup stays the cup", 3, s.count("cup")); T.eq("neither for the other", 3, s.g.size());
        t = s.teach("mug", 0, 1); s.l.teachStart("mug"); for (int i = 0; i < 8; i++) { long a = T0 + 10 * s.k; s.cup(0); s.still(1); l.rep(a, T0 + 10 * s.k); s.still(2); } s.still(4); t = l.teachEnd(); T.ok("the same movement under another name: " + t.text, !t.ok && t.text.contains("too like cup") && q(l, "cup").equals("too like mug"));
        // changing sets
        l = new ActionLearner(); s = new Sim(l, "ABC", 53); s.still(4); T.ok("cup, left", s.teach("cup", 0, 8).ok); T.ok("key, right", s.teach("key", 1, 8).ok); memABC = l.save();
        for (String w : new String[] { "A", "B", "AB", "AC", "BC", "ABCH" }) { l = new ActionLearner(); l.load(memABC); s = new Sim(l, w, 54); s.still(3); boolean a = w.contains("A"), b = w.contains("B"); s.show("cup", 0, 3); T.eq("taught with A + B + C, worn " + w + ": cup", a ? 3 : 0, s.count("cup")); s.show("key", 1, 3); T.eq("worn " + w + ": key", b ? 3 : 0, s.count("key")); if (!a) T.ok("what is needed: " + q(l, "cup"), q(l, "cup").endsWith("needs A")); if (!b) T.ok("what is needed: " + q(l, "key"), q(l, "key").endsWith("needs B")); }
        l = new ActionLearner(); l.load(memA); s = new Sim(l, "ABC", 55); s.still(3); s.show("cup", 0, 3); T.eq("taught with A alone, worn A + B + C", 3, s.count("cup"));
        l = new ActionLearner(); l.load(memABC); s = new Sim(l, "ABC", 56); s.still(3); s.silent = "BC"; s.still(9); s.show("cup", 0, 3); T.eq("B and C go silent: A goes on alone", 3, s.count("cup")); T.ok("said: " + q(l, "key"), q(l, "key").contains("needs B")); s.silent = ""; s.still(5); s.show("key", 1, 3); T.eq("B is back", 3, s.count("key"));
        // taught with the right hand (A + B + C worn: A hangs still) and again with the left (A alone): standing still must not get the name
        l = new ActionLearner(); s = new Sim(l, "ABC", 60); s.still(4); T.ok("cup, right hand", s.teach("cup", 1, 8).ok); s = new Sim(l, "A", 61); s.still(4); t = s.teach("cup", 0, 8); T.ok("and with the left: " + t.text, t.ok); s.g.clear(); s.still(60); s.walk(20, 90); s.still(20); T.eq("standing still and walking have no name", 0, s.g.size()); s.show("cup", 0, 3); T.eq("the cup has", 3, s.count("cup")); T.eq("only that", 3, s.g.size());
        s = new Sim(l, "ABC", 62); s.still(3); s.show("cup", 1, 3); T.ok("the right hand is still known with A + B + C (" + s.count("cup") + " of 3)", s.count("cup") >= 2);
        // corrections
        l = new ActionLearner(); l.load(memABC); s = new Sim(l, "ABC", 57); s.still(3); s.show("cup", 0, 1); int n0 = ex(l, "cup"); long at = s.g.get(0).toMs; l.correct(at + 3000, "cup"); T.eq("'Right' adds an example", n0 + 1, ex(l, "cup")); s.show("cup", 0, 2); T.eq("counted on", 3, s.g.get(1).count); T.ok("in words: " + s.g.get(1).text, s.g.get(1).text.equals("Cup, third time"));
        l.correct(s.g.get(1).toMs, null); T.eq("'none of these': no example lost", n0 + 1, ex(l, "cup")); s.show("cup", 0, 4); T.ok("one wrong 'No' does not lose the action (" + s.count("cup") + " of 4)", s.count("cup") >= 3);
        for (int i = 0; i < 30; i++) { s.show("cup", 0, 1); if (s.g.size() > 0) l.correct(s.g.get(0).toMs, i % 2 == 0 ? null : "cup"); } T.ok("examples stay bounded: " + ex(l, "cup"), ex(l, "cup") <= ActionLearner.MAX_EX); s.show("cup", 0, 4); T.ok("30 mixed answers do not wreck it (" + s.count("cup") + " of 4)", s.count("cup") >= 2);
        s.show("cup", 0, 1); int k0 = ex(l, "key"); if (s.g.size() > 0) { l.correct(s.g.get(0).toMs, "key"); T.eq("a cup called 'key' does not spoil the key", k0, ex(l, "key")); } s.show("key", 1, 3); T.eq("the key is still named", 3, s.count("key"));
        s.still(3); s.move(1, 85, -60, 5, 0); s.still(4); l.correct(T0 + 10 * s.k - 4000, "new thing"); T.eq("something not named can start a new action", 1, ex(l, "new thing")); T.eq("needs more", "needs more examples", q(l, "new thing"));
        // marks from memory
        l = new ActionLearner(); l.load(memABC); s = new Sim(l, "ABC", 58); s.still(3); l.wear("ABC"); s.still(20); s.walk(30, 200); s.still(5); long a = T0 + 10 * s.k; s.move(1, 60 * 1.22, 70 * 0.8, 3.4, 0); long b = T0 + 10 * s.k; s.still(40); s.walk(30, 90); s.still(60); int e0 = ex(l, "key"); T.ok("about a minute off: found", l.correct(a - 55000, "key", 120000)); T.ok("at the right moment", l.foundMs > a && l.foundMs < b); T.eq("one more example", e0 + 1, ex(l, "key"));
        T.ok("nothing like it there: not used", !l.correct(a - 55000, "cup", 60000) && !l.correct(T0 + 10 * s.k, "key", 30000) && !l.correct(a, "never taught", 60000) && ex(l, "cup") == 8);
        // text
        String x = l.save(); ActionLearner o = new ActionLearner(); T.eq("read back", l.actions().size(), o.load(x)); T.eq("exact", x, o.save()); T.ok("bad text is refused", o.load(x.substring(0, x.length() - 9)) == -1 && o.load(x.replace("\"cup\"", "\"cap\"")) == -1 && o.load("{\"v\":2}") == -1 && o.load(null) == -1 && o.load("rubbish") == -1); T.eq("and nothing changed", x, o.save()); T.eq("empty = nothing learned", 0, o.load("")); T.eq("an empty learner can be read", 0, o.load(new ActionLearner().save()));
        o.load(x); o.rename("cup", "  Tea \"mug\" "); T.ok("renamed", ex(o, "Tea mug") == 8 && ex(o, "cup") == -1); o.rename("Tea mug", "KEY"); T.ok("joined, bounded", ex(o, "key") == 12 && o.actions().size() == 1); T.ok("read back after that", new ActionLearner().load(o.save()) == 1); o.forget("key"); T.eq("forgotten", 0, o.actions().size()); T.ok("words", ActionLearner.nth(11).equals("11th") && ActionLearner.nth(22).equals("22nd") && ActionLearner.nth(3).equals("third"));
        o.strap("A", new byte[7], 1); o.strap(null, null, 1); o.strap("Z", new byte[1244], 1); o.chest(new byte[3], 1, 1); o.correct(5, "x"); o.correct(5, null); T.eq("odd input does nothing", null, o.guess(5).name);
        s = new Sim(o, "A", 59); s.still(3); o.load(memA); s.show("cup", 0, 1); s.still(2); T.eq("learned text can come while it runs", 1, s.count("cup"));
        String src = T.text("app/src/main/java/com/noop/mgecg/ActionLearner.java"); T.ok("no Android class, no file, no net", !src.contains("import android") && !src.contains("java.io") && !src.contains("java.net")); System.exit(T.done());
    }
}
