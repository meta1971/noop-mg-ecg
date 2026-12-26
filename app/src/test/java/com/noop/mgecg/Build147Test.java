package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (VERSION) NEW. The guards of build 0.147.0 (versionCode 272): (1) un147 unit cases; (2) every file 0.147.0 touches, main and test, with the 0.147.0 lines out
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (STARTRACE) new151 also takes a main file new in 0.151.1 (StartSteps), renewed on purpose.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
//   (UpdateCheckTest.un147) = git 166f58f (0.146.1) byte for byte (SHA-256); (3) FILE VERSION 0.147.0 headers on the touched and new files; (4) the 0.147.0 lines and the new files send nothing
//   MERGE (fixC + fixB + fixA + fixD): BASE_01461 / NEW_MAIN / NEW_TESTS hold every file the fix round and the merge touched; (5) UNTOUCHED = the 166f58f byte pins of Pin166Test (fixD_pins.sh).
//   to the strap, write no table and ask no permission (named exemptions only); (5) files that must stay untouched (BLE, decoder of the frames, DayLogActivity, SendGate), no INTERNET;
//   (6) per-item source guards; (7) the version 0.147.0 / 272 and its history line above 0.146.1's. Synthetic data only.

// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the every-main-file check also accepts the files 0.148.0 adds (Build148Test.NEW_MAIN).      // (after the earlier headers: an older suite checks the file starts with its own)
// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.148.0 / 273.      // (after the earlier headers: that suite checks its own header starts the file)
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) renewed on purpose: the every-main-file check also accepts the files 0.149.0 adds (Build149Test.NEW_MAIN).      // (after the earlier headers: an older suite checks the file starts with its own)
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) renewed on purpose: an UNTOUCHED file that 0.149.0 edits (DayLog: night rule 17; SleepNight: the onset frame) is compared with its 0.149.0 lines out (UpdateCheckTest.un149); every other one stays a raw byte pin.      // (after the earlier headers: an older suite checks the file starts with its own)
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)
import java.nio.charset.StandardCharsets;

public final class Build147Test {
    private Build147Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git 166f58f (0.146.1)}: with UpdateCheckTest.un147 applied the file must equal it. */
    static final String[][] BASE_01461 = {
        { "AfeWatch.java", "e6293ae3b13e6bf2d8cfa82ee81d3c3fe2fb936d77e50e711dd595d5e0c42345" },
        { "Baseline.java", "661631158d2615f746209f4bd16d23c1dc46a80dc7d6771ca4194d8f184f1194" },
        { "DecodeCheck.java", "0a3fd50bb8dd4f2f616555cd3843a4f74f33299cca7e59544623306b56d00c8e" },
        { "EcgBattery.java", "4b8e610244557b1d80d96c1176243f9eb1df7838dbc79dbaf0337355e6e706ab" },
        { "EcgDesigns.java", "268a23a7658cafdad4fa9b9a1de9c258f664bc49fed0c329291402d8bf3dd0d4" },
        { "EcgPage.java", "38a4cc5a595f003fac376886a732ffa751831ccbe335de9251c3cb394bd98771" },
        { "EcgReport.java", "f21912a7589a6caa96ffb1fc1946e3a398f1a982835cea78f54019f1d6f71024" },
        { "EcgRing.java", "a99e384e1214b1b345a40511e7c9feb38091eadd6a629343fc6bbf6f3abcea93" },
        { "ExportMark.java", "8f5d37b38c9a07dc89aff170be44ba149e08b17e14f7e8efd4c399238347ea55" },
        { "ExportService.java", "a510c9a605a414bc609128fa301ad8640ebf0abb546ca37dad79f132baad3a2b" },
        { "GuidedRun.java", "2df2e011b1a97f01a18209e9c8a266e26ef94525d27c6f8d6595fc625de3fe55" },
        { "H10Rec.java", "7cc3a83b25a7420bb7eb940ef5b1054245713d97483a39658e72b8d8305df15d" },
        { "HealthActivity.java", "1a0a811e9c9992e70e4f97163762a3a7690d7102b48d618e3a2f7574d53d8be5" },
        { "HypothesisBank.java", "cc899f388c97c2c2135d614fb429a0866197693654897ccafd740b7d3af4ecd2" },
        { "LeadLinkReceiver.java", "33db3c204cedc681b46c046046ea5ac96b7b23f8c6f9af24b44d12f7d3a4ae86" },
        { "LeadPull.java", "10844d3b15f25c21f08187a7e6654758062e828e3fd679226f8a88ceb63d794a" },
        { "Live500.java", "8d7be2735d439f58b4568e6618a20c4dc5ffb9abca39074968d44fa8962d45e7" },
        { "MainActivity.java", "60d41dbe1891e5f607626a05d39c3777fd2699701a12add899a264bf83990d0c" },
        { "MetricMeaning.java", "b101cd7bd87b34cd8161a1a69f3dcb8a128ce1b821ba801e7da7d1ecd740d974" },
        { "ReadingsIndex.java", "a83da9ab6a6a404cdb24d6e6de930df0e05d66336a9dea9a953fe3e04f7474d0" },
        { "StrapBeatCheck.java", "be05aad162680e2af9189b49ecbf8c2cdc92d6421b9fc44fc537dd3dc9da4722" },
        { "StrapDecode.java", "6a4c14246ac5da87473150c141f2c79704b20b11cf2ef201efdd29e1f361a485" },
        { "StrapR17.java", "69fd2b6b334f6ea3f60989b7ea99f40c156e1b1b09126b5d9504b51d3c6949f9" },
        { "StrapTrust.java", "ca46ad2894ca89920b406200acd6890b031fb32fb5298cca0477dcac3970eb8b" },
        // MERGE (fix round + merge): files first touched in 0.147.0 by FIX-A / FIX-B / FIX-C or at the merge (SHA of the 166f58f blob; each strips back)
        { "ActivityActivity.java", "e478193cfc908cbbdad961938ee48ab849175090dce4ac25de955f539a090f05" },      // FIX-C S3
        { "ActivityDetector.java", "d6f149f3dec8aa91539aa02cb5bacbd1e8e68aabbb1602f557f8bac276458b10" },      // FIX-C S3
        { "ActivityStore.java", "ac51939c401966cc9432a7c43261b5f237cbc868d2a91425c6782f97837d8f65" },      // FIX-C S3
        { "AlertEngine.java", "f0942dfdcadd7bc952b21ed1782d55ec99ed9000a1c95a9010aa38ded6b23518" },      // FIX-B T12
        { "ChargeLog.java", "11ce601d0d8f746a16bf7f9012e6ad75f2c412dd28cd1dc9c8a0a158d0a26e18" },      // merge C3
        { "CrossChecks.java", "22a9d8ac489f86a4dd114557c28b9f89cde24fdf87c3ffc71cb7976624913205" },      // FIX-A ID119, merge M3
        { "DataRange.java", "62d1777ebca6d09d22376907837140441ff037d9c62ca92088ec989cecce20d9" },      // FIX-A SDROWS
        { "EcgOpinion.java", "a56ef19918944772804d6f4454aafc9e10d2335d784f934df3e07610a8823b79" },      // merge QTC
        { "EcgReminder.java", "2b5a0b14c000c062393a7676e95f8526e6adf753bd8905d151eaf60cefe8aa8d" },      // FIX-B TS
        { "Explain.java", "e7e048f568cdb798e818ae8ca9f45dae5e01ae6cd52f0c936992cb769fab115b" },      // FIX-B S6 / T6 / T7, FIX-C M2
        { "ExportCatalog.java", "3fe691edcb747ad849f5bab4844431d4c21ad67a197581dc0a01ac31d1d3a220" },      // FIX-A BAT63
        { "FrameMonitor.java", "b9a194f2c635d8353270241e075e8cfafaa903e40e80ee4c0a597be7370a33a6" },      // FIX-A PACKCAP
        { "HealthModel.java", "5f6e22955781273e59520ce8fe8d5091f89d5ee64ed639e59af260fac77f57e3" },      // FIX-C M2 / S4 / S5 / S3
        { "HrvScreen.java", "809c431e7f17ed0f96b1a14eae2517fbd26c53f158d77b694c4ce159a8648886" },      // FIX-C S3
        { "Labels.java", "5359df0c831084cfbedf0c263f3abd09086fcb504a0af9471cd26db4d49199c5" },      // FIX-A TEXTS, merge TN
        { "MgCalibrations.java", "05f376d5cfdba2b6d8298e1a535792f8ed24484e6925848b2d56cda5503f96fc" },      // FIX-C S3
        { "NewLookActivity.java", "5c1e30b3de3ffdfbaba15af3f58cbfb34adc0b2fcdc63e39b48cfb8b0f096eff" },      // merge S10
        { "OwnRange.java", "77d8ad98c5f22b1144448b9ffb297fb579a6fb8cca677ba809d972f06975f3d8" },      // merge M1
        { "PooledSegments.java", "bf15559d540f4ba62fcbde5a728ed2f95df00ec5f2094075c9b54bbc198bb790" },      // FIX-B M1 / S7
        { "ReadingSummary.java", "2797ce84ffc61d062acaa8d59ba5607f734dfb306a96e5b2bd16c805eb437be2" },      // FIX-B S6 / PR / TN
        { "ReadingsData.java", "c6897fec25367c0e61ad62a2290317b1e93234988bc94dc4a64f49cbc278eed1" },      // merge M1
        { "RhythmStatement.java", "9eff9e3108fb12ee30360b44640ca4901558fb8951723bcfa56368de5b7d7ed7" },      // FIX-B TN / S9
        { "Spo2Calc.java", "d1f1f3db4b4ca5090bb75fe377b8abbbcaeae0f31e687ee40b4ac2a20c241661" },      // FIX-A SPO2RATE
        { "Spo2Glue.java", "3b390c4a3d94673fa57c9e83a51a29c3388ddbb2ed1430672a8ebac6f2d57afa" },      // FIX-A CAP124 (comment only)
        { "StrapData.java", "b0bf38e54d9fcca72b276bda410a38d515b31e32144bddbebd276c85dd1334e2" },      // FIX-A BAT63 / SDROWS / EV112
        { "StrapEvents.java", "74104b96801f0a072411682faeaaa9f565abf89e11d492be2d0c643a2a9199ec" },      // FIX-A BAT63 / EVTXT
        { "StrapVerdict.java", "b2df76eb3019ce02fcf8b9e80b59a4cc80ba6b05111baf10932001942cd213ec" },      // FIX-B TN / T6
        { "SummaryExport.java", "e93910563ec20e5cb39908aa172e020cb0e6c85fe9a27fd60b9b298eadba5a22" },      // FIX-A SXCOLS / TOKENS147
        { "TrendSeries.java", "675641bf1c4b4e49f690ad0f79ccb80d8755d03f1edb32f0d7775e1871e4602a" },      // FIX-B M1
        { "TrendText.java", "b6e5d9767cb1f18d9ee07fc029139e3feddb5aa7df70dfde224cfa9c653b9d6f" },      // merge M1
        { "TrendsScreen.java", "7df01e991c4f814310a98a31242851be7bb243f03bc179a099015f5b0cb747f2" },      // FIX-B C11, merge M1
        { "WellbeingActivity.java", "c1a39d79d27721341a59fc03b1e77c23172fc8df3d21aab54d5257e7de4c737f" },      // FIX-B W6
    };
    static final String[][] BASE_01461_TESTS = {
        { "AfeWatchTest.java", "8c3c89dda50c7f2b51bc53b3020edaa4c0e827ac13a36e3a9d6b63d2d4da5947" },
        { "Build144Test.java", "5db8d3bd6286362c85b4c54f241dd9644056dab19b4160a9eb73781e51437aec" },
        { "Build145Test.java", "d32d813a8e54191a2e3bd322bd104df63fbfae045ffd40930291350746267d54" },
        { "Build1461Test.java", "4ab2314a2b7a7386d07df0f1edae49a67a8ad7f4a44fdb81c8292e2c4dc76dc5" },
        { "Build146Test.java", "b04cc748c88749d400d391be1a36d04ff9696767d5ec30811e14574588d94e0d" },
        { "DecodeCheckTest.java", "346b4cfdbfcff67e542deea32a0dfb54674f6d87330bae1b7007a00264edf8e3" },
        { "EcgBatteryTest.java", "b4d1c373bd0c8c40452e91c861067c7614264ebf0117c3360c815052abbeed7c" },
        { "EcgRingTest.java", "bf7594e498f1274fd40c9d753f9d406c7d2a7e9e3ce75a0976db1383bf27560d" },
        { "H10RecTest.java", "5213e157304a19cb017fa310c6125e8cbe31b24bfcc258309289f23d2c224c4d" },
        { "NoDeleteGuardTest.java", "f0406d94788e21957d4f5077f14dfc16c905ef7b28a0dbabbb87c1ec151645fe" },
        { "UpdateCheckTest.java", "a00af2e42f6259ff7caa1f9b66d44732439587eb59520593d14319a5831868ad" },
        // MERGE: test files first touched in 0.147.0 by FIX-A / FIX-D
        { "Ev63TempTest.java", "3b1a8811ba162149dd978e836dd8c807562ec18c2147a8d4a7aa47ef777c8931" },      // FIX-A BAT63
        { "Spo2GlueTest.java", "3a87532ae3e5923e45330ba6b53c5c7c6dadf45ef420c4ce3e9e4e34c57bc65d" },      // FIX-D G1
        { "StrapEventsKeepTest.java", "8f9add3b8569b4ff1455d29c5715f9ee5e10d020a72bdb8f3c06902b6465c512" },      // FIX-A BAT63 / EVTXT
    };
    static final String[] NEW_MAIN = { "ExportAll.java", "GuidedEcg.java", "LiveCue.java", "LiveSnr.java",
            "LabMark.java" },      // MERGE: FIX-B M1
        NEW_TESTS = { "Build147Test.java", "ExportAllTest.java", "GuidedEcgTest.java", "L2DesignsTest.java", "LiveCueTest.java", "LiveSnrTest.java", "Report147Test.java", "StrapR17ChainTest.java",
            "FixA147Test.java", "Fix147BTest.java", "Fix147CTest.java",      // MERGE: the fix round's suites
            "AfeSendEdgeTest.java", "ManifestPinTest.java", "NightGoldenTest.java", "PulseWaveTest.java", "R16ParseTest.java", "R18CodecTest.java", "Pin166Test.java",      // MERGE: FIX-D's suites (Pin166Test from fixD_pins.sh on the merged tree)
            "Merge147Test.java",      // MERGE: the NEEDS items applied at the merge
            "Owed147DecodeTest.java", "Owed147AfeTest.java", "Owed147EcgTest.java", "Owed147ExportTest.java", "Owed147BodyTest.java" };      // TESTS-2: the tests owed after the fix round (test files only)
    /** Must be byte-identical to git 166f58f, pinned in Pin166Test (MERGE: was 'carries no 0.147.0 line'): the strap writers and protocol, the BLE services, the H10 link, the frame decoders, the stored night / day rules. */
    static final String[] UNTOUCHED = { "Protocol.java", "DayLogActivity.java", "DayLogService.java", "StrapLock.java", "SendGate.java", "R18Codec.java", "H10Control.java",
            "FollowerLink.java", "LabLink.java", "Spo2.java", "Spo2Catch.java", "WindowProbe.java", "InReadingProbe.java", "OpcodeReadProbe.java", "StrapRestart.java", "AfeApply.java",      // FIX-A CAP124: Spo2Glue.java out (comment only: event 108 = the ECG session, a capture ends with event 124 act 2 stream 5)
            "AfeReadProbe.java", "DayLog.java", "SleepNight.java", "RawCapture.java", "LoggerAlarm.java", "LoggerAlarmReceiver.java" };      // FIX-A BAT63: StrapEvents.java out (the fix round names it: decoder TEXT going forward only; table, key, insert and delete unchanged, StrapEventsKeepTest)
    /** MERGE: touched files whose 0.147.0 edits are comments only (FIX-A: DataRange's byte comments for the STORAGE rows, Spo2Glue's event 108 / 124 comment). */
    static final String[] COMMENT_ONLY = { "DataRange.java", "Spo2Glue.java" };
    /** No 0.147.0 line (and no new file) may hold these: a strap write, a BLE call, a table write, a restart, a permission. */
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "execSQL", "insert(", "insertWith", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT",
            "BluetoothGatt", "BluetoothAdapter", "android.permission", "SendGate.", "Protocol.", "putBlob", ".update(" };
    /** {file, token, why}: the only allowed hits. */
    static final String[][] EXEMPT = {
        { "ExportAll.java", "insert(", "E1: the MediaStore Download entry of its own export zip (IS_PENDING), as LeadPull.bundle makes one; not a table" },      // 0.147.0 E1
        { "ExportAll.java", ".update(", "E1: clears IS_PENDING of its own export zip's MediaStore entry, and MessageDigest.update for the md5; not a table" },      // 0.147.0 E1
    };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    // 0.151.0 CHEST begin
    /** 0.151.0: a main file new in 0.151.0 = its first header, right after the package line, is the 0.151.0 one, and it has no older header. */
    // was: static boolean new151(String f) throws Exception { String t = T.text(SRC + f); return t.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151.0 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION (?!0\\.151\\.0 )").matcher(t).find(); }      // 0.151.1 STARTRACE (was)
    // was: static boolean new151(String f) throws Exception { String t0 = T.text(SRC + f), t = UpdateCheckTest.un1511(t0); return t0.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151" + ".1 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t).find() || t.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151.0 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION (?!0\\.151\\.0 )").matcher(t).find(); }      // 0.151.1 STARTRACE: renewed on purpose: also a file new in 0.151.1 (its only headers are 0.151.1 ones), and a 0.151.0 file with 0.151.1 lines      // 0.153.0 VERSION (was)
    // was: static boolean new151(String f) throws Exception { String raw = T.text(SRC + f), t0 = UpdateCheckTest.un1520(raw), t = UpdateCheckTest.un1511(t0); return raw.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.154" + ".0 (24 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t0).find() || raw.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.153" + ".0 (24 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t0).find() || t0.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151" + ".1 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t).find() || t.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151.0 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION (?!0\\.151\\.0 )").matcher(t).find(); }      // 0.151.1 STARTRACE: renewed on purpose: also a file new in 0.151.1 (its only headers are 0.151.1 ones), and a 0.151.0 file with 0.151.1 lines      // 0.153.0 VERSION: and a file new in 0.153.0      // 0.155.0 STEPFIND (was)
    static boolean new151(String f) throws Exception { String raw = T.text(SRC + f), t0 = UpdateCheckTest.un1520(raw), t = UpdateCheckTest.un1511(t0); if (raw.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.155" + ".0 (25 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION (?!0\\.155\\.0 )").matcher(raw).find()) return true; return raw.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.154" + ".0 (24 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t0).find() || raw.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.153" + ".0 (24 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t0).find() || t0.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151" + ".1 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION ").matcher(t).find() || t.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151.0 (23 Dec 2026): ") && !java.util.regex.Pattern.compile("(?m)^// FILE VERSION (?!0\\.151\\.0 )").matcher(t).find(); }      // 0.151.1 STARTRACE: renewed on purpose: also a file new in 0.151.1 (its only headers are 0.151.1 ones), and a 0.151.0 file with 0.151.1 lines      // 0.153.0 VERSION: and a file new in 0.153.0      // 0.155.0 STEPFIND: and a file new in 0.155.0 (no older header in it)
    // 0.151.0 CHEST end
    /** The Pin166Test SHA of a repository path, or null when the file is not pinned (changed by the build). */
    static String pin166(String path) { for (String[] p : Pin166Test.PINS) if (p[0].equals(path)) return p[1]; return null; }
    static boolean exempt(String f, String tok) { for (String[] e : EXEMPT) if (e[0].equals(f) && e[1].equals(tok)) return true; return false; }

    /** The code of the 0.147.0 lines of a file (tagged lines and block lines; not the was-lines, not the headers), the tag comment and comment lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.147.0")) continue;
            if (l.matches("\\s*// 0\\.147\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.147\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.147\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.147.0 ")) { String c = l; int k = c.indexOf("      // 0.147.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return b.toString().replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", "");
    }
    static String noComments(String t) { return t.replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", ""); }

    public static void main(String[] a) throws Exception {
        T.suite("Build147Test");
        // (1) un147
        T.eq("un147: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un147("a\nb\n"));
        T.eq("un147: drops a tagged line and a FILE VERSION 0.147.0 header", "a\nc\n", UpdateCheckTest.un147("a\nb  // 0.147.0 X\n// FILE VERSION 0.147.0 (x)\nc\n"));
        T.eq("un147: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.146.1 Y: note\ny",
            UpdateCheckTest.un147("x\n    // was: orig();      // 0.146.1 Y: note      // 0.147.0 D1 (was)\n    neu();      // 0.147.0 D1\ny"));
        T.eq("un147: drops a begin .. end block", "a\nz", UpdateCheckTest.un147("a\n    // 0.147.0 B1 begin\n    int k;\n    // 0.147.0 B1 end\nz"));
        T.eq("un147: a 0.146.1 tag is left alone (un1461 takes it after)", "a // 0.146.1 X", UpdateCheckTest.un147("a // 0.146.1 X"));
        T.eq("un1461 calls un147 first", "a", UpdateCheckTest.un1461("a\nb      // 0.147.0 X"));
        T.eq("un146 (and so every older chain) takes the 0.147.0 lines out too", "a", UpdateCheckTest.un146("a\nb      // 0.147.0 X"));
        // (2) strip-back
        for (String[] f : BASE_01461) T.eq(f[0] + " without the 0.147.0 edits = git 166f58f (SHA-256)", f[1], sha(UpdateCheckTest.un147(T.text(SRC + f[0]))));
        for (String[] f : BASE_01461_TESTS) T.eq("test " + f[0] + " without the 0.147.0 edits = git 166f58f (SHA-256)", f[1], sha(UpdateCheckTest.un147(T.text(TSRC + f[0]))));
        // (3) headers
        for (String[] f : BASE_01461) T.ok(f[0] + ": FILE VERSION 0.147.0 header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.147.0 (19 Dec 2026): "));
        for (String[] f : BASE_01461_TESTS) T.ok("test " + f[0] + ": FILE VERSION 0.147.0 header", T.text(TSRC + f[0]).contains("\n// FILE VERSION 0.147.0 (19 Dec 2026): "));
        for (String f : NEW_MAIN) T.ok(f + ": new, FILE VERSION 0.147.0 header", T.text(SRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.147.0 (19 Dec 2026): "));
        for (String f : NEW_TESTS) T.ok("test " + f + ": new, FILE VERSION 0.147.0 header", T.text(TSRC + f).startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.147.0 (19 Dec 2026): "));
        // (4) deny-lists
        for (String[] f : BASE_01461) { String code = tagged(T.text(SRC + f[0])); boolean co = java.util.Arrays.asList(COMMENT_ONLY).contains(f[0]); T.ok(f[0] + (co ? ": comment-only 0.147.0 edits (named), no 0.147.0 code" : ": carries 0.147.0 lines"), co ? code.trim().isEmpty() && T.text(SRC + f[0]).contains("// 0.147.0 ") : !code.trim().isEmpty()); for (String bad : DENY) if (!exempt(f[0], bad)) T.ok(f[0] + ": no 0.147.0 line holds '" + bad + "'", !code.contains(bad)); }
        for (String f : NEW_MAIN) { String code = noComments(T.text(SRC + f)); for (String bad : DENY) if (!exempt(f, bad)) T.ok(f + ": holds no '" + bad + "'", !code.contains(bad)); }
        for (String[] e : EXEMPT) T.ok("exemption " + e[0] + " '" + e[1] + "' is still used and has a reason", (tagged(T.text(SRC + e[0])) + noComments(T.text(SRC + e[0]))).contains(e[1]) && e[2].length() > 20);
        // (5) untouched, no INTERNET
        // MERGE (FIX-D G2): the UNTOUCHED check is the 166f58f byte pin (Pin166Test), not only '!contains 0.147.0'
        // was: for (String f : UNTOUCHED) { String pin = pin166(SRC + f); T.ok(f + ": pinned in Pin166Test and byte-identical to git 166f58f", pin != null && pin.equals(UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + f).toPath())))); }      // 0.149.0 VERSION (was)
        // was: for (String f : UNTOUCHED) { String pin = pin166(SRC + f); String tx = T.text(SRC + f); boolean t149 = tx.contains("0.149.0"); T.ok(f + ": pinned in Pin166Test and byte-identical to git 166f58f" + (t149 ? " with its 0.149.0 lines out" : ""), pin != null && pin.equals(t149 ? UpdateCheckTest.sha(UpdateCheckTest.un149(tx).getBytes(StandardCharsets.UTF_8)) : UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + f).toPath())))); }      // 0.149.0 VERSION: DayLog (night rule 17) and SleepNight (the onset frame) change on purpose; with their 0.149.0 lines out they are still the 166f58f bytes      // 0.151.0 H10MEMFIX (was)
        // was: for (String f : UNTOUCHED) { String pin = pin166(SRC + f); String tx = T.text(SRC + f); boolean t149 = tx.contains("0.149.0") || tx.contains("// 0.151.0 "); T.ok(f + ": pinned in Pin166Test and byte-identical to git 166f58f" + (t149 ? " with its 0.149.0 lines out" : ""), pin != null && pin.equals(t149 ? UpdateCheckTest.sha(UpdateCheckTest.un149(tx).getBytes(StandardCharsets.UTF_8)) : UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + f).toPath())))); }      // 0.149.0 VERSION: DayLog (night rule 17) and SleepNight (the onset frame) change on purpose; with their 0.149.0 lines out they are still the 166f58f bytes      // 0.151.0 H10MEMFIX: renewed on purpose: DayLogActivity shows the H10 memory words (recNote); with its 0.151.0 lines out it is still the 166f58f file      // 0.153.0 BODYREC (was)
        // was: for (String f : UNTOUCHED) { String pin = pin166(SRC + f); String tx = T.text(SRC + f); boolean t149 = tx.contains("0.149.0") || tx.contains("// 0.151.0 ") || tx.contains("// 0.153.0 "); T.ok(f + ": pinned in Pin166Test and byte-identical to git 166f58f" + (t149 ? " with its 0.149.0 lines out" : ""), pin != null && pin.equals(t149 ? UpdateCheckTest.sha(UpdateCheckTest.un149(tx).getBytes(StandardCharsets.UTF_8)) : UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + f).toPath())))); }      // 0.149.0 VERSION: DayLog (night rule 17) and SleepNight (the onset frame) change on purpose; with their 0.149.0 lines out they are still the 166f58f bytes      // 0.151.0 H10MEMFIX: renewed on purpose: DayLogActivity shows the H10 memory words (recNote); with its 0.151.0 lines out it is still the 166f58f file      // 0.153.0 BODYREC: renewed on purpose: LoggerAlarmReceiver.java has one new call (BodyRec.alarm); without the 0.153.0 lines it must still be the pinned file      // 0.155.0 BELTLIVE (was)
        for (String f : UNTOUCHED) { String pin = pin166(SRC + f); String tx = T.text(SRC + f); boolean t149 = tx.contains("0.149.0") || tx.contains("// 0.151.0 ") || tx.contains("// 0.153.0 ") || tx.contains("// 0.155.0 "); T.ok(f + ": pinned in Pin166Test and byte-identical to git 166f58f" + (t149 ? " with its 0.149.0 lines out" : ""), pin != null && pin.equals(t149 ? UpdateCheckTest.sha(UpdateCheckTest.un149(tx).getBytes(StandardCharsets.UTF_8)) : UpdateCheckTest.sha(java.nio.file.Files.readAllBytes(T.repo(SRC + f).toPath())))); }      // 0.149.0 VERSION: DayLog (night rule 17) and SleepNight (the onset frame) change on purpose; with their 0.149.0 lines out they are still the 166f58f bytes      // 0.151.0 H10MEMFIX: renewed on purpose: DayLogActivity shows the H10 memory words (recNote); with its 0.151.0 lines out it is still the 166f58f file      // 0.153.0 BODYREC: renewed on purpose: LoggerAlarmReceiver.java has one new call (BodyRec.alarm); without the 0.153.0 lines it must still be the pinned file      // 0.155.0 BELTLIVE: renewed on purpose: DayLogService gains one tagged line, the belt engine's minute; without it the 166f58f bytes
        { java.io.File[] all = T.repo(SRC).listFiles(); int n = 0, miss = 0; StringBuilder w = new StringBuilder();      // MERGE: every main .java file is pinned, strip-checked (BASE_01461) or new (NEW_MAIN)
          // was: if (all != null) for (java.io.File x : all) if (x.getName().endsWith(".java")) { n++; boolean in = pin166(SRC + x.getName()) != null || java.util.Arrays.asList(NEW_MAIN).contains(x.getName()); for (String[] b : BASE_01461) in |= b[0].equals(x.getName()); if (!in) { miss++; w.append(' ').append(x.getName()); } }      // 0.148.0 VERSION (was)
          // was: if (all != null) for (java.io.File x : all) if (x.getName().endsWith(".java")) { n++; boolean in = pin166(SRC + x.getName()) != null || java.util.Arrays.asList(NEW_MAIN).contains(x.getName()) || java.util.Arrays.asList(Build148Test.NEW_MAIN).contains(x.getName()); for (String[] b : BASE_01461) in |= b[0].equals(x.getName()); if (!in) { miss++; w.append(' ').append(x.getName()); } }      // 0.148.0 VERSION      // 0.149.0 VERSION (was)
          // was: if (all != null) for (java.io.File x : all) if (x.getName().endsWith(".java")) { n++; boolean in = pin166(SRC + x.getName()) != null || java.util.Arrays.asList(NEW_MAIN).contains(x.getName()) || java.util.Arrays.asList(Build148Test.NEW_MAIN).contains(x.getName()) || java.util.Arrays.asList(Build149Test.NEW_MAIN).contains(x.getName()); for (String[] b : BASE_01461) in |= b[0].equals(x.getName()); if (!in) { miss++; w.append(' ').append(x.getName()); } }      // 0.149.0 VERSION      // 0.151.0 CHEST (was)
          if (all != null) for (java.io.File x : all) if (x.getName().endsWith(".java")) { n++; boolean in = pin166(SRC + x.getName()) != null || java.util.Arrays.asList(NEW_MAIN).contains(x.getName()) || java.util.Arrays.asList(Build148Test.NEW_MAIN).contains(x.getName()) || java.util.Arrays.asList(Build149Test.NEW_MAIN).contains(x.getName()) || new151(x.getName()); for (String[] b : BASE_01461) in |= b[0].equals(x.getName()); if (!in) { miss++; w.append(' ').append(x.getName()); } }      // 0.149.0 VERSION      // 0.151.0 CHEST: renewed on purpose: files new in 0.151.0
          T.ok("every main .java file (" + n + ") is pinned at 166f58f, strip-checked or new;" + (miss == 0 ? " none left" : " not covered:" + w), n > 400 && miss == 0); }
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.147.0 line", !man.contains("android.permission.INTERNET") && !man.contains("0.147.0"));
        // (6) items
        items();
        // (7) version
        String bg = T.text("app/build.gradle");
        // was: T.ok("version 0.147.0, code 272, four names", bg.contains("versionCode 272") && bg.contains("'0.147.0-pro'") && bg.contains("'0.147.0-pro-B'") && bg.contains("'0.147.0-pro-C'") && bg.contains("'0.147.0-pro-H'"));      // 0.148.0 VERSION (was)
        // was: T.ok("version 0.148.0, code 273, four names", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-H'"));      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274, four names", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282, four names", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        { String vn = "", vc = ""; for (String l : bg.split("\n")) { if (l.trim().startsWith("versionName copyH ?")) vn = l; if (l.contains("targetSdk 34; versionCode")) vc = l; }
          // was: T.ok("defaultConfig: the versionName line holds only 0.147.0 and the versionCode line 272", vn.contains("'0.147.0-pro'") && !vn.contains("0.146.1") && vc.trim().endsWith("versionCode 272")); }      // 0.148.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.148.0 and the versionCode line 273", vn.contains("'0.148.0-pro'") && !vn.contains("0.147.0") && vc.trim().endsWith("versionCode 273")); }      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.149.0 and the versionCode line 274", vn.contains("'0.149.0-pro'") && !vn.contains("0.148.0") && vc.trim().endsWith("versionCode 274")); }      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.150.0 and the versionCode line 275", vn.contains("'0.150.0-pro'") && !vn.contains("0.149.0") && vc.trim().endsWith("versionCode 275")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.0 and the versionCode line 276", vn.contains("'0.151.0-pro'") && !vn.contains("0.150.0") && vc.trim().endsWith("versionCode 276")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
          // was: T.ok("defaultConfig: the versionName line holds only 0.151.1 and the versionCode line 277", vn.contains("'0.151.1-pro'") && !vn.contains("0.151.0") && vc.trim().endsWith("versionCode 277")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
          T.ok("defaultConfig: the versionName line holds only 0.155.0 and the versionCode line 282", vn.contains("'0.155.0-pro'") && !vn.contains("0.151.1") && vc.trim().endsWith("versionCode 282")); }      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        T.ok("history: the 0.147.0 line first, the 0.146.1 line under it", bg.indexOf("\n// 0.147.0 (versionCode 272): ") > 0 && bg.indexOf("// 0.147.0 (versionCode 272): ") < bg.indexOf("// 0.146.1 (versionCode 271): "));
        System.exit(T.done());
    }

    /** Per-item source guards (the behaviour is tested in each item's own suite). */
    static void items() throws Exception {
        String mac = T.text(SRC + "MainActivity.java"), dc = T.text(SRC + "DecodeCheck.java");
        // D1
        T.ok("D1: DecodeCheck no longer checks 196 / 100 (only in its was-line)", !noComments(UpdateCheckTest.un147(dc)).equals(noComments(dc)) && !tagged(dc).contains("196L") && dc.contains("// was: ") && dc.contains("196L / 100L), w);      // 0.147.0 D1 (was)"));
        T.ok("D1: MainActivity keeps the K state in pref decode.ev63_k of its own prefs and logs the learnt line", mac.contains("DecodeCheck.run(snap, ev, k63, learnt);      // 0.147.0 D1") && mac.contains("dp.edit().putString(k63Key, k63.encode()).apply();") && mac.contains("DecodeCheck.k63Key(strapSerial())") && "decode.ev63_k".equals(DecodeCheck.K63_PREF));
        T.ok("D1: DecodeCheck stays pure (no Android, no prefs write)", !dc.contains("android.") && !dc.contains("putString(") && !dc.contains("SharedPreferences"));
        // R1
        String er = T.text(SRC + "EcgRing.java");
        T.ok("R1: EcgRing 10 a turn, outward amp 0.28, cut radius; no Android write, no store", EcgRing.MAX_PER_TURN == 10 && EcgRing.AMP_OUT == 0.28f && er.contains("rr = R * (1.0 + amp * Math.max(-1.0, Math.min(1.0, q[1])));      // 0.147.0 R1") && !noComments(er).contains("SharedPreferences") && !noComments(er).contains("ReadingNotes"));
        // R2
        String r17 = T.text(SRC + "StrapR17.java");
        T.ok("R2: StrapR17 outputs trunc(HP_Q24(floor(Z))); pure (no Android)", r17.contains("enqueue((n + OFFSET) / DECIM, (int) (long) y);      // 0.147.0 R2") && r17.contains("double zf = Math.floor(z), y = HPQ_B0 * zf") && !noComments(r17).contains("android."));
        // N6
        T.ok("N6: afe_health notes start with AFE_NOT_APPLYING (Baseline.afeFault / Trends skip), chipLine fixed", AfeWatch.NOTE_PREFIX.equals("AFE_NOT_APPLYING") && HealthActivity.CHIP_NOT_YET147.contains("after each pull")
                && T.text(SRC + "EcgPage.java").contains("static void afeWatchNote147(") && mac.contains("private void afeTag147(Context c, AfeWatch.State st) {"));
        // V1
        T.ok("V1: StrapBeatCheck.progressReset / mixesWindows used by the report; the labels are the spec's words", T.text(SRC + "EcgReport.java").contains("StrapBeatCheck.mixesWindows(c, rw[0])") && "first 30-s window".equals(StrapBeatCheck.FIRST_WIN) && "last 30 s before the verdict".equals(StrapBeatCheck.LAST_WIN));
        // C2
        T.ok("C2: LiveCue words and thresholds (5 % of the first 5 s / 10 s); EcgPage shows one cue and Restart via its own start button", "No contact yet - rest two fingertips on the clasp".equals(LiveCue.NO_CONTACT_TITLE) && "This reading will probably fail".equals(LiveCue.FAIL_TITLE)
                && LiveCue.MIN_SHARE == 0.05 && LiveCue.FIRST == 2500 && LiveCue.FAIL == 5000 && T.text(SRC + "EcgPage.java").contains("private void restart147() {"));
        // C3
        T.ok("C3: LiveSnr thresholds 12 / 30, decided at 12 s (to 15 s); LiveCue merges it with the early cue", LiveSnr.LOW == 12.0 && LiveSnr.HIGH == 30.0 && LiveSnr.DECIDE_S == 20 && LiveSnr.LAST_S == 23
                && "Probably unreadable: relax your hand and rest your forearm".equals(LiveCue.SNR_TITLE) && T.text(SRC + "LiveCue.java").contains("Live500.SNR.low(), Live500.SNR.snr()"));
        // B1 / X1
        T.ok("B1 / X1: GuidedEcg timelines and words; notes only (EcgPage writes them), no strap command", GuidedEcg.BH_HOLD_AT == 45 && GuidedEcg.BH_HOLD_MAX == 30 && GuidedEcg.BH_END_S == 120 && GuidedEcg.EX_MOVE_AT == 30 && GuidedEcg.EX_MOVE_MAX == 90 && GuidedEcg.EX_END_S == 180
                && GuidedEcg.SAFETY_BH.endsWith("Stop if you feel dizzy.") && GuidedEcg.SAFETY_EX.endsWith("call 999.") && Baseline.PROVOKED_RUNS.equals("ABCDGHIX") && GuidedRun.byId("X").id.equals("X") && T.text(SRC + "EcgPage.java").contains("for (String[] kv : g.notes(l1)) ReadingNotes.put(d, startSec, kv[0], kv[1]);"));
        // R4
        T.ok("R4: AfeWatch missed-window path: 2 in a row; MainActivity runs it on the plan's records", AfeWatch.WIN_FLAG == 2 && T.text(SRC + "MainActivity.java").contains("lastPlanFrames147 = pf147;      // 0.147.0 R4") && T.text(SRC + "MainActivity.java").contains("try { winStep147(sp, st, snap, o); }"));
        // E1
        T.ok("E1: ExportAll, its dispatch line, LeadPull.servable, the two ExportService modes, copy A's button, ExportMark copy H", ExportAll.isZipName("MG_exall_B_1800000000123.zip") && LeadPull.servable("MG_exall_C_1800000000123.zip")
                && T.text(SRC + "LeadLinkReceiver.java").contains("try { ExportAll.receive(c, in); }") && T.text(SRC + "ExportService.java").contains("return exportAll147(c, in, startId);")
                && T.text(SRC + "HealthActivity.java").contains("Export everything (all straps + H10)") && T.text(SRC + "ExportMark.java").contains("if (CopyB.H) return \"H\";"));
        // H1
        String h1 = T.text(SRC + "H10Rec.java");
        T.ok("H1: H10Rec asks the recording status on every reconnect, the GET size rule, frames / bytes on the limit lines; DayLogActivity untouched", h1.contains("s without live data: asking the recording status (under ")
                && h1.contains("if (tooLong147()) txFail(200, \"reply longer than the file (\"") && h1.contains("String got = rxInfo147(); abortTx();") && !T.text(SRC + "DayLogActivity.java").contains("0.147.0"));
        // L2
        T.ok("L2: twelve designs in EcgDesigns.all(), the new bank items, battery session 8", EcgDesigns.l2().size() == 12 && EcgDesigns.all().keySet().containsAll(EcgDesigns.l2().keySet()) && HypothesisBank.seeded().item("HRVP") != null && EcgBattery.session(8) != null);
        // T2
        T.ok("T2: the PR note on both PR lines of the report, the chest-strap note on the strap HRV line", T.text(SRC + "EcgReport.java").contains("+ PR_WRIST_NOTE + \". \" + P_LEAD_TIP));      // 0.147.0 T2")
                && T.text(SRC + "StrapBeatCheck.java").contains("r.strapRmssd + \" ms\" + HRV_CHEST_NOTE + ") && StrapBeatCheck.HRV_CHEST_NOTE.contains("agrees with a chest strap within about 1 ms on clean readings"));
    }
}
