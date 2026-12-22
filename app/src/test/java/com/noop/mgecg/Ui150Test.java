package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) NEW. The guards of the 0.150.0 text and display items of builder B150UI (U1-U6), on b149 c524abf: (1) un150 unit cases and the strip chain
//   (un149 and so every older chain takes the 0.150.0 edits out first); (2) STRIP-BACK: every file U1-U6 touch, main and test, with its 0.150.0 lines out (UpdateCheckTest.un150) = git c524abf
//   byte for byte (SHA-256); (3) FILE VERSION 0.150.0 headers (a file new in 0.148.0 / 0.149.0 still starts with its own); (4) every U tag lives in these files only; the U lines send nothing to the
//   strap, use no network, write no table, ask no permission; no new main file, the version, the manifest, the night / rest rules and the ECG analysis files untouched by U; (5) the items:
//   U1 neutral statement -> amber tile and card, U2 'Not judged' wording, U3 the hybrid's user texts, U4 REVIEW149 NITs 1 / 2 / 3 / 4 / 9, U5 the Pro PDF's neutral title and research notes page
//   (rendered on a recording pen), U6 the cuff and ECG paired log (pure parts, the file reader on a temporary folder, no fitted line / mmHg axis / estimate). Synthetic data only.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Ui150Test {
    private Ui150Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c524abf (0.149.0)}: with UpdateCheckTest.un150 applied the file must equal it. */
    static final String[][] BASE_149 = {
        // TABLE MAIN
        { "BpTrend.java", "3fe2a82dd6ba1895577360373ceb5c0e0df26badbc1b117c731ccdd418751a20" },
        { "EcgReport.java", "f400033b338551a9e1fa6dee207aa3e1ff1641f3b9c055e6b7af0771220f50a9" },
        { "HealthActivity.java", "e6582094de5fd120d9f1b02929e7501b0df46eeb1b8eb847681a7ae3f6a975fa" },
        { "ProPdf.java", "95041426867f05dbac95a312c2b9c414aab8708facf52557d503106ead83759d" },
        { "RhythmStatement.java", "15c0f9ca903f7f62f1050053b110fd73a4a1e151e8997bb48a4b668fa85f6aae" },
        { "Stager2Night.java", "8086bcab2bc9293b02bafc1c4d1708e2fa96ac6d1bb85dc28cedf06d1596723d" },
        { "StrapWords.java", "1009220018b51b0b7dcfaebc0da2c0712880fcd23850d2f53212a03e348b9fcd" },
    };
    static final String[][] BASE_149_TESTS = {
        // TABLE TESTS
        { "Build149Test.java", "cbd7241fce4c4882010a686091b1a79fc555642ab9ad6190df68743ce0149ede" },
        { "P149Test.java", "0619499a013b70dece77bdfde45665849a6bd9f68f79ec02ab820f805ffaa790" },
        { "Pin166Test.java", "2094d2b3e7ff7256e9f1806f8f554b041b3f999bd5d3361dc8b0956391709c53" },
        { "StrapWordsTest.java", "33bd4fa8f989cd5cc675609d8da06c46e7d7805ab41cb5349ad5f55ca87ac44d" },
        { "UpdateCheckTest.java", "5ca2f536e5a44b94a0316f0ad8a13e53d21bdfa716a87e63b5ade14f669e88c5" },
    };
    /** Files new in 0.148.0 / 0.149.0 that U touches: their own FILE VERSION header stays first. */
    static final String[] KEEP_FIRST = { "StrapWords.java", "Stager2Night.java", "Build149Test.java", "P149Test.java", "Pin166Test.java", "StrapWordsTest.java" };
    static final String ITEMS = "U1 U2 U3 U4 U5 U6 VERSION";
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "send(0x", "execSQL", "insert(", "insertWith", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT",
            "BluetoothGatt", "BluetoothAdapter", "android.permission", "SendGate.", "Protocol.", "putBlob", ".update(", "0x8E", "0x8F", "0x90", "(byte) 0x53", "java.net", "HttpURLConnection", "Socket", "openConnection",
            "SharedPreferences.Editor", ".edit()", "FileOutputStream", "Files.write", "delete(" };
    /** ECG analysis, strap and night-rule files U must not touch. */
    static final String[] NO_U = { "EcgR16Analyzer.java", "EcgOpinion.java", "EcgSegments.java", "W1Port.java", "SixWave.java", "LiveMeasure.java", "Live500.java", "ShapeGate.java", "EarlyType.java", "AfScreen.java",
            "StrapDecode.java", "StrapTrust.java", "StrapVerdict.java", "Protocol.java", "SendGate.java", "SleepStagerV3.java", "Stager2.java", "SleepNight.java", "DayLog.java", "RhythmData.java", "HealthModel.java",
            "ProDetect.java", "ProAnalysis.java", "XrefData.java", "XrefMetrics.java", "BpCapture.java", "BpLog.java", "TrendsScreen.java", "TrendSeries.java" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static String noComments(String t) { return t.replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", ""); }
    /** The code of every 0.150.0 line of a file (tagged lines and block lines; not the was-lines, not the headers), the tag comments and comment lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.150.0")) continue;
            if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.150.0 ")) { String c = l; int k = c.indexOf("      // 0.150.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return noComments(b.toString());
    }
    /** The text of a file outside its was-lines (what it says now). */
    static String now(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (!l.matches(".*      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$")) b.append(l).append('\n'); return b.toString(); }
    static boolean in(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return true; return false; }

    /** A pen that keeps the text it is asked to draw (no Android). */
    static final class TextPen implements ProPdf.Pen {
        final List<String> texts = new ArrayList<>(); int pages;
        @Override public void newPage() { pages++; texts.add("<page>"); }
        @Override public void line(double x1, double y1, double x2, double y2, double w, int rgb) { }
        @Override public void rect(double x, double y, double w, double h, int fill, int stroke, double sw) { }
        @Override public void text(String s, double x, double y, double size, int rgb, boolean bold, int align) { texts.add(s); }
        @Override public void poly(double[] xs, double[] ys, int n, double w, int rgb) { }
        @Override public void fill(double[] xs, double[] ys, int n, int rgb, int alpha) { }
        @Override public void dot(double x, double y, double r, int fill, int stroke) { }
        @Override public double width(String s, double size, boolean bold) { return s == null ? 0 : s.length() * size * 0.5; }
        String all() { return String.join("\n", texts); }
    }

    static RhythmStatement.Input in(int code, int hr, String word, double appHr, int intervals) {
        RhythmStatement.Input i = new RhythmStatement.Input(); i.strapCode = code; i.strapHr = hr; i.appWord = word; i.appHr = appHr; i.intervals = intervals; i.grade = 'A'; i.usableS = 60; i.totalS = 60; return i;
    }

    public static void main(String[] a) throws Exception {
        T.suite("Ui150Test");
        // (1) un150
        T.eq("un150: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un150("a\nb\n"));
        T.eq("un150: drops a tagged line and a FILE VERSION 0.150.0 header", "a\nc\n", UpdateCheckTest.un150("a\nb  // 0.150.0 U1\n// FILE VERSION 0.150.0 (x)\nc\n"));
        String v149 = "// 0.14" + "9.0 ";      // (split so this file holds no 0.149.0 line of its own: Build149Test checks every such test file)
        T.eq("un150: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      " + v149 + "P: note\ny",
            UpdateCheckTest.un150("x\n    // was: orig();      " + v149 + "P: note      // 0.150.0 U2 (was)\n    neu();      // 0.150.0 U2\ny"));
        T.eq("un150: a was-line after its replacement is restored in place", "a\n    orig();\nz", UpdateCheckTest.un150("a\n    neu();      // 0.150.0 U4\n    // was: orig();      // 0.150.0 U4 (was)\nz"));
        T.eq("un150: drops a begin .. end block", "a\nz", UpdateCheckTest.un150("a\n    // 0.150.0 U6 begin\n    int k;\n    // 0.150.0 U6 end\nz"));
        T.eq("un150: an older build's tag is left alone (un149 takes it after)", "a " + v149 + "X", UpdateCheckTest.un150("a " + v149 + "X"));
        T.eq("un149 calls un150 first", "a", UpdateCheckTest.un149("a\nb      // 0.150.0 U1"));
        T.eq("un144 (and so every older chain) takes the 0.150.0 lines out too", "a", UpdateCheckTest.un144("a\nb      // 0.150.0 U1"));
        // (2) strip-back
        T.ok("strip-back tables filled", BASE_149.length >= 7 && BASE_149_TESTS.length >= 5);
        for (String[] f : BASE_149) T.eq(f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(SRC + f[0]))));
        for (String[] f : BASE_149_TESTS) T.eq("test " + f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(TSRC + f[0]))));
        // (3) headers
        for (String[] f : BASE_149) T.ok(f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        for (String[] f : BASE_149_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(TSRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        for (String f : KEEP_FIRST) { String t = T.text((f.endsWith("Test.java") ? TSRC : SRC) + f); T.ok(f + ": still starts with its own (older) header", t.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.14")); }
        T.ok("Ui150Test: new, FILE VERSION 0.150.0 header first", T.text(TSRC + "Ui150Test.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): "));
        // (4) tags, deny-lists, FREEZE
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.150\\.0 ([A-Z0-9]+)"); StringBuilder bad = new StringBuilder();
          // INTEGRATE150: a shared file may also carry the other 0.150.0 items' tags the merge map names (Build150Test.merged; EcgReport R2 / E1 / E2 / V, Stager2Night N)
          for (String[] f : BASE_149) { java.util.regex.Matcher m = p.matcher(T.text(SRC + f[0])); while (m.find()) if (!(" " + ITEMS + " ").contains(" " + m.group(1) + " ") && !Build150Test.merged(f[0], m.group(1))) bad.append(' ').append(f[0]).append(':').append(m.group(1)); }
          T.eq("every 0.150.0 tag in the U files is one of " + ITEMS + " (or another item's, where the 0.150.0 merge map names it)", "", bad.toString()); }
        { java.io.File[] all = T.repo(SRC).listFiles(); StringBuilder w = new StringBuilder(); java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.150\\.0 U[1-6]");
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && !in(BASE_149, nm) && p.matcher(T.text(SRC + nm)).find()) w.append(' ').append(nm); }
          T.eq("the U tags live only in the strip-checked U files", "", w.toString()); }
        for (String[] f : BASE_149) { String code = tagged(T.text(SRC + f[0])); for (String d : DENY) T.ok(f[0] + ": no 0.150.0 U line holds '" + d + "'", !code.contains(d)); }
        for (String f : NO_U) T.ok(f + ": no U line (no ECG analysis, strap, night rule, model or file-format change in U1-U6)", !java.util.regex.Pattern.compile("// 0\\.150\\.0 U[1-6]").matcher(T.text(SRC + f)).find());
        T.ok("night rule 17 / rest rule 7 unchanged by U (B150SLEEP owns the night rule)", DayLog.NIGHT_RULE >= 17 && RhythmData.REST_RULE >= 7);
        T.ok("AndroidManifest: no INTERNET permission, no 0.150.0 U line", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET") && !T.text("app/src/main/AndroidManifest.xml").contains("0.150.0 U"));
        T.ok("build.gradle: no U line (the integrator bumps the version)", !T.text("app/build.gradle").contains("0.150.0 U"));
        // (5) items
        itemU1(); itemU2(); itemU3(); itemU4(); itemU5(); itemU6();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ U1
    static void itemU1() throws Exception {
        String[] red = { "AF-like pattern", "A pattern also seen with atrial fibrillation. This research screen cannot diagnose it: repeat the reading, and speak to a doctor if it keeps happening.", "var(--red)" };
        RhythmStatement.Statement dis = RhythmStatement.of(in(1, 72, "AF-like pattern", 72, 60)), fast = RhythmStatement.of(in(0, -1, "AF-like pattern", 160, 60)), strapAf = RhythmStatement.of(in(4, 88, "AF-like pattern", 86, 60));
        String[] n1 = EcgReport.neutral150(red, dis), n2 = EcgReport.neutral150(red, fast), n3 = EcgReport.neutral150(red, strapAf);
        T.ok("U1: the checks disagree (P4): MG Heart's word kept, amber, the statement's words as the caption (no 'speak to a doctor')", dis.neutral149 && n1[0].equals("AF-like pattern") && n1[2].equals("var(--amber)")
                && n1[1].equals(EcgReport.esc(dis.detail)) && dis.detail.startsWith("MG Heart's research check saw uneven beat gaps") && !n1[1].contains("speak to a doctor"));
        T.ok("U1: AF-like word outside 51-150 bpm (P4): amber, 'AF not judged at this heart rate'", fast.neutral149 && n2[2].equals("var(--amber)") && n2[1].contains("AF not judged at this heart rate"));
        T.ok("U1: the strap's own possible AFib keeps red and the tile's own words (not neutral)", !strapAf.neutral149 && n3 == red && n3[2].equals("var(--red)"));
        T.ok("U1: no statement, or a regular one: the tile as it is", EcgReport.neutral150(red, null) == red && EcgReport.neutral150(red, RhythmStatement.of(in(1, 70, "Regular", 70, 60))) == red && EcgReport.neutral150(null, dis) == null);
        String er = T.text(SRC + "EcgReport.java");
        T.ok("U1: the 'Rhythm timing' tile, the Rhythm card and the compact tile take the report's statement", er.contains("        String[] rt = neutral150(rhythmTile(r), mn.rs);      // 0.150.0 U1")
                && er.contains("        b.append(rhythmCard(r, usableReading, mn.rs));      // 0.150.0 U1") && er.contains("        b.append(summaryTiles(r, usableReading, mn.rs));      // 0.150.0 U1"));
        T.ok("U1: inside the card and the compact tiles the tile words go through neutral150", er.split("String\\[\\] rt = neutral150\\(rhythmTile\\(r\\), rs150\\);", -1).length - 1 == 2);
        T.ok("U1: the two-argument card and tiles are the statement-less versions (no other caller changes)", er.contains("static String rhythmCard(EcgR16Analyzer.Result r, boolean usable) { return rhythmCard(r, usable, null); }")
                && er.contains("static String summaryTiles(EcgR16Analyzer.Result r, boolean usable) { return summaryTiles(r, usable, null); }"));
        T.ok("U1: the summary card's P4 rule unchanged (0.149.0 P line still there)", er.contains("mn.x.rhythm = mn.rs.neutral149 ? ReadingSummary.INCONCLUSIVE : ReadingSummary.AF_LIKE;"));
    }

    // ------------------------------------------------------------------ U2
    static void itemU2() throws Exception {
        String[] nj = RhythmStatement.twoChecks149(RhythmStatement.of(in(1, 70, "Not judged", 70, 664)));
        T.eq("U2: 'Not judged' with 664 gaps: no count (REVIEW149 SHOULD-1)", "MG Heart's own beat-timing check: not judged on this reading.", nj[1]);
        T.eq("U2: lower case too", "MG Heart's own beat-timing check: not judged on this reading.", RhythmStatement.twoChecks149(RhythmStatement.of(in(0, -1, "not judged", Double.NaN, 12)))[1]);
        T.eq("U2: Regular keeps its count of even gaps", "MG Heart's own beat-timing check: Regular (284 even beat gaps).", RhythmStatement.twoChecks149(RhythmStatement.of(in(1, 75, "Regular", 75, 284)))[1]);
        T.eq("U2: Inconclusive keeps its count of gaps judged", "MG Heart's own beat-timing check: Inconclusive (60 beat gaps judged).", RhythmStatement.twoChecks149(RhythmStatement.of(in(1, 75, "Inconclusive", 75, 60)))[1]);
        T.eq("U2: no word: as before", "MG Heart's own beat-timing check: not judged on this reading.", RhythmStatement.twoChecks149(RhythmStatement.of(in(0, -1, null, Double.NaN, -1)))[1]);
    }

    // ------------------------------------------------------------------ U3
    static void itemU3() throws Exception {
        String u = Stager2Night.userLine();
        T.eq("U3: the strap-only line, word for word (integrator: + 'with the strap on the wrist' and M1's light-sleep sentence)", "On nights without the chest strap, with the strap on the wrist, light, deep and REM sleep now come from a newer model trained on public sleep-lab recordings; tested alone on sleep-lab nights it had never seen, it agreed better with lab scoring than the old one. Awake or asleep is still decided as before, by the strap's own sleep state and the old model. The two together have been compared only with a sleep model that reads the chest strap's ECG, on eight nights, not with a sleep lab. Sleep start now counts the quiet minutes before the strap switches to sleep when the newer model says you were asleep. Those quiet minutes are shown as light sleep.", u);
        T.ok("U3: says which part is new (stages inside sleep), which is not (awake / asleep), and what the two together were compared with (REVIEW149 SHOULD-3)", u.contains("light, deep and REM sleep now come from a newer model") && u.contains("Awake or asleep is still decided as before")
                && u.contains("compared only with a sleep model that reads the chest strap's ECG, on eight nights, not with a sleep lab") && u.contains("tested alone on sleep-lab nights it had never seen"));
        T.ok("U3: no number in the user line (no accuracy figure)", !u.matches("(?s).*[0-9].*"));
        T.ok("U3: the stage note no longer says 'no beats' and keeps the credits", !Stager2Night.STAGES_NOTE.contains("no beats") && Stager2Night.STAGES_NOTE.contains("with the strap's beat intervals for time awake") && Stager2Night.STAGES_NOTE.contains("ODC-By 1.0")
                && Stager2Night.STAGES_NOTE.contains("CC BY 4.0") && Stager2Night.STAGES_NOTE.contains("Zenodo 16919071") && Stager2Night.STAGES_NOTE.contains(Stager2Night.USER_STAGES) && Stager2Night.STAGES_NOTE.contains("where the newer model rates its stage"));
        T.ok("U3: ABOUT THE RING: awake / asleep as before, the split inside sleep from STAGER2, the credits (the chest-strap sentence is B150SLEEP's, not pinned here)", Stager2Night.RING_ROW.startsWith("On nights without the chest strap, with the strap on the wrist, awake or asleep is still decided as before (the strap's own sleep state and sleep stager V3), and light, deep and REM come from a newer model (STAGER2)")
                && Stager2Night.RING_ROW.contains("ODC-By 1.0") && Stager2Night.RING_ROW.contains("CC BY 4.0") && java.util.Arrays.deepToString(Explain.sleepRing(8.0)).contains(Stager2Night.RING_ROW));
        T.ok("U3: Trends' trust words for Sleep carry the new line", TrendChange.trust("Sleep")[1].contains(Stager2Night.USER_STAGES));
        T.ok("U3: the source label of a STAGER2 night unchanged (StageRingLayout finds no beat source in it)", Stager2Night.SOURCE.equals("STAGER2"));
    }

    // ------------------------------------------------------------------ U4
    static void itemU4() throws Exception {
        String l = StrapWords.overCountLine(4, 95, 80.0);
        T.ok("U4 NIT-2: the over-count log line says shown=yes (its sentence is shown since FIX ROUND F5), same tokens otherwise", l != null && l.endsWith(" shown=yes") && l.startsWith("ECG_STRAP_OVERCOUNT code=4 hr27=95 ecg_hr=80.0 diff=15.0 research=")
                && StrapWords.overCountSay(4, 95, 80.0, "Regular") != null);
        RhythmStatement.Statement o = RhythmStatement.of(in(0, -1, "AF-like pattern", 160, 60));
        T.ok("U4 NIT-3: '51 to 150 bpm' as the rule (50 is out of band, 51 in)", o.detail.contains("(cleared ECG apps judge AF only at 51 to 150 bpm)") && RhythmStatement.of(in(0, -1, "AF-like pattern", 50, 60)).neutral149 && !RhythmStatement.of(in(0, -1, "AF-like pattern", 51, 60)).neutral149);
        String rs = T.text(SRC + "RhythmStatement.java");
        T.ok("U4 NIT-9: oneLine's javadoc sits right above oneLine again", rs.contains("    /** One line for a list row: \"Regular rhythm. Confidence high (clean signal and both checks agree).\" */      // 0.150.0 U4 (REVIEW149 NIT-9): the javadoc back above its method\n    static String oneLine(Statement s) {"));
        String pp = now(T.text(SRC + "ProPdf.java"));
        T.ok("U4 NIT-4: the motion paragraph names the foot as the pulse arrival and the peak as the peak", pp.contains("Pulse arrival at the LED (foot of the pulse rise): %s ms; optical pulse peak %s ms.") && !pp.contains("Pulse arrival at the LED: %s ms.")
                && pp.contains("r.pat == null || Double.isNaN(r.pat.footMedianMs) ? \"-\" : String.format(Locale.UK, \"%.0f\", r.pat.footMedianMs), r.pat == null || Double.isNaN(r.pat.medianMs) ? \"-\""));
        String ha = now(T.text(SRC + "HealthActivity.java"));
        T.ok("U4 NIT-1: no 'once per process' / 'once in this process' about the opening screen", !ha.contains("launcher cold start only, once per process") && !ha.contains("once in this process, with the switch on"));
        T.ok("U4 NIT-1: the call still follows render() directly (OpeningTest / Build149Test)", ha.contains("        render();\n        openingMaybe149(root, b == null, askRing < 0 && !getIntent().hasExtra(\"tab\"), hs);      // 0.14" + "9.0 W"));
    }

    // ------------------------------------------------------------------ U5
    static ProAnalysis.Result proResult() {
        ProAnalysis.Result r = new ProAnalysis.Result(); r.hrv = new ProAnalysis.Hrv(); r.iv = new ProAnalysis.Iv(); r.seconds = 120; r.cleanSeconds = 100; r.beatsUsed = 90;
        r.splitQrs = 0.95; r.splitCtl = 0.1; r.r17Width = 80; r.widthLp40 = 82; r.r17Height = 500; r.rLp40 = 900; r.hrv.hr = 66; r.hrv.rmssd = 20; r.hrv.sdnnDetr = 30; r.rrMin = 850; r.rrMax = 950; r.nrmssdMedian = 0.03;
        return r;
    }
    static void itemU5() throws Exception {
        ProPdf.Info info = new ProPdf.Info(); info.when = "Tue 22 Dec 2026 04:00 GMT"; info.rhythm = "Regular rhythm. Confidence high."; info.note = "note";
        TextPen p1 = new TextPen(); ProPdf.pageNo = 0; ProPdf.pageAnswers(p1, proResult(), null, info); String a1 = p1.all();
        T.ok("U5: page 1 has the neutral title, the strap line, and the footer's neutral name", a1.contains("MG Heart research ECG report\n") && a1.contains("Recorded with a WHOOP MG strap. MG Heart is an independent research app: not made, endorsed or cleared by WHOOP or by any regulator.")
                && a1.contains("MG Heart research ECG report  |  Tue 22 Dec 2026 04:00 GMT  |  research use only: not a diagnosis and not a medical device"));
        T.ok("U5: page 1 no longer carries the WHOOP-branded title or the research questions", !a1.contains("WHOOP MG 500 Hz ECG") && !a1.contains("Is the signal above 40 Hz useful?") && !a1.contains("Two modes, 256 Hz") && !a1.contains("No strap bandwidth mode exists"));
        T.ok("U5: page 1 keeps the reading's own bullets and the H10 line", a1.contains("Reading by reading: what this report found") && a1.contains("No H10 recording was found for this reading."));
        TextPen p2 = new TextPen(); ProPdf.pageResearch150(p2, proResult(), info); String a2 = p2.all();
        T.ok("U5: the research notes page holds both questions, word for word, with this reading's numbers", p2.pages == 1 && a2.contains("Research notes") && a2.contains("Is the signal above 40 Hz useful? (study of 26 to 28 Oct 2026 on this strap, 9 readings)") && a2.contains("Two modes, 256 Hz for atrial fibrillation?")
                && a2.contains("Real: two independent halves of the beats agree in the 40 to 150 Hz band (this reading 0.95") && a2.contains("No strap bandwidth mode exists in what we found"));
        String pp = now(T.text(SRC + "ProPdf.java"));
        T.ok("U5: the research notes page comes right before the references", pp.contains("pageEval(p, r, info); pageMethods(p, r, info); pageResearch150(p, r, info); pageRefs(p, info);"));
        T.ok("U5: no 'WHOOP MG 500 Hz ECG' title or footer left in the code", !pp.contains("\"WHOOP MG 500 Hz ECG evaluation  |  \"") && !pp.contains("\"WHOOP MG 500 Hz ECG: evaluation report\""));
    }

    // ------------------------------------------------------------------ U6
    static long T0 = 1797800000L - 1797800000L % 86400L + 72000L;      // synthetic evenings 20:00 UTC
    static TrendSeries.EcgPoint pt(long ts, String grade, double hr, double hrv, double qtc, int pos) {
        TrendSeries.EcgPoint p = new TrendSeries.EcgPoint(); p.ts = ts; p.grade = grade; p.hr = hr; p.rmssd = hrv; p.QTcF = qtc; p.pos = pos; return p;
    }
    static BpCapture.Cap cap(long ms, int s, int d) { BpCapture.Cap c = new BpCapture.Cap(); c.ms = ms; c.sys = s; c.dia = d; c.pulse = 70; return c; }
    static void itemU6() throws Exception {
        long t1 = T0, t2 = T0 + 86400L, t3 = T0 + 2 * 86400L;
        List<TrendSeries.EcgPoint> pts = new ArrayList<>();
        pts.add(pt(t1, "A", 66.5, 8.6, 412, 0)); TrendSeries.EcgPoint e2 = pt(t2, "B", 68.4, 7.0, Double.NaN, 1); e2.bpBefore = "135/85/73@" + (t2 - 32); pts.add(e2); pts.add(pt(t3, "D", 64, Double.NaN, Double.NaN, -1));
        List<BpCapture.Cap> caps = new ArrayList<>(); caps.add(cap(t1 * 1000L - 60000L, 129, 80)); caps.add(cap(t1 * 1000L + 240000L, 127, 81)); caps.add(cap((t2 - 32) * 1000L, 135, 85)); caps.add(cap(t3 * 1000L - 20000L, 124, 78));
        BpTrend.Model m = BpTrend.build(caps, pts);
        T.ok("U6: synthetic ECGs are ordinary readings (A / B good, D not)", pts.get(0).good() && pts.get(1).good() && !pts.get(2).good());
        T.eq("U6: three ECGs with a cuff reading", 3, m.pairs.size());
        T.ok("U6: the pair keeps where the strap was worn", m.pairs.get(0).pos150 == 0 && m.pairs.get(1).pos150 == 1 && m.pairs.get(2).pos150 == -1);
        List<Object[]> rows = BpTrend.rows150(m.pairs);
        T.eq("U6: one row per cuff reading (ECG 1 has two)", 4, rows.size());
        boolean order = true; for (int i = 1; i < rows.size(); i++) order &= ((BpTrend.Cuff) rows.get(i - 1)[0]).ms >= ((BpTrend.Cuff) rows.get(i)[0]).ms;
        T.ok("U6: newest cuff first", order && ((BpTrend.Pair) rows.get(0)[1]).ecgTs == t3 && ((BpTrend.Pair) rows.get(3)[1]).ecgTs == t1 && ((BpTrend.Cuff) rows.get(3)[0]).sys == 129);
        T.eq("U6: minutes apart, before", "1 min before the ECG", BpTrend.apart150((BpTrend.Cuff) rows.get(3)[0], t1));
        T.eq("U6: minutes apart, after", "4 min after the ECG started", BpTrend.apart150((BpTrend.Cuff) rows.get(2)[0], t1));
        T.eq("U6: minutes apart, under a minute", "under 1 min before the ECG", BpTrend.apart150((BpTrend.Cuff) rows.get(0)[0], t3));
        T.ok("U6: the row head: when, the cuff values, minutes apart", BpTrend.head150((BpTrend.Cuff) rows.get(3)[0], m.pairs.get(0)).endsWith("  \u00b7  cuff 129/80  \u00b7  1 min before the ECG"));
        BpTrend.Pat150 ok = new BpTrend.Pat150(); ok.ms = 228.4; ok.sd = 16.7; ok.beats = 112;
        BpTrend.Pat150 few = new BpTrend.Pat150(); few.why = BpTrend.FEW150; BpTrend.Pat150 nr = new BpTrend.Pat150(); nr.why = BpTrend.NO_R20_150; nr.needHist = true;
        T.eq("U6: the ECG's numbers, the pulse arrival foot +- spread, grade and site", "heart rate 67 bpm  \u00b7  HRV 9 ms  \u00b7  QTc 412 ms  \u00b7  pulse arrival 228 \u00b1 17 ms  \u00b7  grade A  \u00b7  wrist", BpTrend.vals150(m.pairs.get(0), ok, false));
        T.eq("U6: missing numbers show a dash; a grade-D ECG is listed but not counted", "heart rate 64 bpm  \u00b7  HRV \u2014  \u00b7  QTc \u2014  \u00b7  pulse arrival: working it out\u2026  \u00b7  grade D  \u00b7  strap elsewhere or not noted  \u00b7  not counted", BpTrend.vals150(m.pairs.get(2), null, true));
        T.ok("U6: the pulse arrival words: none yet / no record yet / too few beats / not worked out", BpTrend.patWord150(nr, false).equals("pulse arrival: " + BpTrend.NO_R20_150) && BpTrend.patWord150(few, false).equals("pulse arrival: not enough still beats")
                && BpTrend.patWord150(null, false).equals("pulse arrival \u2014"));
        java.util.Map<Long, BpTrend.Pat150> pats = new java.util.HashMap<>(); pats.put(t1, ok); pats.put(t2, few); BpTrend.Pat150 ok3 = new BpTrend.Pat150(); ok3.ms = 210; ok3.sd = 9; pats.put(t3, ok3);
        T.eq("U6: counted = grade A / B with a cuff reading and a pulse arrival value (ECG 2: no value; ECG 3: grade D)", 1, BpTrend.counted150(m.pairs, pats));
        T.eq("U6: no results yet: none counted", 0, BpTrend.counted150(m.pairs, null));
        T.eq("U6: progress toward 30", "1 of 30 pairs with a pulse arrival", BpTrend.progress150(1));
        T.eq("U6: progress past 30", "30 of 30 pairs with a pulse arrival (34 in all)", BpTrend.progress150(34));
        T.ok("U6: the caption: side by side, not an estimate, not blood pressure, no line fitted, why 30", BpTrend.PAIRS_HOW150.startsWith("Side by side, not a blood-pressure estimate.") && BpTrend.PAIRS_HOW150.contains("not a blood-pressure measurement and no line is fitted to it here")
                && BpTrend.PAIRS_HOW150.contains("about 30 pairs are needed") && BpTrend.PAIRS_TARGET150 == 30);
        String code = tagged(T.text(SRC + "BpTrend.java"));
        T.ok("U6: no mmHg value, axis, fit or estimate in the U6 code", !code.contains("mmHg") && !code.toLowerCase(java.util.Locale.UK).contains("slope") && !code.contains("fit(") && !code.toLowerCase(java.util.Locale.UK).contains("estimated") && !code.contains("Canvas"));
        T.ok("U6: the card is added after BEFORE TO AFTER, in its own try / catch", T.text(SRC + "BpTrend.java").contains("try { box.addView(pairLogCard150(a, box, m, winDays), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable e) { box.addView(failed(a, PAIRS_TITLE150), HeartGraph.lp(a, -1, -2, 10)); }      // 0.150.0 U6"));
        T.ok("U6: the pulse arrival is worked out on its own low-priority daemon thread, then drawn on the main thread", code.contains("\"bp-pat150\"") && code.contains("t.setPriority(Thread.MIN_PRIORITY); t.setDaemon(true); t.start();") && code.contains("a.runOnUiThread("));
        // the file reader on a temporary folder
        java.io.File dir = java.nio.file.Files.createTempDirectory("ui150").toFile();
        try {
            java.util.Map<Long, BpTrend.Pat150> out = new java.util.HashMap<>(); BpTrend.patAll150(dir, m.pairs, out);
            T.ok("U6 reader: no live ECG file -> 'no ECG file on this phone' for every pair", out.size() == 3 && BpTrend.NO_FILE150.equals(out.get(t1).why) && Double.isNaN(out.get(t1).ms));
            java.nio.file.Files.write(new java.io.File(dir, "realtime_ecg_bin_" + (t1 + 2) + ".bin").toPath(), new byte[70000]);
            java.nio.file.Files.write(new java.io.File(dir, "realtime_ecg_bin_" + (t2 + 5) + ".bin").toPath(), new byte[1000]);
            java.util.Map<Long, BpTrend.Pat150> o2 = new java.util.HashMap<>(); BpTrend.patAll150(dir, m.pairs, o2);
            T.ok("U6 reader: a file without ECG frames is read (within 30 s of the start) and gives no value; a file under 60 kB is not taken", BpTrend.NOT_READ150.equals(o2.get(t1).why) && Double.isNaN(o2.get(t1).ms) && BpTrend.NO_FILE150.equals(o2.get(t2).why));
            java.util.Map<Long, BpTrend.Pat150> o3 = new java.util.HashMap<>(); BpTrend.patAll150(dir, m.pairs, o3);
            T.ok("U6 reader: the result is kept for the process (same file, same length: not read again)", o3.get(t1) == o2.get(t1));
            T.ok("U6 reader: nothing written into the folder", dir.list() != null && dir.list().length == 2);
        } finally { java.io.File[] fs = dir.listFiles(); if (fs != null) for (java.io.File f : fs) f.delete(); dir.delete(); }
        { java.util.Map<Long, BpTrend.Pat150> e1 = new java.util.HashMap<>(), e2b = new java.util.HashMap<>(); BpTrend.patAll150(null, m.pairs, e1); BpTrend.patAll150(dir, null, e2b);
          T.ok("U6 reader: a null folder or null pairs: nothing, no exception", e1.isEmpty() && e2b.isEmpty()); }
    }
}
