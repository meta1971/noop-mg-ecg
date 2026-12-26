package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.148.0 / 273.
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.147.0 (19 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.147.0 / 272.
// FILE VERSION 0.146.1 (19 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.146.1 / 271; tagged() reads the file with the 0.146.1 lines out first (UpdateCheckTest.un1461).
// FILE VERSION 0.146.0 (18 Dec 2026): (VERSION) NEW. The guards of build 0.146.0 (versionCode 270): (1) un146 unit cases; (2) every file 0.146.0 touches, main and test, with the 0.146.0 lines out
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   (UpdateCheckTest.un146) = git e83c46c byte for byte (SHA-256); (3) FILE VERSION 0.146.0 headers on the new files; (4) deny-lists: no strap, BLE, database-write, prefs-write or file-write call in the
//   0.146.0 lines of the files outside the strap link (named exemptions only), none in the new files (append-only file writers), the old display texts only in was-lines; (5) files that must stay
//   untouched, no INTERNET; (6) the version 0.146.0 / 270 and its history line; (7) the wave-3 lines: SleepNight's A8 hook (display only), the Rest page's E1 / A7 / A8 lines, the research rows and
//   their copy-H guards, the export's daily unknown-frame rows (pure helper). Synthetic data only.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Build146Test {
    private Build146Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git e83c46c (0.145.0)}: main sources; the file with UpdateCheckTest.un146 applied must equal it. MainActivity / LoggerAlarm(+Receiver) / RawCapture / EcgPage /
     *  LoggerWatch = the strap-link builder's files (wave 2). */
    static final String[][] BASE_0145 = {
        { "CrossChecks.java", "fd20c01bd171a620832183752748c0683688b453c555628c1ded034ec2658bef" },
        { "DayLog.java", "234bac602c3cf52f3df94dfb5b7869818acdb3eedddb45b2bd9da5d5d710599d" },
        { "FrameMonitor.java", "eac5ff3f471a0a828c9e5d538cd14df4cf1d91181768c38b908b6805a036a0fe" },
        { "HealthActivity.java", "e877d70bf0cd36d829796e3711fbd3d2ef32201da8b69656b5ca6decc7232d31" },
        { "InReadingProbe.java", "1c1b617089d6073cc126568eb1593f253efbe886a91ec78ce74c7031bea3aa7e" },
        { "ReadingPull.java", "2d722f1540b40cd7e21297fb30c619cb9ff0364793a6ecb527b9b15483678fb1" },
        { "SelfTest.java", "1b73d4d4f376939b3c593b3f7bf910b347ccec13e68da9b8af0fd5fa58c6edfe" },
        { "SelfTestLogic.java", "7d1eb288d979e0bdcbdcb537d16fab4f4fc0bb80daa5c5a3989b6ed55ada5b3e" },
        { "SimLabSheet.java", "9e93ae00c6a1c2932c510880d47194f42141436b202c38b29235883390044836" },
        { "SleepArch.java", "953df28d3a8d87a1ea80e8082b2d2c8721c72e341852fab9fa8677354b1681c1" },
        { "SleepNight.java", "d4ef4655e578f7e179f4072c6e55329e0c126d2d8ce5d736e1f29ab4a349bff1" },
        { "SummaryExport.java", "1a5d74c796acd807c85ca9ad951c3c45d271410c8f15471a406caf4caef97c17" },
        { "MainActivity.java", "287fa07afa95b2c8b4f9f138f5ef8e38de2a27f26e84da05e0f21b5fbb45502b" },
        { "LoggerAlarm.java", "4631f2eca04366f81f0d96e90d43b93e9e0a3abb5080d2659c3e3e7cf0692bf7" },
        { "LoggerAlarmReceiver.java", "66a51b9ec1844138eaec8ea0a54364bea35037856c409d10dd7c2a5876b46e89" },
        { "RawCapture.java", "6d953e2a6fb81442441558b249d3bba24b571678eca130712851ccf6c907898d" },
        { "EcgPage.java", "ab679705f6cb38c9e5aa78169829c5c0fed196bef8929a5042223d3dc30916a1" },
        { "LoggerWatch.java", "9c3feeb1cafc2b1cc3e74b71ee5ba59e2770ea6e7e1e2efc3993d3518709783e" },
        { "LeadRun.java", "301313d983e6030bf3ba270ad238c518dfd56f207619964717c1650dee6f5654" },      // FIX146 (LEADFIX): firedWithin, one tagged line
    };
    /** The same for the test sources 0.146.0 renews (each renewal tagged; UpdateCheckTest holds un146 itself). */
    static final String[][] BASE_0145_TESTS = {
        { "UpdateCheckTest.java", "9f07f57a5fa10b2b299ff7ee2dbbd6d34971b99f4d91538721fd126ec8c6a6f7" },
        { "Build144Test.java", "a2ca3b3bee6cb12fdaa75eddd319e7f6f752724a47b780651f62a3b1d67704a0" },
        { "Build145Test.java", "c10359045c81e2df4868ca0134b8afda19eff119922127555850ee90b8705f7b" },
        { "H10FreezeTest.java", "3e0a3526b7d0fee47f35875a4490b6caf2c3994d639803f7c45b7ef4fb6f8fec" },
        { "SelfTestLogicTest.java", "eb22c0a15627dfd531a7315d48139c91147e7210464cfe60f214129a19e81e78" },
        { "RawCaptureTest.java", "d2df5be3b355b34e750a322482164420256dbdd06e832d088906d42bf78576c7" },
    };
    /** The strap-link files: their 0.146.0 lines send strap commands (SendGate, catches, probes: sendPuffinPayload 26 / 81 / 82 / 84 / 106), write prefs (spo2_catch, guided_test,
     *  frame_monitor, the battery play mode) and append research files on purpose, so the display deny-list does not apply to them; they get LINK_DENY instead, append-only writers,
     *  and the text of their 0.146.0 lines is pinned (LINK_SHA; SendGateTest / H10FreezeTest / Spo2GlueTest guard the sends). */
    static final String[] LINK = { "MainActivity.java", "LoggerAlarm.java", "LoggerAlarmReceiver.java", "RawCapture.java", "EcgPage.java", "LoggerWatch.java" };
    static final String[] LINK_DENY = { "Gatt", "writeCharacteristic", "execSQL", "insertWith", "delete(", "putBlob", ".update(", "FileOutputStream", "openFileOutput", "BluetoothAdapter", "android.bluetooth",
        "android.permission", "ReadingNotes.put", "LeadStore.put" };
    /** {file, SHA-256 (first 16 hex) of its 0.146.0 code lines (tagged(): tagged and block lines, no was-lines, comments out)}: pinned at the wave-3 merge (L-BLE 22e2e9f + the A7 writer and the B2 names); any change fails here and is renewed on purpose with -Dprint146=1, the diff read.
     *  FIX146: MainActivity renewed ON PURPOSE (was e075df90f67b8954) for the review / smoke fixes (Fix146Test checks each; strip-back to e83c46c unchanged).
     *  DELTA: renewed ON PURPOSE again (was 363504cb97123845) for REVIEW146-DELTA D1 / D2 / N1 (Fix146Test DELTA checks). */
    static final String[][] LINK_SHA = {
        { "MainActivity.java", "33f21a976f0f294b" }, { "LoggerAlarm.java", "deda1f2e61324670" }, { "LoggerAlarmReceiver.java", "1fffa0b9f82ecffe" }, { "RawCapture.java", "cd91e12d180f7eb7" }, { "EcgPage.java", "830d22b3215abeac" },
    };
    static final String[] NEW_MAIN = { "SendGate.java", "Spo2Catch.java", "SleepPull.java", "WindowProbe.java", "DecodeCheck.java", "TestFiles.java", "EcgDesigns.java", "EcgBattery.java", "HypothesisBank.java",
        "BatteryScore.java", "BatteryRunner.java", "BatterySheet.java", "GuidedTest.java", "GuidedTests.java", "TestScore.java", "TestSheet.java", "Spo2Calc.java", "Spo2Night.java", "Spo2Glue.java" };
    static final String[] NEW_TEST = { "SendGateTest.java", "Spo2CatchTest.java", "SleepPullTest.java", "WindowProbeTest.java", "DecodeCheckTest.java", "SleepArchTest.java", "TestFilesTest.java", "EcgDesignsTest.java",
        "EcgBatteryTest.java", "HypothesisBankTest.java", "BatteryScoreTest.java", "BatteryRunnerTest.java", "GuidedSynth.java", "GuidedTestTest.java", "TestScoreTest.java", "Spo2CalcTest.java", "Spo2NightTest.java", "Spo2GlueTest.java", "Build146Test.java", "Fix146Test.java" };
    /** BLE / H10 / protocol files that hold no 0.146.0 line at all. */
    static final String[] UNTOUCHED = { "Protocol.java", "StrapLock.java", "DayLogActivity.java", "H10Rec.java", "H10Control.java", "LeadPull.java", "DayLogService.java", "FollowerLink.java", "LabLink.java", "Spo2.java", "R18Codec.java" };
    /** Calls the 0.146.0 lines outside the strap link must not hold (strap / BLE, database writes, prefs writes, file writes, notes). */
    static final String[] DENY = { "Gatt", "writeCharacteristic", "execSQL", "insertWith", "delete(", "sendCommand", "sendPuffinPayload", "Protocol.", "putBlob", ".update(", "putString(", "putInt(", "putLong(",
        "putFloat(", "putBoolean(", ".remove(", ".edit(", "put(\"", "ReadingNotes.put", "LeadStore.put", "BluetoothAdapter", "FileOutputStream", "openFileOutput", "FileWriter", "android.permission" };
    /** {file, token, why}: the only allowed hits (P2 / P3 contracts). */
    static final String[][] EXEMPT = {
        { "SleepArch.java", "putFloat(", "E1REM: the REM-latency cache (prefs rem_lat, bed -> minutes; display only)" },
        { "SleepArch.java", ".remove(", "E1REM: the cache drops keys replaced within 3,600 s and older than 60 days" },
        { "SleepArch.java", ".edit(", "E1REM: the cache's editor" },
        { "ReadingPull.java", "put(\"", "C1 / B9EXPORT: files.put of the Full pull's zip map (events_db.csv, battery files)" },
        { "CrossChecks.java", "put(\"", "BATTERY: own119 fills an in-memory map of reading-note values the caller stores as before" },
    };
    /** Calls the new files must not hold (Build145Test's list plus the strap send and android.bluetooth). */
    static final String[] DENY_NEW = { "Gatt", "writeCharacteristic", "execSQL", "insertWith", "delete(", "sendCommand", "sendPuffinPayload", "Protocol.", "putBlob", ".update(", "putString(", "putInt(", "putLong(",
        "ReadingNotes.put", "LeadStore.put", "BluetoothAdapter", "FileOutputStream", "openFileOutput", "android.bluetooth", "android.permission" };
    static final String[][] EXEMPT_NEW = {
        { "BatteryRunner.java", "ReadingNotes.put", "BATTERY: the bat_* reading notes of a battery reading (contract P3)" },
        { "BatterySheet.java", "putString(", "BATTERY: prefs bat_play_mode (this_phone / rig_phone)" },
    };
    /** Display texts 0.146.0 replaced: only in was-lines and comments now. */
    static final String[][] OLD_TEXTS = { { "SleepArch.java", "REM episodes of 3 min or more" }, { "SleepArch.java", "REM latency (stager's estimate)" }, { "SleepArch.java", "Share of sleep: deep / REM" },
        { "HealthActivity.java", "SleepArch.architectureRows(d, n.bedTs, n.endTs)" } };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static boolean exempt(String[][] ex, String f, String tok) { for (String[] e : ex) if (e[0].equals(f) && e[1].equals(tok)) return true; return false; }

    /** The code of the 0.146.0 lines of a file (tagged lines and block lines; not the was-lines, not the headers), the tag comment and comment lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        // was: for (String l : t.split("\n", -1)) {      // 0.146.1 VERSION (was)
        for (String l : UpdateCheckTest.un1461(t).split("\n", -1)) {      // 0.146.1 VERSION: the 0.146.1 lines out first (renewed on purpose)
            if (l.startsWith("// FILE VERSION 0.146.0")) continue;
            if (l.matches("\\s*// 0\\.146\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.146\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.146\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.146.0 ")) { String c = l; int k = c.indexOf("      // 0.146.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return b.toString().replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", "");
    }
    /** The code lines of a file: comment lines (//, /*, *) dropped, was-lines are comments. */
    static String codeLines(String t) {
        StringBuilder b = new StringBuilder();
        for (String l : t.split("\n", -1)) { String x = l.trim(); if (x.startsWith("//") || x.startsWith("*") || x.startsWith("/*")) continue; b.append(l).append('\n'); }
        return b.toString();
    }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    public static void main(String[] args) throws Exception {
        T.suite("Build146Test");
        // ---- (1) un146
        T.eq("un146: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un146("a\nb\n"));
        T.eq("un146: drops a tagged line and a FILE VERSION 0.146.0 header", "a\nc\n", UpdateCheckTest.un146("a\nb  // 0.146.0 X\n// FILE VERSION 0.146.0 (x)\nc\n"));
        T.eq("un146: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.121.0: note\ny", UpdateCheckTest.un146("x\n    // was: orig();      // 0.121.0: note      // 0.146.0 E1REM (was)\n    neu();      // 0.146.0 E1REM\ny"));
        T.eq("un146: drops a begin .. end block", "a\nz", UpdateCheckTest.un146("a\n    // 0.146.0 GTEST begin\n    int k;\n    // 0.146.0 GTEST end\nz"));
        T.eq("un146: a 0.145.0 tag is left alone (un145 takes it after)", "a // 0.145.0 X", UpdateCheckTest.un146("a // 0.145.0 X"));
        T.eq("un145 takes the 0.146.0 edits out first", "a\nc", UpdateCheckTest.un145("a\nb      // 0.146.0 CATCH\nc"));
        T.eq("un144 (and so un142 / bytes142) too", "a\nc", UpdateCheckTest.un144("a\n// 0.146.0 X begin\nb\n// 0.146.0 X end\nc"));
        T.eq("SleepArchTest.un146 is the canonical one", UpdateCheckTest.un146("p\n    // was: q();      // 0.146.0 A (was)\n    r();      // 0.146.0 A\ns"), SleepArchTest.un146("p\n    // was: q();      // 0.146.0 A (was)\n    r();      // 0.146.0 A\ns"));

        // ---- (2) strip-back to git e83c46c
        for (String[] f : BASE_0145) T.eq(f[0] + " without the 0.146.0 edits = git e83c46c (SHA-256)", f[1], sha(UpdateCheckTest.un146(T.text(SRC + f[0]))));
        for (String[] f : BASE_0145_TESTS) T.eq("test " + f[0] + " without the 0.146.0 edits = git e83c46c (SHA-256)", f[1], sha(UpdateCheckTest.un146(T.text(TSRC + f[0]))));

        // ---- (3) new files: header
        for (String f : NEW_MAIN) T.ok(f + ": new, with its FILE VERSION 0.146.0 header", T.text(SRC + f).contains("// FILE VERSION 0.146.0 (18 Dec 2026): ("));
        for (String f : NEW_TEST) T.ok("test " + f + ": new, with its FILE VERSION 0.146.0 header", T.text(TSRC + f).contains("// FILE VERSION 0.146.0 (18 Dec 2026): ("));

        // ---- (4) deny-lists
        for (String[] f : BASE_0145) {
            boolean link = false; for (String l : LINK) if (l.equals(f[0])) link = true;
            if (link) continue;
            String code = tagged(T.text(SRC + f[0]));
            for (String bad : DENY) if (!exempt(EXEMPT, f[0], bad)) T.ok(f[0] + ": no 0.146.0 line holds '" + bad + "'", !code.contains(bad));
        }
        boolean print = "1".equals(System.getProperty("print146"));
        for (String[] f : LINK_SHA) {
            String code = tagged(T.text(SRC + f[0]));
            if (print) System.out.println("        { \"" + f[0] + "\", \"" + sha(code).substring(0, 16) + "\" },");
            T.ok(f[0] + ": carries 0.146.0 lines", !code.trim().isEmpty());
            T.eq(f[0] + ": its 0.146.0 code lines are exactly the pinned ones (SHA-256)", f[1], sha(code).substring(0, 16));
            for (String bad : LINK_DENY) T.ok(f[0] + ": no 0.146.0 line holds '" + bad + "'", !code.contains(bad));
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("new\\s+(?:java\\.io\\.)?FileWriter\\s*\\(([^;]*)").matcher(code); int all = 0, app = 0;
            while (m.find()) { all++; if (m.group(1).matches("(?s).*,\\s*true\\s*\\).*")) app++; }
            T.eq(f[0] + ": every FileWriter of its 0.146.0 lines appends (" + all + ")", all, app);
        }
        T.ok("LoggerWatch: untouched by 0.146.0 (its night verdict only gets more pulls)", !T.text(SRC + "LoggerWatch.java").contains("0.146.0"));
        for (String[] e : EXEMPT) T.ok("exemption " + e[0] + " '" + e[1] + "' is still used (else drop it) and has a reason", tagged(T.text(SRC + e[0])).contains(e[1]) && e[2].length() > 20);
        for (String f : NEW_MAIN) {
            String code = T.text(SRC + f).replaceAll("(?m)^\\s*//.*$", "");
            for (String bad : DENY_NEW) if (!exempt(EXEMPT_NEW, f, bad)) T.ok(f + ": holds no '" + bad + "'", !code.contains(bad));
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("new\\s+(?:java\\.io\\.)?FileWriter\\s*\\(([^;]*)").matcher(code); int all = 0, app = 0;
            while (m.find()) { all++; if (m.group(1).matches("(?s).*,\\s*true\\s*\\).*")) app++; }
            T.eq(f + ": every FileWriter appends (" + all + ")", all, app);
        }
        for (String[] e : EXEMPT_NEW) T.ok("exemption " + e[0] + " '" + e[1] + "' is still used and has a reason", T.text(SRC + e[0]).contains(e[1]) && e[2].length() > 20);
        for (String[] o : OLD_TEXTS) T.ok(o[0] + ": '" + o[1] + "' only in was-lines / comments", !codeLines(T.text(SRC + o[0])).contains(o[1]) && T.text(SRC + o[0]).contains(o[1]));

        // ---- (5) untouched files, permissions
        for (String f : UNTOUCHED) T.ok(f + ": no 0.146.0 line", !T.text(SRC + f).contains("0.146.0"));
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.146.0 line (no new permission)", !man.contains("android.permission.INTERNET") && !man.contains("0.146.0"));
        // was: T.eq("night rule 16, rest rule 6, stress min rule 2, effort rule 2 (unchanged)", "16/6/2/2", DayLog.NIGHT_RULE + "/" + RhythmData.REST_RULE + "/" + StressV3.MIN_RULE + "/" + DayLoad.EFFORT_RULE);      // 0.149.0 R (was)
        T.eq("night rule 18, rest rule 8 (0.150.0 M1), stress min rule 2, effort rule 2", "18/8/2/2", DayLog.NIGHT_RULE + "/" + RhythmData.REST_RULE + "/" + StressV3.MIN_RULE + "/" + DayLoad.EFFORT_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("night rule 17, rest rule 7 (0.149.0 R), stress min rule 2, effort rule 2", "17/7/2/2", DayLog.NIGHT_RULE + "/" + RhythmData.REST_RULE + "/" + StressV3.MIN_RULE + "/" + DayLoad.EFFORT_RULE);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)

        // ---- (6) version
        String bg = T.text("app/build.gradle");
        // was: T.ok("version 0.146.0, code 270, four names", bg.contains("versionCode 270") && bg.contains("'0.146.0-pro'") && bg.contains("'0.146.0-pro-B'") && bg.contains("'0.146.0-pro-C'") && bg.contains("'0.146.0-pro-H'"));      // 0.146.1 VERSION (was)
        // was: T.ok("version 0.146.1, code 271, four names", bg.contains("versionCode 271") && bg.contains("'0.146.1-pro'") && bg.contains("'0.146.1-pro-B'") && bg.contains("'0.146.1-pro-C'") && bg.contains("'0.146.1-pro-H'"));      // 0.146.1 VERSION: renewed on purpose (0.146.1 / 271)      // 0.147.0 VERSION (was)
        // was: T.ok("version 0.147.0, code 272, four names", bg.contains("versionCode 272") && bg.contains("'0.147.0-pro'") && bg.contains("'0.147.0-pro-B'") && bg.contains("'0.147.0-pro-C'") && bg.contains("'0.147.0-pro-H'"));      // 0.147.0 VERSION: renewed on purpose (0.147.0 / 272)      // 0.148.0 VERSION (was)
        // was: T.ok("version 0.148.0, code 273, four names", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-H'"));      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274, four names", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        { String vn = "", vc = ""; for (String l : bg.split("\n")) { if (l.trim().startsWith("versionName copyH ?")) vn = l; if (l.contains("targetSdk 34; versionCode")) vc = l; }
          // was: T.ok("defaultConfig: the versionName line holds only 0.146.0 and the versionCode line 270 (" + vc.trim() + ")", vn.contains("'0.146.0-pro'") && !vn.contains("0.145.0") && vc.trim().endsWith("versionCode 270")); }      // 0.146.1 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.146.1 and the versionCode line 271 (" + vc.trim() + ")", vn.contains("'0.146.1-pro'") && !vn.contains("0.146.0") && vc.trim().endsWith("versionCode 271")); }      // 0.146.1 VERSION: renewed on purpose (0.146.1 / 271)      // 0.147.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.147.0 and the versionCode line 272 (" + vc.trim() + ")", vn.contains("'0.147.0-pro'") && !vn.contains("0.146.1") && vc.trim().endsWith("versionCode 272")); }      // 0.147.0 VERSION: renewed on purpose (0.147.0 / 272)      // 0.148.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.148.0 and the versionCode line 273 (" + vc.trim() + ")", vn.contains("'0.148.0-pro'") && !vn.contains("0.147.0") && vc.trim().endsWith("versionCode 273")); }      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.149.0 and the versionCode line 274 (" + vc.trim() + ")", vn.contains("'0.149.0-pro'") && !vn.contains("0.148.0") && vc.trim().endsWith("versionCode 274")); }      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.150.0 and the versionCode line 275 (" + vc.trim() + ")", vn.contains("'0.150.0-pro'") && !vn.contains("0.149.0") && vc.trim().endsWith("versionCode 275")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.0 and the versionCode line 276 (" + vc.trim() + ")", vn.contains("'0.151.0-pro'") && !vn.contains("0.150.0") && vc.trim().endsWith("versionCode 276")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.1 and the versionCode line 277 (" + vc.trim() + ")", vn.contains("'0.151.1-pro'") && !vn.contains("0.151.0") && vc.trim().endsWith("versionCode 277")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          T.ok("defaultConfig: the versionName line holds only 0.155.0 and the versionCode line 282 (" + vc.trim() + ")", vn.contains("'0.155.0-pro'") && !vn.contains("0.151.1") && vc.trim().endsWith("versionCode 282")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        T.ok("history: the 0.146.0 line first, the 0.145.0 line under it", bg.indexOf("\n// 0.146.0 (versionCode 270): ") > 0 && bg.indexOf("// 0.146.0 (versionCode 270): ") < bg.indexOf("// 0.145.0 (versionCode 269): "));
        String hl = bg.substring(bg.indexOf("// 0.146.0 (versionCode 270): "), bg.indexOf('\n', bg.indexOf("// 0.146.0 (versionCode 270): ")));
        for (String w : new String[] { "Build 146.0", "recommended set", "SendGate", "Spo2Catch", "GuidedTest", "Spo2Night", "Spo2Calc", "formula not yet checked", "FREEZE", "KNOWN RISKS", "no INTERNET" })
            T.ok("history line names '" + w + "'", hl.contains(w));

        // ---- (7) wave 3
        String sn = T.text(SRC + "SleepNight.java");
        T.ok("SleepNight: Night.spo2Night (display only)", sn.contains("        Spo2Night.Night spo2Night;      // 0.146.0 SPO2NIGHT"));
        int iw = sn.indexOf("        n.spo2Windows = Spo2.windows(sts, sb, sok, k);\n"), ih = sn.indexOf("        try { n.spo2Night = Spo2Night.lines(sts, sb, null, k); } catch (Throwable t) { n.spo2Night = null; }      // 0.146.0 SPO2NIGHT");
        T.ok("SleepNight: A8 right after Spo2.windows, over the same seconds (sts / sb / k), never throws", iw > 0 && ih == iw + "        n.spo2Windows = Spo2.windows(sts, sb, sok, k);\n".length());
        for (String f : new String[] { "DayLog.java", "SummaryExport.java", "ExportCatalog.java", "TodayModel.java", "HealthModel.java" }) T.ok(f + ": spo2Night is not stored or exported", !T.text(SRC + f).contains("spo2Night"));
        T.eq("SleepNight: the A8 hook is its only 0.146.0 code line besides the field", 2, count(tagged(sn).trim(), "\n") + 1);
        String ha = T.text(SRC + "HealthActivity.java"), hac = codeLines(ha);
        T.ok("Rest page (E1): the architecture card through SleepArch's Context form", hac.contains("for (String[] row : SleepArch.architectureRows(this, d, n.bedTs, n.endTs)) { if (row[0].equals(\"Read with care\")) note(ar, row[1]); else kv(ar, row[0], row[1]); }      // 0.146.0 E1REM"));
        T.ok("Rest page (A8): the night line in the SpO2 card, research mode only", hac.contains("if (UxKit.research(this) && n != null && n.spo2Night != null && !n.spo2Night.windows.isEmpty()) { TextView s8 = tv(n.spo2Night.text, 12, MUT, 400);"));
        T.ok("Rest page (A7): the phone's SpO2 only in research mode, never in copy H, beside the strap's value and with Spo2Calc's label", hac.contains("if (UxKit.research(this) && !BuildConfig.COPY_H && n != null) addPhoneSpo2(so, n.bedTs, n.endTs);")
                && hac.contains("Spo2Calc.text(res) + st") && Spo2Calc.text(new Spo2Calc.Result()).contains("formula not yet checked") && "formula not yet checked".equals(Spo2Calc.LABEL));
        T.ok("A7 reads on its own worker, read only (rawQuery of r18 ts / b82)", hac.contains("}, \"spo2-calc\");") && hac.contains("db.rawQuery(\"SELECT ts, b82 FROM r18 WHERE ts BETWEEN ? AND ?\""));
        int gt = ha.indexOf("// 0.146.0 GTEST begin\n            if (!BuildConfig.COPY_H) {"), ct = ha.indexOf("// 0.146.0 CATCH begin\n            if (!BuildConfig.COPY_H) {");
        T.ok("research rows: Guided tests and the SpO2 window catch, each inside if (!BuildConfig.COPY_H)", gt > 0 && ct > gt);
        T.ok("research rows: TestSheet opens only with hooks", hac.contains("TestSheet.open(HealthActivity.this, gh);") && hac.contains("if (gh == null) {"));
        T.ok("B5: the hint only in copies B / C", hac.contains("if (CopyB.B) { TextView b5 = tv(\"This copy's strap: run Read strap settings and Read opcodes once here too."));
        T.ok("the research rows are inside the research expander (after the Lab S row)", ha.indexOf("// 0.146.0 GTEST begin\n            if (!BuildConfig.COPY_H)") > ha.indexOf("q.addView(toggleRow(\"Scale lab (S) in the ECG Lab\"") && ha.indexOf("// 0.146.0 CATCH end") < ha.indexOf("gR.body.addView(rf, lp(-1, -2, 10));"));
        T.ok("phase 2: Guided tests get MainActivity.guidedHooks, the catch rows its statics, B6 its window probe (all inside if (!BuildConfig.COPY_H))", hac.contains("g0 = MainActivity.guidedHooks(HealthActivity.this);")
                && hac.contains("MainActivity.spo2CatchSetEnabled(HealthActivity.this, !cps.getBoolean(\"enabled\", true), cps.getInt(\"mode\", 0));") && hac.contains("MainActivity.spo2CatchAwakeTest(HealthActivity.this, 60000);")
                && hac.contains("MainActivity.spo2CatchAwakeTest(HealthActivity.this, 1800000);") && hac.contains("MainActivity.slotTestArm(HealthActivity.this);") && hac.contains("final boolean a4 = MainActivity.spo2CatchA4Passed(HealthActivity.this);")
                && hac.contains("return MainActivity.spo2CatchStatus(this);") && hac.contains("String r = MainActivity.requestWindowProbe(\"PACK\");") && ha.indexOf("// 0.146.0 B6PACK begin\n            if (!BuildConfig.COPY_H) {") > 0
                && !ha.contains("PHASE2"));
        T.ok("phase 2: the catch mode rows flip bit 0 (start) and bit 2 (no report capture) only", hac.contains("cps.getInt(\"mode\", 0) ^ 1)") && hac.contains("cps.getInt(\"mode\", 0) ^ 4)") && "window + 4 s".equals(HealthActivity.catchModeText(4)) && HealthActivity.catchModeText(5).startsWith("alternate"));
        String ma = T.text(SRC + "MainActivity.java"), mac = codeLines(ma);
        T.ok("A7 rows: written after every pull on the database thread (pullWork146), append only, with an SPO2_CALC line", mac.contains("            spo2Calc146(snap);      // 0.146.0 SPO2CALC") && ma.indexOf("spo2Calc146(snap);") > ma.indexOf("private void pullWork146(")
                && ma.indexOf("spo2Calc146(snap);") < ma.indexOf("private void replanFromStore146()") && mac.contains("appendFile146(SPO2CALC_FILE146, Spo2Calc.CSV_HEADER,") && "spo2_calc.csv".equals(MainActivity.SPO2CALC_FILE146)
                && MainActivity.SPO2CALC_FILE146.startsWith(HealthActivity.SPO2CALC_FILE) && mac.contains("logRaw(Spo2Calc.keyLine(res, Spo2Calc.agree(res, snap), Spo2Calc.strapNow(snap)));"));
        T.ok("B2: MainActivity stores the day's count under the names the export reads", mac.contains("getSharedPreferences(SummaryExport.UNKNOWN_PREFS, MODE_PRIVATE).edit().putInt(SummaryExport.UNKNOWN_KEY + ud, u).apply();"));
        for (String tok : new String[] { "READING_WAIT", "READING_DURING_CAPTURE", "SLOT_TEST", "CATCH_", "SPO2_", "CAPTURE_", "GTEST_", "PROBE62", "DECODE_", "SENDGATE", "UNKNOWN_FRAME" })
            T.ok("key lines take " + tok, java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains(tok));
        for (String l : new String[] { "READING_WAITS capture_left_s=40", "READING_WAIT_END", "READING_WAIT_CANCELLED tap", "READING_DURING_CAPTURE left_s=500", "SLOT_TEST armed", "CAPTURE_STOP_VERIFY result=1", "SPO2_CALC frames=91" })
            T.ok("key line: " + l, SummaryExport.isLinkLine("2026-12-18 22:00:00.000\t1797400000000\t" + l));
        T.ok("Spo2GlueTest.un146 is the canonical one", UpdateCheckTest.un146("a\nb      // 0.146.0 X\nc").equals(Spo2GlueTest.un146("a\nb      // 0.146.0 X\nc")) && T.text(TSRC + "Spo2GlueTest.java").contains("static String un146(String t) { return UpdateCheckTest.un146(t); }"));
        // A7 line from files (no database: the strap part says so)
        File tmp = new File(System.getProperty("java.io.tmpdir"), "b146_a7_" + System.nanoTime()); tmp.mkdirs();
        try {
            long bed = System.currentTimeMillis() / 1000L - 86400L, end = bed + 8 * 3600L;      // the files are written now: a night that began a day ago (the reader skips files last written before bed)
            StringBuilder csv = new StringBuilder(Spo2Calc.CSV_HEADER + "\n");
            for (int i = 0; i < 30; i++) csv.append(bed + 3600 + i).append(',').append(500 + i).append(",0.8,0.8,95.5,").append(i < 3 ? -1 : (i < 10 ? 95 : i < 20 ? 96 : 97)).append(",formula not yet checked\n");
            csv.append(bed - 10).append(",1,0.8,0.8,95.5,90,x\n");
            java.nio.file.Files.write(new File(tmp, "spo2_calc.csv").toPath(), csv.toString().getBytes(StandardCharsets.UTF_8));
            java.nio.file.Files.write(new File(tmp, "test_A6_20261218_010000_spo2_calc.csv").toPath(), csv.toString().getBytes(StandardCharsets.UTF_8));
            java.nio.file.Files.write(new File(tmp, "other.csv").toPath(), ((bed + 3600) + ",1,1,1,1,50,x\n").getBytes(StandardCharsets.UTF_8));
            String line = null; Throwable err = null;
            try { line = HealthActivity.phoneSpo2Line(tmp, null, bed, end); } catch (Throwable t) { err = t; }
            T.ok("A7 line with no strap values (no database): 27 night seconds (header, -1 rows, a second before bed, duplicates across files and other files left out), and NO phone value alone (FIX146 review NIT 1) (" + line + (err == null ? "" : " " + err) + ")",
                    line != null && line.contains("27 seconds; the strap gave no 70-100 value on those seconds") && !line.contains("Phone SpO2") && !line.contains("96 %"));
            java.util.TreeMap<Long, Integer> ph = new java.util.TreeMap<>(); Map<Long, Integer> sb = new HashMap<>();
            for (int i = 0; i < 27; i++) { ph.put(bed + 3603L + i, i < 7 ? 95 : i < 17 ? 96 : 97); if (i % 3 != 0) sb.put(bed + 3603L + i, 96); }
            sb.put(bed + 3603L, 50);
            String both = HealthActivity.phoneSpo2Text(ph, sb);
            T.ok("A7 line beside the strap: the phone's median over the same 18 seconds only, the strap's median there (" + both + ")", both != null && both.contains("Phone SpO2 96 % over 18 seconds (formula not yet checked)") && both.contains("beside the strap's own value on the same 18 seconds: 96 %"));
            String none = "?"; try { none = HealthActivity.phoneSpo2Line(tmp, null, end + 10, end + 20); } catch (Throwable t) { none = String.valueOf(t); }
            T.eq("A7 line: none for a night without catch rows", null, none);
        } finally { File[] l = tmp.listFiles(); if (l != null) for (File f : l) java.nio.file.Files.deleteIfExists(f.toPath()); java.nio.file.Files.deleteIfExists(tmp.toPath()); }
        // the export's unknown-frame rows (B2)
        Map<String, Object> st = new HashMap<>();
        st.put(SummaryExport.UNKNOWN_KEY + "20261216", 4); st.put(SummaryExport.UNKNOWN_KEY + "20261218", 7); st.put(SummaryExport.UNKNOWN_KEY + "x", 3); st.put("other", 1); st.put(SummaryExport.UNKNOWN_KEY + "20261217", "9");
        T.eq("unknown frames: stored days in order, from the period's first day, today's live count when higher", "unknown_frames_20261218,12\n", SummaryExport.unknownFrameRows(st, "20261217", "20261218", 12));
        T.eq("unknown frames: every stored day when the period is all", "unknown_frames_20261216,4\nunknown_frames_20261218,7\n", SummaryExport.unknownFrameRows(st, "", "20261218", 5));
        T.eq("unknown frames: today only from the live count", "unknown_frames_20261219,2\n", SummaryExport.unknownFrameRows(null, null, "20261219", 2));
        T.eq("unknown frames: nothing to say", "", SummaryExport.unknownFrameRows(new HashMap<String, Object>(), "", "", 0));
        String se = T.text(SRC + "SummaryExport.java");
        T.ok("export: the rows go into export_info right before it is written, read only, never throwing", se.indexOf("try { info.append(unknownFrameRows(app.getSharedPreferences(UNKNOWN_PREFS, Context.MODE_PRIVATE).getAll(),") > se.indexOf("// 0.146.0 B9EXPORT end")
                && se.indexOf("} catch (Throwable ignored) { }      // 0.146.0 UNKFRAME") < se.indexOf("sink.put(\"mg_export_info.csv\", info.toString());") && "frame_monitor".equals(SummaryExport.UNKNOWN_PREFS));
        System.exit(T.done());
    }
}
