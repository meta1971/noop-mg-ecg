package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION, FREEZE) NEW. The guards of build 0.148.0 (versionCode 273): (1) un148 unit cases; (2) STRIP-BACK: every file 0.148.0 touches, main and test,
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   with its 0.148.0 lines out (UpdateCheckTest.un148: tagged lines dropped, begin .. end blocks dropped, was-lines restored, FILE VERSION 0.148.0 headers dropped) = git 1ab4e28 (0.147.0)
//   byte for byte (SHA-256); build.gradle without the 0.148.0 history line and with the two version lines put back = 1ab4e28; golden.txt without its recovery.* lines = 1ab4e28 without them
//   (only recovery values move, item D); (3) FILE VERSION 0.148.0 headers on touched and new files; (4) the 0.148.0 lines and the new files send nothing to the strap, write no table, ask no
//   permission; (5) FREEZE: the files that must stay untouched carry no 0.148.0 line, NIGHT_RULE 16 / REST_RULE 6, no INTERNET, every main file pinned, strip-checked or new; (6) per-item
//   source guards (behaviour is in each item's own suite); (7) the version 0.148.0 / 273 and its history line above 0.147.0's. Synthetic data only.
//   + item K (agent TRENDS148, after a3113ec): TrendSeries strip-checked, TrendChange new main, TrendsKTest new suite, the K guard, 'WHAT CHANGED' in the history line.
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) renewed on purpose: the golden.txt check puts the 18 ecg.*.qt.seg lines 0.149.0 Q moves back to their 5916910 lines (WaveBounds149Test.goldenOld) before comparing.
// FILE VERSION 0.148.0 (21 Dec 2026): (L) item L (the Readings library, agent READINGS148, branch b148-L): six more strip-checked main files (LabMark, ReadingsIndex, ReadingsData, ReadingsActivity, ReadingPull, ReadingPdf), two new main files (ReadingsLib, RunsZip), one new suite (ReadingsLibTest), the item letter L and its source guard.
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) renewed on purpose: the every-main-file check also accepts the files 0.149.0 adds (Build149Test.NEW_MAIN).
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)

import java.nio.charset.StandardCharsets;

public final class Build148Test {
    private Build148Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git 1ab4e28 (0.147.0)}: with UpdateCheckTest.un148 applied the file must equal it. */
    static final String[][] BASE_0147 = {
        { "EcgBoard.java", "58d142fd72777ddf5b4b1e9253c5535f8ef0ab0ca575cf17083385f930361785" },
        { "OnePage.java", "c6aaa8d5d3f978ccbf82749743f0ffeeb4dab948bfe4229e5150d016f7e900f5" },      // FIX ROUND S1 (J)
        { "DoctorPage.java", "4aec5056db348c4e5310cfa6b1e14bcb82b628c4fbe5eb75618ccdd885cfa653" },      // FIX ROUND S1 (J)
        { "ProReportMaker.java", "b4fe76cd3115a28a62a4c2a56510129102b1e8f2060e7599a42b5bbe9bebc76e" },      // FIX ROUND S6 (B)
        { "EcgOpinion.java", "5f317ee38f73ce7cc7167c9b408206e645acf3fd8f1862f85eac56ecafda6b9b" },
        { "EcgPage.java", "608095aa22235df451c38aa51737a21fb4323612a461a5734959fbe6f13cc810" },
        { "EcgR16Analyzer.java", "bd300622f2e4fc4de86312771cc9174392789418a8cc5c47a037b44c294fbcfa" },
        { "EcgReport.java", "2d316cf0e81d744c68e102f79cec9bd14abcfa627fd87c9eb3d5f61ee3b9942f" },
        { "Explain.java", "9118e0f2bbba2ba6ccf0b288a5553322ffcfbba510c9fb88d2dd9bd72be3673c" },
        { "ExportCatalog.java", "ed0012806f5d8883205e6c9f9a49936d9b50a9c7d9c2e3451158b56f27b9e806" },
        { "GuidedEcg.java", "3d434dfb3bc58a9cb31927b5784e65c57048f992a9c5a161f183214c463058c9" },
        { "HealthActivity.java", "b62f7e8caa7ca567cde2246542a04596cb681eb4508af95a9a2df448aad28962" },
        { "IrregularWatch.java", "c1fb9c96a4c411e3b03552106b310bed8e015ae697a5d1e98cbf65e032dd5078" },
        { "Labels.java", "c74edb29b5ee5a4898da739101b03083948e70b55fce745bfa892931f27c39e9" },
        { "MainActivity.java", "beb43e4989a2879ecefaf082d09164eab043d3594d4b94e104ec1dd9fbb57c42" },
        { "MetricMeaning.java", "ff2cfd64d441f17dda53686fa3190eed3f676f3a3cfef7d06ff00b39938b4f40" },
        { "ProDetect.java", "afab0c0cf81e7f79d904db5b9d0a78a71ecba39320b54c2681c07a5e9fd3616c" },
        { "ProPdf.java", "d4be1ed34d8f987fe21eb372dc0ec87f97724668fd4743f5df24cd345ec35cca" },
        { "RecoveryV2.java", "1db0006ef4d2ead871a4007ced7ddbb00d36e1643908f46a6d21935fe5784a5c" },
        { "RhythmStatement.java", "31b95d1cb63a3ceaed513940a78dd98f00f532735c4f4c4bbd41758c3040e200" },
        { "RingRules.java", "9b9580dc798186155e66f612388d0e384a2fa1cb40d41a04fb599adc49389780" },
        { "StrapDecode.java", "d2a22bb62889d45cefd7ecbf9cefd53f98da78cd28498b4647c821769ae532da" },
        { "StrapTrust.java", "9c64fde2dab0d75a56fd038843a63882316b3505d3200f0a394724c5c9a3d6b0" },
        { "StrapVerdict.java", "514239106de46a3d2eaefc191e6c890ff3cd29c07b8d5ac0d057555beebd2db6" },
        { "SummaryExport.java", "aa6c2f48a71c56a138e4fdff354e37330f71f01930839125c6be9ccd08a1c216" },
        { "TrendsScreen.java", "7e60c881f634f74619a7c48cddfe62a08eb11704be80a09de0416754a970d78a" },
        { "TrendSeries.java", "f48d61a36f4c6f14e1843ee29999dd94b65c17066a14c7ee398f245cd74699df" },      // K
        { "LabMark.java", "a29414ce60e0c9cc29dc79a8a54e2d8e8eed5b9b2254dfa10a32adeb6a0c569e" },      // 0.148.0 L: the Readings library (his test mark in whyNotes)
        { "ReadingsIndex.java", "e74413bdefeba80e0b246e56c728f51c417f1f3ab5e221753a30012c83982c48" },      // 0.148.0 L
        { "ReadingsData.java", "caf6b60a943593c151bbfa4f77c89ab11b1fbaed6a8233684b3369b006e912a7" },      // 0.148.0 L
        { "ReadingsActivity.java", "9023f54c0a733361f39f2b6c7262899191a1f3b7634d47d3b4d564b920a6a97f" },      // 0.148.0 L
        { "ReadingPull.java", "c8df2df190b69afdd86bb8a84d547f049031d22e69a85d98acc27d2453720da6" },      // 0.148.0 L
        { "ReadingPdf.java", "661e01b4559e66e05ff4c96720a4d5955b7677b451e23a2d5bd60c03a22b5e9c" },      // 0.148.0 L
    };
    static final String[][] BASE_0147_TESTS = {
        { "Build144Test.java", "2b7560387da66ceb16087819700c47de011a779329f74e628ce418931d53a2c8" },
        { "Build145Test.java", "de6f76fd34c815483029acb1466bb91e1225cbb3fa90d36bf3322612f86b9122" },
        { "Build1461Test.java", "be42ff8231193229f044b81e2324350f274de4fdd95ea531b9bac1977619213a" },
        { "Build146Test.java", "51b4fb6cf0bf5fd92417c9df1649fae48aa2fc6bbe75f80b2f47a7142effc42e" },
        { "Build147Test.java", "6644b2034d85fb7dd4cadc66a95dae352335f810a3c25b29abae73210bfa1713" },
        { "Fix147BTest.java", "9a971468712e637cd59ec1ffd272d9c0a2b580401893333a835995f6dd65f030" },
        { "GoldenTest.java", "913485dfc4786d253376316db0089a6b53d78fc7e21c9f43634547f4eee3b154" },
        { "GuidedEcgTest.java", "1e78dca0c8b1532e3bdd574b0b4cfb2c4389d39ab63e782452864b16f400f818" },
        { "H10FreezeTest.java", "a1114134979ffc28018af31bd4f25f58241f0f964d1e348acbfd6a0bad6ae4e1" },
        { "Merge147Test.java", "eb54de59ca671833e006df408e93a6baf15528ec6c8d26595a1ea9ee945404c1" },
        { "Owed147EcgTest.java", "339f45d0e4f9f9222da09d9ed7a256ae8a2d0af0eda52b025ce52357923b9155" },
        { "Owed147ExportTest.java", "06a1da76e1c4b1914b4090075c6fb2343c290856d984afe15fe5deb539033457" },
        { "Pin166Test.java", "b39d2495e0319537400de384e4a5882989e65dd780404e25bd8bb901cd7b6cd8" },
        { "UpdateCheckTest.java", "8cbf9350ad419a47fcb4a21f694a94f0e61b6f3e66606084ca13be39adf7edde" },
    };
    /** Main files 0.148.0 adds. */
    static final String[] NEW_MAIN = { "StrapWords.java", "EarlyType.java", "PubSqi.java", "R6Early.java", "HrvBalance.java", "MorningFeel.java", "TrendChange.java", "ReadingsLib.java", "RunsZip.java" };      // C, J, I, H, D, E, K, L, L (G adds no main file)
    /** Test files 0.148.0 adds (Build148Util is a helper, not a suite). */
    static final String[] NEW_TESTS = { "Build148Test.java", "Build148Util.java", "VerdictHr148Test.java", "OptTier148Test.java", "StrapWordsTest.java", "QtBand148Test.java", "EarlyTypeTest.java",
            "PubSqiTest.java", "R6EarlyTest.java", "IrwConfirm148Test.java", "HrvBalanceTest.java", "MorningFeelTest.java", "TrendsKTest.java", "ReadingsLibTest.java" };
    /** The item letters 0.148.0 uses (plus VERSION for the test chain). */
    static final String ITEMS = "BACFJIHGDEKL";      // + K (agent TRENDS148) and L (agent READINGS148), merged
    static final String GRADLE_0147 = "b8904819aec2516d372dd252cc4d337067527271a40d6ac890475677af060fb4", GOLDEN_NOREC = "4ed81c92dd201e61e1d9d093be25f3a53926823bf623e4e039d2d0298d335157";
    static final int GOLDEN_REC_LINES = 291;
    /** No 0.148.0 line (and no new main file) may hold these: a strap write, a BLE call, a table write, a restart, a permission. */
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "send(0x", "execSQL", "insert(", "insertWith", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT",
            "BluetoothGatt", "BluetoothAdapter", "android.permission", "SendGate.", "Protocol.", "putBlob", ".update(" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static String noComments(String t) { return t.replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", ""); }
    /** The code of every 0.148.0 line of a file (tagged lines and block lines; not the was-lines, not the headers), the tag comment and comment lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.148.0")) continue;
            if (l.matches("\\s*// 0\\.148\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.148\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.148\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.148.0 ")) { String c = l; int k = c.indexOf("      // 0.148.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return noComments(b.toString());
    }
    static boolean in(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return true; return false; }

    public static void main(String[] a) throws Exception {
        T.suite("Build148Test");
        // (1) un148
        T.eq("un148: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un148("a\nb\n"));
        T.eq("un148: drops a tagged line and a FILE VERSION 0.148.0 header", "a\nc\n", UpdateCheckTest.un148("a\nb  // 0.148.0 X\n// FILE VERSION 0.148.0 (x)\nc\n"));
        T.eq("un148: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.147.0 Y: note\ny",
            UpdateCheckTest.un148("x\n    // was: orig();      // 0.147.0 Y: note      // 0.148.0 B (was)\n    neu();      // 0.148.0 B\ny"));
        T.eq("un148: drops a begin .. end block", "a\nz", UpdateCheckTest.un148("a\n    // 0.148.0 J begin\n    int k;\n    // 0.148.0 J end\nz"));
        T.eq("un148: a 0.147.0 tag is left alone (un147 takes it after)", "a // 0.147.0 X", UpdateCheckTest.un148("a // 0.147.0 X"));
        T.eq("un147 calls un148 first", "a", UpdateCheckTest.un147("a\nb      // 0.148.0 X"));
        T.eq("un144 (and so every older chain) takes the 0.148.0 lines out too", "a", UpdateCheckTest.un144("a\nb      // 0.148.0 X"));
        // (2) strip-back
        for (String[] f : BASE_0147) T.eq(f[0] + " without the 0.148.0 edits = git 1ab4e28 (SHA-256)", f[1], sha(UpdateCheckTest.un148(T.text(SRC + f[0]))));
        for (String[] f : BASE_0147_TESTS) T.eq("test " + f[0] + " without the 0.148.0 edits = git 1ab4e28 (SHA-256)", f[1], sha(UpdateCheckTest.un148(T.text(TSRC + f[0]))));
        String bg = T.text("app/build.gradle");
        // was: { StringBuilder g = new StringBuilder(); for (String l : bg.split("\n", -1)) { if (l.startsWith("// 0.148.0 (versionCode 273): ")) continue; g.append(g.length() > 0 || l.length() > 0 ? "" : "").append(l).append('\n'); }      // 0.149.0 VERSION (was)
        // was: { StringBuilder g = new StringBuilder(); for (String l : bg.split("\n", -1)) { if (l.startsWith("// 0.148.0 (versionCode 273): ") || l.startsWith("// 0.149.0 (versionCode 274): ")) continue; g.append(g.length() > 0 || l.length() > 0 ? "" : "").append(l).append('\n'); }      // 0.149.0 VERSION: renewed on purpose: the 0.149.0 history line is left out too      // 0.150.0 VERSION (was)
        // was: { StringBuilder g = new StringBuilder(); for (String l : bg.split("\n", -1)) { if (l.startsWith("// 0.148.0 (versionCode 273): ") || l.startsWith("// 0.149.0 (versionCode 274): ") || l.startsWith("// 0.150.0 (versionCode 275): ")) continue; g.append(g.length() > 0 || l.length() > 0 ? "" : "").append(l).append('\n'); }      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION (was)
        // was: { StringBuilder g = new StringBuilder(); for (String l : bg.split("\n", -1)) { if (l.startsWith("// 0.148.0 (versionCode 273): ") || l.startsWith("// 0.149.0 (versionCode 274): ") || l.startsWith("// 0.150.0 (versionCode 275): ") || l.startsWith("// 0.151.0 (versionCode 276): ")) continue; g.append(g.length() > 0 || l.length() > 0 ? "" : "").append(l).append('\n'); }      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: { StringBuilder g = new StringBuilder(); for (String l : bg.split("\n", -1)) { if (l.startsWith("// 0.148.0 (versionCode 273): ") || l.startsWith("// 0.149.0 (versionCode 274): ") || l.startsWith("// 0.150.0 (versionCode 275): ") || l.startsWith("// 0.151.0 (versionCode 276): ") || l.startsWith("// 0.151.1 (versionCode 277): ")) continue; g.append(g.length() > 0 || l.length() > 0 ? "" : "").append(l).append('\n'); }      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        { StringBuilder g = new StringBuilder(); for (String l : bg.split("\n", -1)) { if (l.startsWith("// 0.148.0 (versionCode 273): ") || l.startsWith("// 0.149.0 (versionCode 274): ") || l.startsWith("// 0.150.0 (versionCode 275): ") || l.startsWith("// 0.151.0 (versionCode 276): ") || l.startsWith("// 0.151.1 (versionCode 277): ") || l.startsWith("// 0.153.0 (versionCode 279): ") || l.startsWith("// 0.153.1 (versionCode 280): ") || l.startsWith("// 0.154.0 (versionCode 281): ") || l.startsWith("// 0.155.0 (versionCode 282): ")) continue; g.append(g.length() > 0 || l.length() > 0 ? "" : "").append(l).append('\n'); }      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          // was: String g0 = g.substring(0, g.length() - 1).replace("targetSdk 34; versionCode 273", "targetSdk 34; versionCode 272").replace("'0.148.0-pro", "'0.147.0-pro");      // 0.149.0 VERSION (was)
          // was: String g0 = g.substring(0, g.length() - 1).replace("targetSdk 34; versionCode 274", "targetSdk 34; versionCode 272").replace("'0.149.0-pro", "'0.147.0-pro");      // 0.149.0 VERSION: renewed on purpose: the 0.149.0 version lines put back to 0.147.0 / 272      // 0.150.0 VERSION (was)
          // was: String g0 = g.substring(0, g.length() - 1).replace("targetSdk 34; versionCode 275", "targetSdk 34; versionCode 272").replace("'0.150.0-pro", "'0.147.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.147.0 / 272      // 0.151.0 VERSION (was)
          // was: String g0 = g.substring(0, g.length() - 1).replace("targetSdk 34; versionCode 276", "targetSdk 34; versionCode 272").replace("'0.151.0-pro", "'0.147.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.147.0 / 272      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: String g0 = g.substring(0, g.length() - 1).replace("targetSdk 34; versionCode 277", "targetSdk 34; versionCode 272").replace("'0.151.1-pro", "'0.147.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.147.0 / 272      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          String g0 = g.substring(0, g.length() - 1).replace("targetSdk 34; versionCode 282", "targetSdk 34; versionCode 272").replace("'0.155.0-pro", "'0.147.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.147.0 / 272      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          T.eq("build.gradle without the 0.148.0 history line, the version lines put back = git 1ab4e28", GRADLE_0147, sha(g0)); }
        // was: { String gt = T.text(TSRC + "golden.txt"); StringBuilder nr = new StringBuilder(); int rec = 0; for (String l : gt.split("\n", -1)) { if (l.startsWith("recovery.")) { rec++; continue; } nr.append(l).append('\n'); }      // 0.149.0 Q (was)
        // was: { String gt = T.text(TSRC + "golden.txt"); StringBuilder nr = new StringBuilder(); int rec = 0; for (String l : gt.split("\n", -1)) { if (l.startsWith("recovery.")) { rec++; continue; } nr.append(WaveBounds149Test.goldenOld(l)).append('\n'); }      // 0.149.0 Q: renewed on purpose: the 18 ecg.*.qt.seg lines 0.149.0 Q moves (P onset, PR, TP segment) are put back to their 5916910 lines first, so every other line still has to be the 1ab4e28 one      // 0.155.0 PINS (was)
        { String gt = UpdateCheckTest.golden155(T.text(TSRC + "golden.txt")); StringBuilder nr = new StringBuilder(); int rec = 0; for (String l : gt.split("\n", -1)) { if (l.startsWith("recovery.")) { rec++; continue; } nr.append(WaveBounds149Test.goldenOld(l)).append('\n'); }      // 0.149.0 Q: renewed on purpose: the 18 ecg.*.qt.seg lines 0.149.0 Q moves (P onset, PR, TP segment) are put back to their 5916910 lines first, so every other line still has to be the 1ab4e28 one      // 0.155.0 PINS
          T.eq("golden.txt without its recovery.* lines = git 1ab4e28 without them (only recovery values move, item D)", GOLDEN_NOREC, sha(nr.substring(0, nr.length() - 1)));
          T.eq("golden.txt keeps its 291 recovery.* lines (no key added or lost)", GOLDEN_REC_LINES, rec); }
        // (3) headers
        for (String[] f : BASE_0147) T.ok(f[0] + ": FILE VERSION 0.148.0 header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.148.0 (21 Dec 2026): ("));
        for (String[] f : BASE_0147_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.148.0 header", ("\n" + T.text(TSRC + f[0])).contains("\n// FILE VERSION 0.148.0 (21 Dec 2026): ("));
        for (String f : NEW_MAIN) T.ok(f + ": new, FILE VERSION 0.148.0 header first", T.text(SRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.148.0 (21 Dec 2026): "));
        for (String f : NEW_TESTS) T.ok("test " + f + ": new, FILE VERSION 0.148.0 header first", T.text(TSRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.148.0 (21 Dec 2026): "));
        // every 0.148.0 tag names an item of this build
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.148\\.0 ([A-Z0-9]+)"); StringBuilder bad = new StringBuilder();
          for (String[] f : BASE_0147) { java.util.regex.Matcher m = p.matcher(T.text(SRC + f[0])); while (m.find()) { String t = m.group(1); if (!(t.length() == 1 && ITEMS.contains(t)) && !t.equals("VERSION")) bad.append(' ').append(f[0]).append(':').append(t); } }
          T.eq("every 0.148.0 tag is one of the items " + ITEMS + " (or VERSION)", "", bad.toString()); }
        // (4) deny-lists
        for (String[] f : BASE_0147) { String code = tagged(T.text(SRC + f[0])); T.ok(f[0] + ": carries 0.148.0 code", !code.trim().isEmpty()); for (String d : DENY) T.ok(f[0] + ": no 0.148.0 line holds '" + d + "'", !code.contains(d)); }
        for (String f : NEW_MAIN) { String code = noComments(T.text(SRC + f)); for (String d : DENY) T.ok(f + ": holds no '" + d + "'", !code.contains(d)); }
        // (5) FREEZE
        for (String f : Build147Test.UNTOUCHED) T.ok(f + ": untouched by 0.148.0 (no 0.148.0 line)", !T.text(SRC + f).contains("0.148.0"));
        for (String f : new String[] { "SleepStagerV3.java", "NightHrvCheck.java", "RingDetail.java", "SleepArch.java", "Baseline.java", "UsualRule.java", "TodayModel.java", "RhythmData.java", "AlertEngine.java" }) {
            java.io.File x = T.repo(SRC + f); T.ok(f + ": no 0.148.0 line (night values, usual ranges, ring tiers)", !x.isFile() || !T.text(SRC + f).contains("0.148.0")); }
        // was: T.ok("FREEZE: NIGHT_RULE 16, REST_RULE 6", DayLog.NIGHT_RULE == 16 && RhythmData.REST_RULE == 6);      // 0.149.0 R (was)
        T.ok("FREEZE (0.148.0) then night rule 17 (0.149.0 R), night rule 18 (0.150.0 M1): NIGHT_RULE 18, REST_RULE 8", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.ok("FREEZE (0.148.0) then night rule 17 (0.149.0 R): NIGHT_RULE 17, REST_RULE 7", DayLog.NIGHT_RULE == 17 && RhythmData.REST_RULE == 7);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.148.0 line", !man.contains("android.permission.INTERNET") && !man.contains("0.148.0"));
        { java.io.File[] all = T.repo(SRC).listFiles(); int n = 0, miss = 0; StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) if (x.getName().endsWith(".java")) { n++; String nm = x.getName();
              // was: boolean ok = Build147Test.pin166(SRC + nm) != null || java.util.Arrays.asList(Build147Test.NEW_MAIN).contains(nm) || java.util.Arrays.asList(NEW_MAIN).contains(nm) || in(BASE_0147, nm);      // 0.149.0 VERSION (was)
              boolean ok = Build147Test.pin166(SRC + nm) != null || java.util.Arrays.asList(Build147Test.NEW_MAIN).contains(nm) || java.util.Arrays.asList(NEW_MAIN).contains(nm) || in(BASE_0147, nm) || java.util.Arrays.asList(Build149Test.NEW_MAIN).contains(nm);      // 0.149.0 VERSION
              for (String[] b : Build147Test.BASE_01461) ok |= b[0].equals(nm);
              ok |= Build147Test.new151(nm);      // 0.151.0 CHEST: renewed on purpose: files new in 0.151.0
              if (!ok) { miss++; w.append(' ').append(nm); } }
          T.ok("every main .java file (" + n + ") is pinned at 166f58f, strip-checked (0.147.0 or 0.148.0) or new;" + (miss == 0 ? " none left" : " not covered:" + w), n > 400 && miss == 0); }
        { java.io.File[] all = T.repo(SRC).listFiles(); StringBuilder w = new StringBuilder();      // a main file with a 0.148.0 line must be in BASE_0147 (strip-checked here) or new
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && T.text(SRC + nm).contains("// 0.148.0 ") && !in(BASE_0147, nm) && !java.util.Arrays.asList(NEW_MAIN).contains(nm)) w.append(' ').append(nm); }
          T.eq("every main file with a 0.148.0 line is strip-checked here", "", w.toString()); }
        // (6) items
        items();
        // (7) version
        // was: T.ok("version 0.148.0, code 273, four names", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-H'"));      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274, four names", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        { String vn = "", vc = ""; for (String l : bg.split("\n")) { if (l.trim().startsWith("versionName copyH ?")) vn = l; if (l.contains("targetSdk 34; versionCode")) vc = l; }
          // was: T.ok("defaultConfig: the versionName line holds only 0.148.0 and the versionCode line 273", vn.contains("'0.148.0-pro'") && !vn.contains("0.147.0") && vc.trim().endsWith("versionCode 273")); }      // 0.149.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.149.0 and the versionCode line 274", vn.contains("'0.149.0-pro'") && !vn.contains("0.148.0") && vc.trim().endsWith("versionCode 274")); }      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.150.0 and the versionCode line 275", vn.contains("'0.150.0-pro'") && !vn.contains("0.149.0") && vc.trim().endsWith("versionCode 275")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.0 and the versionCode line 276", vn.contains("'0.151.0-pro'") && !vn.contains("0.150.0") && vc.trim().endsWith("versionCode 276")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.1 and the versionCode line 277", vn.contains("'0.151.1-pro'") && !vn.contains("0.151.0") && vc.trim().endsWith("versionCode 277")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          T.ok("defaultConfig: the versionName line holds only 0.155.0 and the versionCode line 282", vn.contains("'0.155.0-pro'") && !vn.contains("0.151.1") && vc.trim().endsWith("versionCode 282")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        T.ok("history: the 0.148.0 line first, the 0.147.0 line under it", bg.indexOf("\n// 0.148.0 (versionCode 273): ") > 0 && bg.indexOf("// 0.148.0 (versionCode 273): ") < bg.indexOf("// 0.147.0 (versionCode 272): "));
        String hl = bg.substring(bg.indexOf("// 0.148.0 (versionCode 273): "), bg.indexOf('\n', bg.indexOf("// 0.148.0 (versionCode 273): ")));
        for (String w : new String[] { "byte 27", "optical tier", "IFU rev 7", "QTc red edge", "Early beats", "signal-quality", "R6_EARLY", "Irregular Watch", "Recovery v2.1", "morning feel", "WHAT CHANGED", "FREEZE", "KNOWN RISKS" })
            T.ok("history line names: " + w, hl.contains(w));
        System.exit(T.done());
    }

    /** Per-item source guards (the behaviour is tested in each item's own suite). */
    static void items() throws Exception {
        String ma = T.text(SRC + "MainActivity.java");
        T.ok("B: the HR band from byte 27 on the screen, the log and new rows; history rows shown re-derived", ma.contains("int hrShown = StrapVerdict.categoryHr148(ecgStrapHr, ecgStrapLiveHr);") && ma.contains("strapCategory(result, StrapVerdict.categoryHr148(hr, liveHr))") && ma.contains("static String historyCategory148("));
        T.ok("A: optical tier constants and the median / b22 tiers", StrapDecode.OPT_HR_CV == 0.25 && StrapDecode.OPT_HOW_STRAP_HR == 2 && T.text(SRC + "StrapDecode.java").contains("w.optHow = OPT_HOW_MEDIAN; w.optKept = nk;"));
        T.ok("C: StrapWords labels, keys unchanged", StrapWords.label(4, 120).equals("Possible AFib, high heart rate") && StrapVerdict.category(4, 120).equals("AFib with high heart rate") && MainActivity.strapCategory(5, 120).equals("High heart rate (no AFib)"));
        T.ok("F: QTc band 25 ms, QT-lag note, PAT foot", MetricMeaning.QTC_BAND == 25 && MetricMeaning.qtcFor(false).redHigh == 475 && EcgOpinion.QT_LAG_BPM == 10 && T.text(SRC + "ProPdf.java").contains("not a blood-pressure measurement"));
        T.ok("J: EarlyType rules and the word gate", EarlyType.CQ_LOWER == 0.6 && EarlyType.RS_LOWER == 0.5 && EarlyType.MIN_TEMPLATE == 8 && T.text(SRC + "EcgReport.java").contains("d = earlyGate148(r, d);"));
        T.ok("I: the Research-fold row", T.text(SRC + "EcgReport.java").contains("row(\"Published signal-quality indices\", q148)") && PubSqi.CUT_HR == 0.58 && PubSqi.CUT_QT == 0.96);
        T.ok("H: research line only, never shown", ma.contains("String r6 = R6Early.line(R6Early.of(strip, r.inverted), ecgStrapResult); if (r6 != null) logRaw(r6);") && !T.text(SRC + "EcgReport.java").contains("R6Early") && !T.text(SRC + "EcgPage.java").contains("R6Early"));
        T.ok("G: cap 150, awake default on, confirmation from stored windows", IrregularWatch.MAX_REST_HR == 150 && IrregularWatch.CONFIRM_MIN == 2 && T.text(SRC + "IrregularWatch.java").contains("awakeToo = p.getBoolean(\"awakeToo\", true);"));
        T.ok("D: Recovery v2.1 (VERSION 2, 0.6 / 0.4), RingRules v2.1, the Trends card", RecoveryV2.VERSION == 2 && RecoveryV2.HRV_NIGHT_SHARE == 0.6 && T.text(SRC + "RingRules.java").contains("recoveryV1 ? \"v1\" : \"v2.1\"") && T.text(SRC + "TrendsScreen.java").contains("HRV BALANCE (7 NIGHTS)"));
        T.ok("E: the morning feel rows (events kind 'feel'), export and cards", "feel".equals(MorningFeel.KIND) && T.text(SRC + "SummaryExport.java").contains("sink.put(\"mg_feel.csv\"") && T.text(SRC + "HealthActivity.java").contains("feelCard148()"));
        T.ok("K: TrendChange cut 2 (ECG 2.3), 7 / 30 / 60 days, WHAT CHANGED on the Trends screen, the Early beats series", TrendChange.Z == 2.0 && TrendChange.Z_ECG == 2.3 && TrendChange.SHORT_DAYS == 7 && TrendChange.SHORT_BASE_DAYS == 30 && TrendChange.LONG_BASE_DAYS == 60
                && T.text(SRC + "TrendsScreen.java").contains("try { fillChanged148(a, kBox148, all); }") && T.text(SRC + "TrendSeries.java").contains("{ \"Early beats\", \"per min\", 1, 0xFFFF8FB1, 0, 1.2, 0.5 }"));
        T.ok("L: the test mark through LabMark.whyNotes, the library fill before stamp(), the session cards and the zips (no serial frames)", T.text(SRC + "LabMark.java").contains("ReadingsLib.userTest(notes) ? ReadingsLib.TEST_WHY") && T.text(SRC + "ReadingsData.java").contains("ReadingsLib.fill(it, h, nt,") && T.text(SRC + "ReadingsActivity.java").contains("sessionCard148(") && !ReadingsLib.keepMember("unknown_frames_20261221.hex") && "user_test".equals(ReadingsLib.TEST_NOTE));      // 0.148.0 L
        for (String s : new String[] { "VerdictHr148Test", "OptTier148Test", "StrapWordsTest", "QtBand148Test", "EarlyTypeTest", "PubSqiTest", "R6EarlyTest", "IrwConfirm148Test", "HrvBalanceTest", "MorningFeelTest", "TrendsKTest", "ReadingsLibTest" })
            T.ok("item suite present: " + s, T.repo(TSRC + s + ".java").isFile());
    }
}
