package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the run that is missing: what is wanted, what counts as held, his tick both ways, the one line on Today, and source guards for the doors. Synthetic data only.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

public final class RunsAsk1511Test {
    private RunsAsk1511Test() {}
    static String src(String f) throws Exception { return T.text("app/src/main/java/com/noop/mgecg/" + f); }
    static final long T0 = (RunsAsk.KIT1_SINCE_S + 5L * 86400L) * 1000L, MIN = 60000L, H = 3600000L;
    static RunsAsk.Run r(String c, String s, long ms) { return new RunsAsk.Run(c, s, ms); }
    static List<RunsAsk.Run> l(RunsAsk.Run... x) { return new ArrayList<>(Arrays.asList(x)); }
    static RunsAsk.Step step(String rung, int s, long ms) { RunsAsk.Step x = new RunsAsk.Step(); x.rung = rung; x.seconds = s; x.ms = ms; return x; }
    static LeadPacket pk(String run, String letter, long at, int beats) { LeadPacket p = new LeadPacket(); p.run = run; p.letter = letter; p.role = TriGo.role(run, letter); p.triAt = at; p.startMs = at; p.cleanBeats = beats; return p; }
    static Map<String, String> note(String... kv) { Map<String, String> m = new HashMap<>(); for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]); return m; }
    static RunsAsk.Item it(RunsAsk.In in, String id) { return RunsAsk.of(RunsAsk.items(in, T0 + 10 * H), id); }

    public static void main(String[] a) throws Exception {
        T.suite("RunsAsk1511Test"); TimeZone utc = TimeZone.getTimeZone("UTC");
        // ---- nothing held yet
        RunsAsk.In in = new RunsAsk.In(); List<RunsAsk.Item> li = RunsAsk.items(in, T0); StringBuilder o = new StringBuilder(); for (RunsAsk.Item i : li) o.append(i.id).append(i.state).append(' ');
        T.eq("order and state", "evening0 step0 ankle1 breath1 L12 L22 L32 LS2 L92 L72 L82 ", o.toString());
        T.eq("the first question", "evening", RunsAsk.next(li).id); T.eq("0 of 1", "0 of 1 done", RunsAsk.next(li).count()); T.ok("the next rung by name", it(in, "step").why.endsWith("Next: strap A at 100 ohm.")); T.eq("the gel-pad session wants its one recording", 1, it(in, "evening").want);
        T.eq("the page's line", "Missing: Gel-pad session. 0 of 1 done.", RunsAsk.progress(li)); T.eq("opens at", "evening", RunsToDo.CARDS[RunsAsk.nextOpen(li)].id);
        StringBuilder ids = new StringBuilder(); for (int c : RunsAsk.ORDER) ids.append(RunsAsk.place(c)).append(RunsToDo.CARDS[c].id).append(' '); T.eq("cards", "1evening 2step 3ankle 4breath ", ids.toString());
        for (String c : new String[] { "L10", "L11", "L12a", "L12", "L4", "L5", "L6", "LBV3" }) T.eq(c + ": no word", "", RunsAsk.enoughLine(c));
        T.eq("L1 by hand", "You have enough of these. Run it if you like.", RunsAsk.enoughLine("L1")); T.ok("L7, L8 say why", RunsAsk.enoughLine("L8").startsWith("Tried before and not reliable."));
        for (String c : RunsAsk.HELD) T.ok("still a chip: " + c, LeadNext.hands(c));
        // ---- cell steps from the notes
        Map<Long, Map<String, String>> n = new HashMap<>(); long s0 = T0 / 1000L;
        n.put(s0, note("kit1_s", "421", "kit1_rung", "A100")); n.put(s0 + 1000, note("kit1_s", "420")); n.put(s0 + 2000, note("kit1_s", "190", "kit1_rung", "A300"));
        n.put(s0 + 3000, note("cellstep_inputs", "cell 1560.0 mV; R1 100000 ohm; R2 201.40 ohm; offset 0.60 ohm", "cellstep_edges", "on 3/3 off 3/3 clean 6 clipped 0 chatter 0"));
        n.put(s0 + 4000, note("cellstep_inputs", "cell 1560.0 mV; R1 100000 ohm; R2 440.00 ohm; offset 0.60 ohm", "cellstep_edges", "on 3/3 off 3/3 clean 6 clipped 0 chatter 0"));
        n.put(s0 + 5000, note("kit1_s", "421", "kit1_rung", "A400", "cellstep_edges", "on 1/3 off 1/3 clean 2 clipped 0 chatter 0"));
        n.put(s0 + 6000, note("lead_run", "L1")); n.put(RunsAsk.KIT1_SINCE_S - 100, note("kit1_s", "421", "kit1_rung", "A200")); n.put(s0 + 7000, note("kit1_s", "421", "kit1_rung", "none")); n.put(s0 + 8000, note("kit1_s", "x", "kit1_rung", "junk"));
        List<RunsAsk.Step> st = RunsAsk.steps(n); o = new StringBuilder(); for (RunsAsk.Step s : st) o.append(s.rung.isEmpty() ? "?" : s.rung).append(s.full() ? "+ " : "- ");
        T.eq("rung and full: asked when not known, short and edgeless runs do not count, older tests are not seen", "A100+ ?+ A300- A200+ ?+ A400- none+ ?- ", o.toString());
        in.steps = st; RunsAsk.Item q = it(in, "step"); T.eq("two rungs held", "2 of 6 done", q.count()); T.ok("next is 300", q.why.endsWith("strap A at 300 ohm.")); T.eq("no live record but six edges read later", true, edgesOnly());
        in.steps = new ArrayList<>(); for (String k : new String[] { "A100", "A100", "A200", "A300", "A400", "ADRY" }) in.steps.add(step(k, 420, T0)); T.eq("a repeat and the dry one do not fill up the six", "4 of 6 done", it(in, "step").count());
        in.marks.put("B100", new long[] { T0, 0 }); in.marks.put("C100", new long[] { T0, 0 }); T.eq("B and C by his tap: done", RunsAsk.ENOUGH, it(in, "step").state); T.eq("then the evening", "evening", RunsAsk.next(RunsAsk.items(in, T0)).id);
        // ---- his tick wins, both ways
        long now = T0 + H; long[] m = RunsAsk.tap(true, true, null, now); in.marks.put("step", m); T.eq("undo of a counted card: the count starts again", "0 of 6 done", it(in, "step").count()); T.eq("and it is asked again", RunsAsk.MISSING, it(in, "step").state);
        in.steps.add(step("A100", 420, now + H)); T.eq("a newer run counts", "1 of 6 done", it(in, "step").count());
        m = RunsAsk.tap(false, false, m, now + 2 * H); in.marks.put("step", m); T.ok("his tick closes it", it(in, "step").state == RunsAsk.ENOUGH && it(in, "step").count().equals("marked done by you"));
        in.marks.put("step", RunsAsk.tap(true, false, m, now + 3 * H)); T.eq("taking his own tick back keeps the count", "1 of 6 done", it(in, "step").count());
        in.marks.put("A100", RunsAsk.tap(true, RunsAsk.rungSeen(in, "A100"), null, now + 3 * H)); T.eq("a rung he takes out", "0 of 6 done", it(in, "step").count());
        // ---- the lead runs
        List<RunCheck.Rec> rec = new ArrayList<>(); RunCheck.Rec rc = new RunCheck.Rec(); rc.run = "L1"; rc.triAt = T0; rc.step = RunsToDo.BOUT; rec.add(rc);
        List<LeadPacket> ps = new ArrayList<>(Arrays.asList(pk("L1", "A", T0, 100), pk("L1", "C", T0, 90), pk("L1", "A", T0 + H, 100), pk("L1", "A", T0 + 2 * H, 100), pk("L1", "C", T0 + 2 * H, 20)));
        List<RunsAsk.Run> f = RunsAsk.finished(ps, rec); T.ok("only a run with every strap and enough beats", f.size() == 1 && f.get(0).step.equals("td_bout") && f.get(0).ms == T0); T.ok("null lists", RunsAsk.finished(null, null).isEmpty() && RunsAsk.steps(null).isEmpty());
        T.eq("pair: run 1 only", 1, RunsAsk.pair(l(r("L1", "td_ra1", T0)), "td_ra1", "td_ra2", 0, T0 + H)); T.eq("run 1 alone goes stale", 0, RunsAsk.pair(l(r("L1", "td_ra1", T0)), "td_ra1", "td_ra2", 0, T0 + 7 * H));
        T.eq("both", 2, RunsAsk.pair(l(r("L1", "td_ra1", T0), r("L1", "td_ra2", T0 + 8 * MIN)), "td_ra1", "td_ra2", 0, T0 + 90 * H)); T.eq("run 2 alone is none", 0, RunsAsk.pair(l(r("L1", "td_ra2", T0)), "td_ra1", "td_ra2", 0, T0 + H)); T.eq("run 2 before run 1 is no pair", 1, RunsAsk.pair(l(r("L1", "td_ra2", T0), r("L1", "td_ra1", T0 + MIN)), "td_ra1", "td_ra2", 0, T0 + H));
        // ---- the evening
        T.eq("an ordinary L1 is not the start of an evening", 0, RunsAsk.evening(l(r("L1", "", T0)), null, 0, T0 + H)); T.eq("its own L1 is", 1, RunsAsk.evening(l(r("L1", "r1", T0)), null, 0, T0 + H)); T.eq("an L1 before the first LBV3 counts with it", 2, RunsAsk.evening(l(r("L1", "", T0), r("LBV3", "", T0 + 30 * MIN)), null, 0, T0 + H));
        T.eq("without the L1 two are held", 2, RunsAsk.evening(l(r("LBV3", "r2", T0), r("LBV3", "r4", T0 + 20 * MIN)), null, 0, T0 + H)); T.eq("a breath-hold L1 is no reference", 2, RunsAsk.evening(l(r("L1", "td_bout", T0 - MIN), r("LBV3", "r2", T0), r("LBV3", "r4", T0 + 20 * MIN)), null, 0, T0 + H));
        List<RunsAsk.Run> ev = l(r("L1", "r1", T0), r("LBV3", "r2", T0 + 30 * MIN), r("LBV2", "r3", T0 + 40 * MIN), r("LBV3", "r4", T0 + 55 * MIN)); T.eq("complete, also weeks later", 3, RunsAsk.evening(ev, null, 0, T0 + 900 * H)); T.eq("undone: starts again", 0, RunsAsk.evening(ev, null, T0 + 2 * H, T0 + 3 * H));
        T.eq("runs of two evenings are not one", 1, RunsAsk.evening(l(r("L1", "r1", T0), r("LBV3", "r2", T0 + 30 * MIN), r("LBV3", "r2", T0 + 24 * H)), null, 0, T0 + 25 * H)); T.eq("its own ticks count", 2, RunsAsk.evening(l(), new long[] { T0, T0 + MIN, 0 }, 0, T0 + H));
        T.eq("a tick and its run are one", 2, RunsAsk.evening(l(r("L1", "r1", T0), r("LBV3", "r2", T0 + 30 * MIN)), new long[] { T0 + MIN, T0 + 33 * MIN, 0 }, 0, T0 + H));
        RunsAsk.In e2 = new RunsAsk.In(); e2.runs = l(r("L1", "pd_l1", T0 + 9 * H)); T.eq("a session that has begun is asked first", "evening", RunsAsk.next(RunsAsk.items(e2, T0 + 10 * H)).id);
        String k = RunsAsk.keep("", ev, RunsAsk.eveningDone(ev, 0)); T.eq("a whole evening outlives the packet folder", 3, RunsAsk.evening(RunsAsk.kept(k), null, 0, T0 + 900 * H)); T.eq("kept once", k, RunsAsk.keep(k, ev, RunsAsk.eveningDone(ev, 0)));
        k = RunsAsk.keep(k, l(r("L1", "td_ra1", T0), r("L1", "td_ra2", T0 + MIN), r("L1", "", T0)), 0); T.eq("and the runs of a pair", 2, RunsAsk.pair(RunsAsk.kept(k), "td_ra1", "td_ra2", 0, T0 + 900 * H)); T.eq("plain runs are not kept", 3, RunsAsk.kept(k).size()); T.ok("rubbish", RunsAsk.kept("x\n;;\nL1;;z").isEmpty() && RunsAsk.kept(null).isEmpty());
        // ---- all done
        RunsAsk.In all = new RunsAsk.In(); all.marks.put("step", new long[] { 1, 0 }); all.marks.put("evening", new long[] { 1, 0 }); li = RunsAsk.items(all, T0);
        T.ok("nothing is missing", RunsAsk.next(li) == null && RunsAsk.nextOpen(li) == -1 && RunsAsk.line(li).equals("Nothing is missing. You have enough of every run.")); T.eq("the optional ones are named", RunsAsk.NOTHING + " 2 optional cards are left.", RunsAsk.progress(li));
        T.eq("done, in the order of the cards", "[false, true, false, true]", Arrays.toString(RunsAsk.done(li)));
        // ---- Today
        long d = RunsAsk.dayStart(T0, utc, 0), nine = d + 9 * H;
        T.ok("from 09:00", RunsAsk.today(nine, utc, true, false, 0, 0, 0, 0) && !RunsAsk.today(nine - 1, utc, true, false, 0, 0, 0, 0)); T.ok("to 21:00", RunsAsk.today(d + 21 * H - 1, utc, true, false, 0, 0, 0, 0) && !RunsAsk.today(d + 21 * H, utc, true, false, 0, 0, 0, 0));
        T.ok("switch off, a reading runs, two cards are up", !RunsAsk.today(nine, utc, false, false, 0, 0, 0, 0) && !RunsAsk.today(nine, utc, true, true, 0, 0, 0, 0) && !RunsAsk.today(nine, utc, true, false, 0, 0, 0, 2) && RunsAsk.today(nine, utc, true, false, 0, 0, 0, 1));
        T.ok("not in the first minute after a reading", !RunsAsk.today(nine, utc, true, false, nine - 59000, 0, 0, 0) && RunsAsk.today(nine, utc, true, false, nine - 60000, 0, 0, 0));
        T.ok("once a day", RunsAsk.today(nine + 2 * MIN, utc, true, false, 0, nine, 0, 0) && !RunsAsk.today(nine + 6 * MIN, utc, true, false, 0, nine, 0, 0) && RunsAsk.today(nine + 24 * H, utc, true, false, 0, nine, 0, 0));
        T.ok("not today, not this week", !RunsAsk.today(nine + H, utc, true, false, 0, 0, RunsAsk.dayStart(nine, utc, 1), 0) && RunsAsk.today(nine + 24 * H, utc, true, false, 0, nine, RunsAsk.dayStart(nine, utc, 1), 0) && !RunsAsk.today(nine + 6 * 24 * H, utc, true, false, 0, nine, RunsAsk.dayStart(nine, utc, 7), 0) && RunsAsk.today(nine + 7 * 24 * H, utc, true, false, 0, nine, RunsAsk.dayStart(nine, utc, 7), 0));
        // ---- words and doors
        String ui = src("RunsAskUi.java"), so = src("RunsAskStore.java"), pg = src("RunsToDoPage.java"), lp = src("LeadPage.java"), ha = src("HealthActivity.java"), sl = src("SimLabSheet.java"); StringBuilder w = new StringBuilder(); for (RunsAsk.Item i : RunsAsk.items(new RunsAsk.In(), T0)) w.append(i.name).append(i.why).append(i.count()); w.append(RunsAsk.todayLine(RunsAsk.next(RunsAsk.items(new RunsAsk.In(), T0))));
        T.ok("no long dash, no pressure", w.indexOf("\u2014") < 0 && w.indexOf("\u2013") < 0 && !w.toString().matches("(?is).*\\b(must|should|overdue|late|failed)\\b.*")); T.ok("no notification, no strap command, no database", !(ui + so).contains("Notification") && !(ui + so).contains("requestS") && !(ui + so).contains("SQLite") && !(ui + so).contains("DayLog"));
        T.ok("the button opens that card", ui.contains("RunsToDoPage.openAt(a, p, card)") && ui.contains("RunsToDoPage.openAt(a, null, it.id)") && pg.contains("RunsAsk.cardIndex(c)"));
        T.ok("card and page ask by the new rule", UpdateCheckTest.un1511(lp).contains("MOST USEFUL NEXT") && lp.contains("ask.paint(!sn.isEmpty(), next, why);") && lp.contains("ask1511.paint(false, nextLine, nextWhy);") && lp.contains("small(\"Repeat a run\", false)") && lp.contains("small(\"Do a set  \u203a\", true)"));
        T.ok("the rung is asked in the form of the cell steps", sl.contains("RunsAskUi.stepForm(a, box, startSec, dir);") && RunsAsk.FULL_S > 360 && RunsAsk.FULL_S < 425); T.ok("Today and its switch, copy A only", ha.contains("RunsAskUi.today(this, col);") && ha.contains("if (RunsAskStore.here()) c.addView(toggleRow(RunsAsk.SWITCH, up, RunsAsk.KEY, true)") && so.contains("return !CopyB.B && !CopyB.H;"));
        for (String x : new String[] { src("RunsAsk.java"), ui, so, pg, src("RunsToDo.java") }) T.ok("no strap command, no delete, no long dash in these files", !x.contains("Protocol.") && !x.contains(".delete(") && !x.contains("writeCharacteristic") && x.indexOf('\u2014') < 0);
        T.ok("the notes' own words are what the analysis writes", src("CellStepFit.java").contains("R2 %.2f ohm; offset %.2f ohm") && src("CellStepFit.java").contains("\"on %d/3 off %d/3 clean"));
        System.exit(T.done());
    }
    static boolean edgesOnly() { RunsAsk.Step s = new RunsAsk.Step(); s.seconds = 0; s.edges = 6; return s.full(); }
}
