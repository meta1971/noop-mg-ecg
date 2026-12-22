package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (D) recoveryRule() reads 'v2.1' (the HRV part's new number): the export's recovery cache misses an older entry and its label says which rule.
// FILE VERSION 0.126.0 (9 Dec 2026): NEW shown(): the level / colour of a ring score is judged on the whole number the screens print (RingRules.shown), so the word and the number never disagree (66.6 printed 67 and read 'partly' before).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): NEW. The ring rules in ONE place: the level cut-offs of Recovery (67 / 34) and Fatigue (30 / 60), the Research switch that puts
//   Recovery back on its version 1 rule for a while, and the one flag that makes stress version 3 (StressV3, per minute) drive the Stress ring, its page and Fatigue's day stress.
//   The cut-offs are kept as they were (Ame 7 Dec: recalibrate them on his own data when his 'All data' export arrives: REC2/run_real.sh, FAT2/tool/run_fat.sh). No ground truth:
//   every cut-off is a choice, not a fitted value.

import android.content.Context;

final class RingRules {
    private RingRules() {}

    /** Recovery bands (RecoveryV2 and v1 alike): 67 and over recovered, 34 to 66 partly, under 34 not recovered. */
    static final double REC_HIGH_FROM = 67, REC_LOW_FROM = 34;
    /** Fatigue levels (FatigueV2 and v1 alike): under 30 low, 30 to 59 moderate, 60 and over high. */
    static final double FAT_LOW_BELOW = 30, FAT_HIGH_FROM = 60;

    /** 0.126.0: the whole number every screen prints for a 0-100 ring score (half up, as Math.round and %.0f both give). Levels, bands and colours are judged on THIS number, so a word never
     *  disagrees with the number beside it (before 0.126.0 the cut-offs met the raw score: 66.6 printed 67 and read 'partly recovered'; 29.6 printed 30 and read 'low'). NaN stays NaN. */
    static double shown(double s) { return Double.isNaN(s) ? s : (double) Math.round(s); }

    /** Stress version 3 (StressV3: per minute, arm work, posture, short-term HRV, skin) drives the ring, the page and Fatigue's day stress. false = version 2 (5-minute bins). */
    static final boolean STRESS_V3 = true;

    static final String PREFS = "ring_rules", K_REC_V1 = "recovery_v1";
    /** Research > 'Recovery: the old rule (v1)': true = TodayModel.recoveryNow uses v1 (two inputs, 4-14 nights). Read from the prefs by read(c) at each load (worker thread). */
    static volatile boolean recoveryV1 = false;

    static void read(Context c) {
        try { recoveryV1 = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_REC_V1, false); } catch (Throwable ignored) { }
    }

    // was: static String recoveryRule() { return recoveryV1 ? "v1" : "v2"; }      // 0.148.0 D (was)
    static String recoveryRule() { return recoveryV1 ? "v1" : "v2.1"; }      // 0.148.0 D: Recovery v2 with the HRV part 0.6 last night + 0.4 the 7-night balance (the export cache SummaryExport export_night.rec misses a pre-update entry; mg_nights.csv recovery_rule reads v2.1)
}
