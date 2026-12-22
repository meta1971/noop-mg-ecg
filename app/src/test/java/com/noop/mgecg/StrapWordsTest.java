package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (C) NEW. StrapWords: the strap verdict's words per WHOOP's ECG IFU rev 7 (ECGCHK W2-W11) and HYPNOS options 1-2. Labels at every HR edge for codes 0-7,
//   the stored keys unchanged (StrapVerdict.category / MainActivity.strapCategory), displayKey, the doctor line only on the strap's possible AFib, result 2 with only the noise bit, the
//   cool-down rule (three failed tries in a row within 15 min), the ECG_STRAP_OVERCOUNT research line (log only), and the callers (source). Synthetic values only.
// FILE VERSION 0.150.0 (22 Dec 2026): (U4) renewed on purpose: the over-count log line ends shown=yes (REVIEW149 NIT-2).      // (after the earlier header: Build148Test checks the file starts with its own)

public final class StrapWordsTest {
    private StrapWordsTest() {}

    static final int[] H = { 0, 50, 51, 99, 100, 150, 151, 200, 201 };
    static String lab(int code) { StringBuilder b = new StringBuilder(); for (int h : H) b.append(b.length() > 0 ? "|" : "").append(StrapWords.label(code, h)); return b.toString(); }

    public static void main(String[] a) throws Exception {
        T.suite("StrapWordsTest");
        String U = "Unreadable", HI = "High heart rate, AFib not checked (rate too high)";
        T.eq("code 1: Sinus 51-99", U + "|" + U + "|Sinus rhythm|Sinus rhythm|" + U + "|" + U + "|" + U + "|" + U + "|" + U, lab(1));
        T.eq("code 3: 'Low heart rate, AFib not checked (rate too low)' at 50 and below", "Low heart rate, AFib not checked (rate too low)|Low heart rate, AFib not checked (rate too low)|" + U + "|" + U + "|" + U + "|" + U + "|" + U + "|" + U + "|" + U, lab(3));
        T.eq("code 4: 'Possible' kept at 100-150; not checked above 150", U + "|" + U + "|Possible AFib|Possible AFib|Possible AFib, high heart rate|Possible AFib, high heart rate|" + HI + "|" + HI + "|" + U, lab(4));
        T.eq("code 5: not detected at 100-150, not checked above 150", U + "|" + U + "|" + U + "|" + U + "|High heart rate, AFib not detected|High heart rate, AFib not detected|" + HI + "|" + HI + "|" + U, lab(5));
        T.eq("code 6: 'Inconclusive: the strap could not classify it' at any rate", "Inconclusive: the strap could not classify it", StrapWords.label(6, 0) + "" );
        T.ok("codes 0 / 2 / 7: Unreadable", StrapWords.label(0, 70).equals(U) && StrapWords.label(2, 70).equals(U) && StrapWords.label(7, 70).equals(U));
        // same bands as the keys (only the words differ): Unreadable exactly where category() says Unreadable
        boolean same = true; for (int c = 0; c <= 7; c++) for (int h = 0; h <= 230; h++) same &= StrapWords.label(c, h).equals(U) == StrapVerdict.category(c, h).equals(U);
        T.ok("the label is Unreadable exactly where StrapVerdict.category is (codes 0-7, 0-230 bpm)", same);
        T.ok("stored keys unchanged: category(4, 120) / strapCategory(4, 120) 'AFib with high heart rate', strapCategory(5, 120) 'High heart rate (no AFib)', category(6, 70) 'Inconclusive'",
                StrapVerdict.category(4, 120).equals("AFib with high heart rate") && MainActivity.strapCategory(4, 120).equals("AFib with high heart rate") && MainActivity.strapCategory(5, 120).equals("High heart rate (no AFib)") && StrapVerdict.category(6, 70).equals("Inconclusive"));
        // displayKey: every key a code can store, in the label's words
        boolean dk = true; for (int c = 1; c <= 6; c++) for (int h = 30; h <= 210; h++) { String k = MainActivity.strapCategory(c, h); dk &= StrapWords.displayKey(k).equals(StrapWords.label(c, h)) || (c == 4 && h >= 151 && h <= 200) || (c == 5 && h >= 151 && h <= 200); }
        T.ok("displayKey(strapCategory(c, hr)) = label(c, hr) for codes 1-6 (the shared 'High heart rate' key of codes 4 / 5 above 150 maps to 'not checked')", dk && StrapWords.displayKey("High heart rate").equals(HI));
        T.ok("displayKey: 0.147.0 display words and other text pass through / map", StrapWords.displayKey("High heart rate (readable)").equals("High heart rate, AFib not detected") && StrapWords.displayKey("No verdict").equals("No verdict") && StrapWords.displayKey(null) == null && StrapWords.displayKey("Sinus rhythm").equals("Sinus rhythm"));
        // doctor line only on the strap's possible AFib
        T.ok("saysPossibleAf: code 4 at 51-150 only", StrapWords.saysPossibleAf(4, 51) && StrapWords.saysPossibleAf(4, 150) && !StrapWords.saysPossibleAf(4, 50) && !StrapWords.saysPossibleAf(4, 151) && !StrapWords.saysPossibleAf(5, 120) && !StrapWords.saysPossibleAf(6, 80) && !StrapWords.saysPossibleAf(1, 70));
        T.ok("Labels.strapCheck: the doctor line on code 4 at 120, not on code 5 / 1 / 4 at 160", Labels.strapCheck(4, 120, 0).endsWith(StrapWords.DOCTOR_AF) && !Labels.strapCheck(5, 120, 0).contains("doctor") && !Labels.strapCheck(1, 70, 0).contains("doctor") && !Labels.strapCheck(4, 160, 0).contains("doctor"));
        RhythmStatement.Input ri = new RhythmStatement.Input(); ri.strapCode = 4; ri.strapHr = 88; ri.appWord = "Regular";
        RhythmStatement.Input rj = new RhythmStatement.Input(); rj.strapCode = 1; rj.strapHr = 70; rj.appWord = "AF-like pattern";
        T.ok("RhythmStatement: the doctor line when the strap says code 4 (mixed), not when only the app sees AF", RhythmStatement.of(ri).detail.endsWith(StrapWords.DOCTOR_AF) && !RhythmStatement.of(rj).detail.contains(StrapWords.DOCTOR_AF));
        // FIX ROUND F5 (coordinator's decision): the doctor line stays on code 4; when ECG_STRAP_OVERCOUNT fires one sentence adds what our ECG read (A261-like: code 4, byte 27 74 bpm, our ECG 55 bpm)
        RhythmStatement.Input ro = new RhythmStatement.Input(); ro.strapCode = 4; ro.strapHr = 74; ro.appHr = 55; ro.ecgHr148 = 55; ro.appWord = "Regular";
        RhythmStatement.Input rn = new RhythmStatement.Input(); rn.strapCode = 4; rn.strapHr = 74; rn.appHr = 55; rn.ecgHr148 = 66; rn.appWord = "Regular";
        RhythmStatement.Input ru = new RhythmStatement.Input(); ru.strapCode = 5; ru.strapHr = 114; ru.appHr = 100; ru.appWord = "Inconclusive";      // A390-like: report HR 100, r.hr not passed
        T.ok("F5: the sentence follows the log line's HR (ecgHr148 = r.hr), not the report HR: 66 vs 74 -> none even with report HR 55; r.hr unknown -> none (A390: byte 27 114, r.hr 109.7, report HR lower)",
                !RhythmStatement.of(rn).detail.contains("over-counted") && !RhythmStatement.of(ru).detail.contains("over-counted"));
        String ds5 = T.text("app/src/main/java/com/noop/mgecg/DoctorPage.java"), er5f = T.text("app/src/main/java/com/noop/mgecg/EcgReport.java");
        T.ok("F5: EcgReport.meaning and DoctorPage.rhythmInput pass r.hr", ds5.contains("            in.ecgHr148 = r.hr;      // 0.148.0 C") && er5f.contains("            in.ecgHr148 = r.hr;      // 0.148.0 C"));
        String od = RhythmStatement.of(ro).detail, nd = RhythmStatement.of(rn).detail;
        T.ok("F5: over-count (74 vs 55 bpm): the doctor line kept, then 'probably over-counted beats; our analysis reads 'Regular''", od.contains(StrapWords.DOCTOR_AF) && od.endsWith("The strap's heart rate read well above our ECG's, so it probably over-counted beats; our analysis reads 'Regular'.")
                && od.indexOf(StrapWords.DOCTOR_AF) < od.indexOf("probably over-counted"));
        T.ok("F5: 8 bpm apart (not over 10): the doctor line only; code 1 / 6 / 2 never; no word -> 'no rhythm word'", nd.endsWith(StrapWords.DOCTOR_AF) && StrapWords.overCountSay(1, 90, 60, "Regular") == null && StrapWords.overCountSay(6, 90, 60, "Regular") == null
                && StrapWords.overCountSay(2, 90, 60, "Regular") == null && StrapWords.overCountSay(4, 70, 60, "Regular") == null && StrapWords.overCountSay(5, 130, 100, "-").endsWith("our analysis reads no rhythm word on this reading.")
                && StrapWords.overCountSay(4, 74, Double.NaN, "Regular") == null && (StrapWords.overCountSay(4, 74, 55, null) != null) == (StrapWords.overCountLine(4, 74, 55) != null));
        T.ok("F5: the result card appends the sentence (MainActivity, analysis thread, our rhythm word)", T.text("app/src/main/java/com/noop/mgecg/MainActivity.java").contains("String oc148 = StrapWords.overCountSay(ecgStrapResult, ecgStrapHr, r.hr, OnePage.plain(EcgReport.rhythmTile(r)[0])); if (oc148 != null) html0 += \"<br><small>\" + oc148 + \"</small>\";"));
        // result 6 and the retake rule
        T.ok("Labels result 6: label, WHOOP's 'possible arrhythmia' note, retake and the 15-min wait", Labels.strapCheck(6, 81, 0).startsWith("Inconclusive: the strap could not classify it. WHOOP's app adds the note 'possible arrhythmia'") && Labels.strapCheck(6, 81, 0).endsWith("after three failed tries, wait 15 minutes."));
        // result 2 by the reason byte
        T.ok("noiseOnly: code 2 with mask exactly 0x02", StrapWords.noiseOnly(2, 2) && !StrapWords.noiseOnly(2, 6) && !StrapWords.noiseOnly(2, 10) && !StrapWords.noiseOnly(2, 3) && !StrapWords.noiseOnly(1, 2) && !StrapWords.noiseOnly(2, 0));
        T.ok("Labels result 2, noise bit only: 'rejected it for noise ... see the app's own analysis'", Labels.strapCheck(2, 0, 2).startsWith("Unreadable: the strap rejected it for noise; the trace itself may still be readable: see the app's own analysis."));
        T.ok("Labels result 2, 'unstable' / 'not enough data': as before (no 'rejected it for noise')", !Labels.strapCheck(2, 0, 4).contains("rejected it for noise") && !Labels.strapCheck(2, 0, 8).contains("rejected") && !Labels.strapCheck(2, 0, 6).contains("rejected") && Labels.strapCheck(2, 0, 4).startsWith("Unreadable: the strap could not read this one"));
        // cool-down
        long t0 = 1_800_000_000L;
        T.ok("cool-down: 2 earlier failures (2, 0) within 15 min + this failure", StrapWords.coolDown(new long[][] { { t0 - 300, 2 }, { t0 - 600, 0 } }, t0, true));
        T.ok("cool-down: not when this try did not fail", !StrapWords.coolDown(new long[][] { { t0 - 300, 2 }, { t0 - 600, 2 } }, t0, false));
        T.ok("cool-down: a success in between ends the run", !StrapWords.coolDown(new long[][] { { t0 - 300, 1 }, { t0 - 600, 2 }, { t0 - 700, 2 } }, t0, true));
        T.ok("cool-down: an earlier failure older than 15 min does not count", !StrapWords.coolDown(new long[][] { { t0 - 300, 2 }, { t0 - 901, 2 } }, t0, true) && StrapWords.coolDown(new long[][] { { t0 - 300, 2 }, { t0 - 900, 2 } }, t0, true));
        T.ok("cool-down: this reading's own saved row (within 20 s) is not counted twice; later rows ignored", !StrapWords.coolDown(new long[][] { { t0 + 5, 2 }, { t0 - 300, 2 } }, t0, true) && !StrapWords.coolDown(new long[][] { { t0 + 100, 2 }, { t0 - 300, 2 } }, t0, true));
        T.ok("cool-down: result 6 is not a failed try (the IFU retakes it); null rows / history safe", !StrapWords.coolDown(new long[][] { { t0 - 300, 6 }, { t0 - 600, 2 } }, t0, true) && !StrapWords.coolDown(null, t0, true) && !StrapWords.coolDown(new long[][] { null, { t0 - 60 } }, t0, true));
        T.ok("cool-down text quotes the measured 25 / 36 vs 12 / 44", StrapWords.COOL_DOWN.contains("25 of 36") && StrapWords.COOL_DOWN.contains("12 of 44") && StrapWords.COOL_WINDOW_S == 900 && StrapWords.COOL_FAILS == 3);
        // over-count research line
        // was: T.eq("over-count: code 4, byte 27 95 vs ECG 80 (diff 15)", "ECG_STRAP_OVERCOUNT code=4 hr27=95 ecg_hr=80.0 diff=15.0 research=\"strap likely over-counted beats\" shown=no", StrapWords.overCountLine(4, 95, 80.0));      // 0.150.0 U4 (was)
        T.eq("over-count: code 4, byte 27 95 vs ECG 80 (diff 15)", "ECG_STRAP_OVERCOUNT code=4 hr27=95 ecg_hr=80.0 diff=15.0 research=\"strap likely over-counted beats\" shown=yes", StrapWords.overCountLine(4, 95, 80.0));      // 0.150.0 U4: renewed on purpose (REVIEW149 NIT-2)
        T.ok("over-count: code 5 at diff 10.5 yes; exactly 10 no; code 1 / 6 no; NaN / 0 no", StrapWords.overCountLine(5, 120, 109.5) != null && StrapWords.overCountLine(4, 90, 80.0) == null && StrapWords.overCountLine(1, 100, 70) == null
                && StrapWords.overCountLine(6, 100, 70) == null && StrapWords.overCountLine(4, 100, Double.NaN) == null && StrapWords.overCountLine(4, 0, 70) == null && StrapWords.overCountLine(4, 100, 0) == null);
        T.ok("ECG_STRAP_OVERCOUNT is a key-line token", java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains("ECG_STRAP_OVERCOUNT"));
        // callers (source)
        String S = "app/src/main/java/com/noop/mgecg/", ma = T.text(S + "MainActivity.java");
        T.ok("MainActivity: the screen label, red only on possible AFib, the mapping line, result 6 note + retake, noise-only, cool-down, doctor line, history display, over-count log",
                ma.contains("String shown147 = StrapWords.label(ecgStrapResult, hrForScreen);") && ma.contains("String color = StrapWords.saysPossibleAf(ecgStrapResult, hrForScreen) ? \"#FF5555\" :") && ma.contains("StrapWords.MAPPING")
                && ma.contains(".append(StrapWords.R6_NOTE).append(\". \").append(StrapWords.RETAKE)") && ma.contains("if (StrapWords.noiseOnly(2, ecgStrapMask))") && ma.contains("StrapWords.coolDownNow(this, ecgSessionStartUnix, true)")
                && ma.contains(".append(StrapWords.DOCTOR_AF)") && ma.contains(".append(StrapWords.displayKey(cat))") && ma.contains("StrapWords.overCountLine(ecgStrapResult, ecgStrapHr, r.hr)"));
        String live = UpdateCheckTest.un148(ma); StringBuilder nw = new StringBuilder(); for (String l : ma.split("\n", -1)) if (!l.contains("// was: ") && !l.startsWith("// FILE VERSION")) nw.append(l).append('\n');
        T.ok("'line for line' and the one-retry line only in was-lines now", live.contains("app line for line") && live.contains("offers one retry") && !nw.toString().contains("line for line") && !nw.toString().contains("offers one retry"));
        T.ok("EcgPage: the cool-down on the result card; EcgReport, GuidedEcg, StrapVerdict.describe, HealthActivity use the label / displayKey",
                T.text(S + "EcgPage.java").contains("StrapWords.coolDownNow(a, startSec, true)") && T.text(S + "EcgReport.java").contains("esc(StrapWords.label(strip.strapResult, Math.max(0, strip.strapHr))")
                && T.text(S + "GuidedEcg.java").contains("? EX_RESULT4 : StrapWords.label(result, Math.max(0, hrByte));") && StrapVerdict.describe(4, 120, 0).startsWith("Possible AFib, high heart rate (strap code 4")
                && T.text(S + "HealthActivity.java").contains("StrapWords.displayKey(l.strapCat)"));
        // FIX ROUND F2 (SMOKE148, REVIEW148C S3): the history list's red = the strap's possible AFib (code 4 at 51-150) for every key a code can store; old keys too
        boolean red = true; for (int c = 0; c <= 6; c++) for (int h = 0; h <= 230; h++) red &= MainActivity.historyRed148(MainActivity.strapCategory(c, h)) == (c == 4 && h >= 51 && h <= 150);
        T.ok("history list: red only for 'Possible AFib' / 'AFib with high heart rate' keys (codes 0-6 x 0-230 bpm); 'High heart rate (no AFib)', 0.147.0 / 0.146 texts not red",
                red && !MainActivity.historyRed148("High heart rate (no AFib)") && !MainActivity.historyRed148("High heart rate, no AFib detected") && !MainActivity.historyRed148("High heart rate (readable)") && !MainActivity.historyRed148(null)
                && ma.contains("String color = historyRed148(cat) ? \"#FF5555\" :") && !ma.contains("\n            String color = cat.contains(\"AFib\")"));
        String sw = H10FreezeTest.codeOf(T.text(S + "StrapWords.java"));
        T.ok("StrapWords writes nothing (no putString / edit / insert), sends nothing", !sw.contains("putString") && !sw.contains(".edit()") && !sw.contains("insert(") && !sw.contains("send") && !sw.contains("BluetoothGatt"));
        System.exit(T.done());
    }
}
