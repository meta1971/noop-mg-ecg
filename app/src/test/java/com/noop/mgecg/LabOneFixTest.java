package com.noop.mgecg;

import java.util.Arrays;
import java.util.Locale;

/** The two A624 defects of the meter run (0.127.0): the upper root's note is no longer overwritten, and the start is the half-height of the lead-in (LabParts.onsetEdge). */
public final class LabOneFixTest {
    private LabOneFixTest() {}

    static LabQuick.Rec rec(HoldRun.Data D) {
        LabQuick.Rec R = new LabQuick.Rec(); int n = D.c.length; R.c = D.c; R.have = D.have; R.fl = new byte[n]; Arrays.fill(R.fl, (byte) 0x80);
        R.secs = n / 500; R.q = new int[R.secs]; R.res = new int[R.secs]; R.prog = new int[R.secs]; R.hr = new int[R.secs]; R.state = new int[R.secs]; R.I = new double[R.secs];
        Arrays.fill(R.q, -1); Arrays.fill(R.res, -1); Arrays.fill(R.prog, -1); Arrays.fill(R.hr, -1); Arrays.fill(R.state, -1); Arrays.fill(R.I, Double.NaN);
        return R;
    }

    public static void main(String[] a) {
        T.suite("LabOneFixTest");
        final double secs = LabParts.seconds(LabQuick.ONE);
        // defect 2: the start, with a heartbeat whose 10 Hz content sets the lead-in limit above half the lead-in
        double worstOld = 0, worstNew = 0;
        for (int s = 1; s <= 8; s++) {
            HoldSynth S = new HoldSynth(); S.seed = s; S.rUv = 2000; S.vfs = 514.4; S.playAt = 3 + 0.37 * s; S.secs = S.playAt + 40;
            HoldRun.Data D = S.make(t -> LabParts.value(LabQuick.ONE, t), secs); double truth = S.playAt + LabParts.LEAD_S;
            worstOld = Math.max(worstOld, LabParts.onset(D.c) - truth); worstNew = Math.max(worstNew, Math.abs(LabParts.onsetEdge(D.c) - truth));
        }
        T.ok("the old start is late with a 2 mV heartbeat (the defect): +" + worstOld + " s", worstOld >= 0.25);
        T.ok("onsetEdge within 0.15 s: " + worstNew + " s", worstNew < 0.15);
        { HoldSynth S = new HoldSynth(); S.seed = 3; S.rUv = 300; S.playAt = 6.2; S.secs = 50; HoldRun.Data D = S.make(t -> LabParts.value(LabQuick.ONE, t), secs);
          T.near("small heartbeat: onsetEdge at the true start", 6.2 + 5.0, LabParts.onsetEdge(D.c), 0.05); }
        { double[] z = new double[500 * 60]; T.ok("no tone: NaN", Double.isNaN(LabParts.onsetEdge(z))); }
        // defect 1: labq_one_r2 holds the upper root; the slow blocks' R squared values are under labq_one_slowr2
        HoldSynth S = new HoldSynth(); S.seed = 5; S.vfs = 814; S.rUv = 800; S.K = CellStepFit.K120; HoldRun.Data D = S.make(t -> LabParts.value(LabQuick.ONE, t), secs);
        LabOne.Out O = LabOne.analyse(rec(D), new double[] { 6.5, -6.5, 6.9, -6.9 }, 0.06358, 0.40, Double.NaN, true);
        T.ok("the meter run found its start", O.found);
        T.ok("the fit gave two real roots: " + O.roots[0] + " " + O.roots[1], !Double.isNaN(O.roots[0]) && !Double.isNaN(O.roots[1]));
        T.eq("labq_one_r2 = the upper root", String.format(Locale.US, "%.4f", O.roots[1]), O.Z.notes.get("labq_one_r2"));
        T.eq("labq_one_r1 = the lower root", String.format(Locale.US, "%.4f", O.roots[0]), O.Z.notes.get("labq_one_r1"));
        String sr = O.Z.notes.get("labq_one_slowr2"); T.ok("labq_one_slowr2 holds the two R squared values: " + sr, sr != null && sr.split(" ").length == 2);
        // the stored line keeps the root: remeter's secondary K of the upper root is worked out
        String line = LabOne.join(stored(O.Z.notes));
        String again = LabOne.remeter(line, new double[] { 6.5, -6.5, 6.9, -6.9 }, 0.40);
        T.ok("remeter: the upper root's K is there (it was NaN before the fix)", !Double.isNaN(LabOne.num(LabQuick.decodeStore(again), "one_Kr2")));
        System.exit(T.done());
    }

    /** The prefs line as SimLabSheet.storeQuick writes it (labq_ prefix taken off). */
    static java.util.Map<String, String> stored(java.util.Map<String, String> notes) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>(); m.put("ts", "1"); m.put("gated", "PASS");
        for (java.util.Map.Entry<String, String> e : notes.entrySet()) if (e.getKey().startsWith("labq_")) m.put(e.getKey().substring(5), e.getValue());
        return m;
    }
}
