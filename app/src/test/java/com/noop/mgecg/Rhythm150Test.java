package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (R1, R2, E1, E2) NEW. The guards of the rhythm and early-beat items of build 0.150.0 (agent B150RHYTHM, branch b150r over b149 c524abf):
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the early-beat tile and tag are a dash on a guarded reading too, renewed on purpose.
//   (1) un150 unit cases; (2) STRIP-BACK: every file these items touch, main and test, with its 0.150.0 lines out (UpdateCheckTest.un150) = git c524abf byte for byte (SHA-256); (3) FILE VERSION
//   0.150.0 headers; (4) the tags R1 / R2 / E1 / E2 sit only in the files named here, their lines send nothing to the strap, use no network, write no table, ask no permission, and the ECG analysis
//   (EcgR16Analyzer: beats, heart rate, HRV, grade inputs) carries none of them; (5) R1: ShapeGate's scaled share rule on synthetic correlations (every length 20-129, every odd count), the live
//   breathing guard unscaled; (6) R2: the keep-holding prompt only under an unclassified word, its two texts by length, never on a not-heart reading; (7) E1: poorFromShapes150 (grade D only from
//   the odd-shape rule), checkEarly148 on such a reading, its rhythm word unchanged, the section text; (8) E2: 'upper' only with C < 0.97, 'type unclear' otherwise, counted as checked, in the
//   caption, the line and 'seen on 2 leads'. Synthetic data only.

import java.nio.charset.StandardCharsets;

public final class Rhythm150Test {
    private Rhythm150Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c524abf (0.149.0)}: with UpdateCheckTest.un150 applied the file must equal it. */
    static final String[][] BASE_149 = {
        { SRC + "EarlyType.java", "84bac6cbcc2407708553c3d17565f162dca29c6d4c95d863f5ded907ab16a3a4" },
        { SRC + "EcgReport.java", "f400033b338551a9e1fa6dee207aa3e1ff1641f3b9c055e6b7af0771220f50a9" },
        { SRC + "ShapeGate.java", "b57ee2dbb438aba526a764598f18e01d2ed84d809a02a6da817735a429b53246" },
        { TSRC + "EarlyTypeTest.java", "eb46f4658938451129cc0a03a492699d677a9846a1806e1af2b0d6c43eb11e68" },
        { TSRC + "Pin166Test.java", "2094d2b3e7ff7256e9f1806f8f554b041b3f999bd5d3361dc8b0956391709c53" },
        { TSRC + "UpdateCheckTest.java", "5ca2f536e5a44b94a0316f0ad8a13e53d21bdfa716a87e63b5ade14f669e88c5" },
    };
    /** The item tags of this set (VERSION: the strip helper un150 and the Pin166Test chain). */
    static final String[] TAGS = { "R1", "R2", "E1", "E2" };
    /** The only main files that may carry an R1 / R2 / E1 / E2 tag. */
    static final String[] MAIN_FILES = { "EarlyType.java", "EcgReport.java", "ShapeGate.java" };
    /** No R1 / R2 / E1 / E2 line may hold these: a strap write, a BLE call, a destructive opcode, a table write, a permission, the network. */
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "send(0x", "execSQL", "insert(", "insertWith", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT",
            "BluetoothGatt", "BluetoothAdapter", "android.permission", "SendGate.", "Protocol.", "putBlob", ".update(", "0x8E", "0x8F", "0x90", "(byte) 0x53", "java.net", "HttpURLConnection", "Socket", "openConnection",
            "SharedPreferences", "putString(", "putInt(", "putBoolean(" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static boolean ourTag(String l) { for (String t : TAGS) if (l.contains("// 0.150.0 " + t + " ") || l.endsWith("// 0.150.0 " + t) || l.matches("\\s*// 0\\.150\\.0 " + t + " (begin|end)\\s*")) return true; return false; }
    /** The code of this set's 0.150.0 lines (tagged lines and begin .. end blocks of R1 / R2 / E1 / E2; not the was-lines, not the headers), comments dropped. */
    static String code150(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.150.0")) continue;
            boolean begin = false, end = false; for (String g : TAGS) { begin |= l.matches("\\s*// 0\\.150\\.0 " + g + " begin\\s*"); end |= l.matches("\\s*// 0\\.150\\.0 " + g + " end\\s*"); }
            if (begin) { in = true; continue; }
            if (end) { in = false; continue; }
            if (l.matches(".*      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || ourTag(l)) { String c = l; int k = c.indexOf("      // 0.150.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return Build149Test.noComments(b.toString());
    }
    static double[] corr(int n, int... odd) { double[] c = new double[n]; java.util.Arrays.fill(c, 0.97); for (int i : odd) c[i] = 0.5; return c; }
    static int[] spread(int n, int k) { int[] o = new int[k]; for (int j = 0; j < k; j++) o[j] = (int) ((j + 0.5) * n / k); return o; }      // k odd beats, never two side by side when k <= n / 2
    static EcgR16Analyzer.Result word(String w, int recorded) {
        EcgR16Analyzer.Result r = new EcgR16Analyzer.Result(); r.shapeBlocked = true; r.word0108 = new String[] { w, "caption", null }; r.recordsIn = recorded; r.usableSeconds = Math.min(recorded, 30);
        return r;
    }

    public static void main(String[] a) throws Exception {
        T.suite("Rhythm150Test");
        // (1) un150
        T.eq("un150: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un150("a\nb\n"));
        T.eq("un150: drops a tagged line and a FILE VERSION 0.150.0 header", "a\nc\n", UpdateCheckTest.un150("a\nb      // 0.150.0 R1\n// FILE VERSION 0.150.0 (x)\nc\n"));
        String t149 = "// 0.14" + "9.0 ";      // (spelt in two parts: Build149Test checks that every test file holding that tag text is in its tables)
        T.eq("un150: restores a was-line with its indent (and its older tag), drops its tagged replacement", "x\n    orig();      " + t149 + "Q: note\ny",
            UpdateCheckTest.un150("x\n    // was: orig();      " + t149 + "Q: note      // 0.150.0 E2 (was)\n    neu();      // 0.150.0 E2\ny"));
        T.eq("un150: drops a begin .. end block", "a\nz", UpdateCheckTest.un150("a\n    // 0.150.0 E1 begin\n    int k;\n    // 0.150.0 E1 end\nz"));
        T.eq("un150: an older tag is left alone (un149 takes it after)", "a " + t149 + "X", UpdateCheckTest.un150("a " + t149 + "X"));
        T.eq("un149 calls un150 first", "a", UpdateCheckTest.un149("a\nb      // 0.150.0 R2"));
        T.eq("un144 (and so every older chain) takes the 0.150.0 lines out too", "a", UpdateCheckTest.un144("a\nb      // 0.150.0 R2"));
        // (2) strip-back, (3) headers
        for (String[] f : BASE_149) T.eq(f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(f[0]))));
        for (String[] f : BASE_149) T.ok(f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        T.ok("this suite: new, FILE VERSION 0.150.0 header first", T.text(TSRC + "Rhythm150Test.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): "));
        T.ok("EarlyType / EarlyTypeTest keep their 0.148.0 header first (Build148Test)", T.text(SRC + "EarlyType.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.148.0 (21 Dec 2026): ") && T.text(TSRC + "EarlyTypeTest.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.148.0 (21 Dec 2026): "));
        // (4) where the tags sit, deny-list, analysis untouched
        { java.io.File[] all = T.repo(SRC).listFiles(); StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (!nm.endsWith(".java") || java.util.Arrays.asList(MAIN_FILES).contains(nm)) continue; for (String l : T.text(SRC + nm).split("\n", -1)) if (ourTag(l)) { w.append(' ').append(nm); break; } }
          T.eq("R1 / R2 / E1 / E2 lines only in " + String.join(", ", MAIN_FILES), "", w.toString()); }
        for (String f : MAIN_FILES) { String code = code150(T.text(SRC + f)); T.ok(f + ": carries R1 / R2 / E1 / E2 code", !code.trim().isEmpty()); for (String d : DENY) T.ok(f + ": no R1 / R2 / E1 / E2 line holds '" + d + "'", !code.contains(d)); }
        T.ok("ShapeGate carries only R1, EarlyType only E2 (item tags)", !T.text(SRC + "ShapeGate.java").matches("(?s).*// 0\\.150\\.0 (R2|E1|E2).*") && !T.text(SRC + "EarlyType.java").matches("(?s).*// 0\\.150\\.0 (R1|R2|E1).*"));
        T.ok("the ECG analysis (EcgR16Analyzer: beats, heart rate, HRV, the grade's inputs) and the strap / page files carry no 0.150.0 line of this set",
                !T.text(SRC + "EcgR16Analyzer.java").matches("(?s).*// 0\\.150\\.0 (R1|R2|E1|E2).*") && !T.text(SRC + "EcgPage.java").matches("(?s).*// 0\\.150\\.0 (R1|R2|E1|E2).*") && !T.text(SRC + "Live500View.java").matches("(?s).*// 0\\.150\\.0 (R1|R2|E1|E2).*")
                && !T.text(SRC + "RhythmRule.java").matches("(?s).*// 0\\.150\\.0 (R1|R2|E1|E2).*") && !T.text(SRC + "AfScreen.java").matches("(?s).*// 0\\.150\\.0 (R1|R2|E1|E2).*"));
        // was: T.ok("the grade rule is unchanged (EcgReport.grade has no 0.150.0 line)", T.text(SRC + "EcgReport.java").contains("        if (r.usableSeconds == 0 || r.intervals < 10 || r.noiseFraction > 0.10) return new Grade('D', \"Poor\", frac);\n        if (frac >= 0.80 && bad <= 0.03) return new Grade('A', \"Excellent\", frac);"));      // 0.151.1 READFIX (was)
        T.ok("the grade rule is unchanged (EcgReport.grade has no 0.150.0 line)", UpdateCheckTest.un1511(T.text(SRC + "EcgReport.java")).contains("        if (r.usableSeconds == 0 || r.intervals < 10 || r.noiseFraction > 0.10) return new Grade('D', \"Poor\", frac);\n        if (frac >= 0.80 && bad <= 0.03) return new Grade('A', \"Excellent\", frac);"));      // 0.151.1 READFIX: only the word beside the letter changed (no 'Excellent' beside 'Signal not clean enough'); limits and letters are checked without that edit
        itemR1(); itemR2(); itemE1(); itemE2();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ R1
    static void itemR1() throws Exception {
        T.ok("R1: constants (window 129, run 3, min 20, odd corr 0.85; share rule needs 3 odd beats; scaled on)", ShapeGate.WINDOW == 129 && ShapeGate.RUN == 3 && ShapeGate.MIN_EVAL == 20 && ShapeGate.ODD_CORR == 0.85 && ShapeGate.SHARE_MIN_ODD == 3 && ShapeGate.SCALED_150);
        T.ok("R1: 30 beats, 2 isolated odd: blocked before, not now", ShapeGate.checkCorr(corr(30, 5, 20), 30, false).blocked && !ShapeGate.checkCorr(corr(30, 5, 20), 30, true).blocked);
        T.ok("R1: 30 beats, 3 isolated odd: blocked both ways", ShapeGate.checkCorr(corr(30, 3, 13, 23), 30, false).blocked && ShapeGate.checkCorr(corr(30, 3, 13, 23), 30, true).blocked);
        T.ok("R1: 30 beats, 2 odd in a row: not blocked now; 3 in a row: blocked (the run rule stays)", !ShapeGate.checkCorr(corr(30, 10, 11), 30, true).blocked && ShapeGate.checkCorr(corr(30, 10, 11, 12), 30, true).blocked && ShapeGate.checkCorr(corr(30, 10, 11, 12), 30, true).longestRun == 3);
        T.ok("R1: 20 beats, 1 odd: blocked before (20 x 1 >= 20), not now; 19 beats: never judged", ShapeGate.checkCorr(corr(20, 9), 20, false).blocked && !ShapeGate.checkCorr(corr(20, 9), 20, true).blocked && !ShapeGate.checkCorr(corr(19, 9, 2, 15), 19, true).evaluable);
        T.ok("R1: 40 beats, 2 odd: blocked before, not now; 41 beats, 2 odd: never blocked", ShapeGate.checkCorr(corr(40, 5, 25), 40, false).blocked && !ShapeGate.checkCorr(corr(40, 5, 25), 40, true).blocked && !ShapeGate.checkCorr(corr(41, 5, 25), 41, false).blocked);
        T.ok("R1: 129 beats: 7 isolated odd block both ways, 6 neither", ShapeGate.checkCorr(corr(129, spread(129, 7)), 129, true).blocked && ShapeGate.checkCorr(corr(129, spread(129, 7)), 129, false).blocked && !ShapeGate.checkCorr(corr(129, spread(129, 6)), 129, false).blocked && !ShapeGate.checkCorr(corr(129, spread(129, 6)), 129, true).blocked);
        { int diff = 0, wrong = 0;
          for (int n = 20; n <= 129; n++) for (int k = 0; k <= n / 2; k++) {
              double[] c = corr(n, spread(n, k)); boolean u = ShapeGate.checkCorr(c, n, false).blocked, s = ShapeGate.checkCorr(c, n, true).blocked;
              if (u != s) { diff++; if (!(u && !s && k < 3 && n <= 40)) wrong++; }
              if (s && !u) wrong++; }
          T.ok("R1: every length 20-129 x every isolated odd count: the scaled rule only ever unblocks, and only readings of 20-40 beats with 1-2 odd beats (" + diff + " cases)", wrong == 0 && diff > 0); }
        T.ok("R1: the plain checkCorr(corr, n) is the rule as before (the live breathing guard's)", ShapeGate.checkCorr(corr(30, 5, 20), 30).blocked);
        double[] bs = new double[30]; for (int i = 0; i < 30; i++) bs[i] = i;
        T.ok("R1: the live breathing guard (checkLast) keeps the old rule: 30 beats with 2 odd still block it", ShapeGate.checkLast(bs, corr(30, 5, 20), 30, 60).blocked);
        // checkBeats (the stored-reading gate): synthetic beat windows
        java.util.List<double[]> ok = new java.util.ArrayList<>(), w2 = new java.util.ArrayList<>(), w3 = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) { double[] w = new double[100]; for (int j = 0; j < 100; j++) w[j] = Math.exp(-0.5 * Math.pow((j - 50) / 5.0, 2)) + 0.001 * Math.sin(i + j); ok.add(w); }
        for (int i = 0; i < 30; i++) { double[] w = ok.get(i).clone(); if (i == 7 || i == 21) for (int j = 0; j < 100; j++) w[j] = Math.sin(j / 4.0); w2.add(w); }
        for (int i = 0; i < 30; i++) { double[] w = ok.get(i).clone(); if (i == 7 || i == 14 || i == 21) for (int j = 0; j < 100; j++) w[j] = Math.sin(j / 4.0); w3.add(w); }
        ShapeGate.Result g2 = ShapeGate.checkBeats(w2), g3 = ShapeGate.checkBeats(w3);
        T.ok("R1: checkBeats (stored readings, both detector passes) scales: 30 beats with 2 odd shapes pass, with 3 they block", g2.evaluated == 30 && g2.odd == 2 && !g2.blocked && g3.odd == 3 && g3.blocked && g3.why.startsWith("3 of the last 30 beats had an odd shape"));
        String sg = T.text(SRC + "ShapeGate.java");
        T.ok("R1: wired: checkBeats calls the scaled rule, checkLast the plain one; EcgR16Analyzer still calls checkBeats for the stored gate", sg.contains("        return checkCorr(c, m, SCALED_150);      // 0.150.0 R1") && sg.contains("        return checkCorr(java.util.Arrays.copyOfRange(corr, i0, n), n - i0);")
                && T.text(SRC + "EcgR16Analyzer.java").contains("ShapeGate.Result sg = ShapeGate.checkBeats(gateWins);") && T.text(SRC + "Live500View.java").contains("ShapeGate.checkLast("));
    }

    // ------------------------------------------------------------------ R2
    static void itemR2() throws Exception {
        T.ok("R2: hold boundary 120 s", EcgReport.HOLD_S150 == 120);
        T.eq("R2: Not judged on a 60 s reading -> keep holding for 2 minutes", EcgReport.KEEP_HOLDING150, EcgReport.keepHolding150(word("Not judged", 60)));
        T.eq("R2: Inconclusive on a 60 s reading -> keep holding for 2 minutes", EcgReport.KEEP_HOLDING150, EcgReport.keepHolding150(word("Inconclusive", 60)));
        T.eq("R2: Inconclusive on a 150 s reading -> rest and take another reading", EcgReport.TAKE_ANOTHER150, EcgReport.keepHolding150(word("Inconclusive", 150)));
        T.eq("R2: 119 s -> keep holding; 120 s -> take another", EcgReport.KEEP_HOLDING150 + "|" + EcgReport.TAKE_ANOTHER150, EcgReport.keepHolding150(word("Not judged", 119)) + "|" + EcgReport.keepHolding150(word("Not judged", 120)));
        EcgR16Analyzer.Result ss = word("Not judged", 30); ss.secondStates = new byte[200];
        T.eq("R2: the recorded length is the second-state count when there is one (as grade())", EcgReport.TAKE_ANOTHER150, EcgReport.keepHolding150(ss));
        T.ok("R2: a classified word gets no prompt (Regular, AF-like pattern, Early beats)", EcgReport.keepHolding150(word("Regular", 60)).isEmpty() && EcgReport.keepHolding150(word("AF-like pattern", 60)).isEmpty() && EcgReport.keepHolding150(word("Early beats", 60)).isEmpty());
        EcgR16Analyzer.Result nh = word("Not judged", 60); nh.notHeart = "a test tone";
        T.ok("R2: a not-heart reading gets no prompt (its caption says why); null gets none; never throws", EcgReport.keepHolding150(nh).isEmpty() && EcgReport.keepHolding150(null).isEmpty() && EcgReport.keepHolding150(new EcgR16Analyzer.Result()) != null);
        String all = (EcgReport.KEEP_HOLDING150 + " " + EcgReport.TAKE_ANOTHER150).toLowerCase(java.util.Locale.UK);
        T.ok("R2: plain words: 'take another reading', '2 minutes', still with the forearm on a table; no diagnosis, no AF claim, no numbers from the research", all.contains("take another reading") && EcgReport.KEEP_HOLDING150.contains("2 minutes") && all.contains("forearm on a table")
                && !all.contains("af") && !all.contains("diagnos") && !all.contains("%") && !all.contains("doctor"));
        String er = T.text(SRC + "EcgReport.java");
        int cap = er.indexOf("+ \">\" + rt[0] + \"</div><p class=\\\"cap\\\">\" + rt[1] + \"</p>\");"), kh = er.indexOf("        { String kh = keepHolding150(r); if (!kh.isEmpty()) b.append(\"<p class=\\\"hint\\\">\").append(esc(kh)).append(\"</p>\"); }      // 0.150.0 R2");
        T.ok("R2: the Rhythm card shows the line right under the word and its caption (escaped), and nowhere else", cap > 0 && kh > cap && er.substring(cap, kh).split("\n", -1).length == 2 && er.split("keepHolding150\\(r\\)", -1).length - 1 == 1);
    }

    // ------------------------------------------------------------------ E1
    static EcgR16Analyzer.Result res(int usable, int recorded, int intervals, double noise) {
        EcgR16Analyzer.Result r = new EcgR16Analyzer.Result(); r.usableSeconds = usable; r.recordsIn = recorded; r.intervals = intervals; r.noiseFraction = noise;
        r.beatsChecked = 100; r.beatsBadShape = (int) Math.round(noise * 100); return r;
    }
    static void itemE1() throws Exception {
        T.ok("E1: grade D from the odd-shape rule alone (60 of 60 s clean, 50 gaps, 20 % odd shapes) -> checked", EcgReport.grade(res(60, 60, 50, 0.2)).letter == 'D' && EcgReport.poorFromShapes150(res(60, 60, 50, 0.2)));
        T.ok("E1: 26 clean of 100 s (>= 25 s) with 20 % odd shapes -> checked; 24 of 100 s -> not (too few clean seconds too)", EcgReport.poorFromShapes150(res(26, 100, 30, 0.2)) && !EcgReport.poorFromShapes150(res(24, 100, 30, 0.2)));
        T.ok("E1: 30 clean of 100 s (share 0.30) -> checked", EcgReport.poorFromShapes150(res(30, 100, 30, 0.12)));
        T.ok("E1: not for a reading under 10 gaps, without clean seconds, or not over the 10 % rule (it is not D for shapes)", !EcgReport.poorFromShapes150(res(60, 60, 9, 0.2)) && !EcgReport.poorFromShapes150(res(0, 60, 50, 0.2))
                && !EcgReport.poorFromShapes150(res(60, 60, 50, 0.10)) && !EcgReport.poorFromShapes150(res(60, 60, 50, Double.NaN)) && !EcgReport.poorFromShapes150(null));
        { boolean same = true; for (int u = 1; u <= 120; u += 7) for (int rec = u; rec <= 240; rec += 13) for (int iv : new int[] { 9, 10, 40 }) {
              EcgR16Analyzer.Result x = res(u, rec, iv, 0.05), y = res(u, rec, iv, 0.2);
              same &= EcgReport.poorFromShapes150(y) == (EcgReport.grade(y).letter == 'D' && EcgReport.grade(x).letter != 'D'); }
          T.ok("E1: poorFromShapes150 = 'grade D now, and not D with the odd shapes under 10 %' on a grid of lengths", same); }
        // checkEarly148 on such a reading: the EarlyTypeTest strip (40 s, upper / lower / artefact events)
        Object[] s = strip(false); double[] y = (double[]) s[0], rr = (double[]) s[1], ts = (double[]) s[2];
        EcgR16Analyzer.Strip st = new EcgR16Analyzer.Strip(); st.mv = y;
        EcgR16Analyzer.Result d = res(40, 40, rr.length, 0.2); d.rrMs = rr; d.rrTimeS = ts; d.timing = RhythmRule.timing(rr, new boolean[rr.length], null);
        EcgReport.checkEarly148(d, st);
        T.ok("E1: a grade-D reading made D only by odd shapes gets its beats checked and typed", EcgReport.grade(d).letter == 'D' && d.early148 != null && d.early148.flagged == 3 && d.early148.upper == 1 && d.early148.lower == 1 && d.early148.notEarly == 1);
        EcgR16Analyzer.Result d2 = res(40, 40, 5, 0.2); d2.rrMs = rr; d2.rrTimeS = ts; d2.timing = d.timing; EcgReport.checkEarly148(d2, st);
        EcgR16Analyzer.Result d3 = res(40, 40, rr.length, 0.2); d3.rrMs = rr; d3.rrTimeS = ts; d3.timing = d.timing; d3.notHeart = "a test tone"; EcgReport.checkEarly148(d3, st);
        EcgR16Analyzer.Result d4 = res(10, 100, rr.length, 0.2); d4.rrMs = rr; d4.rrTimeS = ts; d4.timing = d.timing; EcgReport.checkEarly148(d4, st);
        T.ok("E1: grade D from too few gaps or too few clean seconds, or a not-heart reading: still not checked", d2.early148 == null && d3.early148 == null && d4.early148 == null && EcgReport.grade(d4).letter == 'D');
        // the word: unchanged on such a reading (the J gate is not applied there), unchanged rule on A-C
        RhythmRule.Decision d5 = new RhythmRule.Decision(); d5.word = RhythmRule.EARLY_BEATS; d5.step = 5;
        EarlyType.Result one = new EarlyType.Result(); one.flagged = 3; one.upper = 1; one.notEarly = 2;
        d.early148 = one;
        T.ok("E1: on such a grade-D reading an 'Early beats' decision stands as before E1 (1 checked beat does not re-decide it)", EcgReport.earlyGate148(d, d5) == d5);
        EcgR16Analyzer.Result c = res(40, 40, rr.length, 0.0); c.rrMs = rr; c.rrTimeS = ts; c.timing = d.timing; c.early148 = one;
        T.ok("E1: on a grade A-C reading the J gate is unchanged (1 checked beat -> decided again)", EcgReport.grade(c).letter != 'D' && EcgReport.earlyGate148(c, d5).word != RhythmRule.EARLY_BEATS);
        T.ok("E1: the section's extra sentence on a Poor reading: plain, says why the beats were still checked and that the count stays blank", EcgReport.EARLY_ON_D150.startsWith(" This reading was graded Poor because many beats had an odd shape") && EcgReport.EARLY_ON_D150.contains("movement and poor contact") && EcgReport.EARLY_ON_D150.contains("count tile stays blank"));
        String erc = Build149Test.noComments(T.text(SRC + "EcgReport.java"));
        // was: T.ok("E1: wired: checkEarly148, the section gate (+ the sentence on D), the word guard; the tile count stays a dash on D (usableReading) and ecg-early stays '-'", erc.contains("r.notHeart == null && (grade(r).letter != 'D' || poorFromShapes150(r))) r.early148 = EarlyType.check(strip.mv, r.rrMs, r.rrTimeS, r.timing.early, r.usableSeconds);")      // 0.155.0 PINS (was)
        T.ok("E1: wired: checkEarly148, the section gate (+ the sentence on D), the word guard; the tile count stays a dash on D (usableReading) and ecg-early stays '-'", erc.contains("r.notHeart == null && (grade(r).letter != 'D' || poorFromShapes150(r))) { r.early148 = early155(r, strip); HrGuards.again155(r, strip.startUnix); }")      // 0.155.0 PINS
                && erc.contains("(g.letter != 'D' || poorFromShapes150(r))) b.append(why(\"Early beats on this reading\", EarlyType.line(r.early148) + (g.letter == 'D' ? EARLY_ON_D150 : \"\")));")
                // was: && erc.contains("        if (grade(r).letter == 'D' && poorFromShapes150(r)) return d;") && erc.contains("b.append(tile(\"Early beats\", usableReading ? String.valueOf(r.early148 == null ? r.early : r.early - r.early148.notEarly) : \"&ndash;\"")      // 0.151.0 HRFIX (was)
                && erc.contains("        if (grade(r).letter == 'D' && poorFromShapes150(r)) return d;") && erc.contains("b.append(tile(\"Early beats\", usableReading && r.hrGuard == null ? String.valueOf(r.early148 == null ? r.early : r.early - r.early148.notEarly) : \"&ndash;\"")      // 0.151.0 HRFIX
                // was: && erc.contains(".append(usableReading ? String.valueOf(r.early) : \"-\").append(\"\\\">\")"));      // 0.151.0 HRFIX (was)
                && erc.contains(".append(usableReading && r.hrGuard == null ? String.valueOf(r.early) : \"-\").append(\"\\\">\")"));      // 0.151.0 HRFIX
    }

    // ------------------------------------------------------------------ E2
    /** The EarlyTypeTest strip (40 s, 1000 ms beats): an early normal QRS with an incomplete pause (C 0.92), a wide early beat with a full pause, a spike timed early (artefact); full = the
     *  first event gets a full pause instead (C 1.0: 'type unclear'). {y, rr, ts, flags}. */
    static Object[] strip(boolean full) {
        int fs = 500, n = 42 * fs; double[] y = EarlyTypeTest.noise(n, 1, 0.005);
        java.util.List<Integer> det = new java.util.ArrayList<>(); int t = 250, prev = -1;
        for (int k = 0; k < 40; k++) {
            if (k == 10) { int e = prev + 335; EarlyTypeTest.beat(y, e, false, 1.0); det.add(e); t = full ? prev + 1000 : e + 585; prev = e; continue; }
            if (k == 20) { int e = prev + 300; EarlyTypeTest.beat(y, e, true, 1.0); det.add(e); t = prev + 1000; prev = e; continue; }
            if (k == 30) { int e = prev + 300; EarlyTypeTest.spike(y, e); det.add(e); EarlyTypeTest.beat(y, prev + 500, false, 1.0); t = prev + 1000; prev = e; continue; }
            EarlyTypeTest.beat(y, t, false, 1.0); det.add(t); prev = t; t += 500;
        }
        int[] pos = new int[det.size()]; for (int i = 0; i < pos.length; i++) pos[i] = det.get(i);
        Object[] o = EarlyTypeTest.rrOf(pos);
        return new Object[] { y, o[0], o[1], o[2] };
    }
    static void itemE2() throws Exception {
        double NaN = Double.NaN; String[] wy = new String[1];
        T.ok("E2: constants (UNCLEAR 5, C_UPPER_MAX 0.97; the other types and cuts as 0.148.0)", EarlyType.UNCLEAR == 5 && EarlyType.C_UPPER_MAX == 0.97 && EarlyType.UPPER == 1 && EarlyType.LOWER == 2 && EarlyType.NOT_EARLY == 3 && EarlyType.CANNOT_TELL == 4 && EarlyType.CQ_LOWER == 0.6 && EarlyType.RS_LOWER == 0.5 && EarlyType.C_NOT_EARLY == 0.6);
        T.ok("E2: a usual QRS with C 0.96 -> upper; C 0.97, 1.02 or no pause measured (NaN) -> type unclear", EarlyType.decide(0.95, 0.95, 0.95, false, NaN, NaN, 0.96, 0.1, null) == EarlyType.UPPER && EarlyType.decide(0.95, 0.95, 0.95, false, NaN, NaN, 0.97, 0.1, wy) == EarlyType.UNCLEAR
                && wy[0].equals("its QRS matches your usual beat, but the pause after it was full") && EarlyType.decide(0.95, 0.95, 0.95, false, NaN, NaN, 1.02, 0.1, null) == EarlyType.UNCLEAR && EarlyType.decide(0.95, 0.95, 0.95, false, NaN, NaN, NaN, 0.1, wy) == EarlyType.UNCLEAR && wy[0].contains("could not be measured"));
        T.ok("E2: the other types do not depend on the pause: lower (cq 0.4 or rs 0.6) at C 1.0 and 0.9, not early, cannot tell", EarlyType.decide(0.4, 0.95, 0.95, false, NaN, NaN, 1.0, 0.1, null) == EarlyType.LOWER && EarlyType.decide(0.9, 0.95, 0.95, false, NaN, NaN, 0.9, 0.6, null) == EarlyType.LOWER
                && EarlyType.decide(0.9, 0.95, 0.95, false, 0.9, 0.9, 1.0, 0.1, null) == EarlyType.NOT_EARLY && EarlyType.decide(0.9, 0.95, 0.95, false, NaN, NaN, 0.5, 0.1, null) == EarlyType.NOT_EARLY && EarlyType.decide(0.9, 0.5, 0.95, false, NaN, NaN, 0.9, 0.1, null) == EarlyType.CANNOT_TELL);
        T.eq("E2: the type word", "early beat, type unclear", EarlyType.typeWord(EarlyType.UNCLEAR));
        T.eq("E2: the other type words unchanged", "early beat, likely from the upper chambers|early beat, likely from the lower chambers|not an early beat|cannot tell", EarlyType.typeWord(EarlyType.UPPER) + "|" + EarlyType.typeWord(EarlyType.LOWER) + "|" + EarlyType.typeWord(EarlyType.NOT_EARLY) + "|" + EarlyType.typeWord(EarlyType.CANNOT_TELL));
        // on a strip
        Object[] a = strip(false), b = strip(true);
        EarlyType.Result ra = EarlyType.check((double[]) a[0], (double[]) a[1], (double[]) a[2], (boolean[]) a[3], 240), rb = EarlyType.check((double[]) b[0], (double[]) b[1], (double[]) b[2], (boolean[]) b[3], 240);
        T.ok("E2: the incomplete-pause early beat (C " + String.format(java.util.Locale.UK, "%.2f", ra.beats[0].c) + ") stays 'upper'", ra.flagged == 3 && ra.beats[0].type == EarlyType.UPPER && ra.beats[0].c < 0.97 && ra.upper == 1 && ra.unclear == 0 && ra.checked() == 2);
        T.ok("E2: the same beat with a full pause (C " + String.format(java.util.Locale.UK, "%.2f", rb.beats[0].c) + ") is 'type unclear', counted as checked (the count, the rate and the word gate unchanged)", rb.flagged == 3 && rb.beats[0].type == EarlyType.UNCLEAR && rb.beats[0].c >= 0.97
                && rb.upper == 0 && rb.unclear == 1 && rb.lower == 1 && rb.notEarly == 1 && rb.checked() == 2 && rb.beats[1].type == EarlyType.LOWER && rb.beats[2].type == EarlyType.NOT_EARLY);
        String lb = EarlyType.line(rb);
        T.ok("E2: the line names it plainly and keeps the rate over the checked beats", lb.startsWith("3 beats came early by timing; checked on the trace: 1 likely from the lower chambers, 1 early, type unclear (a QRS like your usual beat, but no shortened pause after it), 1 not an early beat")
                && lb.contains("About 0.50 per minute over 4.0 clean minutes") && !lb.contains("upper"));
        T.eq("E2: the caption (tile, one-page row) names it", "Checked on the trace: 1 likely lower chambers, 1 type unclear, 1 ruled out.", EcgReport.earlyCaption148(rb));
        T.eq("E2: 'seen on 2 leads' counts a 'type unclear' beat (a checked early beat)", 1, EarlyType.seenOn2Leads(rb, new double[] { rb.beats[0].tS + 0.02 }));
        String er = T.text(SRC + "EcgReport.java");
        T.ok("E2: the explainer says 'upper' needs a shortened pause and names 'type unclear'", Build149Test.noComments(er).contains("a QRS like your usual one with a shortened pause after it means 'likely from the upper chambers' (with a full pause, 'type unclear')"));
    }
}
