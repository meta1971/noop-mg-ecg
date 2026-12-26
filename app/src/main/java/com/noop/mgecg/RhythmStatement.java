package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (TWOWORDS) the statement never says more than the app's own rhythm word: 'Not judged' with a strap that says regular is 'not judged', a strap that saw a pattern like AF keeps its headline and every word; beside 'Inconclusive' one sentence says why the two differ. (STRAPCODE1) the strap's heart-rate code 1 is 'too slow for the strap to count', never '1 bpm'.      // 0.155.0 TWOWORDS
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) a record HrGuards stopped is never "Regular rhythm" on the strap's word alone; its reason is the detail. (KEEPAF) the AF-rate band uses the hidden rate.
// FILE VERSION 0.150.0 (22 Dec 2026): (U2) REVIEW149 SHOULD-1: twoChecks149 prints 'MG Heart's own beat-timing check: not judged on this reading.' for the word 'Not judged' (no 'N beat gaps judged' count). (U4) REVIEW149 NIT-3: the neutral AF line says '51 to 150 bpm', as its rule; NIT-9: oneLine's javadoc back above oneLine. Text only.
// FILE VERSION 0.149.0 (21 Dec 2026): (P) DOCREPORT D7 / D1: when MG Heart's own AF-like check disagrees with the strap's classified result, or comes at a heart rate outside 50-150 bpm, the headline is neutral and amber, not red (neutral149; the kind, and so every count, unchanged); the strap's own possible AFib keeps its words and red; twoChecks149: the two labelled rhythm lines for the clinician pages.
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the AF-like / mixed detail adds WHOOP's 'talk to your doctor' line only when the strap itself says possible AFib (S_AF); when the strap's HR byte reads more than 10 bpm above our ECG's (result 4 / 5) one sentence says it probably over-counted and what our analysis reads (FIX ROUND F5).
// FILE VERSION 0.147.0 (19 Dec 2026): (TN) 'strap' for the device in every shown sentence ('band' kept only for a usual range); result 1 to 6 at a heart rate WHOOP shows as unreadable says so (audit text S14). (S9) low-amplitude tip: pressing harder does not help, small beats are common before evening. (C10) no mains-cable tip.
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 5): the band classifies AF only at 50 to 150 bpm (WHOOP's FDA clearance K243236; StrapVerdict: code 4 or 5 at 151-200 bpm =
//   "High heart rate"): such a result reads "fast heart rate, AF not assessed at this rate" (was "fast heart rate, no AF pattern"), does not count as agreeing with the app's Regular,
//   and says why. strapClass is unchanged (S_FAST); Statement.strapAfNotAssessed carries the case.
// FILE VERSION 0.119.0 (6 Dec 2026): (S2, review RhythmStatement:157) the AF-like detail asks for a doctor on the same condition as SAFETY: "if this rhythm is new to you and shows again
//   on the repeat, it is worth showing to a doctor" (was "see a doctor if it comes again or is new to you": either alone was enough, SAFETY needs both). Words only.
// FILE VERSION 0.117.0 (6 Dec 2026): B3 on U3's class: SAFETY is the plan's text (repeat first, then the standard line as a literal, so the code zip needs no MetricMeaning); API unchanged.
// FILE VERSION 0.117.0 (6 Dec 2026, U3): NEW, pure Java (no Android). The rhythm of one reading in plain words for the AF view: one statement from the strap's own verdict
// (R16 byte 23: 1 regular, 2 unreadable, 3 low rate, 4 AF-like, 5 high rate, 6 inconclusive, read with its heart-rate byte 27 the way the WHOOP app does, StrapVerdict.category),
// the strap's unreadable reasons (byte 26 bits 0-3: low amplitude, significant noise, unstable signal, not enough data; read on a result 2 only, as StrapDecode.verdictWhy) and the app's
// own rhythm word (EcgReport.rhythmTile: Regular, AF-like pattern, Early beats, Inconclusive, Not judged), weighed by the reading's quality (grade, clean seconds, clean beat gaps).
// Out: a headline, a detail, a confidence word (high / medium / low / none) with its reason, why it could not be judged, the tips that fix it, and the safety line.
// Burden: the share of judged readings per day with an AF-like pattern (and with any irregular rhythm), for a simple bar chart. It is a share of readings, not of time.
// The app's word leads: the strap's 6 on his regular heart came from strap extra beats (RhythmRule, X11 I5), so a 6 never overrules a Regular; a strap 4 against a Regular is "mixed", never "Regular".
// Research use only, not a diagnosis.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class RhythmStatement {
    private RhythmStatement() {}

    // ------------------------------------------------------------------ kinds
    static final int NOT_JUDGED = 0, REGULAR = 1, AF_LIKE = 2, EARLY_BEATS = 3, UNEVEN = 4, MIXED = 5;
    /** Strap classes after the heart-rate windows. */
    static final int S_NONE = 0, S_REGULAR = 1, S_UNREADABLE = 2, S_SLOW = 3, S_AF = 4, S_FAST = 5, S_INCONCLUSIVE = 6;
    /** App classes from the rhythm word. */
    static final int A_NONE = 0, A_REGULAR = 1, A_AF = 2, A_EARLY = 3, A_UNEVEN = 4;

    /** The app's standard safety line (the same words as MetricMeaning.SAFETY, kept here as a literal so this class stands alone in the code zip). */
    static final String SAFETY_STD = "Chest pain, fainting or a racing or very irregular heartbeat needs medical help, not this page.";
    static final String SAFETY = "This is not a diagnosis. A new irregular rhythm that shows again on a repeat reading is worth showing to a doctor. " + SAFETY_STD;

    // reason bits of byte 26
    static final int BIT_LOW_AMP = 1, BIT_NOISE = 2, BIT_UNSTABLE = 4, BIT_NOT_ENOUGH = 8;
    static final String[] BIT_WHY = { "the heartbeats were too small (low amplitude)", "there was too much electrical noise", "the signal kept changing (unstable)", "there were not enough beats in its window" };
    static final String[] BIT_TIP = {
        // was: "Small signal: press the fingertip flat and firmly on the clasp, and wet the fingertip and the skin under the band a little.",      // 0.147.0 S9 (was)
        "Small signal: keep a fingertip still on the metal clasp with steady, even contact (pressing harder does not make the beats bigger); small beats are common on the wrist before evening, so try later in the day or another placement.",      // 0.147.0 S9 (ECGCONTACT D1 / D5; audit text S10)
        // was: "Noise: rest both forearms on a table, relax the hand and shoulders, keep still and quiet, and keep away from chargers and mains cables.",      // 0.147.0 C10 (was)
        "Noise: rest both forearms on a table, relax the hand and shoulders, and keep still and quiet.",      // 0.147.0 C10: mains at everyday levels does not change the result (ECGCONTACT 4)
        "Unsteady signal: keep the finger still with even pressure for the whole reading; do not lift, slide or press harder midway.",
        "Too little data: keep the finger on for the whole reading without a break; if it slips off, start again." };
    static final String TIP_SHORT = "Too few clean beats in a row: sit still for the whole reading; the app needs at least 10 clean beat gaps to judge the rhythm.";
    static final String TIP_UNEVEN = "Uneven beat gaps: movement, loose contact or early beats can cause them. Sit still, breathe normally and take another reading.";
    static final String TIP_REPEAT = "Rest for 5 minutes, then take another reading, to see whether the pattern comes again.";
    // was: static final String TIP_NO_BIT = "The band could not read it and gave no reason: check the band is snug and the fingertip covers the clasp, then repeat.";      // 0.147.0 TN (was)
    static final String TIP_NO_BIT = "The strap could not read it and gave no reason: check the strap is snug and the fingertip covers the clasp, then repeat.";      // 0.147.0 TN: strap, not band

    // ------------------------------------------------------------------ input and output
    static final class Input {
        int strapCode = -1;              // byte 23 at the verdict; 0 = no verdict yet, -1 = not known
        int strapMask = -1;              // byte 26; -1 = not known
        int strapHr = -1;                // byte 27; -1 = not known (then the code is taken as it stands)
        String appWord;                  // EcgReport.rhythmTile(r)[0] or the report's ecg-rhythm meta; null / "-" = none
        char grade = '-';                // EcgReport.Grade.letter, '-' = not known
        int usableS = -1, totalS = -1;   // clean and recorded seconds
        int intervals = -1;              // clean beat gaps the timing judged (Result.intervals)
        double appHr = Double.NaN;       // EcgReport.reportHr(r)
        double ecgHr148 = Double.NaN;    // 0.148.0 C: FIX ROUND F5: r.hr, the heart rate ECG_STRAP_OVERCOUNT compares with byte 27 (NaN = not known: no over-count sentence)
        String guard151;                 // 0.151.0 HRFIX: HrGuards' words when the beats could not be counted safely; null = none
        double bandHr151 = Double.NaN;   // 0.151.0 KEEPAF: the rate the guard hid, only for 'is AF judged at this rate'; never shown
    }

    static final class Statement {
        int kind; int strapClass, appClass;
        String headline = "", detail = "", sources = "", confidence = "none", confidenceWhy = "";
        int confidenceLevel;             // 0 none, 1 low, 2 medium, 3 high
        String rate = "";                // "" or "fast heart rate (about 112 bpm)" ...
        List<String> why = new ArrayList<String>();      // why it could not be judged / why the confidence is lower
        List<String> tips = new ArrayList<String>();     // what fixes it next time
        String safety = SAFETY;
        boolean strapAfNotAssessed;      // 0.122.0: band code 4 or 5 above 150 bpm: a fast rate, AF not assessed (WHOOP classifies AF at 50-150 bpm)
        boolean neutral149;              // 0.149.0 P: MG Heart's AF-like word that the strap's result contradicts, or at a rate outside 50-150 bpm: neutral words, amber (the kind stays AF_LIKE)
        Input in149;                     // 0.149.0 P: the input it was made from (the two labelled lines of the clinician pages)
        boolean judged() { return kind != NOT_JUDGED; }
        boolean afLike() { return kind == AF_LIKE; }
        boolean irregular() { return kind == AF_LIKE || kind == EARLY_BEATS || kind == UNEVEN || kind == MIXED; }
        // was: String colour() { return kind == AF_LIKE ? "red" : kind == REGULAR ? "green" : kind == NOT_JUDGED ? "grey" : "amber"; }      // 0.149.0 P (was)
        String colour() { return kind == AF_LIKE && !neutral149 ? "red" : kind == REGULAR ? "green" : kind == NOT_JUDGED ? "grey" : "amber"; }      // 0.149.0 P: a neutral AF-like statement is amber
    }

    // ------------------------------------------------------------------ classes
    /** The strap's class: its code read with its heart-rate byte the way WHOOP does it (StrapVerdict.category); hr < 0 = take the code as it stands. */
    static int strapClass(int code, int hr) {
        boolean k = hr >= 0;
        switch (code) {
            case 1: return !k || (hr >= 51 && hr <= 99) ? S_REGULAR : S_UNREADABLE;
            case 2: return S_UNREADABLE;
            case 3: return !k || hr <= 50 ? S_SLOW : S_UNREADABLE;
            case 4: if (!k || (hr >= 51 && hr <= 150)) return S_AF; return hr >= 151 && hr <= 200 ? S_FAST : S_UNREADABLE;
            case 5: return !k || (hr >= 100 && hr <= 200) ? S_FAST : S_UNREADABLE;
            case 6: return S_INCONCLUSIVE;
            case 0: case -1: return S_NONE;
            default: return S_UNREADABLE;      // an unknown code: WHOOP shows "Unreadable"
        }
    }

    static int appClass(String word) {
        String w = word == null ? "" : word.trim();
        if (w.equals("Regular")) return A_REGULAR;
        if (w.startsWith("AF-like")) return A_AF;
        if (w.equals("Early beats")) return A_EARLY;
        if (w.equals("Inconclusive") || w.equals("Irregular")) return A_UNEVEN;      // "Irregular": words of older reports
        return A_NONE;
    }

    /** 0.122.0: the band's AF check works at 50 to 150 bpm only (WHOOP, FDA K243236): a code 4 or 5 at 151 to 200 bpm is a fast rate with AF not assessed. */
    static boolean afNotAssessed(int code, int hr) { return (code == 4 || code == 5) && hr >= 151 && hr <= 200; }
    static final String AF_NA = "fast heart rate, AF not assessed at this rate";
    // was: static final String AF_NA_WHY = "the band does not judge AF above 150 bpm";      // 0.147.0 TN (was)
    static final String AF_NA_WHY = "the strap does not judge AF above 150 bpm";      // 0.147.0 TN: strap, not band

    /** 0.122.0: the band's words with its heart rate (above 150 bpm: AF not assessed). */
    static String strapWords(int sc, boolean afNa) { return sc == S_FAST && afNa ? AF_NA : strapWords(sc); }

    static String strapWords(int sc) {
        switch (sc) {
            case S_REGULAR: return "regular";
            case S_UNREADABLE: return "could not read it";
            case S_SLOW: return "slow heart rate";
            case S_AF: return "a pattern like AF";
            case S_FAST: return "fast heart rate, no AF pattern";
            case S_INCONCLUSIVE: return "inconclusive";
            default: return "no result";
        }
    }

    static String appWords(int ac) {
        switch (ac) {
            case A_REGULAR: return "regular";
            case A_AF: return "a pattern like AF";
            case A_EARLY: return "early beats";
            case A_UNEVEN: return "uneven, not clearly regular";
            default: return "not judged";
        }
    }

    // 0.155.0 TWOWORDS begin
    /** The strap's heart-rate byte below this is a code, not a rate (StrapDecode.HR_CODE_MAX): 1 = too slow for it. */
    static final int CODE_MAX155 = 30;
    static final String TOO_SLOW155 = "too slow for the strap to count";
    /** TWOWORDS: the app looked and did not judge. Its caution stands: the strap's "regular" alone does not make the statement "Regular rhythm". No word at all (no analysis) is not this. */
    static boolean notJudged155(String word) { return word != null && word.trim().equals("Not judged"); }
    // 0.155.0 TWOWORDS end
    // ------------------------------------------------------------------ the statement
    static Statement of(Input in) {
        Statement s = new Statement();
        int sc = strapClass(in.strapCode, in.strapHr), ac = appClass(in.appWord);
        s.strapClass = sc; s.appClass = ac; s.strapAfNotAssessed = afNotAssessed(in.strapCode, in.strapHr);      // 0.122.0
        // was: s.sources = "The app's beat-timing check: " + appWords(ac) + ". The band's own check: " + strapWords(sc, s.strapAfNotAssessed)      // 0.147.0 TN (was)
        s.sources = "The app's beat-timing check: " + appWords(ac) + ". The strap's own check: " + strapWords(sc, s.strapAfNotAssessed)      // 0.147.0 TN: strap, not band
                + (in.strapCode > 0 ? " (code " + in.strapCode + ")" : "") + ".";
        // ---- the kind
        if (ac == A_AF) s.kind = AF_LIKE;
        else if (ac == A_REGULAR) s.kind = sc == S_AF ? MIXED : REGULAR;
        else if (ac == A_EARLY) s.kind = sc == S_AF ? MIXED : EARLY_BEATS;
        else if (ac == A_UNEVEN) s.kind = sc == S_AF ? AF_LIKE : UNEVEN;
        else s.kind = sc == S_AF ? AF_LIKE : sc == S_REGULAR ? REGULAR : NOT_JUDGED;
        if (in.guard151 != null && s.kind == REGULAR) s.kind = NOT_JUDGED;      // 0.151.0 HRFIX: never "Regular rhythm" from the strap alone on such a record
        boolean strapOnly155 = s.kind == REGULAR && notJudged155(in.appWord); if (strapOnly155) s.kind = NOT_JUDGED;      // 0.155.0 TWOWORDS
        // ---- rate
        if (!Double.isNaN(in.appHr) && in.appHr > 0) {
            if (in.appHr >= 100) s.rate = "fast heart rate (about " + Math.round(in.appHr) + " bpm)";
            else if (in.appHr < 50) s.rate = "slow heart rate (about " + Math.round(in.appHr) + " bpm)";
        // was: } else if (in.strapHr > 0 && in.strapCode != 2 && (in.strapHr >= 100 || in.strapHr < 50)) s.rate = (in.strapHr >= 100 ? "fast" : "slow") + " heart rate (about " + in.strapHr + " bpm, band)";      // 0.147.0 TN (was)
        // was: } else if (in.strapHr > 0 && in.strapCode != 2 && (in.strapHr >= 100 || in.strapHr < 50)) s.rate = (in.strapHr >= 100 ? "fast" : "slow") + " heart rate (about " + in.strapHr + " bpm, strap)";      // 0.147.0 TN: strap, not band      // 0.155.0 STRAPCODE1 (was)
        } else if (in.strapHr > 0 && in.strapHr < CODE_MAX155 && in.strapCode != 2 && sc != S_FAST) s.rate = TOO_SLOW155; else if (in.strapHr > 0 && in.strapCode != 2 && (in.strapHr >= 100 || in.strapHr < 50)) s.rate = (in.strapHr >= 100 ? "fast" : "slow") + " heart rate (about " + in.strapHr + " bpm, strap)";      // 0.147.0 TN: strap, not band      // 0.155.0 STRAPCODE1
        // was: else if (sc == S_FAST) s.rate = "fast heart rate (band)";      // 0.147.0 TN (was)
        else if (sc == S_FAST) s.rate = "fast heart rate (strap)";      // 0.147.0 TN: strap, not band
        // was: else if (sc == S_SLOW) s.rate = "slow heart rate (band)";      // 0.147.0 TN (was)
        else if (sc == S_SLOW) s.rate = "slow heart rate (strap)";      // 0.147.0 TN: strap, not band
        // ---- why and tips
        whyAndTips(s, in, sc, ac);
        // ---- words
        String rt = s.rate.isEmpty() ? "" : ", " + s.rate;
        switch (s.kind) {
            case REGULAR:
                s.headline = "Regular rhythm" + rt;
                // was: s.detail = (ac == A_REGULAR ? "The gaps between beats were even." : "The band's own check found a regular rhythm; the app could not judge this reading itself.")      // 0.147.0 TN (was)
                s.detail = (ac == A_REGULAR ? "The gaps between beats were even." : "The strap's own check found a regular rhythm; the app could not judge this reading itself.")      // 0.147.0 TN: strap, not band
                        // was: + (sc == S_INCONCLUSIVE ? " The band's check was inconclusive; on this strap that has come from the band counting extra beats." : "")      // 0.147.0 TN (was)
                        + (sc == S_INCONCLUSIVE ? " The strap's check was inconclusive; so far that has come from it counting extra beats." : "")      // 0.147.0 TN: strap, not band
                        + " This check reads beat timing only: it cannot rule out problems that keep a steady beat, such as atrial flutter.";
                break;
            case AF_LIKE:
                s.headline = "Irregular rhythm: a pattern like atrial fibrillation (AF)" + rt;
                // was: s.detail = (ac == A_AF ? "The gaps between beats varied in the way seen with AF." : "The band's own check saw a pattern like AF; the app's check could not confirm it on this reading.")      // 0.147.0 TN (was)
                s.detail = (ac == A_AF ? "The gaps between beats varied in the way seen with AF." : "The strap's own check saw a pattern like AF; the app's check could not confirm it on this reading.")      // 0.147.0 TN: strap, not band
                        // was: + (sc == S_REGULAR ? " The band's own check called it regular, so treat it with care." : "")      // 0.147.0 TN (was)
                        + (sc == S_REGULAR ? " The strap's own check called it regular, so treat it with care." : "")      // 0.147.0 TN: strap, not band
                        + " A research screen cannot diagnose AF: repeat the reading; if this rhythm is new to you and shows again on the repeat, it is worth showing to a doctor.";      // 0.119.0 (S2): the condition of SAFETY
                if (ac == A_UNEVEN) s.detail += " The app found the beats uneven but could not judge this reading for certain, so the app itself says Inconclusive.";      // 0.155.0 TWOWORDS
                if (!s.tips.contains(TIP_REPEAT)) s.tips.add(0, TIP_REPEAT);
                break;
            case EARLY_BEATS:
                s.headline = "Mostly regular, with early beats" + rt;
                s.detail = "A few beats came early and were followed by a pause. Early beats are common; mention them to a doctor if you feel them often or they come with other symptoms.";
                break;
            case UNEVEN:
                s.headline = "Not clearly regular" + rt;
                // was: s.detail = "The gaps between beats were uneven, but not in the pattern seen with AF. Movement, contact or early beats can cause this.";      // 0.155.0 NOTRULEDOUT (was)
                s.detail = "The gaps between beats were uneven. This check did not call it a pattern like AF, but it cannot rule one out. Movement, contact or early beats can cause this.";      // 0.155.0 NOTRULEDOUT
                break;
            case MIXED:
                s.headline = "Mixed result: please check again" + rt;
                // was: s.detail = "The band's own check saw a pattern like AF, but the app's beat timing was " + (ac == A_EARLY ? "regular apart from early beats" : "regular") + ". One of them is wrong on this reading.";      // 0.147.0 TN (was)
                s.detail = "The strap's own check saw a pattern like AF, but the app's beat timing was " + (ac == A_EARLY ? "regular apart from early beats" : "regular") + ". One of them is wrong on this reading.";      // 0.147.0 TN: strap, not band
                if (!s.tips.contains(TIP_REPEAT)) s.tips.add(0, TIP_REPEAT);
                break;
            default:
                s.headline = "Rhythm not judged" + rt;
                s.detail = s.why.isEmpty() ? "Neither check could judge the rhythm on this reading." : "Neither check could judge the rhythm: " + join(s.why) + ".";
                if (strapOnly155) s.detail = "The app could not judge the rhythm on this reading" + (s.why.isEmpty() ? "" : ": " + join(s.why)) + ". The strap's own check found it regular, but that is one check only, so this is not called regular. Repeat the reading.";      // 0.155.0 TWOWORDS
        }
        // 0.149.0 P begin
        s.in149 = in;
        if (s.kind == AF_LIKE && ac == A_AF && sc != S_AF) {      // DOCREPORT D7: MG Heart's research word, not the strap's
            // was: boolean outBand = !Double.isNaN(in.appHr) && in.appHr > 0 && (in.appHr >= 151 || in.appHr <= 50);      // 0.151.0 KEEPAF (was)
            double bh = Double.isNaN(in.appHr) ? in.bandHr151 : in.appHr; boolean outBand = !Double.isNaN(bh) && bh > 0 && (bh >= 151 || bh <= 50);      // 0.151.0 KEEPAF
            boolean disagree = sc == S_REGULAR || sc == S_FAST || sc == S_SLOW;
            String strapSaid = sc == S_REGULAR ? "sinus rhythm" : strapWords(sc, s.strapAfNotAssessed);
            if (outBand) {
                s.neutral149 = true; s.headline = "Uneven beat gaps; AF not judged at this heart rate" + rt;
                // was: s.detail = "MG Heart's own check: uneven beat gaps; AF not judged at this heart rate (cleared ECG apps judge AF only at 50 to 150 bpm)." + (disagree ? " The strap's own check called it " + strapSaid + "." : "");      // 0.150.0 U4 (was)
                s.detail = "MG Heart's own check: uneven beat gaps; AF not judged at this heart rate (cleared ECG apps judge AF only at 51 to 150 bpm)." + (disagree ? " The strap's own check called it " + strapSaid + "." : "");      // 0.150.0 U4 (REVIEW149 NIT-3): 51 to 150 bpm, as the rule above (50 bpm or less is out of band, as WHOOP's low heart rate)
            } else if (disagree) {
                s.neutral149 = true; s.headline = "The two checks disagree" + rt;
                s.detail = "MG Heart's research check saw uneven beat gaps of the kind seen with AF; the strap's own check called it " + strapSaid + ". Please judge from the strip.";
            }
        }
        // 0.149.0 P end
        if (in.guard151 != null) s.detail = s.kind == NOT_JUDGED ? in.guard151 : s.detail + " " + in.guard151;      // 0.151.0 HRFIX
        if (sc == S_AF) s.detail += " " + StrapWords.DOCTOR_AF;      // 0.148.0 C: W10, the IFU's line only when the strap itself says possible AFib (result 4 in its AF band)
        { String oc = StrapWords.overCountSay(in.strapCode, in.strapHr, in.ecgHr148, in.appWord); if (oc != null) s.detail += " " + oc; }      // 0.148.0 C: FIX ROUND F5 (coordinator): when ECG_STRAP_OVERCOUNT fires (same HR as the log line, r.hr), what our ECG read (the doctor line stays)
        confidence(s, in, sc, ac);
        return s;
    }

    private static void whyAndTips(Statement s, Input in, int sc, int ac) {
        int mask = in.strapMask;
        if (in.strapCode == 2) {
            // was: if (mask <= 0) { s.why.add("the band could not read it and gave no reason"); s.tips.add(TIP_NO_BIT); }      // 0.147.0 TN (was)
            if (mask <= 0) { s.why.add("the strap could not read it and gave no reason"); s.tips.add(TIP_NO_BIT); }      // 0.147.0 TN: strap, not band
            else {
                // was: for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0) { s.why.add("the band says " + BIT_WHY[i]); s.tips.add(BIT_TIP[i]); }      // 0.147.0 TN (was)
                for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0) { s.why.add("the strap says " + BIT_WHY[i]); s.tips.add(BIT_TIP[i]); }      // 0.147.0 TN: strap, not band
                // was: if ((mask & ~15) != 0) s.why.add("the band gave a reason this app does not know (0x" + Integer.toHexString(mask & ~15) + ")");      // 0.147.0 TN (was)
                if ((mask & ~15) != 0) s.why.add("the strap gave a reason this app does not know (0x" + Integer.toHexString(mask & ~15) + ")");      // 0.147.0 TN: strap, not band
            }
        } else if (sc == S_UNREADABLE) {
            // was: if (in.strapCode >= 1 && in.strapCode <= 6) s.why.add(in.strapHr == 0 ? "the band found no heart rate" : "the band's heart rate (" + in.strapHr + " bpm) was outside the range its check works in");      // 0.147.0 TN (was)
            // was: if (in.strapCode >= 1 && in.strapCode <= 6) s.why.add(in.strapHr == 0 ? "the strap found no heart rate" : "the strap gave result " + in.strapCode + " at " + in.strapHr + " bpm, which WHOOP's app shows as unreadable");      // 0.147.0 TN: strap, not band      // 0.155.0 STRAPCODE1 (was)
            if (in.strapCode >= 1 && in.strapCode <= 6) s.why.add(in.strapHr == 0 ? "the strap found no heart rate" : in.strapHr > 0 && in.strapHr < CODE_MAX155 ? "the heart rate was " + TOO_SLOW155 : "the strap gave result " + in.strapCode + " at " + in.strapHr + " bpm, which WHOOP's app shows as unreadable");      // 0.147.0 TN: strap, not band      // 0.155.0 STRAPCODE1
            // was: else s.why.add("the band gave a result code this app does not know (" + in.strapCode + ")");      // 0.147.0 TN (was)
            else s.why.add("the strap gave a result code this app does not know (" + in.strapCode + ")");      // 0.147.0 TN: strap, not band
        }
        // was: else if (sc == S_INCONCLUSIVE && s.kind != REGULAR) s.why.add("the band's check was inconclusive");      // 0.147.0 TN (was)
        else if (sc == S_INCONCLUSIVE && s.kind != REGULAR) s.why.add("the strap's check was inconclusive");      // 0.147.0 TN: strap, not band
        else if (s.strapAfNotAssessed && ac == A_NONE) s.why.add(AF_NA_WHY);      // 0.122.0
        if (ac == A_NONE || in.grade == 'D') {
            if (in.usableS >= 0 && in.totalS > 0 && in.usableS * 2 < in.totalS) s.why.add("only " + in.usableS + " of " + in.totalS + " seconds were clean");
            if (in.intervals >= 0 && in.intervals < 10) s.why.add("the app found " + in.intervals + " clean beat gaps, and it needs 10");
            if (in.grade == 'D') s.why.add("the reading quality was poor");
            if ((in.intervals >= 0 && in.intervals < 10) || (in.usableS >= 0 && in.totalS > 0 && in.usableS * 2 < in.totalS) || in.grade == 'D') addOnce(s.tips, TIP_SHORT);
            if (ac == A_NONE && in.appWord != null && !in.appWord.trim().isEmpty() && !in.appWord.trim().equals("-") && s.why.isEmpty()) s.why.add("the app's check did not judge it");
        }
        if (ac == A_UNEVEN) { s.why.add("the gaps between beats were uneven"); addOnce(s.tips, TIP_UNEVEN); }
    }

    /** Confidence: from the quality (A or B 3, C 2, D 1, unknown 2; under 20 clean seconds at most 1; under 30 clean gaps at most 2), then one less with one source only or a soft disagreement, 1 when the two contradict. */
    private static void confidence(Statement s, Input in, int sc, int ac) {
        // was: if (s.kind == NOT_JUDGED) { s.confidenceLevel = 0; s.confidence = "none"; s.confidenceWhy = "no check could judge this reading"; return; }      // 0.155.0 TWOWORDS (was)
        if (s.kind == NOT_JUDGED) { s.confidenceLevel = 0; s.confidence = "none"; s.confidenceWhy = sc == S_REGULAR && notJudged155(in.appWord) ? "only the strap's check judged it" : "no check could judge this reading"; return; }      // 0.155.0 TWOWORDS
        int q = in.grade == 'A' || in.grade == 'B' ? 3 : in.grade == 'C' ? 2 : in.grade == 'D' ? 1 : 2;
        List<String> w = new ArrayList<String>();
        if (in.grade == 'A' || in.grade == 'B') w.add("clean signal"); else if (in.grade == 'C') w.add("fair signal"); else if (in.grade == 'D') w.add("poor signal");
        if (in.usableS >= 0 && in.usableS < 20) { q = Math.min(q, 1); w.add("only " + in.usableS + " clean seconds"); }
        if (in.intervals >= 0 && in.intervals < 30) { q = Math.min(q, 2); w.add("only " + in.intervals + " clean beat gaps"); }
        boolean afNa = s.strapAfNotAssessed;      // 0.122.0: above 150 bpm the band gave a rate, not a rhythm
        boolean strapSays = sc == S_REGULAR || sc == S_AF || (sc == S_FAST && !afNa) || sc == S_SLOW, appSays = ac != A_NONE;
        boolean contradict = (sc == S_AF && (ac == A_REGULAR || ac == A_EARLY)) || (sc == S_REGULAR && ac == A_AF);
        boolean agree = (sc == S_AF && ac == A_AF) || (sc == S_REGULAR && ac == A_REGULAR) || (((sc == S_FAST && !afNa) || sc == S_SLOW) && ac == A_REGULAR);
        if (contradict) { q = 1; w.add("the two checks disagree"); }
        else if (agree) w.add("both checks agree");
        // was: else if (appSays && !strapSays) { q = Math.max(1, q - 1); w.add(sc == S_NONE ? "the band gave no result" : sc == S_INCONCLUSIVE ? "the band's check was inconclusive" : afNa ? AF_NA_WHY : "the band could not read it"); }      // 0.147.0 TN (was)
        else if (appSays && !strapSays) { q = Math.max(1, q - 1); w.add(sc == S_NONE ? "the strap gave no result" : sc == S_INCONCLUSIVE ? "the strap's check was inconclusive" : afNa ? AF_NA_WHY : "the strap could not read it"); }      // 0.147.0 TN: strap, not band
        // was: else if (strapSays && !appSays) { q = Math.max(1, q - 1); w.add("only the band's check judged it"); }      // 0.147.0 TN (was)
        else if (strapSays && !appSays) { q = Math.max(1, q - 1); w.add("only the strap's check judged it"); }      // 0.147.0 TN: strap, not band
        else if (sc == S_AF && ac == A_UNEVEN) { q = Math.max(1, q - 1); w.add("the app saw uneven gaps but not the AF pattern"); }
        // was: else if ((sc == S_FAST || sc == S_SLOW) && ac == A_AF) { q = Math.max(1, q - 1); w.add("the band saw a " + (sc == S_FAST ? "fast" : "slow") + " rate without the AF pattern"); }      // 0.147.0 TN (was)
        else if ((sc == S_FAST || sc == S_SLOW) && ac == A_AF) { q = Math.max(1, q - 1); w.add("the strap saw a " + (sc == S_FAST ? "fast" : "slow") + " rate without the AF pattern"); }      // 0.147.0 TN: strap, not band
        if (ac == A_UNEVEN || s.kind == UNEVEN) q = Math.min(q, 2);
        s.confidenceLevel = q;
        s.confidence = q >= 3 ? "high" : q == 2 ? "medium" : "low";
        s.confidenceWhy = join(w);
    }

    private static void addOnce(List<String> l, String t) { if (!l.contains(t)) l.add(t); }
    static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : i == l.size() - 1 ? " and " : ", ").append(l.get(i));
        return b.toString();
    }

    // was: /** One line for a list row: "Regular rhythm. Confidence high (clean signal and both checks agree)." */      // 0.150.0 U4 (was)
    // 0.149.0 P begin
    /** 0.149.0 (P1, DOCREPORT D1): the two separately labelled rhythm lines of the clinician pages, {strap's own result, MG Heart's own beat-timing check, summary}. The strap's words are
     *  StrapWords.label (the IFU wording), with its heart rate byte and its code. Pure; null input -> 'none saved' / 'not judged'. */
    static String[] twoChecks149(Statement s) {
        Input in = s == null ? null : s.in149;
        int code = in == null ? -1 : in.strapCode, hr = in == null ? -1 : in.strapHr;
        // was: String strap = code <= 0 ? "Strap's own result: none saved for this reading." : "Strap's own result: " + StrapWords.label(code, Math.max(0, hr)) + (hr > 0 ? ", " + hr + " bpm" : "") + " (result code " + code + ").";      // 0.155.0 STRAPCODE1 (was)
        String strap = code <= 0 ? "Strap's own result: none saved for this reading." : "Strap's own result: " + StrapWords.label(code, Math.max(0, hr)) + (hr >= CODE_MAX155 ? ", " + hr + " bpm" : hr > 0 ? ", " + TOO_SLOW155 : "") + " (result code " + code + ").";      // 0.155.0 STRAPCODE1
        String w = in == null || in.appWord == null ? "" : in.appWord.trim();
        int n = in == null ? -1 : in.intervals;
        // was: String app = w.isEmpty() || w.equals("-") ? "MG Heart's own beat-timing check: not judged on this reading." : "MG Heart's own beat-timing check: " + w + (n > 0 ? " (" + n + (appClass(w) == A_REGULAR ? " even beat gaps)" : " beat gaps judged)") : "") + ".";      // 0.150.0 U2 (was)
        String app = w.isEmpty() || w.equals("-") || w.toLowerCase(Locale.UK).startsWith("not judged") ? "MG Heart's own beat-timing check: not judged on this reading." : "MG Heart's own beat-timing check: " + w + (n > 0 ? " (" + n + (appClass(w) == A_REGULAR ? " even beat gaps)" : " beat gaps judged)") : "") + ".";      // 0.150.0 U2 (REVIEW149 SHOULD-1): the word 'Not judged' carries no 'N beat gaps judged' count (128 of 600 stored readings read 'Not judged (664 beat gaps judged).')
        String sum;
        if (s == null) sum = "";
        else if (s.kind == REGULAR && s.strapClass == S_REGULAR && s.appClass == A_REGULAR) sum = "Summary: regular rhythm; the two checks agree.";
        else if (s.neutral149 && s.headline.startsWith("The two checks disagree")) sum = "Summary: the two checks disagree. " + s.detail;
        else sum = "Summary: " + s.headline.substring(0, 1).toLowerCase(Locale.UK) + s.headline.substring(1) + ".";
        return new String[] { strap, app, sum };
    }
    /** DOCREPORT D1: what each line rests on (doctor page and Pro PDF), and its footnote (after 21 CFR 870.2345(b)(5)(ii)). */
    static final String STRAP_NOTE149 = "This is the strap's built-in classification, read with its heart rate the way WHOOP's app reads it. WHOOP's ECG feature is FDA-cleared (K243236); MG Heart is not WHOOP's app and is not cleared.";
    static final String APP_NOTE149 = "This is research software. Its rhythm model was tested on a public database (PhysioNet/CinC 2017: sensitivity 95 %, specificity 99.5 % on the recordings it judged) and has never been tested on AF recorded by a WHOOP strap.";
    static final String NOT_TESTED149 = "Not tested: pacemakers, other known arrhythmias, people under 22 (WHOOP's limits for its own feature), readings taken while moving.";
    // 0.149.0 P end
    /** One line for a list row: "Regular rhythm. Confidence high (clean signal and both checks agree)." */      // 0.150.0 U4 (REVIEW149 NIT-9): the javadoc back above its method
    static String oneLine(Statement s) {
        return s.headline + ". Confidence " + s.confidence + (s.confidenceWhy.isEmpty() ? "" : " (" + s.confidenceWhy + ")") + ".";
    }

    // ------------------------------------------------------------------ burden over days
    static final class Entry {
        long unixS; int kind;
        Entry(long unixS, int kind) { this.unixS = unixS; this.kind = kind; }
    }

    static final class Day {
        String date;                     // yyyy-MM-dd, local
        int readings, judged, afLike, irregular;      // irregular includes afLike
        double afShare = Double.NaN, irregularShare = Double.NaN;     // NaN when nothing was judged that day
    }

    /** One Day per local calendar day from the day of fromS to the day of toS (empty days included, for the chart). */
    static List<Day> byDay(List<Entry> es, TimeZone tz, long fromS, long toS) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.UK); f.setTimeZone(tz);
        Map<String, Day> m = new LinkedHashMap<String, Day>();
        java.util.Calendar c = java.util.Calendar.getInstance(tz, Locale.UK); c.setTimeInMillis(fromS * 1000L);
        c.set(java.util.Calendar.HOUR_OF_DAY, 12); c.set(java.util.Calendar.MINUTE, 0); c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0);      // noon: never skips a 23 h or 25 h day
        String last = f.format(new Date(toS * 1000L));
        for (int guard = 0; guard < 4000; guard++) {
            String k = f.format(c.getTime());
            Day d = new Day(); d.date = k; m.put(k, d);
            if (k.compareTo(last) >= 0) break;
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        if (es != null) for (Entry e : es) {
            if (e.unixS < fromS || e.unixS > toS) continue;
            Day d = m.get(f.format(new Date(e.unixS * 1000L))); if (d == null) continue;
            d.readings++;
            if (e.kind != NOT_JUDGED) d.judged++;
            if (e.kind == AF_LIKE) d.afLike++;
            if (e.kind == AF_LIKE || e.kind == EARLY_BEATS || e.kind == UNEVEN || e.kind == MIXED) d.irregular++;
        }
        List<Day> out = new ArrayList<Day>(m.values());
        for (Day d : out) if (d.judged > 0) { d.afShare = d.afLike / (double) d.judged; d.irregularShare = d.irregular / (double) d.judged; }
        return out;
    }

    /** Bar heights (0..maxH) of the AF-like share per day; NaN = no judged reading that day (draw a dot on the axis, not a bar). */
    static double[] barHeights(List<Day> days, double maxH) {
        double[] h = new double[days.size()];
        for (int i = 0; i < h.length; i++) h[i] = Double.isNaN(days.get(i).afShare) ? Double.NaN : days.get(i).afShare * maxH;
        return h;
    }

    /** "Over 14 days: a pattern like AF in 2 of 9 judged readings (22 %); any irregular rhythm in 3 (33 %); 1 reading could not be judged. This is a share of your readings, not of your time." */
    static String summary(List<Day> days) {
        int r = 0, j = 0, a = 0, i = 0;
        for (Day d : days) { r += d.readings; j += d.judged; a += d.afLike; i += d.irregular; }
        String span = days.size() == 1 ? "1 day" : days.size() + " days";
        if (r == 0) return "No ECG readings in " + (days.size() == 1 ? "this day." : "these " + span + ".");
        if (j == 0) return "Over " + span + ": " + r + (r == 1 ? " reading" : " readings") + ", none could be judged.";
        String s = String.format(Locale.UK, "Over %s: a pattern like AF in %d of %d judged readings (%.0f %%); any irregular rhythm in %d (%.0f %%)", span, a, j, 100.0 * a / j, i, 100.0 * i / j);
        int nj = r - j;
        if (nj > 0) s += "; " + nj + (nj == 1 ? " reading" : " readings") + " could not be judged";
        return s + ". This is a share of your readings, not of your time.";
    }
}
