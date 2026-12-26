package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (J) NEW. EarlyType on SYNTHETIC 500 Hz strips: a normal-QRS early beat with an incomplete pause -> 'likely from the upper chambers'; a wide, flipped
//   early beat with a full pause -> 'likely from the lower chambers'; a spike timed early while the real QRS sat where the beat was due -> 'not an early beat'; fewer than 8 regular beats or a
//   noisy neighbourhood -> 'cannot tell'; the exact Poisson range; 'seen on 2 leads'; the report's rhythm-word gate (>= 2 checked beats) and source hooks. Synthetic data only.
// FILE VERSION 0.150.0 (22 Dec 2026): (E2) three S7 decide() cases renewed on purpose: their 'upper' beats now carry an incomplete pause (C 0.9), since 'upper chambers' needs C < 0.97 (EarlyType.C_UPPER_MAX); the full-pause case is in Rhythm150Test.

public final class EarlyTypeTest {
    private EarlyTypeTest() {}

    static final int FS = 500;
    /** A beat at sample p: R (Gaussian, 10 ms) and S, T wave at +250 ms; wide = a 40 ms flipped QRS. */
    static void beat(double[] y, int p, boolean wide, double amp) {
        for (int k = -150; k < 250; k++) {
            int i = p + k; if (i < 0 || i >= y.length) continue; double t = k / (double) FS;
            double q = wide ? -1.2 * Math.exp(-0.5 * Math.pow(t / 0.040, 2)) + 0.5 * Math.exp(-0.5 * Math.pow((t - 0.06) / 0.03, 2))
                            : Math.exp(-0.5 * Math.pow(t / 0.010, 2)) - 0.3 * Math.exp(-0.5 * Math.pow((t - 0.025) / 0.008, 2));
            y[i] += amp * q;
        }
        for (int k = 150; k < 400; k++) { int i = p + k; if (i < y.length) y[i] += amp * 0.25 * Math.exp(-0.5 * Math.pow((k - 250) / 40.0, 2)); }
    }
    static void spike(double[] y, int p) { for (int k = -3; k <= 3; k++) if (p + k >= 0 && p + k < y.length) y[p + k] += 1.5 * (1 - Math.abs(k) / 4.0); }

    /** rr / time / E1 flags from detected beat positions (one run). */
    static Object[] rrOf(int[] pos) {
        int n = pos.length - 1; double[] rr = new double[n], ts = new double[n];
        for (int i = 0; i < n; i++) { rr[i] = (pos[i + 1] - pos[i]) * 1000.0 / FS; ts[i] = pos[i + 1] / (double) FS; }
        return new Object[] { rr, ts, RhythmRule.earlyFlags(rr, null) };
    }
    static double[] noise(int n, long seed, double sd) { java.util.Random r = new java.util.Random(seed); double[] y = new double[n]; for (int i = 0; i < n; i++) y[i] = sd * r.nextGaussian(); return y; }

    public static void main(String[] a) throws Exception {
        T.suite("EarlyTypeTest");
        // 40 s: beats every 1000 ms from 0.5 s; three events
        int n = 42 * FS; double[] y = noise(n, 1, 0.005);
        java.util.List<Integer> det = new java.util.ArrayList<>();
        int t = 250, prev = -1;      // t = the next beat due (every 500 samples = 1000 ms)
        for (int k = 0; k < 40; k++) {
            if (k == 10) { int e = prev + 335; beat(y, e, false, 1.0); det.add(e); prev = e; t = e + 585; continue; }      // upper: early by 670 ms, then 1170 ms (C 0.92)
            if (k == 20) { int e = prev + 300; beat(y, e, true, 1.0); det.add(e); t = prev + 1000; prev = e; continue; }      // lower: early 600 ms, full pause (C 1.0)
            if (k == 30) { int e = prev + 300; spike(y, e); det.add(e); beat(y, prev + 500, false, 1.0); t = prev + 1000; prev = e; continue; }      // artefact: a spike timed early, the real QRS on time (not detected)
            beat(y, t, false, 1.0); det.add(t); prev = t; t += 500;
        }
        int[] pos = new int[det.size()]; for (int i = 0; i < pos.length; i++) pos[i] = det.get(i);
        Object[] o = rrOf(pos); double[] rr = (double[]) o[0], ts = (double[]) o[1]; boolean[] ef = (boolean[]) o[2];
        int nf = 0; for (boolean f : ef) if (f) nf++;
        T.eq("E1 flags the three events", 3, nf);
        EarlyType.Result R = EarlyType.check(y, rr, ts, ef, 240);
        T.ok("checked: 3 flagged, template from >= 8 regular beats, median correlation high", R != null && R.flagged == 3 && R.templateN >= 8 && R.medianCorr > 0.9);
        T.eq("types in order: upper, lower, not an early beat", EarlyType.UPPER + "," + EarlyType.LOWER + "," + EarlyType.NOT_EARLY, R.beats[0].type + "," + R.beats[1].type + "," + R.beats[2].type);
        T.ok("the lower beat: QRS correlation under 0.6 or residual over 0.5; the upper: correlation >= 0.6 and residual <= 0.5", (R.beats[1].cq < 0.6 || R.beats[1].rs > 0.5) && R.beats[0].cq >= 0.6 && R.beats[0].rs <= 0.5);
        T.ok("the artefact: a normal-size QRS where the beat was due (eb > 0.6, height > 0.6)", R.beats[2].eb > 0.6 && R.beats[2].ebAm > 0.6 && R.beats[2].why.contains("where one was due"));
        T.ok("counts 1 / 1 / 1 / 0, checked 2", R.upper == 1 && R.lower == 1 && R.notEarly == 1 && R.cannotTell == 0 && R.checked() == 2);
        String line = EarlyType.line(R);
        T.ok("line: types, rate per minute over 4.0 clean minutes with its range, 'cannot be certain', the doctor sentence", line.startsWith("3 beats came early by timing; checked on the trace: 1 likely from the upper chambers, 1 likely from the lower chambers, 1 not an early beat")
                && line.contains("About 0.50 per minute over 4.0 clean minutes (range 0.06 to 1.81).") && line.contains("cannot be certain") && line.contains("worth showing to a doctor") && !line.toLowerCase(java.util.Locale.UK).contains("risk"));
        // Poisson exact ranges (Garwood): k = 0 -> 0..3.689, 1 -> 0.0253..5.572, 2 -> 0.2422..7.225, 10 -> 4.795..18.39
        double[] p0 = EarlyType.poisson95(0), p1 = EarlyType.poisson95(1), p2 = EarlyType.poisson95(2), p10 = EarlyType.poisson95(10);
        T.ok("exact Poisson 95 % ranges (0, 1, 2, 10)", p0[0] == 0 && Math.abs(p0[1] - 3.689) < 0.002 && Math.abs(p1[0] - 0.0253) < 0.0005 && Math.abs(p1[1] - 5.572) < 0.002 && Math.abs(p2[0] - 0.2422) < 0.0005 && Math.abs(p2[1] - 7.225) < 0.002
                && Math.abs(p10[0] - 4.795) < 0.002 && Math.abs(p10[1] - 18.39) < 0.01);
        // seen on 2 leads
        T.eq("seen on 2 leads: a second lead's early beat within 40 ms of the upper beat only", 1, EarlyType.seenOn2Leads(R, new double[] { R.beats[0].tS + 0.03, R.beats[1].tS + 0.05, R.beats[2].tS }));
        T.ok("... marked on that beat and in the line; 'not an early beat' never counts", R.beats[0].twoLeads && !R.beats[1].twoLeads && !R.beats[2].twoLeads && EarlyType.line(R).contains("1 was seen on 2 leads."));
        // cannot tell: a short reading (fewer than 8 regular beats)
        int[] sp = { 250, 750, 1250, 1750, 2080, 2900, 3400, 3900, 4400 }; double[] ys = noise(5 * FS, 2, 0.005); for (int p : sp) beat(ys, p, false, 1.0);
        Object[] os = rrOf(sp); EarlyType.Result Rs = EarlyType.check(ys, (double[]) os[0], (double[]) os[1], (boolean[]) os[2], 4.5);
        T.ok("fewer than 8 regular beats: every flag 'cannot tell'", Rs != null && Rs.flagged >= 1 && Rs.cannotTell == Rs.flagged && Rs.checked() == 0 && Rs.beats[0].why.contains("no average beat"));
        // cannot tell: noisy neighbours
        double[] yn = y.clone(); java.util.Random rn = new java.util.Random(3); int e0 = pos[11];
        for (int i = e0 - 4 * FS; i < e0 + 5 * FS; i++) if (Math.abs(i - e0) > 120) yn[i] += 0.6 * rn.nextGaussian();
        EarlyType.Result Rn = EarlyType.check(yn, rr, ts, ef, 240);
        T.ok("the 4 + 4 neighbours of the upper beat noisy: that beat 'cannot tell'", Rn != null && Rn.beats[0].type == EarlyType.CANNOT_TELL && Rn.beats[0].why.contains("noisy"));
        T.ok("null / empty input: null or nothing flagged, never throws", EarlyType.check(null, rr, ts, ef, 1) == null && EarlyType.check(y, new double[0], new double[0], new boolean[0], 1).flagged == 0 && EarlyType.line(null).isEmpty());
        // FIX ROUND S7 (REVIEW148C SHOULD-7): final_mg.py's order and NaN handling (EarlyType.decide)
        double NaN = Double.NaN;
        T.ok("S7: 'cannot tell' before the expected-beat gate: low reading median (0.5) or noisy neighbours (0.85) with a normal QRS where the beat was due -> 'cannot tell', not 'not an early beat'",
                EarlyType.decide(0.9, 0.5, 0.95, false, 0.9, 0.9, 1.0, 0.1, null) == EarlyType.CANNOT_TELL && EarlyType.decide(0.9, 0.95, 0.85, false, 0.9, 0.9, 1.0, 0.1, null) == EarlyType.CANNOT_TELL
                && EarlyType.decide(0.9, 0.95, 0.95, false, 0.9, 0.9, 0.5, 0.1, null) == EarlyType.NOT_EARLY);
        String[] wy = new String[1];
        T.ok("S7: a neighbour value that cannot be made (NaN) is neutral (typed by shape, as final_mg); no QRS correlation -> 'cannot tell'; no reference gap L -> 'cannot tell'",
                // was: EarlyType.decide(0.9, 0.95, NaN, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.UPPER && EarlyType.decide(0.4, 0.95, NaN, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.LOWER      // 0.150.0 E2 (was)
                EarlyType.decide(0.9, 0.95, NaN, false, NaN, NaN, 0.9, 0.1, null) == EarlyType.UPPER && EarlyType.decide(0.4, 0.95, NaN, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.LOWER      // 0.150.0 E2: renewed on purpose: an 'upper' beat needs an incomplete pause (C 0.9; C 1.0 is 'type unclear', Rhythm150Test)
                && EarlyType.decide(NaN, 0.95, 0.95, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.CANNOT_TELL && EarlyType.decide(0.9, 0.95, 0.95, true, NaN, NaN, NaN, 0.1, wy) == EarlyType.CANNOT_TELL && wy[0].equals("no usual gap to compare it with"));
        T.ok("S7: the gate (eb > 0.6 and height > 0.6, or C < 0.6), then lower (cq < 0.6 or rs > 0.5), else upper; the edges as final_mg (0.6 itself is not over 0.6)",
                // was: EarlyType.decide(0.9, 0.95, 0.95, false, 0.61, 0.61, 1.0, 0.1, null) == EarlyType.NOT_EARLY && EarlyType.decide(0.9, 0.95, 0.95, false, 0.6, 0.9, 1.0, 0.1, null) == EarlyType.UPPER      // 0.150.0 E2 (was)
                EarlyType.decide(0.9, 0.95, 0.95, false, 0.61, 0.61, 1.0, 0.1, null) == EarlyType.NOT_EARLY && EarlyType.decide(0.9, 0.95, 0.95, false, 0.6, 0.9, 0.9, 0.1, null) == EarlyType.UPPER      // 0.150.0 E2: renewed on purpose (C 0.9: an incomplete pause)
                && EarlyType.decide(0.9, 0.95, 0.95, false, NaN, NaN, 0.6, 0.1, null) == EarlyType.UPPER && EarlyType.decide(0.9, 0.95, 0.95, false, NaN, NaN, 1.0, 0.51, null) == EarlyType.LOWER
                // was: && EarlyType.decide(0.59, 0.95, 0.95, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.LOWER && EarlyType.decide(0.6, 0.95, 0.95, false, NaN, NaN, 1.0, 0.5, null) == EarlyType.UPPER);      // 0.150.0 E2 (was)
                && EarlyType.decide(0.59, 0.95, 0.95, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.LOWER && EarlyType.decide(0.6, 0.95, 0.95, false, NaN, NaN, 0.9, 0.5, null) == EarlyType.UPPER);      // 0.150.0 E2: renewed on purpose (C 0.9: an incomplete pause)
        // the rhythm-word gate (EcgReport.earlyGate148)
        RhythmRule.Decision d5 = new RhythmRule.Decision(); d5.word = RhythmRule.EARLY_BEATS; d5.step = 5;
        EcgR16Analyzer.Result rr0 = new EcgR16Analyzer.Result(); rr0.rrMs = rr; rr0.rrTimeS = ts; rr0.intervals = rr.length; rr0.timing = RhythmRule.timing(rr, new boolean[rr.length], null);
        rr0.early148 = R;
        T.ok("gate: 2 checked beats keep 'Early beats'", EcgReport.earlyGate148(rr0, d5) == d5);
        EarlyType.Result one = new EarlyType.Result(); one.flagged = 3; one.upper = 1; one.notEarly = 2; rr0.early148 = one;
        T.ok("gate: 1 checked beat -> the word is decided again (not 'Early beats')", EcgReport.earlyGate148(rr0, d5).word != RhythmRule.EARLY_BEATS);
        rr0.early148 = null;
        T.ok("gate: no check (no strip) -> the decision stands", EcgReport.earlyGate148(rr0, d5) == d5);
        RhythmRule.Decision d8 = new RhythmRule.Decision(); d8.word = RhythmRule.REGULAR; d8.step = 8; rr0.early148 = one;
        T.ok("gate: any other word stands", EcgReport.earlyGate148(rr0, d8) == d8);
        // FIX ROUND S1 (REVIEW148C SHOULD-1) / F3 (SMOKE148 issue 3): one helper sets early148 for the report, the one-page PDF and the doctor page; only on a heart reading of grade A-C
        EcgR16Analyzer.Strip st1 = new EcgR16Analyzer.Strip(); st1.mv = y;
        EcgR16Analyzer.Result h1 = new EcgR16Analyzer.Result(); h1.rrMs = rr; h1.rrTimeS = ts; h1.intervals = rr.length; h1.usableSeconds = 240; h1.recordsIn = 240; h1.timing = RhythmRule.timing(rr, new boolean[rr.length], null);
        EcgReport.checkEarly148(h1, st1); EarlyType.Result first = h1.early148; EcgReport.checkEarly148(h1, st1);
        T.ok("helper: a heart reading of grade " + EcgReport.grade(h1).letter + " gets its beats checked once (a second call keeps the same result)", first != null && h1.early148 == first && EcgReport.grade(h1).letter != 'D');
        EcgR16Analyzer.Result h2 = new EcgR16Analyzer.Result(); h2.rrMs = rr; h2.rrTimeS = ts; h2.intervals = rr.length; h2.usableSeconds = 240; h2.recordsIn = 240; h2.timing = h1.timing; h2.notHeart = "test tone";
        EcgReport.checkEarly148(h2, st1);
        EcgR16Analyzer.Result h3 = new EcgR16Analyzer.Result(); h3.rrMs = rr; h3.rrTimeS = ts; h3.intervals = 5; h3.usableSeconds = 240; h3.recordsIn = 240; h3.timing = h1.timing;
        EcgReport.checkEarly148(h3, st1); EcgReport.checkEarly148(h1 == null ? null : new EcgR16Analyzer.Result(), null); EcgReport.checkEarly148(null, st1);
        T.ok("helper: not a heart, or grade D, or no strip: nothing checked (the section and caption stay off), never throws", h2.early148 == null && h3.early148 == null && EcgReport.grade(h3).letter == 'D');
        EcgR16Analyzer.Result h4 = new EcgR16Analyzer.Result(); h4.early = 5; EarlyType.Result e4 = new EarlyType.Result(); e4.flagged = 5; e4.upper = 2; e4.notEarly = 3; h4.early148 = e4;
        OnePage.Data od = new OnePage.Data(); od.early = EcgReport.earlyCount148(h4); od.earlyHow148 = "counted by timing, then c" + EcgReport.earlyCaption148(e4).substring(1);
        String[] erow = null; for (String[] x : OnePage.rows(od)) if (x[0].equals("Early beats")) erow = x;
        OnePage.Data od0 = new OnePage.Data(); od0.early = 4; String[] erow0 = null; for (String[] x : OnePage.rows(od0)) if (x[0].equals("Early beats")) erow0 = x;
        T.ok("one-page row: the report's count (5 - 3 ruled out = 2) and its types; unchecked rows keep the old words", erow != null && erow[1].equals("2") && erow[2].equals("counted by timing, then checked on the trace: 2 likely upper chambers, 3 ruled out.")
                && erow0 != null && erow0[2].equals("counted by the timing and shape screen; not checked") && EcgReport.earlyCount148(new EcgR16Analyzer.Result()) == 0);
        String opg = T.text("app/src/main/java/com/noop/mgecg/OnePage.java"), dpg = T.text("app/src/main/java/com/noop/mgecg/DoctorPage.java");
        T.ok("wired: html(), OnePage.from (before the rhythm word) and DoctorPage.rhythmInput call checkEarly148; OnePage's count is earlyCount148",
                T.text("app/src/main/java/com/noop/mgecg/EcgReport.java").contains("        checkEarly148(r, strip);      // 0.148.0 J") && opg.contains("        EcgReport.checkEarly148(res, strip);      // 0.148.0 J") && opg.indexOf("EcgReport.checkEarly148(res, strip);") < opg.indexOf("d.rhythm = RhythmStatement.of(DoctorPage.rhythmInput(res, strip));")
                && opg.contains("d.early = EcgReport.earlyCount148(res);") && dpg.contains("            EcgReport.checkEarly148(r, s);      // 0.148.0 J") && dpg.indexOf("EcgReport.checkEarly148(r, s);") < dpg.indexOf("in.appWord = OnePage.plain(EcgReport.rhythmTile(r)[0]);"));
        // hooks (source)
        String er = T.text("app/src/main/java/com/noop/mgecg/EcgReport.java");
        T.ok("EcgReport: html() runs the check on its strip, rhythmTile gates the word, the tile / explainer / line", er.contains("r.early148 = EarlyType.check(strip.mv, r.rrMs, r.rrTimeS, r.timing.early, r.usableSeconds);") && er.contains("d = earlyGate148(r, d);")
                && er.contains("r.early - r.early148.notEarly") && er.contains("why(\"Early beats on this reading\", EarlyType.line(r.early148))"));
        // was: T.ok("FIX ROUND F3 (SMOKE148 issue 3): the early-beat section and the types caption only on a heart reading of grade A-C", er.contains("r.timing != null && r.notHeart == null && grade(r).letter != 'D') r.early148 = EarlyType.check(")      // 0.150.0 E1 (was)
        // was: T.ok("FIX ROUND F3 (SMOKE148 issue 3): the early-beat section only on a heart reading of grade A-C (0.150.0 E1: or a grade-D reading made D only by odd-shaped beats), the types caption only on a usable one", Build149Test.noComments(er).contains("r.timing != null && r.notHeart == null && (grade(r).letter != 'D' || poorFromShapes150(r))) r.early148 = EarlyType.check(")      // 0.150.0 E1: renewed on purpose (the live line, not its was-line)      // 0.155.0 PINS (was)
        T.ok("FIX ROUND F3 (SMOKE148 issue 3): the early-beat section only on a heart reading of grade A-C (0.150.0 E1: or a grade-D reading made D only by odd-shaped beats), the types caption only on a usable one", Build149Test.noComments(er).contains("r.timing != null && r.notHeart == null && (grade(r).letter != 'D' || poorFromShapes150(r))) { r.early148 = early155(r, strip); HrGuards.again155(r, strip.startUnix); }")      // 0.150.0 E1: renewed on purpose (the live line, not its was-line)      // 0.155.0 PINS
                // was: && er.contains("r.early148.flagged > 0 && r.notHeart == null && g != null && g.letter != 'D') b.append(why(\"Early beats on this reading\"") && er.contains("r.early148.flagged == 0 || !usableReading || r.notHeart != null ? \"Beats that came sooner than expected.\" : earlyCaption148(r.early148)"));      // 0.150.0 E1 (was)
                && Build149Test.noComments(er).contains("r.early148.flagged > 0 && r.notHeart == null && g != null && (g.letter != 'D' || poorFromShapes150(r))) b.append(why(\"Early beats on this reading\"") && er.contains("r.early148.flagged == 0 || !usableReading || r.notHeart != null ? \"Beats that came sooner than expected.\" : earlyCaption148(r.early148)"));      // 0.150.0 E1: renewed on purpose
        T.ok("Result.early unchanged (the analyser's E1 count); early148 transient", !Build148Util.tagged(T.text("app/src/main/java/com/noop/mgecg/EcgR16Analyzer.java"), "J").contains("r.early =") && T.text("app/src/main/java/com/noop/mgecg/EcgR16Analyzer.java").contains("public transient EarlyType.Result early148;"));
        T.ok("EarlyType is pure (no Android, no store)", !H10FreezeTest.codeOf(T.text("app/src/main/java/com/noop/mgecg/EarlyType.java")).contains("android.") && !H10FreezeTest.codeOf(T.text("app/src/main/java/com/noop/mgecg/EarlyType.java")).contains("SharedPreferences"));
        System.exit(T.done());
    }
}
