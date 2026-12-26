package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) no heart-rate trend and the reason when HrGuards stopped the reading. (SAFELINE, QTRULE) words.
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) QTC_CHEST147 reworded: the strap / chest-strap QT gap depends on how the T-wave end is measured (agent ECGDELIN G: about 35 ms with the app's tangent, 2-10 ms with NeuroKit2 prominence) and which device is closer to a 12-lead is not known (was: the strap reads 15 to 26 ms longer).
// FILE VERSION 0.150.0 (22 Dec 2026): (T) heart-rate words 'usual 50 to 100' (2018 ACC/AHA/HRS bradycardia guideline, added to the sources with Rijnbeek 2014, which QTC_REF now cites); the QTc item's short side says 390 ms and how common it is in healthy men (agent NORMSECG P1-2, P1-4); HRV_REF and the source note: 19 to 75 ms are study averages (Nunan 2010) and the age fall is Voss 2015's (NORMSBODY N5 applied to the same claim; Voss added to the sources). Text only: levels, limits and branches unchanged.
// FILE VERSION 0.148.0 (21 Dec 2026): (F) the QTc item adds a QT-lag note when the strap's heart rate moved more than 10 bpm in the 2 minutes before the reading (hrMove148, Malik 2008); the single-lead band text (MetricMeaning.QTC_BAND_TEXT) stays on the QTc range only, once per report (FIX ROUND F4); the words at or above the limit follow the 25 ms band (FIX ROUND S4).
// FILE VERSION 0.147.0 (19 Dec 2026): (QTC) the QTc item adds the chest-strap comparison sentence of MetricMeaning's QTc range (QTC_CHEST147): the strap's QT reads 15 to 26 ms longer than a chest strap on the same beats, a chest strap reads shorter than the 12-lead, so a value just over the limit after the offset may be the method.
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) the QTc 'compared as' sentence states the 8.3 ms offset, not a rounded sum ('this reading's 441 ms plus 8 ms' could say 'compared as 450').
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 2 / 3 / 4): the HRV item only through EcgReport.hrvShown (regular rhythm, not the AF regime, 30 NN pairs over 30 s), SDNN only
//   through NnFilter.sdnnOk (60 kept over 60 s; was 30); the QTc item compares QTc + MetricMeaning's lead-I offset (8.3 ms, PTB-XL) with the limit of the sex set in the app (450 men,
//   460 women; build(r, g, female)) and says so; the shown value stays as measured.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) HRV is no longer judged against a population range (decision 0.117.0): 19-75 ms comes from 5-minute recordings of mostly younger adults, is not
//   age-adjusted, and no validated range exists for a 1-3 minute seated lead-I reading; it fired on 4 of 5 held A reports. The item (status OK, no ask line) says so and points to his own
//   usual; above 75 ms stays a note (mis-detected beats or an uneven rhythm). QTc: the base is MetricMeaning.QTC_REF; at 500 ms or more the text asks for a repeat first, then a doctor.
// FILE VERSION 0.109.0 (3 Dec 2026, X7): computeHrv() takes SDNN / pNN50 from the analyser's NN set (X11 H1). The QT item and the impression use the report's QT gate (EcgReport.qtReliable): a QT the averaged-beat table rejected is "not reliable" here too and no corrected QT is stated (A603.8 / K7: the impression leaked it in 14 of 33 such reports; D2 fix 4).
// FILE VERSION 0.84.0 (24 Nov 2026): rhythm item says "inconclusive" when a shape-blocked reading also has uneven beat gaps (426); 0.71.3 (20 Nov 2026): rhythm item says "signal not clean enough" when the shape gate withheld the rhythm word; 0.5.11 (12 Oct): rhythm-timing sentence prints the AF screen's own three measures against its own limits (was sample entropy against the Shannon limit); 0.2.7 (3 Oct): research-only reading; heart-rate trend and banded QT

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A research-only reading of one recording, built only from numbers the analyzer already measured and from published
 * reference values. It never names a condition as a finding; where a value falls outside a published reference range it
 * says so, says what commonly causes that, and says what would settle the question. Pure Java, no Android.
 *
 * Reference values used (all quoted in the report's source list):
 // was: *  - resting heart rate 60 to 100 bpm (standard adult resting range)      // 0.150.0 T (was)
 *  - resting heart rate 50 to 100 bpm (2018 ACC/AHA/HRS bradycardia guideline, Kusumoto 2019: under 50 is slow; older texts 60 to 100)      // 0.150.0 T: P1-2
 // was: *  - short-term RMSSD in healthy adults: mean 42 ms, range 19 to 75 ms; SDNN mean 50 ms, range 32 to 93 ms      // 0.150.0 T (was)
 *  - short-term RMSSD in healthy adults: mean 42 ms, study averages 19 to 75 ms; SDNN mean 50 ms, study averages 32 to 93 ms; men aged 45 to 54, 5 minutes lying down: RMSSD mean 23 ms (Voss 2015, KORA)      // 0.150.0 T: NORMSBODY N5 applied to the source note (the same claim as MetricMeaning's RMSSD range)
 *    (Nunan, Sandercock, Brodie 2010, via Shaffer and Ginsberg 2017, Table 6)
 *  - QTc limits, 12-lead (AHA/ACCF/HRS 2009, Part IV): normal below 450 ms (men) and 460 ms (women); prolonged at or
 *    above those; markedly prolonged at or above 500 ms; short at or below 390 ms
 *  - spread of manual QT measurements between experts on the same 12-lead beats: SD about 43 ms (PhysioNet QT
 *    Database validation, Laguna and Jane et al.)
 */
public final class EcgOpinion {

    private EcgOpinion() {}

    public static final int OK = 0, NOTE = 1, LIMITED = 2;      // typical / worth noting / cannot judge

    public static final class Item {
        public final String label, value, text;
        public final int level;
        Item(String label, String value, int level, String text) {
            this.label = label; this.value = value; this.level = level; this.text = text;
        }
    }

    public static final class Result {
        public final List<Item> items = new ArrayList<>();
        public final List<String> ask = new ArrayList<>();
        public String summary = "";
        public double sdnnMs = Double.NaN;
        public double hrStart = Double.NaN, hrEnd = Double.NaN;
        public boolean settling;                       // heart rate fell clearly during the reading
        public double pnn50 = Double.NaN;
    }

    /** 0.117.0 (B1): the HRV item's text. There is no fair population range for a short seated reading in the 50s, so the reading is compared with his own usual only. */
    // was: static final String HRV_REF = "Published 5-minute values in healthy adults average 42 ms (19 to 75 ms), mostly from younger people. RMSSD falls with age, to about half its 20s value by the 50s, "      // 0.150.0 T (was)
    static final String HRV_REF = "Published 5-minute values in healthy adults: study averages of 19 to 75 ms (overall 42 ms; Nunan 2010), mostly from younger people. RMSSD falls with age (men aged 45 to 54 lying down averaged about 23 ms; Voss 2015), "      // 0.150.0 T: NORMSBODY N5 applied to the same claim (19-75 are study averages; the age fall from Voss 2015 Table 7, not 'half its 20s value', whose source baseline is age 10-19)
            + "and a short seated reading reads lower again, so there is no fair population range for this reading: compare it with your own usual (Trends > ECG HRV).";

    // 0.148.0 F begin
    /** 0.148.0 (F, LITECG option 1d): the QT takes about 2 minutes to settle after a change of heart rate (QT / RR hysteresis: Malik, Hnatkova, Novotny, Schmidt, Am J Physiol Heart Circ Physiol
     *  2008;295:H2356), so a reading taken soon after the rate moved can carry a QTc that is off. Note when the strap's heart rate moved more than this in the 2 minutes before. */
    static final double QT_LAG_BPM = 10;
    /** How far the strap's per-second heart rate moved in the 2 minutes before the reading: the largest minus the smallest mean of 30-s blocks of [start - 120, start) (blocks with at
     *  least 5 seconds of a rate), NaN with fewer than 2 such blocks. ts = unix seconds, hr = bpm (0 = none). Pure. */
    static double hrMove148(long[] ts, int[] hr, long start) {
        if (ts == null || hr == null) return Double.NaN;
        double[] s = new double[4]; int[] n = new int[4];
        for (int i = 0; i < Math.min(ts.length, hr.length); i++) { long d = start - ts[i]; if (d <= 0 || d > 120 || hr[i] <= 0) continue; int b = (int) Math.min(3, (d - 1) / 30); s[b] += hr[i]; n[b]++; }
        double lo = Double.NaN, hi = Double.NaN; int k = 0;
        for (int b = 0; b < 4; b++) if (n[b] >= 5) { double m = s[b] / n[b]; lo = k == 0 ? m : Math.min(lo, m); hi = k == 0 ? m : Math.max(hi, m); k++; }
        return k >= 2 ? hi - lo : Double.NaN;
    }
    /** The QT-lag sentence, or "" (move unknown or within QT_LAG_BPM). */
    static String qtLagNote148(double move) {
        if (Double.isNaN(move) || move <= QT_LAG_BPM) return "";
        return String.format(Locale.UK, "Your heart rate moved by about %.0f bpm in the 2 minutes before this reading, and the QT takes about 2 minutes to catch up with a change of rate, so this corrected QT may be off: for QT, read again after 2 to 3 minutes sitting still.", move);
    }
    /** FIX ROUND S4 (REVIEW148C SHOULD-4): the QTc words at or above the usual limit (compared value, lead offset in), consistent with the 25 ms single-lead band
     *  (MetricMeaning.QTC_BAND, the red edge): within it 'at or above the limit, not marked over it'; past it 'more than 25 ms over'. Below 500 ms only (500 has its own words). */
    static String qtcAtLimit148(double qtc, double lim, boolean female) {
        String who = female ? "women" : "men";
        if (qtc > lim + MetricMeaning.QTC_BAND) return "That is more than 25 ms over the usual upper limit for " + who + ", beyond how far a single wrist lead usually differs from a 12-lead. Take the reading again; if a repeat shows the same, a 12-lead ECG with a measured QT would settle it.";
        return "That is at or above the usual upper limit for " + who + ", but within the 25 ms a single wrist lead can differ from a 12-lead, so the app does not call it over the limit. A repeat on another day, and a 12-lead ECG, would settle it.";
    }
    // 0.148.0 F end
    public static Result build(EcgR16Analyzer.Result r, EcgReport.Grade g) { return build(r, g, false); }

    /** 0.147.0 QTC: the QTc offset checked against the chest-strap comparison (ECGH10 3, ECGH10B 4), the words of MetricMeaning's QTc range. */      // 0.147.0 QTC
    // was: static final String QTC_CHEST147 = "On your own readings the strap's QT reads 15 to 26 ms longer than a chest strap (Polar H10) on the same beats; a chest strap's single lead reads shorter than the 12-lead QT the limits use, so the two do not contradict each other, but a value just over the limit after the offset may be the method. ";      // 0.147.0 QTC      // 0.149.0 Q (was)
    static final String QTC_CHEST147 = "On your own readings the strap's QT and a chest strap's (Polar H10) on the same beats differ by an amount that depends on how the end of the T wave is measured: the strap read about 35 ms longer with this app's method and 2 to 10 ms longer with another published method. Which of the two is closer to a hospital 12-lead ECG is not known, so a value just over the limit after the offset may be the method. ";      // 0.149.0 Q: the gap depends on the delineator (ECGDELIN G: H10 minus strap QT -34 ms with the app, -10 / -2 with NeuroKit2 prominence, n 33-34, both halves); which device is right is OPEN
    /** 0.122.0: female = the sex set in the app (Healthspan "male" false): the QTc limit 460 ms, else 450 ms. */
    public static Result build(EcgR16Analyzer.Result r, EcgReport.Grade g, boolean female) {
        Result o = new Result();
        if (g.letter == 'D') {
            o.items.add(new Item("Reading", "not enough clean data", LIMITED,
                    "Too little of this recording was clean to say anything useful. Try again with your forearm resting on a table."));
            o.summary = "There was not enough clean data for a research reading this time.";
            o.ask.add("If you ever feel palpitations, dizziness, fainting, chest pain or breathlessness, get medical advice whatever this report says.");
            return o;
        }

        StringBuilder sum = new StringBuilder();
        boolean irregular = r.afState == AfScreen.IRREGULAR || r.afState == AfScreen.AF_LIKE
                || (r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR);
        final String word155 = EcgReport.rhythmTile(r)[0]; final boolean early155 = "Early beats".equals(word155); if (early155) irregular = false; else if ("Inconclusive".equals(word155) && !r.shapeBlocked) irregular = true;      // the words follow the tile      // 0.155.0 SAMEWORD
        boolean regular = !irregular && r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.REGULAR;

        // was: trend(r, o);      // 0.151.0 HRFIX (was)
        if (r.hrGuard == null) trend(r, o);      // 0.151.0 HRFIX

        // ---- heart rate
        double hr = EcgReport.reportHr(r);
        if (o.settling) {
            String v = "fell from about " + Math.round(o.hrStart) + " to " + Math.round(o.hrEnd) + " bpm";
            o.items.add(new Item("Heart rate", v, NOTE, "Your heart rate came down by " + Math.round(o.hrStart - o.hrEnd)
                    + " beats a minute while you were recording. That is the pattern of settling after activity, stress, caffeine or a big breath-up, not a resting value. "
                    + "How fast it falls is a research marker of recovery: the faster it settles, the better the recovery, but one reading says little. Compare it with your own repeats under the same conditions."));
            sum.append("a heart rate that settled from about ").append(Math.round(o.hrStart)).append(" to ").append(Math.round(o.hrEnd)).append(" bpm");
        } else if (!Double.isNaN(hr)) {
            String v = Math.round(hr) + " bpm";
            if (hr < 50) {
                o.items.add(new Item("Heart rate", v, NOTE, "Below 50 beats a minute. This is common in people who train a lot and during rest, and it is not a problem in itself. If you feel faint, dizzy or very tired with a rate this low, mention it to a doctor."));
                sum.append("a slow resting rate of about ").append(Math.round(hr)).append(" bpm");
            } else if (hr < 60) {
                // was: o.items.add(new Item("Heart rate", v, OK, "Just under the usual 60 to 100 resting range. Common in fit people and when completely relaxed."));      // 0.150.0 T (was)
                o.items.add(new Item("Heart rate", v, OK, "Inside the usual adult resting range of 50 to 100 beats a minute, at its slow end. Common in fit people and when completely relaxed."));      // 0.150.0 T: P1-2: 50-59 bpm, level stays OK
                sum.append("a resting rate of about ").append(Math.round(hr)).append(" bpm");
            } else if (hr <= 100) {
                // was: o.items.add(new Item("Heart rate", v, OK, "Inside the usual adult resting range of 60 to 100 beats a minute."));      // 0.150.0 T (was)
                o.items.add(new Item("Heart rate", v, OK, "Inside the usual adult resting range of 50 to 100 beats a minute."));      // 0.150.0 T: P1-2
                sum.append("a resting rate of about ").append(Math.round(hr)).append(" bpm");
            } else {
                o.items.add(new Item("Heart rate", v, NOTE, "Above 100 beats a minute. After activity, caffeine, stress, fever or dehydration this is expected. If it stays above 100 at complete rest on several days, mention it to a doctor."));
                sum.append("a raised rate of about ").append(Math.round(hr)).append(" bpm");
            }
        }

        // ---- rhythm
        if (irregular) {
            o.items.add(new Item("Rhythm timing", (r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong)) ? "AF-like pattern" : "inconclusive", NOTE,
                    "The gaps between beats were uneven. Early beats (very common and usually harmless), missed or doubled detections, movement and poor contact all cause this, and this screen cannot tell them apart. "
                            + ((r.afState == AfScreen.AF_LIKE || (r.rhythm != null && r.rhythm.strong)) ? "The pattern also matches what published screens use to flag atrial fibrillation, so a repeat reading matters. " : "")
                            + "One reading is not a finding: repeat it, still and rested."));
            sum.append(sum.length() > 0 ? ", " : "").append("uneven beat timing that needs repeating");
            o.ask.add("An uneven result that repeats on different days is worth showing to a doctor, together with the saved strip image.");
        // 0.155.0 SAMEWORD begin
        } else if (early155) {
            o.items.add(new Item("Rhythm timing", "regular with early beats", NOTE, "The beat-to-beat timing was regular apart from early beats. Early beats are common; a short recording can miss a rhythm that comes and goes. Repeat it, still and rested.")); o.ask.add("Early beats that show on repeat readings, or that you feel often, are worth showing to a doctor, together with the saved strip image.");
            sum.append(sum.length() > 0 ? ", " : "").append("regular beat timing with early beats");
        // 0.155.0 SAMEWORD end
        } else if (regular) {
            String d = "";
            if (r.af != null && r.af.dash != null && r.af.window > 0) {
                // the AF screen's own three measures on its verdict window (AfScreen.dash), against its own limits
                double[] x = r.af.dash;
                double lo = x[3] - 1.96 * x[4], hi = x[3] + 1.96 * x[4];
                int met = (x[0] > 0.1 ? 1 : 0) + (x[1] > 0.7 ? 1 : 0) + (x[5] > 0.5 ? 1 : 0);
                d = String.format(Locale.US, " (last %d clean beats: beat-to-beat change %.1f%% of the beat interval, AF-like is above 10%%; spread of interval lengths %.2f, AF-like is above 0.70; turning points %d, AF-like is %.0f to %.0f. The published screen needs all three, and this reading meets %d of 3)",
                        r.af.window, x[0] * 100.0, x[1], (int) Math.round(x[2]), lo, hi, met);
            }
            o.items.add(new Item("Rhythm timing", "steady", OK,
                    "The beat-to-beat timing was steady" + d + ". That is the pattern of a normal sinus rhythm, but timing alone cannot confirm it: it says nothing about the shape of the beats, and a short recording can miss a rhythm that comes and goes."));
            sum.append(sum.length() > 0 ? ", " : "").append("steady beat timing");
        } else {
            // was: o.items.add(new Item("Rhythm timing", r.shapeBlocked && r.blockedUneven ? "inconclusive" : "not judged", LIMITED,      // 0.151.0 HRFIX (was)
            if (r.hrGuard != null) o.items.add(new Item("Rhythm timing", "not judged", NOTE, r.hrGuard)); else o.items.add(new Item("Rhythm timing", r.shapeBlocked && r.blockedUneven ? "inconclusive" : "not judged", LIMITED,      // 0.151.0 HRFIX
                    r.shapeBlocked && r.blockedUneven ? "The beat gaps were uneven and " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape. Movement or poor contact can cause both, and so can early beats or an irregular rhythm, so no rhythm word is given. A stiller hold with steady finger contact is the next step."
                    : r.shapeBlocked ? "The signal was not clean enough to judge the rhythm: " + r.shapeOdd + " of the last " + r.shapeBeats + " beats had an odd shape. A stiller hold with steady finger contact usually fixes that."
                    : "There were not enough clean beats in a row to judge the rhythm. A longer, stiller hold usually fixes that."));
        }

        // ---- early beats
        // was: if (r.early > 0) {      // 0.155.0 EARLYSAME (was)
        if (EcgReport.earlyCount148(r) > 0) {      // 0.155.0 EARLYSAME
            // was: o.items.add(new Item("Early beats", String.valueOf(r.early), NOTE,      // 0.155.0 EARLYSAME (was)
            o.items.add(new Item("Early beats", String.valueOf(EcgReport.earlyCount148(r)), NOTE,      // 0.155.0 EARLYSAME
                    "Beats that came clearly sooner than the pattern. Occasional early beats are very common in healthy people and are usually harmless; they become worth a conversation if they are frequent, you feel them as skipped beats, or they come with symptoms."));
        } else {
            // was: o.items.add(new Item("Early beats", "0", OK, "No beats arrived clearly early in the clean stretches."));      // 0.151.0 SAFELINE (was)
            o.items.add(new Item("Early beats", "0", r.hrGuard != null ? LIMITED : OK, "None were counted in the clean stretches. Some can be missed."));      // 0.151.0 SAFELINE
        }

        // ---- HRV
        computeHrv(r, o);
        if (EcgReport.hrvShown(r)) {      // 0.122.0: regular rhythm, not the AF regime, 30 NN pairs over 30 s (was !inconclusive)
            String v = Math.round(r.rmssd) + " ms RMSSD" + (Double.isNaN(o.sdnnMs) ? "" : ", " + Math.round(o.sdnnMs) + " ms SDNN");
            String ref = HRV_REF;      // 0.117.0 (B1): no population judgement for this reading
            if (o.settling) {
                o.items.add(new Item("Heart rate variability", v, LIMITED, ref
                        + " Your rate was still settling during this recording, and variability is temporarily suppressed for a while after activity, so this number cannot be compared with your usual. Measure again at complete rest, seated, forearm supported."));
                sum.append(sum.length() > 0 ? "; " : "").append("variability not comparable while the rate was settling");
            } else if (r.rmssd <= 75) {
                o.items.add(new Item("Heart rate variability", v, OK, ref));
                sum.append(sum.length() > 0 ? "; " : "").append("heart-rate variability ").append(Math.round(r.rmssd)).append(" ms, judged against your own usual");
            } else {
                o.items.add(new Item("Heart rate variability", v, NOTE, ref + " Yours is above 75 ms. In a short reading that usually comes from mis-detected beats or an uneven rhythm: read the rhythm word."));
            }
        }

        // ---- QT
        EcgIntervals.Result q = r.qt;
        boolean useBands = EcgReport.okBands(r.qtBands) >= 2 && (q == null || q.status != EcgIntervals.Status.OK);
        double qtcHead = Double.NaN, qtHead = Double.NaN, spread = Double.NaN;
        if (useBands) {
            List<Double> f = new ArrayList<>();
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (EcgIntervals.Band bd : r.qtBands) {
                if (bd.res.status != EcgIntervals.Status.OK) continue;
                f.add(bd.res.qtcFMs);
                lo = Math.min(lo, bd.res.qtcFMs); hi = Math.max(hi, bd.res.qtcFMs);
            }
            java.util.Collections.sort(f);
            qtcHead = f.get(f.size() / 2);
            spread = hi - lo;
        } else if (EcgReport.qtReliable(q)) {      // 0.109.0 (X7-3): the same QT gate as the tile, the QT card and the own-range card (was status OK alone)
            qtcHead = q.qtcFMs;
            qtHead = q.qtMs;
        }
        if (!Double.isNaN(qtcHead)) {
            MetricMeaning mq = MetricMeaning.qtcFor(female);
            // was: double qtc = mq.forRange(qtcHead), lim = mq.high;      // 0.122.0: compared as QTc + lead-I offset with the limit of the sex set in the app      // 0.155.0 SEGFIX (was)
            double qEst = mq.forRange(qtcHead, r.leadI155), qtc = mq.forHigh(qtcHead, r.leadI155), lim = mq.high;      // 0.122.0: compared as QTc + lead-I offset with the limit of the sex set in the app      // 0.155.0 SEGFIX
            String v = Math.round(qtcHead) + " ms corrected" + (useBands ? " (middle of " + EcgReport.okBands(r.qtBands) + " heart-rate bands, spread " + Math.round(spread) + " ms)" : " (QT " + Math.round(qtHead) + " ms)");
            // was: String base = MetricMeaning.QTC_REF + " " + String.format(Locale.UK, "Compared as %d ms (this reading plus %.1f ms: lead I through this strap reads QTc about that much shorter than a 12-lead, public PTB-XL records) against the %s limit of %.0f ms. ",      // 0.155.0 SEGFIX (was)
            String base = MetricMeaning.QTC_REF + " " + (r.leadI155 ? String.format(Locale.UK, "With wrist and ankle together it would be about %d ms, an estimate (this reading plus %.0f ms: on your own runs with both at once, the wrist read QT about that much short). ",      // 0.155.0 SEGFIX
                    // was: Math.round(qtc), mq.leadOffset, female ? "women's" : "men's", lim);      // REV122: no rounded sum in words (a 441.3 ms reading printed '441 ms plus 8 ms' compared as 450: a wrong sum on about 3 readings in 10)      // 0.117.0 (B1): one QTc range text; 0.122.0: + the offset sentence      // 0.155.0 SEGFIX (was)
                    Math.round(qEst), mq.leadOffset) : "") + String.format(Locale.UK, "Checked as %d ms against the %s limit of %.0f ms: this reading plus %.1f ms, the larger step from public records, to be on the safe side. ", Math.round(qtc), female ? "women's" : "men's", lim, LeadEstimate.QTC_SAFE);      // 0.155.0 SEGFIX
            base += QTC_CHEST147;      // 0.147.0 QTC: the chest-strap comparison, as MetricMeaning's QTc range (FIX-B NEEDS, optional)
            { String lag = qtLagNote148(r.hrMove2m148); if (!lag.isEmpty()) base += lag + " "; }      // 0.148.0 F: QT lags a change of heart rate (Malik 2008)
            if (qtc >= 500) {
                o.items.add(new Item("Corrected QT (Fridericia)", v, NOTE, base + "Yours is well above the usual limit. Take the reading again; if a repeat shows the same, show the reports to a doctor and ask for a 12-lead ECG with a measured QT: this device is not accurate enough to tell."));
                sum.append(sum.length() > 0 ? "; " : "").append("a corrected QT well above the usual limit on this single-lead method");
                o.ask.add("If a repeat reading shows the same, ask for a 12-lead ECG with a measured QT, and mention any medicines or supplements you take.");
            } else if (qtc >= lim) {
                // was: o.items.add(new Item("Corrected QT (Fridericia)", v, NOTE, base + "That is at or above the usual upper limit for " + (female ? "women" : "men") + ", within this method's error of normal. A repeat on another day, and a 12-lead ECG, would settle it."));      // 0.148.0 F (was)
                o.items.add(new Item("Corrected QT (Fridericia)", v, NOTE, base + qtcAtLimit148(qtc, lim, female)));      // 0.148.0 F: FIX ROUND S4 (REVIEW148C SHOULD-4): the words follow the 25 ms single-lead band (over the limit only when more than 25 ms over)
                // was: sum.append(sum.length() > 0 ? "; " : "").append("a corrected QT near the upper limit on this single-lead method");      // 0.148.0 F (was)
                sum.append(sum.length() > 0 ? "; " : "").append(qtc > lim + MetricMeaning.QTC_BAND ? "a corrected QT more than 25 ms over the upper limit on this single-lead method" : "a corrected QT near the upper limit on this single-lead method");      // 0.148.0 F: FIX ROUND S4 (REVIEW148C SHOULD-4)
                // was: o.ask.add(String.format(Locale.UK, "If this stays at or above %.0f ms on repeat readings (after the app's %.1f ms lead offset), ask for a 12-lead ECG with a measured QT.", lim, mq.leadOffset));      // 0.155.0 SEGFIX (was)
                o.ask.add(String.format(Locale.UK, "If this stays at or above %.0f ms on repeat readings (after the app adds %.1f ms, to be on the safe side), ask for a 12-lead ECG with a measured QT.", lim, LeadEstimate.QTC_SAFE));      // 0.155.0 SEGFIX
            // was: } else if (qtc > 390) {      // 0.155.0 RVFIX (was)
            } else if (qEst > 390) {      // 0.155.0 RVFIX
                o.items.add(new Item("Corrected QT (Fridericia)", v, OK, base + "That is inside the usual range."));
                sum.append(sum.length() > 0 ? "; " : "").append("a corrected QT of ").append(Math.round(qtcHead)).append(" ms, inside the usual range");
            } else {
                o.items.add(new Item("Corrected QT (Fridericia)", v, NOTE, base
                        // was: + "Yours is at or below the short limit. That cannot be called a short QT from this device: single-lead tangent readings can sit a few tens of milliseconds away from a 12-lead measurement, and the direction of that error varies between studies. True short QT is rare. Only a 12-lead ECG can say whether it is real."      // 0.150.0 T (was)
                        + "Yours is at or below 390 ms, which the 2009 statement calls short; about 1 in 8 healthy men in their 50s read this low on a 12-lead ECG. That cannot be called a short QT from this device: single-lead tangent readings can sit a few tens of milliseconds away from a 12-lead measurement, and the direction of that error varies between studies. True short QT is rare. Only a 12-lead ECG can say whether it is real."      // 0.150.0 T: P1-4: level stays NOTE (PTB-XL strictly normal men 50-59: 12.9 % at 390 or less)
                        + (useBands ? " The corrected value stayed within " + Math.round(spread) + " ms across heart rates, which suggests a steady measurement offset rather than noise." : "")));
                sum.append(sum.length() > 0 ? "; " : "").append("a corrected QT of ").append(Math.round(qtcHead)).append(" ms, at the low end, which this single-lead method cannot call short or normal");
                o.ask.add("If you want the QT question settled, ask for a 12-lead ECG with a measured QT.");
            }
        } else if (EcgReport.qtVetoed(q)) {      // 0.109.0 (X7-3): QT not reliable -> no corrected QT in the impression (K7: 14 of 33 such reports still stated one)
            o.items.add(new Item("Corrected QT (Fridericia)", "not reliable", LIMITED,
                    "The averaged-beat table did not accept this reading's QT (" + EcgReport.qtVetoWhyText(q.seg) + "), so no corrected QT is given or compared with the limits. A stiller, longer hold usually gives a measurable T wave."));
        } else if (q != null) {
            o.items.add(new Item("Corrected QT (Fridericia)", "not measured", LIMITED, q.reason.isEmpty()
                    // was: ? "Not enough clean beats or a clear T wave." : "Not measured: " + q.reason + "."));      // 0.151.0 QTRULE (was)
                    ? "It " + SafeWords151.QT_MISSING + " It needs clean beats and a clear T wave." : "It " + SafeWords151.QT_MISSING + " Why: " + q.reason + "."));      // 0.151.0 QTRULE
        }

        // ---- signal quality
        o.items.add(new Item("Signal quality", g.letter + " (" + g.word + ")", g.letter <= 'B' ? OK : NOTE,
                "Grade " + g.letter + " means " + Math.round(g.fraction * 100) + "% of the recording was clean enough to measure. "
                        + (g.letter <= 'B' ? "The numbers above rest on plenty of clean beats." : "Treat the numbers above as a guide and repeat with a longer, stiller hold.")));

        o.summary = sum.length() == 0 ? "" : "Research-only impression: " + sum + ". "
                + "These are measurements compared with published reference ranges, not a diagnosis.";
        o.ask.add(0, "If you ever feel palpitations, dizziness, fainting, chest pain or breathlessness, get medical advice whatever this report says.");
        return o;
    }


    /** Heart rate over the first and last 45 s of clean beats; "settling" when it fell by 12 bpm or more. */
    static void trend(EcgR16Analyzer.Result r, Result o) {
        if (r.rrMs == null || r.rrTimeS == null || r.rrMs.length < 40 || r.rrTimeS.length != r.rrMs.length) return;
        double t0 = Double.MAX_VALUE, t1 = -Double.MAX_VALUE;
        for (int i = 0; i < r.rrMs.length; i++) {
            if (r.rrBad != null && i < r.rrBad.length && r.rrBad[i]) continue;
            t0 = Math.min(t0, r.rrTimeS[i]);
            t1 = Math.max(t1, r.rrTimeS[i]);
        }
        if (t1 - t0 < 120) return;
        List<Double> a = new ArrayList<>(), b = new ArrayList<>();
        for (int i = 0; i < r.rrMs.length; i++) {
            if (r.rrBad != null && i < r.rrBad.length && r.rrBad[i]) continue;
            if (r.rrTimeS[i] <= t0 + 45) a.add(r.rrMs[i]);
            else if (r.rrTimeS[i] >= t1 - 45) b.add(r.rrMs[i]);
        }
        if (a.size() < 20 || b.size() < 20) return;
        o.hrStart = 60000.0 / med(a);
        o.hrEnd = 60000.0 / med(b);
        o.settling = o.hrStart - o.hrEnd >= 12.0;
    }

    private static double med(List<Double> v) {
        List<Double> c = new ArrayList<>(v);
        java.util.Collections.sort(c);
        return c.get(c.size() / 2);
    }

    /** SDNN and pNN50 from the clean intervals (those not touching an odd-shaped beat and within 30% of the median). */
    static void computeHrv(EcgR16Analyzer.Result r, Result o) {
        if (EcgR16Analyzer.USE_X11_RULES) {      // 0.109.0 (X7-13, X11 H1): the report's one NN set (was a third set: within 30 % of the median); 0.122.0: NnFilter.sdnnOk (60 kept over 60 s, was 30 kept)
            if (r.nn == null || !NnFilter.sdnnOk(r.nn)) return;
            o.sdnnMs = r.nn.sdnn; o.pnn50 = r.nn.pnn50;
            return;
        }
        double[] rr = EcgReport.cleanRr(r);
        if (rr.length < 30) return;
        double med = EcgReport.median(rr);
        List<Double> ok = new ArrayList<>();
        for (double v : rr) if (v > 0.7 * med && v < 1.3 * med) ok.add(v);
        if (ok.size() < 30) return;
        double mean = 0;
        for (double v : ok) mean += v;
        mean /= ok.size();
        double s = 0;
        for (double v : ok) s += (v - mean) * (v - mean);
        o.sdnnMs = Math.sqrt(s / (ok.size() - 1));
        int over = 0, n = 0;
        for (int i = 1; i < ok.size(); i++) {
            n++;
            if (Math.abs(ok.get(i) - ok.get(i - 1)) > 50) over++;
        }
        o.pnn50 = n == 0 ? Double.NaN : 100.0 * over / n;
    }

    static String capitalise(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Source list for the footer of the report. */
    public static final List<String> SOURCES = Arrays.asList(
            "Task Force of the ESC and NASPE (1996). Heart rate variability: standards of measurement, physiological interpretation and clinical use. Circulation 93:1043-1065.",
            "Nunan D, Sandercock GR, Brodie DA (2010). A quantitative systematic review of normal values for short-term heart rate variability in healthy adults. Pacing Clin Electrophysiol 33:1407-1417.",
            "Shaffer F, Ginsberg JP (2017). An overview of heart rate variability metrics and norms. Front Public Health 5:258 (Table 6).",
            "Voss A, Schroeder R, Heitmann A, Peters A, Perz S (2015). Short-term heart rate variability: influence of gender and age in healthy subjects. PLoS ONE 10:e0118308.",      // 0.150.0 T: N5: the source HRV_REF now cites
            "Rautaharju PM, Surawicz B, Gettes LS (2009). AHA/ACCF/HRS recommendations for the standardization and interpretation of the electrocardiogram, Part IV: the ST segment, T and U waves, and the QT interval. Circulation 119:e241-e250.",
            "Kusumoto FM, Schoenfeld MH, Barrett C, et al. (2019). 2018 ACC/AHA/HRS guideline on the evaluation and management of patients with bradycardia and cardiac conduction delay. J Am Coll Cardiol 74:e51-e156.",      // 0.150.0 T: P1-2 / P2-5: the sources the heart-rate and QTc words now cite
            "Rijnbeek PR, van Herpen G, Bots ML, et al. (2014). Normal values of the electrocardiogram for ages 16-90 years. J Electrocardiol 47:914-921.",      // 0.150.0 T: P1-2 / P2-5: the sources the heart-rate and QTc words now cite
            "Fridericia LS (1920). Die Systolendauer im Elektrokardiogramm bei normalen Menschen und bei Herzkranken. Acta Med Scand 53:469-486.",
            "Laguna P, Mark RG, Goldberger AL, Moody GB (1997). A database for evaluation of algorithms for measurement of QT and other waveform intervals in the ECG. Computers in Cardiology 24:673-676 (PhysioNet QT Database).",
            "Dash S, Chon KH, Lu S, Raeder EA (2009). Automatic real time detection of atrial fibrillation. Ann Biomed Eng 37:1701-1709.",
            "Richman JS, Moorman JR (2000). Physiological time-series analysis using approximate entropy and sample entropy. Am J Physiol Heart Circ Physiol 278:H2039-H2049.");
}
