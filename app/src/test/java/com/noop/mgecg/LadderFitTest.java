package com.noop.mgecg;

import java.util.Map;

/** LadderFit (0.127.0 L2, = MG_ladder 0.3): the R2 ladder on synthetic L3 pulls (CellSynth, the gen_ladder model). Java = Python is checked in t4 routes/test_ladder.py part 5. */
public final class LadderFitTest {
    private LadderFitTest() {}

    static final double CELL = 1599.0, R1 = 100300.0;
    static final double[] SEC = { 47.3, 56.2, 220.4 };
    /** The jumper as the meter shows it (its own 0.05 ohm + the 0.3 ohm OFFSET). */
    static final double JMP = 0.35;

    public static void main(String[] a) {
        T.suite("LadderFitTest");
        // the one convention: every number as the meter shows it, the OFFSET off every section and off the jumper (floored at 0), empty jumper = 0
        double[] r2 = LadderFit.rungsR2(SEC, 0.3, JMP), V = LadderFit.rungsV(CELL, R1, r2);
        T.near("rung 1 R2 = (47.3 - 0.3) + (0.35 - 0.3)", 47.05, r2[0], 1e-9); T.near("rung 2 R2 = both sections less the offset + the jumper less the offset", 102.95, r2[1], 1e-9); T.near("rung 3 R2 (no jumper)", 323.0, r2[2], 1e-9);
        T.near("rung 3 V", CELL * 323.0 / (R1 + 323.0), V[2], 1e-12);
        T.near("jumper under the OFFSET floors at 0", 47.0, LadderFit.rungsR2(SEC, 0.3, 0.2)[0], 1e-12); T.near("empty jumper (NaN) = 0", 47.0, LadderFit.rungsR2(SEC, 0.3, Double.NaN)[0], 1e-12);
        T.near("jumperOhm 0.35 at OFFSET 0.3", 0.05, LadderFit.jumperOhm(0.35, 0.3), 1e-12);
        // M4 the form's checks
        T.ok("inputs: as metered, usable", LadderFit.checkInputs(1599, 100300, SEC, 0.3, JMP) == null && LadderFit.checkInputs(1599, 100300, SEC, 0.3, Double.NaN) == null);
        T.ok("inputs: units checked", LadderFit.checkInputs(1.599, 100300, SEC, 0.3, 0) != null && LadderFit.checkInputs(1599, 100.3, SEC, 0.3, 0) != null);
        String in = LadderFit.checkInputs(1599, 100300, new double[] { 47.3, 0.4, 0.5 }, 0.3, 0);
        T.ok("inputs: sections metered with the jumpers IN (56 and 220 read ~0) refused, plainly: " + in, in != null && in.startsWith("Section 2 reads 0.4 ohm") && in.contains("jumpers OUT"));
        T.ok("inputs: 220 over the 200 range (typed 1) refused", LadderFit.checkInputs(1599, 100300, new double[] { 47.3, 56.2, 1 }, 0.3, 0) != null);
        T.ok("inputs: section 3 at 197.9 (-10 % after the OFFSET) refused, 198.3 (-10 % +) accepted", LadderFit.checkInputs(1599, 100300, new double[] { 47.3, 56.2, 197.9 }, 0.3, 0) != null && LadderFit.checkInputs(1599, 100300, new double[] { 47.3, 56.2, 198.3 }, 0.3, 0) == null);
        T.ok("inputs: section 1 at 51.9 (+9.8 % after 0.3) accepted, 52.1 refused", LadderFit.checkInputs(1599, 100300, new double[] { 51.9, 56.2, 220 }, 0.3, 0) == null && LadderFit.checkInputs(1599, 100300, new double[] { 52.1, 56.2, 220 }, 0.3, 0) != null);
        T.ok("inputs: jumper 5.29 shown (4.99 after the OFFSET) accepted, 5.3 (5.0) refused, -0.1 refused", LadderFit.checkInputs(1599, 100300, SEC, 0.3, 5.29) == null && LadderFit.checkInputs(1599, 100300, SEC, 0.3, 5.3) != null && LadderFit.checkInputs(1599, 100300, SEC, 0.3, -0.1) != null);
        T.ok("inputs: a section as a whole chain (323) refused", LadderFit.checkInputs(1599, 100300, new double[] { 323, 56.2, 220 }, 0.3, 0) != null);
        // the cue
        T.ok("cue: J1 at 2:12", LadderFit.cue(133).startsWith("PULL JUMPER J1"));
        T.ok("cue: next J2", LadderFit.cue(245).contains("PULL JUMPER J2 (rung 3: 323 ohm) at 4:12"));
        T.ok("cue: ON at 1:00", LadderFit.cue(60).startsWith("SWITCH ON NOW"));
        // the verdict rules (mutation guards)
        T.ok("HELD needs beats up over 1.5 % AND over 2.5 se", LadderFit.held(0.02, 0.005) && !LadderFit.held(0.02, 0.01) && !LadderFit.held(0.012, 0.001) && !LadderFit.held(Double.NaN, 0.001));
        T.ok("release needs z 8 or more and a 1-6 % drop", LadderFit.released(8.0, 0.03) && !LadderFit.released(7.9, 0.03) && !LadderFit.released(9, 0.009) && !LadderFit.released(9, 0.061));
        String[] mode = { null, "pre", "post" }; String[] want = { "NO STEP", "HELD", "TRANSIENT" };
        for (double K : new double[] { CellStepFit.K120, CellStepFit.K160 }) for (int m = 0; m < 3; m++) {
            CellSynth S = new CellSynth(); S.K = K; S.gs = mode[m]; S.gsHold = 0.6; S.seed = 20 + m + (K == CellStepFit.K120 ? 0 : 10); S.sched = CellSynth.ladderSchedule(V); S.ecgUv = 250; S.wanderUv = 5;
            CellStepFit.Pull P = S.make(Double.NaN);
            LadderFit.Res r = LadderFit.analyse(P.y, V, LadderFit.L3);
            String tag = (K == CellStepFit.K120 ? "g120 " : "g160 ") + (mode[m] == null ? "none" : mode[m]);
            T.eq(tag + ": verdict", want[m], r.verdictWord);
            int clean = 0; for (LadderFit.Row x : r.rows) if (x.slot >= 0 && "clean".equals(x.status)) clean++;
            T.eq(tag + ": 6 clean edges in the schedule", 6, clean);
            double worst = 0; for (int k = 0; k < 3; k++) { double truth = k == 2 && "pre".equals(mode[m]) ? K / 1.03 : K; worst = Math.max(worst, Math.abs(r.R[k].K / truth - 1)); }
            T.ok(tag + ": K per rung within 1.5 % of planted (worst " + String.format("%.2f", 100 * worst) + " %)", worst < 0.015);
            T.near(tag + ": ts_ref", 0.405, r.tsRef, 0.01);
            T.ok(tag + ": design fit 6 of 6, right sign, none outside, no CHECK", r.fits() && r.nSlot == 6 && r.nSign == 6 && r.nExtra == 0 && !r.inv);
            if (m == 0) {
                T.ok(tag + ": rung 3 above 58k and not 'low' (K_lin from rungs 1-2 only), rungs 1-2 under 50k", r.R[2].A > 58000 && !r.R[2].low && r.R[0].low && r.R[1].low);
                Map<String, String> n = LadderFit.notes(r, r2, CELL, R1, SEC, 0.3, JMP); boolean cs = false; for (String k : n.keySet()) if (!k.startsWith("ladder_")) cs = true;
                T.ok(tag + ": notes are ladder_* only (never taken as a cell step)", !cs && n.containsKey("ladder_K") && n.containsKey("ladder_ts_ref"));
                T.ok(tag + ": notes say the jumper as read and as used", n.get("ladder_inputs").contains("jumper 0.350 as read = 0.050 used") && n.get("ladder_fit").endsWith("ok"));
                String card = LadderFit.card(r, r2, CELL, R1).toString();
                T.ok(tag + ": card names the verdict", card.contains("+3 % STEP: NO STEP SEEN"));
                T.ok(tag + ": Edges line has MG_ladder's design-fit words", card.contains("Design fit: 6 of 6 scheduled edges found, 6 with the design's sign; 0 edges outside the schedule.") && !card.contains("CHECK") && !card.contains("polarity inverted"));
                CellStepFit.Res cs1 = CellStepFit.analyse(P, V[1], 0.06358);
                T.eq(tag + ": the cell-step scorer gives no verdict on a ladder (one V per reading)", "NO VERDICT", cs1.verdict);
                // the leads swapped: every edge's sign inverted -> polarity inverted printed, the fit still 6 of 6
                double[] yi = P.y.clone(); for (int i = 0; i < yi.length; i++) yi[i] = -yi[i];
                LadderFit.Res ri = LadderFit.analyse(yi, V, LadderFit.L3); String ci = LadderFit.card(ri, r2, CELL, R1).toString();
                T.ok(tag + " inverted: polarity inverted on the card, 6 with the design's sign", ri.inv && ci.contains("(polarity inverted: ON edges negative)") && ri.nSign == 6);
                // a jumper not pulled at 2:12 and an extra edge: CHECK
                CellSynth E = new CellSynth(); E.K = K; E.seed = 77; E.ecgUv = 250; E.wanderUv = 5; double[][] sc = CellSynth.ladderSchedule(V); double[][] s2 = new double[7][]; System.arraycopy(sc, 0, s2, 0, 6); s2[6] = new double[] { 400, 1, V[0] }; E.sched = s2;
                LadderFit.Res re = LadderFit.analyse(E.make(Double.NaN).y, V, LadderFit.L3); String ce = LadderFit.card(re, r2, CELL, R1).toString();
                T.ok(tag + ": an edge outside the schedule -> CHECK on the card (" + re.nExtra + " extra)", re.nExtra >= 1 && !re.fits() && ce.contains("CHECK: the reading does not follow this design"));
            }
        }
        System.exit(T.done());
    }
}
