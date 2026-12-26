package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (Q) wording (agent ECGDELIN C, G): QT / QTc 'typical error 12 ms' -> median about 11 ms, some readings much further off; the QTc range's strap / chest-strap sentence: the gap depends on how the T-wave end is measured and which device is closer to a 12-lead is not known (was: the strap reads 15 to 26 ms longer).
// FILE VERSION 0.150.0 (22 Dec 2026): (T) reference-range wording from two norms audits (agents NORMSECG P1-1 to P3-10, NORMSBODY N1 to N5 and N7 to N10), text and colour only: heart rate 'usual 50 to 100 at rest' and its low colour edge 50 (was 60; 2018 ACC/AHA/HRS bradycardia guideline); the QRS words name the AHA/ACCF/HRS 2009 110 ms point (QRS edges unchanged, coordinator decision 1); the QTc band text names the reference lead (lead II of the 12-lead) and the opposite-sign Apple Watch study; QTC_REF with the healthy 98th centiles (Rijnbeek 2014) and the short side with ESC 2022; RMSSD / SDNN: study averages (Nunan 2010) and age means (Voss 2015, primary table); the night optical HRV reads 1.0 to 1.55 times a chest strap (median 1.25, 7 nights). No stored value, no analysis and no other colour edge changes.
// FILE VERSION 0.148.0 (21 Dec 2026): (F) QTc: the red edge is the limit + 25 ms (QTC_BAND, the published single-lead agreement band, Hoek et al. Europace 2026), was + 12 ms; QTC_BAND_TEXT on the QTc range (with the H10 / strap gap and the better leads).
// FILE VERSION 0.147.0 (19 Dec 2026): (S6) R height: rises about 30 uV an hour awake while the contact reading stays flat (not contact; cause not settled, probably posture). (PR) PR lowWhy: on his readings lead I reads PR 10-50 ms shorter than lead III and a chest strap as short as lead I. (QTC) QTc: the +8.3 ms offset checked against the strap-vs-chest-strap QT (+15-26 ms) and said why they do not contradict. (TN) one name: Strap HRV.
// FILE VERSION 0.147.0 (19 Dec 2026): (T2) the strap HRV rule in words is StrapBeatCheck.HRV_RULE (the last 31 kept beat intervals, rounded, a new value every 15 beats, the first after about 31 beats; within about 1 ms of a chest strap on clean readings): the superseded '31 adjacent-pair differences from B, beat B + 32 + D119' text replaced. Also the PR range says 'PR probably reads short on the wrist lead (a chest strap reads it short too)' before its +10 ms offset, as the report's PR note.
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 3 + 4): (1) leadOffset: lead I from wrist to finger reads intervals shorter than the 12-lead global values the adult limits are
//   made for; PTB-XL lead I through the strap chain (EcgIntervals + W1Beats + 0.40 Hz pole + his wrist noise) against 12SL global: QTcF -8.3 ms (178 records), QRS -10 ms (453), PR -10 ms (55).
//   The value shown stays as measured; ReadingSummary and EcgOpinion compare value + leadOffset with the limits and say so. QTc limit by sex (qtcFor: 450 men, 460 women).
//   (2) RMSSD / SDNN texts describe the NN rules of 0.109.0 (32 % neighbour rule, early-beat pairs and runs, run edges; was "20 %" and "30 % of the median") and the 0.122.0 minimum sizes;
//   the RMSSD uncertainty text is the NSRDB short-reading scatter (was the app-vs-strap agreement on the same beats).
// FILE VERSION 0.117.0 (6 Dec 2026, U1): NEW. The meaning layer: one entry for every heart, ECG, HRV and rhythm number the app shows (id, label, unit), with
//   what it means, how this wrist strap (lead I: left wrist under the band, right fingertip on the clasp) measures it and where that is weak, the usual adult range
//   as used in ECG practice (labelled "usual adult range", never a diagnosis; where there is no firm range the text says so and the bounds are NaN), what moves it,
//   the strap's typical uncertainty (numbers from the 0.116.0 accuracy audit and the report's own validation lines), when to repeat and the standard safety line.
//   Pure Java (no Android), so the wording is reviewable and tested. ReadingSummary judges a reading with it; rows() gives the tap-to-explain sheet in Explain's style.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) QTC_REF, one text for the QTc adult range (this sheet, Explain.trend("QTc"), EcgOpinion): 390 to 450 ms for men and 390 to 460 ms for women
//   on a 12-lead (AHA/ACCF/HRS 2009), this lead can read tens of ms away, compare mainly with your own usual, one value outside is a reason to repeat. RMSSD range "in the 50s" (was "at 53").
// FILE VERSION 0.117.0 (6 Dec 2026): (review) heart rate's red low edge 40 bpm (was 50: 40 to 49 at rest is common in fit adults and the doctor row asks only about a slow rate with symptoms);
//   PR is never red (no red edges): on a wrist lead the P onset is weak, so a short PR is most often a measuring limit and a steady one would confirm itself. PR highWhy direction fixed.

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class MetricMeaning {

    // ------------------------------------------------------------------ ids (stable: stored nowhere yet, used by the sheets and the summary)
    static final String HR = "hr", RMSSD = "rmssd", SDNN = "sdnn", PNN50 = "pnn50", SD12 = "sd12", RHYTHM = "rhythm", EARLY = "early", GRADE = "grade", NOISE = "noise",
            R = "r", P = "p", T = "t", ST60 = "st60", PR = "pr", QRS = "qrs", QT = "qt", QTC = "qtc", QTCB = "qtcb", TPTE = "tpte", PAT = "pat", EDR = "edr",
            STRAP_HR = "strap_hr", STRAP_HRV = "strap_hrv", RHR_NIGHT = "rhr_night", HRV_NIGHT = "hrv_night";

    /** The standard safety line, word for word as Explain.dayGrid() has it. */
    static final String SAFETY = "Chest pain, fainting or a racing or very irregular heartbeat needs medical help, not this page.";

    /** 0.117.0 (B1): the QTc adult range in one text (MetricMeaning QTc range, the last sentence of Explain.trend("QTc"), the base of EcgOpinion's QTc item). */
    // was: static final String QTC_REF = "Usual adult range on a 12-lead ECG: 390 to 450 ms for men and 390 to 460 ms for women (AHA/ACCF/HRS 2009). "      // 0.150.0 T (was)
    static final String QTC_REF = "On a 12-lead ECG the AHA/ACCF/HRS 2009 statement calls a QTc of 450 ms or more long for men and 460 ms or more long for women, and 390 ms or less short; in healthy people in their 50s, 98 in 100 men read under about 449 ms and 98 in 100 women under about 456 ms (Fridericia; Rijnbeek 2014, 13,354 Dutch adults). "      // 0.150.0 T: P2-5: the statement's long and short points, and the healthy 98th centiles at 50-59 (Rijnbeek 2014 Table 2: QTcF men 449, women 456)
            + "This is one lead from wrist to finger and can read tens of ms away from a 12-lead, so compare mainly with your own usual; one value outside the range is a reason to repeat, not a result.";

    final String id, label, unit;
    /** The name inside a summary sentence (label unless set, e.g. "QTc" for "Corrected QT (QTc, Fridericia)"). */
    String say;
    String meaning = "", strap = "", range = "", rangeShort = "", moves = "", repeat = "", doctor = "", uncText = "", explainedBy = "", noRange = "";
    /** Usual adult range edges in {@link #unit} (inside = low <= v <= high); NaN = no edge on that side. */
    double low = Double.NaN, high = Double.NaN;
    /** RED edges: RED only when v < redLow or v > redHigh; NaN = never RED on that side. Set beyond the adult range by the strap's uncertainty unless noted. */
    double redLow = Double.NaN, redHigh = Double.NaN;
    /** 0.122.0: added to the value before it is compared with the usual adult range (lead I reads this much shorter than the 12-lead global value; PTB-XL through the strap chain). 0 = none. */
    double leadOffset = 0;
    /** 0.122.0: the value compared with the adult range (shown value + leadOffset). */
    // was: double forRange(double v) { return v + leadOffset; }      // 0.155.0 SEGFIX (was)
    double forRange(double v) { return forRange(v, true); }      // 0.155.0 SEGFIX
    double forHigh(double v, boolean leadI) { return LeadEstimate.limit(id, v, leadI); }      // against the upper limits      // 0.155.0 RVFIX
    double forRange(double v, boolean leadI) { return LeadEstimate.of(id, v, leadI); }      // leadOffset is the usual step, for the words; LeadEstimate holds the rule and where it comes from      // 0.155.0 SEGFIX
    /** Typical uncertainty of one reading on this strap: absolute (unit) and relative (fraction of the value); the larger applies. */
    double unc = 0, uncRel = 0;
    /** Own-band sanity: a band wider than this (unit), or with p90 / p10 above maxBandRatio, is not used as "your usual". NaN = no check. */
    double bandMaxWidth = Double.NaN, maxBandRatio = Double.NaN;
    /** Decimals for display. */
    int dec = 0;
    /** Plain words for the side of an adult edge: why a value past it is most often the method on this strap (shown before the safety advice). */
    String lowWhy = "", highWhy = "";

    private MetricMeaning(String id, String label, String unit) { this.id = id; this.label = label; this.unit = unit; this.say = label; }

    boolean hasRange() { return !Double.isNaN(low) || !Double.isNaN(high); }
    boolean canBeRed() { return !Double.isNaN(redLow) || !Double.isNaN(redHigh); }
    /** The uncertainty at value v: max(absolute, relative x |v|). */
    double uncAt(double v) { return Math.max(unc, Double.isNaN(v) ? 0 : Math.abs(v) * uncRel); }

    /** Value with its unit, e.g. "66 bpm", "0.50 mV". */
    String fmt(double v) { return Double.isNaN(v) ? "not measured" : num(v) + (unit.isEmpty() ? "" : (unit.equals("%") ? "" : " ") + unit); }
    String num(double v) { return String.format(Locale.UK, "%." + dec + "f", v); }

    // ------------------------------------------------------------------ the sheet behind a number (Explain style)
    static final String RANGE_H = "USUAL ADULT RANGE", STRAP_H = "ON THIS STRAP", MOVES_H = "WHAT MOVES IT", REPEAT_H = "WHEN TO REPEAT", DOCTOR_H = "WHEN TO TALK TO A DOCTOR";

    /** Rows {heading, text} for the tap-to-explain sheet; {@code yours} (may be null or empty): the ReadingSummary line of this reading, shown first. */
    String[][] rows(String yours) {
        List<String[]> r = new ArrayList<>();
        if (yours != null && !yours.isEmpty()) r.add(new String[] { "THIS READING", yours });
        r.add(new String[] { Explain.WHAT, meaning });
        r.add(new String[] { RANGE_H, range });
        r.add(new String[] { STRAP_H, strap + (uncText.isEmpty() ? "" : " " + uncText) });
        if (!moves.isEmpty()) r.add(new String[] { MOVES_H, moves });
        if (!repeat.isEmpty()) r.add(new String[] { REPEAT_H, repeat });
        if (!doctor.isEmpty()) r.add(new String[] { DOCTOR_H, doctor });
        return r.toArray(new String[0][]);
    }

    // ------------------------------------------------------------------ registry
    private static final Map<String, MetricMeaning> BY_ID = new LinkedHashMap<>();
    static MetricMeaning get(String id) { MetricMeaning m = BY_ID.get(id); if (m == null) throw new IllegalArgumentException("no metric " + id); return m; }
    static List<MetricMeaning> all() { return Collections.unmodifiableList(new ArrayList<>(BY_ID.values())); }
    private static MetricMeaning add(String id, String label, String unit) { MetricMeaning m = new MetricMeaning(id, label, unit); BY_ID.put(id, m); return m; }

    // 0.148.0 F begin
    /** 0.148.0 (F, agent LITECG option 1): a QTc is called over its limit (red) only when it is more than this past it: the published agreement band of a single wrist lead
     // was: *  with a 12-lead QTc (Hoek et al., Europace 2026, doi 10.1093/europace/euag105.072: smartwatch lead I QTcF -9.5 ms, 95 % limits -34 to +15 ms, 22 healthy adults, core lab;      // 0.150.0 T (was)
     *  with lead II of a 12-lead ECG (Hoek et al., Europace 2026, doi 10.1093/europace/euag105.072: smartwatch lead I QTcF -9.5 ms, 95 % limits -34 to +15 ms, 22 healthy adults, core lab;      // 0.150.0 T: P1-3: the study's reference was lead II of the 12-lead
     *  other wrist studies -43 to +22 ms) instead of the 12 ms typical error; on his own readings the strap / H10 QT gap depends on how the T end is measured (strap minus H10 +34 ms with the app's tangent, +2 / +10 ms with NeuroKit2 prominence; which device is nearer a 12-lead is open; EcgOpinion.QTC_CHEST147). */      // 0.149.0 Q: agent ECGDELIN G
     // was: *  other wrist studies -43 to +22 ms) instead of the 12 ms typical error; on his own readings the strap reads QT 15-26 ms longer than the H10 chest strap (EcgOpinion.QTC_CHEST147). */      // 0.149.0 Q (was)
    static final double QTC_BAND = 25;
    /** FIX ROUND NIT-3 (REVIEW148C): the band text no longer repeats 'the strap reads QT 15 to 26 ms longer than a chest strap' (the QTc range says it in its 0.147.0 sentence). */
    // was: static final String QTC_BAND_TEXT = "A single wrist lead agrees with a 12-lead QTc only within about 25 ms either way (Hoek et al., Europace 2026: a smartwatch's lead I read 9.5 ms shorter on average, 95 % limits -34 to +15 ms; other wrist studies differ more), so the app calls a QTc over the limit only when it is more than 25 ms over. An ankle or chest lead reads QT closer to the 12-lead than lead I (same study: -4.9 ms on a lower-body lead II, -0.2 ms on a chest lead).";      // 0.150.0 T (was)
    static final String QTC_BAND_TEXT = "A single wrist lead agrees with a 12-lead QT only within about 25 ms either way (Hoek et al., Europace 2026: in 22 healthy young adults a smartwatch's lead I read QTc 9.5 ms shorter than lead II of a 12-lead ECG, 95 % limits -34 to +15 ms). The direction differs between devices: in 99 people with long-QT syndrome an Apple Watch's lead I read 22 ms longer than the 12-lead's lead I (van Steijn et al., EHJ Digital Health 2026). So the app calls a QTc over the limit only when it is more than 25 ms over. A lead on the lower body or the chest reads QT closer to the 12-lead than lead I (Hoek: -4.9 ms on the lower abdomen, -0.2 ms at V2).";      // 0.150.0 T: P1-3: reference lead II, 22 healthy young adults, the opposite-sign study named (QTC_BAND stays 25)
    // 0.148.0 F end
    /** Women's QTc upper edge differs; every other entry is the same for both. */
    static MetricMeaning qtcFor(boolean female) {
        MetricMeaning b = get(QTC);
        if (!female) return b;
        MetricMeaning w = new MetricMeaning(b.id, b.label, b.unit); w.say = b.say;
        w.meaning = b.meaning; w.strap = b.strap; w.range = b.range; w.moves = b.moves; w.repeat = b.repeat; w.doctor = b.doctor; w.uncText = b.uncText; w.explainedBy = b.explainedBy; w.noRange = b.noRange;
        w.low = b.low; w.redLow = b.redLow; w.unc = b.unc; w.uncRel = b.uncRel; w.bandMaxWidth = b.bandMaxWidth; w.maxBandRatio = b.maxBandRatio; w.lowWhy = b.lowWhy; w.highWhy = b.highWhy; w.dec = b.dec; w.leadOffset = b.leadOffset;      // 0.122.0
        // was: w.high = 460; w.redHigh = 460 + b.unc; w.rangeShort = "390 to 460 ms for women";      // 0.148.0 F (was)
        w.high = 460; w.redHigh = 460 + QTC_BAND; w.rangeShort = "390 to 460 ms for women";      // 0.148.0 F: the same 25 ms band
        return w;
    }

    static {
        MetricMeaning m;

        m = add(HR, "Heart rate", "bpm");
        m.meaning = "How many times the heart beats in a minute, counted from the gaps between the tall R spikes of the clean beats.";
        m.strap = "Beat timing is the strongest thing this lead measures: the R spike is sharp from wrist to fingertip. Movement or a lifted finger removes beats rather than shifting them.";
        m.uncText = "Typical uncertainty about 1 bpm: in a 79 s check every beat matched a chest strap within 6 ms (79 of 79).";
        // was: m.range = "At rest 60 to 100 bpm is the usual adult range. 50 to 59 is common in rested or fit adults and is not a concern on its own.";      // 0.150.0 T (was)
        m.range = "At rest 50 to 100 bpm is the usual adult range (the 2018 ACC/AHA/HRS guideline calls under 50 a slow rate; older texts say 60 to 100). In large healthy groups in their 50s, 96 in 100 sit between about 48 and 94 bpm (Rijnbeek 2014), and about 1 in 5 healthy men sit below 60 (PTB-XL, ECGs read as normal).";      // 0.150.0 T: P1-2: 2018 ACC/AHA/HRS bradycardia guideline (Kusumoto 2019); Rijnbeek 2014 men 50-59 2nd-98th 48-94; PTB-XL men 50-59 22.9 % under 60
        // was: m.rangeShort = "60 to 100 bpm at rest"; m.low = 60; m.high = 100; m.unc = 1;      // 0.150.0 T (was)
        m.rangeShort = "50 to 100 bpm at rest"; m.low = 50; m.high = 100; m.unc = 1;      // 0.150.0 T: P1-2: the low colour edge 50 (was 60), coordinator decision 2 (2018 ACC/AHA/HRS bradycardia guideline); redLow 40 / redHigh 101 unchanged
        // was: m.redLow = 40; m.redHigh = 100 + m.unc;      // 40 to 59 stays amber at most (common at rest in fit adults); under 40, or above 100 by more than the 1 bpm uncertainty: red only when confirmed (ReadingSummary.CONFIRM)      // 0.150.0 T (was)
        m.redLow = 40; m.redHigh = 100 + m.unc;      // 40 to 49 stays amber at most (common at rest in fit adults); under 40, or above 100 by more than the 1 bpm uncertainty: red only when confirmed (ReadingSummary.CONFIRM)      // 0.150.0 T: P1-2: the comment follows the low edge 50
        m.lowWhy = "A slow rate at rest is common when rested or fit.";
        m.highWhy = "Movement, caffeine, a meal, stress, heat or just having stood up are the usual reasons for a fast rate in a seated reading.";
        m.moves = "Up: standing, a meal (about 12 bpm for some hours), caffeine, alcohol the night before, a short night, heat, stress, illness, work or exercise in the last hour, talking. Down: sitting or lying still, slow breathing, being rested, fitness. It also follows the time of day, so your usual is taken from readings at the same time of day.";
        m.repeat = "If you had just moved, eaten, had caffeine or felt rushed: sit still for 5 minutes and take it again.";
        m.doctor = "A resting rate above 100 on repeat readings, or a slow rate with dizziness, fainting or breathlessness, is worth showing to a doctor. " + SAFETY;
        m.explainedBy = "Explain.heartNow (optical), EcgReport.explainSection 'Heart rate', EcgOpinion; none on the ECG ring";
        m.bandMaxWidth = 25;

        m = add(RMSSD, "HRV (RMSSD)", "ms");
        m.meaning = "How much the gap from one beat to the next changes, beat to beat. It mostly reflects the calming (vagal) pull on the heart, which rises and falls with each breath.";
        m.strap = "From the same exact beat times as heart rate, over the clean part of a one to three minute seated reading. Set aside first: gaps next to an odd-shaped beat, gaps more than 32 % away from the median of their two neighbours on each side, an early beat with its pause (and runs of up to 4 early beats), and the first and last gap of each clean stretch. Shown only when the rhythm is Regular or Early beats and at least 30 pairs of clean gaps over 30 seconds are left. A short reading is a snapshot: one missed or extra beat can move it by several ms.";
        m.uncText = "Typical uncertainty: a short stretch of a healthy heart reads about 24 % away from the same 5 minutes at 30 pairs of gaps, 17 % at 90 and 15 % at 120 (2,499 five-minute stretches of the Normal Sinus Rhythm Database); the app's and the strap's own RMSSD on the same beats agree within 0 to 3 ms, which is not this.";
        // was: m.range = "There is no single adult range. Five-minute recordings in healthy adults average 42 ms (usual 19 to 75 ms), and RMSSD falls with age, to about half its value in the 20s by the 50s. Short seated readings in the 50s often sit below 19 ms without meaning anything, so compare only with your own readings at the same time of day.";      // 0.150.0 T (was)
        m.range = "There is no single adult range. Across 15 studies of 5-minute recordings in healthy adults the study averages ran from 19 to 75 ms (overall 42 ms; Nunan 2010). It falls with age: lying down for 5 minutes, men aged 45 to 54 averaged about 23 ms and women about 26 ms, with a wide spread (Voss 2015, KORA study, 393 adults of that age). Short seated readings often sit lower without meaning anything, so compare only with your own readings at the same time of day.";      // 0.150.0 T: N5: 19-75 are study averages (Nunan 2010 Table III via Shaffer and Ginsberg 2017 Table 6); Voss 2015 Table 7 / 5 MEANS (men 45-54 rmssd 23.0 +- 10.9, n 235; women 26.3 +- 13.6, n 158), checked on the paper itself; the unverified medians not used
        // was: m.noRange = "people differ too much for one adult range, and short seated readings in the 50s often sit below the 19 to 75 ms quoted for younger adults";      // 0.150.0 T (was)
        m.noRange = "people differ too much for one adult range, and short seated readings in the 50s often sit below the 5-minute averages at that age (about 23 ms for men and 26 ms for women aged 45 to 54)";      // 0.150.0 T: N5: Voss 2015 means (primary table)
        m.unc = 3; m.maxBandRatio = 6; m.bandMaxWidth = 60;
        m.moves = "Down: alcohol (for a night or more), a short night, a hard shift or exercise in the last hours, illness, stress, caffeine, a faster heart rate, fast or shallow breathing, age. Up: rest, slow relaxed breathing, regular training. On your own readings it ran about 9 to 10 ms at 70 bpm or more and about 30 ms at 58 bpm.";
        m.repeat = "Take readings at the same time of day, seated, after 5 quiet minutes, and judge a week of them, not one.";
        m.doctor = "None for HRV on its own. A very high value in a short reading usually means uneven beat timing: read the rhythm word.";
        m.explainedBy = "Explain.beatToBeat, Explain.trend('ECG HRV'), EcgReport.explainSection 'HRV, RMSSD'";

        m = add(SDNN, "HRV (SDNN)", "ms");
        m.meaning = "The spread of all the beat gaps over the reading, so it carries slow swings as well as the beat-to-beat change.";
        m.strap = "From the same clean beat gaps as RMSSD (the rules there), shown from 60 clean gaps over 60 seconds on a regular rhythm. It grows with the length of the recording, so a one to three minute reading is not comparable with 5-minute or 24-hour values.";
        // was: m.range = "No firm adult range for short readings. Five-minute values in healthy adults average about 50 ms (32 to 93); men aged 45 to 54 average about 37 ms.";      // 0.150.0 T (was)
        m.range = "No firm adult range for short readings. Five-minute values in healthy adults have study averages of about 50 ms (from 32 to 93 across 27 studies; Nunan 2010); men aged 45 to 54 average about 37 ms (Voss 2015).";      // 0.150.0 T: N5: study averages; 37 ms is the Voss 2015 Table 7 mean (36.8 +- 14.6), checked on the paper
        m.noRange = "it depends on the length of the recording";
        m.unc = 3; m.bandMaxWidth = 60;
        m.moves = "As RMSSD, plus slow breathing, a change of posture and any drift in heart rate during the reading.";
        m.explainedBy = "EcgReport parameter table only";

        m = add(PNN50, "HRV (pNN50)", "%");
        m.meaning = "The share of beat-to-beat changes larger than 50 ms.";
        m.strap = "From the same clean gaps as RMSSD. With a low RMSSD it is often 0 %, which is normal at a resting rate in the 60s.";
        // was: m.range = "No firm adult range for short readings; men aged 45 to 54 average about 6 % over 5 minutes.";      // 0.150.0 T (was)
        m.range = "No firm adult range for short readings; men aged 45 to 54 average about 6 % over 5 minutes (Voss 2015).";      // 0.150.0 T: N5: the source named; Voss 2015 Table 7 mean pNN50 0.06 (checked on the paper)
        m.noRange = "it is often 0 % in short seated readings"; m.dec = 1;
        m.explainedBy = "EcgReport parameter table only";

        m = add(SD12, "Steadiness plot (SD1 / SD2)", "ms");
        m.meaning = "SD1 is how much a gap differs from the one before (short term, mostly breathing; it is RMSSD divided by 1.41). SD2 is the slower swing.";
        m.strap = "Drawn from the clean beat gaps of the reading.";
        m.range = "No adult range is used; a tight cluster on the line is a steady rhythm.";
        m.noRange = "it is a picture of the rhythm, not a measure with a range";
        m.explainedBy = "EcgReport.rhythmCard caption";

        m = add(RHYTHM, "Rhythm timing", "");
        m.meaning = "Whether the gaps between beats form a steady pattern. It reads beat timing only, never the shape of the beats.";
        m.strap = "From the beat times of the clean part of the reading. The screen (Dash 2009) checks three things together: how much each gap differs from the next (AF-like above 10 %), how unpredictable the pattern is, and how often it turns up and down. A lifted finger, movement or a missed beat can make the gaps look uneven.";
        m.uncText = "Beat timing is good to a few ms; judging AF from timing was unchanged down to about 50 Hz timing in testing.";
        m.range = "Regular is what a normal heart rhythm looks like; in most healthy people the gaps rise and fall a little with each breath.";
        m.noRange = "it is a word, not a number";
        m.moves = "Early beats (more common with caffeine, alcohol, a short night or stress), movement and poor contact all make timing uneven.";
        m.repeat = "Repeat any reading that is not Regular: sit still, forearm on a table, fingers steady, for at least 2 minutes.";
        m.doctor = "A new irregular rhythm that shows again on a repeat reading is worth showing to a doctor. " + SAFETY;
        m.explainedBy = "EcgReport.explainSection 'Rhythm timing', rhythmTile captions; RhythmActivity has none";

        m = add(EARLY, "Early beats", "");
        m.meaning = "Beats that come clearly sooner than the pattern predicts, usually followed by a longer pause.";
        m.strap = "Counted from timing alone, so it cannot say where in the heart they start. A missed or doubled detection can look like one.";
        m.range = "Occasional early beats happen in most healthy adults.";
        m.noRange = "occasional early beats are common";
        m.moves = "Caffeine, alcohol, a short night, stress and illness make them more frequent.";
        m.repeat = "If there are several, repeat the reading sitting still.";
        m.doctor = "Frequent early beats with dizziness, fainting or breathlessness are worth showing to a doctor. " + SAFETY;
        m.explainedBy = "EcgReport.explainSection 'Early beats'";

        m = add(GRADE, "Reading quality", "");
        m.meaning = "How much of the recording was clean enough to measure. It is about the signal, not about the heart.";
        m.strap = "A: at least 80 % of the seconds usable and under 3 % distorted beats. B: 60 % and 6 %. C: 30 % or 25 seconds. D: less, or too noisy to tell beats apart. A reading can grade A and still be noisy between the beats.";
        m.range = "Aim for A or B; only those feed your usual.";
        m.noRange = "it is a grade";
        m.moves = "A still forearm on a table, relaxed fingers flat on the clasp, at least a minute, normal breathing, no talking.";
        m.repeat = "Repeat a C or D reading with a longer, stiller hold.";
        m.explainedBy = "Explain.gradeLine, Explain.ecgReadings, EcgReport.explainSection 'Reading quality'";

        m = add(NOISE, "Noise between beats, 8 to 25 Hz", "\u00b5V"); m.say = "Noise between beats";
        m.meaning = "What is left between the beats in the band where the QRS lives: muscle tension, movement and hum, not heartbeat.";
        m.strap = "The report figure masks each beat and uses a zero-phase filter; the live meter uses a causal filter and reads higher, so only compare like with like.";
        m.uncText = "The app treats about 4 \u00b5V as the smallest spread that means anything on this line.";
        m.range = "No adult range: it belongs to the device and the hold. Only your own usual matters.";
        m.noRange = "it belongs to the device and the hold";
        m.unc = 4; m.bandMaxWidth = 40;
        m.moves = "A tense or clenched hand or forearm (in the app's tests 38 rose to 78 to 114 \u00b5V), a raised arm, vibration, a charger close by, cold dry skin.";
        m.repeat = "Far above your usual: relax the hand, rest the forearm, keep the arm down and take it again.";
        m.explainedBy = "Explain.noiseBands, Explain.trend('Signal noise'), EcgReport.noiseLine";

        m = add(R, "R wave height", "mV");
        m.meaning = "The height of the main spike of your averaged beat.";
        // was: m.strap = "From wrist to fingertip the R wave is about 0.4 of a chest-lead R (middle half 0.3 to 0.5 in 51 healthy adults). It follows finger placement, pressure, skin, posture and hours since waking, so a change is mostly contact, not the heart. Microvolt figures may read up to a third high until the strap's scale is settled.";      // 0.147.0 S6 (was)
        m.strap = "From wrist to fingertip the R wave is about 0.4 of a chest-lead R (middle half 0.3 to 0.5 in 51 healthy adults). On your readings it rises through the day, about 30 uV for each hour awake, while the contact reading stays flat, so that rise is not contact; the cause is not settled (probably posture). On its own a change is not a sign about the heart. Microvolt figures are nominal (the scale is measured to about 5 %).";      // 0.147.0 S6: not 'mostly contact' (ECGH10B 2: R with hours awake rho .68, contact flat)
        m.uncText = "One reading gave 1.05 to 1.12 mV by five different paths in the app, and the table's R reads 4 to 6 % low on the wrist (0.116.0 audit), so take about 7 % as the uncertainty.";
        m.range = "No usual adult range for a wrist-to-finger lead: the 12-lead voltage limits need chest leads.";
        m.noRange = "the 12-lead voltage limits do not apply to a wrist-to-finger lead";
        m.uncRel = 0.07; m.dec = 2; m.bandMaxWidth = 0.6;
        m.moves = "Finger position and pressure on the clasp, skin dryness, arm position and posture, each breath, and the time of day: your evening readings run up to about twice your morning ones.";
        m.repeat = "Not needed for R height alone.";
        m.explainedBy = "Explain.trend('R height'), EcgReport.explainSection 'The average heartbeat', parameter table note";

        m = add(P, "P wave", "\u00b5V");
        m.meaning = "The small wave of the top chambers (atria) firing, before the main spike.";
        m.strap = "Small on a wrist lead (about 40 to 60 \u00b5V on your readings, against 20 to 70 \u00b5V of noise on one beat), so it is measured on the averaged beat only; its start and end are approximate.";
        m.uncText = "Several \u00b5V from noise alone; the app treats 6 \u00b5V as the smallest meaningful spread.";
        m.range = "No adult height range is used for this lead. A P wave that is found before every beat is what a normal rhythm looks like.";
        m.noRange = "only whether it is there matters on this lead";
        m.unc = 6; m.bandMaxWidth = 40;
        m.moves = "Contact and posture, like every amplitude.";
        m.explainedBy = "Explain.trend('P wave'), parameter table";

        m = add(T, "T wave", "\u00b5V");
        m.meaning = "The recovery wave after each beat. Its sign (upright or upside down) matters more than its size.";
        m.strap = "The strap's input filter (about 0.40 Hz) shrinks and shifts the T wave. The table undoes it; the professional PDF and the live trace do not yet, so the same reading read 160 (as recorded), 172 (PDF) and 203 \u00b5V (headline).";
        m.uncText = "Take about 15 % as the uncertainty of its size.";
        m.range = "In lead I the T wave is usually upright. No height range is used for a wrist lead.";
        m.noRange = "its sign matters, not its size";
        m.uncRel = 0.15; m.bandMaxWidth = 250;
        m.moves = "Posture, breathing, food, the time of day and heart rate.";
        m.repeat = "If it turns upside down, repeat at the same time of day and in the same posture.";
        m.doctor = "A T wave that stays upside down over several days of good readings is worth showing to a doctor with the reports.";
        m.explainedBy = "Explain.trend('T wave'), parameter table";

        m = add(ST60, "ST level, 60 ms after J", "\u00b5V");
        m.meaning = "The level of the quiet stretch just after the main spike, against the flat line before the beat.";
        m.strap = "A measurement only. This is not a standard clinical lead and the strap's input filter bends the ST segment, so textbook ST limits do not apply to it.";
        m.uncText = "Between readings on the same person it varied with an SD of about 16 \u00b5V.";
        m.range = "No usual adult range is used for this lead.";
        m.noRange = "textbook ST limits do not apply to this lead";
        m.unc = 16; m.bandMaxWidth = 120;
        m.moves = "Posture and arm position (tens of \u00b5V in the app's tests), heart rate, breathing.";
        m.doctor = "Chest pain needs medical help whatever this number says. " + SAFETY;
        m.explainedBy = "Explain.trend('ST level'), parameter table";

        m = add(PR, "PR interval", "ms"); m.say = "PR";
        m.meaning = "The time from the start of the P wave to the start of the main spike: how long each beat takes to pass from the top chambers to the bottom ones.";
        m.strap = "Measured on the averaged beat. The P wave is small on a wrist lead and its start is hard to place, so PR is withheld when the P wave cannot be placed.";
        m.uncText = "Typical error 10 ms against annotated ECGs, and about one value in four is off by more than 20 ms.";
        // was: m.range = "Usual adult range 120 to 200 ms, on a 12-lead ECG. Lead I through this strap read PR about 10 ms shorter than the 12-lead value (55 public records), so the app adds 10 ms before comparing; the number shown is the one measured.";      // 0.147.0 T2 (was)
        // was: m.range = "Usual adult range 120 to 200 ms, on a 12-lead ECG. PR probably reads short on the wrist lead (a chest strap reads it short too): lead I through this strap read PR about 10 ms shorter than the 12-lead value (55 public records), so the app adds 10 ms before comparing; the number shown is the one measured.";      // 0.147.0 T2: one story with the report's PR note      // 0.155.0 SEGFIX (was)
        m.range = "Usual adult range 120 to 200 ms, on a 12-lead ECG. " + LeadEstimate.WHY_PR + ". So the app compares an estimate for wrist and ankle together, this value plus 28 ms, with that range; the number shown is the one measured.";      // 0.155.0 SEGFIX
        // was: m.rangeShort = "120 to 200 ms"; m.low = 120; m.high = 200; m.unc = 10; m.leadOffset = 10;      // 0.122.0      // 0.155.0 SEGFIX (was)
        m.rangeShort = "120 to 200 ms"; m.low = 120; m.high = 200; m.unc = 10; m.leadOffset = LeadEstimate.PR_ADD;      // 0.155.0 SEGFIX
        // 0.117.0 (review): no red edges, so PR is amber at most: the P onset is weak on a wrist lead (p97 PR 92 ms) and a steady bias would confirm itself
        // was: m.lowWhy = "On a wrist lead the start of the small P wave is hard to place, so a short PR here is often a measuring limit, not the heart.";      // 0.147.0 PR (was)
        m.lowWhy = "On a wrist lead the start of the small P wave is hard to place, so a short PR here is often a measuring limit, not the heart. On your own readings lead I reads PR 10 to 50 ms shorter than lead III at the ankle, and a chest strap reads it just as short as lead I, so a short PR on the wrist lead alone is not flagged.";      // 0.147.0 PR (OBSERVED: lead I = chest 116 ms, lead III 30-50 ms longer)
        m.highWhy = "A long PR is often harmless; on this lead a P start placed too early, or noise before the P wave, can also lengthen it.";
        m.bandMaxWidth = 60;
        m.moves = "Little: everyday habits move it less than this strap's error. It lengthens a little with age, a slower heart rate, training and some heart-rate-lowering medicines.";
        m.repeat = "Outside 120 to 200 ms: repeat on another day before reading anything into it.";
        m.doctor = "If repeat good readings keep showing it outside 120 to 200 ms, or you have dizziness or fainting, mention it to a doctor. " + SAFETY;
        m.explainedBy = "Explain.trend('PR interval'), parameter table";

        m = add(QRS, "QRS duration", "ms"); m.say = "QRS";
        m.meaning = "How long the main spike lasts: the time the bottom chambers take to fire.";
        m.strap = "Slope rule on the averaged beat (40 Hz). On this strap it usually reads 75 to 100 ms. One lead can miss the earliest or latest part another lead sees, and the live figure reads 2 to 8 ms shorter than the report.";
        m.uncText = "Typical error 8 ms against 104 annotated ECGs.";
        // was: m.range = "Usual adult range: under 120 ms, on a 12-lead ECG. Lead I through this strap read QRS about 10 ms shorter than the 12-lead value (453 public records), so the app adds 10 ms before comparing; the number shown is the one measured.";      // 0.150.0 T (was)
        // was: m.range = "Usual adult range: under 120 ms rules out a bundle-branch block on a 12-lead ECG; the AHA/ACCF/HRS 2009 statement calls over 110 ms abnormal in adults, and men run about 8 to 10 ms longer than women. Lead I through this strap read QRS about 10 ms shorter than the 12-lead value (453 public records), so the app adds 10 ms before comparing; the number shown is the one measured.";      // 0.150.0 T: P1-1 text-only alternative (coordinator decision 1): the edges stay 120 / 128      // 0.155.0 SEGFIX (was)
        m.range = "Usual adult range: under 120 ms rules out a bundle-branch block on a 12-lead ECG; the AHA/ACCF/HRS 2009 statement calls over 110 ms abnormal in adults, and men run about 8 to 10 ms longer than women. " + LeadEstimate.WHY_QRS + ". So the app compares an estimate for wrist and ankle together with that range: plus 18 ms for a value up to 90 ms, 108 ms for a value of 90 to 98 ms, plus 10 ms above that, because the notch may then already be in it; the number shown is the one measured.";      // 0.155.0 SEGFIX
        // was: m.rangeShort = "under 120 ms"; m.high = 120; m.unc = 8; m.redHigh = 120 + 8; m.leadOffset = 10;      // 0.122.0      // 0.155.0 SEGFIX (was)
        m.rangeShort = "under 120 ms"; m.high = 120; m.unc = 8; m.redHigh = 120 + 8; m.leadOffset = LeadEstimate.QRS_ADD;      // 0.155.0 SEGFIX
        m.highWhy = "Noise or a shifted finger can widen the measured spike.";
        m.bandMaxWidth = 30;
        m.moves = "Not everyday habits. Finger placement and noise move the measured value; a sudden shift is more likely those than the heart.";
        // was: m.repeat = "If it is above 120 ms: repeat with a still, steady hold.";      // 0.150.0 T (was)
        // was: m.repeat = "If it is above 120 ms once the app's 10 ms offset is added: repeat with a still, steady hold.";      // 0.150.0 T: P1-1 (text only, decision 1): the 120 edge kept, the offset said      // 0.155.0 SEGFIX (was)
        m.repeat = "If it is above 120 ms as the estimate for wrist and ankle together: repeat with a still, steady hold.";      // 0.155.0 SEGFIX
        // was: m.doctor = "Above 120 ms on repeat good readings is worth showing to a doctor; one wrist lead cannot say why. " + SAFETY;      // 0.150.0 T (was)
        // was: m.doctor = "At 120 ms or more on repeat good readings (once the 10 ms offset is added) it is worth showing to a doctor; 110 to 119 ms is often harmless. One wrist lead cannot say why. " + SAFETY;      // 0.150.0 T: P1-1      // 0.155.0 SEGFIX (was)
        m.doctor = "At 120 ms or more on repeat good readings (as the estimate for wrist and ankle together) it is worth showing to a doctor; 110 to 119 ms is often harmless. One wrist lead cannot say why. " + SAFETY;      // 0.155.0 SEGFIX
        m.explainedBy = "Explain.trend('QRS'), Explain.avgBeatLive, parameter table";

        m = add(QT, "QT interval", "ms");
        m.meaning = "The time from the start of the main spike to the end of the T wave: one whole fire-and-recover cycle of the bottom chambers.";
        // was: m.strap = "Tangent method on the averaged beat with the strap's 0.40 Hz input filter undone. It is withheld when the averaged beat is not steady (95 % range wider than 10 ms) or the T wave is under 8 times the noise.";      // 0.155.0 SEGFIX (was)
        m.strap = "Tangent method on the averaged beat with the strap's 0.40 Hz input filter undone. It is withheld when the averaged beat is not steady (95 % range wider than 10 ms, or 15 ms in an even, complete reading) or the T wave is under 8 times the noise.";      // 0.155.0 SEGFIX
        // was: m.uncText = "Typical error 12 ms against 104 annotated ECGs. The filter model moves it too: one reading read 368 ms as recorded, 371 (PDF), 377 (live) and 404 (headline).";      // 0.149.0 Q (was)
        m.uncText = "Median error about 11 ms against 104 annotated ECGs, but some readings are much further off (about 1 in 10 by more than 50 ms). The filter model moves it too: one reading read 368 ms as recorded, 371 (PDF), 377 (live) and 404 (headline).";      // 0.149.0 Q: 12 ms held only as a median (ECGDELIN C: QTDB qtOk median abs error 11.0 / 10.1 ms, mean 23.5 / 20.1, > 50 ms 7 / 69 and 5 / 65)
        m.range = "No fixed range: QT shortens as the heart speeds up, so it is read through the corrected QT (QTc).";
        m.noRange = "it depends on heart rate; read the corrected QT";
        m.unc = 12; m.bandMaxWidth = 60;
        m.moves = "Heart rate most of all; also the time of day (longer asleep), meals and some medicines.";
        m.explainedBy = "EcgReport.explainSection 'QT interval and corrected QT', qtCard, Explain.trend('QTc')";

        m = add(QTC, "Corrected QT (QTc, Fridericia)", "ms"); m.say = "QTc";
        m.meaning = "The QT corrected to what it would be at 60 bpm (QT divided by the cube root of the beat gap in seconds), so readings at different heart rates compare.";
        m.strap = "From the QT above. In 51 healthy adults this code gave lead I (what a wrist gives) a median of 400 ms, middle half 390 to 412. Smartwatch QT studies differ from a 12-lead by up to about 60 ms.";
        // was: m.uncText = "Typical error 12 ms, plus this reading's own range; the strap-filter model can move it 8 to 36 ms.";      // 0.149.0 Q (was)
        m.uncText = "Median error about 11 ms (some readings are much further off), plus this reading's own range; the strap-filter model can move it 8 to 36 ms.";      // 0.149.0 Q: a median, not a typical error (ECGDELIN C)
        // was: m.range = QTC_REF + " The same statement calls 390 ms or less short, but short-QT syndrome itself is only considered at about 340 ms or less, so 340 to 390 ms on this lead is mostly the method. "      // 0.150.0 T (was)
        m.range = QTC_REF + " The same statement calls 390 ms or less short, but about 1 in 8 healthy men and 1 in 20 healthy women in their 50s read 390 ms or less on a 12-lead ECG (PTB-XL), and short-QT syndrome is only considered at 320 ms or less, or 360 ms or less together with fainting from a rhythm problem or a family history of sudden death (ESC 2022), so 340 to 390 ms on this lead is mostly the method. "      // 0.150.0 T: P1-4: ESC 2022 (Zeppenfeld, table 4); PTB-XL strictly normal 50-59: 12.9 % of men, 4.7 % of women at 390 or less; redLow 340 unchanged
                // was: + "Lead I through this strap read QTc about 8 ms shorter than the 12-lead value (178 public records), so the app adds 8 ms before comparing, and uses the limit of the sex set in Settings; the number shown is the one measured.";      // 0.147.0 QTC (was)
                // was: + "Lead I through this strap read QTc about 8 ms shorter than the 12-lead value (178 public records), so the app adds 8.3 ms before comparing, and uses the limit of the sex set in Settings; the number shown is the one measured. On your own readings the strap's QT reads 15 to 26 ms longer than a chest strap (Polar H10) on the same beats; a chest strap's single lead reads shorter than the 12-lead QT the limits use, so the two do not contradict each other, but a value just over the limit after the 8.3 ms offset may be the method.";      // 0.147.0 QTC: the offset checked against the chest-strap comparison (ECGH10 3, ECGH10B 4)      // 0.149.0 Q (was)
                // was: + "Lead I through this strap read QTc about 8 ms shorter than the 12-lead value (178 public records), so the app adds 8.3 ms before comparing, and uses the limit of the sex set in Settings; the number shown is the one measured. On your own readings the strap's QT and a chest strap's (Polar H10) on the same beats differ by an amount that depends on how the end of the T wave is measured: the strap read about 35 ms longer with this app's method and 2 to 10 ms longer with another published method. Which of the two is closer to a hospital 12-lead ECG is not known, so a value just over the limit after the 8.3 ms offset may be the method.";      // 0.149.0 Q: the strap / chest-strap gap depends on the delineator (ECGDELIN G), as EcgOpinion.QTC_CHEST147      // 0.155.0 SEGFIX (was)
                + "" + LeadEstimate.WHY_QT + "; on 178 public records lead I read QTc about 8 ms short. So the app's estimate for wrist and ankle together adds 5 ms; for the check against the upper limit it adds 8.3 ms, to be on the safe side, and uses the limit of the sex set in Settings; the number shown is the one measured. On your own readings the strap's QT and a chest strap's (Polar H10) on the same beats differ by an amount that depends on how the end of the T wave is measured: the strap read about 35 ms longer with this app's method and 2 to 10 ms longer with another published method. Which of the two is closer to a hospital 12-lead ECG is not known, so a value just over the limit after those 8.3 ms may be the method.";      // 0.155.0 SEGFIX
        m.rangeShort = "390 to 450 ms for men"; m.low = 390; m.high = 450; m.unc = 12;
        // was: m.redLow = 340; m.redHigh = 450 + 12; m.leadOffset = 8.3;      // 0.122.0: leadOffset      // stated rule: low side at the short-QT threshold (lead I median 400, a quarter of healthy readings are under 390); high side past 450 by the 12 ms typical error      // 0.148.0 F (was)
        // was: m.redLow = 340; m.redHigh = 450 + QTC_BAND; m.leadOffset = 8.3;      // 0.148.0 F: the red edge 25 ms past 450 (the published single-lead band), was 12 ms (the typical error)      // 0.155.0 SEGFIX (was)
        m.redLow = 340; m.redHigh = 450 + QTC_BAND; m.leadOffset = LeadEstimate.QT_ADD;      // 0.155.0 SEGFIX
        m.range += " " + QTC_BAND_TEXT;      // 0.148.0 F
        m.lowWhy = "Single-lead QT readings can sit a few tens of ms from a 12-lead measurement, and a true short QT is rare.";
        m.highWhy = "A noisy T wave end or a fast rate can lengthen it on this lead, and some medicines and low potassium lengthen it for real.";
        m.bandMaxWidth = 60;
        m.moves = "The time of day (longer asleep), meals (up to about 8 ms shorter 2 hours after breakfast in one study), low potassium or magnesium, and many medicines, some over the counter.";
        m.repeat = "Outside your usual or the adult range: repeat at the same time of day, sitting still.";
        // was: m.doctor = "If repeat readings stay at or above 450 ms (460 for women) once the app's 8 ms lead offset is added, or below 340 ms, show the reports to a doctor and ask for a 12-lead ECG with a measured QT; tell them about any medicines you take. Do not stop a prescribed medicine because of this. " + SAFETY;      // 0.155.0 SEGFIX (was)
        m.doctor = "If repeat readings stay at or above 450 ms (460 for women) once the app has added 8.3 ms, to be on the safe side, or below 340 ms, show the reports to a doctor and ask for a 12-lead ECG with a measured QT; tell them about any medicines you take. Do not stop a prescribed medicine because of this. " + SAFETY;      // 0.155.0 SEGFIX
        m.explainedBy = "EcgReport.explainSection 'QT interval and corrected QT', EcgOpinion, Explain.trend('QTc')";

        m = add(QTCB, "QTc (Bazett)", "ms");
        m.meaning = "The same QT corrected with the older Bazett formula (QT divided by the square root of the beat gap).";
        m.strap = "Shown for comparison only: Bazett over-corrects at faster rates, so the app judges Fridericia.";
        m.range = "Read the Fridericia value; Bazett reads high above about 60 bpm.";
        m.noRange = "the app judges the Fridericia value";
        m.explainedBy = "parameter table";

        m = add(TPTE, "T peak to T end", "ms");
        m.meaning = "How long the T wave takes to finish after its top.";
        m.strap = "Needs a clean T wave, so it is missing in noisy readings.";
        m.uncText = "Typical error 11 ms against annotated ECGs.";
        m.range = "No usual adult range for this lead; a study of 1,485 healthy people found a median of about 66 ms on chest leads.";
        m.noRange = "only your own line matters on this lead";
        m.unc = 11; m.bandMaxWidth = 50;
        m.explainedBy = "Explain.trend('Tp-Te'), parameter table";

        m = add(PAT, "Pulse arrival at the wrist", "ms");
        m.meaning = "The time from the heartbeat's electrical spike to the pulse wave reaching the wrist sensor.";
        m.strap = "Many beats are lined up on their R wave and the optical pulse is averaged; the foot of the pulse rise is timed.";
        m.range = "No adult range: it depends on arm position, temperature, how tight the strap is and blood pressure. It is not a blood-pressure measurement.";
        m.noRange = "it is not a blood-pressure measurement";
        m.explainedBy = "EcgReportExtras card text";

        m = add(EDR, "Breathing from the ECG", "per min");
        m.meaning = "Breaths a minute, from the way each breath rocks the R wave height and the beat gaps.";
        m.strap = "Shown only when there is enough signal; when the beat timing disagrees it is marked uncertain.";
        m.range = "Adults at rest usually breathe about 12 to 20 times a minute.";
        m.noRange = "it is a side estimate";
        m.explainedBy = "EcgReport technical details row";

        m = add(STRAP_HR, "The strap's own heart rate", "bpm");
        m.meaning = "The heart rate the strap worked out itself at the end of its own 30-second analysis.";
        m.strap = "It counts every detection it made, so it reads a few bpm high when it saw extra beats; the report's trust check says when to use it.";
        // was: m.range = "As heart rate: 60 to 100 bpm at rest. The app judges the report's own heart rate, not this one.";      // 0.150.0 T (was)
        m.range = "As heart rate: 50 to 100 bpm at rest. The app judges the report's own heart rate, not this one.";      // 0.150.0 T: P1-2
        m.noRange = "the report's own heart rate is the one judged";
        m.explainedBy = "Explain.resultCard";

        // was: m = add(STRAP_HRV, "The strap's own HRV", "ms");      // 0.147.0 TN (was)
        m = add(STRAP_HRV, "Strap HRV", "ms");      // 0.147.0 TN: one name for the strap's HRV
        // was: m.meaning = "The RMSSD the strap worked out itself over its 30-second window.";      // 0.147.0 T2 (was)
        m.meaning = "Strap HRV: " + StrapBeatCheck.HRV_RULE + ".";      // 0.147.0 T2 / TN: the superseded rule text replaced (ECGH10B 1); one name
        // was: m.strap = "Usually within 0 to 3 ms of the report's RMSSD; it uses fewer beat gaps.";      // 0.147.0 T2 (was)
        m.strap = "It uses fewer beat gaps than the report's RMSSD, so the two can differ by a few ms on a short or uneven reading.";      // 0.147.0 T2
        m.range = "As HRV (RMSSD): compare with your own readings only.";
        m.noRange = "compare with your own readings only";
        m.explainedBy = "Explain.resultCard";

        m = add(RHR_NIGHT, "Resting heart rate (night)", "bpm");
        m.meaning = "The lowest five-minute heart rate of the night, from the strap's optical sensor.";
        m.strap = "Optical, not ECG; against a chest strap at rest the median difference was 0 bpm.";
        m.range = "Night-time lows below 60 are usual; compare with your own nights.";
        m.noRange = "compare with your own nights";
        m.explainedBy = "Explain.monitor('Resting heart rate'), Explain.trend('Resting HR')";

        m = add(HRV_NIGHT, "Overnight HRV (optical)", "ms");
        m.meaning = "RMSSD from the strap's optical beat intervals through the night.";
        // was: m.strap = "The optical intervals read about 1.5 to 1.8 times higher than a chest-strap ECG, so this is not comparable with the ECG HRV.";      // 0.150.0 T (was)
        m.strap = "On 7 nights with a chest strap (Polar H10) this night value read 1.0 to 1.55 times the chest strap's (median 1.25); in short daytime windows the strap reads 1.5 to 2 times higher. It is not comparable with the ECG HRV of a seated reading.";      // 0.150.0 T: N1: HRVSI 7 H10 nights 1.01-1.55, median 1.25 (both halves under 1.5); 1.5-2x holds for short daytime windows
        m.range = "No adult range: compare only with your own nights.";
        m.noRange = "compare only with your own nights";
        m.explainedBy = "Explain.monitor('Heart rate variability'), Explain.beatToBeat";
    }

}
