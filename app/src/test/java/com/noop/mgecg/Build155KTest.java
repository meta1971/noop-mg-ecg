package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 0.155.0, builder K: STEPFIND, CONTACTOHM, HALFTWIN, STRAPCODE1, TWOWORDS, H10STAMP. The numbers are invented; the rules were checked on real readings outside the repository. */
public final class Build155KTest {
    /** A 7-minute run: mains 50.12 Hz, noise, six steps of h counts at the planned times, decay 0.40 s, cut at the strap's limit. */
    static CellStepFit.Pull run(double h, double hum, int sign, double jitter) {
        int n = 426 * 500; double[] t = new double[n], c = new double[n]; Random r = new Random(5);
        for (int i = 0; i < n; i++) { t[i] = i / 500.0; c[i] = -800 + hum * Math.sin(2 * Math.PI * 50.12 * t[i]) + 150 * r.nextGaussian(); }
        for (int s = 0; s < 6; s++) { int i0 = (int) ((60 * (s + 1) + 1.3) * 500); double a = sign * (s % 2 == 0 ? 1 : -1) * h * (1 + jitter * (s % 3 - 1)); for (int i = i0; i < Math.min(n, i0 + 2500); i++) c[i] += a * Math.exp(-(i - i0) / 200.0); }
        for (int i = 0; i < n; i++) c[i] = Math.max(-CellStepFit.RAIL, Math.min(CellStepFit.RAIL, c[i]));
        return CellStepFit.grid(t, c, null, null, null, Double.NaN);
    }
    /** An invented heart of 60 (1 mV = 15,700 counts) with two jolts. */
    static CellStepFit.Pull jolts() {
        int n = 426 * 500; double[] t = new double[n], c = new double[n]; Random r = new Random(9); for (int i = 0; i < n; i++) { t[i] = i / 500.0; double u = t[i] % 1.0 - 0.5; c[i] = 14000 * Math.exp(-0.5 * (u / 0.011) * (u / 0.011)) + 200 * r.nextGaussian(); }
        int[] at = { 97, 251 }; double[] h = { 21000, -47000 }; for (int s = 0; s < 2; s++) for (int i = at[s] * 500; i < at[s] * 500 + 2500; i++) c[i] += h[s] * Math.exp(-(i - at[s] * 500) / 200.0); return CellStepFit.grid(t, c, null, null, null, Double.NaN);
    }
    static RhythmStatement.Statement say(String word, int code, int hr, double appHr) { RhythmStatement.Input in = new RhythmStatement.Input(); in.appWord = word; in.strapCode = code; in.strapMask = 0; in.strapHr = hr; in.appHr = appHr; in.grade = 'A'; in.usableS = 62; in.totalS = 69; in.intervals = 60; return RhythmStatement.of(in); }
    static H10Acc.Frame frame(long end, int n) { H10Acc.Frame f = new H10Acc.Frame(); f.why = H10Acc.OK; f.n = n; f.tsNs = end; f.x = new int[n]; f.y = new int[n]; f.z = new int[n]; return f; }
    static long[] times(String rows) { String[] l = rows.trim().split("\n"); long[] t = new long[l.length]; for (int i = 0; i < t.length; i++) t[i] = Long.parseLong(l[i].split(",")[1]); return t; }

    public static void main(String[] a) throws Exception {
        T.suite("Build155KTest");
        // ---- STEPFIND: the four sizes of the kit, with strong mains
        for (double h : new double[] { 24380, 48600, 72800, 97400 }) {
            StepFind.Res r = StepFind.find(run(h, 4500, 1, 0), h * CellStepFit.K120 / 1000);
            T.eq("six steps of " + h, 6, r.found()); T.ok("size within 1 %: " + r.size, Math.abs(r.size / h - 1) < 0.01); T.ok("good, both directions", r.good() && r.up == 3 && r.down == 3 && r.slots == 6);
        }
        StepFind.Res o = StepFind.find(run(24380, 4500, -1, 0), 1.55); T.ok("wired the other way round: the same", o.good() && o.slots == 6);
        StepFind.Res z = StepFind.find(run(0, 4500, 1, 0), 1.55); T.eq("no steps: none", 0, z.steps.size()); T.ok("its words", StepFind.card(z, 0.0635783).startsWith("STEPS FOUND: none. NOISY: repeat with a gel pad or a damp finger."));
        StepFind.Res j = StepFind.find(run(24380, 1000, 1, 0.2), 1.55); T.ok("steps of different size are noisy", j.set() && !j.good() && StepFind.card(j, 0.0635783).contains(StepFind.AGAIN));
        StepFind.Res big = StepFind.find(run(130000, 1000, 1, 0), 6.19); T.ok("steps at the limit are marked, not measured: " + big.clippedSlots, big.over() && !big.good() && big.steps.isEmpty() && StepFind.card(big, 0.0635783).contains("TOO BIG"));
        String w = StepFind.card(StepFind.find(run(24380, 4500, 1, 0), 1.55), 0.0635783); T.ok("the card in words: " + w, w.startsWith("STEPS FOUND: 6 (3 up, 3 down), about 24,") && w.contains("GOOD.") && w.contains("an estimate"));
        T.eq("an empty run", 0, StepFind.find(null, 1.5).found());
        // invented: a 7-minute heart with two jolts of the arm (steps of different size, minutes apart) is no set of battery steps
        for (double v : new double[] { 1.55, 3.09, 4.63, 6.19 }) T.eq("a heart with jolts: none", 0, StepFind.find(jolts(), v).found());
        String sl = T.text("app/src/main/java/com/noop/mgecg/SimLadder.java"); T.ok("on the card before the older check", sl.contains("R.card.add(0, StepFind.card(sf, design()))") && sl.indexOf("CellStepFit.analyse(P, V, design())") < sl.indexOf("StepFind.find(P, V)"));
        // ---- CONTACTOHM
        T.eq("0", "good contact", ContactOhm.words(77, -20, "A")); T.eq("10 k", "under 10 k\u03a9", ContactOhm.words(81, -21, "A")); T.eq("47 k", "about 50 k\u03a9", ContactOhm.words(97, -26, "A")); T.eq("100 k", "about 100 k\u03a9", ContactOhm.words(118, -31, "A"));
        T.eq("200 k", "about 200 k\u03a9", ContactOhm.words(155, -35, "A")); T.eq("300 k", "about 300 k\u03a9", ContactOhm.words(189, -34, "A")); T.eq("470 k", "no contact", ContactOhm.words(236, -25, "A")); T.eq("open", "no contact", ContactOhm.words(427, 252, "A"));
        T.eq("dry foil", "dry", ContactOhm.words(140, -2, "A")); T.eq("B at its start", "good contact", ContactOhm.words(60.5, -30, "B")); T.eq("C higher", "weaker", ContactOhm.words(75, -20, "C")); T.eq("C open", "no contact", ContactOhm.words(363, 250, "C")); T.eq("B never gets ohm", "weaker", ContactOhm.words(118, -31, "B"));
        T.eq("nothing known", "", ContactOhm.line(Double.NaN, Double.NaN, "A")); T.eq("another strap", "", ContactOhm.line(80, -20, "H")); T.ok("one short line", ContactOhm.line(118, -31, "A").length() < 60 && ContactOhm.line(140, -2, "A").length() < 60);
        String ep = T.text("app/src/main/java/com/noop/mgecg/EcgPage.java"); T.ok("shown live and after the reading", ep.contains("contact155(now, cq == null && contact)") && ep.contains("ContactOhm.line(Live500.medianIQ(), BaselineStore.appCopy())")); T.ok("and by the wire check", T.text("app/src/main/java/com/noop/mgecg/SimDirect.java").contains("ContactOhm.line(ContactOhm.of(fr)"));
        // ---- HALFTWIN
        // invented: beats of 1000 uV with one a quarter as high halfway: the strap's program counts only the high ones
        double[] tw = new double[45000]; for (int q = 0; q < 51; q++) { EcgSafe151Test.bump(tw, 0.5 + 1.72 * q, 0.010, 1000); EcgSafe151Test.bump(tw, 1.36 + 1.72 * q, 0.010, 250); }
        EcgR16Analyzer.Result r = EcgSafe151Test.run(tw); T.ok("every second beat at a quarter: the rate is hidden (" + r.hrGuard + ")", HrGuards.T_HALF.equals(r.hrGuard) && Double.isNaN(r.hr)); T.eq("its word", "Not judged", EcgReport.rhythmTile(r)[0]);
        List<byte[]> tf = EcgSafe151Test.frames(tw); EcgR16Analyzer.Strip ts = EcgR16Analyzer.strip(tf); ts.strapResult = 3; ts.strapHr = 1;
        RhythmStatement.Statement st = RhythmStatement.of(DoctorPage.rhythmInput(r, ts)); T.ok("no 1 bpm: " + st.headline, st.headline.equals("Rhythm not judged, too slow for the strap to count") && !st.detail.contains(" 1 bpm") && !EcgReport.html(r, ts, null).contains("heart rate 1 bpm"));
        // ---- STRAPCODE1
        RhythmStatement.Statement c1 = say("Regular", 3, 1, Double.NaN); T.ok("code 1 in words: " + c1.headline, c1.rate.equals("too slow for the strap to count")); T.ok("a real rate stays", say("Regular", 3, 45, Double.NaN).rate.equals("slow heart rate (about 45 bpm, strap)")); T.ok("the app's rate first", say("Regular", 3, 1, 40).rate.contains("about 40 bpm")); T.ok("the clinician line", !RhythmStatement.twoChecks149(c1)[0].contains("1 bpm"));
        // ---- TWOWORDS
        RhythmStatement.Statement n = say("Not judged", 1, 70, 70); T.eq("not judged beats the strap's regular", RhythmStatement.NOT_JUDGED, n.kind); T.eq("its headline", "Rhythm not judged", n.headline); T.ok("says what the strap found", n.detail.contains("The strap's own check found it regular") && n.confidence.equals("none"));
        T.eq("no app word at all: as before", RhythmStatement.REGULAR, say(null, 1, 70, 70).kind); T.eq("not judged with a strap that says AF: as before", RhythmStatement.AF_LIKE, say("Not judged", 4, 90, 90).kind);
        RhythmStatement.Statement af = say("Inconclusive", 4, 89, 90); T.ok("a strap that saw a pattern like AF: every word stays", af.kind == RhythmStatement.AF_LIKE && af.colour().equals("red") && af.headline.equals("Irregular rhythm: a pattern like atrial fibrillation (AF)") && af.detail.startsWith("The strap's own check saw a pattern like AF;") && af.detail.contains("worth showing to a doctor") && af.detail.contains(StrapWords.DOCTOR_AF) && af.detail.contains("could not judge this reading for certain"));
        T.eq("regular stays regular", "Regular rhythm", say("Regular", 1, 70, 70).headline); T.ok("the app's own AF-like has no added clause", !say("AF-like pattern", 4, 89, 90).detail.contains("for certain"));
        // ---- H10STAMP
        H10Acc.restart155(); long e = 599628612796074220L; double real = 1e9 / 25.58; long t0 = 0; double worst = 0, joint = 0;
        for (int k = 0; k < 20; k++) { long end = e + Math.round(k * 36 * real); long[] t = times(H10Acc.rows(1L, frame(end, 36), 25)); T.ok("the last sample keeps the belt's stamp", t[35] == end); worst = Math.max(worst, Math.abs(t[0] - (end - 35 * real)) / 1e6); if (k > 0) joint = Math.max(joint, Math.abs(t[0] - t0 - real) / 1e6); t0 = end; }
        T.ok("the first sample within 1.1 ms, was 31: " + worst, worst < 1.1); T.ok("no jump between frames: " + joint, joint < 1.1);
        long[] g = times(H10Acc.rows(1L, frame(e + 60000000000L, 36), 25)); T.ok("after a gap: the measured rate", Math.abs((g[35] - g[0]) / 35.0 - real) < 1000); H10Acc.restart155(); long[] f1 = times(H10Acc.rows(1L, frame(e, 36), 25)); T.eq("a first frame: 25.6 a second", 39062500L, f1[35] - f1[34]); long[] f2 = times(H10Acc.rows(1L, frame(e - 5000000000L, 36), 25)); T.ok("a clock that went back: no harm", f2[35] > f2[0]); H10Acc.restart155();
        System.exit(T.done());
    }
}
