package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (P) NEW. Item P (agent DOCREPORT D1, D3, D4, D7; display and text only): P1 the two separately labelled rhythm checks on the doctor page, the one-page PDF and the Pro PDF page 1 (RhythmStatement.twoChecks149); P2 the real app version with the analysis method tag (OnePage.appVersion149); P3 no ST number on the one-page PDF; P4 MG Heart's AF-like word against the strap's classified result, or outside 50-150 bpm: neutral words, amber, the kind (and every count) unchanged; the strap's own possible AFib keeps its words and red. Synthetic inputs plus source guards.
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the analysis tag EcgReport.BUILD is 0.151.0 (heart-rate guards), renewed on purpose.
// FILE VERSION 0.150.0 (22 Dec 2026): (U4) renewed on purpose: the neutral AF line reads '51 to 150 bpm' (REVIEW149 NIT-3, as the rule: 50 bpm or less is out of band).      // (after the earlier header: Build149Test checks the file starts with its own)
// FILE VERSION 0.150.0 (22 Dec 2026): (V) renewed on purpose: the analysis tag EcgReport.BUILD is 0.150.0 (INTEGRATE150: early-beat typing E1 / E2, six-lead QRS edges X1).

public final class P149Test {
    private P149Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    static RhythmStatement.Input in(int code, int hr, String word, double appHr, int intervals) {
        RhythmStatement.Input i = new RhythmStatement.Input(); i.strapCode = code; i.strapHr = hr; i.appWord = word; i.appHr = appHr; i.intervals = intervals; i.grade = 'A'; i.usableS = 60; i.totalS = 60; return i;
    }

    public static void main(String[] a) throws Exception {
        T.suite("P149Test");
        // ---- P4: neutral words when the two checks disagree, or outside 50-150 bpm
        RhythmStatement.Statement d = RhythmStatement.of(in(1, 72, "AF-like pattern", 72, 60));
        T.ok("P4 app AF-like, strap sinus 72 bpm: 'The two checks disagree', amber, DOCREPORT D7's words; the kind stays AF_LIKE (counts unchanged)", d.neutral149 && d.headline.equals("The two checks disagree") && d.colour().equals("amber")
                && d.kind == RhythmStatement.AF_LIKE && d.afLike() && d.detail.startsWith("MG Heart's research check saw uneven beat gaps of the kind seen with AF; the strap's own check called it sinus rhythm. Please judge from the strip.")
                && !d.headline.contains("atrial fibrillation") && !d.detail.contains(StrapWords.DOCTOR_AF));
        RhythmStatement.Statement o = RhythmStatement.of(in(0, -1, "AF-like pattern", 160, 60));
        T.ok("P4 app AF-like at 160 bpm, no strap result: 'AF not judged at this heart rate', amber, D7's words", o.neutral149 && o.headline.startsWith("Uneven beat gaps; AF not judged at this heart rate") && o.colour().equals("amber")
                // was: && o.detail.equals("MG Heart's own check: uneven beat gaps; AF not judged at this heart rate (cleared ECG apps judge AF only at 50 to 150 bpm).") && o.kind == RhythmStatement.AF_LIKE);      // 0.150.0 U4 (was)
                && o.detail.equals("MG Heart's own check: uneven beat gaps; AF not judged at this heart rate (cleared ECG apps judge AF only at 51 to 150 bpm).") && o.kind == RhythmStatement.AF_LIKE);      // 0.150.0 U4: renewed on purpose (REVIEW149 NIT-3: '51 to 150 bpm', as the rule)
        RhythmStatement.Statement lo = RhythmStatement.of(in(1, 60, "AF-like pattern", 45, 60));
        T.ok("P4 app AF-like at 45 bpm and the strap sinus: the rate words first, then what the strap said", lo.neutral149 && lo.headline.startsWith("Uneven beat gaps; AF not judged at this heart rate") && lo.detail.endsWith(" The strap's own check called it sinus rhythm."));
        RhythmStatement.Statement b50 = RhythmStatement.of(in(0, -1, "AF-like pattern", 50, 60)), b51 = RhythmStatement.of(in(0, -1, "AF-like pattern", 51, 60)), b150 = RhythmStatement.of(in(0, -1, "AF-like pattern", 150, 60)), b151 = RhythmStatement.of(in(0, -1, "AF-like pattern", 151, 60));
        T.ok("P4 the band edges: 50 and 151 are outside (neutral), 51 and 150 inside (red, as before, with no strap result to disagree)", b50.neutral149 && b151.neutral149 && !b51.neutral149 && !b150.neutral149 && b51.colour().equals("red") && b150.colour().equals("red"));
        RhythmStatement.Statement sa = RhythmStatement.of(in(4, 88, "AF-like pattern", 86, 60)), su = RhythmStatement.of(in(4, 88, "Inconclusive", 86, 60)), sn = RhythmStatement.of(in(4, 88, null, Double.NaN, -1));
        T.ok("P4 the strap's own possible AFib keeps its words, red and the doctor line (with the app agreeing, uneven, or not judged)", !sa.neutral149 && sa.colour().equals("red") && sa.headline.startsWith("Irregular rhythm: a pattern like atrial fibrillation (AF)") && sa.detail.contains(StrapWords.DOCTOR_AF)
                && !su.neutral149 && su.colour().equals("red") && su.headline.startsWith("Irregular rhythm") && !sn.neutral149 && sn.colour().equals("red"));
        RhythmStatement.Statement nr = RhythmStatement.of(in(6, 80, "AF-like pattern", 80, 60)), nu = RhythmStatement.of(in(2, 0, "AF-like pattern", 80, 60));
        T.ok("P4 a strap result that is no classification (inconclusive, unreadable) is no disagreement: in band the AF-like statement stays as before", !nr.neutral149 && nr.colour().equals("red") && !nu.neutral149 && nu.colour().equals("red"));
        RhythmStatement.Statement fast = RhythmStatement.of(in(5, 120, "AF-like pattern", 118, 60));
        T.ok("P4 strap 'fast, no AF' (code 5 at 120) disagrees too: neutral, its words named", fast.neutral149 && fast.headline.startsWith("The two checks disagree") && fast.detail.contains("the strap's own check called it fast heart rate, no AF pattern."));
        T.ok("P4 other kinds unchanged (regular green, mixed amber, early beats amber)", RhythmStatement.of(in(1, 70, "Regular", 70, 60)).colour().equals("green") && RhythmStatement.of(in(4, 80, "Regular", 80, 60)).kind == RhythmStatement.MIXED
                && RhythmStatement.of(in(1, 70, "Early beats", 70, 60)).colour().equals("amber") && !RhythmStatement.of(in(1, 70, "Regular", 70, 60)).neutral149);
        // ---- P1: the two labelled lines
        String[] two = RhythmStatement.twoChecks149(RhythmStatement.of(in(1, 75, "Regular", 75, 284)));
        T.eq("P1 strap line (D1 wording)", "Strap's own result: Sinus rhythm, 75 bpm (result code 1).", two[0]);
        T.eq("P1 MG Heart line (D1 wording)", "MG Heart's own beat-timing check: Regular (284 even beat gaps).", two[1]);
        T.eq("P1 summary when both agree", "Summary: regular rhythm; the two checks agree.", two[2]);
        String[] none = RhythmStatement.twoChecks149(RhythmStatement.of(in(0, -1, null, Double.NaN, -1)));
        T.ok("P1 no verdict / no word: 'none saved for this reading', 'not judged on this reading'", none[0].equals("Strap's own result: none saved for this reading.") && none[1].equals("MG Heart's own beat-timing check: not judged on this reading."));
        String[] dis = RhythmStatement.twoChecks149(d), af = RhythmStatement.twoChecks149(sa);
        T.ok("P1 disagreeing checks: each labelled with its own words; the summary says they disagree", dis[0].equals("Strap's own result: Sinus rhythm, 72 bpm (result code 1).") && dis[1].equals("MG Heart's own beat-timing check: AF-like pattern (60 beat gaps judged).")
                && dis[2].startsWith("Summary: the two checks disagree. MG Heart's research check saw") && af[0].equals("Strap's own result: Possible AFib, 88 bpm (result code 4).") && af[2].startsWith("Summary: irregular rhythm"));
        T.ok("P1 the notes: the strap's classification and K243236, MG Heart not cleared, the model's public test and never on WHOOP AF; what was not tested; no claim that MG Heart is cleared",
                RhythmStatement.STRAP_NOTE149.contains("FDA-cleared (K243236); MG Heart is not WHOOP's app and is not cleared.") && RhythmStatement.APP_NOTE149.contains("sensitivity 95 %, specificity 99.5 %") && RhythmStatement.APP_NOTE149.contains("never been tested on AF recorded by a WHOOP strap")
                && RhythmStatement.NOT_TESTED149.startsWith("Not tested: pacemakers") && !(RhythmStatement.STRAP_NOTE149 + RhythmStatement.APP_NOTE149).contains("MG Heart is FDA") && !(RhythmStatement.STRAP_NOTE149 + RhythmStatement.APP_NOTE149).contains("MG Heart is cleared"));
        T.ok("P1 twoChecks149(null): safe", RhythmStatement.twoChecks149(null)[0].equals("Strap's own result: none saved for this reading.") && RhythmStatement.twoChecks149(null)[2].isEmpty());
        String dp = T.text(SRC + "DoctorPage.java"), op = T.text(SRC + "OnePage.java"), pp = T.text(SRC + "ProPdf.java"), pm = T.text(SRC + "ProReportMaker.java"), er = T.text(SRC + "EcgReport.java");
        T.ok("P1 wired: doctor page block 'RHYTHM: TWO SEPARATE CHECKS' with both notes, the summary and the footnote, after the measurement cells", dp.contains("<b>RHYTHM: TWO SEPARATE CHECKS</b><br>") && dp.contains("RhythmStatement.STRAP_NOTE149") && dp.contains("RhythmStatement.APP_NOTE149") && dp.contains("RhythmStatement.NOT_TESTED149")
                && dp.indexOf("<b>RHYTHM: TWO SEPARATE CHECKS</b>") > dp.indexOf("<div>QTcF, Fridericia<br><b>") && dp.indexOf("<b>RHYTHM: TWO SEPARATE CHECKS</b>") < dp.indexOf("int[] pk = usable ? picks(strip, rs.irregular())"));
        T.ok("P1 wired: one-page rhythm box prints both lines at the normal size (6.8 pt, ink), not the small grey sources line", op.contains("String[] two = RhythmStatement.twoChecks149(d.rhythm); yr = ProPdf.para(p, two[0], x2 + 6, yr + 1, bw - 12, 6.8, 8.1, INK, false); ProPdf.para(p, two[1], x2 + 6, yr + 0.5, bw - 12, 6.8, 8.1, INK, false);")
                && op.contains("// was: ProPdf.para(p, d.rhythm.sources, x2 + 6, yr + 1, bw - 12, 6.6, 7.9, GREY, false);      // 0.149.0 P (was)"));
        T.ok("P1 wired: Pro PDF page 1, two bullets after the rhythm summary (Info.checks149 from the same statement)", pp.contains("if (info.checks149 != null && info.checks149.length >= 2) { y = bullet(p, info.checks149[0], 36, y, w, 9.3); y = bullet(p, info.checks149[1], 36, y, w, 9.3); }")
                && pp.indexOf("info.checks149[0]") > pp.indexOf("y = bullet(p, info.rhythm, 36, y, w, 9.3);") && pm.contains("info.checks149 = RhythmStatement.twoChecks149(statementFor(a, html, r.strapCode, r.strapMask, r.strapHr));"));
        // ---- P2: the real version
        T.eq("P2 appVersion149: the app's version name with the analysis method tag (test stub version 'ci')", "MG Heart " + BuildConfig.VERSION_NAME + " (analysis method " + EcgReport.BUILD + ")", OnePage.appVersion149());
        // renewed after the merge with Q (BUILDER149): Q's wave boundaries set EcgReport.BUILD 0.117.0 -> 0.149.0; was: '... (analysis method 0.117.0)' ...; EcgReport.BUILD unchanged ... .equals("0.117.0")
        // was: T.ok("P2 one-page footer: Data.build = '<version> (analysis method 0.149.0)' (footer prints 'MG Heart ' + build); EcgReport.BUILD 0.149.0 (item Q's wave boundaries)", new OnePage.Data().build.equals(BuildConfig.VERSION_NAME + " (analysis method 0.149.0)") && EcgReport.BUILD.equals("0.149.0")      // 0.150.0 V (was)
        // was: T.ok("P2 one-page footer: Data.build = '<version> (analysis method 0.150.0)' (footer prints 'MG Heart ' + build); EcgReport.BUILD 0.150.0 (0.150.0 V: early-beat typing E1 / E2, six-lead QRS edges X1)", new OnePage.Data().build.equals(BuildConfig.VERSION_NAME + " (analysis method 0.150.0)") && EcgReport.BUILD.equals("0.150.0")      // 0.150.0 V: renewed on purpose: the analysis tag 0.150.0      // 0.151.0 HRFIX (was)
        T.ok("P2 one-page footer: Data.build = '<version> (analysis method 0.151.0)' (footer prints 'MG Heart ' + build); EcgReport.BUILD 0.151.0 (heart-rate guards)", new OnePage.Data().build.equals(BuildConfig.VERSION_NAME + " (analysis method 0.151.0)") && EcgReport.BUILD.equals("0.151.0")      // 0.150.0 V: renewed on purpose: the analysis tag 0.150.0      // 0.151.0 HRFIX: renewed on purpose: the analysis tag 0.151.0 (heart-rate guards)
                && op.contains("p.text(\"MG Heart \" + d.build + \"  |  \""));
        T.ok("P2 doctor page footer names the version", dp.contains(".append(EcgReport.esc(RhythmStatement.SAFETY_STD)).append(\" \").append(EcgReport.esc(OnePage.appVersion149())).append(\".</p></section>\");"));
        // ---- P3: no ST number on the one-page PDF
        OnePage.Data od = new OnePage.Data(); String[] st = null; boolean stAtJ = false;
        for (String[] r : OnePage.rows(od)) { if (r[0].equals("ST segment")) st = r; if (r[0].startsWith("ST at J")) stAtJ = true; }
        T.ok("P3 the ST at J + 60 row gives way to 'ST segment: not shown' with D4's words", st != null && !stAtJ && st[1].equals("not shown") && st[2].equals("One wrist lead, filtered from 0.84 Hz, cannot be used to judge ST. A heart attack or poor blood supply to the heart cannot be seen on this page."));
        // ---- P4 on the report's summary card
        T.ok("P4 wired: the report's summary card takes the neutral 'uneven' class when the statement is neutral (ReadingSummary.INCONCLUSIVE, amber), the red AF class otherwise", er.contains("mn.x.rhythm = mn.rs.neutral149 ? ReadingSummary.INCONCLUSIVE : ReadingSummary.AF_LIKE;"));
        T.ok("P4 display only: RhythmStatement's kinds, burden counting and AfScreen untouched", !T.text(SRC + "AfScreen.java").contains("0.149.0") && T.text(SRC + "RhythmStatement.java").contains("            if (e.kind == AF_LIKE) d.afLike++;"));
        // ---- P5: the pulse arrival on synthetic green light (more blood = less light): the upstroke starts 200 ms after each R wave and peaks at 340 ms
        ProDetect.Pat P5 = ProDetect.pat(synthR(60), synthR20(60, false));
        T.ok("P5 polarity: the light inverted -> the systolic peak about 340 ms after R (got " + String.format(java.util.Locale.UK, "%.0f", P5.medianMs) + "), the tangent foot about 220 ms (the rise starts at 200 ms; its tangent meets the low point at 226 ms before filtering; got " + String.format(java.util.Locale.UK, "%.0f", P5.footMedianMs) + " on " + P5.footBeats + " beats)",
                Math.abs(P5.medianMs - 340) < 25 && Math.abs(P5.footMedianMs - 222) < 15 && P5.footBeats >= 40);
        ProDetect.Pat P5r = ProDetect.pat(synthR(60), synthR20(60, true));
        T.ok("P5: the same pulse fed with the reversed polarity (light = blood) gives other timings (" + String.format(java.util.Locale.UK, "%.0f / %.0f ms", P5r.medianMs, P5r.footMedianMs) + "): the test would fail with the polarity reversed in pat()",
                !(Math.abs(P5r.medianMs - 340) < 25 && Math.abs(P5r.footMedianMs - 222) < 15 && P5r.footBeats >= 40) && P5r.medianMs < 250);
        String pd = T.text(SRC + "ProDetect.java"), bc = T.text(SRC + "BpCapture.java");
        T.ok("P5 wired: pat() inverts after taking the mean out, before the 0.6-8 Hz filter", pd.contains("for (int i = 0; i < tot; i++) x[i] = -x[i];      // 0.149.0 P") && pd.indexOf("x[i] = -x[i];") > pd.indexOf("mean /= tot; for (int i = 0; i < tot; i++) x[i] -= mean;") && pd.indexOf("x[i] = -x[i];") < pd.indexOf("double[] y = ProDsp.filtfilt(x, ProDsp.bandPass(0.6, 8, 50));"));
        T.ok("P5 export: the cuff export's pulse arrival is the foot (footMedianMs / footSdMs) under new names pat_foot_ms / pat_foot_sd_ms; the old peak column only in a was-line", bc.contains("pat = P.footMedianMs; patSd = P.footSdMs;") && bc.contains(",ecg_hr,ecg_rmssd_ms,pat_foot_ms,pat_foot_sd_ms,green_perfusion_pct,")
                && !H10FreezeTest.codeOf(bc).contains("pulse_arrival_median_ms") && T.text(SRC + "ProPdf.java").contains("not a blood-pressure measurement"));
        System.exit(T.done());
    }

    /** A reading of n seconds from T0, a beat every 1 s at 0.30 s into each second (ProAnalysis beat times are seconds from the start). */
    static final long T0 = 1797800000L;
    static ProAnalysis.Result synthR(int n) {
        ProAnalysis.Result R = new ProAnalysis.Result(); R.recT = new double[n]; for (int s = 0; s < n; s++) R.recT[s] = T0 + s;
        R.beatTimes = new double[n - 2]; for (int k = 0; k < n - 2; k++) R.beatTimes[k] = k + 1 + 0.30; return R;
    }
    /** R20 frames, one a second, 50 green samples each (byte 26 the count, 47 + 4k the 24-bit sample). Blood volume: a rise from 200 to 340 ms after each R (a half cosine), a slow fall after; light = 400000 - 3000 x volume (more blood = less light);
     *  reversed = light rising with the volume (the wrong polarity). */
    static java.util.List<byte[]> synthR20(int n, boolean reversed) {
        java.util.List<byte[]> out = new java.util.ArrayList<>();
        for (int s = 0; s < n; s++) {
            byte[] f = new byte[2140]; long u = T0 + s; for (int b = 0; b < 4; b++) f[15 + b] = (byte) (u >> (8 * b)); f[26] = 50;
            for (int k = 0; k < 50; k++) {
                double t = s + k / 50.0, ph = ((t - 0.30) % 1.0 + 1.0) % 1.0;      // seconds after the last R
                double v = ph < 0.20 ? Math.exp(-(ph + 1.0 - 0.34) / 0.25) : ph < 0.34 ? 0.5 - 0.5 * Math.cos(Math.PI * (ph - 0.20) / 0.14) : Math.exp(-(ph - 0.34) / 0.25);
                if (ph < 0.20) v = Math.max(v, 0); else if (ph < 0.34) v = Math.exp(-(0.86) / 0.25) + (1 - Math.exp(-(0.86) / 0.25)) * v;
                int r = (int) Math.round(400000 + (reversed ? 3000 : -3000) * v);
                int o = 26 + 21 + 4 * k; f[o] = (byte) r; f[o + 1] = (byte) (r >> 8); f[o + 2] = (byte) (r >> 16);
            }
            out.add(f);
        }
        return out;
    }
}
