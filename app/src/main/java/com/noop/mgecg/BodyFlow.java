package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) he says first what he wears (wear): only that is asked, named and drawn as measured. Teach it an action, what it recognises with Right / No, what it knows, Just watch.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) 'Use it' and 'Back to the start' work at once, without a new set-up; each good set-up is noted for the tuner (BodyDesk.setup).
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) the steps of the page 'My body, live': put the devices on, START, stand and walk, the live figure, the movement tests, the tuner. Pure Java: it gets taps, answers,
//   frames and the clock, tells the page what to show (panel(): one JSON text) and what to do (Out). BodyActivity calls it from ONE thread (the solver's).
//   A session starts only from his tap on START; STOP, leaving the page and the end of the 30 minutes end it. A device that does not answer is named, with what cannot be shown without it.

import java.util.List;
import java.util.Locale;

final class BodyFlow {
    /** What the page does for the flow. */
    interface Out {
        /** BODY_CTRL to the copies of what he wears (wear): "start", "beat" or "stop"; the belt's own start and stop go with it. */
        void ctrl(String op, long session);
        /** The solver's set-up starts; fresh = without what it remembers. */
        void calib(long nowMs, boolean fresh);
        /** True when it will be heard: spoke() is then called at its end. */
        boolean say(String words);
        void beep(boolean end);
        /** The picture: "stand" (the drawing with the letters), "demo", "live". */
        void picture(String which);
        /** The tuner's line is kept and the running solver takes it at once; the set-up stays. */
        void tuned(String line);
        /** He chose what he wears: remembered. */
        default void wear(String letters) { }
        /** He put one on or took one off while it runs: the solver goes on with the new set. */
        default void worn(String letters) { }
        /** A box to type a name in; typed() brings the answer. */
        default void ask(String title, String old) { }
    }

    static final int PUTON = 0, WAIT = 1, STAND = 2, CALIB = 3, LIVE = 4, TESTS = 5, READY = 6, RUN = 7, RESULT = 8, CHANGED = 9, TUNE = 10, DEMO = 11, TEACH = 12, HOW = 13, TAUGHT = 14, TRY = 15, KNOWS = 16, ACTION = 17, FORGET = 18, WATCH = 19, WHICH = 20, WEARING = 21;
    /** The first time: the three straps; the belt is something extra. */
    static final String FIRST = "ABC";
    static final String LETTERS = "ABCH";
    static final String[] NAME = { "A left wrist", "B right wrist", "C left ankle", "H10 chest" };
    static final String[] SHOWS = { "the left forearm", "the right forearm", "the left lower leg and your steps", "the chest: leaning, bending and lying down" };
    static final int MIN = 30;
    static final long BEAT_MS = 10000L, NO_ANSWER_MS = 12000L, SILENT_MS = 4000L, SPEAK_MS = 3500L, QUIET_MS = 3000L, TAIL_MS = 3500L, WALK_MS = 60000L;
    /** What the solver says of itself, set before every tick: seconds behind him, and whether the set-up came from the last one. */
    double delayS = 2; boolean memory;
    static String behind(double s) { return "About " + (s > 2.5 && s < 60 ? Math.round(s) : 2) + " seconds behind you. Left and right can drift."; }

    static final class Dev { String state = "", why = ""; long answerAt, frameAt; int frames; }

    final Dev[] dev = { new Dev(), new Dev(), new Dev(), new Dev() };
    String wear = FIRST; private String pick = "", fresher = "";
    final Out out; final BodyDesk desk; final BodyTeach teach; float scale = 1f; boolean voice = true;
    int at = PUTON; long session, begunAt, askedAt, lastBeat; String note = ""; private String heard = "";
    private int back = LIVE; private long standAt, walkAt; private String calib = ""; private boolean calibOn, walkSaid, calibrated, fresh; private String busy = "";
    BodyDesk.Plan plan; long runAt; private int cue = -1; private String cueShow = ""; private boolean go, speaking; private int rep; private long saidAt; BodyDesk.Result result; BodyDesk.Tune tune; private List<BodyDesk.Item> items;

    private List<BodyTeach.Known> known = new java.util.ArrayList<>(); private BodyTeach.Seen seen; private long seenAt, goAt, tryAt, tryGo, watchAt; private boolean answered, tryWon; private String asked = "", chosen = "", tryName = ""; private int whichBack = LIVE; private BodyTeach.Done done; final List<BodyTeach.Mark> watched = new java.util.ArrayList<>();
    static final long SHOW_MS = 25000L, TRY_MS = 25000L;

    /** Without a learner, everything worn: for the tests of the steps alone. */
    BodyFlow(Out out, BodyDesk desk) { this(out, desk, new BodyTeach.None()); wears(LETTERS); }
    BodyFlow(Out out, BodyDesk desk, BodyTeach teach) { this.out = out; this.desk = desk; this.teach = teach; }

    /** The letters in the order A, B, C, H, each once; anything unreadable = the three straps. */
    static String clean(String w) { StringBuilder b = new StringBuilder(); if (w != null) for (int i = 0; i < 4; i++) if (w.indexOf(LETTERS.charAt(i)) >= 0) b.append(LETTERS.charAt(i)); return b.length() == 0 ? FIRST : b.toString(); }
    /** Before START: what he wore last time. */
    void wears(String w) { if (on()) return; wear = clean(w); desk.wear(wear); teach.wear(wear); }
    boolean worn(int i) { return wear.indexOf(LETTERS.charAt(i)) >= 0; }

    boolean on() { return session > 0L; }
    /** The solver's pictures are his (stood and walked): only then they are shown. */
    boolean shows() { return on() && calibrated; }
    static int index(String letter) { return letter == null || letter.length() != 1 ? -1 : LETTERS.indexOf(letter); }

    // ------------------------------------------------------------------ what comes in
    /** An answer of a copy. */
    void state(String letter, String state, String why, long now) {
        int i = index(letter); if (i < 0 || !on() || state == null || !worn(i)) return; Dev d = dev[i];
        if (state.equals("stopped") && d.frames == 0 && (d.state.equals("refused") || d.state.equals("no_strap"))) return;      // the first answer says why; the later 'nothing runs here' does not
        d.state = state; d.why = why == null ? "" : why; d.answerAt = now;
    }
    void frame(String letter, long now) { int i = index(letter); if (i < 0 || !on() || !worn(i)) return; dev[i].frameAt = now; dev[i].frames++; }

    boolean live(int i, long now) { return on() && worn(i) && dev[i].frames > 0 && now - dev[i].frameAt < SILENT_MS; }
    int liveCount(long now) { int n = 0; for (int i = 0; i < 4; i++) if (live(i, now)) n++; return n; }

    /** The dot: on, wait, off or '' (not asked). */
    String dot(int i, long now) {
        Dev d = dev[i]; if (!on()) return ""; if (live(i, now)) return "on";
        if (d.state.equals("refused") || d.state.equals("no_strap") || d.state.equals("stopped") || d.state.isEmpty() && now - askedAt > NO_ANSWER_MS || d.frames > 0) return "off";
        return "wait";
    }
    /** The answer in words. */
    String words(int i, long now) {
        Dev d = dev[i]; if (!on()) return "not asked yet"; if (live(i, now)) return "sending";
        if (d.state.equals("stopped")) return d.why.isEmpty() ? "stopped" : d.why; if (d.frames > 0) return "silent for " + Math.max(1, (now - d.frameAt) / 1000L) + " s";
        if (d.state.equals("refused")) return d.why.isEmpty() ? "said no" : d.why;
        if (i == 3 && d.state.equals("ready")) return d.why.isEmpty() ? "looking for the belt: put it on, wet the pads" : d.why;
        if (d.state.equals("no_strap")) return d.why.isEmpty() ? i == 3 ? "the chest belt is not recording" : "the strap is not connected" : d.why;
        if (d.state.equals("ready") || d.state.equals("streaming")) return now - d.answerAt > 20000L ? "answered, but no data comes" : "answered, data is coming";
        if (now - askedAt > NO_ANSWER_MS) return i == 3 ? "no answer" : i == 0 ? "no answer from the logger" : "no answer. Open MG Heart " + LETTERS.charAt(i) + " once";
        return "asked\u2026";
    }
    /** What cannot be shown now; "" = everything there. */
    String missing(long now) {
        StringBuilder b = new StringBuilder(); int n = 0, last = -1; for (int i = 0; i < 4; i++) if (worn(i) && !live(i, now)) { n++; last = i; }
        if (n == 0) return ""; if (n == wear.length()) { for (int i = 0; i < 4; i++) if (worn(i) && dev[i].state.equals("stopped") && !dev[i].why.isEmpty()) return dev[i].why; return "Nothing sends now. The figure stands still."; }
        for (int i = 0; i < 4; i++) if (worn(i) && !live(i, now)) { if (b.length() > 0) b.append(i == last ? " and " : ", "); b.append(LETTERS.charAt(i) == 'H' ? "the H10" : LETTERS.substring(i, i + 1)); }
        return n == 1 ? cap(b.toString()) + " does not send now: " + SHOWS[last] + " can not be measured." : cap(b.toString()) + " do not send now: those parts are only worked out.";
    }
    private static String cap(String t) { return t.isEmpty() ? t : t.substring(0, 1).toUpperCase(Locale.UK) + t.substring(1); }
    private static final String[] JOINT = { "forearm_L", "forearm_R", "shin_L", "chest" };
    /** The joints of the devices that are not worn. */
    static String unworn(String w) { StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if (w.indexOf(LETTERS.charAt(i)) < 0) { if (b.length() > 0) b.append(' '); b.append(JOINT[i]); } return b.toString(); }
    /** The joints whose device is silent or not worn, for the page. */
    String gap(long now) { String[] j = JOINT; StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if (!live(i, now)) { if (b.length() > 0) b.append(' '); b.append(j[i]); } return b.toString(); }

    /** The same with what the picture itself says ("live":"AC"): a strap that was just put on sends, but is not measured before its set-up. */
    String gap(String json, long now) {
        int i = json == null ? -1 : json.indexOf("\"live\":\""), e = i < 0 ? -1 : json.indexOf('"', i + 8); if (e < 0) return gap(now); String l = json.substring(i + 8, e); StringBuilder b = new StringBuilder(); for (int k = 0; k < 4; k++) if (!live(k, now) || l.indexOf(LETTERS.charAt(k)) < 0) { if (b.length() > 0) b.append(' '); b.append(JOINT[k]); } return b.toString();
    }

    // ------------------------------------------------------------------ taps
    void tap(String id, long now) {
        if (id == null) return; note = "";
        if (id.equals("stop")) { stop(now, ""); return; }
        if (id.equals("demo")) { if (!on()) { at = DEMO; out.picture("demo"); } return; }
        if (id.equals("start")) { if (!on()) start(now); return; }
        if (id.equals("undemo")) { at = PUTON; out.picture("stand"); return; }
        if (id.startsWith("w:")) { int i = index(id.substring(2)); if (i < 0) return; if (at == WEARING) { String l = LETTERS.substring(i, i + 1), w = pick.contains(l) ? pick.replace(l, "") : pick + l; if (w.isEmpty()) note = "At least one device is needed."; else pick = clean(w); return; } if (on()) return; String l = LETTERS.substring(i, i + 1), w = worn(i) ? wear.replace(l, "") : wear + l; if (w.isEmpty()) { note = "At least one device is needed."; return; } wears(w); out.wear(wear); return; }
        if (id.equals("knows")) { known = teach.known(); at = KNOWS; return; }
        if (id.equals("home")) { at = !on() ? PUTON : calibrated ? LIVE : STAND; if (at == LIVE) endWatch(now); return; }
        if (id.startsWith("k:")) { chosen = nameAt(id); if (!chosen.isEmpty()) at = ACTION; return; }
        if (id.equals("rename")) { if (at == ACTION) { asked = "rename"; out.ask("A new name for '" + chosen + "'", chosen); } return; }
        if (id.equals("forget")) { if (at == ACTION) at = FORGET; return; }
        if (id.equals("forget_yes")) { if (at == FORGET) { teach.forget(chosen); note = "'" + chosen + "' is forgotten."; known = teach.known(); at = KNOWS; } return; }
        if (!on()) return;
        if (id.equals("again_ask")) { for (Dev d : dev) if (now - d.frameAt >= SILENT_MS || d.frames == 0) { d.state = ""; d.why = ""; d.frames = 0; } session = askedAt = lastBeat = now; at = WAIT; out.ctrl("start", session); return; }      // a new number: a copy that said no takes no second START with the old one
        if (id.equals("go")) { if (liveCount(now) > 0) at = STAND; return; }
        if (id.equals("standing")) { standing(now); return; }
        if (id.equals("setup") || id.equals("fresh")) { if (at != CALIB) fresh = id.equals("fresh"); at = STAND; calibOn = false; return; }
        if (id.equals("live")) { if (calibrated) { endWatch(now); at = LIVE; } return; }
        if (id.equals("wearing")) { if (calibrated) { endWatch(now); pick = wear; at = WEARING; } return; }
        if (id.equals("use_wear")) { if (at == WEARING) change(now); return; }
        if (id.equals("teach")) { if (calibrated) { endWatch(now); at = TEACH; } return; }
        if (id.startsWith("a:")) { int i = num(id); if (i >= 0 && i < BodyTeach.ACTS.length) how(BodyTeach.ACTS[i].name); return; }
        if (id.equals("type")) { asked = "teach"; out.ask("What is the action called?", ""); return; }
        if (id.equals("more")) { String n = at == ACTION || at == FORGET ? chosen : tryName; if (calibrated && !n.isEmpty()) how(n); return; }
        if (id.equals("try")) { if (!tryName.isEmpty()) tryIt(now); return; }
        if (id.equals("watch")) { if (calibrated) { watched.clear(); watchAt = now; seen = null; at = WATCH; } return; }
        if (id.equals("right")) { if (guessShown(now)) { teach.correct(mid(), seen.name); mark("right", seen.name); answered = true; seenAt = now; } return; }
        if (id.equals("no")) { if (guessShown(now)) { known = teach.known(); whichBack = at; at = WHICH; } return; }
        if (id.equals("none") || id.startsWith("c:")) {
            if (at != WHICH || seen == null) return; String n = id.equals("none") ? null : nameAt(id); if (n != null && n.isEmpty()) return;
            teach.correct(mid(), n); mark(seen.name, n == null ? "" : n); answered = true; seenAt = now; note = n == null ? "Noted: it was nothing it knows." : "Noted: it was '" + n + "'."; at = whichBack; return;
        }
        if (id.equals("unwhich")) { if (at == WHICH) at = whichBack; return; }
        if (id.equals("tests")) { endWatch(now); items = null; at = TESTS; return; }
        if (id.startsWith("t:")) { plan = desk.plan(id.substring(2), 0); if (plan == null) { note = "This test is not there."; at = TESTS; } else at = READY; return; }
        if (id.equals("run")) { run(now); return; }
        if (id.equals("other")) { if (at == READY && plan != null && plan.other > 0) { BodyDesk.Plan p = desk.plan(plan.id, plan.other); if (p != null) plan = p; } return; }
        if (id.equals("again")) { if (plan != null) { plan = desk.plan(plan.id, plan.reps); if (plan != null) at = READY; } return; }
        if (id.equals("endrun")) { if (at == RUN && plan != null && plan.teach) { taught(now); return; } if (at == RUN) { desk.cancel(); out.say("Stopped."); plan = plan == null ? null : desk.plan(plan.id, plan.reps); at = plan == null ? TESTS : READY; } return; }
        if (id.equals("changed")) { if (result != null) at = CHANGED; return; }
        if (id.equals("result")) { if (result != null) at = RESULT; return; }
        if (id.equals("tune")) { back = at; tune = desk.tune(); at = TUNE; return; }
        if (id.equals("keep")) { at = back == TUNE ? LIVE : back; note = "The old one stays."; return; }
        if (id.equals("use") || id.equals("first")) {
            String l = id.equals("use") ? desk.use() : desk.back(); if (l == null) { note = "Nothing changed."; at = LIVE; return; }
            out.tuned(l); at = calibrated ? LIVE : STAND; note = id.equals("use") ? "The new one is in use now." : "Back to the start values.";
        }
    }

    private static int num(String id) { try { return Integer.parseInt(id.substring(2)); } catch (RuntimeException e) { return -1; } }
    private String nameAt(String id) { int i = num(id); return i >= 0 && i < known.size() ? known.get(i).name : ""; }
    /** What he typed in the box; null = closed without a name. */
    void typed(String text, long now) {
        String k = asked; asked = ""; note = ""; if (text == null || k.isEmpty()) return; String n = BodyTeach.clean(text); if (n.isEmpty()) { note = "That is no name. Use a word or two."; return; }
        if (k.equals("teach")) { if (on() && calibrated && at == TEACH) how(n); return; }
        if (at != ACTION || n.equals(chosen)) return;
        for (BodyTeach.Known x : teach.known()) if (x.name.equalsIgnoreCase(n) && !x.name.equalsIgnoreCase(chosen)) { note = "There is a '" + x.name + "' already."; return; }
        teach.rename(chosen, n); if (tryName.equals(chosen)) tryName = n; chosen = n; known = teach.known(); note = "Renamed.";
    }
    private void how(String name) { for (BodyTeach.Known k : teach.known()) if (k.name.equalsIgnoreCase(name)) name = k.name; tryName = name; plan = BodyTeach.plan(name, wear); at = HOW; }
    /** The session goes on with another set. Every copy hears the new set under a new number; one that is no longer worn ends by itself. Only something new needs a stand. */
    private void change(long now) {
        String was = wear; if (pick.equals(was)) { at = LIVE; return; } wear = pick; fresher = ""; for (int i = 0; i < 4; i++) { String l = LETTERS.substring(i, i + 1); if (worn(i) && !was.contains(l)) { fresher += l; dev[i] = new Dev(); } else if (!worn(i)) dev[i] = new Dev(); }
        out.wear(wear); out.worn(wear); desk.wear(wear); teach.wear(wear); seen = null; items = null; plan = null; session = askedAt = lastBeat = now; out.ctrl("start", session);
        if (fresher.isEmpty()) { at = LIVE; note = "Goes on with " + spell(wear) + "."; } else { calibOn = false; fresh = false; at = WAIT; }
    }
    /** The teaching is over (or he ended it): what was kept, in the learner's words. */
    private void taught(long now) { goAt = 0L; done = teach.end(); at = TAUGHT; out.beep(true); out.say(done.text); }
    private void tryIt(long now) { at = TRY; tryAt = now; tryGo = 0L; tryWon = false; seen = null; out.say("Do it once, after the beep."); }
    private long mid() { return (seen.fromMs + seen.toMs) / 2; }
    private void mark(String said, String name) { if (whichWatch()) for (int i = watched.size() - 1; i >= 0; i--) if (watched.get(i).fromMs == seen.fromMs) { watched.get(i).said = said; watched.get(i).name = name; return; } }
    private boolean whichWatch() { return at == WATCH || at == WHICH && whichBack == WATCH; }
    private void endWatch(long now) { if (whichWatch()) { if (!watched.isEmpty()) teach.watched(watchAt, now, wear, watched); watched.clear(); } }
    /** An answer can be given: something was recognised a moment ago and not answered yet. */
    boolean guessShown(long now) { return seen != null && !answered && now - seenAt < SHOW_MS && (at == LIVE || at == WATCH || at == TRY && tryWon); }
    static String nth(int n) { String[] w = { "", "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth" }; return n > 0 && n < w.length ? w[n] + " time" : n + " times"; }
    private String line(BodyTeach.Seen g) { return !g.text.isEmpty() ? g.text : g.count > 0 ? g.name + ", " + nth(g.count) : g.name; }
    /** Asks the learner what it saw; a new one is one that lies after the last. */
    private void look(long now) {
        BodyTeach.Seen g = teach.guess(now); if (g == null || g.name == null || g.toMs < begunAt) return; boolean same = seen != null && g.fromMs < seen.toMs; if (same && (answered || g.name.equals(seen.name) && g.toMs == seen.toMs)) return;
        if (at == TRY && (tryGo == 0L || g.toMs < tryGo)) return;
        if (at == WATCH) { BodyTeach.Mark m = null; if (same) for (BodyTeach.Mark x : watched) if (x.fromMs == seen.fromMs) m = x; if (m == null) { m = new BodyTeach.Mark(); watched.add(m); } m.fromMs = g.fromMs; m.toMs = g.toMs; m.sure = g.sure; m.name = g.name; }
        seen = g; seenAt = now; answered = false;
        if (at == TRY && !tryWon) { tryWon = true; out.beep(true); out.say(g.name.equals(tryName) ? "That was " + g.name + "." : "I took it for " + g.name + "."); }
    }
    private void start(long now) {
        session = begunAt = now; askedAt = lastBeat = now; for (int i = 0; i < 4; i++) dev[i] = new Dev(); calibrated = false; fresh = false; fresher = ""; calibOn = false; calib = ""; result = null; at = WAIT; seen = null; plan = null; tryName = ""; watched.clear();
        out.picture("stand"); desk.wear(wear); teach.wear(wear); out.ctrl("start", session);
    }
    /** Ends the session (nothing is sent when none runs). */
    void stop(long now, String why) {
        halt(now);
        if (on()) { out.ctrl("stop", session); session = 0L; note = why.isEmpty() ? "Stopped. The straps go back to normal." : why; }
        at = PUTON; calibrated = false; calibOn = false; out.picture("stand");
    }
    /** Whatever runs on the page ends: a test is thrown away, a teaching keeps what it has, a watch is written down. */
    private void halt(long now) { if (at == RUN) { if (plan != null && plan.teach) { goAt = 0L; teach.end(); } else desk.cancel(); } endWatch(now); }
    private String hang() { boolean a = worn(0), b = worn(1); return a && b ? "Stand still. Arms down." : a ? "Stand still. Left arm down." : b ? "Stand still. Right arm down." : "Stand still. Upright."; }
    private void standing(long now) { at = CALIB; calibOn = false; walkSaid = false; calib = ""; standAt = now + SPEAK_MS; out.say(hang()); }

    // ------------------------------------------------------------------ the clock (every 40 to 120 ms)
    /** calibText = BodySolver.calib(). */
    void tick(long now, String calibText) {
        if (!on()) return;
        if (now - begunAt > MIN * 60000L) { stop(now, "The 30 minutes are over. START begins again."); out.say("The thirty minutes are over."); return; }
        if (now - lastBeat >= BEAT_MS) { lastBeat = now; out.ctrl("beat", session); }
        heard = word(calibText).equals("ready") ? rest(calibText) : "";
        if (at == WAIT && liveCount(now) == wear.length()) at = STAND;      // everything he wears sends
        if (at == LIVE || at == WATCH || at == TRY) look(now);
        if (at == TRY && tryGo == 0L && now - tryAt >= SPEAK_MS) { tryGo = now; out.beep(false); }
        if (at == CALIB) calibTick(now, calibText == null ? "" : calibText.trim());
        else if (at == RUN) runTick(now);
    }

    private void calibTick(long now, String c) {
        if (!calibOn) { if (now < standAt) return; calibOn = true; walkAt = 0L; out.beep(false); out.calib(now, fresh); calib = "stand"; return; }
        calib = c; String w = word(c);
        if (w.equals("walk")) { if (!walkSaid) { walkSaid = true; walkAt = now; out.say(worn(0) || worn(1) ? "Now walk about, arms loose. To and fro is fine." : "Now walk about. To and fro is fine."); } }
        else if (w.equals("ready")) { calibrated = true; calibOn = false; fresh = false; fresher = ""; at = LIVE; desk.setup(now); out.beep(true); out.say(memory ? "Ready. Set up from last time." : "Ready. This is you."); out.picture("live"); }
    }
    /** "stand", "walk" or "ready", and the rest of the solver's text. */
    static String word(String c) { if (c == null) return ""; String s = c.trim().toLowerCase(Locale.UK); return s.startsWith("ready") ? "ready" : s.startsWith("walk") ? "walk" : s.startsWith("stand") ? "stand" : ""; }
    static String rest(String c) { String w = word(c); if (w.isEmpty()) return c == null ? "" : c.trim(); String r = c.trim().substring(w.length()).replaceFirst("^[\\s:,;.|-]+", "").trim(); return r.isEmpty() ? "" : r.substring(0, 1).toUpperCase(Locale.UK) + r.substring(1); }

    private void run(long now) { if (plan == null || plan.cues.isEmpty()) return; runAt = now; cue = -1; cueShow = "Get ready"; go = false; speaking = false; rep = 0; at = RUN; goAt = 0L; if (plan.teach) teach.begin(plan.name); }
    /** The voice has finished: the quiet before the next beep is kept, however slow the voice was. */
    void spoke(long now) { if (!speaking) return; speaking = false; if (at != RUN || cue + 1 >= plan.cues.size() || plan.cues.get(cue + 1).type != BodyDesk.GO) return; long want = now + QUIET_MS - plan.cues.get(cue + 1).atMs; if (want > runAt) runAt = want; }
    private void runTick(long now) {
        if (speaking && now - saidAt > 12000L) speaking = false;      // the voice never said that it ended
        if (speaking && cue + 1 < plan.cues.size() && now - runAt >= plan.cues.get(cue + 1).atMs) runAt = now - plan.cues.get(cue + 1).atMs + 1L;      // still speaking: the next cue waits
        long t = now - runAt;
        while (cue + 1 < plan.cues.size() && plan.cues.get(cue + 1).atMs <= t) {
            BodyDesk.Cue c = plan.cues.get(++cue); boolean late = cue + 1 < plan.cues.size() && plan.cues.get(cue + 1).atMs <= t;      // the phone was busy: only the newest cue is spoken
            if (c.show != null && !c.show.isEmpty()) cueShow = c.show; go = c.type == BodyDesk.GO; if (c.rep > 0) rep = c.rep;
            if (plan.teach && goAt > 0L) { if (now - goAt >= 1000L) teach.rep(goAt, now); goAt = 0L; }      // an example goes from the beep to the next words
            if (plan.teach && c.type == BodyDesk.GO) goAt = now;
            if (c.type == BodyDesk.GO || c.type == BodyDesk.END) { if (!plan.teach) desk.mark(c.type, c.rep, now); if (!late) out.beep(c.type == BodyDesk.END); }
            else if (!late && c.say != null && !c.say.isEmpty() && out.say(c.say)) { speaking = true; saidAt = now; }
        }
        if (t >= plan.totalMs + Math.max(TAIL_MS, Math.round(delayS * 1000) + 1500L)) {      // the picture is 2 s and more behind him: its last seconds are waited for
            if (plan.teach) { taught(now); return; }
            result = desk.finish(now); at = RESULT; if (result == null) { result = new BodyDesk.Result(); result.head = "No result: the test could not be scored."; }
            out.beep(true); out.say(result.head);
        }
    }

    // ------------------------------------------------------------------ what the page shows
    /** The panel under the figure, one JSON object (assets/body/body3d.html, P.panel). */
    String panel(long now) {
        J j = new J(); j.num("scale", scale).str("wear", wear);
        switch (at) {
            case PUTON: j.str("kind", "puton").bool("tags", true).bool("tall", true).str("head", note.isEmpty() ? "What are you wearing?" : note); chips(j, wear); j.str("text", sees()).main("start", "START", false); if (!teach.known().isEmpty()) j.more("knows", "What it knows"); j.more("demo", "Show me the demo"); break;
            case WAIT: {
                int n = liveCount(now), w = 0, all = wear.length(); if (calibrated) j.more("live", "Back to the figure"); for (int i = 0; i < 4; i++) if (worn(i) && dot(i, now).equals("wait")) w++;
                j.str("kind", "wait").bool("tags", true).str("head", w > 0 ? all == 1 ? "Asking your device\u2026" : "Asking your devices\u2026" : n == 0 ? all == 1 ? "It does not send" : "No device sends" : n + " of " + all + " send"); dots(j, now);
                if (w == 0 && n > 0) j.str("text", missing(now)); else if (w == 0 && worn(0) | worn(1) | worn(2)) j.str("text", "Open MG Heart" + (wear.equals("B") || wear.equals("C") ? " " + wear : "") + " once and see that its strap is connected.");
                if (n > 0) j.main("go", "Go on with " + n, false); if (w == 0) { if (n > 0) j.more("again_ask", "Ask again"); else j.main("again_ask", "Ask again", false); } break;
            }
            case STAND: { boolean arms = worn(0) || worn(1); j.str("kind", "stand").str("head", note.isEmpty() ? "Set up: stand still" : note).str("text", (calibrated && !fresher.isEmpty() ? "Only for " + spell(fresher) + ". " : "") + "Stand still for 3 seconds" + (worn(0) && worn(1) ? ", arms down." : worn(0) ? ", your left arm down." : worn(1) ? ", your right arm down." : ", upright.") + (fresh ? " Then walk about for 10 seconds" + (arms ? ", arms loose" : "") + ": to and fro is fine." : wear.length() > 1 ? " If the voice asks for it, walk about for 10 seconds: to and fro is fine." : "") + warn(now)).main("standing", "I am standing still", liveCount(now) == 0); if (calibrated) j.more("live", "Back"); if (memory && !fresh) j.more("fresh", "Set up from new"); break; }
            case CALIB: {
                boolean walk = word(calib).equals("walk"); String r = rest(calib);
                j.str("kind", "calib").str("cue", walk ? worn(0) || worn(1) ? "Walk about, arms loose" : "Walk about" : worn(0) && worn(1) ? "Stand still, arms down" : worn(0) ? "Stand still, left arm down" : worn(1) ? "Stand still, right arm down" : "Stand still, upright").bool("go", calibOn);
                if (walk && r.matches("[0-9]{1,2} more second.*")) j.str("count", r.substring(0, r.indexOf(' ')));
                if (!walk && !calibOn) j.str("count", String.valueOf(Math.max(1, (standAt - now + 999) / 1000)));
                String t = r + (walk && now - walkAt > WALK_MS ? (r.isEmpty() ? "" : "\n") + "It takes long. Let your arms swing, or begin again." : ""); if (!t.isEmpty()) j.str("text", t);
                j.more("setup", "Begin again"); break;
            }
            case LIVE: { String m = missing(now); j.str("kind", "live").bool("views", true).str("note", behind(delayS)); if (liveCount(now) == 0) j.str("lab", "Not live now"); String s = !note.isEmpty() ? note : !m.isEmpty() ? m + (liveCount(now) > 0 ? "\nTaken off? Tap What I wear." : "") : heard; if (memory) s = s.isEmpty() ? "Set up from last time" : s + "\nSet up from last time"; if (!s.isEmpty()) j.str("text", s); guess(j, now); j.mains("teach", "Teach it an action", "tests", "Movement tests"); if (!teach.known().isEmpty()) j.more("watch", "Just watch").more("knows", "What it knows"); j.more("wearing", "What I wear").more("setup", "Set up"); break; }
            case WEARING: j.str("kind", "wearing").bool("tall", true).str("note", behind(delayS)).str("head", note.isEmpty() ? "What are you wearing now?" : note); chips(j, pick); j.str("text", pick.equals(wear) ? "Tap what you put on or took off." : "It goes on without a stop." + (added() ? " For what is new you stand still for 3 seconds." : "")).main("use_wear", "Use these", pick.equals(wear)).more("live", "Back to the figure"); break;
            case TESTS: {
                if (items == null) items = desk.items(); j.str("kind", "tests").bool("tall", true).str("head", "Movement tests").str("text", note.isEmpty() ? (items.isEmpty() ? "No test can be scored with what you wear now." : "Pick one. The voice says every step.") + warn(now) : note).items(items, "t:"); j.more("tune", "Tune").more("live", "Back to the figure"); break;
            }
            case READY: j.str("kind", "ready").str("head", plan.name).str("text", plan.before + (plan.before.isEmpty() ? "" : "\n") + plan.about + "." + (voice ? "" : "\nNo voice on this phone: read the words, move at the beep.") + need(now)).main("run", "Begin", liveCount(now) == 0 || !need(now).isEmpty()); if (plan.other > 0) j.more("other", plan.other + " times instead"); j.more("tests", "All tests"); break;
            case RUN: {
                long t = now - runAt, next = -1; for (int i = cue + 1; i < plan.cues.size(); i++) if (plan.cues.get(i).type == BodyDesk.GO) { next = plan.cues.get(i).atMs; break; }
                j.str("kind", "run").str("note", behind(delayS)).str("cue", t > plan.totalMs ? "Done. One moment\u2026" : cueShow).bool("go", go); if (!go && next > 0 && next - t <= 9000L) j.str("count", String.valueOf(Math.max(1, (next - t + 999) / 1000)));
                j.str("text", (plan.reps > 0 && rep > 0 ? "Number " + rep + " of " + plan.reps + ", " : "") + time(Math.max(0, plan.totalMs - t)) + " left").num("bar", Math.round(Math.min(1.0, t / (double) Math.max(1, plan.totalMs)) * 200) / 200.0).more("endrun", plan.teach ? "End here" : "End this test"); break;
            }
            case RESULT: j.str("kind", "result").str("head", result.head); if (!result.text.isEmpty()) j.str("text", result.text); j.nums(result.nums).main("again", "Again", plan == null); if (!result.compare.isEmpty()) j.more("changed", "What changed"); j.more("tests", "All tests"); break;
            case CHANGED: { StringBuilder b = new StringBuilder(); for (String s : result.compare) { if (b.length() > 0) b.append('\n'); b.append(s); } j.str("kind", "changed").str("head", "What changed").str("text", b.toString()).main("again", "Again", plan == null).more("result", "Back"); break; }
            case TUNE: j.str("kind", "tune").bool("tall", tune.rows.size() > 3).str("head", tune.head).str("text", tune.text).rows(tune.rows); if (tune.offer) j.main("use", "Use it", false).more("keep", "Keep the old"); else j.main("live", "Good", !calibrated); if (tune.changed) j.more("first", "Back to the start"); break;
            case TEACH: {
                List<BodyDesk.Item> l = new java.util.ArrayList<>(); List<BodyTeach.Known> k = teach.known();
                for (int g = 0; g < 2; g++) for (int i = 0; i < BodyTeach.ACTS.length; i++) { BodyTeach.Act a = BodyTeach.ACTS[i]; if (a.fits(wear) != (g == 0)) continue; String say = a.say; for (BodyTeach.Known x : k) if (x.name.equalsIgnoreCase(a.name)) say = "Known from " + x.examples + (x.examples == 1 ? " example" : " examples"); l.add(new BodyDesk.Item(String.valueOf(i), g == 0 ? "Felt by what you wear" : "Hard to feel with what you wear", a.name, say)); }
                j.str("kind", "teach").bool("tall", true).str("head", "Teach it an action").str("text", note.isEmpty() ? "Pick one or type your own. You do it " + BodyTeach.REPS + " times, slowly." : note).items(l, "a:").main("type", "Type a name", false).more("live", "Back to the figure"); break;
            }
            case HOW: j.str("kind", "how").str("head", plan.name).str("text", plan.before + "\n" + BodyTeach.act(plan.name).say + "\n" + cap(plan.about) + ". Move at the beep." + (voice ? "" : "\nNo voice on this phone: read the words.") + warn(now)).main("run", "Begin", liveCount(now) == 0).more("teach", "Another action"); break;
            case TAUGHT: j.str("kind", "taught").str("head", plan == null ? "Taught" : plan.name).str("text", done.text); if (done.ok) j.main("try", "Try it now", liveCount(now) == 0).more("more", "Add more examples"); else { j.main("more", done.kept > 0 ? "Add more examples" : "Do it again", liveCount(now) == 0); if (done.kept > 0) j.more("try", "Try it now"); } j.more("live", "Back to the figure"); break;
            case TRY: {
                boolean over = !tryWon && tryGo > 0L && now - tryGo > TRY_MS; j.str("kind", "try").str("note", behind(delayS)).str("cue", tryWon ? seen.name.equals(tryName) ? "It knew: " + seen.name : "It took it for: " + seen.name : over ? "Not recognised" : tryGo == 0L ? "Get ready" : now - tryGo < 5000L ? "Go: do it once" : "Watching\u2026").bool("go", tryWon ? seen.name.equals(tryName) : tryGo > 0L && !over);
                if (!tryWon) j.str("text", over ? "Do it as you did when you taught it, or add more examples." : tryName + ", as you taught it. The answer comes a few seconds later."); else guess(j, now);
                if (tryWon || over) j.main("try", "Try again", false).more("more", "Add more examples"); j.more("live", "Back to the figure"); break;
            }
            case KNOWS: {
                List<BodyDesk.Item> l = new java.util.ArrayList<>(); for (int i = 0; i < known.size(); i++) { BodyTeach.Known x = known.get(i); l.add(new BodyDesk.Item(String.valueOf(i), "", x.name, x.examples + (x.examples == 1 ? " example" : " examples") + (x.wear.isEmpty() ? "" : ", taught with " + spell(x.wear)) + (x.quality.isEmpty() ? "" : ", " + x.quality))); }
                j.str("kind", "knows").bool("tall", true).str("head", "What it knows").str("text", !note.isEmpty() ? note : known.isEmpty() ? "Nothing yet. Teach it an action first." : "Tap one to rename it, to add examples or to forget it.").items(l, "k:").more("home", "Back"); break;
            }
            case ACTION: { String t = ""; for (BodyTeach.Known x : known) if (x.name.equals(chosen)) t = x.examples + (x.examples == 1 ? " example" : " examples") + (x.quality.isEmpty() ? "" : ", " + x.quality) + "."; j.str("kind", "action").str("head", chosen).str("text", note.isEmpty() ? t : note); if (on() && calibrated) j.main("more", "Add more examples", liveCount(now) == 0); j.more("rename", "Rename").more("forget", "Forget").more("knows", "Back"); break; }
            case FORGET: j.str("kind", "forget").str("head", "Forget '" + chosen + "'?").str("text", "Its examples go for good.").main("forget_yes", "Yes, forget it", false).more("knows", "Keep it"); break;
            case WATCH: {
                java.util.TreeMap<String, Integer> n = new java.util.TreeMap<>(); for (BodyTeach.Mark m : watched) if (!m.name.isEmpty()) { Integer c = n.get(m.name); n.put(m.name, c == null ? 1 : c + 1); } StringBuilder b = new StringBuilder(); for (java.util.Map.Entry<String, Integer> e : n.entrySet()) b.append(b.length() > 0 ? ", " : "").append(e.getKey()).append(' ').append(e.getValue());
                j.str("kind", "watch").str("note", behind(delayS)).bool("tall", watched.size() > 2).str("head", "Just watching").str("text", !note.isEmpty() ? note : liveCount(now) < wear.length() ? missing(now) : watched.isEmpty() ? "Go about your things. What it knows is counted here." : b.toString()); guess(j, now);
                List<String[]> r = new java.util.ArrayList<>(); if (!watched.isEmpty()) { r.add(new String[] { "Time", "What", "Sure" }); java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm:ss", Locale.UK); for (int i = watched.size() - 1; i >= Math.max(0, watched.size() - 30); i--) { BodyTeach.Mark m = watched.get(i); r.add(new String[] { f.format(new java.util.Date(m.fromMs)), m.name.isEmpty() ? "nothing (you said)" : m.name, m.said.isEmpty() ? m.sure + " %" : "you said" }); } }
                j.rows(r).more("live", "End the watch"); break;
            }
            case WHICH: { List<BodyDesk.Item> l = new java.util.ArrayList<>(); for (int i = 0; i < known.size(); i++) if (!known.get(i).name.equals(seen.name)) l.add(new BodyDesk.Item(String.valueOf(i), "", known.get(i).name, "")); j.str("kind", "which").bool("tall", l.size() > 2).str("head", "Not '" + seen.name + "'. Which was it?").items(l, "c:").main("none", "None of these", false).more("unwhich", "Back"); break; }
            default: j.str("kind", "demo").bool("views", true).str("text", "A made-up movement: a man opens a garden door. Yours needs the straps.").main("undemo", "Back", false);
        }
        return j.end();
    }
    /** The devices this test stands on that do not send, in words; "" = all there. */
    private String need(long now) { StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if (plan.needs.indexOf(LETTERS.charAt(i)) >= 0 && !live(i, now)) b.append(b.length() > 0 ? " and " : "").append(NAME[i]); return b.length() == 0 ? "" : "\nIt needs " + b + ", which does not send now."; }
    private String warn(long now) { String m = missing(now); return m.isEmpty() ? "" : "\n" + m; }
    /** "A" or "A and the belt", from letters. */
    static String spell(String w) { StringBuilder b = new StringBuilder(); for (int i = 0; i < w.length(); i++) b.append(i == 0 ? "" : i == w.length() - 1 ? " and " : ", ").append(w.charAt(i) == 'H' ? "the belt" : w.substring(i, i + 1)); return b.toString(); }
    /** What he will see with what he wears. */
    private String sees() { StringBuilder b = new StringBuilder(); String[] p = { "your left forearm", "your right forearm", "your left lower leg", "your chest" }; int last = -1; for (int i = 0; i < 4; i++) if (worn(i)) last = i; for (int i = 0; i < 4; i++) if (worn(i)) b.append(b.length() == 0 ? "" : i == last ? " and " : ", ").append(p[i]); return "Shows " + b + " as you move" + (wear.length() < 4 ? ", and learns what you teach it" : "") + "." + (worn(3) ? " The belt starts by itself." : ""); }
    private boolean added() { for (int i = 0; i < pick.length(); i++) if (wear.indexOf(pick.charAt(i)) < 0) return true; return false; }
    private void chips(J j, String w) { j.key("chips").b.append('['); String[] n = { "Left wrist", "Right wrist", "Left ankle", "Chest belt" }; for (int i = 0; i < 4; i++) { if (i > 0) j.b.append(','); j.b.append(new J().str("id", "w:" + LETTERS.charAt(i)).str("l", i == 3 ? "H10" : LETTERS.substring(i, i + 1)).str("name", n[i]).bool("on", w.indexOf(LETTERS.charAt(i)) >= 0).end()); } j.b.append(']'); }
    private void guess(J j, long now) { if (guessShown(now)) j.key("guess").b.append(new J().str("text", line(seen)).end()); }
    private void dots(J j, long now) { j.key("dots").b.append('['); boolean first = true; for (int i = 0; i < 4; i++) { if (!worn(i)) continue; if (!first) j.b.append(','); first = false; j.b.append(new J().str("l", LETTERS.substring(i, i + 1)).str("name", NAME[i]).str("state", dot(i, now)).str("say", words(i, now)).end()); } j.b.append(']'); }
    static String time(long ms) { long s = (ms + 500) / 1000; return s < 60 ? s + " seconds" : s / 60 + " min" + (s % 60 == 0 ? "" : " " + s % 60 + " s"); }

    /** A small JSON writer. */
    static final class J {
        final StringBuilder b = new StringBuilder("{"); private StringBuilder more;
        J key(String k) { if (b.length() > 1) b.append(','); q(b, k).append(':'); return this; }
        J str(String k, String v) { key(k); q(b, v); return this; }
        J num(String k, double v) { key(k); b.append(v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v)); return this; }
        J bool(String k, boolean v) { key(k); b.append(v); return this; }
        J main(String id, String t, boolean off) { key("main"); b.append(new J().str("id", id).str("text", t).bool("off", off).end()); return this; }
        J more(String id, String t) { if (more == null) more = new StringBuilder(); else more.append(','); more.append(new J().str("id", id).str("text", t).end()); return this; }
        J nums(List<String[]> n) { key("nums"); b.append('['); for (int i = 0; i < Math.min(3, n.size()); i++) { if (i > 0) b.append(','); b.append(new J().str("v", n.get(i)[0]).str("k", n.get(i)[1]).end()); } b.append(']'); return this; }
        J rows(List<String[]> n) { if (n.isEmpty()) return this; key("rows"); b.append('['); for (int i = 0; i < n.size(); i++) { b.append(i > 0 ? ",[" : "["); for (int k = 0; k < n.get(i).length; k++) { if (k > 0) b.append(','); q(b, n.get(i)[k]); } b.append(']'); } b.append(']'); return this; }
        J mains(String a, String t, String b2, String u) { key("mains"); b.append('[').append(new J().str("id", a).str("text", t).end()).append(',').append(new J().str("id", b2).str("text", u).end()).append(']'); return this; }
        J items(List<BodyDesk.Item> l, String pre) { key("list"); b.append('['); String g = ""; boolean first = true; for (BodyDesk.Item i : l) { if (!i.group.equals(g)) { g = i.group; if (!first) b.append(','); first = false; b.append(new J().str("cap", g).end()); } if (!first) b.append(','); first = false; b.append(new J().str("id", pre + i.id).str("name", i.name).str("say", i.say).end()); } b.append(']'); return this; }
        String end() { if (more != null) { key("more"); b.append('[').append(more).append(']'); more = null; } return b.append('}').toString(); }
        static StringBuilder q(StringBuilder b, String s) {
            b.append('"'); for (int i = 0; s != null && i < s.length(); i++) { char c = s.charAt(i); if (c == '"' || c == '\\') b.append('\\').append(c); else if (c == '\n') b.append("\\n"); else if (c < 32 || c == '<' || c == 0x2028 || c == 0x2029) b.append(String.format(Locale.US, "\\u%04x", (int) c)); else b.append(c); }
            return b.append('"');
        }
    }
}
