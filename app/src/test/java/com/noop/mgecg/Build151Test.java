package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the header check of the 0.151.0 files reads them without the 0.151.1 edits, renewed on purpose.
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION, FREEZE) NEW. The guards of build 0.151.0 (versionCode 276) over main 0.150.0 (git eb20c78):
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) SleepNight.java is held to git eb20c78 without its 0.151.1 lines (the shown skin range), renewed on purpose; the other frozen files as before.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) the files 0.151.0 did not touch are compared with their 0.151.1 lines out.
//   (1) STRIP-BACK: every file 0.151.0 touches, main and test, with its 0.151.0 lines out (UpdateCheckTest.un151) = git eb20c78 byte for byte (SHA-256; the tables are made by a script from git, never by hand);
//   build.gradle without the 0.151.0 history line and with its two version lines put back, and the manifest without its marked blocks (ManifestPinTest.un151) likewise; every file with a 0.151.0 line is in a table
//   or in the list of new files, and every new file starts with the 0.151.0 header; (2) FREEZE: NIGHT_RULE 18 / REST_RULE 8, no INTERNET, the same permissions, no strap command, no database write, no table or
//   column in any 0.151.0 line or new file, the strap's protocol files unchanged, the H10 gets no request it did not get before; (3) the assets; (4) what may delete: the belt's recording only by H10MemRaw's rule.
//   Synthetic data only.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

public final class Build151Test {
    private Build151Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/", AS = "app/src/main/assets/", TAG = "// 0.151" + ".0 ", HEAD = "// FILE VERSION 0.151" + ".0 (23 Dec 2026): ";
    /** {file, SHA-256 at git eb20c78 (0.150.0)}. */
    static final String[][] BASE_MAIN = {
        // TABLE MAIN begin
        { "AladinResultReceiver.java", "58c3bb5a9a9ab96fd369111f4dd28a9b779f2f66de31ca470dc46415a1ce9ef6" },
        { "BaselineStore.java", "bf843ba40d356c588ec8a789b47008f138d7dd97dca58d7e8055124b1c9f1f14" },
        { "Daily.java", "2ec0954a60e68b39c679ba16078dd15ac6efc91c2503d3be148e4dc8dae6a46b" },
        { "DayLog.java", "2e43feb05de7d2b586e3c1f56cfdb5776cf24910c60d6d36ce46c998e7e5ec4c" },
        { "DayLogActivity.java", "29c15db5fc4d53f37e1946503ead8eabf05396ca4a87a5a95fe56254a7fbe052" },
        { "DoctorPage.java", "8bcddfbfdb899a8fa7b2dd1804e43d02e646752dbdf36f87c5fca1ae6c1df685" },
        { "EcgBar.java", "ccf56aae7a74741e0efd736a9a72888edecb3def9a7b2f0dcfc542cc7a740c56" },
        { "EcgBoard.java", "816218fff17ee4f14bf73068d920d38312b7371d544abdcc6c774538b6c5877e" },
        { "EcgExport.java", "3ff353f59c8354ed75bc0b6d9466c522056cece99eb227c5feff90a2bd83ae59" },
        { "EcgOpinion.java", "b72e902adf9869db60b509599707bc940e3293203b82808679ba0695f13d0dc5" },
        { "EcgPage.java", "61e0affcb2d57670dee3b503a6e064d38d7de1db548ae3631220b07da8ea629a" },
        { "EcgR16Analyzer.java", "cf03e872d30c66fd5baf1c181a92c52f942f4dcc44de4176245266ee94ce50d4" },
        { "EcgReport.java", "92548340deb6569de2a34240ce0dfc84270ae1e7c2ad015a1528111f6fa355bf" },
        { "EcgWidget.java", "fa50f747597e2d78d16c4d6e7952843b26a3cb22bf92b4e8290496d0c53b05cc" },
        { "ExportCatalog.java", "875de77bed2a066311bd9f5685f0385db39b470507302177a5dbaac017b24837" },
        { "H10Rec.java", "59fedab13a28833e1c3e70604b6ed634f9e28997904bce1835ad25c397abb1e0" },
        { "HealthActivity.java", "3c94a8e0585b8bc4c4b4f0c1acc411dc067ee5dc6e9bc122974f79a1b1a2e321" },
        { "HrvScreen.java", "1f68f7aea6df14e1fe9bfc42db519e19ce7e1291acb718d176ba71597d1523a6" },
        { "LeadPage.java", "200de3955043c12f2d44c7f603521de609caa461a7b04b6fc4e60ecc7c750af0" },
        { "LeadRun.java", "1af7c95e82a39fc33f080df16ddf5262a84a05f77666284f3332c9636c183f46" },
        { "LeadSheet.java", "4a965c29710cf67146997c8c874b344357f57986bac520161b0b640429a98a64" },
        { "MainActivity.java", "fb344ac906e2d237b204d37bd8f11414e4b081dbdc79c52e7250b975e856d70d" },
        { "NewLookActivity.java", "6385bed7aead935f38f052dc961ee63ab40c7b94746b47009fd5ae77bf650d80" },
        { "OnePage.java", "a46bd6859b85d0431cb3e7865e822130c1a5b6c3f7f57f5b680c1d7f106d44fd" },
        { "ProPdf.java", "bcfb77d50d063bf570204097ac590f6c399a8a54d52ceb01ca655a963b4a2de7" },
        { "ProReportMaker.java", "8d0b858d938561cc908495864800097b7eb617880a389cbf35aa4437cc4d067d" },
        { "ReadingSummary.java", "99e1203bb389834d8d1f8885d3acb7b2597b54cf674baa41a597448696c6ce81" },
        { "ReadingTag.java", "123c2d69b73ed97e0861e25a52349301bf2ca2403d8533028ff9cba2a0429262" },
        { "ReadingsActivity.java", "3b5552da65468ae1be89ed7ac6b6db7b9c8fac98af3bfcfd2a9c3f13afc437ab" },
        { "ReadingsLib.java", "86f5eb2b0728d3964454e97fcbce88b77a3b2885120471ffa5ecb100b8e8fac1" },
        { "ReportActivity.java", "e20a59a8dd6d5233c295325b5779394f8d1929365f25fecae5c45b6671b9547d" },
        { "RhythmActivity.java", "22c22eb9269e1e98a7f6c993184b646ec9736e9efb8861121dbf7f11f9e78a32" },
        { "RhythmStatement.java", "c05c861350e9e6c17d3c8bf11ef848e06b9aa850623071b299dcf42da3c4e8c9" },
        { "Rockport.java", "5c51a387368597065ce960c8ef068448b562d8904c28545290c20ed5977926a1" },
        { "SelfTest.java", "c5810e3506b49dc06328977f7cd538134963a9275dc402952708fb6851f1b039" },
        { "SelfTestLogic.java", "06463b1df22355204da2398869a1ab9e874e522596740458960e8d2178c24a49" },
        { "SimLabSheet.java", "ab34fefd5f816e795463c7a2c9f554e74d384d95e9f0f2f89c41e48e92069e21" },
        { "StripActivity.java", "4dda27ad52d509c8a687a5e6d8458a9fcf9f199b8e1e4dd5d8615f8cd851548b" },
        { "StripLandActivity.java", "ce4530faa14582afa8ae85b1ae09009fac336b7e27ea431301a1dceb27b5ff2a" },
        { "SummaryExport.java", "d43a7c1646e2f9f675f097093fa30bb49e012d9ea1c82872af35a0c45b155098" },
        { "TermuxBridge.java", "a42ba241f6d98da8641fde03b9f232c2e26cebdffed3ca72fcb4846b99c85591" },
        { "TrendsScreen.java", "d9f3907a6de4f7372d15ac3c040d7d3933a7024fcdae9aabeddba8cb838f6f75" },
        // TABLE MAIN end
    };
    static final String[][] BASE_TESTS = {
        // TABLE TESTS begin
        { "Build144Test.java", "1c4608b199e83178ecc357dc646acca3a3949bef399492f02c97bfcb873a11c4" },
        { "Build145Test.java", "1c2ac9a103fbb6077aaa98d1fd23002e8be52795c87f42867fcbd1335e3de8ff" },
        { "Build1461Test.java", "6a8bf6e0bb57f2c30a94b0e1a6e7af40898c99353e1859931a4b62aa39faab6d" },
        { "Build146Test.java", "ef465a2b47d1bace539d617b139045675e311ed8b6fd64c7a6105660b9dc6293" },
        { "Build147Test.java", "948e8aa1f11de662f7b8fbd2f9dc178be9b1936435c46bd5faed417d4a246405" },
        { "Build148Test.java", "1efba9e283282c060cde30f80bcc5e1a8de6e0fa7f9df46b1407a462a3e04947" },
        { "Build149Test.java", "7c6b4b28d0efcfef8e5abb1c5dcd1053fa7fa9154927e0167a411c359021792c" },
        { "Build150Test.java", "097618b035220f2e37862888f0dfe6f338b661832dbb804d05e69daa2ce6e674" },
        { "ManifestPinTest.java", "c360add064a077b071bfafbe63df4c917bff39611f775edd80b7be0616d44a88" },
        { "NoDeleteGuardTest.java", "4bf9628eb9f9eacb7e2ecee01170d5fc9f2eb5cb1cfe59bc97ef63b38113296f" },
        { "Owed147ExportTest.java", "6fa0dc7a1fb60c7ea3d59b7889830f240f395607a647177e19d841dab7867528" },
        { "P149Test.java", "7427c79ca7f5b9c8166d825d26e8d551a06e4b77c8caabd07796a595cb61b97f" },
        { "Pin166Test.java", "63476420b4b57429007fd7d46af432faeeb1b0fe6f3115101833397788233cee" },
        { "Rhythm150Test.java", "0dbb8815b28ce9e9f1082e114b2ef1d914bb1229b20cb5bc44e9ecc5a3f586b0" },
        { "Sleep150Test.java", "cfbf5eb5b68e7626ba3477f207e5e3922536614082cb7b07e93e496e08de4367" },
        { "UpdateCheckTest.java", "e0fe677e80afcad130c74338dd31cd4d1b8105a8e2b3db0cbda0606e2e2e7d6c" },
        { "WaveBounds149Test.java", "f6a26587ae40989ac0a5c190b80b0852d21518754705f8f14e73b14a51895c44" },
        // TABLE TESTS end
    };
    static final String[] NEW_MAIN = {
        // NEW MAIN begin
        "ActiveRule151.java", "ActivityBefore151.java", "CellCue.java", "ChestAcc.java", "FindRows.java", "GuessModel.java", "GuessPage.java", "GuessStore.java", "H10AutoRule.java",
        "H10MemRaw.java", "HrGuards.java", "HrvBand.java", "LeadCompare.java", "LeadComparePage.java", "LeadH10Auto.java", "LightActivity.java", "LightBeats.java", "LightBuild.java",
        "LightData.java", "LightGate.java", "LightPages.java", "MglFrames.java", "MglPack.java", "MglRun.java", "NightChest.java", "NightChestArt.java", "NightChestCard.java",
        "OwnFile.java", "RunCheck.java", "RunCheckLog.java", "RunUi.java", "RunsToDo.java", "RunsToDoPage.java", "SafeWords151.java", "SelfCheck.java", "SelfCheckActivity.java",
        "SelfCheckModel.java", "SelfCheckService.java", "TagChips151.java", "WalkDist.java",
        // NEW MAIN end
    };
    static final String[] NEW_TESTS = {
        // NEW TESTS begin
        "Build151Test.java", "EcgSafe151Test.java", "GuessModel151Test.java", "H10Mem151Test.java", "Light151Test.java", "LightBeats151Test.java", "MglRefTool.java", "NightChest151Test.java",
        "Repairs151Test.java", "Runs151Test.java", "SelfCheck151Test.java", "WalkDist151Test.java",
        // NEW TESTS end
    };
    /** Not touched by 0.151.0: what the strap and the H10 are told, how a night is staged, what the database holds besides DayLog. {file, SHA-256 at git eb20c78}. */
    static final String[][] FROZEN = {
        // FROZEN begin
        { "Protocol.java", "f4852f0b62dd395af0dbe65259b7a6073612088407d30157451a7e578293ea5f" },
        { "SendGate.java", "fa7821060097d55f736707172b403d0738b206e4b4f9faba3bb38dd98947f67d" },
        { "StrapDecode.java", "99d6eafe39c991efda426de7e5a79c20ee0caf264b455d420e0a1961dd542af1" },
        { "StrapRestart.java", "f36d4fc2d17cba849fdfd3004ef9fc8359edd7bdafbd568326d05f8c5741178b" },
        { "H10Psftp.java", "f3e672ad3d9a830e750e67f2992944213e3985e67de8d1901d27a4c6b83088d2" },
        { "SleepNight.java", "d4008690a38514aacb39ed62ed55462001fee96d1a43adbb56c5064cd68e7068" },
        { "Stager2.java", "06d07817f9c7ccadf3325ee6682629002093c95220eb0d15db3156592089b85a" },
        { "SleepStagerV3.java", "585a9624eaa48c6f14247dad9f56532813350007116c115ac8549c260f72bdec" },
        { "RhythmData.java", "e59fae33c2af35a23a0b6c502087ed66ee10b019c87e542b61d222fbde7a878f" },
        { "Live500.java", "2278658f29fd526713de8aa19016d998dd4778ae7c10087e62405b3f5f977362" },
        { "LeadPull.java", "7864c2c4abf471ea26cd33f54c1443b8f6e0cd1c6863a0719e82e601269efe4f" },
        { "ActivityStore.java", "a44d28f2ed49fabc361e8462821a5980096921d77034d58bbc1e13b52c252f41" },
        { "Backup.java", "298b40ed5e1fcd1c9ea3d957469b142936bb039cfed419bbd5dee7350f0db632" },
        // FROZEN end
    };
    // BASES begin
    static final String GRADLE_0150 = "e41e303e7bec015b41fe3f23e953b3ef08eab322ec880c67efe3be2581a627c9", MANIFEST_0150 = "d863268b5ac651bb86e25bbb96a3148452966c8fcef1d6c2562974f0f7c83295";
    // BASES end
    static final String[] SQL = { "execSQL", "CREATE TABLE", "ALTER TABLE", "DROP TABLE", "DELETE FROM", ".insert(", "insertWith", "insertOrThrow", ".update(DayLog", "getWritableDatabase", "OPEN_READWRITE" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static boolean in(String[][] t, String f) { for (String[] r : t) if (r[0].equals(f)) return true; return false; }
    /** The code of every 0.151.0 line of a file: tagged lines and block lines, without was-lines, headers and comments. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            String s = l.trim();
            if (l.startsWith(HEAD.substring(0, 23)) || l.matches(".*      // 0\\.151\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (s.matches("// 0\\.151\\.0 [A-Z0-9]+ begin")) { in = true; continue; }
            if (s.matches("// 0\\.151\\.0 [A-Z0-9]+ end")) { in = false; continue; }
            int k = l.indexOf(TAG); if (!in && k < 0) continue;
            b.append(!in ? l.substring(0, k) : l).append('\n');
        }
        return Build149Test.noComments(b.toString());
    }
    static String permissions(String man) {
        TreeSet<String> o = new TreeSet<>(); java.util.regex.Matcher m = java.util.regex.Pattern.compile("<uses-permission[^>]*android:name=\"([^\"]+)\"").matcher(man); while (m.find()) o.add(m.group(1)); return o.toString();
    }

    public static void main(String[] a) throws Exception {
        T.suite("Build151Test");
        // (1) strip-back
        T.eq("un151 called first by un150 (and so by every older chain)", "a", UpdateCheckTest.un144("a\nb      " + TAG + "V"));
        for (String[] f : BASE_MAIN) T.eq(f[0] + " without the 0.151.0 edits = git eb20c78 (SHA-256)", f[1], sha(UpdateCheckTest.un151(T.text(SRC + f[0]))));
        for (String[] f : BASE_TESTS) T.eq("test " + f[0] + " without the 0.151.0 edits = git eb20c78 (SHA-256)", f[1], sha(UpdateCheckTest.un151(T.text(TSRC + f[0]))));
        // was: for (String[] f : FROZEN) T.eq(f[0] + ": not touched, = git eb20c78 (SHA-256)", f[1], sha(T.text(SRC + f[0])));      // 0.151.1 DATAFIX (was)
        for (String[] f : FROZEN) T.eq(f[0] + ": not touched, = git eb20c78 (SHA-256)", f[1], sha(UpdateCheckTest.un1511(T.text(SRC + f[0]))));      // 0.151.1 DATAFIX: renewed on purpose, a file 0.151.1 edits (ActivityStore.java) is compared with those lines out
        String bg = T.text("app/build.gradle"), man = T.text("app/src/main/AndroidManifest.xml");
        // was: { List<String> g = new ArrayList<>(); int n = 0; for (String l : bg.split("\n", -1)) if (l.startsWith("// 0.151" + ".0 (versionCode 276): ")) n++; else g.add(l);      // 0.151.1 VERSION (was)
        // was: { List<String> g = new ArrayList<>(); int n = 0; for (String l : bg.split("\n", -1)) if (l.startsWith("// 0.151" + ".0 (versionCode 276): ")) n++; else if (!l.startsWith("// 0.151" + ".1 (versionCode 277): ")) g.add(l);      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        { List<String> g = new ArrayList<>(); int n = 0; for (String l : bg.split("\n", -1)) if (l.startsWith("// 0.151" + ".0 (versionCode 276): ")) n++; else if (!l.startsWith("// 0.151" + ".1 (versionCode 277): ") && !l.startsWith("// 0.153" + ".0 (versionCode 279): ") && !l.startsWith("// 0.153" + ".1 (versionCode 280): ") && !l.startsWith("// 0.154" + ".0 (versionCode 281): ") && !l.startsWith("// 0.155" + ".0 (versionCode 282): ")) g.add(l);      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
          T.eq("build.gradle: one 0.151.0 history line", 1, n);
          // was: T.eq("build.gradle without it, the two version lines put back = git eb20c78", GRADLE_0150, sha(String.join("\n", g).replace("targetSdk 34; versionCode 276", "targetSdk 34; versionCode 275").replace("'0.151.0-pro", "'0.150.0-pro"))); }      // 0.151.1 VERSION (was)
          // was: T.eq("build.gradle without it, the two version lines put back = git eb20c78", GRADLE_0150, sha(String.join("\n", g).replace("targetSdk 34; versionCode 277", "targetSdk 34; versionCode 275").replace("'0.151.1-pro", "'0.150.0-pro"))); }      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          T.eq("build.gradle without it, the two version lines put back = git eb20c78", GRADLE_0150, sha(String.join("\n", g).replace("targetSdk 34; versionCode 282", "targetSdk 34; versionCode 275").replace("'0.155.0-pro", "'0.150.0-pro"))); }      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        T.eq("AndroidManifest.xml without its marked 0.151.0 blocks = git eb20c78", MANIFEST_0150, sha(ManifestPinTest.un151(man)));
        String[][] dirs = { { SRC, "" }, { TSRC, "test " } };
        for (int k = 0; k < 2; k++) {
            java.io.File[] all = T.repo(dirs[k][0]).listFiles(); StringBuilder w = new StringBuilder(), h = new StringBuilder(); String[][] base = k == 0 ? BASE_MAIN : BASE_TESTS; List<String> neu = Arrays.asList(k == 0 ? NEW_MAIN : NEW_TESTS);
            if (all != null) for (java.io.File x : all) { String nm = x.getName(); if (!nm.endsWith(".java")) continue; String t = T.text(dirs[k][0] + nm); boolean n = neu.contains(nm);
                if (!n && !in(base, nm) && (t.contains(TAG) || t.contains(HEAD))) w.append(' ').append(nm);
                // was: if (n && !t.startsWith("package com.noop.mgecg;\n\n" + HEAD)) h.append(' ').append(nm); }      // 0.151.1 ASK (was)
                if (n && !UpdateCheckTest.un1511(t).startsWith("package com.noop.mgecg;\n\n" + HEAD)) h.append(' ').append(nm); }      // 0.151.1 ASK: a file new in 0.151.0 may carry a 0.151.1 header above its own
            T.eq("every " + dirs[k][1] + "file with a 0.151.0 line is strip-checked or listed as new", "", w.toString()); T.eq("every new " + dirs[k][1] + "file starts with the 0.151.0 header", "", h.toString());
            for (String f : neu) T.ok(dirs[k][1] + f + ": there, and not in the strip table", T.repo(dirs[k][0] + f).isFile() && !in(base, f));
        }
        // (2) FREEZE
        T.ok("night rule 18, rest rule 8", DayLog.NIGHT_RULE == 18 && RhythmData.REST_RULE == 8);
        T.ok("no INTERNET, no network state", !man.contains("android.permission.INTERNET") && !man.contains("ACCESS_NETWORK_STATE"));
        T.eq("the same permissions as without the 0.151.0 blocks", permissions(ManifestPinTest.un151(man)), permissions(man));
        { java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?s)<!-- 0\\.151\\.0 ([A-Z0-9]+) begin -->(.*?)<!-- 0\\.151\\.0 \\1 end -->").matcher(man); StringBuilder p = new StringBuilder(); int n = 0;
          while (m.find()) { n++; String x = m.group(2); T.ok(m.group(1) + ": nothing exported, no permission, no filter, no foreground type", !x.contains("exported=\"true\"") && !x.contains("permission=") && !x.contains("<uses-") && !x.contains("intent-filter") && !x.contains("foregroundServiceType"));
              java.util.regex.Matcher q = java.util.regex.Pattern.compile("android:process=\"([^\"]+)\"").matcher(x); while (q.find()) p.append(q.group(1)).append(' '); }
          T.eq("two marked blocks, the light pages and the self-check in processes of their own", "2 :light :check ", n + " " + p); }
        T.ok("no Application class and one provider without multiprocess: nothing of the logger starts in the new processes", !man.contains("android:multiprocess") && !java.util.regex.Pattern.compile("(?s)<application[^>]*android:name=").matcher(man).find() && man.split("<provider").length == 2
                && !java.util.regex.Pattern.compile("(?s)<application[^>]*android:process=").matcher(man).find());
        for (String[] f : BASE_MAIN) { String c = tagged(T.text(SRC + f[0])); for (String d : Build149Test.DENY) if (c.contains(d)) T.ok(f[0] + ": a 0.151.0 line holds '" + d + "'", false); for (String d : SQL) if (c.contains(d)) T.ok(f[0] + ": a 0.151.0 line holds '" + d + "'", false); }
        for (String f : NEW_MAIN) { String c = Build149Test.noComments(T.text(SRC + f)); if (f.equals("MglPack.java") || f.equals("NightChest.java")) c = c.replace("all.update(", "digest(").replace("c.update(x, 0, x.length)", "digest()");      // a checksum over bytes, no database
            for (String d : Build149Test.DENY) if (c.contains(d)) T.ok(f + ": holds '" + d + "'", false); for (String d : SQL) if (c.contains(d)) T.ok(f + ": holds '" + d + "'", false); }
        T.ok("the deny lists really look (a known line of each kind is found)", tagged("x      " + TAG + "A\n" + TAG + "B begin\ny.execSQL(z);\n" + TAG + "B end\nq").equals("x\ny.execSQL(z);\n") || tagged("x      " + TAG + "A\n" + TAG + "B begin\ny.execSQL(z);\n" + TAG + "B end\nq").contains("y.execSQL(z);"));
        for (String f : new String[] { "LightActivity.java", "SelfCheckService.java", "MglRun.java", "MglPack.java" }) { String c = Build149Test.noComments(T.text(SRC + f)); T.ok(f + ": runs in a process of its own and opens no database, no preferences, no Bluetooth", !c.contains("DayLog") && !c.contains("SQLite") && !c.contains("getSharedPreferences") && !c.contains("Bluetooth") && !c.contains("PolarH10")); }
        { String x = Build149Test.noComments(T.text(SRC + "ActivityBefore151.java")); T.ok("ActivityBefore151 (also in the report viewer's process) opens the day log read-only and never lets Android delete it", x.contains("SQLiteDatabase.OPEN_READONLY") && x.contains("onCorruption(SQLiteDatabase x) { }") && !x.contains("DayLog.db(")); }
        // the H10: only the requests of 0.139.0 (status, stop, list, fetch, remove, start) and its interrupt frame
        { String c = tagged(T.text(SRC + "H10Rec.java")); java.util.regex.Matcher m = java.util.regex.Pattern.compile("H10Psftp\\.(Q_[A-Z_]+|OP_[A-Z_]+)").matcher(c); TreeSet<String> o = new TreeSet<>(); while (m.find()) o.add(m.group(1));
          T.eq("H10Rec's 0.151.0 lines ask only for a removal", "[OP_REMOVE]", o.toString());
          int w = c.split("port\\.write\\(", -1).length - 1, i = c.split("port\\.write\\(H10Psftp\\.INTERRUPT", -1).length - 1; T.ok("and write only the interrupt frame themselves (" + w + ")", w > 0 && w == i); }
        // (3) the assets
        // was: { TreeSet<String> n = new TreeSet<>(); java.io.File[] all = T.repo(AS).listFiles(); if (all != null) for (java.io.File x : all) n.add(x.getName()); T.eq("assets", "[af200.mgpack, af200_ref.tsv, light, stager2_final.json]", n.toString());      // 0.153.0 VERSION (was)
        { TreeSet<String> n = new TreeSet<>(); java.io.File[] all = T.repo(AS).listFiles(); if (all != null) for (java.io.File x : all) n.add(x.getName()); T.eq("assets", "[af200.mgpack, af200_ref.tsv, body, light, stager2_final.json]", n.toString());      // 0.153.0 VERSION: the folder of the 3D page
          byte[] p = java.nio.file.Files.readAllBytes(T.repo(AS + SelfCheckModel.ASSET).toPath()); T.ok("the self-check pack is the pinned one", p.length == SelfCheckModel.ASSET_BYTES && SelfCheckModel.ASSET_SHA256.equals(UpdateCheckTest.sha(p)));
          java.io.File[] l = T.repo(AS + "light").listFiles(); StringBuilder bad = new StringBuilder(); if (l != null) for (java.io.File x : l) if (!x.getName().endsWith(".woff")) { String t = new String(java.nio.file.Files.readAllBytes(x.toPath()), StandardCharsets.UTF_8); if (t.contains("http:") || t.contains("https:") || t.contains("fetch(") || t.contains("XMLHttp")) bad.append(' ').append(x.getName()); }
          T.eq("the light pages name no address and ask for nothing", "", bad.toString()); }
        // (4) what may go
        { String c = Build149Test.noComments(T.text(SRC + "H10Rec.java")); T.ok("H10Rec removes an unread recording only by H10MemRaw's rule (or known151, the same rule remembered)", c.split("raw151 = true", -1).length == 3 && c.contains("H10MemRaw.mayClear(ours, ended151, r.ok, b.length, size, kind, prev, key)") && c.contains("H10MemRaw.held(port.dir(), name, n)"));
          T.ok("the raw copies are never deleted", !T.text(SRC + "H10MemRaw.java").contains(".delete(")); }
        // the version
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        // a report is not lost when another reading is analysed at the same moment (the light pages do that)
        T.ok("a reading's report is written from its own analysis", T.text(SRC + "EcgR16Analyzer.java").contains("if (own != null && own.recordsIn == records.size() && EcgAux.sameReading(own, s)) analysed = own;"));
        System.exit(T.done());
    }
}
