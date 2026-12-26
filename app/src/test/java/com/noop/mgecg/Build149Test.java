package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION, FREEZE) NEW. The guards of build 0.149.0 (versionCode 274) = 0.148.0 with its fix round (b148 5916910) + S (STAGER2 on nights without the chest
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) night_golden.txt is read with its 11 moved lines (the shown skin range) put back first (NightGoldenTest.before1511), renewed on purpose.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   strap), O (the sleep-onset frame), R (night rule 17), U (user text), D (comments only) and the version: (1) un149 unit cases; (2) STRIP-BACK: every file 0.149.0 touches, main and test, with its
//   0.149.0 lines out (UpdateCheckTest.un149: tagged lines dropped, begin .. end blocks dropped, was-lines restored, FILE VERSION 0.149.0 headers dropped) = git 5916910 byte for byte (SHA-256);
//   build.gradle without the 0.149.0 history line and with the two version lines put back = 5916910; night_golden.txt without its two onset keys per dump and with rule 16 = 5916910; golden.txt
//   unchanged; (3) FILE VERSION 0.149.0 headers; (4) every 0.149.0 tag names an item; the 0.149.0 lines and the new files send nothing to the strap, use no network, write no table, ask no permission;
//   (5) FREEZE: NIGHT_RULE 17 / REST_RULE 6, no INTERNET, the frozen files other than DayLog / SleepNight / R18Codec carry no 0.149.0 line, R18Codec's and EcgWhoopSpec's 0.149.0 lines are comments,
//   no ECG analysis file touched, every main file pinned / strip-checked / new; (6) items: S the model file (size, SHA-256), the fallback to V3 exactly as before (no model, a bad file, a night without
//   the inputs, an H10 night), a STAGER2 night's result on V3's grid; O the onset rule on synthetic nights (walk-back stops at the first failing epoch, never before bed, no change under 0.60, no change
//   when the night starts in SLEEP, undone on every call, WASO / woke / vitals unchanged); R the rule; U the texts; D comments only; (7) the version 0.149.0 / 274 and its history line. Synthetic data only.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (the rule checks, night_golden.txt read with rule 18 / 8, itemR reads the rule-17 line through UpdateCheckTest.un150), the S/H stage check reads STAGER2's labels from the frame's first sleep on (the sleep-start credit is light), and Trends' one-rule note is night rule 18's (TrendChange.RULE18_NOTE).
// FILE VERSION 0.150.0 (22 Dec 2026): (U3) renewed on purpose: itemU's word-for-word user line is the 0.150.0 text (the hybrid as shown, REVIEW149 SHOULD-3); every other check unchanged.      // (after the earlier header: the file starts with its own)
// FILE VERSION 0.150.0 (22 Dec 2026): (V) renewed on purpose: the analysis tag EcgReport.BUILD is 0.150.0 (INTEGRATE150: early-beat typing E1 / E2, six-lead QRS edges X1).
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Build149Test {
    private Build149Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git 5916910 (0.148.0 final)}: with UpdateCheckTest.un149 applied the file must equal it. */
    static final String[][] BASE_148 = {
        // TABLE MAIN
        { "BpCapture.java", "b78a9b6580f2b7d10816ed7254c2b88b52fc85c26075e2868dbfa6518ed1c62a" },
        { "DayLog.java", "ca173ab42287a80af08d7b852c946cf1ea20728132bf5374730fb53b903c7ac5" },
        { "DoctorPage.java", "c6a880e36ab4c61e3549a34dec161f9fb330f5a28a6b9278e99c5f98ee487907" },
        { "EcgOpinion.java", "68dbca4fff27e7eef5b79f17992806e332c998bab87aa0cd9051edbafdb6d580" },
        { "EcgR16Analyzer.java", "2b662af32dc5bff7cbeb18cfef9295340346b76f9c7d90bdb63e9f2ccd9a820a" },
        { "EcgReport.java", "5489f33f22fb03ecd09f21228889a8fc5438d84e3eb6e449789efbdcfae212ea" },
        { "EcgSegments.java", "cf8d939df3dc3a936ba3d17fb38eebd0bd375233338d27e3f85369d0a51e156d" },
        { "EcgWhoopSpec.java", "2d467c661a55bf07dbbd121315fb32e0a34183ad425ef358870a96ace226b120" },
        { "Explain.java", "6b98baa02abc005cd048b03a728d41ff228ecbe04700fb1787dd3ea1aa241e4d" },
        { "HealthActivity.java", "d340eb8b71a8bf9370e383c6f2c1fc811cdbe504cf06525e733a512f2ab043e0" },
        { "HealthModel.java", "d00b0731e7b3a4be0477591e233aaef6a8e9959a9fc59cf9afc32df46fd9be03" },
        { "MainActivity.java", "6c7e5e27639a1ea3699cb01a31af0d6ef117c3128d6dc730ef470bd2cae58822" },
        { "MetricMeaning.java", "ab5ac04749cb47111812b757afed021c05c1b263a06e7b9cf7823e55f86e44ff" },
        { "OnePage.java", "6cb383dc41dd82a7eebc437520d0789577a3ec570ae24224a6b703c1fce95dd0" },
        { "ProDetect.java", "12a9d814603673324580f350ed0fa304e2ac2284fa68f9ca85f3a5201a4ffb59" },
        { "ProPdf.java", "2057a5ac9dc2390fabb1e04cf5daf9a7b79825f9516701d2866a7b9dfe74221a" },
        { "ProReportMaker.java", "173cd388f089924805751da800d506675d0f6c0a2936d15d2a07769adf3f1273" },
        { "ProcExit.java", "ce70349b0291481dd7102e44fe68bf7c4c869ea251e2152758350fe1b41a0b06" },
        { "R18Codec.java", "bb826c9e3be1b5d8528563524db8555ed15c445d7251a4a548481d8d4ceffb9b" },
        { "RhythmData.java", "9236d673eab1a9a3973de9b895562020b0ef5c495bdd005873247d396f04e6c8" },
        { "RhythmStatement.java", "e4670dafffe36ae80d2a75be4c4b41f8995c7c697314ef0b35419ea8f0365420" },
        { "SelfTest.java", "368fa1d3a3a164259d220bd738350f8db9c52d151a36719c0bd2d80130ce7242" },
        { "SelfTestLogic.java", "dd6bb1ae163c3fd24a6212e432c07363daf6205113a85165b70ef5893bcda3e1" },
        { "SleepNight.java", "ccc4163a78e12c33e876b0e71126ebc0e581512422ba37540907482bb12064d9" },
        { "SummaryExport.java", "97b8edb6ebc9a8b44f5fe26d38f01df5fa181b610d5dc1a8c5cbdf32da28b347" },
        { "TrendChange.java", "1d964c616b789c468f361b6df8ac9c153ec388c09058c21621682a02263dd405" },
        { "W1Port.java", "82172c804e30018b0ef621df9b2a4c8c52065cd225589f04cd0c527070293705" },
    };
    static final String[][] BASE_148_TESTS = {
        // TABLE TESTS
        { "Build144Test.java", "4ec640e350963d8c65bf013a0cabe97dbba7cd7102ff3481c3ec0a147714d29f" },
        { "Build145Test.java", "ef8b2d99c51c51051ba6d5afdceffac6ad4a438f3865922164716251cea8ddc9" },
        { "Build1461Test.java", "aa14e52932209de4a68265acb4b881876cd3b7bf6e329e341637b80d6fbacc38" },
        { "Build146Test.java", "0d57f0ed1980b7fbaa0d277c1a0d0c9620c2b31a010b6e86e8c6bb7e904ce2ab" },
        { "Build147Test.java", "72ee0a31e3ce2d2a7aa062006e117d920e8b9cb2797b8ff6bd70b7e355b63853" },
        { "Build148Test.java", "1ac4bd81d42fc6befbe2bda9c0bd436222acbc52c66cbfd8e14496ccae03248b" },
        { "Fix147BTest.java", "ad2121c925ab8a77f8bbdb8db79fbe23cea05972ed129253d3472d540398175a" },
        { "GoldenTest.java", "7fe4c576b6ce07ec8da7f9fbe2b1da1f4714e53e7db7a006e7ba7abc159a05c6" },
        { "H10FreezeTest.java", "443ab9b61776262e3d2e15ca7f3ec11a711956c28b0559b2369d07c4c3c8e07a" },
        { "IrwConfirm148Test.java", "898b565c5734ada891cabf18d9b2ba3fd79668752b169dae560706c9e617c7c9" },
        { "Merge147Test.java", "df0f90628d203d099d5c308ee0b1d72f7bd3a62306b6e5953aa02bb034f20f4a" },
        { "NightBreathFuseTest.java", "dea0ac17edb3d62d1da060a0f4650d79b73e2d0da157118e593649f7766bb3bd" },
        { "NightGoldenTest.java", "8dc0cde78ef7fa02adeba3f5d1ccba212281e8e84d4b761aab2005283cd3e89b" },
        { "NightRule16Test.java", "82a603977d19a2b3f694550ce0583594ddb3385398b69da07faa776f4e6a6500" },
        { "OptTier148Test.java", "57d954bd6f4edc5964a6f70a26b46a642c7aa606dcc1a955fca8083c131f9590" },
        { "Pin166Test.java", "56ed506a642085fc36aab0bc5d71c73f08b780ee6c1bf6d483bbe72057127a2d" },
        { "QtBand148Test.java", "372e7b1100cf706330757eb0bb90c74c723656a30d75644ad4ff9ea9ad26f9ca" },
        { "Report147Test.java", "2fbe53f554383bd49e1e04e79370809bf85d0802e8179e5dec179fc707355b90" },
        { "SleepArchTest.java", "f7be455766e936c27a27527c62a8c03915a3c8123a3235b45e7a4691118b6f53" },
        { "SleepNightSplitTest.java", "98d6a58f3cd60aba077070f72e432f0310d7f509ffbaa41a1bc7c898d6e65270" },
        { "SleepPolishTest.java", "4c3c444adf169ba761628e0b94131e715390cbe37664b2ebb12e70a2e9980d7c" },
        { "UpdateCheckTest.java", "5b5d288ef69c89fe0b2780fd877a9f52bea30368fc9ab9ea736abadc2ee91f5b" },
    };
    /** Main files 0.149.0 adds. */
    static final String[] NEW_MAIN = { "Stager2.java", "Stager2Night.java" };      // S, S
    /** Test files 0.149.0 adds. */
    static final String[] NEW_TESTS = { "Build149Test.java", "OpeningTest.java", "X149Test.java", "P149Test.java", "WaveBounds149Test.java" };      // + W (BUILDER149W), X and P (BUILDER148), Q (BUILDER149Q)
    /** The item letters 0.149.0 uses (plus VERSION for the test chain). */
    static final String ITEMS = "SORUDWXPQ";      // + W (the opening screen, BUILDER149W), X (self-test / logs) and P (ECG report page, Pro PDF pulse timing), BUILDER148; Q (ECG wave boundaries + QT wording, BUILDER149Q)
    static final String GRADLE_0148 = "01fe10a4ff168f932fcceeabe5d77ca140196f20d8a8b2cc208748a8ce4d2d8d", GOLDEN_0149 = "dbf2dc0d6f8d521506a71d267c9601d7418310b85fa76c9564133d90ab566395",
            GOLDEN_0148_NOSEG = "bf97b75b26660c6abc1cee1375226acd8bedb3e28daedcd2e2e59a1d1afeda5c",
            NIGHT_GOLDEN_0148 = "2bdd67827b16f7fac23d4f729e13a7888c3f7e1804787a1d5e6c6b192ca13e95";
    static final String ASSET = "app/src/main/assets/stager2_final.json", ASSET_SHA = "6d40e33e44a05e2d4dda994fbe4ac531032e95431c737d0470e02588bd3ebc93";
    /** No 0.149.0 line (and no new main file) may hold these: a strap write, a BLE call, a destructive opcode, a table write, a restart, a permission, the network. */
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "send(0x", "execSQL", "insert(", "insertWith", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT",
            "BluetoothGatt", "BluetoothAdapter", "android.permission", "SendGate.", "Protocol.", "putBlob", ".update(", "0x8E", "0x8F", "0x90", "(byte) 0x53", "java.net", "HttpURLConnection", "Socket", "openConnection" };
    /** ECG page and strap files 0.149.0 must not touch (the ECG analysis changes only by item Q, in the files below). */
    static final String[] NO_ECG = { "EcgPage.java", "StrapDecode.java", "StrapTrust.java", "StrapVerdict.java", "Protocol.java", "SendGate.java", "SleepStagerV3.java", "SleepGb.java", "SixWave.java", "LiveMeasure.java" };
    /** Files the sleep items must not touch but W / X / P / Q may (their 0.149.0 tags only W, X, P or Q). */
    static final String[] ONLY_WXP = { "EcgReport.java", "MainActivity.java", "DoctorPage.java", "OnePage.java", "ProDetect.java", "ProPdf.java", "ProReportMaker.java", "RhythmStatement.java", "BpCapture.java", "ProcExit.java", "SelfTest.java", "SelfTestLogic.java",
            "EcgOpinion.java", "EcgR16Analyzer.java", "EcgSegments.java", "W1Port.java", "MetricMeaning.java" };
    /** The ECG analysis files item Q changes (and no other item). */
    static final String[] ONLY_Q = { "EcgOpinion.java", "EcgR16Analyzer.java", "EcgSegments.java", "W1Port.java", "MetricMeaning.java" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static String noComments(String t) { return t.replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", ""); }
    /** The code of every 0.149.0 line of a file (tagged lines and block lines; not the was-lines, not the headers), the tag comment and comment lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.149.0")) continue;
            if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.149\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.149.0 ")) { String c = l; int k = c.indexOf("      // 0.149.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return noComments(b.toString());
    }
    /** The 0.149.0 lines of a file as they stand (tagged, block and was-lines). */
    static List<String> lines149(String t) {
        List<String> o = new ArrayList<>(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.149.0")) continue;
            if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (in || l.contains("// 0.149.0 ")) o.add(l);
        }
        return o;
    }
    static boolean in(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return true; return false; }
    static boolean commentLine(String l) { String s = l.trim(); return s.startsWith("//") || s.startsWith("*") || s.startsWith("/*"); }

    public static void main(String[] a) throws Exception {
        T.suite("Build149Test");
        // (1) un149
        T.eq("un149: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un149("a\nb\n"));
        T.eq("un149: drops a tagged line and a FILE VERSION 0.149.0 header", "a\nc\n", UpdateCheckTest.un149("a\nb  // 0.149.0 X\n// FILE VERSION 0.149.0 (x)\nc\n"));
        T.eq("un149: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.148.0 Y: note\ny",
            UpdateCheckTest.un149("x\n    // was: orig();      // 0.148.0 Y: note      // 0.149.0 S (was)\n    neu();      // 0.149.0 S\ny"));
        T.eq("un149: drops a begin .. end block", "a\nz", UpdateCheckTest.un149("a\n    // 0.149.0 O begin\n    int k;\n    // 0.149.0 O end\nz"));
        T.eq("un149: a 0.148.0 tag is left alone (un148 takes it after)", "a // 0.148.0 X", UpdateCheckTest.un149("a // 0.148.0 X"));
        T.eq("un148 calls un149 first", "a", UpdateCheckTest.un148("a\nb      // 0.149.0 X"));
        T.eq("un144 (and so every older chain) takes the 0.149.0 lines out too", "a", UpdateCheckTest.un144("a\nb      // 0.149.0 X"));
        // (2) strip-back
        for (String[] f : BASE_148) T.eq(f[0] + " without the 0.149.0 edits = git 5916910 (SHA-256)", f[1], sha(UpdateCheckTest.un149(T.text(SRC + f[0]))));
        for (String[] f : BASE_148_TESTS) T.eq("test " + f[0] + " without the 0.149.0 edits = git 5916910 (SHA-256)", f[1], sha(UpdateCheckTest.un149(T.text(TSRC + f[0]))));
        String bg = T.text("app/build.gradle");
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.149.0 (versionCode 274): ")) g.add(l);      // 0.150.0 VERSION (was)
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.149.0 (versionCode 274): ") && !l.startsWith("// 0.150.0 (versionCode 275): ")) g.add(l);      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION (was)
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.149.0 (versionCode 274): ") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ")) g.add(l);      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.149.0 (versionCode 274): ") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.startsWith("// 0.151.1 (versionCode 277): ")) g.add(l);      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        { List<String> g = new ArrayList<>(); for (String l : bg.split("\n", -1)) if (!l.startsWith("// 0.149.0 (versionCode 274): ") && !l.startsWith("// 0.150.0 (versionCode 275): ") && !l.startsWith("// 0.151.0 (versionCode 276): ") && !l.startsWith("// 0.151.1 (versionCode 277): ") && !l.startsWith("// 0.153.0 (versionCode 279): ") && !l.startsWith("// 0.153.1 (versionCode 280): ") && !l.startsWith("// 0.154.0 (versionCode 281): ") && !l.startsWith("// 0.155.0 (versionCode 282): ")) g.add(l);      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 history line is left out too      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 274", "targetSdk 34; versionCode 273").replace("'0.149.0-pro", "'0.148.0-pro");      // 0.150.0 VERSION (was)
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 275", "targetSdk 34; versionCode 273").replace("'0.150.0-pro", "'0.148.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.148.0 / 273      // 0.151.0 VERSION (was)
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 276", "targetSdk 34; versionCode 273").replace("'0.151.0-pro", "'0.148.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.148.0 / 273      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 277", "targetSdk 34; versionCode 273").replace("'0.151.1-pro", "'0.148.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.148.0 / 273      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          String g0 = String.join("\n", g).replace("targetSdk 34; versionCode 282", "targetSdk 34; versionCode 273").replace("'0.155.0-pro", "'0.148.0-pro");      // 0.150.0 VERSION: renewed on purpose: the 0.150.0 version lines put back to 0.148.0 / 273      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          T.eq("build.gradle without the 0.149.0 history line, the version lines put back = git 5916910", GRADLE_0148, sha(g0)); }
        // was: T.eq("golden.txt = Q's renewed file (18 ecg.*.qt.seg lines renewed by Q; the sleep items move no golden value)", GOLDEN_0149, UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(TSRC + "golden.txt").toPath())));      // 0.155.0 PINS (was)
        T.eq("golden.txt = Q's renewed file (18 ecg.*.qt.seg lines renewed by Q; the sleep items move no golden value)", GOLDEN_0149, UpdateCheckTest.sha(UpdateCheckTest.golden155(T.text(TSRC + "golden.txt")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.155.0 PINS
        // was: { StringBuilder g = new StringBuilder(); for (String l : T.text(TSRC + "golden.txt").split("\n", -1)) if (!l.matches("ecg\\.[a-z]+\\.qt\\.seg\\..*")) g.append(l).append('\n');      // 0.155.0 PINS (was)
        { StringBuilder g = new StringBuilder(); for (String l : UpdateCheckTest.golden155(T.text(TSRC + "golden.txt")).split("\n", -1)) if (!l.matches("ecg\\.[a-z]+\\.qt\\.seg\\..*")) g.append(l).append('\n');      // 0.155.0 PINS
          T.eq("golden.txt without its ecg.*.qt.seg lines = git 5916910 without them (only the wave-boundary values moved)", GOLDEN_0148_NOSEG, sha(g.substring(0, g.length() - 1))); }
        // was: { String ng = T.text(TSRC + "night_golden.txt"); List<String> o = new ArrayList<>(); int onsetKeys = 0;      // 0.151.1 TRUTH (was)
        { String ng = NightGoldenTest.before1511(T.text(TSRC + "night_golden.txt")); List<String> o = new ArrayList<>(); int onsetKeys = 0;      // 0.151.1 TRUTH: renewed on purpose: the 11 lines with the shown skin range put back first
          for (String l : ng.split("\n", -1)) { if (l.matches("N[1-4]\\.(frame|p60)\\.(firstSleepFrameTs|onsetCreditS) = .*")) { onsetKeys++; continue; } o.add(l.equals("rule.NIGHT_RULE = 18") ? "rule.NIGHT_RULE = 16" : l.equals("rule.REST_RULE = 8") ? "rule.REST_RULE = 6" : l); }      // 0.150.0 M1: renewed on purpose: night_golden.txt holds rule 18 / 8 (0.150.0 M1; M1 moves no other golden line)
          // was: for (String l : ng.split("\n", -1)) { if (l.matches("N[1-4]\\.(frame|p60)\\.(firstSleepFrameTs|onsetCreditS) = .*")) { onsetKeys++; continue; } o.add(l.equals("rule.NIGHT_RULE = 17") ? "rule.NIGHT_RULE = 16" : l.equals("rule.REST_RULE = 7") ? "rule.REST_RULE = 6" : l); }      // 0.150.0 M1 (was)
          T.eq("night_golden.txt without the onset keys and with rules 16 / 6 = git 5916910 (only rule.NIGHT_RULE, rule.REST_RULE and the two onset fields moved)", NIGHT_GOLDEN_0148, sha(String.join("\n", o)));
          T.eq("night_golden.txt: two onset keys in each of the 7 night dumps", 14, onsetKeys);
          T.ok("night_golden.txt: rule 18 on line 1 (0.150.0 M1; 17 in 0.149.0)", ng.startsWith("rule.NIGHT_RULE = 18\n")); }      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
          // was: T.ok("night_golden.txt: rule 17 on line 1", ng.startsWith("rule.NIGHT_RULE = 17\n")); }      // 0.150.0 M1 (was)
        // (3) headers
        for (String[] f : BASE_148) T.ok(f[0] + ": FILE VERSION 0.149.0 header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.149.0 (21 Dec 2026): ("));
        for (String[] f : BASE_148_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.149.0 header", ("\n" + T.text(TSRC + f[0])).contains("\n// FILE VERSION 0.149.0 (21 Dec 2026): ("));
        for (String f : NEW_MAIN) T.ok(f + ": new, FILE VERSION 0.149.0 header first", T.text(SRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.149.0 (21 Dec 2026): "));
        for (String f : NEW_TESTS) T.ok("test " + f + ": new, FILE VERSION 0.149.0 header first", T.text(TSRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.149.0 (21 Dec 2026): "));
        // (4) tags and deny-lists
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.149\\.0 ([A-Z0-9]+)"); StringBuilder bad = new StringBuilder();
          for (String[] f : BASE_148) { java.util.regex.Matcher m = p.matcher(T.text(SRC + f[0])); while (m.find()) { String t = m.group(1); if (!(t.length() == 1 && ITEMS.contains(t)) && !t.equals("VERSION")) bad.append(' ').append(f[0]).append(':').append(t); } }
          T.eq("every 0.149.0 tag is one of the items " + ITEMS + " (or VERSION)", "", bad.toString()); }
        for (String[] f : BASE_148) { String code = tagged(T.text(SRC + f[0])); for (String d : DENY) T.ok(f[0] + ": no 0.149.0 line holds '" + d + "'", !code.contains(d)); }
        for (String f : NEW_MAIN) { String code = noComments(T.text(SRC + f)); for (String d : DENY) T.ok(f + ": holds no '" + d + "'", !code.contains(d)); }
        // (5) FREEZE
        T.ok("night rule 17, rest rule 7 in 0.149.0; now 18 / 8 (0.150.0 M1: the rest_nights cache rebuilds with rule 18)", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.ok("night rule 17, rest rule 7 (coordinator's decision: the rest_nights cache rebuilds with rule 17)", DayLog.NIGHT_RULE == 17 && RhythmData.REST_RULE == 7);      // 0.150.0 M1 (was)
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.149.0 line", !man.contains("android.permission.INTERNET") && !man.contains("0.149.0"));
        for (String f : Build147Test.UNTOUCHED) { if (f.equals("DayLog.java") || f.equals("SleepNight.java") || f.equals("R18Codec.java")) continue; T.ok(f + ": frozen, no 0.149.0 line", !T.text(SRC + f).contains("0.149.0")); }
        for (String f : NO_ECG) T.ok(f + ": no 0.149.0 line (no ECG analysis / strap / V3 change in 0.149.0)", !T.text(SRC + f).contains("0.149.0"));
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.149\\.0 ([A-Z0-9]+)"); for (String f : ONLY_WXP) { StringBuilder bad = new StringBuilder(); java.util.regex.Matcher m = p.matcher(T.text(SRC + f)); while (m.find()) { String t = m.group(1); if (!"W".equals(t) && !"X".equals(t) && !"P".equals(t) && !"Q".equals(t)) bad.append(' ').append(t); }
            T.eq(f + ": its 0.149.0 lines come from items W, X, P or Q only (the sleep items do not touch it)", "", bad.toString()); } }
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.149\\.0 ([A-Z0-9]+)"); for (String f : ONLY_Q) { StringBuilder bad = new StringBuilder(); int n = 0; java.util.regex.Matcher m = p.matcher(T.text(SRC + f)); while (m.find()) { n++; if (!"Q".equals(m.group(1))) bad.append(' ').append(m.group(1)); }
            T.ok(f + ": its 0.149.0 lines come from item Q only (" + n + " tags)" + bad, n > 0 && bad.length() == 0); } }
        { List<String> wl = new ArrayList<>(); for (String l : lines149(T.text(SRC + "MainActivity.java"))) if (l.contains("// 0.149.0 W")) wl.add(l);
          T.ok("MainActivity.java: item W's one line is the launcher note", wl.size() == 1 && wl.get(0).startsWith("        HealthActivity.Opening.noteLaunch(getIntent(), b == null, hostOnly);      // 0.149.0 W: ")); }
        for (String f : new String[] { "R18Codec.java", "EcgWhoopSpec.java" }) { boolean c = true; for (String l : lines149(T.text(SRC + f))) c &= commentLine(l); T.ok(f + ": every 0.149.0 line is a comment (item D)", c && !lines149(T.text(SRC + f)).isEmpty()); }
        { java.io.File[] all = T.repo(SRC).listFiles(); int n = 0, miss = 0; StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) if (x.getName().endsWith(".java")) { n++; String nm = x.getName();
              boolean ok = Build147Test.pin166(SRC + nm) != null || java.util.Arrays.asList(Build147Test.NEW_MAIN).contains(nm) || java.util.Arrays.asList(Build148Test.NEW_MAIN).contains(nm) || in(Build148Test.BASE_0147, nm) || java.util.Arrays.asList(NEW_MAIN).contains(nm) || in(BASE_148, nm);
              for (String[] b : Build147Test.BASE_01461) ok |= b[0].equals(nm);
              ok |= Build147Test.new151(nm);      // 0.151.0 CHEST: renewed on purpose: files new in 0.151.0
              if (!ok) { miss++; w.append(' ').append(nm); } }
          T.ok("every main .java file (" + n + ") is pinned at 166f58f, strip-checked (0.147.0, 0.148.0 or 0.149.0) or new;" + (miss == 0 ? " none left" : " not covered:" + w), n > 400 && miss == 0); }
        { java.io.File[] all = T.repo(SRC).listFiles(); StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && T.text(SRC + nm).contains("// 0.149.0 ") && !in(BASE_148, nm) && !java.util.Arrays.asList(NEW_MAIN).contains(nm)) w.append(' ').append(nm); }
          T.eq("every main file with a 0.149.0 line is strip-checked here", "", w.toString()); }
        { java.io.File[] all = T.repo(TSRC).listFiles(); StringBuilder w = new StringBuilder();
          if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (nm.endsWith(".java") && T.text(TSRC + nm).contains("// 0.149.0 ") && !in(BASE_148_TESTS, nm) && !java.util.Arrays.asList(NEW_TESTS).contains(nm)) w.append(' ').append(nm); }
          T.eq("every test file with a 0.149.0 line is strip-checked here", "", w.toString()); }
        // (6) items
        itemS(); itemO(); itemR(); itemU(); itemW(); itemXP(); itemQ();
        // (7) version
        // was: T.ok("version 0.149.0, code 274, four names", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        { String vn = "", vc = ""; for (String l : bg.split("\n")) { if (l.trim().startsWith("versionName copyH ?")) vn = l; if (l.contains("targetSdk 34; versionCode")) vc = l; }
          // was: T.ok("defaultConfig: the versionName line holds only 0.149.0 and the versionCode line 274", vn.contains("'0.149.0-pro'") && !vn.contains("0.148.0") && vc.trim().endsWith("versionCode 274")); }      // 0.150.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.150.0 and the versionCode line 275", vn.contains("'0.150.0-pro'") && !vn.contains("0.149.0") && vc.trim().endsWith("versionCode 275")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.0 and the versionCode line 276", vn.contains("'0.151.0-pro'") && !vn.contains("0.150.0") && vc.trim().endsWith("versionCode 276")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.1 and the versionCode line 277", vn.contains("'0.151.1-pro'") && !vn.contains("0.151.0") && vc.trim().endsWith("versionCode 277")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          T.ok("defaultConfig: the versionName line holds only 0.155.0 and the versionCode line 282", vn.contains("'0.155.0-pro'") && !vn.contains("0.151.1") && vc.trim().endsWith("versionCode 282")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        // was: T.ok("history: the 0.149.0 line first, the 0.148.0 line under it", bg.indexOf("\n// 0.149.0 (versionCode 274): ") > 0 && bg.indexOf("// 0.149.0 (versionCode 274): ") < bg.indexOf("// 0.148.0 (versionCode 273): ")      // 0.150.0 VERSION (was)
        T.ok("history: the 0.149.0 line under the 0.150.0 line, the 0.148.0 line under it", bg.indexOf("\n// 0.149.0 (versionCode 274): ") > 0 && bg.indexOf("// 0.149.0 (versionCode 274): ") < bg.indexOf("// 0.148.0 (versionCode 273): ")      // 0.150.0 VERSION: renewed on purpose (the 0.150.0 line is first)
                // was: && bg.indexOf("// 0.149.0 (versionCode 274): ") == bg.indexOf("// 0."));      // 0.150.0 VERSION (was)
                // was: && bg.indexOf("// 0.150.0 (versionCode 275): ") == bg.indexOf("// 0.") && bg.indexOf("// 0.150.0 (versionCode 275): ") < bg.indexOf("// 0.149.0 (versionCode 274): "));      // 0.150.0 VERSION: renewed on purpose (the 0.150.0 line is first)      // 0.151.0 VERSION (was)
                // was: && bg.indexOf("// 0.150.0 (versionCode 275): ") > bg.indexOf("// 0.151.0 (versionCode 276): ") && bg.indexOf("// 0.151.0 (versionCode 276): ") == bg.indexOf("// 0.") && bg.indexOf("// 0.150.0 (versionCode 275): ") < bg.indexOf("// 0.149.0 (versionCode 274): "));      // 0.150.0 VERSION: renewed on purpose (the 0.150.0 line is first)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
                // was: && bg.indexOf("// 0.150.0 (versionCode 275): ") > bg.indexOf("// 0.151.0 (versionCode 276): ") && bg.indexOf("// 0.151.0 (versionCode 276): ") > bg.indexOf("// 0.151.1 (versionCode 277): ") && bg.indexOf("// 0.151.1 (versionCode 277): ") == bg.indexOf("// 0.") && bg.indexOf("// 0.150.0 (versionCode 275): ") < bg.indexOf("// 0.149.0 (versionCode 274): "));      // 0.150.0 VERSION: renewed on purpose (the 0.150.0 line is first)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
                && bg.indexOf("// 0.150.0 (versionCode 275): ") > bg.indexOf("// 0.151.0 (versionCode 276): ") && bg.indexOf("// 0.151.0 (versionCode 276): ") > bg.indexOf("// 0.151.1 (versionCode 277): ") && bg.indexOf("// 0.151.1 (versionCode 277): ") > bg.indexOf("// 0.153.0 (versionCode 279): ") && bg.indexOf("// 0.153.0 (versionCode 279): ") > bg.indexOf("// 0.153.1 (versionCode 280): ") && bg.indexOf("// 0.153.1 (versionCode 280): ") > bg.indexOf("// 0.154.0 (versionCode 281): ") && bg.indexOf("// 0.154.0 (versionCode 281): ") > bg.indexOf("// 0.155.0 (versionCode 282): ") && bg.indexOf("// 0.155.0 (versionCode 282): ") == bg.indexOf("// 0.") && bg.indexOf("// 0.150.0 (versionCode 275): ") < bg.indexOf("// 0.149.0 (versionCode 274): "));      // 0.150.0 VERSION: renewed on purpose (the 0.150.0 line is first)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        String hl = bg.substring(bg.indexOf("// 0.149.0 (versionCode 274): "), bg.indexOf('\n', bg.indexOf("// 0.149.0 (versionCode 274): ")));
        for (String w : new String[] { "STAGER2", "SLEEP START", "NIGHT RULE 17", "TEXT", "comments only", "FREEZE", "KNOWN RISKS", "ODC-By", "CC BY 4.0", "PLACEMENT GUARD", "opening screen", "self-test waits for the night rebuild", "pulse timing fixed", "P-wave start and T-wave end found more accurately", "honest wording on QT accuracy" })
            T.ok("history line names: " + w, hl.contains(w));
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ S
    static long base(int day) { return 1797000000L - 1797000000L % 86400L + day * 86400L + 72000L; }      // synthetic evenings 20:00 UTC (whole 30-s epochs)
    static NightGoldenTest.Plan plan(long t0, long seed) {
        return new NightGoldenTest.Plan(t0, seed).add(0, 1800, 0, 74, 72, 120, 0).add(1800, 2700, 1, 64, 61, 0, 0).add(2700, 13500, 2, 57, 52, 0, 0).add(13500, 13800, 0, 69, 68, 10, 1)
                .add(13800, 26100, 2, 53, 56, 0, 0).add(26100, 28800, 0, 75, 77, 300, 0);
    }
    static List<byte[]> window(List<byte[]> recs, long from, long to) { List<byte[]> o = new ArrayList<>(); for (byte[] f : recs) { long t = R18Codec.ts(f); if (t >= from && t <= to) o.add(f); } return o; }
    /** V3 as v3Cached ran it before 0.149.0 (fromR18 + pulse strength + stage), for the 'exactly as before' fallback check. */
    static SleepStagerV3.Result v3(List<byte[]> nr, long bed, long end) {
        SleepStagerV3.Input in = SleepStagerV3.fromR18(nr, bed, end, null);
        java.util.HashMap<Long, Double> pi = new java.util.HashMap<Long, Double>();
        for (PulseStrength.Second x : PulseStrength.perSecond(nr)) if (x.usable && !Double.isNaN(x.lnPi) && !Double.isInfinite(x.lnPi)) pi.put(x.ts, x.lnPi);
        if (pi.size() >= 600) { in.pulse = new double[in.ts.length]; for (int i = 0; i < in.ts.length; i++) { Double v = pi.get(in.ts[i]); in.pulse[i] = v != null ? v : Double.NaN; } }
        return SleepStagerV3.stage(in);
    }

    static void itemS() throws Exception {
        byte[] ab = java.nio.file.Files.readAllBytes(T.repo(ASSET).toPath());
        T.eq("S: the model file's size (484,263 bytes)", 484263, ab.length);
        T.eq("S: the model file's SHA-256 (STAGER2 preds/stager2_final.json)", ASSET_SHA, UpdateCheckTest.sha(ab));
        T.eq("S: Stager2Night pins the same SHA-256 and size", ASSET_SHA + " " + ab.length, Stager2Night.ASSET_SHA256 + " " + Stager2Night.ASSET_BYTES);
        T.eq("S: the asset name", "stager2_final.json", Stager2Night.ASSET);
        String hm = T.text(SRC + "HealthModel.java");
        T.ok("S: v3Cached asks Stager2Night first, right after fromR18, and caches its result under the same key", hm.contains("        SleepStagerV3.Input in = SleepStagerV3.fromR18(recs, bed, wake, h10);\n        in.luxT = luxT; in.lux = lux;\n        SleepStagerV3.Result s2 = Stager2Night.forNight(recs, in);")
                && hm.contains("        SleepStagerV3.Result r = SleepStagerV3.stage(in);\n        if (s2 == Stager2Night.RULE16) Stager2Night.onsetOff(r);") && hm.contains("        else if (s2 != null) r = Stager2Night.withWakeOf(s2, r);")
                && T.text(SRC + "SleepNight.java").contains("SleepStagerV3.Result w = Stager2Night.wakeOf(r); if (w == null || !stagerUsable(n, w)) w = r;") && T.text(SRC + "SleepNight.java").contains("if (w.label[k] == SleepStagerV3.WAKE && w.conf[k] >= SleepStagerV3.SURE) { m[o] = M_SURE_WAKE; moved++; }"));
        T.ok("S: the night paths hand their context over (load, forNight, stagerWake, the export)", hm.split("Stager2Night.remember\\(c\\);", -1).length - 1 == 3 && T.text(SRC + "SummaryExport.java").contains("Stager2Night.remember(app);"));
        // fallback 1: no model (no context, not loaded): V3 exactly as before
        Stager2Night.reset();
        List<byte[]> r1 = NightGoldenTest.build(plan(base(0), 9101L)); SleepNight.Night n1 = SleepNight.analyse(r1);
        T.ok("S: synthetic night 1 found", n1 != null && n1.endTs - n1.bedTs > 1800);
        List<byte[]> w1 = window(r1, n1.bedTs - 600L, n1.endTs + 600L);
        SleepStagerV3.Result f1 = HealthModel.v3Cached(w1, n1.bedTs, n1.endTs, null, null, null), v1 = v3(w1, n1.bedTs, n1.endTs);
        T.ok("S fallback (no model): V3 stages the strap-only night", !Stager2Night.isStager2(f1) && f1.withTrees == v1.withTrees);
        T.ok("S fallback (no model): exactly as before (labels, confidence, segments)", java.util.Arrays.equals(f1.label, v1.label) && java.util.Arrays.equals(f1.conf, v1.conf) && f1.segs.size() == v1.segs.size() && f1.sources.equals(v1.sources));
        T.ok("S fallback (no model): the reason is kept", Stager2Night.lastReason().startsWith("model"));
        // fallback 2: a model file that is not the checked one
        byte[] badb = ab.clone(); badb[1000] ^= 1;
        T.ok("S fallback (bad file): one changed byte is refused (checksum)", !Stager2Night.load(badb) && Stager2Night.model() == null && String.valueOf(Stager2Night.loadFailure()).contains("checksum"));
        T.ok("S fallback (bad file): no STAGER2 for a strap-only night", Stager2Night.forNight(w1, SleepStagerV3.fromR18(w1, n1.bedTs, n1.endTs, null)) == null);
        Stager2Night.reset();
        T.ok("S fallback (short file): refused", !Stager2Night.load(java.util.Arrays.copyOf(ab, 1000)) && String.valueOf(Stager2Night.loadFailure()).contains("size"));
        Stager2Night.reset();
        // the model
        T.ok("S: the checked model file loads (5 members, hmm alpha 0, tau 1.0, offsets +1.558 / 0 / +0.628 / +0.494)", Stager2Night.load(ab));
        Stager2.Model md = Stager2Night.model();
        T.ok("S: model as STAGER2 FINAL", md != null && md.members.size() == 5 && md.alpha == 0.0 && md.tau == 1.0 && !md.argmax && !md.ultra && Math.abs(md.off[0] - 1.5580788) < 1e-9 && md.off[1] == 0.0 && Math.abs(md.off[2] - 0.62831972) < 1e-9 && Math.abs(md.off[3] - 0.49410265) < 1e-9);
        List<byte[]> r2 = NightGoldenTest.build(plan(base(1), 9202L)); SleepNight.Night n2 = SleepNight.analyse(r2);
        List<byte[]> w2 = window(r2, n2.bedTs - 600L, n2.endTs + 600L);
        SleepStagerV3.Result s = HealthModel.v3Cached(w2, n2.bedTs, n2.endTs, null, null, null);
        long firstE = ((n2.bedTs + 29) / 30) * 30; int nE = (int) ((n2.endTs - firstE + 29) / 30);
        T.ok("S: a strap-only night is staged by STAGER2", Stager2Night.isStager2(s) && s.sources.startsWith("STAGER2 (heart rate and movement, no beats)"));
        T.ok("S: on V3's 30-s grid (firstEpoch, epochs)", s.firstEpoch == firstE && s.label.length == nE && s.post.length == nE && s.conf.length == nE);
        boolean cf = true, ps = true; for (int k = 0; k < nE; k++) { cf &= s.conf[k] == s.post[k][s.label[k]]; double t = 0; for (double x : s.post[k]) t += x; ps &= Math.abs(t - 1.0) < 1e-9; }
        T.ok("S: confidence = the posterior of the label; posteriors sum to 1", cf && ps);
        boolean tile = !s.segs.isEmpty() && s.segs.get(0).start == n2.bedTs && s.segs.get(s.segs.size() - 1).end == n2.endTs; for (int i = 1; i < s.segs.size(); i++) tile &= s.segs.get(i).start == s.segs.get(i - 1).end;
        long secs = 0; for (long x : s.stageSecs) secs += x;
        T.ok("S: segments tile bed .. end and the stage seconds add up", tile && secs == n2.endTs - n2.bedTs);
        T.ok("S: drives the night as V3 with its trees did (withTrees, stagerUsable)", s.withTrees && SleepNight.stagerUsable(n2, s));
        T.ok("S: the cached entry is returned on the second ask (same object)", HealthModel.v3Cached(w2, n2.bedTs, n2.endTs, null, null, null) == s);
        T.ok("S: StageRingLayout shows no beat-source line for a STAGER2 night", StageRingLayout.beatSourceLine(s.sources) == null);
        // H (coordinator, 22 Dec, post hoc): the p60 wake mask is the night's V3 run, exactly rule 16's
        SleepStagerV3.Result v2 = v3(w2, n2.bedTs, n2.endTs), wk = Stager2Night.wakeOf(s);
        T.ok("S/H: the STAGER2 night carries its V3 run as the wake mask (labels and confidence = V3 as rule 16 ran it)", wk != null && wk != s && java.util.Arrays.equals(wk.label, v2.label) && java.util.Arrays.equals(wk.conf, v2.conf) && wk.withTrees);
        SleepStagerV3.Result v2np = new SleepStagerV3.Result(); v2np.firstEpoch = v2.firstEpoch; v2np.label = v2.label; v2np.conf = v2.conf; v2np.post = new double[0][]; v2np.withTrees = v2.withTrees; v2np.segs = v2.segs;
        SleepNight.applyStagerWake(n2, v2np); byte[] m16 = n2.mark.clone(); double t16 = n2.tstH, wa16 = n2.wasoMin, sw16 = n2.stagerWakeMin; int wo16 = n2.woke5;
        SleepNight.applyStagerWake(n2, s); byte[] mH = n2.mark.clone(); for (int i = 0; i < mH.length; i++) { if (mH[i] == SleepNight.M_ONSET) mH[i] = SleepNight.M_AWAKE; else if (mH[i] == SleepNight.M_ONSET_GAP) mH[i] = SleepNight.M_NONE; }
        T.ok("S/H: on a synthetic strap-only night the p60 mask = rule 16's exactly (every second; WASO, woke and the seconds taken out equal)", java.util.Arrays.equals(m16, mH) && n2.wasoMin == wa16 && n2.woke5 == wo16 && n2.stagerWakeMin == sw16);
        T.near("S/H: asleep = rule 16's + the onset credit", t16 + n2.onsetCreditS / 3600.0, n2.tstH, 1e-12);
        SleepNight.Staged sh = SleepNight.staged(n2, s);
        boolean same = sh != null; if (same) for (SleepStagerV3.Seg g : sh.r.segs) { if (g.stage == SleepStagerV3.WAKE) continue; if (g.end <= n2.firstSleepFrameTs) { same &= g.stage == SleepStagerV3.LIGHT; continue; } int k0 = (int) Math.max(0, (Math.max(g.start, n2.firstSleepFrameTs) - s.firstEpoch) / 30); int lab = s.label[Math.min(s.label.length - 1, k0)]; same &= lab == g.stage || lab == SleepStagerV3.WAKE; }      // 0.150.0 M1: renewed on purpose: the sleep-start credit is shown as light (0.150.0 M1), so STAGER2's labels are checked from the frame's first sleep on and the credited seconds must be light
        // was: boolean same = sh != null; if (same) for (SleepStagerV3.Seg g : sh.r.segs) { if (g.stage == SleepStagerV3.WAKE) continue; int k0 = (int) Math.max(0, (g.start - s.firstEpoch) / 30); int lab = s.label[Math.min(s.label.length - 1, k0)]; same &= lab == g.stage || lab == SleepStagerV3.WAKE; }      // 0.150.0 M1 (was)
        T.ok("S/H: the stages inside sleep are STAGER2's labels (its wake shown as light inside sleep)", same);
        // H, deterministic: STAGER2 wake that V3 does not call is NOT taken out; V3's sure wake IS
        SleepStagerV3.Result sx = new SleepStagerV3.Result(), vx = new SleepStagerV3.Result(); int ne = s.label.length;
        sx.firstEpoch = vx.firstEpoch = s.firstEpoch; sx.label = new int[ne]; sx.conf = new double[ne]; sx.post = new double[ne][]; vx.label = new int[ne]; vx.conf = new double[ne]; vx.post = new double[ne][]; sx.withTrees = vx.withTrees = true; sx.sources = "STAGER2 (test)";
        for (int k = 0; k < ne; k++) { sx.label[k] = vx.label[k] = SleepStagerV3.LIGHT; sx.conf[k] = vx.conf[k] = 0.9; sx.post[k] = vx.post[k] = new double[] { 0.9, 0.1, 0, 0 }; }
        int ka = (int) ((n2.firstSleepTs - sx.firstEpoch) / 30) + 60, kb = ka + 120;
        for (int k = ka; k < ka + 10; k++) { sx.label[k] = SleepStagerV3.WAKE; sx.conf[k] = 0.95; }
        for (int k = kb; k < kb + 10; k++) { vx.label[k] = SleepStagerV3.WAKE; vx.conf[k] = 0.95; }
        vx.segs.add(new SleepStagerV3.Seg(n2.bedTs, n2.endTs, SleepStagerV3.LIGHT, 0.9f));
        T.ok("S/H: withWakeOf pairs a STAGER2 result with a V3 run that has its trees and the same grid", Stager2Night.withWakeOf(sx, vx) == sx && Stager2Night.wakeOf(sx) == vx);
        SleepNight.applyStagerWake(n2, sx); int inA = 0, inB = 0;
        for (int k = ka; k < ka + 10; k++) for (long t = sx.firstEpoch + 30L * k; t < sx.firstEpoch + 30L * k + 30; t++) if (n2.mark[(int) (t - n2.bedTs)] == SleepNight.M_SURE_WAKE) inA++;
        for (int k = kb; k < kb + 10; k++) for (long t = sx.firstEpoch + 30L * k; t < sx.firstEpoch + 30L * k + 30; t++) if (n2.mark[(int) (t - n2.bedTs)] == SleepNight.M_SURE_WAKE) inB++;
        T.ok("S/H: STAGER2's own sure wake is not taken off asleep (" + inA + " s), V3's is (" + inB + " s)", inA == 0 && inB > 0);
        SleepStagerV3.Result vn = new SleepStagerV3.Result(); vn.firstEpoch = vx.firstEpoch; vn.label = vx.label; vn.conf = vx.conf; vn.withTrees = false; vn.segs = vx.segs;
        SleepStagerV3.Result vg = new SleepStagerV3.Result(); vg.firstEpoch = vx.firstEpoch + 30; vg.label = vx.label; vg.conf = vx.conf; vg.withTrees = true; vg.segs = vx.segs;
        T.ok("S/H: a V3 run without its trees, or on another grid, is night rule 16's night (V3 returned, STAGER2 not used)", Stager2Night.withWakeOf(sx, vn) == vn && Stager2Night.withWakeOf(sx, vg) == vg);
        // fallback 3: the night lacks movement (no gravity): V3 as before, reason 'inputs'
        NightGoldenTest.Plan p3 = plan(base(2), 9303L); p3.noGrav = true;
        List<byte[]> r3 = NightGoldenTest.build(p3); SleepNight.Night n3 = SleepNight.analyse(r3); List<byte[]> w3 = window(r3, n3.bedTs - 600L, n3.endTs + 600L);
        SleepStagerV3.Result f3 = HealthModel.v3Cached(w3, n3.bedTs, n3.endTs, null, null, null), v3n = v3(w3, n3.bedTs, n3.endTs);
        T.ok("S fallback (no movement): V3 exactly as before, reason 'inputs'", !Stager2Night.isStager2(f3) && java.util.Arrays.equals(f3.label, v3n.label) && Stager2Night.lastReason().startsWith("inputs"));
        // an H10 night: V3 + the chest beats, never STAGER2
        List<double[]> h10 = new ArrayList<>(); for (double t = n1.bedTs - 600; t < n1.endTs + 600; t += 1.0) h10.add(new double[] { t, 1000.0 });
        SleepStagerV3.Input ih = SleepStagerV3.fromR18(w1, n1.bedTs, n1.endTs, h10);
        T.ok("S: an H10 night (chest beats over half the night) is not STAGER2's", "H10".equals(ih.beatSource) && !Stager2Night.strapOnly(ih) && Stager2Night.forNight(w1, ih) == null);
        SleepStagerV3.Input io = SleepStagerV3.fromR18(w1, n1.bedTs, n1.endTs, null);
        T.ok("S: optical beats only = strap-only", Stager2Night.strapOnly(io));
        // PLACEMENT GUARD (coordinator's decision): a night whose strap position is not the wrist -> V3 exactly as night rule 16 (no onset credit), reason 'placement'
        T.ok("S guard: wrist positions (\"\" = the setting's Wrist, Wrist, H10 in hands) let STAGER2 run", Stager2Night.wristPlacement("") && Stager2Night.wristPlacement("Wrist") && Stager2Night.wristPlacement(" wrist ") && Stager2Night.wristPlacement("H10 in hands") && Stager2Night.wristPlacement(null));
        T.ok("S guard: Ankle / Thigh / Bicep / Chest positions do not", !Stager2Night.wristPlacement("Ankle R") && !Stager2Night.wristPlacement("Ankle L") && !Stager2Night.wristPlacement("Thigh L") && !Stager2Night.wristPlacement("Bicep R") && !Stager2Night.wristPlacement("Chest V2"));
        long[] pst = { 100L, 200L, 300L }; String[] pvl = { "", "Ankle R", "" };
        T.ok("S guard: the position at a night = the newest reading's at or before its end while a later reading exists, else the setting now", "Thigh L".equals(Stager2Night.placementAt(50L, pst, pvl, "Thigh L")) && "".equals(Stager2Night.placementAt(150L, pst, pvl, "Thigh L"))
                && "Ankle R".equals(Stager2Night.placementAt(200L, pst, pvl, "Thigh L")) && "Ankle R".equals(Stager2Night.placementAt(299L, pst, pvl, "Thigh L")) && "Thigh L".equals(Stager2Night.placementAt(300L, pst, pvl, "Thigh L")) && "".equals(Stager2Night.placementAt(400L, pst, pvl, "")));
        T.ok("S guard: no context (the JVM): position unknown = wrist", "".equals(Stager2Night.placement(0L)));
        Stager2Night.testPlacement = "Ankle R";
        List<byte[]> r4 = NightGoldenTest.build(plan(base(3), 9404L)); SleepNight.Night n4 = SleepNight.analyse(r4); List<byte[]> w4 = window(r4, n4.bedTs - 600L, n4.endTs + 600L);
        SleepStagerV3.Result g4 = HealthModel.v3Cached(w4, n4.bedTs, n4.endTs, null, null, null), v4 = v3(w4, n4.bedTs, n4.endTs);
        T.ok("S guard: an ankle night is staged by V3 exactly as before (labels, confidence, sources), reason 'placement'", !Stager2Night.isStager2(g4) && java.util.Arrays.equals(g4.label, v4.label) && java.util.Arrays.equals(g4.conf, v4.conf) && g4.sources.equals(v4.sources) && Stager2Night.lastReason().startsWith("placement Ankle R"));
        T.ok("S guard: and marked for no onset credit (night rule 16's night)", Stager2Night.isOnsetOff(g4) && !Stager2Night.isOnsetOff(v4) && g4.post.length == g4.label.length);
        SleepNight.applyStagerWake(n4, g4); int cg = n4.onsetCreditS; long fg = n4.firstSleepTs;
        T.ok("S guard: the guarded night gets no onset credit", cg == 0 && fg == n4.firstSleepFrameTs);
        SleepStagerV3.Result sure = stager(n4, fill(n4, 0.1)); SleepNight.applyStagerWake(n4, sure); int cs = n4.onsetCreditS;
        Stager2Night.onsetOff(sure); SleepNight.applyStagerWake(n4, sure);
        T.ok("S guard: the mark switches the credit off (P(asleep) 0.9 everywhere: " + cs + " s credited unmarked, 0 marked)", cs > 0 && n4.onsetCreditS == 0 && n4.tstH == n4.tstFrameH);
        T.ok("S guard: an ankle H10 night too (V3 with the chest beats, no credit)", Stager2Night.forNight(w1, ih) == Stager2Night.RULE16);
        Stager2Night.testPlacement = null;
        T.ok("S guard: back on the wrist, a strap-only night is STAGER2's again", Stager2Night.forNight(w1, io) != null && Stager2Night.forNight(w1, io) != Stager2Night.RULE16 && Stager2Night.isStager2(Stager2Night.forNight(w1, io)));
    }

    // ------------------------------------------------------------------ O
    /** A synthetic stager result over the night's own window (firstEpoch = bed on a 30-s boundary): label LIGHT, confidence 0.5 (under 60 %: the p60 rule takes nothing out), P(wake) pw[k]. */
    static SleepStagerV3.Result stager(SleepNight.Night n, double[] pw) {
        SleepStagerV3.Result r = new SleepStagerV3.Result(); int ep = pw.length;
        r.firstEpoch = ((n.bedTs + 29) / 30) * 30; r.label = new int[ep]; r.conf = new double[ep]; r.post = new double[ep][]; r.withTrees = true;
        for (int k = 0; k < ep; k++) { r.label[k] = SleepStagerV3.LIGHT; r.conf[k] = 0.5; r.post[k] = new double[] { pw[k], 1.0 - pw[k], 0.0, 0.0 }; }
        return r;
    }
    static double[] fill(SleepNight.Night n, double v) { int ep = (int) ((n.endTs - ((n.bedTs + 29) / 30) * 30) / 30) + 2; double[] p = new double[ep]; java.util.Arrays.fill(p, v); return p; }

    static void itemO() throws Exception {
        T.ok("O: the cut is 0.60, the two credit codes are new", SleepNight.ONSET_P == 0.60 && SleepNight.M_ONSET == 4 && SleepNight.M_ONSET_GAP == 5 && SleepNight.asleepMark(SleepNight.M_ONSET) && SleepNight.asleepMark(SleepNight.M_ASLEEP) && !SleepNight.asleepMark(SleepNight.M_AWAKE) && !SleepNight.asleepMark(SleepNight.M_SURE_WAKE));
        long t0 = base(5);
        NightGoldenTest.Plan p = new NightGoldenTest.Plan(t0, 7707L).add(0, 3600, 0, 74, 72, 200, 0).add(3600, 4500, 1, 63, 60, 0, 0).add(4500, 16200, 2, 55, 52, 0, 0).add(16200, 16500, 0, 70, 69, 20, 1)
                .add(16500, 27000, 2, 53, 56, 0, 0).add(27000, 30600, 0, 76, 78, 300, 0);
        List<byte[]> recs = NightGoldenTest.build(p);
        SleepNight.Night n = SleepNight.analyse(recs);
        T.ok("O: synthetic night: bed at the start of the 15-min STILL settle, the frame's first sleep at the first SLEEP second", n != null && n.bedTs == t0 + 3600 && n.firstSleepTs == t0 + 4500);
        // analyse keeps only STILL / SLEEP records 1-2 s apart in [bed, first sleep): the onset rule's 'still state'
        boolean still = true; for (byte[] f : recs) { long t = R18Codec.ts(f); if (t >= n.bedTs && t < n.firstSleepTs) still &= R18Codec.state(f) == 1 || R18Codec.state(f) == 2; }
        T.ok("O: every record between bed and the first SLEEP is in the strap's still (or sleep) state", still);
        // the reference: the same stager without posteriors (no credit)
        double[] pw = fill(n, 0.2);
        SleepStagerV3.Result r0 = stager(n, pw); r0.post = new double[0][];
        SleepNight.applyStagerWake(n, r0);
        double tst0 = n.tstH, eff0 = n.effPct, waso0 = n.wasoMin, waso20 = n.waso2Min, hr0 = n.hrLow5, hm0 = n.hrMean, br0 = n.brMedian, sk0 = n.skinMedian; int woke0 = n.woke5; long asl0 = n.asleepS; byte[] mk0 = n.mark.clone();
        T.ok("O: no posteriors, no credit (rule 16's mask)", n.onsetCreditS == 0 && n.firstSleepTs == t0 + 4500);
        // (a) P(asleep) 0.8 everywhere: the whole settle is credited, back to bed and never before it
        SleepStagerV3.Result ra = stager(n, pw);
        SleepNight.applyStagerWake(n, ra);
        int pre = 0; for (int o = 0; o < 900; o++) if (mk0[o] == SleepNight.M_AWAKE || mk0[o] == SleepNight.M_NONE) pre++;
        T.eq("O (a): the whole 15-min settle credited (its awake seconds and holes)", pre, n.onsetCreditS);
        T.ok("O (a): sleep start = bed, never before it; the frame's first sleep kept", n.firstSleepTs == n.bedTs && n.firstSleepFrameTs == t0 + 4500);
        T.near("O (a): asleep grows by exactly the credit", tst0 + n.onsetCreditS / 3600.0, n.tstH, 1e-12);
        T.near("O (a): efficiency follows", 100.0 * n.tstH / n.tibH, n.effPct, 1e-9);
        T.ok("O (a): WASO, its second half, woke and the vitals unchanged", n.wasoMin == waso0 && n.waso2Min == waso20 && n.woke5 == woke0 && n.hrLow5 == hr0 && n.hrMean == hm0 && n.asleepS == asl0
                && (Double.isNaN(br0) ? Double.isNaN(n.brMedian) : n.brMedian == br0) && (Double.isNaN(sk0) ? Double.isNaN(n.skinMedian) : n.skinMedian == sk0));
        boolean after = true; for (int o = 900; o < mk0.length; o++) after &= n.mark[o] == mk0[o];
        T.ok("O (a): nothing else in the mask changes (from the frame's first sleep on)", after);
        SleepNight.Staged st = SleepNight.staged(n, ra);
        T.ok("O (a): the stages count the credit as sleep (light + deep + REM = asleep)", st != null && st.secs[1] + st.secs[2] + st.secs[3] == Math.round(n.tstH * 3600.0) && st.r.segs.get(0).start == n.bedTs && st.r.segs.get(0).stage != SleepStagerV3.WAKE);
        int c1 = n.onsetCreditS; double t1 = n.tstH;
        SleepNight.applyStagerWake(n, ra);
        T.ok("O: idempotent (a second call gives the same night)", n.onsetCreditS == c1 && n.tstH == t1 && n.firstSleepTs == n.bedTs);
        SleepNight.applyStagerWake(n, null);
        boolean back = java.util.Arrays.equals(n.mark, mk0);
        T.ok("O: back to the frame without a stager (codes 4 / 5 gone, first sleep back)", back && n.onsetCreditS == 0 && n.firstSleepTs == t0 + 4500 && n.tstH == n.tstFrameH);
        // (b) one failing epoch in the middle of the settle (P(wake) 0.9 at bed + 300 .. 330): the run stops there
        double[] pb = pw.clone(); pb[10] = 0.9;
        SleepNight.applyStagerWake(n, stager(n, pb));
        T.ok("O (b): the walk-back stops at the first failing epoch (credit from bed + 330 only)", n.firstSleepTs == n.bedTs + 330 && n.onsetCreditS > 0 && n.onsetCreditS <= 570);
        boolean before = true; for (int o = 0; o < 330; o++) before &= n.mark[o] == mk0[o];
        T.ok("O (b): nothing credited before the failing epoch, even where P(asleep) is high again", before);
        // (c) the epoch right before the first SLEEP under 0.60 (P(wake) 0.45): no change at all
        double[] pc = pw.clone(); pc[29] = 0.45;
        SleepNight.applyStagerWake(n, stager(n, pc));
        T.ok("O (c): first epoch fails -> no change (rule 16's night to the bit)", n.onsetCreditS == 0 && n.tstH == tst0 && n.effPct == eff0 && n.firstSleepTs == t0 + 4500 && java.util.Arrays.equals(n.mark, mk0));
        double[] pc2 = fill(n, 0.4000001);
        SleepNight.applyStagerWake(n, stager(n, pc2));
        T.ok("O (c): P(asleep) just under 0.60 everywhere: no change", n.onsetCreditS == 0 && n.tstH == tst0);
        double[] pc3 = fill(n, 0.4);
        SleepNight.applyStagerWake(n, stager(n, pc3));
        T.ok("O (c): P(asleep) exactly 0.60: credited (at or over the cut)", n.onsetCreditS > 0);
        // (d) the night starts in SLEEP: nothing before the first sleep to credit
        NightGoldenTest.Plan pd = new NightGoldenTest.Plan(base(6), 8808L).add(0, 3600, 0, 74, 72, 200, 0).add(3600, 16200, 2, 55, 52, 0, 0).add(16200, 19800, 0, 76, 78, 300, 0);
        SleepNight.Night nd = SleepNight.analyse(NightGoldenTest.build(pd));
        T.ok("O (d): synthetic night that starts in SLEEP (bed = first sleep)", nd != null && nd.bedTs == nd.firstSleepTs);
        SleepNight.applyStagerWake(nd, null); double tdd = nd.tstH;
        SleepNight.applyStagerWake(nd, stager(nd, fill(nd, 0.0)));
        T.ok("O (d): first epoch already SLEEP -> no change", nd.onsetCreditS == 0 && nd.firstSleepTs == nd.bedTs && nd.tstH == tdd);
        T.eq("O: onsetCredit on a stager without posteriors credits nothing", 0, SleepNight.onsetCredit(n, r0, 0));
    }

    // ------------------------------------------------------------------ R, U
    static void itemR() throws Exception {
        String dl = T.text(SRC + "DayLog.java");
        T.ok("R: NIGHT_RULE 17 in 0.149.0 (the 0.150.0 edits out give it back), the rule-16 line kept as its was-line; now 18 (0.150.0 M1)", DayLog.NIGHT_RULE == 18 && UpdateCheckTest.un150(dl).contains("    static final int NIGHT_RULE = 17;      // 0.149.0 R: ") && dl.contains("    // was: static final int NIGHT_RULE = 16;      // 0.144.0 RULE16: "));      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.ok("R: NIGHT_RULE 17, the rule-16 line kept as its was-line", DayLog.NIGHT_RULE == 17 && dl.contains("    static final int NIGHT_RULE = 17;      // 0.149.0 R: ") && dl.contains("    // was: static final int NIGHT_RULE = 16;      // 0.144.0 RULE16: "));      // 0.150.0 M1 (was)
        T.ok("R: the rebuild path unchanged (a higher rule deletes night_stats once, then every night is worked out again)", dl.contains("if (mp.getInt(\"night_rule\", 0) < NIGHT_RULE) { d.execSQL(\"DELETE FROM night_stats\"); mp.edit().putInt(\"night_rule\", NIGHT_RULE).apply(); }")
                && UpdateCheckTest.un149(dl).contains("if (mp.getInt(\"night_rule\", 0) < NIGHT_RULE) { d.execSQL(\"DELETE FROM night_stats\");"));
        T.ok("R: SleepNight's onset frame in applyStagerWake (undo first, credit after the p60 rule)", T.text(SRC + "SleepNight.java").contains("        onsetUndo(n);      // 0.149.0 O") && T.text(SRC + "SleepNight.java").contains("            onsetCredit(n, r, moved);      // 0.149.0 O"));
    }

    static void itemU() throws Exception {
        // was: T.eq("U: the strap-only line, word for word (SPEC 0.149.0 U)", "Sleep stages on nights without the chest strap now come from a newer model trained on public sleep-lab recordings; it agrees better with sleep-lab scoring than the old one on nights it had never seen. Sleep start now counts the quiet minutes before the strap switches to sleep when the model says you were asleep.", Stager2Night.userLine());      // 0.150.0 U3 (was)
        T.eq("U: the strap-only line, word for word (SPEC 0.149.0 U; 0.150.0 U3: the hybrid as shown, wrist nights, credit shown as light)", "On nights without the chest strap, with the strap on the wrist, light, deep and REM sleep now come from a newer model trained on public sleep-lab recordings; tested alone on sleep-lab nights it had never seen, it agreed better with lab scoring than the old one. Awake or asleep is still decided as before, by the strap's own sleep state and the old model. The two together have been compared only with a sleep model that reads the chest strap's ECG, on eight nights, not with a sleep lab. Sleep start now counts the quiet minutes before the strap switches to sleep when the newer model says you were asleep. Those quiet minutes are shown as light sleep.", Stager2Night.userLine());      // 0.150.0 U3: renewed on purpose (REVIEW149 SHOULD-3)
        String ha = T.text(SRC + "HealthActivity.java");
        T.ok("U: the sleep detail shows it under the stages on a STAGER2 night", ha.contains("if (!nightB.isEmpty() && d.stagesFromV3 && Stager2Night.isStager2(d.stagesV3)) { TextView s2t = tv(Stager2Night.userLine(),"));
        T.ok("U: the stage card's note is STAGER2's on a STAGER2 night (with the credits)", ha.contains("note(cf, Stager2Night.isStager2(d.stagesV3) ? Stager2Night.STAGES_NOTE : \"Totals are the app's estimate (sleep stager V3:") && Stager2Night.STAGES_NOTE.contains("ODC-By 1.0") && Stager2Night.STAGES_NOTE.contains("CC BY 4.0") && Stager2Night.STAGES_NOTE.contains("Zenodo 16919071"));
        T.ok("U: ABOUT THE RING names both stagers with the credits", java.util.Arrays.deepToString(Explain.sleepRing(8.0)).contains(Stager2Night.RING_ROW));
        T.ok("U: Trends: WHAT CHANGED says every stored night uses one rule; the Sleep card's trust words carry the line (0.150.0 M1: night rule 18)", TrendChange.NOTE.endsWith(TrendChange.RULE18_NOTE) && TrendChange.NOTE.contains("not a diagnosis") && TrendChange.trust("Sleep")[1].contains(Stager2Night.USER_STAGES) && TrendChange.trust("Sleep")[1].contains("night rule 18"));      // 0.150.0 M1: renewed on purpose: the one-rule note is night rule 18's (TrendChange.RULE18_NOTE, 0.150.0 M1)
        // was: T.ok("U: Trends: WHAT CHANGED says every stored night uses one rule; the Sleep card's trust words carry the line", TrendChange.NOTE.endsWith(Stager2Night.RULE17_NOTE) && TrendChange.NOTE.contains("not a diagnosis") && TrendChange.trust("Sleep")[1].contains(Stager2Night.USER_STAGES) && TrendChange.trust("Sleep")[1].contains("night rule 17"));      // 0.150.0 M1 (was)
        T.ok("U: no accuracy number in the user line", !Stager2Night.userLine().matches(".*[0-9].*"));
    }

    // ------------------------------------------------------------------ W (agent BUILDER149W: the opening screen; behaviour in OpeningTest)
    static void itemW() throws Exception {
        String ha = T.text(SRC + "HealthActivity.java");
        T.ok("W: Today's onCreate asks for the opening screen right after the first render", ha.contains("        render();\n        openingMaybe149(root, b == null, askRing < 0 && !getIntent().hasExtra(\"tab\"), hs);      // 0.149.0 W"));
        T.ok("W: the switch (prefs ux key opening, default on) on the Display card", ha.contains("c.addView(toggleRow(\"Opening screen\", up, Opening.KEY, true), lp(-1, dpi(52), 0));      // 0.149.0 W") && "opening".equals(HealthActivity.Opening.KEY));
        long[] pn = HealthActivity.Opening.plan(false), pr = HealthActivity.Opening.plan(true);
        T.ok("W: about 2.0 s (out at 1.65 s over 0.35 s); still 0.8 s without animations; data within 300 ms; heart rate 40-120, none 60", pn[3] + pn[4] == 2000L && pr[3] == 800L && pr[4] == 0L && HealthActivity.Opening.DATA_MS == 300L && HealthActivity.Opening.periodMs(30) == 1500L && HealthActivity.Opening.periodMs(200) == 500L && HealthActivity.Opening.periodMs(Double.NaN) == 1000L);
        T.ok("W: every launcher cold start (coordinator: no once-a-process gate); never with saved state, without the launcher note, with a page extra or with the switch off", HealthActivity.Opening.shouldShow(true, true, true, true) && !HealthActivity.Opening.shouldShow(false, true, true, true)
                && !HealthActivity.Opening.shouldShow(true, false, true, true) && !HealthActivity.Opening.shouldShow(true, true, false, true) && !HealthActivity.Opening.shouldShow(true, true, true, false) && !noComments(ha).contains("Opening.ran"));
        boolean agree = true; for (int h = 0; h < 24; h++) { int sl = UxLogic.slot(h); String g = HealthActivity.Opening.greeting(h); agree &= sl == 0 ? g.equals("Good morning") : sl == 2 ? g.equals("Good evening") : g.equals("Hello"); }
        T.ok("W: the greeting uses Today's own hour bands (UxLogic.slot), every hour", agree);
        T.ok("W: OpeningTest present", T.repo(TSRC + "OpeningTest.java").isFile());
    }

    // ------------------------------------------------------------------ X, P (agent BUILDER148; behaviour in X149Test / P149Test)
    static void itemXP() throws Exception {
        T.ok("X / P: their suites present", T.repo(TSRC + "X149Test.java").isFile() && T.repo(TSRC + "P149Test.java").isFile());
        T.ok("X: GATT_DISCONNECTED is a key-line token; the self-test waits for the night rebuild", java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains("GATT_DISCONNECTED") && T.text(SRC + "SelfTest.java").contains("0.149.0 X") && T.text(SRC + "SelfTestLogic.java").contains("0.149.0 X"));
        T.ok("P: the report pages carry the two separate checks and the Pro PDF pulse timing fix", T.text(SRC + "RhythmStatement.java").contains("0.149.0 P") && T.text(SRC + "ProDetect.java").contains("0.149.0 P") && T.text(SRC + "OnePage.java").contains("0.149.0 P"));
    }

    // ------------------------------------------------------------------ Q (agent BUILDER149Q; behaviour in WaveBounds149Test)
    static void itemQ() throws Exception {
        // was: T.ok("Q: its suite present; ecg-ver 0.149.0; the T-end caps 200 ms after the T peak (100 samples) and 120 ms", T.repo(TSRC + "WaveBounds149Test.java").isFile() && "0.149.0".equals(EcgReport.BUILD) && W1Port.TEND_SEARCH_N == 100 && W1Port.TEND_MAX_EXTRAP_MS == 120.0);      // 0.150.0 V (was)
        // was: T.ok("Q: its suite present; ecg-ver 0.149.0 in 0.149.0, 0.150.0 now (0.150.0 V); the T-end caps 200 ms after the T peak (100 samples) and 120 ms", T.repo(TSRC + "WaveBounds149Test.java").isFile() && "0.150.0".equals(EcgReport.BUILD) && W1Port.TEND_SEARCH_N == 100 && W1Port.TEND_MAX_EXTRAP_MS == 120.0);      // 0.150.0 V: renewed on purpose: the analysis tag 0.150.0      // 0.151.0 HRFIX (was)
        T.ok("Q: its suite present; ecg-ver 0.149.0 in 0.149.0, 0.150.0 now (0.150.0 V); the T-end caps 200 ms after the T peak (100 samples) and 120 ms", T.repo(TSRC + "WaveBounds149Test.java").isFile() && "0.151.0".equals(EcgReport.BUILD) && W1Port.TEND_SEARCH_N == 100 && W1Port.TEND_MAX_EXTRAP_MS == 120.0);      // 0.150.0 V: renewed on purpose: the analysis tag 0.150.0      // 0.151.0 HRFIX: renewed on purpose: the analysis tag 0.151.0 (heart-rate guards)
        T.ok("Q text: the QT wrist note says the chest-strap gap depends on the T-end method and which is closer to a hospital ECG is not known", EcgReport.QT_WRIST_NOTE.contains("depends on how the end of the T wave is measured") && EcgReport.QT_WRIST_NOTE.contains("which is closer to a hospital ECG is not known") && !EcgReport.QT_WRIST_NOTE.contains("15-25 ms"));
        for (String f : new String[] { "EcgReport.java", "OnePage.java", "EcgR16Analyzer.java" }) { String c = noComments(T.text(SRC + f));
            T.ok("Q text: " + f + " gives the QT error as median about 11 ms, about 1 in 10 readings more than 50 ms off", c.contains("median error about 11 ms, about 1 in 10 readings more than 50 ms off")); }
    }
}
