package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (SEGFIX, RVFIX) PR, QRS and QT from one wrist reading (lead I) as wrist and ankle together would give them, about. An ESTIMATE, never stored, never in a trend: the measured
//   value stays as it is. The constants come from runs with wrist and ankle recorded at once: the first part of the P wave does not show in lead I, so PR reads 28 ms short; the QRS end is taken in the dip before a
//   small last notch, so QRS reads 18 ms short (the unsteady one); QT reads 5 ms short.
//   The QRS rule: 90 ms or less = the end sat in the dip: + 18. 98 ms or more: the notch may already be in: + 10, the step of the builds before (453 public records). Between them the estimate stays at 108.
//   So the line at 120 ms starts where it always did, at 110 ms measured.
//   THE LIMIT CHECK of QTc (limit()) keeps the larger old step, 8.3 ms (178 public records), for every lead: no reading loses its advice to see a doctor by the smaller estimate.
//   The estimate is only for lead I (left wrist, right finger; or the mirror of it, minus I). Limb leads only: chest leads could lengthen QRS a little more.

import java.util.Locale;

final class LeadEstimate {
    private LeadEstimate() {}
    static final double PR_ADD = 28, QRS_ADD = 18, QRS_ADD_NOTCH_IN = 10, QRS_HOLD = 90 + QRS_ADD, QT_ADD = 5, QTC_SAFE = 8.3;

    static double pr(double v) { return v + PR_ADD; }
    static double qrs(double v) { return Math.max(Math.min(v + QRS_ADD, QRS_HOLD), v + QRS_ADD_NOTCH_IN); }
    static double qt(double v) { return v + QT_ADD; }

    /** What is compared with the 12-lead adult range; other measures, and readings that are not lead I, as measured. QTc moves by QT's 5 ms (near 60 bpm the correction changes that by under half a ms). */
    static double of(String id, double v, boolean leadI) {
        if (!leadI) return v;
        return MetricMeaning.PR.equals(id) ? pr(v) : MetricMeaning.QRS.equals(id) ? qrs(v) : MetricMeaning.QTC.equals(id) ? v + QT_ADD : v;
    }

    /** What is compared with an UPPER limit that leads to advice: the estimate, for QTc the larger old step, whatever the lead. */
    static double limit(String id, double v, boolean leadI) { return MetricMeaning.QTC.equals(id) ? v + QTC_SAFE : of(id, v, leadI); }

    /** Lead I by Baseline's lead class ("I@wrist L", "-I@wrist R"). */
    static boolean leadI(String leadClass) { return leadClass != null && (leadClass.startsWith("I@") || leadClass.startsWith("-I@")); }

    /** The same with the reading's notes: in copy C, whose usual place is the ankle, a reading without a lead and without a position ("Wrist" is saved as nothing) is not taken for the wrist. */
    static boolean leadI(String leadClass, java.util.Map<String, String> notes, boolean ankleCopy) { return !(ankleCopy && none(notes, "lead_role") && none(notes, "pos")) && (leadClass == null || leadI(leadClass)); }
    private static boolean none(java.util.Map<String, String> m, String k) { String v = m == null ? null : m.get(k); return v == null || v.trim().isEmpty(); }

    /** Lead I by the page's position words: the lead_role note ("I: left wrist; ...", "minus I: right wrist; ...") or the position tag (none or "Wrist"; none in copy C = not known, so no). */
    static boolean leadIFrom(String position, boolean ankleCopy) {
        String p = position == null ? "" : position.trim();
        return p.isEmpty() ? !ankleCopy : p.equalsIgnoreCase("wrist") || p.startsWith("I:") || p.startsWith("minus I:");
    }

    /** "; with wrist and ankle together, about 140 ms (an estimate)" to stand behind a measured value; "" when there is none. */
    static String tail(String id, double v, boolean leadI) {
        if (!leadI || Double.isNaN(v)) return "";
        double e = MetricMeaning.QT.equals(id) ? qt(v) : of(id, v, true);
        return String.format(Locale.UK, "; with wrist and ankle together, about %d ms (an estimate)", Math.round(e));
    }

    /** The same in front of the small check text of a narrow table: "with wrist and ankle together about 140 ms (estimate); ". */
    static String brief(String id, double v, boolean leadI) { String t = tail(id, v, leadI); return t.isEmpty() ? "" : t.substring(2).replace("together, about", "together about").replace("(an estimate)", "(estimate)") + "; "; }

    static final String WHY_PR = "One wrist lead does not see the first part of the P wave, so PR reads short: about 28 ms on your own runs with wrist and ankle at once. One reading can be further off";
    static final String WHY_QRS = "One wrist lead can miss a small last notch of the QRS, so QRS reads short: up to about 18 ms on your own runs with wrist and ankle at once. One reading can be further off";
    static final String WHY_QT = "One wrist lead reads QT about 5 ms short on your own runs with wrist and ankle at once. That is only the step between the leads; one QT can be much further off";
}
