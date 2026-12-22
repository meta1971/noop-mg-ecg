package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL R1, REVIEW-FINAL, 20 Dec) whyNotes: battery design BODY (sessions 4 / 7: his own heartbeat, no rig) is not synthetic and is not excluded; every other bat_design (EcgDesigns, the CS1_cellsteps resistor kit) still is.
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL BAT, main session, 20 Dec) whyNotes: a reading with the note 'bat_design' (an EcgDesigns battery session: synthetic input played into the strap, audit_tests 5.6) is not his heart either: out of the usual ranges, Trends, the pooled card, the history path, and on the Readings page's Lab shelf (LAB).
// FILE VERSION 0.147.0 (19 Dec 2026): (M1) NEW. The ONE rule that keeps readings that are not his heart at rest out of his usual ranges (Baseline), the Trends ECG series and dots (TrendSeries), the pooled-beat card (PooledSegments) and the Readings page (ReadingsIndex badge LAB). The rule is DATA (WINDOWS, SUBJECT_D, PREV_OWNER_TO, TEST_*): one table, read by all four. (a) lab / rig time blocks (UTC, inclusive to the end of the minute; all copies): 15 Nov 13:30-14:05; 22 Nov 12:10-12:30, 18:10-21:00, 21:40-23:20 23 Nov 20:30-21:05 and 24 Nov 19:20-23:10, 5 Dec 13:05-16:05, 12 Dec 15:20-15:30 (rig blocks, ECGCONTACT D0: HRV-0 readings leaked into his usual), 26 Nov 20:37-22:06, 28 Nov 12:45-15:10 (a real heart reading at 21:50 that day stays), 29 Nov 08:37-09:23, 3 Dec 11:20-15:58 (KNOWLEDGE 11 as corrected by AUDIT-ECG M1); (b) subject D: strap B, 15 Dec 20:47:04-20:51:58 UTC; (c) previous owners: strap B or C before 21 Nov 2026 00:00 UTC; (d) automatic test signal: the report's RMSSD at or under 2 ms over 30 or more NN pairs (a simulator or a WAV replay is exactly periodic; his own lowest outside the rig blocks is 3 ms). A run note (Lab S, guided runs) stays with its own rule (Baseline.sim / lab, ReadingsIndex.kindOf). Pure Java (no Android), tested off the phone; no table, no note is written.
// FILE VERSION 0.148.0 (21 Dec 2026): (L) whyNotes also gives ReadingsLib.TEST_WHY for a reading he marked as a test or lab run on the Readings page (the note user_test = 1); the battery note keeps its own reason first. No other rule changes.

import java.util.Locale;

final class LabMark {
    private LabMark() {}

    /** {from, to} (unix s, inclusive; every strap copy); WINDOW_NAME says which, in plain words for the Readings page. */
    static final long[][] WINDOWS = {
        { 1794749400L, 1794751559L },                                                                // 15 Nov 13:30-14:05 UTC (rig block, ECGCONTACT D0; added by the main session)
        { 1795349400L, 1795350659L }, { 1795371000L, 1795381259L }, { 1795383600L, 1795389659L },      // 22 Nov 12:10-12:30, 18:10-21:00, 21:40-23:20 UTC (rig blocks)
        { 1795465800L, 1795467959L },                                                                // 23 Nov 20:30-21:05 UTC (rig block, ECGCONTACT D0)
        { 1795548000L, 1795561859L },                                                                // 24 Nov 19:20-23:10 UTC (rig block)
        { 1795725420L, 1795730819L },                                                                // 26 Nov 20:37-22:06 UTC (lab designs)
        { 1795869900L, 1795878659L },                                                                // 28 Nov 12:45-15:10 UTC (lab designs, test signals 14:05-15:02)
        { 1795941420L, 1795944239L },                                                                // 29 Nov 08:37-09:23 UTC (lab designs)
        { 1796296800L, 1796313539L },                                                                // 3 Dec 11:20-15:58 UTC (LabD block)
        { 1796475900L, 1796486759L },                                                                // 5 Dec 13:05-16:05 UTC (rig block, ECGCONTACT D0)
        { 1797088800L, 1797089459L } };                                                              // 12 Dec 15:20-15:30 UTC (rig block, ECGCONTACT D0)
    static final String[] WINDOW_NAME = { "15 Nov rig block", "22 Nov rig block", "22 Nov rig block", "22 Nov rig block", "23 Nov rig block", "24 Nov rig block", "26 Nov lab block", "28 Nov lab block", "29 Nov lab block", "3 Dec lab block", "5 Dec rig block", "12 Dec rig block" };
    /** Subject D (another person) on strap B, 15 Dec 20:47:04-20:51:58 UTC, inclusive. */
    static final long SUBJECT_D_FROM = 1797367624L, SUBJECT_D_TO = 1797367918L;
    /** Straps B and C came from earlier owners: readings before 21 Nov 2026 00:00 UTC are not his. */
    static final long PREV_OWNER_TO = 1795219200L;
    /** Automatic test signal: RMSSD at or under TEST_RMSSD_MS over at least TEST_MIN_PAIRS NN pairs. */
    static final double TEST_RMSSD_MS = 2.0; static final int TEST_MIN_PAIRS = 30;

    /** Why the reading at unix second ts (its start) on strap copy ("A", "B", "C"; "" = unknown: only the all-copy rules) is not his heart at rest, "" when it may count.
     *  rmssd / pairs: the report's HRV and its NN pairs (NaN = unknown: no test-signal check). */
    static String why(String copy, long ts, double rmssd, double pairs) {
        String w = whyTime(copy, ts);
        if (!w.isEmpty()) return w;
        return testSignal(rmssd, pairs) ? String.format(Locale.UK, "test signal (HRV %.0f ms over %.0f beat pairs)", rmssd, pairs) : "";
    }

    /** FINAL (main session; audit_tests 5.6): a reading of an ECG design battery session (EcgDesigns played into the strap: synthetic input, not his heart) carries the reading note
     *  'bat_design' (BatteryScore.notes); "" without one. FINAL R1 (REVIEW-FINAL): design BODY = sessions 4 / 7, own heartbeat, not synthetic (EcgDesigns 'Own heartbeat, no rig'):
     *  never excluded by this rule. */
    static final String BAT_NOTE = "bat_design", BAT_WHY = "ECG design battery session (synthetic input)", BAT_BODY = "BODY";
    // was: static String whyNotes(java.util.Map<String, String> notes) { String v = notes == null ? null : notes.get(BAT_NOTE); return v != null && !BAT_BODY.equals(v.trim()) ? BAT_WHY : ""; }      // 0.148.0 L (was)
    static String whyNotes(java.util.Map<String, String> notes) { String v = notes == null ? null : notes.get(BAT_NOTE); return v != null && !BAT_BODY.equals(v.trim()) ? BAT_WHY : ReadingsLib.userTest(notes) ? ReadingsLib.TEST_WHY : ""; }      // 0.148.0 L: + his own mark (note user_test = 1, the Readings page): out of every usual, the Trends series, the pooled card and the report history like the rules above

    /** The time and strap parts only (no report numbers needed): lab / rig blocks, subject D, earlier owners. */
    static String whyTime(String copy, long ts) {
        String c = copy == null ? "" : copy.trim().toUpperCase(Locale.UK);
        for (int i = 0; i < WINDOWS.length; i++) if (ts >= WINDOWS[i][0] && ts <= WINDOWS[i][1]) return WINDOW_NAME[i];
        if (c.equals("B") && ts >= SUBJECT_D_FROM && ts <= SUBJECT_D_TO) return "another person (15 Dec)";
        if ((c.equals("B") || c.equals("C")) && ts < PREV_OWNER_TO) return "strap " + c + " before 21 Nov (earlier owner)";
        return "";
    }

    /** RMSSD at or under 2 ms over 30 or more NN pairs. */
    static boolean testSignal(double rmssd, double pairs) { return !Double.isNaN(rmssd) && !Double.isNaN(pairs) && rmssd >= 0 && rmssd <= TEST_RMSSD_MS && pairs >= TEST_MIN_PAIRS; }

    /** {RMSSD ms, NN pairs} of beat times in ms (oldest first): adjacent intervals both within 20 % of the median interval (contact gaps and missed beats left out). {NaN, 0} under 3 beats. */
    static double[] rmssdOf(double[] beatMs) {
        if (beatMs == null || beatMs.length < 3) return new double[] { Double.NaN, 0 };
        double[] rr = new double[beatMs.length - 1]; for (int i = 0; i < rr.length; i++) rr[i] = beatMs[i + 1] - beatMs[i];
        double[] s = rr.clone(); java.util.Arrays.sort(s); double med = s.length % 2 == 1 ? s[s.length / 2] : (s[s.length / 2 - 1] + s[s.length / 2]) / 2.0;
        double ss = 0; int n = 0;
        for (int i = 0; i + 1 < rr.length; i++) {
            if (!(med > 0) || Math.abs(rr[i] / med - 1) > 0.2 || Math.abs(rr[i + 1] / med - 1) > 0.2) continue;
            double d = rr[i + 1] - rr[i]; ss += d * d; n++;
        }
        return new double[] { n > 0 ? Math.sqrt(ss / n) : Double.NaN, n };
    }
}
