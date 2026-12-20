package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL BAT, main session, 20 Dec) fromStored: a reading with the note 'bat_design' (ECG design battery session) gets excl = LabMark.BAT_WHY when no time / strap / test-signal reason applies (usual ranges, Trends series, Readings LAB through Reading.excl).
// FILE VERSION 0.147.0 (19 Dec 2026): (S8) the moved-by-the-hour words say the clock stands in for hours awake (ECGH10B 2: R follows hours awake); the maths stays on the clock hour (INFERRED, wording only).
// FILE VERSION 0.147.0 (19 Dec 2026): (M3) the E usual ignores an event-118 E note of 32767 or more (0x7FFF / 0x8000 / 0xFFFF placeholders of a stopped or failed strap window, written by older builds).
// FILE VERSION 0.147.0 (19 Dec 2026): (M1) LabMark, the one exclusion rule: readings in the lab / rig blocks, subject D on strap B, straps B / C before 21 Nov and test signals (RMSSD <= 2 ms over >= 30 pairs) are out of every usual (Reading.excl, Band.outExcl, recent()); VERSION B5 (every cached band and the store are made again: the bands shift once).
// FILE VERSION 0.147.0 (19 Dec 2026): (B1, X1) PROVOKED_RUNS adds H, I and X: the guided ECG readings (breath hold, exercise) stay out of every usual band, the Trends ring and the pooled card (audit F1).
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 2 + 4): (1) HRV of a reading whose rhythm word (report meta ecg-rhythm) is not Regular or Early beats never enters the HRV usual
//   (AF-like, Inconclusive, Not judged and the old Irregular; a report without the tag keeps its HRV), nor one under the 0.122.0 HRV minimum (NnFilter.RMSSD_MIN_PAIRS: meta ecg-hrvn,
//   else an older report's 'Heartbeats found in clean stretches' - 1, else its averaged beats - 1, when known): Reading.hrvOut says why, band() and recent() leave it out (Band.outHrv) also when a Trends series re-puts the value (only() copies it),
//   and judge() gives no call on such a reading's own HRV. Lab S and guided provocation runs were out already (0.117.0 / 0.119.0). (2) One reading's HRV uncertainty is the short-reading scatter measured on the
//   Normal Sinus Rhythm Database (2,499 five-minute sinus windows, 18 records: SD of ln(RMSSD of the first k pairs / RMSSD of the 5 min) = 0.34 / 0.24 / 0.17 / 0.15 at k = 10 / 30 / 90 / 120,
//   fitted 0.75 x k^(-1/3) within 0.008 from k 10 to 120): u = RMSSD x 0.75 / cbrt(k), k = the NN pairs (meta ecg-hrvn, 0.122.0) or the beat count - 1; it was RMSSD / sqrt(2 (beats - 1)),
//   1.6 to 2.3 times smaller. Without a count 17 % (k 90). VERSION B4 (the store is read again for ecg-rhythm and ecg-hrvn; every cached band is stale).
// FILE VERSION 0.119.0 (6 Dec 2026): (S2, review N1) guided provocation runs are out of every usual too (Reading.lab, Band.outLab, recent()): reading note run = A (left fist
//   clench), B (finger slip), C (light touch), D (forearm rotate) or G (lying to standing) is a deliberate disturbance, not a reading at rest; E and F (still runs) and a free reading stay in.
//   VERSION B3 (the store and any cached band of the B2 rules are made again).
// FILE VERSION 0.117.0 (6 Dec 2026): NEW. Your usual for every ECG and HRV number of a reading (the personal baseline behind the 0.117.0 meaning layer: ReadingSummary, the rhythm
//   statements, the Trends cards). Per number: median, the p10 to p90 band (and the p25 to p75 middle half the Trends cards shade), how many readings, the 30 and 90 day trend
//   (Theil-Sen slope with Sen's 95 % interval) and the call for a new value: a CLEAR change only when it sits outside p10 to p90 by more than that number's measurement uncertainty,
//   and only from 8 or more comparable earlier readings. Comparable = the same strap copy, the same lead and strap position, the same posture, grade A or B with the strap's sensor chip
//   taking its settings (afe_health not AFE_NOT_APPLYING), the same method tags for that number (a method change, for example R 40Hz -> wide in 0.116.0, starts a new segment unless a
//   known offset bridges it, and the bridge's own uncertainty is added), an earlier calendar day; the first set that holds 8: the same time of day (morning, day, evening) in 30 days,
//   the same time of day in 90, every time of day in 30, every time of day in 90. Never a population table. Pure Java (no Android classes), tested off the phone. Single lead, informal, not a diagnosis.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) strap A's sensor-chip fault window (AFE_A_FROM to AFE_A_TO, 5 Dec 13:08 to 6 Dec 14:02 UTC) is out of every usual even without an afe_health note
//   (A printed no 'Set ECG ON' there), counted apart (Band.outAfe); recent(): the newest comparable earlier readings within 30 days, the same day allowed, for the summary's "2 of your last 3" rule.
//   Lab S runs (reading note run = "S" + mode: the simulator, the meter run; not a heart) are out of every usual too (Band.outSim): in the 5 held A reports' history they were 27 of the
//   40 readings (HRV 1-2 ms and 24-169 ms at 70 bpm) and made the 0.116.0 HRV usual 1 to 202 ms. VERSION B2 (any cached band of the U4 rules is stale).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class Baseline {
    private Baseline() {}

    // was: static final String VERSION = "B4";      // goes into the cache key: a change of any rule below makes every cached band stale (0.122.0: B4, HRV rhythm / NN pair filter and short-reading scatter)      // 0.147.0 M1 (was)
    static final String VERSION = "B5";      // 0.147.0 M1: B5 = LabMark (lab / rig blocks, subject D, earlier owners, test signals) out of every usual: every cached band is stale

    // ------------------------------------------------------------------ classes of a reading
    /** The usual way he wears it: strap on the left wrist, right fingertip on the clasp = lead I (TriGo.role "I: left wrist, ..."; a plain reading with position "" or "Wrist"). */
    static final String LEAD_I_WRIST = "I@wrist L";
    static final String SEATED = "seated", LYING = "lying", STANDING = "standing", AFTER_EXERCISE = "after exercise";
    /** Same hours as TrendSeries.bucketOf: before 12, 12 to 18, from 18 (local clock). */
    static final int MORNING = 0, DAY = 1, EVENING = 2;
    static final String[] BUCKET = { "morning", "day", "evening" };

    /** Strap A's sensor chip did not take its settings from 5 Dec 13:08 to 6 Dec 14:02 UTC (no 'Set ECG ON' at ECG start; AfeHealth on the held consoles): copy A readings
     *  in that window are out of every usual even when the reading has no afe_health note (the note exists only from 0.116.0 on). Unix seconds, inclusive. */
    static final long AFE_A_FROM = 1796476080L, AFE_A_TO = 1796565720L;

    /** 0.119.0 (S2): the guided runs that disturb the reading on purpose (GuidedRun ids; the reading note run): A left fist clench, B finger slip, C light touch, D forearm rotate,
     *  G lying to standing. E and F are still runs (a reading at rest) and stay in every usual. */
    // was: static final String PROVOKED_RUNS = "ABCDG";      // 0.147.0 B1 (was)
    static final String PROVOKED_RUNS = "ABCDGHIX";      // 0.147.0 B1: the guided ECG runs H / I (breath hold) and X (exercise) stay out of every usual too (audit F1)

    /** True for the note run of a guided provocation run (one letter of PROVOKED_RUNS). */
    static boolean provoked(String run) { String r = run == null ? "" : run.trim(); return r.length() == 1 && PROVOKED_RUNS.indexOf(r.charAt(0)) >= 0; }

    /** True for a reading of strap copy A made inside the known sensor-chip fault window. */
    static boolean inAfeWindow(String copy, long ts) { return "A".equals(copy) && ts >= AFE_A_FROM && ts <= AFE_A_TO; }

    // ------------------------------------------------------------------ method tags (key = name in Reading.tags) and the value a reading made before the tag existed carries
    static final String M_QT = "qtm";      // report meta ecg-qtm (W1Port.METHOD_TAG "W1-PC.PA-1"; absent = W1Port.METHOD_TAG_0108 "0108")
    static final String M_R = "rm";        // report meta ecg-rm, 0.116.0 ('wide' / '40Hz'); a pre-0.116.0 ecg-r is the 40 Hz beat; R from the report text = "0115" (TrendSeries.R_METHOD_0115)
    static final String M_HRV = "hrvm";    // 'frac' when the report's analysis build (ecg-ver) is 0.116.0 or later (HRV on fractional beat times), else 'grid' (2 ms grid)
    static final String M_FC = "fc";       // reading note strap_hp_fc_hz: the strap corner the headline QT / T / ST undo (absent = 0.40)
    static final String M_POLE = "pole";   // reading note pro_pole_hz, 0.116.0: the strap corner the Pro path undid (absent / 0 = Pro as recorded)

    static String defaultTag(String k) {
        if (M_QT.equals(k)) return "0108"; if (M_R.equals(k)) return "0115"; if (M_HRV.equals(k)) return "grid"; if (M_FC.equals(k)) return "0.40"; if (M_POLE.equals(k)) return "0";
        return "";
    }

    /** Corner tags (Hz) within 0.01 Hz are one method: A's 0.40 -> 0.393 moves T by 0.9 uV and QT by 0.3 ms (audit item 7), well inside their uncertainty; 0.40 -> 0.35 is a new segment. */
    static boolean sameTag(String k, String a, String b) {
        if (a.equals(b)) return true;
        if (M_FC.equals(k) || M_POLE.equals(k)) { try { return Math.abs(Double.parseDouble(a) - Double.parseDouble(b)) <= 0.01; } catch (NumberFormatException e) { return false; } }
        return false;
    }

    // ------------------------------------------------------------------ the numbers
    /** One number of a reading. u = max(uAbs, uRel x |value|) is how far one reading's value can be off by measurement alone (overridden per reading by Reading.u); uSource says where it comes from. */
    static final class Metric {
        final String key, name, unit, uSource; final int dec; final double uAbs, uRel; final String[] methods; final boolean anyQuality;
        final boolean hourly;      // moves with the clock enough to be moved to the target's hour (Options.hourAdjust)
        Metric(String key, String name, String unit, int dec, double uAbs, double uRel, String[] methods, boolean anyQuality, String uSource) {
            this.key = key; this.name = name; this.unit = unit; this.dec = dec; this.uAbs = uAbs; this.uRel = uRel; this.methods = methods; this.anyQuality = anyQuality; this.uSource = uSource;
            this.hourly = Arrays.asList(HOURLY).contains(key);
        }
        double uFor(double v) { return Math.max(uAbs, uRel * Math.abs(v)); }
    }

    private static final String[] NONE = new String[0];
    /** Amplitudes: his R grows about 31 uV an hour awake (ReadingsTable.LINE_B, 23 flat-wrist readings, 1 Nov), the strap's E and the Pro peak to peak with it. */
    private static final String[] HOURLY = { "r", "e", "p2p" };
    static final Metric HR = new Metric("hr", "Heart rate", "bpm", 0, 1.0, 0.0, NONE, false, "whole bpm in the report (ecg-hr)");
    static final Metric HRV = new Metric("hrv", "HRV (RMSSD)", "ms", 0, 1.0, 0.17, new String[] { M_HRV }, false, "NSRDB short-reading scatter 0.75 / cbrt(NN pairs) (0.122.0; was 1/sqrt(2(beats-1))); 17 % (90 pairs) when the count is not known");
    /** 0.122.0: one reading's relative HRV scatter = HRV_SCATTER_A x pairs^(-1/3) (NSRDB, 2,499 five-minute sinus windows: 0.34 at 10 pairs, 0.24 at 30, 0.17 at 90, 0.15 at 120). */
    static final double HRV_SCATTER_A = 0.75;
    static double hrvScatter(double pairs) { return pairs >= 1 ? HRV_SCATTER_A / Math.cbrt(pairs) : HRV.uRel; }
    /** 0.122.0: the rhythm words whose HRV may enter a usual (HRV is defined on sinus NN intervals, Task Force 1996); "" or "-" = an older report without the tag. */
    static boolean hrvRhythmOk(String word) { String w = word == null ? "" : word.trim(); return w.isEmpty() || w.equals("-") || w.equals("Regular") || w.equals("Early beats"); }
    /** 0.122.0: why a reading's HRV stays out of every HRV usual ("" = it may enter): the rhythm word, or fewer NN pairs than NnFilter.RMSSD_MIN_PAIRS: ecg-hrvn, else for an older report
     *  its heartbeats in clean stretches - 1 (an upper bound of the pairs; held 6 Dec l8/C: 23 beats, HRV 21 ms from at most 22 pairs), else its averaged beats - 1, when known. */
    static String hrvOutWhy(String word, double pairs, double beats) {
        if (!hrvRhythmOk(word)) return "rhythm " + word.trim();
        double k = pairs >= 0 ? pairs : beats > 0 ? beats - 1.0 : Double.NaN;
        if (!Double.isNaN(k) && k < NnFilter.RMSSD_MIN_PAIRS) return "only " + (int) Math.round(k) + " NN pairs";
        return "";
    }
    static final Metric R = new Metric("r", "R height", "µV", 0, 10.0, 0.02, new String[] { M_R }, false, "same strap 8 min apart 0.5-0.8 %, side-by-side straps 1.2-2.5 % (6 Dec pulls); or the averaged-beat noise");
    static final Metric QRS = new Metric("qrs", "QRS", "ms", 0, 4.0, 0.0, NONE, false, "EcgSeg.FLOOR (2 ms samples, onset and end)");
    static final Metric QT = new Metric("qt", "QT", "ms", 0, 7.7, 0.0, new String[] { M_QT, M_FC }, false, "ReadingRules.expectedQtErrorMs(beats): 7.7 ms at 30 beats .. 2.3 at 100");
    static final Metric QTC = new Metric("qtc", "QTc (Fridericia)", "ms", 0, 7.7, 0.0, new String[] { M_QT, M_FC }, false, "as QT (the RR term adds under 1 ms)");
    static final Metric PR = new Metric("pr", "PR", "ms", 0, 8.0, 0.0, new String[] { M_FC }, false, "EcgSeg.FLOOR (not measured between readings)");
    static final Metric P = new Metric("p", "P wave", "µV", 0, 6.0, 0.0, new String[] { M_FC }, false, "EcgSeg.FLOOR (not measured)");
    static final Metric T = new Metric("t", "T wave", "µV", 0, 20.0, 0.0, new String[] { M_QT, M_FC }, false, "EcgSeg.FLOOR (T error not measured, ReadingRules)");
    static final Metric ST = new Metric("st", "ST at 60 ms", "µV", 0, 12.0, 0.0, new String[] { M_FC }, false, "EcgSeg.FLOOR (ST error not measured, ReadingRules)");
    static final Metric TPE = new Metric("tpe", "Tp-Te", "ms", 0, 5.0, 0.0, new String[] { M_QT, M_FC }, false, "EcgSeg.FLOOR (not measured)");
    static final Metric NOISE = new Metric("noise", "Noise between beats, 8 to 25 Hz", "µV", 1, 1.0, 0.15, NONE, true, "same strap 8-11 min apart: 28.2/28.4, 33.3/39.8 (6 Dec)");
    static final Metric E = new Metric("e", "Strap's own QRS amplitude (event 118)", "µV", 0, 0.0, 0.02, NONE, false, "EcgWhoopSpec: 1-2 %");
    static final Metric P2P = new Metric("p2p", "Pro mean beat, peak to peak", "µV", 0, 10.0, 0.02, new String[] { M_POLE }, false, "as R");
    static final Metric BEATS = new Metric("beats", "Clean beats", "beats", 0, 5.0, 0.05, NONE, true, "guess");
    static final Metric[] ALL = { HR, HRV, R, QRS, QT, QTC, PR, P, T, ST, TPE, NOISE, E, P2P, BEATS };

    static Metric metric(String key) { for (Metric m : ALL) if (m.key.equals(key)) return m; return null; }

    // ------------------------------------------------------------------ one reading
    static final class Reading {
        long ts;                                   // unix seconds of the reading start
        long localDay;                             // calendar day on the phone's clock (days since 1970 in local time)
        double hour = Double.NaN;                  // local clock hour 0..24 (NaN = not known: no time-of-day split)
        String copy = "A", lead = LEAD_I_WRIST, posture = SEATED, grade = "-", afe = "";
        boolean sim;                               // 0.117.0 (B1): a Lab S run (note run = "S" + mode): a simulator or meter signal, not a heart
        boolean lab;                               // 0.119.0 (S2): a guided provocation run (note run = A, B, C, D or G): a heart, disturbed on purpose
        String hrvOut = "";                        // 0.122.0: why this reading's HRV stays out of every HRV usual ("" = it may enter): see Baseline.hrvOutWhy
        String excl = "";      // 0.147.0 M1: why LabMark keeps this reading out of every usual ("" = it may count): a lab / rig block, subject D, an earlier owner, a test signal
        final Map<String, Double> v = new HashMap<String, Double>();      // metric key -> value (units of the metric; microvolts re-based to the scale in use now)
        final Map<String, Double> u = new HashMap<String, Double>();      // metric key -> this reading's own measurement uncertainty, when known
        final Map<String, String> tags = new HashMap<String, String>();   // method tags (M_*)

        boolean labOut() { return sim || lab || (excl != null && !excl.isEmpty()); }      // 0.147.0 M1: not his heart at rest (Lab S, a guided run, or LabMark): out of the Trends series and dots too
        boolean afeFault() { return (afe != null && afe.startsWith("AFE_NOT_APPLYING")) || inAfeWindow(copy, ts); }      // the note is "AFE_NOT_APPLYING reason=... boot=..." (AfeHealth.note)
        boolean good() { return (grade.startsWith("A") || grade.startsWith("B")) && !afeFault(); }
        String why() { return afeFault() ? "sensor chip not taking its settings" : good() ? "" : "grade " + grade; }
        int bucket() { return Double.isNaN(hour) ? -1 : hour < 12 ? MORNING : hour < 18 ? DAY : EVENING; }
        double day() { return ts / 86400.0; }
        double val(Metric m) { Double d = v.get(m.key); return d == null ? Double.NaN : d; }
        String tag(String k) { String s = tags.get(k); return s == null || s.trim().isEmpty() || s.trim().equals("-") ? defaultTag(k) : s.trim(); }
        double unc(Metric m) {
            Double d = u.get(m.key); if (d != null && !Double.isNaN(d) && d > 0) return d;
            double x = val(m); return Double.isNaN(x) ? m.uAbs : m.uFor(x);
        }
        Reading put(Metric m, double x) { if (!Double.isNaN(x)) v.put(m.key, x); return this; }
        Reading putU(Metric m, double x) { if (!Double.isNaN(x) && x > 0) u.put(m.key, x); return this; }
        Reading tag(String k, String s) { if (s != null) tags.put(k, s); return this; }
        /** 0.117.0 (B1): the same reading (classes, method tags) carrying only number m = x and its own uncertainty, for a series that shows its own figure of m (the Trends cards). */
        Reading only(Metric m, double x) {
            Reading r = new Reading(); r.ts = ts; r.localDay = localDay; r.hour = hour; r.copy = copy; r.lead = lead; r.posture = posture; r.grade = grade; r.afe = afe;
            // was: r.sim = sim; r.lab = lab; r.hrvOut = hrvOut; r.tags.putAll(tags); r.put(m, x); Double uu = u.get(m.key); if (uu != null) r.u.put(m.key, uu); return r;      // 0.147.0 M1 (was)
            r.sim = sim; r.lab = lab; r.hrvOut = hrvOut; r.excl = excl; r.tags.putAll(tags); r.put(m, x); Double uu = u.get(m.key); if (uu != null) r.u.put(m.key, uu); return r;      // 0.147.0 M1: + excl
        }
    }

    // ------------------------------------------------------------------ known offsets between methods
    /** A method step whose size is known: a value measured with 'from' is moved to 'to' (kind LINEAR: v x mul + add; kind RMSSD_GRID: sqrt(v^2 - add)), and the band carries the bridge's own uncertainty (uAbs + uRel x value). lead null = any lead. */
    static final class Offset {
        static final int LINEAR = 0, RMSSD_GRID = 1;
        final String metric, key, from, to, lead, source; final int kind; final double mul, add, uAbs, uRel;
        Offset(String metric, String key, String from, String to, String lead, int kind, double mul, double add, double uAbs, double uRel, String source) {
            this.metric = metric; this.key = key; this.from = from; this.to = to; this.lead = lead; this.kind = kind; this.mul = mul; this.add = add; this.uAbs = uAbs; this.uRel = uRel; this.source = source;
        }
        double apply(double v, boolean inverse) {
            if (kind == RMSSD_GRID) { double s = inverse ? v * v + add : v * v - add; return Math.sqrt(Math.max(s, 0.25)); }
            return inverse ? (v - add) / mul : v * mul + add;
        }
        double unc(double v) { return uAbs + uRel * Math.abs(v); }
    }

    /** Offsets measured well enough to bridge. Others (QT 0108 -> W1 about +25 ms, Pro pole undone R +8..+22 uV, T +19..+46, a corner 0.40 -> 0.35) start a new segment. */
    static final List<Offset> KNOWN = Collections.unmodifiableList(Arrays.asList(
        new Offset("r", M_R, "40Hz", "wide", LEAD_I_WRIST, Offset.LINEAR, 1.048, 0.0, 0.0, 0.012, "audit item 3: wide-band R 3.6-6.0 % above the 40 Hz R on 8 wrist pulls (centre 4.8 %, half range 1.2 %)"),
        new Offset("hrv", M_HRV, "grid", "frac", null, Offset.RMSSD_GRID, 1.0, 2.0, 0.3, 0.0, "audit item 9: on the 2 ms grid RMSSD^2 gains about 2 ms^2")));

    static Offset find(List<Offset> offs, String metric, String key, String from, String to, String lead, boolean[] inverse) {
        if (offs == null) return null;
        for (Offset f : offs) {
            if (!f.metric.equals(metric) || !f.key.equals(key) || (f.lead != null && !f.lead.equals(lead))) continue;
            if (sameTag(key, f.from, from) && sameTag(key, f.to, to)) { inverse[0] = false; return f; }
            if (sameTag(key, f.to, from) && sameTag(key, f.from, to)) { inverse[0] = true; return f; }
        }
        return null;
    }

    // ------------------------------------------------------------------ options
    static final class Options {
        int minN = 8;                    // comparable readings before a usual (and a clear call) exists (ReadingRules.BAND_MIN)
        int maxN = 60;                   // the newest this many make the band
        double windowDays = 30;          // the owner's usual: the 30 days before (TrendStats.USUAL_DAYS) ...
        double maxWindowDays = 90;       // ... reaching back to 90 when 30 hold fewer than minN
        boolean hourAdjust = true;       // hourly numbers: fit YOUR slope against the clock (Theil-Sen, minN readings over 4 h or more of clock) and move every value to the target's hour; then no time-of-day split
        double minHourSpan = 4.0;
        boolean byTimeOfDay = true;      // the same time of day when it alone holds minN in 30 or 90 days (TrendSeries.judge does the same with 8)
        boolean byPosture = true;        // lying, standing and after-exercise readings never join the seated usual
        boolean afeOut = true;           // readings made while the strap's sensor chip did not take its settings stay out (strap A 5-6 Dec: no 'Set ECG ON' at ECG start either)
        boolean sameDayOut = true;       // the other readings of the same calendar day stay out of its usual (TrendsScreen.cutDay)
        List<Offset> offsets = KNOWN;    // null or empty = every method change starts a new segment
        int trendMinN = 6;               // as TrendStats.analyse
        boolean trends = true;           // 0.117.0 (B1): false = no 30 / 90 day trend (t30, t90 stay "not ok"): the report, the summary and the Trends cards do not use it (cost: Theil-Sen on every pair)
    }

    // ------------------------------------------------------------------ results
    static final class Trend {
        double days; int n; boolean ok;                                   // ok = enough points (trendMinN) over at least a third of the window
        boolean allDay;                                                   // the band's time of day had too few points, so every time of day was used
        double slopePerWeek = Double.NaN, lo = Double.NaN, hi = Double.NaN;  // Theil-Sen slope and Sen's 95 % interval, per 7 days
        double change = Double.NaN;                                       // slope x window: the change the line makes over the whole window
        int dir;                                                          // +1 rising, -1 falling, 0 steady or not told (interval holds 0, or the change is under the measurement uncertainty)
    }

    static final class Band {
        Metric m; int n; boolean enough, newMethod;
        double p10 = Double.NaN, p25 = Double.NaN, med = Double.NaN, p75 = Double.NaN, p90 = Double.NaN;
        double uBridge; int nBridged;                                     // readings moved across a method step by a known offset, and that offset's uncertainty at the median
        double windowDays; int bucket = -1;                               // bucket -1 = every time of day
        double perHour = Double.NaN;                                      // the slope against the clock (units an hour) the values were moved with; NaN = not moved
        String copy = "", lead = "", posture = "", segment = "";          // the target's classes and its method tags for this number
        int outQuality, outCopy, outLead, outPosture, outMethod, outOld, outSameDay, outLater;      // earlier readings with a value left out, and why
        int outAfe;                                                       // 0.117.0 (B1): of them, made while the strap's sensor chip was not taking its settings (note or strap A's window)
        int outSim;                                                       // 0.117.0 (B1): of them, Lab S runs (simulator or meter signal)
        int outLab;                                                       // 0.119.0 (S2): of them, guided provocation runs (A to D, G)
        int outHrv;                                                       // 0.122.0: of them (HRV only), readings whose rhythm word or NN pair count keeps their HRV out (Reading.hrvOut)
        int outExcl;      // 0.147.0 M1: of them, readings LabMark keeps out (lab / rig blocks, subject D, earlier owners, test signals)
        Trend t30, t90;
        double[] day = new double[0], val = new double[0];               // the readings behind the band, oldest first (unix days; bridged values)
        String key() { return VERSION + "|" + m.key + "|" + copy + "|" + lead + "|" + posture + "|" + (Double.isNaN(perHour) ? String.valueOf(bucket) : "h") + "|" + segment; }
    }

    static final int NO_VALUE = 0, NOT_ENOUGH = 1, NEW_METHOD = 2, USUAL = 3, EDGE_HIGH = 4, EDGE_LOW = 5, CLEAR_HIGH = 6, CLEAR_LOW = 7;
    static final String[] CALL = { "no value", "not enough", "new method", "usual", "edge high", "edge low", "CLEAR HIGH", "CLEAR LOW" };

    static final class Call {
        int code; double value = Double.NaN, u = Double.NaN, beyond = Double.NaN;    // beyond: signed distance outside p10..p90 (0 inside)
        int half;                                                                 // -1 under p25, 0 in the middle half, +1 over p75 (the Trends cards' shading)
        boolean clear() { return code == CLEAR_HIGH || code == CLEAR_LOW; }
    }

    // ------------------------------------------------------------------ the engine
    static double pct(double[] sorted, int n, double q) {      // linear between ranks, as TrendStats.pct (numpy default)
        if (n <= 0) return Double.NaN; if (n == 1) return sorted[0];
        double h = (n - 1) * Math.max(0.0, Math.min(1.0, q)); int lo = (int) Math.floor(h), hi = Math.min(lo + 1, n - 1);
        return sorted[lo] + (h - lo) * (sorted[hi] - sorted[lo]);
    }

    private static boolean eq(String a, String b) { return (a == null ? "" : a).equals(b == null ? "" : b); }

    private static final Comparator<double[]> BY_DAY = new Comparator<double[]>() { @Override public int compare(double[] a, double[] b) { return Double.compare(a[0], b[0]); } };

    /** The usual of number m for the target reading from the history (any order; the target itself and later readings are skipped). Never null. */
    static Band band(List<Reading> hist, Reading t, Metric m, Options o) {
        if (o == null) o = new Options();
        Band b = new Band(); b.m = m; b.copy = t.copy; b.lead = t.lead; b.posture = t.posture;
        StringBuilder sg = new StringBuilder(); for (String k : m.methods) sg.append(sg.length() == 0 ? "" : " ").append(k).append('=').append(t.tag(k)); b.segment = sg.toString();
        List<double[]> cand = new ArrayList<double[]>();       // {day, value, bucket, bridge u absolute, bridged 0/1, hour, bridge u relative}
        double tDay = t.day(); boolean[] inv = new boolean[1];
        if (hist != null) for (Reading h : hist) {
            if (h == null || h == t) continue;
            double x = h.val(m); if (Double.isNaN(x)) continue;
            if (h.ts >= t.ts) { b.outLater++; continue; }
            if (h.sim) { b.outSim++; continue; }                          // 0.117.0 (B1): not a heart
            if (h.lab) { b.outLab++; continue; }                          // 0.119.0 (S2): disturbed on purpose
            if (h.excl != null && !h.excl.isEmpty()) { b.outExcl++; continue; }      // 0.147.0 M1: LabMark (not his heart at rest)
            if (m == HRV && h.hrvOut != null && !h.hrvOut.isEmpty()) { b.outHrv++; continue; }      // 0.122.0: not a regular rhythm, or too few NN pairs
            if (o.afeOut && h.afeFault()) { b.outAfe++; continue; }      // 0.117.0 (B1): its own count (was part of outQuality)
            if (!m.anyQuality && !(h.grade.startsWith("A") || h.grade.startsWith("B"))) { b.outQuality++; continue; }
            if (!eq(h.copy, t.copy)) { b.outCopy++; continue; }
            if (!eq(h.lead, t.lead)) { b.outLead++; continue; }
            if (o.byPosture && !eq(h.posture, t.posture)) { b.outPosture++; continue; }
            if (tDay - h.day() > o.maxWindowDays) { b.outOld++; continue; }
            if (o.sameDayOut && h.localDay == t.localDay) { b.outSameDay++; continue; }
            double ua = 0, ur = 0; boolean ok = true, bridged = false;
            for (String k : m.methods) {
                String a = h.tag(k), c = t.tag(k); if (sameTag(k, a, c)) continue;
                Offset f = find(o.offsets, m.key, k, a, c, t.lead, inv);
                if (f == null) { ok = false; break; }
                x = f.apply(x, inv[0]); ua += f.uAbs; ur += f.uRel; bridged = true;
            }
            if (!ok) { b.outMethod++; continue; }
            cand.add(new double[] { h.day(), x, h.bucket(), ua, bridged ? 1 : 0, h.hour, ur });
        }
        Collections.sort(cand, BY_DAY);
        if (o.hourAdjust && m.hourly && !Double.isNaN(t.hour)) {
            List<double[]> fit = new ArrayList<double[]>(); double hMin = 99, hMax = -1;
            for (double[] c : within(cand, tDay, Math.max(o.windowDays, o.maxWindowDays))) if (!Double.isNaN(c[5])) { fit.add(c); hMin = Math.min(hMin, c[5]); hMax = Math.max(hMax, c[5]); }
            if (fit.size() >= o.minN && hMax - hMin >= o.minHourSpan) {
                double[] hx = new double[fit.size()], vy = new double[fit.size()]; for (int i = 0; i < hx.length; i++) { hx[i] = fit.get(i)[5]; vy[i] = fit.get(i)[1]; }
                double sl = senSlope(hx, vy, hx.length, 0.5);
                if (!Double.isNaN(sl)) {
                    b.perHour = sl; List<double[]> moved = new ArrayList<double[]>();
                    for (double[] c : cand) if (!Double.isNaN(c[5])) { double[] q = c.clone(); q[1] = c[1] + sl * (t.hour - c[5]); moved.add(q); }
                    cand = moved;
                }
            }
        }
        // the first that holds minN: same time of day in 30 days, same time of day in 90, every time of day in 30, every time of day in 90
        // (time of day before recency: R moves about 31 uV an hour awake, ReadingsTable.LINE_B, so a pooled band is mostly the clock)
        List<double[]> w1 = within(cand, tDay, o.windowDays), w2 = within(cand, tDay, Math.max(o.windowDays, o.maxWindowDays)), use = null;
        int tb = t.bucket();
        if (o.byTimeOfDay && tb >= 0 && Double.isNaN(b.perHour)) {
            List<double[]> s1 = onlyBucket(w1, tb), s2 = onlyBucket(w2, tb);
            if (s1.size() >= o.minN) { use = s1; b.windowDays = o.windowDays; b.bucket = tb; }
            else if (s2.size() >= o.minN) { use = s2; b.windowDays = Math.max(o.windowDays, o.maxWindowDays); b.bucket = tb; }
        }
        if (use == null) { use = w1; b.windowDays = o.windowDays; if (use.size() < o.minN) { use = w2; b.windowDays = Math.max(o.windowDays, o.maxWindowDays); } }
        if (use.size() > o.maxN) use = use.subList(use.size() - o.maxN, use.size());
        b.n = use.size(); b.day = new double[b.n]; b.val = new double[b.n];
        double ua = 0, ur = 0;
        for (int i = 0; i < b.n; i++) { double[] c = use.get(i); b.day[i] = c[0]; b.val[i] = c[1]; if (c[4] > 0) { b.nBridged++; ua = Math.max(ua, c[3]); ur = Math.max(ur, c[6]); } }
        if (b.n >= o.minN) {
            double[] s = Arrays.copyOf(b.val, b.n); Arrays.sort(s); b.enough = true;
            b.p10 = pct(s, b.n, 0.10); b.p25 = pct(s, b.n, 0.25); b.med = pct(s, b.n, 0.50); b.p75 = pct(s, b.n, 0.75); b.p90 = pct(s, b.n, 0.90);
            b.uBridge = b.nBridged > 0 ? ua + ur * Math.abs(b.med) : 0;      // the bridge's uncertainty at the usual's level (not at an outlier)
        } else b.newMethod = b.outMethod > 0 && b.n + b.outMethod >= o.minN;
        // trend: the band's time of day when it holds trendMinN points in the window, else every time of day (hourly numbers are already moved to the target's hour)
        if (!o.trends) { b.t30 = new Trend(); b.t30.days = 30; b.t90 = new Trend(); b.t90.days = 90; return b; }      // 0.117.0 (B1)
        List<double[]> tb1 = b.bucket >= 0 ? onlyBucket(cand, b.bucket) : cand;
        double tv = t.val(m), uMed = m.uFor(b.enough ? b.med : Double.isNaN(tv) ? 0 : tv);
        b.t30 = trendOf(tb1, tDay, 30, tv, uMed, o.trendMinN); if (!b.t30.ok && tb1 != cand) { b.t30 = trendOf(cand, tDay, 30, tv, uMed, o.trendMinN); b.t30.allDay = true; }
        b.t90 = trendOf(tb1, tDay, 90, tv, uMed, o.trendMinN); if (!b.t90.ok && tb1 != cand) { b.t90 = trendOf(cand, tDay, 90, tv, uMed, o.trendMinN); b.t90.allDay = true; }
        if (!b.enough) { b.t30.ok = false; b.t30.dir = 0; b.t90.ok = false; b.t90.dir = 0; }      // no trend is told before a usual exists (8 comparable readings)
        return b;
    }

    private static List<double[]> within(List<double[]> c, double tDay, double days) { List<double[]> o = new ArrayList<double[]>(); for (double[] x : c) if (tDay - x[0] <= days) o.add(x); return o; }

    private static List<double[]> onlyBucket(List<double[]> c, int b) { List<double[]> o = new ArrayList<double[]>(); for (double[] x : c) if ((int) x[2] == b) o.add(x); return o; }

    private static Trend trendOf(List<double[]> c, double tDay, double days, double tv, double u, int minN) {
        List<double[]> w = within(c, tDay, days); int n = w.size() + (Double.isNaN(tv) ? 0 : 1); double[] d = new double[n], v = new double[n];
        for (int i = 0; i < w.size(); i++) { d[i] = w.get(i)[0]; v[i] = w.get(i)[1]; }
        if (!Double.isNaN(tv)) { d[n - 1] = tDay; v[n - 1] = tv; }
        return trend(d, v, n, days, u, minN);
    }

    /** Theil-Sen slope over the points (day ascending) with Sen's 95 % interval from the Mann-Kendall variance; dir only when the interval leaves out 0 AND the line moves more than u over the window. */
    static Trend trend(double[] d, double[] v, int n, double days, double u, int minN) {
        Trend r = new Trend(); r.days = days; r.n = n;
        if (n < Math.max(3, minN) || d[n - 1] - d[0] < days / 3.0) return r;
        double[] sl = new double[n * (n - 1) / 2]; int k = 0;
        for (int a = 0; a < n; a++) for (int b = a + 1; b < n; b++) { double dt = d[b] - d[a]; if (dt > 0) sl[k++] = (v[b] - v[a]) / dt; }
        if (k < 3) return r;
        Arrays.sort(sl, 0, k); r.ok = true;
        double med = pct(sl, k, 0.5), C = 1.959964 * Math.sqrt(n * (n - 1.0) * (2.0 * n + 5.0) / 18.0);
        double m1 = (k - C) / 2.0, m2 = (k + C) / 2.0 + 1.0;      // 1-based ranks of the interval ends
        r.lo = 7.0 * rank(sl, k, m1); r.hi = 7.0 * rank(sl, k, m2); r.slopePerWeek = 7.0 * med; r.change = med * days;
        if ((r.lo > 0 || r.hi < 0) && Math.abs(r.change) > u) r.dir = r.slopePerWeek > 0 ? 1 : -1;
        return r;
    }

    /** Median of the pairwise slopes dy/dx over pairs at least minDx apart in x; NaN with fewer than 3 such pairs. */
    static double senSlope(double[] x, double[] y, int n, double minDx) {
        double[] sl = new double[n * (n - 1) / 2]; int k = 0;
        for (int a = 0; a < n; a++) for (int b = a + 1; b < n; b++) { double dx = x[b] - x[a]; if (Math.abs(dx) >= minDx) sl[k++] = (y[b] - y[a]) / dx; }
        if (k < 3) return Double.NaN; Arrays.sort(sl, 0, k); return pct(sl, k, 0.5);
    }

    private static double rank(double[] s, int k, double r1) {
        double i = Math.max(0.0, Math.min(k - 1.0, r1 - 1.0)); int lo = (int) Math.floor(i), hi = Math.min(lo + 1, k - 1);
        return s[lo] + (i - lo) * (s[hi] - s[lo]);
    }

    /**
     * 0.117.0 (B1): the newest k comparable earlier readings of number m within o.windowDays (30) before the target, newest first, THE SAME DAY ALLOWED (a repeat taken
     * minutes later counts): same copy, lead and posture (o.byPosture), grade A or B (any grade for noise and beats), not in a sensor-chip fault (o.afeOut), not a Lab S run
     * or (0.119.0) a guided provocation run, the same method tags or a known offset between them (use recentValue for the value moved across it). For the summary's rule "red only when 2 of your last 3 comparable readings show it".
     */
    static List<Reading> recent(List<Reading> hist, Reading t, Metric m, Options o, int k) {
        if (o == null) o = new Options();
        List<Reading> c = new ArrayList<Reading>(); boolean[] inv = new boolean[1];
        if (hist != null && t != null && m != null) for (Reading h : hist) {
            if (h == null || h == t || h.ts >= t.ts || Double.isNaN(h.val(m)) || h.sim || h.lab) continue;      // 0.119.0 (S2): + guided provocation runs
            if (m == HRV && h.hrvOut != null && !h.hrvOut.isEmpty()) continue;      // 0.122.0
            if (h.excl != null && !h.excl.isEmpty()) continue;      // 0.147.0 M1: LabMark
            if (o.afeOut && h.afeFault()) continue;
            if (!m.anyQuality && !(h.grade.startsWith("A") || h.grade.startsWith("B"))) continue;
            if (!eq(h.copy, t.copy) || !eq(h.lead, t.lead) || (o.byPosture && !eq(h.posture, t.posture))) continue;
            if (t.day() - h.day() > o.windowDays) continue;
            boolean ok = true;
            for (String key : m.methods) { String a = h.tag(key), b = t.tag(key); if (!sameTag(key, a, b) && find(o.offsets, m.key, key, a, b, t.lead, inv) == null) { ok = false; break; } }
            if (ok) c.add(h);
        }
        Collections.sort(c, new Comparator<Reading>() { @Override public int compare(Reading a, Reading b) { return Long.compare(b.ts, a.ts); } });
        return c.size() > k ? new ArrayList<Reading>(c.subList(0, Math.max(0, k))) : c;
    }

    /** The value of number m of an earlier reading h moved to the target's methods (known offsets), NaN when it cannot be. */
    static double recentValue(Reading h, Reading t, Metric m, Options o) {
        if (o == null) o = new Options();
        double x = h.val(m); boolean[] inv = new boolean[1];
        for (String key : m.methods) {
            String a = h.tag(key), b = t.tag(key); if (sameTag(key, a, b)) continue;
            Offset f = find(o.offsets, m.key, key, a, b, t.lead, inv); if (f == null) return Double.NaN;
            x = f.apply(x, inv[0]);
        }
        return x;
    }

    /** Where the target's own value sits against the band. */
    static Call judge(Band b, Reading t) { return judge(b, t.val(b.m), t.unc(b.m), t.hrvOut); }

    static Call judge(Band b, double x, double uX) { return judge(b, x, uX, ""); }

    static Call judge(Band b, double x, double uX, String hrvOutTarget) {
        Call c = new Call(); c.value = x;
        if (Double.isNaN(x)) { c.code = NO_VALUE; return c; }
        if (b != null && b.m == HRV && hrvOutTarget != null && !hrvOutTarget.isEmpty()) { c.code = NO_VALUE; return c; }      // 0.122.0: no call on an HRV that may not enter a usual
        if (b == null || !b.enough) { c.code = b != null && b.newMethod ? NEW_METHOD : NOT_ENOUGH; return c; }
        c.u = Math.sqrt(uX * uX + b.uBridge * b.uBridge);
        c.half = x > b.p75 ? 1 : x < b.p25 ? -1 : 0;
        if (x > b.p90) { c.beyond = x - b.p90; c.code = c.beyond > c.u ? CLEAR_HIGH : EDGE_HIGH; }
        else if (x < b.p10) { c.beyond = x - b.p10; c.code = -c.beyond > c.u ? CLEAR_LOW : EDGE_LOW; }
        else { c.beyond = 0; c.code = USUAL; }
        return c;
    }

    /** Every number of the target that has a value, in the order of ALL. */
    static Map<String, Band> forReading(List<Reading> hist, Reading t, Options o) {
        Map<String, Band> out = new LinkedHashMap<String, Band>();
        for (Metric m : ALL) if (!Double.isNaN(t.val(m))) out.put(m.key, band(hist, t, m, o));
        return out;
    }

    // ------------------------------------------------------------------ words (plain; ReadingSummary words its own)
    static String num(Metric m, double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%." + m.dec + "f", v); }

    static String who(Band b) {
        return "strap " + b.copy + ", lead " + b.lead.replace("@", " ") + ", " + b.posture + (b.bucket >= 0 ? ", " + BUCKET[b.bucket] + "s" : "")
                // was: + (Double.isNaN(b.perHour) ? "" : String.format(Locale.UK, ", moved to this hour at your %+.0f %s an hour", b.perHour, b.m.unit)) + (b.segment.isEmpty() ? "" : ", " + b.segment);      // 0.147.0 S8 (was)
                + (Double.isNaN(b.perHour) ? "" : String.format(Locale.UK, ", moved to this hour at your %+.0f %s an hour (the clock stands in for hours awake, which the R wave follows)", b.perHour, b.m.unit)) + (b.segment.isEmpty() ? "" : ", " + b.segment);      // 0.147.0 S8: wording only (the maths stays on the clock hour)
    }

    static String say(Band b, Call c) {
        Metric m = b.m; String v = m.name + " " + num(m, c.value) + " " + m.unit;
        switch (c.code) {
            case NO_VALUE: return m.name + ": no value.";
            case NOT_ENOUGH: return v + ": your usual shows after 8 comparable readings (" + b.n + " so far: " + who(b) + ").";
            case NEW_METHOD: return v + ": measured a new way (" + b.segment + "); " + b.n + " readings so far, your usual returns after 8 (" + b.outMethod + " earlier readings were measured the old way).";
            default:
                String band = num(m, b.p10) + " to " + num(m, b.p90) + " " + m.unit + " (median " + num(m, b.med) + "; " + b.n + " readings in " + (int) b.windowDays + " days: " + who(b)
                        + (b.nBridged > 0 ? "; " + b.nBridged + " moved across a method step" : "") + ")";
                if (c.code == USUAL) return v + ": within your usual " + band + ".";
                String side = c.beyond > 0 ? "above" : "below", far = String.format(Locale.UK, "%." + m.dec + "f", Math.abs(c.beyond)), uu = String.format(Locale.UK, "%." + m.dec + "f", c.u);
                return v + ": " + side + " your usual " + band + "; " + far + " " + m.unit + " past its edge, " + (c.clear() ? "more than the " + uu + " a reading can be off: a clear change." : "inside the " + uu + " a reading can be off: at the edge, not a clear change.");
        }
    }

    static String sayTrend(Band b, Trend t) {
        if (t == null || !t.ok) return (int) (t == null ? 0 : t.days) + " days: too few readings for a trend (" + (t == null ? 0 : t.n) + ").";
        Metric m = b.m; String f = "%+." + Math.max(1, m.dec) + "f";
        return String.format(Locale.UK, "%d days: " + f + " %s a week (95 %% " + f + " to " + f + "; %d readings) %s", (int) t.days, t.slopePerWeek, m.unit, t.lo, t.hi, t.n,
                t.dir > 0 ? "rising" : t.dir < 0 ? "falling" : "steady (or not told apart)");
    }

    /** One line per band for a cache file or a log (key, n, p10, p25, median, p75, p90, bridge u, t30 slope lo hi dir, t90 slope lo hi dir). */
    static String toLine(Band b) {
        return String.format(Locale.US, "%s,%d,%s,%s,%s,%s,%s,%.2f,%s,%s,%s,%d,%s,%s,%s,%d", b.key(), b.n, g(b.p10), g(b.p25), g(b.med), g(b.p75), g(b.p90), b.uBridge,
                g(b.t30.slopePerWeek), g(b.t30.lo), g(b.t30.hi), b.t30.dir, g(b.t90.slopePerWeek), g(b.t90.lo), g(b.t90.hi), b.t90.dir);
    }

    private static String g(double v) { return Double.isNaN(v) ? "" : String.format(Locale.US, "%.2f", v); }

    // ------------------------------------------------------------------ from what the app stores
    private static String s(String x) { return x == null ? "" : x.trim(); }

    private static String get(Map<String, String> m, String k) { if (m == null) return null; String v = m.get(k); if (v == null) v = m.get("ecg-" + k); return v; }

    static double numOf(String x) {
        if (x == null) return Double.NaN; x = x.trim(); if (x.isEmpty() || x.equals("-")) return Double.NaN;
        try { return Double.parseDouble(x); } catch (NumberFormatException e) { return Double.NaN; }
    }

    /** Strap copy: the lead-run note lead_copy, else the copy suffix of the app note ("0.114.1-pro-B"), else the copy of this app (BuildConfig.COPY_B / COPY_C). */
    static String copyOf(Map<String, String> notes, String appCopy) {
        String lc = s(get(notes, "lead_copy")); if (lc.length() == 1) return lc.toUpperCase(Locale.UK);
        String ap = s(get(notes, "app")); if (ap.endsWith("-B")) return "B"; if (ap.endsWith("-C")) return "C"; if (ap.endsWith("-pro") || ap.matches("[0-9.]+(-pro)?")) return "A";
        return appCopy == null || appCopy.isEmpty() ? "A" : appCopy;
    }

    /** Lead and strap position: from the lead-run role ("I: left wrist, ...", "minus I: right wrist, ...", "II: left ankle, ...") else from the position note (empty or Wrist = lead I on the left wrist). */
    static String leadClass(Map<String, String> notes) {
        String role = s(get(notes, "lead_role"));
        int c = role.indexOf(':');
        if (c > 0 && !role.startsWith("not used")) {
            String lead = role.substring(0, c).trim().replace("minus ", "-"), w = role.substring(c + 1).toLowerCase(Locale.UK);
            String site = w.contains("left wrist") ? "wrist L" : w.contains("right wrist") ? "wrist R" : w.contains("left ankle") ? "ankle L" : w.contains("right ankle") ? "ankle R" : w.contains("chest") ? "chest" : "other";
            String v = s(get(notes, "lead_site"));
            return lead + "@" + site + (v.isEmpty() ? "" : " " + v);
        }
        String pos = s(get(notes, "pos"));
        if (pos.isEmpty() || pos.equalsIgnoreCase("wrist")) return LEAD_I_WRIST;
        return "?@" + pos.toLowerCase(Locale.UK).replace("ankle l", "ankle L").replace("ankle r", "ankle R").replace("bicep l", "bicep L").replace("bicep r", "bicep R");
    }

    /** Posture from the reading tag (EcgPage.POSTURE): no tag, Table and Couch = seated; Lying; Standing; After exercise. */
    static String postureClass(String tag) {
        String t = s(tag).toLowerCase(Locale.UK);
        if (t.isEmpty() || t.startsWith("table") || t.startsWith("couch") || t.startsWith("no tag")) return SEATED;
        if (t.startsWith("lying")) return LYING; if (t.startsWith("standing")) return STANDING; if (t.startsWith("after exercise")) return AFTER_EXERCISE;
        return t;
    }

    /** True when version a (x.y.z, any suffix) is at least b. */
    static boolean atLeast(String a, String b) {
        if (a == null) return false; String[] x = a.trim().split("[^0-9]+"), y = b.split("\\.");
        int i0 = x.length > 0 && x[0].isEmpty() ? 1 : 0;
        for (int i = 0; i < y.length; i++) {
            int p = i + i0 < x.length ? parseInt(x[i + i0]) : 0, q = parseInt(y[i]);
            if (p != q) return p > q;
        }
        return true;
    }

    private static int parseInt(String s) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; } }

    static final double OLD_UV = 0.0621;      // ScaleSetting.OLD: the scale of a reading that stored none

    /**
     * One reading from what the app stores about it. notes = ReadingNotes.forReading (reading_notes.csv); meta = the report's meta tags (name with or without "ecg-");
     * text = numbers read from the report text (keys qrs, qtc, pr, p, t, st, tpe, beats, avgNoise, rText: ReadingsTable.fromText / EcgSeg.fromText); appCopy = this app's copy letter;
     * uvNow = the scale in use now (ScaleSetting.uv()): microvolt numbers made from counts (R, P, T, ST, Pro peak to peak) are re-based to it, the strap's own E is not.
     */
    static Reading fromStored(long ts, TimeZone tz, Map<String, String> notes, Map<String, String> meta, Map<String, Double> text, String appCopy, double uvNow) {
        Reading r = new Reading(); r.ts = ts; if (tz == null) tz = TimeZone.getDefault();
        Calendar cal = Calendar.getInstance(tz); cal.setTimeInMillis(ts * 1000L);
        r.hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0;
        r.localDay = Math.floorDiv(ts * 1000L + tz.getOffset(ts * 1000L), 86400000L);
        r.copy = copyOf(notes, appCopy); r.lead = leadClass(notes); r.posture = postureClass(get(notes, "tag")); r.afe = s(get(notes, "afe_health"));
        String run = s(get(notes, "run"));
        r.sim = run.startsWith("S");      // 0.117.0 (B1): EcgPage writes run = "S" + mode for a Lab S run, a guided run's id (A-G) or "" otherwise
        r.lab = provoked(run);            // 0.119.0 (S2): A to D and G
        String gr = s(get(meta, "grade")); r.grade = gr.isEmpty() ? "-" : gr;
        r.tag(M_QT, get(meta, "qtm")); r.tag(M_FC, get(notes, "strap_hp_fc_hz")); r.tag(M_POLE, get(notes, "pro_pole_hz"));
        r.tag(M_HRV, atLeast(get(meta, "ver"), "0.116.0") ? "frac" : "grid");
        double then = numOf(get(meta, "uv")); if (!(then > 0.02 && then < 0.2)) then = numOf(get(notes, "uv_per_count")); if (!(then > 0.02 && then < 0.2)) then = OLD_UV;
        double f = uvNow > 0.02 && uvNow < 0.2 ? uvNow / then : 1.0;
        double tx; Map<String, Double> T0 = text == null ? new HashMap<String, Double>() : text;
        r.put(HR, numOf(get(meta, "hr"))); r.put(HRV, numOf(get(meta, "hrv"))); r.put(NOISE, numOf(get(meta, "noise")));
        double rv = numOf(get(meta, "r"));
        if (!Double.isNaN(rv) && rv > 0) { String rm = s(get(meta, "rm")); r.tag(M_R, rm.isEmpty() || rm.equals("-") ? "40Hz" : rm); r.put(R, rv * f); }
        else if (!Double.isNaN(tx = d(T0, "rText")) && tx > 0) { r.tag(M_R, "0115"); r.put(R, tx * f); }
        double qt = numOf(get(meta, "qt")), rr = numOf(get(meta, "rr"));
        r.put(QT, qt);
        double qtc = d(T0, "qtc"); if (Double.isNaN(qtc) && qt > 0 && rr > 300) qtc = qt / Math.cbrt(rr / 1000.0);
        r.put(QTC, qtc);
        r.put(QRS, d(T0, "qrs")); r.put(PR, d(T0, "pr")); r.put(TPE, d(T0, "tpe"));
        r.put(P, d(T0, "p") * f); r.put(T, d(T0, "t") * f); r.put(ST, d(T0, "st") * f);
        // was: r.put(E, numOf(get(notes, "ev118_E"))); r.put(P2P, numOf(get(notes, "our_p2p_uV")) * f);      // 0.147.0 M3 (was)
        double e118 = numOf(get(notes, "ev118_E")); r.put(E, e118 >= 32767 ? Double.NaN : e118); r.put(P2P, numOf(get(notes, "our_p2p_uV")) * f);      // 0.147.0 M3: a placeholder E (stopped 0x8000, failed 0x7FFF) is not an amplitude
        double beats = d(T0, "beats"); r.put(BEATS, beats);
        if (beats >= 30) { double e = ReadingRules.expectedQtErrorMs((int) Math.round(beats)); r.putU(QT, e); r.putU(QTC, e); }
        else if (beats > 0) { r.putU(QT, 10.0); r.putU(QTC, 10.0); }      // under 30 beats the QT error was not measured: "more than 7.7 ms"
        double hp = numOf(get(meta, "hrvn"));
        double hb = d(T0, "hbeats");
        r.hrvOut = Double.isNaN(r.val(HRV)) ? "" : hrvOutWhy(get(meta, "rhythm"), Double.isNaN(hp) ? -1 : hp, hb > 0 ? hb : beats);      // 0.122.0: rhythm word and NN pair minimum (the value stays, out of every HRV usual)
        double hv = r.val(HRV), hk = hp; if (!(hk >= 1)) hk = beats > 1 ? beats - 1.0 : Double.NaN;      // 0.122.0: the NN pairs, else the beat count - 1
        r.excl = LabMark.why(r.copy, ts, r.val(HRV), hp >= 1 ? hp : hb > 1 ? hb - 1.0 : beats > 1 ? beats - 1.0 : Double.NaN);      // 0.147.0 M1: the one exclusion rule (pairs: ecg-hrvn, else clean-stretch beats - 1, else beats - 1, as hrvOutWhy)
        if (r.excl.isEmpty()) r.excl = LabMark.whyNotes(notes);      // 0.147.0 FINALBAT: an ECG design battery session (note bat_design) is out of every usual, the Trends series and the Readings page's usual shelf (LAB)
        if (!Double.isNaN(hv) && !Double.isNaN(hk)) r.putU(HRV, Math.max(HRV.uAbs, hv * hrvScatter(hk)));      // 0.122.0: NSRDB short-reading scatter (was hv / sqrt(2 (beats - 1)))
        double rN = r.val(R), an = d(T0, "avgNoise") * f; if (!Double.isNaN(rN)) r.putU(R, Math.max(R.uFor(rN), Double.isNaN(an) ? 0 : an));
        return r;
    }

    /** Numbers made from counts (R, P, T, ST, Pro peak to peak) times f, for a store that keeps each reading at its own scale (ScaleSetting.factorFrom); E and the rest are not made from counts. */
    static void rebase(Reading r, double f) {
        if (Math.abs(f - 1.0) < 1e-12) return;
        for (Metric m : new Metric[] { R, P, T, ST, P2P }) { Double v = r.v.get(m.key); if (v != null) r.v.put(m.key, v * f); Double u = r.u.get(m.key); if (u != null) r.u.put(m.key, u * f); }
    }

    private static double d(Map<String, Double> m, String k) { Double v = m.get(k); return v == null ? Double.NaN : v; }
}
