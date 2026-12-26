package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (T) NEW. The guards of item T of builder B150TEXT (reference-range and wording fixes from the norms audits NORMSECG P1-1 to P3-10 and NORMSBODY
//   N1 to N5, N7 to N10; N6 is B150SLEEP's, P2-6 / P2-7 / P2-8 are B150SIX's), on b149 c524abf: (1) STRIP-BACK: every file T touches, main and test, with its 0.150.0 lines out
//   (UpdateCheckTest.un150) = git c524abf byte for byte (SHA-256); (2) FILE VERSION 0.150.0 headers; every 0.150.0 T tag lives in T's files only (merge-safe: other builders' tags allowed);
//   the T lines send nothing to the strap, use no network, write no table, ask no permission, and no T line sits in an ECG analysis, strap, night-rule or schema file; (3) EVERY CHANGED
//   STRING PINNED: the new words are what the file says now and the old words live only in was-lines; (4) the colour edges: heart rate low 50 (was 60; coordinator decision 2), QRS 120 / 128
//   unchanged (decision 1, text only), QTc band 25, QTc red low 340, PR unchanged; ReadingSummary on 39 / 45 / 50 / 55 / 59 / 60 / 100 / 102 bpm and on QRS 100 / 104 / 111 / 119 ms with no
//   usual; (5) the texts the app builds (MetricMeaning rows, Explain sheets, SleepNight notes, the lifestyle card's heart-rate lead). Synthetic values only.

import java.nio.charset.StandardCharsets;

public final class Text150Test {
    private Text150Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c524abf (0.149.0)}: with UpdateCheckTest.un150 applied the file must equal it. */
    static final String[][] BASE_149 = {
        { "DoctorPage.java", "203f614841436a45e519df56f4bad3e21425e0134ecc4b64787c25880ee6f559" },
        { "EcgOpinion.java", "efbb6cd87101984550812896313cf3781d2768a2d104041e8ed4f632c6d7d7a5" },
        { "EcgReport.java", "f400033b338551a9e1fa6dee207aa3e1ff1641f3b9c055e6b7af0771220f50a9" },
        { "Explain.java", "9523f33142e27240fb56342c1c51f64035244e8f891e477c18e5b3396861c071" },
        { "HealthActivity.java", "e6582094de5fd120d9f1b02929e7501b0df46eeb1b8eb847681a7ae3f6a975fa" },
        { "Healthspan.java", "9be9396b7208127489c19bda344cd94de96b3a657f82808a6e53817a7fce47b5" },
        { "HrvScreen.java", "77ed5cbf3f7816d29e5f54f37462fbb4a2e93d128bb7dbf55d515937d3c2a9ba" },
        { "MetricMeaning.java", "bb8f49f332eea96151b49c5602c79929674f6d4667e2deae2ddc83b6188d26d2" },
        { "OnePage.java", "6040f01b3b38ec9c9fb13491cfe0c1e121cd9afce6d04e6978a1a162b084759a" },
        { "ProPdf.java", "95041426867f05dbac95a312c2b9c414aab8708facf52557d503106ead83759d" },
        { "SleepArch.java", "a66da4c40164822c8432ebc7180dd0dde6bafa4208d0a9ac6f69a257ae9d44eb" },
        { "SleepNight.java", "7de0d539a95c85d8278b6ea59725eddb78345bb14968a99dc7e469cff9a13997" },
        { "TodayActivity.java", "c524c0eec342d2a4bf9fe9c036f23ce44af33af2d4aa44a2f28aebe46be3bc81" },
        { "WellbeingModel.java", "6e74732a1e7b36b3ec4e20e091c05d705596ab92145c987e2dc487b384d8ffe5" },
        // INTEGRATE150 (coordinator): the three six-lead texts B150TEXT left for B150SIX (NORMSECG P2-6, P2-7 in SixWave; P2-8 in SixLead, X4's file), tagged T at the merge
        { "SixLead.java", "cb4027d14c752c7b027cd792a922ed512831f15f02226d891bcc959b73711400" },
        { "SixWave.java", "837f78f2d3c4433fa2ee615d004a3d40ba7f908058a40746aa926927004d2bd1" },
    };
    static final String[][] BASE_149_TESTS = {
        { "NightBreathFuseTest.java", "0a08b25f02e116d6d7e475a656abf60354548c3ee0e4f8ec677577225e5ed174" },
        { "Pin166Test.java", "2094d2b3e7ff7256e9f1806f8f554b041b3f999bd5d3361dc8b0956391709c53" },
        { "UpdateCheckTest.java", "5ca2f536e5a44b94a0316f0ad8a13e53d21bdfa716a87e63b5ade14f669e88c5" },
    };
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "send(0x", "execSQL", "insert(", "insertWith", "StrapRestart", "requestWindowProbe", "queueOp", "REBOOT",
            "BluetoothGatt", "BluetoothAdapter", "android.permission", "SendGate.", "Protocol.", "putBlob", ".update(", "0x8E", "0x8F", "0x90", "(byte) 0x53", "java.net", "HttpURLConnection", "Socket", "openConnection",
            "SharedPreferences.Editor", ".edit()", "FileOutputStream", "Files.write", "delete(", "NIGHT_RULE", "REST_RULE", "CREATE TABLE", "ALTER TABLE" };
    /** ECG analysis, strap, night-rule and schema files T must not touch. */
    static final String[] NO_T = { "EcgR16Analyzer.java", "EcgSegments.java", "W1Port.java", "LeadText.java", "LeadHistory.java", "LiveMeasure.java", "Live500.java", "ShapeGate.java",
            "EarlyType.java", "AfScreen.java", "StrapDecode.java", "StrapTrust.java", "StrapVerdict.java", "Protocol.java", "SendGate.java", "SleepStagerV3.java", "Stager2.java", "Stager2Night.java", "DayLog.java",
            "RhythmData.java", "HealthModel.java", "ReadingSummary.java", "MeaningBridge.java", "Baseline.java", "BaselineStore.java", "RhythmStatement.java", "BpTrend.java" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    static String noComments(String t) { return t.replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", ""); }
    static boolean isWas(String l) { return l.matches(".*      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$"); }
    static final java.util.regex.Pattern T_TAG = java.util.regex.Pattern.compile("// 0\\.150\\.0 T(?![A-Z0-9])");
    /** The code of every 0.150.0 T line of a file (not the was-lines, not the headers; other builders' 0.150.0 lines are not T's), the tag comments and comment lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder();
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.150.0") || isWas(l) || !T_TAG.matcher(l).find()) continue;
            String c = l; int k = c.indexOf("      // 0.150.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n');
        }
        return noComments(b.toString());
    }
    /** What a file says now: its text outside its 0.150.0 was-lines. */
    static String now(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (!isWas(l)) b.append(l).append('\n'); return b.toString(); }
    /** What a file says now, live: no was-line of any version, no FILE VERSION header, no 0.150.0 tag comment. */
    static String live(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (!l.trim().startsWith("// was: ") && !l.startsWith("// FILE VERSION ")) { int k = l.indexOf("      // 0.150.0 "); b.append(k >= 0 ? l.substring(0, k) : l).append('\n'); } return b.toString(); }
    /** Its 0.150.0 was-lines only. */
    static String was(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (isWas(l)) b.append(l).append('\n'); return b.toString(); }

    /** {file, new words (in the file now), old words (only in a was-line now), item}. Every string T changed. */
    static final String[][] PINS = {
        // MetricMeaning
        { "MetricMeaning.java", "\"On a 12-lead ECG the AHA/ACCF/HRS 2009 statement calls a QTc of 450 ms or more long for men and 460 ms or more long for women, and 390 ms or less short; in healthy people in their 50s, 98 in 100 men read under about 449 ms and 98 in 100 women under about 456 ms (Fridericia; Rijnbeek 2014, 13,354 Dutch adults). \"", "\"Usual adult range on a 12-lead ECG: 390 to 450 ms for men and 390 to 460 ms for women (AHA/ACCF/HRS 2009). \"", "P2-5" },
        { "MetricMeaning.java", "*  with lead II of a 12-lead ECG (Hoek et al., Europace 2026,", "*  with a 12-lead QTc (Hoek et al., Europace 2026,", "P1-3" },
        { "MetricMeaning.java", "\"A single wrist lead agrees with a 12-lead QT only within about 25 ms either way (Hoek et al., Europace 2026: in 22 healthy young adults", "\"A single wrist lead agrees with a 12-lead QTc only within about 25 ms either way (Hoek et al., Europace 2026: a smartwatch's lead I read 9.5 ms shorter on average", "P1-3" },
        { "MetricMeaning.java", "m.range = \"At rest 50 to 100 bpm is the usual adult range (the 2018 ACC/AHA/HRS guideline calls under 50 a slow rate; older texts say 60 to 100).", "m.range = \"At rest 60 to 100 bpm is the usual adult range. 50 to 59 is common in rested or fit adults and is not a concern on its own.\";", "P1-2" },
        { "MetricMeaning.java", "m.rangeShort = \"50 to 100 bpm at rest\"; m.low = 50; m.high = 100; m.unc = 1;", "m.rangeShort = \"60 to 100 bpm at rest\"; m.low = 60; m.high = 100; m.unc = 1;", "P1-2" },
        { "MetricMeaning.java", "m.redLow = 40; m.redHigh = 100 + m.unc;      // 40 to 49 stays amber at most", "m.redLow = 40; m.redHigh = 100 + m.unc;      // 40 to 59 stays amber at most", "P1-2" },
        { "MetricMeaning.java", "\"There is no single adult range. Across 15 studies of 5-minute recordings in healthy adults the study averages ran from 19 to 75 ms (overall 42 ms; Nunan 2010).", "\"There is no single adult range. Five-minute recordings in healthy adults average 42 ms (usual 19 to 75 ms), and RMSSD falls with age, to about half its value in the 20s by the 50s.", "N5" },
        { "MetricMeaning.java", "often sit below the 5-minute averages at that age (about 23 ms for men and 26 ms for women aged 45 to 54)\";", "often sit below the 19 to 75 ms quoted for younger adults\";", "N5" },
        { "MetricMeaning.java", "have study averages of about 50 ms (from 32 to 93 across 27 studies; Nunan 2010); men aged 45 to 54 average about 37 ms (Voss 2015).\";", "average about 50 ms (32 to 93); men aged 45 to 54 average about 37 ms.\";", "N5" },
        { "MetricMeaning.java", "men aged 45 to 54 average about 6 % over 5 minutes (Voss 2015).\";", "men aged 45 to 54 average about 6 % over 5 minutes.\";", "N5" },
        { "MetricMeaning.java", "\"Usual adult range: under 120 ms rules out a bundle-branch block on a 12-lead ECG; the AHA/ACCF/HRS 2009 statement calls over 110 ms abnormal in adults, and men run about 8 to 10 ms longer than women. Lead I through this strap read QRS", "\"Usual adult range: under 120 ms, on a 12-lead ECG. Lead I through this strap read QRS", "P1-1" },
        { "MetricMeaning.java", "\"If it is above 120 ms once the app's 10 ms offset is added: repeat with a still, steady hold.\"", "\"If it is above 120 ms: repeat with a still, steady hold.\"", "P1-1" },
        { "MetricMeaning.java", "\"At 120 ms or more on repeat good readings (once the 10 ms offset is added) it is worth showing to a doctor; 110 to 119 ms is often harmless. One wrist lead cannot say why. \" + SAFETY", "\"Above 120 ms on repeat good readings is worth showing to a doctor; one wrist lead cannot say why. \" + SAFETY", "P1-1" },
        { "MetricMeaning.java", "\" The same statement calls 390 ms or less short, but about 1 in 8 healthy men and 1 in 20 healthy women in their 50s read 390 ms or less on a 12-lead ECG (PTB-XL), and short-QT syndrome is only considered at 320 ms or less, or 360 ms or less together with fainting from a rhythm problem or a family history of sudden death (ESC 2022), so 340 to 390 ms on this lead is mostly the method. \"", "\" The same statement calls 390 ms or less short, but short-QT syndrome itself is only considered at about 340 ms or less, so 340 to 390 ms on this lead is mostly the method. \"", "P1-4" },
        { "MetricMeaning.java", "\"As heart rate: 50 to 100 bpm at rest. The app judges the report's own heart rate, not this one.\"", "\"As heart rate: 60 to 100 bpm at rest. The app judges the report's own heart rate, not this one.\"", "P1-2" },
        { "MetricMeaning.java", "\"On 7 nights with a chest strap (Polar H10) this night value read 1.0 to 1.55 times the chest strap's (median 1.25); in short daytime windows the strap reads 1.5 to 2 times higher. It is not comparable with the ECG HRV of a seated reading.\"", "\"The optical intervals read about 1.5 to 1.8 times higher than a chest-strap ECG, so this is not comparable with the ECG HRV.\"", "N1" },
        // EcgOpinion
        { "EcgOpinion.java", " *  - resting heart rate 50 to 100 bpm (2018 ACC/AHA/HRS bradycardia guideline, Kusumoto 2019: under 50 is slow; older texts 60 to 100)", " *  - resting heart rate 60 to 100 bpm (standard adult resting range)", "P1-2" },
        { "EcgOpinion.java", "\"Inside the usual adult resting range of 50 to 100 beats a minute, at its slow end. Common in fit people and when completely relaxed.\"", "\"Just under the usual 60 to 100 resting range. Common in fit people and when completely relaxed.\"", "P1-2" },
        { "EcgOpinion.java", "\"Inside the usual adult resting range of 50 to 100 beats a minute.\"", "\"Inside the usual adult resting range of 60 to 100 beats a minute.\"", "P1-2" },
        { "EcgOpinion.java", "+ \"Yours is at or below 390 ms, which the 2009 statement calls short; about 1 in 8 healthy men in their 50s read this low on a 12-lead ECG. That cannot be called a short QT", "+ \"Yours is at or below the short limit. That cannot be called a short QT", "P1-4" },
        { "EcgOpinion.java", "\"Kusumoto FM, Schoenfeld MH, Barrett C, et al. (2019). 2018 ACC/AHA/HRS guideline on the evaluation and management of patients with bradycardia and cardiac conduction delay. J Am Coll Cardiol 74:e51-e156.\",", null, "P1-2" },
        { "EcgOpinion.java", "\"Rijnbeek PR, van Herpen G, Bots ML, et al. (2014). Normal values of the electrocardiogram for ages 16-90 years. J Electrocardiol 47:914-921.\",", null, "P2-5" },
        { "EcgOpinion.java", " *  - short-term RMSSD in healthy adults: mean 42 ms, study averages 19 to 75 ms; SDNN mean 50 ms, study averages 32 to 93 ms; men aged 45 to 54, 5 minutes lying down: RMSSD mean 23 ms (Voss 2015, KORA)", " *  - short-term RMSSD in healthy adults: mean 42 ms, range 19 to 75 ms; SDNN mean 50 ms, range 32 to 93 ms", "N5" },
        { "EcgOpinion.java", "static final String HRV_REF = \"Published 5-minute values in healthy adults: study averages of 19 to 75 ms (overall 42 ms; Nunan 2010), mostly from younger people. RMSSD falls with age (men aged 45 to 54 lying down averaged about 23 ms; Voss 2015), \"", "static final String HRV_REF = \"Published 5-minute values in healthy adults average 42 ms (19 to 75 ms), mostly from younger people. RMSSD falls with age, to about half its 20s value by the 50s, \"", "N5" },
        { "EcgOpinion.java", "\"Voss A, Schroeder R, Heitmann A, Peters A, Perz S (2015). Short-term heart rate variability: influence of gender and age in healthy subjects. PLoS ONE 10:e0118308.\",", null, "N5" },
        { "EcgReport.java", "Across 15 studies of healthy adults measured over 5 minutes the study averages ran from 19 to 75 ms (overall 42 ms; Nunan 2010); men aged 45 to 54 lying down averaged about 23 ms (Voss 2015). Your recording is shorter", "Healthy adults measured over 5 minutes average 42 ms (usual range 19 to 75 ms). Your recording is shorter", "N5" },
        { "ProPdf.java", "RMSSD falls with age (men aged 45 to 54 lying down averaged about 23 ms over 5 minutes; Voss 2015), and a 1 to 3 minute seated reading", "RMSSD falls with age, to about half its 20s value by the 50s, and a 1 to 3 minute seated reading", "N5" },
        // Explain
        { "Explain.java", "{READ, \"At rest 50 to 100 beats a minute is the usual adult range; your own resting rate is often lower.", "{READ, \"At rest 60 to 100 beats a minute is the usual adult range; your own resting rate is often lower.", "P1-2" },
        { "Explain.java", "A day-to-day change of 10 to 15 points is typical, and 25 or more is not rare.\"}", "A day-to-day change of 10 to 15 points is normal noise.\"}", "N8" },
        { "Explain.java", "From the wrist the strap measures the pulse by light: over a whole night it read 1.0 to 1.55 times a chest strap's value (median 1.25, 7 nights), in short daytime windows 1.5 to 2 times, so the two columns", "From the wrist the strap measures the pulse by light, which reads about 1.5 to 1.8 times higher than a chest strap, so the two columns", "N1" },
        { "Explain.java", "{READ, \"Deep sleep falls with age and is lower in men (Sleep Heart Health Study: women had about twice men's deep sleep). For adults in their 40s and 50s the app uses very roughly 3 to 25 % of sleep in deep sleep (typical 13 % for men, 17 % for women) and 12 to 28 % in REM, the same band as the architecture card, which shows the range for your age. Individual nights vary a lot.\"}", "{READ, \"Typical healthy adults spend very roughly 13 to 23 % of sleep in deep sleep and 20 to 25 % in REM, with light sleep making up the rest. Individual nights vary a lot.\"}", "N2" },
        { "Explain.java", "Typical healthy sleepers sit around 94 to 98 %. Healthy sleepers' median is about 96.5 % (about 95 % over 60), and they spend a tenth of the night below about 94.7 % (Gries 1996). A few windows", "Typical healthy sleepers sit around 94 to 98 %. A few windows", "N7" },
        { "Explain.java", "{READ, \"In 10,000 adults measured from wrist beat intervals the same way, 90 % of nights were 11.8 to 19.2 breaths a minute (average 15.4, a little lower with age; Natarajan 2021). Some people sit lower; the app compares only with your own nights and counts only a rise. A sudden rise", "{READ, \"Adults usually breathe about 12 to 16 times a minute asleep. A sudden rise", "N4" },
        { "Explain.java", "A day-to-day change of 10 to 15 points is typical, and 25 or more is not rare; look for a run of low nights.", "A day-to-day change of 10 to 15 points is normal; look for a run of low nights.", "N8" },
        { "Explain.java", ". In 10,000 adults measured from wrist beat intervals the same way, 90 % of nights were 11.8 to 19.2 breaths a minute (average 15.4, a little lower with age; Natarajan 2021). Some people sit lower; the app compares only with your own nights and counts only a rise; a jump on a night", ". Adults usually breathe about 12 to 16 times a minute asleep; a jump on a night", "N4" },
        { "Explain.java", "Its optical HRV reads about 1.25 times a chest strap's over a night (1.0 to 1.55 on 7 nights) and is noisier", "Its optical HRV reads about 1.5 times a chest strap's and is noisier", "N1" },
        // EcgReport
        { "EcgReport.java", "\"The usual adult resting range is 50 to 100 beats a minute (older texts say 60 to 100). Fit people are often in the 40s and 50s.", "\"The usual adult resting range is 60 to 100 beats a minute. Fit people are often in the 40s and 50s.", "P1-2" },
        { "EcgReport.java", "else if (hr < 50) hrLead = \"Yours (\" + Math.round(hr) + \" bpm) is below the usual 50 to 100 range. That is common in people who train regularly and in people who are very relaxed.\";", "else if (hr < 60) hrLead = \"Yours (\" + Math.round(hr) + \" bpm) is below the usual 60 to 100 range. That is common in people who train regularly and in people who are very relaxed.\";", "P1-2" },
        { "EcgReport.java", "bpm) is above the usual 50 to 100 range. Recent activity,", "bpm) is above the usual 60 to 100 range. Recent activity,", "P1-2" },
        { "EcgReport.java", "bpm) is inside the usual 50 to 100 range.\";", "bpm) is inside the usual 60 to 100 range.\";", "P1-2" },
        { "EcgReport.java", ".append(\"Tested against 104 ECG records annotated by a cardiologist, the typical error was 8 ms for QRS and 10 ms for PR, and the median error 11 ms for QT, \")", ".append(\"Tested against 104 ECG records annotated by a cardiologist, the typical error was 8 ms for QRS, 10 ms for PR and 12 ms for QT, \")", "P3-9" },
        { "EcgReport.java", ".append(\"but about one PR value in four can be off by more than 20 ms, and about one QT value in ten by more than 50 ms. This test does not cover this strap's own lead. \")", ".append(\"but about one PR or QT value in four can be off by more than 20 ms. This test does not cover this strap's own lead. \")", "P3-9" },
        // ProPdf
        { "ProPdf.java", "\"50 to 100 at rest\"}, {\"Irregularity (nRMSSD)\"", "\"60 to 100 at rest\"}, {\"Irregularity (nRMSSD)\"", "P1-2" },
        { "ProPdf.java", "{\"QRS\", ciTxt(v.qrs, r.ci[0], \"ms\"), \"110 or less; 120 = BBB\"}, {\"QT\", ciTxt(v.qt, r.ci[2], \"ms\"), \"median error 11 ms (QT Database)\"}", "{\"QRS\", ciTxt(v.qrs, r.ci[0], \"ms\"), \"<120; method based\"}, {\"QT\", ciTxt(v.qt, r.ci[2], \"ms\"), \"accuracy +-40 ms\"}", "P1-1 P3-9" },
        { "ProPdf.java", "{\"QRS duration\", ciTxt(v.qrs, r.ci[0], \"ms\"), \"up to 110 ms\", \"Slope threshold", "{\"QRS duration\", ciTxt(v.qrs, r.ci[0], \"ms\"), \"under 120 ms\", \"Slope threshold", "P1-1" },
        { "ProPdf.java", "\"QRS onset to the tangent T end; repeatable; against the QT Database the median error was about 11 ms, and about 1 in 10 readings was more than 50 ms off.\"", "\"QRS onset to the tangent T end; repeatable, but absolute accuracy about 40 ms (QT Database test).\"", "P3-9" },
        // DoctorPage / OnePage
        { "DoctorPage.java", "This strap's QTcF has not been compared with a 12-lead ECG taken at the same time; the method was checked on public 12-lead records.</li>", "averaged beat. It has not been compared with a 12-lead ECG.</li>", "P3-10" },
        { "EcgReport.java", "\"Fridericia corrects for heart rate better than Bazett (Luo 2004, 10,303 normal ECGs; Vandenberk 2016). In 51 healthy adults measured with this same code,", "\"the most reliable across heart rates in a study of 22,000 healthy people. In 51 healthy adults measured with this same code,", "P3-10" },
        { "OnePage.java", "\"Fridericia corrects for heart rate better than Bazett (Luo 2004, 10,303 normal ECGs; Vandenberk 2016); 51 healthy adults here: median 400, middle half 390 to 412\"", "\"best across heart rates (22,000 healthy people); 51 healthy adults here: median 400, middle half 390 to 412\"", "P3-10" },
        // sleep / HRV screens
        { "SleepNight.java", "static final String EFF_NOTE = \"Efficiency here is time asleep as a share of the time from when you lay still:", null, "N3" },
        { "SleepNight.java", "static final String EFF_SHORT = \"Efficiency counts from when you lay still, not from lights out, so it reads higher than a sleep lab's.\";", null, "N3" },
        { "HealthActivity.java", "        kv(c, \"Efficiency\", Math.round(n.effPct) + \" %\");\n        note(c, SleepNight.EFF_NOTE);      // 0.150.0 T: N3", null, "N3" },
        { "TodayActivity.java", "c.addView(tv(SleepNight.EFF_SHORT, 11, DIM, false), lp(-2, -2, 6));      // 0.150.0 T: N3", null, "N3" },
        { "TodayActivity.java", "which read about 1.25 times a chest strap's over a night (1.0 to 1.55 on 7 nights with a Polar H10). Use it for your own trend", "which read about 1.5 times higher than an ECG chest strap did on the validation night. Use it for your own trend", "N1" },
        { "HrvScreen.java", "(18 windows, 26 to 29 Oct), but only about 1.25 times over whole nights (1.0 to 1.55 on 7 nights with a chest strap), so treat night values as a slight overestimate.", "(18 windows, 26 to 29 Oct), so treat night values as an upper estimate.", "N1" },
        { "HrvScreen.java", "falls to about 47 % of its value at age 10 to 19 by the 50s and then levels off (Umetani 1998). Men 45 to 54, 5 minutes lying down: RMSSD about 23 ms, SDNN about 37 ms and pNN50 about 6 % on average (Voss 2015, 235 men).", "falls to about 47 % of its 20s value by the 50s and then levels off (Umetani 1998). Men 45 to 54: SDNN about 37 ms, pNN50 about 6 % (Voss 2015).", "N5" },
        { "WellbeingModel.java", "\"Close to 7 h, the least the AASM and Sleep Research Society recommend for adults. A steady wake-up time helps more than chasing extra hours.\"", "\"Close to your 7 h mark. A steady wake-up time helps more than chasing extra hours.\"", "N9" },
        { "Healthspan.java", "(7 to 9 h is the recommended range for adults, National Sleep Foundation): not scored", "(7 to 9 h is the lowest-risk range): not scored", "N9" },
        { "SleepArch.java", "// Source of SL8 expected_n3 (NORMSBODY N10, 22 Dec 2026): SL8 is this project's audit item, not a paper, and the band is not traced to one published table.", null, "N10" },
        // INTEGRATE150 (coordinator): NORMSECG P2-6 / P2-7 (SixWave) and P2-8 (SixLead), text only
        { "SixWave.java", "String who = sex == 1 ? \"men under 73° in 95 of 100 (sex as set in the app)\" : sex == 2 ? \"women under 67° in 95 of 100 (sex as set in the app)\" : \"under 73° (men) or 67° (women) in 95 of 100\";", "String who = sex == 1 ? \"men: under 73° in 95 of 100 (sex as set in the app)\"", "P2-6" },
        { "SixWave.java", "return \"usual in a general population aged 45 to 64 (ARIC study): \" + who + \"; among ECGs read as normal, 95 in 100 are under about 50° in men and women alike (PTB-XL); 100° or more is abnormal on a 12-lead ECG. This is the frontal angle; the spatial one from a 12-lead runs wider. A research number on straps, not a diagnosis.\";", "return \"usual in adults aged 45 to 64 (ARIC study), \" + who", "P2-6" },
        { "SixWave.java", "out.add(\"Usual adult axes on a 12-lead ECG  ·  QRS -30° to +90° (AHA/ACCF/HRS 2009), turning left with age: in healthy people in their 50s the QRS axis is about +55° (men) and +40° (women), T about 0° to +85°, P about 0° to +80° (Rijnbeek 2014).\");", null, "P2-7" },
        { "SixLead.java", "lies between about 0° and +80°: in healthy people in their 50s, +3° to +81° in men and -1° to +80° in women in 96 of 100, Rijnbeek 2014).", "lies between about 0° and +80°). Check which strap", "P2-8" },
    };

    public static void main(String[] a) throws Exception {
        T.suite("Text150Test");
        // (0) un150 unit cases (the shared strip chain)
        T.eq("un150: drops a tagged line and a FILE VERSION 0.150.0 header", "a\nc\n", UpdateCheckTest.un150("a\nb      // 0.150.0 T: x\n// FILE VERSION 0.150.0 (x)\nc\n"));
        T.eq("un150: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.148.0 Y: note\ny",
            UpdateCheckTest.un150("x\n    // was: orig();      // 0.148.0 Y: note      // 0.150.0 T (was)\n    neu();      // 0.150.0 T: z\ny"));
        T.ok("un149 calls un150 first", UpdateCheckTest.un149("a\nb      // 0.150.0 T: x\n").equals("a\n"));

        // (1) STRIP-BACK
        for (String[] f : BASE_149) T.eq("strip-back: " + f[0] + " minus its 0.150.0 lines = c524abf", f[1], sha(UpdateCheckTest.un150(T.text(SRC + f[0]))));
        for (String[] f : BASE_149_TESTS) T.eq("strip-back: test " + f[0] + " minus its 0.150.0 lines = c524abf", f[1], sha(UpdateCheckTest.un150(T.text(TSRC + f[0]))));

        // (2) headers, tags, deny list, files T must not touch
        for (String[] f : BASE_149) T.ok(f[0] + ": FILE VERSION 0.150.0 (T) header", ("\n" + T.text(SRC + f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): (T) "));
        T.ok("test NightBreathFuseTest: FILE VERSION 0.150.0 (T) header", ("\n" + T.text(TSRC + "NightBreathFuseTest.java")).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): (T) "));
        T.ok("test Text150Test: new, its FILE VERSION 0.150.0 header first", T.text(TSRC + "Text150Test.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): (T) NEW."));
        StringBuilder deny = new StringBuilder();
        for (String[] f : BASE_149) {
            String t = T.text(SRC + f[0]);
            T.ok(f[0] + ": holds T lines", T_TAG.matcher(t).find());
            String code = tagged(t);
            for (String d : DENY) if (code.contains(d)) deny.append(' ').append(f[0]).append(':').append(d);
        }
        { java.util.Set<String> mine = new java.util.HashSet<>(); for (String[] f : BASE_149) mine.add(SRC + f[0]); mine.add(TSRC + "NightBreathFuseTest.java"); mine.add(TSRC + "Text150Test.java");
          StringBuilder stray = new StringBuilder();
          for (String dir : new String[] { SRC, TSRC }) { java.io.File[] fs = T.repo(dir).listFiles(); if (fs == null) continue;
              for (java.io.File x : fs) if (x.getName().endsWith(".java") && !mine.contains(dir + x.getName()) && T_TAG.matcher(T.text(dir + x.getName())).find()) stray.append(' ').append(x.getName()); }
          T.eq("every 0.150.0 T tag lives in T's files only (main files above, NightBreathFuseTest, this test)", "", stray.toString()); }
        T.eq("the T lines send nothing to the strap, use no network, write no file or table, ask no permission and touch no night / rest rule", "", deny.toString());
        StringBuilder touched = new StringBuilder();
        for (String f : NO_T) { java.io.File x = T.repo(SRC + f); if (x.isFile() && T_TAG.matcher(T.text(SRC + f)).find()) touched.append(' ').append(f); }
        T.eq("no T line in the ECG analysis, strap, six-lead, night-rule, summary-logic or schema files (SixWave / SixLead: only the three text lines P2-6 / P2-7 / P2-8, added at the merge)", "", touched.toString());
        T.ok("no T line in AndroidManifest.xml or build.gradle", !T.text("app/src/main/AndroidManifest.xml").contains("0.150.0 T") && !T.text("app/build.gradle").contains("0.150.0 T"));

        // (3) every changed string pinned: the new words are what the file says now; the old words only in a was-line
        for (String[] p : PINS) {
            String t = T.text(SRC + p[0]), nw = now(t);
            T.ok(p[3] + " " + p[0] + ": says now: " + p[1].substring(0, Math.min(90, p[1].length())), nw.contains(p[1]));
            if (p[2] != null) T.ok(p[3] + " " + p[0] + ": the old words only in a was-line: " + p[2].substring(0, Math.min(90, p[2].length())), !live(t).contains(p[2]) && was(t).contains(p[2]));
        }
        { String t = T.text(TSRC + "NightBreathFuseTest.java");
          T.ok("NightBreathFuseTest: the breathing-card check renewed on purpose (N4), the old check kept as its was-line", now(t).contains("in 98 %. In 10,000 adults measured\"));") && was(t).contains("in 98 %. Adults usually\"));")); }
        StringBuilder old = new StringBuilder();
        for (String[] f : BASE_149) { String nw = live(T.text(SRC + f[0]));
            for (String o : new String[] { "usual 60 to 100", "60 to 100 bpm at rest", "range of 60 to 100", "range is 60 to 100 beats", "At rest 60 to 100", "\"60 to 100 at rest\"", "1.5 to 1.8 times", "half its 20s value by", "usual range 19 to 75", "(19 to 75 ms)", "12 to 16 times a minute asleep", "13 to 23 % of sleep", "22,000 healthy people", "accuracy +-40 ms", "about 40 ms (QT Database test)", "lowest-risk range", "your 7 h mark", "of its 20s value", "usual 19 to 75" })
                if (nw.contains(o)) old.append(' ').append(f[0]).append(':').append(o); }
        T.eq("no touched file still says an old reference phrase outside its was-lines (and their headers)", "", old.toString());

        // (4) the colour edges (coordinator decisions 1 and 2) and ReadingSummary with no usual
        MetricMeaning hr = MetricMeaning.get(MetricMeaning.HR), qrs = MetricMeaning.get(MetricMeaning.QRS), qtc = MetricMeaning.get(MetricMeaning.QTC), pr = MetricMeaning.get(MetricMeaning.PR);
        T.ok("P1-2: heart rate low edge 50 (was 60), high 100, red edges 40 / 101 unchanged", hr.low == 50 && hr.high == 100 && hr.redLow == 40 && hr.redHigh == 101 && hr.unc == 1 && hr.leadOffset == 0);
        T.eq("P1-2: heart rate rangeShort", "50 to 100 bpm at rest", hr.rangeShort);
        // was: T.ok("P1-1 text only: QRS edges unchanged (high 120, red 128, offset 10, rangeShort 'under 120 ms', no low edge)", qrs.high == 120 && qrs.redHigh == 128 && qrs.leadOffset == 10 && "under 120 ms".equals(qrs.rangeShort) && Double.isNaN(qrs.low) && Double.isNaN(qrs.redLow));      // 0.155.0 PINS (was)
        T.ok("P1-1 text only: QRS edges unchanged (high 120, red 128, usual step 18, rangeShort 'under 120 ms', no low edge)", qrs.high == 120 && qrs.redHigh == 128 && qrs.leadOffset == 18 && "under 120 ms".equals(qrs.rangeShort) && Double.isNaN(qrs.low) && Double.isNaN(qrs.redLow));      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // was: T.ok("QTc edges unchanged (390 / 450, red 340 / 475, offset 8.3, band 25; women 460 / 485)", qtc.low == 390 && qtc.high == 450 && qtc.redLow == 340 && qtc.redHigh == 475 && qtc.leadOffset == 8.3 && MetricMeaning.QTC_BAND == 25      // 0.155.0 PINS (was)
        T.ok("QTc edges unchanged (390 / 450, red 340 / 475, offset 5, band 25; women 460 / 485)", qtc.low == 390 && qtc.high == 450 && qtc.redLow == 340 && qtc.redHigh == 475 && qtc.leadOffset == 5 && MetricMeaning.QTC_BAND == 25      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
                && MetricMeaning.qtcFor(true).high == 460 && MetricMeaning.qtcFor(true).redHigh == 485);
        // was: T.ok("PR edges unchanged (120 / 200, offset 10, no red)", pr.low == 120 && pr.high == 200 && pr.leadOffset == 10 && !pr.canBeRed());      // 0.155.0 PINS (was)
        T.ok("PR edges unchanged (120 / 200, offset 28, no red)", pr.low == 120 && pr.high == 200 && pr.leadOffset == 28 && !pr.canBeRed());      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        int[][] hrWant = { { 39, ReadingSummary.AMBER, ReadingSummary.AD_OUT_LO }, { 45, ReadingSummary.AMBER, ReadingSummary.AD_EDGE_LO }, { 49, ReadingSummary.AMBER, ReadingSummary.AD_EDGE_LO },
                { 50, ReadingSummary.GREEN, ReadingSummary.AD_IN }, { 55, ReadingSummary.GREEN, ReadingSummary.AD_IN }, { 59, ReadingSummary.GREEN, ReadingSummary.AD_IN }, { 60, ReadingSummary.GREEN, ReadingSummary.AD_IN },
                { 100, ReadingSummary.GREEN, ReadingSummary.AD_IN }, { 102, ReadingSummary.AMBER, ReadingSummary.AD_OUT_HI } };
        for (int[] w : hrWant) { ReadingSummary.Line l = ReadingSummary.judge(hr, w[0], null);
            T.ok("P1-2: heart rate " + w[0] + " bpm with no usual: " + ReadingSummary.COLOUR[w[1]] + " (adult code " + w[2] + "), got " + ReadingSummary.COLOUR[l.colour] + " / " + l.adult, l.colour == w[1] && l.adult == w[2]); }
        ReadingSummary.Line l55 = ReadingSummary.judge(hr, 55, null);
        T.eq("P1-2: the 55 bpm clause (was 'below the usual adult range (60 to 100 bpm at rest)', amber)", "Heart rate 55 bpm is inside the usual adult range (50 to 100 bpm at rest)", l55.clause);
        ReadingSummary.Line l45 = ReadingSummary.judge(hr, 45, null);
        T.ok("P1-2: 45 bpm is below the usual adult range (50 to 100 bpm at rest), with the slow-rate reason", l45.clause.equals("Heart rate 45 bpm is below the usual adult range (50 to 100 bpm at rest)") && l45.text.contains(hr.lowWhy));
        double[][] qrsWant = { { 100, ReadingSummary.GREEN }, { 104, ReadingSummary.GREEN }, { 110, ReadingSummary.GREEN }, { 111, ReadingSummary.AMBER }, { 119, ReadingSummary.AMBER } };
        for (double[] w : qrsWant) { ReadingSummary.Line l = ReadingSummary.judge(qrs, w[0], null);
            // was: T.ok("P1-1 text only: QRS " + (int) w[0] + " ms shown (compared " + (int) (w[0] + 10) + ") with no usual stays " + ReadingSummary.COLOUR[(int) w[1]] + " as at c524abf, got " + ReadingSummary.COLOUR[l.colour], l.colour == (int) w[1]); }      // 0.155.0 PINS (was)
            T.ok("P1-1 text only: QRS " + (int) w[0] + " ms shown (compared " + (int) LeadEstimate.qrs(w[0]) + ") with no usual is " + ReadingSummary.COLOUR[(int) w[1]] + " got " + ReadingSummary.COLOUR[l.colour], l.colour == (int) w[1]); }      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        T.ok("P1-1: the QRS clause still names the 120 edge it colours by", ReadingSummary.judge(qrs, 104, null).clause.contains("inside the usual adult range (under 120 ms), compared as 114"));

        // (5) the texts the app builds
        T.ok("P1-2 / P1-3 / P1-4 / P2-5 / N5 / N1: the MetricMeaning sheets (rows) show the new range texts", rowRange(hr).equals(hr.range) && hr.range.startsWith("At rest 50 to 100 bpm") && rowRange(qtc).startsWith(MetricMeaning.QTC_REF)
                && rowRange(qtc).endsWith(MetricMeaning.QTC_BAND_TEXT) && rowRange(MetricMeaning.qtcFor(true)).endsWith(MetricMeaning.QTC_BAND_TEXT) && qtc.range.contains("(ESC 2022)")
                && MetricMeaning.get(MetricMeaning.STRAP_HR).range.startsWith("As heart rate: 50 to 100 bpm at rest.") && MetricMeaning.get(MetricMeaning.HRV_NIGHT).strap.contains("median 1.25"));
        T.ok("P1-3: QTC_BAND_TEXT names lead II, the 22 young adults and the opposite-sign study; still 'more than 25 ms over'", MetricMeaning.QTC_BAND_TEXT.contains("lead II of a 12-lead ECG") && MetricMeaning.QTC_BAND_TEXT.contains("in 22 healthy young adults")
                && MetricMeaning.QTC_BAND_TEXT.contains("van Steijn et al., EHJ Digital Health 2026") && MetricMeaning.QTC_BAND_TEXT.contains("more than 25 ms over"));
        T.ok("P2-5: QTC_REF keeps its second sentence", MetricMeaning.QTC_REF.endsWith("This is one lead from wrist to finger and can read tens of ms away from a 12-lead, so compare mainly with your own usual; one value outside the range is a reason to repeat, not a result."));
        T.ok("P2-5: Explain.trend('QTc') ends with the new QTC_REF", Explain.trend("QTc").endsWith(MetricMeaning.QTC_REF));
        T.ok("N5: the RMSSD sheet and its no-range clause use the Voss 2015 means (23 / 26 ms), not the unverified medians", MetricMeaning.get(MetricMeaning.RMSSD).range.contains("averaged about 23 ms and women about 26 ms") && !MetricMeaning.get(MetricMeaning.RMSSD).range.contains("16 to 30")
                && ReadingSummary.judge(MetricMeaning.get(MetricMeaning.RMSSD), 12, null).text.contains("No usual adult range is used: people differ too much for one adult range, and short seated readings in the 50s often sit below the 5-minute averages at that age (about 23 ms for men and 26 ms for women aged 45 to 54)."));
        T.ok("P1-2: Explain.heartNow READ", rowOf(Explain.heartNow(180), Explain.READ).startsWith("At rest 50 to 100 beats a minute is the usual adult range; your own resting rate is often lower."));
        T.ok("N8: Explain.recoveryBands WATCH and Explain.trend('Recovery')", rowOf(Explain.recoveryBands(), Explain.WATCH).endsWith("A day-to-day change of 10 to 15 points is typical, and 25 or more is not rare.") && Explain.trend("Recovery").endsWith("A day-to-day change of 10 to 15 points is typical, and 25 or more is not rare; look for a run of low nights."));
        T.ok("N1: Explain.beatToBeat HOW", rowOf(Explain.beatToBeat(), Explain.HOW).contains("over a whole night it read 1.0 to 1.55 times a chest strap's value (median 1.25, 7 nights)"));
        T.ok("N2: Explain.sleepShape READ, both versions, one band (SleepArch.expectedN3 40-59 men 3 / 13 / 25, women 5 / 17; REM 12-28)", rowOf(Explain.sleepShape(false), Explain.READ).equals(rowOf(Explain.sleepShape(true), Explain.READ))
                && rowOf(Explain.sleepShape(true), Explain.READ).contains("3 to 25 % of sleep in deep sleep (typical 13 % for men, 17 % for women) and 12 to 28 % in REM") && SleepArch.expectedN3(53, Boolean.TRUE)[0] == 3 && SleepArch.expectedN3(53, Boolean.TRUE)[1] == 13
                && SleepArch.expectedN3(53, Boolean.TRUE)[2] == 25 && SleepArch.expectedN3(53, Boolean.FALSE)[1] == 17 && SleepArch.REM_LO == 12 && SleepArch.REM_HI == 28);
        T.ok("N7: Explain.spo2 READ names Gries 1996", rowOf(Explain.spo2(), Explain.READ).contains("median is about 96.5 % (about 95 % over 60), and they spend a tenth of the night below about 94.7 % (Gries 1996)"));
        T.ok("N4: Explain.monitor('Breathing') READ and Explain.trend('Breathing')", rowOf(Explain.monitor("Breathing"), Explain.READ).startsWith("In 10,000 adults measured from wrist beat intervals the same way, 90 % of nights were 11.8 to 19.2 breaths a minute")
                && Explain.trend("Breathing").contains(SleepNight.BR_NIGHT_CHECK + ". In 10,000 adults measured from wrist beat intervals the same way, 90 % of nights were 11.8 to 19.2 breaths a minute (average 15.4, a little lower with age; Natarajan 2021)."));
        T.ok("N1: Explain.fatigue WATCH", rowOf(Explain.fatigue(), Explain.WATCH).contains("Its optical HRV reads about 1.25 times a chest strap's over a night (1.0 to 1.55 on 7 nights) and is noisier"));
        T.ok("N3: SleepNight.EFF_NOTE / EFF_SHORT (Mitterling 2015 lab figures; counts from stillness)", SleepNight.EFF_NOTE.contains("about 87 % under 30 and about 80 % over 60 (Mitterling 2015)") && SleepNight.EFF_NOTE.startsWith("Efficiency here is time asleep as a share of the time from when you lay still")
                && SleepNight.EFF_SHORT.equals("Efficiency counts from when you lay still, not from lights out, so it reads higher than a sleep lab's."));
        EcgR16Analyzer.Result r = new EcgR16Analyzer.Result(); r.inconclusive = false;
        String lead55 = hrLead(r, 55), lead45 = hrLead(r, 45), lead105 = hrLead(r, 105), lead70 = hrLead(r, 70);
        T.ok("P1-2: the lifestyle card's heart-rate lead: 55 bpm inside 50 to 100 (was 'below the usual 60 to 100'), 45 below, 105 above, 70 inside", lead55.contains("Yours (55 bpm) is inside the usual 50 to 100 range.")
                && lead45.contains("Yours (45 bpm) is below the usual 50 to 100 range.") && lead105.contains("Yours (105 bpm) is above the usual 50 to 100 range.") && lead70.contains("Yours (70 bpm) is inside the usual 50 to 100 range."));
        T.ok("N5 / P1-2 / P2-5: EcgOpinion.SOURCES: Voss 2015 after Shaffer and Ginsberg; the 2018 bradycardia guideline and Rijnbeek 2014 after the 2009 Part IV statement (8 -> 11)", EcgOpinion.SOURCES.get(2).startsWith("Shaffer F")
                && EcgOpinion.SOURCES.get(3).startsWith("Voss A") && EcgOpinion.SOURCES.get(4).startsWith("Rautaharju PM") && EcgOpinion.SOURCES.get(5).startsWith("Kusumoto FM") && EcgOpinion.SOURCES.get(6).startsWith("Rijnbeek PR") && EcgOpinion.SOURCES.size() == 11);
        T.ok("N5: EcgOpinion.HRV_REF keeps its second sentence and names Nunan 2010 and Voss 2015", EcgOpinion.HRV_REF.contains("(overall 42 ms; Nunan 2010)") && EcgOpinion.HRV_REF.contains("averaged about 23 ms; Voss 2015")
                && EcgOpinion.HRV_REF.endsWith("and a short seated reading reads lower again, so there is no fair population range for this reading: compare it with your own usual (Trends > ECG HRV)."));
        System.exit(T.done());
    }

    static String rowRange(MetricMeaning m) { for (String[] r : m.rows(null)) if (r[0].equals(MetricMeaning.RANGE_H)) return r[1]; return ""; }
    static String rowOf(String[][] rows, String head) { for (String[] r : rows) if (r[0].equals(head)) return r[1]; return ""; }
    /** The lifestyle card at a set heart rate (its heart-rate lead is the first sentence it writes after the intro). */
    static String hrLead(EcgR16Analyzer.Result r, double hr) {
        r.hr = hr;
        try { return EcgReport.lifestyleCard(r); } catch (Throwable t) { return "threw " + t; }
    }
}
