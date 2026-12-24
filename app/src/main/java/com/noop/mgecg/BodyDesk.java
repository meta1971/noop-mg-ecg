package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) wear(); Plan.teach.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) setup(): the desk knows which set-up a result belongs to.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) what the page 'My body, live' needs from the movement tests: the list, the cues of a run, the result in words, the comparison and the tuner's proposal.
//   Plain data, no Android, so that BodyFlow can be tested without the tests' own classes. MoveDesk fills it from MoveTest / MoveScore / MoveTuner / MoveStore.

import java.util.ArrayList;
import java.util.List;

interface BodyDesk {
    /** One line of the list of tests. */
    final class Item { String id = "", group = "", name = "", say = ""; Item() { } Item(String id, String group, String name, String say) { this.id = id; this.group = group; this.name = name; this.say = say; } }

    int SAY = 0, GO = 1, END = 2, DONE = 3;
    /** One cue, atMs after the start of the run: SAY words spoken and shown, GO the beep, END the double beep (a hold is over), DONE finished. rep = which repeat it belongs to, 0 = none. */
    final class Cue { final long atMs; final int type, rep; final String say, show; Cue(long atMs, int type, int rep, String say, String show) { this.atMs = atMs; this.type = type; this.rep = rep; this.say = say; this.show = show; } }

    /** needs = the letters without which there is no score; other = the other number of repeats he may choose, 0 = none; teach = its repeats are examples for the learner, not a test. */
    final class Plan { String id = "", name = "", before = "", about = "", needs = ""; int reps, other; long totalMs; boolean teach; final List<Cue> cues = new ArrayList<>(); }

    /** nums = at most three {value, what it is}; compare = what changed, one line each. */
    final class Result { String head = "", text = ""; final List<String[]> nums = new ArrayList<>(); final List<String> compare = new ArrayList<>(); }

    /** The tuner's proposal: offer = there is something to use; rows = {what, before, after}, the first one the heading. */
    final class Tune { boolean offer, changed; String head = "", text = ""; final List<String[]> rows = new ArrayList<>(); }

    /** What he wears: only the tests it can score are listed. */
    void wear(String letters);
    List<Item> items();
    /** A new run; reps 0 = the usual number. */
    Plan plan(String id, int reps);
    /** Every 40 ms while a run goes on; page = the same moment's frame text. */
    void snap(long tMs, double[] angles, double[] move, boolean[] have, String page);
    /** The beep that was really given (GO or END). */
    void mark(int type, int rep, long nowMs);
    /** The run is over: scored and kept. */
    Result finish(long nowMs);
    void cancel();
    /** A set-up (stood, or stood and walked) is good from now on; id = its moment. Every result remembers under which set-up it was made. */
    void setup(long id);
    Tune tune();
    /** Each returns the one line kept in preferences ('' = as at the start), or null when nothing changed. */
    String use(); String back();
}
