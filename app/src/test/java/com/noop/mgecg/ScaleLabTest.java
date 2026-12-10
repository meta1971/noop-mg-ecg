package com.noop.mgecg;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** 0.127.0 Scale lab (review fixes L2: the rung never offers 'Use this K', RailRung / OffSkinGate / StrapCorners guards): the rail rung (RailRung) on synthetic cell steps (CellSynth = gen_cell.py's model), the strap corners card, the off-skin gate and the new rows' needs. */
public final class ScaleLabTest {
    private ScaleLabTest() {}

    static CellStepFit.Res cell(double K, double vMv, double atten, long seed) {
        CellSynth S = new CellSynth(); S.K = K; S.atten = atten; S.seed = seed; S.sched = CellSynth.cellSchedule(); S.ts = 0.405; S.ecgUv = 250; S.wanderUv = 5;
        return CellStepFit.analyse(S.make(vMv), vMv, 0.06358);
    }

    public static void main(String[] a) {
        T.suite("ScaleLabTest");
        // 1 rail rung: R2 436 ohm, cell 1599 mV, R1 100.3 k
        double r2 = 436.0, V = CellStepFit.vStep(1599, 100300, r2 + 0.3, 0.3);
        T.near("rung V", 6.921, V, 0.001);
        for (long s = 1; s <= 3; s++) {
            CellStepFit.Res g120 = cell(CellStepFit.K120, V, 1.0, s); RailRung.Read r = RailRung.read(g120, r2, V);
            T.eq("g120 seed " + s + ": rung reads GAIN 120", "GAIN 120", r.word); T.eq("g120 seed " + s + ": no clipped edge", 0, r.clipped);
            T.eq("g120 seed " + s + ": the cell step agrees", "GAIN 120", g120.verdict);
            CellStepFit.Res g160 = cell(CellStepFit.K160, V, 1.0, s + 10); RailRung.Read q = RailRung.read(g160, r2, V);
            T.eq("g160 seed " + s + ": rung reads GAIN 160", "GAIN 160", q.word); T.ok("g160 seed " + s + ": clipped edges " + q.clipped, q.clipped >= 2);
            T.eq("g160 seed " + s + ": the cell step alone says NO VERDICT", "NO VERDICT", g160.verdict);
        }
        { CellStepFit.Res att = cell(CellStepFit.K160, V, 0.85, 4); RailRung.Read r = RailRung.read(att, r2, V);
          T.eq("g160, contact takes 15 %: no rail, not decisive", "NOT DECISIVE", r.word); T.ok("g160 attenuated: says the heights are above the band", r.why.contains("outside")); }
        { CellStepFit.Res lo = cell(CellStepFit.K120, CellStepFit.vStep(1599, 100300, 250.3, 0.3), 1.0, 5); RailRung.Read r = RailRung.read(lo, 250.0, CellStepFit.vStep(1599, 100300, 250.3, 0.3));
          T.ok("R2 250 ohm: no rung reading", !r.applies && r.word.isEmpty() && RailRung.notes(r).isEmpty()); }
        { CellStepFit.Res g = cell(CellStepFit.K160, V, 1.0, 6); Map<String, String> n = RailRung.notes(RailRung.read(g, r2, V));
          T.eq("notes: the rung is marked", "rail R2 436.0 ohm", n.get("cellstep_rung")); T.eq("notes: the reading", "GAIN 160", n.get("cellstep_rung_read")); }
        // 1b (L2 item 5) a rail rung reading never offers 'Use this K'; the GAIN 120 line names what the band also admits
        for (long s = 1; s <= 2; s++) {
            CellStepFit.Res g = cell(CellStepFit.K120, V, 1.0, 30 + s); SimLadder.Result R = new SimLadder.Result(); R.cell = g;
            R.card.addAll(CellStepFit.card(g, 1599, 100300, r2 + 0.3, 0.3, null, 0.06358)); R.notes.putAll(CellStepFit.notes(g, 1599, 100300, r2 + 0.3, 0.3, null));
            String before = CellStepFit.useBlock(g); SimLadder.addRung(R, g, r2, V);
            T.ok("rung seed " + s + ": the cell-step score alone would " + (before == null ? "offer" : "not offer") + " 'Use this K'; the rung blocks it", SimLadder.RUNG_NO_K.equals(SimLadder.useBlock(R)));
            String card = R.card.toString();
            T.ok("rung seed " + s + ": no 'Use this K is offered' line, the reason instead", !card.contains("Use this K is offered") && card.contains("Nothing is applied: a rail rung reading is evidence for the gain only"));
            T.eq("rung seed " + s + ": note cellstep_use", "not offered: " + SimLadder.RUNG_NO_K, R.notes.get("cellstep_use"));
            T.ok("rung seed " + s + ": GAIN 120 line says a gain-160 strap losing 21-29 % to the contact lands in the band", card.contains("GAIN 120 band also accepts a gain-160 strap whose contact takes 21-29 % of the step"));
        }
        T.near("the band's contact loss for gain 160: 21.25 %", 0.2125, RailRung.TAKE160_LO, 1e-4); T.near("... to 28.75 %", 0.2875, RailRung.TAKE160_HI, 1e-4);
        { CellStepFit.Res att = cell(CellStepFit.K160, V, 0.75, 35); RailRung.Read r = RailRung.read(att, r2, V); T.eq("gain 160, contact takes 25 %: the rung reads GAIN 120 (as the card warns)", "GAIN 120", r.word); }
        { double v250 = CellStepFit.vStep(1599, 100300, 250.3, 0.3); CellStepFit.Res g = cell(CellStepFit.K120, v250, 1.0, 36); SimLadder.Result R = new SimLadder.Result(); R.cell = g; SimLadder.addRung(R, g, 250.0, v250);
          T.eq("an ordinary cell step (R2 250): 'Use this K' as the cell-step score says", String.valueOf(CellStepFit.useBlock(g)), String.valueOf(SimLadder.useBlock(R))); T.ok("ordinary: no rung note", !R.notes.containsKey("cellstep_rung")); }
        // 1c RailRung guards on hand-built scores (mutation guards: the can120 guard, the +3 % in it, MIN_CLIP, the clip gate of GAIN 120)
        { double h120 = 121000, v = h120 * CellStepFit.K120 / 1000; RailRung.Read r = RailRung.read(fake(new double[] { 0, 0, 0, 0 }, 2, 5000), 480, v);
          T.eq("clipped edges but gain 120 could rail too (1.03 x 121k + 5k): NOT DECISIVE", "NOT DECISIVE", r.word); T.ok("  says why", r.why.contains("gain 120 could reach the rail")); }
        { double h120 = 120000, v = h120 * CellStepFit.K120 / 1000, bm = 5000; T.ok("  (precondition: 120k + 5k under the rail, 1.03 x 120k + 5k over it)", h120 + bm < RailRung.RAIL && 1.03 * h120 + bm >= RailRung.RAIL);
          T.eq("the +3 % step counts in the guard: 120k + a 5k beat could rail only with it: NOT DECISIVE", "NOT DECISIVE", RailRung.read(fake(new double[] { 0, 0, 0, 0 }, 2, bm), 470, v).word); }
        { double v = 6.921; RailRung.Read one = RailRung.read(fake(new double[] { 109000, 109500, 108800, 109200, 109100 }, 1, 4000), 436, v);
          T.eq("one clipped edge only: NOT DECISIVE (2 needed)", "NOT DECISIVE", one.word); T.ok("  says one clipped edge", one.why.contains("one clipped edge"));
          RailRung.Read two = RailRung.read(fake(new double[] { 0, 0, 0, 0 }, 2, 4000), 436, v); T.eq("two clipped edges, gain 120 cannot rail: GAIN 160", "GAIN 160", two.word);
          RailRung.Read ok = RailRung.read(fake(new double[] { 109000, 109500, 108800, 109200 }, 0, 4000), 436, v); T.eq("no clip, 4 clean at h120: GAIN 120", "GAIN 120", ok.word);
          RailRung.Read three = RailRung.read(fake(new double[] { 109000, 109500, 108800 }, 0, 4000), 436, v); T.eq("3 clean only: NOT DECISIVE", "NOT DECISIVE", three.word); }
        // 2 strap corners from the notes
        { Map<Long, Map<String, String>> all = new HashMap<>(); double[] su = { 0.401, 0.405, 0.399, 0.412, 0.407, 0.404 };
          for (int i = 0; i < su.length; i++) { Map<String, String> m = new HashMap<>(); m.put("startup_tau_s", String.format(java.util.Locale.US, "%.3f", su[i])); all.put(1000L + i, m); }
          Map<String, String> n1 = new HashMap<>(); n1.put("startup_tau_s", "none"); all.put(2000L, n1);
          Map<String, String> c1 = new HashMap<>(); c1.put("cellstep_ts", "0.4021"); all.put(3000L, c1); Map<String, String> l1 = new HashMap<>(); l1.put("ladder_ts_ref", "0.4050"); all.put(4000L, l1);
          StrapCorners.Out o = StrapCorners.compute(all, "A", null);
          double[] s = su.clone(); Arrays.sort(s); T.near("median start-up ts", 0.4045, o.med, 1e-9); T.eq("n", 6, o.n); T.eq("saturated left out", 1, o.none);
          T.near("quartile 1 (numpy linear)", StrapCorners.quant(s, 0.25), o.q1, 1e-12); T.near("q1 value", 0.40175, o.q1, 1e-9);
          T.ok("card line names n and the corner", o.lines.get(0).contains("median of 6") && o.lines.get(0).contains("0.393 Hz"));
          T.ok("cell steps listed", o.lines.get(1).contains("0.4021 s")); T.ok("ladders listed", o.lines.get(2).contains("0.4050 s"));
          Map<Long, Map<String, String>> two = new TreeMap<>(); Map<String, String> x = new HashMap<>(); x.put("startup_tau_s", "0.419"); two.put(1L, x); Map<String, String> y = new HashMap<>(); y.put("startup_tau_s", "0.480"); two.put(2L, y);
          StrapCorners.Out c = StrapCorners.compute(two, "C", null); T.ok("n 2: too few to lean on", c.lines.get(0).contains("too few to lean on")); T.near("n 2 median", 0.4495, c.med, 1e-9);
          Map<Long, Map<String, String>> sat = new TreeMap<>(); Map<String, String> z = new HashMap<>(); z.put("startup_tau_s", "none"); sat.put(1L, z);
          Map<Long, Map<String, String>> odd = new TreeMap<>(); String[] vals = { "0.04", "5.5", "0.0", "-0.4", "0.051", "4.9" };
          for (int i = 0; i < vals.length; i++) { Map<String, String> q = new HashMap<>(); q.put("startup_tau_s", vals[i]); odd.put(10L + i, q); }
          StrapCorners.Out od = StrapCorners.compute(odd, "A", null); T.eq("ts outside 0.05-5 s left out as unfitted", 4, od.none); T.eq("  0.051 and 4.9 kept", 2, od.n);
          Map<Long, Map<String, String>> rg = new TreeMap<>(); Map<String, String> c2 = new HashMap<>(); c2.put("cellstep_ts", "0.4100"); rg.put(1L, c2); Map<String, String> c3 = new HashMap<>(); c3.put("cellstep_ts", "0.4300"); c3.put("cellstep_rung", "rail R2 443.0 ohm"); rg.put(2L, c3);
          StrapCorners.Out ro = StrapCorners.compute(rg, "A", null); T.ok("a rail rung's ts is not listed as a cell step", ro.cell.size() == 1 && ro.rung.size() == 1 && ro.lines.toString().contains("Rail rungs") && !ro.lines.get(1).contains("0.4300"));
          StrapCorners.Out b = StrapCorners.compute(sat, "B", null); T.ok("B: none, saturated", b.n == 0 && b.lines.get(0).contains("saturated")); T.near("corner of 0.40 s", 0.3979, StrapCorners.corner(0.40), 1e-4); }
        // 3 off-skin gate
        { LabQuick.Rec R = rec(180, (byte) 0x80, 2000); OffSkinGate.Out o = OffSkinGate.analyse(R);
          T.ok("off-skin: started", o.started); T.near("off-skin: lead on 100 %", 1.0, o.leadOn, 1e-9); T.eq("off-skin: clean", "STARTS, LEAD ON, OFF THE RAIL", o.word);
          LabQuick.Rec Q = rec(180, (byte) 0x00, 126976); OffSkinGate.Out p = OffSkinGate.analyse(Q);
          T.eq("off-skin, lead off and at the rail", "STARTS, NOT CLEAN", p.word); T.near("rail share", 1.0, p.rail, 1e-9); T.eq("one rail run", 1, p.railRuns);
          OffSkinGate.Out z = OffSkinGate.analyse(null); T.eq("no frames: no start", "NO START", z.word); T.ok("no frames: card says so", z.card.get(1).contains("no live ECG frames"));
          T.ok("off-skin cue", OffSkinGate.cue(30).contains("2:30 left"));
          // the thresholds (mutation guards): lead on 95 %, started = 5 s of samples after the first 5 s, at most one fast-recovery run
          LabQuick.Rec L9 = rec(180, (byte) 0x80, 2000); for (int i = 0; i < L9.c.length; i++) if (i % 10 == 0) L9.fl[i] = 0x00; OffSkinGate.Out l9 = OffSkinGate.analyse(L9);
          T.near("lead on 90 %", 0.9, l9.leadOn, 0.01); T.eq("lead on 90 %: not clean (95 % needed)", "STARTS, NOT CLEAN", l9.word);
          LabQuick.Rec L96 = rec(180, (byte) 0x80, 2000); for (int i = 0; i < L96.c.length; i++) if (i % 25 == 0) L96.fl[i] = 0x00; T.eq("lead on 96 %: clean", "STARTS, LEAD ON, OFF THE RAIL", OffSkinGate.analyse(L96).word);
          T.eq("9 s of frames (4 after the first 5 s): no start", "NO START", OffSkinGate.analyse(rec(9, (byte) 0x80, 2000)).word); T.ok("11 s: started", OffSkinGate.analyse(rec(11, (byte) 0x80, 2000)).started);
          LabQuick.Rec F1 = rec(180, (byte) 0x80, 2000); for (int i = 10000; i < 10020; i++) F1.fl[i] = (byte) 0xC0; T.eq("one fast-recovery run: clean", "STARTS, LEAD ON, OFF THE RAIL", OffSkinGate.analyse(F1).word);
          for (int i = 20000; i < 20020; i++) F1.fl[i] = (byte) 0xC0; OffSkinGate.Out f2 = OffSkinGate.analyse(F1); T.eq("two fast-recovery runs: not clean", "STARTS, NOT CLEAN", f2.word); T.eq("  two runs counted", 2, f2.frRuns); }
        // 4 what the new rows need
        T.ok("held-level run needs the old phone and the DC meter", RunNeeds.lab("H1   Held-level run (meter on T-S)").need.contains("DC meter on 200 mV across T-S"));
        T.ok("held-level numbers: the meter readings", RunNeeds.lab("H2   Held-level meter numbers").need.contains("held-level"));
        T.ok("R2 ladder needs the chain", RunNeeds.lab("L   R2 ladder (47 + 56 + 220 ohm)").need.contains("47 + 56 + 220"));
        T.ok("R2 ladder numbers: only the numbers written down", RunNeeds.lab("L2   R2 ladder meter numbers").need.contains("meter numbers of the last ladder run"));
        T.ok("off-skin gate needs the 1 Mohm resistor", RunNeeds.lab("X   Off-skin gate (optional)").need.contains("1 Mohm"));
        T.ok("strap corners: results only", !RunNeeds.lab("Strap corners (this copy's strap)").shown());
        T.ok("the old rows keep their needs", RunNeeds.lab("B   Cell steps").need.contains("the cell, switch, R1 and R2") && RunNeeds.lab("M1   Meter run").need.contains("DC meter on 200 mV"));
        System.exit(T.done());
    }

    /** A hand-built cell-step score: clean edges of the given heights in schedule slots, nClip clipped edges, a beat template peaking at beat counts. */
    static CellStepFit.Res fake(double[] heights, int nClip, double beat) {
        CellStepFit.Res r = new CellStepFit.Res(); int slot = 0;
        for (double h : heights) { if (h <= 0) continue; CellStepFit.Row x = new CellStepFit.Row(); x.kind = "edge"; x.slot = slot++; x.clean = true; x.fit = new CellStepFit.Fit(); x.fit.A = (slot % 2 == 1 ? 1 : -1) * h; r.rows.add(x); }
        for (int k = 0; k < nClip; k++) { CellStepFit.Row x = new CellStepFit.Row(); x.kind = "clipped"; x.slot = slot++; x.clean = false; r.rows.add(x); }
        r.B = new CellStepFit.Beats(); r.B.T = new double[] { 0, beat / 2, beat, -beat / 3 };
        return r;
    }

    static LabQuick.Rec rec(int secs, byte flag, double value) {
        LabQuick.Rec R = new LabQuick.Rec(); int n = secs * 500; R.c = new double[n]; R.fl = new byte[n]; R.have = new boolean[n]; R.secs = secs;
        for (int i = 0; i < n; i++) { R.c[i] = value * Math.sin(i * 0.01); R.fl[i] = flag; R.have[i] = true; } if (value > 126000) Arrays.fill(R.c, value);
        R.q = new int[secs]; R.res = new int[secs]; R.prog = new int[secs]; R.hr = new int[secs]; R.state = new int[secs]; R.I = new double[secs];
        return R;
    }
}
