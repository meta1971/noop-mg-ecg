package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (M1, N) NEW. The guards of B150SLEEP's part of build 0.150.0 (on 0.149.0, b149 c524abf): (1) un150 unit cases; (2) STRIP-BACK: every file B150SLEEP
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) night_golden.txt is read with its 11 moved lines (the shown skin range) put back first (NightGoldenTest.before1511), renewed on purpose.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   touches, main and test, with its 0.150.0 lines out (UpdateCheckTest.un150) = git c524abf byte for byte (SHA-256); night_golden.txt with rule 17 / 7 put back = c524abf; stager2_final.json unchanged;
//   (3) FILE VERSION 0.150.0 headers; (4) every 0.150.0 tag is M1, N or VERSION; the 0.150.0 lines send nothing to the strap, use no network, write no table, ask no permission; (5) night rule 18 /
//   rest rule 8; (6) M1 the sleep-start credit shown as light on synthetic nights (only the stage split moves); B1 DROPPED (it failed its gate: wav2sleep-light epochs shown as REM went up on his
//   8 W2S nights, 392 -> 419): Stager2.java as in c524abf, no STAGER2-B file, an H10 night stays night rule 17's V3 + H10; N the placement in the cache key, lead-run / lab readings left out of
//   the placement, withWakeOf's fallback without the credit, the fallback log wording. Synthetic data only.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Sleep150Test {
    private Sleep150Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c524abf (0.149.0)}: with UpdateCheckTest.un150 applied the file must equal it. */
    static final String[][] BASE_149 = {
        // TABLE MAIN
        { "DayLog.java", "bc0f016efa638f13d6c4e30ce1d04eb3d97619cea1b940bcbcbbe0b6da2c7daa" },
        { "HealthModel.java", "8018bdaf4e14545887f1150b4ee5ceddf301dfc895aabadcdf8b125a55f893ed" },
        { "RhythmData.java", "781fc58adb1d1774f26fd51d57f15c86cc4fb7e73d44babfba8feb00628577c7" },
        { "SleepNight.java", "7de0d539a95c85d8278b6ea59725eddb78345bb14968a99dc7e469cff9a13997" },
        { "Stager2Night.java", "8086bcab2bc9293b02bafc1c4d1708e2fa96ac6d1bb85dc28cedf06d1596723d" },
        { "TrendChange.java", "414f86d5c068642a00bbae91cb3e1be93d8189944094ad179ac67438cda0361c" },
    };
    static final String[][] BASE_149_TESTS = {
        // TABLE TESTS
        { "Build146Test.java", "d8358be1121956a99bc8232cfb895057f5594a4c02f48ea7f702dd8ea263bf00" },
        { "Build148Test.java", "933f31882ee666e7efaf07fc8242066acebe759df7370a667b3f132121041120" },
        { "Build149Test.java", "cbd7241fce4c4882010a686091b1a79fc555642ab9ad6190df68743ce0149ede" },
        { "IrwConfirm148Test.java", "6b126d7b3c0e52d1edaa89e2ea9dcc5ac73577e455285195f33897a908e72716" },
        { "NightBreathFuseTest.java", "0a08b25f02e116d6d7e475a656abf60354548c3ee0e4f8ec677577225e5ed174" },
        { "NightGoldenTest.java", "c7df3d5b000423da769d53b206467e7b72e3722c2f1693560b2cfb24201c3e0d" },
        { "NightRule16Test.java", "4b80d79d87c63c6195c3f67170e087b9d6696f6365fd86a36f49d16768aae36f" },
        { "OptTier148Test.java", "545855293eeed3548c93e82bc4cc19ed68247581085feac6b7d33cfdcf9e5a84" },
        { "SleepArchTest.java", "4086149e485ce760f4c53cc79c66bedb6913806dd3d3a327f9e8c12be10a9f3e" },
        { "SleepNightSplitTest.java", "9c511b49ac38bf93484af469441540df0f98696453d885ead21b298a49ef89b0" },
        { "SleepPolishTest.java", "19e6f63a761f9a689573ca71088e7501618cbb653c1af590c14b8c5c866def73" },
        { "UpdateCheckTest.java", "5ca2f536e5a44b94a0316f0ad8a13e53d21bdfa716a87e63b5ade14f669e88c5" },
    };
    /** Main files B150SLEEP adds. */
    static final String[] NEW_MAIN = {};      // none (B1 dropped: its Stager2BNight.java is on branch b150s-b1)
    /** Test files B150SLEEP adds. */
    static final String[] NEW_TESTS = { "Sleep150Test.java" };
    static final String TAGS = "M1 N VERSION";
    /** The previous version's tag text, built so this file holds no line of it (Build149Test: every test file with such a line is strip-checked there). */
    static final String V149 = "0.14" + "9.0";
    static final String NIGHT_GOLDEN_0149 = "44bf816be4280a63a91df470be95eb242a6ac7678b7bda32fe352ec3779fc8d6";      // c524abf's night_golden.txt (SHA-256)
    static final String STAGER2_0149 = "06d07817f9c7ccadf3325ee6682629002093c95220eb0d15db3156592089b85a";      // c524abf's Stager2.java (SHA-256)
    static final String ASSET_F = "app/src/main/assets/stager2_final.json", ASSET_F_SHA = "6d40e33e44a05e2d4dda994fbe4ac531032e95431c737d0470e02588bd3ebc93";

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static int defs(String t, String start) { int c = 0; for (String l : t.split("\n", -1)) if (l.startsWith(start)) c++; return c; }
    static boolean in(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return true; return false; }
    /** The code of every 0.150.0 line of a file (tagged lines and block lines; not the was-lines, not the headers), comments dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.150.0")) continue;
            if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.150.0 ")) { String c = l; int k = c.indexOf("      // 0.150.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return Build149Test.noComments(b.toString());
    }

    public static void main(String[] a) throws Exception {
        T.suite("Sleep150Test");
        // (1) un150
        T.eq("un150: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un150("a\nb\n"));
        T.eq("un150: drops a tagged line and a FILE VERSION 0.150.0 header", "a\nc\n", UpdateCheckTest.un150("a\nb  // 0.150.0 M1\n// FILE VERSION 0.150.0 (x)\nc\n"));
        T.eq("un150: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // " + V149 + " S: note\ny",
            UpdateCheckTest.un150("x\n    neu();      // 0.150.0 M1\n    // was: orig();      // " + V149 + " S: note      // 0.150.0 M1 (was)\ny"));
        T.eq("un150: drops a begin .. end block", "a\nz", UpdateCheckTest.un150("a\n    // 0.150.0 N begin\n    int k;\n    // 0.150.0 N end\nz"));
        T.eq("un150: an older tag is left alone (un149 takes it after)", "a // " + V149 + " X", UpdateCheckTest.un150("a // " + V149 + " X"));
        T.eq("un149 calls un150 first", "a", UpdateCheckTest.un149("a\nb      // 0.150.0 X"));
        T.eq("un144 (and so every older chain) takes the 0.150.0 lines out too", "a", UpdateCheckTest.un144("a\nb      // 0.150.0 X"));
        // (2) strip-back
        T.ok("strip-back tables filled (" + BASE_149.length + " main, " + BASE_149_TESTS.length + " tests)", BASE_149.length >= 6 && BASE_149_TESTS.length >= 12);
        for (String[] f : BASE_149) T.eq(f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(SRC + f[0]))));
        for (String[] f : BASE_149_TESTS) T.eq("test " + f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(TSRC + f[0]))));
        // was: { String ng = T.text(TSRC + "night_golden.txt");      // 0.151.1 TRUTH (was)
        { String ng = NightGoldenTest.before1511(T.text(TSRC + "night_golden.txt"));      // 0.151.1 TRUTH: renewed on purpose: the 11 lines with the shown skin range put back first
          T.ok("night_golden.txt: rules 18 / 8 on lines 1-2", ng.startsWith("rule.NIGHT_RULE = 18\nrule.REST_RULE = 8\n"));
          T.eq("night_golden.txt with rules 17 / 7 put back = git c524abf (only the two rule lines moved)", NIGHT_GOLDEN_0149, sha(ng.replaceFirst("rule.NIGHT_RULE = 18\nrule.REST_RULE = 8\n", "rule.NIGHT_RULE = 17\nrule.REST_RULE = 7\n"))); }
        T.eq("stager2_final.json unchanged (STAGER2 on strap-only nights)", ASSET_F_SHA, UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(ASSET_F).toPath())));
        // INTEGRATE150: the integrator has bumped the version; was: build.gradle holds no 0.150.0 at all
        // was: { String bg = T.text("app/build.gradle"); int n = 0; for (String l : bg.split("\n")) if (l.contains("0.150.0") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.trim().startsWith("versionName copyH ? '0.150.0-pro-H'")) n++;      // 0.151.0 VERSION (was)
        // was: { String bg = T.text("app/build.gradle"); int n = 0; for (String l : bg.split("\n")) if (l.contains("0.150.0") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.trim().startsWith("versionName copyH ? '0.151.0-pro-H'")) n++;      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: { String bg = T.text("app/build.gradle"); int n = 0; for (String l : bg.split("\n")) if (l.contains("0.150.0") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.startsWith("// 0.151.1 (versionCode 277): ") && !l.trim().startsWith("versionName copyH ? '0.151.1-pro-H'")) n++;      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        { String bg = T.text("app/build.gradle"); int n = 0; for (String l : bg.split("\n")) if (l.contains("0.150.0") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.startsWith("// 0.151.1 (versionCode 277): ") && !l.startsWith("// 0.153.0 (versionCode 279): ") && !l.startsWith("// 0.153.1 (versionCode 280): ") && !l.startsWith("// 0.154.0 (versionCode 281): ") && !l.startsWith("// 0.155.0 (versionCode 282): ") && !l.trim().startsWith("versionName copyH ? '0.155.0-pro-H'")) n++;      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          T.ok("build.gradle untouched by B150SLEEP (0.150.0 only in the integrator's history line and versionName line; Build150Test strips them back to c524abf)", n == 0); }
        // (3) headers
        for (String[] f : BASE_149) T.ok(f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        for (String[] f : BASE_149_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(TSRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        for (String f : NEW_MAIN) T.ok(f + ": new, FILE VERSION 0.150.0 header first", T.text(SRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): "));
        for (String f : NEW_TESTS) T.ok("test " + f + ": new, FILE VERSION 0.150.0 header first", T.text(TSRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): "));
        T.ok("Stager2.java / Stager2Night.java still start with their 0.149.0 header (Build149Test)", T.text(SRC + "Stager2.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.149.0") && T.text(SRC + "Stager2Night.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.149.0"));
        // (4) tags and deny-lists
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.150\\.0 ([A-Z0-9]+)"); StringBuilder bad = new StringBuilder();
          // INTEGRATE150: a shared file may also carry the other 0.150.0 items' tags the merge map names (Build150Test.merged; Stager2Night / Build149Test U3, the version renewals)
          for (String[] f : BASE_149) { java.util.regex.Matcher m = p.matcher(T.text(SRC + f[0])); while (m.find()) if (!(" " + TAGS + " ").contains(" " + m.group(1) + " ") && !Build150Test.merged(f[0], m.group(1))) bad.append(' ').append(f[0]).append(':').append(m.group(1)); }
          for (String[] f : BASE_149_TESTS) { java.util.regex.Matcher m = p.matcher(T.text(TSRC + f[0])); while (m.find()) if (!(" " + TAGS + " ").contains(" " + m.group(1) + " ") && !Build150Test.merged(f[0], m.group(1))) bad.append(' ').append(f[0]).append(':').append(m.group(1)); }
          T.eq("every 0.150.0 tag of B150SLEEP's files is one of " + TAGS + " (or another item's, where the 0.150.0 merge map names it)", "", bad.toString()); }
        for (String[] f : BASE_149) { String code = tagged(T.text(SRC + f[0])); for (String d : Build149Test.DENY) T.ok(f[0] + ": no 0.150.0 line holds '" + d + "'", !code.contains(d)); }
        for (String f : NEW_MAIN) { String code = Build149Test.noComments(T.text(SRC + f)); for (String d : Build149Test.DENY) T.ok(f + ": holds no '" + d + "'", !code.contains(d)); }
        for (String f : Build149Test.NO_ECG) T.ok(f + ": no 0.150.0 line from B150SLEEP (no strap / ECG / V3 change)", !in(BASE_149, f));
        T.ok("AndroidManifest: no INTERNET permission, no 0.150.0 line", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET") && !T.text("app/src/main/AndroidManifest.xml").contains("0.150.0"));
        { java.io.File[] all = T.repo(SRC).listFiles(); StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && T.text(SRC + nm).contains("// 0.150.0 M1") || nm.endsWith(".java") && T.text(SRC + nm).contains("// 0.150.0 B1") || nm.endsWith(".java") && T.text(SRC + nm).contains("// 0.150.0 N")) if (!in(BASE_149, nm) && !java.util.Arrays.asList(NEW_MAIN).contains(nm)) w.append(' ').append(nm); }
          T.eq("every main file with an M1 / B1 / N line is strip-checked here", "", w.toString()); }
        // (5) rules
        T.ok("night rule 18, rest rule 8 (one bump for M1 and N)", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);
        String dl = T.text(SRC + "DayLog.java"), rd = T.text(SRC + "RhythmData.java");
        T.ok("DayLog: rule 18 line, rule 17's kept as its was-line", dl.contains("    static final int NIGHT_RULE = 18;      // 0.150.0 M1: ") && dl.contains("    // was: static final int NIGHT_RULE = 17;      // " + V149 + " R: ") && defs(dl, "    static final int NIGHT_RULE = ") == 1);
        T.ok("RhythmData: rest rule 8 line, 7's kept as its was-line", rd.contains("    static final int REST_RULE = 8;      // 0.150.0 M1: ") && rd.contains("    // was: static final int REST_RULE = 7;      // " + V149 + " R: "));
        T.ok("DayLog: the rebuild path unchanged (a higher rule deletes night_stats once)", dl.contains("if (mp.getInt(\"night_rule\", 0) < NIGHT_RULE) { d.execSQL(\"DELETE FROM night_stats\"); mp.edit().putInt(\"night_rule\", NIGHT_RULE).apply(); }"));
        // (6) items
        itemM1(); itemB1dropped(); itemN();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ M1
    /** A synthetic stager over the night's window: every epoch label lab at confidence cf (not wake: the p60 rule takes nothing out), P(wake) 0.1 (the onset credit takes the whole settle). */
    static SleepStagerV3.Result fixed(SleepNight.Night n, int lab, double cf) {
        SleepStagerV3.Result r = Build149Test.stager(n, Build149Test.fill(n, 0.1));
        for (int k = 0; k < r.label.length; k++) { r.label[k] = lab; r.conf[k] = cf; double[] p = new double[4]; p[0] = 0.1; p[lab] += 0.9; r.post[k] = p; }
        return r;
    }
    static SleepNight.Night settleNight(long t0, long seed) {
        NightGoldenTest.Plan p = new NightGoldenTest.Plan(t0, seed).add(0, 3600, 0, 74, 72, 200, 0).add(3600, 4500, 1, 63, 60, 0, 0).add(4500, 16200, 2, 55, 52, 0, 0).add(16200, 16500, 0, 70, 69, 20, 1)
                .add(16500, 27000, 2, 53, 56, 0, 0).add(27000, 30600, 0, 76, 78, 300, 0);
        return SleepNight.analyse(NightGoldenTest.build(p));
    }
    static float confAt(SleepNight.Staged s, long t) { for (SleepStagerV3.Seg g : s.r.blocks) if (t >= g.start && t < g.end) return g.conf; return -1f; }
    static int stageAt(SleepNight.Staged s, long t) { for (SleepStagerV3.Seg g : s.r.segs) if (t >= g.start && t < g.end) return g.stage; return -1; }

    static void itemM1() throws Exception {
        String sn = T.text(SRC + "SleepNight.java");
        T.ok("M1: staged() shows M_ONSET / M_ONSET_GAP as LIGHT, rule 17's line kept as its was-line", sn.contains("            int s = n.mark[o] == M_ONSET || n.mark[o] == M_ONSET_GAP ? SleepStagerV3.LIGHT : asleepMark(n.mark[o]) ? (lab == SleepStagerV3.WAKE ? SleepStagerV3.LIGHT : lab) : SleepStagerV3.WAKE;      // 0.150.0 M1")
                && sn.contains("            // was: int s = asleepMark(n.mark[o]) ? (lab == SleepStagerV3.WAKE ? SleepStagerV3.LIGHT : lab) : SleepStagerV3.WAKE;      // " + V149 + " O: the onset credit counts as asleep      // 0.150.0 M1 (was)"));
        long t0 = Build149Test.base(11);
        SleepNight.Night n = settleNight(t0, 8801L);
        T.ok("M1: synthetic night with a 15-min STILL settle before the first SLEEP", n != null && n.bedTs == t0 + 3600 && n.firstSleepTs == t0 + 4500);
        // (a) the stager calls every epoch DEEP (as V3 did on his H10 nights' settle): the credited seconds are light, hatched
        SleepStagerV3.Result rd = fixed(n, SleepStagerV3.DEEP, 0.9);
        SleepNight.applyStagerWake(n, rd);
        int cr = n.onsetCreditS; long fs = n.firstSleepTs, ff = n.firstSleepFrameTs; double tst = n.tstH, waso = n.wasoMin; int woke = n.woke5; byte[] mk = n.mark.clone();
        SleepNight.Staged sd = SleepNight.staged(n, rd);
        T.ok("M1 (a): the settle is credited (" + cr + " s), sleep start = bed", cr > 0 && fs == n.bedTs && ff == t0 + 4500);
        boolean allLight = true, allHatched = true; for (long t = fs; t < ff; t++) { allLight &= stageAt(sd, t) == SleepStagerV3.LIGHT; allHatched &= confAt(sd, t) < SleepStagerV3.SURE; }
        T.ok("M1 (a): every credited second is shown LIGHT, hatched (the stager said deep)", allLight && allHatched);
        T.eq("M1 (a): light = the credit exactly (every frame-asleep second is the stager's deep)", (long) cr, sd.secs[SleepStagerV3.LIGHT]);
        T.eq("M1 (a): light + deep + REM = asleep", Math.round(tst * 3600.0), sd.secs[1] + sd.secs[2] + sd.secs[3]);
        T.eq("M1 (a): deep = asleep - credit (rule 17 had shown the credit as deep)", Math.round(tst * 3600.0) - cr, sd.secs[SleepStagerV3.DEEP]);
        T.ok("M1 (a): after the frame's first sleep the stager's own label (deep) stands", stageAt(sd, ff) == SleepStagerV3.DEEP && stageAt(sd, ff + 3000) == SleepStagerV3.DEEP);
        // (b) the stager calls the settle LIGHT: the same seconds, drawn plain (the stager agrees)
        SleepStagerV3.Result rl = fixed(n, SleepStagerV3.LIGHT, 0.9);
        SleepNight.applyStagerWake(n, rl); SleepNight.Staged sl = SleepNight.staged(n, rl);
        boolean plain = true; for (long t = n.firstSleepTs; t < n.firstSleepFrameTs; t++) plain &= stageAt(sl, t) == SleepStagerV3.LIGHT && confAt(sl, t) >= SleepStagerV3.SURE;
        T.ok("M1 (b): the stager's own light: credited seconds light and plain", plain);
        T.ok("M1 (c): only the stage split moves: credit, sleep start, asleep, WASO, woke and the mask equal between (a) and (b)", n.onsetCreditS == cr && n.firstSleepTs == fs && n.tstH == tst && n.wasoMin == waso && n.woke5 == woke && java.util.Arrays.equals(n.mark, mk));
        // (d) REM-labelled settle: light too
        SleepStagerV3.Result rr = fixed(n, SleepStagerV3.REM, 0.9);
        SleepNight.applyStagerWake(n, rr); SleepNight.Staged sr = SleepNight.staged(n, rr);
        T.eq("M1 (d): a REM-labelled settle is light too; REM = asleep - credit", Math.round(n.tstH * 3600.0) - n.onsetCreditS, sr.secs[SleepStagerV3.REM]);
        // (e) no posteriors: no credit, the stager's labels everywhere as before
        SleepStagerV3.Result r0 = fixed(n, SleepStagerV3.DEEP, 0.9); r0.post = new double[0][];
        SleepNight.applyStagerWake(n, r0); SleepNight.Staged s0 = SleepNight.staged(n, r0);
        T.ok("M1 (e): without the credit nothing changes (light 0, deep = asleep)", n.onsetCreditS == 0 && s0.secs[SleepStagerV3.LIGHT] == 0 && s0.secs[SleepStagerV3.DEEP] == Math.round(n.tstH * 3600.0));
    }

    // ------------------------------------------------------------------ B1 (DROPPED: failed its gate)
    /** Synthetic H10 beats {time s, rr ms} from..to (a slow breathing wobble and a little noise); none in [gap0, gap1). */
    static List<double[]> beats(long from, long to, long gap0, long gap1, long seed) {
        java.util.Random rnd = new java.util.Random(seed); List<double[]> o = new ArrayList<>(); double t = from;
        while (t < to) { double rr = 980.0 + 45.0 * Math.sin(2 * Math.PI * t / 4.5) + 25.0 * Math.sin(2 * Math.PI * t / 300.0) + rnd.nextGaussian() * 8.0; t += rr / 1000.0; if (t < gap0 || t >= gap1) o.add(new double[] { t, Math.round(rr) }); }
        return o;
    }
    /** V3 as v3Cached runs it (fromR18 with the H10 beats + pulse strength + stage): night rule 17's stager on an H10 night. */
    static SleepStagerV3.Result v3h(List<byte[]> nr, long bed, long end, List<double[]> h10) {
        SleepStagerV3.Input in = SleepStagerV3.fromR18(nr, bed, end, h10);
        java.util.HashMap<Long, Double> pi = new java.util.HashMap<Long, Double>();
        for (PulseStrength.Second x : PulseStrength.perSecond(nr)) if (x.usable && !Double.isNaN(x.lnPi) && !Double.isInfinite(x.lnPi)) pi.put(x.ts, x.lnPi);
        if (pi.size() >= 600) { in.pulse = new double[in.ts.length]; for (int i = 0; i < in.ts.length; i++) { Double v = pi.get(in.ts[i]); in.pulse[i] = v != null ? v : Double.NaN; } }
        return SleepStagerV3.stage(in);
    }
    static int[] epochsOf(String sources) { java.util.regex.Matcher m = java.util.regex.Pattern.compile("beats (\\d+) of (\\d+) epochs").matcher(sources == null ? "" : sources); return m.find() ? new int[] { Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) } : null; }

    static void itemB1dropped() throws Exception {
        T.ok("B1 dropped: no STAGER2-B model file, no Stager2BNight", !T.repo("app/src/main/assets/stager2b_a.json").exists() && !T.repo(SRC + "Stager2BNight.java").exists());
        T.eq("B1 dropped: Stager2.java = git c524abf byte for byte (no beat block)", STAGER2_0149, UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + "Stager2.java").toPath())));
        T.ok("B1 dropped: Stager2Night hands no H10 night on (rule 17's null)", T.text(SRC + "Stager2Night.java").contains("        if (!strapOnly(in)) return null;\n") && !T.text(SRC + "Stager2Night.java").contains("0.150.0 B1"));
        Stager2Night.reset(); Stager2Night.testPlacement = null;
        T.ok("B1 dropped: the STAGER2 model loads", Stager2Night.load(java.nio.file.Files.readAllBytes(T.repo(ASSET_F).toPath())));
        List<byte[]> r1 = NightGoldenTest.build(Build149Test.plan(Build149Test.base(12), 9512L)); SleepNight.Night n1 = SleepNight.analyse(r1);
        List<byte[]> w1 = Build149Test.window(r1, n1.bedTs - 600L, n1.endTs + 600L);
        List<double[]> h10 = beats(n1.bedTs - 600L, n1.endTs + 600L, 0L, 0L, 77L);
        SleepStagerV3.Result f1 = HealthModel.v3Cached(w1, n1.bedTs, n1.endTs, h10, null, null), v1 = v3h(w1, n1.bedTs, n1.endTs, h10);
        T.ok("B1 dropped: an H10 night is staged by V3 + H10 beats exactly as night rule 17 (labels, confidence, sources)", !Stager2Night.isStager2(f1) && java.util.Arrays.equals(f1.label, v1.label) && java.util.Arrays.equals(f1.conf, v1.conf) && f1.sources.equals(v1.sources) && f1.sources.contains("(H10)"));
    }

    // ------------------------------------------------------------------ N
    static java.util.Map<String, String> notes(String... kv) { java.util.Map<String, String> m = new java.util.HashMap<>(); for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]); return m; }

    static void itemN() throws Exception {
        // (b) placement: lead-run and lab readings left out; the user's own position during a lead run
        T.ok("N (b): an ordinary reading counts (no notes, a guided run, an empty run)", Stager2Night.ordinaryReading(null) && Stager2Night.ordinaryReading(notes("pos", "Wrist")) && Stager2Night.ordinaryReading(notes("pos", "", "run", "A")) && Stager2Night.ordinaryReading(notes("run", "")));
        T.ok("N (b): a lead-run reading ('Chest V2' for 2 minutes) and a Lab S run do not", !Stager2Night.ordinaryReading(notes("pos", "Chest V2", "lead_run", "L1")) && !Stager2Night.ordinaryReading(notes("pos", "", "run", "S2")) && !Stager2Night.ordinaryReading(notes("run", " S1")));
        T.ok("N (b): the setting during a lead run is the user's own saved position", "".equals(Stager2Night.settingNow("Chest V3", 1700000000000L, "")) && "Ankle R".equals(Stager2Night.settingNow("Chest V3", 5L, "Ankle R")) && "Chest V3".equals(Stager2Night.settingNow("Chest V3", 0L, "Ankle R")) && "".equals(Stager2Night.settingNow(null, 0L, null)));
        String s2n = T.text(SRC + "Stager2Night.java");
        T.ok("N (b): placement() keeps only ordinary readings and reads the setting through settingNow (LeadRun.SAVED_MS)", s2n.contains("if (v != null && ordinaryReading(e.getValue())) m.put(e.getKey(), v); }      // 0.150.0 N") && s2n.contains("setting = settingNow(pp.getString(POS_KEY, \"\"), pp.getLong(LeadRun.SAVED_MS, 0L), pp.getString(LEAD_SAVED_POS, \"\"));"));
        T.ok("N (b): the lead's saved-position key is LeadRun's", T.text(SRC + "LeadRun.java").contains(".putString(\"lead_saved_pos\", pr.getString(\"position_tag\", \"\"))") && Stager2Night.LEAD_SAVED_POS.equals("lead_saved_pos"));
        // a 'Chest V2' lead run the evening before a wrist night: the night keeps the wrist (placementAt over ordinary readings only)
        long[] st = { 100L, 200L, 300L }; String[] pv = { "", "Chest V2", "" }; java.util.Map<String, String>[] nt = new java.util.Map[] { notes("pos", ""), notes("pos", "Chest V2", "lead_run", "L2"), notes("pos", "") };
        List<Long> ks = new ArrayList<>(); List<String> vs = new ArrayList<>(); for (int i = 0; i < st.length; i++) if (Stager2Night.ordinaryReading(nt[i])) { ks.add(st[i]); vs.add(pv[i]); }
        long[] ks2 = new long[ks.size()]; for (int i = 0; i < ks2.length; i++) ks2[i] = ks.get(i);
        T.ok("N (b): a night after a lead run's 'Chest V2' reading is a wrist night (was 'Chest V2' -> rule 16 on a later rebuild)", "Chest V2".equals(Stager2Night.placementAt(250L, st, pv, "")) && "".equals(Stager2Night.placementAt(250L, ks2, vs.toArray(new String[0]), "")));
        // the placement in v3Cached's key
        T.ok("N (b): v3Cached's key holds the placement at the night", T.text(SRC + "HealthModel.java").contains("+ Long.toHexString(sum.getValue()) + \"|\" + Stager2Night.placement(wake);      // 0.150.0 N"));
        Stager2Night.testPlacement = null;
        List<byte[]> r1 = NightGoldenTest.build(Build149Test.plan(Build149Test.base(14), 9714L)); SleepNight.Night n1 = SleepNight.analyse(r1);
        List<byte[]> w1 = Build149Test.window(r1, n1.bedTs - 600L, n1.endTs + 600L);
        SleepStagerV3.Result a = HealthModel.v3Cached(w1, n1.bedTs, n1.endTs, null, null, null);
        Stager2Night.testPlacement = "Ankle R";
        SleepStagerV3.Result b = HealthModel.v3Cached(w1, n1.bedTs, n1.endTs, null, null, null);
        Stager2Night.testPlacement = null;
        SleepStagerV3.Result c = HealthModel.v3Cached(w1, n1.bedTs, n1.endTs, null, null, null);
        T.ok("N (b): a position change inside one process stages the night again (wrist STAGER2, then ankle V3 without credit, then the wrist entry again)", Stager2Night.isStager2(a) && b != a && !Stager2Night.isStager2(b) && Stager2Night.isOnsetOff(b) && c == a);
        // (c) withWakeOf's fallback: no credit, as its log says
        SleepStagerV3.Result sx = new SleepStagerV3.Result(), vg = new SleepStagerV3.Result(); int ne = a.label.length;
        sx.firstEpoch = vg.firstEpoch = a.firstEpoch; sx.label = new int[ne]; sx.conf = new double[ne]; sx.post = new double[ne][]; sx.withTrees = true; sx.sources = "STAGER2 (test)";
        vg.label = new int[ne + 1]; vg.conf = new double[ne + 1]; vg.post = new double[ne + 1][]; vg.withTrees = true;
        for (int k = 0; k < ne; k++) { sx.label[k] = SleepStagerV3.LIGHT; sx.conf[k] = 0.9; sx.post[k] = new double[] { 0.1, 0.9, 0, 0 }; }
        for (int k = 0; k <= ne; k++) { vg.label[k] = SleepStagerV3.LIGHT; vg.conf[k] = 0.5; vg.post[k] = new double[] { 0.1, 0.9, 0, 0 }; }
        vg.segs.add(new SleepStagerV3.Seg(n1.bedTs, n1.endTs, SleepStagerV3.LIGHT, 0.5f));
        SleepNight.applyStagerWake(n1, vg); int crUnmarked = n1.onsetCreditS;
        T.ok("N (c): unmarked, that V3 run would credit the settle (" + crUnmarked + " s)", crUnmarked > 0);
        T.ok("N (c): a V3 run on another grid is returned and marked for no sleep-start credit", Stager2Night.withWakeOf(sx, vg) == vg && Stager2Night.isOnsetOff(vg));
        SleepNight.applyStagerWake(n1, vg);
        T.ok("N (c): so the night is night rule 16's (no credit although P(asleep) is 0.9 everywhere)", n1.stagerApplied && n1.onsetCreditS == 0 && n1.firstSleepTs == n1.firstSleepFrameTs);
        T.ok("N (c): the log line says so", s2n.contains("onsetOff(v3); log(\"STAGER2_FALLBACK bed=\" + v3.firstEpoch + \" reason=\" + why + \": sleep stager V3 staged this night as night rule 16 did (no sleep-start credit)\"); return v3; }      // 0.150.0 N"));
        // (d) model / inputs missing: V3 stages the night, the credit still applies, and the log says it
        Stager2Night.reset();
        List<byte[]> r3 = NightGoldenTest.build(Build149Test.plan(Build149Test.base(15), 9815L)); SleepNight.Night n3 = SleepNight.analyse(r3);
        List<byte[]> w3 = Build149Test.window(r3, n3.bedTs - 600L, n3.endTs + 600L);
        SleepStagerV3.Result f3 = HealthModel.v3Cached(w3, n3.bedTs, n3.endTs, null, null, null);
        T.ok("N (d): no model: V3 stages the strap-only night and is not marked (the sleep-start credit still applies)", !Stager2Night.isStager2(f3) && !Stager2Night.isOnsetOff(f3) && Stager2Night.lastReason().startsWith("model"));
        int n17 = s2n.split("sleep stager V3 stages the night; the sleep-start credit still applies", -1).length - 1, nAll = s2n.split("sleep stager V3 stages every night; the sleep-start credit still applies", -1).length - 1;
        T.ok("N (d): the fallback log lines say the credit still applies (2 night lines, 2 model lines: " + n17 + " / " + nAll + ")", n17 == 2 && nAll == 2);
        T.ok("N (d): no fallback line still says only 'V3 staged this night'", !UpdateCheckTest.un150(s2n).equals(s2n) && !s2n.replaceAll("(?m)^\\s*// was: .*$", "").contains(": sleep stager V3 staged this night\")"));
    }
}
