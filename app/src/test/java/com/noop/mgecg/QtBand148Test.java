package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (F) NEW. ECG QT / PAT (agent LITECG options 1, 6): the QTc red edge is the limit + 25 ms (MetricMeaning.QTC_BAND, Hoek et al. Europace 2026), was
//   + 12 ms, for men and women, with the band text on the QTc range; the QT-lag note when the strap's HR moved > 10 bpm in the 2 min before the reading (EcgOpinion.hrMove148 /
//   qtLagNote148, Malik 2008); pulse arrival at the FOOT of the pulse rise in ProDetect (foot148, the report card's definition), shown first in the Pro PDF as 'not a blood-pressure
//   measurement'; the peak values unchanged. Synthetic data only.
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) renewed on purpose: the NIT-3 check follows the QTc range's reworded chest-strap sentence (the gap depends on how the T end is measured).      // (after the earlier headers: Build148Test checks the file starts with its own)

public final class QtBand148Test {
    private QtBand148Test() {}

    public static void main(String[] a) throws Exception {
        T.suite("QtBand148Test");
        MetricMeaning men = MetricMeaning.qtcFor(false), women = MetricMeaning.qtcFor(true);
        T.ok("QTC_BAND = 25 ms; red edges 475 (men) / 485 (women), were 462 / 472; amber edges 450 / 460 and the 12 ms typical error unchanged", MetricMeaning.QTC_BAND == 25 && men.redHigh == 475 && women.redHigh == 485 && men.high == 450 && women.high == 460 && men.unc == 12 && women.unc == 12 && men.redLow == 340);
        T.ok("the band text cites Europace 2026 and the better leads, and sits on both QTc ranges", MetricMeaning.QTC_BAND_TEXT.contains("Hoek et al., Europace 2026")
                && MetricMeaning.QTC_BAND_TEXT.contains("more than 25 ms over") && men.range.endsWith(MetricMeaning.QTC_BAND_TEXT) && women.range.endsWith(MetricMeaning.QTC_BAND_TEXT));
        // was: T.ok("FIX ROUND NIT-3 (REVIEW148C): 'reads QT 15 to 26 ms longer than a chest strap' once on each QTc range (the 0.147.0 sentence), not in the band text", !MetricMeaning.QTC_BAND_TEXT.contains("15 to 26 ms")      // 0.149.0 Q (was)
        // was:         && men.range.split("15 to 26 ms longer than a chest strap", -1).length == 2 && women.range.split("15 to 26 ms longer than a chest strap", -1).length == 2);      // 0.149.0 Q (was)
        T.ok("FIX ROUND NIT-3 (REVIEW148C), 0.149.0 Q: the chest-strap sentence (the gap depends on how the T end is measured) once on each QTc range, not in the band text", !MetricMeaning.QTC_BAND_TEXT.contains("depends on how the end of the T wave")      // 0.149.0 Q: renewed on purpose
                && men.range.split("depends on how the end of the T wave is measured", -1).length == 2 && women.range.split("depends on how the end of the T wave is measured", -1).length == 2 && !men.range.contains("15 to 26") && !women.range.contains("15 to 26"));      // 0.149.0 Q: renewed on purpose
        // FIX ROUND S4 (REVIEW148C SHOULD-4): EcgOpinion's words at or above the limit follow the 25 ms band (the red edge): compared values 450 / 475 / 475.1 (men), 485 / 485.1 (women)
        String w450 = EcgOpinion.qtcAtLimit148(450, 450, false), w475 = EcgOpinion.qtcAtLimit148(475, 450, false), w4751 = EcgOpinion.qtcAtLimit148(475.1, 450, false), f485 = EcgOpinion.qtcAtLimit148(485, 460, true), f4851 = EcgOpinion.qtcAtLimit148(485.1, 460, true);
        T.ok("S4: at the limit and up to 25 ms over: 'at or above the usual upper limit ... does not call it over the limit'; never 'within this method's error of normal'", w450.startsWith("That is at or above the usual upper limit for men, but within the 25 ms") && w450.contains("does not call it over the limit")
                && w475.equals(w450) && f485.startsWith("That is at or above the usual upper limit for women") && !w450.contains("error of normal"));
        T.ok("S4: more than 25 ms over (past the red edge 475 / 485): 'more than 25 ms over the usual upper limit'", w4751.startsWith("That is more than 25 ms over the usual upper limit for men") && f4851.startsWith("That is more than 25 ms over the usual upper limit for women")
                && men.redHigh == 450 + 25 && women.redHigh == 460 + 25);
        // ReadingSummary: a QTc 15 ms over the limit (after the 8.3 ms offset) is no longer out (red / confirm); 30 ms over still is
        // was: ReadingSummary.Line l1 = ReadingSummary.judge(men, 457, null), l2 = ReadingSummary.judge(men, 470, null), l3 = ReadingSummary.judge(women, 467, null);      // 0.155.0 PINS (was)
        ReadingSummary.Line l1 = ReadingSummary.judge(men, 457, null), l2 = ReadingSummary.judge(men, 471, null), l3 = ReadingSummary.judge(women, 467, null);      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // was: T.ok("men 457 (+8.3 = 465.3): an edge, not out (was out at the 462 edge)", l1.adult == ReadingSummary.AD_EDGE_HI);      // 0.155.0 PINS (was)
        T.ok("men 457 (+5 = 462): an edge, not out (was out at the 462 edge)", l1.adult == ReadingSummary.AD_EDGE_HI);      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // was: T.ok("men 470 (+8.3 = 478.3): out (past 475)", l2.adult == ReadingSummary.AD_OUT_HI);      // 0.155.0 PINS (was)
        T.ok("men 471 (+5 = 476): out (past 475)", l2.adult == ReadingSummary.AD_OUT_HI);      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // was: T.ok("women 467 (+8.3 = 475.3): an edge (the women's red edge is 485)", l3.adult == ReadingSummary.AD_EDGE_HI);      // 0.155.0 PINS (was)
        T.ok("women 467 (+5 = 472): an edge (the women's red edge is 485)", l3.adult == ReadingSummary.AD_EDGE_HI);      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // QT lag
        long st = 1_800_000_000L; long[] ts = new long[120]; int[] hr = new int[120];
        for (int i = 0; i < 120; i++) { ts[i] = st - 120 + i; hr[i] = i < 30 ? 92 : i < 60 ? 85 : i < 90 ? 78 : 72; }
        T.near("hrMove148: blocks 92 / 85 / 78 / 72 -> 20 bpm", 20.0, EcgOpinion.hrMove148(ts, hr, st), 1e-9);
        int[] flat = new int[120]; java.util.Arrays.fill(flat, 64); flat[10] = 0; flat[70] = 0;
        T.near("hrMove148: a steady 64 (zeros skipped) -> 0", 0.0, EcgOpinion.hrMove148(ts, flat, st), 1e-9);
        long[] few = { st - 5, st - 4, st - 3, st - 2, st - 1, st - 200, st + 3 }; int[] fh = { 60, 61, 62, 63, 64, 99, 99 };
        T.ok("hrMove148: one block only (and rows outside [start - 120, start) ignored) -> NaN; null -> NaN", Double.isNaN(EcgOpinion.hrMove148(few, fh, st)) && Double.isNaN(EcgOpinion.hrMove148(null, null, st)));
        long[] t2 = new long[10]; int[] h2 = new int[10]; for (int i = 0; i < 10; i++) { t2[i] = i < 5 ? st - 100 + i : st - 10 + i - 5; h2[i] = i < 5 ? 70 : 85; }
        T.near("hrMove148: blocks of exactly 5 seconds count (70 vs 85 -> 15)", 15.0, EcgOpinion.hrMove148(t2, h2, st), 1e-9);
        // FIX ROUND S5 / NIT-11 (REVIEW148C mutation F: the 5-s block minimum survived): a 4-second block does not count
        long[] t4 = new long[9]; int[] h4 = new int[9]; for (int i = 0; i < 9; i++) { t4[i] = i < 5 ? st - 100 + i : st - 10 + i - 5; h4[i] = i < 5 ? 70 : 85; }
        T.ok("hrMove148: a 4-second block does not count (5 s at 70 + 4 s at 85 -> one block -> NaN, no note)", Double.isNaN(EcgOpinion.hrMove148(t4, h4, st)) && EcgOpinion.qtLagNote148(EcgOpinion.hrMove148(t4, h4, st)).isEmpty());
        EcgR16Analyzer.Result rq = new EcgR16Analyzer.Result(); EcgReport.qtLagAgain148(rq, null, st); EcgReport.qtLagAgain148(null, null, st);
        String er5 = T.text("app/src/main/java/com/noop/mgecg/EcgReport.java");
        T.ok("S5: the report rewrite (refreshLastWhy) reads the QT lag again before saveReportFile; no context: unchanged, never throws", Double.isNaN(rq.hrMove2m148)
                && er5.contains("            qtLagAgain148(r, appCtx, s.startUnix);      // 0.148.0 F") && er5.indexOf("qtLagAgain148(r, appCtx, s.startUnix);") < er5.indexOf("return saveReportFile(r, s) ? \"ok\" : \"not_written\";")
                && er5.contains("if (!Double.isNaN(m)) r.hrMove2m148 = m;"));
        T.ok("qtLagNote148: none at 10 bpm or NaN, the sentence above 10", EcgOpinion.qtLagNote148(10.0).isEmpty() && EcgOpinion.qtLagNote148(Double.NaN).isEmpty() && EcgOpinion.qtLagNote148(20.4).startsWith("Your heart rate moved by about 20 bpm in the 2 minutes before this reading")
                && EcgOpinion.qtLagNote148(11).contains("read again after 2 to 3 minutes sitting still"));
        String eo = T.text("app/src/main/java/com/noop/mgecg/EcgOpinion.java"), ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        T.ok("EcgOpinion: the QTc item takes the lag note from r.hrMove2m148; FIX ROUND F4 (SMOKE148 issue 5): the band text only once per report (on the QTc range), not in the QTc item", !H10FreezeTest.codeOf(eo).contains("QTC_BAND_TEXT") && eo.contains("String lag = qtLagNote148(r.hrMove2m148);"));
        T.ok("MainActivity: hrMove2m148 from the day log's r18 table (a read-only SELECT in EcgReport.qtLagMove148, FIX ROUND S5), never a write", ma.contains("r.hrMove2m148 = qtLagMove148(startUnix);") && ma.contains("return EcgReport.qtLagMove148(this, startUnix);") && T.text("app/src/main/java/com/noop/mgecg/EcgReport.java").contains("rawQuery(\"SELECT ts, hr FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts\"")
                && !Build148Util.tagged(T.text("app/src/main/java/com/noop/mgecg/EcgReport.java"), "F").contains("execSQL")
                && !Build148Util.tagged(ma, "F").contains("insert(") && !Build148Util.tagged(ma, "F").contains("execSQL") && !Build148Util.tagged(ma, "F").contains(".update("));
        T.ok("EcgR16Analyzer.Result: hrMove2m148 defaults to NaN (no note)", Double.isNaN(new EcgR16Analyzer.Result().hrMove2m148));
        // PAT foot
        int n = 200; double[] y = new double[n], tt = new double[n];
        for (int i = 0; i < n; i++) { tt[i] = 100.0 + i * 0.02; double t = tt[i] - 100.0; double ph = t % 1.0; y[i] = ph < 0.2 ? 0 : ph < 0.4 ? (ph - 0.2) * 5.0 : Math.max(0, 1.0 - (ph - 0.4) * 2.0); }
        int pk = 70;      // t = 1.40 s: the top of the second pulse (rise from 1.20 to 1.40 s, slope 5 per s)
        T.near("foot148: a ramp from 1.20 s to the peak at 1.40 s has its foot at 1.20 s", 101.20, ProDetect.foot148(y, tt, pk), 0.021);
        double[] fl = new double[n]; T.ok("foot148: no rise -> NaN", Double.isNaN(ProDetect.foot148(fl, tt, pk)));
        double[] td = tt.clone(); for (int i = 55; i <= 70; i++) td[i] = td[55];      // FIX ROUND NIT-9 (REVIEW148C): repeated time stamps on the rise
        double fd = ProDetect.foot148(y, td, pk);
        T.ok("foot148: repeated time stamps give no division by zero (finite or NaN, never infinite)", !Double.isInfinite(fd));
        ProDetect.Pat P = new ProDetect.Pat();
        T.ok("Pat: foot fields default to NaN / 0, peak fields unchanged in name", Double.isNaN(P.footMedianMs) && Double.isNaN(P.footSdMs) && P.footBeats == 0 && Double.isNaN(P.medianMs));
        String pd = T.text("app/src/main/java/com/noop/mgecg/ProPdf.java"), det = T.text("app/src/main/java/com/noop/mgecg/ProDetect.java");
        T.ok("ProPdf: the section title says the foot and 'not a blood-pressure measurement', the foot paragraph first", pd.contains("Pulse arrival time (ECG R wave to the foot of the green-LED pulse at the wrist, stored 50 Hz optical; not a blood-pressure measurement)") && pd.contains("r.pat.footMedianMs, r.pat.footSdMs, r.pat.footBeats"));
        T.ok("ProDetect: the peak PAT (P.ms, medianMs used by BpCapture) is computed as before (its line kept)", det.contains("            if (j < pt.length && pt[j] - abs < 0.7) { pat.add((pt[j] - abs) * 1000.0); at.add(abs); }\n"));
        System.exit(T.done());
    }
}
