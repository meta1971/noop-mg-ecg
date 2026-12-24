package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) NEW. What the page 'My body, live' needs from the learner: teach an action, name it when it is seen, take a correction, list what is known. Plain data, no Android, so that
//   BodyFlow can be tested without the learner. TeachDesk fills it from ActionLearner. Below it the everyday actions he can pick from, with the words that are spoken and which device feels them.

import java.util.ArrayList;
import java.util.List;

interface BodyTeach {
    final class Known { String name = "", quality = "", wear = ""; int examples; long lastMs; }
    /** An action that was recognised; name null = nothing known. */
    final class Seen { String name, text = ""; int sure, count; long fromMs, toMs; }
    final class Done { boolean ok; int kept; String text = ""; }

    void wear(String letters);
    List<Known> known();
    void begin(String name);
    /** One example: from the beep to the next words. */
    void rep(long goMs, long endMs);
    /** The end of the teaching; kept on the phone. */
    Done end();
    /** The newest recognised action, or null. */
    Seen guess(long nowMs);
    /** name null = none of these. */
    void correct(long atMs, String name);
    void rename(String from, String to);
    void forget(String name);
    /** The end of 'Just watch': one line in the tests' file. */
    void watched(long fromMs, long toMs, String wear, List<Mark> seen);
    /** One recognised action in 'Just watch'; said = what he answered: "" nothing, "right", or the name before his correction. */
    final class Mark { long fromMs, toMs; int sure; String name = "", said = ""; }

    /** Knows nothing, learns nothing. */
    final class None implements BodyTeach {
        @Override public void wear(String l) { } @Override public List<Known> known() { return new ArrayList<>(); } @Override public void begin(String n) { } @Override public void rep(long a, long b) { } @Override public Done end() { Done d = new Done(); d.text = "Nothing was kept."; return d; }
        @Override public Seen guess(long n) { return null; } @Override public void correct(long a, String n) { } @Override public void rename(String a, String b) { } @Override public void forget(String n) { } @Override public void watched(long a, long b, String w, List<Mark> s) { }
    }

    int REPS = 8;

    // ------------------------------------------------------------------ the everyday actions
    final class Act {
        final String name, say, feels; final boolean hand; final int seconds;
        /** feels = the devices that feel it best; hand = done with one hand. */
        Act(String name, String say, String feels, boolean hand, int seconds) { this.name = name; this.say = say; this.feels = feels; this.hand = hand; this.seconds = seconds; }
        boolean fits(String wear) { for (int i = 0; i < feels.length(); i++) if (wear.indexOf(feels.charAt(i)) >= 0) return true; return false; }
        /** Which hand or device matters, for what he wears now. */
        String who(String wear) {
            boolean a = wear.indexOf('A') >= 0, b = wear.indexOf('B') >= 0;
            if (hand) return a && b ? "Use the hand you always use for it." : a ? "Use your LEFT hand: strap A is on your left wrist." : b ? "Use your RIGHT hand: strap B is on your right wrist." : "No strap on a wrist now: this will hardly be felt. Put on A or B for it.";
            if (fits(wear)) return feels.startsWith("C") ? "The ankle strap feels this." : wear.indexOf('H') >= 0 ? "The chest belt feels this best." : "The strap on your " + (a ? "left wrist" : b ? "right wrist" : "ankle") + " feels this. Do it the same way each time.";
            return feels.startsWith("C") ? "Only the ankle strap (C) feels this well. You can try." : "A wrist strap feels this better. You can try.";
        }
    }
    Act[] ACTS = {
        new Act("Cupboard", "Open the cupboard, close it, arm down.", "AB", true, 6), new Act("Door", "Open the door, close it, arm down.", "AB", true, 6), new Act("Drawer", "Open the drawer, close it, arm down.", "AB", true, 6),
        new Act("Drink", "Lift the cup to your mouth, put it back, arm down.", "AB", true, 7), new Act("Kettle", "Lift the kettle, pour, put it back, arm down. Cold and empty.", "AB", true, 8), new Act("Tap", "Turn the tap on, turn it off, arm down.", "AB", true, 6),
        new Act("Light switch", "Press the switch, arm down.", "AB", true, 5), new Act("High shelf", "Reach up to the shelf, arm down.", "AB", true, 5), new Act("Phone to ear", "Lift the phone to your ear, hold it a moment, arm down.", "AB", true, 7),
        new Act("Bend down", "Bend down, touch the floor, stand up.", "HAB", false, 6), new Act("Lift a box", "Bend down, lift the box, put it down, stand up.", "HAB", false, 8), new Act("Sit and stand", "Sit down, then stand up.", "CH", false, 7),
        new Act("Step up", "Left foot up, right foot up, then step down again.", "C", false, 7), new Act("Turn round", "Turn right round once, slowly.", "HAB", false, 7) };

    /** Look-up by name; one he typed himself gets plain words and counts as done with the hand that wears a strap. */
    static Act act(String name) {
        for (Act a : ACTS) if (a.name.equalsIgnoreCase(name)) return a;
        return new Act(name, "Do it: " + name + ". Then arm down and stand still.", "ABCH", false, 7);
    }
    /** What he typed, made fit to be a name: one line, at most 24 signs; "" = nothing usable. */
    static String clean(String s) {
        if (s == null) return ""; String t = s.replaceAll("[\\p{Cntrl}\"\\\\<>;|]+", " ").replaceAll("\\s+", " ").trim(); if (t.length() > 24) t = t.substring(0, 24).trim();
        return t.isEmpty() || !t.matches(".*[\\p{L}\\p{N}].*") ? "" : t.substring(0, 1).toUpperCase(java.util.Locale.UK) + t.substring(1);
    }
    /** The cues of one teaching: slow, one thing at a time, 3 s of quiet before every beep. */
    static BodyDesk.Plan plan(String name, String wear) {
        Act a = act(name); BodyDesk.Plan p = new BodyDesk.Plan(); p.id = name; p.name = name; p.reps = REPS; p.teach = true; p.before = a.who(wear); long t = 0;
        String first = "Stand ready. Arms hanging."; p.cues.add(new BodyDesk.Cue(t, BodyDesk.SAY, 0, first, first)); t += speak(first) + 3000;
        for (int i = 1; i <= REPS; i++) { String s = i == 1 ? a.say : "Again."; p.cues.add(new BodyDesk.Cue(t, BodyDesk.SAY, i, s, a.say)); t += speak(s) + 3000; p.cues.add(new BodyDesk.Cue(t, BodyDesk.GO, i, "", "Go")); t += a.seconds * 1000L; }
        p.cues.add(new BodyDesk.Cue(t, BodyDesk.SAY, 0, "Stand still.", "Stand still.")); t += speak("Stand still.") + 2000; p.cues.add(new BodyDesk.Cue(t, BodyDesk.DONE, 0, "", "Finished")); p.totalMs = t; p.about = REPS + " times, " + BodyFlow.time(t); return p;
    }
    static long speak(String s) { return 500 + Math.round(s.trim().split("\\s+").length / 2.2 * 1000); }
}
