package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) an Inconclusive that comes only from one to three gaps about twice the usual one says that a beat may have been missed (MissedBeat1511, words only); no 'Excellent' or 'Good' beside 'Signal not clean enough' (the grade letter stays).
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the rate of an uneven, AF-like or inconclusive reading is the mean gap without gaps that look like missed beats; a reading HrGuards stopped shows no rate, HRV or QT and says why (KEEPAF: an AF-like word stays). (SAFELINE, HRHOLD, QTRULE, QTNOTE) the words of SafeWords151. Analysis tag 0.151.0.
// FILE VERSION 0.150.0 (22 Dec 2026): (R2) when the rhythm word is unclassified (Inconclusive or Not judged, not a not-heart reading), the Rhythm card adds one plain line: keep holding for 2 minutes and take another reading (a reading under 2 minutes), or rest and take another reading (keepHolding150; ALGOAF option 3; text only).
// FILE VERSION 0.150.0 (22 Dec 2026): (E1) early beats are also checked and typed on a grade-D reading whose only fault is the odd-shape rule (poorFromShapes150: grade C or better without it; ALGOECT option 1): the 'Early beats on this reading' section shows the types there; the grade, the tile count (a dash) and the rhythm word stay as before (earlyGate148 skips grade D).
// FILE VERSION 0.150.0 (22 Dec 2026): (E2) the types caption and the explainer add 'type unclear' (EarlyType.UNCLEAR: a usual QRS with a full pause; 'upper chambers' needs an incomplete pause).
// FILE VERSION 0.150.0 (22 Dec 2026): (U1) REVIEW149 SHOULD-2: when the rhythm statement is neutral (0.149.0 P4: MG Heart's AF-like word against the strap's classified result, or outside 51-150 bpm), the 'Rhythm timing' tile, the compact rhythm tile and the Rhythm card keep MG Heart's word but in amber with the statement's words as the caption, as the summary card already does (no red 'speak to a doctor' under an amber summary). Display only.
// FILE VERSION 0.150.0 (22 Dec 2026): (V) the analysis tag EcgReport.BUILD 0.149.0 -> 0.150.0 (INTEGRATE150): early-beat typing E1 / E2 (what the report says about early beats) and the six-lead QRS edges X1.
// FILE VERSION 0.149.0 (21 Dec 2026): (P) DOCREPORT D7: when the rhythm statement is neutral (MG Heart's AF-like word against the strap's classified result, or outside 50-150 bpm), the summary card's rhythm line takes the neutral 'uneven' words in amber, not the red AF line.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (agent NORMSECG P1-2, P3-9, P3-10) words only: the heart-rate box and the lifestyle card say 'usual 50 to 100' (the lifestyle card's 'below' sentence from under 50, was under 60); the cap under the averaged-beat table gives the QT error as ECGDELIN C (median 11 ms, about 1 in 10 more than 50 ms); the HRV box: 19 to 75 ms are study averages (Nunan 2010), men 45 to 54 about 23 ms (Voss 2015) (NORMSBODY N5, the same claim); the averaged-beat QTcF row names its source (Luo 2004, Vandenberk 2016; was an unsourced '22,000 healthy people'). No analysis or colour change.
// FILE VERSION 0.148.0 (21 Dec 2026): (F) FIX ROUND S5 (REVIEW148C SHOULD-5): when the report is written again after the next pull (refreshLastWhy), the QT-lag value is read again from the day log (qtLagAgain148), not only once at the first analysis.
// FILE VERSION 0.148.0 (21 Dec 2026): (I) the Research fold's Technical details add a 'Published signal-quality indices' row (PubSqi: tSQI with Orphanidou's rules, bSQI against a Pan-Tompkins detector, kSQI; his cut words; the BUT QDB check).
// FILE VERSION 0.148.0 (21 Dec 2026): (J) early beats checked and typed (EarlyType) on the report's strip: the tile leaves out beats ruled out and captions the types, the explainer says how, a line 'Early beats on this reading' with the rate and its range; the 'Early beats' word needs >= 2 checked beats (earlyGate148).
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the finished report's strap row shows StrapWords.label (IFU-aligned words).
// FILE VERSION 0.147.0 (19 Dec 2026): (S6) R height texts: rises about 30 uV an hour awake while contact stays flat (not contact). (T8) one microvolt-scale statement (5 Dec held runs 0.0636, nominal to about 5 %). (TV) event 118 / 119 hint says first 30 s; the 51-reading verdict-check measures named as older heuristics beside the settled SNR rule. (TN) strap, not band (naming147 renames the pinned row labels in the finished html), one result-5 label. (PR) wristLead147 from the reading's lead class.
// FILE VERSION 0.147.0 (19 Dec 2026): (T2) the PR lines (parameter table and times table) add PR_WRIST_NOTE '(the wrist lead reads PR short; a chest strap reads the same)' (s146.1). (V1) VERDICT WINDOW (s146.6): after an R16 progress reset before the verdict the strap card leaves out the trust / decode lines that mix its verdict window with the 118 window (StrapBeatCheck.mixesWindows), the verdict-check hint names the first 30-s window, and a 'Band's own check covers' row labels the verdict / HR byte 'last 30 s before the verdict'. (T2 audit) PR note 'PR probably reads short on the wrist lead; a chest strap reads it short too', QT note 'the wrist lead reads QT about 15-25 ms longer than a chest strap' on both QT rows, the strap-HRV caption = StrapBeatCheck.HRV_RULE. (V1 audit) the 'Band's own check covers' row on every reading with a verdict.
// FILE VERSION 0.144.0 (17 Dec 2026): (REVIEWFIX) (review 144 finding 1) the 'Band's own check' sentence uses the heart rate the report shows (showHr), none on a grade-D reading where the tile shows a dash.
// FILE VERSION 0.144.0 (17 Dec 2026): (HRTEXT) the 'Band's own check' row adds one sentence when the band's heart rate is more than 5 bpm from the report's own (Labels.strapHrNote). Text only.
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 2 / 4 / 7 / 8): HRV (tiles, ecg-hrv, own range, opinion, parameter table, beat panel, explain) only through hrvShown():
//   rhythm word Regular or Early beats, NN set not in the AF regime, not inconclusive, and RMSSD from 30 NN pairs over 30 s (SDNN / pNN50 from 60 over 60 s, sdnnShown); new meta
//   ecg-hrvn (the NN pairs behind ecg-hrv, for Baseline's scatter). The heart-rate tile says median (the clean-beat rate is 60000 / median gap; inconclusive: 60000 / mean gap).
//   T as a share of R is labelled raw R (R is not moved for the time of day; held pulls: T 195-287 uV while R 611-1121 uV). Every analysis number is unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026, E1): (task 3) the Reading quality card carries CoachRules' one fix line after the noise line (coachLine; only where the measured share of the
//   noise between the beats, or the contact counts, supports it); (task 4) the P wave and PR interval rows of the parameter table carry P_LEAD_TIP (lead II on the ankle, right fingertip: P about 2 x the wrist's).
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) words, colours and paper only (every analysis number unchanged; BUILD 0.117.0, set by the integrator, so ecg-ver and the page footers name this build). (1) Card "What your numbers mean" right after "In short" (MeaningBridge,
//   ReadingSummary on Baseline's usual: comparable earlier readings of this strap, lead and posture, grade A or B, not in a sensor-chip fault, same method, same time of day when that holds 8).
//   (2) New head tags ecg-pr, ecg-qrs, ecg-qtc (ms or "-"), ecg-sum (green, amber, red or grey), ecg-sum1 (the first heart sentence), ecg-rs (rhythm statement kind / confidence),
//   ecg-strap (the band's result code / reason mask / heart rate). (3) "Your numbers vs your usual" and the noise line under the grade on the same Baseline usual (OwnRange.cardFor,
//   noiseSay). (4) Card "Rhythm in plain words" (RhythmStatement: the app's word and the band's own check in one statement with a confidence). (5) "What each box means" gains a fold
//   for every other number of the meaning layer. (6) "Band's own check" names the result code and the band's heart rate; the Filters row states the -3 dB band (PdfLayout.stripBandText).
//   (7) The doctor page gets the wear position and the rhythm statement (DoctorPage.section, 7 arguments).
// FILE VERSION 0.116.0 (6 Dec 2026): BUILD 0.116.0 (analysis changed: R / Q / S from the 0.5-150 Hz beat, HRV from fractional beat times, level-step seconds out of the averaged beat, report strip drawn with the strap pole undone and the first short record in place). New meta tag ecg-rm (the R method, 'wide' or '40Hz', EcgIntervals.Result.rMethod) beside ecg-r, so the R trend marks the step; the strap corner prints with 3 decimals; the scenario card names the copy's own corner and says its R column is the 40 Hz beat. The usual-range card's R row uses only earlier readings with the same R method (OwnRange.keepR on ecg-rm; old 40 Hz R never mixed with the wide R).
// FILE VERSION 0.114.0 (5 Dec 2026): text only: the amplitude caption of the report says the absolute scale was measured on held runs (0.0636, 95 % 0.059-0.066), agrees with an Apple Watch comparison, known-voltage check pending.
// FILE VERSION 0.110.1 (4 Dec 2026, F1): the noise line under the grade is named and compared as on the usual-range card ("Noise between beats, 8 to 25 Hz", his own usual of his
// earlier ecg-noise tags, OwnRange.noiseSay), no longer the fixed "usual 14 to 20 uV, from 41 earlier readings"; the earlier reports are read once for both (OwnRange.Hist). BUILD stays 0.109.0 (no analysis change).
// FILE VERSION 0.109.0 (3 Dec 2026, X7): BUILD 0.109.0. ownTags() writes ecg-qt / ecg-rr only for a QT the gate accepts (qtReliable); qtVetoWhyText() for plain-text callers. The strap card gets "The strap's verdict, explained" (StrapDecode: result-2 reasons, result 6 on regular beats, B / A on the lead-on clock, E beside ours, HRV release, quality falls); the reliability card shows the strap's own verdict and reasons from its verdict record; the seconds card says how often the strap's quality fell from 3 and why (contact loss, with or without wrist movement from R18, or other); a result 6 also shows the wrist's optical pulse over the strap's window (R18).
// FILE VERSION 0.107.0 (2 Dec 2026): QT gate (decode log 568.2). The headline QT tile (summaryTiles -> qtTile), the QT card, the QT row of the own-range card and the QT label on the average-beat chart show the number only when EcgIntervals is OK AND the averaged-beat table (EcgSegments qtOk) accepted it; otherwise "QT not reliable" with "about N ms" in small grey text. No analysis, meta tag or stored number changed.
// FILE VERSION 0.105.1 (2 Dec 2026): BUILD 0.105.1 only (the sleep-night change is in SleepNight).
// FILE VERSION 0.105.0 (1 Dec 2026): BUILD 0.105.0 only (the meter run is in LabOne, LabOneSheet, LabLink).
// FILE VERSION 0.104.0 (1 Dec 2026, review fixes): refreshCuff() and saveReportFile() write under one lock (EcgReport.class); refreshCuff writes a temporary file and renames it, and is called off the main thread; the writer reads the cuff line again under the lock (withCuff).
// FILE VERSION 0.104.0 (1 Dec 2026): BUILD 0.104.0; one line under the heading with the cuff readings typed before and after the ECG (notes bp_before / bp_after, BpLog.cuffLine; nothing when there is none); refreshCuff() puts it into a report that was written before the cuff reading was typed.
// FILE VERSION 0.103.0 (1 Dec 2026): BUILD 0.103.0 only (the AF screen change is in AfScreen). 0.102.0 (1 Dec 2026): BUILD 0.102.0; the strap-model caption says the segment table undoes the same corner as the headline. 0.101.0 (29 Nov 2026, later): BUILD constant and ownTags(): five meta tags in the head of every new report (ecg-ver, ecg-uv, ecg-qt, ecg-rr, ecg-beat) so the usual-beat card, the QT-RR line, the PDF page and the H10 check can use the whole history; nothing already in a report changed.
// FILE VERSION 0.101.0 (29 Nov 2026): the 'Heart beat, segment by segment' card in the research part is now a clinical beat panel (beatPanel, beatPanelChart): the averaged beat on 1 mm / 5 mm paper at 25 mm/s with P, Q, R, S, J and T marks and the onset and end of QRS and T, then three tables (heights in microvolts, times in milliseconds, whole reading) each with its own check column. Same measurements as before, nothing re-measured; readings saved earlier keep their old layout.
// FILE VERSION 0.100.0 (29 Nov 2026): the Poincare plot also shows SD1 (gap-to-gap change) and SD2 (slower swing) with the one-SD ellipse and its two axes (sdOverlay), and a caption that says what they are. No other report figure changed.
// FILE VERSION 0.94.0 (26 Nov 2026): the report writes the meta tags ecg-noise (uV, 8 to 25 Hz), ecg-r (R wave height, uV) and ecg-early (the report's early-beat count, for the Rhythm screen) and the usual-range card gets a noise bar and an R wave bar (OwnRange, from 8 earlier readings that carry the tags).
// FILE VERSION 0.91.0 (25 Nov 2026): report overhaul: one-sentence answer, Everyday/Research toggle (CSS only), averaged beat on top, own-range bars (OwnRange), rhythm card, QT ladder, recovery windows (RecoveryWindows), hidden Doctor page (DoctorPage). 0.89.0 (25 Nov 2026): slow-tone scale check card (SlowTone); scale wording follows the first direct check (decode log 438). 0.87.0 (24 Nov 2026): corner wording follows the phone-free step decays of 24 Nov (decode log 434: 0.38-0.42 Hz); the scenario card says the microvolt scale is not yet confirmed; 0.85.0 (24 Nov 2026): start-up corner card no longer says the corner depends on the skin contact (decode log 429: 0.399-0.406 Hz on three tone runs); 0.84.0 (24 Nov 2026): rhythm tile and summary say "Inconclusive" when a shape-blocked reading also has uneven beat gaps (decode log 426); 0.71.3 (20 Nov 2026): QT card says "This reading" (beat sampling only), adds the fewer-than-60-beats note and the person's own between-reading spread (ReadingRules, 318.5); 0.71.3 (20 Nov 2026): rhythm tile and summary say "signal not clean enough" when the shape gate withheld the rhythm word; 0.43.0 (6 Nov 2026): the report is a one-screen summary (grade, heart rate, HRV, QT, rhythm) with everything else in closed folds; the strap card, "All readings together" and the parameter table sit under ONE "Research" fold. No number or wording of a measurement changed. 0.42.0 (5 Nov 2026): the widget is refreshed after every saved report. 0.41.1 (5 Nov 2026): noise in the QRS band next to the grade, the HRV note in the strap card, and refreshLast() (the report is written again when the strap's end events arrive). 0.39.0 (3 Nov): "The strap's own beat analysis" card (events 118 / 119, R16 bytes 23 and 29-30) with the verdict check, and the settling note. 0.2.9 (4 Oct): contains saveReportFile and reportDir; research-only reading, explanations, QT per heart-rate band, fine-detail QRS view, flipped traces

import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/**
 * Builds the plain-English ECG report as ONE self-contained HTML page (inline CSS and SVG, no network,
 * no scripts). Pure Java, no Android. Show it in a WebView, save it as a file, or print it to PDF.
 *
 * RESEARCH ONLY. Not a medical device, not a diagnosis. The wording never names a condition as a finding:
 * the rhythm result says whether beat timing looked steady, and any irregular result is hedged and
 * points to a doctor if it keeps happening or the person feels unwell.
 */
public final class EcgReport {

    private EcgReport() {}

    /** Where saved reports go (set by the app at start-up). Null = do not save. */
    public static volatile java.io.File reportDir;
    /** 0.101.0: the build that wrote the report (meta ecg-ver); kept with the FILE VERSION lines. */
    // was: static final String BUILD = "0.117.0";      // 0.117.0: words, colours and paper only (no analysis change; ecg-ver 0.117.0 still counts as the 0.116.0 method for Baseline, atLeast 0.116.0). 0.116.0: R / Q / S wide band (ecg-rm), HRV on fractional beat times, level-step seconds out of the averaged beat, strap pole undone on the report strip. 0.109.0: 0.109.0: detector floor, search-back (beat count only), X11 HRV (H1 + H1b) and rhythm rules, W1 QT and T with a method tag, QT gate everywhere, signal-quality card, the strap's verdict explained and trust check. 0.108.0: reports carry the QT gate (QT not reliable when the averaged-beat table rejects it)      // 0.149.0 Q (was)
    // was: static final String BUILD = "0.149.0";      // 0.149.0 Q: new wave-boundary method (P onset by SixWave's slope walk; T-end search ends 200 ms after the T peak, tangents over 120 ms refused: agent ECGDELIN options 1 + 2), so ecg-ver marks readings measured this way (PR moves, median +6 ms on his strap; atLeast 0.116.0 still holds for Baseline's HRV tag); was "0.117.0" (words, colours and paper only)      // 0.150.0 V (was)
    // was: static final String BUILD = "0.150.0";      // 0.150.0 V: the analysis tag (INTEGRATE150): early-beat typing (E1: types on a reading graded Poor only for odd shapes; E2: 'type unclear') changes what the report says, and the six-lead QRS edges (X1) move, so ecg-ver marks readings measured this way (atLeast 0.116.0 still holds for Baseline's HRV tag); was "0.149.0" (Q wave boundaries)      // 0.151.0 HRFIX (was)
    static final String BUILD = "0.151.0";      // 0.150.0 V: the analysis tag (INTEGRATE150): early-beat typing (E1: types on a reading graded Poor only for odd shapes; E2: 'type unclear') changes what the report says, and the six-lead QRS edges (X1) move, so ecg-ver marks readings measured this way (atLeast 0.116.0 still holds for Baseline's HRV tag); was "0.149.0" (Q wave boundaries)      // 0.151.0 HRFIX
    /** 0.104.0: the cuff line of the heading sits between these two marks, so it can be filled in later (refreshCuff). */
    static final String CUFF_A = "<!--cuff-->", CUFF_B = "<!--/cuff-->";

    /** 0.104.0: "Cuff before 128/82 (2 min before) &middot; after 124/80 (1 min after)" from the notes of the reading that started within 30 s of startSec; "" when no cuff reading belongs to it. secs = the recorded length, used when the notes hold no dur_s. */
    static String cuffHtml(java.io.File dir, long startSec, long secs) {
        try {
            if (dir == null || startSec <= 0) return "";
            java.util.Map<String, String> n = ReadingNotes.forReading(dir, startSec);
            long dur = secs; try { dur = Math.round(Double.parseDouble(n.get("dur_s"))); } catch (Exception ignored) { }
            String s = BpLog.cuffLine(n.get("bp_before"), n.get("bp_after"), startSec, startSec + Math.max(0L, dur));
            return s.isEmpty() ? "" : "<p class=\"sub\">" + esc(s).replace("\u00b7", "&middot;") + "</p>";
        } catch (Throwable t) { return ""; }
    }

    /** 0.104.0: a cuff reading typed after the report was written: the cuff line of the saved report(s) of that reading is written again. Reports from before 0.104.0 (no marks) are left alone. */
    static void refreshCuff(java.io.File dir, long startSec) {
        java.io.File[] fs = dir == null ? null : dir.listFiles();
        if (fs == null) return;
        for (java.io.File f : fs) {
            String nm = f.getName(); if (!nm.startsWith("ecg_report_") || !nm.endsWith(".html")) continue;
            try {
                long t = Long.parseLong(nm.substring(11, nm.length() - 5)); if (Math.abs(t - startSec) > 30L) continue;
                synchronized (EcgReport.class) {      // the lock saveReportFile writes under: the read, the change and the swap are one step against the report writer
                    String h = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
                    String now = withCuff(h, cuffHtml(dir, t, 0L));
                    if (now == null || now.equals(h)) continue;
                    java.io.File tmp = new java.io.File(dir, nm + ".cuff.tmp"); byte[] b = now.getBytes("UTF-8");
                    java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
                    try { o.write(b); o.getFD().sync(); } finally { o.close(); }
                    if (tmp.length() != b.length || !tmp.renameTo(f)) tmp.delete();      // whole file or nothing: the report is never left cut
                }
            } catch (Throwable ignored) { }
        }
    }

    /** 0.104.0: the page with this cuff line between the two marks; null when the page has no marks (a report from before 0.104.0). Pure. */
    static String withCuff(String h, String cuff) {
        int i = h == null ? -1 : h.indexOf(CUFF_A), j = h == null ? -1 : h.indexOf(CUFF_B);
        return i < 0 || j < i ? null : h.substring(0, i + CUFF_A.length()) + (cuff == null ? "" : cuff) + h.substring(j);
    }
    /** 0.39.0: application context, for the strap events and the settling switch. Null = the strap card says it cannot read the events. */
    public static volatile android.content.Context appCtx;

    /**
     * Writes the report for a finished stored-ECG analysis as ecg_report_&lt;strap unix time&gt;.html in
     * reportDir. Never throws: a report that cannot be saved must not disturb the analysis.
     */
    private static long lastReportStart = 0L;
    private static int lastReportRecords = 0;

    /**
     * 0.15.2: after a reading is stopped the app pulls the last few stored seconds and analyses them again, which used to save a second,
     * almost empty "Not judged" report for the same reading. True when a report with few records starts inside, or just after, the span of the
     * reading that was saved a moment ago: that is the late tail, not a new reading. Pure.
     */
    static boolean isLateTail(long lastStart, int lastRecords, long t, int records) {
        return lastStart > 0L && records < Math.max(20, lastRecords / 2) && t >= lastStart && t <= lastStart + lastRecords + 10L;
    }

    static volatile EcgR16Analyzer.Result lastRes; static volatile EcgR16Analyzer.Strip lastStrip;      // 0.41.1: kept so the report can be written again

    /**
     * 0.41.1: the strap's end events (118 / 119) arrive with a pull that starts after the reading, so the first copy of a report says "Event 118 not received".
     * Writes the newest report again once the events are stored. Returns true when it was written. Only for the reading that started within 120 s of sinceUnix. Never throws.
     */
    public static boolean refreshLast(long sinceUnix) { return "ok".equals(refreshLastWhy(sinceUnix)); }

    /** 0.42.3: the same, but says why it did nothing (the 06:50 reading of 6 Nov stayed at "Event 118 not received"): ok, no_report_yet, other_reading, no_events, not_written or error. */
    public static String refreshLastWhy(long sinceUnix) {
        try {
            EcgR16Analyzer.Result r = lastRes; EcgR16Analyzer.Strip s = lastStrip;
            if (r == null || s == null || appCtx == null || s.rawUv == null) return "no_report_yet";
            if (sinceUnix > 0 && Math.abs(s.startUnix - sinceUnix) > 120L) return "other_reading_" + (s.startUnix - sinceUnix);
            long secs = s.rawUv.length / StrapBeatCheck.FS;
            if (StrapEvents.raw(appCtx, 118, s.startUnix, s.startUnix + secs + 120, 1).isEmpty()) return "no_events_strip" + secs + "s";
            qtLagAgain148(r, appCtx, s.startUnix);      // 0.148.0 F: FIX ROUND S5 (REVIEW148C SHOULD-5): the QT-lag value read again from the day log on every rewrite (the next pull has ingested the 2 minutes before)
            return saveReportFile(r, s) ? "ok" : "not_written";
        } catch (Throwable t) { return "error_" + t.getClass().getSimpleName(); }
    }
    // 0.148.0 F begin
    /** FIX ROUND S5 (REVIEW148C SHOULD-5): the strap's per-second heart rate (day-log table r18, read only) in the 2 minutes before a reading, as EcgOpinion.hrMove148; NaN when the
     *  day log does not hold them yet (at the first analysis it usually does not: the in-memory ring starts 60 s before the session). Shared by MainActivity's first analysis and the rewrite. */
    static double qtLagMove148(android.content.Context c, long startUnix) {
        android.database.Cursor cu = null;
        try {
            cu = DayLog.db(c).rawQuery("SELECT ts, hr FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] { String.valueOf(startUnix - 120), String.valueOf(startUnix) });
            int n = cu.getCount(); long[] ts = new long[n]; int[] hr = new int[n]; int i = 0;
            while (cu.moveToNext() && i < n) { ts[i] = cu.getLong(0); hr[i] = cu.getInt(1); i++; }
            return EcgOpinion.hrMove148(ts, hr, startUnix);
        } catch (Throwable t) { return Double.NaN; }
        finally { if (cu != null) try { cu.close(); } catch (Throwable ignored) { } }
    }
    /** Read again on each rewrite; a known value is kept when the new read gives none. Never throws. */
    static void qtLagAgain148(EcgR16Analyzer.Result r, android.content.Context c, long startUnix) {
        if (r == null || c == null || startUnix <= 0) return;
        try { double m = qtLagMove148(c, startUnix); if (!Double.isNaN(m)) r.hrMove2m148 = m; } catch (Throwable ignored) { }
    }
    // 0.148.0 F end

    public static boolean saveReportFile(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip s) {
        java.io.File dir = reportDir;
        if (dir == null || r == null || s == null || r.recordsIn == 0 || s.mv.length == 0) return false;
        try {
            long t = s.startUnix;
            if (t < 1672531200L || t > 1924992000L) t = System.currentTimeMillis() / 1000L;
            synchronized (EcgReport.class) {
                if (isLateTail(lastReportStart, lastReportRecords, t, r.recordsIn)) return false;      // 0.15.2: no second report for one reading
                if (r.recordsIn >= 20) { lastReportStart = t; lastReportRecords = r.recordsIn; }
                lastRes = r; lastStrip = s;      // 0.42.3: only for a real report. Before, a late tail overwrote these first, and the refresh then looked for the events in the tail
            }
            excludeName = "ecg_report_" + t + ".html";
            String html;
            try { html = html(r, s, null); } finally { excludeName = null; }
            java.io.File f = new java.io.File(dir, "ecg_report_" + t + ".html");
            synchronized (EcgReport.class) {      // 0.104.0: one lock with refreshCuff; the cuff line is read again here, so a cuff reading typed while this page was being built is not lost
                try { String c = withCuff(html, cuffHtml(dir, s.startUnix, r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn))      /* the same start and length as html() */; if (c != null) html = c; } catch (Throwable ignored) { }
                java.io.FileOutputStream out = new java.io.FileOutputStream(f);
                try {
                    out.write(html.getBytes("UTF-8"));
                } finally {
                    out.close();
                }
            }
            try { EcgWidget.refreshAll(appCtx); } catch (Throwable ignored) { }      // 0.42.0: the widget shows the newest reading
            return true;
        } catch (Throwable ignored) {
            return false;      // best effort only
        }
    }

    /** Extra facts the analyzer does not know. All optional. */
    public static final class Meta {
        public long startUnix;            // 0 = take it from the strip
        public String strapCategory;      // the band's own verdict, e.g. "Unreadable"; null if not known
        public String strapReasons;       // e.g. "significant noise"; null if none
        public String device = "WHOOP MG, wrist to finger";
    }

    public static final class Grade {
        public final char letter;
        public final String word;
        public final double fraction;     // measured seconds / recorded seconds
        Grade(char letter, String word, double fraction) { this.letter = letter; this.word = word; this.fraction = fraction; }
    }

    // ------------------------------------------------------------------ grading

    /**
     * Signal quality only, never the rhythm: an uneven rhythm on a clean signal is still a good reading.
     * A: at least 80% of seconds measured and under 3% odd-shaped beats. B: 60% and 6%. C: 30% (or 25 s).
     * D: anything else, including too noisy (over 10% odd-shaped beats) or too few beats.
     */
    /** 0.39.0: the strap's own beat analysis beside ours, and the verdict check. Never throws. Research only. */
    static String strapCard(EcgR16Analyzer.Strip strip) { return strapCard(strip, null); }

    /** 0.109.0 (X7-7): with the analysis (polarity for the strap's fiducial, our rhythm word for a result 6) and the section "The strap's verdict, explained" (StrapDecode). */
    static String strapCard(EcgR16Analyzer.Strip strip, EcgR16Analyzer.Result res) {
        if (strip == null) return "";
        try {
            StrapBeatCheck.Result c = res != null ? StrapBeatCheck.compute(appCtx, strip, res.inverted) : StrapBeatCheck.compute(appCtx, strip);
            StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><h2>The strap's own beat analysis</h2><span class=\"pill\">Research</span></div>");
            // was: b.append("<p class=\"hint\">What the strap reported at the end of its 30 s window (events 118 and 119), beside the same numbers measured here.</p>");      // 0.147.0 TV (was)
            b.append("<p class=\"hint\">What the strap reported about its first 30 s (events 118 and 119), beside the same numbers measured here.</p>");      // 0.147.0 TV: which window (audit text S17)
            StrapTrust.Verdict tv = null;
            try { tv = StrapTrust.evaluate(StrapDecode.trustIn(strip, c, res)); } catch (Throwable t) { tv = null; }      // 0.109.0 (X7b-6): once, before the rows (B4 step 6b)
            for (String[] rw : StrapBeatCheck.rows(c, tv)) b.append(row(esc(rw[0]), esc(rw[1])));
            try {      // 0.109.0 (B4): how far the strap's own fields can be trusted on this reading (Z1 / X4 / X6 / X2)
                if (tv == null) throw new IllegalStateException("trust check failed");
                java.util.List<String[]> tr = tv.trustRows();
                if (!tr.isEmpty() && tv.level != StrapTrust.TRUST_NA) {
                    b.append("<h2>Can the strap's own numbers be trusted here?</h2><p class=\"hint\">Checks measured on earlier readings with a chest strap; nothing is sent to the strap.</p>");
                    // was: for (String[] rw : tr) if (!(strip.strapResult == 6 && rw[0].startsWith("Strap heart rate vs your pulse"))) b.append(row(esc(rw[0]), esc(rw[1])));      // the optical line once: StrapDecode shows it on a result 6      // 0.147.0 V1 (was)
                    for (String[] rw : tr) if (!(strip.strapResult == 6 && rw[0].startsWith("Strap heart rate vs your pulse")) && !StrapBeatCheck.mixesWindows(c, rw[0])) b.append(row(esc(rw[0]), esc(rw[1])));      // the optical line once: StrapDecode shows it on a result 6      // 0.147.0 V1: after a progress reset no line lays the verdict-window heart rate beside the first window
                }
            } catch (Throwable ignored) { }
            java.util.List<String[]> ex = StrapDecode.rows(strip, c, res);      // 0.109.0 (X7-7): (a) result 2 reasons, (b) result 6 on regular beats, (c) B / A on the lead-on clock, (d) E beside ours, (e) HRV release, (f) quality falls
            if (!ex.isEmpty()) {
                b.append("<h2>The strap's verdict, explained</h2><p class=\"hint\">From the strap's own bytes and events, decoded on earlier readings (addenda 602-605); our beats measured on its clock. Nothing is sent to the strap.</p>");
                // was: for (String[] rw : ex) b.append(row(esc(rw[0]), esc(rw[1])));      // 0.147.0 V1 (was)
                for (String[] rw : ex) if (!StrapBeatCheck.mixesWindows(c, rw[0])) b.append(row(esc(rw[0]), esc(rw[1])));      // 0.147.0 V1: never both windows in one line
            }
            // was: b.append("<h2>Verdict check</h2><p class=\"hint\">Measures that separated the strap's results on 51 earlier readings (sinus 1, inconclusive 6, unreadable 2).</p>");      // 0.147.0 V1 (was)
            b.append("<h2>Verdict check</h2><p class=\"hint\">Older heuristics that separated the strap's results on 51 earlier readings (sinus 1, inconclusive 6, unreadable 2); the settled rule for unreadable is a signal-to-noise under about 12 (40 of 40)." + (c.progReset ? " Here they are measured over the strap's first 30-s window (events 118 / 119); its verdict came from the last 30 s before it." : "") + "</p>");      // 0.147.0 V1: which window
            for (String[] rw : StrapBeatCheck.checkRows(c)) b.append(row(esc(rw[0]), esc(rw[1])));
            // was: b.append("<p class=\"cap\">The strap's HRV is the RMSSD of 31 adjacent-pair differences of the intervals it accepted, refreshed about every 15 beats. It first appears at the beat that completes the 31st adjacent pair of accepted intervals after its first beat B, so each interval it drops delays it by two beats (A604.6).</p>");      // 0.147.0 T2 (was)
            b.append("<p class=\"cap\">The strap's HRV is " + StrapBeatCheck.HRV_RULE + ".</p>");      // 0.147.0 T2: the superseded rule text replaced (ECGH10B 1)
            b.append("<p class=\"cap\">Amplitudes use " + String.format(java.util.Locale.US, "%.5f", ScaleSetting.uv()) + " uV per count (the strap's own microvolt conversion, in use from app 0.53.0; reports made before it used 0.0621, 2.3 % lower; the absolute scale was measured on held runs (meter run \u00d7 the strap's own pole: 0.0636, 95 % 0.059-0.066) and agrees with an Apple Watch comparison; a known-voltage check is pending" + (ScaleSetting.verified() ? "" : ": " + ScaleSetting.SCALE_TAG) + "). Not a diagnosis.</p></section>");
            return b.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    /**
     * 0.41.1: noise in the strap's QRS band (8 to 25 Hz) between the beats (each beat masked from 100 ms before to 400 ms after), the median over the gaps. Grades from 41 readings (this filter reads about 20 % below scipy's):
     * median 17 uV, middle half 14 to 20, 90 % below 25, noisiest 49. NaN when there are too few clean gaps. Research only.
     */
    static double noiseQrsBandUv(EcgR16Analyzer.Strip s) {
        try {
            if (s == null || s.rawUv == null || s.beats == null || s.beats.length < 10) return Double.NaN;
            double[] raw = s.rawUv; int n = raw.length, fs = StrapBeatCheck.FS; if (n < 15 * fs) return Double.NaN;
            double[] f = StrapBeatCheck.runs(raw, ProDsp.bandPass(8, 25, fs), null);
            java.util.ArrayList<Double> g = new java.util.ArrayList<Double>();
            for (int k = 0; k + 1 < s.beats.length; k++) {
                int i0 = s.beats[k] + 200, i1 = s.beats[k + 1] - 50;
                if (i0 < 10 * fs || i1 - i0 < 60 || i1 > n) continue;
                double ss = 0; boolean ok = true; for (int i = i0; i < i1; i++) { if (Double.isNaN(f[i])) { ok = false; break; } ss += f[i] * f[i]; }
                if (ok) g.add(Math.sqrt(ss / (i1 - i0)));
            }
            if (g.size() < 8) return Double.NaN;
            java.util.Collections.sort(g); int m = g.size();
            return m % 2 == 1 ? g.get(m / 2) : 0.5 * (g.get(m / 2 - 1) + g.get(m / 2));
        } catch (Throwable t) { return Double.NaN; }
    }

    /** 0.41.1: the line under the reading quality sentence. The grade counts clean seconds only; this says how noisy those seconds were.
     *  0.110.1 (F1): named and compared as in "Your numbers vs your usual" (OwnRange.NOISE_NAME / noiseSay): his usual is the band of his own earlier ecg-noise tags (the
     *  same quantity), not the fixed "usual 14 to 20 uV, from 41 earlier readings" of 0.41.1 and its low / moderate / high cut-offs (20 / 28 uV) taken from them. */
    static String noiseLine(EcgR16Analyzer.Strip s, OwnRange.Hist own) {
        double nz = noiseQrsBandUv(s);
        if (Double.isNaN(nz)) return "";
        return "<p class=\"cap\">" + OwnRange.NOISE_NAME + ": " + OwnRange.noiseSay(nz, OwnRange.noiseBand(own), own == null ? 0 : own.nz.size(), "&micro;V") + ". The grade above counts clean seconds only, so a reading can grade A and still be noisy; relaxing the hand and resting the forearm lowers it.</p>";
    }

    /** 0.117.0 (B1): the same line on Baseline's usual (comparable earlier readings; null band = none yet). */
    static String noiseLine(EcgR16Analyzer.Strip s, Baseline.Band nb) {
        double nz = noiseQrsBandUv(s);
        if (Double.isNaN(nz)) return "";
        return "<p class=\"cap\">" + OwnRange.NOISE_NAME + ": " + OwnRange.noiseSay(nz, nb, "&micro;V") + ". The grade above counts clean seconds only, so a reading can grade A and still be noisy; relaxing the hand and resting the forearm lowers it.</p>";
    }

    /** 0.119.0 (E1 task 3): CoachRules' one fix line after the reading ('rest the right forearm', 'two fingers on the clasp', 'a damp fingertip', 'hold still'), shown only
     *  where the measured share of the noise between the beats (or the contact counts) supports it; "" otherwise. Never throws. */
    static String coachLine(EcgR16Analyzer.Strip s) {
        try {
            String t = CoachRules.fixLine(CoachRules.split(s));
            return t == null ? "" : "<p class=\"cap\"><b>" + esc(t).replace("\u00b5", "&micro;") + "</b></p>";
        } catch (Throwable t) { return ""; }
    }

    /** 0.119.0 (E1 task 4): on the P and PR rows. Two side-by-side lead runs (l7, l7b: A lead I wrist, B lead II left ankle, both right fingertip): P 111 / 122 uV on the ankle
     *  against 57 / 48 uV on the wrist (x 1.95 / 2.55); the table's PR range +-6 / +-23 ms against +-96 / +-107 ms (gate +-10 ms: 1 of 2 against 0 of 2); PR odd against even beats 10 / 30 ms against 40 / 130 ms. */
    static final String PR_WRIST_NOTE = "(PR probably reads short on the wrist lead; a chest strap reads it short too)";      // 0.147.0 T2 (s146.1, audit text): on the PR lines of the report; MetricMeaning PR says the same
    // was: static final String QT_WRIST_NOTE = "the wrist lead reads QT about 15-25 ms longer than a chest strap";      // 0.147.0 T2 (audit S7: strap - H10 QT +15 / +26 ms, ECGH10 / ECGH10B)      // 0.149.0 Q (was)
    static final String QT_WRIST_NOTE = "the gap to a chest strap's QT depends on how the end of the T wave is measured (the strap read about 35 ms longer with this app's method, 2 to 10 ms with another published method; which is closer to a hospital ECG is not known)";      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)
    static final String P_LEAD_TIP = "Tip: for P and PR, an ankle reading with the right fingertip (strap on the left ankle) shows the P wave about 2 x larger than the wrist";

    /** 0.40.0: segments from the average beat of all readings together (PooledSegments). Never throws. Research only. */
    static String pooledCard(EcgR16Analyzer.Strip strip) {
        try {
            if (appCtx == null) return "";
            java.util.List<PooledSegments.Reading> stored = PooledSegments.load(appCtx);
            PooledSegments.Reading cur = PooledSegments.extract(strip);
            double rRef = cur != null ? cur.rUv : 0;
            PooledSegments.Summary sm = PooledSegments.summarize(stored, "", rRef);
            boolean like = rRef > 0;
            if (sm.readings < PooledSegments.MIN_READINGS) { sm = PooledSegments.summarize(stored, "", 0); like = false; }
            String[][] rows = PooledSegments.rows(sm);
            if (rows.length == 0) return "";
            StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><h2>All readings together</h2><span class=\"pill\">Research</span></div>");
            b.append("<p class=\"hint\">One short reading has too few clean beats for the intervals. The average beats of readings with a similar R wave height (within 25%) are pooled here, each reading once, with 95% ranges from resampling the readings, so these numbers firm up as you take more readings." + (like ? "" : " Too few similar readings yet: all readings are pooled instead.") + "</p>");
            for (String[] rw : rows) b.append(row(esc(rw[0]), esc(rw[1])));
            b.append("<p class=\"cap\">Wrist lead. On 4 Nov the S dip was about 100 uV in readings with a small R wave (before 17:00) and almost none with a large R wave (after 17:00); a chest placement shows about 220 uV. The PR interval is a lower bound. Amplitudes use 0.06358 uV per count (the strap's own microvolt conversion, in use from app 0.53.0; reports made before it used 0.0621, 2.3 % lower; the absolute scale was measured on held runs (meter run with the strap's own pole: 0.0636, 95 % 0.059-0.066) and agrees with an Apple Watch comparison; a known-voltage check is pending). Not a diagnosis.</p></section>");
            return b.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static Grade grade(EcgR16Analyzer.Result r) {
        int total = Math.max(1, r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn);
        double frac = r.usableSeconds / (double) total;
        double bad = r.beatsChecked == 0 ? 1.0 : r.beatsBadShape / (double) r.beatsChecked;
        if (r.usableSeconds == 0 || r.intervals < 10 || r.noiseFraction > 0.10) return new Grade('D', "Poor", frac);
        // was: if (frac >= 0.80 && bad <= 0.03) return new Grade('A', "Excellent", frac);      // 0.151.1 READFIX (was)
        if (frac >= 0.80 && bad <= 0.03) return new Grade('A', r.shapeBlocked ? "Mostly clean" : "Excellent", frac);      // 0.151.1 READFIX
        // was: if (frac >= 0.60 && bad <= 0.06) return new Grade('B', "Good", frac);      // 0.151.1 READFIX (was)
        if (frac >= 0.60 && bad <= 0.06) return new Grade('B', r.shapeBlocked ? "Mostly clean" : "Good", frac);      // 0.151.1 READFIX
        if (frac >= 0.30 || r.usableSeconds >= 25) return new Grade('C', "Fair", frac);
        return new Grade('D', "Poor", frac);
    }

    // ------------------------------------------------------------------ page

    public static String html(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip strip, Meta meta) {
        STRAP_RMSSD.set(strip == null ? -1 : strip.strapRmssd);      // 0.109.0 (X7-9): for strapHrvCheck() in the segment tables
        checkEarly148(r, strip);      // 0.148.0 J: the early beats checked and typed on this strip (ECTOPY); FIX ROUND F3 (SMOKE148 issue 3): only on a heart reading of grade A-C; FIX ROUND S1 (REVIEW148C SHOULD-1): one helper for every path
        // was: try { return htmlImpl(r, strip, meta); } finally { STRAP_RMSSD.remove(); }      // 0.147.0 TN (was)
        try { return naming147(htmlImpl(r, strip, meta)); } finally { STRAP_RMSSD.remove(); }      // 0.147.0 TN: display names (strap, not band; one result-5 label)
    }

    // 0.147.0 TN begin
    /** Display names in the finished report: 'strap' for the device ('band' stays for a usual range), one result-5 label (StrapVerdict.display147). Row labels written by older pinned lines are renamed here. */
    static String naming147(String html) {
        if (html == null) return null;
        return html.replace("Band's own check", "Strap's own check").replace("High heart rate, no AFib detected", StrapVerdict.HIGH_READABLE).replace("High heart rate (result code 5", StrapVerdict.HIGH_READABLE + " (result code 5");
    }
    // 0.147.0 TN end
    /** 0.109.0 (X7-9, X3 V2): the strap RMSSD of the report being written (-1 = none); per thread, as two reports can be written at once. */
    private static final ThreadLocal<Integer> STRAP_RMSSD = new ThreadLocal<>();

    /** 0.109.0 (X7-9, X3 V2): the check column beside our RMSSD. Was the fixed "matched the strap's own value, 13 of 13", false in 14 of 14 LabD reports whose strap value
     *  differed by more than 2 ms. Now it says "matched" only when this reading's strap RMSSD (bytes 29-30) is within 2 ms, else both values. */
    static String strapHrvCheck(double oursMs) {
        Integer sv = STRAP_RMSSD.get(); int st = sv == null ? -1 : sv;
        if (st <= 0 || Double.isNaN(oursMs)) return "the strap released no HRV of its own this time";
        double d = oursMs - st;
        return Math.abs(d) <= 2.0 ? "matched the strap's own value (" + st + " ms)"
                : "the strap's own value was " + st + " ms (" + (d > 0 ? "+" : "") + Math.round(d) + " ms; it uses 31 beat gaps it accepted, this the whole reading)";
    }

    private static String htmlImpl(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip strip, Meta meta) {
        if (meta == null) meta = new Meta();
        Grade g = grade(r);
        boolean usableReading = g.letter != 'D';
        StringBuilder b = new StringBuilder(32000);
        String[] rtMeta = rhythmTile(r);
        double hrMeta = usableReading ? reportHr(r) : Double.NaN;
        String hrvMeta = (usableReading && hrvShown(r)) ? String.valueOf(Math.round(r.rmssd)) : "-";      // 0.122.0: hrvShown (was !inconclusive)
        String hrvnMeta = hrvMeta.equals("-") || r.nn == null ? "-" : String.valueOf(r.nn.pairs);      // 0.122.0: the NN pairs behind ecg-hrv (Baseline's short-reading scatter)
        // 0.94.0: noise (8 to 25 Hz, uV, the figure under the quality sentence) and R wave height (uV, the figure on the average-beat card) so the usual-range card can show them from 8 readings on
        final double nzUv = usableReading ? noiseQrsBandUv(strip) : Double.NaN;
        final double rUv = (usableReading && r.qt != null && r.qt.avg != null && !Double.isNaN(r.qt.rAmpUv)) ? Math.abs(r.qt.rAmpUv) : Double.NaN;
        String nzMeta = (!Double.isNaN(nzUv) && nzUv > 0) ? String.format(Locale.US, "%.1f", nzUv) : "-";
        String rMeta = (!Double.isNaN(rUv) && rUv > 0) ? String.valueOf(Math.round(rUv)) : "-";
        String rmMeta = rMeta.equals("-") || r.qt.rMethod == null ? "-" : r.qt.rMethod;      // 0.116.0 (N6): the band ecg-r was measured in, for the R trend
        // 0.101.0: the averaged beat, QT and RR of this reading, the scale it was measured at and the build, as meta tags (OwnBeat, PersonalQt, Trends cards, PDF)
        String[] own = ownTags(r, usableReading); String qtMeta = own[0], rrMeta = own[1], beatMeta = own[2], qtmMeta = own[3];
        // 0.117.0 (B1): the meaning layer, built once for the head tags, the card, the usual-range card, the noise line and the doctor page
        final long start0 = meta.startUnix != 0 ? meta.startUnix : (strip != null ? strip.startUnix : 0);
        java.util.Map<String, String> tagMeta = new java.util.LinkedHashMap<>();
        tagMeta.put("grade", String.valueOf(g.letter)); tagMeta.put("hr", Double.isNaN(hrMeta) ? "-" : String.valueOf(Math.round(hrMeta))); tagMeta.put("hrv", hrvMeta); tagMeta.put("hrvn", hrvnMeta); tagMeta.put("rhythm", rtMeta[0].replace("&ndash;", "-"));
        tagMeta.put("noise", nzMeta); tagMeta.put("r", rMeta); tagMeta.put("rm", rmMeta); tagMeta.put("qt", qtMeta); tagMeta.put("qtm", qtmMeta); tagMeta.put("rr", rrMeta);
        tagMeta.put("ver", BUILD); tagMeta.put("uv", String.format(Locale.US, "%.5f", ScaleSetting.uv()));
        final Meaning mn = meaning(r, g, strip, start0, secs0(r), nzUv, rtMeta, tagMeta);
        b.append("<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<meta name=\"ecg-grade\" content=\"").append(g.letter).append("\">")
                .append("<meta name=\"ecg-hr\" content=\"").append(Double.isNaN(hrMeta) ? "-" : String.valueOf(Math.round(hrMeta))).append("\">")
                .append("<meta name=\"ecg-hrv\" content=\"").append(hrvMeta).append("\">")
                .append("<meta name=\"ecg-hrvn\" content=\"").append(hrvnMeta).append("\">")      // 0.122.0
                .append("<meta name=\"ecg-noise\" content=\"").append(nzMeta).append("\">")
                .append("<meta name=\"ecg-r\" content=\"").append(rMeta).append("\">")
                .append("<meta name=\"ecg-rm\" content=\"").append(rmMeta).append("\">")      // 0.116.0 (N6): R method tag (wide or 40Hz)
                // was: .append("<meta name=\"ecg-early\" content=\"").append(usableReading ? String.valueOf(r.early) : "-").append("\">")      // 0.151.0 HRFIX (was)
                .append("<meta name=\"ecg-early\" content=\"").append(usableReading && r.hrGuard == null ? String.valueOf(r.early) : "-").append("\">")      // 0.151.0 HRFIX
                .append("<meta name=\"ecg-rhythm\" content=\"").append(esc(rtMeta[0].replace("&ndash;", "-"))).append("\">")
                .append("<meta name=\"ecg-ver\" content=\"").append(BUILD).append("\">")
                .append("<meta name=\"ecg-uv\" content=\"").append(String.format(Locale.US, "%.5f", ScaleSetting.uv())).append("\">")
                .append("<meta name=\"ecg-qt\" content=\"").append(qtMeta).append("\">")
                .append("<meta name=\"ecg-qtm\" content=\"").append(qtmMeta).append("\">")      // 0.109.0 (X7b-3): QT / T method tag (W1-PC.PA-1 or 0108)
                .append("<meta name=\"ecg-rr\" content=\"").append(rrMeta).append("\">")
                .append("<meta name=\"ecg-beat\" content=\"").append(beatMeta).append("\">")
                .append(mn.tags)      // 0.117.0 (B1): ecg-pr, ecg-qrs, ecg-qtc, ecg-sum, ecg-sum1, ecg-rs, ecg-strap
                .append(HrGuards.meta(r))      // 0.151.0 HRFIX: ecg-guard, only when a guard fired
                .append("<title>ECG report</title><style>").append(CSS).append("</style></head><body><input type=\"radio\" name=\"v\" id=\"vE\" class=\"vr\" checked><input type=\"radio\" name=\"v\" id=\"vR\" class=\"vr\"><main>");

        long start = meta.startUnix != 0 ? meta.startUnix : (strip != null ? strip.startUnix : 0);
        int secs = r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn;
        String when = start == 0 ? "" : new SimpleDateFormat("EEE d MMM, HH:mm", Locale.UK).format(new Date(start * 1000L)) + " &middot; ";
        b.append("<header><h1>Your reading</h1><p class=\"sub\">").append(when).append(formatDuration(secs)).append(" &middot; ")
                .append(esc(meta.device)).append("</p>").append(CUFF_A).append(cuffHtml(reportDir, start, secs)).append(CUFF_B).append("</header>");      // 0.104.0: the cuff readings before and after

        // 0.117.0 (B1): the usual of the noise line and the usual-range card is Baseline's (mn.bands), from the readings store; this reading itself and later ones never count
        final StringBuilder main = b;      // 0.43.0: summary on top, folds below
        StringBuilder fFound = new StringBuilder(), fHr = new StringBuilder(), fQt = new StringBuilder(), fGraph = new StringBuilder(), fRel = new StringBuilder(), fRes = new StringBuilder();

        if (r.fallback0108) b.append("<section class=\"card\"><p class=\"hint\"><b>Analysed with the previous method</b> (the 0.108.2 beat finder): the new analysis could not finish on this phone (")      // 0.109.0 round 4 (X7e-1, R1 S1): only on a fallback
                .append(esc(r.fallbackWhy)).append("). QT, T wave and breathing are not measured for this reading.</p></section>");
        // ---- the answer, then quality, the toggle, the averaged beat, the four numbers, own range, rhythm
        b.append("<section class=\"card ans\"><div class=\"k\">In short</div><p class=\"ans-t\">").append(foundSentence(r, g, usableReading)).append("</p></section>");
        b.append(mn.card);      // 0.117.0 (B1): What your numbers mean
        b.append("<section class=\"card q\">").append(ring(g)).append("<div><div class=\"k\">Reading quality</div><div class=\"big\">")
                .append(g.word).append("</div><p>").append(qualitySentence(r, g, secs, meta)).append("</p>").append(noiseLine(strip, mn.bands.get("noise"))).append(coachLine(strip)).append("</div></section>");      // 0.119.0 (E1 task 3): CoachRules' one fix line
        b.append("<div class=\"tgl\"><label for=\"vE\">Everyday</label><label for=\"vR\">Research</label></div>");
        b.append(heroCard(r, usableReading));
        // was: b.append(summaryTiles(r, usableReading));      // 0.150.0 U1 (was)
        b.append(summaryTiles(r, usableReading, mn.rs));      // 0.150.0 U1: the compact rhythm tile follows a neutral statement (amber)
        {
            EcgIntervals.Result q0 = r.qt;
            double hrN = usableReading && !Double.isNaN(reportHr(r)) ? Math.round(reportHr(r)) : Double.NaN;
            double hrvN = (usableReading && hrvShown(r)) ? Math.round(r.rmssd) : Double.NaN;      // 0.122.0
            double qtN = usableReading && q0 != null && q0.status == EcgIntervals.Status.OK && !qtVetoed(q0) ? q0.qtMs : Double.NaN;      // 0.107.0: no QT row in the own-range card when the averaged-beat table did not accept it
            b.append(OwnRange.cardFor(hrN, hrvN, qtN, nzUv > 0 ? nzUv : Double.NaN, rUv > 0 ? rUv / 1000.0 : Double.NaN, mn.bands));      // 0.117.0 (B1): Baseline's usual (R: same method via ecg-rm or a known offset)
        }
        // was: b.append(rhythmCard(r, usableReading));      // 0.150.0 U1 (was)
        b.append(rhythmCard(r, usableReading, mn.rs));      // 0.150.0 U1: the Rhythm card follows a neutral statement (amber, its words)
        // was: b.append(rhythmStatementCard(mn.rs));      // 0.117.0 (B1): Rhythm in plain words      // 0.151.0 SAFELINE (was)
        b.append(rhythmStatementCard(mn.rs)).append(SafeWords151.cannotSeeCard());      // 0.117.0 (B1): Rhythm in plain words      // 0.151.0 SAFELINE

        b = fHr;
        // ---- tiles
        double hrShown = reportHr(r);
        boolean showHr = usableReading && !Double.isNaN(hrShown);
        b.append("<div class=\"grid\">");
        final double dbt = SafeWords151.doubtHr(r); if (!showHr && !Double.isNaN(dbt)) b.append(tile("Heart rate", String.valueOf(Math.round(dbt)), "bpm", "It " + SafeWords151.HR_DOUBT + ".", "var(--muted)")); else      // 0.151.0 HRHOLD
        b.append(tile("Heart rate", showHr ? String.valueOf(Math.round(hrShown)) : "&ndash;", showHr ? "bpm" : "",
                // was: showHr ? (r.inconclusive ? "From the mean gap of all measured beats." : "From the median gap between the clean beats.") : "Not shown: the reading was not clean enough.", null));      // 0.122.0: says median (was 'Average')      // 0.151.0 HRFIX (was)
                showHr ? (hrFromMean(r) ? "From the mean gap of the measured beats, without gaps that look like missed beats." : "From the median gap between the clean beats.") : r.hrGuard != null ? "Not shown: see Rhythm timing." : "Not shown: the reading was not clean enough.", null));      // 0.122.0: says median (was 'Average')      // 0.151.0 HRFIX
        boolean showHrv = showHr && hrvShown(r);      // 0.122.0
        b.append(tile("HRV (RMSSD)", showHrv ? String.valueOf(Math.round(r.rmssd)) : "&ndash;", showHrv ? "ms" : "",
                showHrv ? "How much the gap between beats varies. Compare with your own past readings, not other people's."
                        : hrvWhyNot(r), null));
        // was: String[] rt = rhythmTile(r);      // 0.150.0 U1 (was)
        String[] rt = neutral150(rhythmTile(r), mn.rs);      // 0.150.0 U1: the 'Rhythm timing' tile follows a neutral statement (amber, its words)
        // was: b.append(tile("Rhythm timing", rt[0], "", rt[1], rt[2]));      // 0.151.0 SAFELINE (was)
        b.append(tile("Rhythm timing", rt[0], "", SafeWords151.open(rt[0]) ? rt[1] + " " + SafeWords151.NOT_CLEAR : rt[1], rt[2]));      // 0.151.0 SAFELINE
        // was: b.append(tile("Early beats", usableReading ? String.valueOf(r.early) : "&ndash;", "", "Beats that came sooner than expected.", null));      // 0.148.0 J (was)
        // was: b.append(tile("Early beats", usableReading ? String.valueOf(r.early148 == null ? r.early : r.early - r.early148.notEarly) : "&ndash;", "", r.early148 == null || r.early148.flagged == 0 || !usableReading || r.notHeart != null ? "Beats that came sooner than expected." : earlyCaption148(r.early148), null));      // 0.148.0 J: beats ruled out on the trace left out of the count; the types as the caption; FIX ROUND F3 (SMOKE148 issue 3): caption only on a heart / usable reading      // 0.151.0 HRFIX (was)
        b.append(tile("Early beats", usableReading && r.hrGuard == null ? String.valueOf(r.early148 == null ? r.early : r.early - r.early148.notEarly) : "&ndash;", "", r.early148 == null || r.early148.flagged == 0 || !usableReading || r.notHeart != null ? "Beats that came sooner than expected." : earlyCaption148(r.early148), null));      // 0.148.0 J: beats ruled out on the trace left out of the count; the types as the caption; FIX ROUND F3 (SMOKE148 issue 3): caption only on a heart / usable reading      // 0.151.0 HRFIX
        b.append("</div>");

        b = fQt;
        // ---- QT
        b.append(qtCard(r.qt, r.qtBands));
        b.append(qtLadder(r.qt));
        b.append(scenarioCard(r.qt));
        b.append(startupNote(r));
        b.append(SlowTone.card(r.slowTone, ScaleSetting.uv()));                 // 0.89.0
        b.append(bandsCard(r.qtBands));

        b = fRes;
        // ---- research-only reading
        EcgOpinion.Result op = EcgOpinion.build(r, g, femaleSetting());      // 0.122.0: the QTc limit of the sex set in the app
        b.append(opinionCard(op));

        b = fGraph;
        // ---- graphs
        if (usableReading) {
            String tr = traceChart(strip, r.inverted);
            if (tr != null) {
                b.append("<section class=\"card\"><h2>Ten seconds of your heartbeat</h2><p class=\"hint\">Each amber marker is one heartbeat.</p>")
                        .append(tr).append("<p class=\"cap\">").append(r.inverted ? "This recording came in upside down, which happens when the two electrode contacts are the other way round, for example with the other hand or wrist. It is flipped here so the main spike points up. " : "").append("Every tall spike is one beat. The space between spikes sets your heart rate: wider gaps mean a slower rate. Small wobbles between beats are movement and muscle noise.</p></section>");
            }
            if (r.qt != null && r.qt.avg != null) {
                fRes.append(detailCard(r.qt));
                fRes.append(segmentsCard(r.qt, r));
                fRes.append(parameterTable(r));
            }
            // was: if (r.rrMs.length >= 8) {      // 0.151.0 HRFIX (was)
            if (r.rrMs.length >= 8 && r.hrGuard == null) {      // 0.151.0 HRFIX
                String hrc = hrChart(r);
                if (hrc != null) {
                    b.append("<section class=\"card\"><h2>Heart rate across the reading</h2><p class=\"hint\">Average in 12 second steps.</p>")
                            .append(hrc).append("<p class=\"cap\">A flat line means a steady rate. Rises and falls are normal with breathing, movement and talking.</p></section>");
                }
            }
        }
        b.append(RecoveryWindows.card(strip));
        b.append(EcgReportExtras.cards(r, strip));   // wrist pulse and movement cards (0.1.0, 23 Oct 2026)
        if (r.secondStates.length > 0) {
            b.append("<section class=\"card\"><h2>Which seconds counted</h2><p class=\"hint\">Only clean, settled seconds are measured.</p>")
                    .append(qualityBar(r)).append("<div class=\"legend\"><span><i style=\"background:var(--green)\"></i>Measured</span><span><i style=\"background:var(--amber)\"></i>Settling or too short</span>")
                    .append("<span><i style=\"background:var(--grey)\"></i>Signal too weak</span><span><i style=\"background:var(--red)\"></i>Contact lost</span></div>")
                    .append("<p class=\"cap\">").append(r.noiseFraction > 0.10
                            // was: ? "Green here means the band had a signal, not that the heartbeats were clean: this reading was too noisy."      // 0.147.0 TN (was)
                            ? "Green here means the strap had a signal, not that the heartbeats were clean: this reading was too noisy."      // 0.147.0 TN: strap, not band
                            : "Gaps in the bar are where contact slipped or the signal was too noisy. A steadier hold fills it in.").append(qualityDropCaption(strip)).append("</p></section>");      // 0.109.0 (X7-7f)
        }

        b = fRel;
        // ---- reliability
        b.append("<section class=\"card\"><h2>How reliable is this reading?</h2><p class=\"hint\">").append(reliabilityLine(g, r)).append("</p>");
        b.append(sqiLines(r));      // 0.109.0 (X7b-4)
        b.append(row("Clean seconds", r.usableSeconds + " of " + Math.max(secs, r.usableSeconds) + " (" + Math.round(g.fraction * 100) + "%)"));
        b.append(row("Beats checked", r.beatsChecked + " in the measured seconds, " + r.beatsBadShape + " odd-shaped"));
        if (!Double.isNaN(r.rAmpUv)) {
            b.append(row("Signal vs noise", String.format(Locale.US, "R wave about %.1f mV, noise about %.2f mV", r.rAmpUv / 1000.0, r.noiseUv / 1000.0)));
        }
        if (meta.strapCategory != null) {
            b.append(row("Band's own check", esc(meta.strapCategory) + (meta.strapReasons != null && !meta.strapReasons.isEmpty() ? " (" + esc(meta.strapReasons) + ")" : "")));
        } else if (strip != null && strip.strapResult != 0) {      // 0.109.0 (X7-7a): the strap's verdict from its own verdict record, with the result-2 reasons in words
            String why = StrapDecode.verdictWhy(strip.strapResult, strip.strapMask);
            // was: b.append(row("Band's own check", esc(StrapVerdict.category(strip.strapResult, Math.max(0, strip.strapHr)) + " (result code " + strip.strapResult + (strip.strapHr > 0 ? ", heart rate " + strip.strapHr + " bpm" : "") + ")" + (why.isEmpty() ? "" : ". " + why))));      // 0.117.0 (B1): result code and the band's heart rate      // 0.144.0 HRTEXT (was)
            // was: b.append(row("Band's own check", esc(StrapVerdict.category(strip.strapResult, Math.max(0, strip.strapHr)) + " (result code " + strip.strapResult + (strip.strapHr > 0 ? ", heart rate " + strip.strapHr + " bpm" : "") + ")" + (why.isEmpty() ? "" : ". " + why) + Labels.strapHrNote(strip.strapHr, showHr ? (int) Math.round(hrShown) : 0))));      // 0.117.0 (B1): result code and the band's heart rate      // 0.144.0 HRTEXT: the report's own heart rate beside the band's; 0.144.0 REVIEWFIX: only when the report shows it (showHr; no sentence on a grade-D reading)      // 0.148.0 C (was)
            // was: b.append(row("Band's own check", esc(StrapWords.label(strip.strapResult, Math.max(0, strip.strapHr)) + " (result code " + strip.strapResult + (strip.strapHr > 0 ? ", heart rate " + strip.strapHr + " bpm" : "") + ")" + (why.isEmpty() ? "" : ". " + why) + Labels.strapHrNote(strip.strapHr, showHr ? (int) Math.round(hrShown) : 0))));      // 0.117.0 (B1): result code and the band's heart rate      // 0.144.0 HRTEXT: the report's own heart rate beside the band's; 0.144.0 REVIEWFIX: only when the report shows it (showHr; no sentence on a grade-D reading)      // 0.148.0 C: the IFU-aligned label      // 0.155.0 STRAPCODE1 (was)
            b.append(row("Band's own check", esc(StrapWords.label(strip.strapResult, Math.max(0, strip.strapHr)) + " (result code " + strip.strapResult + (strip.strapHr >= RhythmStatement.CODE_MAX155 ? ", heart rate " + strip.strapHr + " bpm" : strip.strapHr > 0 ? ", " + RhythmStatement.TOO_SLOW155 : "") + ")" + (why.isEmpty() ? "" : ". " + why) + Labels.strapHrNote(strip.strapHr, showHr ? (int) Math.round(hrShown) : 0))));      // 0.117.0 (B1): result code and the band's heart rate      // 0.144.0 HRTEXT: the report's own heart rate beside the band's; 0.144.0 REVIEWFIX: only when the report shows it (showHr; no sentence on a grade-D reading)      // 0.148.0 C: the IFU-aligned label      // 0.155.0 STRAPCODE1
            b.append(row("Strap's own check covers", esc(StrapBeatCheck.progressReset(strip) ? StrapBeatCheck.LAST_WIN + ": " + StrapBeatCheck.TWO_WINDOWS : StrapBeatCheck.VERDICT_WINDOW)));      // 0.147.0 V1: the verdict / HR byte always labelled with its own window
        }
        if (strip != null && strip.strapResult != 0) try {      // 0.109.0 (B4): the trust headline only when the level is low
            StrapTrust.Verdict tv = StrapTrust.evaluate(StrapDecode.trustIn(strip, StrapBeatCheck.compute(appCtx, strip, r.inverted), r));
            if (tv.level == StrapTrust.TRUST_LOW && !tv.headline.isEmpty()) b.append(row("The strap's own numbers", esc(tv.headline)));      // 0.109.0 round 3 (X7d): none without a heart
        } catch (Throwable ignored) { }
        if (r.settleDroppedS > 0) b.append(row("Settling", "first " + r.settleDroppedS + " stored seconds left out (research switch: averaged beat, QT and HRV from 12.8 s, rounded up to 13 s)"));
        b.append("</section>");
        fRes.append(strapCard(strip, r));      // 0.109.0 (X7-7)
        fRes.append(pooledCard(strip));                                                                  // 0.40.0

        b.append("<section class=\"card\"><h2>For a better reading next time</h2><ul><li>Rest your forearm on a table and keep still.</li>")
                .append("<li>Hold steady, even contact with both fingers.</li><li>Stay on for at least 60 seconds.</li><li>Breathe normally and avoid talking.</li></ul></section>");

        b.append("<section class=\"card\"><h2>What this cannot tell you</h2><ul><li>It is one signal from wrist to finger, not a 12-lead ECG.</li>")
                .append("<li>Regular timing does not mean a healthy heart.</li><li>It cannot diagnose or rule out any condition.</li></ul>")
                .append("<p class=\"lead\">If you feel unwell, or have chest pain, fainting or palpitations, get medical advice.</p></section>");

        fRes.append(explainSection(r, g, op));

        b = fRes;
        b.append("<section class=\"card\"><h2>Technical details</h2>");
        b.append(row("Recording", secs + " s at 500 samples a second"));
        b.append(row("Filters", EcgIntervals.STRAP_HP_FC_HZ > 0 ? String.format(Locale.US, "Trace: the strap's %.3f Hz high-pass undone, then ", EcgIntervals.STRAP_HP_FC_HZ) + PdfLayout.stripBandText() : PdfLayout.stripBandText()));      // 0.117.0 (B1): the -3 dB band of the two-pass filter (0.116.0 audit item 4)
        if (strip != null) b.append(row("Heartbeats found", strip.beats.length + " in clean stretches"));
        if (strip != null) { String q148 = PubSqi.row(PubSqi.of(strip.mv, strip.beats)); if (!q148.isEmpty()) b.append(row("Published signal-quality indices", q148)); }      // 0.148.0 I: tSQI / bSQI / kSQI on our beats, his cut words, the public check (agent SQI 1-2; Research fold)
        if (r.qt != null) {
            b.append(row("Averaged beats", r.qt.beatsUsed + " of " + r.qt.beatsOffered + " matched the typical shape"));
            if (!Double.isNaN(r.qt.rHalfWidthMs)) {
                b.append(row("R wave width", String.format(Locale.US, "%.0f ms at half height", r.qt.rHalfWidthMs)));
                b.append(row("Q to S span", String.format(Locale.US, "%.0f ms between the dips either side of R", r.qt.qsSpanMs)));
            }
            if (r.inverted) b.append(row("Orientation", "Recording came in upside down; flipped for display and measurement"));
            b.append(row("QT method", "Start = where the QRS begins (slope), end = 15 ms after the tangent on the T wave meets the baseline, measured on the beat as recorded (from 0.79.0 a 0.40 Hz strap input high-pass is undone on the averaged beat by default: start-up decays on skin and the tone runs of 22 and 23 Nov both give it; the card \"Strap filter scenarios\" lists the same beat under every model, as recorded included, and Settings, Your numbers, ECG strap model changes it); 95% range from " + EcgIntervals.BOOTSTRAPS + " resamples"));
        }
        if (r.rhythm != null && r.rhythm.features != null) {
            b.append(row("Rhythm screen", String.format(Locale.US, "%d intervals, nRMSSD %.3f, sample entropy %.2f", r.rhythm.intervals, r.rhythm.features[0], r.rhythm.features[4])));
        }
        if (r.breath != null && r.breath.enough && !Double.isNaN(r.breath.edrRate)) {
            b.append(row("Breathing (from the ECG)", String.format(Locale.US,
                    "about %.0f per minute, %s. R-wave height varies by %.0f%% with each breath.",
                    r.breath.edrRate,
                    r.breath.agree ? "confirmed by the heartbeat timing" : "the heartbeat timing disagrees, so treat as uncertain",
                    r.breath.ampModPct)));
        }
        b.append("</section>");

        b.append("<section class=\"card\"><details class=\"why\"><summary>Sources and methods</summary><ol class=\"src\">");
        for (String src : EcgOpinion.SOURCES) b.append("<li>").append(esc(src)).append("</li>");
        b.append("</ol></details></section>");

        b = main;
        b.append(fold("How reliable, and for next time", fRel));
        b.append("<div class=\"rs\">").append(fold("Heart rate, HRV and rhythm", fHr)).append(fold("QT interval", fQt)).append(fold("Graphs", fGraph)).append(fold("Research", fRes)).append("</div>");
        b.append("<p class=\"foot\">Research instrumentation. Not a medical device and not a diagnosis. It cannot detect or rule out any heart condition.</p>");
        b.append(DoctorPage.section(r, strip, g, usableReading, start, mn.position, mn.rs));      // 0.117.0 (B1): wear position and rhythm statement
        b.append("</main></body></html>");
        return b.toString();
    }

    // ------------------------------------------------------------------ 0.117.0 (B1): the meaning layer in the report

    /** What the report shows of the meaning layer for one reading. Never null; empty parts when the history or the summary could not be built. */
    static final class Meaning {
        ReadingSummary.Reading x; ReadingSummary.Result sum; Baseline.Reading target; RhythmStatement.Statement rs;
        java.util.Map<String, Baseline.Band> bands = new java.util.HashMap<>();
        String tags = "", card = "", position = "";
    }

    /** The ids of the meaning layer explained by a fold of "What each box means" (the card above explains heart rate, HRV, rhythm, quality, noise, R wave, PR, QRS and QTc). */
    static final String[] OTHER_IDS = { MetricMeaning.SDNN, MetricMeaning.PNN50, MetricMeaning.SD12, MetricMeaning.P, MetricMeaning.T, MetricMeaning.ST60, MetricMeaning.QT,
            MetricMeaning.QTCB, MetricMeaning.TPTE, MetricMeaning.PAT, MetricMeaning.EDR, MetricMeaning.STRAP_HR, MetricMeaning.STRAP_HRV };

    static String otherFolds() {
        StringBuilder b = new StringBuilder("<h3>The other numbers</h3>");
        for (String id : OTHER_IDS) {
            try {
                MetricMeaning m = MetricMeaning.get(id); String[][] rows = m.rows(null); String[] paras = new String[rows.length];
                for (int i = 0; i < rows.length; i++) paras[i] = "<b>" + esc(rows[i][0]) + "</b><br>" + esc(rows[i][1]);
                b.append(why(esc(m.label), paras));
            } catch (Throwable ignored) { }
        }
        return b.toString();
    }

    static int secs0(EcgR16Analyzer.Result r) { return r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn; }

    /** Builds the meaning layer of a reading. tagMeta: the values this report writes in its head (grade, hr, hrv, noise, r, rm, qt, qtm, rr, ver, uv). Never throws. */
    static Meaning meaning(EcgR16Analyzer.Result r, Grade g, EcgR16Analyzer.Strip strip, long start, int secs, double nzUv, String[] rtMeta, java.util.Map<String, String> tagMeta) {
        Meaning mn = new Meaning();
        String word = rtMeta == null || rtMeta.length == 0 ? null : rtMeta[0].replace("&ndash;", "-");
        try {      // the rhythm statement: the app's word and the band's own verdict (byte 23 code, byte 26 reasons, byte 27 heart rate)
            RhythmStatement.Input in = new RhythmStatement.Input();
            if (strip != null) { in.strapCode = strip.strapResult; in.strapMask = strip.strapMask; in.strapHr = strip.strapHr; }
            in.appWord = word; in.grade = g.letter; in.usableS = r.usableSeconds; in.totalS = secs; in.intervals = r.intervals; in.appHr = g.letter == 'D' ? Double.NaN : reportHr(r);
            in.ecgHr148 = r.hr;      // 0.148.0 C: FIX ROUND F5: the over-count sentence uses the log line's heart rate (r.hr)
            HrGuards.into(in, r);      // 0.151.0 HRFIX
            mn.rs = RhythmStatement.of(in);
        } catch (Throwable ignored) { mn.rs = null; }
        java.io.File dir = reportDir; java.util.Map<String, String> notes = new java.util.HashMap<>(); String posture = "";
        try { if (dir != null && start > 0) { notes = ReadingNotes.forReading(dir, start); posture = ReadingTag.forReading(dir, start); } } catch (Throwable ignored) { }
        String pos = notes.get("pos"); mn.position = pos == null ? "" : pos.trim();
        boolean female = femaleSetting();      // 0.122.0: one helper (EcgOpinion uses it too)
        try {
            mn.x = MeaningBridge.fromResult(r, g, nzUv, female);
            mn.x.guard151 = r.hrGuard;      // 0.151.0 HRFIX
            if (mn.rs != null && mn.rs.kind == RhythmStatement.MIXED) mn.x.rhythm = ReadingSummary.MIXED;            // the card never says "regular" where the rhythm card says "mixed"
            // was: else if (mn.rs != null && mn.rs.kind == RhythmStatement.AF_LIKE) mn.x.rhythm = ReadingSummary.AF_LIKE;   // nor less than the rhythm card's "a pattern like AF"      // 0.149.0 P (was)
            else if (mn.rs != null && mn.rs.kind == RhythmStatement.AF_LIKE) mn.x.rhythm = mn.rs.neutral149 ? ReadingSummary.INCONCLUSIVE : ReadingSummary.AF_LIKE;   // nor less than the rhythm card's "a pattern like AF"      // 0.149.0 P: P4 (DOCREPORT D7): MG Heart's AF-like word against the strap's result, or outside 50-150 bpm: the card's neutral 'uneven' words, amber
            java.util.List<Baseline.Reading> hist = appCtx != null && dir != null ? BaselineStore.load(appCtx, dir) : java.util.Collections.<Baseline.Reading>emptyList();
            mn.target = MeaningBridge.target(r, mn.x, start, java.util.TimeZone.getDefault(), notes, posture, BaselineStore.appCopy(), tagMeta);
            try { mn.x.wristLead147 = mn.target == null || Baseline.LEAD_I_WRIST.equals(mn.target.lead); } catch (Throwable ignored) { }      // 0.147.0 PR: a short PR is a note on the wrist lead
            try { mn.x.leadI155 = r.leadI155 = LeadEstimate.leadI(mn.target == null ? null : mn.target.lead, notes, CopyB.C); } catch (Throwable ignored) { }      // 0.155.0 SEGFIX
            Baseline.Options o = new Baseline.Options(); o.trends = false;
            for (Baseline.Metric m : new Baseline.Metric[] { Baseline.HR, Baseline.HRV, Baseline.QT, Baseline.NOISE, Baseline.R }) mn.bands.put(m.key, Baseline.band(hist, mn.target, m, o));
            mn.sum = ReadingSummary.build(mn.x, MeaningBridge.usual(hist, mn.target));
            mn.card = MeaningBridge.cardHtml(mn.sum, female);
        } catch (Throwable t) { mn.sum = null; mn.card = ""; }
        StringBuilder tg = new StringBuilder(MeaningBridge.metaTags(mn.x, mn.sum));
        tg.append("<meta name=\"ecg-rs\" content=\"").append(mn.rs == null ? "-" : mn.rs.kind + "/" + mn.rs.confidence).append("\">");
        tg.append("<meta name=\"ecg-strap\" content=\"").append(strip == null || strip.strapResult == 0 ? "-" : strip.strapResult + "/" + strip.strapMask + "/" + strip.strapHr).append("\">");
        mn.tags = tg.toString();
        return mn;
    }

    /** "Rhythm in plain words": the statement's headline, its confidence, what it rests on and what helps; the safety line when the rhythm was not regular. "" without a statement. */
    static String rhythmStatementCard(RhythmStatement.Statement s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">Rhythm in plain words</div><span class=\"pill\">Not a diagnosis</span></div>");
        // was: b.append("<div class=\"big\">").append(esc(s.headline)).append("</div>");      // 0.151.0 SAFELINE (was)
        b.append("<div class=\"big\">").append(esc(s.headline)).append("</div>").append(s.kind == RhythmStatement.NOT_JUDGED || s.kind == RhythmStatement.UNEVEN ? SafeWords151.html("Not judged") : "");      // 0.151.0 SAFELINE
        b.append("<p class=\"cap\">Confidence ").append(esc(s.confidence)).append(s.confidenceWhy.isEmpty() ? "" : " (" + esc(s.confidenceWhy) + ")").append(".</p>");
        if (!s.detail.isEmpty()) b.append("<p class=\"lead\">").append(esc(s.detail)).append("</p>");
        if (!s.sources.isEmpty()) b.append("<p class=\"cap\">").append(esc(s.sources)).append("</p>");
        if (!s.tips.isEmpty()) { b.append("<ul>"); for (String t : s.tips) b.append("<li>").append(esc(t)).append("</li>"); b.append("</ul>"); }
        if (s.irregular() && s.safety != null && !s.safety.isEmpty()) b.append("<p class=\"cap\">").append(esc(s.safety)).append("</p>");
        return b.append("</section>").toString();
    }

    /** 0.101.0: {QT ms, RR ms, averaged-beat tag} of a reading, each "-" when the reading is not usable or the number is not trustworthy. One place, so a new report and a back-filled one carry the same tags. */
    /** 0.109.0 round 3 (X7d, R2 S2): ecg-qtm on every usable reading (W1 tag when its QT or T is W1's, else 0108). false = only with a reliable QT ('-' otherwise). */
    static final boolean QTM_EVERY_READING = true;

    static String[] ownTags(EcgR16Analyzer.Result r, boolean usableReading) {
        String beatMeta = "-", qtMeta = "-", rrMeta = "-", qtmMeta = "-";
        try {
            EcgIntervals.Result q9 = r == null ? null : r.qt;
            if (usableReading && qtReliable(q9) && q9.rrS > 0.3 && q9.rrS < 2.0) { qtMeta = String.valueOf(Math.round(q9.qtMs)); rrMeta = String.valueOf(Math.round(q9.rrS * 1000.0)); qtmMeta = q9.qtMethod; }      // 0.109.0 (X7-3): no ecg-qt / ecg-rr for a QT the table rejected (K7: 5 of 13 stored one; it fed the QT-RR line)
            // was: if (usableReading && q9 != null && q9.avg != null) beatMeta = OwnBeat.tag(q9.avg, EcgIntervals.PRE, 1000.0 / EcgIntervals.FS);      // 0.151.0 HRFIX (was)
            if (usableReading && q9 != null && q9.avg != null && r.hrGuard == null) beatMeta = OwnBeat.tag(q9.avg, EcgIntervals.PRE, 1000.0 / EcgIntervals.FS);      // 0.151.0 HRFIX: a beat averaged on tops that could not be counted safely never enters the usual beat
            if (QTM_EVERY_READING && usableReading && q9 != null)      // 0.109.0 round 3 (X7d, R2 S2): the method tag on every usable reading, also when the QT is not shown, so the T and Tp-Te trend lines do not mix methods
                qtmMeta = W1Port.METHOD_TAG.equals(q9.qtMethod) || W1Port.METHOD_TAG.equals(q9.tMethod) ? W1Port.METHOD_TAG : W1Port.METHOD_TAG_0108;
        } catch (Throwable ignored) { }
        return new String[] { qtMeta, rrMeta, beatMeta, qtmMeta };
    }

    /** 0.91.0: set by saveReportFile to this reading's own file name, so the range cards leave it out when a report is written again. */
    static volatile String excludeName;

    static String nameOf(EcgR16Analyzer.Strip strip, Meta meta) {
        long t = meta != null && meta.startUnix != 0 ? meta.startUnix : (strip != null ? strip.startUnix : 0L);
        return t >= 1672531200L && t <= 1924992000L ? "ecg_report_" + t + ".html" : "";
    }

    /** 0.91.0: the averaged beat as the top card of the report (it used to sit in the Graphs fold). */
    static String heroCard(EcgR16Analyzer.Result r, boolean usable) {
        // was: if (!usable || r.qt == null || r.qt.avg == null) return "";      // 0.151.0 HRFIX (was)
        if (!usable || r.qt == null || r.qt.avg == null || r.hrGuard != null) return "";      // 0.151.0 HRFIX
        EcgIntervals.Result q = r.qt;
        return "<section class=\"card\"><div class=\"k\">Your average heartbeat</div><p class=\"hint\" style=\"margin-top:4px\">" + q.beatsUsed
                + " clean beats laid on top of each other and averaged.</p>" + avgChart(q)
                + "<p class=\"cap\"><b>P</b> the top chambers firing. <b>Q R S</b> the main pump firing. <b>T</b> the pump resetting. QT is the time from the start of Q to the end of T.</p>"
                + "<div class=\"grid2\"><div class=\"mini\"><span>R wave height</span><b>" + (finite(q.rAmpUv) ? String.format(Locale.US, "%.2f mV", q.rAmpUv / 1000.0) : NOT_AVAILABLE)
                + "</b></div><div class=\"mini\"><span>T wave vs noise</span><b>" + (finite(q.tAmpUv / Math.max(1e-9, q.noiseUv)) ? String.format(Locale.US, "%.0f&times;", q.tAmpUv / Math.max(1e-9, q.noiseUv)) : NOT_AVAILABLE) + "</b></div></div></section>";
    }      // 0.109.0 round 4 (X7e-4, R1 N2): a value that is NaN or infinite (e.g. the segment measure failed under memory pressure) shows as not available, never "NaN"

    /** 0.109.0 round 4 (X7e-4): the text for a value that could not be measured. */
    static final String NOT_AVAILABLE = "not available";
    static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    // 0.150.0 U1 begin
    /** 0.150.0 (U1, REVIEW149 SHOULD-2): the tile words of a reading whose rhythm statement is neutral (RhythmStatement.Statement.neutral149: MG Heart's AF-like word against the strap's classified
     *  result, or at a heart rate outside 51-150 bpm): MG Heart's word kept, in amber, with the statement's own words as the caption (the summary card and the rhythm statement are amber on
     *  the same report; the red 'speak to a doctor' caption is not shown beside them). Any other reading, or no statement: rt as given. Pure, display only. */
    static String[] neutral150(String[] rt, RhythmStatement.Statement rs) {
        if (rt == null || rt.length < 3 || rs == null || !rs.neutral149) return rt;
        return new String[] { rt[0], esc(rs.detail), "var(--amber)" };
    }
    /** 0.150.0 U1: the card and the compact tiles without a statement (as before). */
    static String rhythmCard(EcgR16Analyzer.Result r, boolean usable) { return rhythmCard(r, usable, null); }
    static String summaryTiles(EcgR16Analyzer.Result r, boolean usable) { return summaryTiles(r, usable, null); }
    // 0.150.0 U1 end
    /** 0.91.0: the timing screen's word, the gap plot and the steadiness plot in one card (they were two cards in the Graphs fold). */
    // was: static String rhythmCard(EcgR16Analyzer.Result r, boolean usable) {      // 0.150.0 U1 (was)
    static String rhythmCard(EcgR16Analyzer.Result r, boolean usable, RhythmStatement.Statement rs150) {      // 0.150.0 U1: + the rhythm statement (null = none)
        if (!usable || r.rrMs.length < 8) return "";
        // was: String[] rt = rhythmTile(r);      // 0.150.0 U1 (was)
        String[] rt = neutral150(rhythmTile(r), rs150);      // 0.150.0 U1: a neutral statement makes the card amber with its words
        double[] ax = tachAxis(r);
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">Rhythm</div><span class=\"pill n\">Beat timing only</span></div><div class=\"big\""
                + (rt[2] != null ? " style=\"color:" + rt[2] + "\"" : "") + ">" + rt[0] + "</div><p class=\"cap\">" + rt[1] + "</p>");
        { String kh = keepHolding150(r); if (!kh.isEmpty()) b.append("<p class=\"hint\">").append(esc(kh)).append("</p>"); }      // 0.150.0 R2: unclassified -> keep holding / take another reading
        b.append(SafeWords151.html(rt[0]));      // 0.151.0 SAFELINE
        if (r.hrGuard != null) return b.append("</section>").toString();      // 0.151.0 HRFIX: no gap plots of beats that could not be counted safely
        b.append("<h3>Time between beats</h3><p class=\"hint\">Each dot is the gap before one heartbeat.</p>").append(tachChart(r, ax)).append("<p class=\"cap\">").append(tachCaption(r)).append("</p>");
        String po = poincare(r, ax);
        if (po != null) b.append("<h3>Steadiness plot</h3><p class=\"hint\">Each dot compares one gap with the next.</p>").append(po)
                .append("<p class=\"cap\">A tight cluster on the dashed line means a steady rhythm. A wide scatter means uneven timing. The amber ring is one standard deviation. SD1 (green) is how much a gap differs from the one before: short-term, mostly breathing. SD2 (blue) is the slower swing along the line.</p>");
        return b.append("</section>").toString();
    }

    /** 0.91.0: the QT under each strap-filter scenario as one dot per scenario on a shared axis. Shows how far the answer depends on the assumed filter; it is not an error bar. */
    static String qtLadder(EcgIntervals.Result q) {
        // was: if (q == null || q.scen == null || q.scen.length == 0 || q.avg == null) return "";      // 0.151.0 QTRULE (was)
        if (q == null || q.scen == null || q.scen.length == 0 || q.avg == null || HrGuards.noNumber(q)) return "";      // 0.151.0 QTRULE
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double[] s : q.scen) if (qtUsable(q, s)) { lo = Math.min(lo, s[1]); hi = Math.max(hi, s[1]); }
        if (lo > hi) return "";
        double step = (hi - lo) < 50 ? 10 : 20;
        lo = Math.floor((lo - 8) / step) * step; hi = Math.ceil((hi + 8) / step) * step;
        final int rowH = 24, top = 6, L = 84, H = top + q.scen.length * rowH + 24;
        double pw = W - L - 30;
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">QT under each filter</div><span class=\"pill\">Experimental</span></div>");
        b.append("<p class=\"hint\">The same averaged beat, measured as if the strap had each high-pass filter. The amber dot is the headline.</p>");
        b.append(svgOpen(H, "QT in milliseconds under each assumed strap filter"));
        for (double t = lo; t <= hi + 1e-9; t += step) {
            double x = L + (t - lo) / (hi - lo) * pw;
            b.append(line(x, top, x, H - 20, "gl")).append(text(x, H - 6, String.valueOf(Math.round(t)), "axis", "middle"));
        }
        for (int i = 0; i < q.scen.length; i++) {
            double[] s = q.scen[i];
            double y = top + i * rowH + rowH / 2.0;
            b.append(text(0, y + 4, s[0] == 0 ? "As recorded" : String.format(Locale.US, "%.2f Hz", s[0]), "axis", "start"));
            if (qtUsable(q, s)) {
                boolean head = Math.abs(s[0] - q.headlineFcHz) < 1e-6;
                double x = L + (s[1] - lo) / (hi - lo) * pw;
                b.append(dot(x, y, head ? 7 : 5, head ? "mark" : "dotb")).append(text(x + 11, y + 4, String.format(Locale.US, "%.0f", s[1]), "axis", "start"));
            } else {
                b.append(text(L + 6, y + 4, "no clean QT", "axis", "start"));
            }
        }
        b.append("</svg><p class=\"cap\">Spread of the dots: ").append(String.format(Locale.US, "%.0f ms", spreadOf(q))).append(" between the lowest and highest usable scenario. This is the modelling uncertainty of the strap's filter, not a measurement error bar.</p></section>");
        return b.toString();
    }

    private static boolean qtUsable(EcgIntervals.Result q, double[] s) {
        return !Double.isNaN(s[1]) && !Double.isNaN(s[3]) && (Double.isNaN(q.qtAsRecordedMs) || Math.abs(s[1] - q.qtAsRecordedMs) <= 80);
    }

    private static double spreadOf(EcgIntervals.Result q) {
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double[] s : q.scen) if (qtUsable(q, s)) { lo = Math.min(lo, s[1]); hi = Math.max(hi, s[1]); }
        return hi - lo;
    }

    /** 0.43.0: a closed fold (native details element, no script). Empty content gives nothing. The print path opens every fold first (ReportActivity.printReport). */
    static String fold(String title, StringBuilder inner) {
        if (inner == null || inner.length() == 0) return "";
        return "<details class=\"fold\"><summary>" + title + "</summary><div class=\"fb\">" + inner + "</div></details>";
    }

    /** 0.43.0: the one-screen summary: heart rate, HRV, QT and rhythm, value only (the captions and the full tiles are in the folds). Same values as the full tiles and the QT card. */
    /** 0.109.0 (X7b-4, X12 I4 / B2 4a): signal quality, trust words, reasons, repeat prompt (X12/method.txt H-I texts); empty without a valid SQI. */
    static String sqiLines(EcgR16Analyzer.Result r) {
        try {
            SignalQuality.Result q = r.sqi;
            if (q == null || !q.valid) return "";
            StringBuilder b = new StringBuilder("<p class=\"hint\">");
            b.append(esc("Signal quality " + q.sqi + "/100 (share of beat gaps with a clean beat at both ends). Heart rate: " + q.hrTrust.toLowerCase(Locale.UK)
                    + ", HRV: " + q.rmssdTrust.toLowerCase(Locale.UK) + (q.qtTrust != null ? ", QT: " + q.qtTrust.toLowerCase(Locale.UK) : "") + "."));
            b.append("</p>");
            for (String why : q.reasons) { String t = SignalQuality.reasonText(why, q); if (t != null) b.append("<p class=\"hint\">").append(esc(t)).append("</p>"); }
            String rep = SignalQuality.repeatText(q);
            if (rep != null) b.append("<p class=\"hint\"><b>").append(esc(rep)).append("</b></p>");
            return b.toString();
        } catch (RuntimeException e) { return ""; }
    }

    /** 0.109.0 (X7b-4, B2 4c): the SQI trust word under a tile (FAIR amber, POOR / NONE muted); the number itself is unchanged. */
    static String trustNote(String w) {
        if (w == null) return "";
        String c = SignalQuality.W_GOOD.equals(w) ? "var(--muted)" : SignalQuality.W_FAIR.equals(w) ? "var(--amber)" : "var(--muted)";
        return "<div style=\"font-size:12px;color:" + c + ";margin-top:4px\">signal " + w.toLowerCase(Locale.UK) + "</div>";
    }

    static String withNote(String tile, String note) {
        return note.isEmpty() || !tile.endsWith("</div></div>") ? tile : tile.substring(0, tile.length() - 6) + note + "</div>";
    }

    // was: static String summaryTiles(EcgR16Analyzer.Result r, boolean usable) {      // 0.150.0 U1 (was)
    static String summaryTiles(EcgR16Analyzer.Result r, boolean usable, RhythmStatement.Statement rs150) {      // 0.150.0 U1: + the rhythm statement (null = none)
        double hr = reportHr(r); boolean showHr = usable && !Double.isNaN(hr);
        final double dbt = SafeWords151.doubtHr(r);      // 0.151.0 HRHOLD
        boolean showHrv = showHr && hrvShown(r);      // 0.122.0
        // was: String[] rt = rhythmTile(r);      // 0.150.0 U1 (was)
        String[] rt = neutral150(rhythmTile(r), rs150);      // 0.150.0 U1: a neutral statement makes the compact tile amber
        final boolean sq = r.sqi != null && r.sqi.valid;
        return "<div class=\"grid\">"
                // was: + withNote(ctile("Heart rate", showHr ? String.valueOf(Math.round(hr)) : "&ndash;", showHr ? "bpm" : "", null), sq && showHr ? trustNote(r.sqi.hrTrust) : "")      // 0.151.0 HRHOLD (was)
                + (Double.isNaN(dbt) || showHr ? withNote(ctile("Heart rate", showHr ? String.valueOf(Math.round(hr)) : "&ndash;", showHr ? "bpm" : "", null), sq && showHr ? trustNote(r.sqi.hrTrust) : "") : withNote(ctile("Heart rate", String.valueOf(Math.round(dbt)), "bpm", "var(--muted)"), SafeWords151.note(SafeWords151.HR_DOUBT)))      // 0.151.0 HRHOLD
                + withNote(ctile("HRV (RMSSD)", showHrv ? String.valueOf(Math.round(r.rmssd)) : "&ndash;", showHrv ? "ms" : "", null), sq && showHrv ? trustNote(r.sqi.rmssdTrust) : "")
                + qtTile(r.qt)
                // was: + ctile("Rhythm timing", rt[0], "", rt[2])      // 0.151.0 SAFELINE (was)
                + withNote(ctile("Rhythm timing", rt[0], "", rt[2]), SafeWords151.tileNote(rt[0]))      // 0.151.0 SAFELINE
                + "</div>";
    }

    /** 0.107.0 (decode log 568.2): the QT tile follows the same gate as the averaged-beat table (EcgSegments qtOk: T found, bootstrap
     *  half-width at most 10 ms, T at least 8x the noise). Number only when both that and EcgIntervals agree; "QT not reliable" (with the
     *  number in a small grey line) when EcgIntervals passed but the table did not; a dash when no QT was measured, as before. */
    static String qtTile(EcgIntervals.Result q) {
        try {
            if (qtReliable(q)) return ctile("QT interval", String.format(Locale.US, "%.0f", q.qtMs), "ms", null);
            if (qtVetoed(q)) return "<div class=\"card ct\"><div class=\"k\">QT interval</div><div class=\"val\" style=\"font-size:18px;line-height:1.25\">QT not reliable</div>"
                    // was: + "<div style=\"font-size:12px;color:var(--muted);margin-top:4px\">about " + Math.round(q.qtMs) + " ms</div></div>";      // 0.151.0 QTRULE (was)
                    + (HrGuards.noNumber(q) ? "" : "<div style=\"font-size:12px;color:var(--muted);margin-top:4px\">about " + Math.round(q.qtMs) + " ms</div>") + SafeWords151.note("It " + SafeWords151.QT_MISSING) + "</div>";      // 0.151.0 QTRULE
        } catch (Throwable ignored) { }
        // was: return ctile("QT interval", "&ndash;", "", null);      // 0.151.0 QTRULE (was)
        return withNote(ctile("QT interval", "&ndash;", "", null), SafeWords151.note("It " + SafeWords151.QT_MISSING));      // 0.151.0 QTRULE
    }

    /** 0.107.0: the headline QT may be shown as a number: EcgIntervals OK and, when the averaged-beat table was measured (seg valid), its qtOk too. */
    static boolean qtReliable(EcgIntervals.Result q) {
        if (q == null || q.status != EcgIntervals.Status.OK || Double.isNaN(q.qtMs)) return false;
        if (q.sqiVeto != null) return false;      // 0.109.0 (X7b-4): X12 segment gate / R-negative lead
        EcgSegments.Result s = q.seg;
        return s == null || !s.valid || s.qtOk;
    }

    /** 0.107.0: EcgIntervals passed but the averaged-beat table says "QT not reliable" (the case of decode log 568.2). */
    static boolean qtVetoed(EcgIntervals.Result q) {
        return q != null && q.status == EcgIntervals.Status.OK && !Double.isNaN(q.qtMs) && !qtReliable(q);
    }

    /** 0.107.0: why the averaged-beat table did not accept the QT, from its own fields (no new analysis). */
    static String qtVetoWhy(EcgSegments.Result s) {
        if (s == null) return "";
        if (s.sqiWhy != null) return esc(s.sqiWhy);      // 0.109.0 (X7b-4)
        if (Double.isNaN(s.qtMs)) return "the T wave end was not found on the averaged beat";
        StringBuilder w = new StringBuilder();
        // was: if (!Double.isNaN(s.qtHwMs) && s.qtHwMs > EcgSegments.MAX_HALF_WIDTH_MS) w.append(String.format(Locale.US, "the 95%% range is &plusmn;%.0f ms (it needs &plusmn;%.0f or less)", s.qtHwMs, EcgSegments.MAX_HALF_WIDTH_MS));      // 0.155.0 SEGFIX (was)
        if (!Double.isNaN(s.qtHwMs) && s.qtHwMs > EcgSegments.MAX_HALF_WIDTH_MS) w.append(String.format(Locale.US, "the 95%% range is &plusmn;%.0f ms (it needs &plusmn;%.0f or less; up to &plusmn;%.0f is enough only in an even, complete reading)", s.qtHwMs, EcgSegments.MAX_HALF_WIDTH_MS, EcgIntervals.QT_WIDE_MS));      // 0.155.0 SEGFIX
        if (!Double.isNaN(s.tToNoise) && s.tToNoise < EcgSegments.MIN_T_TO_NOISE) w.append(w.length() > 0 ? " and " : "").append(String.format(Locale.US, "the T wave is %.1f&times; the noise (it needs %.0f&times;)", s.tToNoise, EcgSegments.MIN_T_TO_NOISE));
        return w.length() > 0 ? w.toString() : "the T wave end was not found in enough of the resamples";
    }

    /** 0.109.0 (X7-7f): one sentence on the strap's quality falls from 3, contact loss against other (A604.4); "" when none. */
    static String qualityDropCaption(EcgR16Analyzer.Strip strip) {
        try {
            java.util.List<StrapDecode.Drop> ds = StrapDecode.qualityDrops(strip);
            return ds.isEmpty() ? "" : " The strap's own quality fell from its best " + esc(StrapDecode.dropSentence(ds));
        } catch (Throwable t) { return ""; }
    }

    /** 0.109.0 (X7-3): qtVetoWhy as plain text (for EcgOpinion, whose text is escaped). */
    static String qtVetoWhyText(EcgSegments.Result s) {
        String w = qtVetoWhy(s);
        return (w.isEmpty() ? "the T wave end was not found in enough of the resamples" : w).replace("&plusmn;", "+/-").replace("&times;", "x");
    }

    static String ctile(String label, String value, String unit, String colour) {
        return "<div class=\"card ct\"><div class=\"k\">" + label + "</div><div class=\"val\"" + (colour != null ? " style=\"color:" + colour + "\"" : "") + ">" + value
                + (unit.isEmpty() ? "" : "<small>" + unit + "</small>") + "</div></div>";
    }

    // ------------------------------------------------------------------ text

    /** Heart rate for the report: the analyzer's clean-beat rate (60000 / the median clean gap), else 60000 / the mean of every plausible interval (inconclusive readings). */
    /** 0.122.0: the sex set in the app (Healthspan "male", default male), as the meaning card has read it since 0.117.0; false off the phone. */
    static boolean femaleSetting() {
        try { if (appCtx != null) return !appCtx.getSharedPreferences("healthspan", android.content.Context.MODE_PRIVATE).getBoolean("male", true); } catch (Throwable ignored) { }
        return false;
    }

    /** 0.122.0 (B122E, AUD-ECG 2 + 4): HRV is defined on sinus NN intervals (Task Force 1996): shown only when the rhythm word is Regular or Early beats, the NN set is not in the
     *  AF regime, the reading is not inconclusive, and RMSSD rests on NnFilter.RMSSD_MIN_PAIRS pairs over NnFilter.HRV_MIN_S s (Munoz 2015). Every HRV display and ecg-hrv go through this. */
    static boolean hrvShown(EcgR16Analyzer.Result r) {
        if (r == null || r.notHeart != null || r.inconclusive || Double.isNaN(r.rmssd)) return false;
        if (EcgR16Analyzer.USE_X11_RULES) { if (r.nn == null || r.nn.afRegime || !NnFilter.rmssdOk(r.nn)) return false; }
        String w = rhythmTile(r)[0];
        return "Regular".equals(w) || "Early beats".equals(w);
    }

    /** 0.122.0: SDNN and pNN50 as hrvShown, from NnFilter.SDNN_SHOW_MIN kept intervals over NnFilter.SDNN_SHOW_MIN_S s. */
    static boolean sdnnShown(EcgR16Analyzer.Result r) {
        return hrvShown(r) && (!EcgR16Analyzer.USE_X11_RULES || NnFilter.sdnnOk(r.nn));
    }

    /** 0.122.0: why the HRV tile is empty, in plain words. */
    static String hrvWhyNot(EcgR16Analyzer.Result r) {
        // was: if (r == null || Double.isNaN(r.rmssd) || r.inconclusive) return "Not shown: uneven timing makes this number unreliable.";      // 0.151.0 HRFIX (was)
        if (r == null || Double.isNaN(r.rmssd) || r.inconclusive) return r != null && r.hrGuard != null ? "Not shown: see Rhythm timing." : "Not shown: uneven timing makes this number unreliable.";      // 0.151.0 HRFIX
        String w = rhythmTile(r)[0];
        if (r.nn != null && r.nn.afRegime) return "Not shown: the beat timing looked AF-like, and HRV is measured only on a regular rhythm (Regular or Early beats).";
        if (!("Regular".equals(w) || "Early beats".equals(w))) return "Not shown: HRV is measured only on a regular rhythm (Regular or Early beats), and this reading's rhythm was " + w.toLowerCase(Locale.UK) + ".";
        return "Not shown: it needs at least " + NnFilter.RMSSD_MIN_PAIRS + " pairs of clean beat gaps over " + Math.round(NnFilter.HRV_MIN_S) + " s" + (r.nn != null ? " (this reading had " + r.nn.pairs + ")" : "") + ".";
    }

    static double reportHr(EcgR16Analyzer.Result r) {
        if (r.hrGuard != null) return Double.NaN;      // 0.151.0 HRFIX
        if (r.notHeart != null) return Double.NaN;      // 0.109.0 (X7-17, V1): a record the app itself calls not a heartbeat shows no heart rate (was a number on 13-14 of 34 such LAB records)
        // was: if (!r.inconclusive && !Double.isNaN(r.hr)) return r.hr;      // 0.151.0 HRFIX (was)
        if (!hrFromMean(r)) return r.hr;      // 0.151.0 HRFIX
        // was: double sum = 0;      // 0.151.0 HRFIX (was)
        double[] g = new double[r.rrMs.length];      // 0.151.0 HRFIX
        int n = 0;
        for (int i = 0; i < r.rrMs.length; i++) {
            // was: if (!r.rrBad[i] && r.rrMs[i] >= 300 && r.rrMs[i] <= 2000) { sum += r.rrMs[i]; n++; }      // 0.151.0 HRFIX (was)
            if (!r.rrBad[i] && r.rrMs[i] >= 300 && r.rrMs[i] <= 2000) g[n++] = r.rrMs[i];      // 0.151.0 HRFIX
        }
        // was: return n >= 10 ? 60000.0 / (sum / n) : Double.NaN;      // 0.151.0 HRFIX (was)
        return meanRate(Arrays.copyOf(g, n));      // 0.151.0 HRFIX
    }

    // 0.151.0 HRFIX begin
    /** True when the shown rate comes from the mean gap: an uneven reading (r.inconclusive), no clean median, or the word AF-like or Inconclusive (the middle gap reads high in AF). */
    static boolean hrFromMean(EcgR16Analyzer.Result r) {
        if (r.inconclusive || Double.isNaN(r.hr)) return true;
        String w = rhythmTile(r)[0];
        return w.startsWith("AF-like") || w.startsWith("Inconclusive");
    }
    /** A gap within this of 2 or 3 times the middle of its neighbours (up to MISS_SIDE each side) is taken as one or two missed beats and left out of the mean. */
    static final double MISS_TOL = 0.15;
    static final int MISS_SIDE = 5;
    /** 60000 / the mean of the gaps (ms) without those that look like missed beats; NaN when fewer than 10 are left. Pure. */
    static double meanRate(double[] g) {
        if (g.length < 10) return Double.NaN;
        double sum = 0;
        int n = 0;
        for (int i = 0; i < g.length; i++) {
            int a = Math.max(0, i - MISS_SIDE), b = Math.min(g.length, i + 1 + MISS_SIDE), k = 0;
            double[] nb = new double[b - a - 1];
            for (int j = a; j < b; j++) if (j != i) nb[k++] = g[j];
            // was: double q = g[i] / EcgR16Analyzer.medianOf(nb);      // 0.155.0 BIGEMINY (was)
            double md = EcgR16Analyzer.medianOf(nb), q = g[i] / md; int alike = 0; for (double v : nb) if (v / md >= 1.5) alike++;      // a missed beat stands alone; long gaps every second beat are early beats, and dropping them doubled the rate      // 0.155.0 BIGEMINY
            // was: if (Math.abs(q - 2) <= MISS_TOL || Math.abs(q - 3) <= MISS_TOL) continue;      // 0.155.0 BIGEMINY (was)
            if (alike <= 0.2 * nb.length && (Math.abs(q - 2) <= MISS_TOL || Math.abs(q - 3) <= MISS_TOL)) continue;      // 0.155.0 BIGEMINY
            sum += g[i]; n++;
        }
        return n >= 10 ? 60000.0 / (sum / n) : Double.NaN;
    }
    // 0.151.0 HRFIX end
    static String qualitySentence(EcgR16Analyzer.Result r, Grade g, int secs, Meta meta) {
        if (r.noiseFraction > 0.10 && r.usableSeconds > 0) {
            // was: return "The band had a signal for " + r.usableSeconds + " of " + Math.max(secs, r.usableSeconds) + " seconds, but "      // 0.147.0 TN (was)
            return "The strap had a signal for " + r.usableSeconds + " of " + Math.max(secs, r.usableSeconds) + " seconds, but "      // 0.147.0 TN
                    + Math.round(r.noiseFraction * 100) + "% of the heartbeats looked distorted, so it was too noisy to trust.";
        }
        String s = r.usableSeconds + " of " + Math.max(secs, r.usableSeconds) + " seconds were clean enough to measure (" + Math.round(g.fraction * 100) + "%).";
        if (meta.strapCategory != null && (meta.strapCategory.equals("Unreadable") || meta.strapCategory.equals("Inconclusive"))) {
            // was: s += " The band also flagged noise.";      // 0.147.0 TN (was)
            s += " The strap also flagged noise.";      // 0.147.0 TN
        }
        return s;
    }

    static String foundSentence(EcgR16Analyzer.Result r, Grade g, boolean usable) {
        if (!usable) {
            return "We could not get a reliable reading this time. " + (r.usableSeconds == 0 || r.intervals < 10
                    ? "There were too few clean seconds in a row."
                    : "The signal was too noisy to tell heartbeats apart.")
                    // was: + " Rest your forearm on a table, hold steady contact with both fingers for at least a minute, and try again.";      // 0.151.0 HRFIX (was)
                    + " Rest your forearm on a table, hold steady contact with both fingers for at least a minute, and try again." + (r.hrGuard != null ? " " + r.hrGuard : "");      // 0.151.0 HRFIX
        }
        StringBuilder s = new StringBuilder();
        double hrNow = reportHr(r);
        if (!Double.isNaN(hrNow)) {
            s.append("Your heart rate averaged about ").append(Math.round(hrNow)).append(" beats a minute. ");
        }
        boolean irregular = r.afState == AfScreen.IRREGULAR || r.afState == AfScreen.AF_LIKE
                || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR);
        final String word155 = rhythmTile(r)[0]; final boolean early155 = "Early beats".equals(word155); if (early155) irregular = false; else if ("Inconclusive".equals(word155) && !r.shapeBlocked) irregular = true;      // the words follow the tile      // 0.155.0 SAMEWORD
        boolean regular = !irregular && r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.REGULAR;
        // was: if (irregular) {      // 0.151.0 HRFIX (was)
        if (r.hrGuard != null && r.afKept151 == null) s.append(r.hrGuard);      // 0.151.0 HRFIX
        else if (irregular) {      // 0.151.0 HRFIX
            s.append("The reading was inconclusive: the timing between your beats, or the P waves before them, were not clearly regular. Early beats, movement or poor contact can cause this, so repeat the reading. ");
            if (r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong)) {
                s.append("The pattern can also be seen with atrial fibrillation; this research screen cannot tell the difference. ");
            }
            s.append("Speak to a doctor if it keeps happening or you feel unwell.");
        // 0.155.0 SAMEWORD begin
        } else if (early155) {
            s.append("The beats were regular apart from some early beats, which are common. A short reading can miss a rhythm that comes and goes, so repeat it. Speak to a doctor if it keeps happening, if you feel the early beats often or if you feel unwell.");
        // 0.155.0 SAMEWORD end
        } else if (regular) {
            s.append("The timing between your beats looked steady.");
        } else {
            s.append(r.shapeBlocked && r.blockedUneven ? "The beat gaps were uneven and " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape, so the rhythm is inconclusive: repeat with a still hand and steady contact."
                    : r.shapeBlocked ? "The signal was not clean enough to judge the rhythm (" + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape)."
                    : "There were not enough clean beats in a row to judge the rhythm.");
        }
        if (r.afKept151 != null) s.append(" ").append(r.hrGuard);      // 0.151.0 KEEPAF
        if (g.letter == 'C') s.append(" Only part of this reading was clean, so treat the numbers as a guide and try again with a longer, stiller hold.");
        return esc(s.toString());
    }

    /** {value, caption, colourVar} */
    // was: static String[] rhythmTile(EcgR16Analyzer.Result r) {      // 0.151.1 READFIX (was)
    static String[] rhythmTile(EcgR16Analyzer.Result r) { return MissedBeat1511.words(r, rhythmTile1511(r)); }      // 0.151.1 READFIX
    private static String[] rhythmTile1511(EcgR16Analyzer.Result r) {      // 0.151.1 READFIX
        if (!EcgR16Analyzer.USE_X11_RULES) return rhythmTile0108(r);
        if (r.notHeart != null) return new String[]{"Not judged", r.notHeart, null};      // 0.80.0: test tones and beats too small to be a heart
        if (r.hrGuard != null) return r.afKept151 != null ? r.afKept151 : new String[]{"Not judged", r.hrGuard, "var(--amber)"};      // 0.151.0 HRFIX
        if (SHAPE_WORD_0108 && r.shapeBlocked) return word0108(r);      // 0.109.0 (X7b-1): a shape-blocked reading never gets an R1 word
        if (R1_NEEDS_TIMING && (r.rhythm == null || (r.rhythm.verdict != EcgRhythm.Verdict.REGULAR && r.rhythm.verdict != EcgRhythm.Verdict.IRREGULAR))) return word0108(r);      // 0.109.0 (X7b-1)
        RhythmRule.Decision d = rhythmDecision(r);      // 0.109.0 (X7-14, X11 R1 registered, B1 RhythmRule): steps 2 / 7 / 8 give the 0.108 words; 3 (Early beats), 5, 6 are new
        d = earlyGate148(r, d);      // 0.148.0 J: the 'Early beats' word needs >= 2 checked (typed) early beats
        if (R1_FALLBACK && d.word == RhythmRule.NOT_JUDGED) return word0108(r);
        if (r.afHeld0108) return word0108(r);      // 0.109.0 (X7b-1, EcgR16Analyzer.AF_NEEDS_BOTH_GATES): AF-like withdrawn, the 0.108.2 word      // 0.109.0 (X7-20): where R1 makes no call, the 0.108 word (main step 3; LabD whole pulls Regular -> Not judged)
        switch (d.step) {
            case 2: return new String[]{"AF-like pattern", "A pattern also seen with atrial fibrillation. This research screen cannot diagnose it: repeat the reading, and speak to a doctor if it keeps happening.", "var(--red)"};
            case 3:
                if (d.caption != null) return new String[]{RhythmRule.wordText(d.word), d.caption, d.colour};
                if (d.word == RhythmRule.INCONCLUSIVE) return new String[]{"Inconclusive", "The beat gaps were uneven and " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape. Movement or poor contact can cause both; so can early beats or an irregular rhythm. Hold still with steady contact and repeat. This is not a diagnosis.", "var(--amber)"};
                return new String[]{"Not judged", "Signal not clean enough: " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape. Hold still with steady contact and repeat.", null};
            case 5: case 6: return new String[]{RhythmRule.wordText(d.word), d.caption, d.colour};
            case 7: return (r.rhythm != null && r.rhythm.smooth)
                        ? new String[]{"Inconclusive", "The beat spacing was uneven but rose and fell smoothly, as it does with breathing in many healthy hearts. This is not a diagnosis; repeat the reading if unsure.", "var(--amber)"}
                        : new String[]{"Inconclusive", "The beat timing or the P waves were not clearly regular. Early beats, movement or poor contact can cause this. This is not a diagnosis.", "var(--amber)"};
            default: break;      // 4 and 8
        }
        if (d.word == RhythmRule.REGULAR && r.rhythm != null) return new String[]{"Regular", r.rhythm.intervals + " even beats in a row. Regular timing is not the same as a healthy heart: this screen reads beat timing only and cannot see rhythms that keep a steady beat, such as atrial flutter.", "var(--green)"};
        String why = r.rhythm != null && r.rhythm.reason != null && r.rhythm.reason.length() > 0 ? "Not enough clean beats in a row to judge." : "Not judged this time.";
        return new String[]{"Not judged", why, null};
    }

    // 0.148.0 J begin
    /** 0.148.0 (J, ECTOPY option 4): R1 step 5 ('Early beats', E >= 2 and not uneven) stands only when at least RhythmRule.EARLY_WORD_MIN of the flags were checked on the trace and typed
     *  (upper or lower chambers; 'not an early beat' and 'cannot tell' do not count). Otherwise the same rule is decided again with E = the checked count (the next steps: uneven,
     *  irregular, regular). Without a check (no strip: r.early148 null) the decision stands as before. ECTOPY: removes 3 of 5 wrong 'Early beats' words on H10-checked readings. */
    static RhythmRule.Decision earlyGate148(EcgR16Analyzer.Result r, RhythmRule.Decision d) {
        if (r == null || d == null || r.early148 == null || d.word != RhythmRule.EARLY_BEATS || d.step != 5 || r.early148.checked() >= RhythmRule.EARLY_WORD_MIN) return d;
        if (grade(r).letter == 'D' && poorFromShapes150(r)) return d;      // 0.150.0 E1: a grade-D reading that E1 checks (poorFromShapes150) is checked for its types only; its word stays as it was before E1 (no check there)
        int[] b = NnFilter.boundsFromTimes(r.rrMs, r.rrTimeS);
        RhythmRule.Timing t0 = r.timing != null ? r.timing : RhythmRule.timing(r.rrMs, r.rrBad, b), t = new RhythmRule.Timing();
        t.early = t0.early; t.earlyCount = r.early148.checked(); t.unevenCount = t0.unevenCount; t.unevenOf = t0.unevenOf; t.unevenShare = t0.unevenShare; t.uneven = t0.uneven;
        // was: return RhythmRule.decide(r.notHeart != null, r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong),      // 0.151.0 HRFIX (was)
        return RhythmRule.decide(r.notHeart != null || (r.hrGuard != null && r.afKept151 == null), r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong),      // 0.151.0 HRFIX
                r.afState == AfScreen.IRREGULAR || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR),
                r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.REGULAR, r.shapeBlocked, r.blockedUneven, r.intervals, t, EcgR16Analyzer.X11_R1D);
    }
    // 0.148.0 J end
    /** 0.109.0 (X7-20): stated rule, not per reading: R1 shows its word only where it makes a call; its 'Not judged' (shape gate without early beats, or no regular verdict) falls back to the 0.108 word. */
    static final boolean R1_FALLBACK = true;

    /** 0.109.0 (X7b-1): stated rule: when the not-heart gate or the shape gate blocks a reading, the 0.108.2 word is shown and never an R1 word (R1 step 3 called 'Early beats'
     *  on shape-blocked LAB no-heart pulls 1794750268, 1794751274, 1795349725 ...). false = R1 step 3 as registered. */
    static final boolean SHAPE_WORD_0108 = true;

    /** 0.109.0 (X7b-1): stated rule: R1 words only where the timing model judged the beats (REGULAR or IRREGULAR); where it could not (too few clean beats in a row, AF screen
     *  not run) the 0.108.2 word is shown (R1 step 5 called LabQ tone rig 1795384035 'Inconclusive', 0.108.2 'Not judged'). false = R1 steps 4-6 as registered. */
    static final boolean R1_NEEDS_TIMING = true;

    /** 0.109.0 (B3 patch, X3 M5): fine-detail card R height / S dip against the measured beat's PR baseline. OFF (X7b-2): M5 is not frozen in X3/registered.txt. */
    static final boolean DETAIL_PR_BASELINE = false;

    /** The 0.108.2 word: from the analyser's 0.108 detector pass (EcgR16Analyzer.GATE_ON_0108) when it ran, else the 0.108 rule on this result. */
    static String[] word0108(EcgR16Analyzer.Result r) {
        return r.word0108 != null && r.notHeart == null ? r.word0108 : rhythmTile0108(r);
    }

    /** 0.109.0 (X7-14): the analyser's decision, or the same registered rule on the stored arrays (readings analysed with < 10 intervals carry none). */
    static RhythmRule.Decision rhythmDecision(EcgR16Analyzer.Result r) {
        if (r.rhythmWord != null) return r.rhythmWord;
        int[] b = NnFilter.boundsFromTimes(r.rrMs, r.rrTimeS);
        RhythmRule.Timing t = r.timing != null ? r.timing : RhythmRule.timing(r.rrMs, r.rrBad, b);
        // was: return RhythmRule.decide(r.notHeart != null, r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong),      // 0.151.0 HRFIX (was)
        return RhythmRule.decide(r.notHeart != null || (r.hrGuard != null && r.afKept151 == null), r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong),      // 0.151.0 HRFIX
                r.afState == AfScreen.IRREGULAR || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR),
                r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.REGULAR, r.shapeBlocked, r.blockedUneven, r.intervals, t, EcgR16Analyzer.X11_R1D);
    }

    /** The 0.108 rhythm word (EcgR16Analyzer.USE_X11_RULES false). */
    static String[] rhythmTile0108(EcgR16Analyzer.Result r) {
        if (r.notHeart != null) return new String[]{"Not judged", r.notHeart, null};      // 0.80.0: test tones and beats too small to be a heart
        if (r.hrGuard != null) return r.afKept151 != null ? r.afKept151 : new String[]{"Not judged", r.hrGuard, "var(--amber)"};      // 0.151.0 HRFIX
        boolean irregular = r.afState == AfScreen.IRREGULAR || r.afState == AfScreen.AF_LIKE
                || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR);
        if (irregular) {
            boolean afl = r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong);
            return afl ? new String[]{"AF-like pattern", "A pattern also seen with atrial fibrillation. This research screen cannot diagnose it: repeat the reading, and speak to a doctor if it keeps happening.", "var(--red)"}
                    : (r.rhythm != null && r.rhythm.smooth)
                        ? new String[]{"Inconclusive", "The beat spacing was uneven but rose and fell smoothly, as it does with breathing in many healthy hearts. This is not a diagnosis; repeat the reading if unsure.", "var(--amber)"}
                        : new String[]{"Inconclusive", "The beat timing or the P waves were not clearly regular. Early beats, movement or poor contact can cause this. This is not a diagnosis.", "var(--amber)"};
        }
        if (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.REGULAR) {
            return new String[]{"Regular", r.rhythm.intervals + " even beats in a row. Regular timing is not the same as a healthy heart: this screen reads beat timing only and cannot see rhythms that keep a steady beat, such as atrial flutter.", "var(--green)"};
        }
        if (r.shapeBlocked && r.blockedUneven) return new String[]{"Inconclusive", "The beat gaps were uneven and " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape. Movement or poor contact can cause both; so can early beats or an irregular rhythm. Hold still with steady contact and repeat. This is not a diagnosis.", "var(--amber)"};   // 0.84.0 (426)
        if (r.shapeBlocked) return new String[]{"Not judged", "Signal not clean enough: " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape. Hold still with steady contact and repeat.", null};
        String why = r.rhythm != null && r.rhythm.reason != null && r.rhythm.reason.length() > 0 ? "Not enough clean beats in a row to judge." : "Not judged this time.";
        return new String[]{"Not judged", why, null};
    }

    static String reliabilityLine(Grade g, EcgR16Analyzer.Result r) {
        if (g.letter == 'D' && r.noiseFraction > 0.10) return "Grade D. The signal was there but too noisy: many heartbeats had a distorted shape.";
        switch (g.letter) {
            case 'A': return "Grade A. Most of the reading was clean, so the numbers are well supported.";
            case 'B': return "Grade B. Most of the reading was clean.";
            case 'C': return "Grade C. The beats we could measure look trustworthy, but there were not many of them.";
            default: return "Grade D. Too little of the reading was clean to rely on.";
        }
    }

    static String tachCaption(EcgR16Analyzer.Result r) {
        double med = median(cleanRr(r));
        int odd = 0;
        for (int i = 0; i < r.rrMs.length; i++) if (!r.rrBad[i] && (r.rrMs[i] > 1.7 * med || r.rrMs[i] < 0.6 * med)) odd++;
        String s = "Most gaps were close to " + String.format(Locale.US, "%.1f", med / 1000.0) + " seconds.";
        if (odd > 0) {
            s += " The amber markers at the edges are gaps about double or half the usual, most likely a beat the detector missed or doubled rather than a skipped heartbeat.";
        }
        return s;
    }


    // ------------------------------------------------------------------ research-only reading and explanations

    static String opinionCard(EcgOpinion.Result o) {
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">Research-only reading</div><span class=\"pill\">Not a diagnosis</span></div>");
        if (!o.summary.isEmpty()) b.append("<p class=\"lead\">").append(esc(o.summary)).append("</p>");
        for (EcgOpinion.Item it : o.items) {
            b.append("<div class=\"op\"><span class=\"dot l").append(it.level).append("\"></span><div><b>").append(esc(it.label))
                    .append("</b> <span class=\"mut\">").append(esc(it.value)).append("</span><p class=\"cap\">").append(esc(it.text)).append("</p></div></div>");
        }
        if (!o.ask.isEmpty()) {
            b.append("<h3>Worth knowing</h3><ul>");
            for (String a : o.ask) b.append("<li>").append(esc(a)).append("</li>");
            b.append("</ul>");
        }
        b.append("<p class=\"cap\">Green dot: inside the usual range. Amber: worth noting. Grey: could not be judged. "
                + "Every comparison is with published reference values for healthy adults and standard 12-lead limits, applied to a single lead from wrist to finger.</p></section>");
        return b.toString();
    }

    // 0.148.0 J begin
    /** FIX ROUND S1 (REVIEW148C SHOULD-1): the early beats checked and typed on this strip (ECTOPY), set once on r by every path that shows the rhythm word or the early-beat count
     *  (html, OnePage.from, DoctorPage.rhythmInput), so the report, the one-page PDF and the doctor page agree. Only on a heart reading of grade A-C (FIX ROUND F3, SMOKE148 issue 3). Never throws. */
    static void checkEarly148(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip strip) {
        // was: try { if (r != null && strip != null && r.early148 == null && r.timing != null && r.notHeart == null && grade(r).letter != 'D') r.early148 = EarlyType.check(strip.mv, r.rrMs, r.rrTimeS, r.timing.early, r.usableSeconds); }      // 0.150.0 E1 (was)
        // was: try { if (r != null && strip != null && r.early148 == null && r.timing != null && r.notHeart == null && (grade(r).letter != 'D' || poorFromShapes150(r))) r.early148 = EarlyType.check(strip.mv, r.rrMs, r.rrTimeS, r.timing.early, r.usableSeconds); }      // 0.150.0 E1: also on a grade-D reading made D only by odd-shaped beats      // 0.155.0 GUARDLATE (was)
        try { if (r != null && strip != null && r.early148 == null && r.timing != null && r.notHeart == null && (grade(r).letter != 'D' || poorFromShapes150(r))) { r.early148 = early155(r, strip); HrGuards.again155(r, strip.startUnix); } }      // 0.150.0 E1: also on a grade-D reading made D only by odd-shaped beats      // 0.155.0 GUARDLATE
        catch (Throwable t) { r.early148 = null; }
    }
    // 0.155.0 STRIPCLOCK begin
    /** Seconds the strip starts before the analysed beats (the research switch "from 12.8 s" leaves the start out of the analysis, not out of the strip); 0 without the switch. */
    static int stripOff155(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip s) { return r.settleDroppedS > 0 && s != null && s.mv != null && r.secondStates.length > 0 ? Math.max(0, s.mv.length / 500 - r.secondStates.length) : 0; }
    private static EarlyType.Result early155(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip strip) {
        int off = stripOff155(r, strip); double[] tS = r.rrTimeS; if (off > 0) { tS = tS.clone(); for (int i = 0; i < tS.length; i++) tS[i] += off; }
        EarlyType.Result e = EarlyType.check(strip.mv, r.rrMs, tS, r.timing.early, r.usableSeconds);
        if (off > 0 && e != null) for (EarlyType.Beat b : e.beats) b.tS -= off;      // back to the analyser's clock
        return e;
    }
    // 0.155.0 STRIPCLOCK end
    /** The early-beat count shown (tile, one-page row): the analyser's count less the beats ruled out on the trace. */
    static int earlyCount148(EcgR16Analyzer.Result r) { return r.early148 == null ? r.early : r.early - r.early148.notEarly; }
    /** The Early beats tile caption: the checked types in a few words. */
    static String earlyCaption148(EarlyType.Result e) {
        java.util.List<String> p = new java.util.ArrayList<>();
        if (e.upper > 0) p.add(e.upper + " likely upper chambers"); if (e.lower > 0) p.add(e.lower + " likely lower chambers");
        if (e.unclear > 0) p.add(e.unclear + " type unclear");      // 0.150.0 E2
        if (e.notEarly > 0) p.add(e.notEarly + " ruled out"); if (e.cannotTell > 0) p.add(e.cannotTell + " cannot tell");
        return "Checked on the trace: " + String.join(", ", p) + ".";
    }
    // 0.148.0 J end
    // 0.150.0 E1 begin
    /** 0.150.0 E1 (ALGOECT option 1): grade D only because of the odd-shape rule (noiseFraction > 0.10: more than 10 % of the beats correlate under 0.8 with their run's median beat,
     *  EcgR16Analyzer's bad-shape count), with enough clean seconds and beat gaps that the reading would grade C or better without that rule (grade(): usable seconds > 0, >= 10 intervals,
     *  clean share >= 0.30 or >= 25 clean seconds). Frequent early beats are odd-shaped beats themselves, so they made such a reading 'Poor' and switched the check off where there was most
     *  to type (ALGOECT: grade D in 20-52 % of readings with >= 10 % ectopy). ALGOECT what-if (EarlyType unchanged on grade-D readings): V Se +0.03 to +0.20 in all 6 halves, V +P equal or higher.
     *  EarlyType's own guards (an average beat of >= 8 regular beats, median correlation >= 0.6, neighbours >= 0.90) still decide 'cannot tell'. Pure. */
    static boolean poorFromShapes150(EcgR16Analyzer.Result r) {
        if (r == null || r.usableSeconds <= 0 || r.intervals < 10 || !(r.noiseFraction > 0.10)) return false;
        int total = Math.max(1, r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn);
        return r.usableSeconds / (double) total >= 0.30 || r.usableSeconds >= 25;
    }
    /** 0.150.0 E1: the sentence after the early-beat line on such a grade-D reading. */
    static final String EARLY_ON_D150 = " This reading was graded Poor because many beats had an odd shape (early beats have one, but so do movement and poor contact), so its beats were still checked on the trace; the count tile stays blank on a Poor reading.";
    // 0.150.0 E1 end
    // 0.150.0 R2 begin
    /** 0.150.0 R2 (ALGOAF option 3): a reading of under HOLD_S150 recorded seconds is asked for a 2-minute hold next time; a longer one only to be taken again. */
    static final int HOLD_S150 = 120;
    static final String KEEP_HOLDING150 = "No rhythm result this time. Take another reading and keep holding for 2 minutes, sitting still with your forearm on a table: longer, still readings give a result more often.";
    static final String TAKE_ANOTHER150 = "No rhythm result this time. Rest for a few minutes, then take another reading, sitting still with your forearm on a table.";
    /** 0.150.0 R2 (ALGOAF option 3): the plain prompt under an unclassified rhythm word (the word shown is Inconclusive or Not judged; never on a not-heart reading, whose caption says why).
     *  ALGOAF, reference beats through the app's classifier: 30 -> 60 s windows left AF unclassified 12.6 -> 6.9 % (afdb) and 12.2 -> 4.6 % (ltafdb); CinC records of 40-70 s 78.8 % AF-like vs
     *  69.5 % at 20-40 s. A longer hold does not fix a reading that fails for the person (afdb 120 s = 30 s, 69.8 vs 69.4 %), so a reading of 2 minutes or more is only asked to be taken
     *  again. Text and logic only: no analysis, threshold or acquisition change. "" = no prompt. Never throws. */
    static String keepHolding150(EcgR16Analyzer.Result r) {
        try {
            // was: if (r == null || r.notHeart != null) return "";      // 0.151.0 HRFIX (was)
            if (r == null || r.notHeart != null || r.hrGuard != null) return "";      // 0.151.0 HRFIX
            String w = rhythmTile(r)[0];
            if (!"Inconclusive".equals(w) && !"Not judged".equals(w)) return "";
            int secs = Math.max(r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn, r.usableSeconds);
            return secs < HOLD_S150 ? KEEP_HOLDING150 : TAKE_ANOTHER150;
        } catch (Throwable t) { return ""; }
    }
    // 0.150.0 R2 end
    static String why(String title, String... paras) {
        StringBuilder b = new StringBuilder("<details class=\"why\"><summary>").append(title).append("</summary><div class=\"wb\">");
        for (String p : paras) b.append("<p>").append(p).append("</p>");
        return b.append("</div></details>").toString();
    }

    static String explainSection(EcgR16Analyzer.Result r, Grade g, EcgOpinion.Result o) {
        double hr = reportHr(r);
        StringBuilder b = new StringBuilder("<section class=\"card\"><h2>What each box means</h2><p class=\"hint\">Tap a heading to open it.</p>");
        b.append(why("Reading quality (grade " + g.letter + ")",
                "The grade says how much of the recording could be trusted, not how healthy your heart is. It compares the seconds that were clean enough to measure with the seconds recorded, and counts heartbeats whose shape was distorted by movement or poor contact.",
                "A: at least 80% clean and under 3% distorted beats. B: 60% and 6%. C: 30% or 25 seconds. D: anything less, or too noisy to tell beats apart."));
        b.append(why("Heart rate" + (Double.isNaN(hr) ? "" : " (" + Math.round(hr) + " bpm)"),
                // was: "Counted from the gaps between R peaks, the tall spikes of each beat, in the clean stretches: 60,000 divided by the median gap (the middle one, so a single missed or extra beat does not move it). When the reading was too uneven to pick clean beats, the mean of every plausible gap is used instead.",      // 0.151.0 HRFIX (was)
                "Counted from the gaps between R peaks, the tall spikes of each beat, in the clean stretches: 60,000 divided by the median gap (the middle one, so a single missed or extra beat does not move it). When the reading was uneven, AF-like or inconclusive, the mean gap is used instead, without gaps that look like missed beats (two or three times the gaps around them).",      // 0.151.0 HRFIX
                // was: "The usual adult resting range is 60 to 100 beats a minute. Fit people are often in the 40s and 50s. Recent activity, caffeine, stress, heat, illness, dehydration and standing up all raise it. Compare with your own readings taken in the same way."));      // 0.150.0 T (was)
                "The usual adult resting range is 50 to 100 beats a minute (older texts say 60 to 100). Fit people are often in the 40s and 50s. Recent activity, caffeine, stress, heat, illness, dehydration and standing up all raise it. Compare with your own readings taken in the same way."));      // 0.150.0 T: P1-2
        b.append(why("HRV, RMSSD" + (!hrvShown(r) ? "" : " (" + Math.round(r.rmssd) + " ms)"),
                "Heart rate variability is how much the gap between beats changes from one beat to the next. RMSSD is the root mean square of those successive changes, in milliseconds. It mostly reflects the vagus nerve's calming influence, rising and falling with each breath.",
                // was: "Higher usually means more relaxed and better recovered; lower is expected with age, tiredness, poor sleep, alcohol, caffeine, illness, stress and shallow breathing. Healthy adults measured over 5 minutes average 42 ms (usual range 19 to 75 ms). Your recording is shorter and seated, and uneven beats or missed detections distort the number, so use it mainly to compare with your own readings.",      // 0.150.0 T (was)
                "Higher usually means more relaxed and better recovered; lower is expected with age, tiredness, poor sleep, alcohol, caffeine, illness, stress and shallow breathing. Across 15 studies of healthy adults measured over 5 minutes the study averages ran from 19 to 75 ms (overall 42 ms; Nunan 2010); men aged 45 to 54 lying down averaged about 23 ms (Voss 2015). Your recording is shorter and seated, and uneven beats or missed detections distort the number, so use it mainly to compare with your own readings.",      // 0.150.0 T: NORMSBODY N5 applied to the same claim in the report's HRV box
                "How it was calculated: gaps between clean beats, with any gap that touches an odd-shaped beat, differs by more than 32% from the median of its two neighbours on each side, belongs to an early beat and its pause, or starts or ends a clean stretch set aside first. Shown only on a regular rhythm (Regular or Early beats) and from at least 30 pairs of clean gaps over 30 s; SDNN and pNN50 need 60 gaps over 60 s."));
        b.append(why("Rhythm timing",
                "Whether the gaps between beats form a steady pattern. It uses a published screen (Dash et al. 2009) that looks at three things together: how much successive gaps differ (above 0.10 of the average gap), how unpredictable the pattern is (entropy above 0.70), and whether the ups and downs look random.",
                "Steady means none of the screen's AF-like signs were present. Irregular means the gaps were uneven, which early beats, mis-detected beats, movement or poor contact can all cause as well as an irregular rhythm. It looks only at timing, never at the shape of the beats."));
        b.append(why("Early beats",
                // was: "A beat that arrives clearly sooner than the pattern predicts, followed by a longer pause. Occasional early beats happen in most healthy people. This count comes from timing alone, so it cannot say where in the heart they start."));      // 0.148.0 J (was)
                // was: "A beat that arrives clearly sooner than the pattern predicts, followed by a longer pause. Occasional early beats happen in most healthy people. The count comes from timing; each one is then checked on the trace against your usual beat: a normal beat where one was due means 'not an early beat', a QRS like your usual one means 'likely from the upper chambers', a different QRS 'likely from the lower chambers', and a noisy stretch 'cannot tell'. One wrist lead can say 'likely', never for certain."));      // 0.148.0 J      // 0.150.0 E2 (was)
                "A beat that arrives clearly sooner than the pattern predicts, followed by a longer pause. Occasional early beats happen in most healthy people. The count comes from timing; each one is then checked on the trace against your usual beat: a normal beat where one was due means 'not an early beat', a QRS like your usual one with a shortened pause after it means 'likely from the upper chambers' (with a full pause, 'type unclear'), a different QRS 'likely from the lower chambers', and a noisy stretch 'cannot tell'. One wrist lead can say 'likely', never for certain."));      // 0.150.0 E2: 'upper' needs an incomplete pause
        // was: if (r.early148 != null && r.early148.flagged > 0 && r.notHeart == null && g != null && g.letter != 'D') b.append(why("Early beats on this reading", EarlyType.line(r.early148)));      // 0.148.0 J; FIX ROUND F3 (SMOKE148 issue 3): the section only on a heart / usable reading      // 0.150.0 E1 (was)
        if (r.early148 != null && r.early148.flagged > 0 && r.notHeart == null && g != null && (g.letter != 'D' || poorFromShapes150(r))) b.append(why("Early beats on this reading", EarlyType.line(r.early148) + (g.letter == 'D' ? EARLY_ON_D150 : "")));      // 0.150.0 E1: also on a grade-D reading made D only by odd-shaped beats, with one sentence why
        b.append(why("QT interval and corrected QT",
                "QT is the time from the start of the QRS (the main spike) to the end of the T wave, which is the heart's electrical recharging after each beat. It shortens as the heart speeds up, so it is corrected for rate. This report uses Fridericia's formula, QT divided by the cube root of the beat-to-beat gap in seconds, which holds up better than Bazett's at faster and slower rates.",
                "The start is found where the QRS begins (slope method). The end is found with the tangent method: a line along the steepest downslope of the T wave is extended to the baseline, and the end is taken 15 ms after that crossing, as published tangent methods do. From version 0.79.0 a 0.40 Hz first-order high-pass of the strap's input is undone on the averaged beat before measuring (start-up decays on skin and test tones on 22 and 23 Nov 2026 both give that corner; a known battery step is still owed as proof), and the as-recorded value is printed beside it. The Polar H10 figures that follow were measured as recorded. On 23 readings taken alongside a Polar H10 (13 to 23 Oct 2026), the same method on the same minutes gave a strap QT a median 12 ms longer (the middle half of readings 10 to 16 ms longer) while the shape of the QRS matched, so the difference is steady and does not change a trend. The two leads differ, so some difference is expected, and this is one person and one strap, not a validation. Versions before 18 Oct undid an assumed 1.5 Hz high-pass (QT about 30-40 ms longer; withdrawn), versions from 18 Oct to 0.78.0 undid nothing, and the 0.40 Hz correction reads about 10 ms longer than as recorded on the wrist, so compare QT values only within one of these three periods or use the as-recorded value. The range shown comes from 200 resamplings of the averaged beats.",
                "It needs about 40 clean beats, a T wave at least 8 times the noise, and a rate between 40 and 110 beats a minute, and it is withheld when the rhythm is uneven. It is experimental and has not been checked against a 12-lead ECG."));
        b.append(why("The average heartbeat, R wave height and T wave vs noise",
                "Every clean beat is laid on top of the others and averaged, which cancels random noise and leaves the typical beat. <b>P</b> is the top chambers contracting, <b>Q R S</b> the main pump, <b>T</b> the pump resetting.",
                // was: "R wave height is the size of the main spike. It changes with how you sit or lie, arm position, breathing, skin dryness and electrode contact, so a different value on another day is usually one of these and not a sign about your heart. The band's own contact check is not sensitive enough to tell which. T wave vs noise says how many times larger the T wave is than the leftover noise; QT is only measured above 8 times.",      // 0.147.0 S6 (was)
                "R wave height is the size of the main spike. It changes with how you sit or lie, arm position, breathing and skin, and on your readings it rises about 30 microvolts for each hour awake while the strap's contact reading stays flat, so that rise is not contact (the cause is not settled, probably posture). A different value on another day is usually one of these and not a sign about your heart. T wave vs noise says how many times larger the T wave is than the leftover noise; QT is only measured above 8 times.",      // 0.147.0 S6 / TN: hours awake, not contact; strap, not band
                "The width of the R wave and the span between the Q and S dips are shape measurements only. They are not the QRS duration clinicians quote, which depends on the filter and needs a 12-lead ECG to check."));
        b.append(why("Fine detail of the main spike (the wide-band view)",
                "The strap does not low-pass its stored ECG at 40 Hz: it records 500 samples a second and the noise and signal both extend towards 250 Hz. The standard view filters to 0.5&ndash;40 Hz to keep noise down. The detail view uses 0.5&ndash;150 Hz on the same averaged beat.",
                "A wider band does not help the rhythm check. The rhythm check uses beat timing, and in testing a wider band made the beat timing no sharper because it let in more noise than it added in steepness. Atrial fibrillation is judged from the timing of the beats and from the small waves before them, which sit between roughly 4 and 10 Hz, inside the standard band.",
                "What the detail view can show is the finer shape of the main spike: sharper points and deeper dips that the standard filter rounds off. It only works on an average of many clean beats; a single beat is too noisy at that bandwidth."));
        b.append(why("The charts",
                "<b>Ten seconds of your heartbeat</b>: the cleaned trace with each detected beat marked. <b>Time between beats</b>: each dot is one gap; an amber marker is a gap about double or half the usual, usually a missed or doubled detection. <b>Steadiness plot</b>: each dot compares one gap with the next; a tight cluster on the dashed line is a steady rhythm.",
                "<b>Heart rate across the reading</b>: the average in 12-second steps; rises and falls with breathing are normal. <b>Which seconds counted</b>: green seconds were measured, amber were settling or too short, grey were too weak, red lost contact."));
        b.append(why("How the numbers were produced",
                "The stored 500-per-second ECG is filtered between 0.67 and 40 Hz with no phase shift (zero-phase filtering, within the limit the AHA allows for linear digital filters) and a 50 Hz notch. Beats are found with a band-pass peak detector and checked for shape against the median beat. Beat gaps are cleaned before the rhythm screen and the variability numbers.",
                // was: "Everything is computed on the phone from the band's stored recording. Nothing is sent anywhere."));      // 0.147.0 TN (was)
                "Everything is computed on the phone from the strap's stored recording. Nothing is sent anywhere."));      // 0.147.0 TN
        b.append(otherFolds());      // 0.117.0 (B1)
        return b.append("</section>").append(lifestyleCard(r)).toString();
    }

    /** Research-only card: what published studies say moves each number (habits, lifestyle, medicines, reading conditions), with sources. */
    static String lifestyleCard(EcgR16Analyzer.Result r) {
        double hr = reportHr(r);
        String hrLead;
        if (Double.isNaN(hr)) hrLead = "No reliable heart rate came out of this recording, so the notes below are general.";
        // was: else if (hr < 60) hrLead = "Yours (" + Math.round(hr) + " bpm) is below the usual 60 to 100 range. That is common in people who train regularly and in people who are very relaxed.";      // 0.150.0 T (was)
        else if (hr < 50) hrLead = "Yours (" + Math.round(hr) + " bpm) is below the usual 50 to 100 range. That is common in people who train regularly and in people who are very relaxed.";      // 0.150.0 T: P1-2: the text branch at 50 (was 60)
        // was: else if (hr > 100) hrLead = "Yours (" + Math.round(hr) + " bpm) is above the usual 60 to 100 range. Recent activity, caffeine, stress, a recent meal, heat, fever or dehydration are the common reasons.";      // 0.150.0 T (was)
        else if (hr > 100) hrLead = "Yours (" + Math.round(hr) + " bpm) is above the usual 50 to 100 range. Recent activity, caffeine, stress, a recent meal, heat, fever or dehydration are the common reasons.";      // 0.150.0 T: P1-2
        // was: else hrLead = "Yours (" + Math.round(hr) + " bpm) is inside the usual 60 to 100 range.";      // 0.150.0 T (was)
        else hrLead = "Yours (" + Math.round(hr) + " bpm) is inside the usual 50 to 100 range.";      // 0.150.0 T: P1-2
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><h2>How habits and lifestyle can move these numbers</h2><span class=\"pill\">Research only</span></div>");
        b.append("<p class=\"hint\">Tap a heading to open it.</p>");
        b.append("<p>These are effects reported in published studies of groups of people. They show what tends to move each number, not why yours is what it is, and they are not advice to change anything. One reading is a snapshot: compare readings taken the same way, at the same time of day, seated, and a similar number of hours after eating. If a number worries you, or you take medicines, ask a clinician or pharmacist. This is not a diagnosis.</p>");
        b.append(why("Heart rate: what pushes it down or up",
                hrLead,
                "<b>Tends to lower it:</b> regular aerobic training, which raises the vagus nerve's calming influence on the heart (meta-analysis of 16 randomised trials, 623 adults), and being rested and relaxed.",
                "<b>Tends to raise it:</b> a recent meal (about 12 beats a minute for roughly 3 hours in one study), a short night (a 5-hour night raised heart rate during sleep in a randomised crossover study), alcohol (heavier drinking goes with a higher heart rate), caffeine, stress, heat, fever and dehydration."));
        b.append(why("HRV (RMSSD): what pushes it down or up",
                "RMSSD from one short reading moves a lot from day to day, so your own trend taken under the same conditions says more than a single value.",
                "<b>Tends to lower it:</b> alcohol (acute drinking lowers resting HRV in healthy people, and heavy long-term drinking goes with lower HRV; part of the link may simply be the faster heart rate), a short night (sleep deprivation lowered RMSSD in a meta-analysis of randomised trials), illness, stress and age.",
                "<b>Tends to raise it:</b> regular exercise training (RMSSD and other vagal measures improved in healthy adults in 16 randomised trials), and slow, relaxed breathing during the reading."));
        b.append(why("Rhythm timing: what is linked to irregular rhythms",
                "This screen only looks at the spacing of beats, and a short recording can miss a rhythm that comes and goes, so a steady result does not rule anything out.",
                "Published reviews of atrial fibrillation list these modifiable factors: obesity, physical inactivity, high blood pressure, sleep apnoea, diabetes, alcohol, smoking and, in some people, caffeine. In a survey of people with atrial fibrillation the triggers they reported most often were alcohol (35%), caffeine (28%), exercise (23%) and lack of sleep (21%). The 2023 US guideline found no general benefit from giving up caffeine, though it may help people who notice it sets off symptoms.",
                "Palpitations, dizziness, fainting or chest pain need medical advice whatever this report says."));
        b.append(why("QT and corrected QT: what moves them",
                "<b>Time of day and sleep:</b> in 24-hour recordings of healthy people the QT interval is longer during sleep, so compare readings from the same time of day.",
                "<b>Meals:</b> in a fed-versus-fasting study of healthy volunteers the corrected QT (Fridericia) was up to 8.2 ms shorter about 2 hours after breakfast while heart rate rose. Another study of 61 healthy people found no significant change at 2 hours, so the effect is small and not consistent. Compare readings at a similar time after eating.",
                "<b>Body chemistry:</b> low potassium, magnesium or calcium lengthen repolarisation and add to the effect of QT-prolonging medicines; diuretics are a listed risk factor.",
                "<b>Medicines:</b> many prescription and some over-the-counter medicines lengthen QT; crediblemeds.org keeps the reference list. Ask a pharmacist, and do not stop a prescribed medicine because of this report.",
                "<b>Method:</b> the heart-rate correction formula changes the corrected value, most of all at rates far from 60. Compare corrected QT only between readings that use the same formula."));
        b.append(why("QRS, PR and ST: what moves them",
                "Everyday habits do not move QRS width or PR interval by more than this device's own measurement error (typical errors found against a reference database: about 8 ms for QRS and 10 ms for PR). Age, body size, training and some medicines matter more.",
                "ST is a measurement only. In this app's own tests posture and arm position changed the beat height by up to 25% and ST by tens of microvolts, so compare ST only between readings taken in the same posture."));
        b.append(why("Getting a cleaner reading",
                "Muscle tension is the biggest controllable source of noise between beats. In this app's tests clenching the fist raised the high-frequency noise from about 38 to 78-114 microvolts, and a raised arm gave top-quality signal in only about 20% of the seconds.",
                "Sit, rest the forearm on a table, keep the hand and fingers relaxed, keep the arm down, and breathe normally. Talking and small movements of the legs left the noise unchanged in the same tests."));
        b.append(why("Sources",
                "Exercise training and HRV: meta-analysis of 16 randomised trials in 623 healthy adults, Cureus 2024. Sleep deprivation and HRV: Zhang et al., Frontiers in Neurology 2025. Sleep restriction, heart rate and HRV: Schlagintweit et al., Scientific Reports 2023. Alcohol and HRV: reviews in Pharmacology Biochemistry and Behavior 2019 and Alcohol Clinical and Experimental Research 2014; alcohol, heart rate and HRV in men, Heart.",
                "QT and food: Taubel et al., Journal of Clinical Pharmacology 2019, and the fed-versus-fasting study summarised in Applied Clinical Trials; Sokmen et al., Open Access Macedonian Journal of Medical Sciences 2019. QT by time of day: circadian variation and waking-hour dynamics of the QT interval in 24-hour Holter recordings of healthy subjects. QT risk factors: Drew et al., AHA/ACCF scientific statement, Journal of the American College of Cardiology 2010; CredibleMeds list of QT-prolonging drugs.",
                "Atrial fibrillation lifestyle factors: review, Lifestyle Changes in Atrial Fibrillation Management and Intervention, 2023; Groh et al., Heart Rhythm 2019 (patient-reported triggers); 2023 ACC/AHA/ACCP/HRS atrial fibrillation guideline. Reference ranges, formulas and limits used elsewhere in this report are named in their own sections."));
        return b.append("</section>").toString();
    }


    static int okBands(List<EcgIntervals.Band> bands) {
        int n = 0;
        if (bands != null) for (EcgIntervals.Band b : bands) if (b.res != null && b.res.status == EcgIntervals.Status.OK) n++;
        return n;
    }

    /** QT measured separately in heart-rate bands (only when the rate changed during the recording). */
    static String bandsCard(List<EcgIntervals.Band> bands) {
        if (okBands(bands) < 2) return "";
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">QT across heart rates</div><span class=\"pill\">Experimental</span></div>");
        b.append("<p>Your heart rate changed during this recording, so the beats were split by rate and each group was measured on its own.</p>");
        double minF = Double.MAX_VALUE, maxF = -Double.MAX_VALUE, minB = Double.MAX_VALUE, maxB = -Double.MAX_VALUE;
        int ok = 0;
        b.append("<div class=\"rows\">");
        for (int i = bands.size() - 1; i >= 0; i--) {                 // fastest first
            EcgIntervals.Band bd = bands.get(i);
            String lab = "about " + Math.round(bd.hr) + " bpm";
            StringBuilder val = new StringBuilder();
            if (bd.res.status == EcgIntervals.Status.OK) {
                double qtcB = bd.res.qtMs / Math.sqrt(bd.rrS);
                val.append(String.format(Locale.US, "QT %.0f ms, corrected %.0f ms, %d beats", bd.res.qtMs, bd.res.qtcFMs, bd.res.beatsUsed));
                minF = Math.min(minF, bd.res.qtcFMs); maxF = Math.max(maxF, bd.res.qtcFMs);
                minB = Math.min(minB, qtcB); maxB = Math.max(maxB, qtcB);
                ok++;
            } else {
                val.append("not measured (").append(bd.res.reason.isEmpty() ? bd.res.status.toString() : bd.res.reason).append(")");
            }
            b.append(row(lab, val.toString()));
        }
        b.append("</div>");
        if (ok >= 2) {
            b.append(String.format(Locale.US, "<p>QT gets shorter as the heart speeds up, so it is corrected for rate. The corrected values differ by <b>%.0f ms</b> across these bands (Fridericia). "
                    + "Bazett's older formula would differ by %.0f ms. Smaller means the correction is working for your heart at these rates.</p>", maxF - minF, maxB - minB));
        } else {
            b.append("<p class=\"cap\">Fewer than two bands had enough clean beats to compare.</p>");
        }
        b.append("<p class=\"cap\">Single lead from wrist to finger, not checked against a 12-lead ECG. Not a diagnosis.</p></section>");
        return b.toString();
    }


    // ------------------------------------------------------------------ fine detail (wide band) view

    /** Zoomed QRS: the standard 0.5-40 Hz average beat against the same beats at 0.5-150 Hz. Null-safe. */
    static String detailCard(EcgIntervals.Result q) {
        if (q == null || q.avg == null || q.avgWide == null || q.beatsUsed < 30) return "";
        double[] a = q.avg, w = q.avgWide;
        final int H = 200, r = EcgIntervals.PRE;
        final double t0 = -80, t1 = 110;
        int i0 = r + (int) (t0 * EcgIntervals.FS / 1000.0), i1 = r + (int) (t1 * EcgIntervals.FS / 1000.0);
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int i = i0; i <= i1; i++) { lo = Math.min(lo, Math.min(a[i], w[i])); hi = Math.max(hi, Math.max(a[i], w[i])); }
        double pad = 0.08 * (hi - lo);
        lo -= pad; hi += pad;
        final double top = 14, bottom = H - 34;
        StringBuilder b = new StringBuilder("<section class=\"card\"><h2>Fine detail of the main spike</h2><p class=\"hint\">The same beats at two bandwidths, zoomed in.</p>");
        b.append(svgOpen(H, "The main spike of the average beat at two bandwidths, 40 hertz and 150 hertz"));
        for (int ms = -60; ms <= 100; ms += 40) {
            double x = (ms - t0) / (t1 - t0) * W;
            b.append(line(x, top, x, bottom, "gl")).append(text(x, H - 16, String.valueOf(ms), "axis", "middle"));
        }
        b.append(text(W / 2.0, H - 2, "milliseconds from the R peak", "axis", "middle"));
        double yz = bottom - (0 - lo) / (hi - lo) * (bottom - top);
        if (yz > top && yz < bottom) b.append(line(0, yz, W, yz, "gl"));
        for (int pass = 0; pass < 2; pass++) {
            double[] d = pass == 0 ? a : w;
            StringBuilder pts = new StringBuilder();
            for (int i = i0; i <= i1; i++) {
                double ms = (i - r) * 1000.0 / EcgIntervals.FS;
                pts.append(f((ms - t0) / (t1 - t0) * W)).append(',').append(f(bottom - (d[i] - lo) / (hi - lo) * (bottom - top))).append(' ');
            }
            b.append("<polyline points=\"").append(pts).append("\" class=\"").append(pass == 0 ? "trace thick" : "trace thin2").append("\"></polyline>");
        }
        b.append("</svg><div class=\"legend\"><span><i class=\"sw g\"></i>Standard, 0.5&ndash;40 Hz</span><span><i class=\"sw w\"></i>Detail, 0.5&ndash;150 Hz</span></div>");
        // 0.109.0 (B3, X3 M5): R height and S dip against the PR baseline of the measured beat (EcgIntervals.Result.detail*: median of QRS onset -40..-10 ms), not median(R-200..R-120 ms),
        // which sits on the P wave (LabD exact skin sims, R within 5 %: old card 0 of 38, standard -68 uV / detail -52 uV; new 38 of 38). The old formula stays as the fallback.
        final boolean m5 = DETAIL_PR_BASELINE;      // 0.109.0 (X7b-2): OFF, X3 M5 not frozen in X3/registered.txt
        double rS = m5 && !Double.isNaN(q.detailRStdUv) ? q.detailRStdUv : peak(a, r - 12, r + 12, true) - median(a, r - 100, r - 60);
        double rD = m5 && !Double.isNaN(q.detailRWideUv) ? q.detailRWideUv : peak(w, r - 12, r + 12, true) - median(w, r - 100, r - 60);
        double sS = m5 && !Double.isNaN(q.detailSStdUv) ? q.detailSStdUv : median(a, r - 100, r - 60) - peak(a, r + 3, r + 40, false);
        double sD = m5 && !Double.isNaN(q.detailSWideUv) ? q.detailSWideUv : median(w, r - 100, r - 60) - peak(w, r + 3, r + 40, false);
        b.append("<div class=\"rows\">")
                .append(row("R wave height", String.format(Locale.US, "%.0f &micro;V standard, %.0f &micro;V detail", rS, rD)))
                .append(row("S dip depth", String.format(Locale.US, "%.0f &micro;V standard, %.0f &micro;V detail", sS, sD)))
                .append("</div>");
        b.append("<p class=\"cap\">The strap records 500 samples a second with no 40 Hz cut-off, so a wider view is possible. Averaging ")
                .append(q.beatsUsed).append(" beats removes most of the noise, which is why detail above 40 Hz shows here but not in a single beat. "
                        + "Sharper or deeper points on the detail trace are real signal that the standard view smooths away. "
                        + (EcgIntervals.HF_COMP ? "The strap's gain above 40 Hz falls (0.90 at 70 Hz, 0.77 at 110 Hz, measured with test tones on 23 Nov), and the detail trace is corrected for that up to 100 Hz; the effect on the spike height is about 1 %. " : "The correction for the strap's roll-off above 40 Hz is switched off. ")
                        + "This is a morphology view: it does not change the heart rate, "
                        + "the rhythm timing or any other number, because a wider band did not make beat timing more precise in testing. Not a diagnosis.</p></section>");
        return b.toString();
    }

    static double peak(double[] a, int from, int to, boolean max) {
        double v = max ? -Double.MAX_VALUE : Double.MAX_VALUE;
        for (int i = Math.max(0, from); i <= to && i < a.length; i++) v = max ? Math.max(v, a[i]) : Math.min(v, a[i]);
        return v;
    }

    static double median(double[] a, int from, int to) {
        double[] c = Arrays.copyOfRange(a, Math.max(0, from), Math.min(a.length, to));
        Arrays.sort(c);
        return c.length == 0 ? 0 : c[c.length / 2];
    }

    // ------------------------------------------------------------------ QT card

    /** The QT as recorded, before the strap's apparent high-pass is undone, so the correction is never hidden. */
    static String asRecordedSentence(EcgIntervals.Result q) {
        if (EcgIntervals.STRAP_HP_FC_HZ <= 0 || Double.isNaN(q.qtAsRecordedMs)) return "";
        return String.format(Locale.US, "This headline undoes a %.3f Hz strap high-pass (%s). As recorded, with nothing undone, as builds before 0.79.0 measured it, it reads <b>%.0f ms</b>.", EcgIntervals.STRAP_HP_FC_HZ, esc(EcgIntervals.scenarioName(EcgIntervals.STRAP_HP_FC_HZ)), q.qtAsRecordedMs);
    }

    /** 0.83.0: this reading's own start-up decay, when it could be measured (decode log 423.2, 425). */
    static String startupNote(EcgR16Analyzer.Result r) {
        if (r == null || Double.isNaN(r.startTauS)) return "";
        double fc = 1.0 / (2 * Math.PI * r.startTauS);
        return String.format(Locale.US, "<section class=\"card\"><div class=\"k\">This reading's own low-frequency corner</div><p class=\"hint\">At the start of this reading the trace settled from a step of %,.0f counts with a time constant of <b>%.2f s</b>, which is a high-pass corner of <b>%.2f Hz</b>. "
                + "Step decays measured on 24 Nov 2026 with no phone in the circuit put the strap's own corner at 0.40 Hz (0.38 to 0.42 Hz), and 282 start-ups agree, so a value far from 0.40 here points to a disturbed start-up (movement, a contact still settling), not to a different corner. Measured only when the start-up stays inside the amplifier's range. Experimental.</p></section>", Math.abs(r.startStepCounts), r.startTauS, fc);
    }

    /** 0.79.0: the same averaged beat measured under every candidate strap high-pass model (EcgIntervals.SCEN_FC). Empty when there is no table. */
    static String scenarioCard(EcgIntervals.Result q) {
        if (q == null || q.scen == null || q.scen.length == 0 || q.avg == null) return "";
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">Strap filter scenarios</div><span class=\"pill\">Experimental</span></div>");
        b.append("<p class=\"hint\">The same averaged beat, measured as if the strap had each of these high-pass filters and it were undone. The strap's own input pole near 0.40 Hz is the best-supported model and the default; each copy of the app keeps its own strap's corner (strap A measured 0.393 Hz; B and C stay 0.40 until their cell steps). It is not yet proven with a known step. The R column is the standard 40 Hz beat in every row.</p><div class=\"rows\">");
        for (double[] s : q.scen) {
            boolean head = Math.abs(s[0] - q.headlineFcHz) < 1e-6;
            String v = Double.isNaN(s[1])
                    ? String.format(Locale.US, "QT not measurable &middot; T %.0f &micro;V &middot; ST %+.0f &micro;V", s[3], s[4])
                    : String.format(Locale.US, "QT %.0f ms &middot; QTcF %.0f &middot; T %.0f &micro;V &middot; ST %+.0f &micro;V &middot; R %.0f &micro;V", s[1], s[2], s[3], s[4], s[5]);
            if (Double.isNaN(s[3])) v = "No T wave found";
            else if (!Double.isNaN(s[1]) && !Double.isNaN(q.qtAsRecordedMs) && Math.abs(s[1] - q.qtAsRecordedMs) > 80)
                v = String.format(Locale.US, "QT not reliable under this model (%.0f ms: the T wave end moved) &middot; T %.0f &micro;V &middot; ST %+.0f &micro;V", s[1], s[3], s[4]);
            b.append(row(esc(EcgIntervals.scenarioName(s[0])) + (head ? " <b>(headline)</b>" : ""), v));
        }
        b.append("</div><p class=\"cap\">Evidence for 0.40 Hz: the strap's own start-ups on skin decay as one exponential of 0.39 to 0.41 s (282 start-ups), the tone rig's start-up decay (0.44 to 0.45 s), and the tone curve (one pole near 0.40 Hz that moved with a series resistor exactly as the amplitude did). "
                + "Against: the Polar H10 comparison (strap QT already longer as recorded; the leads differ) and slower decays of 2 to 9 s after overload. The sister chips' own high-pass would be 0.27 to 0.50 Hz with a 1 &micro;F capacitor. "
                // was: + "Step decays with no phone in the path (24 Nov 2026) gave 0.38 to 0.42 Hz for the strap's own corner. A first direct check of the amplitude scale (24 Nov 2026: a DC meter and the strap on the same slow voltage) gave 0.055 &micro;V per count (0.048 to 0.063). This app uses the strap firmware's own 0.06358, at the top of that range, so microvolt figures may read up to a third too large until a repeat at a higher level narrows it; times and shapes are not affected. Change the headline under Settings &rsaquo; Your numbers &rsaquo; ECG strap model. From 0.102.0 the waves-and-segments table undoes the same corner (QT, ST and the T amplitude move with it most; R height, P amplitude and PR move less; the rhythm cards are as recorded; a report saved by an earlier build keeps its own table). Not a diagnosis.</p></section>");      // 0.147.0 T8 (was)
                + "Step decays with no phone in the path (24 Nov 2026) gave 0.38 to 0.42 Hz for the strap's own corner. A first direct check of the amplitude scale (24 Nov 2026: a DC meter and the strap on the same slow voltage) gave 0.055 &micro;V per count (0.048 to 0.063). That was a small swing. Held runs on 5 Dec measured 0.0636 (95 % 0.059 to 0.066), which matches the strap firmware's own 0.06358 this app uses, so microvolt figures are nominal to about 5 % until the known-voltage check; times and shapes are not affected. Change the headline under Settings &rsaquo; Your numbers &rsaquo; ECG strap model. From 0.102.0 the waves-and-segments table undoes the same corner (QT, ST and the T amplitude move with it most; R height, P amplitude and PR move less; the rhythm cards are as recorded; a report saved by an earlier build keeps its own table). Not a diagnosis.</p></section>");      // 0.147.0 T8: one statement with the 5 Dec held runs
        return b.toString();
    }

    static String qtCard(EcgIntervals.Result q, List<EcgIntervals.Band> bands) {
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">QT interval</div><span class=\"pill\">Experimental</span></div>");
        boolean veto = false;
        try { veto = qtVetoed(q); } catch (Throwable ignored) { }
        if (veto) {      // 0.107.0 (decode log 568.2): the averaged-beat table did not accept this QT, so the headline does not show it as a number
            // was: b.append("<div class=\"big\">QT not reliable</div><p class=\"cap\" style=\"margin-top:4px\">about ").append(Math.round(q.qtMs)).append(" ms on the average beat")      // 0.151.0 QTRULE (was)
            b.append("<div class=\"big\">QT not reliable</div><p class=\"cap\" style=\"margin-top:4px\">").append(HrGuards.noNumber(q) ? "" : "about " + Math.round(q.qtMs) + " ms on the average beat")      // 0.151.0 QTRULE
                    // was: .append(Double.isNaN(q.ciLoMs) ? "" : String.format(Locale.US, " (95%% range %.0f&ndash;%.0f ms)", q.ciLoMs, q.ciHiMs)).append("</p>")      // 0.151.0 QTRULE (was)
                    .append(HrGuards.noNumber(q) || Double.isNaN(q.ciLoMs) ? "" : String.format(Locale.US, " (95%% range %.0f&ndash;%.0f ms)", q.ciLoMs, q.ciHiMs)).append("</p>")      // 0.151.0 QTRULE
                    .append("<p>The waves-and-segments table (Research) did not accept this QT: ").append(qtVetoWhy(q.seg))
                    // was: .append(". The corrected QT is not shown either. Measure again sitting still with a steady hold.</p>")      // 0.151.0 QTRULE (was)
                    .append(". The corrected QT is not shown either. It ").append(SafeWords151.QT_MISSING).append(" ").append(SafeWords151.QT_ADVICE).append("</p>")      // 0.151.0 QTRULE
                    .append("<p class=\"cap\">Single lead from wrist to finger and not checked against a 12-lead ECG. Not a diagnosis.</p>");
        } else if (q != null && q.status == EcgIntervals.Status.OK) {
            b.append("<div class=\"big\">").append(String.format(Locale.US, "%.0f", q.qtMs)).append(" <small>ms</small></div><p>This reading: 95% range ")
                    .append(String.format(Locale.US, "%.0f&ndash;%.0f", q.ciLoMs, q.ciHiMs)).append(" ms (beat sampling only). Corrected for heart rate (Fridericia): <b>")
                    .append(String.format(Locale.US, "%.0f", q.qtcFMs)).append(" ms</b>, from ").append(q.beatsUsed)
                    .append(" averaged beats. ").append(asRecordedSentence(q)).append("</p>");
            String few = ReadingRules.fewBeatsNote(q.beatsUsed), btw = ReadingRules.betweenReadings();
            if (!few.isEmpty()) b.append("<p class=\"cap\"><b>").append(esc(few)).append("</b></p>");
            // was: if (!btw.isEmpty()) b.append("<p class=\"cap\">").append(esc(btw)).append("</p>");      // 0.151.0 QTNOTE (was)
            if (!btw.isEmpty()) b.append("<p class=\"cap\">").append(esc(btw)).append(" ").append(SafeWords151.QT_NOTE).append("</p>");      // 0.151.0 QTNOTE
            b.append("<p class=\"cap\">Single lead from wrist to finger and not checked against a 12-lead ECG. Smartwatch QT studies differ from a 12-lead by up to about 60 ms. Not a diagnosis.</p>");
        } else {
            String why = q == null ? "It needs about 40 clean beats and a clear T wave."
                    : "It needs about 40 clean beats and a clear T wave. " + esc(q.reason.isEmpty() ? "" : "This time: " + q.reason + ".");
            boolean banded = okBands(bands) >= 2;
            // was: b.append("<div class=\"big\">").append(banded ? "See the heart-rate bands below" : "Not measured this time").append("</div><p>").append(why)      // 0.151.0 QTRULE (was)
            b.append("<div class=\"big\">").append(banded ? "See the heart-rate bands below" : "Not measured this time").append("</div><p>").append(banded ? "" : "It " + SafeWords151.QT_MISSING + " " + SafeWords151.QT_ADVICE + " ").append(why)      // 0.151.0 QTRULE
                    .append(banded ? " Your heart rate changed during the recording, so one average would blur the T wave. It was measured in separate heart-rate bands instead."
                            : (bands != null && !bands.isEmpty() ? " Your heart rate changed during the recording and the beats were measured in separate rate bands, but the T wave was too small or too noisy in each band to place its end. A small T wave is normal soon after exercise. Measure again at rest." : ""))
                    .append(!banded && q != null && q.avg != null ? " A preview is shown on the average heartbeat below." : "").append("</p>");
        }
        return b.append("</section>").toString();
    }

    // ------------------------------------------------------------------ charts

    static final int W = 342;

    static String svgOpen(int h, String label) {
        return "<svg viewBox=\"0 0 " + W + " " + h + "\" role=\"img\" aria-label=\"" + esc(label) + "\" preserveAspectRatio=\"xMidYMid meet\">";
    }

    static String f(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0";
        String s = String.format(Locale.US, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    static String line(double x1, double y1, double x2, double y2, String cls) {
        return "<line x1=\"" + f(x1) + "\" y1=\"" + f(y1) + "\" x2=\"" + f(x2) + "\" y2=\"" + f(y2) + "\" class=\"" + cls + "\"></line>";
    }

    static String text(double x, double y, String s, String cls, String anchor) {
        return "<text x=\"" + f(x) + "\" y=\"" + f(y) + "\" class=\"" + cls + "\" text-anchor=\"" + anchor + "\">" + s + "</text>";
    }

    static String dot(double x, double y, double rad, String cls) {
        return "<circle cx=\"" + f(x) + "\" cy=\"" + f(y) + "\" r=\"" + f(rad) + "\" class=\"" + cls + "\"></circle>";
    }

    /** 10 s of the cleaned trace with beat markers; null if there is no clean 10 s. */
    static String traceChart(EcgR16Analyzer.Strip s, boolean inverted) {
        if (s == null || s.mv.length < 10 * EcgR16Analyzer.FS) return null;
        final int fs = EcgR16Analyzer.FS, win = 10 * fs;
        int best = -1, bestBeats = -1;
        for (int st = 0; st + win <= s.mv.length; st += fs) {
            boolean ok = true;
            for (int i = st; i < st + win; i += 5) {
                if (Double.isNaN(s.mv[i]) || s.quality[i] != 3) { ok = false; break; }
            }
            if (!ok) continue;
            int nb = 0;
            for (int bi : s.beats) if (bi >= st && bi < st + win) nb++;
            if (nb > bestBeats) { bestBeats = nb; best = st; }
        }
        if (best < 0) return null;
        double[] w = Arrays.copyOfRange(s.mv, best, best + win);
        if (inverted) for (int i = 0; i < w.length; i++) w[i] = -w[i];          // the recording came in upside down: draw it the usual way up
        double[] sorted = w.clone();
        Arrays.sort(sorted);
        double lo = Math.min(sorted[(int) (0.005 * win)], -0.3) * 1.15;
        double hi = Math.max(0.5, Math.min(sorted[win - 1], 2.0)) * 1.15;
        final int H = 170, L = 46;          // L = left margin for the mV labels
        final double pw = W - L - 2;
        StringBuilder b = new StringBuilder(svgOpen(H, "Ten seconds of the ECG trace with each heartbeat marked"));
        for (double mv = Math.ceil(lo * 2) / 2; mv <= hi; mv += 0.5) {
            double y = H - 26 - (mv - lo) / (hi - lo) * (H - 40);
            b.append(line(L, y, W, y, "gl")).append(text(L - 4, y + 3, mv == 0 ? "0 mV" : String.format(Locale.US, "%.1f mV", mv), "axis", "end"));
        }
        StringBuilder pts = new StringBuilder();
        int step = 4;
        for (int i = 0; i + step <= win; i += step) {
            double pick = w[i];
            for (int k = i; k < i + step; k++) if (Math.abs(w[k]) > Math.abs(pick)) pick = w[k];
            double y = H - 26 - (Math.min(Math.max(pick, lo), hi) - lo) / (hi - lo) * (H - 40);
            pts.append(f(L + i / (double) win * pw)).append(',').append(f(y)).append(' ');
        }
        b.append("<polyline points=\"").append(pts).append("\" class=\"trace\"></polyline>");
        for (int bi : s.beats) {
            if (bi < best || bi >= best + win) continue;
            double x = L + (bi - best) / (double) win * pw;
            b.append("<polygon points=\"").append(f(x - 4)).append(",4 ").append(f(x + 4)).append(",4 ").append(f(x)).append(",12\" class=\"mark\"></polygon>");
        }
        b.append(text(L, H - 8, "0 s", "axis", "start")).append(text(L + pw / 2.0, H - 8, "5 s", "axis", "middle")).append(text(W - 2, H - 8, "10 s", "axis", "end"));
        return b.append("</svg>").toString();
    }

    /** The averaged beat with P, Q, R, S, T labels and the QT bracket. */
    static String avgChart(EcgIntervals.Result q) {
        double[] a = q.avg;
        final int H = 250, n = a.length;
        double t0 = -EcgIntervals.PRE * 1000.0 / EcgIntervals.FS, t1 = EcgIntervals.POST * 1000.0 / EcgIntervals.FS;
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double v : a) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        lo -= 90; hi += 40;
        StringBuilder b = new StringBuilder(svgOpen(H, "The average heartbeat with the P, Q, R, S and T waves labelled and the QT interval marked"));
        final double top = 24, bottom = H - 78;
        for (int ms = -400; ms <= 600; ms += 200) {
            double x = (ms - t0) / (t1 - t0) * W;
            b.append(line(x, top, x, bottom + 52, "gl")).append(text(Math.min(Math.max(x, 10), W - 10), H - 14, String.valueOf(ms), "axis", "middle"));
        }
        b.append(text(W / 2.0, H - 1, "milliseconds from the R peak", "axis", "middle"));
        StringBuilder pts = new StringBuilder();
        for (int i = 0; i < n; i++) {
            double ms = (i - EcgIntervals.PRE) * 1000.0 / EcgIntervals.FS;
            double x = (ms - t0) / (t1 - t0) * W;
            double y = bottom - (a[i] - lo) / (hi - lo) * (bottom - top);
            pts.append(f(x)).append(',').append(f(y)).append(' ');
        }
        b.append("<polyline points=\"").append(pts).append("\" class=\"trace thick\"></polyline>");
        // was: if (!Double.isNaN(q.qtMs)) {      // 0.151.0 QTRULE (was)
        if (!Double.isNaN(q.qtMs) && !HrGuards.noNumber(q)) {      // 0.151.0 QTRULE
            double xq = (q.qrsOnsetMs - t0) / (t1 - t0) * W, xt = (q.tEndMs - t0) / (t1 - t0) * W, yb = bottom + 30;
            b.append(line(xq, yb, xt, yb, "qt")).append(line(xq, yb - 6, xq, yb + 6, "qt")).append(line(xt, yb - 6, xt, yb + 6, "qt"));
            String lab = q.status == EcgIntervals.Status.OK ? (qtVetoed(q) ? "QT not reliable, about " : "QT about ") : "QT preview about ";      // 0.107.0: same gate as the tile
            b.append(text((xq + xt) / 2, yb - 9, lab + Math.round(q.qtMs) + " ms", "qtlab", "middle"));
        }
        int r = EcgIntervals.PRE;
        b.append(waveLabel("P", a, r - 85, r - 40, true, lo, hi, t0, t1, top, bottom, -9));
        b.append(waveLabel("Q", a, r - 45, r - 6, false, lo, hi, t0, t1, top, bottom, 15));
        b.append(waveLabel("R", a, r - 10, r + 10, true, lo, hi, t0, t1, top, bottom, -8));
        b.append(waveLabel("S", a, r + 4, r + 30, false, lo, hi, t0, t1, top, bottom, 15));
        b.append(waveLabel("T", a, r + 75, r + 225, true, lo, hi, t0, t1, top, bottom, -10));
        return b.append("</svg>").toString();
    }

    static String waveLabel(String lab, double[] a, int from, int to, boolean max, double lo, double hi, double t0, double t1,
                            double top, double bottom, double dy) {
        int k = from;
        for (int i = from; i <= to && i < a.length; i++) if (max ? a[i] > a[k] : a[i] < a[k]) k = i;
        double ms = (k - EcgIntervals.PRE) * 1000.0 / EcgIntervals.FS;
        double x = (ms - t0) / (t1 - t0) * W, y = bottom - (a[k] - lo) / (hi - lo) * (bottom - top);
        return text(x, y + dy, lab, "wave", "middle");
    }



    // ------------------------------------------------------------------ complete parameter table (0.7.1)

    private static String f0(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.US, "%.0f", v); }
    private static String sgn(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.US, "%+.0f", v); }

    private static String prow(String name, String value, String basis) {
        return row(name, value + (basis.isEmpty() ? "" : "<br><small>" + basis + "</small>"));
    }

    /** {mean RR ms, SDNN ms, pNN50 %, lowest HR, highest HR, count} from the cleaned R-R series, or null. */
    static double[] rrStats(EcgR16Analyzer.Result r) {
        if (r == null || r.rrMs == null) return null;
        if (EcgR16Analyzer.USE_X11_RULES) {      // 0.109.0 (X7-13, X11 H1 registered): SDNN, pNN50, min / max HR from the same NN set as RMSSD (B1: no 'below 20' guard, it cost TEST 275 -> 263 / 296)
            NnFilter.Stats st = r.nn != null ? r.nn : NnFilter.compute(r.rrMs, r.rrBad, NnFilter.boundsFromTimes(r.rrMs, r.rrTimeS),
                    r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong), EcgR16Analyzer.X11_H1B);
            if (st.kept < NnFilter.SDNN_MIN) return null;
            return new double[]{st.meanRrMs, st.sdnn, st.pnn50, st.minHr, st.maxHr, st.kept};
        }
        java.util.ArrayList<Double> v = new java.util.ArrayList<>();
        java.util.ArrayList<Boolean> consecutive = new java.util.ArrayList<>();
        boolean prevGood = false;
        for (int i = 0; i < r.rrMs.length; i++) {
            boolean good = !(r.rrBad != null && i < r.rrBad.length && r.rrBad[i]) && r.rrMs[i] > 300 && r.rrMs[i] < 2000;
            if (good) { v.add(r.rrMs[i]); consecutive.add(prevGood); }
            prevGood = good;
        }
        if (v.size() < 20) return null;
        double m = 0, lo = 1e9, hi = 0;
        for (double x : v) { m += x; lo = Math.min(lo, x); hi = Math.max(hi, x); }
        m /= v.size();
        double sq = 0;
        for (double x : v) sq += (x - m) * (x - m);
        int pairs = 0, over = 0;
        for (int i = 1; i < v.size(); i++) if (consecutive.get(i)) { pairs++; if (Math.abs(v.get(i) - v.get(i - 1)) > 50) over++; }
        return new double[]{m, Math.sqrt(sq / (v.size() - 1)), pairs == 0 ? Double.NaN : 100.0 * over / pairs, 60000.0 / hi, 60000.0 / lo, v.size()};
    }

    static String parameterTable(EcgR16Analyzer.Result res) {
        if (res == null || res.qt == null || res.qt.seg == null || !res.qt.seg.valid || res.qt.beatsUsed < 25) return "";
        EcgSegments.Result s = res.qt.seg;
        String no = "not reliable on this recording";
        // was: String qtBasis = "checked against 104 annotated ECGs: typical error 12 ms";      // 0.149.0 Q (was)
        String qtBasis = "checked against 104 annotated ECGs: median error about 11 ms, about 1 in 10 readings more than 50 ms off";      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)
        StringBuilder b = new StringBuilder("<section class=\"card\"><h2>Complete ECG parameter table</h2><p class=\"hint\">Every standard single-lead parameter, what this reading gave, and how far it can be trusted. "
                + "&ldquo;Not checked&rdquo; means measured but never compared with a reference. Research only.</p>");
        b.append("<p class=\"hint\"><b>Waves</b></p>");
        b.append(prow("P wave", s.pPresent ? String.format(Locale.US, "%s &micro;V (%s)", sgn(s.pAmpUv), s.pAmpUv >= 0 ? "upright" : "inverted") : "not clear",
                "presence and height only; start and end are approximate, duration is not reported (error 26 ms). " + P_LEAD_TIP));
        b.append(prow("Q wave depth", f0(Math.abs(s.qUv)) + " &micro;V", "not checked"));
        // was: b.append(prow("R wave height", f0(s.rUv) + " &micro;V", "not checked; depends on the lead and on contact. A wrist lead reads about 0.4 of the chest-lead R wave (middle half 0.3-0.5 in 51 healthy adults), and in one person it rose by about 30 microvolts for every hour since waking"));      // 0.147.0 S6 (was)
        b.append(prow("R wave height", f0(s.rUv) + " &micro;V", "not checked; depends on the lead and posture. A wrist lead reads about 0.4 of the chest-lead R wave (middle half 0.3-0.5 in 51 healthy adults); on your readings it rises about 30 microvolts for every hour awake while the contact reading stays flat (probably posture, not contact)"));      // 0.147.0 S6
        b.append(prow("S wave depth", f0(Math.abs(s.sUv)) + " &micro;V", "not checked"));
        b.append(prow("T wave", Double.isNaN(s.tAmpUv) ? no : String.format(Locale.US, "%s &micro;V (%s), %.0f%% of raw R", sgn(s.tAmpUv), s.tAmpUv >= 0 ? "upright" : "inverted", 100.0 * Math.abs(s.tOverR)),
                "height not checked; peak time checked: typical error 8 ms. The share uses this reading's R as measured, not moved for the time of day: R rises through the day and T does not follow it, so the share is lower later in the day"));      // 0.122.0 (AUD-ECG 8)
        // was: b.append(prow("U wave", s.uPresent ? String.format(Locale.US, "seen, %.0f &micro;V, %.0f ms after the T wave ends", s.uAmpUv, s.uAfterTEndMs) : "not seen",      // 0.155.0 SEGFIX (was)
        b.append(prow("U wave", s.uPresent ? String.format(Locale.US, "seen, %.0f &micro;V, %.0f ms after the T wave ends", s.uAmpUv, s.uAfterTEndMs) : EcgSegments.uWords(s),      // 0.155.0 SEGFIX
                "found in about half of the cases a cardiologist marks one, 17 of 32 below 70 bpm; timing within 40 ms in 95% of those"));
        b.append("<p class=\"hint\"><b>QRS complex</b></p>");
        // was: b.append(prow("QRS duration", s.qrsOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.qrsMs, s.qrsHwMs) : no, "checked against 104 annotated ECGs: typical error 8 ms"));      // 0.155.0 SEGFIX (was)
        b.append(prow("QRS duration", s.qrsOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.qrsMs, s.qrsHwMs) + LeadEstimate.tail(MetricMeaning.QRS, s.qrsMs, res.leadI155) : no, "checked against 104 annotated ECGs: typical error 8 ms" + (res.leadI155 ? ". " + LeadEstimate.WHY_QRS : "")));      // 0.155.0 SEGFIX
        b.append(prow("QRS start to R peak", f0(s.rPeakTimeMs) + " ms", "not checked"));
        b.append(prow("R / S ratio", Double.isNaN(s.rsRatio) ? "no clear S wave" : String.format(Locale.US, "%.1f", s.rsRatio), "not checked"));
        b.append(prow("QRS area (net)", f0(s.qrsAreaUvMs) + " &micro;V&middot;ms", "not checked"));
        b.append("<p class=\"hint\"><b>Intervals</b></p>");
        double[] rr = rrStats(res);
        // was: b.append(prow("RR interval", String.format(Locale.US, "%.0f ms (%.0f per minute)", s.rrMs, s.hrBpm), "in one 79 s check every beat matched a chest-strap beat within 6 ms (79 of 79)"));      // 0.151.0 HRFIX (was)
        b.append(prow("RR interval", res.hrGuard != null ? "not shown" : String.format(Locale.US, "%.0f ms (%.0f per minute)", s.rrMs, s.hrBpm), "in one 79 s check every beat matched a chest-strap beat within 6 ms (79 of 79)"));      // 0.151.0 HRFIX
        b.append(prow("PP interval", s.pBlocksTotal > 0 && !Double.isNaN(s.ppDiffMs)
                        ? String.format(Locale.US, "estimated: same as RR, mean %.0f ms, expected to differ from RR by about &plusmn;%.0f ms", s.rrMs, Math.max(1.0, s.ppDiffMs))
                        : String.format(Locale.US, "estimated: same as RR, mean %.0f ms", s.rrMs),
                "an estimate, not a measurement: a single beat's P wave (30-67 &micro;V) is buried in noise of 23-70 &micro;V, and a matched filter found it in about a third of beats in a simulation on our recordings"));
        b.append(prow("P wave found in 10-beat averages", s.pBlocksTotal > 0 ? String.format(Locale.US, "%d of %d blocks", s.pBlocksFound, s.pBlocksTotal) : "n/a (needs a heart rate below about 70 and at least 40 beats)",
                "a screen for missing atrial activity; research only; tested on our own recordings only: found in 92% of blocks (median; range 27-100%) over 12 usable readings; it cannot run above about 70 bpm"));
        b.append(prow("PR drift between blocks", Double.isNaN(s.pBlockLagSdMs) ? "n/a" : String.format(Locale.US, "&plusmn;%.1f ms", s.pBlockLagSdMs),
                "spread of the P timing between 10-beat averages; includes measurement noise (median about 4 ms on our recordings)"));
        // was: b.append(prow("PR interval", s.prOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.prMs, s.prHwMs) : no, "typical error 10 ms, but about one in four values is off by more than 20 ms. " + P_LEAD_TIP));      // 0.147.0 T2 (was)
        // was: b.append(prow("PR interval", s.prOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.prMs, s.prHwMs) : no, "typical error 10 ms, but about one in four values is off by more than 20 ms " + PR_WRIST_NOTE + ". " + P_LEAD_TIP));      // 0.147.0 T2      // 0.155.0 SEGFIX (was)
        b.append(prow("PR interval", s.prOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.prMs, s.prHwMs) + LeadEstimate.tail(MetricMeaning.PR, s.prMs, res.leadI155) : no, "typical error 10 ms, but about one in four values is off by more than 20 ms " + (res.leadI155 ? PR_WRIST_NOTE + ". " + LeadEstimate.WHY_PR : "") + ". " + P_LEAD_TIP));      // 0.147.0 T2      // 0.155.0 SEGFIX
        // was: b.append(prow("QT interval", s.qtOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.qtMs, s.qtHwMs) : no, qtBasis));      // 0.147.0 T2 (was)
        // was: b.append(prow("QT interval", s.qtOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.qtMs, s.qtHwMs) : no, qtBasis + "; " + QT_WRIST_NOTE));      // 0.147.0 T2: the QT offset against a chest strap (audit S7)      // 0.155.0 SEGFIX (was)
        b.append(prow("QT interval", s.qtOk ? String.format(Locale.US, "%.0f ms (&plusmn;%.0f)", s.qtMs, s.qtHwMs) + LeadEstimate.tail(MetricMeaning.QT, s.qtMs, res.leadI155) : no, qtBasis + (res.leadI155 ? ". " + LeadEstimate.WHY_QT : "") + "; " + QT_WRIST_NOTE));      // 0.147.0 T2: the QT offset against a chest strap (audit S7)      // 0.155.0 SEGFIX
        if (s.qtOk) {
            // was: b.append(prow("QTc Fridericia", f0(s.qtcFMs) + " ms (&plusmn;" + f0(s.qtcFHwMs) + ")", "the most reliable across heart rates in a study of 22,000 healthy people. In 51 healthy adults measured with this same code, lead I (what a wrist gives) has a median of 400 ms, middle half 390-412 ms"));      // 0.150.0 T (was)
            b.append(prow("QTc Fridericia", f0(s.qtcFMs) + " ms (&plusmn;" + f0(s.qtcFHwMs) + ")", "Fridericia corrects for heart rate better than Bazett (Luo 2004, 10,303 normal ECGs; Vandenberk 2016). In 51 healthy adults measured with this same code, lead I (what a wrist gives) has a median of 400 ms, middle half 390-412 ms"));      // 0.150.0 T: P3-10 (the same unsourced '22,000 healthy people' claim as OnePage's QTcF row, the same fix)
            b.append(prow("QTc Bazett", f0(s.qtcBMs) + " ms", "over-corrects at higher heart rates"));
            b.append(prow("QTc Framingham", f0(s.qtcFraminghamMs) + " ms", "QT + 154 x (1 - RR in s)"));
            b.append(prow("QTc Hodges", f0(s.qtcHodgesMs) + " ms", "QT + 1.75 x (heart rate - 60)"));
            b.append(prow("QTc Rautaharju", f0(s.qtcRautaharjuMs) + " ms", "QT x (120 + heart rate) / 180"));
            b.append(prow("QT start to T peak (QTp)", f0(s.qtpMs) + " ms", "peak time checked: typical error 8 ms"));
            b.append(prow("T peak to T end (Tp-Te)", f0(s.tpeMs) + " ms", "checked: typical error 11 ms; median about 66 ms in a study of 1,485 healthy people (chest leads)"));
            b.append(prow("Tp-Te / QT", String.format(Locale.US, "%.2f", s.tpeOverQt), "median about 0.18 in a study of 1,485 healthy people (chest leads)"));
            b.append(prow("QT / RR", String.format(Locale.US, "%.2f", s.qtOverRr), "not checked"));
        } else {
            // was: b.append(prow("QTc (5 formulas), QTp, Tp-Te, Tp-Te/QT", no, "they need a QT that passes the &plusmn;10 ms range"));      // 0.155.0 SEGFIX (was)
            b.append(prow("QTc (5 formulas), QTp, Tp-Te, Tp-Te/QT", no, "they need a QT that passes its range check"));      // 0.155.0 SEGFIX
        }
        b.append("<p class=\"hint\"><b>Segments</b></p>");
        b.append(prow("PR segment", s.prOk ? f0(s.prSegMs) + " ms" : no, "not checked"));
        b.append(prow("ST at the J point / 60 ms / 80 ms (against the PR baseline)", String.format(Locale.US, "%s / %s / %s &micro;V", sgn(s.stJUv), sgn(s.st60Uv), sgn(s.st80Uv)),
                "measurement only; between readings on the same person the 60 ms value varied with an SD of about 16 &micro;V"));
        b.append(prow("ST against the TP baseline", Double.isNaN(s.st60TpUv) ? "n/a" : String.format(Locale.US, "%s / %s &micro;V at 60 / 80 ms", sgn(s.st60TpUv), sgn(s.st80TpUv)),
                // was: "the standard reference is the TP segment (the PR segment when TP is not clear); on our recordings the two differed by about 9 &micro;V on average"));      // 0.155.0 SEGFIX (was)
                "the standard reference is the TP segment (the PR segment when TP is not clear); on your recordings the TP level usually sits a little above the PR level. Both levels here come from the beat with the strap's filter undone over the whole reading, so this is not exactly the row above minus the TP row"));      // 0.155.0 SEGFIX
        b.append(prow("ST slope and shape", String.format(Locale.US, "%+.2f &micro;V per ms (%s)", Math.abs(s.stSlopeUvPerMs) < 0.005 ? 0.0 : s.stSlopeUvPerMs, s.stShape), "slope between 20 and 80 ms after J; measurement only"));
        b.append(prow("ST area (J to J + 80 ms)", f0(s.stAreaUvMs) + " &micro;V&middot;ms", "not checked"));
        // was: b.append(prow("TP segment level (against the PR baseline)", Double.isNaN(s.tpLevelUv) ? "n/a (needs a longer pause between beats)" : sgn(s.tpLevelUv) + " &micro;V (flatness &plusmn;" + String.format(Locale.US, "%.1f", s.tpFlatSdUv) + ")",      // 0.155.0 SEGFIX (was)
        b.append(prow("TP segment level (against the PR baseline)", Double.isNaN(s.tpLevelUv) ? "not measurable (no quiet stretch before the P wave)" : sgn(s.tpLevelUv) + " &micro;V (flatness &plusmn;" + String.format(Locale.US, "%.1f", s.tpFlatSdUv) + ")",      // 0.155.0 SEGFIX
                // was: "flattest 40 ms between the T or U wave and the next P wave; not checked"));      // 0.155.0 SEGFIX (was)
                "the 40 ms just before the P wave starts, after the T and U waves have ended; not checked"));      // 0.155.0 SEGFIX
        b.append(prow("TP segment duration", s.prOk && !Double.isNaN(s.tpDurMs) ? f0(s.tpDurMs) + " ms" : "n/a", "needs a clear P wave to find the next beat's start"));
        b.append("<p class=\"hint\"><b>Rate and variability</b></p>");
        // was: b.append(prow("Heart rate", String.format(Locale.US, "%.0f per minute", Double.isNaN(reportHr(res)) ? s.hrBpm : reportHr(res)),      // 0.109.0 (X7-10, X3 I5): = the headline      // 0.151.0 HRFIX (was)
        b.append(prow("Heart rate", res.hrGuard != null ? "not shown" : String.format(Locale.US, "%.0f per minute", Double.isNaN(reportHr(res)) ? s.hrBpm : reportHr(res)),      // 0.109.0 (X7-10, X3 I5): = the headline      // 0.151.0 HRFIX
                // was: rr == null ? "" : String.format(Locale.US, "lowest %.0f, highest %.0f over %d beats", rr[3], rr[4], (int) rr[5])));      // 0.151.0 HRFIX (was)
                res.hrGuard != null ? "see Rhythm timing" : rr == null ? "" : String.format(Locale.US, "lowest %.0f, highest %.0f over %d beats", rr[3], rr[4], (int) rr[5])));      // 0.151.0 HRFIX
        b.append(prow("HRV: RMSSD", hrvShown(res) ? f0(res.rmssd) + " ms" : "not shown", hrvShown(res) ? strapHrvCheck(res.rmssd) : hrvWhyNot(res).replace("Not shown: ", "")));      // 0.109.0 (X7-9); 0.122.0: hrvShown
        if (rr != null && sdnnShown(res)) {      // 0.122.0: SDNN / pNN50 from 60 clean gaps over 60 s, regular rhythm only
            b.append(prow("HRV: SDNN", f0(rr[1]) + " ms", "over the whole reading, so it reflects slow changes as well"));
            b.append(prow("HRV: pNN50", Double.isNaN(rr[2]) ? "n/a" : String.format(Locale.US, "%.1f%%", rr[2]), "share of beat-to-beat changes above 50 ms"));
        } else if (rr != null) b.append(prow("HRV: SDNN, pNN50", "not shown", "they need a regular rhythm and at least " + NnFilter.SDNN_SHOW_MIN + " clean gaps over " + Math.round(NnFilter.SDNN_SHOW_MIN_S) + " s"));
        b.append("<p class=\"hint\"><b>Not possible with one lead</b></p>");
        b.append(prow("Electrical axis (QRS, P, T)", "not measured", "needs at least two leads at different angles"));
        b.append(prow("Voltage criteria for enlarged chambers", "not measured", "Sokolow-Lyon and Cornell need chest leads"));
        b.append(prow("QT dispersion, ST in other leads, ischaemia location", "not measured", "need many leads"));
        b.append(prow("Bundle branch block and other conduction patterns", "not measured", "the pattern needs leads V1 and V6"));
        b.append(prow("T-wave alternans", "not measured", "needs a special microvolt analysis of many beats"));
        b.append("</section>");
        return b.toString();
    }

    // ------------------------------------------------------------------ segments (0.6.0)

    static String segmentsCard(EcgIntervals.Result q, EcgR16Analyzer.Result res) {
        if (q == null || q.seg == null || !q.seg.valid || q.beatsUsed < 25) return "";
        EcgSegments.Result s = q.seg;
        String no = "not reliable on this recording";
        StringBuilder b = new StringBuilder("<section class=\"card\"><h2>Every part of the heartbeat</h2><p class=\"hint\">");
        // was: b.append(s.beats).append(" clean beats averaged. A number is shown only when its 95% range is within &plusmn;10 ms.</p>");      // 0.155.0 SEGFIX (was)
        b.append(s.beats).append(" clean beats averaged. A number is shown only when its 95% range is within &plusmn;10 ms (QT: &plusmn;15 in an even, complete reading). A steadier beat counts for more in the heights, T, ST and QT.</p>");      // 0.155.0 SEGFIX
        b.append(beatPanel(s, res));      // 0.101.0: the clinical panel (mm grid, markers, amplitude / interval / mean-value tables) replaces the chart and the ten rows that followed
        // 0.7.0: every measured value, for anyone who wants the detail (times are in ms from the R peak; heights in microvolts above the PR-segment baseline)
        b.append("<details><summary>All measurements</summary>");
        b.append(row("R wave height", String.format(Locale.US, "%.0f &micro;V", s.rUv)));
        b.append(row("Q wave depth", String.format(Locale.US, "%.0f &micro;V", Math.abs(s.qUv))));
        b.append(row("S wave depth", String.format(Locale.US, "%.0f &micro;V", Math.abs(s.sUv))));
        b.append(row("QRS start / end (J point)", String.format(Locale.US, "%.0f / %.0f ms from the R peak", s.qrsOnMs, s.qrsOffMs)));
        try {   // 0.45.0 (a): the R wave width at 50 / 25 / 10 % of its height (robust to noise; the slope-rule QRS width depends on the method)
            if (s.avg != null && s.rIdx > 60 && s.rIdx < s.avg.length - 60 && !Double.isNaN(s.qrsOnMs)) {
                double[] lp = ProDsp.filtfilt(s.avg, ProDsp.butterLow(4, 100, 500)); int on = s.rIdx + (int) Math.round(s.qrsOnMs / EcgSegments.DT);
                double base0 = ProDsp.median(lp, Math.max(0, on - 15), Math.max(1, on - 5));
                double w50 = ProAnalysis.rWidth(lp, s.rIdx, base0, 0.50), w25 = ProAnalysis.rWidth(lp, s.rIdx, base0, 0.25), w10 = ProAnalysis.rWidth(lp, s.rIdx, base0, 0.10);
                if (!Double.isNaN(w50) && !Double.isNaN(w25) && !Double.isNaN(w10)) b.append(row("R wave width at 50 / 25 / 10 % of its height", String.format(Locale.US, "%.1f / %.1f / %.1f ms (100 Hz low-pass)", w50, w25, w10)));
            }
        } catch (Throwable ignored) { }
        if (s.pPresent) b.append(row("P wave start / peak / end", String.format(Locale.US, "%.0f / %.0f / %.0f ms (start and end are approximate)", s.pOnMs, s.pPeakMs, s.pOffMs)));
        b.append(row("ST at J / 60 ms / 80 ms", String.format(Locale.US, "%+.0f / %+.0f / %+.0f &micro;V, slope %+.2f &micro;V per ms", s.stJUv, s.st60Uv, s.st80Uv, s.stSlopeUvPerMs)));
        if (!Double.isNaN(s.tPeakMs)) b.append(row("T wave peak", String.format(Locale.US, "%.0f ms after the R peak", s.tPeakMs)));
        if (!Double.isNaN(s.tEndMs)) b.append(row("T wave end", String.format(Locale.US, "%.0f ms after the R peak", s.tEndMs)));
        if (!Double.isNaN(s.tEndMs) && !Double.isNaN(s.tPeakMs)) b.append(row("T peak to T end", String.format(Locale.US, "%.0f ms", s.tEndMs - s.tPeakMs)));
        if (s.uPresent) b.append(row("U wave peak", String.format(Locale.US, "%.0f ms after the R peak, %.0f &micro;V", s.uPeakMs, s.uAmpUv)));
        b.append(row("Beat-to-beat noise of the average", String.format(Locale.US, "%.1f &micro;V", s.noiseUv)));
        b.append("</details>");
        b.append("<p class=\"cap\"><b>P</b> top chambers firing, <b>QRS</b> main pump firing, <b>ST</b> the quiet stretch after it, <b>T</b> the reset, <b>U</b> a small bump after it that is not always there. ")
                // was: .append("Tested against 104 ECG records annotated by a cardiologist, the typical error was 8 ms for QRS, 10 ms for PR and 12 ms for QT, ")      // 0.150.0 T (was)
                .append("Tested against 104 ECG records annotated by a cardiologist, the typical error was 8 ms for QRS and 10 ms for PR, and the median error 11 ms for QT, ")      // 0.150.0 T: P3-9: ECGDELIN C, as MetricMeaning's QT text
                // was: .append("but about one PR or QT value in four can be off by more than 20 ms. This test does not cover this strap's own lead. ")      // 0.150.0 T (was)
                .append("but about one PR value in four can be off by more than 20 ms, and about one QT value in ten by more than 50 ms. This test does not cover this strap's own lead. ")      // 0.150.0 T: P3-9
                .append("ST is a measurement only: a wrist-to-finger lead is not a standard lead, so it is not interpreted.</p></section>");
        return b.toString();
    }

    // ------------------------------------------------------------------ 0.101.0: the beat panel
    private static final String[][] MARK = { { "Pb", "#5CE5A0" }, { "Pe", "#E56BD2" }, { "QRSb", "#4EE3CB" }, { "QRSe", "#FF8A1F" }, { "Te", "#8E93E8" } };

    /** Averaged beat on standard paper (25 mm/s; 10 mm/mV, or 5 / 20 when the beat is very tall / small), the program's wave marks, and three tables: amplitudes, intervals, mean values. Single lead; the cells say what was checked against annotated records. */
    static String beatPanel(EcgSegments.Result s, EcgR16Analyzer.Result res) {
        StringBuilder b = new StringBuilder();
        double[] a = s.avg;
        if (a != null && a.length > 100) b.append(beatPanelChart(s));
        final boolean lead1 = res == null || res.leadI155;      // 0.155.0 SEGFIX
        String no = "not reliable";
        // ---- amplitudes
        b.append("<table class=\"bt\"><tr><th>Heights, microvolts</th><th></th><th></th></tr>");
        b.append(bt("P", s.pPresent ? sgn(s.pAmpUv) : "not clear", "not checked"));
        b.append(bt("Q", Double.isNaN(s.qUv) ? "n/a" : "-" + f0(Math.abs(s.qUv)), "not checked"));
        b.append(bt("R", f0(s.rUv), "not checked"));
        b.append(bt("S", Double.isNaN(s.sUv) ? "n/a" : "-" + f0(Math.abs(s.sUv)), "not checked"));
        b.append(bt("T", Double.isNaN(s.tAmpUv) ? no : sgn(s.tAmpUv) + " (" + f0(100.0 * Math.abs(s.tOverR)) + "% of raw R)", "peak time checked, 8 ms; raw R: not moved for the time of day"));      // 0.122.0 (AUD-ECG 8)
        if (s.uPresent) b.append(bt("U", sgn(s.uAmpUv), "found in about half of marked cases"));
        b.append(bt("ST at J / 60 / 80 ms", sgn(s.stJUv) + " / " + sgn(s.st60Uv) + " / " + sgn(s.st80Uv), "measurement only"));
        b.append("</table>");
        // ---- intervals
        b.append("<table class=\"bt\"><tr><th>Times, milliseconds</th><th></th><th></th></tr>");
        // was: b.append(bt("RR", f0(s.rrMs), "79 of 79 within 6 ms of a chest strap"));      // 0.151.0 HRFIX (was)
        b.append(bt("RR", res != null && res.hrGuard != null ? "not shown" : f0(s.rrMs), "79 of 79 within 6 ms of a chest strap"));      // 0.151.0 HRFIX
        // was: b.append(bt("PR", s.prOk ? f0(s.prMs) + " &plusmn;" + f0(s.prHwMs) : no, "typical error 10 ms"));      // 0.147.0 T2 (was)
        // was: b.append(bt("PR", s.prOk ? f0(s.prMs) + " &plusmn;" + f0(s.prHwMs) : no, "typical error 10 ms " + PR_WRIST_NOTE));      // 0.147.0 T2      // 0.155.0 SEGFIX (was)
        b.append(bt("PR", s.prOk ? f0(s.prMs) + " &plusmn;" + f0(s.prHwMs) : no, (s.prOk ? LeadEstimate.brief(MetricMeaning.PR, s.prMs, lead1) : "") + "typical error 10 ms " + PR_WRIST_NOTE));      // 0.147.0 T2      // 0.155.0 SEGFIX
        // was: b.append(bt("QRS", s.qrsOk ? f0(s.qrsMs) + " &plusmn;" + f0(s.qrsHwMs) : no, "typical error 8 ms"));      // 0.155.0 SEGFIX (was)
        b.append(bt("QRS", s.qrsOk ? f0(s.qrsMs) + " &plusmn;" + f0(s.qrsHwMs) : no, (s.qrsOk ? LeadEstimate.brief(MetricMeaning.QRS, s.qrsMs, lead1) : "") + "typical error 8 ms"));      // 0.155.0 SEGFIX
        // was: b.append(bt("QT", s.qtOk ? f0(s.qtMs) + " &plusmn;" + f0(s.qtHwMs) : no, "typical error 12 ms"));      // 0.147.0 T2 (was)
        // was: b.append(bt("QT", s.qtOk ? f0(s.qtMs) + " &plusmn;" + f0(s.qtHwMs) : no, "typical error 12 ms; " + QT_WRIST_NOTE));      // 0.147.0 T2      // 0.149.0 Q (was)
        // was: b.append(bt("QT", s.qtOk ? f0(s.qtMs) + " &plusmn;" + f0(s.qtHwMs) : no, "median error about 11 ms, about 1 in 10 readings more than 50 ms off; " + QT_WRIST_NOTE));      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)      // 0.155.0 SEGFIX (was)
        b.append(bt("QT", s.qtOk ? f0(s.qtMs) + " &plusmn;" + f0(s.qtHwMs) : no, (s.qtOk ? LeadEstimate.brief(MetricMeaning.QT, s.qtMs, lead1) : "") + "median error about 11 ms, about 1 in 10 readings more than 50 ms off; " + QT_WRIST_NOTE));      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)      // 0.155.0 SEGFIX
        b.append(bt("QTc Fridericia", s.qtOk ? f0(s.qtcFMs) + " &plusmn;" + f0(s.qtcFHwMs) : no, "from QT and RR"));
        b.append(bt("QTc Bazett", s.qtOk ? f0(s.qtcBMs) : no, "over-corrects at fast rates"));
        if (s.qtOk) b.append(bt("T peak to T end", f0(s.tpeMs), "typical error 11 ms"));
        b.append("</table>");
        // ---- mean values
        // was: double[] rr = res == null ? null : rrStats(res);      // 0.151.0 HRFIX (was)
        double[] rr = res == null || res.hrGuard != null ? null : rrStats(res);      // 0.151.0 HRFIX
        b.append("<table class=\"bt\"><tr><th>Whole reading</th><th></th><th></th></tr>");
        // was: double hr = res == null || Double.isNaN(reportHr(res)) ? s.hrBpm : reportHr(res);      // 0.109.0 (X7-10, X3 I5): the headline's heart rate (was res.hr, the median, also when the headline used the mean)      // 0.151.0 HRFIX (was)
        double hr = res != null && res.hrGuard != null ? Double.NaN : res == null || Double.isNaN(reportHr(res)) ? s.hrBpm : reportHr(res);      // 0.109.0 (X7-10, X3 I5): the headline's heart rate (was res.hr, the median, also when the headline used the mean)      // 0.151.0 HRFIX
        // was: b.append(bt("Heart rate per minute: " + (res != null && !res.inconclusive && !Double.isNaN(res.hr) ? "median" : "mean") + " / lowest / highest", f0(hr) + (rr == null ? "" : " / " + f0(rr[3]) + " / " + f0(rr[4])), rr == null ? "" : (int) rr[5] + " beats"));      // 0.122.0: the headline rate is 60000 / median clean gap      // 0.151.0 HRFIX (was)
        b.append(bt("Heart rate per minute: " + (res != null && !hrFromMean(res) ? "median" : "mean") + " / lowest / highest", f0(hr) + (rr == null ? "" : " / " + f0(rr[3]) + " / " + f0(rr[4])), rr == null ? "" : (int) rr[5] + " beats"));      // 0.122.0: the headline rate is 60000 / median clean gap      // 0.151.0 HRFIX
        if (res != null && hrvShown(res)) b.append(bt("HRV RMSSD, ms", f0(res.rmssd), strapHrvCheck(res.rmssd)));      // 0.109.0 (X7-9); 0.122.0: hrvShown
        if (rr != null && res != null && sdnnShown(res)) b.append(bt("HRV SDNN, ms / pNN50, %", f0(rr[1]) + " / " + (Double.isNaN(rr[2]) ? "n/a" : String.format(Locale.US, "%.1f", rr[2])), ""));
        b.append(bt("Beats in the average", String.valueOf(s.beats), "noise of the average " + String.format(Locale.US, "%.1f", s.noiseUv) + " &micro;V"));
        b.append("</table>");
        b.append("<p class=\"cap\">Axis (QRS, P, T) and the chest-lead voltage indexes are not measured: one lead. The marks are the program's, not a cardiologist's.</p>");
        return b.toString();
    }

    private static String bt(String name, String value, String check) {
        return "<tr><td>" + name + "</td><td class=\"v\">" + value + "</td><td class=\"c\">" + check + "</td></tr>";
    }

    static String beatPanelChart(EcgSegments.Result s) {
        double[] a = s.avg; int n = a.length;
        double t0 = -EcgIntervals.PRE * 1000.0 / EcgIntervals.FS, t1 = EcgIntervals.POST * 1000.0 / EcgIntervals.FS;
        double ppm = W / ((t1 - t0) / 40.0);      // SVG units per millimetre at 25 mm/s (1 mm = 40 ms)
        // baseline = the PR-segment level the table heights refer to
        double base = Double.NaN; int ji = s.rIdx + (int) Math.round(s.qrsOffMs / EcgSegments.DT);
        if (!Double.isNaN(s.stJUv) && ji > 0 && ji < n) base = a[ji] - s.stJUv;
        if (Double.isNaN(base)) base = ProDsp.median(a, Math.max(0, s.rIdx - 100), Math.max(1, s.rIdx - 60));
        double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE;
        for (double v : a) { mn = Math.min(mn, v - base); mx = Math.max(mx, v - base); }
        double uvPerMm = 100.0, mm = (mx - mn + 200) / uvPerMm;
        if (mm > 24) { uvPerMm = 200.0; } else if (mm < 8) { uvPerMm = 50.0; }
        double lo = Math.floor((mn - 60) / (5 * uvPerMm)) * 5 * uvPerMm, hi = Math.ceil((mx + 60) / (5 * uvPerMm)) * 5 * uvPerMm;
        final double top = 36, left = 0;
        double plotH = (hi - lo) / uvPerMm * ppm, H = top + plotH + 36;
        StringBuilder b = new StringBuilder(svgOpen((int) Math.ceil(H), "The average heartbeat on standard ECG paper with the P wave, QRS and T wave marked"));
        // grid: small box every 40 ms / uvPerMm, large box every five
        for (int k = (int) Math.ceil(t0 / 40.0); k * 40.0 <= t1; k++) {
            double x = (k * 40.0 - t0) / (t1 - t0) * W; boolean big = k % 5 == 0;
            b.append("<line x1=\"").append(f(x)).append("\" y1=\"").append(f(top)).append("\" x2=\"").append(f(x)).append("\" y2=\"").append(f(top + plotH)).append("\" style=\"stroke:var(--line);stroke-width:").append(big ? "1.1" : "0.5").append(";opacity:").append(big ? "1" : "0.55").append("\"></line>");
            if (big) b.append(text(Math.min(Math.max(x, 10), W - 10), top + plotH + 14, String.valueOf(k * 40), "axis", "middle"));
        }
        for (int k = (int) Math.ceil(lo / uvPerMm); k * uvPerMm <= hi + 1e-6; k++) {
            double y = top + (hi - k * uvPerMm) / (hi - lo) * plotH; boolean big = k % 5 == 0;
            b.append("<line x1=\"0\" y1=\"").append(f(y)).append("\" x2=\"").append(W).append("\" y2=\"").append(f(y)).append("\" style=\"stroke:var(--line);stroke-width:").append(big ? "1.1" : "0.5").append(";opacity:").append(big ? "1" : "0.55").append("\"></line>");
            if (big && k != 0) b.append(text(3, y - 2, String.format(Locale.US, "%.1f mV", k * uvPerMm / 1000.0), "axis", "start"));
        }
        double y0 = top + (hi - 0) / (hi - lo) * plotH;
        b.append("<line x1=\"0\" y1=\"").append(f(y0)).append("\" x2=\"").append(W).append("\" y2=\"").append(f(y0)).append("\" style=\"stroke:var(--grey);stroke-width:1;stroke-dasharray:3 3\"></line>");
        // wave marks
        double[] mt = { s.pPresent ? s.pOnMs : Double.NaN, s.pPresent ? s.pOffMs : Double.NaN, s.qrsOnMs, s.qrsOffMs, s.tEndMs };
        for (int i = 0; i < MARK.length; i++) {
            if (Double.isNaN(mt[i])) continue;
            double x = (mt[i] - t0) / (t1 - t0) * W, ly = (i % 2 == 0) ? top - 20 : top - 6;
            b.append("<line x1=\"").append(f(x)).append("\" y1=\"").append(f(top - 2)).append("\" x2=\"").append(f(x)).append("\" y2=\"").append(f(top + plotH)).append("\" style=\"stroke:").append(MARK[i][1]).append(";stroke-width:1.3;stroke-dasharray:4 3\"></line>");
            b.append("<text x=\"").append(f(x)).append("\" y=\"").append(f(ly)).append("\" text-anchor=\"middle\" style=\"fill:").append(MARK[i][1]).append(";font-size:11px;font-weight:700\">").append(MARK[i][0]).append("</text>");
        }
        StringBuilder pts = new StringBuilder();
        for (int i = 0; i < n; i++) {
            double ms = (i - EcgIntervals.PRE) * 1000.0 / EcgIntervals.FS, x = (ms - t0) / (t1 - t0) * W;
            double y = top + (hi - (a[i] - base)) / (hi - lo) * plotH;
            pts.append(f(x)).append(',').append(f(y)).append(' ');
        }
        b.append("<polyline points=\"").append(pts).append("\" class=\"trace thick\"></polyline>");
        b.append(text(W / 2.0, top + plotH + 30, "milliseconds from the R peak", "axis", "middle"));
        b.append("</svg>");
        b.append("<p class=\"cap\">Standard paper: 25 mm/s and ").append(f(1000.0 / uvPerMm)).append(" mm/mV. One small box is 40 ms and ").append(f(uvPerMm / 1000.0)).append(" mV; one large box is 200 ms and ").append(f(5 * uvPerMm / 1000.0)).append(" mV. Heights are above the PR-segment level (dashed).</p>");
        return b.toString();
    }

    static String segmentChart(EcgSegments.Result s) {
        double[] a = s.avg;
        final int H = 230, n = a.length;
        double t0 = -EcgIntervals.PRE * 1000.0 / EcgIntervals.FS, t1 = EcgIntervals.POST * 1000.0 / EcgIntervals.FS;
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double v : a) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        lo -= 40; hi += 60;
        final double top = 28, bottom = H - 40;
        StringBuilder b = new StringBuilder(svgOpen(H, "The average heartbeat with the P wave, QRS, ST segment and T wave shaded"));
        if (s.pPresent) b.append(band(s.pOnMs, s.pOffMs, t0, t1, top, bottom, "rgba(46,160,67,0.22)", "P"));
        b.append(band(s.qrsOnMs, s.qrsOffMs, t0, t1, top, bottom, "rgba(220,60,60,0.22)", "QRS"));
        b.append(band(s.qrsOffMs, s.qrsOffMs + 80, t0, t1, top, bottom, "rgba(240,160,40,0.25)", "ST"));
        if (s.uPresent) b.append(band(s.uPeakMs - 35, s.uPeakMs + 35, t0, t1, top, bottom, "rgba(150,80,200,0.28)", "U"));
        if (!Double.isNaN(s.tPeakMs) && !Double.isNaN(s.tEndMs)) b.append(band(s.tPeakMs - 60, s.tEndMs, t0, t1, top, bottom, "rgba(60,120,220,0.20)", "T"));
        for (int ms = -400; ms <= 600; ms += 200) {
            double x = (ms - t0) / (t1 - t0) * W;
            b.append(line(x, top, x, bottom, "gl")).append(text(Math.min(Math.max(x, 10), W - 10), H - 24, String.valueOf(ms), "axis", "middle"));
        }
        b.append(text(W / 2.0, H - 8, "milliseconds from the R peak", "axis", "middle"));
        StringBuilder pts = new StringBuilder();
        for (int i = 0; i < n; i++) {
            double ms = (i - EcgIntervals.PRE) * 1000.0 / EcgIntervals.FS;
            double x = (ms - t0) / (t1 - t0) * W;
            double y = bottom - (a[i] - lo) / (hi - lo) * (bottom - top);
            pts.append(f(x)).append(',').append(f(y)).append(' ');
        }
        b.append("<polyline points=\"").append(pts).append("\" class=\"trace thick\"></polyline>");
        return b.append("</svg>").toString();
    }

    static String band(double fromMs, double toMs, double t0, double t1, double top, double bottom, String fill, String label) {
        double x0 = (fromMs - t0) / (t1 - t0) * W, x1 = (toMs - t0) / (t1 - t0) * W;
        return "<rect x=\"" + f(x0) + "\" y=\"" + f(top) + "\" width=\"" + f(Math.max(1, x1 - x0)) + "\" height=\"" + f(bottom - top)
                + "\" style=\"fill:" + fill + "\"></rect>" + text((x0 + x1) / 2, top - 6, label, "wave", "middle");
    }

    // ---- beat-to-beat charts

    static double[] cleanRr(EcgR16Analyzer.Result r) {
        double[] t = new double[r.rrMs.length];
        int n = 0;
        for (int i = 0; i < t.length; i++) if (!r.rrBad[i]) t[n++] = r.rrMs[i];
        return Arrays.copyOf(t, n);
    }

    static double median(double[] v) {
        if (v.length == 0) return 1000;
        double[] c = v.clone();
        Arrays.sort(c);
        return c.length % 2 == 1 ? c[c.length / 2] : 0.5 * (c[c.length / 2 - 1] + c[c.length / 2]);
    }

    /** {lo, hi} in ms, shared by the time-between-beats chart and the steadiness plot. */
    static double[] tachAxis(EcgR16Analyzer.Result r) {
        double[] c = cleanRr(r);
        if (c.length == 0) return new double[]{800, 1200};
        double[] s = c.clone();
        Arrays.sort(s);
        double med = median(c), p5 = s[(int) (0.05 * (s.length - 1))], p95 = s[(int) (0.95 * (s.length - 1))];
        double lo = Math.floor((Math.min(p5, med - 100) - 40) / 50) * 50, hi = Math.ceil((Math.max(p95, med + 100) + 40) / 50) * 50;
        return new double[]{Math.max(lo, 250), Math.min(hi, 2200)};
    }

    static String tachChart(EcgR16Analyzer.Result r, double[] ax) {
        final int H = 170;
        double total = Math.max(1, r.secondStates.length);
        double lo = ax[0], hi = ax[1];
        StringBuilder b = new StringBuilder(svgOpen(H, "Time between each pair of heartbeats across the whole reading"));
        double step = (hi - lo) > 500 ? 200 : 100;
        for (double v = Math.ceil(lo / step) * step; v <= hi; v += step) {
            double y = H - 26 - (v - lo) / (hi - lo) * (H - 40);
            b.append(line(0, y, W, y, "gl")).append(text(2, y - 3, (long) v + " ms", "axis", "start"));
        }
        for (int i = 0; i < r.rrMs.length; i++) {
            double x = r.rrTimeS[i] / total * W, v = r.rrMs[i];
            if (v > hi) b.append("<polygon points=\"").append(f(x - 4)).append(",12 ").append(f(x + 4)).append(",12 ").append(f(x)).append(",4\" class=\"mark\"></polygon>");
            else if (v < lo) b.append("<polygon points=\"").append(f(x - 4)).append(',').append(H - 30).append(' ').append(f(x + 4)).append(',').append(H - 30).append(' ').append(f(x)).append(',').append(H - 22).append("\" class=\"mark\"></polygon>");
            else b.append(dot(x, H - 26 - (v - lo) / (hi - lo) * (H - 40), 2.4, r.rrBad[i] ? "dotbad" : "dot"));
        }
        for (int s = 0; s <= 180; s += 60) if (s <= total) b.append(text(Math.min(Math.max(s / total * W, 8), W - 8), H - 8, s + " s", "axis", "middle"));
        return b.append("</svg>").toString();
    }

    static String poincare(EcgR16Analyzer.Result r, double[] ax) {
        double lo = ax[0], hi = ax[1];
        final int S = 250, pad = 34;
        StringBuilder pts = new StringBuilder();
        int n = 0;
        java.util.ArrayList<double[]> prs = new java.util.ArrayList<>();      // 0.100.0: the pairs behind the dots, for SD1 / SD2 and the ellipse
        for (int i = 0; i + 1 < r.rrMs.length; i++) {
            if (r.rrBad[i] || r.rrBad[i + 1]) continue;
            if (Math.abs((r.rrTimeS[i + 1] - r.rrTimeS[i]) * 1000.0 - r.rrMs[i + 1]) > 8) continue;   // not consecutive
            double a = r.rrMs[i], c = r.rrMs[i + 1];
            if (a < lo || a > hi || c < lo || c > hi) continue;
            pts.append(dot(pad + (a - lo) / (hi - lo) * (S - pad - 10), S - 26 - (c - lo) / (hi - lo) * (S - 26 - 8), 2.8, "dot"));
            prs.add(new double[] { a, c });
            n++;
        }
        if (n < 8) return null;
        StringBuilder b = new StringBuilder("<svg viewBox=\"0 0 " + S + " " + (S + 4) + "\" role=\"img\" aria-label=\"Each dot compares one beat gap with the next\" class=\"sq\">");
        b.append("<rect x=\"").append(pad).append("\" y=\"8\" width=\"").append(S - pad - 10).append("\" height=\"").append(S - 34).append("\" class=\"frame\"></rect>");
        b.append(line(pad, S - 26, S - 10, 8, "ident"));
        double step = (hi - lo) > 500 ? 200 : 100;
        for (double v = Math.ceil(lo / step) * step; v <= hi; v += step) {
            b.append(text(pad + (v - lo) / (hi - lo) * (S - pad - 10), S - 10, String.valueOf((long) v), "axis", "middle"));
            b.append(text(30, S - 26 - (v - lo) / (hi - lo) * (S - 34) + 3, String.valueOf((long) v), "axis", "end"));
        }
        b.append(pts).append(text(S / 2.0 + 10, S, "this gap (ms)", "axis", "middle"));
        b.append(EcgR16Analyzer.USE_X11_RULES && r.nn != null && !Double.isNaN(r.nn.sd1) && r.nn.pairs >= NnFilter.POINCARE_MIN_PAIRS
                ? sdOverlay(r.nn.pairMeanX, r.nn.pairMeanY, r.nn.sd1, r.nn.sd2, lo, hi, S, pad) : sdOverlay(prs, lo, hi, S, pad));      // 0.109.0 (X7-13, X11 H1): SD1 / SD2 from the NN set (dots unchanged)
        return b.append("</svg>").toString();
    }

    /** 0.100.0: SD1 (change from one gap to the next) and SD2 (slower swings) of the plotted pairs, with the one-SD ellipse and its two axes (SVG, drawn over the dots). */
    static String sdOverlay(java.util.List<double[]> prs, double lo, double hi, int S, int pad) {
        int n = prs.size(); if (n < 8) return "";
        double ma = 0, mc = 0; for (double[] q : prs) { ma += q[0]; mc += q[1]; } ma /= n; mc /= n;
        double s1 = 0, s2 = 0, r2 = Math.sqrt(2.0);
        for (double[] q : prs) { double d1 = ((q[1] - mc) - (q[0] - ma)) / r2, d2 = ((q[0] - ma) + (q[1] - mc)) / r2; s1 += d1 * d1; s2 += d2 * d2; }
        s1 = Math.sqrt(s1 / (n - 1)); s2 = Math.sqrt(s2 / (n - 1));
        return sdOverlay(ma, mc, s1, s2, lo, hi, S, pad);
    }

    /** 0.109.0 (X7-13): the ellipse, its axes and the SD1 / SD2 label for a given centre and SDs (the NN set's, NnFilter.Stats). */
    static String sdOverlay(double ma, double mc, double s1, double s2, double lo, double hi, int S, int pad) {
        double r2 = Math.sqrt(2.0);
        double sx = (S - pad - 10) / (hi - lo), sy = (S - 26 - 8) / (hi - lo);
        StringBuilder b = new StringBuilder();
        StringBuilder d = new StringBuilder();
        for (int k = 0; k <= 48; k++) {
            double t = 2 * Math.PI * k / 48.0, ux = s2 * Math.cos(t), uy = s1 * Math.sin(t), a = ma + (ux - uy) / r2, c = mc + (ux + uy) / r2;
            d.append(k == 0 ? "M" : "L").append(String.format(Locale.US, "%.1f %.1f ", pad + (a - lo) * sx, S - 26 - (c - lo) * sy));
        }
        b.append("<path d=\"").append(d).append("Z\" fill=\"none\" stroke=\"#E8A838\" stroke-width=\"1.6\"></path>");
        b.append(String.format(Locale.US, "<line x1=\"%.1f\" y1=\"%.1f\" x2=\"%.1f\" y2=\"%.1f\" stroke=\"#35B4E0\" stroke-width=\"1.5\"></line>",
                pad + (ma - s2 / r2 - lo) * sx, S - 26 - (mc - s2 / r2 - lo) * sy, pad + (ma + s2 / r2 - lo) * sx, S - 26 - (mc + s2 / r2 - lo) * sy));
        b.append(String.format(Locale.US, "<line x1=\"%.1f\" y1=\"%.1f\" x2=\"%.1f\" y2=\"%.1f\" stroke=\"#3ACB6E\" stroke-width=\"1.5\"></line>",
                pad + (ma + s1 / r2 - lo) * sx, S - 26 - (mc - s1 / r2 - lo) * sy, pad + (ma - s1 / r2 - lo) * sx, S - 26 - (mc + s1 / r2 - lo) * sy));
        b.append(text(pad + 6, 22, String.format(Locale.US, "SD1 %.0f ms  SD2 %.0f ms", s1, s2), "axis", "start"));
        return b.toString();
    }

    static String hrChart(EcgR16Analyzer.Result r) {
        double total = Math.max(1, r.secondStates.length);
        double med = median(cleanRr(r));
        double[] hr = new double[(int) Math.ceil(total / 12.0)];
        Arrays.fill(hr, Double.NaN);
        for (int bin = 0; bin < hr.length; bin++) {
            double sum = 0;
            int c = 0;
            for (int i = 0; i < r.rrMs.length; i++) {
                if (r.rrBad[i] || r.rrMs[i] > 1.4 * med || r.rrMs[i] < 0.6 * med) continue;
                if (r.rrTimeS[i] >= bin * 12 && r.rrTimeS[i] < (bin + 1) * 12) { sum += r.rrMs[i]; c++; }
            }
            if (c >= 4) hr[bin] = 60000.0 / (sum / c);
        }
        double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE;
        int valid = 0;
        for (double v : hr) if (!Double.isNaN(v)) { mn = Math.min(mn, v); mx = Math.max(mx, v); valid++; }
        if (valid < 3) return null;
        double lo = Math.floor((mn - 3) / 5) * 5, hi = Math.max(Math.ceil((mx + 3) / 5) * 5, lo + 15);
        final int H = 130;
        StringBuilder b = new StringBuilder(svgOpen(H, "Average heart rate over time in twelve second steps"));
        for (double v = lo + 5; v < hi; v += 5) {
            double y = H - 26 - (v - lo) / (hi - lo) * (H - 40);
            b.append(line(0, y, W, y, "gl")).append(text(2, y - 3, (long) v + " bpm", "axis", "start"));
        }
        StringBuilder pts = new StringBuilder(), dots = new StringBuilder();
        for (int bin = 0; bin < hr.length; bin++) {
            if (Double.isNaN(hr[bin])) continue;
            double x = (bin * 12 + 6) / total * W, y = H - 26 - (hr[bin] - lo) / (hi - lo) * (H - 40);
            pts.append(f(x)).append(',').append(f(y)).append(' ');
            dots.append(dot(x, y, 2.6, "dotb"));
        }
        b.append("<polyline points=\"").append(pts).append("\" class=\"hrline\"></polyline>").append(dots);
        for (int s = 0; s <= 180; s += 60) if (s <= total) b.append(text(Math.min(Math.max(s / total * W, 8), W - 8), H - 8, s + " s", "axis", "middle"));
        return b.append("</svg>").toString();
    }

    static String qualityBar(EcgR16Analyzer.Result r) {
        byte[] st = r.secondStates;
        int n = st.length;
        StringBuilder b = new StringBuilder(svgOpen(56, "Second by second map of which parts of the reading were clean enough to use"));
        String[] cls = {"qgrey", "qamber", "qgreen", "qred"};
        int i = 0;
        while (i < n) {
            int j = i;
            while (j < n && st[j] == st[i]) j++;
            double x = i / (double) n * W, w = Math.max((j - i) / (double) n * W, 1);
            b.append("<rect x=\"").append(f(x)).append("\" y=\"4\" width=\"").append(f(w)).append("\" height=\"28\" rx=\"2\" class=\"").append(cls[Math.min(Math.max(st[i], 0), 3)]).append("\"></rect>");
            i = j;
        }
        for (int s = 0; s <= 180; s += 60) if (s <= n) b.append(text(Math.min(Math.max(s / (double) n * W, 8), W - 8), 50, s + " s", "axis", "middle"));
        return b.append("</svg>").toString();
    }

    static String ring(Grade g) {
        double circ = 2 * Math.PI * 36;
        // was: return "<svg class=\"ring\" viewBox=\"0 0 96 96\" role=\"img\" aria-label=\"Reading quality grade " + g.letter + ", " + Math.round(g.fraction * 100) + " percent of the reading was clean\">"      // 0.147.0 C11 (was)
        return "<svg class=\"ring\" viewBox=\"0 0 96 96\" role=\"img\" aria-label=\"Reading quality grade " + g.letter + ", " + Math.round(g.fraction * 100) + " per cent of the reading was clean\">"      // 0.147.0 C11: British 'per cent' (screen reader)
                + "<circle cx=\"48\" cy=\"48\" r=\"36\" class=\"rtrack\"></circle><circle cx=\"48\" cy=\"48\" r=\"36\" class=\"rfill " + (g.letter <= 'B' ? "g" : g.letter == 'C' ? "a" : "r")
                + "\" stroke-dasharray=\"" + f(circ * (g.letter == 'D' ? Math.min(g.fraction, 0.25) : Math.min(1, g.fraction))) + " " + f(circ) + "\" transform=\"rotate(-90 48 48)\"></circle>"
                + "<text x=\"48\" y=\"57\" text-anchor=\"middle\" class=\"grade\">" + g.letter + "</text></svg>";
    }

    // ------------------------------------------------------------------ small pieces

    static String tile(String label, String value, String unit, String caption, String colour) {
        return "<div class=\"card tile\"><div class=\"k\">" + label + "</div><div class=\"val\"" + (colour != null ? " style=\"color:" + colour + "\"" : "") + ">" + value
                + (unit.isEmpty() ? "" : "<small>" + unit + "</small>") + "</div><p class=\"cap\">" + caption + "</p></div>";
    }

    static String row(String k, String v) {
        return "<div class=\"row\"><span>" + k + "</span><span>" + v + "</span></div>";
    }

    static String formatDuration(int secs) {
        return (secs / 60) + " min " + String.format(Locale.US, "%02d", secs % 60) + " s";
    }

    static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static final String CSS =
            ":root{--bg:#07090C;--card:#0D1116;--line:#1D2631;--text:#F2F6FA;--muted:#98A3B3;--green:#5CE5A0;--amber:#F2B35B;--red:#FF8CA2;--blue:#2FA8F0;--grey:#46566A;--violet:#8E93E8;--teal:#4EE3CB}"
            + "@media print{:root{--bg:#fff;--card:#fff;--line:#c9d2dc;--text:#111;--muted:#444;--green:#0a8a54;--amber:#b36200;--red:#c0392b;--blue:#1565c0;--grey:#8a97a6}.card{break-inside:avoid;border:1px solid var(--line)}}"
            + "*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font-family:'Outfit',-apple-system,Roboto,'Segoe UI',system-ui,sans-serif;line-height:1.45}"
            + "main{max-width:480px;margin:0 auto;padding:20px 16px 32px;display:flex;flex-direction:column;gap:14px}"
            + "h1{font-size:30px;font-weight:300;margin:0}h2{font-size:17px;font-weight:600;margin:0 0 4px}.sub{color:var(--muted);font-size:13px;margin:4px 0 0}"
            + ".card{background:var(--card);border:1px solid rgba(255,255,255,.07);border-radius:22px;padding:18px 20px}.q{display:flex;gap:16px;align-items:center}.q p{margin:4px 0 0;color:var(--muted);font-size:14px}"
            + ".k{font-size:11px;font-weight:600;letter-spacing:.14em;text-transform:uppercase;color:var(--muted)}.big{font-size:24px;font-weight:300;margin-top:4px}"
            + ".lead{font-size:15px;line-height:1.5;margin:6px 0 0}.hint{font-size:13px;color:var(--muted);margin:0 0 10px}.cap{font-size:14px;line-height:1.45;color:var(--muted);margin:10px 0 0}"
            + ".grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.tile{min-height:140px}.tile .cap{font-size:13px;margin-top:8px}"
            + ".val{font-size:42px;font-weight:300;margin-top:8px;line-height:1}.val small{font-size:14px;color:var(--muted);font-weight:400;margin-left:6px}"
            + ".row2{display:flex;justify-content:space-between;align-items:center;gap:8px}.pill{border:1px solid var(--amber);color:var(--amber);border-radius:999px;padding:2px 10px;font-size:11px;font-weight:600;letter-spacing:.04em;text-transform:uppercase}"
            + ".grid2{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin-top:12px}.mini{border:1px solid var(--line);border-radius:16px;padding:10px 12px}.mini span{display:block;font-size:11px;color:var(--muted)}.mini b{font-size:18px}"
            + ".row{display:flex;justify-content:space-between;gap:12px;padding:10px 0;border-top:1px solid var(--line);font-size:14px}.row span:first-child{color:var(--muted)}.row span:last-child{text-align:right}"
            + "ul{margin:8px 0 0;padding-left:20px;font-size:14px;line-height:1.6;color:var(--muted)}.foot{font-size:12px;color:var(--muted);text-align:center;margin:4px 8px 0}"
            + ".legend{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:6px;margin-top:6px;font-size:13px;color:var(--muted)}.legend i{display:inline-block;width:10px;height:10px;border-radius:2px;margin-right:6px}"
            + "svg{display:block;width:100%;height:auto}svg.ring{width:96px;flex:none}svg.sq{max-width:250px;margin:0 auto}"
            + ".axis{fill:var(--muted);font-size:10px}line.gl{stroke:var(--line);stroke-width:1}line.ident{stroke:var(--grey);stroke-width:1;stroke-dasharray:4 4}line.qt{stroke:var(--amber);stroke-width:2}"
            + ".frame{fill:none;stroke:var(--line)}.trace{fill:none;stroke:var(--green);stroke-width:1.5;stroke-linejoin:round}.trace.thick{stroke-width:2.2}.mark{fill:var(--amber)}"
            + ".dot{fill:var(--green);fill-opacity:.8}.dotbad{fill:var(--grey)}.dotb{fill:var(--blue)}.hrline{fill:none;stroke:var(--blue);stroke-width:2}"
            + ".wave{fill:var(--text);font-size:13px;font-weight:700}.qtlab{fill:var(--amber);font-size:12px;font-weight:600}"
            + ".qgreen{fill:var(--green)}.qamber{fill:var(--amber)}.qgrey{fill:var(--grey)}.qred{fill:var(--red)}"
            + ".rtrack{fill:none;stroke:var(--line);stroke-width:9}.rfill{fill:none;stroke-width:9;stroke-linecap:round}.rfill.g{stroke:var(--green)}.rfill.a{stroke:var(--amber)}.rfill.r{stroke:var(--red)}.grade{fill:var(--text);font-size:30px;font-weight:700}"
            + ".op{display:flex;gap:10px;padding:10px 0;border-top:1px solid var(--line)}.op p{margin:2px 0 0}.mut{color:var(--muted);font-size:13px}"
            + ".dot{width:10px;height:10px;border-radius:5px;margin-top:6px;flex:none}.dot.l0{background:var(--green)}.dot.l1{background:var(--amber)}.dot.l2{background:var(--grey)}h3{font-size:14px;margin:14px 0 2px}"
            + "details.why{border-top:1px solid var(--line);padding:2px 0}details.why summary{cursor:pointer;font-weight:600;font-size:15px;padding:10px 0;list-style:none}"
            + "details.why summary::-webkit-details-marker{display:none}details.why summary::after{content:\" \\25be\";color:var(--muted)}details.why[open] summary::after{content:\" \\25b4\"}"
            + ".bt{width:100%;border-collapse:collapse;font-size:13px;margin:8px 0 6px}.bt th{color:var(--muted);font-weight:500;text-align:left;font-size:11px;letter-spacing:.06em;text-transform:uppercase;padding:4px 6px;border-bottom:1px solid var(--line)}.bt td{padding:5px 6px;border-bottom:1px solid var(--line);vertical-align:top}.bt td.v{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}.bt td.c{color:var(--muted);font-size:11px;text-align:right}"
            + ".legend{display:flex;gap:16px;flex-wrap:wrap;font-size:12px;color:var(--muted);margin:2px 0 8px}.sw{display:inline-block;width:18px;height:3px;border-radius:2px;margin-right:6px;vertical-align:middle}.sw.g{background:var(--green)}.sw.w{background:#cfd8e3}.trace.thin2{stroke:#cfd8e3;stroke-width:1.2;fill:none}.wb p{font-size:14px;line-height:1.5;color:var(--muted);margin:0 0 10px}ol.src{margin:8px 0 0;padding-left:18px;font-size:12px;line-height:1.5;color:var(--muted)}"
            + ".ct{min-height:0;padding:14px 16px;border-radius:22px}.ct .val{font-size:34px;margin-top:6px}"
            + "details.fold{background:rgba(255,255,255,.04);border:1px solid rgba(255,255,255,.07);border-radius:22px}details.fold>summary{cursor:pointer;list-style:none;padding:16px 20px;font-size:16px;font-weight:600;display:flex;justify-content:space-between;align-items:center}"
            + "details.fold>summary::-webkit-details-marker{display:none}details.fold>summary::after{content:\"\\25be\";color:var(--muted)}details.fold[open]>summary::after{content:\"\\25b4\"}"
            + "details.fold>.fb{display:flex;flex-direction:column;gap:14px;padding:0 10px 12px}@media print{details.fold{border:none;background:none}}"
            + ".vr{position:absolute;opacity:0;pointer-events:none}.tgl{display:flex;gap:4px;padding:4px;border-radius:999px;background:rgba(255,255,255,.04);border:1px solid rgba(255,255,255,.07)}"
            + ".tgl label{flex:1;text-align:center;padding:9px 0;border-radius:999px;font-size:14px;font-weight:600;color:var(--muted);cursor:pointer}"
            + "#vE:checked~main label[for=vE],#vR:checked~main label[for=vR]{background:var(--card);color:var(--text);box-shadow:inset 0 0 0 1px rgba(255,255,255,.12)}"
            + ".rs{display:flex;flex-direction:column;gap:14px}#vE:checked~main .rs{display:none}@media print{.tgl,.vr{display:none}#vE:checked~main .rs{display:flex}}"
            + ".ans-t{font-size:19px;font-weight:300;line-height:1.45;margin:6px 0 0}.pill.n{border-color:var(--line);color:var(--muted)}"
            + DoctorPage.CSS;
}
