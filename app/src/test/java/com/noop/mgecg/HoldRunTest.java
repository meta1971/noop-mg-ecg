package com.noop.mgecg;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** HoldRun (0.127.0, review fixes L2): the held-level programme, the cue, the live lead-in finder and the score, on synthetic records of the rig chain (HoldSynth). */
public final class HoldRunTest {
    private HoldRunTest() {}

    static HoldRun.Out run(HoldSynth S) { HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); return HoldRun.analyse(D, S.meter()); }
    static HoldRun.Out run(HoldSynth S, HoldRun.Pole p) { HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); return HoldRun.analyse(D, S.meter(), Double.NaN, p); }

    /** The live feed of a record as Live500 shows it: counts -> uV, shown delay s after the strap took them; fed once a second (phase) with a 1.5 s snapshot. */
    static HoldRun.LiveOnset lock(HoldRun.Data D, double delay, double delayGiven, double phase) {
        HoldRun.LiveOnset L = new HoldRun.LiveOnset(); double startMs = 1.0e12;
        for (int k = 1; k < 60 && !L.locked(); k++) {
            double el = k + phase, now = startMs + el * 1000.0; float[] v = new float[1000]; double[] tt = new double[1000]; int n = 0;
            for (int i = 0; i < D.c.length && n < 1000; i++) { double due = startMs + (i / 500.0 + delay) * 1000.0; if (due > now) break; if (due < now - 1500) continue; if (!D.have[i]) continue; v[n] = (float) (D.c[i] * 0.0635783); tt[n] = due; n++; }
            L.feed(el, v, tt, n, now, delayGiven);
        }
        return L;
    }
    /** The 14 meter numbers taken when the cue says READ n NOW (first tick of it, ticks once a second at phase) plus a reaction time, from the cue of lock L. */
    static double[] cueReads(HoldSynth S, HoldRun.LiveOnset L, double phase, double react) {
        double[] m = S.meter(); boolean[] got = new boolean[12];
        for (int k = 0; k < 200; k++) { double el = k + phase; String c = HoldRun.cue(el, L.zero(), L.locked())[0];
            for (int r = 0; r < 12; r++) if (!got[r] && c.equals("READ " + (r + 1) + " NOW")) { got[r] = true; m[r + 1] = HoldSynth.q(S.leadAt(el + react - S.playAt) + S.meterOffset); } }
        return m;
    }

    public static void main(String[] a) {
        T.suite("HoldRunTest");
        // 1 the programme
        T.near("file length 150 s", 150.0, HoldRun.seconds(), 1e-9);
        T.near("the lead's integral ends at zero (the WAV ends at zero)", 0.0, HoldRun.integral(HoldRun.programmeEnd() - 1e-9), 1e-6);
        double mx = 0; for (double t = 0; t < HoldRun.seconds(); t += 0.001) mx = Math.max(mx, Math.abs(HoldRun.value(t)));
        T.ok("WAV peak under 0.58 of full scale: " + mx, mx < 0.58 && mx > 0.4);
        double[] rt = { 30, 44, 58, 72, 88, 91, 104, 107, 116, 119, 128, 131 };
        for (int r = 0; r < 12; r++) T.near("read " + (r + 1) + " at its WAV time", rt[r], HoldRun.READ_T[r], 1e-9);
        for (int r = 0; r < 12; r++) { HoldRun.Seg h = HoldRun.holds().get(HoldRun.READ_HOLD[r]);
            T.ok("M3: read " + (r + 1) + " 2 s or more inside its hold, and still 2 s inside when 1 s late", HoldRun.READ_T[r] - h.start >= 2.0 && h.end() - (HoldRun.READ_T[r] + 1.0) >= 2.0); }
        T.near("Z1 in the silent tail, 2 s after the programme", HoldRun.programmeEnd() + 2.0, HoldRun.READ_Z1, 1e-9); T.ok("Z1 before the file ends", HoldRun.READ_Z1 < HoldRun.seconds() - 1.5);
        T.eq("8 holds", 8, HoldRun.holds().size());
        T.eq("labels", "Read 5  S1 +15 mV, early  (WAV 1:28)", HoldRun.meterLabel(5));
        T.eq("label of read 6", "Read 6  S1 +15 mV, late  (WAV 1:31)", HoldRun.meterLabel(6));
        T.ok("planned reading under 3 min", HoldRun.planMs() <= 180000L && HoldRun.planMs() > HoldRun.seconds() * 1000);
        // 2 the pre-compensation: the WAV through the assumed pole gives the target lead at every read
        { HoldSynth S = new HoldSynth(); S.tau1 = HoldRun.TAU_D; S.vfs = HoldRun.VFS_MV; S.rUv = 0; S.humRms = 0; S.noise = 0; S.wanderUv = 0; S.make(HoldRun::value, HoldRun.seconds());
          double worst = 0; for (int r = 0; r < 12; r++) worst = Math.max(worst, Math.abs(S.leadAt(HoldRun.READ_T[r]) - HoldRun.lead(HoldRun.READ_T[r])));
          T.ok("lead within 0.05 mV of the target at the reads: " + worst, worst < 0.05);
          T.ok("lead back at zero for Z1", Math.abs(S.leadAt(HoldRun.READ_Z1)) < 0.05); }
        // 3 strap peaks at the design level (no heart, no hum)
        { HoldSynth S = new HoldSynth(); S.vfs = HoldRun.VFS_MV * 162875.0 / 157287.0; S.rUv = 0; S.humRms = 0; S.wanderUv = 0; HoldRun.Out O = run(S);
          T.ok("transitions before F2 under 43,000 counts at gain 120: " + O.slowPeak, O.slowPeak < 43000);
          T.ok("fast swings 70,000-78,000 counts at gain 120: " + O.fastPeak[0] + " " + O.fastPeak[1], O.fastPeak[0] > 70000 && O.fastPeak[0] < 78000 && O.fastPeak[1] > 70000 && O.fastPeak[1] < 78000);
          T.ok("fast swings over 58,000 for 1.4-2.0 s: " + O.fastAbove[0], O.fastAbove[0] > 1.4 && O.fastAbove[0] < 2.0);
          S.K = HoldRun.K160; O = run(S);
          T.ok("gain 160: slow under 58,000, fast under 105,000: " + O.slowPeak + " " + O.fastPeak[1], O.slowPeak < 58000 && O.fastPeak[0] < 105000 && O.fastPeak[1] < 105000); }
        // 4 planted K: gain 120 and gain 160, four seeds each (hum 1,200 counts rms, wander, the wearer's beats, meter to 0.1 mV, the old phone's pole 0.34 s against 0.338)
        for (double K : new double[] { HoldRun.K120, HoldRun.K160 }) {
            String g = K == HoldRun.K120 ? "GAIN 120" : "GAIN 160"; double worst = 0; int right = 0, inRange = 0;
            for (int s = 1; s <= 4; s++) {
                HoldSynth S = new HoldSynth(); S.K = K; S.seed = s; S.vfs = 520 + 7 * s; S.playAt = 9.5 + 0.4 * s; HoldRun.Out O = run(S);
                worst = Math.max(worst, Math.abs(O.K / K - 1)); if (g.equals(O.verdict)) right++; if (O.Klo <= K && K <= O.Khi) inRange++;
                if (s == 1) { T.ok(g + ": 8 of 8 holds usable", O.nUsable == 8); T.ok(g + ": start within 0.1 s of the true lead-in", Math.abs(O.s0 - (S.playAt + 5)) < 0.1); T.ok(g + ": meter fit under 0.1 mV: " + O.fitRms, O.fitRms < 0.1); T.near(g + ": K from the fit", K, O.fitK, 0.01 * K); T.ok(g + ": no step planted, step test within 0.6 %: " + O.step, Math.abs(O.step) < 0.6);
                    T.eq(g + ": no slip in the typed numbers", 0, HoldRun.formWarnings(S.meter()).size()); T.eq(g + ": hold_why none", "none", O.notes.get("hold_why")); }
            }
            T.ok(g + " planted: K at ts 0.400 within 1 % in 4 of 4 (worst " + String.format("%.4f", 100 * worst) + " %)", worst < 0.01);
            T.eq(g + " planted: verdict right in 4 of 4", 4, right);
            T.eq(g + " planted: K inside the printed range in 4 of 4", 4, inRange);
        }
        // 5 the strap pole off the 0.40 s the score assumes: the range still holds the planted K
        for (double ts : new double[] { 0.385, 0.412 }) for (double K : new double[] { HoldRun.K120, HoldRun.K160 }) {
            HoldSynth S = new HoldSynth(); S.K = K; S.ts = ts; S.seed = 7; HoldRun.Out O = run(S);
            T.ok("ts " + ts + ", K " + K + ": inside the range " + O.Klo + "-" + O.Khi, O.Klo <= K && K <= O.Khi);
            T.eq("ts " + ts + ", K " + K + ": verdict", K == HoldRun.K120 ? "GAIN 120" : "GAIN 160", O.verdict);
        }
        // 6 heavy wander (250 uV, the +-2-3 % hold spread of run 1) and a 2 mV heartbeat
        { HoldSynth S = new HoldSynth(); S.wanderUv = 250; S.rUv = 2000; S.seed = 11; HoldRun.Out O = run(S);
          T.eq("wander 250 uV: GAIN 120", "GAIN 120", O.verdict); T.ok("wander 250 uV: K within 2 %: " + O.K, Math.abs(O.K / HoldRun.K120 - 1) < 0.02); }
        // 7 the +3 % step after the high-pass (0.6 s hold): the fast swings show it, the slow verdict stays
        for (double K : new double[] { HoldRun.K120, HoldRun.K160 }) {
            HoldSynth S = new HoldSynth(); S.K = K; S.step = 1; S.seed = 3; HoldRun.Out O = run(S);
            T.ok("post step K " + K + ": fast gain over +1.0 %: " + O.step, O.step > 1.0 && O.step < 3.5);
            T.ok("post step: meter-free step agrees within 0.5 %", Math.abs(O.step - O.stepDesign) < 0.5);
            T.eq("post step: verdict from the slow groups", K == HoldRun.K120 ? "GAIN 120" : "GAIN 160", O.verdict);
            T.ok("post step: H2 not falsified", !HoldRun.h2(O.step).startsWith("falsified"));
        }
        { HoldSynth S = new HoldSynth(); S.step = 2; S.seed = 3; HoldRun.Out O = run(S);
          T.ok("step before the high-pass: no fast-swing excess: " + O.step, Math.abs(O.step) < 0.6); T.near("step before the high-pass: K 3 % low", HoldRun.K120 / 1.03, O.K, 0.01 * HoldRun.K120); }
        // 8 no meter numbers: no verdict, the strap side is still there
        { HoldSynth S = new HoldSynth(); HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); double[] m = new double[HoldRun.N_METER]; java.util.Arrays.fill(m, Double.NaN);
          HoldRun.Out O = HoldRun.analyse(D, m);
          T.eq("no meter: NO VERDICT", "NO VERDICT", O.verdict); T.ok("no meter: the reason says so", O.why.contains("usable and read")); T.ok("no meter: strap levels kept", O.mid.M[0] > 100000);
          T.eq("no meter: the notes keep the empty form", "- - - - - - - - - - - - - -", O.notes.get("hold_meter"));
          // only the B reads typed
          for (int i = 5; i < 14; i++) m[i] = Double.NaN; double[] full = S.meter(); for (int i = 1; i <= 4; i++) m[i] = full[i];
          O = HoldRun.analyse(D, m); T.eq("B reads only: GAIN 120", "GAIN 120", O.verdict); T.ok("B reads only: no step test", Double.isNaN(O.step));
          // under 4 reads: the meter fit cannot check them
          m[3] = Double.NaN; m[4] = Double.NaN; O = HoldRun.analyse(D, m); T.eq("two reads only: NO VERDICT", "NO VERDICT", O.verdict); T.ok("two reads only: says the fit cannot check them", O.why.contains("under 4 reads")); }
        // 9 the fast swings hit the rail (gain 160, old phone 36 % louder): F holds dropped, the slow verdict stands
        { HoldSynth S = new HoldSynth(); S.K = HoldRun.K160; S.vfs = 700; S.seed = 2; HoldRun.Out O = run(S);
          T.ok("rail: F1 and F2 not usable", !O.usable[6] && !O.usable[7] && O.usable[5]); T.ok("rail: the reason names the limit", O.holdWhy[6].startsWith("the strap hit its limit"));
          T.eq("rail: GAIN 160 from the slow holds", "GAIN 160", O.verdict); T.ok("rail: no step test", Double.isNaN(O.step)); }
        // 10 no lead-in (nothing played)
        { HoldSynth S = new HoldSynth(); HoldRun.Data D = S.make(t -> 0.0, HoldRun.seconds()); HoldRun.Out O = HoldRun.analyse(D, S.meter());
          T.ok("silent: start not found", !O.found); T.eq("silent: NO VERDICT", "NO VERDICT", O.verdict); T.ok("silent: card says why", O.card.get(0).contains("lead-in"));
          boolean all = true; for (String k : HoldRun.KEYS) if (!O.notes.containsKey(k)) all = false; T.ok("m4: silent run: every hold_* key written", all); T.eq("m4: silent run: no stale break", "none", O.notes.get("hold_break")); }
        // 11 the cue
        T.ok("cue: countdown", HoldRun.cue(7.2, Double.NaN, false)[0].equals("PLAY in 3"));
        T.ok("cue: press now", HoldRun.cue(10.5, Double.NaN, false)[0].equals("PRESS PLAY NOW"));
        T.eq("cue: read 1 now (planned PLAY)", "READ 1 NOW", HoldRun.cue(10 + 30.2, Double.NaN, false)[0]);
        T.eq("cue: read 5 in 3 s (locked)", "READ 5 in 3 s", HoldRun.cue(11.0 + 85.0, 11.0, true)[0]);
        T.ok("cue: locked text", HoldRun.cue(11.0 + 88.3, 11.0, true)[1].contains("locked"));
        T.eq("cue: read 6 now at 1:31 (locked)", "READ 6 NOW", HoldRun.cue(11.0 + 91.2, 11.0, true)[0]);
        T.eq("cue: Z1 now", "Z1 NOW", HoldRun.cue(10 + HoldRun.READ_Z1, 10, true)[0]);
        T.eq("cue: done", "Done", HoldRun.cue(10 + HoldRun.seconds() + 2, 10, true)[0]);
        // 12 M3 the live lead-in lock on the strap's clock
        for (long seed = 1; seed <= 3; seed++) for (double delay : new double[] { 1.3, 2.5, 3.0 }) {
            HoldSynth S = new HoldSynth(); S.seed = seed; S.rUv = 1000 + 500 * seed; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds());
            HoldRun.LiveOnset L = lock(D, delay, delay, 0.37 * seed);
            T.ok("live seed " + seed + ", display " + delay + " s late: locked, file 0:00 within 0.2 s: " + L.zero(), L.locked() && Math.abs(L.zero() - S.playAt) < 0.2);
            if (seed == 1) { HoldRun.LiveOnset U = lock(D, delay, 0.0, 0.37); T.near("live: without the delay taken off the lock is late by it (the 0.127.0 draft's fault)", S.playAt + delay, U.zero(), 0.2); T.near("live: the delay used", delay, L.delayUsed(), 1e-12); }
        }
        { HoldSynth S = new HoldSynth(); S.seed = 5; HoldRun.Data D = S.make(t -> 0.0, HoldRun.seconds()); T.ok("live: nothing played, no lock", !lock(D, 2.5, 2.5, 0.2).locked()); }
        { HoldSynth S = new HoldSynth(); S.seed = 6; S.playAt = -3.0; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); T.ok("live: PLAY pressed before the reading (lead-in at 2 s): no lock (0:00 outside 6-35 s)", !lock(D, 2.5, 2.5, 0.5).locked()); }
        // the reads taken when the cue says NOW, the lock 2.5 s late on the screen: same K within 0.3 %, no fake step
        for (long seed = 1; seed <= 2; seed++) {
            HoldSynth S = new HoldSynth(); S.seed = 20 + seed; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); double ph = 0.31 * seed;
            HoldRun.Out on = HoldRun.analyse(D, S.meter()), cue = HoldRun.analyse(D, cueReads(S, lock(D, 2.5, 2.5, ph), ph, 0.7));
            T.ok("M3 seed " + seed + ": reads at the cue of a lock 2.5 s late: K within 0.3 % (" + String.format("%+.3f", 100 * (cue.K / on.K - 1)) + " %)", Math.abs(cue.K / on.K - 1) < 0.003);
            T.ok("M3 seed " + seed + ": no fake step (" + String.format("%+.2f vs %+.2f", cue.step, on.step) + " %)", Math.abs(cue.step - on.step) < 0.5 && Math.abs(cue.step) < 0.6);
            T.eq("M3 seed " + seed + ": verdict", "GAIN 120", cue.verdict);
        }
        // 13 M1 typing slips: one B read with the wrong sign, the S1 reads in volts: NO VERDICT, the read named (strap A's pole 0.405 and 0.416)
        for (double ts : new double[] { 0.405, 0.416 }) {
            HoldSynth S = new HoldSynth(); S.ts = ts; S.seed = 31; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); double[] m = S.meter();
            HoldRun.Out ok = HoldRun.analyse(D, m); T.eq("M1 ts " + ts + ": as read: GAIN 120", "GAIN 120", ok.verdict);
            double[] s1 = m.clone(); s1[2] = -s1[2]; HoldRun.Out O = HoldRun.analyse(D, s1);
            T.eq("M1 ts " + ts + ": B2 typed with the wrong sign: NO VERDICT (not GAIN 160)", "NO VERDICT", O.verdict); T.ok("M1: the reason names read 2 and the sign", O.why.contains("Read 2 (B2 -10 mV)") && O.why.contains("wrong sign"));
            T.ok("M1: the card says it", O.card.get(1).contains("Read 2"));
            double[] s2 = m.clone(); s2[5] /= 1000; s2[6] /= 1000; O = HoldRun.analyse(D, s2);
            T.eq("M1 ts " + ts + ": S1 reads in volts: NO VERDICT (not GAIN 160)", "NO VERDICT", O.verdict); T.ok("M1: the reason says volts", O.why.contains("Read 5") && O.why.contains("Volts typed"));
            T.ok("M1: the slip is in the notes", O.notes.get("hold_slip").contains("Read 5"));
        }
        { HoldSynth S = new HoldSynth(); S.make(HoldRun::value, HoldRun.seconds()); double[] m = S.meter();
          double[] w = m.clone(); w[7] = -w[7]; List<String> fw = HoldRun.formWarnings(w); T.eq("form: one sign slip, one warning", 1, fw.size()); T.ok("form: names read 7", fw.get(0).startsWith("Read 7 (S2 -15 mV, early)"));
          w = m.clone(); w[9] = w[9] / 1000; fw = HoldRun.formWarnings(w); T.ok("form: volts warned", fw.size() == 1 && fw.get(0).contains("Volts typed"));
          w = m.clone(); w[1] = w[1] * 1.15; fw = HoldRun.formWarnings(w); T.ok("form: a read 15 % off its level's median warned", fw.size() == 1 && fw.get(0).contains("from the median"));
          w = m.clone(); w[1] = w[1] * 1.08; T.eq("form: a read 8 % off is not warned", 0, HoldRun.formWarnings(w).size());
          w = m.clone(); w[0] = 3.1; T.eq("form: Z0 3.1 mV warned (form only)", 1, HoldRun.zeroWarnings(w).size()); T.eq("form: Z0 normal", 0, HoldRun.zeroWarnings(m).size());
          w = m.clone(); w[0] = Double.NaN; w[13] = Double.NaN; T.near("zero: 0 when Z0 and Z1 are missing", 0.0, HoldRun.zero(w), 0); w[13] = -0.2; T.near("zero: Z1 when Z0 is missing", -0.2, HoldRun.zero(w), 0); }
        { HoldSynth S = new HoldSynth(); S.seed = 32; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); double[] m = S.meter();
          m[9] += 1.4; m[10] += 1.4; m[11] -= 1.4; m[12] -= 1.4; HoldRun.Out O = HoldRun.analyse(D, m);
          T.ok("M1: F reads 9 % high (no single slip): meter fit over 0.5 mV: " + O.fitRms, O.fitRms > 0.5 && HoldRun.formWarnings(m).isEmpty());
          T.eq("M1: meter fit over 0.5 mV: NO VERDICT", "NO VERDICT", O.verdict); T.ok("M1: the reason names the meter fit", O.why.contains("meter fit")); }
        // 14 M2 the strap pole band per copy
        { HoldRun.Pole A = HoldRun.poleA(); T.ok("pole A: 0.382-0.416 at 0.400, measured", A.lo() == 0.382 && A.hi() == 0.416 && A.at() == 0.400 && !A.provisional);
          T.ok("pole: copy A always strap A's band", HoldRun.pole("A", null, null).ts.length == 4);
          HoldRun.Pole W = HoldRun.pole("B", new HashMap<Long, Map<String, String>>(), null); T.ok("pole B, no cell step: wide 0.30-0.52, PROVISIONAL", W.provisional && W.lo() == 0.30 && W.hi() == 0.52);
          Map<Long, Map<String, String>> all = new HashMap<>();
          all.put(100L, note("cellstep_ts", "0.4600", "cellstep_n", "6")); all.put(200L, note("cellstep_ts", "0.4500", "cellstep_n", "6"));
          all.put(300L, note("cellstep_ts", "0.4800", "cellstep_n", "6", "cellstep_rung", "rail R2 443.0 ohm")); all.put(400L, note("cellstep_ts", "0.4900", "cellstep_n", "3")); all.put(500L, note("cellstep_ts", "0.9000", "cellstep_n", "6"));
          HoldRun.Pole C = HoldRun.pole("C", all, null);
          T.ok("pole C: the latest scored cell step (not the rung, not n 3, not 0.90 s): 0.45 +-2 %", !C.provisional && Math.abs(C.at() - 0.45) < 1e-12 && Math.abs(C.lo() - 0.441) < 1e-12 && Math.abs(C.hi() - 0.459) < 1e-12);
          T.ok("pole C: the card's words name the cell step", C.word.contains("cell step of reading 200")); }
        for (double[] pk : new double[][] { { HoldRun.K120, 0.51 }, { HoldRun.K160, 0.30 } }) {
            HoldSynth S = new HoldSynth(); S.K = pk[0]; S.ts = pk[1]; S.seed = 41; String right = pk[0] == HoldRun.K120 ? "GAIN 120" : "GAIN 160";
            HoldRun.Out W = run(S, HoldRun.poleWide());
            T.ok("M2 planted " + right + " pole " + pk[1] + " s, wide band: NO VERDICT or right, never wrong: " + W.verdict, W.verdict.equals("NO VERDICT") || W.verdict.equals(right));
            T.ok("M2 wide band: PROVISIONAL on the card and the row", W.card.get(1).contains("PROVISIONAL") && HoldRun.shortLine(W.notes).contains("PROVISIONAL") && W.notes.get("hold_provisional").startsWith("yes"));
            T.ok("M2 wide band: the card says which pole each gain needs", W.card.toString().contains("gain 120 would mean this strap's pole is about"));
            double need = W.pole.at() * (pk[0] == HoldRun.K120 ? HoldRun.K120 : HoldRun.K160) / W.K;
            T.ok("M2: the pole the planted gain needs (" + String.format("%.3f", need) + " s) is the planted pole within 3 %", Math.abs(need / pk[1] - 1) < 0.03);
            HoldRun.Out Cl = run(S, HoldRun.poleCell(pk[1], null));
            T.eq("M2 H2 after the cell step: scored with that strap's pole " + pk[1] + " s: right", right, Cl.verdict); T.ok("M2 cell-step pole: not provisional", !Cl.provisional() && "no".equals(Cl.notes.get("hold_provisional")));
            T.ok("M2: H1 not scored off strap A's band", HoldRun.h1(Cl.K396).equals("not scored"));
        }
        { HoldSynth S = new HoldSynth(); S.K = HoldRun.K160; S.ts = 0.44; S.seed = 42; HoldRun.Out O = run(S);
          T.eq("gain 160 strap with pole 0.44 s scored on A's band: NO VERDICT (the range reaches under the 160 band)", "NO VERDICT", O.verdict); T.ok("  its low edge is under 0.0429: " + O.Klo, O.Klo < HoldRun.BAND160_LO && O.Khi <= HoldRun.BAND160_HI); }
        // 15 the band rule and the K arithmetic (mutation guards)
        T.eq("band: 0.0570-0.0700 is GAIN 120", "GAIN 120", HoldRun.band(0.0570, 0.0700)); T.eq("band: 0.0569 low edge is not", null, HoldRun.band(0.0569, 0.0650)); T.eq("band: 0.0701 high edge is not", null, HoldRun.band(0.060, 0.0701));
        T.eq("band: 0.04292-0.05245 is GAIN 160", "GAIN 160", HoldRun.band(HoldRun.K160 * 0.9, HoldRun.K160 * 1.1)); T.eq("band: under 0.9 x K160 is not", null, HoldRun.band(HoldRun.K160 * 0.89, 0.05)); T.eq("band: over 1.1 x K160 is not", null, HoldRun.band(0.045, HoldRun.K160 * 1.11));
        T.eq("band: straddling both is not", null, HoldRun.band(0.050, 0.060));
        { HoldSynth S = new HoldSynth(); S.seed = 51; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); double[] m = S.meter(); HoldRun.Out O = HoldRun.analyse(D, m);
          T.near("K = 1000 (Mh_B + Mh_S) / (M_B + M_S) at 0.400 s (the fast group left out)", 1000 * (O.Mh[0] + O.Mh[1]) / (O.mid.M[0] + O.mid.M[1]), O.K, 1e-12);
          T.near("K is the one at the middle of the band (0.400 s)", O.Kts[2], O.K, 0); T.ok("K at 0.396 is H1's", O.K396 == O.Kts[1] && O.K396 < O.K);
          T.near("u_meter = 0.05 mV sqrt(2) / (Mh_B + Mh_S)", 0.05 * Math.sqrt(2) / (O.Mh[0] + O.Mh[1]), O.uMeter, 1e-15);
          double u = Math.hypot(O.uMeter, O.uStat); T.near("K range low = min K (1 - u)", O.Kts[0] * (1 - u), O.Klo, 1e-15); T.near("K range high = max K (1 + u)", O.Kts[3] * (1 + u), O.Khi, 1e-15);
          T.ok("the fast group's strap level and K are positive, K_F within 1 % of K: " + O.Kg[2], O.mid.M[2] > 0 && Math.abs(O.Kg[2] / O.K - 1) < 0.01);
          double[] f = m.clone(); for (int i = 9; i <= 12; i++) f[i] *= 1.05; HoldRun.Out F = HoldRun.analyse(D, f); T.near("the fast reads do not move K", O.K, F.K, 1e-15);
          double[] c = m.clone(); for (int k = 4; k < 8; k++) { int r0 = -1; for (int r = 0; r < 12; r++) if (HoldRun.READ_HOLD[r] == k) { r0 = r; break; } c[r0 + 2] = c[r0 + 1] + HoldRun.holds().get(k).sign() * 0.3; }
          HoldRun.Out Cr = HoldRun.analyse(D, c); T.near("creep: the meter's late - early, sign-folded (+0.3 mV planted on + and - holds)", 0.3, Cr.creepMeter, 1e-9); T.eq("creep: 4 holds", 4, Cr.creepN); }
        // 16 m5 one lost record bridged; a second gap or a long one breaks
        { HoldSynth S = new HoldSynth(); S.seed = 61; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); HoldRun.Out O0 = HoldRun.analyse(D, S.meter());
          for (double f : new double[] { 37, 50, 75 }) {
            HoldRun.Data G = gap(D, S.playAt + f, 500); HoldRun.Out O = HoldRun.analyse(G, S.meter());
            T.ok("m5: one lost second at WAV " + f + " s: 8 of 8 holds usable, K within 0.4 % (" + String.format("%+.3f", 100 * (O.K / O0.K - 1)) + " %)", O.nUsable == 8 && Math.abs(O.K / O0.K - 1) < 0.004 && O.verdict.equals("GAIN 120"));
            T.ok("m5: the bridge is in the notes", O.notes.get("hold_gap").startsWith("bridged 1.00 s") && "none".equals(O.notes.get("hold_break"))); }
          HoldRun.Out Q = HoldRun.analyse(gap(D, S.playAt + 112, 500), S.meter()); T.ok("m5: a lost second in the fast swing: K kept, the step test not scored", Q.nUsable == 8 && Double.isNaN(Q.step) && Q.card.toString().contains("bridged gap lies between S1 and F2"));
          HoldRun.Out T2 = HoldRun.analyse(gap(gap(D, S.playAt + 37, 500), S.playAt + 84, 5), S.meter()); T.ok("m5: a second gap (5 samples) breaks the rebuild: S1 on not used", T2.usable[3] && !T2.usable[4] && T2.holdWhy[4].startsWith("samples missing"));
          HoldRun.Out T3 = HoldRun.analyse(gap(D, S.playAt + 75, 3), S.meter()); T.ok("m5: one 3-sample gap is bridged", T3.nUsable == 8 && T3.notes.get("hold_gap").startsWith("bridged"));
          HoldRun.Out T4 = HoldRun.analyse(gap(D, S.playAt + 84, 600), S.meter()); T.ok("m5: a 1.2 s gap (over 550 samples) breaks", !T4.usable[4] && T4.usable[3]);
          HoldRun.Out T5 = HoldRun.analyse(gap(D, S.playAt + 75, 2), S.meter()); T.ok("m5: a 2-sample gap is a line, no bridge noted", T5.nUsable == 8 && "none".equals(T5.notes.get("hold_gap"))); }
        // 17 m4 a re-score writes every key: no stale hold_why / hold_break
        { HoldSynth S = new HoldSynth(); S.seed = 71; HoldRun.Data D = S.make(HoldRun::value, HoldRun.seconds()); double[] m = S.meter(); m[2] = -m[2];
          HoldRun.Out bad = HoldRun.analyse(D, m); m[2] = -m[2]; HoldRun.Out good = HoldRun.analyse(D, m);
          T.ok("m4: first score has a why", !"none".equals(bad.notes.get("hold_why"))); T.eq("m4: the re-score writes hold_why none", "none", good.notes.get("hold_why")); T.eq("m4: and hold_slip none", "none", good.notes.get("hold_slip"));
          boolean all = true; for (String k : HoldRun.KEYS) if (!good.notes.containsKey(k)) all = false; T.ok("m4: every hold_* key written", all); }
        { float[] v = new float[500]; for (int i = 0; i < 500; i++) v[i] = (float) (1000 * Math.sin(2 * Math.PI * 10 * i / 500.0) + 300); T.near("10 Hz amplitude", 1000, HoldRun.amp10(v, 500), 1); }
        // 18 the PCM bytes
        { byte[] b = new byte[2 * 480]; HoldRun.pcm(b, 480, (long) (30.0 * 48000), new java.util.Random(7)); int v = (short) ((b[0] & 0xFF) | (b[1] << 8)); T.near("PCM at 0:30 is the pre-compensated value", HoldRun.value(30.0) * 32767, v, 2.0); }
        System.exit(T.done());
    }

    static Map<String, String> note(String... kv) { Map<String, String> m = new HashMap<>(); for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]); return m; }
    /** A copy of D with n samples missing from record second at. */
    static HoldRun.Data gap(HoldRun.Data D, double at, int n) {
        HoldRun.Data G = new HoldRun.Data(); G.c = D.c.clone(); G.have = D.have.clone(); G.bad = D.bad.clone(); int i0 = (int) Math.round(at * 500);
        for (int i = i0; i < i0 + n; i++) { G.have[i] = false; G.c[i] = 0; G.bad[i] = false; } return G;
    }
}
