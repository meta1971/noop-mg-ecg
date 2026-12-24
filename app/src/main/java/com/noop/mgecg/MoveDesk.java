package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) only the tests the worn devices can score are listed.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) results carry their set-up; the tuner's text also says what it can not correct.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) the desk between the page 'My body, live' and the movement tests: MoveTest's cues, MoveScore's result, MoveStore's lines, MoveTuner's proposal, in the plain data of BodyDesk.
//   It decides nothing: no limit, no score and no sentence about a movement is made here. Runs on the page's work thread.


import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

final class MoveDesk implements BodyDesk {
    private final File dir; private String tune; private final String first = new BodyTune().toString();
    private MoveTest test; private int asked; private MoveScore.Rec rec; private MoveTuner.Proposal offer; private long setup; private String wear = "ABCH";

    /** dir = the app's private files; line = the tuner's line in use ('' = the start values). */
    MoveDesk(File dir, String line) { this.dir = dir; tune = BodyTune.parse(line).toString(); }

    @Override public void wear(String letters) { wear = letters; }
    @Override public List<Item> items() {
        List<Item> l = new ArrayList<>(); List<MoveScore.Result> old = results(null);
        for (int kind = 0; kind < 2; kind++) for (MoveTest t : MoveTest.all(wear)) if ((t.kind == MoveTest.KNOWN) == (kind == 0)) {
            int n = 0; for (MoveScore.Result r : old) if (r.test.equals(t.id) && r.scored()) n++;
            l.add(new Item(t.id, kind == 0 ? "Hold a pose: these also feed the tuner" : "The same movement again and again", t.name, t.about(5) + (n == 0 ? "" : ", done " + (n == 1 ? "once" : n + " times"))));
        }
        return l;
    }
    private List<MoveScore.Result> results(String id) { try { return MoveStore.all(dir, id); } catch (Exception e) { return new ArrayList<>(); } }

    @Override public Plan plan(String id, int reps) {
        MoveTest t = MoveTest.of(id); if (t == null) return null; int[] c = t.choices(); int n = c[0]; for (int x : c) if (x == reps) n = x;
        Plan p = new Plan(); p.id = t.id; p.name = t.name; p.before = t.setup + "\n" + t.by(); p.about = t.about(n); p.reps = n; p.needs = t.devices; for (int x : c) if (x != n) p.other = x;
        for (MoveTest.Cue q : t.plan(n)) { p.cues.add(new Cue(Math.round(q.at * 1000), q.type, q.n, q.say, q.show)); p.totalMs = Math.round(q.at * 1000); }
        if ("AB".equals(t.devices) && t.kind == MoveTest.REPEAT) p.needs = "A";      // the turn: read from either wrist
        test = t; asked = n; rec = new MoveScore.Rec(); times.setLength(0); return p;
    }
    @Override public void snap(long tMs, double[] a, double[] m, boolean[] have, String page) { if (rec != null) rec.add(tMs, a, m, have, page); }
    private long t0; private final StringBuilder times = new StringBuilder();      // the first beep, then every beep and end after it in ms
    @Override public void mark(int type, int rep, long nowMs) { if (rec == null) return; if (type == GO || type == END) { if (times.length() == 0) { t0 = nowMs; times.append(" t0=").append(nowMs); } times.append(type == GO ? " g" : " e").append(rep).append('=').append(nowMs - t0); } if (type == GO) rec.go(rep, nowMs); else if (type == END) rec.end(rep, nowMs); }
    @Override public void cancel() { rec = null; times.setLength(0); }
    @Override public void setup(long id) { setup = id; }

    @Override public Result finish(long nowMs) {
        if (test == null || rec == null) return null; MoveScore.Rec x = rec; rec = null; TeachDesk.say("test id=" + test.id + " wear=" + wear + times); times.setLength(0); MoveScore.Result r = MoveScore.score(test, x, asked, tune); r.setup = setup; Result o = new Result();
        o.head = r.line; for (String s : r.nums) o.nums.add(split(s));
        if (!r.scored()) return o;
        try { String c = MoveScore.compare(r, results(test.id), TimeZone.getDefault()); if (!c.isEmpty()) o.compare.add(c); before(o, r); } catch (RuntimeException e) { /* the result stands without it */ }
        try { MoveStore.add(dir, r, x); } catch (Exception e) { o.text = "It could not be saved on the phone."; }
        return o;
    }
    /** The run before this one, as it was said then. */
    private void before(Result o, MoveScore.Result r) { MoveScore.Result b = null; for (MoveScore.Result q : results(test.id)) if (q.startMs < r.startMs && q.scored()) b = q; if (b != null) o.compare.add("The run before (" + new java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.UK).format(new java.util.Date(b.startMs)) + "): " + b.line); }

    /** "they differ by 6\u00b0" as {6\u00b0, they differ by}. */
    static String[] split(String s) { int i = 0; while (i < s.length() && !Character.isDigit(s.charAt(i))) i++; if (i > 0 && i < s.length() && s.charAt(i - 1) == '-') i--; return i == 0 || i == s.length() ? new String[] { s, "" } : new String[] { s.substring(i), s.substring(0, i).trim() }; }

    @Override public Tune tune() {
        Tune t = new Tune(); t.changed = !tune.equals(first); BodyTune now = BodyTune.parse(tune); double[] h = new double[4], d = new BodyTune().headDeg; for (int i = 0; i < 4; i++) h[i] = now.headDeg[i] - d[i];
        offer = MoveTuner.propose(results(null), tune, now.mount, h, wear); t.offer = offer.any(); t.head = t.offer ? "A small correction would help" : "Nothing to change"; t.text = offer.line() + rest();
        if (t.offer) {
            t.rows.add(new String[] { "Error on poses kept aside", "now", "expected" });
            for (MoveTuner.Change c : offer.of) if (c != null && c.adopt) { if (c.turnDeg != 0) t.rows.add(new String[] { MoveScore.DEV[c.dev], MoveScore.deg(c.before), MoveScore.deg(c.after) }); if (c.aimDeg != 0) t.rows.add(new String[] { MoveScore.DEV[c.dev] + ", direction", MoveScore.deg(c.aimBefore), MoveScore.deg(c.aimAfter) }); }
        } else if (results(null).isEmpty()) t.text = "The tuner learns from the poses you hold. Do 'Arms hanging' and 'Arms level in front' first.";
        return t;
    }
    /** What is not changed, and why; one line for each device. */
    private String rest() {
        StringBuilder b = new StringBuilder();
        for (MoveTuner.Change c : offer.of) { StringBuilder l = new StringBuilder(); for (String s : new String[] { c.adopt ? "" : c.why, c.side, c.aimWhy }) if (!s.isEmpty()) l.append(l.length() > 0 ? "; " : "").append(s); if (l.length() > 0) b.append('\n').append(MoveScore.DEV[c.dev].substring(0, 1).toUpperCase(java.util.Locale.UK)).append(MoveScore.DEV[c.dev].substring(1)).append(": ").append(l).append('.'); }
        return b.toString();
    }
    @Override public String use() {
        if (offer == null || !offer.any()) return null; BodyTune b = BodyTune.parse(tune);
        for (MoveTuner.Change c : offer.of) if (c != null && c.adopt) { if (c.turnDeg != 0) { double[] q = MoveTuner.compose(b.mount[c.dev], c.turn); for (int k = 0; k < 4; k++) b.mount[c.dev][k] = q[k]; } b.headDeg[c.dev] += c.aimDeg; }
        String why = offer.line(); offer = null; return take(BodyTune.parse(b.toString()).toString(), why);
    }
    @Override public String back() { offer = null; return tune.equals(first) ? null : take(first, "Back to the start."); }
    private String take(String line, String why) {
        if (line.equals(tune)) return null; long now = System.currentTimeMillis();
        try { if (MoveStore.tunes(dir).isEmpty()) MoveStore.tune(dir, now, first, "The start values."); MoveStore.tune(dir, now, line, why); } catch (Exception e) { return null; }      // every version is kept; one that cannot be noted is not used
        tune = line; return line;
    }
}
