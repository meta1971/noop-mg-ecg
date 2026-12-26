package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (V, FREEZE) NEW. The guards of build 0.150.0 (versionCode 275) = 0.149.0 (b149 c524abf, never uploaded) + the five 0.150.0 builders, merged by INTEGRATE150:
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) the assets list renewed on purpose: af200.mgpack and af200_ref.tsv (the self-check).
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (BEATS) the assets check allows the new folder light, renewed on purpose.
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) night_golden.txt is read with its 11 moved lines (the shown skin range) put back first (NightGoldenTest.before1511), renewed on purpose.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   B150SLEEP (M1 credit shown as light, N placement / cache / fallback fixes, night rule 18, rest rule 8), B150RHYTHM (R1 ShapeGate by reading length,
//   R2 keep-holding prompt, E1 early beats typed on shape-only grade D, E2 'type unclear'), B150SIX (X1 six-lead QRS edges at KQ 0.06, X2-X5), B150UI (U1-U6), B150TEXT (T reference ranges and wording,
//   plus the three six-lead texts NORMSECG P2-6 / P2-7 / P2-8 added at the merge), the analysis tag 0.150.0 (V) and
//   the version; B150BEAT's D1 and D2 dropped (coordinator). (1) STRIP-BACK: every file 0.150.0 touches, main and test, with its 0.150.0 lines out (UpdateCheckTest.un150) = git c524abf byte for byte (SHA-256); build.gradle without the 0.150.0
//   history line and with its two version lines put back = c524abf; night_golden.txt with rule lines 17 / 7 = c524abf; golden.txt unchanged; (2) FILE VERSION 0.150.0 headers; (3) every 0.150.0 tag
//   names an item and sits only in the files that item touched (MAIN_TAGS / TEST_TAGS: the merge map; the builder suites accept another item's tag in a shared file only through merged()); the
//   0.150.0 lines send nothing to the strap, use no network, write no table, ask no permission; (4) FREEZE: NIGHT_RULE 18 / REST_RULE 8, no INTERNET, STAGER2's model file unchanged (size, SHA-256);
//   (5) the three drops pinned: B1 (no stager2b_a.json, no Stager2BNight, Stager2.java = c524abf), D1 (EcgR16Analyzer.java = c524abf) and D2 (Live500.java = c524abf); (6) the analysis tag; (7) the version 0.150.0 / 275 and its history line.
//   Synthetic data only.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Build150Test {
    private Build150Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c524abf (0.149.0 final)}: with UpdateCheckTest.un150 applied the file must equal it. */
    static final String[][] BASE_149 = {
        // TABLE MAIN
        { "BpTrend.java", "3fe2a82dd6ba1895577360373ceb5c0e0df26badbc1b117c731ccdd418751a20" },
        { "DayLog.java", "bc0f016efa638f13d6c4e30ce1d04eb3d97619cea1b940bcbcbbe0b6da2c7daa" },
        { "DoctorPage.java", "203f614841436a45e519df56f4bad3e21425e0134ecc4b64787c25880ee6f559" },
        { "EarlyType.java", "84bac6cbcc2407708553c3d17565f162dca29c6d4c95d863f5ded907ab16a3a4" },
        { "EcgOpinion.java", "efbb6cd87101984550812896313cf3781d2768a2d104041e8ed4f632c6d7d7a5" },
        { "EcgReport.java", "f400033b338551a9e1fa6dee207aa3e1ff1641f3b9c055e6b7af0771220f50a9" },
        { "Explain.java", "9523f33142e27240fb56342c1c51f64035244e8f891e477c18e5b3396861c071" },
        { "HealthActivity.java", "e6582094de5fd120d9f1b02929e7501b0df46eeb1b8eb847681a7ae3f6a975fa" },
        { "HealthModel.java", "8018bdaf4e14545887f1150b4ee5ceddf301dfc895aabadcdf8b125a55f893ed" },
        { "Healthspan.java", "9be9396b7208127489c19bda344cd94de96b3a657f82808a6e53817a7fce47b5" },
        { "HrvScreen.java", "77ed5cbf3f7816d29e5f54f37462fbb4a2e93d128bb7dbf55d515937d3c2a9ba" },
        { "LeadHistory.java", "a5ff7e689c0a61f429f37014b9fd9d4d515f06a94584934d8f7396b650ae9bab" },
        { "LeadSheet.java", "27f9e264b1013e41f10529fb09052eedac8c56f21e3cdd05ae5b72aa93bfaa92" },
        { "LeadText.java", "55e92789dd12c00cee1875c371e8e90de05754651150c0071ccd99a3b0295ce5" },
        { "MetricMeaning.java", "bb8f49f332eea96151b49c5602c79929674f6d4667e2deae2ddc83b6188d26d2" },
        { "OnePage.java", "6040f01b3b38ec9c9fb13491cfe0c1e121cd9afce6d04e6978a1a162b084759a" },
        { "ProPdf.java", "95041426867f05dbac95a312c2b9c414aab8708facf52557d503106ead83759d" },
        { "RhythmData.java", "781fc58adb1d1774f26fd51d57f15c86cc4fb7e73d44babfba8feb00628577c7" },
        { "RhythmStatement.java", "15c0f9ca903f7f62f1050053b110fd73a4a1e151e8997bb48a4b668fa85f6aae" },
        { "ShapeGate.java", "b57ee2dbb438aba526a764598f18e01d2ed84d809a02a6da817735a429b53246" },
        { "SixLead.java", "cb4027d14c752c7b027cd792a922ed512831f15f02226d891bcc959b73711400" },
        { "SixWave.java", "837f78f2d3c4433fa2ee615d004a3d40ba7f908058a40746aa926927004d2bd1" },
        { "SleepArch.java", "a66da4c40164822c8432ebc7180dd0dde6bafa4208d0a9ac6f69a257ae9d44eb" },
        { "SleepNight.java", "7de0d539a95c85d8278b6ea59725eddb78345bb14968a99dc7e469cff9a13997" },
        { "Stager2Night.java", "8086bcab2bc9293b02bafc1c4d1708e2fa96ac6d1bb85dc28cedf06d1596723d" },
        { "StrapWords.java", "1009220018b51b0b7dcfaebc0da2c0712880fcd23850d2f53212a03e348b9fcd" },
        { "TodayActivity.java", "c524c0eec342d2a4bf9fe9c036f23ce44af33af2d4aa44a2f28aebe46be3bc81" },
        { "TrendChange.java", "414f86d5c068642a00bbae91cb3e1be93d8189944094ad179ac67438cda0361c" },
        { "WellbeingModel.java", "6e74732a1e7b36b3ec4e20e091c05d705596ab92145c987e2dc487b384d8ffe5" },
    };
    static final String[][] BASE_149_TESTS = {
        // TABLE TESTS
        { "Build144Test.java", "769edbf88f14994e8c61f9ab034141c3f93838c7b247490ffa487813c9d0d4d2" },
        { "Build145Test.java", "4888ac1be247c59590c04f7c8901a03186c63149b705f0c8826ef320a7fe82de" },
        { "Build1461Test.java", "ba7e0243e637b9572e9086e2be323592006fcbdac96d07439106f96248b52620" },
        { "Build146Test.java", "d8358be1121956a99bc8232cfb895057f5594a4c02f48ea7f702dd8ea263bf00" },
        { "Build147Test.java", "17e3a87179f78aa4e061370fd1f4f7d1d43ee79d3dd507d3d3331c42091f0956" },
        { "Build148Test.java", "933f31882ee666e7efaf07fc8242066acebe759df7370a667b3f132121041120" },
        { "Build149Test.java", "cbd7241fce4c4882010a686091b1a79fc555642ab9ad6190df68743ce0149ede" },
        { "EarlyTypeTest.java", "eb46f4658938451129cc0a03a492699d677a9846a1806e1af2b0d6c43eb11e68" },
        { "IrwConfirm148Test.java", "6b126d7b3c0e52d1edaa89e2ea9dcc5ac73577e455285195f33897a908e72716" },
        { "LeadBridgeTest.java", "e9f6a5f02db0d6de532f434f0d3faae228143cacdf6be6468f7e8e7546c7bfdc" },
        { "NightBreathFuseTest.java", "0a08b25f02e116d6d7e475a656abf60354548c3ee0e4f8ec677577225e5ed174" },
        { "NightGoldenTest.java", "c7df3d5b000423da769d53b206467e7b72e3722c2f1693560b2cfb24201c3e0d" },
        { "NightRule16Test.java", "4b80d79d87c63c6195c3f67170e087b9d6696f6365fd86a36f49d16768aae36f" },
        { "OptTier148Test.java", "545855293eeed3548c93e82bc4cc19ed68247581085feac6b7d33cfdcf9e5a84" },
        { "P149Test.java", "0619499a013b70dece77bdfde45665849a6bd9f68f79ec02ab820f805ffaa790" },
        { "Pin166Test.java", "2094d2b3e7ff7256e9f1806f8f554b041b3f999bd5d3361dc8b0956391709c53" },
        { "SleepArchTest.java", "4086149e485ce760f4c53cc79c66bedb6913806dd3d3a327f9e8c12be10a9f3e" },
        { "SleepNightSplitTest.java", "9c511b49ac38bf93484af469441540df0f98696453d885ead21b298a49ef89b0" },
        { "SleepPolishTest.java", "19e6f63a761f9a689573ca71088e7501618cbb653c1af590c14b8c5c866def73" },
        { "StrapWordsTest.java", "33bd4fa8f989cd5cc675609d8da06c46e7d7805ab41cb5349ad5f55ca87ac44d" },
        { "UpdateCheckTest.java", "5ca2f536e5a44b94a0316f0ad8a13e53d21bdfa716a87e63b5ade14f669e88c5" },
        { "WaveBounds149Test.java", "dd7fd7063db0b751f95fb9ba822a6b3b92dfb5bb01df1318290a91d2b50199a9" },
    };
    /** Main files 0.150.0 adds (none: B1's Stager2BNight was dropped). */
    static final String[] NEW_MAIN = {};
    /** Test files 0.150.0 adds: this suite and one per builder. */
    static final String[] NEW_TESTS = { "Build150Test.java", "Sleep150Test.java", "Rhythm150Test.java", "Six150Test.java", "Ui150Test.java", "Text150Test.java" };      // (Beat150Test went with D1)
    /** The item tags of 0.150.0 (V: the analysis tag and the pins that read it; VERSION: the version and the strip chain, test files only). */
    static final String ITEMS = " M1 N R1 R2 E1 E2 X1 X2 X3 X4 X5 U1 U2 U3 U4 U5 U6 T V ";
    /** THE MERGE MAP: {main file, the 0.150.0 tags it may carry}. A tag in a file not named here, or not named for that file, fails (3). */
    static final String[][] MAIN_TAGS = {
        { "BpTrend.java", "U6" }, { "DayLog.java", "M1" }, { "DoctorPage.java", "T" }, { "EarlyType.java", "E2" }, { "EcgOpinion.java", "T" },
        { "EcgReport.java", "R2 E1 E2 U1 T V" }, { "Explain.java", "T" }, { "HealthActivity.java", "U4 T" }, { "HealthModel.java", "N" }, { "Healthspan.java", "T" }, { "HrvScreen.java", "T" },
        { "LeadHistory.java", "X2 X3" }, { "LeadSheet.java", "X3 X5" }, { "LeadText.java", "X2" }, { "MetricMeaning.java", "T" }, { "OnePage.java", "T" }, { "ProPdf.java", "U4 U5 T" },
        { "RhythmData.java", "M1" }, { "RhythmStatement.java", "U2 U4" }, { "ShapeGate.java", "R1" }, { "SixLead.java", "X4 T" }, { "SixWave.java", "X1 X5 T" }, { "SleepArch.java", "T" },
        { "SleepNight.java", "M1 T" }, { "Stager2Night.java", "N U3" }, { "StrapWords.java", "U4" }, { "TodayActivity.java", "T" }, { "TrendChange.java", "M1" }, { "WellbeingModel.java", "T" },
    };
    /** {test file, the 0.150.0 tags it may carry} (renewals carry the item that made them; VERSION the version / strip chain). */
    static final String[][] TEST_TAGS = {
        { "Build144Test.java", "VERSION" }, { "Build145Test.java", "VERSION" }, { "Build1461Test.java", "VERSION" }, { "Build146Test.java", "M1 VERSION" }, { "Build147Test.java", "VERSION" },
        { "Build148Test.java", "M1 VERSION" }, { "Build149Test.java", "M1 U3 V VERSION" }, { "EarlyTypeTest.java", "E1 E2" }, { "IrwConfirm148Test.java", "M1" }, { "LeadBridgeTest.java", "X4" },
        { "NightBreathFuseTest.java", "M1 T" }, { "NightGoldenTest.java", "M1" }, { "NightRule16Test.java", "M1" }, { "OptTier148Test.java", "M1" }, { "P149Test.java", "U4 V" },
        { "Pin166Test.java", "VERSION" }, { "SleepArchTest.java", "M1" }, { "SleepNightSplitTest.java", "M1" }, { "SleepPolishTest.java", "M1" }, { "StrapWordsTest.java", "U4" },
        { "UpdateCheckTest.java", "M1 VERSION" }, { "WaveBounds149Test.java", "V" },
    };
    static final String GRADLE_0149 = "287dbf3a32d3d2d79a1937894d9398f5cd91ccd3d1de78dae6661f1fd63af1d1", NIGHT_GOLDEN_0149 = "44bf816be4280a63a91df470be95eb242a6ac7678b7bda32fe352ec3779fc8d6",
            GOLDEN_0149 = "dbf2dc0d6f8d521506a71d267c9601d7418310b85fa76c9564133d90ab566395", LIVE500_0149 = "2278658f29fd526713de8aa19016d998dd4778ae7c10087e62405b3f5f977362",
            STAGER2_0149 = "06d07817f9c7ccadf3325ee6682629002093c95220eb0d15db3156592089b85a",
            ANALYZER_0149 = "cf03e872d30c66fd5baf1c181a92c52f942f4dcc44de4176245266ee94ce50d4";

    /** The merge map as the builder suites read it: may this (main or test) file carry this 0.150.0 tag after the merge? (path or bare file name) */
    static boolean merged(String path, String tag) {
        String nm = path.substring(path.lastIndexOf('/') + 1);
        for (String[][] t : new String[][][] { MAIN_TAGS, TEST_TAGS }) for (String[] r : t) if (r[0].equals(nm)) return (" " + r[1] + " ").contains(" " + tag + " ");
        return false;
    }
    static String tagsOf(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return r[1]; return null; }
    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    /** The code of every 0.150.0 line of a file (tagged lines and block lines; not the was-lines, not the headers), the tag comment and comment lines dropped. */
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
    static List<String> tags(String t) {
        List<String> o = new ArrayList<>(); java.util.regex.Matcher m = java.util.regex.Pattern.compile("// 0\\.150\\.0 ([A-Za-z0-9]+)").matcher(t);
        while (m.find()) o.add(m.group(1)); return o;
    }
    static boolean in(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return true; return false; }

    public static void main(String[] a) throws Exception {
        T.suite("Build150Test");
        // (1) strip-back
        T.eq("un150 called first by un149 (and so by every older chain)", "a", UpdateCheckTest.un144("a\nb      // 0.150.0 V"));
        for (String[] f : BASE_149) T.eq(f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(SRC + f[0]))));
        for (String[] f : BASE_149_TESTS) T.eq("test " + f[0] + " without the 0.150.0 edits = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(TSRC + f[0]))));
        T.ok("strip tables: every main and test file in the merge map is strip-checked and the other way round", BASE_149.length == MAIN_TAGS.length && BASE_149_TESTS.length == TEST_TAGS.length);
        for (String[] f : BASE_149) T.ok(f[0] + ": in the merge map", tagsOf(MAIN_TAGS, f[0]) != null);
        for (String[] f : BASE_149_TESTS) T.ok("test " + f[0] + ": in the merge map", tagsOf(TEST_TAGS, f[0]) != null);
        String bg = T.text("app/build.gradle");
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.150.0 (versionCode 275): ")) g.add(l);      // 0.151.0 VERSION (was)
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ")) g.add(l);      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.startsWith("// 0.151.1 (versionCode 277): ")) g.add(l);      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.startsWith("// 0.151.1 (versionCode 277): ") && !l.startsWith("// 0.153.0 (versionCode 279): ") && !l.startsWith("// 0.153.1 (versionCode 280): ") && !l.startsWith("// 0.154.0 (versionCode 281): ") && !l.startsWith("// 0.155.0 (versionCode 282): ")) g.add(l);      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 275", "targetSdk 34; versionCode 274").replace("'0.150.0-pro", "'0.149.0-pro");      // 0.151.0 VERSION (was)
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 276", "targetSdk 34; versionCode 274").replace("'0.151.0-pro", "'0.149.0-pro");      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 277", "targetSdk 34; versionCode 274").replace("'0.151.1-pro", "'0.149.0-pro");      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 282", "targetSdk 34; versionCode 274").replace("'0.155.0-pro", "'0.149.0-pro");      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          T.eq("build.gradle without the 0.150.0 history line, the version lines put back = git c524abf", GRADLE_0149, sha(g0)); }
        // was: T.eq("golden.txt unchanged (0.150.0 moves no golden value)", GOLDEN_0149, UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(TSRC + "golden.txt").toPath())));      // 0.155.0 PINS (was)
        T.eq("golden.txt unchanged (0.150.0 moves no golden value)", GOLDEN_0149, UpdateCheckTest.sha(UpdateCheckTest.golden155(T.text(TSRC + "golden.txt")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.155.0 PINS
        // was: { String ng = T.text(TSRC + "night_golden.txt"); List<String> o = new ArrayList<>(); int moved = 0;      // 0.151.1 TRUTH (was)
        { String ng = NightGoldenTest.before1511(T.text(TSRC + "night_golden.txt")); List<String> o = new ArrayList<>(); int moved = 0;      // 0.151.1 TRUTH: renewed on purpose: the 11 lines with the shown skin range put back first
          for (String l : ng.split("\n", -1)) { String m = l.equals("rule.NIGHT_RULE = 18") ? "rule.NIGHT_RULE = 17" : l.equals("rule.REST_RULE = 8") ? "rule.REST_RULE = 7" : l; if (!m.equals(l)) moved++; o.add(m); }
          T.eq("night_golden.txt with rules 17 / 7 = git c524abf (only rule.NIGHT_RULE and rule.REST_RULE moved)", NIGHT_GOLDEN_0149, sha(String.join("\n", o)));
          T.eq("night_golden.txt: the two rule lines moved", 2, moved); }
        // (2) headers
        for (String[] f : BASE_149) T.ok(f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        for (String[] f : BASE_149_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(TSRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        for (String f : NEW_TESTS) T.ok("test " + f + ": new, FILE VERSION 0.150.0 header first", T.text(TSRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): "));
        // (3) tags: the merge map, the deny-list
        for (String[] f : BASE_149) { StringBuilder bad = new StringBuilder(); List<String> tg = tags(T.text(SRC + f[0]));
            for (String t : tg) if (!ITEMS.contains(" " + t + " ") || !merged(f[0], t)) bad.append(' ').append(t);
            T.ok(f[0] + ": its " + tg.size() + " 0.150.0 tags are its merge-map items (" + tagsOf(MAIN_TAGS, f[0]) + ")" + bad, !tg.isEmpty() && bad.length() == 0); }
        for (String[] f : BASE_149_TESTS) { StringBuilder bad = new StringBuilder(); List<String> tg = tags(T.text(TSRC + f[0]));
            for (String t : tg) if (!(ITEMS.contains(" " + t + " ") || t.equals("VERSION")) || !merged(f[0], t)) bad.append(' ').append(t);
            T.ok("test " + f[0] + ": its " + tg.size() + " 0.150.0 tags are its merge-map items (" + tagsOf(TEST_TAGS, f[0]) + ")" + bad, !tg.isEmpty() && bad.length() == 0); }
        { StringBuilder seen = new StringBuilder(); for (String it : ITEMS.trim().split(" ")) { boolean any = false; for (String[] f : BASE_149) any |= tags(T.text(SRC + f[0])).contains(it); if (!any) seen.append(' ').append(it); }
          T.eq("every item has at least one tagged main line", "", seen.toString()); }
        for (String[] f : BASE_149) { String code = tagged(T.text(SRC + f[0])); for (String d : Build149Test.DENY) T.ok(f[0] + ": no 0.150.0 line holds '" + d + "'", !code.contains(d)); }
        { java.io.File[] all = T.repo(SRC).listFiles(); StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && T.text(SRC + nm).contains("0.150.0") && !in(BASE_149, nm)) w.append(' ').append(nm); }
          T.eq("every main file with a 0.150.0 line is strip-checked here", "", w.toString()); }
        { java.io.File[] all = T.repo(TSRC).listFiles(); StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && T.text(TSRC + nm).contains("// 0.150.0 ") && !in(BASE_149_TESTS, nm) && !java.util.Arrays.asList(NEW_TESTS).contains(nm)) w.append(' ').append(nm); }
          T.eq("every test file with a 0.150.0 line is strip-checked here", "", w.toString()); }
        // (4) FREEZE
        T.ok("night rule 18, rest rule 7 -> 8 (B150SLEEP M1: every stored night and the rest_nights cache worked out again once)", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.150.0 line", !man.contains("android.permission.INTERNET") && !man.contains("0.150.0"));
        { java.io.File as = T.repo(Build149Test.ASSET); T.ok("STAGER2's model file unchanged (484,263 B, SHA-256 6d40e33e...)", as.length() == 484263L && Build149Test.ASSET_SHA.equals(UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(as.toPath())))); }
        // was: { java.io.File[] all = T.repo("app/src/main/assets").listFiles(); int n = all == null ? -1 : all.length; T.ok("assets: only stager2_final.json (" + n + " file(s))", n == 1 && all[0].getName().equals("stager2_final.json")); }      // 0.151.0 LIGHT (was)
        // was: { java.io.File[] all = T.repo("app/src/main/assets").listFiles(); java.util.Set<String> n = new java.util.TreeSet<>(); if (all != null) for (java.io.File x : all) n.add(x.getName()); T.eq("assets: the sleep model 0.151.0's light pages and self-check pack", "[af200.mgpack, af200_ref.tsv, light, stager2_final.json]", n.toString()); }      // 0.151.0 LIGHT: renewed on purpose, one folder and two files added (LIGHT, MGLAB)      // 0.153.0 VERSION (was)
        { java.io.File[] all = T.repo("app/src/main/assets").listFiles(); java.util.Set<String> n = new java.util.TreeSet<>(); if (all != null) for (java.io.File x : all) n.add(x.getName()); T.eq("assets: the sleep model 0.151.0's light pages and self-check pack", "[af200.mgpack, af200_ref.tsv, body, light, stager2_final.json]", n.toString()); }      // 0.151.0 LIGHT: renewed on purpose, one folder and two files added (LIGHT, MGLAB)      // 0.153.0 VERSION: the folder of the 3D page
        // (5) the drops
        T.ok("B1 dropped: no stager2b_a.json asset, no Stager2BNight.java, Stager2.java = git c524abf", !T.repo("app/src/main/assets/stager2b_a.json").exists() && !T.repo(SRC + "Stager2BNight.java").exists()
                && STAGER2_0149.equals(UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + "Stager2.java").toPath()))));
        // was: T.eq("D1 dropped (coordinator: 2 new AF-like on normal records in one half on ALGOAF's sets): EcgR16Analyzer.java = git c524abf (SHA-256), no Beat150Test", ANALYZER_0149, UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + "EcgR16Analyzer.java").toPath())));      // 0.151.0 HRFIX (was)
        T.eq("D1 dropped (coordinator: 2 new AF-like on normal records in one half on ALGOAF's sets): EcgR16Analyzer.java = git c524abf (SHA-256), no Beat150Test", ANALYZER_0149, UpdateCheckTest.sha(UpdateCheckTest.un151(T.text(SRC + "EcgR16Analyzer.java")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.151.0 HRFIX
        T.ok("D1 dropped: no Beat150Test.java", !T.repo(TSRC + "Beat150Test.java").exists());
        // was: T.eq("D2 dropped: Live500.java = git c524abf (SHA-256)", LIVE500_0149, UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + "Live500.java").toPath())));      // 0.155.0 PINS (was)
        T.eq("D2 dropped: Live500.java = git c524abf (SHA-256)", LIVE500_0149, UpdateCheckTest.sha(UpdateCheckTest.un1550(T.text(SRC + "Live500.java")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.155.0 PINS
        for (String f : NEW_TESTS) T.ok("suite " + f + " present", T.repo(TSRC + f).isFile());
        // (6) the analysis tag
        T.ok("analysis tag (ecg-ver) 0.150.0: early-beat typing E1 / E2 and the six-lead QRS edges X1 (new readings carry it; stored reports are not rewritten); still the 0.116.0 HRV method for Baseline",
                // was: "0.150.0".equals(EcgReport.BUILD) && Baseline.atLeast(EcgReport.BUILD, "0.116.0") && Baseline.atLeast(EcgReport.BUILD, "0.149.0"));      // 0.151.0 HRFIX (was)
                "0.151.0".equals(EcgReport.BUILD) && Baseline.atLeast(EcgReport.BUILD, "0.116.0") && Baseline.atLeast(EcgReport.BUILD, "0.149.0"));      // 0.151.0 HRFIX: renewed on purpose: the analysis tag 0.151.0 (heart-rate guards)
        // (7) version
        // was: T.ok("version 0.150.0, code 275, four names", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        { String vn = "", vc = ""; for (String l : bg.split("\n")) { if (l.trim().startsWith("versionName copyH ?")) vn = l; if (l.contains("targetSdk 34; versionCode")) vc = l; }
          // was: T.ok("defaultConfig: the versionName line holds only 0.150.0 and the versionCode line 275", vn.contains("'0.150.0-pro'") && !vn.contains("0.149.0") && vc.trim().endsWith("versionCode 275")); }      // 0.151.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.0 and the versionCode line 276", vn.contains("'0.151.0-pro'") && !vn.contains("0.150.0") && vc.trim().endsWith("versionCode 276")); }      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.1 and the versionCode line 277", vn.contains("'0.151.1-pro'") && !vn.contains("0.151.0") && vc.trim().endsWith("versionCode 277")); }      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          T.ok("defaultConfig: the versionName line holds only 0.155.0 and the versionCode line 282", vn.contains("'0.155.0-pro'") && !vn.contains("0.151.1") && vc.trim().endsWith("versionCode 282")); }      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        String h149 = "// 0.14" + "9.0 (versionCode 274): ";      // (spelt in two parts: Build149Test checks that every test file holding the 0.149.0 tag text is in its tables)
        // was: T.ok("history: the 0.150.0 line first, the 0.149.0 line under it", bg.indexOf("\n// 0.150.0 (versionCode 275): ") > 0 && bg.indexOf("// 0.150.0 (versionCode 275): ") < bg.indexOf(h149)      // 0.151.0 VERSION (was)
        T.ok("history: the 0.150.0 line first, the 0.149.0 line under it", bg.indexOf("\n// 0.150.0 (versionCode 275): ") > 0 && bg.indexOf("// 0.150.0 (versionCode 275): ") < bg.indexOf(h149)      // 0.151.0 VERSION: renewed on purpose
                // was: && bg.indexOf("// 0.150.0 (versionCode 275): ") == bg.indexOf("// 0."));      // 0.151.0 VERSION (was)
                // was: && bg.indexOf("// 0.150.0 (versionCode 275): ") > bg.indexOf("// 0.151.0 (versionCode 276): ") && bg.indexOf("// 0.151.0 (versionCode 276): ") == bg.indexOf("// 0."));      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
                // was: && bg.indexOf("// 0.150.0 (versionCode 275): ") > bg.indexOf("// 0.151.0 (versionCode 276): ") && bg.indexOf("// 0.151.0 (versionCode 276): ") > bg.indexOf("// 0.151.1 (versionCode 277): ") && bg.indexOf("// 0.151.1 (versionCode 277): ") == bg.indexOf("// 0."));      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
                && bg.indexOf("// 0.150.0 (versionCode 275): ") > bg.indexOf("// 0.151.0 (versionCode 276): ") && bg.indexOf("// 0.151.0 (versionCode 276): ") > bg.indexOf("// 0.151.1 (versionCode 277): ") && bg.indexOf("// 0.151.1 (versionCode 277): ") > bg.indexOf("// 0.153.0 (versionCode 279): ") && bg.indexOf("// 0.153.0 (versionCode 279): ") > bg.indexOf("// 0.153.1 (versionCode 280): ") && bg.indexOf("// 0.153.1 (versionCode 280): ") > bg.indexOf("// 0.154.0 (versionCode 281): ") && bg.indexOf("// 0.154.0 (versionCode 281): ") > bg.indexOf("// 0.155.0 (versionCode 282): ") && bg.indexOf("// 0.155.0 (versionCode 282): ") == bg.indexOf("// 0."));      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        // was: String hl = bg.substring(bg.indexOf("// 0.150.0 (versionCode 275): "), bg.indexOf('\n', bg.indexOf("// 0.150.0 (versionCode 275): ")));      // 0.151.0 VERSION (was)
        String hl = bg.substring(bg.indexOf("// 0.150.0 (versionCode 275): "), bg.indexOf('\n', bg.indexOf("// 0.150.0 (versionCode 275): ")));      // 0.151.0 VERSION: renewed on purpose
        for (String w : HISTORY_WORDS) T.ok("history line names: " + w, hl.contains(w));
        System.exit(T.done());
    }
    static final String[] HISTORY_WORDS = { "M1", "night rule 18", "shown as light sleep", "D1", "R1", "R2", "E1", "E2", "X1", "X2", "X5", "U1", "U6", "DROPPED", "B1", "D2", "REVIEW149 NIT-8",
            "FREEZE", "REST_RULE 8", "KNOWN RISKS", "CinC A00085", "afdb 04126_4", "not run on a phone", "+16 ms", "T REFERENCE RANGES", "colour edge at 50", "keep their old colour until they are sent again" };
}
