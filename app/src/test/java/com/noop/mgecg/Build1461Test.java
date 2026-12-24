package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (VERSION) NEW. The guards of build 0.146.1 (versionCode 271): (1) un1461 unit cases; (2) every file 0.146.1 touches, main and test, with the 0.146.1 lines out
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   (UpdateCheckTest.un1461) = git c9470fc byte for byte (SHA-256); (3) FILE VERSION 0.146.1 headers on the touched and new files; (4) the 0.146.1 lines send nothing to the strap and write no table;
//   AfeWatch has no Android import; (5) files that must stay untouched, no INTERNET; (6) NO62: SendGate refuses 62, the window probes that read 62 are off; AFE_WATCH is a key-line token;
//   (7) the version 0.146.1 / 271 and its history line above 0.146.0's. Synthetic data only.

// FILE VERSION 0.147.0 (19 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.147.0 / 272.      // (after the 0.146.1 header: that suite checks it starts the file)
// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.148.0 / 273.      // (after the earlier headers: that suite checks its own header starts the file)
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.149.0 / 274.      // (after the earlier headers: an older suite checks its own header starts the file)
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)
import java.nio.charset.StandardCharsets;

public final class Build1461Test {
    private Build1461Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c9470fc (0.146.0)}: with UpdateCheckTest.un1461 applied the file must equal it. */
    static final String[][] BASE_0146 = {
        { "AfeHealthPrefs.java", "52d72342ef4bcc42c55001a25ad626694e4690251e8f85aa1e54df807c5b2b37" },
        { "InReadingProbe.java", "a997667df3502d151bcc494605c8765cd99ea66d420dfae25e10e29fa06c6524" },
        { "MainActivity.java", "d4a869d4be8d12d052170ae2fc91030d5ab3ad0b61d779f404fa0ed4c8731633" },
        { "OpcodeReadProbe.java", "75ca4cc3d4c3a4291f58e46f195f23a6136d8c5a1aae5cb3c5d03449edab54ef" },
        { "SendGate.java", "bf181f51ba0ce9e8ad358b4256e362507169d58203edbf53de51b2399142f919" },
        { "SummaryExport.java", "76999a32db89082eefc39010d672703699b0e5ee00db0049d49055163b06bb11" },
        { "WindowProbe.java", "0018f34777c688c7490872933e9c85bc33f770934a38aa195c580caf1b9dadf0" },
    };
    static final String[][] BASE_0146_TESTS = {
        { "Build144Test.java", "c0579d51a1d3d1f1cbae7885b7633e9c24c1af936174eded0a55b0fcdbf64cd4" },
        { "Build145Test.java", "4687529aa97a5c815b9d52e79fffbfbe499835fd42fa080f8208e011f74a6a90" },
        { "Build146Test.java", "9a78874b5139c732fa468d6fa5b38917e41523225174ba512463788dfc657c72" },
        { "SendGateTest.java", "4bf80f83732c91093f7c16d0600834110faefd2c13a32aee8aacb87015a55896" },
        { "UpdateCheckTest.java", "762f2287678b1f5a95aa34204d98853df96f462e2cb1e55eb52771909f2b8075" },
        { "WindowProbeTest.java", "642a048894fc580a57a1bce995123900a824b64b2602273e3d82e9db80d04e3c" },
    };
    static final String[] NEW_MAIN = { "AfeWatch.java" }, NEW_TESTS = { "AfeWatchTest.java", "Build1461Test.java" };
    /** Must carry no 0.146.1 line: the strap writers, the stored night / day rules, the other read probes, the analysers. */
    static final String[] UNTOUCHED = { "Protocol.java", "DayLog.java", "SleepNight.java", "Spo2Catch.java", "Spo2Glue.java", "AfeApply.java", "AfeHealth.java",
            "AfeReadProbe.java", "StrapRestart.java", "DecodeCheck.java", "HealthActivity.java", "H10Rec.java", "H10Control.java", "DayLogService.java" };
    /** No 0.146.1 line may hold these (a strap write, a table write, a restart). */
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "execSQL", "insert(", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }

    /** The 0.146.1 lines of a file: blocks, tagged lines, was-lines (comments). */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.146.1")) continue;
            if (l.matches("\\s*// 0\\.146\\.1 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.146\\.1 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.146\\.1 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.146.1 ")) { String c = l; int k = c.indexOf("      // 0.146.1 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return b.toString().replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", "");
    }

    public static void main(String[] a) throws Exception {
        T.suite("Build1461Test");
        // (1) un1461
        T.eq("un1461: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un1461("a\nb\n"));
        T.eq("un1461: drops a tagged line and a FILE VERSION 0.146.1 header", "a\nc\n", UpdateCheckTest.un1461("a\nb  // 0.146.1 X\n// FILE VERSION 0.146.1 (x)\nc\n"));
        T.eq("un1461: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.146.0 Y: note\ny",
            UpdateCheckTest.un1461("x\n    // was: orig();      // 0.146.0 Y: note      // 0.146.1 NO62 (was)\n    neu();      // 0.146.1 NO62\ny"));
        T.eq("un1461: drops a begin .. end block", "a\nz", UpdateCheckTest.un1461("a\n    // 0.146.1 AFEWATCH begin\n    int k;\n    // 0.146.1 AFEWATCH end\nz"));
        T.eq("un1461: a 0.146.0 tag is left alone (un146 takes it after)", "a // 0.146.0 X", UpdateCheckTest.un1461("a // 0.146.0 X"));
        T.eq("un146 calls un1461 first", "a", UpdateCheckTest.un146("a\nb      // 0.146.1 X"));
        // (2) strip-back
        for (String[] f : BASE_0146) T.eq(f[0] + " without the 0.146.1 edits = git c9470fc (SHA-256)", f[1], sha(UpdateCheckTest.un1461(T.text(SRC + f[0]))));
        for (String[] f : BASE_0146_TESTS) T.eq("test " + f[0] + " without the 0.146.1 edits = git c9470fc (SHA-256)", f[1], sha(UpdateCheckTest.un1461(T.text(TSRC + f[0]))));
        // (3) headers
        for (String[] f : BASE_0146) T.ok(f[0] + ": FILE VERSION 0.146.1 header", T.text(SRC + f[0]).contains("\n// FILE VERSION 0.146.1 (19 Dec 2026): "));
        for (String[] f : BASE_0146_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.146.1 header", T.text(TSRC + f[0]).contains("\n// FILE VERSION 0.146.1 (19 Dec 2026): "));
        for (String f : NEW_MAIN) T.ok(f + ": new, FILE VERSION 0.146.1 header", T.text(SRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.146.1 (19 Dec 2026): "));
        for (String f : NEW_TESTS) T.ok("test " + f + ": new, FILE VERSION 0.146.1 header", T.text(TSRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.146.1 (19 Dec 2026): "));
        // (4) deny-lists
        for (String[] f : BASE_0146) { String code = tagged(T.text(SRC + f[0])); for (String bad : DENY) T.ok(f[0] + ": no 0.146.1 line holds '" + bad + "'", !code.contains(bad)); }
        String aw = T.text(SRC + "AfeWatch.java");
        T.ok("AfeWatch: no Android import, no strap send, no table write", !aw.contains("import android") && !aw.contains("android.") && !aw.contains("send(") && !aw.contains("execSQL") && !aw.contains("Context"));
        T.ok("MainActivity: afeWatch1461 is called once, after decodeCheck146 in pullWork146", T.text(SRC + "MainActivity.java").contains("            decodeCheck146(c, snap, nowMs);\n            afeWatch1461(c, snap);      // 0.146.1 AFEWATCH"));
        T.ok("MainActivity: windowProbe146 asks off1461 before anything else after copy H", T.text(SRC + "MainActivity.java").contains("        if (BuildConfig.COPY_H) return \"copy H uses no strap\";\n        if (WindowProbe.off1461(plan)) return WindowProbe.OFF1461;"));
        // (5) untouched, no INTERNET
        for (String f : UNTOUCHED) T.ok(f + ": no 0.146.1 line", !T.text(SRC + f).contains("0.146.1"));
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.146.1 line", !man.contains("android.permission.INTERNET") && !man.contains("0.146.1"));
        // (6) NO62 / tokens
        T.ok("SendGate: 62 refused on both paths", !SendGate.allows(62, false) && !SendGate.allows(62, true));
        T.ok("SendGate: the rest of the 0.146.0 list still open (spot: 3, 34, 81, 84, 124, 145)", SendGate.allows(3, false) && SendGate.allows(34, false) && SendGate.allows(81, false) && SendGate.allows(84, false) && SendGate.allows(124, false) && SendGate.allows(145, false));
        T.ok("OpcodeReadProbe / InReadingProbe: allows(62) false (their 62 steps are skipped, not sent), their other GETs still allowed", !OpcodeReadProbe.allows(62) && !InReadingProbe.allows(62) && OpcodeReadProbe.allows(84) && InReadingProbe.allows(84) && InReadingProbe.allows(11));
        T.ok("MainActivity: the guided probe hook refuses an off plan with 3", T.text(SRC + "MainActivity.java").contains("            if (WindowProbe.off1461(kind)) return 3;      // 0.146.1 NO62"));
        T.ok("WindowProbe: WIN / NIGHT17 / STATE off, PACK on", WindowProbe.off1461(WindowProbe.WIN) && WindowProbe.off1461(WindowProbe.NIGHT17) && WindowProbe.off1461(WindowProbe.STATE) && !WindowProbe.off1461(WindowProbe.PACK));
        boolean tok = false; for (String t : SummaryExport.LOG_TOKENS) if ("AFE_WATCH".equals(t)) tok = true;
        T.ok("SummaryExport: AFE_WATCH is a key-line token (and SENDGATE / DECODE_ / CATCH_ still are)", tok && java.util.Arrays.asList(SummaryExport.LOG_TOKENS).containsAll(java.util.Arrays.asList("SENDGATE", "DECODE_", "CATCH_", "SELFTEST", "NIGHT_REBUILD")));
        // (7) version
        String bg = T.text("app/build.gradle");
        // was: T.ok("version 0.146.1, code 271, four names", bg.contains("versionCode 271") && bg.contains("'0.146.1-pro'") && bg.contains("'0.146.1-pro-B'") && bg.contains("'0.146.1-pro-C'") && bg.contains("'0.146.1-pro-H'"));      // 0.147.0 VERSION (was)
        // was: T.ok("version 0.147.0, code 272, four names", bg.contains("versionCode 272") && bg.contains("'0.147.0-pro'") && bg.contains("'0.147.0-pro-B'") && bg.contains("'0.147.0-pro-C'") && bg.contains("'0.147.0-pro-H'"));      // 0.147.0 VERSION: renewed on purpose (0.147.0 / 272)      // 0.148.0 VERSION (was)
        // was: T.ok("version 0.148.0, code 273, four names", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-H'"));      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274, four names", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.153.1, code 280, four names", bg.contains("versionCode 280") && bg.contains("'0.153.1-pro'") && bg.contains("'0.153.1-pro-B'") && bg.contains("'0.153.1-pro-C'") && bg.contains("'0.153.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.153.1 VERSION: renewed on purpose
        T.ok("history: the 0.146.1 line first, the 0.146.0 line under it", bg.indexOf("\n// 0.146.1 (versionCode 271): ") > 0 && bg.indexOf("// 0.146.1 (versionCode 271): ") < bg.indexOf("// 0.146.0 (versionCode 270): "));
        T.ok("build.gradle: no versionCode 270 left in defaultConfig", !bg.contains("targetSdk 34; versionCode 270"));
        System.exit(T.done());
    }
}
