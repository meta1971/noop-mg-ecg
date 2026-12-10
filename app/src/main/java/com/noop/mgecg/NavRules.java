package com.noop.mgecg;

// FILE VERSION 0.128.0 (10 Dec 2026): NEW. Where Back and a notification lead on the Health screen (HealthActivity), as plain rules (no Android), tested in NavRulesTest.
//   BACK (navigation audit, proposal 1): Back on Heart, ECG, Rest and You goes to Today; Back on Today leaves the app as before; a ring page goes back to the tab it was opened from
//   (a ring tap or the INSIGHTS row on Today = Today; Find on You = You), and its '<' link and 'Back to ...' pill name that tab.
//   NOTIFICATIONS (proposal 3): the notification's PendingIntent carries the extra EXTRA_RING = the ring page to open: Heart Watch CHECK (AlertWatch, heart rate at rest and night signs)
//   and the irregular pulse pattern (IrregularWatch) open the Heart Watch page, the morning summary (Daily) opens the Recovery page (the daily sphere); the strap-battery note opens Today
//   as before. Request codes stay the notification ids (unique, NavRulesTest checks them against every other PendingIntent.getActivity code), FLAG_IMMUTABLE as before.
//   Review fix: the Heart Watch page offers 'Start an ECG now' when the pulse-rhythm check is at WATCH or CHECK OR an irregular pulse pattern ended within ECG_PILL_S (12 h) (ecgPill):
//   the note fires on 3 flagged windows, the rhythm tier needs 12 usable windows in 48 h, so without this the page the note opens could have no ECG button.
//   Nothing here touches BLE, strap commands, capture, stored formats or ECG analysis.

final class NavRules {
    private NavRules() {}

    // the bottom bar's tabs (HealthViews.NavBar order) and the ring pages (HealthActivity.RING_NAMES order)
    static final int TODAY = 0, HEART = 1, ECG = 2, REST = 3, YOU = 4, TABS = 5;
    static final String[] TAB_NAME = { "Today", "Heart", "ECG", "Rest", "You" };
    static final int RING_RECOVERY = 0, RING_HEART_WATCH = 6, RINGS = 7;

    /** The intent extra that asks the Health screen for a ring page (0 Recovery ... 6 Heart Watch); absent or out of range = no ring page. */
    static final String EXTRA_RING = "ring";

    // ------------------------------------------------------------------ Back
    static final int BACK_CLOSE_RING = 0, BACK_TODAY = 1, BACK_LEAVE = 2;

    /** What the phone's Back key does: close an open ring page (it returns to the tab it came from), go to Today from Heart / ECG / Rest / You, leave the app from Today. */
    static int backAction(int tab, int ringPage) {
        if (tab != TODAY) return BACK_TODAY;                    // Heart, ECG, Rest, You (and any bad tab number) go to Today
        return ringPage >= 0 ? BACK_CLOSE_RING : BACK_LEAVE;
    }

    /** The tab to remember when a ring page opens while tab is showing (the page itself is drawn on Today); a bad tab = Today. */
    static int ringSource(int tab) { return tab > TODAY && tab < TABS ? tab : TODAY; }

    /** The tab shown when a ring page closes (Back, its '<' link, its pill): the tab it was opened from. */
    static int afterRingClose(int fromTab) { return ringSource(fromTab); }

    /** The name of the tab a ring page goes back to ("Today", "You"...), for "<  Today" and "Back to Today". */
    static String backWord(int fromTab) { return TAB_NAME[ringSource(fromTab)]; }

    // ------------------------------------------------------------------ notifications
    // the notification ids (also their PendingIntent request codes): Daily.ID_MORNING / ID_BATTERY, IrregularWatch's note, AlertWatch.ID_HR / ID_DRIFT (NavRulesTest checks they agree)
    static final int NOTE_MORNING = 4201, NOTE_BATTERY = 4202, NOTE_IRREGULAR = 4402, NOTE_HW_HR = 4411, NOTE_HW_DRIFT = 4412;

    /** The ring page a notification opens: Heart Watch for its two CHECK notes and the irregular pulse pattern, Recovery for the morning summary, -1 (Today, as before) for any other. */
    static int ringForNotice(int id) {
        switch (id) {
            case NOTE_MORNING: return RING_RECOVERY;
            case NOTE_IRREGULAR: case NOTE_HW_HR: case NOTE_HW_DRIFT: return RING_HEART_WATCH;
            default: return -1;
        }
    }

    // ------------------------------------------------------------------ the Heart Watch page's ECG button
    static final long ECG_PILL_S = 12L * 3600L;      // an irregular note is delivered up to 9 h after its run (asleep), so 12 h covers it plus a few hours to act

    /** 'Start an ECG now' on the Heart Watch page: rhythm at WATCH or CHECK, or the last irregular run (IrregularWatch.lastAlertEnd, unix s, 0 = none) ended within 12 h of now (either side, so a clock step never hides it). */
    static boolean ecgPill(boolean rhythmWatch, long lastIrregularEnd, long now) { return rhythmWatch || (lastIrregularEnd > 0L && Math.abs(now - lastIrregularEnd) <= ECG_PILL_S); }

    /** The ring page asked for by the extra's value (getIntExtra(EXTRA_RING, -1)): 0..6, else -1 = none. */
    static int ringFromExtra(int v) { return v >= 0 && v < RINGS ? v : -1; }
}
