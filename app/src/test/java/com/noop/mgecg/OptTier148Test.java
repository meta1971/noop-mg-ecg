package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (A) NEW. OPTICAL TIER (agent OPT2) in StrapDecode.measureOptical, display only: a regular window (CV < 0.10) keeps the mean to the bit; CV 0.10-0.25 shows
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
//   60000 / the median of the intervals without the 333 / 2400 stand-ins; CV >= 0.25 shows the mean of the strap's own per-second pulse rate (R18 b22) over the same rows; fewer than 10
//   kept intervals / b22 rows = the mean; optCv / optN are those of all the intervals; optHow, the stand-in count and the 'below' wording on the row; StrapTrust says how the pulse was made.
//   Synthetic strips only (StandInTest's layout: B at strip second 0, rows 1..29 in the window).
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

public final class OptTier148Test {
    private OptTier148Test() {}

    static EcgR16Analyzer.Strip strip(int[][] rr, int[] hr) {
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip();
        int n = rr.length; s.recStream0 = new int[n]; s.recCount = new int[n];
        for (int i = 0; i < n; i++) { s.recStream0[i] = i * StrapDecode.FS; s.recCount[i] = StrapDecode.FS; }
        s.r18Rr = rr; if (hr != null) s.r18Hr = hr;
        return s;
    }
    static StrapDecode.Win measure(int[][] rr, int[] hr) { StrapDecode.Win w = new StrapDecode.Win(); w.c = 1; w.bMs = StrapDecode.MS0; StrapDecode.measureOptical(w, strip(rr, hr)); return w; }
    /** The 0.147.0 rule on the same rows (1..29): 60000 / mean of every v > 0, and its CV. */
    static double[] oldRule(int[][] rr) { double s = 0, s2 = 0; int n = 0; for (int j = 1; j <= 29 && j < rr.length; j++) for (int v : rr[j]) if (v > 0) { s += v; s2 += (double) v * v; n++; } double m = s / n; return new double[] { 60000.0 / m, Math.sqrt(Math.max(0, s2 / n - m * m)) / m, n }; }
    static int[] flat(int v, int n) { int[] h = new int[n]; java.util.Arrays.fill(h, v); return h; }
    static int[][] rows(int n, java.util.function.IntFunction<int[]> f) { int[][] r = new int[n][]; for (int j = 0; j < n; j++) r[j] = f.apply(j); return r; }

    public static void main(String[] a) throws Exception {
        T.suite("OptTier148Test");
        T.ok("constants: CV limits 0.10 / 0.25, at least 10 (OPT_MIN_N), stand-ins 333 / 2400 (500 kept)", StrapDecode.OPT_CV_MAX == 0.10 && StrapDecode.OPT_HR_CV == 0.25 && StrapDecode.OPT_MIN_N == 10
                && "[333, 2400]".equals(java.util.Arrays.toString(StrapDecode.STAND_IN_MS)) && StrapDecode.standIn(333) && StrapDecode.standIn(2400) && !StrapDecode.standIn(500) && !StrapDecode.standIn(332) && !StrapDecode.standIn(2399));
        // (1) regular window: the 0.147.0 mean to the bit
        int[][] reg = rows(40, j -> new int[] { 950 + (j * 37) % 100 });
        StrapDecode.Win r = measure(reg, flat(80, 40)); double[] o = oldRule(reg);
        T.ok("regular (CV " + String.format("%.3f", r.optCv) + " < 0.10): the mean as before, bit for bit; optHow MEAN; b22 (80) ignored", r.optHr == o[0] && r.optCv == o[1] && r.optN == (int) o[2] && r.optHow == StrapDecode.OPT_HOW_MEAN && r.optCv < 0.10);
        T.ok("regular: the row text is the 0.147.0 text (no 'median', no 'per-second pulse rate', no stand-in note)", StrapDecode.opticalRows(60, r).get(0)[1].startsWith(String.format(java.util.Locale.UK, "%.1f bpm from 29 optical beat intervals of the strap's per-second record over B to B + 29 s (beat-to-beat spread %.1f %%)", r.optHr, 100 * r.optCv)) && !StrapDecode.opticalRows(60, r).get(0)[1].contains("stand-in"));
        // (2) uneven: 800 / 1000 / 1200 (CV 0.163) plus two 333 stand-ins
        int[][] mid = rows(40, j -> new int[] { 800 + 200 * (j % 3) }); mid[4] = new int[] { mid[4][0], 333 }; mid[11] = new int[] { 333, mid[11][0] };
        StrapDecode.Win m = measure(mid, flat(70, 40)); double[] om = oldRule(mid);
        T.ok("uneven (CV " + String.format("%.3f", m.optCv) + " in [0.10, 0.25)): optCv / optN those of ALL intervals (31), as before", m.optCv == om[1] && m.optN == 31 && m.optCv >= 0.10 && m.optCv < 0.25);
        T.near("uneven: 60000 / median of the 29 kept intervals = 60 bpm (the mean said " + String.format("%.1f", om[0]) + ")", 60.0, m.optHr, 1e-9);
        T.ok("uneven: optHow MEDIAN, 2 stand-ins counted, 29 kept", m.optHow == StrapDecode.OPT_HOW_MEDIAN && m.optStandIns == 2 && m.optKept == 29);
        String mt = StrapDecode.opticalRows(70, m).get(0)[1];
        T.ok("uneven: the row says median of 29, spread over all 31, and '2 stand-in values (333 / 2400 ms) left out'", mt.startsWith("60.0 bpm from the median of 29 optical beat intervals") && mt.contains("over all 31, so not their mean") && mt.contains("; 2 stand-in values (333 / 2400 ms) left out"));
        // a 500 in the median tier is kept (500 is not a stand-in)
        int[][] mid5 = rows(40, j -> new int[] { 800 + 200 * (j % 3) }); mid5[6] = new int[] { 500, mid5[6][0] };
        StrapDecode.Win m5 = measure(mid5, null);
        T.ok("uneven with a 500: kept in the median (30 kept, 0 stand-ins)", m5.optHow == StrapDecode.OPT_HOW_MEDIAN && m5.optKept == 30 && m5.optStandIns == 0);
        // (3) very uneven: 500 / 1500 (CV 0.5) -> b22
        int[][] hi = rows(40, j -> new int[] { j % 2 == 0 ? 500 : 1500 }); hi[7] = new int[] { 2400, hi[7][0] };
        int[] hr = new int[40]; for (int j = 0; j < 40; j++) hr[j] = 60 + (j % 5);
        StrapDecode.Win h = measure(hi, hr); double[] oh = oldRule(hi);
        double want = 0; for (int j = 1; j <= 29; j++) want += hr[j]; want /= 29;
        T.near("very uneven (CV " + String.format("%.2f", h.optCv) + " >= 0.25): the mean of b22 over the same 29 rows", want, h.optHr, 1e-12);
        T.ok("very uneven: optHow STRAP_HR; optCv / optN as before; 1 stand-in counted", h.optHow == StrapDecode.OPT_HOW_STRAP_HR && h.optCv == oh[1] && h.optN == (int) oh[2] && h.optStandIns == 1);
        String ht = StrapDecode.opticalRows(62, h).get(0)[1];
        T.ok("very uneven: the row says the strap's own per-second pulse rate and 'too uneven to average'", ht.contains("bpm, the strap's own per-second pulse rate over B to B + 29 s: its 30 optical beat intervals there were too uneven to average") && ht.contains("; 1 stand-in value (333 / 2400 ms) among the intervals, not used"));
        // b22 rows: zeros and rows outside the window do not count; fewer than 10 -> the mean
        int[] few = new int[40]; for (int j = 1; j <= 9; j++) few[j] = 64; for (int j = 30; j < 40; j++) few[j] = 99;
        StrapDecode.Win hf = measure(hi, few);
        T.ok("very uneven, only 9 b22 rows in the window: FIX ROUND NIT-2 (REVIEW148C) the median tier, as OPT2's verified patch (optHow MEDIAN, " + hf.optKept + " kept)", hf.optHow == StrapDecode.OPT_HOW_MEDIAN && hf.optKept >= 10 && hf.optKept < hf.optN);
        StrapDecode.Win hn = measure(hi, null);
        T.ok("very uneven, no b22 at all (old strip): NIT-2 the median tier too (OPT2)", hn.optHow == StrapDecode.OPT_HOW_MEDIAN && hn.optHr == hf.optHr);
        int[] ten = new int[40]; for (int j = 1; j <= 10; j++) ten[j] = 66;
        T.near("very uneven, exactly 10 b22 rows: their mean", 66.0, measure(hi, ten).optHr, 1e-12);
        // fewer than 10 kept intervals in the median tier -> the mean
        int[][] fk = rows(40, j -> new int[] { j <= 9 ? 800 + 200 * (j % 3) : 0 }); for (int j = 1; j <= 9; j++) fk[j] = new int[] { fk[j][0], 333 }; fk[10] = new int[] { 2400 };      // FIX ROUND NIT-2: 9 kept intervals (was 11, which only passed through the strap-HR branch)
        StrapDecode.Win f = measure(fk, null);
        T.ok("uneven but < 10 intervals left after the stand-ins: the mean (optHow " + f.optHow + ", CV " + String.format("%.2f", f.optCv) + ")", f.optN >= 10 && (f.optCv >= 0.25 || f.optHow == StrapDecode.OPT_HOW_MEAN) && (f.optHow == StrapDecode.OPT_HOW_MEAN) && f.optHr == oldRule(fk)[0]);
        // under OPT_MIN_N intervals in all: no value, as before
        StrapDecode.Win z = measure(rows(40, j -> j >= 1 && j <= 9 ? new int[] { 1000 } : new int[0]), flat(60, 40));
        T.ok("9 intervals in all: no optical pulse (as before)", Double.isNaN(z.optHr) && z.optN == 0 && StrapDecode.opticalRows(60, z).isEmpty());
        // (4) the 'within 2 bpm' text (OPT2 option 6)
        T.ok("strap 4 bpm BELOW the pulse: 'is 4.0 bpm below it', not 'within 2 bpm'", StrapDecode.opticalRows(56, m).get(0)[1].contains(". The strap's 56 is 4.0 bpm below it") && !StrapDecode.opticalRows(56, m).get(0)[1].contains("within"));
        T.ok("strap 1 bpm below: still 'within 2 bpm'", StrapDecode.opticalRows(59, m).get(0)[1].contains(". The strap's 59 is within 2 bpm of it"));
        T.ok("strap 5 bpm above: 'above it' as before", StrapDecode.opticalRows(65, m).get(0)[1].contains(". The strap's 65 is 5.0 bpm above it"));
        T.ok("strap exactly 2 bpm below: within (the limit is 'more than 2')", StrapDecode.opticalRows(58, m).get(0)[1].contains("within 2 bpm"));
        // (5) StrapTrust: optHow copied and worded
        for (int[] c : new int[][] { { StrapDecode.OPT_HOW_MEAN }, { StrapDecode.OPT_HOW_MEDIAN }, { StrapDecode.OPT_HOW_STRAP_HR } }) {
            StrapTrust.In in = new StrapTrust.In(); in.optHr = 61.0; in.optCv = 0.272; in.optN = 20; in.optHow = c[0]; in.hrByte = 64; in.result = 6;
            String all = ""; for (String[] row : StrapTrust.evaluate(in).rows) all += row[1] + "\n";
            String want2 = c[0] == StrapDecode.OPT_HOW_STRAP_HR ? "(the strap's per-second pulse rate, its 20 optical intervals too uneven to average, spread 27.2 %)" : c[0] == StrapDecode.OPT_HOW_MEDIAN ? "(median of 20 optical intervals, spread 27.2 %)" : "(20 optical intervals, spread 27.2 %)";
            T.ok("StrapTrust row, optHow " + c[0] + ": " + want2, all.contains("our wrist pulse 61.0 bpm over the strap's window B to B + 29 s " + want2));
        }
        String sd = T.text("app/src/main/java/com/noop/mgecg/StrapDecode.java");
        T.ok("trustIn copies optHow and (FIX ROUND NIT-1) optKept", sd.contains("in.optN = w.optN; in.optHow = w.optHow; in.optKept = w.optKept; }      // 0.148.0 A"));
        StrapTrust.In ik = new StrapTrust.In(); ik.optHr = 61.0; ik.optCv = 0.172; ik.optN = 20; ik.optKept = 18; ik.optHow = StrapDecode.OPT_HOW_MEDIAN; ik.hrByte = 64; ik.result = 6;
        String allk = ""; for (String[] row : StrapTrust.evaluate(ik).rows) allk += row[1] + "\n";
        T.ok("FIX ROUND NIT-1 (REVIEW148C): the median row counts the intervals it used: '(median of 18 of 20 optical intervals, spread 17.2 %)'", allk.contains("our wrist pulse 61.0 bpm over the strap's window B to B + 29 s (median of 18 of 20 optical intervals, spread 17.2 %)"));
        // (6) scope: display only; no stored value or night path uses the tier
        for (String fn : new String[] { "SleepNight.java", "RingDetail.java", "NightHrvCheck.java", "SleepStagerV3.java", "IrregularWatch.java", "DayLog.java", "RhythmData.java" }) {
            java.io.File x = T.repo("app/src/main/java/com/noop/mgecg/" + fn);
            T.ok(fn + ": no STAND_IN_MS / OPT_HOW / standIn use", !x.isFile() || (!T.text("app/src/main/java/com/noop/mgecg/" + fn).contains("STAND_IN_MS") && !T.text("app/src/main/java/com/noop/mgecg/" + fn).contains("OPT_HOW_") && !T.text("app/src/main/java/com/noop/mgecg/" + fn).contains("StrapDecode.standIn")));
        }
        java.io.File[] fs = T.repo("app/src/main/java/com/noop/mgecg/").listFiles(); StringBuilder users = new StringBuilder();
        if (fs != null) for (java.io.File x : fs) if (x.getName().endsWith(".java") && !x.getName().equals("StrapDecode.java") && !x.getName().equals("StrapTrust.java") && H10FreezeTest.codeOf(T.text("app/src/main/java/com/noop/mgecg/" + x.getName())).matches("(?s).*(STAND_IN_MS|OPT_HOW_|optHow).*")) users.append(' ').append(x.getName());
        T.eq("no other main file uses the tier", "", users.toString());
        // was: T.ok("night rule 16 / rest rule 6 unchanged", DayLog.NIGHT_RULE == 16 && RhythmData.REST_RULE == 6);      // 0.149.0 R (was)
        T.ok("night rule 18 / rest rule 8 (0.150.0 M1)", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.ok("night rule 17 / rest rule 7 (0.149.0 R)", DayLog.NIGHT_RULE == 17 && RhythmData.REST_RULE == 7);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        System.exit(T.done());
    }
}
