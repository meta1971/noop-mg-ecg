package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (C2, C3) NEW. The live screen's start cues, pure Java (no Android), tested off the phone. DISPLAY ONLY: nothing stored, sent or stopped by itself.
//   C2 NO-CONTACT START CUE, built into the coach's own no-contact hint (CoachRules NO_CONTACT, from 4 s; no third cue): Contact counts the lead-on bit (R16 sample tag bit 7) of the
//   first 2,500 samples (5 s) and 5,000 samples (10 s) of the reading (the first frame's 25 forced-on samples and its samples 241-244 left out, ECGSESS 1): first 5 s under 5 % ->
//   the hint reads 'No contact yet - rest two fingertips on the clasp'; first 10 s under 5 % -> 'This reading will probably fail' and a Restart button on the live card (23 of 25 failed
//   readings had no contact in their first 10 s, s146.3 / ECGMISC 5). The strap's verdict ends both.
//   C3 merge: one() picks the ONE cue the page shows: the guided run's phase cue first (with its safety line), then the contact words in the no-contact hint, then the SNR cue
//   (LiveSnr, SNR < 12 at 20 s from contact: 'Probably unreadable: relax your hand and rest your forearm') merged with the early cue (EarlyCue 'Likely unreadable.'): when both are on
//   only the SNR words show. The unreadable cues keep EarlyCue's rule (never over no data, no contact, resetting, buzz or moving: the coach's words win there).
final class LiveCue {
    private LiveCue() {}

    static final double MIN_SHARE = 0.05, CONTACT_BACK = 0.90;
    static final int FIRST = 2500, FAIL = 5000;
    static final int OK = 0, NO_CONTACT_YET = 1, LIKELY_FAIL = 2;
    /** Keys of the live tip card while a cue holds it (EcgPage.CUE_KIND 100 = the early cue alone). */
    static final int KEY_EARLY = 100, KEY_SNR = 101, KEY_NO_CONTACT = 102, KEY_FAIL = 103;
    static final String NO_CONTACT_TITLE = "No contact yet - rest two fingertips on the clasp", NO_CONTACT_BODY = "Rest two fingertips of the other hand lightly on the metal clasp and keep them there.";
    static final String FAIL_TITLE = "This reading will probably fail", FAIL_BODY = "No contact in its first 10 s: 23 of 25 failed readings had no contact in their first 10 s. Tap Restart, then rest two fingertips on the clasp.";
    static final String SNR_TITLE = "Probably unreadable: relax your hand and rest your forearm", SNR_BODY = "Muscle noise is high against the heartbeat for the strap's check (over the first 32 s, readings under 12 were unreadable 40 of 40; 50 % point 16).";

    /** C2: lead-on share of the reading's first 5 s and 10 s. */
    static final class Contact {
        private int n, on5, on10; private volatile int state = OK; private boolean done, decided5, decided10; private String log;
        synchronized void reset() { n = 0; on5 = 0; on10 = 0; state = OK; done = false; decided5 = false; decided10 = false; log = null; frames = 0; back = false; }
        int state() { return state; }
        private volatile boolean back;      // SMOKE-1 M1: a frame at least CONTACT_BACK lead-on came after the 10-s fail call
        /** The state for the Restart button: LIKELY_FAIL only until contact comes back (a frame at least CONTACT_BACK lead-on); the fail call itself stays for the cue rules. */
        int restartState() { return state == LIKELY_FAIL && !back ? LIKELY_FAIL : OK; }
        synchronized String takeLog() { String l = log; log = null; return l; }
        /** One live R16 frame (count u16 @32, 3-byte samples from 34, b0 bit 7 lead-on; result byte 23). */
        void feedFrame(byte[] f) {
            if (f == null || f.length < 34) return;
            int m = (f[32] & 0xFF) | ((f[33] & 0xFF) << 8);
            if (m < 1 || m > 500 || f.length < 34 + 3 * m) return;
            byte[] t = new byte[m]; for (int k = 0; k < m; k++) t[k] = f[34 + 3 * k];
            feed(t, m, f[23] & 0xFF, frames++ == 0);
        }
        private int frames;
        /** One frame's sample tag bytes (bit 7 = lead-on) and its result byte (not the reading's first frame). */
        synchronized void feed(byte[] tags, int m, int verdict) { feed(tags, m, verdict, false); }
        /** firstFrame: the reading's first frame, whose first 25 samples the strap always tags lead-on and whose samples 241-244 carry a tag glitch (ECGSESS 1): not counted. */
        synchronized void feed(byte[] tags, int m, int verdict, boolean firstFrame) {
            if (done) return;
            if (verdict != 0) { done = true; state = OK; return; }
            int frameOn = 0;
            for (int k = 0; k < m; k++) {
                if (firstFrame && (k < 25 || (k >= 241 && k <= 244))) continue;
                boolean lo = (tags[k] & 0x80) != 0; if (lo) frameOn++;
                if (n < FIRST && lo) on5++;
                if (n < FAIL && lo) on10++;
                n++;
            }
            if (!decided5 && n >= FIRST) { decided5 = true; if (on5 < MIN_SHARE * FIRST) { state = NO_CONTACT_YET; log = String.format(java.util.Locale.US, "CONTACT_START first_5s_lead_on=%.3f state=no_contact_yet", on5 / (double) FIRST); } }
            if (state == LIKELY_FAIL && m > 0 && frameOn >= CONTACT_BACK * m) back = true;      // SMOKE-1 M1: contact is back: no Restart from here
            if (state == NO_CONTACT_YET && m > 0 && frameOn >= CONTACT_BACK * m) state = OK;      // contact came: the prompt goes (the 10-s rule still judges the first 10 s)
            if (!decided10 && n >= FAIL) {
                decided10 = true;
                if (on10 < MIN_SHARE * FAIL) { state = LIKELY_FAIL; log = String.format(java.util.Locale.US, "CONTACT_START first_10s_lead_on=%.3f state=likely_fail (23 of 25 failed readings had no contact in their first 10 s)", on10 / (double) FAIL); }
            }
        }
    }

    /** The one cue now, from the live state (Live500's early cue, contact and SNR); for EcgPage. */
    static String[] now(int coachKind, boolean research) {
        String[] g = guided; String[] gc = g != null && System.currentTimeMillis() < guidedUntil ? g : null;
        return one(gc, coachKind, Live500.CUE.showing(), Live500.CUE.decidedMedian, Live500.SNR.low(), Live500.SNR.snr(), Live500.CONTACT.state(), research);
    }
    /** audit F4: the guided run's phase cue {text, safety line} takes the card first for GUIDED_MS after each phase change (EcgPage sets it); the safety line stays on the cue pill. */
    static volatile String[] guided; static volatile long guidedUntil;
    static final long GUIDED_MS = 6000L, KEY_GUIDED = 104;
    static void guidedCue(String text, String safety, long nowMs) { guided = new String[] { text, safety == null ? "" : safety }; guidedUntil = nowMs + GUIDED_MS; }
    static void guidedOff() { guided = null; guidedUntil = 0L; }
    /** As one() with the guided phase cue first (null = none). */
    static String[] one(String[] guidedCue, int coachKind, boolean early, double earlyCheck, boolean snrLow, double snr, int contact, boolean research) {
        if (guidedCue != null && guidedCue[0] != null && !guidedCue[0].isEmpty()) return new String[] { guidedCue[0], guidedCue.length > 1 ? guidedCue[1] : "", Long.toString(KEY_GUIDED) };
        return one(coachKind, early, earlyCheck, snrLow, snr, contact, research);
    }
    /** The one cue to show {title, body, key (as text)}, or null (the coach's own words stand). coachKind = CoachRules kind; early / earlyCheck = EarlyCue; snrLow / snr = LiveSnr;
     *  contact = Contact.state(); research adds the measured values. */
    static String[] one(int coachKind, boolean early, double earlyCheck, boolean snrLow, double snr, int contact, boolean research) {
        boolean contactSlot = coachKind == CoachRules.NO_CONTACT;      // audit C2: the start cues are the coach's own no-contact hint (it fires at 4 s), never a third cue
        if (contact == LIKELY_FAIL && contactSlot) return new String[] { FAIL_TITLE, FAIL_BODY, Integer.toString(KEY_FAIL) };
        if (contact == NO_CONTACT_YET && contactSlot) return new String[] { NO_CONTACT_TITLE, NO_CONTACT_BODY, Integer.toString(KEY_NO_CONTACT) };
        boolean unreadableOk = coachKind == CoachRules.NONE || coachKind >= CoachRules.NOISY;
        if (snrLow && unreadableOk) return new String[] { SNR_TITLE, SNR_BODY + (research ? String.format(java.util.Locale.UK, " (SNR %.1f%s)", snr, early && !Double.isNaN(earlyCheck) ? String.format(java.util.Locale.UK, ", check %.2f", earlyCheck) : "") : ""), Integer.toString(KEY_SNR) };
        if (early && unreadableOk) return new String[] { EcgPage.CUE_TITLE, EcgPage.CUE_BODY + (research && !Double.isNaN(earlyCheck) ? String.format(java.util.Locale.UK, " (check %.2f)", earlyCheck) : ""), Integer.toString(KEY_EARLY) };
        return null;
    }
}
