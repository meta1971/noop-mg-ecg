package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.148.0 / 273.
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the per-file counts of 0.144.0 tagged lines read each file with its 0.148.0 lines out (UpdateCheckTest.un148), so a 0.148.0 was-line of a 0.144.0 line is not counted as a new 0.144.0 line.
// FILE VERSION 0.147.0 (19 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.147.0 / 272.
// FILE VERSION 0.146.1 (19 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.146.1 / 271.
// FILE VERSION 0.146.0 (18 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.146.0 / 270 (0.146.0 contains all of 0.145.0; the 0.145.0 history line stays under the 0.146.0 one).
// FILE VERSION 0.145.0 (17 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.145.0 / 269 (0.145.0 supersedes the never-uploaded 0.144.0 and contains all of it; the 0.144.0 history line stays under the 0.145.0 one).
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.149.0 / 274.      // (after the earlier headers: an older suite checks its own header starts the file)
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 0.144.0 (versionCode 268): the build's own guards. (1) un144 (UpdateCheckTest) unit cases; (2) every touched file with the 0.144.0 edits taken out = 0.143.0 (git 49b2ed3) byte for byte, so the
 *  only changes are the tagged lines, the tagged blocks, the was-lines and the FILE VERSION headers; (3) per file the counts and the SHA-256 of those tagged lines (any change fails here and is renewed
 *  on purpose, with the diff read) and a deny-list on them (no BLE, strap command, database or note write: un144 also takes these lines out of the BLE-freeze suites' SHA pins, so this suite owns
 *  that check); (4) the version; (5) HRTEXT (the strap's heart-rate byte against the ECG's) and TEXTS (the corrected words). Run with -Dprint144=1 to print the per-file lines for a renewal. */
public final class Build144Test {
    private Build144Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** {file, SHA-256 of 0.143.0 (git 49b2ed3)}: the file with UpdateCheckTest.un144 applied must equal it. */
    static final String[][] BASE_0143 = {
        { "DayLog.java", "42c45055329a4abb30fe3c7e87b65869d0c9ff6a5529fcd6088f5e9e44fba2e3" },
        { "EcgAux.java", "f72e3fb00878a8a342825fbeddfa8e27cbfed9647136c8c44c28c40c9250d212" },
        { "EcgPage.java", "d10e1876aa86473695f7912b31e257657efee7f96bbf2da240bdcfe8a6d16c53" },
        { "EcgReport.java", "a1a52e09d320e03a5559ff1d876806047a27c02fecbf0f2a3a480f863135fbaf" },
        { "Explain.java", "5f3b636d9119874af8eaa9c2adda5aebb2463c1a9f146f2d14742c3f7b136a8a" },
        { "HealthActivity.java", "ed5b6ba91f566667cd887d4c7ecc9a0f4b3fdad447183aeac68600758671c63e" },
        { "Labels.java", "922165aff318ffde31854a7c5a61362c4ce6b50e222eadb98072e67a2d92d130" },
        { "LeadSheet.java", "a03f85b1663615c41eccff856e67f60a627d6fa8c94354ab6f33d14373e24926" },
        { "Live500.java", "ced4f8f03189372d508c1d7683c233597e452102ad0f7d550ce9e33fa3848f3c" },
        { "NewLookActivity.java", "b961f7ff9e78d9e2ac11b0c52a1e37b3b28fd8b67ac452ca1a651cf4af9ac2b4" },
        { "PulseWave.java", "0256ea75d360db9a607ab592eddaf314ef684578bdae1235d2fe2910206f545b" },
        { "RhythmData.java", "4adfb1543b8124d513f5726df5bcb919085a670ae32e63f4a60f90fd0c79f973" },
        { "SleepChartView.java", "3886117229bdd61c3d9670abcf08b1423e6671b26e1f2bf3e6a1a636aff6903d" },
        { "SleepNight.java", "2bbd61654c82289b36bd4b719a4c64bb20685b25e4411e0278fcfa9a25c17882" },
        { "SleepStagerV3.java", "46cd2f1aec0863148b37ea044673b92f97dc9dfd60d4ffe631b7765cee0fa314" },
        { "StrapData.java", "8624c7259f8de5538ee2ad4cad81f3ceb3aa6fdf0b742b153d48cf1c8a2827ef" },
        { "StrapVerdict.java", "38e4cccf143bcd63359e43b6fa9853249136f93f929797f847f5a6f7adca7933" },
        { "SummaryExport.java", "ed4b42d3728695f0fdf7d4c809f22d3db39be3f90f3628e986dde1edd4a796b1" },
        { "TodayActivity.java", "d440899ff39772b61494d2f090a4b54e05fbf471d4d998b7dd7e459f0a971640" },      // 0.144.0 REVIEWFIX: one SpO2 sentence
        { "WellbeingModel.java", "4d58825162cac4ce1f0159b0ea6a65693c34edbde87ae27533340add7aadaf89" },
        { "XrefMetrics.java", "dd80a4a93ab80dc8cee5f01cc572ca696d8fa0e9d45b2b278db4960e86ecae83" },
    };
    /** New files of this build (no 0.143.0 version). */
    static final String[] NEW_FILES = { "EarlyCue.java", "AfeApply.java", "LeadCombined.java", "LeadCombinedView.java", "EcgRing.java" };
    /** Files this build must not touch (BLE, strap link, protocol, manifest): byte-identical to 0.143.0. */
    static final String[][] UNTOUCHED = {
        { "MainActivity.java", null }, { "DayLogActivity.java", null }, { "Protocol.java", null }, { "StrapLock.java", null }, { "H10Rec.java", null }, { "H10Control.java", null }, { "LeadPull.java", null },
    };
    static final String[] DENY = { "Gatt", "writeCharacteristic", "execSQL", "insertWith", "delete(", "sendCommand", "Protocol.", "putBlob", ".update(", "putString(", "putInt(", "putLong(", "ReadingNotes.put", "LeadStore.put", "BluetoothAdapter", "FileOutputStream", "openFileOutput" };
    /** {file, "headers/tagged/was", SHA-256 (first 16 hex) of the tagged lines}: worked out on the reviewed tree; renew on purpose. */
    static final String[][] TAGGED = {
        { "DayLog.java", "2/3/3", "81eacddfeb531bdf" },
        { "EcgAux.java", "1/1/0", "ed3fb15b95d2c6ec" },
        { "EcgPage.java", "2/18/4", "4551e18f0c1b7d51" },
        { "EcgReport.java", "2/1/1", "f2529a4bcf0afb13" },
        { "Explain.java", "1/1/1", "ab76e75d8cecffc6" },
        { "HealthActivity.java", "2/7/5", "e879850727018ddd" },
        { "Labels.java", "1/16/0", "fd98299c611c07b8" },
        { "LeadSheet.java", "1/64/0", "eb5823fcf2c8c0da" },
        { "Live500.java", "1/3/0", "a70900a802aa0f74" },
        { "NewLookActivity.java", "1/1/1", "c8d3e91cd2a4a99a" },
        { "PulseWave.java", "1/2/2", "2cd43c772d3c4d3a" },
        { "RhythmData.java", "1/1/1", "8cbd62e1e63d11b4" },
        { "SleepChartView.java", "1/1/1", "573de1412f560527" },
        { "SleepNight.java", "3/38/8", "5613c9bb63b3715f" },
        { "SleepStagerV3.java", "1/2/2", "8e13ef35cb1d4484" },
        { "StrapData.java", "1/7/6", "95f89d84fed56c16" },
        { "StrapVerdict.java", "1/1/0", "a2f359aa076fb59f" },
        { "SummaryExport.java", "1/1/1", "fe8f947398c2ec49" },
        { "TodayActivity.java", "1/1/1", "8e4f401e216996c4" },
        { "WellbeingModel.java", "1/1/1", "629ab32ab698401c" },
        { "XrefMetrics.java", "1/2/2", "5b6cde64b6c6c2e3" },
    };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static boolean isWas(String l) { return l.contains("// was: ") && l.matches(".*      // 0\\.144\\.0 [A-Z0-9]+ \\(was\\)$"); }
    /** {headers, tagged lines (incl. block lines), was-lines} and the tagged text (no was-lines, no headers) joined by newlines. */
    static Object[] tagged(String t) {
        int h = 0, g = 0, w = 0; boolean in = false; StringBuilder code = new StringBuilder();
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.144.0")) { h++; continue; }
            boolean b = l.matches("\\s*// 0\\.144\\.0 [A-Z0-9]+ begin\\s*"), e = l.matches("\\s*// 0\\.144\\.0 [A-Z0-9]+ end\\s*");
            if (b) in = true;
            if (isWas(l)) { w++; continue; }
            if (in || l.contains("// 0.144.0 ")) { g++; code.append(l).append('\n'); }
            if (e) in = false;
        }
        return new Object[] { h, g, w, code.toString() };
    }

    public static void main(String[] args) throws Exception {
        T.suite("Build144Test");
        boolean print = "1".equals(System.getProperty("print144"));
        // ---- (1) un144
        T.eq("un144: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un144("a\nb\n"));
        T.eq("un144: drops a tagged line and a FILE VERSION 0.144.0 header", "a\nc\n", UpdateCheckTest.un144("a\nb  // 0.144.0 X\n// FILE VERSION 0.144.0 (x)\nc\n"));
        T.eq("un144: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.121.0: note\ny", UpdateCheckTest.un144("x\n    // was: orig();      // 0.121.0: note      // 0.144.0 RULE16 (was)\n    neu();      // 0.144.0 RULE16\ny"));
        T.eq("un144: drops a begin .. end block", "a\nz", UpdateCheckTest.un144("a\n    // 0.144.0 COMBINED begin\n    int k;\n    // 0.144.0 COMBINED end\nz"));
        T.eq("un144: a 0.142.0 tag is left alone", "a // 0.142.0 X", UpdateCheckTest.un144("a // 0.142.0 X"));
        T.eq("un144: a was-line of another build is left alone", "    // was: x();      // 0.141.0 BREATHV2 (was)", UpdateCheckTest.un144("    // was: x();      // 0.141.0 BREATHV2 (was)"));

        // ---- (2) every touched file strips back to 0.143.0
        for (String[] f : BASE_0143) T.eq(f[0] + " without the 0.144.0 edits = 0.143.0 (SHA-256)", f[1], sha(UpdateCheckTest.un144(T.text(SRC + f[0]))));
        for (String f : NEW_FILES) T.ok(f + ": new, with its FILE VERSION 0.144.0 header", T.text(SRC + f).contains("// FILE VERSION 0.144.0 (17 Dec 2026): ("));
        // ---- (3) counts, deny-list and the tagged text per file
        for (String[] f : TAGGED) {
            // was: Object[] g = tagged(T.text(SRC + f[0])); String counts = g[0] + "/" + g[1] + "/" + g[2], code = (String) g[3];      // 0.148.0 VERSION (was)
            Object[] g = tagged(UpdateCheckTest.un148(T.text(SRC + f[0]))); String counts = g[0] + "/" + g[1] + "/" + g[2], code = (String) g[3];      // 0.148.0 VERSION
            if (print) System.out.println("        { \"" + f[0] + "\", \"" + counts + "\", \"" + sha(code).substring(0, 16) + "\" },");
            T.eq(f[0] + ": FILE VERSION headers / tagged lines / was-lines", f[1], counts);
            if (!f[2].isEmpty()) T.eq(f[0] + ": the 0.144.0 tagged lines are exactly the reviewed ones (SHA-256)", f[2], sha(code).substring(0, 16));
            String strip = code.replaceAll("(?m)^\\s*//.*$", "");
            for (String bad : DENY) T.ok(f[0] + ": no 0.144.0 tagged line holds '" + bad + "'", !strip.contains(bad));
        }
        T.eq("every touched file is listed in both tables", BASE_0143.length, TAGGED.length);
        for (String f : NEW_FILES) { String code = T.text(SRC + f).replaceAll("(?m)^\\s*//.*$", ""); for (String bad : DENY) T.ok(f + ": holds no '" + bad + "'", !code.contains(bad)); }
        for (String[] u : UNTOUCHED) T.ok(u[0] + ": no 0.144.0 line (BLE / link / protocol untouched)", !T.text(SRC + u[0]).contains("0.144.0"));
        T.ok("AndroidManifest: no INTERNET permission, no 0.144.0 line", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET") && !T.text("app/src/main/AndroidManifest.xml").contains("0.144.0"));

        // ---- (4) version
        String bg = T.text("app/build.gradle");
        // was: T.ok("version 0.144.0, code 268, three names", bg.contains("versionCode 268") && bg.contains("'0.144.0-pro-C'") && bg.contains("'0.144.0-pro-B'") && bg.contains("'0.144.0-pro'"));      // 0.145.0 VERSION (was)
        // was: T.ok("version 0.145.0, code 269, four names (0.145.0 VERSION: renewed on purpose)", bg.contains("versionCode 269") && bg.contains("'0.145.0-pro-H'") && bg.contains("'0.145.0-pro-C'") && bg.contains("'0.145.0-pro-B'") && bg.contains("'0.145.0-pro'"));      // 0.145.0 VERSION      // 0.146.0 VERSION (was)
        // was: T.ok("version 0.146.0, code 270, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 270") && bg.contains("'0.146.0-pro-H'") && bg.contains("'0.146.0-pro-C'") && bg.contains("'0.146.0-pro-B'") && bg.contains("'0.146.0-pro'"));      // 0.146.0 VERSION      // 0.146.1 VERSION (was)
        // was: T.ok("version 0.146.1, code 271, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 271") && bg.contains("'0.146.1-pro-H'") && bg.contains("'0.146.1-pro-C'") && bg.contains("'0.146.1-pro-B'") && bg.contains("'0.146.1-pro'"));      // 0.146.1 VERSION: renewed on purpose (0.146.1 / 271)      // 0.147.0 VERSION (was)
        // was: T.ok("version 0.147.0, code 272, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 272") && bg.contains("'0.147.0-pro-H'") && bg.contains("'0.147.0-pro-C'") && bg.contains("'0.147.0-pro-B'") && bg.contains("'0.147.0-pro'"));      // 0.147.0 VERSION: renewed on purpose (0.147.0 / 272)      // 0.148.0 VERSION (was)
        // was: T.ok("version 0.148.0, code 273, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro-H'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro'"));      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro-H'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro-H'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro-H'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro-H'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names (0.146.0 VERSION: renewed on purpose)", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro-H'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        T.ok("history: the 0.144.0 line first, the 0.143.0 line under it", bg.indexOf("\n// 0.144.0 (versionCode 268): ") > 0 && bg.indexOf("// 0.144.0 (versionCode 268): ") < bg.indexOf("// 0.143.0 (versionCode 267): "));
        String hl = bg.substring(bg.indexOf("// 0.144.0 (versionCode 268): "), bg.indexOf('\n', bg.indexOf("// 0.144.0 (versionCode 268): ")));
        for (String w : new String[] { "Look deeper on all fronts", "RULE16", "EARLYCUE", "HRTEXT", "AFEAPPLY", "TEXTS", "COMBINED", "ECGRING", "FREEZE", "KNOWN RISKS", "night rule 16" })
            T.ok("history line names '" + w + "'", hl.contains(w));

        // ---- (5a) HRTEXT: the strap's heart-rate byte against the ECG's own (text only)
        String a1 = Labels.strapCheck(1, 70, 0, 35);
        T.ok("strapCheck(1, 70, 0, 35): both rates named (" + a1 + ")", a1.contains("70 bpm") && a1.contains("35 bpm") && a1.contains("counted extra beats"));
        T.eq("strapCheck(1, 64, 0, 62): today's text (within 5 bpm)", Labels.strapCheck(1, 64, 0), Labels.strapCheck(1, 64, 0, 62));
        T.eq("strapCheck(1, 64, 0, 0): unknown ECG rate: today's text", Labels.strapCheck(1, 64, 0), Labels.strapCheck(1, 64, 0, 0));
        T.eq("strapCheck(1, 64, 0, 59): exactly 5 bpm: today's text", Labels.strapCheck(1, 64, 0), Labels.strapCheck(1, 64, 0, 59));
        T.ok("strapCheck(1, 64, 0, 58): 6 bpm: the sentence", Labels.strapCheck(1, 64, 0, 58).length() > Labels.strapCheck(1, 64, 0).length());
        T.ok("strapCheck(6, 81, 0, 62): inconclusive gets the sentence too", Labels.strapCheck(6, 81, 0, 62).startsWith(Labels.strapCheck(6, 81, 0)) && Labels.strapCheck(6, 81, 0, 62).contains("The strap counted 81 bpm; the ECG shows 62 bpm"));
        T.ok("strap byte lower than the ECG: 'missed beats'", Labels.strapCheck(1, 50, 0, 72).contains("probably missed beats"));
        T.eq("no verdict (code 0): no sentence", Labels.strapCheck(0, 70, 0), Labels.strapCheck(0, 70, 0, 35));
        T.ok("the strap's own words come first, unchanged, the sentence after them (0.144.0 REVIEWFIX: was a tautology)", Labels.strapCheck(1, 70, 0, 35).startsWith(Labels.strapCheck(1, 70, 0)) && Labels.strapCheck(1, 70, 0).startsWith(StrapVerdict.category(1, 70)));
        T.ok("describe research: '; strap HR byte 70 vs ECG 35 bpm'", StrapVerdict.describe(1, 70, 0, 35).equals(StrapVerdict.describe(1, 70, 0) + "; strap HR byte 70 vs ECG 35 bpm"));
        T.eq("describe within 5 bpm: today's text", StrapVerdict.describe(1, 64, 0), StrapVerdict.describe(1, 64, 0, 62));
        T.eq("ecgHr: NaN -> 0, 0.857 s -> 70", "0/70/0", Labels.ecgHr(Double.NaN) + "/" + Labels.ecgHr(0.857) + "/" + Labels.ecgHr(0));
        T.ok("strapHrOff: a byte of 0 or 1 is not a rate", !Labels.strapHrOff(0, 60) && !Labels.strapHrOff(1, 60));
        String er = noWas(T.text(SRC + "EcgReport.java"));      // 0.144.0 REVIEWFIX (review 144 finding 1)
        T.ok("report row: the sentence uses the heart rate the report shows (showHr), none on a grade-D reading", er.contains("Labels.strapHrNote(strip.strapHr, showHr ? (int) Math.round(hrShown) : 0)") && !er.contains("Labels.strapHrNote(strip.strapHr, Double.isNaN(reportHr(r))"));
        T.ok("describe() and the no-SpO2 line carry the corrected numbers (review 144 NITs)", noWas(T.text(SRC + "SleepNight.java")).contains("it waits at least 10.5 min of stillness") && !noWas(T.text(SRC + "SleepNight.java")).contains("it waits about 10 min") && noWas(T.text(SRC + "TodayActivity.java")).contains("about 20 minutes after its sleep state starts, then every 20 minutes while it stays in sleep"));

        // ---- (5b) TEXTS: the corrected words
        T.ok("sleep chart: state 3 is 'up (after a body movement)', not 'arm movement'", noWas(T.text(SRC + "SleepChartView.java")).contains("\"up (after a body movement)\"") && !noWas(T.text(SRC + "SleepChartView.java")).contains("arm movement"));
        for (String f : new String[] { "SleepNight.java", "DayLog.java", "SleepChartView.java" }) T.ok(f + ": no 'arm movement' left (was-lines aside)", !noWas(T.text(SRC + f)).contains("arm movement"));
        String dl = noWas(T.text(SRC + "DayLog.java"));
        T.ok("night report: movement alone, 10.5-min stillness wait, up lasts 13.5 min (10.5 when it ends in awake)", dl.contains("The strap's states come from movement alone, not heart rate: it calls sleep after at least 10.5 minutes of stillness") && dl.contains("lasts at least 13.5 minutes when sleep resumes after it (at least 10.5 when it ends in awake"));
        T.ok("night report: rule 16 in words", dl.contains("quiet still or up stretches of under 3 hours credited (wrist still, little walking, heart rate within 3 bpm of the sleep heart rate around them)"));
        String ha = noWas(T.text(SRC + "HealthActivity.java"));
        T.ok("Sleep page: the 30-min / 6-bpm sentence is gone, rule 16 said (0.144.0 REVIEWFIX: walking min(5 %, 90 s) in words)", !ha.contains("30 minutes or less inside the night") && ha.contains("quiet STILL or UP stretches of under 3 hours inside the night (wrist still, walking in at most 5 % of it and never more than 90 s, heart rate within 3 bpm of your sleep heart rate in the 30 minutes either side)"));
        T.ok("Sleep page: movement alone, the up state's length, the placement note", ha.contains("which it works out from movement alone") && ha.contains("lasts at least 10.5 minutes, 13.5 when sleep resumes after it") && ha.contains("Where the strap sits changes the night"));
        T.eq("SETTLE_NOTE: at least 10.5 minutes", "The strap waits at least 10.5 minutes of stillness before it calls sleep, so this is not how fast you fell asleep.", SleepNight.SETTLE_NOTE);
        T.ok("SpO2 schedule in words (Explain, Strap data)", noWas(T.text(SRC + "Explain.java")).contains("19.5 minutes after the strap's sleep state starts, then every 20 minutes while it stays in sleep") && noWas(T.text(SRC + "StrapData.java")).contains("19.5 min after it starts, then every 20 min"));
        String sd = noWas(T.text(SRC + "StrapData.java"));
        T.ok("Strap data: bytes 106 / 107 as two photocurrents, not one 'Detector level'", sd.contains("\"Green light, slot B / A\"") && !sd.contains("\"Detector level\""));
        T.ok("Strap data: pulse strength relative to the light, gain word = the request, snapshots 40 s every 20 min", sd.contains("relative to the light level (perfusion-like, about 1 count per dB)") && sd.contains("(requested; the sensor chip may apply other values") && sd.contains("40 s a snapshot, every 20 min (15 after a forced one)"));
        T.ok("XrefMetrics: '7 to 9 s' in the settle text, '7 s' kept in the arousal text, LAG_S 7", XrefMetrics.HOW_AROUSAL.contains("7 s") && XrefMetrics.LAG_S == 7 && noWas(T.text(SRC + "XrefMetrics.java")).contains("trails about 7 to 9 s"));
        T.ok("PulseWave: byte 21 burst counter, 22 always 0; byte 82 a still gate", noWas(T.text(SRC + "PulseWave.java")).contains("21 burst counter") && noWas(T.text(SRC + "PulseWave.java")).contains("a still / usable gate, not a waveform check"));
        System.exit(T.done());
    }

    /** The text without its 0.144.0 was-lines (what the app now holds). */
    static String noWas(String t) { List<String> k = new ArrayList<>(); for (String l : t.split("\n", -1)) if (!isWas(l)) k.add(l); return String.join("\n", k); }
}
