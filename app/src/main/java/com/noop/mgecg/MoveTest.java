package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFEW) all(wear) / with(wear): only what the worn devices can score; one arm, or the left hand, when only A is worn.
// FILE VERSION 0.153.0 (24 Dec 2026): (MOVETEST) NEW. The repeatable movement tests of the live 3D body: which there are, and what is said when. Plain Java, no Android. Everyday movements only.

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Two kinds. KNOWN = a pose whose angle is known without any instrument (arms hanging = 0, level = 90, straight up = 180). REPEAT = the same everyday movement again and again, always from and back to arms hanging. */
final class MoveTest {
    static final int KNOWN = 0, REPEAT = 1;
    /** Places in the solver's list of angles (the pinned contract). */
    static final int CHEST = 0, SIDE = 1, ARM_L = 2, ARM_R = 3, SHIN_L = 4, TWIST_L = 5, TWIST_R = 6, HEAD_L = 7, HEAD_R = 8, FACING = 9;      // 9 = the way the left shin faces, read from the page frame
    /** How a repeat is told: one rise and fall of the key angle; sitting; two lifts of the left foot; one whole turn; the wrist's own twist. */
    static final int RISE = 0, SIT = 1, STEP = 2, TURN = 3, TWIST = 4;
    /** Seconds of quiet after every spoken instruction, before the beep. He found an earlier recording too fast. */
    static final double AFTER_WORDS = 3.0;
    static final double LONGEST_S = 120;

    final String id, name, setup, say, back, devices; final int kind;
    int rule, key; double lo, hi, minS, maxS, actS, endS;                             // REPEAT: key angle, its start and its least size (degrees), shortest and longest repeat, seconds given for one; endS = this long back at the start ends it, 0 = only when he also stands still (a hand that leaves the door and comes back is one repeat)
    int[] want = {}; double[] deg = {}, tol = {}; double holdS; int holds;       // KNOWN: which angles, what they must be, how exactly a person can hold it; seconds and number of holds

    private MoveTest(int kind, String id, String name, String devices, String setup, String say, String back) { this.kind = kind; this.id = id; this.name = name; this.devices = devices; this.setup = setup; this.say = say; this.back = back; }

    private static MoveTest known(String id, String name, String dev, String setup, String say, String back, double holdS, int holds, int[] want, double[] deg, double tol) {
        MoveTest t = new MoveTest(KNOWN, id, name, dev, setup, say, back); t.holdS = holdS; t.holds = holds; t.want = want; t.deg = deg; t.tol = new double[want.length]; java.util.Arrays.fill(t.tol, tol); return t;
    }
    private static MoveTest rep(String id, String name, String dev, String setup, String say, int rule, int key, double lo, double hi, double minS, double maxS, double actS) {
        MoveTest t = new MoveTest(REPEAT, id, name, dev, setup, say, ""); t.rule = rule; t.key = key; t.lo = lo; t.hi = hi; t.minS = minS; t.maxS = maxS; t.actS = actS; return t;
    }

    private static final List<MoveTest> ALL = new ArrayList<>();
    static {
        int[] arms = { ARM_L, ARM_R };
        ALL.add(known("hang", "Arms hanging", "AB", "Stand still. Feet flat.", "Let both arms hang down.", "Lift your hands a little.", 5, 4, arms, new double[] { 0, 0 }, 10));
        ALL.add(known("level", "Arms level in front", "AB", "Stand still. Arms hanging.", "Hold both arms straight out in front, level.", "Arms down.", 5, 4, arms, new double[] { 90, 90 }, 10));
        ALL.add(known("up", "Arms straight up", "AB", "Stand still. Arms hanging.", "Hold both arms straight up.", "Arms down.", 5, 4, arms, new double[] { 180, 180 }, 20));
        ALL.add(known("table", "Forearms on the table", "AB", "Sit at a table. Arms hanging beside you.", "Lay both forearms flat on the table edge.", "Arms down beside you.", 5, 4, arms, new double[] { 90, 90 }, 10));
        ALL.add(known("bendlevel", "Bend forward until level", "H", "Stand still. Arms hanging.", "Bend forward with a flat back, only as far as is comfortable.", "Stand up again.", 3, 3, new int[] { CHEST }, new double[] { 90 }, 15));
        ALL.add(known("sit", "Sit, shins upright", "C", "Stand in front of a chair.", "Sit down, heels under your knees.", "Stand up again.", 5, 3, new int[] { SHIN_L }, new double[] { 0 }, 15));

        ALL.add(rep("door", "Open and close a door", "B", "Stand at a closed door. Arms hanging.", "Right hand: open the door, close it, arm down.", RISE, ARM_R, 15, 35, 1.2, 14, 6));
        ALL.add(rep("cupboard", "Open and close a cupboard", "B", "Stand at the cupboard. Arms hanging.", "Right hand: open the cupboard, close it, arm down.", RISE, ARM_R, 15, 35, 1.2, 14, 6));
        ALL.add(rep("bend", "Bend down and pick up", "H", "Put something light on the floor in front of you.", "Bend down, touch it, stand up.", RISE, CHEST, 18, 40, 1.0, 10, 6));
        ALL.add(rep("sitstand", "Sit down and stand up", "HC", "Stand in front of a chair. Arms hanging.", "Sit down, then stand up.", SIT, SHIN_L, 5, 8, 1.0, 12, 6));
        ALL.add(rep("shelf", "Reach to a high shelf", "B", "Stand at a high shelf. Arms hanging.", "Right hand: touch the shelf, arm down.", RISE, ARM_R, 20, 90, 0.8, 10, 5));
        ALL.add(rep("key", "Twist the right wrist", "B", "Stand still. Arms hanging.", "Turn your right palm outwards, then back.", TWIST, TWIST_R, 15, 35, 0.6, 8, 5));
        ALL.add(rep("kettle", "Pour from a cold, empty kettle", "B", "Stand at the kettle. It must be cold and empty.", "Right hand: lift the kettle, pour, put it back, arm down.", RISE, ARM_R, 15, 35, 1.5, 16, 8));
        ALL.add(rep("drink", "Drink from a cup", "B", "Stand at the table with an empty cup. Arms hanging.", "Right hand: cup to your mouth, put it back, arm down.", RISE, ARM_R, 20, 70, 1.5, 14, 8));
        ALL.add(rep("step", "Step up on a stair", "C", "Stand at the lowest stair. Hold the rail.", "Left foot up, right foot up, then step down again.", STEP, SHIN_L, 7, 15, 0.8, 9, 6));
        of("bend").endS = 0.3; of("shelf").endS = 0.4;
        ALL.add(rep("turn", "Turn right round once", "C", "Stand with space around you. Arms hanging.", "Turn right round once, slowly.", TURN, FACING, 0, 270, 1.2, 12, 6));
    }
    static List<MoveTest> all() { return Collections.unmodifiableList(ALL); }
    /** The test with this id; "door_left", "level_left", "level_right" = the kinds for one worn wrist. */
    static MoveTest of(String id) {
        if (id == null) return null; for (MoveTest t : ALL) if (t.id.equals(id)) return t;
        int i = id.lastIndexOf('_'); String s = i < 0 ? "" : id.substring(i + 1); if (!s.equals("left") && !s.equals("right")) return null; MoveTest t = of(id.substring(0, i)); if (t == null) return null; t = t.with(s.equals("left") ? "A" : "B"); return t != null && t.id.equals(id) ? t : null;
    }
    /** What can be scored with the devices he wears (letters of ABCH), each in the kind that fits: with A alone the arm poses are for the left arm and the right-hand movements are done with the left hand. */
    static List<MoveTest> all(String wear) { List<MoveTest> r = new ArrayList<>(); for (MoveTest t : ALL) { MoveTest k = t.with(wear); if (k != null) r.add(k); } return r; }
    /** The id without the arm. */
    String base() { return id.endsWith("_left") ? id.substring(0, id.length() - 5) : id.endsWith("_right") ? id.substring(0, id.length() - 6) : id; }
    private static final String[] WHO = { "the left wrist strap", "the right wrist strap", "the ankle strap", "the chest belt" };
    /** Which device scores it, in words. */
    String by() { StringBuilder b = new StringBuilder("Scored by "); for (int i = 0; i < 4; i++) if (devices.indexOf("ABCH".charAt(i)) >= 0) b.append(b.length() > 10 ? " and " : "").append(WHO[i]); return b.append('.').toString(); }
    private static final String[][] ARM = { { "hang", " arm hanging", "Let your # arm hang down.", "Lift your hand a little." }, { "level", " arm level in front", "Hold your # arm straight out in front, level.", "Arm down." }, { "up", " arm straight up", "Hold your # arm straight up.", "Arm down." }, { "table", " forearm on the table", "Lay your # forearm flat on the table edge.", "Arm down beside you." } };

    /** This test for the worn devices, or null when they can not score it. */
    MoveTest with(String wear) {
        if (wear == null) return null; boolean all = true; for (char c : devices.toCharArray()) all &= wear.indexOf(c) >= 0; if (all) return this; boolean l = wear.indexOf('A') >= 0;
        if (devices.equals("AB")) {
            if (!l && wear.indexOf('B') < 0) return null; String s = l ? "left" : "right"; for (String[] a : ARM) if (a[0].equals(id)) return known(id + "_" + s, (l ? "Left" : "Right") + a[1], l ? "A" : "B", setup, a[2].replace("#", s), a[3], holdS, holds, new int[] { l ? ARM_L : ARM_R }, new double[] { deg[0] }, tol[0]);
            return null;
        }
        if (!devices.equals("B") || !l) return null; boolean tw = rule == TWIST;
        MoveTest t = rep(id + "_left", tw ? "Twist the left wrist" : name + ", left hand", "A", setup, tw ? say.replace("right", "left") : say.replace("Right hand", "Left hand"), rule, tw ? TWIST_L : ARM_L, lo, hi, minS, maxS, actS); t.endS = endS; return t;
    }

    /** 5, and 10 where ten still fit into two minutes. A known pose has its own number of holds. */
    int[] choices() { return kind == KNOWN ? new int[] { holds } : totalS(plan(10)) <= LONGEST_S ? new int[] { 5, 10 } : new int[] { 5 }; }

    // ------------------------------------------------------------------ what is said when
    static final int SAY = 0, GO = 1, END = 2, DONE = 3;      // spoken words; the beep (go); the low tone (the hold is over); finished
    static final class Cue {
        final double at; final int type, n; final String say, show;              // seconds from the start; n = which repeat, from 1 (0 = none)
        Cue(double at, int type, int n, String say, String show) { this.at = at; this.type = type; this.n = n; this.say = say; this.show = show; }
        @Override public String toString() { return at + " " + type + " " + n + " " + say; }
    }
    /** Seconds slow speech needs: 2.2 words a second and half a second to start. */
    static double speakS(String s) { return s.isEmpty() ? 0 : 0.5 + s.trim().split("\\s+").length / 2.2; }

    /** The whole plan. When the phone's voice is slower than planned, the page moves every later cue by the same amount: the quiet after the words stays. */
    List<Cue> plan(int count) {
        List<Cue> r = new ArrayList<>(); int n = kind == KNOWN ? holds : Math.max(1, Math.min(10, count)); double t = 0;
        r.add(new Cue(t, SAY, 0, setup, setup)); t += speakS(setup) + AFTER_WORDS;
        for (int i = 1; i <= n; i++) {
            String s = i == 1 ? say : kind == KNOWN ? "Again. " + say : "Again.", of = " (" + i + " of " + n + ")";
            r.add(new Cue(t, SAY, i, s, say + of)); t += speakS(s) + AFTER_WORDS;
            r.add(new Cue(t, GO, i, "", "Go" + of));
            if (kind == REPEAT) { t += actS; continue; }
            t += 2 + holdS; r.add(new Cue(t, END, i, "", back)); t += 0.6; r.add(new Cue(t, SAY, i, back, back)); t += speakS(back) + AFTER_WORDS;
        }
        r.add(new Cue(t, SAY, 0, "Stand still.", "Stand still.")); if (base().equals("table")) r.set(r.size() - 1, new Cue(t, SAY, 0, "Stay still.", "Stay still.")); t += speakS("Stand still.") + AFTER_WORDS;
        r.add(new Cue(t, DONE, 0, "Finished.", "Finished")); return r;
    }
    static double totalS(List<Cue> p) { return p.get(p.size() - 1).at; }
    /** Shown before he starts. */
    String about(int count) { int s = (int) Math.ceil(totalS(plan(count)) / 5) * 5, m = s / 60; return (m == 0 ? s + " seconds" : m + " min" + (s % 60 == 0 ? "" : " " + s % 60 + " s")) + ", " + (kind == KNOWN ? holds + " holds" : count + " times"); }
}
