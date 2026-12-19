package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW. HypothesisBank: the seeds of the 0.146.0 brief, a candidate dropped at its first mismatch and never revived, ambiguous
//   predictions skipped, SETTLED only with one candidate left and two agreeing readings, the version space of the AF rule, bisection halving the live range, and the state
//   rebuilt exactly from the battery_bank.csv rows (resumable). FIX146 (review B3): a reading that decides nothing supports no candidate (the reviewer's reproduction), the I / U flag of
//   each row carried through replay.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HypothesisBankTest {
    private HypothesisBankTest() {}

    static Map<String, Double> afs(double cv, double sd1n, double ratio) { Map<String, Double> m = new LinkedHashMap<>(); m.put("CV", cv); m.put("SD1N", sd1n); m.put("RATIO", ratio); return m; }

    public static void main(String[] a) throws Exception {
        T.suite("HypothesisBankTest");
        HypothesisBank b = HypothesisBank.seeded(); b.fixClock(1797300000000L);
        // seeds (BRIEF: n1 end (30278, 30299]; result 6 t [9.9, 11.9) %, K 3-5, window open; N floor-8 / round-2; G7 T (6501, 6608]; 119 / 118 identities)
        HypothesisBank.Item n1 = b.item("N1END");
        T.eq("N1END: four classes on the 8-ms grid", 4, n1.cands.size());
        T.near("N1END: from 30278", 30278, n1.cands.get(0).lo, 0); T.near("N1END: to 30299", 30299, n1.cands.get(3).hi, 0);
        T.eq("N1END: inner edges 30280 / 30288 / 30296", "30280 30288 30296", (int) n1.cands.get(1).lo + " " + (int) n1.cands.get(2).lo + " " + (int) n1.cands.get(3).lo);
        HypothesisBank.Item r6 = b.item("RES6");
        T.eq("RES6: 3 threshold classes (edges 10.4 / 11.2 %) x K 3-5 x 2 windows", 18, r6.cands.size());
        T.near("RES6: t from 9.9 %", 9.9, r6.cands.get(0).lo, 1e-9); T.near("RES6: t to 11.9 %", 11.9, r6.cands.get(r6.cands.size() - 1).hi, 1e-9);
        T.eq("NRULE: floor-8 / round-2 x two window ends", 4, b.item("NRULE").cands.size());
        T.ok("NRULE: the two rules of the brief", b.item("NRULE").cand("floor8_W30289") != null && b.item("NRULE").cand("round2_WB30") != null);
        HypothesisBank.Item g7 = b.item("G7T");
        T.near("G7T: from 6501", 6501, g7.cands.get(0).lo, 0); T.near("G7T: to 6608", 6608, g7.cands.get(g7.cands.size() - 1).hi, 0); T.eq("G7T: 14 bins", 14, g7.cands.size());
        for (String id : new String[] { "ID119_N", "ID119_N1", "ID119_F13", "ID119_F17", "ID119_Q", "ID118_8MS", "DET", "REFR", "HRVF", "AFRULE" }) T.ok("item seeded: " + id, b.item(id) != null);
        T.eq("nothing settled at the start", 0, b.settledCount());

        // drop at the first mismatch; ambiguous skipped; settled needs one left + two agreeing readings
        HypothesisBank.Item det = b.item("DET");
        int dr = b.test("r1", "DET", c -> 0.42 >= c.hi ? 1 : 0.42 <= c.lo ? 0 : HypothesisBank.AMBIGUOUS, 1);      // counted at 0.42: T <= 0.42
        T.eq("DET r1: the bins above 0.42 dropped", 7, dr);
        T.ok("DET r1: (0.41, 0.42] survives", det.cand("T_0.41-0.42").alive && !det.cand("T_0.42-0.43").alive);
        T.eq("DET r1: dropped by r1", "r1", det.cand("T_0.48-0.49").droppedBy);
        b.test("r2", "DET", c -> 0.42 >= c.hi ? 1 : HypothesisBank.AMBIGUOUS, 0);      // a contradicting reading on the same bins: those are dropped now
        T.eq("DET r2: the live bins below 0.42 dropped by the contradiction", 0, det.alive().size());
        T.ok("DET: refuted when nothing is left", det.refuted() && !det.settled());
        T.ok("DET: never revived", !det.cand("T_0.48-0.49").alive);
        HypothesisBank.Item id = b.item("ID119_N");
        b.test("r3", "ID119_N", c -> 1, 1);
        T.ok("ID119_N: one agreeing reading is not enough", !id.settled());
        b.test("r4", "ID119_N", c -> HypothesisBank.AMBIGUOUS, 0);
        T.eq("ID119_N: an ambiguous prediction is not a test", 1, id.cand("HOLDS").support);
        b.test("r5", "ID119_N", c -> 1, 1);
        T.ok("ID119_N: settled after two agreeing readings", id.settled());
        T.eq("ID119_N: two readings", 2, id.readings);
        b.test("r6", "ID119_F13", c -> 1, 0);
        T.ok("ID119_F13: a failing identity is refuted", b.item("ID119_F13").refuted());

        // bisection: the boundary between the middle live bins halves them
        HypothesisBank c2 = HypothesisBank.seeded();
        double v = c2.nextParam("REFR");
        T.near("REFR: first split at 240 ms (7 classes below, 8 above)", 240, v, 1e-9);
        int alive0 = c2.item("REFR").alive().size();
        final double dv = v; c2.test("x1", "REFR", c -> dv >= c.hi ? 1 : dv <= c.lo ? 0 : HypothesisBank.AMBIGUOUS, 0);
        T.ok("REFR: one reading halves the live bins (" + c2.item("REFR").alive().size() + " of " + alive0 + ")", c2.item("REFR").alive().size() <= alive0 / 2 + 1);
        int steps = 0; while (c2.item("REFR").alive().size() > 1 && steps < 10) { final double w = c2.nextParam("REFR"); c2.test("y" + steps, "REFR", c -> w >= c.hi ? 1 : w <= c.lo ? 0 : HypothesisBank.AMBIGUOUS, w > 300 ? 1 : 0); steps++; }
        T.ok("REFR: bisection to one bin in at most 5 more readings (" + steps + ")", c2.item("REFR").alive().size() == 1 && steps <= 5);
        T.ok("REFR: the class of the simulated truth (300 ms: counted iff d > 300) is the one left", c2.item("REFR").alive().get(0).lo == 300);
        HypothesisBank.Cand last = c2.item("REFR").alive().get(0); double edge = c2.nextParam("REFR");
        T.ok("REFR: the last class, settled or tested at an edge (" + last.id + ", support " + last.support + ")", c2.item("REFR").settled() ? Double.isNaN(edge) : (edge == last.lo || edge == last.hi));
        T.eq("REFR: the last split singled it out once (FIX146: the readings before split groups, no support)", 1, last.support);
        final double ce = edge; c2.test("z", "REFR", c -> ce >= c.hi ? 1 : ce <= c.lo ? 0 : HypothesisBank.AMBIGUOUS, ce > 300 ? 1 : 0);
        T.ok("REFR: one confirming reading at its edge: settled (two agreeing readings)", c2.item("REFR").settled());

        // version space (AF rule)
        HypothesisBank f = HypothesisBank.seeded();
        Map<String, Double> s1 = new LinkedHashMap<>(); s1.put("CV", 0.20); s1.put("SD1N", 0.25); s1.put("RATIO", 1.8);
        f.narrow("a1", "AFRULE", s1, true);
        Map<String, Double> s2 = new LinkedHashMap<>(); s2.put("CV", 0.10); s2.put("SD1N", 0.30); s2.put("RATIO", 0.5);
        f.narrow("a2", "AFRULE", s2, false);
        HypothesisBank.Item af = f.item("AFRULE");
        T.ok("AFRULE: CV interval narrowed to (0.10, 0.20]", af.cand("CV").alive && Math.abs(af.cand("CV").vlo - 0.10) < 1e-12 && Math.abs(af.cand("CV").vhi - 0.20) < 1e-12);
        T.ok("AFRULE: SD1N dropped (a non-AF reading above an AF one)", !af.cand("SD1N").alive);
        T.ok("AFRULE: RATIO alive", af.cand("RATIO").alive);
        Map<String, Double> s3 = new LinkedHashMap<>(); s3.put("CV", 0.15); s3.put("RATIO", 2.0); f.narrow("a3", "AFRULE", s3, false);
        T.ok("AFRULE: RATIO dropped (non-AF at 2.0 above AF at 1.8)", !af.cand("RATIO").alive);
        T.ok("AFRULE: CV alone after a3, singled out once: not settled on that one reading (DELTA D3)", !af.settled() && af.alive().size() == 1 && af.cand("CV").support == 1);
        Map<String, Double> s4 = new LinkedHashMap<>(); s4.put("CV", 0.16); f.narrow("a4", "AFRULE", s4, false);
        T.ok("AFRULE: the next narrowing of the lone family settles it", af.settled() && af.cand("CV").support == 2);
        T.near("AFRULE: mid theta of CV", (0.16 + 0.20) / 2, f.midTheta("AFRULE", "CV"), 1e-12);

        // resumable: the drained rows rebuild exactly the same state
        List<String> rows = new ArrayList<>(); rows.add(HypothesisBank.HEADER); rows.addAll(b.drain());
        T.ok("rows drained (one per decided candidate)", rows.size() > 10);
        T.eq("a second drain is empty", 0, b.drain().size());
        HypothesisBank rb = HypothesisBank.replay(rows);
        T.eq("replay: same summary as the live bank", b.summary(), rb.summary());
        List<String> rows2 = new ArrayList<>(f.drain()); HypothesisBank rf = HypothesisBank.replay(rows2);
        T.eq("replay: the AF version space too", f.summary(), rf.summary());
        T.near("replay: CV interval hi", af.cand("CV").vhi, rf.item("AFRULE").cand("CV").vhi, 0);
        List<String> half = new ArrayList<>(rows.subList(0, rows.size() / 2)); HypothesisBank hb = HypothesisBank.replay(half);
        T.ok("replay of half the file: an earlier state (resumes where the file ends)", !hb.summary().equals(b.summary()));
        List<String> junk = new ArrayList<>(rows); junk.add("garbage"); junk.add("1,2,3"); junk.add("");
        T.eq("replay skips unknown lines", b.summary(), HypothesisBank.replay(junk).summary());
        T.ok("every row has 9 fields", rows.get(1).split(",", -1).length == 9);

        // FIX146 (review B3): a reading that decides nothing adds no support (the reviewer's reproduction, RtHb): a single step reading must not settle NRULE
        {
            HypothesisBank x = HypothesisBank.seeded(); x.fixClock(1797300000000L);
            x.test("r1", "NRULE", c -> 35, 35);      // regular 859 ms: every candidate predicts 35 (decides nothing)
            T.eq("B3: a reading where every live candidate predicts the same value supports none", 0, x.item("NRULE").cand("round2_W30289").support);
            x.test("r2", "NRULE", c -> c.tag(0).equals("floor") ? 35 : 36, 36);      // regular 840 ms: floor8 35 / round2 36, the strap 36
            T.eq("B3: a reading that splits the rule but not the window singles no candidate out: 2 left, no support", "2 0 0", x.item("NRULE").alive().size() + " " + x.item("NRULE").cand("round2_W30289").support + " " + x.item("NRULE").cand("round2_WB30").support);
            x.test("r3", "NRULE", c -> c.tag(2).equals("W30289") ? 30 : 37, 30);      // ONE step reading decides the window end
            T.ok("B3: one step reading does not settle NRULE (" + x.item("NRULE").state() + ")", !x.item("NRULE").settled() && x.item("NRULE").alive().size() == 1 && x.item("NRULE").cand("round2_W30289").support == 1 && x.item("NRULE").state().startsWith("OPEN"));
            x.test("r4", "NRULE", c -> 30, 30);      // exactly one candidate is live: its agreeing reading counts
            T.ok("B3: one live candidate: the next agreeing reading settles it (one split + one confirmation)", x.item("NRULE").settled() && x.item("NRULE").cand("round2_W30289").support == 2);
            List<String> rr = new ArrayList<>(x.drain());
            T.ok("B3: the T rows carry the flag (U for r1 and r2, I for r3 and r4)", rr.get(0).endsWith(",U") && rr.get(rr.size() - 1).endsWith(",I") && rr.stream().filter(l -> l.contains(",r1,") || l.contains(",r2,")).allMatch(l -> l.endsWith(",U"))
                    && rr.stream().filter(l -> l.contains(",r3,")).allMatch(l -> l.endsWith(",I")));
            HypothesisBank xr = HypothesisBank.replay(rr);
            T.eq("B3: replay honours the flags (same state, same support)", x.summary(), xr.summary());
            T.eq("B3: replay support of the survivor", 2, xr.item("NRULE").cand("round2_W30289").support);
            List<String> legacy = new ArrayList<>(); for (String l : rr) legacy.add(l.substring(0, l.lastIndexOf(',') + 1));      // rows without the flag (judged again from the replayed state)
            T.eq("B3: rows without a flag are judged again from the replayed state (same result)", x.summary(), HypothesisBank.replay(legacy).summary());
            HypothesisBank y = HypothesisBank.seeded();
            y.test("s1", "NRULE", c -> 35, 35); y.test("s2", "NRULE", c -> c.tag(2).equals("W30289") ? 30 : 37, 30);
            T.ok("B3: two readings where only one decided: not settled", !y.item("NRULE").settled());
            T.ok("B3: singles(): its own value among the live ones, or alone", HypothesisBank.singles(new int[] { 1, 2 }, 0, 2) && !HypothesisBank.singles(new int[] { 1, 1, 2 }, 0, 3) && HypothesisBank.singles(new int[] { 1, 1, 2 }, 2, 3)
                    && HypothesisBank.singles(new int[] { 1 }, 0, 1) && !HypothesisBank.singles(new int[] { 1, HypothesisBank.AMBIGUOUS }, 0, 2) && !HypothesisBank.singles(new int[] { 1, 2 }, 0, 3)
                    && !HypothesisBank.informative(new int[] { 1, 1 }, 2));
        }

        // DELTA (review D3): AFRULE (narrow) cannot settle on one deciding reading (the reviewer's RdHb case)
        {
            HypothesisBank vb = HypothesisBank.seeded(); vb.fixClock(1797300000000L);
            vb.narrow("r1", "AFRULE", afs(0.05, 0.05, 0.5), false); vb.narrow("r2", "AFRULE", afs(0.30, 0.40, 3.0), true);
            T.ok("D3: r1 / r2 narrow every family, tell none apart: no support (" + vb.item("AFRULE").state() + ")", vb.item("AFRULE").alive().size() == 3 && vb.item("AFRULE").cand("CV").support == 0);
            vb.narrow("r3", "AFRULE", afs(0.20, 0.01, 0.1), true);
            T.ok("D3: r3, the only reading that tells them apart: CV left with 1 reading, OPEN (" + vb.item("AFRULE").state() + ")", !vb.item("AFRULE").settled() && vb.item("AFRULE").alive().size() == 1 && vb.item("AFRULE").cand("CV").support == 1 && vb.item("AFRULE").state().startsWith("OPEN"));
            List<String> vr = vb.drain();
            T.ok("D3: the N rows carry I / U (U for r1 / r2, I for CV on r3)", vr.stream().filter(l -> l.contains(",r1,") || l.contains(",r2,")).allMatch(l -> l.endsWith(",U")) && vr.stream().anyMatch(l -> l.contains(",r3,AFRULE,CV,N,") && l.endsWith(",I")));
            T.eq("D3: replay gives the same state", vb.summary(), HypothesisBank.replay(vr).summary());
            List<String> lg = new ArrayList<>(); for (String l : vr) lg.add(l.substring(0, l.lastIndexOf(',') + 1));
            T.eq("D3: rows without the flag are judged again (same state)", vb.summary(), HypothesisBank.replay(lg).summary());
            T.ok("D3: singledByNarrow: it survives and every other live family was dropped", HypothesisBank.singledByNarrow(new boolean[] { false, true, true }, new boolean[] { true, true, true }, 0)
                    && !HypothesisBank.singledByNarrow(new boolean[] { false, true, false }, new boolean[] { true, true, false }, 0) && HypothesisBank.singledByNarrow(new boolean[] { false }, new boolean[] { true }, 0));
        }

        // split score
        HypothesisBank s = HypothesisBank.seeded();
        T.eq("splitScore: a test that cannot decide is useless", 0, HypothesisBank.splitScore(s.item("DET"), c -> HypothesisBank.AMBIGUOUS));
        T.ok("splitScore: the middle split scores highest", HypothesisBank.splitScore(s.item("DET"), c -> 0.43 >= c.hi ? 1 : 0.43 <= c.lo ? 0 : -1) > HypothesisBank.splitScore(s.item("DET"), c -> 0.37 >= c.hi ? 1 : 0.37 <= c.lo ? 0 : -1));
        System.exit(T.done());
    }
}
