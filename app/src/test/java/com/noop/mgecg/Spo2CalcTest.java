package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (SPO2CALC) NEW: Spo2Calc (item A7) on synthetic red / infrared sines with a set R, the filter against scipy's numbers, the offset
//   current in DC, glitch frames, runs, the agreement with byte 82, and the 'formula not yet checked' label on every output. The real held window (A 3 Dec 14:27, 91 frames)
//   was checked off-suite on 18 Dec: median error 0, within 1 point .84, exact .41 (n 37; all 91 frames: 0 / .85 / .38, n 39), R equal to scipy within 4e-12.

import java.util.ArrayList;
import java.util.List;

public final class Spo2CalcTest {
    private Spo2CalcTest() {}

    public static void main(String[] a) {
        T.suite("Spo2CalcTest");
        // 1 the line and its coefficients (f32 as stored)
        T.near("A0 = f32 42dd4a09", 110.6446, Spo2Calc.A0, 1e-4);
        T.near("B0 = f32 4197322d", 18.8995, Spo2Calc.B0, 1e-4);
        T.near("line(0.75)", 96.46997499465942, Spo2Calc.line(0.75), 1e-9);
        // 2 the filter = scipy butter(2, [0.5, 4] / 25, 'band')
        double[][] ba = Spo2Calc.bandpass();
        double[] wb = { 0.03657483584392803, 0.0, -0.07314967168785606, 0.0, 0.03657483584392803 }, wa = { 1.0, -3.3366117424560833, 4.225986254877654, -2.425818738720905, 0.5371946248011018 };
        T.eq("5 + 5 coefficients", 10, ba[0].length + ba[1].length);
        for (int i = 0; i < 5; i++) { T.near("b[" + i + "]", wb[i], ba[0][i], 1e-12); T.near("a[" + i + "]", wa[i], ba[1][i], 1e-12); }
        double[] x = new double[300]; for (int i = 0; i < 300; i++) x[i] = Math.sin(2 * Math.PI * 1.2 * i / 50) + 0.5 * Math.sin(2 * Math.PI * 0.1 * i / 50) + 0.001 * i;
        double[] y = Spo2Calc.filtfilt(ba[0], ba[1], x);
        int[] k = { 0, 1, 50, 150, 298, 299 }; double[] wy = { 0.2128303490562389, 0.3495561886421236, 0.9210158449507473, -0.5849212780249404, -0.02303958237745541, -0.019325707946245226 };
        for (int i = 0; i < k.length; i++) T.near("filtfilt = scipy at " + k[i], wy[i], y[k[i]], 1e-10);
        T.ok("filtfilt: too short (15 samples or fewer) gives null", Spo2Calc.filtfilt(ba[0], ba[1], new double[15]) == null);

        // 3 synthetic sines with a set R
        for (double r : new double[] { 0.5, 0.6, 0.75, 0.9, 1.0 }) {
            Spo2Calc.Result res = Spo2Calc.compute(GuidedSynth.r20Run(5000, 1_796_300_000L, 12, r));
            T.eq("R " + r + ": 12 red / IR frames, one run", "12/1", res.redIrFrames + "/" + res.runs);
            T.eq("R " + r + ": the first 3 seconds give no value (2-s window, 4-s mean)", "-1 -1 -1", res.secs.get(0).pct + " " + res.secs.get(1).pct + " " + res.secs.get(2).pct);
            double worst = 0; for (int i = 3; i < res.secs.size(); i++) worst = Math.max(worst, Math.abs(res.secs.get(i).r4 - r));
            T.ok("R " + r + ": 4-s mean R within 0.003 of the set R (" + worst + ")", worst < 0.003);
            T.eq("R " + r + ": % = round(110.6446 - 18.8995 R)", (int) Math.rint(Spo2Calc.line(r)), res.median);
            T.eq("R " + r + ": 9 estimates", 9, res.estimates());
        }
        // 4 the offset current is part of DC (SPO2V: without it the line misses)
        {
            List<byte[]> with = new ArrayList<>(), without = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                with.add(GuidedSynth.r20(100 + i, 2000 + i, 50, 10, 0.15, 20, 0.4, 1.2, 0, 8, 50 * i));
                byte[] f = GuidedSynth.r20(100 + i, 2000 + i, 50, 10, 0.15, 20, 0.4, 1.2, 0, 8, 50 * i); GuidedSynth.u16(f, AuxSummary.R20_BLOCK[2] + 19, 0); without.add(f);
            }
            double rw = Spo2Calc.compute(with).secs.get(7).r4, rn = Spo2Calc.compute(without).secs.get(7).r4;
            T.near("offset 8 uA in IR DC: R = (0.15/10)/(0.4/20) = 0.75", 0.75, rw, 0.003);
            T.near("the same samples read without the offset: IR DC 12 uA -> R 0.45", 0.45, rn, 0.003);
            T.near("offsetB reads OSB x 10 nA", 8.0, Spo2Calc.offsetB(with.get(0), 2), 1e-9);
            T.eq("rangeB reads the slot-B full scale", 32L, Spo2Calc.rangeB(with.get(0), 2));
        }
        // 5 glitch frames, frames with no red / IR, duplicates, gaps
        {
            List<byte[]> fs = GuidedSynth.r20Run(700, 3000, 10, 0.8);
            byte[] g = GuidedSynth.r20(710, 3010, 50, 10, 0.16, 20, 0.4, 1.2, 0, 8, 500); g[AuxSummary.R20_BLOCK[1]] = (byte) 71; fs.add(g);
            byte[] none = GuidedSynth.r20(711, 3011, 50, 10, 0.16, 20, 0.4, 1.2, 0, 8, 550); none[AuxSummary.R20_BLOCK[1]] = 0; none[AuxSummary.R20_BLOCK[2]] = 0; fs.add(none);
            fs.add(fs.get(3).clone());
            fs.addAll(GuidedSynth.r20Run(720, 3020, 6, 0.8));
            fs.add(new byte[124]);
            Spo2Calc.Result res = Spo2Calc.compute(fs);
            T.eq("frames read (R20 only)", 19, res.frames);
            T.eq("a block count of 71 = glitch frame, dropped", 1, res.glitch);
            T.ok("glitch() sees a count over 50", Spo2Calc.glitch(g) && !Spo2Calc.glitch(fs.get(0)));
            T.eq("red / IR frames after dropping glitch, empty and duplicate frames", 16, res.redIrFrames);
            T.eq("a gap in the record index starts a new run", 2, res.runs);
            T.eq("each run waits 3 s for its first value: 7 + 3 estimates", 10, res.estimates());
            T.ok("redIr(): unequal red / IR counts are not used", !Spo2Calc.redIr(withCounts(fs.get(0), 50, 49)));
        }
        // 6 against the strap's byte 82 (70-100 only) on the same record index
        {
            List<byte[]> fs = GuidedSynth.r20Run(9000, 1_796_400_000L, 12, 0.75);
            List<byte[]> r18 = new ArrayList<>();
            int[] b82 = { 32, 32, 2, 97, 96, 96, 95, 98, 96, 56, 96, 100 };
            for (int i = 0; i < 12; i++) r18.add(GuidedSynth.r18(9000 + i, 1_796_400_000L + i, 2, b82[i]));
            Spo2Calc.Result res = Spo2Calc.compute(fs);
            Spo2Calc.Agree g = Spo2Calc.agree(res, r18);
            T.eq("phone 96 on each estimate", 96, res.median);
            T.eq("seconds compared: 70-100 values with a phone value (s3-s11, not 56)", 8, g.n);
            T.near("within 1 point: 96 vs 97,96,96,95,98,96,96,100 -> 6 of 8", 0.75, g.within1, 1e-9);
            T.near("exact 4 of 8", 0.5, g.exact, 1e-9);
            T.near("median difference 0", 0.0, g.medianErr, 1e-9);
            T.eq("strapNow: median of the newest window's 70-100 values at second 4 and later", 96, Spo2Calc.strapNow(r18));
            String card = Spo2Calc.card(Spo2Calc.strapNow(r18), res, g);
            T.ok("card: strap first, phone beside it, labelled: " + card, card.startsWith("SpO2 now: strap 96 %") && card.contains("phone 96 % (formula not yet checked)") && card.contains("not checked against an oximeter"));
            String kl = Spo2Calc.keyLine(res, g, 96);
            T.ok("key line SPO2_CALC ... note=not_checked: " + kl, kl.startsWith("SPO2_CALC frames=12 redir=12 glitch=0 runs=1 est=9 phone=96 strap=96 n=8") && kl.endsWith("note=not_checked"));
            List<String> rows = Spo2Calc.csvRows(res);
            boolean lab = rows.size() == 12; for (String s : rows) lab &= s.endsWith(Spo2Calc.LABEL);
            T.ok("csv rows: one per second, each labelled", lab);
            T.eq("csv header", "ts,rec_idx,r,r_4s,est_4s,pct_4s,note", Spo2Calc.CSV_HEADER);
            T.ok("text(): labelled", Spo2Calc.text(res).contains(Spo2Calc.LABEL) && Spo2Calc.text(new Spo2Calc.Result()).contains(Spo2Calc.LABEL));
            T.ok("card with nothing: says so, still labelled", Spo2Calc.card(-1, new Spo2Calc.Result(), null).contains("strap value not in this pull") && Spo2Calc.card(-1, null, null).contains(Spo2Calc.LABEL));
        }
        T.eq("empty input", 0, Spo2Calc.compute(null).estimates());
        System.exit(T.done());
    }

    static byte[] withCounts(byte[] f, int red, int ir) { byte[] c = f.clone(); c[AuxSummary.R20_BLOCK[1]] = (byte) red; c[AuxSummary.R20_BLOCK[2]] = (byte) ir; return c; }
}
