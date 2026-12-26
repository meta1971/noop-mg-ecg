package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) a reading HrGuards stopped says so in amber. (SAFELINE) a reading whose rhythm was not judged is never a green card.
// FILE VERSION 0.147.0 (19 Dec 2026): (S6) R height clause: rises with hours awake, not contact. (PR) a short PR on the wrist lead alone is not amber: the colour follows your usual and the clause says why (lead I = chest strap, lead III 30-50 ms longer; Reading.wristLead147). (TN) strap, not band.
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) the clause gives QTc's offset as 8.3 ms (it said 8, so 'QTc 441 ... compared as 450' read as a wrong sum).
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 3): PR, QRS and QTc are compared with the adult range as value + MetricMeaning.leadOffset (lead I reads shorter than a 12-lead;
//   the red-edge confirmation of earlier readings too), and the clause says "compared as N because lead I reads about K ms short of a 12-lead". The value shown is unchanged.
// FILE VERSION 0.117.0 (6 Dec 2026, U1): NEW. Four to six plain sentences for one ECG reading, from its numbers and the person's own usual, with one colour per number; no alarm words.
//   Pure Java (no Android); the meaning texts are MetricMeaning's. Nothing here invents a figure: a sentence names only values it was given.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) the colours as decided for 0.117.0. Own call = Baseline.judge (the reading's own uncertainty, root-sum-square with a method bridge's), passed in
//   per number as Own (band p10 to p90 of comparable earlier readings, the call, the 2 newest comparable earlier values); MetricMeaning's uncertainty is used only for the adult and red edges.
//   GREEN inside your usual or within the error of its edge (AMBER_NEEDS_CLEAR = true), also at an adult edge; AMBER a clear change from your usual, or past an adult edge without a usual.
//   Heart rate, QRS and QTc past the red edge: RED only when 1 of the 2 newest comparable earlier readings (Baseline.recent: 30 days, the same day allowed) is past the same edge, with the
//   CONFIRMED sentence first and the safety line last; otherwise AMBER, the "take it again" sentence first and the SINGLE clause (review: heart rate joined this rule, red low edge 40 bpm;
//   PR has no red edge, amber at most). An AF-like rhythm stays red on one reading (it comes and goes). Noise, R height and the grade colour only their own chips.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class ReadingSummary {
    private ReadingSummary() {}

    static final int GREY = 0, GREEN = 1, AMBER = 2, RED = 3;
    static final String[] COLOUR = { "grey", "green", "amber", "red" };
    /** Rhythm classes (the report's word: RhythmRule.wordText). */
    static final int REGULAR = 0, EARLY_BEATS = 1, INCONCLUSIVE = 2, AF_LIKE = 3, NOT_JUDGED = 4;
    /** 0.117.0 (B1): the app's timing regular (or early beats) but the band's own check AF-like (RhythmStatement MIXED: never called regular). */
    static final int MIXED = 5;
    /** 0.117.0 decision: amber only for a clear change (outside your usual by more than the reading's own error); a value within that error of the edge stays green. */
    static final boolean AMBER_NEEDS_CLEAR = true;
    /** Comparable earlier readings a usual needs (Baseline.Options.minN). */
    static final int BAND_MIN = 8;

    /** Measures that colour their own chip but not the card: they describe the signal and the contact, not the heart. */
    static final List<String> COLOUR_EXEMPT = Arrays.asList(MetricMeaning.NOISE, MetricMeaning.R, MetricMeaning.GRADE);
    /** Numbers that turn red only when a second comparable reading confirms it (PR has no red edge, so it stays amber at most; heart rate joined in review). */
    static final List<String> CONFIRM = Arrays.asList(MetricMeaning.HR, MetricMeaning.PR, MetricMeaning.QRS, MetricMeaning.QTC);

    static final String REPEAT_FIRST = "Take this reading again before reading anything into it: sit for 5 minutes, rest the forearm on a table and keep the fingers still on the clasp for at least 2 minutes.";
    /** Appended to the clause of an interval past its red edge on one reading only. */
    static final String SINGLE = "; one reading only, so take it again: it is marked red only when 2 of your last 3 comparable readings show it";
    static final String REPEAT_THEN_DOCTOR = "If a repeat reading shows the same, show the reports to a doctor (tap Rhythm timing for what to ask).";      // review: only an AF-like rhythm is red on one reading

    // ------------------------------------------------------------------ inputs
    /** Baseline call codes as Own carries them (Baseline.NO_VALUE ... CLEAR_LOW); NONE = no usual was looked up. */
    static final int NONE = -1;

    /** Your usual for one number and where this reading sits against it (from Baseline.band and Baseline.judge), in the unit of the summary. */
    static final class Own {
        int code = NONE; int n; boolean enough; int need = BAND_MIN;
        double p10 = Double.NaN, p25 = Double.NaN, med = Double.NaN, p75 = Double.NaN, p90 = Double.NaN;
        double u = Double.NaN;            // the call's uncertainty: the reading's own, root-sum-square with the bridge's (Baseline.Call.u)
        int bucket = -1; double windowDays = Double.NaN; boolean hourMoved; String newSince = "";
        /** Up to 2 newest comparable earlier values (Baseline.recent, the same day allowed), newest first; null = not looked up. */
        double[] recent;

        /** From a Baseline band and its call; scale turns the band's unit into the summary's (R: 0.001, uV to mV). */
        static Own of(Baseline.Band b, Baseline.Call c, double scale) {
            Own o = new Own(); if (b == null) return o;
            o.n = b.n; o.enough = b.enough; o.code = c == null ? (b.enough ? Baseline.NO_VALUE : b.newMethod ? Baseline.NEW_METHOD : Baseline.NOT_ENOUGH) : c.code;
            o.p10 = b.p10 * scale; o.p25 = b.p25 * scale; o.med = b.med * scale; o.p75 = b.p75 * scale; o.p90 = b.p90 * scale;
            o.u = c == null ? Double.NaN : c.u * scale; o.bucket = b.bucket; o.windowDays = b.windowDays; o.hourMoved = !Double.isNaN(b.perHour);
            if (b.newMethod && b.m != null) o.newSince = b.m.key.equals("r") || b.m.key.equals("hrv") ? " since 0.116.0" : "";
            return o;
        }

        /** "evening readings, last 30 days"; "last 90 days" when every time of day was used. */
        String ctx() {
            String w = Double.isNaN(windowDays) ? "" : "last " + (int) Math.round(windowDays) + " days";
            String b = hourMoved ? "moved to this hour of the day" : bucket == 0 ? "morning readings" : bucket == 1 ? "afternoon readings" : bucket == 2 ? "evening readings" : "";
            return b.isEmpty() ? w : w.isEmpty() ? b : b + ", " + w;
        }
    }

    /** Your usual for each number of the summary (null = none looked up). */
    static final class Usual { Own hr, rmssd, noise, r, pr, qrs, qtc; }

    /** One reading's numbers as the report shows them; NaN = not measured or withheld. */
    static final class Reading {
        char grade = '?'; int cleanPct = -1;
        int rhythm = NOT_JUDGED, rhythmBeats = -1, early = -1;
        double hr = Double.NaN, rmssd = Double.NaN, noiseUv = Double.NaN, rMv = Double.NaN;
        double prMs = Double.NaN, qrsMs = Double.NaN, qtcMs = Double.NaN;
        /** Why the intervals were not given, in plain words (e.g. the QT gate), or null. */
        String intervalsWhy;
        String guard151;      // 0.151.0 HRFIX: HrGuards' words when the beats could not be counted safely; null = none
        boolean female;
        // was: boolean wristLead147 = true;      // 0.147.0 PR: the reading is lead I on the wrist (the usual way; EcgReport sets it from the reading's lead class)      // 0.155.0 SEGFIX (was)
        boolean wristLead147 = true, leadI155 = true;      // 0.147.0 PR: the reading is lead I on the wrist (the usual way; EcgReport sets it from the reading's lead class)      // 0.155.0 SEGFIX
    }

    // ------------------------------------------------------------------ one number judged
    static final int OWN_NONE = 0, OWN_FEW = 1, OWN_WIDE = 2, OWN_IN = 3, OWN_JUST_LO = 4, OWN_JUST_HI = 5, OWN_CLEAR_LO = 6, OWN_CLEAR_HI = 7, OWN_NEW = 8;
    static final int AD_NONE = 0, AD_IN = 1, AD_EDGE_LO = 2, AD_EDGE_HI = 3, AD_OUT_LO = 4, AD_OUT_HI = 5;

    static final class Line {
        String id; int colour = GREY, own = OWN_NONE, adult = AD_NONE; double value = Double.NaN, u = Double.NaN;
        /** Past the red edge: confirmed by an earlier comparable reading (red), or on this reading only (amber, take it again). */
        boolean confirmed, single; int confirmK, confirmN;
        /** Full text for the tap sheet ("THIS READING" row). */
        String text = "";
        /** The short clause the summary sentences use. */
        String clause = "";
    }

    // was: static Line judge(MetricMeaning m, double raw, Own own) {      // 0.155.0 SEGFIX (was)
    static Line judge(MetricMeaning m, double raw, Own own) { return judge(m, raw, own, true); }      // 0.155.0 SEGFIX
    static Line judge(MetricMeaning m, double raw, Own own, boolean leadI) {      // leadI false = no estimate for wrist and ankle together: compared as measured      // 0.155.0 SEGFIX
        Line l = new Line(); l.id = m.id;
        if (Double.isNaN(raw)) { l.clause = m.label + " not measured"; l.text = l.clause + "."; return l; }
        double v = Double.parseDouble(String.format(Locale.US, "%." + m.dec + "f", raw));      // judge the number as shown
        l.value = v; l.u = own != null && !Double.isNaN(own.u) ? own.u : m.uncAt(v);
        // adult range (MetricMeaning's edges and uncertainty); 0.122.0: the value plus the lead-I offset (PR, QRS, QTc) is what is compared, the shown value stays as measured
        // was: double va = m.forRange(v);      // 0.155.0 SEGFIX (was)
        double va = m.forRange(v, leadI), vh = m.forHigh(v, leadI);      // 0.155.0 SEGFIX
        if (!m.hasRange()) l.adult = AD_NONE;
        else if (!Double.isNaN(m.redLow) && va < m.redLow) l.adult = AD_OUT_LO;
        // was: else if (!Double.isNaN(m.redHigh) && va > m.redHigh) l.adult = AD_OUT_HI;      // 0.155.0 RVFIX (was)
        else if (!Double.isNaN(m.redHigh) && vh > m.redHigh) l.adult = AD_OUT_HI;      // 0.155.0 RVFIX
        else if (!Double.isNaN(m.low) && va < m.low) l.adult = AD_EDGE_LO;
        // was: else if (!Double.isNaN(m.high) && va > m.high) l.adult = AD_EDGE_HI;      // 0.155.0 RVFIX (was)
        else if (!Double.isNaN(m.high) && vh > m.high) l.adult = AD_EDGE_HI;      // 0.155.0 RVFIX
        else l.adult = AD_IN;
        // your own usual: the Baseline call as given
        if (own == null || own.code == NONE || own.code == Baseline.NO_VALUE) l.own = OWN_NONE;
        else if (own.code == Baseline.NEW_METHOD) l.own = OWN_NEW;
        else if (own.code == Baseline.NOT_ENOUGH || !own.enough) l.own = OWN_FEW;
        else if (tooSpread(m, own)) l.own = OWN_WIDE;
        else if (own.code == Baseline.USUAL) l.own = OWN_IN;
        else if (own.code == Baseline.EDGE_LOW) l.own = OWN_JUST_LO;
        else if (own.code == Baseline.EDGE_HIGH) l.own = OWN_JUST_HI;
        else if (own.code == Baseline.CLEAR_LOW) l.own = OWN_CLEAR_LO;
        else if (own.code == Baseline.CLEAR_HIGH) l.own = OWN_CLEAR_HI;
        else l.own = OWN_NONE;
        boolean hasOwn = l.own == OWN_IN || l.own == OWN_JUST_LO || l.own == OWN_JUST_HI || l.own == OWN_CLEAR_LO || l.own == OWN_CLEAR_HI;
        // colour
        boolean out = l.adult == AD_OUT_LO || l.adult == AD_OUT_HI, edge = l.adult == AD_EDGE_LO || l.adult == AD_EDGE_HI;
        if (out && CONFIRM.contains(m.id)) {
            int k = 1, n = 1;
            // was: if (own != null && own.recent != null) for (double x : own.recent) { if (Double.isNaN(x)) continue; n++; if (l.adult == AD_OUT_HI ? m.forRange(x) > m.redHigh : m.forRange(x) < m.redLow) k++; }      // 0.122.0: + lead offset      // 0.155.0 SEGFIX (was)
            if (own != null && own.recent != null) for (double x : own.recent) { if (Double.isNaN(x)) continue; n++; if (l.adult == AD_OUT_HI ? m.forHigh(x, leadI) > m.redHigh : m.forRange(x, leadI) < m.redLow) k++; }      // 0.122.0: + lead offset      // 0.155.0 SEGFIX
            l.confirmK = k; l.confirmN = n;
            if (k >= 2) { l.colour = RED; l.confirmed = true; } else { l.colour = AMBER; l.single = true; }
        } else if (out) l.colour = RED;                                              // a red edge outside CONFIRM (none since review)
        else if (l.own == OWN_IN) l.colour = GREEN;                                  // inside your usual stays green, also at an adult edge; the words still name the edge
        else if (l.own == OWN_JUST_LO || l.own == OWN_JUST_HI) l.colour = AMBER_NEEDS_CLEAR ? GREEN : AMBER;      // within the reading's own error of your usual
        else if (l.own == OWN_CLEAR_LO || l.own == OWN_CLEAR_HI) l.colour = AMBER;
        else l.colour = edge ? AMBER : l.adult == AD_IN ? GREEN : GREY;
        // words
        // was: String ownW = ownPhrase(m, l, own), adult = adultPhrase(m, l);      // 0.155.0 SEGFIX (was)
        String ownW = ownPhrase(m, l, own), adult = adultPhrase(m, l, leadI);      // 0.155.0 SEGFIX
        StringBuilder c = new StringBuilder(m.say).append(' ').append(m.fmt(v));
        if (l.adult >= AD_EDGE_LO) { c.append(" is ").append(adult); if (!ownW.isEmpty()) c.append("; ").append(ownW); }
        else if (!ownW.isEmpty() && !adult.isEmpty()) c.append(" is ").append(ownW).append(", and ").append(adult);
        else if (!ownW.isEmpty()) c.append(" is ").append(ownW);
        else if (!adult.isEmpty()) c.append(" is ").append(adult);
        if (l.single) c.append(SINGLE);
        l.clause = c.toString();
        StringBuilder t = new StringBuilder(l.clause).append('.');
        String why = l.adult == AD_EDGE_LO || l.adult == AD_OUT_LO ? m.lowWhy : l.adult == AD_EDGE_HI || l.adult == AD_OUT_HI ? m.highWhy : "";
        if (!why.isEmpty()) t.append(' ').append(why);
        if (l.adult == AD_NONE && !m.noRange.isEmpty()) t.append(" No usual adult range is used: ").append(m.noRange).append('.');
        if (l.colour == RED) { t.insert(0, l.confirmed ? confirmedSentence(m, l) + " " : "Take the reading again first. "); if (!m.doctor.isEmpty()) t.append(' ').append(m.doctor); }
        else if (l.single) t.insert(0, "Take the reading again first. ");
        l.text = t.toString();
        return l;
    }

    // 0.147.0 PR begin
    /** OBSERVED (ECGH10 3, 9 of 9 paired runs): lead I through this strap reads PR short, a chest strap reads it just as short (116 ms) and lead III at the ankle 30-50 ms longer. So on the wrist lead a PR
     *  under the adult edge is not coloured amber (unless your own usual calls it lower): the colour follows your usual and the clause carries this note. */
    static final String PR_WRIST_NOTE = " (the wrist lead reads PR short; a chest strap reads it just as short and lead III at the ankle 30 to 50 ms longer, so it is not flagged on the wrist lead alone)";
    static void wristPr147(Line pl, Reading r) {
        if (pl == null || r == null || !r.wristLead147) return;
        if (!(pl.adult == AD_EDGE_LO || pl.adult == AD_OUT_LO) || pl.own == OWN_CLEAR_LO || pl.own == OWN_JUST_LO) return;
        if (pl.colour == AMBER || pl.colour == RED) { pl.colour = pl.own == OWN_IN ? GREEN : GREY; pl.single = false; pl.confirmed = false; }
        if (!pl.clause.contains(PR_WRIST_NOTE)) { pl.clause = pl.clause.replace(SINGLE, "") + PR_WRIST_NOTE; pl.text = pl.text.replace("Take the reading again first. ", "") + PR_WRIST_NOTE.trim() + "."; }
    }
    // 0.147.0 PR end
    /** A usual wider than the measure allows is not used (a guard: an HRV usual of 1 to 202 ms says the history holds noisy readings, not what is usual). */
    static boolean tooSpread(MetricMeaning m, Own o) {
        if (o == null || Double.isNaN(o.p10) || Double.isNaN(o.p90)) return false;
        if (!Double.isNaN(m.bandMaxWidth) && o.p90 - o.p10 > m.bandMaxWidth) return true;
        return !Double.isNaN(m.maxBandRatio) && o.p10 > 0 && o.p90 / o.p10 > m.maxBandRatio;
    }

    /** "2 of your last 3 comparable readings show QTc outside the usual adult range (390 to 450 ms for men), so it is worth showing these reports to a doctor (tap the number for what to ask)." */
    static String confirmedSentence(MetricMeaning m, Line l) {
        String who = l.confirmN == 2 && l.confirmK == 2 ? "This reading and the comparable one before it both show " : l.confirmK + " of your last " + l.confirmN + " comparable readings show ";      // review: not "2 of your last 2"
        return who + lower(m.say) + " outside the usual adult range (" + m.rangeShort + "), so it is worth showing these reports to a doctor (tap the number for what to ask).";
    }

    private static String range(MetricMeaning m, Own o) { return m.num(o.p10) + " to " + m.num(o.p90) + (m.unit.isEmpty() || m.unit.equals("%") ? "" : " " + m.unit); }

    private static String ownPhrase(MetricMeaning m, Line l, Own o) {
        String w = o == null || o.ctx().isEmpty() ? "" : " (" + o.ctx() + ")";
        switch (l.own) {
            case OWN_IN: return "inside your usual " + range(m, o) + w;
            case OWN_JUST_LO: return "just below your usual " + range(m, o) + w + ", within this strap's error";
            case OWN_JUST_HI: return "just above your usual " + range(m, o) + w + ", within this strap's error";
            case OWN_CLEAR_LO: return "a clear change, below your usual " + range(m, o) + w + " by more than this strap's error of about " + m.fmt(l.u);
            case OWN_CLEAR_HI: return "a clear change, above your usual " + range(m, o) + w + " by more than this strap's error of about " + m.fmt(l.u);
            case OWN_FEW: return "not yet compared with your usual (it needs " + o.need + " comparable readings, so far " + o.n + ")";
            case OWN_NEW: return "not yet compared with your usual: measured a new way" + o.newSince + " (" + o.n + " of " + o.need + " readings so far)";
            case OWN_WIDE: return "not compared with your usual, which is too spread to use (" + range(m, o) + " over " + o.n + " readings, so some earlier readings were probably noisy)";
            default: return "";
        }
    }

    // was: private static String adultPhrase(MetricMeaning m, Line l) {      // 0.155.0 SEGFIX (was)
    private static String adultPhrase(MetricMeaning m, Line l, boolean leadI) {      // 0.155.0 SEGFIX
        // was: String off = m.leadOffset == 0 || Double.isNaN(l.value) ? "" : ", compared as " + m.fmt(Math.round(m.forRange(l.value))) + " because lead I reads about " + (m.leadOffset == Math.rint(m.leadOffset) ? String.valueOf(Math.round(m.leadOffset)) : String.format(Locale.UK, "%.1f", m.leadOffset)) + " ms short of a 12-lead";      // REV122: QTc's 8.3, not 8      // 0.122.0      // 0.155.0 SEGFIX (was)
        String off = MetricMeaning.QTC.equals(m.id) && (l.adult == AD_EDGE_HI || l.adult == AD_OUT_HI) ? ", checked as " + m.fmt(Math.round(m.forHigh(l.value, leadI))) + " (8.3 ms added, to be on the safe side)" : m.leadOffset == 0 || !leadI || Double.isNaN(l.value) ? "" : ", compared as " + m.fmt(Math.round(m.forRange(l.value))) + ", an estimate for wrist and ankle together (the wrist alone reads about " + Math.round(m.forRange(l.value) - l.value) + " ms short)";      // 0.155.0 SEGFIX
        switch (l.adult) {
            case AD_IN: return "inside the usual adult range (" + m.rangeShort + ")" + off;
            case AD_EDGE_LO: return "below the usual adult range (" + m.rangeShort + ")" + off;
            case AD_EDGE_HI: return "above the usual adult range (" + m.rangeShort + ")" + off;
            case AD_OUT_LO: case AD_OUT_HI: return "outside the usual adult range (" + m.rangeShort + ")" + off;
            default: return "";
        }
    }

    // ------------------------------------------------------------------ the whole reading
    static final class Result {
        final List<Line> lines = new ArrayList<>();
        final List<String> sentences = new ArrayList<>();
        /** The heart colour of each sentence (the highest colour of the card-colouring lines it names; GREY for the lead and the safety sentence). */
        final List<Integer> tone = new ArrayList<>();
        int colour = GREY;
        boolean repeatFirst, confirmed;
        /** Index of the lead sentence (REPEAT_FIRST or the confirmed one), -1 none; index of the closing safety sentence, -1 none. */
        int lead = -1, safety = -1;
        String text() { StringBuilder s = new StringBuilder(); for (String x : sentences) { if (s.length() > 0) s.append(' '); s.append(x); } return s.toString(); }
        Line line(String id) { for (Line l : lines) if (l.id.equals(id)) return l; return null; }
        /** The first heart sentence: the first after the lead that carries the card's colour (it says why the card has it), else the heart-rate sentence; "" when there is none. */
        String firstHeart() {
            if (sentences.isEmpty()) return "";
            int from = lead >= 0 ? lead + 1 : 0, to = safety >= 0 ? safety : sentences.size();
            for (int i = from; i < to; i++) if (tone.get(i) == colour) return sentences.get(i);
            return from + 1 < to ? sentences.get(from + 1) : from < to ? sentences.get(from) : sentences.get(0);
        }
    }

    /** The report's rhythm word (RhythmRule.wordText) to a class. */
    static int rhythmOf(String word) {
        if (word == null) return NOT_JUDGED;
        String w = word.trim().toLowerCase(Locale.UK);
        if (w.startsWith("regular")) return REGULAR;
        if (w.startsWith("af")) return AF_LIKE;
        if (w.startsWith("early")) return EARLY_BEATS;
        if (w.startsWith("inconclusive") || w.startsWith("irregular")) return INCONCLUSIVE;
        return NOT_JUDGED;
    }

    private static void add(Result res, String s, int tone) { res.sentences.add(s); res.tone.add(tone); }

    static Result build(Reading r, Usual base) {
        Result res = new Result();
        if (base == null) base = new Usual();
        boolean usable = r.grade == 'A' || r.grade == 'B' || r.grade == 'C';

        // ---- rhythm and quality: one sentence
        Line rl = new Line(); rl.id = MetricMeaning.RHYTHM;
        String rs;
        switch (usable ? r.rhythm : NOT_JUDGED) {
            case REGULAR: rl.colour = GREEN; rs = "a regular rhythm" + (r.rhythmBeats > 0 ? " (" + r.rhythmBeats + " even beats in a row)" : "") + ", the pattern of a normal rhythm, though timing alone cannot show everything"; break;
            case EARLY_BEATS: rl.colour = AMBER; rs = "a regular rhythm with " + (r.early > 0 ? r.early + " early " + (r.early == 1 ? "beat" : "beats") : "some early beats") + ", which happen now and then in most healthy adults"; break;
            case INCONCLUSIVE: rl.colour = AMBER; rs = "an inconclusive rhythm: the gaps between beats were uneven, which movement, a lifted finger or early beats cause most often"; break;
            case AF_LIKE: rl.colour = RED; rs = "beat timing that was irregular in the way it is in atrial fibrillation (this screen reads timing only and cannot say what it is)"; break;
            // was: case MIXED: rl.colour = AMBER; rs = "a mixed rhythm result: the app's beat timing was regular, but the band's own check saw a pattern like atrial fibrillation, so take it again"; break;      // 0.147.0 TN (was)
            case MIXED: rl.colour = AMBER; rs = "a mixed rhythm result: the app's beat timing was regular, but the strap's own check saw a pattern like atrial fibrillation, so take it again"; break;      // 0.147.0 TN: strap, not band
            // was: default: rl.colour = GREY; rs = "too few clean beats in a row to judge the rhythm"; break;      // 0.151.0 HRFIX (was)
            default: rl.colour = r.guard151 != null ? AMBER : GREY; rs = r.guard151 != null ? "a rhythm that was not judged, for the reason given next" : "too few clean beats in a row to judge the rhythm"; break;      // 0.151.0 HRFIX
        }
        rl.clause = rs; rl.text = cap(rs) + ".";
        if (rl.colour == RED) rl.text = "Take the reading again first. " + rl.text + " " + MetricMeaning.get(MetricMeaning.RHYTHM).doctor;
        res.lines.add(rl);

        Line gl = new Line(); gl.id = MetricMeaning.GRADE;
        String gw = r.grade == 'A' ? "excellent" : r.grade == 'B' ? "good" : r.grade == 'C' ? "fair" : "poor";
        gl.colour = r.grade == 'A' || r.grade == 'B' ? GREEN : r.grade == 'C' ? AMBER : GREY;
        String q = "grade " + r.grade + " (" + gw + ") reading" + (r.cleanPct >= 0 ? ", " + r.cleanPct + " % of the seconds clean" : "");
        Line nl = judge(MetricMeaning.get(MetricMeaning.NOISE), r.noiseUv, base.noise);
        if (!Double.isNaN(r.noiseUv)) res.lines.add(nl);
        String noisy = "";
        if (nl.own == OWN_CLEAR_HI)
            noisy = "; the noise between beats (" + MetricMeaning.get(MetricMeaning.NOISE).fmt(nl.value) + ") was clearly above your usual, so a relaxed hand and a resting forearm would steady the numbers";
        gl.clause = q; gl.text = cap(q) + "."; res.lines.add(gl);

        if (!usable) {
            add(res, "There was not enough clean signal to measure this reading (" + q + ").", GREY);
            add(res, "Rest your forearm on a table, keep the fingers flat and still on the clasp for at least a minute, and take it again; a poor reading says nothing about the heart.", GREY);
            res.colour = GREY;
            return res;
        }

        // ---- numbers
        MetricMeaning mHr = MetricMeaning.get(MetricMeaning.HR), mHrv = MetricMeaning.get(MetricMeaning.RMSSD), mR = MetricMeaning.get(MetricMeaning.R);
        MetricMeaning mPr = MetricMeaning.get(MetricMeaning.PR), mQrs = MetricMeaning.get(MetricMeaning.QRS), mQtc = MetricMeaning.qtcFor(r.female);
        Line hl = judge(mHr, r.hr, base.hr);
        boolean uneven = r.rhythm == AF_LIKE || r.rhythm == INCONCLUSIVE;
        Line vl = judge(mHrv, uneven ? Double.NaN : r.rmssd, base.rmssd);
        if (uneven) { vl.clause = "HRV is not given when the beat timing is uneven"; vl.text = vl.clause + "."; vl.colour = GREY; }
        Line rhl = judge(mR, r.rMv, base.r);
        // was: if (rhl.colour == AMBER) rhl.clause += " (R height follows contact and the time of day, not the heart)";      // 0.147.0 S6 (was)
        if (rhl.colour == AMBER) rhl.clause += " (R height rises with hours awake, not with contact; on its own it is not a heart sign)";      // 0.147.0 S6
        // was: Line pl = judge(mPr, r.prMs, base.pr), ql = judge(mQrs, r.qrsMs, base.qrs), tl = judge(mQtc, r.qtcMs, base.qtc);      // 0.155.0 SEGFIX (was)
        Line pl = judge(mPr, r.prMs, base.pr, r.leadI155), ql = judge(mQrs, r.qrsMs, base.qrs, r.leadI155), tl = judge(mQtc, r.qtcMs, base.qtc, r.leadI155);      // 0.155.0 SEGFIX
        wristPr147(pl, r);      // 0.147.0 PR: a short PR on the wrist lead alone is a note, not amber
        res.lines.add(hl); res.lines.add(vl); res.lines.add(rhl); res.lines.add(pl); res.lines.add(ql); res.lines.add(tl);

        for (Line l : res.lines) if (!COLOUR_EXEMPT.contains(l.id)) res.colour = Math.max(res.colour, l.colour);      // the card colour is the heart's
        if (r.rhythm == NOT_JUDGED && res.colour == GREEN) res.colour = GREY;      // 0.151.0 SAFELINE: a reading whose rhythm was not judged is never a green card
        Line conf = null; boolean single = false;
        for (Line l : new Line[] { pl, ql, tl, hl }) { if (l.confirmed && conf == null) conf = l; if (l.single) single = true; }      // review: heart rate confirms like the intervals
        res.confirmed = conf != null;
        boolean singleRed = rl.colour == RED;      // an AF-like rhythm: red on one reading
        res.repeatFirst = !res.confirmed && (singleRed || single);

        // ---- sentences (4 to 6)
        if (res.confirmed) { res.lead = 0; add(res, confirmedSentence(conf.id.equals(MetricMeaning.QTC) ? mQtc : MetricMeaning.get(conf.id), conf), GREY); }
        else if (res.repeatFirst) { res.lead = 0; add(res, REPEAT_FIRST, GREY); }
        add(res, "A " + q + ", with " + rs + noisy + ".", rl.colour == GREEN ? GREY : rl.colour);      // a regular rhythm does not make this the first heart sentence
        if (r.guard151 != null) add(res, r.guard151, AMBER);      // 0.151.0 HRFIX
        String hrS = cap(hl.clause) + (hl.adult >= AD_EDGE_LO ? ". " + why(mHr, hl) : "");
        String hrvS = cap(vl.clause) + (vl.own == OWN_NONE && !Double.isNaN(vl.value) ? "; " + mHrv.noRange : "");
        if (res.lead >= 0) add(res, trimDot(hrS) + "; " + lower(hrvS) + ".", Math.max(hl.colour, vl.colour));
        else { add(res, trimDot(hrS) + ".", hl.colour); add(res, trimDot(hrvS) + ".", vl.colour); }

        List<Line> adultOff = new ArrayList<>(), rest = new ArrayList<>(); List<String> missing = new ArrayList<>();
        for (Line l : new Line[] { pl, ql, tl, rhl }) {
            if (Double.isNaN(l.value)) { if (l != rhl) missing.add(shortName(l.id)); continue; }
            if (l.adult >= AD_EDGE_LO) adultOff.add(l); else rest.add(l);
        }
        java.util.Collections.sort(rest, new java.util.Comparator<Line>() { @Override public int compare(Line x, Line y) { return Integer.compare(y.colour, x.colour); } });      // amber before green
        if (!adultOff.isEmpty()) {
            StringBuilder s = new StringBuilder(); int tone = GREY;
            for (Line l : adultOff) {
                if (s.length() > 0) s.append(' ');
                MetricMeaning m = l.id.equals(MetricMeaning.QTC) ? mQtc : MetricMeaning.get(l.id);
                s.append(cap(l.clause)).append('.');
                String w = why(m, l); if (!w.isEmpty()) s.append(' ').append(w.endsWith(".") ? w : w + ".");
                if (!COLOUR_EXEMPT.contains(l.id)) tone = Math.max(tone, l.colour);
            }
            add(res, s.toString(), tone);
        }
        StringBuilder s2 = new StringBuilder(); int tone2 = GREY;
        for (int i = 0; i < rest.size(); i++) { if (i > 0) s2.append("; "); s2.append(i == 0 ? rest.get(i).clause : lower(rest.get(i).clause)); if (!COLOUR_EXEMPT.contains(rest.get(i).id)) tone2 = Math.max(tone2, rest.get(i).colour); }
        if (!missing.isEmpty()) {
            if (s2.length() > 0) s2.append("; ");
            s2.append(cap(join(missing))).append(missing.size() == 1 ? " was" : " were").append(" not measured this time")
              .append(r.intervalsWhy != null && !r.intervalsWhy.isEmpty() ? " (" + r.intervalsWhy + ")" : "")
              .append(uneven ? ", as they are not measured when the beat timing is uneven" : ", and a stiller, longer hold usually gives them");
        }
        if (s2.length() > 0) add(res, cap(s2.toString()) + ".", tone2);
        if (res.colour == RED) { add(res, res.confirmed ? MetricMeaning.SAFETY : REPEAT_THEN_DOCTOR + " " + MetricMeaning.SAFETY, GREY); res.safety = res.sentences.size() - 1; }
        while (res.sentences.size() > 6) {      // never more than 6: fold the two before the closing one (or the last two) together
            int n = res.sentences.size(), j = res.safety >= 0 ? n - 3 : n - 2;
            String a = res.sentences.get(j), b2 = res.sentences.get(j + 1); int ta = res.tone.get(j), tb = res.tone.get(j + 1);
            res.sentences.remove(j + 1); res.tone.remove(j + 1);
            res.sentences.set(j, trimDot(a) + "; " + lower(b2)); res.tone.set(j, Math.max(ta, tb));
            if (res.safety >= 0) res.safety = res.sentences.size() - 1;
        }
        return res;
    }

    private static String why(MetricMeaning m, Line l) {
        if (l.adult == AD_EDGE_LO || l.adult == AD_OUT_LO) return m.lowWhy;
        if (l.adult == AD_EDGE_HI || l.adult == AD_OUT_HI) return m.highWhy;
        return "";
    }

    private static String shortName(String id) {
        return MetricMeaning.PR.equals(id) ? "PR" : MetricMeaning.QRS.equals(id) ? "QRS" : MetricMeaning.QTC.equals(id) ? "QTc" : id;
    }

    private static String join(List<String> v) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < v.size(); i++) { if (i > 0) s.append(i == v.size() - 1 ? " and " : ", "); s.append(v.get(i)); }
        return s.toString();
    }

    static String cap(String s) { return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    private static String lower(String s) {
        if (s == null || s.length() < 2) return s == null ? "" : s;
        return Character.isUpperCase(s.charAt(0)) && Character.isLowerCase(s.charAt(1)) ? Character.toLowerCase(s.charAt(0)) + s.substring(1) : s;      // "Heart rate" -> "heart rate"; "HRV", "R wave", "PR" stay
    }
    private static String trimDot(String s) { return s.endsWith(".") ? s.substring(0, s.length() - 1) : s; }
}
