package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (K) NEW (agent TRENDS148). 'What changed' on the Trends screen, noise-aware and in plain words, plus each card's 'how much to trust this'.
//   SHORT TERM: the mean of the last 7 days (nights: whole local days, as the cards' '7 days'; at least 4 nights / 3 readings) against the mean of the 30 days before them
//     (at least 10 nights / 5 readings). LONG TERM: the last 30 days against the 60 days before them (15 / 20 nights, 6 / 8 readings).
//   NOISE UNIT: the SD of the baseline values (n - 1), never under the measure's band-width floor / 1.349 (the floors of UsualRule for nights, TrendSeries' for ECG: a normal
//     spread's middle half is 1.349 SD wide, so the floor of the band he chose is also the floor of the noise). z = (recent mean - baseline mean) / (SD x sqrt(1/k + 1/n)), the
//     standard error of a difference of two means (Hopkins 2000 Sports Med 30:1, doi 10.2165/00007256-200030010-00001; Atkinson & Nevill 1998 Sports Med 26:217,
//     doi 10.2165/00007256-199826040-00002). |z| >= 2 (about 95 %) = 'higher / lower than your usual'; else 'steady'. Ranked by |z| (size in noise units).
//   MEASURED on strap A (TRENDS148, 80 nights 25 Sep - 21 Dec, both halves = even / odd wake day): with the nights shuffled in time (no real change left, 150 shuffles) this rule
//     fires on 1.7-6.6 % of days per night measure (recovery 5.4, resting HR 5.6, HRV 1.7, sleep 6.6, breathing 2.0, skin 5.4, SpO2 1.7); a median-based or IQR-based unit
//     fired up to 12.4 % (sleep) and was not used. On his real nights it fired for recovery 14.5 % of days (even 16.7 / odd 12.5: late Oct and late Nov lows, 13-20 Dec highs),
//     skin 7.8 %, SpO2 3.2 %, sleep 1.6, breathing 1.6, resting HR 0, HRV 0.
//   ECG READINGS are taken as day means (the mean of a day's comparable readings: same time of day, same strap place when 8 or more): readings of one sitting are not
//     independent (dayMeans). Minimums 2 / 4 days (short), 6 / 8 days (long); cut |z| >= 2.3 (Z_ECG: the shuffled-null 95th percentile on his day means was 2.05-2.37).
//     On his strap A evening day means (shuffled null at 2.0: HR 7.4 %, HRV 6.3, QTc 8.3, PR 5.5, QRS 6.3; early beats 2.8 % with the 1.2 / min floor) the real rate at 2.0 was
//     HR 17.2 % (even 16.7 / odd 17.9), QTc 13.3 (18.2 / 8.7), HRV 7.1, QRS 7.0, PR 5.3, early 8.6. At the cut used, 2.3: shuffled 0.9-5.5 %; real HR 8.6 % (6.7 / 10.7),
//     QTc 6.7, PR 5.3, HRV 3.6, early 3.4, QRS 1.8.
//   The ring on Today keeps its rule (newest value more than one band width outside, UsualRule); this section looks at averages, which are steadier. Display only: nothing is
//   stored, no score changes. Pure Java (tested off the phone, TrendsKTest).
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) the Sleep card's HOW MUCH TO TRUST THIS and WHAT CHANGED's note say night rule 18 (RULE18_NOTE, in place of Stager2Night.RULE17_NOTE): every stored night is worked out again under rule 18 in 0.150.0. Text only.
// FILE VERSION 0.149.0 (21 Dec 2026): (U) the Sleep card's HOW MUCH TO TRUST THIS adds the strap-only line (STAGER2 stages, the onset frame) and the one-rule note, and WHAT CHANGED's note says every stored night was worked out again under night rule 17, so the switch is not shown as a change in you. Display only.      // (after the 0.148.0 header: Build148Test checks the file starts with it)
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class TrendChange {
    private TrendChange() {}

    static final double Z = 2.0, Z_ECG = 2.3, Z_WELL = 3.0;      // Z_ECG: on his ECG day means the shuffled-null 95th percentile of |z| was 2.05-2.37 (5 measures), so 2.0 would fire 6-8 % by chance
    static final double SD_PER_BAND = 1.349;
    static final double SHORT_DAYS = 7, SHORT_BASE_DAYS = 30, LONG_DAYS = 30, LONG_BASE_DAYS = 60;
    static final int[] SHORT_MIN = { 4, 2 }, SHORT_BASE_MIN = { 10, 4 }, LONG_MIN = { 15, 6 }, LONG_BASE_MIN = { 20, 8 };      // { nights, ECG reading DAYS }
    /** The measures 'What changed' looks at, in the screen's order (night measures, then the ECG reading measures of the brief: HR, HRV, QTc, PR, QRS, early beats). */
    static final String[] MEASURES = { "Recovery", "Resting HR", "HRV", "Sleep", "Breathing", "Skin temp", "Blood oxygen", "Sleep pulse scatter",
            "ECG heart rate", "ECG HRV", "QTc", "PR interval", "QRS", "Early beats" };

    static final class Change {
        String name = "", unit = ""; int dec, good; boolean ecg, longTerm;
        boolean known; String why = "";
        int k, n;
        double recent = Double.NaN, base = Double.NaN, delta = Double.NaN, sd = Double.NaN, z = Double.NaN, detect = Double.NaN;
        int dir;      // +1 higher, -1 lower, 0 steady
        boolean changed() { return known && dir != 0; }
    }

    static double mean(double[] a, int n) { double s = 0; for (int i = 0; i < n; i++) s += a[i]; return n == 0 ? Double.NaN : s / n; }
    static double sd(double[] a, int n) { if (n < 2) return Double.NaN; double m = mean(a, n), v = 0; for (int i = 0; i < n; i++) v += (a[i] - m) * (a[i] - m); return Math.sqrt(v / (n - 1)); }

    /** The comparison: values with day in [r0, tEnd] against values with day in [r0 - baseDays, r0); sdFloor = the smallest noise unit; kMin / nMin = values needed. */
    static Change compare(double[] day, double[] v, double r0, double tEnd, double baseDays, int kMin, int nMin, double sdFloor) { return compare(day, v, r0, tEnd, baseDays, kMin, nMin, sdFloor, Z); }

    /** The same with its own cut (|z| >= zCut counts). */
    static Change compare(double[] day, double[] v, double r0, double tEnd, double baseDays, int kMin, int nMin, double sdFloor, double zCut) {
        Change c = new Change(); int N = day == null || v == null ? 0 : Math.min(day.length, v.length);
        double[] r = new double[N], b = new double[N]; int k = 0, n = 0;
        for (int i = 0; i < N; i++) {
            if (Double.isNaN(v[i]) || Double.isInfinite(v[i])) continue;
            if (day[i] >= r0 && day[i] <= tEnd) r[k++] = v[i]; else if (day[i] < r0 && day[i] >= r0 - baseDays) b[n++] = v[i];
        }
        c.k = k; c.n = n;
        if (k < kMin) { c.why = "needs " + kMin + " in the recent days (" + k + " so far)"; return c; }
        if (n < nMin) { c.why = "needs " + nMin + " before them to know your usual (" + n + " so far)"; return c; }
        c.recent = mean(r, k); c.base = mean(b, n); c.delta = c.recent - c.base;
        c.sd = Math.max(sd(b, n), sdFloor > 0 ? sdFloor : 1e-9);
        double se = c.sd * Math.sqrt(1.0 / k + 1.0 / n);
        c.z = c.delta / se; c.detect = zCut * se; c.known = true;
        c.dir = Math.abs(c.z) >= zCut ? (c.z > 0 ? 1 : -1) : 0;
        return c;
    }

    /** A value older than this (days) is not 'now' (the cards' own rule: nights 3 days, ECG readings 10). */
    static double oldAfter(TrendSeries.Series s) { return s.ecg ? 10 : 3; }

    /** The ECG readings comparable with the newest one: the same time of day when that leaves 8 or more (TrendSeries.judge's rule), then the same strap place when known and still 8 or more. */
    static TrendSeries.Series comparable(TrendSeries.Series s) {
        if (s == null || !s.ecg || s.size() == 0) return s;
        TrendSeries.Series u = s; int b = s.bucket[s.size() - 1];
        TrendSeries.Series sb = s.onlyBucket(b); if (sb.size() >= 8) u = sb;
        int p = u.pos.length == u.size() && u.size() > 0 ? u.pos[u.size() - 1] : -1;
        if (p >= 0) { int m = 0; for (int x : u.pos) if (x == p) m++;
            if (m >= 8 && m < u.size()) { TrendSeries.Series q = new TrendSeries.Series(s.name, s.unit, s.group, s.dec, s.color, s.good, s.minSpread, s.slopeUnit, true);
                q.day = new double[m]; q.v = new double[m]; q.ts = new long[m]; q.bucket = new int[m]; q.pos = new int[m]; int j = 0;
                for (int i = 0; i < u.size(); i++) if (u.pos[i] == p) { q.day[j] = u.day[i]; q.v[j] = u.v[i]; q.ts[j] = u.ts[i]; q.bucket[j] = u.bucket[i]; q.pos[j] = p; j++; }
                u = q; } }
        return u;
    }

    /** ECG: one value per local day (the mean of that day's readings, at the mean time of them). Readings of one sitting are not independent: on his strap A two readings in one
     *  sitting differed by a typical error of 2.9 bpm (HR), 3.5 ms (HRV), 4.2 ms (QTc), against 5.0 bpm, 5.0 ms, 9.9 ms from one evening to the next (TRENDS148), so each reading
     *  counted on its own made the 7-day rule fire on 19-40 % of days (HRV, HR, QTc, QRS); on day means 5-17 %. */
    static TrendSeries.Series dayMeans(TrendSeries.Series s) {
        if (s == null || s.size() == 0) return s;
        int n = s.size(); double[] d = new double[n], v = new double[n]; int k = 0;
        for (int i = 0; i < n; ) {
            long ld = TrendStats.localDay(s.day[i], false); double sd = 0, sv = 0; int c = 0, j = i;
            while (j < n && TrendStats.localDay(s.day[j], false) == ld) { if (!Double.isNaN(s.v[j])) { sd += s.day[j]; sv += s.v[j]; c++; } j++; }
            if (c > 0) { d[k] = sd / c; v[k] = sv / c; k++; }
            i = j;
        }
        TrendSeries.Series q = new TrendSeries.Series(s.name, s.unit, s.group, s.dec, s.color, s.good, s.minSpread, s.slopeUnit, true);
        q.day = java.util.Arrays.copyOf(d, k); q.v = java.util.Arrays.copyOf(v, k); q.ts = new long[k]; q.bucket = new int[k]; q.pos = new int[k];
        for (int i = 0; i < k; i++) { q.ts[i] = Math.round(q.day[i] * 86400.0); q.bucket[i] = -1; q.pos[i] = -1; }
        return q;
    }

    /** Short term (longTerm false: the last 7 days vs the 30 before) or long term (the last 30 days vs the 60 before) of a series, at nowDay (unix days). */
    static Change of(TrendSeries.Series s0, double nowDay, boolean longTerm) {
        Change c = new Change(); if (s0 == null) { c.why = "no values yet"; return c; }
        c.name = s0.name; c.unit = s0.unit; c.dec = s0.dec; c.good = s0.good; c.ecg = s0.ecg; c.longTerm = longTerm;
        if (s0.size() == 0) { c.why = "no values yet"; return c; }
        TrendSeries.Series s = comparable(s0); if (s0.ecg) s = dayMeans(s);
        double tEnd = s.day[s.size() - 1], age = nowDay - tEnd;
        if (!Double.isNaN(nowDay) && age > oldAfter(s0)) { c.why = "newest value " + (int) Math.floor(age) + " days ago"; return c; }
        int e = s0.ecg ? 1 : 0; double days = longTerm ? LONG_DAYS : SHORT_DAYS;
        double r0 = TrendStats.windowStart(tEnd, days, !s0.ecg);
        Change x = compare(s.day, s.v, r0, tEnd, longTerm ? LONG_BASE_DAYS : SHORT_BASE_DAYS, longTerm ? LONG_MIN[e] : SHORT_MIN[e], longTerm ? LONG_BASE_MIN[e] : SHORT_BASE_MIN[e], s0.minSpread / SD_PER_BAND, s0.ecg ? Z_ECG : Z);
        x.name = c.name; x.unit = c.unit; x.dec = c.dec; x.good = c.good; x.ecg = c.ecg; x.longTerm = longTerm;
        if (!x.known) x.why = (s0.ecg ? "days with readings: " : "nights: ") + x.why;
        return x;
    }

    static boolean measured(String name) { for (String m : MEASURES) if (m.equals(name)) return true; return false; }

    /** Every measure of all that 'What changed' looks at (first series of a name), its change; in MEASURES order. */
    static List<Change> all(List<TrendSeries.Series> all, double nowDay, boolean longTerm) {
        List<Change> out = new ArrayList<>();
        for (String m : MEASURES) for (TrendSeries.Series s : all) if (s != null && m.equals(s.name)) { try { out.add(of(s, nowDay, longTerm)); } catch (Throwable t) { Change c = new Change(); c.name = m; c.why = "could not be worked out"; out.add(c); } break; }
        return out;
    }

    /** The changed ones, largest |z| first. */
    static List<Change> changed(List<Change> cs) {
        List<Change> out = new ArrayList<>(); for (Change c : cs) if (c.changed()) out.add(c);
        Collections.sort(out, new Comparator<Change>() { @Override public int compare(Change a, Change b) { return Double.compare(Math.abs(b.z), Math.abs(a.z)); } });
        return out;
    }

    // ------------------------------------------------------------------ words
    static String fmt(Change c, double x) { return String.format(Locale.UK, "%." + Math.max(0, c.dec) + "f", x); }
    static String fmtU(Change c, double x) { return fmt(c, x) + (c.unit.isEmpty() ? "" : " " + c.unit); }
    /** Averages and shifts: one more decimal for a whole-number measure when the figure is under 10, or when the two averages would print the same (94.6 vs 95.4 %, not 95 vs 95). */
    static int avgDec(Change c) { return c.dec == 0 && (Math.abs(c.delta) < 10 || fmt(c, c.recent).equals(fmt(c, c.base))) ? 1 : Math.max(0, c.dec); }
    static String fmtA(Change c, double x) { return String.format(Locale.UK, "%." + avgDec(c) + "f", x) + (c.unit.isEmpty() ? "" : " " + c.unit); }
    static String fmtS(Change c, double x) { int d = c.dec == 0 && Math.abs(x) < 10 ? 1 : Math.max(0, c.dec); return String.format(Locale.UK, "%." + d + "f", x) + (c.unit.isEmpty() ? "" : " " + c.unit); }
    /** The signed difference of the two averages AS PRINTED (so '94.7 against 95.5' says -0.8, not -0.7): '+3.0 bpm'; recovery in points ('+15 points'), so it is not read as a percent change. */
    static String deltaText(Change c) {
        int dd = avgDec(c); double f = Math.pow(10, dd), d = Math.round(c.recent * f) / f - Math.round(c.base * f) / f;
        String sg = d > 0 ? "+" : d < 0 ? "\u2212" : "";
        if ("Recovery".equals(c.name)) { long p = Math.round(Math.abs(d)); return sg + p + (p == 1 ? " point" : " points"); }
        return sg + String.format(Locale.UK, "%." + dd + "f", Math.abs(d)) + (c.unit.isEmpty() ? "" : " " + c.unit);
    }
    static String lowerName(String n) { if ("HRV".equals(n) || "QTc".equals(n) || "QRS".equals(n) || "ECG HRV".equals(n) || n.startsWith("ECG ") || n.startsWith("PR ")) return n; return n.length() > 1 ? Character.toLowerCase(n.charAt(0)) + n.substring(1) : n; }
    static String plainName(String n) { return "Resting HR".equals(n) ? "Resting heart rate" : "Skin temp".equals(n) ? "Skin temperature" : "Sleep".equals(n) ? "Sleep time" : n; }

    /** 'higher than your usual' / 'lower than your usual' / 'steady' (long term: 'drifting up' / 'drifting down' / 'steady'). */
    static String dirWord(Change c) {
        if (!c.known) return "not known yet";
        if (c.dir == 0) return "steady";
        return c.longTerm ? (c.dir > 0 ? "drifting up" : "drifting down") : (c.dir > 0 ? "higher than your usual" : "lower than your usual");
    }

    /** 'well beyond its normal night-to-night wobble' (|z| >= 3) or 'beyond its normal ... wobble'. */
    static String sizeWord(Change c) { return (Math.abs(c.z) >= Z_WELL ? "well beyond" : "beyond") + " its normal " + (c.ecg ? "day-to-day" : "night-to-night") + " wobble"; }

    /** The line of one changed measure: 'Resting heart rate is higher than your usual: 57 bpm on average over the last 7 nights, against 54 bpm in the 30 days before (+3 bpm), beyond its normal night-to-night wobble.' */
    static String line(Change c) {
        String per = c.longTerm ? (c.ecg ? "the last 30 days (" + c.k + " days with readings)" : "the last 30 days (" + c.k + " nights)") : (c.ecg ? "the last 7 days (" + c.k + " days with readings)" : "the last 7 nights");
        String before = c.longTerm ? "the 60 days before" : "the 30 days before";
        return plainName(c.name) + " is " + dirWord(c) + ": " + fmtA(c, c.recent) + " on average over " + per + ", against " + fmtA(c, c.base) + " in " + before
                + " (" + deltaText(c) + "), " + sizeWord(c) + ".";
    }

    /** The steady and not-known measures in one line each ('Steady (within their normal wobble): HRV, sleep time, breathing.'; 'Not enough recent values: QTc, PR interval.'). */
    static String steadyLine(List<Change> cs) {
        StringBuilder b = new StringBuilder(); int k = 0;
        for (Change c : cs) if (c.known && c.dir == 0) { b.append(k++ == 0 ? "" : ", ").append(k == 1 ? plainName(c.name) : lowerName(plainName(c.name))); }
        return k == 0 ? "" : "Steady, within their normal wobble: " + b + ".";
    }
    static String unknownLine(List<Change> cs) {
        StringBuilder b = new StringBuilder(); int k = 0;
        for (Change c : cs) if (!c.known && !c.why.contains("no values")) { b.append(k++ == 0 ? "" : ", ").append(k == 1 ? plainName(c.name) : lowerName(plainName(c.name))); }
        return k == 0 ? "" : "Not enough recent values to judge: " + b + ".";
    }

    /** The card's two lines: 'Last 7 nights: 54 bpm on average, steady (a change of 2.6 bpm or more would count).' and 'Long term (30 nights vs the 60 before): steady.' */
    static String cardShort(Change c) {
        String w = c.ecg ? "Last 7 days" : "Last 7 nights";
        if (!c.known) return w + ": " + c.why + ".";
        return w + ": " + fmtA(c, c.recent) + " on average, " + dirWord(c) + (c.dir == 0 ? " (a shift of " + ("Recovery".equals(c.name) ? Math.round(c.detect) + " points" : fmtS(c, c.detect)) + " or more would count)" : " (" + deltaText(c) + ")") + ".";
    }
    static String cardLong(Change c) {
        String w = "Long term (" + (c.ecg ? "30 days" : "30 nights") + " vs the 60 days before)";
        if (!c.known) return w + ": " + c.why + ".";
        return w + ": " + dirWord(c) + (c.dir == 0 ? "" : " (" + String.format(Locale.UK, "%." + avgDec(c) + "f", c.base) + " \u2192 " + fmtA(c, c.recent) + ")") + ".";
    }

    /** The detail's live numbers: 'Its normal night-to-night wobble over your last 30 days: 2.9 bpm (one standard deviation, 24 nights). One night on its own has to sit about 6.0 bpm
     *  from your usual to stand out; the average of 7 nights shows a shift of about 2.6 bpm; the average of 30 nights one of about 1.5 bpm. That is why the 7-night line is the one to watch.'
     *  Same unit and rule as WHAT CHANGED (Z x SD x sqrt(1/k + 1/n)); "" with fewer than 5 values in the 30 days before the newest. */
    static String noiseLine(TrendSeries.Series s0, double nowDay) {
        if (s0 == null || s0.size() == 0) return "";
        TrendSeries.Series s = comparable(s0); if (s0.ecg) s = dayMeans(s); double tEnd = s.day[s.size() - 1];
        double[] b = new double[s.size()]; int n = 0; for (int i = 0; i < s.size() - 1; i++) if (s.day[i] < tEnd && s.day[i] >= tEnd - 30 && !Double.isNaN(s.v[i])) b[n++] = s.v[i];
        if (n < 5) return "";
        Change c = new Change(); c.unit = s0.unit; c.dec = s0.dec; c.ecg = s0.ecg;
        double sd = Math.max(sd(b, n), s0.minSpread / SD_PER_BAND), k7 = s0.ecg ? Math.max(1.0, n * 7.0 / 30.0) : 7.0, k30 = n;
        int dec2 = Math.max(1, s0.dec); c.dec = dec2;
        String per = s0.ecg ? "day-to-day" : "night-to-night", unitN = s0.ecg ? " days with readings, each day's readings averaged" : " nights"; double zc = s0.ecg ? Z_ECG : Z;
        return "Its normal " + per + " wobble over your last 30 days: " + fmtU(c, sd) + " (one standard deviation, " + n + unitN + "). One " + (s0.ecg ? "day's readings" : "night") + " on " + (s0.ecg ? "their" : "its") + " own " + (s0.ecg ? "have" : "has") + " to sit about "
                + fmtU(c, zc * sd * Math.sqrt(1.0 + 1.0 / n)) + " from your usual to stand out; the average of " + (s0.ecg ? "a week of reading days" : "7 nights") + " shows a shift of about "
                + fmtU(c, zc * sd * Math.sqrt(1.0 / k7 + 1.0 / n)) + "; the average of 30 days one of about " + fmtU(c, zc * sd * Math.sqrt(1.0 / k30 + 1.0 / (2.0 * n))) + ". That is why the "
                + (s0.ecg ? "weekly average" : "7-night line") + " is the one to watch.";
    }

    /** What it is, in lay words. */
    static String what(String name) {
        switch (name) {
            case "Recovery": return "One score (1 to 99) from last night's HRV, sleeping heart rate, sleep time, breathing and skin temperature, each against your own usual.";
            case "Resting HR": return "Your lowest 5-minute heart rate of the night: the calmest your heart got.";
            case "HRV": return "How much the gap between heartbeats varies while you sleep (RMSSD from the strap's pulse). Higher usually means more rested.";
            case "Sleep": return "Hours asleep, from movement and heart rate.";
            case "Breathing": return "Breaths a minute while asleep, read from the rhythm in your heartbeats.";
            case "Skin temp": return "Skin temperature at the wrist overnight (the middle of the night's values).";
            case "Blood oxygen": return "The night's middle blood-oxygen estimate from the strap's red and infrared light.";
            case "Sleep pulse scatter": return "How uneven your pulse intervals were in sleep. No better direction.";
            case "ECG heart rate": return "Heart rate of each seated ECG reading.";
            case "ECG HRV": return "Beat-to-beat variation (RMSSD) in each seated ECG reading.";
            case "QTc": return "How long the heart's electrical reset takes each beat, corrected for heart rate.";
            case "QT": return "The same reset time, not corrected for heart rate.";
            case "PR interval": return "Time from the small atrial wave (P) to the main spike (QRS).";
            case "QRS": return "How long the main spike lasts: the time the beat takes to spread through the heart's main chambers.";
            case "Early beats": return "Beats that came sooner than expected, per minute of reading.";
            default: return "";
        }
    }

    /** {short word, sentence}: how much to trust a measure, from what was measured on his straps (TRENDS148 REPORT, section 2). */
    static String[] trust(String name) {
        switch (name) {
            case "Resting HR": return new String[] { "Very reliable", "Within 0.15 bpm of a Polar H10 chest strap on 6 of 6 nights, and two straps on the same night agreed within 0.1 bpm. Its night-to-night change (about 3 bpm) is you, not the strap." };
            case "HRV": return new String[] { "Fair night to night, good as a 7-night average", "Against a chest strap about 40 % of one night's change is the strap's own error, and the strap's HRV moves about half as much as a chest strap's. Read the 7-night line, not one night." };
            case "Recovery": return new String[] { "Fair night to night", "Built from the measures below. About 9 % of its night-to-night swing is strap error; the rest is ordinary night-to-night change (about 15 points). Read a run of nights." };
            // was: case "Sleep": return new String[] { "Fair", "Total sleep from wrist straps is usually close to a sleep lab's (published checks), but it has not been checked on you. It varies about 55 minutes from night to night." };      // 0.149.0 U (was)
            case "Sleep": return new String[] { "Fair", "Total sleep from wrist straps is usually close to a sleep lab's (published checks), but it has not been checked on you. It varies about 55 minutes from night to night. " + Stager2Night.userLine() + " " + RULE18_NOTE };      // 0.150.0 M1: the Sleep card's one-rule note is night rule 18's (every stored night worked out again in 0.150.0)
            // was: case "Sleep": return new String[] { "Fair", "Total sleep from wrist straps is usually close to a sleep lab's (published checks), but it has not been checked on you. It varies about 55 minutes from night to night. " + Stager2Night.userLine() + " " + Stager2Night.RULE17_NOTE };      // 0.149.0 U: the Sleep card's HOW MUCH TO TRUST THIS adds the strap-only line and the one-rule note (night rule 17)      // 0.150.0 M1 (was)
            case "Breathing": return new String[] { "Reliable", "Matched the chest strap's beats within 1 breath a minute in 98 % of checks on your H10 nights, and it is very steady from night to night (about 0.6 a minute)." };
            case "Skin temp": return new String[] { "Trend only", "Two straps on the same night read up to 0.8 \u00b0C apart, and the room and bedding move it too. Only a rise or fall over several nights means something." };
            case "Blood oxygen": return new String[] { "Rough", "The night's middle value is usable; single readings are not. It moves in whole-percent steps and has not been checked against a fingertip oximeter on you." };
            case "Sleep pulse scatter": return new String[] { "Research", "No reference check yet. Only a lasting change in your own line is worth a look." };
            case "ECG heart rate": return new String[] { "Very reliable", "The ECG times each beat to within about a millisecond of the H10. Two of your readings in one sitting differ by about 3 bpm, one evening from the next by about 5 bpm: that is you (coffee, meals, posture, the day), not the strap." };
            case "ECG HRV": return new String[] { "Fair", "The beat timing is exact, but a 2-minute seated reading is short: two readings in one sitting differ by about 3.5 ms (a fifth of your usual), one evening from the next by about 5 to 7 ms. Read the weekly average at the same time of day." };
            case "QTc": return new String[] { "Fair", "Single-lead QT reads within about 25 ms of a hospital ECG in published checks. On your readings two in one sitting differ by about 4 ms, one day from the next by about 10 ms. Only a lasting shift at the same time of day is worth a repeat." };
            case "PR interval": return new String[] { "Rough", "About 10 ms typical error against marked ECGs, left out when the P wave is too small to place (about 6 of every 10 of your readings). Two readings in one sitting differ by about 4 ms, days by about 8 to 9 ms." };
            case "QRS": return new String[] { "Fair", "Close to cardiologists' marks on public recordings. Two of your readings in one sitting differ by about 3 ms, days by about 4 ms; finger placement and noise move it, so a sudden shift is more likely placement than the heart." };
            case "Early beats": return new String[] { "Rough per reading", "84 % of your 2-minute readings have none and they come in clusters, so the rate jumps by chance. Only many reading days show a real change." };
            default: return new String[] { "", "" };
        }
    }

    /** What a change usually means and common causes, in lay words; no diagnosis (dir +1 higher, -1 lower). */
    static String causes(String name, int dir) {
        boolean up = dir > 0;
        switch (name) {
            case "Recovery": return up ? "Usually rest, good sleep or an easier spell." : "Usually hard or long days, short sleep, alcohol, late meals, stress or the start of a cold.";
            case "Resting HR": return up ? "Common causes: hard or long work days, late meals, alcohol, poor sleep, a warm room, or the start of a cold." : "Usually rest days, good sleep, a cool room or growing fitness.";
            case "HRV": return up ? "Usually rest or an easier spell. A sudden high run after hard weeks can also be part of recovering." : "Common causes: hard days, short or broken sleep, alcohol, late meals, stress, or the start of an illness.";
            case "Sleep": return up ? "Often catching up after short nights, or tiredness after a hard spell or an illness." : "Late nights, early starts and broken sleep add up.";
            case "Breathing": return up ? "Breathing in sleep is usually very steady; a rise over several nights can go with a cold or chest infection, alcohol, a warm room or a hard day." : "A fall on its own usually means nothing.";
            case "Skin temp": return up ? "The room and bedding move it; a rise over several nights can also go with a cold or a fever starting." : "Usually a cooler room or lighter bedding.";
            case "Blood oxygen": return up ? "Usually means nothing on its own." : "Can follow a blocked nose, alcohol, sleeping on your back or a loose strap.";
            case "Sleep pulse scatter": return "No better direction; more early beats or a looser strap can raise it.";
            case "ECG heart rate": return up ? "A seated reading moves with coffee, a meal, a warm day, stress, poor sleep or the start of a cold." : "Usually rest, good sleep or growing fitness.";
            case "ECG HRV": return up ? "Usually more rested; it also rises with slow breathing during the reading." : "Common causes: hard days, poor sleep, stress, coffee, alcohol or the start of an illness.";
            case "QTc": return "It moves with heart rate, time of day, meals and some medicines. A lasting shift at the same time of day is worth a repeat reading.";
            case "PR interval": return "A shift is more often the method or the strap position than the heart.";
            case "QRS": return "A shift is more often finger placement or noise than the heart.";
            case "Early beats": return up ? "Occasional early beats are common; coffee, alcohol, poor sleep and stress can make them more frequent." : "Fewer early beats than usual.";
            default: return "";
        }
    }

    static final String RULE18_NOTE = "Since version 0.150.0 every stored night was worked out again with the newest sleep rules (night rule 18), so each line uses one rule and the switch does not show up as a change in you.";      // 0.150.0 M1: in place of Stager2Night.RULE17_NOTE (rule 17), Trends' one-rule note
    // was: static final String NOTE = "Each measure's recent average against your own usual, judged by its own normal wobble (how much it moves from one night or reading to the next). "      // 0.149.0 U (was)
            // was: + "'Steady' means any difference is within what normally happens by chance. Not good or bad on its own, and not a diagnosis.";      // 0.149.0 U (was)
    static final String NOTE = "Each measure's recent average against your own usual, judged by its own normal wobble (how much it moves from one night or reading to the next). "      // 0.149.0 U
            + "'Steady' means any difference is within what normally happens by chance. Not good or bad on its own, and not a diagnosis. " + RULE18_NOTE;      // 0.150.0 M1: WHAT CHANGED: the night series hold one rule (every stored night worked out again under night rule 18)
            // was: + "'Steady' means any difference is within what normally happens by chance. Not good or bad on its own, and not a diagnosis. " + Stager2Night.RULE17_NOTE;      // 0.149.0 U: WHAT CHANGED says the night series hold one rule (every stored night worked out again under rule 17)      // 0.150.0 M1 (was)
    /** Measured (TRENDS148, strap A, 69 nights with all 7 night measures judged): at least one of the 7 night dots was clearly outside on 30.4 % of nights (even 31.2 / odd 29.7),
     *  34.1 % with each measure's nights shuffled in time (chance alone); two or more on 8.7 % (shuffled 5.4 %). */
    /** FIX ROUND ring text (coordinator's decision, TRENDS148 option 2 as words only): under the Trends ring on Today and on the Trends page. Display only: the ring's rule (his) unchanged. */
    static final String RING_TWO = "Two or more at once is the stronger sign.";
    static final String RING_NOTE = "The Trends ring counts single newest values clearly outside your usual. Single nights wobble: on your nights at least one of the seven night dots sat clearly outside "
            + "on about 1 night in 3, about what chance alone gives. Two or more at once, or the same measure several days running, is the stronger sign; the 7-night averages in WHAT CHANGED are the steadiest.";
}
